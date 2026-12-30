package net.blackmarket.companion.life;

import net.blackmarket.companion.body.Crew;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 3.7h: YOU'VE STOPPED MOVING. The owner: "Followers don't always just fall asleep if you go AFK. They may talk and wonder why you haven't moved in so long. They may express concern. They may poke you. They may try to
 * entice you with food. They may throw something light at you (like a snowball or pebble). Nothing will actually move or damage you." It's a real standstill (not a step, not a look, no menu, no rod out) from 2
 * minutes on (4.1x: raised from 45 s), one thing at a time, fewer as it goes on; and somebody's glad when you're back. What's held out or thrown is only a picture of the thing (life/Props). Lines: away.txt, aw.*.
 */
final class Away {
	private Away() {}

	private static final class At {
		float yaw, pitch; Vec3 pos = Vec3.ZERO; int since = 0, next = 0, done = 0; boolean owl; UUID who; String last = "";
		Life.S st; String act = ""; int until;                                               // (on its way over)
	}
	private static final class Fly { Display.ItemDisplay e; Vec3 from; net.minecraft.world.entity.LivingEntity to; int t0, dur; String item; }
	private static final Map<UUID, At> PLAYERS = new HashMap<>();
	private static final List<Fly> FLYING = new ArrayList<>();
	static void stopping() { PLAYERS.clear(); for (Fly f : FLYING) if (f.e != null) f.e.discard(); FLYING.clear(); }

	static final Map<String, String> FOOD = Map.ofEntries(Map.entry("emma", "bread"), Map.entry("celi", "cooked_cod"), Map.entry("leo", "bread"), Map.entry("cecil", "cookie"), Map.entry("demo", "bread"), Map.entry("pearl", "bread"),
		Map.entry("tul", "cookie"), Map.entry("fishy", "dried_kelp"), Map.entry("dennis", "pumpkin_pie"), Map.entry("pistachio", "cookie"), Map.entry("ashur", "bread"), Map.entry("chef", "rabbit_stew"), Map.entry("neighbor", "pumpkin_pie"),
		Map.entry("ava", "apple"), Map.entry("pearlq", "mushroom_stew"), Map.entry("bloo", "beef"), Map.entry("bender", "bone"), Map.entry("bones", "cod"), Map.entry("capshun", "cookie"), Map.entry("kettle", "cookie"),
		Map.entry("henry", "cod"), Map.entry("nia", "feather"), Map.entry("glitch", "bread"), Map.entry("gdoodle", "wheat_seeds"), Map.entry("gem", "cake"), Map.entry("keeper", "bread"), Map.entry("vexis", "bread"), Map.entry("emerson", "bread"), Map.entry("axel", "pumpkin_pie"), Map.entry("aristo", "sweet_berries"), Map.entry("fract", "glow_berries"), Map.entry("galax", "cookie"), Map.entry("patch", "cookie"), Map.entry("vivi", "golden_carrot"), Map.entry("allie", "cookie"), Map.entry("zib", "cookie"), Map.entry("steve", "cooked_beef"));
	private static final Map<String, String> TOSS = Map.ofEntries(Map.entry("cecil", "cookie"), Map.entry("pearl", "paper"), Map.entry("fishy", "flint"), Map.entry("dennis", "flint"), Map.entry("ashur", "flint"), Map.entry("chef", "carrot"),
		Map.entry("neighbor", "flint"), Map.entry("bender", "cocoa_beans"), Map.entry("capshun", "paper"), Map.entry("kettle", "sugar"), Map.entry("nia", "flint"), Map.entry("glitch", "slime_ball"), Map.entry("gdoodle", "gold_nugget"), Map.entry("axel", "flint"), Map.entry("gameboy", "stone_button"), Map.entry("aristo", "paper"), Map.entry("fract", "quartz"), Map.entry("galax", "snowball"), Map.entry("patch", "brick"), Map.entry("vivi", "gold_nugget"), Map.entry("allie", "pink_dye"), Map.entry("zib", "glowstone_dust"), Map.entry("steve", "snowball"));

	/** (Life, every half second, for each player) */
	static void tick(ServerPlayer p, boolean fight) {
		At a = PLAYERS.computeIfAbsent(p.getUUID(), u -> new At());
		boolean stir = fight || p.position().distanceToSqr(a.pos) > 0.01 || Math.abs(p.getYRot() - a.yaw) > 0.3f || Math.abs(p.getXRot() - a.pitch) > 0.3f || p.isUsingItem() || p.fishing != null || p.isSpectator()
			|| p.isSleeping() || p.isDeadOrDying() || p.containerMenu != p.inventoryMenu || p.hurtTime > 0;
		if (stir || a.since == 0) {
			int stood = a.since == 0 ? 0 : Life.now - a.since;
			a.pos = p.position(); a.yaw = p.getYRot(); a.pitch = p.getXRot(); a.since = Life.now; a.next = Life.now + 2400; a.owl = false; a.act = ""; a.st = null;
			if (a.done > 0 && stood > 2600 && !fight && !p.isDeadOrDying() && !p.isSpectator()) back(p, a);
			a.done = 0;
			return;
		}
		int t = Life.now - a.since;
		if (!a.act.isEmpty()) { over(p, a); return; }
		if (Life.now < a.next || Life.player(p).chatter == 0 || !Chatter.quiet(p)) return;
		if (Pranks.on(p) || RoomDays.owing(p)) { a.next = Life.now + 200; return; }                                        // (its punch line was talked over, and never said)
		List<Life.S> can = new ArrayList<>();
		java.util.Set<TamableAnimal> seen = new java.util.HashSet<>();
		for (TamableAnimal f : Crew.mine(p, 14)) {
			Life.S st = Life.STATES.get(f);
			if (st != null && st.lying == 0 && st.scene == null && !Duo.in(st) && !Zoomies.in(st) && !Trance.active(f) && !Footwear.swapping(f) && Dangers.has(st.r.key, "aw.1") && seen.add(f)) can.add(st);
		}
		// Include nearby at-home followers so they also react when you go AFK inside or near their room!
		String pid = p.getUUID().toString();
		for (Rooms.Live l : Rooms.LIVE.values()) {
			TamableAnimal f = l.host;
			if (f == null || !f.isAlive() || f.level() != p.level() || !pid.equals(l.r.owner) || f.distanceTo(p) > 14 || !seen.add(f)) continue;
			Life.S st = Life.STATES.get(f);
			if (st != null && st.lying == 0 && st.scene == null && !Duo.in(st) && !Zoomies.in(st) && !Trance.active(f) && !Barefoot.posed(f) && !Footwear.swapping(f) && Dangers.has(st.r.key, "aw.1")) can.add(st);
		}
		if (can.isEmpty()) { a.next = Life.now + 200; return; }
		var r = ThreadLocalRandom.current();
		// (some of them stay up with you, the nights you're gone)
		if (!a.owl && t > 1800) { a.owl = true; for (Life.S st : can) if (r.nextInt(100) < 55) st.noSleepUntil = Math.max(st.noSleepUntil, a.since + Idle.SLEEP_AFTER + 1800 + r.nextInt(4200)); }
		Life.S st = can.get(r.nextInt(can.size()));
		if (can.size() > 1 && st.f.getUUID().equals(a.who)) st = can.get((can.indexOf(st) + 1) % can.size());
		boolean up = Life.free(st) && !st.f.isOrderedToSit() && !st.f.isPassenger();
		List<String> acts = new ArrayList<>(List.of(t > 6000 ? "aw.2" : "aw.1"));
		if (a.done > 0) {
			if (up) acts.add("aw.poke");
			if (up && FOOD.containsKey(st.r.key) && Dangers.has(st.r.key, "aw.food")) acts.add("aw.food");
			if (Dangers.has(st.r.key, "aw.throw") && !st.f.isOrderedToSit() && st.f.distanceTo(p) > 2) { acts.add("aw.throw"); acts.add("aw.throw"); }
		}
		if (acts.size() > 1) acts.remove(a.last);
		String act = acts.get(r.nextInt(acts.size()));
		a.next = Life.now + (int) ((t > 12000 ? 4800 : 1800) * (0.8 + r.nextDouble() * 0.8));
		boolean stern = Modes.stern(st.f);
		st.lookId = p.getId(); st.lookUntil = Life.now + 120;
		if (act.equals("aw.poke") || act.equals("aw.food")) {
			a.st = st; a.act = act; a.until = Life.now + 140;
			Life.begin(st, "come over", 260); Life.go(st, p, act.equals("aw.poke") ? 1.1 : 1.5, 0.75);
		} else if (act.equals("aw.throw")) {
			if (!say(p, st, act, "smirk", "lunge")) return;
			toss(st, p, TOSS.getOrDefault(st.r.key, "snowball"));
		} else if (!say(p, st, act, act.equals("aw.2") ? stern ? "angry" : "worried" : stern ? "serious" : "surprised", act.equals("aw.2") ? "lean" : "tilt")) return;
		a.who = st.f.getUUID(); a.last = act; a.done++;
	}

	/** one's come over: a poke, or something nice held up in front of you */
	private static void over(ServerPlayer p, At a) {
		Life.S st = a.st;
		if (st == null || !st.f.isAlive() || Life.now > a.until || st.lying != 0) { a.act = ""; a.st = null; return; }
		if (!st.arrived && st.f.distanceTo(p) > 2.1) return;
		String act = a.act; a.act = ""; a.st = null;
		if (act.equals("aw.poke")) {
			if (say(p, st, act, Modes.stern(st.f) ? "serious" : "happy", "point")) Life.at(p, "playsound minecraft:entity.player.attack.nodamage neutral @a[distance=..10] ~ ~ ~ 0.5 1.6");
		} else if (say(p, st, act, "happy", "")) {
			Props.held(st.f, "minecraft:" + FOOD.get(st.r.key), 110, "", new Vec3(0, st.f.getBbHeight() * 0.62, 0.75), 0.45);
			Life.at(st.f, "particle minecraft:happy_villager ~ ~1 ~ 0.4 0.3 0.4 0 5");
		}
		st.actUntil = Life.now + 90;
	}

	private static void back(ServerPlayer p, At a) {
		TamableAnimal who = null;
		for (TamableAnimal f : Crew.mine(p, 14)) { Life.S st = Life.STATES.get(f); if (st == null || st.lying != 0 || st.scene != null || Trance.active(f) || !Dangers.has(st.r.key, "aw.back")) continue; if (who == null || f.getUUID().equals(a.who)) who = f; }
		String pid = p.getUUID().toString();
		for (Rooms.Live l : Rooms.LIVE.values()) {
			TamableAnimal f = l.host;
			if (f == null || !f.isAlive() || f.level() != p.level() || !pid.equals(l.r.owner) || f.distanceTo(p) > 14) continue;
			Life.S st = Life.STATES.get(f);
			if (st == null || st.lying != 0 || st.scene != null || Trance.active(f) || !Dangers.has(st.r.key, "aw.back")) continue;
			if (who == null || f.getUUID().equals(a.who)) who = f;
		}
		if (who == null || Chatter.hushed(p)) return;
		say(p, Life.STATES.get(who), "aw.back", Modes.stern(who) ? "serious" : "happy", Modes.stern(who) ? "nod" : "cheer");
	}

	private static boolean say(ServerPlayer p, Life.S st, String k, String face, String move) {
		return Words.say(p, st.f, Dangers.word(st.r.key, k), Chatter.Kind.ANSWER, face, st.f.isOrderedToSit() ? "" : move);
	}

	/** something light, in an arc, onto your chest: a picture of it, and a puff where it lands. It doesn't touch you */
	/** (Pranks) at another of them */
	static void snowball(Life.S st, net.minecraft.world.entity.LivingEntity at) { toss(st, at, "snowball"); }
	static void toss(Life.S st, net.minecraft.world.entity.LivingEntity p, String item) {
		if (!(st.f.level() instanceof ServerLevel l) || p.level() != l) return;
		Fly f = new Fly();
		f.from = st.f.position().add(0, st.f.getBbHeight() * 0.8 + 0.2, 0); f.to = p; f.item = item; f.t0 = Life.now + 5; f.dur = 8 + (int) Math.min(10, st.f.distanceTo(p));
		f.e = Props.spawn(l, f.from, "teleport_duration:1,billboard:\"center\",item_display:\"ground\",transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[0.7f,0.7f,0.7f]}");
		if (f.e == null) return;
		f.e.getSlot(0).set(Props.stack("minecraft:" + item));
		Life.at(st.f, "playsound minecraft:entity.snowball.throw neutral @a[distance=..14] ~ ~ ~ 0.6 1.1");
		FLYING.add(f);
	}

	/** (each tick) */
	static void fly() {
		for (var it = FLYING.iterator(); it.hasNext();) {
			Fly f = it.next();
			if (f.e.isRemoved() || f.to.isRemoved() || f.to.level() != f.e.level()) { f.e.discard(); it.remove(); continue; }
			double u = (Life.now - f.t0) / (double) f.dur;
			if (u < 0) continue;
			Vec3 to = f.to.position().add(0, f.to.getBbHeight() * 0.7, 0), at = f.from.add(to.subtract(f.from).scale(Math.min(1, u))).add(0, 1.1 * 4 * u * (1 - u), 0);
			if (u < 1) { f.e.snapTo(at, 0, 0); continue; }
			Life.at(f.e, f.item.equals("snowball") ? "particle minecraft:item_snowball ~ ~ ~ 0.15 0.15 0.15 0.05 10" : "particle minecraft:item{item:\"minecraft:" + f.item + "\"} ~ ~ ~ 0.1 0.1 0.1 0.05 8");
			Life.at(f.e, f.item.equals("snowball") ? "playsound minecraft:block.snow.break neutral @a[distance=..12] ~ ~ ~ 0.7 1.2" : "playsound minecraft:entity.item.pickup neutral @a[distance=..12] ~ ~ ~ 0.4 0.7");
			f.e.discard(); it.remove();
		}
	}
}
