package net.blackmarket.companion.life;

import net.blackmarket.companion.mixin.DisplayAccess;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 6.5: HUNTERS. The owner: "I would add some more threats for tier 3 followers. They're pretty impossible to kill", and then "add Hunters". Somebody's put a price on your strongest: a horn, a way off, and three of them come for it and leave you alone.
 *   The Trapper throws a net: held fast till it's struggled out, or till you hit the Trapper (or cut it: a punch on whoever's under it).
 *   The Marksman lines up a shot, and you can see the line: a bolt that goes through armor, and takes a bite of however much life there is.
 *   The Crier's shout: nothing that hears it heals for eight seconds, whatever you give it.
 * Hard mode, at night, under a clear sky and away from any lamp (or room of yours), for a follower with all three of Ava's honors; 15 to 25 days apart, once you've seen one off. Every blow's shown before it lands. /bmcompanion switch hunters; /bmcompanion town hunt (operators). None of it's saved.
 */
public final class Hunters {
	private Hunters() {}
	private static final String TAG = "bm.zqhunt";
	private static final class Hunt { ServerPlayer p; TamableAnimal of; String name; final Mob[] who = new Mob[3]; final int[] next = new int[3]; ServerBossEvent bar; int born = Life.now, all; Vec3 at; }
	private static final List<Hunt> ALL = new ArrayList<>(); private static final Map<UUID, Integer> NEXT = new HashMap<>();
	private static final class Net { TamableAnimal f; Display.ItemDisplay d; int till; Hunt h; }
	private static final List<Net> NETS = new ArrayList<>();
	/** who can't be healed; till when, and what they had */
	private static final Map<LivingEntity, float[]> CURSED = new java.util.WeakHashMap<>();
	private static final Map<UUID, Integer> SWUNG = new HashMap<>();
	/** (mixin/RideHandsMixin: a punch at anything, or nothing) */
	public static void punched(ServerPlayer p) { SWUNG.put(p.getUUID(), Life.now); }
	static boolean on(ServerPlayer p) { for (Hunt h : ALL) if (h.p == p) return true; return false; }
	static void stopping() { for (Hunt h : List.copyOf(ALL)) end(h); for (Net n : NETS) n.d.discard(); NETS.clear(); CURSED.clear(); NEXT.clear(); }

	/** (Life, each second, for each of you) */
	static void look(MinecraftServer s, ServerPlayer p) {
		if (!Shadows.LIVE || p.isSpectator() || p.isCreative() || !Shadows.hard(s) || Shadows.score(s, "#sw_hunt", "bm.cfg") == 1 || !(p.level() instanceof ServerLevel lv) || lv.dimension() != net.minecraft.world.level.Level.OVERWORLD || lv.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) return;
		if (Life.now < NEXT.getOrDefault(p.getUUID(), 0) || on(p)) return; NEXT.put(p.getUUID(), Life.now + 600);
		// (7.7d, the owner: "make them rare, hard-mode exclusives. If you fend one off, pause them for 15-25 days before the next can occur. Only in low light in a clear sky. So bases are safe": by the world's days, kept with the world)
		Town.House h = Town.of(p.getUUID()); long day = Ties.today(); if (h.hunt < 0 || h.hunt > day + 25) rest(p, 5, 10); if (day < h.hunt || lv.isRaining() || Watchers.dread(lv)) return;
		Life.S st = Shadows.best(p); if (st == null || Shadows.tier(p, st.r.key) < 3 || Chatter.hushed(p) || !open(lv, p) || !open(lv, st.f) || !Life.chance(.12)
			|| Rooms.rooms().stream().anyMatch(r -> r.owner.equals(p.getStringUUID()) && r.dim.equals(lv.dimension().identifier().toString()) && p.distanceToSqr(r.x, r.y, r.z) < 64 * 64)) return;
		if (call(p, st)) rest(p, 8, 14);
	}
	/** out under the sky, in the dark: no roof, no lamps */
	private static boolean open(ServerLevel lv, net.minecraft.world.entity.Entity e) { return lv.canSeeSky(e.blockPosition().above()) && Shadows.dark(lv, e.blockPosition()); }
	private static void rest(ServerPlayer p, int from, int to) { Town.of(p.getUUID()).hunt = Ties.today() + from + Rooms.rnd(to - from + 1); Town.dirty = true; }
	static boolean now(ServerPlayer p) { Life.S b = Shadows.best(p); if (b == null) for (Life.S st : Life.crew(p)) if (st.f.isAlive()) b = st; return b != null && call(p, b); }

	private static boolean call(ServerPlayer p, Life.S st) {
		if (!(p.level() instanceof ServerLevel lv)) return false; Vec3 at = Shadows.spot(lv, p, 20, 30, false); if (at == null) at = Shadows.spot(lv, p, 12, 22, false); if (at == null) return false; Hunt h = new Hunt(); h.p = p; h.of = st.f; h.name = st.r.name; h.at = at; int tier = Math.max(1, Shadows.tier(p, st.r.key));
		String[] nm = { "Trapper", "Marksman", "Crier" }; int[] col = { 0xD8B070, 0xE05050, 0xB070E8 };
		for (int i = 0; i < 3; i++) {
			Mob m = i == 2 ? EntityTypes.VINDICATOR.create(lv, EntitySpawnReason.EVENT) : EntityTypes.PILLAGER.create(lv, EntitySpawnReason.EVENT); if (m == null) return false; Vec3 q = at.add((i - 1) * 1.7, 0, i == 1 ? -.9 : 0); if (!lv.noCollision(m, m.getDimensions(m.getPose()).makeBoundingBox(q))) q = at; m.setPos(q.x, q.y, q.z);
			for (String t : new String[] { TAG, "bm.seen", "bm.elite" }) m.addTag(t); m.setPersistenceRequired(); m.setCanPickUpLoot(false); m.setCustomName(Component.literal("Hunter: the " + nm[i]).withColor(col[i])); double hp = (i == 2 ? 130 : 100) + 25 * tier; Shadows.set(m, Attributes.MAX_HEALTH, hp); m.setHealth((float) hp); Shadows.set(m, Attributes.FOLLOW_RANGE, 64); Shadows.set(m, Attributes.ARMOR, 8); Shadows.set(m, Attributes.KNOCKBACK_RESISTANCE, .3); Shadows.set(m, Attributes.MOVEMENT_SPEED, i == 2 ? .36 : .34); Shadows.set(m, Attributes.ATTACK_DAMAGE, 8); var sc = m.getAttribute(Attributes.SCALE); if (sc != null) sc.setBaseValue(i == 2 ? 1.22 : 1.08);
			m.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(i == 2 ? Items.IRON_AXE : Items.CROSSBOW)); for (EquipmentSlot e : EquipmentSlot.values()) m.setDropChance(e, 0); lv.addFreshEntity(m); if (i == 2) Shadows.runAs(m, "item replace entity @s armor.head with minecraft:black_banner[minecraft:banner_patterns=[{pattern:\"minecraft:skull\",color:\"red\"},{pattern:\"minecraft:curly_border\",color:\"red\"}]]"); m.setTarget(st.f); h.who[i] = m; h.next[i] = Life.now + 60 + i * 50;
		}
		h.all = 3; h.bar = new ServerBossEvent(UUID.randomUUID(), Component.literal("The Hunt for " + (h.name.startsWith("The ") ? "the " + h.name.substring(4) : h.name)).withColor(0xE05050), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS); h.bar.addPlayer(p); ALL.add(h);
		Shadows.run(lv, p.position(), "playsound minecraft:event.raid.horn hostile @a[distance=..8] ~ ~ ~ 64 0.8"); p.sendSystemMessage(Component.literal("A horn, not far off. Somebody's put a price on " + (h.name.startsWith("The ") ? "the " + h.name.substring(4) : h.name) + ".").withColor(0xE0A060).withStyle(z -> z.withItalic(true)));
		Duo.later(36, () -> { if (st.f.isAlive()) Words.say(p, st.f, Dangers.word(st.r.key, "hu.see"), Chatter.Kind.URGENT, "serious", "block"); }); return true;
	}

	/** (Life, every tick) */
	static void tick(MinecraftServer s) {
		for (Hunt h : List.copyOf(ALL)) try { one(h); } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: the Hunters", e); end(h); }
		for (Net n : List.copyOf(NETS)) {
			if (!n.f.isAlive() || Life.now >= n.till || n.d.isRemoved()) { free(n); continue; }
			n.f.getNavigation().stop(); n.f.setDeltaMovement(0, Math.min(0, n.f.getDeltaMovement().y), 0); n.f.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 10, 6, false, false)); n.d.setPos(n.f.getX() + (Life.now % 4 < 2 ? .03 : -.03), n.f.getY() + n.f.getBbHeight() * .55, n.f.getZ());
			if (n.f.getOwner() instanceof ServerPlayer p && p.distanceTo(n.f) < 3.5 && Life.now - SWUNG.getOrDefault(p.getUUID(), -100) < 4 && p.getLookAngle().dot(n.f.position().add(0, .6, 0).subtract(p.getEyePosition()).normalize()) > .75) free(n);          // (cut free)
		}
		for (var e : List.copyOf(CURSED.entrySet())) { LivingEntity f = e.getKey(); float[] v = e.getValue(); if (f == null || !f.isAlive() || Life.now > v[0]) { CURSED.remove(f); continue; } if (f.getHealth() > v[1]) f.setHealth(v[1]); else v[1] = f.getHealth(); if (Life.now % 8 == 0 && f.level() instanceof ServerLevel lv) lv.sendParticles(new DustParticleOptions(0x8A2AD8, 1.1f), f.getX(), f.getY() + f.getBbHeight() + .4, f.getZ(), 3, .25, .05, .25, 0); }
	}
	private static void free(Net n) { NETS.remove(n); n.d.discard(); if (n.f.isAlive() && n.f.level() instanceof ServerLevel lv) { lv.sendParticles(ParticleTypes.CLOUD, n.f.getX(), n.f.getY() + .8, n.f.getZ(), 10, .5, .4, .5, .05); Shadows.run(lv, n.f.position(), "playsound minecraft:block.cobweb.break neutral @a[distance=..20] ~ ~ ~ 1 0.9"); } }

	private static void one(Hunt h) {
		int left = 0; float hp = 0, most = 0; for (Mob m : h.who) { most += m.getMaxHealth(); if (m.isAlive() && !m.isRemoved()) { left++; hp += m.getHealth(); } }
		if (left < h.all) { h.all = left; if (left == 0) { won(h); return; } } boolean there = h.of.isAlive() && !h.of.isRemoved() && !h.p.isRemoved() && h.of.level() == h.p.level() && h.p.level() == h.who[0].level();
		if (!there || Life.now - h.born > 9600) { if (Life.now % 20 == 0 && (Life.now - h.born > 9600 || !h.of.isAlive() && h.who[0].level().getNearestPlayer(h.who[0], 24) == null || h.p.isRemoved() || h.p.level() != h.who[0].level())) end(h); return; }
		ServerLevel lv = h.p.level(); h.bar.setProgress(Math.clamp(hp / Math.max(1, most), 0, 1)); TamableAnimal t = h.of; boolean sane = t.distanceTo(h.p) < 60;
		for (int i = 0; i < 3; i++) {
			Mob m = h.who[i]; if (!m.isAlive()) continue; if (m.getTarget() != t && (m.getLastHurtByMob() != h.p || Life.now % 100 > 40)) m.setTarget(t); if (!sane || Life.now < h.next[i]) continue; double d = m.distanceTo(t); if (d > 24 || !m.hasLineOfSight(t)) continue;
			if (i == 0) { h.next[0] = Life.now + 180 + Rooms.rnd(60); net(lv, h, m, t); } else if (i == 1) { h.next[1] = Life.now + 100 + Rooms.rnd(40); bolt(lv, h, m, t); } else if (d < 13) { h.next[2] = Life.now + 300 + Rooms.rnd(80); shout(lv, h, m); }
		}
		if (t.getTarget() == null && Life.now % 20 == 0 && !t.isOrderedToSit()) for (Mob m : h.who) if (m.isAlive() && m.distanceTo(t) < 20) { t.setTarget(m); break; }
	}
	private static Display.ItemDisplay show(ServerLevel lv, Vec3 at, ItemStack it, float k) {
		Display.ItemDisplay d = EntityTypes.ITEM_DISPLAY.create(lv, EntitySpawnReason.EVENT); if (d == null) return null; d.setPos(at.x, at.y, at.z); d.setItemStack(it); d.addTag("bm.hput"); d.addTag(TAG); DisplayAccess a = (DisplayAccess) d; a.bm$setTransformation(new com.mojang.math.Transformation(new org.joml.Vector3f(), new org.joml.Quaternionf(), new org.joml.Vector3f(k), new org.joml.Quaternionf())); a.bm$setGlide(2); lv.addFreshEntity(d); return d;
	}
	private static void net(ServerLevel lv, Hunt h, Mob m, TamableAnimal t) {
		if (NETS.stream().anyMatch(n -> n.f == t)) return; Vec3 a = m.getEyePosition(), b = t.position().add(t.getDeltaMovement().multiply(14, 0, 14)).add(0, .5, 0); Shadows.run(lv, a, "playsound minecraft:entity.fishing_bobber.throw hostile @a[distance=..28] ~ ~ ~ 1.4 0.6"); 
		for (int i = 0; i < 16; i++) { double u = i / 16.0 * Math.PI * 2; int q = i; Duo.later(q / 2, () -> lv.sendParticles(new DustParticleOptions(0xE8D8B0, 1.3f), b.x + Math.cos(u) * 1.9, b.y - .35, b.z + Math.sin(u) * 1.9, 2, .02, .02, .02, 0)); }           // (where it's going to come down)
		Display.ItemDisplay d = show(lv, a, new ItemStack(Items.COBWEB), .7f); if (d == null) return; NETS.stream().toList(); int fly = 18;
		for (int i = 1; i <= fly; i++) { double u = i / (double) fly; Duo.later(i, () -> { if (d.isRemoved()) return; Vec3 v = a.lerp(b, u).add(0, Math.sin(Math.PI * u) * 3.2, 0); d.setPos(v.x, v.y, v.z); d.setYRot((float) (u * 720)); ((DisplayAccess) d).bm$setTransformation(new com.mojang.math.Transformation(new org.joml.Vector3f(), new org.joml.Quaternionf(), new org.joml.Vector3f((float) (.7 + 1.9 * u)), new org.joml.Quaternionf())); }); }
		Duo.later(fly + 1, () -> {
			if (d.isRemoved()) return; Shadows.run(lv, b, "playsound minecraft:block.cobweb.place hostile @a[distance=..24] ~ ~ ~ 1.4 0.6"); if (!t.isAlive() || t.level() != lv || t.position().distanceTo(b) > 2.6 + t.getBbWidth() * .5) { Duo.later(14, d::discard); return; }
			Net n = new Net(); n.f = t; n.d = d; n.h = h; boolean huge = Grip.mega(t) || Axiom.great(t); n.till = Life.now + (huge ? 34 : 90); NETS.add(n); if (h.p.distanceTo(t) < 40) h.p.sendOverlayMessage(Component.literal(h.name + " is caught in a net! Hit it to cut it, or hit the Trapper.").withColor(0xE8D8B0));
		});
	}
	private static void bolt(ServerLevel lv, Hunt h, Mob m, TamableAnimal t) {
		Shadows.run(lv, m.position(), "playsound minecraft:item.crossbow.loading_middle hostile @a[distance=..28] ~ ~ ~ 1.4 0.7");
		for (int i = 0; i < 26; i += 2) { int q = i; Duo.later(i, () -> { if (!m.isAlive() || !t.isAlive()) return; m.getLookControl().setLookAt(t); m.getNavigation().stop(); Vec3 a = m.getEyePosition().add(0, -.2, 0), b = t.position().add(0, t.getBbHeight() * .55, 0); int n = (int) (a.distanceTo(b) * 1.6); for (int j = 1; j < n; j++) { Vec3 v = a.lerp(b, j / (double) n); lv.sendParticles(new DustParticleOptions(q > 18 ? 0xFFFFFF : 0xFF3030, .45f), v.x, v.y, v.z, 1, 0, 0, 0, 0); } }); }
		Duo.later(28, () -> {
			if (!m.isAlive() || !t.isAlive() || t.level() != lv || !m.hasLineOfSight(t)) return; Vec3 a = m.getEyePosition().add(0, -.2, 0), b = t.position().add(0, t.getBbHeight() * .55, 0); for (ServerPlayer q : lv.players()) if (q != null && !q.isSpectator() && between(a, b, q)) { q.hurtServer(lv, lv.damageSources().mobAttack(m), 5); Shadows.run(lv, q.position(), "playsound minecraft:item.shield.block player @a[distance=..16] ~ ~ ~ 1 0.8"); return; }        // (you got in the way of it: that's what you're for)
			int n = (int) (a.distanceTo(b) * 3); for (int j = 1; j < n; j++) { Vec3 v = a.lerp(b, j / (double) n); lv.sendParticles(ParticleTypes.CRIT, v.x, v.y, v.z, 1, .02, .02, .02, 0); } t.setInvulnerableTime(0); t.hurtServer(lv, lv.damageSources().indirectMagic(m, m), 6 + Math.min(26, t.getMaxHealth() * .11f)); Shadows.run(lv, a, "playsound minecraft:item.crossbow.shoot hostile @a[distance=..32] ~ ~ ~ 1.6 0.6"); Shadows.run(lv, b, "playsound minecraft:item.trident.hit hostile @a[distance=..24] ~ ~ ~ 1 0.7");
		});
	}
	private static boolean between(Vec3 a, Vec3 b, ServerPlayer q) { return q.getBoundingBox().inflate(.15).clip(a, b).isPresent(); }
	private static void shout(ServerLevel lv, Hunt h, Mob m) {
		Shadows.run(lv, m.position(), "playsound minecraft:entity.ravager.celebrate hostile @a[distance=..32] ~ ~ ~ 1 0.6"); m.getNavigation().stop(); for (int i = 0; i < 20; i++) { int q = i; Duo.later(i, () -> { if (m.isAlive()) for (int j = 0; j < 6; j++) { double a = j * Math.PI / 3 + q * .3, r = 1.8 - q * .07; lv.sendParticles(new DustParticleOptions(0x8A2AD8, 1.4f), m.getX() + Math.cos(a) * r, m.getY() + 1.8, m.getZ() + Math.sin(a) * r, 1, 0, 0, 0, 0); } }); }
		Duo.later(22, () -> {
			if (!m.isAlive()) return; Vec3 c = m.position(); Shadows.run(lv, c, "playsound minecraft:entity.ravager.roar hostile @a[distance=..40] ~ ~ ~ 1.4 0.7"); for (int i = 1; i <= 12; i++) { int q = i; Duo.later(i, () -> { for (int j = 0; j < 10 + q * 4; j++) { double a = j * Math.PI * 2 / (10 + q * 4); lv.sendParticles(new DustParticleOptions(0x8A2AD8, 1.6f), c.x + Math.cos(a) * q, c.y + .9, c.z + Math.sin(a) * q, 1, 0, 0, 0, 0); } }); }
			boolean any = false; for (Life.S st : Life.crew(h.p)) if (st.f.isAlive() && st.f.level() == lv && st.f.distanceTo(m) < 12.5) { CURSED.put(st.f, new float[] { Life.now + 160, st.f.getHealth() }); st.f.removeEffect(MobEffects.REGENERATION); any = true; } if (any) h.p.sendOverlayMessage(Component.literal("The Crier's shout: your followers can't heal for 8 seconds").withColor(0xC090FF));
		});
	}
	/** (Life: whoever hits the Trapper has the net off) */
	static void hurt(LivingEntity e) { if (e.entityTags().contains(TAG)) for (Net n : List.copyOf(NETS)) if (n.h.who[0] == e) free(n); }
	private static void won(Hunt h) { rest(h.p, 15, 25);
		if (h.who[2].level() instanceof ServerLevel lv) { Vec3 at = h.who[2].position(); if (at.distanceTo(h.p.position()) > 48) at = h.p.position(); Shadows.run(lv, at, "summon minecraft:experience_orb ~ ~0.6 ~ {Value:260s}"); for (int i = 0; i < 2; i++) Shadows.run(lv, at, "loot spawn ~ ~0.6 ~ loot bm:entities/champion/pillager"); Shadows.run(lv, h.p.position(), "playsound minecraft:event.raid.horn neutral @a[distance=..8] ~ ~ ~ 24 1.4"); }
		if (h.of.isAlive() && Life.STATES.get(h.of) instanceof Life.S st) { Memory.gain(st, 8); Duo.later(24, () -> { if (st.f.isAlive()) Words.say(h.p, st.f, Dangers.word(st.r.key, "hu.won"), Chatter.Kind.REACT, "happy", "cheer"); }); } h.p.sendSystemMessage(Component.literal("The Hunters won't be collecting. The price on " + (h.name.startsWith("The ") ? "the " + h.name.substring(4) : h.name) + " has just gone up.").withColor(0xE0A060).withStyle(z -> z.withItalic(true))); end(h);
	}
	private static void end(Hunt h) { ALL.remove(h); if (h.bar != null) h.bar.removeAllPlayers(); for (Net n : List.copyOf(NETS)) if (n.h == h) free(n); for (Mob m : h.who) if (m != null && m.isAlive() && !m.isRemoved()) m.discard(); }
}
