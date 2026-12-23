package net.blackmarket.companion.body;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreHolder;

import java.io.Reader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 3.4n: LOOP LINES THAT WAIT FOR THEIR ENTITIES (the pack's half: modtags.py). ~3,000 of the pack's loop lines start by
 * scanning for an entity of theirs (`execute as @e[type=...,tag=K]`), and are now first asked `unless score #K bm.mtag matches 0`.
 * Here the score is kept: 0 while no entity a selector could find carries tag K, 1 the moment one does (an entity added to a
 * level's lookup - the very set @e searches - or given the tag), so a line later in the same tick never misses one. Exact
 * counts are taken at the start of each tick; a score is written only when it changes. Without the mod the pack's load leaves
 * every score unset, and every line runs.
 */
public final class Present {
	private Present() {}

	static MinecraftServer server;
	static Objective obj;
	static Map<String, Set<Entity>> byTag = new HashMap<>();
	static final Map<String, Integer> written = new HashMap<>();

	static void load(MinecraftServer s) {
		server = s;
		Map<String, Set<Entity>> m = new HashMap<>();
		var res = s.getResourceManager().getResource(Identifier.fromNamespaceAndPath("bm", "mod/present.json"));
		if (res.isPresent()) {
			try (Reader r = res.get().openAsReader()) {
				for (JsonElement e : JsonParser.parseReader(r).getAsJsonObject().getAsJsonArray("tags"))
					m.put(e.getAsString(), Collections.newSetFromMap(new IdentityHashMap<>()));
			} catch (Exception ex) {
				net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: the entity-presence tags didn't load: {}", ex.toString());
				m.clear();
			}
		}
		for (ServerLevel l : s.getAllLevels())
			for (Entity e : l.getAllEntities())
				for (String t : e.entityTags()) { var set = m.get(t); if (set != null) set.add(e); }
		byTag = m;
		written.clear();
		obj = s.getScoreboard().getObjective("bm.mtag");
		net.blackmarket.companion.BMCompanion.LOG.info("Black Market: {} loop tags wait for their entities", m.size());
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(Present::load);
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((s, rm, ok) -> load(s));
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> { byTag = new HashMap<>(); own.values().forEach(Set::clear); Rig.clear(); server = null; obj = null; });
		ServerTickEvents.START_SERVER_TICK.register(Present::tick);
	}

	/** 3.5s: tags the mod itself follows (nothing in the pack asks for them): the loaded entities carrying one, without walking
	 *  every entity in the world each second to find them. Named once, before the server starts; never null after that. */
	private static final Map<String, Set<Entity>> own = new HashMap<>();

	public static void watch(String... tags) {
		for (String t : tags) own.computeIfAbsent(t, k -> Collections.newSetFromMap(new IdentityHashMap<>()));
	}

	/** a copy, safe to discard from */
	public static List<Entity> watched(String t) {
		var set = own.get(t);
		if (set == null || set.isEmpty()) return List.of();
		set.removeIf(e -> e.isRemoved() || !(e.level() instanceof ServerLevel l) || l.getEntity(e.getId()) != e || !e.entityTags().contains(t));
		return new ArrayList<>(set);
	}

	/** the loaded entities carrying tag t (null if the pack doesn't list it) - kept current within the tick */
	public static Set<Entity> entities(String t) { return byTag.get(t); }

	static boolean server(Entity e) { return server != null && !e.level().isClientSide(); }

	static void on(String t) {
		if (obj == null) return;
		Integer w = written.get(t);
		if (w != null && w == 1) return;
		server.getScoreboard().getOrCreatePlayerScore(ScoreHolder.forNameOnly("#" + t), obj).set(1);
		written.put(t, 1);
	}

	public static void added(Entity e) {
		Dropped.added(e);                                // (3.4p: the item entities, for the lines that wait for one on the ground)
		if (e instanceof net.minecraft.world.entity.Display d && !e.level().isClientSide()) Rig.added(d);      // (3.7c: the models' parts, by tag)
		Unseen.added(e);                                 // (3.4p: and mobs not yet seen, for the new-mob rolls)
		if (e.level().isClientSide()) return;
		for (String t : e.entityTags()) { var mine = own.get(t); if (mine != null) mine.add(e); }
		if (!server(e)) return;
		for (String t : e.entityTags()) { var set = byTag.get(t); if (set != null) { set.add(e); on(t); } }
	}

	public static void removed(Entity e) {
		Dropped.removed(e);
		if (e instanceof net.minecraft.world.entity.Display d && !e.level().isClientSide()) Rig.removed(d);
		if (!e.level().isClientSide()) for (String t : e.entityTags()) { var mine = own.get(t); if (mine != null) mine.remove(e); }
		if (!server(e)) return;
		for (String t : e.entityTags()) { var set = byTag.get(t); if (set != null) set.remove(e); }
	}

	public static void tagged(Entity e, String t) {
		if (e instanceof net.minecraft.world.entity.Display d && !e.level().isClientSide()) Rig.tagged(d, t);
		var mine = own.get(t);
		if (mine != null && !e.level().isClientSide()) mine.add(e);
		if (!server(e)) return;
		var set = byTag.get(t);
		if (set == null) return;
		set.add(e);
		on(t);
	}

	public static void untagged(Entity e, String t) {
		Unseen.untagged(e, t);
		if (e instanceof net.minecraft.world.entity.Display d && !e.level().isClientSide()) Rig.untagged(d, t);
		var mine = own.get(t);
		if (mine != null) mine.remove(e);
		if (!server(e)) return;
		var set = byTag.get(t);
		if (set != null) set.remove(e);
	}

	static void tick(MinecraftServer s) {
		if (byTag.isEmpty()) return;
		if (obj == null || obj != s.getScoreboard().getObjective("bm.mtag")) { obj = s.getScoreboard().getObjective("bm.mtag"); written.clear(); }
		if (obj == null) return;
		var sb = s.getScoreboard();
		boolean open = Glue.flag(s, "#nogate");          // (scoreboard players set #nogate bm.mod 1: every line runs, as without the mod - a test's A/B)
		ScoreHolder ok = ScoreHolder.forNameOnly("#mtag_ok");
		if (sb.getPlayerScoreInfo(ok, obj) == null) { written.clear(); sb.getOrCreatePlayerScore(ok, obj).set(1); }   // (the pack's load reset them all)
		for (var en : byTag.entrySet()) {
			Set<Entity> set = en.getValue();
			set.removeIf(e -> e.isRemoved() || !(e.level() instanceof ServerLevel l) || l.getEntity(e.getId()) != e || !e.entityTags().contains(en.getKey()));
			int v = set.isEmpty() && !open ? 0 : 1;
			Integer w = written.get(en.getKey());
			if (w != null && w == v) continue;
			sb.getOrCreatePlayerScore(ScoreHolder.forNameOnly("#" + en.getKey()), obj).set(v);
			written.put(en.getKey(), v);
		}
	}
}
