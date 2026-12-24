package net.blackmarket.companion.life;

import net.blackmarket.companion.body.FollowerAI;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * ZOOMIES. The owner: "Give playful followers random zoomie bursts of energy like 'naruto' running in circles or jumping on the bed." Out of nowhere, once a day or so: laps of the room (or of you), arms out behind (the client's "naruto"), and somebody else as playful as it
 * may well join in; or up on a bed, and bounce, and bounce, with a flip in it. Then it has to have a sit down. The cats have theirs at three in the morning. Never when it's worn out, ill, or it's somewhere dangerous. Words: zoomies.txt (zo.*).
 */
final class Zoomies {
	private Zoomies() {}

	/** who, and how likely, beside the others */
	private static final Map<String, Double> WHO = Map.ofEntries(Map.entry("kettle", 1.6), Map.entry("bender", 1.6), Map.entry("nia", 1.6), Map.entry("emma", 1.2), Map.entry("ashur", 1.2), Map.entry("gdoodle", 1.2), Map.entry("bones", 0.8), Map.entry("glitch", 0.8), Map.entry("gem", 0.7),
		Map.entry("henry", 0.6), Map.entry("cecil", 0.6), Map.entry("pearlq", 0.5), Map.entry("pearl", 0.5), Map.entry("celi", 0.3));
	private static final Set<String> FLIPS = Set.of("emma", "ashur", "kettle", "nia", "celi", "cecil");

	private static final class Run { Life.S st; ServerPlayer p; Rooms.Live l; boolean bed, second, said, seen; List<Vec3> way = new ArrayList<>(); int i, left, stage, at = Life.now, since = Life.now, jump, jumps; BlockPos on; Vec3 mid; }
	private static final List<Run> ON = new ArrayList<>();
	static void stopping() { ON.clear(); Soar.stopping(); }
	static boolean in(Life.S st) { if (Soar.in(st)) return true;
		if (SockRun.in(st)) return true;   // [feet]
	 for (Run r : ON) if (r.st == st) return true; return false; }
	static boolean playful(String key) { return WHO.containsKey(key); }

	private static boolean up(Life.S st) { return !Ties.feels(st).equals("tired") && !st.f.entityTags().contains(Trance.TAG) && st.f.getTarget() == null && Life.now >= st.rising; }

	/** (RoomLife.choose) true: off it goes */
	static boolean home(ServerLevel lv, Rooms.Live l, Life.S st, ServerPlayer near) {
		if (Soar.home(lv, l, st, near)) return true;
		Double w = WHO.get(l.r.key);
		if (w == null || Rooms.night(lv) || RoomDays.sick(l, lv) || !Quiet.why(l).isEmpty() || !up(st) || !Life.chance(0.05 * w * (Ties.feels(st).equals("buzz") ? 3 : 1))) return false;
		return Life.chance(0.45) && Habits.may(l, "bounce") && bounce(lv, l, st, near) || Habits.may(l, "zoom") && laps(lv, l, st, near, null);
	}

	// ------------------------------------------------------------------------------------------------ laps
	/** round the room, or round p; after: it's joining in with that one */
	private static boolean laps(ServerLevel lv, Rooms.Live l, Life.S st, ServerPlayer p, Run after) {
		if (st.r.kind.equals("serpent") || st.r.kind.equals("table")) return false;
		Run r = new Run(); r.st = st; r.p = p; r.l = l; r.second = after != null;
		if (after != null) { r.way = after.way; r.i = (after.i + after.way.size() / 2) % after.way.size(); r.left = after.left; }
		else {
			if (l != null) {
				double x = 0, z = 0; for (BlockPos b : l.scan.stands) { x += b.getX() + 0.5; z += b.getZ() + 0.5; }
				x /= l.scan.stands.size(); z /= l.scan.stands.size();
				for (int k = 0; k < 12; k++) {
					double a = Math.PI * 2 * k / 12; BlockPos best = null; double bd = 1e9;
					for (BlockPos b : l.scan.stands) { if (Math.abs(b.getY() - st.f.getY()) > 1.2) continue; double dx = b.getX() + 0.5 - x - Math.cos(a) * 2.7, dz = b.getZ() + 0.5 - z - Math.sin(a) * 2.7, d = dx * dx + dz * dz; if (d < bd) { bd = d; best = b; } }
					if (best == null) continue;
					Vec3 v = Vec3.atBottomCenterOf(best); if (r.way.isEmpty() || r.way.get(r.way.size() - 1).distanceToSqr(v) > 0.5) r.way.add(v);
				}
				if (r.way.size() > 1 && r.way.get(0).distanceToSqr(r.way.get(r.way.size() - 1)) < 0.5) r.way.remove(r.way.size() - 1);
				if (r.way.size() < 5) return false;
			} else {
				for (int k = 0; k < 14; k++) { double a = Math.PI * 2 * k / 14; Vec3 v = FollowerAI.stand(lv, st.f, p.getX() + Math.cos(a) * 3.4, p.getY(), p.getZ() + Math.sin(a) * 3.4); if (v != null) r.way.add(v); }
				if (r.way.size() < 9) return false;
			}
			Vec3 at = st.f.position(); r.i = r.way.indexOf(java.util.Collections.min(r.way, Comparator.comparingDouble(v -> v.distanceToSqr(at))));
			r.left = r.way.size() * (3 + Rooms.rnd(3));
		}
		begin(r, "zoom");
		if (biped(st)) Life.gesture(st.f, "naruto", 700, -1);
		Life.face(st.f, st.r, "happy", 400);
		return true;
	}
	private static boolean biped(Life.S st) { return st.r.kind.equals("biped") || st.r.kind.equals("robe"); }
	private static void begin(Run r, String what) {
		if (!r.st.act.isEmpty()) Life.end(r.st);
		Life.begin(r.st, "zoom", 0); r.st.moveTo = null; r.st.moveToE = null;
		if (r.l != null) Habits.did(r.l, what); else Habits.did(r.st, what);
		ON.add(r);
		Life.at(r.st.f, "playsound minecraft:entity.fox.ambient neutral @a[distance=..14] ~ ~ ~ 0.25 1.8");
	}

	// ------------------------------------------------------------------------------------------------ the bed
	private static boolean bounce(ServerLevel lv, Rooms.Live l, Life.S st, ServerPlayer near) {
		if (!Idle.fitsOnBed(st) || l == null) return false;
		for (BlockPos b : l.scan.beds) if (bed(lv, l, st, near, b)) return true;
		return false;
	}
	private static boolean bed(ServerLevel lv, Rooms.Live l, Life.S st, ServerPlayer near, BlockPos b) {
		if (!clear(lv, b)) return false;
		for (Life.S o : Life.STATES.values()) if (o != st && o.lying != 0 && o.f.distanceToSqr(Vec3.atCenterOf(b)) < 9) return false;      // (somebody's asleep in it, or next to it)
		Vec3 to = Haunts.beside(lv, b, st.f.position());
		if (to == null || l != null && !l.scan.cells.contains(BlockPos.containing(to))) return false;
		Run r = new Run(); r.st = st; r.p = near; r.l = l; r.bed = true; r.on = b; r.jumps = 8 + Rooms.rnd(5);
		Direction foot = lv.getBlockState(b).getValue(BedBlock.FACING).getOpposite();
		r.mid = new Vec3(b.getX() + 0.5 + foot.getStepX() * 0.5, b.getY() + 0.5625, b.getZ() + 0.5 + foot.getStepZ() * 0.5);
		begin(r, "bounce");
		Life.go(st, to, 1.3, 1.1);
		return true;
	}
	/** a whole bed, nobody in it, and room to jump */
	private static boolean clear(ServerLevel lv, BlockPos b) {
		BlockState s = lv.getBlockState(b);
		if (!(s.getBlock() instanceof BedBlock) || s.getValue(BedBlock.PART) != BedPart.HEAD || s.getValue(BedBlock.OCCUPIED)) return false;
		BlockPos f = b.relative(s.getValue(BedBlock.FACING).getOpposite());
		for (int y = 1; y <= 3; y++) for (BlockPos q : new BlockPos[] { b.above(y), f.above(y) }) if (!lv.getBlockState(q).getCollisionShape(lv, q).isEmpty()) return false;
		return true;
	}

	// ------------------------------------------------------------------------------------------------ on it goes
	/** (Life, every tick) */
	static void run() {
		Soar.run();
		for (Run r : List.copyOf(ON)) {
			Life.S st = r.st; var f = st.f; int t = Life.now - r.at;
			if (!f.isAlive() || f.isRemoved() || !(f.level() instanceof ServerLevel lv) || !st.act.equals("zoom") || f.getTarget() != null || st.lying != 0 || Life.now - r.since > 900 || r.p != null && r.l == null && (f.distanceTo(r.p) > 16 || Life.now - Life.player(r.p).idleSince < 10 && f.distanceTo(r.p) > 5.5)) { over(r); continue; }      // (you're off: so's it)
			if (r.stage == 9) { if (t > 70) over(r); continue; }                                       // (getting its breath back)
			if (!r.said && !r.second && Life.now - r.since > 6) { r.said = true; say(r, st, r.bed ? "zo.bed" : "zo.run", null); }
			if (!r.seen && !r.second && Life.now - r.since > 70) { r.seen = true; seen(r); }
			if (r.bed) hop(lv, r, t);
			else {
				Vec3 to = r.way.get(r.i);
				if (Math.hypot(f.getX() - to.x, f.getZ() - to.z) < 1.25 || t > 24) { r.i = (r.i + 1) % r.way.size(); r.at = Life.now; if (--r.left <= 0) { puff(r); continue; } to = r.way.get(r.i); Life.go(st, to, 0.9, 1.55); f.getNavigation().moveTo(to.x, to.y, to.z, 1.55); }
				else if (st.moveTo == null) Life.go(st, to, 0.9, 1.55);
				if (Life.now % 5 == 0) Life.at(f, "particle minecraft:poof ~ ~0.05 ~ 0.08 0.02 0.08 0.01 1");
				if (Life.now % 90 == 0 && !biped(st)) Life.gesture(f, "hop", 12, -1);
			}
		}
	}

	private static void hop(ServerLevel lv, Run r, int t) {
		Life.S st = r.st; var f = st.f;
		if (r.stage == 0) {
			if (!st.arrived && f.position().distanceTo(r.mid) > 2.1 && t < 160) return;
			if (f.position().distanceTo(r.mid) > 3 || !clear(lv, r.on)) { over(r); return; }
			st.moveTo = null; f.getNavigation().stop();
			f.teleportTo(r.mid.x, r.mid.y + 0.25, r.mid.z);
			r.stage = 1; r.at = Life.now; r.jump = Life.now;
			return;
		}
		f.getNavigation().stop(); st.moveTo = null;
		double dx = (r.mid.x - f.getX()) * 0.3, dz = (r.mid.z - f.getZ()) * 0.3;
		if ((f.onGround() || f.getY() <= r.mid.y + 0.03) && Life.now - r.jump >= 6) {
			if (r.jumps-- <= 0 || !clear(lv, r.on)) {                                              // (and off)
				Vec3 to = Haunts.beside(lv, r.on, f.position().add(dx, 0, dz));
				if (to != null) { f.teleportTo(to.x, to.y + 0.1, to.z); }
				puff(r); return;
			}
			r.jump = Life.now;
			f.setDeltaMovement(dx, r.jumps % 3 == 0 ? 0.5 : 0.42, dz); f.needsSync = true;
			boolean flip = FLIPS.contains(st.r.key) && r.jumps % 4 == 1;
			Life.gesture(f, flip ? "tumble" : biped(st) ? "star" : "hop", flip ? 13 : 12, -1);
			Life.at(f, "playsound minecraft:block.wool.fall neutral @a[distance=..14] ~ ~ ~ 1 " + (r.jumps % 2 == 0 ? "0.8" : "1.0"));
			if (r.jumps % 3 == 0) Life.at(f, "particle minecraft:cloud ~ ~ ~ 0.25 0.02 0.25 0.02 3");
		} else f.setDeltaMovement(dx, f.getDeltaMovement().y, dz);
	}

	private static void puff(Run r) {
		r.stage = 9; r.at = Life.now; r.st.moveTo = null; r.st.f.getNavigation().stop();
		Life.gesture(r.st.f, "stop", 0, -1);
		Life.gesture(r.st.f, r.st.r.animal() ? "playbow" : "headdown", 60, -1); Life.face(r.st.f, r.st.r, "sleepy", 90);
		Life.particles(r.st.f, "minecraft:cloud", 3);
		if (!r.second) say(r, r.st, "zo.puff", null);
	}
	private static void over(Run r) { ON.remove(r); if (r.st.act.equals("zoom")) { Life.gesture(r.st.f, "stop", 0, -1); Life.end(r.st); } if (r.l != null) r.l.nextAct = Life.now + 200; }

	/** whoever's by: one as playful as that joins in; anybody else has something to say about it */
	private static void seen(Run r) {
		Life.S best = null; double bd = 10;
		for (Life.S o : List.copyOf(Life.STATES.values())) {
			if (o == r.st || o.f.level() != r.st.f.level() || !Hearts.known(o.r.key) || !Duo.able(o)) continue;
			double d = o.f.distanceTo(r.st.f);
			if (d < bd) { bd = d; best = o; }
		}
		if (best == null) return;
		Rooms.Live l = Duo.live(best);
		if (!r.bed && playful(best.r.key) && up(best) && (l == null) == (r.l == null) && (l == null || l.visiting == null) && Life.chance(0.6) && laps((ServerLevel) best.f.level(), l, best, r.p, r)) return;
		best.lookId = r.st.f.getId(); best.lookUntil = Life.now + 140;
		say(r, best, "zo.see", r.st.r.key);
	}
	private static void say(Run r, Life.S st, String what, String other) {
		if (r.p == null || r.p.isRemoved() || r.p.level() != st.f.level() || r.p.distanceTo(st.f) > 16 || Chatter.hushed(r.p) || other != null && !Chatter.still(r.p)) return;
		Words.say(r.p, st.f, other == null ? Dangers.word(st.r.key, what) : Ties.word(st.r.key, what, other), Chatter.Kind.ANSWER, "", "");
	}

	/** (Life, each second) out with you; and at home, of a night, the cats */
	static void tick(ServerPlayer p) {
		if (!(p.level() instanceof ServerLevel lv) || p.isSpectator() || Chatter.hushed(p)) return;
		if (Life.now - Life.player(p).idleSince > 160 && ON.isEmpty() && p.getVehicle() == null && !Rooms.night(lv)) for (Life.S st : Life.crew(p)) {
			Double w = WHO.get(st.r.key);
			if (w != null && st.lying == 0 && Duo.able(st) && up(st) && st.f.distanceTo(p) < 9 && Habits.may(st, "zoom") && Life.chance(0.004 * w * (Ties.feels(st).equals("buzz") ? 3 : 1)) && laps(lv, null, st, p, null)) return;
		}
		long t = lv.getServer().overworld().getDefaultClockTime() % 24000L;
		if (t > 17000 && t < 21500) for (Rooms.Live l : Rooms.LIVE.values()) if ((l.r.key.equals("henry") || l.r.key.equals("nia")) && l.host != null && l.scan != null && l.visiting == null && l.host.level() == lv && l.host.distanceTo(p) < 24
			&& Life.STATES.get(l.host) instanceof Life.S st && l.task.equals("sleep") && st.lying != 0 && Habits.may(l, "night dash") && Quiet.why(l).isEmpty() && Life.chance(0.003)) {
			Habits.did(l, "night dash"); Rooms.stop(l); Life.end(st); st.rising = 0; laps(lv, l, st, p, null); return;
		}
	}

	/** (/bmcompanion zoomies) somebody by p, now */
	static String now(ServerPlayer p, String how) {
		if (how.equals("soar")) return Soar.now(p);
		if (!(p.level() instanceof ServerLevel lv)) return "no";
		for (Life.S st : Ties.about(p, 14)) {
			if (!playful(st.r.key) || in(st)) continue;
			Rooms.Live l = Duo.live(st);
			if (l != null) { RoomLife.breakUp(l); if (!l.task.isEmpty()) Rooms.stop(l); }
			if (!Duo.able(st) || l != null && l.visiting != null) continue;
			if (how.equals("bed") ? bounce(lv, l, st, p) : laps(lv, l, st, p, null)) return st.r.key;
		}
		return "not just now";
	}
}
