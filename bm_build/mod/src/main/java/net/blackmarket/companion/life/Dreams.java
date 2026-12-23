package net.blackmarket.companion.life;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * ASLEEP. The owner: "Followers have a small chance to mumble or sleeptalk as they sleep. They can also have nightmares and be jarred awake (rarely). They can also sleepwalk (arms out like a zombie as they mumble before returning to bed)."
 * Only with somebody there to see it. Words: dreams.txt, dm.*. A click wakes a sleepwalker as it does a sleeper (Rooms.wake).
 */
final class Dreams {
	private Dreams() {}

	private static final Map<TamableAnimal, Integer> SINCE = new WeakHashMap<>();
	private static final class Walk { BlockPos bed; final List<Vec3> way = new ArrayList<>(); boolean out, said; int since = Life.now; }
	private static final Map<Rooms.Live, Walk> WALKS = new IdentityHashMap<>();
	private static final Set<String> LEGS = Set.of("biped", "robe");

	static void stopping() { SINCE.clear(); WALKS.clear(); }

	/** (Life, each second) */
	static void tick() {
		for (var e : List.copyOf(WALKS.entrySet())) if (!e.getKey().task.equals("dm:walk") || e.getKey().host == null) { WALKS.remove(e.getKey()); if (e.getKey().host != null) Life.gesture(e.getKey().host, "stop", 0, -1); }
		for (Life.S st : List.copyOf(Life.STATES.values())) {
			if (st.lying == 0 || st.f.isRemoved()) { SINCE.remove(st.f); continue; }
			int t = Life.now - SINCE.computeIfAbsent(st.f, k -> Life.now);
			if (t < 500 || !(st.f.level() instanceof ServerLevel lv) || !(lv.getNearestPlayer(st.f, 14) instanceof ServerPlayer p) || Chatter.hushed(p)) continue;
			int r = Rooms.rnd(18000);
			if (r < 110) talk(p, st, "dm.talk"); else if (r < 113) nightmare(p, st); else if (r < 119) walk(lv, st);
		}
	}

	private static void talk(ServerPlayer p, Life.S st, String what) {
		Chatter.muttering = true;
		try { Words.say(p, st.f, Dangers.word(st.r.key, what), Chatter.Kind.REACT, "", ""); } finally { Chatter.muttering = false; }
	}

	/** bolt upright: no slow waking for this one */
	static void nightmare(ServerPlayer p, Life.S st) {
		Rooms.Live l = of(st);
		if (l != null) { Rooms.stop(l); l.awake = Life.now + 700; l.nextAct = Life.now + 240; }
		Life.end(st); st.rising = 0;
		st.noSleepUntil = Life.now + 700;
		Life.gesture(st.f, "flinch", 26, -1);
		Life.face(st.f, st.r, "surprised", 140);
		Life.at(st.f, "playsound minecraft:block.wool.hit neutral @a[distance=..14] ~ ~ ~ 1 0.7");
		st.lookId = p.getId(); st.lookUntil = Life.now + 160;
		RoomDays.owe(p, st.f, st.r.key, "dm.mare", "worried");
		Ties.badNight(st);
	}

	private static Rooms.Live of(Life.S st) { for (Rooms.Live l : Rooms.LIVE.values()) if (l.host == st.f) return l; return null; }

	// ------------------------------------------------------------------------------------------------ sleepwalking
	static boolean walk(ServerLevel lv, Life.S st) {
		Rooms.Live l = of(st);
		if (l == null || l.visiting != null || !l.task.equals("sleep") || l.at == null || !LEGS.contains(st.r.kind) || l.scan.stands.size() < 5) return false;
		Walk w = new Walk(); w.bed = l.at;
		for (int i = 0; i < 3; i++) w.way.add(Rooms.spot(l));
		Rooms.stop(l); Life.end(st);
		Life.begin(st, "room", 0);
		l.task = "dm:walk";
		WALKS.put(l, w);
		return true;
	}
	/** is it up and about with its eyes shut? */
	static boolean walks(TamableAnimal f) { for (Rooms.Live l : WALKS.keySet()) if (l.host == f && l.task.equals("dm:walk")) return true; return false; }

	/** (Rooms.doing, each second) */
	static void walking(ServerLevel lv, Rooms.Live l, Life.S st, ServerPlayer near, boolean close) {
		Walk w = WALKS.get(l);
		if (w == null) { Rooms.stop(l); return; }
		Life.face(st.f, st.r, "asleep", 60);
		if (Life.now < st.rising) return;
		if (!w.out) { w.out = true; w.since = Life.now; Life.gesture(st.f, "zombie", 1400, -1); }
		else if (st.moveTo != null && !st.arrived && Life.now - w.since < 200) return;
		if (w.way.isEmpty() || Life.now - w.since > 1000) {                                          // (and back to bed, none the wiser)
			WALKS.remove(l);
			Life.gesture(st.f, "stop", 0, -1);
			Vec3 to = Haunts.beside(lv, w.bed, st.f.position());
			Rooms.task(l, st, "sleep", w.bed, to == null ? Vec3.atBottomCenterOf(w.bed) : to, 200);
			return;
		}
		if (!w.said && w.way.size() < 3 && close) { w.said = true; talk(near, st, "dm.walk"); }
		w.since = Life.now;
		Life.go(st, w.way.remove(0), 0.6, 0.38);
	}

	/** (/bmcompanion athome) one of them, now: every sleeper round there */
	static boolean now(ServerLevel lv, Rooms.Live l, Life.S st, String what) {
		if (st.lying == 0 || !(lv.getNearestPlayer(st.f, 20) instanceof ServerPlayer p)) return false;
		switch (what) { case "mumble" -> talk(p, st, "dm.talk"); case "nightmare" -> nightmare(p, st); default -> { return walk(lv, st); } }
		return true;
	}
}
