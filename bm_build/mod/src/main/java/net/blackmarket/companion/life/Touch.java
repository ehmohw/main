package net.blackmarket.companion.life;

import net.blackmarket.companion.body.Crew;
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
import java.util.UUID;

/**
 * 3.4a: PETTING AND GIFTS. Sneak + right-click your own roster follower (or its click box):
 *   an empty hand pets it - it leans in (its own way: a wag, a purr, a huff), a little bond, now and then a line;
 *   something in hand it cares about (its loves, likes or hates), or any food or flower, is a GIFT - it says what it thinks,
 *   takes it (not one it hates), and remembers which you gave. Anything else passes through to the pack as before.
 */
final class Touch {
	private Touch() {}

	static void init() {
		// (7.9d, the owner: "Was Cecil supposed to get a wraithfire form? He wouldn't take a wraithfire heart from me": his click had other takers first; and KillerWatt's list of what he'd take hadn't the heart on it)
		var first = net.minecraft.resources.Identifier.fromNamespaceAndPath("bmcompanion", "heart"); UseEntityCallback.EVENT.addPhaseOrdering(first, net.fabricmc.fabric.api.event.Event.DEFAULT_PHASE);
		UseEntityCallback.EVENT.register(first, (player, level, hand, target, hit) -> {
			if (level.isClientSide() || !(player instanceof ServerPlayer p) || !"wraithfire_heart".equals(ChaosGem.bmId(p.getMainHandItem()))) return InteractionResult.PASS; Entity e = target instanceof Interaction i ? owner(i, p) : target;
			if (!(e instanceof TamableAnimal f) || f.entityTags().contains(Rooms.PET)) return InteractionResult.PASS; boolean cec = f.entityTags().contains("bm.cecilpet"), kw = f.entityTags().contains("bm.kxpet"); if (!cec && !kw || f.getOwner() != p) return InteractionResult.PASS;
			if (hand == InteractionHand.MAIN_HAND) Duo.later(1, () -> ChaosGem.runAs(p.level().getServer(), p, cec ? "function bm:p127/cec/give" : "function bm:p79/el/set {i:11}")); return InteractionResult.SUCCESS;
		});
		Axiom.init(); Steve.init();
		// (3.4k, the owner: "I can hit Emma when she's out as a follower, but not most other followers. And if my followers are in
		//  neutral mode, they will begin attacking her as well." - the game spares a tamed WOLF from its owner's blows, and nearly
		//  every follower's body is one; Emma's is a cat, and a blow that lands also sets your wolves on her (their own "attack what
		//  my owner attacks"). Your own follower - any of the pack's - doesn't take your blow at all,
		//  so nothing is hurt and nobody is set on it. A follower that isn't yours is left as it was.)
		Mounts.init();
		// (3.4l) a mob a player named (bm.named, the pack's) is nobody's foe: nothing a follower does - its bite, its bolt, its
		// trident in flight - lands on it (the pack's own selectors skip it; this catches the blows that don't go through one)
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((victim, src, amt) -> {
			if (Axiom.cradled(victim, src)) return false;
			if (src.getEntity() instanceof ServerPlayer || src.getEntity() instanceof TamableAnimal) Hunters.hurt(victim);
			if (src.getEntity() instanceof ServerPlayer sp && src.getDirectEntity() == sp) Shadows.holy(victim, sp);
			// (3.7q, the owner: "I can hit followers in their rooms by punching them, please change that so they cant be hurt": whoever's at home, by nobody and nothing)
			if (victim.entityTags().contains(Rooms.PET) && !src.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
			if (!victim.entityTags().contains("bm.named")) return true;
			return !(follower(src.getEntity()) || follower(src.getDirectEntity())
					|| (src.getDirectEntity() instanceof net.minecraft.world.entity.projectile.Projectile pr && follower(pr.getOwner())));
		});
		AttackEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
			if (level.isClientSide()) return InteractionResult.PASS;
			// (its body only: a click box takes no damage, and the pack reads punches on those - menus, picking up)
			if (target instanceof TamableAnimal f && (f.getOwner() == player || f.entityTags().contains(Rooms.PET)) && f.entityTags().stream().anyMatch(t -> t.startsWith("bm."))) return InteractionResult.FAIL;
			return InteractionResult.PASS;
		});
		// (3.5t, the owner: "there's [no] way to mount KillerWatt if his item has been added to the ratpack" - his Spark and Apophiss's Oath
		//  are how you climb on, and leap or strike from his back. On your Rat Pack, the Pack in your hand does what they do.)
		// (3.6k: the pocket watch, held right up to one of your followers)
		UseEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p)) return InteractionResult.PASS;
			Entity e = target instanceof Interaction i ? owner(i, p) : target;
			if (!(e instanceof TamableAnimal f) || f.getOwner() != p && !Rooms.yours(p, f)) return InteractionResult.PASS;
			Life.stopHum(f);
			return "pocket_watch".equals(ChaosGem.bmId(p.getMainHandItem())) && Trance.held(p, f) ? InteractionResult.SUCCESS : InteractionResult.PASS;
		});
		// (3.7h, the owner: "Right-clicking an unactive follower as they sleep on a bed in their room should wake them up": yours, and one that's out with you, the same)
		UseEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
			if (level.isClientSide() || !(player instanceof ServerPlayer p)) return InteractionResult.PASS;
			TamableAnimal f = target instanceof TamableAnimal t ? t : null; double bd = 9;
			if (f == null || !(Life.STATES.get(f) instanceof Life.S z) || z.lying == 0) {
				f = null;                                                                       // (its click box, or a part of the bed's own click)
				if (target instanceof Interaction) for (Life.S o : Life.STATES.values()) if (o.lying != 0 && o.f.level() == level && o.f.distanceToSqr(target) < bd && o.f.isAlive()) { bd = o.f.distanceToSqr(target); f = o.f; }
			}
			if (f == null) return InteractionResult.PASS;
			Life.stopHum(f);
			return hand == InteractionHand.MAIN_HAND && Rooms.wake(p, f) || hand != InteractionHand.MAIN_HAND ? InteractionResult.SUCCESS : InteractionResult.PASS;
		});
		UseEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || player.isShiftKeyDown() || !(player instanceof ServerPlayer p) || !"pwheel".equals(ChaosGem.bmId(p.getMainHandItem()))) return InteractionResult.PASS;
			Entity e = target instanceof Interaction i ? owner(i, p) : target;
			return e instanceof TamableAnimal f && f.getOwner() == p && rider(p, f) ? InteractionResult.SUCCESS : InteractionResult.PASS;
		});
		net.fabricmc.fabric.api.event.player.UseItemCallback.EVENT.register((player, level, hand) ->
			!level.isClientSide() && hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer p && player.getVehicle() instanceof TamableAnimal f && f.getOwner() == p
				&& "pwheel".equals(ChaosGem.bmId(p.getMainHandItem())) && rider(p, f) ? InteractionResult.SUCCESS : InteractionResult.PASS);
		UseEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || !Roster.ready()) return InteractionResult.PASS;
			Entity e = target instanceof Interaction i ? owner(i, p) : target;
			if (!p.isShiftKeyDown() && !(e instanceof TamableAnimal t && Crew.info(t) instanceof Crew.Info who && FEMALE_FOLLOWERS.contains(who.key()) && ChaosGem.bmId(p.getMainHandItem()) == null && isFlower(p.getMainHandItem(), BuiltInRegistries.ITEM.getKey(p.getMainHandItem().getItem()).toString()))) return InteractionResult.PASS;      // (flowers are only ever for giving: no need to sneak)
			if (!(e instanceof TamableAnimal f) || f.getOwner() != p && !Rooms.yours(p, f)) return InteractionResult.PASS;      // (at home it's its stand's, and yours all the same)
			// ChaosGem, WorldEnd, CeruleanMaw, StarMage, Pipshark, Chubby, GentleCreeper & MythicPack handle their own right-clicks (pet / feed / sit / menu)
			if (f.entityTags().contains(ChaosGem.HOST_TAG) || f.entityTags().contains(WorldEnd.HOST_TAG) || f.entityTags().contains(CeruleanMaw.HOST_TAG) || f.entityTags().contains(StarMage.HOST_TAG) || f.entityTags().contains(Pipshark.HOST_TAG) || f.entityTags().contains(Chubby.HOST_TAG) || f.entityTags().contains(GentleCreeper.HOST_TAG) || MythicPack.isHost(f)) return InteractionResult.PASS;
			Life.S st = Life.state(f);
			Life.stopHum(f);
			ItemStack held = p.getMainHandItem();
			// Bond 100 heirloom items can never be given away or fed to followers.
			if (Bond100.is(held)) {
				p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("You can't give away a Bond 100 Heirloom.").withColor(0xFFE08A));
				return InteractionResult.FAIL;
			}
			// (3.5s: a Black Market item is never taken for the plain item it's made from - only food is eaten, as before)
			if (ChaosGem.bmId(held) != null && !held.has(DataComponents.FOOD)) return InteractionResult.PASS;
			if (st == null) {
				// 3.5q: Support mineral feeding & themed daily gifts for non-roster pack followers (Mimic, Cairn, Knight, Stalker, Wilfrey, Dryad, etc.)
				Crew.Info ci = Crew.info(f);
				if (ci == null) return InteractionResult.PASS;
				if (held.isEmpty()) { if (!Temper.refuses(p, f)) petRest(p, f, ci); return InteractionResult.SUCCESS; }          // (3.5v: every follower can be petted, fed and grown close to)
				return tryNonRosterTreatOrGift(p, f, ci, held) || feedRest(p, f, ci, held) ? InteractionResult.SUCCESS : InteractionResult.PASS;
			}
			st.owner = p;
			if (held.isEmpty()) { if (!Temper.refuses(p, f)) pet(st, p); return InteractionResult.SUCCESS; }
			String id = BuiltInRegistries.ITEM.getKey(held.getItem()).toString();
			// 3.5q: Mineral / Ore feeding for Gem of Creativity (and mineral eaters) — 1x/day via lastFedDay
			if (MINERAL_FEEDERS.contains(st.r.key) && isMineralOrOre(id)) {
				feedMineral(st, p, held, id);
				return InteractionResult.SUCCESS;
			}
			// 3.5q: Undead/villainous followers accept mob drops (including rotten_flesh / spider_eye!) as daily themed gifts BEFORE food rejection!
			if (UNDEAD_VILLAIN.contains(st.r.key) && isMobDrop(id)) {
				themedGift(st, p, held, id, "mobdrop");
				return InteractionResult.SUCCESS;
			}
			// 3.5o: Daily Feeding System — any edible food feeds 1x per in-game day (favorite = bonus XP, disliked = refused)
			if (held.has(DataComponents.FOOD)) {
				feed(st, p, held);
				return InteractionResult.SUCCESS;
			}
			// 3.5q: Themed Daily Gifts (flowers/gems for female followers, armor/tool repair for warriors, or roster loves/likes/hates) — 1x/day
			String theme = matchTheme(st.r.key, held, id);
			if (theme != null) {
				themedGift(st, p, held, id, theme);
				return InteractionResult.SUCCESS;
			}
			String what = taste(st.r, held);
			if (what == null) return InteractionResult.PASS;
			gift(st, p, held, what);
			return InteractionResult.SUCCESS;
		});
	}

	/** its own riding item's use, if that's on p's Rat Pack (KillerWatt's Spark: slot 4; Apophiss's Oath: 7) */
	private static boolean rider(ServerPlayer p, TamableAnimal f) {
		var s = p.level().getServer();
		String fn = f.entityTags().contains("bm.kxpet") && ChaosGem.score(s, p, "bm.pw4") == 1 ? "p79/spark"
			: f.entityTags().contains("bm.appet") && ChaosGem.score(s, p, "bm.pw7") == 1 ? "p131/use" : null;
		if (fn == null) return false;
		s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), "execute as " + p.getStringUUID() + " at @s run function bm:" + fn);
		return true;
	}

	/** 3.5t: the follower a click box is for: the one it rides - or, a box that stands by itself (KillerWatt's, Apophiss's: they were
	 *  never found, so sneak + right-click went to the pack, which sat them or said how to ride), p's nearest of that kind. */
	private static final Map<String, String> BOXES = Map.of("bm.kxhit", "bm.kxpet", "bm.aphit", "bm.appet");
	static Entity owner(Interaction box, ServerPlayer p) {
		if (box.getVehicle() != null) return box.getVehicle();
		// Resolve custom-body relay hitboxes (bm.bhit) for ALL followers (including at-home Ava, Celi, Pearl, etc.)!
		var body = net.blackmarket.companion.body.Bodies.of(box);
		if (body != null && body.host instanceof TamableAnimal bh) return bh;
		for (var b : BOXES.entrySet()) {
			if (!box.entityTags().contains(b.getKey())) continue;
			Entity best = null;
			for (TamableAnimal f : p.level().getEntitiesOfClass(TamableAnimal.class, box.getBoundingBox().inflate(4), f -> (f.getOwner() == p || Rooms.yours(p, f)) && f.entityTags().contains(b.getValue())))
				if (best == null || f.distanceToSqr(box) < best.distanceToSqr(box)) best = f;
			if (best != null) return best;
		}
		// Fallback for detached follower click boxes belonging to the player or their at-home residents
		if (box.entityTags().stream().anyMatch(t -> t.startsWith("bm.") && !t.equals(Footwear.BOX) && !t.equals(Rack.BOX) && !t.equals(Holidays.HIT))) {
			TamableAnimal best = null; double bd = 2.6 * 2.6;
			for (TamableAnimal f : p.level().getEntitiesOfClass(TamableAnimal.class, box.getBoundingBox().inflate(2.6), f -> f.isAlive() && (f.getOwner() == p || Rooms.yours(p, f)))) {
				double d = f.distanceToSqr(box);
				if (d < bd) { bd = d; best = f; }
			}
			if (best != null) return best;
		}
		return box;
	}

	/** sitting, or with its hands full of something (a brush, a hand of cards): it's pleased, and it doesn't drop everything */
	private static boolean still(Life.S st) { return st.f.isOrderedToSit() || st.f.isInSittingPose() || Care.on(st) || Lounge.on(st) || !st.sat.isEmpty() && Life.now < st.satEnds; }

	static void pet(Life.S st, ServerPlayer p) {
		if (Trance.wake(p, st.f)) return;
		Life.P pp = Life.player(p);
		if (Life.now - st.lastGesture < 10) return;
		if (st.scene != null) Life.end(st);
		st.lookId = p.getId(); st.lookUntil = Life.now + 60;
		// (3.5j: don't bend a sitting follower's body with "lean"/"wag" — keeps seated poses 100% clean)
		if (!still(st)) {
			if (st.r.key.equals("axiom")) { Life.gesture(st.f, "ax_pet", 60, p.getId()); Life.at(st.f, "playsound minecraft:block.beacon.ambient neutral @a[distance=..16] ~ ~ ~ 0.9 1.7"); Life.at(st.f, "playsound minecraft:block.piston.contract neutral @a[distance=..16] ~ ~ ~ 0.5 0.6"); }
			else Life.gesture(st.f, st.r.animal() ? "wag" : "lean", 40, p.getId());
		}
		Life.face(st.f, st.r, "blush", 50);
		Life.particles(st.f, "minecraft:heart", 2);
		Bonds.Memo m = Bonds.of(p.getUUID(), st.r.key);
		m.pets++;
		Hearts.feel(st, 3);
		if (Life.now - m.lastPetGain > 600) { m.lastPetGain = Life.now; Memory.gain(st, 1); }
		if (Life.chance(pp.chatter == 0 ? 0.15 : 0.45)) Life.say(st, "pet", null, false);
	}

	/** "love", "like", "hate", "meh" (food or flowers), or null (it doesn't care) */
	static String taste(Roster.F r, ItemStack it) {
		String id = BuiltInRegistries.ITEM.getKey(it.getItem()).toString();
		if (r.loves.contains(id)) return "love";
		if (r.likes.contains(id)) return "like";
		if (r.hates.contains(id)) return "hate";
		if (Tastes.gift(r.key, id)) return "like";                                    // (3.6l: what it likes to have about it)
		if (it.has(DataComponents.FOOD) || it.is(ItemTags.BEE_FOOD)) return "meh";
		return null;
	}

	static void gift(Life.S st, ServerPlayer p, ItemStack held, String what) {
		if (Life.now - GAVE.getOrDefault(st.f.getUUID(), -100) < 10) return;                      // (one click's one gift. It used to be turned down, without a word, for any small move it had just made)
		GAVE.put(st.f.getUUID(), Life.now);
		if (st.scene != null) Life.end(st);
		long day = p.level().getDefaultClockTime() / 24000L;
		Bonds.Memo m = Bonds.of(p.getUUID(), st.r.key);
		String name = held.getHoverName().getString();
		String id = BuiltInRegistries.ITEM.getKey(held.getItem()).toString();
		st.lookId = p.getId(); st.lookUntil = Life.now + 60;
		if ("hate".equals(what)) {
			Life.say(st, what, Map.of("item", name), true);
			if (!still(st)) Life.gesture(st.f, "shake", 24, p.getId());
			Life.face(st.f, st.r, "angry", 60);
			return;
		}
		if (m.lastGiftDay == day && p.level().getGameTime() - m.lastGiftAt < 24000) {
			Life.face(st.f, st.r, "happy", 40);
			if (!still(st)) Life.gesture(st.f, "nod", 20, p.getId());
			Life.sayText(st, alreadyGiftedLine(st.r, name), Chatter.Kind.ANSWER);
			Speech.note(p, st.f, Component.literal("one gift a day").withStyle(s -> s.withColor(0xAAAAAA)));
			return;
		}
		Life.say(st, what, Map.of("item", name), true);
		switch (what) {
			case "love" -> { if (!still(st)) Life.gesture(st.f, "cheer", 30, p.getId()); Life.face(st.f, st.r, "love", 80); Life.particles(st.f, "minecraft:heart", 7); }
			case "like" -> { if (!still(st)) Life.gesture(st.f, st.r.animal() ? "wag" : "nod", 24, p.getId()); Life.face(st.f, st.r, "happy", 60); Life.particles(st.f, "minecraft:heart", 3); }
			default -> { if (!still(st)) Life.gesture(st.f, "tilt", 20, p.getId()); Life.face(st.f, st.r, "happy", 30); }
		}
		if (!p.getAbilities().instabuild) held.shrink(1);
		m.lastGiftDay = day; m.lastGiftAt = p.level().getGameTime(); Town.present(p, st);
		int score = what.equals("love") ? 3 : what.equals("like") ? 1 : 0;
		int xp = what.equals("love") ? 10 : what.equals("like") ? 6 : 3;
		if (score > 0) m.gifts.merge(id, score, Integer::sum);
		Memory.gain(st, xp);
		Speech.note(p, st.f, Component.literal("+" + xp + " bond").withStyle(s -> s.withColor(0x90E890)));
		Bonds.touch();
	}

	// ================================================================ 3.5q MINERAL FEEDING & THEMED DAILY GIFTS (1/DAY)
	static final Set<String> MINERAL_FEEDERS = Set.of("fract", "gem", "chaos", "mimic", "cairn", "ferro", "talus", "axiom", "patch", "gameboy");
	static final Set<String> FEMALE_FOLLOWERS = Set.of("emma", "celi", "ava", "pearlq", "nia", "gdoodle", "pxemma", "dryad");
	static final Set<String> UNDEAD_VILLAIN = Set.of(
		"demo", "omega", "sovereign", "bones",
		"stalker", "wil", "lantern", "mireling", "ratking", "count", "spawner", "kw", "eggbert", "batty"
	);
	static final Set<String> WARRIOR_FOLLOWERS = Set.of(
		"leo", "tul", "pearl", "celi", "lightbringer", "sovereign", "kw", "bloo", "demo", "omega", "ashur", "cecil",
		"pxleo", "knight", "ferro", "zib"
	);

	private static final Set<String> PRECIOUS_MINERALS = Set.of(
		"minecraft:diamond", "minecraft:emerald", "minecraft:amethyst_shard", "minecraft:amethyst_cluster",
		"minecraft:echo_shard", "minecraft:netherite_scrap", "minecraft:netherite_ingot", "minecraft:ancient_debris",
		"minecraft:gold_ingot", "minecraft:raw_gold", "minecraft:lapis_lazuli", "minecraft:quartz",
		"minecraft:prismarine_crystals", "minecraft:heart_of_the_sea", "minecraft:nether_star"
	);

	private static final Set<String> COMMON_MINERALS = Set.of(
		"minecraft:coal", "minecraft:charcoal", "minecraft:iron_ingot", "minecraft:raw_iron", "minecraft:iron_nugget",
		"minecraft:gold_nugget", "minecraft:copper_ingot", "minecraft:raw_copper", "minecraft:redstone",
		"minecraft:flint", "minecraft:glowstone_dust", "minecraft:prismarine_shard", "minecraft:obsidian",
		"minecraft:crying_obsidian", "minecraft:calcite", "minecraft:budding_amethyst", "minecraft:amethyst_block"
	);

	private static final Set<String> GEMS = Set.of(
		"minecraft:diamond", "minecraft:emerald", "minecraft:amethyst_shard", "minecraft:lapis_lazuli",
		"minecraft:prismarine_crystals", "minecraft:quartz", "minecraft:echo_shard", "minecraft:heart_of_the_sea",
		"minecraft:nether_star", "minecraft:gold_ingot"
	);

	private static final Set<String> RARE_MOB_DROPS = Set.of(
		"minecraft:blaze_rod", "minecraft:blaze_powder", "minecraft:ender_pearl", "minecraft:ghast_tear",
		"minecraft:phantom_membrane", "minecraft:wither_skeleton_skull", "minecraft:skeleton_skull",
		"minecraft:zombie_head", "minecraft:creeper_head", "minecraft:wither_rose", "minecraft:breeze_rod",
		"minecraft:shulker_shell", "minecraft:nether_star", "minecraft:echo_shard", "minecraft:sculk_catalyst"
	);

	private static final Set<String> COMMON_MOB_DROPS = Set.of(
		"minecraft:rotten_flesh", "minecraft:bone", "minecraft:spider_eye", "minecraft:fermented_spider_eye",
		"minecraft:gunpowder", "minecraft:string", "minecraft:slime_ball", "minecraft:magma_cream",
		"minecraft:ink_sac", "minecraft:glow_ink_sac"
	);

	private static final Set<String> LEO_FAV_REPAIR = Set.of(
		"minecraft:iron_ingot", "minecraft:leather", "minecraft:blue_dye"
	);

	private static final Set<String> WARRIOR_REPAIR = Set.of(
		"minecraft:iron_ingot", "minecraft:leather", "minecraft:blue_dye", "minecraft:light_blue_dye",
		"minecraft:cyan_dye", "minecraft:lapis_lazuli", "minecraft:gold_ingot", "minecraft:copper_ingot",
		"minecraft:netherite_ingot", "minecraft:netherite_scrap", "minecraft:diamond", "minecraft:flint",
		"minecraft:iron_chain", "minecraft:iron_nugget", "minecraft:string", "minecraft:phantom_membrane",
		"minecraft:obsidian"
	);

	static boolean isMineralOrOre(String id) {
		return PRECIOUS_MINERALS.contains(id) || COMMON_MINERALS.contains(id) || id.endsWith("_ore") || id.endsWith("_ingot");
	}

	static boolean isPreciousMineral(String id) {
		return PRECIOUS_MINERALS.contains(id) || id.contains("diamond_ore") || id.contains("emerald_ore") || id.contains("gold_ore");
	}

	static boolean isFlower(ItemStack held, String id) {
		return held.is(ItemTags.BEE_FOOD)
			|| id.equals("minecraft:spore_blossom") || id.equals("minecraft:flowering_azalea")
			|| id.equals("minecraft:pink_petals") || id.equals("minecraft:cherry_sapling")
			|| id.equals("minecraft:wither_rose") || id.equals("minecraft:wildflowers")
			|| id.endsWith("_tulip") || id.endsWith("_eyeblossom");
	}

	static boolean isMobDrop(String id) {
		return RARE_MOB_DROPS.contains(id) || COMMON_MOB_DROPS.contains(id);
	}

	private static String matchTheme(String key, ItemStack held, String id) {
		// Leo & warriors first for signature repair items (iron_ingot / leather / blue_dye)
		if (WARRIOR_FOLLOWERS.contains(key) && WARRIOR_REPAIR.contains(id)) {
			// Female warriors (e.g. Celi) receiving gems -> female gem gift; iron/leather/blue_dye -> warrior repair
			if (FEMALE_FOLLOWERS.contains(key) && GEMS.contains(id)) return "gem";
			return "warrior";
		}
		if (FEMALE_FOLLOWERS.contains(key)) {
			if (isFlower(held, id)) return "flower";
			if (GEMS.contains(id)) return "gem";
		}
		if (UNDEAD_VILLAIN.contains(key) && isMobDrop(id)) return "mobdrop";
		return null;
	}

	/** 3.5q: Feed minerals/ores to Roster mineral eaters (The Gem of Creativity) — 1x/day via lastFedDay */
	private static void feedMineral(Life.S st, ServerPlayer p, ItemStack held, String id) {
		if (Life.now - st.lastGesture < 10) return;
		if (st.scene != null) Life.end(st);
		long day = p.level().getDefaultClockTime() / 24000L;
		Bonds.Memo m = Bonds.of(p.getUUID(), st.r.key);
		String itemName = held.getHoverName().getString();
		st.lookId = p.getId(); st.lookUntil = Life.now + 60;
		if (m.lastFedDay == day) {
			Life.face(st.f, st.r, "happy", 40);
			Life.sayText(st, "(the Gem hums contentedly, already full of minerals today: -_-)", Chatter.Kind.ANSWER);
			Speech.note(p, st.f, Component.literal("one meal a day").withStyle(s -> s.withColor(0xAAAAAA)));
			return;
		}
		if (!p.getAbilities().instabuild) held.shrink(1);
		m.lastFedDay = day;
		boolean precious = isPreciousMineral(id);
		int xp = precious ? 14 : 8;
		st.f.heal(precious ? 8.0f : 5.0f);
		m.gifts.merge(id, precious ? 3 : 1, Integer::sum);
		Life.face(st.f, st.r, precious ? "love" : "happy", 80);
		if (!still(st)) Life.gesture(st.f, precious ? "cheer" : "hop", 28, p.getId());
		Life.particles(st.f, precious ? "minecraft:heart" : "minecraft:happy_villager", precious ? 7 : 5);
		if (precious) Life.particles(st.f, "minecraft:end_rod", 6);
		Life.at(st.f, "playsound minecraft:block.amethyst_block.chime player @a[distance=..14] ~ ~ ~ 0.85 " + (precious ? "1.45" : "1.15"));
		String up = itemName.toUpperCase(java.util.Locale.ROOT);                                 // (6.4b: it was the Gem's line, whoever was eating)
		Life.sayText(st, switch (st.r.key) {
			case "axiom" -> precious ? "(CRUNCH) " + up + ". THIS IS THE GOOD STUFF. THANK YOU." : "(CRUNCH) " + up + ": ACCEPTED. TEETH: HAPPY.";
			case "gameboy" -> precious ? up + "! POWER-UP! POWER-UP!" : "ATE " + up + "! +1 ENERGY!";
			case "patch" -> precious ? itemName + "?! That's going right in the MIDDLE of me!" : itemName + "! That fits HERE! ...No, HERE!";
			case "chaos" -> precious ? "(the " + itemName + " is gone. The Gem of Chaos hums, very low)" : "(it takes the " + itemName + " apart, one corner at a time)";
			case "gem" -> precious ? "(the Gem absorbs the " + itemName + " with a dazzling prismatic chime: :D <3)" : "(the Gem crunches the " + itemName + " into bright sparkles: :))";
			default -> precious ? "(the " + itemName + " goes in with a chime, and it glows)" : "(it crunches the " + itemName + ", and looks pleased)";
		}, Chatter.Kind.ANSWER);
		Speech.note(p, st.f, Component.literal("+" + xp + " bond")
			.withStyle(s -> s.withColor(precious ? 0xFFE066 : 0x80FF40).withBold(precious)));
		Memory.gain(st, xp);
		Bonds.touch();
	}

	/** 3.5q: Themed daily gift for Roster followers (flowers/gems, mob drops, warrior repair) — 1x/day via lastGiftDay */
	private static void themedGift(Life.S st, ServerPlayer p, ItemStack held, String id, String theme) {
		if (Life.now - GAVE.getOrDefault(st.f.getUUID(), -100) < 10) return;                      // (one click's one gift. It used to be turned down, without a word, for any small move it had just made)
		GAVE.put(st.f.getUUID(), Life.now);
		if (st.scene != null) Life.end(st);
		long day = p.level().getDefaultClockTime() / 24000L;
		Bonds.Memo m = Bonds.of(p.getUUID(), st.r.key);
		String itemName = held.getHoverName().getString();
		st.lookId = p.getId(); st.lookUntil = Life.now + 60;
		if (m.lastGiftDay == day && p.level().getGameTime() - m.lastGiftAt < 24000) {
			Life.face(st.f, st.r, "happy", 40);
			if (!still(st)) Life.gesture(st.f, "nod", 20, p.getId());
			Life.sayText(st, alreadyGiftedLine(st.r, itemName), Chatter.Kind.ANSWER);
			Speech.note(p, st.f, Component.literal("one gift a day").withStyle(s -> s.withColor(0xAAAAAA)));
			return;
		}
		if (!p.getAbilities().instabuild) held.shrink(1);
		m.lastGiftDay = day; m.lastGiftAt = p.level().getGameTime(); Town.present(p, st);

		boolean special = switch (theme) {
			case "gem" -> true;
			case "mobdrop" -> RARE_MOB_DROPS.contains(id);
			case "warrior" -> ("leo".equals(st.r.key) && LEO_FAV_REPAIR.contains(id)) || id.contains("netherite") || id.equals("minecraft:diamond");
			default -> st.r.loves.contains(id);
		};
		int xp = switch (theme) {
			case "warrior" -> ("leo".equals(st.r.key) && LEO_FAV_REPAIR.contains(id)) ? 12 : (special ? 10 : 8);
			case "gem" -> 10;
			case "mobdrop" -> special ? 10 : 7;
			default -> special ? 10 : 7;
		};
		xp = Temper.gift(st.r.key, theme, xp);
		m.gifts.merge(id, special ? 3 : 1, Integer::sum);
		if (!still(st)) {
			Life.gesture(st.f, special ? "cheer" : (st.r.animal() ? "wag" : "nod"), special ? 30 : 24, p.getId());
		}
		Life.face(st.f, st.r, special ? "love" : "happy", special ? 85 : 65);
		Life.particles(st.f, "minecraft:heart", special ? 7 : 4);
		if (special) Life.particles(st.f, "minecraft:end_rod", 5);
		String snd = switch (theme) {
			case "warrior" -> "minecraft:block.anvil.use";
			case "gem" -> "minecraft:block.amethyst_block.chime";
			case "mobdrop" -> "minecraft:entity.experience_orb.pickup";
			default -> "minecraft:entity.player.levelup";
		};
		Life.at(st.f, "playsound " + snd + " player @a[distance=..14] ~ ~ ~ 0.55 " + ("warrior".equals(theme) ? "1.35" : "1.25"));
		Life.sayText(st, themedGiftLine(st.r, itemName, id, theme), Chatter.Kind.ANSWER);
		Speech.note(p, st.f, Component.literal("+" + xp + " bond")
			.withStyle(s -> s.withColor(special ? 0xFFE066 : 0x80FF40).withBold(special)));
		Memory.gain(st, xp);
		Bonds.touch();
	}

	/** 3.5q: Mineral feeding & themed daily gifts for non-roster followers (Mimic, Cairn, Knight, Stalker, Wilfrey, Dryad, 8-Bit Emma/Leo, etc.) */
	private static final Map<UUID, Integer> GAVE = new java.util.HashMap<>();
	private static final Map<UUID, Integer> PETTED = new java.util.HashMap<>();
	private static void petRest(ServerPlayer p, TamableAnimal f, Crew.Info ci) {
		if (Life.now - PETTED.getOrDefault(f.getUUID(), -100) < 10) return;
		PETTED.put(f.getUUID(), Life.now);
		Bonds.Memo m = Bonds.of(p.getUUID(), ci.key());
		m.pets++;
		f.getLookControl().setLookAt(p, 40, 40);
		Life.particles(f, "minecraft:heart", 3);
		Life.at(f, "playsound minecraft:block.amethyst_block.chime player @a[distance=..10] ~ ~ ~ 0.4 1.6");
		if (Life.now - m.lastPetGain > 600) { m.lastPetGain = Life.now; grow(p, f, ci, 1, false); }
	}

	/** any food, once a day */
	private static boolean feedRest(ServerPlayer p, TamableAnimal f, Crew.Info ci, ItemStack held) {
		if (!held.has(DataComponents.FOOD)) return false;
		Bonds.Memo m = Bonds.of(p.getUUID(), ci.key());
		long day = p.level().getDefaultClockTime() / 24000L;
		String id = BuiltInRegistries.ITEM.getKey(held.getItem()).toString();
		if (m.lastFedDay == day) { Speech.note(p, f, Component.literal("full for today").withColor(0xAAAAAA)); return true; }
		if (GROSS_FOODS.contains(id) && !UNDEAD_VILLAIN.contains(ci.key())) { Life.particles(f, "minecraft:smoke", 4); Speech.note(p, f, Component.literal(ci.name() + " won't touch that").withColor(0xFF7060)); return true; }
		if (!p.getAbilities().instabuild) {
			held.shrink(1);
			ItemStack back = id.equals("minecraft:honey_bottle") ? new ItemStack(Items.GLASS_BOTTLE) : id.endsWith("_stew") || id.endsWith("_soup") ? new ItemStack(Items.BOWL) : ItemStack.EMPTY;
			if (!back.isEmpty() && !p.getInventory().add(back)) Life.give(p, back);
		}
		m.lastFedDay = day;
		f.heal(5);
		Life.particles(f, "minecraft:heart", 5);
		Life.at(f, "playsound minecraft:entity.generic.eat player @a[distance=..12] ~ ~ ~ 0.8 1.05");
		grow(p, f, ci, 7 + fine(id), true);
		return true;
	}

	private static void grow(ServerPlayer p, TamableAnimal f, Crew.Info ci, int n, boolean show) {
		String up = Bonds.gain(p.getUUID(), ci.key(), n);
		Bonds.touch();
		if (up != null) { Life.particles(f, "minecraft:totem_of_undying", 10); Speech.note(p, f, Component.literal("bond up: " + up).withColor(0xFFE066)); }
		else if (show) Speech.note(p, f, Component.literal("+" + n + " bond").withColor(0x80FF40));
	}

	private static boolean tryNonRosterTreatOrGift(ServerPlayer p, TamableAnimal f, Crew.Info ci, ItemStack held) {
		String key = ci.key();
		String id = BuiltInRegistries.ITEM.getKey(held.getItem()).toString();
		String itemName = held.getHoverName().getString();
		long day = p.level().getDefaultClockTime() / 24000L;
		Bonds.Memo m = Bonds.of(p.getUUID(), key);

		// 1. Mineral / Ore Feeding (The Mimic, The Cairn, Ferro, Talus) — 1x/day via lastFedDay
		if (MINERAL_FEEDERS.contains(key) && isMineralOrOre(id)) {
			if (m.lastFedDay == day) {
				Speech.say(f, ci.key(), ci.name(), ci.color(), nonRosterFullMineral(key), p, Chatter.Kind.ANSWER);
				Speech.note(p, f, Component.literal("one meal a day").withStyle(s -> s.withColor(0xAAAAAA)));
				return true;
			}
			if (!p.getAbilities().instabuild) held.shrink(1);
			m.lastFedDay = day;
			boolean precious = isPreciousMineral(id);
			int xp = precious ? 14 : 8;
			f.heal(precious ? 10.0f : 6.0f);
			m.gifts.merge(id, precious ? 3 : 1, Integer::sum);
			Life.particles(f, precious ? "minecraft:heart" : "minecraft:happy_villager", precious ? 7 : 5);
			if (precious) Life.particles(f, "minecraft:end_rod", 5);
			String snd = "mimic".equals(key) ? "minecraft:block.chest.close" : "minecraft:block.amethyst_block.chime";
			Life.at(f, "playsound " + snd + " player @a[distance=..14] ~ ~ ~ 0.8 " + (precious ? "1.35" : "1.05"));
			Speech.say(f, ci.key(), ci.name(), ci.color(), nonRosterMineralLine(key, itemName, precious), p, Chatter.Kind.ANSWER);
			String lvUp = Bonds.gain(p.getUUID(), key, xp);
			Bonds.touch();
			Speech.note(p, f, Component.literal(lvUp != null
				? "bond up: " + lvUp
				: "+" + xp + " bond")
				.withStyle(s -> s.withColor(precious ? 0xFFE066 : 0x80FF40).withBold(precious || lvUp != null)));
			return true;
		}

		// 2. Themed Daily Gifts for non-roster followers (female flowers/gems, undead mob drops, warrior repair) — 1x/day via lastGiftDay
		String theme = matchTheme(key, held, id);
		if (theme == null) return false;
		if (m.lastGiftDay == day && p.level().getGameTime() - m.lastGiftAt < 24000) {
			Speech.say(f, ci.key(), ci.name(), ci.color(), nonRosterAlreadyGifted(key), p, Chatter.Kind.ANSWER);
			Speech.note(p, f, Component.literal("one gift a day").withStyle(s -> s.withColor(0xAAAAAA)));
			return true;
		}
		if (!p.getAbilities().instabuild) held.shrink(1);
		m.lastGiftDay = day; m.lastGiftAt = p.level().getGameTime();
		boolean special = "gem".equals(theme) || RARE_MOB_DROPS.contains(id) || ("pxleo".equals(key) && LEO_FAV_REPAIR.contains(id));
		int xp = Temper.gift(key, theme, special ? 10 : 7);
		m.gifts.merge(id, special ? 3 : 1, Integer::sum);
		Life.particles(f, "minecraft:heart", special ? 6 : 4);
		if (special) Life.particles(f, "minecraft:end_rod", 4);
		Life.at(f, "playsound minecraft:entity.experience_orb.pickup player @a[distance=..14] ~ ~ ~ 0.65 1.3");
		Speech.say(f, ci.key(), ci.name(), ci.color(), nonRosterGiftLine(key, ci.name(), itemName, theme), p, Chatter.Kind.ANSWER);
		String lvUp = Bonds.gain(p.getUUID(), key, xp);
		Bonds.touch();
		Speech.note(p, f, Component.literal(lvUp != null
			? "bond up: " + lvUp
			: "+" + xp + " bond")
			.withStyle(s -> s.withColor(special ? 0xFFE066 : 0x80FF40).withBold(special || lvUp != null)));
		return true;
	}

	private static String nonRosterMineralLine(String key, String itemName, boolean precious) {
		return switch (key) {
			case "mimic" -> precious
				? "(CHOMP! The Mimic snaps its lid joyfully over the glittering " + itemName + " and rattles with glee!)"
				: "(CHOMP! The Mimic gulps down the " + itemName + " with a satisfied wooden clack!)";
			case "cairn" -> precious
				? "(the Cairn's waystone heart blazes warmly as it absorbs the " + itemName + " with a resonant chime)"
				: "(the Cairn draws the " + itemName + " into its stacked stones with a calm, pleased rumble)";
			case "ferro" -> "(magnetic sparks dance cheerfully as the Ferro assimilates the " + itemName + ")";
			case "talus" -> "(Talus rumbles deeply, mossy stone glowing softly as it absorbs the " + itemName + ")";
			default -> "(absorbs the " + itemName + " contentedly)";
		};
	}

	private static String nonRosterFullMineral(String key) {
		return switch (key) {
			case "mimic" -> "(the Mimic burps a tiny puff of gold dust — already full of minerals today)";
			case "cairn" -> "(the Cairn's waystone glows steadily — already nourished with minerals today)";
			default -> "(already had its fill of minerals today)";
		};
	}

	private static String nonRosterGiftLine(String key, String name, String itemName, String theme) {
		return switch (key) {
			case "pxemma" -> "flower".equals(theme)
				? "Ooh, a pixel-perfect " + itemName + "! Thank you so much!!"
				: "Whoa, a shiny " + itemName + "!! Looks awesome — thank you!";
			case "pxleo" -> "Good " + itemName + ". Keeps gear ready.";
			case "dryad" -> "(spores drift gently around the Mushroom Dryad as she accepts the " + itemName + ")";
			case "knight" -> "(The Hollow Statue Knight salutes crisply, folding the " + itemName + " into its stone plate)";
			case "stalker" -> "(The Stalker's shadow coils silently around the " + itemName + " with an approving rasp)";
			case "wil" -> "(Wilfrey's bones rattle appreciatively as he pockets the " + itemName + ")";
			case "lantern" -> "(the Arachno-Lantern's flame flares brightly around the " + itemName + ")";
			case "mireling" -> "(the Mireling chitters happily and tucks the " + itemName + " into its moss)";
			case "ratking" -> "(the Rat King's crown glints approvingly as it accepts the " + itemName + ")";
			case "count" -> "(the Count gives a crisp, theatrical bow over the " + itemName + ")";
			case "spawner" -> "(sparks swirl eagerly inside the Spawner's cage over the " + itemName + ")";
			default -> "(" + name + " accepts the " + itemName + " gratefully)";
		};
	}

	private static String nonRosterAlreadyGifted(String key) {
		return switch (key) {
			case "pxemma" -> "Hehe, you already spoiled me today! Save that for tomorrow!";
			case "pxleo" -> "Already received gear today. Tomorrow.";
			default -> "(already received a gift earlier today)";
		};
	}

	private static String alreadyGiftedLine(Roster.F r, String itemName) {
		return switch (r.key) {
			case "gem" -> "(the Gem chimes softly, already received a gift today: -_-)";
			case "bender" -> "(he wags politely at the " + itemName + " — already got a treat today)";
			case "bones" -> "(he bumps your hand gently — already claimed his prize today)";
			case "henry" -> "(Henry blinks serenely — already accepted today's tribute)";
			case "nia" -> "(Nia purrs softly, already gifted today)";
			case "gdoodle" -> "(she preens her golden feathers — already received today's shiny)";
			case "kw" -> "Two in one day? Now I KNOW you want something.";
			case "bloo" -> "Already got gift today. Hrn.";
			case "glitch" -> "\"D41LY_G1FT_C4P R34CH3D. TRY T0M0RR0W!\"";
			case "emma" -> "Aww, you already spoiled me today! Save that " + itemName + " for tomorrow, okay?";
			case "leo" -> "Already gifted today. Save it.";
			case "cecil" -> "Whoa, easy — you already hooked me up today! Catch me tomorrow, kid.";
			case "celi" -> "One gift a day, pal — don't go spoiling me. Bring that " + itemName + " tomorrow.";
			case "apo" -> "You have already presented a gift today. Restraint is a virtue — save it for the morrow.";
			case "pearlq" -> "Bless your generous heart, sweetheart, you already treated me today! Save it for tomorrow.";
			case "pearl" -> "One gift a day, sweetheart, or folks'll talk! Gimme it tomorrow!";
			case "tul" -> "Easy there, mate — already took my share of plunder today! Tomorrow at dawn.";
			case "fishy" -> "Oh, how terribly generous, though you already gifted me today! Perhaps tomorrow!";
			case "omega" -> "One tribute per day suffices. Hold that " + itemName + " until dawn.";
			case "ashur" -> "Already got my share today — bring that " + itemName + " back tomorrow.";
			case "ava" -> "You've already been so kind to me today... save that " + itemName + " for tomorrow.";
			case "demo" -> "Already took a cut today. Save the " + itemName + " for tomorrow.";
			case "lightbringer" -> "Your generosity already blessed me today, friend. Save that for tomorrow.";
			case "sovereign" -> "I ALREADY RECEIVED A GIFT TODAY. SAVE THE " + itemName.toUpperCase(java.util.Locale.ROOT) + " FOR TOMORROW.";
			default -> r.animal() ? "(already received a gift earlier today)" : "You already gave me a gift today — save that " + itemName + " for tomorrow!";
		};
	}

	private static String themedGiftLine(Roster.F r, String itemName, String id, String theme) {
		if ("flower".equals(theme)) {
			return switch (r.key) {
				case "emma" -> "Ooh, a " + itemName + "?! For me?! It's gorgeous — I'm pressing it right into my journal!";
				case "celi" -> "Wait — a " + itemName + "? ...Okay, fine, that's actually really sweet. Thanks.";
				case "ava" -> "Oh... a " + itemName + ". How gentle and thoughtful of you — I'll treasure it.";
				case "pearlq" -> "Well bless my soul — a fresh " + itemName + " for an old sea queen! Thank you, sweetheart!";
				case "nia" -> "(Nia sniffs the " + itemName + " delicately and rubs her cheek against your hand, purring)";
				case "gdoodle" -> "(she tucks the " + itemName + " by her golden wing with a happy little honk!)";
				default -> r.animal() ? "(sniffs the " + itemName + " happily)" : "What a lovely " + itemName + " — thank you!";
			};
		}
		if ("gem".equals(theme)) {
			return switch (r.key) {
				case "emma" -> "Whoa, a " + itemName + "!! Look how it sparkles — you're seriously the best!!";
				case "celi" -> "Whoa — a " + itemName + "?! Okay, you definitely know how to pick a gift. Mine now!";
				case "ava" -> "A " + itemName + "... it shines like starlight. Thank you so much.";
				case "pearlq" -> "Well I'll be—pardon my French! A gleaming " + itemName + "! Now THAT'S treasure, kid!";
				case "nia" -> "(Nia's eyes gleam wide at the sparkling " + itemName + ", bell jingling joyfully!)";
				case "gdoodle" -> "(she admires the gleaming " + itemName + " and lets out a triumphant golden HONK!)";
				default -> r.animal() ? "(eyes the glittering " + itemName + " with delight!)" : "A " + itemName + "?! Stunning — thank you!";
			};
		}
		if ("mobdrop".equals(theme)) {
			return switch (r.key) {
				case "demo" -> "Heh... " + itemName + "? Fresh off a kill, too. Now THAT'S a gift worth keeping.";
				case "kw" -> "Fresh off the bone. " + itemName + "... you do have your uses.";
				case "omega" -> itemName + " — spoils of the dark. A fitting tribute. You have my respect.";
				case "sovereign" -> "REMAINS OF THE FALLEN. " + itemName.toUpperCase(java.util.Locale.ROOT) + ". I WILL HOLD IT.";
				case "bones" -> "(CHOMP! Bones snaps up the " + itemName + " eagerly and circles you with ecstatic shark blubs!)";
				default -> r.animal() ? "(claims the " + itemName + " eagerly!)" : "Fine trophy — I'll gladly take this " + itemName + ".";
			};
		}
		// theme == "warrior" (armor & tool repair / upkeep / blue dye for Leo!)
		return switch (r.key) {
			case "leo" -> {
				if ("minecraft:blue_dye".equals(id)) yield "Blue dye. Keeps the crest sharp. Thanks.";
				if ("minecraft:iron_ingot".equals(id)) yield "Good iron. My armor needed patching.";
				if ("minecraft:leather".equals(id)) yield "Fresh leather. Good for straps. Thanks.";
				yield "Solid gear upkeep. Much appreciated.";
			}
			case "pearl" -> "A " + itemName + "! For me! I ain't even gonna sell it! ...I'm gonna THINK about it, but I ain't gonna.";
			case "tul" -> "Fine " + itemName + "! Keeps a captain's steel sharp and boots patched — much obliged, mate!";
			case "celi" -> "Ooh, " + itemName + " — handy for keeping my spear and gear in top shape. Smart move!";
			case "lightbringer" -> "This " + itemName + " will mend both blade and plate. My gratitude, friend.";
			case "sovereign" -> "GOOD " + itemName.toUpperCase(java.util.Locale.ROOT) + " FOR UPKEEP. THANK YOU.";
			case "cecil" -> "Hey, " + itemName + "! Gotta keep the gear looking sharp — nice thinking, kid.";
			case "demo" -> "Heh, " + itemName + " for the gear? Practical. I'll take it.";
			case "omega" -> "Fine " + itemName + ". Well-kept steel decides battles before they begin.";
			case "ashur" -> "Solid " + itemName + "! Throw it in the forge and we're set!";
			case "kw" -> "(he holds the " + itemName + " up to the light in his chest, and doesn't ask what it costs)";
			case "bloo" -> "Good " + itemName + ". Strong. Hrn.";
			default -> r.animal() ? "(accepts the " + itemName + " appreciatively)" : "Great " + itemName + " — handy for keeping gear repaired!";
		};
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
		Map.entry("pearl", "minecraft:cooked_cod"),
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
		Map.entry("keeper", "minecraft:honey_bottle"), Map.entry("emerson", "minecraft:cooked_salmon"), Map.entry("axel", "minecraft:pumpkin_pie"), Map.entry("aristo", "minecraft:golden_apple"), Map.entry("fract", "minecraft:glow_berries"), Map.entry("galax", "minecraft:cookie"), Map.entry("patch", "minecraft:cookie"), Map.entry("vivi", "minecraft:honey_bottle"), Map.entry("allie", "minecraft:cake"), Map.entry("zib", "minecraft:cookie"), Map.entry("steve", "minecraft:cooked_beef"));

	/** 3.7e, the owner: "High quality foods (like golden apples, carrots, and enchanted golden apples) should boost bond much higher, with enchanted golden apples giving the highest bond boost": over what the meal is worth anyway */
	private static int fine(String id) {
		return switch (id) { case "minecraft:enchanted_golden_apple" -> 100; case "minecraft:golden_apple" -> 40; case "minecraft:golden_carrot" -> 25; default -> 0; };
	}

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
		Map.entry("pearl", Set.of("minecraft:dried_kelp", "minecraft:sweet_berries", "minecraft:beetroot_soup")),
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
		Map.entry("keeper", Set.of("minecraft:dried_kelp", "minecraft:chorus_fruit")), Map.entry("emerson", Set.of("minecraft:pufferfish", "minecraft:spider_eye")), Map.entry("axel", Set.of("minecraft:dried_kelp", "minecraft:pufferfish")), Map.entry("aristo", Set.of("minecraft:dried_kelp", "minecraft:potato")), Map.entry("fract", Set.of("minecraft:dried_kelp", "minecraft:spider_eye")), Map.entry("galax", Set.of("minecraft:beetroot", "minecraft:spider_eye")), Map.entry("patch", Set.of("minecraft:dried_kelp", "minecraft:poisonous_potato")), Map.entry("vivi", Set.of("minecraft:potato", "minecraft:baked_potato", "minecraft:poisonous_potato")), Map.entry("allie", Set.of("minecraft:dried_kelp", "minecraft:beetroot")), Map.entry("zib", Set.of("minecraft:spider_eye", "minecraft:pufferfish")), Map.entry("steve", Set.of("minecraft:poisonous_potato", "minecraft:rotten_flesh")));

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
			if (!still(st)) Life.gesture(st.f, "nod", 20, p.getId());
			Life.sayText(st, feedReaction(st.r, foodName, id, "full", false), Chatter.Kind.ANSWER);
			Speech.note(p, st.f, Component.literal("one meal a day").withStyle(s -> s.withColor(0xAAAAAA)));
			return;
		}

		Hearts.H mine = Hearts.of(st.r.key);                                   // (3.5v: its own tastes, real likes and dislikes - hearts_*.txt)
		boolean isFav = mine != null ? id.equals(mine.fav) : id.equals(FAV_FOOD.get(st.r.key)) || st.r.loves.contains(id);
		boolean isDisliked = !isFav && (GROSS_FOODS.contains(id) || (mine != null ? mine.hates.contains(id) : st.r.hates.contains(id) || DISLIKED_FOOD.getOrDefault(st.r.key, Set.of()).contains(id)));
		if (isDisliked) {
			if (!still(st)) Life.gesture(st.f, "shake", 24, p.getId());
			Life.face(st.f, st.r, "angry", 60);
			Life.particles(st.f, "minecraft:smoke", 5);
			Life.at(st.f, "playsound minecraft:entity.villager.no player @a[distance=..12] ~ ~ ~ 0.65 1.1");
			Life.sayText(st, feedReaction(st.r, foodName, id, "dislike", false), Chatter.Kind.ANSWER);
			Speech.note(p, st.f, Component.literal(st.r.name + " can't stand " + foodName).withStyle(s -> s.withColor(0xFF7060)));
			Hearts.feel(st, -4); Hearts.table(p, st, id, false);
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
			int xp = (firstFind ? 20 : 12) + fine(id);
			m.gifts.merge(id, 3, Integer::sum);
			if (!still(st)) Life.gesture(st.f, "cheer", 34, p.getId());
			Life.face(st.f, st.r, "love", 90);
			Life.particles(st.f, "minecraft:heart", 8);
			Life.particles(st.f, "minecraft:end_rod", 6);
			Life.at(st.f, "playsound minecraft:entity.player.levelup player @a[distance=..14] ~ ~ ~ 0.55 1.5");
			Life.sayText(st, feedReaction(st.r, foodName, id, "fav", firstFind), Chatter.Kind.ANSWER);
			Speech.note(p, st.f, Component.literal(firstFind
				? "✦ FAVORITE FOOD DISCOVERED! " + st.r.name + " loves " + foodName + "! (+" + xp + " Bond XP) ✦"
				: "✦ Fed " + st.r.name + " their favorite " + foodName + "! (+" + xp + " Bond XP) ✦")
				.withStyle(s -> s.withColor(0xFFE066).withBold(true)));
			Memory.gain(st, xp);
		} else if (mine != null ? mine.likes.contains(id) : st.r.likes.contains(id)) {
			st.f.heal(5.0f);
			m.gifts.merge(id, 1, Integer::sum);
			if (!still(st)) Life.gesture(st.f, st.r.animal() ? "wag" : "nod", 24, p.getId());
			Life.face(st.f, st.r, "happy", 60);
			Life.particles(st.f, "minecraft:heart", 4);
			Life.sayText(st, feedReaction(st.r, foodName, id, "like", false), Chatter.Kind.ANSWER);
			Speech.note(p, st.f, Component.literal(st.r.name + " enjoyed the " + foodName + "! (+" + (7 + fine(id)) + " Bond XP)").withStyle(s -> s.withColor(0x80FF40)));
			Memory.gain(st, 7 + fine(id));
		} else {
			st.f.heal(4.0f);
			if (!still(st)) Life.gesture(st.f, "nod", 20, p.getId());
			Life.face(st.f, st.r, "happy", 50);
			Life.particles(st.f, "minecraft:happy_villager", 4);
			Life.sayText(st, feedReaction(st.r, foodName, id, "ok", false), Chatter.Kind.ANSWER);
			Speech.note(p, st.f, Component.literal("Fed " + st.r.name + " " + foodName + ". (+" + (4 + fine(id)) + " Bond XP)").withStyle(s -> s.withColor(0x90E890)));
			if (fine(id) > 0) Life.particles(st.f, "minecraft:heart", 6);
			Memory.gain(st, 4 + fine(id));
		}
		Hearts.feel(st, isFav ? 30 : 15); Hearts.table(p, st, id, true);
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
				case "full" -> "(she preens her golden feathers calmly — already full for today)";
				case "dislike" -> "(she HONKS indignantly at the " + foodName + " and flaps away!)";
				case "fav" -> "(she gobbles the " + foodName + " and lets out a triumphant golden HONK!)";
				case "like" -> "(she pecks up the " + foodName + " with a pleased little honk)";
				default -> "(she nibbles the " + foodName + " and ruffles her golden feathers)";
			};
			// ---- Gruff / Terse / Glitch Voices ----
			case "kw" -> switch (kind) {
				case "full" -> "No more. I don't strictly eat. I was being polite.";
				case "dislike" -> "Is this a punishment? It's a very good one.";
				case "fav" -> "...Hmph. Even hatred remembers the taste of good food.";
				case "like" -> "You're feeding me. The last one who did that regretted it. ...It's good.";
				default -> "(he turns the " + foodName + " over in his claws, looking for the catch, and eats it)";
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
					: "Splendid. " + foodName + " remains a rare civility in an otherwise uncivilized world.";
				case "like" -> "Quite agreeable. One does appreciate good " + foodName + ".";
				default -> "Passable sustenance. Thank you kindly.";
			};
			case "pearlq" -> switch (kind) {
				case "full" -> "Easy there, sweetheart, I'm full up to the gunwales! Save that " + foodName + " for tomorrow.";
				case "dislike" -> "Ugh, no thank you, hon — " + foodName + " turns my stomach right upside down!";
				case "fav" -> firstFind
					? "Well I'll be—pardon my French! " + foodName + "?! You found my favorite, sweetheart!"
					: "Ooh, " + foodName + "! Bless your heart, nothing warms these old bones quite like it!";
				case "like" -> "Good " + foodName + ", hon! Hits the spot like a fair breeze.";
				default -> "Why thank you, hon — never say no to honest rations.";
			};
			case "pearl" -> switch (kind) {
				case "full" -> "I'm stuffed, pal. Wrap the " + foodName + ", I'll take it to go. Tomorrow.";
				case "dislike" -> "Sweetheart, I SELL garbage. I don't eat it.";
				case "fav" -> firstFind
					? "Is that... " + foodName + "? For ME? Hot? ...Gimme a second. Nobody move. This is a private moment."
					: foodName + "! Ohh, ya spoil me! Ya can't BUY service like this! Well, ya can. From me.";
				case "like" -> "Good " + foodName + "! Fresh! I'd put my name on that!";
				default -> "Free food's the best food, pal. Thanks.";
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
				case "full" -> "Belly's full for today — keep that " + foodName + " for tomorrow's shift.";
				case "dislike" -> foodName + "? Wouldn't feed that to a pit mule. Keep it.";
				case "fav" -> firstFind
					? "Well now — " + foodName + "?! Worth its weight in ore, that's my favorite! Much obliged!"
					: "Hah! " + foodName + " — proper miner's grub! You know how to keep a partner going.";
				case "like" -> "Good " + foodName + ". Honest grub for honest work — I'll take it!";
				default -> "Free " + foodName + "? Never turn down a warm meal after a shift.";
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
				case "full" -> "I HAVE ALREADY EATEN TODAY. KEEP THE " + foodName.toUpperCase(java.util.Locale.ROOT) + " FOR TOMORROW.";
				case "dislike" -> "NO. NOT " + foodName.toUpperCase(java.util.Locale.ROOT) + ". THANK YOU ANYWAY.";
				case "fav" -> firstFind
					? foodName.toUpperCase(java.util.Locale.ROOT) + "... I DID NOT KNOW I HAD A FAVORITE. NOW I DO."
					: foodName.toUpperCase(java.util.Locale.ROOT) + ". YOU REMEMBERED. THANK YOU.";
				case "like" -> "GOOD " + foodName.toUpperCase(java.util.Locale.ROOT) + ". I LIKE THIS.";
				default -> foodName.toUpperCase(java.util.Locale.ROOT) + ". THANK YOU.";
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
