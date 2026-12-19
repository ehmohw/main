package net.blackmarket.companion.life;

import net.blackmarket.companion.Followers;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 3.4m: A FOLLOWER WALKS IN. The owner: followers should "arrive a few blocks out, not on the player", and stop floating as
 * they run in. Without the mod, a called follower's host is summoned on you and held still while its model alone glides in
 * from six blocks off along a straight line at your height (life.py's arrive moment): over a drop it floats, through a wall
 * it passes. With the mod, the pack only marks the new host (bm.lfwalk, bm.lfw_<follower>) and leaves its AI on; here it is
 * set down on solid ground a few strides behind you - somewhere it fits, out of water, that can see you - its new parts
 * moved with it, facing you; and it runs in on its own legs (FollowerAI's follow), its body kept on it (body/Glue).
 *
 * A follower that doesn't walk (a bird, a fish, a floater - by the roster's kind), one the roster doesn't know, or a place
 * with no good spot: the pack's own entrance instead (life/<follower>/arrive run again, as the host, with bm.lfnowalk).
 * Tags only, cleared the same tick: nothing is saved; without the mod the pack never marks a host this way.
 */
public final class Arrivals {
	private Arrivals() {}

	static final Set<String> WALKERS = Set.of("biped", "quad", "robe", "serpent");
	static final double[] DIST = { 7.0, 6.0, 8.0, 5.0 };
	static final float[] TURN = { 0, 20, -20, 40, -40, 55, -55 };   // (3.4t: in front, where you see it - never behind you)
	static final boolean DEBUG = Boolean.getBoolean("bmcompanion.debug");

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(Arrivals::tick);
	}

	/**
	 * 3.4t: NOT SEEN UNTIL IT'S WHOLE. A called follower's new parts (the pack's display entities) were sent to players the moment
	 * the pack summoned them, on you, before the walk-in moved them and before Places had put them together: you saw a scatter of
	 * parts that then shot off to the spot. Now they aren't sent at all when summoned (ChunkMap.addEntity, ArrivalHoldMixin); a
	 * walk-in's are sent a tick later, at the spot, put together; any other pack display at the end of the tick it was made (or
	 * loaded), once the pack's functions and Places have set it where it belongs. (Tracking only:
	 * the entities are in the world all along, and nothing is saved.)
	 */
	static final java.util.Map<Entity, Integer> HELD = new java.util.IdentityHashMap<>();
	static boolean releasing;

	public static boolean hold(Entity e) {
		if (releasing || !(e instanceof Display) || !packPart(e)) return false;
		HELD.put(e, -1);
		return true;
	}

	/** one of the pack's displays (its parts are summoned with a bm. tag - the follower's arrival tag comes a line later) */
	static boolean packPart(Entity e) {
		for (String t : e.entityTags()) if (t.startsWith("bm.")) return true;
		return false;
	}

	static void release(java.util.function.Predicate<Entity> which) {
		var it = HELD.entrySet().iterator();
		List<Entity> go = new ArrayList<>();
		while (it.hasNext()) { var en = it.next(); if (which.test(en.getKey())) { go.add(en.getKey()); it.remove(); } }
		releasing = true;
		try {
			for (Entity e : go) if (!e.isRemoved() && e.level() instanceof ServerLevel l) l.getChunkSource().addEntity(e);
		} finally { releasing = false; }
	}

	/** walking in: until it reaches you (or 6 s), then its hello - its own voice, as its entrance had */
	record Walk(TamableAnimal f, Roster.F who, int until) {}
	static final List<Walk> WALKING = new ArrayList<>();

	static void tick(MinecraftServer s) {
		int now = s.getTickCount();
		release(e -> HELD.get(e) >= 0 && HELD.get(e) <= now);     // (last tick's walk-ins: put together where they stand now)
		for (ServerLevel level : s.getAllLevels()) {
			List<TamableAnimal> news = new ArrayList<>();
			for (ServerPlayer p : level.players())
				for (TamableAnimal f : level.getEntitiesOfClass(TamableAnimal.class, p.getBoundingBox().inflate(24), e -> e.entityTags().contains("bm.lfwalk")))
					if (!news.contains(f)) news.add(f);
			for (TamableAnimal f : news) arrive(s, level, f);
		}
		release(e -> HELD.get(e) < 0);                               // (new parts no walk-in took: shown as they are)
		WALKING.removeIf(wk -> {
			TamableAnimal f = wk.f();
			if (f.isRemoved()) return true;
			boolean there = f.getOwner() != null && f.getOwner().level() == f.level() && f.distanceToSqr(f.getOwner()) < 3.5 * 3.5;
			if (!there && s.getTickCount() < wk.until()) return false;
			hello(f, wk.who());
			return true;
		});
	}

	static void hello(TamableAnimal f, Roster.F who) {
		var v = who.j.getAsJsonObject("voice");
		if (v == null || !v.has("s")) return;
		var id = net.minecraft.resources.Identifier.tryParse(v.get("s").getAsString());
		if (id == null) return;
		float pitch = v.has("p") ? v.get("p").getAsFloat() : 1f;
		f.level().playSound(null, f.getX(), f.getY(), f.getZ(), net.minecraft.sounds.SoundEvent.createVariableRangeEvent(id),
			net.minecraft.sounds.SoundSource.NEUTRAL, 0.9f, pitch);
	}

	static void arrive(MinecraftServer s, ServerLevel level, TamableAnimal f) {
		f.removeTag("bm.lfwalk");
		String w = null;
		for (String t : f.entityTags()) if (t.startsWith("bm.lfw_")) w = t.substring(7);
		if (w == null) return;                                         // (not marked by the pack's arrive: leave it be)
		f.removeTag("bm.lfw_" + w);
		List<Display> parts = level.getEntitiesOfClass(Display.class, f.getBoundingBox().inflate(4), d -> d.entityTags().contains("bm.lfn"));
		Roster.F who = Roster.of(f);
		Vec3 spot = null;
		if (f.getOwner() instanceof ServerPlayer p && p.level() == level && who != null && WALKERS.contains(who.kind) && Followers.isPackFollower(f))
			spot = spot(level, f, p);
		if (spot == null) {                                            // (the pack's own entrance, as without the mod)
			f.addTag("bm.lfnowalk");
			float yaw = f.getOwner() instanceof ServerPlayer p ? p.getYRot() + 180 : f.getYRot();
			var src = s.createCommandSourceStack().withSuppressedOutput();
			s.getCommands().performPrefixedCommand(src, "execute as " + f.getStringUUID() + " at @s rotated " + yaw + " 0 run function bm:life/" + w + "/arrive");
			if (DEBUG) org.slf4j.LoggerFactory.getLogger("bmcompanion").info("arrive: {} - its own entrance (no walk-in)", w);
			return;
		}
		ServerPlayer p = (ServerPlayer) f.getOwner();
		Vec3 by = spot.subtract(f.position());
		float face = (float) (Mth.atan2(p.getZ() - spot.z, p.getX() - spot.x) * Mth.RAD_TO_DEG) - 90f;
		f.snapTo(spot.x, spot.y, spot.z, face, 0);
		f.setYHeadRot(face); f.setYBodyRot(face);
		f.getNavigation().stop();
		for (Display d : parts) {                                     // (its new parts with it - the pack places them on it from now)
			if (HELD.containsKey(d)) HELD.put(d, s.getTickCount() + 1);   // (kept from players a tick more: Places puts them together first)
			d.removeTag("bm.lfn");
			Vec3 to = d.position().add(by);
			d.snapTo(to.x, to.y, to.z, d.getYRot() + (face - p.getYRot() - 180), d.getXRot());
		}
		f.getNavigation().moveTo(p, 1.2);
		WALKING.add(new Walk(f, who, s.getTickCount() + 120));
		if (DEBUG) org.slf4j.LoggerFactory.getLogger("bmcompanion").info("arrive: {} walks in from {} blocks off", w, String.format("%.1f", spot.distanceTo(p.position())));
	}

	/** a spot in front of p, in its view, a few strides off, on solid ground, with room for f, out of water, that can see p - or
	 *  null (then the pack's own entrance plays) */
	static Vec3 spot(ServerLevel level, TamableAnimal f, ServerPlayer p) {
		float back = p.getYRot();                                     // (3.4t: the way p looks - it was behind p, out of sight)
		for (double dist : DIST) {
			for (float turn : TURN) {
				double a = Math.toRadians(back + turn);
				double x = p.getX() - Math.sin(a) * dist, z = p.getZ() + Math.cos(a) * dist;
				for (int dy = 2; dy >= -3; dy--) {
					BlockPos at = BlockPos.containing(x, p.getY() + dy, z), below = at.below();
					if (!level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) continue;
					Vec3 v = new Vec3(x, at.getY(), z);
					AABB box = f.getDimensions(f.getPose()).makeBoundingBox(v);
					if (!level.noCollision(f, box) || level.containsAnyLiquid(box)) continue;
					Vec3 eye = v.add(0, Math.min(1.0, f.getBbHeight() * 0.8), 0);
					if (level.clip(new ClipContext(eye, p.getEyePosition(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, f)).getType() != HitResult.Type.MISS) continue;
					return v;
				}
			}
		}
		return null;
	}
}
