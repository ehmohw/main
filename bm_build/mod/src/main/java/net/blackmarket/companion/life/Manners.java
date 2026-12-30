package net.blackmarket.companion.life;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * 3.7w: INTO A MESSY ROOM. The owner: "Followers may help tidy up if they visit a room in poor condition, or they may scold (depending on their personality) to make a messy follower (like Pearl) clean up"; "They also have a chance to politely leave if
 * the room is too messy. Or rudely leave, if it fits their personality. This can upset the follower being visited depending on how it's handled."
 *   Each has one way with it (STYLE), and a caller only ever looks once. A polite excuse costs nothing; a walk-out stings, unless its host's the sort who never notices. It's between the two of them: nothing of yours comes into it. Lines: week.txt (mr.*).
 */
final class Manners {
	private Manners() {}
	private static final Map<String, String> STYLE = Map.ofEntries(Map.entry("emma", "help"), Map.entry("ava", "help"), Map.entry("pistachio", "help"), Map.entry("keeper", "help"), Map.entry("demo", "help"), Map.entry("sovereign", "help"), Map.entry("lightbringer", "help"), Map.entry("gem", "help"),
		Map.entry("leo", "scold"), Map.entry("vexis", "scold"), Map.entry("chef", "scold"),
		Map.entry("fishy", "polite"), Map.entry("capshun", "polite"), Map.entry("omega", "polite"), Map.entry("neighbor", "polite"),
		Map.entry("celi", "rude"), Map.entry("apo", "rude"), Map.entry("henry", "rude"), Map.entry("kw", "rude"), Map.entry("emerson", "help"), Map.entry("axiom", "help"), Map.entry("axel", "help"), Map.entry("aristo", "polite"), Map.entry("fract", "help"), Map.entry("galax", "help"), Map.entry("vivi", "rude"), Map.entry("allie", "help"), Map.entry("zib", "help"), Map.entry("steve", "help"));
	/** water off a duck's back */
	private static final java.util.Set<String> THICK = java.util.Set.of("cecil", "tul", "dennis", "bloo", "henry", "gdoodle", "kw", "omega", "axel", "gameboy", "patch", "steve");
	private static final Map<Rooms.Live, Integer> LOOKED = new WeakHashMap<>();
	static final int MESSY = 2;

	/** (Rooms.visit, each second, l at o's) true: it's seeing to it */
	static boolean visit(ServerLevel lv, Rooms.Live l, Rooms.Live o, Life.S st, ServerPlayer near, boolean close) {
		if (o.host == null || !(Life.STATES.get(o.host) instanceof Life.S h) || LOOKED.getOrDefault(l, -1) == l.visitAt || !l.arrived || RoomLife.party(l) != null || RoomLife.party(o) != null || h.lying != 0 || st.lying != 0) return false;
		if (Life.now - l.visitAt < 420 || Tidy.mess(o) < MESSY) return false;                            // (hellos first)
		LOOKED.put(l, l.visitAt); go(lv, l, o, st, h, near, close); return true;
	}
	static void go(ServerLevel lv, Rooms.Live l, Rooms.Live o, Life.S st, Life.S h, ServerPlayer near, boolean close) {
		String how = STYLE.getOrDefault(l.r.key, "home"); st.lookId = o.host.getId(); st.lookUntil = Life.now + 120;
		if (close && !Chatter.hushed(near)) Words.say(near, l.host, Ties.word(l.r.key, "mr.in", o.r.key), Chatter.Kind.PACK, "", "");
		UUID p = UUID.fromString(l.r.owner);
		switch (how) {
			case "help" -> { sweep(l, st, o, 50); Duo.later(170, () -> Ties.closer(p, st, h, 3)); }
			case "scold" -> { Life.gesture(l.host, "point", 40, o.host.getId()); Life.face(o.host, h.r, "worried", 100); sweep(o, h, o, 70); }
			case "polite", "rude" -> {
				boolean rude = how.equals("rude"); Life.gesture(l.host, rude ? "shake" : "bow", 36, o.host.getId()); int at = l.visitAt;
				Duo.later(60, () -> { if (l.visiting != null && l.visitAt == at) l.visitAt = Life.now - 1501; });      // (and off, the way anybody goes: shoes and all)
				boolean hurt = rude && !THICK.contains(o.r.key);
				if (hurt) { Ties.closer(p, st, h, -6); Life.face(o.host, h.r, "sad", 200); Life.gesture(o.host, "headdown", 60, -1); }
				Duo.later(80, () -> { if (rude && near != null && !near.isRemoved() && o.host != null && near.level() == o.host.level() && near.distanceTo(o.host) < 14) Words.say(near, o.host, Ties.word(o.r.key, "mr.ow", l.r.key), Chatter.Kind.PACK, "", ""); });
				if (hurt || Life.chance(0.4)) sweep(o, h, o, 200);                                       // (well, then)
			}
			default -> Life.gesture(l.host, "laugh", 40, o.host.getId());
		}
	}
	/** who's sweeping, in whose room, after so long */
	private static void sweep(Rooms.Live who, Life.S st, Rooms.Live room, int in) {
		Duo.later(in, () -> {
			if (who.host != st.f || st.f.isRemoved() || st.lying != 0 || room.host == null) return;
			if (who == room && !who.task.isEmpty()) Rooms.stop(who);
			if (!Care.holds(st, "sweep", "bm:home_broom", Care.facing(st), 110)) Life.gesture(st.f, "scribble", 90, -1);
			for (int i = 1; i < 6; i++) Duo.later(i * 18, () -> { if (!st.f.isRemoved()) Life.at(st.f, "playsound minecraft:item.brush.brushing.sand neutral @a[distance=..10] ~ ~ ~ 0.3 1.3"); });
			Duo.later(105, () -> { Tidy.cleared(room); if (!st.f.isRemoved()) Life.particles(st.f, "minecraft:happy_villager", 4); });
		});
	}
}
