package net.blackmarket.companion.life;

import com.mojang.math.Transformation;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * 6.0: AXIOM ON THE MOVE. The owner: "Would love to see some more dynamic movement for Axiom as well. Slow, powerful leg movements as he walks, kicking up particulates." Its legs, drawn every frame from the ground up: each foot stays exactly where it's put while the body goes over it, comes up high and slow,
 * hangs, and drops. The knee goes where the foot and the hip need it. As one lands, the turret sinks on its springs and the ground jumps. In the air (its shins are jet_art's then) the bells swing round to push it whichever way it's going, and it leans and banks into it. When the pack has it doing something
 * else (a blow, its guns, sat down), that's what's seen, eased into and out of.
 */
public final class Stomp {
	private static final float SCREW_Y = -15.7f, SCREW_Z = 6.25f;          // (axiom4_art: how far the engine's middle is from the screw's)
	private Stomp() {}
	private static final float D = (float) Math.PI / 180f;
	private static final boolean DBG = Boolean.getBoolean("bmcompanion.gait");
	private static final String[] LEG = { "fr", "fl", "br", "bl" };
	private static final float[] BEAT = { 0f, 0.5f, 0.57f, 0.07f };                       // (corner to corner, the back one a shade after)
	private static final float DOWN = 0.66f;                                                // (how much of a stride a foot's on the ground)
	private static final class Two { float x, v; void to(float t, float w, float dt) { int n = Math.max(1, (int) Math.ceil(dt * 120)); float h = Math.min(dt, .2f) / n; for (int i = 0; i < n; i++) { v += ((t - x) * w * w - 2 * w * v) * h; x += v * h; } } void set(float t) { x = t; v = 0; } }
	private static final class St { float jaw; float key = -1, last = -1000, phase, yaw, turn, w, go, fly, sink, sinkV, puff, hangT = 1; double px, py, pz; boolean init; int grip; final Two big = new Two(), vx = new Two(), vy = new Two(), vz = new Two(), tn = new Two(); final boolean[] up = new boolean[4]; final Map<Integer, Transformation> out = new HashMap<>(); final Map<String, Vector3f> rest = new HashMap<>(), here = new HashMap<>();
		final Quaternionf hang = new Quaternionf(), hangFrom = new Quaternionf(), all = new Quaternionf(), stunt = new Quaternionf(); float hoist; final float[] rise = new float[4]; final Vector3f allO = new Vector3f(), mid = new Vector3f(), bob = new Vector3f(); final Quaternionf rock = new Quaternionf(), legQ = new Quaternionf(); final Vector3f legO = new Vector3f(); float d = Grip.MID, dFrom = Grip.MID; }
	private static final Map<Integer, St> ALL = new HashMap<>();

	static Display.RenderState wrap(Display d, int host, Display.RenderState rs) {
		if (rs == null) return null; var mc = Minecraft.getInstance(); if (mc.level == null || !(mc.level.getEntity(host) instanceof LivingEntity h) || !h.isAlive()) return rs; int id = d.getId();
		return new Display.RenderState(p -> {
			Transformation was = rs.transformation().get(p);
			try {
				St s = ALL.computeIfAbsent(host, k -> new St()); float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false), now = ClientLife.now(pt); if (s.key != now) { s.key = now; frame(mc, h, host, s, now, pt); }
				Transformation got = s.out.get(id); return got == null ? was : new Transformation(got.translation(), got.leftRotation(), got.scale().x() > 1.01f || got.scale().x() < .99f ? got.scale() : was.scale(), was.rightRotation());
			} catch (Exception e) { return was; }
		}, rs.billboardConstraints(), rs.brightnessOverride(), rs.shadowRadius(), rs.shadowStrength(), rs.glowColorOverride());
	}
	private static float ease(float t) { t = Math.clamp(t, 0f, 1f); return t * t * (3 - 2 * t); }
	private static float to(float a, float b, float k) { return a + (b - a) * Math.min(1, k); }

	/** what it's in the middle of (life/AxiomFight's moves, and its own fun): how the turret goes, where each foot goes, how much of a hold each has on the ground, and the lot of it turned over */
	private static final class Act { float jaw, grow = -1; float yaw, pitch, roll, x, y, z, guns, spin, shinSpin, run, brace; final float[] air = new float[4]; final Vector3f[] foot = { new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f() }; final Quaternionf over = new Quaternionf(); float overY; boolean aim, hoverFlame; }
	private static float in(float t, float a, float b) { return ease((t - a) / (b - a)); }
	private static float bell(float t, float a, float b, float c, float d) { return Math.min(in(t, a, b), 1 - in(t, c, d)); }
	private static float back(float t) { t = Math.clamp(t, 0f, 1f); float c = 1.9f, q = t - 1; return 1 + (c + 1) * q * q * q + c * q * q; }          // (past it, and back)
	private static void foot(Act a, int i, float air, float x, float y, float z) { a.air[i] = Math.max(a.air[i], air); a.foot[i].add(x * air, y * air, z * air); }
	/** t: ticks in; n: how long it is. Feet in its own units (a sixteenth of a small one's block), about where they stand; side: +1 its left */
	private static Act act(String g, float t, float n, float now) {
		Act a = new Act(); float u = Math.clamp(t / Math.max(1, n), 0f, 1f), end = 1 - in(t, n - 5, n), sh = Mth.sin(now * 2.7f);
		switch (g) {
			case "ax_jabr", "ax_jabl" -> { int i = g.endsWith("r") ? 0 : 1; float s = i == 0 ? 1 : -1, w = bell(t, 0, 4, 4.5f, 6), k = bell(t, 4.5f, 6.5f, 9, 14); a.yaw = s * (-26 * w + 34 * k); a.pitch = -5 * w + 9 * k; a.roll = s * 6 * w; a.y = -3.4f * w - 1.5f * k; a.z = -4 * w + 8 * k; foot(a, i, Math.max(w, k), s * 3 * k, 9 * w + 13 * k, -9 * w + 25 * k); }
			case "ax_upper" -> { float w = bell(t, 0, 6, 7, 9), k = bell(t, 7.5f, 10, 15, 21); a.pitch = 17 * w - 46 * k; a.y = -6.5f * w + 9 * k; a.z = -3 * w + 4 * k; for (int i = 0; i < 2; i++) { float s = i == 0 ? 1 : -1; foot(a, i, Math.max(w * .4f, k), s * 4 * k, 3 * w + 27 * k, -6 * w + 15 * k); } a.brace = k; }
			case "ax_spin" -> { float w = bell(t, 0, 5, 5, 8), k = bell(t, 4, 7, 19, 24); a.over.rotateY(-(float) Math.PI * 4 * in(t, 4, 21) + .5f * w); a.y = -5 * w + 4 * k; a.roll = 6 * k; for (int i = 0; i < 4; i++) { float s = i % 2 == 0 ? -1 : 1, f = i < 2 ? 1 : -1; foot(a, i, k, s * 11, 11, f * 11); } }
			case "ax_slam" -> { float w = bell(t, 0, 5, 6, 8), h = Math.clamp((t - 6.5f) / 12, 0f, 1f), k = 4 * h * (1 - h), l = bell(t, 18, 19, 22, 30); a.y = -7 * w + 40 * k - 6 * l; a.pitch = -24 * bell(t, 7, 10, 12, 16) + 20 * bell(t, 13, 16, 18, 21); a.brace = l; for (int i = 0; i < 4; i++) foot(a, i, h > 0 && h < 1 ? Math.min(1, k * 3) : 0, 0, i < 2 ? 9 : 3, i < 2 ? 5 : -5); }
			case "ax_rush" -> { float w = bell(t, 0, 4, 5, 7), k = bell(t, 4, 6, 14, 20); a.pitch = -8 * w + 17 * k; a.z = -6 * w + 5 * k; a.y = -3 * w - 3 * k; a.run = k; }
			case "ax_boat" -> {                                                                  // (6.5: legs out on either side of him, flat to the water, the back ones trailing; and he rides up at the bow)
				float k = in(t, 0, 12); a.y = -9f * k + .5f * k * Mth.sin(now * .13f); a.pitch = -5.5f * k + 1.4f * k * Mth.sin(now * .11f); a.roll = 1.8f * k * Mth.sin(now * .083f); a.brace = .5f * k; for (int i = 0; i < 4; i++) foot(a, i, k, i % 2 == 0 ? -4 : 4, 7.5f + .8f * Mth.sin(now * .15f + i), i < 2 ? 6 : -9);
			}
			case "ax_sub" -> { float k = in(t, 0, 12); a.y = -3 * k; a.pitch = 1.5f * k * Mth.sin(now * .07f); a.roll = 2.2f * k * Mth.sin(now * .05f); for (int i = 0; i < 4; i++) foot(a, i, k, i % 2 == 0 ? 3.5f : -3.5f, 11 + .5f * Mth.sin(now * .1f + i), i < 2 ? -5 : -12); }                       // (all four tucked up under him, and back)
			case "ax_fire" -> { a.guns = Math.min(back((t + 6) / 7), 1); a.aim = true; a.y = -3f; a.brace = .6f; a.spin = t * 40; float r = Math.max(0, 1 - (t % 2) / 1.6f); a.z = -1.1f * r; a.pitch = -1.6f * r; a.yaw = 1.2f * r * (((int) (t / 2)) % 2 == 0 ? 1 : -1); }                              // (6.5: held, with you up)
			case "ax_guns" -> { a.guns = Math.min(back(t / 7), end); a.aim = true; a.y = -4.5f * bell(t, 0, 6, n - 6, n); a.brace = a.guns; a.spin = t * 40; float r = t > 9 && t < n - 4 ? Math.max(0, 1 - (t % 3) / 2.4f) : 0; a.z = -1.6f * r; a.pitch = -2.5f * r; a.yaw = 1.6f * r * (((int) (t / 3)) % 2 == 0 ? 1 : -1); }
			case "ax_rear" -> { float w = bell(t, 0, 4, 4, 7), k = bell(t, 5, 12, 18, 21), l = bell(t, 20, 21.5f, 25, 34); a.pitch = 7 * w - 40 * k + 11 * l; a.y = -4 * w + 8 * k - 5 * l; a.z = -4 * k + 3 * l; a.brace = Math.max(k, l); for (int i = 0; i < 2; i++) { float s = i == 0 ? -1 : 1; foot(a, i, k, s * 3, 24 + sh * k, 11); } }
			case "ax_brace" -> { float k = bell(t, 0, 7, n - 8, n); a.y = -5 * k; a.brace = k * 1.6f; a.x = .35f * sh * k; a.pitch = -5 * k; a.roll = .8f * Mth.sin(now * 3.9f) * k; }
			case "ax_flurry" -> { float k = bell(t, 0, 4, n - 6, n); a.y = -3 * k; a.pitch = 4 * k; int q = (int) ((t - 4) / 5); float h = (t - 4) - q * 5; if (t > 4 && q < 6) { int i = q % 2; float s = i == 0 ? 1 : -1, w = bell(h, 0, 1.6f, 1.6f, 2.6f), j = bell(h, 2, 3.6f, 3.9f, 5) * (q == 5 ? 1.25f : 1); a.yaw = s * (-18 * w + 26 * j); a.z = 5 * j; foot(a, i, Math.max(w, j), 0, 8 * w + 12 * j, -6 * w + 23 * j); } a.x = .25f * sh * k; }
			case "ax_breath" -> { float k = bell(t, 0, 7, n - 8, n); a.pitch = 10 * k - 14 * bell(t, 30, 33, 35, 38); a.yaw = k * (42 - 84 * in(t, 8, 31)); a.y = -4 * k; a.brace = k; a.x = .3f * sh * k; }
			case "ax_meteor" -> { float w = bell(t, 0, 8, 8.5f, 10), h = in(t, 8.5f, 18), d = in(t, 34, 40); a.y = -8 * w + 520 * h * (1 - d * d * d); if (t > 40) a.y = -8 * bell(t, 40, 40.5f, 43, 51); a.brace = bell(t, 40, 41, 44, 52); a.over.rotateY((float) Math.PI * 6 * in(t, 10, 40)); for (int i = 0; i < 4; i++) foot(a, i, t > 9 && t < 40 ? 1 : 0, i % 2 == 0 ? 3 : -3, t < 30 ? 6 : 2, i < 2 ? -4 : 4); }
			case "ax_pet" -> {                                                                   // (6.4b, the owner: "I. Can't. Pet. Mega. Axiom!!": right down to you, brow first; he leans into it; and a back foot goes, as a dog's does)
				float k = bell(t, 0, 10, n - 12, n), q = bell(t, 12, 16, n - 16, n - 12); a.y = -9.5f * k; a.z = 3.5f * k; a.pitch = 13 * k + 1.5f * q * Mth.sin(now * 1.1f); a.roll = 7 * q * Mth.sin(now * .32f); a.yaw = 5 * q * Mth.sin(now * .32f + 1); a.brace = .9f * k; a.jaw = .16f * q * (1 + Mth.sin(now * 1.4f)); a.x = .35f * q * Mth.sin(now * 2.8f);
				foot(a, 2, q * (.45f + .45f * Mth.sin(now * 2.2f)), 0, 4.5f, -1);
			}
			case "ax_ram" -> { float k = in(t, 0, 10); a.pitch = 15 * k + 2.5f * k * Mth.sin(now * .9f); a.y = -3.2f * k; a.z = -3.5f * k; }                              // (head down, horns first)
			case "ax_charge" -> { float k = in(t, 0, 30); a.y = -10.5f * k; a.brace = k * 1.7f; a.x = .5f * sh * k * k; a.roll = .7f * k * Mth.sin(now * 3.3f); a.pitch = -4 * k; }
			case "ax_launch" -> { float k = bell(t, 0, 1.5f, 5, n); a.pitch = -12 * k; a.y = 4 * k; for (int i = 0; i < 4; i++) foot(a, i, bell(t, 0, 1, n - 6, n), 0, -5, i < 2 ? -9 : -13); }
			case "ax_land" -> { float l = bell(t, 0, 1, 3, n); a.y = -9 * l; a.brace = l * 1.5f; a.pitch = 6 * l; }
			case "ax_dive" -> { float k = in(t, 0, 7); a.pitch = 0; for (int i = 0; i < 4; i++) foot(a, i, k, i % 2 == 0 ? 5 : -5, 15, i < 2 ? -6 : 6); a.over.rotateY(now * .35f * k); }
			// (6.9, the owner: "launches himself up, folding his legs and turning them parallel, then firing his boosters so he rotates quickly": two to a side, straight out, like the blades of a thing you'd stay away from)
			case "ax_dspin" -> { float w = bell(t, 0, 8, 9, 11), k = in(t, 12, 22), s = t < 16 ? 0 : t < 40 ? (t - 16) * (t - 16) * .018f : 10.4f + (t - 40) * .95f; a.y = -8 * w; a.x = .5f * sh * w; a.brace = w * 1.5f; for (int i = 0; i < 4; i++) foot(a, i, k, i % 2 == 0 ? -11 : 11, 15, i < 2 ? 7 : -7); a.over.rotateY(-s); a.roll = 14 * k * in(t, 28, 36); }
			case "ax_brake" -> { float k = bell(t, 0, 2, 7, n); a.pitch = -9 * k; a.y = -5 * k; for (int i = 0; i < 4; i++) foot(a, i, k, i % 2 == 0 ? -5 : 5, 2, i < 2 ? 6 : -6); }
			case "ax_sky" -> { float w = bell(t, 0, 14, 15.5f, 18), k = bell(t, 17, 24, 88, 92); a.y = -10.5f * w; a.x = .5f * sh * w; a.brace = w * 1.6f; float s = t < 16 ? 0 : t < 40 ? (t - 16) * (t - 16) * .012f : 6.9f + (t - 40) * .56f; a.over.rotateY(t > 100 ? 0 : -s * 1.4f); a.guns = Math.min(back((t - 14) / 8), 1 - in(t, 90, 98)); a.spin = t * 50; a.pitch = 9 * Mth.sin(t * .23f) * k; a.roll = 9 * Mth.cos(t * .19f) * k; for (int i = 0; i < 4; i++) { float r = i % 2 == 0 ? -1 : 1, f = i < 2 ? 1 : -1; foot(a, i, k, r * 10, 9, f * 10); } }
			// ---- 6.4: the great one's
			case "ax_mega" -> { float w = bell(t, 0, 20, 25, 28), k = bell(t, 26, 29, 44, 55); a.y = -11 * w; a.x = .7f * sh * w; a.brace = Math.max(w * 1.7f, k); a.roll = 1.2f * w * Mth.sin(now * 3.3f); a.pitch = 9 * w - 26 * k; a.jaw = k; a.grow = t < 25 ? 0 : 1; for (int i = 0; i < 2; i++) { float s = i == 0 ? 1 : -1; foot(a, i, bell(t, 27, 31, 40, 46), s * -7, 22, 13); } }
			case "ax_unmega" -> { float w = bell(t, 0, 16, 25, 40); a.y = -9 * w; a.x = .5f * sh * w; a.brace = w; a.grow = t < 26 ? 1 : 0; a.pitch = 8 * w; }
			case "ax_blaze" -> { float w = bell(t, 0, 14, 19, 22), k = bell(t, 20, 23, 36, 47); a.y = -9 * w + 3 * k; a.x = .65f * sh * w; a.brace = Math.max(w * 1.6f, k * 1.2f); a.roll = 1.4f * w * Mth.sin(now * 4.1f); a.pitch = 16 * w - 18 * k; a.z = -4 * w + 6 * k; a.grow = t < 20 ? 0 : Grip.FIRE_GOAL; for (int i = 0; i < 2; i++) { float s = i == 0 ? 1 : -1; foot(a, i, bell(t, 21, 24, 33, 39), s * -5, 16, 12); } }
			case "ax_unblaze" -> { float w = bell(t, 0, 14, 20, 38); a.y = -7 * w; a.x = .45f * sh * w; a.brace = w; a.grow = t < 20 ? Grip.FIRE_GOAL : 0; a.pitch = 10 * w; }
			case "ax_barrage" -> { float k = bell(t, 0, 7, n - 7, n), h = t > 10 && t < n - 4 ? Math.max(0, 1 - (t % 3) / 2.4f) : 0; a.guns = k; a.brace = k * 1.4f; a.y = -5 * k; a.pitch = -5 * k - 3 * h; a.z = -2.2f * h; a.yaw = 2 * h * (((int) (t / 3)) % 2 == 0 ? 1 : -1); }
			case "ax_wedge" -> { float w = bell(t, 0, 5, 5, 8), k = bell(t, 6, 15, 18, 21), l = bell(t, 20.5f, 21.5f, 27, 37); a.pitch = 8 * w - 54 * k + 17 * l; a.y = -6 * w + 15 * k - 8 * l; a.z = -4 * k + 7 * l; a.jaw = k; a.brace = Math.max(k, l) * 1.3f; for (int i = 0; i < 2; i++) { float s = i == 0 ? -1 : 1; foot(a, i, k, s * -4, 32, 9); } }
			case "ax_quake" -> { a.brace = bell(t, 0, 6, n - 8, n) * 1.3f; for (int q = 0; q < 4; q++) { float b = 3 + q * 11, k = bell(t, b, b + 7, b + 9, b + 11), l = bell(t, b + 10.5f, b + 11.5f, b + 13, b + 18); boolean front = q % 2 == 0; a.pitch += (front ? -24 : 20) * k + (front ? 7 : -6) * l; a.y += 5 * k - 6 * l; for (int i = front ? 0 : 2; i < (front ? 2 : 4); i++) foot(a, i, k, 0, 20, front ? 6 : -6); } a.jaw = .5f * a.brace; a.x = .4f * sh * bell(t, 12, 14, n - 8, n); }
			case "ax_devour" -> { float o = bell(t, 1, 7, 14, 16), k = bell(t, 5, 9, 14, 20), up = bell(t, 20, 25, 30, 37), c = t > 15 && t < 23 ? Math.abs(Mth.sin((t - 15) * .8f)) * .45f : 0; a.jaw = Math.max(o * 1.25f, c); a.pitch = 17 * k - 27 * up; a.z = 13 * k - 3 * up; a.y = -5 * k + 3 * up; a.roll = 9 * bell(t, 15, 17, 21, 24) * Mth.sin(t * 1.3f); a.brace = k; if (t > 26 && t < 32) a.y += 1.6f * Mth.sin((t - 26) * 1.6f); }
			// ---- for the fun of it
			case "ax_loop" -> a.over.rotateX(-(float) Math.PI * 2 * ease(u)); case "ax_rollf" -> { a.over.rotateZ((float) Math.PI * 4 * ease(u)); a.x += 1.6f * Mth.sin(ease(u) * Mth.TWO_PI * 2); a.y += 1.6f * (1 - Mth.cos(ease(u) * Mth.TWO_PI * 2)) * .5f; a.pitch += 6 * bell(t, 0, 5, n - 7, n); } case "ax_rolll" -> a.over.rotateZ(-(float) Math.PI * 2 * ease(u)); case "ax_rollr" -> a.over.rotateZ((float) Math.PI * 2 * ease(u));
			case "ax_flip" -> { float w = bell(t, 0, 7, 8, 10), h = Math.clamp((t - 8) / 16, 0f, 1f), l = bell(t, 23.5f, 25, 28, n); a.y = -6 * w - 6 * l; a.overY = 140 * h * (1 - h); a.over.rotateX(-(float) Math.PI * 2 * ease(h)); a.brace = l; for (int i = 0; i < 4; i++) foot(a, i, h > 0 && h < 1 ? Math.min(1, 4 * h * (1 - h) * 2) : 0, 0, 9, i < 2 ? -3 : 3); }
			case "ax_drill" -> { // 8.1c: Drill-Arm Stretch — lifts both front arms overhead and spins forearms like twin drills!
				float k = bell(t, 0, 12, n - 14, n - 4), sp = bell(t, 10, 15, n - 16, n - 10), set = bell(t, n - 8, n - 5, n - 3, n);
				a.pitch = -16 * k + 6 * set; a.y = -2.5f * k - 3.5f * set; a.z = -3 * k; a.brace = 0.7f * k + 0.5f * set;
				a.shinSpin = sp > 0.01f ? (t - 10) * 1.15f * sp : 0;
				for (int i = 0; i < 2; i++) { float s = i == 0 ? -1 : 1; foot(a, i, k, s * 5.5f, 29f + 2.5f * Mth.sin(t * .45f + i) * sp, 10f); }
			}
			case "ax_scan" -> { // 8.1c: Optical Scanner & Vent Purge — poised sweep left-then-right
				float k = bell(t, 0, 8, n - 10, n), sw = Mth.sin((t - 8) * .115f);
				a.yaw = 52 * k * sw; a.pitch = -6 * k + 5 * k * Math.abs(sw); a.y = -3.2f * k; a.brace = 0.55f * k;
			}
			case "ax_hover" -> { // 8.1c: Thruster Hover-Check — lifts cleanly off ground, hovers with thruster flames, lands softly
				float w = bell(t, 0, 7, 8, 10), h = bell(t, 9, 18, n - 16, n - 8), l = bell(t, n - 9, n - 6, n - 4, n);
				a.y = -5 * w - 5 * l; a.overY = 20 * h + 1.8f * h * Mth.sin(t * .26f); a.roll = 5 * h * Mth.sin(t * .16f); a.brace = l; a.hoverFlame = h > 0.15f;
				for (int i = 0; i < 4; i++) { float s = i % 2 == 0 ? -1 : 1, f = i < 2 ? 1 : -1; foot(a, i, h, s * 4.5f, 4f + 2.5f * Mth.sin(t * .32f + i * 1.5f), f * 3.5f); }
			}
			case "ax_twist" -> { for (int i = 0; i < 4; i++) { float b = 4 + i * 11, k = bell(t, b, b + 4, b + 11, b + 15), an = (t - b) * .62f, s = i % 2 == 0 ? -1 : 1, f = i < 2 ? 1 : -1; foot(a, i, k, s * 6 + 5 * Mth.sin(an), 13 + 3 * Mth.cos(an * 2), f * 8 + 6 * Mth.cos(an)); a.roll += -s * 5 * k; a.pitch += -f * 4 * k; a.x += -s * 2.5f * k; } }
			case "ax_turret" -> { float k = bell(t, 0, 6, n - 8, n); a.yaw = 48 * k * Mth.sin(t * .16f); a.y = 3 * k * Math.abs(Mth.sin(t * .16f)); a.pitch = -7 * k; }
			case "ax_dance" -> { float k = bell(t, 0, 6, n - 8, n), b = t * .42f; a.roll = 9 * k * Mth.sin(b); a.y = -3 * k + 3 * k * Math.abs(Mth.sin(b)); a.x = 3 * k * Mth.sin(b); int i = ((int) (b / Math.PI)) % 4; foot(a, i, k * Math.max(0, Mth.sin(b % (float) Math.PI)), 0, 13, i < 2 ? 5 : -5); }
			case "ax_stretch" -> { float k = bell(t, 0, 14, n - 20, n - 6), q = bell(t, n - 12, n - 10, n - 6, n); a.pitch = 14 * k - 6 * q; a.y = -4 * k; a.z = -7 * k; for (int i = 0; i < 2; i++) foot(a, i, k * .95f, 0, .6f, 9); a.x = .8f * q * Mth.sin(now * 3); a.yaw = 5 * q * Mth.sin(now * 2.6f); }
			case "ax_bow" -> { float k = bell(t, 0, 7, n - 9, n); a.pitch = 20 * k; a.y = -4 * k; a.z = -3 * k; foot(a, 0, k, 0, 2, -8); a.brace = .4f * k; }
			case "ax_hop" -> { float h = (t % 11) / 11, k = 4 * h * (1 - h) * (t < n - 1 ? 1 : 0); a.y = 11 * k - 2 * (1 - k); a.roll = 5 * k * (((int) (t / 11)) % 2 == 0 ? 1 : -1); for (int i = 0; i < 4; i++) foot(a, i, Math.min(1, k * 3), 0, 1, 0); }
			default -> {}
		}
		return a;
	}
	private static final java.util.Set<String> FUN = java.util.Set.of("ax_flip", "ax_drill", "ax_scan", "ax_hover", "ax_twist", "ax_turret", "ax_dance", "ax_stretch", "ax_bow", "ax_hop");
	/** anything else it's asked for, in its own way */
	private static String own(String g) { return g.startsWith("ax_") ? g : g.startsWith("dance") ? "ax_dance" : switch (g) { case "bow", "nod", "pray" -> "ax_bow"; case "hop", "cheer", "jacks", "laugh", "pounce" -> "ax_hop"; case "spin", "tumble", "roll" -> "ax_flip"; case "wave", "point", "wag" -> "ax_twist"; case "stretch", "yawn" -> "ax_stretch"; default -> ""; }; }

	private static void frame(Minecraft mc, LivingEntity h, int host, St s, float now, float pt) {
		s.out.clear(); ClientLife.Body b = ClientLife.BODIES.get(host); Map<String, Display> part = new HashMap<>(); Map<String, Transformation> raw = new HashMap<>(); boolean jets = false; String drill = ""; float size = 1.365f;
		for (int i = 0; i < b.parts.length && i < b.roles.length; i++) {
			Display.RenderState rs = Anim.raw(b.parts[i]); if (b.roles[i].isEmpty() || rs == null || !(mc.level.getEntity(b.parts[i]) instanceof Display d)) continue;
			part.put(b.roles[i], d); raw.put(b.roles[i], rs.transformation().get(d.calculateInterpolationProgress(pt)));
			if ((b.roles[i].equals("shinfr") || b.roles[i].equals("orbs")) && d.getSlot(0) != null && d.getSlot(0).get().get(DataComponents.ITEM_MODEL) instanceof net.minecraft.resources.Identifier m) { if (m.getPath().startsWith("qj_drill_")) drill = m.getPath().substring(9).replaceFirst("_.*", ""); else if (m.getPath().startsWith("qj_") || m.getPath().startsWith("qw_j")) jets = true; }
		}
		Display torso = part.get("body"); if (torso == null || part.get("legfr") == null || part.get("shinfr") == null) return; size = Math.max(.1f, raw.get("body").scale().x());
		Vec3 root = torso.getPosition(pt), hp = h.getPosition(pt); float yaw = torso.getYRot(pt), dt = (now - s.last) / 20f; boolean fresh = !s.init || dt < 0 || dt > 0.6f; s.last = now; int grip = Grip.on(h);
		if (fresh) { s.init = true; s.px = root.x; s.py = root.y; s.pz = root.z; s.yaw = yaw; s.vx.set(0); s.vy.set(0); s.vz.set(0); s.tn.set(0); s.turn = s.sink = s.sinkV = 0; s.fly = jets ? 1 : 0; s.grip = grip; s.hangT = 1; s.rest.clear(); s.here.clear(); dt = 0; }
		Quaternionf level = new Quaternionf().rotationY(yaw * D), back = new Quaternionf(level).conjugate();                                  // (into its own frame, facing +z, its left at +x; and out again)
		// how it's going: along the floor it's on, whichever way that faces. (The owner: "some jitteriness on his legs": how fast it's going comes in steps, a new one each tick, and every joint went by it; now it's followed as something heavy would)
		Quaternionf lie = Grip.turn(grip), unlie = new Quaternionf(lie).conjugate();
		if (dt > 0) {
			Vector3f v = unlie.transform(level.transform(new Vector3f((float) (root.x - s.px), (float) (root.y - s.py), (float) (root.z - s.pz)))).div(dt); if (v.length() > 90) v.zero(); float q = jets ? 4.5f : 7;
			s.vx.to(v.x, q, dt); s.vy.to(v.y, q, dt); s.vz.to(v.z, q, dt); s.tn.to(Math.clamp(Mth.wrapDegrees(yaw - s.yaw) / dt, -200f, 200f), 6, dt); s.turn = s.tn.x; s.px = root.x; s.py = root.y; s.pz = root.z; s.yaw = yaw;
		}
		float vx = s.vx.x, vy = s.vy.x, vz = s.vz.x; ClientLife.State cs = ClientLife.STATES.get(host); String g = cs == null ? "" : cs.g; float el = cs == null ? 0 : now - cs.gAt; if (!g.isEmpty() && (el > cs.gTicks + 1 || el < -5)) { if (el > cs.gTicks + 4 || el < -5) cs.g = ""; g = ""; } g = own(g);
		boolean ridden = h.getPassengers().stream().anyMatch(e -> !(e instanceof net.minecraft.world.entity.Interaction));
		if (ridden && FUN.contains(g)) g = "";                           // (8.1c: cancel idle animations while ANY player OR follower is riding Axiom)
		Act a = act(g, Math.max(0, el), cs == null ? 1 : cs.gTicks, now); boolean acting = !g.isEmpty(); if (h.getControllingPassenger() != null || ridden) { a.y = Math.min(a.y, 5); a.overY = Math.min(a.overY, 5); }
		if (g.equals("ax_pet")) { boolean t0 = Grip.mega(h); a.y *= t0 ? .28f : .55f; a.pitch *= t0 ? .35f : .7f; }                 // (6.9, the owner: "my war machine boi's main body clips into the ground a bit much when i pet him")
		// what the pack has it doing: standing about, or something of its own
		Quaternionf rl = left(raw.get("legfr")), rb = left(raw.get("body")), r2 = left(raw.get("legbl")); boolean plain = acting || grip != 0 || jets || Grip.mega(h) || turned(rl) < 9 && turned(rb) < 8 && turned(r2) < 9;
		s.w = fresh ? plain ? 1 : 0 : to(s.w, plain ? 1 : 0, dt * (plain ? 8 : 12)); s.fly = to(s.fly, jets ? 1 : 0, dt * 5);
		for (var e : part.entrySet()) { Vector3f n = rel(e.getValue(), root, level, pt), was = s.here.get(e.getKey()); if (was == null || was.distance(n) > .12f) s.here.put(e.getKey(), n); else was.lerp(n, Math.min(1, dt * 2)); }
		// (6.4: in his great form it's another body, half as big again and more, on the same joints: worked out at its own size, and set where the pack's parts are)
		boolean mega = Grip.mega(h); float goal = a.grow >= 0 ? a.grow : mega ? 1 : Grip.fire(h) ? Grip.FIRE_GOAL : 0; if (fresh) { s.big.x = goal; s.big.v = 0; } { int n = Math.max(1, (int) Math.ceil(dt * 120)); float q = Math.min(dt, .2f) / n; for (int i = 0; i < n; i++) { s.big.v += ((goal - s.big.x) * 150 - 13 * s.big.v) * q; s.big.x += s.big.v * q; } }
		float grown = 1 + (2.2f / size - 1) * Math.max(-.2f, s.big.x); boolean large = Math.abs(grown - 1) > .003f; if (large) size *= grown; else grown = 1; s.rest.clear(); for (var e : s.here.entrySet()) s.rest.put(e.getKey(), new Vector3f(e.getValue()).mul(grown));
		Vector3f hipR = s.rest.get("legfr"); float u = Math.max(0.01f, Math.abs(hipR.x) / 7.4f), shin = 15.4f * u, speed = (float) Math.hypot(vx, vz);
		float realUp = (float) (root.y - hp.y), bodyUp = realUp * grown; Vector3f stand = new Vector3f(0, -realUp, 0); boolean ground = h.onGround() || h.isPassenger() || grip != 0;
		s.go = to(s.go, !jets && ground && (speed > 0.3f || Math.abs(s.turn) > 14 && h.getControllingPassenger() == null) ? 1 : 0, dt * 6);
		// the stride: as long as its legs reach, and no quicker than that makes it
		boolean titan = Grip.mega(h), fire = Grip.fire(h); float hv = titan ? 1.75f : fire ? 1.48f : 1f;                       // (8.1c: give Wraithfire Axiom real mechanical walking weight too!)
		// (6.9, the owner: "mega axiom's walking is a bit glidy-slidey": it was, whenever he turned, and his strides were short for the size of him. How long a foot's down is worked out from both, how fast he's going and how fast he's turning; and in that time it goes back under him by exactly as far as he's gone, and round by exactly as far as he's turned: so it's where it was put)
		float reach = Math.clamp((titan ? 13 : fire ? 11.5f : 10) + speed * (titan ? 2.4f : fire ? 2.7f : 3.0f), 10f, titan ? 22f : 23f) * u, back1 = vz < -0.15f ? -1 : 1, rate = Math.max(Math.max(speed, .35f) / reach, Math.abs(s.turn) * D / .75f) + a.run * 7 / reach, downT = 1 / rate; if (s.go > 0.05f || a.run > 0) s.phase = (s.phase + back1 * rate * DOWN * dt + 1) % 1;
		float lx = vx * downT * back1, lz = Math.abs(vz) * downT, spin1 = -s.turn * D * downT * back1; if (a.run > .3f) { lx *= 1 - a.run; lz = Math.max(lz, a.run * reach); spin1 *= 1 - a.run; }
		if (dt > 0) { int n = Math.max(1, (int) Math.ceil(dt * 200)); float t = Math.min(dt, 0.15f) / n; for (int i = 0; i < n; i++) { s.sinkV += (-s.sink * 190 - s.sinkV * 15) * t; s.sink += s.sinkV * t; } }
		// the turret: down on whichever pair's just landed, side to side over the legs that hold it; in the air it leans the way it's going
		float ph0 = s.phase * Mth.TWO_PI, gk = Math.max(s.go * (1 - s.fly), a.run), fl = s.fly * (acting && !g.startsWith("ax_l") && !g.startsWith("ax_r") ? .25f : 1), load = h.getPassengers().stream().anyMatch(e -> !(e instanceof net.minecraft.world.entity.Interaction)) ? 0.45f : 1, still = (1 - gk) * (1 - fl) * (acting ? 0 : 1);
		float lean = fl * Math.clamp(vz * 1.5f - Math.max(0, vy) * 1.6f, -14f, 30f) * load, bank = fl * Math.clamp(-s.turn * 0.16f - vx * 1.2f, -24f, 24f) * load, breath = Mth.sin(now * .055f), slow = Mth.sin(now * .021f + host);
		Quaternionf rot = new Quaternionf().rotateY((gk * 3.2f * hv * Mth.sin(ph0) + a.yaw + still * 7 * slow * Mth.sin(now * .008f)) * D).rotateX((lean + gk * (3 + 1.8f * hv * Mth.cos(2 * ph0)) + s.sink * 14 + a.pitch + still * 1.2f * breath) * D).rotateZ((bank + gk * 3.4f * hv * Mth.cos(ph0) + a.roll + still * 1.3f * slow) * D);
		Vector3f off = new Vector3f(gk * 0.9f * hv * u * Mth.cos(ph0) + a.x * u + still * .5f * u * slow, s.sink + gk * (-1.4f + 0.7f * hv * Mth.sin(2 * ph0)) * u + fl * 0.6f * u * Mth.sin(now * 0.09f) + a.y * u + still * .35f * u * breath + (s.rise[0] + s.rise[1] + s.rise[2] + s.rise[3]) * .125f, a.z * u);
		s.bob.set(rot.transform(new Vector3f(0, 8 * u, 0))).sub(0, 8 * u, 0).add(off); s.rock.set(rot);                       // (whoever's up there goes down with it, and up)
		// and all of it, over: a somersault; or hung on a wall. (Worked out as if it stood on a floor; turned at the end, feet and all)
		// (only the ring his legs are on goes round, about the turret's middle; and it stands off a ceiling further than off a floor: there's you to fit under it)
		if (s.grip != grip) { s.hangFrom.set(new Quaternionf(back).mul(s.hang)); s.dFrom = s.d; s.grip = grip; s.hangT = 0; } s.hangT = Math.min(1, s.hangT + dt * 2.4f); Quaternionf hq = lie; s.d = Grip.off(grip); if (s.hangT < 1) { float t = ease(s.hangT); hq = new Quaternionf(level).mul(s.hangFrom).slerp(lie, t); s.d = s.dFrom + (s.d - s.dFrom) * t; } s.hang.set(hq);
		Vector3f mid = new Vector3f(0, 17 * u, 0), feet = new Vector3f(0, -bodyUp, 0); s.mid.set(mid); s.stunt.set(a.over);
		Quaternionf all = new Quaternionf(a.over); Vector3f over = new Vector3f(mid).sub(a.over.transform(new Vector3f(mid))); over.y += a.overY * u;
		// (8.1c: world-space vertical lift a.overY is never inverted upside-down during backflips! Plus ground clearance floor for all 3 forms.)
		{ float up = a.over.transform(new Vector3f(0, 1, 0)).y, flat = (float) Math.sqrt(Math.max(0, 1 - up * up)), big = Grip.mega(h) ? 1.35f : Grip.fire(h) ? 1.22f : 1.08f, need = up > .97f ? 0 : Math.max(26 * big * (1 - up) * 0.55f, 26 * big * flat) + 4 - 16 * Math.min(1, big); s.hoist = 0; if (need > 0) { Vec3 top = h.getPosition(pt).add(0, .6, 0); var hit = mc.level.clip(new net.minecraft.world.level.ClipContext(top, top.add(0, -7, 0), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, h)); float room = hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? 7 : (float) (top.y - .6 - hit.getLocation().y); s.hoist = Math.max(0, need * u - room - Math.max(0, a.overY) * u); over.y += s.hoist; } }
		s.all.set(all); s.allO.set(over); Vector3f ring = new Vector3f(0, Grip.MID * u, 0), lo = new Vector3f(ring).sub(hq.transform(new Vector3f(0, s.d * u, 0))); s.legQ.set(new Quaternionf(a.over).mul(hq)); s.legO.set(a.over.transform(new Vector3f(lo))).add(over); float tall = (s.d - Grip.MID) * u;
		if (grip != 0) { rot.slerp(new Quaternionf(), .55f); off.mul(.4f); }
		for (var e : part.entrySet()) {
			String r = e.getKey(); if (r.startsWith("leg") || r.startsWith("shin") || large && (r.equals("pulse") && !drill.equals("boat") || r.equals("orbs") && drill.isEmpty() || r.equals("beam") && !mega)) continue; Transformation t = raw.get(r); Vector3f n = s.rest.get(r), tr = new Vector3f(t.translation()); Quaternionf q0 = left(t); float sc = large ? size : 0;
			boolean gun = r.startsWith("gun") || r.startsWith("bar") || r.startsWith("fla"); if (acting || grip != 0 || large) { tr.zero(); q0.identity(); }
			if (mega && r.contains("chq") || mega && r.contains("medal")) tr.add(0, 13.5f * u, 2.4f * u);                          // (his medal: on his brow. It was behind his teeth, and it looked as if he was eating it)
			if (mega && DBG && now % 200 < 1) System.out.println("STOMP " + part.keySet());
			if (mega && r.equals("beam")) {                                                       // (his jaw, on its hinge)
				float jw = (3 + 1.6f * breath + gk * 5 * Math.max(0, Mth.sin(2 * ph0 + 1)) + 44 * a.jaw) * D; Vector3f hg = new Vector3f(0, -4.6f * u, 7.6f * u); s.jaw = jw; Quaternionf j = new Quaternionf().rotateX(jw); tr = j.transform(new Vector3f(n).sub(hg)).add(hg).sub(n); q0 = j; sc = size;
			} else if (mega && r.equals("core")) { q0 = new Quaternionf().rotateY(now * .06f); tr = new Vector3f(0, .5f * u * Mth.sin(now * .08f), 0); sc = size; }
			if (mega && gun) {
				if (r.startsWith("bar")) continue; float side = r.endsWith("l") ? 1 : -1, tilt = -7 - 15 * a.guns + 2 * breath * side, kick = (g.equals("ax_barrage") || g.equals("ax_fire")) && el > (g.equals("ax_fire") ? -6 : 10) && el < cs.gTicks - 4 && ((int) (el / 3) % 2 == 0) == (side > 0) ? Math.max(0, 1 - (el % 3) / 2.4f) : g.equals("ax_sky") && (int) (now * .7f) % 2 == (side > 0 ? 0 : 1) ? .7f : 0; if (r.startsWith("fla") && kick < .55f) continue;
				Vector3f pv = s.rest.get(side > 0 ? "gunl" : "gunr"); if (pv == null) continue; Quaternionf e1 = new Quaternionf().rotateX(tilt * D); tr = e1.transform(new Vector3f(n).sub(pv)).add(pv).add(0, 0, -kick * 3 * u).sub(n); q0 = e1; sc = size;
			} else if (gun && a.guns > .01f) {
				float side = r.endsWith("l") ? 1 : -1, el0 = -6; for (var up1 : h.getPassengers()) if (g.equals("ax_fire") && up1 instanceof net.minecraft.world.entity.player.Player pl) el0 = pl.getViewXRot(pt); if (a.aim && mc.level.getEntity(cs.gOther) instanceof net.minecraft.world.entity.Entity o) { Vec3 w = o.getPosition(pt).add(0, o.getBbHeight() * .5, 0).subtract(hp.add(0, 2.1 * u / .085, 0)); el0 = -(float) Math.toDegrees(Math.atan2(w.y, Math.hypot(w.x, w.z))); }
				float up = (1 - a.guns) * 80 + a.guns * el0, k = (el % 6) / 3f; boolean mine = (side > 0) == (k >= 1); float kick = el > 9 && mine ? Math.max(0, 1 - (el % 3) / 2.2f) : 0; if (r.startsWith("fla") && (kick < .55f || g.equals("ax_sky") && (int) now % 2 == 0)) continue;
				Vector3f pv = s.rest.get(side > 0 ? "gunl" : "gunr"); if (pv == null) continue; Quaternionf el1 = new Quaternionf().rotateX(up * D); tr = el1.transform(new Vector3f(n).sub(pv)).add(pv).add(0, 0, -kick * 2.6f * u).sub(n); q0 = el1; if (r.startsWith("bar")) q0 = new Quaternionf(el1).rotateZ(side * a.spin * D); sc = size * Math.min(1, a.guns * 1.4f);
			} else if (gun && (acting || grip != 0 || large)) continue;
			if ((r.equals("orbs") || r.equals("pulse") && drill.equals("boat")) && !drill.isEmpty()) {                                    // (the drill: out of its keel, its brow or its back; and round)
				Quaternionf q = new Quaternionf(); Vector3f to; float j = Mth.sin(now * 3.1f) * .3f * u; if (drill.equals("boat") || drill.equals("sub")) { to = new Vector3f(j * .4f, (drill.equals("boat") ? 20 : 15) * u, (drill.equals("boat") ? -14.5f : mega ? -17.5f : -14.8f) * u); }          /* (8.0b: a display turns its item about already, so its screw's behind it as it is) */ else if (drill.equals("down")) to = new Vector3f(j, 13 * u, 0); else if (drill.equals("up")) { to = new Vector3f(j, 24 * u, 0); q.rotateX((float) Math.PI); } else { to = new Vector3f(j, 15 * u, 13 * u); q.rotateX((float) -Math.PI / 2); } if (drill.equals("boat")) q.rotateY(Math.clamp(s.turn * .012f, -.5f, .5f)).rotateX(.02f * Mth.sin(now * 2.7f)); else if (drill.equals("sub")) q.rotateZ(now * 1.4f); else q.rotateY(now * 1.15f);
				sc = size * (mega ? 1.7f : 1.45f); if (r.equals("pulse")) { to.add(q.transform(new Vector3f(0, SCREW_Y / 16 * sc, -SCREW_Z / 16 * sc))); q = new Quaternionf(q).rotateZ(now * (.35f + Math.min(1.6f, speed * 2.2f))); } tr = to.sub(n).sub(0, bodyUp, 0); q0 = q;
			}
			Vector3f at = rot.transform(new Vector3f(n).add(tr)).add(off); put(s, e.getValue(), t, at, new Quaternionf(rot).mul(q0), s.here.get(r), sc, feet, all, s.allO, stand);
		}
		for (int i = 0; i < 4; i++) {
			Display ld = part.get("leg" + LEG[i]), sd = part.get("shin" + LEG[i]); if (ld == null || sd == null) continue; Vector3f hip = s.rest.get("leg" + LEG[i]), knee = s.rest.get("shin" + LEG[i]), th = new Vector3f(knee).sub(hip); float len = th.length();
			float ph = (s.phase + BEAT[i]) % 1, d, lift = 0; if (ph < DOWN) d = 0.5f - ph / DOWN; else { float q = (ph - DOWN) / (1 - DOWN); d = -0.5f + ease(Math.min(1, q * 1.15f)); lift = q < 0.72f ? ease(q / 0.55f) : 1 - (q - 0.72f) * (q - 0.72f) / 0.0784f; if (titan) { d = -0.5f + ease(Math.min(1, q * 1.3f)); lift = q < .3f ? ease(q / .3f) : q < .78f ? 1 : 1 - (q - .78f) * (q - .78f) / .0484f; } }
			boolean up = ph >= DOWN; if (s.up[i] && !up && gk > 0.4f && !jets && dt > 0) land(mc, h, s, back, new Vector3f(knee.x + d * lx, s.rise[i], knee.z + d * lz), speed, grip, hp); s.up[i] = up;
			float wide = 1 + .22f * a.brace;                    // (turning on the spot: they walk round it)
			Vector3f foot = new Vector3f(knee.x * wide + gk * d * lx, feet.y + gk * Math.max(0, lift) * (4.2f * (titan ? 1.9f : fire ? 1.5f : 1f) + speed * 0.55f + (grip != 0 ? 3 : 0)) * u, knee.z * wide + gk * d * lz); foot.rotateY(spin1 * gk * d);
			// (6.9, the owner: "his legs can be placed on different y-levels whilst his body stays level": each foot's on whatever there is under it, a block up or a block down)
			{ float want = 0; if (grip == 0 && !jets && a.air[i] < .3f && ground) { Vector3f w = back.transform(s.legQ.transform(new Vector3f(foot.x, 0, foot.z)).add(s.legO)); want = under(mc, h, hp.x + w.x, hp.y, hp.z + w.z, 12 * u); } s.rise[i] = fresh ? want : to(s.rise[i], want, dt * (up ? 11 : 8)); foot.y += s.rise[i] * (1 - Math.min(1, a.air[i])); }
			if (a.air[i] > 0) { Vector3f fr = rot.transform(new Vector3f(knee.x, feet.y, knee.z)).add(off).add(rot.transform(new Vector3f(a.foot[i]).mul(u))); foot.lerp(fr, Math.min(1, a.air[i])); }
			Vector3f hw = rot.transform(new Vector3f(hip)).add(off).add(0, tall, 0);
			// the knee: out along the hip's own way, turned a little after the foot, and as high as the shin needs
			Vector3f ot = rot.transform(new Vector3f(th)); float yw = (float) Math.atan2(ot.x, ot.z) + (th.x > 0 ? -1 : 1) * Math.clamp(gk * d * lz * 0.32f / Math.max(0.05f, Math.abs(th.x)), -0.6f, 0.6f); if (a.air[i] > .3f) { Vector3f fd = new Vector3f(foot).sub(hw); float fy = (float) Math.atan2(fd.x, fd.z), df = Mth.wrapDegrees((fy - yw) / D) * D; yw += Math.clamp(df, -1.1f, 1.1f) * .75f * a.air[i]; } Vector3f k = new Vector3f(knee);
			for (int n = 0; n < 4; n++) { float ox = foot.x - k.x, oz = foot.z - k.z, hy = (float) Math.sqrt(Math.max(shin * shin * 0.2f, shin * shin - ox * ox - oz * oz)), e1 = (float) Math.asin(Math.clamp((foot.y + hy - hw.y) / len, -0.8f, 0.92f)); k.set(hw.x + Mth.sin(yw) * Mth.cos(e1) * len, hw.y + Mth.sin(e1) * len, hw.z + Mth.cos(yw) * Mth.cos(e1) * len); }
			Vector3f sv = new Vector3f(foot).sub(k); if (sv.lengthSquared() < 1e-6f) sv.set(0, -1, 0); Quaternionf qs = new Quaternionf().rotationTo(new Vector3f(0, -1, 0), sv.normalize());
			if (i < 2 && a.shinSpin != 0) qs.rotateY((i == 0 ? 1 : -1) * a.shinSpin);
			// in the air: the legs spread with it, and the bells turned to push
			float fk = fl * (1 - Math.min(1, a.air[i]) * .6f); if (fk > 0.01f) {
				float side = Math.signum(th.x), wob = Mth.sin(now * 0.21f + i * 1.7f) * 1.4f; Vector3f k2 = rot.transform(new Vector3f(hip).add(new Vector3f(th).rotateY(-side * Math.clamp(vz * 1.0f, -6f, 22f) * D))).add(off);
				Vector3f push = new Vector3f(-vx * 0.055f + side * 0.10f, -1 - Math.max(0, vy) * 0.03f, -Math.clamp(vz * 0.075f, -0.5f, 2.6f)).normalize(); Quaternionf q2 = new Quaternionf().rotationTo(new Vector3f(0, -1, 0), push).rotateX(wob * D).rotateZ(wob * 0.7f * D);
				k.lerp(k2, fk); qs.slerp(q2, fk);
			}
			if ((jets || a.hoverFlame) && dt > 0) flame(mc, s, hp, back, k, qs, u, speed + Math.abs(vy) + (a.hoverFlame ? 4f : 0f), feet, s.legQ);
			Vector3f v = new Vector3f(k).sub(hw); if (v.lengthSquared() < 1e-6f) continue; Quaternionf qt = new Quaternionf().rotationTo(new Vector3f(th).normalize(), v.normalize());
			float ls = large ? size : 0; put(s, ld, raw.get("leg" + LEG[i]), hw, qt, s.here.get("leg" + LEG[i]), ls, feet, s.legQ, s.legO, stand); put(s, sd, raw.get("shin" + LEG[i]), new Vector3f(k), qs, s.here.get("shin" + LEG[i]), ls, feet, s.legQ, s.legO, stand);
		}
		s.puff += dt; if (s.puff > 0.05f) s.puff = 0; if (ALL.size() > 32) ALL.keySet().removeIf(k -> mc.level.getEntity(k) == null);
	}
	/** at: where it goes, from the turret's own middle, as if it stood on a floor; then the lot turned over, about its feet */
	/** how far down Mega's jaw is just now (his medal hangs on it: ClientBodies) */
	public static float jaw(Display bone) { for (St s : ALL.values()) if (s.out.containsKey(bone.getId())) return s.jaw; return 0; }
	private static void put(St s, Display d, Transformation t, Vector3f at, Quaternionf q, Vector3f n, float sc, Vector3f feet, Quaternionf all, Vector3f allO, Vector3f stand) {
		Vector3f p = all.transform(new Vector3f(at).sub(feet)).add(allO).add(stand).sub(n); Quaternionf o = new Quaternionf(all).mul(q); float w = ease(s.w);
		if (!p.isFinite() || !Float.isFinite(o.x + o.y + o.z + o.w)) return;                 // (never a number the graphics card can't take)
		if (s.w < 0.995f) { p = new Vector3f(t.translation()).lerp(p, w); o = left(t).slerp(o, w); } s.out.put(d.getId(), new Transformation(p, o.normalize(), new Vector3f(sc > 0 ? sc : 1), new Quaternionf()));
	}

	// ================================================================ and whoever's on him
	/** 6.3: a follower on his back goes round with him; and hangs with him, off a wall */
	public static Integer riding(Display d) { if (ALL.isEmpty()) return null; Integer h = ClientLife.PART.get(d.getId()); return h; }
	public static Display.RenderState over(Display d, int host, Display.RenderState rs) { return carry(d, host, rs); }
	static Display.RenderState carry(Display d, int host, Display.RenderState rs) {
		if (rs == null) return null; var mc = Minecraft.getInstance(); if (mc.level == null || !(mc.level.getEntity(host) instanceof LivingEntity h) || !(h.getVehicle() instanceof LivingEntity v) || !ALL.containsKey(v.getId())) return rs; St s = ALL.get(v.getId());
		return new Display.RenderState(p -> {
			Transformation t = rs.transformation().get(p); if (calm(s)) return t; float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false); Vec3 at = d.getPosition(pt); float yaw = d.getYRot(pt); Quaternionf level = new Quaternionf().rotationY(yaw * D), vy = new Quaternionf().rotationY((v instanceof LivingEntity ? s.yaw : yaw) * D), q = new Quaternionf(); Vector3f mv = new Vector3f(); turn(s, v, h, vy, q, mv, pt);
			Quaternionf ql = new Quaternionf(level).mul(q).mul(new Quaternionf(level).conjugate()); Vec3 c = h.getPosition(pt).add(0, .9, 0); Vector3f n = level.transform(new Vector3f((float) (at.x - c.x), (float) (at.y - c.y), (float) (at.z - c.z))), m = level.transform(new Vector3f(mv));
			Vector3f tr = ql.transform(new Vector3f(n).add(t.translation())).sub(n).add(m); return tr.isFinite() ? new Transformation(tr, ql.mul(new Quaternionf(t.leftRotation())), new Vector3f(t.scale()), new Quaternionf(t.rightRotation())) : t;
		}, rs.billboardConstraints(), rs.brightnessOverride(), rs.shadowRadius(), rs.shadowStrength(), rs.glowColorOverride());
	}
	private static boolean calm(St s) { return turned(s.all) < .3f && turned(s.rock) < .3f && s.bob.length() < .004f; }
	/** how whoever's sat there is turned (in the world), about their middle, and how far that middle's carried */
	private static void turn(St s, LivingEntity v, net.minecraft.world.entity.Entity rider, Quaternionf vy, Quaternionf q, Vector3f mv, float pt) {
		Quaternionf back = new Quaternionf(vy).conjugate(); q.set(new Quaternionf(back).mul(s.all).mul(s.rock).mul(vy)); Vector3f bob = back.transform(s.all.transform(new Vector3f(s.bob))); mv.set(bob); if (turned(s.stunt) < .3f) return;
		Vec3 c = rider.getPosition(pt).add(0, .9, 0).subtract(v.getPosition(pt)); Vector3f r = new Vector3f((float) c.x, (float) c.y, (float) c.z), m = back.transform(new Vector3f(s.mid)); Quaternionf so = new Quaternionf(back).mul(s.stunt).mul(vy); mv.set(so.transform(new Vector3f(r).sub(m)).add(m).sub(r)).add(bob).add(0, s.hoist, 0);
	}
	/** (mixin/RiderTurnMixin) you, as you're seen */
	public static void rider(int id, com.mojang.blaze3d.vertex.PoseStack st) {
		var mc = Minecraft.getInstance(); if (mc.level == null || !(mc.level.getEntity(id) instanceof net.minecraft.world.entity.player.Player p) || !(p.getVehicle() instanceof LivingEntity v)) return; St s = ALL.get(v.getId()); if (s == null || calm(s)) return;
		Quaternionf q = new Quaternionf(); Vector3f mv = new Vector3f(); turn(s, v, p, new Quaternionf().rotationY(s.yaw * D), q, mv, mc.getDeltaTracker().getGameTimeDeltaPartialTick(false)); if (!mv.isFinite() || !Float.isFinite(q.x + q.w)) return; st.translate(mv.x, mv.y + .9f, mv.z); st.rotate(q); st.translate(0, -.9f, 0);
	}
	private static Quaternionf left(Transformation t) { return t == null ? new Quaternionf() : new Quaternionf(t.leftRotation()); }
	private static float turned(Quaternionf q) { return (float) Math.toDegrees(2 * Math.acos(Math.min(1, Math.abs(q.w)))); }
	/** 6.4b: where the great one really is, for whoever points at him (PickBodyMixin): his four legs, and all that's on them */
	public static net.minecraft.world.phys.EntityHitResult pick(net.minecraft.client.multiplayer.ClientLevel level, net.minecraft.world.entity.Entity viewer, Vec3 from, Vec3 look, double range) {
		net.minecraft.world.phys.EntityHitResult best = null; double bd = 1e9; Vec3 to = from.add(look.scale(range + 1.5));
		for (int id : java.util.List.copyOf(ALL.keySet())) {
			if (!(level.getEntity(id) instanceof LivingEntity h) || !h.isAlive() || !Grip.mega(h) && !Grip.fire(h) || h.getRootVehicle() == viewer.getRootVehicle() || h.distanceTo(viewer) > 12) continue; double z0 = Grip.mega(h) ? 1 : .83; Vec3 c = h.position(); double r = Math.toRadians(h.yBodyRot), co = Math.cos(r), si = Math.sin(r); java.util.List<net.minecraft.world.phys.AABB> in = new java.util.ArrayList<>(); in.add(new net.minecraft.world.phys.AABB(c.x - 1.6 * z0, c.y + .7 * z0, c.z - 1.6 * z0, c.x + 1.6 * z0, c.y + 4.9 * z0, c.z + 1.6 * z0));
			for (int i = 0; i < 5; i++) { double x = i == 4 ? 0 : (i % 2 == 0 ? 1.75 : -1.75), z = i == 4 ? 1.9 : (i < 2 ? 1.75 : -1.75), wx = c.x + (co * x - si * z) * z0, wz = c.z + (si * x + co * z) * z0; in.add(i == 4 ? new net.minecraft.world.phys.AABB(wx - .8 * z0, c.y + .6 * z0, wz - .8 * z0, wx + .8 * z0, c.y + 3.9 * z0, wz + .8 * z0) : new net.minecraft.world.phys.AABB(wx - .65 * z0, c.y, wz - .65 * z0, wx + .65 * z0, c.y + 3.6 * z0, wz + .65 * z0)); }
			for (var b : in) { Vec3 at = b.contains(from) ? from.add(look.scale(.1)) : b.clip(from, to).orElse(null); if (at != null && from.distanceToSqr(at) < bd) { bd = from.distanceToSqr(at); best = new net.minecraft.world.phys.EntityHitResult(net.blackmarket.companion.body.ClientBodies.target(level, h), at); } }
		}
		return best;
	}
	private static Vector3f rel(Display d, Vec3 root, Quaternionf level, float pt) { Vec3 r = d.getPosition(pt).subtract(root); return level.transform(new Vector3f((float) r.x, (float) r.y, (float) r.z)); }

	/** a foot's down: the ground jumps, and so does the turret. On a wall: it bites */
	/** how much higher (or lower) the ground is there than where he's stood: nothing, if there isn't any near enough to put a foot on */
	private static float under(Minecraft mc, LivingEntity h, double x, double y, double z, float far) {
		for (int by = Mth.floor(y + far + .01); by >= Mth.floor(y - far) - 1; by--) { BlockPos b = BlockPos.containing(x, by, z); var sh = mc.level.getBlockState(b).getCollisionShape(mc.level, b); if (sh.isEmpty()) continue; float d = (float) (by + sh.max(net.minecraft.core.Direction.Axis.Y) - y); if (d > far) continue; return d < -far ? 0 : d; } return 0;
	}
	private static void land(Minecraft mc, LivingEntity h, St s, Quaternionf back, Vector3f f, float speed, int grip, Vec3 hp) {
		boolean titan = Grip.mega(h), fire = Grip.fire(h); s.sinkV -= (0.55f + Math.min(0.5f, speed * 0.05f)) * (titan ? 1.7f : fire ? 1.48f : 1f); if (titan) mc.level.playLocalSound(h.getX(), h.getY(), h.getZ(), SoundEvents.MACE_SMASH_GROUND, SoundSource.NEUTRAL, .22f, .5f, false); else if (fire) mc.level.playLocalSound(h.getX(), h.getY(), h.getZ(), SoundEvents.MACE_SMASH_GROUND, SoundSource.NEUTRAL, .18f, .72f, false); Vector3f p = back.transform(s.legQ.transform(new Vector3f(f)).add(s.legO)), dn = back.transform(s.legQ.transform(new Vector3f(0, -.25f, 0))); double wx = hp.x + p.x, wy = hp.y + p.y, wz = hp.z + p.z; BlockPos b = BlockPos.containing(wx + dn.x, wy + dn.y, wz + dn.z); var st = mc.level.getBlockState(b); if (st.isAir()) return; var r = mc.level.getRandom();
		var o = new BlockParticleOption(ParticleTypes.BLOCK, st); int n = 9 + (int) Math.min(10, speed * 2) + (grip != 0 ? 8 : 0) + (fire ? 6 : 0); for (int k = 0; k < n; k++) { double a = r.nextDouble() * Math.PI * 2, q = 0.3 + r.nextDouble() * 0.35; Vector3f w = new Vector3f((float) (Math.cos(a) * q), .06f, (float) (Math.sin(a) * q)), v = new Vector3f((float) Math.cos(a) * .16f, .12f + r.nextFloat() * .16f, (float) Math.sin(a) * .16f); if (grip != 0) { back.transform(s.legQ.transform(w)); back.transform(s.legQ.transform(v)); } mc.level.addParticle(o, wx + w.x, wy + w.y, wz + w.z, v.x, v.y, v.z); }
		if (grip != 0) { for (int k = 0; k < 4; k++) mc.level.addParticle(ParticleTypes.CRIT, wx, wy, wz, (r.nextDouble() - .5) * .5, (r.nextDouble() - .5) * .5, (r.nextDouble() - .5) * .5); mc.level.playLocalSound(wx, wy, wz, SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, .22f, .55f + r.nextFloat() * .15f, false); mc.level.playLocalSound(wx, wy, wz, SoundEvents.MACE_SMASH_GROUND, SoundSource.NEUTRAL, .25f, .7f, false); }
		else {
			for (int k = 0; k < (fire ? 6 : 4); k++) { double a = r.nextDouble() * Math.PI * 2; mc.level.addParticle(ParticleTypes.POOF, wx + Math.cos(a) * 0.45, wy + 0.08, wz + Math.sin(a) * 0.45, Math.cos(a) * 0.06, 0.025, Math.sin(a) * 0.06); }
			if (fire) {
				for (int k = 0; k < 5; k++) { double a = r.nextDouble() * Math.PI * 2; mc.level.addParticle(k % 2 == 0 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME, wx + Math.cos(a) * 0.35, wy + 0.1, wz + Math.sin(a) * 0.35, Math.cos(a) * 0.07, 0.05 + r.nextFloat() * 0.05, Math.sin(a) * 0.07); }
			}
		}
		mc.level.playLocalSound(wx, wy, wz, SoundEvents.IRON_GOLEM_STEP, SoundSource.NEUTRAL, fire ? 0.68f : 0.55f, (fire ? 0.58f : 0.55f) + r.nextFloat() * 0.12f, false);
	}
	private static void flame(Minecraft mc, St s, Vec3 hp, Quaternionf back, Vector3f k, Quaternionf q, float u, float speed, Vector3f feet, Quaternionf all) {
		if (s.puff != 0) return; Vector3f dir = q.transform(new Vector3f(0, -1, 0)), end = back.transform(all.transform(new Vector3f(dir).mul(11 * u).add(k).sub(feet)).add(s.legO)), w = back.transform(all.transform(new Vector3f(dir))); var r = mc.level.getRandom(); double f = 0.18 + Math.min(0.5, speed * 0.02);
		mc.level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, hp.x + end.x, hp.y + end.y, hp.z + end.z, w.x * f, w.y * f, w.z * f); if (speed > 14 || r.nextInt(5) == 0) mc.level.addParticle(speed > 22 ? ParticleTypes.CLOUD : ParticleTypes.SMOKE, hp.x + end.x, hp.y + end.y, hp.z + end.z, w.x * f * 0.4, w.y * f * 0.4, w.z * f * 0.4);
	}
}
