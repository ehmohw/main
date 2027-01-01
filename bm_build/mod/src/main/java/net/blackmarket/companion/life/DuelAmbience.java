package net.blackmarket.companion.life;

import net.blackmarket.companion.net.BmPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * 8.2r: Dynamic, zero-entity visual ambience for Dread Shadow and Elite Vorn duels.
 * - Tracks the live moving boss & battlefield smoothly (never anchored to initial spawn).
 * - Uses pure particles + lightweight client fog/edge-vignette heartbeats (zero extra entities to confuse targeting or leak).
 * - Non-conflicting: client fog/vignette yields to Darkness/Blindness/underwater effects and never widens existing fog.
 * - Guaranteed cleanup on victory, defeat, flee, despawn, disconnect, or server stop (explicit clear packet + 2.5s client failsafe).
 */
public final class DuelAmbience {
	private DuelAmbience() {}

	private static double groundY(ServerLevel lv, double x, double refY, double z) {
		int bx = (int) Math.floor(x), bz = (int) Math.floor(z), by = (int) Math.floor(refY);
		for (int dy = 5; dy >= -6; dy--) {
			BlockPos b = new BlockPos(bx, by + dy, bz);
			if (!lv.isLoaded(b)) return refY + 0.15;
			if (lv.getBlockState(b).getCollisionShape(lv, b).isEmpty()
					&& !lv.getBlockState(b.below()).getCollisionShape(lv, b.below()).isEmpty()) {
				return b.getY() + 0.15;
			}
		}
		return refY + 0.15;
	}

	private static void sendState(ServerLevel lv, Vec3 center, ServerPlayer owner, String kind, int col, boolean phase2, float pulse) {
		for (ServerPlayer q : lv.players()) {
			if (q.isRemoved() || !ServerPlayNetworking.canSend(q, BmPayload.ToClient.TYPE)) continue;
			double d = q.position().distanceTo(center);
			if (d > 60.0) continue;
			CompoundTag t = new CompoundTag();
			t.putString("screen", "duel_fx");
			t.putBoolean("on", true);
			t.putString("k", kind);
			t.putInt("c", col);
			t.putBoolean("p2", phase2);
			t.putFloat("d", (float) d);
			if (pulse > 0f) t.putFloat("pl", pulse);
			ServerPlayNetworking.send(q, new BmPayload.ToClient(t));
		}
	}

	/** Explicit cleanup packet sent on win, loss, flee, despawn, or stop — even if the player moved far away or died. */
	static void clear(ServerLevel lv, Vec3 center, ServerPlayer owner, boolean victory) {
		CompoundTag t = new CompoundTag();
		t.putString("screen", "duel_fx");
		t.putBoolean("on", false);
		t.putBoolean("v", victory);
		if (owner != null && !owner.isRemoved() && ServerPlayNetworking.canSend(owner, BmPayload.ToClient.TYPE)) {
			ServerPlayNetworking.send(owner, new BmPayload.ToClient(t));
		}
		if (lv != null && center != null) {
			for (ServerPlayer q : lv.players()) {
				if (q == owner || q.isRemoved() || !ServerPlayNetworking.canSend(q, BmPayload.ToClient.TYPE)) continue;
				if (q.position().distanceTo(center) <= 96.0) {
					ServerPlayNetworking.send(q, new BmPayload.ToClient(t));
				}
			}
		}
	}

	// ================================================================ DREAD SHADOW
	static void tickShadow(ServerLevel lv, Mob h, ServerPlayer owner, boolean raging, double tall) {
		Vec3 c = h.position();

		// 1) Low-hugging arena mist & rising ink/crimson wisps around the live moving boss
		if (Life.now % 3 == 0) {
			int count = raging ? 3 : 2;
			for (int i = 0; i < count; i++) {
				double ang = Rooms.rnd(628) / 100.0;
				double rad = 5.5 + Rooms.rnd(155) / 10.0; // 5.5..21 blocks
				double px = c.x + Math.cos(ang) * rad;
				double pz = c.z + Math.sin(ang) * rad;
				double py = groundY(lv, px, c.y, pz);
				// Gentle upward-drifting dark mist / ash / crimson dust
				lv.sendParticles(i == 0 ? ParticleTypes.ASH : ParticleTypes.SQUID_INK, px, py + 0.25, pz, 1, 0.25, 0.15, 0.25, 0.012);
				if (raging || i == 0) {
					int dc = (i % 2 == 0) ? 0x6A0B1E : 0x16050C;
					lv.sendParticles(new DustParticleOptions(dc, raging ? 1.25f : 1.05f), px, py + 0.4 + Rooms.rnd(14) * 0.08, pz, 1, 0.15, 0.2, 0.15, 0);
				}
			}
		}

		// 2) Phase 2: Subtle non-confusing ambient perimeter eye-glints high out in the mist (23..29 blocks away, pure particles, never a mob)
		if (raging && Life.now % 6 == 0) {
			int slot = (Life.now / 6) % 3;
			double baseAng = slot * (Math.PI * 2.0 / 3.0) + Life.now * 0.0025;
			Vec3 mid = (owner != null && owner.isAlive() && owner.level() == lv && owner.distanceTo(h) < 40)
				? c.lerp(owner.position(), 0.35) : c;
			double rad = 24.5 + (slot * 1.5);
			double gx = mid.x + Math.cos(baseAng) * rad;
			double gz = mid.z + Math.sin(baseAng) * rad;
			double gy = groundY(lv, gx, mid.y, gz) + 2.8 + Math.sin(Life.now * 0.05 + slot) * 0.35;
			// Vanish cleanly if any player moves near them (zero chance of mistaking for a target!)
			boolean tooClose = false;
			for (ServerPlayer q : lv.players()) {
				if (q.position().distanceToSqr(gx, gy, gz) < 14.0 * 14.0) { tooClose = true; break; }
			}
			if (!tooClose) {
				// Tangent perpendicular to radial vector facing inward toward fight midpoint
				double tx = -Math.sin(baseAng) * 0.18;
				double tz = Math.cos(baseAng) * 0.18;
				lv.sendParticles(new DustParticleOptions(0xFF1A3A, 0.65f), gx + tx, gy, gz + tz, 1, 0, 0, 0, 0);
				lv.sendParticles(new DustParticleOptions(0xFF1A3A, 0.65f), gx - tx, gy, gz - tz, 1, 0, 0, 0, 0);
				lv.sendParticles(ParticleTypes.SQUID_INK, gx, gy - 0.25, gz, 1, 0.12, 0.15, 0.12, 0.005);
			}
		}

		// 3) Client atmospheric fog & edge-vignette heartbeat (every 15 ticks = 0.75s)
		if (Life.now % 15 == 0) {
			sendState(lv, c, owner, "shadow", 0xD01838, raging, 0f);
		}
	}

	/** Subtle sculk-soul ember flicker + brief client edge-pulse on major Dread Shadow telegraphs. */
	static void pulseShadow(ServerLevel lv, Mob h, ServerPlayer owner, boolean raging) {
		Vec3 c = h.position();
		lv.sendParticles(ParticleTypes.SCULK_SOUL, c.x, c.y + 0.9, c.z, 10, 1.4, 0.8, 1.4, 0.035);
		sendState(lv, c, owner, "shadow", 0xD01838, raging, 0.85f);
	}

	/** Clean pale-gold/white mist wave clearing out when a Dread Shadow is defeated. */
	static void victoryShadow(ServerLevel lv, Vec3 at, ServerPlayer owner) {
		clear(lv, at, owner, true);
		for (int k = 1; k <= 6; k++) {
			final int step = k;
			Duo.later(k * 2, () -> {
				double rad = 2.0 + step * 2.1;
				int pts = 16;
				for (int i = 0; i < pts; i++) {
					double a = i * (Math.PI * 2.0 / pts) + step * 0.2;
					double px = at.x + Math.cos(a) * rad;
					double pz = at.z + Math.sin(a) * rad;
					double py = groundY(lv, px, at.y, pz) + 0.4 + step * 0.12;
					if (i % 2 == 0) lv.sendParticles(ParticleTypes.END_ROD, px, py, pz, 1, 0.12, 0.12, 0.12, 0.02);
					else lv.sendParticles(new DustParticleOptions(0xFFF4DC, 1.15f), px, py, pz, 1, 0.15, 0.15, 0.15, 0);
				}
				if (step == 2) lv.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 1.0, at.z, 16, 1.6, 0.5, 1.6, 0.06);
			});
		}
	}

	// ================================================================ ELITE VORN
	static void tickVorn(ServerLevel lv, Mob h, ServerPlayer owner, int col, boolean raging, double tall) {
		Vec3 c = h.position();

		// 1) Overhead orbital lock-on sky beam & rotating scan ring (y + 13..40, follows live boss smoothly, zero eye-level clutter)
		if (Life.now % 3 == 0) {
			double beamBase = c.y + Math.max(12.0, tall + 9.0);
			int coreCol = raging ? 0xE8FFFF : col;
			for (int i = 0; i < 6; i++) {
				double by = beamBase + i * 4.5 + ((Life.now * 0.35) % 4.5);
				lv.sendParticles(new DustParticleOptions(i % 2 == 0 ? col : coreCol, raging ? 1.55f : 1.3f),
					c.x, by, c.z, 1, 0.18, 0.3, 0.18, 0);
			}
			// Rotating geometric orbital scan ring hovering above the duel
			double ringY = beamBase - 0.5;
			double ringR = raging ? 5.2 : 3.8;
			double spin = Life.now * (raging ? 0.09 : 0.055);
			for (int i = 0; i < 4; i++) {
				double a = spin + i * (Math.PI * 0.5);
				lv.sendParticles(new DustParticleOptions(col, 1.05f),
					c.x + Math.cos(a) * ringR, ringY, c.z + Math.sin(a) * ringR, 1, 0.05, 0.05, 0.05, 0);
			}
		}

		// 2) Sparse floating anti-gravity debris lifting gently around the moving battlefield
		if (Life.now % 4 == 0) {
			int count = raging ? 3 : 2;
			for (int i = 0; i < count; i++) {
				double ang = Rooms.rnd(628) / 100.0;
				double rad = 4.5 + Rooms.rnd(125) / 10.0; // 4.5..17 blocks
				double px = c.x + Math.cos(ang) * rad;
				double pz = c.z + Math.sin(ang) * rad;
				double py = groundY(lv, px, c.y, pz) + 0.4 + Rooms.rnd(36) * 0.11;
				lv.sendParticles(new DustParticleOptions(col, 0.85f), px, py, pz, 1, 0.08, 0.15, 0.08, 0);
				if (i == 0 && (raging || Life.now % 8 == 0)) {
					lv.sendParticles(ParticleTypes.END_ROD, px, py + 0.2, pz, 1, 0.05, 0.08, 0.05, 0.015);
				}
			}
		}

		// 3) Phase 2: Subtle vertical ion arcs crackling out on the moving arena rim (15..22 blocks away)
		if (raging && Life.now % 10 == 0) {
			double ang = Rooms.rnd(628) / 100.0;
			double rad = 15.0 + Rooms.rnd(75) / 10.0;
			double ax = c.x + Math.cos(ang) * rad;
			double az = c.z + Math.sin(ang) * rad;
			double ay = groundY(lv, ax, c.y, az);
			for (int k = 0; k < 5; k++) {
				double jx = (Rooms.rnd(10) - 5) * 0.04;
				double jz = (Rooms.rnd(10) - 5) * 0.04;
				lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, ax + jx, ay + k * 1.25, az + jz, 1, 0.06, 0.1, 0.06, 0.02);
				if (k % 2 == 0) {
					lv.sendParticles(new DustParticleOptions(col, 1.15f), ax + jx, ay + k * 1.25, az + jz, 1, 0.05, 0.05, 0.05, 0);
				}
			}
		}

		// 4) Client atmospheric fog & edge-vignette heartbeat (every 15 ticks = 0.75s)
		if (Life.now % 15 == 0) {
			sendState(lv, c, owner, "vorn", col, raging, 0f);
		}
	}

	/** Brief tactical scan-pulse on major Elite Vorn moments (Phase 2 overload / orbital guns). */
	static void pulseVorn(ServerLevel lv, Mob h, ServerPlayer owner, int col, boolean raging) {
		sendState(lv, h.position(), owner, "vorn", col, raging, 0.8f);
	}

	/** Orbital sky beam snaps off and floating sparks drift downward on Elite Vorn defeat. */
	static void victoryVorn(ServerLevel lv, Vec3 at, int col, ServerPlayer owner) {
		clear(lv, at, owner, true);
		lv.playSound(null, at.x, at.y + 1.0, at.z, SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 0.85f, 0.75f);
		for (int k = 0; k < 5; k++) {
			final int step = k;
			Duo.later(k * 2, () -> {
				double yDrop = Math.max(0.4, 8.0 - step * 1.7);
				for (int i = 0; i < 8; i++) {
					double a = i * (Math.PI / 4.0) + step * 0.3;
					double r = 2.0 + step * 1.1;
					lv.sendParticles(new DustParticleOptions(col, 1.0f),
						at.x + Math.cos(a) * r, at.y + yDrop, at.z + Math.sin(a) * r, 1, 0.15, 0.15, 0.15, 0);
				}
				if (step == 0) lv.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 1.2, at.z, 14, 1.2, 0.5, 1.2, 0.05);
			});
		}
	}
}
