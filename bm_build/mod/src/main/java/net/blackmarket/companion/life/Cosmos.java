package net.blackmarket.companion.life;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.blackmarket.companion.gear.Kit;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 7.0: GALAX-WEE, beside what the pack has it do (fol6.ME). The owner: "It should look more like a galaxy that can launch the celestial bodies or morph into a black hole for a charged attack."
 *   PLANETS: one, two, or all three of them, thrown on a curve; they come back round. MAKE A WISH: a shooting star, on whoever's got their eye on you. And while it's a black hole (the pack's charged blow), it really is one: everything within a dozen blocks slides toward it, and what it's got goes round.
 */
final class Cosmos {
	private Cosmos() {}
	private static final class M { int next = 70, combo, hole, seen; } private static final Map<TamableAnimal, M> ALL = new WeakHashMap<>();
	static void run() {
		for (Life.S st : List.copyOf(Life.STATES.values())) {
			if (!st.r.key.equals("galax") || !st.f.isAlive() || !(st.f.level() instanceof ServerLevel lv) || !(st.f.getOwner() instanceof ServerPlayer p) || st.f.entityTags().contains(Rooms.PET)) continue; TamableAnimal f = st.f; M m = ALL.computeIfAbsent(f, k -> new M());
			if (Life.now % 2 == 0) { boolean on = hole(f); if (on) { if (m.hole++ == 0) { Life.at(f, "playsound minecraft:block.end_portal.spawn neutral @a[distance=..40] ~ ~ ~ 0.7 1.4"); Life.at(f, "playsound minecraft:entity.warden.sonic_charge neutral @a[distance=..40] ~ ~ ~ 1 0.6"); } drag(p, lv, f.position().add(0, 1.1, 0), 12, .14, m.hole); } else m.hole = 0; }
			LivingEntity t = f.getTarget(); if (t == null || !t.isAlive() || Life.now < m.next || m.hole > 0 || f.isOrderedToSit() || st.lying != 0 || f.isPassenger() || t.distanceTo(f) > 18 || Foes.spared(t, p) || !f.hasLineOfSight(t)) continue;
			switch (m.combo++ % 4) { case 0 -> planets(p, f, lv, t, 1); case 1 -> wish(p, f, lv, t); case 2 -> planets(p, f, lv, t, 3); default -> { for (int i = 0; i < 4; i++) Duo.later(i * 7, () -> { LivingEntity q = f.isAlive() && f.getTarget() != null ? f.getTarget() : t; if (q.isAlive()) wish(p, f, lv, q); }); } } m.next = Life.now + 110 + Rooms.rnd(70);
		}
	}
	/** is it one, just now: it's wearing the shape */
	private static boolean hole(TamableAnimal f) { for (Entity e : f.getPassengers()) if (e instanceof Display.ItemDisplay d && ((net.blackmarket.companion.mixin.ItemDisplayAccess) d).bm$item().get(net.minecraft.core.component.DataComponents.ITEM_MODEL) instanceof net.minecraft.resources.Identifier i && i.getPath().startsWith("ih_hole")) return true; return false; }
	private static List<LivingEntity> near(ServerPlayer p, ServerLevel lv, Vec3 c, double r) { return lv.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r), e -> e.isAlive() && Kit.hostile(e) && !Foes.spared(e, p) && e.position().distanceTo(c) < r + 1); }
	private static void drag(ServerPlayer p, ServerLevel lv, Vec3 c, double r, double pull, int k) {
		for (LivingEntity e : near(p, lv, c, r)) { if (e.entityTags().contains("bm.boss") || e.entityTags().contains("bm.zqhost") || e.entityTags().contains("bm.velhost")) continue; Vec3 d = c.subtract(e.position().add(0, e.getBbHeight() * .5, 0)); double n = Math.max(.6, d.length()); Vec3 in = d.scale(1 / n), round = in.cross(new Vec3(0, 1, 0)); double w = pull * (1.6 - n / r); e.setDeltaMovement(e.getDeltaMovement().scale(.72).add(in.scale(w * 1.6)).add(round.scale(w * .9)).add(0, n > 3 ? .03 : 0, 0)); e.syncVelocity = true; }
		for (int i = 0; i < 9; i++) { double a = i * Math.PI * 2 / 9 + k * .4, q = r * (1 - (k * 2 + i * 3) % 24 / 24.0); double b = a + (r - q) * .35; lv.sendParticles(new DustParticleOptions(new int[] { 0xFFC84A, 0xFF8A2A, 0xD84A1A }[i % 3], 1.6f), c.x + Math.cos(b) * q, c.y + .1, c.z + Math.sin(b) * q, 1, .05, .02, .05, 0); } if (k % 3 == 0) lv.sendParticles(ParticleTypes.PORTAL, c.x, c.y, c.z, 14, 2.2, .5, 2.2, .8);
	}
	private static void hit(LivingEntity by, ServerLevel lv, LivingEntity e, float n) { e.setInvulnerableTime(0); e.hurtServer(lv, by instanceof ServerPlayer p ? p.damageSources().playerAttack(p) : by.damageSources().mobAttack(by), n); }
	/** up over its head, and down on theirs: each on a curve of its own, and it turns as it goes */
	private static void planets(ServerPlayer p, TamableAnimal f, ServerLevel lv, LivingEntity t, int n) {
		Life.gesture(f, "hop", 16, t.getId()); String[] w = { "ih_planet", "ih_m2", "ih_m3" };
		for (int i = 0; i < n; i++) { int q = i; Duo.later(i * 6, () -> {
			if (!f.isAlive() || !t.isAlive()) return; Vec3 a = f.position().add(0, 1.3, 0), side = t.position().subtract(a).cross(new Vec3(0, 1, 0)).normalize().scale((q - 1) * 3.0 * (n > 1 ? 1 : 0)); float k = q == 0 ? .42f : 1.1f; Display.ItemDisplay d = Shadows.show(lv, a, w[q], .1f, 0); Life.at(f, "playsound minecraft:entity.snowball.throw neutral @a[distance=..24] ~ ~ ~ 1 0.6"); int T = 14; Vec3[] b = { t.position().add(0, t.getBbHeight() * .5, 0) };
			for (int j = 1; j <= T; j++) { double u = j / (double) T; Duo.later(j, () -> { if (t.isAlive()) b[0] = t.position().add(0, t.getBbHeight() * .5, 0); Vec3 at = a.lerp(b[0], u).add(0, Math.sin(Math.PI * u) * 2.4, 0).add(side.scale(Math.sin(Math.PI * u))); d.setPos(at.x, at.y, at.z); Shadows.turn(d, (float) (k * Math.min(1, .35 + u * 1.2)), new org.joml.Quaternionf().rotateY((float) (u * 7)).rotateZ(.4f)); lv.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 1, .1, .1, .1, .01); }); }
			Duo.later(T + 1, () -> { d.discard(); Vec3 c = b[0]; lv.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y, c.z, q == 0 ? 3 : 1, .5, .3, .5, 0); lv.sendParticles(new DustParticleOptions(new int[] { 0xF0B060, 0x4AB0F0, 0xE86050 }[q], 1.6f), c.x, c.y, c.z, 26, .8, .5, .8, 0); Shadows.run(lv, c, "playsound minecraft:entity.generic.explode neutral @a[distance=..28] ~ ~ ~ 0.6 1.5"); for (LivingEntity e : near(p, lv, c, q == 0 ? 3 : 2)) { hit(f, lv, e, q == 0 ? 9 : 6); Vec3 o = e.position().subtract(c).multiply(1, 0, 1).normalize(); e.setDeltaMovement(o.x * .4, .38, o.z * .4); e.syncVelocity = true; } });
		}); }
	}
	private static void wish(ServerPlayer p, TamableAnimal f, ServerLevel lv, LivingEntity t) {
		Vec3 c = t.position(); boolean roof = !lv.canSeeSky(t.blockPosition().above()); double up = roof ? 5 : 16; double an = Rooms.rnd(628) / 100.0; Vec3 a = c.add(Math.cos(an) * up * .6, up, Math.sin(an) * up * .6); Display.ItemDisplay d = Shadows.show(lv, a, "ih_comet", .9f, 0); Life.at(f, "playsound minecraft:block.note_block.chime neutral @a[distance=..28] ~ ~ ~ 1 2"); Vec3 way = c.subtract(a).normalize(); var q = new org.joml.Quaternionf().rotationTo(new org.joml.Vector3f(0, 0, 1), way.toVector3f()); Shadows.turn(d, .9f, q); int T = 9;
		for (int j = 1; j <= T; j++) { double u = j / (double) T; Duo.later(j, () -> { Vec3 at = a.lerp(c.add(0, .5, 0), u); d.setPos(at.x, at.y, at.z); lv.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 4, .15, .15, .15, .02); lv.sendParticles(new DustParticleOptions(0xFFE08A, 1.5f), at.x, at.y, at.z, 4, .2, .2, .2, 0); }); }
		Duo.later(T + 1, () -> { d.discard(); lv.sendParticles(ParticleTypes.FIREWORK, c.x, c.y + .5, c.z, 40, .3, .2, .3, .16); Shadows.run(lv, c, "playsound minecraft:entity.firework_rocket.large_blast neutral @a[distance=..32] ~ ~ ~ 1 1.5"); for (LivingEntity e : near(p, lv, c, 2.4)) { hit(f, lv, e, 10); e.igniteForSeconds(4); } });
	}
	/** the heirloom's: three seconds of it, where you're looking */
	static boolean pocket(ServerPlayer p, ServerLevel lv) {
		Vec3 a = p.getEyePosition(); var h = lv.clip(new net.minecraft.world.level.ClipContext(a, a.add(p.getLookAngle().scale(24)), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p)); if (h.getType() == net.minecraft.world.phys.HitResult.Type.MISS) return false; Vec3 c = h.getLocation().add(0, 1.6, 0);
		Display.ItemDisplay d = Shadows.show(lv, c, "ih_hole", .05f, 0); Shadows.run(lv, c, "playsound minecraft:block.end_portal.spawn player @a[distance=..40] ~ ~ ~ 0.7 1.5");
		for (int i = 1; i <= 60; i++) { int k = i; Duo.later(i, () -> { Shadows.turn(d, (float) (.7 * Math.min(1, k / 12.0) * (k > 54 ? (60 - k) / 6.0 + .02 : 1)), new org.joml.Quaternionf().rotateX(.35f).rotateY(k * .22f)); if (k % 2 == 0) drag(p, lv, c, 10, .16, k / 2); if (k % 15 == 0) for (LivingEntity e : near(p, lv, c, 3.4)) hit(p, lv, e, 4); }); }
		Duo.later(62, () -> { d.discard(); lv.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y, c.z, 1, 0, 0, 0, 0); lv.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 80, .4, .4, .4, .35); Shadows.run(lv, c, "playsound minecraft:entity.generic.explode player @a[distance=..40] ~ ~ ~ 1 0.8"); for (LivingEntity e : near(p, lv, c, 5)) { hit(p, lv, e, 14); Vec3 o = e.position().subtract(c).multiply(1, 0, 1).normalize(); e.setDeltaMovement(o.x * .9, .6, o.z * .9); e.syncVelocity = true; } }); return true;
	}
}
