package net.blackmarket.companion.body;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.functions.CommandFunction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerFunctionManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;

import java.io.Reader;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 3.4r: FOLLOWER BOOKKEEPING (the pack's half: modkeep.py; the Companion is required, the pack's lines are gone). Once a second:
 * parts left without a vehicle are removed (or a head's follower faints), followers share their owner's fire salve and are healed
 * by the Gutter's blood pools, the Partner Wheel's keep counts down (and calls the lost function at 0), and fainted followers come
 * back on their own once the rest is over, and model parts are lit. The pack's functions still do each moment. #nokeep bm.mod 1 turns it off (debug).
 */
public final class Keep {
	private Keep() {}

	static final class Unr { EntityType<?> type; String[] tags, nots; boolean pid; CommandFunction<CommandSourceStack> fn; }
	static final class Kind { EntityType<?> type; String tag; int r; CommandFunction<CommandSourceStack> fn; }
	static final class Slot { EntityType<?> type; String tag, obj; CommandFunction<CommandSourceStack> lost, gone; }
	static final class Back { String tag, cd; int min; CommandFunction<CommandSourceStack> fn; }
	static List<Unr> unr = List.of();
	static List<Kind> salve = List.of(), blood = List.of();
	static List<Slot> wheel = List.of();
	static List<Back> back = List.of(); private static final java.util.Map<String, Integer> REST = new java.util.HashMap<>();
	static List<Unr> unlit = List.of();
	static String bloodTag = "bm.blood", keepTag = "bm.pwkeep";
	static ResourceKey<Level> gutter;

	static EntityType<?> type(JsonObject o) { return o.get("type").isJsonNull() ? null : BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(o.get("type").getAsString())); }
	static String[] strs(JsonObject o, String k) { return o.getAsJsonArray(k).asList().stream().map(JsonElement::getAsString).toArray(String[]::new); }
	static CommandFunction<CommandSourceStack> need(MinecraftServer s, String id) {
		var f = Faces.fn(s, id);
		if (f == null) throw new IllegalStateException("missing " + id);
		return f;
	}

	static void load(MinecraftServer s) {
		List<Unr> u = new ArrayList<>(); List<Kind> sa = new ArrayList<>(), bl = new ArrayList<>();
		List<Slot> wh = new ArrayList<>(); List<Back> bk = new ArrayList<>(); List<Unr> ul = new ArrayList<>();
		var res = s.getResourceManager().getResource(Identifier.fromNamespaceAndPath("bm", "mod/keep.json"));
		if (res.isPresent()) {
			try (Reader r = res.get().openAsReader()) {
				JsonObject root = JsonParser.parseReader(r).getAsJsonObject();
				for (JsonElement el : root.getAsJsonArray("unridden")) {
					JsonObject o = el.getAsJsonObject(); Unr x = new Unr();
					x.type = type(o); x.tags = strs(o, "tags"); x.nots = strs(o, "nots"); x.pid = o.get("pid").getAsBoolean();
					x.fn = o.get("fn").isJsonNull() ? null : need(s, o.get("fn").getAsString());
					u.add(x);
				}
				for (String k : new String[] { "salve", "blood" })
					for (JsonElement el : root.getAsJsonArray(k)) {
						JsonObject o = el.getAsJsonObject(); Kind x = new Kind();
						x.type = type(o); x.tag = o.get("tag").getAsString(); x.r = o.has("r") ? o.get("r").getAsInt() : 0;
						x.fn = o.has("fn") ? need(s, o.get("fn").getAsString()) : null;
						(k.equals("salve") ? sa : bl).add(x);
					}
				for (JsonElement el : root.getAsJsonArray("wheel")) {
					JsonObject o = el.getAsJsonObject(); Slot x = new Slot();
					x.type = type(o); x.tag = o.get("tag").getAsString(); x.obj = o.get("obj").getAsString(); x.lost = need(s, o.get("lost").getAsString()); x.gone = need(s, o.get("lost").getAsString().replace("/lost", "/gone"));
					wh.add(x);
				}
				for (JsonElement el : root.getAsJsonArray("back")) {
					JsonObject o = el.getAsJsonObject(); Back x = new Back();
					x.tag = o.get("tag").getAsString(); x.cd = o.get("cd").getAsString(); x.min = o.get("min").getAsInt(); x.fn = need(s, o.get("fn").getAsString());
					bk.add(x);
				}
				if (root.has("unlit")) for (JsonElement el : root.getAsJsonArray("unlit")) {
					JsonObject o = el.getAsJsonObject(); Unr x = new Unr();
					x.tags = strs(o, "tags"); x.nots = strs(o, "nots");
					ul.add(x);
				}
				bloodTag = root.get("blood_tag").getAsString(); keepTag = root.get("keep_tag").getAsString();
				gutter = ResourceKey.create(Registries.DIMENSION, Identifier.parse(root.get("gutter").getAsString()));
			} catch (Exception ex) {
				net.blackmarket.companion.BMCompanion.LOG.error("Black Market: the follower bookkeeping didn't load: {}", ex.toString());
				u.clear(); sa.clear(); bl.clear(); wh.clear(); bk.clear(); ul.clear();
			}
		}
		unr = u; salve = sa; blood = bl; wheel = wh; back = bk; unlit = ul;
		net.blackmarket.companion.BMCompanion.LOG.info("Black Market: follower bookkeeping - {} unridden, {} salve, {} blood, {} wheel, {} come-backs, {} unlit",
				u.size(), sa.size(), bl.size(), wh.size(), bk.size(), ul.size());
	}

	/** 5.8: is the follower with this tag on their Rat Pack? */
	public static boolean on(net.minecraft.server.level.ServerPlayer p, String tag) {
		var sb = p.level().getServer().getScoreboard(); for (Slot x : wheel) if (x.tag.equals(tag)) { var o = sb.getObjective(x.obj); var i = o == null ? null : sb.getPlayerScoreInfo(p, o); return i != null && i.value() >= 1; } return false;
	}
	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(Keep::load);
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((s, rm, ok) -> load(s));
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> { unr = List.of(); salve = List.of(); blood = List.of(); wheel = List.of(); back = List.of(); unlit = List.of(); });
		ServerTickEvents.START_SERVER_TICK.register(Keep::tick);
	}

	static Scoreboard sb;
	static Objective pid;

	static Entity[] of(String tag) {
		Set<Entity> set = Present.entities(tag);
		return set == null || set.isEmpty() ? new Entity[0] : set.toArray(Entity[]::new);
	}

	static boolean tagged(Entity e, String[] tags, String[] nots) {
		Set<String> t = e.entityTags();
		for (String x : tags) if (!t.contains(x)) return false;
		for (String x : nots) if (t.contains(x)) return false;
		return true;
	}

	static void tick(MinecraftServer s) {
		if (!net.blackmarket.companion.Perf.every(s.getTickCount(), 20, 4) || Glue.flag(s, "#nokeep")) return;
		sb = s.getScoreboard();
		pid = sb.getObjective("bm.pid");
		CommandSourceStack base = s.getFunctions().getGameLoopSender();
		step("unridden", () -> unridden(base));
		step("salve", Keep::salve);
		step("blood", () -> blood(s, base));
		step("wheel", () -> wheel(base));
		step("come-backs", () -> back(base));
		step("unlit", Keep::unlit);
	}

	static void step(String what, Runnable r) {
		try { r.run(); }
		catch (Exception ex) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: follower bookkeeping ({}) failed", what, ex); }
	}

	static void unridden(CommandSourceStack base) {
		for (Unr u : unr)
			for (Entity e : of(u.tags[0])) {
				if (e.isRemoved() || (u.type != null && e.getType() != u.type) || e.getVehicle() != null || !tagged(e, u.tags, u.nots)) continue;
				if (!(e.level() instanceof ServerLevel l)) continue;
				if (u.pid) { Integer p = pid == null ? null : Faces.get(e, pid); if (p == null || p < 1) continue; }
				if (u.fn == null) e.kill(l);
				else ServerFunctionManager.execute(u.fn, Faces.at(base, e, l));
			}
	}

	static void salve() {
		for (Kind k : salve)
			for (Entity e : of(k.tag)) {
				if (!e.isAlive() || e.getType() != k.type || !(e instanceof LivingEntity le)) continue;
				if (e instanceof OwnableEntity oe && oe.getOwner() instanceof ServerPlayer o && o.entityTags().contains("bm.gvfire"))
					le.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 60, 0, false, false), null);
			}
	}

	static void blood(MinecraftServer s, CommandSourceStack base) {
		ServerLevel g = gutter == null ? null : s.getLevel(gutter);
		if (g == null || blood.isEmpty()) return;
		List<Entity> pools = new ArrayList<>();
		for (Entity b : of(bloodTag)) if (b.isAlive() && b.level() == g) pools.add(b);
		if (pools.isEmpty()) return;
		for (Kind k : blood)
			for (Entity e : of(k.tag)) {
				if (!e.isAlive() || e.getType() != k.type || e.level() != g) continue;
				double r2 = (double) k.r * k.r;
				for (Entity b : pools)
					if (b.distanceToSqr(e) <= r2) { ServerFunctionManager.execute(k.fn, Faces.at(base, e, g)); break; }
			}
	}

	static void wheel(CommandSourceStack base) {
		// (3.7h: everybody, not only those with Keep up on: with it, a lost one's brought back and nothing's said; without it, you're told it got lost)
		var keepers = base.getServer().getPlayerList().getPlayers();
		if (keepers.isEmpty()) return;
		for (Slot w : wheel) {
			Objective o = sb.getObjective(w.obj);
			if (o == null) continue;
			Set<Integer> out = new HashSet<>();
			if (pid != null) for (Entity e : of(w.tag)) if (e.isAlive() && e.getType() == w.type) { Integer p = Faces.get(e, pid); if (p != null) out.add(p); }
			for (ServerPlayer pl : keepers) {
				if (!pl.isAlive()) continue;
				boolean keep = pl.entityTags().contains(keepTag);
				Integer me = pid == null ? null : Faces.get(pl, pid), v = Faces.get(pl, o);
				if (!keep && pl.tickCount < 200) { if (v != null && v >= 0) sb.resetSinglePlayerScore(pl, o); continue; }          // (just joined: they went home when you left)
				if (me != null && out.contains(me) && !(v != null && v <= -1)) { v = 5; }
				if (v != null && v >= 1) { v = v - 1; Faces.set(pl, o, v); }
				if (v != null && v == 0) ServerFunctionManager.execute(keep ? w.lost : w.gone, base.withEntity(pl).withLevel(pl.level()));
			}
		}
	}

	static void unlit() {
		for (Unr u : unlit)
			for (Entity e : of(u.tags[0])) {
				if (e.isRemoved() || !(e instanceof net.minecraft.world.entity.Display.ItemDisplay d) || !tagged(e, u.tags, u.nots)) continue;
				d.setBrightnessOverride(null);
				e.addTag("bm.rplit");
			}
	}

	static void back(CommandSourceStack base) {
		Objective arwt = sb.getObjective("bm.arwt");
		for (ServerPlayer pl : base.getServer().getPlayerList().getPlayers()) {
			boolean inGutter = gutter != null && pl.level().dimension() == gutter;
			for (Back b : back) {
				Objective cd = sb.getObjective(b.cd);
				if (cd == null) continue;
				Integer c = Faces.get(pl, cd);
				// (7.0, the owner: "followers who faint to dread shadows don't return even with return after fainting on", "Emma & Leo didn't even respawn after 2 minutes tho": it looked for a rest of two minutes only just begun; and with the perk that makes it 45 seconds, or 80, there's never one of those. Now it's a rest that's begun: none a second ago, and most of a minute of it now)
				String rk = pl.getStringUUID() + b.cd; int was = REST.getOrDefault(rk, 0), is = c == null ? 0 : c; if (is > 0) REST.put(rk, is); else REST.remove(rk);
				if (!pl.entityTags().contains(b.tag)) {
					if (!inGutter && c != null && (c >= b.min || is >= 36 && was <= 1)) pl.addTag(b.tag);
					continue;
				}
				if (c != null && c >= 1) continue;
				if (arwt != null) { Integer t = Faces.get(pl, arwt); if (t != null && t >= 1) continue; }
				ServerFunctionManager.execute(b.fn, Faces.at(base, pl, pl.level()));
			}
		}
	}
}
