package net.blackmarket.companion.life;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * HOW THEY GET ON, AND WHAT THEY CARRY ROUND WITH THEM. Hearts has long counted the time any two of them spend out with you together (a pair's Memo); now what they do at home counts as well, a row or a prank can sour it, and it matters: who they call on, sit by,
 * walk beside, and look out for. Two who've fallen out keep apart a day or so, and then one of them says sorry, and they're better friends than they were.
 * And a mood has a reason now (Memo.feel): worn out after a bad night, still buzzing about a win. It shows in how it walks and what it does with its day; a friend who sees somebody low goes and does something about it.
 * None of it is ever held against you, and none of it touches your bond. Words: data/bmcompanion/ties.txt (ti.*, mo.*).
 */
final class Ties {
	private Ties() {}

	static final int OUT = -30;

	private static Bonds.Memo of(UUID p, String a, String b) { return Bonds.of(p, Hearts.pair(a, b)); }
	static int strain(UUID p, String a, String b) { Bonds.Memo m = Bonds.peek(p, Hearts.pair(a, b)); return m == null ? 0 : m.mood; }
	static boolean out(UUID p, String a, String b) { return strain(p, a, b) <= OUT; }
	/** how fond, all told */
	static int fond(UUID p, String a, String b) { return Hearts.friends(p, a, b) + 2 * strain(p, a, b); }
	static String name(String key) { if ("gem".equals(key)) return "Gem"; var i = Rooms.info(key); return i == null ? key : i.name(); }
	static long time() { return Life.server.overworld().getGameTime(); }
	static String word(String key, String what, String other) { String w = Dangers.word(key, what); return w == null ? null : w.contains("{other}") ? Rooms.with(w, "{other}", name(other)) : w; }

	/** something nice between them (at home, whether you're in or not) */
	static void closer(UUID p, Life.S a, Life.S b, int n) {
		ServerPlayer q = Life.server.getPlayerList().getPlayer(p);
		int was = strain(p, a.r.key, b.r.key);
		if (was < 0) { of(p, a.r.key, b.r.key).mood = Math.min(0, was + n); Bonds.touch(); }
		if (q != null) Hearts.closer(q, a, b, n); else if (Hearts.known(a.r.key) && Hearts.known(b.r.key)) of(p, a.r.key, b.r.key).pts += n;
	}

	/** ...and something not. True: that's done it, they're not speaking */
	static boolean sour(UUID p, String a, String b, int n) {
		if (a.equals(b) || !Hearts.known(a) || !Hearts.known(b)) return false;
		Bonds.Memo m = of(p, a, b);
		boolean was = m.mood <= OUT;
		m.mood = Math.max(-60, m.mood - (Hearts.friends(p, a, b) >= Hearts.CLOSE ? (n + 1) / 2 : n)); Bonds.touch();
		if (was || m.mood > OUT) return false;
		m.since = today();
		News.add(p, "fell", a, b, Set.of(a, b));
		return true;
	}
	static long today() { return Life.server.overworld().getDefaultClockTime() / 24000L; }

	/** who's not speaking to key (for its page) */
	static String cross(UUID p, String key) { for (String o : Hearts.keys()) if (!o.equals(key) && out(p, key, o)) return o; return null; }

	// ------------------------------------------------------------------------------------------------ a mood, and why
	static void feel(UUID p, String key, String what, String about, int ticks) { Bonds.Memo m = Bonds.of(p, key); m.feel = what; m.about = about; m.feelTill = time() + ticks; }
	static String feels(UUID p, String key) { Bonds.Memo m = p == null ? null : Bonds.peek(p, key); return m == null || m.feel == null || m.feelTill < time() ? "" : m.feel; }
	static String about(UUID p, String key) { Bonds.Memo m = Bonds.peek(p, key); return m == null || m.about == null ? "" : m.about; }
	static boolean low(UUID p, String key) { Bonds.Memo m = Bonds.peek(p, key); return m != null && m.mood <= -30; }
	private static UUID owner(Life.S st) { Rooms.Live l = Duo.live(st); return l != null ? UUID.fromString(l.r.owner) : st.f.getOwner() instanceof ServerPlayer q ? q.getUUID() : null; }
	static String feels(Life.S st) { return feels(owner(st), st.r.key); }
	static void badNight(Life.S st) { UUID p = owner(st); if (p != null) feel(p, st.r.key, "tired", "a bad night", (int) Math.floorMod(8000 - Life.server.overworld().getDefaultClockTime(), 24000L)); }
	/** its step: a tired one drags its feet a little, one that's buzzing has a spring in them */
	public static double step(net.minecraft.world.entity.TamableAnimal f) { Life.S st = Life.STATES.get(f); if (st == null) return 1; return switch (feels(st)) { case "tired" -> 0.92; case "buzz" -> 1.06; default -> 1; }; }
	/** (Hearts.page) */
	static String why(UUID p, String key) { return switch (feels(p, key)) { case "tired" -> "worn out after " + about(p, key); case "buzz" -> "still buzzing about " + about(p, key); default -> null; }; }

	/** (RoomLife.choose) what suits it, as it is; null: as usual */
	static String suits(Rooms.Live l) {
		UUID p = UUID.fromString(l.r.owner);
		String f = feels(p, l.r.key);
		String[] can = f.equals("tired") ? new String[] { "loaf", "loaf", "tea" } : f.equals("buzz") ? new String[] { "dance", "dance", "snack", "fit" } : low(p, l.r.key) ? new String[] { "read", "tea", "loaf" } : null;
		return can == null || !Life.chance(0.7) ? null : Habits.pick(l, List.of(can), "ac:");
	}

	/** (Rooms.callOn) which of them it'll call on: a friend sooner than a stranger, a friend who's low soonest of all, and nobody it isn't speaking to */
	static Rooms.Live choose(Rooms.Live l, List<Rooms.Live> can) {
		UUID p = UUID.fromString(l.r.owner);
		double all = 0; double[] w = new double[can.size()];
		for (int i = 0; i < w.length; i++) {
			String o = can.get(i).r.key;
			if (out(p, l.r.key, o) || !Habits.may(l, "visit[" + o + "]")) continue;                      // (nor the same one twice in a day)
			all += w[i] = 20 + Math.min(300, Math.max(0, fond(p, l.r.key, o))) * (low(p, o) ? 2 : 1);
		}
		if (all <= 0) return null;
		double r = Math.random() * all;
		for (int i = 0; i < w.length; i++) if (w[i] > 0 && (r -= w[i]) <= 0) return can.get(i);
		return null;
	}

	/** everybody of p's who's up and about near p, out with them or at home */
	static List<Life.S> about(ServerPlayer p, double r) {
		List<Life.S> l = new ArrayList<>();
		for (Life.S st : Life.crew(p)) if (st.f.distanceTo(p) < r) l.add(st);
		for (Rooms.Live x : Rooms.LIVE.values()) if (x.host != null && x.r.owner.equals(p.getUUID().toString()) && x.host.level() == p.level() && x.host.distanceTo(p) < r && Life.STATES.get(x.host) instanceof Life.S st) l.add(st);
		return l;
	}

	// ------------------------------------------------------------------------------------------------ each few seconds, near you
	static void tick(ServerPlayer p) {
		if (!(p.level() instanceof ServerLevel) || p.isSpectator()) return;
		List<Life.S> all = about(p, 24);
		all.removeIf(s -> !Duo.able(s) || !Hearts.known(s.r.key));
		if (all.size() < 2) return;
		if (Life.chance(0.35)) for (Life.S a : all) for (Life.S b : all) if (a != b && a.f.distanceTo(b.f) < 14) {
			if (out(p.getUUID(), a.r.key, b.r.key) && of(p.getUUID(), a.r.key, b.r.key).since < today() && sorry(p, a, b)) return;
		}
		if (Life.chance(0.12)) for (Life.S b : all) {
			boolean low = low(p.getUUID(), b.r.key), tired = feels(p.getUUID(), b.r.key).equals("tired");
			if (!low && !tired || Bonds.of(p.getUUID(), b.r.key).cheered == today()) continue;
			Life.S a = null; int n = Hearts.FRIENDS - 1;
			for (Life.S o : all) if (o != b && o.f.distanceTo(b.f) < 14 && !low(p.getUUID(), o.r.key)) { int k = fond(p.getUUID(), o.r.key, b.r.key); if (k > n) { n = k; a = o; } }
			if (a != null && cheer(p, a, b)) return;
		}
	}
	static boolean sorry(ServerPlayer p, Life.S a, Life.S b) {
		UUID id = p.getUUID();
		return Duo.start(p, a, b, word(a.r.key, "ti.sorry", b.r.key), word(b.r.key, "ti.ok", a.r.key), "sad", "headdown", () -> {
			of(id, a.r.key, b.r.key).mood = 0; closer(id, a, b, 15);
			Life.particles(a.f, "minecraft:heart", 3); Life.particles(b.f, "minecraft:heart", 3);
			News.drop(id, "fell", a.r.key, b.r.key);
		});
	}
	static boolean cheer(ServerPlayer p, Life.S a, Life.S b) {
		UUID id = p.getUUID();
		return Duo.start(p, a, b, word(a.r.key, "mo.cheer", b.r.key), word(b.r.key, "mo.ta", a.r.key), "happy", a.r.animal() ? "sniff" : "lean", () -> {
			Bonds.Memo m = Bonds.of(id, b.r.key); m.cheered = today(); m.mood = Math.min(100, m.mood + 30);
			closer(id, a, b, 6); Life.particles(b.f, "minecraft:heart", 3);
		});
	}

	/** (Town, each morning) it all wears off, given time */
	static void morning(UUID p) {
		for (Map.Entry<String, Bonds.Memo> e : Bonds.all(p).entrySet()) {
			Bonds.Memo m = e.getValue();
			if (e.getKey().startsWith("&")) { if (m.mood < 0 && m.mood > OUT || m.mood < 0 && m.since < today() - 4) m.mood = Math.min(0, m.mood + 5); }
			else m.mood -= m.mood / 5;
		}
		Bonds.touch();
	}
}
