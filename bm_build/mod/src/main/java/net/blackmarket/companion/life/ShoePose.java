package net.blackmarket.companion.life;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import static net.blackmarket.companion.life.SitPose.*;

/**
 * SHOES OFF, the movement itself (Barefoot is when and why). Both halves read it: the client bends the body to it (Anim), and the server carries the shoe along it (Barefoot), so the
 * shoe's in the hand that's holding it, whoever's watching. A skirt's not the body's while it's sitting (Seat): it's on the ground round it, and over its legs.
 *   SHOES down on the ground; hold of one foot, two tugs, and off it pops; round and down beside it; the other; the pair put straight; then back on both hands, face up to the sun.
 *   NAILS a coat of polish, one foot and then the other, a brush in its right hand; and a look at how it's come out.
 * The body, and how it sits, are SitPose's. The shoes go on its right; the other side is the same, seen in a mirror. Putting them on is all of it backwards.
 */
public final class ShoePose {
	private ShoePose() {}

	/** when each thing happens: popped off (the first shoe, the second), in the hand, down; the pair put straight; and all done */
	public static final class Times { public final int[] pop, hand, set; public final int pat, end; Times(int[] p, int[] h, int[] s, int pat, int end) { pop = p; hand = h; set = s; this.pat = pat; this.end = end; } }
	static final Times TIMES = new Times(new int[] { 34, 72 }, new int[] { 39, 77 }, new int[] { 50, 88 }, 94, 104);
	public static Times times(Rig r) { return TIMES; }

	/** how fast they go back on */
	public static final float BACK = 1.5f;
	public static int backTicks(Rig r) { return (int) Math.ceil(times(r).end / BACK); }
	public static int backStayTicks(Rig r) { return (int) Math.ceil((times(r).end - SAT) / BACK); }

	/** where a shoe is: the middle of its sole, how it's turned (degrees: round to its left; toe down) and how big */
	public record Shoe(Vector3f at, float turn, float tip, float size) {}
	/** two tugs, growing, in the ticks up to a pop */
	private static float tug(float t, int pop) { float u = (t - (pop - 13)) / 13f; return u <= 0 || u >= 1 ? 0 : (float) Math.sin(u * Math.PI * 4) * (0.5f + 0.5f * u); }

	/** where each of the pair stands once it's off (0 the first, its right): on the ground, or on a shelf at its side. Set down not quite straight, till it's seen to */
	public static Shoe rest(Rig r, boolean shelf, int n, boolean straight) {
		float gap = r.apart() * r.k(), off = straight ? 0 : n == 0 ? 13 : -10;
		if (!shelf) return new Shoe(new Vector3f(-((r.gown() ? 0.58f : 0.5f) + (n == 0 ? gap : 0)), 0, 0.06f), off, 0, 1);
		float size = Math.min(1, 7.6f / 16 / (r.shoe() * r.k()));                                 // (a shelf's half a block high: tall boots just fit)
		float near = 0.62f; if (r.apart() > 3.7f) { near = 1.04f; size = Math.min(size, 0.305f / ((r.apart() * near + 3.9f) * r.k())); }              // (6.4 [feet], the owner: "Some of the new follower's shoes are a bit big on their shoe racks and clip together": broad ones: side by side, and no wider than their place)
		return new Shoe(new Vector3f(-SHELF, 0.25f, (n == 0 ? 0.5f : -0.5f) * gap * size * near), 90 + off * 0.5f, 0, size);
	}
	/** from the middle of the body to where shoes stand on a shelf beside it */
	public static final float SHELF = 0.78f;

	/** the body, t ticks in */
	public static Pose at(Rig r, boolean shelf, float t, float clock) {
		Pose p = new Pose();
		Times w = times(r);
		float down = down(r);
		Shoe a = rest(r, shelf, 0, true), b = rest(r, shelf, 1, true);
		float drop = key(t, 0, 0, 12, down), lean = key(t, 0, 0, 8, 8, 22, 26, 34, 28, 38, 8, 48, 16, 52, 14, 62, 26, 72, 28, 76, 8, 86, 16, 96, 14, 106, -12) - 4 * (tug(t, w.pop[0]) + tug(t, w.pop[1])),
			turn = key(t, 12, 0, 22, -6, 36, -4, 47, -36, 52, -34, 62, 8, 74, 6, 85, -36, 96, -34, 106, 0), tilt = key(t, 38, 0, 48, 16, 52, 14, 60, 0, 76, 0, 86, 16, 96, 16, 106, 0);
		for (int i = 0; i < 2; i++) p.leg[i] = key(t, 0, 0, 12, -82, 16 + 38 * i, -82, 26 + 38 * i, -106, w.pop[i], -107, w.pop[i] + 3, -114, w.pop[i] + 12, -83) + 4 * tug(t, w.pop[i]);
		boolean rest = t > w.end;
		float on = rest ? smooth((t - w.end) / 20f) : 0;                                         // (at its ease: toes going, a slow breath)
		lean += on * 1.5f * (float) Math.sin(clock * 0.045);
		for (int i = 0; i < 2; i++) p.leg[i] += on * 2.5f * (float) Math.sin(clock * 0.11 + i * 2.2);
		p.shift.set(0, -drop, 0); p.fold = drop / down;
		Quaternionf body = new Quaternionf().rotateY(turn * D).rotateZ(tilt * D).rotateX(lean * D);
		p.to.put("body", body); p.to.put("chest", body); p.to.put("skirt", new Quaternionf());
		float waist = r.waist() * r.k() - drop;
		float[] x = crossed(p, r, clock, on);
		legs(p, r, drop, x[0] + x[1] * on * (3 + 3 * (float) Math.sin(clock * 0.07)), x[0] + x[1] * on * (3 + 3 * (float) Math.sin(clock * 0.07 + 1)));
		// ---- the hands: by its sides, to the foot, round with the shoe, down; and in the end behind it, taking its weight
		float grip = r.shoe() * r.k() * 0.9f;
		Vector3f right = new Vector3f(-0.36f, Math.max(0.05f, 0.74f - drop), 0.06f), left = new Vector3f(right).mul(-1, 1, 1), side = new Vector3f(left);
		Vector3f getA = new Vector3f(p.foot[0]).add(0, 0.05f, 0.04f), getB = new Vector3f(p.foot[1]).add(0, 0.05f, 0.04f), setA = new Vector3f(a.at).add(0, grip * a.size, 0), setB = new Vector3f(b.at).add(0, grip * b.size, 0),
			carry = new Vector3f(-0.42f, 0.42f + grip * 0.5f, 0.42f);
		go(right, getA, t, 14, 24); go(right, carry, t, 34, 41); go(right, setA, t, 41, 50); go(right, getB, t, 52, 62); go(right, carry, t, 72, 79); go(right, setB, t, 79, 88); go(right, setA, t, 90, 94);
		go(right, new Vector3f(-0.38f, 0.04f, -0.34f), t, 97, 107);
		go(left, getA, t, 14, 24); go(left, side, t, 34, 42); go(left, getB, t, 52, 62); go(left, new Vector3f(0.38f, 0.04f, -0.34f), t, 74, 84);
		arm(p, r, 0, right, body, waist); arm(p, r, 1, left, body, waist);
		// ---- the head: on what it's doing, then back, for the sun
		float nod = key(t, 0, 0, 14, 14, 32, 6, 38, 10, 48, 20, 60, 10, 74, 8, 86, 20, 96, 14, 108, -13);
		Quaternionf h = new Quaternionf().rotateY(turn * 0.95f * D).rotateZ(tilt * 0.3f * D).rotateX((lean * 0.55f + nod) * D);
		if (rest) h.rotateY(smooth((t - w.end) / 40f) * 11 * (float) Math.sin(clock * 0.021) * D);
		p.to.put("head", h);
		return p;
	}

	/** NAILS: when each foot's done (the right, the left), and when it's up again */
	public static final int[] COAT = { 46, 98 }; public static final int DRY = 160;

	public static Pose nails(Rig r, float t, float clock) {
		Pose p = new Pose();
		float down = down(r), drop = key(t, 0, 0, 12, down);
		float[] on = { key(t, 14, 0, 24, 1, 56, 1, 64, 0), key(t, 66, 0, 76, 1, 108, 1, 116, 0) };
		float both = on[0] + on[1], show = key(t, 116, 0, 126, 1);
		float lean = 17 * both - 9 * show + key(t, 0, 0, 8, 5), turn = -5 * on[0] + 9 * on[1];
		p.shift.set(0, -drop, 0); p.fold = drop / down;
		Quaternionf body = new Quaternionf().rotateY(turn * D).rotateX(lean * D);
		p.to.put("body", body); p.to.put("chest", body); p.to.put("skirt", new Quaternionf());
		for (int i = 0; i < 2; i++) p.leg[i] = key(t, 0, 0, 12, -83) - 33 * on[i] - show * (6 + 5 * (float) Math.sin(clock * 0.22 + i * 2.4));
		legs(p, r, drop, 0, 0);
		float waist = r.waist() * r.k() - drop, dab = 0.022f * (float) Math.sin(clock * 0.5), up = 0.012f * (float) Math.sin(clock * 0.9);
		Vector3f right = new Vector3f(-0.30f, Math.max(0.10f, 0.80f - drop), 0.14f), left = new Vector3f(right).mul(-1, 1, 1);
		for (int i = 0; i < 2; i++) {
			right.lerp(toe(r, p, i, t).add(-0.03f + dab * 0.4f, 0.11f + up, -0.15f), on[i]);              // (her nails face her, with her foot up: the brush comes at them from this side)
			left.lerp(new Vector3f(p.hip[i]).lerp(p.foot[i], 0.86f).add(i == 0 ? 0.02f : 0.06f, 0.05f, -0.03f), on[i]);      // (and the other hand at her ankle, keeping it still)
		}
		right.lerp(new Vector3f(-0.38f, 0.04f, -0.30f), show); left.lerp(new Vector3f(0.38f, 0.04f, -0.30f), show);
		arm(p, r, 0, right, body, waist); arm(p, r, 1, left, body, waist);
		p.to.put("head", new Quaternionf().rotateY(turn * D).rotateZ(9 * show * (float) Math.sin(clock * 0.09) * D).rotateX((lean * 0.35f + 5 * both + 24 * show) * D));
		return p;
	}

	/** sat down with its legs out, and a little lotion for its heels: one foot drawn up, and then the other */
	static Pose cream(Rig r, float t, float clock) {
		Pose p = new Pose(); float down = down(r), drop = key(t, 0, 0, 12, down);
		float[] on = { key(t, 40, 0, 52, 1, 132, 1, 142, 0), key(t, 144, 0, 156, 1, 236, 1, 246, 0) }; float both = on[0] + on[1], lean = 17 * both + key(t, 0, 0, 8, 6), rub = (float) Math.sin(clock * 0.2);
		p.shift.set(0, -drop, 0); p.fold = drop / down;
		Quaternionf body = new Quaternionf().rotateX(lean * D);
		p.to.put("body", body); p.to.put("chest", body); p.to.put("skirt", new Quaternionf());
		for (int i = 0; i < 2; i++) p.leg[i] = key(t, 0, 0, 12, -83) - 32 * on[i];
		legs(p, r, drop, 0, 0);
		float waist = r.waist() * r.k() - drop;
		Vector3f right = new Vector3f(-0.06f, waist + 0.16f, 0.30f), left = new Vector3f(0.06f, waist + 0.22f, 0.30f);
		for (int i = 0; i < 2; i++) { right.lerp(new Vector3f(p.foot[i]).add(-0.08f, 0.04f + 0.05f * rub, -0.02f), on[i]); left.lerp(new Vector3f(p.foot[i]).add(0.08f, 0.04f - 0.05f * rub, -0.02f), on[i]); }
		arm(p, r, 0, right, body, waist); arm(p, r, 1, left, body, waist);
		p.to.put("head", new Quaternionf().rotateX((lean * 0.35f + 5 * both + 5) * D));
		return p;
	}

	/** SOCKS: one foot and then the other, each so long; off, on, or off with the old and on with the new */
	public static final int SAT = 12, SOCK = 32, SOCK0 = 14, TOE_OFF = 18, TOE_ON = 11;
	static int feet(String what) { return what.equals("sockswap") ? 4 : 2; }
	static boolean puts(String what, int step) { return what.equals("sockon") || what.equals("sockswap") && step > 1; }
	public static int sockEnd(String what) { return SOCK0 + SOCK * feet(what) + 8; }
	/** along its foot, from the cuff (0) round the heel to the toes (1) */
	static Vector3f grip(Rig r, Pose p, int i, float s) {
		float k = r.k(), y = s < 0.45f ? 3.1f + (0.9f - 3.1f) * s / 0.45f : 0.9f + (0.45f - 0.9f) * (s - 0.45f) / 0.55f, z = s < 0.45f ? 0.2f * s / 0.45f : 0.2f + 3.1f * (s - 0.45f) / 0.55f;
		return new Vector3f(0, y * k, z * k).rotate(p.to.get(i == 0 ? "legr" : "legl")).add(p.foot[i]);
	}
	/** by its side, where they're dropped, and picked up from */
	static Vector3f aside(int i) { return new Vector3f(-0.52f - 0.10f * i, 0.10f, 0.12f + 0.26f * i); }
	static Pose socks(Rig r, String what, float t, float clock) {
		Pose p = new Pose(); float down = down(r), drop = key(t, 0, 0, 12, down); float[] on = new float[2]; int n = feet(what);
		for (int s = 0; s < n; s++) on[s % 2] += key(t - SOCK0 - SOCK * s, 0, 0, 7, 1, SOCK - 7, 1, SOCK, 0);
		float both = Math.min(1, on[0] + on[1]), lean = 18 * both + key(t, 0, 0, 8, 6);
		p.shift.set(0, -drop, 0); p.fold = drop / down;
		Quaternionf body = new Quaternionf().rotateY((6 * on[1] - 6 * on[0]) * D).rotateX(lean * D);
		p.to.put("body", body); p.to.put("chest", body); p.to.put("skirt", new Quaternionf());
		for (int i = 0; i < 2; i++) p.leg[i] = key(t, 0, 0, 12, -83) - 34 * on[i];
		legs(p, r, drop, 0, 0);
		float waist = r.waist() * r.k() - drop; Vector3f right = new Vector3f(-0.12f, waist + 0.14f, 0.28f), left = new Vector3f(0.12f, waist + 0.14f, 0.28f);
		int s = (int) Math.floor((t - SOCK0) / SOCK);
		if (s >= 0 && s < n) {
			int i = s % 2; float u = t - SOCK0 - SOCK * s; boolean puts = puts(what, s);
			float at = puts ? key(u, 0, 1, TOE_ON, 1, 23, 0) : key(u, 0, 0, 8, 0, TOE_OFF, 1), tug = puts || u < 8 || u > TOE_OFF ? 0 : 0.04f * (float) Math.sin(u * 1.9);
			Vector3f g = grip(r, p, i, Math.max(0, at + tug));
			right.lerp(new Vector3f(g).add(-0.07f, 0.03f, 0), on[i]); left.lerp(new Vector3f(g).add(0.07f, 0.03f, 0), on[i]);
			right.lerp(aside(i), puts ? key(u, 0, 1, 2, 1, 9, 0) : key(u, TOE_OFF, 0, 25, 1, SOCK - 1, 0));       // (got from its side; or dropped there)
		}
		arm(p, r, 0, right, body, waist); arm(p, r, 1, left, body, waist);
		p.to.put("head", new Quaternionf().rotateY((8 * on[1] - 8 * on[0]) * D).rotateX((lean * 0.35f + 8 * both + 4) * D));
		return p;
	}

	/** which of a bare leg's floats say what (shoes_art.py has the same): length, wiggle start, toe pose, wiggle duration, flip-flop/slipper flap, sock grime, bare sole state, nail finish, jewelry style, toe wiggle mode */
	public static final int LENGTH = 6, BEGAN = 7, TOES = 8, TICKS = 9;
	/** how far a flip-flop or slipper's sole hangs (client: Flops) */
	public static final int FLAP = 10;
	/** bare sole state (0 clean, 1 sand, 2 mud1, 3 mud2, 4 wet, 5 bandage), nail finish (0-3), jewelry (0-7), toe wiggle mode (0 normal, 1 splay, 2 startled) */
	public static final int SOLE = 12, FINISH = 13, JEWEL = 14, MODE = 15;
	public static final int MODE_NORMAL = 0, MODE_SPLAY = 1, MODE_STARTLED = 2;
	/** once there and back, the big one and then the rest */
	public static final int WIGGLE = 26;
	/** how its toes are, t ticks into a wiggle of so many: from -8 to 8, and 0 is still. It comes on gently and dies away */
	public static float toes(float t, float ticks) { return toes(t, ticks, MODE_NORMAL); }
	/** expanded toe vocabulary: 0 = alternating curl/lift (-8..8), 1 = wide toe-splay (+9..+12), 2 = rapid startled flutter */
	public static float toes(float t, float ticks, int mode) {
		if (t <= 0 || t >= ticks) return 0;
		float env = smooth(t / 7) * smooth((ticks - t) / 9);
		if (mode == MODE_SPLAY) return 8.5f + 3.5f * env * (0.65f + 0.35f * (float) Math.sin(Math.PI * t / 18.0));
		if (mode == MODE_STARTLED) return 8 * env * (float) Math.sin(2 * Math.PI * t / 11.0);
		return 8 * smooth(t / 9) * smooth((ticks - t) / 11) * (float) Math.sin(2 * Math.PI * t / WIGGLE);
	}

	/** the nail that's being done, t ticks in: from the big toe out, a stroke or two for each */
	static Vector3f toe(Rig r, Pose p, int i, float t) {
		float n = Math.max(0, Math.min(4.99f, (t - (i == 0 ? 24 : 76)) / 6.4f)), at = (float) Math.floor(n), in = i == 0 ? 1 : -1;
		float x = in * (0.72f - 0.36f * at), z = 2.80f - 0.10f * at + 0.10f * (float) Math.sin(n * Math.PI * 4);
		return new Vector3f(x * r.k(), 0.62f * r.k(), z * r.k()).rotate(p.to.get(i == 0 ? "legr" : "legl")).add(p.foot[i]);
	}
	/** the tip of the brush, and (into) which way it points: on the nail, or, between feet, ahead of the hand it's in */
	public static Vector3f brush(Rig r, Pose p, float t, Vector3f way) {
		float a = key(t, 14, 0, 24, 1, 56, 1, 64, 0), b = key(t, 66, 0, 76, 1, 108, 1, 116, 0);
		Vector3f tip = new Vector3f(p.hand[0]).add(0.02f, -0.06f, 0.18f);
		if (a > 0) tip.lerp(toe(r, p, 0, t), a); else if (b > 0) tip.lerp(toe(r, p, 1, t), b);
		way.set(tip).sub(p.hand[0]); if (way.length() < 0.02f) way.set(0, -0.3f, 1); way.normalize();
		return tip;
	}

	/** where a shoe is, t ticks in (n: 0 the first off, its right); null while it's on the foot */
	public static Shoe shoe(Rig r, boolean shelf, int n, float t) {
		Times w = times(r);
		if (t < w.pop[n]) return null;
		Shoe rest = rest(r, shelf, n, t >= w.pat);
		if (t >= w.set[n]) return rest;
		Pose p = at(r, shelf, t, 0), was = at(r, shelf, w.pop[n], 0);
		float in = smooth((t - w.pop[n]) / (w.hand[n] - w.pop[n])), tip0 = was.leg[n];
		// (off along the leg: a tall boot has further to come)
		Vector3f from = new Vector3f(0, -(0.05f + r.shoe() * r.k() * 0.55f) * Math.min(1, (t - w.pop[n]) / 3f), 0).rotateX(tip0 * D).add(was.foot[n]);
		Vector3f held = new Vector3f(p.hand[0]).sub(0, r.shoe() * r.k() * 0.9f, 0);
		Vector3f at = from.lerp(held, in);
		float tip = tip0 * (1 - in);
		float down = smooth((t - (w.set[n] - 6)) / 6f), turn = rest.turn * smooth((t - w.hand[n]) / (w.set[n] - w.hand[n]));
		at.lerp(rest.at, down);
		return new Shoe(at, turn, tip, 1 + (rest.size - 1) * down);
	}

	// ---------------------------------------------------------------- the other way round
	public static Shoe mirror(Shoe s) { return s == null ? null : new Shoe(new Vector3f(s.at).mul(-1, 1, 1), -s.turn, s.tip, s.size); }

	/** the gesture's name, as the client's told it: shoes/<off|on|rest|nails|sit|nap>/<ground|shelf>/<r|l>/<gown|-> */
	public static String name(boolean on, boolean shelf, boolean left, Rig r) { return name(on ? "on" : "off", shelf, left, r); }
	public static String name(String what, boolean shelf, boolean left, Rig r) { return "shoes/" + what + "/" + (shelf ? "shelf" : "ground") + "/" + (left ? "l" : "r") + "/" + (r.gown() ? "gown" : "-"); }

	public static String name(String what, Rig r) { return "shoes/" + what + "/ground/r/" + (r.gown() ? "gown" : "-"); }

	/** (SitPose.read) the body for a gesture of that name, el ticks since it began */
	static Pose read(String name, String key, float el, float clock) {
		Pose p = pose(name, key, el, clock);
		if (p != null && key.equals("keeper")) keeper(p, clock);
		return p;
	}
	static void keeper(Pose p, float clock) {
		// (hers: her feet are parts of their own; and her wings, folded up out of the sand, wherever the pack had them)
		p.to.put("footr", p.to.get("legr")); p.to.put("footl", p.to.get("legl"));
		Quaternionf body = p.to.get("body");
		for (int i = 0; i < 2; i++) {
			int s = i == 0 ? 1 : -1; String sd = i == 0 ? "r" : "l"; float up = (float) Math.sin(clock * 0.05) * 3;
			float[] lift = { 14 + up, 34 + up * 0.6f, 62 - up * 0.4f }; String[] w = { "u", "m", "l" };
			for (int k = 0; k < 3; k++) p.to.put("wing_" + w[k] + sd, new Quaternionf(body).rotateY(-12 * s * D).rotateZ(-lift[k] * s * D));
		}
	}
	/** standing idle habit: lifting right foot to rub arch/toes against opposite calf/ankle */
	private static Pose rub(Rig r, float t, float clock) {
		Pose p = new Pose(); float on = key(t, 0, 0, 10, 1, 48, 1, 60, 0);
		float rub = (float) Math.sin(clock * 0.45) * 8 * on;
		Quaternionf body = new Quaternionf().rotateZ(4 * on * D);
		p.to.put("body", body); p.to.put("chest", body); p.to.put("skirt", new Quaternionf());
		p.leg[0] = -28 * on + rub; p.leg[1] = 0;
		legs(p, r, 0, 14 * on, 0);
		p.to.put("head", new Quaternionf().rotateX(10 * on * D).rotateY(-8 * on * D));
		return p;
	}
	/** standing idle habit: rising onto tiptoes to stretch arches, then rocking back onto heels */
	private static Pose tiptoe(Rig r, float t, float clock) {
		Pose p = new Pose();
		float rise = key(t, 0, 0, 14, 1, 30, 1, 40, 0);
		float rock = key(t, 40, 0, 50, 1, 66, 1, 76, 0);
		p.shift.set(0, 0.08f * rise, 0);
		Quaternionf body = new Quaternionf().rotateX((-5 * rise + 6 * rock) * D);
		p.to.put("body", body); p.to.put("chest", body); p.to.put("skirt", new Quaternionf());
		p.leg[0] = 10 * rise - 12 * rock; p.leg[1] = 10 * rise - 12 * rock;
		legs(p, r, 0, 0, 0);
		float waist = r.waist() * r.k();
		arm(p, r, 0, new Vector3f(-0.34f - 0.08f * rise, waist + 0.14f * rise, 0.08f), body, waist);
		arm(p, r, 1, new Vector3f(0.34f + 0.08f * rise, waist + 0.14f * rise, 0.08f), body, waist);
		p.to.put("head", new Quaternionf().rotateX((-8 * rise + 12 * rock) * D));
		return p;
	}
	/** seated barefoot habit: crossing right ankle over left knee to inspect polish or rub a sore arch */
	private static Pose cross(Rig r, float t, float clock) {
		Pose p = new Pose(); float down = down(r), drop = key(t, 0, 0, 12, down);
		float on = key(t, 12, 0, 24, 1, 130, 1, 144, 0), rub = (float) Math.sin(clock * 0.28);
		p.shift.set(0, -drop, 0); p.fold = drop / down;
		Quaternionf body = new Quaternionf().rotateX((14 * on) * D).rotateY(-6 * on * D);
		p.to.put("body", body); p.to.put("chest", body); p.to.put("skirt", new Quaternionf());
		p.leg[0] = key(t, 0, 0, 12, -82) - 24 * on; p.leg[1] = key(t, 0, 0, 12, -82);
		legs(p, r, drop, 22 * on, -4 * on);
		float waist = r.waist() * r.k() - drop;
		Vector3f right = new Vector3f(-0.26f, Math.max(0.10f, 0.72f - drop), 0.16f);
		Vector3f left = new Vector3f(0.26f, Math.max(0.10f, 0.72f - drop), 0.16f);
		right.lerp(new Vector3f(p.foot[0]).add(-0.06f, 0.06f + 0.04f * rub, -0.02f), on);
		left.lerp(new Vector3f(p.foot[0]).add(0.06f, 0.05f - 0.03f * rub, -0.02f), on);
		arm(p, r, 0, right, body, waist); arm(p, r, 1, left, body, waist);
		p.to.put("head", new Quaternionf().rotateX((18 * on) * D).rotateY(-8 * on * D));
		return p;
	}
	/** rare stubbed-toe 3-second comical one-footed hop holding foot */
	private static Pose stub(Rig r, float t, float clock) {
		Pose p = new Pose(); float on = key(t, 0, 0, 6, 1, 50, 1, 60, 0);
		float hop = on * Math.abs((float) Math.sin(t * 0.42)) * 0.14f;
		p.shift.set(0, hop, 0);
		Quaternionf body = new Quaternionf().rotateX(20 * on * D).rotateZ(7 * on * D);
		p.to.put("body", body); p.to.put("chest", body); p.to.put("skirt", new Quaternionf());
		p.leg[0] = -68 * on; p.leg[1] = 6 * on;
		legs(p, r, 0, 0, 0);
		float waist = r.waist() * r.k();
		arm(p, r, 0, new Vector3f(p.foot[0]).add(-0.05f, 0.05f, 0), body, waist);
		arm(p, r, 1, new Vector3f(0.42f, waist + 0.18f, 0.08f), body, waist);
		p.to.put("head", new Quaternionf().rotateX(22 * on * D));
		return p;
	}
	/** campfire warming / towel-drying seated pose: legs extended forward, warming soles or patting dry */
	private static Pose firewarm(Rig r, float t, float clock, boolean towel) {
		Pose p = new Pose(); float down = down(r), drop = key(t, 0, 0, 12, down);
		float on = key(t, 12, 0, 22, 1);
		float sway = (float) Math.sin(clock * (towel ? 0.35 : 0.12));
		p.shift.set(0, -drop, 0); p.fold = drop / down;
		Quaternionf body = new Quaternionf().rotateX((towel ? 18 : -10) * on * D);
		p.to.put("body", body); p.to.put("chest", body); p.to.put("skirt", new Quaternionf());
		for (int i = 0; i < 2; i++) p.leg[i] = key(t, 0, 0, 12, -82) - (towel ? 14 : 6) * on + on * 5 * (float) Math.sin(clock * 0.14 + i * 2.1);
		legs(p, r, drop, 0, 0);
		float waist = r.waist() * r.k() - drop;
		if (towel) {
			Vector3f right = new Vector3f(p.foot[0]).add(-0.04f + 0.05f * sway, 0.08f, -0.02f);
			Vector3f left = new Vector3f(p.foot[1]).add(0.04f - 0.05f * sway, 0.08f, -0.02f);
			arm(p, r, 0, right, body, waist); arm(p, r, 1, left, body, waist);
		} else {
			arm(p, r, 0, new Vector3f(-0.36f, 0.05f, -0.28f), body, waist);
			arm(p, r, 1, new Vector3f(0.36f, 0.05f, -0.28f), body, waist);
		}
		p.to.put("head", new Quaternionf().rotateX((towel ? 20 : -4) * on * D));
		return p;
	}
	/** doormat standing sole-wipe (quick alternating brush forward/back) */
	private static Pose wipe(Rig r, float t, float clock) {
		Pose p = new Pose(); float on = key(t, 0, 0, 6, 1, 34, 1, 42, 0);
		int foot = t < 20 ? 0 : 1;
		float brush = (float) Math.sin(t * 0.75) * 18 * on;
		Quaternionf body = new Quaternionf().rotateX(6 * on * D);
		p.to.put("body", body); p.to.put("chest", body); p.to.put("skirt", new Quaternionf());
		p.leg[foot] = brush; p.leg[1 - foot] = 0;
		legs(p, r, 0, 0, 0);
		p.to.put("head", new Quaternionf().rotateX(16 * on * D));
		return p;
	}

	/** Quick standing kick-off (shoes): slight balance lean, crisp flick of right then left foot. p.fold = 0 so skirt stays cleanly on waist. */
	public static final int KICK_END = 44, STAND_END = 62, PEEL_END = 52, TOE_END = 48;
	public static final int[] KICK_POP = { 16, 32 }, STAND_POP = { 24, 48 }, PEEL_POP = { 20, 40 }, TOE_POP = { 18, 36 };
	private static Pose kickoff(Rig r, float t, float clock) {
		Pose p = new Pose();
		float on = key(t, 0, 0, 6, 1, KICK_END - 8, 1, KICK_END, 0);
		float rKick = key(t, 6, 0, 11, -18, 16, 26, 22, 0);
		float lKick = key(t, 22, 0, 27, -18, 32, 26, 38, 0);
		float sway = (float) ((key(t, 6, 0, 11, 1, 20, 0) - key(t, 22, 0, 27, 1, 36, 0)) * 7);
		Quaternionf body = new Quaternionf().rotateX(-5 * on * D).rotateZ(sway * D);
		p.to.put("body", body); p.to.put("chest", body); p.to.put("skirt", new Quaternionf());
		p.leg[0] = rKick; p.leg[1] = lKick;
		legs(p, r, 0, 3 * on, 3 * on);
		float waist = r.waist() * r.k();
		arm(p, r, 0, new Vector3f(-0.42f, waist + 0.08f, 0.04f), body, waist);
		arm(p, r, 1, new Vector3f(0.42f, waist + 0.08f, 0.04f), body, waist);
		p.to.put("head", new Quaternionf().rotateX(14 * on * D).rotateZ(-sway * 0.4f * D));
		return p;
	}
	/** Standing one-footed shoe removal: balances on one leg while reaching down to tug the other shoe off. */
	private static Pose standoff(Rig r, float t, float clock) {
		Pose p = new Pose();
		float rUp = key(t, 4, 0, 12, 1, 26, 1, 32, 0);
		float lUp = key(t, 30, 0, 38, 1, 52, 1, 58, 0);
		float both = Math.min(1, rUp + lUp);
		float tugR = rUp * (float) Math.sin(t * 1.1) * 4, tugL = lUp * (float) Math.sin(t * 1.1) * 4;
		Quaternionf body = new Quaternionf().rotateX(16 * both * D).rotateZ((6 * rUp - 6 * lUp) * D);
		p.to.put("body", body); p.to.put("chest", body); p.to.put("skirt", new Quaternionf());
		p.leg[0] = -48 * rUp + tugR; p.leg[1] = -48 * lUp + tugL;
		// Positive roll turns BOTH legs outward cleanly (s = -1 right, +1 left) — prevents left leg clipping inward!
		legs(p, r, 0, 6 * rUp, 6 * lUp);
		float waist = r.waist() * r.k();
		Vector3f rh = new Vector3f(-0.34f, waist + 0.06f, 0.06f);
		Vector3f lh = new Vector3f(0.34f, waist + 0.06f, 0.06f);
		rh.lerp(new Vector3f(p.foot[0]).add(-0.04f, 0.04f, 0.02f), rUp);
		lh.lerp(new Vector3f(p.foot[1]).add(0.04f, 0.04f, 0.02f), lUp);
		arm(p, r, 0, rh, body, waist); arm(p, r, 1, lh, body, waist);
		p.to.put("head", new Quaternionf().rotateX(18 * both * D).rotateY((-6 * rUp + 6 * lUp) * D));
		return p;
	}
	/** Standing quick sock peel-off: lifts foot forward while both hands tug the sock off from cuff to toes. */
	private static Pose peeloff(Rig r, float t, float clock) {
		Pose p = new Pose();
		float rUp = key(t, 2, 0, 9, 1, 22, 1, 27, 0);
		float lUp = key(t, 26, 0, 33, 1, 46, 1, 51, 0);
		float both = Math.min(1, rUp + lUp);
		float tug = (float) Math.sin(t * 1.45) * 0.04f * both;
		Quaternionf body = new Quaternionf().rotateX(20 * both * D).rotateZ((5 * rUp - 5 * lUp) * D);
		p.to.put("body", body); p.to.put("chest", body); p.to.put("skirt", new Quaternionf());
		p.leg[0] = -42 * rUp; p.leg[1] = -42 * lUp;
		legs(p, r, 0, 4 * rUp, 4 * lUp);
		float waist = r.waist() * r.k();
		Vector3f rh = new Vector3f(-0.32f, waist + 0.08f, 0.08f);
		Vector3f lh = new Vector3f(0.32f, waist + 0.08f, 0.08f);
		rh.lerp(new Vector3f(p.foot[0]).add(-0.09f, 0.05f + tug, 0.03f), rUp);
		lh.lerp(new Vector3f(p.foot[0]).add(0.09f, 0.05f - tug, 0.03f), rUp);
		rh.lerp(new Vector3f(p.foot[1]).add(-0.09f, 0.05f + tug, 0.03f), lUp);
		lh.lerp(new Vector3f(p.foot[1]).add(0.09f, 0.05f - tug, 0.03f), lUp);
		arm(p, r, 0, rh, body, waist); arm(p, r, 1, lh, body, waist);
		p.to.put("head", new Quaternionf().rotateX(20 * both * D));
		return p;
	}
	/** Standing casual heel-to-heel slip-off: uses the opposite foot behind the heel to slip shoes off effortlessly. */
	private static Pose toeoff(Rig r, float t, float clock) {
		Pose p = new Pose();
		float rOff = key(t, 4, 0, 12, 1, 20, 1, 24, 0);
		float lOff = key(t, 24, 0, 32, 1, 40, 1, 44, 0);
		float both = Math.min(1, rOff + lOff);
		Quaternionf body = new Quaternionf().rotateX(6 * both * D).rotateZ((-4 * rOff + 4 * lOff) * D);
		p.to.put("body", body); p.to.put("chest", body); p.to.put("skirt", new Quaternionf());
		p.leg[0] = -10 * rOff + 14 * lOff;
		p.leg[1] = 14 * rOff - 10 * lOff;
		legs(p, r, 0, 6 * rOff, 6 * lOff);
		float waist = r.waist() * r.k();
		arm(p, r, 0, new Vector3f(-0.34f, waist + 0.05f, 0.04f), body, waist);
		arm(p, r, 1, new Vector3f(0.34f, waist + 0.05f, 0.04f), body, waist);
		p.to.put("head", new Quaternionf().rotateX(16 * both * D));
		return p;
	}

	private static Pose pose(String name, String key, float el, float clock) {
		String[] w = name.split("/");
		Rig r = w.length < 5 ? null : of(key, w[4].equals("gown"));
		if (r == null) return null;
		if (w[1].equals("nails") || w[1].equals("nails+")) return nails(r, w[1].endsWith("+") ? el + SAT : el, clock);
		if (w[1].equals("kickoff")) return kickoff(r, el, clock);
		if (w[1].equals("standoff")) return standoff(r, el, clock);
		if (w[1].equals("peeloff")) return peeloff(r, el, clock);
		if (w[1].equals("toeoff")) return toeoff(r, el, clock);
		if (w[1].equals("on") || w[1].equals("on+")) {
			float minT = w[1].equals("on+") ? SAT : 0;
			Pose p = at(r, w[2].equals("shelf"), Math.max(minT, times(r).end - el * BACK), clock);
			return w[3].equals("l") ? SitPose.mirror(p) : p;
		}
		if (w[1].endsWith("+")) {
			Pose p = socks(r, w[1].substring(0, w[1].length() - 1), el + SAT, clock);          // (sat down already)
			return w[3].equals("l") ? SitPose.mirror(p) : p;
		}
		if (w[1].startsWith("sock")) {
			Pose p = socks(r, w[1], el, clock);
			return w[3].equals("l") ? SitPose.mirror(p) : p;
		}
		if (w[1].equals("cream") || w[1].equals("cream+")) return cream(r, w[1].endsWith("+") ? el + SAT : el, clock);
		if (w[1].equals("rub")) return rub(r, el, clock);
		if (w[1].equals("tiptoe")) return tiptoe(r, el, clock);
		if (w[1].equals("cross")) return cross(r, el, clock);
		if (w[1].equals("stub")) return stub(r, el, clock);
		if (w[1].equals("firewarm")) return firewarm(r, el, clock, false);
		if (w[1].equals("towel")) return firewarm(r, el, clock, true);
		if (w[1].equals("wipe")) return wipe(r, el, clock);
		if (w[1].equals("rest")) { Pose p = at(r, false, TIMES.end + 2 + el, clock); p.fold = smooth(el / 14); return p; }      // (nothing to take off: straight down)
		Pose p = at(r, w[2].equals("shelf"), w[1].equals("on") ? Math.max(0, times(r).end - el * BACK) : el, clock);
		return w[3].equals("l") ? SitPose.mirror(p) : p;
	}
}
