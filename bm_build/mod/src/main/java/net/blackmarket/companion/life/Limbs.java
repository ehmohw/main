package net.blackmarket.companion.life;

import com.mojang.math.Transformation;
import net.blackmarket.companion.mixin.DisplayAccess;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * 6.7: TENTACLES. The owner: "black goopy tentacles that strike from their back in phase 2". So many of them, each a run of short lengths along a curve: out of its back, up and over, and down to wherever its end is; the end's told where to go, and the rest follows. They sway while they've nothing to do.
 * What they're made of is two models down their z (shadow_art.limb): a length, and a tip.
 */
final class Limbs {
	private static final int N = 7;
	private static final class Arm { final Display.ItemDisplay[] d = new Display.ItemDisplay[N]; Vec3 tip = Vec3.ZERO, from, to; int at = -1000, wind, hold; float out; boolean sweep; double ang; int stab = -1; }
	private final Arm[] arms; private final String seg, end; private final float thick; private final int seed = Rooms.rnd(1000); float grown; boolean limp; Vec3 pull; private int next;
	Limbs(int n, String seg, String end, float thick) { arms = new Arm[n]; for (int i = 0; i < n; i++) arms[i] = new Arm(); this.seg = seg; this.end = end; this.thick = thick; }
	void gone() { for (Arm a : arms) for (Display q : a.d) if (q != null) q.discard(); }
	/** the next that isn't busy: down on that spot, wind ticks from now */
	boolean strike(Vec3 on, int wind) { for (int k = 0; k < arms.length; k++) { Arm a = arms[(next + k) % arms.length]; if (Life.now < a.at + a.wind + a.hold + 8) continue; next += k + 1; a.at = Life.now; a.wind = wind; a.hold = 6; a.from = a.tip; a.to = on; a.sweep = false; return true; } return false; }
	/** all of them, flat to the ground and round once */
	void sweep(int wind, int turn) { for (int i = 0; i < arms.length; i++) { Arm a = arms[i]; a.at = Life.now; a.wind = wind; a.hold = turn; a.from = a.tip; a.sweep = true; a.ang = i * Math.PI * 2 / arms.length; } }
	/** @param at where it stands; yaw: its body's; tall */
	void each(ServerLevel lv, Vec3 at, float yaw, double tall) {
		grown = Math.min(1, grown + .06f); double r = Math.toRadians(yaw), fx = -Math.sin(r), fz = Math.cos(r), sx = -fz, sz = fx, big = Math.max(.8, tall / 1.9);
		for (int i = 0; i < arms.length; i++) {
			Arm a = arms[i]; double side = (i % 2 == 0 ? -1 : 1), row = i / 2, t = Life.now + seed + i * 31; Vec3 root = at.add(sx * side * .16 * big - fx * .16 * big, tall * (.70 - row * .10), sz * side * .16 * big - fz * .16 * big);
			double w = (1.05 + row * .55) * big, h = tall * (1.32 - row * .42) + Math.sin(t * .07) * .22 * big, o = .75 * big + Math.sin(t * .05) * .25; Vec3 rest = limp ? at.add(sx * side * w * 1.2 - fx * .8, .12, sz * side * w * 1.2 - fz * .8) : at.add(sx * side * (w + Math.sin(t * .061) * .3) - fx * o * .2, h, sz * side * (w + Math.sin(t * .061) * .3) - fz * o * .2);
			int k = Life.now - a.at; Vec3 tip; if (k < a.wind + a.hold + 8) {
				if (a.sweep) { double u = Math.clamp((k - a.wind) / (double) a.hold, 0, 1), an = a.ang + u * Math.PI * 2; Vec3 q = at.add(Math.cos(an) * 5, .3, Math.sin(an) * 5); tip = k < a.wind ? a.from.lerp(q, ease(k / (double) a.wind)) : k < a.wind + a.hold ? q : q.lerp(rest, (k - a.wind - a.hold) / 8.0); }
				else { Vec3 up = a.to.add(0, tall * .9 + 1.6, 0).lerp(root, .35); int drop = Math.min(4, a.wind); tip = k < a.wind - drop ? a.from.lerp(up, ease(k / (double) Math.max(1, a.wind - drop))) : k < a.wind ? up.lerp(a.to, (k - a.wind + drop + 1) / (double) drop) : k < a.wind + a.hold ? a.to : a.to.lerp(rest, (k - a.wind - a.hold) / 8.0); }
			} else tip = a.tip == Vec3.ZERO ? root : a.tip.lerp(rest, .22);
			if (pull != null) tip = a.tip == Vec3.ZERO ? root : a.tip.lerp(pull, .34);
			a.tip = tip; Vec3 e = root.lerp(tip, grown); Vec3 c1 = root.add(sx * side * .55 * big - fx * .55 * big, limp ? .1 : .75 * big, sz * side * .55 * big - fz * .55 * big), c2 = e.add(root.subtract(e).multiply(.25, 0, .25)).add(0, limp ? .2 : k < a.wind + a.hold && !a.sweep ? 1.5 * big : .35 * big, 0);
			Vec3 was = root; for (int j = 0; j < N; j++) {
				double u = (j + 1) / (double) N; Vec3 p = bez(root, c1, c2, e, u), v = p.subtract(was); double len = Math.max(.05, v.length()); Vec3 m = was.add(v.scale(.5)); Display.ItemDisplay q = a.d[j]; boolean last = j == N - 1;
				if (q == null || q.isRemoved()) { q = a.d[j] = Shadows.show(lv, m, last ? end : seg, .01f, 0); ((DisplayAccess) q).bm$setBrightness(new net.minecraft.util.Brightness(4, 4)); }
				q.setPos(m.x, m.y, m.z); float fat = (float) (thick * big * (1.12 - .72 * j / N) * (1 + .10 * Math.sin(t * .13 + j)) * grown); DisplayAccess x = (DisplayAccess) q; x.bm$setTransformation(new Transformation(new Vector3f(), Shadows.aim(v), new Vector3f(fat, fat, (float) (len * 1.22)), new Quaternionf())); x.bm$setInterpolation(2); x.bm$setInterpolationDelay(0); was = p;
			}
		}
	}
	private static double ease(double u) { u = Math.clamp(u, 0, 1); return u * u * (3 - 2 * u); }
	private static Vec3 bez(Vec3 a, Vec3 b, Vec3 c, Vec3 d, double u) { double w = 1 - u; return a.scale(w * w * w).add(b.scale(3 * w * w * u)).add(c.scale(3 * w * u * u)).add(d.scale(u * u * u)); }
}
