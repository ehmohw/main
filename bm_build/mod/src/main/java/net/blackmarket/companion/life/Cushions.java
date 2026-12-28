package net.blackmarket.companion.life;

import net.blackmarket.companion.body.Crew;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.Cushion;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * 26.3's cushions as seats. A follower on one rides it and takes its own seated pose (the pack's, by Sitting), so it
 * really sits on the cushion:
 *   - idle: a free cushion near you is the first choice for "a seat" (and when you sit on one, they join you);
 *   - told to sit (the pack's sneak + right-click) right by a free cushion: it sits on it, and gets off when stood up.
 * Every mount is tagged bm.lifecu, so only the mod's own mounts are undone.
 */
final class Cushions {
	static final String TAG = "bm.lifecu";

	/** the kinds that sit (not most floaters, fish, or serpents; 4.2a: Gem of Creativity perches cleanly on cushions beside you!) */
	static boolean sits(Life.S st) {
		String k = st.r.kind;
		return "gem".equals(st.r.key) || !k.equals("float") && !k.equals("fish") && !k.equals("serpent");
	}

	/** the nearest free cushion within r of c: no one on it, none of the crew headed for it, room above it */
	static Cushion free(ServerLevel level, Vec3 c, double r, List<Life.S> crew) { return free(level, c, r, crew, false); }

	/** (told to sit: it may take one another follower is only walking to - that one finds it taken and gives up) */
	static Cushion free(ServerLevel level, Vec3 c, double r, List<Life.S> crew, boolean ordered) {
		Cushion best = null; double bd = r * r;
		for (Cushion cu : level.getEntitiesOfClass(Cushion.class, new AABB(c, c).inflate(r, 2, r))) {
			if (!cu.isAlive() || !cu.getPassengers().isEmpty()) continue;
			if (!ordered && crew.stream().anyMatch(o -> o.cushion == cu)) continue;
			if (sitter(level, cu.position(), null) != null) continue;              // (3.5u: somebody sat there without riding it)
			var above = cu.blockPosition().above();
			if (!level.getBlockState(above).getCollisionShape(level, above).isEmpty()) continue;
			double d = cu.position().distanceToSqr(c);
			if (d < bd) { bd = d; best = cu; }
		}
		return best;
	}

	/** onto it, sitting */
	static boolean mount(TamableAnimal f, Cushion cu) {
		if (!cu.isAlive() || !cu.getPassengers().isEmpty() || f.isPassenger() || !f.startRiding(cu, true, true)) return false;
		f.addTag(TAG);
		f.setOrderedToSit(true);
		f.setInSittingPose(true);
		return true;
	}

	/** off it, standing (only a mount of ours) */
	static void off(TamableAnimal f) {
		if (!f.entityTags().contains(TAG)) return;
		f.removeTag(TAG);
		if (f.getVehicle() instanceof Cushion) f.stopRiding();
	}

	/** sat on its cushion by the idle "seat" (so not "busy": its own sit is part of the act) */
	static boolean seated(Life.S st) {
		return st.cushion != null && st.f.getVehicle() == st.cushion && !st.f.isNoAi();
	}

	/** each think: told to sit beside a free cushion - onto it; stood up (or taken off it) - off it */
	static void order(Life.S st, List<Life.S> crew) {
		TamableAnimal f = st.f;
		if (f.getVehicle() instanceof Cushion) {
			if (!f.isOrderedToSit() && st.cushion == null) off(f);
			return;
		}
		if (f.entityTags().contains(TAG)) f.removeTag(TAG);              // (off it some other way: a tp, the cushion broken)
		if (!f.isOrderedToSit()) { st.sitSince = -1; return; }
		if (st.sitSince < 0) st.sitSince = Life.now;
		if (Life.now - st.sitSince < 10) return;                         // (the click's own toggles settled first: vanilla's, then the pack's)
		if (f.isPassenger() || f.getPassengers().stream().anyMatch(e -> e instanceof net.minecraft.world.entity.player.Player) || f.isNoAi() || Crew.post(f) != null) return;   // (its model rides it; a player on it - Emma carrying you - doesn't sit)
		if (st.cushion != null || !(f.level() instanceof ServerLevel level)) return;
		// (3.5u, the owner: "Ensure followers don't try to sit on the same cushion, slab, or chair together" - told to sit where another
		//  already does, it takes the next free place beside: the later one moves, never both)
		TamableAnimal there = sitter(level, f.position(), f);
		if (there != null && (there.isPassenger() || there.getId() < f.getId())) {
			Vec3 to = beside(level, f.position());
			if (to != null) { f.teleportTo(to.x, to.y, to.z); st.sitSince = Life.now; return; }
		}
		if (!sits(st)) return;
		Cushion cu = free(level, f.position(), 1.6, crew, true);
		if (cu != null) mount(f, cu);
	}

	/** a follower sitting or lying within a seat's width of c (not `but`), or null */
	static TamableAnimal sitter(ServerLevel level, Vec3 c, TamableAnimal but) {
		for (TamableAnimal o : level.getEntitiesOfClass(TamableAnimal.class, new AABB(c, c).inflate(0.8, 1.2, 0.8), o -> o != but && o.isAlive() && net.blackmarket.companion.Followers.isPackFollower(o))) {
			Life.S s = Life.STATES.get(o);
			boolean down = o.isOrderedToSit() || o.isInSittingPose() || o.isPassenger() || s != null && (s.lying != 0 || s.act.equals("seat") && s.arrived);
			if (down && Math.hypot(o.getX() - c.x, o.getZ() - c.z) < 0.8) return o;
		}
		return null;
	}

	/** the nearest standing room round c, a seat's width from it and from anyone else sitting */
	private static Vec3 beside(ServerLevel level, Vec3 c) {
		for (double r = 1.0; r <= 2.2; r += 0.4) for (int i = 0; i < 8; i++) {
			double a = i * Math.PI / 4;
			for (double dy : new double[] { 0, 0.5, -0.5, 1, -1 }) {
				Vec3 v = new Vec3(c.x + Math.cos(a) * r, Math.floor((c.y + dy) * 2) / 2, c.z + Math.sin(a) * r);
				AABB box = new AABB(v.x - 0.3, v.y + 0.02, v.z - 0.3, v.x + 0.3, v.y + 1.7, v.z + 0.3);
				if (level.noCollision(box) && !level.noCollision(box.move(0, -0.2, 0)) && sitter(level, v, null) == null) return v;
			}
		}
		return null;
	}
}
