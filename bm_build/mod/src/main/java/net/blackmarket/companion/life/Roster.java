package net.blackmarket.companion.life;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;

import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 3.4a: FOLLOWER LIFE's roster - the prominent followers (phase299 builds data/bm/life/roster.json from their rigs and
 * life_lines.py): who each is, how its body hangs together, what it says and likes, and the duo and trio scenes. Read from the
 * world's datapack when the server starts and after every /reload; with no roster (an older pack) follower life does nothing.
 */
public final class Roster {
	private Roster() {}

	public static final class F {
		public final String key, name, pron, host, pre, kind;
		public final int col;
		public final JsonObject j;
		public final List<String> exprs = new ArrayList<>(), loves = new ArrayList<>(), likes = new ArrayList<>(), hates = new ArrayList<>();
		public final Map<String, List<String>> lines = new HashMap<>();
		F(String key, JsonObject j) {
			this.key = key; this.j = j;
			name = j.get("name").getAsString(); pron = j.get("pron").getAsString(); host = j.get("host").getAsString();
			pre = j.get("pre").getAsString(); kind = j.get("kind").getAsString(); col = j.get("col").getAsInt();
			strs(j.getAsJsonArray("exprs"), exprs); strs(j.getAsJsonArray("loves"), loves); strs(j.getAsJsonArray("likes"), likes); strs(j.getAsJsonArray("hates"), hates);
			for (Map.Entry<String, JsonElement> e : j.getAsJsonObject("lines").entrySet()) {
				List<String> l = new ArrayList<>(); strs(e.getValue().getAsJsonArray(), l); lines.put(e.getKey(), l);
			}
		}
		/** "she" / "he" / "it" / "they" */
		public String they() { return switch (pron) { case "her" -> "she"; case "him" -> "he"; case "them" -> "they"; default -> "it"; }; }
		public String wet() { return j.has("wet") ? j.get("wet").getAsString() : "fine"; }
		public String chill() { return j.has("chill") ? j.get("chill").getAsString() : "fine"; }
		public boolean naps() { return !j.has("naps") || j.get("naps").getAsBoolean(); }
		public boolean fetches() { return !j.has("fetches") || j.get("fetches").getAsBoolean(); }
		public boolean animal() { var v = j.getAsJsonObject("voice"); return v != null && "once".equals(v.get("m").getAsString()); }
	}

	static void strs(JsonArray a, List<String> out) { if (a != null) for (JsonElement e : a) out.add(e.getAsString()); }

	private static final Map<String, F> BY_KEY = new LinkedHashMap<>();
	private static final Map<String, F> BY_HOST = new HashMap<>();
	static final List<JsonObject> SCENES = new ArrayList<>();
	static int[] bondAt = { 0 };
	static String[] bondName = { "Friends" };
	/** what a modded client needs (every follower's body, bones, springs and voice - not its lines), as JSON text */
	static String forClient = "";
	static int version;

	public static boolean ready() { return !BY_KEY.isEmpty(); }
	public static F get(String key) { return BY_KEY.get(key); }
	public static java.util.Collection<F> all() { return BY_KEY.values(); }

	/** the roster entry of a follower's host (by its tag, bm.<ab>pet), or null */
	public static F of(Entity e) {
		if (BY_HOST.isEmpty()) return null;
		for (String t : e.entityTags()) { F f = BY_HOST.get(t); if (f != null) return f; }
		return null;
	}

	/** a part's role in its follower's body: the rest of its tag after the follower's prefix (bm.ep_head -> head) */
	public static String role(F f, Entity part) {
		if (f == null) return null; if (f.key.equals("axiom") && part.entityTags().contains("bm.chp_axiom")) return "medal";          // (6.3: it goes where his turret goes: client Stomp)
		for (String t : part.entityTags()) if (t.startsWith(f.pre)) {
			String r = t.substring(f.pre.length());
			if (!r.equals("pet") && !r.equals("boss") && !r.isEmpty()) return r.equals("torso") && f.key.equals("zib") ? "body" : r;
		}
		return null;
	}

	public static String bondName(int pts) {
		String n = bondName[0];
		for (int i = 0; i < bondAt.length; i++) if (pts >= bondAt[i]) n = bondName[i];
		return n;
	}

	public static int bondLevel(int pts) {
		int l = 0;
		for (int i = 0; i < bondAt.length; i++) if (pts >= bondAt[i]) l = i;
		return l;
	}

	public static float bondProgress(int pts) {
		int l = bondLevel(pts);
		if (l + 1 >= bondAt.length) return 1.0f;
		int lo = bondAt[l], hi = bondAt[l + 1];
		return hi <= lo ? 1.0f : Math.max(0f, Math.min(1f, (float) (pts - lo) / (hi - lo)));
	}

	public static int bondNext(int pts) {
		int l = bondLevel(pts);
		return (l + 1 >= bondAt.length) ? bondAt[l] : bondAt[l + 1];
	}

	public static int bondMaxLevel() { return Math.max(0, bondAt.length - 1); }

	public static void load(MinecraftServer s) {
		BY_KEY.clear(); BY_HOST.clear(); SCENES.clear(); forClient = "";
		var res = s.getResourceManager().getResource(Identifier.fromNamespaceAndPath("bm", "life/roster.json"));
		if (res.isEmpty()) return;
		try (Reader r = res.get().openAsReader()) {
			JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
			JsonObject cl = new JsonObject();
			for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("f").entrySet()) {
				F f = new F(e.getKey(), e.getValue().getAsJsonObject());
				BY_KEY.put(f.key, f);
				BY_HOST.put(f.host, f);
				JsonObject c = new JsonObject();
				for (String k : new String[] { "name", "col", "kind", "parent", "bones", "springs", "voice" }) if (f.j.has(k)) c.add(k, f.j.get(k));
				cl.add(f.key, c);
			}
			for (JsonElement e : o.getAsJsonArray("scenes")) SCENES.add(e.getAsJsonObject());
			JsonArray b = o.getAsJsonArray("bond");
			int baseLen = b.size();
			int targetLen = Math.max(baseLen, 101);                  // (7.0: to 100, where the heirlooms are. It was 30, and so nobody could ever get there)
			bondAt = new int[targetLen]; bondName = new String[targetLen];
			for (int i = 0; i < baseLen; i++) { bondAt[i] = b.get(i).getAsJsonArray().get(0).getAsInt(); bondName[i] = b.get(i).getAsJsonArray().get(1).getAsString(); }
			for (int i = baseLen; i < targetLen; i++) {
				// (7.0, the owner: "Add a cap at level 20 for XP so it doesn't get insanely and incrementally harder. Lower the current amount required past level 15. My Emma has been stuck at level 16 for awile": 180 to 300 up to 15, as it was; 180 to 200 from there to 20; and 200 each after that, all the way)
				int step = i <= 15 ? 180 + (i - baseLen) * 15 : Math.min(200, 180 + (i - 16) * 5);
				bondAt[i] = bondAt[i - 1] + step;
				bondName[i] = i >= 100 ? "Forever" : i >= 75 ? "Starbound" : i >= 50 ? "Mythic" : i >= 30 ? "Eternal" : i >= 24 ? "Legendary" : i >= 18 ? "Soulbound" : i >= 12 ? "Devoted" : "Kindred";
			}
			forClient = cl.toString();
			version++;
			org.slf4j.LoggerFactory.getLogger("bmcompanion").info("Black Market: follower life - {} followers, {} scenes", BY_KEY.size(), SCENES.size());
		} catch (Exception ex) {
			org.slf4j.LoggerFactory.getLogger("bmcompanion").warn("Black Market: the follower-life roster didn't load: {}", ex.toString());
			BY_KEY.clear(); BY_HOST.clear();
		}
	}
}
