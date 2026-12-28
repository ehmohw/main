package net.blackmarket.companion.life;

import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 4.2c: Retro chiptune snippet player for the Gem of Creativity (classic motifs + Godzilla & Spider-Man)
 * and the Gem of Chaos (battle / final-boss theme variants with deeper bass undertone).
 * Uses vanilla block.note_block.bit (square-wave chiptune) + pitch-colored NOTE particles.
 */
final class Chiptune {
	private Chiptune() {}

	// Each entry: { midiNote, delayMs } — transposed cleanly into vanilla note-block bit range around F#4 (MIDI 66)
	private static final Map<String, int[][]> GEM_TUNES = Map.ofEntries(
		// Super Mario Bros. Overworld hook
		Map.entry("mario", new int[][] {
			{ 76, 0 }, { 76, 160 }, { 76, 420 }, { 72, 640 }, { 76, 820 }, { 79, 1080 }, { 67, 1520 }
		}),
		// Pikmin — World Map / Garden of Hope
		Map.entry("pikmin", new int[][] {
			{ 72, 0 }, { 76, 200 }, { 79, 400 }, { 81, 620 }, { 79, 860 }, { 76, 1080 }, { 74, 1300 }, { 72, 1560 }
		}),
		// Pokemon — Center / Classic Heal & Theme hook
		Map.entry("pokemon", new int[][] {
			{ 74, 0 }, { 74, 180 }, { 74, 360 }, { 69, 540 }, { 74, 720 }, { 78, 920 }, { 76, 1280 }, { 74, 1540 }
		}),
		// Legend of Zelda — Overworld Theme
		Map.entry("zelda", new int[][] {
			{ 70, 0 }, { 77, 460 }, { 70, 760 }, { 70, 920 }, { 72, 1060 }, { 74, 1200 }, { 75, 1340 }, { 77, 1520 }
		}),
		// Donkey Kong Country — DK Island Swing
		Map.entry("dk", new int[][] {
			{ 67, 0 }, { 70, 170 }, { 72, 340 }, { 70, 520 }, { 67, 740 }, { 65, 920 }, { 67, 1120 }, { 70, 1320 }, { 74, 1540 }
		}),
		// Wii Mii Channel Theme (unmistakable bounce!)
		Map.entry("mii", new int[][] {
			{ 66, 0 }, { 69, 240 }, { 73, 460 }, { 69, 700 }, { 66, 940 }, { 62, 1180 }, { 62, 1340 }, { 62, 1500 }
		}),
		// Terraria — Overworld Day
		Map.entry("terraria", new int[][] {
			{ 64, 0 }, { 67, 180 }, { 71, 360 }, { 67, 540 }, { 66, 740 }, { 69, 920 }, { 66, 1100 }, { 64, 1280 }, { 62, 1480 }, { 66, 1660 }, { 71, 1860 }
		}),
		// Dr. Mario — Fever
		Map.entry("dr_mario", new int[][] {
			{ 70, 0 }, { 71, 140 }, { 70, 280 }, { 71, 420 }, { 69, 580 }, { 67, 760 }, { 65, 940 }, { 67, 1120 }, { 70, 1320 }, { 71, 1460 }, { 70, 1600 }, { 71, 1740 }
		}),
		// Animal Crossing — Cozy Title motif
		Map.entry("ac", new int[][] {
			{ 76, 0 }, { 79, 240 }, { 81, 480 }, { 79, 720 }, { 76, 960 }, { 74, 1200 }, { 72, 1440 }, { 74, 1680 }, { 76, 1920 }
		}),
		// Kirby — Green Greens
		Map.entry("kirby", new int[][] {
			{ 72, 0 }, { 76, 150 }, { 79, 300 }, { 84, 480 }, { 83, 660 }, { 81, 820 }, { 79, 980 }, { 76, 1180 }, { 74, 1360 }, { 72, 1560 }
		}),
		// Sonic — Green Hill Zone
		Map.entry("sonic", new int[][] {
			{ 72, 0 }, { 69, 210 }, { 72, 420 }, { 71, 630 }, { 72, 840 }, { 71, 1050 }, { 67, 1260 }
		}),
		// Banjo-Kazooie — Spiral Mountain
		Map.entry("banjo", new int[][] {
			{ 62, 0 }, { 66, 180 }, { 69, 360 }, { 74, 540 }, { 73, 740 }, { 71, 920 }, { 69, 1100 }, { 66, 1280 }, { 62, 1480 }
		}),
		// Yoshi's Island — Flower Garden
		Map.entry("yoshi", new int[][] {
			{ 72, 0 }, { 74, 170 }, { 76, 340 }, { 79, 540 }, { 76, 740 }, { 74, 920 }, { 72, 1100 }, { 76, 1300 }, { 79, 1500 }, { 81, 1700 }
		}),
		// Splatoon — Calamari Inkantation / Splattack! hook
		Map.entry("splatoon", new int[][] {
			{ 71, 0 }, { 71, 140 }, { 74, 280 }, { 76, 440 }, { 74, 620 }, { 71, 780 }, { 69, 960 }, { 71, 1140 }, { 74, 1320 }, { 78, 1500 }
		}),
		// Godzilla Main Theme — iconic chromatic stomp
		Map.entry("godzilla", new int[][] {
			{ 60, 0 }, { 59, 260 }, { 58, 520 }, { 60, 960 }, { 59, 1220 }, { 58, 1480 }, { 60, 1920 }, { 59, 2180 }, { 58, 2440 }, { 57, 2620 }, { 58, 2800 }, { 59, 2980 }, { 60, 3160 }
		}),
		// Spider-Man 1967 Theme hook
		Map.entry("spiderman", new int[][] {
			{ 60, 0 }, { 63, 210 }, { 67, 420 }, { 66, 860 }, { 63, 1080 }, { 60, 1300 }, { 60, 1720 }, { 63, 1930 }, { 67, 2140 }, { 68, 2360 }, { 67, 2580 }
		})
	);

	// Gem of Chaos: battle & final-boss themes (games with no battles/bosses excluded: no Mii, Animal Crossing, or Dr. Mario)
	private static final Map<String, int[][]> CHAOS_TUNES = Map.ofEntries(
		// Mario — Bowser's Castle / Final Boss driving arpeggio
		Map.entry("mario_boss", new int[][] {
			{ 57, 0 }, { 60, 120 }, { 63, 240 }, { 64, 360 }, { 63, 480 }, { 60, 600 }, { 56, 720 }, { 59, 840 }, { 62, 960 }, { 64, 1080 }, { 57, 1240 }
		}),
		// Pikmin — Titan Dweevil / Boss frantic staccato
		Map.entry("pikmin_boss", new int[][] {
			{ 62, 0 }, { 65, 130 }, { 68, 260 }, { 67, 390 }, { 65, 520 }, { 61, 650 }, { 64, 780 }, { 68, 910 }, { 70, 1060 }, { 62, 1260 }
		}),
		// Pokemon — Champion / Battle pulse
		Map.entry("pokemon_boss", new int[][] {
			{ 64, 0 }, { 64, 110 }, { 71, 220 }, { 64, 330 }, { 70, 440 }, { 64, 550 }, { 69, 660 }, { 64, 770 }, { 67, 880 }, { 66, 1020 }, { 64, 1180 }
		}),
		// Zelda — Ganon / Boss dramatic minor fanfare
		Map.entry("zelda_boss", new int[][] {
			{ 58, 0 }, { 61, 220 }, { 65, 440 }, { 64, 680 }, { 58, 920 }, { 61, 1140 }, { 66, 1360 }, { 65, 1620 }
		}),
		// Donkey Kong — Gang-Plank Galleon (King K. Rool)
		Map.entry("dk_boss", new int[][] {
			{ 62, 0 }, { 62, 140 }, { 65, 280 }, { 69, 440 }, { 68, 600 }, { 69, 740 }, { 65, 900 }, { 64, 1060 }, { 62, 1240 }
		}),
		// Terraria — Boss 1 / Eye of Cthulhu
		Map.entry("terraria_boss", new int[][] {
			{ 60, 0 }, { 60, 110 }, { 63, 220 }, { 60, 330 }, { 65, 440 }, { 60, 550 }, { 66, 660 }, { 65, 770 }, { 63, 880 }, { 62, 1000 }, { 60, 1140 }
		}),
		// Kirby — King Dedede / Boss March
		Map.entry("kirby_boss", new int[][] {
			{ 60, 0 }, { 63, 190 }, { 67, 380 }, { 63, 560 }, { 65, 740 }, { 68, 920 }, { 67, 1100 }, { 65, 1280 }, { 62, 1460 }, { 60, 1660 }
		}),
		// Sonic — Dr. Eggman / Boss chromatic drop
		Map.entry("sonic_boss", new int[][] {
			{ 67, 0 }, { 66, 120 }, { 65, 240 }, { 64, 360 }, { 67, 500 }, { 64, 640 }, { 63, 780 }, { 60, 940 }, { 63, 1100 }, { 64, 1260 }
		}),
		// Banjo-Kazooie — Gruntilda Final Battle
		Map.entry("banjo_boss", new int[][] {
			{ 57, 0 }, { 60, 170 }, { 64, 340 }, { 63, 510 }, { 64, 680 }, { 60, 850 }, { 59, 1020 }, { 56, 1190 }, { 57, 1380 }
		}),
		// Yoshi's Island — Baby Bowser / Big Boss
		Map.entry("yoshi_boss", new int[][] {
			{ 58, 0 }, { 58, 160 }, { 61, 320 }, { 58, 480 }, { 63, 660 }, { 62, 840 }, { 61, 1020 }, { 58, 1220 }
		}),
		// Splatoon — DJ Octavio / Octo Boss
		Map.entry("splatoon_boss", new int[][] {
			{ 62, 0 }, { 65, 130 }, { 62, 260 }, { 69, 390 }, { 68, 520 }, { 65, 650 }, { 62, 780 }, { 61, 920 }, { 62, 1080 }, { 65, 1240 }
		}),
		// Godzilla Rampage (deeper heavier stomp)
		Map.entry("godzilla_boss", new int[][] {
			{ 54, 0 }, { 53, 280 }, { 52, 560 }, { 54, 980 }, { 53, 1260 }, { 52, 1540 }, { 51, 1740 }, { 52, 1940 }, { 53, 2140 }, { 54, 2340 }
		}),
		// Spider-Man — Sinister Villain Theme
		Map.entry("spiderman_boss", new int[][] {
			{ 56, 0 }, { 59, 200 }, { 63, 400 }, { 62, 760 }, { 59, 980 }, { 56, 1200 }, { 56, 1540 }, { 59, 1740 }, { 64, 1940 }, { 63, 2160 }
		})
	);

	// 4.2e: 16 NEW duet themes played together when BOTH the Gem of Creativity (lead) and Gem of Chaos (harmony/bass) are out!
	private static final Map<String, int[][]> DUO_TUNES = Map.ofEntries(
		Map.entry("duo_mario_under", new int[][] {
			{ 60, 0 }, { 72, 140 }, { 57, 280 }, { 69, 420 }, { 58, 560 }, { 70, 700 }, { 60, 1080 }, { 72, 1220 }, { 57, 1360 }, { 69, 1500 }, { 58, 1640 }, { 70, 1780 }
		}),
		Map.entry("duo_mario_star", new int[][] {
			{ 72, 0 }, { 72, 110 }, { 72, 220 }, { 62, 330 }, { 72, 440 }, { 72, 550 }, { 72, 660 }, { 62, 770 }, { 71, 880 }, { 71, 990 }, { 71, 1100 }, { 60, 1210 }, { 71, 1320 }, { 71, 1430 }, { 71, 1540 }
		}),
		Map.entry("duo_smw_athletic", new int[][] {
			{ 72, 0 }, { 74, 120 }, { 76, 240 }, { 79, 400 }, { 76, 560 }, { 74, 700 }, { 72, 840 }, { 69, 980 }, { 72, 1140 }, { 76, 1280 }, { 79, 1440 }, { 84, 1620 }
		}),
		Map.entry("duo_zelda_lost", new int[][] {
			{ 65, 0 }, { 69, 150 }, { 71, 300 }, { 65, 580 }, { 69, 730 }, { 71, 880 }, { 65, 1160 }, { 69, 1310 }, { 71, 1460 }, { 76, 1610 }, { 74, 1760 }, { 71, 1980 }, { 72, 2120 }, { 71, 2260 }, { 67, 2400 }, { 64, 2560 }
		}),
		Map.entry("duo_zelda_storms", new int[][] {
			{ 62, 0 }, { 65, 150 }, { 74, 300 }, { 62, 700 }, { 65, 850 }, { 74, 1000 }, { 76, 1400 }, { 77, 1680 }, { 76, 1820 }, { 77, 1960 }, { 76, 2100 }, { 72, 2240 }, { 69, 2400 }
		}),
		Map.entry("duo_pokemon_lavender", new int[][] {
			{ 72, 0 }, { 79, 340 }, { 83, 680 }, { 78, 1020 }, { 72, 1360 }, { 79, 1700 }, { 83, 2040 }, { 78, 2380 }
		}),
		Map.entry("duo_pokemon_route", new int[][] {
			{ 67, 0 }, { 69, 160 }, { 71, 320 }, { 74, 520 }, { 72, 720 }, { 71, 900 }, { 69, 1080 }, { 67, 1260 }, { 71, 1440 }, { 74, 1620 }, { 79, 1840 }
		}),
		Map.entry("duo_dk_aquatic", new int[][] {
			{ 60, 0 }, { 64, 260 }, { 67, 520 }, { 71, 780 }, { 69, 1140 }, { 67, 1420 }, { 64, 1700 }, { 62, 1980 }, { 64, 2260 }
		}),
		Map.entry("duo_kirby_gourmet", new int[][] {
			{ 72, 0 }, { 75, 120 }, { 77, 240 }, { 78, 360 }, { 79, 500 }, { 77, 640 }, { 75, 760 }, { 72, 900 }, { 75, 1040 }, { 77, 1180 }, { 79, 1320 }, { 84, 1480 }
		}),
		Map.entry("duo_sonic_chemical", new int[][] {
			{ 69, 0 }, { 71, 110 }, { 72, 220 }, { 76, 360 }, { 74, 520 }, { 72, 660 }, { 71, 800 }, { 69, 940 }, { 67, 1100 }, { 69, 1260 }, { 72, 1420 }, { 74, 1560 }
		}),
		Map.entry("duo_sonic_emerald", new int[][] {
			{ 76, 0 }, { 74, 140 }, { 72, 280 }, { 74, 420 }, { 76, 560 }, { 79, 760 }, { 76, 980 }, { 74, 1140 }, { 72, 1300 }, { 71, 1460 }, { 72, 1640 }
		}),
		Map.entry("duo_yoshi_athletic", new int[][] {
			{ 67, 0 }, { 71, 130 }, { 74, 260 }, { 72, 390 }, { 74, 520 }, { 76, 650 }, { 79, 800 }, { 76, 950 }, { 74, 1100 }, { 71, 1260 }, { 67, 1420 }
		}),
		Map.entry("duo_banjo_grunt", new int[][] {
			{ 57, 0 }, { 60, 170 }, { 64, 340 }, { 65, 510 }, { 64, 680 }, { 60, 850 }, { 59, 1020 }, { 62, 1190 }, { 65, 1360 }, { 64, 1530 }, { 62, 1700 }, { 59, 1870 }
		}),
		Map.entry("duo_terraria_corrupt", new int[][] {
			{ 60, 0 }, { 61, 150 }, { 63, 300 }, { 60, 450 }, { 66, 620 }, { 65, 790 }, { 63, 960 }, { 61, 1130 }, { 60, 1300 }, { 59, 1480 }, { 60, 1660 }
		}),
		Map.entry("duo_splatoon_now", new int[][] {
			{ 74, 0 }, { 74, 110 }, { 76, 220 }, { 79, 340 }, { 76, 480 }, { 74, 600 }, { 72, 720 }, { 74, 860 }, { 79, 1000 }, { 81, 1140 }, { 79, 1280 }
		}),
		Map.entry("duo_pikmin_main", new int[][] {
			{ 64, 0 }, { 67, 220 }, { 72, 440 }, { 71, 700 }, { 67, 940 }, { 69, 1200 }, { 67, 1460 }, { 64, 1720 }, { 62, 1980 }, { 64, 2240 }
		})
	);

	private static final class Playing {
		int host, at;
		long since;
		int[][] tune;
		boolean chaos, duet;
		float center;
	}
	private static final List<Playing> NOW = new ArrayList<>();

	static void clear() { NOW.clear(); }
	static void stop(int host) { NOW.removeIf(p -> p.host == host); }
	static boolean isPlaying(int host) { for (Playing p : NOW) if (p.host == host) return true; return false; }

	static void start(Entity e, String songId, boolean chaos) {
		if (e == null || songId == null || songId.isEmpty()) return;
		boolean duet = songId.startsWith("duo_");
		int[][] tune = duet ? DUO_TUNES.get(songId) : (chaos ? CHAOS_TUNES.get(songId) : GEM_TUNES.get(songId));
		if (tune == null) tune = chaos ? CHAOS_TUNES.get("mario_boss") : GEM_TUNES.get("mario");
		NOW.removeIf(p -> p.host == e.getId());
		Playing p = new Playing();
		p.host = e.getId();
		p.since = System.currentTimeMillis();
		p.tune = tune;
		p.chaos = chaos;
		p.duet = duet;
		int lo = 127, hi = 0;
		for (int[] n : tune) { lo = Math.min(lo, n[0]); hi = Math.max(hi, n[0]); }
		p.center = (lo + hi) * 0.5f;
		NOW.add(p);
	}

	static void play(Minecraft mc) {
		if (NOW.isEmpty()) return;
		long now = System.currentTimeMillis();
		NOW.removeIf(p -> {
			Entity e = mc.level == null ? null : mc.level.getEntity(p.host);
			if (e == null || !LifeSettings.blips) return true;
			if (mc.isPaused()) {
				p.since = now - (p.at < p.tune.length ? p.tune[p.at][1] : 0);
				return false;
			}
			while (p.at < p.tune.length && now - p.since >= p.tune[p.at][1]) {
				int[] n = p.tune[p.at++];
				if (now - p.since - n[1] > 260) continue;
				// Pitch mapped cleanly into vanilla note_block.bit range [0.5, 2.0]
				// In a duet, Creativity plays the bright high lead while Chaos harmonizes a fifth below!
				int noteMidi = (p.duet && p.chaos) ? (n[0] - 5) : n[0];
				float baseMidi = p.chaos ? 62f : 68f;
				float pitch = (float) Math.min(2.0, Math.max(0.5, Math.pow(2.0, (noteMidi - baseMidi) / 12.0)));
				float vol = (Bubbles.QUIET.contains(e.getId()) ? 0.16f : 0.45f) * (p.duet && p.chaos ? 0.78f : 1.0f);
				double px = e.getX(), py = e.getY() + e.getBbHeight() + 0.15, pz = e.getZ();
				// Chiptune square-wave lead / harmony
				mc.level.playLocalSound(px, py, pz, SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.NEUTRAL, vol, pitch, false);
				// Chaos gets a crunchy bass undertone for boss-theme & duet menace!
				if (p.chaos) {
					float bassPitch = (float) Math.min(2.0, Math.max(0.5, Math.pow(2.0, (noteMidi - 12 - 48f) / 12.0)));
					mc.level.playLocalSound(px, py, pz, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.NEUTRAL, vol * 0.65f, bassPitch, false);
				}
				// Visual NOTE particles hovering right above the Gem
				double noteCol = p.chaos ? (0.72 + ((n[0] % 4) * 0.06)) : ((n[0] % 12) / 12.0);
				double ox = (ThreadLocalRandom.current().nextDouble() - 0.5) * 0.42;
				double oz = (ThreadLocalRandom.current().nextDouble() - 0.5) * 0.42;
				mc.level.addParticle(ParticleTypes.NOTE, e.getX() + ox, e.getY() + e.getBbHeight() + 0.6, e.getZ() + oz, noteCol, 0.0, 0.0);
				if (p.chaos && (p.at % 2 == 0)) {
					mc.level.addParticle(ParticleTypes.WITCH, e.getX() + ox * 0.8, e.getY() + e.getBbHeight() + 0.35, e.getZ() + oz * 0.8, 0.0, 0.02, 0.0);
				}
			}
			return p.at >= p.tune.length;
		});
	}
}
