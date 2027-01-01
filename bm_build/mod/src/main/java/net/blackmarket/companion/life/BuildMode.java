package net.blackmarket.companion.life;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 8.2m / 8.2n: BUILDING MODE for Wraithfire Emma and Axiom.
 * Settings toggle ("Building Mode: On/Off") — always visible in Axiom's Settings, and visible in Emma's Settings
 * once her Wraithfire form is unlocked (bm.emwf == 1). Works whenever Emma or Axiom is out with you (flying,
 * mounted, or dismounted nearby): ONLY drops spawned by blocks you break poof into magical particles (Emma) or
 * dust (Axiom) and return directly to your inventory if there is space — never player-thrown/discarded items or
 * mob drops sitting on the ground.
 */
public final class BuildMode {
	private BuildMode() {}

	public static final String TAG_EMMA = "bm.bmode_emma";
	public static final String TAG_AXIOM = "bm.bmode_axiom";
	public static final int CODE_EMMA = 100650;
	public static final int CODE_AXIOM = 100651;
	private static final double RANGE_SQ = 48.0 * 48.0;

	private enum Mode { NONE, EMMA, AXIOM }

	private record BeforeSnap(BlockPos pos, Set<UUID> existing, int tick) {}

	private record Pending(
		UUID playerId,
		ResourceKey<Level> dim,
		Vec3 origin,
		Mode mode,
		Set<UUID> exactDrops,
		Set<UUID> existedBefore,
		int collectAt,
		int expireAt
	) {}

	private static final Map<UUID, BeforeSnap> BEFORE = new HashMap<>();
	private static final List<Pending> PENDING = new ArrayList<>();
	private static final Map<UUID, Integer> LAST_LINE = new HashMap<>();

	private static final String[] EMMA_LINES = {
		"Got it! I won't let those blocks slip away~",
		"Easy! Whatever you knock loose goes right back to you~",
		"Building up high? I've got your drops covered!",
		"Poof — right back in your pocket~"
	};
	private static final String[] AXIOM_LINES = {
		"DEBRIS RECOVERED. STRUCTURAL WORK: NOTED.",
		"MATERIALS RETURNED TO BUILDER INVENTORY. CARRY ON.",
		"GRAVITY LOSS: PREVENTED. CONTINUE CONSTRUCTION.",
		"BLOCK RETRIEVAL: COMPLETE. GOOD ROOF."
	};

	public static boolean emmaOn(ServerPlayer p) {
		return p.entityTags().contains(TAG_EMMA);
	}

	public static boolean axiomOn(ServerPlayer p) {
		return p.entityTags().contains(TAG_AXIOM);
	}

	/** True when Building Mode is ON for Axiom and the player is actively riding Axiom in flight (holsters flight weapons). */
	public static boolean axiomBuilding(ServerPlayer p) {
		if (!axiomOn(p)) return false;
		return p.getVehicle() instanceof TamableAnimal ax && Axiom.is(ax) && ax.getOwner() == p && Axiom.aloft(ax);
	}

	/**
	 * 8.2n: Works whether mounted/flying OR dismounted nearby (within 48 blocks in the same dimension).
	 * Prefers the mounted follower if riding one; otherwise picks the nearest eligible active follower.
	 */
	private static Mode activeMode(ServerPlayer p) {
		boolean em = emmaOn(p);
		boolean ax = axiomOn(p);
		if (!em && !ax) return Mode.NONE;

		if (em && p.getVehicle() instanceof TamableAnimal v
				&& v.entityTags().contains("bm.emmapet") && v.entityTags().contains("bm.emcar")) {
			return Mode.EMMA;
		}
		if (ax && p.getVehicle() instanceof TamableAnimal v && Axiom.is(v) && v.getOwner() == p) {
			return Mode.AXIOM;
		}

		Mode best = Mode.NONE;
		double bestDist = RANGE_SQ + 1.0;
		for (Life.S st : Life.crew(p)) {
			if (!st.f.isAlive() || st.f.level() != p.level()) continue;
			if (st.f.entityTags().contains(Rooms.PET)) continue;
			double d2 = st.f.distanceToSqr(p);
			if (d2 > RANGE_SQ) continue;
			if (em && st.r.key.equals("emma") && d2 < bestDist) {
				best = Mode.EMMA;
				bestDist = d2;
			} else if (ax && st.r.key.equals("axiom") && d2 < bestDist) {
				best = Mode.AXIOM;
				bestDist = d2;
			}
		}
		return best;
	}

	static ActionButton emmaButton(ServerPlayer p) {
		boolean on = emmaOn(p);
		Component label = Component.literal("Building Mode: " + (on ? "On" : "Off"))
			.withStyle(st -> st.withBold(true))
			.withColor(on ? 0x5AE0FF : 0xB0B0B0);
		return Hearts.btn(
			label,
			"When on while Emma is out with you, blocks you break poof into magical particles and return to your inventory if there's space.",
			CODE_EMMA, 200
		);
	}

	static ActionButton axiomButton(ServerPlayer p) {
		boolean on = axiomOn(p);
		Component label = Component.literal("Building Mode: " + (on ? "On" : "Off"))
			.withStyle(st -> st.withBold(true))
			.withColor(on ? 0x8AD4F8 : 0xB0B0B0);
		return Hearts.btn(
			label,
			"When on while Axiom is out with you, blocks you break poof into dust and return to your inventory if there's space (and flight weapons stay holstered).",
			CODE_AXIOM, 200
		);
	}

	/** Handles clicks on Building Mode buttons from both BmDialogScreen (Ui.trigger) and vanilla dialogs (QuietTriggerMixin). */
	public static boolean action(ServerPlayer p, int c) {
		if (c != CODE_EMMA && c != CODE_AXIOM) return false;
		boolean isEmma = (c == CODE_EMMA);
		String tag = isEmma ? TAG_EMMA : TAG_AXIOM;
		boolean nowOn;
		if (p.entityTags().contains(tag)) {
			p.removeTag(tag);
			nowOn = false;
		} else {
			p.addTag(tag);
			nowOn = true;
		}
		if (p.level() instanceof ServerLevel lv) {
			lv.playSound(null, p.blockPosition(),
				isEmma ? SoundEvents.AMETHYST_BLOCK_CHIME : SoundEvents.IRON_DOOR_OPEN,
				SoundSource.PLAYERS, 0.7f, nowOn ? 1.35f : 0.85f);
		}
		p.sendOverlayMessage(Component.literal((isEmma ? "Emma's" : "Axiom's") + " Building Mode: " + (nowOn ? "On" : "Off"))
			.withColor(nowOn ? (isEmma ? 0x5AE0FF : 0x8AD4F8) : 0xB0B0B0));
		MinecraftServer s = p.level().getServer();
		if (s != null) {
			var src = s.createCommandSourceStack().withSuppressedOutput();
			s.getCommands().performPrefixedCommand(src,
				"execute as " + p.getStringUUID() + " at @s run function bm:p260/fs/open/" + (isEmma ? "emma" : "axiom"));
		}
		return true;
	}

	static void init() {
		// Snapshot every ItemEntity already near the block BEFORE breaking so pre-existing mob drops or discarded items are NEVER collected.
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, be) -> {
			if (level.isClientSide() || !(player instanceof ServerPlayer p) || !(level instanceof ServerLevel lv)) return true;
			if (p.isCreative() || p.isSpectator()) return true;
			if (activeMode(p) == Mode.NONE) return true;
			AABB snapBox = AABB.ofSize(Vec3.atCenterOf(pos), 5.0, 5.0, 5.0);
			Set<UUID> existing = new HashSet<>();
			for (ItemEntity e : lv.getEntitiesOfClass(ItemEntity.class, snapBox)) {
				existing.add(e.getUUID());
			}
			BEFORE.put(p.getUUID(), new BeforeSnap(pos.immutable(), existing, Life.now));
			return true;
		});

		// Immediately capture the exact ItemEntity UUIDs spawned by breaking this block (between BEFORE and AFTER), then poof them after 2 ticks.
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, be) -> {
			if (level.isClientSide() || !(player instanceof ServerPlayer p) || !(level instanceof ServerLevel lv)) return;
			BeforeSnap snap = BEFORE.remove(p.getUUID());
			if (p.isCreative() || p.isSpectator()) return;
			Mode mode = activeMode(p);
			if (mode == Mode.NONE) return;

			Set<UUID> existedBefore = (snap != null && snap.pos.equals(pos) && Life.now - snap.tick <= 1)
				? snap.existing : Set.of();

			Vec3 origin = Vec3.atCenterOf(pos);
			AABB immediateBox = AABB.ofSize(origin, 2.6, 2.6, 2.6);
			Set<UUID> exactDrops = new HashSet<>();
			for (ItemEntity e : lv.getEntitiesOfClass(ItemEntity.class, immediateBox,
					e -> e.isAlive() && !e.getItem().isEmpty() && e.getOwner() == null && e.getAge() <= 1)) {
				if (!existedBefore.contains(e.getUUID())) {
					exactDrops.add(e.getUUID());
				}
			}

			PENDING.add(new Pending(p.getUUID(), lv.dimension(), origin, mode, exactDrops, existedBefore, Life.now + 2, Life.now + 5));
		});
	}

	static void stopping() {
		BEFORE.clear();
		PENDING.clear();
		LAST_LINE.clear();
	}

	static void tick(MinecraftServer sv) {
		if (!BEFORE.isEmpty() && Life.now % 20 == 0) {
			BEFORE.entrySet().removeIf(e -> Life.now - e.getValue().tick > 4);
		}
		if (PENDING.isEmpty()) return;
		Iterator<Pending> it = PENDING.iterator();
		while (it.hasNext()) {
			Pending pend = it.next();
			if (Life.now < pend.collectAt) continue;
			ServerPlayer p = sv.getPlayerList().getPlayer(pend.playerId);
			ServerLevel lv = sv.getLevel(pend.dim);
			if (p == null || lv == null || !p.isAlive() || p.level() != lv) {
				it.remove();
				continue;
			}

			List<ItemEntity> toCollect = new ArrayList<>();
			// 1) Collect the exact block drops spawned between BEFORE and AFTER
			for (UUID id : pend.exactDrops) {
				if (lv.getEntity(id) instanceof ItemEntity item && item.isAlive() && !item.getItem().isEmpty() && item.getOwner() == null) {
					toCollect.add(item);
				}
			}
			// 2) Also catch cascading attached block drops (e.g. torches, lanterns, carpets, scaffolding popped off right above) —
			//    strictly BlockItems only, brand new, not player-thrown (owner == null), and not present before the break!
			AABB cascadeBox = AABB.ofSize(pend.origin.add(0, 0.5, 0), 2.0, 2.5, 2.0);
			for (ItemEntity item : lv.getEntitiesOfClass(ItemEntity.class, cascadeBox,
					e -> e.isAlive() && !e.getItem().isEmpty() && e.getOwner() == null && e.getAge() <= 4
						&& e.getItem().getItem() instanceof BlockItem)) {
				if (!pend.existedBefore.contains(item.getUUID()) && !pend.exactDrops.contains(item.getUUID())) {
					toCollect.add(item);
				}
			}

			boolean anyRecovered = false;
			for (ItemEntity item : toCollect) {
				ItemStack orig = item.getItem();
				int before = orig.getCount();
				ItemStack rem = orig.copy();
				p.getInventory().add(rem);
				int moved = before - rem.getCount();
				if (moved <= 0) continue; // Inventory full: leave item untouched where it is
				anyRecovered = true;
				poof(lv, item.getX(), item.getY() + 0.15, item.getZ(), pend.mode);
				if (rem.isEmpty()) {
					item.discard();
				} else {
					item.setItem(rem);
				}
			}
			if (anyRecovered) {
				p.inventoryMenu.broadcastChanges();
				maybeSay(p, pend.mode);
			}
			if (Life.now >= pend.expireAt) {
				it.remove();
			}
		}
	}

	private static void poof(ServerLevel lv, double x, double y, double z, Mode mode) {
		if (mode == Mode.EMMA) {
			lv.sendParticles(ParticleTypes.END_ROD, x, y, z, 5, 0.22, 0.22, 0.22, 0.04);
			lv.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y, z, 4, 0.2, 0.2, 0.2, 0.03);
			lv.sendParticles(new DustParticleOptions(0xFF7AD0, 1.0f), x, y, z, 7, 0.25, 0.25, 0.25, 0.02);
			lv.sendParticles(new DustParticleOptions(0x5AE0FF, 0.95f), x, y, z, 5, 0.22, 0.22, 0.22, 0.02);
			lv.playSound(null, x, y, z, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.35f, 1.45f);
			lv.playSound(null, x, y, z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.22f, 1.7f);
		} else {
			lv.sendParticles(new DustParticleOptions(0xC8D8E4, 1.05f), x, y, z, 8, 0.25, 0.25, 0.25, 0.02);
			lv.sendParticles(new DustParticleOptions(0x8AD4F8, 1.0f), x, y, z, 7, 0.24, 0.24, 0.24, 0.02);
			lv.sendParticles(ParticleTypes.CLOUD, x, y, z, 4, 0.18, 0.18, 0.18, 0.03);
			lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z, 4, 0.2, 0.2, 0.2, 0.04);
			lv.playSound(null, x, y, z, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.35f, 1.1f);
			lv.playSound(null, x, y, z, SoundEvents.BRUSH_SAND, SoundSource.PLAYERS, 0.45f, 1.45f);
		}
	}

	private static void maybeSay(ServerPlayer p, Mode mode) {
		if (p.entityTags().contains("bm.hush")) return;
		int prev = LAST_LINE.getOrDefault(p.getUUID(), -99999);
		if (Life.now - prev < 20 * 240) return; // At most once every 4 minutes
		String key = (mode == Mode.EMMA) ? "emma" : "axiom";
		for (Life.S st : Life.crew(p)) {
			if (st.r.key.equals(key) && st.f.isAlive()) {
				LAST_LINE.put(p.getUUID(), Life.now);
				String[] pool = (mode == Mode.EMMA) ? EMMA_LINES : AXIOM_LINES;
				Life.sayText(st, pool[Rooms.rnd(pool.length)], Chatter.Kind.ANSWER);
				return;
			}
		}
	}
}
