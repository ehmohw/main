package net.blackmarket.companion.life;

import net.blackmarket.companion.body.Crew;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.TamableAnimal;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/** 3.6e: the line files all share a shape: "@follower", then "key: a line | another" */
final class Words {
	private Words() {}

	static List<String> lines(String file) {
		try (var in = new java.io.BufferedReader(new InputStreamReader(Words.class.getResourceAsStream("/data/bmcompanion/" + file), StandardCharsets.UTF_8))) { return in.lines().filter(l -> !l.isBlank() && !l.startsWith("#")).toList(); }
		catch (Exception e) { org.slf4j.LoggerFactory.getLogger("bmcompanion").warn("{} didn't read: {}", file, e.toString()); return List.of(); }
	}

	static Map<String, Map<String, List<String>>> read(String file) {
		Map<String, Map<String, List<String>>> all = new HashMap<>();
		Map<String, List<String>> who = null;
		for (String l : lines(file)) {
			if (l.startsWith("@")) { who = all.computeIfAbsent(l.substring(1).trim(), k -> new HashMap<>()); continue; }
			int c = l.indexOf(": ");
			who.put(l.substring(0, c), List.of(l.substring(c + 2).split(" \\| ")));
		}
		ALL.add(all);
		return all;
	}

	static String one(Map<String, Map<String, List<String>>> all, String key, String what) {
		var m = all.get(key);
		var l = m == null ? null : m.get(what);
		if (l == null) return null;
		if (l.size() == 1) return l.get(0);
		return Heard.pick(key, l);                                                             // (3.7f: what's been said longest ago, or never)
	}

	private static final List<Map<String, Map<String, List<String>>>> ALL = new java.util.ArrayList<>();

	/** f says it (to p), with a face and a move if its body has them */
	static boolean say(ServerPlayer p, TamableAnimal f, String s, Chatter.Kind k, String face, String move) {
		var i = s == null || !f.isAlive() ? null : Crew.info(f);
		if (i == null || Rooms.unseen || "shadow".equals(i.key())) return false;                 // (3.7k: at home, and only a spectator about; 8.3g: The Shadow never speaks generic/home lines)
		s = s.replace("{you}", p.getGameProfile().name());
		Life.S st = Life.STATES.get(f);
		if (st == null ? !Speech.say(f, i.key(), i.name(), i.color(), s, p, k) : !Life.sayText(st, s, k)) return false;
		if (st == null) return true;
		if (!face.isEmpty()) Life.face(f, st.r, face, 80);
		if (!move.isEmpty() && !Life.busy(st) && !st.act.equals("dance")) Life.gesture(f, move, 24, p.getId());
		return true;
	}
}
