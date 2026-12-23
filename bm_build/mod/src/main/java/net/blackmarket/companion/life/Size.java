package net.blackmarket.companion.life;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

import java.util.*;

/**
 * ITS ROOM, BIGGER THAN IT WAS; OR SMALLER. The owner: "Allow followers to recognize if their room is expanded or if it shrinks. Shrinking should only count if the walls and ceiling are brought in, not if decorative blocks cause there to be less floor space."
 * So it's the shell that's measured: how much floor there is from wall to wall (what stands on it, or in the middle of it, counted as floor), and how high the ceiling is. Furniture that lines a wall is looked through, as far as the wall that was there before.
 * It's only said once the building has stopped. Nobody's ever put out with you about it: no bond lost, and no mood. Words: abode.txt (sz.grow, sz.shrink).
 */
final class Size {
	private Size() {}

	/** kept with the room (Home.size): where its frame is, floor, height (in tenths), and the box it's in */
	static final class Was { long frame; int floor, tall, news; int[] box; }

	/** what people put IN a room, rather than build it of */
	private static final String[] THINGS = { "shelf", "wool", "leaves", "barrel", "crafting", "smithing", "cartography", "fletching", "furnace", "smoker", "loom", "stonecutter", "bookshelf", "note_block", "jukebox", "tnt", "melon", "pumpkin", "hay", "lantern", "glowstone", "froglight",
		"shroomlight", "copper_bulb", "redstone_lamp", "target", "beehive", "bee_nest", "honey", "slime", "sponge", "gold_block", "iron_block", "diamond_block", "emerald_block", "netherite_block", "lapis_block", "coal_block", "amethyst", "coral", "ice", "dried_kelp", "composter", "cauldron", "anvil", "beacon", "respawn_anchor", "lodestone", "cake", "bone_block", "sculk", "spawner" };
	private static boolean furniture(ServerLevel lv, BlockPos p, BlockState b) {
		Block k = b.getBlock();
		if (k instanceof DoorBlock) return false;
		if (b.hasBlockEntity() || k instanceof SlabBlock || k instanceof StairBlock || k instanceof FenceBlock || k instanceof FenceGateBlock || k instanceof WallBlock || k instanceof IronBarsBlock || k instanceof TrapDoorBlock) return true;
		String id = BuiltInRegistries.BLOCK.getKey(k).getPath();
		for (String x : THINGS) if (id.contains(x)) return true;
		return false;
	}
	private static boolean inside(int[] b, BlockPos p) { return b != null && p.getX() >= b[0] && p.getX() <= b[3] && p.getY() >= b[1] && p.getY() <= b[4] && p.getZ() >= b[2] && p.getZ() <= b[5]; }

	/** the room as it's built: {floor, height in tenths, x0, y0, z0, x1, y1, z1} */
	private static int[] measure(ServerLevel lv, Rooms.Live l, int[] before) {
		if (l.scan == null || !l.scan.closed || l.scan.cells.isEmpty()) return null;
		Set<BlockPos> in = new HashSet<>(l.scan.cells);
		ArrayDeque<BlockPos> q = new ArrayDeque<>(in);
		while (!q.isEmpty()) {
			BlockPos c = q.poll();
			for (Direction d : Direction.values()) {
				BlockPos n = c.relative(d);
				if (in.contains(n) || !inside(before, n) || !lv.isLoaded(n)) continue;                // (only ever as far as it went before: past that, it'd be out through a wall that's built of wool)
				BlockState b = lv.getBlockState(n);
				if (!(Rooms.wall(lv, n, b) && !furniture(lv, n, b))) { in.add(n); q.add(n); }
			}
			if (in.size() > 4000) return null;
		}
		// (from wall to wall: along each row, and down each column. A pillar, or a kitchen in the middle of it, is floor all the same)
		Map<Integer, int[]> rows = new HashMap<>(), cols = new HashMap<>(); Map<Long, int[]> up = new HashMap<>();
		int[] b = { 0, 0, 1 << 30, 1 << 30, 1 << 30, -(1 << 30), -(1 << 30), -(1 << 30) };
		for (BlockPos p : in) {
			int x = p.getX(), y = p.getY(), z = p.getZ();
			b[2] = Math.min(b[2], x); b[3] = Math.min(b[3], y); b[4] = Math.min(b[4], z); b[5] = Math.max(b[5], x); b[6] = Math.max(b[6], y); b[7] = Math.max(b[7], z);
			span(rows, z, x); span(cols, x, z);
			int[] u = up.computeIfAbsent(BlockPos.asLong(x, 0, z), k -> new int[] { y, y }); u[0] = Math.min(u[0], y); u[1] = Math.max(u[1], y);
		}
		for (int x = b[2]; x <= b[5]; x++) for (int z = b[4]; z <= b[7]; z++) { int[] r = rows.get(z), c = cols.get(x); if (r != null && c != null && x >= r[0] && x <= r[1] && z >= c[0] && z <= c[1]) b[0]++; }
		List<Integer> high = new ArrayList<>(); for (int[] u : up.values()) high.add(u[1]);
		int low = b[3]; double sum = 0; Collections.sort(high);
		for (int h : high.subList(high.size() / 5, high.size())) sum += h - low + 1;                 // (under a shelf, or a loft, isn't what it's judged by)
		b[1] = (int) Math.round(10 * sum / Math.max(1, high.size() - high.size() / 5));
		return b;
	}
	private static void span(Map<Integer, int[]> m, int k, int v) { int[] s = m.computeIfAbsent(k, i -> new int[] { v, v }); s[0] = Math.min(s[0], v); s[1] = Math.max(s[1], v); }

	private static final class Seen { Object scan; int floor, tall, since; }
	private static final Map<Rooms.Live, Seen> SEEN = new WeakHashMap<>();
	static void stopping() { SEEN.clear(); }

	/** (Rooms.welcome, with you in the room) true: it's just said something about it */
	static boolean tick(ServerLevel lv, Rooms.Live l, Life.S st, ServerPlayer p) {
		Seen s = SEEN.computeIfAbsent(l, k -> new Seen());
		if (s.scan != l.scan) { s.scan = l.scan; look(lv, l, s, 160); }
		Was w = l.h.size;
		if (w == null || w.news == 0 || st == null || st.lying != 0) return false;
		if (!Words.say(p, l.host, Dangers.word(l.r.key, w.news > 0 ? "sz.grow" : "sz.shrink"), Chatter.Kind.ANSWER, w.news > 0 ? "happy" : "surprised", w.news > 0 ? "spin" : "lookup")) return false;
		if (w.news > 0) Hearts.feel(st, 6);
		w.news = 0; Rooms.dirty = true;
		return true;
	}
	private static void look(ServerLevel lv, Rooms.Live l, Seen s, int still) {
		Was w = l.h.size; long at = l.scan.frame;
		boolean fresh = w == null || w.box == null || w.frame != at;                                 // (another room altogether: nothing to go by)
		int[] m = measure(lv, l, fresh ? null : w.box);
		if (m == null) return;
		if (m[0] != s.floor || m[1] != s.tall) { s.floor = m[0]; s.tall = m[1]; s.since = Life.now; }
		if (fresh) { w = l.h.size = new Was(); w.frame = at; keep(w, m); return; }
		if (Life.now - s.since < still) return;                                                      // (still at it)
		int df = m[0] - w.floor, dt = m[1] - w.tall, much = Math.max(3, w.floor / 12);
		int by = Math.abs(df) >= much ? Integer.signum(df) : Math.abs(dt) >= 7 ? Integer.signum(dt) : 0;
		if (by == 0) return;
		if (Boolean.getBoolean("bmcompanion.debug")) net.blackmarket.companion.BMCompanion.LOG.info("SIZE {} floor {} to {}, height {} to {}", l.r.key, w.floor, m[0], w.tall, m[1]);
		keep(w, m); w.news = l.h.moved ? by : 0;
	}
	private static void keep(Was w, int[] m) { w.floor = m[0]; w.tall = m[1]; w.box = Arrays.copyOfRange(m, 2, 8); Rooms.dirty = true; }

	/** (/bmcompanion town size) */
	static boolean now(ServerLevel lv, Rooms.Live l) {
		Seen s = SEEN.computeIfAbsent(l, k -> new Seen());
		look(lv, l, s, 0);
		Was w = l.h.size; if (w == null) return false;
		Town.last += " " + l.r.key + " " + w.floor + " x " + w.tall / 10.0 + (w.news > 0 ? " bigger" : w.news < 0 ? " smaller" : "");
		return true;
	}
}
