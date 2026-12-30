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

	private static final List<String> BOLD = List.of("leo", "bender", "vexis", "celi", "tul", "bloo", "sovereign", "emerson", "axiom", "steve", "allie", "vivi", "zib");
	private static final Set<String> FLOWERS = Set.of("fract", "galax", "emma", "ava", "keeper", "kettle", "pistachio", "gem", "lightbringer", "nia", "gdoodle", "ashur", "axel", "patch", "allie");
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

	// ------------------------------------------------------------------------------------------------ how much room each of them takes (4.4)
	private static final Map<TamableAnimal, double[]> WIDE = new java.util.WeakHashMap<>();
	/** how far its body reaches from its middle, sideways (blocks): off its model as it stands, wings and all but the last of them; looked at again every two seconds */
	public static double wide(TamableAnimal f) {
		if (Grip.mega(f)) return 2.9;                                                     // (6.4b: it's the client that draws him that size; here he measured as he was before, and stood on you)
		double[] w = WIDE.get(f);
		if (w != null && Life.now - w[1] < 40 && Life.now >= w[1]) return w[0];
		var b = net.blackmarket.companion.body.Bodies.of(f);
		double r = w == null ? 0.45 : w[0];
		if (b != null && !b.parts.isEmpty()) {
			var u = b.bounds();
			double now = Math.max(0.4, Math.min(4.5, 0.44 * Math.max(u.getXsize(), u.getZsize())));
			r = w == null ? now : w[0] * 0.6 + now * 0.4;                                 // (a wingbeat, or a swing, isn't its size)
		}
		WIDE.put(f, new double[] { r, Life.now });
		return r;
	}
	/** how near it comes to you: its own reach, and a step */
	public static double near(TamableAnimal f) { return Grip.mega(f) ? 5.2 : Math.max(1.9, wide(f) + 1.3); }

	/** who walks where: (to the right, ahead) of you, the way you're going. Nobody shares a place: each has its own reach, and what's left between them is for walking in. The biggest are at the back */
	private static void plan(ServerPlayer p, Way w) {
		w.slots.clear();
		List<TamableAnimal> all = new ArrayList<>(Crew.mine(p, 32)); all.removeIf(f -> f.isOrderedToSit() || f.isPassenger() || Crew.post(f) != null || f.entityTags().contains("bm.ffpet") || f.getTarget() != null);
		if (all.isEmpty()) return;
		if (all.size() == 1) { TamableAnimal f = all.get(0); double r = wide(f); w.slots.put(f.getUUID(), r > 1.2 ? new double[] { r + 1.4, -r - 0.9 } : new double[] { 1.9, -0.5 }); return; }
		UUID id = p.getUUID();
		int front = 0, most = all.size() >= 4 ? 2 : 1;
		if (!p.isSprinting()) for (String k : BOLD) for (TamableAnimal f : List.copyOf(all)) if (front < most && wide(f) <= 1.1 && key(f).equals(k) && !Ties.feels(id, k).equals("tired") && !Ties.low(id, k)) { w.slots.put(f.getUUID(), new double[] { front == 0 ? -2.7 : 2.7, 3.0 }); all.remove(f); front++; }
		// (beside you: one each side, if they're small enough not to be in your eyes)
		all.sort(java.util.Comparator.comparingDouble((TamableAnimal f) -> wide(f) > 1.1 ? wide(f) : 0).thenComparing(March::key));
		double back = 1.9;
		while (!all.isEmpty()) {
			TamableAnimal a = all.get(0), b = null; double best = -1e9;
			if (wide(a) <= 1.1) for (int i = 0; i < all.size(); i++) for (int j = i + 1; j < all.size(); j++) { if (wide(all.get(i)) > 1.1 || wide(all.get(j)) > 1.1) continue; double k = Ties.fond(id, key(all.get(i)), key(all.get(j))); if (k > best) { best = k; a = all.get(i); b = all.get(j); } }
			if (b == null && all.size() > 1 && wide(all.get(1)) <= 1.6) b = all.get(1);
			double ra = wide(a), rb = b == null ? 0 : wide(b), deep = Math.max(ra, rb);
			back += deep;
			if (b == null) w.slots.put(a.getUUID(), new double[] { ra > 1.1 ? 0 : 0.9, -back });
			else {
				double gap = Math.max(1.35, (ra + rb + 0.7) / 2);                          // (abreast, with room to swing an arm)
				w.slots.put(a.getUUID(), new double[] { -gap, -back }); w.slots.put(b.getUUID(), new double[] { gap, -back - 0.35 });
			}
			all.remove(a); if (b != null) all.remove(b);
			back += deep + 0.8;
		}
	}

	/** where f should be by now, or null: it's to follow as it always did */
	static Vec3 spot(ServerLevel lv, TamableAnimal f, ServerPlayer p) {
		Way w = WAYS.get(p.getUUID());
		double[] s = w == null || w.moving < 20 ? null : w.slots.get(f.getUUID());
		if (s == null || w.dir.lengthSqr() < 0.2) return null;
		Vec3 d = w.dir.normalize(), at = p.position().add(d.scale(s[1] + Math.min(1.2, w.speed * 4))).add(new Vec3(-d.z, 0, d.x).scale(s[0]));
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
		private int pathed = -100; private Vec3 pathTo;
		@Override public void tick() {
			if (!(f.getOwner() instanceof ServerPlayer p) || !(f.level() instanceof ServerLevel lv)) return;
			if (f.tickCount % 3 == 0 || to == null) {
				Vec3 s = spot(lv, f, p);
				if (s != null) { to = s; miss = 0; }
				else if (++miss >= 6) { to = null; return; }
			}
			if (to == null) return;
			Way w = WAYS.get(p.getUUID());
			double d = Math.hypot(f.getX() - to.x, f.getZ() - to.z), back = f.distanceTo(p);
			double pace = w == null ? 0.2 : w.speed;                                        // (blocks a tick, as you're going)
			// (a mob's speed goes by the square of what it's asked for: your own pace is matched, and more the further behind it is)
			double k = Math.sqrt(Math.max(0.05, pace * (d < 0.8 ? 0.92 : 1.05 + Math.min(1.1, d * 0.2) + Math.max(0, back - near(f) - 3) * 0.08)) / (WALK * sq(f.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED) / 0.3))) * (d > 3 ? 1 : Ties.step(f));
			k = Math.max(0.7, Math.min(2.3, k));
			if (d < 0.4) return;
			// (nothing in the way: straight there, a step at a time. It used to work its path out again every four ticks, and each time it began again from the middle of the block it was on: it never got into its stride)
			if (d < 12 && Math.abs(to.y - f.getY()) < 1.3 && clear(lv, f, to)) {
				if (!f.getNavigation().isDone()) f.getNavigation().stop();
				f.getMoveControl().setWantedPosition(to.x, to.y, to.z, k);
			} else {
				if (f.getNavigation().isDone() || f.tickCount - pathed >= 10 && (pathTo == null || pathTo.distanceToSqr(to) > 1)) { pathed = f.tickCount; pathTo = to; f.getNavigation().moveTo(to.x, to.y, to.z, k); }
				else f.getNavigation().setSpeedModifier(k);
			}
			f.getLookControl().setLookAt(to.x, f.getEyeY(), to.z);
		}
		/** a wolf's walk, in blocks a tick, asked for 1 */
		private static final double WALK = 0.195;
		private static double sq(double v) { return Math.max(0.2, v * v); }
		/** is it all walking from here to there: ground under every half block of it, nothing to climb but a step at a time, no water, no drop */
		static boolean clear(ServerLevel lv, TamableAnimal f, Vec3 to) {
			double dx = to.x - f.getX(), dz = to.z - f.getZ(), d = Math.hypot(dx, dz);
			int n = (int) Math.ceil(d / 0.5); int y = f.blockPosition().getY(); if (!f.onGround()) return false;
			for (int i = 1; i <= n; i++) {
				double x = f.getX() + dx * i / n, z = f.getZ() + dz * i / n;
				BlockPos b = BlockPos.containing(x, y + 0.2, z);
				if (solid(lv, b)) { b = b.above(); y++; if (solid(lv, b) || solid(lv, b.above(2))) return false; }
				else if (!solid(lv, b.below())) { b = b.below(); y--; if (!solid(lv, b.below())) return false; }
				if (solid(lv, b.above()) || !lv.getFluidState(b).isEmpty() || !lv.getFluidState(b.below()).isEmpty()) return false;
				var in = lv.getBlockState(b); var on = lv.getBlockState(b.below());
				if (in.is(net.minecraft.world.level.block.Blocks.COBWEB) || in.is(net.minecraft.tags.BlockTags.FIRE) || in.is(net.minecraft.world.level.block.Blocks.SWEET_BERRY_BUSH) || in.is(net.minecraft.world.level.block.Blocks.WITHER_ROSE) || in.is(net.minecraft.world.level.block.Blocks.POWDER_SNOW)
					|| on.is(net.minecraft.world.level.block.Blocks.MAGMA_BLOCK) || on.is(net.minecraft.world.level.block.Blocks.CACTUS) || on.is(net.minecraft.tags.BlockTags.CAMPFIRES)) return false;
			}
			return true;
		}
		private static boolean solid(ServerLevel lv, BlockPos b) { return !lv.getBlockState(b).getCollisionShape(lv, b).isEmpty(); }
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
