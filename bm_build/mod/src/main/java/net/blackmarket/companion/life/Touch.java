package net.blackmarket.companion.life;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Map;
import java.util.Set;

/**
 * 3.4a: PETTING AND GIFTS. Sneak + right-click your own roster follower (or its click box):
 *   an empty hand pets it - it leans in (its own way: a wag, a purr, a huff), a little bond, now and then a line;
 *   something in hand it cares about (its loves, likes or hates), or any food or flower, is a GIFT - it says what it thinks,
 *   takes it (not one it hates), and remembers which you gave. Anything else passes through to the pack as before.
 */
final class Touch {
	private Touch() {}

	static void init() {
		// (3.4k, the owner: "I can hit Emma when she's out as a follower, but not most other followers. And if my followers are in
		//  neutral mode, they will begin attacking her as well." - the game spares a tamed WOLF from its owner's blows, and nearly
		//  every follower's body is one; Emma's is a cat, and a blow that lands also sets your wolves on her (their own "attack what
		//  my owner attacks"). Your own follower - any of the pack's - doesn't take your blow at all,
		//  so nothing is hurt and nobody is set on it. A follower that isn't yours is left as it was.)
		// (3.4l) a mob a player named (bm.named, the pack's) is nobody's foe: nothing a follower does - its bite, its bolt, its
		// trident in flight - lands on it (the pack's own selectors skip it; this catches the blows that don't go through one)
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((victim, src, amt) -> {
			if (!victim.entityTags().contains("bm.named")) return true;
			return !(follower(src.getEntity()) || follower(src.getDirectEntity())
					|| (src.getDirectEntity() instanceof net.minecraft.world.entity.projectile.Projectile pr && follower(pr.getOwner())));
		});
		AttackEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
			if (level.isClientSide()) return InteractionResult.PASS;
			// (its body only: a click box takes no damage, and the pack reads punches on those - menus, picking up)
			if (target instanceof TamableAnimal f && f.getOwner() == player && f.entityTags().stream().anyMatch(t -> t.startsWith("bm."))) return InteractionResult.FAIL;
			return InteractionResult.PASS;
		});
		UseEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !player.isShiftKeyDown() || !(player instanceof ServerPlayer p) || !Roster.ready()) return InteractionResult.PASS;
			Entity e = target instanceof Interaction && target.getVehicle() != null ? target.getVehicle() : target;
			if (!(e instanceof TamableAnimal f) || f.getOwner() != p) return InteractionResult.PASS;
			Life.S st = Life.state(f);
			if (st == null) return InteractionResult.PASS;
			st.owner = p;
			ItemStack held = p.getMainHandItem();
			if (held.isEmpty()) { pet(st, p); return InteractionResult.SUCCESS; }
			// 3.5o: Daily Feeding System — any edible food feeds 1x per in-game day (favorite = bonus XP, disliked = refused)
			if (held.has(DataComponents.FOOD)) {
				feed(st, p, held);
				return InteractionResult.SUCCESS;
			}
			String what = taste(st.r, held);
			if (what == null) return InteractionResult.PASS;
			gift(st, p, held, what);
			return InteractionResult.SUCCESS;
		});
	}

	static void pet(Life.S st, ServerPlayer p) {
		Life.P pp = Life.player(p);
		if (Life.now - st.lastGesture < 10) return;
		if (st.scene != null) Life.end(st);
		st.lookId = p.getId(); st.lookUntil = Life.now + 60;
		// (3.5j: don't bend a sitting follower's body with "lean"/"wag" — keeps seated poses 100% clean)
		if (!st.f.isOrderedToSit() && !st.f.isInSittingPose()) {
			Life.gesture(st.f, st.r.animal() ? "wag" : "lean", 40, p.getId());
		}
		Life.face(st.f, st.r, "blush", 50);
		Life.particles(st.f, "minecraft:heart", 2);
		Bonds.Memo m = Bonds.of(p.getUUID(), st.r.key);
		m.pets++;
		if (Life.now - m.lastPetGain > 600) { m.lastPetGain = Life.now; Memory.gain(st, 1); }
		if (Life.chance(pp.chatter == 0 ? 0.15 : 0.45)) Life.say(st, "pet", null, false);
	}

	/** "love", "like", "hate", "meh" (food or flowers), or null (it doesn't care) */
	static String taste(Roster.F r, ItemStack it) {
		String id = BuiltInRegistries.ITEM.getKey(it.getItem()).toString();
		if (r.loves.contains(id)) return "love";
		if (r.likes.contains(id)) return "like";
		if (r.hates.contains(id)) return "hate";
		if (it.has(DataComponents.FOOD) || it.is(ItemTags.BEE_FOOD)) return "meh";
		return null;
	}

	static void gift(Life.S st, ServerPlayer p, ItemStack held, String what) {
		if (Life.now - st.lastGesture < 10) return;
		if (st.scene != null) Life.end(st);
		String name = held.getHoverName().getString();
		String id = BuiltInRegistries.ITEM.getKey(held.getItem()).toString();
		st.lookId = p.getId(); st.lookUntil = Life.now + 60;
		Life.say(st, what, Map.of("item", name), true);
		Bonds.Memo m = Bonds.of(p.getUUID(), st.r.key);
		switch (what) {
			case "love" -> { Life.gesture(st.f, "cheer", 30, p.getId()); Life.face(st.f, st.r, "love", 80); Life.particles(st.f, "minecraft:heart", 7); }
			case "like" -> { Life.gesture(st.f, st.r.animal() ? "wag" : "nod", 24, p.getId()); Life.face(st.f, st.r, "happy", 60); Life.particles(st.f, "minecraft:heart", 3); }
			case "hate" -> { Life.gesture(st.f, "shake", 24, p.getId()); Life.face(st.f, st.r, "angry", 60); return; }   // (it won't take it)
			default -> { Life.gesture(st.f, "tilt", 20, p.getId()); Life.face(st.f, st.r, "happy", 30); }
		}
		if (!p.getAbilities().instabuild) held.shrink(1);
		int score = what.equals("love") ? 3 : what.equals("like") ? 1 : 0;
		if (score > 0) m.gifts.merge(id, score, Integer::sum);
		if (Life.now - m.lastGiftGain > 1200) { m.lastGiftGain = Life.now; Memory.gain(st, score + 1); }
		Bonds.touch();
	}

	// ================================================================ 3.5o DAILY FEEDING (1 FOOD / IN-GAME DAY)
	private static final Map<String, String> FAV_FOOD = Map.ofEntries(
		Map.entry("emma", "minecraft:pumpkin_pie"),
		Map.entry("celi", "minecraft:sweet_berries"),
		Map.entry("leo", "minecraft:cooked_cod"),
		Map.entry("cecil", "minecraft:glow_berries"),
		Map.entry("kw", "minecraft:golden_carrot"),
		Map.entry("demo", "minecraft:chorus_fruit"),
		Map.entry("apo", "minecraft:golden_apple"),
		Map.entry("tul", "minecraft:cooked_salmon"),
		Map.entry("omega", "minecraft:golden_apple"),
		Map.entry("fishy", "minecraft:dried_kelp"),
		Map.entry("dennis", "minecraft:mushroom_stew"),
		Map.entry("pistachio", "minecraft:cookie"),
		Map.entry("ashur", "minecraft:baked_potato"),
		Map.entry("chef", "minecraft:rabbit_stew"),
		Map.entry("neighbor", "minecraft:apple"),
		Map.entry("ava", "minecraft:honey_bottle"),
		Map.entry("pearlq", "minecraft:honey_bottle"),
		Map.entry("bloo", "minecraft:cooked_beef"),
		Map.entry("bender", "minecraft:cooked_porkchop"),
		Map.entry("bones", "minecraft:salmon"),
		Map.entry("capshun", "minecraft:bread"),
		Map.entry("kettle", "minecraft:cookie"),
		Map.entry("henry", "minecraft:cod"),
		Map.entry("nia", "minecraft:salmon"),
		Map.entry("lightbringer", "minecraft:glow_berries"),
		Map.entry("sovereign", "minecraft:cooked_mutton"),
		Map.entry("glitch", "minecraft:chorus_fruit"),
		Map.entry("gdoodle", "minecraft:golden_carrot"),
		Map.entry("gem", "minecraft:melon_slice"),
		Map.entry("keeper", "minecraft:honey_bottle")
	);

	private static final Set<String> GROSS_FOODS = Set.of(
		"minecraft:rotten_flesh", "minecraft:spider_eye", "minecraft:poisonous_potato", "minecraft:pufferfish"
	);

	private static final Map<String, Set<String>> DISLIKED_FOOD = Map.ofEntries(
		Map.entry("emma", Set.of("minecraft:dried_kelp", "minecraft:beetroot")),
		Map.entry("celi", Set.of("minecraft:baked_potato", "minecraft:cooked_mutton")),
		Map.entry("leo", Set.of("minecraft:chorus_fruit", "minecraft:dried_kelp")),
		Map.entry("cecil", Set.of("minecraft:cooked_porkchop", "minecraft:beef")),
		Map.entry("kw", Set.of("minecraft:dried_kelp", "minecraft:melon_slice")),
		Map.entry("demo", Set.of("minecraft:salmon", "minecraft:cod", "minecraft:cooked_salmon", "minecraft:cooked_cod", "minecraft:cookie")),
		Map.entry("apo", Set.of("minecraft:sweet_berries", "minecraft:dried_kelp")),
		Map.entry("tul", Set.of("minecraft:beetroot", "minecraft:beetroot_soup")),
		Map.entry("omega", Set.of("minecraft:cookie", "minecraft:dried_kelp")),
		Map.entry("fishy", Set.of("minecraft:cod", "minecraft:salmon", "minecraft:cooked_cod", "minecraft:cooked_salmon", "minecraft:tropical_fish")),
		Map.entry("dennis", Set.of("minecraft:dried_kelp", "minecraft:sweet_berries")),
		Map.entry("pistachio", Set.of("minecraft:dried_kelp", "minecraft:beetroot")),
		Map.entry("ashur", Set.of("minecraft:melon_slice", "minecraft:sweet_berries", "minecraft:cod", "minecraft:salmon")),
		Map.entry("chef", Set.of("minecraft:beef", "minecraft:chicken", "minecraft:porkchop", "minecraft:mutton")),
		Map.entry("neighbor", Set.of("minecraft:chorus_fruit", "minecraft:dried_kelp")),
		Map.entry("ava", Set.of("minecraft:beef", "minecraft:porkchop")),
		Map.entry("pearlq", Set.of("minecraft:dried_kelp", "minecraft:beetroot")),
		Map.entry("bloo", Set.of("minecraft:dried_kelp", "minecraft:beetroot")),
		Map.entry("bender", Set.of("minecraft:beetroot", "minecraft:dried_kelp")),
		Map.entry("bones", Set.of("minecraft:beetroot", "minecraft:melon_slice")),
		Map.entry("capshun", Set.of("minecraft:beetroot_soup", "minecraft:dried_kelp")),
		Map.entry("kettle", Set.of("minecraft:dried_kelp", "minecraft:beetroot")),
		Map.entry("henry", Set.of("minecraft:beetroot", "minecraft:sweet_berries")),
		Map.entry("nia", Set.of("minecraft:beetroot", "minecraft:melon_slice")),
		Map.entry("lightbringer", Set.of("minecraft:chorus_fruit", "minecraft:dried_kelp")),
		Map.entry("sovereign", Set.of("minecraft:dried_kelp", "minecraft:beetroot")),
		Map.entry("glitch", Set.of("minecraft:bread", "minecraft:baked_potato")),
		Map.entry("gdoodle", Set.of("minecraft:chicken", "minecraft:cooked_chicken")),
		Map.entry("gem", Set.of("minecraft:dried_kelp", "minecraft:beetroot")),
		Map.entry("keeper", Set.of("minecraft:dried_kelp", "minecraft:chorus_fruit"))
	);

	static void feed(Life.S st, ServerPlayer p, ItemStack held) {
		if (Life.now - st.lastGesture < 10) return;
		if (st.scene != null) Life.end(st);
		long day = p.level().getDefaultClockTime() / 24000L;
		Bonds.Memo m = Bonds.of(p.getUUID(), st.r.key);
		String foodName = held.getHoverName().getString();
		String id = BuiltInRegistries.ITEM.getKey(held.getItem()).toString();
		st.lookId = p.getId(); st.lookUntil = Life.now + 60;

		if (m.lastFedDay == day) {
			Life.face(st.f, st.r, "happy", 40);
			if (!st.f.isOrderedToSit() && !st.f.isInSittingPose()) Life.gesture(st.f, "nod", 20, p.getId());
			Life.sayText(st, feedReaction(st.r, foodName, id, "full", false));
			p.sendOverlayMessage(Component.literal("Already fed " + st.r.name + " today (1 meal per in-game day).").withStyle(s -> s.withColor(0xAAAAAA)));
			return;
		}

		boolean isFav = id.equals(FAV_FOOD.get(st.r.key)) || st.r.loves.contains(id);
		boolean isDisliked = !isFav && (GROSS_FOODS.contains(id) || st.r.hates.contains(id) || DISLIKED_FOOD.getOrDefault(st.r.key, Set.of()).contains(id));
		if (isDisliked) {
			if (!st.f.isOrderedToSit() && !st.f.isInSittingPose()) Life.gesture(st.f, "shake", 24, p.getId());
			Life.face(st.f, st.r, "angry", 60);
			Life.particles(st.f, "minecraft:smoke", 5);
			Life.at(st.f, "playsound minecraft:entity.villager.no player @a[distance=..12] ~ ~ ~ 0.65 1.1");
			Life.sayText(st, feedReaction(st.r, foodName, id, "dislike", false));
			p.sendOverlayMessage(Component.literal(st.r.name + " dislikes " + foodName + "! (0 Bond XP — try another food)").withStyle(s -> s.withColor(0xFF7060)));
			return;
		}

		// Consume 1 piece of food (return empty bowl/bottle in survival) & mark fed for today
		if (!p.getAbilities().instabuild) {
			held.shrink(1);
			if (id.equals("minecraft:honey_bottle")) {
				ItemStack b = new ItemStack(Items.GLASS_BOTTLE);
				if (!p.getInventory().add(b)) Life.give(p, b);
			} else if (id.endsWith("_stew") || id.endsWith("_soup")) {
				ItemStack b = new ItemStack(Items.BOWL);
				if (!p.getInventory().add(b)) Life.give(p, b);
			}
		}
		m.lastFedDay = day;
		Life.at(st.f, "playsound minecraft:entity.generic.eat player @a[distance=..12] ~ ~ ~ 0.8 1.05");

		if (isFav) {
			st.f.heal(8.0f);
			boolean firstFind = !m.foundFavFood;
			m.foundFavFood = true;
			int xp = firstFind ? 20 : 12;
			m.gifts.merge(id, 3, Integer::sum);
			if (!st.f.isOrderedToSit() && !st.f.isInSittingPose()) Life.gesture(st.f, "cheer", 34, p.getId());
			Life.face(st.f, st.r, "love", 90);
			Life.particles(st.f, "minecraft:heart", 8);
			Life.particles(st.f, "minecraft:end_rod", 6);
			Life.at(st.f, "playsound minecraft:entity.player.levelup player @a[distance=..14] ~ ~ ~ 0.55 1.5");
			Life.sayText(st, feedReaction(st.r, foodName, id, "fav", firstFind));
			p.sendOverlayMessage(Component.literal(firstFind
				? "✦ FAVORITE FOOD DISCOVERED! " + st.r.name + " loves " + foodName + "! (+" + xp + " Bond XP) ✦"
				: "✦ Fed " + st.r.name + " their favorite " + foodName + "! (+" + xp + " Bond XP) ✦")
				.withStyle(s -> s.withColor(0xFFE066).withBold(true)));
			Memory.gain(st, xp);
		} else if (st.r.likes.contains(id)) {
			st.f.heal(5.0f);
			m.gifts.merge(id, 1, Integer::sum);
			if (!st.f.isOrderedToSit() && !st.f.isInSittingPose()) Life.gesture(st.f, st.r.animal() ? "wag" : "nod", 24, p.getId());
			Life.face(st.f, st.r, "happy", 60);
			Life.particles(st.f, "minecraft:heart", 4);
			Life.sayText(st, feedReaction(st.r, foodName, id, "like", false));
			p.sendOverlayMessage(Component.literal(st.r.name + " enjoyed the " + foodName + "! (+7 Bond XP)").withStyle(s -> s.withColor(0x80FF40)));
			Memory.gain(st, 7);
		} else {
			st.f.heal(4.0f);
			if (!st.f.isOrderedToSit() && !st.f.isInSittingPose()) Life.gesture(st.f, "nod", 20, p.getId());
			Life.face(st.f, st.r, "happy", 50);
			Life.particles(st.f, "minecraft:happy_villager", 4);
			Life.sayText(st, feedReaction(st.r, foodName, id, "ok", false));
			p.sendOverlayMessage(Component.literal("Fed " + st.r.name + " " + foodName + ". (+4 Bond XP)").withStyle(s -> s.withColor(0x90E890)));
			Memory.gain(st, 4);
		}
		Bonds.touch();
	}

	/** 3.5p: Unique per-character canon voice for all 30 Life Engine followers (strictly honoring non-verbal & terse voices) */
	private static String feedReaction(Roster.F r, String foodName, String id, String kind, boolean firstFind) {
		boolean isFish = id.contains("cod") || id.contains("salmon") || id.contains("fish");
		return switch (r.key) {
			// ---- Strictly Non-Verbal Followers ----
			case "gem" -> switch (kind) {
				case "full" -> "(the Gem pats itself contentedly: -_-)";
				case "dislike" -> "(the Gem backs away from the " + foodName + ": D:)";
				case "fav" -> "(the Gem sparkles wildly over the " + foodName + ": <3 <3 <3)";
				case "like" -> "(the Gem chimes happily: :3)";
				default -> "(the Gem absorbs the " + foodName + ": :))";
			};
			case "bender" -> switch (kind) {
				case "full" -> "(he sniffs the " + foodName + " politely, belly already full, and wags once)";
				case "dislike" -> "(he sneezes at the " + foodName + " and backs away)";
				case "fav" -> "(he gobbles the " + foodName + " eagerly — tail going so fast his whole back end wags!)";
				case "like" -> "(he takes the " + foodName + " gently, tail wagging happily)";
				default -> "(he munches the " + foodName + " and gives a happy little huff)";
			};
			case "bones" -> switch (kind) {
				case "full" -> "(he nudges your hand softly, already full for today)";
				case "dislike" -> "(he spits the " + foodName + " away, deeply offended)";
				case "fav" -> "(CHOMP! The " + foodName + " is gone in one ecstatic bite — happy blubs!)";
				case "like" -> "(chomp! He bumps your hand happily with his snout)";
				default -> "(he snaps up the " + foodName + " with a satisfied blub)";
			};
			case "henry" -> switch (kind) {
				case "full" -> "(Henry blinks lazily at the " + foodName + ", already fed today)";
				case "dislike" -> "(Henry gives the " + foodName + " a look of pure feline betrayal)";
				case "fav" -> "(Henry purrs so hard he vibrates over the " + foodName + "!)";
				case "like" -> "(Henry accepts the " + foodName + " graciously with a low mrrp)";
				default -> "(Henry nibbles the " + foodName + " and washes a paw, pleased)";
			};
			case "nia" -> switch (kind) {
				case "full" -> "(Nia turns her nose up gently — already had her treat today)";
				case "dislike" -> "(Nia hisses at the " + foodName + " and flicks her tail)";
				case "fav" -> "(Nia chirps brightly and devours the " + foodName + ", bell jingling!)";
				case "like" -> "(Nia purrs happily as she eats the " + foodName + ")";
				default -> "(Nia nibbles the " + foodName + " with a soft mew)";
			};
			case "gdoodle" -> switch (kind) {
				case "full" -> "(she preens her gold leaf calmly — already full for today)";
				case "dislike" -> "(she HONKS indignantly at the " + foodName + " and flaps away!)";
				case "fav" -> "(she gobbles the " + foodName + " and lets out a triumphant golden HONK!)";
				case "like" -> "(she pecks up the " + foodName + " with a pleased little honk)";
				default -> "(she nibbles the " + foodName + " and ruffles her golden feathers)";
			};
			// ---- Gruff / Terse / Glitch Voices ----
			case "kw" -> switch (kind) {
				case "full" -> "(he hums with low static, already fed)";
				case "dislike" -> "(sparks hiss angrily as he bats the " + foodName + " away)";
				case "fav" -> "(he purrs like a transformer, crackling brightly with pleased static)";
				case "like" -> "(he takes the " + foodName + " with a satisfied rumble of thunder)";
				default -> "(he crunches the " + foodName + " in a giant claw, humming quietly)";
			};
			case "bloo" -> switch (kind) {
				case "full" -> "(he shakes his horned head gently — already full)";
				case "dislike" -> "No.";
				case "fav" -> "...Hrn. Favorite. Good human.";
				case "like" -> "Hrn. Good.";
				default -> "(he eats the " + foodName + " quietly and nods once)";
			};
			case "glitch" -> switch (kind) {
				case "full" -> "\"ST0M4CH FULL. TRY T0M0RR0W!\"";
				case "dislike" -> "\"3RR0R: B4D F00D!\"";
				case "fav" -> "\"F4V0R1T3 F00D UNL0CK3D!! +XP!!\"";
				case "like" -> "\"YUM.3X3 L04D3D!\"";
				default -> "\"1T3M C0NSUM3D: " + foodName.toUpperCase(java.util.Locale.ROOT) + ".\"";
			};
			// ---- All 21 Verbal Canon Voices ----
			case "emma" -> switch (kind) {
				case "full" -> "Hehe, I'm still super full from earlier! Save that " + foodName + " for tomorrow, okay?";
				case "dislike" -> "Eep — sorry, I just really can't do " + foodName + "! Maybe someone else wants it?";
				case "fav" -> firstFind
					? "Wait — " + foodName + "?! Oh my gosh, how did you know that's literally my favorite?! Putting that in my journal!"
					: "Ooh, " + foodName + "!! You always remember — thank you so much!";
				case "like" -> "Mmm, " + foodName + "! Okay, that genuinely hit the spot — thank you!";
				default -> "Aw, thanks for the " + foodName + "! Always nice to grab a quick bite out here.";
			};
			case "leo" -> switch (kind) {
				case "full" -> "Already ate today. Later.";
				case "dislike" -> "No " + foodName + ". Keep it.";
				case "fav" -> firstFind ? foodName + ". My favorite. Good memory." : foodName + ". Always welcome. Thank you.";
				case "like" -> "Good " + foodName + ". Needed that.";
				default -> "Fuel helps. Thank you.";
			};
			case "cecil" -> switch (kind) {
				case "full" -> "Whoa, easy — I'm still stuffed from earlier! Catch me tomorrow with that " + foodName + ".";
				case "dislike" -> "Nah, hard pass on " + foodName + ". Do I look like a guy who eats that?";
				case "fav" -> firstFind
					? "Whoa, " + foodName + "?! How'd you guess my favorite? Alright, you're officially the best, kid."
					: "Heck yeah, " + foodName + "! A guy this handsome needs top-shelf snacks.";
				case "like" -> "Oh, nice — " + foodName + "! Yeah, I can definitely work with that.";
				default -> "Hey, free " + foodName + "? I'm not turning that down. Thanks, kid.";
			};
			case "celi" -> switch (kind) {
				case "full" -> "Already ate today — what, trying to slow me down? Save the " + foodName + " for tomorrow.";
				case "dislike" -> "Ugh, " + foodName + "? Seriously? Get that away from me.";
				case "fav" -> firstFind
					? "Wait — " + foodName + "? ...Okay, fine, you actually nailed my favorite. Don't let it go to your head."
					: "Heh, " + foodName + ". Now you're speaking my language.";
				case "like" -> "Not bad — " + foodName + " works. Needs a pinch of salt, maybe, but I'll take it.";
				default -> "Sure, hand it over. Not gonna say no to free " + foodName + ".";
			};
			case "apo" -> switch (kind) {
				case "full" -> "I have already dined today, thank you. Do keep the " + foodName + " for the morrow.";
				case "dislike" -> "I beg your pardon, but I shall not be consuming " + foodName + ".";
				case "fav" -> firstFind
					? "Ah — " + foodName + ". Most observant of you to discern my preferred fare. My compliments."
					: "Splendid. " + foodName + " remains a rare civility in an otherwise uncivilised world.";
				case "like" -> "Quite agreeable. One does appreciate a proper " + foodName + ".";
				default -> "Passable sustenance. Thank you kindly.";
			};
			case "pearlq" -> switch (kind) {
				case "full" -> "Easy there, sweetheart, I'm full up to the gunwales! Save that " + foodName + " for tomorrow.";
				case "dislike" -> "Blimey, no thank you, love — " + foodName + " turns my stomach right upside down!";
				case "fav" -> firstFind
					? "Well blow me—pardon my French! " + foodName + "?! You found my favorite, sweetheart!"
					: "Ooh, " + foodName + "! Bless your heart, nothing warms these old bones quite like it!";
				case "like" -> "Lovely " + foodName + ", dearie! Hits the spot like a fair breeze.";
				default -> "Why thank you, love — never say no to honest rations.";
			};
			case "tul" -> switch (kind) {
				case "full" -> "Hold fast, mate — the captain's hold is already full today! Save the " + foodName + " for dawn.";
				case "dislike" -> "Mercy, no! I'd sooner chew anchor rope than touch " + foodName + "!";
				case "fav" -> firstFind
					? "By the seven tides — " + foodName + "?! A finer treasure never crossed my deck! My deepest thanks!"
					: "Ha! " + foodName + " — fit for a captain's table! You spoil this old sea dog.";
				case "like" -> "Fine provisions! " + foodName + " keeps a sailor sharp in any squall.";
				default -> "Much obliged, mate! Honest galley fare keeps the voyage steady.";
			};
			case "fishy" -> switch (kind) {
				case "full" -> "How terribly kind of you, though I am quite full for the day. Perhaps tomorrow!";
				case "dislike" -> isFish
					? "Good heavens! Are you offering a goldfish FISH?! Please put that away at once!"
					: "Oh dear, I must politely decline " + foodName + " — terribly sorry!";
				case "fav" -> firstFind
					? "Oh! " + foodName + " — my absolute favorite! How extraordinarily thoughtful of you!"
					: "Why, " + foodName + " again! You are far too gracious, truly!";
				case "like" -> "How delightful — " + foodName + "! Might I trouble you for a spot of tea to match?";
				default -> "Most courteous of you to share " + foodName + ". Thank you ever so much.";
			};
			case "omega" -> switch (kind) {
				case "full" -> "One meal suffices for the day. Reserve the " + foodName + " for another dawn.";
				case "dislike" -> "Take that " + foodName + " away. I have no stomach for it.";
				case "fav" -> firstFind
					? foodName + ". You have uncovered a rare indulgence of mine. I accept with gratitude."
					: foodName + ". A worthy offering, remembered well.";
				case "like" -> "Acceptable — even pleasant. My thanks for the " + foodName + ".";
				default -> "Sustenance accepted. Let us not linger unduly.";
			};
			case "pistachio" -> switch (kind) {
				case "full" -> "Oh, I couldn't manage another bite today! Do keep that " + foodName + " fresh for tomorrow.";
				case "dislike" -> "Oh, mercy no — I really couldn't eat " + foodName + ". Best tuck that away!";
				case "fav" -> firstFind
					? "Oh my goodness — " + foodName + "!! My very favorite treat! You've made my whole afternoon!"
					: "Splendid! " + foodName + " pairs wonderfully with a fresh pot of tea!";
				case "like" -> "Why, thank you! " + foodName + " is simply lovely.";
				default -> "How considerate of you! A tidy little snack is always welcome.";
			};
			case "ashur" -> switch (kind) {
				case "full" -> "Already stoked the furnace today — bring that " + foodName + " back tomorrow.";
				case "dislike" -> "Blegh — " + foodName + "? Cold and lifeless. No chance.";
				case "fav" -> firstFind
					? "Ha! " + foodName + "?! Now THAT has some proper hearth to it! You actually found my favorite!"
					: "Give me that " + foodName + "! Nothing fuels a flame better!";
				case "like" -> "Solid " + foodName + ". Could use a little char on the edges, though.";
				default -> "Good enough to keep the embers stoked. Thanks.";
			};
			case "ava" -> switch (kind) {
				case "full" -> "I'm quite content from earlier today, thank you. Save the " + foodName + " for tomorrow.";
				case "dislike" -> "Oh, I'm sorry — " + foodName + " really isn't for me.";
				case "fav" -> firstFind
					? "Oh... " + foodName + ". You truly know my heart — that's my dearest favorite."
					: "How sweet of you to bring " + foodName + ". Thank you, truly.";
				case "like" -> "Mmm, " + foodName + " — so gentle and comforting. Thank you.";
				default -> "Thank you for sharing " + foodName + " with me. It means a lot.";
			};
			case "capshun" -> switch (kind) {
				case "full" -> "*Already fed in an earlier scene.* Continuity says wait until tomorrow!";
				case "dislike" -> "*Record scratch.* No. Cut that " + foodName + " from the script immediately.";
				case "fav" -> firstFind
					? "*His eyes widen dramatically.* Wait — " + foodName + "?! Narrator's note: that is canonically his favorite!"
					: "*A spotlight falls on the " + foodName + ".* Peak cuisine. Five stars. No further commentary.";
				case "like" -> "*He accepts the " + foodName + " with an approving nod.* Solid subplot. Good flavor.";
				default -> "*He pockets a bite of " + foodName + ".* Adequate mid-episode rations. Thank you.";
			};
			case "kettle" -> switch (kind) {
				case "full" -> "Oof, tummy's already full! Encore tomorrow with that " + foodName + "!";
				case "dislike" -> "Bleh!! No way, " + foodName + " tastes like soggy socks!";
				case "fav" -> firstFind
					? "OOH!! " + foodName + "?! Ta-da!! You guessed my number-one favorite snack!!"
					: "Yay, " + foodName + "!! Best part of the whole day!";
				case "like" -> "Ooh, " + foodName + "! Yummy — thank you, thank you!";
				default -> "Nom nom — thanks for the " + foodName + "!";
			};
			case "demo" -> switch (kind) {
				case "full" -> "Already ate. Don't push it — save the " + foodName + " for tomorrow.";
				case "dislike" -> foodName + "? What is this, a prank? Get lost with that.";
				case "fav" -> firstFind
					? "Heh... " + foodName + "? Didn't figure you'd clock my favorite. Alright, respect."
					: foodName + ". You actually know how to bribe me.";
				case "like" -> "Huh. " + foodName + ". Decent taste, for once.";
				default -> "Sure, I'll take the " + foodName + ". Beats going hungry.";
			};
			case "chef" -> switch (kind) {
				case "full" -> "A good chef paces his appetite! Save that " + foodName + " for tomorrow's tasting.";
				case "dislike" -> foodName + "?! Sacré bleu, my palate refuses — keep that off my cutting board!";
				case "fav" -> firstFind
					? "Magnifique!! " + foodName + " — my all-time favorite dish!! Did you season this yourself?! Bravo!!"
					: "Ah, " + foodName + "! Pure culinary poetry — my compliments to the kitchen!";
				case "like" -> "Ooh, lovely " + foodName + "! Good texture, honest flavor — well done!";
				default -> "Simple " + foodName + ", nothing wrong with that! A pinch of herbs and it'd sing.";
			};
			case "dennis" -> switch (kind) {
				case "full" -> "Inventory's full for today — bring that " + foodName + " back tomorrow.";
				case "dislike" -> foodName + "? Terrible investment. Keep it in your own pack.";
				case "fav" -> firstFind
					? "Well now — " + foodName + "?! Worth its weight in gold, that's my favorite! Pleasure doing business!"
					: "Hah! " + foodName + " — premium stock! You know how to keep a partner happy.";
				case "like" -> "Good " + foodName + ". Fair trade, solid value — I'll take it!";
				default -> "Free " + foodName + "? Never turn down a zero-cost meal.";
			};
			case "neighbor" -> switch (kind) {
				case "full" -> "Already had my fill today, neighbor — save that " + foodName + " for tomorrow's tune!";
				case "dislike" -> "Oof, " + foodName + " is way off-key for me — better pass on that one!";
				case "fav" -> firstFind
					? "Oh, sweet harmony — " + foodName + "?! That hits my absolute favorite note! Thank you, neighbor!"
					: foodName + "! Like a favorite melody coming right back around!";
				case "like" -> "Mmm, " + foodName + " — smooth as a good chorus. Much appreciated!";
				default -> "Why thank you, neighbor — " + foodName + " keeps the rhythm going.";
			};
			case "lightbringer" -> switch (kind) {
				case "full" -> "My vigor is already restored for today. Keep that " + foodName + " until sunrise.";
				case "dislike" -> "Forgive me, friend, but " + foodName + " casts no welcome light on my table.";
				case "fav" -> firstFind
					? "Radiant blessing — " + foodName + " is indeed my dearest favorite. Your kindness shines bright."
					: foodName + " — warm as dawnlight. My gratitude, friend.";
				case "like" -> "A generous gift of " + foodName + ". May your path stay bright.";
				default -> "I accept this " + foodName + " with thanks. Strength for the road ahead.";
			};
			case "sovereign" -> switch (kind) {
				case "full" -> "I have already broken fast this day. Present the " + foodName + " tomorrow.";
				case "dislike" -> "Remove that " + foodName + " from my sight. Unworthy fare.";
				case "fav" -> firstFind
					? foodName + "... A rare favor indeed. You have discovered what pleases a Sovereign."
					: foodName + ". Tribute well chosen — you have my favor.";
				case "like" -> "A worthy offering of " + foodName + ". Accepted.";
				default -> "This " + foodName + " will suffice. You have my thanks.";
			};
			case "keeper" -> switch (kind) {
				case "full" -> "Today's pattern is already full. Bring that " + foodName + " when the loom turns tomorrow.";
				case "dislike" -> "No, not " + foodName + " — that thread frays the tongue.";
				case "fav" -> firstFind
					? "Ah... " + foodName + ". The threads knew you would find my favorite — thank you, weaver."
					: foodName + " — a golden stitch in a long day. Gratefully received.";
				case "like" -> "Sweet " + foodName + ". It settles nicely into the pattern.";
				default -> "Thank you for the " + foodName + ". Every small kindness holds the weave together.";
			};
			default -> {
				if (r.animal()) {
					yield switch (kind) {
						case "full" -> "(already full from earlier today)";
						case "dislike" -> "(backs away from the " + foodName + ")";
						case "fav" -> "(loves the " + foodName + "!)";
						default -> "(happily eats the " + foodName + ")";
					};
				}
				yield switch (kind) {
					case "full" -> "I'm still full from earlier today — save that " + foodName + " for tomorrow!";
					case "dislike" -> "No thanks — I really dislike " + foodName + ".";
					case "fav" -> firstFind ? foodName + "?! My favorite — thank you!" : "Ooh, " + foodName + "! My favorite!";
					case "like" -> "Mmm, " + foodName + "! Thank you!";
					default -> "Thanks for the " + foodName + "!";
				};
			}
		};
	}

	static boolean follower(Entity e) {
		if (e == null) return false;
		for (String t : e.entityTags()) if (t.equals("bm.ally") || (t.startsWith("bm.") && t.endsWith("pet"))) return true;
		return false;
	}
}
