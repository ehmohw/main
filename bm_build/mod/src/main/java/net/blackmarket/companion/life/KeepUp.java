package net.blackmarket.companion.life;

import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 8.3h: Claude-exact Keep Up (bm.pwkeep) + safe-ground return + Partner Wheel Recall for all Java-native followers:
 *   The Shadow, The Vorn Suit, World's End, The Cerulean Maw, Lyra, Chomping Pipshark, Chubby, and Sir Sizzle.
 *
 * Mirrors Claude's p179/k/lag0, p179/k/lost0, p179/k/gone0, p179/k/back0, p179/k/off, and p179/w/recall:
 *  - Chunk unload / flying far away / dimension change NEVER triggers a faint cooldown!
 *  - With Keep Up (bm.pwkeep) ON, the follower waits cleanly and returns the moment you are on solid ground or in water.
 *  - With Keep Up OFF, you get Claude's "[Black Market] <Name> got lost." notice with zero faint cooldown.
 *  - Real death is strictly distinguished via isRealDeath(entity).
 */
public final class KeepUp {
	private KeepUp() {}

	private static final Map<UUID, Set<String>> WAIT = new HashMap<>();

	/** True ONLY if this entity actually died (never true on chunk unload, discard, or dimension change). */
	public static boolean isRealDeath(Entity e) {
		if (!(e instanceof LivingEntity le)) return false;
		return le.isDeadOrDying() || le.getHealth() <= 0f || le.getRemovalReason() == Entity.RemovalReason.KILLED;
	}

	public static boolean inGutter(ServerPlayer p) {
		return p != null && p.level().dimension().identifier().toString().equals("bm:gutter");
	}

	/** Claude's exact safe-ground check: alive, not spectator, not Elytra-gliding, on solid ground or in water, not in lava, not in Gutter. */
	public static boolean onSafeGround(ServerPlayer p) {
		return p != null && p.isAlive() && !p.isRemoved() && !p.isSpectator()
			&& !p.isFallFlying() && (p.onGround() || p.isInWater()) && !p.isInLava() && !inGutter(p);
	}

	public static boolean enabled(ServerPlayer p) {
		return p != null && p.entityTags().contains("bm.pwkeep");
	}

	/** Called when a non-sitting Java-native follower unloads or falls >96 blocks behind (NOT from death). */
	public static void fellBehind(ServerPlayer p, String key, String displayName, int color) {
		if (p == null || p.isRemoved() || !p.isAlive() || inGutter(p)) return;
		if (enabled(p)) {
			boolean added = WAIT.computeIfAbsent(p.getUUID(), k -> new LinkedHashSet<>()).add(key);
			if (added && !onSafeGround(p)) {
				p.sendSystemMessage(Component.literal("[").withColor(0x555555)
					.append(Component.literal("Black Market").withColor(0xAA00AA).withStyle(st -> st.withBold(true)))
					.append(Component.literal("] ").withColor(0x555555))
					.append(Component.literal(displayName + " fell behind").withColor(color))
					.append(Component.literal(" - back at your side once you're on solid ground or in water.").withColor(0xAAAAAA)));
			}
		} else {
			p.sendSystemMessage(Component.literal("[").withColor(0x555555)
				.append(Component.literal("Black Market").withColor(0xAA00AA).withStyle(st -> st.withBold(true)))
				.append(Component.literal("] ").withColor(0x555555))
				.append(Component.literal(displayName + " got lost.").withColor(color)));
		}
	}

	public static void cancel(ServerPlayer p, String key) {
		if (p == null) return;
		Set<String> s = WAIT.get(p.getUUID());
		if (s != null) {
			s.remove(key);
			if (s.isEmpty()) WAIT.remove(p.getUUID());
		}
	}

	public static void clearPlayer(ServerPlayer p) {
		if (p != null) WAIT.remove(p.getUUID());
	}

	public static void stopping() {
		WAIT.clear();
	}

	/** Called every tick from Life.tick; returns waiting followers the instant their owner touches safe ground or water. */
	public static void tick(MinecraftServer s) {
		if (WAIT.isEmpty() || Life.now % 5 != 0) return;
		for (UUID uid : List.copyOf(WAIT.keySet())) {
			ServerPlayer p = s.getPlayerList().getPlayer(uid);
			if (p == null || p.isRemoved() || !p.isAlive() || !enabled(p)) {
				WAIT.remove(uid);
				continue;
			}
			if (!onSafeGround(p)) continue;
			Set<String> keys = WAIT.remove(uid);
			if (keys == null) continue;
			for (String key : new ArrayList<>(keys)) {
				try {
					reappear(p, key);
				} catch (Exception ex) {
					net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: KeepUp return failed for {}", key, ex);
				}
			}
		}
	}

	private static void reappear(ServerPlayer p, String key) {
		switch (key) {
			case OwnShadow.KEY -> OwnShadow.keepUpReturn(p);
			case OwnElite.KEY -> OwnElite.keepUpReturn(p);
			case WorldEnd.KEY -> { if (!WorldEnd.isOut(p)) WorldEnd.summonPet(p); }
			case CeruleanMaw.KEY -> { if (!CeruleanMaw.isOut(p)) CeruleanMaw.summonPet(p); }
			case StarMage.KEY -> { if (!StarMage.isOut(p)) StarMage.summonPet(p); }
			case Pipshark.KEY -> { if (!Pipshark.isOut(p)) Pipshark.summonPet(p); }
			case Chubby.KEY -> { if (!Chubby.isOut(p)) Chubby.summonPet(p); }
			case GentleCreeper.KEY -> { if (!GentleCreeper.isOut(p)) GentleCreeper.summonPet(p); }
			case MythicPack.KEY_WEEVIL, MythicPack.KEY_BLOOP, MythicPack.KEY_KITSY, MythicPack.KEY_BRASS -> { if (!MythicPack.isOut(p, key)) MythicPack.summonPet(p, key); }
			default -> {}
		}
	}

	/** Called from CallFunctionMixin when p179/w/recall (Partner Wheel "Call to Me") runs. */
	public static void recallAll(ServerPlayer p) {
		if (p == null || !p.isAlive() || !(p.level() instanceof ServerLevel lv)) return;
		// Wake any waiting Keep Up followers immediately
		Set<String> waiting = WAIT.remove(p.getUUID());
		if (waiting != null) {
			for (String key : new ArrayList<>(waiting)) {
				try { reappear(p, key); } catch (Exception ignored) {}
			}
		}
		// Teleport active Java-native followers to player's side (ignoring sitting ones, matching p179/w/fetch)
		teleportIfOut(p, lv, OwnShadow.body(p));
		teleportIfOut(p, lv, OwnElite.body(p));
		teleportIfOut(p, lv, WorldEnd.findActivePet(p));
		teleportIfOut(p, lv, CeruleanMaw.findActivePet(p));
		teleportIfOut(p, lv, StarMage.findActivePet(p));
		teleportIfOut(p, lv, Pipshark.findActivePet(p));
		teleportIfOut(p, lv, Chubby.findActivePet(p));
		teleportIfOut(p, lv, GentleCreeper.findActivePet(p));
		for (var sp : MythicPack.ALL) teleportIfOut(p, lv, MythicPack.findActivePet(p, sp.key()));
	}

	private static void teleportIfOut(ServerPlayer p, ServerLevel lv, net.minecraft.world.entity.TamableAnimal f) {
		if (f == null || !f.isAlive() || f.isRemoved() || f.isOrderedToSit() || f.isPassenger()) return;
		if (Snare.isHeld(f)) {
			p.sendOverlayMessage(Component.literal(f.getName().getString() + " is ensnared — break the snare first!").withColor(0xFF7A5A));
			return;
		}
		if (f.level() != lv) return;
		double rad = Math.toRadians(p.getYRot());
		Vec3 spot = p.position().add(-Math.sin(rad) * 1.8, 0.1, Math.cos(rad) * 1.8);
		f.getNavigation().stop();
		f.teleportTo(spot.x, spot.y, spot.z);
		f.setDeltaMovement(Vec3.ZERO);
		f.resetFallDistance();
	}
}
