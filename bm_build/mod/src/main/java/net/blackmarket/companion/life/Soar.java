package net.blackmarket.companion.life;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * 3.7u: SHOWING OFF. The owner: "Emma should not fly when in that form if she is at home. UNLESS, her room has a really tall ceiling height and she wants to show off (as a new interaction)." In her Ethereal or Wraithfire form, with you there to
 * see it, and seven blocks of air over her: up she goes, twice round under the ceiling with a somersault in it, and down again where she started. Once or twice a day. (On the ground, the rest of the time: Life.hovering, and p57/state.)
 */
final class Soar {
	private Soar() {}
	static final int TALL = 7;
	private static final String TAG = "bm.eshow";
	private static final class Fly { Life.S st; Rooms.Live l; ServerPlayer p; Vec3 from, mid; double top; int at = Life.now; float yaw; }
	private static final List<Fly> ON = new ArrayList<>();
	static void stopping() { for (Fly x : ON) down(x); ON.clear(); }
	static boolean in(Life.S st) { for (Fly x : ON) if (x.st == st) return true; return false; }
	static boolean up(TamableAnimal f) { for (Fly x : ON) if (x.st.f == f) return true; return false; }

	private static final int RISE = 50, ROUND = 150, LAND = 46;
	static boolean home(ServerLevel lv, Rooms.Live l, Life.S st, ServerPlayer near) {
		return l.r.key.equals("emma") && l.visiting == null && !Rooms.night(lv) && !RoomDays.sick(l, lv) && near.distanceTo(st.f) < 10 && l.scan.cells.contains(near.blockPosition()) && Life.chance(0.12) && Habits.may(l, "soar") && start(lv, l, st, near);
	}
	private static boolean formed(Life.S st) { var o = Life.server.getScoreboard().getObjective("bm.eme"); var n = o == null ? null : Life.server.getScoreboard().getPlayerScoreInfo(st.f, o); return n != null && n.value() >= 1; }
	/** somewhere with that much air over it, and a turn's room all round */
	private static boolean start(ServerLevel lv, Rooms.Live l, Life.S st, ServerPlayer p) {
		if (!formed(st) || !st.f.onGround()) return false;
		if (!Barefoot.idle(st.f)) return false;   // [feet]
		BlockPos best = null; int high = 0;
		for (BlockPos b : l.scan.stands) {
			int h = 99;
			for (int x = -2; x <= 2 && h >= TALL; x++) for (int z = -2; z <= 2 && h >= TALL; z++) { if (Math.abs(x) + Math.abs(z) > 3) continue; int k = 0; while (k < 12 && l.scan.cells.contains(b.offset(x, k + 2, z))) k++; h = Math.min(h, k + 2); }
			if (h >= TALL && h < 99 && (h > high || h == high && b.distSqr(st.f.blockPosition()) < best.distSqr(st.f.blockPosition()))) { high = h; best = b; }
		}
		if (best == null) return false;
		Fly x = new Fly(); x.st = st; x.l = l; x.p = p; x.from = st.f.position(); x.mid = Vec3.atBottomCenterOf(best); x.top = best.getY() + Math.min(high - 2.7, 7);
		Rooms.stop(l); Life.begin(st, "zoom", 0); ON.add(x); st.f.addTag(TAG); st.f.setNoGravity(true); Habits.did(l, "soar");
		st.lookId = p.getId(); st.lookUntil = Life.now + 40; Life.face(st.f, st.r, "happy", 300); Life.gesture(st.f, "cheer", 24, p.getId());
		Words.say(p, st.f, Dangers.word("emma", "zo.fly"), Chatter.Kind.ANSWER, "", "");
		Life.at(st.f, "playsound minecraft:item.elytra.flying neutral @a[distance=..16] ~ ~ ~ 0.25 1.6");
		return true;
	}
	private static Vec3 round(Fly x, double a) { return new Vec3(x.mid.x + Math.cos(a) * 1.5, x.top + Math.sin(a * 2) * 0.25, x.mid.z + Math.sin(a) * 1.5); }
	static void run() {
		for (Fly x : List.copyOf(ON)) {
			TamableAnimal f = x.st.f; int t = Life.now - x.at - 20;
			if (f.isRemoved() || !f.isAlive() || x.l.host != f || f.getTarget() != null || !x.st.act.equals("zoom")) { down(x); ON.remove(x); continue; }
			f.getNavigation().stop(); x.st.moveTo = null;
			if (t < 0) continue;
			double a0 = Math.atan2(x.from.z - x.mid.z, x.from.x - x.mid.x); Vec3 to;
			if (t < RISE) to = x.from.lerp(round(x, a0), SitPose.smooth(t / (float) RISE));
			else if (t < RISE + ROUND) to = round(x, a0 + Math.PI * 4 * SitPose.smooth((t - RISE) / (float) ROUND));
			else to = round(x, a0).lerp(x.from, SitPose.smooth((t - RISE - ROUND) / (float) LAND));
			if (t == RISE + ROUND / 2) { Life.gesture(f, "tumble", 16, -1); Life.particles(f, "minecraft:end_rod", 14); }
			if (t > RISE && t % 6 == 0) Life.particles(f, "minecraft:end_rod", 1);
			Vec3 by = to.subtract(f.position());
			if (by.horizontalDistance() > 0.03) x.yaw = (float) Math.toDegrees(Math.atan2(-by.x, by.z));
			f.setPos(to.x, to.y, to.z); f.setDeltaMovement(by.scale(0.5)); f.needsSync = true; f.setYRot(x.yaw); f.setYBodyRot(x.yaw); f.setYHeadRot(x.yaw); f.fallDistance = 0;
			if (t < RISE + ROUND + LAND) continue;
			down(x); ON.remove(x); Life.gesture(f, "bow", 40, -1);
			if (x.p.level() == f.level() && x.p.distanceTo(f) < 16) Words.say(x.p, f, Dangers.word("emma", "zo.land"), Chatter.Kind.REACT, "happy", "");
		}
	}
	private static void down(Fly x) { TamableAnimal f = x.st.f; f.setNoGravity(false); f.removeTag(TAG); f.setDeltaMovement(Vec3.ZERO); f.fallDistance = 0; if (x.st.act.equals("zoom")) { Life.gesture(f, "stop", 0, -1); Life.end(x.st); } x.l.nextAct = Life.now + 200; }
	/** (/bmcompanion town soar) */
	static String now(ServerPlayer p) {
		for (Life.S st : Ties.about(p, 14)) if (st.r.key.equals("emma") && Duo.live(st) instanceof Rooms.Live l && !in(st)) { RoomLife.breakUp(l); if (!l.task.isEmpty()) Rooms.stop(l); return start((ServerLevel) p.level(), l, st, p) ? "emma" : "she can't, here"; }
		return "nobody";
	}
}
