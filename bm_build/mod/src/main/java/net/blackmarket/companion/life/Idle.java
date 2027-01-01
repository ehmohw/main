package net.blackmarket.companion.life;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 3.4a-3.5p: IDLE LIFE. Standing about with you (8 s still, no fight), they don't just stand: they wander a little, sit on
 * cushions, stairs or slabs near you (noticing the difference!), nap in the sun, sleep on nearby unoccupied beds at night (if
 * they fit) or lie down safely where they are at night when you're idle, and now and then say what's on their minds.
 */
final class Idle {
	private Idle() {}

	static final int STILL = 160, SLEEP_AFTER = Integer.getInteger("bmcompanion.sleepafter", 3600);            // (8 s: at ease. 3 minutes, at night: to bed)
	record SeatSpot(Vec3 pos, String kind, float yaw) {}

	static void tick(ServerPlayer p, Life.P pp, List<Life.S> crew, boolean fight) {
		ServerLevel level = (ServerLevel) p.level();
		boolean idle = !fight && !Chatter.hushed(p) && Life.now - pp.idleSince > (p.getVehicle() instanceof net.minecraft.world.entity.decoration.Cushion ? 40 : STILL) && !pp.sleeping;   // (sat on a cushion: settled sooner)
		boolean night = isNight(level);
		boolean safe = idle && isSafe(level, p);

		// hello: one newly out with the others greets one of them
		java.util.Set<Integer> ids = new java.util.HashSet<>();
		for (Life.S st : crew) ids.add(st.f.getId());
		for (Life.S st : crew) {
			if (pp.seen.contains(st.f.getId()) || pp.seen.isEmpty()) continue;
			Life.S other = null;
			for (Life.S o : crew) if (o != st && pp.seen.contains(o.f.getId())) { other = o; break; }
			if (other != null && st.f.tickCount > 20 && !fight) {
				if (Life.say(st, "hello", Map.of("other", other.r.name), false)) {
					st.lookId = other.f.getId(); st.lookUntil = Life.now + 60;
					other.lookId = st.f.getId(); other.lookUntil = Life.now + 60;
					Life.gesture(st.f, "wave", 24, other.f.getId());
				}
			}
		}
		pp.seen.clear(); pp.seen.addAll(ids);

		for (Life.S st : crew) {
			// the idle things stop when you move on (or when night sleep becomes unsafe / dawn arrives)
			// (a step or two about the place isn't moving on: whatever it's at, it goes on with)
			boolean gone = !idle && (fight || p.isSprinting() || st.f.distanceTo(p) > 7);
			if (gone && (st.act.equals("wander") || st.act.equals("seat") || st.act.equals("nap")) || !idle && (st.act.equals("bednap") || st.act.equals("sleep"))) { Life.end(st); continue; }
			if (st.act.equals("bednap") || st.act.equals("sleep")) {
				boolean bed = st.act.equals("bednap");
				BlockState bs = bed ? level.getBlockState(st.bedPos) : null;
				if (!night || !safe || !bed && level.isRainingAt(st.f.blockPosition().above()) || bed && (!(bs.getBlock() instanceof BedBlock) || bs.getValue(BedBlock.PART) != BedPart.HEAD || bs.getValue(BedBlock.OCCUPIED) || level.isRainingAt(st.bedPos.above()))
					|| st.laidAt != null && st.f.position().distanceToSqr(st.laidAt) > 1) {
					if (idle) st.noSleepUntil = Life.now + 1200;          // (woken by something, not by you: up a minute at least)
					Life.end(st); continue;
				}
				if (st.stage == 0 && st.arrived) settleOnBed(level, st, bs);
				if (st.lying != 0 && Life.now % 50 == 0 && Life.chance(0.45))
					Life.at(st.f, "particle minecraft:dust{color:[0.76,0.85,1.0],scale:0.65} ~ ~0.5 ~ 0.18 0.12 0.18 0 2");
				continue;
			}
			if (st.act.equals("seat") && st.cushion != null && st.stage >= 1 && st.f.getVehicle() != st.cushion) { Life.end(st); continue; }   // (its cushion gone from under it)
			if (st.act.equals("seat") && st.cushion != null && st.stage == 0 && (!st.cushion.isAlive() || !st.cushion.getPassengers().isEmpty())) { Life.end(st); continue; }   // (taken first)
			if (st.act.equals("seat") && st.arrived && st.stage == 0 && st.cushion != null) {   // on its cushion, in its own seated pose
				if (!st.cushion.isAlive() || !st.cushion.getPassengers().isEmpty() || st.f.distanceTo(st.cushion) > 2.2 || !Cushions.mount(st.f, st.cushion)) { Life.end(st); continue; }
				st.stage = 1;
				st.seatKind = "cushion";
				if (Life.chance(0.5)) saySeat(st, false);
				continue;
			}
			if (st.act.equals("seat") && st.arrived && st.stage == 0 && Cushions.sitter(level, st.f.position(), st.f) != null) { Life.end(st); continue; }   // (3.5u: someone sat there first)
			if (st.act.equals("seat") && st.arrived && st.stage == 0) {
				st.stage = 1;
				if (st.edge) { st.f.setYRot(st.seatYaw); st.f.setYBodyRot(st.seatYaw); st.f.setYHeadRot(st.seatYaw); }      // (looking out over it)
				Life.gesture(st.f, "sit", 6000, -1);
				if (st.edge) st.satYaw = st.seatYaw;
				if (Life.chance(0.5)) saySeat(st, false);
			}
			if (st.act.equals("sitwith") && st.cushion != null && st.stage >= 1 && st.f.getVehicle() != st.cushion) { Life.end(st); continue; }
			if (st.act.equals("sitwith") && st.cushion != null && st.stage == 0 && (!st.cushion.isAlive() || !st.cushion.getPassengers().isEmpty())) { Life.end(st); continue; }
			if (st.act.equals("sitwith") && st.arrived && st.stage == 0 && st.cushion != null) {
				if (!st.cushion.isAlive() || !st.cushion.getPassengers().isEmpty() || st.f.distanceTo(st.cushion) > 2.4 || !Cushions.mount(st.f, st.cushion)) { Life.end(st); continue; }
				st.stage = 1;
				st.seatKind = "cushion";
				continue;
			}
			if (st.act.equals("sitwith") && st.arrived && st.stage == 0) st.stage = 1;
			if (st.act.equals("sitwith") && p.position().distanceToSqr(pp.lastPos) > 0.01 && Life.now - pp.idleSince < 5) Life.end(st);
			if (st.act.equals("lounge")) { Lounge.think(st, gone); continue; }
			if (st.act.equals("campfire") && (gone || fight)) { Life.end(st); continue; }
			if (st.act.equals("fish") && (!pp.wasFishing || fight)) { Life.end(st); continue; }
			if (st.act.equals("shelter") && (!level.isRaining() || fight)) { Life.end(st); continue; }
			if (st.act.equals("come") && st.arrived) { Life.end(st); Life.gesture(st.f, "hop", 12, p.getId()); }
			if (st.act.equals("wander") && st.arrived) { st.arrived = false; st.actUntil = Math.min(st.actUntil, Life.now + 60); }
		}
		if (!idle) return;

		boolean onCushion = p.getVehicle() instanceof net.minecraft.world.entity.decoration.Cushion;   // (you've sat down: they join you)
		for (Life.S st : crew) {
			if (!Life.free(st) || st.scene != null) continue;
			double r = ThreadLocalRandom.current().nextDouble();
			// (3.5t, the owner: "followers should only sleep at night if the player has been idle for several minutes ... they constantly
			//  repeat that they are going to rest and lay down and then get up again")
			if (night && safe && Life.now - pp.idleSince > SLEEP_AFTER && Life.now >= st.noSleepUntil && canSleep(st)) {
				if (r < 0.05) turnIn(level, p, st, crew);               // (one after another, not all at once)
				continue;                                               // (winding down: nothing else is started)
			}
			if ((r < 0.018 || onCushion && r < 0.14) && Cushions.sits(st) && !Duel.sitLocked(p) && (onCushion || Habits.may(st, "sit"))) {                 // a cushion, first
				var cu = Cushions.free(level, p.position(), onCushion ? 8 : 6, crew);
				if (cu != null) { Habits.did(st, "sit"); Life.begin(st, "seat", onCushion ? 0 : 1200); st.cushion = cu; st.seatKind = "cushion"; Life.go(st, cu, 1.5, 0.7); continue; }   // (a cushion isn't walked into: it's mounted from beside it)
			}
			if (onCushion) continue;
			if (r < 0.012) {                                                         // a wander
				Vec3 to = near(level, p.position(), 2.5, 5);
				if (to != null && Habits.may(st, "wander")) { Habits.did(st, "wander"); Life.begin(st, "wander", 200); Life.go(st, to, 0.8, 0.6); }
			} else if (r < 0.018 && !Duel.sitLocked(p) && !st.r.kind.equals("float") && !st.r.kind.equals("fish") && !st.r.kind.equals("serpent")) {   // a seat
				SeatSpot spot = seat(level, p.blockPosition(), 6);
				if (spot != null && !taken(crew, spot.pos()) && Cushions.sitter(level, spot.pos(), st.f) == null && Habits.may(st, "sit")) {
					Habits.did(st, "sit"); Life.begin(st, "seat", 1200);
					st.seatKind = spot.kind().equals("ledge") ? "ground" : spot.kind(); st.edge = !Float.isNaN(spot.yaw()); st.seatYaw = spot.yaw();
					Life.go(st, spot.pos(), 0.5, 0.7);
				}
			} else if (r < 0.021 && st.r.naps() && Life.now - pp.idleSince > 1200 && sunny(level, st.f.blockPosition()) && Habits.may(st, "nap")) {   // a nap in the sun
				Habits.did(st, "nap");
				Life.begin(st, "nap", 900);
				st.stage = 1;
				Life.say(st, "sun", null, false);
				Life.lie(st, 2);
			} else if (r < 0.0235 && st.r.j.has("moves")) {                            // 3.4e: one of its own idle moves (the Keeper's weaving, its wings)
				if (Habits.may(st, "moves")) { Habits.did(st, "moves"); move(st); }
			}
		}
		// a thought aloud
		int gap = pp.chatter == 2 ? 500 : 1400;
		if (pp.chatter > 0 && Life.now - pp.lastChatter > gap && Life.chance(0.04)) {
			if (Life.chance(0.45) && Hearts.thought(p, crew)) { pp.lastChatter = Life.now; return; }
			Life.S st = Life.pick(crew.stream().filter(s -> !Life.busy(s) && s.scene == null && s.lying == 0).toList());
			if (st != null && Life.say(st, "idle", null, false)) {
				pp.lastChatter = Life.now;
				if (Life.chance(0.5)) Life.gesture(st.f, Life.chance(0.5) ? "tilt" : "nod", 16, -1);
			}
		}
	}

	// ================================================================ 3.5p NIGHTTIME BED SLEEPING & SAFE GROUND NAP
	static boolean isNight(ServerLevel level) {
		if (!level.dimension().identifier().getPath().equals("overworld")) return false;
		long t = level.getDefaultClockTime() % 24000L;
		return t >= 12500L && t < 23500L;
	}

	static boolean isSafe(ServerLevel level, ServerPlayer p) {
		return level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(12), e -> e instanceof Enemy && e.isAlive()).isEmpty();
	}

	static boolean fitsOnBed(Life.S st) {
		String k = st.r.kind;
		if (k.equals("float") || k.equals("fish") || k.equals("serpent")) return false;
		// Skip towering/oversized followers that wouldn't physically fit on a normal bed
		if ("kw".equals(st.r.key) || "bloo".equals(st.r.key) || "sovereign".equals(st.r.key) || "lightbringer".equals(st.r.key)) return false;
		return st.f.getBbWidth() <= 1.15f && st.f.getBbHeight() <= 2.2f;
	}

	static boolean canSleep(Life.S st) { if (Footwear.swapping(st.f) || Barefoot.posed(st.f)) return false;          /* (8.0, the owner: "Emma fell asleep mid sock change") */
		String k = st.r.kind;
		return !k.equals("float") && !k.equals("fish") && !k.equals("serpent");
	}

	/** to bed: one near that it fits and nobody has, else down where it stands */
	private static void turnIn(ServerLevel level, ServerPlayer p, Life.S st, List<Life.S> crew) {
		BlockPos bed = fitsOnBed(st) ? findFreeBed(level, p.blockPosition(), 10, crew) : null;
		if (bed != null && level.isRainingAt(bed.above())) bed = null;
		if (bed == null && level.isRainingAt(st.f.blockPosition().above())) return;               // (never fall asleep outdoors in open rain!)
		long night = level.getDefaultClockTime() / 24000L;
		boolean say = st.owner != null && Bonds.of(p.getUUID(), st.r.key).lastBedSay != night;       // (good night, once a night)
		if (say) Bonds.of(p.getUUID(), st.r.key).lastBedSay = night;
		if (say) Life.sayText(st, bed != null ? bedSleepLine(st.r) : groundNightNapLine(st.r), Chatter.Kind.REACT);
		if (bed != null) {
			Direction facing = level.getBlockState(bed).getValue(BedBlock.FACING);
			Life.begin(st, "bednap", 0);
			st.bedPos = bed;
			Life.go(st, Vec3.atBottomCenterOf(bed.relative(facing.getOpposite())).add(0, 0.1, 0), 1.6, 0.72);
		} else {
			Life.begin(st, "sleep", 0);
			st.stage = 1;
			Life.lie(st, (st.r.kind.equals("biped") || st.r.kind.equals("robe")) && roomToLie(level, st) ? 1 : 2);
		}
	}

	static BlockPos findFreeBed(ServerLevel level, BlockPos center, int r, List<Life.S> crew) {
		BlockPos best = null; double bd = 1e9;
		for (BlockPos bp : BlockPos.betweenClosed(center.offset(-r, -2, -r), center.offset(r, 2, r))) {
			BlockState bs = level.getBlockState(bp);
			if (!(bs.getBlock() instanceof BedBlock) || bs.getValue(BedBlock.PART) != BedPart.HEAD || bs.getValue(BedBlock.OCCUPIED)) continue;
			if (!level.getBlockState(bp.above()).getCollisionShape(level, bp.above()).isEmpty()) continue;
			Direction facing = bs.getValue(BedBlock.FACING);
			BlockPos foot = bp.relative(facing.getOpposite());
			if (!level.getBlockState(foot.above()).getCollisionShape(level, foot.above()).isEmpty()) continue;
			boolean claimed = false;
			for (Life.S o : crew) if (bp.equals(o.bedPos) || foot.equals(o.bedPos)) { claimed = true; break; }
			// 4.1e: Also check ALL followers (including at-home residents sleeping/napping) so small pets like Nia never clip into a sleeping follower!
			if (!claimed) {
				Vec3 hc = Vec3.atCenterOf(bp), fc = Vec3.atCenterOf(foot);
				for (Life.S o : Life.STATES.values()) {
					if (o.f.level() != level || o.f.isRemoved()) continue;
					if (bp.equals(o.bedPos) || foot.equals(o.bedPos)) { claimed = true; break; }
					if (o.lying != 0 && (o.f.position().distanceToSqr(hc) < 1.8 * 1.8 || o.f.position().distanceToSqr(fc) < 1.8 * 1.8)) { claimed = true; break; }
				}
			}
			if (!claimed) for (Rooms.Live o : Rooms.LIVE.values()) if (o.host != null && o.host.level() == level && (o.task.equals("sleep") || o.task.equals("ac:nap")) && (bp.equals(o.at) || foot.equals(o.at))) { claimed = true; break; }
			if (claimed) continue;
			double d = bp.distSqr(center);
			if (d < bd) { bd = d; best = bp.immutable(); }
		}
		return best;
	}

	static void settleOnBed(ServerLevel level, Life.S st, BlockState bs) {
		Direction head = bs.getValue(BedBlock.FACING), foot = head.getOpposite();
		boolean flat = st.r.kind.equals("biped") || st.r.kind.equals("robe");
		// (3.5t: flat on its back, the body is centred on where it lies (Anim), so it lies on the middle of the whole bed: it was put
		//  by its feet, a guess for every height, and hung off one end. A pet curls up by the pillow.)
		double k = flat ? 0.5 : 0.25;
		Vec3 pos = new Vec3(st.bedPos.getX() + 0.5 + foot.getStepX() * k, st.bedPos.getY() + 0.5625, st.bedPos.getZ() + 0.5 + foot.getStepZ() * k);
		float yaw = foot.toYRot();
		st.f.teleportTo(pos.x, pos.y, pos.z);
		st.f.setYRot(yaw); st.f.setYHeadRot(yaw); st.f.setYBodyRot(yaw);
		st.stage = 1;
		Life.lie(st, flat ? 1 : 2);
	}

	/** level floor and no wall, a block each way along its facing */
	private static boolean roomToLie(ServerLevel level, Life.S st) {
		double rad = Math.toRadians(st.f.getYRot());
		for (double d : new double[] { -0.9, 0.9 }) {
			BlockPos bp = BlockPos.containing(st.f.getX() - Math.sin(rad) * d, st.f.getY() + 0.1, st.f.getZ() + Math.cos(rad) * d);
			if (!level.getBlockState(bp).getCollisionShape(level, bp).isEmpty() || !level.getBlockState(bp.below()).isFaceSturdy(level, bp.below(), Direction.UP)) return false;
		}
		return true;
	}

	private static String bedSleepLine(Roster.F r) {
		return switch (r.key) {
			case "fract" -> "(it folds up where it is, and leaves one lamp on)";
			case "galax" -> "Hwaaah. Goo... (it is asleep already)";
			case "vivi" -> "Closing my eyes. I'm not asleep. I'm UNAVAILABLE.";
			case "allie" -> "Hero nap! In the BOOTS! ...Okay, no boots!";
			case "zib" -> "Closing my eyes. If anything beeps, wake me.";
			case "steve" -> "setting spawn";
			case "emerson" -> "Only for a minute. Wake me if anyone calls.";
			case "axel" -> "Dibs! Oh, it's bouncy! Oh, I'm asleep.";
			case "gameboy" -> "SAVE POINT FOUND! ZZZ...";
			case "aristo" -> "A mattress. Civilization. Nobody speak to me.";
			case "axiom" -> "I WILL LIE BESIDE IT.";
			case "patch" -> "It's so SOFT! I'm going to leave a leg out!";
			case "emma" -> "Ooh, a real bed! I'm totally stealing a quick snooze while it's quiet...";
			case "leo" -> "Bed is open. Resting briefly.";
			case "cecil" -> "Dibs on the bed! Wake me if anything cool happens, kid...";
			case "celi" -> "Not passing up an actual mattress. Night.";
			case "pearlq" -> "Oh, bless this soft mattress — my old sea legs thank you, hon...";
			case "tul" -> "A dry bunk on a quiet night! Wake the captain if a squall blows in...";
			case "pearl" -> "I'll take the bottom bunk. I can't REACH the top bunk.";
			case "vexis" -> "A bed. For one. They make them for ONE.";
			case "omega" -> "A brief rest upon this bed. The night is still.";
			case "pistachio" -> "Oh, how wonderfully tidy — I'll just rest my eyes a moment...";
			case "ashur" -> "Hah, soft enough. Catching a quick wink while the night's quiet.";
			case "ava" -> "How peaceful... I'll just drift off for a little while.";
			case "capshun" -> "*Claims the bed immediately.* Narrator's note: he earned this nap.";
			case "kettle" -> "Ooh, bouncy bed!! Nighty-night!";
			case "demo" -> "Heh. Free bed? Yeah, I'm taking it. Don't wake me for nothing.";
			case "chef" -> "Ah, a proper bed! Dreaming of tomorrow's breakfast already...";
			case "dennis" -> "Better than a mine bunk. Night.";
			case "neighbor" -> "Nothing like a soft pillow to end the evening on a quiet note...";
			case "keeper" -> "A gentle bed beneath the quiet stars... resting the weave a while.";
			case "glitch" -> "\"SL33P_M0D3.3X3: B3D_F0UND... ZZZ\"";
			case "bender" -> "(hops lightly onto the bed, turns in a circle twice, and curls up fast asleep)";
			case "henry" -> "(Henry claims the dead center of the bed, tucks his paws, and purrs himself to sleep)";
			case "nia" -> "(Nia curls into a tidy ball on the pillow, bell going completely still)";
			case "gdoodle" -> "(tucks her golden beak beneath a wing on the bed and drifts off softly)";
			case "bones" -> "(curls quietly beside the pillow, fins resting)";
			case "gem" -> "-_-";
			case "kw" -> "(goes motionless in the dark, static ticking low and cold)";
			default -> r.animal() ? "(curls up snugly on the bed and drifts off to sleep)" : "Think I'll catch a quick nap on this bed while it's quiet...";
		};
	}

	private static String groundNightNapLine(Roster.F r) {
		return switch (r.key) {
			case "fract" -> "(it lies down flat, like a window on the grass)";
			case "galax" -> "Goo! (the ground! Its bed is the GROUND!)";
			case "vivi" -> "On the ground, darling? I've done it before. I know which rock's a pillow.";
			case "allie" -> "The whole ground's my bed! It's got a ROOT in it!";
			case "zib" -> "I have slept on asteroids. This one has grass.";
			case "steve" -> "no bed. ok";
			case "emerson" -> "The deck was harder. Good night, all.";
			case "axel" -> "I've made a pile! Everybody in the pile!";
			case "gameboy" -> "SLEEP MODE. WAKE ON: YOU.";
			case "aristo" -> "On the ground. Under the sky. If my tailor could see me.";
			case "axiom" -> "STANDBY. ONE EYE OPEN.";
			case "patch" -> "I'm coming apart now. Good night!";
			case "emma" -> "Whew, it's safe and quiet out here... just gonna rest my eyes for a sec...";
			case "leo" -> "Safe here. Light rest.";
			case "cecil" -> "Yeah, looks safe enough — stretching out right here for a bit...";
			case "celi" -> "No monsters around? Cool, I'm crashing right here for five minutes.";
			case "apo" -> "Hardly a featherbed, yet the night is peaceful enough for a brief repose.";
			case "pearlq" -> "Slept on harder decks than this, sweetheart... wake me if you move on.";
			case "tul" -> "Safe harbor for the night — catching forty winks right here, mate.";
			case "pearl" -> "Closin' up for the night. Wake me if there's a customer.";
			case "vexis" -> "I shall switch myself off. ...Sleep. I shall SLEEP. I keep forgetting that I come back on.";
			case "omega" -> "The perimeter is calm. I shall rest where I stand.";
			case "pistachio" -> "Everything seems quite safe... just a tiny little catnap right here...";
			case "ashur" -> "Night's calm. Lying back for a quick snooze — holler if trouble shows.";
			case "ava" -> "The night air feels so calm and safe... resting here beside you.";
			case "capshun" -> "*Lies down dramatically.* Intermission: safe nighttime power-nap.";
			case "kettle" -> "Ooh, sleepy time! Just gonna lie down right here... zzz...";
			case "demo" -> "No monsters, no noise... fine, I'll shut my eyes right here.";
			case "chef" -> "Quiet night — gonna rest my feet right here for a spell...";
			case "dennis" -> "Coast is clear, so I'm banking some sleep right here.";
			case "neighbor" -> "Quiet night like this calls for a gentle little snooze right here...";
			case "lightbringer" -> "All is safe beneath the night sky. I shall rest a brief watch.";
			case "sovereign" -> "QUIET GROUND. SAFE NIGHT. I WILL WAIT FOR MORNING.";
			case "keeper" -> "Resting right here in the stillness while the night holds safe...";
			case "bloo" -> "Safe night. Sleep here. Hrn.";
			case "glitch" -> "\"1DL3_N1GHT_D3T3CT3D: ST4NDBY_M0D3...\"";
			case "bender" -> "(circles once in the grass and curls up right beside you for the night)";
			case "henry" -> "(Henry loafs quietly in the dark and drifts off to sleep)";
			case "nia" -> "(Nia curls up softly in the quiet night, purring herself to sleep)";
			case "gdoodle" -> "(settles her golden feathers down on the ground and tucks her head under a wing)";
			case "bones" -> "(settles gently near the ground, fins drifting slowly as he dozes)";
			case "kw" -> "(coils into stillness, a faint cold crackle along his edges)";
			case "gem" -> "-_-";
			default -> r.animal() ? "(curls up right where it is and drifts off in the quiet night)" : "Looks safe and quiet tonight — gonna rest my eyes right here...";
		};
	}

	// ================================================================ 3.5p SEAT AWARENESS (CUSHION / SLAB / STAIR / GROUND)
	static void saySeat(Life.S st, boolean must) {
		if (!must && Life.now - st.lastSay < 80) return;
		if ("stair".equals(st.seatKind)) {
			Life.say(st, "seat", null, must);
			return;
		}
		String line = switch (st.seatKind) {
			case "cushion" -> cushionSeatLine(st.r);
			case "slab" -> slabSeatLine(st.r);
			default -> groundSeatLine(st.r);
		};
		Life.sayText(st, line, Chatter.Kind.IDLE);
	}

	private static String cushionSeatLine(Roster.F r) {
		return switch (r.key) {
			case "fract" -> "(it settles into the soft, and the soft turns seven colors)";
			case "galax" -> "Oooh! Boing! (sooooft!)";
			case "vivi" -> "Ooh! It gives! Like a customer!";
			case "allie" -> "PLOOF! It's a cloud that gave UP!";
			case "zib" -> "It is soft! It is a TRAP! ...It is a very nice trap.";
			case "steve" -> "soft block";
			case "emerson" -> "Now, that's kind on old knees.";
			case "axel" -> "It's a leaf pile that doesn't ESCAPE!";
			case "gameboy" -> "COMFY TILE! +5!";
			case "aristo" -> "A cushion! At last, somebody understands me.";
			case "axiom" -> "I HAVE FLATTENED IT. IT IS STILL MINE.";
			case "patch" -> "It's got stuffing! I've got stuffing! We're COUSINS!";
			case "emma" -> "Ooh, this cushion is SO comfy! Best seat in the whole place!";
			case "leo" -> "Soft cushion. Good seat.";
			case "cecil" -> "Aw yeah, an actual cushion! Now this is VIP seating right here.";
			case "celi" -> "Okay, dibs on this cushion — way better than sitting on cold stone.";
			case "apo" -> "A proper cushion at last. How refreshingly civilized.";
			case "pearlq" -> "Ooh, bless this soft cushion, sweetheart — my knees thank you!";
			case "tul" -> "Ha! Plush as the captain's own quarters! Fine cushion, mate!";
			case "pearl" -> "Ohh, now THAT'S a cushion. What'd they charge ya? No, don't tell me. I'll cry.";
			case "vexis" -> "Its entire purpose is softness. Whoever thought of this should have had the fleet.";
			case "fishy" -> "Oh, what a splendidly plush cushion! Terribly comfortable!";
			case "omega" -> "A soft cushion. Even I will not decline a moment's comfort.";
			case "pistachio" -> "Oh, how wonderfully soft this cushion is! Simply delightful!";
			case "ashur" -> "Hah — soft cushion! Not bad at all when you're off your feet.";
			case "ava" -> "Mm, this cushion is so soft and cozy... thank you.";
			case "capshun" -> "*Sinks happily into the cushion.* Five-star seating. Would sit again.";
			case "kettle" -> "Ooh, squishy cushion!! Comfy, comfy!";
			case "demo" -> "Heh. Nice cushion. Yeah, I'm claiming this one.";
			case "chef" -> "Ah, a plush cushion! Just what a hardworking chef needs!";
			case "dennis" -> "Sturdy cushion — beats sitting on gravel. I approve.";
			case "neighbor" -> "Well now, that's a mighty soft cushion right there!";
			case "lightbringer" -> "A gentle cushion to rest upon. Most welcoming.";
			case "sovereign" -> "A SOFT CUSHION. I WILL REST HERE A WHILE.";
			case "keeper" -> "Softly woven cushion... a lovely place to pause.";
			case "bloo" -> "Soft cushion. Good. Hrn.";
			case "glitch" -> "\"CUSH10N_S34T.3X3: C0MF0RT_100%!\"";
			case "bender" -> "(hops right onto the soft cushion and wags his tail contentedly)";
			case "henry" -> "(Henry kneads the cushion twice and settles down like royalty)";
			case "nia" -> "(Nia curls up neatly on the soft cushion, purring)";
			case "gdoodle" -> "(fluffs her gold feathers onto the plush cushion with a happy little honk)";
			case "bones" -> "(settles happily over the soft cushion with a pleased blub)";
			case "kw" -> "(perches on the cushion, watching the room with cold, quiet static)";
			case "gem" -> ":3";
			default -> r.animal() ? "(settles comfortably onto the soft cushion)" : "Ooh, nice soft cushion! Way comfier than bare ground.";
		};
	}

	private static String slabSeatLine(Roster.F r) {
		return switch (r.key) {
			case "fract" -> "(it folds its wings, and hangs just over the seat)";
			case "galax" -> "Ba! (a seat! It goes round on it)";
			case "vivi" -> "I'll sit. It's worth more now.";
			case "allie" -> "A hero's perch! It's very LOW!";
			case "zib" -> "A seat, cut exactly in half. Who has the rest?";
			case "steve" -> "half block";
			case "emerson" -> "Good stone. It's still warm from the sun.";
			case "axel" -> "Sit! Sit! I'll swing my legs!";
			case "gameboy" -> "SITTING ON A HALF BLOCK. ADVANCED TECHNIQUE.";
			case "aristo" -> "It's hard. It's cold. I'm being brave.";
			case "axiom" -> "LOAD-BEARING SLAB. CONFIRMED.";
			case "patch" -> "I used to BE one of these!";
			case "emma" -> "Ooh, a nice low slab! Perfect height for kicking my feet!";
			case "leo" -> "Good slab. Solid perch.";
			case "cecil" -> "Eh, a slab works fine — I can make any ledge look good.";
			case "celi" -> "Grabbing this slab for a breather — don't move too fast.";
			case "apo" -> "A modest slab, though tidy enough to sit upon.";
			case "pearlq" -> "A sturdy slab's all an old sailor needs to rest her feet, hon.";
			case "tul" -> "A fine ledge to perch on while the tide turns!";
			case "pearl" -> "Good solid slab! Rustic! I'd say 'rustic'.";
			case "vexis" -> "This stone is at sitting height. I doubt that is an accident. I choose to think it is a kindness.";
			case "fishy" -> "A neat little slab — quite tidy for a brief sit!";
			case "omega" -> "A flat slab suffices for a short pause.";
			case "pistachio" -> "Oh, a very neat little slab! Just right for resting a moment.";
			case "ashur" -> "Solid slab — good enough to kick back on.";
			case "ava" -> "This little slab makes a peaceful spot to sit.";
			case "capshun" -> "*Takes a seat on the slab.* Classic ledge-sitting pose unlocked.";
			case "kettle" -> "Hopped right onto this slab! Nice view from here!";
			case "demo" -> "Slab's a seat if you're not picky. Works for me.";
			case "chef" -> "Quick sit on the slab — gotta rest the legs between courses!";
			case "dennis" -> "Flat slab, good vantage point. I'll take it.";
			case "neighbor" -> "Nice little slab to sit and watch the world go by!";
			case "lightbringer" -> "A steady slab upon which to pause and reflect.";
			case "sovereign" -> "A FIRM LEDGE. IT WILL DO.";
			case "keeper" -> "Resting a moment upon this quiet slab.";
			case "bloo" -> "Good slab. Hrn.";
			case "glitch" -> "\"SL4B_S34T_L0CK3D.\"";
			case "bender" -> "(hops neatly onto the slab and sits up tall, ears perked)";
			case "henry" -> "(Henry perches tidily on the slab, tail wrapped around his paws)";
			case "nia" -> "(Nia hops onto the slab and sits neatly, bell chiming once)";
			case "gdoodle" -> "(settles neatly onto the slab, gold feathers gleaming)";
			case "bones" -> "(hovers comfortably right over the slab)";
			case "kw" -> "(perches heavily on the slab with a quiet crackle)";
			case "gem" -> ":)";
			default -> r.animal() ? "(settles neatly onto the slab)" : "Nice little slab to take a breather on.";
		};
	}

	private static String groundSeatLine(Roster.F r) {
		return switch (r.key) {
			case "fract" -> "(it dips its light to whoever is already there)";
			case "galax" -> "Ba! (hi! Shove up!)";
			case "vivi" -> "Is this seat taken? It's taken. It's MINE.";
			case "allie" -> "Team meeting! On the FLOOR!";
			case "zib" -> "Requesting permission to sit. Granted. By me.";
			case "steve" -> "(he sits. His legs go straight out)";
			case "emerson" -> "I'll join you. Mind the cloak.";
			case "axel" -> "Grass break! Best kind of break!";
			case "gameboy" -> "PAUSED TOGETHER!";
			case "aristo" -> "The ground, again. We're becoming friends.";
			case "axiom" -> "LOWERING. MIND THE LEGS.";
			case "patch" -> "Heap TIME!";
			case "emma" -> "Sitting right here with you! Always nice to take a little breather together.";
			case "leo" -> "Sitting here. Ready when you are.";
			case "cecil" -> "Kicking back right here — take your time, kid.";
			case "celi" -> "Alright, sitting down for a minute. Don't expect me to stay still forever.";
			case "apo" -> "Very well, I shall take a seat beside you.";
			case "pearlq" -> "I'll gladly sit a spell right beside you, sweetheart.";
			case "tul" -> "Dropping anchor right beside ye, mate!";
			case "pearl" -> "Shove over, sweetheart. My feet are killin' me. They're all the way down there.";
			case "vexis" -> "You have sat down. I will also sit down. Look at us. Nobody has given an order.";
			case "fishy" -> "How pleasant! I'll gladly sit right here with you.";
			case "omega" -> "I shall rest here beside you until we move on.";
			case "pistachio" -> "How lovely — I'll sit right here and keep you company!";
			case "ashur" -> "Taking five right here. Say when we're moving.";
			case "ava" -> "I'm happy to sit quietly right beside you.";
			case "capshun" -> "*Takes a seat beside the protagonist.* Cozy pause beat.";
			case "kettle" -> "Plop! Sitting right beside you!";
			case "demo" -> "Fine, sitting down. Wake me when something exciting happens.";
			case "chef" -> "Resting the legs right here — good time to plan dinner!";
			case "dennis" -> "Sitting tight right here. All good.";
			case "neighbor" -> "Happy to sit a spell with you, neighbor!";
			case "lightbringer" -> "I shall rest here at your side.";
			case "sovereign" -> "I WILL REST BESIDE YOU. SPEAK WHEN WE GO.";
			case "keeper" -> "Pausing here beside you — the threads can wait a breath.";
			case "bloo" -> "Sit here. Good. Hrn.";
			case "glitch" -> "\"S1T_M0D3: 3NG4G3D!\"";
			case "bender" -> "(plops down happily right at your side, tail sweeping the ground)";
			case "henry" -> "(Henry sits gracefully right beside you and tucks his tail)";
			case "nia" -> "(Nia sits neatly by your feet with a soft purr)";
			case "gdoodle" -> "(settles down beside you with a contented golden honk)";
			case "bones" -> "(settles calmly right beside you with a gentle blub)";
			case "kw" -> "(lowers himself beside you with a quiet hum of static)";
			case "gem" -> ":)";
			default -> r.animal() ? "(sits down comfortably right beside you)" : "Taking a quick breather right here beside you.";
		};
	}

	/** 3.4e: one of its own idle moves (roster "moves": gesture, ticks, particle, count, a line, the particles' height) */
	static boolean move(Life.S st) {
		if (!st.r.j.has("moves")) return false;
		var mv = st.r.j.getAsJsonArray("moves");
		var m = mv.get(ThreadLocalRandom.current().nextInt(mv.size())).getAsJsonArray();
		Life.gesture(st.f, m.get(0).getAsString(), m.get(1).getAsInt(), -1);
		if (m.size() > 2 && !m.get(2).getAsString().isEmpty())
			Life.at(st.f, "particle minecraft:" + m.get(2).getAsString() + " ~ ~" + String.format(java.util.Locale.ROOT, "%.2f", m.size() > 5 ? m.get(5).getAsDouble() : st.f.getBbHeight() * 0.9)
				+ " ~ 0.5 0.4 0.5 0.01 " + (m.size() > 3 ? m.get(3).getAsInt() : 8));
		if (m.size() > 4 && !m.get(4).getAsString().isEmpty() && Life.chance(0.4)) Life.say(st, m.get(4).getAsString(), null, false);
		return true;
	}

	/** a standable spot near c (a random one) */
	static Vec3 near(ServerLevel level, Vec3 c, double min, double max) {
		ThreadLocalRandom rng = ThreadLocalRandom.current();
		for (int i = 0; i < 8; i++) {
			double a = rng.nextDouble(Math.PI * 2), d = min + rng.nextDouble(max - min);
			BlockPos b = BlockPos.containing(c.x + Math.cos(a) * d, c.y, c.z + Math.sin(a) * d);
			for (int dy = 2; dy >= -2; dy--) {
				BlockPos at = b.above(dy);
				if (level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP)
					&& level.getBlockState(at).getCollisionShape(level, at).isEmpty() && level.getBlockState(at.above()).getCollisionShape(level, at.above()).isEmpty()
					&& level.getFluidState(at).isEmpty())
					return Vec3.atBottomCenterOf(at);
			}
		}
		return null;
	}

	/** a bottom slab or an upright stair near c, with room above: where to sit + what kind of seat it is */
	static SeatSpot seat(ServerLevel level, BlockPos c, int r) {
		SeatSpot best = null; double bd = 1e9;
		for (BlockPos b : BlockPos.betweenClosed(c.offset(-r, -2, -r), c.offset(r, 2, r))) {
			BlockState s = level.getBlockState(b);
			boolean isSlab = s.getBlock() instanceof SlabBlock && s.getValue(SlabBlock.TYPE) == SlabType.BOTTOM;
			boolean isStair = s.getBlock() instanceof StairBlock && s.getValue(StairBlock.HALF) == Half.BOTTOM;
			// (or up on a block that stands by itself, with its legs over the side)
			boolean isLedge = !isSlab && !isStair && b.getY() == c.getY() && s.isCollisionShapeFullBlock(level, b) && !s.hasBlockEntity() && s.isFaceSturdy(level, b, net.minecraft.core.Direction.UP);
			if ((!isSlab && !isStair && !isLedge) || !level.getBlockState(b.above()).getCollisionShape(level, b.above()).isEmpty()) continue;
			double d = b.distSqr(c) + (isLedge ? 12 : 0);
			if (d < 4 || d > bd) continue;
			net.minecraft.core.Direction out = null; double od = 1e9;                                 // (the side it'd face: open, and toward you if there's a choice)
			for (net.minecraft.core.Direction q : net.minecraft.core.Direction.Plane.HORIZONTAL) {
				if (isStair && q != s.getValue(StairBlock.FACING).getOpposite() || !level.getBlockState(b.relative(q)).getCollisionShape(level, b.relative(q)).isEmpty() || !level.getBlockState(b.relative(q).above()).getCollisionShape(level, b.relative(q).above()).isEmpty()) continue;
				double w = b.relative(q).distSqr(c); if (w < od) { od = w; out = q; }
			}
			if (isLedge && (out == null || !level.getBlockState(b.above(2)).getCollisionShape(level, b.above(2)).isEmpty())) continue;
			bd = d;
			double f = out == null ? 0 : isStair ? 0.2 : 0.26;
			best = new SeatSpot(new Vec3(b.getX() + 0.5 + (out == null ? 0 : out.getStepX() * f), b.getY() + (isLedge ? 1 : 0.5), b.getZ() + 0.5 + (out == null ? 0 : out.getStepZ() * f)), isSlab ? "slab" : isStair ? "stair" : "ledge", out == null ? Float.NaN : out.toYRot());
		}
		return best;
	}

	static boolean taken(List<Life.S> crew, Vec3 seat) {
		for (Life.S o : crew) if (o.act.equals("seat") && o.moveTo != null && o.moveTo.distanceToSqr(seat) < 0.5) return true;
		return false;
	}

	static boolean sunny(ServerLevel level, BlockPos at) {
		long t = level.getDefaultClockTime() % 24000L;
		return t > 1000 && t < 11000 && !level.isRaining() && level.canSeeSky(at.above()) && !level.getBlockState(at.below()).is(BlockTags.ICE);
	}
}
