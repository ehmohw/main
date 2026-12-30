package net.blackmarket.companion.life;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BannerBlock;
import net.minecraft.world.level.block.WallBannerBlock;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * 3.7o: SOMETHING TO DO WITH WHAT'S IN THE ROOM. The owner: "followers should be able to paint if a banner is set in their room"; "practice throwing items at target blocks (like a dartboard) and should also be able to spar with armor stands". Where to stand for each, and what at
 * (the moves are SitPose's, and what's in their hands is Care's). Nothing of yours is changed by it: the banner's as it was, the target gives no signal, and the stand only rocks. Words: crafts.txt.
 */
final class Practice {
	private Practice() {}

	/** where it stands, what it's turned to, and (sparring) who with; at: the block it's all about, so that there's only the one of them at it */
	record Plan(Vec3 stand, Vec3 goal, ArmorStand foe, BlockPos at) {}
	static final Map<Rooms.Live, Plan> PLANS = new WeakHashMap<>();

	static Plan find(ServerLevel lv, Rooms.Live l, Life.S st, String what) {
		if (l.scan == null || !Dangers.has(l.r.key, what.equals("paint") ? "pn.do" : what.equals("darts") ? "tg.do" : "sp.do") || !what.equals("spar") && !Care.can(st)) return null;
		Plan best = switch (what) { case "paint" -> { Plan p = paint(lv, l); yield p != null ? p : Smudge.spot(lv, l); } case "darts" -> darts(lv, l); default -> spar(l); };
		if (best != null) PLANS.put(l, best);
		return best;
	}
	private static boolean free(Rooms.Live l, BlockPos at) {
		for (var e : PLANS.entrySet()) if (e.getKey() != l && at.equals(e.getValue().at) && (e.getKey().task.equals("ac:paint") || e.getKey().task.equals("ac:darts") || e.getKey().task.equals("ac:spar"))) return false;
		return true;
	}
	/** a place in the room to put its feet, there or a step down from there */
	private static Vec3 floor(Rooms.Live l, double x, double y, double z) {
		for (int dy = 0; dy <= 2; dy++) { BlockPos b = BlockPos.containing(x, y - dy + 0.01, z); if (l.scan.stands.contains(b)) return new Vec3(x, b.getY(), z); }
		return null;
	}
	private static Plan nearer(Rooms.Live l, Plan a, Plan b) { return a == null || l.host.position().distanceToSqr(b.stand) < l.host.position().distanceToSqr(a.stand) ? b : a; }

	private static Plan paint(ServerLevel lv, Rooms.Live l) {
		Plan best = null; java.util.Set<BlockPos> seen = new java.util.HashSet<>();
		for (BlockPos c : l.scan.cells) for (Direction d : new Direction[] { Direction.UP, Direction.DOWN, null }) {
			BlockPos b = d == null ? c : c.relative(d); var s = lv.getBlockState(b);
			if (!seen.add(b) || !(s.getBlock() instanceof net.minecraft.world.level.block.AbstractBannerBlock) || !free(l, b)) continue;
			Vec3 mid = Vec3.atBottomCenterOf(b);
			if (s.getBlock() instanceof WallBannerBlock) {
				Direction out = s.getValue(WallBannerBlock.FACING);
				Vec3 to = floor(l, mid.x + out.getStepX() * 0.36, b.getY(), mid.z + out.getStepZ() * 0.36);
				if (to != null) best = nearer(l, best, new Plan(to, new Vec3(mid.x - out.getStepX() * 0.42, b.getY(), mid.z - out.getStepZ() * 0.42), null, b.immutable()));
			} else if (s.getBlock() instanceof BannerBlock) {
				double a = Math.toRadians(s.getValue(BannerBlock.ROTATION) * 22.5), x = -Math.sin(a), z = Math.cos(a);
				for (int side : new int[] { 1, -1 }) {
					Vec3 to = floor(l, mid.x + x * 0.95 * side, b.getY(), mid.z + z * 0.95 * side);
					if (to != null && Math.abs(to.y - b.getY()) < 0.1) { best = nearer(l, best, new Plan(to, new Vec3(mid.x, b.getY() + 1, mid.z), null, b.immutable())); break; }
				}
			}
		}
		return best;
	}

	/** straight in front of it, two to five blocks off, with nothing in the way */
	private static Plan darts(ServerLevel lv, Rooms.Live l) {
		Plan best = null; double bd = 1e9;
		for (BlockPos c : l.scan.cells) for (Direction in : Direction.Plane.HORIZONTAL) {
			BlockPos b = c.relative(in);
			if (!lv.getBlockState(b).is(Blocks.TARGET) || !free(l, b)) continue;
			Direction out = in.getOpposite();
			for (int n = 1; n <= 5; n++) {
				BlockPos q = b.relative(out, n);
				if (!lv.getBlockState(q).getCollisionShape(lv, q).isEmpty() || !l.scan.cells.contains(q)) break;
				if (n < 2) continue;
				Vec3 to = floor(l, q.getX() + 0.5, b.getY(), q.getZ() + 0.5);
				if (to == null || Math.abs(n - 3.5) >= bd) continue;
				bd = Math.abs(n - 3.5); best = new Plan(to, Vec3.atCenterOf(b).add(out.getStepX() * 0.5, 0, out.getStepZ() * 0.5), null, b.immutable());
			}
		}
		return best;
	}

	private static Plan spar(Rooms.Live l) {
		Plan best = null; double k = Life.STATES.get(l.host) instanceof Life.S st && Care.can(st) ? 0.98 : 1.15;
		for (ArmorStand a : l.scan.racks) {
			if (!a.isAlive() || a.isRemoved() || !free(l, a.blockPosition())) continue;
			for (int i = 0; i < 8; i++) {
				double t = Math.PI * i / 4;
				Vec3 to = floor(l, a.getX() + Math.cos(t) * k, a.getY(), a.getZ() + Math.sin(t) * k);
				if (to != null && Math.abs(to.y - a.getY()) < 0.6) best = nearer(l, best, new Plan(to, a.position().add(0, 1, 0), a, a.blockPosition()));
			}
		}
		return best;
	}

	/** weapons each follower prefers when sparring (null = punch/stick/bow cycle) */
	private static final Map<String, String> GEAR = Map.ofEntries(
		Map.entry("leo", "sword"), Map.entry("celi", "sword"), Map.entry("dennis", "axe"),
		Map.entry("emma", "stick"), Map.entry("ava", "bow"), Map.entry("keeper", "sword"),
		Map.entry("ashur", "sword"), Map.entry("vexis", "sword"), Map.entry("sovereign", "sword"),
		Map.entry("pearl", "bow"), Map.entry("pearlq", "sword"), Map.entry("emerson", "sword"), Map.entry("axel", "stick"), Map.entry("aristo", "sword"), Map.entry("zib", "sword"), Map.entry("steve", "sword"));

	/** it only rocks, as it does when you hit it once — with punch, stick, weapon, or bow variety */
	static void strike(Life.S st, ArmorStand a, boolean hard) {
		if (a == null || !a.isAlive() || !(a.level() instanceof ServerLevel lv)) return;
		lv.broadcastEntityEvent(a, (byte) 32);
		Vec3 dir = st.f.position().subtract(a.position()).multiply(1, 0, 1);
		if (dir.lengthSqr() < 1e-4) dir = new Vec3(0, 0, 1);
		Vec3 v = a.position().add(dir.normalize().scale(0.25));
		String mode = GEAR.getOrDefault(st.r.key, switch ((Math.abs(st.r.key.hashCode() + Life.now / 400)) % 4) {
			case 1 -> "stick";
			case 2 -> "sword";
			case 3 -> "bow";
			default -> "punch";
		});
		switch (mode) {
			case "bow" -> {
				Vec3 mid = st.f.position().add(0, 1.1, 0).lerp(v.add(0, 1.0, 0), 0.55);
				Life.at(st.f, "playsound minecraft:entity.arrow.shoot neutral @a[distance=..12] ~ ~ ~ 0.45 1.05");
				Life.at(st.f, String.format(java.util.Locale.ROOT, "particle minecraft:crit %.2f %.2f %.2f 0.15 0.1 0.15 0.08 4", mid.x, mid.y, mid.z));
				Duo.later(4, () -> {
					if (!a.isAlive()) return;
					Life.at(a, "playsound minecraft:entity.arrow.hit neutral @a[distance=..12] ~ ~ ~ 0.45 1.15");
					Life.at(a, String.format(java.util.Locale.ROOT, "particle minecraft:crit %.2f %.2f %.2f 0.08 0.12 0.08 0.12 %d", v.x, a.getY() + 1.05, v.z, hard ? 8 : 5));
				});
			}
			case "sword", "axe" -> {
				Life.at(st.f, String.format(java.util.Locale.ROOT, "particle minecraft:sweep_attack %.2f %.2f %.2f 0 0 0 0 1", v.x, a.getY() + 1.0, v.z));
				Life.at(st.f, String.format(java.util.Locale.ROOT, "particle minecraft:crit %.2f %.2f %.2f 0.12 0.15 0.12 0.15 %d", v.x, a.getY() + 0.95, v.z, hard ? 10 : 5));
				Life.at(st.f, "playsound minecraft:entity.player.attack." + (mode.equals("axe") ? "crit" : "sweep") + " neutral @a[distance=..12] ~ ~ ~ 0.45 " + (hard ? "0.9" : "1.1"));
			}
			case "stick" -> {
				Life.at(st.f, String.format(java.util.Locale.ROOT, "particle minecraft:crit %.2f %.2f %.2f 0.08 0.12 0.08 0.1 %d", v.x, a.getY() + 0.95, v.z, hard ? 6 : 3));
				Life.at(st.f, "playsound minecraft:block.wood.hit neutral @a[distance=..12] ~ ~ ~ 0.55 " + (hard ? "0.85" : "1.2"));
			}
			default -> {
				Life.at(st.f, String.format(java.util.Locale.ROOT, "particle minecraft:crit %.2f %.2f %.2f 0.1 0.15 0.1 0.15 %d", v.x, a.getY() + 0.95, v.z, hard ? 9 : 4));
				Life.at(st.f, "playsound minecraft:entity.player.attack." + (hard ? "strong" : "weak") + " neutral @a[distance=..12] ~ ~ ~ 0.4 " + (hard ? "0.9" : "1.2"));
			}
		}
	}
}
