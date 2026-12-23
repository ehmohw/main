package net.blackmarket.companion.life;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/**
 * SHOES OFF, the movement itself (Barefoot is when and why). Both halves read it: the client bends the body to it (Anim), and the server carries the shoe along it (Barefoot), so the
 * shoe's in the hand that's holding it, whoever's watching. A skirt's not the body's while it's sitting (Seat): it's on the ground round it, and over its legs.
 *   SHOES down on the ground; hold of one foot, two tugs, and off it pops; round and down beside it; the other; the pair put straight; then back on both hands, face up to the sun.
 *   NAILS a coat of polish, one foot and then the other, a brush in its right hand; and a look at how it's come out.
 * Everything's from the feet, in blocks: x to its left, y up, z ahead. The shoes go on its right; the other side is the same, seen in a mirror. Putting them on is all of it backwards.
 */
public final class ShoePose {
	private ShoePose() {}

	/** a body, in its own design units (feet at 0; k: how big one is): hips, the middle it bends at, shoulders, elbow, palm; how tall the shoe is, and how far apart a pair stands; how far down the leg
	 *  the part that's drawn begins (Ava's is only what shows under her gown), and how far out from the middle its joint is if that isn't at the hip (the Keeper's feet are on her skirt's), and how far ahead of it they are; a gown to the floor */
	public record Rig(float k, float hipX, float hipY, float waist, float shX, float shY, float elX, float elY, float palmX, float palmY, boolean fore, float shoe, float apart, float knee, float aside, float ahead, boolean gown) {}

	public static final Rig EMMA = new Rig(0.85f / 16, 1.7f, 11, 11, 4.6f, 22.4f, 4.6f, 18, 4.6f, 13.6f, false, 1.9f, 3.0f, 0, 0, 0, false),
		CELI = new Rig(0.85f / 16, 1.8f, 13, 13, 4.7f, 23.2f, 4.9f, 18.8f, 4.9f, 12.6f, true, 10.6f, 3.4f, 0, 0, 0, false),
		AVA = new Rig(0.92f / 16, 1.5f, 13, 13, 4.2f, 23, 4.7f, 18.6f, 4.9f, 13, true, 1.1f, 2.7f, 7, 0, 0, true),
		PEARL = new Rig(0.92f / 16, 1.5f, 13, 13, 4, 23, 4.5f, 18.4f, 4.7f, 13, true, 1.0f, 2.5f, 0, 0, 0, false),
		REGAL = new Rig(0.92f / 16, 1.5f, 13, 13, 4, 23, 4.5f, 18.4f, 4.7f, 13, true, 1.0f, 2.5f, 0, 0, 0, true);

	/** (the Keeper of Bonds floats: she's measured as she is in the air) */
	public static final Rig KEEPER = new Rig(1 / 16f, 1.7f, 13, 13.2f, 5.65f, 24.6f, 5.65f, 19.4f, 5.65f, 13.8f, true, 0, 0, 3.8f, 1.7f, 2.6f, true);

	/** who can (Barefoot's own list is by the shoes there are; this is by the body) */
	public static Rig of(String key, boolean gown) {
		return switch (key) { case "emma" -> EMMA; case "celi" -> CELI; case "ava" -> AVA; case "keeper" -> KEEPER; case "pearlq" -> gown ? REGAL : PEARL; default -> null; };
	}

	/** when each thing happens: popped off (the first shoe, the second), in the hand, down; the pair put straight; and all done */
	public static final class Times { public final int[] pop, hand, set; public final int pat, end; Times(int[] p, int[] h, int[] s, int pat, int end) { pop = p; hand = h; set = s; this.pat = pat; this.end = end; } }
	static final Times TIMES = new Times(new int[] { 34, 72 }, new int[] { 39, 77 }, new int[] { 50, 88 }, 94, 104);
	public static Times times(Rig r) { return TIMES; }

	/** how fast they go back on */
	public static final float BACK = 1.5f;
	public static int backTicks(Rig r) { return (int) Math.ceil(times(r).end / BACK); }

	/** where a shoe is: the middle of its sole, how it's turned (degrees: round to its left; toe down) and how big */
	public record Shoe(Vector3f at, float turn, float tip, float size) {}
	public static final class Pose {
		public final Map<String, Quaternionf> to = new HashMap<>(); public final Vector3f shift = new Vector3f(); public float fold;
		public final Vector3f[] hand = { new Vector3f(), new Vector3f() }, foot = { new Vector3f(), new Vector3f() };     // (its right, its left)
		public final float[] leg = new float[2]; public final Vector3f[] hip = { new Vector3f(), new Vector3f() };
		/** how far a leg's own joint is from where it was, standing (a short one hangs from a hip that isn't drawn) */
		public final Vector3f[] slip = { new Vector3f(), new Vector3f() };
	}

	private static final float D = (float) Math.PI / 180f;
	private static float smooth(float x) { x = Math.max(0, Math.min(1, x)); return x * x * (3 - 2 * x); }
	/** a value along its times: t0, v0, t1, v1 ... eased from each to the next */
	private static float key(float t, float... k) {
		if (t <= k[0]) return k[1];
		for (int i = 2; i < k.length; i += 2) if (t < k[i]) return k[i - 1] + (k[i + 1] - k[i - 1]) * smooth((t - k[i - 2]) / (k[i] - k[i - 2]));
		return k[k.length - 1];
	}
	/** two tugs, growing, in the ticks up to a pop */
	private static float tug(float t, int pop) { float u = (t - (pop - 13)) / 13f; return u <= 0 || u >= 1 ? 0 : (float) Math.sin(u * Math.PI * 4) * (0.5f + 0.5f * u); }

	/** where each of the pair stands once it's off (0 the first, its right): on the ground, or on a shelf at its side. Set down not quite straight, till it's seen to */
	public static Shoe rest(Rig r, boolean shelf, int n, boolean straight) {
		float gap = r.apart * r.k, off = straight ? 0 : n == 0 ? 13 : -10;
		if (!shelf) return new Shoe(new Vector3f(-((r.gown ? 0.58f : 0.5f) + (n == 0 ? gap : 0)), 0, 0.06f), off, 0, 1);
		float size = Math.min(1, 7.6f / 16 / (r.shoe * r.k));                                 // (a shelf's half a block high: tall boots just fit)
		return new Shoe(new Vector3f(-SHELF, 0.25f, (n == 0 ? 0.5f : -0.5f) * gap * size), 90 + off * 0.5f, 0, size);
	}
	/** from the middle of the body to where shoes stand on a shelf beside it */
	public static final float SHELF = 0.78f;

	/** how far it comes down to sit */
	public static float down(Rig r) { return r.hipY * r.k * 0.86f; }

	private static void legs(Pose p, Rig r, float drop, float... roll) {
		float hip = r.hipY * r.k;
		for (int i = 0; i < 2; i++) {
			int s = i == 0 ? -1 : 1;                                                             // (its right is that way)
			Quaternionf q = new Quaternionf().rotateY(s * roll[i] * D).rotateX(p.leg[i] * D);
			p.to.put(i == 0 ? "legr" : "legl", q);
			p.hip[i].set(s * r.hipX * r.k, hip - drop, 0);
			p.foot[i].set(0, -hip, 0).rotate(q).add(p.hip[i]);
			Vector3f d = new Vector3f(s * r.aside * r.k, r.knee * r.k, r.ahead * r.k);              // (from its own joint up to the hip it turns about; and that goes back under her)
			p.slip[i].set(d).negate().rotate(q).add(d.x, d.y, 0);
		}
	}

	/** ankles crossed, one over the other, for a while, or not: how far (0-1), and which is on top (1 its right, -1 its left). It goes by the clock, so both halves see the same */
	static float[] cross(float clock) {
		float len = 220, n = (float) Math.floor(clock / len), at = clock - n * len;
		int pick = (int) (Math.abs(Math.sin(n * 12.9898) * 43758.5453) % 5);
		return new float[] { pick > 1 ? 0 : smooth(at / 16) * smooth((len - at) / 16), pick == 0 ? 1 : -1 };
	}
	/** (into the legs: each in toward the middle, and the upper one up by a leg's thickness) */
	private static float[] crossed(Pose p, Rig r, float clock, float on) {
		float[] c = cross(clock); float w = c[0] * on, in = (float) Math.toDegrees(Math.atan2(r.hipX + 0.25f, r.hipY - 1.2f));
		p.leg[c[1] > 0 ? 0 : 1] -= 11 * w;
		return new float[] { -in * w, 1 - w };
	}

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
		float waist = r.waist * r.k - drop;
		float[] x = crossed(p, r, clock, on);
		legs(p, r, drop, x[0] + x[1] * on * (3 + 3 * (float) Math.sin(clock * 0.07)), x[0] + x[1] * on * (3 + 3 * (float) Math.sin(clock * 0.07 + 1)));
		// ---- the hands: by its sides, to the foot, round with the shoe, down; and in the end behind it, taking its weight
		float grip = r.shoe * r.k * 0.9f;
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

	/** only sitting: legs out, hands in its lap, looking about. (A nap: nodding over it) */
	public static Pose sit(Rig r, boolean nap, float t, float clock) {
		Pose p = new Pose();
		float down = down(r), drop = key(t, 0, 0, 12, down), breath = (float) Math.sin(clock * (nap ? 0.05 : 0.07)), lean = key(t, 0, 0, 6, 9, 14, nap ? 7 : -3) + breath * (nap ? 1.8f : 0.7f), on = smooth((t - 12) / 20f);
		for (int i = 0; i < 2; i++) p.leg[i] = key(t, 0, 0, 12, -83) + (nap ? 0 : on * 3.5f * Math.max(0, (float) Math.sin(clock * 0.09 + i * Math.PI)));
		p.shift.set(0, -drop, 0); p.fold = drop / down;
		Quaternionf body = new Quaternionf().rotateX(lean * D);
		p.to.put("body", body); p.to.put("chest", body); p.to.put("skirt", new Quaternionf());
		float[] x = crossed(p, r, clock, on);
		legs(p, r, drop, x[0] + x[1] * on * 3, x[0] + x[1] * on * 3);
		float waist = r.waist * r.k - drop;
		Vector3f right = new Vector3f(-0.36f, Math.max(0.05f, 0.74f - drop), 0.06f), left = new Vector3f(right).mul(-1, 1, 1), lap = new Vector3f(0.06f, waist + 0.16f + 0.004f * breath, 0.30f);
		go(right, new Vector3f(lap).mul(-1, 1, 1), t, 9, 18); go(left, lap, t, 9, 18);
		arm(p, r, 0, right, body, waist); arm(p, r, 1, left, body, waist);
		p.to.put("head", nap ? new Quaternionf().rotateZ(9 * on * D).rotateX((lean + 26 * on + 3 * breath) * D) : new Quaternionf().rotateY(on * 14 * (float) Math.sin(clock * 0.023) * D).rotateX((lean * 0.4f + 3) * D));
		return p;
	}

	private static void go(Vector3f v, Vector3f to, float t, float t0, float t1) { v.lerp(to, smooth((t - t0) / (t1 - t0))); }

	/** a hand as near there as its arm will reach: a straight one turned to it, one with an elbow bent to it (the elbow out and back) */
	private static void arm(Pose p, Rig r, int i, Vector3f want, Quaternionf body, float waist) {
		int s = i == 0 ? -1 : 1;
		Vector3f sh = new Vector3f(s * r.shX * r.k, (r.shY - r.waist) * r.k, 0).rotate(body).add(0, waist, 0), d = new Vector3f(want).sub(sh);
		Vector3f up = new Vector3f(s * (r.elX - r.shX) * r.k, (r.elY - r.shY) * r.k, 0), low = new Vector3f(s * (r.palmX - r.elX) * r.k, (r.palmY - r.elY) * r.k, 0);
		String ar = i == 0 ? "armr" : "arml", fo = i == 0 ? "forer" : "forel";
		if (d.length() < 0.02f) d.set(0, -0.02f, 0);
		if (!r.fore) {
			Vector3f all = new Vector3f(up).add(low);
			Quaternionf q = new Quaternionf().rotationTo(all, d);
			p.to.put(ar, q);
			p.hand[i].set(all).rotate(q).add(sh);
			return;
		}
		float l1 = up.length(), l2 = low.length(), far = Math.min(d.length(), (l1 + l2) * 0.995f), n = Math.max(far, Math.abs(l1 - l2) + 0.02f);
		Vector3f dir = new Vector3f(d).normalize(), out = new Vector3f(s * 0.8f, -0.1f, -0.6f);
		out.sub(new Vector3f(dir).mul(out.dot(dir)));
		if (out.length() < 0.05f) out.set(0, 0, -1).sub(new Vector3f(dir).mul(-dir.z));
		out.normalize();
		float along = (l1 * l1 - l2 * l2 + n * n) / (2 * n), side = (float) Math.sqrt(Math.max(0, l1 * l1 - along * along));
		Vector3f el = new Vector3f(dir).mul(along).add(out.mul(side)), hand = new Vector3f(dir).mul(n);
		Quaternionf q1 = new Quaternionf().rotationTo(up, el), q2 = new Quaternionf().rotationTo(low, new Vector3f(hand).sub(el));
		p.to.put(ar, q1); p.to.put(fo, q2);
		p.hand[i].set(low).rotate(q2).add(new Vector3f(up).rotate(q1)).add(sh);
	}

	/** NAILS: when each foot's done (the right, the left), and when it's up again */
	public static final int[] COAT = { 46, 98 }; public static final int DRY = 160;

	public static Pose nails(Rig r, float t, float clock) {
		Pose p = new Pose();
		float down = down(r), drop = key(t, 0, 0, 12, down);
		float[] on = { key(t, 14, 0, 24, 1, 56, 1, 64, 0), key(t, 66, 0, 76, 1, 108, 1, 116, 0) };
		float both = on[0] + on[1], show = key(t, 116, 0, 126, 1);
		float lean = 25 * both - 9 * show + key(t, 0, 0, 8, 5), turn = -5 * on[0] + 9 * on[1];
		p.shift.set(0, -drop, 0); p.fold = drop / down;
		Quaternionf body = new Quaternionf().rotateY(turn * D).rotateX(lean * D);
		p.to.put("body", body); p.to.put("chest", body); p.to.put("skirt", new Quaternionf());
		for (int i = 0; i < 2; i++) p.leg[i] = key(t, 0, 0, 12, -83) - 24 * on[i] - show * (6 + 5 * (float) Math.sin(clock * 0.22 + i * 2.4));
		legs(p, r, drop, 0, 0);
		float waist = r.waist * r.k - drop, dab = 0.022f * (float) Math.sin(clock * 0.5), up = 0.012f * (float) Math.sin(clock * 0.9);
		Vector3f right = new Vector3f(-0.30f, Math.max(0.10f, 0.80f - drop), 0.14f), left = new Vector3f(right).mul(-1, 1, 1);
		for (int i = 0; i < 2; i++) {
			right.lerp(new Vector3f(p.foot[i]).add(-0.05f + dab, 0.15f + up, -0.02f), on[i]);              // (the brush, dabbing)
			left.lerp(new Vector3f(p.foot[i]).add(0.04f, 0.0f, -0.10f), on[i]);                           // (and the other hand, keeping it still)
		}
		right.lerp(new Vector3f(-0.38f, 0.04f, -0.30f), show); left.lerp(new Vector3f(0.38f, 0.04f, -0.30f), show);
		arm(p, r, 0, right, body, waist); arm(p, r, 1, left, body, waist);
		p.to.put("head", new Quaternionf().rotateY(turn * D).rotateZ(9 * show * (float) Math.sin(clock * 0.09) * D).rotateX((lean * 0.6f + 16 * both + 24 * show) * D));
		return p;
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
		Vector3f from = new Vector3f(0, -(0.05f + r.shoe * r.k * 0.55f) * Math.min(1, (t - w.pop[n]) / 3f), 0).rotateX(tip0 * D).add(was.foot[n]);
		Vector3f held = new Vector3f(p.hand[0]).sub(0, r.shoe * r.k * 0.9f, 0);
		Vector3f at = from.lerp(held, in);
		float tip = tip0 * (1 - in);
		float down = smooth((t - (w.set[n] - 6)) / 6f), turn = rest.turn * smooth((t - w.hand[n]) / (w.set[n] - w.hand[n]));
		at.lerp(rest.at, down);
		return new Shoe(at, turn, tip, 1 + (rest.size - 1) * down);
	}

	// ---------------------------------------------------------------- the other way round
	/** the same, with the shoes on its left */
	public static Pose mirror(Pose p) {
		Pose m = new Pose();
		for (var e : p.to.entrySet()) {
			String k = e.getKey(), o = switch (k) { case "armr" -> "arml"; case "arml" -> "armr"; case "forer" -> "forel"; case "forel" -> "forer"; case "legr" -> "legl"; case "legl" -> "legr"; default -> k; };
			Quaternionf q = e.getValue();
			m.to.put(o, new Quaternionf(q.x, -q.y, -q.z, q.w));
		}
		m.shift.set(p.shift); m.fold = p.fold;
		for (int i = 0; i < 2; i++) { m.hand[i].set(p.hand[1 - i]).mul(-1, 1, 1); m.foot[i].set(p.foot[1 - i]).mul(-1, 1, 1); m.leg[i] = p.leg[1 - i]; m.hip[i].set(p.hip[1 - i]).mul(-1, 1, 1); m.slip[i].set(p.slip[1 - i]).mul(-1, 1, 1); }
		return m;
	}
	public static Shoe mirror(Shoe s) { return s == null ? null : new Shoe(new Vector3f(s.at).mul(-1, 1, 1), -s.turn, s.tip, s.size); }

	/** the gesture's name, as the client's told it: shoes/<off|on|rest|nails|sit|nap>/<ground|shelf>/<r|l>/<gown|-> */
	public static String name(boolean on, boolean shelf, boolean left, Rig r) { return "shoes/" + (on ? "on" : "off") + "/" + (shelf ? "shelf" : "ground") + "/" + (left ? "l" : "r") + "/" + (r.gown ? "gown" : "-"); }

	public static String name(String what, Rig r) { return "shoes/" + what + "/ground/r/" + (r.gown ? "gown" : "-"); }

	/** the body for a gesture of that name, el ticks since it began */
	public static Pose read(String name, String key, float el, float clock) {
		Pose p = pose(name, key, el, clock);
		if (p == null || !key.equals("keeper")) return p;
		// (hers: her feet are parts of their own; and her wings, folded up out of the sand, wherever the pack had them)
		p.to.put("footr", p.to.get("legr")); p.to.put("footl", p.to.get("legl"));
		Quaternionf body = p.to.get("body");
		for (int i = 0; i < 2; i++) {
			int s = i == 0 ? 1 : -1; String sd = i == 0 ? "r" : "l"; float up = (float) Math.sin(clock * 0.05) * 3;
			float[] lift = { 14 + up, 34 + up * 0.6f, 62 - up * 0.4f }; String[] w = { "u", "m", "l" };
			for (int k = 0; k < 3; k++) p.to.put("wing_" + w[k] + sd, new Quaternionf(body).rotateY(-12 * s * D).rotateZ(-lift[k] * s * D));
		}
		return p;
	}
	private static Pose pose(String name, String key, float el, float clock) {
		clock += Math.abs(key.hashCode() % 997);                                                    // (not all of them at once)
		String[] w = name.split("/");
		Rig r = w.length < 5 ? null : of(key, w[4].equals("gown"));
		if (r == null) return null;
		if (w[1].equals("nails")) return nails(r, el, clock);
		if (w[1].equals("rest")) { Pose p = at(r, false, TIMES.end + 2 + el, clock); p.fold = smooth(el / 14); return p; }      // (nothing to take off: straight down)
		if (w[1].equals("sit") || w[1].equals("nap")) return sit(r, w[1].equals("nap"), el, clock);
		Pose p = at(r, w[2].equals("shelf"), w[1].equals("on") ? Math.max(0, times(r).end - el * BACK) : el, clock);
		return w[3].equals("l") ? mirror(p) : p;
	}
}
