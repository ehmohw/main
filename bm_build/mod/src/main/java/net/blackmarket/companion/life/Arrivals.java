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
 * 3.4m-3.4u: A FOLLOWER ARRIVES WHERE YOU SEE IT. Without the mod, a called follower's host is summoned where the pack puts it and
 * its own entrance plays there (life.py's arrive moment, with its poses, sounds and burst of particles). With the mod, the pack
 * only marks the new host (bm.lfwalk, bm.lfw_<follower>); here a follower that walks is set down ONCE, before anyone has seen it,
 * on solid ground in front of you (where the pack put it, when that's a good spot), facing you - its new parts with it - and then
 * its own entrance plays there (life/<follower>/arrive run again, as the host, with bm.lfnowalk).
 *
 * 3.4u, the owner: "when i summon them, they briefly appear in front of me and then teleport further away to play the
 * animation ... Followers used to summon/despawn in a beautiful/menacing explosion of matching particles ... i feel we could've
 * combined them for something awesome". 3.4m's walk-in (moved off, then running in on its own legs) dropped the entrance and its
 * particles, and its host was seen for a moment where it was summoned. Now there's no walk-in: the follower's own entrance, at
 * the one spot, and nothing of it (host or parts) is sent to players until the entrance has placed it.
 *
 * Tags only, cleared the same tick: nothing is saved; without the mod the pack never marks a host this way.
 */
public final class Arrivals {
	private Arrivals() {}

	static final Set<String> WALKERS = Set.of("biped", "quad", "robe", "serpent");
	static final double[] DIST = { 4.0, 5.0, 3.0, 6.0 };          // (3.4u: near enough to see the entrance well, not on top of you)
	static final float[] TURN = { 0, 24, -24, 48, -48, 72, -72, 95, -95 };   // (3.5h: wider fan so multiple summoned followers don't stack)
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
		// (3.4u: and the pack's new mobs - a follower's host, before its invisibility is on, was seen as a plain wolf for a frame)
		if (releasing || !(e instanceof Display || e instanceof net.minecraft.world.entity.Mob) || !packPart(e)) return false;
		HELD.put(e, -1);
		return true;
	}

	/** one of the pack's displays (its parts are summoned with a bm. tag - the follower's arrival tag comes a line later) */
	static boolean packPart(Entity e) {
		for (String t : e.entityTags()) if (t.startsWith("bm.")) return true;
		return false;
	}

	private static int told;
	private static void said(String what, Entity e, RuntimeException x) {
		if (told++ < 20) net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: {} {} {}", e.getType().getDescriptionId(), e.entityTags(), what, x);
	}

	/** (from ArrivalHoldMixin: the game lets go of it - gone, or out of anyone's sight - before it was ever shown) */
	public static void letGo(Entity e) { if (!releasing) HELD.remove(e); }

	static void release(java.util.function.Predicate<Entity> which) {
		var it = HELD.entrySet().iterator();
		List<Entity> go = new ArrayList<>();
		while (it.hasNext()) { var en = it.next(); if (which.test(en.getKey())) { go.add(en.getKey()); it.remove(); } }
		releasing = true;
		try {
			for (Entity e : go) if (!e.isRemoved() && e.level() instanceof ServerLevel l) {
				if (e instanceof TamableAnimal && Followers.isPackFollower(e)) e.setInvisible(true);      // (3.5t: before it's first sent, not a tick after)
				// (3.6z: the owner's server "exited unexpectedly with code 0": the game had begun showing this one already, and says so with an exception that ends the server. Asked first now; and nothing
				//  that goes wrong with showing one is worth the server)
				if (((net.blackmarket.companion.mixin.ChunkMapAccess) l.getChunkSource().chunkMap).bm$tracked().containsKey(e.getId())) { said("was shown already", e, null); continue; }
				try { l.getChunkSource().addEntity(e); } catch (RuntimeException x) { said("couldn't be shown", e, x); }
			}
		} finally { releasing = false; }
	}

	static void tick(MinecraftServer s) {
		int now = s.getTickCount();
		release(e -> HELD.get(e) >= 0 && HELD.get(e) <= now);     // (last tick's walk-ins: put together where they stand now)
		for (ServerLevel level : s.getAllLevels()) {
			List<TamableAnimal> news = new ArrayList<>();
			for (ServerPlayer p : level.players())
				for (TamableAnimal f : level.getEntitiesOfClass(TamableAnimal.class, p.getBoundingBox().inflate(24), e -> e.entityTags().contains("bm.lfwalk")))
					if (!news.contains(f)) news.add(f);
			for (TamableAnimal f : news) arrive(s, level, f);
			// (3.7j: those with no entrance of their own, the same)
			for (ServerPlayer p : level.players()) for (TamableAnimal f : net.blackmarket.companion.body.Crew.mine(p, 24)) if (f.tickCount < 3 && HELD.containsKey(f) && HELD.get(f) < 0) Handover.take(level, f);
		}
		Handover.tick();
		release(e -> HELD.get(e) < 0);                               // (new parts no arrival took: shown as they are)
	}

	static void arrive(MinecraftServer s, ServerLevel level, TamableAnimal f) {
		f.removeTag("bm.lfwalk");
		String w = null;
		for (String t : f.entityTags()) if (t.startsWith("bm.lfw_")) w = t.substring(7);
		if (w == null) return;                                         // (not marked by the pack's arrive: leave it be)
		f.removeTag("bm.lfw_" + w);
		if (Handover.take(level, f)) { stand(level, f); return; }
		// At-home followers only: skip the dramatic arrival animation/particles/sounds on login or chunk load (field summons never have these tags)
		if (f.entityTags().contains("bm.rmsilent") || f.entityTags().contains(Rooms.PET)) {
			f.removeTag("bm.rmsilent");
			stand(level, f);
			return;
		}
		// (3.5m: include non-Display rigged bodies like Wilfrey's WitherSkeleton bm.wil_body carrying bm.lfn!)
		List<Entity> parts = level.getEntities(f, f.getBoundingBox().inflate(4), d -> d.entityTags().contains("bm.lfn"));
		Roster.F who = Roster.of(f);
		ServerPlayer p = f.getOwner() instanceof ServerPlayer o && o.level() == level ? o : null;
		Vec3 spot = null;
		if (p != null && who != null && Followers.isPackFollower(f) && (WALKERS.contains(who.kind) || crowded(level, f, f.position())))
			spot = good(level, f, p, f.position()) ? f.position() : spot(level, f, p);
		float face = p == null ? f.getYRot() : (float) (Mth.atan2(p.getZ() - (spot == null ? f.getZ() : spot.z), p.getX() - (spot == null ? f.getX() : spot.x)) * Mth.RAD_TO_DEG) - 90f;
		if (spot != null && spot.distanceToSqr(f.position()) > 1e-4) {  // (set down there before anyone has seen it, its new parts with it)
			Vec3 by = spot.subtract(f.position());
			f.snapTo(spot.x, spot.y, spot.z, face, 0);
			f.setYHeadRot(face); f.setYBodyRot(face);
			for (Entity d : parts) {
				if (d.isPassenger()) continue;
				Vec3 to = d.position().add(by);
				d.snapTo(to.x, to.y, to.z, d instanceof Display ? d.getYRot() : face, d instanceof Display ? d.getXRot() : 0);
			}
		}
		f.getNavigation().stop();
		int at = s.getTickCount() + 1;
		List<Entity> extra = new ArrayList<>();
		if (p != null && who != null) {
			String owner = p.getUUID().toString();
			HomeWear.fresh(level, parts, f, owner, who.key);
			if (who.key.equals("ava")) Footwear.casual(parts, Footwear.casual(owner, f));   // [feet]
			if (Barefoot.wearer(who.key) || who.key.equals("keeper")) Footwear.fresh(parts, owner, who.key, f);   // [feet] all swappable-shoe followers!
			Eyewear.now(f, owner);
			extra.addAll(Accessories.now(f, owner, parts));
			extra.addAll(net.blackmarket.companion.body.Regalia.now(f));
		}
		// (kept from players until the entrance's first tick has placed them: the moment's anchor counts from -1, placing at 0)
		if (HELD.containsKey(f)) HELD.put(f, at);                       // (only what's still held: sending one twice would throw)
		for (Entity d : parts) if (HELD.containsKey(d)) HELD.put(d, at);
		for (Entity d : extra) show(d, at);
		f.addTag("bm.lfnowalk");
		var src = s.createCommandSourceStack().withSuppressedOutput();
		s.getCommands().performPrefixedCommand(src, "execute as " + f.getStringUUID() + " at @s rotated " + face + " 0 run function bm:life/" + w + "/arrive");
		if (DEBUG) org.slf4j.LoggerFactory.getLogger("bmcompanion").info("arrive: {} - its entrance{}", w, spot == null ? " where the pack put it" : String.format(" %.1f blocks out", spot.distanceTo(p.position())));
	}

	/** (Handover) shown at that tick, not before */
	static void show(Entity e, int at) { if (HELD.containsKey(e)) HELD.put(e, at); }

	/** no entrance: its parts are its own from the start */
	private static void stand(ServerLevel level, TamableAnimal f) {
		int at = level.getServer().getTickCount() + 1;
		show(f, at);
		for (Entity d : level.getEntities(f, f.getBoundingBox().inflate(4), d -> d.entityTags().contains("bm.lfn"))) { d.removeTag("bm.lfn"); show(d, at); }
	}

	/** is v a good place for f to arrive: in front of p (within 60 degrees of where p looks), 2-9 blocks off, standing on solid
	 *  ground, with room for f, out of water, able to see p */
	static boolean good(ServerLevel level, TamableAnimal f, ServerPlayer p, Vec3 v) {
		double dx = v.x - p.getX(), dz = v.z - p.getZ(), d = Math.hypot(dx, dz);
		if (d < 2 || d > 9 || Math.abs(v.y - p.getY()) > 3) return false;
		float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90f;
		if (Math.abs(Mth.wrapDegrees(yaw - p.getYRot())) > 60) return false;
		BlockPos below = BlockPos.containing(v.x, v.y - 0.01, v.z);
		if (Math.abs(v.y - Math.floor(v.y)) > 0.01 && Math.abs(v.y - (below.getY() + 1)) > 0.01) return false;
		if (!level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) return false;
		return fits(level, f, p, v);
	}

	/** is another pack follower already standing right here? */
	static boolean crowded(ServerLevel level, TamableAnimal f, Vec3 v) {
		AABB near = new AABB(v.x - 1.8, v.y - 2.0, v.z - 1.8, v.x + 1.8, v.y + 2.0, v.z + 1.8);
		for (TamableAnimal o : level.getEntitiesOfClass(TamableAnimal.class, near, e -> e != f && e.isAlive() && Followers.isPackFollower(e))) {
			double dx = o.getX() - v.x, dz = o.getZ() - v.z;
			if (dx * dx + dz * dz < 1.8 * 1.8) return true;
		}
		return false;
	}

	static boolean fits(ServerLevel level, TamableAnimal f, ServerPlayer p, Vec3 v) {
		AABB box = f.getDimensions(f.getPose()).makeBoundingBox(v);
		if (!level.noCollision(f, box) || level.containsAnyLiquid(box)) return false;
		if (crowded(level, f, v)) return false;
		Vec3 eye = v.add(0, Math.min(1.0, f.getBbHeight() * 0.8), 0);
		return level.clip(new ClipContext(eye, p.getEyePosition(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, f)).getType() == HitResult.Type.MISS;
	}

	/** a spot in front of p, in its view, a few strides off, on solid ground, with room for f, out of water, that can see p - or
	 *  null (then its entrance plays where the pack put it) */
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
					if (fits(level, f, p, v)) return v;
				}
			}
		}
		return null;
	}
}
