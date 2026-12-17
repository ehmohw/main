package net.blackmarket.companion.body;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreHolder;

import java.io.Reader;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * 3.4n: LOOP LINES THAT WAIT FOR THEIR ITEM (the pack's half: moditems.py). ~180 loop lines look through every player for
 * one carrying a certain item of the pack's, and now first ask `unless score #<id> bm.mitem matches 0`. Here, at the start
 * of each tick, the pack's items carried by anyone online are counted (inventory, armour, off hand, cursor) and each score
 * set to 0 or 1 - written only when it changes. Without the mod the pack's load leaves the scores unset and every line runs.
 */
public final class Carried {
	private Carried() {}

	static Set<String> ids = Set.of();
	static final Map<String, Integer> written = new HashMap<>();

	static void load(MinecraftServer s) {
		Set<String> m = new HashSet<>();
		var res = s.getResourceManager().getResource(Identifier.fromNamespaceAndPath("bm", "mod/carried.json"));
		if (res.isPresent()) {
			try (Reader r = res.get().openAsReader()) {
				for (JsonElement e : JsonParser.parseReader(r).getAsJsonObject().getAsJsonArray("ids")) m.add(e.getAsString());
			} catch (Exception ex) {
				net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: the carried-item list didn't load: {}", ex.toString());
				m.clear();
			}
		}
		ids = m;
		written.clear();
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(Carried::load);
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((s, rm, ok) -> load(s));
		ServerTickEvents.START_SERVER_TICK.register(Carried::tick);
	}

	static void see(ItemStack st, Set<String> into) {
		if (st.isEmpty()) return;
		CustomData cd = st.get(DataComponents.CUSTOM_DATA);
		if (cd == null) return;
		String id = cd.copyTag().getStringOr("bm", "");
		if (!id.isEmpty() && ids.contains(id)) into.add(id);
	}

	static void tick(MinecraftServer s) {
		if (ids.isEmpty()) return;
		Objective obj = s.getScoreboard().getObjective("bm.mitem");
		if (obj == null) return;
		var sb = s.getScoreboard();
		boolean open = Glue.flag(s, "#nogate");          // (scoreboard players set #nogate bm.mod 1: every line runs, as without the mod - a test's A/B)
		ScoreHolder ok = ScoreHolder.forNameOnly("#mitem_ok");
		if (sb.getPlayerScoreInfo(ok, obj) == null) { written.clear(); sb.getOrCreatePlayerScore(ok, obj).set(1); }   // (the pack's load reset them)
		Set<String> have = new HashSet<>();
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			var inv = p.getInventory();
			for (int i = 0; i < inv.getContainerSize(); i++) see(inv.getItem(i), have);
			see(p.containerMenu.getCarried(), have);
		}
		for (String id : ids) {
			int v = have.contains(id) || open ? 1 : 0;
			Integer w = written.get(id);
			if (w != null && w == v) continue;
			sb.getOrCreatePlayerScore(ScoreHolder.forNameOnly("#" + id), obj).set(v);
			written.put(id, v);
		}
	}
}
