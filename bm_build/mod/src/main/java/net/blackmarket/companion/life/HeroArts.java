package net.blackmarket.companion.life;

import com.mojang.math.Transformation;
import net.blackmarket.companion.mixin.DisplayAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Brightness;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 8.1l: CHOREOGRAPHED HERO COMBAT ARTS — Cecil & Wraithfire Emma.
 *
 * 1. CECIL (Normal, Ethereal, and Wraithfire forms — form-matched crystal energy colors & power):
 *    - ARCANE BARRAGE ("Machine Gun" Rapid Fire): braces his crooked staff two-handed forward and unleashes
 *      a tracking rapid-fire stream of glowing crystalline bolts ("pow, pow, ka-pow!"), auto-switching targets
 *      if one falls mid-burst.
 *    - GRAND ARCANA (Massive Charged Energy Blast): draws swirling energy into a swelling 3D orb at his staff tip,
 *      then unleashes a huge widening beam cone that vaporizes incoming hostile projectiles mid-air and blasts
 *      everything in its path with heavy magic damage & knockback.
 *      Colors: Normal = comic magenta-pink (#FF58C8 / #FFA8EE / white core),
 *              Ethereal = prismatic lavender-cyan-gold (#E6D2FF / #7CE8FF / #FFE692),
 *              Wraithfire = blazing soul-blue (#42D8FF / #1888F0 / #D8FAFF + soul fire).
 *
 * 2. WRAITHFIRE EMMA (Wraithfire form only):
 *    - WRAITHFIRE AXE CYCLONE: hurls her glowing 3D crescent axe (swapping her arm to ew_armr_free while airborne),
 *      whipping it through two wide 360-degree blazing orbits around Emma & the player to slash and hurl foes
 *      far back (carving out breathing room) before snapping back into her hand.
 *    - AERIAL ETHEREAL SPIKE SLAM: launches up into the air with flaring wings, hovers briefly to lock onto the
 *      target cluster, then slams down aggressively — sending 6 radial waves of jagged 3D ethereal crystal spikes
 *      flowing outward along the ground, impaling and launching enemies in their path.
 */
public final class HeroArts {
	private HeroArts() {}

	private static final String VFX_TAG = "bm.ha_vfx";

	// Form palettes for Cecil: primary dust, secondary dust, bolt/orb/beam suffix
	private record CecilPal(String suffix, DustParticleOptions d1, DustParticleOptions d2, DustParticleOptions core,
	                        int flashColor, float dmgMul, int rapidInterval, boolean soulFire, boolean prismatic) {}

	private static final CecilPal PAL_NORM = new CecilPal(
		"norm",
		new DustParticleOptions(0xFF54C4, 1.35f),
		new DustParticleOptions(0xFFA8EC, 1.15f),
		new DustParticleOptions(0xFFF4FC, 1.05f),
		0xFFFF88E0, 1.00f, 3, false, false
	);
	private static final CecilPal PAL_ETH = new CecilPal(
		"eth",
		new DustParticleOptions(0xE2C8FF, 1.40f),
		new DustParticleOptions(0x78E8FF, 1.25f),
		new DustParticleOptions(0xFFE690, 1.15f),
		0xFFE6D4FF, 1.25f, 2, false, true
	);
	private static final CecilPal PAL_WF = new CecilPal(
		"wf",
		new DustParticleOptions(0x46DCFF, 1.45f),
		new DustParticleOptions(0x1C88F5, 1.25f),
		new DustParticleOptions(0xD8FCFF, 1.15f),
		0xFF64E8FF, 1.35f, 2, true, false
	);

	private static final DustParticleOptions EW_SOUL = new DustParticleOptions(0x5AE0FF, 1.45f);
	private static final DustParticleOptions EW_PINK = new DustParticleOptions(0xFF72D4, 1.30f);
	private static final DustParticleOptions EW_VIO  = new DustParticleOptions(0xC888FF, 1.35f);

	private static final String[] CECIL_MG_LINES = {
		"Pow, pow, ka-pow!",
		"Hold still — I've got plenty more where that came from!",
		"Rapid fire! Eat crystal!",
		"Who needs a bow when you've got a staff?"
	};
	private static final String[] CECIL_BLAST_LINES = {
		"Stand back — FULL CHARGE!",
		"Let's clear the whole line at once!",
		"Nothing gets past this beam — not even cannonballs!"
	};
	private static final String[] EMMA_CYCLONE_LINES = {
		"Back off — give us some room!",
		"Wraithfire Cyclone — clear the ring!",
		"Catch THIS — no, wait, I'll catch it!"
	};
	private static final String[] EMMA_SLAM_LINES = {
		"Going up — WATCH BELOW!",
		"Shatter the ground!",
		"Ethereal spikes — surge!"
	};

	// ================================================================ STATE
	private enum Kind { CECIL_MG, CECIL_BLAST, EMMA_CYCLONE, EMMA_SLAM }

	private static final class Bolt {
		Display.ItemDisplay disp;
		Vec3 pos, vel;
		UUID targetId;
		int life;
		float dmg;
		CecilPal pal;
		ServerPlayer owner;
		TamableAnimal caster;
	}

	private static final class Spike {
		Display.ItemDisplay disp;
		Vec3 base;
		float yaw, tilt, maxScale;
		int age, maxAge;
		boolean hitDone;
		ServerPlayer owner;
		TamableAnimal caster;
	}

	private static final class Act {
		final Kind kind;
		final TamableAnimal caster;
		final ServerPlayer owner;
		final ServerLevel lv;
		int tick;
		CecilPal pal = PAL_NORM;
		UUID targetId;
		Vec3 aimDir = new Vec3(0, 0, 1);
		Vec3 anchor = Vec3.ZERO;
		float yaw;
		// Cecil charge orb & beam segments
		Display.ItemDisplay orb;
		final List<Display.ItemDisplay> beam = new ArrayList<>();
		// Emma axe cyclone & arm model swap
		Display.ItemDisplay axeDisp;
		Display.ItemDisplay ringDisp;
		Display.ItemDisplay swappedArm;
		String prevArmModel;
		final Map<UUID, Integer> hitCooldown = new HashMap<>();
		// Emma slam
		Vec3 slamTarget = Vec3.ZERO;
		boolean slammed;
		int nextWave;
		int lastQuipAt;

		Act(Kind kind, TamableAnimal caster, ServerPlayer owner, ServerLevel lv) {
			this.kind = kind; this.caster = caster; this.owner = owner; this.lv = lv;
		}
	}

	private static final Map<UUID, Act> ACTIVE = new HashMap<>();
	private static final Map<UUID, Integer> CD_MG = new HashMap<>();
	private static final Map<UUID, Integer> CD_BLAST = new HashMap<>();
	private static final Map<UUID, Integer> CD_CYCLONE = new HashMap<>();
	private static final Map<UUID, Integer> CD_SLAM = new HashMap<>();
	private static final Map<UUID, Integer> LAST_QUIP = new HashMap<>();
	private static final List<Bolt> BOLTS = new ArrayList<>();
	private static final List<Spike> SPIKES = new ArrayList<>();

	public static void stopping() {
		for (Act a : List.copyOf(ACTIVE.values())) cleanup(a);
		ACTIVE.clear();
		for (Bolt b : BOLTS) if (b.disp != null && !b.disp.isRemoved()) b.disp.discard();
		BOLTS.clear();
		for (Spike sp : SPIKES) if (sp.disp != null && !sp.disp.isRemoved()) sp.disp.discard();
		SPIKES.clear();
		CD_MG.clear(); CD_BLAST.clear(); CD_CYCLONE.clear(); CD_SLAM.clear(); LAST_QUIP.clear();
	}

	// ================================================================ MAIN TICK (from Life.run)
	static void run() {
		// 1. Tick flying rapid-fire bolts
		tickBolts();
		// 2. Tick erupting ethereal crystal spikes
		tickSpikes();
		// 3. Tick active choreographed moves
		for (UUID id : List.copyOf(ACTIVE.keySet())) {
			Act a = ACTIVE.get(id);
			if (a == null) continue;
			if (!a.caster.isAlive() || a.caster.isRemoved() || a.owner.isRemoved() || a.caster.level() != a.lv
				|| a.caster.isOrderedToSit() || a.caster.entityTags().contains("bm.emcar")) {
				cleanup(a);
				ACTIVE.remove(id);
				continue;
			}
			boolean done = switch (a.kind) {
				case CECIL_MG -> tickCecilMg(a);
				case CECIL_BLAST -> tickCecilBlast(a);
				case EMMA_CYCLONE -> tickEmmaCyclone(a);
				case EMMA_SLAM -> tickEmmaSlam(a);
			};
			if (done) {
				cleanup(a);
				ACTIVE.remove(id);
			}
		}

		// 4. Scan active Cecil & Wraithfire Emma every 6 ticks for opportunities
		if (Life.now % 6 != 2) return;
		for (Life.S st : List.copyOf(Life.STATES.values())) {
			if (!st.r.key.equals("cecil") && !st.r.key.equals("emma")) continue;
			TamableAnimal f = st.f;
			if (!f.isAlive() || f.isRemoved() || f.isOrderedToSit() || f.isPassenger()) continue;
			if (f.entityTags().contains(Rooms.PET) || f.entityTags().contains("bm.emcar")) continue;
			if (st.lying != 0 || st.scene != null || Trance.active(f)) continue;
			if (ACTIVE.containsKey(f.getUUID())) continue;
			if (!(f.level() instanceof ServerLevel lv) || !(f.getOwner() instanceof ServerPlayer p)) continue;
			if (p.isRemoved() || p.level() != lv) continue;
			if (isPassive(lv.getServer(), p, f)) continue;

			if (st.r.key.equals("cecil")) {
				tryStartCecil(p, st, lv);
			} else {
				tryStartWraithEmma(p, st, lv);
			}
		}
	}

	private static boolean isPassive(MinecraftServer s, ServerPlayer p, TamableAnimal f) {
		var sb = s.getScoreboard();
		var ob = sb.getObjective("bm.fmode");
		if (ob == null) return false;
		var fi = sb.getPlayerScoreInfo(f, ob);
		if (fi != null && fi.value() == 2) return true;
		var pi = sb.getPlayerScoreInfo(p, ob);
		return pi != null && pi.value() == 2;
	}

	private static int score(MinecraftServer s, Entity e, String obj) {
		var ob = s.getScoreboard().getObjective(obj);
		var info = ob == null ? null : s.getScoreboard().getPlayerScoreInfo(e, ob);
		return info == null ? 0 : info.value();
	}

	private static List<LivingEntity> foesNear(ServerPlayer p, ServerLevel lv, Vec3 center, double r) {
		AABB box = new AABB(center, center).inflate(r);
		List<LivingEntity> out = new ArrayList<>();
		for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, box, x -> x.isAlive() && Foes.caught(x, p))) {
			if (e.position().distanceToSqr(center) <= r * r) out.add(e);
		}
		out.sort(Comparator.comparingDouble(e -> e.position().distanceToSqr(center)));
		return out;
	}

	private static CecilPal cecilPalette(ServerPlayer p, Life.S st) {
		String form = Forms.of(p, st);
		if ("wf".equals(form)) return PAL_WF;
		if ("eth".equals(form)) return PAL_ETH;
		return PAL_NORM;
	}

	private static void maybeQuip(Life.S st, String[] pool, double chance) {
		UUID id = st.f.getUUID();
		if (Life.now - LAST_QUIP.getOrDefault(id, -10000) < 400 || !Life.chance(chance)) return;
		LAST_QUIP.put(id, Life.now);
		Life.sayText(st, pool[ThreadLocalRandom.current().nextInt(pool.length)], Chatter.Kind.URGENT);
	}

	// ================================================================ CECIL TRIGGERS & CHOREOGRAPHY
	private static void tryStartCecil(ServerPlayer p, Life.S st, ServerLevel lv) {
		List<LivingEntity> foes = foesNear(p, lv, st.f.position(), 20.0);
		if (foes.isEmpty()) return;
		LivingEntity primary = pickBestTarget(foes, st.f);
		if (primary == null || !st.f.hasLineOfSight(primary)) return;

		UUID id = st.f.getUUID();
		boolean blastReady = Life.now >= CD_BLAST.getOrDefault(id, 0);
		boolean mgReady = Life.now >= CD_MG.getOrDefault(id, 0);
		if (!blastReady && !mgReady) return;

		CecilPal pal = cecilPalette(p, st);
		boolean toughOrGroup = foes.size() >= 2 || primary.getMaxHealth() >= 40f || primary.entityTags().contains("bm.boss");
		boolean pickBlast = blastReady && (toughOrGroup || !mgReady) && (!mgReady || Life.chance(0.48));

		if (pickBlast) {
			CD_BLAST.put(id, Life.now + (pal == PAL_NORM ? 420 : 340));
			CD_MG.put(id, Math.max(CD_MG.getOrDefault(id, 0), Life.now + 110));
			Act a = new Act(Kind.CECIL_BLAST, st.f, p, lv);
			a.pal = pal;
			a.targetId = primary.getUUID();
			a.yaw = yawTo(st.f.position(), primary.position());
			ACTIVE.put(id, a);
			faceAndHold(st, a.yaw, 64, primary.getId());
			Life.face(st.f, st.r, "serious", 62);
			Life.gesture(st.f, "cecil_charge", 30, primary.getId());
			lv.playSound(null, st.f.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.NEUTRAL, 0.55f, 1.35f);
			maybeQuip(st, CECIL_BLAST_LINES, 0.35);
		} else {
			CD_MG.put(id, Life.now + (pal == PAL_NORM ? 220 : 170));
			Act a = new Act(Kind.CECIL_MG, st.f, p, lv);
			a.pal = pal;
			a.targetId = primary.getUUID();
			a.yaw = yawTo(st.f.position(), primary.position());
			ACTIVE.put(id, a);
			faceAndHold(st, a.yaw, 46, primary.getId());
			Life.face(st.f, st.r, "serious", 44);
			Life.gesture(st.f, "cecil_mg", 44, primary.getId());
			lv.playSound(null, st.f.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.7f, 1.6f);
			maybeQuip(st, CECIL_MG_LINES, 0.32);
		}
	}

	private static LivingEntity pickBestTarget(List<LivingEntity> foes, TamableAnimal caster) {
		LivingEntity cur = caster.getTarget();
		if (cur != null && cur.isAlive() && foes.contains(cur)) return cur;
		return foes.isEmpty() ? null : foes.get(0);
	}

	private static Vec3 cecilMuzzle(TamableAnimal c, float yaw) {
		double rad = Math.toRadians(yaw);
		double fx = -Math.sin(rad), fz = Math.cos(rad);
		double rx = -Math.cos(rad), rz = -Math.sin(rad);
		return c.position().add(fx * 0.95 + rx * 0.24, 1.32, fz * 0.95 + rz * 0.24);
	}

	private static boolean tickCecilMg(Act a) {
		a.tick++;
		TamableAnimal c = a.caster;
		c.getNavigation().stop();
		LivingEntity tgt = resolveTarget(a, 22.0);
		if (tgt != null) {
			a.targetId = tgt.getUUID();
			a.yaw = Mth.approachDegrees(a.yaw, yawTo(c.position(), tgt.position()), 28f);
		}
		lockYaw(c, a.yaw);

		if (a.tick >= 6 && a.tick <= 38 && (a.tick - 6) % a.pal.rapidInterval == 0 && tgt != null) {
			Vec3 muzzle = cecilMuzzle(c, a.yaw);
			Vec3 aimAt = tgt.position().add(0, tgt.getBbHeight() * 0.52, 0);
			Vec3 dir = aimAt.subtract(muzzle);
			double len = dir.length();
			if (len > 0.05) {
				dir = dir.scale(1.0 / len);
				// Subtle arcade spread so rapid stream feels energetic like a magic machine gun!
				double spread = 0.045;
				dir = dir.add(
					(ThreadLocalRandom.current().nextDouble() - 0.5) * spread,
					(ThreadLocalRandom.current().nextDouble() - 0.5) * spread,
					(ThreadLocalRandom.current().nextDouble() - 0.5) * spread
				).normalize();

				Quaternionf rot = lookQuat(dir);
				Display.ItemDisplay d = spawnVfx(a.lv, muzzle, "ce_bolt_" + a.pal.suffix, 0.34f, 0.34f, 0.85f, rot);
				if (d != null) {
					Bolt b = new Bolt();
					b.disp = d;
					b.pos = muzzle;
					b.vel = dir.scale(1.90);
					b.targetId = tgt.getUUID();
					b.life = 16;
					b.dmg = 4.6f * a.pal.dmgMul;
					b.pal = a.pal;
					b.owner = a.owner;
					b.caster = c;
					BOLTS.add(b);
				}
				// Crisp muzzle spark + alternating pitch "pow pow ka-pow!" sound
				a.lv.sendParticles(a.pal.core, muzzle.x, muzzle.y, muzzle.z, 3, 0.08, 0.08, 0.08, 0);
				a.lv.sendParticles(a.pal.d1, muzzle.x, muzzle.y, muzzle.z, 4, 0.14, 0.14, 0.14, 0);
				if (a.pal.soulFire) a.lv.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, muzzle.x, muzzle.y, muzzle.z, 2, 0.08, 0.08, 0.08, 0.04);
				float pitch = 1.45f + ((a.tick / a.pal.rapidInterval) % 3) * 0.22f;
				a.lv.playSound(null, BlockPos.containing(muzzle), SoundEvents.BREEZE_SHOOT, SoundSource.NEUTRAL, 0.42f, pitch);
				a.lv.playSound(null, BlockPos.containing(muzzle), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.45f, pitch + 0.15f);
			}
		}
		return a.tick >= 44 || (a.tick > 14 && tgt == null);
	}

	private static boolean tickCecilBlast(Act a) {
		a.tick++;
		TamableAnimal c = a.caster;
		c.getNavigation().stop();
		LivingEntity tgt = resolveTarget(a, 24.0);

		// Phase 1 (ticks 1..28): Dramatic swelling crystal orb buildup at staff tip
		if (a.tick <= 28) {
			if (tgt != null) {
				a.targetId = tgt.getUUID();
				a.yaw = Mth.approachDegrees(a.yaw, yawTo(c.position(), tgt.position()), 22f);
			}
			lockYaw(c, a.yaw);
			Vec3 muzzle = cecilMuzzle(c, a.yaw);
			Vec3 aim = tgt != null ? tgt.position().add(0, tgt.getBbHeight() * 0.5, 0).subtract(muzzle)
				: Vec3.directionFromRotation(0, a.yaw);
			a.aimDir = aim.lengthSqr() > 0.01 ? aim.normalize() : Vec3.directionFromRotation(0, a.yaw);

			float u = a.tick / 28f;
			float orbScale = 0.20f + u * u * 1.15f;
			Quaternionf spin = new Quaternionf().rotateY(a.tick * 0.28f).rotateX(a.tick * 0.17f);
			if (a.orb == null || a.orb.isRemoved()) {
				a.orb = spawnVfx(a.lv, muzzle, "ce_orb_" + a.pal.suffix, orbScale, orbScale, orbScale, spin);
			} else {
				a.orb.setPos(muzzle.x, muzzle.y, muzzle.z);
				setTransform(a.orb, orbScale, orbScale, orbScale, spin);
			}
			// Swirling energy pulled into the staff crystal
			for (int i = 0; i < 4; i++) {
				double ang = a.tick * 0.45 + i * Math.PI * 0.5;
				double rad = (1.55 - u * 1.25);
				double px = muzzle.x + Math.cos(ang) * rad;
				double py = muzzle.y + Math.sin(ang * 1.5) * rad * 0.55;
				double pz = muzzle.z + Math.sin(ang) * rad;
				a.lv.sendParticles(i % 2 == 0 ? a.pal.d1 : a.pal.d2, px, py, pz, 1, 0, 0, 0, 0);
			}
			if (a.tick % 4 == 0) {
				a.lv.sendParticles(ParticleTypes.END_ROD, muzzle.x, muzzle.y, muzzle.z, 2, 0.15, 0.15, 0.15, 0.03);
				a.lv.playSound(null, BlockPos.containing(muzzle), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.NEUTRAL, 0.55f, 0.75f + u * 1.05f);
			}
			return false;
		}

		// Phase 2 (ticks 29..54): MASSIVE widening charged beam unleashed!
		if (a.tick == 29) {
			if (a.orb != null && !a.orb.isRemoved()) { a.orb.discard(); a.orb = null; }
			Life.gesture(c, "cecil_blast", 32, tgt != null ? tgt.getId() : -1);
			Vec3 muzzle = cecilMuzzle(c, a.yaw);
			a.anchor = muzzle;
			// Build 9 chained beam segments extending 18 blocks, widening dramatically like the comic blast!
			Quaternionf rot = lookQuat(a.aimDir);
			for (int i = 0; i < 9; i++) {
				double dist = 1.1 + i * 1.95;
				Vec3 segPos = muzzle.add(a.aimDir.scale(dist));
				float width = 0.58f + (i / 8.0f) * 1.85f;
				Display.ItemDisplay seg = spawnVfx(a.lv, segPos, "ce_beam_" + a.pal.suffix, width, width, 2.15f, rot);
				if (seg != null) a.beam.add(seg);
			}
			a.lv.sendParticles(ColorParticleOption.create(ParticleTypes.FLASH, a.pal.flashColor), muzzle.x, muzzle.y, muzzle.z, 1, 0, 0, 0, 0);
			a.lv.playSound(null, BlockPos.containing(muzzle), SoundEvents.BEACON_POWER_SELECT, SoundSource.NEUTRAL, 0.95f, 0.95f);
			a.lv.playSound(null, BlockPos.containing(muzzle), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.NEUTRAL, 0.65f, 1.25f);
			a.lv.playSound(null, BlockPos.containing(muzzle), SoundEvents.BREEZE_SHOOT, SoundSource.NEUTRAL, 0.90f, 0.65f);
		}

		lockYaw(c, a.yaw);
		Vec3 muzzle = cecilMuzzle(c, a.yaw);
		if (a.tick <= 54) {
			float pulse = 0.92f + 0.14f * (float) Math.sin(a.tick * 1.4);
			Quaternionf baseRot = lookQuat(a.aimDir).rotateZ(a.tick * 0.22f);
			for (int i = 0; i < a.beam.size(); i++) {
				Display.ItemDisplay seg = a.beam.get(i);
				if (seg == null || seg.isRemoved()) continue;
				double dist = 1.1 + i * 1.95;
				Vec3 segPos = muzzle.add(a.aimDir.scale(dist));
				float width = (0.58f + (i / 8.0f) * 1.85f) * pulse;
				seg.setPos(segPos.x, segPos.y, segPos.z);
				setTransform(seg, width, width, 2.15f, baseRot);
			}

			// Dense energy rings & sparks traveling down the cone
			if (a.tick % 2 == 0) {
				for (int i = 0; i < 6; i++) {
					double d = 1.5 + ((a.tick * 1.7 + i * 3.0) % 17.0);
					Vec3 pt = muzzle.add(a.aimDir.scale(d));
					double spread = 0.35 + (d / 18.0) * 1.1;
					a.lv.sendParticles(i % 2 == 0 ? a.pal.d1 : a.pal.d2, pt.x, pt.y, pt.z, 4, spread, spread, spread, 0);
					if (a.pal.soulFire) a.lv.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pt.x, pt.y, pt.z, 2, spread * 0.6, spread * 0.6, spread * 0.6, 0.04);
					else if (a.pal.prismatic) a.lv.sendParticles(ParticleTypes.END_ROD, pt.x, pt.y, pt.z, 2, spread * 0.5, spread * 0.5, spread * 0.5, 0.04);
				}
			}

			// Vaporize incoming hostile projectiles caught inside the giant blast cone (like Image 1!)
			Vec3 endPt = muzzle.add(a.aimDir.scale(18.5));
			AABB beamBox = new AABB(muzzle, endPt).inflate(2.8);
			for (Projectile proj : a.lv.getEntitiesOfClass(Projectile.class, beamBox, pr -> pr.isAlive() && pr.getOwner() != a.owner && pr.getOwner() != c)) {
				if (distToRay(proj.position(), muzzle, a.aimDir, 18.5) <= 2.3) {
					a.lv.sendParticles(ParticleTypes.POOF, proj.getX(), proj.getY(), proj.getZ(), 6, 0.15, 0.15, 0.15, 0.05);
					a.lv.sendParticles(a.pal.core, proj.getX(), proj.getY(), proj.getZ(), 4, 0.15, 0.15, 0.15, 0);
					proj.discard();
				}
			}

			// 4 heavy damage pulses across the beam duration (ticks 30, 36, 42, 48)
			if (a.tick == 30 || a.tick == 36 || a.tick == 42 || a.tick == 48) {
				float pulseDmg = 7.5f * a.pal.dmgMul;
				for (LivingEntity e : a.lv.getEntitiesOfClass(LivingEntity.class, beamBox, x -> x.isAlive() && Foes.caught(x, a.owner))) {
					Vec3 mid = e.position().add(0, e.getBbHeight() * 0.5, 0);
					double along = mid.subtract(muzzle).dot(a.aimDir);
					if (along < 0.0 || along > 19.0) continue;
					double coneR = 1.45 + (along / 18.0) * 2.15;
					if (distToRay(mid, muzzle, a.aimDir, 19.0) <= coneR) {
						Foes.spark(e, a.lv, a.owner, pulseDmg);
						if (a.pal.soulFire) {
							e.igniteForSeconds(5);
							e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0));
						} else if (a.pal.prismatic) {
							e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1));
						}
						if (!isBoss(e)) {
							e.push(a.aimDir.x * 0.65, 0.24, a.aimDir.z * 0.65);
							syncVel(e);
						}
						a.lv.sendParticles(a.pal.core, mid.x, mid.y, mid.z, 6, 0.35, 0.35, 0.35, 0);
					}
				}
				// Detonation burst at beam tip on final pulse
				if (a.tick == 48) {
					a.lv.sendParticles(ParticleTypes.EXPLOSION, endPt.x, endPt.y, endPt.z, 2, 0.5, 0.5, 0.5, 0);
					a.lv.sendParticles(a.pal.d1, endPt.x, endPt.y, endPt.z, 26, 1.4, 1.2, 1.4, 0);
					a.lv.playSound(null, BlockPos.containing(endPt), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.NEUTRAL, 0.65f, 1.2f);
				}
			}
			return false;
		}

		// Phase 3 (ticks 55..62): Smooth collapse shrink
		float shrink = Math.max(0.01f, 1.0f - (a.tick - 54) / 8.0f);
		Quaternionf baseRot = lookQuat(a.aimDir).rotateZ(a.tick * 0.22f);
		for (int i = 0; i < a.beam.size(); i++) {
			Display.ItemDisplay seg = a.beam.get(i);
			if (seg == null || seg.isRemoved()) continue;
			float width = (0.58f + (i / 8.0f) * 1.85f) * shrink;
			setTransform(seg, width, width, 2.15f, baseRot);
		}
		return a.tick >= 62;
	}

	// ================================================================ WRAITHFIRE EMMA TRIGGERS & CHOREOGRAPHY
	private static void tryStartWraithEmma(ServerPlayer p, Life.S st, ServerLevel lv) {
		if (!"wf".equals(Forms.of(p, st))) return;
		// Don't interrupt datapack charged attacks (bm.emxa > 0)
		if (score(lv.getServer(), st.f, "bm.emxa") > 0) return;

		List<LivingEntity> foesNearEmma = foesNear(p, lv, st.f.position(), 16.0);
		if (foesNearEmma.isEmpty()) return;

		UUID id = st.f.getUUID();
		boolean cycReady = Life.now >= CD_CYCLONE.getOrDefault(id, 0);
		boolean slamReady = Life.now >= CD_SLAM.getOrDefault(id, 0);
		if (!cycReady && !slamReady) return;

		// Count enemies crowding within 7.5 blocks of Emma or the player -> Axe Cyclone shines as a space-maker!
		int crowded = 0;
		for (LivingEntity e : foesNearEmma) {
			if (e.distanceToSqr(st.f) <= 56.25 || e.distanceToSqr(p) <= 56.25) crowded++;
		}
		boolean pickCyclone = cycReady && (crowded >= 2 || !slamReady) && (!slamReady || crowded >= 2 || Life.chance(0.45));

		if (pickCyclone) {
			CD_CYCLONE.put(id, Life.now + 320); // 16s
			CD_SLAM.put(id, Math.max(CD_SLAM.getOrDefault(id, 0), Life.now + 90));
			Act a = new Act(Kind.EMMA_CYCLONE, st.f, p, lv);
			a.anchor = st.f.distanceTo(p) <= 8.0 ? st.f.position().lerp(p.position(), 0.45) : st.f.position();
			a.yaw = yawTo(st.f.position(), foesNearEmma.get(0).position());
			ACTIVE.put(id, a);
			faceAndHold(st, a.yaw, 50, foesNearEmma.get(0).getId());
			Life.face(st.f, st.r, "serious", 48);
			Life.gesture(st.f, "emma_axethrow", 48, foesNearEmma.get(0).getId());
			lv.playSound(null, st.f.blockPosition(), SoundEvents.TRIDENT_RIPTIDE_2.value(), SoundSource.NEUTRAL, 0.75f, 1.3f);
			maybeQuip(st, EMMA_CYCLONE_LINES, 0.35);
		} else {
			CD_SLAM.put(id, Life.now + 400); // 20s
			CD_CYCLONE.put(id, Math.max(CD_CYCLONE.getOrDefault(id, 0), Life.now + 100));
			LivingEntity tgt = pickBestTarget(foesNearEmma, st.f);
			if (tgt == null) return;
			Act a = new Act(Kind.EMMA_SLAM, st.f, p, lv);
			a.targetId = tgt.getUUID();
			a.slamTarget = tgt.position();
			a.yaw = yawTo(st.f.position(), tgt.position());
			ACTIVE.put(id, a);
			faceAndHold(st, a.yaw, 54, tgt.getId());
			Life.face(st.f, st.r, "serious", 52);
			Life.gesture(st.f, "emma_slamup", 24, tgt.getId());
			st.f.setNoGravity(true);
			lv.playSound(null, st.f.blockPosition(), SoundEvents.BREEZE_JUMP, SoundSource.NEUTRAL, 0.85f, 1.15f);
			lv.playSound(null, st.f.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.75f, 1.55f);
			maybeQuip(st, EMMA_SLAM_LINES, 0.35);
		}
	}

	private static boolean tickEmmaCyclone(Act a) {
		a.tick++;
		TamableAnimal em = a.caster;
		em.getNavigation().stop();
		lockYaw(em, a.yaw);

		// Windup sparks around Emma's axe hand (ticks 1..7)
		if (a.tick < 8) {
			Vec3 p = em.position().add(0, 1.1, 0);
			a.lv.sendParticles(EW_SOUL, p.x, p.y, p.z, 4, 0.4, 0.3, 0.4, 0);
			a.lv.sendParticles(EW_PINK, p.x, p.y, p.z, 3, 0.35, 0.25, 0.35, 0);
			return false;
		}

		// Launch the 3D Wraithfire Axe at tick 8 & swap Emma's right arm to empty hand!
		if (a.tick == 8) {
			swapEmmaArm(em, a, true);
			Vec3 start = em.position().add(0, 1.05, 0);
			a.axeDisp = spawnVfx(a.lv, start, "suit_ew_axe", 1.55f, 1.55f, 1.55f, new Quaternionf().rotateX((float) (Math.PI * 0.5)));
			a.ringDisp = spawnVfx(a.lv, a.anchor.add(0, 0.14, 0), "ew_ring", 0.5f, 0.5f, 0.5f, new Quaternionf());
			a.lv.playSound(null, em.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.NEUTRAL, 0.95f, 0.85f);
			a.lv.playSound(null, em.blockPosition(), SoundEvents.TRIDENT_THROW.value(), SoundSource.NEUTRAL, 0.85f, 1.15f);
		}

		// Track center softly between Emma & player so it keeps guarding the player
		if (em.distanceTo(a.owner) <= 10.0) {
			a.anchor = a.anchor.lerp(em.position().lerp(a.owner.position(), 0.45), 0.12);
		} else {
			a.anchor = a.anchor.lerp(em.position(), 0.2);
		}

		// Orbit phase (ticks 8..38 = 30 ticks -> 2 full blazing 360-degree circles at radius 5.3!)
		if (a.tick <= 38 && a.axeDisp != null && !a.axeDisp.isRemoved()) {
			float u = (a.tick - 8) / 30.0f;
			double orbitR = u < 0.15 ? 1.2 + (u / 0.15) * 4.1 : 5.3;
			double angle = Math.toRadians(a.yaw) + u * Math.PI * 4.0;
			double ax = a.anchor.x + Math.cos(angle) * orbitR;
			double az = a.anchor.z + Math.sin(angle) * orbitR;
			double ay = a.anchor.y + 1.08 + Math.sin(u * Math.PI * 4.0) * 0.16;
			a.axeDisp.setPos(ax, ay, az);
			// Flat horizontal spinning crescent blade!
			Quaternionf spin = new Quaternionf().rotateY((float) (-angle * 3.0 - a.tick * 0.85f)).rotateX((float) (Math.PI * 0.5));
			setTransform(a.axeDisp, 1.55f, 1.55f, 1.55f, spin);

			// Expanding glowing ground ring
			if (a.ringDisp != null && !a.ringDisp.isRemoved()) {
				float rs = (float) (orbitR * 1.95);
				a.ringDisp.setPos(a.anchor.x, a.anchor.y + 0.14, a.anchor.z);
				setTransform(a.ringDisp, rs, 0.4f, rs, new Quaternionf().rotateY(a.tick * 0.18f));
			}

			// Twin blazing ribbon trails along the axe's arc
			a.lv.sendParticles(EW_SOUL, ax, ay, az, 6, 0.35, 0.18, 0.35, 0);
			a.lv.sendParticles(EW_PINK, ax, ay, az, 4, 0.30, 0.15, 0.30, 0);
			a.lv.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, ax, ay, az, 3, 0.25, 0.12, 0.25, 0.03);
			if (a.tick % 3 == 0) {
				a.lv.sendParticles(ParticleTypes.SWEEP_ATTACK, ax, ay, az, 1, 0.1, 0.05, 0.1, 0);
			}
			if (a.tick % 8 == 0) {
				a.lv.playSound(null, BlockPos.containing(ax, ay, az), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.NEUTRAL, 0.72f, 1.05f);
			}

			// Hit & LAUNCH enemies far back outward to give the player space!
			for (LivingEntity e : foesNear(a.owner, a.lv, a.anchor, orbitR + 1.35)) {
				int nextOk = a.hitCooldown.getOrDefault(e.getUUID(), 0);
				if (a.tick < nextOk) continue;
				// Check proximity to the sweeping blade or inner shock ring
				double dToBlade = e.position().distanceTo(new Vec3(ax, e.getY(), az));
				if (dToBlade > 3.6 && e.position().distanceTo(a.anchor) > orbitR * 0.72) continue;
				a.hitCooldown.put(e.getUUID(), a.tick + 12);
				Foes.spark(e, a.lv, a.owner, 11.5f);
				e.igniteForSeconds(4);
				Vec3 out = e.position().subtract(a.anchor).multiply(1, 0, 1);
				if (out.lengthSqr() < 0.01) out = new Vec3(Math.cos(angle), 0, Math.sin(angle));
				out = out.normalize();
				if (!isBoss(e)) {
					e.setDeltaMovement(out.x * 1.48, 0.52, out.z * 1.48);
					syncVel(e);
				}
				a.lv.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, e.getX(), e.getY() + 1.0, e.getZ(), 10, 0.35, 0.4, 0.35, 0.08);
				a.lv.sendParticles(EW_SOUL, e.getX(), e.getY() + 1.0, e.getZ(), 8, 0.3, 0.35, 0.3, 0);
				a.lv.playSound(null, e.blockPosition(), SoundEvents.TRIDENT_HIT, SoundSource.NEUTRAL, 0.68f, 1.15f);
			}
			return false;
		}

		// Return & catch phase (ticks 39..46)
		if (a.tick <= 46 && a.axeDisp != null && !a.axeDisp.isRemoved()) {
			float u = (a.tick - 38) / 8.0f;
			Vec3 hand = em.position().add(0, 1.05, 0);
			Vec3 cur = a.axeDisp.position().lerp(hand, Math.min(1.0, u * 0.55 + 0.3));
			a.axeDisp.setPos(cur.x, cur.y, cur.z);
			float sc = 1.55f * (1.0f - u * 0.45f);
			setTransform(a.axeDisp, sc, sc, sc, new Quaternionf().rotateY(a.tick * 0.9f).rotateX((float) (Math.PI * 0.5)));
			a.lv.sendParticles(EW_SOUL, cur.x, cur.y, cur.z, 3, 0.15, 0.15, 0.15, 0);
			if (a.ringDisp != null && !a.ringDisp.isRemoved()) {
				float rs = Math.max(0.05f, 9.5f * (1.0f - u));
				setTransform(a.ringDisp, rs, 0.3f, rs, new Quaternionf().rotateY(a.tick * 0.25f));
			}
			if (a.tick == 46) {
				a.lv.sendParticles(ParticleTypes.END_ROD, hand.x, hand.y, hand.z, 10, 0.25, 0.25, 0.25, 0.05);
				a.lv.playSound(null, em.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.8f, 1.65f);
			}
			return a.tick >= 46;
		}
		return true;
	}

	private static boolean tickEmmaSlam(Act a) {
		a.tick++;
		TamableAnimal em = a.caster;
		em.getNavigation().stop();
		em.resetFallDistance();

		// Update target cluster while ascending / hovering
		if (a.tick <= 23) {
			LivingEntity tgt = resolveTarget(a, 18.0);
			if (tgt != null) {
				a.targetId = tgt.getUUID();
				a.slamTarget = tgt.position();
				a.yaw = Mth.approachDegrees(a.yaw, yawTo(em.position(), a.slamTarget), 24f);
			}
		}
		lockYaw(em, a.yaw);

		// Phase 1 (ticks 1..16): Fly rapidly up into the sky with flaring wings & vortex!
		if (a.tick <= 16) {
			Vec3 hoverAt = a.slamTarget.add(0, 4.4, 0);
			Vec3 step = hoverAt.subtract(em.position()).scale(0.24);
			em.setDeltaMovement(step);
			syncVel(em);
			a.lv.sendParticles(EW_SOUL, em.getX(), em.getY() + 0.3, em.getZ(), 5, 0.45, 0.2, 0.45, 0);
			a.lv.sendParticles(ParticleTypes.CHERRY_LEAVES, em.getX(), em.getY() + 0.5, em.getZ(), 4, 0.5, 0.3, 0.5, 0.04);
			return false;
		}

		// Phase 2 (ticks 17..23): Apex hover & ground targeting ring!
		if (a.tick <= 23) {
			em.setDeltaMovement(0, 0.03, 0);
			syncVel(em);
			double gy = groundY(a.lv, a.slamTarget.x, a.slamTarget.y, a.slamTarget.z);
			if (a.ringDisp == null || a.ringDisp.isRemoved()) {
				a.ringDisp = spawnVfx(a.lv, new Vec3(a.slamTarget.x, gy + 0.10, a.slamTarget.z), "ew_ring", 2.2f, 0.4f, 2.2f, new Quaternionf());
			} else {
				float pulse = 2.0f + 0.5f * (float) Math.sin(a.tick * 0.8);
				a.ringDisp.setPos(a.slamTarget.x, gy + 0.10, a.slamTarget.z);
				setTransform(a.ringDisp, pulse, 0.4f, pulse, new Quaternionf().rotateY(a.tick * 0.25f));
			}
			a.lv.sendParticles(EW_VIO, em.getX(), em.getY() + 1.2, em.getZ(), 6, 0.45, 0.45, 0.45, 0);
			a.lv.sendParticles(ParticleTypes.END_ROD, a.slamTarget.x, gy + 0.3, a.slamTarget.z, 4, 0.8, 0.1, 0.8, 0.03);
			if (a.tick == 23) {
				Life.gesture(em, "emma_slamdn", 26, -1);
				a.lv.playSound(null, em.blockPosition(), SoundEvents.TRIDENT_RIPTIDE_3.value(), SoundSource.NEUTRAL, 0.85f, 0.9f);
			}
			return false;
		}

		// Phase 3 (ticks 24..31): Aggressive dive slam!
		if (!a.slammed) {
			double gy = groundY(a.lv, a.slamTarget.x, a.slamTarget.y, a.slamTarget.z);
			Vec3 landing = new Vec3(a.slamTarget.x, gy, a.slamTarget.z);
			Vec3 diff = landing.subtract(em.position());
			if (diff.length() <= 1.35 || em.onGround() || a.tick >= 31) {
				em.setNoGravity(false);
				em.setPos(landing.x, landing.y, landing.z);
				em.setDeltaMovement(Vec3.ZERO);
				syncVel(em);
				a.slammed = true;
				a.anchor = landing;
				a.nextWave = 0;

				// Heavy impact detonation!
				a.lv.sendParticles(ParticleTypes.EXPLOSION, landing.x, landing.y + 0.4, landing.z, 2, 0.5, 0.2, 0.5, 0);
				a.lv.sendParticles(EW_SOUL, landing.x, landing.y + 0.5, landing.z, 34, 1.8, 0.4, 1.8, 0);
				a.lv.sendParticles(EW_VIO, landing.x, landing.y + 0.5, landing.z, 24, 1.6, 0.4, 1.6, 0);
				a.lv.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, landing.x, landing.y + 0.3, landing.z, 24, 1.5, 0.25, 1.5, 0.12);
				a.lv.playSound(null, BlockPos.containing(landing), SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, 0.85f, 0.55f);
				a.lv.playSound(null, BlockPos.containing(landing), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.NEUTRAL, 0.72f, 0.85f);
				a.lv.playSound(null, BlockPos.containing(landing), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.NEUTRAL, 0.95f, 0.75f);

				for (LivingEntity e : foesNear(a.owner, a.lv, landing, 4.6)) {
					Foes.spark(e, a.lv, a.owner, 14.0f);
					e.igniteForSeconds(4);
					if (!isBoss(e)) {
						Vec3 out = e.position().subtract(landing).multiply(1, 0, 1);
						if (out.lengthSqr() > 0.01) out = out.normalize();
						e.setDeltaMovement(out.x * 0.75, 0.58, out.z * 0.75);
						syncVel(e);
					}
				}
			} else {
				em.setDeltaMovement(diff.normalize().scale(1.45));
				syncVel(em);
				a.lv.sendParticles(EW_SOUL, em.getX(), em.getY() + 0.6, em.getZ(), 6, 0.25, 0.35, 0.25, 0);
			}
			return false;
		}

		// Phase 4: Flowing radial ethereal energy spikes erupting outward along the ground!
		// 5 concentric waves (r = 2.1, 3.6, 5.1, 6.6, 8.1) along 6 radial lines every 3 ticks!
		if (a.nextWave < 5 && (a.tick % 3 == 0)) {
			int w = a.nextWave++;
			double rad = 2.1 + w * 1.5;
			float sc = 1.05f + w * 0.08f;
			double baseAng = Math.toRadians(a.yaw);
			for (int k = 0; k < 6; k++) {
				double ang = baseAng + k * (Math.PI / 3.0) + (w % 2) * 0.14;
				double sx = a.anchor.x + Math.cos(ang) * rad;
				double sz = a.anchor.z + Math.sin(ang) * rad;
				double sy = groundY(a.lv, sx, a.anchor.y, sz);
				spawnSpike(a.lv, new Vec3(sx, sy, sz), (float) ang, sc, a.owner, em);
			}
			// Expand shockwave ring smoothly with the flowing spikes
			if (a.ringDisp != null && !a.ringDisp.isRemoved()) {
				float rs = (float) (rad * 2.1);
				a.ringDisp.setPos(a.anchor.x, a.anchor.y + 0.14, a.anchor.z);
				setTransform(a.ringDisp, rs, 0.35f, rs, new Quaternionf().rotateY(w * 0.4f));
			}
			a.lv.playSound(null, BlockPos.containing(a.anchor), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.75f, 1.15f + w * 0.12f);
			a.lv.playSound(null, BlockPos.containing(a.anchor), SoundEvents.TRIDENT_HIT_GROUND, SoundSource.NEUTRAL, 0.65f, 1.1f + w * 0.10f);
		}
		if (a.nextWave >= 5 && a.ringDisp != null && !a.ringDisp.isRemoved()) {
			a.ringDisp.discard();
			a.ringDisp = null;
		}
		return a.slammed && a.nextWave >= 5 && a.tick >= 48;
	}

	// ================================================================ PROJECTILE & SPIKE TICKERS
	private static void tickBolts() {
		if (BOLTS.isEmpty()) return;
		var it = BOLTS.iterator();
		while (it.hasNext()) {
			Bolt b = it.next();
			b.life--;
			if (b.disp == null || b.disp.isRemoved() || b.life <= 0 || !(b.disp.level() instanceof ServerLevel lv)) {
				if (b.disp != null && !b.disp.isRemoved()) b.disp.discard();
				it.remove();
				continue;
			}
			// Light homing toward live target
			if (b.targetId != null && lv.getEntity(b.targetId) instanceof LivingEntity t && t.isAlive()) {
				Vec3 want = t.position().add(0, t.getBbHeight() * 0.5, 0).subtract(b.pos);
				if (want.lengthSqr() > 0.05) {
					b.vel = b.vel.lerp(want.normalize().scale(1.95), 0.25).normalize().scale(1.95);
				}
			}
			Vec3 next = b.pos.add(b.vel);
			// Trail particles
			Vec3 mid = b.pos.lerp(next, 0.5);
			lv.sendParticles(b.pal.d1, mid.x, mid.y, mid.z, 2, 0.05, 0.05, 0.05, 0);
			if (b.pal.prismatic) lv.sendParticles(b.pal.d2, next.x, next.y, next.z, 1, 0.04, 0.04, 0.04, 0);

			// Solid block collision
			BlockPos bp = BlockPos.containing(next);
			if (!lv.getBlockState(bp).getCollisionShape(lv, bp).isEmpty()) {
				lv.sendParticles(b.pal.core, b.pos.x, b.pos.y, b.pos.z, 5, 0.12, 0.12, 0.12, 0);
				b.disp.discard();
				it.remove();
				continue;
			}

			// Entity hit check along segment
			AABB segBox = new AABB(b.pos, next).inflate(0.85);
			LivingEntity hit = null;
			for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, segBox, x -> x.isAlive() && Foes.caught(x, b.owner))) {
				hit = e;
				break;
			}
			if (hit != null) {
				Foes.spark(hit, lv, b.owner, b.dmg);
				if (b.pal.soulFire) hit.igniteForSeconds(3);
				if (!isBoss(hit)) {
					Vec3 kb = b.vel.multiply(1, 0, 1).normalize();
					hit.push(kb.x * 0.22, 0.08, kb.z * 0.22);
					syncVel(hit);
				}
				lv.sendParticles(b.pal.core, next.x, next.y, next.z, 6, 0.2, 0.2, 0.2, 0);
				lv.sendParticles(b.pal.d1, next.x, next.y, next.z, 8, 0.25, 0.25, 0.25, 0);
				if (b.pal.soulFire) lv.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, next.x, next.y, next.z, 4, 0.2, 0.2, 0.2, 0.04);
				lv.playSound(null, hit.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.50f, 1.65f);
				b.disp.discard();
				it.remove();
				continue;
			}

			b.pos = next;
			b.disp.setPos(next.x, next.y, next.z);
			setTransform(b.disp, 0.34f, 0.34f, 0.85f, lookQuat(b.vel.normalize()));
		}
	}

	private static void spawnSpike(ServerLevel lv, Vec3 base, float radialAng, float maxScale, ServerPlayer owner, TamableAnimal caster) {
		// Slight outward slant like an erupting crystalline lance
		float tilt = 0.22f + ThreadLocalRandom.current().nextFloat() * 0.14f;
		Quaternionf rot = new Quaternionf().rotateY(-radialAng + (float) (Math.PI * 0.5)).rotateX(tilt);
		Display.ItemDisplay d = spawnVfx(lv, base.add(0, -0.35, 0), "ew_spike", maxScale * 0.4f, 0.12f, maxScale * 0.4f, rot);
		if (d == null) return;
		Spike sp = new Spike();
		sp.disp = d;
		sp.base = base;
		sp.yaw = -radialAng + (float) (Math.PI * 0.5);
		sp.tilt = tilt;
		sp.maxScale = maxScale;
		sp.maxAge = 24;
		sp.owner = owner;
		sp.caster = caster;
		SPIKES.add(sp);
		lv.sendParticles(EW_SOUL, base.x, base.y + 0.35, base.z, 5, 0.25, 0.2, 0.25, 0);
		lv.sendParticles(EW_VIO, base.x, base.y + 0.25, base.z, 4, 0.22, 0.15, 0.22, 0);
	}

	private static void tickSpikes() {
		if (SPIKES.isEmpty()) return;
		var it = SPIKES.iterator();
		while (it.hasNext()) {
			Spike sp = it.next();
			sp.age++;
			if (sp.disp == null || sp.disp.isRemoved() || sp.age > sp.maxAge || !(sp.disp.level() instanceof ServerLevel lv)) {
				if (sp.disp != null && !sp.disp.isRemoved()) sp.disp.discard();
				it.remove();
				continue;
			}
			// Fast stab up (ticks 1..5), hold (6..16), retract cleanly (17..24)
			float h;
			if (sp.age <= 5) h = sp.age / 5.0f;
			else if (sp.age <= 16) h = 1.0f;
			else h = Math.max(0.02f, 1.0f - (sp.age - 16) / 8.0f);

			float sx = sp.maxScale * (0.65f + 0.35f * h);
			float sy = sp.maxScale * (0.15f + 1.15f * h);
			Quaternionf rot = new Quaternionf().rotateY(sp.yaw).rotateX(sp.tilt);
			sp.disp.setPos(sp.base.x, sp.base.y - 0.12 + h * 0.65, sp.base.z);
			setTransform(sp.disp, sx, sy, sx, rot);

			if (!sp.hitDone && sp.age == 3) {
				sp.hitDone = true;
				AABB hitBox = new AABB(sp.base.x - 1.15, sp.base.y - 0.5, sp.base.z - 1.15, sp.base.x + 1.15, sp.base.y + 2.4, sp.base.z + 1.15);
				for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, hitBox, x -> x.isAlive() && Foes.caught(x, sp.owner))) {
					Foes.spark(e, lv, sp.owner, 13.0f);
					e.igniteForSeconds(3);
					if (!isBoss(e)) {
						e.setDeltaMovement(e.getDeltaMovement().x * 0.5, 0.64, e.getDeltaMovement().z * 0.5);
						syncVel(e);
					}
					lv.sendParticles(EW_SOUL, e.getX(), e.getY() + 0.9, e.getZ(), 10, 0.3, 0.45, 0.3, 0);
					lv.sendParticles(ParticleTypes.END_ROD, e.getX(), e.getY() + 1.0, e.getZ(), 6, 0.25, 0.4, 0.25, 0.06);
				}
			}
		}
	}

	// ================================================================ HELPERS & CLEANUP
	private static void cleanup(Act a) {
		if (a.orb != null && !a.orb.isRemoved()) a.orb.discard();
		for (Display.ItemDisplay d : a.beam) if (d != null && !d.isRemoved()) d.discard();
		a.beam.clear();
		if (a.axeDisp != null && !a.axeDisp.isRemoved()) a.axeDisp.discard();
		if (a.ringDisp != null && !a.ringDisp.isRemoved()) a.ringDisp.discard();
		if (a.swappedArm != null) swapEmmaArm(a.caster, a, false);
		if (a.kind == Kind.EMMA_SLAM && a.caster.isNoGravity()) a.caster.setNoGravity(false);
	}

	private static void swapEmmaArm(TamableAnimal em, Act a, boolean toFree) {
		if (toFree) {
			Display.ItemDisplay arm = Seat.part(em, "armr");
			if (arm == null) return;
			var cur = ((net.blackmarket.companion.mixin.ItemDisplayAccess) arm).bm$item().get(DataComponents.ITEM_MODEL);
			if (cur != null && cur.getPath().equals("ew_armr") && Seat.has("ew_armr_free")) {
				a.swappedArm = arm;
				a.prevArmModel = cur.getPath();
				((net.blackmarket.companion.mixin.ItemDisplayAccess) arm).bm$set(Seat.as(arm, "ew_armr_free"));
			}
		} else {
			if (a.swappedArm != null && !a.swappedArm.isRemoved() && a.prevArmModel != null) {
				((net.blackmarket.companion.mixin.ItemDisplayAccess) a.swappedArm).bm$set(Seat.as(a.swappedArm, a.prevArmModel));
			}
			a.swappedArm = null;
			a.prevArmModel = null;
		}
	}

	private static LivingEntity resolveTarget(Act a, double maxRange) {
		if (a.targetId != null && a.lv.getEntity(a.targetId) instanceof LivingEntity e && e.isAlive()
			&& Foes.caught(e, a.owner) && e.distanceToSqr(a.caster) <= maxRange * maxRange) {
			return e;
		}
		List<LivingEntity> foes = foesNear(a.owner, a.lv, a.caster.position(), maxRange);
		return foes.isEmpty() ? null : foes.get(0);
	}

	private static void faceAndHold(Life.S st, float yaw, int ticks, int lookId) {
		Life.hold(st, yaw, ticks);
		st.lookId = lookId;
		st.lookUntil = Life.now + ticks;
		lockYaw(st.f, yaw);
	}

	private static void lockYaw(TamableAnimal f, float yaw) {
		f.setYRot(yaw);
		f.yBodyRot = yaw;
		f.setYHeadRot(yaw);
	}

	private static float yawTo(Vec3 from, Vec3 to) {
		return (float) Math.toDegrees(Math.atan2(-(to.x - from.x), to.z - from.z));
	}

	private static Quaternionf lookQuat(Vec3 dir) {
		float yaw = (float) Math.atan2(dir.x, dir.z);
		double h = Math.sqrt(dir.x * dir.x + dir.z * dir.z);
		float pitch = (float) -Math.atan2(dir.y, Math.max(1e-5, h));
		return new Quaternionf().rotateY(yaw).rotateX(pitch);
	}

	private static double distToRay(Vec3 pt, Vec3 origin, Vec3 dir, double maxLen) {
		Vec3 rel = pt.subtract(origin);
		double t = Math.clamp(rel.dot(dir), 0.0, maxLen);
		return pt.distanceTo(origin.add(dir.scale(t)));
	}

	private static double groundY(ServerLevel lv, double x, double refY, double z) {
		int bx = Mth.floor(x), bz = Mth.floor(z), ry = Mth.floor(refY);
		for (int dy = 3; dy >= -5; dy--) {
			BlockPos bp = new BlockPos(bx, ry + dy, bz);
			var shape = lv.getBlockState(bp).getCollisionShape(lv, bp);
			if (!shape.isEmpty() && lv.getBlockState(bp.above()).getCollisionShape(lv, bp.above()).isEmpty()) {
				return bp.getY() + shape.max(Direction.Axis.Y);
			}
		}
		return refY;
	}

	private static boolean isBoss(LivingEntity e) {
		if (e.getMaxHealth() >= 180f) return true;
		for (String t : e.entityTags()) {
			if (t.equals("bm.boss") || t.equals("bm.vboss") || t.equals("bm.gvboss") || t.equals("bm.dsh") || t.equals("bm.velhost")) return true;
		}
		return false;
	}

	private static Display.ItemDisplay spawnVfx(ServerLevel lv, Vec3 pos, String model, float sx, float sy, float sz, Quaternionf rot) {
		Display.ItemDisplay d = EntityTypes.ITEM_DISPLAY.create(lv, EntitySpawnReason.EVENT);
		if (d == null) return null;
		ItemStack it = new ItemStack(Items.PAPER);
		it.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", model));
		d.setPos(pos.x, pos.y, pos.z);
		d.setItemStack(it);
		d.setItemTransform(ItemDisplayContext.FIXED);
		d.setPosRotInterpolationDuration(2);
		d.addTag(VFX_TAG);
		((DisplayAccess) d).bm$setBrightness(new Brightness(15, 15));
		setTransform(d, sx, sy, sz, rot);
		return lv.addFreshEntity(d) ? d : null;
	}

	private static void syncVel(Entity e) {
		e.syncVelocity = true;
		e.needsSync = true;
	}

	private static void setTransform(Display.ItemDisplay d, float sx, float sy, float sz, Quaternionf rot) {
		((DisplayAccess) d).bm$setTransformation(new Transformation(new Vector3f(), rot, new Vector3f(sx, sy, sz), new Quaternionf()));
	}
}
