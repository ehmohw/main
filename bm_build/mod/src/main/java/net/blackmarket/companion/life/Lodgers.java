package net.blackmarket.companion.life;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.phys.Vec3;

/**
 * 7.3: A LIFE FOR THE REST OF THEM. The owner: "All followers should be able to room." They could be given one, and then they walked about in it: everything RoomLife does wants somebody on the roster, with four hundred lines and a body it can pose. This is for the other thirty-two, by what any of them can do:
 * a seat, a bite, something in the room to go and look at, a turn round the floor when there's a record on, a word when you're in (lodgers.txt), and hello when you come home. Bed's Nests'. Nobody's here who has a Life.S; and nothing here is ever held against you.
 */
final class Lodgers {
	private Lodgers() {}
	private static final class At { String doing = ""; int till, next = 60, said = -9999, seen = -9999, stage; Vec3 to; BlockPos look; boolean greeted; String last = ""; }
	private static final Map<Rooms.Live, At> ALL = new WeakHashMap<>();
	private static int rnd(int n) { return java.util.concurrent.ThreadLocalRandom.current().nextInt(n); }
	private static boolean say(Rooms.Live l, At a, ServerPlayer p, String key, boolean must) {
		if (p == null || Rooms.unseen || !must && (Life.now - a.said < 900 || Chatter.hushed(p)) || p.distanceTo(l.host) > 14 || !Dangers.has(l.r.key, key)) return false;
		if (!Words.say(p, l.host, Dangers.word(l.r.key, key), must ? Chatter.Kind.ANSWER : Chatter.Kind.IDLE, "", "")) return false; a.said = Life.now; return true;
	}
	private static void up(Rooms.Live l, At a) { if (a.doing.equals("sit")) { l.host.setOrderedToSit(false); l.host.setInSittingPose(false); if (l.host.isPassenger()) Cushions.off(l.host); } a.doing = ""; a.next = Life.now + 120 + rnd(260); }

	/** (Rooms.live, once a second, awake) */
	static void live(ServerLevel lv, Rooms.Live l, ServerPlayer near, ServerPlayer own) {
		At a = ALL.computeIfAbsent(l, k -> { At x = new At(); x.next = Life.now + 60; return x; }); TamableAnimal f = l.host; boolean in = own != null && (l.scan.cells.contains(own.blockPosition()) || l.scan.cells.contains(own.blockPosition().above()));
		if (in) { if (Life.now - a.seen > 2400) a.greeted = false; a.seen = Life.now; if (!a.greeted) { if (a.doing.equals("sit")) up(l, a); f.getLookControl().setLookAt(own); if (say(l, a, own, "lg.home", true)) { a.greeted = true; Life.particles(f, "minecraft:heart", 3); hop(f); } } }
		if (!a.doing.isEmpty()) { during(lv, l, a, near); return; } if (Life.now < a.next) return;
		boolean disc = l.scan.jukes.stream().anyMatch(b -> !Hearts.playing(lv, b, 2).isEmpty()); List<String> can = new ArrayList<>(List.of("stroll", "look", "sit", "idle")); if (Dangers.has(l.r.key, "lg.food")) can.add("eat"); if (disc) { can.add("disc"); can.add("disc"); } can.remove(a.last); String w = can.get(rnd(can.size())); a.last = w; a.stage = 0; a.to = null; a.look = null; a.doing = w; a.till = Life.now + 200;
		switch (w) {
			case "stroll" -> a.to = Rooms.spot(l);
			case "look" -> { List<BlockPos> all = new ArrayList<>(l.scan.liked); all.addAll(l.scan.lecterns); all.addAll(l.scan.boxes); all.addAll(l.scan.jukes); if (l.scan.window != null) all.add(l.scan.window); for (var i : l.scan.hung) all.add(i.blockPosition()); if (all.isEmpty()) { a.doing = "stroll"; a.to = Rooms.spot(l); } else { a.look = all.get(rnd(all.size())); a.to = stand(l, a.look); } }
			case "disc" -> { a.look = l.scan.jukes.get(rnd(l.scan.jukes.size())); a.to = stand(l, a.look); a.till = Life.now + 460; }
			case "sit" -> { a.to = Rooms.spot(l); a.till = Life.now + 160; }
			case "eat" -> { a.till = Life.now + 90; RoomLife.hold(l, "minecraft:" + Dangers.word(l.r.key, "lg.food"), 80, "", false); if (rnd(2) == 0) say(l, a, near, "lg.eat", false); }
			default -> { a.till = Life.now + 60; if (near != null && near.distanceTo(f) < 12) f.getLookControl().setLookAt(near); say(l, a, near, "lg.idle", false); }
		}
		if (a.to != null) f.getNavigation().moveTo(a.to.x, a.to.y, a.to.z, .75);
	}
	/** the bit of floor nearest a thing */
	private static Vec3 stand(Rooms.Live l, BlockPos b) { BlockPos best = null; double bd = 1e9; for (BlockPos s : l.scan.stands) { double d = Math.abs(Math.sqrt(s.distSqr(b)) - 1.4) + (Math.abs(s.getY() - b.getY()) > 2 ? 4 : 0); if (d < bd) { bd = d; best = s; } } return best == null ? Rooms.spot(l) : Vec3.atBottomCenterOf(best); }
	private static void hop(TamableAnimal f) { if (f.onGround() && !f.isInSittingPose() && !Axiom.huge(f)) { f.setDeltaMovement(f.getDeltaMovement().x, .3, f.getDeltaMovement().z); f.needsSync = true; } }
	private static void during(ServerLevel lv, Rooms.Live l, At a, ServerPlayer near) {
		TamableAnimal f = l.host; boolean there = a.to == null || f.position().distanceTo(a.to) < 1.7 || f.getNavigation().isDone() && Life.now > a.till - 120;
		switch (a.doing) {
			case "stroll" -> { if (there || Life.now > a.till) up(l, a); return; }
			case "sit" -> { if (a.stage == 0 && there) { a.stage = 1; a.till = Life.now + 500 + rnd(900); f.getNavigation().stop(); f.setOrderedToSit(true); f.setInSittingPose(true); if (rnd(2) == 0) say(l, a, near, "lg.sit", false); } else if (a.stage == 1 && rnd(26) == 0) say(l, a, near, "lg.idle", false); }
			case "look", "disc" -> { if (there) { f.getNavigation().stop(); f.getLookControl().setLookAt(Vec3.atCenterOf(a.look)); boolean disc = a.doing.equals("disc"); if (a.stage++ == 1) say(l, a, near, disc ? "lg.disc" : "lg.like", false); if (disc && a.stage % 2 == 0) { hop(f); Life.particles(f, "minecraft:note", 1); } if (!disc && a.stage > 5) { up(l, a); return; } } }
			default -> { if (a.doing.equals("eat") && Life.now % 40 < 20) Life.at(f, "playsound minecraft:entity.generic.eat neutral @a[distance=..8] ~ ~ ~ 0.4 1.1"); }
		}
		if (Life.now > a.till) up(l, a);
	}
	/** (Rooms.live: it's going to bed) a last word, the once, and whatever it was at is over */
	static void bed(Rooms.Live l, ServerPlayer near) { At a = ALL.get(l); if (a == null || a.doing.equals("bed")) return; a.doing = ""; l.host.getNavigation().stop(); say(l, a, near, "lg.bed", false); a.doing = "bed"; }
	static void risen(Rooms.Live l) { At a = ALL.get(l); if (a != null && a.doing.equals("bed")) { a.doing = ""; a.next = Life.now + 40; } }
}
