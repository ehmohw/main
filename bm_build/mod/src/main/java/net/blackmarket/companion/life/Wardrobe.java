package net.blackmarket.companion.life;

import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 3.6i: THEIR CLOTHES. The owner: "have followers react to their new outfits when you unlock and equip them." What each is wearing is your own score for it
 * (phase99.groups, written out as outfits.txt when the mod's packed); when it changes, whoever it is has something to say: more the first time it ever wears
 * a thing (Bonds.Memo.worn). If it's not out just then, it says so when it next is. Lines: mirror.txt, o.*
 */
final class Wardrobe {
	private Wardrobe() {}

	private record Group(String obj, Map<Integer, String> names) {}
	private static final Map<String, List<Group>> GROUPS = new HashMap<>();
	private static final class At { final Map<String, Integer> worn = new HashMap<>(); final Map<String, String[]> owed = new HashMap<>(); final Map<String, Integer> when = new HashMap<>(); }
	private static final Map<UUID, At> PLAYERS = new HashMap<>();
	static void stopping() { PLAYERS.clear(); }

	static void init() {
		for (String l : Words.lines("outfits.txt")) {                    // (who | objective | 1=Name | 2=Name)
			String[] w = l.split(" \\| ");
			Map<Integer, String> n = new HashMap<>();
			for (int i = 2; i < w.length; i++) n.put(Integer.parseInt(w[i].substring(0, w[i].indexOf('='))), w[i].substring(w[i].indexOf('=') + 1));
			GROUPS.computeIfAbsent(w[0], k -> new ArrayList<>()).add(new Group(w[1], n));
		}
	}

	/** the scores that dress it */
	static List<String> scores(String key) { return GROUPS.getOrDefault(key, List.of()).stream().map(Group::obj).toList(); }

	private static int score(ServerPlayer p, String obj) {
		var sb = p.level().getServer().getScoreboard();
		var o = sb.getObjective(obj);
		var i = o == null ? null : sb.getPlayerScoreInfo(p, o);
		return i == null ? 0 : i.value();
	}

	/** (Life, once a second) */
	static void tick(ServerPlayer p, List<Life.S> crew, boolean fight) {
		At a = PLAYERS.get(p.getUUID());
		if (a == null) {                                                  // (as you joined: what they've on is what they've on)
			PLAYERS.put(p.getUUID(), a = new At());
			for (var e : GROUPS.entrySet()) for (Group g : e.getValue()) a.worn.put(g.obj, score(p, g.obj));
			return;
		}
		for (Life.S st : crew) {
			List<Group> gs = GROUPS.get(st.r.key);
			if (gs == null) continue;
			boolean bare = true;
			for (Group g : gs) if (score(p, g.obj) != 0) bare = false;
			for (Group g : gs) {
				int v = score(p, g.obj);
				if (v == a.worn.getOrDefault(g.obj, 0)) continue;
				a.worn.put(g.obj, v);
				if (v != 0 && g.names.containsKey(v)) a.owed.put(st.r.key, new String[] { g.obj + ":" + v, g.names.get(v) });
				else if (bare) a.owed.put(st.r.key, new String[] { "", "" });
				else continue;
				a.when.put(st.r.key, Life.now + 30);
			}
			String[] o = a.owed.get(st.r.key);
			if (o == null || fight || st.lying != 0 || st.scene != null || Life.now < a.when.get(st.r.key) || st.f.isNoAi() && Life.now < a.when.get(st.r.key) + 200) continue;
			Bonds.Memo m = Bonds.of(p.getUUID(), st.r.key);
			boolean first = !o[0].isEmpty() && !m.worn.contains(o[0]);
			String s = Dangers.word(st.r.key, o[0].isEmpty() ? "o.off" : first ? "o.new" : "o.again");
			if (s == null) { a.owed.remove(st.r.key); continue; }
			String n = o[1];
			if (st.r.key.equals("sovereign")) n = n.toUpperCase(java.util.Locale.ROOT);
			if (!Words.say(p, st.f, s.replace("{outfit}", n), Chatter.Kind.ANSWER, first ? "surprised" : "happy", first ? "spin" : o[0].isEmpty() ? "shake" : "nod")) continue;
			a.owed.remove(st.r.key);
			if (first) { m.worn.add(o[0]); Bonds.touch(); Life.particles(st.f, "minecraft:wax_on", 10); }
			st.lookId = p.getId(); st.lookUntil = Life.now + 60;
			return;                                                          // (one of them at a time)
		}
	}
}
