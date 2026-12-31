package net.blackmarket.companion.life;

import com.mojang.math.Transformation;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.blackmarket.companion.mixin.DisplayAccess;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * 8.0: THE WRAITHFIRE ENGINE. Axiom, with a Wraithfire Heart in him as well as his own (axiom4_art: qw_). It's that or Mega, never the two (the owner: "I like the separate form idea").
 *   THE LASER (F, riding; by himself when there's call for it). The owner: "Give him a mega blue/orange gradient laser in this form. *and i mean big. like, i'ma firin' my lazer big.* and he can spin around rapidly and fire it, too. Or, he can launch it straight up and let fire rain down apocalyptically. Or fire it straight down to have the ground crack and pulse with bluish orange flames."
 *     Where you're looking is where it goes; F again while it's going, and he spins; look up at the sky, or down at your feet, for the other two.
 *   HEAT, from every blow he lands and every one he takes. Full, and he chooses ("Let him choose whether to heal or hit harder (depending on how weak current followers are)"): somebody's badly hurt, and it's let out as a ring of soulfire that mends all of you; else he keeps it, and hits half as hard again for ten seconds, and the laser's ready at the end of it.
 *   THE VORN chill him (Axiom.jam: their limpet): it all goes out. THE DREAD feed him (Shadows.snuff): it's more than he can hold, and he stalls. Nothing in the world's burned or broken by any of it.
 */
final class AxiomFire {
	private AxiomFire() {}
	private enum Way { AHEAD, SPIN, UP, DOWN }
	private static final class St { float heat; int fury, next, from = -1, till, told = -100, blitzNext, blitzEnd; Way way; Vec3 aim, end; double turn; final List<Display.ItemDisplay> beam = new ArrayList<>(); LivingEntity at; }
	private static final class Wake { ServerLevel lv; ServerPlayer p; TamableAnimal f; Vec3 at; int till; }
	private static final List<Wake> WAKES = new ArrayList<>();
	private static final Map<TamableAnimal, St> ALL = new WeakHashMap<>();
	private static final int WIND = 26, LASTS = 64, AGAIN = 440;
	static void init() { net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DAMAGE.register((e, src, base, took, blocked) -> { if (took > 0 && e instanceof TamableAnimal f && ALL.containsKey(f) && on(f)) warm(f, took * .9f); }); }
	static void stopping() { for (St s : ALL.values()) out(s); ALL.clear(); WAKES.clear(); WAKE_CD.clear(); }
	private static St of(TamableAnimal f) { return ALL.computeIfAbsent(f, k -> new St()); }
	static boolean on(TamableAnimal f) { return Axiom.blazing(f); }
	static boolean fury(TamableAnimal f) { St s = ALL.get(f); return s != null && Life.now < s.fury; }
	static void addHeat(TamableAnimal f, float n) { if (on(f)) warm(f, n); }
	static boolean busy(TamableAnimal f) { St s = ALL.get(f); return s != null && (s.from >= 0 || Life.now < s.blitzEnd); }
	private static void out(St s) { for (Display d : s.beam) d.discard(); s.beam.clear(); }
	private static void warm(TamableAnimal f, float n) { St s = of(f); if (Life.now >= s.fury && s.from < 0) s.heat = Math.min(100, s.heat + n); }
	/** (AxiomFight.hit) what a blow of his comes to */
	static double dealt(TamableAnimal f, double n) { if (!on(f)) return n; warm(f, (float) Math.min(6, n * .28)); return n * (Life.now < of(f).fury ? 1.5 : 1.12); }
	/** (AxiomFight.hit) builds Wraithfire heat without amplifying damage (used for non-holy hits vs Dread Shadows & Elite Vorn). */
	static double warmOnly(TamableAnimal f, double n) { if (on(f)) warm(f, (float) Math.min(6, n * .28)); return n; }
	/** (Axiom.jam) cold: it's all gone out */
	static void chill(TamableAnimal f) { St s = ALL.get(f); if (s == null || !on(f)) return; stop(f, s); s.heat = 0; s.fury = 0; s.next = Math.max(s.next, Life.now + 160); if (f.level() instanceof ServerLevel lv) lv.sendParticles(ParticleTypes.CLOUD, f.getX(), f.getY() + 1.6, f.getZ(), 40, 1, .8, 1, .05); AxiomFight.sound(f, "block.fire.extinguish", 1.6, .6); say(f, "Axiom's been frozen over. His fire's out!", 0x8AE0FF); }
	/** (Shadows.snuff) they pour the dark in: it's too much, and he stalls */
	static void feed(TamableAnimal f) { St s = of(f); stop(f, s); s.heat = 0; s.fury = 0; Axiom.jam(f, 70, 90); if (f.level() instanceof ServerLevel lv) { lv.sendParticles(ParticleTypes.SQUID_INK, f.getX(), f.getY() + 1.8, f.getZ(), 50, .9, .8, .9, .1); lv.sendParticles(ParticleTypes.LAVA, f.getX(), f.getY() + 1.8, f.getZ(), 24, .6, .5, .6, 0); } say(f, "It's overfed his furnace! Axiom's stalled!", 0xFF5A70); }
	private static void say(TamableAnimal f, String t, int col) { if (f.getOwner() instanceof ServerPlayer p) p.sendOverlayMessage(Component.literal(t).withColor(col)); }
	private static void stop(TamableAnimal f, St s) { s.from = -1; out(s); Life.gesture(f, "stop", 0, -1); }

	// ================================================================ the laser
	/** (AxiomFight.hands) F, riding him */
	static void key(ServerPlayer p, TamableAnimal f, ServerLevel lv) {
		St s = of(f); if (s.from >= 0) { if (s.way == Way.AHEAD && Life.now - s.from > 4) { s.way = Way.SPIN; Vec3 d = p.getLookAngle(); s.turn = Math.atan2(d.z, d.x); s.till += 20; Life.gesture(f, "ax_spin", 24, -1); AxiomFight.sound(f, "entity.breeze.wind_burst", 1.4, .6); } return; }
		if (Life.now < s.next) { say(f, "Laser: ready in " + (s.next - Life.now + 19) / 20 + "s", 0x8AD4F8); return; } start(f, lv, s, p.getXRot() < -52 ? Way.UP : p.getXRot() > 52 ? Way.DOWN : Way.AHEAD, null); s.aim = p.getLookAngle();
		if (s.way == Way.AHEAD) say(f, "IT GOES WHERE YOU LOOK. F AGAIN TO SPIN.", 0xFFB04A);
	}
	/** (AxiomFight.run) by himself. @return he's at it */
	static boolean mind(ServerPlayer p, TamableAnimal f, ServerLevel lv, LivingEntity t) {
		St s = of(f); if (s.from >= 0 || Life.now < s.blitzEnd) return true; if (t == null || !t.isAlive() || Life.now % 5 != 0 || Axiom.jammed(f)) return false;
		// 8.0j: Afterburner Blitz — autonomous high-speed 3-chain dash slash when laser is cooling or enemies are mid-range/grouped
		if (Life.now >= s.blitzNext && (Life.now < s.next || t.distanceTo(f) > 5.5)) {
			List<LivingEntity> near = AxiomFight.near(p, lv, f.position(), 22);
			if (!near.isEmpty() && (near.size() >= 2 || t.distanceTo(f) > 6.5)) {
				if (blitz(p, f, lv, t)) return true;
			}
		}
		if (Life.now < s.next) return false; List<LivingEntity> all = AxiomFight.near(p, lv, f.position(), 26); if (all.size() < 3 && !AxiomFight.big(t)) return false;
		int close = 0, fly = 0; for (LivingEntity e : all) { if (e.distanceTo(f) < 9) close++; if (AxiomFight.flying(lv, e)) fly++; } boolean sky = lv.canSeeSky(f.blockPosition().above(4));
		Way w = close >= 5 ? Rooms.rnd(2) == 0 ? Way.SPIN : Way.DOWN : close >= 3 && f.onGround() ? Way.DOWN : all.size() >= 6 && sky && fly < all.size() / 2 ? Way.UP : Way.AHEAD; if (w == Way.AHEAD && (t.distanceTo(f) > 40 || !f.hasLineOfSight(t))) return false;
		start(f, lv, s, w, t); s.turn = Math.toRadians(f.getYRot() + 90); if (Life.STATES.get(f) instanceof Life.S st) Life.sayText(st, List.of("FIRING. PLEASE STAND BEHIND ME.", "BOTH HEARTS SAY YES.", "THIS IS THE BIG ONE.").get(Rooms.rnd(3)), Chatter.Kind.URGENT); return true;
	}
	private static void start(TamableAnimal f, ServerLevel lv, St s, Way w, LivingEntity t) {
		s.from = Life.now; s.way = w; s.at = t; s.till = Life.now + WIND + (w == Way.UP ? 34 : w == Way.DOWN ? 26 : LASTS); s.next = Life.now + AGAIN + s.till - Life.now; s.end = null; f.getNavigation().stop(); Life.gesture(f, w == Way.UP ? "ax_rear" : w == Way.SPIN ? "ax_spin" : "ax_brace", w == Way.SPIN ? 24 : s.till - Life.now, -1);
		AxiomFight.sound(f, "entity.warden.sonic_charge", 2, .6); AxiomFight.sound(f, "block.beacon.activate", 1.6, .5); AxiomFight.sound(f, "block.respawn_anchor.charge", 1.4, .6);
	}
	private static Vec3 mouth(TamableAnimal f) { double k = AxiomFight.k(f); return f.position().add(Vec3.directionFromRotation(0, f.getYRot()).scale(1.5 * k)).add(0, 1.9 * k, 0); }
	/** (Glue.beforeSend is no use to it: its own displays, moved here) every tick */
	static void tick() {
		tickWakes();
		for (var en : List.copyOf(ALL.entrySet())) {
			TamableAnimal f = en.getKey(); St s = en.getValue(); if (f == null) continue; if (f.isRemoved() || !f.isAlive() || !(f.level() instanceof ServerLevel lv) || !(f.getOwner() instanceof ServerPlayer p) || !on(f)) { out(s); s.from = -1; if (f.isRemoved() || !f.isAlive()) ALL.remove(f); continue; }
			try { heat(p, f, lv, s); if (s.from >= 0) fire(p, f, lv, s); } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: Axiom's fire", e); stop(f, s); }
		}
	}
	private static final Map<LivingEntity, Integer> WAKE_CD = new WeakHashMap<>();
	private static void tickWakes() {
		if (WAKES.isEmpty()) return;
		var it = WAKES.iterator();
		while (it.hasNext()) {
			Wake w = it.next();
			if (Life.now > w.till || w.f.isRemoved() || !w.f.isAlive() || w.p.isRemoved()) { it.remove(); continue; }
			if (Life.now % 4 == 0) {
				boolean blue = (Life.now / 4) % 2 == 0;
				w.lv.sendParticles(blue ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME, w.at.x, w.at.y + .15, w.at.z, 2, .45, .1, .45, .01);
				for (LivingEntity e : AxiomFight.near(w.p, w.lv, w.at, 1.9)) {
					if (Life.now < WAKE_CD.getOrDefault(e, 0)) continue;
					WAKE_CD.put(e, Life.now + 12);
					AxiomFight.hit(w.p, w.f, w.lv, e, 2.5, e.position().subtract(w.at), .25, .08);
					e.igniteForSeconds(2);
				}
			}
		}
	}
	private static void heat(ServerPlayer p, TamableAnimal f, ServerLevel lv, St s) {
		double k = AxiomFight.k(f); boolean mad = Life.now < s.fury; if (Life.now % (mad ? 1 : 4) == 0) lv.sendParticles(Life.now % 8 < 4 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME, f.getX(), f.getY() + 1.5 * k, f.getZ(), mad ? 5 : 2, .8 * k, .7 * k, .8 * k, .01);
		double hspd2 = f.getDeltaMovement().horizontalDistanceSqr();
		if (f.onGround() && Life.now % 3 == 0 && hspd2 > .002) lv.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, f.getX(), f.getY() + .1, f.getZ(), 3, .8 * k, .02, .8 * k, 0);
		// 8.0j: Plasma Wake / Jet Drift — high-speed sprint or low flight leaves scorching slipstream + grants allies Speed II
		if (Life.now % 4 == 0 && hspd2 > .045 && WAKES.size() < 48) {
			boolean lowAir = !f.onGround() && !lv.getBlockState(f.blockPosition().below(5)).isAir();
			if (f.onGround() || lowAir) {
				Wake wk = new Wake(); wk.lv = lv; wk.p = p; wk.f = f; wk.at = f.position(); wk.till = Life.now + 34; WAKES.add(wk);
				lv.sendParticles(Life.now % 8 == 0 ? PLASMA_BLUE : PLASMA_ORANGE, f.getX(), f.getY() + .35, f.getZ(), 2, .4, .1, .4, 0);
				if (Life.now % 16 == 0) {
					if (p.distanceTo(f) < 6.5) p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SPEED, 60, 1, true, false));
					for (Life.S o : Life.crew(p)) if (o.f != f && o.f.isAlive() && o.f.level() == lv && o.f.distanceTo(f) < 6.5) o.f.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SPEED, 60, 1, true, false));
				}
			}
		}
		if (s.fury > 0 && Life.now == s.fury) { s.fury = 0; s.next = Math.min(s.next, Life.now); say(f, "Axiom's cooled off. The laser's ready.", 0xFFB04A); AxiomFight.sound(f, "block.fire.extinguish", 1, .8); }
		if (p.getVehicle() == f && Life.now % 20 == 0 && s.from < 0 && !mad && s.heat > 15 && Life.now - s.told > 60) { int n = (int) (s.heat / 10); p.sendOverlayMessage(Component.literal("Heat ").withColor(0xD8D8D8).append(Component.literal("|".repeat(n)).withColor(n > 7 ? 0xFF6A14 : 0x4AB4FF)).append(Component.literal("|".repeat(10 - n)).withColor(0x505050))); }
		if (s.heat < 100 || s.from >= 0) return; s.heat = 0; s.told = Life.now; List<LivingEntity> us = new ArrayList<>(); if (p.distanceTo(f) < 24) us.add(p); us.add(f); for (Life.S o : Life.crew(p)) if (o.f != f && o.f.isAlive() && o.f.level() == lv && o.f.distanceTo(f) < 24) us.add(o.f);
		boolean weak = false; for (LivingEntity u : us) if (u.getHealth() < u.getMaxHealth() * .5f) weak = true;
		if (!weak) { s.fury = Life.now + 200; say(f, "Axiom's holding the heat in: he hits half as hard again for 10 seconds.", 0xFF8A24); AxiomFight.sound(f, "entity.ravager.roar", 1.2, .6); AxiomFight.sound(f, "item.firecharge.use", 1.4, .5); lv.sendParticles(ParticleTypes.LAVA, f.getX(), f.getY() + 2 * k, f.getZ(), 30, 1, .6, 1, 0); return; }
		say(f, "Axiom lets the heat out: everybody's mended.", 0x8AF0FF); AxiomFight.sound(f, "block.beacon.power_select", 1.6, .8); AxiomFight.sound(f, "block.fire.extinguish", 1.4, .6); Vec3 c = f.position(); for (int i = 1; i <= 10; i++) { int q = i; Duo.later(i, () -> { for (int j = 0; j < 10 + q * 5; j++) { double a = j * Math.PI * 2 / (10 + q * 5); lv.sendParticles(j % 2 == 0 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME, c.x + Math.cos(a) * q, c.y + .3, c.z + Math.sin(a) * q, 1, 0, .1, 0, .01); } }); }
		for (LivingEntity u : us) { u.heal(u.getMaxHealth() * .35f); lv.sendParticles(ParticleTypes.HEART, u.getX(), u.getY() + u.getBbHeight() + .3, u.getZ(), 5, .4, .2, .4, 0); } for (LivingEntity e : AxiomFight.near(p, lv, c, 9)) AxiomFight.hit(p, f, lv, e, 9, e.position().subtract(c), 1.1, .5);
	}
	private static final DustParticleOptions PLASMA_BLUE = new DustParticleOptions(0x30C8FF, 1.9f);
	private static final DustParticleOptions PLASMA_ORANGE = new DustParticleOptions(0xFF7A14, 1.9f);
	private static final DustParticleOptions PLASMA_WHITE = new DustParticleOptions(0xE8FAFF, 1.5f);

	private static void fire(ServerPlayer p, TamableAnimal f, ServerLevel lv, St s) {
		int t = Life.now - s.from; boolean on = p.getVehicle() == f; if (!on) { f.getNavigation().stop(); f.setDeltaMovement(0, Math.min(0, f.getDeltaMovement().y), 0); } if (Life.now >= s.till) { if (s.way == Way.UP) rain(p, f, lv, s.at != null && s.at.isAlive() ? s.at.position() : f.position()); stop(f, s); AxiomFight.sound(f, "block.fire.extinguish", 1.6, .5); lv.sendParticles(ParticleTypes.LARGE_SMOKE, f.getX(), f.getY() + 2, f.getZ(), 30, .8, .6, .8, .03); return; }
		Vec3 want; switch (s.way) { case UP -> want = new Vec3(.001, 1, .001); case DOWN -> want = new Vec3(.001, -1, .001); case SPIN -> { if (t > WIND) s.turn += .34; want = new Vec3(Math.cos(s.turn), -.06, Math.sin(s.turn)); if (t % 22 == 0) Life.gesture(f, "ax_spin", 24, -1); } default -> { if (on) want = p.getLookAngle(); else { if (s.at == null || !s.at.isAlive()) s.at = AxiomFight.near(p, lv, f.position(), 34).stream().filter(f::hasLineOfSight).min(java.util.Comparator.comparingDouble(f::distanceToSqr)).orElse(null); want = s.at == null ? s.aim == null ? Vec3.directionFromRotation(0, f.getYRot()) : s.aim : s.at.position().add(0, s.at.getBbHeight() * .5, 0).subtract(mouth(f)).normalize(); } } }
		s.aim = s.way != Way.AHEAD || s.aim == null ? want : s.aim.lerp(want, on ? .5 : .2).normalize(); if (!on && s.way == Way.AHEAD) Axiom.turnTo(f, (float) Math.toDegrees(Math.atan2(-s.aim.x, s.aim.z)), 14);
		if (on && s.way == Way.AHEAD) Axiom.turnTo(f, p.getYRot(), 16);
		double k = AxiomFight.k(f); Vec3 a = s.way == Way.AHEAD ? mouth(f) : f.position().add(0, (s.way == Way.UP ? 3 : 1.4) * k, 0).add(s.way == Way.SPIN ? s.aim.scale(1.6 * k) : Vec3.ZERO);
		if (t < WIND) {
			// (8.0e: dramatic imploding twin-plasma charge vortex + tightening concentric rings)
			double frac = 1.0 - t / (double) WIND;
			double ringR = 3.8 * frac + 0.35;
			for (int i = 0; i < 10; i++) {
				double q = (t * 0.42) + i * (Math.PI * 2.0 / 10.0);
				Vec3 v = a.add(Math.cos(q) * ringR, Math.sin(q * 2.0) * ringR * 0.45, Math.sin(q) * ringR);
				Vec3 pull = a.subtract(v).scale(0.22);
				lv.sendParticles(i % 2 == 0 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME, true, true, v.x, v.y, v.z, 0, pull.x, pull.y, pull.z, 1.0);
				if (i % 2 == 0) lv.sendParticles(i % 4 == 0 ? PLASMA_BLUE : PLASMA_ORANGE, true, true, v.x, v.y, v.z, 1, 0.05, 0.05, 0.05, 0.0);
			}
			if (t > WIND - 10) lv.sendParticles(ParticleTypes.END_ROD, true, true, a.x, a.y, a.z, 4, 0.25, 0.25, 0.25, 0.08);
			if (t % 6 == 0) AxiomFight.sound(f, "block.beacon.ambient", 1.6, .6 + t * .05);
			return;
		}
		if (t == WIND) {
			out(s);
			// 2 counter-rotating layers per beam + 1 muzzle flare orb (4 layers + 1 muzzle when spinning)
			int count = s.way == Way.SPIN ? 5 : 3;
			for (int i = 0; i < count; i++) {
				Display.ItemDisplay d = Shadows.show(lv, a, "axf_laser", .01f, 0);
				((DisplayAccess) d).bm$setBrightness(new net.minecraft.util.Brightness(15, 15));
				s.beam.add(d);
			}
			AxiomFight.sound(f, "entity.warden.sonic_boom", 2.4, .7);
			AxiomFight.sound(f, "entity.generic.explode", 1.6, .6);
			AxiomFight.sound(f, "entity.ender_dragon.growl", .8, .5);
			lv.sendParticles(ParticleTypes.SONIC_BOOM, true, true, a.x, a.y, a.z, 1, 0, 0, 0, 0);
			lv.sendParticles(ParticleTypes.END_ROD, true, true, a.x, a.y, a.z, 36, 0.4, 0.4, 0.4, 0.28);
			if (s.way == Way.DOWN) cracks(p, f, lv);
		}
		// Muzzle flare orb
		if (s.beam.size() >= 3) {
			Display.ItemDisplay muz = s.beam.get(s.beam.size() - 1);
			float mw = (float) (2.6 * k * (1.0 + 0.14 * Math.sin(Life.now * 2.1)));
			muz.setPos(a.x, a.y, a.z);
			DisplayAccess mx = (DisplayAccess) muz;
			mx.bm$setGlide(1);
			mx.bm$setTransformation(new Transformation(new Vector3f(), new Quaternionf().rotateY(Life.now * 0.45f).rotateX(Life.now * 0.35f), new Vector3f(mw, mw, mw), new Quaternionf()));
			mx.bm$setInterpolation(1);
			mx.bm$setInterpolationDelay(0);
		}
		beam(p, f, lv, s, s.beam.get(0), s.beam.get(1), a, s.aim, t);
		if (s.way == Way.SPIN && s.beam.size() >= 4) {
			beam(p, f, lv, s, s.beam.get(2), s.beam.get(3), f.position().add(0, 1.4 * k, 0).subtract(s.aim.multiply(1, 0, 1).scale(1.6 * k)), s.aim.multiply(-1, 1, -1), t);
		}
		if (t % 4 == 0) { AxiomFight.sound(f, "entity.blaze.shoot", 1.2, .5); AxiomFight.sound(f, "block.beacon.ambient", 1.6, 2); }
	}
	private static void beam(ServerPlayer p, TamableAnimal f, ServerLevel lv, St s, Display.ItemDisplay core, Display.ItemDisplay outer, Vec3 a, Vec3 way, int t) {
		double far = s.way == Way.SPIN ? 24 : s.way == Way.UP ? 56 : 48; Vec3 b = a.add(way.scale(far)); var hit = lv.clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, f)); boolean wall = hit.getType() != HitResult.Type.MISS; if (wall) b = hit.getLocation(); double len = Math.max(.5, a.distanceTo(b)); int left = s.till - Life.now;
		float env = Math.min(1, (t - WIND + 1) / 4f) * Math.min(1, left / 6f);
		float w = (s.way == Way.SPIN ? 2.2f : 3.6f) * (float) AxiomFight.k(f) * env * (1 + .10f * (float) Math.sin(Life.now * 1.9));
		Vector3f mid = way.toVector3f().mul((float) len / 2);

		// Inner white-hot core spinning fast
		core.setPos(a.x, a.y, a.z);
		Quaternionf qCore = new Quaternionf().rotationTo(new Vector3f(0, 0, -1), way.toVector3f()).rotateZ(Life.now * .62f);
		DisplayAccess cx = (DisplayAccess) core; cx.bm$setGlide(1); cx.bm$setTransformation(new Transformation(mid, qCore, new Vector3f(w * 0.58f, w * 0.58f, (float) len), new Quaternionf())); cx.bm$setInterpolation(1); cx.bm$setInterpolationDelay(0);

		// Outer blazing plasma sheath spinning opposite direction
		outer.setPos(a.x, a.y, a.z);
		Quaternionf qOut = new Quaternionf().rotationTo(new Vector3f(0, 0, -1), way.toVector3f()).rotateZ(-Life.now * .28f);
		float wo = w * (1.22f + 0.08f * (float) Math.sin(Life.now * 2.7));
		DisplayAccess ox = (DisplayAccess) outer; ox.bm$setGlide(1); ox.bm$setTransformation(new Transformation(mid, qOut, new Vector3f(wo, wo, (float) len), new Quaternionf())); ox.bm$setInterpolation(1); ox.bm$setInterpolationDelay(0);

		// Orthonormal basis perpendicular to beam for twin helical plasma ribbons & barrel shockwave rings
		Vec3 upRef = Math.abs(way.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
		Vec3 right = way.cross(upRef).normalize();
		Vec3 up = right.cross(way).normalize();

		// Twin counter-wound helical ribbons (blue + orange) running down the entire beam
		double rHelix = w * 0.42;
		int steps = Math.min(22, Math.max(8, (int) (len / 2.2)));
		for (int i = 0; i < steps; i++) {
			double u = (i + (Life.now % 2) * 0.5) / steps;
			Vec3 pt = a.lerp(b, u);
			double ang = u * len * 0.75 - Life.now * 0.85;
			Vec3 off1 = right.scale(Math.cos(ang) * rHelix).add(up.scale(Math.sin(ang) * rHelix));
			Vec3 off2 = off1.scale(-1.0);
			lv.sendParticles(u < 0.5 ? PLASMA_BLUE : PLASMA_ORANGE, true, true, pt.x + off1.x, pt.y + off1.y, pt.z + off1.z, 1, 0.04, 0.04, 0.04, 0.0);
			lv.sendParticles(u < 0.5 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME, true, true, pt.x + off2.x, pt.y + off2.y, pt.z + off2.z, 1, 0.05, 0.05, 0.05, 0.02);
		}
		// Expanding plasma shockwave ring near the muzzle every 3 ticks
		if (t % 3 == 0) {
			double ringDist = Math.min(len * 0.5, 2.2 + ((t - WIND) % 9) * 1.4);
			Vec3 rc = a.add(way.scale(ringDist));
			double rr = w * 0.62;
			for (int j = 0; j < 10; j++) {
				double ang = j * Math.PI * 2.0 / 10.0;
				Vec3 rp = rc.add(right.scale(Math.cos(ang) * rr)).add(up.scale(Math.sin(ang) * rr));
				lv.sendParticles(j % 2 == 0 ? PLASMA_WHITE : PLASMA_BLUE, true, true, rp.x, rp.y, rp.z, 1, 0, 0, 0, 0);
			}
		}
		// Fiery impact scorch & meltdown flare
		if (wall) {
			lv.sendParticles(ParticleTypes.LAVA, true, true, b.x, b.y, b.z, 6, .6, .4, .6, 0.08);
			lv.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, true, true, b.x, b.y, b.z, 6, .7, .5, .7, 0.08);
			lv.sendParticles(ParticleTypes.FLAME, true, true, b.x, b.y, b.z, 6, .7, .5, .7, 0.08);
			if (t % 2 == 0) {
				lv.sendParticles(ParticleTypes.EXPLOSION, true, true, b.x, b.y, b.z, 1, .6, .4, .6, 0);
				lv.sendParticles(ParticleTypes.END_ROD, true, true, b.x, b.y, b.z, 5, .5, .5, .5, 0.16);
			}
		}
		if (t % 3 != 0) return; Vec3 e0 = b; double r = 1.1 + w * .45; for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, new AABB(a, b).inflate(r + 1), e -> net.blackmarket.companion.gear.Kit.hostile(e) && !Foes.spared(e, p))) { if (e.getBoundingBox().inflate(r).clip(a, e0).isEmpty() && !e.getBoundingBox().inflate(r).contains(a)) continue; AxiomFight.hit(p, f, lv, e, s.way == Way.SPIN ? 5 : s.way == Way.DOWN ? 4 : 8.5, way, .25, .08); e.igniteForSeconds(4); }
	}
	/** what went up comes down: five seconds of it, on whoever's under it, and all about */
	private static void rain(ServerPlayer p, TamableAnimal f, ServerLevel lv, Vec3 c) {
		Shadows.run(lv, c, "playsound minecraft:entity.generic.explode neutral @a[distance=..64] ~ ~ ~ 2 0.5"); for (int i = 0; i < 46; i++) { int q = i; Duo.later(14 + i * 2 + Rooms.rnd(2), () -> {
			if (p.isRemoved() || f.isRemoved()) return; List<LivingEntity> all = AxiomFight.near(p, lv, c, 20); Vec3 g; if (!all.isEmpty() && q % 3 != 0) g = all.get(Rooms.rnd(all.size())).position(); else { double a = Rooms.rnd(628) / 100.0, r = 3 + Rooms.rnd(160) / 10.0; g = c.add(Math.cos(a) * r, 0, Math.sin(a) * r); int y = lv.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(g.x), (int) Math.floor(g.z)); g = new Vec3(g.x, y, g.z); }
			boolean blue = q % 2 == 0; Vec3 to = g, from = g.add(-5, 26, 3); Display.ItemDisplay d = Shadows.show(lv, from, "axf_laser", .01f, 0); ((DisplayAccess) d).bm$setBrightness(new net.minecraft.util.Brightness(15, 15)); Vec3 v = to.subtract(from).normalize(); DisplayAccess x = (DisplayAccess) d; x.bm$setGlide(1); x.bm$setTransformation(new Transformation(new Vector3f(), new Quaternionf().rotationTo(new Vector3f(0, 0, -1), v.toVector3f()), new Vector3f(.6f, .6f, 3.4f), new Quaternionf()));
			for (int k = 1; k <= 11; k++) { int n = k; Duo.later(k, () -> { Vec3 at = from.lerp(to, n / 11.0); d.setPos(at.x, at.y, at.z); lv.sendParticles(blue ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME, true, true, at.x, at.y, at.z, 4, .2, .3, .2, .02); if (n < 11) return; d.discard(); lv.sendParticles(ParticleTypes.EXPLOSION, true, true, at.x, at.y + .4, at.z, 2, .5, .2, .5, 0); lv.sendParticles(blue ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME, at.x, at.y + .2, at.z, 22, .7, .15, .7, .09); Shadows.run(lv, at, "playsound minecraft:entity.generic.explode neutral @a[distance=..40] ~ ~ ~ 0.7 " + (blue ? "1.2" : "0.8")); for (LivingEntity e : AxiomFight.near(p, lv, at, 2.8)) { AxiomFight.hit(p, f, lv, e, 10, e.position().subtract(at), .5, .35); e.igniteForSeconds(4); } }); }
		}); }
	}
	/** the ground, split eight ways from under him, and the fire going round in it for five seconds */
	private static void cracks(ServerPlayer p, TamableAnimal f, ServerLevel lv) {
		Vec3 c = f.position(); for (int i = 0; i < 16; i++) { if (lv.getBlockState(net.minecraft.core.BlockPos.containing(c.x, c.y - .1, c.z)).isAir()) c = c.add(0, -1, 0); else break; } Vec3 o = new Vec3(c.x, Math.floor(c.y + .01), c.z); List<Display.ItemDisplay> all = new ArrayList<>(); List<Vec3> at = new ArrayList<>(); List<Quaternionf> turn = new ArrayList<>();
		for (int i = 0; i < 8; i++) { double a = i * Math.PI / 4 + .2, y = o.y; for (int k = 0; k < 5; k++) { a += (Rooms.rnd(40) - 20) / 60.0; double r = 1.3 + k * 2.5; Vec3 v = new Vec3(o.x + Math.cos(a) * r, y + 1.2, o.z + Math.sin(a) * r); int n = 0; while (n++ < 5 && lv.getBlockState(net.minecraft.core.BlockPos.containing(v.x, v.y - .05, v.z)).getCollisionShape(lv, net.minecraft.core.BlockPos.containing(v.x, v.y - .05, v.z)).isEmpty()) v = v.add(0, -1, 0); if (n > 5) break; y = Math.floor(v.y - .05) + 1; at.add(new Vec3(v.x, y + .04 + i * .004, v.z)); turn.add(new Quaternionf().rotationY((float) (-a - Math.PI / 2))); } }
		for (int i = 0; i < at.size(); i++) { int q = i; Duo.later(1 + i % 5 * 3, () -> { Display.ItemDisplay d = Shadows.show(lv, at.get(q), "axf_crack", .01f, 0); ((DisplayAccess) d).bm$setBrightness(new net.minecraft.util.Brightness(15, 15)); all.add(d); for (int k = 0; k < 11; k++) { int n = k; Duo.later(1 + k * 9, () -> { if (d.isRemoved()) return; float w = n == 10 ? .02f : n % 2 == 0 ? 2.1f : 3f; OwnShadow.put(d, new Transformation(new Vector3f(), turn.get(q), new Vector3f(w, 1, 2.9f), new Quaternionf())); ((DisplayAccess) d).bm$setInterpolation(8); Vec3 v = at.get(q); if (n < 10) lv.sendParticles((q + n) % 2 == 0 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME, v.x, v.y + .2, v.z, 5, .6, .1, .6, .05); }); } Duo.later(112, d::discard); }); }
		for (int k = 0; k < 10; k++) { int n = k; Duo.later(8 + k * 10, () -> { if (p.isRemoved() || f.isRemoved()) return; Shadows.run(lv, o, "playsound minecraft:block.fire.ambient neutral @a[distance=..32] ~ ~ ~ 2 0.5"); if (n % 2 == 0) Shadows.run(lv, o, "playsound minecraft:entity.warden.heartbeat neutral @a[distance=..32] ~ ~ ~ 2 0.6"); double r = Math.min(12.5, 4 + n * 2.2); for (LivingEntity e : AxiomFight.near(p, lv, o, r)) if (e.getY() < o.y + 1.6) { AxiomFight.hit(p, f, lv, e, 6, e.position().subtract(o), .15, n % 2 == 0 ? .3 : 0); e.igniteForSeconds(3); } }); }
	}

	// ================================================================ 8.0j: speed-built Wraithfire attacks
	/** Afterburner Blitz — 3 rapid zig-zag dashes through nearby hostiles, leaving a delayed-detonation plasma ribbon. */
	static boolean blitzReady(TamableAnimal f) { St s = ALL.get(f); return s == null || (Life.now >= s.blitzNext && s.from < 0 && Life.now >= s.blitzEnd); }
	static boolean blitzKey(ServerPlayer p, TamableAnimal f, ServerLevel lv) {
		if (!on(f) || Axiom.jammed(f)) return false;
		St s = of(f);
		if (s.from >= 0 || Life.now < s.blitzEnd) return false;
		if (Life.now < s.blitzNext) { say(f, "Afterburner Blitz: ready in " + (s.blitzNext - Life.now + 19) / 20 + "s", 0x5AD0FF); return false; }
		LivingEntity aim = AxiomFight.aim(p, lv, 26);
		if (aim != null) return blitz(p, f, lv, aim);
		List<LivingEntity> near = AxiomFight.near(p, lv, f.position(), 18);
		if (!near.isEmpty()) return blitz(p, f, lv, near.get(0));
		// No target nearby: perform a crisp forward Afterburner Dash burst!
		s.blitzNext = Life.now + (fury(f) ? 50 : 80); s.blitzEnd = Life.now + 10;
		Vec3 fw = Vec3.directionFromRotation(0, p.getYRot());
		Vec3 start = f.position();
		f.setDeltaMovement(fw.x * 2.1, .28, fw.z * 2.1); f.syncVelocity = true; f.needsSync = true;
		Life.gesture(f, "ax_rush", 14, -1);
		AxiomFight.sound(f, "entity.breeze.wind_burst", 1.4, .8);
		AxiomFight.sound(f, "entity.blaze.shoot", 1.1, 1.3);
		for (int i = 0; i <= 10; i++) {
			Vec3 q = start.add(fw.scale(i * .7)).add(0, .9, 0);
			lv.sendParticles(i % 2 == 0 ? PLASMA_BLUE : PLASMA_ORANGE, true, true, q.x, q.y, q.z, 2, .15, .15, .15, 0);
		}
		return true;
	}
	static boolean blitz(ServerPlayer p, TamableAnimal f, ServerLevel lv, LivingEntity first) {
		if (!on(f) || Axiom.jammed(f)) return false;
		St s = of(f);
		if (s.from >= 0 || Life.now < s.blitzNext || Life.now < s.blitzEnd) return false;
		int tier = Axiom.tier(p);
		boolean mad = fury(f);
		s.blitzNext = Life.now + (mad ? 90 : 140);
		s.blitzEnd = Life.now + 26;
		f.getNavigation().stop();
		Life.gesture(f, "ax_rush", 26, first != null ? first.getId() : -1);
		AxiomFight.sound(f, "entity.breeze.wind_burst", 1.4, .7);
		AxiomFight.sound(f, "item.firecharge.use", 1.2, 1.2);
		Set<LivingEntity> hitSet = new HashSet<>();
		LivingEntity[] cur = { first };
		for (int step = 0; step < 3; step++) {
			int idx = step;
			Duo.later(2 + step * 7, () -> {
				if (f.isRemoved() || !f.isAlive() || p.isRemoved() || f.level() != lv) return;
				LivingEntity tgt = cur[0];
				if (tgt == null || !tgt.isAlive() || hitSet.contains(tgt) && idx > 0) {
					tgt = AxiomFight.near(p, lv, f.position(), 22).stream()
						.filter(e -> e.isAlive() && !hitSet.contains(e))
						.min(java.util.Comparator.comparingDouble(f::distanceToSqr))
						.orElse(first != null && first.isAlive() ? first : null);
				}
				if (tgt == null || !tgt.isAlive()) return;
				hitSet.add(tgt);
				cur[0] = null;
				Vec3 from = f.position();
				Vec3 to = tgt.position();
				Vec3 dir = to.subtract(from).multiply(1, 0, 1);
				double dist = Math.max(.5, dir.length());
				Vec3 norm = dir.scale(1.0 / dist);
				Axiom.turnTo(f, (float) Math.toDegrees(Math.atan2(-norm.x, norm.z)), 180);
				// Zip cleanly through / beside target (only when space is clear)
				Vec3 land = to.add(norm.scale(1.8));
				if (lv.noCollision(f, f.getDimensions(f.getPose()).makeBoundingBox(land))) {
					f.setPos(land.x, land.y, land.z);
				} else if (lv.noCollision(f, f.getDimensions(f.getPose()).makeBoundingBox(to))) {
					f.setPos(to.x, to.y, to.z);
				}
				f.setDeltaMovement(norm.x * 1.15, .15, norm.z * 1.15); f.syncVelocity = true; f.needsSync = true;
				Vec3 end = f.position();
				// Draw blazing cyan-to-orange ribbon + deal slash damage
				int pts = Math.min(18, Math.max(6, (int) (from.distanceTo(end) * 2)));
				List<Vec3> ribbon = new ArrayList<>();
				for (int j = 0; j <= pts; j++) {
					double u = j / (double) pts;
					Vec3 pt = from.lerp(end, u).add(0, 1.0, 0);
					ribbon.add(pt);
					lv.sendParticles(u < .5 ? PLASMA_BLUE : PLASMA_ORANGE, true, true, pt.x, pt.y, pt.z, 2, .12, .12, .12, 0);
					lv.sendParticles(idx % 2 == 0 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME, pt.x, pt.y, pt.z, 1, .1, .1, .1, .02);
				}
				AxiomFight.hit(p, f, lv, tgt, 10 + 2.5 * tier, norm, .9, .35);
				tgt.igniteForSeconds(4);
				warm(f, 8f);
				lv.sendParticles(ParticleTypes.SWEEP_ATTACK, tgt.getX(), tgt.getY() + tgt.getBbHeight() * .5, tgt.getZ(), 2, .3, .3, .3, 0);
				AxiomFight.sound(f, "entity.player.attack.sweep", 1.3, 1.3 + idx * .15);
				AxiomFight.sound(f, "entity.blaze.shoot", .9, 1.4 + idx * .1);
				// Delayed plasma-ribbon detonation 0.5s later (each target hit at most once per ribbon)
				Duo.later(10, () -> {
					if (p.isRemoved() || f.isRemoved()) return;
					Set<LivingEntity> ribbonHit = new HashSet<>();
					for (int j = 0; j < ribbon.size(); j += 2) {
						Vec3 q = ribbon.get(j);
						lv.sendParticles(j % 4 == 0 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME, q.x, q.y, q.z, 8, .35, .2, .35, .06);
						if (j % 4 == 0) lv.sendParticles(ParticleTypes.EXPLOSION, q.x, q.y, q.z, 1, .2, .2, .2, 0);
						for (LivingEntity e : AxiomFight.near(p, lv, q, 2.3)) {
							if (!ribbonHit.add(e)) continue;
							AxiomFight.hit(p, f, lv, e, 5 + tier, e.position().subtract(q), .4, .28);
							e.igniteForSeconds(3);
						}
					}
					if (!ribbon.isEmpty()) Shadows.run(lv, ribbon.get(ribbon.size() / 2), "playsound minecraft:entity.generic.explode neutral @a[distance=..32] ~ ~ ~ 0.6 1.5");
				});
			});
		}
		return true;
	}

	/** Meteor Dive — cross-shaped soul-fire & magma fissure on Wraithfire leap/dive impact. */
	static void meteorImpact(ServerPlayer p, TamableAnimal f, ServerLevel lv, double drop) {
		Vec3 c = f.position();
		int tier = Axiom.tier(p);
		double baseAng = Math.toRadians(f.getYRot());
		lv.sendParticles(ParticleTypes.SONIC_BOOM, true, true, c.x, c.y + .6, c.z, 1, 0, 0, 0, 0);
		lv.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, true, true, c.x, c.y + .3, c.z, 40, 1.4, .2, 1.4, .12);
		lv.sendParticles(ParticleTypes.FLAME, true, true, c.x, c.y + .3, c.z, 40, 1.4, .2, 1.4, .12);
		AxiomFight.sound(f, "entity.blaze.shoot", 1.5, .6);
		warm(f, 14f);
		Set<LivingEntity> meteorHit = new HashSet<>();
		for (int arm = 0; arm < 4; arm++) {
			double a = baseAng + arm * (Math.PI / 2.0);
			for (int k = 1; k <= 4; k++) {
				int step = k;
				double dist = k * 2.1;
				Vec3 at = new Vec3(c.x + Math.cos(a) * dist, c.y + .06, c.z + Math.sin(a) * dist);
				boolean blue = (arm + k) % 2 == 0;
				Duo.later(step * 2, () -> {
					if (p.isRemoved() || f.isRemoved()) return;
					Display.ItemDisplay d = Shadows.show(lv, at, "axf_crack", .01f, 0);
					((DisplayAccess) d).bm$setBrightness(new net.minecraft.util.Brightness(15, 15));
					OwnShadow.put(d, new Transformation(new Vector3f(), new Quaternionf().rotationY((float) (-a - Math.PI / 2)), new Vector3f(2.2f, 1, 2.4f), new Quaternionf()));
					Duo.later(48, d::discard);
					lv.sendParticles(blue ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME, at.x, at.y + .2, at.z, 10, .4, .15, .4, .06);
					lv.sendParticles(blue ? PLASMA_BLUE : PLASMA_ORANGE, at.x, at.y + .3, at.z, 4, .35, .15, .35, 0);
					for (LivingEntity e : AxiomFight.near(p, lv, at, 2.2)) {
						if (!meteorHit.add(e)) continue;
						AxiomFight.hit(p, f, lv, e, 10 + 2.5 * tier + Math.min(8, drop * .3), e.position().subtract(c), .85, .55);
						e.igniteForSeconds(4);
					}
				});
			}
		}
	}

	/** Overdrive Plasma Lance — high-speed cyan/orange air shot while riding Wraithfire Axiom. */
	static void lance(ServerPlayer p, TamableAnimal f, ServerLevel lv) {
		Vec3 d = p.getLookAngle();
		Vec3 from = p.getEyePosition().add(d.scale(1.8)).add(0, -.3, 0);
		Vec3 to = from.add(d.scale(44));
		var hit = lv.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, f));
		if (hit.getType() != HitResult.Type.MISS) to = hit.getLocation();
		LivingEntity struck = null; double best = from.distanceTo(to);
		for (LivingEntity e : AxiomFight.near(p, lv, from.lerp(to, .5), 26)) {
			var cl = e.getBoundingBox().inflate(.8).clip(from, to);
			if (cl.isPresent()) { double dd = from.distanceTo(cl.get()); if (dd < best) { best = dd; struck = e; to = cl.get(); } }
		}
		boolean blue = (Life.now % 2) == 0;
		int steps = Math.min(26, Math.max(6, (int) (from.distanceTo(to) * 1.4)));
		for (int i = 0; i <= steps; i++) {
			Vec3 q = from.lerp(to, i / (double) steps);
			lv.sendParticles(blue ? PLASMA_BLUE : PLASMA_ORANGE, true, true, q.x, q.y, q.z, 1, .03, .03, .03, 0);
		}
		lv.sendParticles(ParticleTypes.EXPLOSION, to.x, to.y, to.z, 1, .2, .2, .2, 0);
		lv.sendParticles(blue ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME, to.x, to.y, to.z, 10, .35, .35, .35, .07);
		AxiomFight.sound(f, "entity.blaze.shoot", .9, blue ? 1.7 : 1.3);
		AxiomFight.sound(f, "entity.firework_rocket.blast", .6, 1.8);
		int tier = Axiom.tier(p);
		if (struck != null) {
			AxiomFight.hit(p, f, lv, struck, 8.5 + 2.2 * tier, d, .6, .2);
			struck.igniteForSeconds(4);
			warm(f, 4f);
		}
		for (LivingEntity e : AxiomFight.near(p, lv, to, 2.4)) {
			if (e == struck) continue;
			AxiomFight.hit(p, f, lv, e, 5 + tier, e.position().subtract(to), .4, .18);
			e.igniteForSeconds(3);
		}
	}
}
