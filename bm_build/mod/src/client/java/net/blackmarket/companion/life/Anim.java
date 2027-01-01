package net.blackmarket.companion.life;

import com.mojang.math.Transformation;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 3.4a: THEY MOVE LIKE THEY'RE ALIVE - on your screen, frame by frame, on each roster follower's own model parts (the pack still
 * places and poses every part; this bends what it placed, as it's drawn):
 *   LOOKING      the head turns to what it's looking at (its target in a fight, you when you're near, the one it's talking to)
 *   SPRINGS      tails, capes, hair, wings and fins swing behind a turn and trail a run, and settle
 *   BREATHING    a slow breath (and a float's bob); a lean into turns and runs; a squash when it lands from a fall
 *   FEET         the model keeps up with its body exactly (no floating behind as it climbs, drops or runs in)
 *   GESTURES     what the server says it does: wave, nod, shake, tilt, cheer, hop, spin, bow, dance, sit, nap, flinch, shiver,
 *                hug, lean, wag, look up, point, lunge, swat, sniff, scribble, laugh
 * How: a part's drawn transformation M becomes Base^-1 . W . Base . M, where Base is the part's own place and turn this frame and
 * W the world-space change - the whole body's (G, about its feet) and then each bone's from its root down to the part, each
 * turning about that bone's own joint. Your setting (Follower Life: Motion) turns it all off.
 */
public final class Anim {
	private Anim() {}

	/** one follower's motion, kept between frames */
	static final class Motion {
		float lastT = -1, yaw, yawRate, speed, lookYaw, lookPitch, lookUp, squashAt = -1000, squashAmt, sitAmt, napAmt, seatAmt;
		boolean init, wasAir, turning; double px, py, pz, fall;
		Vec3 org = Vec3.ZERO;                             // (3.6c) this frame's origin: its host's place. See ORG
		float body;                                       // (3.4g: the yaw its body is shown at - it turns only when it must)
		final Map<String, float[]> spr = new HashMap<>();   // role -> {sway, swayV, swing, swingV}
		// this frame
		float key = -1;
		Matrix4f g = new Matrix4f();
		final Map<String, Quaternionf> rot = new HashMap<>();
		final Map<String, Vector3f> slip = new HashMap<>();   // (a joint that's gone somewhere of its own: SitPose)   // [skirts]
		final Map<Integer, Matrix4f> w = new HashMap<>();
		final Map<String, Integer> byRole = new HashMap<>();
	}

	/**
	 * a part's pose as the pack has it, this frame. The owner: "I'm also noticing some jitteriness/vanishing during animations in general". It used to be kept from when each part was last drawn, and the first part of a body to be drawn works out
	 * every joint of it: the others' poses were a frame old. Whenever the pack started a new pose, arms (a head, legs) were bent from the wrong place for one frame. It's asked of the part itself now.
	 */
	static Display.RenderState raw(Integer id) { var l = Minecraft.getInstance().level; return id != null && l != null && l.getEntity(id) instanceof Display d ? ((net.blackmarket.companion.mixin.client.DisplayStateAccess) d).bm$raw() : null; }
	static final float D = (float) Math.PI / 180f;
	private static final java.util.Set<String> PLANT = java.util.Set.of("lean", "hug", "laugh", "tilt", "lunge");
	// 4.1t: Complete per-follower right-hand weapon/tool audit from roster.json (spear, wrench, tool, staff, baton, firer, fxh, axe, mace)
	private static final String[] HELD = { "trident", "scythe", "gun", "ladle", "weapon", "spear", "wrench", "tool", "staff", "baton", "firer", "fxh", "axe", "mace" };      // (in the right hand)
	private static final String[] HELD_LEFT = { "harpoon", "firel" };      // (in the left hand)
	static final java.util.Set<String> FLAT_FACE = java.util.Set.of("gem");   // (its "head" is a face drawn on its body, not a head)
	static final boolean ANIMLOG = Boolean.getBoolean("bmcompanion.animlog");

	/** the mixin's hook: a roster part's render state, bent by its life (or as it was) */
	/** 7.9: Galax-Wee and Fractured Light never hold still, whatever else they're at: they weren't on Breath's list, and so never turned at all */
	public static Display.RenderState wrap(Display d, Display.RenderState rs) {
		Display.RenderState w = wrap0(d, rs); if (w == null || ClientLife.PART.isEmpty()) return w; Integer host = ClientLife.PART.get(d.getId()); var lv = net.minecraft.client.Minecraft.getInstance().level;
		return host != null && ClientLife.BODIES.get(host) instanceof ClientLife.Body b && Spin.is(b.key) && lv != null && lv.getEntity(host) instanceof net.minecraft.world.entity.LivingEntity h && h.isAlive() ? Spin.wrap(d, host, h, b, b.role(d.getId()), w) : w;
	}
	private static Display.RenderState wrap0(Display d, Display.RenderState rs) {
		if (rs == null || ClientLife.PART.isEmpty()) return rs;
		Integer host = ClientLife.PART.get(d.getId());
		if (host == null) return rs;
		ClientLife.State s = ClientLife.STATES.get(host);
		if (s != null && !s.hide.isEmpty() && hidden(s, host, d.getId())) {                // (3.4b: thrown, or inside someone)
			var in0 = rs.transformation();
			return new Display.RenderState(p -> new Transformation(new Matrix4f(in0.get(p).getMatrix()).scale(0.0001f)), rs.billboardConstraints(),
				rs.brightnessOverride(), rs.shadowRadius(), rs.shadowStrength(), rs.glowColorOverride());
		}
		LifeSettings.read();
		if (!LifeSettings.motion) return rs;
		boolean lying = s != null && s.lying();
		// (3.7g: a body that's posed here from the ground up, whatever the pack's at - but for a gesture or a scene, bent below as ever)
		if (!lying && (s == null || s.g.isEmpty()) && ClientLife.BODIES.get(host) instanceof ClientLife.Body gb && Gait.WHO.contains(gb.key) && !gb.role(d.getId()).isEmpty()) return Gait.wrap(d, host, rs);
		if (!lying && ClientLife.BODIES.get(host) instanceof ClientLife.Body ab && ab.key.equals("axiom") && !ab.role(d.getId()).isEmpty()) return s != null && (s.flags & 32) != 0 && s.g.isEmpty() ? rs : Stomp.wrap(d, host, rs);
		if (s != null && !lying && (s.flags & 32) != 0) return rs;      // (the pack's own moment: it poses them itself)
		// (3.4v, the owner: "look what happens to Emma's model after performing an idle animation ... it was so clean prior to
		//  porting to the mod" / "look what happened when I sat her down" / "it's actually the worst it's ever been now". The pack
		//  poses every follower itself, every few ticks - idle, walk, hover, sit. Bent on top of that by the client's own life
		//  (breathing, looking, springs, a seated fold), a body the pack had already posed came apart: her outer wings knocked
		//  off, her head under her torso seated - worst once 3.4u let the client see all her parts. Now the client bends a body
		//  only while it plays something of its own (a gesture or a duo/trio scene: lifeg), never while the pack has it sitting;
		//  the rest of the time it is drawn exactly as the pack posed it, as before the mod.)
		boolean carryGear = s != null && (s.flags & (2048 | 4096)) != 0;
		if (s == null || s.g.isEmpty() && !carryGear) return ClientLife.BODIES.get(host) instanceof ClientLife.Body br && Breath.is(br.key) ? Breath.wrap(d, host, rs) : Steps.wrap(d, host, rs);                       // (but for its legs, when it's going along without them)
		// (whatever it carries is put down for its exercises)
		if (!lying && WORKOUT.contains(s.g) && ClientLife.BODIES.get(host) instanceof ClientLife.Body wb && wb.role(d.getId()) instanceof String wr && STOWED.contains(wr) && !wr.equals("pool")) {
			var in1 = rs.transformation();
			return new Display.RenderState(p -> new Transformation(new Matrix4f(in1.get(p).getMatrix()).scale(0.0001f)), rs.billboardConstraints(), rs.brightnessOverride(), rs.shadowRadius(), rs.shadowStrength(), rs.glowColorOverride());
		}
		if (lying) return lie(d, d.getId(), host, s, rs);
		// (3.5r: hovering Wraithfire/Ethereal Emma may dance/wave/cheer/nap/sleep cleanly — only skip standalone "sit"!)
		if ((s.flags & 64) != 0 && s.g.equals("sit")) return rs;
		// (3.5j: if the follower is actively sitting — either via server flag or client pose — wipe any lingering pet/lean gesture; allow SitPose/ShoePose while merely ordered-to-sit so field shoe/sock animations aren't cancelled!)
		boolean sitting = ((s.flags & 1) != 0 && !SitPose.is(s.g)) || (Minecraft.getInstance().level != null
			&& Minecraft.getInstance().level.getEntity(host) instanceof net.minecraft.world.entity.TamableAnimal ta
			&& (ta.isInSittingPose() || ta.isOrderedToSit() && !SitPose.is(s.g)));
		if (sitting) {
			s.g = "";
			// (sat on the edge of something, as the pack has it: only its legs swing, each about its own hip)
			if ((s.flags & 1024) != 0 && ClientLife.BODIES.get(host) instanceof ClientLife.Body kb && kb.role(d.getId()) instanceof String kr && (kr.equals("legr") || kr.equals("legl") || kr.equals("lapr") || kr.equals("lapl")) && ClientLife.who(kb) != null && ClientLife.who(kb).kind.equals("biped")) {
				var in2 = rs.transformation(); float a = kick(ClientLife.now(Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false)), kb.key, kr.endsWith("r") ? 0 : 1);
				return new Display.RenderState(p -> { Transformation tr = in2.get(p); return new Transformation(new Vector3f(tr.translation()), new Quaternionf().rotateX(a * D).mul(new Quaternionf(tr.leftRotation())), new Vector3f(tr.scale()), new Quaternionf(tr.rightRotation())); },
					rs.billboardConstraints(), rs.brightnessOverride(), rs.shadowRadius(), rs.shadowStrength(), rs.glowColorOverride());
			}
			return rs;
		}
		// (3.4g, the owner: "armor stand followers shouldn't move at all - they're essentially statues for display only" - a
		//  host with no AI (a follower on a stand, or the pack posing them) is drawn exactly as posed: no breathing, looking
		//  or swaying of its own)
		if (Minecraft.getInstance().level != null && Minecraft.getInstance().level.getEntity(host) instanceof net.minecraft.world.entity.Mob mob && mob.isNoAi()) return rs;
		// (3.4u, the owner: "when sending them home, their model quickly vanishes and then their animation plays" - the pack
		//  drops a follower's old host 500 blocks down as its going-home moment takes the parts, and the host lies dying there
		//  for a second: bent round it, every part was drawn down there until the bodies were next worked out. A host that is
		//  gone or dying has nothing to bend its parts round: they're drawn as the pack places them.)
		if (Minecraft.getInstance().level != null && !(Minecraft.getInstance().level.getEntity(host) instanceof net.minecraft.world.entity.LivingEntity le && le.isAlive())) return rs;
		var inner = rs.transformation();
		int id = d.getId();
		return new Display.RenderState(p -> bend(d, id, host, inner.get(p)), rs.billboardConstraints(), rs.brightnessOverride(),
			rs.shadowRadius(), rs.shadowStrength(), rs.glowColorOverride());
	}

	private static final java.util.Set<String> WORKOUT = java.util.Set.of("pushup", "jacks", "zombie", "naruto", "star");
	/** put away by a sleeper: what's in their hands, and what only makes sense on their feet */
	private static final java.util.Set<String> STOWED = java.util.Set.of("spear", "trident", "scythe", "harpoon", "gun", "wrench", "ladle", "baton", "tool", "staff", "weapon", "mace", "axe", "firer", "firel", "pool", "lapr", "lapl");
	/** 3.7f: how each lies, on its back: 0 hands folded on its middle, 1 arms straight at its sides, 2 all over the place, 3 one hand on its middle */
	private static final Map<String, Integer> BEDSIDE = Map.ofEntries(Map.entry("leo", 1), Map.entry("vexis", 1), Map.entry("sovereign", 1), Map.entry("demo", 1), Map.entry("lightbringer", 1), Map.entry("cecil", 2),
		Map.entry("tul", 2), Map.entry("dennis", 2), Map.entry("ashur", 2), Map.entry("kettle", 2), Map.entry("neighbor", 2), Map.entry("pearl", 2), Map.entry("celi", 3), Map.entry("chef", 3), Map.entry("pearlq", 3), Map.entry("bloo", 3));

	/**
	 * 3.7f, the owner: "may need proper sleeping animations, lol. Celi looks weird. Leo looked weird, too." A sleeper was tipped over as it had been standing: a hand on its hip, leaning, whatever the pack's pose was
	 * at that moment. Now every joint is first put straight (the pose it had is undone, from the root out), then laid as it sleeps.
	 */
	private static void settle(Minecraft mc, ClientLife.Who who, ClientLife.State s, Motion m, float pt, float yaw, float sl) {
		int how = BEDSIDE.getOrDefault(who.key, 0);
		float side = (who.key.hashCode() & 1) == 0 ? 1 : -1;
		Map<String, Quaternionf> was = new HashMap<>(), to = new HashMap<>();
		for (var e : m.byRole.entrySet()) {
			Display.RenderState rs = raw(e.getValue());
			if (rs == null || !(mc.level.getEntity(e.getValue()) instanceof Display d)) continue;
			String role = e.getKey();
			if (!(role.equals(who.body) || role.equals("chest") || role.equals(who.head) || role.equals(who.armr) || role.equals(who.arml) || role.equals("forer") || role.equals("forel") || who.legs.contains(role)
				|| role.startsWith("shin") || role.startsWith("foot") || role.equals("skirt"))) continue;
			Transformation tr = s.rest.get(e.getValue());
			if (tr == null) tr = rs.transformation().get(d.calculateInterpolationProgress(pt));
			was.put(role, new Quaternionf().rotationYXZ(-wrap(d.getYRot(pt) - yaw) * D, d.getXRot(pt) * D, 0).mul(new Quaternionf(tr.leftRotation())));
			boolean fore = m.byRole.containsKey(role.endsWith("r") || role.equals(who.armr) ? "forer" : "forel");
			boolean right = role.endsWith("r") || role.equals(who.armr);
			float in = right ? 1 : -1;                                          // (its right side's inward is this way)
			Quaternionf q = new Quaternionf();
			if (role.equals(who.head)) q.rotateY((how == 1 ? 6 : how == 2 ? 30 : 18) * side * D).rotateX(5 * D);
			else if (role.equals(who.armr) || role.equals(who.arml)) {
				boolean on = how == 0 || how == 3 && in == side;
				if (how == 2) q.rotateZ(-(in == side ? 62 : 38) * in * D);
				else if (!on) q.rotateZ(-7 * in * D);
				else if (fore) q.rotateZ(-10 * in * D).rotateX(-6 * D);
				else q.rotateZ(26 * in * D).rotateX(-30 * D);
			} else if (role.equals("forer") || role.equals("forel")) {
				boolean on = how == 0 || how == 3 && in == side;
				if (how == 2) q.rotateZ(-(in == side ? 105 : 50) * in * D);
				else if (!on) q.rotateZ(-7 * in * D);
				else q.rotateZ(62 * in * D).rotateX(-26 * D);
			} else if (role.startsWith("leg") || role.startsWith("shin") || role.startsWith("foot")) q.rotateZ(-(how == 2 ? (in == side ? 15 : 5) : 2) * in * D);
			to.put(role, q);
		}
		for (String role : was.keySet()) {
			// (the turn that takes it there, about its own joint, once everything it hangs from has turned: undo what they did, then its own)
			String up = who.legs.contains(role) ? null : who.parent.get(role);
			while (up != null && !up.isEmpty() && !was.containsKey(up)) up = who.parent.get(up);
			Quaternionf q = new Quaternionf();
			if (up != null && was.containsKey(up)) q.set(was.get(up)).mul(new Quaternionf(to.get(up)).conjugate());
			q.mul(to.get(role)).mul(new Quaternionf(was.get(role)).conjugate());
			m.rot.put(role, new Quaternionf().slerp(q, sl));
		}
	}

	/** the moves that put an arm where it's going whatever the pack had it at, elbow and all */
	private static final java.util.Set<String> STRAIGHT = java.util.Set.of("jacks", "pushup", "zombie", "naruto", "star", "cheer", "spread", "wave", "point", "pray", "read", "sip");

	/**
	 * 3.7l, the owner: "Ava's arms look bent oddly for her jumping jacks or when she raises them in the air". A move turns the upper arm on top of the pack's pose, and hers has the hands folded before her: the
	 * elbow stayed bent as it was, up in the air. For a body with forearms the arm's pose is undone first (measured from its body, as settle does), then the move, then an elbow that suits it. An arm with something
	 * long in its hand is left as it was.
	 */
	private static void elbows(Minecraft mc, ClientLife.Who who, Motion m, int flags, String g, float pt, float yaw, float e, float el, Quaternionf ar, Quaternionf al) {
		if (!STRAIGHT.contains(g) && !g.startsWith("dance") || who.armr == null || who.arml == null || !m.byRole.containsKey("forer") || !m.byRole.containsKey("forel")) return;
		boolean rh = who.key.equals("cecil") || (who.key.equals("emma") && (flags & 64) != 0);
		for (String h : HELD) rh |= m.byRole.containsKey(h);
		boolean lh = false;
		for (String h : HELD_LEFT) lh |= m.byRole.containsKey(h);
		if (WORKOUT.contains(g) && !"leo".equals(who.key) && !"celi".equals(who.key)) rh = false;
		Quaternionf body = pose(mc, m, who.parent.get(who.armr), pt, yaw);
		for (int i = 0; i < 2; i++) {
			boolean right = i == 0;
			if (right && rh) continue;
			if (!right && lh) continue;
			String arm = right ? who.armr : who.arml, fore = right ? "forer" : "forel";
			Quaternionf mv = new Quaternionf(right ? ar : al);
			if (isIdentity(mv)) continue;
			Quaternionf was = pose(mc, m, arm, pt, yaw), low = pose(mc, m, fore, pt, yaw);
			if (was == null || low == null) continue;
			float in = right ? 1 : -1;
			Quaternionf bend = new Quaternionf();
			switch (g) {
				case "read" -> { mv.identity().rotateX(-26 * D).rotateZ(5 * in * D); bend.rotateX(-60 * D).rotateZ(24 * in * D); }
				case "sip" -> { float k = lift(el); mv.identity().rotateX((-26 - 22 * k) * D).rotateZ(5 * in * D); bend.rotateX((-66 - 30 * k) * D).rotateZ(24 * in * D); }
				case "pray" -> { mv.identity().rotateX(-34 * D).rotateZ(4 * in * D); bend.rotateX(-78 * D).rotateZ(34 * in * D); }
				case "wave" -> bend.rotateZ(-14 * in * D);
				case "pushup" -> { float c = (el - 10) % 34, k = el < 10 ? 0 : c < 16 ? smooth(c / 16f) : c < 26 ? 1 - smooth((c - 16) / 10f) : 0; mv.rotateX(52 * D * k).rotateZ(-20 * in * D * k); bend.rotateX(-96 * D * k); }      // (elbows back and out, and the forearm still under it)
				default -> { if (g.startsWith("dance")) bend.rotateX(-14 * D); }
			}
			Quaternionf up = new Quaternionf(body == null ? new Quaternionf() : body).mul(mv).mul(new Quaternionf(was).conjugate());
			Quaternionf dn = new Quaternionf(was).mul(bend).mul(new Quaternionf(low).conjugate());
			m.rot.put(arm, new Quaternionf().slerp(up, e));
			m.rot.put(fore, new Quaternionf().slerp(dn, e));
		}
	}

	/** how the pack has a part turned now, from its body's own facing */
	private static Quaternionf pose(Minecraft mc, Motion m, String role, float pt, float yaw) {
		Integer id = role == null ? null : m.byRole.get(role);
		Display.RenderState rs = id == null ? null : raw(id);
		if (rs == null || !(mc.level.getEntity(id) instanceof Display d)) return null;
		Transformation tr = rs.transformation().get(d.calculateInterpolationProgress(pt));
		return new Quaternionf().rotationYXZ(-wrap(d.getYRot(pt) - yaw) * D, d.getXRot(pt) * D, 0).mul(new Quaternionf(tr.leftRotation()));
	}

	/** 3.5t: asleep - its parts held as they were once it had settled, then laid down as one body */
	private static Display.RenderState lie(Display d, int id, int host, ClientLife.State s, Display.RenderState rs) {
		if (!(Minecraft.getInstance().level.getEntity(host) instanceof net.minecraft.world.entity.LivingEntity le && le.isAlive())) return rs;
		var inner = rs.transformation();
		// (3.7f, the owner: "ensure characters with weapons put them away whilst sleeping")
		ClientLife.Body b = ClientLife.BODIES.get(host);
		String role = b == null ? null : b.role(id);
		if (role != null && (STOWED.contains(role) || (b != null && "emma".equals(b.key) && role.startsWith("wing")))) {
			float away = 1 - smooth(clamp((ClientLife.now(0) - s.gAt) / 6f, 0, 1));
			return new Display.RenderState(p -> new Transformation(new Matrix4f(inner.get(p).getMatrix()).scale(Math.max(0.0001f, away))), rs.billboardConstraints(), rs.brightnessOverride(),
				rs.shadowRadius(), rs.shadowStrength(), rs.glowColorOverride());
		}
		return new Display.RenderState(p -> {
			Transformation tr = s.rest.get(id);
			if (tr == null) { tr = inner.get(p); if (ClientLife.now(0) - s.gAt > 14) s.rest.put(id, tr); }
			return bend(d, id, host, tr);
		}, rs.billboardConstraints(), rs.brightnessOverride(), rs.shadowRadius(), rs.shadowStrength(), rs.glowColorOverride());
	}

	static boolean hidden(ClientLife.State s, int host, int part) {
		float now = ClientLife.now(0);
		s.hide.values().removeIf(until -> until < now);
		if (s.hide.containsKey("*")) return true;
		ClientLife.Body b = ClientLife.BODIES.get(host);
		return b != null && s.hide.containsKey(b.role(part));
	}

	/** (-Dbmcompanion.watch=true: a part that's drawn nowhere, or that's jumped since the last frame, and what it was at) */
	private static final boolean WATCH = Boolean.getBoolean("bmcompanion.watch"); private static final Map<Integer, float[]> SEEN = new HashMap<>();
	private static void watch(Display d, int id, int host, Matrix4f m, Transformation tr) {
		ClientLife.State s = ClientLife.state(host); ClientLife.Body b = ClientLife.BODIES.get(host); float t = ClientLife.now(Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false));
		Vector3f o = m.transformPosition(new Vector3f()), u = m.transformDirection(new Vector3f(0, 1, 0)); float[] was = SEEN.put(id, new float[] { t, o.x, o.y, o.z, u.x, u.y, u.z });
		boolean bad = !Float.isFinite(o.x + o.y + o.z + u.x + u.y + u.z) || Math.abs(m.determinant()) < 1e-6;
		float gone = was == null || t - was[0] > 3 || t <= was[0] ? 0 : Math.max(o.distance(was[1], was[2], was[3]), u.distance(was[4], was[5], was[6]) * 0.4f) / Math.max(1, t - was[0]);
		if (bad || gone > 0.22f) org.slf4j.LoggerFactory.getLogger("bmcompanion").warn("WATCH {} {} at {} of {} ({}): {} moved {} in {}, raw {}", b == null ? "?" : b.key, b == null ? "?" : b.role(id), t - s.gAt, s.gTicks, s.g, bad ? "BAD" : "jump", gone, was == null ? 0 : t - was[0], tr.translation());
	}
	static Transformation bend(Display d, int id, int host, Transformation tr) {
		try {
			float pt = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
			Matrix4f w = world(host, id, pt);
			if (w == null) return tr;
			Matrix4f base = base(d, pt);
			Matrix4f m = new Matrix4f(base).invertAffine().mul(w).mul(base).mul(tr.getMatrix());
			if (WATCH) watch(d, id, host, m, tr);
			return new Transformation(m);
		} catch (Exception e) { if (WATCH) org.slf4j.LoggerFactory.getLogger("bmcompanion").warn("BEND {}", id, e); return tr; }
	}

	/** 3.6c: EVERYTHING HERE IS MEASURED FROM THE FOLLOWER, not from the world's middle. These matrices are floats, and a float a million blocks out
	 *  only knows places to a 16th of a block: the owner's farmhouse at 999871, 1000398, where every model shook to pieces. */
	private static Vec3 origin = Vec3.ZERO;

	static Matrix4f base(Display d, float pt) {
		Vec3 p = d.getPosition(pt).subtract(origin);
		return new Matrix4f().translation((float) p.x, (float) p.y, (float) p.z)
			.rotate(new Quaternionf().rotationYXZ(-d.getYRot(pt) * D, d.getXRot(pt) * D, 0));
	}

	private static Map<Integer, Transformation> REST = Map.of();

	/** where part's bone (its joint) is in the world this frame */
	static Vector3f joint(Display d, float pt) {
		Display.RenderState rs = raw(d.getId());
		Vector3f t = new Vector3f();
		Transformation still = REST.get(d.getId());                                             // (a sleeper's joints are where it settled, whatever the pack goes on doing)
		if (still != null) t.set(still.translation());
		else if (rs != null) t.set(rs.transformation().get(d.calculateInterpolationProgress(pt)).translation());
		return base(d, pt).transformPosition(t);
	}

	/** the world change W for one part this frame (null: none) */
	static Matrix4f world(int hostId, int partId, float pt) {
		var mc = Minecraft.getInstance();
		if (mc.level == null) return null;
		ClientLife.Body b = ClientLife.BODIES.get(hostId);
		ClientLife.Who who = ClientLife.who(b);
		if (who == null) return null;
		ClientLife.State s = ClientLife.state(hostId);
		Motion m = s.m;
		float t = ClientLife.now(pt);
		REST = s.lying() ? s.rest : Map.of();
		if (m.key != t) { if (!frame(mc, b, who, s, m, t, pt)) return null; }
		origin = m.org;
		Matrix4f got = m.w.get(partId);
		if (got != null) return got;
		// G, then each bone from the root down to this part, each about its own joint
		String role = b.role(partId);
		List<String> chain = new ArrayList<>();
		boolean biped = who.kind.equals("biped");
		for (String r = role; r != null && !r.isEmpty() && chain.size() < 12; r = who.parent.get(r)) {
			chain.add(r);
			if (PLANT.contains(s.g) && m.sitAmt < 0.1f && (who.legs.contains(r) || who.front.contains(r) || who.back.contains(r) || r.startsWith("leg") || r.startsWith("shin"))) break;        // (6.0, the owner: "adjust Axiom so his feet don't clip into the ground when pet? I'd rather his legs/body pivot ... Same for all followers")
			if (biped && who.legs.contains(r) || r.startsWith("foot") && m.slip.containsKey(r)) break;        // (a biped's legs stay planted when its body bows)   // [feet] was: if (biped && who.legs.contains(r)) break;        // (a biped's legs stay planted when its body bows)
		}
		Matrix4f w = new Matrix4f(m.g);
		Entity host = mc.level.getEntity(hostId);
		float yaw = m.yaw;
		Quaternionf ry = new Quaternionf().rotationY(-yaw * D), ryi = new Quaternionf(ry).conjugate();
		for (int i = chain.size() - 1; i >= 0; i--) {
			Quaternionf q = m.rot.get(chain.get(i));
			if (q == null) continue;
			Integer pid = m.byRole.get(chain.get(i));
			if (pid == null || !(mc.level.getEntity(pid) instanceof Display bone)) continue;
			Vector3f j = joint(bone, pt);
			Quaternionf qw = new Quaternionf(ry).mul(q).mul(ryi);
			Vector3f sl = m.slip.get(chain.get(i));   // [skirts]
			if (sl != null) w.translate(ry.transform(new Vector3f(sl)));   // [skirts]
			w.mul(new Matrix4f().translation(j).rotate(qw).translate(-j.x, -j.y, -j.z));
		}
		m.w.put(partId, w);
		return host == null ? null : w;
	}

	/** getting out of bed (Life.RISE is the same, and a bit) */
	static final int WAKE = 50;
	/** how high its hips are, standing */
	private static float hipAt(Minecraft mc, ClientLife.Who who, Motion m, Vec3 feet, float pt) {
		float hip = 0; int n = 0;
		for (String l : who.legs) { Integer pid = m.byRole.get(l); if (pid != null && mc.level.getEntity(pid) instanceof Display leg && raw(pid) != null) { hip += joint(leg, pt).y - (float) (feet.y - origin.y); n++; } }
		return n == 0 ? 0.6f : clamp(hip / n, 0.2f, 1.4f);
	}

	/**
	 * PUSH-UPS. The owner: "The pushups don't really look great. Need a bit of rework". It was tipped over flat and rocked, its arms stuck out straight. Now it's up on its toes and its hands, which stay where they are on the floor: down goes the whole
	 * of it, as straight as a board, elbows out, and up again, quicker, with a breath at the top. How far it leans is worked out from its own arms: they've to reach. (deep: 0 up, 1 its nose to the floor)
	 */
	private static final class Push {
		float lean, deep, shoulder, reach, wide; final Vector3f hand = new Vector3f();
		static Push at(float shoulder, float hip, float el) {
			Push p = new Push();
			float c = (el - 10) % 34; if (el < 10) c = 0;
			p.deep = c < 16 ? smooth(c / 16f) : c < 26 ? 1 - smooth((c - 16) / 10f) : 0;
			p.shoulder = shoulder; p.reach = Math.max(0.25f, shoulder - hip * 0.93f); p.wide = p.reach * 0.30f;
			float high = (float) Math.sqrt(p.reach * p.reach - p.wide * p.wide) * 0.98f, low = p.reach * 0.40f, y = high + (low - high) * p.deep;
			p.lean = (float) Math.acos(clamp((y - 0.04f) / shoulder, 0, 1));
			// (the hands: under the shoulders, as they are at the top of it)
			float top = (float) Math.acos(clamp((high - 0.04f) / shoulder, 0, 1));
			p.hand.set(p.wide, 0, shoulder * (float) Math.sin(top) + 0.02f);
			return p;
		}
	}

	private static final float JACK = 0.16f;                      // (a jumping jack: one out and in every 20 ticks)
	/** a cup up to its mouth, and down (Props.lift) */
	private static float lift(float el) { float k = (((el % 60) + 60) % 60) / 60f; return k < 0.55f ? 0 : (float) Math.sin(Math.PI * (k - 0.55f) / 0.45f); }

	static final float FOLD = -70;     // (3.4u: a seated biped's wings and capes, swung back behind her - a positive turn brought them forward over her lap)

	/** how far a sitting biped comes down: its hips' height above its feet, less a leg's half-width (0.38 if unknown) */
	static float hipDrop(Minecraft mc, ClientLife.Who who, Motion m, Vec3 feet, float pt) {
		float hip = 0; int n = 0;
		for (String l : who.legs) {
			Integer pid = m.byRole.get(l);
			if (pid == null || !(mc.level.getEntity(pid) instanceof Display leg) || raw(pid) == null) continue;
			hip += joint(leg, pt).y - (float) (feet.y - origin.y); n++;
		}
		if (n == 0) return 0.38f;
		hip /= n;
		if (hip <= 0.05f || hip > 4) return 0.38f;
		// Hovering bipeds (e.g. Ethereal Emma at +1.5844) shouldn't plunge 1.36 blocks downward on sit/nap
		return Math.min(hip, 1.0f) * 0.86f;
	}

	/** how tall it stands, feet to crown (hover: how far off the ground its form floats) */
	static float tall(Minecraft mc, ClientLife.Who who, Motion m, Vec3 feet, float pt, float hover) {
		Integer pid = who.head == null ? null : m.byRole.get(who.head);
		if (pid == null || !(mc.level.getEntity(pid) instanceof Display head) || raw(pid) == null) return 1.8f;
		return clamp(joint(head, pt).y - (float) (feet.y - origin.y) - hover + 0.5f, 0.6f, 3.2f);
	}

	/** this frame's G and bone turns for one follower */
	static boolean frame(Minecraft mc, ClientLife.Body b, ClientLife.Who who, ClientLife.State s, Motion m, float t, float pt) {
		Entity host = mc.level.getEntity(b.host);
		if (host == null) return false;
		m.key = t; m.w.clear(); m.rot.clear(); m.slip.clear(); m.byRole.clear();   // [skirts]
		for (int i = 0; i < b.parts.length; i++) if (i < b.roles.length && !b.roles[i].isEmpty()) m.byRole.put(b.roles[i], b.parts[i]);
		Integer rootId = who.body != null ? m.byRole.get(who.body) : null;
		if (rootId == null && b.parts.length > 0) rootId = b.parts[0];
		Display root = rootId != null && mc.level.getEntity(rootId) instanceof Display d ? d : null;
		if (root == null) return false;
		float yaw = root.getYRot(pt);
		// (3.5q: Anim.wrap skips frame() while no gesture is active; if >4 ticks elapsed since last frame, reset stale motion
		//  history so starting an idle gesture never produces fake velocity/yaw spikes or snaps the head from an old body yaw!)
		boolean stale = !m.init || m.lastT < 0 || (t - m.lastT) > 4f || t < m.lastT - 1f;
		float dt = stale ? 0 : Math.max(0, Math.min(0.1f, (t - m.lastT) / 20f));
		m.lastT = t;
		// how it's moving: its turn rate, its speed forward, landing
		Vec3 hp = host.getPosition(pt);
		origin = m.org = hp;
		if (stale) {
			m.init = true; m.yaw = yaw; m.body = yaw; m.px = hp.x; m.py = hp.y; m.pz = hp.z;
			m.yawRate = 0; m.speed = 0; m.lookYaw = 0; m.lookPitch = 0; m.lookUp = 0; m.spr.clear();
		}
		float bodyWas = m.body;
		// (3.4l, the owner: "the new code that allows followers to track the player is resulting in a lot of wonky movements" - 3.4g
		//  drew the body held at its own yaw, turned back about its feet, while the host turned: any part not yet bent (a part the
		//  pack had just re-summoned, after hold / follow) stayed at the host's yaw, and limbs came apart - Leo's arms, Bender's legs
		//  - and the whole model slid round as the held body caught up. The body faces as its host does again; the head still looks.)
		m.body = yaw; m.turning = false;
		if (dt > 0) {
			float dy = wrap(m.body - bodyWas);
			m.yawRate += (dy / dt - m.yawRate) * Math.min(1, dt * 8);
			double fx = -Math.sin(yaw * D), fz = Math.cos(yaw * D);
			double vf = ((hp.x - m.px) * fx + (hp.z - m.pz) * fz) / dt;
			m.speed += (float) ((vf - m.speed) * Math.min(1, dt * 6));
			double vy = (hp.y - m.py) / dt;
			if (!host.onGround()) { m.wasAir = true; m.fall = Math.min(m.fall, vy); }
			else if (m.wasAir) {
				m.wasAir = false;
				if (m.fall < -6) { m.squashAt = t; m.squashAmt = (float) Math.min(0.22, -m.fall * 0.012); }
				m.fall = 0;
			}
		}
		m.yaw = yaw; m.px = hp.x; m.py = hp.y; m.pz = hp.z;
		boolean held = (s.flags & 2) != 0;                    // (riding: the mount carries it - no body sway of its own)

		// the gesture, and its envelope
		String g = s.g;
		float el = t - s.gAt, u = s.gTicks > 0 ? Math.min(1, Math.max(0, el / s.gTicks)) : 0;
		if (!g.isEmpty() && s.gTicks > 0 && el > s.gTicks + 6) { s.g = ""; g = ""; s.rest.clear(); }
		if (el < 0 && (s.flags & ClientLife.LYING) != 0) s.gAt = t - 40;      // (the clock here wraps, every 100,000 ticks)
		float e = g.isEmpty() ? 0 : smooth(Math.min(Math.min(1, el / 5f), Math.max(0, (s.gTicks - el) / 6f)));
		boolean sleep = g.equals("sleep");
		// (waking: WAKE ticks of it. It stirs, sits up in bed with its legs out, has a stretch, and gets to its feet; sit: how far up its back is; stand: how far off the bed)
		boolean wakes = sleep && s.waking && who.kind.equals("biped") || sleep && s.waking && who.kind.equals("robe");
		float wk = wakes ? clamp(el - (s.gTicks - WAKE), 0, WAKE) : 0, sit0 = smooth(clamp((wk - 5) / 14f, 0, 1)), stretch = wk < 17 || wk > 39 ? 0 : (float) Math.sin(Math.PI * (wk - 17) / 22f), stand = smooth(clamp((wk - 37) / 13f, 0, 1));
		float sl = !sleep ? 0f : wakes ? 1 - stand : smooth(Math.min(1, el / 8f)) * smooth(Math.max(0, (s.gTicks - el) / 8f));
		// (SITTING, and shoes: a whole body's pose, joint by joint, from SitPose: the server's moving the skirt by the same)   // [skirts]
		SitPose.Pose sp = SitPose.is(g) ? SitPose.read(g, who.key, el, t, measured(mc, who, m, hp, yaw, pt)) : null;   // [skirts]
		if (sp != null && (sp.bend[0] != 0 || sp.bend[1] != 0)) { SitPose.Rig br = SitPose.rigOf(g, who.key); if (br == null) br = measured(mc, who, m, hp, yaw, pt); if (br != null) SitPose.knees(sp, br, m.byRole.containsKey("shinr")); }
		float spw = sp == null ? 0 : SitPose.ease(g, el, s.gTicks - el);   // [skirts]
		boolean sit = g.equals("sit") || g.equals("nap");
		m.sitAmt += ((sit ? 1 : 0) - m.sitAmt) * Math.min(1, dt * 5);
		m.napAmt += (((g.equals("nap") || sleep) ? 1 : 0) - m.napAmt) * Math.min(1, dt * 3);
		// (3.4u: told to sit - the pack poses that itself; all the client adds is the wings' and capes' fold, below)
		boolean seated = host instanceof net.minecraft.world.entity.TamableAnimal ta && ta.isInSittingPose();
		m.seatAmt += ((seated ? 1 : 0) - m.seatAmt) * Math.min(1, dt * 5);
		float sitA = smooth(m.sitAmt), napA = smooth(m.napAmt);
		// (the owner: "Bender's legs completely rotated backwards when he was told to sit, and his hind legs had the bottom of his paws facing the ceiling": clamp both back and front legs cleanly against existing pack pose so sit-to-lay never double-rotates)
		float qBackA = sitA, qFrontA = napA;
		if (who.kind.equals("quad") && (sitA > 0 || napA > 0)) {
			float satB = 0, satF = 0;
			for (String l : who.back) { Integer id = m.byRole.get(l); Display.RenderState rs = raw(id); if (rs == null || !(mc.level.getEntity(id) instanceof Display d)) continue; Quaternionf q = new Quaternionf(rs.transformation().get(d.calculateInterpolationProgress(pt)).leftRotation()); if (q.w < 0) q.mul(-1); satB = Math.max(satB, (float) (2 * Math.asin(Math.min(1, Math.abs(q.x))))); }
			for (String l : who.front) { Integer id = m.byRole.get(l); Display.RenderState rs = raw(id); if (rs == null || !(mc.level.getEntity(id) instanceof Display d)) continue; Quaternionf q = new Quaternionf(rs.transformation().get(d.calculateInterpolationProgress(pt)).leftRotation()); if (q.w < 0) q.mul(-1); satF = Math.max(satF, (float) (2 * Math.asin(Math.min(1, Math.abs(q.x))))); }
			float leftB = 1 - clamp(satB / D / 65f, 0, 1);
			float leftF = 1 - clamp(satF / D / 65f, 0, 1);
			qBackA = sitA * leftB;
			qFrontA = napA * leftF;
			sitA = qBackA;
			napA = qFrontA;
		}
		// (3.5r/4.1y/4.2a/4.2b: Wraithfire/Ethereal Emma hovers +1.0 block above feet via place_fly; ease her smoothly down when sleeping, napping, changing shoes, or sitting on a cushion — NEVER while carrying the player in flight!)
		boolean carryingPlayer = host.isVehicle() && host.getFirstPassenger() instanceof net.minecraft.world.entity.player.Player;
		float shoeTouch = sp != null && g.startsWith("shoes/") ? spw : 0f;
		float cushionTouch = host.getVehicle() instanceof net.minecraft.world.entity.decoration.Cushion ? smooth(m.seatAmt) : 0f;
		float hoverDrop = (!carryingPlayer && (s.flags & 64) != 0) ? Math.max(Math.max(sleep ? sl : napA, shoeTouch), cushionTouch) : 0f;

		// G: the whole body about its feet
		Vector3f gt = new Vector3f();                         // (local: x left, y up, z forward)
		Quaternionf gq = new Quaternionf();
		float sy = 1, sxz = 1, deep = 1;
		if (!held) {
			// breathing (deeper asleep) and a float's bob
			float br = napA > 0.5f ? 0.03f : 0.008f, period = napA > 0.5f ? 90 : 60;
			if (Math.abs(m.speed) < 0.4f) sy *= 1 + br * (float) Math.sin(t * 2 * Math.PI / period);   // (3.4g: breathing only standing still)
			if (who.kind.equals("float") || who.kind.equals("fish")) gt.y += 0.05f * (float) Math.sin(t * 2 * Math.PI / 50);
			// leaning into turns and runs
			gq.rotateZ(clamp(m.yawRate * 0.02f, -2.5f, 2.5f) * D);       // (3.4g: gentler - it read as squishy)
			gq.rotateX(clamp(m.speed * 0.6f, -2, 3) * D);
			// landing
			float su = (t - m.squashAt) / 6f;
			if (su >= 0 && su < 1) { float k = (1 - su) * (1 - su) * Math.min(0.1f, m.squashAmt); sy *= 1 - k; sxz *= 1 + k * 0.5f; }
			// keeping up with the body (no floating behind)
			// (3.4g: no "keeping up" shift any more - the model is drawn on its host already, and the shift, a tick of movement
			//  on some frames and not others, made every follower jitter as it walked, and dipped them into the floor on steps)
		}
		// sitting and napping
		boolean legged = who.kind.equals("biped") || who.kind.equals("quad") || who.kind.equals("bird");
		if (sitA > 0.001f) {
			// (3.4t, the owner: "they tend to clip into the ground when playing idle animations" - a biped sat by dropping a
			//  fixed 0.38: a small follower (Celi, Emma) sank into the floor to the waist, a tall one (KillerWatt) sat on air.
			//  Its legs swing out flat from the hip, so the hip comes down to the floor: the drop is its own hip's height.)
			if (who.kind.equals("biped")) gt.y -= (((s.flags & 64) != 0) ? 0.50f : hipDrop(mc, who, m, hp, pt)) * sitA;
			else if (who.kind.equals("quad")) gt.y -= 0.12f * sitA + 0.18f * napA;
			else gt.y -= 0.15f * sitA;
		}
		Push push = null;
		switch (g) {
			case "sleep" -> {
				// 3.5p-3.5r: rigid full-body lie-down on a bed (head toward pillow at -Z, feet toward +Z) or clear flat ground
				// (3.5t: laid by its middle, so whatever its height it lies centred on its host - on the middle of the bed)
				if (wakes) {
					// (about its hip, which stays where it lay till it stands)
					float h = hipAt(mc, who, m, hp, pt), long0 = tall(mc, who, m, hp, pt, (s.flags & 64) != 0 ? 1f : 0f) * 0.5f, up = -90 * (1 - sit0);
					Vector3f hip = new Vector3f(0, 0.17f + (h - 0.17f) * stand, (long0 - h) * (1 - stand)), arm0 = new Quaternionf().rotateX(up * D).transform(new Vector3f(0, h, 0));
					gq.identity().rotateX(up * D); gt.add(hip.sub(arm0)); sy = 1;
					break;
				}
				gq.identity().rotateX(-90 * D * sl);
				gt.y += 0.17f * sl; sy = 1; deep = 1 + 0.045f * (float) Math.sin(t * 2 * Math.PI / 90) * sl;             // (its chest, up and down)
				gt.z += tall(mc, who, m, hp, pt, (s.flags & 64) != 0 ? 1f : 0f) * 0.5f * sl;
			}
			case "hop" -> gt.y += 0.35f * (float) Math.sin(Math.PI * u);
			// 3.7l: exercise. Jumping jacks (a hop for each half), and push-ups: face down, up on its hands about its toes
			case "jacks" -> gt.y += 0.14f * (float) Math.abs(Math.sin(el * JACK * 2)) * e;
			case "pushup" -> {
				push = Push.at(who.armr != null && m.byRole.get(who.armr) instanceof Integer ai && mc.level.getEntity(ai) instanceof Display ad ? joint(ad, pt).y - (float) (hp.y - m.org.y) : 1.1f, hipAt(mc, who, m, hp, pt), el);
				gq.identity().rotateX(push.lean * e); sy = 1; sxz = 1;
				gt.y += 0.04f * e; gt.z -= push.shoulder * 0.5f * e;
			}
			case "pray" -> gq.rotateX(5 * D * e);
			// zoomies: bent forward, arms out behind; and, up off a bed, a star
			case "naruto" -> { gq.rotateX(20 * D * e); gt.y += 0.05f * (float) Math.abs(Math.sin(t * 0.8)) * e; }
			case "cheer" -> gt.y += 0.18f * (float) Math.abs(Math.sin(u * Math.PI * 3)) * e;
			case "spin" -> gq.rotateY((float) (2 * Math.PI) * smooth(u));
			case "dance" -> { gq.rotateZ(8 * D * (float) Math.sin(t * 0.4) * e); gt.y += 0.07f * (float) Math.abs(Math.sin(t * 0.4)) * e; }
			case "dance_twirl" -> {
				float beat = (float) Math.sin(t * 0.55);
				gq.rotateZ(11 * D * beat * e);
				gt.y += 0.14f * (float) Math.abs(beat) * e;
				float cyc = (t % 60f) / 60f;
				if (cyc > 0.65f) gq.rotateY((float) (2 * Math.PI) * smooth((cyc - 0.65f) / 0.35f) * e);
			}
			case "dance_waltz" -> {
				float sway = (float) Math.sin(t * 0.32);
				gq.rotateZ(7 * D * sway * e);
				gt.x += 0.10f * sway * e;
				gt.y += 0.07f * (float) Math.abs(Math.sin(t * 0.64)) * e;
				float cyc = (t % 85f) / 85f;
				if (cyc > 0.55f) gq.rotateY((float) (2 * Math.PI) * smooth((cyc - 0.55f) / 0.45f) * e);
			}
			case "dance_zoom" -> {
				float beat = (float) Math.sin(t * 0.72);
				gt.y += 0.19f * (float) Math.abs(beat) * e;
				gq.rotateZ(12 * D * beat * e);
				gq.rotateY(14 * D * (float) Math.sin(t * 0.36) * e);
			}
			case "dance_pop" -> {
				float beat = (float) Math.sin(t * 0.52);
				gt.y += 0.12f * (float) Math.abs(beat) * e;
				gq.rotateZ(10 * D * beat * e);
				gq.rotateY(12 * D * (float) Math.sin(t * 0.26) * e);
			}
			case "dance_march" -> {
				float beat = (float) Math.sin(t * 0.44);
				gt.y += 0.08f * (float) Math.abs(beat) * e;
				gq.rotateZ(5 * D * beat * e);
				gq.rotateX(-3 * D * e);
			}
			case "dance_float" -> {
				float sway = (float) Math.sin(t * 0.28);
				gt.y += (0.16f + 0.09f * (float) Math.sin(t * 0.42)) * e;
				gq.rotateZ(8 * D * sway * e);
				gq.rotateY((float) (Math.PI * 0.22) * (float) Math.sin(t * 0.18) * e);
			}
			case "dance_sway" -> {
				float sway = (float) Math.sin(t * 0.36);
				gt.x += 0.11f * sway * e;
				gt.y += 0.05f * (float) Math.abs(Math.cos(t * 0.36)) * e;
				gq.rotateZ(10 * D * sway * e);
				gq.rotateY(14 * D * (float) Math.cos(t * 0.36) * e);
			}
			case "flinch" -> { gt.z -= 0.16f * e; gq.rotateX(-6 * D * e); }
			case "shiver" -> { gt.x += 0.025f * (float) Math.sin(t * 9) * e; gt.z += 0.02f * (float) Math.sin(t * 11) * e; }
			case "hug" -> gt.z += 0.15f * e;
			case "kin" -> { if (who.armr == null) gt.y += 0.10f * (float) Math.abs(Math.sin(u * Math.PI * 2)) * e; }
			case "lunge" -> gt.z += 0.45f * (float) Math.sin(Math.PI * u);
			case "laugh" -> gt.y += 0.03f * (float) Math.abs(Math.sin(t * 1.6)) * e;
			case "wag" -> { if (who.tail.isEmpty()) gq.rotateY(7 * D * (float) Math.sin(t * 1.0) * e); }
			// 3.4b
			case "playbow" -> { gq.rotateX(14 * D * e); gt.y -= 0.06f * e; if (who.tail.isEmpty()) gq.rotateY(5 * D * (float) Math.sin(t * 1.2) * e); }
			case "pounce" -> { float k = (float) Math.sin(Math.PI * u); gt.z += 0.7f * k; gt.y += 0.4f * k; gq.rotateX(-12 * D * k); }
			case "tumble" -> { float mid = tall(mc, who, m, hp, pt, 0) * 0.45f; gq.rotateX(-(float) (2 * Math.PI) * smooth(u)); gt.add(new Vector3f(0, mid, 0)).sub(gq.transform(new Vector3f(0, mid, 0))); }      // (over about its middle: about its feet, it went head first through whatever it stood on)
			// 3.7r (the pets' tricks): right over, about its middle; over on its back, wriggling; and over on its side, stone dead
			case "roll" -> { float mid = tall(mc, who, m, hp, pt, 0) * 0.42f; gq.rotateZ((float) (2 * Math.PI) * smooth(u)); gt.add(new Vector3f(0, mid, 0)).sub(gq.transform(new Vector3f(0, mid, 0))); }
			case "belly" -> { float mid = tall(mc, who, m, hp, pt, 0) * 0.40f; gq.rotateZ((float) (Math.PI * smooth(e)) + 9 * D * (float) Math.sin(t * 0.7) * e); gt.add(new Vector3f(0, mid, 0)).sub(gq.transform(new Vector3f(0, mid, 0))); }
			case "dead" -> { float mid = tall(mc, who, m, hp, pt, 0) * 0.40f; gq.rotateZ((float) (Math.PI / 2 * smooth(e))); gt.add(new Vector3f(0, mid * (1 - 0.45f * e), 0)).sub(gq.transform(new Vector3f(0, mid, 0))); }
			case "throw" -> { float k = u < 0.55f ? -smooth(u / 0.55f) : (u < 0.75f ? -1 + 2 * smooth((u - 0.55f) / 0.2f) : 1 - smooth((u - 0.75f) / 0.25f)); gq.rotateX(10 * D * k); }
			case "fist" -> { gt.x += 0.012f * (float) Math.sin(t * 7) * e; gt.y += 0.04f * e; }
			case "block" -> gt.z -= 0.05f * e;
			// 8.1l: Cecil's staff machine-gun & charged blast + Wraithfire Emma's axe cyclone & aerial spike slam
			case "cecil_mg" -> { float rec = (float) Math.abs(Math.sin(el * 1.15f)); gt.z -= 0.06f * rec * e; gq.rotateX((4 - 3 * rec) * D * e); }
			case "cecil_charge" -> { float jit = (float) Math.sin(t * 8.5f); gt.x += 0.018f * jit * e; gq.rotateX(-8 * D * e); }
			case "cecil_blast" -> { float sh = (float) Math.sin(t * 6.0f); gt.z -= 0.14f * e; gt.x += 0.02f * sh * e; gq.rotateX(-12 * D * e); }
			case "emma_axethrow" -> {
				float spin = u < 0.22f ? -26 * smooth(u / 0.22f) : (u < 0.38f ? -26 + 56 * smooth((u - 0.22f) / 0.16f) : 30 * (1 - smooth((u - 0.38f) / 0.62f)));
				gq.rotateY(spin * D); gt.y += 0.09f * e;
			}
			case "emma_slamup" -> { gq.rotateX(-14 * D * e); gt.y += 0.12f * e; }
			case "emma_slamdn" -> { float imp = u < 0.30f ? smooth(u / 0.30f) : 1 - 0.45f * smooth((u - 0.30f) / 0.70f); gq.rotateX(34 * D * imp); gt.y -= 0.14f * imp; }
			default -> {}
		}
		if (sp != null) gt.y += sp.shift.y * spw;   // [skirts]
		if (sp != null && sp.spin != 0) gq.rotateY(sp.spin);
		Vector3f feet = new Vector3f();                                  // (its own feet: the origin)
		if (ANIMLOG) {
			Vec3 rp = root.getPosition(pt);
			Vector3f gw0 = new Quaternionf().rotationY(-yaw * D).transform(new Vector3f(gt));
			org.slf4j.LoggerFactory.getLogger("bmanim").info(String.format("ANIM %s %d %.3f %.4f %.4f %.4f %.4f %.4f %.4f %.4f %.4f", who.key, System.nanoTime() / 1000000, pt,
				hp.x, hp.y, hp.z, rp.x + gw0.x, rp.y + gw0.y, rp.z + gw0.z, rp.x, rp.z));
		}
		Quaternionf ry = new Quaternionf().rotationY(-yaw * D);
		Vector3f gw = ry.transform(new Vector3f(gt));
		m.g = new Matrix4f().translation(feet).translate(gw).rotate(new Quaternionf(ry).mul(gq).mul(new Quaternionf(ry).conjugate()))
			.rotate(ry).scale(sxz, sy, sxz * deep).rotate(new Quaternionf(ry).conjugate())
			.translate(0, -hoverDrop, 0)
			.translate(-feet.x, -feet.y, -feet.z);
		float hold = wrap(m.body - yaw);                      // (3.4g: shown at its body's yaw, not the host's)
		if (Math.abs(hold) > 0.01f)
			m.g = new Matrix4f().translation(feet).rotate(new Quaternionf().rotationY(-hold * D)).translate(-feet.x, -feet.y, -feet.z).mul(m.g);

		// the head: looking, and the head's part of a gesture
		if (who.head != null && !FLAT_FACE.contains(who.key)) {   // (3.4g: the Gem's face is a plate on its table - turned to look, it
			//  swung edge-on into the stone and was hidden)
			Entity look = s.look >= 0 ? mc.level.getEntity(s.look) : s.gOther >= 0 && !g.isEmpty() ? mc.level.getEntity(s.gOther) : null;
			if (look == null && mc.player != null && mc.player.distanceTo(host) < 5.5 && (s.flags & 4) == 0) look = mc.player;
			float ty = 0, tp = 0;
			Integer hid = m.byRole.get(who.head);
			if (look != null && hid != null && mc.level.getEntity(hid) instanceof Display hd) {
				Vec3 from = hd.getPosition(pt).add(0, 0.2, 0), to = look.getEyePosition(pt);
				Vector3f d = new Vector3f((float) (to.x - from.x), (float) (to.y - from.y), (float) (to.z - from.z));
				// (3.5q: clamp head look to a natural ±28° yaw / ±16° pitch — the pack's own idle poses already rotate heads
				//  up to ±28°, so stacking ±65° twisted heads into shoulders, helmets, and weapons!)
				Vector3f d0 = new Quaternionf().rotationY(bodyWas * D).transform(new Vector3f(d));
				new Quaternionf().rotationY(m.body * D).transform(d);
				m.lookYaw = clamp(m.lookYaw + wrap((float) Math.toDegrees(Math.atan2(d.x, d.z) - Math.atan2(d0.x, d0.z))), -28, 28);
				float rawYaw = (float) Math.toDegrees(Math.atan2(d.x, d.z));
				ty = Math.abs(rawYaw) > 95 ? 0 : clamp(rawYaw, -28, 28);
				tp = Math.abs(rawYaw) > 95 ? 0 : clamp((float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z))), -16, 16);
			}
			if (napA > 0.5f) { ty = 0; tp = 0; }
			m.lookYaw += (ty - m.lookYaw) * Math.min(1, dt * 6);
			m.lookPitch += (tp - m.lookPitch) * Math.min(1, dt * 6);
			// Blend head tracking with the gesture envelope e so it eases smoothly in and back to 0 without snapping!
			// (3.6n, the owner: "look up at you if you're flying or on a block above them": the tracking above only shows during a gesture, so this
			//  has an ease of its own)
			float up = napA > 0.5f || (s.flags & (ClientLife.LYING | 4)) != 0 ? 0 : above(mc, who, m, host, hid, pt);
			m.lookUp += (up - m.lookUp) * Math.min(1, dt * 4);
			if (m.lookUp < 0.05f) m.lookUp = 0;
			Quaternionf h = new Quaternionf().rotateY(m.lookYaw * e * D).rotateX((m.lookPitch * e * (m.lookUp > 1 ? 0 : 1) - m.lookUp) * D);
			switch (g) {
				case "kin" -> h.rotateX(12 * D * (1 - smooth((u - 0.42f) / 0.16f)) * e).rotateZ(9 * D * e);
				case "nod" -> h.rotateX(18 * D * (float) Math.sin(u * Math.PI * 4) * e);
				case "shake" -> h.rotateY(25 * D * (float) Math.sin(u * Math.PI * 6) * e);
				case "tilt", "lean" -> h.rotateZ(16 * D * e);
				case "laugh" -> h.rotateX((-12 + 5 * (float) Math.sin(t * 1.6)) * D * e);
				case "lookup" -> h.rotateX(-35 * D * e);
				case "sniff" -> h.rotateX((22 + 6 * (float) Math.sin(t * 2.5)) * D * e);
				case "scribble" -> h.rotateX(15 * D * e);
				case "sneeze" -> h.rotateX((el < 13 ? -20 * smooth(el / 11f) : -20 + 52 * smooth((el - 13) / 3f) - 32 * smooth((el - 17) / 8f)) * D);
				case "cough" -> h.rotateX(13 * D * e * Math.abs((float) Math.sin(el * Math.PI / 8)));
				case "yawn" -> h.rotateX(-17 * D * e);
				case "pray" -> h.rotateX(24 * D * e);
				case "read" -> h.rotateX(20 * D * e).rotateY(7 * D * (float) Math.sin(el * 0.09f) * e);
				case "sip" -> h.rotateX((8 - 20 * lift(el)) * D * e);
				case "pushup" -> h.rotateX((-52 + 16 * (push == null ? 0 : push.deep)) * D * e);
				case "naruto" -> h.rotateX(-15 * D * e);
				case "star" -> h.rotateX(-10 * D * (float) Math.sin(Math.PI * u));
				case "zombie" -> h.rotateX(14 * D * e).rotateZ(9 * D * (float) Math.sin(t * 0.07f) * e);
				case "dance" -> h.rotateZ(10 * D * (float) Math.sin(t * 0.4) * e);
				case "dance_twirl" -> h.rotateZ(16 * D * (float) Math.sin(t * 0.55) * e).rotateX((-8 + 10 * (float) Math.abs(Math.sin(t * 0.55))) * D * e);
				case "dance_waltz" -> h.rotateZ(12 * D * (float) Math.sin(t * 0.32) * e).rotateX(-6 * D * e);
				case "dance_zoom" -> h.rotateZ(18 * D * (float) Math.sin(t * 0.72) * e).rotateX((-10 + 12 * (float) Math.sin(t * 1.44)) * D * e);
				case "dance_pop" -> h.rotateZ(14 * D * (float) Math.sin(t * 0.52) * e).rotateX(9 * D * (float) Math.sin(t * 1.04) * e);
				case "dance_march" -> h.rotateX((8 * (float) Math.abs(Math.sin(t * 0.44)) - 4) * D * e).rotateY(6 * D * (float) Math.sin(t * 0.22) * e);
				case "dance_float" -> h.rotateZ(11 * D * (float) Math.sin(t * 0.28) * e).rotateX(-8 * D * e);
				case "dance_sway" -> h.rotateZ(15 * D * (float) Math.sin(t * 0.36) * e).rotateY(12 * D * (float) Math.cos(t * 0.36) * e);
				case "flinch" -> h.rotateX(-10 * D * e);
				case "playbow" -> h.rotateX(-20 * D * e).rotateZ(12 * D * (float) Math.sin(t * 0.5) * e);
				case "fist" -> h.rotateX(-8 * D * e);
				case "block" -> h.rotateX(10 * D * e);
				case "cecil_mg" -> h.rotateX(8 * D * e).rotateY(-10 * D * e);
				case "cecil_charge" -> h.rotateX(-10 * D * e);
				case "cecil_blast" -> h.rotateX(-6 * D * e);
				case "emma_axethrow" -> h.rotateY((u < 0.22f ? 18 : -10) * D * e);
				case "emma_slamup" -> h.rotateX(-18 * D * e);
				case "emma_slamdn" -> h.rotateX(18 * D * e);
				default -> {}
			}
			if (sleep) {
				h.rotateZ(14 * D * sl);
			} else if (napA > 0.001f) {
				h.rotateX(25 * D * napA);
			}
			m.rot.put(who.head, h);
		}
		// the body
		if (who.body != null) {
			Quaternionf q = new Quaternionf();
			switch (g) {
				case "bow" -> q.rotateX(35 * D * e);
				case "kin" -> q.rotateX(7 * D * e);
				case "laugh" -> q.rotateX(-8 * D * e);
				case "hug" -> q.rotateX(8 * D * e);
				case "lean" -> q.rotateZ(12 * D * e);
				case "lunge" -> q.rotateX(15 * D * (float) Math.sin(Math.PI * u));
				case "dance_twirl" -> q.rotateY(14 * D * (float) Math.sin(t * 0.55) * e);
				case "dance_waltz" -> q.rotateX(-5 * D * e).rotateY(10 * D * (float) Math.sin(t * 0.32) * e);
				case "dance_pop" -> q.rotateY(16 * D * (float) Math.sin(t * 0.52) * e);
				case "dance_zoom" -> q.rotateX(8 * D * (float) Math.sin(t * 0.72) * e);
				case "dance_march" -> q.rotateY(8 * D * (float) Math.sin(t * 0.44) * e);
				case "dance_float" -> q.rotateX(-7 * D * e).rotateZ(6 * D * (float) Math.sin(t * 0.28) * e);
				case "dance_sway" -> q.rotateY(18 * D * (float) Math.sin(t * 0.36) * e).rotateZ(7 * D * (float) Math.cos(t * 0.36) * e);
				default -> {}
			}
			if (who.kind.equals("quad") && sitA > 0) q.rotateX(-22 * D * sitA * (1 - napA));
			if (who.kind.equals("biped") && napA > 0 && !sleep) q.rotateX(10 * D * napA);
			if (!isIdentity(q)) m.rot.put(who.body, q);
		}
		// arms (a quad's front legs)
		boolean quad = who.kind.equals("quad");
		Quaternionf ar = new Quaternionf(), al = new Quaternionf();
		switch (g) {
			case "wave" -> {
				if (quad) ar.rotateX((-50 + 12 * (float) Math.sin(t * 0.9)) * D * e);
				else ar.rotateZ((-140 + 20 * (float) Math.sin(t * 0.9)) * D * e);
			}
			case "cheer" -> { if (quad) { ar.rotateX(-40 * D * e); al.rotateX(-40 * D * e); } else { ar.rotateZ(-150 * D * e); al.rotateZ(150 * D * e); } }
			// 3.4e: weaving (hands out in front, working an unseen loom, one over the other) and spreading (arms - and wings - open wide)
			case "weave" -> { float k = (float) Math.sin(t * 0.45); ar.rotateX((-62 + 14 * k) * D * e).rotateY(-18 * k * D * e); al.rotateX((-62 - 14 * k) * D * e).rotateY(-18 * k * D * e); }
			case "spread" -> { ar.rotateZ(-62 * D * e).rotateX(-15 * D * e); al.rotateZ(62 * D * e).rotateX(-15 * D * e); }
			case "dance" -> { if (!quad) { float k = (float) Math.sin(t * 0.4); ar.rotateZ(-(60 + 50 * k) * D * e); al.rotateZ((60 - 50 * k) * D * e); } }
			case "dance_twirl" -> {
				float k = (float) Math.sin(t * 0.55), c = (float) Math.cos(t * 0.55);
				if (quad) { ar.rotateX((-45 + 25 * k) * D * e); al.rotateX((-45 - 25 * k) * D * e); }
				else {
					ar.rotateZ(-(115 + 35 * k) * D * e).rotateX((-25 + 20 * c) * D * e);
					al.rotateZ((115 - 35 * k) * D * e).rotateX((-25 - 20 * c) * D * e);
				}
			}
			case "dance_waltz" -> {
				float k = (float) Math.sin(t * 0.32);
				if (quad) { ar.rotateX((-30 + 15 * k) * D * e); al.rotateX((-30 - 15 * k) * D * e); }
				else {
					ar.rotateZ(-(78 + 18 * k) * D * e).rotateX((-35 + 10 * k) * D * e);
					al.rotateZ((78 - 18 * k) * D * e).rotateX((-35 - 10 * k) * D * e);
				}
			}
			case "dance_zoom" -> {
				float k = (float) Math.sin(t * 0.72);
				if (quad) {
					ar.rotateX((-55 * Math.max(0, k)) * D * e);
					al.rotateX((-55 * Math.max(0, -k)) * D * e);
				} else {
					ar.rotateZ(-(95 + 45 * k) * D * e).rotateX(-20 * D * e);
					al.rotateZ((95 + 45 * k) * D * e).rotateX(-20 * D * e);
				}
			}
			case "dance_pop" -> {
				float k = (float) Math.sin(t * 0.52), c = (float) Math.cos(t * 0.52);
				if (quad) { ar.rotateX((-40 + 25 * k) * D * e); al.rotateX((-40 - 25 * k) * D * e); }
				else {
					ar.rotateZ(-(85 + 55 * k) * D * e).rotateX((-40 * Math.max(0, c)) * D * e);
					al.rotateZ((85 - 55 * k) * D * e).rotateX((-40 * Math.max(0, -c)) * D * e);
				}
			}
			case "dance_march" -> {
				float k = (float) Math.sin(t * 0.44);
				if (quad) { ar.rotateX((-45 * Math.max(0, k)) * D * e); al.rotateX((-45 * Math.max(0, -k)) * D * e); }
				else {
					ar.rotateX((-55 * k - 15) * D * e).rotateZ(-18 * D * e);
					al.rotateX((55 * k - 15) * D * e).rotateZ(18 * D * e);
				}
			}
			case "dance_float" -> {
				float k = (float) Math.sin(t * 0.28);
				if (quad) { ar.rotateX((-25 + 15 * k) * D * e); al.rotateX((-25 - 15 * k) * D * e); }
				else {
					ar.rotateZ(-(52 + 20 * k) * D * e).rotateX(-18 * D * e);
					al.rotateZ((52 + 20 * k) * D * e).rotateX(-18 * D * e);
				}
			}
			case "dance_sway" -> {
				float k = (float) Math.sin(t * 0.36);
				if (quad) { ar.rotateX((-30 + 20 * k) * D * e); al.rotateX((-30 - 20 * k) * D * e); }
				else {
					ar.rotateZ(-(68 + 30 * k) * D * e).rotateY(18 * k * D * e);
					al.rotateZ((68 - 30 * k) * D * e).rotateY(18 * k * D * e);
				}
			}
			case "kin" -> { float k = smooth((u - 0.42f) / 0.16f); if (quad) ar.rotateX((-20 - 45 * k) * D * e); else ar.rotateX((-62 - 8 * k) * D * e).rotateY((48 - 62 * k) * D * e); }       // (a hand to its heart, and held out to you: a Kindred follower's own)
			case "hug" -> { ar.rotateX(-75 * D * e); al.rotateX(-75 * D * e); }
			case "point" -> ar.rotateX(-90 * D * e);
			case "swat" -> ar.rotateX(-100 * D * (float) Math.sin(Math.PI * u));
			case "scribble" -> ar.rotateX(-55 * D * e).rotateY(10 * D * (float) Math.sin(t * 2) * e);
			// 3.4b
			case "aim" -> ar.rotateX(-88 * D * e).rotateY(4 * D * (float) Math.sin(t * 0.3) * e);
			case "fist" -> { ar.rotateX(-95 * D * e).rotateZ(-15 * D * e); ar.rotateY(3 * D * (float) Math.sin(t * 7) * e); }
			case "block" -> { if (quad) { ar.rotateX(-30 * D * e); } else { ar.rotateX(-100 * D * e).rotateY(-35 * D * e); al.rotateX(-100 * D * e).rotateY(35 * D * e); } }
			case "throw" -> {                                       // (wound back over the shoulder, then through)
				float k = u < 0.55f ? smooth(u / 0.55f) : 1 - smooth((u - 0.55f) / 0.3f);
				ar.rotateX((-170 * k + (u >= 0.55f ? -60 * (float) Math.sin(Math.PI * Math.min(1, (u - 0.55f) / 0.45f)) : 0)) * D);
			}
			case "catch" -> { if (quad) ar.rotateX(-30 * D * e); else { ar.rotateX(-70 * D * e); al.rotateX(-50 * D * e); } }
			// 3.7l
			case "jacks" -> { float k = Math.abs((float) Math.sin(el * JACK)); ar.rotateZ(-(12 + 140 * k) * D * e); al.rotateZ((12 + 140 * k) * D * e); }
			case "pushup" -> {                                                                    // (each hand to its place on the floor, as seen from the body that's leaning over it)
				if (push != null) for (int i = 0; i < 2; i++) {
					float in = i == 0 ? -1 : 1;
					Vector3f d = new Vector3f(in * push.wide, -(push.shoulder * (float) Math.cos(push.lean) + 0.04f), push.hand.z - push.shoulder * (float) Math.sin(push.lean));
					// (one with no elbow can't fold: it goes out to the side, by as much as it's too long)
					boolean fore = m.byRole.containsKey(i == 0 ? "forer" : "forel");
					if (!fore) { float len = d.length(), over = push.reach * push.reach - len * len; if (over > 0) d.x = in * (float) Math.sqrt(d.x * d.x + over); }
					d.rotateX(-push.lean);
					(i == 0 ? ar : al).slerp(new Quaternionf().rotationTo(new Vector3f(0, -1, 0), d.normalize()), e);
				}
			}
			case "naruto" -> { float k = 4 * (float) Math.sin(t * 1.1f); ar.rotateX((66 + k) * D * e).rotateZ(-9 * D * e); al.rotateX((66 - k) * D * e).rotateZ(9 * D * e); }
			case "star" -> { float k = (float) Math.sin(Math.PI * u); ar.rotateZ(-135 * D * k); al.rotateZ(135 * D * k); }
			case "zombie" -> { float k = 5 * (float) Math.sin(t * 0.13f); ar.rotateX((-86 + k) * D * e).rotateY(-12 * D * e); al.rotateX((-86 - k) * D * e).rotateY(12 * D * e); }
			case "pray" -> { ar.rotateX(-82 * D * e).rotateZ(26 * D * e); al.rotateX(-82 * D * e).rotateZ(-26 * D * e); }
			case "read" -> { ar.rotateX(-58 * D * e).rotateZ(16 * D * e); al.rotateX(-58 * D * e).rotateZ(-16 * D * e); }
			case "sip" -> { float k = lift(el); ar.rotateX((-58 - 30 * k) * D * e).rotateZ(18 * D * e); }
			case "slap" -> ar.rotateZ(-110 * D * (float) Math.sin(Math.PI * u)).rotateX(-50 * D * (float) Math.sin(Math.PI * u));
			case "pocket_r" -> { float k = (float) Math.sin(Math.PI * u); ar.rotateX(-24 * D * k).rotateZ(-16 * D * k); }
			case "pocket_l" -> { float k = (float) Math.sin(Math.PI * u); al.rotateX(-24 * D * k).rotateZ(16 * D * k); }
			case "playbow", "pounce" -> { if (quad) { ar.rotateX(-55 * D * e); al.rotateX(-55 * D * e); } }
			// 8.1l / 8.2a: Cecil braces crooked staff forward two-handed (staff crystal tip is +Y in cec2_arm.json, so POSITIVE rotateX aims the crystal tip forward!)
			case "cecil_mg" -> {
				float kick = 7f * (float) Math.abs(Math.sin(el * 1.15f));
				ar.rotateX((80 + kick) * D * e).rotateY(-16 * D * e).rotateZ(8 * D * e);
				al.rotateX((-72 - kick * 0.5f) * D * e).rotateY(-34 * D * e).rotateZ(18 * D * e);
			}
			case "cecil_charge" -> {
				float vib = 2.5f * (float) Math.sin(t * 7.5f);
				ar.rotateX((88 + vib) * D * e).rotateY(-12 * D * e);
				al.rotateX((-82 - vib) * D * e).rotateY(-28 * D * e);
			}
			case "cecil_blast" -> {
				float vib = 2.2f * (float) Math.sin(t * 9.0f);
				ar.rotateX((86 + vib) * D * e).rotateY(-14 * D * e).rotateZ(6 * D * e);
				al.rotateX((-84 - vib) * D * e).rotateY(-30 * D * e).rotateZ(14 * D * e);
			}
			case "emma_axethrow" -> {
				if (u < 0.22f) {
					float w = smooth(u / 0.22f);
					ar.rotateX(-135 * D * w).rotateZ(-42 * D * w);
					al.rotateZ(58 * D * w).rotateX(-24 * D * w);
				} else if (u < 0.42f) {
					float w = smooth((u - 0.22f) / 0.20f);
					ar.rotateX((-135 + 115 * w) * D).rotateY((65 * w) * D).rotateZ((-42 + 28 * w) * D);
					al.rotateZ(68 * D).rotateX(-20 * D);
				} else {
					float w = 1 - smooth((u - 0.42f) / 0.58f);
					ar.rotateX(-35 * D * w).rotateZ(-45 * D * w);
					al.rotateZ(55 * D * w).rotateX(-18 * D * w);
				}
			}
			case "emma_slamup" -> {
				ar.rotateX(-162 * D * e).rotateZ(-14 * D * e);
				al.rotateX(-146 * D * e).rotateZ(18 * D * e);
			}
			case "emma_slamdn" -> {
				float imp = u < 0.25f ? smooth(u / 0.25f) : 1 - 0.35f * smooth((u - 0.25f) / 0.75f);
				ar.rotateX((-150 + 132 * imp) * D).rotateZ(-10 * D);
				al.rotateX((-120 + 90 * imp) * D).rotateZ(36 * D);
			}
			// 8.2a: Smooth 60fps choreographed HeroArts poses (clean & non-jittery)
			case "ha_leap" -> {
				ar.rotateX(-145 * D * e).rotateZ(-16 * D * e);
				al.rotateX(-130 * D * e).rotateZ(22 * D * e);
			}
			case "ha_slam" -> {
				float imp = u < 0.30f ? smooth(u / 0.30f) : 1 - 0.30f * smooth((u - 0.30f) / 0.70f);
				ar.rotateX((-140 + 125 * imp) * D).rotateZ(-12 * D);
				al.rotateX((-135 + 115 * imp) * D).rotateZ(12 * D);
			}
			case "ha_spin" -> {
				float sw = (float) Math.sin(el * 0.9f);
				ar.rotateZ(-(88 + 18 * sw) * D * e).rotateX(-28 * D * e);
				al.rotateZ((88 - 18 * sw) * D * e).rotateX(-28 * D * e);
			}
			case "ha_cast" -> {
				float pulse = 5f * (float) Math.sin(t * 2.4f);
				ar.rotateX((-112 + pulse) * D * e).rotateZ(-24 * D * e);
				al.rotateX((-112 - pulse) * D * e).rotateZ(24 * D * e);
			}
			case "ha_hover" -> {
				float fl = 8f * (float) Math.sin(t * 1.4f);
				ar.rotateZ(-(65 + fl) * D * e).rotateX(-22 * D * e);
				al.rotateZ((65 + fl) * D * e).rotateX(-22 * D * e);
			}
			case "ha_flurry" -> {
				float k = (float) Math.sin(el * 1.65f);
				ar.rotateX((-85 + 48 * k) * D * e).rotateZ(-18 * D * e);
				al.rotateX((-85 - 48 * k) * D * e).rotateZ(18 * D * e);
			}
			case "ha_drag" -> {
				float lift = smooth(Math.min(1f, u * 1.6f));
				ar.rotateX((-45 - 88 * lift) * D * e).rotateY(14 * D * e);
				al.rotateX(-35 * D * e).rotateZ(16 * D * e);
			}
			default -> {}
		}
		// (3.6e, the owner: "Leo's trident clips into his body when he waves" - mirror single-hand gestures onto the free hand when holding a weapon, umbrella, or lantern)
		boolean umb = (s.flags & 2048) != 0, lnt = (s.flags & 4096) != 0;
		boolean umbLeft = umb && (s.flags & 8192) != 0;
		boolean lntLeft = lnt && (s.flags & 16384) != 0;
		if (!quad && !g.isEmpty()) {
			boolean bodySpear = m.byRole.containsKey("spear");
			boolean rh = (umb && !umbLeft) || (lnt && !lntLeft) || who.key.equals("cecil") || (who.key.equals("emma") && (s.flags & 64) != 0);
			for (String h : HELD) if (m.byRole.containsKey(h)) { rh = true; break; }
			boolean lh = umbLeft || lntLeft;
			for (String h : HELD_LEFT) if (m.byRole.containsKey(h)) { lh = true; break; }
			if (WORKOUT.contains(g) && !bodySpear) rh = lh = false;
			if (rh || lh) switch (g) {
				case "wave", "point", "slap", "swat", "sip", "scribble", "aim", "fist", "throw", "kin", "pocket_r" -> {
					if (rh && !lh) { al.set(ar.x, -ar.y, -ar.z, ar.w); ar.identity(); }
					else if (rh) {
						if (bodySpear) ar.identity();
						else ar.set(new Quaternionf().slerp(ar, 0.15f));
					}
				}
				default -> {
					if (g.equals("cheer") || g.equals("spread") || g.equals("hug") || g.equals("weave") || g.equals("jacks") || g.equals("block") || g.equals("pray") || g.equals("read") || g.equals("catch") || g.equals("naruto") || g.equals("star") || g.startsWith("dance")) {
						if (rh) {
							if (bodySpear) ar.identity();
							else ar.set(new Quaternionf().slerp(ar, 0.18f));
						}
						if (lh) al.set(new Quaternionf().slerp(al, 0.18f));
					}
				}
			}
		}
		// 4.1d/4.1k: Keep umbrella / lantern carry arm poses active on whichever free hand actually holds them
		if (!quad && sp == null && sitA < 0.01f && !sleep && !WORKOUT.contains(g)) {
			if (umb) {
				if (umbLeft) al.identity().rotateX(-58 * D).rotateZ(20 * D);
				else ar.identity().rotateX(-58 * D).rotateZ(-20 * D);
			}
			if (lnt) {
				if (lntLeft) al.identity().rotateX(-56 * D).rotateZ(8 * D);
				else ar.identity().rotateX(-56 * D).rotateZ(-6 * D);
			}
		}
		if (who.armr != null && !isIdentity(ar)) m.rot.put(who.armr, ar);
		if (who.arml != null && !isIdentity(al)) m.rot.put(who.arml, al);
		if (!quad && e > 0.001f) elbows(mc, who, m, s.flags, g, pt, yaw, e, el, ar, al);
		// legs: sitting
		if (legged && (sitA > 0.001f || (who.kind.equals("quad") && qFrontA > 0.001f))) {
			if (who.kind.equals("biped") || who.kind.equals("bird")) for (String l : who.legs) m.rot.merge(l, new Quaternionf().rotateX(-80 * D * sitA), (a, c) -> a.mul(c));
			// (3.4u, the owner: "having ethereal emma sit messes up her wings" - wings and capes hang from the shoulders nearly to
			// the ground, so a sitting biped's drop put their tips under it: seated, they fan back behind her instead)

			else {
				if (qBackA > 0.001f) for (String l : who.back) m.rot.merge(l, new Quaternionf().rotateX(-65 * D * qBackA), (a, c) -> a.mul(c));
				if (qFrontA > 0.001f) for (String l : who.front) m.rot.merge(l, new Quaternionf().rotateX(-65 * D * qFrontA), (a, c) -> a.mul(c));
			}
		}
		if (legged && sp == null && sitA < 0.01f && !sleep && !g.equals("pushup")) for (String l : (who.kind.equals("quad") ? java.util.stream.Stream.concat(who.front.stream(), who.back.stream()).toList() : List.copyOf(who.legs))) {      // (walking in its sleep, say: Steps)
			float a = Steps.angle(host.getId(), l);
			if (a != 0) m.rot.merge(l, new Quaternionf().rotateX(a * D), (x, c) -> x.mul(c));
		}
		// lively footwork / prance steps during signature dances
		if (legged && e > 0.001f && (g.equals("dance_twirl") || g.equals("dance_pop") || g.equals("dance_zoom") || g.equals("dance_march"))) {
			float rate = g.equals("dance_zoom") ? 0.72f : g.equals("dance_march") ? 0.44f : 0.55f;
			float k = (float) Math.sin(t * rate);
			int idx = 0;
			for (String l : (who.kind.equals("quad") ? who.back : who.legs)) {
				float ang = (idx++ % 2 == 0 ? k : -k) * (g.equals("dance_zoom") ? 34f : g.equals("dance_march") ? 32f : 22f);
				m.rot.merge(l, new Quaternionf().rotateX(ang * D * e), (a, c) -> a.mul(c));
			}
		}
		if (who.kind.equals("biped") && e > 0.001f && g.equals("jacks")) {
			float k = 20 * Math.abs((float) Math.sin(el * JACK));
			for (String l : who.legs) m.rot.merge(l, new Quaternionf().rotateZ((l.endsWith("r") ? -k : k) * D * e), (a, c) -> a.mul(c));
		}
		if (who.kind.equals("biped") && g.equals("star")) {
			float k = 24 * (float) Math.sin(Math.PI * u);
			for (String l : who.legs) m.rot.merge(l, new Quaternionf().rotateZ((l.endsWith("r") ? -k : k) * D), (a, c) -> a.mul(c));
		}
		// (3.4u, the owner: "having ethereal emma sit messes up her wings" - wings and capes hang from the shoulders nearly to
		// the ground, so seated (told to sit, or a sit gesture) their tips went under it: they fan back behind instead)
		float fold = Math.max(Math.max(sitA, smooth(m.seatAmt)), sp == null ? 0 : sp.fold * spw);   // [skirts]
		if (who.kind.equals("biped") && fold > 0.001f && who.body != null) for (var pe : who.parent.entrySet())
			if ((pe.getKey().contains("wing") || pe.getKey().contains("cape")) && who.body.equals(pe.getValue()))
				m.rot.merge(pe.getKey(), new Quaternionf().rotateX((pe.getKey().contains("cape") ? 40 : FOLD) * D * fold), (a, c) -> a.mul(c));
		// (4.4: Emma's wings are folded by the server, at home: Seat.wings. Folded here it was only for as long as a gesture lasted)
		// springs: tails, capes, hair, wings, fins (a tail wags on "wag")
		for (var spr : who.springs.entrySet()) {   // [skirts]
			float[] st = m.spr.computeIfAbsent(spr.getKey(), k -> new float[4]);   // [skirts]
			float w0 = spr.getValue()[0], z = Math.max(0.1f, spr.getValue()[1] / 100f);   // [skirts]
			float swayT = clamp(-m.yawRate * 0.04f, -15, 15), cape = spr.getKey().contains("cape") ? 1 : 0, swingT = cape > 0 ? clamp(m.speed * 4f, 0, 18) : clamp(-m.speed * 4f, -18, 12);   // (6.1: a cape goes back: it went forward, through whoever had it on)
			if (cape > 0) { st[2] = Math.max(0, st[2]); }   // (3.4g: a third as hard - they flung)
			if (g.equals("wag") && who.tail.contains(spr.getKey())) swayT += 35 * (float) Math.sin(t * 1.4) * e;   // [skirts]
			if (g.equals("dance")) swayT += 15 * (float) Math.sin(t * 0.4) * e;
			if (g.equals("dance_twirl") || g.equals("dance_pop")) swayT += 26 * (float) Math.sin(t * 0.55) * e;
			if (g.equals("dance_waltz")) swayT += 20 * (float) Math.sin(t * 0.32) * e;
			if (g.equals("dance_zoom")) swayT += 36 * (float) Math.sin(t * 0.9) * e;
			if (g.equals("dance_march")) swayT += 16 * (float) Math.sin(t * 0.44) * e;
			if (g.equals("dance_float")) swayT += 22 * (float) Math.sin(t * 0.28) * e;
			if (g.equals("dance_sway")) swayT += 30 * (float) Math.sin(t * 0.36) * e;
			int n = dt > 0 ? (int) Math.ceil(dt / 0.01f) : 0;
			float h = n > 0 ? dt / n : 0;
			for (int i = 0; i < n; i++) {
				st[1] += (-w0 * w0 * (st[0] - swayT) - 2 * z * w0 * st[1]) * h; st[0] += st[1] * h;
				st[3] += (-w0 * w0 * (st[2] - swingT) - 2 * z * w0 * st[3]) * h; st[2] += st[3] * h;
			}
			st[0] = clamp(st[0], -25, 25); st[2] = clamp(st[2], -25, 25);
			Quaternionf q = new Quaternionf().rotateY(st[0] * D).rotateX(st[2] * D);
			m.rot.merge(spr.getKey(), q, (a, c) -> a.mul(c));   // [skirts]
		}
		// 3.4e: the Keeper of Bonds - always a little alive: its two rings of motes tipping and settling (out of step with each
		// other), its six wings breathing open and shut in a slow ripple from the top pair down, the loom at its heart swaying;
		// spread wide on "spread", working on "weave"
		// 8.1l: Wraithfire Emma wing choreography during Axe Cyclone & Aerial Ethereal Spike Slam
		if ("emma".equals(who.key) && e > 0.001f && (g.equals("emma_axethrow") || g.equals("emma_slamup") || g.equals("emma_slamdn"))) {
			float flap = g.equals("emma_slamup") ? (28f + 22f * (float) Math.sin(t * 0.95f))
				: g.equals("emma_slamdn") ? -36f : (24f + 12f * (float) Math.sin(t * 0.55f));
			m.rot.merge("wingr", new Quaternionf().rotateY(flap * D * e).rotateZ(-14 * D * e), (a, c) -> a.mul(c));
			m.rot.merge("wingl", new Quaternionf().rotateY(-flap * D * e).rotateZ(14 * D * e), (a, c) -> a.mul(c));
			m.rot.merge("wingro", new Quaternionf().rotateY((flap * 0.7f) * D * e), (a, c) -> a.mul(c));
			m.rot.merge("winglo", new Quaternionf().rotateY((-flap * 0.7f) * D * e), (a, c) -> a.mul(c));
		}
		if ("keeper".equals(who.key)) {
			float spread = g.equals("spread") ? e : 0, weave = g.equals("weave") ? e : 0;
			m.rot.merge("motes", new Quaternionf().rotateX(5 * D * (float) Math.sin(t * 0.05)).rotateZ(4 * D * (float) Math.sin(t * 0.037)), (a, c) -> a.mul(c));
			m.rot.merge("motesb", new Quaternionf().rotateX(-4 * D * (float) Math.sin(t * 0.043 + 1)).rotateZ(-5 * D * (float) Math.sin(t * 0.031 + 2)), (a, c) -> a.mul(c));
			String[][] pairs = { { "wing_ur", "wing_ul" }, { "wing_mr", "wing_ml" }, { "wing_lr", "wing_ll" } };
			for (int i = 0; i < 3; i++) {
				float k = (6 + 2 * i) * (float) Math.sin(t * 0.09 - i * 0.7) + (38 - 8 * i) * spread + 4 * weave * (float) Math.sin(t * 0.45);
				m.rot.merge(pairs[i][0], new Quaternionf().rotateY(k * D), (a, c) -> a.mul(c));
				m.rot.merge(pairs[i][1], new Quaternionf().rotateY(-k * D), (a, c) -> a.mul(c));
			}
			m.rot.merge("loom", new Quaternionf().rotateZ((3 * (float) Math.sin(t * 0.06) + 10 * weave * (float) Math.sin(t * 0.45)) * D), (a, c) -> a.mul(c));
			if (weave > 0) {
				m.rot.merge("threadr", new Quaternionf().rotateX(25 * D * weave * (float) Math.sin(t * 0.45)), (a, c) -> a.mul(c));
				m.rot.merge("threadl", new Quaternionf().rotateX(-25 * D * weave * (float) Math.sin(t * 0.45)), (a, c) -> a.mul(c));
			}
			if (spread > 0 && who.head != null) m.rot.merge(who.head, new Quaternionf().rotateX(-14 * D * spread), (a, c) -> a.mul(c));
		}
		// 4.2c: Gem of Creativity expressive drawing/creating animation (focused figure-8 bob, excited spinning halo, painterly fluttering wings, proud lean-back admire!)
		if ("gem".equals(who.key) && g.equals("scribble") && e > 0.001f) {
			boolean admire = u > 0.74f;
			float lean = admire ? -10f : 14f;
			float figX = admire ? 0f : 12f * (float) Math.sin(t * 0.45f);
			float figY = admire ? 6f * (float) Math.sin(t * 0.28f) : 10f * (float) Math.sin(t * 0.90f);
			float bob = admire ? 0.07f * (float) Math.sin(t * 0.35f) : 0.05f * (float) Math.cos(t * 0.45f);
			m.g.translate(0f, bob * e, 0f);
			if (who.body != null) {
				m.rot.merge(who.body, new Quaternionf().rotateX((lean + figY * 0.4f) * D * e).rotateZ(figX * 0.65f * D * e), (a, c) -> a.mul(c));
			}
			m.rot.merge("halo", new Quaternionf().rotateX((admire ? -6f : 22f) * D * e).rotateY((t * (admire ? 0.14f : 0.32f)) * e), (a, c) -> a.mul(c));
			float flap = admire ? 18f * (float) Math.sin(t * 0.50f) : 26f * (float) Math.sin(t * 0.68f);
			m.rot.merge("wing_r", new Quaternionf().rotateY((8f + flap) * D * e).rotateZ(10f * D * e), (a, c) -> a.mul(c));
			m.rot.merge("wing_l", new Quaternionf().rotateY((-8f + flap * 0.85f) * D * e).rotateZ(-10f * D * e), (a, c) -> a.mul(c));
		}
		// tails with no spring of their own still wag
		if (g.equals("wag")) for (String tl : who.tail) if (!who.springs.containsKey(tl)) m.rot.merge(tl, new Quaternionf().rotateY(35 * D * (float) Math.sin(t * 1.4) * e), (a, c) -> a.mul(c));
		if (sleep && (who.kind.equals("biped") || who.kind.equals("robe"))) settle(mc, who, s, m, pt, yaw, sl);
		if (wakes) {
			for (String l : who.legs) m.rot.merge(l, new Quaternionf().rotateX(-90 * D * sit0 * (1 - stand)), (a, c) -> new Quaternionf(c).mul(a));
			// (out to the side and up, clear of her head: the owner, "Emma's arms clip into her head when she wakes up and stretches". They leant in, not out)
			for (int i = 0; i < 2; i++) { String ar0 = i == 0 ? who.armr : who.arml; if (ar0 != null && m.rot.get(ar0) instanceof Quaternionf q) m.rot.put(ar0, new Quaternionf(q).slerp(new Quaternionf().rotateZ((i == 0 ? 1 : -1) * 40 * D).rotateX(-165 * D), stretch)); }
			if (who.head != null) m.rot.merge(who.head, new Quaternionf().rotateX((16 * sit0 * (1 - stretch) * (1 - stand) - 22 * stretch) * D).rotateZ(6 * D * stretch), (a, c) -> new Quaternionf(a).mul(c));
		}
		if (sp != null) pose(mc, who, m, pt, yaw, sp, spw);   // [skirts]
		if ((s.flags & 1024) != 0 && who.kind.equals("biped") && (sitA > 0.5f || sp != null && (g.startsWith("sits/sit") || g.startsWith("sits/sat")))) for (String[] l : new String[][] { { "legr", "lapr" }, { "legl", "lapl" } }) for (String q : l)      // (its legs swing over the edge)
			if (m.byRole.containsKey(q)) m.rot.put(q, new Quaternionf().rotateX((m.byRole.containsKey("lapr") || java.util.Set.of("emma", "celi", "ava", "pearlq", "keeper", "allie", "vivi").contains(who.key) ? 0.4f : 1f) * kick(t, who.key, q.endsWith("r") ? 0 : 1) * smooth((el - 14) / 20f) * D).mul(m.rot.getOrDefault(q, new Quaternionf())));
		return true;
	}   // [skirts]

	/** how far down a leg's swung (degrees), sat on the edge of something: for a while it kicks, one and then the other, and for a while it doesn't */
	private static float kick(float t, String key, int i) {
		float c = t + Math.abs(key.hashCode() % 997), on = smooth(0.45f + 1.2f * (float) Math.sin(c * 0.014f));
		return on * (7 + 17 * (float) Math.sin(c * 0.21f + i * Math.PI));
	}
	private static final Map<String, SitPose.Rig> RIGS = new HashMap<>();
	/** a body that SitPose hasn't the measure of: its joints as they stand, in blocks (null: it has, or there's no telling) */
	private static SitPose.Rig measured(Minecraft mc, ClientLife.Who who, Motion m, Vec3 feet, float yaw, float pt) {
		if (SitPose.of(who.key, false) != null || who.armr == null || who.body == null || !who.kind.equals("biped")) return null;
		SitPose.Rig r = RIGS.get(who.key);
		if (r != null) return r;
		Vector3f hip = local(mc, m, "legr", feet, yaw, pt), sh = local(mc, m, who.armr, feet, yaw, pt), mid = local(mc, m, who.body, feet, yaw, pt), el = local(mc, m, "forer", feet, yaw, pt);
		if (hip == null || sh == null || mid == null || hip.y < 0.2f || sh.y <= hip.y) return null;
		float waist = Math.min(mid.y, hip.y + 0.15f), palm = hip.y * 0.95f, sx = Math.abs(sh.x);
		RIGS.put(who.key, r = new SitPose.Rig(1, Math.max(0.05f, Math.abs(hip.x)), hip.y, waist, sx, sh.y, sx, el == null ? (sh.y + palm) / 2 : el.y, sx, palm, el != null, 0, 0, 0, 0, 0, false));
		return r;
	}
	private static Vector3f local(Minecraft mc, Motion m, String role, Vec3 feet, float yaw, float pt) {
		Integer id = m.byRole.get(role);
		if (id == null || raw(id) == null || !(mc.level.getEntity(id) instanceof Display d)) return null;
		return new Quaternionf().rotationY(yaw * D).transform(joint(d, pt).sub((float) (feet.x - origin.x), (float) (feet.y - origin.y), (float) (feet.z - origin.z)));
	}

	/** every joint of SitPose's to where it says, whatever the pack has it at just now (settle's way: what it hangs from is undone, then its own) */
	private static void pose(Minecraft mc, ClientLife.Who who, Motion m, float pt, float yaw, SitPose.Pose p, float w) {   // [skirts]
		Map<String, Quaternionf> was = new HashMap<>();   // [skirts]
		for (String role : p.to.keySet()) {   // [skirts]
			Integer id = m.byRole.get(role);   // [skirts]
			Display.RenderState rs = id == null ? null : raw(id);   // [skirts]
			if (rs == null || !(mc.level.getEntity(id) instanceof Display d)) continue;   // [skirts]
			was.put(role, new Quaternionf().rotationYXZ(-wrap(d.getYRot(pt) - yaw) * D, d.getXRot(pt) * D, 0).mul(new Quaternionf(rs.transformation().get(d.calculateInterpolationProgress(pt)).leftRotation())));   // [skirts]
		}   // [skirts]
		for (String role : was.keySet()) {   // [skirts]
			String up = who.legs.contains(role) ? null : who.parent.get(role);   // [skirts]
			if (role.startsWith("foot")) up = null;   // [feet]
			while (up != null && !up.isEmpty() && !was.containsKey(up)) up = who.parent.get(up);   // [skirts]
			Quaternionf q = new Quaternionf();   // [skirts]
			if (up != null && was.containsKey(up)) q.set(was.get(up)).mul(new Quaternionf(p.to.get(up)).conjugate());   // [skirts]
			Quaternionf want = p.to.get(role);
			// Keep seated body/skirt locked to the seat while letting non-napping SitPose followers turn their head to watch the player
			if ("head".equals(role) && m.napAmt <= 0.5f) {
				float ly = clamp(m.lookYaw, -45f, 45f), lp = clamp(m.lookPitch, -22f, 22f);
				want = new Quaternionf(want).rotateY(ly * D).rotateX(lp * D);
			}
			q.mul(want).mul(new Quaternionf(was.get(role)).conjugate());   // [skirts]
			m.rot.put(role, new Quaternionf().slerp(q, w));   // [skirts]
		}   // [skirts]
		String foot = "leg";   // [skirts]
		if (who.key.equals("keeper")) foot = "foot";   // [feet]
		m.slip.put(foot + "r", new Vector3f(p.slip[0]).mul(w)); m.slip.put(foot + "l", new Vector3f(p.slip[1]).mul(w));   // [skirts]
	}

	/** how far the model trails its body this frame (the host's lag minus the root part's), or null */
	static Vec3 lag(Entity host, Display root, float pt) {
		// (3.4g: only a real gap between where the host is drawn and where the model is drawn, beyond where each one stands this
		//  tick - measured against the model's interpolation target, it pushed a walking model a tick ahead, and only on some
		//  frames: every follower jittered as it walked)
		Vec3 hostLag = host.getPosition(pt).subtract(host.position()), rootLag = root.getPosition(pt).subtract(root.position());
		Vec3 d = hostLag.subtract(rootLag);
		double l = d.length();
		if (l < 1e-4 || l > 2) return null;
		return d;
	}

	static boolean isIdentity(Quaternionf q) { return Math.abs(q.w) > 0.99999f; }
	static float smooth(float x) { x = Math.max(0, Math.min(1, x)); return x * x * (3 - 2 * x); }
	/** how far back the head goes (degrees) to see whoever it's with: they're flying, or up on something, and not behind it */
	private static float above(Minecraft mc, ClientLife.Who who, Motion m, Entity host, Integer hid, float pt) {
		Entity you = host instanceof net.minecraft.world.entity.TamableAnimal ta && ta.getOwner() instanceof net.minecraft.world.entity.player.Player o ? o
			: mc.player != null && mc.player.distanceTo(host) < 12 ? mc.player : null;
		if (you == null || you.isSpectator() || you.getVehicle() == host || hid == null || you.getY() < host.getY() + 0.8 || !(mc.level.getEntity(hid) instanceof Display hd)) return 0;
		Vec3 d = you.getEyePosition(pt).subtract(hd.getPosition(pt).add(0, 0.2, 0));
		double flat = Math.sqrt(d.x * d.x + d.z * d.z);
		if (d.y < 0.5 || d.length() > 40) return 0;
		if (flat > 1.5) {
			Vector3f l = new Quaternionf().rotationY(m.body * D).transform(new Vector3f((float) d.x, 0, (float) d.z));
			if (Math.abs(Math.toDegrees(Math.atan2(l.x, l.z))) > 80) return 0;
		}
		return clamp((float) Math.toDegrees(Math.atan2(d.y, flat)), 0, who.kind.equals("biped") || who.kind.equals("robe") ? 48 : 34);
	}

	static float clamp(float v, float lo, float hi) { return Math.max(lo, Math.min(hi, v)); }
	static float wrap(float a) { a %= 360; if (a > 180) a -= 360; if (a < -180) a += 360; return a; }
}
