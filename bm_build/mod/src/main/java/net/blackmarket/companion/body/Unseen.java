package net.blackmarket.companion.body;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreHolder;

import java.io.Reader;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

/**
 * 3.4p: THE NEW-MOB ROLLS WAIT FOR A NEW MOB (the pack's half: modseen.py). Each second the pack looks through each kind of mob
 * it dresses for one not yet tagged bm.seen; each such line now first asks `unless score #<kind> bm.mseen matches 0`. Here every
 * loaded mob of a listed kind without bm.seen is noted as it loads (or as bm.seen comes off it), dropped once it's tagged or
 * gone, and each kind's score set to 0 or 1 at the start of each tick - written only when it changes.
 */
public final class Unseen {
	private Unseen() {}

	static final String SEEN = "bm.seen";
	static Map<EntityType<?>, String> kinds = Map.of();
	static final Set<Entity> waiting = Collections.newSetFromMap(new IdentityHashMap<>());
	static final Map<String, Integer> written = new HashMap<>();

	static void load(MinecraftServer s) {
		Map<EntityType<?>, String> m = new HashMap<>();
		var res = s.getResourceManager().getResource(Identifier.fromNamespaceAndPath("bm", "mod/unseen.json"));
		if (res.isPresent()) {
			try (Reader r = res.get().openAsReader()) {
				for (JsonElement e : JsonParser.parseReader(r).getAsJsonObject().getAsJsonArray("kinds")) {
					String k = e.getAsString();
					BuiltInRegistries.ENTITY_TYPE.getOptional(Identifier.withDefaultNamespace(k)).ifPresent(t -> m.put(t, k));
				}
			} catch (Exception ex) {
				net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: the new-mob list didn't load: {}", ex.toString());
				m.clear();
			}
		}
		kinds = m;
		written.clear();
		waiting.clear();
		for (ServerLevel l : s.getAllLevels()) for (Entity e : l.getAllEntities()) added(e);   // (those loaded before)
		if (!m.isEmpty()) net.blackmarket.companion.BMCompanion.LOG.info("Black Market: {} new-mob rolls wait for a new mob", m.size());
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(Unseen::load);
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((s, rm, ok) -> load(s));
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> { waiting.clear(); kinds = Map.of(); });
		ServerTickEvents.START_SERVER_TICK.register(Unseen::tick);
	}

	/** from Present's hooks: an entity loaded, or bm.seen taken off one */
	static void added(Entity e) {
		if (kinds.containsKey(e.getType()) && !e.level().isClientSide() && !e.entityTags().contains(SEEN)) waiting.add(e);
	}
	static void untagged(Entity e, String t) { if (SEEN.equals(t)) added(e); }

	static void tick(MinecraftServer s) {
		if (kinds.isEmpty()) return;
		var sb = s.getScoreboard();
		Objective obj = sb.getObjective("bm.mseen");
		if (obj == null) return;
		boolean open = Glue.flag(s, "#nogate");          // (scoreboard players set #nogate bm.mod 1: every line runs, as without the mod)
		ScoreHolder ok = ScoreHolder.forNameOnly("#mseen_ok");
		if (sb.getPlayerScoreInfo(ok, obj) == null) { written.clear(); sb.getOrCreatePlayerScore(ok, obj).set(1); }   // (the pack's load reset them)
		waiting.removeIf(e -> e.isRemoved() || e.entityTags().contains(SEEN));
		Set<String> have = new HashSet<>();
		for (Entity e : waiting) have.add(kinds.get(e.getType()));
		for (String k : kinds.values()) {
			int v = open || have.contains(k) ? 1 : 0;
			Integer w = written.get(k);
			if (w != null && w == v) continue;
			sb.getOrCreatePlayerScore(ScoreHolder.forNameOnly("#" + k), obj).set(v);
			written.put(k, v);
		}
	}
}
