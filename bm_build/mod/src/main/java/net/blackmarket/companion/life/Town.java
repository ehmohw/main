package net.blackmarket.companion.life;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * THE HOUSEHOLD. What the ones at home do together, and when: some are up with the lark and some lie in; whoever can cook does, and people turn up; two friends have something on the go for days, till it's up on the wall; everybody has a birthday, once in a hundred
 * days; every seventh evening's game night; and a place is kept for a friend who's out. Each is a get-together (RoomLife.Party) that people are asked round to (Asked), so they walk there, and talk, as they would on any visit.
 * What goes on between them is Ties; what they've heard, News. Kept with the world: data/bmcompanion_town.json. Words: ties.txt (ry.*, pj.*, tr.*, as.*).
 */
final class Town {
	private Town() {}

	static final class Project { String a, b, what; int step; long day = -1; }
	static final class House { int chain; Set<String> chained = new java.util.HashSet<>();        /* (Duel: wins in a row, and who with) */
		long hunt = -1;                                   /* (Hunters: not before this day) */
		 Week.Plan plan; List<News.Item> news = new ArrayList<>(); List<Project> projects = new ArrayList<>(); Map<String, Long> did = new HashMap<>(); long day = -1; Map<String, Integer> habits = new HashMap<>(); long habitDay = -1, habitAt; }
	private static final class Data { Map<String, House> houses = new HashMap<>(); }
	private static Data data = new Data();
	private static Path file; static boolean dirty;
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	static House of(UUID p) { return data.houses.computeIfAbsent(p.toString(), k -> new House()); }
	static void touch() { dirty = true; }

	static void load(MinecraftServer s) {
		file = s.getWorldPath(LevelResource.ROOT).resolve("data").resolve("bmcompanion_town.json"); data = new Data(); dirty = false;
		try { if (Files.exists(file)) { Data d = GSON.fromJson(Files.readString(file), Data.class); if (d != null && d.houses != null) data = d; } } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: the household didn't load: {}", e.toString()); }
	}
	static void save() {
		if (!dirty || file == null) return;
		net.blackmarket.companion.Perf.writeAtomic(file, GSON.toJson(data));
		dirty = false;
	}
	static void stopping() { Arms.stopping(); ASKED.clear(); Holidays.stopping(); Outlook.stopping(); Outside.stopping(); Concert.stopping(); Baking.stopping(); Villainy.stopping(); Tidy.stopping(); Band.stopping(); Nights.stopping(); Tricks.stopping(); Trimmings.stopping(); HomeWear.stopping(); Week.stopping(); Welcome.stopping(); News.stopping(); Habits.stopping(); Size.stopping(); Quiet.stopping(); Zoomies.stopping(); Lounge.stopping(); Care.stopping(); Duo.stopping(); Team.stopping(); March.stopping(); save(); }

	// ------------------------------------------------------------------------------------------------ up with the lark, or not
	private static final Set<String> LARKS = Set.of("fract", "galax", "leo", "dennis", "pistachio", "chef", "ava", "lightbringer", "vexis", "capshun", "bender", "gdoodle", "emerson", "axel", "axiom", "allie", "vivi", "steve"), OWLS = Set.of("zib", "cecil", "pearlq", "celi", "kw", "nia", "neighbor", "glitch", "henry", "tul", "apo", "keeper", "demo", "gameboy", "aristo", "patch");
	/** (Rooms) is it time this one was in bed? */
	static boolean abed(ServerLevel lv, Rooms.Live l) {
		long t = lv.getServer().overworld().getDefaultClockTime() % 24000L;
		int own = Math.floorMod(l.r.key.hashCode(), 500);
		long bed = LARKS.contains(l.r.key) ? 12800 : OWLS.contains(l.r.key) ? 14800 + own : 13000 + own, up = LARKS.contains(l.r.key) ? 22300 + own : OWLS.contains(l.r.key) ? 1200 + own : 23000 + own;
		if (Ties.feels(UUID.fromString(l.r.owner), l.r.key).equals("tired")) bed = 12800;
		if (Holidays.up(UUID.fromString(l.r.owner))) return false;                                   // (nobody goes to bed before midnight)
		return up > 12000 ? t >= bed && t < up : t >= bed || t < up;
	}

	// ------------------------------------------------------------------------------------------------ birthdays
	static final int YEAR = 100;
	private static final List<String> BORN = List.of("bender", "cecil", "gem", "nia", "leo", "fishy", "ava", "kettle", "apo", "dennis", "keeper", "celi", "bones", "tul", "pistachio", "vexis", "emma", "chef", "omega", "ashur", "henry", "demo", "neighbor", "bloo", "pearl", "lightbringer", "capshun", "kw", "pearlq", "glitch", "sovereign", "gdoodle", "emerson", "axel", "gameboy", "aristo", "axiom", "patch", "allie", "steve", "vivi", "fract", "galax", "zib");
	/** days till its birthday (0: it's today); -1: it hasn't one */
	static int birthday(String key) { int i = BORN.indexOf(key); return i < 0 ? -1 : (int) Math.floorMod(i * 3 + 4 - Ties.today(), (long) YEAR); }
	private static boolean known(UUID p, String key) { Bonds.Memo m = Bonds.peek(p, key); return m != null && (m.met >= 0 || m.greeted); }
	/** (Touch) given something on its birthday */
	static void present(ServerPlayer p, Life.S st) {
		if (birthday(st.r.key) != 0) return;
		Memory.gain(st, 15); Hearts.feel(st, 25);
		Duo.later(40, () -> { if (st.f.isAlive()) { Speech.note(p, st.f, Component.literal("+15 bond: it's their birthday").withColor(0xFFE066)); Life.particles(st.f, "minecraft:firework", 8); } });
	}

	// ------------------------------------------------------------------------------------------------ asked round
	private static final class Asked { Rooms.Live host, star; String kind; List<Rooms.Live> who = new ArrayList<>(); Project pr; boolean here; int since = Life.now; }
	private static final boolean DEBUG = Boolean.getBoolean("bmcompanion.debug");
	private static final List<Asked> ASKED = new ArrayList<>();
	/** (Rooms.callOn) they've been asked: it isn't one of the day's two visits, and there's room for more than one */
	static boolean asking;

	static String last = "";
	/** it's having people round, or it's been asked somewhere */
	static boolean expecting(Rooms.Live l) { for (Asked a : ASKED) if (a.host == l || a.who.contains(l)) return true; return false; }
	/** (Rooms.live) there's somebody here for something, and it's about to start: nothing new now */
	static boolean ready(Rooms.Live l) { for (Asked a : ASKED) if (a.here && (a.host == l || a.who.contains(l) && l.visiting == null && inside(l, a.host)) && (a.who.stream().anyMatch(o -> inside(o, a.host)))) return true; return false; }
	/** one of these get-togethers of its own */
	static boolean busy(String kind) { return Set.of("meal", "project", "bday", "gifts", "newyear", "band", "trick", "ghost", "pillow", "spa", "bake").contains(kind); }
	static boolean idle(Rooms.Live l) { return l.host != null && l.host.isAlive() && l.scan != null && !l.scan.stands.isEmpty() && l.visiting == null && Life.STATES.get(l.host) instanceof Life.S st && Duo.able(st); }
	/** it could come, once it's finished what it's at */
	static boolean could(Rooms.Live l) { return l.host != null && l.host.isAlive() && l.scan != null && !l.scan.stands.isEmpty() && l.visiting == null && !l.homing && Quiet.why(l).isEmpty() && !(Life.STATES.get(l.host) instanceof Life.S z && Zoomies.in(z)) && !l.task.startsWith("ft:") && !Set.of("sleep", "dread", "dm:walk", "ac:stay", "ac:cook", "ac:floor", "ac:stars", "ac:expect").contains(l.task) && RoomLife.party(l) == null && Life.STATES.get(l.host) instanceof Life.S st && st.lying == 0 && Life.now >= st.rising && !Trance.active(l.host) && !FootSpa.active(l.host); }
	static boolean near(Rooms.Live a, Rooms.Live b) {
		if (!a.r.dim.equals(b.r.dim)) return false;
		var p = b.scan.stands.get(0); var q = a.host.blockPosition();
		long dx = p.getX() - q.getX(), dz = p.getZ() - q.getZ();
		int dy = Math.abs(p.getY() - q.getY());
		// Cylinder check so multi-story mansions and across-town neighbors (up to 160 blocks) can visit with zero chunk loading
		return dx * dx + dz * dz <= 160L * 160L && dy <= 128;
	}
	/** (Week) who's asked before the others; below nothing, not at all */
	static java.util.function.ToIntFunction<Rooms.Live> first;
	private static boolean ask(ServerLevel lv, Rooms.Live host, String kind, int most, Rooms.Live only, Project pr) {
		if (RoomLife.humanParty(kind) && RoomLife.petLike(host.r.key)) return false;
		if (Quiet.on(host)) return false;
		for (Asked x : ASKED) if (x.host == host || only != null && x.who.contains(only)) return false;
		UUID p = UUID.fromString(host.r.owner);
		Asked a = new Asked(); a.host = host; a.kind = kind; a.star = host; a.pr = pr;
		List<Rooms.Live> can = new ArrayList<>();
		for (Rooms.Live o : Rooms.LIVE.values()) if (o != host && (only == null || o == only) && could(o) && !(RoomLife.humanParty(kind) && RoomLife.petLike(o.r.key)) && o.r.owner.equals(host.r.owner) && !o.r.key.equals(host.r.key) && near(o, host) && !RoomDays.sick(o, lv) && !Ties.out(p, o.r.key, host.r.key) && ASKED.stream().noneMatch(x -> x.who.contains(o) || x.host == o)) can.add(o);
		var f = first; if (f != null) can.removeIf(o -> f.applyAsInt(o) < 0);
		can.sort(Comparator.comparingInt(o -> -Ties.fond(p, o.r.key, host.r.key) - (f == null ? 0 : f.applyAsInt(o))));
		for (Rooms.Live o : can) if (a.who.size() < most && a.who.stream().noneMatch(w -> Ties.out(p, w.r.key, o.r.key))) a.who.add(o);
		if (a.who.isEmpty()) return false;
		ASKED.add(a); last = ", at " + host.r.key + "'s";
		return true;
	}
	/** (Week) it needn't be doing nothing: it finishes up while they're on their way */
	static boolean invite(ServerLevel lv, Rooms.Live host, String kind, int most) { return could(host) && ask(lv, host, kind, most, null, null); }
	/** (Holidays, Band) */
	static boolean gather(ServerLevel lv, Rooms.Live host, String kind, int most) { return idle(host) && ask(lv, host, kind, most, null, null); }
	static Rooms.Live biggest(List<Rooms.Live> home) { Rooms.Live big = null; for (Rooms.Live l : home) if (idle(l) && (big == null || l.scan.stands.size() > big.scan.stands.size())) big = l; return big; }
	private static boolean inside(Rooms.Live l, Rooms.Live host) { return l.host != null && (host.scan.cells.contains(l.host.blockPosition()) || host.scan.cells.contains(l.host.blockPosition().above())); }
	/** (each second) they set off; and once they're there, or most of them, it starts */
	private static void gathering() {
		for (Asked a : List.copyOf(ASKED)) {
			int t = Life.now - a.since;
			if (a.host.host == null || !a.host.host.isAlive() || a.host.scan == null || !(a.host.host.level() instanceof ServerLevel lv) || t > 3600 || Rooms.dread(lv.getServer(), lv)) { ASKED.remove(a); continue; }
			a.who.removeIf(o -> o.host == null || !o.host.isAlive());
			int in = 0;
			for (Rooms.Live o : a.who) {
				if (inside(o, a.host) && (o.visiting == null || o.arrived)) { in++; if (o.visiting != null) o.visitAt = Math.max(o.visitAt, Life.now - 700); continue; }
				if (o.visiting == null && t % 100 < 20 && Life.STATES.get(o.host) instanceof Life.S st && Duo.able(st)) { asking = true; try { Rooms.callOn(lv, o, st, null, a.host); } finally { asking = false; } }
			}
			if (a.who.isEmpty()) { ASKED.remove(a); continue; }
			if (DEBUG && t % 200 < 20) { StringBuilder o = new StringBuilder(); for (Rooms.Live w : a.who) o.append(' ').append(w.r.key).append(inside(w, a.host) ? " in" : w.visiting != null ? " coming" : " not yet: " + w.task + "/" + (Life.STATES.get(w.host) instanceof Life.S z ? z.act : "?")); net.blackmarket.companion.BMCompanion.LOG.info("ASKED to a {} at {}'s ({}), {} ticks:{}", a.kind, a.host.r.key, a.host.task, t, o); }
			a.here = in > 0;
			if (in == 0 || in < a.who.size() && t < 1400) continue;
			boolean busy = false;                                                                 // (those who live there finish up)
			for (Rooms.Live o : a.who) if (o.visiting == null && inside(o, a.host) && !o.task.isEmpty()) { if (t > 2400 && o.task.startsWith("ac:") && could(o)) Rooms.stop(o); busy = true; }
			if (busy) continue;
			if (Life.STATES.get(a.host.host) instanceof Life.S hs && !Duo.able(hs)) { if (t > 2400 && a.host.task.startsWith("ac:") && !a.host.task.equals("ac:cook")) Rooms.stop(a.host); continue; }      // (whatever they're at, they finish it)
			if (RoomLife.meet(lv, a.host, a.kind, a.star, a.pr)) ASKED.remove(a);
		}
	}

	// ------------------------------------------------------------------------------------------------ somebody's cooking
	private static final Map<String, String> COOKS = Map.of("ava", "minecraft:pumpkin_pie", "chef", "minecraft:rabbit_stew", "celi", "minecraft:cooked_salmon");
	static String dish(String key) { return COOKS.getOrDefault(key, "minecraft:bread"); }
	static BlockPos stove(ServerLevel lv, Rooms.Live l) {
		for (BlockPos c : l.scan.cells) for (Direction d : Direction.values()) { BlockPos b = c.relative(d); String id = BuiltInRegistries.BLOCK.getKey(lv.getBlockState(b).getBlock()).getPath(); if (id.equals("furnace") || id.equals("smoker") || id.endsWith("campfire")) return b; }
		return null;
	}
	/** (5.4) somebody with an oven, who'd like to; and it asks those who're any good at it first */
	private static boolean bake(ServerLevel lv, List<Rooms.Live> home, boolean asked) {
		List<Rooms.Live> l = new ArrayList<>(home); l.removeIf(x -> !idle(x) || RoomLife.petLike(x.r.key) || stove(lv, x) == null || Baking.counter(lv, x) == null || !asked && !Baking.BAKERS.contains(x.r.key) && !Life.chance(0.2)); if (l.isEmpty()) return false;
		Rooms.Live x = l.stream().filter(q -> Baking.BAKERS.contains(q.r.key)).findFirst().orElse(l.get(0)); var was = first; first = o -> Baking.BAKERS.contains(o.r.key) ? 30 : 0; try { return gather(lv, x, "bake", 3); } finally { first = was; }
	}
	private static boolean cook(ServerLevel lv, Rooms.Live l) {
		if (!COOKS.containsKey(l.r.key) || !idle(l) || Quiet.on(l) || !(Life.STATES.get(l.host) instanceof Life.S st)) return false;
		BlockPos b = stove(lv, l);
		return b != null && free(l, b) && RoomLife.cook(l, st, b);
	}
	// ---- and somebody has to do the dishes (the owner: "Followers can wash dishes at home if they have a cauldron full of water")
	/** a cauldron in its room with water in it, up to the brim (and no lid: that's the toilet) */
	static BlockPos sink(ServerLevel lv, Rooms.Live l) {
		for (BlockPos c : l.scan.cells) for (Direction d : Direction.values()) { BlockPos b = c.relative(d); var s = lv.getBlockState(b); if (s.is(net.minecraft.world.level.block.Blocks.WATER_CAULDRON) && s.getValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL) == 3 && !lid(lv, b)) return b; }
		return null;
	}
	private static boolean lid(ServerLevel lv, BlockPos b) { return lv.getBlockState(b.above()).getBlock() instanceof net.minecraft.world.level.block.TrapDoorBlock; }
	/** (the owner: "A trapdoor on top of a cauldron should be recognized as a toilet") any trapdoor, up or down, on an empty cauldron or one with water in it. Nobody washes, or does the dishes, in that */
	static BlockPos loo(ServerLevel lv, Rooms.Live l) {
		for (BlockPos c : l.scan.cells) for (Direction d : Direction.values()) { BlockPos b = c.relative(d); var s = lv.getBlockState(b); if ((s.is(net.minecraft.world.level.block.Blocks.CAULDRON) || s.is(net.minecraft.world.level.block.Blocks.WATER_CAULDRON)) && lid(lv, b)) return b; }
		return null;
	}
	/** nobody else is at it (one at a time: two got in each other's way, and both gave it up) */
	static boolean free(Rooms.Live l, BlockPos b) {
		for (Rooms.Live o : Rooms.LIVE.values()) if (o != l && (o.task.equals("ac:wash") || o.task.equals("ac:care clean") || o.task.equals("ac:care loo") || o.task.equals("ac:care teeth") || o.task.equals("ac:care cook") || o.task.equals("ac:cook")) && b.equals(o.at)) return false;
		return true;
	}
	static boolean wash(ServerLevel lv, Rooms.Live l) {
		BlockPos b = idle(l) && Life.now >= l.noSink ? sink(lv, l) : null;
		return b != null && free(l, b) && Life.STATES.get(l.host) instanceof Life.S st && RoomLife.wash(l, st, b); }
	/** (RoomLife) that's them all done, whoever's they were */
	static void washed(Rooms.Live l) { for (Rooms.Live o : Rooms.LIVE.values()) if (o == l || o.host != null && o.scan != null && o.scan.cells.contains(l.host.blockPosition())) o.dishes = 0; }
	/** (RoomLife.over) after a meal: not the cook, if there's anybody else who lives in here; and a guest stays to dry */
	private static void dishes(ServerLevel lv, Rooms.Live cook, List<Rooms.Live> who) {
		BlockPos b = sink(lv, cook);
		if (b == null) return;
		Rooms.Live w = cook, dry = null;
		for (Rooms.Live l : who) if (l != cook && l.host != null) { if (l.visiting == null) w = l; else dry = l; }
		final Rooms.Live washer = w, dryer = dry;
		Duo.later(30, () -> {
			if (washer.host == null || washer.scan == null || !wash(lv, washer)) { cook.dishes += who.size(); return; }      // (somebody'll get round to it)
			Vec3 to = dryer == null || dryer.host == null ? null : Haunts.beside(lv, b, dryer.host.position());
			if (to != null && dryer.visiting != null && Life.STATES.get(dryer.host) instanceof Life.S st) { dryer.visitAt = Math.max(dryer.visitAt, Life.now - 900); Life.go(st, to.add(dryer.host.position().subtract(to).normalize().scale(0.9)), 0.7, 0.6); RoomLife.hold(dryer, "minecraft:bowl", 420, "", false); }
		});
	}
	/** (RoomLife) it's ready */
	static void cooked(ServerLevel lv, Rooms.Live l) { ask(lv, l, "meal", 4, null, null); }

	// ------------------------------------------------------------------------------------------------ something on the go
	/** what it is; what they have in their hands; what it's called when it's done */
	private static final String[][] WORKS = { { "quilt", "white_wool", "The Quilt" }, { "play", "writable_book", "The Play (Signed by the Cast)" }, { "band", "note_block", "The Band's First Poster" }, { "kite", "paper", "The Kite" }, { "cookbook", "book", "The Cookbook" }, { "treasure map", "map", "The Treasure Map" },
		{ "model ship", "oak_boat", "The Model Ship" }, { "secret language", "ink_sac", "The Secret Dictionary" }, { "telescope", "spyglass", "The Telescope" }, { "puppet show", "armor_stand", "The Puppet Show" }, { "flower garden", "poppy", "The Best of the Flower Garden" }, { "family portrait", "painting", "The Family Portrait" } };
	static final int STEPS = 4;
	private static String[] work(Project x) { for (String[] w : WORKS) if (w[0].equals(x.what)) return w; return WORKS[0]; }
	static String look(Project x) { return "minecraft:" + work(x)[1]; }
	static Project project(UUID p, String key) { for (Project x : of(p).projects) if (x.a.equals(key) || x.b.equals(key)) return x; return null; }
	private static Rooms.Live at(UUID p, String key) { for (Rooms.Live l : Rooms.LIVE.values()) if (l.r.key.equals(key) && l.r.owner.equals(p.toString()) && l.host != null && l.scan != null) return l; return null; }

	private static Project begin(UUID p, List<Rooms.Live> home) {
		List<Rooms.Live[]> can = new ArrayList<>();
		for (Rooms.Live a : home) for (Rooms.Live b : home) if (a.r.key.compareTo(b.r.key) < 0 && near(a, b) && Ties.fond(p, a.r.key, b.r.key) >= Hearts.FRIENDS && project(p, a.r.key) == null && project(p, b.r.key) == null && Hearts.known(a.r.key) && Hearts.known(b.r.key)) can.add(new Rooms.Live[] { a, b });
		if (can.isEmpty()) return null;
		Rooms.Live[] c = can.get(Rooms.rnd(can.size()));
		Project x = new Project(); x.a = c[0].r.key; x.b = c[1].r.key;
		House h = of(p); List<String[]> w = new ArrayList<>(List.of(WORKS)); w.removeIf(z -> h.did.containsKey("made:" + z[0]) && h.did.get("made:" + z[0]) > Ties.today() - 40 || h.projects.stream().anyMatch(q -> q.what.equals(z[0])));
		x.what = (w.isEmpty() ? WORKS[Rooms.rnd(WORKS.length)] : w.get(Rooms.rnd(w.size())))[0];
		h.projects.add(x); dirty = true;
		return x;
	}
	/** (RoomLife.over) */
	static void eaten(ServerLevel lv, Rooms.Live cook, List<Rooms.Live> who) { dishes(lv, cook, List.copyOf(who)); }
	/** (RoomLife.over) a day's work done on it */
	static void worked(ServerLevel lv, Rooms.Live host, List<Rooms.Live> who, Project x) {
		UUID p = UUID.fromString(host.r.owner);
		x.step++; x.day = Ties.today(); dirty = true;
		if (x.step < STEPS) return;
		of(p).projects.remove(x); of(p).did.put("made:" + x.what, Ties.today());
		String[] w = work(x);
		Rooms.Live other = at(p, host.r.key.equals(x.a) ? x.b : x.a);
		if (!Hobbies.keep(lv, host, BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(w[1])), w[2] + ", by " + Ties.name(x.a) + " and " + Ties.name(x.b), "p" + Integer.toHexString((x.what + x.a + x.b).hashCode()), "It took them days. They're very proud of it.") && other != null) Hobbies.keep(lv, other, BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(w[1])), w[2] + ", by " + Ties.name(x.a) + " and " + Ties.name(x.b), "p" + Integer.toHexString((x.what + x.a + x.b).hashCode()), "It took them days. They're very proud of it.");
		News.add(p, "made", x.a, x.b, Set.of(x.a, x.b));
		Life.S a = null, b = null;
		for (Rooms.Live l : who) if (l.host != null && Life.STATES.get(l.host) instanceof Life.S st) { Life.particles(l.host, "minecraft:happy_villager", 6); Life.gesture(l.host, "cheer", 34, -1); Ties.feel(p, l.r.key, "buzz", "the " + x.what, 9000); if (l.r.key.equals(x.a)) a = st; if (l.r.key.equals(x.b)) b = st; }
		if (a == null || b == null) return;
		Ties.closer(p, a, b, 25);
		ServerPlayer q = lv.getServer().getPlayerList().getPlayer(p);
		if (q != null && q.level() == lv && q.distanceTo(host.host) < 16) RoomDays.owe(q, a.f, x.a, null, "happy", fill(x.a, "pj.done", x, x.b));
	}
	static String fill(String key, String what, Project x, String other) { String s = Ties.word(key, what, other); return s == null ? null : key.equals("sovereign") ? s.replace("{project}", x.what.toUpperCase(java.util.Locale.ROOT)) : key.equals("glitch") ? s.replace("{project}", x.what.toUpperCase(java.util.Locale.ROOT).replace('A', '4').replace('E', '3').replace('I', '1').replace('O', '0')) : s.replace("{project}", x.what); }
	/** (the frame's page) */
	static String page(Rooms.Live l) {
		UUID p = UUID.fromString(l.r.owner); Project x = project(p, l.r.key); int d = birthday(l.r.key);
		if (Quiet.page(l) != null) return Quiet.page(l) + (x == null ? "" : " Making a " + x.what + " with " + Ties.name(x.a.equals(l.r.key) ? x.b : x.a) + ".");
		String s = d == 0 ? "It's their birthday today!" : d > 0 && d < 8 ? "Birthday in " + d + (d == 1 ? " day." : " days.") : "", o = Ties.cross(p, l.r.key), w = Ties.why(p, l.r.key);
		if (x != null) s = (s + " Making a " + x.what + " with " + Ties.name(x.a.equals(l.r.key) ? x.b : x.a) + ".").trim();
		if (o != null) s = (s + " Not speaking to " + Ties.name(o) + ".").trim();
		String usual = Welcome.page(l); if (usual != null) s = (s + " " + usual).trim();
		if (w != null) s = (s + " " + Character.toUpperCase(w.charAt(0)) + w.substring(1) + ".").trim();
		return s.isEmpty() ? null : s;
	}

	// ------------------------------------------------------------------------------------------------ a place kept
	/** somebody who isn't there, whom one of these would keep a chair for: a friend with a room here, who's out */
	static String missing(Rooms.Live host, List<Rooms.Live> who) {
		UUID p = UUID.fromString(host.r.owner); List<String> can = new ArrayList<>();
		ServerPlayer q = Life.server.getPlayerList().getPlayer(p);
		for (Rooms.Room r : Rooms.rooms()) {
			if (!r.owner.equals(host.r.owner) || at(p, r.key) != null || who.stream().anyMatch(l -> l.r.key.equals(r.key)) || Math.abs(r.x - host.host.getX()) + Math.abs(r.z - host.host.getZ()) > 80) continue;
			if (q != null && q.level() == host.host.level() && q.distanceTo(host.host) < 24 && Life.crew(q).stream().anyMatch(s -> s.r.key.equals(r.key))) continue;      // (they're standing right there)
			if (who.stream().anyMatch(l -> Ties.fond(p, l.r.key, r.key) >= Hearts.FRIENDS)) can.add(r.key);
		}
		return can.isEmpty() ? null : can.get(Rooms.rnd(can.size()));
	}

	// ------------------------------------------------------------------------------------------------ the day
	static boolean once(House h, String what, long n) { if (h.did.getOrDefault(what, -1L) == n) return false; h.did.put(what, n); dirty = true; return true; }

	/** (Life, each second) */
	static void tick(MinecraftServer s) {
		gathering(); Holidays.tick(s); Tidy.tick(); HomeWear.tick(); Arms.tick();
		if (Life.now % 6000 < 20) save();
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			if (p.isSpectator()) continue;
			UUID id = p.getUUID();
			House h = of(id); long day = Ties.today(), t = s.overworld().getDefaultClockTime() % 24000L;
			List<Rooms.Live> home = new ArrayList<>();
			for (Rooms.Live l : Rooms.LIVE.values()) if (l.host != null && l.scan != null && !l.scan.stands.isEmpty() && l.r.owner.equals(id.toString())) home.add(l);
			if (h.day != day) {
				boolean first = h.day < 0; h.day = day; dirty = true;
				if (!first) { Ties.morning(id); News.morning(id, home.stream().map(l -> l.r.key).toList()); }
				h.projects.removeIf(x -> x.day >= 0 && x.day < day - 30);
				if (h.projects.size() < 2 && Life.chance(0.4)) begin(id, home);
			}
			if (Life.now % 60 < 20) { Ties.tick(p); News.tick(p, false); }
			Villainy.sweep();
			if (Life.now % 100 < 20) greetings(p, id, h, day);
			if (home.isEmpty() || !(home.get(0).host.level() instanceof ServerLevel lv) || Rooms.dread(s, lv) || Life.now % 40 >= 20) continue;
			Collections.shuffle(home);
			// (3.7p: the windows, the stars, your usual hour, the band, somebody who's just moved in, and the calendar)
			Welcome.tick(p, lv, home); Outlook.watch(p, lv, home); Holidays.day(p, lv, home, h, day, t);
			if (t >= 1500 && t < 11000 && Life.chance(0.2)) Welcome.warm(lv, home, false);
			if (t >= 12900 && t < 14600 && h.did.getOrDefault("stars", -1L) != day && !Holidays.up(id) && Life.chance(0.08) && Outlook.stars(p, lv, home, false)) once(h, "stars", day);
			if (t >= 6000 && t < 10000 && h.did.getOrDefault("band", -1L) != day && Life.chance(0.012)) for (Rooms.Live l : home) if (idle(l) && Band.room(lv, l) && ask(lv, l, "band", 3, null, null)) { once(h, "band", day); break; }
			if (Life.chance(0.05)) Tricks.choose(lv, home, null);
			if (t >= 3600 && t < 10000 && h.did.getOrDefault("bake", -1L) != day && Life.chance(0.014) && bake(lv, home, false)) once(h, "bake", day);
			Outside.day(p, lv, home, h, day, t);
			if (t >= 11500 && t < 14000 && h.did.getOrDefault("ghost", -1L) != day && lv.isRaining() && Life.chance(lv.isThundering() ? 0.12 : 0.012)) { Rooms.Live big = biggest(home); if (big != null && ask(lv, big, "ghost", 4, null, null)) once(h, "ghost", day); }      // (3.7r: a dark and stormy night)
			boolean breakfast = t >= 1800 && t < 3400, supper = t >= 10300 && t < 11300;
			if ((breakfast || supper) && h.did.getOrDefault("meal", -1L) != day * 2 + (supper ? 1 : 0)) for (Rooms.Live l : home) if (cook(lv, l)) { once(h, "meal", day * 2 + (supper ? 1 : 0)); break; }
			if (t >= 4000 && t < 9500) for (Project x : List.copyOf(h.projects)) if (x.day != day) { Rooms.Live a = at(id, x.a), b = at(id, x.b); if (a != null && b != null && could(a) && could(b) && ask(lv, a, "project", 1, b, x)) x.day = day; }
			if (t >= 7000 && t < 12000) for (Rooms.Live l : home) if (birthday(l.r.key) == 0 && idle(l) && h.did.getOrDefault("party:" + l.r.key, -1L) != day && ask(lv, l, "bday", 5, null, null)) { once(h, "party:" + l.r.key, day); break; }
			Week.tick(p, lv, home, h, day, t);
		}
	}

	/** a happy birthday, and the day before it a word to you: from whoever's about */
	private static void greetings(ServerPlayer p, UUID id, House h, long day) {
		if (!Chatter.quiet(p) || Rooms.night((ServerLevel) p.level())) return;
		List<Life.S> all = Ties.about(p, 12); all.removeIf(s -> !Duo.able(s));
		for (Life.S st : all) {
			if (birthday(st.r.key) != 0 || h.did.getOrDefault("bday:" + st.r.key, -1L) == day) continue;
			Life.S o = null; int n = -1000;
			for (Life.S x : all) if (x != st && !Ties.out(id, x.r.key, st.r.key)) { int k = Ties.fond(id, x.r.key, st.r.key); if (k > n) { n = k; o = x; } }
			boolean did = o != null ? wish(p, o, st) : Words.say(p, st.f, Dangers.word(st.r.key, "tr.mine"), Chatter.Kind.PACK, "happy", "hop");
			if (did) { once(h, "bday:" + st.r.key, day); return; }
		}
		if (h.did.getOrDefault("eve", -1L) == day || !Life.chance(0.2)) return;
		String who = null; for (String k : BORN) if (birthday(k) == 1 && known(id, k)) who = k;
		if (who == null) return;
		final String w = who; all.removeIf(s -> s.r.key.equals(w) || !Dangers.has(s.r.key, "tr.eve"));
		if (all.stream().anyMatch(s -> s.r.key.equals(w)) || all.isEmpty()) return;
		Life.S st = Life.pick(all);
		if (Words.say(p, st.f, Ties.word(st.r.key, "tr.eve", who), Chatter.Kind.PACK, "happy", "")) { st.lookId = p.getId(); st.lookUntil = Life.now + 100; once(h, "eve", day); }
	}
	private static boolean wish(ServerPlayer p, Life.S a, Life.S b) {
		return Duo.start(p, a, b, Ties.word(a.r.key, "tr.wish", b.r.key), Dangers.word(b.r.key, "tr.mine"), "happy", "cheer", () -> { Ties.closer(p.getUUID(), a, b, 4); Ties.feel(p.getUUID(), b.r.key, "buzz", "their birthday", 12000); Life.particles(b.f, "minecraft:firework", 8); });
	}

	/** (Hearts.thought: one of those out with you, with something on its mind) */
	static boolean thought(ServerPlayer p, List<Life.S> crew) {
		UUID id = p.getUUID(); House h = of(id); long day = Ties.today();
		List<Life.S> up = new ArrayList<>(crew); up.removeIf(s -> s.lying != 0 || s.scene != null || !Hearts.known(s.r.key));
		Collections.shuffle(up);
		for (Life.S st : up) {
			String k = st.r.key; Bonds.Memo m = Bonds.of(id, k);
			for (Life.S o : up) if (o != st && Ties.out(id, k, o.r.key) && Life.chance(0.5)) return say(p, st, Ties.word(k, "ti.out", o.r.key), "serious");
			String f = Ties.feels(id, k);
			if (f.equals("tired") && Life.chance(0.5)) { boolean y = say(p, st, Dangers.word(k, "mo.tired"), "sleepy"); if (y && !Life.busy(st)) Life.gesture(st.f, "yawn", 40, -1); return y; }
			if (f.equals("buzz") && Life.chance(0.5)) { String w = Dangers.word(k, "mo.buzz"); return say(p, st, w == null ? null : Rooms.with(w, "{what}", Ties.about(id, k).replace("their birthday", "my birthday")), "happy"); }
			if (Life.chance(0.25)) for (String e : m.moments.keySet()) if (e.startsWith("wish:") && m.moments.get(e) < day && Dangers.word("wish", e.substring(5)) instanceof String w && Dangers.word(k, "as.mem") instanceof String mem) return say(p, st, Rooms.with(mem, "{wish}", w), "happy");
			if (h.did.getOrDefault("hint", -1L) != day && Life.chance(0.3) && Hearts.wants(p, k)) { if (!say(p, st, Dangers.word(k, "as.hint"), "")) return false; once(h, "hint", day); Speech.note(p, st.f, Component.literal("their menu: What's on your mind?").withColor(0xFFB0D8)); return true; }
		}
		return false;
	}
	private static boolean say(ServerPlayer p, Life.S st, String s, String face) { st.lookId = p.getId(); st.lookUntil = Life.now + 80; return s != null && Words.say(p, st.f, s, Chatter.Kind.IDLE, face, ""); }

	// ------------------------------------------------------------------------------------------------ /bmcompanion town
	static final List<String> THINGS = List.of("haunt", "tether", "shade", "purify", "classic", "concert", "flayer", "voice", "splicer", "eliteorb", "elitetoy", "eliteown", "dna", "essence", "phase2", "shadowaway", "shadowcheck", "shadowreset", "mirecheck", "eliteaway", "shadowsun", "shadowhands", "shadowstorm", "shadow", "hunt", "quirks", "status", "week", "spa", "teaparty", "sleepover", "bookclub", "danceparty", "manners", "visit", "relax", "pajamas", "arms", "tread", "sockrun", "soar", "dirty", "socks", "tidysocks", "xmas", "halloween", "easter", "thanks", "bday", "newyear", "offseason", "today", "gifts", "present", "trick", "costume", "countdown", "window", "monster", "stars", "outside", "catch", "frisbee", "jumprope", "outread", "outnap", "clouds", "puddles", "easel", "paintmess", "flourmess", "giveround", "buddies", "buddiestag", "buddiesball", "buddiesdance", "buddiesparade", "buddiesshow", "buddiespeekaboo", "bakecake", "bakecookies", "valentine", "yoga", "laps", "garden", "picnic", "kite", "hide", "dodge", "fireflies", "marsh", "constellations", "tales", "boats", "storm", "snowfight", "snowman", "skate", "castle", "shells", "petals", "leaves", "duel", "dig", "forage", "skip", "busk", "sweep", "dust", "cleanwin", "mess", "warm", "band", "usual", "missed", "recall", "pillow", "ghost", "pets", "kin", "kindred", "nails", "zoom", "bounce", "feetup", "tummy", "hair", "blush", "lotion", "cream", "trim", "grow", "teeth", "clean", "loo", "paint", "darts", "spar", "lift", "grill", "size", "trash", "quiet", "wash", "fallout", "makeup", "cheer", "news", "hear", "cook", "project", "birthday", "eve", "gamenight", "tired", "buzz", "ask");
	static String now(ServerPlayer p, String what) {
		UUID id = p.getUUID(); House h = of(id); ServerLevel lv = (ServerLevel) p.level(); long day = Ties.today();
		List<Life.S> all = Ties.about(p, 16); all.removeIf(s -> !Hearts.known(s.r.key));
		List<Rooms.Live> home = new ArrayList<>(); for (Life.S st : all) if (Duo.live(st) != null) home.add(Duo.live(st));
		home.sort(Comparator.comparingDouble(l -> (l.scan != null && l.scan.cells.contains(p.blockPosition()) ? 0 : 1000) + l.host.distanceTo(p)));      // (those whose room you're standing in, first)
		if (what.equals("shadow")) return "shadow: " + Shadows.now(p); if (what.equals("shadowcheck")) return "shadowcheck: " + Shadows.diagnose(p); if (what.equals("mirecheck")) return "mirecheck: " + diagnoseMire(p); if (what.equals("shadowreset")) { Duel.clearCooldown(p, "duel"); Duel.clearCooldown(p, "vorn"); return "shadowreset: cleared duel & vorn cooldowns"; } if (what.equals("hunt")) return "hunt: " + Hunters.now(p);
		if (what.equals("zoom") || what.equals("bounce") || what.equals("soar")) return what + ": " + Zoomies.now(p, what.equals("bounce") ? "bed" : what.equals("soar") ? "soar" : "");
		if (!what.equals("status") && !what.equals("quiet")) { ASKED.removeIf(a -> !a.here); for (Rooms.Live l : home) RoomLife.breakUp(l); }
		if (!what.equals("status")) for (Rooms.Live l : home) if (!l.task.isEmpty() && !l.task.equals("sleep") && RoomLife.party(l) == null) Rooms.stop(l);      // (they put down whatever they're at)
		Life.S a0 = all.isEmpty() ? null : all.get(0), b0 = null; double bd = 1e9;
		for (Life.S x : all) for (Life.S z : all) if (x != z && x.f.distanceTo(z.f) < bd && (what.equals("fallout") || Duo.able(x) && Duo.able(z))) { bd = x.f.distanceTo(z.f); a0 = x; b0 = z; }
		final Life.S a = a0, b = b0;                                                              // (the two nearest each other)
		last = "";
		boolean ok = switch (what) {
			case "status" -> true;
			case "xmas", "halloween", "easter", "thanks", "bday", "newyear" -> { Holidays.force(what.equals("bday") ? "birthday" : what); h.did.keySet().removeIf(k -> k.startsWith("xyou:") || k.startsWith("xgot:") || k.startsWith("boo:") || k.startsWith("trick") || k.equals("gifts") || k.equals("newyear")); for (Rooms.Live l : home) if (Life.STATES.get(l.host) instanceof Life.S x && Duo.able(x)) RoomLife.deck(l, x); yield true; }
			case "offseason" -> { Holidays.force("none"); yield true; }
			case "today" -> { Holidays.force(""); yield true; }
			case "pets" -> Tricks.choose(lv, home, Tricks.KINDS.get(Rooms.rnd(Tricks.KINDS.size())));
			case "gifts", "trick", "band", "pillow", "ghost" -> { Rooms.Live big = what.equals("band") ? home.stream().filter(l -> idle(l) && Band.room(lv, l)).findFirst().orElse(null) : biggest(home); yield big != null && gather(lv, big, what, what.equals("gifts") ? 5 : 3); }
			case "countdown" -> { Rooms.Live big = biggest(home); h.did.remove("newyear"); yield big != null && gather(lv, big, "newyear", 5); }
			case "flayer" -> Elites.now(p, "fl");
			case "voice" -> Elites.now(p, "vo");
			case "splicer" -> Elites.now(p, "sp");
			case "eliteorb" -> Elites.force(p, 4);
			case "shadowaway" -> Shadows.now(p, true);
			case "eliteaway" -> !Elites.on(p) && Elites.rise(p, new String[] { "fl", "vo", "sp" }[Rooms.rnd(3)], true);
			case "phase2" -> Elites.turn(p) || Shadows.turn(p);
			case "elitetoy" -> Elites.force(p, 6);
			case "eliteown" -> Elites.force(p, 5);
			case "dna" -> { Life.give(p, OwnElite.dna(9)); yield true; }
			case "classic" -> { Classic.flip(p); yield true; }
			case "essence" -> { Life.give(p, OwnShadow.essence(9)); yield true; }
			case "shadowsun" -> Shadows.force(p, 4);
			case "shadowhands" -> Shadows.force(p, 9);
			case "shadowstorm" -> Shadows.force(p, 10);
			case "concert" -> Concert.now(p);
			case "quirks" -> Life.quirks(p) > 0;
			case "present" -> { boolean y = false; for (Rooms.Live l : home) { h.did.remove("xyou:" + l.r.key); if (!y) y = Holidays.yours(p, l, h); } yield y; }
			case "costume" -> { boolean y = false; for (Rooms.Live l : home) if (!y && Life.STATES.get(l.host) instanceof Life.S x) y = Holidays.boo(p, l, x); yield y; }
			case "window" -> { boolean y = false; for (Rooms.Live l : home) if (Life.STATES.get(l.host) instanceof Life.S x && Duo.able(x)) y |= Outlook.gaze(lv, l, x, true); yield y; }
			case "monster" -> { boolean y = false; for (Rooms.Live l : home) if (Life.STATES.get(l.host) instanceof Life.S x && Duo.able(x)) y |= Outlook.mob(lv, l, x); yield y; }
			case "stars" -> { boolean y = Outlook.stars(p, lv, home, true); if (y) once(h, "stars", day); yield y; }
			case "easel", "yoga", "laps", "garden", "picnic", "kite", "hide", "dodge", "fireflies", "marsh", "constellations", "tales", "boats", "storm", "snowfight", "snowman", "skate", "castle", "shells", "petals", "leaves", "duel", "dig", "forage", "skip", "busk" -> Outside.start(p, lv, home, what);
			case "paintmess", "flourmess" -> { for (Rooms.Live l : home) if (l.host != null && Life.STATES.get(l.host) instanceof Life.S x) Smudge.get(x, what.equals("paintmess") ? "paint" : "flour"); yield true; }
			case "buddies", "buddiestag", "buddiesball", "buddiesdance", "buddiesparade", "buddiesshow", "buddiespeekaboo" -> Buddies.now(p, what.substring(7));
			case "giveround" -> Baking.give(lv, home);
			case "bakecake", "bakecookies" -> { Baking.force = what.substring(4); yield bake(lv, home, true); }
			case "valentine" -> { Holidays.force("valentine"); yield true; }
			case "outside", "catch", "frisbee", "jumprope", "outread", "outnap", "clouds", "puddles" -> Outside.start(p, lv, home, switch (what) { case "outside" -> null; case "frisbee" -> "disc"; case "jumprope" -> "rope"; case "outread" -> "read"; case "outnap" -> "nap"; default -> what; });
			case "pajamas" -> Pajamas.all(p);
			case "arms" -> { boolean y = false; for (Rooms.Live l : home) y |= Arms.now(l); yield y; }
			case "relax" -> { boolean y = false; for (Rooms.Live l : home) y |= HomeWear.now(lv, l); yield y; }
			case "week", "spa", "teaparty", "sleepover", "bookclub", "danceparty" -> Week.now(p, lv, home, switch (what) { case "week" -> ""; case "teaparty" -> "tea"; case "bookclub" -> "books"; case "danceparty" -> "dance"; default -> what; });
			case "visit" -> { boolean y = false; for (Rooms.Live l : home) if (!y && idle(l) && Life.STATES.get(l.host) instanceof Life.S x) for (Rooms.Live o : home) if (!y && o != l && idle(o) && !o.r.key.equals(l.r.key) && o.scan.stands.get(0).distSqr(l.scan.stands.get(0)) > 64) { asking = true; try { y = Rooms.callOn(lv, l, x, null, o); } finally { asking = false; } } yield y; }
			case "manners" -> { boolean y = false; for (Rooms.Live l : home) if (!y && l.visiting != null && l.arrived && Rooms.LIVE.get(l.visiting) instanceof Rooms.Live o && o.host != null && Life.STATES.get(l.host) instanceof Life.S x && Life.STATES.get(o.host) instanceof Life.S z) { Manners.go(lv, l, o, x, z, p, true); y = true; } yield y; }
			case "sweep" -> { boolean y = false; for (Rooms.Live l : home) if (Life.STATES.get(l.host) instanceof Life.S x && Duo.able(x)) { Habits.forget(id, l.r.key, "ty."); y |= Tidy.go(lv, l, x, "sweep"); } yield y; }
			case "dust" -> { boolean y = false; for (Rooms.Live l : home) if (Life.STATES.get(l.host) instanceof Life.S x && Duo.able(x)) { Habits.forget(id, l.r.key, "ty."); y |= Tidy.go(lv, l, x, "dust"); } yield y; }
			case "cleanwin" -> { boolean y = false; for (Rooms.Live l : home) if (Life.STATES.get(l.host) instanceof Life.S x && Duo.able(x)) { Habits.forget(id, l.r.key, "ty."); y |= Tidy.go(lv, l, x, "window"); } yield y; }
			case "mess" -> { boolean y = false; for (Rooms.Live l : home) if (Life.STATES.get(l.host) instanceof Life.S x && !Tidy.neat(l.r.key)) { Duo.later(1, () -> { if (l.host == x.f) Tidy.drop(lv, l, x, List.of("snack", "read", "tea", "hobby").get(Rooms.rnd(4)), true); }); y = true; }   /* (a thing can't be summoned from inside a command: it's only there once that's over) */ yield y; }
			case "warm" -> { for (Rooms.Live l : home) { l.h.warmDay = day; l.h.warmBy.clear(); l.h.moved = true; } Collections.shuffle(home); yield Welcome.warm(lv, home, true); }
			case "usual" -> { boolean y = false; for (Rooms.Live l : home) if (Life.STATES.get(l.host) instanceof Life.S x && Duo.able(x)) { java.util.Arrays.fill(l.h.hours, 0); l.h.hours[(int) (lv.getServer().overworld().getDefaultClockTime() % 24000L / 3000)] = 9; y |= Welcome.expect(lv, l, x); } yield y; }
			case "missed" -> { for (Rooms.Live l : home) { l.h.missed = true; l.h.metDay = day; l.h.setDay = day; } yield !home.isEmpty(); }
			case "recall" -> { boolean y = false; for (Rooms.Live l : home) if (!y && l.scan != null && l.scan.cells.contains(p.blockPosition())) y = RoomLife.recall(lv, l); yield y; }
			case "fallout" -> b != null && Ties.sour(id, a.r.key, b.r.key, 120);
			case "makeup" -> { boolean y = false; for (Life.S x : all) for (Life.S z : all) if (!y && x != z && Ties.out(id, x.r.key, z.r.key)) y = Ties.sorry(p, x, z); yield y; }
			case "cheer" -> { if (b == null) yield false; Bonds.of(id, b.r.key).mood = -50; Bonds.of(id, b.r.key).cheered = -1; yield Ties.cheer(p, a, b); }
			case "news" -> { if (a == null) yield false; h.news.removeIf(i -> i.kind.equals("boss") && i.x.equals("Warden")); News.add(id, "boss", "Warden", "", Set.of(a.r.key)); boolean y = false; for (Life.S z : all) if (!y && z != a) y = News.tell(p, a, z); yield y; }
			case "hear" -> { News.stopping(); News.tick(p, true); yield true; }
			case "cook" -> { boolean y = false; for (Rooms.Live l : home) y |= cook(lv, l); yield y; }
			case "quiet" -> { for (Rooms.Live l : home) Quiet.put(l, "alone", 6000); yield !home.isEmpty(); }
			case "feetup", "tummy" -> { boolean y = false; for (Life.S x : all) { Rooms.Live l = Duo.live(x); if (l != null) y |= RoomLife.lounge(lv, l, x, what.equals("tummy")); else if (Duo.able(x)) y |= Lounge.out(lv, x, p); } yield y; }
			case "paint", "darts", "spar" -> { boolean y = false; for (Rooms.Live l : home) if (Life.STATES.get(l.host) instanceof Life.S x && Duo.able(x)) y |= RoomLife.practice(lv, l, x, what); yield y; }
			case "trash" -> { boolean y = false; for (Rooms.Live l : home) if (!y) y = Rooms.trash(lv, l); yield y; }
			case "size" -> { boolean y = false; for (Rooms.Live l : home) y |= Size.now(lv, l); yield y; }
			case "grill" -> { boolean y = false; for (Rooms.Live l : home) if (!y && Life.STATES.get(l.host) instanceof Life.S x && Duo.able(x) && Care.may(l, x, "cook")) y = RoomLife.care(l, x, "cook"); yield y; }
			case "hair", "blush", "lotion", "cream", "teeth", "clean", "loo", "lift" -> { boolean y = false; for (Rooms.Live l : home) if (Life.STATES.get(l.host) instanceof Life.S x && Duo.able(x) && Care.may(l, x, what)) y |= RoomLife.care(l, x, what); yield y; }
			case "nails" -> { boolean y = false; for (Rooms.Live l : home) y |= RoomShoes.soon(l); yield y; }   // [feet]
			case "kindred" -> { boolean y = false; for (Rooms.Live l : home) { Bonds.Memo m = Bonds.of(id, l.r.key); m.kindred = true; m.mood = 60; y = true; } for (Life.S x : all) if (x.owner == p) { Bonds.Memo m = Bonds.of(id, x.r.key); m.kindred = true; m.mood = 60; y = true; } yield y; }      // (an operator's: whoever's here is Kindred, and happy)
			case "kin" -> { boolean y = false; for (Life.S x : all) if (Life.free(x)) { Match.kin(x, p); y = true; } yield y; }
			case "sockrun" -> SockRun.now(p, home) != null;   // [feet]
			case "tread" -> { boolean y = false; for (Rooms.Live l : home) y |= Rack.walked(l); yield y; }   // [feet]
			case "haunt" -> Watchers.now(p);
			case "tether" -> { Tethers.grant(p); yield true; }
			case "purify" -> { OwnShadow.purify(p); yield true; }
			case "shade" -> { boolean y = false; for (Rooms.Live l : List.copyOf(Rooms.LIVE.values())) if (l.host != null && l.r.key.equals("shadow")) y |= Shade.go(lv, l); yield y; }
			case "dirty" -> { boolean y = false; for (Rooms.Live l : home) y |= Footwear.older(l); yield y; }   // [feet]
			case "socks", "tidysocks" -> { boolean y = false; for (Rooms.Live l : home) y |= what.equals("socks") ? Footwear.change(lv, l) : Footwear.tidies(l); yield y; }   // [feet]
			case "trim", "grow" -> { boolean y = false; for (Rooms.Live l : home) y |= what.equals("trim") ? RoomShoes.trims(l) : RoomShoes.longer(l); yield y; }   // [feet]
			case "wash" -> { boolean y = false; for (Rooms.Live l : home) if (!y) y = wash(lv, l); yield y; }
			case "project" -> { Project x = null; for (Rooms.Live l : home) if (project(id, l.r.key) != null) x = project(id, l.r.key); if (x == null) x = begin(id, home); if (x == null) yield false; Rooms.Live u = at(id, x.a), v = at(id, x.b); yield u != null && v != null && ask(lv, u, "project", 1, v, x); }
			case "birthday" -> { boolean y = false; for (Rooms.Live l : home) if (!y) y = ask(lv, l, "bday", 5, null, null); if (!y && b != null) y = wish(p, a, b); yield y; }
			case "eve" -> b != null && Words.say(p, a.f, Ties.word(a.r.key, "tr.eve", b.r.key), Chatter.Kind.ANSWER, "happy", "");
			case "gamenight" -> { boolean y = false; for (Rooms.Live l : home) if (!y) y = ask(lv, l, "game", 5, null, null); yield y; }
			case "tired" -> { for (Life.S x : all) Ties.feel(id, x.r.key, "tired", "a bad night", 6000); yield a != null; }
			case "buzz" -> { for (Life.S x : all) Ties.feel(id, x.r.key, "buzz", "the Warden", 6000); yield a != null; }
			case "ask" -> { March.soon(p); yield true; }
			default -> false;
		};
		if (!what.equals("status")) return what + ": " + (ok ? "yes" + last : "not just now");
		StringBuilder o = new StringBuilder("Day " + day + ", " + Week.DAYS[Week.today()] + (Week.on(id, Week.today()) == null ? "" : ": " + Week.on(id, Week.today()).name()) + ".");
		for (Life.S x : all) { o.append("\n").append(Ties.name(x.r.key)).append(": birthday in ").append(birthday(x.r.key)).append(", mood ").append(Bonds.of(id, x.r.key).mood).append(' ').append(Ties.feels(id, x.r.key)); { Rooms.Live l = Duo.live(x); o.append(l == null ? ", out with you" : ", at home").append(", doing ").append(l != null && !l.task.isEmpty() ? l.task + "/" : "").append(x.act.isEmpty() ? "nothing" : x.act).append(x.moveTo != null ? " (on its way)" : "").append(x.lying != 0 ? " (lying down)" : "").append(l != null && l.visiting != null ? " (visiting)" : "").append(l != null && RoomLife.party(l) != null ? " (together: " + RoomLife.party(l).kind + ")" : "").append(l != null && l.homing ? " (going home)" : ""); } for (Life.S z : all) if (z != x) o.append("; ").append(Ties.name(z.r.key)).append(' ').append(Hearts.friends(id, x.r.key, z.r.key)).append(Ties.out(id, x.r.key, z.r.key) ? " (not speaking)" : ""); }
		for (Project x : h.projects) o.append("\nA ").append(x.what).append(": ").append(Ties.name(x.a)).append(" and ").append(Ties.name(x.b)).append(", ").append(x.step).append("/").append(STEPS);
		for (News.Item i : h.news) o.append("\nNews: ").append(i.kind).append(' ').append(i.x).append(' ').append(i.y).append(' ').append(i.knows);
		return o.toString();
	}

	/** 8.3h: (/bmcompanion town mirecheck) — diagnose why natural Dread Mires (p246/roll) are or aren't spawning near this player. */
	private static String diagnoseMire(ServerPlayer p) {
		if (!(p.level() instanceof ServerLevel lv)) return "not in level";
		MinecraftServer s = lv.getServer();
		List<String> reasons = new ArrayList<>();
		if (!Shadows.hard(s)) reasons.add("not hard mode (#hard bm.cfg != 1)");
		if (Shadows.score(s, "#dfell", "bm.cfg") == 1) reasons.add("Dread Sovereign defeated (#dfell=1 — rekindle the Ember to resume natural Dread Mires)");
		String dim = lv.dimension().identifier().toString();
		if (dim.equals("bm:gutter") || dim.equals("bm:hollow_throne")) reasons.add("dimension=" + dim);
		if (p.isCreative() || p.isSpectator()) reasons.add("creative/spectator");
		if (Wards.hasPackedCross(p)) reasons.add("Golden Cross packed on Rat Pack (blocks Dread Mires within 64 blocks)");
		if (Wards.nearPlacedCross(lv, p.position(), 64.0)) reasons.add("placed Golden Cross within 64 blocks");
		int dayNow = Shadows.score(s, "#day", "bm.bm");
		int mday = ChaosGem.score(s, p, "bm.mday");
		if (mday > 0 && mday == dayNow) reasons.add("already rolled a natural Dread Mire today (bm.mday=" + mday + " == #day " + dayNow + ")");
		if (!lv.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, p.getBoundingBox().inflate(96), e -> e.entityTags().contains("bm.mire")).isEmpty()) {
			reasons.add("Dread Mire already exists within 96 blocks");
		}
		int light = lv.getMaxLocalRawBrightness(p.blockPosition());
		boolean special = Shadows.score(s, "#dnight", "bm.bm") == 1 || Shadows.score(s, "#active", "bm.bm") == 1;
		String rate = special ? "3/300 (1% per dark hostile mob spawn)" : "1/300 (0.33% per dark hostile mob spawn)";
		return reasons.isEmpty()
			? "eligible (rate=" + rate + ", your light=" + light + " [needs <=4 at mob spawn spot])"
			: "blocked by: " + String.join(", ", reasons) + " (rate when open=" + rate + ")";
	}
}
