package net.blackmarket.companion.body;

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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;

import java.io.Reader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/**
 * 3.4q: THE CHAMPION'S REGALIA (the pack's half: modregalia.py). Once a second the pack marks every regalia piece, each Champion keeps
 * the pieces it wears (its owner's choices: medal, robe and crown, aura), puts any it's missing, counts its ability's cooldown down
 * and uses it on a hostile in reach; unmarked pieces live, the rest are killed, and followers no longer Champions lose their aura tag.
 * Here that block is worked out in Java on the pack's own tags and scores; the pack's p205/sec/<w> runs, as the Champion and at it,
 * only when it has something to do (a piece to put, an ability to use). #regalia bm.mod 1 tells the pack's lines to stand down;
 * #noregalia bm.mod 1 hands them back (A/B).
 */
public final class Regalia {
	private Regalia() {}

	static final class Piece { boolean medal; String a, b; }
	static final class Champ { String k, tag, w; EntityType<?> type; CommandFunction<CommandSourceStack> fn; Piece[] pieces; int foe; }
	static final class Unau { String tag; EntityType<?> type; }
	static List<Champ> champs = List.of();
	static List<Unau> unau = List.of();

	static void load(MinecraftServer s) {
		List<Champ> cs = new ArrayList<>();
		List<Unau> us = new ArrayList<>();
		var res = s.getResourceManager().getResource(Identifier.fromNamespaceAndPath("bm", "mod/regalia.json"));
		if (res.isPresent()) {
			try (Reader r = res.get().openAsReader()) {
				JsonObject root = JsonParser.parseReader(r).getAsJsonObject();
				for (JsonElement el : root.getAsJsonArray("champs")) {
					JsonObject o = el.getAsJsonObject();
					Champ c = new Champ();
					c.k = o.get("k").getAsString(); c.tag = o.get("tag").getAsString(); c.w = o.get("w").getAsString();
					c.type = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(o.get("type").getAsString()));
					c.fn = Faces.fn(s, o.get("fn").getAsString());
					if (c.fn == null) throw new IllegalStateException("a regalia function is missing for " + c.k);
					c.foe = o.get("foe").getAsInt();
					List<Piece> ps = new ArrayList<>();
					for (JsonElement q : o.getAsJsonArray("pieces")) {
						JsonObject p = q.getAsJsonObject();
						Piece x = new Piece();
						x.medal = "md".equals(p.get("flag").getAsString());
						var t = p.getAsJsonArray("tags");
						x.a = t.get(0).getAsString(); x.b = t.get(1).getAsString();
						ps.add(x);
					}
					c.pieces = ps.toArray(Piece[]::new);
					cs.add(c);
				}
				for (JsonElement el : root.getAsJsonArray("unau")) {
					JsonObject o = el.getAsJsonObject();
					Unau u = new Unau();
					u.tag = o.get("tag").getAsString();
					u.type = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(o.get("type").getAsString()));
					us.add(u);
				}
			} catch (Exception ex) {
				net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: the regalia didn't load, the pack keeps it: {}", ex.toString());
				cs.clear(); us.clear();
			}
		}
		champs = cs; unau = us;
		net.blackmarket.companion.BMCompanion.LOG.info("Black Market: the regalia of {} Champions kept by the Companion", cs.size());
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(Regalia::load);
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((s, rm, ok) -> load(s));
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> { champs = List.of(); unau = List.of(); });
		ServerTickEvents.START_SERVER_TICK.register(Regalia::tick);       // (after Present: its sets are current)
	}

	static final ScoreHolder REGALIA = ScoreHolder.forNameOnly("#regalia");
	static Scoreboard sb;
	static Objective pid, chcd;

	static void tick(MinecraftServer s) {
		if (champs.isEmpty()) return;
		sb = s.getScoreboard();
		Objective mod = sb.getObjective("bm.mod");
		if (mod == null) return;
		pid = sb.getObjective("bm.pid"); chcd = sb.getObjective("bm.chcd");
		boolean on = pid != null && chcd != null && !Glue.flag(s, "#noregalia");
		Faces.sb = sb;
		Faces.set(REGALIA, mod, on ? 1 : 0);
		if (!on || !net.blackmarket.companion.Perf.every(s.getTickCount(), 20, 12)) return;
		try { second(s); }
		catch (Exception ex) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: the regalia failed", ex); }
	}

	static Set<Entity> set(String tag) { Set<Entity> e = Present.entities(tag); return e == null ? Set.of() : e; }

	/** (life/Handover) the pieces of one that's being changed for its other body: they're let be */
	private static final Set<Entity> HELD = Collections.newSetFromMap(new java.util.WeakHashMap<>());
	/** the pieces f has on (none, if it's no Champion) */
	public static List<Entity> of(Entity f) {
		List<Entity> o = new ArrayList<>(); if (pid == null || sb == null) return o; Faces.sb = sb; Integer me = Faces.get(f, pid); if (me == null) return o;
		for (Champ c : champs) if (f.entityTags().contains(c.tag)) for (Piece p : c.pieces) for (Entity d : set(p.a)) if (!d.isRemoved() && d.level() == f.level() && me.equals(Faces.get(d, pid)) && d.distanceToSqr(f) < 144 && !o.contains(d)) o.add(d);
		return o;
	}
	/** Live world query (safe mid-tick immediately after summoning regalia before Present refreshes). */
	private static List<Entity> ofLive(Entity f) {
		List<Entity> o = new ArrayList<>(); if (pid == null || sb == null || !(f.level() instanceof ServerLevel lvl)) return o;
		Faces.sb = sb; Integer me = Faces.get(f, pid); if (me == null) return o;
		for (Champ c : champs) if (f.entityTags().contains(c.tag)) for (Piece p : c.pieces) {
			for (Entity d : lvl.getEntitiesOfClass(net.minecraft.world.entity.Display.ItemDisplay.class, f.getBoundingBox().inflate(12), x -> !x.isRemoved() && x.entityTags().contains(p.a) && me.equals(Faces.get(x, pid)))) {
				if (!o.contains(d)) o.add(d);
			}
		}
		return o;
	}
	public static void hold(java.util.Collection<Entity> all) { HELD.addAll(all); }
	/** dressed this moment, and not at the next second. The owner: "Regalia also flashes when a follower is summoned or dismissed in their room" */
	public static List<Entity> now(net.minecraft.world.entity.LivingEntity f) {
		if (!(f.level() instanceof ServerLevel lvl) || champs.isEmpty() || pid == null || sb == null || Glue.flag(lvl.getServer(), "#noregalia")) return List.of();
		Honours.fresh(lvl.getServer()); Faces.sb = sb;
		if (!f.entityTags().contains("bm.champ")) return List.of();
		for (Champ c : champs) if (f.entityTags().contains(c.tag) && f.getType() == c.type) try { one(c, f, lvl, lvl.getServer().getFunctions().getGameLoopSender(), lvl.getServer(), new java.util.HashSet<>(), true); } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: a Champion's regalia failed ({})", c.k, e); }
		return ofLive(f);
	}
	static void second(MinecraftServer s) {
		// (the mark: every piece loaded is doomed unless a Champion or fading farewell body keeps it)
		Set<Entity> doomed = Collections.newSetFromMap(new IdentityHashMap<>());
		for (Entity e : set("bm.chp")) if (!e.isRemoved() && e instanceof net.minecraft.world.entity.Display.ItemDisplay d && !HELD.contains(e) && !Glue.fading(d)) doomed.add(e);
		CommandSourceStack base = s.getFunctions().getGameLoopSender();
		for (Champ c : champs) {
			Set<Entity> hosts = Present.entities(c.tag);
			if (hosts == null || hosts.isEmpty()) continue;
			for (Entity e : hosts.toArray(Entity[]::new)) {
				if (e.isRemoved() || e.getType() != c.type || !(e.level() instanceof ServerLevel lvl)) continue;
				if (e.entityTags().contains("bm.champ")) {
					try { one(c, e, lvl, base, s, doomed, false); }
					catch (Exception ex) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: a Champion's regalia failed ({})", c.k, ex); }
				}
			}
		}
		for (Unau u : unau)
			for (Entity e : set(u.tag).toArray(Entity[]::new))
				if (!e.isRemoved() && e.getType() == u.type && !e.entityTags().contains("bm.champ") && e.entityTags().contains("bm.chau")) e.removeTag("bm.chau");
		// Keep regalia attached to any nearby fading farewell body during despawn / send-home animations!
		if (!doomed.isEmpty()) doomed.removeIf(e -> {
			Integer me = Faces.get(e, pid);
			if (me == null || !(e.level() instanceof ServerLevel lvl)) return false;
			return !lvl.getEntitiesOfClass(net.minecraft.world.entity.Display.class, e.getBoundingBox().inflate(4), d -> Glue.fading(d) && me.equals(Faces.get(d, pid))).isEmpty();
		});
		// (the sweep)
		for (Entity e : doomed) if (!e.isRemoved()) e.discard();
	}

	/** the pack's p205/sec/<w>, line for line: keeps its pieces off the doomed list, and calls the function only for a put or a strike */
	static void one(Champ c, Entity e, ServerLevel lvl, CommandSourceStack base, MinecraftServer s, Set<Entity> doomed, boolean forcePut) {
		Integer me = Faces.get(e, pid);
		if (me == null || me < 1) return;
		boolean md = false, rg = false, au = false;
		for (ServerPlayer p : s.getPlayerList().getPlayers())
			if (me.equals(Faces.get(p, pid))) { var t = p.entityTags(); md |= !t.contains("bm.nomd_" + c.w); rg |= !t.contains("bm.norg_" + c.w); au |= !t.contains("bm.noau_" + c.w); }
		for (Entity a : set("bm.ffa"))
			if (!a.isRemoved() && a instanceof net.minecraft.world.entity.decoration.ArmorStand && me.equals(Faces.get(a, pid))) {
				var t = a.entityTags(); md |= !t.contains("bm.nomd_" + c.w); rg |= !t.contains("bm.norg_" + c.w); au |= !t.contains("bm.noau_" + c.w);
			}
		// (at home: what its owner has it wear, and no aura. Its ability's no use there, and the pack's function wants to know whose it is from a stand that isn't one: a missing piece is put on by itself)
		boolean home = e.entityTags().contains("bm.rmpet");
		if (home) {
			au = false; ServerPlayer p = net.blackmarket.companion.life.Rooms.lord(e);
			if (p != null) { md = !p.entityTags().contains("bm.nomd_" + c.w); rg = !p.entityTags().contains("bm.norg_" + c.w); } else md = rg = true;
		}
		if (au) e.addTag("bm.chau"); else e.removeTag("bm.chau");
		boolean supMedal = net.blackmarket.companion.life.Accessories.suppressesMedal(e);
		boolean supCape = net.blackmarket.companion.life.Accessories.suppressesCape(e);
		boolean supCrown = net.blackmarket.companion.life.Accessories.suppressesCrown(e);
		boolean anySuppressed = false;
		for (Piece p : c.pieces) {
			if (p.medal ? (md && supMedal) : (rg && pieceSuppressed(p, supCrown, supCape))) { anySuppressed = true; break; }
		}
		boolean call = false;
		for (Piece p : c.pieces) {
			boolean show = p.medal ? md && !supMedal : (rg && !pieceSuppressed(p, supCrown, supCape));
			if (!show) {
				if (forcePut) sweepPiece(e, lvl, me, p);
				continue;
			}
			boolean have = false;
			for (Entity d : set(p.a)) {
				if (d.isRemoved() || !(d instanceof net.minecraft.world.entity.Display.ItemDisplay) || d.level() != lvl || !d.entityTags().contains(p.b)) continue;
				if (d.distanceToSqr(e) > 144 || !me.equals(Faces.get(d, pid))) continue;
				doomed.remove(d); have = true;
			}
			if (have) continue;
			if (!home && !forcePut && !anySuppressed) { call = true; continue; }
			var put = Faces.fn(s, "bm:p205/put/" + c.w + "_" + p.b.replace("bm.chq_", ""));
			if (put != null) { Faces.set(ScoreHolder.forNameOnly("#me"), pid, me); Faces.set(ScoreHolder.forNameOnly("#bm.chnew"), sb.getObjective("bm.mtag"), 1); ServerFunctionManager.execute(put, Faces.at(base, e, lvl)); }
		}
		if (home || forcePut) return;
		Integer cd = Faces.get(e, chcd);
		Integer after = cd != null && cd >= 1 ? Integer.valueOf(cd - 1) : cd;
		if (!call && (after == null || after < 1) && foeNear(e, lvl, c.foe)) call = true;
		if (call) {
			ServerFunctionManager.execute(c.fn, Faces.at(base, e, lvl));      // (it does it all again itself, the cooldown too)
			if (anySuppressed) {
				for (Piece p : c.pieces) {
					boolean show = p.medal ? md && !supMedal : (rg && !pieceSuppressed(p, supCrown, supCape));
					if (!show) sweepPiece(e, lvl, me, p);
				}
			}
		}
		else if (after != null && !after.equals(cd)) Faces.set(e, chcd, after);
	}

	/** 4.1f: Match actual regalia piece tags (bm.chq_head / bm.chq_body) as well as legacy crown/cape names. */
	private static boolean pieceSuppressed(Piece p, boolean supCrown, boolean supCape) {
		String tag = p.b == null ? "" : p.b.toLowerCase(java.util.Locale.ROOT);
		if (supCrown && (tag.contains("head") || tag.contains("crown"))) return true;
		if (supCape && (tag.contains("body") || tag.contains("cape") || tag.contains("cloak") || tag.contains("robe"))) return true;
		return false;
	}

	/** Immediately removes any live regalia display matching a suppressed piece on this follower. */
	private static void sweepPiece(Entity e, ServerLevel lvl, Integer me, Piece p) {
		for (Entity d : lvl.getEntitiesOfClass(net.minecraft.world.entity.Display.ItemDisplay.class, e.getBoundingBox().inflate(12),
			x -> !x.isRemoved() && x.entityTags().contains(p.a) && x.entityTags().contains(p.b) && me.equals(Faces.get(x, pid)))) {
			d.discard();
		}
	}

	static boolean foeNear(Entity e, ServerLevel lvl, int r) {
		AABB box = e.getBoundingBox().inflate(r + 1);
		for (Entity f : lvl.getEntities((Entity) null, box, x -> x.getType().builtInRegistryHolder().is(Pairs.HOSTILE))) {
			var tg = f.entityTags();
			if (tg.contains("bm.npc") || tg.contains("bm.wil_body") || tg.contains("bm.named")) continue;
			if (f.distanceToSqr(e) <= (double) r * r) return true;
		}
		return false;
	}
}
