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
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;

import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 3.4q: ORPHANED HOSTS (the pack's half: modorph.py). Once a second each follower host asks whether its head part is still with it
 * (its tags, its id, within reach); three seconds without and the bare host is dropped. Here that's counted in Java on the pack's
 * own score (bm.orph), and the pack's p173/orph/drop runs, as the host and at it, for the drop. A host without an id is left to
 * the pack's own function. #orphans bm.mod 1 tells the pack's lines to stand down; #noorphans 1 hands them back (A/B).
 */
public final class Orphans {
	private Orphans() {}

	static final class Part { EntityType<?> type; String[] tags; int r; }
	static final class Host { String k, tag; EntityType<?> type; Part[] parts; CommandFunction<CommandSourceStack> own; }
	static List<Host> hosts = List.of();
	static CommandFunction<CommandSourceStack> drop;

	static void load(MinecraftServer s) {
		List<Host> hs = new ArrayList<>();
		CommandFunction<CommandSourceStack> d = null;
		var res = s.getResourceManager().getResource(Identifier.fromNamespaceAndPath("bm", "mod/orphans.json"));
		if (res.isPresent()) {
			try (Reader r = res.get().openAsReader()) {
				JsonObject root = JsonParser.parseReader(r).getAsJsonObject();
				d = Faces.fn(s, root.get("drop").getAsString());
				if (d == null) throw new IllegalStateException("the drop function is missing");
				for (JsonElement el : root.getAsJsonArray("hosts")) {
					JsonObject o = el.getAsJsonObject();
					Host h = new Host();
					h.k = o.get("k").getAsString(); h.tag = o.get("tag").getAsString();
					h.type = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(o.get("type").getAsString()));
					h.own = Faces.fn(s, "bm:p173/orph/" + h.k);
					if (h.own == null) throw new IllegalStateException("an orphan check is missing for " + h.k);
					List<Part> ps = new ArrayList<>();
					for (JsonElement q : o.getAsJsonArray("parts")) {
						JsonObject p = q.getAsJsonObject();
						Part x = new Part();
						x.type = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(p.get("type").getAsString()));
						x.tags = p.getAsJsonArray("tags").asList().stream().map(JsonElement::getAsString).toArray(String[]::new);
						x.r = p.get("r").getAsInt();
						ps.add(x);
					}
					h.parts = ps.toArray(Part[]::new);
					hs.add(h);
				}
			} catch (Exception ex) {
				net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: the orphan checks didn't load, the pack keeps them: {}", ex.toString());
				hs.clear(); d = null;
			}
		}
		hosts = hs; drop = d;
		net.blackmarket.companion.BMCompanion.LOG.info("Black Market: {} orphan checks kept by the Companion", hs.size());
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(Orphans::load);
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((s, rm, ok) -> load(s));
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> { hosts = List.of(); drop = null; });
		ServerTickEvents.START_SERVER_TICK.register(Orphans::tick);       // (after Present: its sets are current)
	}

	static final ScoreHolder ORPHANS = ScoreHolder.forNameOnly("#orphans");
	static Scoreboard sb;
	static Objective pid, orph;

	static void tick(MinecraftServer s) {
		if (hosts.isEmpty()) return;
		sb = s.getScoreboard();
		Objective mod = sb.getObjective("bm.mod");
		if (mod == null) return;
		pid = sb.getObjective("bm.pid"); orph = sb.getObjective("bm.orph");
		boolean on = pid != null && orph != null && drop != null && !Glue.flag(s, "#noorphans");
		Faces.sb = sb;
		Faces.set(ORPHANS, mod, on ? 1 : 0);
		if (!on || !net.blackmarket.companion.Perf.every(s.getTickCount(), 20, 16)) return;
		CommandSourceStack base = s.getFunctions().getGameLoopSender();
		for (Host h : hosts) {
			Set<Entity> set = Present.entities(h.tag);
			if (set == null || set.isEmpty()) continue;
			for (Entity e : set.toArray(Entity[]::new)) {
				if (e.isRemoved() || e.getType() != h.type || !(e.level() instanceof ServerLevel lvl)) continue;
				try { one(h, e, lvl, base); }
				catch (Exception ex) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: an orphan check failed ({})", h.k, ex); }
			}
		}
		sweepLimbs(s);                       // (6.9/8.2g: runs on the same staggered 20-tick slot as Orphans)
	}

	private static final java.util.Map<java.util.UUID, Integer> LIMB_MISS = new java.util.HashMap<>();
	/** 8.2g: Precomputed O(1) follower part tag prefixes (e.g. "bm.ep_", "bm.lp_") avoiding 44-entry Roster loops per ItemDisplay. */
	private static java.util.Set<String> PART_PREFIXES;
	public static void clearCache() { PART_PREFIXES = null; }
	private static boolean hasFollowerPartPrefix(Entity d) {
		java.util.Set<String> pre = PART_PREFIXES;
		if (pre == null) {
			pre = new java.util.HashSet<>();
			for (var rf : net.blackmarket.companion.life.Roster.all()) if (rf.pre != null && !rf.pre.isEmpty()) pre.add(rf.pre);
			PART_PREFIXES = pre;
		}
		for (String t : d.entityTags()) {
			int u = t.indexOf('_');
			if (u > 3 && t.startsWith("bm.") && pre.contains(t.substring(0, u + 1))) return true;
		}
		return false;
	}

	/** 4.1e: Sweep orphaned or duplicate follower ItemDisplay limb parts left behind after dismiss/chunk-unload/handover */
	private static final class FabricLoaderDev { static final boolean DEV = net.fabricmc.loader.api.FabricLoader.getInstance().isDevelopmentEnvironment(); }
	/** which part of whose it is: its tags, but for those that come and go */
	private static String known(Entity d) {
		var t = new java.util.TreeSet<String>(); for (String x : d.entityTags()) if (!x.startsWith("bm.mt") && !x.equals("bm.lfn") && !x.equals("bm.rplit") && !x.equals("bm.seen") && !x.equals("bm.new")) t.add(x);
		return t + "|" + Faces.get(d, pid);
	}
	private static void sweepLimbs(MinecraftServer s) {
		if (!net.blackmarket.companion.life.Roster.ready()) return;
		var liveParts = new java.util.HashSet<java.util.UUID>(); var worn = new java.util.HashSet<String>();
		for (Bodies.Body b : Bodies.all()) {
			if (b.host.isRemoved() || !b.host.isAlive()) continue;
			for (var d : b.parts) { liveParts.add(d.getUUID()); worn.add(known(d)); }
		}
		var seen = new java.util.HashSet<java.util.UUID>();
		for (ServerLevel lv : s.getAllLevels()) {
			for (var p : lv.players()) {
				for (var d : lv.getEntitiesOfClass(net.minecraft.world.entity.Display.ItemDisplay.class, p.getBoundingBox().inflate(48))) {
					if (d.isRemoved() || d.tickCount < 40 || !seen.add(d.getUUID())) continue;
					if (d.entityTags().contains("bm.lifeprop") || d.entityTags().contains("bm.npc") || d.entityTags().contains("bm.hput")) continue;
					if (liveParts.contains(d.getUUID())) { LIMB_MISS.remove(d.getUUID()); continue; }
					if (Bodies.skipPart(d)) continue;
					// Check if this display carries a roster follower body-part prefix (e.g. bm.ch_armr, bm.ep_body)
					boolean isFollowerPart;
					if (net.blackmarket.companion.Perf.enabled) {
						isFollowerPart = hasFollowerPartPrefix(d);
					} else {
						isFollowerPart = false;
						for (var rf : net.blackmarket.companion.life.Roster.all()) {
							if (net.blackmarket.companion.life.Roster.role(rf, d) != null) { isFollowerPart = true; break; }
						}
					}
					if (!isFollowerPart) continue;
					if (liveParts.contains(d.getUUID())) { LIMB_MISS.remove(d.getUUID()); continue; }
					// 4.4: Apophiss's mace, at the far end of his tail, isn't one of his body's parts: it was thrown out every six seconds, the pack built all of him again, and he blinked out of existence (the owner). Whoever's met in the
					// world lost their limbs to it as well. A part's a stray only if there's nobody by for it to belong to, or whoever it is has one like it already
					if (!worn.contains(known(d)) && !lv.getEntities(d, d.getBoundingBox().inflate(16), h -> (h instanceof net.minecraft.world.entity.LivingEntity || h instanceof net.minecraft.world.entity.Interaction) && h.isAlive() && !(h instanceof net.minecraft.world.entity.player.Player) && Bodies.kin(d, h)).isEmpty()) { LIMB_MISS.remove(d.getUUID()); continue; }
					int n = LIMB_MISS.merge(d.getUUID(), 1, Integer::sum);
					if (n >= 3) {
						if (FabricLoaderDev.DEV) org.slf4j.LoggerFactory.getLogger("bmcompanion").info("SWEPT {}", d.entityTags());
						d.discard();
						LIMB_MISS.remove(d.getUUID());
					}
				}
			}
		}
		if (LIMB_MISS.size() > 256) LIMB_MISS.clear();
	}

	static void one(Host h, Entity e, ServerLevel lvl, CommandSourceStack base) {
		Integer me = Faces.get(e, pid);
		if (me == null) { ServerFunctionManager.execute(h.own, Faces.at(base, e, lvl)); return; }   // (the pack's own, exactly)
		if (has(h, e, lvl, me)) { Faces.set(e, orph, 0); return; }
		int n = Faces.get0(e, orph) + 1;
		Faces.set(e, orph, n);
		if (n >= 3) ServerFunctionManager.execute(drop, Faces.at(base, e, lvl));
	}

	static boolean has(Host h, Entity e, ServerLevel lvl, int me) {
		for (Part p : h.parts) {
			Set<Entity> them = Present.entities(p.tags[0]);
			if (them == null) continue;
			outer:
			for (Entity d : them) {
				if (d.isRemoved() || d.getType() != p.type || d.level() != lvl || d.distanceToSqr(e) > (double) p.r * p.r) continue;
				for (String t : p.tags) if (!d.entityTags().contains(t)) continue outer;
				Integer v = Faces.get(d, pid);
				if (v != null && v == me) return true;
			}
		}
		return false;
	}
}
