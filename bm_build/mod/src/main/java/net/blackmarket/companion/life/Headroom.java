package net.blackmarket.companion.life;

import net.blackmarket.companion.Followers;
import net.blackmarket.companion.body.Bodies;
import net.blackmarket.companion.mixin.DisplayAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * NO MORE HEADS THROUGH TRAPDOORS. The owner: "Emma and other followers can fit into 1x1 block gaps (see image of her clipping thru a trap door). Can we fix that?" What walks is a cat, or a wolf, under the model, so the game took them anywhere a cat
 * goes. How tall each really is is measured off its own parts, standing; and there has to be that much room (never more than a player needs) over anywhere it paths through (HeadroomMixin), is teleported to, or goes the last steps to (Life.Walk).
 * The little ones, and those on four legs, go where they always did. One that's ended up somewhere too low is put out of it.
 */
public final class Headroom {
	private Headroom() {}

	private static final float MOST = 1.8f;
	private static final Map<String, Float> TALL = new HashMap<>();
	private static final Map<TamableAnimal, Integer> LOW = new WeakHashMap<>();

	private static String kind(Entity e) { for (String t : e.entityTags()) if (t.startsWith("bm.") && t.endsWith("pet") && !t.equals("bm.ffpet") && !t.equals("bm.rmpet")) return t; return null; }

	/** how much room it wants over its feet (0: as much as its host; it's not been measured yet, or it isn't one of ours) */
	public static float of(Entity e) {
		if (!(e instanceof TamableAnimal f)) return 0;
		String k = kind(f);
		return k == null ? 0 : TALL.getOrDefault(k, 0f);
	}

	/** too low for something h high, standing in that block? (Doors and gates don't count: they open) */
	public static boolean low(BlockGetter level, int x, int y, int z, float h) {
		if (h <= 1) return false;
		// (the owner's picture: Queen Pearl on a jukebox, with a trapdoor through her waist. It hung in the block her feet were in: only the one over it was ever looked at)
		BlockPos in = new BlockPos(x, y, z); BlockState o = level.getBlockState(in);
		if (!o.isAir() && !(o.getBlock() instanceof DoorBlock) && !(o.getBlock() instanceof FenceGateBlock)) for (AABB a : o.getCollisionShape(level, in).toAabbs()) if (a.minY > 0.25 && a.maxX > 0.2 && a.minX < 0.8 && a.maxZ > 0.2 && a.minZ < 0.8) return true;
		BlockPos b = in.above();
		BlockState s = level.getBlockState(b);
		if (s.isAir() || s.getBlock() instanceof DoorBlock || s.getBlock() instanceof FenceGateBlock) return false;
		for (AABB a : s.getCollisionShape(level, b).toAabbs()) if (a.minY < h - 1 && a.maxX > 0.3 && a.minX < 0.7 && a.maxZ > 0.3 && a.minZ < 0.7) return true;
		return false;
	}
	/** is there a trapdoor stood across the way from here to there? (Open, it's a panel at one side of its block; shut, a mat to walk over, or a shelf at your middle) */
	public static boolean panel(BlockGetter level, int x, int y, int z, int tx, int ty, int tz) {
		if (Math.abs(tx - x) > 1 || Math.abs(tz - z) > 1) return false;
		int top = Math.max(y, ty); java.util.List<AABB> in = null; BlockPos.MutableBlockPos b = new BlockPos.MutableBlockPos();
		for (int i = Math.min(x, tx); i <= Math.max(x, tx); i++) for (int k = Math.min(z, tz); k <= Math.max(z, tz); k++) for (int j = Math.min(y, ty); j <= top + 1; j++) {
			BlockState s = level.getBlockState(b.set(i, j, k));
			if (!(s.getBlock() instanceof net.minecraft.world.level.block.TrapDoorBlock)) continue;
			if (in == null) in = new java.util.ArrayList<>();
			for (AABB a : s.getCollisionShape(level, b).toAabbs()) in.add(a.move(i, j, k));
		}
		if (in == null) return false;
		for (int q = 1; q < 8; q++) {
			double u = q / 8.0, px = x + 0.5 + (tx - x) * u, pz = z + 0.5 + (tz - z) * u;
			AABB me = new AABB(px - 0.24, top + 0.3, pz - 0.24, px + 0.24, top + 0.95, pz + 0.24);
			for (AABB a : in) if (a.intersects(me)) return true;
		}
		return false;
	}
	static boolean low(TamableAnimal f, Vec3 at) { BlockPos b = BlockPos.containing(at.x, at.y + 0.1, at.z); return low(f.level(), b.getX(), b.getY(), b.getZ(), of(f)); }

	/** nothing in the way of its head, straight from here to there? */
	static boolean way(TamableAnimal f, Vec3 to) {
		if (of(f) <= 1) return true;
		Vec3 a = f.position();
		int n = (int) Math.ceil(a.distanceTo(to) / 0.4);
		for (int i = 1; i <= n; i++) if (low(f, a.lerp(to, i / (double) n))) return false;
		return true;
	}

	/** (Life, every second) */
	static void tick() {
		for (Bodies.Body b : Bodies.all()) {
			if (!(b.host instanceof TamableAnimal f) || !f.isAlive() || !Followers.isPackFollower(f)) continue;
			String k = kind(f);
			if (k == null) continue;
			Life.S st = Life.STATES.get(f);
			if (!TALL.containsKey(k)) { measure(f, b, st, k); continue; }
			if (of(f) <= 1 || f.isPassenger() || f.isInSittingPose() || !f.onGround() || st != null && (st.lying != 0 || Life.busy(st) || st.cushion != null || !st.sat.isEmpty() && Life.now < st.satEnds) || !low(f, f.position())) { LOW.remove(f); continue; }
			int n = LOW.merge(f, 1, Integer::sum);
			if (n < 3) continue;
			Vec3 to = out(f);
			if (to != null && n >= 3) { f.teleportTo(to.x, to.y, to.z); f.getNavigation().stop(); LOW.remove(f); }
		}
	}

	private static void measure(TamableAnimal f, Bodies.Body b, Life.S st, String k) {
		if (b.parts.size() < 2 || f.isPassenger() || f.isInSittingPose() || !f.onGround() || Life.hovering(f) || f.tickCount < 60 || st != null && (st.lying != 0 || Life.now < st.gestureEnds)) return;
		double top = 0;
		for (Display d : b.parts) {
			if (d.isRemoved() || !(d instanceof Display.ItemDisplay) || d.entityTags().stream().noneMatch(t -> t.endsWith("_head"))) continue;
			top = Math.max(top, d.getY() + DisplayAccess.bm$transformation(d.getEntityData()).translation().y() - f.getY());
		}
		net.blackmarket.companion.BMCompanion.LOG.debug("Black Market: {} stands {} to the chin", k, top);
		if (top <= 0) return;
		TALL.put(k, top < 0.85 ? 0f : MOST);                                                   // (a head that's hung that high has more on top of it: there's none of them between a block and a player)
	}

	/** the nearest place it does fit */
	private static Vec3 out(TamableAnimal f) {
		BlockPos c = f.blockPosition(), best = null; double bd = 1e9;
		for (BlockPos q : BlockPos.betweenClosed(c.offset(-3, -2, -3), c.offset(3, 2, 3))) {
			double d = q.distSqr(c) + (q.getY() > c.getY() ? 2 : 0);
			if (d >= bd || !f.level().getBlockState(q).getCollisionShape(f.level(), q).isEmpty() || !f.level().getFluidState(q).isEmpty() || !f.level().getBlockState(q.below()).isFaceSturdy(f.level(), q.below(), Direction.UP)
				|| low(f.level(), q.getX(), q.getY(), q.getZ(), of(f)) || !seen(f, q)) continue;
			bd = d; best = q.immutable();
		}
		return best == null ? null : Vec3.atBottomCenterOf(best);
	}
	/** (never through a wall) */
	private static boolean seen(TamableAnimal f, BlockPos q) {
		return f.level().clip(new net.minecraft.world.level.ClipContext(f.position().add(0, 0.4, 0), Vec3.atBottomCenterOf(q).add(0, 0.4, 0), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, f)).getType() == net.minecraft.world.phys.HitResult.Type.MISS;
	}
}
