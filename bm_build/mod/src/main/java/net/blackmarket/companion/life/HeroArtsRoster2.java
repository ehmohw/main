package net.blackmarket.companion.life;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.*;

/**
 * 8.2b: BATCH 2 TIER III CHOREOGRAPHED FOLLOWER ARTS — completes the ENTIRE follower roster!
 *
 * Featured signature arts:
 *   ava, pearlq, neighbor, chef, nia, henry, bender, knight, speech, kw (Eth/WF),
 *   demo (Eth/WF), aristo, kettle, lightbringer, sovereign (Eth/WF), stalker, bones,
 *   PLUS all remaining pack followers:
 *   tul, dennis, fishy, pearl, pistachio, bloo, rufus, ratking, keeper (Eth/WF),
 *   vexis, axel, patch, dryad, lantern, ferro, rex, talus, trivyrn, zib, vornsuit (OwnElite),
 *   and mini/retro buddies (batty, eggbert, count, dragon, inkblot, mireling, cairn,
 *   mimic, cake, sapling, spawner, frog, wil, sky, pxcecil, pxleo, pxemma).
 *
 * Strictly obeys HeroArts battle modes (Aggressive / Neutral / Passive), Tier III lock,
 * Boss Fairness (capped damage, no major debuffs on bosses), and clean VFX teardown.
 */
final class HeroArtsRoster2 {
	private HeroArtsRoster2() {}

	private static final Set<String> SUPPORTED = Set.of(
		"ava", "pearlq", "neighbor", "chef", "nia", "henry", "bender", "knight",
		"speech", "kw", "demo", "aristo", "kettle", "lightbringer", "sovereign", "stalker", "bones",
		"tul", "dennis", "fishy", "pearl", "pistachio", "bloo", "rufus", "ratking",
		"keeper", "vexis", "axel", "patch", "dryad", "lantern", "ferro", "rex", "talus", "trivyrn", "zib",
		"batty", "eggbert", "count", "dragon", "inkblot", "mireling", "cairn", "mimic",
		"cake", "sapling", "spawner", "frog", "wil", "sky", "pxcecil", "pxleo", "pxemma"
	);

	private static final class Move {
		final String key;
		final TamableAnimal caster;
		final Life.S lifeState;
		final ServerPlayer owner;
		final ServerLevel lv;
		final String form; // "", "eth", "wf"
		int tick;
		float yaw;
		UUID targetId;
		Vec3 anchor;
		Vec3 aim;
		final List<Display.ItemDisplay> vfx = new ArrayList<>();
		final List<Vec3> pts = new ArrayList<>();
		final Set<UUID> hitOnce = new HashSet<>();
		boolean air;

		Move(String key, TamableAnimal caster, Life.S lifeState, ServerPlayer owner, ServerLevel lv, String form) {
			this.key = key; this.caster = caster; this.lifeState = lifeState;
			this.owner = owner; this.lv = lv; this.form = form;
			this.anchor = caster.position(); this.aim = caster.position();
		}
	}

	private static final Map<UUID, Move> ACTIVE = new HashMap<>();
	private static final Map<UUID, Integer> COOLDOWN = new HashMap<>();

	static boolean supports(String key) { return SUPPORTED.contains(key); }
	static boolean isBusy(UUID id) { return ACTIVE.containsKey(id); }

	static void stopping() {
		for (Move m : List.copyOf(ACTIVE.values())) cleanup(m);
		ACTIVE.clear();
		COOLDOWN.clear();
	}

	private static void cleanup(Move m) {
		for (Display.ItemDisplay d : m.vfx) if (d != null && !d.isRemoved()) d.discard();
		m.vfx.clear();
		if (m.air && m.caster != null && !m.caster.isRemoved() && m.caster.isNoGravity()) {
			m.caster.setNoGravity(false);
		}
	}

	private static float formMul(String f) { return "wf".equals(f) ? 1.30f : "eth".equals(f) ? 1.22f : 1.0f; }
	private static String formSuf(String f) { return "wf".equals(f) ? "wf" : "eth".equals(f) ? "eth" : "norm"; }

	private static int cooldownTicks(String key, String form) {
		int base = switch (key) {
			case "sovereign", "lightbringer", "kw", "demo", "rex", "vornsuit" -> 600; // 30s
			case "knight", "ava", "pearlq", "chef", "kettle", "stalker", "keeper", "trivyrn" -> 540; // 27s
			default -> 480; // 24s
		};
		if ("wf".equals(form)) return (int) (base * 0.88);
		if ("eth".equals(form)) return (int) (base * 0.92);
		return base;
	}

	// ================================================================ START TRIGGERS
	static void tryStartLife(ServerPlayer p, Life.S st, ServerLevel lv) {
		UUID id = st.f.getUUID();
		if (Life.now < COOLDOWN.getOrDefault(id, 0)) return;
		double range = switch (st.r.key) {
			case "nia", "henry", "bender", "knight", "stalker", "axel", "rufus", "bloo" -> 14.0;
			default -> 18.0;
		};
		List<LivingEntity> foes = HeroArts.eligibleFoes(p, st.f, lv, st.f.position(), range);
		if (foes.isEmpty()) return;
		LivingEntity tgt = HeroArts.pickBestTarget(foes, st.f);
		if (tgt == null) return;

		String form = Forms.of(p, st);
		COOLDOWN.put(id, Life.now + cooldownTicks(st.r.key, form));
		Move m = new Move(st.r.key, st.f, st, p, lv, form);
		m.targetId = tgt.getUUID();
		m.aim = tgt.position();
		m.yaw = HeroArts.yawTo(st.f.position(), tgt.position());
		ACTIVE.put(id, m);

		int hold = switch (st.r.key) {
			case "kw", "sovereign", "lightbringer", "kettle" -> 52;
			default -> 44;
		};
		HeroArts.faceAndHold(st, m.yaw, hold, tgt.getId());
		Life.face(st.f, st.r, "serious", hold - 2);
		String gest = switch (st.r.key) {
			case "knight", "demo", "axel", "talus", "bloo" -> "ha_slam";
			case "nia", "henry", "bender", "stalker" -> "ha_leap";
			case "chef", "aristo", "neighbor", "dennis", "rufus", "bones" -> "ha_flurry";
			case "lightbringer", "sovereign", "keeper", "dryad" -> "ha_hover";
			case "ava", "pearlq", "tul", "kettle" -> "ha_spin";
			default -> "ha_cast";
		};
		Life.gesture(st.f, gest, Math.min(42, hold - 4), tgt.getId());
		playStartCue(m);
	}

	/** Elite Vorn Suit (OwnElite — Tier III innate alien commander art!) */
	static void scanEliteVorn(MinecraftServer srv) {
		if (srv == null) return;
		for (ServerPlayer p : srv.getPlayerList().getPlayers()) {
			if (p.isRemoved() || p.isSpectator() || !(p.level() instanceof ServerLevel lv)) continue;
			Wolf vo = OwnElite.body(p);
			if (vo == null || !vo.isAlive() || vo.isOrderedToSit() || vo.isPassenger() || vo.level() != lv) continue;
			if (ACTIVE.containsKey(vo.getUUID()) || Life.now < COOLDOWN.getOrDefault(vo.getUUID(), 0)) continue;
			List<LivingEntity> foes = HeroArts.eligibleFoes(p, vo, lv, vo.position(), 18.0);
			if (foes.isEmpty()) continue;
			COOLDOWN.put(vo.getUUID(), Life.now + cooldownTicks("vornsuit", ""));
			Move m = new Move("vornsuit", vo, null, p, lv, "");
			m.targetId = foes.get(0).getUUID();
			m.aim = foes.get(0).position();
			m.yaw = HeroArts.yawTo(vo.position(), m.aim);
			ACTIVE.put(vo.getUUID(), m);
			playStartCue(m);
		}
	}

	private static void playStartCue(Move m) {
		BlockPos bp = m.caster.blockPosition();
		switch (m.key) {
			case "ava", "pearlq", "pearl", "henry" -> m.lv.playSound(null, bp, SoundEvents.TRIDENT_RIPTIDE_2.value(), SoundSource.NEUTRAL, 0.62f, 1.25f);
			case "chef" -> m.lv.playSound(null, bp, SoundEvents.FIRECHARGE_USE, SoundSource.NEUTRAL, 0.62f, 1.15f);
			case "bender" -> m.lv.playSound(null, bp, SoundEvents.BREEZE_SHOOT, SoundSource.NEUTRAL, 0.65f, 0.85f);
			case "kw", "demo" -> m.lv.playSound(null, bp, SoundEvents.TRIDENT_THUNDER.value(), SoundSource.NEUTRAL, 0.50f, 1.45f);
			case "lightbringer", "keeper" -> m.lv.playSound(null, bp, SoundEvents.BELL_RESONATE, SoundSource.NEUTRAL, 0.65f, 1.35f);
			case "sovereign", "stalker", "vexis" -> m.lv.playSound(null, bp, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.NEUTRAL, 0.65f, 0.62f);
			case "bones" -> m.lv.playSound(null, bp, SoundEvents.SKELETON_AMBIENT, SoundSource.NEUTRAL, 0.65f, 1.25f);
			case "kettle" -> m.lv.playSound(null, bp, SoundEvents.FIRE_EXTINGUISH, SoundSource.NEUTRAL, 0.62f, 1.65f);
			default -> m.lv.playSound(null, bp, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.60f, 1.35f);
		}
	}

	// ================================================================ TICK LOOP
	static void tickAll() {
		if (ACTIVE.isEmpty()) return;
		for (UUID id : List.copyOf(ACTIVE.keySet())) {
			Move m = ACTIVE.get(id);
			if (m == null) continue;
			if (!m.caster.isAlive() || m.caster.isRemoved() || m.owner.isRemoved() || m.caster.level() != m.lv
				|| m.caster.isOrderedToSit() || HeroArts.battleMode(m.lv.getServer(), m.owner, m.caster) == 2) {
				cleanup(m);
				ACTIVE.remove(id);
				continue;
			}
			m.tick++;
			m.caster.getNavigation().stop();
			boolean done = switch (m.key) {
				case "ava" -> tickAva(m);
				case "pearlq", "pearl" -> tickPearl(m);
				case "neighbor" -> tickNeighbor(m);
				case "chef" -> tickChef(m);
				case "nia" -> tickNia(m);
				case "henry" -> tickHenry(m);
				case "bender" -> tickBender(m);
				case "knight" -> tickKnight(m);
				case "speech" -> tickSpeech(m);
				case "kw" -> tickKillerWatt(m);
				case "demo" -> tickDemo(m);
				case "aristo" -> tickAristo(m);
				case "kettle" -> tickKettle(m);
				case "lightbringer" -> tickLightbringer(m);
				case "sovereign" -> tickSovereign(m);
				case "stalker" -> tickStalker(m);
				case "bones" -> tickBones(m);
				case "tul" -> tickTullius(m);
				case "dennis" -> tickDennis(m);
				case "fishy" -> tickFishy(m);
				case "pistachio" -> tickPistachio(m);
				case "bloo" -> tickBloo(m);
				case "rufus", "ratking" -> tickRatRoyalty(m);
				case "keeper" -> tickKeeper(m);
				case "vexis" -> tickVexis(m);
				case "axel" -> tickAxel(m);
				case "patch" -> tickPatch(m);
				case "dryad" -> tickDryad(m);
				case "lantern" -> tickLantern(m);
				case "ferro" -> tickFerro(m);
				case "rex" -> tickRex(m);
				case "talus", "cairn" -> tickTalus(m);
				case "trivyrn" -> tickTrivyrn(m);
				case "vornsuit" -> tickVornSuit(m);
				default -> tickMiniSignature(m);
			};
			if (done) {
				cleanup(m);
				ACTIVE.remove(id);
			}
		}
	}

	private static LivingEntity targetOf(Move m, double maxR) {
		if (m.targetId != null && m.lv.getEntity(m.targetId) instanceof LivingEntity e && e.isAlive()
			&& Foes.caught(e, m.owner) && !e.entityTags().contains(Duel.IDLE) && e.distanceToSqr(m.caster) <= maxR * maxR) {
			return e;
		}
		List<LivingEntity> foes = HeroArts.hitFoes(m.owner, m.caster, m.lv, m.caster.position(), maxR);
		return foes.isEmpty() ? null : foes.get(0);
	}

	// ================================================================ 1. QUEEN AVA — Sovereign Tide Crown Wave
	private static boolean tickAva(Move m) {
		DustParticleOptions aqua = new DustParticleOptions(0x52DCFF, 1.4f);
		DustParticleOptions gold = new DustParticleOptions(0xFFE068, 1.25f);
		if (m.tick == 1) {
			Display.ItemDisplay cr = HeroArts.spawnVfx(m.lv, m.aim.add(0, 3.8, 0), "ha2_tide_crown", 1.8f, 1.8f, 1.8f, new Quaternionf());
			if (cr != null) m.vfx.add(cr);
		}
		if (m.tick <= 22 && !m.vfx.isEmpty() && !m.vfx.get(0).isRemoved()) {
			float u = m.tick / 22.0f;
			m.vfx.get(0).setPos(m.aim.x, m.aim.y + 3.8 - u * 2.5, m.aim.z);
			HeroArts.setTransform(m.vfx.get(0), 1.8f + u * 0.6f, 1.8f, 1.8f + u * 0.6f, new Quaternionf().rotateY(m.tick * 0.18f));
			if (m.tick % 2 == 0) m.lv.sendParticles(aqua, m.aim.x, m.aim.y + 0.5, m.aim.z, 8, 1.8, 0.3, 1.8, 0);
		}
		if (m.tick == 22) {
			HeroArts.impactFrame(m.lv, m.aim.add(0, 1.0, 0), 0xFF66E6FF, aqua, gold, 28);
			m.lv.sendParticles(ParticleTypes.SPLASH, m.aim.x, m.aim.y + 0.8, m.aim.z, 32, 2.2, 0.7, 2.2, 0.12);
			m.lv.playSound(null, BlockPos.containing(m.aim), SoundEvents.TRIDENT_RIPTIDE_3.value(), SoundSource.NEUTRAL, 0.72f, 1.05f);
			for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.aim, 5.4)) {
				HeroArts.dealFairDamage(m.lv, m.owner, e, 16.5f, 16.0f);
				if (!HeroArts.isBoss(e)) {
					Vec3 out = e.position().subtract(m.aim).multiply(1, 0, 1);
					if (out.lengthSqr() > 0.01) out = out.normalize();
					e.setDeltaMovement(out.x * 0.95, 0.50, out.z * 0.95);
					HeroArts.syncVel(e);
				}
			}
			if (m.owner.distanceTo(m.caster) <= 16.0) m.owner.heal(2.5f);
		}
		return m.tick >= 36;
	}

	// ================================================================ 2. QUEEN PEARL & PEARLMAN — Abyssal Pearl Cascade
	private static boolean tickPearl(Move m) {
		DustParticleOptions nacre = new DustParticleOptions(0xF8E4FF, 1.35f);
		DustParticleOptions tide = new DustParticleOptions(0x70D8FF, 1.25f);
		if (m.tick == 1) {
			for (int i = 0; i < 6; i++) {
				Display.ItemDisplay orb = HeroArts.spawnVfx(m.lv, m.caster.position().add(0, 1.4, 0), "ha2_pearl_orb", 0.78f, 0.78f, 0.78f, new Quaternionf());
				if (orb != null) m.vfx.add(orb);
			}
		}
		if (m.tick <= 34) {
			float u = m.tick / 34.0f;
			LivingEntity tgt = targetOf(m, 18.0);
			if (tgt != null) m.aim = tgt.position();
			Vec3 center = m.caster.position().lerp(m.aim, Math.min(1.0, u * 1.25));
			double r = 1.2 + Math.sin(u * Math.PI) * 3.4;
			for (int i = 0; i < m.vfx.size(); i++) {
				Display.ItemDisplay orb = m.vfx.get(i);
				if (orb == null || orb.isRemoved()) continue;
				double a = u * Math.PI * 4.2 + i * (Math.PI / 3.0);
				Vec3 p = center.add(Math.cos(a) * r, 1.15 + Math.sin(a * 2.0) * 0.45, Math.sin(a) * r);
				orb.setPos(p.x, p.y, p.z);
				HeroArts.setTransform(orb, 0.82f, 0.82f, 0.82f, new Quaternionf().rotateY(m.tick * 0.35f));
				if (m.tick % 2 == 0) m.lv.sendParticles(i % 2 == 0 ? nacre : tide, p.x, p.y, p.z, 2, 0.1, 0.1, 0.1, 0);
			}
			if (m.tick == 16 || m.tick == 30) {
				HeroArts.impactFrame(m.lv, center.add(0, 1.0, 0), 0xFFFFEEFF, nacre, tide, 18);
				m.lv.playSound(null, BlockPos.containing(center), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.65f, 1.45f);
				for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, center, r + 1.2)) {
					HeroArts.dealFairDamage(m.lv, m.owner, e, 9.0f, 8.5f);
				}
			}
		}
		return m.tick >= 38;
	}

	// ================================================================ 3. THE NEIGHBOR — Porch Ambush (Shovel + Bear Trap!)
	private static boolean tickNeighbor(Move m) {
		DustParticleOptions iron = new DustParticleOptions(0xC8D2DC, 1.3f);
		DustParticleOptions dirt = new DustParticleOptions(0x9A6A3E, 1.2f);
		if (m.tick == 1) {
			double gy = HeroArts.groundY(m.lv, m.aim.x, m.aim.y, m.aim.z);
			m.aim = new Vec3(m.aim.x, gy, m.aim.z);
			Display.ItemDisplay trap = HeroArts.spawnVfx(m.lv, m.aim.add(0, 0.12, 0), "ha2_beartrap", 1.55f, 1.55f, 1.55f, new Quaternionf());
			if (trap != null) m.vfx.add(trap);
			for (int i = 0; i < 3; i++) {
				Display.ItemDisplay sh = HeroArts.spawnVfx(m.lv, m.caster.position().add(0, 1.2, 0), "ha2_shovel", 1.05f, 1.05f, 1.05f, new Quaternionf());
				if (sh != null) m.vfx.add(sh);
			}
		}
		if (m.tick == 12) {
			// SNAP! Bear trap clamps down!
			HeroArts.impactFrame(m.lv, m.aim.add(0, 0.5, 0), 0xFFE8F0FF, iron, dirt, 18);
			m.lv.playSound(null, BlockPos.containing(m.aim), SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.NEUTRAL, 0.78f, 0.65f);
			for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.aim, 3.4)) {
				HeroArts.dealFairDamage(m.lv, m.owner, e, 10.0f, 9.0f);
				HeroArts.safeDebuff(e, MobEffects.SLOWNESS, 70, 1);
			}
		}
		// 3 spinning shovels fly in!
		for (int i = 1; i < m.vfx.size(); i++) {
			Display.ItemDisplay sh = m.vfx.get(i);
			if (sh == null || sh.isRemoved()) continue;
			int start = 8 + (i - 1) * 6;
			if (m.tick < start) continue;
			float u = Math.min(1.0f, (m.tick - start) / 14.0f);
			Vec3 p = m.caster.position().add(0, 1.2, 0).lerp(m.aim.add(0, 0.9, 0), u).add(0, Math.sin(u * Math.PI) * 1.1, 0);
			sh.setPos(p.x, p.y, p.z);
			HeroArts.setTransform(sh, 1.1f, 1.1f, 1.1f, new Quaternionf().rotateY((float) Math.toRadians(-m.yaw)).rotateX(m.tick * 0.95f));
			if (m.tick == start + 14) {
				m.lv.playSound(null, BlockPos.containing(p), SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, 0.55f, 1.45f);
				for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, p, 2.8)) {
					HeroArts.dealFairDamage(m.lv, m.owner, e, 6.2f, 5.0f);
				}
				sh.discard();
			}
		}
		return m.tick >= 38;
	}

	// ================================================================ 4. THE CHEF — Flambé Skillet Storm & Golden Carrots!
	private static boolean tickChef(Move m) {
		DustParticleOptions fire = new DustParticleOptions(0xFF7224, 1.4f);
		DustParticleOptions gold = new DustParticleOptions(0xFFE052, 1.25f);
		if (m.tick == 1) {
			Display.ItemDisplay pan = HeroArts.spawnVfx(m.lv, m.aim.add(0, 2.8, 0), "ha2_skillet", 1.85f, 1.85f, 1.85f, new Quaternionf());
			if (pan != null) m.vfx.add(pan);
			for (int i = 0; i < 6; i++) {
				double a = i * (Math.PI / 3.0);
				Display.ItemDisplay car = HeroArts.spawnVfx(m.lv, m.aim.add(Math.cos(a) * 2.2, 4.6 + (i % 2) * 0.8, Math.sin(a) * 2.2), "ha2_carrot_gold", 0.85f, 0.85f, 0.85f, new Quaternionf());
				if (car != null) m.vfx.add(car);
			}
		}
		if (m.tick <= 26 && !m.vfx.isEmpty()) {
			if (!m.vfx.get(0).isRemoved()) {
				float flip = m.tick <= 18 ? m.tick * 0.35f : (float) Math.PI * 2.0f;
				m.vfx.get(0).setPos(m.aim.x, m.aim.y + 2.4 + Math.sin(m.tick * 0.25) * 0.4, m.aim.z);
				HeroArts.setTransform(m.vfx.get(0), 1.9f, 1.9f, 1.9f, new Quaternionf().rotateY(m.tick * 0.25f).rotateX(flip));
				m.lv.sendParticles(ParticleTypes.FLAME, m.aim.x, m.aim.y + 1.8, m.aim.z, 6, 1.2, 0.4, 1.2, 0.05);
			}
			for (int i = 1; i < m.vfx.size(); i++) {
				Display.ItemDisplay car = m.vfx.get(i);
				if (car == null || car.isRemoved()) continue;
				float u = Math.min(1.0f, m.tick / 22.0f);
				double a = i * (Math.PI / 3.0) + m.tick * 0.14;
				car.setPos(m.aim.x + Math.cos(a) * 2.1, m.aim.y + 4.8 - u * 4.2, m.aim.z + Math.sin(a) * 2.1);
				HeroArts.setTransform(car, 0.9f, 0.9f, 0.9f, new Quaternionf().rotateY(m.tick * 0.4f));
			}
			if (m.tick == 22) {
				HeroArts.impactFrame(m.lv, m.aim.add(0, 1.0, 0), 0xFFFFAE42, fire, gold, 26);
				m.lv.playSound(null, BlockPos.containing(m.aim), SoundEvents.BLAZE_SHOOT, SoundSource.NEUTRAL, 0.72f, 1.05f);
				for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.aim, 4.6)) {
					HeroArts.dealFairDamage(m.lv, m.owner, e, 16.0f, 15.0f);
					e.igniteForSeconds(5);
				}
				if (m.owner.distanceTo(m.caster) <= 16.0) {
					m.owner.heal(3.0f);
					m.lv.sendParticles(ParticleTypes.HEART, m.owner.getX(), m.owner.getY() + 1.5, m.owner.getZ(), 4, 0.4, 0.3, 0.4, 0.02);
				}
			}
		}
		return m.tick >= 34;
	}

	// ================================================================ 5. NIA — Feline Pounce Claw Flurry!
	private static boolean tickNia(Move m) {
		DustParticleOptions pink = new DustParticleOptions(0xFF72C8, 1.35f);
		DustParticleOptions white = new DustParticleOptions(0xFFF2FA, 1.15f);
		if (m.tick == 6 || m.tick == 14 || m.tick == 22) {
			int step = (m.tick - 6) / 8;
			LivingEntity tgt = targetOf(m, 14.0);
			if (tgt != null) m.aim = tgt.position();
			double a = Math.toRadians(m.yaw) + (step - 1) * 1.1;
			Vec3 hop = m.aim.add(Math.cos(a) * 1.6, 0.4, Math.sin(a) * 1.6);
			m.caster.setDeltaMovement(hop.subtract(m.caster.position()).scale(0.55));
			HeroArts.syncVel(m.caster);
			Display.ItemDisplay claw = HeroArts.spawnVfx(m.lv, m.aim.add(0, 1.05, 0), "ha2_claw_arc", 1.55f, 1.55f, 1.55f, new Quaternionf().rotateY((float) -a).rotateZ((step - 1) * 0.65f));
			if (claw != null) m.vfx.add(claw);
			HeroArts.impactFrame(m.lv, m.aim.add(0, 1.0, 0), 0xFFFF96DC, pink, white, 12);
			m.lv.playSound(null, BlockPos.containing(m.aim), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.NEUTRAL, 0.65f, 1.35f + step * 0.16f);
			for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.aim, 3.2)) {
				HeroArts.dealFairDamage(m.lv, m.owner, e, 6.2f, 5.5f);
			}
		}
		return m.tick >= 30;
	}

	// ================================================================ 6. HENRY — Giant Spectral Cod Slap Frenzy!
	private static boolean tickHenry(Move m) {
		DustParticleOptions aqua = new DustParticleOptions(0x5AE2FF, 1.35f);
		DustParticleOptions foam = new DustParticleOptions(0xE8FCFF, 1.2f);
		if (m.tick == 1) {
			Display.ItemDisplay cod = HeroArts.spawnVfx(m.lv, m.caster.position().add(0, 1.3, 0), "ha2_cod_giant", 1.7f, 1.7f, 1.7f, new Quaternionf());
			if (cod != null) m.vfx.add(cod);
		}
		if (m.tick <= 26 && !m.vfx.isEmpty() && !m.vfx.get(0).isRemoved()) {
			float u = m.tick / 26.0f;
			double a = u * Math.PI * 3.5;
			Vec3 p = m.aim.add(Math.cos(a) * 1.4, 1.15 + Math.sin(u * Math.PI) * 0.7, Math.sin(a) * 1.4);
			m.vfx.get(0).setPos(p.x, p.y, p.z);
			HeroArts.setTransform(m.vfx.get(0), 1.85f, 1.85f, 1.85f, new Quaternionf().rotateY((float) (-a * 1.5)).rotateZ(0.4f));
			if (m.tick == 12 || m.tick == 22) {
				HeroArts.impactFrame(m.lv, m.aim.add(0, 1.0, 0), 0xFF7CEEFF, aqua, foam, 18);
				m.lv.sendParticles(ParticleTypes.SPLASH, m.aim.x, m.aim.y + 1.0, m.aim.z, 24, 1.2, 0.5, 1.2, 0.12);
				m.lv.playSound(null, BlockPos.containing(m.aim), SoundEvents.FISH_SWIM, SoundSource.NEUTRAL, 0.85f, 1.25f);
				for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.aim, 3.8)) {
					HeroArts.dealFairDamage(m.lv, m.owner, e, 8.8f, 8.0f);
					if (!HeroArts.isBoss(e)) {
						Vec3 out = e.position().subtract(m.caster.position()).multiply(1, 0, 1);
						if (out.lengthSqr() > 0.01) out = out.normalize();
						e.setDeltaMovement(out.x * 1.15, 0.42, out.z * 1.15);
						HeroArts.syncVel(e);
					}
				}
			}
		}
		return m.tick >= 30;
	}

	// ================================================================ 7. BENDER — Alpha Hound Dash & Sonic Bark Ring!
	private static boolean tickBender(Move m) {
		DustParticleOptions gold = new DustParticleOptions(0xFFD648, 1.4f);
		DustParticleOptions cream = new DustParticleOptions(0xFFF6D2, 1.2f);
		if (m.tick <= 14) {
			Vec3 p = m.anchor.lerp(m.aim, m.tick / 14.0);
			m.caster.setDeltaMovement(p.subtract(m.caster.position()).scale(0.55));
			HeroArts.syncVel(m.caster);
			if (m.tick % 4 == 0) {
				Display.ItemDisplay paw = HeroArts.spawnVfx(m.lv, m.caster.position().add(0, 0.12, 0), "ha2_paw_stamp", 1.1f, 0.3f, 1.1f, new Quaternionf().rotateY((float) Math.toRadians(-m.yaw)));
				if (paw != null) m.vfx.add(paw);
			}
		}
		if (m.tick == 16) {
			Display.ItemDisplay ring = HeroArts.spawnVfx(m.lv, m.caster.position().add(0, 0.8, 0), "ha2_bark_ring", 1.2f, 0.5f, 1.2f, new Quaternionf());
			if (ring != null) m.vfx.add(ring);
			HeroArts.impactFrame(m.lv, m.caster.position().add(0, 0.9, 0), 0xFFFFE268, gold, cream, 24);
			m.lv.playSound(null, m.caster.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.NEUTRAL, 0.50f, 1.35f);
			for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.caster.position(), 5.6)) {
				HeroArts.dealFairDamage(m.lv, m.owner, e, 16.0f, 15.0f);
				if (!HeroArts.isBoss(e)) {
					Vec3 out = e.position().subtract(m.caster.position()).multiply(1, 0, 1);
					if (out.lengthSqr() > 0.01) out = out.normalize();
					e.setDeltaMovement(out.x * 1.15, 0.45, out.z * 1.15);
					HeroArts.syncVel(e);
				}
			}
		}
		if (m.tick >= 17 && m.tick <= 30 && !m.vfx.isEmpty()) {
			Display.ItemDisplay ring = m.vfx.get(m.vfx.size() - 1);
			if (ring != null && !ring.isRemoved()) {
				float sc = 1.2f + ((m.tick - 16) / 14.0f) * 9.0f;
				HeroArts.setTransform(ring, sc, 0.45f, sc, new Quaternionf().rotateY(m.tick * 0.2f));
			}
		}
		return m.tick >= 34;
	}

	// ================================================================ 8. HOLLOW STATUE KNIGHT — Ancient Stone Blade & Rune Monoliths!
	private static boolean tickKnight(Move m) {
		DustParticleOptions stone = new DustParticleOptions(0xA4B2C2, 1.4f);
		DustParticleOptions rune = new DustParticleOptions(0x70E6FF, 1.35f);
		if (m.tick == 1) {
			Display.ItemDisplay blade = HeroArts.spawnVfx(m.lv, m.aim.add(0, 4.4, 0), "ha2_stone_blade", 2.2f, 2.2f, 2.2f, new Quaternionf().rotateY((float) Math.toRadians(-m.yaw)).rotateX(-0.9f));
			if (blade != null) m.vfx.add(blade);
		}
		if (m.tick <= 18 && !m.vfx.isEmpty() && !m.vfx.get(0).isRemoved()) {
			float u = m.tick / 18.0f;
			m.vfx.get(0).setPos(m.aim.x, m.aim.y + 4.4 - u * u * 3.1, m.aim.z);
			HeroArts.setTransform(m.vfx.get(0), 2.3f, 2.3f, 2.3f, new Quaternionf().rotateY((float) Math.toRadians(-m.yaw)).rotateX(-0.9f + u * u * 1.9f));
		}
		if (m.tick == 18) {
			HeroArts.impactFrame(m.lv, m.aim.add(0, 0.9, 0), 0xFF88EEFF, stone, rune, 28);
			m.lv.playSound(null, BlockPos.containing(m.aim), SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, 0.75f, 0.55f);
			for (int i = 0; i < 4; i++) {
				double a = i * (Math.PI * 0.5) + 0.4;
				double x = m.aim.x + Math.cos(a) * 2.7, z = m.aim.z + Math.sin(a) * 2.7;
				double y = HeroArts.groundY(m.lv, x, m.aim.y, z);
				Display.ItemDisplay pil = HeroArts.spawnVfx(m.lv, new Vec3(x, y + 1.1, z), "ha2_rune_pillar", 1.15f, 1.85f, 1.15f, new Quaternionf().rotateY((float) a));
				if (pil != null) m.vfx.add(pil);
			}
			for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.aim, 4.8)) {
				HeroArts.dealFairDamage(m.lv, m.owner, e, 17.5f, 16.5f);
				if (!HeroArts.isBoss(e)) { e.setDeltaMovement(0, 0.55, 0); HeroArts.syncVel(e); }
			}
		}
		return m.tick >= 36;
	}

	// ================================================================ 9. THE SPEECH BUBBLE — Colossal [SHOUT!!] Sonic Wave!
	private static boolean tickSpeech(Move m) {
		DustParticleOptions yel = new DustParticleOptions(0xFFE048, 1.4f);
		DustParticleOptions red = new DustParticleOptions(0xF0344C, 1.35f);
		if (m.tick == 1) {
			Display.ItemDisplay sh = HeroArts.spawnVfx(m.lv, m.caster.position().add(0, 1.6, 0), "ha2_speech_shout", 0.5f, 0.5f, 0.5f, new Quaternionf().rotateY((float) Math.toRadians(-m.yaw)));
			if (sh != null) m.vfx.add(sh);
		}
		if (m.tick <= 24 && !m.vfx.isEmpty() && !m.vfx.get(0).isRemoved()) {
			float u = m.tick / 24.0f;
			Vec3 p = m.caster.position().lerp(m.aim, Math.min(1.0, u * 1.1)).add(0, 1.5, 0);
			float sc = 0.7f + u * 2.2f;
			m.vfx.get(0).setPos(p.x, p.y, p.z);
			HeroArts.setTransform(m.vfx.get(0), sc, sc, 1.0f, new Quaternionf().rotateY((float) Math.toRadians(-m.yaw)));
			if (m.tick == 16) {
				HeroArts.impactFrame(m.lv, p, 0xFFFFE45C, yel, red, 24);
				m.lv.playSound(null, BlockPos.containing(p), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.NEUTRAL, 0.52f, 1.45f);
				for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, p, 5.5)) {
					HeroArts.dealFairDamage(m.lv, m.owner, e, 15.0f, 15.0f);
					if (!HeroArts.isBoss(e)) {
						Vec3 out = e.position().subtract(m.caster.position()).multiply(1, 0, 1);
						if (out.lengthSqr() > 0.01) out = out.normalize();
						e.setDeltaMovement(out.x * 1.35, 0.45, out.z * 1.35);
						HeroArts.syncVel(e);
					}
				}
			}
		}
		return m.tick >= 30;
	}

	// ================================================================ 10. KILLERWATT — 4 Tesla Pylons & Megavolt Cage (Eth/WF!)
	private static boolean tickKillerWatt(Move m) {
		float mul = formMul(m.form);
		String suf = formSuf(m.form);
		int col = "wf".equals(m.form) ? 0xFF56E4FF : "eth".equals(m.form) ? 0xFFE6C8FF : 0xFFFFF25C;
		DustParticleOptions d1 = new DustParticleOptions(col & 0xFFFFFF, 1.45f);
		DustParticleOptions d2 = new DustParticleOptions("wf".equals(m.form) ? 0x1C88F5 : 0xFFFFFF, 1.25f);
		if (m.tick == 1) {
			double gy = HeroArts.groundY(m.lv, m.aim.x, m.aim.y, m.aim.z);
			m.anchor = new Vec3(m.aim.x, gy, m.aim.z);
			for (int i = 0; i < 4; i++) {
				double a = i * (Math.PI * 0.5) + 0.35;
				Vec3 p = m.anchor.add(Math.cos(a) * 3.4, 0, Math.sin(a) * 3.4);
				double py = HeroArts.groundY(m.lv, p.x, gy, p.z);
				Vec3 gp = new Vec3(p.x, py, p.z);
				m.pts.add(gp);
				Display.ItemDisplay pyl = HeroArts.spawnVfx(m.lv, gp.add(0, 0.9, 0), "ha2_tesla_" + suf, 1.15f, 1.45f, 1.15f, new Quaternionf());
				if (pyl != null) m.vfx.add(pyl);
			}
		}
		if (m.tick <= 24 && m.pts.size() == 4) {
			// Electric arcs crackling between the 4 pylons!
			for (int i = 0; i < 4; i++) {
				Vec3 a = m.pts.get(i).add(0, 1.5, 0), b = m.pts.get((i + 1) % 4).add(0, 1.5, 0);
				Vec3 mid = a.lerp(b, (m.tick % 5) / 4.0);
				m.lv.sendParticles(i % 2 == 0 ? d1 : d2, mid.x, mid.y, mid.z, 3, 0.12, 0.12, 0.12, 0);
			}
			if (m.tick % 6 == 0) m.lv.playSound(null, BlockPos.containing(m.anchor), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.52f, 1.65f);
		}
		if (m.tick == 25) {
			Display.ItemDisplay bolt = HeroArts.spawnVfx(m.lv, m.anchor.add(0, 3.0, 0), "ha2_bolt_" + suf, 1.45f, 4.5f, 1.45f, new Quaternionf());
			if (bolt != null) m.vfx.add(bolt);
			HeroArts.impactFrame(m.lv, m.anchor.add(0, 1.2, 0), col, d1, d2, 32);
			m.lv.playSound(null, BlockPos.containing(m.anchor), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.NEUTRAL, 0.58f, 1.25f);
			for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.anchor, 5.2)) {
				HeroArts.dealFairDamage(m.lv, m.owner, e, 18.0f * mul, 17.0f);
				if ("wf".equals(m.form)) e.igniteForSeconds(5);
				HeroArts.safeDebuff(e, MobEffects.SLOWNESS, 70, 1);
			}
		}
		return m.tick >= 40;
	}

	// ================================================================ 11. DEMOCRATUS — Storm Senate Gavel Decree (Eth/WF!)
	private static boolean tickDemo(Move m) {
		float mul = formMul(m.form);
		String suf = formSuf(m.form);
		int col = "wf".equals(m.form) ? 0xFF56E4FF : "eth".equals(m.form) ? 0xFFE6C8FF : 0xFFFFE45C;
		DustParticleOptions d1 = new DustParticleOptions(col & 0xFFFFFF, 1.45f);
		DustParticleOptions d2 = new DustParticleOptions(0x78D8FF, 1.3f);
		if (m.tick == 1) {
			Display.ItemDisplay gav = HeroArts.spawnVfx(m.lv, m.aim.add(0, 4.6, 0), "ha2_gavel_" + suf, 2.3f, 2.3f, 2.3f, new Quaternionf().rotateY((float) Math.toRadians(-m.yaw)).rotateX(-1.1f));
			if (gav != null) m.vfx.add(gav);
		}
		if (m.tick <= 20 && !m.vfx.isEmpty() && !m.vfx.get(0).isRemoved()) {
			float u = m.tick / 20.0f;
			m.vfx.get(0).setPos(m.aim.x, m.aim.y + 4.6 - u * u * 3.2, m.aim.z);
			HeroArts.setTransform(m.vfx.get(0), 2.4f, 2.4f, 2.4f, new Quaternionf().rotateY((float) Math.toRadians(-m.yaw)).rotateX(-1.1f + u * u * 2.5f));
		}
		if (m.tick == 20) {
			HeroArts.impactFrame(m.lv, m.aim.add(0, 1.0, 0), col, d1, d2, 30);
			m.lv.playSound(null, BlockPos.containing(m.aim), SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, 0.72f, 0.62f);
			m.lv.playSound(null, BlockPos.containing(m.aim), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.NEUTRAL, 0.55f, 1.15f);
			for (int i = 0; i < 4; i++) {
				double a = i * (Math.PI * 0.5);
				Vec3 p = m.aim.add(Math.cos(a) * 3.0, 2.6, Math.sin(a) * 3.0);
				Display.ItemDisplay b = HeroArts.spawnVfx(m.lv, p, "ha2_bolt_" + suf, 0.9f, 3.6f, 0.9f, new Quaternionf());
				if (b != null) m.vfx.add(b);
			}
			for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.aim, 5.2)) {
				HeroArts.dealFairDamage(m.lv, m.owner, e, 17.5f * mul, 17.0f);
				if ("wf".equals(m.form)) e.igniteForSeconds(4);
			}
		}
		return m.tick >= 36;
	}

	// ================================================================ 12. ARISTOCRATUS — Gilded Rapier Precision Volley
	private static boolean tickAristo(Move m) {
		DustParticleOptions gold = new DustParticleOptions(0xFFE068, 1.35f);
		DustParticleOptions white = new DustParticleOptions(0xFFFFFF, 1.15f);
		if (m.tick == 6 || m.tick == 14 || m.tick == 22) {
			int idx = (m.tick - 6) / 8;
			LivingEntity tgt = targetOf(m, 16.0);
			if (tgt != null) { m.aim = tgt.position(); m.yaw = HeroArts.yawTo(m.caster.position(), m.aim); }
			double rad = Math.toRadians(m.yaw);
			Vec3 dir = new Vec3(-Math.sin(rad), 0, Math.cos(rad));
			Vec3 start = m.caster.position().add(0, 1.25, 0).add(dir.scale(1.0));
			Display.ItemDisplay rap = HeroArts.spawnVfx(m.lv, start, "ha2_rapier_arc", 0.9f, 0.9f, 2.4f, HeroArts.lookQuat(dir));
			if (rap != null) { m.vfx.add(rap); m.pts.add(dir); }
			m.lv.playSound(null, m.caster.blockPosition(), SoundEvents.TRIDENT_THROW.value(), SoundSource.NEUTRAL, 0.65f, 1.35f + idx * 0.14f);
		}
		for (int i = 0; i < m.vfx.size(); i++) {
			Display.ItemDisplay r = m.vfx.get(i);
			if (r == null || r.isRemoved()) continue;
			Vec3 next = r.position().add(m.pts.get(i).scale(1.15));
			r.setPos(next.x, next.y, next.z);
			m.lv.sendParticles(i % 2 == 0 ? gold : white, next.x, next.y, next.z, 2, 0.12, 0.12, 0.12, 0);
			for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, next, 1.8)) {
				if (!m.hitOnce.add(UUID.nameUUIDFromBytes((e.getUUID() + ":" + i).getBytes()))) continue;
				HeroArts.dealFairDamage(m.lv, m.owner, e, 7.2f, 6.0f);
				HeroArts.impactFrame(m.lv, e.position().add(0, 1.0, 0), 0xFFFFE884, gold, white, 10);
			}
		}
		return m.tick >= 36;
	}

	// ================================================================ 13. KETTLE — Pressurized Steam Whistle Geyser!
	private static boolean tickKettle(Move m) {
		DustParticleOptions steam = new DustParticleOptions(0xEFF8FF, 1.55f);
		DustParticleOptions hot = new DustParticleOptions(0xFF7238, 1.35f);
		if (m.tick <= 18) {
			// Rattling pressure buildup!
			m.lv.sendParticles(ParticleTypes.CLOUD, m.caster.getX(), m.caster.getY() + 1.3, m.caster.getZ(), 4, 0.25, 0.2, 0.25, 0.08);
			m.lv.sendParticles(hot, m.caster.getX(), m.caster.getY() + 0.9, m.caster.getZ(), 3, 0.35, 0.25, 0.35, 0);
			if (m.tick % 5 == 0) m.lv.playSound(null, m.caster.blockPosition(), SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.NEUTRAL, 0.55f, 1.2f + m.tick * 0.045f);
		}
		if (m.tick == 20) {
			Display.ItemDisplay dome = HeroArts.spawnVfx(m.lv, m.caster.position().add(0, 0.4, 0), "ha2_steam_dome", 1.2f, 1.0f, 1.2f, new Quaternionf());
			if (dome != null) m.vfx.add(dome);
			HeroArts.impactFrame(m.lv, m.caster.position().add(0, 1.2, 0), 0xFFFFFFFF, steam, hot, 30);
			m.lv.sendParticles(ParticleTypes.CLOUD, m.caster.getX(), m.caster.getY() + 1.0, m.caster.getZ(), 40, 2.5, 1.0, 2.5, 0.14);
			m.lv.playSound(null, m.caster.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.NEUTRAL, 0.85f, 1.45f);
			for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.caster.position(), 6.0)) {
				HeroArts.dealFairDamage(m.lv, m.owner, e, 16.0f, 15.0f);
				e.igniteForSeconds(4);
				if (!HeroArts.isBoss(e)) {
					Vec3 out = e.position().subtract(m.caster.position()).multiply(1, 0, 1);
					if (out.lengthSqr() > 0.01) out = out.normalize();
					e.setDeltaMovement(out.x * 1.25, 0.48, out.z * 1.25);
					HeroArts.syncVel(e);
				}
			}
		}
		if (m.tick >= 21 && m.tick <= 38 && !m.vfx.isEmpty() && !m.vfx.get(0).isRemoved()) {
			float u = (m.tick - 20) / 18.0f;
			float sc = 1.2f + u * 5.8f;
			HeroArts.setTransform(m.vfx.get(0), sc, 1.4f + u * 2.2f, sc, new Quaternionf().rotateY(m.tick * 0.15f));
		}
		return m.tick >= 40;
	}

	// ================================================================ 14. THE LIGHTBRINGER — Dawnbreaker Solar Halo & Purifying Spear!
	private static boolean tickLightbringer(Move m) {
		DustParticleOptions sun = new DustParticleOptions(0xFFF098, 1.45f);
		DustParticleOptions gold = new DustParticleOptions(0xFFBC32, 1.35f);
		if (m.tick == 1) {
			m.caster.setNoGravity(true); m.air = true;
			Display.ItemDisplay halo = HeroArts.spawnVfx(m.lv, m.caster.position().add(0, 2.2, 0), "ha2_sun_halo", 2.1f, 2.1f, 0.5f, new Quaternionf().rotateY((float) Math.toRadians(-m.yaw)));
			if (halo != null) m.vfx.add(halo);
		}
		if (m.tick <= 18) {
			Vec3 hover = m.anchor.add(0, 2.0, 0);
			m.caster.setDeltaMovement(hover.subtract(m.caster.position()).scale(0.28));
			HeroArts.syncVel(m.caster);
			if (!m.vfx.isEmpty() && !m.vfx.get(0).isRemoved()) {
				m.vfx.get(0).setPos(m.caster.getX(), m.caster.getY() + 1.8, m.caster.getZ());
				HeroArts.setTransform(m.vfx.get(0), 2.3f, 2.3f, 0.5f, new Quaternionf().rotateY((float) Math.toRadians(-m.yaw)).rotateZ(m.tick * 0.12f));
			}
		}
		if (m.tick == 19) {
			Vec3 from = m.caster.position().add(0, 1.5, 0);
			Vec3 dir = m.aim.add(0, 0.8, 0).subtract(from);
			if (dir.lengthSqr() < 0.01) dir = new Vec3(0, -1, 0);
			Display.ItemDisplay spear = HeroArts.spawnVfx(m.lv, from, "ha2_dawn_spear", 1.15f, 1.15f, 2.8f, HeroArts.lookQuat(dir.normalize()));
			if (spear != null) m.vfx.add(spear);
			m.lv.playSound(null, BlockPos.containing(from), SoundEvents.TRIDENT_THROW.value(), SoundSource.NEUTRAL, 0.75f, 1.15f);
		}
		if (m.tick >= 20 && m.tick <= 30 && m.vfx.size() >= 2 && !m.vfx.get(1).isRemoved()) {
			float u = (m.tick - 19) / 10.0f;
			Vec3 p = m.caster.position().add(0, 1.5, 0).lerp(m.aim.add(0, 0.6, 0), Math.min(1.0, u));
			m.vfx.get(1).setPos(p.x, p.y, p.z);
			m.lv.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 4, 0.18, 0.18, 0.18, 0.03);
			if (m.tick == 29) {
				m.caster.setNoGravity(false); m.caster.resetFallDistance();
				HeroArts.impactFrame(m.lv, m.aim.add(0, 1.2, 0), 0xFFFFF4B8, sun, gold, 34);
				m.lv.playSound(null, BlockPos.containing(m.aim), SoundEvents.BEACON_POWER_SELECT, SoundSource.NEUTRAL, 0.75f, 1.15f);
				for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.aim, 5.8)) {
					boolean bonus = e.isInvertedHealAndHarm() || e.entityTags().contains("bm.dread");
					HeroArts.dealFairDamage(m.lv, m.owner, e, bonus ? 23.0f : 17.0f, 18.0f);
					e.igniteForSeconds(5);
				}
				if (m.owner.distanceTo(m.caster) <= 18.0) {
					m.owner.heal(4.0f);
					m.owner.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 0, true, false, true));
				}
			}
		}
		return m.tick >= 40;
	}

	// ================================================================ 15. THE BOUND SOVEREIGN — Chains of the Abyssal Throne (Eth/WF!)
	private static boolean tickSovereign(Move m) {
		float mul = formMul(m.form);
		String suf = formSuf(m.form);
		int col = "wf".equals(m.form) ? 0xFF56E4FF : "eth".equals(m.form) ? 0xFFE6C8FF : 0xFFFF2454;
		DustParticleOptions d1 = new DustParticleOptions(col & 0xFFFFFF, 1.5f);
		DustParticleOptions d2 = new DustParticleOptions(0x1E0614, 1.35f);
		if (m.tick == 1) {
			double gy = HeroArts.groundY(m.lv, m.aim.x, m.aim.y, m.aim.z);
			m.anchor = new Vec3(m.aim.x, gy, m.aim.z);
			for (int i = 0; i < 4; i++) {
				double a = i * (Math.PI * 0.5) + 0.4;
				Vec3 p = m.anchor.add(Math.cos(a) * 3.0, 0.2, Math.sin(a) * 3.0);
				Display.ItemDisplay ch = HeroArts.spawnVfx(m.lv, p, "ha2_chain_" + suf, 1.15f, 2.4f, 1.15f, new Quaternionf().rotateY((float) -a).rotateX(0.45f));
				if (ch != null) m.vfx.add(ch);
			}
			Display.ItemDisplay crown = HeroArts.spawnVfx(m.lv, m.anchor.add(0, 5.4, 0), "ha2_sov_crown", 2.4f, 2.4f, 2.4f, new Quaternionf());
			if (crown != null) m.vfx.add(crown);
		}
		if (m.tick == 10) {
			// Chains snap inward slowing non-bosses!
			m.lv.playSound(null, BlockPos.containing(m.anchor), SoundEvents.IRON_DOOR_CLOSE, SoundSource.NEUTRAL, 0.78f, 0.65f);
			for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.anchor, 4.8)) {
				HeroArts.safeDebuff(e, MobEffects.SLOWNESS, 70, 2);
			}
		}
		if (m.tick <= 26 && m.vfx.size() >= 5 && !m.vfx.get(4).isRemoved()) {
			float u = Math.max(0f, (m.tick - 10) / 16.0f);
			m.vfx.get(4).setPos(m.anchor.x, m.anchor.y + 5.4 - u * u * 4.4, m.anchor.z);
			HeroArts.setTransform(m.vfx.get(4), 2.5f, 2.5f, 2.5f, new Quaternionf().rotateY(m.tick * 0.14f));
			if (m.tick == 26) {
				HeroArts.impactFrame(m.lv, m.anchor.add(0, 1.1, 0), col, d1, d2, 34);
				m.lv.playSound(null, BlockPos.containing(m.anchor), SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, 0.75f, 0.50f);
				for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.anchor, 5.5)) {
					HeroArts.dealFairDamage(m.lv, m.owner, e, 19.5f * mul, 18.0f);
					HeroArts.safeDebuff(e, MobEffects.WITHER, 90, 0);
				}
			}
		}
		return m.tick >= 42;
	}

	// ================================================================ 16. THE STALKER — Burrowing Shadow Ambush & 4 Razor Claws!
	private static boolean tickStalker(Move m) {
		DustParticleOptions red = new DustParticleOptions(0xFF1A3E, 1.45f);
		DustParticleOptions ink = new DustParticleOptions(0x14040C, 1.4f);
		if (m.tick == 1) {
			m.lv.sendParticles(ParticleTypes.SQUID_INK, m.caster.getX(), m.caster.getY() + 0.5, m.caster.getZ(), 18, 0.4, 0.3, 0.4, 0.05);
			m.lv.playSound(null, m.caster.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.NEUTRAL, 0.65f, 0.65f);
		}
		if (m.tick <= 14) {
			Vec3 cur = m.anchor.lerp(m.aim, m.tick / 14.0);
			m.lv.sendParticles(ink, cur.x, cur.y + 0.15, cur.z, 5, 0.35, 0.08, 0.35, 0);
		}
		if (m.tick == 16) {
			double gy = HeroArts.groundY(m.lv, m.aim.x, m.aim.y, m.aim.z);
			Vec3 pop = new Vec3(m.aim.x, gy, m.aim.z);
			if (m.lv.noCollision(m.caster, m.caster.getDimensions(m.caster.getPose()).makeBoundingBox(pop))) {
				m.caster.teleportTo(pop.x, pop.y, pop.z);
			}
			for (int i = 0; i < 4; i++) {
				double a = i * (Math.PI * 0.5);
				Display.ItemDisplay cl = HeroArts.spawnVfx(m.lv, pop.add(Math.cos(a) * 1.4, 0.8, Math.sin(a) * 1.4), "ha2_stalk_claw", 1.4f, 1.8f, 1.4f, new Quaternionf().rotateY((float) -a));
				if (cl != null) m.vfx.add(cl);
			}
			HeroArts.impactFrame(m.lv, pop.add(0, 1.0, 0), 0xFFFF2448, red, ink, 26);
			m.lv.playSound(null, BlockPos.containing(pop), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.NEUTRAL, 0.78f, 0.68f);
			for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, pop, 4.2)) {
				HeroArts.dealFairDamage(m.lv, m.owner, e, 17.5f, 16.0f);
				HeroArts.safeDebuff(e, MobEffects.WITHER, 80, 0);
			}
		}
		return m.tick >= 30;
	}

	// ================================================================ 17. BONES — 3 Spectral Bone Boomerangs & Marrow Nova!
	private static boolean tickBones(Move m) {
		DustParticleOptions bone = new DustParticleOptions(0xEFF2E8, 1.35f);
		DustParticleOptions soul = new DustParticleOptions(0x78E6FF, 1.25f);
		if (m.tick == 1) {
			for (int i = 0; i < 3; i++) {
				Display.ItemDisplay br = HeroArts.spawnVfx(m.lv, m.caster.position().add(0, 1.1, 0), "ha2_bone_rang", 1.25f, 1.25f, 1.25f, new Quaternionf());
				if (br != null) m.vfx.add(br);
			}
		}
		if (m.tick <= 34) {
			float u = m.tick / 34.0f;
			double ext = Math.sin(u * Math.PI); // Goes out & curves back!
			double rad = Math.toRadians(m.yaw);
			Vec3 fwd = new Vec3(-Math.sin(rad), 0, Math.cos(rad));
			Vec3 perp = new Vec3(Math.cos(rad), 0, Math.sin(rad));
			for (int i = 0; i < m.vfx.size(); i++) {
				Display.ItemDisplay br = m.vfx.get(i);
				if (br == null || br.isRemoved()) continue;
				double side = (i - 1) * 2.2 * Math.sin(u * Math.PI);
				Vec3 p = m.caster.position().add(0, 1.1, 0).add(fwd.scale(ext * 7.5)).add(perp.scale(side));
				br.setPos(p.x, p.y, p.z);
				HeroArts.setTransform(br, 1.25f, 1.25f, 1.25f, new Quaternionf().rotateY(m.tick * 0.85f));
				if (m.tick % 2 == 0) m.lv.sendParticles(i % 2 == 0 ? bone : soul, p.x, p.y, p.z, 2, 0.1, 0.1, 0.1, 0);
				for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, p, 2.0)) {
					if (!m.hitOnce.add(UUID.nameUUIDFromBytes((e.getUUID() + ":" + i + (u > 0.5 ? "b" : "f")).getBytes()))) continue;
					HeroArts.dealFairDamage(m.lv, m.owner, e, 7.5f, 7.0f);
					HeroArts.impactFrame(m.lv, e.position().add(0, 1.0, 0), 0xFFA6F2FF, bone, soul, 10);
				}
			}
		}
		return m.tick >= 36;
	}

	// ================================================================ REMAINING ROSTER FOLLOWERS (18..55!)
	private static boolean tickTullius(Move m) {
		DustParticleOptions iron = new DustParticleOptions(0xC6D4E2, 1.35f);
		if (m.tick == 1) {
			Display.ItemDisplay hook = HeroArts.spawnVfx(m.lv, m.caster.position().add(0, 1.2, 0), "ha2_anchor_hook", 1.55f, 1.55f, 1.55f, new Quaternionf());
			if (hook != null) m.vfx.add(hook);
		}
		if (m.tick <= 28 && !m.vfx.isEmpty() && !m.vfx.get(0).isRemoved()) {
			double a = m.tick * 0.42;
			Vec3 p = m.caster.position().add(Math.cos(a) * 4.4, 1.1, Math.sin(a) * 4.4);
			m.vfx.get(0).setPos(p.x, p.y, p.z);
			HeroArts.setTransform(m.vfx.get(0), 1.6f, 1.6f, 1.6f, new Quaternionf().rotateY((float) -a).rotateX(1.57f));
			if (m.tick % 4 == 0) {
				for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.caster.position(), 5.0)) {
					if (!m.hitOnce.add(e.getUUID())) continue;
					HeroArts.dealFairDamage(m.lv, m.owner, e, 16.0f, 15.0f);
					HeroArts.impactFrame(m.lv, e.position().add(0, 1.0, 0), 0xFFDCEAFF, iron, null, 14);
				}
			}
		}
		return m.tick >= 32;
	}

	private static boolean tickDennis(Move m) {
		DustParticleOptions spark = new DustParticleOptions(0xFFD052, 1.35f);
		if (m.tick == 1) {
			for (int i = 0; i < 3; i++) {
				Display.ItemDisplay w = HeroArts.spawnVfx(m.lv, m.caster.position().add(0, 1.2, 0), "ha2_wrench", 1.25f, 1.25f, 1.25f, new Quaternionf());
				if (w != null) m.vfx.add(w);
			}
		}
		if (m.tick <= 30) {
			float u = m.tick / 30.0f;
			Vec3 c = m.caster.position().lerp(m.aim, Math.min(1.0, u * 1.2));
			for (int i = 0; i < m.vfx.size(); i++) {
				Display.ItemDisplay w = m.vfx.get(i);
				if (w == null || w.isRemoved()) continue;
				double a = u * Math.PI * 5.0 + i * (Math.PI * 2.0 / 3.0);
				w.setPos(c.x + Math.cos(a) * 2.4, c.y + 1.1, c.z + Math.sin(a) * 2.4);
				HeroArts.setTransform(w, 1.3f, 1.3f, 1.3f, new Quaternionf().rotateY(m.tick * 0.7f).rotateX(m.tick * 0.6f));
			}
			if (m.tick == 20) {
				HeroArts.impactFrame(m.lv, c.add(0, 1.0, 0), 0xFFFFDC66, spark, null, 20);
				m.lv.playSound(null, BlockPos.containing(c), SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, 0.62f, 1.25f);
				for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, c, 4.4)) HeroArts.dealFairDamage(m.lv, m.owner, e, 15.5f, 15.0f);
			}
		}
		return m.tick >= 34;
	}

	private static boolean tickFishy(Move m) {
		DustParticleOptions rs = new DustParticleOptions(0xFF3434, 1.4f);
		if (m.tick == 10) {
			Display.ItemDisplay ring = HeroArts.spawnVfx(m.lv, m.aim.add(0, 0.2, 0), "ha2_redstone_pulse", 1.2f, 0.4f, 1.2f, new Quaternionf());
			if (ring != null) m.vfx.add(ring);
			HeroArts.impactFrame(m.lv, m.aim.add(0, 1.0, 0), 0xFFFF4848, rs, null, 24);
			m.lv.playSound(null, BlockPos.containing(m.aim), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.NEUTRAL, 0.72f, 0.85f);
			for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.aim, 5.0)) HeroArts.dealFairDamage(m.lv, m.owner, e, 15.5f, 15.0f);
		}
		if (m.tick >= 11 && m.tick <= 26 && !m.vfx.isEmpty() && !m.vfx.get(0).isRemoved()) {
			float sc = 1.2f + ((m.tick - 10) / 16.0f) * 8.2f;
			HeroArts.setTransform(m.vfx.get(0), sc, 0.4f, sc, new Quaternionf().rotateY(m.tick * 0.22f));
		}
		return m.tick >= 30;
	}

	private static boolean tickPistachio(Move m) {
		DustParticleOptions nut = new DustParticleOptions(0xA6DE64, 1.35f);
		if (m.tick == 1 || m.tick == 6 || m.tick == 11) {
			Display.ItemDisplay d = HeroArts.spawnVfx(m.lv, m.caster.position().add(0, 1.0, 0), "ha2_pistachio_nut", 0.9f, 0.9f, 0.9f, new Quaternionf());
			if (d != null) { m.vfx.add(d); m.pts.add(m.caster.position().add(0, 1.0, 0)); }
		}
		for (int i = 0; i < m.vfx.size(); i++) {
			Display.ItemDisplay d = m.vfx.get(i);
			if (d == null || d.isRemoved()) continue;
			int age = m.tick - (1 + i * 5);
			if (age < 0 || age > 14) continue;
			float u = age / 14.0f;
			Vec3 p = m.pts.get(i).lerp(m.aim.add(0, 0.6, 0), u).add(0, Math.abs(Math.sin(u * Math.PI * 2.0)) * 1.7, 0);
			d.setPos(p.x, p.y, p.z);
			HeroArts.setTransform(d, 0.95f, 0.95f, 0.95f, new Quaternionf().rotateX(age * 0.55f));
			if (age == 14) {
				HeroArts.impactFrame(m.lv, p, 0xFFB8F078, nut, null, 14);
				for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, p, 3.0)) HeroArts.dealFairDamage(m.lv, m.owner, e, 6.0f, 5.5f);
				d.discard();
			}
		}
		return m.tick >= 30;
	}

	private static boolean tickBloo(Move m) {
		DustParticleOptions sl = new DustParticleOptions(0x4CB4FF, 1.45f);
		if (m.tick == 1) {
			Display.ItemDisplay blob = HeroArts.spawnVfx(m.lv, m.aim.add(0, 4.2, 0), "ha2_slime_blob", 2.0f, 2.0f, 2.0f, new Quaternionf());
			if (blob != null) m.vfx.add(blob);
		}
		if (m.tick <= 20 && !m.vfx.isEmpty() && !m.vfx.get(0).isRemoved()) {
			float u = m.tick / 20.0f;
			m.vfx.get(0).setPos(m.aim.x, m.aim.y + 4.2 - u * u * 3.4, m.aim.z);
			if (m.tick == 20) {
				HeroArts.impactFrame(m.lv, m.aim.add(0, 0.8, 0), 0xFF66CCFF, sl, null, 24);
				m.lv.playSound(null, BlockPos.containing(m.aim), SoundEvents.SLIME_SQUISH, SoundSource.NEUTRAL, 0.82f, 0.85f);
				for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.aim, 4.4)) {
					HeroArts.dealFairDamage(m.lv, m.owner, e, 15.5f, 15.0f);
					if (!HeroArts.isBoss(e)) { e.setDeltaMovement(0, 0.62, 0); HeroArts.syncVel(e); }
				}
			}
		}
		return m.tick >= 30;
	}

	private static boolean tickRatRoyalty(Move m) {
		DustParticleOptions gold = new DustParticleOptions(0xFFD648, 1.4f);
		if (m.tick == 1) {
			Display.ItemDisplay cr = HeroArts.spawnVfx(m.lv, m.aim.add(0, 3.6, 0), "ha2_rat_crown", 2.0f, 2.0f, 2.0f, new Quaternionf());
			if (cr != null) m.vfx.add(cr);
		}
		if (m.tick <= 20 && !m.vfx.isEmpty() && !m.vfx.get(0).isRemoved()) {
			float u = m.tick / 20.0f;
			m.vfx.get(0).setPos(m.aim.x, m.aim.y + 3.6 - u * u * 2.8, m.aim.z);
			HeroArts.setTransform(m.vfx.get(0), 2.0f, 2.0f, 2.0f, new Quaternionf().rotateY(m.tick * 0.25f));
			if (m.tick == 20) {
				HeroArts.impactFrame(m.lv, m.aim.add(0, 0.9, 0), 0xFFFFDA52, gold, null, 24);
				m.lv.playSound(null, BlockPos.containing(m.aim), SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, 0.68f, 0.85f);
				for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.aim, 4.8)) HeroArts.dealFairDamage(m.lv, m.owner, e, 16.0f, 15.5f);
			}
		}
		return m.tick >= 32;
	}

	private static boolean tickKeeper(Move m) {
		float mul = formMul(m.form);
		int col = "wf".equals(m.form) ? 0xFF56E4FF : "eth".equals(m.form) ? 0xFFFFE6A8 : 0xFFFF82C8;
		DustParticleOptions d1 = new DustParticleOptions(col & 0xFFFFFF, 1.4f);
		if (m.tick == 1) {
			for (int i = 0; i < 4; i++) {
				Display.ItemDisplay h = HeroArts.spawnVfx(m.lv, m.aim.add(0, 1.3, 0), "ha2_heart_ribbon", 1.15f, 1.15f, 1.15f, new Quaternionf());
				if (h != null) m.vfx.add(h);
			}
		}
		if (m.tick <= 26) {
			float u = m.tick / 26.0f;
			double r = 3.2 * (1.0 - u * 0.65);
			for (int i = 0; i < m.vfx.size(); i++) {
				Display.ItemDisplay h = m.vfx.get(i);
				if (h == null || h.isRemoved()) continue;
				double a = u * Math.PI * 3.0 + i * (Math.PI * 0.5);
				h.setPos(m.aim.x + Math.cos(a) * r, m.aim.y + 1.25, m.aim.z + Math.sin(a) * r);
				HeroArts.setTransform(h, 1.2f, 1.2f, 1.2f, new Quaternionf().rotateY((float) -a));
			}
			if (m.tick == 24) {
				HeroArts.impactFrame(m.lv, m.aim.add(0, 1.2, 0), col, d1, null, 24);
				for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.aim, 4.8)) HeroArts.dealFairDamage(m.lv, m.owner, e, 16.0f * mul, 16.0f);
				if (m.owner.distanceTo(m.caster) <= 18.0) m.owner.heal(4.0f);
			}
		}
		return m.tick >= 32;
	}

	private static boolean tickVexis(Move m) {
		DustParticleOptions vd = new DustParticleOptions(0xBA48FF, 1.45f);
		if (m.tick == 12) {
			Display.ItemDisplay sig = HeroArts.spawnVfx(m.lv, m.aim.add(0, 0.2, 0), "ha2_void_sigil", 1.2f, 0.4f, 1.2f, new Quaternionf());
			if (sig != null) m.vfx.add(sig);
			HeroArts.impactFrame(m.lv, m.aim.add(0, 1.0, 0), 0xFFD068FF, vd, null, 26);
			for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.aim, 5.2)) {
				HeroArts.dealFairDamage(m.lv, m.owner, e, 16.5f, 16.0f);
				HeroArts.safeDebuff(e, MobEffects.WEAKNESS, 80, 0);
			}
		}
		if (m.tick >= 13 && m.tick <= 28 && !m.vfx.isEmpty() && !m.vfx.get(0).isRemoved()) {
			float sc = 1.2f + ((m.tick - 12) / 16.0f) * 8.4f;
			HeroArts.setTransform(m.vfx.get(0), sc, 0.4f, sc, new Quaternionf().rotateY(m.tick * 0.25f));
		}
		return m.tick >= 32;
	}

	private static boolean tickAxel(Move m) {
		DustParticleOptions fl = new DustParticleOptions(0xFF6A22, 1.45f);
		if (m.tick == 1) {
			Display.ItemDisplay axe = HeroArts.spawnVfx(m.lv, m.caster.position().add(0, 1.4, 0), "ha2_axe_flame", 2.0f, 2.0f, 2.0f, new Quaternionf());
			if (axe != null) m.vfx.add(axe);
		}
		if (m.tick <= 24 && !m.vfx.isEmpty() && !m.vfx.get(0).isRemoved()) {
			double a = m.tick * 0.48;
			Vec3 p = m.caster.position().add(Math.cos(a) * 3.2, 1.15, Math.sin(a) * 3.2);
			m.vfx.get(0).setPos(p.x, p.y, p.z);
			HeroArts.setTransform(m.vfx.get(0), 2.1f, 2.1f, 2.1f, new Quaternionf().rotateY((float) -a).rotateX(1.57f));
			if (m.tick == 14) {
				HeroArts.impactFrame(m.lv, m.caster.position().add(0, 1.0, 0), 0xFFFF8838, fl, null, 24);
				for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.caster.position(), 5.0)) {
					HeroArts.dealFairDamage(m.lv, m.owner, e, 16.5f, 16.0f);
					e.igniteForSeconds(5);
				}
			}
		}
		return m.tick >= 28;
	}

	private static boolean tickPatch(Move m) {
		DustParticleOptions pk = new DustParticleOptions(0xEE6888, 1.35f);
		if (m.tick == 1) {
			for (int i = 0; i < 6; i++) {
				Display.ItemDisplay b = HeroArts.spawnVfx(m.lv, m.caster.position().add(0, 1.1, 0), "ha2_button_star", 0.78f, 0.78f, 0.78f, new Quaternionf());
				if (b != null) m.vfx.add(b);
			}
		}
		if (m.tick <= 26) {
			float u = m.tick / 26.0f;
			for (int i = 0; i < m.vfx.size(); i++) {
				Display.ItemDisplay b = m.vfx.get(i);
				if (b == null || b.isRemoved()) continue;
				double a = i * (Math.PI / 3.0) + u * 2.5;
				Vec3 p = m.caster.position().lerp(m.aim, u).add(Math.cos(a) * 1.4, 1.0 + Math.sin(u * Math.PI) * 0.8, Math.sin(a) * 1.4);
				b.setPos(p.x, p.y, p.z);
				HeroArts.setTransform(b, 0.8f, 0.8f, 0.8f, new Quaternionf().rotateZ(m.tick * 0.45f));
			}
			if (m.tick == 24) {
				HeroArts.impactFrame(m.lv, m.aim.add(0, 1.0, 0), 0xFFFF98B2, pk, null, 20);
				for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.aim, 4.2)) HeroArts.dealFairDamage(m.lv, m.owner, e, 15.0f, 14.5f);
			}
		}
		return m.tick >= 30;
	}

	private static boolean tickDryad(Move m) {
		DustParticleOptions bl = new DustParticleOptions(0xA6F2BC, 1.4f);
		if (m.tick == 12) {
			Display.ItemDisplay r = HeroArts.spawnVfx(m.lv, m.aim.add(0, 0.2, 0), "ha2_blossom_ring", 1.2f, 0.4f, 1.2f, new Quaternionf());
			if (r != null) m.vfx.add(r);
			HeroArts.impactFrame(m.lv, m.aim.add(0, 1.0, 0), 0xFFD8FFE4, bl, null, 24);
			for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.aim, 5.2)) HeroArts.dealFairDamage(m.lv, m.owner, e, 15.5f, 15.0f);
			if (m.owner.distanceTo(m.caster) <= 16.0) m.owner.heal(3.0f);
		}
		if (m.tick >= 13 && m.tick <= 28 && !m.vfx.isEmpty() && !m.vfx.get(0).isRemoved()) {
			float sc = 1.2f + ((m.tick - 12) / 16.0f) * 8.2f;
			HeroArts.setTransform(m.vfx.get(0), sc, 0.4f, sc, new Quaternionf().rotateY(m.tick * 0.18f));
		}
		return m.tick >= 32;
	}

	private static boolean tickLantern(Move m) {
		DustParticleOptions fl = new DustParticleOptions(0xFF8C2A, 1.4f);
		if (m.tick == 10) {
			Display.ItemDisplay w = HeroArts.spawnVfx(m.lv, m.aim.add(0, 0.9, 0), "ha2_web_flare", 2.8f, 1.2f, 2.8f, new Quaternionf());
			if (w != null) m.vfx.add(w);
			HeroArts.impactFrame(m.lv, m.aim.add(0, 1.0, 0), 0xFFFFAE48, fl, null, 24);
			for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.aim, 4.8)) {
				HeroArts.dealFairDamage(m.lv, m.owner, e, 16.0f, 15.5f);
				e.igniteForSeconds(5);
				HeroArts.safeDebuff(e, MobEffects.SLOWNESS, 70, 1);
			}
		}
		return m.tick >= 28;
	}

	private static boolean tickFerro(Move m) {
		DustParticleOptions ir = new DustParticleOptions(0xB8C6D6, 1.4f);
		if (m.tick == 10) {
			for (int i = 0; i < 6; i++) {
				double a = i * (Math.PI / 3.0);
				Display.ItemDisplay sp = HeroArts.spawnVfx(m.lv, m.aim.add(Math.cos(a) * 2.2, 0.8, Math.sin(a) * 2.2), "ha2_iron_spike", 1.0f, 1.6f, 1.0f, new Quaternionf().rotateY((float) -a).rotateX(0.25f));
				if (sp != null) m.vfx.add(sp);
			}
			HeroArts.impactFrame(m.lv, m.aim.add(0, 1.0, 0), 0xFFDCE8F6, ir, null, 24);
			m.lv.playSound(null, BlockPos.containing(m.aim), SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, 0.65f, 0.95f);
			for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.aim, 4.8)) HeroArts.dealFairDamage(m.lv, m.owner, e, 16.5f, 16.0f);
		}
		return m.tick >= 28;
	}

	private static boolean tickRex(Move m) {
		DustParticleOptions at = new DustParticleOptions(0x52FF3E, 1.5f);
		if (m.tick == 12) {
			double rad = Math.toRadians(m.yaw);
			Vec3 dir = new Vec3(-Math.sin(rad), 0, Math.cos(rad));
			Vec3 from = m.caster.position().add(0, 1.8, 0);
			for (int i = 0; i < 5; i++) {
				Display.ItemDisplay seg = HeroArts.spawnVfx(m.lv, from.add(dir.scale(1.6 + i * 2.1)), "ha2_atomic_beam", 1.2f, 1.2f, 2.2f, HeroArts.lookQuat(dir));
				if (seg != null) m.vfx.add(seg);
			}
			HeroArts.impactFrame(m.lv, from.add(dir.scale(5.0)), 0xFF72FF58, at, null, 30);
			m.lv.playSound(null, BlockPos.containing(from), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.NEUTRAL, 0.55f, 0.85f);
			for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, from.add(dir.scale(5.5)), 6.2)) {
				if (HeroArts.distToRay(e.position().add(0, 1.0, 0), from, dir, 12.5) <= 2.4) {
					HeroArts.dealFairDamage(m.lv, m.owner, e, 18.5f, 17.5f);
				}
			}
		}
		return m.tick >= 32;
	}

	private static boolean tickTalus(Move m) {
		DustParticleOptions st = new DustParticleOptions(0x98A2AE, 1.45f);
		if (m.tick == 1) {
			for (int i = 0; i < 3; i++) {
				double a = i * (Math.PI * 2.0 / 3.0);
				Display.ItemDisplay b = HeroArts.spawnVfx(m.lv, m.aim.add(Math.cos(a) * 1.8, 4.6, Math.sin(a) * 1.8), "ha2_boulder", 1.25f, 1.25f, 1.25f, new Quaternionf());
				if (b != null) m.vfx.add(b);
			}
		}
		if (m.tick <= 18) {
			float u = m.tick / 18.0f;
			for (int i = 0; i < m.vfx.size(); i++) {
				Display.ItemDisplay b = m.vfx.get(i);
				if (b == null || b.isRemoved()) continue;
				double a = i * (Math.PI * 2.0 / 3.0);
				b.setPos(m.aim.x + Math.cos(a) * 1.8 * (1 - u * 0.4), m.aim.y + 4.6 - u * u * 3.8, m.aim.z + Math.sin(a) * 1.8 * (1 - u * 0.4));
			}
			if (m.tick == 18) {
				HeroArts.impactFrame(m.lv, m.aim.add(0, 0.8, 0), 0xFFDCE4EE, st, null, 24);
				m.lv.playSound(null, BlockPos.containing(m.aim), SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, 0.70f, 0.60f);
				for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.aim, 4.8)) HeroArts.dealFairDamage(m.lv, m.owner, e, 16.5f, 16.0f);
			}
		}
		return m.tick >= 28;
	}

	private static boolean tickTrivyrn(Move m) {
		// Fire + Frost + Lightning Tri-Elemental Storm!
		if (m.tick == 8 || m.tick == 16 || m.tick == 24) {
			int elem = (m.tick - 8) / 8;
			int col = elem == 0 ? 0xFFFF6828 : elem == 1 ? 0xFF6CE6FF : 0xFFFFF258;
			String mdl = elem == 0 ? "ha_magma_spire" : elem == 1 ? "ha_plume_norm" : "ha2_bolt_norm";
			Display.ItemDisplay d = HeroArts.spawnVfx(m.lv, m.aim.add((elem - 1) * 1.5, 1.4, 0), mdl, 1.25f, 2.2f, 1.25f, new Quaternionf());
			if (d != null) m.vfx.add(d);
			HeroArts.impactFrame(m.lv, m.aim.add(0, 1.1, 0), col, new DustParticleOptions(col & 0xFFFFFF, 1.4f), null, 18);
			for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.aim, 4.6)) {
				HeroArts.dealFairDamage(m.lv, m.owner, e, 6.8f, 6.0f);
				if (elem == 0) e.igniteForSeconds(4);
				if (elem == 1) HeroArts.safeDebuff(e, MobEffects.SLOWNESS, 60, 1);
			}
		}
		return m.tick >= 34;
	}

	private static boolean tickVornSuit(Move m) {
		DustParticleOptions grn = new DustParticleOptions(0x5CFF70, 1.45f);
		DustParticleOptions cy = new DustParticleOptions(0x4CE2FF, 1.3f);
		if (m.tick == 1 || m.tick == 8 || m.tick == 15) {
			Vec3 from = m.aim.add((m.tick - 8) * 0.25, 7.5, 0);
			Display.ItemDisplay lance = HeroArts.spawnVfx(m.lv, from, "ha2_vorn_lance", 1.1f, 1.1f, 2.6f, HeroArts.lookQuat(new Vec3(0, -1, 0)));
			if (lance != null) { m.vfx.add(lance); m.pts.add(from); }
		}
		for (int i = 0; i < m.vfx.size(); i++) {
			Display.ItemDisplay l = m.vfx.get(i);
			if (l == null || l.isRemoved()) continue;
			int age = m.tick - (1 + i * 7);
			if (age < 0 || age > 10) continue;
			float u = age / 10.0f;
			Vec3 p = m.pts.get(i).lerp(m.aim.add(0, 0.5, 0), u);
			l.setPos(p.x, p.y, p.z);
			if (age == 10) {
				HeroArts.impactFrame(m.lv, p, 0xFF68FF80, grn, cy, 20);
				m.lv.playSound(null, BlockPos.containing(p), SoundEvents.BREEZE_SHOOT, SoundSource.NEUTRAL, 0.72f, 1.25f);
				for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, p, 4.0)) HeroArts.dealFairDamage(m.lv, m.owner, e, 7.8f, 6.5f);
				l.discard();
			}
		}
		return m.tick >= 30;
	}

	private static boolean tickMiniSignature(Move m) {
		// Bespoke compact burst for remaining buddies/mini/retro followers (zib, batty, eggbert, count, dragon, inkblot, mireling, mimic, cake, sapling, spawner, frog, wil, sky, px*)
		int col = switch (m.key) {
			case "zib", "pxcecil" -> 0xFFE678FF;
			case "batty", "count", "inkblot", "mireling" -> 0xFFB83058;
			case "sapling", "frog", "pxleo" -> 0xFF56E478;
			case "cake", "pxemma", "sky" -> 0xFFFF98DC;
			default -> 0xFFFFDA58;
		};
		String mdl = switch (m.key) {
			case "batty", "count", "inkblot", "mireling" -> "ha2_void_sigil";
			case "sapling", "frog" -> "ha2_blossom_ring";
			case "pxcecil", "pxleo", "pxemma" -> "ha_star";
			default -> "ha2_bark_ring";
		};
		if (m.tick == 12) {
			Display.ItemDisplay d = HeroArts.spawnVfx(m.lv, m.aim.add(0, 0.6, 0), mdl, 1.8f, 0.8f, 1.8f, new Quaternionf());
			if (d != null) m.vfx.add(d);
			HeroArts.impactFrame(m.lv, m.aim.add(0, 0.9, 0), col, new DustParticleOptions(col & 0xFFFFFF, 1.35f), null, 18);
			m.lv.playSound(null, BlockPos.containing(m.aim), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.62f, 1.45f);
			for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.aim, 4.2)) HeroArts.dealFairDamage(m.lv, m.owner, e, 14.0f, 13.5f);
		}
		if (m.tick >= 13 && m.tick <= 26 && !m.vfx.isEmpty() && !m.vfx.get(0).isRemoved()) {
			float sc = 1.8f + ((m.tick - 12) / 14.0f) * 4.5f;
			HeroArts.setTransform(m.vfx.get(0), sc, 0.6f, sc, new Quaternionf().rotateY(m.tick * 0.28f));
		}
		return m.tick >= 28;
	}
}
