package net.blackmarket.companion.life;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 3.7r: THE PETS OF THE HOUSE. The owner: "Follower's rooming or visiting pet followers may give them treats, belly rubs, or ask them to do tricks (sit, fetch, lay down, roll over, play dead). Bender usually listens (though he can get distracted). Nia and Henry *might* listen, but cats usually do their own thing."
 * One who's in the room with one of them (its room, or on a visit, either way round) goes over; and it does it, or it doesn't, its own way. Nothing's used up. Lines: nights.txt (tk.*).
 */
final class Tricks {
	private Tricks() {}

	/** how often each does as it's asked, in a hundred */
	private static final Map<String, Integer> HEEDS = Map.of("bender", 80, "bones", 70, "nia", 40, "gdoodle", 35, "henry", 25);
	private static final Map<String, String> ASKED = Map.of("sit", "sit", "fetch", "fetch", "down", "lie down", "roll", "roll over", "dead", "play dead");
	static final List<String> KINDS = List.of("treat", "belly", "sit", "fetch", "down", "roll", "dead");

	private static final class Act { Rooms.Live a, b; Life.S x, y; String kind; boolean heeds; int stage, at, since = Life.now; Props.Prop stick; Vec3 far; boolean back; }
	private static final List<Act> ON = new ArrayList<>();
	static void stopping() { for (Act t : ON) if (t.stick != null) t.stick.discard(); ON.clear(); }
	static boolean in(Life.S st) { for (Act t : ON) if (t.x == st || t.y == st) return true; return false; }
	static boolean pet(String key) { return HEEDS.containsKey(key); }

	/** (Town, every other second) */
	static boolean choose(ServerLevel lv, List<Rooms.Live> home, String only) {
		List<Rooms.Live> all = new ArrayList<>(home); Collections.shuffle(all);
		for (Rooms.Live b : all) {
			if (!pet(b.r.key) || only == null && !Habits.may(b, "tricked") || !(Life.STATES.get(b.host) instanceof Life.S y) || !able(y) || RoomDays.sick(b, lv)) continue;
			for (Rooms.Live a : all) {
				if (a == b || pet(a.r.key) || !Dangers.has(a.r.key, "tk.ask") || only == null && !Habits.may(a, "tricks") || !(Life.STATES.get(a.host) instanceof Life.S x) || !able(x) || a.host.level() != lv || a.host.distanceTo(b.host) > 9 || Ties.out(UUID.fromString(a.r.owner), a.r.key, b.r.key)) continue;
				Rooms.Scan room = (b.visiting == null ? b : a).scan;
				if (!room.cells.contains(a.host.blockPosition()) || !room.cells.contains(b.host.blockPosition())) continue;
				Act t = new Act(); t.a = a; t.b = b; t.x = x; t.y = y; t.kind = only != null ? only : KINDS.get(Rooms.rnd(KINDS.size()));
				t.heeds = Rooms.rnd(100) < HEEDS.get(b.r.key) || t.kind.equals("treat");
				if (t.kind.equals("belly") && b.r.key.equals("bender")) t.heeds = true;
				ON.add(t); Habits.did(a, "tricks"); Habits.did(b, "tricked");
				hold(a, x); hold(b, y);
				Life.go(x, b.host, 1.5, 0.65); t.at = Life.now + 160;
				return true;
			}
		}
		return false;
	}
	private static boolean able(Life.S st) { return Duo.able(st) && !Duo.in(st); }
	/** its own for the moment: at home nothing else is begun while it's "room"; and a guest stays a guest */
	private static void hold(Rooms.Live l, Life.S st) { if (!st.act.isEmpty() && !st.act.equals("room")) Life.end(st); Life.begin(st, "room", 0); st.f.addTag("bm.lfz"); if (l.visiting != null) l.visitAt = Math.max(l.visitAt, Life.now - 700); }
	private static void done(Act t) {
		ON.remove(t);
		if (t.stick != null) t.stick.discard();
		for (Rooms.Live l : new Rooms.Live[] { t.a, t.b }) {
			Life.S st = l == t.a ? t.x : t.y;
			if (l.host != st.f || st.f.isRemoved()) continue;
			if (l.prop != null) { if (!l.prop.done) l.prop.discard(); l.prop = null; }
			if (l == t.b && (t.kind.equals("sit") || t.kind.equals("down")) && t.y.f.isInSittingPose()) { st.f.setOrderedToSit(false); st.f.setInSittingPose(false); }
			Life.letGo(st);
			if (st.lying == 0 && !Trance.active(st.f) && !Barefoot.posed(st.f) && !FootSpa.active(st.f)) st.f.removeTag("bm.lfz");
			if (!Trance.active(st.f)) Life.gesture(st.f, "stop", 0, -1);
			if (l.visiting == null) { Life.end(st); l.nextAct = Life.now + 80 + Rooms.rnd(100); } else { st.moveTo = null; st.moveToE = null; }
		}
	}
	private static void say(Act t, boolean trainer, String key) {
		Life.S st = trainer ? t.x : t.y, o = trainer ? t.y : t.x; ServerPlayer p = null;
		for (ServerPlayer q : ((ServerLevel) st.f.level()).players()) if (!q.isSpectator() && q.distanceTo(st.f) < 15 && (p == null || q.distanceTo(st.f) < p.distanceTo(st.f))) p = q;
		String s = Ties.word(st.r.key, key, o.r.key);
		if (p == null || s == null || Chatter.hushed(p)) return;
		if (s.contains("{trick}")) s = Rooms.with(s, "{trick}", ASKED.get(t.kind));
		Words.say(p, st.f, s, Chatter.Kind.PACK, "", "");
	}
	private static void face(Life.S a, Life.S b, int ticks) { Life.hold(a, Care.toward(a.f.position(), b.f.position()), ticks); a.lookId = b.f.getId(); a.lookUntil = Life.now + ticks; }

	/** (Life, every tick) */
	static void run() {
		for (Act t : List.copyOf(ON)) {
			var f = t.x.f; var g = t.y.f;
			if (t.a.host != f || t.b.host != g || f.isRemoved() || g.isRemoved() || !f.isAlive() || !g.isAlive() || !(f.level() instanceof ServerLevel lv) || g.level() != lv || t.x.lying != 0 || t.y.lying != 0 || !t.x.act.equals("room") || !t.y.act.equals("room") || !t.a.task.isEmpty() || !t.b.task.isEmpty() || Life.now - t.since > 900) { done(t); continue; }
			if (t.stick != null && t.stage < 4) fly(t);
			switch (t.stage) {
				case 0 -> {
					if (f.distanceTo(g) > 2 && Life.now < t.at) { if (Life.now % 20 == 0 && t.y.moveTo == null) face(t.y, t.x, 40); break; }
					if (f.distanceTo(g) > 3.2) { done(t); break; }
					t.x.moveTo = null; t.x.moveToE = null; f.getNavigation().stop(); face(t.x, t.y, 160); face(t.y, t.x, 160);
					boolean give = t.kind.equals("treat");
					Life.gesture(f, give || t.kind.equals("belly") ? "scribble" : t.kind.equals("fetch") ? "throw" : "point", t.kind.equals("belly") ? 150 : give ? 40 : 34, g.getId());
					say(t, true, give ? "tk.treat" : t.kind.equals("belly") ? "tk.belly" : "tk.ask");
					if (t.kind.equals("fetch")) toss(lv, t);
					t.stage = 1; t.at = Life.now + (give ? 34 : 44);
				}
				case 1 -> {
					if (Life.now < t.at) break;
					String fed = "minecraft:" + Away.FOOD.getOrDefault(t.b.r.key, "bone");
					if (t.kind.equals("treat")) { RoomLife.hold(t.b, fed, 90, "", false); eat(t); say(t, false, "tk.treat"); t.stage = 3; t.at = Life.now + 100; break; }
					if (!t.heeds) {
						// (it's thinking of something else)
						Life.letGo(t.y); t.y.lookId = -1; say(t, false, "tk.no");
						if (Rooms.rnd(2) == 0) Life.go(t.y, Rooms.spot(t.b.visiting == null ? t.b : t.a), 0.6, 0.7); else Life.gesture(g, new String[] { "spin", "tilt", "hop", "stretch" }[Rooms.rnd(4)], 40, -1);
						t.stage = 2; t.at = Life.now + 80; break;
					}
					switch (t.kind) {
						case "belly" -> { Life.gesture(g, "belly", 130, -1); say(t, false, "tk.belly"); }
						case "sit" -> { g.setOrderedToSit(true); g.setInSittingPose(true); say(t, false, "tk.do"); }
						case "down" -> { g.setOrderedToSit(true); g.setInSittingPose(true); Life.gesture(g, "headdown", 100, -1); say(t, false, "tk.do"); }
						case "roll" -> { Life.gesture(g, "roll", 34, -1); say(t, false, "tk.do"); }
						case "dead" -> { Life.gesture(g, "dead", 100, -1); Life.face(g, t.y.r, "asleep", 90); say(t, false, "tk.do"); }
						default -> { Life.letGo(t.y); if (t.stick != null) Life.go(t.y, t.far, 0.7, 1.0); }                       // (after it!)
					}
					t.stage = t.kind.equals("fetch") ? 4 : 2; t.at = Life.now + (t.kind.equals("belly") ? 124 : t.kind.equals("roll") ? 46 : t.kind.equals("fetch") ? 140 : 96);
				}
				case 4 -> {                                                                                 // (fetch: there, and back again with it)
					if (!t.back && (g.position().distanceTo(t.far) < 1.6 || Life.now >= t.at)) {
						if (t.stick != null) { t.stick.discard(); t.stick = null; }
						RoomLife.hold(t.b, "minecraft:stick", 400, "", false); t.back = true; t.at = Life.now + 160; t.y.moveTo = null; Life.go(t.y, f, 1.4, 0.85); break;
					}
					if (t.back && (g.distanceTo(f) < 2 || Life.now >= t.at)) { t.y.moveTo = null; t.y.moveToE = null; g.getNavigation().stop(); face(t.y, t.x, 80); if (t.b.prop != null) { t.b.prop.discard(); t.b.prop = null; } say(t, false, "tk.do"); t.stage = 2; t.at = Life.now + 40; }
				}
				case 2 -> {
					if (Life.now < t.at) { if (t.kind.equals("belly") && t.heeds && Life.now % 24 == 0) Life.particles(g, "minecraft:heart", 1); break; }
					if (t.kind.equals("sit") || t.kind.equals("down")) { g.setOrderedToSit(false); g.setInSittingPose(false); }
					if (t.kind.equals("belly")) { Life.gesture(g, "stop", 0, -1); if (!t.heeds) say(t, true, "tk.not"); }
					else say(t, true, t.heeds ? "tk.good" : "tk.not");
					Life.gesture(f, t.heeds ? "clap" : "shrug", 34, g.getId());
					if (t.heeds) { Life.face(g, t.y.r, "happy", 100); Life.particles(g, "minecraft:heart", 3); if (!t.kind.equals("belly")) { face(t.y, t.x, 80); RoomLife.hold(t.b, "minecraft:" + Away.FOOD.getOrDefault(t.b.r.key, "bone"), 70, "", false); eat(t); } }
					Ties.closer(UUID.fromString(t.a.r.owner), t.x, t.y, t.heeds ? 5 : 2);
					t.stage = 3; t.at = Life.now + 80;
				}
				default -> { if (Life.now >= t.at) done(t); }
			}
		}
	}
	private static void eat(Act t) { for (int i = 1; i <= 3; i++) Duo.later(12 * i, () -> { if (!t.y.f.isRemoved()) Life.at(t.y.f, "playsound minecraft:entity.generic.eat neutral @a[distance=..10] ~ ~ ~ 0.35 1.2"); }); }

	/** a stick, across the room */
	private static void toss(ServerLevel lv, Act t) {
		Rooms.Scan s = (t.b.visiting == null ? t.b : t.a).scan; Vec3 best = null; double bd = 0;
		for (int i = 0; i < 12 && !s.stands.isEmpty(); i++) { Vec3 v = Vec3.atBottomCenterOf(s.stands.get(Rooms.rnd(s.stands.size()))); double d = Math.min(6, v.distanceTo(t.x.f.position())); if (d > bd) { bd = d; best = v; } }
		if (best == null) { t.heeds = false; t.far = t.y.f.position(); return; }
		t.far = best;
		Duo.later(14, () -> {
			if (!ON.contains(t) || t.x.f.isRemoved()) return;
			t.stick = Seat.prop(lv, t.x.f.position().add(0, 1.1, 0), 0, Props.stack("minecraft:stick"));
			if (t.stick != null) { t.stick.t0 = Life.now; t.stick.landed = true; Seat.turn(t.stick.e, new org.joml.Quaternionf(), 0.45f, 0); }
			Life.at(t.x.f, "playsound minecraft:entity.snowball.throw neutral @a[distance=..12] ~ ~ ~ 0.5 0.9");
		});
	}
	private static void fly(Act t) {
		int el = Life.now - t.stick.t0; if (el > 16 || t.stick.e == null) return;
		double u = Math.min(1, el / 16.0); Vec3 v = t.stick.from.add(t.far.add(0, 0.05, 0).subtract(t.stick.from).scale(u)).add(0, 4 * u * (1 - u), 0);
		t.stick.e.snapTo(v.x, v.y, v.z, el * 40 % 360, 0);
		if (el == 16) { Seat.turn(t.stick.e, new org.joml.Quaternionf().rotateX((float) Math.PI / 2), 0.45f, 0); Life.at(t.stick.e, "playsound minecraft:block.wood.hit neutral @a[distance=..12] ~ ~ ~ 0.5 1.4"); }
	}
}
