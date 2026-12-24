package net.blackmarket.companion.life;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * 3.7p: LOOKING OUT, AND UP. Two of the ideas the owner said yes to.
 *   WINDOWS   a window in its room is for looking out of: at the sun coming up or going down, at whatever's prowling about out there, and at you, coming home: it waves. (Rain was there before: RoomDays.) "ac:window"
 *   STARS     on a clear night one or two of them go up on the roof, or out on a balcony, or just outside if there's no way up, and sit and look at them; with a spyglass, if there's one about. They walk there, and they walk home. "ac:stars"
 * Lines: homelife.txt (wd.*, sg.*).
 */
final class Outlook {
	private Outlook() {}

	/** the glass, where to stand, and which way it faces */
	record Pane(BlockPos glass, Vec3 stand, Direction out) {}
	private static final Map<Rooms.Scan, List<Pane>> PANES = new WeakHashMap<>();
	/** what it's gone to the window for: you, mob, sun or view */
	private record Look(String why, Pane pane, Entity at) {}
	private static final Map<Rooms.Live, Look> LOOKS = new WeakHashMap<>();
	private static final Map<Rooms.Live, Double> FAR = new WeakHashMap<>();

	private static final class Sky { Vec3 spot; Rooms.Live with; boolean first, glass; String said = ""; }
	private static final Map<Rooms.Live, Sky> SKY = new WeakHashMap<>();

	static void stopping() { PANES.clear(); LOOKS.clear(); FAR.clear(); SKY.clear(); }

	private static boolean glass(ServerLevel lv, BlockPos b) {
		var s = lv.getBlockState(b);
		return s.getBlock() instanceof net.minecraft.world.level.block.IronBarsBlock && !s.is(net.minecraft.world.level.block.Blocks.IRON_BARS) || BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath().endsWith("glass");
	}
	private static boolean open(ServerLevel lv, BlockPos b) { return !lv.getBlockState(b).canOcclude(); }

	/** the windows it can stand at and see out of */
	static List<Pane> panes(ServerLevel lv, Rooms.Live l) {
		return PANES.computeIfAbsent(l.scan, s -> {
			List<Pane> o = new ArrayList<>();
			for (BlockPos c : s.cells) for (Direction d : Direction.Plane.HORIZONTAL) {
				BlockPos b = c.relative(d);
				if (o.size() >= 24 || !glass(lv, b) || s.cells.contains(b.relative(d)) || !open(lv, b.relative(d)) || !open(lv, b.relative(d, 2))) continue;
				for (int dy = 0; dy <= 1; dy++) if (s.stands.contains(c.below(dy))) { o.add(new Pane(b.immutable(), Vec3.atBottomCenterOf(c.below(dy)), d)); break; }
			}
			return o;
		});
	}
	/** can it be seen from that window? */
	private static boolean seen(ServerLevel lv, Pane p, Entity e) {
		Vec3 from = Vec3.atCenterOf(p.glass).add(p.out.getStepX() * 0.7, 0, p.out.getStepZ() * 0.7), to = e.getEyePosition(), way = to.subtract(from);
		if (way.multiply(1, 0, 1).normalize().dot(new Vec3(p.out.getStepX(), 0, p.out.getStepZ())) < 0.25) return false;
		return lv.clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, e)).getType() == HitResult.Type.MISS;
	}

	private static boolean go(Rooms.Live l, Life.S st, String why, Pane p, Entity at) {
		LOOKS.put(l, new Look(why, p, at));
		if (!RoomLife.window(l, st, p.glass, p.stand)) return false;
		Habits.did(l, "wd." + why);
		return true;
	}
	private static Pane nearest(Rooms.Live l, List<Pane> all) { return all.isEmpty() ? null : Collections.min(all, Comparator.comparingDouble(p -> p.stand.distanceToSqr(l.host.position()))); }

	/** (Town, every other second) somebody's coming, or something is */
	static void watch(ServerPlayer p, ServerLevel lv, List<Rooms.Live> home) {
		for (Rooms.Live l : home) {
			double d = p.distanceTo(l.host); Double was = FAR.put(l, d);
			if (!(Life.STATES.get(l.host) instanceof Life.S st) || l.visiting != null || !Duo.able(st) || p.level() != lv) continue;
			boolean out = !l.scan.cells.contains(p.blockPosition()) && !l.scan.cells.contains(p.blockPosition().above());
			if (out && !p.isInvisible() && was != null && was - d > 1.2 && d > 7 && d < 30 && Habits.may(l, "wd.you")) {
				List<Pane> can = new ArrayList<>(panes(lv, l)); can.removeIf(x -> x.stand.distanceTo(l.host.position()) > 7 || !seen(lv, x, p));
				Pane x = nearest(l, can);
				if (x != null && go(l, st, "you", x, p)) return;
			}
			if (Life.chance(0.06) && Habits.may(l, "wd.mob") && mob(lv, l, st)) return;
		}
	}
	static boolean mob(ServerLevel lv, Rooms.Live l, Life.S st) {
		List<Pane> all = panes(lv, l);
		if (all.isEmpty()) return false;
		for (Mob m : lv.getEntitiesOfClass(Mob.class, l.host.getBoundingBox().inflate(20, 8, 20), m -> m instanceof Enemy && m.isAlive() && !m.isInvisible() && !l.scan.cells.contains(m.blockPosition()) && m.entityTags().stream().noneMatch(t -> t.startsWith("bm.")))) {
			List<Pane> can = new ArrayList<>(all); can.removeIf(x -> !seen(lv, x, m));
			Pane x = nearest(l, can);
			if (x != null) return go(l, st, "mob", x, m);
		}
		return false;
	}
	/** (RoomLife.choose) the sun's going down, or coming up; or it's just a window */
	static boolean gaze(ServerLevel lv, Rooms.Live l, Life.S st, boolean asked) {
		List<Pane> all = panes(lv, l);
		if (all.isEmpty()) return false;
		long t = lv.getServer().overworld().getDefaultClockTime() % 24000L;
		boolean down = t >= 11300 && t < 13000, up = t >= 22900 || t < 900;
		if (lv.dimensionType().hasSkyLight() && !lv.isRaining() && (down || up || asked) && (asked || Life.chance(0.4) && Habits.may(l, "wd.sun"))) {
			List<Pane> can = new ArrayList<>(all); can.removeIf(x -> !lv.canSeeSky(x.glass.relative(x.out)));
			Direction to = up ? Direction.EAST : Direction.WEST;
			if (can.stream().anyMatch(x -> x.out == to)) can.removeIf(x -> x.out != to);
			if (!can.isEmpty()) return go(l, st, "sun", can.get(Rooms.rnd(can.size())), null);
		}
		return (asked || Life.chance(0.05) && Habits.may(l, "wd.view")) && go(l, st, "view", all.get(Rooms.rnd(all.size())), null);
	}

	/** (RoomLife.begin "window") */
	static int begin(ServerLevel lv, Rooms.Live l, Life.S st, ServerPlayer near, boolean close) {
		Look o = LOOKS.get(l); var f = l.host;
		if (o == null || !glass(lv, o.pane.glass) || f.position().distanceTo(o.pane.stand) > 1.6) return 0;
		if (o.at != null && (!o.at.isAlive() || o.at.isRemoved() || !seen(lv, o.pane, o.at) && !o.why.equals("you"))) return 0;
		if (o.at != null) { st.lookId = o.at.getId(); st.lookUntil = Life.now + 160; }
		switch (o.why) {
			case "you" -> {
				Life.gesture(f, st.r.kind.equals("biped") || st.r.kind.equals("robe") ? "wave" : "hop", 44, o.at.getId()); Life.face(f, st.r, "happy", 160);
				if (o.at instanceof ServerPlayer p && p.distanceTo(f) < 20) RoomDays.owe(p, f, l.r.key, "wd.you", "happy");
				return 150;
			}
			case "mob" -> {
				Life.gesture(f, "tilt", 34, o.at.getId()); Life.face(f, st.r, RoomLife.WICKED.contains(l.r.key) ? "happy" : "surprised", 140);
				String n = o.at.getType().getDescription().getString().toLowerCase(java.util.Locale.ROOT);
				if (close) RoomDays.owe(near, f, l.r.key, null, "", Rooms.with(Dangers.word(l.r.key, "wd.mob"), "{mob}", ("aeiou".indexOf(n.charAt(0)) >= 0 ? "an " : "a ") + n));
				return 180;
			}
			case "sun" -> { Life.face(f, st.r, "happy", 260); if (close) RoomLife.say(l, near, true, "wd.sun", 0.85); return 280; }
			default -> { Life.gesture(f, "tilt", 40, -1); return 180; }
		}
	}
	static void during(Rooms.Live l, Life.S st, int k) {
		Look o = LOOKS.get(l);
		if (o == null) return;
		if (o.at != null && o.at.isAlive()) { st.lookId = o.at.getId(); st.lookUntil = Life.now + 40; l.host.getLookControl().setLookAt(o.at, 30, 30); }
		if (o.why.equals("you") && k == 4) Life.gesture(l.host, "wave", 40, o.at.getId());
		if (o.why.equals("sun") && k % 6 == 3 && !Life.busy(st)) Life.gesture(l.host, "lean", 50, -1);
	}

	// ================================================================ the stars
	/** (Town, every other second, of an evening) once a night: two who are fond of each other, or one by itself */
	static boolean stars(ServerPlayer p, ServerLevel lv, List<Rooms.Live> home, boolean asked) {
		if (!lv.dimensionType().hasSkyLight() || lv.isRaining() || lv.isThundering()) return false;
		List<Rooms.Live> can = new ArrayList<>();
		for (Rooms.Live l : home) if (l.visiting == null && Dangers.has(l.r.key, "sg.look") && Quiet.why(l).isEmpty() && !RoomDays.sick(l, lv) && !Town.expecting(l) && Life.STATES.get(l.host) instanceof Life.S st && Duo.able(st) && !st.r.kind.equals("fish")) can.add(l);
		if (can.isEmpty()) return false;
		UUID id = p.getUUID(); Rooms.Live a = null, b = null; int best = Hearts.FRIENDS - 1;
		for (Rooms.Live x : can) for (Rooms.Live y : can) {
			if (x.r.key.compareTo(y.r.key) >= 0 || x.host.distanceTo(y.host) > 24 || Ties.out(id, x.r.key, y.r.key)) continue;
			int n = Ties.fond(id, x.r.key, y.r.key) + (x.r.key.equals("celi") && y.r.key.equals("leo") ? 300 : 0) + Rooms.rnd(120);
			if (n > best) { best = n; a = x; b = y; }
		}
		if (a == null) a = can.get(Rooms.rnd(can.size()));
		List<Vec3> at = place(lv, a);
		if (at == null) return false;
		if (b != null && at.size() < 2) b = null;
		send(a, b, at.get(0), true, lv);
		if (b != null) send(b, a, at.get(1), false, lv);
		return true;
	}
	private static void send(Rooms.Live l, Rooms.Live with, Vec3 at, boolean first, ServerLevel lv) {
		Sky s = new Sky(); s.spot = at; s.with = with; s.first = first; s.glass = first && spyglass(lv, l); SKY.put(l, s);
		Trips.far(l.host, true);
		RoomLife.stars(l, Life.STATES.get(l.host), at);
	}
	private static boolean spyglass(ServerLevel lv, Rooms.Live l) {
		for (BlockPos b : l.scan.boxes) if (lv.getBlockEntity(b) instanceof Container c) for (int i = 0; i < c.getContainerSize(); i++) if (spy(c.getItem(i))) return true;
		return l.scan.hung.stream().anyMatch(f -> spy(f.getItem()));
	}
	private static boolean spy(ItemStack it) { var m = it.isEmpty() ? null : it.get(DataComponents.ITEM_MODEL); return it.is(Items.SPYGLASS) || m != null && m.getPath().equals("spyglass"); }

	/** somewhere with nothing over it that it can walk to: as high up as there is. (Two places, side by side, if there's room) */
	private static List<Vec3> place(ServerLevel lv, Rooms.Live l) {
		List<BlockPos> high = new ArrayList<>(), low = new ArrayList<>();
		for (int dx = -10; dx <= 10; dx++) for (int dz = -10; dz <= 10; dz++) {
			int x = l.r.x + dx, z = l.r.z + dz; BlockPos b = new BlockPos(x, lv.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z);
			if (!sky(lv, b) || l.scan.cells.contains(b) || Math.abs(b.getY() - l.r.y) > 14) continue;
			(b.getY() >= l.r.y + 2 ? high : low).add(b);
		}
		if (!lv.getEntitiesOfClass(Mob.class, new AABB(new BlockPos(l.r.x, l.r.y, l.r.z)).inflate(16), m -> m instanceof Enemy && m.isAlive()).isEmpty()) low.clear();      // (not down there, with that about)
		Collections.shuffle(high); Collections.shuffle(low); high.sort(Comparator.comparingInt(b -> -b.getY()));
		List<BlockPos> tries = new ArrayList<>(high.subList(0, Math.min(5, high.size()))); if (high.size() > 10) tries.add(high.get(high.size() / 2)); tries.addAll(low.subList(0, Math.min(4, low.size())));
		Trips.far(l.host, true);
		try {
			for (BlockPos b : tries) {
				var way = l.host.getNavigation().createPath(b, 0);
				if (way == null || !way.canReach()) continue;
				List<Vec3> o = new ArrayList<>(); o.add(Vec3.atBottomCenterOf(b));
				for (Direction d : Direction.Plane.HORIZONTAL) if (o.size() < 2 && sky(lv, b.relative(d))) o.add(Vec3.atBottomCenterOf(b.relative(d)).add(d.getStepX() * 0.15, 0, d.getStepZ() * 0.15));
				return o;
			}
		} finally { Trips.far(l.host, false); }
		return null;
	}
	private static boolean sky(ServerLevel lv, BlockPos b) {
		var under = lv.getBlockState(b.below());
		return lv.canSeeSky(b) && lv.getBlockState(b).getCollisionShape(lv, b).isEmpty() && lv.getFluidState(b).isEmpty() && under.isFaceSturdy(lv, b.below(), Direction.UP) && !(under.getBlock() instanceof LeavesBlock) && !under.is(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK) && !(under.getBlock() instanceof net.minecraft.world.level.block.CampfireBlock);
	}

	/** (Rooms.live) it's meant to be out there */
	static boolean out(Rooms.Live l) { return l.task.equals("ac:stars"); }

	/** (RoomLife.begin "stars") */
	static int begin(Rooms.Live l, Life.S st) {
		Sky s = SKY.get(l);
		Trips.far(l.host, false);
		if (s == null || l.host.position().distanceTo(s.spot) > 2.2) return 0;
		if (s.with != null && s.with.host != null) st.f.getLookControl().setLookAt(s.with.host);
		if (s.glass && Care.holds(st, "glass", "minecraft:spyglass", Care.facing(st), 760)) return 760;
		s.glass = false;
		RoomLife.down(l);
		return 760 + Rooms.rnd(80);
	}
	/** each second: k, from 1. False: time to go in */
	static boolean during(ServerLevel lv, Rooms.Live l, Life.S st, int k) {
		Sky s = SKY.get(l); var f = l.host;
		if (s == null || lv.isRaining() || f.position().distanceTo(s.spot) > 4) return false;
		if (l.anchor != null) l.anchor.setPos(f.getX(), f.getY(), f.getZ());
		if (!Care.on(st) && k % 5 == 1) Life.gesture(f, "lookup", 80, -1);
		if (k == 1) Life.face(f, st.r, "happy", 400);
		if (!s.first) return true;
		if (k == 12) {                                                                                  // (one goes over)
			double a = Rooms.rnd(360) * Math.PI / 180;
			for (int i = 0; i < 14; i++) { int n = i; Duo.later(i, () -> Life.at(f, String.format(java.util.Locale.ROOT, "particle minecraft:end_rod ~%.1f ~%.1f ~%.1f 0.05 0.05 0.05 0 3 force", Math.cos(a) * (n * 1.4 - 9), 21 - n * 0.35, Math.sin(a) * (n * 1.4 - 9)))); }
		}
		ServerPlayer p = lv.getNearestPlayer(f, 16) instanceof ServerPlayer q && !q.isSpectator() ? q : null;
		boolean two = s.with != null && s.with.host != null && s.with.task.equals("ac:stars") && s.with.host.distanceTo(f) < 4 && Life.STATES.get(s.with.host) != null;
		if (two && k == 24) Ties.closer(UUID.fromString(l.r.owner), st, Life.STATES.get(s.with.host), 8);
		if (p == null) return true;
		String own = two && Dangers.has(l.r.key, "sg.two") && Dangers.has(s.with.r.key, "sg.two") && l.r.key.compareTo(s.with.r.key) != 0 ? "sg.two" : "sg.pair";
		if (s.said.isEmpty() && k >= 4) { if (Words.say(p, f, Dangers.word(l.r.key, "sg.look"), Chatter.Kind.PACK, "", "")) s.said = "1"; }
		else if (two && s.said.equals("1") && k >= 15) { if (Words.say(p, f, Ties.word(l.r.key, own, s.with.r.key), Chatter.Kind.PACK, "happy", "")) s.said = "2"; }
		else if (two && s.said.equals("2") && k >= 22) { if (Words.say(p, s.with.host, Ties.word(s.with.r.key, own, l.r.key), Chatter.Kind.PACK, "happy", "")) s.said = "3"; }
		return true;
	}
}
