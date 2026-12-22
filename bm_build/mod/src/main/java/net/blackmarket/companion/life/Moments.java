package net.blackmarket.companion.life;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 3.5p: EXTRA FOLLOWER LIFE MOMENTS (Features #3-#6):
 *   #3 PLAY FETCH         toss a Stick/Bone or throw a Snowball -> playful followers chase it, scoop it up, and trot it back!
 *   #4 CAMPFIRE TALES     resting by a lit campfire at night with 2+ followers -> cozy 3-beat stories & 8-bit lullabies!
 *      RAIN SHELTER       rain-haters step under nearby roofs/trees during storms; rain-lovers splash happily!
 *   #5 BOSS BATTLE CRIES  opening boss war cry, 50%-HP hype callout, and celebratory victory sparks!
 *   #6 GOLDEN HOUR        sunrise & sunset reflections when standing still under an open Overworld sky!
 */
final class Moments {
	private Moments() {}

	private static final Set<String> PLAYFUL = Set.of(
		"bender", "gdoodle", "henry", "nia", "bloo", "emma", "celi", "ava", "capshun"
	);

	static final class MState {
		// #3 Play Fetch
		int lastFetchBond = -10000;
		UUID trackedSnowball;
		Vec3 snowballPos;
		// #4 Campfire Tales
		int lastTale = -10000;
		int taleStep = -1;
		int taleNext = 0;
		int taleKind = 0; // 0=generic, 1=tullius, 2=gem, 3=emma_celi, 4=chef
		TamableAnimal taleA, taleB;
		// #5 Boss Battle Cries
		UUID bossId;
		boolean bossHalfSaid;
		int lastBossCry = -10000;
		// #6 Golden Hour
		long lastSunriseDay = -1;
		long lastSunsetDay = -1;
	}

	private static final Map<UUID, MState> STATE = new HashMap<>();

	private static MState of(UUID id) { return STATE.computeIfAbsent(id, u -> new MState()); }

	static void tick(ServerPlayer p, Life.P pp, List<Life.S> crew, boolean fight) {
		if (!(p.level() instanceof ServerLevel level)) return;
		MState ms = of(p.getUUID());
		tickPlayFetch(level, p, ms, crew, fight);
		tickCampfireTales(level, p, pp, ms, crew, fight);
		if (Life.now % 20 == 0) tickRainBehavior(level, p, pp, crew, fight);
		if (Life.now % 10 == 0) tickBossCries(level, p, ms, crew);
		if (Life.now % 40 == 0) tickGoldenHour(level, p, pp, ms, crew, fight);
	}

	// ================================================================ #3 PLAY FETCH (STICK / BONE / SNOWBALL)
	private static void tickPlayFetch(ServerLevel level, ServerPlayer p, MState ms, List<Life.S> crew, boolean fight) {
		// 1. Advance active playfetch followers
		for (Life.S st : crew) {
			if (!st.act.equals("playfetch")) continue;
			if (fight) { Life.end(st); continue; }
			if (st.stage == 0) {
				// Chasing a tossed Stick/Bone ItemEntity
				ItemEntity it = st.fetching;
				if (it != null) {
					if (!it.isAlive()) { Life.end(st); continue; }
					if (st.f.distanceToSqr(it) < 1.8 * 1.8) {
						st.carried = it.getItem().copy();
						it.discard();
						st.fetching = null;
						Life.carry(st.f, st.carried);
						st.stage = 1;
						st.actUntil = Life.now + 300;
						Life.go(st, p, 1.8, 1.30);
						Life.particles(st.f, "minecraft:happy_villager", 4);
					}
				} else if (st.arrived) {
					// Reached snowball landing spot!
					st.carried = new ItemStack(Items.SNOWBALL);
					Life.carry(st.f, st.carried);
					Life.particles(st.f, "minecraft:snowflake", 10);
					Life.gesture(st.f, st.r.animal() ? "pounce" : "hop", 18, -1);
					st.stage = 1;
					st.actUntil = Life.now + 300;
					Life.go(st, p, 1.8, 1.30);
				}
			} else if (st.arrived || st.f.distanceToSqr(p) < 2.4 * 2.4) {
				ItemStack ret = st.carried;
				st.carried = ItemStack.EMPTY;
				Life.carry(st.f, ItemStack.EMPTY);
				if (!ret.isEmpty()) {
					if (!p.getInventory().add(ret)) Life.give(p, ret);
					else p.level().playSound(null, p.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.45f, 1.45f);
				}
				st.lookId = p.getId(); st.lookUntil = Life.now + 50;
				Life.face(st.f, st.r, "happy", 70);
				Life.gesture(st.f, st.r.animal() ? "wag" : "hop", 26, p.getId());
				Life.particles(st.f, "minecraft:heart", 5);
				Life.sayText(st, fetchLine(st.r, ret));
				if (Life.now - ms.lastFetchBond >= 900) {
					ms.lastFetchBond = Life.now;
					Memory.gain(st, 2);
				}
				Life.end(st);
			}
		}

		if (fight) { ms.trackedSnowball = null; ms.snowballPos = null; return; }

		// 2. Track player-thrown Snowballs until they land
		if (ms.trackedSnowball != null) {
			var e = level.getEntity(ms.trackedSnowball);
			if (e instanceof Snowball sb && sb.isAlive()) {
				ms.snowballPos = sb.position();
			} else {
				Vec3 land = ms.snowballPos;
				ms.trackedSnowball = null;
				ms.snowballPos = null;
				if (land != null && land.distanceToSqr(p.position()) >= 4.0 && land.distanceToSqr(p.position()) <= 20 * 20) {
					Life.S runner = pickPlayful(crew, p);
					if (runner != null) {
						Life.begin(runner, "playfetch", 260);
						runner.fetching = null;
						Life.go(runner, land, 1.4, 1.35);
						Life.face(runner.f, runner.r, "happy", 60);
						Life.particles(runner.f, "minecraft:snowflake", 4);
					}
				}
			}
		} else {
			List<Snowball> sbs = level.getEntitiesOfClass(Snowball.class, p.getBoundingBox().inflate(18),
				sb -> sb.isAlive() && sb.getOwner() == p && sb.tickCount <= 12);
			if (!sbs.isEmpty()) {
				ms.trackedSnowball = sbs.get(0).getUUID();
				ms.snowballPos = sbs.get(0).position();
			}
		}

		// 3. Detect player-tossed single Stick or Bone on the ground
		if (Life.now % 10 != 0) return;
		for (ItemEntity it : level.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(14, 4, 14),
				e -> e.isAlive() && e.getOwner() == p && e.getAge() >= 8 && e.getAge() <= 140)) {
			ItemStack st = it.getItem();
			if (st.getCount() != 1 || (!st.is(Items.STICK) && !st.is(Items.BONE))) continue;
			if (it.distanceToSqr(p) < 2.5 * 2.5) continue;
			boolean already = false;
			for (Life.S s : crew) if (s.fetching == it) { already = true; break; }
			if (already) continue;
			Life.S runner = pickPlayful(crew, p);
			if (runner == null) return;
			Life.begin(runner, "playfetch", 280);
			runner.fetching = it;
			Life.go(runner, it, 1.0, 1.35);
			Life.face(runner.f, runner.r, "happy", 60);
			Life.gesture(runner.f, "hop", 14, -1);
			return;
		}
	}

	private static Life.S pickPlayful(List<Life.S> crew, ServerPlayer p) {
		List<Life.S> cands = new ArrayList<>();
		for (Life.S st : crew) {
			if (!Life.free(st) || st.scene != null || st.f.distanceTo(p) > 16) continue;
			if (PLAYFUL.contains(st.r.key) || st.r.animal()) cands.add(st);
		}
		return Life.pick(cands);
	}

	private static String fetchLine(Roster.F r, ItemStack item) {
		String what = item.is(Items.SNOWBALL) ? "snowball" : item.is(Items.BONE) ? "bone" : "stick";
		return switch (r.key) {
			case "gdoodle" -> "(drops the " + what + " from her beak and lets out a proud golden HONK!)";
			case "bender" -> "(proudly sets the " + what + " at your feet, tail going hard!)";
			case "henry" -> "(Henry drops the " + what + " at your feet, as if he'd hunted it himself)";
			case "nia" -> "(Nia trots back with the " + what + ", bell jingling proudly)";
			case "bones" -> "(drops the " + what + " with proud shark tooth marks and a happy blub)";
			case "gem" -> "(the Gem floats the " + what + " back to you on a ribbon of light: :D)";
			case "kw" -> "(holds the " + what + " out in a giant crackling claw)";
			case "bloo" -> "(sets the " + what + " at your feet. Hrn.)";
			case "emma" -> "Got it! Hehe, throw it further next time — I bet I can still catch it!";
			case "celi" -> "Boom, retrieved! What, didn't think I had the speed?";
			default -> r.animal()
				? "(proudly brings the " + what + " right back to your feet)"
				: "Got the " + what + "! Want to toss it again?";
		};
	}

	// ================================================================ #4A CAMPFIRE TALES (NIGHT, 2+ FOLLOWERS)
	private static void tickCampfireTales(ServerLevel level, ServerPlayer p, Life.P pp, MState ms, List<Life.S> crew, boolean fight) {
		if (ms.taleStep >= 0) {
			if (fight || pp.sleeping || Life.now - pp.idleSince < 40) { ms.taleStep = -1; ms.taleA = ms.taleB = null; return; }
			if (Life.now < ms.taleNext) return;
			Life.S a = findByHost(crew, ms.taleA), b = findByHost(crew, ms.taleB);
			if (a == null || b == null) { ms.taleStep = -1; ms.taleA = ms.taleB = null; return; }
			runTaleBeat(p, ms, a, b);
			return;
		}
		if (fight || pp.sleeping || Life.now % 40 != 0) return;
		if (Life.now - ms.lastTale < 7200 || Life.now - pp.idleSince < 340) return;
		long tod = level.getDefaultClockTime() % 24000L;
		if (tod < 12500L) return;
		BlockPos fire = findLitCampfire(level, p.blockPosition(), 7);
		if (fire == null) return;
		Vec3 fc = Vec3.atBottomCenterOf(fire);
		List<Life.S> verbal = new ArrayList<>();
		Life.S gem = null;
		for (Life.S st : crew) {
			if (st.f.distanceToSqr(fc) > 7 * 7 || st.scene != null || st.f.isNoAi()) continue;
			if ("gem".equals(st.r.key)) gem = st;
			else if (!st.r.animal() && !"kw".equals(st.r.key)) verbal.add(st);
		}
		if (verbal.size() < 2 && !(gem != null && verbal.size() >= 1)) return;

		// Pick a themed tale — strictly verbal speakers (and Gem only in its emoticon lullaby!)
		Life.S emma = findKey(verbal, "emma"), celi = findKey(verbal, "celi"), tul = findKey(verbal, "tul"), chef = findKey(verbal, "chef");
		if (emma != null && celi != null) { ms.taleKind = 3; ms.taleA = emma.f; ms.taleB = celi.f; }
		else if (gem != null && !verbal.isEmpty()) { ms.taleKind = 2; ms.taleA = gem.f; ms.taleB = verbal.get(0).f; }
		else if (tul != null && verbal.size() >= 2) { ms.taleKind = 1; ms.taleA = tul.f; ms.taleB = other(verbal, tul).f; }
		else if (chef != null && verbal.size() >= 2) { ms.taleKind = 4; ms.taleA = chef.f; ms.taleB = other(verbal, chef).f; }
		else if (verbal.size() >= 2) { ms.taleKind = 0; ms.taleA = verbal.get(0).f; ms.taleB = verbal.get(1).f; }
		else return;
		ms.lastTale = Life.now;
		ms.taleStep = 0;
		ms.taleNext = Life.now;
		runTaleBeat(p, ms, findByHost(crew, ms.taleA), findByHost(crew, ms.taleB));
	}

	private static void runTaleBeat(ServerPlayer p, MState ms, Life.S a, Life.S b) {
		a.lookId = b.f.getId(); a.lookUntil = Life.now + 70;
		b.lookId = a.f.getId(); b.lookUntil = Life.now + 70;
		switch (ms.taleKind) {
			case 1 -> { // Tullius Tall Sea Tale
				switch (ms.taleStep) {
					case 0 -> { Life.sayText(a, "Gather 'round the embers — did I ever tell ye about the sixty-foot squid off Frostbite Reef?"); Life.face(a.f, a.r, "happy", 60); }
					case 1 -> { Life.sayText(b, "Wait — last week you said it was thirty feet! It gets bigger every campfire!"); Life.face(b.f, b.r, "surprised", 60); if (!Life.busy(b)) Life.gesture(b.f, "laugh", 28, a.f.getId()); }
					case 2 -> { Life.sayText(a, "Har! A good pirate yarn's supposed to grow in the firelight! Pass the cider!"); Life.face(a.f, a.r, "happy", 70); Life.particles(a.f, "minecraft:flame", 6); finishTale(ms, a, b); return; }
				}
			}
			case 2 -> { // Gem 8-Bit Campfire Lullaby
				switch (ms.taleStep) {
					case 0 -> { Life.sayText(a, "^-^"); Life.particles(a.f, "minecraft:note", 6); Life.at(a.f, "playsound minecraft:block.note_block.bit neutral @a[distance=..16] ~ ~ ~ 0.65 1.0"); }
					case 1 -> { Life.sayText(b, "Whoa... that little tune actually fits the crackling fire so well."); Life.face(b.f, b.r, "happy", 70); Life.at(a.f, "playsound minecraft:block.note_block.bit neutral @a[distance=..16] ~ ~ ~ 0.65 1.26"); }
					case 2 -> { Life.sayText(a, "<3"); Life.particles(a.f, "minecraft:heart", 5); Life.at(a.f, "playsound minecraft:block.note_block.bit neutral @a[distance=..16] ~ ~ ~ 0.65 1.50"); finishTale(ms, a, b); return; }
				}
			}
			case 3 -> { // Emma & Celi Marshmallows
				switch (ms.taleStep) {
					case 0 -> { Life.sayText(a, "Okay, the secret to a perfect toasted marshmallow is patience — golden brown, NOT charred!"); Life.face(a.f, a.r, "happy", 60); }
					case 1 -> { Life.sayText(b, "Uh, Emma? Yours just caught fire like two seconds ago."); Life.face(b.f, b.r, "surprised", 60); Life.particles(a.f, "minecraft:flame", 4); }
					case 2 -> { Life.sayText(a, "Eep!! ...Okay, crispy on the outside counts as artisan, right?!"); Life.face(a.f, a.r, "blush", 70); if (!Life.busy(b)) Life.gesture(b.f, "laugh", 28, a.f.getId()); finishTale(ms, a, b); return; }
				}
			}
			case 4 -> { // Chef Midnight Recipe
				switch (ms.taleStep) {
					case 0 -> { Life.sayText(a, "Listen close — real campfire stew starts with garlic hit on hot coals before the broth ever touches the pot!"); Life.face(a.f, a.r, "happy", 60); }
					case 1 -> { Life.sayText(b, "You're making my stomach growl just talking about it..."); Life.face(b.f, b.r, "happy", 60); }
					case 2 -> { Life.sayText(a, "Haha! Good food and a bright fire — that's what keeps a crew unstoppable!"); Life.particles(a.f, "minecraft:flame", 6); finishTale(ms, a, b); return; }
				}
			}
			default -> { // Cozy Generic Campfire Tale
				switch (ms.taleStep) {
					case 0 -> { Life.sayText(a, "Crazy how quiet the world feels once you've got a good fire going, huh?"); Life.face(a.f, a.r, "happy", 60); }
					case 1 -> { Life.sayText(b, "Right? After all the monsters we've fought, nights like this are the best part."); Life.face(b.f, b.r, "happy", 60); }
					case 2 -> { Life.sayText(a, "Here's to the crew — wouldn't want to travel with anyone else."); Life.particles(a.f, "minecraft:heart", 4); finishTale(ms, a, b); return; }
				}
			}
		}
		ms.taleStep++;
		ms.taleNext = Life.now + 66;
	}

	private static void finishTale(MState ms, Life.S a, Life.S b) {
		ms.taleStep = -1; ms.taleA = ms.taleB = null;
		Memory.gain(a, 2);
		Memory.gain(b, 2);
	}

	// ================================================================ #4B RAIN SHELTER & WATER-LOVER SPLASHES
	private static void tickRainBehavior(ServerLevel level, ServerPlayer p, Life.P pp, List<Life.S> crew, boolean fight) {
		if (fight || pp.sleeping || !level.isRaining()) return;
		for (Life.S st : crew) {
			if (st.f.distanceTo(p) > 16) continue;
			String wet = st.r.wet();
			if ("hates".equals(wet) && Life.free(st) && st.scene == null && level.isRainingAt(st.f.blockPosition().above())) {
				Vec3 roof = findShelterSpot(level, st.f.blockPosition(), 6);
				if (roof != null) {
					Life.begin(st, "shelter", 240);
					Life.go(st, roof, 0.8, 0.85);
					Life.face(st.f, st.r, "sad", 50);
					if (Life.chance(0.35)) Life.gesture(st.f, "shake", 20, -1);
				}
			} else if ("likes".equals(wet) && !Life.busy(st) && level.isRainingAt(st.f.blockPosition().above()) && Life.chance(0.18)) {
				Life.particles(st.f, "minecraft:splash", 6);
				if (Life.free(st) && Life.chance(0.35)) Life.gesture(st.f, "hop", 14, -1);
			}
		}
	}

	private static Vec3 findShelterSpot(ServerLevel level, BlockPos c, int r) {
		Vec3 best = null; double bd = 1e9;
		for (BlockPos bp : BlockPos.betweenClosed(c.offset(-r, -1, -r), c.offset(r, 2, r))) {
			if (level.isRainingAt(bp.above())) continue;
			if (!level.getBlockState(bp.below()).isFaceSturdy(level, bp.below(), Direction.UP)) continue;
			if (!level.getBlockState(bp).getCollisionShape(level, bp).isEmpty()) continue;
			if (!level.getBlockState(bp.above()).getCollisionShape(level, bp.above()).isEmpty()) continue;
			if (!level.getFluidState(bp).isEmpty()) continue;
			double d = bp.distSqr(c);
			if (d >= 1.5 && d < bd) { bd = d; best = Vec3.atBottomCenterOf(bp); }
		}
		return best;
	}

	// ================================================================ #5 BOSS BATTLE CRIES & VICTORY SPARKS
	private static boolean isMajorBoss(LivingEntity e) {
		if (e == null || !e.isAlive()) return false;
		if (e.entityTags().contains("bm.boss")) return true;
		String id = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath();
		return id.equals("wither") || id.equals("ender_dragon") || id.equals("warden") || id.equals("elder_guardian");
	}

	private static void tickBossCries(ServerLevel level, ServerPlayer p, MState ms, List<Life.S> crew) {
		if (crew.isEmpty()) return;
		List<LivingEntity> bosses = level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(32), Moments::isMajorBoss);
		if (bosses.isEmpty()) return;
		LivingEntity boss = bosses.get(0);
		if (!boss.getUUID().equals(ms.bossId)) {
			ms.bossId = boss.getUUID();
			ms.bossHalfSaid = false;
			if (Life.now - ms.lastBossCry >= 1200) {
				ms.lastBossCry = Life.now;
				Life.S t = Life.pick(crew);
				if (t != null) {
					String bname = boss.getName().getString();
					t.lookId = boss.getId(); t.lookUntil = Life.now + 60;
					Life.face(t.f, t.r, "angry", 70);
					if (!Life.busy(t)) Life.gesture(t.f, "lunge", 20, boss.getId());
					Life.particles(t.f, "minecraft:crit", 8);
					Life.sayText(t, switch (t.r.key) {
						case "emma" -> bname + "?! Stay right by me — we're taking it down together!";
						case "leo" -> bname + " ahead! Formation tight — hold nothing back!";
						case "celi" -> "Ooh, " + bname + "! Big target — let's make some waves!";
						case "apo" -> bname + " dares stand before us? Let its shadow burn away!";
						case "demo" -> bname + "... heh. Finally, a real fight.";
						case "tul" -> "All hands on deck — " + bname + " dead ahead!!";
						case "gem" -> ">_< !";
						case "bender" -> "(plants himself in front of you, growling fiercely!)";
						case "bones" -> "(snaps his jaws and circles between you and the boss!)";
						case "henry" -> "(Henry flattens his ears with a low, fierce growl)";
						case "nia" -> "(Nia arches her back and hisses fiercely!)";
						case "gdoodle" -> "(spreads her golden wings wide and HONKS defiantly!)";
						case "kw" -> "(crackles with violent static — ready to strike)";
						default -> t.r.animal() ? "(braces fiercely beside you!)" : bname + "!! Stay sharp — we've got your back!";
					});
				}
			}
		} else if (!ms.bossHalfSaid && boss.getHealth() <= boss.getMaxHealth() * 0.5f && boss.getHealth() > 0) {
			ms.bossHalfSaid = true;
			Life.S t = Life.pick(crew);
			if (t != null) {
				t.lookId = boss.getId(); t.lookUntil = Life.now + 50;
				Life.face(t.f, t.r, "happy", 60);
				if (!Life.busy(t)) Life.gesture(t.f, "cheer", 24, p.getId());
				p.addEffect(new MobEffectInstance(MobEffects.SPEED, 80, 0, true, false, true));
				Life.sayText(t, switch (t.r.key) {
					case "emma" -> "Halfway down! You're doing amazing — keep pushing!!";
					case "leo" -> "Its guard is cracking — halfway there! Press the attack!";
					case "celi" -> "We've got it on the ropes!! Finish it off!";
					case "gem" -> ":D !";
					case "bender" -> "(lets out a fierce, encouraging bark!)";
					case "bones" -> "(snaps his jaws eagerly — halfway through!)";
					case "henry" -> "(Henry lashes his tail, eyes locked on the weakening boss)";
					case "nia" -> "(Nia chirps fiercely, bell jingling!)";
					case "gdoodle" -> "(HONKS in fierce encouragement, gold feathers flashing!)";
					case "kw" -> "(arcs of lightning surge brighter around him)";
					default -> t.r.animal() ? "(surges forward with renewed energy!)" : "Halfway there — keep up the pressure!!";
				});
			}
		}
	}

	/** Called by Reactions.death() when a major boss falls: victory sparks & group celebration! */
	static void onBossVictory(ServerPlayer p, LivingEntity dead, List<Life.S> crew) {
		if (!isMajorBoss(dead)) return;
		MState ms = of(p.getUUID());
		if (dead.getUUID().equals(ms.bossId)) { ms.bossId = null; ms.bossHalfSaid = false; }
		Life.at(p, "playsound minecraft:ui.toast.challenge_complete player @a[distance=..28] ~ ~ ~ 0.65 1.15");
		for (Life.S st : crew) {
			Life.particles(st.f, "minecraft:end_rod", 10);
			Life.particles(st.f, "minecraft:totem_of_undying", 8);
			Life.particles(st.f, "minecraft:heart", 3);
		}
	}

	// ================================================================ #6 SUNRISE & SUNSET GOLDEN HOUR
	private static void tickGoldenHour(ServerLevel level, ServerPlayer p, Life.P pp, MState ms, List<Life.S> crew, boolean fight) {
		if (fight || pp.sleeping || crew.isEmpty() || level.isRaining()) return;
		if (!level.dimension().identifier().getPath().equals("overworld")) return;
		if (Life.now - pp.idleSince < 80 || !level.canSeeSky(p.blockPosition().above())) return;
		long full = level.getDefaultClockTime();
		long day = full / 24000L;
		long tod = full % 24000L;
		boolean sunrise = (tod >= 23100L || tod <= 700L) && ms.lastSunriseDay != day;
		boolean sunset = (tod >= 12050L && tod <= 13200L) && ms.lastSunsetDay != day;
		if (!sunrise && !sunset) return;

		Life.S t = Life.pick(crew);
		if (t == null || t.f.distanceTo(p) > 14 || t.scene != null) return;
		if (sunrise) ms.lastSunriseDay = day; else ms.lastSunsetDay = day;

		Life.face(t.f, t.r, "happy", 90);
		if (!Life.busy(t)) Life.gesture(t.f, "lookup", 45, -1);
		Life.at(t.f, sunrise
			? "particle minecraft:dust{color:[1.0,0.82,0.45],scale:1.2} ~ ~1.3 ~ 0.5 0.4 0.5 0 8"
			: "particle minecraft:dust{color:[1.0,0.48,0.32],scale:1.2} ~ ~1.3 ~ 0.5 0.4 0.5 0 8");
		Life.sayText(t, sunrise ? sunriseLine(t.r) : sunsetLine(t.r));
	}

	private static String sunriseLine(Roster.F r) {
		return switch (r.key) {
			case "emma" -> "Look at that sunrise... brand new morning, brand new adventure!";
			case "leo" -> "Dawn breaks clean. Ready to move.";
			case "apo" -> "Ah, the first golden rays of dawn. Always my favorite hour.";
			case "pearlq" -> "What a breathtaking sunrise. Shall we see what wonders today holds?";
			case "gem" -> ":)";
			case "bender" -> "(stretches out long in the morning sunlight, ears perked)";
			case "bones" -> "(his scales catch the warm pink light of dawn)";
			case "henry" -> "(Henry blinks lazily into the sunrise)";
			case "nia" -> "(Nia stretches toward the morning light with a tiny mew)";
			case "gdoodle" -> "(her gold leaf catches the first rays of dawn, shimmering)";
			case "kw" -> "(watches the sky brighten in quiet static)";
			default -> r.animal() ? "(gazes quietly toward the sunrise)" : "Look at that sunrise... feels good to start a fresh day out here.";
		};
	}

	private static String sunsetLine(Roster.F r) {
		return switch (r.key) {
			case "emma" -> "Whoa, look at the colors in the sky... sunsets out here never get old.";
			case "leo" -> "Dusk settling. Good view. Stay sharp.";
			case "celi" -> "Okay, pause everything for a second... that sunset is actually gorgeous.";
			case "pearlq" -> "How lovely the twilight paints the horizon. Thank you for sharing this moment.";
			case "keeper" -> "Golden hour — when day and night weave together for a fleeting breath.";
			case "gem" -> "._.";
			case "bender" -> "(sits quietly beside you, watching the sky turn gold)";
			case "bones" -> "(cruises gently through the warm amber twilight)";
			case "henry" -> "(Henry curls his tail around his paws in the dusk light)";
			case "nia" -> "(Nia watches the sunset with calm, glowing eyes)";
			case "gdoodle" -> "(she settles quietly as her gold feathers gleam in the sunset)";
			case "kw" -> "(watches the fading light in low, steady silence)";
			default -> r.animal() ? "(gazes quietly out at the sunset)" : "What a sunset... nice to pause and watch the sky turn gold.";
		};
	}

	// ================================================================ HELPERS
	private static BlockPos findLitCampfire(ServerLevel level, BlockPos center, int r) {
		for (BlockPos bp : BlockPos.betweenClosed(center.offset(-r, -2, -r), center.offset(r, 2, r))) {
			BlockState bs = level.getBlockState(bp);
			if (bs.getBlock() instanceof CampfireBlock && bs.getValue(CampfireBlock.LIT)) return bp.immutable();
		}
		return null;
	}

	private static Life.S findByHost(List<Life.S> crew, TamableAnimal host) {
		if (host == null) return null;
		for (Life.S st : crew) if (st.f == host && st.f.isAlive()) return st;
		return null;
	}

	private static Life.S findKey(List<Life.S> list, String key) {
		for (Life.S st : list) if (key.equals(st.r.key)) return st;
		return null;
	}

	private static Life.S other(List<Life.S> list, Life.S not) {
		for (Life.S st : list) if (st != not) return st;
		return not;
	}
}
