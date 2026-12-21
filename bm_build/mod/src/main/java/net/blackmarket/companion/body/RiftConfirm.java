package net.blackmarket.companion.body;

import net.blackmarket.companion.net.BmPayload;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreHolder;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 3.5j: POCKET RIFT 2-STEP CONFIRMATION (paired with client RiftPreview).
 * While holding the Pocket Rift, the client shows a live 3D holographic End Portal at the exact 5x5 spot 3 blocks ahead.
 *  - 1st Right-Click (not sneaking): locks the holographic preview in place so the player can inspect every corner.
 *  - 2nd Right-Click (within 12s): confirms and places the End Portal at that exact locked coordinate (running bm:p29/rift/place).
 *  - Sneak + Right-Click while locked (or switching away): cancels the lock.
 *  - Sneak + Right-Click while unlocked: passes through untouched to normal fold / recharge with Eyes of Ender.
 */
public final class RiftConfirm {
	private RiftConfirm() {}

	static final TagKey<Block> RIFT_OK = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("bm", "p29_rift_ok"));
	static final TagKey<EntityType<?>> RIFT_FREE = TagKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("bm", "p29_rift_free"));

	record Lock(BlockPos center, ResourceDim dim, long until) {}
	record ResourceDim(Identifier id) {}

	private static final Map<UUID, Lock> LOCKS = new HashMap<>();

	public static void init() {
		UseItemCallback.EVENT.register((player, level, hand) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p)) return InteractionResult.PASS;
			ItemStack st = p.getMainHandItem();
			if (!isPocketRift(st)) return InteractionResult.PASS;
			MinecraftServer s = p.level().getServer();
			if (s == null || !(p.level() instanceof ServerLevel sl)) return InteractionResult.PASS;

			Lock cur = LOCKS.get(p.getUUID());
			long now = sl.getGameTime();
			if (cur != null && (cur.until < now || !cur.dim.id.equals(sl.dimension().identifier()))) {
				LOCKS.remove(p.getUUID());
				sendLock(p, null);
				cur = null;
			}

			// Sneak + Right-Click while locked -> cancel preview lock cleanly
			if (p.isShiftKeyDown()) {
				if (cur != null) {
					LOCKS.remove(p.getUUID());
					sendLock(p, null);
					sl.playSound(null, p.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.5f, 0.75f);
					p.sendOverlayMessage(Component.literal("◈ Rift preview cancelled.").withStyle(x -> x.withColor(0xA0A0B0)));
					return InteractionResult.SUCCESS;
				}
				// Not locked -> pass through so vanilla DP fold / recharge works untouched!
				return InteractionResult.PASS;
			}

			// Guard checks matching p29/rift/use.mcfunction
			if (p.entityTags().contains("bm.adv")) {
				p.sendOverlayMessage(Component.literal("The rift won't work in here.").withStyle(x -> x.withColor(0xA0A0A0)));
				return InteractionResult.SUCCESS;
			}
			if ("bm:hollow_throne".equals(sl.dimension().identifier().toString())) {
				p.sendOverlayMessage(Component.literal("What the Hollow takes, it keeps.").withStyle(x -> x.withColor(0xA0A0A0)));
				return InteractionResult.SUCCESS;
			}
			int charges = chargesOf(st);
			if (charges <= 0) {
				p.sendOverlayMessage(Component.literal("No charges left. Sneak + right-click with 4 Eyes of Ender to add one.").withStyle(x -> x.withColor(0xA0A0A0)));
				return InteractionResult.SUCCESS;
			}

			// 2nd Click: CONFIRM locked position!
			if (cur != null) {
				if (tooCloseToRift(sl, cur.center)) {
					p.sendOverlayMessage(Component.literal("Too close to another rift.").withStyle(x -> x.withColor(0xFF6070)));
					return InteractionResult.SUCCESS;
				}
				int blocked = countBlocked(sl, cur.center);
				if (blocked > 0) {
					p.sendOverlayMessage(Component.literal("✖ " + blocked + " block" + (blocked == 1 ? "" : "s") + " blocking the locked rift — clear them or Sneak to cancel.").withStyle(x -> x.withColor(0xFF5560)));
					return InteractionResult.SUCCESS;
				}
				LOCKS.remove(p.getUUID());
				sendLock(p, null);
				// Run the datapack's exact placement & charge deduction at the exact locked center!
				var src = s.createCommandSourceStack().withSuppressedOutput();
				String uuid = p.getStringUUID();
				s.getCommands().performPrefixedCommand(src, "execute as " + uuid + " unless score @s bm.pid matches 1.. run function bm:p21/pid");
				s.getCommands().performPrefixedCommand(src, "scoreboard players set #placed bm.pay 0");
				s.getCommands().performPrefixedCommand(src, "scoreboard players set #c bm.pay " + charges);
				s.getCommands().performPrefixedCommand(src,
					"execute as " + uuid + " positioned " + (cur.center.getX() + 0.5) + " " + cur.center.getY() + " " + (cur.center.getZ() + 0.5) + " run function bm:p29/rift/place");
				Objective pay = s.getScoreboard().getObjective("bm.pay");
				var placedInfo = pay == null ? null : s.getScoreboard().getPlayerScoreInfo(ScoreHolder.forNameOnly("#placed"), pay);
				if (placedInfo != null && placedInfo.value() >= 1) {
					s.getCommands().performPrefixedCommand(src, "scoreboard players set #c bm.pay " + Math.max(0, charges - 1));
					s.getCommands().performPrefixedCommand(src, "execute as " + uuid + " run function bm:p29/rift/set_charges");
				} else {
					p.sendOverlayMessage(Component.literal("The rift needs a clear 5x5 space at the locked spot.").withStyle(x -> x.withColor(0xFF5560)));
				}
				return InteractionResult.SUCCESS;
			}

			// 1st Click: LOCK holographic preview at the exact spot!
			BlockPos center = targetCenter(p);
			if (tooCloseToRift(sl, center)) {
				p.sendOverlayMessage(Component.literal("Too close to another rift.").withStyle(x -> x.withColor(0xFF6070)));
				return InteractionResult.SUCCESS;
			}
			int blocked = countBlocked(sl, center);
			LOCKS.put(p.getUUID(), new Lock(center, new ResourceDim(sl.dimension().identifier()), now + 240));
			sendLock(p, center);
			sl.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.75f, blocked == 0 ? 1.35f : 0.7f);
			if (blocked == 0) {
				p.sendOverlayMessage(Component.literal("◈ Rift Preview LOCKED — Right-Click again to confirm (Sneak to cancel)").withStyle(x -> x.withColor(0x60FFE0).withBold(true)));
			} else {
				p.sendOverlayMessage(Component.literal("✖ Preview LOCKED (" + blocked + " blocked — shown in red). Clear them, or Sneak to cancel.").withStyle(x -> x.withColor(0xFF6070).withBold(true)));
			}
			return InteractionResult.SUCCESS;
		});

		ServerTickEvents.END_SERVER_TICK.register(s -> {
			if (LOCKS.isEmpty() || s.getTickCount() % 5 != 0) return;
			var it = LOCKS.entrySet().iterator();
			while (it.hasNext()) {
				var e = it.next();
				ServerPlayer p = s.getPlayerList().getPlayer(e.getKey());
				if (p == null || !(p.level() instanceof ServerLevel sl)
					|| !isPocketRift(p.getMainHandItem())
					|| sl.getGameTime() > e.getValue().until
					|| !e.getValue().dim.id.equals(sl.dimension().identifier())) {
					if (p != null) sendLock(p, null);
					it.remove();
				}
			}
		});
	}

	public static boolean isPocketRift(ItemStack st) {
		if (st == null || st.isEmpty()) return false;
		var cd = st.get(DataComponents.CUSTOM_DATA);
		return cd != null && "pocket_rift".equals(cd.copyTag().getStringOr("bm", ""));
	}

	private static int chargesOf(ItemStack st) {
		var cd = st.get(DataComponents.CUSTOM_DATA);
		return cd == null ? 0 : cd.copyTag().getIntOr("charges", 0);
	}

	/** Exact same 4-quadrant 3-blocks-ahead placement rule as bm:p29/rift/use.mcfunction */
	public static BlockPos targetCenter(Entity p) {
		int bx = Mth.floor(p.getX()), by = Mth.floor(p.getY()), bz = Mth.floor(p.getZ());
		float yaw = Mth.wrapDegrees(p.getYRot());
		if (yaw >= -45f && yaw <= 45f) return new BlockPos(bx, by, bz + 3);
		if (yaw > 45f && yaw <= 135f) return new BlockPos(bx - 3, by, bz);
		if (yaw >= -135f && yaw < -45f) return new BlockPos(bx + 3, by, bz);
		return new BlockPos(bx, by, bz - 3);
	}

	private static boolean tooCloseToRift(ServerLevel sl, BlockPos c) {
		var ctr = new net.minecraft.world.phys.Vec3(c.getX() + 0.5, c.getY() + 0.5, c.getZ() + 0.5);
		return !sl.getEntities((Entity) null, AABB.ofSize(ctr, 16, 16, 16),
			e -> e.entityTags().contains("bm.rift") && e.position().distanceToSqr(c.getX() + 0.5, c.getY(), c.getZ() + 0.5) <= 64.0).isEmpty();
	}

	private static int countBlocked(ServerLevel sl, BlockPos c) {
		int bad = 0;
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				if (Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
				if (!sl.getBlockState(c.offset(dx, 0, dz)).is(RIFT_OK)) bad++;
			}
		}
		AABB box = new AABB(c.getX() - 2.0, c.getY(), c.getZ() - 2.0, c.getX() + 3.0, c.getY() + 1.5, c.getZ() + 3.0);
		if (!sl.getEntities((Entity) null, box, e -> !e.getType().builtInRegistryHolder().is(RIFT_FREE)).isEmpty()) bad++;
		return bad;
	}

	private static void sendLock(ServerPlayer p, BlockPos center) {
		if (!ServerPlayNetworking.canSend(p, BmPayload.ToClient.TYPE)) return;
		CompoundTag t = new CompoundTag();
		t.putString("screen", "rift_preview");
		t.putBoolean("locked", center != null);
		if (center != null) { t.putInt("x", center.getX()); t.putInt("y", center.getY()); t.putInt("z", center.getZ()); }
		ServerPlayNetworking.send(p, new BmPayload.ToClient(t));
	}
}
