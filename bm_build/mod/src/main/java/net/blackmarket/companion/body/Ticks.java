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

/**
 * 3.4s: THE FOLLOWERS' PER-TICK FUNCTIONS (the pack's half: modtick.py). Each follower's, boss's and rig's tick function, compiled
 * by the build into a program (data/bm/mod/ticks.json), run here every tick as the entity and at it: the tests on its own scores
 * and tags, the countdowns and score maths, tags and returns in Java; the pack's functions called for everything else, and a
 * line Java can't read run as its own one-line function (bm:mod/ft/n) only once the tests leading it hold. #noticks bm.mod 1
 * turns it off (debug: the followers stand still).
 */
public final class Ticks {
	private Ticks() {}

	// a score holder: null is the entity itself (@s)
	static final class Cond { int k; boolean neg; ScoreHolder h, h2; String o, o2, cmp; Integer lo, hi; String[] tags, nots; }
	static final class Act { int k; ScoreHolder h, h2; String o, o2, op; int n; boolean add; String tag; String[] tags, nots; CommandFunction<CommandSourceStack> fn; }
	static final class Line { Cond[] c; Act a; }
	static final class Host { EntityType<?> type; String tag; String[] tags, nots; Line[] prog; String id; CommandFunction<CommandSourceStack> pack; }
	static final int M = 0, C = 1, T = 2, SIT = 3;
	static final int SB = 0, RESET = 1, OP = 2, TAG = 3, OTAG = 4, FN = 5, RET = 6, RETFN = 7, STAG = 8, SGET = 9, RAW = 10;
	static List<Host> hosts = List.of();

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

	static Line[] compile(MinecraftServer s, JsonArray p, String where) {
		Line[] out = new Line[p.size()];
		for (int i = 0; i < out.length; i++) {
			JsonArray l = p.get(i).getAsJsonArray(), cs = l.get(0).getAsJsonArray(), a = l.get(1).getAsJsonArray();
			Line x = new Line();
			x.c = new Cond[cs.size()];
			for (int j = 0; j < x.c.length; j++) {
				JsonArray c = cs.get(j).getAsJsonArray();
				Cond y = new Cond();
				y.neg = c.get(1).getAsBoolean();
				switch (c.get(0).getAsString()) {
					case "m" -> { y.k = M; y.h = holder(c.get(2)); y.o = c.get(3).getAsString(); y.lo = optInt(c.get(4)); y.hi = optInt(c.get(5)); }
					case "c" -> { y.k = C; y.h = holder(c.get(2)); y.o = c.get(3).getAsString(); y.cmp = c.get(4).getAsString(); y.h2 = holder(c.get(5)); y.o2 = c.get(6).getAsString(); }
					case "t" -> { y.k = T; y.tags = strs(c.get(2).getAsJsonArray()); y.nots = strs(c.get(3).getAsJsonArray()); }
					case "sit" -> y.k = SIT;
					default -> throw new IllegalStateException("a test of an unknown kind in " + where);
				}
				x.c[j] = y;
			}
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
				default -> throw new IllegalStateException("an action of an unknown kind in " + where);
			}
			x.a = y;
			out[i] = x;
		}
		return out;
	}

	static void load(MinecraftServer s) {
		List<Host> hs = new ArrayList<>();
		var res = s.getResourceManager().getResource(Identifier.fromNamespaceAndPath("bm", "mod/ticks.json"));
		if (res.isPresent()) {
			try (Reader r = res.get().openAsReader()) {
				JsonObject root = JsonParser.parseReader(r).getAsJsonObject();
				Map<String, Line[]> progs = new HashMap<>();
				for (var e : root.getAsJsonObject("progs").entrySet()) progs.put(e.getKey(), compile(s, e.getValue().getAsJsonArray(), e.getKey()));
				for (JsonElement el : root.getAsJsonArray("hosts")) {
					JsonObject o = el.getAsJsonObject();
					Host h = new Host();
					h.type = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(o.get("type").getAsString()));
					h.tag = o.get("tag").getAsString(); h.tags = strs(o.getAsJsonArray("tags")); h.nots = strs(o.getAsJsonArray("nots"));
					h.id = o.get("fn").getAsString(); h.prog = progs.get(h.id); h.pack = fn(s, h.id, "the pack's own");
					if (h.prog == null) throw new IllegalStateException("no program for " + h.id);
					hs.add(h);
				}
			} catch (Exception ex) {
				net.blackmarket.companion.BMCompanion.LOG.error("Black Market: the per-tick programs didn't load - followers won't move: {}", ex.toString());
				hs.clear();
			}
		}
		hosts = hs;
		net.blackmarket.companion.BMCompanion.LOG.info("Black Market: {} per-tick functions run by the Companion", hs.size());
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(Ticks::load);
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((s, rm, ok) -> load(s));
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> hosts = List.of());
		ServerTickEvents.START_SERVER_TICK.register(Ticks::tick);
	}

	static Scoreboard sb;

	static void tick(MinecraftServer s) {
		if (hosts.isEmpty() || Glue.flag(s, "#noticks")) return;
		sb = s.getScoreboard();
		CommandSourceStack base = s.getFunctions().getGameLoopSender();
		boolean packAll = Glue.flag(s, "#tickpack");                    // (debug: every host on the pack's own function)
		for (Host h : hosts) {
			Set<Entity> set = Present.entities(h.tag);
			if (set == null || set.isEmpty()) continue;
			for (Entity e : set.toArray(Entity[]::new)) {
				if (!e.isAlive() || e.getType() != h.type || !(e.level() instanceof ServerLevel l) || !Keep.tagged(e, h.tags, h.nots)) continue;
				try {
					if (packAll || e.entityTags().contains("bm.tickpack")) ServerFunctionManager.execute(h.pack, Faces.at(base, e, l));   // (debug: the pack's own function, for an A/B)
					else run(h.prog, e, Faces.at(base, e, l));
				}
				catch (Exception ex) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: {} failed", h.id, ex); }
			}
		}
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

	static void run(Line[] prog, Entity e, CommandSourceStack src) {
		for (Line l : prog) {
			try {
				if (!holds(l.c, e)) continue;
				if (act(l.a, e, src)) return;
			} catch (Fail f) { /* the line failed, as its command would */ }
		}
	}

	static boolean holds(Cond[] cs, Entity e) {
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
				default -> r = e instanceof TamableAnimal t && t.isOrderedToSit();
			}
			if (r == c.neg) return false;
		}
		return true;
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
			case FN, RAW -> ServerFunctionManager.execute(a.fn, src);
			case RET -> { return true; }
			case RETFN -> { ServerFunctionManager.execute(a.fn, src); return true; }
			case STAG -> set(who(a.h, e), obj(a.o), Keep.tagged(e, a.tags, a.nots) ? 1 : 0);
			case SGET -> { Integer v = get(who(a.h2, e), obj(a.o2)); set(who(a.h, e), obj(a.o), v == null ? 0 : v); }
			default -> { }
		}
		return false;
	}
}
