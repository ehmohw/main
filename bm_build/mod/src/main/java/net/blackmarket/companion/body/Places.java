package net.blackmarket.companion.body;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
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
 * 3.4n: PARTS PLACED BY THE COMPANION (the pack's half: modplace.py). A custom mob's place function used to teleport every
 * part with its own command - a scan of every item display in the world per part, 1,154 of them over 87 rigs. With the mod,
 * the function places only its first part (the root), marks the rest of that call's parts with one scan (bm.mpg = the call's
 * number * 4096 + the rig's table) and returns. Here, after the tick's functions, each marked part goes where the rest of
 * the function's lines would have put it: the call's position and facing are read back from the root (its spot less its
 * offset, its yaw less its turn), and each part's offset is laid out along the same level axes the lines use.
 *
 * Nothing is saved but positions (which the pack sets afresh every tick anyway) and a score that is reset at once. Without
 * the mod, or with #noplace bm.mod set, the pack's lines run as ever; if the tables can't be read, the mod sets #noplace to 2
 * itself so the pack keeps placing.
 */
public final class Places {
	private Places() {}

	record Line(String[] tags, double x, double y, double z, float yaw) {}

	static Line[][] tables = new Line[0][];
	static final Set<Entity> MARKED = Collections.newSetFromMap(new IdentityHashMap<>());
	static boolean running;
	static long placed;

	/** from PlaceMarkMixin: a score set in bm.mpg - a part marked by a place function this tick */
	public static void mark(ScoreHolder h, Objective o) {
		if (!running && h instanceof Display d && "bm.mpg".equals(o.getName())) MARKED.add(d);
	}

	static void load(MinecraftServer s) {
		var log = org.slf4j.LoggerFactory.getLogger("bmcompanion");
		Line[][] t = null;
		var res = s.getResourceManager().getResource(Identifier.fromNamespaceAndPath("bm", "mod/places.json"));
		if (res.isPresent()) {
			try (Reader r = res.get().openAsReader()) {
				JsonArray ts = JsonParser.parseReader(r).getAsJsonObject().getAsJsonArray("tables");
				t = new Line[ts.size()][];
				for (int k = 0; k < ts.size(); k++) {
					JsonArray ps = ts.get(k).getAsJsonObject().getAsJsonArray("p");
					t[k] = new Line[ps.size()];
					for (int i = 0; i < ps.size(); i++) {
						JsonObject p = ps.get(i).getAsJsonObject();
						JsonArray tg = p.getAsJsonArray("t"), o = p.getAsJsonArray("o");
						String[] tags = new String[tg.size()];
						for (int j = 0; j < tags.length; j++) tags[j] = tg.get(j).getAsString();
						t[k][i] = new Line(tags, o.get(0).getAsDouble(), o.get(1).getAsDouble(), o.get(2).getAsDouble(), p.get("r").getAsFloat());
					}
				}
			} catch (Exception ex) {
				log.warn("Black Market: the part-placing tables didn't load ({}); the pack places parts itself", ex.toString());
				t = null;
			}
		}
		var sb = s.getScoreboard();
		var mod = sb.getObjective("bm.mod");
		if (t == null) {
			tables = new Line[0][];
			if (mod != null && res.isPresent()) sb.getOrCreatePlayerScore(ScoreHolder.forNameOnly("#noplace"), mod).set(2);
			return;
		}
		tables = t;
		if (mod != null) {
			var np = sb.getPlayerScoreInfo(ScoreHolder.forNameOnly("#noplace"), mod);
			if (np != null && np.value() == 2) sb.resetSinglePlayerScore(ScoreHolder.forNameOnly("#noplace"), mod);
		}
		log.info("Black Market: part placing - {} rigs", tables.length);
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(Places::load);
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((s, rm, ok) -> load(s));
	}

	/** right before ChunkMap.sendEntityChanges() for this level (and before Glue carries the parts on with their hosts) */
	public static void run(ServerLevel level) {
		if (MARKED.isEmpty()) return;
		List<Entity> marked = new ArrayList<>();
		var it = MARKED.iterator();
		while (it.hasNext()) {
			Entity e = it.next();
			if (e.isRemoved()) { it.remove(); continue; }
			if (e.level() == level) { marked.add(e); it.remove(); }
		}
		if (marked.isEmpty()) return;
		placeMarked(level.getServer(), marked);
	}

	/** end-of-tick cleanup: flush any marked entities from levels that didn't tick and reset the call counter */
	public static void finishTick(MinecraftServer s) {
		if (!MARKED.isEmpty()) {
			List<Entity> rest = new ArrayList<>(MARKED);
			MARKED.clear();
			placeMarked(s, rest);
		}
		var sb = s.getScoreboard();
		var mod = sb.getObjective("bm.mod");
		if (mod != null) sb.getOrCreatePlayerScore(ScoreHolder.forNameOnly("#mpc"), mod).set(0);
	}

	private static void placeMarked(MinecraftServer s, List<Entity> marked) {
		var sb = s.getScoreboard();
		var obj = sb.getObjective("bm.mpg");
		if (obj == null) return;
		running = true;
		try {
			Map<Integer, List<Entity>> calls = new HashMap<>();
			for (Entity e : marked) {
				var info = sb.getPlayerScoreInfo(e, obj);
				if (info == null) continue;
				sb.resetSinglePlayerScore(e, obj);
				if (!e.isRemoved()) calls.computeIfAbsent(info.value(), v -> new ArrayList<>()).add(e);
			}
			for (var c : calls.entrySet()) {
				int k = c.getKey() & 4095;
				if (k >= tables.length) continue;
				Line[] t = tables[k];
				Entity[] at = new Entity[t.length];
				for (Entity e : c.getValue()) {
					Set<String> tags = e.entityTags();
					for (int i = 0; i < t.length; i++) {
						boolean all = true;
						for (String g : t[i].tags) if (!tags.contains(g)) { all = false; break; }
						if (all) { if (at[i] == null) at[i] = e; break; }
					}
				}
				Entity root = at[0];
				if (root == null) continue;
				float ctx = root.getYRot() - t[0].yaw;
				double a = Math.toRadians(ctx), cos = Math.cos(a), sin = Math.sin(a);
				// ^x ^y ^z at pitch 0: left (cos, 0, sin) * x, up * y, forward (-sin, 0, cos) * z
				double ox = root.getX() - (cos * t[0].x - sin * t[0].z), oy = root.getY() - t[0].y, oz = root.getZ() - (sin * t[0].x + cos * t[0].z);
				if (!(root.level() instanceof ServerLevel lvl)) continue;
				for (int i = 1; i < t.length; i++) {
					Entity e = at[i];
					if (e == null) continue;
					Line l = t[i];
					double x = ox + cos * l.x - sin * l.z, y = oy + l.y, z = oz + sin * l.x + cos * l.z;
					if (e.level() != lvl) continue;
					e.teleportTo(lvl, x, y, z, Set.of(), ctx + l.yaw, 0f, true);
					placed++;
				}
			}
		} finally {
			running = false;
		}
	}
}
