package net.blackmarket.companion.life;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * NEWS THAT TRAVELS. Whoever was with you when a boss fell, when you nearly didn't make it, or the first time you set foot somewhere, knows it; nobody else does, till somebody tells them - on a visit, over tea, on the road. It gets better as it goes: some of them can't
 * help improving a story (SPICE), and some won't have it (PLAIN). You come home, and hear what you did, slightly wrong; and if anybody who was there is by, they put it right. Who isn't speaking to whom goes round the same way, and what's been made.
 * Words: ties.txt (nw.*). What happened, and what it's turned into, is TELL.
 */
final class News {
	private News() {}

	static final class Item { String kind, x, y; long day; Map<String, Integer> knows = new HashMap<>(); Set<String> saw = new HashSet<>(), told = new HashSet<>(); }
	private static final Set<String> SPICE = Set.of("zib", "galax", "pearl", "cecil", "pearlq", "capshun", "tul", "kettle", "ashur", "gdoodle", "glitch", "nia", "neighbor", "apo", "axel", "aristo", "gameboy", "patch", "allie", "vivi"), PLAIN = Set.of("leo", "vexis", "omega", "bloo", "demo", "axiom", "steve");
	/** S: you; H: your (his, her, their); Y: you (he, she, they). x, y: whoever, or whatever it was */
	private static final Map<String, String[]> TELL = Map.of(
		"boss", new String[] { "S beat x", "S beat x and never even sat down after", "S beat x with one hand", "S beat x with one hand, and it was the wrong hand", "S beat x with H eyes shut, twice" },
		"close", new String[] { "S nearly didn't make it", "S got knocked flat and got right back up", "S got thrown off a mountain and walked home", "S fought off forty of them with half a heart", "S W gone for a whole minute and came back with a sandwich" },
		"place", new String[] { "S went to x", "S walked into x like Y owned it", "S spent a whole week in x", "S got made mayor of x", "S bought x" },
		"wish", new String[] { "S kept a promise to x", "S kept a promise to x, and there was crying", "S kept a promise to x, and somebody wrote a song about it" },
		"fell", new String[] { "x and y aren't speaking", "x and y aren't speaking, and it started with a sandwich", "x and y have drawn a line down the middle of the house" },
		"made", new String[] { "x and y finished something together", "x and y made something, and it's enormous", "x and y made something, and people are coming to see it" });

	static void add(UUID p, String kind, String x, String y, Collection<String> saw) {
		if (saw.isEmpty()) return;
		List<Item> l = Town.of(p).news; long day = Ties.today();
		for (Item i : l) if (i.kind.equals(kind) && i.x.equals(x) && i.y.equals(y) && i.day > day - 3) { for (String k : saw) { i.saw.add(k); i.knows.put(k, 0); } return; }
		Item i = new Item(); i.kind = kind; i.x = x; i.y = y; i.day = day; for (String k : saw) { i.saw.add(k); i.knows.put(k, 0); }
		l.add(i); if (l.size() > 14) l.remove(0);
		Town.touch();
	}
	static void drop(UUID p, String kind, String a, String b) { Town.of(p).news.removeIf(i -> i.kind.equals(kind) && Set.of(i.x, i.y).equals(Set.of(a, b))); Town.touch(); }

	/** as it's told by now; you: to your face */
	static String text(Item i, int level, ServerPlayer p, boolean you, String by) {
		String[] t = TELL.get(i.kind); String s = t[Math.clamp(level, 0, t.length - 1)], me = p.getGameProfile().name();
		boolean two = i.kind.equals("fell") || i.kind.equals("made"), who = two || i.kind.equals("wish");
		StringBuilder o = new StringBuilder();
		for (String w : s.split(" ")) {
			String end = w.endsWith(",") ? "," : ""; w = w.substring(0, w.length() - end.length());
			o.append(o.isEmpty() ? "" : " ").append(switch (w) { case "S" -> you ? "you" : me; case "W" -> you ? "were" : "was"; case "H" -> you ? "your" : "{their}"; case "Y" -> you ? "you" : "{they}"; case "x" -> i.kind.equals("boss") ? Hearts.the(i.x) : i.kind.equals("place") ? Hearts.NAMES.getOrDefault(i.x, i.x) : who ? Ties.name(i.x) : i.x; case "y" -> Ties.name(i.y); default -> w; }).append(end);
		}
		return o.toString();
	}

	/** the line, with the news in it, in the teller's own way of putting things */
	private static String line(String key, String what, String news, String other) {
		String w = Ties.word(key, what, other);
		if (w == null || !w.contains("{news}")) return w;
		if (key.equals("glitch")) { StringBuilder b = new StringBuilder(); boolean slot = false; for (char c : news.toUpperCase(java.util.Locale.ROOT).toCharArray()) { if (c == '{') slot = true; b.append(slot ? Character.toLowerCase(c) : switch (c) { case 'A' -> '4'; case 'E' -> '3'; case 'I' -> '1'; case 'O' -> '0'; default -> c; }); if (c == '}') slot = false; } return w.replace("{news}", b); }
		return Rooms.with(w, "{news}", news);
	}

	/** the freshest thing a knows and b doesn't */
	static Item between(UUID p, String a, String b) {
		Item best = null;
		for (Item i : Town.of(p).news) if (i.knows.containsKey(a) && !i.knows.containsKey(b) && !i.x.equals(b) && !i.y.equals(b) && (best == null || i.day >= best.day)) best = i;
		return best;
	}
	static void pass(Item i, String a, String b) {
		int v = i.knows.getOrDefault(a, 0);
		i.knows.put(b, Math.clamp(v + (SPICE.contains(a) ? 1 : PLAIN.contains(a) ? -1 : Life.chance(0.3) ? 1 : 0), 0, 4)); Town.touch();
	}
	/** a tells b */
	static boolean tell(ServerPlayer p, Life.S a, Life.S b) {
		Item i = between(p.getUUID(), a.r.key, b.r.key);
		if (i == null) return false;
		pass(i, a.r.key, b.r.key);                                                                // (as it tells it, it's grown)
		return Duo.start(p, a, b, line(a.r.key, "nw.tell", text(i, i.knows.get(b.r.key), p, false, a.r.key), b.r.key), Ties.word(b.r.key, "nw.hear", a.r.key), "surprised", "point", () -> Ties.closer(p.getUUID(), a, b, 1));
	}
	/** (RoomLife.run: they're gossiping, and there's real news) true: said */
	static boolean party(ServerPlayer near, List<Rooms.Live> who, Rooms.Live a, Rooms.Live b) {
		UUID p = UUID.fromString(a.r.owner);
		if (!near.getUUID().equals(p)) return false;
		Item i = between(p, a.r.key, b.r.key);
		if (i == null) return false;
		pass(i, a.r.key, b.r.key); int v = i.knows.get(b.r.key);
		for (Rooms.Live l : who) i.knows.putIfAbsent(l.r.key, v);
		if (!Words.say(near, a.host, line(a.r.key, "nw.tell", text(i, v, near, false, a.r.key), b.r.key), Chatter.Kind.PACK, "", "")) return false;
		Words.say(near, b.host, Ties.word(b.r.key, "nw.hear", a.r.key), Chatter.Kind.PACK, "", "");
		return true;
	}

	private static final Map<UUID, Integer> NEXT = new HashMap<>();
	static void stopping() { NEXT.clear(); }

	/** (each few seconds) somebody at home's heard something, and you've come in; and those together pass it on */
	static void tick(ServerPlayer p, boolean now) {
		if (!(p.level() instanceof ServerLevel) || p.isSpectator() || Town.of(p.getUUID()).news.isEmpty()) return;
		UUID id = p.getUUID();
		if (now || Life.now >= NEXT.getOrDefault(id, 0) && Chatter.quiet(p)) for (Rooms.Live l : Rooms.LIVE.values()) {
			if (l.host == null || !l.r.owner.equals(id.toString()) || l.host.level() != p.level() || l.scan == null || l.host.distanceTo(p) > 10 || !(Life.STATES.get(l.host) instanceof Life.S st) || !Duo.able(st) || !l.scan.cells.contains(p.blockPosition()) && !l.scan.cells.contains(p.blockPosition().above())) continue;
			String key = l.r.key;
			for (Item i : Town.of(id).news) {
				if (!i.knows.containsKey(key) || i.saw.contains(key) || i.told.contains(key) || i.x.equals(key) || i.y.equals(key)) continue;
				int v = i.knows.get(key);
				String s = line(key, "nw.you", text(i, v, p, true, key), "");
				st.lookId = p.getId(); st.lookUntil = Life.now + 160;
				if (!Words.say(p, l.host, s, Chatter.Kind.PACK, v > 1 ? "surprised" : "happy", v > 1 ? "cheer" : "nod")) return;
				i.told.add(key); Town.touch(); NEXT.put(id, Life.now + 1800);
				if (v >= 2) for (Life.S w : Ties.about(p, 14)) if (i.saw.contains(w.r.key) && w.lying == 0) {
					Duo.later(Chatter.ticks(s) + 10, () -> { w.lookId = l.host.getId(); w.lookUntil = Life.now + 120; RoomDays.owe(p, w.f, w.r.key, null, "", Ties.word(w.r.key, "nw.fix", key)); i.knows.put(key, 0); });
					break;
				}
				return;
			}
		}
		if (!now && !Life.chance(0.08)) return;
		List<Life.S> all = Ties.about(p, 20); all.removeIf(s -> !Duo.able(s) || !Quiet.why(Duo.live(s)).isEmpty());
		for (Life.S a : all) for (Life.S b : all) if (a != b && a.f.distanceTo(b.f) < 9 && !Ties.out(id, a.r.key, b.r.key) && between(id, a.r.key, b.r.key) != null && (Chatter.quiet(p) || p.distanceTo(a.f) > 16) && tell(p, a, b)) return;
	}

	/** (Town, each morning) what goes round while you're not listening, and what's gone stale */
	static void morning(UUID p, List<String> home) {
		long day = Ties.today();
		List<Item> l = Town.of(p).news;
		l.removeIf(i -> i.day < day - 8);
		for (Item i : l) {
			List<String> know = new ArrayList<>(home); know.removeIf(k -> !i.knows.containsKey(k));
			if (!know.isEmpty()) for (String k : home) if (!i.knows.containsKey(k) && !k.equals(i.x) && !k.equals(i.y) && Life.chance(0.4)) pass(i, know.get(Rooms.rnd(know.size())), k);
		}
	}
}
