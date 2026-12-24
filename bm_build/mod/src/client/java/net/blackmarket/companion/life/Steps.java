package net.blackmarket.companion.life;

import com.mojang.math.Transformation;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/**
 * 3.7o: NOBODY SLIDES. The owner: "I've seen followers gliding around whilst sleeping and doing other things, often sliding without even walking". The pack only walks a body's legs once it's quick enough to count as walking: slower than that (asleep on its feet, the last step or two to something) and it went along
 * like a chess piece. So whoever covers ground with the pack's legs at rest is stepped here, by the ground it covers: slower, shorter strides; and the moment the pack walks it, this lets go.
 */
final class Steps {
	private Steps() {}

	private static final float D = (float) Math.PI / 180f;
	private static final class St { float key = -1, last = -1000, v, phase, w, amp, still = -1000; double px, pz; final Quaternionf leg = new Quaternionf(); }
	private static final Map<Integer, St> ALL = new HashMap<>();

	/** how far round this leg goes just now, in degrees (0: the pack's walking it, or it isn't going anywhere) */
	static float angle(int host, String role) {
		var mc = Minecraft.getInstance();
		if (mc.level == null || !(ClientLife.BODIES.get(host) instanceof ClientLife.Body b) || !(mc.level.getEntity(host) instanceof Mob h)) return 0;
		ClientLife.Who who = ClientLife.who(b);
		boolean quad = who != null && who.kind.equals("quad");
		if (who == null || !quad && !who.kind.equals("biped") || !who.legs.contains(role) && !(quad && (who.front.contains(role) || who.back.contains(role)))) return 0;
		float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false), now = ClientLife.now(pt);
		St s = ALL.computeIfAbsent(host, k -> new St());
		if (s.key != now) { s.key = now; step(mc, b, h, s, now, pt, quad); }
		if (s.w < 0.01f) return 0;
		boolean right = role.endsWith("r"), back = quad && who.back.contains(role);
		return (right != back ? 1 : -1) * s.amp * s.w * Mth.sin(s.phase);
	}
	private static void step(Minecraft mc, ClientLife.Body b, Mob h, St s, float now, float pt, boolean quad) {
		Vec3 at = h.getPosition(pt); float dt = (now - s.last) / 20f;
		s.last = now;
		Quaternionf leg = null; double hip = 0.5;
		for (int i = 0; i < b.parts.length && i < b.roles.length; i++) if (b.roles[i].equals(quad ? "legfr" : "legr") && Anim.RAW.get(b.parts[i]) instanceof Display.RenderState rs && mc.level.getEntity(b.parts[i]) instanceof Display d) {
			Transformation tr = rs.transformation().get(d.calculateInterpolationProgress(pt)); leg = new Quaternionf(tr.leftRotation()); hip = Math.clamp(d.getPosition(pt).y + tr.translation().y() - at.y, 0.2, 1.4);
		}
		if (dt < 0 || dt > 3 || leg == null || at.distanceToSqr(s.px, at.y, s.pz) > 9) { s.v = s.w = 0; s.px = at.x; s.pz = at.z; if (leg != null) s.leg.set(leg); s.still = now; return; }
		if (dt == 0) return;
		double dx = at.x - s.px, dz = at.z - s.pz; s.px = at.x; s.pz = at.z;
		s.v += ((float) Math.min(6, Math.sqrt(dx * dx + dz * dz) / dt) - s.v) * Math.min(1, dt * 9);
		if (Math.abs(new Quaternionf(leg).conjugate().mul(s.leg).angle()) > 0.012f && Math.abs(leg.dot(s.leg)) < 0.99998f) { s.still = now; s.leg.set(leg); }
		boolean go = s.v > 0.16f && now - s.still > 5 && h.onGround() && !h.isPassenger() && !h.isNoAi() && !(h instanceof TamableAnimal t && (t.isInSittingPose() || t.isOrderedToSit()));
		s.w += ((go ? 1 : 0) - s.w) * Math.min(1, dt * (go ? 9 : 12));
		s.amp = Math.min(30, 9 + s.v / (float) hip * 7);
		s.phase = (s.phase + s.v * dt / ((float) hip * 4 * Mth.sin(s.amp * D)) * Mth.TWO_PI) % Mth.TWO_PI;       // (a stride is as long as its legs reach, so its feet keep to the floor)
	}

	/** with no gesture on: the pack's own pose, but for the legs */
	static Display.RenderState wrap(Display d, int host, Display.RenderState rs) {
		if (!(ClientLife.BODIES.get(host) instanceof ClientLife.Body b)) return rs;
		String r = b.role(d.getId());
		if (r == null || !r.startsWith("leg") && !r.startsWith("lap")) return rs;
		ClientLife.Who who = ClientLife.who(b);
		if (who == null) return rs;
		for (String up : who.parent.values()) if (who.legs.contains(up)) return rs;                                 // (one with a knee: a leg turned on its own would leave its shin behind)
		var in = rs.transformation(); String role = r.startsWith("lap") ? "leg" + r.substring(3) : r;
		return new Display.RenderState(p -> {
			Transformation tr = in.get(p); float a = angle(host, role);
			return a == 0 ? tr : new Transformation(new Vector3f(tr.translation()), new Quaternionf().rotateX(a * D).mul(new Quaternionf(tr.leftRotation())), new Vector3f(tr.scale()), new Quaternionf(tr.rightRotation()));
		}, rs.billboardConstraints(), rs.brightnessOverride(), rs.shadowRadius(), rs.shadowStrength(), rs.glowColorOverride());
	}
}
