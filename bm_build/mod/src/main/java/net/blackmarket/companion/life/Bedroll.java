package net.blackmarket.companion.life;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 3.7z: SOMETHING TO SLEEP ON. The owner: "For sleepovers - allow followers to temporarily lay down 2 carpets to sleep on, ensuring it breaks no existing blocks and is always removed by morning or if they're woken up/summoned."
 * They're pictures of carpets, on clear floor, end to end: no block's ever put down, so there's nothing to break and nothing to be left behind (a picture's swept up after a crash, too: Props). They go as soon as it's up, or gone.
 */
final class Bedroll {
	private Bedroll() {}
	private static final Map<String, String> COLOR = Map.ofEntries(Map.entry("emma", "purple"), Map.entry("celi", "light_blue"), Map.entry("leo", "cyan"), Map.entry("cecil", "magenta"), Map.entry("ava", "blue"), Map.entry("pearlq", "cyan"), Map.entry("keeper", "red"), Map.entry("bender", "brown"), Map.entry("bones", "white"), Map.entry("bloo", "blue"),
		Map.entry("tul", "red"), Map.entry("chef", "orange"), Map.entry("dennis", "gray"), Map.entry("neighbor", "yellow"), Map.entry("demo", "black"), Map.entry("apo", "white"), Map.entry("kettle", "pink"), Map.entry("henry", "orange"), Map.entry("nia", "light_gray"), Map.entry("glitch", "lime"), Map.entry("omega", "black"), Map.entry("vexis", "purple"), Map.entry("emerson", "blue"), Map.entry("axel", "orange"), Map.entry("gameboy", "gray"), Map.entry("aristo", "purple"), Map.entry("axiom", "light_blue"), Map.entry("fract", "light_blue"), Map.entry("galax", "magenta"), Map.entry("patch", "yellow"), Map.entry("vivi", "purple"), Map.entry("allie", "pink"), Map.entry("zib", "cyan"), Map.entry("steve", "red"));
	private static final class Roll { BlockPos a; Direction way; Vec3 mid; final Props.Prop[] rug = new Props.Prop[2]; int until, since = Life.now; boolean slept; }
	private static final Map<Life.S, Roll> ALL = new WeakHashMap<>();
	static void stopping() { for (Roll r : ALL.values()) up(r); ALL.clear(); }
	private static void up(Roll r) { for (Props.Prop p : r.rug) if (p != null) p.discard(); }

	/** (Rooms.visit) bedtime, and no bed: true while it's finding a place, laying them down, and getting its shoes off. False: it's where it'll lie (or there's nowhere: it'll lie where it is) */
	static boolean lays(ServerLevel lv, Rooms.Live l, Rooms.Live o, Life.S st) {
		TamableAnimal f = st.f; Roll r = ALL.get(st);
		if (r == null) {
			r = new Roll(); r.until = Life.now + 260; ALL.put(st, r);
			if (Nests.small(st) || st.r.kind.equals("serpent") || st.r.key.equals("apo")) return false;      // (serpents curl up on their own, no mat needed)
			double bd = 1e9; List<BlockPos> can = new ArrayList<>(o.scan.stands);
			for (BlockPos b : can) for (Direction d : new Direction[] { Direction.SOUTH, Direction.EAST, Direction.NORTH, Direction.WEST }) {
				BlockPos c = b.relative(d); double far = b.distToCenterSqr(f.position()) + (o.host == null ? 0 : Math.abs(Math.sqrt(b.distToCenterSqr(o.host.position())) - 2.5) * 2);
				if (far >= bd || !can.contains(c) || !clear(lv, b) || !clear(lv, c)) continue;
				bd = far; r.a = b; r.way = d;
			}
			if (r.a == null) return false;
			r.mid = Vec3.atBottomCenterOf(r.a).add(r.way.getStepX() * 0.5, 0, r.way.getStepZ() * 0.5);
			Life.go(st, r.mid, 0, 0.65); return true;
		}
		if (r.a == null || r.rug[0] != null) return false;
		if (!there(f, r.mid) && Life.now < r.until) { if (st.moveTo == null || st.moveTo.distanceToSqr(r.mid) > 0.01) Life.go(st, r.mid, 0, 0.65); return true; }
		if (!there(f, r.mid)) { r.a = null; return false; }
		String look = COLOR.getOrDefault(st.r.key, new String[] { "white", "lime", "orange", "light_gray" }[Math.floorMod(st.r.key.hashCode(), 4)]) + "_carpet";
		ItemStack it = new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.withDefaultNamespace(look)));
		float sc = st.r.key.equals("keeper") || st.r.key.equals("omega") || st.r.key.equals("sovereign") ? 1.25f : st.r.key.equals("leo") || st.r.key.equals("dennis") ? 1.12f : 1.0f;
		for (int i = 0; i < 2; i++) { BlockPos b = i == 0 ? r.a : r.a.relative(r.way); r.rug[i] = Seat.prop(lv, new Vec3(b.getX() + 0.5, Holidays.floor(lv, b) + 0.03, b.getZ() + 0.5), 0, it.copy()); if (r.rug[i] != null) { r.rug[i].landed = true; Seat.turn(r.rug[i].e, new org.joml.Quaternionf(), sc, 0); } }
		st.moveTo = null; f.getNavigation().stop(); f.setDeltaMovement(Vec3.ZERO); f.setPos(r.mid.x, f.getY(), r.mid.z); Life.hold(st, r.way.toYRot(), 400); f.setYRot(r.way.toYRot()); f.setYBodyRot(r.way.toYRot()); f.setYHeadRot(r.way.toYRot());
		Life.gesture(f, "bow", 24, -1); Life.at(f, "playsound minecraft:block.wool.place neutral @a[distance=..12] ~ ~ ~ 0.8 1");
		return true;
	}
	/** (/bmcompanion athome bedroll) a look at it, in its own room */
	static boolean preview(ServerLevel lv, Rooms.Live l, Life.S st) { if (st.lying != 0 || l.visiting != null) return false; ALL.remove(st); step(lv, l, st, 30); return true; }
	private static void step(ServerLevel lv, Rooms.Live l, Life.S st, int left) {
		if (left == 0 || st.f.isRemoved() || l.host != st.f) return;
		l.nextAct = Life.now + 200;
		if (RoomShoes.nightOff(lv, l, st) || lays(lv, l, l, st)) { Duo.later(20, () -> step(lv, l, st, left - 1)); return; }   // [feet] was: 		if (lays(lv, l, l, st)) { Duo.later(20, () -> step(lv, l, st, left - 1)); return; }
		st.moveTo = null; float way = way(st); if (!Float.isNaN(way)) { st.f.setYRot(way); st.f.setYBodyRot(way); st.f.setYHeadRot(way); }
		l.nextAct = Life.now + 420; Life.lie(st, 1);
		Duo.later(400, () -> { if (st.lying != 0) Life.end(st); });
	}
	/** which way to lie on them (NaN: there aren't any) */
	static float way(Life.S st) { Roll r = ALL.get(st); return r == null || r.rug[0] == null ? Float.NaN : r.way.toYRot(); }
	private static boolean there(TamableAnimal f, Vec3 at) { double x = f.getX() - at.x, z = f.getZ() - at.z; return x * x + z * z < 0.35 * 0.35; }
	private static boolean clear(ServerLevel lv, BlockPos b) { return lv.getBlockState(b).isAir() && !Double.isNaN(Holidays.floor(lv, b)) && !Holidays.taken(lv, b, false) && ALL.values().stream().noneMatch(r -> r.a != null && (r.a.equals(b) || r.a.relative(r.way).equals(b))); }

	/** (Life, every tick) up again, as soon as nobody's asleep on them */
	static void tick() {
		if (Life.now % 4 != 0) return;
		ALL.entrySet().removeIf(e -> {
			Life.S st = e.getKey(); Roll r = e.getValue(); boolean gone = st.f.isRemoved() || !st.f.isAlive(); Rooms.Live l = Duo.live(st);
			if (!gone && (st.lying != 0 || Life.now < st.rising || Life.now - r.since < 1200 && (l != null && l.over || r.rug[0] == null || Life.now - r.since < 700 && !r.slept))) { r.slept |= st.lying != 0; return false; }
			if (!gone && r.rug[0] != null) { Life.at(st.f, "playsound minecraft:block.wool.break neutral @a[distance=..12] ~ ~ ~ 0.7 1.1"); if (!Life.busy(st)) Life.gesture(st.f, "bow", 22, -1); }
			up(r); return true;
		});
	}
}
