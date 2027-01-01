package net.blackmarket.companion.life;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 8.2a: ALL 22 TIER III CHOREOGRAPHED FOLLOWER ARTS
 *
 * Followers covered:
 *   leo, celi, allie, eraser, apo, ashur, omega, emerson, gem, capshun, cursor,
 *   don, gdoodle (Golden Doodle/Goose), gameboy, chaos, glitch, steve, shadow (Dark + Purified),
 *   fract, galax, vivi, worldsend (Divine / Twilight / Dreadful — The Final Hour).
 *
 * Ethereal & Wraithfire forms upgrade visuals, colors, and power automatically on every follower that has them.
 * Boss fairness, Neutral/Passive strictness, and clean VFX/NoAI teardown are guaranteed via HeroArts helpers.
 */
final class HeroArtsRoster {
	private HeroArtsRoster() {}

	private static final Set<String> SUPPORTED = Set.of(
		"leo", "celi", "allie", "eraser", "apo", "ashur", "omega", "emerson",
		"gem", "capshun", "cursor", "don", "gdoodle", "gameboy", "glitch",
		"steve", "fract", "galax", "vivi"
	);

	// Gem of Creativity reuses existing Buddy 3D models from the pack!
	private static final String[] GEM_BUDDIES = {
		"acc_buddy_mini_bender", "acc_buddy_mini_gdoodle", "acc_buddy_mini_henry",
		"acc_buddy_mini_nia", "acc_buddy_mini_gem"
	};

	private static final DustParticleOptions[] RAINBOW = {
		new DustParticleOptions(0xFF4262, 1.35f),
		new DustParticleOptions(0xFF9C38, 1.35f),
		new DustParticleOptions(0xFFE846, 1.35f),
		new DustParticleOptions(0x4EE872, 1.35f),
		new DustParticleOptions(0x4AD4FF, 1.35f),
		new DustParticleOptions(0xB862FF, 1.35f)
	};

	private static final Item[] CHAOS_DROPS = {
		Items.GOLD_NUGGET, Items.IRON_NUGGET, Items.AMETHYST_SHARD, Items.QUARTZ,
		Items.LAPIS_LAZULI, Items.REDSTONE, Items.GLOWSTONE_DUST, Items.EMERALD
	};

	private static final class Move {
		final String key;
		final TamableAnimal caster;
		final Life.S lifeState; // null for shadow/chaos/worldsend
		final ServerPlayer owner;
		final ServerLevel lv;
		final String form; // "", "eth", "wf"
		final int variant; // e.g., aspect for worldsend, pure=1 for shadow, sub-mode for cursor/glitch
		int tick;
		float yaw;
		UUID targetId;
		Vec3 anchor;
		Vec3 aim;
		final List<Display.ItemDisplay> vfx = new ArrayList<>();
		final List<Vec3> pts = new ArrayList<>();
		final Set<UUID> hitOnce = new HashSet<>();
		boolean lifted;
		boolean movedAir;

		Move(String key, TamableAnimal caster, Life.S lifeState, ServerPlayer owner, ServerLevel lv, String form, int variant) {
			this.key = key; this.caster = caster; this.lifeState = lifeState;
			this.owner = owner; this.lv = lv; this.form = form; this.variant = variant;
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
		if (m.movedAir && m.caster != null && !m.caster.isRemoved() && m.caster.isNoGravity()) {
			m.caster.setNoGravity(false);
		}
		if (m.lifted && m.targetId != null && m.lv.getEntity(m.targetId) instanceof LivingEntity t && !t.isRemoved()) {
			t.setNoGravity(false);
		}
	}

	private static int cooldownTicks(String key, String form) {
		int base = switch (key) {
			case "worldsend" -> 900; // 45s — huge ultimate!
			case "eraser", "cursor", "gameboy", "chaos", "glitch" -> 680; // 34s
			case "apo", "ashur", "omega", "gem", "fract", "vivi", "shadow" -> 580; // 29s
			default -> 500; // 25s
		};
		if ("wf".equals(form)) return (int) (base * 0.88);
		if ("eth".equals(form)) return (int) (base * 0.92);
		return base;
	}

	private static float formMul(String form) {
		if ("wf".equals(form)) return 1.30f;
		if ("eth".equals(form)) return 1.22f;
		return 1.00f;
	}

	private static String formSuf(String form) {
		if ("wf".equals(form)) return "wf";
		if ("eth".equals(form)) return "eth";
		return "norm";
	}

	// ================================================================ START TRIGGERS
	static void tryStartLife(ServerPlayer p, Life.S st, ServerLevel lv) {
		UUID id = st.f.getUUID();
		if (Life.now < COOLDOWN.getOrDefault(id, 0)) return;
		double range = switch (st.r.key) {
			case "leo", "celi", "allie", "apo", "don", "steve", "gdoodle" -> 14.0;
			default -> 18.0;
		};
		List<LivingEntity> foes = HeroArts.eligibleFoes(p, st.f, lv, st.f.position(), range);
		if (foes.isEmpty()) return;
		LivingEntity tgt = HeroArts.pickBestTarget(foes, st.f);
		if (tgt == null) return;

		String form = Forms.of(p, st);
		int variant = 0;
		if (st.r.key.equals("cursor")) {
			variant = HeroArts.isBoss(tgt) ? 2 : ThreadLocalRandom.current().nextInt(3); // 0=drag, 1=buffer, 2=hourglass
		} else if (st.r.key.equals("glitch")) {
			variant = HeroArts.isBoss(tgt) ? 1 : (ThreadLocalRandom.current().nextBoolean() ? 0 : 1); // 0=sky, 1=pulse
		}

		COOLDOWN.put(id, Life.now + cooldownTicks(st.r.key, form));
		Move m = new Move(st.r.key, st.f, st, p, lv, form, variant);
		m.targetId = tgt.getUUID();
		m.aim = tgt.position();
		m.yaw = HeroArts.yawTo(st.f.position(), tgt.position());
		ACTIVE.put(id, m);

		int hold = switch (st.r.key) {
			case "gameboy" -> 78;
			case "vivi", "gem", "fract" -> 56;
			default -> 48;
		};
		HeroArts.faceAndHold(st, m.yaw, hold, tgt.getId());
		Life.face(st.f, st.r, "serious", hold - 2);
		String gest = switch (st.r.key) {
			case "leo", "allie", "don", "steve" -> "ha_leap";
			case "celi", "apo", "galax" -> "ha_spin";
			case "ashur", "capshun", "vivi" -> "ha_slam";
			case "omega", "fract", "glitch" -> "ha_hover";
			case "gdoodle", "emerson" -> "ha_flurry";
			case "cursor" -> variant == 0 ? "ha_drag" : "ha_cast";
			default -> "ha_cast";
		};
		Life.gesture(st.f, gest, Math.min(44, hold - 4), tgt.getId());
		playStartCue(m);
	}

	/** Scans The Shadow, The Gem of Chaos, and World's End (non-Life.STATES followers). */
	static void scanSpecialFollowers(net.minecraft.server.MinecraftServer srv) {
		if (srv == null) return;
		for (ServerPlayer p : srv.getPlayerList().getPlayers()) {
			if (p.isRemoved() || p.isSpectator() || !(p.level() instanceof ServerLevel lv)) continue;

			// 1. The Shadow (Dark or Purified!)
			TamableAnimal sh = OwnShadow.body(p);
			if (sh instanceof Wolf sw && sw.isAlive() && !sw.isOrderedToSit() && !sw.isPassenger() && sw.level() == lv
				&& HeroArts.isTier3(p, "shadow") && !ACTIVE.containsKey(sw.getUUID())
				&& Life.now >= COOLDOWN.getOrDefault(sw.getUUID(), 0)) {
				List<LivingEntity> foes = HeroArts.eligibleFoes(p, sw, lv, sw.position(), 16.0);
				if (!foes.isEmpty()) {
					int pure = OwnShadow.pure(sw) ? 1 : 0;
					COOLDOWN.put(sw.getUUID(), Life.now + cooldownTicks("shadow", ""));
					Move m = new Move("shadow", sw, null, p, lv, "", pure);
					m.targetId = foes.get(0).getUUID();
					m.aim = foes.get(0).position();
					m.yaw = HeroArts.yawTo(sw.position(), m.aim);
					ACTIVE.put(sw.getUUID(), m);
					playStartCue(m);
				}
			}

			// 2. The Gem of Chaos
			Wolf cx = ChaosGem.findActivePet(p);
			if (cx != null && cx.isAlive() && !cx.isOrderedToSit() && !cx.isPassenger() && cx.level() == lv
				&& HeroArts.isTier3(p, "chaos") && !ACTIVE.containsKey(cx.getUUID())
				&& Life.now >= COOLDOWN.getOrDefault(cx.getUUID(), 0)) {
				List<LivingEntity> foes = HeroArts.eligibleFoes(p, cx, lv, cx.position(), 17.0);
				if (!foes.isEmpty()) {
					COOLDOWN.put(cx.getUUID(), Life.now + cooldownTicks("chaos", ""));
					Move m = new Move("chaos", cx, null, p, lv, "", 0);
					m.targetId = foes.get(0).getUUID();
					m.aim = foes.get(0).position();
					m.yaw = HeroArts.yawTo(cx.position(), m.aim);
					ACTIVE.put(cx.getUUID(), m);
					playStartCue(m);
				}
			}

			// 3. World's End (Innate Tier III! Long-charge ultimate: The Final Hour!)
			Wolf we = WorldEnd.findActivePet(p);
			if (we != null && we.isAlive() && !we.isOrderedToSit() && !we.isPassenger() && we.level() == lv
				&& !ACTIVE.containsKey(we.getUUID()) && Life.now >= COOLDOWN.getOrDefault(we.getUUID(), 0)) {
				List<LivingEntity> foes = HeroArts.eligibleFoes(p, we, lv, we.position(), 19.0);
				if (!foes.isEmpty()) {
					int aspect = WorldEnd.activeAspect(we); // 1=div, 2=twi, 3=drd
					COOLDOWN.put(we.getUUID(), Life.now + cooldownTicks("worldsend", ""));
					Move m = new Move("worldsend", we, null, p, lv, "", aspect);
					m.targetId = foes.get(0).getUUID();
					m.aim = foes.get(0).position();
					m.yaw = HeroArts.yawTo(we.position(), m.aim);
					ACTIVE.put(we.getUUID(), m);
					WorldEnd.setCastPose(we, 88);
					we.setNoGravity(true);
					m.movedAir = true;
					playStartCue(m);
				}
			}
		}
	}

	private static void playStartCue(Move m) {
		BlockPos bp = m.caster.blockPosition();
		switch (m.key) {
			case "leo" -> m.lv.playSound(null, bp, SoundEvents.TRIDENT_RIPTIDE_2.value(), SoundSource.NEUTRAL, 0.65f, 1.15f);
			case "celi" -> m.lv.playSound(null, bp, SoundEvents.BREEZE_JUMP, SoundSource.NEUTRAL, 0.65f, 1.35f);
			case "allie", "gem", "galax" -> m.lv.playSound(null, bp, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.65f, 1.55f);
			case "ashur" -> m.lv.playSound(null, bp, SoundEvents.BLAZE_SHOOT, SoundSource.NEUTRAL, 0.60f, 0.72f);
			case "omega", "shadow" -> m.lv.playSound(null, bp, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.NEUTRAL, 0.62f, m.variant == 1 ? 1.45f : 0.62f);
			case "gdoodle" -> m.lv.playSound(null, bp, SoundEvents.CHICKEN_EGG, SoundSource.NEUTRAL, 0.72f, 1.25f);
			case "worldsend" -> m.lv.playSound(null, bp, SoundEvents.BELL_RESONATE, SoundSource.NEUTRAL, 0.78f, 0.65f);
			default -> m.lv.playSound(null, bp, SoundEvents.BEACON_ACTIVATE, SoundSource.NEUTRAL, 0.55f, 1.25f);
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
				case "leo" -> tickLeo(m);
				case "celi" -> tickCeli(m);
				case "allie" -> tickAllie(m);
				case "eraser" -> tickEraser(m);
				case "apo" -> tickApo(m);
				case "ashur" -> tickAshur(m);
				case "omega" -> tickOmega(m);
				case "emerson" -> tickEmerson(m);
				case "gem" -> tickGem(m);
				case "capshun" -> tickCapshun(m);
				case "cursor" -> tickCursor(m);
				case "don" -> tickDon(m);
				case "gdoodle" -> tickGoose(m);
				case "gameboy" -> tickGameboy(m);
				case "chaos" -> tickChaos(m);
				case "glitch" -> tickGlitch(m);
				case "steve" -> tickSteve(m);
				case "shadow" -> tickShadow(m);
				case "fract" -> tickFract(m);
				case "galax" -> tickGalax(m);
				case "vivi" -> tickVivi(m);
				case "worldsend" -> tickWorldsEnd(m);
				default -> true;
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

	// ================================================================ 1. LEO — Tidal Riptide Plume Vault
	private static boolean tickLeo(Move m) {
		float mul = formMul(m.form);
		String suf = formSuf(m.form);
		int col = "wf".equals(m.form) ? 0xFF56E4FF : "eth".equals(m.form) ? 0xFFFFE6A8 : 0xFF42C8FF;
		DustParticleOptions d1 = new DustParticleOptions(col & 0xFFFFFF, 1.35f);
		DustParticleOptions d2 = new DustParticleOptions("wf".equals(m.form) ? 0x1A78F0 : 0xC6F4FF, 1.15f);

		if (m.tick == 1) {
			m.anchor = m.caster.position();
		}
		// 8.2e: Grounded trident charge & heroic shockwave slam (eliminates diagonal no-gravity flight desync that separated Leo's rig!)
		if (m.tick <= 14) {
			m.caster.getNavigation().stop();
			m.caster.setDeltaMovement(0, Math.min(0, m.caster.getDeltaMovement().y), 0);
			HeroArts.lockYaw(m.caster, m.yaw);
			double a = m.tick * 0.55;
			m.lv.sendParticles(d1, m.caster.getX() + Math.cos(a) * 0.85, m.caster.getY() + 0.4 + m.tick * 0.08, m.caster.getZ() + Math.sin(a) * 0.85, 3, 0.15, 0.15, 0.15, 0);
			m.lv.sendParticles(ParticleTypes.SPLASH, m.caster.getX(), m.caster.getY() + 0.8, m.caster.getZ(), 4, 0.35, 0.3, 0.35, 0.04);
			return false;
		}
		if (m.tick == 15) {
			m.caster.setDeltaMovement(Vec3.ZERO);
			HeroArts.lockYaw(m.caster, m.yaw);
			if (m.lifeState != null) Life.gesture(m.caster, "ha_slam", 22, -1);
			double rad = Math.toRadians(m.yaw);
			Vec3 fwd = new Vec3(-Math.sin(rad), 0, Math.cos(rad));
			Vec3 base = m.caster.position();
			for (int i = 0; i < 6; i++) {
				Vec3 pt = base.add(fwd.scale(1.6 + i * 1.45));
				double gy = HeroArts.groundY(m.lv, pt.x, base.y, pt.z);
				Vec3 g = new Vec3(pt.x, gy, pt.z);
				m.pts.add(g);
				Display.ItemDisplay d = HeroArts.spawnVfx(m.lv, g.add(0, 0.2, 0), "ha_plume_" + suf, 0.35f, 0.15f, 0.35f, new Quaternionf());
				if (d != null) m.vfx.add(d);
			}
			HeroArts.impactFrame(m.lv, base.add(fwd.scale(2.0)).add(0, 0.7, 0), col, d1, d2, 20);
			m.lv.playSound(null, m.caster.blockPosition(), SoundEvents.TRIDENT_RIPTIDE_3.value(), SoundSource.NEUTRAL, 0.70f, 1.05f);
		}
		if (m.tick >= 16 && m.tick <= 38) {
			int step = m.tick - 16;
			for (int i = 0; i < m.vfx.size(); i++) {
				Display.ItemDisplay d = m.vfx.get(i);
				if (d == null || d.isRemoved()) continue;
				int age = step - i * 2;
				if (age < 0) continue;
				float h = age <= 5 ? age / 5.0f : age <= 12 ? 1.0f : Math.max(0.02f, 1.0f - (age - 12) / 6.0f);
				Vec3 g = m.pts.get(i);
				d.setPos(g.x, g.y + h * 0.95, g.z);
				HeroArts.setTransform(d, 0.85f + h * 0.45f, 0.25f + h * 1.85f, 0.85f + h * 0.45f, new Quaternionf().rotateY(m.tick * 0.35f + i));
				if (age == 3) {
					m.lv.sendParticles(ParticleTypes.SPLASH, g.x, g.y + 1.0, g.z, 10, 0.4, 0.5, 0.4, 0.08);
					if ("wf".equals(m.form)) m.lv.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, g.x, g.y + 0.9, g.z, 5, 0.3, 0.4, 0.3, 0.04);
					for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, g.add(0, 1.0, 0), 2.2)) {
						if (!m.hitOnce.add(e.getUUID())) continue;
						HeroArts.dealFairDamage(m.lv, m.owner, e, 14.5f * mul, 16.0f);
						if ("wf".equals(m.form)) e.igniteForSeconds(4);
						if (!HeroArts.isBoss(e)) { e.setDeltaMovement(0, 0.58, 0); HeroArts.syncVel(e); }
					}
				}
			}
		}
		return m.tick >= 40;
	}

	// ================================================================ 2. CELI — Crescent Gale Waltz
	private static boolean tickCeli(Move m) {
		float mul = formMul(m.form);
		String suf = formSuf(m.form);
		int col = "wf".equals(m.form) ? 0xFF5AE8FF : "eth".equals(m.form) ? 0xFFFFEAAC : 0xFF9CE4FF;
		DustParticleOptions d1 = new DustParticleOptions(col & 0xFFFFFF, 1.25f);
		DustParticleOptions d2 = new DustParticleOptions("wf".equals(m.form) ? 0xFF66D0 : 0xD8F2FF, 1.15f);

		if (m.tick == 1) {
			m.anchor = m.aim;
			for (int i = 0; i < 4; i++) {
				Display.ItemDisplay d = HeroArts.spawnVfx(m.lv, m.caster.position().add(0, 1.1, 0), "ha_moon_" + suf, 1.15f, 1.15f, 1.15f, new Quaternionf());
				if (d != null) m.vfx.add(d);
			}
			m.lv.playSound(null, m.caster.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.NEUTRAL, 0.65f, 1.25f);
		}
		HeroArts.lockYaw(m.caster, m.yaw + m.tick * 16f);
		if (m.tick <= 34) {
			float u = m.tick / 34.0f;
			double rad = 1.0 + Math.sin(u * Math.PI) * 4.4;
			Vec3 center = m.caster.position().lerp(m.anchor, 0.45);
			for (int i = 0; i < m.vfx.size(); i++) {
				Display.ItemDisplay d = m.vfx.get(i);
				if (d == null || d.isRemoved()) continue;
				double a = u * Math.PI * 3.5 + i * Math.PI * 0.5;
				Vec3 pos = center.add(Math.cos(a) * rad, 1.1 + Math.sin(a * 2.0) * 0.35, Math.sin(a) * rad);
				d.setPos(pos.x, pos.y, pos.z);
				HeroArts.setTransform(d, 1.15f, 1.15f, 1.15f, new Quaternionf().rotateY((float) (-a - Math.PI * 0.5)).rotateX(0.3f));
				if (m.tick % 2 == 0) m.lv.sendParticles(i % 2 == 0 ? d1 : d2, pos.x, pos.y, pos.z, 2, 0.15, 0.1, 0.15, 0);
			}
			if (m.tick % 6 == 0) {
				m.lv.playSound(null, BlockPos.containing(center), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.52f, 1.3f + u * 0.4f);
				for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, center, rad + 1.1)) {
					if (!m.hitOnce.add(e.getUUID())) continue;
					HeroArts.dealFairDamage(m.lv, m.owner, e, 13.5f * mul, 15.0f);
					if ("wf".equals(m.form)) e.igniteForSeconds(4);
					if (!HeroArts.isBoss(e)) { e.setDeltaMovement(0, 0.46, 0); HeroArts.syncVel(e); }
					HeroArts.impactFrame(m.lv, e.position().add(0, 1.0, 0), col, d1, d2, 10);
				}
			}
		}
		return m.tick >= 38;
	}

	// ================================================================ 3. ALLIE AVENGER — Prismatic Rainbow Hero Strike
	private static boolean tickAllie(Move m) {
		if (m.tick == 1) {
			m.anchor = m.caster.position();
			Display.ItemDisplay arc = HeroArts.spawnVfx(m.lv, m.anchor.add(0, 1.2, 0), "ha_rainbow_arc", 1.85f, 1.85f, 1.85f, new Quaternionf());
			if (arc != null) m.vfx.add(arc);
			for (int i = 0; i < 6; i++) {
				Display.ItemDisplay st = HeroArts.spawnVfx(m.lv, m.anchor.add(0, 1.1, 0), "ha_star", 0.58f, 0.58f, 0.58f, new Quaternionf());
				if (st != null) m.vfx.add(st);
			}
		}
		if (m.tick <= 24) {
			float u = m.tick / 24.0f;
			Vec3 cur = m.anchor.lerp(m.aim, Math.min(1.0, u * 1.15)).add(0, Math.sin(u * Math.PI) * 2.1, 0);
			if (!m.vfx.isEmpty() && !m.vfx.get(0).isRemoved()) {
				m.vfx.get(0).setPos(cur.x, cur.y + 0.9, cur.z);
				HeroArts.setTransform(m.vfx.get(0), 1.95f, 1.95f, 1.95f, new Quaternionf().rotateY((float) Math.toRadians(-m.yaw)).rotateZ(u * 3.14f));
			}
			for (int i = 1; i < m.vfx.size(); i++) {
				Display.ItemDisplay st = m.vfx.get(i);
				if (st == null || st.isRemoved()) continue;
				double a = u * Math.PI * 5.0 + i * (Math.PI / 3.0);
				double r = 1.4 + u * 1.8;
				Vec3 sp = cur.add(Math.cos(a) * r, 0.8 + Math.sin(a * 1.5) * 0.5, Math.sin(a) * r);
				st.setPos(sp.x, sp.y, sp.z);
				HeroArts.setTransform(st, 0.65f, 0.65f, 0.65f, new Quaternionf().rotateY(m.tick * 0.4f).rotateX(m.tick * 0.25f));
				m.lv.sendParticles(RAINBOW[(i + m.tick) % RAINBOW.length], sp.x, sp.y, sp.z, 2, 0.1, 0.1, 0.1, 0);
			}
		}
		if (m.tick == 25) {
			HeroArts.impactFrame(m.lv, m.aim.add(0, 1.0, 0), 0xFFFF96E8, RAINBOW[0], RAINBOW[4], 16);
			for (int k = 0; k < 6; k++) {
				double a = k * Math.PI / 3.0;
				m.lv.sendParticles(RAINBOW[k], m.aim.x + Math.cos(a) * 1.8, m.aim.y + 0.9, m.aim.z + Math.sin(a) * 1.8, 12, 0.5, 0.4, 0.5, 0);
			}
			m.lv.playSound(null, BlockPos.containing(m.aim), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.NEUTRAL, 0.70f, 1.55f);
			m.lv.playSound(null, BlockPos.containing(m.aim), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.NEUTRAL, 0.65f, 1.35f);
			for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.aim, 5.2)) {
				HeroArts.dealFairDamage(m.lv, m.owner, e, 16.0f, 16.0f);
				if (!HeroArts.isBoss(e)) {
					Vec3 out = e.position().subtract(m.aim).multiply(1, 0, 1);
					if (out.lengthSqr() > 0.01) out = out.normalize();
					e.setDeltaMovement(out.x * 0.85, 0.45, out.z * 0.85);
					HeroArts.syncVel(e);
				}
			}
			if (m.owner.distanceTo(m.caster) <= 14.0) {
				m.owner.addEffect(new MobEffectInstance(MobEffects.SPEED, 100, 0, true, false, true));
			}
		}
		return m.tick >= 34;
	}

	// ================================================================ 4. THE ERASER — Literal Rub Out + Margin Wipe
	private static boolean tickEraser(Move m) {
		DustParticleOptions pink = new DustParticleOptions(0xFF9AC4, 1.35f);
		DustParticleOptions white = new DustParticleOptions(0xFFF4F8, 1.15f);
		LivingEntity tgt = targetOf(m, 18.0);

		// Margin Wipe: scrub hostile projectiles out of the air around caster & player
		if (m.tick % 4 == 1) {
			AABB scrub = m.owner.getBoundingBox().inflate(7.5).minmax(m.caster.getBoundingBox().inflate(7.5));
			for (Projectile pr : m.lv.getEntitiesOfClass(Projectile.class, scrub, x -> x.isAlive() && x.getOwner() != m.owner && x.getOwner() != m.caster)) {
				m.lv.sendParticles(pink, pr.getX(), pr.getY(), pr.getZ(), 6, 0.15, 0.15, 0.15, 0);
				m.lv.sendParticles(ParticleTypes.POOF, pr.getX(), pr.getY(), pr.getZ(), 4, 0.12, 0.12, 0.12, 0.02);
				pr.discard();
			}
		}

		if (m.tick == 1 && tgt != null) {
			Display.ItemDisplay d = HeroArts.spawnVfx(m.lv, tgt.position().add(0, tgt.getBbHeight() + 0.5, 0), "ha_eraser", 1.35f, 1.35f, 1.35f, new Quaternionf());
			if (d != null) m.vfx.add(d);
		}
		if (tgt != null && m.tick <= 26 && !m.vfx.isEmpty() && !m.vfx.get(0).isRemoved()) {
			// Vigorous back-and-forth rubber scrubbing over the target!
			double scrubX = Math.sin(m.tick * 1.35) * 0.85;
			Vec3 pos = tgt.position().add(scrubX, tgt.getBbHeight() * 0.72 + 0.25, Math.cos(m.tick * 0.9) * 0.35);
			m.vfx.get(0).setPos(pos.x, pos.y, pos.z);
			HeroArts.setTransform(m.vfx.get(0), 1.45f, 1.45f, 1.45f, new Quaternionf().rotateY(m.tick * 0.2f).rotateZ((float) Math.sin(m.tick * 1.35) * 0.55f));
			m.lv.sendParticles(pink, tgt.getX(), tgt.getY() + tgt.getBbHeight() * 0.5, tgt.getZ(), 5, 0.4, 0.4, 0.4, 0);
			m.lv.sendParticles(white, tgt.getX(), tgt.getY() + tgt.getBbHeight() * 0.5, tgt.getZ(), 3, 0.35, 0.35, 0.35, 0);
			if (m.tick % 6 == 0) {
				m.lv.playSound(null, tgt.blockPosition(), SoundEvents.BRUSH_GENERIC, SoundSource.NEUTRAL, 0.75f, 1.15f + (m.tick % 3) * 0.1f);
			}
			if (m.tick == 24) {
				boolean canErase = !HeroArts.isBoss(tgt) && (tgt.getHealth() <= 55.0f || tgt.getHealth() <= tgt.getMaxHealth() * 0.48f);
				if (canErase) {
					// Literally RUBS OUT the non-boss mob in a clean poof of pink eraser shavings!
					HeroArts.impactFrame(m.lv, tgt.position().add(0, 0.9, 0), 0xFFFFB2D8, pink, white, 24);
					m.lv.sendParticles(ParticleTypes.POOF, tgt.getX(), tgt.getY() + 0.8, tgt.getZ(), 22, 0.45, 0.55, 0.45, 0.05);
					m.lv.playSound(null, tgt.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.65f, 1.85f);
					tgt.setInvulnerableTime(0);
					tgt.hurtServer(m.lv, m.lv.damageSources().playerAttack(m.owner), tgt.getHealth() + 40.0f);
				} else {
					// Bosses & very tanky mobs: never erased — just clean fair damage!
					HeroArts.dealFairDamage(m.lv, m.owner, tgt, 15.0f, 12.0f);
					HeroArts.safeDebuff(tgt, MobEffects.SLOWNESS, 60, 0);
					HeroArts.impactFrame(m.lv, tgt.position().add(0, 0.9, 0), 0xFFFFB2D8, pink, white, 14);
				}
			}
		}
		return m.tick >= 30;
	}

	// ================================================================ 5. APOPHISS — Tail Mace & Spectral Serpent Jaws
	private static boolean tickApo(Move m) {
		float mul = formMul(m.form);
		String suf = formSuf(m.form);
		int col = "wf".equals(m.form) ? 0xFF56E4FF : "eth".equals(m.form) ? 0xFFFFE49C : 0xFF42E868;
		DustParticleOptions d1 = new DustParticleOptions(col & 0xFFFFFF, 1.45f);
		DustParticleOptions d2 = new DustParticleOptions("wf".equals(m.form) ? 0x1A6EF0 : 0x1E0A26, 1.35f);

		if (m.tick == 8) {
			// Tail mace sweep around Apophiss!
			m.lv.sendParticles(ParticleTypes.SWEEP_ATTACK, m.caster.getX(), m.caster.getY() + 1.0, m.caster.getZ(), 4, 1.4, 0.2, 1.4, 0);
			m.lv.playSound(null, m.caster.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.NEUTRAL, 0.72f, 0.72f);
			for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.caster.position(), 5.0)) {
				HeroArts.dealFairDamage(m.lv, m.owner, e, 10.5f * mul, 10.0f);
				if (!HeroArts.isBoss(e)) {
					Vec3 out = e.position().subtract(m.caster.position()).multiply(1, 0, 1);
					if (out.lengthSqr() > 0.01) out = out.normalize();
					e.setDeltaMovement(out.x * 1.1, 0.35, out.z * 1.1);
					HeroArts.syncVel(e);
				}
			}
		}
		if (m.tick == 12) {
			LivingEntity tgt = targetOf(m, 16.0);
			if (tgt != null) m.aim = tgt.position();
			double gy = HeroArts.groundY(m.lv, m.aim.x, m.aim.y, m.aim.z);
			m.aim = new Vec3(m.aim.x, gy, m.aim.z);
			Display.ItemDisplay upper = HeroArts.spawnVfx(m.lv, m.aim.add(0, 2.2, 0), "ha_serp_jaw_" + suf, 1.85f, 1.85f, 1.85f, new Quaternionf().rotateX(-0.75f));
			Display.ItemDisplay lower = HeroArts.spawnVfx(m.lv, m.aim.add(0, 0.35, 0), "ha_serp_jaw_" + suf, 1.85f, 1.85f, 1.85f, new Quaternionf().rotateZ((float) Math.PI).rotateX(-0.75f));
			if (upper != null) m.vfx.add(upper);
			if (lower != null) m.vfx.add(lower);
		}
		if (m.tick >= 13 && m.tick <= 26 && m.vfx.size() >= 2) {
			float u = Math.min(1.0f, (m.tick - 12) / 10.0f);
			float jawAng = -0.82f * (1.0f - u * u);
			float yawR = (float) Math.toRadians(-m.yaw);
			m.vfx.get(0).setPos(m.aim.x, m.aim.y + 2.2 - u * 1.05, m.aim.z);
			HeroArts.setTransform(m.vfx.get(0), 1.9f, 1.9f, 1.9f, new Quaternionf().rotateY(yawR).rotateX(jawAng));
			m.vfx.get(1).setPos(m.aim.x, m.aim.y + 0.35 + u * 0.55, m.aim.z);
			HeroArts.setTransform(m.vfx.get(1), 1.9f, 1.9f, 1.9f, new Quaternionf().rotateY(yawR).rotateZ((float) Math.PI).rotateX(jawAng));
			if (m.tick == 22) {
				HeroArts.impactFrame(m.lv, m.aim.add(0, 1.0, 0), col, d1, d2, 24);
				m.lv.playSound(null, BlockPos.containing(m.aim), SoundEvents.EVOKER_FANGS_ATTACK, SoundSource.NEUTRAL, 0.78f, 0.78f);
				for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.aim, 3.8)) {
					HeroArts.dealFairDamage(m.lv, m.owner, e, 16.0f * mul, 16.0f);
					if ("wf".equals(m.form)) e.igniteForSeconds(5);
					HeroArts.safeDebuff(e, MobEffects.WITHER, 80, 0);
				}
			}
		}
		return m.tick >= 34;
	}

	// ================================================================ 6. ASHUR — Caldera Magma Fissure
	private static boolean tickAshur(Move m) {
		DustParticleOptions magma = new DustParticleOptions(0xFF5A1C, 1.45f);
		DustParticleOptions ember = new DustParticleOptions(0xFFD042, 1.2f);
		if (m.tick == 10) {
			m.anchor = m.aim;
			HeroArts.impactFrame(m.lv, m.anchor.add(0, 0.6, 0), 0xFFFF6824, magma, ember, 20);
			m.lv.playSound(null, BlockPos.containing(m.anchor), SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, 0.68f, 0.55f);
			m.lv.playSound(null, BlockPos.containing(m.anchor), SoundEvents.BLAZE_SHOOT, SoundSource.NEUTRAL, 0.68f, 0.75f);
		}
		if (m.tick == 10 || m.tick == 16 || m.tick == 22) {
			int ring = (m.tick - 10) / 6;
			double r = 1.6 + ring * 1.85;
			int n = 5 + ring * 2;
			for (int i = 0; i < n; i++) {
				double a = i * (Math.PI * 2.0 / n) + ring * 0.4;
				double x = m.anchor.x + Math.cos(a) * r, z = m.anchor.z + Math.sin(a) * r;
				double y = HeroArts.groundY(m.lv, x, m.anchor.y, z);
				Vec3 g = new Vec3(x, y, z);
				Display.ItemDisplay sp = HeroArts.spawnVfx(m.lv, g.add(0, 0.7, 0), "ha_magma_spire", 0.95f, 1.55f + ring * 0.2f, 0.95f, new Quaternionf().rotateY((float) a).rotateX(0.18f));
				if (sp != null) m.vfx.add(sp);
				m.lv.sendParticles(ParticleTypes.LAVA, x, y + 0.5, z, 3, 0.25, 0.3, 0.25, 0.05);
				m.lv.sendParticles(ParticleTypes.FLAME, x, y + 0.7, z, 5, 0.3, 0.4, 0.3, 0.04);
			}
			for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.anchor, r + 1.1)) {
				if (!m.hitOnce.add(e.getUUID())) continue;
				HeroArts.dealFairDamage(m.lv, m.owner, e, 16.5f, 16.0f);
				e.igniteForSeconds(5);
				if (!HeroArts.isBoss(e)) { e.setDeltaMovement(0, 0.56, 0); HeroArts.syncVel(e); }
			}
		}
		return m.tick >= 40;
	}

	// ================================================================ 7. KING OMEGA — Ghastly Soul Choir
	private static boolean tickOmega(Move m) {
		DustParticleOptions gh = new DustParticleOptions(0x70F0D8, 1.35f);
		DustParticleOptions dk = new DustParticleOptions(0x1E3844, 1.25f);
		if (m.tick == 1) {
			for (int i = 0; i < 6; i++) {
				Display.ItemDisplay d = HeroArts.spawnVfx(m.lv, m.caster.position().add(0, 1.4, 0), "ha_ghost_wisp", 0.85f, 0.85f, 0.85f, new Quaternionf());
				if (d != null) m.vfx.add(d);
			}
		}
		if (m.tick <= 38) {
			float u = m.tick / 38.0f;
			Vec3 center = m.caster.position().lerp(m.aim, Math.sin(u * Math.PI) * 0.85);
			for (int i = 0; i < m.vfx.size(); i++) {
				Display.ItemDisplay d = m.vfx.get(i);
				if (d == null || d.isRemoved()) continue;
				double a = u * Math.PI * 4.5 + i * (Math.PI / 3.0);
				double r = 1.1 + Math.sin(u * Math.PI) * 4.2;
				Vec3 pos = center.add(Math.cos(a) * r, 1.25 + Math.sin(a * 2.0) * 0.55, Math.sin(a) * r);
				d.setPos(pos.x, pos.y, pos.z);
				HeroArts.setTransform(d, 0.9f, 0.9f, 0.9f, new Quaternionf().rotateY((float) -a));
				if (m.tick % 2 == 0) m.lv.sendParticles(i % 2 == 0 ? gh : dk, pos.x, pos.y, pos.z, 2, 0.14, 0.14, 0.14, 0);
			}
			if (m.tick == 18 || m.tick == 28) {
				m.lv.playSound(null, BlockPos.containing(center), SoundEvents.SOUL_ESCAPE.value(), SoundSource.NEUTRAL, 0.72f, 0.85f);
				for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, center, 5.2)) {
					HeroArts.dealFairDamage(m.lv, m.owner, e, 9.5f, 9.0f);
					HeroArts.safeDebuff(e, MobEffects.WEAKNESS, 80, 0);
					m.lv.sendParticles(ParticleTypes.SCULK_SOUL, e.getX(), e.getY() + 1.0, e.getZ(), 5, 0.25, 0.35, 0.25, 0.04);
				}
				m.caster.heal(3.0f);
				if (m.owner.distanceTo(m.caster) <= 12.0) m.owner.heal(2.0f);
			}
		}
		return m.tick >= 42;
	}

	// ================================================================ 8. KING EMERSON — Gilded Royal Flourish
	private static boolean tickEmerson(Move m) {
		DustParticleOptions gold = new DustParticleOptions(0xFFD852, 1.35f);
		DustParticleOptions cream = new DustParticleOptions(0xFFF6D2, 1.15f);
		if (m.tick == 6 || m.tick == 14 || m.tick == 22) {
			int idx = (m.tick - 6) / 8;
			LivingEntity tgt = targetOf(m, 16.0);
			if (tgt != null) { m.aim = tgt.position(); m.yaw = HeroArts.yawTo(m.caster.position(), m.aim); }
			HeroArts.lockYaw(m.caster, m.yaw);
			double rad = Math.toRadians(m.yaw);
			Vec3 dir = new Vec3(-Math.sin(rad), 0, Math.cos(rad));
			Vec3 start = m.caster.position().add(0, 1.15, 0).add(dir.scale(1.1));
			float roll = idx == 0 ? 0.45f : idx == 1 ? -0.45f : 0.0f;
			Display.ItemDisplay d = HeroArts.spawnVfx(m.lv, start, "ha_emerson_arc", 1.55f + idx * 0.2f, 1.55f + idx * 0.2f, 1.55f, HeroArts.lookQuat(dir).rotateZ(roll));
			if (d != null) { m.vfx.add(d); m.pts.add(dir); }
			m.lv.playSound(null, m.caster.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.NEUTRAL, 0.65f, 1.15f + idx * 0.15f);
			m.lv.playSound(null, m.caster.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.55f, 1.35f + idx * 0.15f);
		}
		for (int i = 0; i < m.vfx.size(); i++) {
			Display.ItemDisplay d = m.vfx.get(i);
			if (d == null || d.isRemoved()) continue;
			Vec3 dir = m.pts.get(i);
			Vec3 next = d.position().add(dir.scale(0.85));
			d.setPos(next.x, next.y, next.z);
			m.lv.sendParticles(i % 2 == 0 ? gold : cream, next.x, next.y, next.z, 3, 0.35, 0.15, 0.35, 0);
			for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, next, 2.3)) {
				if (!m.hitOnce.add(UUID.nameUUIDFromBytes((e.getUUID() + ":" + i).getBytes()))) continue;
				HeroArts.dealFairDamage(m.lv, m.owner, e, i == 2 ? 9.5f : 6.5f, 7.0f);
				HeroArts.impactFrame(m.lv, e.position().add(0, 1.0, 0), 0xFFFFE27A, gold, cream, 10);
			}
		}
		return m.tick >= 38;
	}

	// ================================================================ 9. GEM OF CREATIVITY — Living Sketchbook Buddy Parade!
	private static boolean tickGem(Move m) {
		float mul = formMul(m.form);
		int col = "wf".equals(m.form) ? 0xFF5CE4FF : "eth".equals(m.form) ? 0xFFFFE8A6 : 0xFFFF88E8;
		if (m.tick == 1) {
			m.anchor = m.caster.position();
			for (int i = 0; i < 4; i++) {
				String buddy = GEM_BUDDIES[(i + ThreadLocalRandom.current().nextInt(GEM_BUDDIES.length)) % GEM_BUDDIES.length];
				Display.ItemDisplay d = HeroArts.spawnVfx(m.lv, m.anchor.add(0, 0.9, 0), buddy, 1.05f, 1.05f, 1.05f, new Quaternionf());
				if (d != null) m.vfx.add(d);
			}
			m.lv.playSound(null, m.caster.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.NEUTRAL, 0.65f, 1.45f);
		}
		if (m.tick <= 42) {
			LivingEntity tgt = targetOf(m, 18.0);
			if (tgt != null) m.aim = tgt.position();
			for (int i = 0; i < m.vfx.size(); i++) {
				Display.ItemDisplay d = m.vfx.get(i);
				if (d == null || d.isRemoved()) continue;
				int start = i * 5;
				if (m.tick < start) continue;
				float u = Math.min(1.0f, (m.tick - start) / 22.0f);
				double side = (i - 1.5) * 1.15 * Math.sin(u * Math.PI);
				double rad = Math.toRadians(m.yaw);
				Vec3 perp = new Vec3(Math.cos(rad), 0, Math.sin(rad));
				double hop = Math.abs(Math.sin(u * Math.PI * 3.0)) * 1.25;
				Vec3 pos = m.anchor.lerp(m.aim, u).add(perp.scale(side)).add(0, 0.55 + hop, 0);
				d.setPos(pos.x, pos.y, pos.z);
				HeroArts.setTransform(d, 1.05f, 1.05f, 1.05f, new Quaternionf().rotateY((float) Math.toRadians(-m.yaw) + (float) Math.sin(m.tick * 0.4) * 0.3f));
				m.lv.sendParticles(RAINBOW[(i + m.tick) % RAINBOW.length], pos.x, pos.y, pos.z, 2, 0.14, 0.14, 0.14, 0);
				if (m.tick == start + 22) {
					HeroArts.impactFrame(m.lv, pos, col, RAINBOW[i % RAINBOW.length], RAINBOW[(i + 2) % RAINBOW.length], 14);
					m.lv.playSound(null, BlockPos.containing(pos), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.NEUTRAL, 0.58f, 1.2f + i * 0.18f);
					for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.aim, 4.2)) {
						HeroArts.dealFairDamage(m.lv, m.owner, e, 5.2f * mul, 5.0f);
						if ("wf".equals(m.form)) e.igniteForSeconds(3);
					}
					d.discard();
				}
			}
		}
		return m.tick >= 46;
	}

	// ================================================================ 10. MR. CAPSHUN — Comic [BAM!] Anvil Drop
	private static boolean tickCapshun(Move m) {
		float mul = formMul(m.form);
		DustParticleOptions yel = new DustParticleOptions(0xFFE038, 1.45f);
		DustParticleOptions red = new DustParticleOptions(0xF03248, 1.35f);
		if (m.tick == 1) {
			double gy = HeroArts.groundY(m.lv, m.aim.x, m.aim.y, m.aim.z);
			m.aim = new Vec3(m.aim.x, gy, m.aim.z);
			Display.ItemDisplay d = HeroArts.spawnVfx(m.lv, m.aim.add(0, 6.2, 0), "ha_cap_bam", 2.1f, 1.5f, 1.5f, new Quaternionf().rotateY((float) Math.toRadians(-m.yaw)));
			if (d != null) m.vfx.add(d);
		}
		if (!m.vfx.isEmpty() && !m.vfx.get(0).isRemoved()) {
			Display.ItemDisplay d = m.vfx.get(0);
			if (m.tick <= 14) {
				// Comic tremble high overhead!
				double shake = Math.sin(m.tick * 2.5) * 0.16;
				d.setPos(m.aim.x + shake, m.aim.y + 6.2, m.aim.z);
				m.lv.sendParticles(yel, m.aim.x, m.aim.y + 0.15, m.aim.z, 4, 1.1, 0.05, 1.1, 0);
			} else if (m.tick <= 20) {
				float u = (m.tick - 14) / 6.0f;
				d.setPos(m.aim.x, m.aim.y + 6.2 - u * u * 5.2, m.aim.z);
				if (m.tick == 20) {
					HeroArts.impactFrame(m.lv, m.aim.add(0, 0.9, 0), 0xFFFFE248, yel, red, 26);
					m.lv.playSound(null, BlockPos.containing(m.aim), SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, 0.72f, 0.92f);
					for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.aim, 4.2)) {
						HeroArts.dealFairDamage(m.lv, m.owner, e, 16.5f * mul, 16.0f);
						HeroArts.safeDebuff(e, MobEffects.SLOWNESS, 70, 1);
					}
				}
			}
		}
		return m.tick >= 36;
	}

	// ================================================================ 11. THE CURSOR — Click-Drag Slam / Buffering / Hourglass
	private static boolean tickCursor(Move m) {
		DustParticleOptions cy = new DustParticleOptions(0x52E6FF, 1.35f);
		DustParticleOptions wh = new DustParticleOptions(0xFFFFFF, 1.15f);
		LivingEntity tgt = targetOf(m, 18.0);

		if (m.variant == 0 && tgt != null && !HeroArts.isBoss(tgt)) {
			// CLICK & DRAG UP 6 BLOCKS -> SLAM DOWN!
			if (m.tick == 1) {
				tgt.setNoGravity(true);
				m.lifted = true;
				m.anchor = tgt.position();
				Display.ItemDisplay ptr = HeroArts.spawnVfx(m.lv, tgt.position().add(0, 1.6, 0), "ha_cursor_hand", 1.35f, 1.35f, 1.35f, new Quaternionf());
				if (ptr != null) m.vfx.add(ptr);
				m.lv.playSound(null, tgt.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.NEUTRAL, 0.75f, 1.45f);
			}
			if (m.tick <= 18) {
				float u = m.tick / 18.0f;
				Vec3 dest = m.anchor.add(0, u * 6.0, 0);
				if (m.lv.noCollision(tgt, tgt.getDimensions(tgt.getPose()).makeBoundingBox(dest))) {
					tgt.setPos(dest.x, dest.y, dest.z);
				}
				tgt.setDeltaMovement(Vec3.ZERO);
				HeroArts.syncVel(tgt);
				if (!m.vfx.isEmpty() && !m.vfx.get(0).isRemoved()) m.vfx.get(0).setPos(tgt.getX(), tgt.getY() + tgt.getBbHeight() + 0.4, tgt.getZ());
				m.lv.sendParticles(wh, tgt.getX(), tgt.getY() + 0.6, tgt.getZ(), 3, 0.25, 0.25, 0.25, 0);
			} else if (m.tick == 20) {
				tgt.setNoGravity(false);
				m.lifted = false;
				tgt.setDeltaMovement(0, -1.75, 0);
				HeroArts.syncVel(tgt);
				m.lv.playSound(null, tgt.blockPosition(), SoundEvents.TRIDENT_THROW.value(), SoundSource.NEUTRAL, 0.70f, 0.75f);
			} else if (m.tick == 27) {
				HeroArts.dealFairDamage(m.lv, m.owner, tgt, 15.5f, 14.0f);
				HeroArts.impactFrame(m.lv, tgt.position().add(0, 0.6, 0), 0xFFFFFFFF, wh, cy, 20);
				m.lv.playSound(null, tgt.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, 0.65f, 0.85f);
			}
			return m.tick >= 34;
		}
		if (m.variant == 1) {
			// BUFFERING... spinner ring freezes nearby non-boss mobs!
			if (m.tick == 1) {
				m.lv.playSound(null, BlockPos.containing(m.aim), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.68f, 1.55f);
				int cnt = 0;
				for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.aim, 5.2)) {
					if (HeroArts.isBoss(e)) {
						HeroArts.dealFairDamage(m.lv, m.owner, e, 10.0f, 10.0f);
					} else if (cnt < 4) {
						HeroArts.freezeMob(m.lv, e, 52, "ha_cursor_spin", 0.75f);
						HeroArts.dealFairDamage(m.lv, m.owner, e, 8.5f, 8.5f);
						cnt++;
					}
				}
				HeroArts.impactFrame(m.lv, m.aim.add(0, 1.2, 0), 0xFF52E6FF, cy, wh, 16);
			}
			return m.tick >= 20;
		}
		// HOURGLASS SMASH (always used on bosses too!)
		if (m.tick == 1) {
			Display.ItemDisplay hg = HeroArts.spawnVfx(m.lv, m.aim.add(0, 3.6, 0), "ha_cursor_hg", 1.75f, 1.75f, 1.75f, new Quaternionf());
			if (hg != null) m.vfx.add(hg);
		}
		if (!m.vfx.isEmpty() && !m.vfx.get(0).isRemoved() && m.tick <= 22) {
			float u = Math.min(1.0f, m.tick / 16.0f);
			m.vfx.get(0).setPos(m.aim.x, m.aim.y + 3.6 - u * u * 2.5, m.aim.z);
			HeroArts.setTransform(m.vfx.get(0), 1.85f, 1.85f, 1.85f, new Quaternionf().rotateZ(u * (float) Math.PI));
			if (m.tick == 16) {
				HeroArts.impactFrame(m.lv, m.aim.add(0, 0.8, 0), 0xFFFFE078, cy, wh, 22);
				m.lv.playSound(null, BlockPos.containing(m.aim), SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, 0.68f, 0.75f);
				for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.aim, 4.0)) {
					HeroArts.dealFairDamage(m.lv, m.owner, e, 15.0f, 15.0f);
					HeroArts.safeDebuff(e, MobEffects.SLOWNESS, 60, 0);
				}
			}
		}
		return m.tick >= 30;
	}

	// ================================================================ 12. DONADO — Royal Golden Meteor Slam
	private static boolean tickDon(Move m) {
		DustParticleOptions gold = new DustParticleOptions(0xFFCC40, 1.45f);
		DustParticleOptions white = new DustParticleOptions(0xFFF6D4, 1.2f);
		if (m.tick == 1) {
			m.caster.setNoGravity(true);
			m.movedAir = true;
			m.anchor = m.caster.position();
		}
		if (m.tick <= 18) {
			double u = m.tick / 18.0;
			Vec3 p = m.anchor.lerp(m.aim, u).add(0, Math.sin(u * Math.PI) * 3.8, 0);
			m.caster.setDeltaMovement(p.subtract(m.caster.position()).scale(0.55));
			HeroArts.syncVel(m.caster);
			m.lv.sendParticles(gold, m.caster.getX(), m.caster.getY() + 0.5, m.caster.getZ(), 5, 0.3, 0.3, 0.3, 0);
			return false;
		}
		if (m.tick == 19) {
			m.caster.setNoGravity(false);
			m.caster.resetFallDistance();
			m.caster.setDeltaMovement(Vec3.ZERO);
			HeroArts.syncVel(m.caster);
			double gy = HeroArts.groundY(m.lv, m.aim.x, m.aim.y, m.aim.z);
			m.aim = new Vec3(m.aim.x, gy, m.aim.z);
			Display.ItemDisplay ring = HeroArts.spawnVfx(m.lv, m.aim.add(0, 0.14, 0), "ha_gold_ring", 1.0f, 0.4f, 1.0f, new Quaternionf());
			if (ring != null) m.vfx.add(ring);
			HeroArts.impactFrame(m.lv, m.aim.add(0, 0.7, 0), 0xFFFFD858, gold, white, 24);
			m.lv.playSound(null, BlockPos.containing(m.aim), SoundEvents.ANVIL_LAND, SoundSource.NEUTRAL, 0.65f, 0.85f);
			m.lv.playSound(null, BlockPos.containing(m.aim), SoundEvents.BELL_RESONATE, SoundSource.NEUTRAL, 0.55f, 1.25f);
			for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.aim, 4.8)) {
				HeroArts.dealFairDamage(m.lv, m.owner, e, 16.0f, 16.0f);
				if (!HeroArts.isBoss(e)) { e.setDeltaMovement(0, 0.55, 0); HeroArts.syncVel(e); }
			}
		}
		if (m.tick >= 20 && m.tick <= 32 && !m.vfx.isEmpty() && !m.vfx.get(0).isRemoved()) {
			float u = (m.tick - 19) / 13.0f;
			float sc = 1.0f + u * 7.5f;
			HeroArts.setTransform(m.vfx.get(0), sc, 0.35f, sc, new Quaternionf().rotateY(m.tick * 0.2f));
		}
		return m.tick >= 34;
	}

	// ================================================================ 13. GOLDEN DOODLE (GOOSE) — Golden Eggs & Goofy Face-Scratch!
	private static boolean tickGoose(Move m) {
		DustParticleOptions gold = new DustParticleOptions(0xFFE052, 1.3f);
		DustParticleOptions feath = new DustParticleOptions(0xFFF4CC, 1.15f);
		LivingEntity tgt = targetOf(m, 16.0);

		// Phase 1 (ticks 1..20): Launch 3 bouncing 3D Golden Eggs!
		if (m.tick == 1 || m.tick == 6 || m.tick == 11) {
			Display.ItemDisplay egg = HeroArts.spawnVfx(m.lv, m.caster.position().add(0, 0.9, 0), "ha_gold_egg", 0.85f, 0.85f, 0.85f, new Quaternionf());
			if (egg != null) { m.vfx.add(egg); m.pts.add(m.caster.position().add(0, 0.9, 0)); }
			m.lv.playSound(null, m.caster.blockPosition(), SoundEvents.CHICKEN_EGG, SoundSource.NEUTRAL, 0.72f, 1.25f + (m.tick * 0.04f));
		}
		for (int i = 0; i < m.vfx.size(); i++) {
			Display.ItemDisplay egg = m.vfx.get(i);
			if (egg == null || egg.isRemoved()) continue;
			int age = m.tick - (1 + i * 5);
			if (age < 0 || age > 14) continue;
			float u = age / 14.0f;
			Vec3 dest = tgt != null ? tgt.position().add(0, 0.7, 0) : m.aim.add(0, 0.7, 0);
			Vec3 p = m.pts.get(i).lerp(dest, u).add(0, Math.abs(Math.sin(u * Math.PI * 2.0)) * 1.45, 0);
			egg.setPos(p.x, p.y, p.z);
			HeroArts.setTransform(egg, 0.85f, 0.85f, 0.85f, new Quaternionf().rotateX(age * 0.55f).rotateY(age * 0.35f));
			if (age == 14) {
				HeroArts.impactFrame(m.lv, p, 0xFFFFE45C, gold, feath, 12);
				m.lv.playSound(null, BlockPos.containing(p), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.NEUTRAL, 0.55f, 1.4f);
				for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, p, 2.8)) {
					HeroArts.dealFairDamage(m.lv, m.owner, e, 5.5f, 5.0f);
				}
				egg.discard();
			}
		}

		// Phase 2 (ticks 20..38): Goofily flutters up and scratches the enemy's face with her feet!
		if (tgt != null && m.tick >= 20 && m.tick <= 36) {
			if (m.tick == 20) { m.caster.setNoGravity(true); m.movedAir = true; }
			Vec3 facePos = tgt.position().add(0, Math.min(2.2, tgt.getBbHeight() * 0.85), 0);
			double rad = Math.toRadians(HeroArts.yawTo(facePos, m.caster.position()));
			Vec3 hover = facePos.add(-Math.sin(rad) * 0.9, 0.25 + Math.sin(m.tick * 1.6) * 0.22, Math.cos(rad) * 0.9);
			m.caster.setDeltaMovement(hover.subtract(m.caster.position()).scale(0.42));
			HeroArts.syncVel(m.caster);
			HeroArts.lockYaw(m.caster, HeroArts.yawTo(m.caster.position(), facePos));
			m.lv.sendParticles(feath, facePos.x, facePos.y, facePos.z, 4, 0.4, 0.35, 0.4, 0);
			if (m.tick % 4 == 0) {
				HeroArts.dealFairDamage(m.lv, m.owner, tgt, 3.2f, 3.0f);
				HeroArts.safeDebuff(tgt, MobEffects.BLINDNESS, 50, 0); // auto-skipped on bosses!
				m.lv.sendParticles(ParticleTypes.CRIT, facePos.x, facePos.y, facePos.z, 6, 0.3, 0.25, 0.3, 0.08);
				m.lv.playSound(null, tgt.blockPosition(), SoundEvents.PLAYER_ATTACK_WEAK, SoundSource.NEUTRAL, 0.60f, 1.55f);
			}
		}
		if (m.tick == 37) {
			m.caster.setNoGravity(false);
			m.caster.resetFallDistance();
		}
		return m.tick >= 40;
	}

	// ================================================================ 14. THE GAMEBOY — 1-by-1 8-Bit Mario, Link, Kirby!
	private static boolean tickGameboy(Move m) {
		LivingEntity tgt = targetOf(m, 18.0);
		if (tgt != null) m.aim = tgt.position();

		// BEAT 1 (ticks 1..24): 8-BIT MARIO double head-stomp!
		if (m.tick == 1) {
			Display.ItemDisplay mario = HeroArts.spawnVfx(m.lv, m.caster.position().add(0, 1.0, 0), "ha_gb_mario", 1.2f, 1.2f, 1.2f, new Quaternionf());
			if (mario != null) m.vfx.add(mario);
			m.lv.playSound(null, m.caster.blockPosition(), SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.NEUTRAL, 0.70f, 1.35f);
		}
		if (m.tick <= 23 && !m.vfx.isEmpty() && !m.vfx.get(0).isRemoved()) {
			Display.ItemDisplay mario = m.vfx.get(0);
			float u = m.tick / 23.0f;
			double arcY = Math.abs(Math.sin(u * Math.PI * 2.0)) * 2.6;
			Vec3 p = m.caster.position().lerp(m.aim, Math.min(1.0, u * 1.15)).add(0, 0.8 + arcY, 0);
			mario.setPos(p.x, p.y, p.z);
			HeroArts.setTransform(mario, 1.2f, 1.2f, 1.2f, new Quaternionf().rotateY((float) Math.toRadians(-m.yaw)));
			if (m.tick == 12 || m.tick == 22) {
				HeroArts.impactFrame(m.lv, m.aim.add(0, 1.4, 0), 0xFFFF3838, new DustParticleOptions(0xF02828, 1.3f), new DustParticleOptions(0xFFE03C, 1.2f), 14);
				m.lv.playSound(null, BlockPos.containing(m.aim), SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.NEUTRAL, 0.72f, m.tick == 12 ? 1.6f : 1.95f);
				for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.aim, 3.0)) {
					HeroArts.dealFairDamage(m.lv, m.owner, e, 6.2f, 5.5f);
				}
			}
			if (m.tick == 23) mario.discard();
		}

		// BEAT 2 (ticks 25..47): 8-BIT LINK 360-degree sword spin-slash!
		if (m.tick == 25) {
			Display.ItemDisplay link = HeroArts.spawnVfx(m.lv, m.aim.add(0, 1.0, 0), "ha_gb_link", 1.2f, 1.2f, 1.2f, new Quaternionf());
			if (link != null) m.vfx.add(link);
			m.lv.playSound(null, BlockPos.containing(m.aim), SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.NEUTRAL, 0.70f, 1.15f);
		}
		if (m.tick >= 26 && m.tick <= 47 && m.vfx.size() >= 2 && !m.vfx.get(1).isRemoved()) {
			Display.ItemDisplay link = m.vfx.get(1);
			int age = m.tick - 25;
			double a = age * 0.52;
			Vec3 p = m.aim.add(Math.cos(a) * 1.6, 0.95, Math.sin(a) * 1.6);
			link.setPos(p.x, p.y, p.z);
			HeroArts.setTransform(link, 1.25f, 1.25f, 1.25f, new Quaternionf().rotateY((float) (-a * 2.2)));
			m.lv.sendParticles(new DustParticleOptions(0x36D854, 1.25f), p.x, p.y, p.z, 3, 0.18, 0.12, 0.18, 0);
			if (age == 10 || age == 18) {
				m.lv.sendParticles(ParticleTypes.SWEEP_ATTACK, m.aim.x, m.aim.y + 1.0, m.aim.z, 2, 1.1, 0.2, 1.1, 0);
				m.lv.playSound(null, BlockPos.containing(m.aim), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.NEUTRAL, 0.65f, 1.35f);
				for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.aim, 3.8)) {
					HeroArts.dealFairDamage(m.lv, m.owner, e, 6.0f, 5.5f);
				}
			}
			if (m.tick == 47) link.discard();
		}

		// BEAT 3 (ticks 49..74): 8-BIT KIRBY vacuum inhale + giant Star Spit!
		if (m.tick == 49) {
			Display.ItemDisplay kirby = HeroArts.spawnVfx(m.lv, m.caster.position().lerp(m.aim, 0.55).add(0, 1.1, 0), "ha_gb_kirby", 1.25f, 1.25f, 1.25f, new Quaternionf());
			if (kirby != null) m.vfx.add(kirby);
			m.lv.playSound(null, m.caster.blockPosition(), SoundEvents.BREEZE_INHALE, SoundSource.NEUTRAL, 0.72f, 1.35f);
		}
		if (m.tick >= 50 && m.tick <= 74 && m.vfx.size() >= 3 && !m.vfx.get(2).isRemoved()) {
			Display.ItemDisplay kirby = m.vfx.get(2);
			Vec3 kp = kirby.position();
			if (m.tick <= 62) {
				// Vacuum inhale pulls non-boss enemies inward!
				for (int i = 0; i < 4; i++) {
					double a = m.tick * 0.6 + i * Math.PI * 0.5;
					double r = 3.2 - ((m.tick - 50) / 12.0) * 2.4;
					m.lv.sendParticles(new DustParticleOptions(0xFFA8D6, 1.2f), kp.x + Math.cos(a) * r, kp.y, kp.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
				}
				for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, kp, 5.0)) {
					if (!HeroArts.isBoss(e)) {
						Vec3 pull = kp.subtract(e.position()).multiply(1, 0, 1);
						if (pull.lengthSqr() > 0.25) {
							pull = pull.normalize().scale(0.24);
							e.setDeltaMovement(pull.x, 0.08, pull.z);
							HeroArts.syncVel(e);
						}
					}
				}
				HeroArts.setTransform(kirby, 1.25f + (m.tick - 50) * 0.04f, 1.25f + (m.tick - 50) * 0.04f, 1.25f, new Quaternionf().rotateY((float) Math.toRadians(-m.yaw)));
			} else if (m.tick == 63) {
				Display.ItemDisplay star = HeroArts.spawnVfx(m.lv, kp, "ha_star", 1.35f, 1.35f, 1.35f, new Quaternionf());
				if (star != null) m.vfx.add(star);
				m.lv.playSound(null, BlockPos.containing(kp), SoundEvents.BREEZE_SHOOT, SoundSource.NEUTRAL, 0.72f, 1.45f);
				HeroArts.setTransform(kirby, 1.15f, 1.15f, 1.15f, new Quaternionf().rotateY((float) Math.toRadians(-m.yaw)));
			} else if (m.vfx.size() >= 4 && !m.vfx.get(3).isRemoved()) {
				Display.ItemDisplay star = m.vfx.get(3);
				float u = (m.tick - 63) / 10.0f;
				Vec3 sp = kp.lerp(m.aim.add(0, 0.9, 0), Math.min(1.0, u));
				star.setPos(sp.x, sp.y, sp.z);
				HeroArts.setTransform(star, 1.45f, 1.45f, 1.45f, new Quaternionf().rotateY(m.tick * 0.55f).rotateZ(m.tick * 0.45f));
				if (m.tick == 72) {
					HeroArts.impactFrame(m.lv, sp, 0xFFFFEA66, new DustParticleOptions(0xFFE84C, 1.4f), new DustParticleOptions(0xFFA2D4, 1.3f), 20);
					m.lv.playSound(null, BlockPos.containing(sp), SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.NEUTRAL, 0.72f, 1.85f);
					for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, sp, 4.2)) {
						HeroArts.dealFairDamage(m.lv, m.owner, e, 10.5f, 7.0f);
						if (!HeroArts.isBoss(e)) {
							Vec3 kb = e.position().subtract(kp).multiply(1, 0, 1);
							if (kb.lengthSqr() > 0.01) kb = kb.normalize();
							e.setDeltaMovement(kb.x * 0.95, 0.42, kb.z * 0.95);
							HeroArts.syncVel(e);
						}
					}
				}
			}
		}
		return m.tick >= 76;
	}

	// ================================================================ 15. GEM OF CHAOS — Rip Apart & Rebuild Into Drops!
	private static boolean tickChaos(Move m) {
		DustParticleOptions mag = new DustParticleOptions(0xDC38FF, 1.4f);
		DustParticleOptions crim = new DustParticleOptions(0xFF2860, 1.3f);
		LivingEntity tgt = targetOf(m, 18.0);
		if (tgt != null) m.aim = tgt.position();

		if (m.tick == 1) {
			Display.ItemDisplay rift = HeroArts.spawnVfx(m.lv, m.aim.add(0, 1.1, 0), "ha_chaos_rift", 1.8f, 1.8f, 1.8f, new Quaternionf());
			if (rift != null) m.vfx.add(rift);
			for (int i = 0; i < 6; i++) {
				Display.ItemDisplay c = HeroArts.spawnVfx(m.lv, m.aim.add(0, 1.0, 0), "ha_chaos_chunk", 0.72f, 0.72f, 0.72f, new Quaternionf());
				if (c != null) m.vfx.add(c);
			}
		}
		if (m.tick <= 34 && !m.vfx.isEmpty()) {
			float u = m.tick / 34.0f;
			if (!m.vfx.get(0).isRemoved()) {
				m.vfx.get(0).setPos(m.aim.x, m.aim.y + 1.1, m.aim.z);
				HeroArts.setTransform(m.vfx.get(0), 1.8f * (1.0f - u * 0.4f), 1.8f * (1.0f - u * 0.4f), 1.8f, new Quaternionf().rotateY(m.tick * 0.25f));
			}
			for (int i = 1; i < m.vfx.size(); i++) {
				Display.ItemDisplay c = m.vfx.get(i);
				if (c == null || c.isRemoved()) continue;
				double a = u * Math.PI * 5.0 + i * (Math.PI / 3.0);
				double r = u < 0.65 ? (0.4 + u * 3.0) : (2.35 * (1.0 - (u - 0.65) / 0.35));
				Vec3 pos = m.aim.add(Math.cos(a) * r, 1.15 + Math.sin(a * 1.5) * 0.5, Math.sin(a) * r);
				c.setPos(pos.x, pos.y, pos.z);
				HeroArts.setTransform(c, 0.75f, 0.75f, 0.75f, new Quaternionf().rotateX(m.tick * 0.3f).rotateY(m.tick * 0.4f));
				if (m.tick % 2 == 0) m.lv.sendParticles(i % 2 == 0 ? mag : crim, pos.x, pos.y, pos.z, 2, 0.1, 0.1, 0.1, 0);
			}
		}
		if (m.tick == 26) {
			HeroArts.impactFrame(m.lv, m.aim.add(0, 1.1, 0), 0xFFE244FF, mag, crim, 24);
			m.lv.playSound(null, BlockPos.containing(m.aim), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.NEUTRAL, 0.72f, 0.75f);
			boolean rebuiltLoot = false;
			for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.aim, 4.2)) {
				boolean deconstruct = !HeroArts.isBoss(e) && (e.getHealth() <= 38.0f || e.getHealth() <= e.getMaxHealth() * 0.45f);
				if (deconstruct) {
					e.setInvulnerableTime(0);
					e.hurtServer(m.lv, m.lv.damageSources().playerAttack(m.owner), e.getHealth() + 30.0f);
					rebuiltLoot = true;
				} else {
					HeroArts.dealFairDamage(m.lv, m.owner, e, 16.0f, 15.0f);
				}
			}
			if (rebuiltLoot) {
				// Rebuild torn pieces into bonus drops tossed gently toward the player!
				for (int k = 0; k < 2; k++) {
					Item drop = CHAOS_DROPS[ThreadLocalRandom.current().nextInt(CHAOS_DROPS.length)];
					int cnt = drop == Items.EMERALD ? 1 : 1 + ThreadLocalRandom.current().nextInt(2);
					ItemEntity ie = new ItemEntity(m.lv, m.aim.x, m.aim.y + 1.0, m.aim.z, new ItemStack(drop, cnt));
					Vec3 toP = m.owner.position().subtract(m.aim).multiply(1, 0, 1);
					if (toP.lengthSqr() > 0.1) toP = toP.normalize().scale(0.28);
					ie.setDeltaMovement(toP.x, 0.35, toP.z);
					m.lv.addFreshEntity(ie);
				}
				m.lv.playSound(null, BlockPos.containing(m.aim), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.NEUTRAL, 0.72f, 1.45f);
			}
		}
		return m.tick >= 36;
	}

	// ================================================================ 16. THE GLITCH — Sky-Glitch Fall OR NullPointer AI-Wipe Pulse!
	private static boolean tickGlitch(Move m) {
		DustParticleOptions mag = new DustParticleOptions(0xFF2ED8, 1.4f);
		DustParticleOptions grn = new DustParticleOptions(0x3EFF7C, 1.35f);

		if (m.variant == 0) {
			// SKY-GLITCH: rubber-band glitch non-boss enemies straight into the air for fall damage!
			if (m.tick == 1) {
				for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.aim, 4.6)) {
					if (HeroArts.isBoss(e)) {
						HeroArts.dealFairDamage(m.lv, m.owner, e, 13.0f, 12.0f);
						continue;
					}
					Display.ItemDisplay cube = HeroArts.spawnVfx(m.lv, e.position().add(0, 1.0, 0), "ha_glitch_cube", 1.3f, 1.3f, 1.3f, new Quaternionf());
					if (cube != null) m.vfx.add(cube);
					// Check sky clearance up to 8.5 blocks
					double lift = 0.0;
					for (int dy = 1; dy <= 9; dy++) {
						Vec3 test = e.position().add(0, dy, 0);
						if (m.lv.noCollision(e, e.getDimensions(e.getPose()).makeBoundingBox(test))) lift = dy;
						else break;
					}
					if (lift >= 4.0) {
						e.teleportTo(e.getX(), e.getY() + lift, e.getZ());
						e.setDeltaMovement(0, 0.12, 0);
						HeroArts.syncVel(e);
					}
					HeroArts.dealFairDamage(m.lv, m.owner, e, 6.0f, 6.0f);
					HeroArts.impactFrame(m.lv, e.position().add(0, 0.8, 0), 0xFFFF38DF, mag, grn, 14);
				}
				m.lv.playSound(null, BlockPos.containing(m.aim), SoundEvents.ENDERMAN_TELEPORT, SoundSource.NEUTRAL, 0.72f, 1.55f);
			}
			for (Display.ItemDisplay c : m.vfx) {
				if (c != null && !c.isRemoved()) {
					HeroArts.setTransform(c, 1.3f, 1.3f, 1.3f, new Quaternionf().rotateX(m.tick * 0.7f).rotateY(m.tick * 0.5f));
				}
			}
			return m.tick >= 18;
		}

		// NULLPOINTER PULSE: rises up and emits expanding glitch wireframe pulse that temporarily removes non-boss AI (3s)!
		if (m.tick == 1) {
			m.caster.setNoGravity(true);
			m.movedAir = true;
			m.anchor = m.caster.position();
		}
		if (m.tick <= 14) {
			Vec3 top = m.anchor.add(0, 2.3, 0);
			m.caster.setDeltaMovement(top.subtract(m.caster.position()).scale(0.32));
			HeroArts.syncVel(m.caster);
			m.lv.sendParticles(m.tick % 2 == 0 ? mag : grn, m.caster.getX(), m.caster.getY() + 0.8, m.caster.getZ(), 5, 0.4, 0.4, 0.4, 0);
			return false;
		}
		if (m.tick == 15) {
			Display.ItemDisplay grid = HeroArts.spawnVfx(m.lv, m.anchor.add(0, 0.2, 0), "ha_glitch_grid", 1.2f, 0.5f, 1.2f, new Quaternionf());
			if (grid != null) m.vfx.add(grid);
			HeroArts.impactFrame(m.lv, m.anchor.add(0, 1.0, 0), 0xFF3EFF7C, mag, grn, 24);
			m.lv.playSound(null, BlockPos.containing(m.anchor), SoundEvents.ENDERMAN_TELEPORT, SoundSource.NEUTRAL, 0.72f, 0.65f);
			for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.anchor, 7.0)) {
				HeroArts.dealFairDamage(m.lv, m.owner, e, 11.5f, 12.0f);
				if (!HeroArts.isBoss(e)) {
					HeroArts.freezeMob(m.lv, e, 60, "ha_glitch_cube", 0.62f); // 3s AI wipe, auto-restored!
				}
			}
		}
		if (m.tick >= 16 && m.tick <= 30 && !m.vfx.isEmpty() && !m.vfx.get(0).isRemoved()) {
			float u = (m.tick - 15) / 15.0f;
			float sc = 1.2f + u * 11.5f;
			HeroArts.setTransform(m.vfx.get(0), sc, 0.45f, sc, new Quaternionf().rotateY(m.tick * 0.25f));
		}
		if (m.tick == 28) { m.caster.setNoGravity(false); m.caster.resetFallDistance(); }
		return m.tick >= 32;
	}

	// ================================================================ 17. STEVE — Sprint-Jump Crit + Non-Griefing Mini-TNT!
	private static boolean tickSteve(Move m) {
		DustParticleOptions red = new DustParticleOptions(0xFF4232, 1.35f);
		DustParticleOptions smoke = new DustParticleOptions(0xD8D8DC, 1.2f);
		if (m.tick == 10) {
			// Classic Steve sprint-jump critical strike!
			m.lv.sendParticles(ParticleTypes.CRIT, m.aim.x, m.aim.y + 1.0, m.aim.z, 18, 0.5, 0.4, 0.5, 0.14);
			m.lv.playSound(null, BlockPos.containing(m.aim), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.NEUTRAL, 0.72f, 1.05f);
			for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.aim, 3.2)) {
				HeroArts.dealFairDamage(m.lv, m.owner, e, 9.5f, 8.0f);
			}
		}
		if (m.tick == 12) {
			// Toss non-griefing mini-TNT and shield!
			if (m.lifeState != null) Life.gesture(m.caster, "block", 24, -1);
			Display.ItemDisplay tnt = HeroArts.spawnVfx(m.lv, m.caster.position().add(0, 1.2, 0), "ha_mini_tnt", 0.75f, 0.75f, 0.75f, new Quaternionf());
			if (tnt != null) { m.vfx.add(tnt); m.anchor = m.caster.position().add(0, 1.2, 0); }
			m.lv.playSound(null, m.caster.blockPosition(), SoundEvents.TNT_PRIMED, SoundSource.NEUTRAL, 0.68f, 1.25f);
		}
		if (m.tick >= 13 && m.tick <= 28 && !m.vfx.isEmpty() && !m.vfx.get(0).isRemoved()) {
			float u = Math.min(1.0f, (m.tick - 12) / 14.0f);
			Vec3 p = m.anchor.lerp(m.aim.add(0, 0.4, 0), u).add(0, Math.sin(u * Math.PI) * 1.6, 0);
			m.vfx.get(0).setPos(p.x, p.y, p.z);
			float pulse = (m.tick % 4 < 2) ? 0.92f : 0.72f;
			HeroArts.setTransform(m.vfx.get(0), pulse, pulse, pulse, new Quaternionf().rotateY(m.tick * 0.35f));
			if (m.tick == 28) {
				HeroArts.impactFrame(m.lv, m.aim.add(0, 0.8, 0), 0xFFFFB266, red, smoke, 22);
				m.lv.sendParticles(ParticleTypes.EXPLOSION, m.aim.x, m.aim.y + 0.7, m.aim.z, 2, 0.4, 0.3, 0.4, 0);
				m.lv.playSound(null, BlockPos.containing(m.aim), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.NEUTRAL, 0.62f, 1.15f);
				for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.aim, 4.4)) {
					HeroArts.dealFairDamage(m.lv, m.owner, e, 13.5f, 12.0f);
					if (!HeroArts.isBoss(e)) {
						Vec3 kb = e.position().subtract(m.aim).multiply(1, 0, 1);
						if (kb.lengthSqr() > 0.01) kb = kb.normalize();
						e.setDeltaMovement(kb.x * 0.9, 0.45, kb.z * 0.9);
						HeroArts.syncVel(e);
					}
				}
			}
		}
		return m.tick >= 32;
	}

	// ================================================================ 18. THE SHADOW — Dark Umbral Rend OR Purified Radiant Eclipse!
	private static boolean tickShadow(Move m) {
		boolean pure = m.variant == 1;
		int col = pure ? 0xFFFFF0C0 : 0xFFFF1A3E;
		DustParticleOptions d1 = new DustParticleOptions(pure ? 0xFFF2C2 : 0xFF183C, 1.4f);
		DustParticleOptions d2 = new DustParticleOptions(pure ? 0xFFFFFF : 0x16040C, 1.3f);

		if (m.tick == 1) {
			for (int i = 0; i < 5; i++) {
				double a = i * (Math.PI * 2.0 / 5.0);
				Vec3 p = m.aim.add(Math.cos(a) * 3.6, 1.1, Math.sin(a) * 3.6);
				Display.ItemDisplay d = HeroArts.spawnVfx(m.lv, p, pure ? "ha_sh_pure" : "ha_sh_dark", 1.35f, 1.35f, 1.35f, new Quaternionf().rotateY((float) -a));
				if (d != null) m.vfx.add(d);
			}
		}
		if (m.tick <= 26) {
			float u = m.tick / 26.0f;
			double r = u < 0.55 ? (3.6 - u * 1.4) : (2.83 * (1.0 - (u - 0.55) / 0.45));
			for (int i = 0; i < m.vfx.size(); i++) {
				Display.ItemDisplay d = m.vfx.get(i);
				if (d == null || d.isRemoved()) continue;
				double a = i * (Math.PI * 2.0 / 5.0) + u * Math.PI * 2.4;
				Vec3 p = m.aim.add(Math.cos(a) * r, 1.05 + Math.sin(u * Math.PI) * 0.4, Math.sin(a) * r);
				d.setPos(p.x, p.y, p.z);
				HeroArts.setTransform(d, 1.35f, 1.35f, 1.35f, new Quaternionf().rotateY((float) (-a - Math.PI * 0.5)));
				if (m.tick % 2 == 0) m.lv.sendParticles(i % 2 == 0 ? d1 : d2, p.x, p.y, p.z, 2, 0.12, 0.12, 0.12, 0);
			}
		}
		if (m.tick == 26) {
			HeroArts.impactFrame(m.lv, m.aim.add(0, 1.0, 0), col, d1, d2, 24);
			m.lv.playSound(null, BlockPos.containing(m.aim), pure ? SoundEvents.AMETHYST_BLOCK_RESONATE : SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.NEUTRAL, 0.72f, pure ? 1.45f : 0.65f);
			for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.aim, 4.4)) {
				boolean bonusTarget = pure && (e.isInvertedHealAndHarm() || e.entityTags().contains("bm.dread"));
				HeroArts.dealFairDamage(m.lv, m.owner, e, bonusTarget ? 20.0f : 16.0f, 16.0f);
				if (!pure) HeroArts.safeDebuff(e, MobEffects.WITHER, 80, 0);
			}
			if (pure) {
				m.owner.heal(3.0f);
				m.lv.sendParticles(ParticleTypes.END_ROD, m.owner.getX(), m.owner.getY() + 1.1, m.owner.getZ(), 10, 0.4, 0.5, 0.4, 0.04);
			}
		}
		return m.tick >= 32;
	}

	// ================================================================ 19. FRACTURED LIGHT — Cathedral Rose Mandala & 12 Glass Shards
	private static boolean tickFract(Move m) {
		DustParticleOptions d1 = new DustParticleOptions(0xC8F0FF, 1.35f);
		DustParticleOptions d2 = new DustParticleOptions(0xFFBCEE, 1.25f);
		if (m.tick == 1) {
			Display.ItemDisplay rose = HeroArts.spawnVfx(m.lv, m.caster.position().add(0, 1.8, 0), "ha_fl_rose", 0.3f, 0.3f, 0.3f, new Quaternionf().rotateY((float) Math.toRadians(-m.yaw)));
			if (rose != null) m.vfx.add(rose);
		}
		if (m.tick <= 18 && !m.vfx.isEmpty() && !m.vfx.get(0).isRemoved()) {
			float sc = 0.3f + (m.tick / 18.0f) * 2.7f;
			m.vfx.get(0).setPos(m.caster.getX(), m.caster.getY() + 1.85, m.caster.getZ());
			HeroArts.setTransform(m.vfx.get(0), sc, sc, 0.5f, new Quaternionf().rotateY((float) Math.toRadians(-m.yaw)).rotateZ(m.tick * 0.14f));
			if (m.tick % 4 == 0) m.lv.playSound(null, m.caster.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.55f, 1.1f + m.tick * 0.04f);
		}
		if (m.tick == 19) {
			if (!m.vfx.isEmpty()) m.vfx.get(0).discard();
			Vec3 origin = m.caster.position().add(0, 1.85, 0);
			HeroArts.impactFrame(m.lv, origin, 0xFFE6FAFF, d1, d2, 18);
			m.lv.playSound(null, BlockPos.containing(origin), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.NEUTRAL, 0.72f, 1.55f);
			for (int i = 0; i < 12; i++) {
				double a = i * (Math.PI * 2.0 / 12.0);
				Vec3 p = origin.add(Math.cos(a) * 1.4, Math.sin(a) * 1.1, Math.sin(a) * 0.5);
				Display.ItemDisplay sh = HeroArts.spawnVfx(m.lv, p, "ha_fl_shard", 0.55f, 0.55f, 1.1f, new Quaternionf());
				if (sh != null) { m.vfx.add(sh); m.pts.add(p); }
			}
		}
		if (m.tick >= 20 && m.tick <= 38) {
			LivingEntity tgt = targetOf(m, 20.0);
			Vec3 dest = tgt != null ? tgt.position().add(0, tgt.getBbHeight() * 0.5, 0) : m.aim.add(0, 0.9, 0);
			for (int i = 1; i < m.vfx.size(); i++) {
				Display.ItemDisplay sh = m.vfx.get(i);
				if (sh == null || sh.isRemoved()) continue;
				float u = Math.min(1.0f, (m.tick - 19) / 15.0f);
				Vec3 from = m.pts.get(i - 1);
				Vec3 p = from.lerp(dest, u);
				sh.setPos(p.x, p.y, p.z);
				Vec3 dir = dest.subtract(from);
				if (dir.lengthSqr() > 0.01) HeroArts.setTransform(sh, 0.55f, 0.55f, 1.1f, HeroArts.lookQuat(dir.normalize()));
				if (m.tick % 3 == 0) m.lv.sendParticles(i % 2 == 0 ? d1 : d2, p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0);
			}
			if (m.tick == 34) {
				HeroArts.impactFrame(m.lv, dest, 0xFFE6FAFF, d1, d2, 22);
				for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, dest, 4.2)) {
					HeroArts.dealFairDamage(m.lv, m.owner, e, 16.5f, 16.0f);
				}
			}
		}
		return m.tick >= 40;
	}

	// ================================================================ 20. GALAX-WEE — 3 Adorable Ringed Mini-Planets Orbit!
	private static boolean tickGalax(Move m) {
		DustParticleOptions p1 = new DustParticleOptions(0xFF9EE6, 1.3f);
		DustParticleOptions p2 = new DustParticleOptions(0x88E2FF, 1.3f);
		if (m.tick == 1) {
			for (int i = 1; i <= 3; i++) {
				Display.ItemDisplay pl = HeroArts.spawnVfx(m.lv, m.caster.position().add(0, 1.2, 0), "ha_planet_" + i, 1.05f, 1.05f, 1.05f, new Quaternionf());
				if (pl != null) m.vfx.add(pl);
			}
		}
		if (m.tick <= 38) {
			float u = m.tick / 38.0f;
			Vec3 center = m.caster.position().lerp(m.aim, Math.min(1.0, u * 1.3));
			double r = 1.2 + Math.sin(u * Math.PI) * 3.8;
			for (int i = 0; i < m.vfx.size(); i++) {
				Display.ItemDisplay pl = m.vfx.get(i);
				if (pl == null || pl.isRemoved()) continue;
				double a = u * Math.PI * 4.8 + i * (Math.PI * 2.0 / 3.0);
				Vec3 pos = center.add(Math.cos(a) * r, 1.2 + Math.sin(a * 1.5) * 0.55, Math.sin(a) * r);
				pl.setPos(pos.x, pos.y, pos.z);
				HeroArts.setTransform(pl, 1.05f, 1.05f, 1.05f, new Quaternionf().rotateY(m.tick * 0.25f).rotateZ(0.32f));
				if (m.tick % 2 == 0) m.lv.sendParticles(i % 2 == 0 ? p1 : p2, pos.x, pos.y, pos.z, 2, 0.14, 0.14, 0.14, 0);
			}
			if (m.tick == 18 || m.tick == 30) {
				m.lv.playSound(null, BlockPos.containing(center), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.65f, 1.55f);
				for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, center, r + 1.1)) {
					HeroArts.dealFairDamage(m.lv, m.owner, e, 8.5f, 8.0f);
				}
			}
			if (m.tick == 37) {
				HeroArts.impactFrame(m.lv, center.add(0, 1.1, 0), 0xFFFFB2F2, p1, p2, 22);
			}
		}
		return m.tick >= 42;
	}

	// ================================================================ 21. VIVIENNE VAULT — Golden Vault Door, Coin Fan & Lasers!
	private static boolean tickVivi(Move m) {
		DustParticleOptions gold = new DustParticleOptions(0xFFD648, 1.35f);
		DustParticleOptions las = new DustParticleOptions(0xFF3456, 1.3f);
		if (m.tick == 1) {
			double rad = Math.toRadians(m.yaw);
			Vec3 fwd = new Vec3(-Math.sin(rad), 0, Math.cos(rad));
			m.anchor = m.caster.position().add(fwd.scale(1.6)).add(0, 1.25, 0);
			Display.ItemDisplay door = HeroArts.spawnVfx(m.lv, m.anchor, "ha_vault_door", 1.75f, 1.75f, 1.75f, new Quaternionf().rotateY((float) Math.toRadians(-m.yaw)));
			if (door != null) m.vfx.add(door);
			m.lv.playSound(null, BlockPos.containing(m.anchor), SoundEvents.IRON_DOOR_OPEN, SoundSource.NEUTRAL, 0.72f, 0.75f);
		}
		if (!m.vfx.isEmpty() && !m.vfx.get(0).isRemoved()) {
			float open = m.tick <= 10 ? (m.tick / 10.0f) : m.tick <= 34 ? 1.0f : Math.max(0.0f, 1.0f - (m.tick - 34) / 8.0f);
			HeroArts.setTransform(m.vfx.get(0), 1.75f, 1.75f, 1.75f, new Quaternionf().rotateY((float) Math.toRadians(-m.yaw) + open * 1.35f));
		}
		if (m.tick == 12) {
			// Fire 8 spinning gold coins + 2 crisscrossing security lasers!
			double baseYaw = Math.toRadians(m.yaw);
			for (int i = 0; i < 8; i++) {
				double spread = (i - 3.5) * 0.14;
				Vec3 dir = new Vec3(-Math.sin(baseYaw + spread), 0.0, Math.cos(baseYaw + spread)).normalize();
				Display.ItemDisplay coin = HeroArts.spawnVfx(m.lv, m.anchor, "ha_gold_coin", 0.58f, 0.58f, 0.58f, new Quaternionf());
				if (coin != null) { m.vfx.add(coin); m.pts.add(dir); }
			}
			for (int i = -1; i <= 1; i += 2) {
				Vec3 dir = new Vec3(-Math.sin(baseYaw + i * 0.22), 0.0, Math.cos(baseYaw + i * 0.22)).normalize();
				Display.ItemDisplay beam = HeroArts.spawnVfx(m.lv, m.anchor.add(dir.scale(4.5)), "ha_vault_laser", 0.45f, 0.45f, 8.5f, HeroArts.lookQuat(dir));
				if (beam != null) m.vfx.add(beam);
			}
			m.lv.playSound(null, BlockPos.containing(m.anchor), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.NEUTRAL, 0.72f, 1.35f);
		}
		if (m.tick >= 13 && m.tick <= 32) {
			for (int i = 1; i < Math.min(m.vfx.size(), 1 + m.pts.size()); i++) {
				Display.ItemDisplay coin = m.vfx.get(i);
				if (coin == null || coin.isRemoved()) continue;
				Vec3 dir = m.pts.get(i - 1);
				Vec3 next = coin.position().add(dir.scale(0.85));
				coin.setPos(next.x, next.y, next.z);
				HeroArts.setTransform(coin, 0.6f, 0.6f, 0.6f, new Quaternionf().rotateY(m.tick * 0.8f));
				if (m.tick % 2 == 0) m.lv.sendParticles(gold, next.x, next.y, next.z, 1, 0.06, 0.06, 0.06, 0);
				for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, next, 1.6)) {
					if (!m.hitOnce.add(e.getUUID())) continue;
					HeroArts.dealFairDamage(m.lv, m.owner, e, 15.0f, 15.0f);
					HeroArts.impactFrame(m.lv, e.position().add(0, 1.0, 0), 0xFFFFD848, gold, las, 12);
				}
			}
		}
		if (m.tick == 40) {
			m.lv.playSound(null, BlockPos.containing(m.anchor), SoundEvents.IRON_DOOR_CLOSE, SoundSource.NEUTRAL, 0.72f, 0.70f);
		}
		return m.tick >= 44;
	}

	// ================================================================ 22. WORLD'S END — THE FINAL HOUR (Long-Charge Cataclysm!)
	private static boolean tickWorldsEnd(Move m) {
		int aspect = m.variant; // 1=Divine, 2=Twilight, 3=Dreadful
		String clkModel = aspect == 3 ? "ha_we_clock_drd" : aspect == 2 ? "ha_we_clock_twi" : "ha_we_clock_div";
		int col = aspect == 3 ? 0xFFFF2448 : aspect == 2 ? 0xFFC098FF : 0xFFFFE690;
		DustParticleOptions d1 = new DustParticleOptions(col & 0xFFFFFF, 1.55f);
		DustParticleOptions d2 = new DustParticleOptions(aspect == 3 ? 0x1A0610 : 0x7CE8FF, 1.4f);

		if (m.tick == 1) {
			double gy = HeroArts.groundY(m.lv, m.aim.x, m.aim.y, m.aim.z);
			m.anchor = new Vec3(m.aim.x, gy, m.aim.z);
			Display.ItemDisplay clk = HeroArts.spawnVfx(m.lv, m.anchor.add(0, 0.14, 0), clkModel, 0.6f, 0.3f, 0.6f, new Quaternionf());
			if (clk != null) m.vfx.add(clk);
		}

		// Phase 1 (ticks 1..54): Rises solemnly as gigantic 3D astronomical clock blooms & tolls 10... 11... 12!
		if (m.tick <= 54) {
			Vec3 hover = m.caster.position().multiply(1, 0, 1).add(0, m.anchor.y + 2.4, 0);
			m.caster.setDeltaMovement(hover.subtract(m.caster.position()).scale(0.18));
			HeroArts.syncVel(m.caster);
			HeroArts.lockYaw(m.caster, HeroArts.yawTo(m.caster.position(), m.anchor));

			float u = m.tick / 54.0f;
			if (!m.vfx.isEmpty() && !m.vfx.get(0).isRemoved()) {
				float sc = 0.8f + Math.min(1.0f, u * 1.4f) * 8.2f;
				HeroArts.setTransform(m.vfx.get(0), sc, 0.35f, sc, new Quaternionf().rotateY(m.tick * 0.04f));
			}

			// 3 ominous resonant clock chimes (ticks 14, 32, 50 -> 10, 11, 12!)
			if (m.tick == 14 || m.tick == 32 || m.tick == 50) {
				float pitch = m.tick == 14 ? 0.68f : m.tick == 32 ? 0.78f : 0.92f;
				m.lv.playSound(null, BlockPos.containing(m.anchor), SoundEvents.BELL_RESONATE, SoundSource.NEUTRAL, 0.80f, pitch);
				m.lv.playSound(null, BlockPos.containing(m.anchor), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.NEUTRAL, 0.65f, pitch + 0.3f);
				for (int i = 0; i < 16; i++) {
					double a = i * (Math.PI / 8.0);
					m.lv.sendParticles(i % 2 == 0 ? d1 : d2, m.anchor.x + Math.cos(a) * 5.2, m.anchor.y + 0.35, m.anchor.z + Math.sin(a) * 5.2, 2, 0.15, 0.25, 0.15, 0);
				}
				// Temporal weight slows non-boss enemies inside the clock face
				for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.anchor, 6.2)) {
					HeroArts.safeDebuff(e, MobEffects.SLOWNESS, 50, 1);
				}
			}
			return false;
		}

		// Phase 2 (tick 55): MIDNIGHT STRIKES — 5 towering 3D Pillars of Judgment slam down!
		if (m.tick == 55) {
			m.caster.setNoGravity(false);
			m.caster.resetFallDistance();
			HeroArts.impactFrame(m.lv, m.anchor.add(0, 1.5, 0), col, d1, d2, 36);
			m.lv.playSound(null, BlockPos.containing(m.anchor), SoundEvents.BEACON_POWER_SELECT, SoundSource.NEUTRAL, 0.75f, 0.75f);
			m.lv.playSound(null, BlockPos.containing(m.anchor), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.NEUTRAL, 0.55f, 1.15f);

			for (int i = 0; i < 5; i++) {
				double a = i * (Math.PI * 2.0 / 5.0);
				double r = i == 0 ? 0.0 : 3.8;
				Vec3 p = m.anchor.add(Math.cos(a) * r, 0, Math.sin(a) * r);
				String pil = (aspect == 3 || (aspect == 2 && i % 2 == 1)) ? "ha_we_pillar_drd" : "ha_we_pillar_div";
				Display.ItemDisplay beam = HeroArts.spawnVfx(m.lv, p.add(0, 4.2, 0), pil, 1.25f, 4.8f, 1.25f, new Quaternionf());
				if (beam != null) m.vfx.add(beam);
				m.lv.sendParticles(ParticleTypes.END_ROD, p.x, p.y + 1.5, p.z, 14, 0.4, 2.2, 0.4, 0.06);
			}

			for (LivingEntity e : HeroArts.hitFoes(m.owner, m.caster, m.lv, m.anchor, 6.8)) {
				HeroArts.dealFairDamage(m.lv, m.owner, e, 26.0f, 22.0f);
				if (aspect == 3) HeroArts.safeDebuff(e, MobEffects.WITHER, 100, 0);
				if (!HeroArts.isBoss(e)) {
					Vec3 out = e.position().subtract(m.anchor).multiply(1, 0, 1);
					if (out.lengthSqr() > 0.01) out = out.normalize();
					e.setDeltaMovement(out.x * 0.95, 0.62, out.z * 0.95);
					HeroArts.syncVel(e);
				}
			}
			// Divine / Twilight aspects grant a brief protective shimmer to the player
			if (aspect != 3 && m.owner.distanceTo(m.caster) <= 18.0) {
				m.owner.heal(4.0f);
				m.owner.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 120, 0, true, false, true));
			}
		}

		// Phase 3 (ticks 56..78): Pillars gracefully dissolve into starlight
		if (m.tick >= 56 && m.tick <= 78) {
			float fade = Math.max(0.02f, 1.0f - (m.tick - 56) / 22.0f);
			for (int i = 1; i < m.vfx.size(); i++) {
				Display.ItemDisplay beam = m.vfx.get(i);
				if (beam != null && !beam.isRemoved()) {
					HeroArts.setTransform(beam, 1.25f * fade, 4.8f, 1.25f * fade, new Quaternionf().rotateY(m.tick * 0.12f));
				}
			}
		}
		return m.tick >= 80;
	}
}
