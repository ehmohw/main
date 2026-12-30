package net.blackmarket.companion.life;

import com.mojang.math.Transformation;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 6.3: ALIVE, STOOD STILL. The owner: "all the new followers need some good idle animations. Axel seems a bit stiff." The pack poses them two or three ways and holds each. This goes on over the top, every frame, whatever pose it's in: breath, weight from foot to foot, a glance about, arms that come along a little after the legs, a lean
 * into setting off and into stopping; and every few seconds some small habit of its own (HABITS). Each joint's turn is about that joint, and carries whatever hangs from it, so nothing can come apart. Lines, tricks and dances are Anim's and the server's (life/Quirks): with one of those on, or lying down, this lets go.
 */
final class Breath {
	private Breath() {}
	/** each one's habits, and how lively it is about them */
	private record Who(float lively, float sway, List<String> habits) {}
	private static final Map<String, Who> WHO = Map.of("axel", new Who(1.15f, 1.25f, List.of("flick", "hip", "behind", "check", "kick", "bounce", "shrug")), "emerson", new Who(.75f, .7f, List.of("hip", "check", "stretch", "tap")), "aristo", new Who(.9f, .9f, List.of("hip", "check", "flick", "tap", "shrug")),
		"vivi", new Who(1.0f, 1f, List.of("akimbo", "flick", "akimbo", "stretch")), "allie", new Who(1.5f, 1.2f, List.of("bounce", "akimbo", "stretch", "kick", "bounce", "flick")), "zib", new Who(1.2f, 1.2f, List.of("check", "bounce", "stretch", "tap", "akimbo")), "steve", new Who(.9f, .5f, List.of("kick", "check", "stretch", "tap", "behind")), "gameboy", new Who(1.4f, 1.5f, List.of("bounce", "tap", "kick", "shrug", "stretch")), "patch", new Who(1.3f, 1.5f, List.of("shrug", "bounce", "kick", "check", "flick")));
	static boolean is(String key) { return WHO.containsKey(key); }
	private static final float D = (float) Math.PI / 180f;
	private static final class Two { float x, v; void to(float t, float w, float z, float dt) { int n = Math.max(1, (int) Math.ceil(dt * 120)); float h = Math.min(dt, .2f) / n; for (int i = 0; i < n; i++) { v += ((t - x) * w * w - 2 * z * w * v) * h; x += v * h; } } }
	private static final class St { float key = -1, last = -1000, w, habitAt, glanceAt, gy, gp, push, was; String habit = ""; double px, pz; boolean init; final Two sp = new Two(), hy = new Two(), hp = new Two(), arm = new Two(), lean = new Two(), roll = new Two(), side = new Two(); final Map<String, Quaternionf> turn = new HashMap<>(); final Map<String, Vector3f> pivot = new HashMap<>(); final Vector3f off = new Vector3f(); }
	private static final Map<Integer, St> ALL = new HashMap<>();
	private static final java.util.Random R = new java.util.Random();

	static Display.RenderState wrap(Display d, int host, Display.RenderState in) {
		var mc = Minecraft.getInstance(); Display.RenderState rs = Steps.wrap(d, host, in); if (mc.level == null || !(mc.level.getEntity(host) instanceof LivingEntity h) || !h.isAlive() || !(ClientLife.BODIES.get(host) instanceof ClientLife.Body b)) return rs; String r = b.role(d.getId()); if (Spin.is(b.key)) return Spin.wrap(d, host, h, b, r, rs); ClientLife.Who who = ClientLife.who(b); if (r == null || r.isEmpty() || who == null) return rs;
		return new Display.RenderState(p -> {
			Transformation t = rs.transformation().get(p);
			try {
				St s = ALL.computeIfAbsent(host, k -> new St()); float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false), now = ClientLife.now(pt); if (s.key != now) { s.key = now; frame(mc, h, host, b, s, now, pt); } if (s.w < .01f || !s.pivot.containsKey(r)) return t;
				Vector3f n = at(mc, d, b, pt), x = new Vector3f(n).add(t.translation()); Quaternionf q = new Quaternionf(t.leftRotation()); boolean trunk = false; String a = r;
				for (int i = 0; i < 5 && a != null; i++) { Quaternionf g = s.turn.get(a); Vector3f pv = s.pivot.get(a); if (g != null && pv != null) { x.sub(pv); g.transform(x); x.add(pv); q.premul(g); } if (a.equals("body")) trunk = true; a = who.parent.get(a); }
				if (trunk) x.add(s.off); x.sub(n); return x.isFinite() ? new Transformation(x, q, new Vector3f(t.scale()), new Quaternionf(t.rightRotation())) : t;
			} catch (Exception e) { return t; }
		}, rs.billboardConstraints(), rs.brightnessOverride(), rs.shadowRadius(), rs.shadowStrength(), rs.glowColorOverride());
	}
	private static Display torso(Minecraft mc, ClientLife.Body b) { for (int i = 0; i < b.parts.length && i < b.roles.length; i++) if (b.roles[i].equals("body") && mc.level.getEntity(b.parts[i]) instanceof Display d) return d; return null; }
	private static Vector3f at(Minecraft mc, Display d, ClientLife.Body b, float pt) { Display t = torso(mc, b); if (t == null) return new Vector3f(); Vec3 v = d.getPosition(pt).subtract(t.getPosition(pt)); return new Quaternionf().rotationY(t.getYRot(pt) * D).transform(new Vector3f((float) v.x, (float) v.y, (float) v.z)); }
	private static Quaternionf q(float x, float y, float z) { return new Quaternionf().rotateY(y * D).rotateX(x * D).rotateZ(z * D); }
	private static float ease(float t) { t = Math.clamp(t, 0f, 1f); return t * t * (3 - 2 * t); }
	private static float bell(float t, float a, float b, float c, float d) { return Math.min(ease((t - a) / (b - a)), 1 - ease((t - c) / (d - c))); }

	private static void frame(Minecraft mc, LivingEntity h, int host, ClientLife.Body b, St s, float now, float pt) {
		Who w = WHO.get(b.key); s.turn.clear(); s.pivot.clear(); s.off.zero(); float dt = (now - s.last) / 20f; s.last = now; Vec3 hp = h.getPosition(pt); boolean fresh = !s.init || dt < 0 || dt > .6f; if (fresh) { s.init = true; s.px = hp.x; s.pz = hp.z; s.sp.x = s.sp.v = 0; s.habitAt = now + 60 + R.nextInt(120); s.habit = ""; dt = 0; }
		Quaternionf leg = null; boolean head = false;
		for (int i = 0; i < b.parts.length && i < b.roles.length; i++) { String r = b.roles[i]; if (r.isEmpty() || !(mc.level.getEntity(b.parts[i]) instanceof Display d) || Anim.raw(b.parts[i]) == null) continue; Transformation t = Anim.raw(b.parts[i]).transformation().get(d.calculateInterpolationProgress(pt)); s.pivot.put(r, at(mc, d, b, pt).add(t.translation())); if (r.equals("legr")) leg = new Quaternionf(t.leftRotation()); if (r.equals("head")) head = true; }
		ClientLife.State cs = ClientLife.STATES.get(host); int fl = cs == null ? 0 : cs.flags; boolean seated = (fl & 1) != 0 || h instanceof TamableAnimal t && (t.isInSittingPose() || t.isOrderedToSit()), ride = h.isPassenger(), fight = (fl & 8) != 0, own = (fl & 32) != 0;
		s.w += ((own ? 0 : fight ? .45f : 1) - s.w) * Math.min(1, dt * 5); if (fresh) s.w = own ? 0 : 1;
		if (dt > 0) { float v = (float) Math.min(8, Math.hypot(hp.x - s.px, hp.z - s.pz) / dt), was = s.sp.x; s.sp.to(v, 9, 1, dt); s.push += (Math.clamp((s.sp.x - was) / dt, -12f, 12f) - s.push) * Math.min(1, dt * 8); s.px = hp.x; s.pz = hp.z; }
		float go = ride || seated ? 0 : ease((s.sp.x - .3f) / 1.2f), still = (1 - go) * (fight ? 0 : 1), k = s.w, sw = leg == null ? 0 : (float) Math.toDegrees(2 * Math.atan2(leg.x, leg.w)); if (Math.abs(sw) > 70) sw = 0;
		s.arm.to(sw * go, 13, .45f, dt); s.lean.to(go * 2.5f + Math.clamp(s.push * .9f, -8f, 9f), 9, .5f, dt); s.roll.to(still * w.sway * 2.6f * (Mth.sin(now * .017f + host) > 0 ? 1 : -1), 2.6f, .8f, dt); s.side.to(s.roll.x * .006f, 3, .9f, dt);
		if (now > s.glanceAt || s.glanceAt - now > 300) { s.glanceAt = now + 30 + R.nextInt(90); boolean ahead = R.nextInt(3) == 0; s.gy = ahead ? 0 : (R.nextFloat() * 2 - 1) * 26 * w.lively; s.gp = ahead ? 0 : (R.nextFloat() * 2 - 1) * 9; } s.hy.to(s.gy * still, 7, .75f, dt); s.hp.to(s.gp * still, 7, .75f, dt);
		// its breath, and where its weight is
		float br = Mth.sin(now * .085f * (.8f + .2f * w.lively) + host), px = s.lean.x + br * .8f + (seated ? br * .5f : 0), py = s.arm.x * .16f - s.hy.x * .10f, pz = s.roll.x, ax = 0, ay = 0, arx = s.arm.x * .30f, alx = -s.arm.x * .30f, arz = -1.6f - br * 1.1f - go * 2, alz = 1.6f + br * 1.1f + go * 2, frx = -Math.max(0, -s.arm.x) * .35f * go, flx = -Math.max(0, s.arm.x) * .35f * go, hx = s.hp.x - s.lean.x * .55f, hy = s.hy.x, hz = -s.roll.x * .8f, lr = 0, ll = 0, oy = -go * Math.abs(sw) * .0006f + br * .004f, ox = s.side.x, cx = 2.5f * Mth.sin(now * .06f + 1) + go * 5 * Math.abs(Mth.sin(now * .3f)) + Math.max(0, s.lean.x) * .8f;
		// a habit
		if (still > .7f && !seated && !ride && s.habit.isEmpty() && now > s.habitAt) { s.habit = w.habits.get(R.nextInt(w.habits.size())); s.habitAt = now; } if (s.habitAt - now > 600) s.habitAt = now + 60;
		if (!s.habit.isEmpty()) {
			float t = now - s.habitAt, n = 40; boolean fore = s.pivot.containsKey("forer");
			switch (s.habit) {
				case "flick" -> { n = 34; float a = bell(t, 0, 8, 20, 30), f = bell(t, 10, 14, 17, 26); arx -= (fore ? 88 : 138) * a; frx -= 92 * a; arz -= 16 * a; hz += 9 * a - 20 * f; hy += -8 * a + 22 * f; hx -= 7 * f; pz -= 2 * a; }
				case "hip" -> { n = 100; float a = bell(t, 0, 12, 82, 98); alz += 34 * a; alx += 14 * a; flx -= 78 * a; pz -= 4 * a; ox += .02f * a; hz += 5 * a; lr -= 7 * a; }
				case "akimbo" -> { n = 90; float a = bell(t, 0, 7, 76, 88); alz += 38 * a; arz -= 38 * a; alx += 12 * a; arx += 12 * a; flx -= 80 * a; frx -= 80 * a; px -= 6 * a; hx -= 6 * a; oy += .012f * a; cx += 14 * a; }
				case "behind" -> { n = 110; float a = bell(t, 0, 16, 90, 108); arx -= 150 * a; alx -= 150 * a; arz -= 22 * a; alz += 22 * a; frx -= 88 * a; flx -= 88 * a; px -= 6 * a; hx -= 5 * a + 2 * Mth.sin(t * .1f) * a; pz += 3 * Mth.sin(t * .07f) * a; }
				case "check" -> { n = 64; float a = bell(t, 0, 10, 48, 60); arx -= 62 * a; frx -= 58 * a; arz += 10 * a; hx += 19 * a; hy -= 13 * a; arz += 7 * Mth.sin(t * .35f) * a; }
				case "kick" -> { n = 44; float a = t < 4 ? 0 : (float) Math.sin((t - 4) / 36 * Math.PI * 2) * bell(t, 3, 10, 30, 42); ll -= 34 * a; px += 4 * a; alx += 12 * a; arx -= 12 * a; hx += 10 * bell(t, 0, 8, 32, 42); }
				case "tap" -> { n = 60; float a = bell(t, 0, 6, 50, 58); lr -= (6 + 7 * Math.max(0, Mth.sin(t * .7f))) * a; pz += 2 * a; hy += 14 * a; hx += 3 * Math.max(0, Mth.sin(t * .7f)) * a; }
				case "stretch" -> { n = 76; float a = bell(t, 0, 20, 50, 70); arx -= 172 * a; alx -= 168 * a; arz -= 9 * a; alz += 9 * a; px -= 9 * a; hx -= 14 * a; oy += .035f * a; pz += 5 * Mth.sin(t * .12f) * a; }
				case "bounce" -> { n = 40; float a = bell(t, 0, 4, 32, 38), j = Math.abs(Mth.sin(t * .42f)); oy += (.055f * j - .02f) * a; arx -= 26 * j * a; alx -= 26 * j * a; frx -= 46 * a; flx -= 46 * a; hx -= 4 * j * a; }
				default -> { n = 34; float a = bell(t, 0, 7, 16, 30); arz -= 24 * a; alz += 24 * a; frx -= 55 * a; flx -= 55 * a; oy += .018f * a; hz += 9 * a; hx -= 4 * a; }
			}
			if (t > n || t < 0 || still < .3f) { s.habit = ""; s.habitAt = now + (90 + R.nextInt(200)) / w.lively; }
		}
		if (seated) { arx *= .3f; alx *= .3f; ox = 0; oy *= .5f; pz *= .5f; }
		s.off.set(ox * k, oy * k, 0); s.turn.put("body", q(px * k, py * k, pz * k)); if (head) s.turn.put("head", q(hx * k, hy * k, hz * k)); s.turn.put("armr", q(arx * k, 0, arz * k)); s.turn.put("arml", q(alx * k, 0, alz * k)); s.turn.put("forer", q(frx * k, 0, 0)); s.turn.put("forel", q(flx * k, 0, 0)); if (lr != 0) s.turn.put("legr", q(lr * k, 0, 0)); if (ll != 0) s.turn.put("legl", q(ll * k, 0, 0)); s.turn.put("cape", q(cx * k, 0, 0));
		if (ALL.size() > 64) ALL.keySet().removeIf(i -> mc.level.getEntity(i) == null);
	}
}
