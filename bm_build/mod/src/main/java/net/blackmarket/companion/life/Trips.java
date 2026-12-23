package net.blackmarket.companion.life;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * FROM ONE ROOM TO ANOTHER. The owner: "Followers just seem to jarringly and suddenly teleport to visit other's room, especially if they're a story above them." They had fourteen seconds to walk it, and then they were put in the middle of the room, whoever
 * was looking. Now they walk, however long it takes and however many stairs there are; and where there's no way on foot (a ladder, a shut iron door) they wait till nobody can see either end of it, and come in by the door, which you'll hear.
 * If somebody never looks away, they don't go.
 */
final class Trips {
	private Trips() {}

	private static final Identifier FAR = Identifier.fromNamespaceAndPath("bmcompanion", "trip");
	private static final class Trip { Rooms.Scan to; Vec3 spot, last; int since = Life.now, wait = -1, stuck, looked = -100; }
	private static final WeakHashMap<Rooms.Live, Trip> TRIPS = new WeakHashMap<>();

	/** (each second, till it isn't 0) on its way into that room: 1 it's in, -1 it's not going to be */
	static int on(ServerLevel lv, Rooms.Live l, Life.S st, Rooms.Scan to, boolean home) {
		TamableAnimal f = l.host;
		Trip t = TRIPS.get(l);
		if (t == null || t.to != to && !to.cells.contains(BlockPos.containing(t.spot))) {
			t = new Trip(); t.spot = to.stands.isEmpty() ? f.position() : Vec3.atBottomCenterOf(to.stands.get(Rooms.rnd(to.stands.size()))); t.last = f.position().add(9, 0, 0);
			TRIPS.put(l, t); far(f, true);
		}
		t.to = to;
		if (l.anchor != null) l.anchor.setPos(f.getX(), f.getY(), f.getZ());                             // (it follows its stand: that comes along with it)
		if (to.cells.contains(f.blockPosition()) || to.cells.contains(f.blockPosition().above())) { over(l, t); return 1; }
		if (f.isPassenger()) f.stopRiding();
		if (t.wait < 0) {
			if (Life.now - t.looked >= 60) {
				t.looked = Life.now;
				var way = f.getNavigation().createPath(BlockPos.containing(t.spot), 0);
				boolean moved = f.position().distanceToSqr(t.last) > 0.6 * 0.6;
				t.last = f.position();
				t.stuck = way != null && way.canReach() && moved ? 0 : t.stuck + 1;
			}
			if (t.stuck < 2 && Life.now - t.since < 2400) { if (st.moveTo == null || st.moveTo.distanceToSqr(t.spot) > 0.01) Life.go(st, t.spot, 0.5, 0.75); return 0; }
			t.wait = Life.now; st.moveTo = null; f.getNavigation().stop();
		}
		boolean gone = unseen(lv, f.position());
		Vec3 in = gone ? in(lv, to) : null;
		if (in == null && home && Life.now - t.wait > 1800) in = Rooms.spot(l);                       // (it can't stand about out there all night)
		if (in != null) {
			f.teleportTo(in.x, in.y, in.z);
			lv.playSound(null, BlockPos.containing(in), net.minecraft.sounds.SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace("block.wooden_door.close")), net.minecraft.sounds.SoundSource.NEUTRAL, 0.6f, 1f);
			over(l, t);
			return 1;
		}
		if (!home && Life.now - t.wait > 500) { over(l, t); return -1; }
		return 0;
	}

	/** (called home, sent for, or it's another day) no more of that */
	static void forget(Rooms.Live l) { Trip t = TRIPS.remove(l); if (t != null && l.host != null) far(l.host, false); }

	private static void over(Rooms.Live l, Trip t) {
		TRIPS.remove(l); far(l.host, false);
		if (l.anchor != null) l.anchor.setPos(t.spot.x, t.spot.y, t.spot.z);
	}

	/** (a way across a house is longer than a cat would look for) */
	private static void far(TamableAnimal f, boolean on) {
		var a = f.getAttribute(Attributes.FOLLOW_RANGE);
		if (a != null) { a.removeModifier(FAR); if (on) a.addTransientModifier(new AttributeModifier(FAR, 48, AttributeModifier.Operation.ADD_VALUE)); }
		f.getNavigation().setMaxVisitedNodesMultiplier(on ? 5 : 1);
	}

	/** just inside the door, and out of everybody's sight (null: there's nowhere, for now) */
	private static Vec3 in(ServerLevel lv, Rooms.Scan s) {
		Set<BlockPos> doors = new HashSet<>();
		for (BlockPos c : s.cells) { if (lv.getBlockState(c).getBlock() instanceof DoorBlock) doors.add(c); for (Direction d : Direction.Plane.HORIZONTAL) if (lv.getBlockState(c.relative(d)).getBlock() instanceof DoorBlock) doors.add(c.relative(d)); }
		List<BlockPos> by = new java.util.ArrayList<>(s.stands);
		by.sort(java.util.Comparator.comparingDouble(b -> doors.stream().mapToDouble(d -> d.distSqr(b)).min().orElse(0)));
		int n = 0;
		for (BlockPos b : by) { if (++n > 24) return null; if (unseen(lv, Vec3.atBottomCenterOf(b))) return Vec3.atBottomCenterOf(b); }
		return null;
	}

	/** nobody's looking that way, or there's a wall between */
	static boolean unseen(ServerLevel lv, Vec3 at) {
		for (ServerPlayer p : lv.players()) {
			Vec3 eye = p.getEyePosition();
			double d = eye.distanceTo(at);
			if (d > 64) continue;
			for (double y : new double[] { 0.3, 1.1, 1.8 }) {
				Vec3 a = at.add(0, y, 0), way = a.subtract(eye).normalize();
				if (d > 2 && way.dot(p.getLookAngle()) < 0.25) continue;
				if (lv.clip(new ClipContext(eye, a, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS) return false;
			}
		}
		return true;
	}
}
