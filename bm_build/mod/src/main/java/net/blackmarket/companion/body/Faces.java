package net.blackmarket.companion.body;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.StringReader;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.selector.EntitySelector;
import net.minecraft.commands.arguments.selector.EntitySelectorParser;
import net.minecraft.commands.functions.CommandFunction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerFunctionManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;

import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 3.4o: THE FOLLOWERS' FACES, KEPT BY THE COMPANION (the pack's half: modfaces.py). Each follower with a face had a controller
 * in the pack's tick: Health read from NBT every tick, a foe search twice a second, the face timer and blink clock, the calm
 * face (low, fighting, drowsy...), and a scan of every item display for its head - when the face changed and once a second
 * besides. Here that per-tick work is done in Java, from the rules the build read out of the pack's own functions
 * (bm/mod/faces.json), on the same scores (bm.fxe, bm.fxt, ...). The moments are still the pack's functions, called as the
 * follower: greet, ouch, startle, blink (with its moods), Leo's look at his summoner, and `set` (as the head) - so the faces
 * look and act the same, and anything that shows a face by score (face_cmd) works either way. Nothing is added to the world.
 * #faces bm.mod 1 tells the pack's tick lines to stand down; #noface bm.mod 1 hands them back (a test's A/B).
 */
public final class Faces {
	private Faces() {}

	record Cond(int kind, boolean neg, String who, String obj, int min, int max) {}   // kind 0: score, 1: low, 2: sitting
	record Rule(Cond[] c, int v) {}
	static final class Folk {
		String tag; EntityType<?> type; EntitySelector foe;
		CommandFunction<CommandSourceStack> greet, ouch, startle, blink, owner, set;
		int base; double scale; Rule[] rules;
		EntityType<?> headType; String[] headTags, headNot;
	}
	static List<Folk> folk = List.of();
	private static final java.util.Map<String, String[]> HEADS = new java.util.HashMap<>();
	/** the tags of the display a follower's face is on, by its key (life/Trance); null: it has no moods */
	public static String[] head(String k) { return HEADS.get(k); }

	static CommandFunction<CommandSourceStack> fn(MinecraftServer s, String id) {
		return s.getFunctions().get(Identifier.parse(id)).orElse(null);
	}

	static void load(MinecraftServer s) {
		List<Folk> out = new ArrayList<>();
		var res = s.getResourceManager().getResource(Identifier.fromNamespaceAndPath("bm", "mod/faces.json"));
		if (res.isPresent()) {
			try (Reader r = res.get().openAsReader()) {
				for (JsonElement el : JsonParser.parseReader(r).getAsJsonObject().getAsJsonArray("folk")) {
					JsonObject o = el.getAsJsonObject();
					Folk f = new Folk();
					String p = o.get("fn").getAsString();
					f.tag = o.get("tag").getAsString();
					f.type = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(o.get("type").getAsString()));
					f.foe = new EntitySelectorParser(new StringReader(o.get("foe").getAsString()), true).parse();
					f.greet = fn(s, p + "greet"); f.ouch = fn(s, p + "ouch"); f.startle = fn(s, p + "startle"); f.blink = fn(s, p + "blink");
					f.owner = o.get("owner").getAsBoolean() ? fn(s, p + "owner") : null;
					String sf = o.get("set").getAsString(); f.set = fn(s, sf.contains(":") ? sf : "bm:" + sf);
					JsonObject c = o.getAsJsonObject("calm");
					f.base = c.get("base").getAsInt();
					f.scale = c.get("scale").getAsDouble();
					List<Rule> rules = new ArrayList<>();
					for (JsonElement re : c.getAsJsonArray("rules")) {
						JsonObject ro = re.getAsJsonObject();
						List<Cond> cs = new ArrayList<>();
						for (JsonElement ce : ro.getAsJsonArray("c")) {
							JsonObject co = ce.getAsJsonObject();
							if (co.has("low")) cs.add(new Cond(1, false, null, null, 0, 0));
							else if (co.has("sit")) cs.add(new Cond(2, false, null, null, 0, 0));
							else cs.add(new Cond(0, co.get("neg").getAsBoolean(), co.get("who").getAsString(), co.get("obj").getAsString(),
									co.get("min").getAsInt(), co.get("max").getAsInt()));
						}
						rules.add(new Rule(cs.toArray(Cond[]::new), ro.get("v").getAsInt()));
					}
					f.rules = rules.toArray(Rule[]::new);
					JsonObject h = o.getAsJsonObject("head");
					f.headType = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(h.get("type").getAsString()));
					f.headTags = h.getAsJsonArray("tags").asList().stream().map(JsonElement::getAsString).toArray(String[]::new);
					HEADS.put(o.get("k").getAsString(), f.headTags);
					f.headNot = h.getAsJsonArray("not").asList().stream().map(JsonElement::getAsString).toArray(String[]::new);
					if (f.greet == null || f.ouch == null || f.startle == null || f.blink == null || f.set == null || (o.get("owner").getAsBoolean() && f.owner == null))
						throw new IllegalStateException("a face function is missing for " + o.get("k").getAsString());
					out.add(f);
				}
			} catch (Exception ex) {
				net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: the faces didn't load, the pack keeps them: {}", ex.toString());
				out.clear();
			}
		}
		folk = out;
		net.blackmarket.companion.BMCompanion.LOG.info("Black Market: {} followers' faces kept by the Companion", out.size());
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(Faces::load);
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((s, rm, ok) -> load(s));
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> folk = List.of());
		ServerTickEvents.START_SERVER_TICK.register(Faces::tick);       // (after Present: its sets are current)
	}

	// ---- the scores
	static Scoreboard sb;
	static Objective fxe, fxt, fxh, fxb, fxc, fxl, fxa, fxo, fxp, rng, pid, fmode;

	static Integer get(ScoreHolder h, Objective o) {
		var i = sb.getPlayerScoreInfo(h, o);
		return i == null ? null : i.value();
	}
	static int get0(ScoreHolder h, Objective o) { Integer v = get(h, o); return v == null ? 0 : v; }
	static void set(ScoreHolder h, Objective o, int v) {
		var i = sb.getPlayerScoreInfo(h, o);
		if (i == null || i.value() != v) sb.getOrCreatePlayerScore(h, o).set(v);
	}
	static final ScoreHolder FXK = ScoreHolder.forNameOnly("#fxk"), H = ScoreHolder.forNameOnly("#h"), FX = ScoreHolder.forNameOnly("#fx"),
			ME = ScoreHolder.forNameOnly("#me"), FMODE = ScoreHolder.forNameOnly("#fmode"), FMP = ScoreHolder.forNameOnly("#fmp"),
			FPART = ScoreHolder.forNameOnly("#fpart"), FACES = ScoreHolder.forNameOnly("#faces");

	static void tick(MinecraftServer s) {
		if (folk.isEmpty()) return;
		sb = s.getScoreboard();
		Objective mod = sb.getObjective("bm.mod");
		if (mod == null) return;
		boolean on = !Glue.flag(s, "#noface");
		set(FACES, mod, on ? 1 : 0);
		if (!on) return;
		fxe = sb.getObjective("bm.fxe"); fxt = sb.getObjective("bm.fxt"); fxh = sb.getObjective("bm.fxh"); fxb = sb.getObjective("bm.fxb");
		fxc = sb.getObjective("bm.fxc"); fxl = sb.getObjective("bm.fxl"); fxa = sb.getObjective("bm.fxa"); fxo = sb.getObjective("bm.fxo");
		fxp = sb.getObjective("bm.fxp"); rng = sb.getObjective("bm.rng"); pid = sb.getObjective("bm.pid"); fmode = sb.getObjective("bm.fmode");
		if (fxe == null || fxt == null || fxh == null || fxb == null || fxc == null || fxl == null || fxa == null || fxo == null || fxp == null
				|| rng == null || pid == null) { set(FACES, mod, 0); return; }        // (not the pack these rules came from: let it run its own)
		CommandSourceStack base = s.getFunctions().getGameLoopSender();
		int k = get0(FXK, fxt);
		for (Folk f : folk) {
			Set<Entity> hosts = Present.entities(f.tag);
			if (hosts == null) continue;
			for (Entity e : hosts.toArray(Entity[]::new)) {
				if (e.isRemoved() || !e.isAlive() || e.getType() != f.type || !(e instanceof LivingEntity le) || !(e.level() instanceof ServerLevel lvl)) continue;
				if (e.entityTags().contains("bm.trance") || e instanceof TamableAnimal ta && net.blackmarket.companion.life.Trance.active(ta)) continue;
				try { one(f, le, lvl, base, k); }
				catch (Exception ex) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: a face failed ({})", f.tag, ex); }
			}
		}
	}

	static CommandSourceStack at(CommandSourceStack base, Entity e, ServerLevel l) {
		return base.withEntity(e).withLevel(l).withPosition(e.position()).withRotation(e.getRotationVector());
	}

	/** what the pack's tick sets before anything of the follower's runs (phase292: its battle mode, its id, its quiet) */
	static void globals(Entity e, int h) {
		if (fmode != null) set(FMODE, rng, get0(e, fmode));
		Integer p = get(e, pid);
		if (p != null) set(FMP, rng, p);
		set(FPART, rng, e.entityTags().contains("bm.fnop") ? 1 : 0);
		set(H, rng, h);
	}

	static void run(CommandFunction<CommandSourceStack> fn, CommandSourceStack src) {
		ServerFunctionManager.execute(fn, src);
	}

	static void one(Folk f, LivingEntity e, ServerLevel l, CommandSourceStack base, int k) throws Exception {
		CommandSourceStack src = at(base, e, l);
		int h = Mth.floor((double) e.getHealth() * 10.0);
		globals(e, h);
		if (get(e, fxh) == null) run(f.greet, src);
		Integer was = get(e, fxh);
		if (was != null && h < was) run(f.ouch, src);
		set(e, fxh, h);
		if (k == 0 || k == 10) set(e, fxc, f.foe.findEntities(src).isEmpty() ? 0 : 1);
		Integer c = get(e, fxc);
		if (c != null && c == 1 && !Integer.valueOf(1).equals(get(e, fxp))) { run(f.startle, src); c = get(e, fxc); }
		if (c != null) set(e, fxp, c);
		if (f.owner != null && k == 5) run(f.owner, src);
		Integer t = get(e, fxt);
		if (t != null && t >= 1) { set(e, fxt, t - 1); t = t - 1; }
		if (t == null || t < 1) calm(f, e, src, h);
		Integer x = get(e, fxe), y = get(e, fxl);
		if (x == null || y == null || !x.equals(y) || k == 0) apply(f, e, src);
	}

	static void calm(Folk f, LivingEntity e, CommandSourceStack src, int h) {
		int b = get0(e, fxb) - 1;
		set(e, fxb, b);
		if (b <= 0) { run(f.blink, src); return; }
		set(e, fxe, f.base);
		var mh = e.getAttribute(Attributes.MAX_HEALTH);
		int mx = mh == null ? 0 : (int) (mh.getValue() * f.scale);
		for (Rule r : f.rules) {
			boolean ok = true;
			for (Cond c : r.c) {
				boolean v = switch (c.kind) {
					case 1 -> h <= mx;
					case 2 -> e instanceof TamableAnimal ta && ta.isOrderedToSit();
					default -> {
						Objective o = sb.getObjective(c.obj);
						Integer sv = o == null ? null : get(c.who.equals("@s") ? e : ScoreHolder.forNameOnly(c.who), o);
						boolean in = sv != null && sv >= c.min && sv <= c.max;
						yield c.neg != in;
					}
				};
				if (!v) { ok = false; break; }
			}
			if (ok) set(e, fxe, r.v);
		}
	}

	/** show it: the face onto this follower's head(s), only those showing another */
	static void apply(Folk f, LivingEntity e, CommandSourceStack src) {
		Integer x = get(e, fxe), p = get(e, pid);
		if (x == null || p == null) return;       // (the pack's apply does nothing either: its comparisons fail)
		set(e, fxl, x);
		Set<Entity> heads = Present.entities(f.headTags[f.headTags.length - 1]);
		if (heads == null) return;
		boolean primed = false;
		outer:
		for (Entity d : heads.toArray(Entity[]::new)) {
			if (d.isRemoved() || !d.isAlive() || d.getType() != f.headType) continue;
			var tags = d.entityTags();
			for (String t : f.headTags) if (!tags.contains(t)) continue outer;
			for (String t : f.headNot) if (tags.contains(t)) continue outer;
			if (!p.equals(get(d, pid)) || x.equals(get(d, fxa))) continue;
			if (!primed) { set(FX, rng, x); set(ME, pid, p); primed = true; }
			run(f.set, src.withEntity(d));
		}
	}
}
