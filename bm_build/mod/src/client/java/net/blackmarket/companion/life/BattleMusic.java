package net.blackmarket.companion.life;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/** 6.5b, 6.7: a Dread Shadow's battle music, and an Elite Vorn's (shadow_music.py, rage_music.py), on the Music slider: which one's told by name (assets/bmcompanion/sounds.json). All at once as it sees you, round and round; the next one over the top of it when the fight turns; and gone in a second and a half when it's over (or when the server's stopped saying so) */
public final class BattleMusic extends AbstractTickableSoundInstance {
	private static BattleMusic now; private long told = System.currentTimeMillis(); private boolean out; private final String which;
	private BattleMusic(String w) { super(SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("bmcompanion", w)), SoundSource.MUSIC, SoundInstance.createUnseededRandom()); which = w; looping = true; delay = 0; relative = true; attenuation = SoundInstance.Attenuation.NONE; volume = .85f; }
	static void told(String w) {
		Minecraft mc = Minecraft.getInstance(); boolean live = on(); if (w.isEmpty()) { if (live) now.out = true; return; }
		if (live && now.which.equals(w)) { now.out = false; now.told = System.currentTimeMillis(); return; } if (live) now.out = true; else if (now != null && now.which.equals(w) && System.currentTimeMillis() - now.told < 900) return;
		mc.getMusicManager().stopPlaying(); now = new BattleMusic(w); mc.getSoundManager().play(now); if (Boolean.getBoolean("bmcompanion.debug")) System.out.println("BATTLE MUSIC " + w);
	}
	static boolean on() { return now != null && !now.isStopped() && Minecraft.getInstance().getSoundManager().isActive(now); }
	@Override public void tick() { if (Minecraft.getInstance().level == null) { stop(); return; } if (System.currentTimeMillis() - told > 3500) out = true; volume = out ? volume - .03f : Math.min(.85f, volume + .05f); if (volume <= 0) { volume = 0; stop(); } }
}
