package net.blackmarket.companion.life;

import com.mojang.math.Transformation;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Display;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.Set;

/**
 * 3.5k: Silky 60 FPS client-side animator for Follower #65 & Boss — The Gem of Chaos.
 * Animates the 5-part sculpted crystal rig matching The Gem of Creativity's architecture:
 *   1. body   (233-facet brilliant-cut Dread gemstone)
 *   2. face   (flush 32x32 glowing emoticon — shares exact body matrix so zero separation/clipping!)
 *   3. halo   (8 orbiting diamond crystals)
 *   4. wing_r (33 sculpted crystalline feathers, right)
 *   5. wing_l (33 sculpted crystalline feathers, left)
 * Also animates spinning flying attack shards (bm.cxshard) and unstable crystals (bm.cxcrys).
 * Armor Stand statues (bm.cxp_statue) remain completely static.
 */
public final class ChaosAnim {
	private ChaosAnim() {}

	private static final float D = (float) Math.PI / 180f;

	public static Display.RenderState wrap(Display d, Display.RenderState rs) {
		if (rs == null) return rs;
		Set<String> tags = d.entityTags();

		// Flying spinning Entropy Fracture shard projectile
		if (tags.contains("bm.cxshard")) {
			var inner = rs.transformation();
			int seed = d.getId();
			return new Display.RenderState(p -> applyShard(inner.get(p), seed),
				rs.billboardConstraints(), rs.brightnessOverride(), rs.shadowRadius(), rs.shadowStrength(), rs.glowColorOverride());
		}

		// Floating Unstable Crystal
		if (tags.contains("bm.cxcrys")) {
			var inner = rs.transformation();
			int seed = d.getId();
			return new Display.RenderState(p -> applyCrystal(inner.get(p), seed),
				rs.billboardConstraints(), rs.brightnessOverride(), rs.shadowRadius(), rs.shadowStrength(), rs.glowColorOverride());
		}

		if (!tags.contains("bm.cxp_part") || tags.contains("bm.cxp_statue")) return rs;

		final int role = tags.contains("bm.cxp_body") ? 1
			: tags.contains("bm.cxp_face") ? 2
			: tags.contains("bm.cxp_halo") ? 3
			: tags.contains("bm.cxp_wing_r") ? 4
			: tags.contains("bm.cxp_wing_l") ? 5 : 0;
		if (role == 0) return rs;

		final boolean sit = tags.contains("bm.cxp_sit");
		final boolean walk = tags.contains("bm.cxp_walk");
		final boolean atk = tags.contains("bm.cxp_atk");
		final boolean happy = tags.contains("bm.cxp_happy");
		final boolean dance = tags.contains("bm.cxp_dance");
		final boolean over = tags.contains("bm.cxp_over");
		final boolean boss = tags.contains("bm.cxp_boss");

		var inner = rs.transformation();
		return new Display.RenderState(p -> apply(inner.get(p), role, sit, walk, atk, happy, dance, over, boss),
			rs.billboardConstraints(), rs.brightnessOverride(), rs.shadowRadius(), rs.shadowStrength(), rs.glowColorOverride());
	}

	private static Transformation applyShard(Transformation tr, int seed) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) return tr;
		float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		float t = (mc.level.getGameTime() % 100000L) + pt + (seed & 31);
		Matrix4f m = new Matrix4f()
			.rotate(new Quaternionf().rotateX(65f * D).rotateY(t * 0.45f).rotateZ(t * 0.32f));
		return new Transformation(m.mul(tr.getMatrix()));
	}

	private static Transformation applyCrystal(Transformation tr, int seed) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) return tr;
		float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		float t = (mc.level.getGameTime() % 100000L) + pt + (seed & 31);
		float bob = 0.08f * (float) Math.sin(t * 0.14f);
		float pulse = 0.85f + 0.08f * (float) Math.sin(t * 0.25f);
		Matrix4f m = new Matrix4f().translate(0, bob, 0).rotateY(t * 0.10f).scale(pulse, pulse, pulse);
		return new Transformation(m.mul(tr.getMatrix()));
	}

	private static Transformation apply(Transformation tr, int role, boolean sit, boolean walk, boolean atk, boolean happy, boolean dance, boolean over, boolean boss) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) return tr;
		float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		float t = (mc.level.getGameTime() % 100000L) + pt;

		// Smooth graceful hover bob (zero abrupt snapping!)
		float bob;
		if (sit) {
			bob = 0.022f * (float) Math.sin(t * 0.065f);
		} else if (dance) {
			bob = 0.11f * Math.abs((float) Math.sin(t * 0.24f));
		} else if (happy) {
			bob = 0.12f * (float) Math.sin(t * 0.28f) + 0.06f;
		} else if (atk) {
			bob = 0.06f * (float) Math.sin(t * 0.35f) + 0.05f;
		} else {
			float amp = boss ? 0.14f : (over ? 0.095f : 0.075f);
			float spd = over ? 0.135f : 0.105f;
			bob = amp * (float) Math.sin(t * spd);
		}

		// Smooth tilt, lean, and joyous motion shared between body & face
		float roll = sit ? 0f
			: dance ? (11f * D * (float) Math.sin(t * 0.24f))
			: happy ? (8f * D * (float) Math.sin(t * 0.32f))
			: (2.8f * D * (float) Math.sin(t * 0.065f));
		float pitch = sit ? (5f * D)
			: atk ? (14f * D)
			: walk ? (11f * D)
			: (2.5f * D * (float) Math.cos(t * 0.08f));
		float spinY = happy ? (12f * D * (float) Math.sin(t * 0.35f))
			: dance ? (14f * D * (float) Math.cos(t * 0.12f)) : 0f;
		float breathe = over ? (1.0f + 0.025f * (float) Math.sin(t * 0.22f)) : 1.0f;

		Matrix4f m = new Matrix4f();
		switch (role) {
			case 1, 2 -> {
				// Body (233 facets) and Face (32x32 emoticon) use the EXACT SAME transform -> zero drift or clipping!
				m.translate(0f, bob, 0f)
					.rotateY(spinY)
					.rotateX(pitch)
					.rotateZ(roll)
					.scale(breathe, breathe, breathe);
			}
			case 3 -> {
				// 8-diamond orbiting halo crown
				float hSpd = sit ? 0.022f : atk ? 0.19f : over ? 0.12f : dance ? 0.14f : 0.065f;
				float hTiltX = sit ? 3f * D : (over ? 11f * D : 7f * D) * (float) Math.sin(t * 0.055f);
				float hTiltZ = sit ? 0f : (over ? 11f * D : 7f * D) * (float) Math.cos(t * 0.055f);
				float hY = bob + (sit ? -0.04f : (over ? 0.06f : 0.03f));
				float hSc = sit ? 0.85f : (over ? 1.08f : 1.0f);
				m.translate(0f, hY, 0f)
					.rotateX(hTiltX)
					.rotateZ(hTiltZ)
					.rotateY(t * hSpd)
					.scale(hSc, hSc, hSc);
			}
			case 4, 5 -> {
				// 33-feather sculpted crystalline wings (right=4, left=5) — smooth natural avian-crystal beat!
				float sign = (role == 4) ? 1f : -1f;
				float flapDeg, sweepDeg, liftDeg;
				if (sit) {
					// Neatly folded back in calm resting stance
					flapDeg = -28f + 1.8f * (float) Math.sin(t * 0.065f);
					sweepDeg = -14f;
					liftDeg = -8f;
				} else if (atk) {
					// Dramatic flared Dread wings during shard cast
					flapDeg = 18f + 14f * (float) Math.sin(t * 0.36f);
					sweepDeg = 8f;
					liftDeg = 10f;
				} else if (dance) {
					// Bouncy joyful rhythm wing beat
					flapDeg = 6f + 18f * (float) Math.sin(t * 0.24f);
					sweepDeg = 4f * (float) Math.cos(t * 0.24f);
					liftDeg = 6f * (float) Math.sin(t * 0.24f);
				} else if (walk) {
					// Swept back aerodynamic glide while following
					flapDeg = -12f + 12f * (float) Math.sin(t * 0.20f);
					sweepDeg = -10f;
					liftDeg = 4f * (float) Math.cos(t * 0.20f);
				} else if (over) {
					// Majestic energized Overdrive wing beat
					flapDeg = 6f + 14f * (float) Math.sin(t * 0.16f);
					sweepDeg = 4f;
					liftDeg = 5f * (float) Math.cos(t * 0.16f);
				} else {
					// Graceful calm hovering wing float
					flapDeg = -2f + 11f * (float) Math.sin(t * 0.115f);
					sweepDeg = 0f;
					liftDeg = 3.5f * (float) Math.cos(t * 0.115f);
				}
				m.translate(0f, bob, 0f)
					.rotateY(spinY)
					.rotateX(pitch * 0.5f)
					.rotateZ(roll + sign * liftDeg * D)
					.rotateY(sign * (-flapDeg + sweepDeg) * D);
			}
			default -> { return tr; }
		}
		return new Transformation(m.mul(tr.getMatrix()));
	}
}
