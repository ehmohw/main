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

	public static void clear() { BY_HOST.clear(); MEMBERS.clear(); WEAR.clear(); HIDE.clear(); LAST_OFF.clear(); LAST_TURN.clear(); TRUTH.clear(); DRAWN.clear(); }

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

	/** 3.2n: a custom mob's host - never drawn: its body is the model (the owner: "I still see invisible wolves") */
	public static boolean host(Entity e) { return BY_HOST.containsKey(e.getId()) || HIDE.contains(e.getId()); }

	/** the first body along from->to: what it counts as, and where; null when none is met */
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
				Matrix4f w = Geom.world(d, d.getPosition(pt), d.getYRot(pt), d.getXRot(pt), tr);
				for (float[] b : bs) {
					double t = Geom.clip(w, b, from, to, MARGIN);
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
	static final Map<Integer, float[]> LAST_TURN = new HashMap<>();
	static final Map<Integer, Vec3> TRUTH = new HashMap<>(), DRAWN = new HashMap<>();
	static void glue(ClientLevel level) {
		Map<Integer, Vec3> seen = new HashMap<>();
		Map<Integer, float[]> turns = new HashMap<>();
		Map<Integer, Vec3> truths = new HashMap<>(), drawn = new HashMap<>();
		double worst = 0;
		for (Ref r : BY_HOST.values()) {
			Entity host = level.getEntity(r.host);
			if (host == null || host.isRemoved()) continue;
			if (host instanceof net.minecraft.world.entity.LivingEntity le && !le.isAlive()) continue;   // (3.4u: dying - dropped away by its going home: its parts aren't on it any more)
			Vec3 hostGoal = host.getInterpolation().hasActiveInterpolation() ? host.getInterpolation().target().position() : host.position();
			Vec3 hostNow = host.position(), hostOld = new Vec3(host.xo, host.yo, host.zo);
			for (int pid : r.parts) {
				if (!(level.getEntity(pid) instanceof Display d) || d.isRemoved()) continue;
				// (3.4w: the part's place as the SERVER last put it. Once its own easing ended, d.position() was the place this glue
				//  had drawn it at - read back as the server's, so while the host still eased (sitting down, settling after a
				//  fidget) every quiet part crept off the body a little each tick, and stayed off: the owner's split models.
				//  A part placed outright by the server (no easing) is told apart by not being where the glue left it.)
				Vec3 goal;
				if (d.getInterpolation().hasActiveInterpolation()) goal = d.getInterpolation().target().position();
				else {
					Vec3 truth = TRUTH.get(pid), left = DRAWN.get(pid);
					goal = truth != null && left != null && d.position().distanceToSqr(left) < 1e-8 ? truth : d.position();
				}
				truths.put(pid, goal);
				Vec3 off = goal.subtract(hostGoal);
				if (off.lengthSqr() > 32 * 32) continue;                 // (a part sent far off - a throw, a fade: its own way)
				Vec3 was = LAST_OFF.getOrDefault(pid, off);
				Vec3 at = hostNow.add(off), from = hostOld.add(was);
				if (DEBUG) worst = Math.max(worst, at.distanceTo(d.position()));
				d.setPosRaw(at.x, at.y, at.z);
				drawn.put(pid, at);
				d.xo = from.x; d.yo = from.y; d.zo = from.z;
				d.xOld = from.x; d.yOld = from.y; d.zOld = from.z;
				seen.put(pid, off);
				// (3.4t, the owner: "the models often break when making followers sit" - a follower that sits turns to face you
				//  at once; its parts' places, glued, were at the new turn that tick while each part's own turn eased over its
				//  teleport time, so for two ticks every part stood at its new joint still turned the old way - head, arms and
				//  hair apart. Its turn is glued the same way: the turn the server last sent, eased over the one tick from the
				//  one before, with the place.)
				if (d.getInterpolation().hasActiveInterpolation()) {
					float yaw = d.getInterpolation().target().yRot(), pitch = d.getInterpolation().target().xRot();
					float[] last = LAST_TURN.getOrDefault(pid, new float[] { d.getYRot(), d.getXRot() });
					d.setYRot(yaw); d.setXRot(pitch);
					d.yRotO = yaw - net.minecraft.util.Mth.wrapDegrees(yaw - last[0]); d.xRotO = last[1];
					turns.put(pid, new float[] { yaw, pitch });
				} else turns.put(pid, new float[] { d.getYRot(), d.getXRot() });
			}
		}
		LAST_OFF.clear(); LAST_OFF.putAll(seen);
		LAST_TURN.clear(); LAST_TURN.putAll(turns);
		TRUTH.clear(); TRUTH.putAll(truths);
		DRAWN.clear(); DRAWN.putAll(drawn);
		if (DEBUG && worst > 0.05) org.slf4j.LoggerFactory.getLogger("bmcompanion").info("glue: a part was {} off its place on the body", String.format("%.3f", worst));
	}
}
