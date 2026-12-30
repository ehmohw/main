package net.blackmarket.companion.life;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/**
 * 6.6: the special nights' own music (night_music.py), on the Music slider. The owner: "add ambient music for each custom night, minus dread nights (tracks that play in custom structures override these)".
 * The server says which night it is every couple of seconds, to whoever's out in it (life/Nightfall). It's quiet, it comes in slowly, and it makes way for anything else: the pack's own music (a structure's, a boss's), a disc, a Dread Shadow, a concert. It's back a little after they're done.
 */
final class NightMusic extends AbstractTickableSoundInstance {
	private static final float FULL = .5f; private static NightMusic now; private static String want = ""; private static long told, quietTill; private static boolean heard; private static final List<SoundInstance> OTHERS = new ArrayList<>();
	private static final boolean DEBUG = Boolean.getBoolean("bmcompanion.debug");
	private final String which;
	private NightMusic(String w) { super(SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("bmcompanion", "night." + w)), SoundSource.MUSIC, SoundInstance.createUnseededRandom()); which = w; looping = true; delay = 0; relative = true; attenuation = SoundInstance.Attenuation.NONE; volume = .01f; }
	static void told(String w) { want = w; told = System.currentTimeMillis(); }
	/** something of the pack's, or a disc, that you can hear */
	private static boolean others(Minecraft mc) {
		OTHERS.removeIf(s -> !mc.getSoundManager().isActive(s)); if (OTHERS.size() > 64) OTHERS.subList(0, 32).clear();
		for (SoundInstance s : OTHERS) if (s.isRelative() || s.getAttenuation() == SoundInstance.Attenuation.NONE || mc.player == null || mc.player.distanceToSqr(s.getX(), s.getY(), s.getZ()) < 60 * 60) return true;
		return false;
	}
	/** (each client tick) */
	static void run(Minecraft mc) {
		if (!heard) { heard = true; mc.getSoundManager().addListener((s, set, range, x) -> { if (s instanceof NightMusic) return; String id = s.getIdentifier().getPath(); boolean pack = s.getIdentifier().getNamespace().equals("bm") && id.startsWith("music"); if (pack || id.startsWith("music_disc")) OTHERS.add(s); if (DEBUG && pack) System.out.println("PACK MUSIC " + id + " " + s.getSource() + " at " + s.getVolume()); }); }
		if (mc.level == null) { OTHERS.clear(); want = ""; return; } long t = System.currentTimeMillis(); if (t - told > 7000) want = "";
		boolean live = now != null && !now.isStopped() && mc.getSoundManager().isActive(now); if (want.isEmpty() && !live) return;
		if (others(mc) || BattleMusic.on() || Stage.on()) quietTill = t + 9000;
		if (want.isEmpty() || t < quietTill || live || mc.isPaused() || now != null && t - now.made < (now.which.equals(want) ? 20000 : 2000)) return;
		if (now != null) mc.getSoundManager().stop(now); mc.getMusicManager().stopPlaying(); now = new NightMusic(want); mc.getSoundManager().play(now); if (DEBUG) System.out.println("NIGHT MUSIC " + want);
	}
	private boolean bid;
	private final long made = System.currentTimeMillis(); private int k;
	@Override public void tick() {
		Minecraft mc = Minecraft.getInstance(); if (mc.level == null) { stop(); return; } boolean yield = System.currentTimeMillis() < quietTill, out = yield || !which.equals(want);
		if (out && !yield && !bid && volume > .2f) { bid = true; mc.getSoundManager().play(new net.minecraft.client.resources.sounds.SimpleSoundInstance(Identifier.fromNamespaceAndPath("bmcompanion", "night.end_" + which), SoundSource.MUSIC, FULL, 1, SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true)); if (DEBUG) System.out.println("NIGHT MUSIC ending " + which); }      // (6.9: a few bars to go out on)
		volume = out ? volume - (yield ? .02f : .005f) : Math.min(FULL, volume + .0035f); if (volume <= 0) { volume = 0; stop(); if (DEBUG) System.out.println("NIGHT MUSIC out " + which + (yield ? ", for something else" : "")); return; } if (!out && ++k % 20 == 0) mc.getMusicManager().stopPlaying();
	}
}
