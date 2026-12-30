package net.blackmarket.companion.life;

import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 4.2c/4.2f: Server coordinator for Gem of Creativity, Gem of Chaos, & Emma musical performances:
 * - Solo Creativity (16), Solo Chaos (13)
 * - Gem + Gem Duets (16) — alternating & harmonizing
 * - Creativity + Emma Duets (8) — unique set
 * - Chaos + Emma Duets (8) — unique set
 * - Creativity + Chaos + Emma Trios (8) — true 3-part arrangements
 *
 * Works in the field AND at home! Locks every performer against chatter & idle gesture interruptions
 * for the full song duration, cycles sequentially for easy testing, and grants capped daily bond boosts.
 */
public final class GemSongs {
	private GemSongs() {}

	static boolean allowRecognition;

	/** 4.4: those whose tune can be vouched for, and tunes.txt's. The rest are still in Chiptune, and only want the right notes (from a MIDI, say) to come back: put the id in here again. */
	private static final String[] GEM_SONGS = Tunes.with(new String[] { "mario", "zelda", "mii", "sonic", "godzilla", "spiderman", "ff_victory", "still_alive", "jurassic", "cantina", "ghostbusters" }, "g", "");
	private static final String[] CHAOS_SONGS = Tunes.with(new String[] { "godzilla_boss", "doom_e1m1", "imperial_march" }, "c", "");
	private static final String[] DUO_SONGS = Tunes.with(new String[] { "duo_zelda_lost", "duo_pokemon_lavender" }, "d", "duo_");
	private static final String[] EMMA_GEM_SONGS = Tunes.with(new String[] { "eg_zelda_lullaby" }, "e", "eg_");
	private static final String[] EMMA_CHAOS_SONGS = Tunes.with(new String[] { "ec_megalovania" }, "h", "ec_");
	private static final String[] TRIO_SONGS = Tunes.with(new String[] { "trio_mario", "trio_zelda", "trio_mii", "trio_sonic", "trio_pirates" }, "t", "trio_");

	// Approximate song duration in server ticks (20 ticks/sec) so performers stay locked until the last note finishes!
	private static int songTicks(String id) {
		if (Tunes.has(id)) return Tunes.ticks(id);
		return switch (id) {
			case "victory" -> 64;
			case "mii" -> 270;
			case "mario", "tetris", "trio_pk_area_zero" -> 248;
			case "zelda", "godzilla" -> 225;
			case "spiderman", "pikmin", "pokemon", "kirby", "ec_megalovania", "duo_zelda_lost", "imperial_march" -> 210;
			case "ac", "godzilla_boss", "eg_zelda_lullaby", "sm64_docks", "pk_sinnoh_lake" -> 195;
			case "dk", "sonic", "dr_mario", "spiderman_boss", "duo_zelda_storms", "duo_pokemon_lavender", "wii_shop", "jurassic", "still_alive", "pk_littleroot", "eg_xb3_life_sent_on" -> 185;
			case "terraria", "yoshi", "splatoon", "kirby_boss", "mario_boss", "zelda_boss", "dk_boss", "trio_mii", "trio_mario", "trio_halo", "ec_dirtmouth", "ec_luigis_mansion", "duo_dk_aquatic", "cantina", "celeste", "kokiri", "onett", "eg_city_of_tears" -> 160;
			default -> 140;
		};
	}

	private static String label(String id, String or) { String t = Tunes.label(id); return t != null ? t : LABEL.getOrDefault(id, or); }
	private static final Map<String, String> LABEL = Map.ofEntries(
		Map.entry("mario", "Super Mario Bros. (Overworld)"),
		Map.entry("pikmin", "Pikmin (The Forest of Hope)"),
		Map.entry("pokemon", "the Pokémon Center theme"),
		Map.entry("zelda", "Zelda (Overworld Theme)"),
		Map.entry("dk", "Donkey Kong Country (DK Island Swing)"),
		Map.entry("mii", "the Mii Channel theme"),
		Map.entry("terraria", "Terraria (Overworld Day)"),
		Map.entry("dr_mario", "Dr. Mario (Fever)"),
		Map.entry("ac", "Animal Crossing (Title Theme)"),
		Map.entry("kirby", "Kirby (Green Greens)"),
		Map.entry("sonic", "Sonic (Green Hill Zone)"),
		Map.entry("banjo", "Banjo-Kazooie (Spiral Mountain)"),
		Map.entry("yoshi", "Yoshi's Island (Flower Garden)"),
		Map.entry("splatoon", "Splatoon (Calamari Inkantation)"),
		Map.entry("godzilla", "Godzilla (Main Title)"),
		Map.entry("spiderman", "Spider-Man (1967 Theme)"),
		Map.entry("mario_boss", "Bowser's Castle"),
		Map.entry("pikmin_boss", "Pikmin Boss Battle"),
		Map.entry("pokemon_boss", "Pokémon Wild/Gym Battle"),
		Map.entry("zelda_boss", "Ganon's Theme"),
		Map.entry("dk_boss", "Gang-Plank Galleon (K. Rool)"),
		Map.entry("terraria_boss", "Terraria Boss 1 (Eye of Cthulhu)"),
		Map.entry("kirby_boss", "King Dedede's Theme"),
		Map.entry("sonic_boss", "Dr. Eggman's Boss Theme"),
		Map.entry("banjo_boss", "Gruntilda's Final Battle"),
		Map.entry("yoshi_boss", "Baby Bowser's Boss Theme"),
		Map.entry("splatoon_boss", "I Am Octavio"),
		Map.entry("godzilla_boss", "Godzilla Rampage"),
		Map.entry("spiderman_boss", "Spider-Man (Sinister Swing)"),
		Map.entry("duo_mario_under", "SMB Underground"),
		Map.entry("duo_mario_star", "SMB Starman"),
		Map.entry("duo_smw_athletic", "SMW Athletic"),
		Map.entry("duo_zelda_lost", "Saria's Song (Lost Woods)"),
		Map.entry("duo_zelda_storms", "Song of Storms"),
		Map.entry("duo_pokemon_lavender", "Lavender Town"),
		Map.entry("duo_pokemon_route", "Pokémon Route 1"),
		Map.entry("duo_dk_aquatic", "Aquatic Ambience"),
		Map.entry("duo_kirby_gourmet", "Gourmet Race"),
		Map.entry("duo_sonic_chemical", "Chemical Plant Zone"),
		Map.entry("duo_sonic_emerald", "Emerald Hill Zone"),
		Map.entry("duo_yoshi_athletic", "Yoshi's Island Athletic"),
		Map.entry("duo_banjo_grunt", "Gruntilda's Lair"),
		Map.entry("duo_terraria_corrupt", "Terraria Corruption"),
		Map.entry("duo_splatoon_now", "Now or Never!"),
		Map.entry("duo_pikmin_main", "Pikmin Main Theme"),
		Map.entry("eg_wet_hands", "Wet Hands (Minecraft)"),
		Map.entry("eg_living_mice", "Living Mice (Minecraft)"),
		Map.entry("eg_sweden", "Sweden (Minecraft)"),
		Map.entry("eg_emma_theme", "Emma's Theme"),
		Map.entry("eg_undertale_home", "Home (Undertale)"),
		Map.entry("eg_stardew_spring", "Spring (Stardew Valley)"),
		Map.entry("eg_zelda_lullaby", "Zelda's Lullaby"),
		Map.entry("eg_kk_bubblegum", "Bubblegum K.K."),
		Map.entry("ec_megalovania", "Megalovania (Undertale)"),
		Map.entry("ec_bonetrousle", "Bonetrousle (Undertale)"),
		Map.entry("ec_luigis_mansion", "Luigi's Mansion"),
		Map.entry("ec_vampire_killer", "Vampire Killer (Castlevania)"),
		Map.entry("ec_ghost_house", "SMW Ghost House"),
		Map.entry("ec_dirtmouth", "Dirtmouth (Hollow Knight)"),
		Map.entry("ec_pigstep", "Pigstep (Minecraft)"),
		Map.entry("ec_lavender_reprise", "Lavender Town (Chaos Mix)"),
		Map.entry("trio_mario", "SMB Overworld Trio"),
		Map.entry("trio_zelda", "Zelda Overworld Trio"),
		Map.entry("trio_kirby_gourmet", "Gourmet Race Trio"),
		Map.entry("trio_mii", "Mii Channel Trio"),
		Map.entry("trio_pokemon", "Pokémon Route 1 Trio"),
		Map.entry("trio_sonic", "Green Hill Zone Trio"),
		Map.entry("trio_hopes_dreams", "Hopes and Dreams Trio"),
		Map.entry("trio_otherside", "Otherside Trio"),
		// v4.2f expansion labels
		Map.entry("tetris", "Tetris (Korobeiniki)"),
		Map.entry("wii_shop", "Wii Shop Channel"),
		Map.entry("kokiri", "Kokiri Forest (Zelda)"),
		Map.entry("onett", "Onett (EarthBound)"),
		Map.entry("chocobo", "Chocobo Theme (Final Fantasy)"),
		Map.entry("ff_victory", "Victory Fanfare (Final Fantasy)"),
		Map.entry("celeste", "First Steps (Celeste)"),
		Map.entry("still_alive", "Still Alive (Portal)"),
		Map.entry("jurassic", "Jurassic Park Theme"),
		Map.entry("cantina", "Cantina Band (Star Wars)"),
		Map.entry("ghostbusters", "Ghostbusters Theme"),
		Map.entry("sm64_bobomb", "Bob-omb Battlefield (SM64)"),
		Map.entry("sm64_docks", "Dire, Dire Docks (SM64)"),
		Map.entry("pk_littleroot", "Littleroot Town (Hoenn)"),
		Map.entry("pk_route110", "Route 110 (Hoenn)"),
		Map.entry("pk_sinnoh_lake", "Lake Theme (Sinnoh)"),
		Map.entry("xb1_gaur", "Gaur Plain (Xenoblade 1)"),
		Map.entry("xb2_gormott", "Gormott Province (Xenoblade 2)"),
		Map.entry("pk_regi", "Regi Trio Battle (Hoenn)"),
		Map.entry("pk_deoxys", "Deoxys Battle (Hoenn)"),
		Map.entry("pk_weather", "Weather Trio Battle (Hoenn)"),
		Map.entry("pk_arceus", "Arceus Battle (Sinnoh)"),
		Map.entry("pk_giratina", "Giratina Battle (Sinnoh)"),
		Map.entry("pk_dialga_palkia", "Dialga/Palkia Battle (Sinnoh)"),
		Map.entry("pk_distortion", "Distortion World (Sinnoh)"),
		Map.entry("pk_gs_kanto_gym", "Kanto Gym Leader (G/S Remix)"),
		Map.entry("pk_kanto_champ", "Kanto Champion Theme"),
		Map.entry("kirby_halberd", "The Halberd (Kirby)"),
		Map.entry("kirby_magolor", "Magolor Soul / C-R-O-W-N-E-D"),
		Map.entry("xb1_ywon", "You Will Know Our Names (XB1)"),
		Map.entry("sm64_final_bowser", "Ultimate Bowser (SM64)"),
		Map.entry("sm64_bowsers_road", "Bowser's Road (SM64)"),
		Map.entry("doom_e1m1", "E1M1 At Doom's Gate (Doom)"),
		Map.entry("megaman_wily", "Dr. Wily Stage 1 (Mega Man 2)"),
		Map.entry("imperial_march", "Imperial March (Star Wars)"),
		Map.entry("grimm_troupe", "The Grimm Troupe (Hollow Knight)"),
		Map.entry("duo_gerudo", "Gerudo Valley (Zelda)"),
		Map.entry("duo_corneria", "Corneria (Star Fox)"),
		Map.entry("duo_egadd", "Prof. E. Gadd (Luigi's Mansion)"),
		Map.entry("duo_brinstar", "Brinstar (Metroid)"),
		Map.entry("duo_shovel", "Strike the Earth (Shovel Knight)"),
		Map.entry("duo_floral_fury", "Floral Fury (Cuphead)"),
		Map.entry("duo_big_shot", "BIG SHOT (Deltarune)"),
		Map.entry("duo_guile", "Guile's Theme (Street Fighter II)"),
		Map.entry("duo_pk_route119", "Route 119 (Hoenn)"),
		Map.entry("duo_pk_route113", "Route 113 (Hoenn)"),
		Map.entry("eg_gusty_garden", "Gusty Garden (Mario Galaxy)"),
		Map.entry("eg_corridors_time", "Corridors of Time (Chrono Trigger)"),
		Map.entry("eg_beneath_mask", "Beneath the Mask (Persona 5)"),
		Map.entry("eg_city_of_tears", "City of Tears (Hollow Knight)"),
		Map.entry("eg_field_hopes", "Field of Hopes and Dreams (Deltarune)"),
		Map.entry("eg_xb3_life_sent_on", "A Life Sent On (Xenoblade 3)"),
		Map.entry("ec_pk_zinnia", "Zinnia's Theme (Hoenn)"),
		Map.entry("ec_xb2_counterattack", "Counterattack (Xenoblade 2)"),
		Map.entry("trio_xb3_weight", "The Weight of Life Trio (XB3)"),
		Map.entry("trio_halo", "Halo Main Theme Trio"),
		Map.entry("trio_pirates", "He's a Pirate Trio (Pirates)"),
		// v4.2g additions
		Map.entry("piklopedia", "Piklopedia (Pikmin 2)"),
		Map.entry("kirby_butter", "Butter Building (Kirby)"),
		Map.entry("ridley", "Vs. Ridley (Metroid)"),
		Map.entry("kirby_roar_dedede", "Roar of Dedede (Kirby)"),
		Map.entry("duo_kirby_masked", "Masked Dedede (Kirby)"),
		Map.entry("eg_kirby_fountain", "Fountain of Dreams (Kirby)"),
		Map.entry("ec_kirby_meta", "Meta Knight's Revenge (Kirby)"),
		Map.entry("trio_cap_winter", "Taking a Stand (Winter Soldier)"),
		Map.entry("trio_pk_area_zero", "Area Zero (Pokémon Scarlet/Violet)")
	);

	private static final Map<UUID, Integer> NEXT_SING = new HashMap<>();
	private static final Map<UUID, Integer> DISC_CD = new HashMap<>();
	private static int gemIdx = 0, chaosIdx = 0, duoIdx = 0, egIdx = 0, ecIdx = 0, trioIdx = 0;

	private static final Map<String, long[]> GEM_BOND_DAY = new HashMap<>();
	private static final Map<String, long[]> REC_BOND_DAY = new HashMap<>();
	private static final int GEM_BOND_AMT = 3, GEM_BOND_CAP_PER_DAY = 2;
	private static final int REC_BOND_AMT = 2, REC_BOND_CAP_PER_DAY = 2;

	private static boolean grantCappedBond(Map<String, long[]> tracker, ServerPlayer p, String key, int amt, int maxPerDay) {
		if (p == null || key == null || key.isEmpty()) return false;
		long today = Ties.today();
		String id = p.getUUID() + "|" + key;
		long[] st = tracker.get(id);
		if (st == null || st[0] != today) {
			tracker.put(id, new long[] { today, 1 });
			Bonds.gain(p.getUUID(), key, amt);
			return true;
		}
		if (st[1] >= maxPerDay) return false;
		st[1]++;
		Bonds.gain(p.getUUID(), key, amt);
		return true;
	}

	private static String keyOf(TamableAnimal f) {
		if (f instanceof Wolf w && w.entityTags().contains(ChaosGem.HOST_TAG)) return "chaos";
		Roster.F rf = Roster.of(f);
		return rf != null ? rf.key : "";
	}

	private static TamableAnimal resolveTarget(ServerLevel lv, Entity target) {
		if (target instanceof TamableAnimal t && t.isAlive()) return t;
		if (target instanceof Interaction inter) {
			if (inter.getVehicle() instanceof TamableAnimal v && v.isAlive()) return v;
			// Fallback for at-home click boxes near a resident or Gem
			for (Rooms.Live l : Rooms.LIVE.values()) {
				if (l.host != null && l.host.isAlive() && l.host.level() == lv && l.host.distanceToSqr(inter) < 2.2 * 2.2) {
					String k = l.r.key;
					if (k.equals("gem") || k.equals("emma") || k.equals("chaos")) return l.host;
				}
			}
			for (Life.S st : Life.STATES.values()) {
				if (st.f != null && st.f.isAlive() && st.f.level() == lv && st.f.distanceToSqr(inter) < 2.2 * 2.2) {
					String k = st.r.key;
					if (k.equals("gem") || k.equals("emma") || k.equals("chaos")) return st.f;
				}
			}
		}
		return null;
	}

	public static void init() {
		// 6.3, the owner: "make it so you can interrupt its current song by right-clicking it with a disc, so it immediately goes to the next. And shift-right clicking it with a disc should have it repeat the last song. Shift left-clicking it with a disc has it play the previous song. Same for the Gem of Chaos, the trios, and duets"
		UseEntityCallback.EVENT.register((player, level, hand, target, hit) -> hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer p && level instanceof ServerLevel lv && disc(p, lv, target, p.isShiftKeyDown() ? -1 : 0) ? InteractionResult.SUCCESS : InteractionResult.PASS);
		net.fabricmc.fabric.api.event.player.AttackEntityCallback.EVENT.register((player, level, hand, target, hit) -> player instanceof ServerPlayer p && p.isShiftKeyDown() && level instanceof ServerLevel lv && disc(p, lv, target, -2) ? InteractionResult.SUCCESS : InteractionResult.PASS);
		// and, "can play the victory fanfare rarely, after beating mobs": three or more down, and nobody left to fight
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(sv -> { WON.clear(); LAST.clear(); });
		net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DEATH.register((e, src) -> {
			if (!net.blackmarket.companion.gear.Kit.hostile2(e) || !(src.getEntity() instanceof net.minecraft.world.entity.LivingEntity k) || !(e.level() instanceof ServerLevel lv)) return; ServerPlayer p = k instanceof ServerPlayer q ? q : k instanceof TamableAnimal t && t.getOwner() instanceof ServerPlayer q ? q : null; if (p == null) return;
			int[] w = WON.computeIfAbsent(p.getUUID(), u -> new int[3]); if (Life.now - w[0] > 500) w[1] = 0; w[0] = Life.now; if (++w[1] < 3 || Life.now < w[2]) return; int at = Life.now;
			Duo.later(50, () -> { if (w[0] != at || Life.now < w[2] || p.isRemoved()) return; if (!Duel.safe(p)) return; for (Life.S st : Life.crew(p)) if (st.f.getTarget() != null) return; if (Rooms.rnd(7) != 0) { w[1] = 0; return; } for (Life.S st : Life.crew(p)) if (st.r.key.equals("gem") && st.f.distanceTo(p) < 20 && !Life.isSinging(st.f)) { w[1] = 0; w[2] = Life.now + 9000; play(p, st.f, false, "victory", false); Life.particles(st.f, "minecraft:firework", 12); return; } });
		});
	}
	private static final Map<UUID, int[]> WON = new HashMap<>(); private static final Map<UUID, List<TamableAnimal>> LAST = new HashMap<>(); private static int plays;
	private static boolean disc(ServerPlayer p, ServerLevel lv, Entity target, int back) {
		ItemStack held = p.getMainHandItem(); if (held.isEmpty() || !held.has(DataComponents.JUKEBOX_PLAYABLE)) return false; TamableAnimal f = resolveTarget(lv, target); if (f == null) return false; String k = keyOf(f); boolean chaos = "chaos".equals(k);
		if (!chaos && !"gem".equals(k) && !"emma".equals(k)) return false;
		if ("emma".equals(k)) { TamableAnimal g = findNear(lv, f, "gem"), c = findNear(lv, f, "chaos"); if (g == null && c == null) return false; f = g != null ? g : c; chaos = g == null; }       // (Emma: only with one of them to play for her)
		if (Life.now < DISC_CD.getOrDefault(f.getUUID(), 0)) return true; hush(f); play(p, f, chaos, null, true, back); DISC_CD.put(f.getUUID(), Life.now + 6); return true;
	}
	/** whatever it's playing, and whoever's playing it with it: stopped */
	private static void hush(TamableAnimal f) {
		List<TamableAnimal> all = LAST.remove(f.getUUID()); if (all == null) all = List.of(f);
		for (TamableAnimal q : all) { LAST.remove(q.getUUID()); if (Life.STATES.get(q) instanceof Life.S st) st.singingUntil = 0; var t = new CompoundTag(); t.putString("screen", "humstop"); t.putInt("a", q.getId()); if (q.level() instanceof ServerLevel l) for (ServerPlayer sp : l.players()) if (sp.distanceTo(q) < 40 && ServerPlayNetworking.canSend(sp, net.blackmarket.companion.net.BmPayload.ToClient.TYPE)) ServerPlayNetworking.send(sp, new net.blackmarket.companion.net.BmPayload.ToClient(t)); }
	}

	static void stopping() {
		NEXT_SING.clear(); DISC_CD.clear(); GEM_BOND_DAY.clear(); REC_BOND_DAY.clear();
		gemIdx = chaosIdx = duoIdx = egIdx = ecIdx = trioIdx = 0;
		allowRecognition = false;
	}

	static void tick() {
		if (Life.now % 20 != 13) return;
		List<TamableAnimal> gemsSeen = new ArrayList<>();
		for (Life.S st : Life.STATES.values()) {
			TamableAnimal f = st.f;
			if (f == null || f.isRemoved() || !f.isAlive() || st.lying != 0 || !st.r.key.equals("gem")) continue;
			gemsSeen.add(f);
			tickOne(f, false);
		}
		for (Rooms.Live l : Rooms.LIVE.values()) {
			if (l.host == null || l.host.isRemoved() || !l.host.isAlive() || !l.r.key.equals("gem") || gemsSeen.contains(l.host)) continue;
			if (Life.STATES.get(l.host) instanceof Life.S st && st.lying != 0) continue;
			tickOne(l.host, false);
		}
		// Gem of Chaos never plays music passively (disc right-click still triggers all Chaos/duet/trio tracks).
	}

	private static void tickOne(TamableAnimal f, boolean isChaos) {
		if (isChaos || !(f.level() instanceof ServerLevel lv) || Life.isSinging(f)) return;
		int next = NEXT_SING.getOrDefault(f.getUUID(), 0);
		if (next == 0) {
			NEXT_SING.put(f.getUUID(), Life.now + 900 + Rooms.rnd(900));
			return;
		}
		if (f.getTarget() != null) return;
		if (Life.now < next) return;
		ServerPlayer near = lv.getNearestPlayer(f, 16) instanceof ServerPlayer sp ? sp : null;
		if (near == null) { NEXT_SING.put(f.getUUID(), Life.now + 400); return; }
		play(near, f, false, "mario", false);
		NEXT_SING.put(f.getUUID(), Life.now + 3000 + Rooms.rnd(2400));
	}

	/** Finds Creativity ("gem"), Chaos ("chaos"), or Emma ("emma") within 14 blocks — both in field AND at home! */
	private static TamableAnimal findNear(ServerLevel lv, TamableAnimal singer, String wantKey) {
		if (lv == null || singer == null) return null;
		if ("chaos".equals(wantKey) && Life.server != null) {
			for (TamableAnimal cw : ChaosGem.activeChaos(Life.server)) {
				if (cw != singer && !cw.isRemoved() && cw.isAlive() && cw.level() == lv && cw.distanceToSqr(singer) <= 14 * 14) return cw;
			}
		}
		for (Life.S st : Life.STATES.values()) {
			if (st.f != singer && st.r.key.equals(wantKey) && !st.f.isRemoved() && st.f.isAlive() && st.lying == 0 && st.f.level() == lv && st.f.distanceToSqr(singer) <= 14 * 14) {
				return st.f;
			}
		}
		for (Rooms.Live l : Rooms.LIVE.values()) {
			if (l.host != null && l.host != singer && l.r.key.equals(wantKey) && !l.host.isRemoved() && l.host.isAlive() && l.host.level() == lv && l.host.distanceToSqr(singer) <= 14 * 14) {
				if (Life.STATES.get(l.host) instanceof Life.S st && st.lying != 0) continue;
				return l.host;
			}
		}
		return null;
	}

	public static void play(ServerPlayer p, TamableAnimal f, boolean chaos, String forcedId, boolean fromDisc) { play(p, f, chaos, forcedId, fromDisc, 0); }
	/** back: 0 the next; -1 the last one again; -2 the one before it */
	private static void play(ServerPlayer p, TamableAnimal f, boolean chaos, String forcedId, boolean fromDisc, int back) {
		if (f == null || f.isRemoved() || !(f.level() instanceof ServerLevel lv)) return;
		TamableAnimal otherGem = findNear(lv, f, chaos ? "gem" : "chaos");
		TamableAnimal emma = findNear(lv, f, "emma");
		if (emma != null && emma.getTarget() != null) emma = null;

		boolean hasGem = !chaos || otherGem != null;
		boolean hasChaos = chaos || otherGem != null;
		boolean hasEmma = emma != null;
		TamableAnimal gemEnt = !chaos ? f : otherGem;
		TamableAnimal chaosEnt = chaos ? f : otherGem;

		// Determine ensemble mode & pool!
		String mode; // "trio", "eg", "ec", "duo", "chaos", "gem"
		String[] pool;
		if (forcedId != null && !forcedId.isEmpty()) {
			mode = forcedId.startsWith("trio_") ? "trio" : forcedId.startsWith("eg_") ? "eg" : forcedId.startsWith("ec_") ? "ec" : forcedId.startsWith("duo_") ? "duo" : chaos ? "chaos" : "gem";
		} else if (hasGem && hasChaos && hasEmma) {
			mode = "trio";
		} else if (hasGem && hasEmma) {
			mode = "eg";
		} else if (hasChaos && hasEmma) {
			mode = "ec";
		} else if (hasGem && hasChaos) {
			mode = "duo";
		} else {
			mode = chaos ? "chaos" : "gem";
		}
		pool = switch (mode) {
			case "trio" -> TRIO_SONGS;
			case "eg" -> EMMA_GEM_SONGS;
			case "ec" -> EMMA_CHAOS_SONGS;
			case "duo" -> DUO_SONGS;
			case "chaos" -> CHAOS_SONGS;
			default -> GEM_SONGS;
		};

		int pos = 1;
		String id = forcedId;
		if (id == null || id.isEmpty()) {
			int idx = switch (mode) {
				case "trio" -> trioIdx = Math.floorMod(trioIdx + back, pool.length);
				case "eg" -> egIdx = Math.floorMod(egIdx + back, pool.length);
				case "ec" -> ecIdx = Math.floorMod(ecIdx + back, pool.length);
				case "duo" -> duoIdx = Math.floorMod(duoIdx + back, pool.length);
				case "chaos" -> chaosIdx = Math.floorMod(chaosIdx + back, pool.length);
				default -> gemIdx = Math.floorMod(gemIdx + back, pool.length);
			};
			switch (mode) { case "trio" -> trioIdx++; case "eg" -> egIdx++; case "ec" -> ecIdx++; case "duo" -> duoIdx++; case "chaos" -> chaosIdx++; default -> gemIdx++; }
			id = pool[idx];
			pos = idx + 1;
		} else {
			for (int i = 0; i < pool.length; i++) if (pool[i].equals(id)) { pos = i + 1; break; }
		}

		int durTicks = songTicks(id) + 12;
		List<TamableAnimal> performers = new ArrayList<>();
		if ((mode.equals("trio") || mode.equals("eg") || mode.equals("duo") || mode.equals("gem")) && gemEnt != null) {
			performers.add(gemEnt);
			sendSong(lv, p, gemEnt, "gem", id, mode, durTicks);
		}
		if ((mode.equals("trio") || mode.equals("ec") || mode.equals("duo") || mode.equals("chaos")) && chaosEnt != null) {
			performers.add(chaosEnt);
			sendSong(lv, p, chaosEnt, "chaos", id, mode, durTicks);
		}
		if ((mode.equals("trio") || mode.equals("eg") || mode.equals("ec")) && emma != null) {
			performers.add(emma);
			sendSong(lv, p, emma, "emma", id, mode, durTicks);
		}

		for (TamableAnimal perf : performers) {
			NEXT_SING.put(perf.getUUID(), Life.now + 3000 + Rooms.rnd(2400));
		}
		for (TamableAnimal perf : performers) LAST.put(perf.getUUID(), performers); int mine = ++plays; boolean won = "victory".equals(id);

		if (fromDisc) {
			for (TamableAnimal perf : performers) Life.particles(perf, "minecraft:note", 6);
			if (p != null) {
				boolean anyBond = false;
				for (TamableAnimal perf : performers) {
					String pk = keyOf(perf);
					if (grantCappedBond(GEM_BOND_DAY, p, pk, GEM_BOND_AMT, GEM_BOND_CAP_PER_DAY)) {
						anyBond = true;
						Life.particles(perf, "minecraft:heart", 3);
					}
				}
				String tag = switch (mode) {
					case "trio" -> "Trio: ";
					case "eg" -> "Creativity + Emma: ";
					case "ec" -> "Chaos + Emma: ";
					case "duo" -> "Gem Duet: ";
					case "chaos" -> "Chaos plays: ";
					default -> "Creativity plays: ";
				};
				String lbl = label(id, id);
				int col = switch (mode) {
					case "trio" -> 0xFFE08A;
					case "eg" -> 0xFF9AC8;
					case "ec" -> 0xE879F9;
					case "duo" -> 0xA5F3FC;
					case "chaos" -> 0xC084FC;
					default -> 0x7DF9FF;
				};
				p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("(" + pos + "/" + pool.length + ") " + tag + lbl + (anyBond ? " (+" + GEM_BOND_AMT + " bond)" : "")).withColor(col));
			}
		}

		// Schedule recognition chatter strictly AFTER the song finishes so nothing ever interrupts the music!
		final String songId = id;
		final String finalMode = mode;
		if (p != null && !won && Life.chance(fromDisc ? 0.90 : 0.72)) {
			Duo.later(durTicks + 8, () -> { if (plays == mine) recognize(lv, p, f, performers, songId, finalMode); });
		}
	}

	private static void sendSong(ServerLevel lv, ServerPlayer p, TamableAnimal f, String key, String id, String mode, int durTicks) {
		String name = key.equals("chaos") ? "The Gem of Chaos" : key.equals("emma") ? "Emma" : "The Gem of Creativity";
		int col = key.equals("chaos") ? 0xA855F7 : key.equals("emma") ? 0xFF88BB : 0x55FFFF;
		String bubble = switch (mode) {
			case "trio" -> "♪ (trio!) ♪|" + id;
			case "eg", "ec", "duo" -> "♪ (duet!) ♪|" + id;
			case "chaos" -> "♪ (chiptune boss riff) ♪|" + id;
			default -> "♪ (chiptune melody) ♪|" + id;
		};
		Life.startSinging(f, durTicks);
		var tag = new CompoundTag();
		tag.putString("screen", "say");
		tag.putInt("a", f.getId());
		tag.putString("k", key);
		tag.putString("n", name);
		tag.putInt("c", col);
		tag.putString("t", bubble);
		for (ServerPlayer sp : lv.players()) {
			if (sp.distanceTo(f) < 28 && ServerPlayNetworking.canSend(sp, net.blackmarket.companion.net.BmPayload.ToClient.TYPE)) {
				ServerPlayNetworking.send(sp, new net.blackmarket.companion.net.BmPayload.ToClient(tag));
			}
		}
		if (Life.STATES.get(f) instanceof Life.S st && st.lying == 0) {
			Life.gesture(f, key.equals("chaos") ? "cheer" : "dance_sway", durTicks, p == null ? -1 : p.getId());
		}
	}

	private static void recognize(ServerLevel lv, ServerPlayer p, TamableAnimal singer, List<TamableAnimal> performers, String songId, String mode) {
		if (singer == null || singer.isRemoved() || !singer.isAlive() || p.isRemoved() || p.level() != lv) return;
		List<Life.S> hearers = new ArrayList<>();
		for (Life.S st : Life.STATES.values()) {
			if (performers.contains(st.f) || st.f.isRemoved() || st.lying != 0 || st.f.level() != lv) continue;
			if (st.f.distanceToSqr(singer) > 14 * 14) continue;
			if (st.r.animal() || st.r.key.equals("gem") || st.r.key.equals("chaos")) continue;
			hearers.add(st);
		}
		if (hearers.isEmpty()) return;
		Life.S pick = hearers.get(Rooms.rnd(hearers.size()));
		String line = recognitionLine(pick.r.key, songId, mode);
		if (line != null && !line.isEmpty()) {
			allowRecognition = true;
			try {
				Words.say(p, pick.f, line, Chatter.Kind.REACT, mode.equals("chaos") ? "surprised" : "happy", "tilt");
			} finally {
				allowRecognition = false;
			}
			if (grantCappedBond(REC_BOND_DAY, p, pick.r.key, REC_BOND_AMT, REC_BOND_CAP_PER_DAY)) {
				Life.particles(pick.f, "minecraft:happy_villager", 3);
				Speech.note(p, pick.f, net.minecraft.network.chat.Component.literal("+" + REC_BOND_AMT + " bond").withColor(0xFF9AC8));
			}
		}
	}

	private static String recognitionLine(String who, String songId, String mode) {
		String lbl = label(songId, "that tune");
		if (mode.equals("trio")) {
			if (who.equals("leo")) return "Good harmony. All three.";
			if (who.equals("celi")) return "Okay, Emma AND both floating rocks doing " + lbl + "? That actually slapped.";
			if (who.equals("cecil")) return "Yo! That " + lbl + " trio goes CRAZY!";
			if (who.equals("ava")) return "Emma and both Gems in three-part harmony on " + lbl + "! Marvelous!";
			if (who.equals("demo")) return "Ha! Not a bad trio for " + lbl + ".";
			return "Whoa — Emma and both Gems nailed " + lbl + "!";
		}
		if (mode.equals("eg") || mode.equals("ec")) {
			if (who.equals("leo")) return "Nice duet with Emma.";
			if (who.equals("celi")) return mode.equals("ec") ? "Emma singing " + lbl + " with Chaos? Icon behavior." : "Aww, Emma and the Gem doing " + lbl + ".";
			if (who.equals("ava")) return "How charming — Emma singing " + lbl + "!";
			return mode.equals("ec") ? "Emma and Chaos actually made " + lbl + " sound awesome!" : "That " + lbl + " duet with Emma was so sweet!";
		}
		if (mode.equals("duo")) {
			if (who.equals("leo")) return "Good harmony. Keep moving.";
			if (who.equals("emma")) return "Wait — were both Gems harmonizing " + lbl + " right there?!";
			if (who.equals("celi")) return "Okay, two floating rocks trading parts on " + lbl + " is kinda iconic.";
			if (who.equals("cecil")) return "Yo! That " + lbl + " duet hits SO hard!";
			if (who.equals("demo")) return "Ha! Harmonizing " + lbl + " — not bad at all.";
			if (who.equals("ava")) return "A chiptune duet of " + lbl + "! Delightful.";
			return "Wait — were they playing " + lbl + " together?!";
		}
		boolean chaos = mode.equals("chaos");
		if (who.equals("leo")) return chaos ? "Sounds like a battle march." : "I know that melody.";
		if (who.equals("emma")) {
			return switch (songId) {
				case "mario" -> "Wait — that's Super Mario! Do the jump part!";
				case "zelda" -> "Ooh, Zelda! Makes me wanna go on a quest!";
				case "mii" -> "Pfft — is it doing the Mii Channel right now?!";
				case "kirby" -> "Aww, Kirby! That fits it so well!";
				case "sonic" -> "Green Hill Zone! Okay, now I'm hyped!";
				case "pokemon" -> "Hold on — I feel healed just hearing that!";
				case "godzilla" -> "Uh... why do I suddenly hear boss footsteps?";
				case "spiderman" -> "Spider-Man, Spider-Man... okay, stuck in my head now.";
				case "ac" -> "So cozy... that's totally Animal Crossing.";
				case "splatoon" -> "Whoa, Splatoon! Fresh little rock!";
				default -> chaos ? "Whoa, okay, boss music?! What are we fighting?!" : "Wait, I recognize " + lbl + "!";
			};
		}
		if (who.equals("celi")) {
			return switch (songId) {
				case "terraria" -> "Hey, I know Terraria! Good taste, pebble.";
				case "pikmin" -> "Pikmin? Cute. Don't tell anyone I smiled.";
				case "dk" -> "Okay, Donkey Kong goes pretty hard actually.";
				case "godzilla", "godzilla_boss" -> "Okay, who gave the rock Godzilla?";
				default -> chaos ? "Dramatic much? That's " + lbl + "." : "Wait... is that " + lbl + "?";
			};
		}
		if (who.equals("cecil")) return chaos ? "Hold up — that boss theme actually slaps." : "Yo, wait, is it playing " + lbl + "? Nice.";
		if (who.equals("demo")) return chaos ? "Ha! Now THAT'S proper fight music." : "Hm. " + lbl + ". Decent taste for a crystal.";
		if (who.equals("ava")) return chaos ? "A regal boss theme. How wonderfully dramatic." : "How delightful — " + lbl + "!";
		if (who.equals("dennis")) return chaos ? "Easy, rock! Thought a boss spawned!" : "Well I'll be — that sounds like " + lbl + "!";
		if (who.equals("neighbor")) return chaos ? "A rather menacing tempo for a Tuesday." : "Ah, " + lbl + ". A classic composition.";
		if (who.equals("capshun")) return chaos ? "*Dramatic boss chiptune intensifies.*" : "*Nods along to " + lbl + ".*";
		return chaos ? "Whoa, why is " + lbl + " playing right now?!" : "Wait — is it playing " + lbl + "?";
	}
}
