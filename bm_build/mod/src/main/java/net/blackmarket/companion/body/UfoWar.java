package net.blackmarket.companion.body;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.blackmarket.companion.life.Axiom;
import net.blackmarket.companion.life.Shadows;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 7.2: THE WAR UP THERE. The owner: "On invasion nights, Donadian and Vorn UFOs will fight in the sky if you're at a Mothership"; "Give Vorn UFOs more explosive laser rockets and cannons on top of their existing guns. With armor-bypassing attacks in hard mode"; "Add a rare, anti-war
 * machine UFO to counter Axiom and his mega form. Vorn UFOs can spawn around Dreadnoughts day or night to fight you (with a limit on how many can be active and a respawn cool down if all are shot down)".
 *   ARMS          rockets that follow you, not very well (they hit walls, and can be shot out of the air), and a cannon that marks its spot on the ground first. In hard mode both go past armor. No block is ever broken.
 *   SIEGEBREAKER  a warship with a claw of guns under it. It wants Axiom: a line to him for two seconds and a half, then a pulse that holds him, silences his guns and takes a share of all he has. Get something between you, or put his forcefield up, and it comes to nothing.
 *   THE BATTLE    over an ally mothership you're near, on an invasion night: both sides, displays and nothing else, till dawn. Shoot at the Vorn's and it counts.
 *   GUARDS        a Dreadnought's: real ones, four at a time, eight to a watch; shoot all eight down and there's peace for ten minutes.
 */
final class UfoWar {
	private UfoWar() {}
	private static int now() { return Ufos.now; }
	private static final Map<String, String> SHOT = Map.of("hive", "fl", "void", "vo", "ember", "sp");

	// ================================================================ rockets
	private static final class Rocket { ServerLevel lv; Vec3 p, v; LivingEntity at; Entity by; int color, age; double dmg; Display.ItemDisplay d; }
	private static final List<Rocket> ROCKETS = new ArrayList<>();
	private static void rocket(ServerLevel lv, Entity by, Vec3 from, LivingEntity at, String brood, double dmg) {
		Rocket r = new Rocket(); r.lv = lv; r.by = by; r.p = from; r.at = at; r.color = Ufos.COLOR.get(brood); r.dmg = dmg; r.v = at.getBoundingBox().getCenter().subtract(from).normalize().add(Ufos.rnd(-.45, .45), Ufos.rnd(.1, .5), Ufos.rnd(-.45, .45)).normalize().scale(.42);
		r.d = Ufos.part(lv, from, "vel_" + SHOT.get(brood) + "_bolt", 1.1f, true); ROCKETS.add(r); Ufos.sound(lv, from, "entity.firework_rocket.launch", 2.4f, .6f); Ufos.sound(lv, from, "entity.breeze.shoot", 2f, .7f); Ufos.puff(lv, ParticleTypes.LARGE_SMOKE, from, 5, .2, .2, .03);
	}
	private static boolean fly(Rocket r) {
		r.age++; if (r.d == null || r.d.isRemoved() || r.age > 130 || r.at.level() != r.lv) { burst(r.lv, r.p, 0, 0, r.color, r.by); return false; }
		// (it turns, but not on the spot: a step to the side, late, and it's gone by)
		if (r.age > 6 && r.at.isAlive()) { Vec3 want = r.at.getBoundingBox().getCenter().subtract(r.p).normalize(); double sp = Math.min(.95, .42 + r.age * .012); r.v = r.v.normalize().lerp(want, r.age > 70 ? .03 : .085).normalize().scale(sp); }
		Vec3 to = r.p.add(r.v); BlockPos b = BlockPos.containing(to); boolean wall = r.lv.isLoaded(b) && !r.lv.getBlockState(b).getCollisionShape(r.lv, b).isEmpty();
		for (Projectile q : r.lv.getEntitiesOfClass(Projectile.class, new AABB(r.p, to).inflate(1.1), q -> q.getOwner() instanceof ServerPlayer)) { q.discard(); burst(r.lv, r.p, 0, 0, r.color, r.by); if (q.getOwner() instanceof ServerPlayer p) p.sendOverlayMessage(Component.literal("Rocket shot down!").withColor(0xFFE08A)); return false; }
		if (wall || !r.lv.getEntitiesOfClass(LivingEntity.class, new AABB(r.p, to).inflate(.6), UfoWar::target).isEmpty()) { burst(r.lv, wall ? r.p : to, 3.4, r.dmg, r.color, r.by); return false; }
		r.p = to; r.d.setPos(to); double flat = r.v.horizontalDistance(); r.d.setYRot((float) Math.toDegrees(Math.atan2(-r.v.x, r.v.z)) + 180); r.d.setXRot((float) Math.toDegrees(Math.atan2(r.v.y, flat)));
		Ufos.puff(r.lv, Ufos.dust(r.color, 1.5f), to.subtract(r.v), 2, .06, .06, 0); if (now() % 2 == 0) Ufos.puff(r.lv, ParticleTypes.SMOKE, to.subtract(r.v), 1, .05, .05, .01); if (r.age % 8 == 0) Ufos.sound(r.lv, to, "block.note_block.bit", .9f, 1.7f);
		return true;
	}
	/** who a Vorn's blast is meant for: you, and yours */
	private static boolean target(LivingEntity e) { return e.isAlive() && (e instanceof ServerPlayer p && Ufos.fair(p) || e instanceof TamableAnimal f && net.blackmarket.companion.Followers.isPackFollower(f) && f.getOwner() instanceof ServerPlayer && !f.entityTags().contains("bm.rmpet")); }
	private static void burst(ServerLevel lv, Vec3 at, double r, double dmg, int color, Entity by) {
		Ufos.puff(lv, ParticleTypes.EXPLOSION, at, r > 4 ? 5 : r > 0 ? 2 : 1, r * .3, r * .2, 0); Ufos.puff(lv, Ufos.dust(color, 2.4f), at, r > 0 ? 34 : 12, r * .35, r * .3, 0); Ufos.puff(lv, ParticleTypes.ELECTRIC_SPARK, at, r > 0 ? 18 : 8, .5, .4, .4); Ufos.sound(lv, at, "entity.generic.explode", r > 4 ? 3f : 1.7f, r > 4 ? .7f : 1.15f);
		if (r <= 0) return;
		for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(r + 1), UfoWar::target)) {
			double d = Math.max(0, e.getBoundingBox().getCenter().distanceTo(at) - e.getBbWidth() * .5); if (d > r) continue;
			hurt(lv, by, e, dmg * (1 - .55 * d / r)); Vec3 k = e.position().subtract(at).multiply(1, 0, 1); if (k.lengthSqr() > .01 && !Axiom.is(e)) { k = k.normalize().scale(.45); e.push(k.x, .28, k.z); e.needsSync = true; }
		}
	}
	/** hard mode: past the armor, all of it */
	private static void hurt(ServerLevel lv, Entity by, LivingEntity t, double n) {
		DamageSource s = Shadows.hard(lv.getServer()) ? lv.damageSources().source(ResourceKey.create(Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath("bm", "sunder")), by, by) : lv.damageSources().explosion(by, by); t.hurtServer(lv, s, (float) n);
	}

	// ================================================================ the cannon
	/** its spot's marked on the ground for a second and three quarters: be somewhere else */
	private static void cannon(ServerLevel lv, Entity by, LivingEntity at, String brood, double r, double dmg) {
		Vec3 g = new Vec3(at.getX() + at.getDeltaMovement().x * 6, at.getY(), at.getZ() + at.getDeltaMovement().z * 6); double y = g.y; for (int i = 0; i < 24 && lv.getBlockState(BlockPos.containing(g.x, y - .1, g.z)).getCollisionShape(lv, BlockPos.containing(g.x, y - .1, g.z)).isEmpty(); i++) y--; Vec3 m = new Vec3(g.x, y + .15, g.z); if (at.getY() - y > 14) m = at.position(); final Vec3 mark = m; int c = Ufos.COLOR.get(brood);
		Ufos.sound(lv, mark, "block.beacon.power_select", 2f, .5f);
		for (int t = 0; t < 35; t += 3) { int k = t; Ufos.later(t, () -> { for (int j = 0; j < 4; j++) { double o = r * (1 - k / 90.0); for (int i = -3; i <= 3; i++) { double q = i / 3.0 * o; Ufos.puff(lv, Ufos.dust(c, 1.5f), mark.add(j == 0 ? q : j == 1 ? q : j == 2 ? o : -o, 0, j == 0 ? o : j == 1 ? -o : q), 1, .02, .02, 0); } } if (k % 9 == 0) Ufos.sound(lv, mark, "block.note_block.pling", 1.6f, .6f + k * .03f); if (by.isAlive() && k > 12) Ufos.puff(lv, Ufos.dust(c, 2f), by.position().add(0, by.getBbHeight() * .3, 0), 6, .6, .3, 0); }); }
		Ufos.later(35, () -> { if (!by.isAlive()) return; Vec3 a = by.position().add(0, by.getBbHeight() * .3, 0), d = mark.subtract(a); int n = (int) Math.min(90, d.length() * 1.6); for (int i = 1; i < n; i++) Ufos.puff(lv, Ufos.dust(i % 3 == 0 ? 0xFFFFFF : c, 2.6f), a.add(d.scale(i / (double) n)), 2, .1, .1, 0); Ufos.sound(lv, a, "entity.warden.sonic_boom", 2.4f, 1.3f); burst(lv, mark, r, dmg, c, by); });
	}

	// ================================================================ what each of them does with them
	static boolean prey(Phantom f) { return !f.level().getEntitiesOfClass(TamableAnimal.class, f.getBoundingBox().inflate(80), Axiom::is).isEmpty(); }
	static void arms(ServerLevel lv, Phantom f, Ufos.Fly x) {
		ServerPlayer p = Ufos.near(lv, f.position(), 46, true); if (p == null) { x.lock = 0; return; } Vec3 mid = f.position().add(0, f.getBbHeight() * .4, 0); LivingEntity at = p.getRootVehicle() instanceof LivingEntity v && v != p && target(v) ? v : p; boolean gone = f.entityTags().contains("bm.nullified");
		if (gone) return;
		if (--x.rock <= 0) {
			int n = switch (x.kind) { case "vm" -> 4; case "va" -> 3; case "vw" -> 2; default -> 1; }; double dmg = switch (x.kind) { case "vm" -> 9; case "va" -> 9; case "vw" -> 7; default -> 5; }; x.rock = switch (x.kind) { case "vm" -> 130; case "va", "vw" -> 150; default -> 230; } + Ufos.rnd(60);
			for (int i = 0; i < n; i++) { int q = i; Ufos.later(i * 6, () -> { if (f.isAlive() && at.isAlive()) rocket(lv, f, f.position().add((q % 2 == 0 ? 1 : -1) * f.getBbWidth() * .4, f.getBbHeight() * .35, 0), at, x.brood, dmg); }); }
		}
		if (!x.kind.equals("vs") && --x.can <= 0) { x.can = (x.kind.equals("vm") ? 190 : 240) + Ufos.rnd(80); cannon(lv, f, at, x.brood, x.kind.equals("vm") ? 4.6 : 3.4, x.kind.equals("vm") ? 15 : 11); }
		if (x.kind.equals("va")) lock(lv, f, x, mid);
	}
	private static void lock(ServerLevel lv, Phantom f, Ufos.Fly x, Vec3 mid) {
		int c = Ufos.COLOR.get(x.brood);
		if (x.lock < 0) { x.lock++; return; }                       // (between one and the next)
		if (x.prey == null || !x.prey.isAlive() || x.prey.level() != lv || x.prey.distanceTo(f) > 60) {
			boolean first = x.prey == null; x.prey = null; x.lock = 0; double bd = 56; for (TamableAnimal a : lv.getEntitiesOfClass(TamableAnimal.class, f.getBoundingBox().inflate(56), Axiom::is)) if (target(a) && a.distanceTo(f) < bd) { bd = a.distanceTo(f); x.prey = a; }
			if (x.prey == null) return; if (first) { Axiom.seen(x.prey); if (x.prey.getOwner() instanceof ServerPlayer o) o.sendSystemMessage(Component.literal("A Vorn Siegebreaker is hunting Axiom. Break its line of sight, or raise his forcefield, before its pulse fires.").withColor(c)); }
		}
		Vec3 to = x.prey.getBoundingBox().getCenter(); boolean sees = lv.clip(new net.minecraft.world.level.ClipContext(mid, to, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, f)).getType() == net.minecraft.world.phys.HitResult.Type.MISS;
		if (!sees) { if (x.lock > 0) { x.lock = -50; Ufos.sound(lv, to, "block.beacon.deactivate", 1.4f, 1.4f); if (x.prey.getOwner() instanceof ServerPlayer o) o.sendOverlayMessage(Component.literal("Lock broken!").withColor(0x9AF0A0)); } return; }
		x.lock++; if (x.lock % 3 == 0) { Vec3 d = to.subtract(mid); int n = (int) (d.length() * .9); for (int i = 1; i < n; i++) Ufos.puff(lv, Ufos.dust(x.lock > 34 && x.lock % 6 < 3 ? 0xFFFFFF : c, x.lock > 34 ? 1.4f : .8f), mid.add(d.scale(i / (double) n)), 1, 0, 0, 0); }
		if (x.lock % 10 == 1) Ufos.sound(lv, to, "block.note_block.bit", 1.6f, .7f + x.lock * .02f);
		if (x.lock < 50) return;
		x.lock = -220 - Ufos.rnd(120); Ufos.sound(lv, mid, "entity.warden.sonic_boom", 3f, .6f); Ufos.sound(lv, to, "entity.lightning_bolt.impact", 2f, .6f); Ufos.puff(lv, ParticleTypes.SONIC_BOOM, to, 1, 0, 0, 0);
		// (the bigger he is, the harder it takes him: his great form's what it was built for)
		boolean mega = Axiom.great(x.prey, true); if (!Axiom.pulse(x.prey, mega ? 60 : 45, mega ? 200 : 140, mega ? .16f : .12f)) { if (x.prey.getOwner() instanceof ServerPlayer o) o.sendOverlayMessage(Component.literal("The forcefield took the pulse!").withColor(0x9AF0A0)); }
	}

	// ================================================================ the battle
	private static final class Dog { ServerLevel lv; Vec3 p, v; String kind, side; boolean vorn, leave; float hp, scale, yaw, lean; int cool = 30 + Ufos.rnd(40), age, by; Dog foe; Display.ItemDisplay d; Entity home; ServerPlayer last; }
	private static final List<Dog> DOGS = new ArrayList<>(); private static int forced; private static final Map<java.util.UUID, Integer> SHOTDOWN = new HashMap<>();
	private static Dog dog(ServerLevel lv, Entity home, boolean vorn) {
		Dog x = new Dog(); x.lv = lv; x.home = home; x.vorn = vorn; boolean big = Ufos.rnd(4) == 0; x.kind = vorn ? big ? "vw" : "vs" : big ? "dc" : "ds"; x.side = Ufos.any(vorn ? Ufos.BROOD : new String[] { "tide", "sun", "rose" }); x.scale = vorn ? big ? 3f : 2.6f : big ? 2.6f : 2.3f; x.hp = big ? 60 : 30;
		double a = Ufos.rnd(0, 6.28); x.p = home.position().add(Math.cos(a) * 85, Ufos.rnd(14, 44), Math.sin(a) * 85); if (!lv.isLoaded(BlockPos.containing(x.p))) return null; x.v = home.position().subtract(x.p).multiply(1, 0, 1).normalize().scale(.6); x.yaw = Ufos.yaw(x.p, home.position()); x.d = Ufos.part(lv, x.p, "ufo_" + x.kind + "_" + x.side, x.scale, true); DOGS.add(x); return x;
	}
	static void force(ServerPlayer p) { forced = now() + 1200; net.minecraft.world.entity.Marker m = net.minecraft.world.entity.EntityTypes.MARKER.create(p.level(), net.minecraft.world.entity.EntitySpawnReason.COMMAND); m.setPos(p.position()); FORCE = m; }
	private static Entity FORCE;
	private static void muster(MinecraftServer s, boolean inv) {
		List<Entity> homes = new ArrayList<>(); if (now() < forced && FORCE != null) homes.add(FORCE);
		if (inv) for (Entity h : Present.watched("bm.xholo")) if (h.level() instanceof ServerLevel lv && Ufos.near(lv, h.position(), 130, false) != null && Present.watched("bm.dread_core").stream().noneMatch(d -> d.level() == lv && d.distanceTo(h) < 10)) homes.add(h);
		for (Entity h : homes) { ServerLevel lv = (ServerLevel) h.level(); for (boolean vorn : new boolean[] { true, false }) { long n = DOGS.stream().filter(x -> x.home == h && x.vorn == vorn && !x.leave).count(); if (n < 5 && Ufos.rnd(n < 2 ? 2 : 5) == 0) dog(lv, h, vorn); } }
		for (Dog x : DOGS) if (!homes.contains(x.home)) x.leave = true;
	}
	private static boolean fight(Dog x) {
		x.age++; if (x.d == null || x.d.isRemoved() || !x.lv.isLoaded(BlockPos.containing(x.p))) return false;
		if (x.leave) { x.v = x.v.multiply(.98, 1, .98).add(0, .02, 0); x.p = x.p.add(x.v); x.d.setPos(x.p); if (++x.by > 130) return false; draw(x, 0); return true; }
		if (x.foe == null || x.foe.hp <= 0 || x.foe.leave || !DOGS.contains(x.foe) || Ufos.rnd(400) == 0) { x.foe = null; double bd = 1e9; for (Dog o : DOGS) if (o.vorn != x.vorn && o.lv == x.lv && !o.leave && o.hp > 0) { double d = o.p.distanceToSqr(x.p) * Ufos.rnd(.6, 1.4); if (d < bd) { bd = d; x.foe = o; } } }
		// (after its tail, not its nose; not too far from home; never into the ground, nor each other)
		Vec3 home = x.home.position().add(0, 28, 0), want = x.foe != null ? x.foe.p.subtract(x.foe.v.scale(14)).subtract(x.p) : home.subtract(x.p).add(Math.sin(now() * .03 + x.cool) * 30, 0, Math.cos(now() * .03 + x.cool) * 30);
		if (x.p.subtract(home).horizontalDistance() > 70) want = home.subtract(x.p); double low = Math.max(Ufos.floor(x.lv, x.p.x, x.p.z), x.home.getY()) + 13; if (x.p.y < low) want = want.add(0, 40, 0); if (x.p.y > low + 48) want = want.add(0, -40, 0);
		for (Dog o : DOGS) if (o != x && o.lv == x.lv && o.p.distanceToSqr(x.p) < 40) want = want.add(x.p.subtract(o.p).scale(6));
		double top = x.kind.equals("vs") || x.kind.equals("ds") ? .92 : .62; Vec3 v = x.v.add(want.normalize().scale(x.kind.equals("vs") || x.kind.equals("ds") ? .055 : .035)); if (v.length() > top) v = v.normalize().scale(top); if (v.length() < .3) v = v.normalize().scale(.3); float was = x.yaw; x.v = v; x.p = x.p.add(v); x.d.setPos(x.p); x.yaw = Ufos.ease(x.yaw, Ufos.yaw(Vec3.ZERO, v), .25f); draw(x, net.minecraft.util.Mth.wrapDegrees(x.yaw - was));
		if (--x.cool <= 0 && x.foe != null) {
			Vec3 to = x.foe.p.subtract(x.p); double d = to.length();
			if (d < 38 && to.normalize().dot(v.normalize()) > .55) {
				boolean hit = Ufos.rnd(100) < 46, heavy = x.kind.equals("vw") && Ufos.rnd(3) == 0; x.cool = heavy ? 60 : 16 + Ufos.rnd(26); Vec3 end = hit ? x.foe.p : x.foe.p.add(Ufos.rnd(-3, 3), Ufos.rnd(-2, 2), Ufos.rnd(-3, 3)); Ufos.shot(x.lv, x.p, end, Ufos.COLOR.get(x.side));
				if (hit) { x.foe.hp -= heavy ? 22 : x.kind.equals("vw") || x.kind.equals("dc") ? 9 : 6; Ufos.puff(x.lv, ParticleTypes.LARGE_SMOKE, x.foe.p, 4, .5, .3, .03); } if (heavy) burst(x.lv, end, 0, 0, Ufos.COLOR.get(x.side), x.home);
			} else x.cool = 6;
		}
		if (x.hp < 14 && now() % 3 == 0) Ufos.puff(x.lv, ParticleTypes.LARGE_SMOKE, x.p, 2, .3, .2, .02);
		if (x.vorn && now() % 2 == 0) for (Projectile q : x.lv.getEntitiesOfClass(Projectile.class, new AABB(x.p, x.p).inflate(x.scale * .9), q -> q.getOwner() instanceof ServerPlayer)) { x.last = (ServerPlayer) q.getOwner(); x.hp -= 16; q.discard(); Ufos.puff(x.lv, ParticleTypes.CRIT, x.p, 14, .6, .4, .3); x.last.playSound(net.minecraft.sounds.SoundEvents.ARROW_HIT_PLAYER, .7f, 1.3f); }
		if (x.hp > 0) return true;
		fall(x); return false;
	}
	private static void draw(Dog x, float turn) { x.lean += (Math.max(-.6f, Math.min(.6f, turn * .06f)) - x.lean) * .2f; if (now() % 2 == 0) Ufos.shape(x.d, (float) Math.toRadians(x.yaw + 180), x.lean, (float) (Math.PI / 2 - Math.toRadians(x.yaw)), x.scale, 0); }
	private static void fall(Dog x) {
		Ufos.Wreck w = new Ufos.Wreck(); w.lv = x.lv; w.mark = x.vorn ? "v" : "d"; w.color = Ufos.COLOR.get(x.side); w.size = x.kind.equals("vw") || x.kind.equals("dc") ? 2 : 1; w.half = x.scale * .18; w.hull.add(Ufos.bit(x.d, x.p, x.v.multiply(.5, 0, .5).add(0, .06, 0), (float) Math.toRadians(x.yaw + 180), x.scale, w.size)); x.d = null; Ufos.WRECKS.add(w); Ufos.boom(w, x.p, .6f);
		if (x.last == null || x.last.isRemoved()) return; ServerPlayer p = x.last; String[] c = { "xenite_green", "xenite_violet", "xenite_cyan" }; for (int i = 0; i < w.size; i++) Ufos.run(x.lv, p.position(), "loot give " + p.getStringUUID() + " loot bm:items/" + Ufos.any(c)); int n = SHOTDOWN.merge(p.getUUID(), 1, Integer::sum);
		p.sendOverlayMessage(Component.literal("Vorn ship down! " + n + " tonight").withColor(0x9AF0A0)); if (n == 5) { p.sendSystemMessage(Component.literal("The Donadian pilots cheer over the radio, and send down a skiff part.").withColor(0x5AE8D8)); Ufos.run(x.lv, p.position(), "loot give " + p.getStringUUID() + " loot bm:gv/skiff_part"); }
	}

	// ================================================================ a Dreadnought's guards
	private static final int AT_ONCE = 4, WATCH = 8, PEACE = 12000; private static final String GUARD = "bm.ufg";
	private static final class Post { int left = WATCH, peace, next = 60; final Set<Phantom> up = Collections.newSetFromMap(new IdentityHashMap<>()); }
	private static final Map<BlockPos, Post> POSTS = new HashMap<>();
	private static void guards() {
		for (Entity h : Present.watched("bm.dread_core")) {
			if (!(h.level() instanceof ServerLevel lv) || !h.isAlive()) continue; Post x = POSTS.computeIfAbsent(h.blockPosition(), k -> new Post()); x.up.removeIf(f -> !f.isAlive() || f.isRemoved());
			ServerPlayer p = Ufos.near(lv, h.position(), 120, true);
			if (p == null) { if (Ufos.near(lv, h.position(), 170, false) == null) { for (Phantom f : x.up) { x.left++; for (Entity q : List.copyOf(f.getPassengers())) q.discard(); f.discard(); } x.up.clear(); x.left = Math.min(WATCH, x.left); } continue; }
			if (x.peace > 0) { x.peace -= 20; if (x.peace <= 0) x.left = WATCH; continue; }
			if (x.left <= 0 && x.up.isEmpty()) { x.peace = PEACE; p.sendSystemMessage(Component.literal("The last of the Dreadnought's patrol is down. The sky's clear for a while.").withColor(0x9AF0A0)); continue; }
			if (x.left <= 0 || x.up.size() >= AT_ONCE || (x.next -= 20) > 0) continue; x.next = 160 + Ufos.rnd(200);
			if (launch(lv, h, p, x)) { if (x.left == WATCH - 1) p.sendSystemMessage(Component.literal("The Dreadnought has seen you. Its patrol is launching.").withColor(0xFF6A4A)); }
		}
	}
	private static boolean launch(ServerLevel lv, Entity h, ServerPlayer p, Post x) {
		Vec3 out = p.position().subtract(h.position()).multiply(1, 0, 1); out = out.lengthSqr() < 1 ? new Vec3(1, 0, 0) : out.normalize(); Vec3 at = null;
		for (int i = 0; i < 12 && at == null; i++) { double a = Ufos.rnd(-1.4, 1.4), r = Ufos.rnd(24, 40); Vec3 q = p.position().add(out.yRot((float) a).scale(-r)); q = new Vec3(q.x, Math.max(Ufos.floor(lv, q.x, q.z), p.getY()) + Ufos.rnd(12, 20), q.z); if (lv.isLoaded(BlockPos.containing(q)) && lv.noCollision(new AABB(q, q).inflate(4, 2, 4))) at = q; }
		if (at == null) return false; Vec3 from = at; Set<Entity> had = Collections.newSetFromMap(new IdentityHashMap<>()); had.addAll(Present.watched("bm.vsauc")); Ufos.run(lv, from, "function bm:p32/spawn/saucer"); boolean ok = false;
		for (Phantom f : lv.getEntitiesOfClass(Phantom.class, new AABB(from, from).inflate(4), q -> q.entityTags().contains("bm.vsauc") && !had.contains(q))) { Ufos.next = Ufos.rnd(100) < (prey(f) ? 18 : 4) ? "va" : Ufos.rnd(100) < 26 ? "vw" : "vs"; f.addTag(GUARD); Ufos.dress(f, true); f.setTarget(p); x.up.add(f); x.left--; ok = true; }
		Ufos.next = null; if (ok) { Ufos.puff(lv, ParticleTypes.REVERSE_PORTAL, from, 40, 1.5, .8, .1); Ufos.sound(lv, from, "block.beacon.activate", 2.4f, .6f); } return ok;
	}
	static void lost(Phantom f, Entity by) { for (Post x : POSTS.values()) x.up.remove(f); }
	static void guard(ServerPlayer p) { for (Entity h : Present.watched("bm.dread_core")) if (h.level() == p.level() && h.distanceTo(p) < 200) { Post x = POSTS.computeIfAbsent(h.blockPosition(), k -> new Post()); x.peace = 0; x.left = WATCH; x.next = 0; } }

	static void tick(MinecraftServer s, boolean inv) {
		for (Rocket r : List.copyOf(ROCKETS)) if (!fly(r)) { ROCKETS.remove(r); if (r.d != null) r.d.discard(); }
		if (now() % 20 == 11) { muster(s, inv); guards(); if (!inv && now() >= forced && !SHOTDOWN.isEmpty() && DOGS.isEmpty()) SHOTDOWN.clear(); }
		for (Dog x : List.copyOf(DOGS)) if (!fight(x)) { DOGS.remove(x); if (x.d != null) x.d.discard(); }
	}
	static void stopping() { for (Rocket r : ROCKETS) if (r.d != null) r.d.discard(); ROCKETS.clear(); for (Dog x : DOGS) if (x.d != null) x.d.discard(); DOGS.clear(); for (Post x : POSTS.values()) for (Phantom f : x.up) if (!f.isRemoved()) { for (Entity q : List.copyOf(f.getPassengers())) q.discard(); f.discard(); } POSTS.clear(); }
}
