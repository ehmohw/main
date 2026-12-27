package net.blackmarket.companion.life;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * TWO OF THEM, A WORD EACH. One walks over to the other and says something, and is answered: a sorry, some cheering up, a bit of news, a happy birthday (Ties, News, Town, Team all speak through this).
 * With nobody by to hear it, or no quiet to say it in, they do it all the same, without the words.
 */
final class Duo {
	private Duo() {}

	private static final class Act { ServerPlayer p; Life.S a, b; String one, two, face = "", move = ""; Runnable end; boolean mineA, mineB; int stage, at = Life.now, since = Life.now; }
	private static final List<Act> ON = new ArrayList<>();
	private record Later(int at, Runnable r) {}
	private static final List<Later> LATER = new ArrayList<>();

	private static final boolean DEBUG = Boolean.getBoolean("bmcompanion.debug");
	static void stopping() { ON.clear(); LATER.clear(); }
	static void later(int ticks, Runnable r) { LATER.add(new Later(Life.now + ticks, r)); }

	static Rooms.Live live(Life.S st) { for (Rooms.Live l : Rooms.LIVE.values()) if (l.host == st.f) return l; return null; }
	static boolean in(Life.S st) { for (Act x : ON) if (x.a == st || x.b == st) return true; return false; }

	/** has it a moment? At home: with nothing on, or on a visit and there. Out with you: standing about, or at something that can wait */
	static boolean able(Life.S st) {
		if (st == null || !st.f.isAlive() || st.f.isRemoved() || st.lying != 0 || st.scene != null || Life.now < st.rising || st.f.getTarget() != null || st.f.isPassenger() || st.f.isNoAi() || st.f.entityTags().contains(Trance.TAG) || in(st) || Tricks.in(st) || Pranks.in(st) || Zoomies.in(st)) return false;
		Rooms.Live l = live(st);
		if (l != null) return !l.homing && l.task.isEmpty() && (st.moveTo == null || l.visiting != null) && RoomLife.party(l) == null && (l.visiting == null ? Life.free(st) : l.arrived && !l.over);
		return Life.free(st) || st.act.equals("wander") && !Life.busy(st) || sat(st);
	}

	/** one and two are the words themselves (null: none); end, once it's been done */
	static boolean start(ServerPlayer p, Life.S a, Life.S b, String one, String two, String face, String move, Runnable end) {
		if (a == b || !able(a) || !able(b) || a.f.level() != b.f.level() || a.f.distanceTo(b.f) > 16) return false;
		Life.stopHum(a); Life.stopHum(b);
		Act x = new Act(); x.p = p; x.a = a; x.b = b; x.one = one; x.two = two; x.face = face; x.move = move; x.end = end;
		x.mineA = take(a); x.mineB = take(b);
		if (x.mineA && a.f.distanceTo(b.f) > 2.2) Life.go(a, b.f, 1.7, 0.65);
		ON.add(x);
		return true;
	}
	/** comfortable where it is: it talks from there */
	private static boolean sat(Life.S st) { return st.act.equals("seat") && st.stage >= 1 && st.cushion == null && st.moveTo == null; }
	private static boolean take(Life.S st) {
		if (sat(st)) return false;
		Rooms.Live l = live(st);
		if (l != null && l.visiting != null) return false;                                        // (it's a guest, and stays one)
		if (!st.act.isEmpty()) Life.end(st);
		Life.begin(st, "duo", 0);
		return true;
	}
	private static void done(Act x) { ON.remove(x); if (DEBUG) net.blackmarket.companion.BMCompanion.LOG.info("DUO {} ({}) {} ({}) stage {} after {}, {} apart", x.a.r.key, x.a.act, x.b.r.key, x.b.act, x.stage, Life.now - x.since, x.a.f.distanceTo(x.b.f)); if (x.mineA && x.a.act.equals("duo")) Life.end(x.a); if (x.mineB && x.b.act.equals("duo")) Life.end(x.b); }
	private static void turn(Life.S st, Life.S to) {
		if (sat(st)) { st.lookId = to.f.getId(); st.lookUntil = Life.now + 120; return; }
		Vec3 d = to.f.position().subtract(st.f.position()); float y = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
		st.f.setYRot(y); st.f.setYBodyRot(y); st.f.setYHeadRot(y); st.lookId = to.f.getId(); st.lookUntil = Life.now + 120;
	}
	private static int say(Act x, Life.S st, String s, boolean first) {
		boolean heard = s != null && x.p != null && !x.p.isRemoved() && x.p.level() == st.f.level() && x.p.distanceTo(st.f) < 16 && !x.p.isSpectator() && !Chatter.hushed(x.p);
		if (heard) heard = Words.say(x.p, st.f, s, Chatter.Kind.PACK, "", "");
		return heard ? Chatter.ticks(s) + 8 : first ? 50 : 40;
	}

	/** (Life, every tick) */
	/** (out with you) you've walked off, and it's still stood there, or on its way to somebody for a word: it was twenty blocks behind */
	private static boolean left(Life.S st) {
		return live(st) == null && st.f.getOwner() instanceof net.minecraft.server.level.ServerPlayer p && p.level() == st.f.level() && Life.now - Life.player(p).idleSince < 10 && st.f.distanceTo(p) > 7;
	}
	static void run() {
		if (!LATER.isEmpty()) for (Later l : List.copyOf(LATER)) if (Life.now >= l.at) { LATER.remove(l); try { l.r.run(); } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: later", e); } }
		for (Act x : List.copyOf(ON)) {
			Life.S a = x.a, b = x.b;
			if (!a.f.isAlive() || !b.f.isAlive() || a.f.isRemoved() || b.f.isRemoved() || a.f.level() != b.f.level() || !(a.f.level() instanceof ServerLevel) || a.f.getTarget() != null || b.f.getTarget() != null || a.lying != 0 || b.lying != 0
				|| x.mineA && !a.act.equals("duo") || x.mineB && !b.act.equals("duo") || Life.now - x.since > 700 || left(a) || left(b)) { done(x); continue; }
			if (x.stage == 0) {
				if (x.mineA && a.f.distanceTo(b.f) > 2.6 && Life.now - x.at < 160) continue;
				if (a.f.distanceTo(b.f) > 7) { done(x); continue; }                               // (couldn't get there)
				a.moveTo = null; a.moveToE = null; a.f.getNavigation().stop();
				turn(a, b); turn(b, a);
				Life.gesture(a.f, x.move.isEmpty() ? "nod" : x.move, 34, b.f.getId());
				if (!x.face.isEmpty()) Life.face(a.f, a.r, x.face, 120);
				x.at = Life.now + say(x, a, x.one, true); x.stage = 1;
			} else if (x.stage == 1 && Life.now >= x.at) {
				turn(b, a);
				Life.gesture(b.f, x.face.equals("angry") ? "shake" : Life.chance(0.5) ? "nod" : "tilt", 30, a.f.getId());
				if (!x.face.equals("angry")) Life.face(b.f, b.r, "happy", 100);
				x.at = Life.now + say(x, b, x.two, false); x.stage = 2;
			} else if (x.stage == 2 && Life.now >= x.at) { done(x); if (x.end != null) x.end.run(); }
		}
	}
}
