package net.blackmarket.companion.life;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * 3.7p: TIDYING UP. The messy ones leave crumbs and paper about where they've been sat; the neat ones get the broom out, and have a word with whoever it was. Where nobody neat lives, it stays till nobody's looking.
 * What's on the floor is a picture of a thing (Props): there's nothing to pick up. A room's own things are never moved. "ac:tidy". Lines: homelife.txt (ty.*: a neat one's are about sweeping, a messy one's about the mess).
 */
final class Tidy {
	private Tidy() {}

	private static final Set<String> NEAT = Set.of("pistachio", "leo", "keeper", "omega", "vexis", "ava", "lightbringer", "apo", "chef", "demo", "sovereign", "fishy", "capshun", "kw", "emerson", "axiom");
	private static final class Bit {
		Props.Prop p; Vec3 at; String by; String item = ""; int since = Life.now;
		net.minecraft.world.entity.Interaction hit;
		void clear() { if (p != null) p.discard(); if (hit != null && !hit.isRemoved()) hit.discard(); hit = null; }
	}
	private static net.minecraft.world.entity.Interaction hitFor(ServerLevel lv, Vec3 at) {
		var h = net.minecraft.world.entity.EntityTypes.INTERACTION.create(lv, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
		if (h == null) return null;
		h.setPos(at.x, at.y, at.z);
		h.setWidth(0.45f); h.setHeight(0.35f);
		h.addTag("bm.clutter");
		lv.addFreshEntity(h);
		return h;
	}
	private static final List<Bit> BITS = new ArrayList<>();
	private static final java.util.Map<String, Props.Prop> ROOM_BROOM = new java.util.HashMap<>();
	private static final java.util.Map<String, BlockPos> ROOM_BROOM_POS = new java.util.HashMap<>();
	private static final java.util.Map<String, Float> ROOM_BROOM_YAW = new java.util.HashMap<>();
	private static final java.util.Map<String, Rooms.Live> ROOM_BROOM_USER = new java.util.HashMap<>();
	private static final java.util.Map<Rooms.Live, Integer> TRIP_CD = new java.util.WeakHashMap<>();
	/** Canonical key for a physical room so all followers sharing that room share ONE broom. */
	private static String roomKey(Rooms.Live l) {
		if (l == null) return "";
		// Reuse any already-registered broom key whose room cells overlap this follower's room!
		if (l.scan != null && !l.scan.cells.isEmpty()) {
			String prefix = l.r.owner + "|" + l.r.dim + "|";
			for (var e : ROOM_BROOM_POS.entrySet()) {
				if (!e.getKey().startsWith(prefix)) continue;
				BlockPos bp = e.getValue();
				if (bp != null && (l.scan.cells.contains(bp) || l.scan.cells.contains(bp.above()))) return e.getKey();
			}
			long min = Long.MAX_VALUE;
			for (BlockPos c : l.scan.cells) { long v = c.asLong(); if (v < min) min = v; }
			return prefix + min;
		}
		return l.r.owner + "|" + l.r.dim + "|" + l.r.x + "," + l.r.y + "," + l.r.z;
	}
	private static boolean sameRoom(Rooms.Live a, Rooms.Live b) {
		if (a == null || b == null || !a.r.owner.equals(b.r.owner) || !a.r.dim.equals(b.r.dim)) return false;
		if (roomKey(a).equals(roomKey(b))) return true;
		if (a.scan == null || b.scan == null) return false;
		for (BlockPos c : a.scan.cells) if (b.scan.cells.contains(c)) return true;
		return false;
	}
	/** 6.2, the owner: "Gimmie an option to disable brooms in rooms ... From the room directory. For all rooms. Disabling the broom doesn't mean followers wont sweep": out of every one of that player's rooms, or back in them */
	static void brooms(String owner, boolean off) {
		if (off) for (var it = ROOM_BROOM.entrySet().iterator(); it.hasNext(); ) { var e = it.next(); if (!e.getKey().startsWith(owner + "|")) continue; if (e.getValue() != null) e.getValue().discard(); ROOM_BROOM_POS.remove(e.getKey()); it.remove(); }
	}
	static boolean hasBroom(BlockPos b) { return ROOM_BROOM_POS.values().stream().anyMatch(p -> p.equals(b)); }
	/** as many as there can ever be, in all the rooms there are; and how long any of them can lie there, whoever's looking (the owner: "ensure they eventually get cleared even without cleaning, to avoid lag") */
	private static final int MOST = 40, LONGEST = 12000;
	static void stopping() { for (Bit b : BITS) b.clear(); BITS.clear(); for (Props.Prop br : ROOM_BROOM.values()) if (br != null) br.discard(); ROOM_BROOM.clear(); ROOM_BROOM_POS.clear(); ROOM_BROOM_YAW.clear(); ROOM_BROOM_USER.clear(); TRIP_CD.clear(); CHORES.clear(); }

	private static final boolean DEBUG = Boolean.getBoolean("bmcompanion.debug");
	/** Emma could go either way, for the day (the owner: "she may sweep, or she may be messy, she was a spoiled royal after all") */
	static boolean neat(String key) { return NEAT.contains(key) || key.equals("emma") && (Ties.today() * 2654435761L >>> 9 & 1) == 0; }
	private static List<Bit> in(Rooms.Live l) { List<Bit> o = new ArrayList<>(); for (Bit b : BITS) if (b.p.e != null && b.p.e.level() == l.host.level() && l.scan.cells.contains(BlockPos.containing(b.at))) o.add(b); return o; }

	/** (RoomLife.end) it's finished with that, and hasn't cleared up after itself */
	static void drop(ServerLevel lv, Rooms.Live l, Life.S st, String did, boolean asked) {
		if (neat(l.r.key) || l.visiting != null || !asked && (!l.h.moved || !Life.chance(0.5)) || in(l).size() >= 4) return;
		// (crumbs and scraps: a cup, a stick or a boot looked like something thrown out, and left lying)
		String item = did.equals("snack") || did.equals("tea") ? "minecraft:" + Away.FOOD.getOrDefault(l.r.key, "bread") : did.equals("read") || did.equals("prone") ? "minecraft:book" : "minecraft:paper";
		if (item.contains("stew") || item.contains("soup") || item.contains("bottle") || item.contains("bucket") || item.contains("cake")) item = "minecraft:cookie";      // (the owner: "is this a crumb? the bowl right by the slab?")
		while (BITS.size() >= MOST) { Bit old = BITS.remove(0); old.clear(); }
		int n = item.equals("bm:tea_cup") ? 1 : 1 + Rooms.rnd(2);
		for (int i = 0; i < n; i++) {
			double a = Rooms.rnd(360) * Math.PI / 180, d = 0.45 + Rooms.rnd(30) / 100.0;
			Vec3 at = l.host.position().add(Math.cos(a) * d, 0, Math.sin(a) * d); BlockPos b = BlockPos.containing(at.add(0, 0.05, 0));
			if (!l.scan.stands.contains(b)) continue;
			boolean cup = item.startsWith("bm:");
			// 4.1d: Stack nearby books/papers into visible mini-piles followers can trip over
			Vec3 pos = new Vec3(at.x, b.getY() + (cup ? 0.12 : 0.02 + i * 0.01), at.z);
			if (item.equals("minecraft:book") || item.equals("minecraft:paper")) {
				for (Bit existing : BITS) {
					if (existing.p.e != null && existing.p.e.level() == lv && existing.item.equals(item) && existing.at.distanceToSqr(pos) < 1.2 * 1.2) {
						pos = new Vec3(existing.at.x + (Rooms.rnd(10) - 5) * 0.01, existing.at.y + 0.045, existing.at.z + (Rooms.rnd(10) - 5) * 0.01);
						break;
					}
				}
			}
			Bit x = new Bit(); x.by = l.r.key; x.item = item; x.at = pos;
			x.p = Seat.prop(lv, x.at, Rooms.rnd(360), Props.stack(item));
			if (x.p == null) continue;
			x.p.landed = true; Seat.turn(x.p.e, cup ? new Quaternionf() : new Quaternionf().rotateX((float) Math.PI / 2), cup ? 0.26f : 0.17f, 0);
			x.hit = hitFor(lv, x.at);
			BITS.add(x);
		}
		if (DEBUG) net.blackmarket.companion.BMCompanion.LOG.info("TIDY {} drops {} x{}: {} in here, {} in all", l.r.key, item, n, in(l).size(), BITS.size());
		if (lv.getNearestPlayer(l.host, 14) instanceof ServerPlayer p && (asked || Habits.may(l, "ty.do"))) { if (RoomLife.say(l, p, true, "ty.do", asked ? 1 : 0.6)) Habits.did(l, "ty.do"); }
	}

	/** (Manners) how bad is it? What's on the floor, and anybody's socks */
	static int mess(Rooms.Live l) {
		int n = in(l).size();
		if (Barefoot.dropped(l.host) != null) n += 2;   // [feet]
		return n;
	}
	static void cleared(Rooms.Live l) {
		if (l.host == null || l.scan == null) return;
		for (Bit b : in(l)) { Life.at(b.p.e, "particle minecraft:poof ~ ~0.1 ~ 0.1 0.05 0.1 0.01 4"); b.clear(); BITS.remove(b); }
		Footwear.soon(l);   // [feet]
	}
	/** (Nights) what a pillow fight leaves behind */
	static void feathers(ServerLevel lv, Rooms.Live l, Vec3 mid) {
		for (int i = 0; i < 6; i++) {
			double a = Rooms.rnd(360) * Math.PI / 180, d = 0.4 + Rooms.rnd(160) / 100.0; Vec3 at = mid.add(Math.cos(a) * d, 0, Math.sin(a) * d); BlockPos b = BlockPos.containing(at.add(0, 0.05, 0));
			if (l.scan == null || !l.scan.stands.contains(b)) continue;
			Bit x = new Bit(); x.by = l.r.key; x.item = "minecraft:feather"; x.at = new Vec3(at.x, b.getY() + 0.02 + i * 0.004, at.z); x.p = Seat.prop(lv, x.at, Rooms.rnd(360), Props.stack("minecraft:feather"));
			if (x.p == null) continue;
			x.p.landed = true; Seat.turn(x.p.e, new Quaternionf().rotateX((float) Math.PI / 2), 0.26f, 0);
			x.hit = hitFor(lv, x.at);
			BITS.add(x);
		}
	}
	private static final class Chore {
		String mode = "sweep";
		Vec3 cleanStand, aim;
		BlockPos broomSpot;
		int phase;      // 0 = walk to broom, 1 = walk to cleaning spot, 2 = sweeping/dusting/wiping, 3 = walk broom back to spot
		int step, workEnd, pauseUntil;
	}
	private static final java.util.Map<Rooms.Live, Chore> CHORES = new java.util.WeakHashMap<>();
	static void stopped(Rooms.Live l) {
		CHORES.remove(l);
		String rk = roomKey(l);
		if (ROOM_BROOM_USER.get(rk) == l) ROOM_BROOM_USER.remove(rk);
	}

	/** (RoomLife.choose) physically walk to broom (for sweep), walk to mess/spot/furniture/window, clean, then walk broom back! */
	static boolean go(ServerLevel lv, Rooms.Live l, Life.S st, boolean asked) { return go(lv, l, st, asked ? "any" : null); }
	static boolean go(ServerLevel lv, Rooms.Live l, Life.S st, String want) {
		boolean asked = want != null;
		if (RoomLife.petLike(l.r.key) || (!asked && !neat(l.r.key)) || l.scan.stands.isEmpty() || (!asked && Arms.armedAtHome(l))) return false;
		String rk = roomKey(l);
		Rooms.Live broomHolder = ROOM_BROOM_USER.get(rk);
		boolean broomBusy = broomHolder != null && broomHolder != l && Rooms.LIVE.get(broomHolder.id) == broomHolder && broomHolder.host != null && broomHolder.task.equals("ac:tidy");
		if (broomHolder != null && !broomBusy && broomHolder != l) ROOM_BROOM_USER.remove(rk);
		List<Bit> m = in(l);
		if (!asked && (m.isEmpty() ? !Habits.may(l, "ac:tidy") || !Life.chance(0.10) : !Life.chance(0.5))) return false;
		Chore ch = new Chore();
		BlockPos bp = broomSpot(lv, l);
		if (!broomBusy && !m.isEmpty() && (!asked || want.equals("any") || want.equals("sweep"))) {
			Bit b = m.get(0); BlockPos best = l.scan.stands.get(0); double bd = 1e9;
			for (BlockPos s : l.scan.stands) { double d = Math.abs(Vec3.atBottomCenterOf(s).distanceTo(b.at) - 0.9); if (d < bd) { bd = d; best = s; } }
			l.at = null; ch.mode = "sweep"; ch.cleanStand = Vec3.atBottomCenterOf(best); ch.aim = b.at; ch.broomSpot = bp;
		} else {
			List<String> chores = new ArrayList<>();
			if (!broomBusy && (!asked || want.equals("any") || want.equals("sweep"))) chores.add("sweep");
			Spot dustSpot = (!asked || want.equals("any") || want.equals("dust")) ? dustable(lv, l) : null;
			if (dustSpot != null) chores.add("dust");
			Spot winSpot = (!asked || want.equals("any") || want.equals("window")) ? cleanableWindow(lv, l) : null;
			if (winSpot != null) chores.add("window");
			if (chores.isEmpty()) return false;
			String pick = chores.get(Rooms.rnd(chores.size()));
			ch.mode = pick;
			if (pick.equals("dust") && dustSpot != null) { l.at = dustSpot.block; ch.cleanStand = dustSpot.stand; ch.aim = Vec3.atCenterOf(dustSpot.block); }
			else if (pick.equals("window") && winSpot != null) { l.at = winSpot.block; ch.cleanStand = winSpot.stand; ch.aim = Vec3.atCenterOf(winSpot.block); }
			else {
				l.at = null; ch.broomSpot = bp;
				// Pick a real open floor spot away from the parked broom so the follower physically walks to sweep it
				List<BlockPos> far = new ArrayList<>();
				for (BlockPos s : l.scan.stands) if (bp == null || s.distSqr(bp) >= 4) far.add(s);
				BlockPos target = !far.isEmpty() ? far.get(Rooms.rnd(far.size())) : l.scan.stands.get(Rooms.rnd(l.scan.stands.size()));
				ch.cleanStand = Vec3.atBottomCenterOf(target);
				ch.aim = ch.cleanStand;
			}
		}
		MODE.put(l, ch.mode);
		if (ch.aim != null) AIM.put(l, ch.aim); else AIM.remove(l);
		boolean grabBroom = !Rooms.noBroom(l.r.owner) && ch.mode.equals("sweep") && ch.broomSpot != null && l.scan.cells.contains(ch.broomSpot);
		ch.phase = grabBroom ? 0 : 1;
		CHORES.put(l, ch);
		Vec3 firstDest = grabBroom ? RoomLife.beside(l, ch.broomSpot) : ch.cleanStand;
		return RoomLife.tidy(l, st, firstDest);
	}
	private record Spot(BlockPos block, Vec3 stand) {}
	private static final java.util.Map<Rooms.Live, Vec3> AIM = new java.util.WeakHashMap<>();
	private static final java.util.Map<Rooms.Live, String> MODE = new java.util.WeakHashMap<>();

	/** Resolve this shared room's single persisted broom spot without ever overwriting a valid player-placed spot. */
	private static BlockPos broomSpot(ServerLevel lv, Rooms.Live l) {
		String rk = roomKey(l);
		BlockPos spot = ROOM_BROOM_POS.get(rk);
		if (spot == null) {
			if (l.h != null && l.h.broomPos != Long.MIN_VALUE) spot = BlockPos.of(l.h.broomPos);
			else for (Rooms.Live o : Rooms.LIVE.values()) {
				if (sameRoom(l, o) && o.h != null && o.h.broomPos != Long.MIN_VALUE) { spot = BlockPos.of(o.h.broomPos); break; }
			}
			if (spot != null) ROOM_BROOM_POS.put(rk, spot);
		}
		if (spot != null && l.scan != null && l.scan.cells.contains(spot) && !Double.isNaN(Holidays.floor(lv, spot)) && !Holidays.taken(lv, spot, false, true)) return spot;
		return null;
	}
	private static void saveBroomSpot(Rooms.Live l, BlockPos spot, float yaw) {
		String rk = roomKey(l);
		ROOM_BROOM_POS.put(rk, spot.immutable());
		ROOM_BROOM_YAW.put(rk, yaw);
		for (Rooms.Live o : Rooms.LIVE.values()) {
			if (sameRoom(l, o) && o.h != null) { o.h.broomPos = spot.asLong(); o.h.broomYaw = yaw; }
		}
		Rooms.dirty = true;
	}
	private static void parkBroom(ServerLevel lv, Rooms.Live l, BlockPos spot) {
		if (spot == null) return;
		if (Rooms.noBroom(l.r.owner)) { Props.Prop had = ROOM_BROOM.remove(roomKey(l)); if (had != null) had.discard(); ROOM_BROOM_POS.remove(roomKey(l)); return; }          // (6.2)
		double fl = Holidays.floor(lv, spot);
		if (Double.isNaN(fl)) return;
		String rk = roomKey(l);
		Props.Prop old = ROOM_BROOM.remove(rk); if (old != null) old.discard();
		// Also sweep any stray duplicate brooms already sitting inside this room's cells!
		if (l.scan != null && !l.scan.cells.isEmpty()) {
			String prefix = l.r.owner + "|" + l.r.dim + "|";
			for (var it = ROOM_BROOM.entrySet().iterator(); it.hasNext(); ) {
				var e = it.next();
				if (!e.getKey().startsWith(prefix) || e.getKey().equals(rk)) continue;
				BlockPos op = ROOM_BROOM_POS.get(e.getKey());
				if (op != null && (l.scan.cells.contains(op) || l.scan.cells.contains(op.above()))) {
					if (e.getValue() != null) e.getValue().discard();
					it.remove();
				}
			}
		}
		// 4.2d: If parked next to a sturdy wall, lean the broom naturally back against that wall (~14°) instead of standing rigidly upright!
		net.minecraft.core.Direction wallDir = null;
		for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
			BlockPos wb = spot.relative(d);
			if (lv.getBlockState(wb).isFaceSturdy(lv, wb, d.getOpposite())) { wallDir = d; break; }
		}
		float savedYaw = ROOM_BROOM_YAW.getOrDefault(rk, l.h != null ? l.h.broomYaw : 0f);
		float yaw = wallDir != null ? wallDir.getOpposite().toYRot() : (savedYaw != 0f ? savedYaw : (spot.hashCode() & 3) * 90f);
		double ox = wallDir != null ? wallDir.getStepX() * 0.27 : 0.0;
		double oz = wallDir != null ? wallDir.getStepZ() * 0.27 : 0.0;
		Vec3 at = new Vec3(spot.getX() + 0.5 + ox, fl + 0.5, spot.getZ() + 0.5 + oz);
		Props.Prop br = Seat.prop(lv, at, yaw, Props.stack("bm:home_broom"));
		if (br != null) {
			br.landed = true;
			if (wallDir != null) {
				Seat.turn(br.e, new Quaternionf().rotateX((float) -Math.toRadians(14.0)), 1.0f, 0);
			}
			ROOM_BROOM.put(rk, br);
		}
		ROOM_BROOM_POS.put(rk, spot.immutable());
	}
	/** 4.2d: Hold the room broom cleanly in the follower's hand (bone-glued so it never clips into Wraithfire Emma's back/waist!). */
	private static void holdBroom(ServerLevel lv, Rooms.Live l, int ticks) {
		if (l.prop != null && !l.prop.done) { l.prop.discard(); l.prop = null; }
		if (l.host != null && Life.STATES.get(l.host) instanceof Life.S st) {
			Props.Prop glued = Barefoot.glueHandWorld(st, lv, false, Props.stack("bm:home_broom"), 0.85f, 18f, 0f, 0.03f, ticks);
			if (glued != null) { l.prop = glued; return; }
		}
		RoomLife.hold(l, "bm:home_broom", ticks, "", false);
	}

	/** 4.1g: Multi-phase physical tidy loop (0: grab broom -> 1: walk to cleaning spot -> 2: clean -> 3: walk broom back & park). */
	static boolean doing(ServerLevel lv, Rooms.Live l, Life.S st, ServerPlayer near, boolean close) {
		Chore ch = CHORES.get(l);
		if (ch == null || l.host == null || l.host.hurtTime > 0) { Rooms.stop(l); return true; }
		var f = l.host;
		if (Life.now < ch.pauseUntil) return true;
		switch (ch.phase) {
			case 0 -> { // Walk physically to parked broom spot & pick it up
				Vec3 dest = RoomLife.beside(l, ch.broomSpot);
				boolean nearSpot = ch.broomSpot.distToCenterSqr(f.position()) < 2.2 * 2.2;
				if (!st.arrived && !nearSpot && Life.now < l.taskUntil) {
					if (st.moveTo == null) Life.go(st, dest, 0.45, 0.68);
					return true;
				}
				st.moveTo = null; f.getNavigation().stop();
				f.getLookControl().setLookAt(Vec3.atCenterOf(ch.broomSpot));
				Props.Prop parked = ROOM_BROOM.remove(roomKey(l));
				if (parked != null) parked.discard();
				ROOM_BROOM_USER.put(roomKey(l), l);
				Life.gesture(f, "bow", 18, -1);
				Life.at(f, "playsound minecraft:block.wood.hit neutral @a[distance=..10] ~ ~ ~ 0.5 1.3");
				holdBroom(lv, l, 400);
				ch.phase = 1;
				ch.pauseUntil = Life.now + 16;
				l.taskUntil = Life.now + 240;
				Life.go(st, ch.cleanStand, 0.45, 0.68);
				return true;
			}
			case 1 -> { // Walk physically to the cleaning spot (carrying broom if sweeping)
				boolean nearClean = ch.cleanStand != null && f.position().distanceToSqr(ch.cleanStand) < 1.35 * 1.35;
				if (!st.arrived && !nearClean && Life.now < l.taskUntil) {
					if (st.moveTo == null && ch.cleanStand != null) Life.go(st, ch.cleanStand, 0.45, 0.68);
					return true;
				}
				st.moveTo = null; f.getNavigation().stop();
				if (l.prop != null && !l.prop.done) { l.prop.discard(); l.prop = null; }
				int dur = begin(l, st, near, close);
				if (dur <= 0) { Rooms.stop(l); return true; }
				ch.phase = 2; ch.step = 0; ch.workEnd = Life.now + dur; l.acUntil = ch.workEnd;
				return true;
			}
			case 2 -> { // Perform the sweeping / dusting / window cleaning chore
				if (Life.now < ch.workEnd) {
					ch.step++;
					during(l, st, ch.step);
					return true;
				}
				Care.end(st);
				Life.gesture(f, "stop", 0, -1);
				if (ch.mode.equals("sweep") && ch.broomSpot != null && l.scan != null && l.scan.cells.contains(ch.broomSpot)) {
					// Physically carry the broom back to its exact saved spot!
					holdBroom(lv, l, 260);
					ch.phase = 3;
					l.taskUntil = Life.now + 240;
					Life.go(st, RoomLife.beside(l, ch.broomSpot), 0.45, 0.68);
					return true;
				}
				done(lv, l, st);
				Rooms.stop(l);
				return true;
			}
			default -> { // Phase 3: Walk physically back to the broom's exact spot and set it down
				Vec3 dest = RoomLife.beside(l, ch.broomSpot);
				boolean nearSpot = ch.broomSpot.distToCenterSqr(f.position()) < 2.2 * 2.2;
				if (!st.arrived && !nearSpot && Life.now < l.taskUntil) {
					if (st.moveTo == null) Life.go(st, dest, 0.45, 0.68);
					return true;
				}
				st.moveTo = null; f.getNavigation().stop();
				f.getLookControl().setLookAt(Vec3.atCenterOf(ch.broomSpot));
				if (l.prop != null && !l.prop.done) { l.prop.discard(); l.prop = null; }
				Life.gesture(f, "bow", 18, -1);
				Life.at(f, "playsound minecraft:block.wood.place neutral @a[distance=..10] ~ ~ ~ 0.6 1.2");
				ROOM_BROOM_USER.remove(roomKey(l));
				parkBroom(lv, l, ch.broomSpot);
				done(lv, l, st);
				Rooms.stop(l);
				return true;
			}
		}
	}

	private static Spot dustable(ServerLevel lv, Rooms.Live l) {
		List<Spot> spots = new ArrayList<>();
		for (BlockPos c : l.scan.stands) for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) for (int dy = 0; dy <= 1; dy++) {
			BlockPos b = c.relative(d).above(dy);
			var s = lv.getBlockState(b);
			String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
			boolean ok = id.contains("shelf") || id.contains("chest") || id.equals("barrel") || id.equals("crafting_table") || id.equals("lectern") || id.equals("jukebox") || id.equals("loom") || id.equals("enchanting_table") || id.startsWith("potted_") || id.equals("flower_pot") || id.equals("cartography_table");
			if (ok) spots.add(new Spot(b.immutable(), Vec3.atBottomCenterOf(c)));
		}
		return spots.isEmpty() ? null : spots.get(Rooms.rnd(spots.size()));
	}
	private static Spot cleanableWindow(ServerLevel lv, Rooms.Live l) {
		List<Outlook.Pane> panes = Outlook.panes(lv, l);
		if (!panes.isEmpty()) { Outlook.Pane p = panes.get(Rooms.rnd(panes.size())); return new Spot(p.glass(), p.stand()); }
		List<Spot> spots = new ArrayList<>();
		for (BlockPos c : l.scan.stands) for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) for (int dy = 0; dy <= 1; dy++) {
			BlockPos b = c.relative(d).above(dy);
			String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(lv.getBlockState(b).getBlock()).getPath();
			if (id.endsWith("glass") || id.endsWith("glass_pane")) spots.add(new Spot(b.immutable(), Vec3.atBottomCenterOf(c)));
		}
		return spots.isEmpty() ? null : spots.get(Rooms.rnd(spots.size()));
	}

	/** (RoomLife.begin "tidy") */
	static int begin(Rooms.Live l, Life.S st, ServerPlayer near, boolean close) {
		String mode = MODE.getOrDefault(l, "sweep");
		Vec3 aim = AIM.get(l); float yaw = aim != null && aim.distanceTo(l.host.position()) > 0.2 ? Care.toward(l.host.position(), aim) : Care.facing(st);
		if (mode.equals("dust")) {
			if (!Care.holds(st, "wipe", "minecraft:feather", yaw, 184)) { Life.hold(st, yaw, 180); Life.gesture(l.host, "scribble", 60, -1); }
			if (close && Habits.may(l, "ty.do") && RoomLife.say(l, near, true, "ty.do", 0.65)) Habits.did(l, "ty.do");
			return 180;
		}
		if (mode.equals("window")) {
			if (!Care.holds(st, "wipe", "minecraft:white_wool", yaw, 184)) { Life.hold(st, yaw, 180); Life.gesture(l.host, "scribble", 60, -1); }
			if (close && Habits.may(l, "ty.do") && RoomLife.say(l, near, true, "ty.do", 0.65)) Habits.did(l, "ty.do");
			return 180;
		}
		if (!Care.holds(st, "sweep", "bm:home_broom", yaw, 204)) {
			Life.hold(st, yaw, 200);
			if (l.host.level() instanceof ServerLevel lv) holdBroom(lv, l, 204);
			Life.gesture(l.host, "scribble", 60, -1);
		}
		Props.Prop parked = ROOM_BROOM.remove(roomKey(l));
		if (parked != null) parked.discard();
		ROOM_BROOM_USER.put(roomKey(l), l);
		if (close && Habits.may(l, "ty.do") && RoomLife.say(l, near, true, "ty.do", 0.8)) Habits.did(l, "ty.do");
		return 200;
	}
	static void during(Rooms.Live l, Life.S st, int k) {
		String mode = MODE.getOrDefault(l, "sweep");
		Vec3 aim = AIM.get(l);
		if (mode.equals("dust")) {
			if (k % 2 == 1) {
				Life.at(l.host, "playsound minecraft:item.brush.brushing.generic neutral @a[distance=..10] ~ ~ ~ 0.28 1.45");
				if (aim != null) Life.at(l.host, String.format(java.util.Locale.ROOT, "particle minecraft:dust{color:[0.84,0.80,0.74],scale:0.6} %.2f %.2f %.2f 0.25 0.18 0.25 0 5", aim.x, aim.y + 0.1, aim.z));
				else Life.at(l.host, "execute rotated as @s positioned ^ ^1.0 ^0.65 run particle minecraft:dust{color:[0.84,0.80,0.74],scale:0.6} ~ ~ ~ 0.22 0.16 0.22 0 5");
			}
			if (!Care.on(st) && k % 3 == 0) Life.gesture(l.host, "scribble", 60, -1);
			return;
		}
		if (mode.equals("window")) {
			if (k % 2 == 1) {
				Life.at(l.host, "playsound minecraft:entity.generic.splash neutral @a[distance=..10] ~ ~ ~ 0.12 1.85");
				if (aim != null) {
					Life.at(l.host, String.format(java.util.Locale.ROOT, "particle minecraft:bubble_pop %.2f %.2f %.2f 0.22 0.22 0.22 0.01 3", aim.x, aim.y, aim.z));
					if (k >= 5) Life.at(l.host, String.format(java.util.Locale.ROOT, "particle minecraft:wax_off %.2f %.2f %.2f 0.22 0.22 0.22 0 3", aim.x, aim.y, aim.z));
				}
			}
			if (!Care.on(st) && k % 3 == 0) Life.gesture(l.host, "scribble", 60, -1);
			return;
		}
		if (k % 2 == 1) {
			Life.at(l.host, "playsound minecraft:item.brush.brushing.sand neutral @a[distance=..10] ~ ~ ~ 0.3 1.3");
			Life.at(l.host, "execute rotated as @s positioned ^ ^0.08 ^0.75 run particle minecraft:dust{color:[0.72,0.68,0.6],scale:0.7} ~ ~ ~ 0.25 0.03 0.25 0 5");
		}
		if (!Care.on(st) && k % 3 == 0) Life.gesture(l.host, "scribble", 60, -1);
		if (DEBUG && k == 5) for (Bit b : in(l)) net.blackmarket.companion.BMCompanion.LOG.info("TIDY {}: one of {}'s, {} off", l.r.key, b.by, b.at.distanceTo(l.host.position()));
		if (k == 5) for (Bit b : in(l)) if (b.at.distanceTo(l.host.position()) < 2.1) {
			Life.at(b.p.e, "particle minecraft:poof ~ ~0.1 ~ 0.1 0.05 0.1 0.01 4"); Life.at(b.p.e, "playsound minecraft:block.composter.fill neutral @a[distance=..10] ~ ~ ~ 0.5 1.4");
			b.clear(); BITS.remove(b); BY.put(l, b.by);
		}
	}
	private static final java.util.Map<Rooms.Live, String> BY = new java.util.WeakHashMap<>();

	private static final java.util.Map<UUID, String> BROOM_CARRY = new java.util.HashMap<>();
	private static final java.util.Map<UUID, Rooms.Live> BROOM_CARRY_LIVE = new java.util.HashMap<>();
	/** Sneak + right-click a room broom to pick it up; right-click any clear floor block in the room to move it there. */
	static void initClick() {
		net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (level.isClientSide() || hand != net.minecraft.world.InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || p.isSpectator() || !(level instanceof ServerLevel lv)) return net.minecraft.world.InteractionResult.PASS;
			Rooms.Live carry = BROOM_CARRY_LIVE.get(p.getUUID());
			if (carry != null && carry.scan != null) {
				BlockPos to = hit.getBlockPos().relative(hit.getDirection());
				if (carry.scan.cells.contains(to) && !Double.isNaN(Holidays.floor(lv, to)) && !Holidays.taken(lv, to, false, true)) {
					saveBroomSpot(carry, to, p.getYRot() + 180f);
					parkBroom(lv, carry, to);
					BROOM_CARRY.remove(p.getUUID());
					BROOM_CARRY_LIVE.remove(p.getUUID());
					Life.at(p, "playsound minecraft:block.wood.place neutral @a[distance=..10] ~ ~ ~ 0.6 1.2");
					p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("Broom moved.").withColor(0x8AE08A));
					return net.minecraft.world.InteractionResult.SUCCESS;
				}
				return net.minecraft.world.InteractionResult.PASS;
			}
			if (p.isShiftKeyDown()) {
				BlockPos hitPos = hit.getBlockPos().relative(hit.getDirection());
				for (var e : ROOM_BROOM_POS.entrySet()) {
					String rk = e.getKey(); BlockPos bp = e.getValue();
					if (bp.equals(hitPos) || bp.equals(hit.getBlockPos())) {
						Rooms.Live ownerLive = null;
						for (Rooms.Live x : Rooms.LIVE.values()) if (roomKey(x).equals(rk) && x.r.owner.equals(p.getUUID().toString())) { ownerLive = x; break; }
						if (ownerLive == null) continue;
						BROOM_CARRY.put(p.getUUID(), rk);
						BROOM_CARRY_LIVE.put(p.getUUID(), ownerLive);
						Props.Prop old = ROOM_BROOM.remove(rk); if (old != null) old.discard();
						p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("Right-click a clear floor spot in the room to move the broom.").withColor(0xFFE08A));
						Life.at(p, "playsound minecraft:block.wood.hit neutral @a[distance=..10] ~ ~ ~ 0.5 1.3");
						return net.minecraft.world.InteractionResult.SUCCESS;
					}
				}
			}
			return net.minecraft.world.InteractionResult.PASS;
		});
		// 4.1d: Right-click floor clutter to clean crumbs/feathers/paper instantly (+Bond) or pick up books/cups to return to the follower (+Bond)
		net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
			if (level.isClientSide() || hand != net.minecraft.world.InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || p.isSpectator() || !(level instanceof ServerLevel lv)) return net.minecraft.world.InteractionResult.PASS;
			var held = p.getMainHandItem();
			var cd = held.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
			if (cd != null && cd.copyTag().contains("bmclutter")) {
				String key = cd.copyTag().getStringOr("bmclutter", "");
				for (Rooms.Live l : Rooms.LIVE.values()) {
					if (l.host == null || !l.r.key.equals(key) || l.host.level() != lv) continue;
					boolean hitIt = l.host == target || target.getVehicle() == l.host || (target instanceof net.minecraft.world.entity.Interaction && target.distanceToSqr(l.host) < 2.6 * 2.6);
					if (!hitIt) continue;
					if (!p.getAbilities().instabuild) held.shrink(1);
					Bonds.gain(p.getUUID(), key, 4);
					if (Life.STATES.get(l.host) instanceof Life.S st) Hearts.feel(st, 4);
					Life.gesture(l.host, "nod", 24, p.getId());
					Life.particles(l.host, "minecraft:heart", 4);
					Life.at(l.host, "playsound minecraft:entity.experience_orb.pickup neutral @a[distance=..10] ~ ~ ~ 0.45 1.35");
					p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("Returned to " + l.info().name() + " (+Bond)").withColor(0x8AE08A));
					return net.minecraft.world.InteractionResult.SUCCESS;
				}
				return net.minecraft.world.InteractionResult.PASS;
			}
			if (target instanceof net.minecraft.world.entity.Interaction && target.entityTags().contains("bm.clutter")) {
				for (Bit b : List.copyOf(BITS)) {
					if (b.hit != target) continue;
					boolean returnable = b.item.equals("minecraft:book") || b.item.equals("bm:tea_cup");
					String whoName = Rooms.info(b.by) != null ? Rooms.info(b.by).name() : b.by;
					if (returnable) {
						var it = Props.stack(b.item);
						String label = b.item.equals("minecraft:book") ? whoName + "'s Book" : whoName + "'s Tea Cup";
						it.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal(label).withColor(0xFFE08A));
						var t = new net.minecraft.nbt.CompoundTag(); t.putString("bmclutter", b.by);
						it.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(t));
						Decor.give(p, it);
						Life.at(p, "playsound minecraft:entity.item.pickup neutral @a[distance=..10] ~ ~ ~ 0.6 1.2");
						p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("Picked up " + label + " — hand it back to them!").withColor(0xFFE08A));
					} else {
						Bonds.gain(p.getUUID(), b.by, 2);
						Life.at(b.p.e, "particle minecraft:poof ~ ~0.1 ~ 0.12 0.05 0.12 0.01 4");
						Life.at(p, "playsound minecraft:block.amethyst_block.chime neutral @a[distance=..10] ~ ~ ~ 0.35 1.6");
						p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("Tidied up " + whoName + "'s floor (+Bond)").withColor(0x8AE08A));
					}
					b.clear(); BITS.remove(b);
					return net.minecraft.world.InteractionResult.SUCCESS;
				}
			}
			return net.minecraft.world.InteractionResult.PASS;
		});
	}

	/** (RoomLife.end) that's that; and now a word with whoever it was */
	static void done(ServerLevel lv, Rooms.Live l, Life.S st) {
		String mode = MODE.remove(l);
		Vec3 aim = AIM.remove(l);
		Life.particles(l.host, "minecraft:happy_villager", 3);
		if ("window".equals(mode) && aim != null) {
			Life.at(l.host, String.format(java.util.Locale.ROOT, "particle minecraft:wax_off %.2f %.2f %.2f 0.25 0.25 0.25 0 6", aim.x, aim.y, aim.z));
			Life.at(l.host, "playsound minecraft:block.amethyst_block.chime neutral @a[distance=..10] ~ ~ ~ 0.25 1.8");
		}
		String by = BY.remove(l);
		if (DEBUG) net.blackmarket.companion.BMCompanion.LOG.info("TIDY {} done, whose: {}, left: {}", l.r.key, by, in(l).size());
		if (by == null || by.equals(l.r.key)) { if (!in(l).isEmpty()) l.nextAct = Life.now + 30; return; }
		find(lv, l, st, by, 45);
	}
	/** (they may be at something, or somebody may be talking: it bides its time) */
	private static void find(ServerLevel lv, Rooms.Live l, Life.S st, String by, int tries) {
		Duo.later(tries == 45 ? 30 : 60, () -> {
			if (l.host == null || Life.STATES.get(l.host) != st || l.scan == null) return;
			for (Rooms.Live o : Rooms.LIVE.values()) if (o != l && o.host != null && o.r.key.equals(by) && o.r.owner.equals(l.r.owner) && o.host.distanceTo(l.host) < 14 && l.scan.cells.contains(o.host.blockPosition())) {
				l.nextAct = Math.max(l.nextAct, Life.now + 80); o.nextAct = Math.max(o.nextAct, Life.now + 80);      // (they finish what they're at, and start nothing else till it's been said)
				ServerPlayer p = lv.getServer().getPlayerList().getPlayer(UUID.fromString(l.r.owner));
				if ((p == null || Chatter.quiet(p)) && (word(lv, l, o) || tries < 43 && across(p, l, o))) return;
				break;
			}
			if (DEBUG) net.blackmarket.companion.BMCompanion.LOG.info("TIDY {} waits for a word with {}, {}", l.r.key, by, tries);
			if (tries > 0) find(lv, l, st, by, tries - 1);
		});
	}
	/** (over whatever they're both at: nobody puts their book down for it) */
	private static boolean across(ServerPlayer p, Rooms.Live l, Rooms.Live o) {
		if (p == null || p.level() != l.host.level() || p.distanceTo(l.host) > 14 || !Habits.may(l, "ty.say") || !(Life.STATES.get(l.host) instanceof Life.S a) || !(Life.STATES.get(o.host) instanceof Life.S b) || a.lying != 0 || b.lying != 0) return false;
		if (!Words.say(p, l.host, Ties.word(l.r.key, "ty.say", o.r.key), Chatter.Kind.PACK, "", "")) return false;
		Habits.did(l, "ty.say"); a.lookId = o.host.getId(); b.lookId = l.host.getId(); a.lookUntil = b.lookUntil = Life.now + 160;
		Words.say(p, o.host, Ties.word(o.r.key, "ty.say", l.r.key), Chatter.Kind.PACK, "", "");               // (it waits its turn)
		return true;
	}
	static boolean word(ServerLevel lv, Rooms.Live l, Rooms.Live o) {
		if (!Habits.may(l, "ty.say") || !(Life.STATES.get(l.host) instanceof Life.S a) || !(Life.STATES.get(o.host) instanceof Life.S b)) return false;
		ServerPlayer p = lv.getServer().getPlayerList().getPlayer(UUID.fromString(l.r.owner));
		if (!Duo.start(p, a, b, Ties.word(l.r.key, "ty.say", o.r.key), Ties.word(o.r.key, "ty.say", l.r.key), "", "shake", null)) return false;
		Habits.did(l, "ty.say");
		return true;
	}

	/** (Town, each second) expire old mess, park room brooms, and let followers occasionally trip over floor clutter */
	static void tick() {
		// 4.1d/4.2f: Park ONE visible shared broom per non-pet room (persisted in Rooms.Home.broomPos across all roommates)
		if (Life.now % 100 < 20) {
			java.util.Set<String> seenRooms = new java.util.HashSet<>();
			for (Rooms.Live l : Rooms.LIVE.values()) {
				if (l.host == null || l.scan == null || RoomLife.petLike(l.r.key) || !(l.host.level() instanceof ServerLevel lv)) continue;
				String rk = roomKey(l);
				if (!seenRooms.add(rk) || BROOM_CARRY.containsValue(rk)) continue;
				Rooms.Live holder = ROOM_BROOM_USER.get(rk);
				if (holder != null && Rooms.LIVE.get(holder.id) == holder && CHORES.get(holder) instanceof Chore ch && "sweep".equals(ch.mode) && ch.phase >= 1) continue;
				ROOM_BROOM_USER.remove(rk);
				Props.Prop had = ROOM_BROOM.get(rk);
				if (had != null && had.e != null && !had.e.isRemoved()) continue;
				BlockPos spot = broomSpot(lv, l);
				if (spot == null) {
					spot = Holidays.corner(lv, l);
					if (spot == null) continue;
					saveBroomSpot(l, spot, (spot.hashCode() & 3) * 90f);
				}
				parkBroom(lv, l, spot);
			}
		}
		if (BITS.isEmpty()) return;
		// Occasional trip over floor clutter (books/paper/crumbs), protected against gliding
		if (Life.now % 20 == 0) {
			for (Rooms.Live l : Rooms.LIVE.values()) {
				if (l.host == null || RoomLife.petLike(l.r.key) || !(Life.STATES.get(l.host) instanceof Life.S st)) continue;
				if (st.lying != 0 || Trance.active(l.host) || Barefoot.posed(l.host) || FootSpa.active(l.host) || Life.rooted(st)) continue;
				if (Life.now < TRIP_CD.getOrDefault(l, 0)) continue;
				for (Bit b : BITS) {
					if (b.p.e == null || b.p.e.level() != l.host.level() || b.at.distanceToSqr(l.host.position()) > 0.75 * 0.75) continue;
					if (!Life.chance(0.18)) continue;
					TRIP_CD.put(l, Life.now + 600);
					st.moveTo = null; l.host.getNavigation().stop(); l.host.setDeltaMovement(Vec3.ZERO);
					Life.gesture(l.host, "hop", 16, -1);
					Life.at(l.host, "particle minecraft:poof ~ ~0.1 ~ 0.15 0.05 0.15 0.01 4");
					if (l.host.level() instanceof ServerLevel lv && lv.getNearestPlayer(l.host, 12) instanceof ServerPlayer p && Chatter.quiet(p)) {
						Words.say(p, l.host, "Whoa—! Watch where you leave stuff!", Chatter.Kind.REACT, "surprised", "");
					}
					break;
				}
			}
		}
		if (Life.now % 200 >= 20) return;
		for (Bit b : List.copyOf(BITS)) {
			boolean gone = b.p.done || b.p.e == null || b.p.e.isRemoved();
			if (!gone && Life.now - b.since > LONGEST) { b.clear(); gone = true; }
			if (!gone && Life.now - b.since > 4800 && b.p.e.level() instanceof ServerLevel lv && Trips.unseen(lv, b.at)) { b.clear(); gone = true; }
			if (gone) { b.clear(); BITS.remove(b); if (DEBUG) net.blackmarket.companion.BMCompanion.LOG.info("TIDY: one of {}'s is gone, after {}", b.by, Life.now - b.since); }
		}
	}
}
