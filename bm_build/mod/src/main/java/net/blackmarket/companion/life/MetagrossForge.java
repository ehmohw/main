package net.blackmarket.companion.life;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.entity.ShelfBlockEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 4.2g / 4.2t: Nanoblock & 8-Bit Amiibo Ground Forging by The Gem of Creativity!
 * Recipes (drop 1 of each within 5.2 blocks of a live Gem of Creativity):
 *   Iron Ingot + Lapis Lazuli        -> Metagross Nanoblock Doll
 *   Gold Ingot + Iron/Silver Ingot   -> Shiny Metagross Nanoblock Doll
 *   Blaze Powder + Copper Ingot      -> Charizard Nanoblock Doll
 *   Blaze Powder + Coal              -> Shiny Charizard Nanoblock Doll
 *   Emerald + Phantom Membrane       -> Rayquaza Nanoblock Doll
 *   Gold Ingot + Obsidian            -> Shiny Rayquaza Nanoblock Doll
 *   Red Mushroom + Brick             -> 8-Bit Mario Amiibo (Classic)
 *   Red Mushroom + Lapis Lazuli      -> 8-Bit Mario Amiibo (Modern)
 *   Emerald + Wooden Sword           -> 8-Bit Link Amiibo
 *   Rayquaza Doll + Ancient Debris   -> Sky Tower Rayquaza Statue
 *   Shiny Rayquaza + Ancient Debris  -> Shiny Sky Tower Rayquaza Statue
 *   Lapis + Iron Ingot + Redstone    -> Captain America's 3D Pixel Shield (wall-mount / lean!)
 *   Emerald + Slime Ball             -> 8-Bit Luigi Amiibo
 *   Gold Ingot + Amethyst Shard      -> 8-Bit Wario Amiibo
 *   Ender Pearl + Iron Nugget        -> 8-Bit Waluigi Amiibo
 */
public final class MetagrossForge {
	private MetagrossForge() {}

	static final String DISPLAY_TAG = "bm.metagross";
	static final String BOX_TAG = "bm.mgbox";
	private static final Map<String, Long> SEEN_DAY = new HashMap<>();

	private record DollDef(String id, String model, String label, String desc, int color, boolean shiny, String dustRgb) {}

	private static final Map<String, DollDef> DOLLS = Map.ofEntries(
		Map.entry("metagross",       new DollDef("metagross",       "bm:doll_metagross",       "✦ Metagross Nanoblock Doll ✦",       "A crisp blue-and-steel nanoblock sculpture crafted by the Gem.", 0x38BDF8, false, "0.15,0.68,0.95")),
		Map.entry("metagross_shiny", new DollDef("metagross_shiny", "bm:doll_metagross_shiny", "✦ Shiny Metagross Nanoblock Doll ✦", "A gleaming silver-and-gold nanoblock sculpture crafted by the Gem.", 0xFFE070, true,  "0.95,0.82,0.22")),
		Map.entry("charizard",       new DollDef("charizard",       "bm:doll_charizard",       "✦ Charizard Nanoblock Doll ✦",       "A fiery orange-and-teal nanoblock dragon crafted by the Gem.", 0xFF7B3A, false, "0.96,0.44,0.14")),
		Map.entry("charizard_shiny", new DollDef("charizard_shiny", "bm:doll_charizard_shiny", "✦ Shiny Charizard Nanoblock Doll ✦", "A fierce obsidian-and-crimson shiny Charizard crafted by the Gem.", 0xFF5566, true,  "0.86,0.18,0.24")),
		Map.entry("rayquaza",        new DollDef("rayquaza",        "bm:doll_rayquaza",        "✦ Rayquaza Nanoblock Doll ✦",        "A soaring emerald Sky High nanoblock dragon crafted by the Gem.", 0x2ED67A, false, "0.10,0.72,0.42")),
		Map.entry("rayquaza_shiny",  new DollDef("rayquaza_shiny",  "bm:doll_rayquaza_shiny",  "✦ Shiny Rayquaza Nanoblock Doll ✦",  "A majestic black-and-gold shiny Rayquaza crafted by the Gem.", 0xFFD95A, true,  "0.98,0.80,0.20")),
		Map.entry("mario_classic",   new DollDef("mario_classic",   "bm:doll_mario_classic",   "✦ 8-Bit Mario Amiibo (Classic) ✦",   "Retro 30th-anniversary pixel Mario on a green warp pipe!", 0xFF5A4E, false, "0.92,0.22,0.20")),
		Map.entry("mario_modern",    new DollDef("mario_modern",    "bm:doll_mario_modern",    "✦ 8-Bit Mario Amiibo (Modern) ✦",    "Modern-palette 3D pixel Mario on a green warp pipe!", 0x4EA3FF, false, "0.18,0.52,0.95")),
		Map.entry("link_8bit",       new DollDef("link_8bit",       "bm:doll_link_8bit",       "✦ 8-Bit Link Amiibo ✦",              "Classic 3D pixel Link with his iconic cross shield!", 0x7CE052, false, "0.38,0.78,0.18")),
		Map.entry("sky_tower",       new DollDef("sky_tower",       "bm:doll_sky_tower",       "✦ Sky Tower Rayquaza Statue ✦",      "Rayquaza coiled above ancient Sky Tower clouds & Zinnia!", 0x2ED67A, false, "0.10,0.78,0.46")),
		Map.entry("sky_tower_shiny", new DollDef("sky_tower_shiny", "bm:doll_sky_tower_shiny", "✦ Shiny Sky Tower Rayquaza Statue ✦","Obsidian-and-gold shiny Rayquaza atop Sky Tower!", 0xFFD95A, true,  "0.98,0.82,0.22")),
		Map.entry("cap_shield",      new DollDef("cap_shield",      "bm:doll_cap_shield",      "✦ Captain America's Shield ✦",       "3D stepped vibranium pixel shield! Click wall to mount or floor by wall to lean.", 0x58A6FF, false, "0.22,0.48,0.94")),
		Map.entry("luigi_8bit",      new DollDef("luigi_8bit",      "bm:doll_luigi_8bit",      "✦ 8-Bit Luigi Amiibo ✦",             "Classic tall 3D pixel Luigi on a green warp pipe!", 0x4CE86A, false, "0.18,0.78,0.28")),
		Map.entry("wario_8bit",      new DollDef("wario_8bit",      "bm:doll_wario_8bit",      "✦ 8-Bit Wario Amiibo ✦",             "Chunky yellow-and-purple 3D pixel Wario on a warp pipe!", 0xFFD93B, false, "0.95,0.82,0.16")),
		Map.entry("waluigi_8bit",    new DollDef("waluigi_8bit",    "bm:doll_waluigi_8bit",    "✦ 8-Bit Waluigi Amiibo ✦",           "Tall lanky purple-and-navy 3D pixel Waluigi — WAH!", 0xB86BFF, false, "0.52,0.22,0.82"))
	);

	static ItemStack makeDoll(boolean shiny) { return makeDoll(shiny ? "metagross_shiny" : "metagross"); }

	static ItemStack makeDoll(String id) {
		DollDef def = DOLLS.getOrDefault(id, DOLLS.get("metagross"));
		ItemStack it = new ItemStack(Items.PAPER);
		it.set(DataComponents.ITEM_MODEL, Identifier.parse(def.model));
		it.set(DataComponents.MAX_STACK_SIZE, 16);
		it.set(DataComponents.ITEM_NAME, Component.literal(def.label).withColor(def.color));
		it.set(DataComponents.LORE, new ItemLore(List.of(
			Component.literal(def.desc).withColor(0xA8B8C8),
			Component.literal("Right-click a block: set it down.").withColor(0x7DA8FF),
			Component.literal("Right-click it: it twirls!").withColor(0x7DA8FF),
			Component.literal("Sneak + punch: pick it up.").withColor(0x909090),
			Component.literal("Place in a follower's room for reactions!").withColor(0x8AE08A)
		)));
		CompoundTag cd = new CompoundTag();
		cd.putString("bmdoll", def.id);
		CustomData.set(DataComponents.CUSTOM_DATA, it, cd);
		return it;
	}

	private static String dollKind(ItemStack st) {
		if (st == null || st.isEmpty()) return null;
		CustomData cd = st.get(DataComponents.CUSTOM_DATA);
		if (cd != null) {
			String k = cd.copyTag().getStringOr("bmdoll", "");
			if (DOLLS.containsKey(k)) return k;
		}
		Identifier im = st.get(DataComponents.ITEM_MODEL);
		if (im != null && "bm".equals(im.getNamespace()) && im.getPath().startsWith("doll_")) {
			String k = im.getPath().substring(5);
			if (DOLLS.containsKey(k)) return k;
		}
		return null;
	}

	private static boolean isSilverIngot(ItemStack st) {
		if (st == null || st.isEmpty()) return false;
		if (st.is(Items.IRON_INGOT)) return true;
		String id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(st.getItem()).getPath().toLowerCase(Locale.ROOT);
		if (id.contains("silver")) return true;
		String nm = st.getHoverName().getString().toLowerCase(Locale.ROOT);
		if (nm.contains("silver")) return true;
		CustomData cd = st.get(DataComponents.CUSTOM_DATA);
		return cd != null && cd.copyTag().getStringOr("bm", "").toLowerCase(Locale.ROOT).contains("silver");
	}

	public static void init() {
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || p.isSpectator() || !(level instanceof ServerLevel lv)) return InteractionResult.PASS;
			ItemStack held = p.getMainHandItem();
			String kind = dollKind(held);
			if (kind == null) return InteractionResult.PASS;
			DollDef def = DOLLS.get(kind);
			net.minecraft.core.Direction face = hit.getDirection();
			Vec3 at = hit.getLocation().add(0, 0.02, 0);
			if ("cap_shield".equals(kind)) {
				if (face.getAxis().isHorizontal()) {
					// Wall-mount flush against clicked wall!
					Vec3 wp = Vec3.atCenterOf(hit.getBlockPos().relative(face)).add(-face.getStepX() * 0.42, 0, -face.getStepZ() * 0.42);
					spawnPlaced(lv, wp.add(0, -0.28, 0), face.toYRot(), kind, 0f);
				} else {
					// Check for nearby sturdy wall to lean the shield back (~14°)!
					net.minecraft.core.Direction leanDir = null;
					BlockPos bp = hit.getBlockPos().above();
					for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
						if (lv.getBlockState(bp.relative(d)).isFaceSturdy(lv, bp.relative(d), d.getOpposite())) { leanDir = d; break; }
					}
					if (leanDir != null) {
						Vec3 lp = new Vec3(bp.getX() + 0.5 + leanDir.getStepX() * 0.28, at.y, bp.getZ() + 0.5 + leanDir.getStepZ() * 0.28);
						spawnPlaced(lv, lp, leanDir.getOpposite().toYRot(), kind, -14f);
					} else {
						spawnPlaced(lv, at, p.getYRot() + 180f, kind, 0f);
					}
				}
			} else {
				spawnPlaced(lv, at, p.getYRot() + 180f, kind, 0f);
			}
			if (!p.getAbilities().instabuild) held.shrink(1);
			lv.playSound(null, BlockPos.containing(at), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.65f, def.shiny ? 1.55f : 1.25f);
			return InteractionResult.SUCCESS;
		});

		UseEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || !(level instanceof ServerLevel lv)) return InteractionResult.PASS;
			if (!(target instanceof Interaction inter) || !inter.entityTags().contains(BOX_TAG)) return InteractionResult.PASS;
			Display.ItemDisplay d = findDisplay(lv, inter);
			if (d == null) return InteractionResult.PASS;
			String kind = tagKind(d);
			DollDef def = DOLLS.getOrDefault(kind, DOLLS.get("metagross"));
			float yaw = d.getYRot();
			for (int i = 1; i <= 8; i++) {
				float ny = yaw + i * 45f;
				Duo.later(i * 2, () -> { if (!d.isRemoved()) d.setYRot(ny); });
			}
			Life.at(d, def.shiny
				? "particle minecraft:wax_on ~ ~0.28 ~ 0.22 0.16 0.22 0 7"
				: "particle minecraft:end_rod ~ ~0.28 ~ 0.18 0.14 0.18 0.01 4");
			lv.playSound(null, d.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.55f, def.shiny ? 1.7f : 1.35f);
			p.sendOverlayMessage(Component.literal(def.label.replace("✦ ", "").replace(" ✦", "") + " spins!").withColor(def.color));
			return InteractionResult.SUCCESS;
		});

		AttackEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
			if (level.isClientSide() || !(player instanceof ServerPlayer p) || !p.isShiftKeyDown() || !(level instanceof ServerLevel lv)) return InteractionResult.PASS;
			if (!(target instanceof Interaction inter) || !inter.entityTags().contains(BOX_TAG)) return InteractionResult.PASS;
			Display.ItemDisplay d = findDisplay(lv, inter);
			String kind = d != null ? tagKind(d) : "metagross";
			DollDef def = DOLLS.getOrDefault(kind, DOLLS.get("metagross"));
			if (d != null) d.discard();
			inter.discard();
			Decor.give(p, makeDoll(kind));
			lv.playSound(null, p.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.6f, 1.3f);
			p.sendOverlayMessage(Component.literal("Picked up " + def.label.replace("✦ ", "").replace(" ✦", "") + ".").withColor(def.color));
			return InteractionResult.SUCCESS;
		});
	}

	private static String tagKind(Display.ItemDisplay d) {
		for (String t : d.entityTags()) if (t.startsWith("bm.mgk:")) return t.substring(7);
		return d.entityTags().contains("bm.mg_shiny") ? "metagross_shiny" : "metagross";
	}

	private static Display.ItemDisplay findDisplay(ServerLevel lv, Interaction inter) {
		for (Display.ItemDisplay d : lv.getEntitiesOfClass(Display.ItemDisplay.class, inter.getBoundingBox().inflate(0.5), e -> e.entityTags().contains(DISPLAY_TAG))) {
			return d;
		}
		return null;
	}

	private static void spawnPlaced(ServerLevel lv, Vec3 at, float yaw, String kind, float tiltDeg) {
		DollDef def = DOLLS.getOrDefault(kind, DOLLS.get("metagross"));
		float sc = kind.startsWith("sky_tower") ? 1.15f : ("cap_shield".equals(kind) ? 0.90f : 0.82f);
		double lift = "cap_shield".equals(kind) ? 0.36 : (kind.startsWith("sky_tower") ? 0.42 : 0.295);
		Display.ItemDisplay d = Props.spawn(lv, at.add(0, lift, 0),
			"item_display:\"fixed\",transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[" + sc + "f," + sc + "f," + sc + "f]}");
		if (d == null) return;
		d.removeTag("bm.lifeprop");
		d.addTag(DISPLAY_TAG);
		d.addTag("bm.mgk:" + def.id);
		if (def.shiny) d.addTag("bm.mg_shiny");
		d.setYRot(yaw);
		d.getSlot(0).set(makeDoll(def.id));
		Seat.turn(d, tiltDeg != 0f ? new Quaternionf().rotateX((float) Math.toRadians(tiltDeg)) : new Quaternionf(), sc, 0);

		Interaction box = EntityTypes.INTERACTION.create(lv, EntitySpawnReason.TRIGGERED);
		if (box != null) {
			box.addTag(BOX_TAG);
			box.setPos(at.x, at.y, at.z);
			box.setWidth(0.58f);
			box.setHeight(0.52f);
			lv.addFreshEntity(box);
		}
	}

	static void stopping() { SEEN_DAY.clear(); }

	static void tick() {
		if (Life.now % 10 != 7) return;
		for (Life.S st : Life.STATES.values()) {
			TamableAnimal g = st.f;
			if (g == null || g.isRemoved() || !g.isAlive() || st.lying != 0 || !st.r.key.equals("gem") || !(g.level() instanceof ServerLevel lv)) continue;
			checkForge(lv, g);
		}
		if (Life.now % 160 != 7) return;
		for (Rooms.Live l : Rooms.LIVE.values()) {
			if (l.host == null || l.scan == null || !l.host.isAlive() || !(l.host.level() instanceof ServerLevel lv)) continue;
			if (l.r.key.equals("gem") || l.r.key.equals("chaos") || (Life.STATES.get(l.host) instanceof Life.S st && (st.r.animal() || st.lying != 0))) continue;
			checkRoomAdmire(lv, l);
		}
	}

	private static ItemEntity findItem(List<ItemEntity> items, java.util.function.Predicate<ItemStack> pred, ItemEntity skip) {
		for (ItemEntity ie : items) if (ie != skip && pred.test(ie.getItem())) return ie;
		return null;
	}

	private static void checkForge(ServerLevel lv, TamableAnimal gem) {
		List<ItemEntity> items = lv.getEntitiesOfClass(ItemEntity.class, gem.getBoundingBox().inflate(5.2), e -> e.isAlive() && !e.getItem().isEmpty() && e.onGround());
		if (items.size() < 2) return;

		String result = null;
		ItemEntity a = null, b = null, c = null;

		// 3-ingredient recipe: Captain America's Shield (Lapis + Iron Ingot + Redstone)
		ItemEntity lap = findItem(items, s -> s.is(Items.LAPIS_LAZULI), null);
		ItemEntity irn = lap != null ? findItem(items, s -> s.is(Items.IRON_INGOT), lap) : null;
		ItemEntity rds = irn != null ? findItem(items, s -> s.is(Items.REDSTONE), irn) : null;
		if (lap != null && irn != null && rds != null && rds != lap
			&& lap.position().distanceToSqr(irn.position()) <= 3.2 * 3.2
			&& irn.position().distanceToSqr(rds.position()) <= 3.2 * 3.2) {
			result = "cap_shield"; a = lap; b = irn; c = rds;
		}

		// 2-ingredient recipes (specific upgrades first!)
		Object[][] recipes = {
			{ "sky_tower_shiny", (java.util.function.Predicate<ItemStack>) s -> "rayquaza_shiny".equals(dollKind(s)), (java.util.function.Predicate<ItemStack>) s -> s.is(Items.ANCIENT_DEBRIS) },
			{ "sky_tower",       (java.util.function.Predicate<ItemStack>) s -> "rayquaza".equals(dollKind(s)),       (java.util.function.Predicate<ItemStack>) s -> s.is(Items.ANCIENT_DEBRIS) },
			{ "charizard_shiny", (java.util.function.Predicate<ItemStack>) s -> s.is(Items.BLAZE_POWDER), (java.util.function.Predicate<ItemStack>) s -> s.is(Items.COAL) },
			{ "charizard",       (java.util.function.Predicate<ItemStack>) s -> s.is(Items.BLAZE_POWDER), (java.util.function.Predicate<ItemStack>) s -> s.is(Items.COPPER_INGOT) },
			{ "rayquaza_shiny",  (java.util.function.Predicate<ItemStack>) s -> s.is(Items.GOLD_INGOT),   (java.util.function.Predicate<ItemStack>) s -> s.is(Items.OBSIDIAN) },
			{ "rayquaza",        (java.util.function.Predicate<ItemStack>) s -> s.is(Items.EMERALD),      (java.util.function.Predicate<ItemStack>) s -> s.is(Items.PHANTOM_MEMBRANE) },
			{ "mario_classic",   (java.util.function.Predicate<ItemStack>) s -> s.is(Items.RED_MUSHROOM), (java.util.function.Predicate<ItemStack>) s -> s.is(Items.BRICK) },
			{ "mario_modern",    (java.util.function.Predicate<ItemStack>) s -> s.is(Items.RED_MUSHROOM), (java.util.function.Predicate<ItemStack>) s -> s.is(Items.LAPIS_LAZULI) },
			{ "luigi_8bit",      (java.util.function.Predicate<ItemStack>) s -> s.is(Items.EMERALD),      (java.util.function.Predicate<ItemStack>) s -> s.is(Items.SLIME_BALL) },
			{ "wario_8bit",      (java.util.function.Predicate<ItemStack>) s -> s.is(Items.GOLD_INGOT),   (java.util.function.Predicate<ItemStack>) s -> s.is(Items.AMETHYST_SHARD) },
			{ "waluigi_8bit",    (java.util.function.Predicate<ItemStack>) s -> s.is(Items.ENDER_PEARL),  (java.util.function.Predicate<ItemStack>) s -> s.is(Items.IRON_NUGGET) },
			{ "link_8bit",       (java.util.function.Predicate<ItemStack>) s -> s.is(Items.EMERALD),      (java.util.function.Predicate<ItemStack>) s -> s.is(Items.WOODEN_SWORD) },
			{ "metagross_shiny", (java.util.function.Predicate<ItemStack>) s -> s.is(Items.GOLD_INGOT),   (java.util.function.Predicate<ItemStack>) s -> isSilverIngot(s) && !s.is(Items.IRON_INGOT) },
			{ "metagross",       (java.util.function.Predicate<ItemStack>) s -> s.is(Items.IRON_INGOT),   (java.util.function.Predicate<ItemStack>) s -> s.is(Items.LAPIS_LAZULI) },
			{ "metagross_shiny", (java.util.function.Predicate<ItemStack>) s -> s.is(Items.GOLD_INGOT),   (java.util.function.Predicate<ItemStack>) s -> s.is(Items.IRON_INGOT) },
		};
		if (result == null) for (Object[] r : recipes) {
			@SuppressWarnings("unchecked") var pa = (java.util.function.Predicate<ItemStack>) r[1];
			@SuppressWarnings("unchecked") var pb = (java.util.function.Predicate<ItemStack>) r[2];
			ItemEntity ea = findItem(items, pa, null);
			ItemEntity eb = ea != null ? findItem(items, pb, ea) : null;
			if (ea != null && eb != null && ea.position().distanceToSqr(eb.position()) <= 3.2 * 3.2) {
				result = (String) r[0]; a = ea; b = eb; break;
			}
		}
		if (result == null || a == null || b == null) return;

		DollDef def = DOLLS.get(result);
		Vec3 mid = a.position().add(b.position()).scale(0.5).add(0, 0.3, 0);
		consumeOne(a);
		consumeOne(b);
		if (c != null) consumeOne(c);

		// Extra pizzazz! Multi-stage sparkling spiral + escalating chime chord + delayed burst pop!
		float yaw = Care.toward(gem.position(), mid);
		gem.setYRot(yaw); gem.setYBodyRot(yaw); gem.setYHeadRot(yaw);
		if (Life.STATES.get(gem) instanceof Life.S st) {
			Life.face(gem, st.r, "happy", 100);
			Life.gesture(gem, "hop", 32, -1);
		}
		for (int step = 0; step < 3; step++) {
			final int s = step;
			final double yOff = s * 0.22;
			final float pitch = (def.shiny ? 1.15f : 0.95f) + s * 0.24f;
			Duo.later(step * 4, () -> {
				double rad = 0.55 - s * 0.12;
				for (int i = 0; i < 8; i++) {
					double ang = i * (Math.PI / 4.0) + s * 0.4;
					double px = mid.x + Math.cos(ang) * rad;
					double pz = mid.z + Math.sin(ang) * rad;
					Life.at(gem, String.format(Locale.ROOT, "particle minecraft:dust{color:[%s],scale:1.15} %.2f %.2f %.2f 0 0.04 0 0 2", def.dustRgb, px, mid.y + yOff, pz));
				}
				Life.at(gem, String.format(Locale.ROOT, "particle minecraft:end_rod %.2f %.2f %.2f 0.18 0.18 0.18 0.03 6", mid.x, mid.y + yOff, mid.z));
				lv.playSound(null, BlockPos.containing(mid), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.75f, pitch);
			});
		}
		Duo.later(14, () -> {
			Life.at(gem, String.format(Locale.ROOT, "particle minecraft:%s %.2f %.2f %.2f 0.35 0.3 0.35 0.06 24", def.shiny ? "wax_on" : "totem_of_undying", mid.x, mid.y + 0.5, mid.z));
			Life.at(gem, String.format(Locale.ROOT, "particle minecraft:flash %.2f %.2f %.2f 0 0 0 0 1", mid.x, mid.y + 0.45, mid.z));
			lv.playSound(null, BlockPos.containing(mid), SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 0.55f, def.shiny ? 1.55f : 1.3f);
			lv.playSound(null, BlockPos.containing(mid), SoundEvents.ANVIL_USE, SoundSource.NEUTRAL, 0.3f, 1.8f);
			ItemEntity drop = new ItemEntity(lv, mid.x, mid.y + 0.5, mid.z, makeDoll(def.id));
			drop.setDeltaMovement(0, 0.28, 0);
			drop.setPickUpDelay(10);
			lv.addFreshEntity(drop);
			if (lv.getNearestPlayer(gem, 16) instanceof ServerPlayer sp) {
				sp.sendOverlayMessage(Component.literal("✦ The Gem of Creativity forged " + def.label.replace("✦ ", "").replace(" ✦", "") + "! ✦").withColor(def.color));
			}
		});
	}

	private static void consumeOne(ItemEntity ie) {
		ItemStack st = ie.getItem();
		st.shrink(1);
		if (st.isEmpty()) ie.discard();
		else ie.setItem(st);
	}

	private static void checkRoomAdmire(ServerLevel lv, Rooms.Live l) {
		long today = Ties.today();
		String sk = l.r.owner + "|" + l.r.key;
		if (SEEN_DAY.getOrDefault(sk, -1L) == today) return;

		String found = null;
		Vec3 at = null;
		for (Display.ItemDisplay d : lv.getEntitiesOfClass(Display.ItemDisplay.class, l.host.getBoundingBox().inflate(10), e -> e.entityTags().contains(DISPLAY_TAG))) {
			if (l.scan.cells.contains(d.blockPosition()) || l.scan.cells.contains(d.blockPosition().below())) {
				found = tagKind(d); at = d.position(); break;
			}
		}
		if (found == null) {
			for (ItemFrame fr : lv.getEntitiesOfClass(ItemFrame.class, l.host.getBoundingBox().inflate(10))) {
				String k = dollKind(fr.getItem());
				if (k != null && (l.scan.cells.contains(fr.blockPosition()) || l.scan.cells.contains(fr.blockPosition().below()))) {
					found = k; at = fr.position(); break;
				}
			}
		}
		if (found == null) {
			for (BlockPos b : l.scan.boxes) {
				if (lv.getBlockEntity(b) instanceof ShelfBlockEntity s) {
					for (int i = 0; i < 3; i++) {
						String k = dollKind(s.getItem(i));
						if (k != null) { found = k; at = Vec3.atCenterOf(b); break; }
					}
					if (found != null) break;
				}
			}
		}
		if (found == null || at == null) return;
		ServerPlayer near = lv.getNearestPlayer(l.host, 14) instanceof ServerPlayer sp ? sp : null;
		if (near == null || !Chatter.quiet(near)) return;

		DollDef def = DOLLS.getOrDefault(found, DOLLS.get("metagross"));
		SEEN_DAY.put(sk, today);
		float yaw = Care.toward(l.host.position(), at);
		l.host.setYRot(yaw); l.host.setYHeadRot(yaw);
		if (Life.STATES.get(l.host) instanceof Life.S st) {
			boolean fav = isFavorite(l.r.key, found);
			Life.face(l.host, st.r, "happy", fav ? 130 : 100);
			Life.gesture(l.host, fav ? "cheer" : "tilt", 36, -1);
			Hearts.feel(st, fav ? 4 : 2);
		}
		Life.particles(l.host, def.shiny || isFavorite(l.r.key, found) ? "minecraft:wax_on" : "minecraft:happy_villager", isFavorite(l.r.key, found) ? 7 : 4);
		Words.say(near, l.host, admireLine(l.r.key, found, def.shiny), Chatter.Kind.REACT, "happy", "tilt");
	}

	private static boolean isFavorite(String key, String doll) {
		return ("leo".equals(key) && "cap_shield".equals(doll))
			|| ("emma".equals(key) && !doll.equals("cap_shield"))
			|| ("celi".equals(key) && doll.contains("rayquaza") || "celi".equals(key) && doll.startsWith("sky_tower"))
			|| ("ava".equals(key) && (doll.startsWith("sky_tower") || "link_8bit".equals(doll)));
	}

	private static String admireLine(String key, String doll, boolean shiny) {
		String shortName = switch (doll) {
			case "cap_shield" -> "Captain's shield";
			case "sky_tower" -> "Sky Tower statue"; case "sky_tower_shiny" -> "shiny Sky Tower statue";
			case "charizard" -> "Charizard"; case "charizard_shiny" -> "shiny Charizard";
			case "rayquaza" -> "Rayquaza"; case "rayquaza_shiny" -> "shiny Rayquaza";
			case "mario_classic" -> "classic 8-bit Mario"; case "mario_modern" -> "modern 8-bit Mario";
			case "luigi_8bit" -> "8-bit Luigi"; case "wario_8bit" -> "8-bit Wario"; case "waluigi_8bit" -> "8-bit Waluigi";
			case "link_8bit" -> "8-bit Link";
			case "metagross_shiny" -> "shiny Metagross"; default -> "Metagross";
		};
		if ("leo".equals(key)) return "cap_shield".equals(doll) ? "Captain's shield. Well forged." : "Nice " + shortName + ". Clean build.";
		if ("emma".equals(key)) return "cap_shield".equals(doll) ? "Whoa, look at that shiny vibranium shield on the wall!" : shiny ? "WHOA—a SHINY " + shortName + "?! I LOVE IT SO MUCH!" : "Eee! That tiny " + shortName + " is the cutest thing ever!";
		if ("celi".equals(key)) return doll.startsWith("sky_tower") ? "Okay, that " + shortName + " is straight-up legendary." : shiny ? "Okay, that " + shortName + " goes ridiculously hard." : "Heh. Solid " + shortName + " piece. I dig it.";
		if ("ava".equals(key)) return doll.startsWith("sky_tower") ? "The Sky Tower rising through the clouds! Truly breathtaking!" : "What charming craftsmanship on that " + shortName + "!";
		if ("demo".equals(key)) return "Proper handiwork on that " + shortName + ".";
		if ("cecil".equals(key)) return "Yo, the " + shortName + "?! Absolute trophy piece!";
		return "Love the little " + shortName + " piece!";
	}
}
