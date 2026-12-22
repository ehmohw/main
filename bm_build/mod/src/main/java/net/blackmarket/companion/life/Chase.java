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

	private static final class On { TamableAnimal f; int since, landing = -1; boolean caught; Integer was; boolean lent; }
	private static final Map<UUID, On> ON = new HashMap<>();
	private static final Map<UUID, Integer> LAST = new HashMap<>(), AWAY = new HashMap<>();
	private static final List<String> GO = List.of("Hey! HEY! Wait for ME!", "No FAIR! ...Okay. You asked for it. WINGS!", "You're not leaving me down here with the CHICKENS!", "Oh, it's a RACE now? It's a RACE!");
	private static final List<String> GOT = List.of("Caught you! Did you see me? Did you SEE me?", "HA! Slowpoke!", "Oh, wow. You can see EVERYTHING from up here.");

	static boolean active(ServerPlayer p) { return ON.containsKey(p.getUUID()); }
	static void stopping() { for (On o : ON.values()) if (o.f != null) o.f.setNoGravity(false); ON.clear(); LAST.clear(); AWAY.clear(); }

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
		ON.entrySet().removeIf(e -> { if (s.getPlayerList().getPlayer(e.getKey()) != null) return false; e.getValue().f.setNoGravity(false); return true; });
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			On o = ON.get(p.getUUID());
			if (o == null) { if (Life.now % 5 == 0) start(s, p); continue; }
			if (!fly(s, p, o)) { ON.remove(p.getUUID()); LAST.put(p.getUUID(), Life.now); }
		}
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
			Words.say(p, f, GO.get(ThreadLocalRandom.current().nextInt(GO.size())), Chatter.Kind.URGENT, "surprised", "");
			return;
		}
	}

	/** false: it's over */
	private static boolean fly(MinecraftServer s, ServerPlayer p, On o) {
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
		if (o.landing >= 0 && p.onGround() && d < 6) { f.setNoGravity(false); f.setDeltaMovement(to.x * 0.08, Math.max(-0.35, f.getDeltaMovement().y), to.z * 0.08); return true; }
		f.setNoGravity(true);
		f.setDeltaMovement(d < 0.4 ? Vec3.ZERO : to.scale(Math.min(1.7, d * 0.16) / d));
		float yaw = d > 3 ? (float) Math.toDegrees(Math.atan2(-to.x, to.z)) : p.getYRot();
		f.setYRot(yaw); f.setYBodyRot(yaw); f.setYHeadRot(yaw);
		if (!o.caught && d < 2.5) { o.caught = true; Words.say(p, f, GOT.get(ThreadLocalRandom.current().nextInt(GOT.size())), Chatter.Kind.ANSWER, "happy", ""); }
		return true;
	}
}
