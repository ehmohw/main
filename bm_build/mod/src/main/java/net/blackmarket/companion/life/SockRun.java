package net.blackmarket.companion.life;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * [feet] BENDER HAS A SOCK. The owner: "bender can also grab socks off the floor, with followers chasing him and playing tug of war to get it back (often falling backwards on their butt when they free it). They immediately take it to be cleaned
 * after"; and "please make the Bender sock interaction rare". So: decided once for each pair that's dropped (one in twelve), and three days at least between one and the next.
 */
final class SockRun {
	private SockRun() {}
	static final long APART = 3;
	private static final class Run { Life.S dog, who; Rooms.Live l, dl; Footwear.Sock sock; int grime, stage, at = Life.now, since = Life.now, leg; Props.Prop prop; List<Vec3> way = new ArrayList<>(); Vec3 dogAt, whoAt; boolean said; }
	private static final List<Run> ON = new ArrayList<>();
	static void stopping() { for (Run r : ON) if (r.prop != null) r.prop.discard(); ON.clear(); }
	static boolean in(Life.S st) { for (Run r : ON) if (r.dog == st || r.who == st) return true; return false; }

	/** (Footwear) there's a pair on the floor. Is he about, and is it one of those days? */
	static boolean maybe(ServerLevel lv, Rooms.Live l, Life.S st, ServerPlayer near) {
		return Life.chance(0.08) && Ties.today() - RoomShoes.data.ran.getOrDefault(l.r.owner, -APART) >= APART && near.distanceTo(st.f) < 14 && start(lv, l, st);
	}
	/** up and about (what he's at doesn't matter: this is better) */
	private static boolean up(Life.S d) { return d.lying == 0 && d.scene == null && Life.now >= d.rising && d.f.getTarget() == null && !d.f.isPassenger() && !d.f.isInSittingPose() && !Duo.in(d) && !Tricks.in(d) && !Pranks.in(d) && !Zoomies.in(d); }
	static boolean start(ServerLevel lv, Rooms.Live l, Life.S st) {
		Vec3 at = Barefoot.dropped(l.host);
		if (at == null || in(st) || l.scan == null || l.scan.stands.size() < 10) return false;
		for (Life.S d : List.copyOf(Life.STATES.values())) {
			if (!d.r.key.equals("bender") || d.f.level() != lv || d.f.distanceTo(st.f) > 12 || !up(d) || !(l.scan.cells.contains(d.f.blockPosition()) || l.scan.cells.contains(d.f.blockPosition().above()))) continue;
			Run r = new Run(); r.dog = d; r.who = st; r.l = l; r.dl = Duo.live(d); r.sock = Barefoot.fell(l.host); r.grime = Barefoot.fellGrime(l.host);
			List<BlockPos> s = new ArrayList<>(l.scan.stands); s.removeIf(b -> Math.abs(b.getY() - st.f.getY()) > 0.8); java.util.Collections.shuffle(s);
			for (BlockPos b : s) { Vec3 v = Vec3.atBottomCenterOf(b); if (r.way.size() < 7 && (r.way.isEmpty() || r.way.get(r.way.size() - 1).distanceTo(v) > 2.5)) r.way.add(v); }
			if (r.way.size() < 3) return false;
			if (r.dl != null && !r.dl.task.isEmpty()) Rooms.stop(r.dl);
			Life.begin(d, "zoom", 0); Life.go(d, at, 0.5, 1.0); ON.add(r); RoomShoes.data.ran.put(l.r.owner, Ties.today()); RoomShoes.dirty = true;
			return true;
		}
		return false;
	}
	private static void next(Run r, int stage) { r.stage = stage; r.at = Life.now; }
	private static void say(Run r, Life.S st, String line, String face) { for (ServerPlayer p : ((ServerLevel) st.f.level()).players()) if (p.distanceTo(st.f) < 16 && p.getUUID().toString().equals(r.l.r.owner)) Words.say(p, st.f, line, Chatter.Kind.ANSWER, face, ""); }
	private static void face(Life.S a, Vec3 to) { Life.hold(a, Care.toward(a.f.position(), to), 5); }
	private static void put(Run r, Vec3 at, float yaw, float tilt) { if (r.prop == null || r.prop.e == null) return; r.prop.e.snapTo(at, yaw, 0); Seat.turn(r.prop.e, new Quaternionf().rotateX(tilt), 0.92f, 1); }

	/** (Barefoot.tick) */
	static void run() {
		for (Run r : List.copyOf(ON)) {
			var d = r.dog.f; var f = r.who.f; int t = Life.now - r.at;
			if (d.isRemoved() || f.isRemoved() || !d.isAlive() || !f.isAlive() || r.l.host != f || d.level() != f.level() || !(f.level() instanceof ServerLevel lv) || !r.dog.act.equals("zoom") || r.who.lying != 0 || d.getTarget() != null || f.getTarget() != null || RoomShoes.disabled() || Life.now - r.since > 900) { over(r, false); continue; }
			Vec3 mouth = d.position().add(Seat.turned(new Vector3f(0.05f, 0.66f, 0.86f), d.yBodyRot));
			switch (r.stage) {
				case 0 -> {                                                                         // (over to it. If they're picked up first, that's that)
					Vec3 at = Barefoot.dropped(f);
					if (at == null || t > 160) { over(r, false); continue; }
					if (d.position().distanceTo(at) > 1.4) { if (r.dog.moveTo == null) Life.go(r.dog, at, 0.5, 1.0); continue; }
					Barefoot.stow(f); r.prop = Seat.prop(lv, mouth, d.yBodyRot, Footwear.item(r.sock, r.grime));
					if (r.prop == null) { over(r, false); continue; }
					if (!r.l.task.isEmpty()) Rooms.stop(r.l);
					Rooms.task(r.l, r.who, "ft:tidy", null, null, 900); Footwear.waits(r.l);
					Life.at(d, "playsound minecraft:block.wool.break neutral @a[distance=..14] ~ ~ ~ 0.7 1.2"); Life.face(f, r.who.r, "surprised", 60); Life.gesture(f, "hop", 14, d.getId()); say(r, r.who, Barefoot.word(r.who.r.key, "sh.chase"), "surprised");
					next(r, 1); Life.go(r.dog, r.way.get(0), 0.6, 1.35);
				}
				case 1 -> {                                                                         // (round and round)
					put(r, mouth, d.yBodyRot + 90, 0.5f);
					Vec3 to = r.way.get(r.leg % r.way.size());
					if (Math.hypot(d.getX() - to.x, d.getZ() - to.z) < 1.2 || r.dog.moveTo == null) { r.leg++; Life.go(r.dog, r.way.get(r.leg % r.way.size()), 0.6, 1.35); }
					if (t > 12 && t % 8 == 0) Life.go(r.who, d.position(), 0.9, 1.2);
					if (t % 60 == 30) Life.at(d, "playsound minecraft:entity.wolf.ambient neutral @a[distance=..14] ~ ~ ~ 0.6 1.3");
					if (t > 130 && d.distanceTo(f) < 2.6 || t > 260) {
						r.dog.moveTo = r.who.moveTo = null; d.getNavigation().stop(); f.getNavigation().stop();
						Vec3 way = f.position().subtract(d.position()); way = way.horizontalDistance() < 0.1 ? new Vec3(1, 0, 0) : new Vec3(way.x, 0, way.z).normalize(); r.dogAt = d.position(); r.whoAt = r.dogAt.add(way.scale(1.75));
						if (!r.l.scan.cells.contains(BlockPos.containing(r.whoAt)) || f.distanceTo(d) > 4) { if (t > 330) over(r, true); else Life.go(r.who, d.position(), 0.9, 1.2); continue; }
						next(r, 2); Life.gesture(f, "zombie", 84, d.getId()); Life.gesture(d, "playbow", 84, f.getId()); Life.face(f, r.who.r, "angry", 90);
					}
				}
				case 2 -> {                                                                         // (hers. No, HIS. Hers!)
					double pull = Math.sin(t * 0.42) * (0.10 + 0.002 * t); Vec3 way = r.whoAt.subtract(r.dogAt).normalize();
					d.getNavigation().stop(); f.getNavigation().stop(); Vec3 da = r.dogAt.add(way.scale(pull)), wa = r.whoAt.add(way.scale(pull)); d.setPos(da.x, d.getY(), da.z); f.setPos(wa.x, f.getY(), wa.z); face(r.dog, f.position()); face(r.who, d.position());
					put(r, da.add(way.scale(0.98)).add(0, 0.72, 0), Care.toward(d.position(), f.position()) + 180, 0);
					if (t % 16 == 4) Life.at(d, "playsound minecraft:entity.wolf.growl neutral @a[distance=..14] ~ ~ ~ 0.5 1.5"); if (t % 20 == 9) Life.at(f, "playsound minecraft:block.wool.hit neutral @a[distance=..12] ~ ~ ~ 0.5 0.8");
					if (t == 30) say(r, r.dog, Barefoot.word("bender", "sh.tug"), "");
					if (t < 80) continue;
					Life.at(f, "playsound minecraft:entity.chicken.egg neutral @a[distance=..16] ~ ~ ~ 1 0.9"); Life.gesture(d, "stop", 0, -1);
					if (Life.chance(0.8)) {                                                             // (and down she goes)
						Vec3 back = r.whoAt.add(way.scale(0.7)); if (r.l.scan.cells.contains(BlockPos.containing(back))) f.setPos(back.x, f.getY(), back.z);
						var leg = Seat.part(f, "legr"); Life.gesture(f, SitPose.name("sit", SitPose.rig(r.who.r.key, leg == null ? "" : Seat.plain(leg))), 56, -1); Life.face(f, r.who.r, "surprised", 40); Life.particles(f, "minecraft:poof", 8);
						Duo.later(5, () -> Life.at(f, "playsound minecraft:block.wool.fall neutral @a[distance=..14] ~ ~ ~ 1 0.7"));
					} else Life.gesture(f, "cheer", 40, -1);
					next(r, 3);
				}
				default -> {                                                                        // (sat there, with it in her hand)
					put(r, f.position().add(Seat.turned(new Vector3f(-0.18f, 0.55f, 0.42f), f.yBodyRot)), f.yBodyRot, 1.2f); face(r.dog, f.position());
					if (t == 16) { say(r, r.who, Barefoot.word(r.who.r.key, "sh.won"), "happy"); Life.gesture(d, "hop", 20, f.getId()); }
					if (t >= 70) over(r, true);
				}
			}
		}
	}
	/** won: she has it, and it's off to be washed, there and then */
	private static void over(Run r, boolean won) {
		ON.remove(r); if (r.prop != null) r.prop.discard();
		if (r.dog.act.equals("zoom")) { Life.gesture(r.dog.f, "stop", 0, -1); Life.end(r.dog); }
		if (r.dl != null) r.dl.nextAct = Life.now + 300;
		if (r.stage > 0 && r.l.host == r.who.f && r.l.task.equals("ft:tidy")) { if (won) Footwear.wash(r.l, r.who, Footwear.item(r.sock, r.grime)); else Rooms.stop(r.l); }
	}
	/** (/bmcompanion town sockrun) */
	static String now(ServerPlayer p, List<Rooms.Live> home) {
		for (Life.S d : Life.STATES.values()) if (d.r.key.equals("bender")) net.blackmarket.companion.BMCompanion.LOG.info("SOCKRUN bender: up {} act {} lying {} scene {} sat {} target {} rising {} at {}; dropped {}", up(d), d.act, d.lying, d.scene != null, d.f.isInSittingPose(), d.f.getTarget(), d.rising - Life.now, d.f.blockPosition(), home.stream().map(l -> l.r.key + " " + Barefoot.dropped(l.host) + " " + l.scan.cells.contains(d.f.blockPosition()) + " " + l.scan.stands.size()).toList()); for (Rooms.Live l : home) if (Barefoot.wearer(l.r.key) && Life.STATES.get(l.host) instanceof Life.S st && start((ServerLevel) p.level(), l, st)) return l.r.key; return null; }
}
