package net.blackmarket.companion.life;

import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ThreadLocalRandom;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.scores.Objective;

/** (3.4f) talking mouths: while a follower with a "talk" face (Emma, Celi, Leo) says a line, her mouth opens and closes
 *  in time with the bubble typing it out (38 letters a second). It talks over her idle moods and blinks; a face a scene
 *  asked for (a smirk, a blush) is left alone. Actions in brackets aren't spoken, so no mouth. */
public final class Mouths {
	private Mouths() {}

	static final class T { int until, flip, talk; boolean open; }
	static final Map<Entity, T> TALKING = new WeakHashMap<>();
	static final Map<Entity, Integer> HELD = new WeakHashMap<>();   // (a scene's face on her, till then)

	static void hold(Entity host, int ticks) { HELD.put(host, Life.now + ticks); }

	/** a spoken line has started */
	static void start(Entity host, Roster.F r, String text) {
		if (text.startsWith("(") || text.startsWith("[") || text.startsWith("*")) return;
		int talk = r.exprs.indexOf("talk");
		if (talk < 0) return;
		T t = TALKING.computeIfAbsent(host, h -> new T());
		t.talk = talk + 1;
		t.until = Life.now + (int) Math.ceil(text.length() * 20 / 38.0) + 2;
		t.flip = Life.now;
	}

	static void tick() {
		if (TALKING.isEmpty() || Life.server == null) return;
		var sb = Life.server.getScoreboard();
		Objective e = sb.getObjective("bm.fxe"), ft = sb.getObjective("bm.fxt");
		if (e == null || ft == null) { TALKING.clear(); return; }
		ThreadLocalRandom rng = ThreadLocalRandom.current();
		for (Iterator<Map.Entry<Entity, T>> it = TALKING.entrySet().iterator(); it.hasNext();) {
			var en = it.next(); Entity h = en.getKey(); T t = en.getValue();
			if (h == null || h.isRemoved()) { it.remove(); continue; }
			var se = sb.getOrCreatePlayerScore(h, e); var st = sb.getOrCreatePlayerScore(h, ft);
			int cur = se.get();
			boolean ours = cur == 0 || cur == t.talk;
			if (Life.now >= t.until) {                         // (done: back to her resting face)
				if (ours && st.get() > 0) { se.set(0); st.set(0); }
				it.remove(); continue;
			}
			Integer held = HELD.get(h);
			if (held != null && Life.now < held) continue;     // (a scene's face is showing: leave it be)
			if (Life.now >= t.flip) {                          // (syllables: open 2-4 ticks, shut 1-2)
				t.open = !t.open;
				t.flip = Life.now + (t.open ? 2 + rng.nextInt(3) : 1 + rng.nextInt(2));
			}
			se.set(t.open ? t.talk : 0); st.set(3);
		}
	}
}
