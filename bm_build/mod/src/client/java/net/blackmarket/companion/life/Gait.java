package net.blackmarket.companion.life;

import com.mojang.math.Transformation;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * 3.7g: A BODY THAT WALKS. The owner: "KillerWatt's walking, running, and battle animations look a bit stiff and need work." The pack poses KillerWatt every few ticks: two poses for a walk, to a beat of their own, the same
 * two for a run, and one pose straight to the next in a fight. Drawn here instead, every frame, from the ground up:
 *   WALK / RUN   the stride is counted by the ground covered, so the feet keep to it at any speed; the hips drop and rise over the legs, the weight goes from side to side, the shoulders turn against the hips, the arms
 *                come a little late. Faster, it leans in and leaves the ground; it leans into a turn, and back when it pulls up.
 *   FIGHT        the pack's own poses, but every joint gets there on a spring: it takes a moment to get going, goes a little past, and settles - the torso first, the arms after, the tendrils last. A blow is stepped into.
 * Each joint is a turn of its own about a place on the torso, so whatever is done to the torso, the arms and head go with it: nothing can come apart.
 */
final class Gait {
	private Gait() {}

	private static final boolean LOG = Boolean.getBoolean("bmcompanion.gait");
	static final Set<String> WHO = Set.of("kw");
	private static final float D = (float) Math.PI / 180f;

	private static final class Joint { final Quaternionf q = new Quaternionf(); final Vector3f w = new Vector3f(); }
	private static final class St {
		float key = -1, last = -1000, phase, v, yaw, turn, push, how; double px, pz; boolean init;
		final Map<String, Joint> j = new HashMap<>();
		final Vector3f off = new Vector3f(), offV = new Vector3f();
		final Map<Integer, Transformation> out = new HashMap<>();
	}
	private static final Map<Integer, St> ALL = new HashMap<>();

	static Display.RenderState wrap(Display d, int host, Display.RenderState rs) {
		var mc = Minecraft.getInstance();
		if (mc.level == null || !(mc.level.getEntity(host) instanceof LivingEntity h) || !h.isAlive() || h instanceof net.minecraft.world.entity.Mob mob && mob.isNoAi()) return rs;
		int id = d.getId();
		return new Display.RenderState(p -> {
			Transformation was = rs.transformation().get(p);
			try {
				St s = ALL.computeIfAbsent(host, k -> new St());
				float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false), now = ClientLife.now(pt);
				if (s.key != now) { s.key = now; frame(mc, h, host, s, now, pt); }
				Transformation got = s.out.get(id);
				return got == null ? was : new Transformation(got.translation(), got.leftRotation(), was.scale(), was.rightRotation());
			} catch (Exception e) { return was; }
		}, rs.billboardConstraints(), rs.brightnessOverride(), rs.shadowRadius(), rs.shadowStrength(), rs.glowColorOverride());
	}

	private static Quaternionf q(float y, float x, float z) { return new Quaternionf().rotateY(y * D).rotateX(x * D).rotateZ(z * D); }
	private static Quaternionf arm(float z, float x) { return new Quaternionf().rotateZ(z * D).rotateX(x * D); }
	private static float clamp(float v, float a, float b) { return Math.max(a, Math.min(b, v)); }
	private static float mix(float a, float b, float t) { return a + (b - a) * t; }
	private static float ease(float t) { t = clamp(t, 0, 1); return t * t * (3 - 2 * t); }

	private static void frame(Minecraft mc, LivingEntity h, int host, St s, float now, float pt) {
		s.out.clear();
		ClientLife.Body b = ClientLife.BODIES.get(host);
		ClientLife.Who who = ClientLife.who(b);
		if (who == null) return;
		Map<String, Display> part = new HashMap<>();
		Map<String, Transformation> raw = new HashMap<>();
		for (int i = 0; i < b.parts.length && i < b.roles.length; i++) {
			Display.RenderState rs = Anim.RAW.get(b.parts[i]);
			if (b.roles[i].isEmpty() || rs == null || !(mc.level.getEntity(b.parts[i]) instanceof Display d)) continue;
			part.put(b.roles[i], d); raw.put(b.roles[i], rs.transformation().get(d.calculateInterpolationProgress(pt)));
		}
		Display torso = part.get("body");
		if (torso == null) return;
		Vec3 hp = h.getPosition(pt), root = torso.getPosition(pt);
		float yaw = torso.getYRot(pt), dt = (now - s.last) / 20f;
		boolean fresh = !s.init || dt < 0 || dt > 0.6f;
		s.last = now;
		if (fresh) { s.init = true; s.px = hp.x; s.pz = hp.z; s.yaw = yaw; s.v = s.turn = s.push = 0; dt = 0; }
		if (dt > 0) {
			double dx = hp.x - s.px, dz = hp.z - s.pz;
			float v = (float) Math.min(14, Math.sqrt(dx * dx + dz * dz) / dt), was = s.v;
			if (dx * -Math.sin(yaw * D) + dz * Math.cos(yaw * D) < -0.01 * dt) v = -v * 0.6f;                    // (backing off)
			s.v += (v - s.v) * Math.min(1, dt * 6);
			s.push += (clamp((Math.abs(s.v) - Math.abs(was)) / dt, -14, 14) - s.push) * Math.min(1, dt * 6);
			s.turn += (clamp(Mth.wrapDegrees(yaw - s.yaw) / dt, -240, 240) - s.turn) * Math.min(1, dt * 6);
			s.px = hp.x; s.pz = hp.z; s.yaw = yaw;
		}
		float speed = Math.abs(s.v), hip = clamp((float) (root.y - hp.y), 0.25f, 3f);

		// is the pack only walking it (or standing), or is this a blow, a climb, a seat? The walk's arms hang close, and its head's level
		Quaternionf ra = left(raw.get("armr")), rl = left(raw.get("legr")), rb = left(raw.get("body"));
		boolean plain = Math.abs(ra.z) < 0.12f && ra.z < 0.01f && Math.abs(ra.x) < 0.19f && Math.abs(rl.y) < 0.02f && Math.abs(rl.z) < 0.02f && Math.abs(rl.x) < 0.24f && Math.abs(rb.x) < 0.03f && Math.abs(rb.y) < 0.06f;
		float walk = plain && !h.isPassenger() ? ease((speed - 0.25f) / 0.9f) : 0;
		s.how += (walk - s.how) * (dt == 0 ? 1 : Math.min(1, dt * (!plain ? 16 : 9)));
		float g = s.how, run = ease((speed - 3.2f * hip) / (3.4f * hip));

		if (LOG) org.slf4j.LoggerFactory.getLogger("bmcompanion").info("GAIT dt {} v {} plain {} how {} fresh {} | arm {} leg {} body {}", dt, s.v, plain, s.how, fresh, ra, rl, rb);
		// the stride, by the ground
		s.phase = (s.phase + s.v * dt / (hip * mix(2.0f, 3.9f, run)) * Mth.TWO_PI) % Mth.TWO_PI;
		float f = s.phase, sin = Mth.sin(f), cos = Mth.cos(f), late = Mth.sin(f - 0.45f), two = Mth.sin(2 * f);
		float reach = mix(Math.min(34, 14 + speed / hip * 8), 52, run);
		float bank = clamp(s.turn * 0.05f, -11, 11) * mix(0.4f, 1, run), lean = mix(9, 24, run) + clamp(s.push * 0.8f, -9, 8);
		Map<String, Quaternionf> want = new HashMap<>();
		want.put("body", q(mix(9, 13, run) * sin, lean + mix(1.5f, 4, run) * two, mix(-4.5f, -3, run) * cos + bank));
		want.put("head", q(mix(2, 3, run) * sin - bank * 0.8f, mix(4, 5, run) - mix(1.5f, 3.5f, run) * two, bank * 0.4f));
		want.put("legr", q(0, -reach * sin + run * 6, 0)); want.put("legl", q(0, reach * sin + run * 6, 0));
		want.put("armr", arm(mix(-13, -17, run), mix(2, 24, run) + mix(26, 50, run) * late)); want.put("arml", arm(mix(13, 17, run), mix(2, 24, run) - mix(26, 50, run) * late));
		float whip = Mth.sin(2 * f - 1.1f), sway = Mth.sin(f - 1.2f);
		want.put("tend", q(5 * sway, mix(-8, -26, run) + mix(5, 11, run) * whip, 5 * sway)); want.put("tendl", q(4 * sway, mix(8, 24, run) - mix(5, 10, run) * whip, -4 * sway));
		float drop = hip * (1 - Mth.cos(reach * sin * D)) * 0.75f;
		Vector3f off = new Vector3f(0.05f * hip * cos * (1 - run), mix(-drop + 0.02f, hip * (0.15f * sin * sin - 0.07f), run), 0);

		// what the pack has it doing, for whatever part of it isn't that
		Vector3f packOff = new Vector3f(raw.get("body").translation());
		float twist = yawOf(rb);
		boolean blow = !plain && Math.abs(twist) > 9 && Math.abs(rl.x) < 0.02f;                                                 // (a swing from the shoulders: a step goes with it)
		if (blow) packOff.add(0, -Math.abs(twist) * 0.0028f * hip, Math.abs(twist) * 0.0045f * hip);
		packOff.lerp(off, g);
		if (fresh) { s.off.set(packOff); s.offV.zero(); }
		spring(s.off, s.offV, packOff, dt, mix(20, 45, g), mix(0.62f, 1, g));
		for (var e : part.entrySet()) {
			String r = e.getKey();
			Quaternionf t = left(raw.get(r));
			if (blow && r.equals("legl")) t.mul(q(0, twist * 0.7f, 0)); else if (blow && r.equals("legr")) t.mul(q(0, -twist * 0.7f, 0));
			Quaternionf w = want.get(r);
			if (w == null) continue;                                                                                              // (not a joint of its: left as it is)
			if (g > 0.001f) t.slerp(w, g);
			Joint j = s.j.computeIfAbsent(r, k -> new Joint());
			if (fresh) { j.q.set(t); j.w.zero(); continue; }
			boolean t1 = r.startsWith("tend"), a1 = r.startsWith("arm");
			turn(j, t, dt, mix(t1 ? 13 : a1 ? 21 : r.equals("head") ? 17 : r.equals("body") ? 25 : 28, t1 ? 22 : 48, g), mix(t1 ? 0.38f : a1 ? 0.5f : 0.68f, t1 ? 0.7f : 1, g));
		}
		// and where that puts everything: legs from the hips, the rest from the torso as it's turned
		Quaternionf level = new Quaternionf().rotationY(yaw * D);
		Joint tj = s.j.get("body");
		for (var e : part.entrySet()) {
			Joint j = s.j.get(e.getKey());
			if (j == null) continue;
			Vector3f at = new Vector3f(s.off);
			if (!e.getKey().equals("body") && !e.getKey().startsWith("leg")) {
				Vec3 rel = e.getValue().getPosition(pt).subtract(root);
				Vector3f n = level.transform(new Vector3f((float) rel.x, (float) rel.y, (float) rel.z));
				at.add(tj.q.transform(new Vector3f(n))).sub(n);
			}
			s.out.put(e.getValue().getId(), new Transformation(at, new Quaternionf(j.q), new Vector3f(1), new Quaternionf()));
		}
		if (ALL.size() > 64) ALL.keySet().removeIf(k -> mc.level.getEntity(k) == null);
	}

	private static Quaternionf left(Transformation t) { return t == null ? new Quaternionf() : new Quaternionf(t.leftRotation()); }
	private static float yawOf(Quaternionf q) { return (float) Math.toDegrees(2 * Math.atan2(q.y, q.w)); }

	private static void spring(Vector3f x, Vector3f v, Vector3f to, float dt, float w, float z) {
		int n = Math.max(1, (int) Math.ceil(Math.min(dt, 0.15f) * 240)); float h = Math.min(dt, 0.15f) / n;
		for (int i = 0; i < n; i++) { v.add(new Vector3f(to).sub(x).mul(w * w * h)).sub(new Vector3f(v).mul(Math.min(1, 2 * z * w * h))); x.add(new Vector3f(v).mul(h)); }
	}

	/** the same for a turn: the way still to go, as an axis and how far round it */
	private static void turn(Joint j, Quaternionf to, float dt, float w, float z) {
		int n = Math.max(1, (int) Math.ceil(Math.min(dt, 0.15f) * 240)); float h = Math.min(dt, 0.15f) / n;
		for (int i = 0; i < n; i++) {
			Quaternionf e = new Quaternionf(to).mul(new Quaternionf(j.q).conjugate());
			if (e.w < 0) e.set(-e.x, -e.y, -e.z, -e.w);
			float s = (float) Math.sqrt(e.x * e.x + e.y * e.y + e.z * e.z), a = 2 * (float) Math.atan2(s, e.w);
			if (s > 1e-6f) j.w.add(e.x / s * a * w * w * h, e.y / s * a * w * w * h, e.z / s * a * w * w * h);
			j.w.sub(new Vector3f(j.w).mul(Math.min(1, 2 * z * w * h)));
			float m = j.w.length() * h;
			if (m > 1e-7f) j.q.premul(new Quaternionf().rotationAxis(m, new Vector3f(j.w).normalize())).normalize();
		}
	}
}
