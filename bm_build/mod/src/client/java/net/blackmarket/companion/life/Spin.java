package net.blackmarket.companion.life;

import com.mojang.math.Transformation;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * 7.0: WHAT NEVER HOLDS STILL. Galax-Wee's arms go round, all the time, and its three planets each at a pace of their own; faster when it's on the move, and much faster as a black hole. Fractured Light's wings breathe, its halves shift past each other, and its splinters drift. Every joint of theirs has its middle where it turns, so it's only a turn of that joint, on the end of whatever pose
 * the pack has it in.
 */
final class Spin {
	private Spin() {}
	private static final class St { float at, speed = 1, last = -1; double x, z; }
	private static final Map<Integer, St> ALL = new HashMap<>();
	static boolean is(String key) { return "galax".equals(key) || "fract".equals(key); }
	static Display.RenderState wrap(Display d, int host, LivingEntity h, ClientLife.Body b, String r, Display.RenderState rs) {
		if (r == null || r.isEmpty()) return rs; boolean gal = "galax".equals(b.key);
		return new Display.RenderState(p -> {
			Transformation t = rs.transformation().get(p); float pt = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false), now = ClientLife.now(pt); St s = ALL.computeIfAbsent(host, k -> new St());
			if (s.last != now) { float dt = Math.clamp((now - s.last) / 20f, 0f, .2f); if (s.last < 0) dt = 0; Vec3 q = h.getPosition(pt); double v = dt > 0 ? Math.hypot(q.x - s.x, q.z - s.z) / dt : 0; s.x = q.x; s.z = q.z; s.speed += ((float) (1 + Math.min(3, v * .7)) - s.speed) * Math.min(1, dt * 2.5f); s.at += dt * s.speed; s.last = now; if (ALL.size() > 64) ALL.clear(); }
			Quaternionf q = new Quaternionf(t.leftRotation()); Vector3f x = new Vector3f(t.translation()); float a = s.at, br = Mth.sin(now * .06f + host);
			if (gal && (r.equals("disc") || r.equals("m1") || r.equals("m2") || r.equals("m3"))) { float n = (float) Math.sqrt(q.y * q.y + q.w * q.w); if (n > 1e-4f) q.mul(new Quaternionf(0, -q.y / n, 0, q.w / n)); }          // (its poses turn the bands on, and then back: only their tilt's kept)
			if (gal) switch (r) { case "disc" -> q.rotateY(a * .9f); case "m1" -> q.rotateY(a * .55f); case "m2" -> q.rotateY(a * .85f + 1); case "m3" -> q.rotateY(a * 1.35f + 2); case "hole" -> q.rotateY(a * 5.5f); case "pulsar" -> q.rotateX(a * 7).rotateZ(.4f); case "planet" -> q.rotateY(a * 2); default -> { } }
			else switch (r) { case "wingr" -> q.rotateZ(.075f * br).rotateY(-.06f * br); case "wingl" -> q.rotateZ(-.075f * br).rotateY(.06f * br); case "lith" -> { q.rotateZ(.03f * Mth.sin(now * .031f + host)); x.y += .02f * Mth.sin(now * .043f + host); } case "umbra" -> { q.rotateZ(-.03f * Mth.sin(now * .031f + host)); x.y -= .02f * Mth.sin(now * .043f + host); } case "tail" -> q.rotateX(.05f * br); case "rose" -> q.rotateZ(a * .35f); case "burst" -> q.rotateY(a * .8f); default -> { } }
			if (!(h.isPassenger())) x.y += .035f * br; return new Transformation(x, q, new Vector3f(t.scale()), new Quaternionf(t.rightRotation()));
		}, rs.billboardConstraints(), rs.brightnessOverride(), rs.shadowRadius(), rs.shadowStrength(), rs.glowColorOverride());
	}
}
