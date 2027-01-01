package net.blackmarket.companion.body;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.functions.CommandFunction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerFunctionManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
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
 * 3.4p: THE FOLLOW RULES (the pack's half: modfollow.py). Once a second each follower out asks: is its owner online and not
 * stopped, does its ticket match the owner's, is the owner within 96 blocks, does the owner still carry its item (pockets, off
 * hand, cursor, the Partner Wheel's tag) - three seconds without it and it's stashed. Here that's worked out in Java on the pack's
 * own scores (bm.pid, the ticket, bm.fmis); the pack's functions still run for the moments (go home, too far, stash), as the host,
 * at it, with the owner tagged bm.fown as the rule leaves it. #follow bm.mod 1 tells the pack's loop line to stand down;
 * #nofollow bm.mod 1 hands every rule back to it (A/B).
 */
public final class Follow {
	private Follow() {}

	static final class Rule {
		String k, tag, item, pw; String[] nots; EntityType<?> type; Objective tk;
		String tkName;
		CommandFunction<CommandSourceStack> go, far, stash;
	}
	static List<Rule> rules = List.of();

	static void load(MinecraftServer s) {
		List<Rule> out = new ArrayList<>();
		var res = s.getResourceManager().getResource(Identifier.fromNamespaceAndPath("bm", "mod/follow.json"));
		if (res.isPresent()) {
			try (Reader r = res.get().openAsReader()) {
				for (JsonElement el : JsonParser.parseReader(r).getAsJsonObject().getAsJsonArray("rules")) {
					JsonObject o = el.getAsJsonObject();
					Rule f = new Rule();
					f.k = o.get("k").getAsString();
					f.tag = o.get("tag").getAsString();
					f.type = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(o.get("type").getAsString()));
					f.nots = o.getAsJsonArray("nots").asList().stream().map(JsonElement::getAsString).toArray(String[]::new);
					f.tkName = o.get("tk").getAsString();
					f.item = o.get("item").getAsString();
					f.pw = o.get("pw").getAsString();
					f.go = Faces.fn(s, o.get("go").getAsString());
					f.far = Faces.fn(s, o.get("far").getAsString());
					f.stash = Faces.fn(s, o.get("stash").getAsString());
					if (f.go == null || f.far == null || f.stash == null) throw new IllegalStateException("a follow function is missing for " + f.k);
					out.add(f);
				}
			} catch (Exception ex) {
				net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: the follow rules didn't load, the pack keeps them: {}", ex.toString());
				out.clear();
			}
		}
		rules = out;
		net.blackmarket.companion.BMCompanion.LOG.info("Black Market: {} follow rules kept by the Companion", out.size());
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(Follow::load);
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((s, rm, ok) -> load(s));
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> rules = List.of());
		ServerTickEvents.START_SERVER_TICK.register(Follow::tick);       // (after Present: its sets are current)
	}

	static final ScoreHolder FOLLOW = ScoreHolder.forNameOnly("#follow"), ME = ScoreHolder.forNameOnly("#me");
	static Scoreboard sb;
	static Objective pid, fmis;

	static void tick(MinecraftServer s) {
		OneOfEach.tick(s);
		if (rules.isEmpty()) return;
		sb = s.getScoreboard();
		Objective mod = sb.getObjective("bm.mod");
		if (mod == null) return;
		boolean on = !Glue.flag(s, "#nofollow");
		pid = sb.getObjective("bm.pid"); fmis = sb.getObjective("bm.fmis");
		if (pid == null || fmis == null) on = false;            // (not the pack these rules came from: let it run its own)
		Faces.sb = sb;
		Faces.set(FOLLOW, mod, on ? 1 : 0);
		if (!on || !net.blackmarket.companion.Perf.every(s.getTickCount(), 20, 1)) return;
		Faces.rng = sb.getObjective("bm.rng"); Faces.pid = pid; Faces.fmode = sb.getObjective("bm.fmode");
		if (Faces.rng == null) return;
		// (each owner's pockets read once a second, not once per follower)
		Map<Integer, ServerPlayer> byPid = new HashMap<>();
		Map<ServerPlayer, Set<String>> carried = new HashMap<>();
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			Integer v = Faces.get(p, pid);
			if (v != null) byPid.putIfAbsent(v, p);
		}
		CommandSourceStack base = s.getFunctions().getGameLoopSender();
		for (Rule f : rules) {
			Set<Entity> hosts = Present.entities(f.tag);
			if (hosts == null || hosts.isEmpty()) continue;
			if (f.tk == null || f.tk != sb.getObjective(f.tkName)) f.tk = sb.getObjective(f.tkName);
			if (f.tk == null) continue;
			for (Entity e : hosts.toArray(Entity[]::new)) {
				if (e.isRemoved() || !e.isAlive() || e.getType() != f.type || !(e.level() instanceof ServerLevel lvl)) continue;
				boolean skip = false;
				for (String n : f.nots) if (e.entityTags().contains(n)) { skip = true; break; }
				if (skip) continue;
				try { one(f, e, lvl, base, byPid, carried); }
				catch (Exception ex) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: a follow rule failed ({})", f.k, ex); }
			}
		}
	}

	/** (3.5z) e's owner has called another since: this one's an old copy */
	static boolean stale(Entity e) {
		var srv = e.level().getServer();
		if (srv == null) return false;
		Scoreboard b = srv.getScoreboard();
		Objective id = b.getObjective("bm.pid");
		if (id == null) return false;
		for (Rule f : rules) {
			if (!e.entityTags().contains(f.tag) || e.getType() != f.type) continue;
			for (String n : f.nots) if (e.entityTags().contains(n)) return false;
			Objective tk = b.getObjective(f.tkName);
			Integer me = OneOfEach.val(b, e, id), ht = tk == null ? null : OneOfEach.val(b, e, tk);
			if (me == null || ht == null) return false;
			for (ServerPlayer p : srv.getPlayerList().getPlayers()) if (me.equals(OneOfEach.val(b, p, id))) { Integer ot = OneOfEach.val(b, p, tk); return ot != null && ot >= 0 && ht >= 0 && !ht.equals(ot); }
			return false;
		}
		return false;
	}

	static void see(ItemStack st, Set<String> into) {
		if (st.isEmpty()) return;
		CustomData cd = st.get(DataComponents.CUSTOM_DATA);
		if (cd == null) return;
		String id = cd.copyTag().getStringOr("bm", "");
		if (!id.isEmpty()) into.add(id);
	}

	static Set<String> pockets(ServerPlayer p) {
		Set<String> have = new java.util.HashSet<>();
		var inv = p.getInventory();
		for (int i = 0; i < 36; i++) see(inv.getItem(i), have);           // (container.*: the hotbar and the pack)
		see(p.getOffhandItem(), have);
		see(p.containerMenu.getCarried(), have);
		return have;
	}

	/** the pack's rule, line for line; a function it calls runs as the host, at it, with the owner tagged bm.fown */
	static void one(Rule f, Entity e, ServerLevel lvl, CommandSourceStack base, Map<Integer, ServerPlayer> byPid, Map<ServerPlayer, Set<String>> carried) {
		Integer me = Faces.get(e, pid);
		ServerPlayer o = me == null ? null : byPid.get(me);
		Faces.globals(e, 0);
		if (me != null) Faces.set(ME, pid, me);
		CommandSourceStack src = Faces.at(base, e, lvl);
		if (o == null || o.entityTags().contains("bm.stop")) { call(f.go, src, o); return; }
		Integer ot = Faces.get(o, f.tk);
		if (ot == null || ot < 0) { ot = 0; Faces.set(o, f.tk, 0); }
		Integer ht = Faces.get(e, f.tk);
		if (ht == null || ht < 0) { ht = ot; Faces.set(e, f.tk, ot); }
		if (!ht.equals(ot)) {                                              // (3.5z: called again since: an old copy goes without a farewell)
			if (e instanceof net.minecraft.world.entity.TamableAnimal t) OneOfEach.quietly(lvl, t); else call(f.go, src, o);
			return;
		}
		if (o.level() != lvl || o.distanceToSqr(e) > 96 * 96) {
			boolean seen = OneOfEach.seen(lvl, e.position());                // (3.5z: nobody there: no send-off left standing for when you come back)
			boolean keep = o.entityTags().contains("bm.pwkeep");
			if (keep) net.blackmarket.companion.life.Quips.keepLag(o, e);
			var body = seen || !(e instanceof net.minecraft.world.entity.TamableAnimal t) ? List.<net.minecraft.world.entity.Display>of() : OneOfEach.body(lvl, t);
			call(f.far, src, o);
			if (!seen && !e.isAlive()) for (var d : body) d.discard();
			return;
		}
		if (o.entityTags().contains("bm.gvp") || carried.computeIfAbsent(o, Follow::pockets).contains(f.item) || o.entityTags().contains(f.pw)) {
			Faces.set(e, fmis, 0); return;
		}
		int m = Faces.get0(e, fmis) + 1;
		Faces.set(e, fmis, m);
		if (m >= 3) call(f.stash, src, o);
	}

	static void call(CommandFunction<CommandSourceStack> fn, CommandSourceStack src, ServerPlayer o) {
		if (o != null) o.addTag("bm.fown");
		try { ServerFunctionManager.execute(fn, src); }
		finally { if (o != null) o.removeTag("bm.fown"); }
	}
}
