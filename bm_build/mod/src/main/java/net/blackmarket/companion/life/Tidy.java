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

	private static final Set<String> NEAT = Set.of("pistachio", "leo", "keeper", "omega", "vexis", "ava", "lightbringer", "apo", "chef", "demo", "sovereign", "fishy", "capshun", "kw");
	private static final class Bit { Props.Prop p; Vec3 at; String by; int since = Life.now; }
	private static final List<Bit> BITS = new ArrayList<>();
	/** as many as there can ever be, in all the rooms there are; and how long any of them can lie there, whoever's looking (the owner: "ensure they eventually get cleared even without cleaning, to avoid lag") */
	private static final int MOST = 40, LONGEST = 12000;
	static void stopping() { for (Bit b : BITS) b.p.discard(); BITS.clear(); }

	private static final boolean DEBUG = Boolean.getBoolean("bmcompanion.debug");
	/** Emma could go either way, for the day (the owner: "she may sweep, or she may be messy, she was a spoiled royal after all") */
	static boolean neat(String key) { return NEAT.contains(key) || key.equals("emma") && (Ties.today() * 2654435761L >>> 9 & 1) == 0; }
	private static List<Bit> in(Rooms.Live l) { List<Bit> o = new ArrayList<>(); for (Bit b : BITS) if (b.p.e != null && b.p.e.level() == l.host.level() && l.scan.cells.contains(BlockPos.containing(b.at))) o.add(b); return o; }

	/** (RoomLife.end) it's finished with that, and hasn't cleared up after itself */
	static void drop(ServerLevel lv, Rooms.Live l, Life.S st, String did, boolean asked) {
		if (neat(l.r.key) || l.visiting != null || !asked && (!l.h.moved || !Life.chance(0.5)) || in(l).size() >= 4) return;
		// (crumbs and scraps: a cup, a stick or a boot looked like something thrown out, and left lying)
		String item = did.equals("snack") || did.equals("tea") ? "minecraft:" + Away.FOOD.getOrDefault(l.r.key, "bread") : "minecraft:paper";
		if (item.contains("stew") || item.contains("soup") || item.contains("bottle") || item.contains("bucket") || item.contains("cake")) item = "minecraft:cookie";      // (the owner: "is this a crumb? the bowl right by the slab?")
		while (BITS.size() >= MOST) { Bit old = BITS.remove(0); old.p.discard(); }
		int n = item.equals("bm:tea_cup") ? 1 : 1 + Rooms.rnd(2);
		for (int i = 0; i < n; i++) {
			double a = Rooms.rnd(360) * Math.PI / 180, d = 0.45 + Rooms.rnd(30) / 100.0;
			Vec3 at = l.host.position().add(Math.cos(a) * d, 0, Math.sin(a) * d); BlockPos b = BlockPos.containing(at.add(0, 0.05, 0));
			if (!l.scan.stands.contains(b)) continue;
			boolean cup = item.startsWith("bm:");
			Bit x = new Bit(); x.by = l.r.key; x.at = new Vec3(at.x, b.getY() + (cup ? 0.12 : 0.02 + i * 0.01), at.z);
			x.p = Seat.prop(lv, x.at, Rooms.rnd(360), Props.stack(item));
			if (x.p == null) continue;
			x.p.landed = true; Seat.turn(x.p.e, cup ? new Quaternionf() : new Quaternionf().rotateX((float) Math.PI / 2), cup ? 0.26f : 0.17f, 0);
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
		for (Bit b : in(l)) { Life.at(b.p.e, "particle minecraft:poof ~ ~0.1 ~ 0.1 0.05 0.1 0.01 4"); b.p.discard(); BITS.remove(b); }
		Footwear.soon(l);   // [feet]
	}
	/** (Nights) what a pillow fight leaves behind */
	static void feathers(ServerLevel lv, Rooms.Live l, Vec3 mid) {
		for (int i = 0; i < 6; i++) {
			double a = Rooms.rnd(360) * Math.PI / 180, d = 0.4 + Rooms.rnd(160) / 100.0; Vec3 at = mid.add(Math.cos(a) * d, 0, Math.sin(a) * d); BlockPos b = BlockPos.containing(at.add(0, 0.05, 0));
			if (l.scan == null || !l.scan.stands.contains(b)) continue;
			Bit x = new Bit(); x.by = l.r.key; x.at = new Vec3(at.x, b.getY() + 0.02 + i * 0.004, at.z); x.p = Seat.prop(lv, x.at, Rooms.rnd(360), Props.stack("minecraft:feather"));
			if (x.p == null) continue;
			x.p.landed = true; Seat.turn(x.p.e, new Quaternionf().rotateX((float) Math.PI / 2), 0.26f, 0); BITS.add(x);
		}
	}
	/** (RoomLife.choose) over to the mess, or, with none, a sweep, dusting, or window-cleaning chore */
	static boolean go(ServerLevel lv, Rooms.Live l, Life.S st, boolean asked) { return go(lv, l, st, asked ? "any" : null); }
	static boolean go(ServerLevel lv, Rooms.Live l, Life.S st, String want) {
		boolean asked = want != null;
		if (RoomLife.petLike(l.r.key) || (!asked && !neat(l.r.key)) || l.scan.stands.isEmpty()) return false;
		List<Bit> m = in(l);
		if (!asked && (m.isEmpty() ? !Habits.may(l, "ac:tidy") || !Life.chance(0.10) : !Life.chance(0.5))) return false;
		if (!m.isEmpty() && (!asked || want.equals("any") || want.equals("sweep"))) {
			Bit b = m.get(0); BlockPos best = null; double bd = 1e9;
			for (BlockPos s : l.scan.stands) { double d = Math.abs(Vec3.atBottomCenterOf(s).distanceTo(b.at) - 0.9); if (d < bd) { bd = d; best = s; } }
			l.at = null; AIM.put(l, b.at); MODE.put(l, "sweep");
			return RoomLife.tidy(l, st, Vec3.atBottomCenterOf(best));
		}
		List<String> chores = new ArrayList<>();
		if (!asked || want.equals("any") || want.equals("sweep")) chores.add("sweep");
		Spot dustSpot = (!asked || want.equals("any") || want.equals("dust")) ? dustable(lv, l) : null;
		if (dustSpot != null) chores.add("dust");
		Spot winSpot = (!asked || want.equals("any") || want.equals("window")) ? cleanableWindow(lv, l) : null;
		if (winSpot != null) chores.add("window");
		if (chores.isEmpty()) return false;
		String pick = chores.get(Rooms.rnd(chores.size()));
		MODE.put(l, pick);
		if (pick.equals("dust") && dustSpot != null) { l.at = dustSpot.block; AIM.put(l, Vec3.atCenterOf(dustSpot.block)); return RoomLife.tidy(l, st, dustSpot.stand); }
		if (pick.equals("window") && winSpot != null) { l.at = winSpot.block; AIM.put(l, Vec3.atCenterOf(winSpot.block)); return RoomLife.tidy(l, st, winSpot.stand); }
		l.at = null; AIM.remove(l);
		return RoomLife.tidy(l, st, Rooms.spot(l));
	}
	private record Spot(BlockPos block, Vec3 stand) {}
	private static final java.util.Map<Rooms.Live, Vec3> AIM = new java.util.WeakHashMap<>();
	private static final java.util.Map<Rooms.Live, String> MODE = new java.util.WeakHashMap<>();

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
		if (!Care.holds(st, "sweep", "bm:home_broom", yaw, 204)) { Life.hold(st, yaw, 200); Life.gesture(l.host, "scribble", 60, -1); }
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
			b.p.discard(); BITS.remove(b); BY.put(l, b.by);
		}
	}
	private static final java.util.Map<Rooms.Live, String> BY = new java.util.WeakHashMap<>();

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

	/** (Town, each second) what's been lying about for a couple of days, with nobody looking; and what's in a room that isn't there now */
	static void tick() {
		if (BITS.isEmpty() || Life.now % 200 >= 20) return;
		for (Bit b : List.copyOf(BITS)) {
			boolean gone = b.p.done || b.p.e == null || b.p.e.isRemoved();
			if (!gone && Life.now - b.since > LONGEST) { b.p.discard(); gone = true; }
			if (!gone && Life.now - b.since > 4800 && b.p.e.level() instanceof ServerLevel lv && Trips.unseen(lv, b.at)) { b.p.discard(); gone = true; }
			if (gone) { BITS.remove(b); if (DEBUG) net.blackmarket.companion.BMCompanion.LOG.info("TIDY: one of {}'s is gone, after {}", b.by, Life.now - b.since); }
		}
	}
}
