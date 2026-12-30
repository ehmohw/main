package net.blackmarket.companion.body;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.functions.CommandFunction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerFunctionManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;

import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.server.level.ServerPlayer;

/**
 * 3.4s: THE PACK'S CLOCK (the pack's half: modtick.py). bm:tick, bm:zone/tick and the pack's three loops (fast, every 5 ticks;
 * second, every 20; second_b, 10 ticks after it), compiled by the build into data/bm/mod/ticks.json and run here, line by line and
 * in their own order, at the start of each tick: the tests and score maths in Java; each `as @e|@a[..] at @s` line a loop over the
 * entities the Companion tracks by tag (body/Present) or the players, running the called function's own compiled program as each,
 * at it; and a line Java can't read run as its own one-line function (bm:mod/ft/n), only once the tests leading it hold (one that
 * may return sets #ftr bm.mod through bm:mod/fr/n). #noticks bm.mod 1 stops the clock (debug: the pack stands still); #tickpack 1,
 * or the tag bm.tickpack on an entity, runs the pack's own function instead of its program (debug: an A/B).
 */
public final class Ticks {
	private Ticks() {}

	// a score holder: null is the entity itself (@s)
	static final class Cond { int k; boolean neg; ScoreHolder h, h2; String o, o2, cmp; Integer lo, hi; Double d; String[] tags, nots; }
	/** 7.0: what's being run, and since when: if one line of the clock takes longer than three seconds, the log says which it was (nothing else would: the server's only seen to stop) */
	private static volatile String doing = ""; private static volatile long since, count; private static volatile boolean in; private static Thread watch;
	private static void watch() {
		if (watch != null) return; watch = new Thread(() -> { long told = 0; while (true) { try { Thread.sleep(1000); } catch (InterruptedException e) { return; } long n = System.nanoTime(); if (in && n - since > 3_000_000_000L && n - told > 5_000_000_000L) { told = n; net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: this tick of the clock has been going for {} s: {} functions so far, and just now {}", (n - since) / 1_000_000_000L, count, doing); } } }, "Black Market clock watch"); watch.setDaemon(true); watch.start();
	}
	private static void go(CommandFunction<CommandSourceStack> fn, CommandSourceStack src) {
		doing = fn.id() + " as " + (src.getEntity() == null ? "nobody" : src.getTextName()); count++; ServerFunctionManager.execute(fn, src);
	}
	static final class Act { int k; ScoreHolder h, h2; String o, o2, op; int n; boolean add; String tag; String[] tags, nots; CommandFunction<CommandSourceStack> fn; Prog prog; Sel sel; }
	static final class Line { Cond[] c; Act a; }
	static final class Prog { String id; Line[] lines; CommandFunction<CommandSourceStack> pack; }
	static final class Sel { char kind; EntityType<?> type; TagKey<EntityType<?>> ttag; boolean tneg, limit; String tag; String[] tags, nots; Cond[] sc; Line[] body; }
	static final class Group { String n; int every, phase; Line[] prog; }
	static final int M = 0, C = 1, T = 2, SIT = 3, PL = 4;
	static final int SB = 0, RESET = 1, OP = 2, TAG = 3, OTAG = 4, FN = 5, RET = 6, RETFN = 7, STAG = 8, SGET = 9, RAW = 10, RAWR = 11, PROG = 12, EACH = 13;
	static List<Group> groups = List.of();
	static Map<String, Prog> all = Map.of();

	/** 3.5t: one of the compiled programs, run now as p, at them (a menu's button: ui/Ui.press). False if there's none by that name. */
	public static boolean program(String id, ServerPlayer p) {
		Prog g = all.get(id);
		if (g == null || srv == null) return false;
		run(g.lines, p, srv.getFunctions().getGameLoopSender().withEntity(p).withLevel((net.minecraft.server.level.ServerLevel) p.level()).withPosition(p.position()).withRotation(p.getRotationVector()));
		return true;
	}

	static final ScoreHolder FTR = ScoreHolder.forNameOnly("#ftr");

	static ScoreHolder holder(JsonElement e) {
		String s = e.getAsString();
		return s.equals("@s") ? null : ScoreHolder.forNameOnly(s);
	}
	static String[] strs(JsonArray a) { return a.asList().stream().map(JsonElement::getAsString).toArray(String[]::new); }
	static Integer optInt(JsonElement e) { return e == null || e.isJsonNull() ? null : e.getAsInt(); }

	static CommandFunction<CommandSourceStack> fn(MinecraftServer s, String id, String where) {
		var f = s.getFunctions().get(Identifier.parse(id)).orElse(null);
		if (f == null) throw new IllegalStateException("missing " + id + " (" + where + ")");
		return f;
	}

	static Cond[] conds(JsonArray cs, String where) {
		Cond[] out = new Cond[cs.size()];
		for (int j = 0; j < out.length; j++) {
			JsonArray c = cs.get(j).getAsJsonArray();
			Cond y = new Cond();
			y.neg = c.get(1).getAsBoolean();
			switch (c.get(0).getAsString()) {
				case "m" -> { y.k = M; y.h = holder(c.get(2)); y.o = c.get(3).getAsString(); y.lo = optInt(c.get(4)); y.hi = optInt(c.get(5)); }
				case "c" -> { y.k = C; y.h = holder(c.get(2)); y.o = c.get(3).getAsString(); y.cmp = c.get(4).getAsString(); y.h2 = holder(c.get(5)); y.o2 = c.get(6).getAsString(); }
				case "t" -> { y.k = T; y.tags = strs(c.get(2).getAsJsonArray()); y.nots = strs(c.get(3).getAsJsonArray()); }
				case "sit" -> y.k = SIT;
				case "pl" -> { y.k = PL; y.d = c.get(2).isJsonNull() ? null : c.get(2).getAsDouble(); y.tags = strs(c.get(3).getAsJsonArray()); y.nots = strs(c.get(4).getAsJsonArray()); }
				default -> throw new IllegalStateException("a test of an unknown kind in " + where);
			}
			out[j] = y;
		}
		return out;
	}

	static Line[] compile(MinecraftServer s, JsonArray p, Map<String, Prog> progs, String where) {
		Line[] out = new Line[p.size()];
		for (int i = 0; i < out.length; i++) {
			JsonArray l = p.get(i).getAsJsonArray(), a = l.get(1).getAsJsonArray();
			Line x = new Line();
			x.c = conds(l.get(0).getAsJsonArray(), where);
			Act y = new Act();
			switch (a.get(0).getAsString()) {
				case "sb" -> { y.k = SB; y.op = a.get(1).getAsString(); y.h = holder(a.get(2)); y.o = a.get(3).getAsString(); y.n = a.get(4).getAsInt(); }
				case "reset" -> { y.k = RESET; y.h = holder(a.get(1)); y.o = a.get(2).getAsString(); }
				case "op" -> { y.k = OP; y.h = holder(a.get(1)); y.o = a.get(2).getAsString(); y.op = a.get(3).getAsString(); y.h2 = holder(a.get(4)); y.o2 = a.get(5).getAsString(); }
				case "tag" -> { y.k = TAG; y.add = a.get(1).getAsBoolean(); y.tag = a.get(2).getAsString(); }
				case "otag" -> { y.k = OTAG; y.add = a.get(1).getAsBoolean(); y.tag = a.get(2).getAsString(); }
				case "fn" -> { y.k = FN; y.fn = fn(s, a.get(1).getAsString(), where); }
				case "ret" -> y.k = RET;
				case "retfn" -> { y.k = RETFN; y.fn = fn(s, a.get(1).getAsString(), where); }
				case "stag" -> { y.k = STAG; y.h = holder(a.get(1)); y.o = a.get(2).getAsString(); y.tags = strs(a.get(3).getAsJsonArray()); y.nots = strs(a.get(4).getAsJsonArray()); }
				case "sget" -> { y.k = SGET; y.h = holder(a.get(1)); y.o = a.get(2).getAsString(); y.h2 = holder(a.get(3)); y.o2 = a.get(4).getAsString(); }
				case "raw" -> { y.k = RAW; y.fn = fn(s, a.get(1).getAsString(), where); }
				case "rawr" -> { y.k = RAWR; y.fn = fn(s, a.get(1).getAsString(), where); }
				case "prog" -> { y.k = PROG; y.prog = progs.get(a.get(1).getAsString()); if (y.prog == null) throw new IllegalStateException("no program " + a.get(1) + " (" + where + ")"); }
				case "each" -> { y.k = EACH; y.sel = sel(s, a.get(1).getAsJsonObject(), progs, where); }
				default -> throw new IllegalStateException("an action of an unknown kind in " + where);
			}
			x.a = y;
			out[i] = x;
		}
		return out;
	}

	static Sel sel(MinecraftServer s, JsonObject o, Map<String, Prog> progs, String where) {
		Sel x = new Sel();
		x.kind = o.get("sel").getAsString().charAt(0);
		if (o.has("type") && !o.get("type").isJsonNull()) {
			String t = o.get("type").getAsString();
			if (t.startsWith("#")) x.ttag = TagKey.create(Registries.ENTITY_TYPE, Identifier.parse(t.substring(1)));
			else x.type = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(t));
		}
		x.tneg = o.get("tneg").getAsBoolean(); x.limit = o.get("limit").getAsBoolean();
		x.tag = o.has("tag") ? o.get("tag").getAsString() : null;
		x.tags = strs(o.getAsJsonArray("tags")); x.nots = strs(o.getAsJsonArray("nots"));
		x.sc = conds(o.getAsJsonArray("sc"), where);
		x.body = compile(s, o.getAsJsonArray("body"), progs, where);
		if (x.kind == 'e' && x.tag == null) throw new IllegalStateException("an entity loop with no tag the Companion tracks (" + where + ")");
		return x;
	}

	static void load(MinecraftServer s) {
		List<Group> gs = new ArrayList<>();
		var res = s.getResourceManager().getResource(Identifier.fromNamespaceAndPath("bm", "mod/ticks.json"));
		if (res.isPresent()) {
			try (Reader r = res.get().openAsReader()) {
				JsonObject root = JsonParser.parseReader(r).getAsJsonObject();
				Map<String, Prog> progs = new HashMap<>();
				for (var e : root.getAsJsonObject("progs").entrySet()) { Prog p = new Prog(); p.id = e.getKey(); p.pack = fn(s, p.id, "the pack's own"); progs.put(p.id, p); }
				for (var e : root.getAsJsonObject("progs").entrySet()) progs.get(e.getKey()).lines = compile(s, e.getValue().getAsJsonArray(), progs, e.getKey());
				all = progs;
				for (JsonElement el : root.getAsJsonArray("groups")) {
					JsonObject o = el.getAsJsonObject();
					Group g = new Group();
					g.n = o.get("n").getAsString(); g.every = o.get("every").getAsInt(); g.phase = o.get("phase").getAsInt();
					g.prog = compile(s, o.getAsJsonArray("prog"), progs, g.n);
					gs.add(g);
				}
			} catch (Exception ex) {
				net.blackmarket.companion.BMCompanion.LOG.error("Black Market: the pack's clock didn't load - nothing of the pack will move: {}", ex.toString());
				gs.clear();
			}
		}
		groups = gs;
		net.blackmarket.companion.BMCompanion.LOG.info("Black Market: the pack's clock run by the Companion ({} parts)", gs.size());
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(Ticks::load);
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((s, rm, ok) -> load(s));
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> groups = List.of());
		ServerTickEvents.START_SERVER_TICK.register(s -> { net.blackmarket.companion.life.Chase.before(s); try { tick(s); } finally { net.blackmarket.companion.life.Chase.after(s); } });
	}

	static Scoreboard sb;
	static MinecraftServer srv;
	static CommandSourceStack base;
	static boolean packAll;
	/** (the clock's own functions are being run: Life.quietGear) */
	public static boolean running;

	static void tick(MinecraftServer s) {
		if (groups.isEmpty() || Glue.flag(s, "#noticks")) return;
		sb = s.getScoreboard(); srv = s;
		base = s.getFunctions().getGameLoopSender();
		packAll = Glue.flag(s, "#tickpack");
		int t = s.getTickCount(); watch(); since = System.nanoTime(); count = 0; in = true; try {
		for (Group g : groups) {
			if (Math.floorMod(t - g.phase, g.every) != 0) continue;
			running = true; try { run(g.prog, null, base); }
			catch (Exception ex) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: the clock's {} failed", g.n, ex); } finally { running = false; }
		} } finally { in = false; }
	}

	static final class Fail extends RuntimeException { Fail() { super(null, null, false, false); } }
	static final Fail FAIL = new Fail();

	static Objective obj(String n) {
		Objective o = sb.getObjective(n);
		if (o == null) throw FAIL;                 // (a command on a missing objective fails: the line does nothing)
		return o;
	}
	static ScoreHolder who(ScoreHolder h, Entity e) { return h == null ? e : h; }
	static Integer get(ScoreHolder h, Objective o) { var i = sb.getPlayerScoreInfo(h, o); return i == null ? null : i.value(); }
	static void set(ScoreHolder h, Objective o, int v) { sb.getOrCreatePlayerScore(h, o).set(v); }
	static int getOrCreate(ScoreHolder h, Objective o) { return sb.getOrCreatePlayerScore(h, o).get(); }

	/** true: it returned */
	static boolean run(Line[] prog, Entity e, CommandSourceStack src) {
		for (Line l : prog) {
			try {
				if (!holds(l.c, e, src)) continue;
				if (act(l.a, e, src)) return true;
			} catch (Fail f) { /* the line failed, as its command would */ }
		}
		return false;
	}

	static boolean holds(Cond[] cs, Entity e, CommandSourceStack src) {
		for (Cond c : cs) {
			boolean r;
			switch (c.k) {
				case M -> {
					Integer v = get(who(c.h, e), obj(c.o));
					r = v != null && (c.lo == null || v >= c.lo) && (c.hi == null || v <= c.hi);
				}
				case C -> {
					Integer a = get(who(c.h, e), obj(c.o)), b = get(who(c.h2, e), obj(c.o2));
					r = a != null && b != null && switch (c.cmp) {
						case "=" -> a.intValue() == b.intValue(); case "<" -> a < b; case ">" -> a > b; case "<=" -> a <= b; default -> a >= b; };
				}
				case T -> r = Keep.tagged(e, c.tags, c.nots);
				case PL -> r = player(c, src);
				default -> r = e instanceof TamableAnimal t && t.isOrderedToSit();
			}
			if (r == c.neg) return false;
		}
		return true;
	}

	/** a player (any - @a takes the dead too), with these tags, within d of here (in this dimension) when d is given */
	static boolean player(Cond c, CommandSourceStack src) {
		for (ServerPlayer p : srv.getPlayerList().getPlayers()) {
			if (!Keep.tagged(p, c.tags, c.nots)) continue;
			if (c.d != null && (p.level() != src.getLevel() || p.position().distanceToSqr(src.getPosition()) > c.d * c.d)) continue;
			return true;
		}
		return false;
	}

	static boolean picks(Sel x, Entity e) {
		if (x.kind != 'a' && !e.isAlive()) return false;           // (@e skips the dead; @a doesn't)
		if (x.type != null || x.ttag != null) {
			boolean is = x.type != null ? e.getType() == x.type : e.getType().builtInRegistryHolder().is(x.ttag);
			if (is == x.tneg) return false;
		}
		if (!Keep.tagged(e, x.tags, x.nots)) return false;
		try { return holds(x.sc, e, null); } catch (Fail f) { return false; }
	}

	/** true: a line it ran returned (a `return` under `execute as` ends the whole function, as in the pack) */
	static boolean each(Sel x) {
		Entity[] all;
		if (x.kind == 'e') {
			Set<Entity> set = Present.entities(x.tag);
			if (set == null || set.isEmpty()) return false;
			all = set.toArray(Entity[]::new);
		} else all = srv.getPlayerList().getPlayers().toArray(Entity[]::new);
		for (Entity e : all) {
			if (!picks(x, e) || !(e.level() instanceof ServerLevel l)) continue;
			try {
				CommandSourceStack src = Faces.at(base, e, l);
				Act a = x.body.length == 1 ? x.body[0].a : null;
				if (a != null && a.k == PROG && (packAll || e.entityTags().contains("bm.tickpack"))) {
					if (holds(x.body[0].c, e, src)) ServerFunctionManager.execute(a.prog.pack, src);   // (debug: the pack's own, for an A/B)
				} else if (run(x.body, e, src)) return true;
			} catch (Fail f) { /* failed, as its command would */ }
			catch (Exception ex) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: a clock line as {} failed", e, ex); }
			if (x.limit) return false;
		}
		return false;
	}

	/** true: the function returns here */
	static boolean act(Act a, Entity e, CommandSourceStack src) {
		switch (a.k) {
			case SB -> {
				Objective o = obj(a.o); ScoreHolder h = who(a.h, e);
				switch (a.op) {
					case "add" -> set(h, o, getOrCreate(h, o) + a.n);
					case "remove" -> set(h, o, getOrCreate(h, o) - a.n);
					default -> set(h, o, a.n);
				}
			}
			case RESET -> sb.resetSinglePlayerScore(who(a.h, e), obj(a.o));
			case OP -> {
				Objective o = obj(a.o), o2 = obj(a.o2); ScoreHolder h = who(a.h, e), h2 = who(a.h2, e);
				int x = getOrCreate(h, o), y = getOrCreate(h2, o2);
				switch (a.op) {
					case "=" -> set(h, o, y);
					case "+=" -> set(h, o, x + y);
					case "-=" -> set(h, o, x - y);
					case "*=" -> set(h, o, x * y);
					case "/=" -> { if (y == 0) throw FAIL; set(h, o, Mth.floorDiv(x, y)); }
					case "%=" -> { if (y == 0) throw FAIL; set(h, o, Mth.positiveModulo(x, y)); }
					case "<" -> set(h, o, Math.min(x, y));
					case ">" -> set(h, o, Math.max(x, y));
					default -> { set(h, o, y); set(h2, o2, x); }
				}
			}
			case TAG -> { if (a.add) e.addTag(a.tag); else e.removeTag(a.tag); }
			case OTAG -> {
				if (e instanceof OwnableEntity oe && oe.getOwner() instanceof Entity w) { if (a.add) w.addTag(a.tag); else w.removeTag(a.tag); }
			}
			case FN, RAW -> go(a.fn, src);
			case RAWR -> {
				Objective o = obj("bm.mod");
				set(FTR, o, 0);
				go(a.fn, src);
				Integer v = get(FTR, o);
				return v != null && v == 1;
			}
			case RET -> { return true; }
			case RETFN -> { go(a.fn, src); return true; }
			case STAG -> set(who(a.h, e), obj(a.o), Keep.tagged(e, a.tags, a.nots) ? 1 : 0);
			case SGET -> { Integer v = get(who(a.h2, e), obj(a.o2)); set(who(a.h, e), obj(a.o), v == null ? 0 : v); }
			case PROG -> run(a.prog.lines, e, src);
			case EACH -> { return each(a.sel); }
			default -> { }
		}
		return false;
	}
}
