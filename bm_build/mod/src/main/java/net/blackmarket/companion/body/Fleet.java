package net.blackmarket.companion.body;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.blackmarket.companion.life.Axiom;
import net.blackmarket.companion.life.Bonds;
import net.blackmarket.companion.life.Foes;
import net.blackmarket.companion.life.Heirlooms;
import net.blackmarket.companion.life.Roster;
import net.blackmarket.companion.life.Shadows;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 7.2: ZIB'S FLEET. The owner: "Having Zib active on an invasion night will signal Donadian UFOs to help in combat (they can crash and respond with a cooldown). He can also signal them to help anytime once he's tier 3. These Donadian ships can be stood on as moving combat platforms. And they get more powerful if
 * Donado is also out with Zib. They may let your followers right on top to escort them if you're flying or if they need to reach an airborne target. Zib's level 100 item let's you summon the fleet without needing him out", "Ensure Zib has a menu option to disable the fleet entirely, only have it active on invasion
 * nights, or have it active at all times (as long as they have space to spawn. They won't spawn in caves)".
 * A ship's a display and, on top of it, a box to stand on (named "bm.deck", as Axiom's back is: SeatMixin); whoever stands there is carried by their own client (client Decks). Sneak on it and it goes where you look; else it goes after what you're fighting. Never saved.
 */
public final class Fleet {
	private Fleet() {}
	private static final double HALF = 2.55, TOP = 0.02; private static final float SIZE = 5.1f; private static final String[] PAINT = { "tide", "sun", "rose" };
	private static final class Craft { ServerLevel lv; Vec3 p, v = Vec3.ZERO; float yaw, lean, hp, max; String paint; Display.ItemDisplay d; Interaction deck; final UfoWar.Hop hop = new UfoWar.Hop(); int cool = 40, hurt, leave, slot, near, age, empty; LivingEntity at; final Map<TamableAnimal, Interaction> crew = new HashMap<>(); boolean told; }
	private static final class Wing { final List<Craft> ships = new ArrayList<>(); int till, rest, next, dark, minute, look; boolean don, hello; }
	private static final Map<UUID, Wing> WINGS = new HashMap<>();
	private static int now() { return Ufos.now; }
	private static void tell(ServerPlayer p, String s) { p.sendOverlayMessage(Component.literal(s).withColor(0x5AE8D8)); }

	// ================================================================ who's there, and what they may do
	private static TamableAnimal out(ServerPlayer p, String key) { for (TamableAnimal f : p.level().getEntitiesOfClass(TamableAnimal.class, p.getBoundingBox().inflate(64), f -> f.getOwner() == p && f.isAlive() && !f.entityTags().contains("bm.rmpet") && !f.entityTags().contains("bm.ffpet"))) { for (String t : f.entityTags()) if (t.equals(key)) return f; } return null; }
	private static boolean zib(ServerPlayer p) { return out(p, "bm.zibpet") != null; }
	private static boolean honored(ServerPlayer p) { return Shadows.honors(p, "zib") >= 3; }
	private static boolean night() { return Ufos.invasion(); }
	/** 0: never; 1: invasion nights; 2: whenever he's out */
	private static int mode(ServerPlayer p) { return Bonds.of(p.getUUID(), "zib").beats.getOrDefault("fleet", 1); }
	public static String modeName(ServerPlayer p) { return switch (mode(p)) { case 0 -> "Fleet: Off"; case 2 -> "Fleet: Always"; default -> "Fleet: Invasion nights"; }; }
	public static String modeTip(ServerPlayer p) { return switch (mode(p)) { case 0 -> "The fleet never comes by itself. Click for invasion nights."; case 2 -> "The fleet comes whenever Zib is out under open sky. Click to turn it off."; default -> "The fleet comes on invasion nights while Zib is out. Click for always" + (honored(p) ? "." : " (needs all of Zib's honors at tier 3)."); }; }
	public static void turn(ServerPlayer p) { int m = (mode(p) + 1) % 3; if (m == 2 && !honored(p)) { m = 0; tell(p, "Always needs all of Zib's honors at tier 3."); } Bonds.of(p.getUUID(), "zib").beats.put("fleet", m); Bonds.touch(); if (m == 0) dismiss(p); }
	public static String how(ServerPlayer p) { return honored(p) ? "Call Donadian ships to fight beside you for 3 minutes, under open sky." : "On invasion nights now. Any time, once all of Zib's honors are tier 3."; }
	public static boolean any(ServerPlayer p) { Wing w = WINGS.get(p.getUUID()); return w != null && w.ships.stream().anyMatch(c -> c.leave == 0); }
	private static boolean sky(ServerPlayer p) { return p.level().canSeeSky(BlockPos.containing(p.getX(), p.getEyeY() + .6, p.getZ())); }

	/** (his page, and his beacon) */
	public static boolean signal(ServerPlayer p, boolean beacon) {
		Wing w = WINGS.computeIfAbsent(p.getUUID(), k -> new Wing());
		if (!beacon && mode(p) == 0) { tell(p, "The fleet is turned off."); return false; }
		if (!beacon && !zib(p)) { tell(p, "Zib has to be with you."); return false; }
		if (!beacon && !night() && !honored(p)) { tell(p, "Zib can only call them on invasion nights until all of his honors are tier 3."); return false; }
		if (any(p)) { if (board(p)) return true; tell(p, "The fleet is here already."); return false; }
		if (now() < w.rest) { tell(p, "The fleet is refueling: " + (w.rest - now()) / 20 + " seconds."); return false; }
		if (!sky(p)) { tell(p, "The fleet can't reach you here. Get under open sky."); return false; }
		w.till = now() + 3600; w.rest = now() + 3600 + 3600; w.next = now() + 20; w.hello = false; Ufos.sound(p.level(), p.position(), "block.beacon.activate", 1.4f, 1.6f); Ufos.puff(p.level(), Ufos.dust(0x5AE8D8, 2), p.position().add(0, 3, 0), 40, .1, 2, 0); tell(p, "Signal sent. The fleet is on its way!"); return true;
	}
	public static void dismiss(ServerPlayer p) { Wing w = WINGS.get(p.getUUID()); if (w == null) return; w.till = 0; w.dark = 1200; for (Craft c : w.ships) go(c); }
	static void force(ServerPlayer p) { Wing w = WINGS.computeIfAbsent(p.getUUID(), k -> new Wing()); w.till = now() + 3600; w.next = 0; w.dark = 0; }
	private static void go(Craft c) { if (c.leave == 0) c.leave = 1; }
	/** up onto the nearest */
	public static boolean board(ServerPlayer p) {
		Wing w = WINGS.get(p.getUUID()); Craft b = null; double bd = 64; if (w != null) for (Craft c : w.ships) if (c.leave == 0 && c.lv == p.level() && c.p.distanceTo(p.position()) < bd) { bd = c.p.distanceTo(p.position()); b = c; }
		if (b == null) return false; p.stopRiding(); ServerLevel lv = p.level(); Ufos.puff(lv, ParticleTypes.END_ROD, p.position().add(0, 1, 0), 24, .3, .8, .05); p.connection.teleport(b.p.x, b.p.y + TOP + .05, b.p.z, p.getYRot(), Math.min(20, p.getXRot())); p.resetFallDistance(); Ufos.sound(lv, b.p, "entity.illusioner.mirror_move", 1.2f, 1.4f); return true;
	}
	/** a blast of the Vorn's: it's no different for them */
	static void blast(ServerLevel lv, Vec3 at, double r, double dmg) { for (Wing w : WINGS.values()) for (Craft c : w.ships) if (c.lv == lv && c.p.distanceTo(at) < r + 2) c.hp -= dmg; }
	/** anybody aboard it, their feet on the deck */
	private static boolean on(Craft c, Entity q) { return q.level() == c.lv && Math.abs(q.getX() - c.p.x) < HALF + .4 && Math.abs(q.getZ() - c.p.z) < HALF + .4 && q.getY() > c.p.y - .7 && q.getY() < c.p.y + 3.2; }

	// ================================================================ his bond (he's no page of his own: it's kept here)
	public static String bond(ServerPlayer p) { int l = Roster.bondLevel(Bonds.of(p.getUUID(), "zib").pts); return l >= 100 ? "Bond 100. The mothership knows your voice." : "Bond " + l + " of 100. Time together and Vorn ships shot down bring you closer."; }
	private static void closer(ServerPlayer p, int n) {
		TamableAnimal z = out(p, "bm.zibpet"); if (z == null) return; Bonds.Memo m = Bonds.of(p.getUUID(), "zib"); int a = Roster.bondLevel(m.pts); Bonds.gain(p.getUUID(), "zib", n); Bonds.touch(); int b = Roster.bondLevel(m.pts); if (b > a) { p.sendSystemMessage(Component.literal("Your bond with Zib is now level " + b + ".").withColor(0x3AD8C8)); Ufos.puff(p.level(), ParticleTypes.HEART, z.position().add(0, 1.6, 0), 8, .4, .3, 0); }
		if (b >= 100) Heirlooms.reach(p, z, "zib", "Zib", 0x3AD8C8);
	}
	/** (UfoWar.lost: one of the Vorn's is down) */
	static void downed(Phantom f, String kind) { for (Entity q : f.level().players()) if (q instanceof ServerPlayer p && p.distanceTo(f) < 90) closer(p, switch (kind) { case "vm", "ve", "va" -> 200; case "vw" -> 30; default -> 12; }); }

	// ================================================================ ships
	private static Craft arrive(ServerPlayer p, Wing w) {
		ServerLevel lv = p.level(); double a = Ufos.rnd(0, 6.28); Vec3 at = p.position().add(Math.cos(a) * 52, 0, Math.sin(a) * 52); at = new Vec3(at.x, Math.max(Ufos.floor(lv, at.x, at.z), p.getY()) + 30, at.z); if (!lv.isLoaded(BlockPos.containing(at))) return null;
		Craft c = new Craft(); c.lv = lv; c.p = at; c.paint = PAINT[w.ships.size() % 3]; c.max = c.hp = w.don ? 180 : 110; c.yaw = Ufos.yaw(at, p.position()); boolean[] used = new boolean[4]; for (Craft o : w.ships) used[o.slot] = true; while (c.slot < 3 && used[c.slot]) c.slot++;
		c.d = Ufos.part(lv, at, "ufo_dg_" + c.paint, SIZE, true); c.deck = box(lv, at, (float) (HALF * 2), .5f, "bm.deck", -.5 + TOP); w.ships.add(c); Ufos.sound(lv, p.position(), "block.beacon.power_select", 1.2f, 1.8f); return c;
	}
	private static Interaction box(ServerLevel lv, Vec3 at, float wide, float high, String name, double up) {
		var i = net.minecraft.world.entity.EntityTypes.INTERACTION.create(lv, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED); if (i == null) return null; var n = new net.minecraft.nbt.CompoundTag(); n.putFloat("width", wide); n.putFloat("height", high); i.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, lv.registryAccess(), n));
		i.setPos(at.x, at.y + up, at.z); if (!name.isEmpty()) i.setCustomName(Component.literal(name)); i.addTag(Ufos.TMP); Ufos.MINE.add(i); return lv.addFreshEntity(i) ? i : null;
	}
	private static LivingEntity foe(ServerPlayer p, Craft c) {
		LivingEntity b = null; double bd = 44; for (LivingEntity e : c.lv.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(44), e -> Foes.foe(e, p))) {
			boolean busy = e == p.getLastHurtMob() || e == p.getLastHurtByMob() || e instanceof Mob m && (m.getTarget() == p || m.getTarget() instanceof TamableAnimal t && t.getOwner() == p) || e.entityTags().contains("bm.vsauc"); if (!busy) continue; double d = e.distanceTo(p) - (e.entityTags().contains("bm.vsauc") ? 10 : 0) - (e == p.getLastHurtMob() ? 14 : 0) + (e == c.at ? -4 : 0); if (d < bd) { bd = d; b = e; } }
		return b;
	}
	/** true: still with us */
	private static boolean fly(ServerPlayer p, Wing w, Craft c, int i) {
		if (c.d == null || c.d.isRemoved() || c.deck == null || c.deck.isRemoved() || c.lv != p.level() || !c.lv.isLoaded(BlockPos.containing(c.p))) return false;
		c.age++; ServerPlayer top = null; for (ServerPlayer q : c.lv.players()) if (!q.isSpectator() && !q.isPassenger() && on(c, q)) { q.connection.resetFlyingTicks(); q.resetFallDistance(); if (top == null || q == p) top = q; }
		if (c.leave > 0) { if (c.leave == 1) unload(c); c.leave++; boolean wait = top != null && c.leave < 160; if (top != null && c.leave == 3) tell(top, "This ship is leaving. Hop off!"); c.v = wait ? c.v.scale(.7).add(0, c.p.y > Ufos.floor(c.lv, c.p.x, c.p.z) + 3 ? -.12 : 0, 0) : c.v.scale(.96).add(0, .05, 0); c.p = c.p.add(c.v); place(c); return c.leave < (top != null || wait ? 300 : 240) && c.p.y < p.getY() + 130; }
		if ((now() + i * 3) % 8 == 0) c.at = foe(p, c); if (c.at != null && (!c.at.isAlive() || c.at.isRemoved())) c.at = null; LivingEntity t = c.at;
		double low = Math.max(Ufos.floor(c.lv, c.p.x, c.p.z), -10000) + 3; Vec3 was = c.p;
		if (top != null) {                                                                             // (somebody's aboard: smooth, and where they want it)
			c.hop.to = null; if (!c.told) { c.told = true; tell(top, "You're aboard. Hold sneak to steer where you look."); } c.empty = 0; Vec3 want = Vec3.ZERO;
			if (top.isShiftKeyDown() && top == p) want = p.getLookAngle().scale(.5); else if (t != null) { Vec3 d = t.position().subtract(c.p); double l = d.horizontalDistance(); double k = l > 11 ? .3 : l < 6 ? -.18 : 0; want = d.multiply(1, 0, 1).normalize().scale(k).add(0, clamp((t.getY() + (t.onGround() ? 5 : 1) - c.p.y) * .06, .16), 0); }
			if (c.p.y < low) want = new Vec3(want.x, Math.max(want.y, .16), want.z); c.v = c.v.lerp(want, .12); if (c.v.length() < .004) c.v = Vec3.ZERO; c.p = c.p.add(c.v);
			if (c.v.horizontalDistance() > .06) c.yaw = Ufos.ease(c.yaw, Ufos.yaw(Vec3.ZERO, c.v), .1f);
		} else {
			if (c.told && ++c.empty > 100) c.told = false; Vec3 mid = t != null ? t.position() : p.position(); boolean high = p.isFallFlying() || p.getAbilities().flying || p.getY() > Ufos.floor(c.lv, p.getX(), p.getZ()) + 6;
			double up = UfoWar.over(c.lv, c.p, high || t == null ? p.getY() : t.getY(), high ? 1 : 7) + i * 1.8, far = mid.subtract(c.p).horizontalDistance(); if (!c.crew.isEmpty() && t != null && !t.onGround()) up = Math.max(low, Math.min(p.getY() + 26, t.getY() - .4));
			if (!c.crew.isEmpty() && t != null && t.getY() > Ufos.floor(c.lv, t.getX(), t.getZ()) + 3) { Vec3 d = new Vec3(t.getX() - c.p.x, up - c.p.y, t.getZ() - c.p.z); double l = d.horizontalDistance(); c.hop.to = null; Vec3 want = d.length() < .1 ? Vec3.ZERO : d.normalize().scale(Math.min(.75, d.length() * .2)); if (l < 3.4) want = new Vec3(0, want.y, 0); c.v = c.v.lerp(want, .3); c.p = c.p.add(c.v); }      // (somebody aboard has a blow to land)
			else if (night() && c.age > 60 && far < 40) { final double r0 = 7 + i * 3; c.p = UfoWar.hop(c.lv, c.hop, c.p, up, 1.7, 22, Ufos.COLOR.get(c.paint), () -> { double a = Ufos.rnd(0, 6.28); return new Vec3(mid.x + Math.cos(a) * r0, 0, mid.z + Math.sin(a) * r0); }); }
			else { double a = now() * .012 + i * 2.1, r = t != null ? 9 : 7 + i * 2; Vec3 want = new Vec3(mid.x + Math.cos(a) * r, up, mid.z + Math.sin(a) * r).subtract(c.p); c.v = c.v.lerp(want.length() < .1 ? Vec3.ZERO : want.normalize().scale(Math.min(far > 30 ? 1.7 : .55, want.length() * .09)), .12); c.p = c.p.add(c.v); }
			c.v = c.p.subtract(was); c.yaw = Ufos.ease(c.yaw, t != null ? Ufos.yaw(c.p, t.position()) : c.v.horizontalDistance() > .05 ? Ufos.yaw(Vec3.ZERO, c.v) : c.yaw, .2f);
		}
		place(c); if (now() % 10 == i) aboard(p, w, c, t); riders(p, c, t); guns(p, w, c, t); beamed(p, c);
		// (the Vorn's shots, and anybody's who isn't yours)
		if (now() % 2 == 0) for (Projectile q : c.lv.getEntitiesOfClass(Projectile.class, new AABB(c.p, c.p).inflate(HALF, .8, HALF), q -> !(q.getOwner() instanceof net.minecraft.world.entity.player.Player) && !(q.getOwner() instanceof TamableAnimal))) { c.hp -= 5; Ufos.puff(c.lv, ParticleTypes.ELECTRIC_SPARK, q.position(), 8, .3, .2, .2); q.discard(); }
		if (now() % 45 == i * 7) for (Phantom f : c.lv.getEntitiesOfClass(Phantom.class, new AABB(c.p, c.p).inflate(30), q -> q.entityTags().contains("bm.vsauc") && q.isAlive())) { boolean hit = Ufos.rnd(3) != 0; Vec3 to = c.p.add(Ufos.rnd(-1, 1) * (hit ? 1 : 5), -.3, Ufos.rnd(-1, 1) * (hit ? 1 : 5)); Ufos.shot(c.lv, f.position(), to, 0x8AFF5A); if (hit) c.hp -= 9; break; }
		if (c.hp < c.max * .35 && now() % 3 == 0) Ufos.puff(c.lv, ParticleTypes.LARGE_SMOKE, c.p.add(0, -.4, 0), 2, .9, .1, .02); if (c.hp < c.max && now() % 40 == 0) c.hp = Math.min(c.max, c.hp + 1);
		if (c.hp > 0) return true;
		w.next = now() + 900; if (top != null) for (ServerPlayer q : c.lv.players()) if (on(c, q)) q.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200, 0, true, false, true)); unload(c); crash(c); tell(p, "A fleet ship went down! Another is coming in 45 seconds."); return false;
	}
	private static double clamp(double v, double m) { return Math.max(-m, Math.min(m, v)); }
	private static void place(Craft c) {
		c.d.setPos(c.p); c.deck.setPos(c.p.x, c.p.y - .5 + TOP, c.p.z); c.deck.needsSync = true; c.d.needsSync = true; int k = 0; for (Interaction s : c.crew.values()) { s.setPos(seat(c, k++)); s.needsSync = true; }
		if (now() % 2 == 0) Ufos.shape(c.d, (float) Math.toRadians(c.yaw + 180), 0, 0, SIZE, 0); if (now() % 4 == 0) Ufos.puff(c.lv, Ufos.dust(Ufos.COLOR.get(c.paint), 1.4f), c.p.add(0, -1.3, 0), 2, .5, .1, 0);
	}
	private static Vec3 seat(Craft c, int k) { double a = Math.toRadians(c.yaw) + 2.4 + k * 1.5; return c.p.add(-Math.sin(a) * 1.6, TOP, Math.cos(a) * 1.6); }
	private static void crash(Craft c) {
		Ufos.Wreck w = new Ufos.Wreck(); w.lv = c.lv; w.mark = "d"; w.color = Ufos.COLOR.get(c.paint); w.size = 2; w.half = .7; w.hull.add(Ufos.bit(c.d, c.p, c.v.multiply(.6, 0, .6).add(.05, .08, .05), (float) Math.toRadians(c.yaw + 180), SIZE, 2)); c.d = null; Ufos.WRECKS.add(w); Ufos.boom(w, c.p, .6f);
	}

	// ================================================================ guns
	private static void guns(ServerPlayer p, Wing w, Craft c, LivingEntity t) {
		if (--c.cool > 0 || t == null || t.distanceToSqr(c.p) > 34 * 34) return; Vec3 to = t.getBoundingBox().getCenter(), from = c.p.add(0, -.9, 0);
		if (c.lv.clip(new net.minecraft.world.level.ClipContext(from, to, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty())).getType() != net.minecraft.world.phys.HitResult.Type.MISS) { c.cool = 8; return; }
		c.cool = w.don ? 20 : 30; Ufos.shot(c.lv, from, to, Ufos.COLOR.get(c.paint)); Foes.hit(t, c.lv, p, w.don ? 11 : 7);
		if (w.don && Ufos.rnd(4) == 0) { Ufos.puff(c.lv, ParticleTypes.EXPLOSION, to, 2, .6, .4, 0); Ufos.sound(c.lv, to, "entity.generic.explode", 1, 1.5f); for (LivingEntity e : c.lv.getEntitiesOfClass(LivingEntity.class, new AABB(to, to).inflate(3), e -> e != t && Foes.foe(e, p))) Foes.hit(e, c.lv, p, 7); }      // (Donado's aboard the mothership's radio: they're putting on a show)
	}

	// ================================================================ and followers aboard
	/** you're up in the air, or what they're after is: they get a lift */
	private static void aboard(ServerPlayer p, Wing w, Craft c, LivingEntity t) {
		boolean flying = p.isFallFlying() || p.getAbilities().flying && !p.onGround() || w.ships.stream().anyMatch(o -> on(o, p)) || p.getVehicle() instanceof LivingEntity v && !v.onGround() && p.getY() > Ufos.floor(c.lv, p.getX(), p.getZ()) + 5; boolean air = t != null && t.getY() > Ufos.floor(c.lv, t.getX(), t.getZ()) + 3.5;
		if (!flying && !air) { if (!c.crew.isEmpty() && ++c.near > 5) unload(c); return; } c.near = 0; if (c.crew.size() >= 3) return;
		for (TamableAnimal f : Crew.mine(p, 40)) {
			if (f.isPassenger() || f.isOrderedToSit() || f.isInSittingPose() || f.isNoGravity() || f.isVehicle() && f.getFirstPassenger() instanceof ServerPlayer || Crew.post(f) != null || Axiom.huge(f) || f.entityTags().contains("bm.rmpet") || w.ships.stream().anyMatch(o -> o.crew.containsKey(f)) || !c.lv.canSeeSky(f.blockPosition().above(2))) continue;
			if (Math.abs(f.getY() - (air ? t.getY() : p.getY())) < 3.5) continue;
			Interaction s = box(c.lv, seat(c, c.crew.size()), .1f, .01f, "", 0); if (s == null) return; if (!f.startRiding(s, true, true)) { s.discard(); return; }
			c.crew.put(f, s); Ufos.puff(c.lv, ParticleTypes.END_ROD, f.position().add(0, .6, 0), 12, .3, .5, .04); Ufos.sound(c.lv, c.p, "entity.illusioner.mirror_move", .8f, 1.6f); return;       // (one at a time)
		}
	}
	private static void riders(ServerPlayer p, Craft c, LivingEntity t) {
		for (var e : new ArrayList<>(c.crew.entrySet())) {
			TamableAnimal f = e.getKey(); if (!f.isAlive() || f.isRemoved() || f.getVehicle() != e.getValue()) { e.getValue().discard(); c.crew.remove(f); continue; } f.resetFallDistance();
			// (a blade doesn't reach far: whatever comes alongside gets it)
			if (t != null && t.distanceTo(f) < 6.5 && (now() + f.getId()) % 22 == 0) { f.lookAt(t, 180, 60); f.doHurtTarget(c.lv, t); Ufos.puff(c.lv, ParticleTypes.SWEEP_ATTACK, t.getBoundingBox().getCenter(), 1, .2, .2, 0); }
		}
	}
	private static void unload(Craft c) {
		c.near = 0; for (var e : c.crew.entrySet()) { TamableAnimal f = e.getKey(); if (f.getVehicle() == e.getValue()) f.stopRiding(); e.getValue().discard(); f.resetFallDistance(); if (f.isAlive()) f.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 240, 0, true, false)); } c.crew.clear();
	}
	/** under one, looking up at it, sneaking: up you go */
	private static void beamed(ServerPlayer p, Craft c) {
		Wing w = WINGS.get(p.getUUID()); Vec3 d = c.p.subtract(p.getEyePosition()); if (!p.isShiftKeyDown() || on(c, p) || d.y < 1.5 || d.length() > 26 || d.normalize().dot(p.getLookAngle()) < .94) return;
		if (++w.look % 4 == 0) Ufos.puff(c.lv, Ufos.dust(Ufos.COLOR.get(c.paint), 1.3f), p.position().add(0, 1, 0), 8, .5, .9, 0); if (w.look > 16) { w.look = 0; board(p); }
	}

	static void tick(MinecraftServer s, boolean inv) {
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			if (now() % 1200 == 77 && zib(p)) closer(p, 6); Wing w = WINGS.get(p.getUUID());
			if (now() % 20 == 5) {
				boolean z = zib(p); int m = z ? mode(p) : 0; boolean call = w != null && now() < w.till, want = call || z && (inv && m > 0 || m == 2 && honored(p)); if (w == null) { if (!want) continue; WINGS.put(p.getUUID(), w = new Wing()); w.next = now() + 100; }
				if (w.dark > 0) { w.dark -= 20; want = want && call; } if (!p.isAlive() || p.isSpectator() || p.entityTags().contains("bm.gvp")) want = false; boolean sky = sky(p); w.don = out(p, "bm.donado") != null; w.look = Math.max(0, w.look - 4);
				if (!want) { for (Craft c : w.ships) go(c); w.hello = false; }
				else { if (!sky && w.ships.stream().noneMatch(c -> on(c, p))) { if (++w.minute > 30) for (Craft c : w.ships) go(c); } else w.minute = 0;            // (down a cave: they wait up there half a minute, and come again when you're out)
					if (sky && now() >= w.next && w.ships.stream().filter(c -> c.leave == 0).count() < (w.don ? 3 : 2) && arrive(p, w) != null) { w.next = now() + 60; if (!w.hello) { w.hello = true; p.sendSystemMessage(Component.literal(w.don ? "The Donadian fleet is here, with Donado's own escort!" : "The Donadian fleet is here!").withColor(0x5AE8D8)); p.sendSystemMessage(Component.literal("Look up at a ship and hold sneak to beam aboard.").withColor(0xA8D8D4)); } } }
			}
			if (w == null) continue; int i = 0; for (Craft c : List.copyOf(w.ships)) if (!fly(p, w, c, i++)) { w.ships.remove(c); end(c); }
		}
		for (var e : List.copyOf(WINGS.entrySet())) if (s.getPlayerList().getPlayer(e.getKey()) == null) { e.getValue().ships.forEach(Fleet::end); WINGS.remove(e.getKey()); }
	}
	private static void end(Craft c) { unload(c); if (c.d != null) c.d.discard(); if (c.deck != null) c.deck.discard(); }
	static void stopping() { for (Wing w : WINGS.values()) w.ships.forEach(Fleet::end); WINGS.clear(); }
}
