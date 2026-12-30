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

	/** 4.2b: Additional human-like bipedal followers (male & female) + dynamic Lightbringer. */
	public static final Rig LEO = new Rig(0.96f / 16, 2.0f, 14.0f, 14.0f, 5.2f, 26.0f, 5.2f, 19.5f, 5.2f, 11.5f, false, 2.4f, 3.6f, 0, 0, 0, false),
		DEMO = new Rig(1.0f / 16, 2.4f, 14.5f, 14.5f, 6.2f, 28.0f, 6.2f, 20.5f, 6.2f, 12.0f, false, 2.6f, 4.4f, 0, 0, 0, false),
		DENNIS = new Rig(1.0f / 16, 2.0f, 8.0f, 8.0f, 5.2f, 17.5f, 5.2f, 13.5f, 5.2f, 9.5f, true, 1.8f, 3.8f, 0, 0, 0, false),
		CHEF = new Rig(1.0f / 16, 1.9f, 7.5f, 7.5f, 4.6f, 16.5f, 4.6f, 12.8f, 4.6f, 9.2f, true, 1.8f, 3.4f, 0, 0, 0, false),
		NEIGHBOR = new Rig(1.0f / 16, 1.9f, 8.0f, 8.0f, 4.4f, 15.8f, 4.4f, 12.2f, 4.4f, 8.8f, true, 1.8f, 3.4f, 0, 0, 0, false),
		TUL = new Rig(1.0f / 16, 2.1f, 15.2f, 15.2f, 5.8f, 28.5f, 5.8f, 21.0f, 5.8f, 12.5f, false, 2.6f, 3.8f, 0, 0, 0, false),
		CAPSHUN = new Rig(1.0f / 16, 1.6f, 12.0f, 12.0f, 4.2f, 22.0f, 4.2f, 17.0f, 4.2f, 12.0f, true, 1.6f, 2.8f, 0, 0, 0, false),
		ASHUR = new Rig(0.95f / 16, 1.8f, 13.2f, 13.2f, 5.6f, 25.5f, 5.6f, 19.5f, 5.6f, 13.0f, true, 1.6f, 3.2f, 0, 0, 0, false),
		LIGHTBRINGER = new Rig(1.0f / 16, 1.8f, 13.5f, 13.5f, 5.0f, 25.0f, 5.0f, 19.0f, 5.0f, 13.0f, true, 1.5f, 3.0f, 7, 0, 0, true);

	/** 5.8: and those since (fol6.py's; Allie Avenger first of all, whose shoes are off more than they're on) */
	/** 7.3: short legs, long tail (its joints: phase72_art.zib_rig) */
	public static final Rig ZIB = new Rig(0.85f / 16, 1.9f, 5.0f, 5.0f, 4.2f, 11.6f, 4.2f, 8.5f, 4.2f, 5.6f, false, 1.0f, 3.8f, 0, 0, 0, false);
	public static final Rig VIVI = new Rig(0.9f / 16, 1.55f, 12, 12.6f, 3.42f, 22.8f, 3.42f, 18.2f, 3.42f, 13.4f, true, 4.4f, 3.2f, 0, 0, 0, false),          // (6.5)
		ALLIE = new Rig(0.9f / 16, 1.75f, 12, 12.6f, 4.06f, 22.8f, 4.06f, 18.2f, 4.06f, 13.6f, true, 6.2f, 3.8f, 0, 0, 0, false),
		EMERSON = new Rig(1.04f / 16, 2.4f, 12, 12.6f, 7.36f, 22.8f, 7.36f, 18.2f, 7.36f, 13.0f, true, 2.4f, 3.8f, 0, 0, 0, false),
		AXEL = new Rig(0.98f / 16, 1.8f, 12, 12.6f, 4.8f, 22.8f, 4.8f, 18.2f, 4.8f, 13.4f, true, 2.4f, 3.6f, 0, 0, 0, false),
		ARISTO = new Rig(1.0f / 16, 1.5f, 12, 12.6f, 4.35f, 22.8f, 4.35f, 18.2f, 4.35f, 13.4f, true, 2.2f, 3.0f, 0, 0, 0, false),
		STEVE = new Rig(0.9375f / 16, 2.0f, 12, 12, 5.0f, 22, 5.0f, 17, 5.0f, 12.6f, false, 2.2f, 4.2f, 0, 0, 0, false);

	/** who can, by the body */
	public static Rig of(String key, boolean gown) {
		return switch (key) {
			case "emma" -> EMMA;
			case "celi" -> CELI;
			case "ava" -> AVA;
			case "keeper" -> KEEPER;
			case "pearlq" -> gown ? REGAL : PEARL;
			case "leo" -> LEO;
			case "demo" -> DEMO;
			case "dennis" -> DENNIS;
			case "chef" -> CHEF;
			case "neighbor" -> NEIGHBOR;
			case "tul" -> TUL;
			case "capshun" -> CAPSHUN;
			case "ashur" -> ASHUR;
			case "allie" -> ALLIE;
			case "vivi" -> VIVI;
			case "emerson" -> EMERSON;
			case "axel" -> AXEL;
			case "aristo" -> ARISTO;
			case "steve" -> STEVE; case "zib" -> ZIB;
			case "lightbringer" -> LIGHTBRINGER;
			default -> null;
		};
	}

	/** the one it's wearing: by its legs (Pearl in her regalia has a gown to the floor) */
	static Rig rig(String key, String leg) { return of(key, leg.startsWith("pq_legr_r") || leg.startsWith("pq_legl_r")); }

	public static final class Pose {
		public final Map<String, Quaternionf> to = new HashMap<>(); public final Vector3f shift = new Vector3f(); public float fold, spin; public int hold;      // (which hand's got it: Care)
		public final Vector3f[] hand = { new Vector3f(), new Vector3f() }, foot = { new Vector3f(), new Vector3f() };     // (its right, its left)
		public final float[] leg = new float[2], bend = new float[2]; public final Vector3f[] hip = { new Vector3f(), new Vector3f() };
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
		// Gentle ankle cross with clear knee/calf separation so legs and boots never clip through each other
		float[] c = cross(clock); float w = c[0] * on, in = (float) Math.toDegrees(Math.atan2(r.hipX * 0.45f, r.hipY));
		p.leg[c[1] > 0 ? 0 : 1] -= 24 * w;
		return new float[] { -in * w, 1 - w };
	}

	/** only sitting: legs out, hands in its lap, looking about. (A nap: nodding over it) */
	public static Pose sit(Rig r, boolean nap, float t, float clock) {
		Pose p = new Pose();
		float down = down(r), drop = key(t, 0, 0, 12, down), breath = (float) Math.sin(clock * (nap ? 0.05 : 0.07)), lean = key(t, 0, 0, 6, 9, 14, nap ? 7 : -3) + breath * (nap ? 1.8f : 0.7f), on = smooth((t - 12) / 20f);
		for (int i = 0; i < 2; i++) p.leg[i] = key(t, 0, 0, 12, -83) + (nap ? 0 : on * 3.5f * (1 - cross(clock)[0]) * Math.max(0, (float) Math.sin(clock * 0.09 + i * Math.PI)));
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

	// ---- lounging (life/Lounge)
	private static final float THICK = 0.1f, OVER = 0.07f;                                      // (half a leg, and its shoe; and how far clear of it the heel is, which the leg uses up on its way over the edge)
	/** how far up legs that long go, to rest on something so high (in hundredths; higher than they'd reach over: up the wall). A leg's all of a piece, and has a back to it: go by the middle of it, and its calf was in the corner of the slab */
	public static float raise(float len, int cm) {
		if (cm >= 90) return 78;
		return (float) Math.min(80, Math.toDegrees(Math.atan(THICK / len) + Math.asin(Math.max(0.2, Math.min(0.99, (cm / 100f + OVER - 0.14f * len) / Math.hypot(len, THICK))))));
	}
	/** ...and how far its hips are from the edge of it: its heel's just over */
	public static float reach(float len, int cm) {
		double a = Math.toRadians(raise(len, cm));
		return cm >= 90 ? len * (float) Math.cos(a) + 0.12f : (float) (len * Math.cos(a) + THICK * Math.sin(a) - Math.min(0.12, OVER / Math.tan(a)));
	}

	/** on its back, propped on its hands behind its head, feet up on something (cm: how high; under 0: nothing, and its legs lie along a bed). The owner: "just hard to see cause she's a bit sunken into the ground": it lay flat, and a head's a good deal deeper than a back */
	private static final float BACK = -64;
	private static float lift(Rig r, int cm) { return cm < 0 ? 1 : raise(r.hipY * r.k, cm); }
	static Pose up(Rig r, int cm, float t, float clock) {
		Pose p = new Pose();
		float a = lift(r, cm), drop = key(t, 0, 0, 14, down(r)), on = smooth((t - 22) / 18f), breath = (float) Math.sin(clock * 0.06), lean = key(t, 0, 0, 8, -14, 24, BACK) + breath * 0.8f * on;
		for (int i = 0; i < 2; i++) p.leg[i] = key(t, 0, 0, 13, -80, 26, -(90 + a)) - on * 3.5f * (1 - cross(clock)[0]) * Math.max(0, (float) Math.sin(clock * 0.08 + i * Math.PI));
		p.shift.set(0, -drop, 0); p.fold = drop / down(r);
		Quaternionf body = new Quaternionf().rotateX(lean * D);
		p.to.put("body", body); p.to.put("chest", body); p.to.put("skirt", new Quaternionf());
		float[] x = crossed(p, r, clock, on);
		legs(p, r, drop, x[0] + x[1] * on * 3, x[0] + x[1] * on * 3);
		float waist = r.waist * r.k - drop;
		Vector3f right = new Vector3f(-r.shX * r.k - 0.12f, Math.max(0.05f, waist + 0.1f * r.k), -0.1f * r.k), left = new Vector3f(right).mul(-1, 1, 1), head = behind(r, waist);
		go(right, new Vector3f(head).mul(-1, 1, 1), t, 16, 30); go(left, head, t, 16, 30);
		arm(p, r, 0, right, body, waist); arm(p, r, 1, left, body, waist);
		p.to.put("head", new Quaternionf().rotateX((lean + key(t, 0, 0, 24, 14)) * D).rotateY(on * 14 * (float) Math.sin(clock * 0.021) * D));
		return p;
	}
	/** under the back of its head, on the floor (scaled to its own shoulder width & torso) */
	private static Vector3f behind(Rig r, float waist) {
		float s = r.k, back = (r.shY - r.waist) * s, z = back * (float) Math.sin(BACK * D), y = waist + back * (float) Math.cos(BACK * D);
		return new Vector3f(Math.max(0.11f, r.shX * s * 0.48f), Math.max(0.05f, y - 0.16f * s), z - 0.24f * s);
	}

	/** up off its back, or its front (from: up<cm>, recline or prone, just as it lay): it sits up first, feet down, hands to the floor; and then it stands. The owner: "Her legs also bends unnaturally into her as she stands up": they were turned straight from the wall to the ground, through her */
	public static final int RISE = 46;
	static Pose rise(Rig r, String from, float t, float clock) {
		Pose p = new Pose(); boolean prone = from.equals("prone"); float full = down(r), low = prone ? belly(r) : full;
		float a = prone ? 0 : lift(r, from.startsWith("up") ? Integer.parseInt(from.substring(2)) : -1);
		float lean = prone ? key(t, 0, 80, 14, 36, 24, 28, 38, 0) : key(t, 0, BACK, 15, 12, 24, 26, 38, 0), drop = prone ? key(t, 0, low, 12, low * 0.86f, 38, 0) : key(t, 0, low, 17, low, 38, 0);
		for (int i = 0; i < 2; i++) p.leg[i] = prone ? key(t, 0, 90, 14, 62, 24, i == 0 ? 20 : 48, 38, 0) : key(t, 0, -(90 + a), 13, -84, 18, -82, 28, i == 0 ? -58 : -36, 38, 0);
		p.shift.set(0, -drop, 0); p.fold = prone ? 0 : drop / full;
		Quaternionf body = new Quaternionf().rotateX(lean * D);
		p.to.put("body", body); p.to.put("chest", body); p.to.put("skirt", prone ? new Quaternionf().rotateX(key(t, 0, 84, 14, 50, 38, 0) * D) : new Quaternionf());
		legs(p, r, drop, 2, 2);
		float waist = r.waist * r.k - drop, back = (r.shY - r.waist) * r.k;
		Vector3f right = prone ? new Vector3f(-0.13f, 0.06f, back * (float) Math.sin(80 * D) + 0.2f) : behind(r, waist).mul(-1, 1, 1), side = new Vector3f(-0.34f, 0.05f, prone ? 0.42f : -0.12f), hang = new Vector3f(-r.shX * r.k - 0.03f, r.palmY * r.k, 0.02f);
		go(right, side, t, 3, 14); go(right, hang, t, 26, 38);
		Vector3f left = new Vector3f(right).mul(-1, 1, 1);
		arm(p, r, 0, right, body, waist); arm(p, r, 1, left, body, waist);
		p.to.put("head", new Quaternionf().rotateX((lean * 0.5f + (prone ? key(t, 0, -23, 14, 0) : key(t, 0, -18, 14, 4, 38, 0))) * D));
		return p;
	}

	// ---- getting ready (life/Care): on its feet, and only from the waist up
	private static Pose stand(Rig r, float lean) {
		Pose p = new Pose(); Quaternionf body = new Quaternionf().rotateX(lean * D);
		p.to.put("body", body); p.to.put("chest", body);
		return p;
	}
	/** a round of it, in ticks */
	public static final int BALLET = 380;
	/**
	 * BALLET. The owner: "Add ballet dancing for Emma (Ava can also do this)". Arms up through first to fifth, and onto her toes; two turns on one leg; an arabesque; two leaps, arms out wide; a turn with her arms over her head; and a curtsy.
	 * (spin: the whole of her, round: Anim)
	 */
	static Pose ballet(Rig r, float clock) {
		float t = clock % BALLET, waist = r.waist * r.k, sh = r.shY * r.k, all = (r.shY - r.palmY) * r.k, wide = r.shX * r.k;
		float up = key(t, 18, 0, 40, 1, 112, 1, 122, 0, 262, 0, 272, 1, 310, 1, 322, 0), pir = key(t, 52, 0, 62, 1, 104, 1, 114, 0), ara = key(t, 122, 0, 142, 1, 184, 1, 200, 0), curt = key(t, 326, 0, 344, 1, 362, 1, 378, 0);
		float leap = 0, split = 0; for (int i = 0; i < 2; i++) { float u = (t - 208 - 27 * i) / 25f; if (u > 0 && u < 1) { leap = 4 * u * (1 - u); split = (i == 0 ? 1 : -1) * (float) Math.sin(Math.PI * u); } }
		float lean = 26 * ara + 13 * curt - 3 * up, breath = (float) Math.sin(clock * 0.07);
		Pose p = new Pose(); Quaternionf body = new Quaternionf().rotateX(lean * D).rotateZ(2 * breath * (1 - pir) * D); p.to.put("body", body); p.to.put("chest", body); p.to.put("skirt", new Quaternionf().rotateX(lean * 0.35f * D));
		p.shift.set(0, 0.06f * up + 0.30f * leap - 0.05f * curt, 0);
		p.spin = (float) (2 * Math.PI) * (2 * smooth((t - 58) / 48f) + smooth((t - 272) / 36f)) + (float) Math.PI * 0.5f * (key(t, 142, 0, 184, 1, 206, 1, 326, 0));
		p.leg[0] = -48 * pir + 3 * ara - 50 * split - 9 * curt; p.leg[1] = 62 * ara + 50 * split + 20 * curt;
		legs(p, r, 0, 26 * pir + 10 * (1 - Math.min(1, ara + Math.abs(split))), 10 * (1 - Math.min(1, ara + Math.abs(split) + curt)));
		for (int i = 0; i < 2; i++) {
			int s = i == 0 ? -1 : 1;
			Vector3f low = new Vector3f(s * 0.16f, sh - all * 0.86f, 0.20f), first = new Vector3f(s * 0.12f, sh - 0.14f, all * 0.80f), fifth = new Vector3f(s * (wide + 0.10f), sh + all * 0.90f, 0.10f), second = new Vector3f(s * (wide + all * 0.93f), sh - 0.03f + 0.03f * breath, 0.12f);
			Vector3f reach = i == 0 ? new Vector3f(s * wide * 0.7f, sh + all * 0.45f, all * 0.85f) : new Vector3f(s * (wide + all * 0.7f), sh - 0.02f, -all * 0.45f), hold = new Vector3f(s * (wide + 0.24f), sh - all * 0.72f, 0.10f);
			Vector3f v = new Vector3f(low);
			go(v, first, t, 4, 20); go(v, fifth, t, 22, 42); go(v, first, t, 50, 60); go(v, second, t, 106, 122); go(v, reach, t, 124, 142); go(v, second, t, 188, 208); go(v, fifth, t, 262, 276); go(v, second, t, 308, 326); go(v, hold, t, 328, 344); go(v, low, t, 364, 380);
			arm(p, r, i, v, body, waist, new Vector3f(s * 0.9f, -0.2f, i == 1 && ara > 0 ? -0.3f : 0.25f));
		}
		p.to.put("head", new Quaternionf().rotateY((-12 * ara + 8 * breath * (1 - pir)) * D).rotateX((-10 * up - 16 * ara + 18 * curt + 3) * D).rotateZ(5 * breath * D));
		return p;
	}
	/** brushing its hair: down one side, from the crown, over and over; then both hands meet in front, the brush goes across from the one to the other (the owner: "smoothly passing it to the next hand"), and down the other side */
	static Pose hair(Rig r, float t, float clock) {
		float pass = pass(t), way = key(t, 150, -1, 188, 1);                                      // (way: which side it's on, -1 its right)
		Pose p = stand(r, 2 + 3 * pass); float waist = r.waist * r.k, sh = r.shY * r.k;
		Quaternionf body = p.to.get("body");
		for (int i = 0; i < 2; i++) {
			int s = i == 0 ? -1 : 1; float at = i == 0 ? t - 10 : t - 188, c = at < 0 || i == 0 && t > 148 ? 0 : at % 46, down = c < 28 ? smooth(c / 28) : 1 - smooth((c - 28) / 18), out = c < 28 ? 0 : (float) Math.sin(Math.PI * (c - 28) / 18);
			float busy = i == 0 ? key(t, 0, 0, 10, 1, 148, 1, 162, 0) : key(t, 174, 0, 188, 1);
			Vector3f rest = new Vector3f(-s * -0.10f, waist + 0.10f, 0.26f), hand = new Vector3f(s * (0.33f + 0.08f * out + 0.03f * down), sh + 0.38f - 0.34f * down, 0.02f + 0.16f * down), meet = new Vector3f(s * 0.05f, waist + 0.52f * (sh - waist), 0.36f);
			arm(p, r, i, rest.lerp(hand, busy).lerp(meet, pass), body, waist, new Vector3f(s * 0.9f, -0.35f, -0.15f));
		}
		p.to.put("head", new Quaternionf().rotateZ(-way * 10 * (1 - pass) * D).rotateY(-way * (10 + 3 * (float) Math.sin(clock * 0.03)) * (1 - pass) * D).rotateX((4 + 12 * pass) * D));
		p.hold = t < 169 ? 0 : 1;
		return p;
	}
	/** how near its hands are to each other, with the brush going across (Care lays the brush by it) */
	public static float pass(float t) { return key(t, 148, 0, 164, 1, 174, 1, 188, 0); }
	/** (Care) where the puff is: on that cheek, or in its hand; dabbing (her cheeks are painted about there, on the front of her face) */
	public static Vector3f puff(Rig r, Pose p, float t, float clock) {
		int i = p.hold, s = i == 0 ? -1 : 1; float at = t >= 125 ? key(t, 142, 0, 154, 1, 200, 1, 212, 0) : key(t, 26, 0, 40, 1, 96, 1, 108, 0), dab = 0.02f * (float) Math.sin(clock * 0.45);
		return new Vector3f(p.hand[i]).add(-s * 0.03f, 0.03f, 0.03f).lerp(new Vector3f(s * (0.155f + dab), r.shY * r.k + (r.fore ? 0.165f : 0.185f) + dab * 0.6f, 0.27f).rotateX(0.05f), smooth((at - 0.8f) / 0.2f));
	}
	/** a bit of color: a pot of it in one hand, dabbed on the cheek on the other side; and then the other way about. (An arm that went across to the far cheek went through its chin: each hand sees to its own) */
	static Pose blush(Rig r, float t, float clock) {
		Pose p = stand(r, 3); float waist = r.waist * r.k, sh = r.shY * r.k, tall = sh - waist, swap = key(t, 108, 0, 122, 1, 128, 1, 142, 0), show = key(t, 212, 0, 226, 1);
		Quaternionf body = p.to.get("body"); boolean second = t >= 125;
		float at = second ? key(t, 142, 0, 154, 1, 200, 1, 212, 0) : key(t, 26, 0, 40, 1, 96, 1, 108, 0), dab = 0.025f * (float) Math.sin(clock * 0.45);
		for (int i = 0; i < 2; i++) {
			int s = i == 0 ? -1 : 1; boolean brush = (i == 1) == second;
			Vector3f pot = new Vector3f(s * 0.12f, waist + 0.50f * tall, 0.36f), low = new Vector3f(-s * 0.02f, waist + 0.58f * tall, 0.40f), cheek = r.fore ? new Vector3f(s * (0.21f + dab), sh + 0.13f + dab, 0.36f) : new Vector3f(s * (0.15f + dab), sh + 0.24f + dab, 0.37f), rest = new Vector3f(s * 0.20f, waist + 0.16f, 0.24f);
			Vector3f hand = brush ? low.lerp(cheek, at) : pot;
			arm(p, r, i, hand.lerp(new Vector3f(s * 0.05f, waist + 0.52f * tall, 0.38f), swap).lerp(rest, show), body, waist, new Vector3f(s * 0.75f, -0.7f, 0.1f));
		}
		p.hold = second ? 1 : 0;
		p.to.put("head", new Quaternionf().rotateY((second ? -1 : 1) * 7 * at * D).rotateX((5 * (1 - at) - 5 * show) * D).rotateZ(7 * show * (float) Math.sin(clock * 0.09) * D));
		return p;
	}
	/** a little out of the bottle, and into its hands: over the back of one, and of the other */
	static Pose lotion(Rig r, float t, float clock) {
		Pose p = stand(r, 5); float waist = r.waist * r.k, pour = key(t, 0, 1, 30, 1, 40, 0), rub = (float) Math.sin(clock * 0.24), over = (float) Math.sin(clock * 0.06);
		Quaternionf body = p.to.get("body");
		Vector3f right = new Vector3f(-0.03f - 0.05f * rub, waist + 0.20f + 0.03f * over, 0.30f + 0.03f * rub), left = new Vector3f(0.03f + 0.05f * rub, waist + 0.20f - 0.03f * over, 0.30f - 0.03f * rub);
		right.lerp(new Vector3f(-0.05f, waist + 0.14f, 0.32f), pour); left.lerp(new Vector3f(0.08f, waist + 0.32f, 0.32f), pour);
		arm(p, r, 0, right, body, waist); arm(p, r, 1, left, body, waist);
		p.to.put("head", new Quaternionf().rotateX(17 * D).rotateZ(3 * over * D));
		return p;
	}

	/** a hand of cards (RoomLife's parties): the fan of them in its left hand, held at its chest and well under its chin; the other takes one, lays it down in the middle, and goes back for a while. (hold: there's one in its right hand) */
	static Pose cards(Rig r, float t, float clock) {
		float c = clock % 150, take = key(c, 0, 0, 14, 1, 24, 1, 36, 0), lay = key(c, 24, 0, 40, 1, 48, 1, 64, 0), look = key(c, 64, 0, 80, 1, 134, 1, 150, 0);
		Pose p = stand(r, 3 + 6 * lay); float waist = r.waist * r.k, tall = (r.shY - r.waist) * r.k, breath = 0.006f * (float) Math.sin(clock * 0.07);
		Quaternionf body = p.to.get("body");
		Vector3f fan = new Vector3f(0.10f, waist + 0.46f * tall + breath, 0.38f), right = new Vector3f(-0.20f, waist + 0.24f * tall + breath, 0.30f);
		arm(p, r, 1, fan, body, waist);
		right.lerp(new Vector3f(p.hand[1]).add(-0.09f, 0.06f, 0.03f), take).lerp(new Vector3f(-0.10f, waist + 0.10f * tall, 0.46f), lay);
		arm(p, r, 0, right, body, waist);
		p.to.put("head", new Quaternionf().rotateY((-4 * (1 - look) + look * 15 * (float) Math.sin(clock * 0.045)) * D).rotateX((11 - 9 * look) * D));
		p.hold = c > 18 && c < 46 ? 1 : 0;
		return p;
	}

	/** something to drink: held in its right hand with the other under it, and up to its lips every so often. Always from below its chin. (up: how far up it is, for Care) */
	static final int SIP = 96;
	static float up(float t) { return key(t % SIP, 46, 0, 60, 1, 74, 1, 90, 0); }
	static Pose cup(Rig r, float t, float clock) {
		float u = up(t), breath = 0.005f * (float) Math.sin(clock * 0.07); Pose p = stand(r, 2 - 4 * u); float waist = r.waist * r.k, tall = (r.shY - r.waist) * r.k, sh = waist + tall;
		Quaternionf body = p.to.get("body");
		Vector3f right = new Vector3f(-0.09f, waist + 0.44f * tall + breath, 0.38f).lerp(new Vector3f(-0.09f, sh - 0.12f, 0.45f), u);
		arm(p, r, 0, right, body, waist);
		arm(p, r, 1, new Vector3f(p.hand[0]).add(0.15f, -0.05f, -0.02f).lerp(new Vector3f(0.16f, waist + 0.30f * tall, 0.34f), u), body, waist);
		p.to.put("head", new Quaternionf().rotateX((6 - 12 * u) * D).rotateY((1 - u) * 9 * (float) Math.sin(clock * 0.03) * D));
		return p;
	}
	/** something to eat: the same, and quicker, from one hand */
	static Pose bite(Rig r, float t, float clock) {
		float c = t % 44, u = key(c, 8, 0, 18, 1, 26, 1, 36, 0); Pose p = stand(r, 2 + 3 * u); float waist = r.waist * r.k, tall = (r.shY - r.waist) * r.k, sh = waist + tall;
		Quaternionf body = p.to.get("body");
		arm(p, r, 0, new Vector3f(-0.13f, waist + 0.42f * tall, 0.36f).lerp(new Vector3f(-0.09f, sh - 0.13f, 0.45f), u), body, waist);
		arm(p, r, 1, new Vector3f(0.18f, waist + 0.26f * tall, 0.28f), body, waist);
		p.to.put("head", new Quaternionf().rotateX((4 + 6 * u) * D).rotateY((1 - u) * 8 * (float) Math.sin(clock * 0.04) * D));
		return p;
	}
	/** (3.8a) sat down with any of these three. The owner: "Pearl's coffee is floating while she sits": legs as it sits, and its hands and its head as they'd be for that, that much lower */
	private static Pose seated(String what, Rig r, float t, float clock) {
		Pose h = what.equals("cup") ? cup(r, t, clock) : what.equals("bite") ? bite(r, t, clock) : book(r, t, clock), p = sit(r, false, t, clock);
		float drop = -p.shift.y, on = smooth((t - 2) / 12f), waist = r.waist * r.k - drop; Quaternionf body = p.to.get("body");
		for (int i = 0; i < 2; i++) arm(p, r, i, new Vector3f(h.hand[i]).add(0, -drop, 0).lerp(p.hand[i], 1 - on), body, waist);
		p.to.put("head", new Quaternionf(p.to.get("head")).slerp(h.to.get("head"), on));
		return p;
	}
	/** a book in both hands, at its chest, and its eyes going along the lines; a page over now and then */
	static Pose book(Rig r, float t, float clock) {
		float c = clock % 130, turn = key(c, 100, 0, 109, 1, 114, 1, 124, 0), breath = 0.005f * (float) Math.sin(clock * 0.06); Pose p = stand(r, 3); float waist = r.waist * r.k, tall = (r.shY - r.waist) * r.k;
		Quaternionf body = p.to.get("body"); float y = waist + 0.42f * tall + breath;
		arm(p, r, 1, new Vector3f(0.12f, y, 0.38f), body, waist);
		arm(p, r, 0, new Vector3f(-0.12f, y, 0.38f).lerp(new Vector3f(0.02f, y + 0.09f, 0.42f), turn), body, waist);
		p.to.put("head", new Quaternionf().rotateX(13 * D).rotateY(5 * (float) Math.sin(clock * 0.11) * D));
		return p;
	}
	/** at the sink: a dish in one hand, and round and round with the other; or (stir) a spoon going round in what's on the stove */
	static Pose dish(Rig r, float t, float clock) {
		float a = clock * 0.33f; Pose p = stand(r, 9 + (float) Math.sin(clock * 0.16)); float waist = r.waist * r.k, tall = (r.shY - r.waist) * r.k;
		Quaternionf body = p.to.get("body");
		arm(p, r, 1, new Vector3f(0.10f, waist + 0.30f * tall, 0.42f), body, waist);
		arm(p, r, 0, new Vector3f(p.hand[1]).add(-0.12f + 0.05f * (float) Math.cos(a), 0.05f + 0.04f * (float) Math.sin(a), 0.05f), body, waist);
		p.to.put("head", new Quaternionf().rotateX(15 * D).rotateZ(3 * (float) Math.sin(clock * 0.08) * D));
		return p;
	}
	/** busy with something small in its hands: turned over, looked at, seen to */
	static Pose craft(Rig r, float t, float clock) {
		float a = (float) Math.sin(clock * 0.19), b = (float) Math.sin(clock * 0.05), look = key(clock % 160, 118, 0, 128, 1, 146, 1, 158, 0); Pose p = stand(r, 5 - 4 * look); float waist = r.waist * r.k, tall = (r.shY - r.waist) * r.k;
		Quaternionf body = p.to.get("body");
		arm(p, r, 1, new Vector3f(0.09f, waist + (0.40f + 0.12f * look) * tall, 0.40f), body, waist);
		arm(p, r, 0, new Vector3f(p.hand[1]).add(-0.13f + 0.03f * b, 0.05f + 0.03f * a * (1 - look), 0.03f), body, waist);
		p.to.put("head", new Quaternionf().rotateX((13 - 6 * look) * D).rotateZ(6 * look * b * D));
		return p;
	}

	/** (3.7p) a broom in both hands, one over the other: to and fro in front of it, and a step's worth of a turn with each */
	/** (3.8d) where the broom is: its bristles' foot, out in front past her skirt and to and fro along the floor, and the way it goes up from there; and its size. The owner: "Emma's broom clipping into her body": it hung straight down from her hands */
	static Vector3f[] broom(Rig r, float clock) {
		float a = (float) Math.sin(clock * 0.17), sh = r.shY * r.k, len = (r.shY - r.palmY) * r.k, x = -0.34f * len, y = sh - 0.75f * len, z = 0.62f * len + 0.10f;      // (its right hand)
		Vector3f foot = new Vector3f(x + 0.20f * a, 0.03f, z + 0.48f * y), way = new Vector3f(x, y, z).sub(foot).normalize();
		return new Vector3f[] { foot, way, new Vector3f(x, y, z) };
	}
	static float broomSize(Rig r) { return Math.min(0.92f, (r.shY * r.k - 0.07f) * 1.11f / 1.669f); }
	static Pose sweep(Rig r, float t, float clock) {
		float a = (float) Math.sin(clock * 0.17); Pose p = stand(r, 5 + a); float waist = r.waist * r.k;
		Quaternionf body = p.to.get("body"); Vector3f[] b = broom(r, clock);
		arm(p, r, 0, b[2], body, waist);
		arm(p, r, 1, new Vector3f(b[2]).add(new Vector3f(b[1]).mul(0.34f * (r.shY - r.palmY) * r.k)), body, waist);
		p.to.put("head", new Quaternionf().rotateX(14 * D).rotateY(9 * a * D));
		return p;
	}
	/** a spyglass, up at the sky: held in front of its own shoulder, the other hand under it; and slowly round, from one star to the next */
	static Pose glass(Rig r, float t, float clock) {
		float a = (float) Math.sin(clock * 0.02), low = key(clock % 420, 330, 0, 346, 1, 390, 1, 408, 0); Pose p = stand(r, -6 + 6 * low); float waist = r.waist * r.k, tall = (r.shY - r.waist) * r.k, sh = waist + tall;
		Quaternionf body = p.to.get("body");
		arm(p, r, 0, new Vector3f(-0.12f, sh - 0.10f, 0.42f).lerp(new Vector3f(-0.12f, waist + 0.45f * tall, 0.36f), low), body, waist);
		arm(p, r, 1, new Vector3f(p.hand[0]).add(0.14f, -0.02f, 0.05f), body, waist);
		p.to.put("head", new Quaternionf().rotateY(14 * a * D).rotateX((-26 + 30 * low) * D));
		return p;
	}
	/** playing something: it's in the left hand, and the right goes at it in time (a beat's ten ticks: life/Band) */
	static Pose jam(Rig r, float t, float clock) {
		float a = (float) Math.cos(t * Math.PI / 5), b = (float) Math.sin(t * Math.PI / 20); Pose p = stand(r, 3 + 2 * a); float waist = r.waist * r.k, tall = (r.shY - r.waist) * r.k;
		Quaternionf body = p.to.get("body");
		arm(p, r, 1, new Vector3f(0.13f, waist + 0.44f * tall, 0.38f), body, waist);
		arm(p, r, 0, new Vector3f(-0.08f, waist + (0.40f + 0.12f * a) * tall, 0.42f), body, waist);
		p.to.put("head", new Quaternionf().rotateX((5 + 6 * a) * D).rotateZ(6 * b * D));
		return p;
	}

	/** (3.7r) a pillow in both hands: back by its right shoulder, and round, and home again */
	static Pose swing(Rig r, float t, float clock) {
		float c = clock % 46, back = key(c, 4, 0, 16, 1, 21, 1, 27, 0), hit = key(c, 21, 0, 27, 1, 32, 1, 44, 0); Pose p = stand(r, 3 - 6 * back + 14 * hit); float waist = r.waist * r.k, tall = (r.shY - r.waist) * r.k, sh = waist + tall;
		Quaternionf body = p.to.get("body");
		Vector3f h = new Vector3f(-0.08f, waist + 0.40f * tall, 0.38f).lerp(new Vector3f(-0.34f, sh - 0.12f, 0.24f), back).lerp(new Vector3f(0.10f, waist + 0.46f * tall, 0.50f), hit);
		arm(p, r, 0, h, body, waist);
		arm(p, r, 1, new Vector3f(p.hand[0]).add(0.17f, -0.02f, 0.02f), body, waist);
		p.to.put("head", new Quaternionf().rotateY((-10 * back + 8 * hit) * D).rotateX((2 + 7 * hit) * D));
		p.hold = hit > 0.5f ? 1 : 0;
		return p;
	}
	/** at a canvas: a brush going over it, and back to the colors in its other hand now and then. (Below its chin, all of it: a straight arm any higher goes through its cheek) */
	static Pose paint(Rig r, float t, float clock) {
		float c = clock % 116, dip = key(c, 82, 0, 94, 1, 102, 1, 114, 0), a = (float) Math.sin(clock * 0.13), b = (float) Math.sin(clock * 0.047), back = key(clock % 348, 300, 0, 312, 1, 336, 1, 348, 0);
		Pose p = stand(r, 2 - 5 * back); float waist = r.waist * r.k, tall = (r.shY - r.waist) * r.k, sh = waist + tall;
		Quaternionf body = p.to.get("body");
		Vector3f pot = new Vector3f(0.20f, waist + 0.34f * tall, 0.32f), hand = new Vector3f(-0.15f + 0.15f * b, sh - 0.42f * tall + 0.16f * tall * a, 0.46f);
		arm(p, r, 1, pot, body, waist);
		arm(p, r, 0, hand.lerp(new Vector3f(p.hand[1]).add(-0.08f, 0.12f, 0.02f), dip), body, waist);
		p.to.put("head", new Quaternionf().rotateY((5 * b * (1 - dip) - 12 * dip) * D).rotateX((5 + 9 * dip - 5 * back) * D).rotateZ(9 * back * D));
		return p;
	}
	/** a dart: up beside its head, held there a moment, and away. (hold: it's in its hand) */
	public static final int THROW = 72, AWAY = 29;
	static Pose darts(Rig r, float t, float clock) {
		float c = t % THROW, wind = key(c, 6, 0, 18, 1, 26, 1, 30, 0), snap = key(c, 26, 0, 31, 1, 42, 1, 56, 0);
		Pose p = stand(r, 2 - 4 * wind + 9 * snap); float waist = r.waist * r.k, tall = (r.shY - r.waist) * r.k, sh = waist + tall;
		Quaternionf body = p.to.get("body");
		arm(p, r, 0, new Vector3f(-0.24f, waist + 0.36f * tall, 0.26f).lerp(new Vector3f(-0.46f, sh + 0.10f, -0.10f), wind).lerp(new Vector3f(-0.17f, sh - 0.10f, 0.50f), snap), body, waist);
		arm(p, r, 1, new Vector3f(0.30f, waist + 0.10f * tall, 0.10f).lerp(new Vector3f(0.16f, sh - 0.30f * tall, 0.42f), wind), body, waist);
		p.to.put("head", new Quaternionf().rotateX((2 + 2 * wind) * D).rotateZ(4 * wind * D));
		p.hold = c > 4 && c < AWAY ? 1 : 0;
		return p;
	}
	/** having a go at an armor stand: guard up, a left, a right, and one from the shoulder */
	public static final int BOUT = 84; public static final int[] BLOWS = { 17, 37, 67 };
	static Pose spar(Rig r, float t, float clock) {
		float c = t % BOUT, one = key(c, 10, 0, 17, 1, 20, 1, 28, 0), two = key(c, 30, 0, 37, 1, 40, 1, 48, 0), wind = key(c, 50, 0, 59, 1, 61, 1, 66, 0), big = key(c, 61, 0, 67, 1, 71, 1, 82, 0), bob = (float) Math.sin(clock * 0.22);
		Pose p = stand(r, 5 + 5 * Math.max(one, two) - 5 * wind + 11 * big); float waist = r.waist * r.k, tall = (r.shY - r.waist) * r.k, sh = waist + tall;
		Quaternionf body = new Quaternionf().rotateY((-12 * one + 12 * two + 16 * wind - 16 * big) * -D).mul(p.to.get("body")); p.to.put("body", body); p.to.put("chest", body);
		Vector3f right = new Vector3f(-0.20f, sh - 0.34f * tall + 0.012f * bob, 0.34f), left = new Vector3f(0.18f, sh - 0.40f * tall - 0.012f * bob, 0.36f);
		right.lerp(new Vector3f(-0.06f, sh - 0.22f * tall, 0.56f), two).lerp(new Vector3f(-0.48f, sh + 0.02f, -0.12f), wind).lerp(new Vector3f(0.02f, sh - 0.52f * tall, 0.52f), big);
		left.lerp(new Vector3f(0.06f, sh - 0.22f * tall, 0.56f), one);
		arm(p, r, 0, right, body, waist); arm(p, r, 1, left, body, waist);
		p.to.put("head", new Quaternionf().rotateX(5 * D));
		return p;
	}

	/** knees bent as far as (bend) says. A leg with a shin of its own bends there. One that's all of a piece turns about its middle: its lower half comes up behind, and its upper half's under the skirt, and the floor. (The client, that knows which it has) */
	public static void knees(Pose p, Rig r, boolean shin) {
		for (int i = 0; i < 2; i++) {
			if (Math.abs(p.bend[i]) < 0.01f) continue;
			int s = i == 0 ? -1 : 1;
			Quaternionf thigh = p.to.get(i == 0 ? "legr" : "legl"), low = new Quaternionf(thigh).rotateX(p.bend[i] * D);
			if (shin) { p.to.put(i == 0 ? "shinr" : "shinl", low); continue; }
			float at = (r.knee > 0 ? r.knee : r.hipY * 0.44f) * r.k;
			Vector3f d = new Vector3f(s * r.aside * r.k, r.knee * r.k, r.ahead * r.k);
			p.slip[i].set(d).negate().rotate(low).add(d.x, d.y, 0).add(new Vector3f(0, -at, 0).rotate(thigh)).sub(new Vector3f(0, -at, 0).rotate(low));
			p.to.put(i == 0 ? "legr" : "legl", low); p.to.put(i == 0 ? "lapr" : "lapl", low);
		}
	}

	/** how far down its hips come when it's on its front: not so far that a knee, bent right up, is through the floor. The owner, twice: "knees are in the ground" (its skirt, too: that's as wide as it's long) */
	static float belly(Rig r) { return r.hipY * r.k - (r.knee > 0 ? r.knee : r.hipY * 0.44f) * r.k * 0.96f - 0.03f; }

	/** on its front, up on its elbows, over a book: its feet up in the air behind it, kicking, one and then the other; and down flat for a bit, now and then */
	static Pose prone(Rig r, float t, float clock) {
		Pose p = new Pose();
		float drop = key(t, 0, 0, 14, belly(r)), on = smooth((t - 22) / 18f), breath = (float) Math.sin(clock * 0.06), lean = key(t, 0, 0, 10, 26, 22, 80) + breath * 0.8f, air = on * smooth(0.95f + 1.5f * (float) Math.sin(clock * 0.0125));
		for (int i = 0; i < 2; i++) { p.leg[i] = key(t, 0, 0, 12, 40, 22, 90); p.bend[i] = on * 4 + air * (66 + 24 * (float) Math.sin(clock * 0.15 + i * Math.PI)); }
		p.shift.set(0, -drop, 0);                                                                // (fold's left at 0: face down, the skirt it stands up in lies along its legs. The one it sits down in stayed behind on the floor)
		Quaternionf body = new Quaternionf().rotateX(lean * D);
		p.to.put("body", body); p.to.put("chest", body); p.to.put("skirt", new Quaternionf().rotateX(key(t, 0, 0, 10, 26, 22, 84) * D));
		legs(p, r, drop, on * 3, on * 3);
		float waist = r.waist * r.k - drop, back = (r.shY - r.waist) * r.k, sz = back * (float) Math.sin(lean * D);
		Vector3f right = new Vector3f(-0.34f, Math.max(0.05f, waist + 0.1f), 0.1f), left = new Vector3f(right).mul(-1, 1, 1), book = new Vector3f(0.13f, 0.06f, sz + 0.2f);
		go(right, new Vector3f(book).mul(-1, 1, 1), t, 12, 24); go(left, book, t, 12, 24);
		arm(p, r, 0, right, body, waist); arm(p, r, 1, left, body, waist);
		p.to.put("head", new Quaternionf().rotateX((key(t, 0, 0, 22, 14) + on * 3 * (float) Math.sin(clock * 0.05)) * D).rotateY(on * 7 * (float) Math.sin(clock * 0.09) * D));
		return p;
	}

	/** brushing its teeth: a cup in one hand, and the other going to and fro; a rinse; and a look at them */
	static Pose teeth(Rig r, float t, float clock) {
		float rinse = key(t, 176, 0, 188, 1, 210, 1, 222, 0), show = key(t, 220, 0, 232, 1), rub = (float) Math.sin(clock * 0.75) * (1 - rinse) * (1 - show);
		Pose p = stand(r, 3 + 9 * rinse); float waist = r.waist * r.k, sh = r.shY * r.k;
		Quaternionf body = p.to.get("body");
		Vector3f mouth = new Vector3f(-0.15f + 0.045f * rub, sh - 0.10f, 0.45f), low = new Vector3f(-0.22f, waist + 0.12f, 0.22f), cup = new Vector3f(0.16f, waist + 0.26f, 0.28f), sip = new Vector3f(0.08f, sh - 0.09f, 0.44f);
		arm(p, r, 0, new Vector3f(mouth).lerp(low, Math.max(rinse, show)), body, waist); arm(p, r, 1, cup.lerp(sip, rinse), body, waist);
		p.to.put("head", new Quaternionf().rotateY((6 * rub * 0.5f + 12 * show * (float) Math.sin(clock * 0.1)) * D).rotateX((2 - 16 * key(t, 184, 0, 192, 1, 202, 1, 208, 0) - 5 * show) * D));
		return p;
	}
	/** freshening up at the cauldron, dressed as it is: both hands in; its face; in again; one arm, and the other; in again; and its hair */
	static Pose clean(Rig r, float t, float clock) {
		float dip = Math.max(key(t, 0, 0, 14, 1, 34, 1, 46, 0), Math.max(key(t, 112, 0, 124, 1, 136, 1, 146, 0), key(t, 222, 0, 234, 1, 246, 1, 256, 0))), one = key(t, 144, 0, 152, 1, 182, 1, 190, 0), two = key(t, 182, 0, 190, 1, 218, 1, 226, 0), hair = key(t, 254, 0, 264, 1, 304, 1, 316, 0), rub = (float) Math.sin(clock * 0.42);
		Pose p = stand(r, 5 + 22 * dip); float waist = r.waist * r.k, sh = r.shY * r.k;
		Quaternionf body = p.to.get("body");
		Vector3f face = new Vector3f(0.11f, sh + 0.16f + 0.04f * rub, 0.31f), in = new Vector3f(0.12f + 0.03f * rub, Math.max(waist + 0.10f, 1.02f), 0.62f), top = new Vector3f(0.19f + 0.03f * rub, sh + 0.42f, 0.10f), arm = new Vector3f(0.10f, waist + 0.24f, 0.40f);
		for (int i = 0; i < 2; i++) {
			int s = i == 0 ? -1 : 1; float mine = i == 0 ? one : two, his = i == 0 ? two : one;
			Vector3f h = new Vector3f(face.x * s, face.y, face.z).lerp(new Vector3f(in.x * s, in.y, in.z), dip).lerp(new Vector3f(top.x * s, top.y, top.z), hair);
			h.lerp(new Vector3f(arm.x * s, arm.y, arm.z), mine).lerp(new Vector3f(arm.x * -s * (1.1f - 0.9f * (0.5f + 0.5f * rub)), arm.y + 0.09f, arm.z - 0.02f), his);
			arm(p, r, i, h, body, waist);
		}
		p.to.put("head", new Quaternionf().rotateX((8 + 14 * dip + 8 * hair) * D).rotateY(5 * rub * (1 - dip) * D));
		return p;
	}

	/** a weight in each hand: up over its head, and up again; and then one arm at a time, up to the shoulder. The last one's hard */
	/** a good stretch: both arms right up, onto its toes; over to one side, and the other; down to its feet; and its arms back */
	static Pose stretch(Rig r, float t, float clock) {
		float high = key(t, 6, 0, 26, 1, 92, 1, 106, 0), tip = key(t, 24, 0, 34, 1, 40, 1, 48, 0), side = key(t, 48, 0, 58, 1, 66, 1, 78, -1, 86, -1, 94, 0), fold = key(t, 104, 0, 120, 1, 136, 1, 150, 0), back = key(t, 152, 0, 162, 1, 172, 1, 182, 0), sway = (float) Math.sin(clock * 0.12);
		Pose p = stand(r, 62 * fold - 9 * back - 4 * tip); float waist = r.waist * r.k, sh = r.shY * r.k, all = (r.shY - r.palmY) * r.k, wide = r.shX * r.k;
		Quaternionf body = new Quaternionf().rotateZ(-15 * side * D).rotateX((62 * fold - 9 * back - 4 * tip) * D); p.to.put("body", body); p.to.put("chest", body);
		p.shift.set(0, 0.05f * tip, 0);
		for (int i = 0; i < 2; i++) {
			int s = i == 0 ? -1 : 1;
			Vector3f low = new Vector3f(s * (wide + 0.06f), sh - all * 0.93f, 0.06f), up = new Vector3f(s * (wide + 0.09f), sh + all * 0.93f, 0.05f).rotateZ(-15 * side * D), down = new Vector3f(s * 0.14f, 0.24f + 0.03f * sway, 0.62f), behind = new Vector3f(s * (wide + 0.24f), sh - all * 0.78f, -0.26f);
			arm(p, r, i, low.lerp(up, high).lerp(down, fold).lerp(behind, back), body, waist, new Vector3f(s * 0.9f, -0.2f, 0.2f));
		}
		p.to.put("head", new Quaternionf().rotateZ(-6 * side * D).rotateX((-14 * tip + 40 * fold - 12 * back) * D));
		return p;
	}
	/** a yawn, and a hand to it */
	static Pose yawn(Rig r, float t, float clock) {
		float big = key(t, 6, 0, 22, 1, 40, 1, 54, 0); Pose p = stand(r, -5 * big); float waist = r.waist * r.k, sh = r.shY * r.k; Quaternionf body = p.to.get("body");
		arm(p, r, 0, new Vector3f(-0.22f, waist + 0.04f, 0.16f).lerp(new Vector3f(-0.13f, sh - 0.02f, 0.46f), big), body, waist, new Vector3f(-0.8f, -0.6f, 0));
		arm(p, r, 1, new Vector3f(0.24f, waist + 0.02f, 0.12f), body, waist);
		p.to.put("head", new Quaternionf().rotateX(-13 * big * D).rotateZ(5 * big * D));
		return p;
	}
	static Pose lift(Rig r, float t, float clock) {
		float press = key(t, 6, 0, 20, 1, 176, 1, 192, 0), end = key(t, 304, 0, 320, 1), c = Math.max(0, t - 24) % 38, up = t < 24 || t > 176 ? 0 : c < 15 ? smooth(c / 15) : c < 21 ? 1 : 1 - smooth((c - 21) / 17), hard = t > 138 && t < 176 ? 1 : 0;
		Pose p = stand(r, -2 * up + 3 * hard * (1 - up)); float waist = r.waist * r.k, sh = r.shY * r.k, sx = r.shX * r.k, shake = 0.012f * hard * (float) Math.sin(t * 2.1);
		Quaternionf body = p.to.get("body");
		for (int i = 0; i < 2; i++) {
			int s = i == 0 ? -1 : 1; float d = Math.max(0, t - 196 - i * 18) % 36, curl = t < 196 + i * 18 || t > 304 ? 0 : (float) Math.pow(Math.sin(Math.PI * d / 36), 2);
			Vector3f rack = new Vector3f(s * (sx + 0.34f), sh + 0.02f, 0.16f), top = new Vector3f(s * (sx + 0.27f), sh + 0.50f, 0.06f), side = new Vector3f(s * (sx + 0.13f), waist - 0.02f, 0.12f), high = new Vector3f(s * (sx + 0.10f), sh - 0.10f, 0.40f);      // (well out to the sides: what's in its hands was in its hair)
			arm(p, r, i, new Vector3f(side).lerp(high, curl).lerp(new Vector3f(rack).lerp(top, up), press * (1 - end)).add(shake, 0, shake), body, waist);
		}
		p.to.put("head", new Quaternionf().rotateX((-9 * up + 7 * (1 - press)) * D).rotateZ(4 * hard * (float) Math.sin(t * 0.9) * D));
		return p;
	}
	/** over a stove (or a fire: right down at it): stirring; a toss of the pan; a taste; and stirring */
	static Pose cook(Rig r, float t, float clock, boolean low) {
		float toss = key(t, 150, 0, 158, 1, 166, 1, 178, 0), taste = key(t, 204, 0, 216, 1, 236, 1, 246, 0), bend = low ? 30 : 9, a = clock * 0.22f;
		Pose p = stand(r, bend * (1 - 0.7f * taste)); float waist = r.waist * r.k, sh = r.shY * r.k, y = low ? 0.62f : Math.max(waist + 0.05f, 1.16f);
		Quaternionf body = p.to.get("body");
		Vector3f stir = new Vector3f(-0.10f + 0.07f * (float) Math.cos(a), y + 0.06f + 0.20f * toss, 0.50f + 0.06f * (float) Math.sin(a)), sip = new Vector3f(-0.07f, sh + 0.10f, 0.36f), hold = new Vector3f(0.20f, y + 0.02f + 0.16f * toss, 0.40f);
		arm(p, r, 0, stir.lerp(sip, taste), body, waist); arm(p, r, 1, hold, body, waist);
		p.to.put("head", new Quaternionf().rotateX((bend * 0.7f + 10 - 26 * toss - 16 * taste) * D).rotateY(6 * (1 - taste) * (float) Math.sin(clock * 0.05) * D));
		return p;
	}

	static void go(Vector3f v, Vector3f to, float t, float t0, float t1) { v.lerp(to, smooth((t - t0) / (t1 - t0))); }

	/** a hand as near there as its arm will reach: a straight one turned to it, one with an elbow bent to it (the elbow out and back) */
	/**
	 * from the way it hangs to that way, with no twist to it. (The owner: "Pearl's arm rotates unnaturally as she combs her hair".) The shortest turn from straight down to nearly straight up can go round any way at all, and flipped from one to the
	 * other as the hand moved. It goes by way of out in front and to its own side: the one direction that spoils is over its shoulder and behind its head, where no hand goes
	 */
	static Quaternionf turn(Vector3f from, Vector3f to, int s) {
		Vector3f by = new Vector3f(s * 0.62f, -0.42f, 0.66f).normalize();
		return new Quaternionf().rotationTo(by, new Vector3f(to).normalize()).mul(new Quaternionf().rotationTo(new Vector3f(from).normalize(), by));
	}
	static void arm(Pose p, Rig r, int i, Vector3f want, Quaternionf body, float waist) { arm(p, r, i, want, body, waist, new Vector3f((i == 0 ? -1 : 1) * 0.8f, -0.1f, -0.6f)); }
	/** elbow: which way it points */
	static void arm(Pose p, Rig r, int i, Vector3f want, Quaternionf body, float waist, Vector3f elbow) {
		int s = i == 0 ? -1 : 1;
		Vector3f sh = new Vector3f(s * r.shX * r.k, (r.shY - r.waist) * r.k, 0).rotate(body).add(0, waist, 0), d = new Vector3f(want).sub(sh);
		Vector3f up = new Vector3f(s * (r.elX - r.shX) * r.k, (r.elY - r.shY) * r.k, 0), low = new Vector3f(s * (r.palmX - r.elX) * r.k, (r.palmY - r.elY) * r.k, 0);
		String ar = i == 0 ? "armr" : "arml", fo = i == 0 ? "forer" : "forel";
		if (d.length() < 0.02f) d.set(0, -0.02f, 0);
		if (!r.fore) {
			Vector3f all = new Vector3f(up).add(low);
			Quaternionf q = turn(all, d, s);
			p.to.put(ar, q);
			p.hand[i].set(all).rotate(q).add(sh);
			return;
		}
		float l1 = up.length(), l2 = low.length(), far = Math.min(d.length(), (l1 + l2) * 0.995f), n = Math.max(far, Math.abs(l1 - l2) + 0.02f);
		Vector3f dir = new Vector3f(d).normalize(), out = new Vector3f(elbow);
		out.sub(new Vector3f(dir).mul(out.dot(dir)));
		if (out.length() < 0.05f) out.set(0, 0, -1).sub(new Vector3f(dir).mul(-dir.z));
		out.normalize();
		float along = (l1 * l1 - l2 * l2 + n * n) / (2 * n), side = (float) Math.sqrt(Math.max(0, l1 * l1 - along * along));
		Vector3f el = new Vector3f(dir).mul(along).add(out.mul(side)), hand = new Vector3f(dir).mul(n);
		// (the forearm goes round with the upper arm, and bends from there: from hanging straight down, on its own, it was nearly half a turn, and it spun)
		Quaternionf q1 = turn(up, el, s), q2 = new Quaternionf().rotationTo(new Vector3f(low).rotate(q1), new Vector3f(hand).sub(el)).mul(q1);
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
	public static Pose read(String name, String key, float el, float clock) { return read(name, key, el, clock, null); }
	/** (own: a body that isn't one of those measured above, measured where it's drawn) */
	/** Softens the lap skirt rotation so lifted feet (shoe/sock removal) and ankle-crossing don't yank or twist the skirt halves apart. */
	private static Quaternionf lapFrom(Quaternionf leg, float fold, boolean shoePose) {
		if (fold < 0.25f) return new Quaternionf(leg);
		// (5.8, the owner: "still some oddness with Ava's sitting": it was taken apart into turns about each axis, and with a leg straight out in front there's no telling two of those apart: a half of the skirt went off at a tilt of its own, and the leg came out of the top.
		//  It goes with the leg, whichever way that is; only with a foot drawn up, or held (a shoe going on), does it stay a bit nearer to flat)
		return shoePose ? new Quaternionf().rotateX(-90 * D).slerp(leg, 0.7f) : new Quaternionf(leg);
	}
	public static Pose read(String name, String key, float el, float clock, Rig own) {
		Pose p = body(name, key, el, clock, own);
		if (p != null && p.to.containsKey("legr")) {
			boolean shoePose = name.startsWith("shoes/");
			p.to.put("lapr", lapFrom(p.to.get("legr"), p.fold, shoePose));
			p.to.put("lapl", lapFrom(p.to.get("legl"), p.fold, shoePose));
		}
		return p;
	}
	/** the body that one's for, if it's one of those measured above */
	public static Rig rigOf(String name, String key) { String[] w = name.split("/"); return w.length < 3 ? null : of(key, w[2].equals("gown")); }
	private static Pose body(String name, String key, float el, float clock, Rig own) {
		if (name.startsWith("sits/ballet")) { Rig b = of(key, false); return b == null ? null : ballet(b, clock); }      // (by the one clock: whoever's at it is in step)
		clock += Math.abs(key.hashCode() % 997);                                                    // (not all of them at once)
		if (name.startsWith("shoes/")) return ShoePose.read(name, key, el, clock);   // [feet]
		String[] w = name.split("/");
		Rig r = w.length < 3 ? null : of(key, w[2].equals("gown"));
		if (r == null) r = own;
		if (r == null) return null;
		if (w[1].startsWith("rise")) return rise(r, w[1].substring(4), el, clock);
		if (w[1].equals("recline")) return up(r, -1, el, clock);
		if (w[1].startsWith("up")) return up(r, Integer.parseInt(w[1].substring(2)), el, clock);
		if (w[1].equals("prone")) return prone(r, el, clock);
		if (w[1].equals("hair")) return hair(r, el, clock);
		if (w[1].equals("blush")) return blush(r, el, clock);
		if (w[1].equals("lotion")) return lotion(r, el, clock);
		if (w[1].equals("teeth")) return teeth(r, el, clock);
		if (w[1].equals("clean")) return clean(r, el, clock);
		if (w[1].equals("lift")) return lift(r, el, clock);
		if (w[1].equals("stretch")) return stretch(r, el, clock);
		if (w[1].equals("yawn")) return yawn(r, el, clock);
		if (w[1].equals("cards")) return cards(r, el, clock);
		if (w[1].startsWith("sat")) return seated(w[1].substring(3), r, el, clock);
		if (w[1].equals("cup")) return cup(r, el, clock);
		if (w[1].equals("bite")) return bite(r, el, clock);
		if (w[1].equals("book")) return book(r, el, clock);
		if (w[1].equals("dish")) return dish(r, el, clock);
		if (w[1].equals("craft")) return craft(r, el, clock);
		if (w[1].equals("swing")) return swing(r, el, clock);
		if (w[1].equals("sweep")) return sweep(r, el, clock);
		if (w[1].equals("glass")) return glass(r, el, clock);
		if (w[1].equals("jam")) return jam(r, el, clock);
		if (w[1].equals("paint") || w[1].equals("wipe")) return paint(r, el, clock);
		if (w[1].equals("darts")) return darts(r, el, clock);
		if (w[1].equals("spar")) return spar(r, el, clock);
		if (w[1].equals("cook") || w[1].equals("grill")) return cook(r, el, clock, w[1].equals("grill"));
		Pose p = sit(r, w[1].equals("nap"), el, clock);
		if (key.equals("keeper")) ShoePose.keeper(p, clock);   // [feet]
		return p;
	}

	/** how much of a move is showing, el ticks in, with so many to go: eased in, and out (the client and the server alike) */
	public static float ease(String g, float el, float left) {
		if (g.startsWith("sits/rise")) return smooth(Math.min(1, left / UP));      // (getting up starts from how it lay)
		if (g.startsWith("shoes/")) {
			String[] w = g.split("/");
			if (w.length > 1 && w[1].endsWith("+")) return smooth(Math.min(1, left / UP));   // (already seated: no stand-up/re-sit snap)
		}
		return ease(el, left);
	}
	public static float ease(float el, float left) { return smooth(Math.min(1, el / 6f)) * smooth(Math.min(1, left / UP)); }
	/** how long it takes to get up */
	public static final int UP = 16;
}
