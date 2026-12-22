package net.blackmarket.companion.life;

import net.blackmarket.companion.Followers;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 3.5n: SIGNATURE GEAR CHEMISTRY & PLAYER-FOLLOWER DUO COMBOS (extends EmmaAxe's pattern to the main Life Engine roster!).
 * Does NOT duplicate or touch existing follower-to-follower duo/trio buffs — this is strictly Player + Signature Weapon + Follower!
 *
 *  - Leo        + leo_trident / leo_spear / leo_aegis     -> Aegis Thunder Lance (piercing gold-lightning line + Resistance II)
 *  - Celi       + tide_breaker                            -> Tidal Surge (sweeping ocean wave + ally heal + bubble burst)
 *  - Tullius    + tul_blunderbuss / tul_harpoon           -> Broadside Frost Volley (freezing cannon cone + Slowness III)
 *  - Apophiss   + apo_mace_* / apophiss_crown / apo_*crown -> Solar Judgment (blazing golden shockwave + fire + Strength II)
 *  - Democratus + demo_scythe                             -> Reaper's Decree (crimson crescent sweep + lifesteal)
 *  - Bloo       + blob_cane                               -> Royal Bounce (prismatic slime slam + launch + Jump/Speed II)
 *
 * Bond Integration (Pillar 4):
 *  - Trusted+ (bondLevel >= 4, 400+ pts): -25% combo cooldown (12s vs 16s) & +6 melee synergy spark (vs +4)!
 */
final class GearCombos {
	private GearCombos() {}

	record Kit(
		String key, String comboName, Set<String> items, int color,
		String particle, String dustRgb, String sound, float pitch,
		String[] comboLines, String[] banterLines
	) {}

	private static final List<Kit> KITS = List.of(
		new Kit("leo", "Aegis Thunder Lance",
			Set.of("leo_trident", "leo_spear", "leo_aegis"), 0xFFE066,
			"minecraft:electric_spark", "1.0,0.88,0.35", "minecraft:item.trident.thunder", 1.35f,
			new String[]{ "Hold the line — Aegis Lance!", "Together! Strike true!", "Shield to spear — FORWARD!", "For honour — LIGHTNING LANCE!" },
			new String[]{ "Good balance on that steel. Sneak and strike when you're ready — I'll back your thrust!", "Never thought I'd see someone wield my kit so cleanly. Ready for a combined charge whenever you are.", "Keep your guard high, friend — sneak-use with me beside you and we'll break their front line!" }),
		new Kit("celi", "Tidal Surge",
			Set.of("tide_breaker"), 0x48E8FF,
			"minecraft:splash", "0.28,0.90,1.0", "minecraft:entity.player.splash.high_speed", 1.15f,
			new String[]{ "Catch the wave — Tidal Surge!", "Wash 'em right off their feet!", "High tide's coming in — NOW!", "Splash zone! Together!" },
			new String[]{ "Ooh, you've got Tide Breaker out! Sneak-use when mobs crowd in and I'll ride the wave with you!", "That blade hums like the harbour at high tide — let's make a splash together!", "Careful not to get soaked... okay, maybe a little soaked. Sneak-use for our Tidal Surge!" }),
		new Kit("tul", "Broadside Frost Volley",
			Set.of("tul_blunderbuss", "tul_harpoon"), 0x7AD8FF,
			"minecraft:snowflake", "0.48,0.86,1.0", "minecraft:entity.generic.explode", 1.65f,
			new String[]{ "Fire the broadside! Freeze 'em solid!", "All hands — FROST VOLLEY!", "Harpoons and ice! Give 'em hell!", "Dead ahead — let 'em have it!" },
			new String[]{ "Ha! That's proper pirate iron in your hands. Sneak-use beside me and we'll give 'em a frozen broadside!", "Still smells like sea salt and black powder. Line 'em up and we'll blast 'em together!", "You handle the aim, captain — I'll pack the frost shot!" }),
		new Kit("apo", "Solar Judgment",
			Set.of("apo_mace_sword", "apo_mace_axe", "apo_mace_pickaxe", "apo_mace_shovel", "apo_mace_hoe", "apo_mace_trident", "apophiss_crown", "apo_true_crown", "apo_unbound_crown"), 0xFFB830,
			"minecraft:flame", "1.0,0.72,0.18", "minecraft:entity.blaze.shoot", 0.75f,
			new String[]{ "Kneel beneath the sun — Solar Judgment!", "Radiant wrath — TOGETHER!", "Burn away the dark!", "My crown, your hand — IGNITE!" },
			new String[]{ "A worthy bearer of solar gold. Sneak-use while I coil beside you to call down Solar Judgment.", "The heat answers you readily... impressive. Let us test it on our foes.", "Gold remembers its sovereign — and it honours your grip too." }),
		new Kit("demo", "Reaper's Decree",
			Set.of("demo_scythe"), 0xE84878,
			"minecraft:soul_fire_flame", "0.92,0.22,0.48", "minecraft:entity.wither.shoot", 1.25f,
			new String[]{ "The verdict is final — Reaper's Decree!", "Harvest time — together!", "No appeals! CLEAVE!", "By decree — FALL!" },
			new String[]{ "Ah, my scythe suits you remarkably well. Sneak-use beside me for a joint Reaper's Decree.", "Sharp edge, sharp judgment — let's deliver a proper verdict in battle.", "Keep it sweeping wide; I'll siphon their strength right back to us." }),
		new Kit("bloo", "Royal Bounce",
			Set.of("blob_cane"), 0x62E8FF,
			"minecraft:item_slime", "0.38,0.92,1.0", "minecraft:entity.slime.jump", 0.85f,
			new String[]{ "Boing! Royal Bounce — UP THEY GO!", "Bouncy castle protocol! NOW!", "Watch the ceiling — SLAM!", "Wobble-combo! Together!" },
			new String[]{ "Whoa, you brought the cane! Sneak-use with me around and we'll launch 'em straight into orbit!", "Careful, it's a tiny bit sticky... in the best possible way! Ready to bounce?", "Best cane in the Black Market! Let's do a Royal Bounce!" }),
		// 3.5o Wave 2: 8 more Life Engine signature gear combos!
		new Kit("cecil", "Arcane Starfall",
			Set.of("cecil_staff", "archmage_staff", "crescent_staff"), 0xB478FF,
			"minecraft:enchant", "0.72,0.46,1.0", "minecraft:block.amethyst_block.resonate", 1.25f,
			new String[]{ "Channel the weave — Arcane Starfall!", "Precision cast! Together!", "Stars align — RELEASE!", "Classic arcana, modern punch!" },
			new String[]{ "Ah, a proper staff! Sneak-use when foes close in and I'll weave an Arcane Starfall with you.", "Your grip on the focus is remarkably steady. Ready to cast in tandem?", "Mind the ley-lines — sneak-use beside me whenever you want some starry fireworks!" }),
		new Kit("kw", "Arc Overload",
			Set.of("staff_of_sparks", "killerwatt_tendrils"), 0x58E8FF,
			"minecraft:electric_spark", "0.35,0.92,1.0", "minecraft:entity.lightning_bolt.impact", 1.65f,
			new String[]{ "MAX VOLTAGE — ARC OVERLOAD!", "ZAP 'EM! TOGETHER!", "CRANK THE AMPS TO ELEVEN!", "HIGH VOLTAGE DELIVERY — NOW!" },
			new String[]{ "YEAH! Feel that static?! Sneak-use beside me and we'll fry the whole room with Arc Overload!", "Hair's standing on end already! Let's discharge some sparks together!", "Careful, that thing runs hot — sneak-use when you're ready to light 'em up!" }),
		new Kit("pearlq", "Radiant Pearl Nova",
			Set.of("oathblade", "pearl_bell", "royal_pearl", "deep_pearl"), 0xFFE8F4,
			"minecraft:end_rod", "1.0,0.88,0.95", "minecraft:block.amethyst_block.chime", 1.45f,
			new String[]{ "Shine bright — Radiant Pearl Nova!", "Grace and brilliance — NOW!", "Together, let our light shimmer!", "A royal flourish — STRIKE!" },
			new String[]{ "Such exquisite poise with that pearl relic! Sneak-use beside me for a Radiant Pearl Nova.", "It gleams wonderfully in your hands. Whenever you wish, let us dazzle our foes together.", "A true partner in splendour — sneak-use when ready!" }),
		new Kit("ashur", "Cinder Tempest",
			Set.of("skin_blaze_staff", "charm_cinder", "cinder_scale"), 0xFF7030,
			"minecraft:flame", "1.0,0.42,0.16", "minecraft:entity.blaze.shoot", 0.90f,
			new String[]{ "Stoke the coals — Cinder Tempest!", "Burn 'em to ash — TOGETHER!", "Feel the forge heat — IGNITE!", "Embers rising — NOW!" },
			new String[]{ "Heh, good heat on that piece. Sneak-use while I'm near and we'll whip up a Cinder Tempest.", "Smells like volcanic ash and trouble — my favorite combo. Ready to torch 'em?", "Keep the flame steady; sneak-use and I'll fan it into a firestorm!" }),
		new Kit("chef", "Flambé Skillet Slam",
			Set.of("skin_frying_pan", "chef_ladle"), 0xFFAA40,
			"minecraft:flame", "1.0,0.65,0.22", "minecraft:block.anvil.place", 1.55f,
			new String[]{ "ORDER UP — FLAMBÉ SLAM!", "SIZZLING HOT! COMING THROUGH!", "BAM! DINNER'S SERVED!", "EXTRA CRISPY — TOGETHER!" },
			new String[]{ "Now THAT'S proper cookware! Sneak-use in a fight and we'll serve 'em a Flambé Skillet Slam!", "Seasoned to perfection! Ready to turn up the heat in the kitchen?", "Never underestimate a heavy pan — sneak-use beside me for a sizzling combo!" }),
		new Kit("gem", "Chromatic Prism Burst",
			Set.of("prism_bow", "pixel_blade", "gem_prism", "starcaller_bow"), 0x70F0FF,
			"minecraft:end_rod", "0.45,0.94,1.0", "minecraft:block.note_block.bit", 1.55f,
			new String[]{ "(( >w< ))  *PRISM BURST CHIPTUNE!!*", "(( ^o^ ))  *8-BIT COMBO LASER!!*", "(( ★_★ ))  *RAINBOW OVERDRIVE!!*" },
			new String[]{ "(( ^v^ ))  *excited 8-bit arpeggio! Sneak-use for Chromatic Prism Burst!*", "(( o_o ))  *happy prism chime! Matched colours!!*" }),
		new Kit("lightbringer", "Dawnbreaker Beam",
			Set.of("light_bow", "starcaller_bow"), 0xFFE680,
			"minecraft:wax_on", "1.0,0.92,0.48", "minecraft:block.beacon.power_select", 1.55f,
			new String[]{ "Let dawn break — TOGETHER!", "Banish the shadows — DAWNBREAKER!", "Radiant arrow, radiant strike!", "No darkness endures our light!" },
			new String[]{ "The light answers your hand clearly. Sneak-use beside me to unleash a Dawnbreaker Beam.", "A beacon in dark times — let our rays converge when foes draw near." }),
		new Kit("bones", "Gravewell Reckoning",
			Set.of("gravewell_staff", "skin_bone", "sanguine_fang"), 0xD8D0C0,
			"minecraft:soul_fire_flame", "0.82,0.78,0.72", "minecraft:entity.skeleton.ambient", 0.75f,
			new String[]{ "Rattle 'em — Gravewell Reckoning!", "Bone-chilling combo — NOW!", "From the crypt — STRIKE!", "No rest for the wicked!" },
			new String[]{ "Ooh, nice rattle on that relic! Sneak-use with me nearby for a Gravewell Reckoning!", "Got a bone to pick with the monsters? Sneak-use and we'll settle the score!" })
	);

	static final class Track {
		int lastCombo = -20000;
		int lastSpark = -20000;
		int lastBanter = -20000;
		int heldTicks = 0;
	}

	private static final Map<String, Track> TRACK = new HashMap<>(); // "uuid|key" -> Track

	private static Track of(UUID p, String key) {
		return TRACK.computeIfAbsent(p + "|" + key, k -> new Track());
	}

	private static Kit matchItem(ItemStack st) {
		if (st == null || st.isEmpty()) return null;
		var cd = st.get(DataComponents.CUSTOM_DATA);
		if (cd == null) return null;
		String bm = cd.copyTag().getStringOr("bm", "");
		if (bm.isEmpty()) return null;
		for (Kit k : KITS) if (k.items.contains(bm)) return k;
		return null;
	}

	private static Life.S findFollower(List<Life.S> crew, ServerPlayer p, String key, double range) {
		for (Life.S st : crew) {
			if (key.equals(st.r.key) && st.f.isAlive() && st.f.level() == p.level() && st.f.distanceTo(p) <= range) return st;
		}
		return null;
	}

	static void init() {
		// Synchronized melee spark when swinging a follower's signature weapon with them nearby!
		AttackEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p)) return InteractionResult.PASS;
			Kit kit = matchItem(p.getMainHandItem());
			if (kit == null || !(target instanceof LivingEntity victim) || !validFoe(victim, p)) return InteractionResult.PASS;
			Life.S fol = findFollower(Life.crew(p), p, kit.key, 18);
			if (fol == null || fol.f.isOrderedToSit()) return InteractionResult.PASS;
			Track tr = of(p.getUUID(), kit.key);
			if (Life.now - tr.lastSpark >= 60) {
				tr.lastSpark = Life.now;
				boolean trusted = isTrusted(p, kit.key);
				float bonus = trusted ? 6.0f : 4.0f;
				victim.hurtServer((ServerLevel) level, level.damageSources().indirectMagic(p, p), bonus);
				Life.at(victim, "particle " + kit.particle + " ~ ~1.0 ~ 0.35 0.45 0.35 0.04 10");
				Life.at(victim, "particle minecraft:dust{color:[" + kit.dustRgb + "],scale:1.2} ~ ~1.0 ~ 0.25 0.3 0.25 0 8");
				fol.lookId = victim.getId(); fol.lookUntil = Life.now + 40;
				if (!Life.busy(fol)) Life.gesture(fol.f, "lunge", 12, victim.getId());
			}
			return InteractionResult.PASS;
		});

		// Sneak + Right-Click with signature weapon beside its follower -> Duo Combo Attack!
		UseItemCallback.EVENT.register((player, level, hand) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p)) return InteractionResult.PASS;
			if (!p.isShiftKeyDown()) return InteractionResult.PASS;
			Kit kit = matchItem(p.getMainHandItem());
			if (kit == null) return InteractionResult.PASS;
			Life.S fol = findFollower(Life.crew(p), p, kit.key, 24);
			if (fol == null || fol.f.isOrderedToSit()) return InteractionResult.PASS;
			Track tr = of(p.getUUID(), kit.key);
			int cd = isTrusted(p, kit.key) ? 240 : 320; // Trusted+ bond = -25% cooldown!
			if (Life.now - tr.lastCombo >= cd) {
				tr.lastCombo = Life.now;
				fireCombo(p, fol, kit);
			}
			return InteractionResult.PASS;
		});
	}

	static void tick(ServerPlayer p, Life.P pp, List<Life.S> crew, boolean fight) {
		Kit kit = matchItem(p.getMainHandItem());
		if (kit == null || fight) return;
		Life.S fol = findFollower(crew, p, kit.key, 14);
		if (fol == null || fol.scene != null || fol.f.isOrderedToSit()) return;
		Track tr = of(p.getUUID(), kit.key);
		tr.heldTicks += Life.RATE;
		if (tr.heldTicks >= 40 && Life.now - tr.lastBanter >= 12000) {
			tr.lastBanter = Life.now;
			tr.heldTicks = 0;
			String line = kit.banterLines[ThreadLocalRandom.current().nextInt(kit.banterLines.length)];
			fol.lookId = p.getId(); fol.lookUntil = Life.now + 100;
			if (!Life.busy(fol)) Life.gesture(fol.f, "cheer", 28, p.getId());
			Life.face(fol.f, fol.r, "happy", 80);
			Life.sayText(fol, line);
			Life.particles(fol.f, kit.particle, 8);
		}
	}

	private static boolean isTrusted(ServerPlayer p, String key) {
		Bonds.Memo m = Bonds.peek(p.getUUID(), key);
		return m != null && Roster.bondLevel(m.pts) >= 4;
	}

	private static void fireCombo(ServerPlayer p, Life.S fol, Kit kit) {
		ServerLevel sl = (ServerLevel) p.level();
		Vec3 dir = p.getLookAngle().multiply(1, 0, 1);
		if (dir.lengthSqr() < 0.01) dir = new Vec3(0, 0, 1);
		dir = dir.normalize();
		Vec3 origin = p.position().add(0, 1.0, 0);
		Vec3 center = origin.add(dir.scale(3.6));

		// Energy tether between player and follower
		Vec3 fPos = fol.f.position().add(0, 1.0, 0);
		for (int i = 0; i <= 10; i++) {
			double t = i / 10.0;
			double x = origin.x + (fPos.x - origin.x) * t;
			double y = origin.y + (fPos.y - origin.y) * t;
			double z = origin.z + (fPos.z - origin.z) * t;
			Life.at(p, String.format(Locale.ROOT, "particle minecraft:dust{color:[%s],scale:1.3} %.2f %.2f %.2f 0.04 0.04 0.04 0 1", kit.dustRgb, x, y, z));
		}

		// Burst visuals & sound
		Life.at(p, String.format(Locale.ROOT, "particle %s %.2f %.2f %.2f 1.5 0.6 1.5 0.08 28", kit.particle, center.x, center.y, center.z));
		Life.at(p, String.format(Locale.ROOT, "particle minecraft:dust{color:[%s],scale:1.6} %.2f %.2f %.2f 1.6 0.6 1.6 0.02 26", kit.dustRgb, center.x, center.y, center.z));
		Life.at(p, String.format(Locale.ROOT, "playsound %s player @a[distance=..24] %.2f %.2f %.2f 0.9 %.2f", kit.sound, center.x, center.y, center.z, kit.pitch));

		// Follower expression + shout + bond point
		String line = kit.comboLines[ThreadLocalRandom.current().nextInt(kit.comboLines.length)];
		fol.lookId = p.getId(); fol.lookUntil = Life.now + 50;
		if (!Life.busy(fol)) Life.gesture(fol.f, "lunge", 18, p.getId());
		Life.face(fol.f, fol.r, "happy", 50);
		Life.sayText(fol, line);
		Memory.gain(fol, 2);

		// Hit foes in strike zone + signature secondary effect per follower!
		List<LivingEntity> foes = sl.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(center, 7.5, 4.5, 7.5), e -> validFoe(e, p));
		float dmg = switch (kit.key) {
			case "apo", "kw", "lightbringer" -> 24f;
			case "leo", "tul", "demo", "ashur", "bones", "cecil" -> 22f;
			case "celi", "pearlq", "gem" -> 20f;
			default -> 18f;
		};
		for (LivingEntity foe : foes) {
			foe.hurtServer(sl, sl.damageSources().indirectMagic(p, p), dmg);
			switch (kit.key) {
				case "leo", "gem", "lightbringer" -> foe.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0));
				case "celi", "chef" -> { Vec3 kb = foe.position().subtract(origin).normalize().scale(0.85); foe.push(kb.x, 0.35, kb.z); if ("chef".equals(kit.key)) foe.igniteForSeconds(4); }
				case "tul"  -> foe.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 100, 2));
				case "apo", "ashur" -> foe.igniteForSeconds(5);
				case "demo", "bones" -> { p.heal(2.5f); fol.f.heal(4.0f); if ("bones".equals(kit.key)) foe.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 1)); }
				case "bloo" -> foe.push(0, 0.85, 0);
				case "kw"   -> foe.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1));
				case "pearlq" -> foe.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1));
				case "cecil" -> foe.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 25, 0));
			}
		}

		// Player buffs matching the kit
		switch (kit.key) {
			case "leo", "cecil" -> { p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 120, 1, true, false, true)); p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 160, 1, true, false, true)); }
			case "celi", "pearlq" -> { p.heal(6.0f); fol.f.heal(8.0f); p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1, true, false, true)); }
			case "tul", "gem" -> p.addEffect(new MobEffectInstance(MobEffects.SPEED, 120, 1, true, false, true));
			case "apo", "lightbringer" -> { p.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 140, 1, true, false, true)); if ("lightbringer".equals(kit.key)) p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 200, 0, true, false, false)); }
			case "demo", "bones" -> p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 1, true, false, true));
			case "bloo" -> { p.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 140, 1, true, false, true)); p.addEffect(new MobEffectInstance(MobEffects.SPEED, 140, 1, true, false, true)); }
			case "kw"   -> { p.addEffect(new MobEffectInstance(MobEffects.SPEED, 120, 1, true, false, true)); p.addEffect(new MobEffectInstance(MobEffects.HASTE, 120, 1, true, false, true)); }
			case "ashur" -> { p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200, 0, true, false, true)); p.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 120, 0, true, false, true)); }
			case "chef" -> { p.addEffect(new MobEffectInstance(MobEffects.SATURATION, 40, 0, true, false, true)); p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1, true, false, true)); }
		}

		p.sendOverlayMessage(Component.literal("✦ DUO COMBO: " + kit.comboName + "! ✦").withStyle(st -> st.withColor(kit.color).withBold(true)));
	}

	private static boolean validFoe(LivingEntity e, ServerPlayer owner) {
		if (e == null || !e.isAlive() || e == owner || e.isInvulnerable()) return false;
		if (e instanceof Player || Followers.isPackFollower(e)) return false;
		for (String t : e.entityTags()) if (t.equals("bm.npc") || t.equals("bm.named") || t.equals("bm.ffpet") || t.equals("bm.stalker")) return false;
		return true;
	}
}
