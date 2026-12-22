package net.blackmarket.companion.life;

import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.Cushion;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 3.4a: THEY NOTICE THE WORLD. Thunder near (they flinch and look up), you hurt or nearly dead, a big kill (a cheer, a bond
 * point), the rain coming on and the cold (each as they feel about it), a jukebox playing near (they dance till it stops), you
 * going to bed (they settle by you and say good morning), and you going through a portal (the ones near you come along).
 */
final class Reactions {
	private Reactions() {}

	static void init() {
		Sights.init();
		ServerLivingEntityEvents.AFTER_DAMAGE.register((e, src, dealt, taken, blocked) -> { if (e instanceof ServerPlayer p && taken > 0) hurt(p, taken); });
		ServerLivingEntityEvents.AFTER_DEATH.register(Reactions::death);
		EntitySleepEvents.START_SLEEPING.register((e, pos) -> { if (e instanceof ServerPlayer p) bed(p, pos); });
		EntitySleepEvents.STOP_SLEEPING.register((e, pos) -> { if (e instanceof ServerPlayer p) wake(p); });
		ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register(Reactions::portal);
		// 3.5o Feature #3: Rare Ore Hype when mining Diamond / Emerald / Ancient Debris!
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, be) -> {
			if (!level.isClientSide() && player instanceof ServerPlayer p) onBreakRareOre(p, state);
		});
	}

	static void tick(ServerPlayer p, Life.P pp, List<Life.S> crew, boolean fight) {
		ServerLevel level = (ServerLevel) p.level();
		if (pp.sleeping) for (Life.S st : crew) if (st.act.equals("bed") && st.arrived && st.lying == 0) Life.lie(st, 2);
		// thunder: a bolt within 48
		List<LightningBolt> bolts = Life.now - pp.lastThunder > 200 ? level.getEntitiesOfClass(LightningBolt.class, p.getBoundingBox().inflate(48), b -> b.tickCount <= Life.RATE + 1) : List.of();
		if (!bolts.isEmpty()) bolts.sort(java.util.Comparator.comparingDouble(b -> b.distanceToSqr(p)));
		if (!bolts.isEmpty() && Sights.bolt(p, crew, bolts.get(0))) pp.lastThunder = Life.now;
		else if (!bolts.isEmpty()) {
			pp.lastThunder = Life.now;
			for (Life.S st : crew) { if (Life.busy(st) && !st.f.isOrderedToSit()) continue; Life.gesture(st.f, "flinch", 14, -1); Life.face(st.f, st.r, "surprised", 40); }
			Life.S t = Life.pick(crew);
			if (t != null) { Life.say(t, "thunder", null, true); Life.gesture(t.f, "lookup", 40, -1); }
		}
		// the rain coming on, where you stand
		boolean rain = level.isRainingAt(p.blockPosition().above());
		if (rain && !pp.wasRaining && !fight) {
			List<Life.S> mind = new ArrayList<>();
			for (Life.S st : crew) if (!st.r.wet().equals("fine")) mind.add(st);
			Life.S t = Life.pick(mind);
			if (t != null && Life.say(t, "rain", null, false)) {
				boolean likes = t.r.wet().equals("likes");
				Life.gesture(t.f, likes ? "hop" : "shake", 20, -1);
				Life.face(t.f, t.r, likes ? "happy" : "sad", 60);
			}
		}
		pp.wasRaining = rain;
		// the cold: freezing, in powder snow, or out in a snowy place
		boolean cold = p.getTicksFrozen() > 0 || p.isInPowderSnow
			|| (level.getBiome(p.blockPosition()).value().coldEnoughToSnow(p.blockPosition(), level.getSeaLevel()) && level.canSeeSky(p.blockPosition().above()));
		pp.cold = cold;
		if (cold && !fight && Life.now - pp.lastColdSay > 6000) {
			List<Life.S> mind = new ArrayList<>();
			for (Life.S st : crew) if (!st.r.chill().equals("fine")) mind.add(st);
			Life.S t = Life.pick(mind);
			if (t != null && Life.say(t, "cold", null, false)) {
				pp.lastColdSay = Life.now;
				boolean likes = t.r.chill().equals("likes");
				Life.gesture(t.f, likes ? "hop" : "shiver", likes ? 20 : 60, -1);
				if (!likes) Life.particles(t.f, "minecraft:snowflake", 6);
			}
		}
		// a jukebox playing near: they dance till it stops (preppy followers get signature dance animations!)
		if (Life.now % 20 == 0) {
			boolean music = jukebox(level, p.blockPosition(), 16) || !Travelling.playing(p).isEmpty() && Life.now - pp.idleSince > 60;        // (3.5x: the Travelling Jukebox: they dance when you stop, and come along when you go)
			if (music && !fight) {
				Life.S first = null;
				for (Life.S st : crew) {
					if (st.f.distanceTo(p) >= 20) continue;
					String style = danceStyle(st.r.key);
					if (Life.free(st)) {
						Life.begin(st, "dance", 0); Life.gesture(st.f, style, 1200, -1); Life.face(st.f, st.r, "happy", 100);
						if (first == null) first = st;
					} else if (st.act.equals("dance") && Life.now - st.lastGesture > 900) {
						Life.gesture(st.f, style, 1200, -1); Life.face(st.f, st.r, "happy", 100);
					}
				}
				if (first != null && Life.now - pp.lastDance > 1200) {
					pp.lastDance = Life.now;
					Life.say(first, "dance", null, true);
					Life.particles(first.f, "minecraft:note", 5);
				} else if (first == null) {
					for (Life.S st : crew) if (st.act.equals("dance") && Life.chance(0.35)) {
						Life.particles(st.f, "minecraft:note", 2);
						if ("emma".equals(st.r.key) && Life.chance(0.4)) Life.particles(st.f, "minecraft:cherry_leaves", 4);
						else if ("gdoodle".equals(st.r.key) && Life.chance(0.4)) Life.particles(st.f, "minecraft:heart", 2);
						else if (("pearlq".equals(st.r.key) || "sovereign".equals(st.r.key) || "lightbringer".equals(st.r.key)) && Life.chance(0.4)) Life.particles(st.f, "minecraft:end_rod", 3);
						else if (("leo".equals(st.r.key) || "apo".equals(st.r.key)) && Life.chance(0.35)) Life.particles(st.f, "minecraft:flame", 2);
						else if (("celi".equals(st.r.key) || "fishy".equals(st.r.key)) && Life.chance(0.4)) Life.particles(st.f, "minecraft:splash", 4);
						else if ("tul".equals(st.r.key) && Life.chance(0.4)) Life.particles(st.f, "minecraft:snowflake", 3);
						else if (("keeper".equals(st.r.key) || "omega".equals(st.r.key) || "glitch".equals(st.r.key)) && Life.chance(0.4)) Life.particles(st.f, "minecraft:portal", 4);
						else if (("bloo".equals(st.r.key) || "ava".equals(st.r.key)) && Life.chance(0.35)) Life.particles(st.f, "minecraft:happy_villager", 2);
					}
				}
			} else if (pp.jukebox) for (Life.S st : crew) if (st.act.equals("dance")) Life.end(st);
			pp.jukebox = music;

			// 3.5n Pillar 2: Campfire hangouts (evening/night or rain, standing still near a lit campfire)
			tickCampfire(level, p, pp, crew, fight);
		}

		// 3.5n Pillar 2 & 4 + 3.5o Feature #3 & #5: Cozy reactions & everyday utility quirks
		tickCreeperWarn(level, p, pp, crew);
		tickFishing(level, p, pp, crew, fight);
		tickSnack(p, pp, crew, fight);
		if (Life.now % 40 == 0) {
			tickWorldAtmosphere(level, p, pp, crew, fight);
			tickCushionBond(p, pp, crew, fight);
			tickUtilityQuirks(level, p, pp, crew, fight);
		}
	}

	/** 3.5o Feature #3: Creeper ambush warning when a Creeper starts hissing within 7.5 blocks */
	private static void tickCreeperWarn(ServerLevel level, ServerPlayer p, Life.P pp, List<Life.S> crew) {
		if (crew.isEmpty() || Life.now - pp.lastCreeperWarn < 300) return;
		List<Creeper> creepers = level.getEntitiesOfClass(Creeper.class, p.getBoundingBox().inflate(7.5), c -> c.isAlive() && c.getSwellDir() > 0);
		if (creepers.isEmpty()) return;
		Creeper c = creepers.get(0);
		Life.S t = Life.pick(crew);
		if (t == null) return;
		pp.lastCreeperWarn = Life.now;
		t.lookId = c.getId(); t.lookUntil = Life.now + 40;
		Life.face(t.f, t.r, "surprised", 50);
		if (!Life.busy(t)) Life.gesture(t.f, "flinch", 16, c.getId());
		Life.sayText(t, switch (t.r.key) {
			case "emma" -> "CREEPER! Watch out — jump back!!";
			case "leo" -> "Creeper! Shield up — move!";
			case "celi" -> "WHOA, CREEPER!! Move, move, MOVE!";
			case "tul" -> "Fuse is lit — CREEPER AT YOUR BACK!";
			case "pearl" -> "Fella behind ya looks like he's about to CLOSE EARLY! MOVE!";
			case "gem" -> "?!";
			case "bender" -> "(BARK! BARK! He tugs back frantically at the hissing Creeper!)";
			case "bones" -> "(snaps his jaws urgently toward the hissing Creeper!)";
			case "henry" -> "(Henry puffs up and hisses sharply at the Creeper!)";
			case "nia" -> "(Nia lets out an alarmed yowl toward the Creeper!)";
			case "gdoodle" -> "(SHRIEKING GOLDEN HONK at the hissing Creeper!)";
			case "kw" -> "(violent warning crackle of static!)";
			default -> t.r.animal() ? "(alerts you urgently to the hissing Creeper!)" : "Watch out — Creeper's about to blow!!";
		}, Chatter.Kind.URGENT);
		Life.at(p, "playsound minecraft:block.note_block.pling player @a[distance=..12] ~ ~ ~ 0.9 1.85");
	}

	/** 3.5o Feature #3: Fishing Buddy — settle by the water, watch the bobber, cheer catches or tease junk! */
	private static void tickFishing(ServerLevel level, ServerPlayer p, Life.P pp, List<Life.S> crew, boolean fight) {
		boolean fishing = p.fishing != null && p.fishing.isAlive();
		if (fishing && !fight) {
			int sittingBy = 0;
			for (Life.S st : crew) {
				if (st.f.distanceTo(p) > 16) continue;
				if (st.act.equals("fish")) {
					st.lookId = p.fishing.getId(); st.lookUntil = Life.now + 30;
					sittingBy++;
					continue;
				}
				if (Life.free(st) && st.scene == null && sittingBy < 2) {
					double side = (sittingBy == 0 ? 1.8 : -1.8);
					Vec3 look = p.getLookAngle().multiply(1, 0, 1);
					if (look.lengthSqr() < 0.01) look = new Vec3(0, 0, 1);
					look = look.normalize();
					Vec3 right = new Vec3(-look.z, 0, look.x);
					Life.begin(st, "fish", 0);
					Life.go(st, p.position().add(right.scale(side)), 1.2, 0.72);
					st.lookId = p.fishing.getId(); st.lookUntil = Life.now + 40;
					sittingBy++;
				}
			}
		} else if (pp.wasFishing && !fishing && !fight && Life.now - pp.lastFishSay > 400) {
			// Just reeled in! Check for a fresh catch flying toward the player
			List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(10), ie -> ie.tickCount <= 12 && !ie.getItem().isEmpty());
			if (!drops.isEmpty()) {
				String id = BuiltInRegistries.ITEM.getKey(drops.get(0).getItem().getItem()).getPath();
				boolean junk = id.equals("leather_boots") || id.equals("stick") || id.equals("rotten_flesh") || id.equals("bowl") || id.equals("string") || id.equals("bone") || id.equals("lily_pad") || id.equals("tripwire_hook");
				boolean good = id.contains("cod") || id.contains("salmon") || id.contains("fish") || id.equals("enchanted_book") || id.equals("name_tag") || id.equals("nautilus_shell") || id.equals("saddle") || id.equals("bow") || id.equals("fishing_rod");
				if (junk || good) {
					Life.S t = Life.pick(crew);
					if (t != null) {
						pp.lastFishSay = Life.now;
						if (good) {
							Life.sayText(t, switch (t.r.key) {
								case "emma" -> "Ooh, nice catch!! Look at that!";
								case "celi" -> "Ha! Now THAT'S a proper catch!";
								case "chef" -> "Fresh off the line! Hand it over and I'll sear it up!";
								case "fishy" -> "...Wait. We're not eating that one right in front of me, are we?";
								case "gem" -> ":D";
								case "bender" -> "(tail wagging furiously at the fresh catch!)";
								case "bones" -> "(snaps eagerly at the fresh fish — happy blubs!)";
								case "henry" -> "(Henry's eyes go wide as saucers — loud purr!)";
								case "nia" -> "(Nia chirps excitedly at the fish, bell jingling!)";
								case "gdoodle" -> "(flaps her golden wings with an excited HONK!)";
								case "kw" -> "It thought it had got away. They always do.";
								default -> t.r.animal() ? "(cheers happily at your catch!)" : "Nice reel! Great catch!";
							}, Chatter.Kind.REACT);
							Life.face(t.f, t.r, "happy", 60);
							if (!Life.busy(t)) Life.gesture(t.f, "cheer", 26, p.getId());
							Life.particles(t.f, "minecraft:happy_villager", 5);
							Memory.gain(t, 1);
						} else {
							Life.sayText(t, switch (t.r.key) {
								case "emma" -> "Pfft — hey, maybe someone really needed that soggy old boot!";
								case "celi" -> "Hahaha, cleaning up the river one piece of junk at a time!";
								case "tul" -> "Har! Seen better treasure washed up on a sandbar — cast again!";
								case "pearl" -> "That's a boot. I can sell a boot. I NEED the other boot.";
								case "gem" -> "lol";
								case "bender" -> "(sniffs the soggy catch and sneezes politely)";
								case "bones" -> "(blinks at the soggy catch with an unimpressed blub)";
								case "henry" -> "(Henry gives the junk a deeply unimpressed look)";
								case "nia" -> "(Nia pokes the soggy catch once, then walks away)";
								case "gdoodle" -> "(honks in mild golden amusement at the soggy catch)";
								case "kw" -> "You waited all that time. For that. And you're still smiling.";
								default -> t.r.animal() ? "(tilts head at the soggy catch)" : "Heh, better luck on the next cast!";
							}, Chatter.Kind.REACT);
							Life.face(t.f, t.r, "happy", 50);
							if (!Life.busy(t)) Life.gesture(t.f, "laugh", 28, p.getId());
						}
					}
				}
			}
		}
		pp.wasFishing = fishing;
	}

	/** 3.5o Feature #3: Rare Ore Hype (Diamond, Emerald, Ancient Debris) */
	private static void onBreakRareOre(ServerPlayer p, BlockState state) {
		if (!Roster.ready()) return;
		String ore = (state.is(Blocks.DIAMOND_ORE) || state.is(Blocks.DEEPSLATE_DIAMOND_ORE)) ? "diamonds"
			: (state.is(Blocks.EMERALD_ORE) || state.is(Blocks.DEEPSLATE_EMERALD_ORE)) ? "emeralds"
			: state.is(Blocks.ANCIENT_DEBRIS) ? "Ancient Debris"
			: null;
		if (ore == null) return;
		Life.P pp = Life.player(p);
		if (Life.now - pp.lastOreSay < 1800) return;
		List<Life.S> crew = Life.crew(p);
		crew.removeIf(st -> st.f.distanceTo(p) > 16);
		if (crew.isEmpty()) return;
		Life.S t = Life.pick(crew);
		pp.lastOreSay = Life.now;
		t.lookId = p.getId(); t.lookUntil = Life.now + 50;
		Life.face(t.f, t.r, "happy", 70);
		if (!Life.busy(t)) Life.gesture(t.f, "hop", 20, p.getId());
		Life.particles(t.f, "minecraft:end_rod", 8);
		Life.sayText(t, switch (t.r.key) {
			case "emma" -> "Ooh, " + ore + "!! Shiny! Check if there's more in the vein!";
			case "leo" -> "Good eye — " + ore + ". Solid haul.";
			case "tul" -> "Arr, " + ore + "! Now THAT'S proper plunder!";
			case "pearl" -> ore + "! Hoo! Now that sells itself!";
			case "pearlq" -> "Exquisite! Fresh " + ore + " — what a splendid find!";
			case "gem" -> ":O !";
			case "bender" -> "(sniffs the glittering " + ore + " with an approving woof!)";
			case "bones" -> "(circles the sparkling " + ore + " with happy bubbles!)";
			case "henry" -> "(Henry bats curiously at a glimmering fleck of " + ore + ")";
			case "nia" -> "(Nia's eyes gleam brightly at the shiny " + ore + "!)";
			case "gdoodle" -> "(fluffs her gold feathers and lets out an appreciative HONK at the " + ore + "!)";
			case "kw" -> "(one tendril points at the " + ore + ", very casually)";
			default -> t.r.animal() ? "(eyes the glittering " + ore + " excitedly!)" : "Whoa, " + ore + "! Nice find!";
		}, Chatter.Kind.REACT);
		Memory.gain(t, 1);
	}

	static boolean fedToday(ServerPlayer p, Life.S st) { return Bonds.of(p.getUUID(), st.r.key).lastFedDay == p.level().getDefaultClockTime() / 24000L; }

	/** 3.5o Feature #3: Snack / Picnic Reactions when the player eats food */
	private static void tickSnack(ServerPlayer p, Life.P pp, List<Life.S> crew, boolean fight) {
		if (fight || crew.isEmpty() || !p.isUsingItem()) return;
		ItemStack use = p.getUseItem();
		if (use.isEmpty() || !use.has(DataComponents.FOOD)) return;
		for (Life.S st : crew) if (st.f.distanceTo(p) <= 10) { st.lookId = p.getId(); st.lookUntil = Life.now + 35; }
		if (Life.now - pp.lastSnackSay < 2400) return;
		pp.lastSnackSay = Life.now;
		// Prefer food-motivated buddies first (dogs & Chef), then anyone else!
		Life.S t = null;
		for (Life.S st : crew) {
			if (fedToday(p, st)) continue;
			if (st.f.distanceTo(p) <= 12 && ("chef".equals(st.r.key) || "gdoodle".equals(st.r.key) || "bender".equals(st.r.key) || "henry".equals(st.r.key))) { t = st; break; }
		}
		if (t == null) t = Life.pick(crew.stream().filter(x -> !fedToday(p, x)).toList());          // (3.5v: eaten today: no begging)
		if (t == null) return;
		String food = use.getHoverName().getString();
		if ("bender".equals(t.r.key)) {
			Life.sayText(t, "(stares intently at your " + food + ", tail wagging at full speed!)", Chatter.Kind.REACT);
			if (!Life.busy(t)) Life.gesture(t.f, "wag", 36, p.getId());
			Life.face(t.f, t.r, "happy", 60);
		} else if ("gdoodle".equals(t.r.key)) {
			Life.sayText(t, "(eyes your " + food + " hopefully with a soft golden honk!)", Chatter.Kind.REACT);
			if (!Life.busy(t)) Life.gesture(t.f, "hop", 20, p.getId());
			Life.face(t.f, t.r, "happy", 60);
		} else if ("henry".equals(t.r.key) || "nia".equals(t.r.key)) {
			Life.sayText(t, "(" + t.r.name + " stares unblinkingly at your " + food + ", purring hopefully)", Chatter.Kind.REACT);
			Life.face(t.f, t.r, "happy", 60);
		} else if ("bones".equals(t.r.key)) {
			Life.sayText(t, "(watches your " + food + " with big, hopeful shark eyes)", Chatter.Kind.REACT);
			Life.face(t.f, t.r, "happy", 60);
		} else if ("gem".equals(t.r.key)) {
			Life.sayText(t, "o3o", Chatter.Kind.REACT);
		} else if ("kw".equals(t.r.key)) {
			Life.sayText(t, "(watches you eat, as if somebody might explain it to him)", Chatter.Kind.REACT);
		} else if ("chef".equals(t.r.key)) {
			Life.sayText(t, "Mmm, " + food + "? Decent choice — though give me two minutes with a skillet and I'd make it five-star!", Chatter.Kind.REACT);
			if (!Life.busy(t)) Life.gesture(t.f, "nod", 24, p.getId());
			Life.face(t.f, t.r, "happy", 60);
		} else if (t.r.animal()) {
			Life.sayText(t, "(watches your " + food + " with bright, hopeful eyes)", Chatter.Kind.REACT);
			Life.face(t.f, t.r, "happy", 50);
		} else {
			Life.sayText(t, switch (t.r.key) {
				case "emma" -> "Ooh, snack break! Save me a bite of that " + food + "!";
				case "celi" -> "Hey, don't hog all the " + food + " — adventure makes me hungry too!";
				case "pearl" -> "Nice " + food + "! What'd ya pay? ...I coulda got ya that for HALF.";
				case "pearlq" -> "A delightful little picnic break. Do enjoy your " + food + "!";
				default -> "Good call grabbing a bite — stay topped up!";
			}, Chatter.Kind.REACT);
			Life.face(t.f, t.r, "happy", 50);
		}
	}

	/** 3.5o Feature #5: Signature Everyday Utility Quirks (non-combat, zero overlap with duo/trio buffs) */
	private static void tickUtilityQuirks(ServerLevel level, ServerPlayer p, Life.P pp, List<Life.S> crew, boolean fight) {
		if (fight || pp.sleeping || crew.isEmpty()) return;
		for (Life.S st : crew) {
			if (st.f.isOrderedToSit() || st.f.distanceTo(p) > 14) continue;
			// 1. Chef tosses a warm snack when your hunger drops <= 12 (6 shanks), 3-min CD
			if ("chef".equals(st.r.key) && p.getFoodData().getFoodLevel() <= 12 && Life.now - pp.lastChefSnack > 3600) {
				pp.lastChefSnack = Life.now;
				ItemStack snack = switch (ThreadLocalRandom.current().nextInt(3)) {
					case 0 -> new ItemStack(Items.COOKED_BEEF, 2);
					case 1 -> new ItemStack(Items.BAKED_POTATO, 3);
					default -> new ItemStack(Items.PUMPKIN_PIE, 1);
				};
				if (!p.getInventory().add(snack)) Life.give(p, snack);
				Life.sayText(st, "Your stomach's growling louder than a Ravager! Here — fresh off my stove, eat up!", Chatter.Kind.REACT);
				Life.face(st.f, st.r, "happy", 70);
				if (!Life.busy(st)) Life.gesture(st.f, "cheer", 26, p.getId());
				Life.particles(st.f, "minecraft:flame", 6);
				Life.at(p, "playsound minecraft:entity.item.pickup player @a[distance=..10] ~ ~ ~ 0.7 1.3");
			}
			// 2. Apophiss / Lightbringer gentle lantern glow in pitch-black caves/darkness
			if (("apo".equals(st.r.key) || "lightbringer".equals(st.r.key)) && level.getMaxLocalRawBrightness(p.blockPosition()) <= 3) {
				Life.particles(st.f, "minecraft:end_rod", 3);
				p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 120, 0, true, false, false));
				if (Life.now - pp.lastLightQuirk > 4800) {
					pp.lastLightQuirk = Life.now;
					Life.sayText(st, "apo".equals(st.r.key)
						? "Pitch dark down here... stay close to my golden glow, friend."
						: "Let my light guide your steps through the dark.", Chatter.Kind.IDLE);
					Life.face(st.f, st.r, "happy", 60);
				}
			}
			// 3. Pistachio treasure-nose alert near chests/barrels or rare ores (2-min CD)
			if ("pistachio".equals(st.r.key) && Life.now - pp.lastTreasureQuirk > 2400) {
				BlockPos found = findTreasureNearby(level, p.blockPosition(), 6);
				if (found != null) {
					pp.lastTreasureQuirk = Life.now;
					Life.sayText(st, "Ooh! My nose is twitching — there's loot or something shiny right nearby!", Chatter.Kind.REACT);
					Life.face(st.f, st.r, "happy", 70);
					if (!Life.busy(st)) Life.gesture(st.f, "hop", 20, p.getId());
					Life.at(st.f, String.format(java.util.Locale.ROOT, "particle minecraft:happy_villager %d.5 %d.7 %d.5 0.3 0.3 0.3 0.02 8", found.getX(), found.getY(), found.getZ()));
				}
			}
		}
	}

	private static BlockPos findTreasureNearby(ServerLevel level, BlockPos c, int r) {
		for (BlockPos bp : BlockPos.betweenClosed(c.offset(-r, -3, -r), c.offset(r, 3, r))) {
			BlockState bs = level.getBlockState(bp);
			if (bs.is(Blocks.DIAMOND_ORE) || bs.is(Blocks.DEEPSLATE_DIAMOND_ORE) || bs.is(Blocks.EMERALD_ORE)
				|| bs.is(Blocks.DEEPSLATE_EMERALD_ORE) || bs.is(Blocks.ANCIENT_DEBRIS)
				|| bs.getBlock() instanceof ChestBlock || bs.getBlock() instanceof BarrelBlock) {
				return bp.immutable();
			}
		}
		return null;
	}

	/** Signature jukebox / emote dance style for all 30 Life Engine followers */
	static String danceStyle(String key) {
		return switch (key) {
			case "emma" -> "dance_twirl";
			case "pearlq", "sovereign", "lightbringer" -> "dance_waltz";
			case "gdoodle", "bender", "henry", "nia", "bones" -> "dance_zoom";
			case "ava", "celi", "bloo", "fishy", "gem", "capshun" -> "dance_pop";
			case "leo", "tul", "demo", "kw", "chef", "kettle", "neighbor" -> "dance_march";
			case "apo", "omega", "glitch", "keeper", "dennis" -> "dance_float";
			case "cecil", "ashur", "pistachio" -> "dance_sway";
			default -> "dance";
		};
	}

	/** 3.5n Pillar 2: Cozy Campfire Hangouts during night or rain when resting near a lit campfire */
	private static void tickCampfire(ServerLevel level, ServerPlayer p, Life.P pp, List<Life.S> crew, boolean fight) {
		if (fight || pp.sleeping || Life.now - pp.idleSince < 100) return;
		long tod = level.getDefaultClockTime() % 24000L;
		boolean cozyTime = tod >= 12000L || level.isRaining();
		if (!cozyTime) return;
		BlockPos fire = findLitCampfire(level, p.blockPosition(), 8);
		if (fire == null) return;
		Vec3 fc = Vec3.atBottomCenterOf(fire);
		int gathered = 0;
		Life.S talker = null;
		int idx = 0;
		for (Life.S st : crew) {
			if (st.f.distanceToSqr(fc) > 14 * 14) continue;
			if (st.act.equals("campfire")) {
				gathered++;
				if (talker == null) talker = st;
				if (st.arrived) {
					st.lookId = p.getId(); st.lookUntil = Life.now + 40;
					if (Life.chance(0.22)) Life.particles(st.f, "minecraft:heart", 1);
				}
				continue;
			}
			if (Life.free(st) && st.scene == null && gathered < 4) {
				double ang = (idx++ * 1.55) + (p.getYRot() * Math.PI / 180.0);
				Vec3 spot = fc.add(Math.cos(ang) * 2.1, 0, Math.sin(ang) * 2.1);
				Life.begin(st, "campfire", 600);
				Life.go(st, spot, 1.0, 0.72);
				Life.face(st.f, st.r, "happy", 100);
				gathered++;
				if (talker == null) talker = st;
			}
		}
		if (talker != null && Life.now - pp.lastCampfire > 3600) {
			pp.lastCampfire = Life.now;
			Life.sayText(talker, campfireLine(talker.r), Chatter.Kind.IDLE);
			Life.face(talker.f, talker.r, "happy", 100);
			Life.particles(talker.f, "minecraft:flame", 4);
		}
	}

	private static BlockPos findLitCampfire(ServerLevel level, BlockPos center, int r) {
		BlockPos best = null;
		double bd = r * r + 1;
		for (BlockPos bp : BlockPos.betweenClosed(center.offset(-r, -2, -r), center.offset(r, 2, r))) {
			BlockState bs = level.getBlockState(bp);
			if (bs.getBlock() instanceof CampfireBlock && bs.getValue(CampfireBlock.LIT)) {
				double d = bp.distSqr(center);
				if (d < bd) { bd = d; best = bp.immutable(); }
			}
		}
		return best;
	}

	private static String campfireLine(Roster.F r) {
		return switch (r.key) {
			case "emma" -> "Nothing beats warming up by a campfire with everyone after a long day.";
			case "leo" -> "Fire's steady. I'll take first watch.";
			case "celi" -> "Okay, even I have to admit — a warm campfire hits different.";
			case "tul" -> "Cracklin' embers and good company. Now that's a proper camp!";
			case "pearl" -> "Warm feet, full till. Can't complain. I'll try, gimme a minute.";
			case "chef" -> "Hold on — if we had skewers I'd be roasting dinner over these coals right now!";
			case "apo" -> "A humble flame, yet even the sun began as a spark. Rest easy.";
			case "demo" -> "Warmth in the dark... don't get too comfortable, but enjoy the quiet.";
			case "pearlq" -> "How wonderfully cozy. Let us stay by the firelight a little while longer.";
			case "gdoodle" -> "(tucks her beak under a golden wing beside the crackling campfire)";
			case "bender" -> "(folds himself in half warm by the embers with a contented huff)";
			case "henry" -> "(Henry curls tightly near the warm embers, purring softly)";
			case "nia" -> "(Nia loafs contentedly by the firelight, eyes half-closed)";
			case "bones" -> "(hovers warmly near the crackling fire with a sleepy blub)";
			case "kw" -> "(hums quietly beside the embers, sparks softening)";
			case "gem" -> "^-^";
			default -> r.animal() ? "(settles comfortably beside the warm campfire)" : "That campfire feels great — nice to slow down and catch our breath.";
		};
	}

	/** 3.5n Pillar 2: Biome, Dimension, and Dread Night awareness for the 30 Life Engine followers */
	private static void tickWorldAtmosphere(ServerLevel level, ServerPlayer p, Life.P pp, List<Life.S> crew, boolean fight) {
		if (fight || pp.sleeping || crew.isEmpty()) return;
		// Dread Night onset reaction
		boolean dread = Life.server != null && ChaosGem.isDreadNight(Life.server);
		if (dread && !pp.wasDreadNight) {
			pp.wasDreadNight = true;
			Life.S t = Life.pick(crew);
			if (t != null) {
				Life.sayText(t, dreadLine(t.r), Chatter.Kind.REACT);
				Life.face(t.f, t.r, "surprised", 80);
				if (!Life.busy(t)) Life.gesture(t.f, "flinch", 18, -1);
			}
			return;
		}
		if (!dread) pp.wasDreadNight = false;

		// Dimension / Atmospheric Biome commentary
		String dim = level.dimension().identifier().getPath();
		String bio = level.getBiome(p.blockPosition()).unwrapKey().map(k -> k.identifier().getPath()).orElse("");
		String place = dim.equals("the_nether") ? "nether"
			: dim.equals("the_end") ? "end"
			: bio.contains("deep_dark") ? "deep_dark"
			: bio.contains("cherry_grove") ? "cherry_grove"
			: bio.contains("pale_garden") ? "pale_garden"
			: bio.contains("mushroom") ? "mushroom"
			: "";
		if (place.isEmpty()) { pp.lastPlace = ""; return; }
		if (!place.equals(pp.lastPlace) && Life.now - pp.lastBiomeSay > 3600) {
			pp.lastPlace = place;
			pp.lastBiomeSay = Life.now;
			Life.S t = Life.pick(crew);
			if (t != null) {
				Life.sayText(t, placeLine(t.r, place), Chatter.Kind.IDLE);
				String mood = (place.equals("cherry_grove") || place.equals("mushroom")) ? "happy" : "surprised";
				Life.face(t.f, t.r, mood, 70);
				if (!Life.busy(t)) Life.gesture(t.f, mood.equals("happy") ? "hop" : "lookup", 24, -1);
			}
		}
	}

	private static String dreadLine(Roster.F r) {
		return switch (r.key) {
			case "emma" -> "The sky just turned wrong... stay close to me, okay? It's a Dread Night!";
			case "leo" -> "Dread Night. Blades ready. Stay close.";
			case "celi" -> "Ugh, Dread Night chills! Stick together and watch the shadows!";
			case "apo" -> "A Dread Night falls. Keep my sunlight close — do not let the dark isolate you.";
			case "demo" -> "Heh... Dread Night. Stay sharp; the things out tonight don't play fair.";
			case "gem" -> "ToT";
			case "bender" -> "(ears flatten and a low warning growl rumbles as the Dread Night falls)";
			case "bones" -> "(circles tightly beside you as the sky turns dark with Dread)";
			case "henry" -> "(Henry's fur bristles at the unnatural Dread Night sky)";
			case "nia" -> "(Nia presses close to your leg, hissing softly at the Dread Night)";
			case "gdoodle" -> "(hisses nervously and spreads her golden wings against the Dread Night)";
			case "kw" -> "They'll come to ME first tonight. Old habit. Stay close, and let them be disappointed.";
			case "keeper" -> "The threads pull taut... a Dread Night has begun. Hold fast to your crew.";
			default -> r.animal() ? "(bristles uneasily as the Dread Night settles in)" : "Something's wrong with the night sky... a Dread Night! Stay close!";
		};
	}

	private static String placeLine(Roster.F r, String place) {
		if (r.animal() || "kw".equals(r.key)) {
			if ("gem".equals(r.key)) {
				return switch (place) {
					case "cherry_grove", "mushroom" -> ":D";
					case "end" -> ":O ...";
					default -> ">_<";
				};
			}
			return switch (place) {
				case "cherry_grove" -> "gdoodle".equals(r.key) ? "(snaps playfully at drifting pink petals with a happy honk!)" : "(watches the falling cherry petals with bright, curious eyes)";
				case "mushroom" -> "(sniffs the giant mushrooms curiously, relaxed and at ease)";
				case "nether" -> "(bristles against the blistering Nether heat, staying close to you)";
				case "end" -> "(peers nervously out over the endless End void, sticking right by you)";
				case "deep_dark" -> "(goes dead silent in the Deep Dark, stepping softly beside you)";
				default -> "(glances warily at the pale, shadowy trees)";
			};
		}
		String key = r.key;
		return switch (place) {
			case "nether" -> switch (key) {
				case "emma" -> "Whoa, it's scorching down here! Watch your step around all that lava!";
				case "celi" -> "No water anywhere down here... let's make this quick, yeah?";
				case "leo" -> "Nether heat's brutal. Watch for ghasts.";
				case "tul" -> "My frost's hissin' in this heat! Good thing I pack extra chill!";
				case "pearl" -> "I'm a PENGUIN! In the NETHER! Who planned this route?!";
				default -> "Whew, the Nether never gets any cooler. Stay sharp!";
			};
			case "end" -> switch (key) {
				case "emma" -> "All that endless void below... stay right beside me, okay?";
				case "pearl" -> "No walls, no floor, no RENT. Watch your step, sweetheart.";
				case "keeper" -> "The End — where loose threads unravel into starlight. Tread lightly.";
				default -> "Don't look down into the void... and don't stare at the Endermen!";
			};
			case "deep_dark" -> switch (key) {
				case "leo" -> "Deep Dark. Quiet steps.";
				case "pearl" -> "(whispers, which for him is just talkin') I can do quiet. This is me doin' quiet.";
				case "emma" -> "(whispers) Sculk everywhere... let's tiptoe, okay?";
				case "demo" -> "Sculk sensors... breathe quiet, move smart.";
				default -> "(whispers) Deep Dark... watch the sensors and stay quiet!";
			};
			case "cherry_grove" -> switch (key) {
				case "emma" -> "Cherry blossoms! Oh, I love it here — look at all the pink petals!";
				case "pearl" -> "Petals by the bagful! 'Genuine royal confetti'. We're rich.";
				case "pearlq" -> "What a lovely cherry grove — practically made for a stroll.";
				default -> "Whoa, cherry blossoms everywhere! What a peaceful spot.";
			};
			case "pale_garden" -> switch (key) {
				case "emma" -> "This Pale Garden gives me goosebumps... keep your eyes on the trees.";
				case "leo" -> "Pale oak. Watch your back.";
				case "pearl" -> "No colour, no birds, no customers. Three stars.";
				default -> "Creepy quiet in this Pale Garden... watch the shadows between the trunks.";
			};
			default -> "Mushroom islands! At least nothing hostile spawns out here — nice breather.";
		};
	}

	/** 3.5n Pillar 4: Inseparable+ (Bond Level 5+) heartfelt Cushion Moment */
	private static void tickCushionBond(ServerPlayer p, Life.P pp, List<Life.S> crew, boolean fight) {
		if (fight || pp.sleeping || !(p.getVehicle() instanceof Cushion)) return;
		if (Life.now - pp.lastCushionBond < 6000) return;
		Life.S best = null;
		int bestPts = -1;
		for (Life.S st : crew) {
			if (st.f.distanceTo(p) > 6.5 || !(st.f.getVehicle() instanceof Cushion)) continue;
			int pts = Bonds.of(p.getUUID(), st.r.key).pts;
			if (Roster.bondLevel(pts) >= 5 && pts > bestPts) { bestPts = pts; best = st; }
		}
		if (best == null) return;
		pp.lastCushionBond = Life.now;
		String line = switch (best.r.key) {
			case "emma" -> "Sitting right here with you like this... honestly, it's my favorite part of every adventure.";
			case "leo" -> "My shield is yours. Good to rest.";
			case "celi" -> "Don't make a big deal out of it, okay? ...I'm really glad you're my partner.";
			case "pearlq" -> "In all my travels, I have never known finer company than right beside you.";
			case "apo" -> "Beside you, even the quietest hour shines like noon. Thank you for walking with me.";
			case "gdoodle" -> "(rests a warm golden wing gently against your shoulder with a soft honk)";
			case "bender" -> "(folds himself warmly against your side on the cushion with a blissful sigh)";
			case "henry" -> "(Henry curls up right beside you, purring loud enough to feel)";
			case "nia" -> "(Nia leans warmly against you, purring softly)";
			case "bones" -> "(rests his snout gently near your knee with a warm, sleepy blub)";
			case "kw" -> "(he keeps to your side. He's dimmed himself, so you can see the stars.)";
			case "gem" -> "<3";
			default -> best.r.animal() ? "(leans warmly beside you on the cushion)" : "Just sitting here together after everything we've been through... wouldn't trade it for anything.";
		};
		Life.sayText(best, line, Chatter.Kind.IDLE);
		Life.face(best.f, best.r, "love", 120);
		best.lookId = p.getId(); best.lookUntil = Life.now + 100;
		Life.particles(best.f, "minecraft:heart", 6);
		Life.particles(p, "minecraft:heart", 4);
		Life.at(p, "playsound minecraft:block.amethyst_block.chime player @a[distance=..12] ~ ~ ~ 0.6 1.45");
		p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, 0, false, true));
		Memory.gain(best, 2);
	}

	static boolean jukebox(ServerLevel level, BlockPos at, int r) {
		int cx = at.getX() >> 4, cz = at.getZ() >> 4;
		for (int x = cx - 1; x <= cx + 1; x++) for (int z = cz - 1; z <= cz + 1; z++) {
			if (!level.hasChunk(x, z)) continue;
			for (BlockEntity be : level.getChunk(x, z).getBlockEntities().values())
				if (be instanceof JukeboxBlockEntity j && be.getBlockPos().distSqr(at) < r * r && j.getSongPlayer().isPlaying()) return true;
		}
		return false;
	}

	/** you hurt (a real hit), or nearly dead */
	static void hurt(ServerPlayer p, float taken) {
		if (!Roster.ready()) return;
		Life.P pp = Life.player(p);
		List<Life.S> crew = Life.crew(p);
		crew.removeIf(st -> st.f.distanceTo(p) > 20);
		if (crew.isEmpty()) return;
		if (p.getHealth() <= 6.0f && !pp.wasLow) {
			pp.wasLow = true;
			// 3.5n Pillar 4: Close friends+ (Bond Level 3+) Clutch Save (5-min cooldown)
			if (Life.now - pp.lastClutch > 6000) {
				Life.S saver = null;
				int bestPts = -1;
				for (Life.S st : crew) {
					if (st.f.isOrderedToSit() || st.f.isNoAi()) continue;
					int pts = Bonds.of(p.getUUID(), st.r.key).pts;
					if (Roster.bondLevel(pts) >= 3 && pts > bestPts) { bestPts = pts; saver = st; }
				}
				if (saver != null) {
					pp.lastClutch = Life.now;
					pp.lastLowSay = Life.now;
					triggerClutchSave(p, saver);
					return;
				}
			}
			if (Life.now - pp.lastLowSay > 600) {
Hearts.remember(p, "close"); for (Life.S c : crew) Hearts.feel(c, -20);
				pp.lastLowSay = Life.now;
				Life.S t = Life.pick(crew);
				Life.say(t, "low", null, true);
				Life.face(t.f, t.r, "surprised", 60);
				for (Life.S st : crew) { st.lookId = p.getId(); st.lookUntil = Life.now + 40; }
			}
			return;
		}
		if (p.getHealth() > 10) pp.wasLow = false;
		if (taken >= 4 && Life.now - pp.lastHurtSay > 400) {
			pp.lastHurtSay = Life.now;
			Life.S t = Life.pick(crew);
			if (Life.say(t, "hurt", null, false)) { Life.face(t.f, t.r, "surprised", 30); t.lookId = p.getId(); t.lookUntil = Life.now + 30; }
		}
	}

	/** 3.5n Pillar 4: Close friends+ Bond Perk — Clutch Save bursts foes back and shields you when HP drops <= 3 hearts */
	private static void triggerClutchSave(ServerPlayer p, Life.S saver) {
		Component banner = Component.empty()
			.append(Component.literal("✦ CLUTCH SAVE: ").withStyle(Style.EMPTY.withColor(TextColor.fromRgb(0xFFD060)).withBold(true)))
			.append(Component.literal(saver.r.name + " shields you!").withStyle(Style.EMPTY.withColor(TextColor.fromRgb(saver.r.col)).withBold(true)))
			.append(Component.literal(" ✦").withStyle(Style.EMPTY.withColor(TextColor.fromRgb(0xFFD060)).withBold(true)));
		p.sendOverlayMessage(banner);
		String line = switch (saver.r.key) {
			case "emma" -> "Not on my watch! Hang on — I've got you!";
			case "leo" -> "Behind my shield. Now.";
			case "celi" -> "Hey, don't you dare fall! Back off, all of you!";
			case "apo" -> "Solar ward! Rise — your light isn't going out here!";
			case "demo" -> "Tch... stay standing! I'm not done fighting beside you!";
			case "tul" -> "Hold the line! Catch your breath — I'll shove 'em back!";
			case "pearl" -> "Hey! HEY! Pick on somebody my size! ...No, wait. Pick on the serpent!";
			case "pearlq" -> "Hands off my partner! Take a breath — I have you!";
			case "bender" -> "(leaps fiercely between you and the danger, barking them back!)";
			case "bones" -> "(lunges around you in a fierce protective surge!)";
			case "henry" -> "(Henry darts in front of you with a fierce hiss, driving foes back!)";
			case "nia" -> "(Nia leaps bravely in front of you, hissing fiercely!)";
			case "gdoodle" -> "(flares her golden wings wide with a thunderous protective HONK!)";
			case "kw" -> "(crouches over you like a crackling wall of lightning!)";
			case "gem" -> "(the Gem flares dazzling bright around you: >_< !)";
			default -> saver.r.animal() ? "(throws itself fiercely between you and the danger!)" : "I've got you! Catch your breath — I won't let you fall!";
		};
		Life.sayText(saver, line, Chatter.Kind.URGENT);
		Life.face(saver.f, saver.r, "surprised", 80);
		if (!Life.busy(saver)) Life.gesture(saver.f, "cheer", 30, p.getId());
		saver.lookId = p.getId(); saver.lookUntil = Life.now + 60;

		p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1, false, true));
		p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 240, 1, false, true));
		p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 100, 0, false, true));
		Life.at(p, "particle minecraft:totem_of_undying ~ ~1.0 ~ 0.6 0.6 0.6 0.25 28");
		Life.at(p, "particle minecraft:heart ~ ~1.2 ~ 0.5 0.4 0.5 0.04 8");
		Life.at(p, "playsound minecraft:item.totem.use player @a[distance=..20] ~ ~ ~ 0.45 1.35");

		if (p.level() instanceof ServerLevel sl) {
			for (LivingEntity foe : sl.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(5.5),
					e -> e instanceof Enemy && e.isAlive() && e != p)) {
				Vec3 push = foe.position().subtract(p.position());
				double len = Math.sqrt(push.x * push.x + push.z * push.z);
				if (len > 0.05) foe.setDeltaMovement(push.x / len * 0.95, 0.35, push.z / len * 0.95);
			}
		}
		Memory.gain(saver, 3);
	}

	/** a big kill (by you or one of them): a cheer, a point */
	static void death(LivingEntity dead, net.minecraft.world.damagesource.DamageSource src) {
		if (!Roster.ready() || dead instanceof Player || dead.level().isClientSide()) return;
		if (dead.getMaxHealth() < 40 && !dead.entityTags().contains("bm.boss") && !Sights.isBoss(dead)) return;
		Entity k = src.getEntity();
		ServerPlayer p = k instanceof ServerPlayer sp ? sp : k instanceof TamableAnimal ta && ta.getOwner() instanceof ServerPlayer sp ? sp : null;
		if (p == null) return;
		List<Life.S> crew = Life.crew(p);
		crew.removeIf(st -> st.f.distanceTo(p) > 32);
		if (crew.isEmpty()) return;
		for (Life.S st : crew) {
			Life.gesture(st.f, "cheer", 30, p.getId());
			Life.face(st.f, st.r, "happy", 60);
			Bonds.Memo m = Bonds.of(p.getUUID(), st.r.key);
			if (Life.now - m.lastFightGain > 600) { m.lastFightGain = Life.now; Memory.gain(st, 3); }
		}
		Life.S t = k instanceof TamableAnimal ta ? Life.STATES.get(ta) : null;
		if (t == null || !crew.contains(t)) t = Life.pick(crew);
		Life.say(t, "kill", null, true);
		Moments.onBossVictory(p, dead, crew);
	}

	/** you lie down: they settle near you */
	static void bed(ServerPlayer p, BlockPos pos) {
		if (!Roster.ready()) return;
		Life.P pp = Life.player(p);
		pp.sleeping = true;
		List<Life.S> crew = Life.crew(p);
		Life.S talker = null;
		for (Life.S st : crew) {
			if (st.f.distanceTo(p) > 24 || Life.busy(st)) continue;
			Life.end(st);
			Life.begin(st, "bed", 0);
			Life.go(st, Vec3.atBottomCenterOf(pos), 2.2, 0.7);
			if (talker == null) talker = st;
		}
		if (talker != null) Life.say(talker, "bed", null, true);           // (each lies down as it gets there: tick)
	}

	/** you get up: good morning (if it is morning) */
	static void wake(ServerPlayer p) {
		if (!Roster.ready()) return;
		Life.P pp = Life.player(p);
		if (!pp.sleeping) return;
		pp.sleeping = false;
		Life.S talker = null;
		for (Life.S st : Life.crew(p)) {
			if (!st.act.equals("bed")) continue;
			Life.end(st);
			Life.gesture(st.f, "hop", 14, p.getId());
			if (talker == null) talker = st;
		}
		long t = p.level().getDefaultClockTime() % 24000L;
		if (talker != null && t < 2000) { Life.say(talker, "morning", null, true); Life.face(talker.f, talker.r, "happy", 60); }
	}

	/** through a portal: the ones near where you were (following, not sat or posted) come along */
	static void portal(ServerPlayer p, ServerLevel from, ServerLevel to) {
		if (!Roster.ready()) return;
		String a = from.dimension().identifier().getNamespace(), b = to.dimension().identifier().getNamespace();
		if (!a.equals("minecraft") || !b.equals("minecraft")) return;   // (the pack's own places keep their own rules)
		Life.P pp = Life.player(p);
		Vec3 was = pp.lastPos;
		List<TamableAnimal> come = new ArrayList<>();
		for (TamableAnimal f : from.getEntitiesOfClass(TamableAnimal.class, new net.minecraft.world.phys.AABB(was, was).inflate(16), net.blackmarket.companion.Followers::isPackFollower)) {
			if (f.getOwner() != p || !f.isAlive() || f.isPassenger() || f.isNoAi()) continue;
			Life.S st = Life.state(f);
			if (st == null || Life.busy(st)) continue;
			come.add(f);
		}
		int i = 0;
		Life.S talker = null;
		for (TamableAnimal f : come) {
			Life.S old = Life.STATES.remove(f);
			if (old != null) Life.drop(old);
			double ang = Math.toRadians(p.getYRot() + 140 + 40 * i++);
			Vec3 at = p.position().add(-Math.sin(ang) * 1.6, 0, Math.cos(ang) * 1.6);
			if (!to.noCollision(f, f.getDimensions(f.getPose()).makeBoundingBox(at))) at = p.position();
			Entity moved = f.teleport(new TeleportTransition(to, at, Vec3.ZERO, p.getYRot(), 0, TeleportTransition.DO_NOTHING));
			if (moved instanceof TamableAnimal nf) {
				Life.S st = Life.state(nf);
				if (st != null) { st.owner = p; if (talker == null) talker = st; }
			}
		}
		if (talker != null) Life.say(talker, "portal", null, true);
	}
}
