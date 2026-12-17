package net.blackmarket.companion.body;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.functions.CommandFunction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerFunctionManager;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.List;

/**
 * 3.4n: THE PACK'S DIMENSIONS, KEPT BY THE COMPANION (the pack's half: moddim.py). The Gilded Gutter's and the Hollow Throne's
 * rules for the players in them - the heist's fall-out catch, 'belong', strays sent out, the gems and the crew, the lair's
 * ward, the honours - were lines in the pack's loops, each a scan of every player every tick or second whether or not anyone
 * was there. With the mod, the pack writes them to bm:mod/dim/<dim>_<tick|fast|second> and its loops skip them; here they run
 * on the same beat (every tick, every 5th, every 20th), at the start of the tick as the loops did - and only while a player is
 * actually in that dimension. Nothing is added to the world; without the mod the loops run the same lines as ever.
 */
public final class Dims {
	private Dims() {}

	record Dim(Identifier level, CommandFunction<CommandSourceStack>[] beats) {}
	static final String[] DIMS = {"gutter", "hollow_throne"};
	static final String[] BEATS = {"tick", "fast", "second"};
	static final int[] EVERY = {1, 5, 20};
	static List<Dim> dims = List.of();
	static long ticks;

	@SuppressWarnings("unchecked")
	static void load(MinecraftServer s) {
		List<Dim> out = new ArrayList<>();
		for (String d : DIMS) {
			CommandFunction<CommandSourceStack>[] fs = new CommandFunction[BEATS.length];
			boolean any = false;
			for (int i = 0; i < BEATS.length; i++) {
				fs[i] = s.getFunctions().get(Identifier.fromNamespaceAndPath("bm", "mod/dim/" + d + "_" + BEATS[i])).orElse(null);
				any |= fs[i] != null;
			}
			if (any) out.add(new Dim(Identifier.fromNamespaceAndPath("bm", d), fs));
		}
		dims = out;
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(Dims::load);
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((s, rm, ok) -> load(s));
		ServerTickEvents.START_SERVER_TICK.register(Dims::tick);     // (after markPresent: the loops have already let go of these lines)
	}

	static void tick(MinecraftServer s) {
		ticks++;
		if (dims.isEmpty()) return;
		// (#dims bm.mod 1: the loops' copies stand down; #nodims bm.mod 1 hands the lines back to them - a test's A/B)
		var o = s.getScoreboard().getObjective("bm.mod");
		if (o == null) return;
		boolean on = !Glue.flag(s, "#nodims");
		var h = net.minecraft.world.scores.ScoreHolder.forNameOnly("#dims");
		var cur = s.getScoreboard().getPlayerScoreInfo(h, o);
		if (cur == null || cur.value() != (on ? 1 : 0)) s.getScoreboard().getOrCreatePlayerScore(h, o).set(on ? 1 : 0);
		if (!on) return;
		CommandSourceStack src = null;
		for (Dim d : dims) {
			ServerLevel l = null;
			for (ServerLevel w : s.getAllLevels()) if (w.dimension().identifier().equals(d.level)) { l = w; break; }
			if (l == null || l.players().isEmpty()) continue;
			for (int i = 0; i < BEATS.length; i++) {
				if (d.beats[i] == null || ticks % EVERY[i] != 0) continue;
				if (src == null) src = s.getFunctions().getGameLoopSender();
				try { ServerFunctionManager.execute(d.beats[i], src); }
				catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("bm:mod/dim/{}_{} failed", d.level.getPath(), BEATS[i], e); }
			}
		}
	}
}
