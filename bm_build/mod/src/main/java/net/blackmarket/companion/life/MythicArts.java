package net.blackmarket.companion.life;

import net.blackmarket.companion.Rarity;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/**
 * 8.3c: DRAMATIC TIER IV (LEGENDARY) & TIER V (MYTHICAL) ULTIMATE ARTS!
 *
 * Immediately unlocked for all elevated followers (zero Queen Ava grind needed) with cinematic multi-phase
 * windups, shockwave rings, beams, meteors, impact flashes, and sound design — strictly respecting
 * Aggressive / Neutral / Passive battle modes AND boss-fair damage caps + Duel Apex Countermeasures!
 *
 * ★ TIER IV LEGENDARY ULTIMATES:
 *   - rex          : Apex Kaiju Atomic Roar (crimson-orange atomic breath beam + shockwave rings)
 *   - talus        : Continental Rift Shatter (3 radiating tectonic fissures + earth-gold columns)
 *   - trivyrn      : Tempest Sky-Dive (emerald-cyan cyclone ascent + lightning-wind dive detonation)
 *   - fract        : Prismatic Refracted Beam (6-color prism lattice firing focused rays at up to 5 foes)
 *   - galax        : Supernova Singularity (swirling violet-cyan gravity core pull + starry supernova!)
 *   - gem          : Prismatic Creation Nova (rainbow burst damaging foes + healing & hasting allies)
 *   - lightbringer : Dawnbreaker Judgment Pillar (towering golden sky-pillar searing dark foes + blessing allies)
 *   (Cerulean Maw already has Spectral Broadside Volley & Maelstrom Wake in CeruleanMaw.java)
 *
 * ✦ TIER V MYTHICAL ULTIMATES:
 *   - apo          : Serpent Eclipse Devour (crimson-violet serpent coils constricting & slamming inward)
 *   - omega        : Oblivion Soul-Storm (6 orbiting spectral soul-orbs launching a 6-shot phantom barrage)
 *   - sovereign    : Undercrown Crimson Execution (rotating crimson crown halo + 4 dread-flame X-slashes!)
 *   - vexis        : Armada Orbital Barrage (emerald-gold target lock + 4 orbital Vorn plasma beams from sky)
 *   - chaos        : Reality Shatter Cascade (3 staggered magenta-cyan chaotic fracture detonations!)
 *   - ratking      : Black Market Golden Vault-Drop (glittering gold-emerald treasure shockwave slam!)
 *   - keeper       : Eternal Covenant Halo (sacred lavender-gold covenant mandala: massive heal/shield + shockwave!)
 *   - gdoodle      : Golden Honk Cataclysm (24-karat sparkle charge + SUPREME GOLDEN HONK sonic wave!)
 *   - shadow       : Abyssal Shadow Collapse (expanding dark-crimson ink vortex + void fangs)
 *   - vornsuit     : Overdrive Ion Orbital (locked plasma spire + neon-emerald shockwave)
 *   (World's End already has Chrono Eclipse in WorldEnd.java; Lyra has Starfall Shower + Constellation Mend in StarMage.java)
 */
final class MythicArts {
	private MythicArts() {}

	private static final DustParticleOptions CRIMSON = new DustParticleOptions(0xFF2848, 1.65f);
	private static final DustParticleOptions FLAME   = new DustParticleOptions(0xFF7A18, 1.60f);
	private static final DustParticleOptions GOLD    = new DustParticleOptions(0xFFE464, 1.60f);
	private static final DustParticleOptions EARTH   = new DustParticleOptions(0xC89858, 1.65f);
	private static final DustParticleOptions CYAN    = new DustParticleOptions(0x46F0FF, 1.60f);
	private static final DustParticleOptions EMERALD = new DustParticleOptions(0x58FF82, 1.60f);
	private static final DustParticleOptions VIOLET  = new DustParticleOptions(0xB858FF, 1.65f);
	private static final DustParticleOptions MAGENTA = new DustParticleOptions(0xFF42DC, 1.65f);
	private static final DustParticleOptions WHITE   = new DustParticleOptions(0xFFFCE8, 1.55f);
	private static final DustParticleOptions[] PRISM = {
		new DustParticleOptions(0xFF4268, 1.45f), new DustParticleOptions(0xFF9832, 1.45f),
		new DustParticleOptions(0xFFE848, 1.45f), new DustParticleOptions(0x52F084, 1.45f),
		new DustParticleOptions(0x48D8FF, 1.45f), new DustParticleOptions(0xC868FF, 1.45f),
	};

	private static final class Cast {
		final String key;
		final TamableAnimal caster;
		final Life.S st; // may be null for native Mythicals (chaos / shadow / vornsuit)
		final ServerPlayer owner;
		final ServerLevel lv;
		final UUID targetId;
		final Vec3 origin;
		Vec3 aimPos;
		final int maxTicks;
		int tick;
		Cast(String key, TamableAnimal caster, Life.S st, ServerPlayer owner, ServerLevel lv, LivingEntity tgt, int maxTicks) {
			this.key = key; this.caster = caster; this.st = st; this.owner = owner; this.lv = lv;
			this.targetId = tgt.getUUID(); this.origin = caster.position(); this.aimPos = tgt.position();
			this.maxTicks = maxTicks;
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
			LivingEntity tgt = resolve(c);
			if (tgt != null) c.aimPos = tgt.position();
			c.tick++;
			boolean done = switch (c.key) {
				case "rex"          -> tickRexAtomicRoar(c, tgt);
				case "talus"        -> tickTalusRift(c);
				case "trivyrn"      -> tickTrivyrnDive(c, tgt);
				case "fract"        -> tickFractPrism(c);
				case "galax"        -> tickGalaxSupernova(c);
				case "gem"          -> tickGemNova(c);
				case "lightbringer" -> tickLightbringerPillar(c);
				case "apo"          -> tickApoEclipse(c);
				case "omega"        -> tickOmegaStorm(c);
				case "sovereign"    -> tickSovereignExec(c);
				case "vexis"        -> tickVexisOrbital(c);
				case "chaos"        -> tickChaosCascade(c);
				case "ratking"      -> tickRatKingVault(c);
				case "keeper"       -> tickKeeperMandala(c);
				case "gdoodle"      -> tickGoldenHonk(c);
				case "shadow"       -> tickShadowCollapse(c);
				case "vornsuit"     -> tickVornOrbital(c);
				default -> true;
			};
			if (done || c.tick >= c.maxTicks) ACTIVE.remove(id);
		}
	}

	/** Ticks Mythical ultimates for native followers not in Life.STATES (ChaosGem, OwnShadow, OwnElite). */
	static void tickNativeElevated(ServerPlayer p, ServerLevel lv) {
		if (Life.now % 20 != 11) return;
		for (TamableAnimal f : Crew.mine(p, 32)) {
			if (!f.isAlive() || f.level() != lv || f.isOrderedToSit() || f.isPassenger()) continue;
			if (Life.STATES.containsKey(f)) continue;
			Crew.Info info = Crew.info(f);
			if (info == null) continue;
			String k = info.key();
			if (!k.equals("chaos") && !k.equals("shadow") && !k.equals("vornsuit")) continue;
			tryStart(p, f, null, k, lv);
		}
	}

	static boolean tryStart(ServerPlayer p, Life.S st, ServerLevel lv) {
		if (st == null || !Rarity.isElevated(st.r.key)) return false;
		return tryStart(p, st.f, st, st.r.key, lv);
	}

	private static boolean tryStart(ServerPlayer p, TamableAnimal f, Life.S st, String key, ServerLevel lv) {
		if (key.equals("worldsend") || key.equals("maw") || key.equals("starmage") || key.equals("pipshark") || key.equals("chubby") || key.equals("creeper")) return false; // have bespoke ultimates
		UUID id = f.getUUID();
		if (ACTIVE.containsKey(id) || Life.now < COOLDOWN.getOrDefault(id, 0)) return false;
		if (HeroArts.battleMode(lv.getServer(), p, f) == 2) return false;
		List<LivingEntity> foes = HeroArts.eligibleFoes(p, f, lv, f.position(), 22.0);
		if (foes.isEmpty()) return false;
		LivingEntity primary = HeroArts.pickBestTarget(foes, f);
		if (primary == null) return false;

		boolean myth = Rarity.isMythical(key);
		// Dramatic cooldown: 20s for Mythicals (Tier V), 23s for Legendaries (Tier IV)
		COOLDOWN.put(id, Life.now + (myth ? 400 : 460));
		int dur = switch (key) {
			case "rex", "omega", "vexis", "chaos" -> 48;
			case "trivyrn", "galax", "sovereign", "apo" -> 44;
			default -> 38;
		};
		Cast c = new Cast(key, f, st, p, lv, primary, dur);
		ACTIVE.put(id, c);
		if (st != null) {
			float yaw = (float) Math.toDegrees(Math.atan2(-(primary.getX() - f.getX()), primary.getZ() - f.getZ()));
			HeroArts.faceAndHold(st, yaw, dur, primary.getId());
			Life.face(f, st.r, "serious", dur);
		}
		// Dramatic universal charge chime (distinct resonance for Mythical vs Legendary!)
		lv.playSound(null, f.blockPosition(), myth ? SoundEvents.BEACON_ACTIVATE : SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 0.85f, myth ? 1.35f : 1.1f);
		ring(lv, f.position().add(0, 1.0, 0), 1.8, 16, myth ? VIOLET : GOLD, WHITE);
		return true;
	}

	private static LivingEntity resolve(Cast c) {
		var e = c.lv.getEntity(c.targetId);
		return e instanceof LivingEntity le && le.isAlive() ? le : null;
	}

	private static void ring(ServerLevel lv, Vec3 c, double r, int n, DustParticleOptions d1, DustParticleOptions d2) {
		for (int i = 0; i < n; i++) {
			double a = i * Math.PI * 2.0 / n;
			lv.sendParticles(i % 2 == 0 ? d1 : d2, c.x + Math.cos(a) * r, c.y, c.z + Math.sin(a) * r, 1, 0.04, 0.04, 0.04, 0);
		}
	}

	private static void beam(ServerLevel lv, Vec3 from, Vec3 to, DustParticleOptions d1, DustParticleOptions d2) {
		int steps = Math.min(28, Math.max(8, (int) (from.distanceTo(to) * 2.0)));
		for (int i = 0; i <= steps; i++) {
			Vec3 pt = from.lerp(to, i / (double) steps);
			lv.sendParticles(i % 2 == 0 ? d1 : d2, pt.x, pt.y, pt.z, 1, 0.08, 0.08, 0.08, 0);
		}
	}

	private static List<LivingEntity> foesAround(Cast c, Vec3 at, double r) {
		return HeroArts.eligibleFoes(c.owner, c.caster, c.lv, at, r);
	}

	// ================================================================ ★ TIER IV LEGENDARY ULTIMATES
	private static boolean tickRexAtomicRoar(Cast c, LivingEntity tgt) {
		Vec3 mouth = c.caster.position().add(0, 1.5, 0);
		if (c.tick <= 14) {
			double r = 2.4 * (1.0 - c.tick / 16.0) + 0.4;
			ring(c.lv, mouth, r, 14, CRIMSON, FLAME);
			if (c.tick == 1) c.lv.playSound(null, c.caster.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 0.85f, 0.72f);
			return false;
		}
		if (c.tick >= 16 && c.tick <= 40 && c.tick % 4 == 0) {
			Vec3 dir = c.aimPos.add(0, 0.8, 0).subtract(mouth).normalize();
			Vec3 end = mouth.add(dir.scale(14.0));
			beam(c.lv, mouth, end, CRIMSON, FLAME);
			c.lv.sendParticles(ParticleTypes.FLAME, end.x, end.y, end.z, 10, 0.6, 0.4, 0.6, 0.08);
			if (c.tick == 16) c.lv.playSound(null, c.caster.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.75f, 0.82f);
			for (LivingEntity foe : foesAround(c, mouth.lerp(end, 0.5), 8.5)) {
				if (foe.getBoundingBox().inflate(1.6).clip(mouth, end).isPresent()) {
					HeroArts.dealFairDamage(c.lv, c.owner, foe, 9.5f, 7.5f);
					foe.igniteForSeconds(4);
				}
			}
		}
		return c.tick >= 44;
	}

	private static boolean tickTalusRift(Cast c) {
		if (c.tick < 14) {
			ring(c.lv, c.caster.position().add(0, 0.4, 0), 1.5 + c.tick * 0.14, 14, EARTH, GOLD);
			return false;
		}
		if (c.tick == 14) {
			c.lv.playSound(null, c.caster.blockPosition(), SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundSource.PLAYERS, 0.95f, 0.65f);
			HeroArts.impactFrame(c.lv, c.caster.position().add(0, 0.6, 0), 0xFFD8A860, EARTH, GOLD, 22);
			Vec3 dir = c.aimPos.subtract(c.caster.position()).multiply(1, 0, 1);
			double baseAng = dir.lengthSqr() > 0.01 ? Math.atan2(dir.z, dir.x) : Math.toRadians(c.caster.getYRot() + 90);
			for (int branch = -1; branch <= 1; branch++) {
				double ang = baseAng + branch * 0.42;
				for (int step = 1; step <= 6; step++) {
					final int s = step;
					final Vec3 pt = c.caster.position().add(Math.cos(ang) * step * 2.1, 0.2, Math.sin(ang) * step * 2.1);
					Duo.later(s * 2, () -> {
						c.lv.sendParticles(EARTH, pt.x, pt.y + 0.6, pt.z, 10, 0.35, 0.8, 0.35, 0.04);
						c.lv.sendParticles(GOLD, pt.x, pt.y + 1.0, pt.z, 5, 0.25, 0.6, 0.25, 0.02);
						for (LivingEntity foe : foesAround(c, pt, 2.5)) {
							HeroArts.dealFairDamage(c.lv, c.owner, foe, 16.0f, 11.0f);
							if (!HeroArts.isBoss(foe)) { foe.setDeltaMovement(0, 0.55, 0); foe.syncVelocity = true; }
							HeroArts.safeDebuff(foe, MobEffects.SLOWNESS, 60, 1);
						}
					});
				}
			}
			// Grant nearby owner & allies stony fortitude
			c.owner.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 120, 0, true, false, true));
		}
		return c.tick >= 32;
	}

	private static boolean tickTrivyrnDive(Cast c, LivingEntity tgt) {
		if (c.tick <= 14) {
			ring(c.lv, c.caster.position().add(0, 0.8 + c.tick * 0.12, 0), 2.0, 14, EMERALD, CYAN);
			c.lv.sendParticles(ParticleTypes.GUST, c.caster.getX(), c.caster.getY() + 0.5, c.caster.getZ(), 1, 0.3, 0.2, 0.3, 0.02);
			return false;
		}
		if (c.tick == 16) {
			Vec3 hit = tgt != null ? tgt.position() : c.aimPos;
			c.lv.playSound(null, BlockPos.containing(hit), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.85f, 1.35f);
			c.lv.playSound(null, BlockPos.containing(hit), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.7f, 1.25f);
			HeroArts.impactFrame(c.lv, hit.add(0, 1.0, 0), 0xFF66FFE0, EMERALD, CYAN, 26);
			for (int k = 1; k <= 3; k++) {
				final int rk = k;
				Duo.later(k * 3, () -> {
					ring(c.lv, hit.add(0, 0.5 + rk * 0.6, 0), 1.8 + rk * 1.4, 20, CYAN, EMERALD);
					for (LivingEntity foe : foesAround(c, hit, 5.5)) {
						HeroArts.dealFairDamage(c.lv, c.owner, foe, 9.0f, 7.0f);
						if (!HeroArts.isBoss(foe)) {
							Vec3 push = foe.position().subtract(hit).multiply(1, 0, 1);
							if (push.lengthSqr() > 0.01) { push = push.normalize().scale(0.65); foe.setDeltaMovement(push.x, 0.45, push.z); foe.syncVelocity = true; }
						}
					}
				});
			}
		}
		return c.tick >= 36;
	}

	private static boolean tickFractPrism(Cast c) {
		Vec3 core = c.caster.position().add(0, 1.6, 0);
		if (c.tick < 12) {
			ring(c.lv, core, 1.5, 12, PRISM[c.tick % PRISM.length], WHITE);
			return false;
		}
		if (c.tick == 12 || c.tick == 22) {
			List<LivingEntity> foes = foesAround(c, core, 18.0);
			c.lv.playSound(null, c.caster.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.9f, c.tick == 12 ? 1.3f : 1.55f);
			int lim = Math.min(5, foes.size());
			for (int i = 0; i < lim; i++) {
				LivingEntity foe = foes.get(i);
				beam(c.lv, core, foe.position().add(0, foe.getBbHeight() * 0.5, 0), PRISM[i % PRISM.length], WHITE);
				HeroArts.dealFairDamage(c.lv, c.owner, foe, 13.5f, 9.5f);
				HeroArts.safeDebuff(foe, MobEffects.GLOWING, 100, 0);
			}
		}
		return c.tick >= 34;
	}

	private static boolean tickGalaxSupernova(Cast c) {
		Vec3 star = c.aimPos.add(0, 2.2, 0);
		if (c.tick < 20) {
			double r = 3.8 * (1.0 - c.tick / 22.0) + 0.4;
			ring(c.lv, star, r, 16, VIOLET, CYAN);
			if (c.tick % 4 == 0) {
				for (LivingEntity foe : foesAround(c, c.aimPos, 7.5)) {
					if (!HeroArts.isBoss(foe)) {
						Vec3 pull = c.aimPos.subtract(foe.position()).multiply(1, 0, 1);
						if (pull.lengthSqr() > 0.3) { pull = pull.normalize().scale(0.32); foe.setDeltaMovement(pull.x, 0.12, pull.z); foe.syncVelocity = true; }
					}
				}
			}
			return false;
		}
		if (c.tick == 20) {
			c.lv.playSound(null, BlockPos.containing(star), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.85f, 1.25f);
			c.lv.playSound(null, BlockPos.containing(star), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, 1.5f);
			HeroArts.impactFrame(c.lv, star, 0xFFB888FF, VIOLET, CYAN, 30);
			c.lv.sendParticles(ParticleTypes.END_ROD, star.x, star.y, star.z, 36, 1.6, 1.2, 1.6, 0.14);
			for (LivingEntity foe : foesAround(c, c.aimPos, 7.0)) {
				HeroArts.dealFairDamage(c.lv, c.owner, foe, 22.0f, 13.0f);
				HeroArts.safeDebuff(foe, MobEffects.SLOWNESS, 70, 1);
			}
		}
		return c.tick >= 36;
	}

	private static boolean tickGemNova(Cast c) {
		Vec3 at = c.caster.position().add(0, 1.2, 0);
		if (c.tick < 12) {
			ring(c.lv, at, 1.2 + c.tick * 0.18, 18, PRISM[c.tick % PRISM.length], GOLD);
			return false;
		}
		if (c.tick == 12) {
			c.lv.playSound(null, c.caster.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.45f);
			HeroArts.impactFrame(c.lv, at, 0xFFFFE8A0, PRISM[0], PRISM[4], 28);
			for (int i = 0; i < 6; i++) ring(c.lv, at.add(0, 0.2 * i, 0), 2.5 + i * 0.8, 14, PRISM[i], WHITE);
			for (LivingEntity foe : foesAround(c, at, 8.5)) {
				HeroArts.dealFairDamage(c.lv, c.owner, foe, 16.5f, 11.0f);
			}
			c.owner.heal(5.0f);
			c.owner.addEffect(new MobEffectInstance(MobEffects.SPEED, 120, 0, true, false, true));
			for (var ally : Crew.mine(c.owner, 14)) ally.heal(14.0f);
		}
		return c.tick >= 30;
	}

	private static boolean tickLightbringerPillar(Cast c) {
		Vec3 at = c.aimPos;
		if (c.tick < 14) {
			ring(c.lv, at.add(0, 0.25, 0), 3.6 * (1.0 - c.tick / 16.0) + 0.5, 18, GOLD, WHITE);
			return false;
		}
		if (c.tick == 14) {
			c.lv.playSound(null, BlockPos.containing(at), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.8f, 1.35f);
			c.lv.playSound(null, BlockPos.containing(at), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 0.9f, 1.4f);
			beam(c.lv, at.add(0, 14.0, 0), at.add(0, 0.3, 0), GOLD, WHITE);
			HeroArts.impactFrame(c.lv, at.add(0, 1.2, 0), 0xFFFFF0A0, GOLD, WHITE, 30);
			for (LivingEntity foe : foesAround(c, at, 6.0)) {
				HeroArts.dealFairDamage(c.lv, c.owner, foe, 22.0f, 13.0f);
				foe.igniteForSeconds(5);
			}
			c.owner.heal(6.0f);
			c.owner.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1, true, false, true));
		}
		return c.tick >= 34;
	}

	// ================================================================ ✦ TIER V MYTHICAL ULTIMATES
	private static boolean tickApoEclipse(Cast c) {
		Vec3 at = c.aimPos;
		if (c.tick <= 18) {
			double r = 5.2 * (1.0 - c.tick / 20.0) + 0.8;
			double a0 = c.tick * 0.45;
			for (int i = 0; i < 6; i++) {
				double a = a0 + i * Math.PI / 3.0;
				c.lv.sendParticles(i % 2 == 0 ? CRIMSON : VIOLET, at.x + Math.cos(a) * r, at.y + 0.6 + Math.sin(a * 2) * 0.5, at.z + Math.sin(a) * r, 2, 0.1, 0.1, 0.1, 0);
			}
			return false;
		}
		if (c.tick == 19) {
			c.lv.playSound(null, BlockPos.containing(at), SoundEvents.EVOKER_FANGS_ATTACK, SoundSource.PLAYERS, 1.0f, 0.65f);
			c.lv.playSound(null, BlockPos.containing(at), SoundEvents.WITHER_HURT, SoundSource.PLAYERS, 0.75f, 0.75f);
			HeroArts.impactFrame(c.lv, at.add(0, 1.0, 0), 0xFFD82058, CRIMSON, VIOLET, 34);
			for (LivingEntity foe : foesAround(c, at, 6.5)) {
				HeroArts.dealFairDamage(c.lv, c.owner, foe, 25.0f, 14.5f);
				HeroArts.safeDebuff(foe, MobEffects.WITHER, 80, 1);
			}
		}
		return c.tick >= 38;
	}

	private static boolean tickOmegaStorm(Cast c) {
		Vec3 base = c.caster.position().add(0, 1.6, 0);
		if (c.tick <= 14) {
			ring(c.lv, base, 2.2, 16, CYAN, VIOLET);
			return false;
		}
		if (c.tick >= 16 && c.tick <= 40 && (c.tick - 16) % 4 == 0) {
			List<LivingEntity> foes = foesAround(c, base, 18.0);
			if (!foes.isEmpty()) {
				LivingEntity foe = foes.get(((c.tick - 16) / 4) % foes.size());
				double a = c.tick * 0.7;
				Vec3 orb = base.add(Math.cos(a) * 1.6, 0.4, Math.sin(a) * 1.6);
				beam(c.lv, orb, foe.position().add(0, foe.getBbHeight() * 0.5, 0), CYAN, VIOLET);
				c.lv.playSound(null, c.caster.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 0.8f, 1.25f);
				HeroArts.dealFairDamage(c.lv, c.owner, foe, 9.5f, 6.5f);
				HeroArts.safeDebuff(foe, MobEffects.WEAKNESS, 60, 0);
			}
		}
		return c.tick >= 44;
	}

	private static boolean tickSovereignExec(Cast c) {
		Vec3 at = c.aimPos;
		if (c.tick < 16) {
			ring(c.lv, at.add(0, 3.2, 0), 2.6, 18, CRIMSON, GOLD);
			return false;
		}
		if (c.tick == 16 || c.tick == 24) {
			c.lv.playSound(null, BlockPos.containing(at), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0f, 0.65f);
			c.lv.playSound(null, BlockPos.containing(at), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.7f, 0.8f);
			// Giant dread-crimson X slash across the target!
			double off = c.tick == 16 ? 0.0 : Math.PI / 4.0;
			for (int arm = 0; arm < 2; arm++) {
				double a = off + arm * Math.PI * 0.5;
				Vec3 p1 = at.add(Math.cos(a) * 4.5, 1.2, Math.sin(a) * 4.5);
				Vec3 p2 = at.add(-Math.cos(a) * 4.5, 0.6, -Math.sin(a) * 4.5);
				beam(c.lv, p1, p2, CRIMSON, GOLD);
			}
			HeroArts.impactFrame(c.lv, at.add(0, 1.0, 0), 0xFFFF2440, CRIMSON, GOLD, 26);
			for (LivingEntity foe : foesAround(c, at, 6.0)) {
				HeroArts.dealFairDamage(c.lv, c.owner, foe, 16.0f, 9.5f);
				foe.igniteForSeconds(5);
			}
		}
		return c.tick >= 38;
	}

	private static boolean tickVexisOrbital(Cast c) {
		if (c.tick == 4) c.lv.playSound(null, c.caster.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.9f, 1.6f);
		if (c.tick >= 12 && c.tick <= 36 && (c.tick - 12) % 8 == 0) {
			int idx = (c.tick - 12) / 8;
			double a = idx * Math.PI * 0.5;
			Vec3 hit = idx == 0 ? c.aimPos : c.aimPos.add(Math.cos(a) * 2.6, 0, Math.sin(a) * 2.6);
			beam(c.lv, hit.add(0, 15.0, 0), hit.add(0, 0.2, 0), EMERALD, GOLD);
			HeroArts.impactFrame(c.lv, hit.add(0, 0.8, 0), 0xFF68FF90, EMERALD, GOLD, 20);
			c.lv.playSound(null, BlockPos.containing(hit), SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 0.85f, 0.9f + idx * 0.1f);
			for (LivingEntity foe : foesAround(c, hit, 4.2)) {
				HeroArts.dealFairDamage(c.lv, c.owner, foe, 13.0f, 8.0f);
			}
		}
		return c.tick >= 42;
	}

	private static boolean tickChaosCascade(Cast c) {
		if (c.tick == 12 || c.tick == 24 || c.tick == 36) {
			int wave = c.tick / 12;
			Vec3 at = c.aimPos.add(0, 0.9, 0);
			ring(c.lv, at, 2.0 + wave * 1.4, 20, MAGENTA, CYAN);
			HeroArts.impactFrame(c.lv, at, 0xFFE048FF, MAGENTA, CYAN, 22);
			c.lv.playSound(null, BlockPos.containing(at), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, 0.7f + wave * 0.25f);
			for (LivingEntity foe : foesAround(c, c.aimPos, 5.5 + wave)) {
				HeroArts.dealFairDamage(c.lv, c.owner, foe, 12.5f, 7.5f);
			}
		}
		return c.tick >= 44;
	}

	private static boolean tickRatKingVault(Cast c) {
		Vec3 at = c.aimPos;
		if (c.tick < 14) {
			ring(c.lv, at.add(0, 4.2 - c.tick * 0.25, 0), 2.2, 16, GOLD, EMERALD);
			return false;
		}
		if (c.tick == 14) {
			c.lv.playSound(null, BlockPos.containing(at), SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundSource.PLAYERS, 0.95f, 0.9f);
			c.lv.playSound(null, BlockPos.containing(at), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.0f, 1.3f);
			HeroArts.impactFrame(c.lv, at.add(0, 0.9, 0), 0xFFFFE048, GOLD, EMERALD, 32);
			c.lv.sendParticles(ParticleTypes.HAPPY_VILLAGER, at.x, at.y + 1.0, at.z, 26, 2.0, 1.0, 2.0, 0.1);
			for (LivingEntity foe : foesAround(c, at, 6.5)) {
				HeroArts.dealFairDamage(c.lv, c.owner, foe, 24.0f, 14.0f);
			}
		}
		return c.tick >= 32;
	}

	private static boolean tickKeeperMandala(Cast c) {
		Vec3 at = c.owner.position();
		if (c.tick == 10) {
			c.lv.playSound(null, c.owner.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.85f, 1.45f);
			ring(c.lv, at.add(0, 0.4, 0), 4.5, 28, VIOLET, GOLD);
			ring(c.lv, at.add(0, 1.2, 0), 2.8, 20, GOLD, WHITE);
			c.owner.heal(10.0f);
			c.owner.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 240, 1, true, false, true));
			c.owner.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 160, 1, true, false, true));
			for (var ally : Crew.mine(c.owner, 18)) {
				ally.heal(30.0f);
				ally.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 160, 1, true, false, true));
			}
			for (LivingEntity foe : foesAround(c, at, 7.5)) {
				HeroArts.dealFairDamage(c.lv, c.owner, foe, 16.0f, 11.0f);
				if (!HeroArts.isBoss(foe)) {
					Vec3 push = foe.position().subtract(at).multiply(1, 0, 1);
					if (push.lengthSqr() > 0.01) { push = push.normalize().scale(0.95); foe.setDeltaMovement(push.x, 0.42, push.z); foe.syncVelocity = true; }
				}
			}
		}
		return c.tick >= 32;
	}

	private static boolean tickGoldenHonk(Cast c) {
		Vec3 at = c.caster.position().add(0, 1.1, 0);
		if (c.tick < 12) {
			ring(c.lv, at, 1.0 + c.tick * 0.12, 16, GOLD, WHITE);
			return false;
		}
		if (c.tick == 12) {
			c.lv.playSound(null, c.caster.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.9f, 1.55f);
			c.lv.playSound(null, c.caster.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 1.0f, 1.45f);
			HeroArts.impactFrame(c.lv, at, 0xFFFFEA66, GOLD, WHITE, 32);
			c.lv.sendParticles(ParticleTypes.SONIC_BOOM, at.x, at.y, at.z, 2, 0.8, 0.3, 0.8, 0);
			for (int k = 1; k <= 3; k++) {
				final int rk = k;
				Duo.later(k * 2, () -> ring(c.lv, at, 2.0 + rk * 2.1, 24, GOLD, WHITE));
			}
			for (LivingEntity foe : foesAround(c, at, 8.5)) {
				HeroArts.dealFairDamage(c.lv, c.owner, foe, 24.0f, 14.0f);
				if (!HeroArts.isBoss(foe)) {
					Vec3 push = foe.position().subtract(at).multiply(1, 0, 1);
					if (push.lengthSqr() > 0.01) push = push.normalize().scale(1.0);
					foe.setDeltaMovement(push.x, 0.72, push.z); foe.syncVelocity = true;
				}
			}
		}
		return c.tick >= 32;
	}

	private static boolean tickShadowCollapse(Cast c) {
		Vec3 at = c.aimPos;
		if (c.tick == 14) {
			c.lv.playSound(null, BlockPos.containing(at), SoundEvents.EVOKER_FANGS_ATTACK, SoundSource.PLAYERS, 0.95f, 0.6f);
			HeroArts.impactFrame(c.lv, at.add(0, 1.0, 0), 0xFFD01838, CRIMSON, VIOLET, 30);
			c.lv.sendParticles(ParticleTypes.SQUID_INK, at.x, at.y + 0.8, at.z, 34, 1.4, 0.8, 1.4, 0.12);
			for (LivingEntity foe : foesAround(c, at, 6.0)) {
				HeroArts.dealFairDamage(c.lv, c.owner, foe, 24.0f, 14.0f);
				HeroArts.safeDebuff(foe, MobEffects.WITHER, 80, 1);
			}
		}
		return c.tick >= 32;
	}

	private static boolean tickVornOrbital(Cast c) {
		Vec3 at = c.aimPos;
		if (c.tick == 14) {
			c.lv.playSound(null, BlockPos.containing(at), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.9f, 1.55f);
			beam(c.lv, at.add(0, 16.0, 0), at.add(0, 0.2, 0), EMERALD, CYAN);
			HeroArts.impactFrame(c.lv, at.add(0, 1.0, 0), 0xFF66FF88, EMERALD, CYAN, 30);
			for (LivingEntity foe : foesAround(c, at, 6.0)) {
				HeroArts.dealFairDamage(c.lv, c.owner, foe, 24.0f, 14.0f);
			}
		}
		return c.tick >= 32;
	}
}
