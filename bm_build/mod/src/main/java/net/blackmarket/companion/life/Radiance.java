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
 * 7.0: FRACTURED LIGHT, beside what the pack has it do (fol6.ME). The owner: "Effective against both dread and vorn enemies."
 *   Whatever it does to anything of the Dread's or the Vorn's, it does twice. It sees them where they hide. It puts the light back on: Nullified, Darkness, Blindness and Wither come off you. And its own few blows: SEVEN RAYS (one in, seven out), and MIDNIGHT SUN (light, all round it, that they can't stand in).
 */
final class Radiance {
	private Radiance() {}
	private static final class M { int next = 80, combo, kind; } private static final Map<TamableAnimal, M> ALL = new WeakHashMap<>(); private static boolean twice;
	static final int[] HUES = { 0xFF7A8A, 0xFFB05A, 0xFFE88A, 0x8AF0A8, 0x6AD8F0, 0x7A98FF, 0xC08AFF };
	/** the Dread's, or the Vorn's: anything that the pack or the Companion marks so */
	static boolean dark(LivingEntity e) { if (e == null) return false; for (String t : e.entityTags()) if (t.startsWith("bm.dread") || t.startsWith("bm.vorn") || t.startsWith("bm.zqcrew") || t.equals("bm.zqhost") || t.startsWith("bm.vel") || t.equals("bm.mire") || t.equals("bm.bmire") || t.equals("bm.vsauc") || t.equals("bm.db") || t.equals("bm.stalker")) return true; return false; }
	static void init() {
		net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DAMAGE.register((e, src, base, taken, blocked) -> {
			if (twice || taken <= 0 || !e.isAlive() || !(e.level() instanceof ServerLevel lv) || !(src.getEntity() instanceof TamableAnimal f) || !(Life.STATES.get(f) instanceof Life.S st) || !st.r.key.equals("fract") || !dark(e)) return;
			twice = true; try { e.setInvulnerableTime(0); e.hurtServer(lv, src, taken); } finally { twice = false; } for (int i = 0; i < 7; i++) lv.sendParticles(new DustParticleOptions(HUES[i], 1.1f), e.getX(), e.getY() + e.getBbHeight() * .55, e.getZ(), 1, .35, .4, .35, 0);
		});
	}
	static void run() {
		for (Life.S st : List.copyOf(Life.STATES.values())) {
			if (!st.r.key.equals("fract") || !st.f.isAlive() || !(st.f.level() instanceof ServerLevel lv) || !(st.f.getOwner() instanceof ServerPlayer p) || st.f.entityTags().contains(Rooms.PET)) continue; TamableAnimal f = st.f; M m = ALL.computeIfAbsent(f, k -> new M());
			if (Life.now % 20 == 0 && p.level() == lv && p.distanceTo(f) < 20) {
				if (Life.now >= m.kind && (p.hasEffect(MobEffects.DARKNESS) || p.hasEffect(MobEffects.BLINDNESS) || p.hasEffect(MobEffects.WITHER) || Nulls.on(p))) { m.kind = Life.now + 500; lit(p, lv, f); }
				for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, f.getBoundingBox().inflate(18), Radiance::dark)) if (Kit.hostile(e) && !Foes.spared(e, p)) Foes.glow(e, 30);
			}
			LivingEntity t = f.getTarget(); if (t == null || !t.isAlive() || Life.now < m.next || f.isOrderedToSit() || st.lying != 0 || f.isPassenger() || t.distanceTo(f) > 18 || Foes.spared(t, p) || !f.hasLineOfSight(t)) continue;
			if (m.combo++ % 2 == 0) seven(p, f, lv, t); else sun(p, f, lv); m.next = Life.now + 130 + Rooms.rnd(80);
		}
	}
	/** what the pack's kindly light doesn't know about */
	private static void lit(ServerPlayer p, ServerLevel lv, TamableAnimal f) {
		for (var e : List.of(MobEffects.DARKNESS, MobEffects.BLINDNESS, MobEffects.WITHER)) p.removeEffect(e); Shadows.run(lv, p.position(), "scoreboard players set @p[distance=..2] bm.nul 0"); beam(lv, f.position().add(0, 1.6, 0), p.position().add(0, 1, 0), 0xF4F8FF, 1.2f);
		for (int i = 0; i < 7; i++) { double a = i * Math.PI * 2 / 7; lv.sendParticles(new DustParticleOptions(HUES[i], 1.6f), p.getX() + Math.cos(a) * .8, p.getY() + 1, p.getZ() + Math.sin(a) * .8, 6, .1, .5, .1, 0); } Life.at(p, "playsound minecraft:block.amethyst_block.resonate neutral @a[distance=..20] ~ ~ ~ 1 1.5"); p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("Fractured Light put the light back on.").withColor(0xC8DCFF));
	}
	private static void beam(ServerLevel lv, Vec3 a, Vec3 b, int col, float w) { Vec3 d = b.subtract(a); int n = (int) Math.max(4, d.length() * 3.2); for (int i = 0; i <= n; i++) { Vec3 q = a.add(d.scale(i / (double) n)); lv.sendParticles(new DustParticleOptions(col, w), q.x, q.y, q.z, 1, 0, 0, 0, 0); } }
	private static List<LivingEntity> near(ServerPlayer p, ServerLevel lv, Vec3 c, double r) { return lv.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r, r * .6, r), e -> e.isAlive() && Kit.hostile(e) && !Foes.spared(e, p)); }
	private static void hit(TamableAnimal f, ServerLevel lv, LivingEntity e, float n) { e.setInvulnerableTime(0); e.hurtServer(lv, f.damageSources().mobAttack(f), n); }
	/** one ray goes in; and out of the other side of it, seven, and each of them's for somebody */
	private static void seven(ServerPlayer p, TamableAnimal f, ServerLevel lv, LivingEntity t) {
		Life.gesture(f, "point", 20, t.getId()); Life.at(f, "playsound minecraft:block.beacon.power_select neutral @a[distance=..28] ~ ~ ~ 1 1.9"); Vec3 a = f.position().add(0, 1.7, 0);
		Duo.later(6, () -> {
			if (!f.isAlive() || !t.isAlive()) return; Vec3 b = t.position().add(0, t.getBbHeight() * .55, 0); beam(lv, a, b, 0xFFFFFF, 1.5f); hit(f, lv, t, 8); Life.at(t, "playsound minecraft:block.glass.break neutral @a[distance=..28] ~ ~ ~ 0.9 1.4");
			List<LivingEntity> l = new ArrayList<>(near(p, lv, b, 10)); l.remove(t); l.sort(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(t))); Vec3 on = b.subtract(a).multiply(1, 0, 1).normalize();
			for (int i = 0; i < 7; i++) { int q = i; Duo.later(2 + i, () -> { if (q < l.size() && l.get(q).isAlive()) { LivingEntity e = l.get(q); beam(lv, b, e.position().add(0, e.getBbHeight() * .5, 0), HUES[q], 1.3f); hit(f, lv, e, 6); } else beam(lv, b, b.add(on.yRot((float) Math.toRadians((q - 3) * 14)).scale(6)), HUES[q], 1.1f); }); }
		});
	}
	/** midnight sun: light, in a ring, going out; the Dread and the Vorn are stopped where it finds them */
	private static void sun(ServerPlayer p, TamableAnimal f, ServerLevel lv) {
		Life.gesture(f, "hop", 20, -1); Vec3 c = f.position().add(0, .3, 0); Life.at(f, "playsound minecraft:block.beacon.activate neutral @a[distance=..28] ~ ~ ~ 1 1.6"); java.util.Set<LivingEntity> done = new java.util.HashSet<>();
		for (int i = 0; i < 9; i++) { double r = 1 + i; int q = i; Duo.later(4 + i, () -> { for (int j = 0; j < 42; j++) { double a = j * Math.PI * 2 / 42; lv.sendParticles(new DustParticleOptions(HUES[(j / 6 + q) % 7], 1.5f), c.x + Math.cos(a) * r, c.y + .2, c.z + Math.sin(a) * r, 1, 0, .1, 0, 0); } if (q % 3 == 0) lv.sendParticles(ParticleTypes.END_ROD, c.x, c.y + 1, c.z, 12, r * .4, .3, r * .4, .01);
			for (LivingEntity e : near(p, lv, c, r + 1)) if (e.position().multiply(1, 0, 1).distanceTo(c.multiply(1, 0, 1)) < r + .8 && done.add(e)) { hit(f, lv, e, 5); e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, dark(e) ? 60 : 30, dark(e) ? 5 : 1)); } }); }
	}
	/** the heirloom's: yours to point */
	static boolean ray(ServerPlayer p, ServerLevel lv) {
		Vec3 a = p.getEyePosition().add(0, -.25, 0), way = p.getLookAngle(); var h = lv.clip(new net.minecraft.world.level.ClipContext(a, a.add(way.scale(32)), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p)); Vec3 b = h.getLocation(); double len = b.distanceTo(a);
		for (int i = 0; i < 7; i++) { Vec3 s = way.cross(new Vec3(0, 1, 0)).normalize().scale((i - 3) * .05); beam(lv, a.add(way.scale(1.2)), b.add(s.scale(6)), HUES[i], .7f); } beam(lv, a.add(way.scale(1.2)), b, 0xFFFFFF, 1.3f); Life.at(p, "playsound minecraft:block.beacon.power_select player @a[distance=..28] ~ ~ ~ 1 1.8"); Life.at(p, "playsound minecraft:block.amethyst_cluster.break player @a[distance=..28] ~ ~ ~ 1 1.2");
		for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, new AABB(a, b).inflate(1.2), e -> e != p && e.isAlive() && Kit.hostile(e) && !Foes.spared(e, p))) { Vec3 m = e.position().add(0, e.getBbHeight() * .5, 0).subtract(a); double u = m.dot(way); if (u < 0 || u > len + 1 || m.subtract(way.scale(u)).length() > .8 + e.getBbWidth() * .5) continue; e.setInvulnerableTime(0); e.hurtServer(lv, p.damageSources().playerAttack(p), dark(e) ? 28 : 14); Foes.glow(e, 100); } return true;
	}
}
