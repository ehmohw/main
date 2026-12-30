package net.blackmarket.companion.life;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.blackmarket.companion.BMCompanion;
import net.blackmarket.companion.body.Present;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.phys.Vec3;

/**
 * 6.9: THE ONES WHO GIVE THE ORDERS. The owner: "The Dread Sovereign and Vexis boss fights need to be deadlier against tier 3 followers as well, immobilizing them or knocking them out. I'm not saying to increase damage against the player... But more struggle for followers. And if dread shadows terrify most followers, the dread
 * sovereign and his undercrown shall terrify them all the more. And the statues before the bosses should also be more effective against followers. Dread shadows and elite vorn are mogging those whom they report to currently."
 * So, over and above what the pack has them do, and NEVER to a player: a blow that throws every follower under it flat (it's marked first; the quick ones jump clear); a hold (Snare.seize) that only you can break; and fear, that weakens and slows them, and now and then stops one dead. The Sentinels: every few seconds, whoever's in reach goes down.
 */
final class Thrones {
	private Thrones() {}
	private static final Set<String> QUICK = Set.of("fract", "celi", "leo", "henry", "nia", "allie", "steve", "axel", "ava", "emerson", "glitch", "gem", "chaos", "demo");
	private static final class War { int quake = Life.now + 160, hold = Life.now + 260, chill = Life.now + 60; Snare snare; final Set<UUID> met = new HashSet<>(); boolean said; }
	private static final Map<Entity, War> WARS = new HashMap<>();
	private static final class Down { Life.S st; int until; Vec3 at; }
	private static final List<Down> DOWN = new ArrayList<>();
	private static final Map<UUID, Integer> CHILL = new HashMap<>();

	static void init() { Present.watch("bm.usov", "bm.avx", "bm.khost"); }
	static void stopping() { WARS.clear(); DOWN.clear(); CHILL.clear(); }
	/** Vexis has been one of them, and the Sovereign's bound half WAS it: they aren't any less in danger, only less afraid */
	private static boolean brave(Life.S st) { return Shadows.BRAVE.contains(st.r.key); }
	private static int score(MinecraftServer s, Entity e, String o) { var ob = s.getScoreboard().getObjective(o); var i = ob == null ? null : s.getScoreboard().getPlayerScoreInfo(e, ob); return i == null ? 0 : i.value(); }

	static void tick(MinecraftServer s) {
		for (var it = DOWN.iterator(); it.hasNext();) { Down d = it.next(); TamableAnimal f = d.st.f; if (Life.now >= d.until || !f.isAlive() || f.isRemoved()) { it.remove(); if (d.st.act.equals("snare")) Life.end(d.st); continue; } f.getNavigation().stop(); f.setTarget(null); if (f.onGround()) f.setDeltaMovement(0, Math.min(0, f.getDeltaMovement().y), 0); if (Life.now % 12 == 0) ((ServerLevel) f.level()).sendParticles(ParticleTypes.CRIT, f.getX(), f.getY() + .6, f.getZ(), 3, .3, .2, .3, .1); }
		if (Life.now % 5 == 0) {
			WARS.keySet().removeIf(Entity::isRemoved);
			for (Entity e : Present.watched("bm.usov")) if (e instanceof Mob m && m.isAlive() && m.entityTags().contains("bm.svlive")) lord(s, m, false);
			for (Entity e : Present.watched("bm.avx")) if (e instanceof Mob m && m.isAlive() && m.entityTags().contains("bm.vxlive")) lord(s, m, true);
			for (Entity e : Present.watched("bm.khost")) if (e instanceof Mob m && m.isAlive() && !m.entityTags().contains("bm.khome")) knight(s, m);
		}
		if (Life.now % 40 == 0) for (ServerPlayer p : s.getPlayerList().getPlayers()) dark(p);
	}
	private static List<Life.S> all(ServerLevel lv, Vec3 c, double r) { List<Life.S> l = new ArrayList<>(); for (ServerPlayer p : lv.players()) if (!p.isSpectator() && p.position().distanceTo(c) < 96) for (Life.S st : Life.crew(p)) if (st.f.isAlive() && st.f.level() == lv && st.f.position().distanceTo(c) < r && !st.f.isInvulnerable()) l.add(st); return l; }
	private static void run(ServerLevel lv, Vec3 at, String c) { Shadows.run(lv, at, c); }

	// ================================================================ the two of them
	private static void lord(MinecraftServer s, Mob m, boolean vex) {
		ServerLevel lv = (ServerLevel) m.level(); War w = WARS.computeIfAbsent(m, k -> new War()); int col = vex ? 0x7AFF6A : 0xD01838, form = Math.max(1, score(s, m, vex ? "bm.vxph" : "bm.svph")); for (ServerPlayer p : lv.players()) if (!p.isSpectator() && p.distanceTo(m) < 60) Duel.cow(p, m, null, vex ? "fl.vorn" : "fl.dread");           // (the owner: "And they will also flee the dread sovereign and Vexis boss fights. For now, they will still fight the statues")
		List<Life.S> l = all(lv, m.position(), 44); if (l.isEmpty()) return;
		if (!w.said) { w.said = true; int n = 0; java.util.Collections.shuffle(l); for (Life.S st : l) { if (!brave(st)) { Life.face(st.f, st.r, "panic", 160); Life.gesture(st.f, "shiver", 60, m.getId()); } if (!vex && n++ < 3) { ServerPlayer p = (ServerPlayer) st.f.getOwner(); Duo.later(30 + n * 70, () -> { if (st.f.isAlive() && m.isAlive() && p != null && Dangers.has(st.r.key, "ty.sov")) Words.say(p, st.f, Dangers.word(st.r.key, "ty.sov"), Chatter.Kind.URGENT, brave(st) ? "serious" : "panic", brave(st) ? "point" : "flinch"); }); } } }
		if (Life.now >= w.chill) {                                                                                          // (what it is to be looked at by it)
			w.chill = Life.now + (vex ? 200 : 130); for (Life.S st : l) { if (brave(st) || vex && Elites.kin(st.f)) continue; st.f.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 140, vex ? 0 : 1, false, false)); st.f.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 140, 0, false, false)); if (!vex && Life.chance(.22 + .06 * form)) { flat(st, 50 + 10 * form, "shiver"); Life.face(st.f, st.r, "panic", 80); } }
		}
		if (w.snare != null && w.snare.over()) { w.hold = Life.now + 300 - 40 * form + Rooms.rnd(120); w.snare = null; }
		if (w.snare == null && Life.now >= w.hold) { ServerPlayer p = null; List<Life.S> can = new ArrayList<>(); for (Life.S st : l) if (st.f.distanceTo(m) < 26 && !(vex && Elites.kin(st.f)) && !out(st)) can.add(st); if (!can.isEmpty()) { Life.S st = can.get(Rooms.rnd(can.size())); if (st.f.getOwner() instanceof ServerPlayer q) p = q; if (p != null) w.snare = Snare.seize(lv, m, st, vex ? "vel_vo_hex" : null, col, p, .5f, vex ? "The Admiral's lifting " : "The Sovereign's reaching for ", () -> m.isAlive() && m.entityTags().contains(vex ? "bm.vxlive" : "bm.svlive")); } if (w.snare == null) w.hold = Life.now + 60; }
		if (Life.now >= w.quake) { Life.S on = l.get(Rooms.rnd(l.size())); if (on.f.distanceTo(m) > 30) { w.quake = Life.now + 30; return; } w.quake = Life.now + 270 - 35 * form + Rooms.rnd(110); quake(lv, m, on.f.position(), vex ? 4.6 : 5.6, vex ? .24 : .30, 26, col, vex); }
	}
	/** marked, for as long as that; and then whoever of yours is still stood on it goes down, and stays down */
	private static void quake(ServerLevel lv, Mob by, Vec3 c, double r, double share, int wind, int col, boolean vex) {
		run(lv, c, vex ? "playsound minecraft:block.beacon.power_select hostile @a[distance=..48] ~ ~ ~ 2 0.6" : "playsound minecraft:entity.warden.sonic_charge hostile @a[distance=..48] ~ ~ ~ 2 0.6"); for (int k = 0; k < wind; k += 3) { int q = k; Duo.later(k, () -> { Shadows.ring(lv, c, r, col, 1.5f); Shadows.ring(lv, c, r * q / wind, col, 1f); }); }
		Duo.later(wind - 6, () -> { for (Life.S st : all(lv, c, r)) if (QUICK.contains(st.r.key) && Life.chance(.4) && !out(st) && st.f.onGround()) { Vec3 v = st.f.position().subtract(c).multiply(1, 0, 1); v = v.length() < .1 ? new Vec3(1, 0, 0) : v.normalize(); st.f.setDeltaMovement(v.x * .95, .42, v.z * .95); st.f.needsSync = true; } });
		Duo.later(wind, () -> {
			if (!by.isAlive()) return; run(lv, c, "playsound minecraft:entity.generic.explode hostile @a[distance=..48] ~ ~ ~ 1.6 0.6"); lv.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y + .4, c.z, 8, r * .4, .2, r * .4, 0); lv.sendParticles(vex ? ParticleTypes.ELECTRIC_SPARK : ParticleTypes.SQUID_INK, c.x, c.y + .6, c.z, 90, r * .45, .7, r * .45, .15);
			for (Life.S st : all(lv, c, r)) { if (vex && Elites.kin(st.f)) continue; struck(lv, by, st, 10, share); if (st.f.isAlive()) flat(st, big(st) ? 40 : 70, "dead"); }
		});
	}
	static boolean big(Life.S st) { return Snare.big(st); }
	private static void struck(ServerLevel lv, Mob by, Life.S st, double n, double share) { st.f.setInvulnerableTime(0); st.f.hurtServer(lv, lv.damageSources().indirectMagic(by, by), (float) (n + st.f.getMaxHealth() * share * (Grip.mega(st.f) ? .6 : 1))); }
	private static boolean out(Life.S st) { for (Down d : DOWN) if (d.st == st) return true; return false; }
	/** off its feet, for so long */
	static void flat(Life.S st, int ticks, String how) {
		if (out(st) || st.act.equals("snare") || Axiom.ridden(st.f) || st.f.isPassenger()) return; if (!st.act.isEmpty()) Life.end(st); Life.begin(st, "snare", 0); Down d = new Down(); d.st = st; d.until = Life.now + ticks; DOWN.add(d); Life.gesture(st.f, how, ticks, -1); if (how.equals("dead")) { Life.face(st.f, st.r, "panic", ticks); if (st.f.getOwner() instanceof ServerPlayer p) p.sendOverlayMessage(Component.literal(st.r.name + " is down!").withColor(0xFF9A5A)); }
	}

	// ================================================================ the statues at the door
	private static void knight(MinecraftServer s, Mob m) {
		int k = score(s, m, "bm.ks"); if (k < 1 || k > 3) return; ServerLevel lv = (ServerLevel) m.level(); War w = WARS.computeIfAbsent(m, q -> new War()); if (Life.now < w.quake) return; List<Life.S> l = all(lv, m.position(), 7); if (l.isEmpty()) return; boolean vorn = false; for (String t : m.entityTags()) if (t.contains("vorn") || t.startsWith("bm.kg_a")) vorn = true;
		w.quake = Life.now + 150 + Rooms.rnd(60); quake(lv, m, l.get(Rooms.rnd(l.size())).f.position(), 3.4, .24, 22, vorn ? 0x7AFF6A : 0xD01838, vorn);
	}

	// ================================================================ and only being down there
	private static void dark(ServerPlayer p) {
		if (p.isSpectator() || !(p.level() instanceof ServerLevel lv) || !Sights.where(lv, p.blockPosition()).equals("dim:undercrown")) { return; } int at = CHILL.computeIfAbsent(p.getUUID(), k -> Life.now + 300); if (Life.now < at) return; CHILL.put(p.getUUID(), Life.now + 900 + Rooms.rnd(900)); List<Life.S> l = new ArrayList<>(Life.crew(p)); l.removeIf(st -> !st.f.isAlive() || st.f.getTarget() != null); if (l.isEmpty()) return;
		for (Life.S st : l) if (!brave(st) && !Life.busy(st)) { Life.face(st.f, st.r, "surprised", 120); Life.gesture(st.f, "shiver", 50, -1); } Life.S st = l.get(Rooms.rnd(l.size())); if (Dangers.has(st.r.key, "ty.crown")) Words.say(p, st.f, Dangers.word(st.r.key, "ty.crown"), Chatter.Kind.REACT, brave(st) ? "serious" : "surprised", "");
	}
}
