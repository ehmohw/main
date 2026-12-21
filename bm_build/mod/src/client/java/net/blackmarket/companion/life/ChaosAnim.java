package net.blackmarket.companion.life;

import com.mojang.math.Transformation;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Display;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.Set;

/**
 * 3.5i: 60 FPS client-side procedural animator for Follower #65 & Boss — The Gem of Chaos.
 * Animates the 7-part fractured crystal rig (core, body, glitched face, dual counter-rotating gyro rings,
 * jagged shard wings) around a single shared display anchor — zero datapack lag, zero model separation.
 * Armor Stand statues (bm.cxp_statue) are never animated and stay completely static.
 */
public final class ChaosAnim {
	private ChaosAnim() {}

	private static final float D = (float) Math.PI / 180f;

	public static Display.RenderState wrap(Display d, Display.RenderState rs) {
		if (rs == null) return rs;
		Set<String> tags = d.entityTags();
		if (!tags.contains("bm.cxp_part") || tags.contains("bm.cxp_statue")) return rs;

		final boolean over = tags.contains("bm.cxp_over");
		final boolean sit = tags.contains("bm.cxp_sit");
		final boolean boss = tags.contains("bm.cxp_boss");
		final int role = tags.contains("bm.cxp_core") ? 1
			: tags.contains("bm.cxp_body") ? 2
			: tags.contains("bm.cxp_face") ? 3
			: tags.contains("bm.cxp_ring1") ? 4
			: tags.contains("bm.cxp_ring2") ? 5
			: tags.contains("bm.cxp_wing_r") ? 6
			: tags.contains("bm.cxp_wing_l") ? 7 : 0;
		if (role == 0) return rs;

		var inner = rs.transformation();
		return new Display.RenderState(p -> apply(inner.get(p), role, over, sit, boss),
			rs.billboardConstraints(), rs.brightnessOverride(), rs.shadowRadius(), rs.shadowStrength(), rs.glowColorOverride());
	}

	private static Transformation apply(Transformation tr, int role, boolean over, boolean sit, boolean boss) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) return tr;
		float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		float t = (mc.level.getGameTime() % 100000L) + pt;

		float bob = sit ? 0.025f * (float) Math.sin(t * 0.08f)
			: (boss ? 0.14f : 0.085f) * (float) Math.sin(t * 0.13f);
		float sway = sit ? 0f : 3.5f * D * (float) Math.sin(t * 0.07f);

		Matrix4f m = new Matrix4f();
		switch (role) {
			case 1 -> { // Spinning void singularity core
				float pulse = 1.0f + (over ? 0.18f : 0.10f) * (float) Math.sin(t * 0.25f);
				float spd = over ? 1.7f : sit ? 0.4f : 1.0f;
				m.translate(0, bob, 0)
					.rotate(new Quaternionf().rotateY(t * 0.13f * spd).rotateX(t * 0.10f * spd).rotateZ(t * 0.08f * spd))
					.scale(pulse, pulse, pulse);
			}
			case 2 -> { // Fractured obsidian-crimson prism shell
				float sc = over ? 1.04f + 0.03f * (float) Math.sin(t * 0.28f) : 1.0f;
				m.translate(0, bob, 0).rotateZ(sway).scale(sc, sc, sc);
			}
			case 3 -> { // Glitched emoticon face plate (with subtle horizontal scanline glitch micro-twitch)
				float gx = (!sit && (t % 73f) < 2.2f) ? (((int) (t * 7) % 2 == 0) ? 0.032f : -0.032f) : 0f;
				float sc = over ? 1.04f + 0.03f * (float) Math.sin(t * 0.28f) : 1.0f;
				m.translate(gx, bob, 0).rotateZ(sway).scale(sc, sc, sc);
			}
			case 4 -> { // Outer obsidian gyro ring (locks vertically into Dread Seraph halo during Overdrive!)
				Quaternionf q = new Quaternionf();
				if (over) q.rotateX(84 * D).rotateZ(14 * D * (float) Math.sin(t * 0.06f)).rotateY(t * 0.14f);
				else if (sit) q.rotateX(5 * D).rotateY(t * 0.025f);
				else q.rotateX(28 * D).rotateZ(18 * D).rotateY(t * 0.075f);
				m.translate(0, bob, 0).rotate(q);
			}
			case 5 -> { // Inner counter-rotating gyro ring (orthogonal Seraph cross in Overdrive!)
				Quaternionf q = new Quaternionf();
				if (over) q.rotateZ(84 * D).rotateX(14 * D * (float) Math.cos(t * 0.06f)).rotateY(-t * 0.16f);
				else if (sit) q.rotateX(-5 * D).rotateY(-t * 0.03f);
				else q.rotateX(-32 * D).rotateZ(-24 * D).rotateY(-t * 0.095f);
				m.translate(0, bob, 0).rotate(q);
			}
			case 6 -> { // Right jagged shard wing
				float flap = sit ? -22 * D : (over ? (14f + 12f * (float) Math.sin(t * 0.24f)) * D : (11f * (float) Math.sin(t * 0.12f)) * D);
				float lift = sit ? -10 * D : (5f * (float) Math.cos(t * 0.12f)) * D;
				m.translate(0, bob, 0).rotateZ(sway + lift).rotateY(-flap);
			}
			case 7 -> { // Left jagged shard wing
				float flap = sit ? -22 * D : (over ? (14f + 12f * (float) Math.sin(t * 0.24f)) * D : (11f * (float) Math.sin(t * 0.12f)) * D);
				float lift = sit ? -10 * D : (5f * (float) Math.cos(t * 0.12f)) * D;
				m.translate(0, bob, 0).rotateZ(sway - lift).rotateY(flap);
			}
			default -> { return tr; }
		}
		return new Transformation(m.mul(tr.getMatrix()));
	}
}
