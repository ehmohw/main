package net.blackmarket.companion.life;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.blackmarket.companion.body.Bodies;
import net.blackmarket.companion.mixin.DisplayAccess;
import net.blackmarket.companion.mixin.ItemDisplayAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ShelfBlock;
import net.minecraft.world.level.block.entity.ShelfBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * 3.8c: WEAPONS PUT BY. The owner: "allow followers with weapons to lean them against the wall or mount them on the wall even if no shelf is available ... they must be protected against the player taking them. Breaking the block their on or dismissing the
 * follower from the room removes the weapon." At home, most days, it's put on an empty shelf, hung on a bit of wall with nothing on it, or stood against one, whichever that follower's like; and it isn't in its hand till it's wanted: called out, or on a
 * Dread Night. What's on the wall is a picture (a display, nothing to click or hit): there's nothing to take. With what's behind it gone (or something else put there), so is it, and it's back in hand; another place is found in a while.
 */
public final class Arms {
	private Arms() {}

	/** part: the role on its body. axis: the way it's long (sign: toward its head); at: its middle, from its model's; how long, how thick, at the body's size 1 (measured off the art) */
	private record Kind(String part, int axis, int sign, Vector3f at, float len, float thick, boolean hangs) {}
	private static final Map<String, Kind> KINDS = Map.of(
		"celi", new Kind("spear", 1, 1, new Vector3f(0, 0.491f, 0), 1.96f, 0.224f, false),
		"leo", new Kind("trident", 1, 1, new Vector3f(0, 0.436f, 0), 2.35f, 0.35f, true),
		"demo", new Kind("scythe", 1, 1, new Vector3f(0.4875f, 0.309f, 0), 2.27f, 0.34f, true),
		"dennis", new Kind("wrench", 1, 1, new Vector3f(0, -0.172f, -0.075f), 0.444f, 0.094f, true),
		"neighbor", new Kind("baton", 2, -1, new Vector3f(0, -0.019f, -0.231f), 0.488f, 0.088f, true),
		"capshun", new Kind("tool", 0, 1, new Vector3f(0.066f, -0.066f, 0), 0.531f, 0.03f, true),
		"tul", new Kind("gun", 2, -1, new Vector3f(0.0156f, -0.031f, -0.272f), 1.83f, 0.37f, false),
		"chef", new Kind("ladle", 1, 1, new Vector3f(0, -0.1125f, 0), 0.425f, 0.1375f, true),
		"lightbringer", new Kind("staff", 1, 1, new Vector3f(0, 0.297f, 0), 2.04f, 0.1125f, false),
		"sovereign", new Kind("weapon", 2, -1, new Vector3f(0, 0, -0.59f), 1.63f, 0.08f, true));

	private static final class At { long day = -1; boolean want, up; int next; Spot spot; Props.Prop p; TamableAnimal f; }
	/** kind 0: on a shelf, 1: on the wall, 2: against it. cells: what it's in front of (or on); side: the way it faces, out from the wall */
	private record Spot(int kind, List<BlockPos> cells, Direction side) {}
	private static final Map<Rooms.Live, At> ALL = new HashMap<>();
	static boolean has(String key) { return KINDS.containsKey(key); }
	static void stopping() { ALL.values().forEach(Arms::down); ALL.clear(); }
	private static void down(At a) { if (a.p != null) a.p.discard(); a.p = null; a.spot = null; a.up = false; }
	/** (Rooms.scan, Decor.clear) that's somebody's weapon there: nothing else goes on it */
	static boolean kept(BlockPos b) { for (At a : ALL.values()) if (a.up && a.spot.cells.contains(b)) return true; return false; }

	// ---------------------------------------------------------------- where
	private static boolean shelf(ServerLevel lv, BlockPos c) { return lv.getBlockState(c).getBlock() instanceof ShelfBlock && lv.getBlockEntity(c) instanceof ShelfBlockEntity s && s.getItems().stream().allMatch(ItemStack::isEmpty); }
	/** air, a sturdy wall behind it, no frame, painting, or bit of decoration on it */
	private static boolean wall(ServerLevel lv, BlockPos c, Direction side) {
		BlockPos w = c.relative(side.getOpposite());
		return lv.getBlockState(c).isAir() && lv.getBlockState(w).isFaceSturdy(lv, w, side) && lv.getEntitiesOfClass(net.minecraft.world.entity.decoration.HangingEntity.class, new AABB(c).deflate(0.02), e -> !e.isRemoved()).isEmpty()
			&& lv.getEntitiesOfClass(Interaction.class, new AABB(c).deflate(0.1), e -> e.entityTags().contains(Decor.PUT) || e.entityTags().contains(Trimmings.HIT)).isEmpty();
	}
	private static boolean stands(ServerLevel lv, Spot s) {
		if (s.kind == 0) return shelf(lv, s.cells.get(0));
		for (BlockPos c : s.cells) if (!wall(lv, c, s.side)) return false;
		return s.kind != 2 || lv.getBlockState(s.cells.get(0).below()).isFaceSturdy(lv, s.cells.get(0).below(), Direction.UP);
	}
	private static Spot spot(ServerLevel lv, Rooms.Live l, Kind k, float size) {
		BlockPos home = new BlockPos(l.r.x, l.r.y, l.r.z), best = null;
		if (k.len * size > 0.8f) for (BlockPos c : l.scan.cells) if (shelf(lv, c) && !lv.getBlockState(c.below()).isFaceSturdy(lv, c.below(), Direction.UP) && !kept(c) && (best == null || c.asLong() < best.asLong())) best = c.immutable();
		if (best != null) return new Spot(0, List.of(best), lv.getBlockState(best).getValue(ShelfBlock.FACING));
		boolean hangs = k.hangs || Boolean.getBoolean("bmcompanion.hang");
		Spot a = hangs ? hung(lv, l, k, size, home) : leant(lv, l, k, size, home);
		return a != null ? a : hangs ? leant(lv, l, k, size, home) : hung(lv, l, k, size, home);
	}
	/** a bit of wall as long as it is, at the height of your chest */
	private static Spot hung(ServerLevel lv, Rooms.Live l, Kind k, float size, BlockPos home) {
		int n = k.len * size <= 0.8f ? 1 : (int) Math.ceil(k.len * size + 0.1f); Spot best = null; double bd = 1e9;
		for (BlockPos s : l.scan.stands) {
			BlockPos c = s.above();
			for (Direction d : Direction.Plane.HORIZONTAL) {
				double dist = c.distSqr(home); if (dist >= bd || !l.scan.cells.contains(c)) continue;
				List<BlockPos> run = new ArrayList<>(); Direction along = d.getCounterClockWise();
				for (int i = 0; i < n; i++) { BlockPos q = c.relative(along, i).immutable(); if (!l.scan.cells.contains(q) || kept(q) || !wall(lv, q, d) || !Trimmings.open(lv, q, d)) break; run.add(q); }
				if (run.size() == n) { bd = dist; best = new Spot(1, run, d); }
			}
		}
		return best;
	}
	/** a corner if there is one, or anywhere along a wall: with nobody's things there */
	private static Spot leant(ServerLevel lv, Rooms.Live l, Kind k, float size, BlockPos home) {
		if (k.len * size <= 0.8f) return null;
		Spot best = null; double bd = 1e9;
		for (BlockPos c : l.scan.stands) for (Direction d : Direction.Plane.HORIZONTAL) {
			BlockPos up = c.above(); if (kept(c) || kept(up) || !wall(lv, c, d) || !wall(lv, up, d) || !Trimmings.open(lv, up, d)) continue;
			if (!lv.getEntitiesOfClass(Display.ItemDisplay.class, new AABB(c), e -> e.entityTags().contains("bm.lifeprop")).isEmpty()) continue;
			int walls = 0; for (Direction q : Direction.Plane.HORIZONTAL) if (lv.getBlockState(c.relative(q)).isFaceSturdy(lv, c.relative(q), q.getOpposite())) walls++;
			double v = Math.sqrt(c.distSqr(home)) - (walls == 2 ? 6 : walls > 2 ? -3 : 0); if (c.distSqr(home) < 2.5) v += 8;       // (not right in the way in)
			if (v < bd) { bd = v; best = new Spot(2, List.of(c.immutable(), up.immutable()), d); }
		}
		return best;
	}

	/** it's put there: turned with its flat side to the wall */
	private static boolean put(ServerLevel lv, Rooms.Live l, At a, Kind k, Display.ItemDisplay arm, Spot s) {
		float size = size(arm), z = s.kind == 0 ? Math.min(size, 0.94f / k.len) : size, len = k.len * z, thick = k.thick * z; boolean small = len <= 0.8f && s.kind == 1;
		// (the model's own directions, half a turn round as a display draws it: along it, and through it)
		Vector3f along = new Vector3f(), thin = new Vector3f(-1, 0, 0), mid = new Vector3f(-k.at.x, k.at.y, -k.at.z); along.setComponent(k.axis, k.axis == 1 ? k.sign : -k.sign); if (k.axis == 1) thin.set(0, 0, -1);
		float lean = 0.2f; Vector3f to = s.kind == 2 ? new Vector3f(0, (float) Math.cos(lean), -(float) Math.sin(lean)) : small ? new Vector3f(0, 1, 0) : new Vector3f(1, 0, 0), out = s.kind == 2 ? new Vector3f(0, (float) Math.sin(lean), (float) Math.cos(lean)) : new Vector3f(0, 0, 1);
		Matrix3f turn = new Matrix3f(to, out, new Vector3f(to).cross(out)).mul(new Matrix3f(along, thin, new Vector3f(along).cross(thin)).transpose()); Quaternionf q = turn.getNormalizedRotation(new Quaternionf());
		Vec3 c = Vec3.ZERO; for (BlockPos b : s.cells) c = c.add(Vec3.atCenterOf(b)); c = c.scale(1.0 / s.cells.size());
		double back = 0.5 - thick / 2 - 0.015, y = c.y; if (s.kind == 0) { back = 0.13; y += 0.02; }
		if (s.kind == 2) { back = 0.5 - 0.015 - thick / 2 - len / 2 * Math.sin(lean); y = s.cells.get(0).getY() + len / 2 * Math.cos(lean) + thick / 2 * Math.sin(lean); }
		c = new Vec3(c.x - s.side.getStepX() * back, y, c.z - s.side.getStepZ() * back).subtract(Seat.turned(q.transform(mid).mul(z), s.side.toYRot()));
		ItemStack it = real(arm); if (it.isEmpty()) return false;
		a.p = Seat.prop(lv, c, s.side.toYRot(), it.copy()); if (a.p == null) return false;
		a.p.landed = true; Seat.turn(a.p.e, q, z, 0); a.spot = s; a.up = true;
		return true;
	}
	private static float size(Display.ItemDisplay arm) { float s = DisplayAccess.bm$transformation(arm.getEntityData()).scale().x(); return s > 0.3f && s < 2.5f ? s : 0.9f; }

	// ---------------------------------------------------------------- when
	/** (Rooms.live) true: it's off to put it by, or to fetch it */
	static boolean live(ServerLevel lv, Rooms.Live l, Life.S st, ServerPlayer near) {
		Kind k = KINDS.get(l.r.key);
		if (k == null || l.visiting != null || Rooms.dread(lv.getServer(), lv)) return false;
		At a = ALL.computeIfAbsent(l, x -> new At());
		if (a.day != Ties.today()) { a.day = Ties.today(); a.want = Life.chance(0.92); if (a.next < Life.now) a.next = Life.now + 80 + Rooms.rnd(300); }
		if (a.up == a.want || Life.now < a.next || st.lying != 0) return false;
		if (!a.want) { a.next = Life.now + 200; if (near.distanceTo(l.host) > 26) { down(a); return false; } }
		if (!Life.free(st) || st.moveTo != null || !l.task.isEmpty()) return false;
		Display.ItemDisplay arm = Seat.part(l.host, k.part);
		if (arm == null) { a.next = Life.now + 600; return false; }
		if (a.want) { a.spot = spot(lv, l, k, size(arm)); if (a.spot == null) { a.next = Life.now + 1200; return false; } if (near.distanceTo(l.host) > 26) { put(lv, l, a, k, arm, a.spot); return false; } }
		BlockPos c = a.spot.cells.get(a.spot.cells.size() / 2), floor = null; double bd = 1e9;
		for (BlockPos b : l.scan.stands) { if (a.spot.kind == 2 && b.equals(a.spot.cells.get(0))) continue; double d = Vec3.atBottomCenterOf(b).distanceToSqr(Vec3.atCenterOf(c).add(a.spot.side.getStepX() * 0.6, -1.2, a.spot.side.getStepZ() * 0.6)); if (d < bd) { bd = d; floor = b; } }
		if (floor == null) return false;
		l.at = c; Rooms.task(l, st, "hw:arms", c, Vec3.atBottomCenterOf(floor), 240);
		return true;
	}
	/** (Rooms.doing) */
	static boolean doing(ServerLevel lv, Rooms.Live l, Life.S st) {
		if (!l.task.equals("hw:arms")) return false;
		if (!st.arrived && Life.now < l.taskUntil) return true;
		At a = ALL.computeIfAbsent(l, x -> new At()); Kind k = KINDS.get(l.r.key); st.moveTo = null;
		if (l.at != null) {
			BlockPos at = l.at; l.at = null; l.taskUntil = Life.now + 50; st.arrived = false;
			Life.hold(st, Care.toward(l.host.position(), Vec3.atCenterOf(at)), 46); boolean low = a.spot != null && a.spot.kind == 2; Life.gesture(l.host, low ? "bow" : "point", 30, -1);
			Duo.later(14, () -> {
				if (l.host == null || l.host.isRemoved() || !l.task.equals("hw:arms")) return;
				if (a.up) down(a); else { Display.ItemDisplay arm = Seat.part(l.host, k.part); Spot s = a.spot; a.spot = null; if (arm == null || s == null || !stands(lv, s) || !put(lv, l, a, k, arm, s)) { a.next = Life.now + 600; return; } }
				Life.at(l.host, "playsound minecraft:" + (low ? "block.wood.place" : "item.armor.equip_iron") + " neutral @a[distance=..14] ~ ~ ~ 0.5 1.2"); a.next = Life.now + 400;
			});
			return true;
		}
		Rooms.stop(l);
		return true;
	}
	/** (Town, each second) is what it's on still there? */
	static void tick() {
		for (var e : ALL.entrySet()) {
			Rooms.Live l = e.getKey(); At a = e.getValue();
			if (!a.up || l.host == null || !(l.host.level() instanceof ServerLevel lv)) continue;
			if (Rooms.dread(lv.getServer(), lv)) { down(a); a.next = Life.now + 400; continue; }
			if (!lv.isLoaded(a.spot.cells.get(0))) continue;
			if (a.p.e == null || a.p.e.isRemoved() || !stands(lv, a.spot)) { down(a); a.next = Life.now + 900 + Rooms.rnd(900); }
		}
	}

	// ---------------------------------------------------------------- not in its hand
	private static final String GONE = "hung_up";                                          // (a model with nothing in it)
	private static final Map<Integer, ItemStack> HID = new HashMap<>();
	private static boolean gone(Display.ItemDisplay d) { var id = ((ItemDisplayAccess) d).bm$item().get(DataComponents.ITEM_MODEL); return id != null && id.getPath().equals(GONE); }
	private static ItemStack real(Display.ItemDisplay d) { return gone(d) ? HID.getOrDefault(d.getId(), ItemStack.EMPTY) : ((ItemDisplayAccess) d).bm$item(); }
	/** (body/Glue, each tick, before it's sent: the pack dresses it afresh every second) */
	public static void each(ServerLevel level) {
		if (ALL.isEmpty()) return;
		for (var it = ALL.entrySet().iterator(); it.hasNext(); ) {
			var e = it.next(); Rooms.Live l = e.getKey(); At a = e.getValue();
			if (l.host == null || l.host.isRemoved() || Rooms.LIVE.get(l.id) != l || a.f != null && a.f != l.host) { down(a); it.remove(); continue; }      // (away with you, and it has it with it)
			a.f = l.host;
			if (l.host.level() != level || !(Bodies.of(l.host) instanceof Bodies.Body)) continue;
			Display.ItemDisplay d = Seat.part(l.host, KINDS.get(l.r.key).part);
			if (d == null) continue;
			if (a.up && !gone(d)) { HID.put(d.getId(), ((ItemDisplayAccess) d).bm$item().copy()); ((ItemDisplayAccess) d).bm$set(Seat.as(d, GONE)); }
			else if (!a.up && gone(d) && HID.remove(d.getId()) instanceof ItemStack was) ((ItemDisplayAccess) d).bm$set(was);
		}
	}
	/** (/bmcompanion town arms) */
	static boolean now(Rooms.Live l) { if (!has(l.r.key)) return false; At a = ALL.computeIfAbsent(l, x -> new At()); a.day = Ties.today(); a.want = !a.up; a.next = 0; l.nextAct = 0; return true; }
}
