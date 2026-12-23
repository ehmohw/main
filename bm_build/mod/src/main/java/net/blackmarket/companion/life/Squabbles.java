package net.blackmarket.companion.life;

import net.blackmarket.companion.body.Crew;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 3.6e: SMALL DISAGREEMENTS. The owner: "Little squabbles or disagreements that the player can pick a side on. But it should be incorporated seamlessly
 * with no impact on gameplay if the player ignores it. And there shouldn't be a major bond loss if the player chooses one over the other." So: two of them,
 * now and then, over nothing. While they're at it, and for ten seconds after, look at one and crouch: that's a nod, and they take it as one. The one you
 * back is pleased (+3 bond); the other has a last grumble, and loses nothing. Walk on, and it blows over. Words: data/bmcompanion/squabbles.txt.
 */
final class Squabbles {
	private Squabbles() {}

	private record Row(String a, String b, List<String[]> says, Map<String, String> end) {}
	private static final List<Row> ROWS = new ArrayList<>();
	private static final class At { Row row; TamableAnimal a, b; int next, last = 6000, till; int step; boolean down; final Map<Row, Long> had = new HashMap<>(); }
	private static final Map<UUID, At> PLAYERS = new HashMap<>();

	static void init() {
		Row r = null;
		for (String l : Words.lines("squabbles.txt")) {
			if (l.startsWith("@")) { String[] w = l.substring(1).trim().split("\\+"); ROWS.add(r = new Row(w[0], w[1], new ArrayList<>(), new HashMap<>())); continue; }
			int c = l.indexOf(": ");
			if (l.charAt(0) == '+' || l.charAt(0) == '-') r.end.put(l.substring(0, c), l.substring(c + 2)); else r.says.add(new String[] { l.substring(0, c), l.substring(c + 2) });
		}
	}

	static void stopping() { PLAYERS.clear(); }

	/** (Hearts.thought) start one, if two are here who've something to disagree about */
	static boolean start(ServerPlayer p) {
		At s = PLAYERS.computeIfAbsent(p.getUUID(), u -> new At());
		if (s.row != null || Life.now < s.last || !Chatter.quiet(p)) return false;
		Map<String, TamableAnimal> here = new HashMap<>();
		for (TamableAnimal f : Crew.mine(p, 12)) { Life.S st = Life.STATES.get(f); if (st == null || st.lying == 0 && st.scene == null) here.putIfAbsent(Crew.info(f).key(), f); }
		long day = Hearts.day(p);
		List<Row> can = new ArrayList<>();
		for (Row r : ROWS) if (here.containsKey(r.a) && here.containsKey(r.b) && here.get(r.a).distanceTo(here.get(r.b)) < 14 && s.had.getOrDefault(r, -9L) < day - 2) can.add(r);
		if (can.isEmpty()) return false;
		java.util.Collections.shuffle(can);
		s.row = java.util.Collections.min(can, java.util.Comparator.comparingLong(r -> s.had.getOrDefault(r, -9L)));
		s.a = here.get(s.row.a); s.b = here.get(s.row.b); s.step = 0; s.next = Life.now; s.till = 0; s.down = p.isShiftKeyDown();
		s.last = Life.now + 14400 + ThreadLocalRandom.current().nextInt(9600);                       // (a quarter of an hour's peace, at least)
		s.had.put(s.row, day);
		return true;
	}

	/** (Life, every tick) */
	static void tick(ServerPlayer p) {
		At s = PLAYERS.get(p.getUUID());
		if (s == null || s.row == null) return;
		if (!s.a.isAlive() || !s.b.isAlive() || s.a.level() != p.level() || s.a.distanceTo(p) > 24 || s.b.distanceTo(p) > 24 || s.a.getTarget() != null || s.b.getTarget() != null || Chatter.hushed(p)) { s.row = null; return; }
		if (s.step < s.row.says.size() && Life.now >= s.next) {
			String[] l = s.row.says.get(s.step++);
			TamableAnimal f = l[0].equals(s.row.a) ? s.a : s.b, o = f == s.a ? s.b : s.a;
			face(f, o);
			if (!Words.say(p, f, l[1], Chatter.Kind.PACK, s.step % 2 == 0 ? "angry" : "serious", s.step == 1 ? "point" : s.step % 2 == 0 ? "shake" : "")) { s.row = null; return; }
			s.next = Life.now + Chatter.ticks(l[1]) + 6;
			if (s.step == s.row.says.size()) { s.till = s.next + 200; for (TamableAnimal x : new TamableAnimal[] { s.a, s.b }) { face(x, p); Speech.note(p, x, Component.literal("look + crouch: agree").withColor(0xB8B0C8)); } }
		}
		boolean now = p.isShiftKeyDown(), nod = now && !s.down;
		s.down = now;
		if (nod && s.step >= 2) {
			TamableAnimal f = looking(p, s.a, s.b);
			if (f != null) { side(p, s, f); return; }
		}
		if (s.till > 0 && Life.now > s.till) { Ties.sour(p.getUUID(), s.row.a, s.row.b, 11); s.row = null; }                                             // (nobody asked you, really)
	}

	private static void side(ServerPlayer p, At s, TamableAnimal f) {
		boolean a = f == s.a;
		TamableAnimal o = a ? s.b : s.a;
		String win = a ? s.row.a : s.row.b, lose = a ? s.row.b : s.row.a;
		Row r = s.row;
		s.row = null;
		face(f, p); face(o, p);
		Words.say(p, f, r.end.get("+" + win), Chatter.Kind.PACK, "happy", "cheer");
		Words.say(p, o, r.end.get("-" + lose), Chatter.Kind.PACK, "roll", "shake");
		Bonds.gain(p.getUUID(), win, 3); Bonds.touch(); Ties.sour(p.getUUID(), win, lose, 7);
		Speech.note(p, f, Component.literal("+3 bond").withColor(0x90E890));
		Life.particles(f, "minecraft:happy_villager", 6);
	}

	/** the one of them you're looking at (within about 14 degrees), or null */
	private static TamableAnimal looking(ServerPlayer p, TamableAnimal a, TamableAnimal b) {
		TamableAnimal best = null; double top = 0.97;
		for (TamableAnimal f : new TamableAnimal[] { a, b }) {
			for (double h : new double[] { 0.5, 1.3 }) {
				Vec3 to = f.position().add(0, h, 0).subtract(p.getEyePosition()).normalize();
				double d = to.dot(p.getLookAngle());
				if (d > top) { top = d; best = f; }
			}
		}
		return best;
	}

	private static void face(TamableAnimal a, net.minecraft.world.entity.Entity b) { a.getLookControl().setLookAt(b, 40, 40); Life.S st = Life.STATES.get(a); if (st != null) { st.lookId = b.getId(); st.lookUntil = Life.now + 80; } }
}
