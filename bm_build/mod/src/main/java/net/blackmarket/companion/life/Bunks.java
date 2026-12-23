package net.blackmarket.companion.life;

import net.blackmarket.companion.body.Crew;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 3.6s: SHARING A ROOM. The owner: "Certain followers may be prone to arguing if they share a room together. Or, they may be great together! They may also claim certain
 * pieces of decor, complain about it being cramped, or say they'd never want to bunk alone." And: "Some characters may like darker rooms while others prefer more light.
 * This doesn't actually affect anything, it just adds more character." It's only talk: nothing here changes a room's rating or anyone's bond.
 * Two signs in one room share it. Who gets on with whom is bunk_talks.txt (+ together, - at odds), and otherwise how close you've brought them; the words are bunks.txt's.
 */
final class Bunks {
	private Bunks() {}

	private record Talk(String a, String b, char how, List<String[]> says) {}
	private static final List<Talk> TALKS = new ArrayList<>();
	/** the ones who like it dim; the rest like it bright */
	private static final Set<String> DIM = Set.of("celi", "cecil", "kw", "omega", "tul", "dennis", "capshun", "pearlq", "bloo", "bones", "henry", "glitch");
	private static final Map<String, Integer> NEXT = new HashMap<>();
	private static final Map<Talk, Long> HAD = new HashMap<>();

	static void init() {
		for (String l : Words.lines("bunk_talks.txt")) {
			String[] w = l.split(" \\| "), who = w[0].substring(1).trim().split(" ");
			List<String[]> says = new ArrayList<>();
			for (int i = 1; i < w.length; i++) says.add(new String[] { w[i].substring(0, w[i].indexOf(": ")).trim(), w[i].substring(w[i].indexOf(": ") + 2) });
			TALKS.add(new Talk(who[0], who[1], w[0].charAt(0), says));
		}
	}
	static void clear() { NEXT.clear(); HAD.clear(); }

	static boolean dim(String key) { return DIM.contains(key); }

	/** '+' good together, '-' at odds, '~' neither */
	private static char how(ServerPlayer p, String a, String b) {
		boolean good = false, bad = false;
		for (Talk t : TALKS) if (t.a.equals(a) && t.b.equals(b) || t.a.equals(b) && t.b.equals(a)) { good |= t.how == '+'; bad |= t.how == '-'; }
		if (good && bad) return Life.chance(0.5) ? '+' : '-';                                    // (Emma and Apophiss, Ashur and Kettle: it depends on the day)
		if (good || bad) return good ? '+' : '-';
		if (Temper.evil(a) != Temper.evil(b)) return '-';
		return Hearts.friends(p, a, b) >= Hearts.FRIENDS ? '+' : '~';
	}

	/** (Rooms, once a second, for each at home with somebody near) true: something was said */
	static boolean tick(ServerLevel lv, Rooms.Live l, Life.S st, ServerPlayer p, Collection<Rooms.Live> all) {
		String id = l.id;
		int at = NEXT.computeIfAbsent(id, x -> Life.now + 500 + rnd(700));
		if (Life.now < at || st.lying != 0 || p.distanceTo(st.f) > 14 || !Chatter.quiet(p)) return false;
		List<Rooms.Live> with = new ArrayList<>();
		for (Rooms.Live o : all) if (o != l && o.host != null && o.scan != null && o.visiting == null && o.scan.closed && l.scan.closed && !o.r.key.equals(l.r.key) && o.r.dim.equals(l.r.dim)
			&& o.scan.cells.contains(l.scan.stands.isEmpty() ? l.host.blockPosition() : l.scan.stands.get(0)) && Life.STATES.get(o.host) instanceof Life.S s && s.lying == 0) with.add(o);
		NEXT.put(id, Life.now + 100);                                                              // (turned away: soon again)
		String key = l.r.key, line = null;
		if (with.isEmpty() || Life.chance(0.12)) {
			if (!light(lv, l, st, p)) return false;
			NEXT.put(id, Life.now + 5000 + rnd(5000));
			return true;
		}
		Rooms.Live o = with.get(rnd(with.size()));
		Life.S os = Life.STATES.get(o.host);
		char how = how(p, key, o.r.key);
		look(st, os); look(os, st);
		// a talk of their own
		long day = Hearts.day(p);
		List<Talk> can = new ArrayList<>();
		for (Talk t : TALKS) if ((t.a.equals(key) && t.b.equals(o.r.key) || t.a.equals(o.r.key) && t.b.equals(key)) && HAD.getOrDefault(t, -9L) < day - 1) can.add(t);
		if (!can.isEmpty() && Life.chance(0.6)) {
			Talk t = can.get(rnd(can.size()));
			for (String[] s : t.says) { Life.S who = s[0].equals(key) ? st : os; if (!Words.say(p, who.f, s[1], Chatter.Kind.PACK, "", "") && s == t.says.get(0)) return false; }
			HAD.put(t, day);
			moves(st, os, t.how);
			later(l, o);
			return true;
		}
		int beds = l.scan.beds.size(), r = rnd(100);
		boolean tight = l.scan.stands.size() < 9 * (with.size() + 1) || beds < with.size() + 1 && beds > 0 && Life.chance(0.3);
		if (tight && r < 35) line = Dangers.word(key, "b.cramped");
		else if (r < 55 && !l.scan.around.isEmpty()) {
			List<String> mine = new ArrayList<>(l.scan.loved.entrySet().stream().filter(e -> !e.getKey().startsWith("painting:")).map(Map.Entry::getValue).toList());
			if (mine.isEmpty()) mine.addAll(l.scan.around.values());
			line = Rooms.with(Dangers.word(key, "b.claim"), "{thing}", Rooms.the(mine.get(rnd(mine.size()))));
		} else if (r < 70 || how == '~') line = Dangers.word(key, "b.company");
		else line = Rooms.with(Dangers.word(key, how == '+' ? "b.good" : "b.bad"), "{other}", o.info().name());
		if (!Words.say(p, st.f, line, Chatter.Kind.IDLE, how == '-' ? "" : "happy", "")) return false;
		// and now and then the other has something to say to that
		if (r >= 70 && how != '~' && Life.chance(0.5)) Words.say(p, os.f, Rooms.with(Dangers.word(o.r.key, how == '+' ? "b.good" : "b.bad"), "{other}", l.info().name()), Chatter.Kind.PACK, "", "");
		moves(st, os, how);
		later(l, o);
		return true;
	}

	private static int rnd(int n) { return ThreadLocalRandom.current().nextInt(n); }
	private static void later(Rooms.Live a, Rooms.Live b) { NEXT.put(a.id, Life.now + 1400 + rnd(1600)); NEXT.put(b.id, Life.now + 1400 + rnd(1600)); }
	private static void look(Life.S a, Life.S b) { a.lookId = b.f.getId(); a.lookUntil = Life.now + 140; a.f.getLookControl().setLookAt(b.f, 40, 40); }
	private static void moves(Life.S a, Life.S b, char how) {
		if (Life.free(a)) Life.gesture(a.f, how == '-' ? "shake" : how == '+' ? "laugh" : "nod", 34, b.f.getId());
		if (Life.free(b)) Life.gesture(b.f, how == '-' ? "tilt" : "nod", 34, a.f.getId());
	}

	/** how it likes the light, and how light it is (by the floor, averaged): in between, it has nothing to say */
	private static boolean light(ServerLevel lv, Rooms.Live l, Life.S st, ServerPlayer p) {
		if (l.scan.stands.isEmpty()) return false;
		int sum = 0, n = 0;
		for (int i = 0; i < l.scan.stands.size(); i += Math.max(1, l.scan.stands.size() / 24)) { sum += lv.getMaxLocalRawBrightness(l.scan.stands.get(i)); n++; }
		double b = (double) sum / n;
		boolean dark = b < 7, bright = b > 10.5;
		if (!dark && !bright) return false;
		return Words.say(p, st.f, Dangers.word(l.r.key, dark == dim(l.r.key) ? "l.like" : "l.not"), Chatter.Kind.IDLE, dark == dim(l.r.key) ? "happy" : "", "lookup");
	}
}
