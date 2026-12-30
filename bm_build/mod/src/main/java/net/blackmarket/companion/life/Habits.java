package net.blackmarket.companion.life;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * WHAT IT'S DONE TODAY. The owner: "Add a guard against followers doing repetitious things on the same day, much like the chatter guard" / "it's ok for a follower to do some things multiple times a day (like reading, exercising, etc). just ... ensure activities don't
 * get spammed" / "I still want the guard to implement daily limits on some things that should realistically only be done 1-2x a day". So two rules:
 *   DAILY   some things only bear doing so often in a day (rearranging the shelf, a dance party, a mad dash round the room)
 *   REST    the rest as often as it likes, but never the same thing again till it's had a while off it, and what it's done least today comes first (pick)
 * It's for what they think of themselves: what you ask for, or a command, is always done (and counted). A day is the world's, or twenty minutes, whichever's over first: a world whose clock is stopped has days too. Kept with the household (Town).
 */
final class Habits {
	private Habits() {}

	private static final Map<String, Integer> DAILY = Map.ofEntries(
		Map.entry("tricks", 2), Map.entry("ac:evil", 2), Map.entry("ac:outside", 2), Map.entry("soar", 1), Map.entry("shoewash", 1), Map.entry("tricked", 6), Map.entry("pillow", 1), Map.entry("ac:tidy", 2), Map.entry("ty.do", 2), Map.entry("ty.say", 1), Map.entry("wd.you", 3), Map.entry("wd.mob", 1), Map.entry("wd.sun", 1), Map.entry("wd.view", 2), Map.entry("recall", 1),
		Map.entry("stock", 4), Map.entry("toss", 1), Map.entry("ac:care cook", 2), Map.entry("ac:shelf", 1), Map.entry("ac:memory", 1), Map.entry("ac:wall", 1), Map.entry("ac:hobby", 2), Map.entry("ac:pray", 1), Map.entry("ac:fart", 1), Map.entry("ac:pet", 3), Map.entry("ac:paint", 2), Map.entry("ac:darts", 3), Map.entry("ac:spar", 2), Map.entry("cf.offer", 1), Map.entry("ac:nap", 2), Map.entry("ac:fd bell", 1), Map.entry("ac:fd clock", 1), Map.entry("ac:fd cake", 1), Map.entry("ac:fd pot", 1), Map.entry("ac:fd water", 2), Map.entry("ac:fd ghast", 1), Map.entry("ac:fd note", 1), Map.entry("ac:fd golem", 1), Map.entry("ac:fd statue", 1), Map.entry("ac:fd egg", 1), Map.entry("ac:fd press", 1), Map.entry("dress", 1), Map.entry("art", 2),
		Map.entry("gossip", 2), Map.entry("tale", 2), Map.entry("tea", 2), Map.entry("eat", 2), Map.entry("books", 1), Map.entry("dance", 1), Map.entry("fit", 1), Map.entry("game", 1),
		Map.entry("nap", 1), Map.entry("lounge", 3), Map.entry("glad", 3), Map.entry("prank", 2), Map.entry("zoom", 1), Map.entry("bounce", 1), Map.entry("night dash", 1));
	/** ticks before it'd do the same again (a minute's 1200) */
	private static final Map<String, Integer> REST = Map.ofEntries(
		Map.entry("tricks", 4000), Map.entry("ac:evil", 6000), Map.entry("ac:outside", 3600), Map.entry("tricked", 1600), Map.entry("ac:tidy", 5000), Map.entry("wd.you", 2400), Map.entry("wd.view", 5000),
		Map.entry("ac:read", 3000), Map.entry("ac:care cook", 6000), Map.entry("ac:snack", 4000), Map.entry("ac:tea", 4000), Map.entry("ac:loaf", 3000), Map.entry("ac:fit", 4000), Map.entry("ac:train", 3600), Map.entry("ac:dance", 4000), Map.entry("ac:disc", 3600), Map.entry("ac:hobby", 5000), Map.entry("ac:pet", 4000), Map.entry("ac:paint", 5000), Map.entry("ac:darts", 4000), Map.entry("ac:spar", 4000), Map.entry("ac:nap", 6000), Map.entry("ac:brew", 1200), Map.entry("fd", 1500),
		Map.entry("stock", 1500), Map.entry("seat", 2000), Map.entry("liked", 1400), Map.entry("greet", 1600), Map.entry("moves", 1600), Map.entry("glad", 4000), Map.entry("prank", 6000), Map.entry("art", 5000), Map.entry("sit", 2000), Map.entry("lounge", 4000), Map.entry("ac:lounge", 4000), Map.entry("ac:prone", 4000), Map.entry("wander", 500));
	private static final Map<String, Integer> LAST = new HashMap<>();                        // (owner|follower|thing -> the tick; this run's)

	static void stopping() { LAST.clear(); }

	private static Map<String, Integer> today(UUID p) {
		Town.House h = Town.of(p);
		long day = Ties.today(), t = Ties.time();
		if (h.habitDay != day || t - h.habitAt > 24000 || t < h.habitAt) { h.habitDay = day; h.habitAt = t; h.habits.clear(); Town.touch(); }
		return h.habits;
	}
	/** kind: before a ":" in brackets, it's one particular thing of that kind - "liked[minecraft:lectern]", once a day each */
	private static int most(String what) { return what.endsWith("]") ? 1 : DAILY.getOrDefault(what, Integer.MAX_VALUE); }

	static int count(UUID p, String key, String what) { return today(p).getOrDefault(key + "|" + what, 0); }
	static boolean may(UUID p, String key, String what) {
		if (count(p, key, what) >= most(what)) return false;
		Integer at = LAST.get(p + "|" + key + "|" + what);
		return at == null || Life.now - at >= REST.getOrDefault(what, 0);
	}
	static void did(UUID p, String key, String what) { today(p).merge(key + "|" + what, 1, Integer::sum); LAST.put(p + "|" + key + "|" + what, Life.now); Town.touch(); }
	static void forget(UUID p, String key, String what) { today(p).keySet().removeIf(k -> k.startsWith(key + "|" + what)); LAST.keySet().removeIf(k -> k.startsWith(p + "|" + key + "|" + what)); }

	static boolean may(Rooms.Live l, String what) { return may(UUID.fromString(l.r.owner), l.r.key, what); }
	static void did(Rooms.Live l, String what) { did(UUID.fromString(l.r.owner), l.r.key, what); }
	static boolean may(Life.S st, String what) { return st.owner == null || may(st.owner.getUUID(), st.r.key, what); }
	static void did(Life.S st, String what) { if (st.owner != null) did(st.owner.getUUID(), st.r.key, what); }

	/** one of these (named twice: twice as likely) that it may do, those it's done least today first; null: none of them, just now */
	static String pick(Rooms.Live l, List<String> can, String before) {
		List<String> ok = new ArrayList<>(can); ok.removeIf(a -> !may(l, before + a));
		if (ok.isEmpty()) return null;
		double all = 0; double[] w = new double[ok.size()];
		for (int i = 0; i < w.length; i++) all += w[i] = 1.0 / (1 + 1.5 * count(UUID.fromString(l.r.owner), l.r.key, before + ok.get(i)));
		double r = Math.random() * all;
		for (int i = 0; i < w.length; i++) if ((r -= w[i]) <= 0) return ok.get(i);
		return ok.get(0);
	}
}
