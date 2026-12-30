package net.blackmarket.companion.life;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/** 6.5b: a Dread Shadow's battle music (shadow_music.py), on the Music slider: all at once as it sees you, round and round, and gone in a second and a half when it's over (or when the server's stopped saying so) */
public final class BattleMusic extends AbstractTickableSoundInstance {
	private static BattleMusic now; private long told = System.currentTimeMillis(); private boolean out;
	private BattleMusic() { super(SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("bmcompanion", "shadow.battle")), SoundSource.MUSIC, SoundInstance.createUnseededRandom()); looping = true; delay = 0; relative = true; attenuation = SoundInstance.Attenuation.NONE; volume = .85f; }
	static void told(boolean on) {
		Minecraft mc = Minecraft.getInstance(); boolean live = now != null && !now.isStopped() && mc.getSoundManager().isActive(now);
		if (!on) { if (live) now.out = true; return; } if (live && !now.out) { now.told = System.currentTimeMillis(); return; } if (live) { now.out = false; now.told = System.currentTimeMillis(); return; }
		if (now != null && System.currentTimeMillis() - now.told < 900) return; mc.getMusicManager().stopPlaying(); now = new BattleMusic(); mc.getSoundManager().play(now);
	}
	static boolean on() { return now != null && !now.isStopped() && Minecraft.getInstance().getSoundManager().isActive(now); }
	@Override public void tick() { if (Minecraft.getInstance().level == null) { stop(); return; } if (System.currentTimeMillis() - told > 3500) out = true; volume = out ? volume - .03f : Math.min(.85f, volume + .05f); if (volume <= 0) { volume = 0; stop(); } }
}
