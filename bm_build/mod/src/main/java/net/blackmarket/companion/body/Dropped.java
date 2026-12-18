package net.blackmarket.companion.body;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreHolder;

import java.io.Reader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 3.4p: LOOP LINES THAT WAIT FOR AN ITEM ON THE GROUND (the pack's half: moddrops.py). ~40 loop lines look through every dropped
 * item for one of the pack's, and now first ask `unless score #<id> bm.mdrop matches 0`. Here the loaded item entities are kept
 * as they load and unload (Present's hooks), and at the start of each tick the pack's items among them are counted and each score
 * set to 0 or 1 - written only when it changes. Without the mod the pack's load leaves the scores unset and every line runs.
 */
public final class Dropped {
	private Dropped() {}

	/** one item the pack's lines wait for: score holder #h, known by custom_data field k (= v, or a 1b flag) */
	record Spec(String h, String k, String v, boolean flag) {}

	static List<Spec> specs = List.of();
	static final Set<ItemEntity> items = Collections.newSetFromMap(new IdentityHashMap<>());
	static final Map<String, Integer> written = new HashMap<>();

	static void load(MinecraftServer s) {
		List<Spec> m = new ArrayList<>();
		var res = s.getResourceManager().getResource(Identifier.fromNamespaceAndPath("bm", "mod/dropped.json"));
		if (res.isPresent()) {
			try (Reader r = res.get().openAsReader()) {
				for (JsonElement e : JsonParser.parseReader(r).getAsJsonObject().getAsJsonArray("items")) {
					var o = e.getAsJsonObject();
					m.add(new Spec(o.get("h").getAsString(), o.get("k").getAsString(), o.has("v") ? o.get("v").getAsString() : null,
						o.has("flag") && o.get("flag").getAsBoolean()));
				}
			} catch (Exception ex) {
				net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: the dropped-item list didn't load: {}", ex.toString());
				m.clear();
			}
		}
		specs = m;
		written.clear();
		items.clear();
		for (ServerLevel l : s.getAllLevels()) for (Entity e : l.getAllEntities()) if (e instanceof ItemEntity ie) items.add(ie);   // (those loaded before)
		if (!m.isEmpty()) net.blackmarket.companion.BMCompanion.LOG.info("Black Market: {} loop items wait for one on the ground", m.size());
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(Dropped::load);
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((s, rm, ok) -> load(s));
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> { items.clear(); specs = List.of(); });
		ServerTickEvents.START_SERVER_TICK.register(Dropped::tick);
	}

	/** from Present's hooks: an entity loaded or unloaded */
	static void added(Entity e) { if (e instanceof ItemEntity ie && !e.level().isClientSide()) items.add(ie); }
	static void removed(Entity e) { if (e instanceof ItemEntity ie) items.remove(ie); }

	static void tick(MinecraftServer s) {
		if (specs.isEmpty()) return;
		var sb = s.getScoreboard();
		Objective obj = sb.getObjective("bm.mdrop");
		if (obj == null) return;
		boolean open = Glue.flag(s, "#nogate");          // (scoreboard players set #nogate bm.mod 1: every line runs, as without the mod)
		ScoreHolder ok = ScoreHolder.forNameOnly("#mdrop_ok");
		if (sb.getPlayerScoreInfo(ok, obj) == null) { written.clear(); sb.getOrCreatePlayerScore(ok, obj).set(1); }   // (the pack's load reset them)
		Set<String> have = new HashSet<>();
		if (!open) {
			items.removeIf(Entity::isRemoved);
			for (ItemEntity ie : items) {
				CustomData cd = ie.getItem().get(DataComponents.CUSTOM_DATA);
				if (cd == null) continue;
				var tag = cd.copyTag();
				for (Spec sp : specs) {
					if (have.contains(sp.h()) || !tag.contains(sp.k())) continue;
					if (sp.flag() ? tag.getByteOr(sp.k(), (byte) 0) == 1 : sp.v().equals(tag.getStringOr(sp.k(), ""))) have.add(sp.h());
				}
			}
		}
		for (Spec sp : specs) {
			int v = open || have.contains(sp.h()) ? 1 : 0;
			Integer w = written.get(sp.h());
			if (w != null && w == v) continue;
			sb.getOrCreatePlayerScore(ScoreHolder.forNameOnly("#" + sp.h()), obj).set(v);
			written.put(sp.h(), v);
		}
	}
}
