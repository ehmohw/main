package net.blackmarket.companion.life;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.blackmarket.companion.body.Crew;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * PRANKS, AND GETTING EVEN. The owner: "Would love if followers could play pranks on each other whilst in their homes or if idle while tagging along with the player", and of what was suggested: "do 2, 4, 6, 7, 8, 9. Implement grudges."
 *   frame  somebody's picture, upside down (they find it, and put it right)          page  a page in somebody's book, passing itself off as theirs (Diary: they cross it out)
 *   boo    crept up on    back  "there's something on your back"    copy  walked behind, just the way it walks    snow  a snowball from nobody; everybody looks at Bender
 * Whoever it was done to doesn't forget: a day or two later they get their own back, and that's that settled. Nothing of a player's is touched but to turn a picture, and that's turned back; nobody's bond is any the worse. Words: pranks.txt.
 */
final class Pranks {
	private Pranks() {}

	/** how fond each is of it (anybody will get their own back) */
	private static final Map<String, Integer> WILL = Map.ofEntries(Map.entry("pearlq", 6), Map.entry("cecil", 6), Map.entry("emma", 5), Map.entry("kettle", 5), Map.entry("tul", 4), Map.entry("glitch", 4), Map.entry("gem", 4), Map.entry("ashur", 4), Map.entry("gdoodle", 4),
		Map.entry("bender", 3), Map.entry("nia", 3), Map.entry("celi", 2), Map.entry("pearl", 2), Map.entry("capshun", 2), Map.entry("neighbor", 2), Map.entry("kw", 2), Map.entry("vexis", 1), Map.entry("apo", 1), Map.entry("leo", 1), Map.entry("fract", 3), Map.entry("galax", 5), Map.entry("patch", 5), Map.entry("axel", 4), Map.entry("gameboy", 4), Map.entry("aristo", 3), Map.entry("emerson", 2), Map.entry("axiom", 1), Map.entry("vivi", 3), Map.entry("allie", 4), Map.entry("zib", 2), Map.entry("steve", 3));
	private static final List<String> LIVE = List.of("boo", "back", "copy", "snow");

	private static final class Grudge { String owner, of, on; long day; }
	private static List<Grudge> grudges = new ArrayList<>();
	private static Path file; private static boolean dirty;
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private static final class Act { String kind; ServerPlayer p; Life.S a, b; int stage, at = Life.now, since = Life.now, steps; boolean held, pay, home; Rooms.Live la, lb; ItemFrame frame; BlockPos book; }
	private static final Map<UUID, Act> ON = new HashMap<>();
	private static final Map<UUID, Integer> NEXT = new HashMap<>();
	/** a picture that's been turned: what it was, whose it is, and who did it */
	private record Turned(ItemFrame f, int was, Rooms.Live of, String by, int at) {}
	private static final List<Turned> TURNED = new ArrayList<>();

	static void load(MinecraftServer s) {
		file = s.getWorldPath(LevelResource.ROOT).resolve("data").resolve("bmcompanion_pranks.json"); grudges = new ArrayList<>(); dirty = false;
		try { if (Files.exists(file)) { Grudge[] g = GSON.fromJson(Files.readString(file), Grudge[].class); if (g != null) grudges.addAll(List.of(g)); } } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: grudges didn't load: {}", e.toString()); }
	}
	static void save() {
		if (!dirty || file == null) return;
		try { Files.createDirectories(file.getParent()); Files.writeString(file, GSON.toJson(grudges)); dirty = false; } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: grudges didn't save: {}", e.toString()); }
	}
	static void stopping() { for (Turned t : List.copyOf(TURNED)) back(t); TURNED.clear(); ON.clear(); NEXT.clear(); save(); }

	private static void back(Turned t) { if (t.f.isAlive() && !t.f.getItem().isEmpty()) t.f.setRotation(t.was); }
	private static String name(Life.S st) { return Rooms.info(st.r.key) == null ? st.r.key : Rooms.info(st.r.key).name(); }
	private static String line(Life.S who, String key, Life.S other) { String w = Dangers.word(who.r.key, key); return w == null ? null : w.replace("{other}", name(other)); }
	private static long day(ServerLevel lv) { return Rooms.day(lv); }

	// ------------------------------------------------------------------------------------------------ when
	/** (Life, each second) */
	static void tick(MinecraftServer s) {
		found();
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			if (ON.containsKey(p.getUUID()) || p.isSpectator()) continue;
			int next = NEXT.computeIfAbsent(p.getUUID(), u -> Life.now + 2400 + Rooms.rnd(3600));
			if (Life.now < next || Chatter.hushed(p) || !Chatter.quiet(p)) continue;
			NEXT.put(p.getUUID(), Life.now + 200);
			if (pick(p, null, false)) NEXT.put(p.getUUID(), Life.now + 9000 + Rooms.rnd(9000));
		}
		if (Life.now % 6000 < 20) save();
	}

	/** (/bmcompanion prank) one now, of that kind */
	static boolean now(ServerPlayer p, String kind) { return !ON.containsKey(p.getUUID()) && pick(p, kind, true); }
	/** (/bmcompanion prank even) everybody who's owed one, today */
	static int due(ServerPlayer p) { int n = 0; for (Grudge g : grudges) if (g.owner.equals(p.getUUID().toString())) { g.day = -1; n++; } NEXT.put(p.getUUID(), Life.now); return n; }

	private static boolean pick(ServerPlayer p, String want, boolean now) {
		if (!(p.level() instanceof ServerLevel lv)) return false;
		String me = p.getUUID().toString();
		// ---- out with you, when you're not going anywhere; and at home
		List<Life.S> out = new ArrayList<>();
		if (now || Life.now - Life.player(p).idleSince > 200) for (Life.S st : Life.crew(p)) if (about(st) && st.f.distanceTo(p) < 14) out.add(st);
		Map<Rooms.Live, Life.S> in = new LinkedHashMap<>();
		for (Rooms.Live l : Rooms.LIVE.values()) {
			Life.S st = l.host == null ? null : Life.STATES.get(l.host);
			if (st == null || !l.r.owner.equals(me) || l.host.level() != lv || l.host.distanceTo(p) > 40 || st.lying != 0 || Life.now < st.rising || RoomDays.sick(l, lv) || Rooms.dread(lv.getServer(), lv) || RoomLife.party(l) != null || l.homing || !l.h.moved || Quiet.on(l) || Zoomies.in(st)) continue;
			in.put(l, st);
		}
		// ---- somebody that's owed one, first
		for (Grudge g : grudges) {
			if (!g.owner.equals(me) || g.day > day(lv)) continue;
			Life.S a = null, b = null; boolean home = false;
			for (Life.S st : out) { if (st.r.key.equals(g.of)) a = st; if (st.r.key.equals(g.on)) b = st; }
			if (a == null || b == null) { a = b = null; home = true; for (var e : in.entrySet()) if (idle(e.getKey(), e.getValue())) { if (e.getValue().r.key.equals(g.of)) a = e.getValue(); if (e.getValue().r.key.equals(g.on)) b = e.getValue(); } }
			if (a == null || b == null || a.f.distanceTo(b.f) > 12) continue;
			List<String> k = new ArrayList<>(LIVE); Collections.shuffle(k);
			for (String x : k) if (start(p, lv, x, a, b, null, null, home, true)) { grudges.remove(g); dirty = true; return true; }
		}
		List<Object[]> can = new ArrayList<>();                                                  // (kind, a, b, la, lb, home)
		for (Life.S a : out) for (Life.S b : out) if (a != b) for (String k : LIVE) can.add(new Object[] { k, a, b, null, null, false });
		for (var x : in.entrySet()) for (var y : in.entrySet()) {
			Rooms.Live la = x.getKey(), lb = y.getKey();
			if (la == lb) continue;
			boolean guest = lb.id.equals(la.visiting) && la.arrived, share = la.visiting == null && lb.scan != null && lb.scan.cells.contains(la.host.blockPosition());
			if ((guest || share && la.task.isEmpty()) && x.getValue().moveTo == null) { can.add(new Object[] { "frame", x.getValue(), y.getValue(), la, lb, true }); can.add(new Object[] { "page", x.getValue(), y.getValue(), la, lb, true }); }
			if (idle(la, x.getValue()) && idle(lb, y.getValue()) && la.host.distanceTo(lb.host) < 9) for (String k : LIVE) can.add(new Object[] { k, x.getValue(), y.getValue(), la, lb, true });
		}
		if (!now) can.removeIf(o -> !Habits.may(p.getUUID(), ((Life.S) o[1]).r.key, "prank") || !Habits.may(p.getUUID(), ((Life.S) o[1]).r.key, "prank[" + o[0] + "]"));
		can.removeIf(o -> want != null && !want.equals(o[0]) || !now && !WILL.containsKey(((Life.S) o[1]).r.key));
		Collections.shuffle(can);
		if (!now) can.sort(Comparator.comparingDouble(o -> -WILL.get(((Life.S) o[1]).r.key) * Math.random()));
		for (Object[] o : can) if (start(p, lv, (String) o[0], (Life.S) o[1], (Life.S) o[2], (Rooms.Live) o[3], (Rooms.Live) o[4], (boolean) o[5], false)) { String who = ((Life.S) o[1]).r.key; Habits.did(p.getUUID(), who, "prank"); Habits.did(p.getUUID(), who, "prank[" + o[0] + "]"); return true; }
		return false;
	}
	/** nothing on that can't wait: they've generally wandered off to something small, with you standing about. (One that's sat down has a while of it first. But they sit as long as you stand about, so if that never
	 *  counted, nobody'd ever be pranked, nor anybody get even) */
	private static boolean about(Life.S st) {
		if (Life.free(st)) return st.lying == 0;
		return (st.act.equals("wander") || Life.now - st.begun > 400 && Set.of("haunt", "seat").contains(st.act)) && st.lying == 0 && Life.now >= st.rising && !Life.busy(st) && st.f.getTarget() == null && !st.f.isPassenger() && !st.f.entityTags().contains(Trance.TAG);
	}
	private static void take(Life.S st) { if (!st.act.isEmpty()) Life.end(st); Life.begin(st, "prank", 0); st.moveTo = null; st.moveToE = null; }
	private static boolean idle(Rooms.Live l, Life.S st) { return l.visiting == null && l.task.isEmpty() && Life.free(st) && st.moveTo == null; }

	// ------------------------------------------------------------------------------------------------ doing it
	private static boolean start(ServerPlayer p, ServerLevel lv, String kind, Life.S a, Life.S b, Rooms.Live la, Rooms.Live lb, boolean home, boolean pay) {
		Act x = new Act(); x.kind = kind; x.p = p; x.a = a; x.b = b; x.la = la; x.lb = lb; x.home = home; x.pay = pay;
		switch (kind) {
			case "frame" -> {
				List<ItemFrame> fs = new ArrayList<>(lb.scan.hung);
				fs.removeIf(f -> !f.isAlive() || f.getItem().isEmpty() || Rooms.who(f.getItem()) != null || f.getItem().is(net.minecraft.world.item.Items.FILLED_MAP) || f.entityTags().contains("bm.ff") || f.isInvulnerable() || TURNED.stream().anyMatch(t -> t.f == f));
				if (fs.isEmpty()) return false;
				x.frame = fs.get(Rooms.rnd(fs.size()));
				if (!to(lb, a, x.frame.blockPosition())) return false;
			}
			case "page" -> {
				for (BlockPos q : lb.scan.lecterns) if (lv.getBlockEntity(q) instanceof LecternBlockEntity e && Rooms.mine(lb, e.getBook()) && lb.h.book != null && lb.h.book.size() > 1 && lb.h.book.stream().allMatch(z -> z.by.isEmpty() || z.cut)) x.book = q;
				if (x.book == null || !to(lb, a, x.book)) return false;
			}
			case "back" -> { if (!Dangers.has(a.r.key, "pr.hey")) return false; take(a); take(b); Life.go(a, b.f, 1.9, 0.6); }
			case "boo" -> { take(a); take(b); Life.go(a, behind(b, 1.1), 0.5, 0.42); }
			case "copy" -> { if (b.r.kind.equals("fish")) return false; take(a); take(b); Life.go(a, behind(b, 1.5), 0.5, 0.6); }
			default -> { double d = a.f.distanceTo(b.f); if (d < 2.4 || d > 13 || !a.f.hasLineOfSight(b.f)) return false; take(a); take(b); }
		}
		if ((kind.equals("frame") || kind.equals("page")) && la != null && la.visiting == null) { Vec3 to = a.moveTo; Life.begin(a, "prank", 0); a.moveTo = to; x.held = true; }      // (its mind's made up: nothing else now)
		ON.put(p.getUUID(), x);
		return true;
	}
	private static boolean to(Rooms.Live l, Life.S a, BlockPos at) {
		BlockPos best = null; double bd = 9;
		for (BlockPos s : l.scan.stands) { double d = s.distSqr(at); if (d < bd) { bd = d; best = s; } }
		if (best == null) return false;
		Life.go(a, Vec3.atBottomCenterOf(best), 0.6, 0.5);
		return true;
	}
	private static Vec3 behind(Life.S b, double d) { double y = Math.toRadians(b.f.yBodyRot); return b.f.position().add(Math.sin(y) * d, 0, -Math.cos(y) * d); }

	/** (Life, every tick) */
	static void run() {
		if (ON.isEmpty()) return;
		for (var e : List.copyOf(ON.entrySet())) {
			Act x = e.getValue();
			boolean quiet = x.kind.equals("frame") || x.kind.equals("page");
			boolean off = !x.a.f.isAlive() || !x.b.f.isAlive() || x.a.f.isRemoved() || x.b.f.isRemoved() || x.a.f.level() != x.b.f.level() || x.a.f.getTarget() != null || x.b.f.getTarget() != null || x.p.isRemoved() || x.a.lying != 0 || Life.now - x.since > 700
				|| x.held && !x.a.act.equals("prank") || !quiet && (!x.a.act.equals("prank") || !x.b.act.equals("prank")) || !x.home && x.a.f.distanceTo(x.p) > 24;
			if (off) { if (Boolean.getBoolean("bmcompanion.debug")) net.blackmarket.companion.BMCompanion.LOG.info("PRANK OFF {} {}/{} at {}: {} / {}", x.kind, x.a.r.key, x.b.r.key, Life.now - x.since, x.a.act, x.b.act); ON.remove(e.getKey()); if (x.held) over(x.a); if (!quiet) { over(x.a); over(x.b); } continue; }
			int t = Life.now - x.at;
			try { if (step(x, t)) { ON.remove(e.getKey()); if (x.held) over(x.a); if (!quiet) { over(x.a); over(x.b); } } }
			catch (Exception z) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: a prank", z); ON.remove(e.getKey()); over(x.a); over(x.b); }
		}
	}
	/** there's one on, about this player */
	static boolean on(ServerPlayer p) { return ON.containsKey(p.getUUID()); }
	/** it's up to something, or it's about to have something done to it */
	static boolean in(Life.S st) { for (Act x : ON.values()) if (x.a == st || x.b == st) return true; return false; }
	private static void over(Life.S st) { if (st.act.equals("prank")) Life.end(st); }
	private static void next(Act x) { x.stage++; x.at = Life.now; }
	private static void look(Life.S st, net.minecraft.world.entity.Entity at, int t) { st.lookId = at.getId(); st.lookUntil = Life.now + t; }
	private static void turn(Life.S st, net.minecraft.world.entity.Entity at) { Vec3 d = at.position().subtract(st.f.position()); float y = (float) Math.toDegrees(Math.atan2(-d.x, d.z)); st.f.setYRot(y); st.f.setYBodyRot(y); st.f.setYHeadRot(y); }

	/** true: that's it done */
	private static boolean step(Act x, int t) {
		Life.S a = x.a, b = x.b;
		ServerLevel lv = (ServerLevel) a.f.level();
		switch (x.kind) {
			case "frame", "page" -> {
				if (x.stage == 0) {
					if (a.moveTo != null && t < 240) return false;
					BlockPos at = x.frame != null ? x.frame.blockPosition() : x.book;
					if (a.f.position().distanceTo(Vec3.atCenterOf(at)) > 3.4) return true;                 // (somebody called it away)
					Life.gesture(a.f, "scribble", 26, -1); Life.face(a.f, a.r, "happy", 80);
					next(x);
				} else if (t == 14) {
					if (x.frame != null) {
						if (!x.frame.isAlive() || x.frame.getItem().isEmpty()) return true;
						int was = x.frame.getRotation(); x.frame.setRotation((was + 4) % 8);
						TURNED.add(new Turned(x.frame, was, x.lb, a.r.key, Life.now));
						Life.at(a.f, "playsound minecraft:entity.item_frame.rotate_item neutral @a[distance=..12] ~ ~ ~ 0.7 0.9");
					} else {
						Diary.forge(x.lb, a.r.key, line(a, "pr.fake", b));
						Rooms.put(lv, x.lb, x.book, Life.player(x.p).pron);
						grudge(x);
					}
				} else if (t > 30) return true;
			}
			case "boo" -> {
				if (x.stage == 0) {
					if (a.moveTo != null && t < 260) { if (t % 10 == 0) a.moveTo = behind(b, 1.1); if (a.f.distanceTo(b.f) > 1.5) return false; }
					if (a.f.distanceTo(b.f) > 2.4) return true;
					a.moveTo = null; turn(a, b.f);
					Life.gesture(a.f, "cheer", 24, b.f.getId()); Life.at(a.f, "playsound minecraft:entity.player.attack.sweep neutral @a[distance=..12] ~ ~ ~ 0.4 1.6");
					next(x);
				} else if (t == 5) {
					boolean calm = b.r.key.equals("leo") || b.r.key.equals("omega");
					Life.gesture(b.f, calm ? "nod" : "flinch", 24, -1);
					if (!calm) { b.f.setDeltaMovement(b.f.getDeltaMovement().add(0, 0.32, 0)); b.f.needsSync = true; }
					Life.face(b.f, b.r, calm ? "smile" : "surprised", 140); look(b, a.f, 140);
					RoomDays.owe(x.p, b.f, b.r.key, null, "surprised", line(b, "pr.eek", a));
				} else if (t == 30) { if (!b.r.key.equals("leo")) turn(b, a.f); Life.gesture(a.f, "laugh", 40, -1); }
				else if (t == 80) { done(x); return true; }
			}
			case "back" -> {
				if (x.stage == 0) {
					if (a.moveTo != null && t < 200) return false;
					if (a.f.distanceTo(b.f) > 3.4) return true;
					a.moveTo = null; turn(a, b.f); look(a, b.f, 200); look(b, a.f, 40);
					Life.gesture(a.f, "point", 40, b.f.getId());
					RoomDays.owe(x.p, a.f, a.r.key, null, "", line(a, "pr.hey", b));
					next(x);
				} else if (t == 50 || t == 78) { Life.gesture(b.f, "spin", 24, -1); if (t == 50) Life.face(b.f, b.r, "surprised", 90); }
				else if (t == 106) { Life.face(b.f, b.r, "worried", 100); look(b, a.f, 120); RoomDays.owe(x.p, b.f, b.r.key, null, "", line(b, "pr.back", a)); Life.gesture(a.f, "laugh", 40, -1); }
				else if (t == 170) { done(x); return true; }
			}
			case "copy" -> {
				if (x.stage == 0) { if (a.moveTo != null && t < 90) return false; next(x); return false; }
				if (x.stage == 1) {
					if (b.moveTo == null && x.steps < 2) { x.steps++; Vec3 to = x.home && x.lb != null ? Rooms.spot(x.lb) : Idle.near(lv, b.f.position(), 3, 6); if (to != null) Life.go(b, to, 0.6, 0.5); }
					if (t % 4 == 0 && a.f.distanceTo(b.f) > 1.2) Life.go(a, behind(b, 1.3), 0.4, 0.55);
					if (t % 40 == 20) Life.face(a.f, a.r, "happy", 60);
					if ((b.moveTo != null || x.steps < 2) && t < 200) return false;
					b.moveTo = null; a.moveTo = null; turn(b, a.f); look(b, a.f, 140); look(a, b.f, 140);
					Life.face(b.f, b.r, "surprised", 60); Life.gesture(a.f, "lookup", 30, -1);                // (who, me?)
					next(x);
				} else if (t == 16) RoomDays.owe(x.p, b.f, b.r.key, null, "", line(b, "pr.copy", a));
				else if (t == 80) { done(x); return true; }
			}
			default -> {
				if (x.stage == 0) { turn(a, b.f); Life.gesture(a.f, "lunge", 14, b.f.getId()); Away.snowball(a, b.f); next(x); }
				else if (t == 7) Life.gesture(a.f, "lookup", 60, -1);                                         // (whistling, nearly)
				else if (t == 24) {
					Life.gesture(b.f, "flinch", 20, -1); Life.face(b.f, b.r, "surprised", 120); Life.particles(b.f, "minecraft:item_snowball", 12);
					RoomDays.owe(x.p, b.f, b.r.key, null, "surprised", line(b, "pr.snow", a));
					Life.S dog = null; for (Life.S o : Life.crew(x.p)) if (o.r.key.equals("bender")) dog = o;
					for (Life.S o : Life.crew(x.p)) if (o != dog && o.lying == 0) look(o, dog != null ? dog.f : a.f, 100);
					look(b, dog != null ? dog.f : a.f, 100);
					if (dog != null && dog != a) Life.gesture(dog.f, "tilt", 40, -1);
				} else if (t == 110) { done(x); return true; }
			}
		}
		return false;
	}

	/** its own word on it; and whoever it was done to remembers (unless this was them getting even) */
	private static void done(Act x) {
		RoomDays.owe(x.p, x.a.f, x.a.r.key, null, "happy", line(x.a, x.pay ? "pr.pay" : "pr.did", x.b));
		Life.face(x.a.f, x.a.r, "happy", 100);
		if (!x.pay) grudge(x);
		java.util.UUID o = x.p.getUUID();                                                       // (friends laugh about it. Somebody you hardly know's another matter)
		if (x.pay || Hearts.friends(o, x.a.r.key, x.b.r.key) >= Hearts.FRIENDS) Ties.closer(o, x.a, x.b, 3); else Ties.sour(o, x.a.r.key, x.b.r.key, 8);
	}
	private static void grudge(Act x) { grudge(x.p.getUUID().toString(), x.b.r.key, x.a.r.key, day((ServerLevel) x.a.f.level())); }
	private static void grudge(String owner, String of, String on, long day) {
		if (!Life.chance(0.8) || grudges.stream().anyMatch(g -> g.owner.equals(owner) && g.of.equals(of) && g.on.equals(on))) return;
		Grudge g = new Grudge(); g.owner = owner; g.of = of; g.on = on; g.day = day + 1 + Rooms.rnd(2);
		grudges.add(g); dirty = true;
	}

	/** a picture that's upside down: seen, puzzled over, and put right */
	private static void found() {
		for (Turned t : List.copyOf(TURNED)) {
			if (!t.f.isAlive() || t.f.getItem().isEmpty() || t.f.getRotation() != (t.was + 4) % 8) { TURNED.remove(t); continue; }      // (you've seen to it)
			int n = Life.now - t.at;
			Life.S st = t.of.host == null ? null : Life.STATES.get(t.of.host);
			if (n > 9000) { back(t); TURNED.remove(t); continue; }
			if (n < 500 || st == null || !(st.f.level() instanceof ServerLevel lv)) continue;
			if (st.act.equals("found")) {
				if (st.moveTo != null && Life.now - st.risen < 240) continue;
				st.f.getLookControl().setLookAt(Vec3.atCenterOf(t.f.blockPosition()));
				Life.gesture(st.f, "tilt", 50, -1); Life.face(st.f, st.r, "surprised", 120);
				if (lv.getNearestPlayer(st.f, 16) instanceof ServerPlayer p) RoomDays.owe(p, st.f, st.r.key, "pr.frame", "");
				back(t); TURNED.remove(t);
				Life.at(st.f, "playsound minecraft:entity.item_frame.rotate_item neutral @a[distance=..12] ~ ~ ~ 0.7 1.1");
				grudge(t.of.r.owner, t.of.r.key, t.by, day(lv));
				st.act = ""; st.moveTo = null;
				return;
			}
			if (!idle(t.of, st) || !to(t.of, st, t.f.blockPosition())) continue;
			Vec3 at = st.moveTo; Life.begin(st, "found", 0); Life.go(st, at, 0.6, 0.55); st.risen = Life.now;
		}
	}
}
