package net.blackmarket.companion.life;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 3.4a: IDLE LIFE. Standing about with you (8 s still, no fight), they don't just stand: they wander a little, sit on a stair or
 * a slab near you, nap in the sun (the nappers), and now and then say what's on their minds (as often as your chatter setting
 * says). A follower newly out with others says hello to one of them. The duo and trio scenes are life/Scenes.
 */
final class Idle {
	private Idle() {}

	static final int STILL = 160;

	static void tick(ServerPlayer p, Life.P pp, List<Life.S> crew, boolean fight) {
		ServerLevel level = (ServerLevel) p.level();
		boolean idle = !fight && Life.now - pp.idleSince > (p.getVehicle() instanceof net.minecraft.world.entity.decoration.Cushion ? 40 : STILL) && !pp.sleeping;   // (sat on a cushion: settled sooner)
		// hello: one newly out with the others greets one of them
		java.util.Set<Integer> ids = new java.util.HashSet<>();
		for (Life.S st : crew) ids.add(st.f.getId());
		for (Life.S st : crew) {
			if (pp.seen.contains(st.f.getId()) || pp.seen.isEmpty()) continue;
			Life.S other = null;
			for (Life.S o : crew) if (o != st && pp.seen.contains(o.f.getId())) { other = o; break; }
			if (other != null && st.f.tickCount > 20 && !fight) {
				if (Life.say(st, "hello", Map.of("other", other.r.name), false)) {
					st.lookId = other.f.getId(); st.lookUntil = Life.now + 60;
					other.lookId = st.f.getId(); other.lookUntil = Life.now + 60;
					Life.gesture(st.f, "wave", 24, other.f.getId());
				}
			}
		}
		pp.seen.clear(); pp.seen.addAll(ids);

		for (Life.S st : crew) {
			// the idle things stop when you move on
			if (!idle && (st.act.equals("wander") || st.act.equals("seat") || st.act.equals("nap"))) { Life.end(st); continue; }
			if (st.act.equals("seat") && st.cushion != null && st.stage >= 1 && st.f.getVehicle() != st.cushion) { Life.end(st); continue; }   // (its cushion gone from under it)
			if (st.act.equals("seat") && st.cushion != null && st.stage == 0 && (!st.cushion.isAlive() || !st.cushion.getPassengers().isEmpty())) { Life.end(st); continue; }   // (taken first)
			if (st.act.equals("seat") && st.arrived && st.stage == 0 && st.cushion != null) {   // on its cushion, in its own seated pose
				if (!st.cushion.isAlive() || !st.cushion.getPassengers().isEmpty() || st.f.distanceTo(st.cushion) > 2.2 || !Cushions.mount(st.f, st.cushion)) { Life.end(st); continue; }
				st.stage = 1;
				if (Life.chance(0.5)) Life.say(st, "seat", null, false);
				continue;
			}
			if (st.act.equals("seat") && st.arrived && st.stage == 0) {
				st.stage = 1;
				Life.gesture(st.f, "sit", 6000, -1);
				if (Life.chance(0.5)) Life.say(st, "seat", null, false);
			}
			if (st.act.equals("sitwith") && st.cushion != null && st.stage >= 1 && st.f.getVehicle() != st.cushion) { Life.end(st); continue; }
			if (st.act.equals("sitwith") && st.cushion != null && st.stage == 0 && (!st.cushion.isAlive() || !st.cushion.getPassengers().isEmpty())) { Life.end(st); continue; }
			if (st.act.equals("sitwith") && st.arrived && st.stage == 0 && st.cushion != null) {
				if (!st.cushion.isAlive() || !st.cushion.getPassengers().isEmpty() || st.f.distanceTo(st.cushion) > 2.4 || !Cushions.mount(st.f, st.cushion)) { Life.end(st); continue; }
				st.stage = 1;
				continue;
			}
			if (st.act.equals("sitwith") && st.arrived && st.stage == 0) st.stage = 1;
			if (st.act.equals("sitwith") && p.position().distanceToSqr(pp.lastPos) > 0.01 && Life.now - pp.idleSince < 5) Life.end(st);
			if (st.act.equals("campfire") && (!idle || fight)) { Life.end(st); continue; }
			if (st.act.equals("fish") && (!pp.wasFishing || fight)) { Life.end(st); continue; }
			if (st.act.equals("shelter") && (!level.isRaining() || fight)) { Life.end(st); continue; }
			if (st.act.equals("come") && st.arrived) { Life.end(st); Life.gesture(st.f, "hop", 12, p.getId()); }
			if (st.act.equals("wander") && st.arrived) { st.arrived = false; st.actUntil = Math.min(st.actUntil, Life.now + 60); }
		}
		if (!idle) return;

		boolean onCushion = p.getVehicle() instanceof net.minecraft.world.entity.decoration.Cushion;   // (you've sat down: they join you)
		for (Life.S st : crew) {
			if (!Life.free(st) || st.scene != null) continue;
			double r = ThreadLocalRandom.current().nextDouble();
			if ((r < 0.018 || onCushion && r < 0.08) && Cushions.sits(st)) {                 // a cushion, first
				var cu = Cushions.free(level, p.position(), onCushion ? 8 : 6, crew);
				if (cu != null) { Life.begin(st, "seat", onCushion ? 0 : 1200); st.cushion = cu; Life.go(st, cu, 1.5, 0.7); continue; }   // (a cushion isn't walked into: it's mounted from beside it)
			}
			if (onCushion) continue;
			if (r < 0.012) {                                                         // a wander
				Vec3 to = near(level, p.position(), 2.5, 5);
				if (to != null) { Life.begin(st, "wander", 200); Life.go(st, to, 0.8, 0.6); }
			} else if (r < 0.018 && !st.r.kind.equals("float") && !st.r.kind.equals("fish") && !st.r.kind.equals("serpent")) {   // a seat
				Vec3 seat = seat(level, p.blockPosition(), 6);
				if (seat != null && !taken(crew, seat)) { Life.begin(st, "seat", 1200); Life.go(st, seat, 0.5, 0.7); }
			} else if (r < 0.021 && st.r.naps() && Life.now - pp.idleSince > 1200 && sunny(level, st.f.blockPosition())) {   // a nap in the sun
				Life.begin(st, "nap", 900);
				Life.gesture(st.f, "nap", 900, -1);
				Life.face(st.f, st.r, "sleepy", 300);
				Life.say(st, "sun", null, false);
			} else if (r < 0.0235 && st.r.j.has("moves")) {                            // 3.4e: one of its own idle moves (the Keeper's weaving, its wings)
				move(st);
			}
		}
		// a thought aloud
		int gap = pp.chatter == 2 ? 500 : 1400;
		if (pp.chatter > 0 && Life.now - pp.lastChatter > gap && Life.chance(0.04)) {
			Life.S st = Life.pick(crew.stream().filter(s -> !Life.busy(s) && s.scene == null && !s.act.equals("nap")).toList());
			if (st != null && Life.say(st, "idle", null, false)) {
				pp.lastChatter = Life.now;
				if (Life.chance(0.5)) Life.gesture(st.f, Life.chance(0.5) ? "tilt" : "nod", 16, -1);
			}
		}
	}

	/** 3.4e: one of its own idle moves (roster "moves": gesture, ticks, particle, count, a line, the particles' height) */
	static boolean move(Life.S st) {
		if (!st.r.j.has("moves")) return false;
		var mv = st.r.j.getAsJsonArray("moves");
		var m = mv.get(ThreadLocalRandom.current().nextInt(mv.size())).getAsJsonArray();
		Life.gesture(st.f, m.get(0).getAsString(), m.get(1).getAsInt(), -1);
		if (m.size() > 2 && !m.get(2).getAsString().isEmpty())
			Life.at(st.f, "particle minecraft:" + m.get(2).getAsString() + " ~ ~" + String.format(java.util.Locale.ROOT, "%.2f", m.size() > 5 ? m.get(5).getAsDouble() : st.f.getBbHeight() * 0.9)
				+ " ~ 0.5 0.4 0.5 0.01 " + (m.size() > 3 ? m.get(3).getAsInt() : 8));
		if (m.size() > 4 && !m.get(4).getAsString().isEmpty() && Life.chance(0.4)) Life.say(st, m.get(4).getAsString(), null, false);
		return true;
	}

	/** a standable spot near c (a random one) */
	static Vec3 near(ServerLevel level, Vec3 c, double min, double max) {
		ThreadLocalRandom rng = ThreadLocalRandom.current();
		for (int i = 0; i < 8; i++) {
			double a = rng.nextDouble(Math.PI * 2), d = min + rng.nextDouble(max - min);
			BlockPos b = BlockPos.containing(c.x + Math.cos(a) * d, c.y, c.z + Math.sin(a) * d);
			for (int dy = 2; dy >= -2; dy--) {
				BlockPos at = b.above(dy);
				if (level.getBlockState(at.below()).isFaceSturdy(level, at.below(), net.minecraft.core.Direction.UP)
					&& level.getBlockState(at).getCollisionShape(level, at).isEmpty() && level.getBlockState(at.above()).getCollisionShape(level, at.above()).isEmpty()
					&& level.getFluidState(at).isEmpty())
					return Vec3.atBottomCenterOf(at);
			}
		}
		return null;
	}

	/** a bottom slab or an upright stair near c, with room above: where to sit */
	static Vec3 seat(ServerLevel level, BlockPos c, int r) {
		Vec3 best = null; double bd = 1e9;
		for (BlockPos b : BlockPos.betweenClosed(c.offset(-r, -2, -r), c.offset(r, 2, r))) {
			BlockState s = level.getBlockState(b);
			boolean ok = (s.getBlock() instanceof SlabBlock && s.getValue(SlabBlock.TYPE) == SlabType.BOTTOM)
				|| (s.getBlock() instanceof StairBlock && s.getValue(StairBlock.HALF) == Half.BOTTOM);
			if (!ok || !level.getBlockState(b.above()).getCollisionShape(level, b.above()).isEmpty()) continue;
			double d = b.distSqr(c);
			if (d < 4 || d > bd) continue;
			bd = d; best = new Vec3(b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5);
		}
		return best;
	}

	static boolean taken(List<Life.S> crew, Vec3 seat) {
		for (Life.S o : crew) if (o.act.equals("seat") && o.moveTo != null && o.moveTo.distanceToSqr(seat) < 0.5) return true;
		return false;
	}

	static boolean sunny(ServerLevel level, BlockPos at) {
		long t = level.getDefaultClockTime() % 24000L;
		return t > 1000 && t < 11000 && !level.isRaining() && level.canSeeSky(at.above()) && !level.getBlockState(at.below()).is(BlockTags.ICE);
	}
}
