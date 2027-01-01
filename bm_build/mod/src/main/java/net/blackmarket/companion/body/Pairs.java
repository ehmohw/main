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
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerFunctionManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;

import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 3.4p: PAIRS AND CHAMPION STRIKES (the pack's half: modpairs.py). Once a second each follower out checks for a partner of the same
 * owner within 16 blocks (its owner within 24), and each Champion counts its strike cooldown down and, unheld, with a hostile within
 * 12, strikes. Nearly every second that comes to nothing; here those answers are found in Java, and the pack's own function runs, as
 * the follower and at it, only when it might do something (it makes every check again). The cooldown is counted on the pack's score
 * (bm.prcd). #pairs / #strikes bm.mod 1 tell the pack's loop lines to stand down; #nopairs / #nostrikes 1 hand them back (A/B).
 */
public final class Pairs {
	private Pairs() {}

	static final class Partner { String tag; String[] nots; EntityType<?> type; }
	static final class Pair { String k, tag; EntityType<?> type; CommandFunction<CommandSourceStack> fn; Partner[] partners; }
	static final class Hold { String obj; boolean neg; Integer lo, hi; }
	static final class Strike { String k, tag; EntityType<?> type; CommandFunction<CommandSourceStack> fn; Hold[] holds; }
	static List<Pair> pairs = List.of();
	static List<Strike> strikes = List.of();
	static final TagKey<EntityType<?>> HOSTILE = TagKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("bm", "hostile"));

	static EntityType<?> type(JsonObject o) {
		return BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(o.get("type").getAsString()));
	}

	static void load(MinecraftServer s) {
		List<Pair> ps = new ArrayList<>();
		List<Strike> ss = new ArrayList<>();
		var res = s.getResourceManager().getResource(Identifier.fromNamespaceAndPath("bm", "mod/pairs.json"));
		if (res.isPresent()) {
			try (Reader r = res.get().openAsReader()) {
				JsonObject root = JsonParser.parseReader(r).getAsJsonObject();
				for (JsonElement el : root.getAsJsonArray("pairs")) {
					JsonObject o = el.getAsJsonObject();
					Pair p = new Pair();
					p.k = o.get("k").getAsString(); p.tag = o.get("tag").getAsString(); p.type = type(o);
					p.fn = Faces.fn(s, o.get("fn").getAsString());
					if (p.fn == null) throw new IllegalStateException("a pair function is missing for " + p.k);
					List<Partner> pp = new ArrayList<>();
					for (JsonElement q : o.getAsJsonArray("partners")) {
						Partner x = new Partner();
						x.tag = q.getAsJsonObject().get("tag").getAsString(); x.type = type(q.getAsJsonObject());
						x.nots = q.getAsJsonObject().getAsJsonArray("nots").asList().stream().map(JsonElement::getAsString).toArray(String[]::new);
						pp.add(x);
					}
					p.partners = pp.toArray(Partner[]::new);
					ps.add(p);
				}
				for (JsonElement el : root.getAsJsonArray("strikes")) {
					JsonObject o = el.getAsJsonObject();
					Strike t = new Strike();
					t.k = o.get("k").getAsString(); t.tag = o.get("tag").getAsString(); t.type = type(o);
					t.fn = Faces.fn(s, o.get("fn").getAsString());
					if (t.fn == null) throw new IllegalStateException("a strike function is missing for " + t.k);
					List<Hold> hs = new ArrayList<>();
					for (JsonElement q : o.getAsJsonArray("holds")) {
						JsonObject h = q.getAsJsonObject();
						Hold x = new Hold();
						x.obj = h.get("obj").getAsString(); x.neg = h.get("neg").getAsBoolean();
						x.lo = h.get("lo").isJsonNull() ? null : h.get("lo").getAsInt();
						x.hi = h.get("hi").isJsonNull() ? null : h.get("hi").getAsInt();
						hs.add(x);
					}
					t.holds = hs.toArray(Hold[]::new);
					ss.add(t);
				}
			} catch (Exception ex) {
				net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: the pairs and strikes didn't load, the pack keeps them: {}", ex.toString());
				ps.clear(); ss.clear();
			}
		}
		pairs = ps; strikes = ss;
		net.blackmarket.companion.BMCompanion.LOG.info("Black Market: {} pair checks and {} Champion strikes kept by the Companion", ps.size(), ss.size());
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(Pairs::load);
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((s, rm, ok) -> load(s));
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> { pairs = List.of(); strikes = List.of(); });
		ServerTickEvents.START_SERVER_TICK.register(Pairs::tick);        // (after Present: its sets are current)
	}

	static final ScoreHolder PAIRS = ScoreHolder.forNameOnly("#pairs"), STRIKES = ScoreHolder.forNameOnly("#strikes");
	static Scoreboard sb;
	static Objective pid, prcd;

	static void tick(MinecraftServer s) {
		if (pairs.isEmpty() && strikes.isEmpty()) return;
		sb = s.getScoreboard();
		Objective mod = sb.getObjective("bm.mod");
		if (mod == null) return;
		pid = sb.getObjective("bm.pid"); prcd = sb.getObjective("bm.prcd");
		boolean pOn = !pairs.isEmpty() && pid != null && !Glue.flag(s, "#nopairs");
		boolean sOn = !strikes.isEmpty() && prcd != null && !Glue.flag(s, "#nostrikes");
		Faces.sb = sb;
		Faces.set(PAIRS, mod, pOn ? 1 : 0);
		Faces.set(STRIKES, mod, sOn ? 1 : 0);
		if (!net.blackmarket.companion.Perf.every(s.getTickCount(), 20, 8)) return;
		CommandSourceStack base = s.getFunctions().getGameLoopSender();
		if (pOn) for (Pair p : pairs) {
			Set<Entity> hosts = Present.entities(p.tag);
			if (hosts == null || hosts.isEmpty()) continue;
			for (Entity e : hosts.toArray(Entity[]::new)) {
				if (e.isRemoved() || e.getType() != p.type || e.entityTags().contains("bm.ffpet") || !(e.level() instanceof ServerLevel lvl)) continue;
				try { if (pairNear(p, e, lvl)) ServerFunctionManager.execute(p.fn, Faces.at(base, e, lvl)); }
				catch (Exception ex) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: a pair check failed ({})", p.k, ex); }
			}
		}
		if (sOn) for (Strike t : strikes) {
			Set<Entity> hosts = Present.entities(t.tag);
			if (hosts == null || hosts.isEmpty()) continue;
			for (Entity e : hosts.toArray(Entity[]::new)) {
				if (e.isRemoved() || e.getType() != t.type || !e.entityTags().contains("bm.champ") || !(e.level() instanceof ServerLevel lvl)) continue;
				try { if (strikeReady(t, e, lvl)) ServerFunctionManager.execute(t.fn, Faces.at(base, e, lvl)); }
				catch (Exception ex) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: a Champion strike failed ({})", t.k, ex); }
			}
		}
	}

	/** the pack's pair check would call a pair: its owner within 24, and a partner with its id within 16 */
	static boolean pairNear(Pair p, Entity e, ServerLevel lvl) {
		Integer me = Faces.get(e, pid);
		if (me == null) return false;
		if (!(e instanceof OwnableEntity oe) || !(oe.getOwner() instanceof ServerPlayer o)) return false;
		if (o.level() != lvl || o.distanceToSqr(e) > 24 * 24) return false;
		for (Partner q : p.partners) {
			Set<Entity> them = Present.entities(q.tag);
			if (them == null) continue;
			for (Entity f : them) {
				if (f.isRemoved() || f.getType() != q.type || f.level() != lvl || f.distanceToSqr(e) > 16 * 16) continue;
				boolean out = false;
				for (String n : q.nots) if (f.entityTags().contains(n)) { out = true; break; }
				if (!out && me.equals(Faces.get(f, pid))) return true;
			}
		}
		return false;
	}

	static boolean matches(Integer v, Hold h) {
		if (v == null) return false;
		return (h.lo == null || v >= h.lo) && (h.hi == null || v <= h.hi);
	}

	/** the pack's strike check would get past its holds: counts the cooldown down here, as its first line does */
	static boolean strikeReady(Strike t, Entity e, ServerLevel lvl) {
		Integer cd = Faces.get(e, prcd);
		if (cd != null && cd >= 1) { Faces.set(e, prcd, Math.max(0, cd - (cd % 2 == 0 && net.blackmarket.companion.life.Hearts.spirits(e) ? 2 : 1))); return false; }       // (in high spirits: ready sooner)
		for (Hold h : t.holds) {
			Objective o = sb.getObjective(h.obj);
			boolean m = o != null && matches(Faces.get(e, o), h);
			if (m != h.neg) return false;
		}
		if (e instanceof TamableAnimal ta && ta.isOrderedToSit()) return false;
		for (Entity r : e.getPassengers()) if (r instanceof Player) return false;
		AABB box = e.getBoundingBox().inflate(13);
		for (Entity f : lvl.getEntities((Entity) null, box, x -> x.getType().builtInRegistryHolder().is(HOSTILE))) {
			Set<String> tg = f.entityTags();
			if (tg.contains("bm.npc") || tg.contains("bm.wil_body") || tg.contains("bm.named")) continue;
			if (f.distanceToSqr(e) <= 12 * 12) return true;
		}
		return false;
	}
}
