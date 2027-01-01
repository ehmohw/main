package net.blackmarket.companion.body;

import net.blackmarket.companion.mixin.DisplayAccess;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * 3.2j: the custom mobs' bodies near you, as the server worked them out (Bodies): each host's parts and what a hit on them
 * counts as. Your crosshair is tested against them each frame, with the parts as they are being drawn (their interpolated
 * place, turn and transformation), so it finds the model you see.
 */
public final class ClientBodies {
	private ClientBodies() {}

	record Ref(int host, int[] targets, int[] parts) {}

	private static final Map<Integer, Ref> BY_HOST = new HashMap<>();
	private static final Set<Integer> MEMBERS = new HashSet<>();
	private static final boolean DEBUG = Boolean.getBoolean("bmcompanion.debug");
	static final double MARGIN = 0.05;          // (a hair of slack round each part: thin tails and horns are still easy to hit)

	private static final Map<Integer, Integer> WEAR = new HashMap<>();     // (a Champion's piece -> the bone it wears)
	private static final Set<Integer> HIDE = new HashSet<>();             // (3.2t: every invisible pack mob near you - never drawn)

	public static void update(CompoundTag t) {
		BY_HOST.clear(); MEMBERS.clear(); WEAR.clear(); HIDE.clear();
		for (int h : t.getIntArray("h").orElse(new int[0])) HIDE.add(h);
		int[] w = t.getIntArray("w").orElse(new int[0]);
		for (int i = 0; i + 1 < w.length; i += 2) WEAR.put(w[i], w[i + 1]);
		if (DEBUG) org.slf4j.LoggerFactory.getLogger("bmcompanion").info("bodies: {} custom mobs, {} worn pieces", t.getListOrEmpty("b").size(), WEAR.size());
		for (Tag x : t.getListOrEmpty("b")) {
			if (!(x instanceof CompoundTag c)) continue;
			Ref r = new Ref(c.getIntOr("a", 0), c.getIntArray("t").orElse(new int[0]), c.getIntArray("p").orElse(new int[0]));
			BY_HOST.put(r.host, r);
			MEMBERS.add(r.host);
			for (int i : r.targets) MEMBERS.add(i);
		}
	}

	/** (FollowerPreview, 3.5v) the displays that make up this host's body, riding it or not */
	public static java.util.List<Entity> partsOf(ClientLevel level, Entity host) {
		java.util.List<Entity> out = new java.util.ArrayList<>();
		Ref r = BY_HOST.get(host.getId());
		if (r != null) for (int i : r.parts) { Entity e = level.getEntity(i); if (e != null) out.add(e); }
		return out;
	}

	public static void clear() { BY_HOST.clear(); MEMBERS.clear(); WEAR.clear(); HIDE.clear(); LAST_OFF.clear(); LAST_ANCHOR.clear(); LAST_TURN.clear(); }

	/**
	 * THE CHAMPIONS' REGALIA, KEPT ON. A Champion's medal and regalia are displays of their own that copy their bone (the
	 * follower's head or body) once a tick on the server - a tick behind it, and starting each new pose a tick late - so
	 * they trailed a follower on the move. Here a piece is drawn with its bone's own place, turn and pose, frame by frame
	 * (DisplayWearMixin hands it the bone's pose), so it can't fall behind. Without the mod the pack's copying is all there is.
	 */
	public static Display boneOf(Display piece) {
		if (WEAR.isEmpty()) return null;
		Integer b = WEAR.get(piece.getId());
		return b != null && piece.level().getEntity(b) instanceof Display d && !d.isRemoved() ? d : null;
	}

	/** (3.7p) a costume (life/Holidays) goes on its bone at a place and a size of its own: measured off that very head by the server, and told in the item */
	public static Display.GenericInterpolator<com.mojang.math.Transformation> fitted(Display piece, Display.GenericInterpolator<com.mojang.math.Transformation> bone) {
		if (!(piece instanceof Display.ItemDisplay d)) return bone;
		var cd = ((net.blackmarket.companion.mixin.ItemDisplayAccess) d).bm$item().get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
		if (cd == null) return bone;
		CompoundTag t = cd.copyTag();
		if (!t.getBooleanOr("bmwear", false)) {
			// (6.9, the owner: "Mega Axiom is still eating his regalia": his medal's made for the smaller one's chest, and that's the inside of the great one's mouth: so it hangs on his chin, out in front of it)
			if (t.getStringOr("a", "").equals("bm.xjp_body") && boneOf(piece) instanceof Display.ItemDisplay q && ((net.blackmarket.companion.mixin.ItemDisplayAccess) q).bm$item().get(net.minecraft.core.component.DataComponents.ITEM_MODEL) instanceof net.minecraft.resources.Identifier m && m.getPath().startsWith("qx_")) { return pt -> {
				// (and it goes with the jaw. The owner: "moves with his upper teeth despite being mounted on his lower jaw": the same hinge, Stomp's)
				var j = new org.joml.Quaternionf().rotateX(net.blackmarket.companion.life.Stomp.jaw(q)); var hinge = new org.joml.Vector3f(0, -4.6f / 16, 7.6f / 16); var at = j.transform(new org.joml.Vector3f(0, CHIN_Y / 16, CHIN_Z / 16).sub(hinge)).add(hinge); return bone.get(pt).compose(new com.mojang.math.Transformation(at, j, null, null)); }; }
			return bone;
		}
		float s = t.getFloatOr("s", 1);
		// (7.7, the owner: "umbrellas broken and emma still holding oddly": it was turned by a fixed amount from her arm, and tipped over whenever her arm, or she, was any way but the one that was reckoned on. It's held at the hand, and it stands up by itself)
		if (t.getBooleanOr("up", false)) { org.joml.Vector3f palm = new org.joml.Vector3f(t.getFloatOr("x", 0), t.getFloatOr("y", 0), t.getFloatOr("z", 0)); float lean = (float) Math.toRadians(t.getFloatOr("lean", 0)), grip = t.getFloatOr("grip", 0) / 16f; return pt -> {
			var b = bone.get(pt); org.joml.Vector3f hand = b.getMatrix().transformPosition(new org.joml.Vector3f(palm)); float k = s * Math.abs(b.scale().y()); var stand = new org.joml.Quaternionf().rotateX((float) Math.toRadians(-piece.getXRot())).rotateX(-.07f).rotateZ(lean); return new com.mojang.math.Transformation(hand.sub(stand.transform(new org.joml.Vector3f(0, grip * k, 0))), stand, new org.joml.Vector3f(k), new org.joml.Quaternionf()); }; }
		var fit = new com.mojang.math.Transformation(new org.joml.Vector3f(t.getFloatOr("x", 0), t.getFloatOr("y", 0), t.getFloatOr("z", 0)), new org.joml.Quaternionf().rotateX((float) Math.toRadians(t.getFloatOr("rx", 0))).rotateZ((float) Math.toRadians(t.getFloatOr("r", 0))), new org.joml.Vector3f(s, s, s), null);
		return pt -> bone.get(pt).compose(fit);
	}

	private static final float CHIN_Y = -2.2f, CHIN_Z = 3f;
	static void wear(ClientLevel level) {
		double lag = 0;
		for (Map.Entry<Integer, Integer> e : WEAR.entrySet()) {
			if (!(level.getEntity(e.getKey()) instanceof Display piece) || !(level.getEntity(e.getValue()) instanceof Display bone) || bone.isRemoved()) continue;
			if (DEBUG) lag = Math.max(lag, piece.position().distanceTo(bone.position()));
			piece.setPosRaw(bone.getX(), bone.getY(), bone.getZ());
			piece.xo = bone.xo; piece.yo = bone.yo; piece.zo = bone.zo;
			piece.xOld = bone.xOld; piece.yOld = bone.yOld; piece.zOld = bone.zOld;
			piece.setYRot(bone.getYRot()); piece.setXRot(bone.getXRot());
			piece.yRotO = bone.yRotO; piece.xRotO = bone.xRotO;
		}
		if (DEBUG && lag > 0.01) org.slf4j.LoggerFactory.getLogger("bmcompanion").info("worn: a piece was {} from its bone (now on it)", String.format("%.3f", lag));
	}

	/** is this a custom host, or one of its click boxes? (its plain box no longer counts: its body does) */
	public static boolean member(Entity e) { return MEMBERS.contains(e.getId()); }
	/** 8.2e: true ONLY if this member's body actually has pickable Geom shapes — otherwise keep vanilla raycast on its click box (e.g. World's End bm.wehit)! */
	public static boolean pickableMember(ClientLevel level, Entity e) {
		if (!MEMBERS.contains(e.getId())) return false;
		int hid = hostOf(e);
		Ref r = hid >= 0 ? BY_HOST.get(hid) : null;
		if (r == null) return false;
		for (int pid : r.parts) {
			if (level.getEntity(pid) instanceof Display d && !d.isRemoved() && Geom.boxesOf(d) != null) return true;
		}
		return false;
	}

	/** 3.2n: a custom mob's host - never drawn: its body is the model (the owner: "I still see invisible wolves") */
	/** whose click box that is (or itself): its host's id, or -1 */
	public static int hostOf(Entity e) { if (BY_HOST.containsKey(e.getId())) return e.getId(); for (Ref r : BY_HOST.values()) for (int t : r.targets) if (t == e.getId()) return r.host; return -1; }
	public static boolean host(Entity e) { return BY_HOST.containsKey(e.getId()) || HIDE.contains(e.getId()); }

	/** the first body along from->to: what it counts as, and where; null when none is met */
	/** (6.4b: Stomp.pick) what a click on this host's body counts as: its click box, if it's there */
	public static Entity target(ClientLevel level, Entity host) { Ref r = BY_HOST.get(host.getId()); if (r != null) for (int id : r.targets) if (level.getEntity(id) instanceof Entity e && !e.isRemoved()) return e; return host; }
	public static EntityHitResult pick(ClientLevel level, Entity viewer, Vec3 from, Vec3 to, float pt) {
		double best = -1; Ref bestRef = null;
		for (Ref r : BY_HOST.values()) {
			Entity host = level.getEntity(r.host);
			if (host == null || host.isRemoved() || host == viewer || host.getRootVehicle() == viewer.getRootVehicle()) continue;
			for (int pid : r.parts) {
				if (!(level.getEntity(pid) instanceof Display d) || d.isRemoved()) continue;
				float[][] bs = Geom.boxesOf(d);
				if (bs == null) continue;
				var tr = d.renderState() != null ? d.renderState().transformation().get(d.calculateInterpolationProgress(pt))
					: DisplayAccess.bm$transformation(d.getEntityData());
				Matrix4f w = Geom.world(d, d.getPosition(pt).subtract(from), d.getYRot(pt), d.getXRot(pt), tr);
				for (float[] b : bs) {
					double t = Geom.clip(w, b, Vec3.ZERO, to.subtract(from), MARGIN);
					if (t >= 0 && (best < 0 || t < best)) { best = t; bestRef = r; }
				}
			}
		}
		if (bestRef == null) return null;
		Vec3 at = from.add(to.subtract(from).scale(best));
		// (it counts as the nearest of its targets - a boss's leg box for a blow on its leg - that is still there)
		Entity target = null; double near = Double.MAX_VALUE;
		for (int id : bestRef.targets) {
			Entity e = level.getEntity(id);
			if (e == null || e.isRemoved()) continue;
			double d = e.getBoundingBox().distanceToSqr(at);
			if (d < near) { near = d; target = e; }
		}
		if (target == null) target = level.getEntity(bestRef.host);
		return target == null ? null : new EntityHitResult(target, at);
	}

	public static void tick(ClientLevel level) {
		if (SPIN) for (Entity e : level.entitiesForRendering()) if (e instanceof Display.ItemDisplay d && String.valueOf(((net.blackmarket.companion.mixin.ItemDisplayAccess) d).bm$item().get(net.minecraft.core.component.DataComponents.ITEM_MODEL)).contains("rat3d")) {
			float[] w = SPUN.computeIfAbsent(d.getId(), k -> new float[] { d.getYRot(), 0 });
			float turn = net.minecraft.util.Mth.wrapDegrees(d.getYRot() - w[0]); w[0] = d.getYRot();
			boolean glued = BY_HOST.values().stream().anyMatch(r -> { for (int i : r.parts) if (i == d.getId()) return true; return false; });
			if (Math.abs(turn) > 1) org.slf4j.LoggerFactory.getLogger("bmcompanion").info("SPIN {} t{} yaw {} turn {} old {} active {} target {} glued {} td {}", d.getId(), d.tickCount, d.getYRot(), turn, d.yRotO, d.getInterpolation().hasActiveInterpolation(), d.getInterpolation().hasActiveInterpolation() ? d.getInterpolation().target().yRot() : 0, glued, d.getPosRotInterpolationDuration());
		}
		try { glue(level); } finally { wear(level); }
	}

	/**
	 * 3.4m: A BODY KEPT TOGETHER (the client's half). The host and its parts each came with their own smoothing - the host
	 * eased over three ticks, each part over its own teleport time - so between the server's updates the parts slid on the
	 * host, and a part far from the middle (a leg, a tail) lagged or ran ahead. Now each part is drawn where the server last
	 * put it relative to its host (its offset from the host, both as last sent), round the host as it is being drawn: the
	 * whole body moves with the host's own smoothing, as one. Its turn, pose and look are the part's own, as before.
	 * (Display only - nothing sent back, and the server's places are the truth: the crosshair tests what you see.)
	 */
	static final Map<Integer, Vec3> LAST_OFF = new HashMap<>();
	static final Map<Integer, Integer> LAST_ANCHOR = new HashMap<>();
	static final Map<Integer, float[]> LAST_TURN = new HashMap<>();
	private static final boolean SPIN = Boolean.getBoolean("bmcompanion.spin");
	private static final Map<Integer, float[]> SPUN = new HashMap<>();
	static void glue(ClientLevel level) {
		Map<Integer, Vec3> seen = new HashMap<>();
		Map<Integer, Integer> anchors = new HashMap<>();
		Map<Integer, float[]> turns = new HashMap<>();
		double worst = 0;
		for (Ref r : BY_HOST.values()) {
			Entity host = level.getEntity(r.host);
			if (host == null || host.isRemoved()) continue;
			if (host instanceof net.minecraft.world.entity.LivingEntity le && !le.isAlive()) continue;   // (3.4u: dying - dropped away by its going home: its parts aren't on it any more)
			// (3.5i: a passenger like Capshun riding Bender receives no server position packets, so its own
			//  packetPositionCodec stays frozen at its pre-mount ground spot while its client position sits at
			//  vehicle + rideY — causing a +0.64 block float and double horizontal drift. Anchor to rootVehicle!)
			Entity anchor = host.isPassenger() ? host.getRootVehicle() : host;
			int anchorId = anchor.getId();
			Vec3 hostGoal = anchor.getPositionCodec().getBase();
			if (hostGoal.equals(Vec3.ZERO) && anchor.position().lengthSqr() > 1) hostGoal = anchor.position();
			Vec3 hostNow = anchor.position(), hostOld = new Vec3(anchor.xo, anchor.yo, anchor.zo);
			for (int pid : r.parts) {
				if (!(level.getEntity(pid) instanceof Display d) || d.isRemoved() || d.isPassenger()) continue;
				// (3.5c: use the authoritative server position from packetPositionCodec, never corrupted by setPosRaw
				//  or rotation-only packets reading a stale interpolated position on sit/stand/hover transitions.)
				Vec3 goal = d.getPositionCodec().getBase();
				if (goal.equals(Vec3.ZERO) && d.position().lengthSqr() > 1) goal = d.position();
				Vec3 off = goal.subtract(hostGoal);
				if (off.lengthSqr() > 32 * 32) continue;                 // (a part sent far off - a throw, a fade: its own way)
				boolean sameAnchor = Integer.valueOf(anchorId).equals(LAST_ANCHOR.get(pid));
				Vec3 was = sameAnchor ? LAST_OFF.getOrDefault(pid, off) : off;
				Vec3 at = hostNow.add(off), from = sameAnchor ? hostOld.add(was) : at;
				if (DEBUG) worst = Math.max(worst, at.distanceTo(d.position()));
				d.setPosRaw(at.x, at.y, at.z);
				d.xo = from.x; d.yo = from.y; d.zo = from.z;
				d.xOld = from.x; d.yOld = from.y; d.zOld = from.z;
				seen.put(pid, off);
				anchors.put(pid, anchorId);
				// (3.4t, the owner: "the models often break when making followers sit" - a follower that sits turns to face you
				//  at once; its parts' places, glued, were at the new turn that tick while each part's own turn eased over its
				//  teleport time, so for two ticks every part stood at its new joint still turned the old way - head, arms and
				//  hair apart. Its turn is glued the same way: the turn the server last sent, eased over the one tick from the
				//  one before, with the place.)
				// (3.7e, the owner: "a lot of the trader rat NPCs ... spin wildly when the player is nearby". Since 26.4 the game's own easing, finding a display turned since its last step, turns its goal as far
				//  again: set here each tick, the two chased each other round, -600, -900, -1600 degrees. So the easing's let go of once its goal is taken; and one that's a whole body by itself (a rat: no joints
				//  to keep together) and turns slowly on purpose is left to turn.)
				if (r.parts.length <= 2 && d.getPosRotInterpolationDuration() > 3) { turns.put(pid, new float[] { d.getYRot(), d.getXRot() }); continue; }
				if (d.getInterpolation().hasActiveInterpolation()) {
					float yaw = d.getInterpolation().target().yRot(), pitch = d.getInterpolation().target().xRot();
					float[] last = LAST_TURN.getOrDefault(pid, new float[] { d.getYRot(), d.getXRot() });
					d.setYRot(yaw); d.setXRot(pitch);
					d.yRotO = yaw - net.minecraft.util.Mth.wrapDegrees(yaw - last[0]); d.xRotO = last[1];
					turns.put(pid, new float[] { yaw, pitch });
					d.getInterpolation().cancel();
				} else turns.put(pid, new float[] { d.getYRot(), d.getXRot() });
			}
		}
		LAST_OFF.clear(); LAST_OFF.putAll(seen);
		LAST_ANCHOR.clear(); LAST_ANCHOR.putAll(anchors);
		LAST_TURN.clear(); LAST_TURN.putAll(turns);
		if (DEBUG && worst > 0.05) org.slf4j.LoggerFactory.getLogger("bmcompanion").info("glue: a part was {} off its place on the body", String.format("%.3f", worst));
	}
}
