package net.blackmarket.companion.life;

import net.blackmarket.companion.mixin.DisplayAccess;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 6.5: HOW VIVIENNE FIGHTS (beside what the pack has her do: fol6.ME's "powers"). The owner: "Make her cutesy but with a mean/deadly side", "her own combos/special attacks".
 *   A SAFE: a shadow on the ground, and then a safe. LOOSE CHANGE: one coin, off five heads. THE BLADE WALTZ: three turns through them with the parasol open, and a curtsy. FORECLOSURE: she snaps it shut, and everybody she's hit this fight pays up at once.
 *   And the richer you are, the harder she hits: a point for every sixteen gold ingots you're carrying, up to eight.
 */
final class Heiress {
	private Heiress() {}
	private static final Identifier RICH = Identifier.fromNamespaceAndPath("bmcompanion", "rich");
	private static final class M { int next = 60, until, combo, seq; final Map<LivingEntity, Integer> owes = new WeakHashMap<>(); } private static final Map<TamableAnimal, M> ALL = new WeakHashMap<>();
	static void run() {
		for (Life.S st : List.copyOf(Life.STATES.values())) {
			if (!st.r.key.equals("vivi") || !st.f.isAlive() || !(st.f.level() instanceof ServerLevel lv) || !(st.f.getOwner() instanceof ServerPlayer p)) continue; TamableAnimal f = st.f; M m = ALL.computeIfAbsent(f, k -> new M());
			if (Life.now % 40 == 0) { int n = 0; for (int i = 0; i < p.getInventory().getContainerSize(); i++) { var it = p.getInventory().getItem(i); n += it.is(Items.GOLD_INGOT) ? it.getCount() : it.is(Items.GOLD_BLOCK) ? 9 * it.getCount() : 0; } var a = f.getAttribute(Attributes.ATTACK_DAMAGE); if (a != null) { a.removeModifier(RICH); int up = Math.min(8, n / 16); if (up > 0) a.addTransientModifier(new AttributeModifier(RICH, up, AttributeModifier.Operation.ADD_VALUE)); } }
			if (Life.now < m.until) { f.getNavigation().stop(); f.resetFallDistance(); continue; }
			LivingEntity t = f.getTarget(); if (t == null || !t.isAlive()) { m.owes.clear(); continue; } if (Life.now < m.next || f.isOrderedToSit() || f.isPassenger() || st.lying != 0 || t.distanceTo(f) > 14 || Foes.spared(t, p) || !f.hasLineOfSight(t)) continue; m.seq++;
			switch (m.combo++ % 4) { case 0 -> safe(p, f, lv, m, t); case 1 -> change(p, f, lv, m, t); case 2 -> waltz(p, f, lv, m, t); default -> foreclose(p, f, lv, m, t); } m.next = Math.max(m.until, Life.now + 30) + 90 + Rooms.rnd(70);
		}
	}
	private static void then(M m, int n, Runnable r) { int s = m.seq; Duo.later(n, () -> { if (m.seq == s) r.run(); }); }
	private static List<LivingEntity> near(ServerPlayer p, ServerLevel lv, Vec3 c, double r) { return lv.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r, 3, r), e -> e.isAlive() && net.blackmarket.companion.gear.Kit.hostile(e) && !Foes.spared(e, p) && e.position().multiply(1, 0, 1).distanceTo(c.multiply(1, 0, 1)) < r + e.getBbWidth() * .5); }
	private static void hit(ServerPlayer p, TamableAnimal f, ServerLevel lv, M m, LivingEntity e, double n, Vec3 way, double up) {
		if (e == null || !e.isAlive() || Foes.spared(e, p)) return; double rich = Math.max(0, f.getAttributeValue(Attributes.ATTACK_DAMAGE) - 7) * .5; e.setInvulnerableTime(0); e.hurtServer(lv, f.damageSources().mobAttack(f), (float) (n + rich)); m.owes.merge(e, 1, Integer::sum); double k = e.entityTags().contains("bm.boss") ? .2 : 1; e.setDeltaMovement(way.x * k, up * k, way.z * k); e.syncVelocity = true; coins(lv, e, 5);
	}
	/** coins, out of whoever it was. (They're only for show, and they're gone in a moment) */
	private static void coins(ServerLevel lv, LivingEntity e, int n) { Vec3 c = e.position().add(0, e.getBbHeight() * .6, 0); lv.sendParticles(new net.minecraft.core.particles.ItemParticleOption(ParticleTypes.ITEM, Items.GOLD_NUGGET), c.x, c.y, c.z, n, .2, .2, .2, .16); lv.sendParticles(ParticleTypes.WAX_ON, c.x, c.y, c.z, n, .3, .3, .3, 0); }
	private static void face(TamableAnimal f, Vec3 v) { Vec3 d = v.subtract(f.position()); Axiom.turnTo(f, (float) Math.toDegrees(Math.atan2(-d.x, d.z)), 360); }

	/** look up */
	private static void safe(ServerPlayer p, TamableAnimal f, ServerLevel lv, M m, LivingEntity t) {
		m.until = Life.now + 26; face(f, t.position()); Life.gesture(f, "point", 24, t.getId()); Life.at(f, "playsound minecraft:block.note_block.bell neutral @a[distance=..20] ~ ~ ~ 0.8 1.8"); Vec3[] c = { t.position() }; double top = 9; for (int i = 2; i < 10; i++) if (!lv.getBlockState(t.blockPosition().above(i)).getCollisionShape(lv, t.blockPosition().above(i)).isEmpty()) { top = Math.max(2.4, i - 1.2); break; } double h = top;
		for (int i = 0; i < 20; i += 2) { double r = 1.5 * i / 20.0; then(m, i, () -> { if (t.isAlive()) c[0] = t.position(); for (int j = 0; j < 14; j++) { double a = j * Math.PI / 7; lv.sendParticles(new DustParticleOptions(0x2A1020, 1.4f), c[0].x + Math.cos(a) * r, c[0].y + .08, c[0].z + Math.sin(a) * r, 1, 0, 0, 0, 0); } }); }
		then(m, 20, () -> {
			Display.ItemDisplay s = Shadows.show(lv, c[0].add(0, h, 0), "vv_safe", 1.7f, f.yBodyRot + 180); Life.at(f, "playsound minecraft:entity.arrow.shoot neutral @a[distance=..24] ~ ~ ~ 1 0.5");
			for (int i = 1; i <= 6; i++) { double u = i / 6.0; then(m, i, () -> s.setPos(c[0].x, c[0].y + .85 + (h - .85) * (1 - u * u), c[0].z)); }
			then(m, 7, () -> { Shadows.run(lv, c[0], "playsound minecraft:block.anvil.land neutral @a[distance=..32] ~ ~ ~ 1 0.7"); Shadows.run(lv, c[0], "playsound minecraft:block.vault.break neutral @a[distance=..32] ~ ~ ~ 1 0.8"); Shadows.run(lv, c[0], "playsound minecraft:entity.experience_orb.pickup neutral @a[distance=..32] ~ ~ ~ 1 0.7"); lv.sendParticles(ParticleTypes.POOF, c[0].x, c[0].y + .2, c[0].z, 30, .8, .1, .8, .08); for (LivingEntity e : near(p, lv, c[0], 2.2)) { hit(p, f, lv, m, e, e == t ? 18 : 11, e.position().subtract(c[0]).multiply(1, 0, 1).scale(.25), .3); e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 2, false, false)); coins(lv, e, 14); } Life.face(f, Roster.of(f), "happy", 40); });
			Duo.later(34, () -> { if (s.isRemoved()) return; lv.sendParticles(ParticleTypes.POOF, s.getX(), s.getY(), s.getZ(), 16, .5, .5, .5, .04); s.discard(); });
		});
	}
	/** one coin, and as many of them as are near enough to one another */
	private static void change(ServerPlayer p, TamableAnimal f, ServerLevel lv, M m, LivingEntity t) {
		m.until = Life.now + 14; face(f, t.position()); Life.gesture(f, "throw", 14, t.getId()); List<LivingEntity> go = new ArrayList<>(List.of(t)); while (go.size() < 5) { LivingEntity b = null, l = go.get(go.size() - 1); double bd = 8; for (LivingEntity e : near(p, lv, l.position(), 8)) if (!go.contains(e) && e.distanceTo(l) < bd) { bd = e.distanceTo(l); b = e; } if (b == null) break; go.add(b); }
		then(m, 6, () -> { Display.ItemDisplay d = Shadows.show(lv, f.position().add(0, 1.1, 0), "vv_toss", .5f, 0); leap(p, f, lv, m, d, go, 0); });
	}
	private static void leap(ServerPlayer p, TamableAnimal f, ServerLevel lv, M m, Display.ItemDisplay d, List<LivingEntity> go, int n) {
		if (d.isRemoved()) return; LivingEntity e = n < go.size() ? go.get(n) : f; if (!e.isAlive() || e.level() != lv) { if (n < go.size()) leap(p, f, lv, m, d, go, n + 1); else d.discard(); return; } Vec3 a = d.position(); int T = 5; Vec3[] b = { e.position().add(0, e.getBbHeight() * .7, 0) };
		for (int i = 1; i <= T; i++) { double u = i / (double) T; Duo.later(i, () -> { if (d.isRemoved()) return; if (e.isAlive()) b[0] = e.position().add(0, e.getBbHeight() * .7, 0); Vec3 v = a.lerp(b[0], u).add(0, Math.sin(Math.PI * u) * .9, 0); d.setPos(v.x, v.y, v.z); Shadows.turn(d, .5f, new Quaternionf().rotationXYZ(Life.now * 1.1f, Life.now * .5f, 0)); lv.sendParticles(ParticleTypes.WAX_ON, v.x, v.y, v.z, 1, 0, 0, 0, 0); }); }
		Duo.later(T + 1, () -> { if (d.isRemoved()) return; Shadows.run(lv, d.position(), String.format(java.util.Locale.ROOT, "playsound minecraft:block.note_block.bell neutral @a[distance=..24] ~ ~ ~ 1 %.2f", 1 + n * .2)); if (e == f) { d.discard(); Life.gesture(f, "catch", 12, -1); return; } hit(p, f, lv, m, e, 7 + n * 1.5, b[0].subtract(a).multiply(1, 0, 1).normalize().scale(.25), .2); leap(p, f, lv, m, d, go, n + 1); });
	}
	/** three turns through them, and a curtsy */
	private static void waltz(ServerPlayer p, TamableAnimal f, ServerLevel lv, M m, LivingEntity t) {
		m.until = Life.now + 48; for (int k = 0; k < 3; k++) { int q = k; then(m, 2 + k * 12, () -> {
			if (!t.isAlive()) return; Vec3 a = f.position(), way = t.position().subtract(a).multiply(1, 0, 1); double L = way.length(); way = L < .1 ? new Vec3(1, 0, 0) : way.normalize(); Vec3 side = new Vec3(-way.z, 0, way.x).scale(q % 2 == 0 ? .8 : -.8), b = t.position().add(way.scale(1.8)).add(side); face(f, t.position()); Life.gesture(f, "spin", 12, -1); Life.at(f, "playsound minecraft:item.armor.equip_chain neutral @a[distance=..20] ~ ~ ~ 1 1.6"); Life.at(f, "playsound minecraft:entity.player.attack.sweep neutral @a[distance=..20] ~ ~ ~ 0.9 " + (1.1 + q * .2)); List<LivingEntity> done = new ArrayList<>();
			for (int i = 1; i <= 8; i++) { double u = i / 8.0; then(m, i, () -> { Vec3 v = a.lerp(b, u).add(side.scale(Math.sin(Math.PI * u) * .7)); v = new Vec3(v.x, f.getY(), v.z); if (lv.noCollision(f, f.getDimensions(f.getPose()).makeBoundingBox(v))) { f.setPos(v.x, v.y, v.z); f.needsSync = true; } double r = Life.now * 1.3; for (int j = 0; j < 8; j++) { double an = r + j * Math.PI / 4; lv.sendParticles(j % 2 == 0 ? new DustParticleOptions(0xFFC84A, 1.1f) : new DustParticleOptions(0x8A3A6A, 1.1f), f.getX() + Math.cos(an) * 1.5, f.getY() + .9, f.getZ() + Math.sin(an) * 1.5, 1, 0, 0, 0, 0); } for (LivingEntity e : near(p, lv, f.position(), 1.9)) if (!done.contains(e)) { done.add(e); hit(p, f, lv, m, e, 8, e.position().subtract(f.position()).multiply(1, 0, 1).normalize().scale(.2), .16); } }); }
		}); } then(m, 39, () -> { Life.gesture(f, "bow", 22, -1); Life.face(f, Roster.of(f), "happy", 30); });
	}
	/** and everybody who's been hit pays up */
	private static void foreclose(ServerPlayer p, TamableAnimal f, ServerLevel lv, M m, LivingEntity t) {
		m.until = Life.now + 30; face(f, t.position()); Life.gesture(f, "scribble", 16, -1); Life.at(f, "playsound minecraft:item.book.page_turn neutral @a[distance=..20] ~ ~ ~ 1 1"); m.owes.merge(t, 1, Integer::sum); List<LivingEntity> all = new ArrayList<>(); for (LivingEntity e : m.owes.keySet()) if (e.isAlive() && e.level() == lv && e.distanceTo(f) < 20 && all.size() < 8) all.add(e);
		for (int i = 0; i < 16; i += 3) then(m, i, () -> { for (LivingEntity e : all) if (e.isAlive()) { double y = e.getY() + e.getBbHeight() + .5; for (int j = 0; j < 6; j++) { double a = j * Math.PI / 3 + Life.now * .2; lv.sendParticles(new DustParticleOptions(0xFFC84A, 1.1f), e.getX() + Math.cos(a) * .4, y, e.getZ() + Math.sin(a) * .4, 1, 0, 0, 0, 0); } } });
		then(m, 18, () -> { Life.gesture(f, "point", 14, t.getId()); Life.at(f, "playsound minecraft:block.vault.close_shutter neutral @a[distance=..24] ~ ~ ~ 1 0.8"); Life.at(f, "playsound minecraft:block.note_block.bell neutral @a[distance=..24] ~ ~ ~ 1 2"); for (LivingEntity e : all) if (e.isAlive()) { int o = Math.min(6, m.owes.getOrDefault(e, 1)); hit(p, f, lv, m, e, 5 + 4 * o, Vec3.ZERO, .35); coins(lv, e, 6 + 4 * o); } m.owes.clear(); });
	}
}
