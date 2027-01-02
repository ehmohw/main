package net.blackmarket.companion.life;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.blackmarket.companion.mixin.DisplayAccess;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * 6.9: WHAT AXIOM LEARNS FROM THEM.
 *   THE VORN FORCEFIELD (Vorn DNA; the owner: "a blue, hexagonal, spherical forcefield that repels enemies and projectiles. Elite vorn know how to bypass it. 5 min cool down once broken. Last 60 seconds or can be broken by damage"; 8.0: "Shortern forcefields to only last 20 seconds", and then "45 seconds tier 3 only": LONG): forty-two panes about him (axiom3_art's axf_hex), and whoever's in there with him.
 *   THE DREAD SPIN (Shadow Essence; "Axiom launches himself up, folding his legs and turning them parallel, then firing his boosters so he rotates quickly. He then rams into airborne or ground enemies... Airborne enemies (such as Vorn UFOs or phantoms) crash. Vorn UFOs (minus bosses) instantly die. Ground enemies get launched up. Wither
 *   effect and dread damage are applied. 1 minute cooldown. Dread shadows know how to counter this move"). How he looks at it is client Stomp's ("ax_dspin").
 * Riding: J is the shield, H the spin. By himself, he uses either when it's called for.
 */
public final class AxiomPlus {
	private AxiomPlus() {}
	// ================================================================ the shield
	private static final int LASTS = 400, LONG = 900, AGAIN = 6000;
	private static final class Shield { TamableAnimal f; ServerPlayer p; ServerLevel lv; int lasts = LASTS, from = Life.now, hitAt = -100, hot = -1, thru = -999, arcCd; float hp, most; double r; final List<Display.ItemDisplay> pane = new ArrayList<>(); final List<Vec3> way = new ArrayList<>(); boolean told, wf; }
	private static final Map<TamableAnimal, Shield> UP = new HashMap<>(); private static final Map<java.util.UUID, Integer> NEXT = new HashMap<>(), SPIN = new HashMap<>(), HOLY_SPIN = new HashMap<>(), HOLY_ZAP = new HashMap<>();
	private static final Map<LivingEntity, Integer> BOSS_COUNTER_CD = new java.util.WeakHashMap<>();
	static void init() {
		net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, src, n) -> UP.isEmpty() || !stops(e, src, n));
	}
	static void stopping() { for (Shield s : List.copyOf(UP.values())) for (Display d : s.pane) d.discard(); UP.clear(); NEXT.clear(); SPIN.clear(); HOLY_SPIN.clear(); HOLY_ZAP.clear(); BOSS_COUNTER_CD.clear(); }
	/** 7.0, the owner: "Axiom had two overlapping shields for a moment": it was kept by the body he had on, and he's had a new one since (called back, swapped, through a portal), that knew nothing of the shield, nor of the wait. They're his owner's: one shield, one wait, whichever body it is, and it goes over to the new one */
	private static java.util.UUID whose(TamableAnimal f) { return f.getOwnerReference() != null ? f.getOwnerReference().getUUID() : f.getUUID(); }
	private static void adopt(TamableAnimal f, ServerLevel lv) { if (UP.containsKey(f) || f.isRemoved()) return; for (Shield s : List.copyOf(UP.values())) if (s.f != f && whose(s.f).equals(whose(f))) { UP.remove(s.f); if (UP.containsKey(f) || s.lv != lv) { for (Display d : s.pane) d.discard(); continue; } s.f = f; UP.put(f, s); } }
	/** (each second) nobody's: down with it */
	static void sweep() { if (UP.isEmpty() || Life.now % 20 != 3) return; for (Shield s : List.copyOf(UP.values())) if (s.f.isRemoved() || !s.f.isAlive()) { TamableAnimal now = null; if (!s.p.isRemoved()) for (Life.S st : Life.crew(s.p)) if (st.r.key.equals("axiom") && st.f.isAlive() && st.f.level() == s.lv) now = st.f; if (now != null) adopt(now, s.lv); else down(s, false); } }
	static boolean shielded(TamableAnimal f) { return UP.containsKey(f); }

	/** (the key; or himself) */
	static void shield(ServerPlayer p, TamableAnimal f, boolean asked) {
		if (f.level() instanceof ServerLevel l0) adopt(f, l0);
		if (!(f.level() instanceof ServerLevel lv) || UP.containsKey(f)) { if (asked) say(p, "The forcefield's up already."); return; } int left = NEXT.getOrDefault(whose(f), 0) - Life.now; if (left > 0) { if (asked) say(p, "Forcefield: ready in " + time(left)); return; } if (Axiom.jammed(f)) return;
		Shield s = new Shield(); s.f = f; s.p = p; s.lv = lv; s.wf = AxiomFire.on(f); s.lasts = Axiom.tier(p) >= 3 ? LONG : LASTS; s.r = Grip.mega(f) ? 7.2 : s.wf ? 5.6 : f.getBbHeight() < 2 ? 3.6 : 5; s.hp = s.most = 180 + 90 * Axiom.tier(p) + (Grip.mega(f) ? 150 : s.wf ? 90 : 0); int n = 42;
		for (int i = 0; i < n; i++) { double y = 1 - 2 * (i + .5) / n, q = Math.sqrt(1 - y * y), a = i * 2.399963; s.way.add(new Vec3(Math.cos(a) * q, y, Math.sin(a) * q)); Display.ItemDisplay d = Shadows.show(lv, f.position(), "axf_hex", .01f, 0); ((DisplayAccess) d).bm$setBrightness(new net.minecraft.util.Brightness(15, 15)); s.pane.add(d); }
		UP.put(f, s); Life.at(f, "playsound minecraft:block.beacon.activate neutral @a[distance=..32] ~ ~ ~ 1.4 1.6"); Life.at(f, "playsound minecraft:block.conduit.activate neutral @a[distance=..32] ~ ~ ~ 1.4 1.2");
		if (s.wf) {
			// 8.0j: Wraithfire Vorn Overclock Aegis — immediate Phase-Shock Pulse (already unlocked if Vorn DNA was given!)
			Vec3 c = mid(s); int tier = Axiom.tier(p);
			for (int i = 0; i < 32; i++) { double an = i * Math.PI * 2.0 / 32.0; lv.sendParticles(new DustParticleOptions(i % 2 == 0 ? 0x5CFF70 : 0x30C8FF, 1.9f), true, true, c.x + Math.cos(an) * 4.5, c.y, c.z + Math.sin(an) * 4.5, 2, .2, .3, .2, 0); }
			lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, true, true, c.x, c.y, c.z, 50, 2.2, 1.0, 2.2, .35);
			Life.at(f, "playsound minecraft:entity.warden.sonic_boom neutral @a[distance=..40] ~ ~ ~ 1.1 1.5");
			for (LivingEntity e : AxiomFight.near(p, lv, c, 10.5)) {
				AxiomFight.hit(p, f, lv, e, 10 + 3 * tier, e.position().subtract(c), 1.4, .45);
				e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 100, 2));
				e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0));
			}
			AxiomFire.addHeat(f, 15f);
			if (Life.STATES.get(f) instanceof Life.S st) Life.sayText(st, "VORN OVERCLOCK AEGIS: ONLINE. REFLECTING AT FULL HEAT.", Chatter.Kind.URGENT);
		} else if (Life.STATES.get(f) instanceof Life.S st) Life.sayText(st, "FORCEFIELD: RAISED. STAY INSIDE.", Chatter.Kind.URGENT);
	}
	private static String time(int t) { int s = (t + 19) / 20; return s >= 60 ? s / 60 + "m " + s % 60 + "s" : s + "s"; }
	private static void say(ServerPlayer p, String s) { p.sendOverlayMessage(Component.literal(s).withColor(0x8AD4F8)); }
	private static Vec3 mid(Shield s) { return s.f.position().add(0, Math.min(s.f.getBbHeight() * .6, 2.2), 0); }
	private static boolean elite(Entity e) { return e != null && (e.entityTags().contains("bm.velhost") || e.entityTags().contains("bm.avx")); }
	/** somebody in there with him, and it's come from out of it? */
	/** a tentacle's blow */
	static boolean through;
	private static boolean stops(LivingEntity e, DamageSource src, float n) {
		if (src.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return false; for (Shield s : UP.values()) {
			if (e.level() != s.lv || e.position().add(0, e.getBbHeight() * .5, 0).distanceTo(mid(s)) > s.r + .6 || !(e instanceof ServerPlayer || net.blackmarket.companion.Followers.isPackFollower(e))) continue; Entity by = src.getEntity(); if (by == null && src.getSourcePosition() == null || by == e || by instanceof ServerPlayer) return false;
			if (elite(by) || by != null && by.entityTags().contains("bm.usov")) { if (!s.told && elite(by)) { s.told = true; say(s.p, "It knows the forcefield! It's walking right through!"); } return false; }                                           // (they made it)
			if (through) { if (Life.now - s.thru > 200) { s.thru = Life.now; say(s.p, "Its tentacles are getting in through the gaps!"); s.lv.sendParticles(ParticleTypes.SQUID_INK, e.getX(), e.getY() + .4, e.getZ(), 10, .3, .3, .3, .05); } return false; }          // (7.8, the owner: "Dread Shadow's tentacles can strike thru the small crevices in Axiom's forcefield")
			hurt(s, n, by != null ? by.position() : src.getSourcePosition()); return true;
		} return false;
	}
	private static void hurt(Shield s, float n, Vec3 from) {
		s.hp -= Math.min(n, s.most * .2f); s.hitAt = Life.now; Vec3 v = from.subtract(mid(s)).normalize(); double b = -2; for (int i = 0; i < s.way.size(); i++) { double q = s.way.get(i).dot(v); if (q > b) { b = q; s.hot = i; } } Vec3 at = mid(s).add(v.scale(s.r));
		s.lv.sendParticles(new DustParticleOptions(s.wf ? 0x5CFF70 : 0x8AE0FF, 1.6f), at.x, at.y, at.z, 14, .5, .5, .5, 0); s.lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 10, .4, .4, .4, .2); Shadows.run(s.lv, at, "playsound minecraft:block.amethyst_block.resonate neutral @a[distance=..24] ~ ~ ~ 1.4 " + (.7 + .8 * s.hp / s.most)); if (s.hp < s.most * .3f && s.hp > 0) say(s.p, "The forcefield's cracking!");
		// 8.0j: Wraithfire Vorn Overclock — discharges a chain-arc Vorn-Plasma Ricochet Bolt at attackers!
		if (s.wf && Life.now >= s.arcCd) {
			s.arcCd = Life.now + 24;
			vornArc(s, at);
		}
	}
	private static void vornArc(Shield s, Vec3 origin) {
		List<LivingEntity> foes = AxiomFight.near(s.p, s.lv, origin, 15.0);
		if (foes.isEmpty()) return;
		foes.sort(java.util.Comparator.comparingDouble(e -> e.position().distanceToSqr(origin)));
		Vec3 prev = origin; int tier = Axiom.tier(s.p); int hits = 0;
		for (LivingEntity e : foes) {
			if (hits++ >= 3) break;
			Vec3 to = e.position().add(0, e.getBbHeight() * .5, 0);
			int steps = Math.min(18, Math.max(5, (int) (prev.distanceTo(to) * 2)));
			for (int i = 0; i <= steps; i++) {
				Vec3 q = prev.lerp(to, i / (double) steps);
				s.lv.sendParticles(new DustParticleOptions(i % 2 == 0 ? 0x5CFF70 : 0x30C8FF, 1.5f), q.x, q.y, q.z, 1, .05, .05, .05, 0);
			}
			s.lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, to.x, to.y, to.z, 10, .3, .3, .3, .2);
			AxiomFight.hit(s.p, s.f, s.lv, e, 9 + 2 * tier, to.subtract(prev), .55, .25);
			e.igniteForSeconds(2);
			prev = to;
		}
		AxiomFire.addHeat(s.f, 6f);
		Shadows.run(s.lv, origin, "playsound minecraft:entity.lightning_bolt.impact neutral @a[distance=..32] ~ ~ ~ 0.6 1.8");
	}
	private static void down(Shield s, boolean broken) {
		UP.remove(s.f); NEXT.put(whose(s.f), Life.now + AGAIN); Vec3 c = mid(s); Shadows.run(s.lv, c, broken ? "playsound minecraft:block.glass.break neutral @a[distance=..32] ~ ~ ~ 2 0.6" : "playsound minecraft:block.beacon.deactivate neutral @a[distance=..32] ~ ~ ~ 1.4 1.4"); say(s.p, broken ? "The forcefield's broken! Ready again in 5 minutes." : "The forcefield's down. Ready again in 5 minutes.");
		for (int i = 0; i < s.pane.size(); i++) { Display.ItemDisplay d = s.pane.get(i); Vec3 w = s.way.get(i); int k0 = i; for (int k = 0; k < 14; k++) { int q = k; Duo.later(k, () -> { if (d.isRemoved()) return; Vec3 a = c.add(w.scale(s.r + (broken ? q * .28 : 0))).add(0, broken ? -q * q * .03 : 0, 0); d.setPos(a.x, a.y, a.z); Shadows.turn(d, (float) (size(s) * (1 - q / 14.0)), broken ? face(w).rotateX(q * .3f + k0) : face(w)); }); } Duo.later(14, d::discard); }
	}
	private static float size(Shield s) { return (float) (s.r * .72); }
	private static Quaternionf face(Vec3 w) { return new Quaternionf().rotationTo(new Vector3f(0, 0, 1), new Vector3f((float) w.x, (float) w.y, (float) w.z)); }
	/** (Glue.beforeSend) with him, wherever he's got to; it goes round, slowly; it comes up from the ground, a row at a time; whichever was hit last is lit */
	public static void each(ServerLevel lv) {
		for (Shield s : UP.values()) if (s.lv == lv && !s.f.isRemoved()) { Vec3 c = mid(s); int age = Life.now - s.from; double turn = age * .006, cs = Math.cos(turn), sn = Math.sin(turn); boolean weak = s.hp < s.most * .3f && Life.now % 9 < 3;
			for (int i = 0; i < s.pane.size(); i++) { Vec3 w = s.way.get(i); Vec3 v = new Vec3(w.x * cs - w.z * sn, w.y, w.x * sn + w.z * cs); double up = Math.clamp((age - (v.y + 1) * 9) / 7.0, 0, 1); int h = Life.now - s.hitAt; double near = s.hot < 0 ? 0 : Math.max(0, s.way.get(s.hot).dot(w)), wave = h < 14 ? Math.max(0, 1 - Math.abs(Math.acos(Math.min(1, near)) - h * .16) * 3) : 0; Display.ItemDisplay d = s.pane.get(i); Vec3 a = c.add(v.scale(s.r + wave * .35)); d.setPos(a.x, a.y, a.z); Shadows.turn(d, (float) (size(s) * up * (1 + wave * .3) * (weak ? .93 : 1)), face(v)); } }
	}

	// ================================================================ the spin
	/** (the key; or himself) */
	static void spin(ServerPlayer p, TamableAnimal f, boolean asked) {
		if (!(f.level() instanceof ServerLevel lv)) return; Axiom.At a = Axiom.at(f); AxiomFight.Mind m = a.mind; int left = SPIN.getOrDefault(whose(f), 0) - Life.now; if (left > 0) { if (asked) say(p, "Dread Spin: ready in " + time(left)); return; }
		if (m.sky || Axiom.jammed(f) || a.grip != 0 || a.sea != 0) {
			if (asked) say(p, Axiom.jammed(f) ? "Axiom's systems are jammed." : a.grip != 0 ? "Let go of the wall before spinning." : a.sea != 0 ? "Axiom can't Dread Spin in water." : "Axiom is already mid-maneuver.");
			return;
		}
		SPIN.put(whose(f), Life.now + 1200); m.seq++; m.dash = null; m.sky = true; m.dread = true; m.since = Life.now; m.rams = 0; m.at = null; m.been.clear(); a.charge = 0; f.getNavigation().stop(); Life.gesture(f, "ax_dspin", 200, -1); AxiomFight.sound(f, "block.piston.contract", 1, .5); AxiomFight.sound(f, "entity.wither.ambient", .8, .6);
	}
	/** (AxiomFight.sky) */
	static void spinning(ServerPlayer p, TamableAnimal f, ServerLevel lv, Axiom.At a, boolean on) {
		AxiomFight.Mind m = a.mind; int t = Life.now - m.since, tier = Axiom.tier(p); double z = AxiomFight.k(f); boolean wf = AxiomFire.on(f); int lift = wf ? 8 : 10, goAt = wf ? 22 : 30;
		f.getNavigation().stop(); f.resetFallDistance(); if (on) p.resetFallDistance(); f.syncVelocity = true; f.needsSync = true;
		if (t < lift) { f.setDeltaMovement(0, Math.min(0, f.getDeltaMovement().y), 0); lv.sendParticles(wf ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.SQUID_INK, f.getX(), f.getY() + .3, f.getZ(), wf ? 7 : 4, 1, .2, 1, .03); return; }
		if (t == lift) { Axiom.boom(f); AxiomFight.boomRing(lv, f.position(), wf ? 5.5 : 4); AxiomFight.sound(f, "entity.firework_rocket.launch", 1.6, wf ? .75 : .5); if (wf) AxiomFight.sound(f, "entity.blaze.shoot", 1.4, .7); f.setNoGravity(true); }
		if (t > lift + 8) {                                                                                                     // (a jet at either end of him, pushing round)
			int arms = wf ? 3 : 2;
			for (int i = 0; i < arms; i++) { double an = t * (wf ? 1.25 : .95) + i * (Math.PI * 2.0 / arms); Vec3 e = f.position().add(Math.cos(an) * 3.2 * z, 1.1 * z, Math.sin(an) * 3.2 * z); lv.sendParticles(wf && i == 2 ? ParticleTypes.FLAME : ParticleTypes.SOUL_FIRE_FLAME, e.x, e.y, e.z, 0, Math.sin(an) * .45, 0, -Math.cos(an) * .45, 1); lv.sendParticles(new DustParticleOptions(wf && i == 1 ? 0x30C8FF : wf && i == 2 ? 0xFF7A14 : 0xD01838, 2f), e.x, e.y, e.z, 2, .1, .1, .1, 0); lv.sendParticles(ParticleTypes.LARGE_SMOKE, e.x, e.y, e.z, 1, .1, .1, .1, .01); } if (t % 3 == 0) AxiomFight.sound(f, "entity.player.attack.sweep", 1.1, .5 + Math.min(.75, t * .012)); if (t % 14 == 0) AxiomFight.sound(f, "entity.breeze.whirl", 1.4, wf ? .85 : .6);
		}
		if (t < goAt) { f.setDeltaMovement(0, t < lift + 10 ? .95 - (t - lift) * .06 : .02, 0); return; }
		int most = (wf ? 5 : 3) + tier; if (m.at == null || !m.at.isAlive() || m.been.contains(m.at)) { m.at = m.rams >= most || t > 180 ? null : pick(p, f, lv, m, on); m.from = Life.now; }
		if (m.at == null) { land(p, f, lv, a, on); return; }
		LivingEntity e = m.at; Vec3 to = e.position().add(0, e.getBbHeight() * .5 - 1.1 * z, 0), v = to.subtract(f.position()); double d = v.length();
		if (d < 2.6 * z + e.getBbWidth() * .6 + .8) { strike(p, f, lv, a, e, v.normalize(), tier); m.been.add(e); m.rams++; m.at = null; return; }
		if (Life.now - m.from > 36) { m.been.add(e); m.at = null; return; } double topSpd = wf ? 2.35 : 1.75; double go = Math.min(topSpd, d * .55 + .25) * Math.min(1, (Life.now - m.from + 2) / 5.0); f.setDeltaMovement(v.scale(go / d));
	}
	private static LivingEntity pick(ServerPlayer p, TamableAnimal f, ServerLevel lv, AxiomFight.Mind m, boolean on) {
		LivingEntity look = on && m.rams == 0 ? AxiomFight.aim(p, lv, 48) : null; if (look != null) return look;
		LivingEntity b = null, fallback = null; double bd = 1e9, fd = 1e9;
		for (LivingEntity e : AxiomFight.near(p, lv, f.position(), 46)) {
			if (m.been.contains(e)) continue;
			boolean shadow = e.entityTags().contains(Shadows.HOST);
			if (!on && shadow) continue; // Autonomous Axiom knows Dread Shadows counter Dread Spin
			boolean air = AxiomFight.flying(lv, e);
			double dist = e.distanceTo(f);
			if (!air && dist > 36) continue;
			double d = dist + (air ? 0 : 60) + (shadow ? 90 : 0);
			if (f.hasLineOfSight(e)) { if (d < bd) { bd = d; b = e; } }
			else if (dist < 24 && d < fd) { fd = d; fallback = e; }
		}
		return b != null ? b : fallback;
	}
	private static boolean headroom(ServerLevel lv, TamableAnimal f) {
		if (lv.canSeeSky(f.blockPosition().above())) return true;
		net.minecraft.core.BlockPos base = f.blockPosition();
		for (int dy = 2; dy <= 7; dy++) if (!lv.getBlockState(base.above(dy)).getCollisionShape(lv, base.above(dy)).isEmpty()) return false;
		return true;
	}
	private static void strike(ServerPlayer p, TamableAnimal f, ServerLevel lv, Axiom.At a, LivingEntity e, Vec3 way, int tier) {
		if (e.entityTags().contains(Shadows.HOST)) { counter(p, f, lv, a, e); return; }
		boolean wf = AxiomFire.on(f);
		Vec3 c = e.position().add(0, e.getBbHeight() * .5, 0); boolean air = AxiomFight.flying(lv, e), boss = AxiomFight.big(e), ufo = e.entityTags().contains("bm.vsauc") && !e.entityTags().contains("bm.boss") && !e.entityTags().contains("bm.ufo_vm");
		float n = (float) (((wf ? 32 : 26) + (wf ? 8 : 7) * tier) * (Grip.mega(f) ? 1.35 : 1));
		if (elite(e)) n *= 0.35f; // 8.1d: Only Holy Lightning attacks deal boosted damage vs Elite Vorn & Dread Shadows
		if (!Foes.spared(e, p)) {
			e.setInvulnerableTime(0);
			e.hurtServer(lv, lv.damageSources().source(ResourceKey.create(Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath("bm", "dread")), f, f), ufo ? 10000 : n);
			if (e.isAlive()) e.addEffect(new MobEffectInstance(MobEffects.WITHER, 160, 1));
			if (wf) {
				e.igniteForSeconds(5);
				AxiomFire.addHeat(f, 10f);
				// 8.0j: Blazing Dread Cyclone — fire-dread shock ring splash around every rammed target!
				for (int i = 0; i < 16; i++) {
					double an = i * Math.PI * 2.0 / 16.0;
					lv.sendParticles(i % 2 == 0 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME, c.x + Math.cos(an) * 2.4, c.y, c.z + Math.sin(an) * 2.4, 2, .15, .15, .15, .06);
				}
				for (LivingEntity splash : AxiomFight.near(p, lv, c, 4.5)) {
					if (splash == e || splash.entityTags().contains(Shadows.HOST)) continue;
					splash.setInvulnerableTime(0);
					float sdmg = (10 + 2 * tier) * (elite(splash) ? 0.35f : 1f);
					splash.hurtServer(lv, lv.damageSources().source(ResourceKey.create(Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath("bm", "dread")), f, f), sdmg);
					splash.igniteForSeconds(4);
				}
			}
		}
		if (e.isAlive() && !boss) { if (air) for (int k = 0; k < 24; k++) Duo.later(k, () -> { if (!e.isAlive() || e.onGround()) return; e.setDeltaMovement(way.x * .4, -1.5, way.z * .4); e.syncVelocity = true; lv.sendParticles(ParticleTypes.LARGE_SMOKE, e.getX(), e.getY() + .5, e.getZ(), 3, .2, .2, .2, .01); if (lv.getBlockState(e.blockPosition().below()).isSolid()) crash(p, f, lv, e); }); else { e.setDeltaMovement(way.x * .5, 1.35, way.z * .5); e.syncVelocity = true; } }
		lv.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y, c.z, 3, .5, .4, .5, 0); lv.sendParticles(ParticleTypes.SQUID_INK, c.x, c.y, c.z, 40, .3, .3, .3, .35); lv.sendParticles(new DustParticleOptions(0xFF1028, 2f), c.x, c.y, c.z, 30, .6, .6, .6, 0); AxiomFight.heavyImpact(f, lv, e, way.multiply(1, 0, 1).normalize(), .5, air ? -.2 : 1.35, 1.0); AxiomFight.sound(f, "item.mace.smash_ground_heavy", .95, .7); AxiomFight.sound(f, "entity.wither.break_block", .55, 1.2);
	}
	private static final Map<LivingEntity, Integer> FELL = new java.util.WeakHashMap<>();
	private static void crash(ServerPlayer p, TamableAnimal f, ServerLevel lv, LivingEntity e) { if (Life.now - FELL.getOrDefault(e, -100) < 40) return; FELL.put(e, Life.now); AxiomFight.dust(lv, e.position(), 1.6, 26); Shadows.run(lv, e.position(), "playsound minecraft:entity.generic.explode neutral @a[distance=..40] ~ ~ ~ 1 0.9"); if (Foes.spared(e, p)) return; e.setInvulnerableTime(0); e.hurtServer(lv, f.damageSources().mobAttack(f), 18); }
	/** "Dread shadows know how to counter this move": it isn't there; and then it is, and it's got him by the leg */
	private static void counter(ServerPlayer p, TamableAnimal f, ServerLevel lv, Axiom.At a, LivingEntity e) {
		Vec3 c = e.position(); a.mind.sky = false; a.mind.dread = false; a.mind.until = Life.now + 20; f.setNoGravity(false); Duel.rise(lv, c, "dsh_ooze", 1.8f, 24); for (int i = 0; i < 5; i++) Duel.rise(lv, c.add(Math.cos(i * 1.257) * 2, 0, Math.sin(i * 1.257) * 2), "dsh_hand", 1.6f, 26); Shadows.snd(lv, c, "lash", 2, .6); Shadows.snd(lv, c, "scream", 1.6, 1.3); say(p, "It was ready for that!");
		Life.gesture(f, "stop", 0, -1); Axiom.jam(f, 0, 90); f.setInvulnerableTime(0); f.hurtServer(lv, lv.damageSources().indirectMagic(e, e), (float) (12 + f.getMaxHealth() * .12)); Vec3 v = f.position().subtract(c).multiply(1, 0, 1); v = v.length() < .1 ? new Vec3(1, 0, 0) : v.normalize(); f.setDeltaMovement(v.x * 1.5, .7, v.z * 1.5); f.syncVelocity = true; Duo.later(12, () -> { if (f.isAlive()) { Life.gesture(f, "ax_land", 14, -1); Axiom.jam(f, 40, 80); } });
	}
	private static void land(ServerPlayer p, TamableAnimal f, ServerLevel lv, Axiom.At a, boolean on) {
		AxiomFight.Mind m = a.mind; m.at = null; if (on) { m.sky = m.dread = m.holy = false; m.until = 0; a.fly = true; a.flew = Life.now; a.way = Vec3.ZERO; Life.gesture(f, "stop", 0, -1); return; } f.setDeltaMovement(0, -1.5, 0);
		if (f.onGround() || f.isInWater() || f.getY() < lv.getMinY() || Life.now - m.since > 260) { m.sky = m.dread = m.holy = false; m.until = Life.now + 14; f.setNoGravity(false); Life.gesture(f, "ax_land", 14, -1); AxiomFight.boomRing(lv, f.position(), 4); }
	}

	// ================================================================ 8.0k: Holy Lightning (Storm Spire Spin & Sanctified Arc Field)
	private static final DustParticleOptions HOLY_GOLD = new DustParticleOptions(0xFFF2A6, 1.85f);
	private static final DustParticleOptions HOLY_CYAN = new DustParticleOptions(0x7AE8FF, 1.65f);
	private static final DustParticleOptions HOLY_WHITE = new DustParticleOptions(0xFFFFFF, 1.75f);

	/** Move 1: Jump up, spin to build sanctified voltage, then rain crashing golden-cyan lightning onto multiple foes. */
	static void holySpin(ServerPlayer p, TamableAnimal f, boolean asked) {
		if (!(f.level() instanceof ServerLevel lv)) return;
		Axiom.At a = Axiom.at(f); AxiomFight.Mind m = a.mind;
		int left = HOLY_SPIN.getOrDefault(whose(f), 0) - Life.now;
		if (left > 0) { if (asked) say(p, "Holy Storm Spire: ready in " + time(left)); return; }
		if (m.sky || Axiom.jammed(f) || a.grip != 0 || a.sea != 0) {
			if (asked) say(p, Axiom.jammed(f) ? "Axiom's systems are jammed." : "Axiom can't launch Storm Spire right now.");
			return;
		}
		HOLY_SPIN.put(whose(f), Life.now + 560);
		m.seq++; m.dash = null; m.sky = true; m.dread = false; m.holy = true; m.since = Life.now; m.rams = 0; m.at = null; m.been.clear();
		a.charge = 0; f.getNavigation().stop();
		Life.gesture(f, "ax_dspin", 76, -1);
		AxiomFight.sound(f, "block.bell.resonate", .95, 1.35);
		AxiomFight.sound(f, "block.beacon.power_select", 1.1, 1.6);
	}

	/** (AxiomFight.sky) ticks Axiom's Storm Spire Spin in midair and drops staggered Holy Lightning pillars. */
	static void stormSpinning(ServerPlayer p, TamableAnimal f, ServerLevel lv, Axiom.At a, boolean on) {
		AxiomFight.Mind m = a.mind; int t = Life.now - m.since, tier = Axiom.tier(p); double z = AxiomFight.k(f);
		f.getNavigation().stop(); f.resetFallDistance(); if (on) p.resetFallDistance(); f.syncVelocity = true; f.needsSync = true;
		if (t < 8) {
			f.setDeltaMovement(0, Math.min(0, f.getDeltaMovement().y), 0);
			lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, f.getX(), f.getY() + .6, f.getZ(), 8, 1.1, .3, 1.1, .15);
			return;
		}
		if (t == 8) {
			Axiom.boom(f); AxiomFight.boomRing(lv, f.position(), 4.5);
			AxiomFight.sound(f, "entity.breeze.wind_burst", 1.2, 1.1);
			f.setNoGravity(true);
		}
		if (t < 24) {
			f.setDeltaMovement(0, Math.max(.04, .95 - (t - 8) * .058), 0);
		} else if (t < 56) {
			f.setDeltaMovement(0, Math.sin(t * .25) * .03, 0);
		}
		if (t >= 12 && t < 54) {
			// Spinning golden-white electric halo rings charging around Axiom
			for (int i = 0; i < 3; i++) {
				double an = t * 1.1 + i * (Math.PI * 2.0 / 3.0);
				double rr = 2.6 * z + Math.sin(t * .4) * .4;
				Vec3 e = f.position().add(Math.cos(an) * rr, 1.2 * z + Math.cos(an * 2) * .3, Math.sin(an) * rr);
				lv.sendParticles(i == 0 ? HOLY_GOLD : i == 1 ? HOLY_CYAN : HOLY_WHITE, true, true, e.x, e.y, e.z, 1, .06, .06, .06, 0);
				lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, e.x, e.y, e.z, 2, .12, .12, .12, .18);
			}
			if (t % 6 == 0) AxiomFight.sound(f, "block.amethyst_block.chime", .75, .9 + Math.min(.9, t * .02));
		}
		if (t == 32) {
			int cap = (Grip.mega(f) || AxiomFire.on(f) ? 6 : 4) + tier;
			List<LivingEntity> targets = new ArrayList<>(AxiomFight.near(p, lv, f.position(), 32));
			targets.sort(java.util.Comparator.comparingDouble(e -> (elite(e) || e.entityTags().contains(Shadows.HOST) ? -1000 : 0) + e.distanceToSqr(f)));
			if (targets.size() > cap) targets = targets.subList(0, cap);
			if (targets.isEmpty()) {
				// Dramatic ground bolts around Axiom if no enemy is in range
				for (int i = 0; i < 4; i++) {
					double an = i * Math.PI * .5 + .4;
					Vec3 pt = f.position().add(Math.cos(an) * 7, -Math.min(7, f.getY() - lv.getMinY()), Math.sin(an) * 7);
					boltVisual(lv, pt.add(0, 16, 0), pt);
				}
				AxiomFight.sound(f, "entity.lightning_bolt.impact", .8, 1.25);
			} else {
				for (int i = 0; i < targets.size(); i++) {
					LivingEntity target = targets.get(i);
					int delay = i * 3;
					Duo.later(delay, () -> {
						if (!target.isAlive() || f.isRemoved()) return;
						Display.ItemDisplay spire = Shadows.show(lv, target.position().add(0, 1.4, 0), "axf_hbolt", 1.35f, Rooms.rnd(360));
						((DisplayAccess) spire).bm$setBrightness(new net.minecraft.util.Brightness(15, 15));
						Duo.later(7, spire::discard);
						strikeHolyBolt(p, f, lv, target, true);
					});
				}
			}
		}
		if (t >= 56) {
			land(p, f, lv, a, on);
		}
	}

	/** Move 2: Slam the ground to unleash branching golden-cyan lightning webs that immobilize foes for 4s. */
	static void groundZap(ServerPlayer p, TamableAnimal f, boolean asked) {
		if (!(f.level() instanceof ServerLevel lv)) return;
		Axiom.At a = Axiom.at(f); AxiomFight.Mind m = a.mind;
		int left = HOLY_ZAP.getOrDefault(whose(f), 0) - Life.now;
		if (left > 0) { if (asked) say(p, "Sanctified Arc Field: ready in " + time(left)); return; }
		if (m.sky || Axiom.jammed(f) || a.grip != 0 || a.sea != 0) {
			if (asked) say(p, Axiom.jammed(f) ? "Axiom's systems are jammed." : "Axiom can't use Sanctified Arc Field right now.");
			return;
		}
		HOLY_ZAP.put(whose(f), Life.now + 400);
		m.seq++; m.until = Life.now + 24; f.getNavigation().stop();
		Life.gesture(f, "ax_slam", 26, -1);
		AxiomFight.sound(f, "block.beacon.power_select", .95, 1.5);
		AxiomFight.sound(f, "block.amethyst_block.chime", .85, 1.3);
		int seq = m.seq;
		Duo.later(10, () -> {
			if (f.isRemoved() || !f.isAlive() || m.seq != seq) return;
			Vec3 c = f.position();
			// 8.1a: Blocky Minecraft-aesthetic Sanctified Arc Rune Ring display on the ground
			Display.ItemDisplay rune = Shadows.show(lv, c.add(0, .06, 0), "axf_hrune", 1.8f, 0);
			((DisplayAccess) rune).bm$setBrightness(new net.minecraft.util.Brightness(15, 15));
			for (int k = 1; k <= 12; k++) { int q = k; Duo.later(k * 2, () -> { if (!rune.isRemoved()) Shadows.turn(rune, 1.8f + q * .16f, new Quaternionf().rotateY(q * .18f)); }); }
			Duo.later(26, rune::discard);
			AxiomFight.sound(f, "item.mace.smash_ground_heavy", .8, 1.0);
			AxiomFight.sound(f, "entity.lightning_bolt.impact", .75, 1.35);
			lv.sendParticles(ParticleTypes.END_ROD, true, true, c.x, c.y + .4, c.z, 24, 1.2, .2, 1.2, .12);
			// 8 jagged branching lightning rays across the ground
			for (int arm = 0; arm < 8; arm++) {
				double ang = arm * (Math.PI / 4.0) + (Rooms.rnd(20) - 10) * .02;
				Vec3 prev = c.add(0, .25, 0);
				for (int step = 1; step <= 6; step++) {
					double r = step * 2.0;
					double jitter = ((step % 2 == 0 ? 1 : -1) * .55);
					Vec3 next = new Vec3(c.x + Math.cos(ang) * r - Math.sin(ang) * jitter, c.y + .25, c.z + Math.sin(ang) * r + Math.cos(ang) * jitter);
					boltVisual(lv, prev, next);
					prev = next;
				}
			}
			for (LivingEntity e : AxiomFight.near(p, lv, c, 12.5)) {
				strikeHolyBolt(p, f, lv, e, false);
			}
		});
	}

	private static void boltVisual(ServerLevel lv, Vec3 from, Vec3 to) {
		int segs = Math.min(20, Math.max(5, (int) (from.distanceTo(to) * 1.6)));
		Vec3 prev = from;
		for (int i = 1; i <= segs; i++) {
			double u = i / (double) segs;
			Vec3 target = from.lerp(to, u);
			if (i < segs) target = target.add((Rooms.rnd(11) - 5) * .09, (Rooms.rnd(11) - 5) * .06, (Rooms.rnd(11) - 5) * .09);
			for (int j = 0; j < 2; j++) {
				Vec3 pt = prev.lerp(target, j * .5);
				lv.sendParticles(i % 3 == 0 ? HOLY_WHITE : i % 2 == 0 ? HOLY_GOLD : HOLY_CYAN, true, true, pt.x, pt.y, pt.z, 1, .03, .03, .03, 0);
			}
			prev = target;
		}
		lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, true, true, to.x, to.y + .3, to.z, 12, .35, .35, .35, .22);
		lv.sendParticles(ParticleTypes.END_ROD, true, true, to.x, to.y + .3, to.z, 5, .25, .25, .25, .08);
	}

	/** Deals Holy Lightning damage (the ONLY Axiom attacks boosted vs Elite Vorn & Dread Shadows), triggering boss counters & temporary retaliation surge. */
	private static void strikeHolyBolt(ServerPlayer p, TamableAnimal f, ServerLevel lv, LivingEntity e, boolean fromSky) {
		if (Foes.spared(e, p) || !e.isAlive()) return;
		Vec3 pos = e.position().add(0, e.getBbHeight() * .5, 0);
		if (fromSky) boltVisual(lv, pos.add(0, 16, 0), pos);
		int tier = Axiom.tier(p);
		boolean isVornBoss = elite(e), isShadowBoss = e.entityTags().contains(Shadows.HOST);
		boolean isSpecial = isVornBoss || isShadowBoss;
		boolean isDarkOrAlien = isSpecial || e.entityTags().contains("bm.dread_mob") || e.entityTags().contains("bm.vorn_mob") || e.entityTags().contains("bm.vorn") || e.entityTags().contains("bm.dread");
		double mult = isSpecial ? 1.50 : isDarkOrAlien ? 1.30 : 1.0;
		double formMult = isSpecial ? 1.0 : ((Grip.mega(f) || AxiomFire.on(f)) ? 1.25 : 1.0);
		double base = (fromSky ? (18 + 4 * tier) : (12 + 3 * tier)) * mult * formMult;
		// 8.3c: Keep Holy Lightning strong vs Dread Shadows & Elite Vorn without melting them in 2 casts!
		if (isSpecial) base = Math.min(fromSky ? 22.0 : 16.0, base * 0.68);

		// 8.1d: Using Holy Lightning against an Elite Vorn or Dread Shadow provokes them into a 9-second empowered retaliation state!
		if (isVornBoss) Elites.provokeByHoly(e, p, 180);
		else if (isShadowBoss) Shadows.provokeByHoly(e, p, 180);

		// Boss counters (8-second cooldown per boss so counters stay tactical, dramatic, and prevent Holy spam!)
		if (isSpecial && Life.now >= BOSS_COUNTER_CD.getOrDefault(e, 0)) {
			BOSS_COUNTER_CD.put(e, Life.now + 160);
			if (isVornBoss) {
				// Elite Vorn counter: Grounding Coil Feedback (halves damage, skips immobilize, bounces shock arc back at Axiom)
				e.setInvulnerableTime(0);
				e.hurtServer(lv, lv.damageSources().indirectMagic(f, f), (float) (base * .5));
				for (int i = 0; i < 16; i++) {
					double an = i * Math.PI * 2.0 / 16.0;
					lv.sendParticles(new DustParticleOptions(i % 2 == 0 ? 0x5CFF70 : 0xC27DFF, 1.7f), true, true, pos.x + Math.cos(an) * 2.2, pos.y, pos.z + Math.sin(an) * 2.2, 1, .05, .1, .05, 0);
				}
				boltVisual(lv, pos, f.position().add(0, 1.5, 0));
				AxiomFight.sound(f, "item.shield.block", .9, 1.3);
				AxiomFight.sound(f, "entity.lightning_bolt.impact", .65, 1.6);
				Axiom.jam(f, 0, 40);
				f.setInvulnerableTime(0);
				f.hurtServer(lv, lv.damageSources().indirectMagic(e, e), (float) (12 + f.getMaxHealth() * .11));
				say(p, "The Vorn suit grounded Axiom's lightning and overcharged its weapons!");
				return;
			}
			if (isShadowBoss) {
				// Dread Shadow counter: Shadow-Phase Evade (sinks into ink pool, halves damage, blinks behind Axiom with a lash)
				e.setInvulnerableTime(0);
				e.hurtServer(lv, lv.damageSources().indirectMagic(f, f), (float) (base * .45));
				lv.sendParticles(ParticleTypes.SQUID_INK, true, true, pos.x, pos.y, pos.z, 36, .6, .6, .6, .16);
				Shadows.snd(lv, pos, "whisper", 1.5, .85);
				Vec3 back = f.position().subtract(Vec3.directionFromRotation(0, f.getYRot()).scale(4.5));
				if (lv.noCollision(e, e.getDimensions(e.getPose()).makeBoundingBox(back.add(0, .1, 0)))) {
					e.teleportTo(back.x, back.y, back.z);
				}
				Vec3 at2 = e.position().add(0, 1, 0);
				lv.sendParticles(ParticleTypes.SQUID_INK, true, true, at2.x, at2.y, at2.z, 28, .5, .6, .5, .12);
				Shadows.snd(lv, at2, "lash", 1.3, .9);
				f.setInvulnerableTime(0);
				f.hurtServer(lv, lv.damageSources().indirectMagic(e, e), (float) (14 + f.getMaxHealth() * .12));
				f.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 1));
				say(p, "The Dread Shadow slipped the lightning and struck back in fury!");
				return;
			}
		}

		// Full sanctified lightning hit!
		float finalHoly = isSpecial ? Duel.filterFollowerBossDmg(lv, p, e, (float) base) : (float) base;
		e.setInvulnerableTime(0);
		e.hurtServer(lv, lv.damageSources().indirectMagic(f, f), finalHoly);
		if (AxiomFire.on(f)) AxiomFire.addHeat(f, 7f);
		AxiomFight.heavyImpact(f, lv, e, pos.subtract(f.position()).multiply(1, 0, 1).normalize(), fromSky ? .4 : .2, fromSky ? .35 : .15, 1.0);
		AxiomFight.sound(f, "entity.lightning_bolt.impact", .65, fromSky ? 1.25 : 1.45);

		if (e.isAlive()) {
			if (fromSky) {
				e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 2));
				e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80, 0, false, false));
			} else {
				// Ground Zap: immobilize with crackling sanctified cage for 4 seconds!
				e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 6));
				e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0));
				e.setDeltaMovement(0, Math.min(0, e.getDeltaMovement().y), 0); e.syncVelocity = true;
				for (int k = 1; k <= 4; k++) {
					Duo.later(k * 18, () -> {
						if (!e.isAlive() || f.isRemoved() || Foes.spared(e, p)) return;
						Vec3 q = e.position().add(0, e.getBbHeight() * .5, 0);
						lv.sendParticles(HOLY_GOLD, q.x, q.y, q.z, 6, .45, .5, .45, 0);
						lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, q.x, q.y, q.z, 6, .35, .4, .35, .12);
						e.setInvulnerableTime(0);
						e.hurtServer(lv, lv.damageSources().indirectMagic(f, f), 3f);
					});
				}
			}
		}
	}

	// ================================================================ once a second or so, on his own; and every tick
	/** (AxiomFight.run) */
	static void mind(ServerPlayer p, TamableAnimal f, ServerLevel lv, Axiom.At a, boolean on) {
		adopt(f, lv); Shield s = UP.get(f); if (s != null) keep(s); if (on || Life.now % 20 != 0 || a.mind.sky || AxiomFire.busy(f) || f.isOrderedToSit() || Trance.active(f) || Life.STATES.get(f) instanceof Life.S st && st.lying != 0) return;
		if (!AxiomFight.provoked(p, f)) return; // 8.2a: Never auto-trigger AxiomPlus attacks in Passive or unprovoked Neutral mode!
		List<LivingEntity> close = AxiomFight.near(p, lv, f.position(), 24);
		if (s == null && !close.isEmpty() && Axiom.knows(p, "vorn") && NEXT.getOrDefault(whose(f), 0) < Life.now && (f.getHealth() < f.getMaxHealth() * .55 || p.getHealth() < p.getMaxHealth() * .45 && p.distanceTo(f) < 5 || close.size() >= 6)) shield(p, f, false);
		if (Axiom.knows(p, "holy")) {
			if (HOLY_ZAP.getOrDefault(whose(f), 0) < Life.now && f.onGround()) {
				int nearGround = 0; boolean bossNear = false;
				for (LivingEntity e : close) {
					if (e.distanceTo(f) <= 11.5 && !AxiomFight.flying(lv, e)) { nearGround++; if (elite(e) || e.entityTags().contains(Shadows.HOST) || AxiomFight.big(e)) bossNear = true; }
				}
				if ((nearGround >= 2 || bossNear) && Life.chance(.45)) { groundZap(p, f, false); return; }
			}
			if (HOLY_SPIN.getOrDefault(whose(f), 0) < Life.now && headroom(lv, f)) {
				List<LivingEntity> wide = AxiomFight.near(p, lv, f.position(), 30);
				if ((wide.size() >= 2 || wide.stream().anyMatch(e -> elite(e) || e.entityTags().contains(Shadows.HOST) || AxiomFight.big(e))) && Life.chance(.45)) {
					holySpin(p, f, false); return;
				}
			}
		}
		if (Axiom.knows(p, "dread") && SPIN.getOrDefault(whose(f), 0) < Life.now && headroom(lv, f)) {
			List<LivingEntity> wide = AxiomFight.near(p, lv, f.position(), 42);
			int nonShadow = 0; boolean worth = false;
			for (LivingEntity e : wide) {
				if (e.entityTags().contains(Shadows.HOST)) continue;
				boolean air = AxiomFight.flying(lv, e);
				double dist = e.distanceTo(f);
				if (!air && dist > 28) continue;
				nonShadow++;
				if (air || AxiomFight.big(e) || e.entityTags().contains("bm.dread_mob") || e.entityTags().contains("bm.vorn_mob") || e.entityTags().contains("bm.elite") || e.entityTags().contains("bm.champ") || e == f.getTarget()) worth = true;
			}
			if (nonShadow >= 2) worth = true;
			if (nonShadow > 0 && worth && Life.chance(nonShadow >= 2 ? .65 : .35)) spin(p, f, false);
		}
	}
	private static void keep(Shield s) {
		if (s.f.isRemoved() || !s.f.isAlive()) { down(s, true); return; } int age = Life.now - s.from; if (s.hp <= 0) { down(s, true); return; } if (age > s.lasts) { down(s, false); return; } if (age == s.lasts - 200) say(s.p, "The forcefield has 10 seconds left."); if (age % 40 == 0) Life.at(s.f, "playsound minecraft:block.beacon.ambient neutral @a[distance=..20] ~ ~ ~ 1 1.7");
		Vec3 c = mid(s); if (age < 20) return;
		for (Projectile q : s.lv.getEntitiesOfClass(Projectile.class, new AABB(c, c).inflate(s.r + 2.5))) { Entity o = q.getOwner(); if (o == null || o instanceof ServerPlayer || net.blackmarket.companion.Followers.isPackFollower(o) || elite(o)) continue; Vec3 v = q.position().subtract(c), m = q.getDeltaMovement(); if (v.length() > s.r + 1.6 || m.dot(v) >= 0) continue; Vec3 n = v.normalize(); q.setDeltaMovement(m.subtract(n.scale(2 * m.dot(n))).scale(1.1)); q.needsSync = true; q.syncVelocity = true; hurt(s, 5, q.position()); }
		for (Mob e : s.lv.getEntitiesOfClass(Mob.class, new AABB(c, c).inflate(s.r + 1.5))) { if (!net.blackmarket.companion.gear.Kit.hostile(e) || elite(e) || Foes.spared(e, s.p)) continue; Vec3 v = e.position().add(0, e.getBbHeight() * .5, 0).subtract(c); double d = v.length(); if (d > s.r + e.getBbWidth() * .5 + .3) continue; double k = AxiomFight.big(e) ? .22 : .6; v = d < .1 ? new Vec3(1, 0, 0) : v.scale(1 / d); e.setDeltaMovement(v.x * k, Math.max(e.getDeltaMovement().y, .12), v.z * k); e.syncVelocity = true; if (Life.now % 10 == 0) hurt(s, 1.5f, e.position()); }
	}
}
