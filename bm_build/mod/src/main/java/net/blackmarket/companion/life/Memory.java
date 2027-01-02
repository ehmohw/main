package net.blackmarket.companion.life;

import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Map;

/**
 * 3.4a: BOND AND MEMORY. A minute out together is a point; pets, gifts, emotes and fights add more (each with its own cooldown,
 * in Touch / Life.emote / Reactions). Crossing into a new bond level, they say so. They remember the day you met (a line on the
 * 7th, 30th, 100th and 365th day, and every 100 after), and the square you've spent longest in together: back there after a
 * while away, they know it.
 */
final class Memory {
	private Memory() {}

	static void tick(ServerPlayer p, Life.P pp, List<Life.S> crew) {
		long day = p.level().getDefaultClockTime() / 24000L;
		boolean minute = Life.now % 1200 == 0;
		String here = p.level().dimension().identifier() + "|" + (p.getBlockX() >> 4) + "|" + (p.getBlockZ() >> 4);
		for (Life.S st : crew) {
			Bonds.Memo m = Bonds.of(p.getUUID(), st.r.key);
			if (m.met < 0) m.lastDay = day;
			Bonds.noteMet(p.level().getServer(), m);
			if (minute) {
				gain(st, 1);
				m.minutesTogether++;
				m.spots.merge(here, 1, Integer::sum);
				if (m.spots.size() > 64) trim(m.spots);
			}
			// back at your spot, after an hour away (a line, a little happy)
			String spot = Bonds.spot(m);
			if (spot != null && !here.equals(m.lastSpot)) {
				if (spot.equals(m.lastSpot)) m.awayFrom = Life.now;                    // (leaving it)
				else if (spot.equals(here) && m.awayFrom > 0 && Life.now - m.awayFrom > 72000 && Life.free(st)
					&& Life.say(st, "spot", null, false)) Life.face(st.f, st.r, "happy", 60);
				m.lastSpot = here;
			}
			// the day you met, remembered
			long gDay = p.level().getServer().overworld().getGameTime() / 24000L;
			if (gDay != m.lastDay && pp.idleSince < Life.now - 60) {
				long n = Bonds.daysTogether(p.level().getServer(), m) - 1L;
				if (n == 7 || n == 30 || n == 100 || n == 365 || (n > 100 && n % 100 == 0)) {
					if (Life.say(st, "days", Map.of("days", Long.toString(n)), false)) { m.lastDay = gDay; Life.gesture(st.f, "cheer", 24, p.getId()); }
				} else m.lastDay = gDay;
			}
		}
	}

	private static void trim(Map<String, Integer> spots) {
		String low = null; int n = Integer.MAX_VALUE;
		for (var e : spots.entrySet()) if (e.getValue() < n) { n = e.getValue(); low = e.getKey(); }
		if (low != null) spots.remove(low);
	}

	/** points for st with its owner; a new bond level, said aloud */
	static void gain(Life.S st, int n) {
		if (st.owner == null) return;
		String lvl = Bonds.gain(st.owner.getUUID(), st.r.key, n);
		if (lvl == null) return;
		Life.say(st, "bond", Map.of("level", lvl), true);
		Life.face(st.f, st.r, "happy", 60);
		Life.gesture(st.f, "cheer", 30, st.owner.getId());
		Life.particles(st.f, "minecraft:heart", 5);
		Speech.note(st.owner, st.f, net.minecraft.network.chat.Component.literal("bond up: " + lvl).withColor(st.r.col));
	}
}
