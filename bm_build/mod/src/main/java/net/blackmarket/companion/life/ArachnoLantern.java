package net.blackmarket.companion.life;

import net.blackmarket.companion.body.Present;
import net.blackmarket.companion.net.BmPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 8.2j: SCORCHING ARACHNO-LANTERN — natural battle music transitions & directional spawn/tracking cues.
 *
 * Replaces the abrupt legacy /playsound + /stopsound for bm:music.boss_blood (p152 track 11):
 *  1. Smooth fade-in (~1.9s) and fade-out (~3.0s) through client BattleMusic, crossfading cleanly with NightMusic.
 *  2. Tighter music range with hysteresis (starts at 56 blocks, holds out to 72 blocks, fades cleanly on leave/death).
 *  3. Clear directional spawn cue when a Scorching Arachno-Lantern awakens (distance + 8-way compass bearing + fiery
 *     distant rumble), a towering rising ember/flame sky beacon above it, and subtle periodic compass hints while
 *     the player hears its battle music from afar so it's never frustrating to track down.
 */
final class ArachnoLantern {
	private ArachnoLantern() {}

	private static final String TRACK = "bm:music.boss_blood";
	private static final double MUSIC_START = 56.0;
	private static final double MUSIC_KEEP  = 72.0;
	private static final double SPAWN_CUE_R = 160.0;
	private static final double BEACON_R    = 128.0;
	private static final double LOCATOR_MIN = 26.0;

	private static final DustParticleOptions EMBER_DUST = new DustParticleOptions(0xFF6A1A, 2.2f);
	private static final DustParticleOptions CORE_DUST  = new DustParticleOptions(0xFFD050, 1.6f);

	private static final Set<UUID> ANNOUNCED = new HashSet<>();
	private static final Set<UUID> PLAYING   = new HashSet<>();
	private static final Map<UUID, Integer> LAST_HINT = new HashMap<>();

	static void tick(MinecraftServer s) {
		List<Entity> all = Present.watched("bm.salboss");
		if (all.isEmpty() && PLAYING.isEmpty()) {
			if (!ANNOUNCED.isEmpty()) ANNOUNCED.clear();
			return;
		}

		// Collect live, awake Scorching Arachno-Lanterns
		List<LivingEntity> live = new ArrayList<>();
		Set<UUID> liveIds = new HashSet<>();
		for (Entity e : all) {
			if (e.isRemoved() || !(e instanceof LivingEntity le) || !le.isAlive()) continue;
			var tags = le.entityTags();
			if (tags.contains("bm.cdie") || tags.contains("bm.saldorm")) continue;
			if (!(le.level() instanceof ServerLevel)) continue;
			live.add(le);
			liveIds.add(le.getUUID());
		}

		// 1. Announce newly awakened Scorching Arachno-Lanterns with compass direction + distance
		for (LivingEntity boss : live) {
			if (!ANNOUNCED.add(boss.getUUID())) continue;
			if (!(boss.level() instanceof ServerLevel lv)) continue;
			Vec3 bpos = boss.position();
			for (ServerPlayer p : lv.players()) {
				if (p.isSpectator() || !p.isAlive()) continue;
				double dist = p.position().distanceTo(bpos);
				if (dist > SPAWN_CUE_R) continue;
				String dir = compass(p.position(), bpos);
				int meters = Math.max(1, (int) Math.round(dist));
				p.sendSystemMessage(Component.literal("✦ A Scorching Arachno-Lantern has awakened ~" + meters + " blocks to the " + dir + "! Follow the burning embers.")
					.withColor(0xFF8A2A));
				p.sendOverlayMessage(Component.literal("Scorching Arachno-Lantern — " + meters + "m " + dir)
					.withColor(0xFF9A3C).withStyle(st -> st.withBold(true)));
				// Distant directional fiery rumble toward the boss
				Vec3 to = bpos.subtract(p.position());
				Vec3 cueAt = to.lengthSqr() > 1.0 ? p.position().add(to.normalize().scale(10.0)) : p.position();
				lv.playSound(null, cueAt.x, cueAt.y + 2.0, cueAt.z, SoundEvents.BLAZE_AMBIENT, SoundSource.HOSTILE, 0.9f, 0.5f);
				lv.playSound(null, cueAt.x, cueAt.y + 2.0, cueAt.z, SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 0.55f, 0.45f);
			}
		}

		// Prune vanished boss IDs
		if (Life.now % 40 == 0) ANNOUNCED.retainAll(liveIds);

		// 2. Towering rising ember beacon above each live Arachno-Lantern (every 10 ticks)
		if (!live.isEmpty() && Life.now % 10 == 0) {
			for (LivingEntity boss : live) {
				if (!(boss.level() instanceof ServerLevel lv)) continue;
				double bx = boss.getX(), by = boss.getY(), bz = boss.getZ();
				for (ServerPlayer p : lv.players()) {
					if (p.isSpectator() || p.distanceToSqr(bx, by, bz) > BEACON_R * BEACON_R) continue;
					for (int h = 10; h <= 34; h += 6) {
						lv.sendParticles(p, EMBER_DUST, true, false, bx, by + h, bz, 3, 0.85, 1.4, 0.85, 0.0);
						lv.sendParticles(p, ParticleTypes.FLAME, true, false, bx, by + h, bz, 2, 0.7, 1.2, 0.7, 0.03);
					}
					lv.sendParticles(p, CORE_DUST, true, false, bx, by + 20, bz, 4, 0.6, 4.5, 0.6, 0.0);
					lv.sendParticles(p, ParticleTypes.CAMPFIRE_COSY_SMOKE, true, false, bx, by + 18, bz, 2, 0.5, 2.0, 0.5, 0.04);
				}
			}
		}

		// 3. Smooth BattleMusic drive & periodic locator hint (every 20 ticks)
		if (Life.now % 20 != 6) return;
		Set<UUID> stillPlaying = new HashSet<>();

		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			UUID pid = p.getUUID();
			boolean was = PLAYING.contains(pid);

			// Yield to higher-priority Dread Shadow / Elite Vorn duel music or muted flag
			if (!p.isAlive() || p.isSpectator() || p.entityTags().contains("bm.nomus") || Shadows.on(p) || Elites.on(p)) {
				if (was && !Shadows.on(p) && !Elites.on(p)) sendMusic(p, false);
				continue;
			}

			LivingEntity nearest = null;
			double bestDist = Double.MAX_VALUE;
			for (LivingEntity boss : live) {
				if (boss.level() != p.level()) continue;
				double d = boss.position().distanceTo(p.position());
				if (d < bestDist) { bestDist = d; nearest = boss; }
			}

			double threshold = was ? MUSIC_KEEP : MUSIC_START;
			if (nearest != null && bestDist <= threshold) {
				stillPlaying.add(pid);
				sendMusic(p, true);

				// Subtle locator hint every ~4s while music is playing and boss is still somewhat far away
				int last = LAST_HINT.getOrDefault(pid, -10000);
				if (bestDist > LOCATOR_MIN && Life.now - last >= 80) {
					LAST_HINT.put(pid, Life.now);
					String dir = compass(p.position(), nearest.position());
					int meters = Math.max(1, (int) Math.round(bestDist));
					p.sendOverlayMessage(Component.literal("Scorching Arachno-Lantern — " + meters + "m " + dir)
						.withColor(0xFF9A3C));
					// A few flame wisps drifting gently toward the boss
					if (p.level() instanceof ServerLevel lv) {
						Vec3 to = nearest.position().subtract(p.position()).multiply(1, 0, 1);
						if (to.lengthSqr() > 0.01) {
							Vec3 u = to.normalize();
							for (int k = 1; k <= 3; k++) {
								Vec3 pt = p.position().add(u.scale(2.5 + k * 2.2)).add(0, 1.3 + k * 0.25, 0);
								lv.sendParticles(p, ParticleTypes.FLAME, true, false, pt.x, pt.y, pt.z, 2, 0.15, 0.15, 0.15, 0.02);
							}
						}
					}
				}
			} else if (was) {
				sendMusic(p, false);
			}
		}

		PLAYING.clear();
		PLAYING.addAll(stillPlaying);
		if (LAST_HINT.size() > 64) LAST_HINT.keySet().retainAll(stillPlaying);
	}

	private static void sendMusic(ServerPlayer p, boolean on) {
		if (!ServerPlayNetworking.canSend(p, BmPayload.ToClient.TYPE)) return;
		CompoundTag t = new CompoundTag();
		t.putString("screen", "battle");
		t.putBoolean("on", on);
		t.putString("k", on ? TRACK : "");
		ServerPlayNetworking.send(p, new BmPayload.ToClient(t));
	}

	private static String compass(Vec3 from, Vec3 to) {
		double dx = to.x - from.x;
		double dz = to.z - from.z;
		// Minecraft: -Z = North, +X = East, +Z = South, -X = West
		double deg = Math.toDegrees(Math.atan2(dx, -dz));
		if (deg < 0) deg += 360.0;
		int idx = (int) Math.floor((deg + 22.5) / 45.0) % 8;
		return switch (idx) {
			case 0 -> "North";
			case 1 -> "Northeast";
			case 2 -> "East";
			case 3 -> "Southeast";
			case 4 -> "South";
			case 5 -> "Southwest";
			case 6 -> "West";
			default -> "Northwest";
		};
	}
}
