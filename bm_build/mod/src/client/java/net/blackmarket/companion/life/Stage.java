package net.blackmarket.companion.life;

import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

/** 6.6: a concert (life/Concert), as it's heard: the tune's worked out here (Tunes.live) and played by the one clock, each note from whoever's it is and the band's from the back of the stage. On the Jukebox/Note Blocks slider. */
final class Stage {
	private Stage() {}
	private static int[][] tune; private static int at; private static long since, last = -100000; private static final int[] who = new int[3]; private static double x, y, z, fx, fz;
	static void start(String id, int mask, int gem, int chaos, int emma, double[] v) { tune = Tunes.liveNotes(id, mask); at = 0; since = System.currentTimeMillis(); who[0] = gem; who[1] = chaos; who[2] = emma; x = v[0]; y = v[1]; z = v[2]; fx = v[3]; fz = v[4]; for (int h : who) { Hums.stop(h); Chiptune.stop(h); } }
	static void stop() { tune = null; }
	/** there's a show on, or one's only just stopped for breath */
	static boolean on() { return tune != null || System.currentTimeMillis() - last < 14000; }
	private static float pitch(int m) { while (m > 78) m -= 12; while (m < 54) m += 12; return (float) Math.pow(2, (m - 66) / 12.0); }
	static void play(Minecraft mc) {
		if (tune == null) return; if (mc.level == null) { tune = null; return; } long now = System.currentTimeMillis(); last = now; var r = ThreadLocalRandom.current();
		if (mc.isPaused()) { since = now - (at < tune.length ? tune[at][1] : 0); return; }
		for (; at < tune.length && now - since >= tune[at][1]; at++) {
			int[] n = tune[at]; if (now - since - n[1] > 260) continue; Entity e = n[2] < 3 ? mc.level.getEntity(who[n[2]]) : null; if (n[2] < 3 && e == null) continue;
			double px = e == null ? x - fx * 1.5 : e.getX(), py = e == null ? y + 1 : e.getY() + e.getBbHeight(), pz = e == null ? z - fz * 1.5 : e.getZ(); float vol = n[4] / 100f;
			SoundEvent s = switch (n[3]) { case Tunes.FLUTE -> SoundEvents.NOTE_BLOCK_FLUTE.value(); case Tunes.BASS -> SoundEvents.NOTE_BLOCK_BASS.value(); case Tunes.KICK -> SoundEvents.NOTE_BLOCK_BASEDRUM.value(); case Tunes.SNARE -> SoundEvents.NOTE_BLOCK_SNARE.value(); case Tunes.HAT, Tunes.STICKS -> SoundEvents.NOTE_BLOCK_HAT.value(); case Tunes.HARP -> SoundEvents.NOTE_BLOCK_HARP.value(); case Tunes.BELL -> SoundEvents.NOTE_BLOCK_BELL.value(); default -> SoundEvents.NOTE_BLOCK_BIT.value(); };
			float loud = n[3] == Tunes.FLUTE ? 2.1f : n[3] == Tunes.SQUARE || n[3] == Tunes.GROWL ? 1.25f : 1.7f;                                    // (over one: it isn't louder, it carries further)
			mc.level.playLocalSound(px, py, pz, s, SoundSource.RECORDS, vol * loud, pitch(n[0]), false);
			if (n[3] == Tunes.GROWL && n[4] > 50) mc.level.playLocalSound(px, py, pz, SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), SoundSource.RECORDS, vol * .7f, pitch(n[0]), false);
			if (e != null && n[4] > 40) mc.level.addParticle(ParticleTypes.NOTE, px + (r.nextDouble() - .5) * .5, py + .6, pz + (r.nextDouble() - .5) * .5, n[2] == 1 ? .72 + n[0] % 4 * .06 : n[2] == 2 ? .92 - n[0] % 4 * .05 : n[0] % 12 / 12.0, 0, 0);
			if (n[3] == Tunes.KICK && n[4] > 80) for (int k = -1; k < 2; k += 2) for (int i = 0; i < 5; i++) mc.level.addParticle(i % 2 == 0 ? ParticleTypes.END_ROD : ParticleTypes.FIREWORK, x - fz * 3.4 * k, y + .2, z + fx * 3.4 * k, (r.nextDouble() - .5) * .08, .16 + r.nextDouble() * .2, (r.nextDouble() - .5) * .08);      // (up from either side of the stage, on the beat)
		}
		if (at >= tune.length) tune = null;
	}
}
