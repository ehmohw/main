package net.blackmarket.companion.life;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 3.6c: EMMA HUMS. The owner: "Emma's chatter noise would be cute if she occasionally hummed the tune of her own theme (just briefly) or ... a few notes
 * of the most well-known Minecraft songs (Living Mice is one of my favs)... nether and end songs when in those dimensions". A few notes in her own voice:
 * now and then on her own (life/Hearts: a line of just notes), and under one spoken line in six in place of her usual chatter.
 * Each tune: a note (its key number, as a piano's, 60 the middle C) and when it comes (milliseconds). Taken by ear from the recordings.
 */
final class Hums {
	private Hums() {}

	private static final int[][] THEME = { { 81, 0 }, { 79, 930 }, { 78, 1230 }, { 76, 1490 }, { 78, 1750 }, { 76, 2050 }, { 74, 2580 }, { 76, 3160 }, { 78, 3440 }, { 76, 3720 }, { 79, 4250 } };
	private static final Map<String, int[][]> WORLD = Map.of(
		"living_mice", new int[][] { { 55, 0 }, { 57, 350 }, { 64, 760 }, { 60, 1200 }, { 64, 1990 }, { 59, 2390 } },
		"sweden", new int[][] { { 67, 0 }, { 74, 700 }, { 71, 1370 }, { 69, 2070 }, { 66, 2740 } },
		"wet_hands", new int[][] { { 57, 0 }, { 64, 410 }, { 69, 820 }, { 71, 1230 }, { 73, 1640 }, { 71, 2050 }, { 69, 2460 }, { 64, 2870 } },
		"minecraft", new int[][] { { 70, 0 }, { 73, 930 }, { 75, 1370 }, { 73, 2280 }, { 70, 2730 }, { 68, 3190 }, { 70, 3640 } });
	private static final Map<String, int[][]> NETHER = Map.of(
		"warmth", new int[][] { { 72, 0 }, { 74, 360 }, { 67, 1250 }, { 72, 1900 }, { 69, 2280 }, { 72, 2650 }, { 70, 3200 }, { 69, 3580 } },
		"so_below", new int[][] { { 63, 0 }, { 66, 1250 }, { 61, 1610 }, { 56, 1880 }, { 58, 2940 } });
	private static final int[][] END = { { 70, 0 }, { 68, 750 }, { 63, 1160 }, { 61, 1890 }, { 70, 2990 }, { 68, 3720 }, { 63, 4110 } };

	private static final class On { int host, at; long since; int[][] tune; float mid; }
	private static final List<On> NOW = new ArrayList<>();

	static void clear() { NOW.clear(); }
	static void stop(int host) { NOW.removeIf(o -> o.host == host); }

	/** she starts one: her own, or one that suits where she is */
	static void start(Entity e, String ask) {
		NOW.removeIf(o -> o.host == e.getId());
		var r = ThreadLocalRandom.current();
		int[][] t = THEME;
		if (r.nextFloat() > 0.34f) {
			if (e.level().dimension() == Level.END) t = END;
			else { var from = new ArrayList<>((e.level().dimension() == Level.NETHER ? NETHER : WORLD).values()); t = from.get(r.nextInt(from.size())); }
		}
		if (!ask.isEmpty()) t = ask.equals("theme") ? THEME : ask.equals("the_end") ? END : WORLD.getOrDefault(ask, NETHER.getOrDefault(ask, THEME));
		On o = new On();
		o.host = e.getId(); o.since = System.currentTimeMillis(); o.tune = t;
		int lo = 127, hi = 0;
		for (int[] n : t) { lo = Math.min(lo, n[0]); hi = Math.max(hi, n[0]); }
		o.mid = (lo + hi) / 2f;                                          // (each tune set in the middle of her voice)
		NOW.add(o);
	}

	static boolean on(int host) { for (On o : NOW) if (o.host == host) return true; return false; }

	/** (each frame) the notes that have come due */
	static void play(Minecraft mc) {
		if (NOW.isEmpty()) return;
		long now = System.currentTimeMillis();
		NOW.removeIf(o -> {
			Entity e = mc.level == null ? null : mc.level.getEntity(o.host);
			if (e == null || !LifeSettings.blips) return true;
			if (mc.isPaused()) { o.since = now - (o.at < o.tune.length ? o.tune[o.at][1] : 0); return false; }
			while (o.at < o.tune.length && now - o.since >= o.tune[o.at][1]) {
				int[] n = o.tune[o.at++];
				if (now - o.since - n[1] > 250) continue;                   // (a hitch: not all at once)
				ClientLife.Who w = ClientLife.ROSTER.get("emma");
				SoundEvent se = w == null || w.voice.isEmpty() ? null : BuiltInRegistries.SOUND_EVENT.getValue(Identifier.parse(w.voice));
				if (se == null) return true;
				float p = (float) Math.min(2, Math.max(0.5, 1.12 * Math.pow(2, (n[0] - o.mid) / 12.0)));
				mc.level.playLocalSound(e.getX(), e.getY() + e.getBbHeight(), e.getZ(), se, SoundSource.NEUTRAL, Bubbles.QUIET.contains(e.getId()) ? 0.12f : 0.4f, p, false);
				// 4.1g: Spawn a pitch-colored musical note particle right above Emma's head on every hummed note so it's unmistakably her humming!
				double noteCol = ((n[0] % 12) / 12.0);
				double ox = (ThreadLocalRandom.current().nextDouble() - 0.5) * 0.35;
				double oz = (ThreadLocalRandom.current().nextDouble() - 0.5) * 0.35;
				mc.level.addParticle(net.minecraft.core.particles.ParticleTypes.NOTE, e.getX() + ox, e.getY() + e.getBbHeight() + 0.55, e.getZ() + oz, noteCol, 0.0, 0.0);
			}
			return o.at >= o.tune.length;
		});
	}
}
