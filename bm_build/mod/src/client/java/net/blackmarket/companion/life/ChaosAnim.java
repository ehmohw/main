package net.blackmarket.companion.life;

import com.mojang.math.Transformation;
import net.blackmarket.companion.mixin.ItemDisplayAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Display;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/**
 * 3.5l: Guaranteed 60 FPS client-side procedural animator for Follower #65 & Boss — The Gem of Chaos.
 * Reads synced CustomData {cx: role, st: stateBits} directly from the ItemDisplay's synced ItemStack
 * (because Minecraft never syncs server entityTags() to the client!).
 *
 * Roles:
 *   1 = body   (Gothic Dread Spire obelisk)
 *   2 = eye    (Abyssal Slit-Eye — shares exact body matrix so zero separation/clipping)
 *   3 = crown  (Tilted broken orbiting Dread Crystal Needles)
 *   4 = wing_r (Crescent-Scythe Crystal Pinions, right)
 *   5 = wing_l (Crescent-Scythe Crystal Pinions, left)
 *   6 = shard  (Flying spinning Entropy Fracture crystal dagger projectile)
 *   7 = crystal (Floating pulsing Unstable Crystal)
 *   0 / missing = static (e.g. Armor Stand statue — never animated!)
 */
public final class ChaosAnim {
	private ChaosAnim() {}

	private static final float D = (float) Math.PI / 180f;

	// State bitmask constants (shared with ChaosGem.java)
	public static final int ST_SIT       = 1 << 0;
	public static final int ST_WALK      = 1 << 1;
	public static final int ST_ATK       = 1 << 2;
	public static final int ST_HAPPY     = 1 << 3;
	public static final int ST_DANCE     = 1 << 4;
	public static final int ST_OVERDRIVE = 1 << 5;
	public static final int ST_BOSS      = 1 << 6;

	public static Display.RenderState wrap(Display d, Display.RenderState rs) {
		if (rs == null || !(d instanceof Display.ItemDisplay id)) return rs;
		ItemStack st = ((ItemDisplayAccess) id).bm$item();
		if (st == null || st.isEmpty()) return rs;
		CustomData cd = st.get(DataComponents.CUSTOM_DATA);
		if (cd == null) return rs;
		var tag = cd.copyTag();
		int role = tag.getIntOr("cx", 0);
		if (role <= 0) return rs;
		int state = tag.getIntOr("st", 0);
		int seed = d.getId();

		var inner = rs.transformation();
		if (role == 6) {
			return new Display.RenderState(p -> applyShard(inner.get(p), seed),
				rs.billboardConstraints(), rs.brightnessOverride(), rs.shadowRadius(), rs.shadowStrength(), rs.glowColorOverride());
		}
		if (role == 7) {
			return new Display.RenderState(p -> applyCrystal(inner.get(p), seed),
				rs.billboardConstraints(), rs.brightnessOverride(), rs.shadowRadius(), rs.shadowStrength(), rs.glowColorOverride());
		}
		return new Display.RenderState(p -> applyRig(inner.get(p), role, state, seed),
			rs.billboardConstraints(), rs.brightnessOverride(), rs.shadowRadius(), rs.shadowStrength(), rs.glowColorOverride());
	}

	private static Transformation applyShard(Transformation tr, int seed) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) return tr;
		float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		float t = (mc.level.getGameTime() % 100000L) + pt + (seed & 31);
		Matrix4f m = new Matrix4f()
			.rotate(new Quaternionf().rotateX(75f * D).rotateY(t * 0.55f).rotateZ(t * 0.35f));
		return new Transformation(m.mul(tr.getMatrix()));
	}

	private static Transformation applyCrystal(Transformation tr, int seed) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) return tr;
		float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		float t = (mc.level.getGameTime() % 100000L) + pt + (seed & 31);
		float bob = 0.09f * (float) Math.sin(t * 0.14f);
		float pulse = 0.88f + 0.09f * (float) Math.sin(t * 0.24f);
		Matrix4f m = new Matrix4f().translate(0f, bob, 0f).rotateY(t * 0.11f).scale(pulse, pulse, pulse);
		return new Transformation(m.mul(tr.getMatrix()));
	}

	/** (3.5y) the pose a part is leaving, and when it left: the owner - it sat "waaaay too fast", every part there in one frame */
	private static final class Ease { int now, from; float at = -1e9f; }
	private static final java.util.Map<Integer, Ease> EASE = new java.util.HashMap<>();

	private static Transformation applyRig(Transformation tr, int role, int state, int id) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) return tr;
		float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		float t = (mc.level.getGameTime() % 100000L) + pt;

		if (EASE.size() > 400) EASE.clear();
		Ease e = EASE.get(id);
		if (e == null) { e = new Ease(); e.now = e.from = state; EASE.put(id, e); }
		if (e.now != state) { e.from = e.now; e.now = state; e.at = t; }
		float over = ((e.from ^ e.now) & ST_SIT) != 0 ? 36f : (e.now & ST_ATK) != 0 ? 4f : 10f, k = (t - e.at) / over;
		Matrix4f to = pose(role, state, t);
		if (to == null) return tr;
		if (k >= 0f && k < 1f) {
			k = k * k * (3f - 2f * k);
			to = new Matrix4f(new Transformation(pose(role, e.from, t)).slerp(new Transformation(to), k).getMatrix());
		}
		return new Transformation(to.mul(tr.getMatrix()));
	}

	private static Matrix4f pose(int role, int state, float t) {
		boolean sit   = (state & ST_SIT) != 0;
		boolean walk  = (state & ST_WALK) != 0;
		boolean atk   = (state & ST_ATK) != 0;
		boolean happy = (state & ST_HAPPY) != 0;
		boolean dance = (state & ST_DANCE) != 0;
		boolean over  = (state & ST_OVERDRIVE) != 0;
		boolean boss  = (state & ST_BOSS) != 0;

		// Distinct sinuous levitation bob
		float bob;
		if (sit)        bob = 0.035f * (float) Math.sin(t * 0.032f);
		else if (dance) bob = 0.14f * Math.abs((float) Math.sin(t * 0.25f));
		else if (happy) bob = 0.14f * (float) Math.sin(t * 0.28f) + 0.08f;
		else if (atk)   bob = 0.08f * (float) Math.sin(t * 0.42f) + 0.06f;
		else            bob = (boss ? 0.18f : over ? 0.12f : 0.095f) * (float) Math.sin(t * (over ? 0.13f : 0.10f));

		// Expressive spire posture (pitch, roll, joyous spin, Overdrive pulse)
		float pitch = sit   ? (4f * D)
			: atk   ? (22f * D * (float) Math.sin(t * 0.40f))
			: walk  ? (17f * D)
			: dance ? (8f * D * (float) Math.cos(t * 0.25f))
			: (3.5f * D * (float) Math.cos(t * 0.075f));

		float roll = sit   ? 0f
			: dance ? (13f * D * (float) Math.sin(t * 0.25f))
			: happy ? (9f * D * (float) Math.sin(t * 0.30f))
			: (4.2f * D * (float) Math.sin(t * 0.068f));

		float spinY = happy ? (t * 0.32f)
			: dance ? (18f * D * (float) Math.sin(t * 0.125f))
			: 0f;

		float pulse = over ? (1.0f + 0.038f * (float) Math.sin(t * 0.24f)) : 1.0f;

		Matrix4f m = new Matrix4f();
		switch (role) {
			case 1, 2 -> {
				// Spire body & Abyssal Eye share exact transform -> eye never drifts or clips!
				m.translate(0f, bob, 0f)
					.rotateY(spinY)
					.rotateX(pitch)
					.rotateZ(roll)
					.scale(pulse, pulse, pulse);
			}
			case 3 -> {
				// Broken tilted orbiting Dread Crown of 6 crystal needles
				float spd = sit ? 0.006f : atk ? 0.24f : over ? 0.14f : walk ? 0.11f : dance ? 0.16f : 0.07f;
				float tiltX = sit ? (4f * D) : (over ? 26f : 18f) * D;
				float tiltZ = sit ? 0f : (14f * D) * (float) Math.sin(t * 0.055f);
				float cSc = sit ? 0.82f : over ? 1.12f : 1.0f;
				m.translate(0f, bob + (sit ? -0.05f : 0.04f), 0f)
					.rotateX(tiltX)
					.rotateZ(tiltZ)
					.rotateY(-t * spd) // counter-orbiting!
					.scale(cSc, cSc, cSc);
			}
			case 4, 5 -> {
				// Crescent-Scythe Crystal Pinions (right=4, left=5)
				float sign = (role == 4) ? 1f : -1f;
				float flareY, sweepZ, floatY;
				if (sit) {
					// Fold inward cleanly around the spire into a protective diamond cocoon!
					flareY = -44f + 2.5f * (float) Math.sin(t * 0.032f);
					sweepZ = -18f;
					floatY = -0.04f;
				} else if (atk) {
					// Dramatic flared Dread scythe fan on attack!
					flareY = 26f + 16f * (float) Math.sin(t * 0.40f);
					sweepZ = 16f;
					floatY = 0.06f;
				} else if (dance) {
					// Alternating rhythmic wing dip!
					flareY = 8f + 22f * (float) Math.sin(t * 0.25f + (role == 4 ? 0f : (float) Math.PI));
					sweepZ = 12f * (float) Math.cos(t * 0.25f);
					floatY = 0.05f * (float) Math.sin(t * 0.25f);
				} else if (walk) {
					// Swept sleekly backward like crystal jet-blades while gliding!
					flareY = -24f + 10f * (float) Math.sin(t * 0.22f);
					sweepZ = -8f;
					floatY = 0.02f * (float) Math.cos(t * 0.22f);
				} else if (over) {
					// Majestic wide energized Overdrive pinions!
					flareY = 14f + 15f * (float) Math.sin(t * 0.16f);
					sweepZ = 10f + 6f * (float) Math.cos(t * 0.16f);
					floatY = 0.04f * (float) Math.sin(t * 0.16f);
				} else {
					// Serene rhythmic hovering pinion arc!
					flareY = 2f + 14f * (float) Math.sin(t * 0.105f);
					sweepZ = 5f * (float) Math.cos(t * 0.105f);
					floatY = 0.03f * (float) Math.cos(t * 0.105f);
				}
				m.translate(0f, bob + floatY, 0f)
					.rotateY(spinY)
					.rotateX(pitch * 0.45f)
					.rotateZ(roll + sign * sweepZ * D)
					.rotateY(sign * flareY * D);
			}
			default -> { return null; }
		}
		return m;
	}
}
