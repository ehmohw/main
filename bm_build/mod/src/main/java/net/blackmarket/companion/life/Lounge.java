package net.blackmarket.companion.life;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * MAKING THEMSELVES COMFORTABLE. The owner: "Followers may kick their legs atop slabs or other level blocks if they're sitting. or, if they're laying on the ground and there's a raised block nearby, they may kick their legs up and rest them on that as if lounging" / "female
 * followers or other playful followers may lay on their stomach to read a book while their feet kick playfully behind them".
 *   UP      on its back, hands behind its head, its feet up on a slab, a bed, a step (or up the wall, if it's higher than its legs are long)
 *   PRONE   on its front with a book, up on its elbows, feet going behind it
 *   EDGE    (flag 1024) sat on the edge of something: its legs swing, now and then (the client's Anim.kick)
 * The poses are SitPose's (sits/up<cm>, sits/prone), so a skirt goes with them (Seat). Here: where there's room for it, and keeping it there.
 */
final class Lounge {
	private Lounge() {}

	record Spot(Vec3 at, float yaw, String what) {}
	private static final class On { Spot s; int until; double floor; final List<String> hid = new ArrayList<>(); }
	private static final Map<Life.S, On> ON = new HashMap<>();
	/** who reads on its front */
	private static final Set<String> PRONE = Set.of("emma", "celi", "ava", "pearlq", "ashur", "kettle", "pearl", "neighbor", "capshun");
	static final String[] HELD = { "trident", "scythe", "gun", "ladle", "weapon", "harpoon", "wrench", "baton", "tool", "mace", "axe" };

	static void stopping() { ON.clear(); }
	static boolean on(Life.S st) { return ON.containsKey(st); }

	static boolean can(Life.S st) { return st.r.kind.equals("biped") && Idle.fitsOnBed(st) && !Life.hovering(st.f) && leg(st) > 0.3f; }
	static boolean reads(Life.S st) { return PRONE.contains(st.r.key) && can(st); }

	/** how long its legs are: floor to hip */
	private static float leg(Life.S st) {
		Display.ItemDisplay d = Seat.part(st.f, "legr");
		if (d == null) return 0;
		SitPose.Rig r = SitPose.rig(st.r.key, Seat.plain(d));
		if (r != null) return r.hipY() * r.k();
		return Math.clamp((float) (d.getY() + net.blackmarket.companion.mixin.DisplayAccess.bm$transformation(d.getEntityData()).translation().y() - st.f.getY()), 0, 1.4f);
	}
	/** a body that SitPose hasn't the measure of, from where its parts are now (the client does the same: Anim.measured) */
	static SitPose.Rig measured(Life.S st) {
		if (!can(st)) return null;
		Vec3 hip = joint(st, "legr"), sh = joint(st, "armr"), mid = joint(st, "body"), el = joint(st, "forer");
		if (hip == null || sh == null || mid == null || sh.y <= hip.y) return null;
		float hy = (float) hip.y, sy = (float) sh.y, sx = (float) Math.abs(sh.x), palm = hy * 0.95f;
		return new SitPose.Rig(1, Math.max(0.05f, (float) Math.abs(hip.x)), hy, Math.min((float) mid.y, hy + 0.15f), sx, sy, sx, el == null ? (sy + palm) / 2 : (float) el.y, sx, palm, el != null, 0, 0, 0, 0, 0, false);
	}
	private static Vec3 joint(Life.S st, String role) {
		Display.ItemDisplay d = Seat.part(st.f, role);
		if (d == null) return null;
		var t = net.blackmarket.companion.mixin.DisplayAccess.bm$transformation(d.getEntityData()).translation();
		double a = Math.toRadians(st.f.yBodyRot), dx = d.getX() - st.f.getX(), dz = d.getZ() - st.f.getZ();
		return new Vec3(t.x() + Math.cos(a) * dx + Math.sin(a) * dz, d.getY() + t.y() - st.f.getY(), t.z() - Math.sin(a) * dx + Math.cos(a) * dz);
	}
	private static String name(Life.S st, String what) {
		Display.ItemDisplay d = Seat.part(st.f, "legr");
		SitPose.Rig r = d == null ? null : SitPose.rig(st.r.key, Seat.plain(d));
		return r == null ? "sits/" + what + "/-" : SitPose.name(what, r);
	}

	// ------------------------------------------------------------------------------------------------ where
	/** floor with nothing on it but a rug, and room over it */
	private static boolean flat(ServerLevel lv, BlockPos b) {
		var c = lv.getBlockState(b).getCollisionShape(lv, b);
		return lv.getBlockState(b.below()).isFaceSturdy(lv, b.below(), Direction.UP) && (c.isEmpty() || c.max(Direction.Axis.Y) < 0.1) && lv.getFluidState(b).isEmpty() && lv.getBlockState(b.above()).getCollisionShape(lv, b.above()).isEmpty();
	}
	/** nobody puts their feet up on a fire, or in the sink */
	private static boolean hot(net.minecraft.world.level.block.state.BlockState s) { String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath(); return id.contains("campfire") || id.contains("magma") || id.contains("cactus") || id.contains("cauldron") || id.contains("stonecutter") || id.contains("brewing") || id.contains("cake") || id.contains("candle"); }
	private static final Map<Life.S, Spot> BOUND = new java.util.WeakHashMap<>();                 // (picked, and on its way there)
	private static Spot mine(Life.S st, Spot s) { BOUND.put(st, s); return s; }
	private static boolean taken(ServerLevel lv, Life.S st, Vec3 at) {
		for (var e : ON.entrySet()) if (e.getKey() != st && e.getValue().s.at.distanceToSqr(at) < 5) return true;                    // (lying down, they're longer than they're wide)
		for (var e : BOUND.entrySet()) if (e.getKey() != st && e.getValue().at.distanceToSqr(at) < 5 && (e.getKey().act.equals("lounge") || Rooms.at(e.getKey()).contains("ac:lounge") || Rooms.at(e.getKey()).contains("ac:prone"))) return true;
		for (Entity e : lv.getEntities(st.f, new net.minecraft.world.phys.AABB(at, at).inflate(1.1, 0.8, 1.1), x -> x instanceof net.minecraft.world.entity.LivingEntity)) if (!e.isRemoved()) return true;
		return false;
	}
	/** somewhere of these for its feet to go up */
	static Spot up(ServerLevel lv, Life.S st, List<BlockPos> from) {
		if (!can(st)) return null;
		float len = leg(st);
		List<BlockPos> l = new ArrayList<>(from); Collections.shuffle(l);
		Spot wall = null; int n = 0;
		for (BlockPos b : l) {
			if (++n > 60) break;
			if (!flat(lv, b)) continue;
			for (Direction d : Direction.Plane.HORIZONTAL) {
				BlockPos q = b.relative(d), back = b.relative(d.getOpposite());
				var s = lv.getBlockState(q);
				var c = s.getCollisionShape(lv, q);
				if (c.isEmpty() || !flat(lv, back) || s.getBlock() instanceof net.minecraft.world.level.block.DoorBlock || hot(s)) continue;
				double top = c.max(Direction.Axis.Y);
				if (FootSteps.ottoman(lv, b) && Barefoot.off(st.f) && top >= 0.4) { Spot spot = new Spot(Vec3.atBottomCenterOf(b).add(d.getStepX() * 0.15, 0, d.getStepZ() * 0.15), d.toYRot(), name(st, "up" + Math.min(80, (int) Math.round(top * 100)))); if (!taken(lv, st, spot.at)) return mine(st, spot); }   // [feet]
				if (top < 0.4 || top > 1.01) continue;
				int cm = top > 0.8 ? 100 : (int) Math.round(top * 100);
				if (cm == 100 && (!s.isCollisionShapeFullBlock(lv, q) || wall != null)) continue;
				if (cm < 100 && !lv.getBlockState(q.above()).getCollisionShape(lv, q.above()).isEmpty()) continue;
				if (cm < 100 && SitPose.raise(len, cm) > 69) continue;                                     // (too high for legs that short: they'd stand up beside it, resting on nothing)
				double far = 0.5 - SitPose.reach(len, cm);
				Vec3 at = Vec3.atBottomCenterOf(b).add(d.getStepX() * far, 0, d.getStepZ() * far);
				if (taken(lv, st, at)) continue;
				Spot spot = new Spot(at, d.toYRot(), name(st, "up" + cm));
				if (cm < 100) return mine(st, spot);
				wall = spot;
			}
		}
		return wall == null ? null : mine(st, wall);
	}
	/** somewhere to stretch out on its front */
	static Spot prone(ServerLevel lv, Life.S st, List<BlockPos> from) {
		if (!reads(st)) return null;
		List<BlockPos> l = new ArrayList<>(from); Collections.shuffle(l);
		Spot any = null; int n = 0;
		for (BlockPos b : l) {
			if (++n > 60) break;
			if (!flat(lv, b)) continue;
			for (Direction d : Direction.Plane.HORIZONTAL) {
				if (!flat(lv, b.relative(d)) || !flat(lv, b.relative(d.getOpposite())) || taken(lv, st, Vec3.atBottomCenterOf(b))) continue;
				Spot s = new Spot(Vec3.atBottomCenterOf(b), d.toYRot(), name(st, "prone"));
				if (!lv.getBlockState(b).getCollisionShape(lv, b).isEmpty() || lv.getBlockState(b.below()).is(net.minecraft.tags.BlockTags.WOOL)) return mine(st, s);      // (on a rug, for choice)
				if (any == null) any = s;
			}
		}
		return any == null ? null : mine(st, any);
	}
	/** the floor round about c */
	static List<BlockPos> about(BlockPos c, int r) { List<BlockPos> l = new ArrayList<>(); for (BlockPos b : BlockPos.betweenClosed(c.offset(-r, -1, -r), c.offset(r, 1, r))) l.add(b.immutable()); return l; }

	// ------------------------------------------------------------------------------------------------ down, and up again
	/** it's as good as there: down it goes, for so long */
	static boolean begin(Life.S st, Spot s, int ticks) {
		if (s == null || st.f.position().distanceTo(s.at) > (s.what.startsWith("sits/recline") ? 2.6 : 1.7)) return false;
		if (s.what.startsWith("sits/recline")) st.f.teleportTo(s.at.x, s.at.y, s.at.z);
		st.moveTo = null; st.moveToE = null; st.f.getNavigation().stop();
		On o = new On(); o.s = s; o.until = Life.now + ticks;
		BlockPos b = BlockPos.containing(s.at); var rug = st.f.level().getBlockState(b).getCollisionShape(st.f.level(), b);
		o.floor = s.at.y + (rug.isEmpty() || s.what.startsWith("sits/recline") ? 0 : Math.min(0.1, rug.max(Direction.Axis.Y)));
		ON.put(st, o);
		hold(st, o);
		st.f.addTag("bm.lfz");
		Life.gesture(st.f, s.what, ticks, -1);
		st.satYaw = s.yaw;
		if (!st.r.key.equals("celi")) for (String h : HELD) if (Seat.part(st.f, h) != null) { o.hid.add(h); Seat.show(st.f, h, false); }
		return true;
	}
	private static void hold(Life.S st, On o) {
		var f = st.f;
		double dx = o.s.at.x - f.getX(), dz = o.s.at.z - f.getZ(), d = Math.hypot(dx, dz), k = d < 0.02 ? 1 : Math.min(1, 0.12 / d);
		f.setPos(f.getX() + dx * k, o.floor, f.getZ() + dz * k); f.setDeltaMovement(Vec3.ZERO);                  // (so near the edge of a bed, it was put up on top of it: and lay on the air, its feet on nothing)
		f.setYRot(o.s.yaw); f.setYBodyRot(o.s.yaw); f.setYHeadRot(o.s.yaw);
		if (!f.getNavigation().isDone()) f.getNavigation().stop();
	}
	static void end(Life.S st) {
		On o = ON.remove(st);
		if (o == null) return;
		for (String h : o.hid) Seat.show(st.f, h, true);
		if (st.f.isRemoved()) return;
		if (st.lying == 0 && !Life.minds(st.act)) st.f.removeTag("bm.lfz");
		String[] w = o.s.what.split("/");
		if (st.lying != 0 || st.f.getTarget() != null || st.f.hurtTime > 0 || !st.sat.equals(o.s.what) || Life.now - st.satAt < 30) { Life.gesture(st.f, "stop", 0, -1); return; }
		Life.gesture(st.f, "sits/rise" + w[1] + "/" + w[2], SitPose.RISE, -1); st.satYaw = o.s.yaw; Life.hold(st, o.s.yaw, SitPose.RISE - 6);
		// (the owner: "They may also stretch after lounging for awhile")
		if (Life.now - st.satAt > 300 && Life.chance(0.55)) Duo.later(SitPose.RISE + 8, () -> { if (!st.f.isRemoved() && st.lying == 0 && st.moveTo == null && !Life.busy(st) && !Care.on(st) && Care.can(st) && st.f.getTarget() == null) Care.begin(st, "stretch", null); });
	}
	/** (body/Glue, before a tick's sent) those lying about stay as they lie, too */
	static void still() { for (var e : ON.entrySet()) if (!e.getKey().f.isRemoved() && e.getKey().moveTo == null && e.getKey().lying == 0) hold(e.getKey(), e.getValue()); }
	/** on a bed by day, awake: propped up on the pillow, legs along it */
	static Spot bed(ServerLevel lv, Life.S st, BlockPos head) {
		var s = lv.getBlockState(head);
		if (!can(st) || !(s.getBlock() instanceof net.minecraft.world.level.block.BedBlock)) return null;
		Direction foot = s.getValue(net.minecraft.world.level.block.BedBlock.FACING).getOpposite();
		return new Spot(new Vec3(head.getX() + 0.5 + foot.getStepX() * 0.74, head.getY() + 0.5625, head.getZ() + 0.5 + foot.getStepZ() * 0.74), foot.toYRot(), name(st, "recline"));
	}
	/** (Life, every tick) */
	static void run() {
		if (ON.isEmpty()) return;
		for (var e : List.copyOf(ON.entrySet())) {
			Life.S st = e.getKey(); On o = e.getValue();
			boolean at = st.act.equals("room") || st.act.equals("lounge");
			if (!st.f.isAlive() || st.f.isRemoved() || !at || st.lying != 0 || st.f.getTarget() != null || st.f.hurtTime > 0 || Life.now >= o.until || st.moveTo != null || !st.sat.equals(o.s.what)) { end(st); if (st.act.equals("lounge")) Life.end(st); continue; }
			hold(st, o);
		}
	}

	// ------------------------------------------------------------------------------------------------ out with you
	private static final Map<Life.S, Spot> WANT = new java.util.WeakHashMap<>();
	/** (Idle) on its back with its feet up, or on its front with a book */
	static boolean out(ServerLevel lv, Life.S st, net.minecraft.server.level.ServerPlayer p) {
		if (!can(st) || lv.isRainingAt(st.f.blockPosition())) return false;
		boolean book = reads(st) && Life.chance(0.4);
		Spot s = book ? prone(lv, st, about(p.blockPosition(), 3)) : up(lv, st, about(p.blockPosition(), 5));
		if (s == null || s.at.distanceTo(p.position()) < 1.6) return false;
		WANT.put(st, s);
		Life.begin(st, "lounge", 0); Life.go(st, s.at, 1.2, 0.7);
		return true;
	}
	/** (Idle, each think) */
	static void think(Life.S st, boolean gone) {
		if (gone) { end(st); Life.end(st); return; }
		if (on(st)) return;
		Spot s = WANT.get(st);
		if (st.stage == 1 || s == null) { Life.end(st); return; }
		if (Life.now - Life.player(st.owner).idleSince < 10) { Life.end(st); return; }                 // (you're going somewhere: it hasn't lain down yet, so never mind)
		boolean by = st.f.position().distanceTo(s.at) < 1.5;
		if (!st.arrived && !by) { if (Life.now - st.lastGesture > 400 && st.moveTo == null) Life.end(st); return; }
		st.stage = 1;
		int t = 900 + Rooms.rnd(700);
		if (!begin(st, s, t)) { Life.end(st); return; }
		if (s.what.startsWith("sits/prone")) { book(st, t); if (Life.chance(0.5) && st.owner != null && Chatter.quiet(st.owner)) Words.say(st.owner, st.f, Dangers.word(st.r.key, "ac.read"), Chatter.Kind.REACT, "", ""); }
		else if (Life.chance(0.4) && st.owner != null && Chatter.quiet(st.owner)) Words.say(st.owner, st.f, Dangers.word(st.r.key, "ac.loaf"), Chatter.Kind.REACT, "", "");
	}
	static Props.Prop book(Life.S st, int ticks) { return Props.held(st.f, st.r.key.equals("celi") || st.r.key.equals("emma") ? "minecraft:enchanted_book" : "minecraft:book", ticks - 10, "", new Vec3(0, 0.2, 0.62 + leg(st) * 0.62), 0.32); }
}
