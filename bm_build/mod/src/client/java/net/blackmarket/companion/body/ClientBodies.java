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
	static final double MARGIN = 0.05;          // (a hair of slack round each part: thin tails and horns are still easy to hit)

	public static void update(CompoundTag t) {
		BY_HOST.clear(); MEMBERS.clear();
		for (Tag x : t.getListOrEmpty("b")) {
			if (!(x instanceof CompoundTag c)) continue;
			Ref r = new Ref(c.getIntOr("a", 0), c.getIntArray("t").orElse(new int[0]), c.getIntArray("p").orElse(new int[0]));
			BY_HOST.put(r.host, r);
			MEMBERS.add(r.host);
			for (int i : r.targets) MEMBERS.add(i);
		}
	}

	public static void clear() { BY_HOST.clear(); MEMBERS.clear(); }

	/** is this a custom host, or one of its click boxes? (its plain box no longer counts: its body does) */
	public static boolean member(Entity e) { return MEMBERS.contains(e.getId()); }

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
}
