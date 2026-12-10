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

	/** the kinds that sit (not the floaters, the fish or the serpent) */
	static boolean sits(Life.S st) {
		String k = st.r.kind;
		return !k.equals("float") && !k.equals("fish") && !k.equals("serpent");
	}

	/** the nearest free cushion within r of c: no one on it, none of the crew headed for it, room above it */
	static Cushion free(ServerLevel level, Vec3 c, double r, List<Life.S> crew) { return free(level, c, r, crew, false); }

	/** (told to sit: it may take one another follower is only walking to - that one finds it taken and gives up) */
	static Cushion free(ServerLevel level, Vec3 c, double r, List<Life.S> crew, boolean ordered) {
		Cushion best = null; double bd = r * r;
		for (Cushion cu : level.getEntitiesOfClass(Cushion.class, new AABB(c, c).inflate(r, 2, r))) {
			if (!cu.isAlive() || !cu.getPassengers().isEmpty()) continue;
			if (!ordered && crew.stream().anyMatch(o -> o.cushion == cu)) continue;
			var above = cu.blockPosition().above();
			if (!level.getBlockState(above).getCollisionShape(level, above).isEmpty()) continue;
			double d = cu.position().distanceToSqr(c);
			if (d < bd) { bd = d; best = cu; }
		}
		return best;
	}

	/** onto it, sitting */
	static boolean mount(TamableAnimal f, Cushion cu) {
		if (!cu.isAlive() || !cu.getPassengers().isEmpty() || f.isPassenger() || !f.startRiding(cu)) return false;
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
		if (st.cushion != null || !sits(st) || !(f.level() instanceof ServerLevel level)) return;
		Cushion cu = free(level, f.position(), 1.6, crew, true);
		if (cu != null) mount(f, cu);
	}
}
