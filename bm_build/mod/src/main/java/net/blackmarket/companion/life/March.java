package net.blackmarket.companion.life;

import net.blackmarket.companion.body.Crew;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * ON THE ROAD WITH YOU. They used to trail along behind till they were left, and then run. While you're walking somewhere, each has its place: one or two of the bold ones out in front and to the side, the rest behind you two by two, friends together (Ties), and one by
 * itself at your elbow. Now and then something by the path takes somebody's eye, and it goes and looks, and catches up. And once in a long while it asks you to wait. If you do, it's glad; if you don't, that's that.
 * Stood still, in a fight, or too far behind, everything's as it was (FollowOwnerGoal).
 */
public final class March {
	private March() {}

	private static final List<String> BOLD = List.of("leo", "bender", "vexis", "celi", "tul", "bloo", "sovereign");
	private static final Set<String> FLOWERS = Set.of("emma", "ava", "keeper", "kettle", "pistachio", "gem", "lightbringer", "nia", "gdoodle", "ashur");
	private static final class Way { Vec3 last, dir = Vec3.ZERO; double speed; int moving; long planned = -1000; int nextDrift, nextAsk = Life.now + 6000, still; final Map<UUID, double[]> slots = new HashMap<>(); Life.S who; BlockPos at; int since, stage; }
	private static final Map<UUID, Way> WAYS = new HashMap<>();
	static void stopping() { WAYS.clear(); }
	private static Way of(ServerPlayer p) { return WAYS.computeIfAbsent(p.getUUID(), u -> new Way()); }
	static void soon(ServerPlayer p) { Way w = of(p); w.nextAsk = 0; w.nextDrift = 0; }

	private static boolean walks(TamableAnimal f) {
		if (f.isOrderedToSit() || f.isInSittingPose() || f.isPassenger() || f.isNoAi() || f.getTarget() != null || Crew.post(f) != null || Crew.stray(f) || f.entityTags().contains("bm.lfh") || f.entityTags().contains(Trance.TAG)) return false;
		Life.S st = Life.STATES.get(f);
		return st == null || st.act.isEmpty() && st.moveTo == null && st.lying == 0 && Life.now >= st.rising;
	}

	/** (Life, every tick) */
	static void run(ServerPlayer p) {
		Way w = of(p);
		Vec3 here = p.position();
		if (w.last == null || w.last.distanceToSqr(here) > 16) { w.last = here; w.moving = 0; w.speed = 0; return; }
		Vec3 d = new Vec3(here.x - w.last.x, 0, here.z - w.last.z); w.last = here;
		double v = d.length();
		w.speed = w.speed * 0.85 + v * 0.15;
		if (v > 0.02) w.dir = w.dir.scale(0.88).add(d.scale(0.12 / v));
		boolean on = w.speed > 0.1 && !p.isFallFlying() && !p.getAbilities().flying && !p.isPassenger() && !p.isSpectator() && !p.isSwimming();
		w.moving = on ? w.moving + 1 : 0; w.still = v < 0.01 ? w.still + 1 : 0;
		if (on && Life.now - w.planned > 40) { w.planned = Life.now; plan(p, w); }
		if (w.who != null) look(p, w);
		else if (w.moving > 60 && Life.now >= w.nextDrift && p.level() instanceof ServerLevel lv && !Chatter.hushed(p) && !p.isSprinting()) w.nextDrift = Life.now + (drift(lv, p, w) ? 500 + Rooms.rnd(900) : 50);
	}

	private static String key(TamableAnimal f) { var i = Crew.info(f); return i == null ? "" : i.key(); }

	/** who walks where: (to the right, ahead) of you, the way you're going */
	private static void plan(ServerPlayer p, Way w) {
		w.slots.clear();
		List<TamableAnimal> all = new ArrayList<>(Crew.mine(p, 28)); all.removeIf(f -> f.isOrderedToSit() || f.isPassenger() || Crew.post(f) != null || f.entityTags().contains("bm.ffpet") || f.getTarget() != null);
		if (all.isEmpty()) return;
		if (all.size() == 1) { w.slots.put(all.get(0).getUUID(), new double[] { 1.9, -0.5 }); return; }
		UUID id = p.getUUID();
		int front = 0, most = all.size() >= 4 ? 2 : 1;
		if (!p.isSprinting()) for (String k : BOLD) for (TamableAnimal f : List.copyOf(all)) if (front < most && key(f).equals(k) && !Ties.feels(id, k).equals("tired") && !Ties.low(id, k)) { w.slots.put(f.getUUID(), new double[] { front == 0 ? -2.5 : 2.5, 3.0 }); all.remove(f); front++; }
		all.sort(java.util.Comparator.comparing(March::key));
		for (int rank = 0; !all.isEmpty(); rank++) {
			TamableAnimal a = all.get(0), b = null; double best = -1e9;
			for (int i = 0; i < all.size(); i++) for (int j = i + 1; j < all.size(); j++) { double k = Ties.fond(id, key(all.get(i)), key(all.get(j))); if (k > best) { best = k; a = all.get(i); b = all.get(j); } }
			if (b != null && Ties.out(id, key(a), key(b))) b = null;
			double back = -2.3 - rank * 1.8;
			w.slots.put(a.getUUID(), new double[] { b == null ? 0.7 : -1.0, back }); all.remove(a);
			if (b != null) { w.slots.put(b.getUUID(), new double[] { 1.0, back }); all.remove(b); }
		}
	}

	/** where f should be by now, or null: it's to follow as it always did */
	static Vec3 spot(ServerLevel lv, TamableAnimal f, ServerPlayer p) {
		Way w = WAYS.get(p.getUUID());
		double[] s = w == null || w.moving < 20 ? null : w.slots.get(f.getUUID());
		if (s == null || w.dir.lengthSqr() < 0.2) return null;
		Vec3 d = w.dir.normalize(), at = p.position().add(d.scale(s[1] + Math.min(3, w.speed * 9))).add(new Vec3(-d.z, 0, d.x).scale(s[0]));
		return net.blackmarket.companion.body.FollowerAI.stand(lv, f, at.x, p.getY(), at.z);
	}

	/** (body/FollowerAI puts it in, before following you) */
	public static final class Go extends Goal {
		private final TamableAnimal f; private Vec3 to; private int miss;
		public Go(TamableAnimal f) { this.f = f; setFlags(EnumSet.of(Flag.MOVE)); }
		@Override public boolean canUse() {
			if (!(f.getOwner() instanceof ServerPlayer p) || p.level() != f.level() || !(f.level() instanceof ServerLevel lv) || !walks(f) || f.distanceToSqr(p) > 13 * 13) return false;
			Way w = WAYS.get(p.getUUID());
			if (w == null || w.moving < 20) return false;
			if (to == null) to = spot(lv, f, p);
			return to != null;
		}
		@Override public boolean canContinueToUse() {
			if (!(f.getOwner() instanceof ServerPlayer p) || p.level() != f.level() || !walks(f) || f.distanceToSqr(p) > 14 * 14) return false;
			Way w = WAYS.get(p.getUUID());
			return to != null && w != null && w.moving >= 20;
		}
		@Override public boolean requiresUpdateEveryTick() { return true; }
		@Override public void tick() {
			if (!(f.getOwner() instanceof ServerPlayer p) || !(f.level() instanceof ServerLevel lv)) return;
			if (f.tickCount % 5 == 0 || to == null) {
				Vec3 s = spot(lv, f, p);
				if (s != null) { to = s; miss = 0; }
				else if (++miss >= 4) { to = null; return; }
			}
			if (to == null) return;
			double d = Math.hypot(f.getX() - to.x, f.getZ() - to.z);
			double dOwner = f.distanceTo(p);
			double catchUp = dOwner > 3.5 ? 1.0 + Math.min(0.95, (dOwner - 3.5) / 7.0) : 1.0;
			double k = Math.max(d < 1 ? 0.9 : Math.min(1.95, 1.0 + d * 0.18), catchUp) * Ties.step(f);
			if (d < 0.45) return;
			if (f.tickCount % 4 == 0 || f.getNavigation().isDone()) f.getNavigation().moveTo(to.x, to.y, to.z, k); else f.getNavigation().setSpeedModifier(k);
			f.getLookControl().setLookAt(to.x, f.getEyeY(), to.z);
		}
		@Override public void stop() {
			to = null; miss = 0;
			if (!(f.getOwner() instanceof ServerPlayer p) || f.distanceToSqr(p) <= 10 * 10) f.getNavigation().stop();
		}
	}

	// ------------------------------------------------------------------------------------------------ something by the path
	private static boolean drift(ServerLevel lv, ServerPlayer p, Way w) {
		List<Life.S> can = new ArrayList<>();
		for (Life.S st : Life.crew(p)) if (walks(st.f) && Life.free(st) && st.f.distanceTo(p) < 8 && !st.r.kind.equals("float")) can.add(st);
		java.util.Collections.shuffle(can);
		for (Life.S st : can.subList(0, Math.min(3, can.size()))) {
			BlockPos c = st.f.blockPosition(), best = null; double bd = 1e9;
			boolean flowers = FLOWERS.contains(st.r.key);
			for (BlockPos b : BlockPos.betweenClosed(c.offset(-6, -1, -6), c.offset(6, 1, 6))) {
				var s = lv.getBlockState(b);
				if (s.isAir() || !(flowers && s.is(BlockTags.FLOWERS)) && !Tastes.likes(st.r.key, s)) continue;
				double d = b.distSqr(c) + Rooms.rnd(12); if (d < bd) { bd = d; best = b.immutable(); }
			}
			Vec3 to = best == null ? null : Haunts.beside(lv, best, st.f.position());
			if (to == null) continue;
			w.who = st; w.at = best; w.since = Life.now; w.stage = 0;
			Life.begin(st, "drift", 460); Life.go(st, to, 1.4, 1.0);      // (the way there ends a block short)
			return true;
		}
		return false;
	}

	private static void look(ServerPlayer p, Way w) {
		Life.S st = w.who; int t = Life.now - w.since;
		if (!st.f.isAlive() || !st.act.equals("drift") || st.f.distanceTo(p) > 18 || w.stage == 0 && t > 100) { over(w); return; }
		if (w.stage == 0) {
			if (!st.arrived) return;
			w.stage = 1; w.since = Life.now;
			Life.gesture(st.f, st.r.animal() ? "sniff" : Life.chance(0.5) ? "tilt" : "lean", 34, -1); Life.face(st.f, st.r, "happy", 80);
			return;
		}
		st.f.getLookControl().setLookAt(Vec3.atCenterOf(w.at));
		if (w.stage == 1 && t % 5 == 0) if (Life.now >= w.nextAsk && Chatter.quiet(p) && Words.say(p, st.f, Dangers.word(st.r.key, "as.stop"), Chatter.Kind.ANSWER, "happy", "")) { w.stage = 2; w.nextAsk = Life.now + 14000 + Rooms.rnd(8000); w.still = 0; }
		if (w.stage == 1 && t > 34 || t > 320) { over(w); return; }
		if (w.stage == 2 && w.still > 60 && p.distanceTo(st.f) < 12) {
			w.stage = 3; w.since = Life.now;
			st.lookId = p.getId(); st.lookUntil = Life.now + 100;
			Life.gesture(st.f, st.r.animal() ? "wag" : "nod", 30, p.getId()); Life.face(st.f, st.r, "love", 120); Life.particles(st.f, "minecraft:heart", 3);
			Words.say(p, st.f, Dangers.word(st.r.key, "as.ta"), Chatter.Kind.ANSWER, "", "");
			Hearts.feel(st, 10); Memory.gain(st, 2); Speech.note(p, st.f, net.minecraft.network.chat.Component.literal("+2 bond").withColor(0x90E890));
		} else if (w.stage == 3 && t > 80) over(w);
	}
	private static void over(Way w) { if (w.who != null && w.who.act.equals("drift")) Life.end(w.who); w.who = null; }
}
