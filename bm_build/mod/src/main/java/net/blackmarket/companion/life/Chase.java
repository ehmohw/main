package net.blackmarket.companion.life;

import net.blackmarket.companion.body.Crew;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.ScoreHolder;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 3.6g: "WAIT FOR ME!" The owner: "IF Emma has her wraithfire form unlocked, but the player has it deactivate, and they start to fly away in creative, she may
 * temporarily activate it and try to catch up ... Once landed, she will return back to normal and the mode must stay off in setting."
 * The form is worked by the pack from your own switch (bm.emst). It's shown as on only while the pack's clock runs (before / after, round Ticks.tick) and put
 * straight back, so the switch you see, and the one that's saved, is never touched - not even by a crash in mid-air.
 */
public final class Chase {
	private Chase() {}

	private static final class On { TamableAnimal f; int since, landing = -1; boolean caught; Integer was; boolean lent; TamableAnimal with, left; boolean held; int pickBy, leftAt; }
	private static final Map<UUID, On> ON = new HashMap<>();
	private static final Map<UUID, Integer> LAST = new HashMap<>(), AWAY = new HashMap<>(), LENT_WC = new HashMap<>();
	private static final List<String> GO = List.of("Hey! HEY! Wait for ME!", "No FAIR! ...Okay. You asked for it. WINGS!", "You're not leaving me down here with the CHICKENS!", "Oh, it's a RACE now? It's a RACE!");
	private static final List<String> GOT = List.of("Caught you! Did you see me? Did you SEE me?", "HA! Slowpoke!", "Oh, wow. You can see EVERYTHING from up here.");

	static void init() {
		// 4.1r: Shift-punching Wraithfire Emma triggers "Fly with me" auto-lift (cancels punch damage, waits for sneak release via p130/carry/click)
		net.fabricmc.fabric.api.event.player.AttackEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
			if (level.isClientSide() || !player.isShiftKeyDown() || !(player instanceof ServerPlayer p) || p.isSpectator()) return net.minecraft.world.InteractionResult.PASS;
			net.minecraft.world.entity.Entity e = target;
			if (target instanceof net.minecraft.world.entity.Interaction box) {
				var body = net.blackmarket.companion.body.Bodies.of(box);
				if (body != null && body.host != null) e = body.host;
				else if (box.getVehicle() != null) e = box.getVehicle();
			}
			if (!(e instanceof TamableAnimal f) || f.getOwner() != p || !f.isAlive()) return net.minecraft.world.InteractionResult.PASS;
			if (!f.entityTags().contains("bm.emmapet") || !f.entityTags().contains("bm.emwfs") || f.entityTags().contains("bm.emcar")) return net.minecraft.world.InteractionResult.PASS;
			if (!f.entityTags().contains("bm.emwl")) {
				p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("Emma is still transforming into her Wraithfire Form!").withColor(0xD8A8FF));
				return net.minecraft.world.InteractionResult.SUCCESS;
			}
			var s = p.level().getServer();
			if (s == null) return net.minecraft.world.InteractionResult.PASS;
			s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), "execute as " + p.getStringUUID() + " at @s run function bm:p130/carry/click");
			return net.minecraft.world.InteractionResult.SUCCESS;
		});
	}

	static boolean active(ServerPlayer p) { return ON.containsKey(p.getUUID()); }
	static void stopping() { for (On o : ON.values()) { if (o.f != null) o.f.setNoGravity(false); down(o); } ON.clear(); LAST.clear(); AWAY.clear(); }

	private static Integer get(MinecraftServer s, ScoreHolder h, String obj) {
		var o = s.getScoreboard().getObjective(obj);
		var i = o == null ? null : s.getScoreboard().getPlayerScoreInfo(h, o);
		return i == null ? null : i.value();
	}

	private static void set(MinecraftServer s, ScoreHolder h, String obj, Integer v) {
		var o = s.getScoreboard().getObjective(obj);
		if (o == null) return;
		if (v == null) s.getScoreboard().resetSinglePlayerScore(h, o); else s.getScoreboard().getOrCreatePlayerScore(h, o).set(v);
	}

	/** (Ticks: the pack's clock is about to run) */
	public static void before(MinecraftServer s) {
		for (ServerPlayer q : s.getPlayerList().getPlayers()) net.blackmarket.companion.gear.Treads.tickFast(q);
		LENT_WC.clear();
		for (ServerPlayer q : s.getPlayerList().getPlayers()) {
			if (q.getVehicle() instanceof TamableAnimal f && f.isAlive() && f.entityTags().contains("bm.emcar")) {
				// 4.2b: Temporarily hold Wraithfire charge & lance timers during carried flight so p130/st/*/air never fires attacks or charged strikes!
				Integer wc = get(s, f, "bm.emwc");
				if (wc != null && wc > 0) { LENT_WC.put(f.getUUID(), wc); set(s, f, "bm.emwc", 0); }
				set(s, f, "bm.emln", 0);
				if (f.getTarget() != null) f.setTarget(null);
			}
		}
		for (var e : ON.entrySet()) {
			ServerPlayer p = s.getPlayerList().getPlayer(e.getKey());
			if (p == null) continue;
			On o = e.getValue();
			o.was = get(s, p, "bm.emst"); o.lent = true;
			set(s, p, "bm.emst", 1);
		}
	}

	/** (Ticks: ...and has run) */
	public static void after(MinecraftServer s) {
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			if (p.getVehicle() instanceof TamableAnimal f && f.isAlive()) {
				Integer wc = LENT_WC.remove(f.getUUID());
				if (wc != null) set(s, f, "bm.emwc", wc);
			}
			tickCarry(p);
		}
		LENT_WC.clear();
		for (var e : ON.entrySet()) {
			On o = e.getValue();
			ServerPlayer p = s.getPlayerList().getPlayer(e.getKey());
			if (!o.lent || p == null) continue;
			o.lent = false;
			set(s, p, "bm.emst", o.was);
		}
	}

	/** (Life, every tick) */
	static void tick(MinecraftServer s) {
		ON.entrySet().removeIf(e -> { if (s.getPlayerList().getPlayer(e.getKey()) != null) return false; e.getValue().f.setNoGravity(false); down(e.getValue()); return true; });
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			On o = ON.get(p.getUUID());
			if (o == null) { if (Life.now % 5 == 0) start(s, p); continue; }
			if (!fly(s, p, o)) { down(o); ON.remove(p.getUUID()); LAST.put(p.getUUID(), Life.now); }
		}
	}

	/** 4.1j/4.1p: Happy Ghast-style smooth 3D flight when riding Wraithfire Emma ("Fly with me").
	 *  Runs in after() so p130/carry/tick can never zero out A/S/D/Space motion! */
	private static void tickCarry(ServerPlayer p) {
		if (!(p.getVehicle() instanceof TamableAnimal f) || !f.isAlive() || !f.entityTags().contains("bm.emcar")) return;
		// 4.2b: Block flying if Emma's Wraithfire transform animation hasn't finished yet (bm.emwl is set only after transformation completes!)
		if (!f.entityTags().contains("bm.emwl") && p.level().getServer() instanceof MinecraftServer ms) {
			p.stopRiding();
			ms.getCommands().performPrefixedCommand(ms.createCommandSourceStack().withSuppressedOutput(), "execute as " + f.getStringUUID() + " at @s run function bm:p130/carry/end");
			p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("Emma is still transforming into her Wraithfire Form!").withColor(0xD8A8FF));
			return;
		}
		if (!f.entityTags().contains("bm.emwfs") || !(f.level() instanceof net.minecraft.server.level.ServerLevel lv)) return;
		f.setNoGravity(true);
		f.resetFallDistance();
		f.getNavigation().stop();
		// 4.2b: Never let Emma target, attack, lunge, or fire charged strikes/lances while carrying the player in flight!
		if (f.getTarget() != null) f.setTarget(null);
		if (f.level().getServer() instanceof MinecraftServer ms) {
			set(ms, f, "bm.emln", 0);
			Integer st = get(ms, f, "bm.ems");
			if (st != null && st == 12) set(ms, f, "bm.ems", 11);
		}
		float yaw = p.getYRot();
		f.setYRot(yaw); f.setYBodyRot(yaw); f.setYHeadRot(yaw);
		var inp = p.getLastClientInput();
		Vec3 want = Vec3.ZERO;
		if (inp.forward()) {
			// Full 3D look vector just like Happy Ghast flight: look up/down while holding W to climb/descend smoothly
			want = want.add(Vec3.directionFromRotation(p.getXRot(), yaw));
		}
		if (inp.backward()) {
			want = want.add(Vec3.directionFromRotation(0f, yaw).scale(-0.65));
		}
		if (inp.left() || inp.right()) {
			Vec3 right = Vec3.directionFromRotation(0f, yaw + 90f);
			want = want.add(right.scale(inp.right() ? 0.65 : -0.65));
		}
		if (want.lengthSqr() > 1e-4) {
			double maxSpeed = 0.70;                                          // (4.4, the owner: "a bit more speed")
			double len = want.length();
			if (len > 1.0) want = want.scale(1.0 / len);
			want = want.scale(maxSpeed);
		}
		if (inp.jump()) {
			want = new Vec3(want.x, Math.max(want.y, 0.44), want.z);
		}
		if (want.y > 0 && !lv.noBlockCollision(f, f.getBoundingBox().move(0, 0.28, 0))) {
			want = new Vec3(want.x, 0, want.z);
		}
		Vec3 cur = f.getDeltaMovement();
		double lerp = want.lengthSqr() > 1e-4 ? 0.32 : 0.24;
		Vec3 next = new Vec3(
			cur.x + (want.x - cur.x) * lerp,
			cur.y + (want.y - cur.y) * lerp,
			cur.z + (want.z - cur.z) * lerp
		);
		if (next.lengthSqr() < 1e-4 && want.lengthSqr() < 1e-4) next = Vec3.ZERO;
		f.setDeltaMovement(next);
		f.needsSync = true;
	}

	private static void start(MinecraftServer s, ServerPlayer p) {
		if (!p.isCreative() || !p.getAbilities().flying) { AWAY.remove(p.getUUID()); return; }
		if (Life.now - LAST.getOrDefault(p.getUUID(), -100000) < 1200) return;
		Integer own = get(s, p, "bm.emwf"), on = get(s, p, "bm.emst");
		if (own == null || own != 1 || on != null && on == 1) return;                       // (not hers yet; or it's on already)
		for (TamableAnimal f : Crew.mine(p, 40)) {
			var i = Crew.info(f);
			Life.S st = Life.STATES.get(f);
			if (i == null || !i.key().equals("emma") || st == null) continue;
			Integer eth = get(s, f, "bm.eme");
			if (eth != null && eth > 0 || Life.busy(st) || st.lying != 0 || f.getTarget() != null || f.entityTags().contains("bm.lfwalk") || f.entityTags().contains("bm.ffpet")) return;
			if (p.getY() - f.getY() < 5 && f.distanceTo(p) < 12) { AWAY.remove(p.getUUID()); return; }
			if (AWAY.merge(p.getUUID(), 5, Integer::sum) < 15) return;                    // (you've really gone, not just hopped)
			AWAY.remove(p.getUUID());
			if (!st.act.isEmpty() || st.scene != null) Life.end(st);
			On o = new On();
			o.f = f; o.since = Life.now;
			ON.put(p.getUUID(), o);
			who(p, o);
			Words.say(p, f, GO.get(ThreadLocalRandom.current().nextInt(GO.size())), Chatter.Kind.URGENT, "surprised", "");
			return;
		}
	}

	// ------------------------------------------------------------------------------------------------ somebody in her arms (3.6n)
	/** too big for her, or at home in the air already */
	private static final java.util.Set<String> NOT = java.util.Set.of("emma", "apo", "sovereign", "bloo", "bones", "kw", "lightbringer", "chaos");

	public static boolean carried(net.minecraft.world.entity.Entity e) { for (On o : ON.values()) if (o.held && o.with == e) return true; return false; }

	/** who she'll take: the nearest she can lift; and, of any others, who hears that she's sorry */
	private static void who(ServerPlayer p, On o) {
		var near = new java.util.ArrayList<Life.S>();
		for (Life.S st : Life.crew(p)) if (st.f != o.f && st.f.distanceTo(o.f) < 14 && !Life.busy(st) && st.lying == 0 && st.f.getTarget() == null && !st.f.entityTags().contains(Trance.TAG)) near.add(st);
		near.sort(java.util.Comparator.comparingDouble(a -> a.f.distanceToSqr(o.f)));
		for (Life.S st : near) if (!NOT.contains(st.r.key)) { o.with = st.f; break; }
		if (o.with == null) return;
		for (Life.S st : near) if (st.f != o.with) { o.left = st.f; break; }
	}

	/** down to them first, then up: true while she's still on her way there */
	private static boolean fetch(ServerPlayer p, On o) {
		TamableAnimal f = o.f, w = o.with;
		Life.S st = Life.STATES.get(w);
		if (o.pickBy == 0) o.pickBy = Life.now + 70;
		if (st == null || !w.isAlive() || w.level() != f.level() || Life.busy(st) || w.getTarget() != null || Life.now > o.pickBy) { o.with = null; o.left = null; return false; }
		w.getNavigation().stop();
		Vec3 to = w.position().subtract(f.position());
		double d = to.length();
		if (d > 1.3) {
			f.setNoGravity(true);
			f.setDeltaMovement(to.scale(Math.min(0.8, d * 0.25) / d));
			float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
			f.setYRot(yaw); f.setYBodyRot(yaw); f.setYHeadRot(yaw);
			return true;
		}
		if (!st.act.isEmpty() || st.scene != null) Life.end(st);
		o.held = true;
		Life.begin(st, "carried", 0);
		Life.particles(w, "minecraft:poof", 6);
		Words.say(p, f, fill("emma", "y.take", w), Chatter.Kind.URGENT, "happy", "");
		if (o.left != null) o.leftAt = Life.now + 70;
		return false;
	}

	private static String fill(String key, String what, TamableAnimal other) {
		String l = Dangers.word(key, what);
		var i = Crew.info(other);
		return l == null || i == null ? l : l.replace("{other}", Ties.name(i.key()));
	}

	/** each tick: they're where her arms will be at the next one (both are moved by it, so they stay together on every screen) */
	private static void hold(ServerPlayer p, On o) {
		TamableAnimal f = o.f, w = o.with;
		Life.S st = Life.STATES.get(w);
		if (st == null || !w.isAlive() || w.level() != f.level() || w.isOrderedToSit() || w.isPassenger()) { down(o); return; }
		if (!st.act.equals("carried")) Life.begin(st, "carried", 0);
		Vec3 ahead = Vec3.directionFromRotation(0, f.getYRot()).scale(0.45 + f.getBbWidth() / 2), at = f.position().add(f.getDeltaMovement()).add(ahead.x, o.landing >= 0 ? 0.05 : -0.15, ahead.z);
		w.getNavigation().stop();
		w.setNoGravity(true); w.resetFallDistance(); w.setDeltaMovement(Vec3.ZERO);
		w.setPos(at.x, at.y, at.z);
		w.setYRot(f.getYRot()); w.setYBodyRot(f.getYRot()); w.setYHeadRot(f.getYRot());
		if (Life.now % 40 == 0) Life.gesture(f, "hug", 46, w.getId());
		if (o.left == null) { if (o.leftAt == 0) { o.leftAt = Life.now + 80; } else if (o.leftAt > 0 && Life.now >= o.leftAt && Words.say(p, w, Dangers.word(st.r.key, "y.up"), Chatter.Kind.ANSWER, "surprised", "")) o.leftAt = -1; return; }
		// (3.6n: "She apologizes to whomever she leaves behind if there's 3 followers active", and they've something to say to that)
		if (Life.now < o.leftAt) return;
		if (Words.say(p, f, fill("emma", "y.sorry", o.left), Chatter.Kind.ANSWER, "sad", "")) {
			TamableAnimal l = o.left;
			var i = Crew.info(l);
			o.left = null; o.leftAt = Life.now + 200;
			Life.gesture(l, "wave", 40, f.getId());
			if (i != null) Words.say(p, l, Dangers.word(i.key(), "y.left"), Chatter.Kind.ANSWER, "", "");
		}
	}

	/** set down (or let go of, wherever they are: gently) */
	private static void down(On o) {
		TamableAnimal w = o.with;
		if (w == null || !o.held) return;
		o.held = false; o.with = null;
		w.setNoGravity(false); w.resetFallDistance();
		w.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOW_FALLING, 200, 0, false, false));
		Life.S st = Life.STATES.get(w);
		if (st != null && st.act.equals("carried")) Life.end(st);
		if (o.f != null && o.f.isAlive()) Life.gesture(o.f, "stop", 0, -1);
	}

	/** false: it's over */
	private static boolean fly(MinecraftServer s, ServerPlayer p, On o) {
		boolean on = fly1(s, p, o);
		if (on && o.held) hold(p, o);
		return on;
	}

	private static boolean fly1(MinecraftServer s, ServerPlayer p, On o) {
		TamableAnimal f = o.f;
		Integer eth = get(s, f, "bm.eme");
		boolean up = eth != null && eth > 0;
		if (!f.isAlive() || f.level() != p.level() || f.isOrderedToSit() || f.isPassenger() || p.isSpectator()) { if (f.isAlive() && up) set(s, f, "bm.eme", 1); f.setNoGravity(false); return false; }
		if (!up) {                                                                           // (still changing: the pack's own moment)
			if (Life.now - o.since > 200) return false;
			return p.getAbilities().flying || Life.now - o.since < 100;
		}
		if (f.isNoAi()) return true;
		f.resetFallDistance();
		if (o.landing < 0 && !p.getAbilities().flying) o.landing = Life.now;
		if (o.landing >= 0 && p.getAbilities().flying) o.landing = -1;                       // (off again!)
		Vec3 back = Vec3.directionFromRotation(0, p.getYRot() + 35).scale(-2.2);
		Vec3 to = p.position().add(back.x, o.landing >= 0 ? 0 : 0.2, back.z).subtract(f.position());
		double d = to.length();
		if (o.landing >= 0 && (f.onGround() && Life.now - o.landing > 10 || Life.now - o.landing > 160)) {
			f.setNoGravity(false);
			set(s, f, "bm.eme", 1);                                                          // (the pack's own way down, at its next second)
			return false;
		}
		if (d > 60) { f.teleportTo(p.getX() + back.x * 3, p.getY(), p.getZ() + back.z * 3); return true; }      // (hopelessly behind)
		f.getNavigation().stop();
		if (o.with != null && !o.held && fetch(p, o)) return true;
		if (o.landing >= 0 && p.onGround() && d < 6) { f.setNoGravity(false); f.setDeltaMovement(to.x * 0.08, Math.max(-0.35, f.getDeltaMovement().y), to.z * 0.08); return true; }
		f.setNoGravity(true);
		f.setDeltaMovement(d < 0.4 ? Vec3.ZERO : to.scale(Math.min(1.7, d * 0.16) / d));
		float yaw = d > 3 ? (float) Math.toDegrees(Math.atan2(-to.x, to.z)) : p.getYRot();
		f.setYRot(yaw); f.setYBodyRot(yaw); f.setYHeadRot(yaw);
		if (!o.caught && d < 2.5) { o.caught = true; Words.say(p, f, GOT.get(ThreadLocalRandom.current().nextInt(GOT.size())), Chatter.Kind.ANSWER, "happy", ""); }
		return true;
	}
}
