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
final class Stomp {
	private Stomp() {}
	private static final float D = (float) Math.PI / 180f;
	private static final String[] LEG = { "fr", "fl", "br", "bl" };
	private static final float[] BEAT = { 0f, 0.5f, 0.57f, 0.07f };                       // (corner to corner, the back one a shade after)
	private static final float DOWN = 0.66f;                                                // (how much of a stride a foot's on the ground)
	private static final class St { float key = -1, last = -1000, phase, vz, vx, vy, yaw, turn, w, go, fly, sink, sinkV, puff; double px, py, pz; boolean init; final boolean[] up = new boolean[4]; final Map<Integer, Transformation> out = new HashMap<>(); }
	private static final Map<Integer, St> ALL = new HashMap<>();

	static Display.RenderState wrap(Display d, int host, Display.RenderState rs) {
		var mc = Minecraft.getInstance(); if (mc.level == null || !(mc.level.getEntity(host) instanceof LivingEntity h) || !h.isAlive()) return rs; int id = d.getId();
		return new Display.RenderState(p -> {
			Transformation was = rs.transformation().get(p);
			try {
				St s = ALL.computeIfAbsent(host, k -> new St()); float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false), now = ClientLife.now(pt); if (s.key != now) { s.key = now; frame(mc, h, host, s, now, pt); }
				Transformation got = s.out.get(id); return got == null ? was : new Transformation(got.translation(), got.leftRotation(), was.scale(), was.rightRotation());
			} catch (Exception e) { return was; }
		}, rs.billboardConstraints(), rs.brightnessOverride(), rs.shadowRadius(), rs.shadowStrength(), rs.glowColorOverride());
	}
	private static float ease(float t) { t = Math.clamp(t, 0f, 1f); return t * t * (3 - 2 * t); }
	private static float to(float a, float b, float k) { return a + (b - a) * Math.min(1, k); }

	private static void frame(Minecraft mc, LivingEntity h, int host, St s, float now, float pt) {
		s.out.clear(); ClientLife.Body b = ClientLife.BODIES.get(host); Map<String, Display> part = new HashMap<>(); Map<String, Transformation> raw = new HashMap<>(); boolean jets = false;
		for (int i = 0; i < b.parts.length && i < b.roles.length; i++) {
			Display.RenderState rs = Anim.raw(b.parts[i]); if (b.roles[i].isEmpty() || rs == null || !(mc.level.getEntity(b.parts[i]) instanceof Display d)) continue;
			part.put(b.roles[i], d); raw.put(b.roles[i], rs.transformation().get(d.calculateInterpolationProgress(pt)));
			if (b.roles[i].equals("shinfr") && d.getSlot(0) != null && d.getSlot(0).get().get(DataComponents.ITEM_MODEL) instanceof net.minecraft.resources.Identifier m) jets = m.getPath().startsWith("qj_");
		}
		Display torso = part.get("body"); if (torso == null || part.get("legfr") == null || part.get("shinfr") == null) return;
		Vec3 root = torso.getPosition(pt), hp = h.getPosition(pt); float yaw = torso.getYRot(pt), dt = (now - s.last) / 20f; boolean fresh = !s.init || dt < 0 || dt > 0.6f; s.last = now;
		if (fresh) { s.init = true; s.px = root.x; s.py = root.y; s.pz = root.z; s.yaw = yaw; s.vx = s.vy = s.vz = s.turn = s.sink = s.sinkV = 0; s.fly = jets ? 1 : 0; dt = 0; }
		Quaternionf level = new Quaternionf().rotationY(yaw * D), back = new Quaternionf(level).conjugate();                                  // (into its own frame, facing +z, its left at +x; and out again)
		if (dt > 0) {
			Vector3f v = level.transform(new Vector3f((float) (root.x - s.px), (float) (root.y - s.py), (float) (root.z - s.pz))).div(dt); if (v.length() > 90) v.zero(); float q = Math.min(1, dt * 7);
			s.vx += (v.x - s.vx) * q; s.vy += (v.y - s.vy) * q; s.vz += (v.z - s.vz) * q; s.turn += (Math.clamp(Mth.wrapDegrees(yaw - s.yaw) / dt, -200f, 200f) - s.turn) * Math.min(1, dt * 5);
			s.px = root.x; s.py = root.y; s.pz = root.z; s.yaw = yaw;
		}
		// what the pack has it doing: standing about, or something of its own
		Quaternionf rl = left(raw.get("legfr")), rb = left(raw.get("body")), r2 = left(raw.get("legbl")); boolean plain = turned(rl) < 7 && turned(rb) < 6 && turned(r2) < 7;
		s.w = fresh ? plain ? 1 : 0 : to(s.w, plain ? 1 : 0, dt * (plain ? 5 : 14)); s.fly = to(s.fly, jets ? 1 : 0, dt * 5);
		Vector3f hipR = rel(part.get("legfr"), root, level, pt); float u = Math.max(0.01f, Math.abs(hipR.x) / 7.4f), shin = 15.4f * u, speed = (float) Math.hypot(s.vx, s.vz);
		float bodyUp = (float) (root.y - hp.y); boolean ground = h.onGround() || h.isPassenger();
		s.go = to(s.go, !jets && ground && (speed > 0.25f || Math.abs(s.turn) > 35) ? 1 : 0, dt * 6);
		// the stride: as long as its legs reach, and no quicker than that makes it
		float reach = Math.clamp(9 + speed * 3.2f, 9f, 23f) * u, pace = Math.max(speed, Math.abs(s.turn) * 0.012f); if (s.go > 0.05f) s.phase = (s.phase + (s.vz < -0.1f ? -1 : 1) * pace * dt / (reach / DOWN) + 1) % 1;
		float dx = speed > 0.05f ? s.vx / Math.max(speed, 0.4f) : 0, dz = speed > 0.05f ? Math.abs(s.vz) / Math.max(speed, 0.4f) : 0, sgnZ = 1;
		if (dt > 0) { int n = Math.max(1, (int) Math.ceil(dt * 200)); float t = Math.min(dt, 0.15f) / n; for (int i = 0; i < n; i++) { s.sinkV += (-s.sink * 190 - s.sinkV * 15) * t; s.sink += s.sinkV * t; } }
		// the turret: down on whichever pair's just landed, side to side over the legs that hold it; in the air it leans the way it's going
		float a = s.phase * Mth.TWO_PI, g = s.go * (1 - s.fly), fl = s.fly, load = h.getPassengers().stream().anyMatch(e -> !(e instanceof net.minecraft.world.entity.Interaction)) ? 0.45f : 1;
		float lean = fl * Math.clamp(s.vz * 1.5f - Math.max(0, s.vy) * 1.6f, -14f, 30f) * load, bank = fl * Math.clamp(-s.turn * 0.16f - s.vx * 1.2f, -24f, 24f) * load;
		Quaternionf rot = new Quaternionf().rotateY(g * 3.2f * Mth.sin(a) * D).rotateX((lean + g * (3 + 1.8f * Mth.cos(2 * a)) + s.sink * 14) * D).rotateZ((bank + g * 3.4f * Mth.cos(a)) * D);
		Vector3f off = new Vector3f(g * 0.9f * u * Mth.cos(a), s.sink + g * (-1.4f + 0.7f * Mth.sin(2 * a)) * u + fl * 0.6f * u * Mth.sin(now * 0.09f), 0);
		Vector3f floor = new Vector3f(0, -bodyUp, 0);
		for (var e : part.entrySet()) {
			String r = e.getKey(); if (r.startsWith("leg") || r.startsWith("shin")) continue; Transformation t = raw.get(r); Vector3f n = rel(e.getValue(), root, level, pt), tr = new Vector3f(t.translation());
			Vector3f at = rot.transform(new Vector3f(n).add(tr)).add(off).sub(n); put(s, e.getValue(), t, at, new Quaternionf(rot).mul(left(t)));
		}
		for (int i = 0; i < 4; i++) {
			Display ld = part.get("leg" + LEG[i]), sd = part.get("shin" + LEG[i]); if (ld == null || sd == null) continue; Vector3f hip = rel(ld, root, level, pt), knee = rel(sd, root, level, pt), th = new Vector3f(knee).sub(hip); float len = th.length();
			float ph = (s.phase + BEAT[i]) % 1, d, lift = 0; if (ph < DOWN) d = 0.5f - ph / DOWN; else { float q = (ph - DOWN) / (1 - DOWN); d = -0.5f + ease(Math.min(1, q * 1.15f)); lift = q < 0.72f ? ease(q / 0.55f) : 1 - (q - 0.72f) * (q - 0.72f) / 0.0784f; }
			boolean up = ph >= DOWN; if (s.up[i] && !up && s.go > 0.4f && !jets && dt > 0) land(mc, h, s, root, back, knee, shin, d * reach * dx, d * reach * dz, speed, i); s.up[i] = up;
			float tw = -s.turn * 0.0022f * g * d;                                              // (turning on the spot: they walk round it)
			Vector3f foot = new Vector3f(knee.x + g * d * reach * dx, floor.y + g * Math.max(0, lift) * (4.2f + speed * 0.55f) * u, knee.z + g * d * reach * dz * sgnZ); foot.rotateY(tw * 6);
			Vector3f hw = rot.transform(new Vector3f(hip)).add(off);
			// the knee: out along the hip's own way, turned a little after the foot, and as high as the shin needs
			float yw = (float) Math.atan2(th.x, th.z) + (th.x > 0 ? -1 : 1) * Math.clamp(g * d * reach * dz * 0.32f / Math.max(0.05f, Math.abs(th.x)), -0.6f, 0.6f); Vector3f k = new Vector3f(knee);
			for (int n = 0; n < 3; n++) { float ox = foot.x - k.x, oz = foot.z - k.z, hy = (float) Math.sqrt(Math.max(shin * shin * 0.3f, shin * shin - ox * ox - oz * oz)), el = (float) Math.asin(Math.clamp((foot.y + hy - hw.y) / len, -0.75f, 0.85f)); k.set(hw.x + Mth.sin(yw) * Mth.cos(el) * len, hw.y + Mth.sin(el) * len, hw.z + Mth.cos(yw) * Mth.cos(el) * len); }
			Quaternionf qs = new Quaternionf().rotationTo(new Vector3f(0, -1, 0), new Vector3f(foot).sub(k).normalize());
			// in the air: the legs spread with it, and the bells turned to push
			if (fl > 0.01f) {
				float side = Math.signum(th.x), wob = Mth.sin(now * 0.21f + i * 1.7f) * 2.2f; Vector3f k2 = rot.transform(new Vector3f(hip).add(new Vector3f(th).rotateY(-side * Math.clamp(s.vz * 1.0f, -6f, 22f) * D))).add(off);
				Vector3f push = new Vector3f(-s.vx * 0.055f + side * 0.10f, -1 - Math.max(0, s.vy) * 0.03f, -Math.clamp(s.vz * 0.075f, -0.5f, 2.6f)).normalize(); Quaternionf q2 = new Quaternionf().rotationTo(new Vector3f(0, -1, 0), push).rotateX(wob * D).rotateZ(wob * 0.7f * D);
				k.lerp(k2, fl); qs.slerp(q2, fl); if (jets && fl > 0.5f && dt > 0) flame(mc, s, root, back, k, qs, u, speed + Math.abs(s.vy), i);
			}
			Vector3f v = new Vector3f(k).sub(hw); Quaternionf qt = new Quaternionf().rotationTo(new Vector3f(th).normalize(), v.normalize());
			put(s, ld, raw.get("leg" + LEG[i]), new Vector3f(hw).sub(hip), qt); put(s, sd, raw.get("shin" + LEG[i]), new Vector3f(k).sub(knee), qs);
		}
		s.puff += dt; if (s.puff > 0.05f) s.puff = 0; if (ALL.size() > 32) ALL.keySet().removeIf(k -> mc.level.getEntity(k) == null);
	}
	private static void put(St s, Display d, Transformation t, Vector3f at, Quaternionf q) { s.out.put(d.getId(), s.w > 0.995f ? new Transformation(at, q, new Vector3f(1), new Quaternionf()) : new Transformation(new Vector3f(t.translation()).lerp(at, ease(s.w)), left(t).slerp(q, ease(s.w)), new Vector3f(1), new Quaternionf())); }
	private static Quaternionf left(Transformation t) { return t == null ? new Quaternionf() : new Quaternionf(t.leftRotation()); }
	private static float turned(Quaternionf q) { return (float) Math.toDegrees(2 * Math.acos(Math.min(1, Math.abs(q.w)))); }
	private static Vector3f rel(Display d, Vec3 root, Quaternionf level, float pt) { Vec3 r = d.getPosition(pt).subtract(root); return level.transform(new Vector3f((float) r.x, (float) r.y, (float) r.z)); }

	/** a foot's down: the ground jumps, and so does the turret */
	private static void land(Minecraft mc, LivingEntity h, St s, Vec3 root, Quaternionf back, Vector3f knee, float shin, float x, float z, float speed, int i) {
		s.sinkV -= 0.55f + Math.min(0.5f, speed * 0.05f); Vector3f p = back.transform(new Vector3f(knee.x + x, 0, knee.z + z)); double wx = root.x + p.x, wz = root.z + p.z, wy = h.getY(); BlockPos b = BlockPos.containing(wx, wy - 0.2, wz); var st = mc.level.getBlockState(b); if (st.isAir()) return; var r = mc.level.getRandom();
		var o = new BlockParticleOption(ParticleTypes.BLOCK, st); int n = 9 + (int) Math.min(10, speed * 2); for (int k = 0; k < n; k++) { double a = r.nextDouble() * Math.PI * 2, q = 0.3 + r.nextDouble() * 0.35; mc.level.addParticle(o, wx + Math.cos(a) * q, wy + 0.06, wz + Math.sin(a) * q, Math.cos(a) * 0.16, 0.12 + r.nextDouble() * 0.16, Math.sin(a) * 0.16); }
		for (int k = 0; k < 4; k++) { double a = r.nextDouble() * Math.PI * 2; mc.level.addParticle(ParticleTypes.POOF, wx + Math.cos(a) * 0.4, wy + 0.08, wz + Math.sin(a) * 0.4, Math.cos(a) * 0.05, 0.02, Math.sin(a) * 0.05); }
		mc.level.playLocalSound(wx, wy, wz, SoundEvents.IRON_GOLEM_STEP, SoundSource.NEUTRAL, 0.55f, 0.55f + r.nextFloat() * 0.12f, false);
	}
	private static void flame(Minecraft mc, St s, Vec3 root, Quaternionf back, Vector3f k, Quaternionf q, float u, float speed, int i) {
		if (s.puff != 0) return; Vector3f dir = q.transform(new Vector3f(0, -1, 0)), end = back.transform(new Vector3f(dir).mul(11 * u).add(k)), w = back.transform(new Vector3f(dir)); var r = mc.level.getRandom(); double f = 0.18 + Math.min(0.5, speed * 0.02);
		mc.level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, root.x + end.x, root.y + end.y, root.z + end.z, w.x * f, w.y * f, w.z * f); if (speed > 14 || r.nextInt(5) == 0) mc.level.addParticle(speed > 22 ? ParticleTypes.CLOUD : ParticleTypes.SMOKE, root.x + end.x, root.y + end.y, root.z + end.z, w.x * f * 0.4, w.y * f * 0.4, w.z * f * 0.4);
	}
}
