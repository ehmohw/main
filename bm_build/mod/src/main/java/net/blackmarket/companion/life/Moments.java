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
	/** Followers who carry an umbrella in the rain (declined by Leo/KW/Demo/Celi/Dennis; excluded for handless pets & Gems) */
	private static final Set<String> UMBRELLA = Set.of(
		"emma", "ava", "celi", "pistachio", "keeper", "pearl", "pearlq", "ashur", "neighbor", "tul"          // (7.0, the owner: "I don't see umbrellas in Celi's automatic changes")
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
		LivingEntity boss; String bossName = ""; float bossFrac = 1; boolean bossMajor;       // (3.5v: the one you're fighting, to know when it's fallen)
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
		tickUmbrellas(level, crew, fight || pp.sleeping);
		tickLanterns(level, crew, fight || pp.sleeping);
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
				Life.sayText(st, fetchLine(st.r, ret), Chatter.Kind.ANSWER);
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
		} else if (Life.now % 4 == 0) {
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
			// (3.6c, the owner: "I don't mind Emma playing fetch with a snowball or stick, but the bone doesn't make much sense lol": a bone's for the dog, and the shark)
			Life.S runner = pickPlayful(st.is(Items.BONE) ? crew.stream().filter(c -> c.r.key.equals("bender") || c.r.key.equals("bones")).toList() : crew, p);
			if (runner == null) continue;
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
			case "ava" -> "Here you go! That was actually really fun — toss it again?";
			case "capshun" -> "*He returns the " + what + " with dramatic flair.* A flawless retrieval arc. Throw it again.";
			case "kettle" -> "Ta-da!! Caught the " + what + " on the first bounce! Again, again!";
			case "cecil" -> "Boom — snagged it! Easy work for reflexes this sharp.";
			case "leo" -> "Got the " + what + ".";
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

		// Pick a canon-authentic campfire scene — every speaker strictly matches their personality!
		Life.S emma = findKey(verbal, "emma"), celi = findKey(verbal, "celi"), leo = findKey(verbal, "leo"),
			cecil = findKey(verbal, "cecil"), apo = findKey(verbal, "apo"), omega = findKey(verbal, "omega"),
			tul = findKey(verbal, "tul"), chef = findKey(verbal, "chef");
		if (emma != null && celi != null && Life.chance(0.5)) { ms.taleKind = 3; ms.taleA = emma.f; ms.taleB = celi.f; }
		else if (emma != null && leo != null) { ms.taleKind = 5; ms.taleA = emma.f; ms.taleB = leo.f; }
		else if (leo != null && celi != null) { ms.taleKind = 6; ms.taleA = celi.f; ms.taleB = leo.f; }
		else if (emma != null && cecil != null) { ms.taleKind = 7; ms.taleA = cecil.f; ms.taleB = emma.f; }
		else if (apo != null && omega != null) { ms.taleKind = 8; ms.taleA = apo.f; ms.taleB = omega.f; }
		else if (emma != null && celi != null) { ms.taleKind = 3; ms.taleA = emma.f; ms.taleB = celi.f; }
		else if (gem != null && !verbal.isEmpty()) { ms.taleKind = 2; ms.taleA = gem.f; ms.taleB = Life.pick(verbal).f; }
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
			case 1 -> { // Tullius Tall Sea Tale + character-voiced reply
				switch (ms.taleStep) {
					case 0 -> { Life.sayText(a, "Gather 'round the embers — did I ever tell ye about the sixty-foot squid off Frostbite Reef?", Chatter.Kind.SCENE); Life.face(a.f, a.r, "happy", 60); }
					case 1 -> { Life.sayText(b, tulliusReply(b.r), Chatter.Kind.SCENE); Life.face(b.f, b.r, "surprised", 60); if (!Life.busy(b) && !"leo".equals(b.r.key)) Life.gesture(b.f, "laugh", 28, a.f.getId()); }
					case 2 -> { Life.sayText(a, "Har! A gentleman pirate's yarn is meant to grow in the firelight! Pass the cider!", Chatter.Kind.SCENE); Life.face(a.f, a.r, "happy", 70); Life.particles(a.f, "minecraft:flame", 6); finishTale(ms, a, b); return; }
				}
			}
			case 2 -> { // Gem 8-Bit Campfire Lullaby (strictly emoticons only) + character-voiced reply
				switch (ms.taleStep) {
					case 0 -> { Life.sayText(a, "^-^", Chatter.Kind.SCENE); Life.particles(a.f, "minecraft:note", 6); Life.at(a.f, "playsound minecraft:block.note_block.bit neutral @a[distance=..16] ~ ~ ~ 0.65 1.0"); }
					case 1 -> { Life.sayText(b, gemLullabyReply(b.r), Chatter.Kind.SCENE); Life.face(b.f, b.r, "happy", 70); Life.at(a.f, "playsound minecraft:block.note_block.bit neutral @a[distance=..16] ~ ~ ~ 0.65 1.26"); }
					case 2 -> { Life.sayText(a, "<3", Chatter.Kind.SCENE); Life.particles(a.f, "minecraft:heart", 5); Life.at(a.f, "playsound minecraft:block.note_block.bit neutral @a[distance=..16] ~ ~ ~ 0.65 1.50"); finishTale(ms, a, b); return; }
				}
			}
			case 3 -> { // Emma & Celi Marshmallows
				switch (ms.taleStep) {
					case 0 -> { Life.sayText(a, "Okay, the secret to a perfect toasted marshmallow is patience — golden brown, NOT charred!", Chatter.Kind.SCENE); Life.face(a.f, a.r, "happy", 60); }
					case 1 -> { Life.sayText(b, "Uh, Emma? Yours just caught fire like two seconds ago.", Chatter.Kind.SCENE); Life.face(b.f, b.r, "surprised", 60); Life.particles(a.f, "minecraft:flame", 4); }
					case 2 -> { Life.sayText(a, "Oh frik!! ...Okay, crispy on the outside technically counts as artisan, right?!", Chatter.Kind.SCENE); Life.face(a.f, a.r, "blush", 70); if (!Life.busy(b)) Life.gesture(b.f, "laugh", 28, a.f.getId()); finishTale(ms, a, b); return; }
				}
			}
			case 4 -> { // Chef Midnight Recipe + character-voiced reply
				switch (ms.taleStep) {
					case 0 -> { Life.sayText(a, "Listen close — real campfire stew starts with garlic kissed by hot coals before the broth ever touches the pot!", Chatter.Kind.SCENE); Life.face(a.f, a.r, "happy", 60); }
					case 1 -> { Life.sayText(b, chefStewReply(b.r), Chatter.Kind.SCENE); Life.face(b.f, b.r, "happy", 60); }
					case 2 -> { Life.sayText(a, "Magnifique! Good food and a bright fire — that's what keeps a crew unstoppable!", Chatter.Kind.SCENE); Life.particles(a.f, "minecraft:flame", 6); finishTale(ms, a, b); return; }
				}
			}
			case 5 -> { // Emma & Leo — Journal by the fire (Leo < 8 words, literal!)
				switch (ms.taleStep) {
					case 0 -> { Life.sayText(a, "Hey Leo, do you ever keep notes on where we camp, or is it all just in your head?", Chatter.Kind.SCENE); Life.face(a.f, a.r, "happy", 60); }
					case 1 -> { Life.sayText(b, "No. You write enough for both.", Chatter.Kind.SCENE); Life.face(b.f, b.r, "happy", 60); }
					case 2 -> { Life.sayText(a, "Pfft — okay, fair! And yes, I'm totally writing that quote down on page forty-two!", Chatter.Kind.SCENE); Life.face(a.f, a.r, "blush", 70); finishTale(ms, a, b); return; }
				}
			}
			case 6 -> { // Celi & Leo — Relaxing by the fire (Leo < 8 words!)
				switch (ms.taleStep) {
					case 0 -> { Life.sayText(a, "Seriously, Leo — do you ever actually sit back and chill by a fire, or is guard duty 24/7?", Chatter.Kind.SCENE); Life.face(a.f, a.r, "happy", 60); }
					case 1 -> { Life.sayText(b, "I am resting right now.", Chatter.Kind.SCENE); Life.face(b.f, b.r, "happy", 60); }
					case 2 -> { Life.sayText(a, "Right, sure. Never seen someone relax so intensely in my life.", Chatter.Kind.SCENE); Life.face(a.f, a.r, "happy", 70); if (!Life.busy(a)) Life.gesture(a.f, "laugh", 26, b.f.getId()); finishTale(ms, a, b); return; }
				}
			}
			case 7 -> { // Cecil & Emma — Cecil's totally-normal campfire boast
				switch (ms.taleStep) {
					case 0 -> { Life.sayText(a, "So there I was — totally calm, very handsome, totally normal — staring down three skeletons at once.", Chatter.Kind.SCENE); Life.face(a.f, a.r, "happy", 60); }
					case 1 -> { Life.sayText(b, "Wait, Cecil — weren't you hiding behind a spruce tree until they walked past?", Chatter.Kind.SCENE); Life.face(b.f, b.r, "happy", 60); }
					case 2 -> { Life.sayText(a, "Hey, tactical cover! Don't ruin a great campfire story with facts, Emma!", Chatter.Kind.SCENE); Life.face(a.f, a.r, "surprised", 70); if (!Life.busy(b)) Life.gesture(b.f, "laugh", 28, a.f.getId()); finishTale(ms, a, b); return; }
				}
			}
			case 8 -> { // Apophiss & Omega — Dignified British fireside reflection
				switch (ms.taleStep) {
					case 0 -> { Life.sayText(a, "One must admit, Omega, a modest hearth does lend a certain civility to the wilderness.", Chatter.Kind.SCENE); Life.face(a.f, a.r, "happy", 60); }
					case 1 -> { Life.sayText(b, "Indeed, Apophiss. A brief truce against the dark — rare enough to respect.", Chatter.Kind.SCENE); Life.face(b.f, b.r, "happy", 60); }
					case 2 -> { Life.sayText(a, "Quite. Do wake me if anything uncouth wanders into the firelight.", Chatter.Kind.SCENE); Life.face(a.f, a.r, "happy", 70); finishTale(ms, a, b); return; }
				}
			}
			default -> { // Dynamic character-voiced fireside conversation — EVERY follower speaks strictly in character!
				switch (ms.taleStep) {
					case 0 -> { Life.sayText(a, campfireOpen(a.r), Chatter.Kind.SCENE); Life.face(a.f, a.r, "happy", 60); }
					case 1 -> { Life.sayText(b, campfireReply(b.r), Chatter.Kind.SCENE); Life.face(b.f, b.r, "happy", 60); }
					case 2 -> { Life.sayText(a, campfireClose(a.r), Chatter.Kind.SCENE); Life.particles(a.f, "minecraft:heart", 4); finishTale(ms, a, b); return; }
				}
			}
		}
		ms.taleStep++;
		ms.taleNext = Life.now + 66;
	}

	private static String tulliusReply(Roster.F r) {
		return switch (r.key) {
			case "leo" -> "Last week it was thirty feet.";
			case "celi" -> "Uh-huh. Grew thirty feet since Tuesday, Captain?";
			case "apo" -> "Curious how your cephalopods double in length after sundown.";
			case "cecil" -> "Dude, sixty feet?! Okay, you're definitely stretching that one.";
			case "emma" -> "Wait — last time you said it was thirty feet! Still a super fun story though!";
			case "fishy" -> "Good heavens, sixty feet! How terribly dramatic — do go on!";
			case "omega" -> "Your sea monsters grow larger with every telling, Captain.";
			case "demo" -> "Yeah, sure, sixty feet. And I'm the King of the Nether.";
			case "pearlq" -> "Oh, hush your tall tales, Tullius — though I do love hearing 'em!";
			case "capshun" -> "*Fact-check: last episode's squid measured thirty feet.*";
			case "ashur" -> "Sixty feet? Should've grilled it over a proper fire!";
			case "bloo" -> "...Big squid. Hrn.";
			case "glitch" -> "\"S1Z3_0V3RFL0W D3T3CT3D!\"";
			default -> "Wait — didn't that squid used to be half that size?";
		};
	}

	private static String gemLullabyReply(Roster.F r) {
		return switch (r.key) {
			case "leo" -> "Good tune. Calms the camp.";
			case "apo" -> "Remarkably soothing, for an eight-bit jewel.";
			case "cecil" -> "Whoa, okay, that little chiptune actually hits by the fire.";
			case "celi" -> "Okay, hate to admit it, but that little tune is kinda cozy.";
			case "emma" -> "Aww, that melody fits the crackling fire so nicely!";
			case "fishy" -> "My word, what an exquisite little lullaby! Bravo!";
			case "omega" -> "A gentle cadence. Even ancient stones know rest.";
			case "pearlq" -> "Oh, sweet as a harbor lullaby, little Gem.";
			case "pistachio" -> "Oh, how charming! Just the tune for evening tea.";
			case "neighbor" -> "Now that's a lovely little harmony right there!";
			case "capshun" -> "*Lo-fi chiptune plays softly over the campfire scene.*";
			case "demo" -> "Heh. Alright, shiny rock — not a bad tune.";
			case "bloo" -> "...Nice sound. Hrn.";
			case "glitch" -> "\"CH1PTUN3_H4RM0NY.W4V — 10/10!\"";
			default -> "That little melody fits the crackling fire wonderfully.";
		};
	}

	private static String chefStewReply(Roster.F r) {
		return switch (r.key) {
			case "leo" -> "Smells good. Save me a bowl.";
			case "apo" -> "Do ensure the seasoning is balanced, Chef. I have standards.";
			case "cecil" -> "Aw man, you're making me freakin' starving just talking about it!";
			case "celi" -> "Less lecturing, more cooking — my stomach's already growling.";
			case "emma" -> "Ooh, I'm literally writing down your garlic trick right now!";
			case "fishy" -> "How splendidly aromatic! Might I request a vegetarian portion, please?";
			case "omega" -> "A warm hearth and a steady pot. Few comforts equal them.";
			case "ashur" -> "Now you're talking! Hit it with real flame and don't be shy!";
			case "pearlq" -> "Bless you, Chef, that smells like home on a cold night.";
			case "capshun" -> "*Everyone's hunger bar visibly trembles.*";
			case "bloo" -> "Hrn. Hungry.";
			case "glitch" -> "\"R3C1P3.TXT S4V3D!\"";
			default -> "Sounds like a feast worth sitting down for!";
		};
	}

	private static String campfireOpen(Roster.F r) {
		return switch (r.key) {
			case "fract" -> "(it takes a little of the fire, and gives it back in colors)";
			case "galax" -> "Oooooh! (hot star!)";
			case "vivi" -> "A fire that's just for SITTING by. Imagine.";
			case "allie" -> "Fire! ...The GOOD kind! Everybody, hero circle!";
			case "zib" -> "You have captured a small star! And you are COOKING on it!";
			case "steve" -> "s'mores mod when";
			case "emerson" -> "There. That's the best ceiling there is, and the best company under it.";
			case "axel" -> "OKAY! Who's got a story? I've got a story! It's got a goose in it!";
			case "gameboy" -> "REST POINT! HP AND MP RESTORED!";
			case "aristo" -> "I always had forty fireplaces. I never once sat this near to one.";
			case "axiom" -> "FIRE: CONTAINED. FRIENDS: IN A CIRCLE. DEFENSIBLE.";
			case "patch" -> "It's all crackly! Like ME!";
			case "emma" -> "Isn't it wild how cozy everything feels once you get a real campfire going?";
			case "leo" -> "Fire is steady. Perimeter clear.";
			case "cecil" -> "Man, nothing beats kicking back by a campfire after a crazy day out here.";
			case "celi" -> "Alright, I'll admit it — sitting by a warm fire beats getting chased by skeletons.";
			case "apo" -> "A civilized hearth in the wilds. One appreciates a quiet evening.";
			case "pearlq" -> "Nothing warms the salt out of your bones like a crackling fire under the stars.";
			case "tul" -> "A bright fire, good company, and dry boots — a sailor asks for little more!";
			case "pearl" -> "Fire's nice! Not TOO close. I'm eighty percent butter.";
			case "vexis" -> "We burned stars to keep the engines warm. This is a very small fire, and I have never been warmer.";
			case "fishy" -> "What a wonderfully pleasant evening! The embers do cast such a genteel glow.";
			case "omega" -> "The night settles deep. Even the vigilant may pause beside the flame.";
			case "pistachio" -> "Oh, how tidy and warm! All we're missing is a fresh kettle for evening tea.";
			case "ashur" -> "Hah — now THAT is a proper flame! You can feel the whole camp wake up around it.";
			case "ava" -> "The firelight looks so peaceful tonight... I'm glad we paused to breathe.";
			case "capshun" -> "*Cozy campfire interlude begins.* Honestly, we earned a quiet scene.";
			case "kettle" -> "Ooh, watch the sparks float up — like tiny fireflies dancing!";
			case "demo" -> "Heh. Quiet fire, no idiots swinging swords at us. Almost feels suspicious.";
			case "chef" -> "A steady bed of coals like this? Give me a cast-iron skillet and we'd feast!";
			case "dennis" -> "Good fire, dry ground, solid rock behind us. Now that's a proper camp.";
			case "neighbor" -> "Listen to that crackle — the fire's keeping a pretty fine rhythm tonight.";
			case "lightbringer" -> "Even a small flame pushes back a vast dark. Let us rest in its warmth.";
			case "sovereign" -> "A SMALL FIRE, YET IT HOLDS THE DARK BACK. IT IS WARM.";
			case "keeper" -> "Embers rise like loose golden threads into the night sky... lovely, isn't it?";
			case "bloo" -> "Warm fire. Good.";
			case "glitch" -> "\"C4MPF1R3_M0D3: C0ZY.3X3\"";
			default -> "Nice to pause by a warm fire once night falls.";
		};
	}

	private static String campfireReply(Roster.F r) {
		return switch (r.key) {
			case "fract" -> "(it tells it in shadows, on the smoke)";
			case "galax" -> "Ba ba goo! And BOOM! (that is the whole story)";
			case "vivi" -> "We used to burn chair legs. Then chairs. I bought a chair factory. Guess why.";
			case "allie" -> "I once saved a marshmallow from a fire like this! I ATE it! But I SAVED it!";
			case "zib" -> "On my ship, we had a song for this. I will hum the short part.";
			case "steve" -> "(he looks at the fire. He puts a steak on it)";
			case "emerson" -> "I used to look at a painted sky, and think that it was enough.";
			case "axel" -> "The sparks look like leaves going UP! They're going home!";
			case "gameboy" -> "THE FIRE ONLY HAS THREE COLORS. IT IS DOING SO MUCH WITH THEM!";
			case "aristo" -> "Somebody pass me a stick. I'm going to toast something, MYSELF.";
			case "axiom" -> "THE SMOKE FOLLOWS YOU. I HAVE ASKED IT TO STOP.";
			case "patch" -> "Everybody's got gold on their edges! LOOK at you all!";
			case "emma" -> "Right?! Nights like this are honestly my favorite part of the whole journey.";
			case "leo" -> "Agreed. Good night for rest.";
			case "cecil" -> "Yeah, seriously — way better than dodging creepers in the dark, right?";
			case "celi" -> "Yeah, yeah, don't get all sappy on me — though I'm not leaving this fire.";
			case "apo" -> "Quite so. A brief respite does wonders for one's composure.";
			case "pearlq" -> "Too true, hon. Best company a body could ask for, right here.";
			case "tul" -> "Aye! Many a rough sea feels lighter with a crew like ours beside the embers.";
			case "pearl" -> "I been on the road forty years, pal. Fires are better with folks round 'em.";
			case "vexis" -> "Which one is yours? The star, I mean. ...Nobody's? They are nobody's? Oh, that is so much better.";
			case "fishy" -> "Indeed! Sharing such tranquil evenings with fine friends is a true privilege.";
			case "omega" -> "Well spoken. Strength is forged in battle, yet preserved in quiet hours.";
			case "pistachio" -> "Quite right! Nothing restores the spirit like good company by the hearth.";
			case "ashur" -> "Heh — keep the embers fed and the night won't bother us one bit.";
			case "ava" -> "It really is lovely... knowing everyone's safe and right here together.";
			case "capshun" -> "*Nods thoughtfully toward the camera.* Peak character bonding moment right here.";
			case "kettle" -> "Uh-huh! And if we stay super still, maybe we'll see a shooting star!";
			case "demo" -> "Sure, whatever. Just don't let the fire go out while I'm getting comfortable.";
			case "chef" -> "Couldn't agree more! Tomorrow morning, breakfast is on me!";
			case "dennis" -> "Hard to argue with that — good company's rarer than diamonds out here.";
			case "neighbor" -> "Amen to that — couldn't ask for a sweeter end to the day.";
			case "lightbringer" -> "Indeed. Peace shared among allies shines brighter than any torch.";
			case "sovereign" -> "TRUE ENOUGH. EVEN OLD WEIGHTS FEEL LIGHTER BESIDE FRIENDS.";
			case "keeper" -> "Mm — moments like this are what bind the whole tapestry together.";
			case "bloo" -> "...Hrn. Safe here.";
			case "glitch" -> "\"M0R4L3_B00ST: +100%!!\"";
			default -> "True enough — nights like this make the long road worth it.";
		};
	}

	private static String campfireClose(Roster.F r) {
		return switch (r.key) {
			case "fract" -> "(it will be the lamp tonight)";
			case "galax" -> "Nnn! (not sleepy! ...Hwaaah)";
			case "vivi" -> "I'll take first watch. Nobody robs MY camp.";
			case "allie" -> "I'll keep watch! All ni... (snore)";
			case "zib" -> "I have the first watch! ...I will have the first watch lying down.";
			case "steve" -> "gn all";
			case "emerson" -> "I'll watch the embers. Sleep, all of you.";
			case "axel" -> "Best night! Best night! Same again tomorrow?";
			case "gameboy" -> "SAVING... GOOD NIGHT, PARTY.";
			case "aristo" -> "I've been to a hundred balls. I'd trade them for another log on that.";
			case "axiom" -> "NIGHT WATCH: MINE. ALL OF IT.";
			case "patch" -> "If I'm in bits in the morning, that's just how I SLEEP!";
			case "emma" -> "Here's to the whole crew — wouldn't trade you guys for anything!";
			case "leo" -> "I have first watch. Rest.";
			case "cecil" -> "Anyway, I'm staying right here by the heat. Wake me if loot shows up.";
			case "celi" -> "Alright, scoot over — you're hogging the warm side of the fire.";
			case "apo" -> "Splendid. Let us enjoy the stillness while it lasts.";
			case "pearlq" -> "Sweet dreams to the lot of us when the embers die down, darlings.";
			case "tul" -> "To fair winds on the morrow, mates!";
			case "pearl" -> "To good friends and bad bargains!";
			case "vexis" -> "I have nothing to report. I am very happy to have nothing to report.";
			case "fishy" -> "May the night remain ever so peaceful for us all.";
			case "omega" -> "Until dawn calls us onward, let the fire keep our counsel.";
			case "pistachio" -> "Do mind the sparks — and rest well, everyone!";
			case "ashur" -> "Rest easy. Nothing gets past my fire tonight.";
			case "ava" -> "Goodnight, everyone — may morning find us rested and bright.";
			case "capshun" -> "*Fade gently to firelight.* See you all in the morning episode.";
			case "kettle" -> "Yay for campfire nights! Best crew ever!";
			case "demo" -> "Hmph. Adequate company. Don't make me say it twice.";
			case "chef" -> "Rest up, everyone — big day ahead needs a full stomach!";
			case "dennis" -> "Here's to tomorrow's haul — and a warm fire till sunrise.";
			case "neighbor" -> "Let the night play us out nice and gentle.";
			case "lightbringer" -> "May dawn greet us with clear skies and steady hearts.";
			case "sovereign" -> "HOLD THE QUIET UNTIL MORNING. I LIKE MORNINGS.";
			case "keeper" -> "Rest well beneath the stars — the weave holds us safe.";
			case "bloo" -> "Good crew. Hrn.";
			case "glitch" -> "\"S4V1NG_CH3CKP01NT... D0N3!\"";
			default -> "Here's to the crew — rest easy till morning.";
		};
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

	private static final class GearHold {
		Props.Prop prop; String boneRole, model; float x, y, z, baseScale, rx, rDeg; int start; boolean stowing;
		GearHold(Props.Prop prop, String boneRole, String model, float x, float y, float z, float baseScale, float rx, float rDeg, int start) {
			this.prop = prop; this.boneRole = boneRole; this.model = model; this.x = x; this.y = y; this.z = z; this.baseScale = baseScale; this.rx = rx; this.rDeg = rDeg; this.start = start;
		}
	}
	private static final Map<TamableAnimal, GearHold> UMBRELLAS = new java.util.WeakHashMap<>();
	private static final Map<TamableAnimal, GearHold> LANTERNS = new java.util.WeakHashMap<>();
	private static final int GEAR_ANIM = 12;

	static boolean holdingUmbrella(TamableAnimal f) { GearHold g = UMBRELLAS.get(f); return g != null && !g.stowing && g.prop != null && g.prop.e != null && !g.prop.e.isRemoved(); }
	static boolean holdingLantern(TamableAnimal f) { GearHold g = LANTERNS.get(f); return g != null && !g.stowing && g.prop != null && g.prop.e != null && !g.prop.e.isRemoved(); }
	static boolean umbrellas(String key) { return UMBRELLA.contains(key); }
	static boolean umbrellaLeft(TamableAnimal f) { GearHold g = UMBRELLAS.get(f); return g != null && !g.stowing && "arml".equals(g.boneRole); }
	static boolean lanternLeft(TamableAnimal f) { GearHold g = LANTERNS.get(f); return g != null && !g.stowing && "arml".equals(g.boneRole); }

	/** 4.1k: Exhaustive per-follower hand occupancy audit so umbrellas/lanterns never clip through held weapons, tools, or dual-wielded gear. */
	private static final Set<String> RIGHT_WEAPON_ROLES = Set.of("spear", "trident", "scythe", "ladle", "wrench", "tool", "staff", "baton", "weapon", "gun", "firer", "fxh");
	private static final Set<String> LEFT_WEAPON_ROLES = Set.of("harpoon", "firel");
	private static final Set<String> RIGHT_WEAPON_KEYS = Set.of("celi", "leo", "demo", "chef", "dennis", "capshun", "kettle", "lightbringer", "neighbor", "sovereign", "cecil", "ashur", "tul", "vexis", "emerson", "axel", "aristo", "steve");
	private static final Set<String> BOTH_HANDS_BUSY_KEYS = Set.of("ashur", "tul");
	static boolean rightHandBusy(TamableAnimal f, String key) {
		if (key.equals("emma") && Life.hovering(f)) return true;
		if (RIGHT_WEAPON_KEYS.contains(key)) {
			// Leo & Celi stow weapons when in casual wear? Check live parts first; fall back to key only when weapon part is present or built-in (cecil)
			if (key.equals("cecil")) return true;
			for (String wr : RIGHT_WEAPON_ROLES) if (Seat.part(f, wr) != null) return true;
			return key.equals("celi") && f.level() instanceof ServerLevel lv && f.getOwnerReference() != null && !HomeWear.out(lv, f, f.getOwnerReference().getUUID().toString(), key);
		}
		for (String wr : RIGHT_WEAPON_ROLES) if (Seat.part(f, wr) != null) return true;
		return false;
	}
	static boolean leftHandBusy(TamableAnimal f, String key) {
		if (BOTH_HANDS_BUSY_KEYS.contains(key)) return true;
		for (String wl : LEFT_WEAPON_ROLES) if (Seat.part(f, wl) != null) return true;
		return false;
	}
	/** Choose the free hand bone ("armr", "arml", or null if both hands are occupied). */
	private static String pickFreeHand(TamableAnimal f, String key, boolean preferLeft) {
		boolean rBusy = rightHandBusy(f, key) || armed(f, "armr"), lBusy = leftHandBusy(f, key) || armed(f, "arml");
		boolean hasR = Seat.part(f, "armr") != null, hasL = Seat.part(f, "arml") != null;
		if (preferLeft) {
			if (hasL && !lBusy) return "arml";
			if (hasR && !rBusy) return "armr";
		} else {
			if (hasR && !rBusy) return "armr";
			if (hasL && !lBusy) return "arml";
		}
		return null;                                                                          // (no hands: nothing hung in the air beside it)
	}

	// ------------------------------------------------------------------------------------------------ where a hand is (4.4)
	/** The arm's own model, as it stands: whatever its form or its outfit. The hand is what's lowest of it, about its own line; a weapon that's part of the model (an axe in a fist, a staff) shows as an arm that reaches much
	 *  further than the other one, and that hand's taken. It was one place for everybody, eight pixels under a shoulder: in a sleeve on one, in the air beside another. */
	private static float[] span(float[][] bs) { float[] u = bs[0].clone(); for (float[] b : bs) for (int i = 0; i < 3; i++) { u[i] = Math.min(u[i], b[i]); u[i + 3] = Math.max(u[i + 3], b[i + 3]); } return u; }
	private static boolean armed(TamableAnimal f, String hand) {
		String side = hand.endsWith("l") ? "l" : "r", other = side.equals("l") ? "r" : "l";
		for (String j : new String[] { "arm", "fore" }) {
			var a = Seat.part(f, j + side); var b = Seat.part(f, j + other);
			float[][] ba = a == null ? null : net.blackmarket.companion.body.Geom.boxesOf(a), bb = b == null ? null : net.blackmarket.companion.body.Geom.boxesOf(b);
			if (ba == null || bb == null || ba.length == 0 || bb.length == 0) continue;
			float[] u = span(ba), v = span(bb);
			for (int i = 0; i < 3; i++) if (u[i + 3] - u[i] > (v[i + 3] - v[i]) * 1.45f + 0.12f) return true;
		}
		return false;
	}
	/** the palm, in the bone's own measure, or null */
	static float[] palm(net.minecraft.world.entity.Display.ItemDisplay bone) {
		float[][] bs = bone == null ? null : net.blackmarket.companion.body.Geom.boxesOf(bone);
		if (bs == null || bs.length == 0) return null;
		float low = Float.MAX_VALUE, high = -Float.MAX_VALUE;
		List<float[]> own = new ArrayList<>();
		for (float[] b : bs) if ((b[0] + b[3]) / 2 > -0.22f && (b[0] + b[3]) / 2 < 0.22f && (b[2] + b[5]) / 2 > -0.22f && (b[2] + b[5]) / 2 < 0.22f && b[3] - b[0] < 0.6f && b[5] - b[2] < 0.6f) own.add(b);
		if (own.isEmpty()) own = List.of(bs);
		for (float[] b : own) { low = Math.min(low, b[1]); high = Math.max(high, b[4]); }
		float reach = low + (high - low) * 0.22f, x0 = 9, x1 = -9, z0 = 9, z1 = -9;
		for (float[] b : own) if (b[1] <= reach) { x0 = Math.min(x0, b[0]); x1 = Math.max(x1, b[3]); z0 = Math.min(z0, b[2]); z1 = Math.max(z1, b[5]); }
		return new float[] { -(x0 + x1) / 2, low + Math.min(0.08f, (high - low) * 0.12f), -(z0 + z1) / 2 };
	}

	private static String umbrellaModel(String key) {
		return "bm:gear_umbrella_" + switch (key) {
			case "emma" -> "pink";
			case "ava", "celi" -> "light_blue";
			case "keeper" -> "purple";
			case "pearl" -> "magenta";
			case "pearlq" -> "cyan";
			case "pistachio" -> "lime";
			case "neighbor" -> "yellow";
			case "tul" -> "red";
			default -> "black";
		};
	}
	/** True only when actually exposed to open rain (not under a roof, overhang, or cave entrance). */
	static boolean exposedToRain(ServerLevel level, BlockPos bp) {
		if (!level.isRainingAt(bp.above()) || !level.canSeeSky(bp.above())) return false;
		for (int dy = 1; dy <= 4; dy++) {
			if (!level.getBlockState(bp.above(dy)).getCollisionShape(level, bp.above(dy)).isEmpty()) return false;
		}
		return true;
	}
	/** True when the follower is currently standing inside any player-built follower room. */
	private static boolean insideAnyRoom(ServerLevel level, TamableAnimal f) {
		String dim = level.dimension().identifier().toString();
		BlockPos bp = f.blockPosition();
		for (Rooms.Room r : Rooms.rooms()) {
			if (!dim.equals(r.dim)) continue;
			if (Math.abs(bp.getX() - r.x) <= 9 && Math.abs(bp.getZ() - r.z) <= 9 && Math.abs(bp.getY() - r.y) <= 5) return true;
		}
		return false;
	}
	/** True only in actual dark caves (no sky light, not in a room) OR under an open sky at night. */
	private static boolean needsLantern(ServerLevel level, TamableAnimal f) {
		BlockPos bp = f.blockPosition();
		if (insideAnyRoom(level, f)) return false;
		boolean sky = level.canSeeSky(bp.above());
		if (sky) return level.isDarkOutside() && level.getMaxLocalRawBrightness(bp) <= 6;
		return level.getBrightness(net.minecraft.world.level.LightLayer.SKY, bp.above()) == 0 && level.getMaxLocalRawBrightness(bp) <= 5;
	}
	private static boolean gearBlocked(Life.S st) {
		return st.lying != 0 || !st.sat.isEmpty() || st.f.isInSittingPose() || st.f.isOrderedToSit() || st.f.getTarget() != null
			|| Trance.active(st.f) || Barefoot.posed(st.f) || Footwear.swapping(st.f) || st.act.equals("lounge") || st.act.equals("sleep") || st.act.equals("bednap");
	}
	private static Props.Prop glueToBone(ServerLevel level, TamableAnimal f, String role, String itemModel, float x, float y, float z, float scale, float rx, float rDeg) {
		net.minecraft.world.entity.Display.ItemDisplay bone = Seat.part(f, role);
		Roster.F r = Roster.of(f);
		if (bone == null || r == null) return null;
		String btag = null;
		for (String t : bone.entityTags()) if (t.startsWith(r.pre) && (btag == null || t.length() < btag.length())) btag = t;
		if (btag == null) return null;
		ItemStack it = Props.stack(itemModel);
		net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
		tag.putString("a", btag);
		tag.putBoolean("bmwear", true);
		tag.putFloat("x", x); tag.putFloat("y", y); tag.putFloat("z", z);
		tag.putFloat("s", scale);
		if (itemModel.startsWith("bm:gear_umbrella")) { tag.putBoolean("up", true); tag.putFloat("grip", 6.3f - 8); tag.putFloat("lean", role.endsWith("l") ? 11 : -11); }      // (7.7: it stands up by itself: ClientBodies.fitted)
		if (rx != 0f) tag.putFloat("rx", rx);
		if (rDeg != 0f) tag.putFloat("r", rDeg);
		net.minecraft.world.item.component.CustomData.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, it, tag);
		Props.Prop p = new Props.Prop();
		p.from = bone.position(); p.landed = true; p.bone = bone; p.dur = Integer.MAX_VALUE;
		p.e = Props.spawn(level, bone.position(), Props.WORN);
		if (p.e == null) return null;
		p.e.getSlot(0).set(it);
		Props.ALL.add(p);
		return p;
	}
	private static void updateGearScale(GearHold g, float scale, float yShift) {
		if (g.prop == null || g.prop.e == null || g.prop.e.isRemoved()) return;
		ItemStack it = ((net.blackmarket.companion.mixin.ItemDisplayAccess) g.prop.e).bm$item().copy();
		var cd = it.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
		if (cd == null) return;
		net.minecraft.nbt.CompoundTag tag = cd.copyTag();
		tag.putFloat("s", Math.max(0.02f, scale));
		tag.putFloat("y", g.y + yShift);
		net.minecraft.world.item.component.CustomData.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, it, tag);
		((net.blackmarket.companion.mixin.ItemDisplayAccess) g.prop.e).bm$set(it);
	}
	private static void tickGearMap(Map<TamableAnimal, GearHold> map, java.util.Set<TamableAnimal> want) {
		map.entrySet().removeIf(e -> {
			TamableAnimal f = e.getKey(); GearHold g = e.getValue();
			if (f.isRemoved() || g.prop == null || g.prop.e == null || g.prop.e.isRemoved()) { if (g.prop != null) g.prop.discard(); return true; }
			if (!want.contains(f)) {
				if (!g.stowing) {
					g.stowing = true; g.start = Life.now;
					Life.S st = Life.STATES.get(f);
					if (st != null && st.lying == 0 && st.sat.isEmpty() && Life.now >= st.gestureEnds) {
						Life.gesture(f, "arml".equals(g.boneRole) ? "pocket_l" : "pocket_r", GEAR_ANIM, -1);
					}
					Life.at(f, "playsound minecraft:item.armor.equip_leather neutral @a[distance=..10] ~ ~ ~ 0.35 1.35");
				}
				int dt = Life.now - g.start;
				if (dt >= GEAR_ANIM) { g.prop.discard(); return true; }
				float u = 1f - (dt / (float) GEAR_ANIM);
				updateGearScale(g, g.baseScale * u, -0.14f * (1f - u));
				return false;
			}
			if (g.stowing) { g.stowing = false; g.start = Life.now; }
			int dt = Life.now - g.start;
			if (dt <= GEAR_ANIM) {
				float u = Math.min(1f, dt / (float) GEAR_ANIM);
				updateGearScale(g, g.baseScale * u, -0.14f * (1f - u));
			}
			return false;
		});
	}
	/** 4.1y: Attach handheld gear to forearm bone (forel/forer) when a rig has two-segment arms (e.g. Celi, Ava, Chef, etc.), else upper arm (arml/armr) (e.g. Leo, Emma). */
	private static String gearAttachBone(TamableAnimal f, String handRole) {
		if ("arml".equals(handRole) && Seat.part(f, "forel") != null) return "forel";
		if ("armr".equals(handRole) && Seat.part(f, "forer") != null) return "forer";
		return handRole;
	}
	private static void tickUmbrellas(ServerLevel level, List<Life.S> crew, boolean away) {
		boolean rain = !away && level.isRaining();
		java.util.Set<TamableAnimal> keep = new java.util.HashSet<>();
		if (rain) for (Life.S st : crew) {
			if (!UMBRELLA.contains(st.r.key) || Auto.off(st, "umbrella") || gearBlocked(st) || !exposedToRain(level, st.f.blockPosition())) continue;
			keep.add(st.f);
			GearHold u = UMBRELLAS.get(st.f);
			String role = pickFreeHand(st.f, st.r.key, false);
			if (role == null) continue;
			String attach = gearAttachBone(st.f, role);
			boolean fore = attach.startsWith("fore");
			net.minecraft.world.entity.Display.ItemDisplay bone = Seat.part(st.f, attach);
			boolean stale = u == null || u.prop == null || u.prop.e == null || u.prop.e.isRemoved() || !role.equals(u.boneRole) || (bone != null && u.prop.bone != bone);
			if (stale) {
				if (u != null && u.prop != null) u.prop.discard();
				String mod = umbrellaModel(st.r.key);
				float[] at = palm(bone);
				if (at == null) continue;
				float x = at[0], y = at[1], z = at[2], rx = 74f, rDeg = role.equals("arml") ? 24f : -24f, sc = 0.95f;                // (6.5, the owner: "Emma has an umbrella in her head": out to the side, and the pole goes by her)
				Props.Prop p = glueToBone(level, st.f, attach, mod, x, y, z, 0.05f, rx, rDeg);
				if (p != null) {
					UMBRELLAS.put(st.f, new GearHold(p, role, mod, x, y, z, sc, rx, rDeg, Life.now));
					if (Life.now >= st.gestureEnds) Life.gesture(st.f, role.equals("arml") ? "pocket_l" : "pocket_r", GEAR_ANIM, -1);
				}
			}
		}
		tickGearMap(UMBRELLAS, keep);
	}

	/** they shine: by nature, or for the form they're in */
	private static final Set<String> SHINE = Set.of("fract", "galax", "kw", "lightbringer", "ashur", "keeper", "gem", "chaos", "lantern", "sky", "glitch", "pxemma");
	private static boolean bright(Life.S st) {
		if (SHINE.contains(st.r.key)) return true;
		return st.owner instanceof ServerPlayer p && !Forms.of(p, st).isEmpty();
	}

	/** Visual-only cave / open-night-sky 3D handheld lantern glued to the free forearm/arm bone with gravity-compensated orientation. */
	private static void tickLanterns(ServerLevel level, List<Life.S> crew, boolean away) {
		java.util.Set<TamableAnimal> keep = new java.util.HashSet<>();
		// (4.4, the owner: "I'd just limit it to 1 lantern per group of 2 or 3 followers"; "some characters shouldn't use lanterns that would naturally be bright or glow": one for every three of you, whoever has it keeps it,
		//  and somebody who shines by themselves is a lantern already)
		List<Life.S> bear = new ArrayList<>();
		int dark = 0, lit = 0;
		if (!away) for (Life.S st : crew) {
			if (gearBlocked(st) && !LANTERNS.containsKey(st.f) || !needsLantern(level, st.f)) continue;
			dark++;
			if (bright(st)) { lit++; continue; }
			if (RoomLife.petLike(st.r.key) || !Care.can(st) || gearBlocked(st) || Auto.off(st, "lantern")) continue;
			bear.add(st);
		}
		bear.sort(java.util.Comparator.comparingInt((Life.S st) -> LANTERNS.get(st.f) instanceof GearHold g && !g.stowing ? 0 : 1).thenComparing(st -> st.r.key));
		int left = Math.max(0, (dark + 2) / 3 - lit);
		for (Life.S st : bear) {
			if (left <= 0) break;
			boolean hasUmb = holdingUmbrella(st.f);
			GearHold umbHold = hasUmb ? UMBRELLAS.get(st.f) : null;
			String wantRole;
			if (hasUmb && umbHold != null && "armr".equals(umbHold.boneRole)) {
				wantRole = !leftHandBusy(st.f, st.r.key) && Seat.part(st.f, "arml") != null ? "arml" : null;
			} else if (hasUmb && umbHold != null && "arml".equals(umbHold.boneRole)) {
				wantRole = !rightHandBusy(st.f, st.r.key) && Seat.part(st.f, "armr") != null ? "armr" : null;
			} else {
				wantRole = pickFreeHand(st.f, st.r.key, false);
			}
			if (wantRole == null) continue;
			keep.add(st.f); left--;
			String attach = gearAttachBone(st.f, wantRole);
			boolean fore = attach.startsWith("fore");
			GearHold lt = LANTERNS.get(st.f);
			net.minecraft.world.entity.Display.ItemDisplay bone = Seat.part(st.f, attach);
			boolean stale = lt == null || lt.prop == null || lt.prop.e == null || lt.prop.e.isRemoved() || !wantRole.equals(lt.boneRole) || (bone != null && lt.prop.bone != bone);
			if (stale) {
				if (lt != null && lt.prop != null) lt.prop.discard();
				float[] at = palm(bone);
				if (at == null) continue;
				float x = at[0], y = at[1], z = at[2], rx = 56f, rDeg = wantRole.equals("arml") ? -8f : 6f, sc = 0.82f;
				Props.Prop p = glueToBone(level, st.f, attach, "bm:gear_lantern", x, y, z, 0.05f, rx, rDeg);
				if (p != null) {
					LANTERNS.put(st.f, new GearHold(p, wantRole, "bm:gear_lantern", x, y, z, sc, rx, rDeg, Life.now));
					if (Life.now >= st.gestureEnds) Life.gesture(st.f, wantRole.equals("arml") ? "pocket_l" : "pocket_r", GEAR_ANIM, -1);
				}
			}
		}
		tickGearMap(LANTERNS, keep);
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
	static boolean isMajorBoss(LivingEntity e) {
		if (e == null || !e.isAlive()) return false;
		if (e.entityTags().contains("bm.npc")) return false;
		if (Sights.isBoss(e) || e.entityTags().contains("bm.boss") || e.entityTags().contains(ChaosGem.BOSS_TAG)) return true;
		String id = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath();
		return id.equals("wither") || id.equals("ender_dragon") || id.equals("warden") || id.equals("elder_guardian");
	}

	private static void tickBossCries(ServerLevel level, ServerPlayer p, MState ms, List<Life.S> crew) {
		if (ms.boss != null) {                                                       // (3.5v: however it goes - a death, or the pack's own staged end)
			LivingEntity was = ms.boss;
			if (was.isAlive() && !was.isRemoved()) { ms.bossFrac = was.getHealth() / Math.max(1, was.getMaxHealth()); if (was.distanceToSqr(p) > 96 * 96) ms.boss = null; }
			else { ms.boss = null; if (ms.bossFrac < 0.3f || was.isDeadOrDying()) { Hearts.beaten(p, ms.bossName, ms.bossMajor); Hearts.beatenRest(p, ms.bossMajor); } }
		}
		if (Life.now % 20 != 0) return;
		if (crew.isEmpty() && net.blackmarket.companion.body.Crew.mine(p, 48).isEmpty()) return;
		List<LivingEntity> bosses = level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(32), Moments::isMajorBoss);
		if (bosses.isEmpty()) return;
		LivingEntity boss = bosses.get(0);
		if (ms.boss != boss) { ms.boss = boss; ms.bossName = boss.getName().getString(); ms.bossFrac = 1; ms.bossMajor = !boss.entityTags().contains("bm.gvboss"); }
		if (crew.isEmpty()) return;
		if (!boss.getUUID().equals(ms.bossId)) {
			ms.bossId = boss.getUUID();
			ms.bossHalfSaid = false;
			if (Life.now - ms.lastBossCry >= 1200) {
				ms.lastBossCry = Life.now;
				if (Dangers.boss(p, boss, crew)) return;                                   // (3.6c: the great vanilla ones, and a heist's guardian)
				Life.S known = Sights.knows(boss, crew), t = known != null ? known : Life.pick(crew);
				if (t != null) {
					String own = known != null ? Sights.say(boss, t) : null;
					String bname = boss.getName().getString();
					t.lookId = boss.getId(); t.lookUntil = Life.now + 60;
					Life.face(t.f, t.r, "angry", 70);
					if (!Life.busy(t)) Life.gesture(t.f, "lunge", 20, boss.getId());
					Life.particles(t.f, "minecraft:crit", 8);
					Life.sayText(t, own != null ? own : switch (t.r.key) {
						case "emma" -> bname + "?! Stay right by me — we're taking it down together!";
						case "leo" -> bname + ". Hold the line.";
						case "celi" -> "Ooh, " + bname + "! Big target — let's freeze it solid!";
						case "apo" -> bname + ", really? How tedious. Do stand aside while we dispose of it.";
						case "cecil" -> "Whoa — " + bname + "?! Alright, time to look heroic. Stay behind me, kid!";
						case "pearlq" -> "Dang it—pardon my French! " + bname + " right ahead — brace yourselves!";
						case "fishy" -> "Oh my goodness — " + bname + "! Most irregular! Do be careful!";
						case "omega" -> bname + " stands before us. End it swiftly.";
						case "demo" -> bname + "... heh. Finally, a real fight.";
						case "tul" -> "All hands on deck — " + bname + " dead ahead!!";
						case "pearl" -> bname + "! Hey, ugly! Ya ever think about LIFE INSURANCE?!";
						case "emerson" -> bname + ". Stay by me, all of you. We finish this together.";
						case "axel" -> bname + "! That's a big one! Okay! Pumpkins out!";
						case "gameboy" -> bname + "! BOSS MUSIC! BOSS MUSIC!";
						case "aristo" -> bname + ". How tiresome. Do hold my glass.";
						case "axiom" -> bname + ": THREAT CONFIRMED. I WILL TAKE THE FRONT.";
						case "patch" -> bname + "'s REALLY big! It'll make LOADS of bits!";
						case "fract" -> "(it goes sharp at every edge)";
						case "galax" -> "GRRR! (big one! Big BAD one!)";
						case "vivi" -> bname + "! Is that a crown?! Is that a REAL crown?!";
						case "allie" -> bname + "! A SUPERVILLAIN! A real one! Hold my COOKIE!";
						case "zib" -> bname + "! I have read the briefing! The briefing says RUN! We are not going to run!";
						case "steve" -> bname + ". ok. sword out";
						case "vexis" -> bname + ". It is one, and we are several. I know how that ends. I was the one.";
						case "ashur" -> bname + "?! Ha! Let's burn it down to cinders!";
						case "capshun" -> "*Boss health bar appears.* " + bname + "?! Cue the dramatic soundtrack!";
						case "bloo" -> "Big foe. Hrn.";
						case "glitch" -> "\"B0SS_3NC0UNT3R: " + bname.toUpperCase(java.util.Locale.ROOT) + "!!\"";
						case "gem" -> ">_< !";
						case "bender" -> "(plants himself in front of you, growling fiercely!)";
						case "bones" -> "(snaps his jaws and circles between you and the boss!)";
						case "henry" -> "(Henry flattens his ears with a low, fierce growl)";
						case "nia" -> "(Nia arches her back and hisses fiercely!)";
						case "gdoodle" -> "(spreads her golden wings wide and HONKS defiantly!)";
						case "kw" -> "(crackles with violent static — ready to strike)";
						default -> t.r.animal() ? "(braces fiercely beside you!)" : bname + "!! Stay sharp — we've got your back!";
					}, Chatter.Kind.REACT);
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
					case "leo" -> "Guard is cracking. Press in.";
					case "celi" -> "We've got it on the ropes!! Finish it off!";
					case "cecil" -> "Halfway done! Told you we were too good for this thing!";
					case "apo" -> "It falters. Splendid — let us conclude this farce.";
					case "pearlq" -> "That's the spirit, sweetheart — halfway there! Give it everything!";
					case "fishy" -> "Splendid progress! Halfway vanquished — do keep up the fine work!";
					case "omega" -> "Its resolve breaks. Strike true.";
					case "demo" -> "Heh, half health already? Barely broke a sweat.";
					case "tul" -> "She's taking on water — halfway sunk! Press the broadside!!";
					case "pearl" -> "He's wobblin'! He's gonna fold! Don't drop the price NOW!";
					case "emerson" -> "It's tiring! Hold the line a little longer!";
					case "axel" -> "It's wobbling! KEEP GOING! It's WOBBLING!";
					case "gameboy" -> "HALF HEALTH! PHASE TWO! DO NOT STAND STILL!";
					case "aristo" -> "It's flagging! Finish it, before I say something clever!";
					case "axiom" -> "ENEMY AT 50 PERCENT. WE ARE AT 100. PROCEED.";
					case "patch" -> "It's got a CRACK! Hit it in the CRACK!";
					case "fract" -> "(it has cracked! It points, with one long ray: THERE)";
					case "galax" -> "Ba! BA! (it said OW!)";
					case "vivi" -> "It's flinching! Raise the price!";
					case "allie" -> "It's WINCING! I saw a WINCE! Keep going!";
					case "zib" -> "It is weakening! Do not let up!";
					case "steve" -> "half hp";
					case "vexis" -> "It is losing count of us! I remember that part! Keep going!";
					case "capshun" -> "*Phase two begins!* Halfway down — don't drop the controller now!";
					case "bloo" -> "Halfway. Keep going.";
					case "glitch" -> "\"HP_50%_R34CH3D!! F1N1SH_1T!!\"";
					case "gem" -> ":D !";
					case "bender" -> "(lets out a fierce, encouraging bark!)";
					case "bones" -> "(snaps his jaws eagerly — halfway through!)";
					case "henry" -> "(Henry lashes his tail, eyes locked on the weakening boss)";
					case "nia" -> "(Nia chirps fiercely, bell jingling!)";
					case "gdoodle" -> "(HONKS in fierce encouragement, gold feathers flashing!)";
					case "kw" -> "(arcs of lightning surge brighter around him)";
					default -> t.r.animal() ? "(surges forward with renewed energy!)" : "Halfway there — keep up the pressure!!";
				}, Chatter.Kind.REACT);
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
		Life.sayText(t, sunrise ? sunriseLine(t.r) : sunsetLine(t.r), Chatter.Kind.IDLE);
	}

	private static String sunriseLine(Roster.F r) {
		return switch (r.key) {
			case "fract" -> "(it opens like a shutter, and lets the morning through)";
			case "galax" -> "BA! (sun! SUN!)";
			case "vivi" -> "Good morning! It's already up nine percent!";
			case "allie" -> "GOOD MORNING, CITY! ...Morning, field!";
			case "zib" -> "Your star is coming up! It is cooking the enemy! USEFUL star!";
			case "steve" -> "mobs are burning";
			case "emerson" -> "Another one. I'll never be tired of being given another one.";
			case "axel" -> "It's ORANGE! Good MORNING, orange!";
			case "gameboy" -> "DAY LOADED! NEW QUESTS AVAILABLE!";
			case "aristo" -> "So THAT'S what it does before noon.";
			case "axiom" -> "SUN: RETURNED. AS ORDERED.";
			case "patch" -> "The dark cracked, and look what was IN it!";
			case "emma" -> "Look at that sunrise... brand new morning, brand new adventure!";
			case "leo" -> "Dawn breaks clean. Ready.";
			case "cecil" -> "Morning already? Alright, sun's up, looking good — let's roll.";
			case "celi" -> "Ugh, morning already... okay, fine, the sky actually looks pretty nice.";
			case "apo" -> "Ah, first light. Civilized hours return at last.";
			case "pearlq" -> "What a breathtaking sunrise, hon! Fair skies ahead of us today.";
			case "tul" -> "Red sky at morning? No — pure gold! Fair winds today, mate!";
			case "pearl" -> "Would ya look at that sunrise! And they're givin' it away!";
			case "vexis" -> "The star has come up again. Nobody is drinking it. I check, every morning.";
			case "fishy" -> "Good morning! What a positively radiant sunrise we have today!";
			case "omega" -> "Dawn breaks upon the horizon. Another day begins.";
			case "capshun" -> "*Sunrise montage cue.* A fresh episode begins.";
			case "bloo" -> "Sun up. Hrn.";
			case "glitch" -> "\"D4Y_CYCL3_R3S3T: G00D_M0RN1NG!\"";
			case "gem" -> ":)";
			case "bender" -> "(stretches out long in the morning sunlight, ears perked)";
			case "bones" -> "(his scales catch the warm pink light of dawn)";
			case "henry" -> "(Henry blinks lazily into the sunrise)";
			case "nia" -> "(Nia stretches toward the morning light with a tiny mew)";
			case "gdoodle" -> "(her golden feathers catch the first rays of dawn, shimmering)";
			case "kw" -> "(watches the sky brighten in quiet static)";
			default -> r.animal() ? "(gazes quietly toward the sunrise)" : "Look at that sunrise... feels good to start a fresh day out here.";
		};
	}

	private static String sunsetLine(Roster.F r) {
		return switch (r.key) {
			case "fract" -> "(it is gold, all over, and it holds it as long as it can)";
			case "galax" -> "Buh-bye, sun! Buh-bye!";
			case "vivi" -> "Gold! The whole SKY! Somebody get a bucket!";
			case "allie" -> "The sky's gone my COLORS! It's a FAN!";
			case "zib" -> "There goes the big light. Do not worry. It is on a schedule.";
			case "steve" -> "should sleep soon";
			case "emerson" -> "Lamps on. Let's see who's still out.";
			case "axel" -> "That's the whole kingdom, that color. Right there.";
			case "gameboy" -> "SCREEN DIMMING. SO PRETTY.";
			case "aristo" -> "It takes its bow every night, and it's never once asked for a review.";
			case "axiom" -> "LIGHT: FAILING. GUARD: DOUBLED. VIEW: EXCELLENT.";
			case "patch" -> "The sky's in pieces! It's the GOOD kind!";
			case "emma" -> "Whoa, look at the colors in the sky... sunsets out here never get old.";
			case "leo" -> "Dusk settling. Stay sharp.";
			case "cecil" -> "Whoa, check out that golden lighting — makes me look even better, right?";
			case "celi" -> "Okay, pause everything for a second... that sunset is actually gorgeous.";
			case "apo" -> "A remarkably tasteful sunset, I must concede.";
			case "pearlq" -> "How lovely the twilight paints the horizon, sweetheart. Thank you for sharing it.";
			case "tul" -> "A crimson horizon at dusk — every sailor's finest sight!";
			case "pearl" -> "Every night they put on a show like that. No tickets. Drives me nuts.";
			case "vexis" -> "It goes down, and nobody puts it out. I could watch that every night. I am going to.";
			case "fishy" -> "Oh, how splendidly the sky glows at twilight! Simply lovely.";
			case "omega" -> "Day yields to dusk. Watch the shadows lengthen.";
			case "keeper" -> "Golden hour — when day and night weave together for a fleeting breath.";
			case "capshun" -> "*Golden hour lighting activates.* Peak cinematography right there.";
			case "bloo" -> "Sun going down. Hrn.";
			case "glitch" -> "\"SUNS3T_SH4D3R.3X3: B34UT1FUL!\"";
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
