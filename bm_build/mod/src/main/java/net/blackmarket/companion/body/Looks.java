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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;

import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 3.4o: THE FOLLOWERS' LOOKS, KEPT BY THE COMPANION (the pack's half: modlooks.py). Every fifth tick, for each follower out:
 * its rare aura, if its owner carries the aura's tag (phase138), and its gilded / outfit / elemental sparkle, by the cosmetic
 * its owner picked (phase147, phase221). The asking is done here; the particles are still the pack's own functions, run as
 * before (an aura as the follower, a sparkle as its owner, both at the follower). #looks bm.mod 1 tells the pack's lines to
 * stand down; #nolooks bm.mod 1 hands them back (a test's A/B).
 */
public final class Looks {
	private Looks() {}

	record Cond(boolean neg, String obj, int min, int max) {}
	record Line(String tag, EntityType<?> type, String[] not, String ownerTag, Cond[] conds, CommandFunction<CommandSourceStack> fn) {}
	static List<Line> lines = List.of();
	static long ticks;

	static Line line(MinecraftServer s, JsonObject o, boolean aura) {
		String f = o.get("fn").getAsString();
		var fn = s.getFunctions().get(Identifier.parse(f)).orElseThrow(() -> new IllegalStateException("no " + f));
		List<Cond> cs = new ArrayList<>();
		if (!aura)
			for (JsonElement c : o.getAsJsonArray("conds")) {
				JsonObject x = c.getAsJsonObject();
				cs.add(new Cond(x.get("neg").getAsBoolean(), x.get("obj").getAsString(), x.get("min").getAsInt(), x.get("max").getAsInt()));
			}
		return new Line(o.get("tag").getAsString(), BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(o.get("type").getAsString())),
				o.getAsJsonArray("not").asList().stream().map(JsonElement::getAsString).toArray(String[]::new),
				aura ? o.get("owner_tag").getAsString() : null, cs.toArray(Cond[]::new), fn);
	}

	static void load(MinecraftServer s) {
		List<Line> out = new ArrayList<>();
		var res = s.getResourceManager().getResource(Identifier.fromNamespaceAndPath("bm", "mod/looks.json"));
		if (res.isPresent()) {
			try (Reader r = res.get().openAsReader()) {
				JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
				for (JsonElement e : o.getAsJsonArray("aura")) out.add(line(s, e.getAsJsonObject(), true));
				for (JsonElement e : o.getAsJsonArray("spark")) out.add(line(s, e.getAsJsonObject(), false));
			} catch (Exception ex) {
				net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: the looks didn't load, the pack keeps them: {}", ex.toString());
				out.clear();
			}
		}
		lines = out;
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(Looks::load);
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((s, rm, ok) -> load(s));
		ServerTickEvents.START_SERVER_TICK.register(Looks::tick);
	}

	static void tick(MinecraftServer s) {
		ticks++;
		if (lines.isEmpty()) return;
		Scoreboard sb = s.getScoreboard();
		Objective mod = sb.getObjective("bm.mod");
		if (mod == null) return;
		boolean on = !Glue.flag(s, "#nolooks");
		ScoreHolder h = ScoreHolder.forNameOnly("#looks");
		var cur = sb.getPlayerScoreInfo(h, mod);
		if (cur == null || cur.value() != (on ? 1 : 0)) sb.getOrCreatePlayerScore(h, mod).set(on ? 1 : 0);
		if (!on || ticks % 5 != 0) return;
		CommandSourceStack base = s.getFunctions().getGameLoopSender();
		for (Line l : lines) {
			Set<Entity> hosts = Present.entities(l.tag);
			if (hosts == null || hosts.isEmpty()) continue;
			hosts:
			for (Entity e : hosts.toArray(Entity[]::new)) {
				if (e.isRemoved() || !e.isAlive() || e.getType() != l.type || !(e.level() instanceof ServerLevel lvl)) continue;
				for (String t : l.not) if (e.entityTags().contains(t)) continue hosts;
				if (!(e instanceof OwnableEntity oe)) continue;
				Entity owner = oe.getOwner();
				if (owner == null) continue;
				if (l.ownerTag != null && !owner.entityTags().contains(l.ownerTag)) continue;
				for (Cond c : l.conds) {
					Objective o = sb.getObjective(c.obj);
					if (o == null) continue hosts;                 // (the pack's line can't run without it either)
					var si = sb.getPlayerScoreInfo(owner, o);
					boolean in = si != null && si.value() >= c.min && si.value() <= c.max;
					if (in == c.neg) continue hosts;
				}
				CommandSourceStack src = base.withEntity(l.ownerTag != null ? e : owner).withLevel(lvl).withPosition(e.position()).withRotation(e.getRotationVector());
				try { ServerFunctionManager.execute(l.fn, src); }
				catch (Exception ex) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: a look failed ({})", l.tag, ex); }
			}
		}
	}
}
