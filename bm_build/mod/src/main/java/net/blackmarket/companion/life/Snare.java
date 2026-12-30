package net.blackmarket.companion.life;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import net.blackmarket.companion.body.Present;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * 6.8: HELD DOWN. The owner: "Dread mires and alien variants will help their leader hold down followers - using their tentacles - so they can be attacked. Some large followers can usually shake this off. Small ones will get held and often panic (if it suits their personality). Attacking the mire tentacle can release them. Leaving it is guaranteed
 * to do heavy damage to that follower. This immobilizer attack has a decent cool down so it cannot be spammed."
 * A mire near a Dread Shadow or an Elite of the Vorn: a second's warning, a tentacle, and one of yours is off the ground. Two good hits on the tentacle, by you, and it lets go. Leave it, and its master comes over (ripe) and takes its time (blow): near enough half of all it has. Whoever's leader it is keeps the cooldown.
 */
final class Snare {
	private static final int WARN = 24, SHAKE = 34, RIPE = 70, LATE = 200;
	private static final Set<String> HUGE = Set.of("apo", "kw", "axiom", "omega", "rex", "bones", "talus", "dragon", "sovereign", "vexis", "ferro", "lantern", "tul");
	private static final List<Snare> ALL = new ArrayList<>();
	private ServerLevel lv; private Mob mire, boss; private Life.S st; private Limbs arm; private int from = Life.now, hits, col; private boolean big, done, held; boolean mine; private Vec3 where; private Interaction hit; private ServerPlayer p; private BooleanSupplier on; private String name;

	static void init() { net.fabricmc.fabric.api.event.player.AttackEntityCallback.EVENT.register((player, level, hand, e, r) -> { if (level.isClientSide() || !(e instanceof Interaction) || !e.entityTags().contains("bm.snare")) return InteractionResult.PASS; for (Snare s : List.copyOf(ALL)) if (s.hit == e) { s.struck(player instanceof ServerPlayer q ? q : null); return InteractionResult.SUCCESS; } return InteractionResult.PASS; }); }
	/** null: there's no mire near enough, or nobody to hold */
	static Snare start(ServerLevel lv, Mob boss, String mire, String seg, String tip, int col, ServerPlayer p, BooleanSupplier on) {
		if (Life.now % 10 != 0) return null; Mob m = null; for (Entity e : Present.watched(mire)) if (e instanceof Mob q && q.level() == lv && q.isAlive() && q.distanceTo(boss) < 28 && (m == null || q.distanceTo(boss) < m.distanceTo(boss))) m = q; if (m == null) return null;
		List<Life.S> l = new ArrayList<>(); for (Life.S st : Life.crew(p)) if (st.f.isAlive() && st.f.level() == lv && st.f.distanceTo(m) < 17 && !st.f.isPassenger() && !Axiom.ridden(st.f) && !st.f.isInvulnerable() && !Shadows.pawn(st.f) && !(mire.equals("bm.bmire") && Elites.kin(st.f))) l.add(st); if (l.isEmpty()) return null;
		Snare s = new Snare(); s.lv = lv; s.mire = m; s.boss = boss; s.st = l.get(Rooms.rnd(l.size())); s.big = HUGE.contains(s.st.r.key) || s.st.f.getBbHeight() > 2.2 || Grip.mega(s.st.f); s.col = col; s.p = p; s.on = on; s.name = s.st.r.name; s.arm = new Limbs(1, seg, tip, .85f); s.arm.grown = .2f; ALL.add(s);
		Shadows.run(lv, m.position(), "playsound minecraft:entity.evoker.prepare_attack hostile @a[distance=..32] ~ ~ ~ 1.4 0.6"); p.sendOverlayMessage(Component.literal("The mire's reaching for " + s.name + "!").withColor(col)); return s;
	}
	LivingEntity who() { return st.f; }
	boolean over() { return done; }
	/** it had hold of somebody: that's its turn. (It only missed: it'll have another go before long) */
	int cool() { return held ? 800 + Rooms.rnd(400) : 160; }
	/** held, and long enough that you might have done something about it */
	boolean ripe() { return held && !mine && !done && Life.now - from > WARN + RIPE; }
	/** (its master) there. Whatever its honors, it's felt */
	void blow(ServerLevel l, Mob by) { if (done || !st.f.isAlive()) return; st.f.setInvulnerableTime(0); st.f.hurtServer(l, l.damageSources().indirectMagic(by, by), Math.max(20, st.f.getMaxHealth() * .45f)); let(false); if (st.f.isAlive()) { Life.gesture(st.f, "flinch", 30, -1); Life.face(st.f, st.r, "panic", 80); } }
	private void struck(ServerPlayer q) {
		if (done || !held) return; hits++; Vec3 a = hit.position().add(0, .7, 0); lv.sendParticles(ParticleTypes.SQUID_INK, a.x, a.y, a.z, 18, .2, .3, .2, .2); lv.sendParticles(ParticleTypes.CRIT, a.x, a.y, a.z, 14, .2, .3, .2, .4); Shadows.run(lv, a, "playsound minecraft:block.honey_block.break hostile @a[distance=..24] ~ ~ ~ 1.4 0.7"); if (hits < 2) { if (q != null) q.sendOverlayMessage(Component.literal("Again!").withColor(0xFFE08A)); return; }
		let(true); if (q != null) q.sendOverlayMessage(Component.literal(name + " is free!").withColor(0xFFE08A)); Duo.later(16, () -> { if (st.f.isAlive() && Dangers.has(st.r.key, "sn.free")) Words.say(p, st.f, Dangers.word(st.r.key, "sn.free"), Chatter.Kind.URGENT, "happy", "cheer"); });
	}
	/** freed: it's been let go of, rather than finished with */
	void let(boolean freed) { if (done) return; done = true; if (hit != null) hit.discard(); st.f.setNoGravity(false); if (st.act.equals("snare")) Life.end(st); if (freed && held && !mire.isRemoved()) Shadows.run(lv, mire.position(), "playsound minecraft:entity.squid.hurt hostile @a[distance=..24] ~ ~ ~ 1.6 0.5"); Duo.later(10, () -> { arm.gone(); ALL.remove(this); }); arm.limp = true; }

	/** (Elites.tick, Shadows.tick) */
	static void tick() { for (Snare s : List.copyOf(ALL)) try { s.one(); } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: a mire's hold", e); s.let(false); } }
	private int seen = -1;
	private void one() {
		if (done || seen == Life.now) return; seen = Life.now; int k = Life.now - from; var f = st.f; if (!on.getAsBoolean() || !f.isAlive() || f.isRemoved() || f.level() != lv || mire.isRemoved() || !mire.isAlive() || k > LATE) { let(false); return; }
		if (k < WARN) { if (k % 4 == 0) Shadows.ring(lv, f.position(), .9, col, 1.2f); if (k == WARN - 8) where = f.position(); return; }
		if (k == WARN) { if (f.position().distanceTo(where) > 6.5 || f.distanceTo(mire) > 21) { let(false); return; } }
		if (k == WARN + 3) {
			held = true; where = f.position(); if (!st.act.isEmpty()) Life.end(st); Life.begin(st, "snare", 0); Shadows.run(lv, where, "playsound minecraft:entity.evoker_fangs.attack hostile @a[distance=..32] ~ ~ ~ 1.4 0.6"); hit = EntityTypes.INTERACTION.create(lv, EntitySpawnReason.EVENT); if (hit != null) { hit.addTag("bm.snare"); Vec3 q = mid(); hit.setPos(q.x, q.y, q.z); lv.addFreshEntity(hit); Shadows.runAs(hit, "data merge entity @s {width:2.3f,height:2.7f,response:1b}"); }
			boolean bold = Shadows.BRAVE.contains(st.r.key) || Temper.EVIL.contains(st.r.key) || big; Life.face(f, st.r, bold ? "serious" : "panic", 200); if (Dangers.has(st.r.key, "sn.held")) Words.say(p, f, Dangers.word(st.r.key, "sn.held"), Chatter.Kind.URGENT, bold ? "serious" : "panic", ""); p.sendOverlayMessage(Component.literal(name + (big ? " is caught!" : " is caught! Hit the tentacle!")).withColor(0xFF9A5A));
		}
		if (!held) return; double up = Math.min(.9, (k - WARN - 3) * .06), w = k * .5; f.getNavigation().stop(); f.setTarget(null); f.setNoGravity(true); f.setDeltaMovement(Vec3.ZERO); f.setPos(where.x + Math.sin(w) * .05, where.y + up, where.z + Math.cos(w) * .05); f.resetFallDistance();
		if (k % 26 == 0 && !big && !Shadows.BRAVE.contains(st.r.key)) Life.gesture(f, Rooms.rnd(2) == 0 ? "shiver" : "flinch", 22, -1); if (k % 30 == 10) p.sendOverlayMessage(Component.literal(mine ? "It's coming for " + name + "! Hit the tentacle!" : name + " is caught! Hit the tentacle!").withColor(mine ? 0xFF4040 : 0xFF9A5A)); if (hit != null) { Vec3 q = mid(); hit.setPos(q.x, q.y, q.z); if (k % 6 == 0) lv.sendParticles(new net.minecraft.core.particles.DustParticleOptions(0xFFE08A, 1f), q.x, q.y + 1, q.z, 3, .3, .4, .3, 0); }
		if (big && k == WARN + SHAKE && Life.chance(.85)) { Life.gesture(f, "cheer", 24, -1); Shadows.run(lv, where, "playsound minecraft:entity.ravager.roar neutral @a[distance=..32] ~ ~ ~ 0.8 1.1"); p.sendOverlayMessage(Component.literal(name + " tears loose!").withColor(0xFFE08A)); let(true); }
	}
	private Vec3 mid() { Vec3 a = mire.position(), b = st.f.position(), v = b.subtract(a); double n = v.length(); return n < 3 ? b.subtract(0, .3, 0) : b.subtract(v.scale(1.3 / n)); }
	/** (Glue.beforeSend, by way of either of them) */
	static void each(ServerLevel l) { for (Snare s : ALL) if (s.lv == l && !s.mire.isRemoved()) { int k = Life.now - s.from; Vec3 m = s.mire.position().add(0, .1, 0), f = s.st.f.position(); s.arm.pull = s.done ? null : k < WARN - 6 ? m.lerp(f, .3).add(0, 4 + Math.sin(k * .3) * .4, 0) : f.add(0, s.st.f.getBbHeight() * .45, 0); double a = Math.toDegrees(Math.atan2(-(f.x - m.x), f.z - m.z)); s.arm.each(l, m, (float) a + 180, 1.1); } }
	static void stopping() { for (Snare s : List.copyOf(ALL)) { if (s.hit != null) s.hit.discard(); s.arm.gone(); s.st.f.setNoGravity(false); } ALL.clear(); }
}
