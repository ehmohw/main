package net.blackmarket.companion.life;

import net.blackmarket.companion.body.Crew;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.ScoreHolder;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 3.6p: ETHEREAL AND WRAITHFIRE. The owner: "Give followers several unique lines and interactions among other followers when they're in their ethereal or wraithfire
 * forms. Also give them the ability to react to placed gems, an ethereal gem, and a wraithfire heart." Taking a form, wearing it, seeing another in one, two in the
 * same or in one of each, talks between pairs (form_talks.txt); and a gem, the Ethereal Gem or a Wraithfire Heart set down near you: one of them goes over to look.
 * The words are forms.txt's. Nothing here in a fight, or where it's no time for small talk (Chatter.hushed).
 */
final class Forms {
	private Forms() {}

	/** key -> its score for what it holds, and the score or rule that says it's showing */
	private static final Map<String, String> TWELVE = Map.of("bender", "bm.efbv", "capshun", "bm.efmz", "sovereign", "bm.efxv", "keeper", "bm.eftk", "leo", "bm.efle", "celi", "bm.efce", "demo", "bm.efdm");

	private record Talk(String[] who, String[] form, List<String[]> says) {}
	private static final List<Talk> TALKS = new ArrayList<>();
	private static final class P { final Map<String, String> last = new HashMap<>(), due = new HashMap<>(); final Map<String, Integer> dueBy = new HashMap<>(); String seen; int seenAt, next, look; final Map<String, Long> had = new HashMap<>(); }
	private static final Map<UUID, P> PLAYERS = new HashMap<>();
	private static final Map<Life.S, Entity> AT = new WeakHashMap<>();
	static void stopping() { PLAYERS.clear(); AT.clear(); }

	static void init() {
		for (String l : Words.lines("form_talks.txt")) {
			String[] w = l.split(" \\| ");
			List<String[]> says = new ArrayList<>();
			for (int i = 2; i < w.length; i++) says.add(new String[] { w[i].substring(0, w[i].indexOf(": ")).trim(), w[i].substring(w[i].indexOf(": ") + 2) });
			TALKS.add(new Talk(w[0].trim().split(" "), w[1].trim().split(" "), says));
		}
	}

	private static int score(MinecraftServer s, ScoreHolder h, String o) {
		var ob = s.getScoreboard().getObjective(o);
		var i = ob == null ? null : s.getScoreboard().getPlayerScoreInfo(h, ob);
		return i == null ? 0 : i.value();
	}

	/** the form it's in, as you see it: "eth", "wf", or "" */
	static String of(ServerPlayer p, Life.S st) {
		MinecraftServer s = p.level().getServer();
		String k = st.r.key;
		if (k.equals("emma")) return Chase.active(p) || score(s, st.f, "bm.eme") < 2 ? "" : st.f.entityTags().contains("bm.emwfs") ? "wf" : "eth";
		if (k.equals("axiom")) return AxiomFire.on(st.f) ? "wf" : "";
		String t = TWELVE.get(k);
		int v = switch (k) {
			case "cecil" -> score(s, p, "bm.cpfo") == 1 ? 0 : score(s, p, "bm.cpel");
			case "kw" -> score(s, p, "bm.kxfo") == 1 ? 0 : score(s, p, "bm.kxel");
			case "apo" -> score(s, p, "bm.apfo") == 1 ? 0 : score(s, p, "bm.apel");
			case "gem" -> score(s, p, "bm.cgfo") == 1 ? score(s, p, "bm.cgel") : 0;
			case "pearl" -> { int m = score(s, p, "bm.pmef"); yield m == 11 ? 10 : m == 12 ? 11 : 0; }
			default -> { int m = t == null ? 0 : score(s, p, t); yield m == 11 ? 10 : m == 12 ? 11 : 0; }
		};
		return v == 10 ? "eth" : v == 11 ? "wf" : "";
	}

	/** (Life, once a second) */
	static void tick(ServerLevel level, ServerPlayer p, List<Life.S> crew, boolean fight) {
		P m = PLAYERS.computeIfAbsent(p.getUUID(), u -> new P());
		gazing(p, crew, fight);
		Map<String, String> now = new HashMap<>();
		for (Life.S st : crew) {
			String f = of(p, st), was = m.last.put(st.r.key, f);
			now.put(st.r.key, f);
			if (was != null && !was.equals(f) && !f.isEmpty()) { m.due.put(st.r.key, f); m.dueBy.put(st.r.key, Life.now + 160); }
		}
		m.last.keySet().retainAll(now.keySet());
		if (crew.isEmpty() || fight || Chatter.hushed(p)) return;
		// one of them has just changed
		for (Life.S st : crew) {
			String f = m.due.get(st.r.key);
			if (f == null) continue;
			if (Life.now > m.dueBy.get(st.r.key) || !f.equals(now.get(st.r.key))) { m.due.remove(st.r.key); continue; }
			if (st.f.isNoAi() || st.lying != 0) continue;
			if (Words.say(p, st.f, Dangers.word(st.r.key, f.equals("eth") ? "e.on" : "w.on"), Chatter.Kind.ANSWER, "happy", "cheer")) { m.due.remove(st.r.key); m.seen = st.r.key; m.seenAt = Life.now + 70; m.next = Life.now + 900 + rnd(700); }
			return;
		}
		List<Life.S> up = new ArrayList<>();
		for (Life.S st : crew) if (st.lying == 0 && st.scene == null && st.f.distanceTo(p) < 18) up.add(st);
		// and somebody who saw it
		if (m.seen != null && Life.now >= m.seenAt) {
			Life.S who = null; for (Life.S st : up) if (st.r.key.equals(m.seen)) who = st;
			m.seen = null;
			if (who != null) other(p, who, up, now);
			return;
		}
		if (Life.now >= m.look) { m.look = Life.now + 60; if (placed(level, p, m, up)) return; }
		if (m.next == 0) m.next = Life.now + 500 + rnd(500);
		if (Life.now < m.next || !Chatter.quiet(p)) return;
		List<Life.S> in = new ArrayList<>(); for (Life.S st : up) if (!now.getOrDefault(st.r.key, "").isEmpty()) in.add(st);
		if (in.isEmpty()) return;
		m.next = Life.now + 1300 + rnd(1300);
		if (talk(p, m, up, now)) return;
		Life.S st = in.get(rnd(in.size()));
		if (in.size() > 1 && Life.chance(0.45)) {
			Life.S o; do o = in.get(rnd(in.size())); while (o == st);
			boolean same = now.get(st.r.key).equals(now.get(o.r.key));
			look(st, o); look(o, st);
			if (Words.say(p, st.f, fill(st.r.key, same ? "y.same" : "y.mix", "{other}", Ties.name(o.r.key)), Chatter.Kind.IDLE, "happy", "wave")) return;
		}
		if (Life.chance(0.5) && other(p, st, up, now)) return;
		Words.say(p, st.f, Dangers.word(st.r.key, now.get(st.r.key).equals("eth") ? "e.be" : "w.be"), Chatter.Kind.IDLE, "", "");
	}

	private static int rnd(int n) { return ThreadLocalRandom.current().nextInt(n); }
	private static void look(Life.S a, Life.S b) { a.lookId = b.f.getId(); a.lookUntil = Life.now + 120; a.f.getLookControl().setLookAt(b.f, 40, 40); }
	private static String fill(String key, String what, String slot, String v) { String l = Dangers.word(key, what); return l == null ? null : Rooms.with(l, slot, v); }

	/** somebody else, on how that one looks */
	private static boolean other(ServerPlayer p, Life.S who, List<Life.S> up, Map<String, String> now) {
		List<Life.S> l = new ArrayList<>(up); l.remove(who);
		Life.S o = Life.pick(l);
		String f = now.getOrDefault(who.r.key, "");
		if (o == null || f.isEmpty()) return false;
		look(o, who);
		return Words.say(p, o.f, fill(o.r.key, f.equals("eth") ? "x.eth" : "x.wf", "{other}", Ties.name(who.r.key)), Chatter.Kind.PACK, "surprised", "");
	}

	private static boolean fits(String want, String is) { return want.equals("any") ? !is.isEmpty() : want.equals("none") ? is.isEmpty() : want.equals(is); }

	private static boolean talk(ServerPlayer p, P m, List<Life.S> up, Map<String, String> now) {
		Map<String, Life.S> here = new HashMap<>(); for (Life.S st : up) here.put(st.r.key, st);
		List<Talk> can = new ArrayList<>();
		for (Talk t : TALKS) {
			if (!here.containsKey(t.who[0]) || !here.containsKey(t.who[1]) || !fits(t.form[0], now.getOrDefault(t.who[0], "")) || !fits(t.form[1], now.getOrDefault(t.who[1], ""))) continue;
			Long was = m.had.get(t.says.get(0)[1]);
			if (was == null || was < Hearts.day(p) - 2) can.add(t);
		}
		if (can.isEmpty()) return false;
		Talk t = can.get(rnd(can.size()));
		m.had.put(t.says.get(0)[1], Hearts.day(p));
		Life.S a = here.get(t.who[0]), b = here.get(t.who[1]);
		look(a, b); look(b, a);
		for (Life.S st : List.of(a, b)) if (Life.free(st) && a.f.distanceTo(b.f) > 3.5) { Life.begin(st, "wander", 300); Life.go(st, st == a ? b.f : a.f, 2.0, 0.65); }
		for (String[] s : t.says) Words.say(p, here.get(s[0]).f, s[1], Chatter.Kind.PACK, "", "");
		return true;
	}

	// ------------------------------------------------------------------------------------------------ something set down
	/** "eth", "wf", "gem:fire" ... or null */
	private static String what(Entity e) {
		for (String t : e.entityTags()) {
			if (t.equals("bm.eshr_hit")) return "eth";
			if (t.equals("bm.wfh")) return "wf";
			if (t.startsWith("bm.gh_")) return "gem:" + t.substring(6);
		}
		return null;
	}

	/** one of them goes to have a look at it: each thing twice a day, by two of them */
	private static boolean placed(ServerLevel level, ServerPlayer p, P m, List<Life.S> up) {
		if (!Chatter.quiet(p) || !AT.isEmpty() && up.stream().anyMatch(s -> s.act.equals("gaze"))) return false;
		long day = Hearts.day(p);
		List<Interaction> l = level.getEntitiesOfClass(Interaction.class, p.getBoundingBox().inflate(9, 4, 9), e -> what(e) != null);
		Collections.shuffle(l);
		for (Interaction e : l) {
			String id = "z:" + e.getUUID(), w = what(e);
			int n = m.had.getOrDefault(id + ":a", -1L) != day ? 0 : m.had.getOrDefault(id + ":b", -1L) != day ? 1 : 2;
			if (n == 2 || n == 1 && !Life.chance(0.05)) continue;
			List<Life.S> can = new ArrayList<>();
			for (Life.S st : up) if (Life.free(st) && m.had.getOrDefault(id + st.r.key, -1L) != day) can.add(st);
			Life.S st = Life.pick(can);
			if (st == null) continue;
			Vec3 to = Haunts.beside(level, BlockPos.containing(e.position().add(0, 0.1, 0)), st.f.position());
			if (to == null) to = e.position();
			m.had.put(id + (n == 0 ? ":a" : ":b"), day); m.had.put(id + st.r.key, day);
			if (m.had.size() > 400) m.had.values().removeIf(d -> d < day);
			AT.put(st, e);
			Life.begin(st, "gaze", 300);
			Life.go(st, to, 0.5, 0.7);
			return true;
		}
		return false;
	}

	private static void gazing(ServerPlayer p, List<Life.S> crew, boolean fight) {
		for (Life.S st : crew) {
			if (!st.act.equals("gaze")) continue;
			Entity e = AT.get(st);
			String w = e == null || !e.isAlive() ? null : what(e);
			if (fight || w == null || st.f.distanceTo(p) > 18) { Life.end(st); continue; }
			boolean there = st.arrived || st.f.distanceTo(e) < 1.9 || st.actUntil - Life.now < 120 && st.f.distanceTo(e) < 5;
			if (!there) continue;
			st.f.getLookControl().setLookAt(e.position().add(0, 0.5, 0));
			if (st.stage == 1) continue;                                                       // (standing there a while)
			String line;
			if (w.startsWith("gem:")) {
				String gem = w.substring(4) + " gem";
				line = Dangers.word(st.r.key, "z.gem");
				if (line == null) { Life.end(st); continue; }
				if ("aeiou".indexOf(gem.charAt(0)) >= 0) line = line.replace("A {gem}", "An {gem}").replace("a {gem}", "an {gem}");
				line = Rooms.with(line, "{gem}", gem);
			} else line = Dangers.word(st.r.key, "z." + w);
			if (!Words.say(p, st.f, line, Chatter.Kind.REACT, w.equals("wf") ? "sad" : "happy", w.startsWith("gem") ? "tilt" : "nod")) continue;
			st.stage = 1; st.moveTo = null; st.actUntil = Life.now + 140;
			if (!w.startsWith("gem")) Hearts.feel(st, 2);
		}
	}
}
