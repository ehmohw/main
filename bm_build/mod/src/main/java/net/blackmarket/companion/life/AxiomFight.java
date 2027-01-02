package net.blackmarket.companion.life;

import net.blackmarket.companion.Followers;
import net.blackmarket.companion.gear.Kit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.WindCharge;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.IntFunction;

/**
 * 6.3: AXIOM FIGHTS LIKE A BEAST. The owner: "this thing should fight like a beast. Devastating blows that knock enemies very far back or uppecuts that launch them into the air pretty high. The blows push more with upgraded tiers", "some choreographed attacks which he can chain", "a cool attack where he can
 * bend down and launch up, spinning around rapidly and firing off rockets and lasers", "He can also stay on the ground and use his guns to shoot airbound enemies", "all his different attacks should be super polished and cool/choreographed".
 *   Moves: each has a pose of its own, drawn every frame by the client (Stomp: "ax_<move>"), and its blow lands on the frame it looks to. COMBOS are moves in a row, picked by who's in front of it.
 *   The Skyfire: down, up, round and round; and down again, on whoever's under it. By itself when there's enough in the air to be worth it, or yours (swap hands), riding.
 *   Ores: eleven, each with pieces of its own that fly, fall, rise and burst (Piece: a picture of an item, on a path).
 * The pack's own blows are kept off by their cooldowns (its poses can't be chained). Bosses aren't thrown about: a quarter as far.
 */
final class AxiomFight {
	private AxiomFight() {}
	static final class Mind { int hot; int since = -1000, until, next = 60, oreNext = 100, skyNext = 200, clickNext, gunsNext, seq, combo; boolean sky, rode, dread, holy; int rams, from; final Set<LivingEntity> been = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>()); String move = ""; LivingEntity at, prey; Vec3 dash; int eatNext, bigNext; boolean busy() { return Life.now < until || sky; } }

	// ================================================================ pieces
	private static final class Piece { Display.ItemDisplay d; ServerLevel lv; int t, life; IntFunction<Vec3> at; IntFunction<Float> size; Vec3 spin; Runnable end; int trail = -1; }
	private static final List<Piece> PIECES = new ArrayList<>();
	private static Piece piece(ServerLevel lv, String item, int life, IntFunction<Vec3> at, IntFunction<Float> size, Vec3 spin, int trail, Runnable end) {
		if (PIECES.size() > 160) return null; Piece q = new Piece(); q.lv = lv; q.life = life; q.at = at; q.size = size; q.spin = spin; q.trail = trail; q.end = end;
		q.d = Props.spawn(lv, at.apply(0), "teleport_duration:1,interpolation_duration:2,billboard:\"fixed\",item_display:\"none\",brightness:{sky:15,block:15},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[0.05f,0.05f,0.05f]}"); if (q.d == null) return null;
		q.d.getSlot(0).set(Props.stack(item.contains(":") ? item : "minecraft:" + item)); PIECES.add(q); return q;
	}
	/** (Axiom.run, once a tick) */
	static void pieces() {
		stuck();
		for (Piece q : List.copyOf(PIECES)) {
			if (q.d.isRemoved() || q.t++ > q.life) { q.d.discard(); PIECES.remove(q); if (q.end != null) try { q.end.run(); } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: Axiom's piece", e); } continue; }
			Vec3 v = q.at.apply(q.t); q.d.setPos(v.x, v.y, v.z); Seat.turn(q.d, new Quaternionf().rotateYXZ((float) Math.toRadians(q.spin.y * q.t), (float) Math.toRadians(q.spin.x * q.t), (float) Math.toRadians(q.spin.z * q.t)), Math.max(0.01f, q.size.apply(q.t)), 2);
			if (q.trail >= 0) q.lv.sendParticles(new DustParticleOptions(q.trail, 1.1f), v.x, v.y, v.z, 2, .08, .08, .08, 0);
		}
	}
	static void stopping() { for (var w : List.copyOf(STUCK.values())) free(w); STUCK.clear(); for (Piece q : PIECES) q.d.discard(); PIECES.clear(); }
	private static IntFunction<Vec3> line(Vec3 a, Vec3 b, int n, double bow) { return t -> { double u = Math.min(1, t / (double) n); return a.lerp(b, u).add(0, Math.sin(Math.PI * u) * bow, 0); }; }
	/** up out of the ground, there a while, and back down into it */
	private static void spike(ServerLevel lv, Vec3 at, String item, float size, int stay) { double h = size * 0.5; piece(lv, item, stay, t -> at.add(0, (t < 4 ? t / 4.0 : t > stay - 5 ? Math.max(0, (stay - t) / 5.0) : 1) * h * 1.6 - h, 0), t -> size, Vec3.ZERO, -1, null); }

	// ================================================================ hurting
	static List<LivingEntity> near(ServerPlayer p, ServerLevel lv, Vec3 c, double r) { return lv.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r), e -> Kit.hostile(e) && e.position().add(0, e.getBbHeight() * .5, 0).distanceTo(c) <= r + e.getBbWidth() * .5 && !Foes.spared(e, p)); }
	static boolean big(LivingEntity e) { return e.entityTags().contains("bm.boss") || e.getMaxHealth() > 160; }
	private static final java.util.Map<TamableAnimal, Integer> IMPACT_CD = new java.util.WeakHashMap<>();
	/** 8.0j: Tasteful impact-frame burst (2-tick micro-hitstop + radial starburst + form-themed shock ring + punchy non-jarring SFX). */
	static void heavyImpact(TamableAnimal f, ServerLevel lv, LivingEntity e, Vec3 dir, double out, double up, double kbScale) {
		if (Life.now < IMPACT_CD.getOrDefault(f, 0)) return;
		IMPACT_CD.put(f, Life.now + 7);
		Vec3 c = mid(e);
		boolean mega = Grip.mega(f), wf = AxiomFire.on(f);
		int colA = wf ? 0x30C8FF : mega ? 0xFFD75A : 0x8AD4F8;
		int colB = wf ? 0xFF7A14 : mega ? 0xD08AFF : 0xFFFFFF;
		var dustA = new DustParticleOptions(colA, mega ? 1.8f : 1.45f);
		var dustB = new DustParticleOptions(colB, mega ? 1.7f : 1.35f);
		var white = new DustParticleOptions(0xFFFFFF, 1.55f);

		// Frame 0: crisp white-hot core flash + 6 radial impact lines
		lv.sendParticles(ParticleTypes.SWEEP_ATTACK, true, true, c.x, c.y, c.z, 1, 0, 0, 0, 0);
		lv.sendParticles(ParticleTypes.END_ROD, true, true, c.x, c.y, c.z, 6, .12, .12, .12, .14);
		lv.sendParticles(ParticleTypes.CRIT, true, true, c.x, c.y, c.z, 10, .25, .25, .25, .38);
		double baseA = (Life.now * 0.7) % Math.PI;
		for (int i = 0; i < 6; i++) {
			double an = baseA + i * (Math.PI / 3.0);
			double pitch = ((i % 3) - 1) * 0.42;
			Vec3 ray = new Vec3(Math.cos(an) * Math.cos(pitch), Math.sin(pitch), Math.sin(an) * Math.cos(pitch));
			for (int s = 1; s <= 3; s++) {
				Vec3 pt = c.add(ray.scale(s * (mega ? .55 : .42)));
				lv.sendParticles(s == 1 ? white : (i % 2 == 0 ? dustA : dustB), true, true, pt.x, pt.y, pt.z, 1, .02, .02, .02, 0);
			}
		}
		// Gentle, weighty metallic thud + crisp chime (moderate volume, never loud or jarring)
		sound(f, "entity.iron_golem.attack", .62, mega ? .78 : wf ? 1.08 : .92);
		sound(f, "block.amethyst_block.chime", .55, mega ? .92 : wf ? 1.42 : 1.18);
		if (wf) sound(f, "entity.blaze.shoot", .38, 1.35);

		// Subtle 2-tick hit-stop on non-boss targets, then release knockback with a clean follow-through ring
		Vec3 kb = new Vec3(dir.x * out * kbScale, up * Math.sqrt(Math.max(.01, kbScale)), dir.z * out * kbScale);
		if (!big(e) && e.isAlive()) {
			e.setDeltaMovement(0, 0.04, 0);
			e.syncVelocity = true;
			e.needsSync = true;
		}
		Duo.later(2, () -> {
			if (e.isAlive() && !big(e)) {
				e.setDeltaMovement(kb);
				e.syncVelocity = true;
				e.needsSync = true;
			}
			double r = mega ? 2.1 : 1.55;
			for (int i = 0; i < 12; i++) {
				double an = i * (Math.PI * 2.0 / 12.0);
				Vec3 rp = c.add(Math.cos(an) * r, 0, Math.sin(an) * r);
				lv.sendParticles(i % 2 == 0 ? dustA : dustB, true, true, rp.x, rp.y, rp.z, 1, .03, .03, .03, 0);
			}
			lv.sendParticles(wf ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.ELECTRIC_SPARK, true, true, c.x, c.y, c.z, 8, .35, .3, .35, .14);
		});
	}
	private static final java.util.Map<java.util.UUID, Integer> LAST_BOSS_HIT = new java.util.HashMap<>();

	static void hit(ServerPlayer p, TamableAnimal f, ServerLevel lv, LivingEntity e, double n, Vec3 way, double out, double up) {
		if (e == null || !e.isAlive() || Foes.spared(e, p)) return;
		// 8.1d / 8.3c: Only Axiom's Holy Lightning attacks deal boosted damage vs Dread Shadows & Elite Vorn.
		// Non-holy attacks (including Wraithfire beam/rain/cracks/blitz) are strictly damped & rapid-hit throttled vs Duel bosses so Wraithfire Axiom can't melt them!
		boolean duelBoss = e.entityTags().contains(Shadows.HOST) || e.entityTags().contains(Elites.HOST);
		n = duelBoss ? AxiomFire.warmOnly(f, n) : AxiomFire.dealt(f, n);
		int tier = Axiom.tier(p);
		double dealt;
		if (duelBoss) {
			int prev = LAST_BOSS_HIT.getOrDefault(e.getUUID(), -1000);
			boolean rapid = (Life.now - prev) < 8;
			LAST_BOSS_HIT.put(e.getUUID(), Life.now);
			if (LAST_BOSS_HIT.size() > 64) LAST_BOSS_HIT.clear();
			double raw = Math.min(7.5, n * (rapid ? 0.14 : 0.28));
			dealt = Duel.filterFollowerBossDmg(lv, p, e, (float) raw);
		} else {
			dealt = n * (1 + .18 * tier) * (e instanceof net.minecraft.world.entity.monster.warden.Warden ? 1.35 : 1);
		}
		if (dealt <= 0.1) return;
		e.setInvulnerableTime(0); e.hurtServer(lv, f.damageSources().mobAttack(f), (float) dealt);
		double k = (1 + .25 * tier) * (big(e) ? .25 : 1) * (1 - Math.min(1, e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)) * .7); Vec3 d = way.multiply(1, 0, 1); d = d.lengthSqr() < 1e-4 ? new Vec3(0, 0, 0) : d.normalize();
		if (n >= 9.0 || out >= 1.1 || up >= 0.65) {
			heavyImpact(f, lv, e, d, out, up, k);
			if (big(e)) { e.setDeltaMovement(d.x * out * k, up * Math.sqrt(k), d.z * out * k); e.syncVelocity = true; e.needsSync = true; }
			return;
		}
		e.setDeltaMovement(d.x * out * k, up * Math.sqrt(k), d.z * out * k); e.syncVelocity = true; e.needsSync = true;
	}
	static int mode(ServerPlayer p) { var b = p.level().getScoreboard(); var o = b.getObjective("bm.fmode"); var i = o == null ? null : b.getPlayerScoreInfo(p, o); return i == null ? 0 : i.value(); }
	static boolean provoked(ServerPlayer p, TamableAnimal f) {
		int fm = mode(p);
		if (fm == 2) return false;
		if (fm == 0) return true;
		if (f.getTarget() != null && f.getTarget().isAlive() && !Foes.spared(f.getTarget(), p)) return true;
		if (p.getLastHurtMob() != null && p.getLastHurtMob().isAlive() && (p.tickCount - p.getLastHurtMobTimestamp()) <= 160 && !Foes.spared(p.getLastHurtMob(), p)) return true;
		if (p.getLastHurtByMob() != null && p.getLastHurtByMob().isAlive() && (p.tickCount - p.getLastHurtByMobTimestamp()) <= 160 && !Foes.spared(p.getLastHurtByMob(), p)) return true;
		return false;
	}
	/** 6.4, the owner: "Can Axiom run into and ram enemies? It'd be sick if he could!": at a sprint, head down, whatever's in the way of him isn't (Axiom.walk) */
	static void ram(ServerPlayer p, TamableAnimal f, ServerLevel lv, Axiom.At a, int run) {
		double z = k(f); Vec3 w = fw(f); boolean mega = Grip.mega(f), any = false; if (run % 4 == 0) { dust(lv, f.position(), .9 * z, 8); sound(f, "entity.iron_golem.step", .8, .55); }
		a.rammed.values().removeIf(t -> t < Life.now);
		for (LivingEntity x : near(p, lv, f.position().add(w.scale(1.5 * z)).add(0, 1, 0), 1.7 * z)) {
			if (a.rammed.containsKey(x.getUUID()) || x.position().subtract(f.position()).multiply(1, 0, 1).normalize().dot(w) < .1) continue; a.rammed.put(x.getUUID(), Life.now + 16); any = true; Vec3 side = x.position().subtract(f.position()).multiply(1, 0, 1).normalize();
			hit(p, f, lv, x, (mega ? 7 : 4.5) + Math.min(2.5, run / 24.0), w.scale(.8).add(side.scale(.5)), 1.5, .55); Vec3 at = mid(x); lv.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 14, .3, .4, .3, .5); lv.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 1, 0, 0, 0, 0);
			if (big(x)) { a.run = 0; Life.gesture(f, "stop", 0, -1); sound(f, "block.anvil.land", .9, .6); f.setDeltaMovement(w.scale(-.5).add(0, .25, 0)); f.syncVelocity = true; }                       // (that one doesn't move: he does)
		}
		if (any) { sound(f, "item.mace.smash_ground", .8, 1.1); sound(f, "entity.player.attack.knockback", 1, .7); }
	}
	private static Vec3 mid(LivingEntity e) { return e.position().add(0, e.getBbHeight() * .5, 0); }
	private static Vec3 fw(TamableAnimal f) { return Vec3.directionFromRotation(0, f.getYRot()); }
	static double k(TamableAnimal f) { return Grip.mega(f) ? 1.6 : Grip.fire(f) ? Grip.FIRED : f.entityTags().contains("bm.xjcz") ? .6 : 1; }
	static void sound(TamableAnimal f, String s, double v, double pi) { if (!f.isRemoved()) Life.at(f, String.format(java.util.Locale.ROOT, "playsound minecraft:%s neutral @a[distance=..32] ~ ~ ~ %.2f %.2f", s, v, pi)); }
	/** the ground, thrown up in a ring */
	static void dust(ServerLevel lv, Vec3 c, double r, int n) {
		BlockPos b = BlockPos.containing(c.x, c.y - .3, c.z); var s = lv.getBlockState(b); if (s.isAir()) s = lv.getBlockState(b.below()); if (s.isAir()) s = Blocks.STONE.defaultBlockState(); var o = new BlockParticleOption(ParticleTypes.BLOCK, s);
		for (int i = 0; i < n; i++) { double a = i * Math.PI * 2 / n; lv.sendParticles(o, c.x + Math.cos(a) * r, c.y + .1, c.z + Math.sin(a) * r, 1, .15, .05, .15, .3); }
	}
	/** out it goes along the ground, ring after ring */
	private static void shock(ServerLevel lv, Vec3 c, double r) { for (int i = 1; i <= (int) r; i++) { int q = i; Duo.later(i, () -> { dust(lv, c, q, 10 + q * 7); if (q % 2 == 0) for (int j = 0; j < 8; j++) lv.sendParticles(ParticleTypes.POOF, c.x + Math.cos(j * .785) * q, c.y + .2, c.z + Math.sin(j * .785) * q, 1, .1, .1, .1, .02); }); } }
	static void boomRing(ServerLevel lv, Vec3 c, double r) { shock(lv, c, r); }
	private static void beam(ServerLevel lv, Vec3 a, Vec3 b, int col) { Vec3 d = b.subtract(a); int n = (int) Math.clamp(d.length() * 2.2, 4, 90); var o = new DustParticleOptions(col, 1.25f); for (int i = 0; i <= n; i++) { Vec3 q = a.add(d.scale(i / (double) n)); lv.sendParticles(o, q.x, q.y, q.z, 1, .01, .01, .01, 0); } lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, b.x, b.y, b.z, 7, .2, .2, .2, .2); lv.sendParticles(ParticleTypes.END_ROD, a.x, a.y, a.z, 1, .05, .05, .05, .02); }
	private static Vec3 gun(TamableAnimal f, int side) { Vec3 w = fw(f); return f.position().add(w.scale(1.0 * k(f))).add(-w.z * side * .75 * k(f), 2.15 * k(f), w.x * side * .75 * k(f)); }
	static boolean flying(ServerLevel lv, LivingEntity e) { if (e.onGround() || e.isInWater() || e.isPassenger()) return false; for (int i = 1; i <= 3; i++) { BlockPos b = BlockPos.containing(e.getX(), e.getY() - i, e.getZ()); if (!lv.getBlockState(b).getCollisionShape(lv, b).isEmpty()) return false; } return true; }
	/** what it may shoot at up there: something that's after one of you, or that you've gone for, or that's only ever trouble */
	private static LivingEntity above(ServerPlayer p, TamableAnimal f, ServerLevel lv, double r) {
		int fm = mode(p);
		if (fm == 2) return null;
		LivingEntity best = null; double bd = 1e9;
		for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, f.getBoundingBox().inflate(r), e -> Kit.hostile(e) && !Foes.spared(e, p))) {
			if (!flying(lv, e)) continue;
			boolean ours = fm == 0
				? (e == f.getTarget() || e == p.getLastHurtMob() || e == p.getLastHurtByMob() || e instanceof net.minecraft.world.entity.monster.Phantom || e instanceof Mob m && (m.getTarget() == p || m.getTarget() != null && Followers.isPackFollower(m.getTarget())))
				: (e == f.getTarget() || (e == p.getLastHurtMob() && (p.tickCount - p.getLastHurtMobTimestamp()) <= 160) || (e == p.getLastHurtByMob() && (p.tickCount - p.getLastHurtByMobTimestamp()) <= 160));
			if (!ours || !f.hasLineOfSight(e)) continue; double d = e.distanceTo(f); if (d < bd) { bd = d; best = e; }
		}
		return best;
	}
	private static int up(ServerPlayer p, TamableAnimal f, ServerLevel lv, double r) { int n = 0; for (LivingEntity e : near(p, lv, f.position(), r)) if (flying(lv, e)) n += big(e) ? 3 : 1; return n; }

	// ================================================================ moves
	private static void begin(TamableAnimal f, Mind m, String move, int ticks, LivingEntity at) { m.since = Life.now; m.until = Life.now + ticks; m.move = move; m.at = at; m.dash = null; f.getNavigation().stop(); Life.gesture(f, "ax_" + move, ticks, at == null ? -1 : at.getId()); }
	private static void then(Mind m, int ticks, Runnable r) { int s = m.seq; Duo.later(ticks, () -> { if (m.seq == s) r.run(); }); }
	/** one move. @return how long it takes */
	private static int move(ServerPlayer p, TamableAnimal f, ServerLevel lv, Mind m, String mv, LivingEntity e) {
		double z = k(f); boolean on = ridden(p, f);
		switch (mv) {
			case "jabr", "jabl" -> { begin(f, m, mv, 14, e); sound(f, "block.piston.extend", .7, .7); then(m, 6, () -> { Vec3 c = f.position().add(fw(f).scale(2.6 * z)).add(0, 1, 0); boolean any = false; for (LivingEntity x : near(p, lv, c, 2.3)) { hit(p, f, lv, x, 7, fw(f), .75, .3); any = true; } lv.sendParticles(ParticleTypes.SWEEP_ATTACK, c.x, c.y, c.z, 1, 0, 0, 0, 0); lv.sendParticles(ParticleTypes.CRIT, c.x, c.y, c.z, 14, .4, .4, .4, .4); sound(f, any ? "entity.iron_golem.attack" : "entity.player.attack.sweep", 1, .6); if (any) lv.sendParticles(ParticleTypes.GUST, c.x, c.y, c.z, 1, 0, 0, 0, 0); }); return 14; }
			case "upper" -> { begin(f, m, mv, 24, e); sound(f, "block.piston.contract", .9, .5); then(m, 9, () -> { Vec3 c = f.position().add(fw(f).scale(2.2 * z)).add(0, 1.2, 0); for (LivingEntity x : near(p, lv, c, 2.7)) hit(p, f, lv, x, 11, fw(f), .28, 1.25); lv.sendParticles(ParticleTypes.GUST_EMITTER_SMALL, c.x, c.y, c.z, 1, 0, 0, 0, 0); for (int i = 0; i < 9; i++) lv.sendParticles(ParticleTypes.CRIT, c.x, c.y + i * .45, c.z, 3, .2, .1, .2, .1); sound(f, "item.mace.smash_air", 1, .7); sound(f, "entity.iron_golem.attack", 1, .5); }); return 24; }
			case "spin" -> { begin(f, m, mv, 24, e); for (int i = 6; i <= 18; i += 6) then(m, i, () -> { for (LivingEntity x : near(p, lv, f.position().add(0, .8, 0), 3.6 * z + .4)) hit(p, f, lv, x, 6, x.position().subtract(f.position()), .85, .4); for (int j = 0; j < 14; j++) lv.sendParticles(ParticleTypes.SWEEP_ATTACK, f.getX() + Math.cos(j * .45) * 3 * z, f.getY() + .9, f.getZ() + Math.sin(j * .45) * 3 * z, j % 3 == 0 ? 1 : 0, 0, 0, 0, 0); dust(lv, f.position(), 2.8 * z, 22); sound(f, "entity.player.attack.sweep", 1, .5); }); return 24; }
			case "slam" -> { begin(f, m, mv, 30, e); sound(f, "block.piston.contract", .9, .5); then(m, 6, () -> sound(f, "entity.breeze.jump", 1, .6)); then(m, 19, () -> crash(p, f, lv, 10, 5.5)); return 30; }
			case "rush" -> { begin(f, m, mv, 20, e); sound(f, "entity.ravager.roar", .5, 1.5); Vec3 d = e == null ? fw(f) : e.position().subtract(f.position()).multiply(1, 0, 1).normalize(); then(m, 5, () -> m.dash = d.scale(.95)); for (int i = 6; i <= 15; i += 3) then(m, i, () -> { for (LivingEntity x : near(p, lv, f.position().add(d.scale(1.6 * z)).add(0, 1, 0), 2.2)) hit(p, f, lv, x, 5, d, 1.25, .4); dust(lv, f.position(), 1.3, 12); sound(f, "entity.iron_golem.step", 1, .5); }); then(m, 16, () -> m.dash = null); return 20; }
			case "guns" -> { begin(f, m, mv, 40, e); sound(f, "block.iron_door.open", .8, 1.4); for (int i = 9; i < 36; i += 3) { int side = i % 6 == 0 ? 1 : -1; then(m, i, () -> { LivingEntity x = m.at != null && m.at.isAlive() ? m.at : above(p, f, lv, 36); if (x == null) return; m.at = x; Vec3 g = gun(f, side); beam(lv, g, mid(x), side > 0 ? 0x73D9FF : 0xFFDC73); hit(p, f, lv, x, flying(lv, x) ? 4 : 2, x.position().subtract(f.position()), flying(lv, x) ? .25 : .08, .02); sound(f, "entity.firework_rocket.blast", .7, 1.7); sound(f, "entity.blaze.shoot", .3, 1.9); }); } return 40; }
			// ---- 6.4: the great one's own
			case "barrage" -> { begin(f, m, mv, 44, e); sound(f, "block.iron_door.open", 1, .7); for (int i = 0; i < 9; i++) { int side = i % 2 == 0 ? 1 : -1, q = i; then(m, 10 + i * 3, () -> { List<LivingEntity> all = near(p, lv, f.position(), 30); all.removeIf(x -> !f.hasLineOfSight(x)); LivingEntity x = q % 3 == 0 && m.at != null && m.at.isAlive() || all.isEmpty() ? m.at : all.get(Rooms.rnd(all.size())); if (x == null || !x.isAlive()) return; tube(p, f, lv, side, q, x); }); } return 44; }
			// (the owner: "a devastating slam attack that can wedge enemies into the ground, suffocating them"; "a AoE quake attack ... does more damage to wedged enemies")
			case "wedge" -> { begin(f, m, mv, 38, e); sound(f, "entity.ravager.roar", .8, .7); then(m, 21, () -> { Vec3 c = f.position().add(fw(f).scale(2.8 * z)); for (LivingEntity x : near(p, lv, c.add(0, .5, 0), 3.4)) { hit(p, f, lv, x, 15, Vec3.ZERO, 0, 0); wedge(p, f, lv, x, 110 + 20 * Axiom.tier(p)); } shock(lv, c, 5); lv.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + .3, c.z, 1, 0, 0, 0, 0); sound(f, "item.mace.smash_ground_heavy", 1.8, .4); sound(f, "block.anvil.land", 1.2, .4); }); return 38; }
			case "quake" -> { begin(f, m, mv, 62, e); sound(f, "entity.warden.emerge", .8, .9); for (int i = 0; i < 4; i++) { int w = i; then(m, 14 + i * 11, () -> { Vec3 c = f.position(); double r = 4.5 + w * 2.2; for (LivingEntity x : near(p, lv, c.add(0, .5, 0), r)) { boolean in = STUCK.containsKey(x); hit(p, f, lv, x, in ? 13 : 5 + w, x.position().subtract(c), in ? 0 : .35, in ? 0 : .5); if (in) { lv.sendParticles(ParticleTypes.CRIT, x.getX(), x.getY() + x.getBbHeight(), x.getZ(), 20, .4, .3, .4, .5); lv.sendParticles(ParticleTypes.DAMAGE_INDICATOR, x.getX(), x.getY() + x.getBbHeight() + .3, x.getZ(), 6, .3, .2, .3, .1); } } shock(lv, c, r);
				for (int j = 0; j < 7 + w * 3; j++) { double an = j * Math.PI * 2 / (7 + w * 3) + w * .4; Vec3 g = c.add(Math.cos(an) * (r - 1), 0, Math.sin(an) * (r - 1)); BlockPos b = BlockPos.containing(g.x, g.y - .3, g.z); var bs = lv.getBlockState(b); if (bs.isAir()) continue; String it = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(bs.getBlock().asItem()).toString(); if (it.equals("minecraft:air")) continue; spike(lv, g, it, .9f, 12); } sound(f, "item.mace.smash_ground_heavy", 1.4, .5 + w * .06); sound(f, "entity.generic.explode", .7, .5 + w * .08); }); } return 62; }
			case "devour" -> { begin(f, m, mv, 40, e); sound(f, "entity.ravager.roar", 1, .6); Vec3[] from = { e.position() }; m.prey = e; for (int i = 8; i < 22; i++) { double u = Math.min(1, (i - 8) / 7.0); then(m, i, () -> { if (!e.isAlive()) return; Vec3 mouth = f.position().add(fw(f).scale(1.75)).add(0, 1.15 + (u >= 1 ? .5 : 0), 0); Vec3 v = from[0].lerp(mouth.add(0, -e.getBbHeight() * .35, 0), u); e.setPos(v.x, v.y, v.z); e.setDeltaMovement(Vec3.ZERO); e.needsSync = true; e.fallDistance = 0; }); }
				for (int i = 15; i < 22; i += 3) then(m, i, () -> { sound(f, "entity.generic.eat", 1.4, .5); sound(f, "entity.iron_golem.damage", .8, .6); Vec3 v = f.position().add(fw(f).scale(1.9)).add(0, 1.4, 0); lv.sendParticles(ParticleTypes.CRIT, v.x, v.y, v.z, 14, .4, .3, .4, .4); });
				then(m, 23, () -> { m.prey = null; if (!e.isAlive() || Foes.spared(e, p)) return; int xp = Math.max(5, e instanceof Mob q ? q.getExperienceReward(lv, f) : 5); Vec3 at = e.position(); e.setInvulnerableTime(0); e.hurtServer(lv, f.damageSources().mobAttack(f), 10000); if (e.isAlive()) return; int n = Axiom.ate(p, xp); p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("Devoured. Experience bottles: " + n).withColor(0xC8FF7A));
					for (int d = 1; d < 24; d += 4) Duo.later(d, () -> { for (var o : lv.getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, new AABB(at, at).inflate(3))) o.discard(); }); for (int c : new int[] { 0xC8FF7A, 0x8AE04A }) lv.sendParticles(new DustParticleOptions(c, 1.5f), f.getX(), f.getY() + 2.6, f.getZ(), 20, 1, .4, 1, 0); });
				then(m, 33, () -> { sound(f, "entity.player.burp", 1.4, .5); sound(f, "block.brewing_stand.brew", 1, 1.2); }); return 40; }
			default -> { return 1; }
		}
	}
	/** a rocket, up out of its tube and over */
	private static void tube(ServerPlayer p, TamableAnimal f, ServerLevel lv, int side, int q, LivingEntity x) { Vec3 w = fw(f), sd = new Vec3(-w.z, 0, w.x), g = f.position().add(w.scale(1.2)).add(sd.scale(side * 1.05 + (q % 3 - 1) * .28)).add(0, 3.9 + (q / 3 % 3) * .25, 0); rocket(p, f, lv, g, x); lv.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, g.x - w.x * 2, g.y, g.z - w.z * 2, 4, .2, .2, .2, .02); lv.sendParticles(ParticleTypes.FLAME, g.x, g.y, g.z, 8, .15, .15, .15, .05); sound(f, "entity.firework_rocket.launch", 1.2, .6); sound(f, "entity.generic.explode", .3, 1.6); }
	/** where you're looking: whoever it is, or what's there */
	private static Object[] look(ServerPlayer p, TamableAnimal f, ServerLevel lv, double far) {
		Vec3 e = p.getEyePosition(), d = p.getLookAngle(), to = e.add(d.scale(far)); var hit = lv.clip(new net.minecraft.world.level.ClipContext(e, to, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p)); if (hit.getType() != net.minecraft.world.phys.HitResult.Type.MISS) to = hit.getLocation(); LivingEntity best = null; double bd = e.distanceToSqr(to); Vec3 at = to;
		for (LivingEntity x : lv.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(e, to).inflate(1.2), x -> x != p && x != f && !Foes.spared(x, p) && x.getRootVehicle() != f)) { var c = x.getBoundingBox().inflate(.55).clip(e, to); if (c.isPresent() && e.distanceToSqr(c.get()) < bd) { bd = e.distanceToSqr(c.get()); best = x; at = mid(x); } } return new Object[] { best, at };
	}
	/** 6.5: a tap of the right button. The great one looses both launchers; as he usually is, one from each shoulder */
	static void volley(ServerPlayer p, TamableAnimal f, Axiom.At a) { if (Life.now < Axiom.at(f).jam) return;
		if (!(f.level() instanceof ServerLevel lv)) return; if (Life.now < a.cool) { p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("Rockets: " + (a.cool - Life.now + 19) / 20 + "s").withColor(0x8AD4F8)); return; } boolean mega = Grip.mega(f); int n = mega ? 6 : 2; a.cool = Life.now + (mega ? 50 : 40); Life.gesture(f, mega ? "ax_barrage" : "ax_guns", 12 + n * 2, -1); sound(f, "block.iron_door.open", .9, .9);
		for (int i = 0; i < n; i++) { int q = i; Duo.later(3 + i * 2, () -> { if (!f.isAlive() || f.level() != lv) return; Object[] l = look(p, f, lv, 60); Vec3 w = fw(f), sd = new Vec3(-w.z, 0, w.x); double z = k(f); Vec3 g = mega ? f.position().add(w.scale(1.2)).add(sd.scale((q % 2 == 0 ? 1 : -1) * 1.05 + (q % 3 - 1) * .28)).add(0, 3.9 + q / 2 * .25, 0) : gun(f, q % 2 == 0 ? 1 : -1); shell(p, f, lv, g, ((Vec3) l[1]).add((Rooms.rnd(11) - 5) * .09 * z, (Rooms.rnd(7) - 3) * .06, (Rooms.rnd(11) - 5) * .09 * z), (LivingEntity) l[0], mega);
			lv.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, g.x - w.x * 1.6, g.y, g.z - w.z * 1.6, 3, .2, .2, .2, .02); lv.sendParticles(ParticleTypes.FLAME, g.x, g.y, g.z, 7, .12, .12, .12, .05); sound(f, "entity.firework_rocket.launch", 1.1, .6 + q * .03); }); }
	}
	/** it goes where you were looking; if that's somebody, after them */
	private static void shell(ServerPlayer p, TamableAnimal f, ServerLevel lv, Vec3 from, Vec3 to, LivingEntity x, boolean mega) {
		if (lv.getFluidState(BlockPos.containing(from)).is(net.minecraft.tags.FluidTags.WATER)) { torpedo(p, f, lv, from, to, x, mega); return; }
		double L = from.distanceTo(to); int fly = (int) Math.clamp(L / 1.9, 3, 34); Vec3 up = new Vec3(0, Math.min(2.2, L * .07), 0); Vec3[] was = { from };
		for (int i = 1; i <= fly; i++) { double u = i / (double) fly; boolean end = i == fly; Duo.later(i, () -> { if (was[0] == null) return; Vec3 b = x != null && x.isAlive() ? mid(x) : to, at = from.lerp(b, u).add(up.scale(Math.sin(Math.PI * u))); var hit = lv.clip(new net.minecraft.world.level.ClipContext(was[0], at, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, f)); boolean wall = hit.getType() != net.minecraft.world.phys.HitResult.Type.MISS; if (wall) at = hit.getLocation(); for (int j = 0; j < 4; j++) { Vec3 m = was[0].lerp(at, j / 4.0); lv.sendParticles(ParticleTypes.FLAME, m.x, m.y, m.z, 1, .02, .02, .02, .01); lv.sendParticles(ParticleTypes.SMOKE, m.x, m.y, m.z, 1, .04, .04, .04, .01); } was[0] = at;
			if (!end && !wall) return; was[0] = null; lv.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, mega ? 2 : 1, .4, .3, .4, 0); lv.sendParticles(ParticleTypes.LAVA, at.x, at.y, at.z, 5, .3, .2, .3, 0); Shadows.run(lv, at, "playsound minecraft:entity.generic.explode neutral @a[distance=..40] ~ ~ ~ 0.8 1.3"); Vec3 c = at; for (LivingEntity e : near(p, lv, at, mega ? 3.2 : 2.4)) hit(p, f, lv, e, (mega ? 6 : 5) * (e.position().distanceTo(c) < 1.6 ? 1 : .6), e.position().subtract(c), .6, .35); }); }
	}
	private static final java.util.Map<TamableAnimal, LivingEntity> ON = new java.util.WeakHashMap<>();
	/** (Axiom.autoKey) by themselves, at whatever's up there and means it: a shot every fifth of a second, each turret in turn, and the great one a rocket now and then. Less than when you hold them down yourself, and they never get hot */
	/** 6.9, the owner: "Axiom's auto fire should prioritize air targets but also hit ground targets": with nothing up there, whoever's nearest on the ground that he can see */
	private static LivingEntity below(ServerPlayer p, TamableAnimal f, ServerLevel lv, double r) { return near(p, lv, f.position(), r).stream().filter(e -> e.isAlive() && f.hasLineOfSight(e)).min(java.util.Comparator.comparingDouble(f::distanceToSqr)).orElse(null); }
	static void auto(ServerPlayer p, TamableAnimal f, ServerLevel lv, Axiom.At a) { if (Life.now < Axiom.at(f).jam) return;
		boolean wf = AxiomFire.on(f); int pace = wf ? (AxiomFire.fury(f) ? 2 : 3) : 4;
		if (Life.now % pace != 0) return; if (Life.now % 12 == 0 || !(ON.get(f) instanceof LivingEntity o) || !o.isAlive()) { LivingEntity x = above(p, f, lv, 44); ON.put(f, x != null ? x : below(p, f, lv, 28)); } LivingEntity e = ON.get(f); if (e == null || !e.isAlive() || e.level() != lv || !f.hasLineOfSight(e)) return; if (Life.now % 36 == 0) Life.gesture(f, "ax_fire", 40, e.getId());
		int side = (Life.now / pace) % 2 == 0 ? 1 : -1; boolean mega = Grip.mega(f); Vec3 g = gun(f, side); if (mega) { Vec3 w = fw(f); g = f.position().add(w.scale(1.4)).add(-w.z * side * 1.05, 3.9, w.x * side * 1.05); }
		beam(lv, g, mid(e), wf ? (side > 0 ? 0x30C8FF : 0xFF7A14) : (side > 0 ? 0x73D9FF : 0xFFDC73));
		hit(p, f, lv, e, 2.2 * (mega ? 1.3 : wf ? 1.2 : 1), e.position().subtract(f.position()), .1, .02);
		if (wf) { e.igniteForSeconds(2); AxiomFire.addHeat(f, 1.2f); }
		sound(f, "entity.firework_rocket.blast", .4, 1.8);
		if (mega && Life.now % 80 == 0) for (int i = 0; i < 2; i++) { Vec3 w = fw(f), h = f.position().add(-w.z * (i * 2 - 1) * 1.05, 4.1, w.x * (i * 2 - 1) * 1.05); shell(p, f, lv, h, mid(e), e, true); sound(f, "entity.firework_rocket.launch", .9, .7); }
	}
	/** 6.5, the owner: "claude... he needs missiles when underwater...": slower, straighter, and the water does the rest */
	private static void torpedo(ServerPlayer p, TamableAnimal f, ServerLevel lv, Vec3 from, Vec3 to, LivingEntity x, boolean mega) {
		Vec3 w0 = to.subtract(from).normalize(); Display.ItemDisplay d = Shadows.show(lv, from, "axiom_torpedo", mega ? 1.3f : .9f, 0); Shadows.turn(d, mega ? 1.3f : .9f, Shadows.aim(w0)); Shadows.run(lv, from, "playsound bmcompanion:axiom.torpedo neutral @a[distance=..40] ~ ~ ~ 1.2 " + (mega ? ".85" : "1")); Vec3[] at = { from, w0 }; boolean[] done = { false };
		for (int i = 1; i <= 46; i++) { int q = i; Duo.later(i, () -> { if (done[0]) return; if (x != null && x.isAlive() && q > 5) { Vec3 v = mid(x).subtract(at[0]).normalize(); at[1] = at[1].lerp(v, .22).normalize(); } double sp = Math.min(1.5, .4 + q * .07); Vec3 n = at[0].add(at[1].scale(sp)); var h = lv.clip(new net.minecraft.world.level.ClipContext(at[0], n, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, f)); boolean end = q == 46 || h.getType() != net.minecraft.world.phys.HitResult.Type.MISS; if (!end) for (LivingEntity e : near(p, lv, n, 1.1)) { end = true; break; } at[0] = n; d.setPos(n.x, n.y, n.z); if (q % 3 == 0) Shadows.turn(d, mega ? 1.3f : .9f, Shadows.aim(at[1])); lv.sendParticles(ParticleTypes.BUBBLE, n.x - at[1].x, n.y - at[1].y, n.z - at[1].z, 6, .1, .1, .1, .02); lv.sendParticles(ParticleTypes.BUBBLE_POP, n.x, n.y, n.z, 2, .1, .1, .1, .02);
			if (!end) return; done[0] = true; d.discard(); lv.sendParticles(ParticleTypes.EXPLOSION, n.x, n.y, n.z, 3, .6, .5, .6, 0); lv.sendParticles(ParticleTypes.BUBBLE, n.x, n.y, n.z, 90, .9, .9, .9, .5); lv.sendParticles(ParticleTypes.BUBBLE_POP, n.x, n.y, n.z, 40, .8, .6, .8, .3); Shadows.run(lv, n, "playsound minecraft:entity.generic.explode neutral @a[distance=..48] ~ ~ ~ 1.2 0.6"); for (LivingEntity e : near(p, lv, n, mega ? 4.2 : 3.2)) hit(p, f, lv, e, (mega ? 9 : 7) * (e.position().distanceTo(n) < 2 ? 1 : .65), e.position().subtract(n), .5, .25); }); }
	}
	/** ...and held: both turrets, for as long as they'll stand it (four seconds), and then they've to cool */
	static void turrets(ServerPlayer p, TamableAnimal f, ServerLevel lv, Axiom.At a) { if (Life.now < Axiom.at(f).jam) return;
		if (a.heat < 0) { a.heat++; return; } if (a.heat >= 1000) { if (Life.now % 20 == 0) p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("Turrets cooling: " + (a.heat - 1000 + 19) / 20 + "s").withColor(0x8AD4F8)); if (--a.heat <= 1000) a.heat = 0; return; }
		int t = Life.now - a.trigAt - 7; if (t == 30) Axiom.oh(p, f, a, "guns"); if (t % 36 == 0) { Life.gesture(f, "ax_fire", 40, -1); if (t == 0) sound(f, "block.iron_door.open", 1, 1.4); } if (t < 5) return; a.heat += 1; if (a.heat >= 80) { a.heat = 1060; Life.gesture(f, "stop", 0, -1); sound(f, "block.fire.extinguish", 1, .8); Vec3 v = f.position(); lv.sendParticles(ParticleTypes.CLOUD, v.x, v.y + 2.4 * k(f), v.z, 26, 1, .4, 1, .05); return; }
		boolean wf = AxiomFire.on(f), rapid = wf && AxiomFire.fury(f);
		if (!rapid && t % 2 != 0) return; int side = (rapid ? t : t / 2) % 2 == 0 ? 1 : -1; Object[] l = look(p, f, lv, 48); Vec3 g = gun(f, side), to = (Vec3) l[1]; boolean mega = Grip.mega(f); if (mega) { Vec3 w = fw(f); g = f.position().add(w.scale(1.4)).add(-w.z * side * 1.05, 3.9, w.x * side * 1.05); }
		beam(lv, g, to.add((Rooms.rnd(9) - 4) * .03, (Rooms.rnd(9) - 4) * .03, (Rooms.rnd(9) - 4) * .03), wf ? (side > 0 ? 0x30C8FF : 0xFF7A14) : (side > 0 ? 0x73D9FF : 0xFFDC73));
		if (l[0] instanceof LivingEntity e) { hit(p, f, lv, e, (flying(lv, e) ? 2.6 : 1.7) * (mega ? 1.35 : wf ? 1.2 : 1), e.position().subtract(f.position()), .06, .01); if (wf) { e.igniteForSeconds(2); AxiomFire.addHeat(f, 1.5f); } }
		sound(f, "entity.firework_rocket.blast", .5, 1.7); sound(f, "entity.blaze.shoot", .22, 1.9);
		if (a.heat % 10 == 0) { int n = Math.min(10, a.heat / 8); p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("Turrets ").withColor(0xD8D8D8).append(net.minecraft.network.chat.Component.literal("|".repeat(n)).withColor(n > 7 ? 0xFF5A3A : 0xFFD75A)).append(net.minecraft.network.chat.Component.literal("|".repeat(10 - n)).withColor(0x505050))); }
	}
	/** low enough to be eaten: hurt, and hurt badly. Never a boss, and never whole */
	private static boolean ripe(LivingEntity e) { return !big(e) && e.getHealth() < e.getMaxHealth() * .999 && e.getHealth() <= Math.max(5, e.getMaxHealth() * .22) && e.getBbWidth() < 2.2; }

	// ---- in up to the neck
	private static final class Stuck { LivingEntity e; ServerLevel lv; TamableAnimal by; Vec3 at; double top; int till; boolean grav; }
	private static final java.util.Map<LivingEntity, Stuck> STUCK = new java.util.HashMap<>();
	private static void wedge(ServerPlayer p, TamableAnimal f, ServerLevel lv, LivingEntity e, int ticks) {
		if (big(e) || !e.isAlive() || STUCK.containsKey(e) || e.isPassenger() || e.getBbWidth() > 2.5) return; BlockPos b = BlockPos.containing(e.getX(), e.getY() - .2, e.getZ()); for (int i = 0; i < 4 && lv.getBlockState(b).getCollisionShape(lv, b).isEmpty(); i++) b = b.below(); if (lv.getBlockState(b).getCollisionShape(lv, b).isEmpty()) return;
		Stuck s = new Stuck(); s.e = e; s.lv = lv; s.by = f; s.top = b.getY() + 1; s.at = new Vec3(e.getX(), s.top - e.getBbHeight() * .82, e.getZ()); s.till = Life.now + ticks; s.grav = e.isNoGravity(); e.setNoGravity(true); STUCK.put(e, s); dust(lv, new Vec3(e.getX(), s.top, e.getZ()), .9, 26);
	}
	private static void free(Stuck s) { if (s.e.isRemoved()) return; s.e.setNoGravity(s.grav); if (s.e.isAlive()) { s.e.setPos(s.at.x, s.top + .05, s.at.z); s.e.setDeltaMovement(0, .3, 0); s.e.syncVelocity = true; } }
	private static void stuck() {
		for (Stuck s : List.copyOf(STUCK.values())) {
			if (!s.e.isAlive() || s.e.isRemoved() || Life.now > s.till || s.e.level() != s.lv) { STUCK.remove(s.e); free(s); if (s.e.isAlive() && !s.e.isRemoved()) dust(s.lv, new Vec3(s.at.x, s.top, s.at.z), .7, 14); continue; }
			s.e.setPos(s.at.x + (Life.now % 4 < 2 ? .02 : -.02), s.at.y, s.at.z); s.e.setDeltaMovement(Vec3.ZERO); s.e.needsSync = true; if (s.e instanceof Mob q) q.getNavigation().stop();
			if (Life.now % 12 == 0) { s.e.setInvulnerableTime(0); s.e.hurtServer(s.lv, s.lv.damageSources().inWall(), 2.5f); dust(s.lv, new Vec3(s.at.x, s.top, s.at.z), .5, 5); }
		}
	}
	private static void crash(ServerPlayer p, TamableAnimal f, ServerLevel lv, double n, double r) {
		Vec3 c = f.position(); for (LivingEntity x : near(p, lv, c.add(0, .5, 0), r * Math.max(.75, k(f)))) hit(p, f, lv, x, n, x.position().subtract(c), 1.3, .85); shock(lv, c, r + 1); lv.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y + .4, c.z, 3, 1, .1, 1, 0); sound(f, "item.mace.smash_ground_heavy", 1.2, .6); sound(f, "entity.generic.explode", .6, .7);
	}
	private static boolean ridden(ServerPlayer p, TamableAnimal f) { return p.getVehicle() == f; }

	private static final String[][] ONE = { { "jabr", "jabl", "upper", "guns" }, { "jabl", "jabr", "slam" }, { "upper", "jabr", "rush" }, { "jabr", "spin", "upper", "guns" } }, MANY = { { "slam", "spin", "upper" }, { "spin", "jabl", "slam" }, { "rush", "spin", "slam" } }, FAR = { { "rush", "upper", "guns" }, { "rush", "jabr", "jabl", "slam" }, { "slam", "rush" } };
	private static void combo(ServerPlayer p, TamableAnimal f, ServerLevel lv, Mind m, String[] c, LivingEntity e, int i) {
		if (i >= c.length || !f.isAlive() || m.sky) { m.next = Life.now + 28 + Rooms.rnd(30) - 6 * Axiom.tier(p); return; }
		LivingEntity x = e != null && e.isAlive() && e.distanceTo(f) < 18 ? e : near(p, lv, f.position(), 8).stream().min(java.util.Comparator.comparingDouble(f::distanceToSqr)).orElse(null); if (x == null || Foes.spared(x, p)) { m.next = Life.now + 20; return; }
		String mv = c[i]; if (Grip.mega(f) && mv.equals("guns")) mv = "barrage"; if (mv.equals("barrage") || mv.equals("quake")) { int n = move(p, f, lv, m, mv, x); LivingEntity y = x; then(m, n, () -> combo(p, f, lv, m, c, y, i + 1)); return; } if (mv.equals("guns") && !flying(lv, x) && x.distanceTo(f) < 6) mv = "slam"; if (!mv.equals("guns") && x.distanceTo(f) > 5.5 && !mv.equals("rush")) mv = flying(lv, x) ? "guns" : "rush";
		int n = move(p, f, lv, m, mv, x); LivingEntity y = x; then(m, n, () -> combo(p, f, lv, m, c, y, i + 1));
	}

	// ================================================================ each tick
	static void run(ServerPlayer p, Life.S st, ServerLevel lv, Axiom.At a) { if (Life.now < Axiom.at(st.f).jam) { AxiomPlus.mind(p, st.f, lv, a, true); return; } AxiomPlus.mind(p, st.f, lv, a, ridden(p, st.f));
		TamableAnimal f = st.f; Mind m = a.mind; boolean on = ridden(p, f);
		if (Life.now % 10 == 0) for (String o : new String[] { "bm.xkmc", "bm.xkrc", "bm.xkbc", "bm.xkgc", "bm.xkk2" }) set(lv, f, o, 40);          // (the pack's own: never)
		if (on != m.rode) { m.rode = on; if (!m.sky) { m.seq++; m.until = 0; m.dash = null; } }
		if (m.sky) { sky(p, f, lv, a, on); return; }
		if (AxiomFire.busy(f)) return; if (!on && AxiomFire.on(f) && st.lying == 0 && !f.isOrderedToSit() && !a.fly && !a.chase && !a.land && AxiomFire.mind(p, f, lv, f.getTarget() != null && !Foes.spared(f.getTarget(), p) ? f.getTarget() : null)) { m.seq++; m.until = 0; m.dash = null; return; }
		if (Life.now < m.until) {
			if (!on) { if (m.at != null && m.at.isAlive() && !m.move.equals("rush") && !m.move.equals("spin")) Axiom.turnTo(f, to(f, m.at), 26); f.getNavigation().stop(); }
			if (m.dash != null) { f.setDeltaMovement(m.dash.x, Math.min(f.getDeltaMovement().y, .1) , m.dash.z); Axiom.turnTo(f, (float) Math.toDegrees(Math.atan2(-m.dash.x, m.dash.z)), 60); f.syncVelocity = true; f.needsSync = true; }
			return;
		}
		if (on || st.lying != 0 || f.isOrderedToSit() || Trance.active(f) || a.fly || a.chase || a.land) return;
		int fm = mode(p);
		if (fm == 2) return;
		LivingEntity t = f.getTarget(); if (t != null && (!t.isAlive() || Foes.spared(t, p))) t = null; boolean mega = Grip.mega(f);
		if (mega && (fm == 0 || t != null) && Life.now > m.eatNext && Life.now % 4 == 0) { LivingEntity y = meal(p, f, lv, 5.5); if (y != null && (fm == 0 || y == t)) { m.eatNext = Life.now + 70; m.seq++; move(p, f, lv, m, "devour", y); return; } }
		if (Life.now % 5 == 0 && Life.now > m.gunsNext) {
			LivingEntity u = above(p, f, lv, 34); if (u != null) {
				if (Life.now > m.skyNext && !AxiomFire.on(f) && (up(p, f, lv, 30) >= 2 || big(u)) && lv.canSeeSky(f.blockPosition().above(3))) { launch(p, f, lv, a); return; }
				if (t == null || flying(lv, t) || Rooms.rnd(3) == 0) { m.gunsNext = Life.now + 60; move(p, f, lv, m, mega ? "barrage" : "guns", u); return; }
			}
		}
		// (the owner: "Axiom is the only follower not scared to take on a Warden": he goes and stands in its way)
		if (t == null && Life.now % 10 == 0 && mode(p) == 0) for (var w : lv.getEntitiesOfClass(net.minecraft.world.entity.monster.warden.Warden.class, f.getBoundingBox().inflate(18), w -> w.isAlive() && (w.getTarget() == p || p.getLastHurtMob() == w) && !Foes.spared(w, p))) { f.setTarget(w); t = w; break; }
		if (t == null) return;
		// ("Axiom should be able to use his turrets against faraway ground enemies, too. Just in balance": half what they do to a flier, and then they've to cool)
		if (Life.now % 5 == 0 && Life.now > m.gunsNext && t.distanceTo(f) > 8 && t.distanceTo(f) < 28 && !flying(lv, t) && f.hasLineOfSight(t)) { m.gunsNext = Life.now + 130; m.seq++; move(p, f, lv, m, "guns", t); return; }
		double d = t.distanceTo(f); List<String> known = Axiom.known(p);
		if (Life.now > m.oreNext && !known.isEmpty() && d < 11 && f.hasLineOfSight(t)) { m.oreNext = Life.now + 150 + Rooms.rnd(70); ore(p, f, lv, a, t, known.get(Rooms.rnd(known.size()))); return; }
		if (mega && Life.now > m.bigNext && Life.now >= m.next && d < 14) { m.bigNext = Life.now + 130 + Rooms.rnd(60); m.seq++; combo(p, f, lv, m, d > 6.5 ? new String[] { "barrage", "rush", "wedge", "quake" } : new String[] { "wedge", "quake", "barrage" }, t, 0); return; }
		if (Life.now < m.next || d > 11) return; int n = near(p, lv, f.position(), 5.5).size(); String[][] pick = d > 4.6 ? FAR : n >= 3 ? MANY : ONE; m.seq++; combo(p, f, lv, m, pick[m.combo++ % pick.length], t, 0);
	}
	private static LivingEntity meal(ServerPlayer p, TamableAnimal f, ServerLevel lv, double r) { return near(p, lv, f.position(), r).stream().filter(AxiomFight::ripe).min(java.util.Comparator.comparingDouble(f::distanceToSqr)).orElse(null); }
	private static float to(TamableAnimal f, LivingEntity e) { return (float) Math.toDegrees(Math.atan2(-(e.getX() - f.getX()), e.getZ() - f.getZ())); }
	private static void set(ServerLevel lv, TamableAnimal f, String o, int v) { var sb = lv.getServer().getScoreboard(); var ob = sb.getObjective(o); if (ob != null) sb.getOrCreatePlayerScore(f, ob).set(v); }

	// ================================================================ yours, riding
	private static final String[] GREAT = { "jabr", "jabl", "upper", "wedge", "quake", "spin", "barrage" };
	/** what you're looking at, near enough */
	static LivingEntity aim(ServerPlayer p, ServerLevel lv, double r) { Vec3 e = p.getEyePosition(), d = p.getLookAngle(); LivingEntity best = null; double bd = .94; for (LivingEntity x : near(p, lv, p.position(), r)) { double k = mid(x).subtract(e).normalize().dot(d); if (k > bd && p.hasLineOfSight(x)) { bd = k; best = x; } } return best; }
	private static final String[] MINE = { "jabr", "jabl", "upper", "jabr", "spin", "slam" };
	/** (mixin/RideHandsMixin) left-click: in the air, a wind charge; on the ground, the next blow of six */
	static void click(ServerPlayer p, TamableAnimal f) { if (Life.now < Axiom.at(f).jam) return;
		if (!(f.level() instanceof ServerLevel lv)) return; Axiom.At a = Axiom.at(f); Mind m = a.mind; if (Life.now < m.clickNext || m.sky) return;
		if (a.fly || a.grip != 0 || !f.onGround()) {
			if (AxiomFire.on(f)) { m.clickNext = Life.now + (AxiomFire.fury(f) ? 3 : 5); AxiomFire.lance(p, f, lv); return; }
			if (Grip.mega(f)) { LivingEntity x = aim(p, lv, 48); if (x != null) { m.clickNext = Life.now + 5; tube(p, f, lv, ++m.combo % 2 == 0 ? 1 : -1, m.combo % 9, x); return; } }
			m.clickNext = Life.now + 7 - Axiom.tier(p); Vec3 d = p.getLookAngle(), from = p.getEyePosition().add(d.scale(1.9)).add(0, -.4, 0); WindCharge w = new WindCharge(p, lv, from.x, from.y, from.z); w.setDeltaMovement(d.scale(1.7 + .25 * Axiom.tier(p))); w.setOwner(p); lv.addFreshEntity(w);
			sound(f, "entity.wind_charge.throw", 1, .7); sound(f, "block.piston.extend", .4, 1.6); lv.sendParticles(ParticleTypes.GUST, from.x, from.y, from.z, 1, 0, 0, 0, 0); return;
		}
		if (Life.now < m.until || a.charge > 0) return; LivingEntity far = aim(p, lv, 34);
		if (far != null && AxiomFire.on(f) && far.distanceTo(f) > 5.0 && far.distanceTo(f) < 23.0 && AxiomFire.blitzReady(f)) { if (AxiomFire.blitz(p, f, lv, far)) { m.clickNext = Life.now + 26; return; } }
		if (far != null && far.distanceTo(f) > 7.5 * k(f)) { if (Life.now < m.hot) { p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("Turrets cooling: " + (m.hot - Life.now + 19) / 20 + "s").withColor(0x8AD4F8)); return; } m.seq++; m.hot = Life.now + 40 + (flying(lv, far) ? 20 : 70); m.clickNext = Life.now + move(p, f, lv, m, "guns", far); return; }
		m.seq++; boolean mega = Grip.mega(f); LivingEntity y = mega && Life.now > m.eatNext ? meal(p, f, lv, 5.5) : null; if (y != null) { m.eatNext = Life.now + 50; m.clickNext = Life.now + move(p, f, lv, m, "devour", y); return; } String[] MINE = mega ? GREAT : AxiomFight.MINE; int n = move(p, f, lv, m, MINE[Life.now - m.since > 50 ? m.combo = 0 : ++m.combo % MINE.length], null); m.clickNext = Life.now + n - 2;
	}
	static void hands(ServerPlayer p, TamableAnimal f) {
		if (!(f.level() instanceof ServerLevel lv)) return; Axiom.At a = Axiom.at(f); if (AxiomFire.on(f)) { if (Life.now >= a.jam && !a.mind.sky) AxiomFire.key(p, f, lv); return; } if (a.mind.sky) return;
		if (Life.now < a.mind.skyNext) { p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("Skyfire: ready in " + (a.mind.skyNext - Life.now + 19) / 20 + "s").withColor(0x8AD4F8)); return; } launch(p, f, lv, a);
	}

	// ================================================================ the Skyfire
	private static void launch(ServerPlayer p, TamableAnimal f, ServerLevel lv, Axiom.At a) { Mind m = a.mind; m.seq++; m.dash = null; m.sky = true; m.dread = false; m.since = Life.now; m.skyNext = Life.now + 440 - 60 * Axiom.tier(p); a.charge = 0; f.getNavigation().stop(); Life.gesture(f, "ax_sky", 104, -1); sound(f, "block.beacon.activate", 1, .7); sound(f, "block.piston.contract", 1, .5); }
	private static void sky(ServerPlayer p, TamableAnimal f, ServerLevel lv, Axiom.At a, boolean on) {
		if (a.mind.holy) { AxiomPlus.stormSpinning(p, f, lv, a, on); return; }
		if (a.mind.dread) { AxiomPlus.spinning(p, f, lv, a, on); return; }
		Mind m = a.mind; int t = Life.now - m.since; f.getNavigation().stop(); f.resetFallDistance(); if (on) p.resetFallDistance(); double y; boolean flew = a.fly;
		if (t < 16) { f.setDeltaMovement(0, flew ? -.05 : f.getDeltaMovement().y, 0); lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, f.getX(), f.getY() + .4, f.getZ(), 5 + t, 1.2, .3, 1.2, .1); if (t % 4 == 0) sound(f, "block.beacon.ambient", .8, .8 + t * .06); f.syncVelocity = true; return; }
		if (t == 16) { Axiom.boom(f); shock(lv, f.position(), 4); sound(f, "entity.firework_rocket.launch", 1.4, .5); sound(f, "entity.warden.sonic_boom", .4, 1.6); }
		f.setNoGravity(true);
		if (t < 86) {
			y = t < 30 ? 1.05 - (t - 16) * .07 : Math.sin(t * .2) * .03; Vec3 side = on && t > 30 ? Mounts.push(p, .4) : Vec3.ZERO; f.setDeltaMovement(side.x, y, side.z); f.syncVelocity = true; f.needsSync = true;
			if (t > 26 && t % 3 == 0) {
				List<LivingEntity> air = new ArrayList<>(), ground = new ArrayList<>(); for (LivingEntity e : near(p, lv, f.position(), 42)) { if (!f.hasLineOfSight(e)) continue; if (flying(lv, e)) air.add(e); else if (e.distanceTo(f) < 26) ground.add(e); } List<LivingEntity> go = air.isEmpty() || !ground.isEmpty() && t % 9 == 0 ? ground : air; double turn = t * .9; Vec3 g = f.position().add(Math.cos(turn) * 1.3, 1.6, Math.sin(turn) * 1.3);
				if (go.isEmpty()) { Vec3 d = new Vec3(Math.cos(turn), .3 + .5 * Math.sin(t * .3), Math.sin(turn)); beam(lv, g, g.add(d.scale(14)), t % 2 == 0 ? 0x73D9FF : 0xFFDC73); }
				else { LivingEntity e = go.get(Rooms.rnd(go.size())); beam(lv, g, mid(e), t % 2 == 0 ? 0x73D9FF : 0xFFDC73); hit(p, f, lv, e, 5, e.position().subtract(f.position()), .35, .05); if (t % (Grip.mega(f) ? 3 : 6) == 0) rocket(p, f, lv, g, go.get(Rooms.rnd(go.size()))); }
				sound(f, "entity.blaze.shoot", .5, 1.8); if (t % 6 == 0) sound(f, "entity.firework_rocket.blast", 1, 1.4);
			}
			return;
		}
		if (on || t > 130) { m.sky = false; m.until = 0; if (on) { a.fly = true; a.flew = Life.now; a.way = Vec3.ZERO; } else a.land = true; Life.gesture(f, "stop", 0, -1); return; }       // (ridden: it's yours to fly, from there)
		f.setDeltaMovement(0, -1.7, 0); f.syncVelocity = true; f.needsSync = true; lv.sendParticles(ParticleTypes.FLAME, f.getX(), f.getY() + 2, f.getZ(), 8, .8, .5, .8, .02);
		if (f.onGround() || f.isInWater() || f.getY() < lv.getMinY()) { m.sky = false; m.until = Life.now + 14; f.setNoGravity(false); Life.gesture(f, "ax_land", 14, -1); crash(p, f, lv, 12, 6); }
	}
	private static void rocket(ServerPlayer p, TamableAnimal f, ServerLevel lv, Vec3 from, LivingEntity e) {
		Vec3[] at = { from }; int n = (int) Math.clamp(from.distanceTo(e.position()) * .8, 8, 26); Vec3 bow = new Vec3(Rooms.rnd(7) - 3, 2 + Rooms.rnd(3), Rooms.rnd(7) - 3);
		piece(lv, "firework_rocket", n, t -> { double u = Math.min(1, t / (double) n); Vec3 v = from.lerp(mid(e), u).add(bow.scale(Math.sin(Math.PI * u))); at[0] = v; if (t % 2 == 0) lv.sendParticles(ParticleTypes.SMOKE, v.x, v.y, v.z, 2, .05, .05, .05, .01); lv.sendParticles(ParticleTypes.FLAME, v.x, v.y, v.z, 1, .03, .03, .03, .01); return v; }, t -> 1.1f, new Vec3(0, 40, 0), 0xFFB04A, () -> {
			Vec3 c = at[0]; lv.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y, c.z, 1, 0, 0, 0, 0); lv.sendParticles(ParticleTypes.FIREWORK, c.x, c.y, c.z, 18, .2, .2, .2, .2); if (!f.isRemoved()) lv.playSound(null, c.x, c.y, c.z, net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE, net.minecraft.sounds.SoundSource.NEUTRAL, .8f, 1.3f);
			for (LivingEntity x : near(p, lv, c, 3)) hit(p, f, lv, x, 8, x.position().subtract(c), .7, .3); });
	}

	// ================================================================ straight down
	/** (Axiom.steer) the owner: "Nailing a hostile mob launches him back up so he can crash down once more". @return it hit something */
	static boolean bomb(ServerPlayer p, TamableAnimal f, ServerLevel lv, double drop, int chain) {
		Vec3 c = f.position(); int tier = Axiom.tier(p); double r = 4.5 + tier * .5, n = 9 + Math.min(20, drop * .6) + chain * 3; List<LivingEntity> all = near(p, lv, c.add(0, .5, 0), r); for (LivingEntity x : all) hit(p, f, lv, x, n * (x.position().distanceTo(c) < 2.4 ? 1.4 : 1), x.position().subtract(c), 1.2, .7);
		if (Grip.mega(f)) for (LivingEntity x : all) if (x.isAlive() && x.position().distanceTo(c) < 3.6) wedge(p, f, lv, x, 90);
		if (AxiomFire.on(f)) AxiomFire.meteorImpact(p, f, lv, drop);
		shock(lv, c, r + 2); lv.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y + .4, c.z, 5, 1.5, .1, 1.5, 0); lv.sendParticles(ParticleTypes.GUST_EMITTER_LARGE, c.x, c.y + .5, c.z, 1, 0, 0, 0, 0); sound(f, "item.mace.smash_ground_heavy", 1.4, .6 + chain * .08); sound(f, "entity.generic.explode", .8, .8); return !all.isEmpty();
	}
	static boolean under(ServerPlayer p, TamableAnimal f, ServerLevel lv, double y) { return !near(p, lv, new Vec3(f.getX(), y + .5, f.getZ()), 6).isEmpty(); }

	// ================================================================ the ores, each its own
	private static void ore(ServerPlayer p, TamableAnimal f, ServerLevel lv, Axiom.At a, LivingEntity e, String ore) {
		Mind m = a.mind; m.seq++; a.ore = ore; a.over = Life.now + 46; Axiom.eyes(f, ore); int c = Axiom.color(ore); sound(f, "block.beacon.power_select", .9, 1.5); Vec3 o = f.position(), up = new Vec3(0, 1, 0), fw = e.position().subtract(o).multiply(1, 0, 1).normalize(), sd = new Vec3(-fw.z, 0, fw.x);
		switch (ore) {
			case "iron" -> {                                                              // rivets, two by two out of the guns; and the last's the size of an anvil
				begin(f, m, "guns", 40, e); for (int i = 0; i < 8; i++) { int side = i % 2 == 0 ? 1 : -1, w = 9 + i * 2; then(m, w, () -> { if (!e.isAlive()) return; Vec3 g = gun(f, side); piece(lv, "iron_nugget", 5, line(g, mid(e), 5, 0), t -> .9f, new Vec3(0, 60, 0), 0xD8D8D8, () -> hit(p, f, lv, e, 1.5, fw, .15, .05)); sound(f, "block.anvil.place", .4, 1.9); lv.sendParticles(ParticleTypes.CRIT, g.x, g.y, g.z, 4, .1, .1, .1, .3); }); }
				then(m, 28, () -> { Vec3 g = o.add(0, 2.4 * k(f), 0).add(fw); piece(lv, "iron_block", 8, line(g, mid(e), 8, .8), t -> .5f + t * .09f, new Vec3(35, 0, 0), 0xE8E8E8, () -> { hit(p, f, lv, e, 8, fw, 2.4, .6); Vec3 q = mid(e); lv.sendParticles(ParticleTypes.CRIT, q.x, q.y, q.z, 40, .5, .5, .5, .6); lv.sendParticles(ParticleTypes.EXPLOSION, q.x, q.y, q.z, 1, 0, 0, 0, 0); sound(f, "block.anvil.land", 1, .6); }); sound(f, "block.piston.extend", 1, .5); });
			}
			case "copper" -> {                                                            // rods, flung up and planted round them; a spark that runs round the ring; and then the sky
				begin(f, m, "rear", 40, e); Vec3 q = e.position(); for (int i = 0; i < 5; i++) { double an = i * Math.PI * 2 / 5; Vec3 to = q.add(Math.cos(an) * 2.6, .5, Math.sin(an) * 2.6); then(m, 5 + i, () -> piece(lv, "lightning_rod", 34, t -> t < 9 ? line(o.add(up.scale(2)), to, 9, 3).apply(t) : to, t -> 1.1f, Vec3.ZERO, -1, null)); }
				for (int i = 0; i < 10; i++) { double an = i * Math.PI * 2 / 5, bn = (i + 2) * Math.PI * 2 / 5; then(m, 15 + i, () -> { beam(lv, q.add(Math.cos(an) * 2.6, 1.1, Math.sin(an) * 2.6), q.add(Math.cos(bn) * 2.6, 1.1, Math.sin(bn) * 2.6), 0xFFC08A); sound(f, "block.copper_bulb.turn_on", .8, 1.6); }); }
				then(m, 26, () -> { for (int i = 0; i < 24; i++) lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, q.x + (Rooms.rnd(5) - 2) * .12, q.y + i * .6, q.z + (Rooms.rnd(5) - 2) * .12, 4, .12, .3, .12, .1); beam(lv, q.add(0, 16, 0), q.add(0, .3, 0), 0xFFF0D8); shock(lv, q, 4); sound(f, "entity.lightning_bolt.impact", 1.4, 1); sound(f, "entity.lightning_bolt.thunder", .5, 1.4); int n = 0; for (LivingEntity x : near(p, lv, q, 5)) if (n++ < 5) { hit(p, f, lv, x, 9, x.position().subtract(q), .8, .7); x.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 3)); } });
			}
			case "gold" -> {                                                              // a hammer of it, out of nothing, over his head; and down; and it rings
				begin(f, m, "rear", 40, e); Vec3 hi = o.add(fw.scale(1.2)).add(0, 5.4 * k(f), 0), to = e.position().add(0, .6, 0); piece(lv, "gold_block", 24, t -> t < 14 ? o.add(fw).add(0, 1.8, 0).lerp(hi, Math.min(1, t / 9.0)) : t < 16 ? hi : hi.lerp(e.isAlive() ? e.position().add(0, .7, 0) : to, Math.min(1, (t - 16) / 5.0)), t -> Math.min(2.1f, t * .2f), new Vec3(0, 9, 0), 0xFFD75A, () -> {
					Vec3 q = e.isAlive() ? e.position() : to; for (LivingEntity x : near(p, lv, q, 3)) hit(p, f, lv, x, x == e ? 13 : 6, x.position().subtract(o), 1.5, .5); shock(lv, q, 4); sound(f, "block.bell.use", 1.4, .5); sound(f, "block.anvil.land", 1, .7); lv.sendParticles(new DustParticleOptions(0xFFD75A, 1.6f), q.x, q.y + .5, q.z, 60, 1.2, .5, 1.2, 0);
					for (int i = 0; i < 7; i++) { double an = i * .9; piece(lv, "gold_nugget", 14, line(q.add(0, .6, 0), q.add(Math.cos(an) * 3, .1, Math.sin(an) * 3), 14, 1.8), t -> .7f, new Vec3(0, 30, 20), -1, null); } if (Life.chance(.5)) Block.popResource(lv, e.blockPosition(), new ItemStack(Items.GOLD_NUGGET, 1 + Rooms.rnd(3))); }); sound(f, "block.bell.resonate", .8, .7);
			}
			case "redstone" -> {                                                          // wound past the stop: five blows where there'd be one
				begin(f, m, "flurry", 42, e); f.addEffect(new MobEffectInstance(MobEffects.SPEED, 200, 1, true, false)); f.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 200, 0, true, false)); sound(f, "block.respawn_anchor.charge", 1, 1.4); for (int i = 0; i < 6; i++) { int q = i; then(m, 8 + i * 5, () -> { Vec3 w = f.position().add(fw(f).scale(2.5 * k(f))).add((sd.x) * (q % 2 == 0 ? .6 : -.6), 1.1, sd.z * (q % 2 == 0 ? .6 : -.6)); for (LivingEntity x : near(p, lv, w, 2.4)) hit(p, f, lv, x, q == 5 ? 8 : 3, fw(f), q == 5 ? 2.2 : .12, q == 5 ? .6 : .12); lv.sendParticles(new DustParticleOptions(0xFF2A1A, 1.7f), w.x, w.y, w.z, 22, .5, .5, .5, 0); lv.sendParticles(ParticleTypes.CRIT, w.x, w.y, w.z, 10, .3, .3, .3, .5); sound(f, "entity.iron_golem.attack", .9, .8 + q * .12); if (q == 5) lv.sendParticles(ParticleTypes.GUST, w.x, w.y, w.z, 1, 0, 0, 0, 0); }); }
			}
			case "lapis" -> {                                                             // six stones up round them, turning, closing; and the word that shuts it
				begin(f, m, "brace", 44, e); Vec3 q = e.position(); e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 110, 6)); for (int i = 0; i < 6; i++) { double an = i * Math.PI / 3; piece(lv, "lapis_block", 34, t -> { double r = t < 22 ? 2.6 : 2.6 - (t - 22) * .19, w = an + t * .09; return q.add(Math.cos(w) * r, Math.min(1.1, t * .12) + Math.sin(t * .3 + an) * .12, Math.sin(w) * r); }, t -> t < 8 ? t * .08f : .64f, new Vec3(20, 14, 0), 0x4A6AFF, null); }
				for (int i = 0; i < 5; i++) then(m, 6 + i * 6, () -> { lv.sendParticles(ParticleTypes.ENCHANT, q.x, q.y + 1.4, q.z, 40, 1, .6, 1, 1.2); sound(f, "block.enchantment_table.use", .8, .8); }); then(m, 34, () -> { hit(p, f, lv, e, 9, Vec3.ZERO, 0, .1); e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 6)); p.giveExperiencePoints(4); lv.sendParticles(new DustParticleOptions(0x4A6AFF, 2f), q.x, q.y + 1, q.z, 70, .8, .8, .8, 0); lv.sendParticles(ParticleTypes.END_ROD, q.x, q.y + 1, q.z, 1, 0, 0, 0, 0); sound(f, "block.amethyst_block.break", 1.2, .5); });
			}
			case "emerald" -> {                                                           // a fair trade: they go out to them, and something comes home to you
				begin(f, m, "brace", 40, e); for (int i = 0; i < 6; i++) { double an = i * Math.PI / 3; int go = 14 + i * 3; piece(lv, "emerald", go + 6, t -> { Vec3 c0 = f.position().add(Math.cos(an + t * .35) * 2.4, 1.6 + Math.sin(t * .3 + an) * .3, Math.sin(an + t * .35) * 2.4); return t < go ? c0 : c0.lerp(mid(e), (t - go) / 6.0); }, t -> Math.min(1.2f, t * .12f), new Vec3(0, 24, 0), 0x3AE07A, () -> { hit(p, f, lv, e, 2, fw, .3, .12); sound(f, "block.amethyst_block.hit", 1, 1.4); Vec3 s = mid(e); piece(lv, "emerald", 14, t -> s.lerp(p.position().add(0, 1, 0), t / 14.0).add(0, Math.sin(t / 14.0 * Math.PI) * 1.5, 0), t -> .6f, new Vec3(0, 40, 0), 0x9AFFC0, () -> { p.heal(1.2f); lv.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX(), p.getY() + 1, p.getZ(), 4, .3, .4, .3, 0); }); }); } sound(f, "entity.villager.trade", .7, .6);
			}
			case "diamond" -> {                                                           // a blade as long as he is, drawn round once; and two cuts, corner to corner, through them
				begin(f, m, "spin", 24, e); piece(lv, "diamond_sword", 12, t -> f.position().add(Math.cos(t * .55) * 2.7, 1.3, Math.sin(t * .55) * 2.7), t -> Math.min(2.6f, t * .5f), new Vec3(0, -32, 0), 0x6AF0F0, null); for (int i = 0; i < 2; i++) { int q = i; then(m, 13 + i * 6, () -> { if (!e.isAlive()) return; Vec3 c0 = mid(e); double s = q == 0 ? 1 : -1; for (int j = -8; j <= 8; j++) { double u = j / 8.0; lv.sendParticles(new DustParticleOptions(q == 0 ? 0x6AF0F0 : 0xFFFFFF, 1.6f), c0.x + sd.x * u * 2.2, c0.y + u * s * 1.7, c0.z + sd.z * u * 2.2, 2, .03, .03, .03, 0); } lv.sendParticles(ParticleTypes.SWEEP_ATTACK, c0.x, c0.y, c0.z, 2, .3, .3, .3, 0); hit(p, f, lv, e, 9, fw, q == 0 ? .1 : 1.8, q == 0 ? .1 : .5); sound(f, "item.trident.hit", 1, q == 0 ? 1.4 : 1); sound(f, "block.amethyst_cluster.break", 1, 1.6); }); }
			}
			case "amethyst" -> {                                                          // he brings them down, and it grows out of the ground, ring after ring
				begin(f, m, "rear", 40, e); then(m, 22, () -> { Vec3 q = f.position(); crash(p, f, lv, 4, 3.5); for (int g = 0; g < 3; g++) { int w = g; Duo.later(2 + g * 5, () -> { int n = 7 + w * 5; double r = 2.4 + w * 1.7; for (int i = 0; i < n; i++) { double an = i * Math.PI * 2 / n + w * .3; spike(lv, q.add(Math.cos(an) * r, 0, Math.sin(an) * r), "amethyst_cluster", 1.1f + w * .35f, 24); } for (LivingEntity x : near(p, lv, q, r + 1)) if (x.position().distanceTo(q) > r - 1.4) { hit(p, f, lv, x, 5, x.position().subtract(q), .3, .8); x.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 1)); } sound(f, "block.amethyst_block.resonate", 1.4, .6 + w * .25); sound(f, "block.amethyst_cluster.place", 1.2, .7 + w * .2); }); } });
			}
			case "quartz" -> {                                                            // a road of it, up out of the ground, all the way to them, hot from where it's been
				begin(f, m, "rear", 40, e); then(m, 21, () -> { Vec3 q = f.position().add(fw.scale(1.6)); int n = (int) Math.clamp(q.distanceTo(e.position()) + 3, 5, 12); for (int i = 0; i < n; i++) { int w = i; Duo.later(i, () -> { Vec3 s = q.add(fw.scale(w)).add(sd.scale((w % 3 - 1) * .5)); spike(lv, s, w % 2 == 0 ? "quartz_pillar" : "quartz_bricks", .75f + (w % 3) * .2f, 22); lv.sendParticles(ParticleTypes.FLAME, s.x, s.y + .4, s.z, 7, .3, .3, .3, .03); sound(f, "block.nether_bricks.break", .8, .7 + w * .04); for (LivingEntity x : near(p, lv, s.add(0, .6, 0), 1.3)) { hit(p, f, lv, x, 7, fw, .25, .85); x.igniteForSeconds(5); } }); } sound(f, "item.mace.smash_ground", 1, .7); });
			}
			case "coal" -> {                                                              // the furnace door, open: from one side to the other; and the coal goes in last
				begin(f, m, "breath", 44, e); for (int i = 0; i < 12; i++) { int w = i; then(m, 8 + i * 2, () -> { double an = Math.toRadians(-42 + w * 7.6); Vec3 d = new Vec3(fw.x * Math.cos(an) - fw.z * Math.sin(an), 0, fw.x * Math.sin(an) + fw.z * Math.cos(an)), s = f.position().add(0, 1.0 * k(f), 0).add(d.scale(1.4 * k(f))); for (int j = 0; j < 9; j++) lv.sendParticles(j % 3 == 0 ? ParticleTypes.LAVA : ParticleTypes.FLAME, s.x + d.x * j * .75, s.y - j * .04, s.z + d.z * j * .75, 3, .1 + j * .05, .1 + j * .05, .1 + j * .05, .02); for (LivingEntity x : near(p, lv, f.position().add(0, 1, 0), 7.5)) if (x.position().subtract(f.position()).multiply(1, 0, 1).normalize().dot(d) > .9) { hit(p, f, lv, x, 3, d, .3, .08); x.igniteForSeconds(6); } if (w % 2 == 0) sound(f, "entity.blaze.shoot", .8, .5); }); }
				then(m, 34, () -> { Vec3 g = f.position().add(0, 1.4, 0).add(fw.scale(1.4)); piece(lv, "coal_block", 9, line(g, mid(e), 9, 1), t -> .4f + t * .06f, new Vec3(30, 20, 0), 0xFF6A1A, () -> { Vec3 q = mid(e); lv.sendParticles(ParticleTypes.EXPLOSION, q.x, q.y, q.z, 2, .3, .3, .3, 0); lv.sendParticles(ParticleTypes.LAVA, q.x, q.y, q.z, 24, .5, .3, .5, 0); for (LivingEntity x : near(p, lv, q, 3.2)) { hit(p, f, lv, x, 7, x.position().subtract(o), 1.4, .6); x.igniteForSeconds(6); } sound(f, "entity.generic.explode", 1, .9); }); });
			}
			default -> {                                                                  // netherite. The light goes; so does he; there's a ring on the ground; and then there he is
				begin(f, m, "meteor", 52, e); for (LivingEntity x : near(p, lv, e.position(), 7)) x.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 3)); sound(f, "entity.warden.sonic_charge", 1.2, .7); sound(f, "block.respawn_anchor.deplete", 1, .5); then(m, 9, () -> { Axiom.boom(f); shock(lv, f.position(), 3); }); Vec3[] q = { e.position() };
				for (int i = 14; i < 38; i += 3) { int w = i; then(m, i, () -> { if (e.isAlive() && w < 30) q[0] = e.position(); double r = 5.2 - (w - 14) * .12; for (int j = 0; j < 26; j++) lv.sendParticles(new DustParticleOptions(j % 2 == 0 ? 0x3A2A3A : 0xB07AE0, 1.6f), q[0].x + Math.cos(j * .2417) * r, q[0].y + .15, q[0].z + Math.sin(j * .2417) * r, 1, 0, .02, 0, 0); sound(f, "entity.warden.heartbeat", 1.2, .8 + w * .02); }); }
				then(m, 33, () -> { BlockPos b = BlockPos.containing(q[0]); for (int i = 0; i < 4 && lv.getBlockState(b.below()).getCollisionShape(lv, b.below()).isEmpty(); i++) b = b.below(); if (lv.noCollision(f, f.getDimensions(f.getPose()).makeBoundingBox(Vec3.atBottomCenterOf(b)))) f.teleportTo(b.getX() + .5, b.getY(), b.getZ() + .5); });
				then(m, 40, () -> { Vec3 s = f.position(); for (LivingEntity x : near(p, lv, s.add(0, .5, 0), 6)) hit(p, f, lv, x, x.position().distanceTo(s) < 2.6 ? 24 : 13, x.position().subtract(s), 2.1, 1); shock(lv, s, 8); lv.sendParticles(ParticleTypes.EXPLOSION_EMITTER, s.x, s.y + .5, s.z, 1, 0, 0, 0, 0); lv.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, s.x, s.y + .3, s.z, 70, 2.4, .2, 2.4, .08); for (int i = 0; i < 9; i++) { double an = i * .698; spike(lv, s.add(Math.cos(an) * 2.8, 0, Math.sin(an) * 2.8), i % 3 == 0 ? "netherite_block" : "ancient_debris", .9f + (i % 2) * .4f, 34); } sound(f, "entity.generic.explode", 1.6, .5); sound(f, "item.mace.smash_ground_heavy", 1.6, .5); sound(f, "block.netherite_block.break", 1.4, .5); });
			}
		}
	}
}
