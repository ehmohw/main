package net.blackmarket.companion.life;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 6.3: THE GAMEBOY'S COMBOS. The owner: "Axiom should get some choreographed attacks which he can chain against enemies. Same for the GameBoy." Four of them, each a run of moves the oldest games would know: bounced on, three times over; a dash and a flurry; a charged shot; the last boss's whole pattern. A note higher for every hit. Between them the pack's own blows go on as ever.
 */
final class GameFight {
	private GameFight() {}
	private static final class M { int next = 60, until, combo, hits, seq; } private static final Map<TamableAnimal, M> ALL = new WeakHashMap<>();
	private static final int[] COLS = { 0xB8CC4A, 0xFFCF3A, 0x4AC8F0, 0xFF5A7A };
	static boolean busy(TamableAnimal f) { M m = ALL.get(f); return m != null && Life.now < m.until; }
	static void run() {
		for (Life.S st : List.copyOf(Life.STATES.values())) {
			if (!st.r.key.equals("gameboy") || !st.f.isAlive() || !(st.f.level() instanceof ServerLevel lv) || !(st.f.getOwner() instanceof ServerPlayer p)) continue; TamableAnimal f = st.f; M m = ALL.computeIfAbsent(f, k -> new M());
			if (Life.now < m.until) { f.getNavigation().stop(); f.resetFallDistance(); var sb = lv.getServer().getScoreboard(); for (String o : new String[] { "bm.gjmc", "bm.gjrc", "bm.gjbc", "bm.gjgc", "bm.gjk2" }) { var ob = sb.getObjective(o); if (ob != null) { var s = sb.getOrCreatePlayerScore(f, ob); if (s.get() < 10) s.set(10); } } continue; }
			LivingEntity t = f.getTarget(); if (t == null || !t.isAlive() || Life.now < m.next || f.isOrderedToSit() || f.isPassenger() || st.lying != 0 || t.distanceTo(f) > 10 || Foes.spared(t, p) || !f.hasLineOfSight(t)) continue; m.hits = 0; m.seq++;
			switch (m.combo++ % 4) { case 0 -> stomp(p, f, lv, m, t); case 1 -> dash(p, f, lv, m, t); case 2 -> charge(p, f, lv, m, t); default -> boss(p, f, lv, m, t); } m.next = m.until + 110 + Rooms.rnd(60);
		}
	}
	private static void then(M m, int n, Runnable r) { int s = m.seq; Duo.later(n, () -> { if (m.seq == s) r.run(); }); }
	private static void hit(ServerPlayer p, TamableAnimal f, ServerLevel lv, M m, LivingEntity e, double n, Vec3 way, double out, double up) {
		if (e == null || !e.isAlive() || Foes.spared(e, p)) return; m.hits++; e.setInvulnerableTime(0); e.hurtServer(lv, f.damageSources().mobAttack(f), (float) n); double k = e.entityTags().contains("bm.boss") ? .2 : 1; Vec3 d = way.multiply(1, 0, 1); d = d.lengthSqr() < 1e-4 ? Vec3.ZERO : d.normalize(); e.setDeltaMovement(d.x * out * k, up * k, d.z * out * k); e.syncVelocity = true;
		Vec3 c = e.position().add(0, e.getBbHeight() * .6, 0); for (int i = 0; i < 16; i++) { double an = i * Math.PI / 8; lv.sendParticles(new DustParticleOptions(COLS[(i + m.hits) % 4], 1.5f), c.x + Math.cos(an) * .8, c.y + Math.sin(an) * .8, c.z, 1, 0, 0, 0, 0); } Life.at(f, "playsound minecraft:block.note_block.bit neutral @a[distance=..24] ~ ~ ~ 1 " + Math.min(2, .7 + m.hits * .13));
	}
	private static void to(TamableAnimal f, Vec3 v) { f.setPos(v.x, v.y, v.z); f.setDeltaMovement(Vec3.ZERO); f.needsSync = true; }
	private static void face(TamableAnimal f, Vec3 v) { Vec3 d = v.subtract(f.position()); Axiom.turnTo(f, (float) Math.toDegrees(Math.atan2(-d.x, d.z)), 360); }
	/** up, over, and down on its head; and again; and again, from higher */
	private static void stomp(ServerPlayer p, TamableAnimal f, ServerLevel lv, M m, LivingEntity e) {
		m.until = Life.now + 62; Vec3 home = f.position(); Vec3[] from = { home }; for (int b = 0; b < 3; b++) { int q = b, t0 = 4 + b * 15; then(m, t0, () -> { from[0] = f.position(); Life.gesture(f, "tumble", 14, -1); Life.at(f, "playsound minecraft:entity.slime.jump_small neutral @a[distance=..20] ~ ~ ~ 1 " + (1.2 + q * .2)); });
			for (int t = 1; t <= 13; t++) { double u = t / 13.0; then(m, t0 + t, () -> { Vec3 to = e.isAlive() ? e.position().add(0, e.getBbHeight() + .05, 0) : from[0]; Vec3 v = from[0].lerp(to, u).add(0, Math.sin(Math.PI * u) * (1.7 + q * .9), 0); face(f, to); to(f, v); lv.sendParticles(new DustParticleOptions(COLS[q], 1.1f), v.x, v.y, v.z, 2, .1, .1, .1, 0); }); } then(m, t0 + 14, () -> { hit(p, f, lv, m, e, 5 + q * 3, Vec3.ZERO, 0, -.4); if (e.isAlive()) lv.sendParticles(ParticleTypes.POOF, e.getX(), e.getY() + .2, e.getZ(), 10, .5, .1, .5, .05); }); }
		then(m, 49, () -> { from[0] = f.position(); Life.gesture(f, "spin", 12, -1); }); for (int t = 1; t <= 12; t++) { double u = t / 12.0; then(m, 49 + t, () -> { Vec3 v = from[0].lerp(home, u).add(0, Math.sin(Math.PI * u) * .9, 0); if (lv.noCollision(f, f.getDimensions(f.getPose()).makeBoundingBox(v))) to(f, v); }); }
	}
	/** in, five cuts quicker than you can count, and one that sends them */
	private static void dash(ServerPlayer p, TamableAnimal f, ServerLevel lv, M m, LivingEntity e) {
		m.until = Life.now + 44; Vec3 from = f.position(), d = e.position().subtract(from).multiply(1, 0, 1).normalize(); Life.gesture(f, "naruto", 12, -1); Life.at(f, "playsound minecraft:item.trident.riptide_1 neutral @a[distance=..20] ~ ~ ~ 0.6 1.9");
		for (int t = 1; t <= 6; t++) { double u = t / 6.0; then(m, 4 + t, () -> { Vec3 v = from.lerp(e.position().subtract(d.scale(1.1)), u); if (lv.noCollision(f, f.getDimensions(f.getPose()).makeBoundingBox(v))) to(f, v); face(f, e.position()); for (int i = 0; i < 4; i++) lv.sendParticles(new DustParticleOptions(COLS[i], 1.2f), f.getX(), f.getY() + .2 + i * .25, f.getZ(), 1, 0, 0, 0, 0); }); }
		for (int i = 0; i < 6; i++) { int q = i; then(m, 12 + i * 4, () -> { if (!e.isAlive()) return; face(f, e.position()); Life.gesture(f, q == 5 ? "spin" : "swat", q == 5 ? 10 : 5, -1); Pocket.shoot(lv, f, e, q % 2 == 0 ? "sword" : "bolt", 0, q % 2 == 0 ? .6f : -.6f); hit(p, f, lv, m, e, q == 5 ? 9 : 2.5, d, q == 5 ? 1.7 : .05, q == 5 ? .7 : .05); lv.sendParticles(ParticleTypes.SWEEP_ATTACK, e.getX(), e.getY() + e.getBbHeight() * .6, e.getZ(), 1, .2, .2, .2, 0); }); }
	}
	/** held, and held, and let go */
	private static void charge(ServerPlayer p, TamableAnimal f, ServerLevel lv, M m, LivingEntity e) {
		m.until = Life.now + 58; Life.gesture(f, "fist", 34, -1); for (int i = 0; i < 16; i++) { int q = i; then(m, 2 + i * 2, () -> { if (e.isAlive()) face(f, e.position()); double r = 1.5 - q * .07; for (int j = 0; j < 8; j++) { double an = j * Math.PI / 4 + q * .4; lv.sendParticles(new DustParticleOptions(COLS[(j + q) % 4], .8f + q * .05f), f.getX() + Math.cos(an) * r, f.getY() + .8 + Math.sin(an * 2 + q) * .3, f.getZ() + Math.sin(an) * r, 1, 0, 0, 0, 0); } if (q % 2 == 0) Life.at(f, "playsound minecraft:block.note_block.bit neutral @a[distance=..20] ~ ~ ~ 0.6 " + (.6 + q * .09)); }); }
		then(m, 36, () -> { if (!e.isAlive()) return; Vec3 a = f.position().add(0, .85, 0), d = e.position().add(0, e.getBbHeight() * .5, 0).subtract(a), u = d.normalize(); Life.gesture(f, "flinch", 14, -1); f.setDeltaMovement(u.x * -.5, .2, u.z * -.5); f.syncVelocity = true; Life.at(f, "playsound minecraft:entity.warden.sonic_boom neutral @a[distance=..24] ~ ~ ~ 0.5 1.9"); double L = Math.min(18, d.length() + 4);
			for (double s = .6; s < L; s += .35) { Vec3 v = a.add(u.scale(s)); lv.sendParticles(new DustParticleOptions(0xFFFFFF, 1.9f), v.x, v.y, v.z, 1, 0, 0, 0, 0); for (int j = 0; j < 4; j++) { double an = s * 2.4 + j * Math.PI / 2; Vec3 sd = new Vec3(-u.z, 0, u.x).normalize(); lv.sendParticles(new DustParticleOptions(COLS[j], 1.3f), v.x + sd.x * Math.cos(an) * .5, v.y + Math.sin(an) * .5, v.z + sd.z * Math.cos(an) * .5, 1, 0, 0, 0, 0); } }
			for (LivingEntity x : lv.getEntitiesOfClass(LivingEntity.class, new AABB(a, a.add(u.scale(L))).inflate(1.2), x -> net.blackmarket.companion.gear.Kit.hostile(x))) { Vec3 w = x.position().add(0, x.getBbHeight() * .5, 0).subtract(a); double al = w.dot(u); if (al > 0 && w.subtract(u.scale(al)).length() < 1.1 + x.getBbWidth() * .5) hit(p, f, lv, m, x, 16, u, 2.1, .5); } });
	}
	/** everything it's got, in the order that'd beat you the first time */
	private static void boss(ServerPlayer p, TamableAnimal f, ServerLevel lv, M m, LivingEntity e) {
		m.until = Life.now + 76; Vec3 home = f.position(); Life.gesture(f, "spin", 14, -1); for (int t = 1; t <= 14; t++) { double u = t / 14.0; then(m, t, () -> { Vec3 v = home.add(0, 2.2 * u, 0); if (lv.noCollision(f, f.getDimensions(f.getPose()).makeBoundingBox(v))) to(f, v); }); } for (int t = 15; t < 60; t++) then(m, t, () -> { f.setDeltaMovement(0, .08, 0); face(f, e.position()); });
		String[] w = { "crab", "dart", "hero", "crab", "ball", "mush", "sword", "dart", "crab" }; for (int i = 0; i < w.length; i++) { int q = i; then(m, 16 + i * 4, () -> { if (!e.isAlive()) return; Life.gesture(f, "throw", 6, -1); Pocket.shoot(lv, f, e, w[q], 0, (q % 3) - 1); then(m, 11, () -> hit(p, f, lv, m, e, 3, e.position().subtract(home), .12, .12)); }); }
		then(m, 60, () -> Life.gesture(f, "tumble", 10, -1)); for (int t = 1; t <= 8; t++) { double u = t / 8.0; then(m, 60 + t, () -> { Vec3 a = home.add(0, 2.2, 0), v = a.lerp(e.isAlive() ? e.position() : home, u * u); if (lv.noCollision(f, f.getDimensions(f.getPose()).makeBoundingBox(v))) to(f, v); }); }
		then(m, 69, () -> { Vec3 c = f.position(); AxiomFight.dust(lv, c, 1.6, 24); lv.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y + .3, c.z, 1, 0, 0, 0, 0); for (LivingEntity x : lv.getEntitiesOfClass(LivingEntity.class, f.getBoundingBox().inflate(3), x -> net.blackmarket.companion.gear.Kit.hostile(x))) hit(p, f, lv, m, x, 10, x.position().subtract(c), 1.4, .8); Life.at(f, "playsound minecraft:ui.toast.challenge_complete neutral @a[distance=..16] ~ ~ ~ 0.4 1.8"); });
	}
}
