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
public final class Snare {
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
	/**
	 * 6.9: with no mire to do it for them. The owner: "if a mire is killed, then elite vorn/dread shadows can't immobilize your followers as easily. But they can still use their own tentacles in phase II, which slows them down and gives an opening for more damage"; "Elite vorn don't have tentacles. So they can use a gravity hold."
	 * hex: the model of a plate of light, above and below whoever it is; null, a tentacle off its own back. Three good blows on whoever's doing it, or two on the hold, and it lets go. Leave it, and it closes its hand (share: of all that one has).
	 */
	static Snare seize(ServerLevel lv, Mob boss, Life.S st, String hex, int col, ServerPlayer p, float share, String warn, BooleanSupplier on) {
		Snare s = new Snare(); s.lv = lv; s.mire = boss; s.boss = boss; s.own = true; s.share = share; s.st = st; s.big = big(st); s.col = col; s.p = p; s.on = on; s.name = st.r.name; s.hex = hex; s.arm = new Limbs(hex == null ? 1 : 0, "dsh_limb", "dsh_limbtip", 1.05f); s.arm.grown = .2f; ALL.add(s);
		Shadows.run(lv, boss.position(), "playsound minecraft:entity.evoker.prepare_attack hostile @a[distance=..40] ~ ~ ~ 1.8 0.5"); p.sendOverlayMessage(Component.literal(warn + s.name + "!").withColor(col)); return s;
	}
	/** (phase two, and no mire) whoever of p's is near enough */
	static Snare self(ServerLevel lv, Mob boss, String hex, int col, ServerPlayer p, BooleanSupplier on) {
		if (Life.now % 10 != 0) return null; List<Life.S> l = new ArrayList<>(); for (Life.S st : Life.crew(p)) if (st.f.isAlive() && st.f.level() == lv && st.f.distanceTo(boss) < 15 && !st.f.isPassenger() && !Axiom.ridden(st.f) && !st.f.isInvulnerable() && !Shadows.pawn(st.f) && !(hex != null && Elites.kin(st.f))) l.add(st); if (l.isEmpty()) return null;
		return seize(lv, boss, l.get(Rooms.rnd(l.size())), hex, col, p, .45f, hex != null ? "It's lifting " : "It's reaching for ", on);
	}
	static boolean big(Life.S st) { return HUGE.contains(st.r.key) || st.f.getBbHeight() > 2.2 || Grip.mega(st.f); }
	private boolean own; private float share = .45f; private String hex; private final net.minecraft.world.entity.Display.ItemDisplay[] plate = new net.minecraft.world.entity.Display.ItemDisplay[2]; private int blows, blowAt;
	/** it's holding somebody up by itself: it's slow, and it's open */
	boolean busy() { return own && held && !done; }
	/** 8.3i: True if this follower is currently ensnared by a Mire, Dread Shadow, or Elite Vorn (blocks Rat Pack recall rubber-banding). */
	public static boolean isHeld(Entity e) {
		if (e == null) return false;
		for (Snare s : ALL) if (!s.done && s.held && s.st != null && s.st.f == e) return true;
		return false;
	}
	/** (Duel) a blow on whoever's doing the holding */
	static void felt(LivingEntity e, ServerPlayer q) { for (Snare s : List.copyOf(ALL)) if (s.own && s.held && !s.done && s.boss == e && Life.now - s.blowAt > 8) { s.blowAt = Life.now; if (++s.blows >= 3) { q.sendOverlayMessage(Component.literal(s.name + " is free!").withColor(0xFFE08A)); s.let(true); s.thanks(); } else q.sendOverlayMessage(Component.literal(s.blows == 1 ? "Its grip's slipping! Keep hitting it!" : "Once more!").withColor(0xFFE08A)); } }
	private void thanks() { Duo.later(16, () -> { if (st.f.isAlive() && Dangers.has(st.r.key, "sn.free")) Words.say(p, st.f, Dangers.word(st.r.key, "sn.free"), Chatter.Kind.URGENT, "happy", "cheer"); }); }
	LivingEntity who() { return st.f; }
	boolean over() { return done; }
	/** it had hold of somebody: that's its turn. (It only missed: it'll have another go before long) */
	int cool() { return held ? 800 + Rooms.rnd(400) : 160; }
	/** held, and long enough that you might have done something about it */
	boolean ripe() { return !own && held && !mine && !done && Life.now - from > WARN + RIPE; }
	/** (its master) there. Whatever its honors, it's felt */
	void blow(ServerLevel l, Mob by) { if (done || !st.f.isAlive()) return; st.f.setInvulnerableTime(0); st.f.hurtServer(l, l.damageSources().indirectMagic(by, by), Math.max(20, st.f.getMaxHealth() * share)); let(false); if (st.f.isAlive()) { Life.gesture(st.f, "flinch", 30, -1); Life.face(st.f, st.r, "panic", 80); } }
	private void struck(ServerPlayer q) {
		if (done || !held) return; hits++; Vec3 a = hit.position().add(0, .7, 0); lv.sendParticles(ParticleTypes.SQUID_INK, a.x, a.y, a.z, 18, .2, .3, .2, .2); lv.sendParticles(ParticleTypes.CRIT, a.x, a.y, a.z, 14, .2, .3, .2, .4); Shadows.run(lv, a, "playsound minecraft:block.honey_block.break hostile @a[distance=..24] ~ ~ ~ 1.4 0.7"); if (hits < 2) { if (q != null) q.sendOverlayMessage(Component.literal("Again!").withColor(0xFFE08A)); return; }
		let(true); if (q != null) q.sendOverlayMessage(Component.literal(name + " is free!").withColor(0xFFE08A)); thanks();
	}
	/** freed: it's been let go of, rather than finished with */
	void let(boolean freed) { if (done) return; done = true; if (hit != null) hit.discard(); for (var q : plate) if (q != null) q.discard(); st.f.setNoGravity(false); if (st.act.equals("snare")) Life.end(st); if (freed && held && !mire.isRemoved()) Shadows.run(lv, mire.position(), "playsound minecraft:entity.squid.hurt hostile @a[distance=..24] ~ ~ ~ 1.6 0.5"); Duo.later(10, () -> { arm.gone(); ALL.remove(this); }); arm.limp = true; }

	/** (Elites.tick, Shadows.tick) */
	static void tick() { for (Snare s : List.copyOf(ALL)) try { s.one(); } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: a mire's hold", e); s.let(false); } }
	private int seen = -1;
	private void one() {
		if (done || seen == Life.now) return; seen = Life.now; int k = Life.now - from; var f = st.f; if (!on.getAsBoolean() || !f.isAlive() || f.isRemoved() || f.level() != lv || mire.isRemoved() || !mire.isAlive() || k > LATE) { let(false); return; }
		if (k < WARN) { if (k % 4 == 0) Shadows.ring(lv, f.position(), .9, col, 1.2f); if (k == WARN - 8) where = f.position(); return; }
		if (k == WARN) { if (f.position().distanceTo(where) > 6.5 || f.distanceTo(mire) > 21) { let(false); return; } }
		if (k == WARN + 3) {
			held = true; where = f.position(); if (!st.act.isEmpty()) Life.end(st); Life.begin(st, "snare", 0); Shadows.run(lv, where, "playsound minecraft:entity.evoker_fangs.attack hostile @a[distance=..32] ~ ~ ~ 1.4 0.6"); hit = EntityTypes.INTERACTION.create(lv, EntitySpawnReason.EVENT); if (hit != null) { hit.addTag("bm.snare"); Vec3 q = mid(); hit.setPos(q.x, q.y, q.z); lv.addFreshEntity(hit); Shadows.runAs(hit, "data merge entity @s {width:2.3f,height:2.7f,response:1b}"); }
			boolean bold = Shadows.BRAVE.contains(st.r.key) || Temper.EVIL.contains(st.r.key) || big; Life.face(f, st.r, bold ? "serious" : "panic", 200); if (Dangers.has(st.r.key, "sn.held")) Words.say(p, f, Dangers.word(st.r.key, "sn.held"), Chatter.Kind.URGENT, bold ? "serious" : "panic", ""); p.sendOverlayMessage(Component.literal(name + (big ? " is caught!" : " is caught! " + how())).withColor(0xFF9A5A));
		}
		if (!held) return; double up = Math.min(.9, (k - WARN - 3) * .06), w = k * .5; f.getNavigation().stop(); f.setTarget(null); f.setNoGravity(true); f.setDeltaMovement(Vec3.ZERO); f.setPos(where.x + Math.sin(w) * .05, where.y + up, where.z + Math.cos(w) * .05); f.resetFallDistance();
		if (k % 26 == 0 && !big && !Shadows.BRAVE.contains(st.r.key)) Life.gesture(f, Rooms.rnd(2) == 0 ? "shiver" : "flinch", 22, -1); if (k % 30 == 10) p.sendOverlayMessage(Component.literal(mine ? "It's coming for " + name + "! " + how() : name + " is caught! " + how()).withColor(mine ? 0xFF4040 : 0xFF9A5A)); if (hit != null) { Vec3 q = mid(); hit.setPos(q.x, q.y, q.z); if (k % 6 == 0) lv.sendParticles(new net.minecraft.core.particles.DustParticleOptions(0xFFE08A, 1f), q.x, q.y + 1, q.z, 3, .3, .4, .3, 0); }
		if (own && k % 5 == 0) { Vec3 a = boss.position().add(0, boss.getBbHeight() * .7, 0), b = f.position().add(0, f.getBbHeight() * .5, 0); if (hex != null) for (int i = 1; i < 12; i++) { Vec3 q = a.lerp(b, i / 12.0); lv.sendParticles(new net.minecraft.core.particles.DustParticleOptions(col, 1.2f), q.x, q.y, q.z, 1, .06, .06, .06, 0); } }
		if (own && k == WARN + 100) { Shadows.run(lv, where, "playsound minecraft:entity.iron_golem.attack hostile @a[distance=..40] ~ ~ ~ 1.8 0.5"); lv.sendParticles(ParticleTypes.EXPLOSION, where.x, where.y + 1.2, where.z, 4, .3, .4, .3, 0); if (f.isAlive() && !f.isInvulnerable()) { blow(lv, boss); if (f.isAlive() && share > .5f) Thrones.flat(st, 60, "dead"); } return; }
		if (big && k == WARN + SHAKE && Life.chance(share > .5f ? .4 : .85)) { Life.gesture(f, "cheer", 24, -1); Shadows.run(lv, where, "playsound minecraft:entity.ravager.roar neutral @a[distance=..32] ~ ~ ~ 0.8 1.1"); p.sendOverlayMessage(Component.literal(name + " tears loose!").withColor(0xFFE08A)); let(true); }
	}
	private String how() { return own ? hex != null ? "Hit the one that's holding them!" : "Hit it, or the tentacle!" : "Hit the tentacle!"; }
	private Vec3 mid() { if (hex != null) return st.f.position().add(0, -.4, 0); Vec3 a = mire.position(), b = st.f.position(), v = b.subtract(a); double n = v.length(); return n < 3 ? b.subtract(0, .3, 0) : b.subtract(v.scale(1.3 / n)); }
	private void plates(ServerLevel l) {
		int k = Life.now - from; float w = Math.max(.9f, st.f.getBbWidth() * 1.5f) * Math.min(1, k / (float) WARN); double h = st.f.getBbHeight(); Vec3 c = st.f.position();
		for (int i = 0; i < 2; i++) { var q = plate[i]; Vec3 at = c.add(0, i == 0 ? -.12 : h + .25, 0); if (q == null || q.isRemoved()) q = plate[i] = Shadows.show(l, at, hex, .01f, 0); q.setPos(at.x, at.y, at.z); Shadows.turn(q, w, new org.joml.Quaternionf().rotateY((i == 0 ? k : -k) * .09f)); }
	}
	/** (Glue.beforeSend, by way of either of them) */
	static void each(ServerLevel l) { for (Snare s : ALL) if (s.lv == l && !s.mire.isRemoved()) { if (s.hex != null) { if (!s.done) s.plates(l); continue; } int k = Life.now - s.from; Vec3 m = s.mire.position().add(0, .1, 0), f = s.st.f.position(); s.arm.pull = s.done ? null : k < WARN - 6 ? m.lerp(f, .3).add(0, 4 + Math.sin(k * .3) * .4, 0) : f.add(0, s.st.f.getBbHeight() * .45, 0); double a = Math.toDegrees(Math.atan2(-(f.x - m.x), f.z - m.z)); s.arm.each(l, m, (float) a + 180, 1.1); } }
	static void stopping() { for (Snare s : List.copyOf(ALL)) { if (s.hit != null) s.hit.discard(); s.arm.gone(); s.st.f.setNoGravity(false); } ALL.clear(); }
}
