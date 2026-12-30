package net.blackmarket.companion.life;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.blackmarket.companion.body.Crew;
import net.blackmarket.companion.body.Present;
import net.blackmarket.companion.gear.Kit;
import net.blackmarket.companion.mixin.DisplayAccess;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import com.mojang.math.Transformation;

/**
 * 7.6: THE FERRO, REBUILT. The owner, once the Shadow had taken to wearing everybody: "Suggest a new function for the Ferro since the Shadow has taken its role"; and of what was suggested: "u can rebuild the Ferro as u said, minus pulling in items. Allow it to give a magnetic shield to u and other followers instead of it being worn".
 *   SHIELDS   three plates round you, and round up to three of yours that are near it, whenever there's something after them. They take what's meant for you, till they've had all they can (Guard.hp), and whatever hit them gets the spikes. Broken, they're twenty seconds coming back; let be for six, they mend.
 *   ARMS      what it holds is by who it's fighting: a blade; a hammer, if they're in armor (it goes through it); a shield, if they shoot (it stands between, and sends it back); a whip, for what's up in the air, or getting away.
 *   LEARNED   it still learns whoever of yours stands by it (the pack's: bm:ferro/learned/<who>). It doesn't turn into them any more: it makes what they fight with (SHAPES), and each has something of theirs in it. Picked on its page; or it goes by itself.
 *   ORE       now and then its spikes lean at something good, in the rock near it.
 * The pack still has its rig, its spike ring and its engulf; its lash and its pull are these now (their waits are kept topped up). Kept on you as tags (bm.fes_*, bm.few_*). Art: ferro2_art.py.
 */
public final class Ferro {
	private Ferro() {}
	static final String TAG = "bm.fepet"; private static final int MINE = 16, THEIRS = 12, MEND = 400;
	/** a weapon of somebody's: their name for it; reach, damage, how often; what's theirs in it */
	private record Shape(String who, String name, float reach, float dmg, int every, String how) {}
	static final List<Shape> SHAPES = List.of(
		new Shape("leo", "Leo's Trident", 5, 7, 20, "Longest reach of any."), new Shape("celi", "Celi's Spear", 4.2f, 6, 20, "Slows and chills."), new Shape("demo", "Democratus's Scythe", 3.6f, 6, 26, "Hits everything in front, and withers it."),
		new Shape("dennis", "Dennis's Wrench", 3.2f, 8, 30, "Goes through armor."), new Shape("tul", "Tullius's Harpoon", 9, 6, 34, "Hooks a foe and hauls it in."), new Shape("neighbor", "The Neighbor's Baton", 3.4f, 4, 12, "Quick, and right on the beat."),
		new Shape("capshun", "Mr. Capshun's Pencil", 3.4f, 5, 16, "Scribbles over their eyes."), new Shape("chef", "The Chef's Ladle", 3.2f, 6, 24, "Each hit feeds you a little."), new Shape("lightbringer", "The Lightbringer's Staff", 4, 6, 24, "Twice as hard on the undead."), new Shape("sovereign", "The Sovereign's Sword", 4, 13, 44, "Slow, and very heavy."));
	private static Shape shape(String k) { for (Shape s : SHAPES) if (s.who.equals(k)) return s; return null; }

	private static final class Guard { LivingEntity e; UUID owner; float hp, max; int broken = -1, hit = -9999, free, threat = -9999, flash; float face, in; final Display.ItemDisplay[] d = new Display.ItemDisplay[3]; void gone() { for (int i = 0; i < 3; i++) { if (d[i] != null) d[i].discard(); d[i] = null; } in = 0; } }
	private static final class Body { TamableAnimal w; ServerPlayer p; Display.ItemDisplay arm, held; String arms = "", want = ""; int swing = -1, next, seen = -9999, turned, ore; LivingEntity foe; BlockPos last; void gone() { if (arm != null) arm.discard(); if (held != null) held.discard(); arm = held = null; arms = ""; } }
	private static final Map<Entity, Guard> GUARDS = new HashMap<>(); private static final Map<Entity, Body> BODIES = new HashMap<>(); private static boolean passing;

	static void init() { Present.watch(TAG); ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, src, n) -> GUARDS.isEmpty() || passing || !takes(e, src, n)); }
	static void stopping() { for (Guard g : GUARDS.values()) g.gone(); for (Body b : BODIES.values()) b.gone(); GUARDS.clear(); BODIES.clear(); }
	private static void snd(LivingEntity e, String s, double v, double pi) { Life.at(e, "playsound minecraft:" + s + " neutral @a[distance=..20] ~ ~ ~ " + v + " " + pi); }
	private static void goo(ServerLevel lv, Vec3 v, int n, double w) { lv.sendParticles(new DustParticleOptions(0x14141F, 1.1f), v.x, v.y, v.z, n, w, w, w, 0); lv.sendParticles(new DustParticleOptions(0x7A6AFF, .7f), v.x, v.y, v.z, Math.max(1, n / 3), w, w, w, 0); }

	// ================================================================ the shields
	/** a blow at somebody it's guarding. True: that's the end of it */
	private static boolean takes(LivingEntity e, DamageSource src, float n) {
		Guard g = GUARDS.get(e); if (g == null || g.hp <= 0 || !(e.level() instanceof ServerLevel lv) || n <= 0 || src.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || src.getEntity() == null && src.getDirectEntity() == null && !src.is(DamageTypeTags.IS_EXPLOSION)) return false;
		if (src.getEntity() == e || e instanceof ServerPlayer q && (q.isCreative() || q.isSpectator())) return false;
		if (Life.now < g.free) return true;                                                        // (the rest of the same blow)
		LivingEntity by = src.getEntity() instanceof LivingEntity l ? l : null; float most = by != null && by.entityTags().contains("bm.boss") ? n * .5f : n, took = Math.min(most, g.hp); g.hp -= took; g.hit = g.threat = Life.now; g.free = Life.now + 10;
		Vec3 c = e.position().add(0, e.getBbHeight() * .55, 0), from = by != null ? by.position() : src.getSourcePosition() != null ? src.getSourcePosition() : c; g.face = (float) Math.atan2(from.z - c.z, from.x - c.x); g.flash = Life.now + 9;
		snd(e, "block.chain.hit", 1, .7); snd(e, "block.anvil.land", .25, 1.9); lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, c.x + Math.cos(g.face) * .8, c.y, c.z + Math.sin(g.face) * .8, 7, .15, .25, .15, .1);
		if (by != null && by.distanceTo(e) < 4.5 && !Foes.spared(by, who(g.owner))) { TamableAnimal w = body(g.owner); passing = true; try { by.hurtServer(lv, lv.damageSources().thorns(w != null ? w : e), 3); } finally { passing = false; } }
		if (g.hp <= 0) { g.broken = Life.now; snd(e, "item.shield.break", .9, .7); snd(e, "block.slime_block.break", 1, .5); goo(lv, c, 26, .5); g.gone(); if (e instanceof ServerPlayer q) q.sendOverlayMessage(Component.literal("The Ferro's shield broke. Back in " + MEND / 20 + " seconds.").withColor(0x9A8AFF)); }
		if (took >= n - .01f) return true; passing = true; try { e.hurtServer(lv, src, n - took); } finally { passing = false; } return true;
	}
	private static ServerPlayer who(UUID id) { return Life.server == null ? null : Life.server.getPlayerList().getPlayer(id); }
	private static TamableAnimal body(UUID owner) { for (Body b : BODIES.values()) if (b.p.getUUID().equals(owner)) return b.w; return null; }
	private static void guard(Body b) {
		ServerPlayer p = b.p; List<LivingEntity> us = new ArrayList<>(); boolean off = p.entityTags().contains("bm.fes_off"), me = p.entityTags().contains("bm.fes_me");
		if (!off && b.w.distanceTo(p) < 16 && !p.isSpectator()) us.add(p); if (!off && !me) Crew.mine(p, 16).stream().filter(f -> f != b.w && f.isAlive() && f.distanceTo(b.w) < 14 && !f.isPassenger()).sorted(Comparator.comparingDouble(f -> f.getHealth() / f.getMaxHealth())).limit(3).forEach(us::add);
		for (LivingEntity e : us) { Guard g = GUARDS.computeIfAbsent(e, k -> { Guard x = new Guard(); x.e = e; x.max = x.hp = e == p ? MINE : THEIRS; return x; }); g.owner = p.getUUID(); if (g.broken >= 0 && Life.now - g.broken >= MEND) { g.broken = -1; g.hp = g.max; snd(e, "block.chain.place", .8, .8); } else if (g.broken < 0 && g.hp < g.max && Life.now - g.hit > 120) g.hp = Math.min(g.max, g.hp + 1);
			boolean at = e instanceof Mob m && m.getTarget() != null || e.getLastHurtByMob() != null && e.tickCount - e.getLastHurtByMobTimestamp() < 100; if (!at) at = !e.level().getEntitiesOfClass(Mob.class, e.getBoundingBox().inflate(14), m -> m.isAlive() && m.getTarget() == e).isEmpty(); if (at) g.threat = Life.now; }
		GUARDS.entrySet().removeIf(x -> { if (!x.getValue().owner.equals(p.getUUID()) || us.contains(x.getValue().e)) return false; x.getValue().gone(); return x.getValue().broken < 0 || Life.now - x.getValue().broken > MEND; });
	}

	// ================================================================ what it fights with
	private static boolean learned(ServerPlayer p, String k) { var a = p.level().getServer().getAdvancements().get(Identifier.fromNamespaceAndPath("bm", "ferro/learned/" + k)); return a != null && p.getAdvancements().getOrStartProgress(a).isDone(); }
	private static String picked(ServerPlayer p) { for (String t : p.entityTags()) if (t.startsWith("bm.few_") && shape(t.substring(7)) != null) return t.substring(7); return ""; }
	private static String choose(Body b, LivingEntity t) {
		String k = picked(b.p); if (!k.isEmpty() && learned(b.p, k)) return k; double up = t.getY() - b.w.getY(); boolean flies = !t.onGround() && up > 1.6 || t.isNoGravity() && up > 1; if (flies || b.w.distanceTo(t) > 5 && t.getDeltaMovement().horizontalDistanceSqr() > .02 && b.w.distanceTo(t) < 8) return "whip";
		if (t instanceof net.minecraft.world.entity.monster.RangedAttackMob && !(t.getMainHandItem().isEmpty()) || t.getType() == net.minecraft.world.entity.EntityTypes.BLAZE || t.getType() == net.minecraft.world.entity.EntityTypes.GHAST) return "shield"; return t.getArmorValue() >= 8 ? "hammer" : "blade";
	}
	private static float reach(String k) { Shape s = shape(k); return s != null ? s.reach : switch (k) { case "whip" -> 8; case "hammer" -> 3.6f; default -> 3.4f; }; }
	private static int every(String k) { Shape s = shape(k); return s != null ? s.every : switch (k) { case "whip" -> 30; case "hammer" -> 34; case "shield" -> 26; default -> 16; }; }
	private static void hurt(Body b, LivingEntity t, float n, boolean through) { if (!(t.level() instanceof ServerLevel lv) || !t.isAlive() || Foes.spared(t, b.p)) return; t.setInvulnerableTime(0); t.hurtServer(lv, through ? lv.damageSources().indirectMagic(b.w, b.w) : lv.damageSources().mobAttack(b.w), n); }
	private static void haul(Body b, LivingEntity t, double k) { if (t.entityTags().contains("bm.boss")) return; Vec3 d = b.w.position().add(0, .3, 0).subtract(t.position()); double l = Math.max(.1, d.length()); t.setDeltaMovement(d.scale(Math.min(1.5, l * .2) / l * k).add(0, d.y > 0 ? .2 : 0, 0)); t.syncVelocity = true; }
	private static void strike(Body b, LivingEntity t) {
		ServerLevel lv = (ServerLevel) b.w.level(); String k = b.arms; b.next = Life.now + every(k); b.swing = Life.now; b.turned = Life.now + 12; Shape s = shape(k); float D = k.equals("hammer") ? 11 : 7; Vec3 at = t.position().add(0, t.getBbHeight() * .5, 0);
		snd(b.w, k.equals("hammer") || k.equals("sovereign") || k.equals("dennis") ? "item.mace.smash_air" : "entity.player.attack.sweep", .8, k.equals("neighbor") ? 1.6 : .8); if (reach(k) > 5) lash(lv, b, t);
		Duo.later(5, () -> { if (b.w.isRemoved() || !t.isAlive() || t.level() != lv) return; goo(lv, at, 8, .25);
			switch (k) {
				case "blade" -> hurt(b, t, D, false); case "hammer" -> { hurt(b, t, D, true); snd(t, "item.mace.smash_ground", .7, .8); lv.sendParticles(ParticleTypes.CRIT, t.getX(), t.getY() + .2, t.getZ(), 16, .6, .1, .6, .1); if (!t.entityTags().contains("bm.boss")) { t.setDeltaMovement(t.getDeltaMovement().add(0, .35, 0)); t.syncVelocity = true; } }
				case "shield" -> { hurt(b, t, 5, false); Vec3 d = t.position().subtract(b.w.position()).multiply(1, 0, 1).normalize(); if (!t.entityTags().contains("bm.boss")) { t.setDeltaMovement(d.scale(.8).add(0, .25, 0)); t.syncVelocity = true; } snd(t, "item.shield.block", 1, .7); }
				case "whip" -> { hurt(b, t, 5, false); haul(b, t, 1); }
				case "leo" -> hurt(b, t, s.dmg, false); case "celi" -> { hurt(b, t, s.dmg, false); t.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 2)); t.setTicksFrozen(Math.max(t.getTicksFrozen(), 180)); }
				case "demo" -> { for (LivingEntity q : lv.getEntitiesOfClass(LivingEntity.class, b.w.getBoundingBox().inflate(3.4), q -> q == t || Kit.hostile(q))) { hurt(b, q, s.dmg, false); q.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 0)); } lv.sendParticles(ParticleTypes.SWEEP_ATTACK, at.x, at.y, at.z, 1, 0, 0, 0, 0); }
				case "dennis" -> hurt(b, t, s.dmg, true); case "tul" -> { hurt(b, t, s.dmg, false); haul(b, t, 1.3); } case "neighbor" -> { hurt(b, t, s.dmg, false); lv.sendParticles(ParticleTypes.NOTE, at.x, at.y + .7, at.z, 1, .2, .1, .2, 1); }
				case "capshun" -> { hurt(b, t, s.dmg, false); t.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0)); t.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0)); } case "chef" -> { hurt(b, t, s.dmg, false); b.p.getFoodData().eat(1, .3f); }
				case "lightbringer" -> { hurt(b, t, t.isInvertedHealAndHarm() ? s.dmg * 2 : s.dmg, false); lv.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 6, .2, .3, .2, .04); } case "sovereign" -> { hurt(b, t, s.dmg, false); snd(t, "item.mace.smash_ground", .8, .6); }
				default -> hurt(b, t, D, false); } });
	}
	/** out and back, along the line of it */
	private static void lash(ServerLevel lv, Body b, LivingEntity t) {
		Vec3 a = b.w.position().add(0, .55, 0); Display.ItemDisplay d = Shadows.show(lv, a, "fer_lash", .01f, 0); for (int i = 0; i <= 11; i++) { int q = i; Duo.later(i + 1, () -> { if (d.isRemoved()) return; if (q == 11 || b.w.isRemoved()) { d.discard(); return; } Vec3 s = b.w.position().add(0, .55, 0), e = t.position().add(0, t.getBbHeight() * .5, 0), v = e.subtract(s); float l = (float) v.length() * (q < 5 ? (q + 1) / 5f : 1 - (q - 5) / 6f); d.setPos(s.x, s.y, s.z); Vector3f f = v.normalize().toVector3f(); OwnShadow.put(d, new Transformation(new Vector3f(f).mul(l / 2), new Quaternionf().rotationTo(new Vector3f(0, 0, 1), f), new Vector3f(.32f, .32f, Math.max(.05f, l)), new Quaternionf())); }); }
	}
	/** behind its shield: what's shot at any of you goes back where it came from */
	private static void turnback(Body b) {
		ServerLevel lv = (ServerLevel) b.w.level(); for (Projectile q : lv.getEntitiesOfClass(Projectile.class, b.w.getBoundingBox().inflate(3.4), q -> q.getOwner() instanceof LivingEntity o && o != b.p && !Foes.spared(o, b.p) && !q.entityTags().contains("bm.feback") && q.getDeltaMovement().lengthSqr() > .04)) {
			LivingEntity o = (LivingEntity) q.getOwner(); q.addTag("bm.feback"); Vec3 v = o.position().add(0, o.getBbHeight() * .6, 0).subtract(q.position()).normalize().scale(Math.max(.9, q.getDeltaMovement().length())); q.setOwner(b.w); q.setDeltaMovement(v); q.syncVelocity = true; b.swing = Life.now; snd(b.w, "item.shield.block", 1, 1.3); lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, q.getX(), q.getY(), q.getZ(), 6, .1, .1, .1, .1); return;
		}
	}

	// ================================================================ every tick
	static void tick(MinecraftServer s) {
		if (Life.now % 10 == 3) {
			for (Entity e : Present.watched(TAG)) if (e instanceof TamableAnimal w && w.isAlive() && !w.entityTags().contains("bm.ffpet") && w.getOwner() instanceof ServerPlayer p && p.level() == w.level() && !BODIES.containsKey(w)) { Body b = new Body(); b.w = w; b.p = p; b.ore = Life.now + 200; BODIES.put(w, b); }
			BODIES.entrySet().removeIf(x -> { Body b = x.getValue(); if (b.w.isRemoved() || !b.w.isAlive() || b.p.isRemoved() || b.p.level() != b.w.level()) { b.gone(); GUARDS.entrySet().removeIf(g -> { if (!g.getValue().owner.equals(b.p.getUUID())) return false; g.getValue().gone(); return true; }); return true; } return false; });
			GUARDS.entrySet().removeIf(x -> { if (!x.getKey().isRemoved() && x.getValue().e.isAlive()) return false; x.getValue().gone(); return true; });
		}
		for (Body b : BODIES.values()) try { one(s, b); } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: the Ferro", e); }
	}
	private static void one(MinecraftServer s, Body b) {
		TamableAnimal w = b.w; if (w.isRemoved()) return; if (Life.now % 20 == 13) { guard(b); for (String o : new String[] { "bm.fqmc", "bm.fqrc" }) ChaosGem.setScore(s, w, o, 100); if (ChaosGem.score(s, b.p, "bm.fqo") > 0) ChaosGem.setScore(s, b.p, "bm.fqo", 0); }
		LivingEntity t = w.getTarget(); if (t != null && (!t.isAlive() || t.level() != w.level() || Foes.spared(t, b.p))) t = null; boolean rest = w.isInSittingPose() || w.isOrderedToSit(); if (rest) t = null; b.foe = t;
		if (t != null) { b.seen = Life.now; if (Life.now % 8 == 0 && Life.now >= b.turned) { String k = choose(b, t); if (!k.equals(b.want)) { b.want = k; b.turned = Life.now + 40; } }
			if (b.arms.equals("shield")) turnback(b); if (!b.arms.isEmpty() && b.arms.equals(b.want) && Life.now >= b.next && w.distanceTo(t) - t.getBbWidth() / 2 < reach(b.arms) && w.hasLineOfSight(t)) strike(b, t); }
		else if (!rest && Life.now >= b.ore) ore(b);
	}
	private static final Map<net.minecraft.world.level.block.Block, Boolean> GOOD = new HashMap<>();
	private static boolean good(net.minecraft.world.level.block.Block b) { return GOOD.computeIfAbsent(b, k -> { String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(k).getPath(); return id.equals("ancient_debris") || id.endsWith("_ore") && (id.contains("diamond") || id.contains("emerald") || id.contains("gold")); }); }
	/** its spikes know where it is */
	private static void ore(Body b) {
		b.ore = Life.now + 160; if (!(b.w.level() instanceof ServerLevel lv) || b.w.distanceTo(b.p) > 12 || b.p.entityTags().contains("bm.fes_ore")) return; BlockPos c = b.w.blockPosition(), best = null; double bd = 1e9;
		for (BlockPos q : BlockPos.betweenClosed(c.offset(-7, -5, -7), c.offset(7, 5, 7))) { var st = lv.getBlockState(q); if (st.isAir() || !good(st.getBlock())) continue; double d = q.distSqr(c); if (d < bd) { bd = d; best = q.immutable(); } }
		if (best == null) return; boolean told = best.equals(b.last); b.last = best; if (told) b.ore = Life.now + 500; Vec3 a = b.w.position().add(0, .8, 0), v = Vec3.atCenterOf(best).subtract(a).normalize(); for (int i = 0; i < 9; i++) { int q = i; Duo.later(i, () -> { Vec3 k = a.add(v.scale(.3 + q * .2)); lv.sendParticles(new DustParticleOptions(q % 2 == 0 ? 0x14141F : 0x7A6AFF, 1f), k.x, k.y, k.z, 3, .04, .04, .04, 0); }); }
		snd(b.w, "block.pointed_dripstone.land", .5, 1.5); if (!told) b.p.sendOverlayMessage(Component.literal("The Ferro's spikes are leaning at something.").withColor(0x9A8AFF));
	}

	// ================================================================ and where it all is (Glue.beforeSend)
	public static void each(ServerLevel lv) {
		for (Guard g : GUARDS.values()) {
			if (g.e.level() != lv || g.e.isRemoved()) continue; boolean show = g.hp > 0 && Life.now - g.threat < 120 && !g.e.isInvisible() || g.hp > 0 && Life.now - g.threat < 120 && !(g.e instanceof ServerPlayer);
			if (!show && g.in <= 0) { if (g.d[0] != null) g.gone(); continue; } g.in = Math.clamp(g.in + (show ? .12f : -.12f), 0, 1); if (g.in <= 0) { g.gone(); continue; }
			Vec3 at = g.e.position(); float big = g.e instanceof ServerPlayer ? 1 : Math.clamp(g.e.getBbHeight() / 1.6f, .55f, 1.7f), r = Math.max(.72f, g.e.getBbWidth() * .5f + .42f) * (g.e instanceof ServerPlayer ? 1.12f : big), y = g.e instanceof ServerPlayer ? .82f : .62f * big, left = .45f + .55f * g.hp / g.max; boolean hit = Life.now < g.flash;
			for (int i = 0; i < 3; i++) {
				if (g.d[i] == null || g.d[i].isRemoved()) { g.d[i] = Shadows.show(lv, at, "fer_plate", .01f, 0); if (g.in < .3f && i == 0) snd(g.e, "block.chain.place", .5, 1.2); } float a = hit ? g.face + (i - 1) * .75f : Life.now * .085f + i * 2.0944f, bob = .05f * (float) Math.sin(Life.now * .1 + i * 2), k = .6f * big * g.in * left * (hit && i == 1 ? 1.3f : 1);
				Quaternionf out = new Quaternionf().rotateY(-a - (float) Math.PI / 2); g.d[i].setPos(at.x, at.y, at.z); OwnShadow.put(g.d[i], new Transformation(new Vector3f((float) Math.cos(a) * r, y + bob, (float) Math.sin(a) * r), out, new Vector3f(k), new Quaternionf()));
			}
		}
		for (Body b : BODIES.values()) {
			TamableAnimal w = b.w; if (w.level() != lv || w.isRemoved()) continue; boolean up = Life.now - b.seen < 60 && !b.want.isEmpty(); if (!up) { if (b.held != null) { goo(lv, w.position().add(0, .6, 0), 8, .2); b.gone(); } continue; }
			if (!b.arms.equals(b.want) || b.held == null || b.held.isRemoved()) { b.gone(); b.arms = b.want; String m = shape(b.arms) != null ? "few_" + b.arms : "fer_" + b.arms; b.arm = Shadows.show(lv, w.position(), "fer_arm", .01f, 0); b.held = Shadows.show(lv, w.position(), m, .01f, 0); goo(lv, w.position().add(0, .6, 0), 12, .25); snd(w, "entity.slime.squish", .6, .7); snd(w, "block.pointed_dripstone.land", .6, 1.2); b.next = Math.max(b.next, Life.now + 8); }
			float yaw = b.foe != null ? (float) Math.toRadians(-net.minecraft.util.Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(b.foe.getZ() - w.getZ(), b.foe.getX() - w.getX())) - 90)) : (float) Math.toRadians(-w.yBodyRot); Quaternionf body = new Quaternionf().rotateY(yaw);
			int q = b.swing < 0 ? 99 : Life.now - b.swing; boolean heavy = b.arms.equals("hammer") || b.arms.equals("sovereign") || b.arms.equals("dennis"), sh = b.arms.equals("shield"), thrust = b.arms.equals("leo") || b.arms.equals("celi") || b.arms.equals("tul"); float p = q < 4 ? -(heavy ? 1.1f : .6f) * q / 4f : q < 8 ? (heavy ? -1.1f : -.6f) + (heavy ? 2.9f : 2.3f) * (q - 3) / 4f : q < 15 ? 1.75f * (1 - (q - 7) / 8f) : 0, idle = .06f * (float) Math.sin(Life.now * .09);
			Vector3f hand = new Vector3f(sh ? -.1f : -.6f, .7f + idle, sh ? .7f : .22f); if (thrust && q < 15) hand.z += q < 4 ? -.12f : q < 9 ? .55f : .2f; if (sh && q < 9) hand.z += .25f; Quaternionf hold = thrust ? new Quaternionf().rotateX(1.15f + p * .12f) : sh ? new Quaternionf().rotateY((float) Math.PI) : new Quaternionf().rotateX(.35f + p).rotateZ(heavy ? 0 : .12f);
			w.level(); b.held.setPos(w.getX(), w.getY(), w.getZ()); b.arm.setPos(w.getX(), w.getY(), w.getZ()); Vector3f reach = new Vector3f(hand).sub(-.18f, .32f, .05f); OwnShadow.put(b.arm, new Transformation(body.transform(new Vector3f(-.18f, .32f, .05f).add(new Vector3f(reach).mul(.5f))), new Quaternionf(body).mul(new Quaternionf().rotationTo(new Vector3f(0, 1, 0), new Vector3f(reach).normalize())), new Vector3f(.36f, Math.max(.3f, reach.length() * 1.15f), .36f), new Quaternionf()));
			// (what's theirs is made any way up, and by the middle: stood on its end, and held a little above it)
			float[] k = shape(b.arms) == null ? null : Arms.lay(b.arms); Quaternionf up0 = new Quaternionf(); Vector3f mid = new Vector3f(); float size = sh ? .72f : heavy ? .84f : .8f, low = sh ? .12f : .42f; if (k != null) { size = (b.arms.equals("neighbor") || b.arms.equals("chef") || b.arms.equals("dennis") || b.arms.equals("capshun") ? 1.0f : 1.75f) / k[4]; if (k[0] == 2) up0.rotateX((float) Math.PI / 2); else if (k[0] == 0) up0.rotateZ((float) Math.PI / 2); if (b.arms.equals("chef")) up0.rotateX((float) Math.PI); mid.set(-k[1], -k[2], -k[3]).mul(size); low = k[4] * size * (thrust ? .14f : .32f); } else low *= size;
			Quaternionf l = new Quaternionf(body).mul(hold); Vector3f c = new Vector3f(0, low, 0).add(up0.transform(new Vector3f(mid))); OwnShadow.put(b.held, new Transformation(body.transform(new Vector3f(hand)).add(l.transform(c)), new Quaternionf(l).mul(up0), new Vector3f(size), new Quaternionf()));
		}
	}

	// ================================================================ its page
	/** (Front; and what was its Forms: CallFunctionMixin) */
	public static boolean page(ServerPlayer p) {
		boolean off = p.entityTags().contains("bm.fes_off"), me = p.entityTags().contains("bm.fes_me"), ore = p.entityTags().contains("bm.fes_ore"); String k = picked(p); Guard g = GUARDS.get(p);
		var a = new net.blackmarket.companion.ui.Page("The Ferro", 0x7A6AFF).text("It shields you and up to three followers near it, and shapes its arm to fit each fight." + (off || g == null ? "" : g.hp > 0 ? " Your shield: " + Math.round(g.hp) + " of " + Math.round(g.max) + "." : " Your shield is mending."));
		a.button("Shield: " + (off ? "Off" : me ? "Only you" : "You & followers"), off ? 0xD0A8A8 : 0x9A8AFF, off ? "Click to shield you and your followers." : me ? "Click to turn it off." : "Click to shield only you.", q -> { q.removeTag("bm.fes_off"); q.removeTag("bm.fes_me"); if (!off && !me) q.addTag("bm.fes_me"); else if (me) q.addTag("bm.fes_off"); page(q); });
		a.button("Point out ore: " + (ore ? "Off" : "On"), ore ? 0xD0A8A8 : 0x9A8AFF, ore ? "Click to have it lean toward diamonds, emeralds, gold and ancient debris nearby." : "It leans toward diamonds, emeralds, gold and ancient debris nearby. Click to turn it off.", q -> { if (!q.removeTag("bm.fes_ore")) q.addTag("bm.fes_ore"); page(q); });
		a.button((k.isEmpty() ? "✔ " : "") + "Weapon: by itself", k.isEmpty() ? 0x8AE08A : 0xB0B0B0, "A blade, a hammer for armor, a shield against shooters, a whip for flyers.", q -> { pick(q, ""); page(q); }); int more = 0;
		for (Shape s : SHAPES) if (learned(p, s.who)) a.button((s.who.equals(k) ? "✔ " : "") + s.name, s.who.equals(k) ? 0x8AE08A : 0xC8C0F0, s.how, q -> { pick(q, s.who); page(q); }); else more++;
		if (more > 0) a.text(more + " more to learn. Keep the follower who has the weapon beside it for a few seconds.", 0xAAAAAA); a.show(p, 2); return true;
	}
	private static void pick(ServerPlayer p, String k) { for (Shape s : SHAPES) p.removeTag("bm.few_" + s.who); if (!k.isEmpty()) p.addTag("bm.few_" + k); for (Body b : BODIES.values()) if (b.p == p) b.turned = 0; }
}
