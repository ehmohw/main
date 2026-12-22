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
		// (3.6j: all of them come round before any comes again, and never the same one twice running)
		var used = USED.computeIfAbsent(key + "/" + what, k -> new java.util.ArrayList<>());
		List<String> left = l.stream().filter(s -> !used.contains(s)).toList();
		if (left.isEmpty()) { String last = used.get(used.size() - 1); used.clear(); used.add(last); left = l.stream().filter(s -> !s.equals(last)).toList(); }
		return left.get(ThreadLocalRandom.current().nextInt(left.size()));
	}

	private static final Map<String, List<String>> USED = new HashMap<>();
	private static final List<Map<String, Map<String, List<String>>>> ALL = new java.util.ArrayList<>();

	/** it's been said (asked for isn't said: a busy moment turns lines away) */
	private static void used(Map<String, Map<String, List<String>>> all, String key, String s) {
		var m = all.get(key);
		if (m != null) for (var e : m.entrySet()) if (e.getValue().size() > 1 && e.getValue().contains(s)) { USED.computeIfAbsent(key + "/" + e.getKey(), k -> new java.util.ArrayList<>()).add(s); return; }
	}

	/** f says it (to p), with a face and a move if its body has them */
	static boolean say(ServerPlayer p, TamableAnimal f, String s, Chatter.Kind k, String face, String move) {
		var i = s == null || !f.isAlive() ? null : Crew.info(f);
		if (i == null) return false;
		String raw = s;
		s = s.replace("{you}", p.getGameProfile().name());
		Life.S st = Life.STATES.get(f);
		if (st == null ? !Speech.say(f, i.key(), i.name(), i.color(), s, p, k) : !Life.sayText(st, s, k)) return false;
		for (var all : ALL) used(all, i.key(), raw);
		if (st == null) return true;
		if (!face.isEmpty()) Life.face(f, st.r, face, 80);
		if (!move.isEmpty() && !Life.busy(st) && !st.act.equals("dance")) Life.gesture(f, move, 24, p.getId());
		return true;
	}
}
