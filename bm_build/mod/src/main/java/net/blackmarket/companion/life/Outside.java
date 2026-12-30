package net.blackmarket.companion.life;

import com.mojang.math.Transformation;
import net.blackmarket.companion.mixin.DisplayAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 4.5: OUT TO PLAY. The owner: "Can we allow followers at home to explore outside to some degree? ... I'd rather just give them the option to explore outside within a reasonable distance and partake in certain outdoor activities. Like catch, Frisbee, jump rope, lounging while
 * reading, napping. Etc. They can play in the rain or jump in puddles. This can actually make them get sick the next day, sometimes."
 *   A few times a day, in daylight, up to four who live near each other walk out to an open bit of ground within FAR blocks of home (nothing's marked out: wherever's flat, open to the sky, and can be walked to), and there they are for a minute or two.
 *   catch, disc: two or more. rope: whoever has the arms for it. read, nap, clouds: one or two. puddles: in the rain, and only those who'd like that; one in three of them has a cold the next day (RoomDays).
 *   Anything nasty about, thunder, evening, or you wanting them: in they go, on foot (Trips). Each may be told to stay in ("Go outside", in its room's options). Each of them's at the task "ac:outside" (RoomLife). Lines: outside.txt (ot.*).
 */
public final class Outside {
	private Outside() {}
	private static final int FAR = 24;
	private static final boolean DEBUG = Boolean.getBoolean("bmcompanion.debug");
	static final List<String> KINDS = List.of("catch", "disc", "rope", "read", "nap", "clouds", "puddles");
	/** (body/Hush) an evening out: nothing rises round it */
	public static boolean still(ServerLevel lv, BlockPos at) { for (Play x : ON) if (x.lv == lv && x.mid.distanceToSqr(at.getX(), at.getY(), at.getZ()) < 30 * 30) return true; return false; }
	private static final Set<String> WET = Set.of("emma", "kettle", "bender", "gdoodle", "bones", "tul", "celi", "bloo", "ava", "pearlq", "lightbringer", "cecil", "pearl", "gem");

	static final class One { Vec3 home, aim, dir; int at, n, hot, t0; boolean out; double run; Props.Prop prop, more; Rooms.Live l; Vec3 spot; Lounge.Spot lie; boolean there; Props.Prop rope; int hops; }
	static final class Play {
		final List<Props.Prop> props = new ArrayList<>(); final List<Pastimes.Shot> shots = new ArrayList<>(); int stage, t0, n; String song;
		String kind; ServerPlayer p; ServerLevel lv; Vec3 mid; final List<One> who = new ArrayList<>(); int since = Life.now, began = -1, until; boolean said, off;
		Props.Prop ball; One has, to; int at; int fly; Vec3 from; boolean miss;
	}
	private static final List<Play> ON = new ArrayList<>();
	static void stopping() { for (Play x : ON) clear(x); ON.clear(); }

	private static Play of(Rooms.Live l) { for (Play x : ON) for (One o : x.who) if (o.l == l) return x; return null; }
	private static One one(Play x, Rooms.Live l) { for (One o : x.who) if (o.l == l) return o; return null; }
	/** (Rooms.live) it's meant to be out there */
	static boolean out(Rooms.Live l) { return l.task.equals("ac:outside"); }

	private static final Set<String> SPORT = Set.of("catch", "disc", "rope", "dodge", "laps", "yoga", "hide");
	/** (Outfits) it's at a game */
	static boolean sport(net.minecraft.world.entity.Entity f) { for (Play x : ON) if (!x.off && SPORT.contains(x.kind)) for (One o : x.who) if (o.l.host == f) return true; return false; }

	// ================================================================ off they go
	private static boolean rain(ServerLevel lv, BlockPos b) { return lv.isRaining() && lv.getBiome(b).value().getPrecipitationAt(b, lv.getSeaLevel()) == Biome.Precipitation.RAIN; }
	private static boolean safe(ServerLevel lv, Vec3 at) { return lv.getEntitiesOfClass(Mob.class, new AABB(at, at).inflate(16, 8, 16), m -> m instanceof Enemy && m.isAlive() && !m.entityTags().contains(Rooms.PET) && !m.entityTags().contains("bm.kept")).isEmpty(); }
	static boolean arms(Rooms.Live l) { return Life.STATES.get(l.host) instanceof Life.S st && Care.can(st); }

	/** (Town, every other second) three times a day, about: morning, noon and afternoon */
	static void day(ServerPlayer p, ServerLevel lv, List<Rooms.Live> home, Town.House h, long day, long t) {
		boolean eve = t > 12000 && t < 13600; if (t < 1600 || t > 10600 && !eve || !Life.chance(eve ? 0.05 : 0.025)) return;
		String k = "outside" + (eve ? 3 : t < 4600 ? 0 : t < 7600 ? 1 : 2);
		if (h.did.getOrDefault(k, -1L) == day) return;
		if (start(p, lv, home, null)) Town.once(h, k, day);
	}
	/** kind: null, whatever they fancy */
	static boolean start(ServerPlayer p, ServerLevel lv, List<Rooms.Live> home, String kind) { try { return go(p, lv, home, kind); } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: outside", e); return false; } }
	private static boolean go(ServerPlayer p, ServerLevel lv, List<Rooms.Live> home, String kind) {
		long t = lv.getServer().overworld().getDefaultClockTime() % 24000L;
		boolean asked = kind != null, thunder = lv.isThundering(); Pastimes.Kind own = asked ? Pastimes.of(kind) : null;
		if (!lv.dimensionType().hasSkyLight() || Rooms.dread(lv.getServer(), lv) || t > 11600 && (own == null || !own.when().contains("e")) && !(!asked && t > 12000 && t < 15000) || t > 16000) return false; for (Play x : List.copyOf(ON)) if (x.p == p) { if (!asked) return false; end(x); for (One o : x.who) o.l.homing = false; } List<Rooms.Live> can = new ArrayList<>();
		for (Rooms.Live l : home) if (Town.idle(l) && l.h != null && !l.h.inside && !l.h.shutIn && Quiet.why(l).isEmpty() && !RoomDays.sick(l, lv) && !Town.expecting(l) && Dangers.has(l.r.key, "ot.go")
			&& !Life.STATES.get(l.host).r.kind.equals("fish") && (asked || Habits.may(l, "ac:outside"))) can.add(l);
		Collections.shuffle(can);
		if (asked && DEBUG) net.blackmarket.companion.BMCompanion.LOG.info("OUTSIDE {} of {} could", can.size(), home.size());
		// (5.3: one of the others, for choice: see Pastimes)
		if (own != null || !asked) {
			List<Pastimes.Kind> l = new ArrayList<>(); if (own != null) l.add(own); else for (Pastimes.Kind q : Pastimes.KINDS) if (!can.isEmpty() && Pastimes.now(q, t, rain(lv, can.get(0).host.blockPosition()), thunder, Pastimes.snowy(lv, can.get(0).host.blockPosition())) && can.size() >= q.min() && h(p).did.getOrDefault("og:" + q.id(), -1L) != Ties.today() && (q.lead().isEmpty() || can.stream().anyMatch(c -> q.lead().contains(c.r.key)))) { l.add(q); if (!q.lead().isEmpty() || !q.where().isEmpty()) l.add(q); }
			Collections.shuffle(l); int tries = 0;
			if (asked || !l.isEmpty() && (thunder || t > 12000 || Life.chance(0.72))) for (Pastimes.Kind q : l) { if (++tries > 5) break; if (other(p, lv, can, q, asked)) { if (!asked) h(p).did.put("og:" + q.id(), Ties.today()); return true; } }
			if (own != null) return false;
		}
		if (thunder || t > 11600) return false;
		for (Rooms.Live a : can.subList(0, Math.min(3, can.size()))) {
			boolean wet = rain(lv, a.host.blockPosition());
			if (wet && !WET.contains(a.r.key) || asked && kind.equals("rope") && !arms(a)) continue;
			if (asked && kind.equals("puddles") != wet) return false;
			Vec3 mid = place(lv, a);
			if (mid == null) continue;
			Play x = new Play(); x.p = p; x.lv = lv; x.mid = mid;
			List<Rooms.Live> with = new ArrayList<>(); with.add(a);
			for (Rooms.Live l : can) if (l != a && with.size() < 4 && l.host.level() == lv && l.host.distanceToSqr(mid) < 48 * 48 && (!wet || WET.contains(l.r.key)) && !Ties.out(p.getUUID(), a.r.key, l.r.key) && reach(l, BlockPos.containing(mid))) with.add(l);
			List<String> k = new ArrayList<>();
			if (asked) k.add(kind);
			else if (wet) k.add("puddles");
			else {
				k.add("clouds"); k.add("nap"); if (Life.STATES.get(a.host) instanceof Life.S s && Lounge.reads(s)) { k.add("read"); k.add("read"); }
				if (with.size() > 1) { k.add("catch"); k.add("catch"); k.add("disc"); k.add("disc"); k.add("disc"); }
				if (arms(a)) { k.add("rope"); k.add("rope"); }
			}
			x.kind = k.get(Rooms.rnd(k.size()));
			if (x.kind.equals("rope")) with.removeIf(l -> !arms(l));
			int most = switch (x.kind) { case "catch" -> 3; case "disc" -> 4; case "rope", "clouds" -> 3; case "puddles" -> 4; default -> 2; };
			if ((x.kind.equals("catch") || x.kind.equals("disc")) && with.size() < 2) continue;
			x.until = Life.now + 5200;
			if (!spots(x, with.subList(0, Math.min(most, with.size())))) continue;
			ON.add(x);
			for (One o : x.who) { Trips.far(o.l.host, true); RoomLife.outside(o.l, Life.STATES.get(o.l.host), o.spot); }
			if (p.distanceTo(a.host) < 20 && !Chatter.hushed(p)) RoomDays.owe(p, a.host, a.r.key, "ot.go", "happy");
			return true;
		}
		return false;
	}
	private static Town.House h(ServerPlayer p) { return Town.of(p.getUUID()); }
	private static boolean other(ServerPlayer p, ServerLevel lv, List<Rooms.Live> can, Pastimes.Kind q, boolean asked) {
		if (q.id().equals("easel")) { can = new ArrayList<>(can); can.removeIf(l -> !Smudge.PAINTERS.contains(l.r.key)); if (can.isEmpty()) return false; }
		List<Rooms.Live> first = new ArrayList<>(can); if (!q.lead().isEmpty() && first.stream().anyMatch(l -> q.lead().contains(l.r.key))) first.removeIf(l -> !q.lead().contains(l.r.key)); else if (!q.lead().isEmpty() && !asked) return false;
		if (q.arms()) first.removeIf(l -> !arms(l)); boolean wet = q.when().equals("r");
		for (Rooms.Live a : first.subList(0, Math.min(2, first.size()))) {
			if (wet && (!WET.contains(a.r.key) || !rain(lv, a.host.blockPosition()))) continue;
			Vec3 mid = place(lv, a, q.where()); if (mid == null) continue;
			Play x = new Play(); x.p = p; x.lv = lv; x.mid = mid; x.kind = q.id(); x.until = Life.now + 5200; List<Rooms.Live> with = new ArrayList<>(); with.add(a);
			for (Rooms.Live l : can) if (l != a && with.size() < q.most() && l.host.level() == lv && l.host.distanceToSqr(mid) < 48 * 48 && (!wet || WET.contains(l.r.key)) && (!q.arms() || arms(l)) && !Ties.out(p.getUUID(), a.r.key, l.r.key) && reach(l, BlockPos.containing(mid))) with.add(l);
			if (with.size() < q.min() || !spots(x, with, q.wide()) || x.who.size() < q.min()) continue;
			ON.add(x);
			for (One o : x.who) { o.home = o.spot; Trips.far(o.l.host, true); RoomLife.outside(o.l, Life.STATES.get(o.l.host), o.spot); }
			if (p.distanceTo(a.host) < 20 && !Chatter.hushed(p)) RoomDays.owe(p, a.host, a.r.key, "ot.go", "happy");
			return true;
		}
		return false;
	}
	private static boolean reach(Rooms.Live l, BlockPos b) {
		Trips.far(l.host, true);
		try { var way = l.host.getNavigation().createPath(b, 1); return way != null && way.canReach(); } finally { Trips.far(l.host, false); }
	}
	static BlockPos ground(ServerLevel lv, int x, int z) { return new BlockPos(x, lv.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z); }
	/** somewhere flat and open, not in anybody's way, that can be walked to */
	private static Vec3 place(ServerLevel lv, Rooms.Live l) { return place(lv, l, ""); }
	private static Vec3 place(ServerLevel lv, Rooms.Live l, String where) {
		List<BlockPos> all = new ArrayList<>(); BlockPos home = l.host.blockPosition();
		for (int i = 0; i < (where.isEmpty() ? 90 : 220); i++) {
			double a = Math.random() * Math.PI * 2, d = 6 + Math.random() * (FAR - 6); int x = l.r.x + (int) Math.round(Math.cos(a) * d), z = l.r.z + (int) Math.round(Math.sin(a) * d);
			if (!lv.isLoaded(new BlockPos(x, l.r.y, z))) continue;
			BlockPos b = ground(lv, x, z);
			if (Math.abs(b.getY() - home.getY()) > 10 || l.scan.cells.contains(b) || !Outlook.sky(lv, b)) continue;
			int flat = 0; for (int dx = -3; dx <= 3; dx += 2) for (int dz = -3; dz <= 3; dz += 2) { BlockPos q = ground(lv, x + dx, z + dz); if (Math.abs(q.getY() - b.getY()) <= 1 && Outlook.sky(lv, q)) flat++; }
			if (flat >= (where.isEmpty() || where.equals("sand") ? 13 : where.equals("water") || where.equals("hill") ? 5 : 9) && Pastimes.fits(lv, b, where)) all.add(b);
		}
		all.sort(Comparator.comparingDouble(b -> b.distSqr(home) + Rooms.rnd(120) + (b.getY() > home.getY() + 2 ? 900 : 0)));                    // (near, for choice, but not the same place every day)
		BlockPos green = where.isEmpty() && Rooms.rnd(3) > 0 ? Townsfolk.green(lv, home, FAR + 12) : null; if (green != null) all.sort(Comparator.comparingDouble(b -> Math.abs(Math.sqrt(b.distSqr(green)) - 4)));      // (5.7: the market stall, the stage or the square, if there is one)
		if (where.equals("hill")) all.sort(Comparator.comparingInt(b -> -b.getY()));
		int n = 0; if (DEBUG) net.blackmarket.companion.BMCompanion.LOG.info("OUTSIDE {} has {} spots, {}", l.r.key, all.size(), all.isEmpty() ? "" : all.get(0) + " safe " + safe(lv, Vec3.atBottomCenterOf(all.get(0))) + " reach " + reach(l, all.get(0)));
		for (BlockPos b : all) { if (++n > 6) break; if (safe(lv, Vec3.atBottomCenterOf(b)) && reach(l, b)) return Vec3.atBottomCenterOf(b); }
		return null;
	}
	static Vec3 by(Play x, double dx, double dz) { BlockPos b = ground(x.lv, (int) Math.floor(x.mid.x + dx), (int) Math.floor(x.mid.z + dz)); return Math.abs(b.getY() - x.mid.y) <= 1.01 && Outlook.sky(x.lv, b) ? Vec3.atBottomCenterOf(b) : null; }
	private static boolean spots(Play x, List<Rooms.Live> with) { return spots(x, with, -1); }
	private static boolean spots(Play x, List<Rooms.Live> with, double wide) {
		double r = wide >= 0 ? with.size() == 1 ? 0 : wide : switch (x.kind) { case "disc" -> with.size() == 2 ? 3.2 : 3.6; case "catch" -> 2.2; case "rope" -> with.size() == 1 ? 0 : 1.7; case "puddles" -> 2; default -> with.size() == 1 ? 0 : 1.1; }, turn = Math.random() * 6.28;
		for (int i = 0; i < with.size(); i++) {
			One o = new One(); o.l = with.get(i); double a = turn + Math.PI * 2 * i / with.size();
			for (double k = r; o.spot == null && k >= 0; k -= 0.8) o.spot = by(x, Math.cos(a) * k, Math.sin(a) * k);
			if (o.spot == null) o.spot = x.mid;
			Life.S st = Life.STATES.get(o.l.host);
			if (x.kind.equals("read")) { o.lie = Lounge.prone(x.lv, st, Lounge.about(BlockPos.containing(o.spot), 2)); if (o.lie != null) o.spot = o.lie.at(); }
			boolean near = false; for (One q : x.who) near |= q.spot.distanceToSqr(o.spot) < 0.8;
			if (!near) x.who.add(o);
		}
		return x.who.size() >= (x.kind.equals("catch") || x.kind.equals("disc") ? 2 : 1);
	}

	// ================================================================ there
	/** (RoomLife.begin "outside") */
	static int begin(Rooms.Live l, Life.S st) {
		Play x = of(l); Trips.far(l.host, false);
		if (x == null || x.off) return 0;
		One o = one(x, l);
		if (l.host.position().distanceTo(o.spot) > 2.6) { x.who.remove(o); l.homing = true; return 0; }
		o.there = true; Life.face(l.host, st.r, x.kind.equals("nap") ? "sleepy" : "happy", 600);
		if (x.began < 0) { x.began = Life.now; x.until = Life.now + 1500 + Rooms.rnd(900); }
		Pastimes.Kind q = Pastimes.of(x.kind);
		switch (x.kind) {
			case "read" -> { if (o.lie != null && Lounge.begin(st, o.lie, x.until - Life.now)) Lounge.book(st, x.until - Life.now); else { RoomLife.down(l); if (!RoomLife.petLike(l.r.key)) Care.holds(st, "book", "minecraft:book", Care.facing(st), x.until - Life.now); } }
			case "nap" -> Life.lie(st, arms(l) ? 1 : 2);
			case "clouds" -> RoomLife.down(l);
			case "rope" -> rope(o, st);
			default -> Pastimes.begin(x, o, st);
		}
		return Math.max(60, x.until - Life.now + 40);
	}
	/** (RoomLife.during, each second) k, from 1. False: time to go in */
	static boolean during(ServerLevel lv, Rooms.Live l, Life.S st, int k) {
		Play x = of(l); var f = l.host;
		if (x == null || x.off) return false;
		One o = one(x, l);
		if (l.anchor != null) l.anchor.setPos(f.getX(), f.getY(), f.getZ());
		Pastimes.Kind q = Pastimes.of(x.kind); if (f.position().distanceTo(x.mid) > (q == null ? 9 : 12)) return false;
		switch (x.kind) {
			case "clouds" -> { if (k % 5 == 1) Life.gesture(f, "lookup", 80, -1); if (k % 17 == 9) Life.gesture(f, "point", 30, -1); }
			case "nap" -> { if (st.lying == 0 && k > 2) return false; if (k % 6 == 0) Life.at(f, "particle minecraft:happy_villager ~ ~0.4 ~ 0.4 0.1 0.4 0 1"); }
			case "read" -> { if (k % 6 == 3) Life.at(f, "playsound minecraft:item.book.page_turn neutral @a[distance=..10] ~ ~ ~ 0.5 1.0"); }
			case "puddles" -> {
				if (k % 4 == 1) { Vec3 to = by(x, Math.random() * 6 - 3, Math.random() * 6 - 3); if (to != null) { Life.go(st, to, 0.4, 0.95); o.spot = to; } }
				else if (st.moveTo == null) {
					Life.gesture(f, k % 3 == 0 ? "spin" : "hop", 14, -1);
					Duo.later(9, () -> { if (!f.isRemoved()) { Life.at(f, "particle minecraft:splash ~ ~0.1 ~ 0.35 0.05 0.35 0.1 26"); Life.at(f, "particle minecraft:falling_water ~ ~0.5 ~ 0.4 0.2 0.4 0 6"); Life.at(f, "playsound minecraft:entity.player.splash neutral @a[distance=..14] ~ ~ ~ 0.22 1.5"); } });
				}
			}
			default -> { if (q == null && Math.hypot(f.getX() - o.spot.x, f.getZ() - o.spot.z) > 0.7 && st.moveTo == null) Life.go(st, o.spot, 0.3, 0.8); }
		}
		// (a word, and an answer; and again now and then, from whoever's thing it is)
		if (q != null && k % 24 == 12 && (q.lead().contains(l.r.key) || Life.chance(0.3)) && x.p != null && !x.p.isRemoved() && x.p.level() == lv && x.p.distanceTo(f) < 18 && !Chatter.hushed(x.p) && Dangers.has(l.r.key, "og." + x.kind)) Words.say(x.p, f, Dangers.word(l.r.key, "og." + x.kind), Chatter.Kind.IDLE, "happy", "");
		if (!x.said && k == 5 && x.p != null && !x.p.isRemoved() && x.p.level() == lv && x.p.distanceTo(f) < 18 && st.lying == 0 && !Chatter.hushed(x.p)) {
			String what = q != null && Dangers.has(l.r.key, "og." + x.kind) ? "og." + x.kind : x.kind.equals("puddles") || x.kind.equals("boats") ? "ot.wet" : Set.of("read", "nap", "clouds", "picnic", "constellations", "tales", "marsh", "petals", "storm").contains(x.kind) ? "ot.rest" : "ot.play";
			x.said = Words.say(x.p, f, Dangers.word(l.r.key, what), Chatter.Kind.PACK, "happy", "");
			if (x.said) for (One u : x.who) if (u != o && u.there) { UUID id = x.p.getUUID(); Duo.later(130, () -> { if (!u.l.host.isRemoved() && Life.STATES.get(u.l.host) instanceof Life.S s && s.lying == 0 && x.p.distanceTo(u.l.host) < 18) Words.say(x.p, u.l.host, Dangers.word(u.l.r.key, Dangers.has(u.l.r.key, what) ? what : "ot.play"), Chatter.Kind.PACK, "happy", ""); }); Ties.closer(id, st, Life.STATES.get(u.l.host), 5); break; }
		}
		return true;
	}

	// ================================================================ each tick
	/** (Life) */
	static void run() {
		for (Play x : List.copyOf(ON)) try {
			x.who.removeIf(o -> { boolean gone = o.l.host == null || !out(o.l) || o.l.visiting != null; if (gone) { put(o); if (x.has == o) x.has = null; if (x.to == o) x.to = null; } return gone; });
			if (Life.now % 20 == 0) {
				long t = x.lv.getServer().overworld().getDefaultClockTime() % 24000L; boolean wet = rain(x.lv, BlockPos.containing(x.mid));
				Pastimes.Kind q = Pastimes.of(x.kind); boolean eve = q != null && q.when().contains("e"), wants = x.kind.equals("puddles") || x.kind.equals("boats");
				if (Life.now > x.until || t > (eve ? 16500 : 11900) || x.lv.isThundering() != x.kind.equals("storm") || Rooms.dread(x.lv.getServer(), x.lv) || !x.kind.equals("storm") && wet != wants || !safe(x.lv, x.mid) || x.began < 0 && Life.now - x.since > 1000) x.off = true;
			}
			if (x.off || x.who.isEmpty()) { end(x); continue; }
			if (Life.now % 20 == 0) for (One o : x.who) if (!o.there && Life.STATES.get(o.l.host) instanceof Life.S st) {      // (on the way. It was getting up, or had a shoe to see to, and forgot where it was off to)
				if (o.l.anchor != null) o.l.anchor.setPos(o.l.host.getX(), o.l.host.getY(), o.l.host.getZ());
				if (st.moveTo == null && !st.arrived && st.lying == 0 && !Life.busy(st)) { Trips.far(o.l.host, true); Life.go(st, o.spot, 0.4, 0.65); }
			}
			if (x.kind.equals("catch") || x.kind.equals("disc")) ball(x);
			else if (x.kind.equals("rope")) { for (One o : x.who) if (o.there) skip(o); }
			else Pastimes.run(x);
		} catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: outside", e); clear(x); ON.remove(x); }
	}
	private static void put(One o) { if (o.prop != null) { Props.ALL.remove(o.prop); o.prop.discard(); o.prop = null; } if (o.more != null) { Props.ALL.remove(o.more); o.more.discard(); o.more = null; } if (o.rope != null) { Props.ALL.remove(o.rope); o.rope.discard(); o.rope = null; } }
	private static void clear(Play x) { for (Props.Prop q : x.props) { Props.ALL.remove(q); q.discard(); } x.props.clear(); for (Pastimes.Shot q : x.shots) if (q.q != null) { Props.ALL.remove(q.q); q.q.discard(); } x.shots.clear(); if (x.ball != null) { Props.ALL.remove(x.ball); x.ball.discard(); x.ball = null; } for (One o : x.who) put(o); }
	private static void end(Play x) {
		clear(x); ON.remove(x); long day = Rooms.day(x.lv);
		for (One o : List.copyOf(x.who)) {
			if (o.l.host == null) continue;
			if (x.kind.equals("puddles") && o.there && Life.now - x.began > 300 && o.l.h != null && o.l.h.moved && Life.chance(0.33)) { o.l.h.nextSick = day + 1; o.l.h.wetDay = day + 1; Rooms.dirty = true; }
			if (Life.STATES.get(o.l.host) instanceof Life.S st && st.lying != 0) Life.end(st);
			Rooms.stop(o.l); Trips.far(o.l.host, false);
			if (!o.l.scan.cells.contains(o.l.host.blockPosition())) o.l.homing = true;                 // (home, on its own feet)
		}
	}

	static Props.Prop prop(ServerLevel lv, Vec3 at, String model, double scale) {
		Props.Prop q = new Props.Prop(); q.from = at; q.landed = q.scene = true; q.dur = Integer.MAX_VALUE; q.t0 = Life.now; String s = String.format(java.util.Locale.ROOT, "%.2ff", scale);
		q.e = Props.spawn(lv, at, "teleport_duration:1,item_display:\"fixed\",transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[" + s + "," + s + "," + s + "]}");
		if (q.e == null) return null;
		q.e.getSlot(0).set(Props.stack(model)); Props.ALL.add(q); return q;
	}
	static Vec3 hand(One o) { Vec3 h = RoomLife.hands(o.l); double a = Math.toRadians(o.l.host.yBodyRot); return o.l.host.position().add(-Math.sin(a) * h.z, h.y, Math.cos(a) * h.z); }
	static void face(One o, Vec3 to, int ticks) { if (Life.STATES.get(o.l.host) instanceof Life.S st) Life.hold(st, Care.toward(o.l.host.position(), to), ticks); }

	/** thrown, and caught; now and then not */
	private static void ball(Play x) {
		List<One> in = x.who.stream().filter(o -> o.there && Life.STATES.get(o.l.host) instanceof Life.S st && st.moveTo == null).toList();
		boolean disc = x.kind.equals("disc");
		if (x.has == null && x.to == null) {
			if (in.size() < 2) { if (x.ball != null) x.ball.e.setPos(x.ball.e.position()); return; }
			x.has = in.get(0); x.at = Life.now + 30;
			if (x.ball == null) x.ball = prop(x.lv, hand(x.has), disc ? "bm:home_frisbee" : "bm:home_ball", disc ? 0.42 : 0.34);
		}
		if (x.ball == null || x.ball.e == null || x.ball.e.isRemoved()) { x.ball = null; x.has = x.to = null; return; }
		var e = x.ball.e;
		if (x.to == null) {                                                                             // (in its hands)
			Vec3 h = hand(x.has); if (e.position().distanceToSqr(h) > 0.0004) e.setPos(h);
			One next = null; for (One o : in) if (o != x.has && (next == null || Math.random() < 0.5)) next = o;
			if (next == null) return;
			if (Life.now == x.at - 14) { face(x.has, next.l.host.position(), 60); }
			if (Life.now < x.at) return;
			One o = x.has; Life.gesture(o.l.host, arms(o.l) ? "throw" : "hop", 16, next.l.host.getId());
			x.to = next; face(next, o.l.host.position(), 80);
			x.from = h; x.at = Life.now + 5; x.miss = Life.chance(0.13); x.fly = (int) Math.max(12, o.l.host.distanceTo(next.l.host) * (disc ? 5.5 : 4)); x.has = null;
			return;
		}
		int k = Life.now - x.at;
		if (k < 0) return;
		if (k == 0) Life.at(e, "playsound minecraft:" + (disc ? "entity.phantom.flap" : "entity.snowball.throw") + " neutral @a[distance=..14] ~ ~ ~ 0.35 " + (disc ? "1.7" : "0.9"));
		if (k == x.fly - 6 && !x.miss) Life.gesture(x.to.l.host, arms(x.to.l) ? "catch" : "hop", 16, -1);
		if (k <= x.fly) {
			double u = k / (double) x.fly; Vec3 end = hand(x.to), way = end.subtract(x.from); double up = disc ? 0.55 + way.horizontalDistance() * 0.05 : 0.7 + way.horizontalDistance() * 0.16;
			if (x.miss) end = end.add(way.normalize().scale(1.3)).with(net.minecraft.core.Direction.Axis.Y, x.to.l.host.getY() + 0.1);
			double side = disc ? Math.sin(Math.PI * u) * 0.7 : 0; Vec3 at = x.from.add(end.subtract(x.from).scale(u)).add(-way.z / Math.max(0.1, way.horizontalDistance()) * side, 4 * up * u * (1 - u), way.x / Math.max(0.1, way.horizontalDistance()) * side);      // (a disc curves)
			e.setPos(at);
			if (disc) e.setYRot(e.getYRot() + 47);
			return;
		}
		if (x.miss) {
			if (k == x.fly + 1) { Life.gesture(x.to.l.host, "flinch", 14, -1); Life.at(e, "playsound minecraft:block.grass.step neutral @a[distance=..14] ~ ~ ~ 0.8 1"); for (One o : x.who) if (o != x.to && o.there) Life.gesture(o.l.host, "laugh", 30, -1); }
			if (k < x.fly + 26) return;
			Life.gesture(x.to.l.host, "scribble", 12, -1);                                               // (picks it up)
		} else { Life.at(e, "playsound minecraft:entity.item.pickup neutral @a[distance=..14] ~ ~ ~ 0.3 0.8"); if (Life.chance(0.16)) Life.gesture(x.to.l.host, "cheer", 26, -1); }
		x.has = x.to; x.to = null; x.at = Life.now + 28 + Rooms.rnd(26);
	}

	// ================================================================ the rope
	private static final int TURN = 16;
	private static void rope(One o, Life.S st) {
		var f = o.l.host; Vec3 h = RoomLife.hands(o.l); double r = Math.max(0.5, h.y * 1.02);
		o.rope = prop((ServerLevel) f.level(), f.position().add(0, h.y, 0), "bm:home_rope", r / 0.8125);
		if (o.rope != null) { o.rope.dir = new Vec3(r / 0.8125, h.y, 0); ((DisplayAccess) o.rope.e).bm$setInterpolation(2); }
	}
	/** round it goes, under its feet as it's in the air. Every so often it's a foot too late */
	private static void skip(One o) {
		if (o.rope == null || o.rope.e == null || o.rope.e.isRemoved()) return;
		var f = o.l.host; int k = (Life.now - o.rope.t0) % TURN; var e = o.rope.e;
		e.setPos(f.getX(), f.getY() + o.rope.dir.y, f.getZ()); if (e.getYRot() != f.yBodyRot) e.setYRot(f.yBodyRot);
		boolean rest = o.hops < 0;
		if (k == TURN - 5 && !rest) Life.gesture(f, "hop", 11, -1);
		if (k == 0) {
			if (rest) o.hops++;
			else { if (++o.hops > 9 && Life.chance(0.12)) { o.hops = -3; Life.gesture(f, Life.chance(0.5) ? "laugh" : "flinch", 30, -1); } Life.at(f, "playsound minecraft:block.wool.step neutral @a[distance=..12] ~ ~ ~ 0.5 1.4"); }
		}
		if (Life.now % 2 != 0) return;
		float s = (float) o.rope.dir.x, a = rest ? 0.35f : (float) (Math.PI * 2 * k / TURN);              // (hanging down at 0: that's when it goes under)
		((DisplayAccess) e).bm$setInterpolationDelay(0);
		((DisplayAccess) e).bm$setTransformation(new Transformation(new Vector3f(), new Quaternionf().rotateX(a), new Vector3f(s, s, s), new Quaternionf()));
	}
}
