package net.blackmarket.companion.life;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/** 6.5b, 6.7: a Dread Shadow's battle music, and an Elite Vorn's (shadow_music.py, rage_music.py), on the Music slider: which one's told by name (assets/bmcompanion/sounds.json). All at once as it sees you, round and round; the next one over the top of it when the fight turns; and gone in a second and a half when it's over (or when the server's stopped saying so) */
public final class BattleMusic extends AbstractTickableSoundInstance {
	private static BattleMusic now; private long told = System.currentTimeMillis(); private boolean out; private float fade = .03f; private final float fadeIn; private final String which; private final boolean once; private static String lastOnce = ""; private static long lastAt;
	private static Identifier soundId(String w) {
		String s = w.startsWith("apex:") ? w.substring(5) : w;
		return s.indexOf(':') >= 0 ? Identifier.parse(s) : Identifier.fromNamespaceAndPath("bmcompanion", s);
	}
	private static boolean smoothIntro(String w) { return w.startsWith("bm:music."); }
	private BattleMusic(String w) {
		super(SoundEvent.createVariableRangeEvent(soundId(w)), SoundSource.MUSIC, SoundInstance.createUnseededRandom());
		which = w; once = single(w); looping = !once; delay = 0; relative = true; attenuation = SoundInstance.Attenuation.NONE;
		boolean smooth = smoothIntro(w); fadeIn = smooth ? .022f : .05f; volume = smooth ? .02f : .85f;
		// 8.3j: Apex Dread Shadows play a deeper, heavier, more ominous battle theme revision!
		if (w.startsWith("apex:")) {
			pitch = w.endsWith(".rage") ? 0.92f : w.endsWith(".turning") ? 0.90f : 0.89f;
		}
	}
	/**
	 * 6.9, the owner: "The music plays INCREDIBLY fast as opposed to the tracks you sent here", "The music continue playing even after I had fled". Whether one's playing was asked of the game, and where the game said no (it was still loading, or something else that's to do with sound was in the way) another was started, a second later, and another:
	 * all at once, a second apart; and only the last was ever told to stop. So it's kept here which there are. There's one; anything else is stopped, and by the game itself, whatever it's doing.
	 */
	private static final java.util.List<BattleMusic> EVERY = new java.util.ArrayList<>(); private final long made = System.currentTimeMillis(); private long outAt;
	private void leave(float f) { if (!out) outAt = System.currentTimeMillis(); out = true; fade = f; }
	private static boolean single(String w) { return w.endsWith(".turning") || w.endsWith(".ending") || w.endsWith(".victory") || w.endsWith(".fled"); }
	static void told(String w) {
		Minecraft mc = Minecraft.getInstance(); long t = System.currentTimeMillis(); boolean live = on(); if (w.isEmpty()) { if (live && !now.once) now.leave(smoothIntro(now.which) ? .014f : .011f); return; }
		// (6.9, the owner: "smooth end transitions and also smooth transitions between phases": outro_music.py. A bridge, or an ending, is played the once, over the loop as that goes; and it's let ring out under whatever's next)
		boolean single = single(w); if (single) { if (lastOnce.equals(w) && t - lastAt < 25000) { if (now != null) now.told = t; return; } lastOnce = w; lastAt = t; }
		if (live && now.which.equals(w)) { now.told = t; if (now.once || mc.getSoundManager().isActive(now) || t - now.made < 6000) return; mc.getSoundManager().stop(now); EVERY.remove(now); }
		else if (now != null && !now.once && now.which.equals(w) && now.out && t - now.outAt < 4000) { now.out = false; now.told = t; return; }
		if (live && !now.which.equals(w) && !now.once) now.leave(w.endsWith(".ending") ? .02f : .035f);
		if (w.endsWith(".victory") || w.endsWith(".fled")) for (BattleMusic b : EVERY) { b.leave(.045f); b.outAt = Math.min(b.outAt, t - 4000); }          // (7.0, the owner: "check those tracks to ensure not music overlap in battle": what was playing's gone in a second)
		mc.getMusicManager().stopPlaying(); now = new BattleMusic(w); EVERY.add(now); mc.getSoundManager().play(now); if (Boolean.getBoolean("bmcompanion.debug")) System.out.println("BATTLE MUSIC " + w);
	}
	/** (Bubbles.frame) */
	static void run(Minecraft mc) {
		if (EVERY.isEmpty()) return; long t = System.currentTimeMillis(); if (mc.isPaused()) { for (BattleMusic b : EVERY) { b.told = t; if (b.out) b.outAt = Math.max(b.outAt, t - 1000); } return; }
		if (on() && t - quiet > 1000) { quiet = t; mc.getMusicManager().stopPlaying(); }                                                                                  // (the game's own music may start by itself, in a long one)
		EVERY.removeIf(b -> { if (!b.once && !b.out && t - b.told > 3500) b.leave(.011f); boolean over = mc.level == null || b.out && t - b.outAt > 5200 || b.once && t - b.made > 13000 || b != now && !b.once && t - b.made > 1000 && !b.out; if (over) { b.gone = true; mc.getSoundManager().stop(b); } return over; }); if (Boolean.getBoolean("bmcompanion.debug")) listen(t);
	}
	private static long quiet, loud;
	private boolean gone;
	/** (debug) two at once that are both to be heard, for longer than one takes to hand over to the next */
	private static void listen(long t) { int n = 0; StringBuilder o = new StringBuilder(); for (BattleMusic b : EVERY) if (!b.gone && b.volume > .35f) { n++; o.append(' ').append(b.which); } if (n < 2) loud = 0; else if (loud == 0) loud = t; else if (loud > 0 && t - loud > 1600) { System.out.println("BATTLE MUSIC OVERLAP" + o); loud = -1; } }
	static boolean on() { return now != null && !now.gone && !now.out && (!now.once || System.currentTimeMillis() - now.made < 9000); }
	@Override public void tick() { if (Minecraft.getInstance().level == null) { stop(); return; } volume = out ? volume - fade : Math.min(.85f, volume + fadeIn); if (volume <= 0) { volume = 0; gone = true; stop(); } }
}
