package net.blackmarket.companion.body;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.scores.ScoreHolder;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 4.4: AN OPERATOR'S SWITCHES (/bmcompanion switch): the nights, the sales, the hard monsters and the Nether's and the End's weather, each off till it's run again. Kept with the world, as a score the pack
 * asks (phase303: #sw_<what> bm.cfg, 1 = off). Switched off while it's on, a night or a storm passes at once.
 */
public final class Switches {
	private Switches() {}

	/** its name; its score; the score that says it's on now, and what ends it */
	private record S(String name, String tip, String score, String now, String end) {}
	private static final Map<String, S> ALL = new LinkedHashMap<>();
	static {
		ALL.put("elites", new S("Elites and Champions", "Elite and Champion monsters appearing in the world", "#sw_elite", null, null));
		ALL.put("bloodmoons", new S("Blood Moons", "Blood Moons, an Effigy's too", "#sw_blood", "#active", "bm:bloodmoon/end"));
		ALL.put("luckynights", new S("Lucky Nights", "Lucky Nights", "#sw_lucky", "#lnight", "bm:p22/lucky/end"));
		ALL.put("invasions", new S("Invasion Nights", "The Vorn's nights, a beacon's too", "#sw_inv", "#inv", "bm:p32/inv/end"));
		ALL.put("dreadnights", new S("Dread Nights", "Dread Nights, the bell's too", "#sw_dread", "#dnight", "bm:p181/end"));
		ALL.put("darkauctions", new S("Dark Auctions", "The weekly Dark Auction", "#sw_auction", null, null));
		ALL.put("eruptions", new S("Eruptions", "The Nether's eruptions (rare, and a minute long)", "#sw_erupt", "#eru", "bm:p200/eru/end"));
		ALL.put("voidstorms", new S("Void Storms", "The End's storms, when gravity heaves (rare, and a minute long)", "#sw_storm", "#vst", "bm:p200/vst/end"));
		ALL.put("dreadshadows", new S("Dread Shadows", "Dread Shadows, in hard mode: dark copies of your strongest followers", "#sw_shadow", null, null));
		ALL.put("hunters", new S("Hunters", "Hunters, in hard mode: they come for followers with all three honors", "#sw_hunt", null, null));
		ALL.put("elitevorn", new S("Elite Vorn", "The Vorn's great suits: on Invasion Nights, round crashed ships, and under Dreadnoughts", "#sw_evorn", null, null));
		ALL.put("axiomtools", new S("Axiom's Leveler and Pump", "Axiom's tier 3 tools: the leveler (flattens a road) and the pump (removes water and lava)", "#sw_axiom", null, null));
		ALL.put("hardmode", new S("Hard Mode", "Hard mode, whoever has beaten the Hollow King", "#hard", null, null));
	}

	private static int get(MinecraftServer s, String who, String obj) {
		var o = s.getScoreboard().getObjective(obj);
		var i = o == null ? null : s.getScoreboard().getPlayerScoreInfo(ScoreHolder.forNameOnly(who), o);
		return i == null ? 0 : i.value();
	}
	private static void set(MinecraftServer s, String who, String obj, int v) {
		var o = s.getScoreboard().getObjective(obj);
		if (o != null) s.getScoreboard().getOrCreatePlayerScore(ScoreHolder.forNameOnly(who), o).set(v);
	}
	private static void run(MinecraftServer s, String f) { s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), "function " + f); }

	private static boolean on(MinecraftServer s, String k) { return k.equals("hardmode") ? get(s, "#hard", "bm.cfg") == 1 : get(s, ALL.get(k).score, "bm.cfg") != 1; }

	private static Component row(MinecraftServer s, String k) {
		S w = ALL.get(k); boolean on = on(s, k);
		return Component.literal("  " + w.name + ": ").withColor(0xE8E0F0).append(Component.literal(on ? "on" : "off").withColor(on ? 0x8AE08A : 0xFF8A8A)).withStyle(x -> x
			.withClickEvent(new ClickEvent.RunCommand("/bmcompanion switch " + k)).withHoverEvent(new HoverEvent.ShowText(Component.literal(w.tip + ". Click to switch it " + (on ? "off." : "on.")))));
	}

	public static LiteralArgumentBuilder<CommandSourceStack> command() {
		var h = Commands.literal("switch").requires(Commands.hasPermission(new net.minecraft.server.permissions.PermissionCheck.Require(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER))).executes(ctx -> {
			var src = ctx.getSource(); var s = src.getServer();
			src.sendSuccess(() -> Component.literal("Black Market: what happens in this world (click one to change it)").withColor(0xC8A0FF), false);
			for (String k : ALL.keySet()) src.sendSuccess(() -> row(s, k), false);
			return ALL.size();
		});
		for (String k : ALL.keySet()) h.then(Commands.literal(k).executes(ctx -> {
			var src = ctx.getSource(); var s = src.getServer(); S w = ALL.get(k);
			boolean off = on(s, k);
			if (k.equals("hardmode")) run(s, "bm:admin/set/hard_" + (off ? 0 : 1));
			else {
				if (off && w.now != null && get(s, w.now, "bm.bm") >= 1) {
					if (k.equals("eruptions") || k.equals("voidstorms")) set(s, w.now, "bm.bm", 0);
					run(s, w.end);
				}
				set(s, w.score, "bm.cfg", off ? 1 : 0);
			}
			src.sendSuccess(() -> row(s, k), true);
			return on(s, k) ? 1 : 0;
		}));
		return h;
	}
}
