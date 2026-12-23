package net.blackmarket.companion.life;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/**
 * [skirts] SITTING DOWN, the movement itself: legs out in front, hands in its lap, ankles crossed now and then. Both halves read it: the client bends the body to it (Anim), and the server moves the skirt with it (Seat). Everything's
 * from the feet, in blocks: x to its left, y up, z ahead.
 */
public final class SitPose {
	private SitPose() {}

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

	/** who can, by the body */
	public static Rig of(String key, boolean gown) {
		return switch (key) { case "emma" -> EMMA; case "celi" -> CELI; case "ava" -> AVA; case "keeper" -> KEEPER; case "pearlq" -> gown ? REGAL : PEARL; default -> null; };
	}

	/** the one it's wearing: by its legs (Pearl in her regalia has a gown to the floor) */
	static Rig rig(String key, String leg) { return of(key, leg.startsWith("pq_legr_r") || leg.startsWith("pq_legl_r")); }

	public static final class Pose {
		public final Map<String, Quaternionf> to = new HashMap<>(); public final Vector3f shift = new Vector3f(); public float fold;
		public final Vector3f[] hand = { new Vector3f(), new Vector3f() }, foot = { new Vector3f(), new Vector3f() };     // (its right, its left)
		public final float[] leg = new float[2]; public final Vector3f[] hip = { new Vector3f(), new Vector3f() };
		/** how far a leg's own joint is from where it was, standing (a short one hangs from a hip that isn't drawn) */
		public final Vector3f[] slip = { new Vector3f(), new Vector3f() };
	}

	static final float D = (float) Math.PI / 180f;
	static float smooth(float x) { x = Math.max(0, Math.min(1, x)); return x * x * (3 - 2 * x); }
	/** a value along its times: t0, v0, t1, v1 ... eased from each to the next */
	static float key(float t, float... k) {
		if (t <= k[0]) return k[1];
		for (int i = 2; i < k.length; i += 2) if (t < k[i]) return k[i - 1] + (k[i + 1] - k[i - 1]) * smooth((t - k[i - 2]) / (k[i] - k[i - 2]));
		return k[k.length - 1];
	}
	/** how far it comes down to sit */
	public static float down(Rig r) { return r.hipY * r.k * 0.86f; }

	static void legs(Pose p, Rig r, float drop, float... roll) {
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
	static float[] crossed(Pose p, Rig r, float clock, float on) {
		float[] c = cross(clock); float w = c[0] * on, in = (float) Math.toDegrees(Math.atan2(r.hipX + 0.25f, r.hipY - 1.2f));
		p.leg[c[1] > 0 ? 0 : 1] -= 11 * w;
		return new float[] { -in * w, 1 - w };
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

	static void go(Vector3f v, Vector3f to, float t, float t0, float t1) { v.lerp(to, smooth((t - t0) / (t1 - t0))); }

	/** a hand as near there as its arm will reach: a straight one turned to it, one with an elbow bent to it (the elbow out and back) */
	static void arm(Pose p, Rig r, int i, Vector3f want, Quaternionf body, float waist) {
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

	/** a move of ours, as the client's told it: sits/<sit|nap>/<gown|-> */
	public static String name(String what, Rig r) { return "sits/" + what + "/" + (r.gown ? "gown" : "-"); }
	public static boolean is(String g) {
		if (g.startsWith("shoes/")) return true;   // [feet]
		return g.startsWith("sits/");
	}

	/** the body for a gesture of that name, el ticks since it began: and what's over its legs (Seat's), going as they do */
	public static Pose read(String name, String key, float el, float clock) {
		Pose p = body(name, key, el, clock);
		if (p != null) { p.to.put("lapr", p.to.get("legr")); p.to.put("lapl", p.to.get("legl")); }
		return p;
	}
	private static Pose body(String name, String key, float el, float clock) {
		clock += Math.abs(key.hashCode() % 997);                                                    // (not all of them at once)
		if (name.startsWith("shoes/")) return ShoePose.read(name, key, el, clock);   // [feet]
		String[] w = name.split("/");
		Rig r = w.length < 3 ? null : of(key, w[2].equals("gown"));
		if (r == null) return null;
		Pose p = sit(r, w[1].equals("nap"), el, clock);
		if (key.equals("keeper")) ShoePose.keeper(p, clock);   // [feet]
		return p;
	}

	/** how much of a move is showing, el ticks in, with so many to go: eased in, and out (the client and the server alike) */
	public static float ease(float el, float left) { return smooth(Math.min(1, el / 6f)) * smooth(Math.min(1, left / UP)); }
	/** how long it takes to get up */
	public static final int UP = 16;
}
