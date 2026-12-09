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

	public static void clear() { BY_HOST.clear(); MEMBERS.clear(); WEAR.clear(); HIDE.clear(); }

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

	/**
	 * SMOOTHER TURNS. The pack teleports every part to its joint each tick (rotated round the host), and the game moves a
	 * display toward each new place in a straight line - so when a body turns, a part far from its middle (a tail, a wing,
	 * a boss's arm) cuts the corner, and the whole model shrinks for a moment and swells back. After each tick, each part
	 * is put back on the arc: its offset from the body's root part (the one nearest the host) is carried round with the
	 * turn and eased from its old offset to its new one, while the root keeps the game's own path. Where it starts and
	 * where it ends are the game's; only the way between is the body's. (Nothing on the server: what you see, and what your
	 * crosshair tests, move together.)
	 */
	public static void tick(ClientLevel level) {
		try { turns(level); } finally { wear(level); }
	}

	static void turns(ClientLevel level) {
		for (Ref r : BY_HOST.values()) {
			Entity host = level.getEntity(r.host);
			if (host == null || r.parts.length < 2) continue;
			Display root = null; double near = Double.MAX_VALUE;
			for (int pid : r.parts)
				if (level.getEntity(pid) instanceof Display d && !d.isRemoved()) {
					double dd = d.position().distanceToSqr(host.position());
					if (dd < near) { near = dd; root = d; }
				}
			if (root == null) continue;
			Vec3 rootOld = new Vec3(root.xo, root.yo, root.zo), rootNow = root.position();
			boolean rootMoving = root.getInterpolation().hasActiveInterpolation();
			Vec3 rootGoal = rootMoving ? root.getInterpolation().target().position() : rootNow;
			// (every part is placed round the body by the body's turn - the root's - even one, like a head, that turns on its own)
			float yawOld = root.yRotO, yawNow = root.getYRot(), yawGoal = rootMoving ? root.getInterpolation().target().yRot() : yawNow;
			double before = 0, after = 0;
			for (int pid : r.parts) {
				if (!(level.getEntity(pid) instanceof Display d) || d == root || d.isRemoved() || !d.getInterpolation().hasActiveInterpolation()) continue;
				var goal = d.getInterpolation().target();
				Vec3 old = new Vec3(d.xo, d.yo, d.zo), now = d.position(), to = goal.position();
				Vec3 path = to.subtract(old);
				double len = path.lengthSqr();
				if (len < 1e-8) continue;
				double f = Math.max(0, Math.min(1, now.subtract(old).dot(path) / len));       // (how far along the game moved it this tick)
				Vec3 lo = unturn(old.subtract(rootOld), yawOld), lt = unturn(to.subtract(rootGoal), yawGoal);
				Vec3 at = rootNow.add(turn(lo.lerp(lt, f), yawNow));
				before = Math.max(before, now.subtract(rootNow).horizontalDistance()); after = Math.max(after, at.subtract(rootNow).horizontalDistance());
				d.setPosRaw(at.x, at.y, at.z);
			}
			if (DEBUG && before > 0) org.slf4j.LoggerFactory.getLogger("bmcompanion").info("turn: {} reach {} -> {}", host.getName().getString(),
				String.format("%.3f", before), String.format("%.3f", after));
		}
	}

	/** a world offset into a frame turned yaw degrees (x his left, z his front), and back */
	static Vec3 unturn(Vec3 w, float yaw) {
		double a = Math.toRadians(yaw), c = Math.cos(a), s = Math.sin(a);
		return new Vec3(w.x * c + w.z * s, w.y, -w.x * s + w.z * c);
	}

	static Vec3 turn(Vec3 l, float yaw) {
		double a = Math.toRadians(yaw), c = Math.cos(a), s = Math.sin(a);
		return new Vec3(l.x * c - l.z * s, l.y, l.x * s + l.z * c);
	}
}
