package net.blackmarket.companion.life;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.level.block.CropBlock;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 3.6j: WHAT YOU'RE DOING. The owner: "Have followers reaction to certain player actions, like crafting, smelting, anvil repairs, enchanting, trading with
 * villagers, etc." Crafting and smelting come from CraftedMixin, the anvil from AnvilMixin, brewing from BrewMixin; enchanting and trading from the game's
 * own counts of them; a ripe crop from the block broken. It's said once you've shut the window (it would be behind it), one thing at a time, and not every
 * time. Lines: data/bmcompanion/doings.txt.
 */
public final class Doings {
	private Doings() {}

	private static final int EACH = 6000, ANY = 1800;                     // (the same sort of thing: five minutes; any two of them: a minute and a half)
	private static final class At { String owed = ""; int since, any = -100000, enchant = -1, trade = -1; final Map<String, Integer> last = new HashMap<>(); }
	private static final Map<UUID, At> PLAYERS = new HashMap<>();
	static void stopping() { PLAYERS.clear(); }

	static void init() { PlayerBlockBreakEvents.AFTER.register((level, pl, pos, state, be) -> { if (pl instanceof ServerPlayer p && state.getBlock() instanceof CropBlock c && c.isMaxAge(state)) did(p, "a.farm"); }); }

	/** (CraftedMixin) taken out of a crafting grid, or a furnace */
	public static void made(ServerPlayer p) { did(p, p.containerMenu instanceof AbstractFurnaceMenu ? "a.smelt" : "a.craft"); }

	public static void did(ServerPlayer p, String k) {
		if (!Roster.ready() || p.isSpectator()) return;
		At a = PLAYERS.computeIfAbsent(p.getUUID(), u -> new At());
		if (Life.now - a.any < ANY || Life.now - a.last.getOrDefault(k, -100000) < EACH) return;
		if (k.equals("a.craft") && !a.owed.isEmpty()) return;             // (the rarer things first: anything over a bit of crafting)
		a.owed = k; a.since = Life.now;
	}

	/** (Life, once a second) */
	static void tick(ServerPlayer p, List<Life.S> crew, boolean fight) {
		At a = PLAYERS.computeIfAbsent(p.getUUID(), u -> new At());
		int e = p.getStats().getValue(Stats.CUSTOM.get(Stats.ENCHANT_ITEM)), t = p.getStats().getValue(Stats.CUSTOM.get(Stats.TRADED_WITH_VILLAGER));
		if (a.enchant >= 0 && e > a.enchant) did(p, "a.enchant");
		if (a.trade >= 0 && t > a.trade) did(p, "a.trade");
		a.enchant = e; a.trade = t;
		if (a.owed.isEmpty()) return;
		if (p.containerMenu != p.inventoryMenu) { a.since = Life.now; return; }      // (still at it)
		if (Life.now - a.since > 300) { a.owed = ""; return; }                      // (the moment's gone)
		if (fight || Chatter.hushed(p) || !Chatter.still(p) || Life.now - a.since < 10) return;
		List<Life.S> can = new ArrayList<>();
		for (Life.S st : crew) if (st.lying == 0 && st.scene == null && st.f.distanceTo(p) < 14 && Dangers.has(st.r.key, a.owed)) can.add(st);
		Life.S st = Life.pick(can);
		if (st == null) return;
		String face = switch (a.owed) { case "a.anvil", "a.enchant" -> "surprised"; case "a.smelt" -> "smile"; default -> "happy"; };
		String move = switch (a.owed) { case "a.anvil" -> "flinch"; case "a.enchant" -> "lookup"; case "a.craft" -> "nod"; case "a.farm" -> "hop"; default -> "tilt"; };
		if (!Words.say(p, st.f, Dangers.word(st.r.key, a.owed), Chatter.Kind.REACT, face, move)) return;
		a.any = Life.now; a.last.put(a.owed, Life.now); a.owed = "";
		st.lookId = p.getId(); st.lookUntil = Life.now + 60;
	}
}
