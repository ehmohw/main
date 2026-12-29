package net.blackmarket.companion.life;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * 3.7x: DOORS AND GATES. The owner: "Allow followers at home to open fence gates so they can move around more freely. Same for doors. But also give players the ability to disable them opening doors/gates from their room UI."
 *   A closed fence gate's a way through to somebody at home (HeadroomMixin): they open it as they come to it, and shut it behind them. One you left open's left open.
 *   What's on the other side of a gate or a door (a pen, a yard with a fence round it, a hall, a cupboard) is somewhere they can go and have a look at, if it's shut in and it's nobody else's room. It isn't part of the room: nothing's put up there.
 *   Switched off (the frame's page): a shut door or gate is a wall to them. They still go calling, unseen (Trips).
 */
public final class Latch {
	private Latch() {}

	private record Gate(ServerLevel lv, BlockPos at, TamableAnimal by, int since) {}
	private static final List<Gate> OPEN = new ArrayList<>();
	static void stopping() { for (Gate g : OPEN) shut(g); OPEN.clear(); BEYOND.clear(); }

	private static Rooms.Live live(Mob m) { for (Rooms.Live l : Rooms.LIVE.values()) if (l.host == m) return l; return null; }
	/** (HeadroomMixin) 0: nothing to do with us; 1: it may go through that; -1: it may not */
	public static int through(Mob m, BlockState s) {
		boolean gate = s.getBlock() instanceof FenceGateBlock, door = s.getBlock() instanceof DoorBlock;
		if (!gate && !door || !m.entityTags().contains("bm.rmpet") || gate && s.getValue(FenceGateBlock.OPEN) || door && s.getValue(DoorBlock.OPEN)) return 0;
		Rooms.Live l = live(m);
		return l == null || l.h == null ? 0 : l.h.shutIn || stays(l) ? -1 : gate ? 1 : 0;
	}
	/** (GuardDoorMixin) nor is it to lay a hand on one */
	public static boolean kept(Mob m) { return m.entityTags().contains("bm.rmpet") && live(m) instanceof Rooms.Live l && l.h != null && (l.h.shutIn || stays(l)); }
	/** 5.0, the owner: "DND should now also lock a follower to their room and prevent them from going outside or visiting a venue": its sign's up, and it's in there (one that's still out has to get in) */
	static boolean stays(Rooms.Live l) { return !Quiet.why(l).isEmpty() && !l.homing && l.visiting == null && l.host != null && l.scan != null && (l.scan.cells.contains(l.host.blockPosition()) || l.scan.cells.contains(l.host.blockPosition().above())); }

	/** (Life, every tick) */
	static void tick() {
		for (Rooms.Live l : Rooms.LIVE.values()) {
			if (l.host == null || !l.host.isAlive() || l.h == null || l.h.shutIn || !(l.host.level() instanceof ServerLevel lv)) continue;
			Path p = l.host.getNavigation().getPath();
			if (p == null || p.isDone()) continue;
			for (int i = Math.max(0, p.getNextNodeIndex() - 1); i < Math.min(p.getNodeCount(), p.getNextNodeIndex() + 2); i++) {
				BlockPos b = p.getNodePos(i); BlockState s = lv.getBlockState(b);
				if (!(s.getBlock() instanceof FenceGateBlock) || s.getValue(FenceGateBlock.OPEN) || Vec3.atBottomCenterOf(b).distanceTo(l.host.position()) > 1.7) continue;
				Direction f = s.getValue(FenceGateBlock.FACING); Vec3 to = Vec3.atCenterOf(b).subtract(l.host.position());
				if (f.getStepX() * to.x + f.getStepZ() * to.z < 0) f = f.getOpposite();                                    // (away from it, not into its face)
				lv.setBlock(b, s.setValue(FenceGateBlock.OPEN, true).setValue(FenceGateBlock.FACING, f), 10);
				sound(lv, b, "open"); OPEN.add(new Gate(lv, b.immutable(), l.host, Life.now)); Life.gesture(l.host, "point", 14, -1);
			}
		}
		if (Life.now % 5 == 0) OPEN.removeIf(g -> {
			BlockState s = g.lv.isLoaded(g.at) ? g.lv.getBlockState(g.at) : null;
			if (s == null || !(s.getBlock() instanceof FenceGateBlock) || !s.getValue(FenceGateBlock.OPEN)) return true;
			if (Life.now - g.since < 15 || !g.by.isRemoved() && Life.now - g.since < 100 && g.by.position().distanceTo(Vec3.atBottomCenterOf(g.at)) < 1.5) return false;
			if (!g.lv.getEntitiesOfClass(LivingEntity.class, new AABB(g.at).inflate(0.1), e -> !(e instanceof net.minecraft.world.entity.decoration.ArmorStand)).isEmpty()) return false;
			shut(g); return true;
		});
	}
	private static void shut(Gate g) {
		if (!g.lv.isLoaded(g.at) || !(g.lv.getBlockState(g.at) instanceof BlockState s) || !(s.getBlock() instanceof FenceGateBlock) || !s.getValue(FenceGateBlock.OPEN) || s.getValue(FenceGateBlock.POWERED)) return;
		g.lv.setBlock(g.at, s.setValue(FenceGateBlock.OPEN, false), 10); sound(g.lv, g.at, "close");
	}
	private static void sound(ServerLevel lv, BlockPos b, String what) { lv.playSound(null, b, net.minecraft.sounds.SoundEvent.createVariableRangeEvent(net.minecraft.resources.Identifier.withDefaultNamespace("block.fence_gate." + what)), net.minecraft.sounds.SoundSource.BLOCKS, 0.8f, 1); }

	// ---------------------------------------------------------------- what's on the other side
	private record Yard(Rooms.Scan of, Set<BlockPos> cells, List<BlockPos> stands) {}
	private static final Map<Rooms.Live, Yard> BEYOND = new WeakHashMap<>();
	private static Yard yard(Rooms.Live l) {
		Yard y = BEYOND.get(l);
		if (y != null && y.of == l.scan) return y;
		Set<BlockPos> all = new HashSet<>(); List<BlockPos> stands = new ArrayList<>();
		if (l.host != null && l.host.level() instanceof ServerLevel lv && !l.h.shutIn) for (BlockPos c : l.scan.stands) for (Direction d : Direction.Plane.HORIZONTAL) {
			BlockPos g = c.relative(d), on = g.relative(d); var k = lv.getBlockState(g).getBlock();
			if (!(k instanceof FenceGateBlock) && !(k instanceof DoorBlock door && door.type().canOpenByHand()) || l.scan.cells.contains(on) || all.contains(on)) continue;
			Set<BlockPos> in = ground(lv, on, l);
			if (in != null) { all.add(g); for (BlockPos b : in) { all.add(b); all.add(b.above()); stands.add(b); } }
		}
		y = new Yard(l.scan, all, stands); BEYOND.put(l, y);
		return y;
	}
	/** the floor of it, up and down a step at a time: null, if it goes on and on (it's the open air), or it's somebody's */
	private static Set<BlockPos> ground(ServerLevel lv, BlockPos from, Rooms.Live l) {
		Set<BlockPos> in = new HashSet<>(); ArrayDeque<BlockPos> q = new ArrayDeque<>();
		if (!stand(lv, from)) return null;
		q.add(from); in.add(from);
		while (!q.isEmpty()) {
			BlockPos c = q.poll();
			for (Direction d : Direction.Plane.HORIZONTAL) for (int y : new int[] { 0, 1, -1 }) {
				BlockPos n = c.relative(d).above(y);
				if (l.scan.cells.contains(n) || !stand(lv, n)) continue;
				if (in.add(n)) q.add(n);
				if (in.size() > 220) return null;
				break;
			}
		}
		for (Rooms.Live o : Rooms.LIVE.values()) if (o != l && o.scan != null && o.r.dim.equals(l.r.dim) && o.scan.stands.stream().anyMatch(in::contains)) return null;
		return in;
	}
	private static boolean stand(ServerLevel lv, BlockPos b) {
		if (!lv.isLoaded(b) || Rooms.wall(lv, b, lv.getBlockState(b)) || Rooms.wall(lv, b.above(), lv.getBlockState(b.above())) || !lv.getFluidState(b).isEmpty()) return false;
		return lv.getBlockState(b).getCollisionShape(lv, b).isEmpty() && lv.getBlockState(b.below()).isFaceSturdy(lv, b.below(), Direction.UP);
	}
	/** (Rooms) it's in there: that's not astray */
	static boolean in(Rooms.Live l, BlockPos b) { if (l.h == null || l.h.shutIn || !Quiet.why(l).isEmpty() || l.scan == null) return false; Yard y = yard(l); return y.cells.contains(b) || y.cells.contains(b.above()) || lv(l) instanceof ServerLevel w && (w.getBlockState(b).getBlock() instanceof FenceGateBlock || w.getBlockState(b).getBlock() instanceof DoorBlock); }
	private static ServerLevel lv(Rooms.Live l) { return l.host != null && l.host.level() instanceof ServerLevel w ? w : null; }
	/** (Rooms.wander) somewhere in there to stroll to, now and then; null: not this time */
	static Vec3 out(Rooms.Live l) {
		if (l.h == null || l.h.shutIn || !Quiet.why(l).isEmpty() || l.scan == null || l.visiting != null || !Life.chance(0.35)) return null;
		Yard y = yard(l); return y.stands.isEmpty() ? null : Vec3.atBottomCenterOf(y.stands.get(Rooms.rnd(y.stands.size())));
	}
}
