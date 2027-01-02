package net.blackmarket.companion.life;

import net.blackmarket.companion.body.Crew;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/**
 * 8.3a: ROLE-DIVERSIFIED TIER III CHOREOGRAPHED SUPPORT & DEFENSE ARTS!
 *
 * Gives followers distinct party identities beyond pure damage:
 *   HEALERS / RESTORATION:
 *     - allie        : Rainbow Prism Mend (6-color rainbow halo arc, party heal + cleanse + Regen II)
 *     - lightbringer : Solar Benediction Dome (radiant golden sanctuary ring, heavy party heal + cleanse + scorch undead)
 *     - chef         : Five-Star Banquet Toss (sizzling gourmet aroma wave, HP + Hunger/Saturation + Absorption)
 *     - ava / pearlq : Royal Tide Blessing (aquamarine pearl-mist healing wave + cleanse + Regen I)
 *     - dryad/sapling: Verdant Sanctuary Bloom (3-pulse cherry/emerald petal ring healing over 3s)
 *     - gem          : Inspiring Muse Chorus (prismatic ribbons restoring HP + Speed I + Haste II)
 *
 *   DEFENSE / TANKS / GUARDIANS:
 *     - vexis        : Kinetic Aegis Matrix (rotating cyan-gold hex shield dome, Resistance II + Absorption II + arrow/foe repulse!)
 *     - leo          : Royal Bulwark Phalanx (golden bastion slam, Resistance I + Absorption I + taunts regular hostiles onto Leo!)
 *     - keeper       : Covenant Ward (Mythical! Glowing lavender-gold bond tethers linking party for Resistance II + Absorption + mend!)
 *     - talus/bender/ferro : Tectonic / Steel Bastion (armored earth/steel barrier granting Resistance II + Absorption II + stagger!)
 *     - celi         : Soothing Reef Current (Hybrid: coral-aqua ring granting Resistance I + heal + Speed I)
 *     - galax        : Starlight Gravity Well (Legendary! Mini ringed nebula granting Resistance I + Slow Falling + gentle melee pushback)
 *
 * Strictly obeys Tier III unlock (Rarity Legendary/Mythical are innate Tier III), battle modes (Aggressive / Neutral / Passive),
 * and clean state teardown.
 */
final class SupportArts {
	private SupportArts() {}

	private static final Set<String> HEALERS = Set.of(
		"allie", "lightbringer", "chef", "ava", "pearlq", "dryad", "sapling", "gem"
	);
	private static final Set<String> DEFENDERS = Set.of(
		"vexis", "leo", "keeper", "talus", "bender", "ferro", "celi", "galax"
	);

	private static final DustParticleOptions[] RAINBOW = {
		new DustParticleOptions(0xFF4A6E, 1.35f),
		new DustParticleOptions(0xFFA038, 1.35f),
		new DustParticleOptions(0xFFE848, 1.35f),
		new DustParticleOptions(0x52E87A, 1.35f),
		new DustParticleOptions(0x4AD4FF, 1.35f),
		new DustParticleOptions(0xC068FF, 1.35f)
	};
	private static final DustParticleOptions GOLD   = new DustParticleOptions(0xFFE066, 1.40f);
	private static final DustParticleOptions AQUA   = new DustParticleOptions(0x5CE8F4, 1.35f);
	private static final DustParticleOptions CYAN   = new DustParticleOptions(0x42F4E0, 1.40f);
	private static final DustParticleOptions LEAF   = new DustParticleOptions(0x78E88A, 1.35f);
	private static final DustParticleOptions BLOOM  = new DustParticleOptions(0xFFB4DC, 1.30f);
	private static final DustParticleOptions LAV    = new DustParticleOptions(0xD4A4FF, 1.35f);
	private static final DustParticleOptions STONE  = new DustParticleOptions(0xC8B08A, 1.45f);
	private static final DustParticleOptions NEBULA = new DustParticleOptions(0xA478FF, 1.35f);

	private static final class Cast {
		final String key;
		final TamableAnimal caster;
		final Life.S st;
		final ServerPlayer owner;
		final ServerLevel lv;
		final int maxTicks;
		int tick;
		Vec3 center;
		Cast(String key, TamableAnimal caster, Life.S st, ServerPlayer owner, ServerLevel lv, int maxTicks) {
			this.key = key; this.caster = caster; this.st = st; this.owner = owner; this.lv = lv;
			this.maxTicks = maxTicks; this.center = owner.position();
		}
	}

	private static final Map<UUID, Cast> ACTIVE = new HashMap<>();
	private static final Map<UUID, Integer> COOLDOWN = new HashMap<>();

	static boolean isBusy(UUID id) { return ACTIVE.containsKey(id); }

	static void stopping() {
		ACTIVE.clear();
		COOLDOWN.clear();
	}

	static void tickAll() {
		for (UUID id : List.copyOf(ACTIVE.keySet())) {
			Cast c = ACTIVE.get(id);
			if (c == null) continue;
			if (!c.caster.isAlive() || c.caster.isRemoved() || c.owner.isRemoved() || c.caster.level() != c.lv || c.caster.isOrderedToSit()) {
				ACTIVE.remove(id);
				continue;
			}
			c.tick++;
			boolean done = switch (c.key) {
				case "allie" -> tickAllieMend(c);
				case "lightbringer" -> tickSolarDome(c);
				case "chef" -> tickChefBanquet(c);
				case "ava", "pearlq" -> tickRoyalTide(c);
				case "dryad", "sapling" -> tickVerdantBloom(c);
				case "gem" -> tickMuseChorus(c);
				case "vexis" -> tickVexisAegis(c);
				case "leo" -> tickLeoBulwark(c);
				case "keeper" -> tickKeeperWard(c);
				case "talus", "bender", "ferro" -> tickBastion(c);
				case "celi" -> tickCeliReef(c);
				case "galax" -> tickGalaxWell(c);
				default -> true;
			};
			if (done || c.tick >= c.maxTicks) ACTIVE.remove(id);
		}
	}

	/**
	 * Attempts to start a role-appropriate Tier III Healing or Defense choreography.
	 * Returns true if a Support/Defense choreography started (skipping an offensive art on this tick).
	 */
	static boolean tryStart(ServerPlayer p, Life.S st, ServerLevel lv) {
		String key = st.r.key;
		boolean isHeal = HEALERS.contains(key);
		boolean isDef  = DEFENDERS.contains(key);
		if (!isHeal && !isDef) return false;
		if (!HeroArts.isTier3(p, key)) return false;

		UUID id = st.f.getUUID();
		if (Life.now < COOLDOWN.getOrDefault(id, 0)) return false;
		if (st.f.distanceTo(p) > 20.0) return false;

		if (isHeal) {
			if (!partyNeedsHeal(p, lv)) return false;
			// In Neutral mode, allow healing if hurt in combat or missing >= 25% HP!
			COOLDOWN.put(id, Life.now + cooldownFor(key));
			int dur = switch (key) {
				case "dryad", "sapling" -> 60;
				case "allie", "lightbringer" -> 42;
				default -> 34;
			};
			ACTIVE.put(id, new Cast(key, st.f, st, p, lv, dur));
			Life.face(st.f, st.r, "happy", dur + 10);
			Life.gesture(st.f, "cheer", 24, p.getId());
			return true;
		}

		// Defense/Tank arts require active combat pressure (respecting Neutral/Aggressive!)
		List<LivingEntity> foes = HeroArts.eligibleFoes(p, st.f, lv, p.position(), 13.0);
		boolean playerPressured = p.getHealth() < p.getMaxHealth() * 0.85f || (p.tickCount - p.getLastHurtByMobTimestamp() <= 100);
		if (foes.isEmpty() || (!playerPressured && foes.size() < 2 && !key.equals("vexis") && !key.equals("keeper"))) return false;

		COOLDOWN.put(id, Life.now + cooldownFor(key));
		int dur = (key.equals("vexis") || key.equals("keeper")) ? 48 : 36;
		ACTIVE.put(id, new Cast(key, st.f, st, p, lv, dur));
		Life.face(st.f, st.r, "serious", dur + 10);
		Life.gesture(st.f, "cheer", 22, p.getId());
		return true;
	}

	private static int cooldownFor(String key) {
		return switch (key) {
			case "lightbringer", "keeper", "vexis" -> 520; // 26s
			case "allie", "chef", "leo", "talus" -> 460;   // 23s
			default -> 440;                                // 22s
		};
	}

	private static boolean partyNeedsHeal(ServerPlayer p, ServerLevel lv) {
		if (p.isAlive() && p.getHealth() < p.getMaxHealth() * 0.78f) return true;
		for (TamableAnimal f : Crew.mine(p, 16)) {
			if (f.isAlive() && f.level() == lv && f.getHealth() < f.getMaxHealth() * 0.74f) return true;
		}
		return false;
	}

	private static void cleanseMinor(LivingEntity e) {
		e.removeEffect(MobEffects.POISON);
		e.removeEffect(MobEffects.WITHER);
		e.removeEffect(MobEffects.WEAKNESS);
		e.removeEffect(MobEffects.SLOWNESS);
		e.removeEffect(MobEffects.MINING_FATIGUE);
	}

	private static void healParty(ServerPlayer p, ServerLevel lv, float playerHp, float folPct, int regenTicks, int regenAmp, boolean cleanse) {
		if (p.isAlive()) {
			if (cleanse) cleanseMinor(p);
			if (playerHp > 0) p.heal(playerHp);
			if (regenTicks > 0) p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, regenTicks, regenAmp, true, false, true));
			lv.sendParticles(ParticleTypes.HEART, p.getX(), p.getY() + 1.4, p.getZ(), 4, 0.4, 0.3, 0.4, 0.02);
		}
		for (TamableAnimal f : Crew.mine(p, 16)) {
			if (!f.isAlive() || f.level() != lv) continue;
			if (cleanse) cleanseMinor(f);
			if (folPct > 0) f.heal(f.getMaxHealth() * folPct);
			if (regenTicks > 0) f.addEffect(new MobEffectInstance(MobEffects.REGENERATION, regenTicks, regenAmp, true, false, true));
			lv.sendParticles(ParticleTypes.HEART, f.getX(), f.getY() + 1.1, f.getZ(), 3, 0.3, 0.3, 0.3, 0.02);
		}
	}

	private static void shieldParty(ServerPlayer p, ServerLevel lv, int resTicks, int resAmp, int absTicks, int absAmp) {
		if (p.isAlive()) {
			if (resTicks > 0) p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, resTicks, resAmp, true, false, true));
			if (absTicks > 0) p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, absTicks, absAmp, true, false, true));
		}
		for (TamableAnimal f : Crew.mine(p, 16)) {
			if (!f.isAlive() || f.level() != lv) continue;
			if (resTicks > 0) f.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, resTicks, resAmp, true, false, true));
		}
	}

	// ================================================================ HEALING CHOREOGRAPHIES
	private static boolean tickAllieMend(Cast c) {
		Vec3 at = c.owner.position();
		if (c.tick == 1) {
			HeroArts.maybeQuip(c.st, new String[] { "Rainbow Prism Mend — patch everybody up!", "Stay bright! Healing wave incoming!" }, 0.55);
			c.lv.playSound(null, BlockPos.containing(at), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.35f);
		}
		// Painting a vivid 6-band rainbow arch overhead!
		if (c.tick <= 24 && c.tick % 2 == 0) {
			double frac = c.tick / 24.0;
			double ang = frac * Math.PI;
			for (int band = 0; band < RAINBOW.length; band++) {
				double rad = 2.0 + band * 0.28;
				double x = at.x + Math.cos(ang) * rad;
				double y = at.y + 0.4 + Math.sin(ang) * rad;
				double z = at.z + Math.sin(ang * 0.5) * 0.6;
				c.lv.sendParticles(RAINBOW[band], x, y, z, 2, 0.06, 0.06, 0.06, 0);
			}
		}
		if (c.tick == 20) {
			healParty(c.owner, c.lv, 8.0f, 0.22f, 120, 1, true);
			c.lv.playSound(null, BlockPos.containing(at), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.9f, 1.25f);
			c.lv.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 1.2, at.z, 24, 1.1, 0.8, 1.1, 0.06);
		}
		return c.tick >= 36;
	}

	private static boolean tickSolarDome(Cast c) {
		Vec3 at = c.owner.position();
		if (c.tick == 1) {
			HeroArts.maybeQuip(c.st, new String[] { "Solar Benediction — stand inside the light.", "Be healed, and fear no shadow." }, 0.55);
			c.lv.playSound(null, BlockPos.containing(at), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.9f, 1.4f);
		}
		if (c.tick <= 30 && c.tick % 3 == 0) {
			double r = 1.5 + (c.tick / 30.0) * 5.0;
			for (int i = 0; i < 20; i++) {
				double a = i * Math.PI * 2.0 / 20.0 + c.tick * 0.08;
				c.lv.sendParticles(GOLD, at.x + Math.cos(a) * r, at.y + 0.35 + Math.sin(c.tick * 0.2) * 0.3, at.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
			}
		}
		if (c.tick == 18) {
			healParty(c.owner, c.lv, 10.0f, 0.25f, 140, 1, true);
			c.owner.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200, 0, true, false, true));
			c.lv.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 1.5, at.z, 34, 1.4, 1.0, 1.4, 0.08);
			// Gentle radiant sear against nearby regular hostiles
			for (LivingEntity foe : HeroArts.eligibleFoes(c.owner, c.caster, c.lv, at, 6.5)) {
				HeroArts.dealFairDamage(c.lv, c.owner, foe, 8.0f, 7.0f);
			}
		}
		return c.tick >= 38;
	}

	private static boolean tickChefBanquet(Cast c) {
		Vec3 at = c.owner.position();
		if (c.tick == 1) {
			HeroArts.maybeQuip(c.st, new String[] { "Order UP! Five-Star Banquet coming in hot!", "Eat up — nobody fights on an empty stomach!" }, 0.60);
			c.lv.playSound(null, BlockPos.containing(at), SoundEvents.CAMPFIRE_CRACKLE, SoundSource.PLAYERS, 1.0f, 1.2f);
		}
		if (c.tick % 4 == 0 && c.tick <= 24) {
			double a = c.tick * 0.55;
			c.lv.sendParticles(ParticleTypes.FLAME, c.caster.getX() + Math.cos(a) * 0.9, c.caster.getY() + 1.3, c.caster.getZ() + Math.sin(a) * 0.9, 2, 0.05, 0.05, 0.05, 0.02);
			c.lv.sendParticles(GOLD, at.x + Math.cos(-a) * 1.4, at.y + 1.1, at.z + Math.sin(-a) * 1.4, 2, 0.1, 0.1, 0.1, 0);
		}
		if (c.tick == 18) {
			healParty(c.owner, c.lv, 7.0f, 0.20f, 80, 0, false);
			c.owner.getFoodData().eat(6, 0.8f);
			c.owner.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 0, true, false, true));
			c.lv.playSound(null, BlockPos.containing(at), SoundEvents.GENERIC_EAT.value(), SoundSource.PLAYERS, 0.9f, 1.1f);
			c.lv.playSound(null, BlockPos.containing(at), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.45f, 1.55f);
		}
		return c.tick >= 30;
	}

	private static boolean tickRoyalTide(Cast c) {
		Vec3 at = c.owner.position();
		if (c.tick == 1) {
			HeroArts.maybeQuip(c.st, new String[] { "By the Royal Tide — be restored!", "Let the deep current wash your wounds away." }, 0.50);
			c.lv.playSound(null, BlockPos.containing(at), SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundSource.PLAYERS, 1.0f, 1.25f);
		}
		if (c.tick % 3 == 0 && c.tick <= 24) {
			double r = 1.2 + (c.tick / 24.0) * 4.2;
			for (int i = 0; i < 16; i++) {
				double a = i * Math.PI * 2.0 / 16.0;
				c.lv.sendParticles(AQUA, at.x + Math.cos(a) * r, at.y + 0.5, at.z + Math.sin(a) * r, 1, 0.04, 0.12, 0.04, 0);
			}
		}
		if (c.tick == 16) {
			healParty(c.owner, c.lv, 8.0f, 0.22f, 160, 0, true);
			c.lv.sendParticles(ParticleTypes.SPLASH, at.x, at.y + 1.1, at.z, 28, 1.0, 0.5, 1.0, 0.1);
			c.lv.playSound(null, BlockPos.containing(at), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.85f, 1.3f);
		}
		return c.tick >= 30;
	}

	private static boolean tickVerdantBloom(Cast c) {
		Vec3 at = c.owner.position();
		if (c.tick == 1) {
			c.center = at;
			HeroArts.maybeQuip(c.st, new String[] { "Take root and breathe — Verdant Sanctuary!", "Let the grove mend us." }, 0.50);
			c.lv.playSound(null, BlockPos.containing(at), SoundEvents.BONE_MEAL_USE, SoundSource.PLAYERS, 1.0f, 1.1f);
		}
		if (c.tick % 4 == 0) {
			for (int i = 0; i < 14; i++) {
				double a = i * Math.PI * 2.0 / 14.0 + c.tick * 0.05;
				c.lv.sendParticles(i % 2 == 0 ? LEAF : BLOOM, at.x + Math.cos(a) * 3.4, at.y + 0.3, at.z + Math.sin(a) * 3.4, 1, 0.05, 0.18, 0.05, 0);
			}
		}
		// 3 gentle healing pulses over 3 seconds!
		if (c.tick == 14 || c.tick == 34 || c.tick == 54) {
			healParty(c.owner, c.lv, 3.0f, 0.08f, 60, 0, c.tick == 14);
			c.lv.sendParticles(ParticleTypes.HAPPY_VILLAGER, at.x, at.y + 1.0, at.z, 10, 1.0, 0.6, 1.0, 0.02);
		}
		return c.tick >= 58;
	}

	private static boolean tickMuseChorus(Cast c) {
		Vec3 at = c.owner.position();
		if (c.tick == 1) {
			HeroArts.maybeQuip(c.st, new String[] { "A burst of inspiration! Keep moving!", "Colors up — let's create a comeback!" }, 0.50);
			c.lv.playSound(null, BlockPos.containing(at), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 1.0f, 1.4f);
		}
		if (c.tick % 2 == 0 && c.tick <= 24) {
			double a = c.tick * 0.45;
			DustParticleOptions col = RAINBOW[(c.tick / 2) % RAINBOW.length];
			c.lv.sendParticles(col, at.x + Math.cos(a) * 1.8, at.y + 0.4 + (c.tick * 0.07), at.z + Math.sin(a) * 1.8, 3, 0.1, 0.1, 0.1, 0);
		}
		if (c.tick == 18) {
			healParty(c.owner, c.lv, 6.0f, 0.18f, 120, 0, false);
			c.owner.addEffect(new MobEffectInstance(MobEffects.SPEED, 160, 0, true, false, true));
			c.owner.addEffect(new MobEffectInstance(MobEffects.HASTE, 160, 1, true, false, true));
			c.lv.playSound(null, BlockPos.containing(at), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 1.0f, 1.8f);
		}
		return c.tick >= 30;
	}

	// ================================================================ DEFENSE / TANK CHOREOGRAPHIES
	private static boolean tickVexisAegis(Cast c) {
		Vec3 at = c.owner.position();
		if (c.tick == 1) {
			HeroArts.maybeQuip(c.st, new String[] { "Deploying Kinetic Aegis Matrix! Hold formation!", "Shields at maximum — nothing breaches this perimeter!" }, 0.60);
			c.lv.playSound(null, BlockPos.containing(at), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.9f, 1.45f);
		}
		// Rotating holographic cyan-gold hexagonal shield ring around the player!
		if (c.tick % 2 == 0 && c.tick <= 42) {
			double rot = c.tick * 0.09;
			for (int corner = 0; corner < 6; corner++) {
				double a0 = rot + corner * (Math.PI / 3.0);
				double a1 = rot + (corner + 1) * (Math.PI / 3.0);
				for (int step = 0; step < 3; step++) {
					double t = step / 3.0;
					double x = at.x + (Math.cos(a0) * (1 - t) + Math.cos(a1) * t) * 2.8;
					double z = at.z + (Math.sin(a0) * (1 - t) + Math.sin(a1) * t) * 2.8;
					c.lv.sendParticles(step == 0 ? GOLD : CYAN, x, at.y + 0.9 + Math.sin(c.tick * 0.25 + corner) * 0.25, z, 1, 0, 0, 0, 0);
				}
			}
		}
		if (c.tick == 10) {
			shieldParty(c.owner, c.lv, 140, 1, 200, 1); // Resistance II (7s) + Absorption II (10s)!
			c.lv.playSound(null, BlockPos.containing(at), SoundEvents.SHIELD_BLOCK.value(), SoundSource.PLAYERS, 1.0f, 1.35f);
			// Kinetic repulse ring: knock regular hostiles & incoming projectiles away from the player!
			for (LivingEntity foe : HeroArts.eligibleFoes(c.owner, c.caster, c.lv, at, 6.0)) {
				if (!HeroArts.isBoss(foe)) {
					Vec3 push = foe.position().subtract(at).multiply(1, 0, 1);
					push = push.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : push.normalize();
					foe.setDeltaMovement(push.x * 1.05, 0.34, push.z * 1.05);
				}
				HeroArts.dealFairDamage(c.lv, c.owner, foe, 6.0f, 5.0f);
			}
			for (Projectile pr : c.lv.getEntitiesOfClass(Projectile.class, c.owner.getBoundingBox().inflate(4.5), pr -> pr.getOwner() != c.owner)) {
				pr.setDeltaMovement(pr.getDeltaMovement().scale(-1.2));
			}
		}
		return c.tick >= 44;
	}

	private static boolean tickLeoBulwark(Cast c) {
		Vec3 at = c.caster.position();
		if (c.tick == 1) {
			HeroArts.maybeQuip(c.st, new String[] { "Royal Bulwark! Eyes on ME, monsters!", "Behind me — I'll hold the line!" }, 0.60);
			c.lv.playSound(null, BlockPos.containing(at), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.55f, 1.25f);
		}
		if (c.tick == 12) {
			shieldParty(c.owner, c.lv, 180, 0, 200, 0); // Resistance I + Absorption I (9-10s)
			c.caster.heal(c.caster.getMaxHealth() * 0.18f);
			for (int i = 0; i < 24; i++) {
				double a = i * Math.PI * 2.0 / 24.0;
				c.lv.sendParticles(GOLD, at.x + Math.cos(a) * 3.8, at.y + 0.35, at.z + Math.sin(a) * 3.8, 1, 0, 0.15, 0, 0);
			}
			// Taunt nearby regular hostiles onto Leo!
			for (LivingEntity foe : HeroArts.eligibleFoes(c.owner, c.caster, c.lv, at, 10.0)) {
				if (foe instanceof Mob m && !HeroArts.isBoss(m)) {
					m.setTarget(c.caster);
					m.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0));
				}
			}
		}
		return c.tick >= 32;
	}

	private static boolean tickKeeperWard(Cast c) {
		Vec3 from = c.caster.position().add(0, 1.3, 0);
		if (c.tick == 1) {
			HeroArts.maybeQuip(c.st, new String[] { "By every bond we carry — Covenant Ward!", "Together, none of us fall." }, 0.60);
			c.lv.playSound(null, BlockPos.containing(from), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 0.9f, 1.35f);
		}
		// Draw luminous lavender-gold bond tethers from the Keeper to the player & all active followers!
		if (c.tick % 3 == 0 && c.tick <= 38) {
			List<LivingEntity> allies = new ArrayList<>();
			allies.add(c.owner);
			allies.addAll(Crew.mine(c.owner, 16));
			for (LivingEntity ally : allies) {
				if (ally == c.caster || !ally.isAlive()) continue;
				Vec3 to = ally.position().add(0, 1.0, 0);
				for (int s = 1; s <= 7; s++) {
					Vec3 pt = from.lerp(to, s / 8.0);
					c.lv.sendParticles(s % 2 == 0 ? GOLD : LAV, pt.x, pt.y, pt.z, 1, 0.03, 0.03, 0.03, 0);
				}
			}
		}
		if (c.tick == 14) {
			shieldParty(c.owner, c.lv, 160, 1, 200, 0); // Resistance II (8s) + Absorption I (10s)
			healParty(c.owner, c.lv, 5.0f, 0.14f, 0, 0, true);
			c.lv.sendParticles(ParticleTypes.END_ROD, c.owner.getX(), c.owner.getY() + 1.2, c.owner.getZ(), 20, 0.8, 0.7, 0.8, 0.05);
		}
		return c.tick >= 42;
	}

	private static boolean tickBastion(Cast c) {
		Vec3 at = c.caster.position();
		if (c.tick == 1) {
			HeroArts.maybeQuip(c.st, new String[] { "Bastion up — brace for impact!", "Ironclad perimeter locked!" }, 0.55);
			c.lv.playSound(null, BlockPos.containing(at), SoundEvents.IRON_GOLEM_REPAIR, SoundSource.PLAYERS, 0.9f, 0.85f);
		}
		if (c.tick == 12) {
			shieldParty(c.owner, c.lv, 140, 1, 200, 1); // Resistance II + Absorption II!
			for (int i = 0; i < 20; i++) {
				double a = i * Math.PI * 2.0 / 20.0;
				c.lv.sendParticles(STONE, at.x + Math.cos(a) * 3.5, at.y + 0.4, at.z + Math.sin(a) * 3.5, 2, 0.1, 0.25, 0.1, 0);
			}
			for (LivingEntity foe : HeroArts.eligibleFoes(c.owner, c.caster, c.lv, at, 6.5)) {
				if (!HeroArts.isBoss(foe)) foe.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 2));
				HeroArts.dealFairDamage(c.lv, c.owner, foe, 8.5f, 7.0f);
			}
		}
		return c.tick >= 30;
	}

	private static boolean tickCeliReef(Cast c) {
		Vec3 at = c.owner.position();
		if (c.tick == 1) {
			HeroArts.maybeQuip(c.st, new String[] { "Soothing Reef Current — catch your breath!", "Tidal guard up!" }, 0.50);
			c.lv.playSound(null, BlockPos.containing(at), SoundEvents.PLAYER_SPLASH, SoundSource.PLAYERS, 0.8f, 1.3f);
		}
		if (c.tick % 3 == 0 && c.tick <= 24) {
			double a = c.tick * 0.4;
			c.lv.sendParticles(AQUA, at.x + Math.cos(a) * 2.0, at.y + 0.9, at.z + Math.sin(a) * 2.0, 2, 0.1, 0.1, 0.1, 0);
			c.lv.sendParticles(BLOOM, at.x - Math.cos(a) * 2.0, at.y + 0.9, at.z - Math.sin(a) * 2.0, 2, 0.1, 0.1, 0.1, 0);
		}
		if (c.tick == 14) {
			shieldParty(c.owner, c.lv, 160, 0, 0, 0);
			healParty(c.owner, c.lv, 5.0f, 0.14f, 80, 0, false);
			c.owner.addEffect(new MobEffectInstance(MobEffects.SPEED, 160, 0, true, false, true));
		}
		return c.tick >= 28;
	}

	private static boolean tickGalaxWell(Cast c) {
		Vec3 at = c.owner.position();
		if (c.tick == 1) {
			HeroArts.maybeQuip(c.st, new String[] { "Starlight Gravity Well — orbit clear!", "Zero-G defense ring online!" }, 0.55);
			c.lv.playSound(null, BlockPos.containing(at), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, 1.5f);
		}
		if (c.tick % 2 == 0 && c.tick <= 30) {
			double a = c.tick * 0.35;
			for (int k = 0; k < 4; k++) {
				double ang = a + k * (Math.PI * 0.5);
				c.lv.sendParticles(k % 2 == 0 ? NEBULA : CYAN, at.x + Math.cos(ang) * 2.6, at.y + 1.0 + Math.sin(ang) * 0.4, at.z + Math.sin(ang) * 2.6, 1, 0, 0, 0, 0);
			}
		}
		if (c.tick == 14) {
			shieldParty(c.owner, c.lv, 160, 0, 160, 0);
			c.owner.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 120, 0, true, false, true));
			for (LivingEntity foe : HeroArts.eligibleFoes(c.owner, c.caster, c.lv, at, 6.0)) {
				if (!HeroArts.isBoss(foe)) {
					Vec3 out = foe.position().subtract(at).multiply(1, 0, 1).normalize();
					foe.setDeltaMovement(out.x * 0.85, 0.45, out.z * 0.85);
				}
			}
		}
		return c.tick >= 32;
	}
}
