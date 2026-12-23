package net.blackmarket.companion.life;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.level.block.BannerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/**
 * [feet] BEACH TOWELS. A carpet on the sand's a towel (any of one color, side by side, are one towel: a big one), and whoever's taking their shoes off (Barefoot) will have one if there's one free: their favorite color first
 * (shoes.txt, sh.likes), and next to a friend. A banner stood by one's a parasol: that one's Celi's, who can't bear the heat. Nothing's placed, or moved: they're your carpets.
 */
final class Towels {
	private Towels() {}

	/** a towel: where its middle is, or the end to sit at; which way its legs go; its color; in the shade */
	record Towel(BlockPos id, Vec3 at, float yaw, String color, boolean shade) {}
	private static final Map<TamableAnimal, Towel> TAKEN = new WeakHashMap<>();
	private static final Map<UUID, List<Towel>> SEEN = new HashMap<>();
	private static final Map<UUID, Integer> WHEN = new HashMap<>();
	private static final Map<String, Set<String>> FRIENDS = Map.of("emma", Set.of("ava", "pearlq", "celi"), "ava", Set.of("emma", "pearlq"), "pearlq", Set.of("ava", "emma"), "celi", Set.of("emma"), "keeper", Set.of("ava", "emma"));

	static void stopping() { TAKEN.clear(); SEEN.clear(); WHEN.clear(); }

	/** the one it's on (null: only sand) */
	static Towel at(TamableAnimal f) { Towel t = TAKEN.get(f); return t != null && f.level() instanceof ServerLevel && Barefoot.there(f, t.at) ? t : null; }

	/** (Outdoors.shore) one for st: where to go, or null (none, or none free) */
	static Vec3 pick(ServerLevel level, ServerPlayer p, List<Life.S> crew, Life.S st) {
		TAKEN.remove(st.f);
		if (RoomShoes.disabled() || !Barefoot.goes(st.r.key)) return null;
		if (Life.now - WHEN.getOrDefault(p.getUUID(), -1000) > 100) { WHEN.put(p.getUUID(), Life.now); SEEN.put(p.getUUID(), find(level, p.blockPosition())); }
		List<Towel> all = SEEN.getOrDefault(p.getUUID(), List.of());
		if (all.isEmpty()) return null;
		TAKEN.keySet().removeIf(f -> f.isRemoved() || !Barefoot.off(f) && !(Life.STATES.get(f) instanceof Life.S o && o.act.equals("shore")));
		Set<BlockPos> had = new HashSet<>();
		for (Towel t : TAKEN.values()) had.add(t.id);
		boolean celi = false;
		for (Life.S o : crew) celi |= o != st && o.r.key.equals("celi") && !TAKEN.containsKey(o.f) && Barefoot.wants(o);
		List<String> likes = Barefoot.words(st.r.key, "sh.likes");
		Towel best = null; double bs = -1e9;
		for (Towel t : all) {
			if (had.contains(t.id)) continue;
			double v = -0.1 * t.at.distanceTo(p.position());
			for (int i = 0; i < likes.size(); i++) if (likes.get(i).trim().equals(t.color)) v += 4 - i;
			if (t.shade) v += st.r.key.equals("celi") ? 20 : celi ? -20 : 0.5;
			for (var e : TAKEN.entrySet()) if (e.getValue().at.distanceTo(t.at) < 3.3 && Life.STATES.get(e.getKey()) instanceof Life.S o && FRIENDS.getOrDefault(st.r.key, Set.of()).contains(o.r.key)) v += 3;
			if (TAKEN.isEmpty()) for (Towel o : all) if (o != t && o.at.distanceTo(t.at) < 3.3) v += 0.8;                  // (the first one down leaves room for company)
			if (v > bs) { bs = v; best = t; }
		}
		if (best == null) return null;
		TAKEN.put(st.f, best);
		return best.at;
	}

	private static List<Towel> find(ServerLevel level, BlockPos c) {
		List<Towel> out = new ArrayList<>();
		Set<BlockPos> done = new HashSet<>();
		for (BlockPos q : BlockPos.betweenClosed(c.offset(-13, -3, -13), c.offset(13, 3, 13))) {
			if (out.size() >= 16) break;
			if (!towel(level, q) || !done.add(q.immutable())) continue;
			var kind = level.getBlockState(q).getBlock();
			List<BlockPos> all = new ArrayList<>(List.of(q.immutable()));
			for (int i = 0; i < all.size() && all.size() < 12; i++) for (Direction d : Direction.Plane.HORIZONTAL) { BlockPos n = all.get(i).relative(d); if (level.getBlockState(n).is(kind) && towel(level, n) && done.add(n)) all.add(n); }
			int x0 = 1 << 30, x1 = -x0, z0 = x0, z1 = -x0;
			for (BlockPos b : all) { x0 = Math.min(x0, b.getX()); x1 = Math.max(x1, b.getX()); z0 = Math.min(z0, b.getZ()); z1 = Math.max(z1, b.getZ()); }
			int lx = x1 - x0 + 1, lz = z1 - z0 + 1;
			if (lx * lz != all.size()) { x0 = x1 = q.getX(); z0 = z1 = q.getZ(); lx = lz = 1; }                    // (an odd shape: they'll have the one corner of it)
			Vec3 mid = new Vec3(x0 + lx / 2.0, q.getY() + 0.0625, z0 + lz / 2.0), sea = sea(level, q);
			// (along it, if it's longer one way; and whichever end looks at the water)
			Vec3 way = lx > lz ? new Vec3(sea.x < 0 ? -1 : 1, 0, 0) : lz > lx ? new Vec3(0, 0, sea.z < 0 ? -1 : 1) : Math.abs(sea.x) > Math.abs(sea.z) ? new Vec3(Math.signum(sea.x), 0, 0) : new Vec3(0, 0, sea.z < 0 ? -1 : 1);
			Vec3 at = mid.subtract(way.scale(Math.min(0.9, (Math.max(lx, lz) - 1) * 0.45)));
			boolean shade = false;
			for (BlockPos b : BlockPos.betweenClosed(x0 - 1, q.getY(), z0 - 1, x1 + 1, q.getY() + 1, z1 + 1)) shade |= level.getBlockState(b).getBlock() instanceof BannerBlock;
			out.add(new Towel(q.immutable(), at, (float) Math.toDegrees(Math.atan2(-way.x, way.z)), BuiltInRegistries.BLOCK.getKey(kind).getPath().replace("_carpet", ""), shade));
		}
		return out;
	}
	private static boolean towel(ServerLevel level, BlockPos b) {
		BlockState s = level.getBlockState(b);
		return s.is(BlockTags.WOOL_CARPETS) && level.getBlockState(b.below()).is(BlockTags.SAND) && level.getBlockState(b.above()).getCollisionShape(level, b.above()).isEmpty();
	}
	private static Vec3 sea(ServerLevel level, BlockPos c) {
		BlockPos best = null; double bd = 1e9;
		for (BlockPos b : BlockPos.betweenClosed(c.offset(-12, -3, -12), c.offset(12, 0, 12))) { double d = b.distSqr(c); if (d < bd && level.getFluidState(b).is(FluidTags.WATER)) { bd = d; best = b.immutable(); } }
		return best == null ? new Vec3(0, 0, 1) : new Vec3(best.getX() - c.getX(), 0, best.getZ() - c.getZ());
	}
}
