package net.blackmarket.companion.body;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.functions.CommandFunction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerFunctionManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreHolder;

import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 3.4q: THE GOLDEN DOLLS' GIFTS (the pack's half: moddolls.py). Once a second each golden doll set down gives its gift to players
 * a few blocks off, with a glint of wax. With nobody within the glint's reach that does nothing; here the doll waits for someone,
 * and the pack's own p180/gift/<w> runs, as its marker and at it, only then. #dolls bm.mod 1 tells the pack's lines to stand down;
 * #nodolls 1 hands them back (A/B).
 */
public final class Dolls {
	private Dolls() {}

	static final class Doll { String tag; CommandFunction<CommandSourceStack> fn; }
	static List<Doll> dolls = List.of();
	static double reach = 32;

	static void load(MinecraftServer s) {
		List<Doll> ds = new ArrayList<>();
		var res = s.getResourceManager().getResource(Identifier.fromNamespaceAndPath("bm", "mod/dolls.json"));
		if (res.isPresent()) {
			try (Reader r = res.get().openAsReader()) {
				JsonObject root = JsonParser.parseReader(r).getAsJsonObject();
				reach = root.get("reach").getAsDouble();
				for (JsonElement el : root.getAsJsonArray("dolls")) {
					JsonObject o = el.getAsJsonObject();
					Doll d = new Doll();
					d.tag = o.get("tag").getAsString();
					d.fn = Faces.fn(s, o.get("fn").getAsString());
					if (d.fn == null) throw new IllegalStateException("a doll's gift is missing: " + o.get("fn").getAsString());
					ds.add(d);
				}
			} catch (Exception ex) {
				net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: the dolls' gifts didn't load, the pack keeps them: {}", ex.toString());
				ds.clear();
			}
		}
		dolls = ds;
		net.blackmarket.companion.BMCompanion.LOG.info("Black Market: {} golden dolls' gifts wait for someone near", ds.size());
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(Dolls::load);
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((s, rm, ok) -> load(s));
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> dolls = List.of());
		ServerTickEvents.START_SERVER_TICK.register(Dolls::tick);
	}

	static final ScoreHolder DOLLS = ScoreHolder.forNameOnly("#dolls");

	static void tick(MinecraftServer s) {
		if (dolls.isEmpty()) return;
		var sb = s.getScoreboard();
		Objective mod = sb.getObjective("bm.mod");
		if (mod == null) return;
		boolean on = !Glue.flag(s, "#nodolls");
		Faces.sb = sb;
		Faces.set(DOLLS, mod, on ? 1 : 0);
		if (!on || s.getTickCount() % 20 != 0) return;
		CommandSourceStack base = s.getFunctions().getGameLoopSender();
		double r2 = (reach + 1) * (reach + 1);       // (a block's slack: the glint is sent from the block, not the point)
		for (Doll d : dolls) {
			Set<Entity> set = Present.entities(d.tag);
			if (set == null || set.isEmpty()) continue;
			for (Entity e : set.toArray(Entity[]::new)) {
				if (e.isRemoved() || !(e instanceof net.minecraft.world.entity.Marker) || !(e.level() instanceof ServerLevel lvl)) continue;
				boolean near = false;
				for (ServerPlayer p : lvl.players()) if (p.distanceToSqr(e) <= r2) { near = true; break; }
				if (!near) continue;
				try { ServerFunctionManager.execute(d.fn, Faces.at(base, e, lvl)); }
				catch (Exception ex) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: a doll's gift failed ({})", d.tag, ex); }
			}
		}
	}
}
