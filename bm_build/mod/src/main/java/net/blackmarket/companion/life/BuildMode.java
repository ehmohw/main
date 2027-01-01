package net.blackmarket.companion.life;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 8.2m: BUILDING MODE for Wraithfire Emma and Axiom.
 * Settings toggle ("Building Mode: On/Off") — always visible in Axiom's Settings, and visible in Emma's Settings
 * once her Wraithfire form is unlocked (bm.emwf == 1). When enabled while flying with them, broken block drops
 * briefly poof into magical particles (Emma) or dust (Axiom) and return directly into the player's inventory if
 * there is space; otherwise they remain untouched where they dropped.
 */
public final class BuildMode {
	private BuildMode() {}

	public static final String TAG_EMMA = "bm.bmode_emma";
	public static final String TAG_AXIOM = "bm.bmode_axiom";
	public static final int CODE_EMMA = 100650;
	public static final int CODE_AXIOM = 100651;

	private enum Mode { NONE, EMMA, AXIOM }

	private record Pending(UUID playerId, ResourceKey<Level> dim, Vec3 origin, Mode mode, int collectAt, int expireAt) {}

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

	private static Mode activeMode(ServerPlayer p) {
		if (emmaOn(p) && p.getVehicle() instanceof TamableAnimal emma
				&& emma.entityTags().contains("bm.emmapet") && emma.entityTags().contains("bm.emcar")) {
			return Mode.EMMA;
		}
		if (axiomOn(p)) {
			if (p.getVehicle() instanceof TamableAnimal ax && Axiom.is(ax) && ax.getOwner() == p && Axiom.aloft(ax)) {
				return Mode.AXIOM;
			}
			// Also cover standing on Axiom's mid-air hovering portable platform while building
			for (Life.S st : Life.crew(p)) {
				if (st.r.key.equals("axiom") && st.f.isAlive() && st.f.level() == p.level()
						&& Axiom.aloft(st.f) && st.f.distanceToSqr(p) <= 49.0) {
					return Mode.AXIOM;
				}
			}
		}
		return Mode.NONE;
	}

	static ActionButton emmaButton(ServerPlayer p) {
		boolean on = emmaOn(p);
		Component label = Component.literal("Building Mode: " + (on ? "On" : "Off"))
			.withStyle(st -> st.withBold(true))
			.withColor(on ? 0x5AE0FF : 0xB0B0B0);
		return Hearts.btn(
			label,
			"When on while Emma holds you in flight, blocks you break poof into magical particles and return to your inventory if there's space.",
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
			"When on while flying with Axiom, blocks you break poof into dust and return to your inventory if there's space (and flight weapons stay holstered).",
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
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, be) -> {
			if (level.isClientSide() || !(player instanceof ServerPlayer p) || !(level instanceof ServerLevel lv)) return;
			if (p.isCreative() || p.isSpectator()) return;
			Mode mode = activeMode(p);
			if (mode == Mode.NONE) return;
			PENDING.add(new Pending(p.getUUID(), lv.dimension(), Vec3.atCenterOf(pos), mode, Life.now + 2, Life.now + 6));
		});
	}

	static void stopping() {
		PENDING.clear();
		LAST_LINE.clear();
	}

	static void tick(MinecraftServer sv) {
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
			AABB box = AABB.ofSize(pend.origin.add(0, -0.35, 0), 3.4, 3.6, 3.4);
			List<ItemEntity> drops = lv.getEntitiesOfClass(ItemEntity.class, box,
				e -> e.isAlive() && !e.getItem().isEmpty() && e.getAge() <= 10);
			boolean anyRecovered = false;
			for (ItemEntity item : drops) {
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
