package net.blackmarket.companion.life;

import net.blackmarket.companion.body.Present;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 3.6i: VEXIS, BACK AMONG ITS OWN. The owner: "Vexis needs to be added to the followers' full of life and given special reactions and scenes when taken to
 * the different alien ships and back the vorn armada." A wreck, a Mothership, a Dreadnought, the Armada, and the bridge where it stood as the Admiral: each has
 * a run of moments, one at a time as you go through it (never in a fight), and picks up where it left off next time. The Vorn near by turn their heads to it.
 * Words: data/bmcompanion/ships.txt; what it says WITH somebody there is in talks.txt, by the ship's name.
 */
final class Homecoming {
	private Homecoming() {}

	private static final Map<String, List<String[]>> BEATS = new HashMap<>();
	private static final class At { String place = ""; int next, heads; UUID who; }
	private static final Map<UUID, At> PLAYERS = new HashMap<>();
	// (p2/armadacfg: ORIGIN + ARENA c, its floor and radius)
	private static final double AX = 2560 + 52.5, AY = 150 + 55, AZ = -3328 + 180.5, AR = 31;

	static void init() {
		List<String[]> to = null;
		for (String l : Words.lines("ships.txt")) {
			if (l.startsWith("@")) { BEATS.put(l.substring(1).trim(), to = new ArrayList<>()); continue; }
			to.add(l.split("; ", 3));
		}
		Present.watch("bm.vorn", "bm.avorn");
	}
	static void stopping() { PLAYERS.clear(); }

	private static String place(ServerLevel l, ServerPlayer p) {
		String at = Sights.where(l, p.blockPosition());
		if (!at.equals("dim:armada")) return BEATS.containsKey(at) ? at : "";
		double x = p.getX() - AX, z = p.getZ() - AZ;
		return x * x + z * z < AR * AR && p.getY() > AY - 4 && p.getY() < AY + 30 ? "bridge" : "armada";
	}

	/** (Life, once a second) */
	static void tick(ServerLevel level, ServerPlayer p, List<Life.S> crew, boolean fight) {
		Life.S st = null;
		for (Life.S c : crew) if (c.r.key.equals("vexis")) st = c;
		At a = PLAYERS.computeIfAbsent(p.getUUID(), u -> new At());
		if (st == null) { a.place = ""; return; }
		if (a.heads > 0) {
			a.heads--;
			for (String t : new String[] { "bm.vorn", "bm.avorn" }) for (Entity e : Present.watched(t)) if (e instanceof Mob m && m.isAlive() && m.level() == level && m.getTarget() == null && m.distanceToSqr(st.f) < 14 * 14) m.getLookControl().setLookAt(st.f, 60, 60);
		}
		String at = place(level, p);
		if (!at.equals(a.place)) { a.place = at; a.next = Life.now + (at.equals("bridge") ? 60 : 200); return; }
		if (at.isEmpty() || fight || Life.now < a.next || st.lying != 0 || st.scene != null || st.f.distanceTo(p) > 18 || !Chatter.still(p)) return;
		Bonds.Memo m = Bonds.of(p.getUUID(), "vexis");
		List<String[]> l = BEATS.get(at);
		long day = Hearts.day(p);
		int i = m.beats.getOrDefault(at, 0);
		if (i >= l.size()) { if (day < m.places.getOrDefault("vx." + at, 0L) + 5) { a.next = Life.now + 6000; return; } i = 0; }     // (all said: not again for five days)
		String[] b = l.get(i);
		if (!Words.say(p, st.f, b[2], Chatter.Kind.PACK, b[1], b[0])) return;
		m.beats.put(at, i + 1); m.places.put("vx." + at, day); Bonds.touch();
		a.heads = 4;
		a.next = Life.now + Chatter.ticks(b[2]) + 500 + ThreadLocalRandom.current().nextInt(500);
		if (i == 0) Bonds.gain(p.getUUID(), "vexis", 5);
	}
}
