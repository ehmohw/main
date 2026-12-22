package net.blackmarket.companion.life;

import net.blackmarket.companion.Followers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.Cushion;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 3.5o Feature #4: LIVING BASE HANGOUT MODE for Item Frame home followers (bm.ffpet).
 * Followers left at home via the Item Frame trick no longer stand frozen: when standing (not ordered to sit by the frame),
 * they gently roam within ~9 blocks of their home frame, sit on nearby free cushions, warm up by lit campfires at night/rain,
 * nap in sunny spots, greet you when you walk by, and wave at fellow home roommates — without ever following you away from home.
 * Right-clicking the frame to sit them pauses all roaming cleanly with zero model glitches.
 */
final class HomeLife {
	private HomeLife() {}

	static final class HomeState {
		Vec3 anchor;
		Cushion cushion;
		int cushionUntil;
		int nextAct;
		int lastGreet = -10000;
		int napUntil;
		BlockPos station; int stationAt = -100000, tries;        // (3.5v: its own bit of the house - Hearts.habit)
	}

	private static final Map<UUID, HomeState> HOMES = new HashMap<>();
	private static final double HOME_RADIUS = 9.5;

	static void stopping(MinecraftServer s) {
		if (s == null) { HOMES.clear(); return; }
		for (var e : HOMES.entrySet()) {
			if (e.getValue().cushion != null) {
				for (ServerLevel sl : s.getAllLevels()) {
					if (sl.getEntity(e.getKey()) instanceof TamableAnimal f) {
						dismountHome(f, e.getValue());
						break;
					}
				}
			}
		}
		HOMES.clear();
	}

	static void tick(MinecraftServer s) {
		if (!Roster.ready()) return;
		Set<UUID> seen = new HashSet<>();
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			if (!(p.level() instanceof ServerLevel sl)) continue;
			List<TamableAnimal> ff = sl.getEntitiesOfClass(TamableAnimal.class, p.getBoundingBox().inflate(32),
				f -> f.isAlive() && f.entityTags().contains("bm.ffpet") && !f.entityTags().contains(Rooms.PET) && Followers.isPackFollower(f));
			for (TamableAnimal f : ff) {
				if (!seen.add(f.getUUID())) continue;
				Roster.F r = Roster.of(f);
				if (r == null) continue;
				tickOne(sl, p, f, r, ff);
			}
		}
		// Clean up unloaded/removed entries
		HOMES.entrySet().removeIf(e -> !seen.contains(e.getKey()) && e.getValue().cushion == null);
	}

	private static void tickOne(ServerLevel sl, ServerPlayer nearPlayer, TamableAnimal f, Roster.F r, List<TamableAnimal> roommates) {
		HomeState hs = HOMES.computeIfAbsent(f.getUUID(), u -> new HomeState());
		if (hs.anchor == null) {
			List<ArmorStand> anchors = sl.getEntitiesOfClass(ArmorStand.class, f.getBoundingBox().inflate(6),
				a -> a.entityTags().contains("bm.ffas"));
			hs.anchor = anchors.isEmpty() ? f.position() : anchors.get(0).position();
		}

		// If we mounted them on a cushion earlier, check if it's time to hop back up or if the cushion vanished
		if (hs.cushion != null) {
			if (!hs.cushion.isAlive() || f.getVehicle() != hs.cushion || Life.now >= hs.cushionUntil || f.isNoAi()) {
				dismountHome(f, hs);
			} else {
				if (nearPlayer.distanceToSqr(f) <= 25 && Life.chance(0.12)) {
					f.getLookControl().setLookAt(nearPlayer, 30, 30);
				}
				return;
			}
		}

		// Respect frame Sit order & pack NoAI moments completely!
		if (f.isOrderedToSit() || f.isNoAi() || f.isPassenger()) {
			hs.napUntil = 0;
			return;
		}

		// End sun nap if time's up or player gets very close
		if (hs.napUntil > 0 && (Life.now >= hs.napUntil || nearPlayer.distanceToSqr(f) < 9)) {
			hs.napUntil = 0;
			Life.gesture(f, "stop", 0, -1);
		}
		if (hs.napUntil > 0) return;

		// Soft home tether: keep them comfortably inside your base!
		if (f.position().distanceToSqr(hs.anchor) > (HOME_RADIUS + 1.5) * (HOME_RADIUS + 1.5)) {
			f.getNavigation().moveTo(hs.anchor.x, hs.anchor.y, hs.anchor.z, 0.78);
			return;
		}

		// Warm welcome-home wave when you walk within 5 blocks (3-min CD)
		if (nearPlayer.distanceToSqr(f) <= 25 && Life.now - hs.lastGreet > 3600) {
			hs.lastGreet = Life.now;
			f.getLookControl().setLookAt(nearPlayer, 35, 35);
			Life.gesture(f, "wave", 28, nearPlayer.getId());
			Life.face(f, r, "happy", 60);
			Life.particles(f, "minecraft:heart", 2);
			Speech.say(f, r, welcomeLine(r), nearPlayer, Chatter.Kind.REACT);
			return;
		}

		if (Life.now < hs.nextAct) return;
		hs.nextAct = Life.now + 120 + ThreadLocalRandom.current().nextInt(140);

		if (Life.chance(0.4) && Hearts.habit(sl, f, r, hs.anchor, nearPlayer, hs)) return;

		double roll = ThreadLocalRandom.current().nextDouble();

		// 1. Night / rain lit campfire hangout within 10 blocks of home
		long tod = sl.getDefaultClockTime() % 24000L;
		if ((tod >= 12000L || sl.isRaining()) && roll < 0.32) {
			BlockPos fire = findLitCampfire(sl, BlockPos.containing(hs.anchor), 10);
			if (fire != null) {
				double ang = ThreadLocalRandom.current().nextDouble(Math.PI * 2);
				Vec3 spot = Vec3.atBottomCenterOf(fire).add(Math.cos(ang) * 2.1, 0, Math.sin(ang) * 2.1);
				f.getNavigation().moveTo(spot.x, spot.y, spot.z, 0.65);
				Life.face(f, r, "happy", 80);
				Life.particles(f, "minecraft:flame", 2);
				return;
			}
		}

		// 2. Sit on a nearby free Cushion (for sitting-capable followers)
		if (roll < 0.48 && !r.kind.equals("float") && !r.kind.equals("fish") && !r.kind.equals("serpent")) {
			Cushion cu = findFreeCushion(sl, hs.anchor, 8.0);
			if (cu != null) {
				if (f.distanceToSqr(cu) <= 2.4 * 2.4) {
					if (Cushions.mount(f, cu)) {
						hs.cushion = cu;
						hs.cushionUntil = Life.now + 700 + ThreadLocalRandom.current().nextInt(500);
						Life.face(f, r, "happy", 80);
					}
				} else {
					f.getNavigation().moveTo(cu.getX(), cu.getY(), cu.getZ(), 0.68);
					hs.nextAct = Life.now + 50;
				}
				return;
			}
		}

		// 3. Sunny-day nap for nappers
		if (roll < 0.60 && r.naps() && Idle.sunny(sl, f.blockPosition())) {
			f.getNavigation().stop();
			hs.napUntil = Life.now + 500 + ThreadLocalRandom.current().nextInt(300);
			Life.gesture(f, "nap", hs.napUntil - Life.now, -1);
			Life.face(f, r, "sleepy", 200);
			return;
		}

		// 4. Wave / chat with a fellow base roommate
		if (roll < 0.76 && roommates.size() > 1) {
			for (TamableAnimal bud : roommates) {
				if (bud == f || bud.distanceToSqr(f) > 8 * 8) continue;
				f.getLookControl().setLookAt(bud, 30, 30);
				Life.gesture(f, Life.chance(0.5) ? "wave" : "nod", 24, bud.getId());
				Life.face(f, r, "happy", 60);
				return;
			}
		}

		// 5. Gentle stroll within home radius
		Vec3 dest = Idle.near(sl, hs.anchor, 1.5, HOME_RADIUS - 1.0);
		if (dest != null) f.getNavigation().moveTo(dest.x, dest.y, dest.z, 0.62);
	}

	private static void dismountHome(TamableAnimal f, HomeState hs) {
		hs.cushion = null;
		f.setOrderedToSit(false);
		f.setInSittingPose(false);
		Cushions.off(f);
	}

	private static Cushion findFreeCushion(ServerLevel sl, Vec3 anchor, double r) {
		Cushion best = null; double bd = r * r;
		for (Cushion cu : sl.getEntitiesOfClass(Cushion.class, new AABB(anchor, anchor).inflate(r, 2.5, r))) {
			if (!cu.isAlive() || !cu.getPassengers().isEmpty()) continue;
			BlockPos ab = cu.blockPosition().above();
			if (!sl.getBlockState(ab).getCollisionShape(sl, ab).isEmpty()) continue;
			double d = cu.position().distanceToSqr(anchor);
			if (d < bd) { bd = d; best = cu; }
		}
		return best;
	}

	private static BlockPos findLitCampfire(ServerLevel sl, BlockPos c, int r) {
		for (BlockPos bp : BlockPos.betweenClosed(c.offset(-r, -2, -r), c.offset(r, 2, r))) {
			BlockState bs = sl.getBlockState(bp);
			if (bs.getBlock() instanceof CampfireBlock && bs.getValue(CampfireBlock.LIT)) return bp.immutable();
		}
		return null;
	}

	private static String welcomeLine(Roster.F r) {
		return switch (r.key) {
			case "emma" -> "Welcome back home! I kept the place nice and cozy for you!";
			case "leo" -> "Base is secure. Welcome back.";
			case "cecil" -> "Hey, you're back! Held the fort down — looked great doing it, too.";
			case "celi" -> "Hey, look who finally came home! Need a breather?";
			case "apo" -> "Ah, you return. Everything remains impeccably in order, naturally.";
			case "chef" -> "Back just in time — I was just tidying up the kitchen!";
			case "pearlq" -> "Welcome home, love. Do stay and rest a spell.";
			case "tul" -> "Welcome back to port, mate! Smooth sailing while ye were out.";
			case "pearl" -> "Welcome back, sweetheart! Nobody bought nothin'. I sold the doormat. ...I'll get ya another doormat.";
			case "vexis" -> "You went out, and you came back. I kept a list of what I did. I looked out of the window. That is the list.";
			case "fishy" -> "Oh, welcome home! Might I fetch you a cup of tea after your travels?";
			case "omega" -> "You have returned. All is quiet here.";
			case "pistachio" -> "Oh, welcome home! I kept the halls spotless for your return!";
			case "ashur" -> "Back already? Hearth's warm — pull up a seat.";
			case "ava" -> "Welcome home... it's always brighter when you walk back through the door.";
			case "capshun" -> "*Welcome-home montage begins.* Good to have the protagonist back at base.";
			case "kettle" -> "Ta-da!! Welcome home! Did you bring back shiny things?!";
			case "demo" -> "Oh, look who survived. Base is still standing — you're welcome.";
			case "dennis" -> "Welcome back! Vault's safe and sound — not a single coin out of place.";
			case "neighbor" -> "Well hello there, neighbor! Always a bright note seeing you walk in!";
			case "lightbringer" -> "Welcome home, friend. May these walls bring you rest.";
			case "sovereign" -> "Welcome back to your hall. The watch held.";
			case "keeper" -> "Home again — the threads always guide you back to the hearth.";
			case "bloo" -> "Back. Good. Hrn.";
			case "glitch" -> "\"H0M3_B4S3: W3LC0M3_B4CK!!\"";
			case "gdoodle" -> "(waddles over flapping her golden wings with a happy HONK!)";
			case "bender" -> "(trots up to greet you at the door, tail wagging hard!)";
			case "bones" -> "(bumps your hand warmly with his snout and flaps a fin)";
			case "henry" -> "(Henry trots up with a pleased mrrp)";
			case "nia" -> "(Nia winds around your ankles purring, bell jingling)";
			case "kw" -> "(gives a low, welcoming hum of static)";
			case "gem" -> ":D";
			default -> r.animal() ? "(greets you happily as you arrive home)" : "Welcome home! Good to see you back at base.";
		};
	}
}
