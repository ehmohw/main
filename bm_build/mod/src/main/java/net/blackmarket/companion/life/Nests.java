package net.blackmarket.companion.life;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.Cushion;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 3.7o: SOMEWHERE SMALL TO SLEEP, AND SOMETHING LOUD TO WAKE UP TO. The owner: "for the animal followers/small followers (bender, henry, nia, the gems, donado, the frog, pearlman, 8-bit followers, golden doodle, the mimic, the cake, etc), allow them to recognize cushions and wool
 * slabs as beds to sleep on"; "ringing a bell can also wake them up". A nest's a cushion or a wool slab with room over it. Those with a life of their own (the roster) go to sleep on it as they'd go to bed (the task "sleep", with Live.nest set); the pack's other followers, who
 * haven't, sit down on it for the night (curl).
 */
final class Nests {
	private Nests() {}

	private static final Set<String> SMALL = Set.of("galax", "bender", "henry", "nia", "gem", "gdoodle", "pearl", "glitch", "kettle", "fishy", "gameboy", "patch");
	static boolean small(Life.S st) { return SMALL.contains(st.r.key); }
	static boolean small(Rooms.Live l) { return SMALL.contains(l.r.key) || !(Life.STATES.get(l.host) instanceof Life.S); }

	/** at: its block; top: right on it; on: the cushion, if it's one */
	record Nest(BlockPos at, Vec3 top, Cushion on) {}

	static Nest find(ServerLevel lv, Rooms.Live l) {
		if (l.scan == null || l.host == null || l.scan.cells.isEmpty()) return null;
		List<Nest> all = new ArrayList<>(); AABB box = null;
		for (BlockPos c : l.scan.cells) {
			box = box == null ? new AABB(c) : box.minmax(new AABB(c));
			for (BlockPos b : new BlockPos[] { c, c.below() }) if (slab(lv, b) && clear(lv, b) && all.stream().noneMatch(n -> n.at.equals(b))) all.add(new Nest(b.immutable(), new Vec3(b.getX() + 0.5, b.getY() + top(lv, b), b.getZ() + 0.5), null));
		}
		for (Cushion c : lv.getEntitiesOfClass(Cushion.class, box.inflate(0.3), x -> x.isAlive() && x.getPassengers().isEmpty())) all.add(new Nest(c.blockPosition(), new Vec3(c.getX(), c.getBoundingBox().maxY, c.getZ()), c));
		Nest best = null; double bd = 1e9;
		for (Nest n : all) {
			boolean used = false;
			for (Rooms.Live o : Rooms.LIVE.values()) used |= o != l && (o.nest != null && o.nest.distanceToSqr(n.top) < 0.5 || n.on != null && o.cushion == n.on);
			double d = n.top.distanceToSqr(l.host.position()) - (n.at.equals(l.ownBed) ? 1000 : 0);        // (its own, for choice)
			if (!used && d < bd) { bd = d; best = n; }
		}
		return best;
	}
	private static boolean slab(ServerLevel lv, BlockPos b) { return BuiltInRegistries.BLOCK.getKey(lv.getBlockState(b).getBlock()).getPath().endsWith("wool_slab"); }
	private static double top(ServerLevel lv, BlockPos b) { var c = lv.getBlockState(b).getCollisionShape(lv, b); return c.isEmpty() ? 0 : c.max(net.minecraft.core.Direction.Axis.Y); }
	private static boolean clear(ServerLevel lv, BlockPos b) { return lv.getBlockState(b.above()).getCollisionShape(lv, b.above()).isEmpty(); }
	/** is it still there? */
	static boolean there(ServerLevel lv, Rooms.Live l) {
		if (l.nest == null || l.at == null) return false;
		if (slab(lv, l.at) && clear(lv, l.at)) return true;
		for (Cushion c : lv.getEntitiesOfClass(Cushion.class, new AABB(l.nest, l.nest).inflate(0.7), x -> x.isAlive())) if (c.getPassengers().isEmpty() || c.getFirstPassenger() == l.host) return true;
		return false;
	}

	/** (Rooms.choose) off to its cushion or its slab */
	static boolean toBed(ServerLevel lv, Rooms.Live l, Life.S st, String task) {
		Nest n = small(l) ? find(lv, l) : null;
		if (n == null) return false;
		Vec3 to = Haunts.beside(lv, n.at, l.host.position());
		Rooms.task(l, st, task, n.at, to == null ? n.top : to, 200);
		l.nest = n.top;
		return true;
	}
	/** up on it, curled up */
	static void settle(Rooms.Live l, Life.S st) {
		l.ownBed = l.at; st.bedPos = l.at;
		st.f.teleportTo(l.nest.x, l.nest.y, l.nest.z);
		st.stage = 1;
		Life.lie(st, 2);
		st.nest = l.nest.y;
	}

	/** (Rooms.live, those with no life of their own) night: over to it (or up on a bed), and sat down on it till morning. True: that's what it's at */
	static boolean curl(ServerLevel lv, Rooms.Live l) {
		TamableAnimal f = l.host;
		if (!Town.abed(lv, l) || Life.now < l.awake) { rise(l); return false; }
		if (l.nest == null) {
			Nest n = find(lv, l);
			if (n == null) for (BlockPos b : l.scan.beds) { boolean used = lv.getBlockState(b).getValue(BedBlock.OCCUPIED); for (Rooms.Live o : Rooms.LIVE.values()) used |= o != l && b.equals(o.at); if (!used) { n = new Nest(b, new Vec3(b.getX() + 0.5, b.getY() + 0.5625, b.getZ() + 0.5), null); break; } }
			if (n == null) return false;
			l.nest = n.top; l.at = n.at; l.cushion = n.on; l.tries = 0;
		}
		if (l.cushion != null && !l.cushion.isAlive() || l.cushion == null && lv.getBlockState(l.at).isAir()) { rise(l); return true; }
		if (l.cushion != null && f.getVehicle() == l.cushion) return true;
		if (f.isPassenger()) return true;
		double far = f.position().distanceTo(l.nest);
		if (l.cushion == null && f.isInSittingPose() && far < 0.4) return true;
		if (far > 1.6 && ++l.tries < 14) { f.getNavigation().moveTo(l.nest.x, l.nest.y, l.nest.z, 0.75); return true; }
		f.getNavigation().stop();
		if (l.cushion != null) { if (!Cushions.mount(f, l.cushion)) { f.teleportTo(l.nest.x, l.nest.y, l.nest.z); l.cushion = null; } return true; }
		f.teleportTo(l.nest.x, l.nest.y, l.nest.z);
		f.setOrderedToSit(true); f.setInSittingPose(true);
		return true;
	}
	private static void rise(Rooms.Live l) {
		if (l.nest == null) return;
		l.nest = null; l.at = null; l.nextAct = Life.now + 40;
		l.host.setOrderedToSit(false); l.host.setInSittingPose(false);
		if (l.cushion != null) { Cushions.off(l.host); l.cushion = null; }
	}

	// ------------------------------------------------------------------------------------------------ a bell
	/** (BellMixin) somebody's rung one, or something has: whoever's asleep within hearing of it is up, one after another */
	public static void rang(ServerLevel lv, BlockPos b) {
		Vec3 at = Vec3.atCenterOf(b); int i = 0;
		for (Life.S st : List.copyOf(Life.STATES.values())) {
			if (st.lying == 0 || st.f.level() != lv || st.f.position().distanceTo(at) > 20 || st.f.entityTags().contains(Trance.TAG)) continue;
			Duo.later(6 + 7 * i++ + Rooms.rnd(6), () -> {
				if (st.lying == 0 || !st.f.isAlive()) return;
				for (Rooms.Live l : Rooms.LIVE.values()) if (l.host == st.f) { Rooms.stop(l); l.awake = Life.now + 2400; l.nextAct = Life.now + 200; }
				if (st.lying != 0) Life.end(st);
				st.noSleepUntil = Life.now + 2400;
				if (lv.getNearestPlayer(st.f, 14) instanceof ServerPlayer p) RoomDays.woken(p, st.f, st.r.key);
			});
		}
		for (Rooms.Live l : Rooms.LIVE.values()) if (l.nest != null && l.host != null && l.host.level() == lv && Life.STATES.get(l.host) == null && l.host.position().distanceTo(at) <= 20) { l.awake = Life.now + 2400; Duo.later(10 + Rooms.rnd(12), () -> { if (l.host != null) rise(l); }); }
	}
}
