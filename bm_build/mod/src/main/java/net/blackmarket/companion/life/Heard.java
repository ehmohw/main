package net.blackmarket.companion.life;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 3.7f: WHAT'S BEEN SAID LATELY. The owner: "Any way to add logic to the mod so that follower chatter isn't so repetitious?" / "That doesn't mean they can't say the same things again btw. just avoiding repetition."
 * One memory for every line a follower says, wherever it comes from (Chatter tells it), by the real clock, kept with the world. Whoever picks a line asks it (pick): one that hasn't been heard for hours if there
 * is any, else one of those heard longest ago. And small talk that was heard a little while back is let go by (resting): silence is better than the same joke twice.
 */
public final class Heard {
	private static final int KEEP = 400, FRESH = 240;                                  // (lines remembered of each; minutes till one's as good as new)
	private static Map<String, LinkedHashMap<String, Integer>> data = new HashMap<>();      // (follower -> line -> the minute)
	private static Path file;
	private static boolean dirty;

	private Heard() {}

	static void load(MinecraftServer s) {
		file = s.getWorldPath(LevelResource.ROOT).resolve("data").resolve("bmcompanion_heard.json");
		data = new HashMap<>(); dirty = false;
		try {
			if (!Files.exists(file)) return;
			Map<String, LinkedHashMap<String, Integer>> m = new Gson().fromJson(Files.readString(file), new TypeToken<Map<String, LinkedHashMap<String, Integer>>>() {}.getType());
			if (m != null) data = m;
		} catch (Exception e) { org.slf4j.LoggerFactory.getLogger("bmcompanion").warn("Black Market: what's been said didn't load: {}", e.toString()); }
	}

	static void save() {
		if (!dirty || file == null) return;
		try { Files.createDirectories(file.getParent()); Files.writeString(file, new Gson().toJson(data)); dirty = false; }
		catch (Exception e) { org.slf4j.LoggerFactory.getLogger("bmcompanion").warn("Black Market: what's been said didn't save: {}", e.toString()); }
	}

	private static int minute() { return (int) (System.currentTimeMillis() / 60000L); }

	/** a face, a hum, "...": nothing anyone would call a repeat */
	private static boolean slight(String s) { int n = 0; for (int i = 0; i < s.length(); i++) if (Character.isLetter(s.charAt(i))) n++; return n < 9; }

	/** it's been said */
	static void note(String key, String text) {
		if (key == null || slight(text)) return;
		var m = data.computeIfAbsent(key, k -> new LinkedHashMap<>());
		m.remove(text); m.put(text, minute());
		if (m.size() > KEEP) { Iterator<String> it = m.keySet().iterator(); it.next(); it.remove(); }
		dirty = true;
	}

	/** minutes since key said this (its blanks filled in with anything) */
	static int ago(String key, String raw) {
		var m = data.get(key);
		if (m == null || raw == null) return Integer.MAX_VALUE;
		Integer at = m.get(raw);
		if (at == null && raw.indexOf('{') >= 0) {
			String part = "";
			for (String x : raw.split("\\{[^}]*\\}")) if (x.length() > part.length()) part = x;
			if (part.length() > 8) for (var e : m.entrySet()) if (e.getKey().contains(part) && (at == null || e.getValue() > at)) at = e.getValue();
		}
		return at == null ? Integer.MAX_VALUE : Math.max(0, minute() - at);
	}

	/** one of these for key to say: any that's fresh, else one of the third that were said longest ago */
	static String pick(String key, List<String> l) {
		if (l == null || l.isEmpty()) return null;
		var r = ThreadLocalRandom.current();
		if (l.size() == 1) return l.get(0);
		Map<String, Integer> ago = new HashMap<>();
		List<String> fresh = new ArrayList<>();
		for (String s : l) { int a = slight(s) ? 30 + r.nextInt(400) : ago(key, s); ago.put(s, a); if (a >= FRESH) fresh.add(s); }
		if (fresh.isEmpty()) { fresh = new ArrayList<>(l); fresh.sort(Comparator.comparingInt(s -> -ago.get(s))); fresh = fresh.subList(0, Math.max(1, l.size() / 3)); }
		return fresh.get(r.nextInt(fresh.size()));
	}

	/** too soon to say it again? (Only what nobody asked for: answers, warnings and scenes are never turned away.) */
	static boolean resting(String key, String text, Chatter.Kind k) {
		int wait = switch (k) { case IDLE -> 60; case REACT -> 12; default -> 0; };
		return wait > 0 && !slight(text) && ago(key, text) < wait;
	}
}
