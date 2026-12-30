package net.blackmarket.companion.life;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * 3.7r: TWO THINGS FOR AFTER DARK, both get-togethers of their own kind (RoomLife.Party). The owner: "Do 6 & 7."
 *   PILLOW   a sleepover's no sleepover without one: everybody for themselves, and feathers all over the place. Nobody's hurt, and nothing's broken.
 *   GHOST    on a stormy night they sit down round a candle, and tell each other stories. At the worst of it there's a clap of thunder and out it goes. And one of them can't sleep, after.
 * Lines: nights.txt (pf.*, gh.*).
 */
final class Nights {
	private Nights() {}

	/** who jumps out of their skin; the rest say they didn't */
	private static final Set<String> JUMPY = Set.of("galax", "emma", "pearl", "fishy", "pistachio", "kettle", "ashur", "glitch", "nia", "bender", "bones", "gem", "gdoodle", "sovereign", "apo", "bloo", "chef");
	private static final class Fly { Props.Prop p; Vec3 to; Rooms.Live at; int t0 = Life.now; }
	private static final List<Fly> AIR = new ArrayList<>();
	private static final List<Rooms.Live> UP = new ArrayList<>();
	static void stopping() { for (Fly f : AIR) f.p.discard(); AIR.clear(); UP.clear(); }

	private static void feathers(Rooms.Live l, int n) { Life.at(l.host, String.format(java.util.Locale.ROOT, "particle minecraft:item{item:\"minecraft:feather\"} ~ ~%.2f ~ 0.3 0.3 0.3 0.08 %d", l.host.getBbHeight() + 0.3, n)); Life.at(l.host, "particle minecraft:poof ~ ~0.8 ~ 0.2 0.2 0.2 0.02 3"); }
	private static void thump(Rooms.Live l) { Life.at(l.host, "playsound minecraft:block.wool.hit neutral @a[distance=..14] ~ ~ ~ 1 " + (0.7 + Rooms.rnd(5) / 10.0)); }

	/** (RoomLife.run, each second) false: they're worn out */
	static boolean pillow(ServerLevel lv, RoomLife.Party p, ServerPlayer near) {
		if (Life.now < p.next) return true;
		if (p.step > 0 && p.until - Life.now < 180) {
			if (p.won) return p.until - Life.now > 30;
			p.won = true;
			for (Rooms.Live l : p.who) if (Life.STATES.get(l.host) instanceof Life.S st) { if (Care.on(st)) Care.end(st); drop(l); Life.gesture(l.host, "laugh", 70, -1); Life.face(l.host, st.r, "happy", 160); feathers(l, 10); }
			Rooms.Live w = p.who.get(Rooms.rnd(p.who.size()));
			if (near != null) Words.say(near, w.host, Dangers.word(w.r.key, "pf.win"), Chatter.Kind.PACK, "happy", "");
			for (Rooms.Live l : p.who) if (l.visiting == null) { Tidy.feathers(lv, l, p.mid == null ? l.host.position() : p.mid); break; }
			return true;
		}
		List<Rooms.Live> throwers = p.who.stream().filter(l -> !RoomLife.petLike(l.r.key)).toList();
		Rooms.Live who = !throwers.isEmpty() ? throwers.get(p.step % throwers.size()) : p.who.get(p.step % p.who.size());
		List<Rooms.Live> targets = throwers.size() >= 2 ? throwers.stream().filter(l -> l != who).toList() : p.who.stream().filter(l -> l != who).toList();
		Rooms.Live on = targets.isEmpty() ? who : targets.get(Rooms.rnd(targets.size()));
		boolean first = p.step++ == 0; p.next = Life.now + 40 + Rooms.rnd(20);
		for (Rooms.Live l : p.who) {
			if (!(Life.STATES.get(l.host) instanceof Life.S st)) continue;
			st.moveTo = null; l.host.getNavigation().stop();
			float yaw = Care.toward(l.host.position(), (l == who ? on : who).host.position());
			if (RoomLife.petLike(l.r.key)) {
				Life.hold(st, yaw, 60);
				if (!first && !Life.busy(st)) Life.gesture(l.host, new String[] { "playbow", "hop", "pounce", "wiggle" }[Rooms.rnd(4)], 22, (l == who ? on : who).host.getId());
				continue;
			}
			if (!Care.on(st)) { if (!Care.holds(st, "swing", "bm:home_pillow", yaw, Math.max(60, p.until - Life.now - 190))) { Life.hold(st, yaw, 60); if (l.prop == null || l.prop.done) RoomLife.hold(l, "bm:home_pillow", 200, "", false); } }
		}
		if (first) { for (Rooms.Live l : p.who) Life.face(l.host, Life.STATES.get(l.host).r, "happy", 400); if (near != null) RoomDays.owe(near, who.host, who.r.key, "pf.go", "happy"); return true; }
		boolean canThrow = !RoomLife.petLike(who.r.key) && !RoomLife.petLike(on.r.key) && who != on;
		if (Life.STATES.get(who.host) instanceof Life.S a && !Care.on(a)) Life.gesture(who.host, a.r.animal() ? "pounce" : "lunge", 16, on.host.getId());
		// (every third one's thrown - pets join in by bouncing and chasing feathers, never tossing or taking pillows)
		if (canThrow && p.step % 3 == 0) {
			Fly f = new Fly(); f.at = on; Vec3 from = who.host.position().add(0, 1.0, 0); f.p = Seat.prop(lv, from, Rooms.rnd(360), Props.stack("bm:home_pillow"));
			if (f.p != null) { f.p.landed = true; Seat.turn(f.p.e, new Quaternionf(), 0.6f, 0); f.to = on.host.position().add(0, 0.9, 0); AIR.add(f); Life.at(who.host, "playsound minecraft:entity.snowball.throw neutral @a[distance=..12] ~ ~ ~ 0.5 0.7"); }
		} else if (canThrow) Duo.later(8, () -> { if (on.host != null) hit(on); });
		else feathers(who, 5);
		if (near != null && p.step % 4 == 2 && Chatter.quiet(near)) Words.say(near, who.host, Ties.word(who.r.key, "pf.hit", on.r.key), Chatter.Kind.PACK, "happy", "");
		return true;
	}
	private static void hit(Rooms.Live l) { if (l.host == null || !(Life.STATES.get(l.host) instanceof Life.S st)) return; feathers(l, 7); thump(l); if (!Care.on(st)) Life.gesture(l.host, "flinch", 12, -1); }
	private static void drop(Rooms.Live l) { if (l.prop != null) { if (!l.prop.done) l.prop.discard(); l.prop = null; } }

	/** (Life, every tick) */
	static void run() {
		for (Fly f : List.copyOf(AIR)) {
			int el = Life.now - f.t0; double u = el / 11.0;
			if (u >= 1 || f.p.e == null || f.p.e.isRemoved()) { AIR.remove(f); f.p.discard(); hit(f.at); continue; }
			Vec3 v = f.p.from.add(f.to.subtract(f.p.from).scale(u)).add(0, 2.4 * u * (1 - u), 0); f.p.e.snapTo(v.x, v.y, v.z, el * 33 % 360, 0);
		}
	}

	/** (RoomLife.run, each second) false: that's enough of that */
	static boolean ghost(ServerLevel lv, RoomLife.Party p, ServerPlayer near) {
		if (p.seat != null && p.seat.e != null && !p.won) Life.at(p.seat.e, "particle minecraft:small_flame ~ ~0.3 ~ 0.005 0.01 0.005 0 1");
		if (Life.now < p.next) return true;
		if (p.step == 0) {
			p.step = 1; p.next = Life.now + 60;
			if (p.mid != null) { p.seat = Seat.prop(lv, p.mid.add(0, 0.16, 0), 0, Props.stack("bm:home_candle")); if (p.seat != null) { p.seat.landed = true; Seat.turn(p.seat.e, new Quaternionf(), 0.5f, 0); } }
			for (Rooms.Live l : p.who) if (Life.STATES.get(l.host) instanceof Life.S st) { st.moveTo = null; l.host.getNavigation().stop(); if (p.mid != null) Life.hold(st, Care.toward(l.host.position(), p.mid), 1400); RoomLife.down(l); Life.face(l.host, st.r, "serious", 300); }
			return true;
		}
		int k = p.step - 1, n = Math.min(3, p.who.size());                                       // (tell, hear; tell, hear; ...)
		if (k >= n * 2) {
			if (p.won) return false;
			p.won = true; p.next = Life.now + 120;                                                  // (and then)
			Life.at(p.host.host, "playsound minecraft:entity.lightning_bolt.thunder neutral @a[distance=..24] ~ ~8 ~ 1.2 0.8");
			if (p.seat != null && p.seat.e != null) { Life.at(p.seat.e, "particle minecraft:smoke ~ ~0.3 ~ 0.03 0.06 0.03 0.01 12"); Life.at(p.seat.e, "playsound minecraft:block.candle.extinguish neutral @a[distance=..12] ~ ~ ~ 1 1"); }
			for (Rooms.Live l : p.who) if (Life.STATES.get(l.host) instanceof Life.S st) { boolean j = JUMPY.contains(l.r.key); Life.gesture(l.host, j ? "flinch" : "laugh", j ? 14 : 40, -1); Life.face(l.host, st.r, j ? "surprised" : "happy", 100); }
			return true;
		}
		if (near != null && !Chatter.quiet(near) && p.until - Life.now > 300) { p.next = Life.now + 20; return true; }
		Rooms.Live a = p.who.get(k / 2), b = p.who.get((k / 2 + 1) % p.who.size()), who = k % 2 == 0 ? a : b;
		p.step++; p.next = Life.now + (k % 2 == 0 ? 210 : 130);
		for (Rooms.Live l : p.who) if (Life.STATES.get(l.host) instanceof Life.S st) { st.lookId = who.host.getId(); st.lookUntil = Life.now + 220; if (l != who && JUMPY.contains(l.r.key) && Life.chance(0.4)) Life.gesture(l.host, "shiver", 40, -1); }
		Life.gesture(who.host, k % 2 == 0 ? "spread" : JUMPY.contains(who.r.key) ? "flinch" : "nod", k % 2 == 0 ? 60 : 24, -1);
		if (k % 2 == 0 && Life.chance(0.6)) Life.at(p.host.host, "playsound minecraft:" + new String[] { "ambient.cave", "block.wooden_door.open", "entity.lightning_bolt.thunder" }[Rooms.rnd(3)] + " neutral @a[distance=..24] ~ ~6 ~ 0.35 0.7");
		if (near != null) Words.say(near, who.host, Dangers.word(who.r.key, k % 2 == 0 ? "gh.tell" : "gh.hear"), Chatter.Kind.PACK, "", "");
		return true;
	}
	/** (RoomLife.over) and off to bed with the lot of them; all but one */
	static void after(RoomLife.Party p) {
		if (p.step < 3) return;
		List<Rooms.Live> can = new ArrayList<>(p.who); can.removeIf(l -> l.host == null || l.visiting != null || Life.STATES.get(l.host) == null);
		if (can.isEmpty()) return;
		if (can.stream().anyMatch(l -> JUMPY.contains(l.r.key))) can.removeIf(l -> !JUMPY.contains(l.r.key));
		Rooms.Live l = can.get(Rooms.rnd(can.size()));
		l.awake = Life.now + 3000; UP.add(l); Ties.feel(UUID.fromString(l.r.owner), l.r.key, "tired", "a ghost story", 14000);
		Duo.later(500 + Rooms.rnd(400), () -> up(l));
	}
	private static void up(Rooms.Live l) {
		UP.remove(l);
		if (l.host == null || !(l.host.level() instanceof ServerLevel lv) || !(Life.STATES.get(l.host) instanceof Life.S st) || st.lying != 0) return;
		for (ServerPlayer p : lv.players()) if (!p.isSpectator() && p.distanceTo(l.host) < 14) { st.lookId = p.getId(); st.lookUntil = Life.now + 100; RoomDays.owe(p, l.host, l.r.key, "gh.up", "surprised"); break; }
		Life.gesture(l.host, "shiver", 40, -1);
	}
}
