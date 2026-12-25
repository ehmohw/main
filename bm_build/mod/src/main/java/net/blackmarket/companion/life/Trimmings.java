package net.blackmarket.companion.life;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 3.7s: THE REST OF THE TRIMMINGS. The owner: "Can you add a few more festive decor pieces per holiday? like mistletoe, wreaths, etc for Christmas? The wreaths go on doors. Any other ideas for the other holidays?"
 *   on the outside of each door      a wreath: green, black and orange, or flowers; it goes round with the door
 *   from the ceiling, by the way in  mistletoe, paper bats, or eggs on a hanger
 *   on a wall (by the fire, if there is one)   stockings, "BOO", or a paper bunny
 *   on the floor                     candy canes, a gravestone, or a chocolate bunny
 * They go up with the tree and the lights (Holidays), once for a room however many live in it. Punch one: it's down for the season. Sneak + right-click: move it. Sneak + punch: it's yours, and there's another before long. Nobody ever minds.
 */
final class Trimmings {
	private Trimmings() {}

	static final String HIT = "bm.htrim";
	/** how long before they've another up, once you've had one */
	static final int AGAIN = 500;
	private static final class Trim { String slot, kind, key; Display.ItemDisplay d; Interaction hit; BlockPos door; boolean front; Decor.Spot s; }
	private static final class Set { final List<Trim> all = new ArrayList<>(); Rooms.Scan looked; String now = ""; int again; }
	private static final Map<Rooms.Live, Set> SETS = new HashMap<>();
	/** what somebody's carrying about to put somewhere else */
	private record Carry(Rooms.Live l, String slot, String kind, int since) {}
	private static final Map<UUID, Carry> CARRY = new HashMap<>();
	static void stopping() { for (Set s : SETS.values()) clear(s); SETS.clear(); CARRY.clear(); }

	private static void clear(Set s) { for (Trim t : s.all) gone(t); s.all.clear(); s.looked = null; }
	private static void gone(Trim t) { if (t.d != null) t.d.discard(); if (t.hit != null) t.hit.discard(); }

	/** (Holidays.tick, each second) */
	static void keep(ServerLevel lv, Rooms.Live l, List<String> ups) {
		String now = String.join("+", ups); boolean up = !ups.isEmpty();
		Set s = SETS.get(l);
		List<Rooms.Live> share = Holidays.sharing(l);
		boolean mine = up && share.stream().filter(x -> x.host != null).min(Comparator.comparing(x -> x.id)).orElse(l) == l;                // (one of them sees to it)
		if (!mine) { if (s != null) { clear(s); SETS.remove(l); } return; }
		if (s == null) SETS.put(l, s = new Set());
		if (!s.now.equals(now)) { s.looked = null; s.now = now; }
		if (Life.now < s.again) return;
		boolean whole = s.all.stream().allMatch(t -> t.d != null && !t.d.isRemoved() && t.hit != null && !t.hit.isRemoved());
		if (s.looked == l.scan && whole) return;
		s.looked = l.scan;
		Map<String, Trim> want = plan(lv, l, ups, s);
		for (Trim t : List.copyOf(s.all)) { Trim w = want.get(t.slot); if (w != null && w.kind.equals(t.kind) && w.key.equals(t.key) && !t.d.isRemoved() && !t.hit.isRemoved()) want.remove(t.slot); else { gone(t); s.all.remove(t); } }
		for (Trim w : want.values()) {
			Decor.Piece x = Decor.ALL.get(w.kind);
			w.d = Decor.show(lv, x, w.door == null ? Decor.item(w.kind, 1) : Decor.on(w.kind, w.door, w.front), w.s); w.hit = w.d == null ? null : Decor.box(lv, x, w.s, HIT);
			if (w.hit == null) { gone(w); continue; }
			Props.Prop p = new Props.Prop(); p.e = w.d; p.from = w.s.at(); p.landed = true; Props.ALL.add(p);       // (or it's swept up)
			s.all.add(w);
		}
	}
	static void leaving(Rooms.Live l) { Set s = SETS.remove(l); if (s != null) clear(s); CARRY.values().removeIf(c -> c.l == l); }
	/** (Holidays.seen) nor through a gravestone */
	static void seen(Rooms.Live l) { for (Set s : SETS.values()) for (Trim t : s.all) if (t.slot.startsWith("floor") && l.scan.stands.size() > 8) l.scan.stands.remove(BlockPos.containing(t.s.box().add(0, 0.1, 0))); }
	/** (Holidays.tick) nobody lives there now; or it's left over from a crash */
	static void sweep() {
		SETS.entrySet().removeIf(e -> { if (Rooms.LIVE.get(e.getKey().id) == e.getKey() && e.getKey().host != null) return false; clear(e.getValue()); return true; });
		for (Entity e : List.copyOf(net.blackmarket.companion.body.Present.watched(HIT))) if (SETS.values().stream().noneMatch(s -> s.all.stream().anyMatch(t -> t.hit == e))) e.discard();
		CARRY.entrySet().removeIf(e -> { ServerPlayer p = Life.server.getPlayerList().getPlayer(e.getKey()); if (p != null && Life.now - e.getValue().since < 1200) return false; again(e.getValue().l, 0); return true; });
	}
	private static void again(Rooms.Live l, int in) { for (Rooms.Live x : Holidays.sharing(l)) { Set s = SETS.get(x); if (s != null) { s.looked = null; s.again = Life.now + in; } } }

	private static Map<String, Trim> plan(ServerLevel lv, Rooms.Live l, List<String> ups, Set had) {
		Map<String, Trim> o = new java.util.LinkedHashMap<>();
		// the doors: the outside of each
		List<BlockPos> doors = new ArrayList<>();
		for (BlockPos c : l.scan.cells) for (Direction d : Direction.Plane.HORIZONTAL) { BlockPos b = c.relative(d); if (lv.getBlockState(b).getBlock() instanceof DoorBlock && lv.getBlockState(b).getValue(DoorBlock.HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER && !doors.contains(b)) doors.add(b.immutable()); }
		doors.sort(Comparator.comparingLong(BlockPos::asLong));
		BlockPos way = null;
		for (int i = 0; i < doors.size() && i < 4; i++) {
			BlockPos b = doors.get(i); BlockPos in = null;
			for (Direction d : Direction.Plane.HORIZONTAL) if (l.scan.cells.contains(b.relative(d))) { BlockPos q = b.relative(d); if (in == null || d.getAxis() == lv.getBlockState(b).getValue(DoorBlock.FACING).getAxis()) in = q; }
			if (in == null) continue;
			if (way == null) way = in;
			Direction f = lv.getBlockState(b).getValue(DoorBlock.FACING); boolean front = !b.relative(f.getOpposite()).equals(in);
			door(lv, l, o, "door" + i, ups.get(i % ups.size()), b.above(), front);
		}
		// what you've moved goes where you put it, if it can
		// (the first season's, and then the next one's, wherever there's room left)
		for (int n = 0; n < ups.size(); n++) for (String base : new String[] { "hang", "wall", "floor" }) {
			String now = ups.get(n), slot = n == 0 ? base : base + ":" + now;
			if (down(l, slot, now) || carried(l, slot)) continue;
			String kind = base + "_" + now; Decor.Piece x = Decor.ALL.get(kind); String put = l.h.spots.get(slot); Trim t = new Trim(); t.slot = slot; t.kind = kind;
			if (put != null) { String[] w = put.split(","); at(lv, x, t, BlockPos.of(Long.parseLong(w[0])), Direction.from3DDataValue(Integer.parseInt(w[1])), Float.parseFloat(w[2]), l); }
			if (t.s == null) for (Trim q : had.all) if (q.slot.equals(slot) && q.kind.equals(kind) && !q.hit.isRemoved() && (!base.equals("wall") || open(lv, BlockPos.containing(q.s.at()), Direction.from3DDataValue(Integer.parseInt(q.key.split(",")[1]))))) { String[] w = q.key.split(","); at(lv, x, t, BlockPos.of(Long.parseLong(w[0])), Direction.from3DDataValue(Integer.parseInt(w[1])), Float.parseFloat(w[2]), l); }      // (where it is already, if it still can be)
			if (t.s == null) switch (base) { case "hang" -> hang(lv, l, x, t, way); case "wall" -> wall(lv, l, x, t); default -> { BlockPos b = l.scan.stands.size() < 14 ? null : Holidays.corner(lv, l); if (b != null) at(lv, x, t, b, Direction.UP, Care.toward(Vec3.atBottomCenterOf(b), Vec3.atBottomCenterOf(l.scan.stands.get(l.scan.stands.size() / 2))), l); } }
			if (t.s != null && o.values().stream().anyMatch(q -> q.s.at().distanceToSqr(t.s.at()) < 0.8)) t.s = null;      // (there's another of theirs there)
			if (t.s != null) o.put(slot, t);
		}
		return o;
	}
	private static void door(ServerLevel lv, Rooms.Live l, Map<String, Trim> o, String slot, String now, BlockPos upper, boolean front) {
		if (down(l, slot, now) || carried(l, slot)) return;
		String put = l.h.spots.get(slot); Trim t = new Trim(); t.slot = slot; t.kind = "door_" + now; Decor.Piece x = Decor.ALL.get(t.kind);
		if (put != null) {
			String[] w = put.split(","); BlockPos b = BlockPos.of(Long.parseLong(w[0]));
			if (w[1].equals("d") && lv.getBlockState(b).getBlock() instanceof DoorBlock) { upper = b; front = w[2].equals("1"); }
			else if (!w[1].equals("d")) { at(lv, x, t, b, Direction.from3DDataValue(Integer.parseInt(w[1])), 0, l); if (t.s != null) { o.put(slot, t); return; } }
		}
		t.s = Decor.door(lv, x, upper, front); t.door = upper; t.front = front; t.key = upper.asLong() + ",d," + front;
		final BlockPos u = upper; final boolean f = front;
		if (t.s != null && o.values().stream().noneMatch(q -> u.equals(q.door) && q.front == f)) o.put(slot, t);
	}
	/** on: the block of wall it's on (or, for a ceiling or a floor, the space it's in) */
	private static void at(ServerLevel lv, Decor.Piece x, Trim t, BlockPos on, Direction side, float yaw, Rooms.Live l) {
		t.s = switch (x.on()) { case WALL, DOOR -> side.getAxis().isVertical() ? null : Decor.wall(lv, x, on, side); case CEILING -> Decor.ceiling(lv, x, on, yaw); default -> Holidays.taken(lv, on, true) ? null : Decor.floor(lv, x, on, yaw); };
		t.key = on.asLong() + "," + side.get3DDataValue() + "," + yaw;
	}
	/** over the way in, well clear of your head */
	private static void hang(ServerLevel lv, Rooms.Live l, Decor.Piece x, Trim t, BlockPos way) {
		List<BlockPos> can = new ArrayList<>(l.scan.stands); BlockPos from = way != null ? way : can.isEmpty() ? null : can.get(can.size() / 2);
		if (from == null) return;
		can.sort(Comparator.comparingDouble(b -> Math.abs(b.distSqr(from) - 1)));
		for (int i = 0; i < can.size() && i < 24 && t.s == null; i++) {
			BlockPos b = can.get(i), c = b;
			while (l.scan.cells.contains(c.above()) && c.getY() - b.getY() < 8) c = c.above();
			if (c.getY() - b.getY() < 2 || !lv.getEntitiesOfClass(Entity.class, new net.minecraft.world.phys.AABB(c).deflate(0.05), e -> e instanceof net.minecraft.world.entity.decoration.HangingEntity || e instanceof Interaction).isEmpty()) continue;
			at(lv, x, t, c, Direction.DOWN, 0, l);
		}
	}
	/** (the owner: "Stockings got hung behind an armor stand") is there anything stood in front of that bit of wall? */
	private static boolean open(ServerLevel lv, BlockPos c, Direction side) {
		var box = new net.minecraft.world.phys.AABB(c).expandTowards(0, -1, 0).expandTowards(side.getStepX() * 0.6, 0, side.getStepZ() * 0.6).inflate(0.25, 0, 0.25);
		for (Entity e : lv.getEntities((Entity) null, box, e -> !e.isRemoved() && !e.isInvisible() && !e.entityTags().contains(Rooms.ANCHOR) && (e instanceof net.minecraft.world.entity.decoration.ArmorStand a && !a.isMarker() || e instanceof net.minecraft.world.entity.vehicle.VehicleEntity || e instanceof net.minecraft.world.entity.decoration.ItemFrame f && f.getDirection().getAxis().isVertical()))) return false;
		BlockPos d = c.below(); var low = lv.getBlockState(d);
		return lv.getBlockState(c.relative(side)).getCollisionShape(lv, c.relative(side)).isEmpty() && (low.getCollisionShape(lv, d).isEmpty() || low.getCollisionShape(lv, d).max(Direction.Axis.Y) <= 1);
	}
	/** at about the height of your eyes, with nothing on that wall and nothing in front of it; near the fire, if there's a fire */
	private static void wall(ServerLevel lv, Rooms.Live l, Decor.Piece x, Trim t) {
		record Bit(BlockPos on, Direction side, double far) {}
		List<BlockPos> fires = new ArrayList<>(); List<Bit> can = new ArrayList<>();
		for (BlockPos c : l.scan.cells) for (Direction d : Direction.values()) { var s = lv.getBlockState(c.relative(d)); if (s.getBlock() instanceof net.minecraft.world.level.block.CampfireBlock || s.getBlock() instanceof net.minecraft.world.level.block.AbstractFurnaceBlock || s.getBlock() instanceof net.minecraft.world.level.block.BaseFireBlock) fires.add(c.relative(d)); }
		for (BlockPos b : l.scan.stands) for (Direction d : Direction.Plane.HORIZONTAL) {
			BlockPos c = b.above(), w = c.relative(d);
			if (!l.scan.cells.contains(c) || l.scan.cells.contains(w) || !lv.getBlockState(w).isCollisionShapeFullBlock(lv, w) || lv.getBlockState(w).hasBlockEntity()) continue;
			boolean door = false; for (Direction q : Direction.Plane.HORIZONTAL) door |= lv.getBlockState(c.relative(q)).getBlock() instanceof DoorBlock;
			if (door) continue;
			double far = fires.stream().mapToDouble(f -> Math.sqrt(f.distSqr(c))).min().orElse((c.hashCode() & 255) / 16.0);
			can.add(new Bit(w, d.getOpposite(), far + (c.hashCode() & 7) * 0.01));
		}
		can.sort(Comparator.comparingDouble(Bit::far));
		for (int i = 0; i < can.size() && i < 60 && t.s == null; i++) {
			Bit b = can.get(i); BlockPos c = b.on.relative(b.side);
			if (Decor.clear(lv, c) && open(lv, c, b.side) && lv.getEntitiesOfClass(Interaction.class, new net.minecraft.world.phys.AABB(c).deflate(0.1), e -> e.entityTags().stream().anyMatch(q -> q.startsWith("bm."))).isEmpty()) at(lv, x, t, b.on, b.side, 0, l);
		}
	}

	// ================================================================ what you do with them
	private static boolean down(Rooms.Live l, String slot, String now) { String id = Holidays.id(l, now); return Holidays.sharing(l).stream().anyMatch(x -> x.h.down.contains(slot + "@" + id) || x.h.down.contains("*@" + id)); }
	/** (the page) are the lot of them down? */
	static boolean allDown(Rooms.Live l) { List<String> all = Holidays.seasons(l); return !all.isEmpty() && all.stream().allMatch(q -> down(l, "*", q)); }
	static void toggle(Rooms.Live l) { boolean up = allDown(l); for (Rooms.Live x : Holidays.sharing(l)) { x.h.down.clear(); if (!up) for (String q : Holidays.seasons(l)) x.h.down.add("*@" + Holidays.id(l, q)); } Rooms.dirty = true; again(l, 0); }
	private static boolean carried(Rooms.Live l, String slot) { for (Carry c : CARRY.values()) if (c.slot.equals(slot) && Holidays.sharing(l).contains(c.l)) return true; return false; }

	static void init() {
		net.blackmarket.companion.body.Present.watch(HIT);
		net.fabricmc.fabric.api.event.player.AttackEntityCallback.EVENT.register((player, level, hand, e, hit) -> {
			if (level.isClientSide() || !(player instanceof ServerPlayer p) || p.isSpectator() || !e.entityTags().contains(HIT)) return InteractionResult.PASS;
			for (var x : SETS.entrySet()) for (Trim t : List.copyOf(x.getValue().all)) if (t.hit == e && may(p, x.getKey())) {
				gone(t); x.getValue().all.remove(t); x.getValue().looked = null;
				if (p.isShiftKeyDown()) { Decor.give(p, Decor.item(t.kind, 1)); x.getValue().again = Life.now + AGAIN; p.sendOverlayMessage(Component.literal("Yours to keep. They'll put up another in a while.").withColor(0x8AE08A)); }
				else { for (Rooms.Live r : Holidays.sharing(x.getKey())) r.h.down.add(t.slot + "@" + Holidays.id(x.getKey(), t.kind.substring(t.kind.indexOf('_') + 1))); Rooms.dirty = true; Life.at(p, "playsound minecraft:block.wool.break neutral @s ~ ~ ~ 0.8 1"); }
				return InteractionResult.SUCCESS;
			}
			return InteractionResult.SUCCESS;
		});
		net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.register((player, level, hand, e, hit) -> {
			if (level.isClientSide() || !(player instanceof ServerPlayer p) || p.isSpectator() || !e.entityTags().contains(HIT) || !(level instanceof ServerLevel lv)) return InteractionResult.PASS;
			if (hand != InteractionHand.MAIN_HAND) return InteractionResult.SUCCESS;
			for (var x : SETS.entrySet()) for (Trim t : List.copyOf(x.getValue().all)) if (t.hit == e) {
				if (p.isSecondaryUseActive()) {
					if (!may(p, x.getKey())) return InteractionResult.SUCCESS;
					CARRY.put(p.getUUID(), new Carry(x.getKey(), t.slot, t.kind, Life.now)); gone(t); x.getValue().all.remove(t);
					p.sendOverlayMessage(Component.literal(where(Decor.ALL.get(t.kind).on()) + " where you'd like it.").withColor(0xFFE08A));
					Life.at(p, "playsound minecraft:block.wool.break neutral @s ~ ~ ~ 0.7 1.3");
				} else if (t.door != null) Decor.open(p, lv, t.door);
				else p.sendOverlayMessage(Component.literal("Sneak + right-click: move it.  Sneak + punch: keep it.  Punch: take it down.").withColor(0xC8B090));
				return InteractionResult.SUCCESS;
			}
			return InteractionResult.SUCCESS;
		});
		net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (level.isClientSide() || !(player instanceof ServerPlayer p) || !(level instanceof ServerLevel lv) || !(CARRY.get(p.getUUID()) instanceof Carry c)) return InteractionResult.PASS;
			if (hand != InteractionHand.MAIN_HAND || Life.now - c.since < 6) return InteractionResult.FAIL;
			String spot = spot(lv, p, c, hit.getBlockPos(), hit.getDirection());
			if (spot == null) { p.sendOverlayMessage(Component.literal("Not there. " + where(Decor.ALL.get(c.kind).on()) + ", in this room, with nothing on it.").withColor(0xC8B090)); return InteractionResult.FAIL; }
			CARRY.remove(p.getUUID());
			for (Rooms.Live x : Holidays.sharing(c.l)) x.h.spots.put(c.slot, spot);
			Rooms.dirty = true; again(c.l, 0);
			Life.at(p, "playsound minecraft:block.wool.place neutral @a[distance=..10] ~ ~ ~ 0.8 1");
			return InteractionResult.FAIL;
		});
	}
	private static boolean may(ServerPlayer p, Rooms.Live l) {
		if (l.r.owner.equals(p.getUUID().toString()) || p.isCreative()) return true;
		p.sendOverlayMessage(Component.literal("That's " + l.r.ownerName + "'s.").withColor(0xC8B090)); return false;
	}
	private static String where(Decor.On on) { return switch (on) { case DOOR -> "Right-click a door, or a wall,"; case WALL -> "Right-click a wall"; case CEILING -> "Right-click the ceiling"; default -> "Right-click the floor"; }; }
	private static String spot(ServerLevel lv, ServerPlayer p, Carry c, BlockPos on, Direction side) {
		if (c.l.scan == null) return null;
		Decor.Piece x = Decor.ALL.get(c.kind); float yaw = p.getYRot() + 180;
		if (x.on() == Decor.On.DOOR && lv.getBlockState(on).getBlock() instanceof DoorBlock) return Decor.upper(lv, on).asLong() + ",d," + (Decor.front(lv, on, p.getEyePosition()) ? 1 : 0);
		BlockPos in = lv.getBlockState(on).getBlock() instanceof net.minecraft.world.level.block.CarpetBlock ? on : on.relative(side);
		if (x.on() != Decor.On.DOOR && !c.l.scan.cells.contains(in)) return null;
		return switch (x.on()) {
			case DOOR, WALL -> Decor.wall(lv, x, on, side) == null ? null : on.asLong() + "," + side.get3DDataValue() + ",0";
			case CEILING -> side != Direction.DOWN || Decor.ceiling(lv, x, in, yaw) == null ? null : in.asLong() + ",0," + yaw;
			default -> Decor.floor(lv, x, in, yaw) == null || Holidays.taken(lv, in, false) ? null : in.asLong() + ",1," + yaw;
		};
	}

	/** (Life, every tick) round with the doors they're on */
	private static final Map<Long, Integer> KISS = new HashMap<>();
	static void run() {
		for (var e : SETS.entrySet()) for (Trim t : e.getValue().all) {
			if (t.d == null || t.d.isRemoved() || !(t.d.level() instanceof ServerLevel lv)) continue;
			if (t.door != null) {
				Decor.Spot s = Decor.door(lv, Decor.ALL.get(t.kind), t.door, t.front);
				if (s == null) { e.getValue().looked = null; gone(t); continue; }
				// (another room's, on the same side of the same door: one's enough)
				if (Life.now % 40 == 0 && SETS.entrySet().stream().anyMatch(o -> o.getKey() != e.getKey() && o.getKey().id.compareTo(e.getKey().id) < 0 && o.getValue().all.stream().anyMatch(q -> t.door.equals(q.door) && q.front == t.front && q.d != null && !q.d.isRemoved() && q.d.level() == lv))) { gone(t); continue; }
				if (!s.at().equals(t.s.at())) { t.s = s; t.d.snapTo(s.at(), s.yaw(), 0); t.hit.setPos(s.box().x, s.box().y, s.box().z); }
			}
			// (under the mistletoe, two of them, or one and you: hearts, and a blush. That's all it is)
			if (t.kind.equals("hang_xmas") && Life.now % 20 == 0 && Life.now >= KISS.getOrDefault(BlockPos.containing(t.s.at()).asLong(), 0)) {
				Vec3 m = t.s.at(); List<net.minecraft.world.entity.LivingEntity> under = lv.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new net.minecraft.world.phys.AABB(m, m).inflate(1.3, 0, 1.3).expandTowards(0, -5, 0), q -> q instanceof ServerPlayer p && !p.isSpectator() || q instanceof net.minecraft.world.entity.TamableAnimal f && Life.STATES.containsKey(f));
				if (under.size() < 2 || under.stream().noneMatch(q -> !(q instanceof ServerPlayer))) continue;
				KISS.put(BlockPos.containing(m).asLong(), Life.now + 900);
				Life.at(t.d, "particle minecraft:heart ~ ~-0.6 ~ 0.35 0.2 0.35 0 4");
				for (var q : under) if (q instanceof net.minecraft.world.entity.TamableAnimal f && Life.STATES.get(f) instanceof Life.S st) Life.face(f, st.r, "blush", 120);
			}
		}
	}
}
