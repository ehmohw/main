package net.blackmarket.companion.life;

import net.blackmarket.companion.mixin.ItemDisplayAccess;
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
import net.minecraft.world.entity.Entity;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * 4.2g: Metagross Nanoblock Doll & Shiny Metagross Nanoblock Doll!
 * - Ground-forged when dropped near The Gem of Creativity:
 *     Iron Ingot + Lapis Lazuli        -> Metagross Nanoblock Doll
 *     Gold Ingot + Iron/Silver Ingot   -> Shiny Metagross Nanoblock Doll
 * - Placeable on any block top (right-click to twirl, sneak+punch to pick back up),
 *   or displayed in item frames / shelves.
 * - Followers living in a room with the doll recognize and admire it daily!
 */
public final class MetagrossForge {
	private MetagrossForge() {}

	static final String DISPLAY_TAG = "bm.metagross";
	static final String BOX_TAG = "bm.mgbox";
	private static final Map<String, Long> SEEN_DAY = new HashMap<>();

	static ItemStack makeDoll(boolean shiny) {
		ItemStack it = new ItemStack(Items.PAPER);
		String model = shiny ? "bm:doll_metagross_shiny" : "bm:doll_metagross";
		it.set(DataComponents.ITEM_MODEL, Identifier.parse(model));
		it.set(DataComponents.MAX_STACK_SIZE, 16);
		it.set(DataComponents.ITEM_NAME, Component.literal(shiny ? "✦ Shiny Metagross Nanoblock Doll ✦" : "✦ Metagross Nanoblock Doll ✦")
			.withColor(shiny ? 0xFFE070 : 0x38BDF8));
		it.set(DataComponents.LORE, new ItemLore(List.of(
			Component.literal(shiny ? "A gleaming silver-and-gold nanoblock sculpture crafted by the Gem." : "A tiny blue-and-steel nanoblock sculpture crafted by the Gem.").withColor(0xA8B8C8),
			Component.literal("Right-click a block: set it down.").withColor(0x7DA8FF),
			Component.literal("Right-click it: it twirls!").withColor(0x7DA8FF),
			Component.literal("Sneak + punch: pick it up.").withColor(0x909090),
			Component.literal("Place in a follower's room for reactions!").withColor(0x8AE08A)
		)));
		CompoundTag cd = new CompoundTag();
		cd.putString("bmdoll", shiny ? "metagross_shiny" : "metagross");
		CustomData.set(DataComponents.CUSTOM_DATA, it, cd);
		return it;
	}

	private static String dollKind(ItemStack st) {
		if (st == null || st.isEmpty()) return null;
		CustomData cd = st.get(DataComponents.CUSTOM_DATA);
		if (cd != null) {
			String k = cd.copyTag().getStringOr("bmdoll", "");
			if ("metagross".equals(k) || "metagross_shiny".equals(k)) return k;
		}
		Identifier im = st.get(DataComponents.ITEM_MODEL);
		if (im != null && "bm".equals(im.getNamespace())) {
			if ("doll_metagross".equals(im.getPath())) return "metagross";
			if ("doll_metagross_shiny".equals(im.getPath())) return "metagross_shiny";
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
		if (cd != null && cd.copyTag().getStringOr("bm", "").toLowerCase(Locale.ROOT).contains("silver")) return true;
		return false;
	}

	public static void init() {
		// Place doll on right-click block
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || p.isSpectator() || !(level instanceof ServerLevel lv)) return InteractionResult.PASS;
			ItemStack held = p.getMainHandItem();
			String kind = dollKind(held);
			if (kind == null) return InteractionResult.PASS;
			boolean shiny = "metagross_shiny".equals(kind);
			Vec3 at = hit.getLocation().add(0, 0.02, 0);
			spawnPlaced(lv, at, p.getYRot() + 180f, shiny);
			if (!p.getAbilities().instabuild) held.shrink(1);
			lv.playSound(null, BlockPos.containing(at), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.65f, shiny ? 1.55f : 1.25f);
			return InteractionResult.SUCCESS;
		});

		// Right-click placed doll to twirl it
		UseEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || !(level instanceof ServerLevel lv)) return InteractionResult.PASS;
			if (!(target instanceof Interaction inter) || !inter.entityTags().contains(BOX_TAG)) return InteractionResult.PASS;
			Display.ItemDisplay d = findDisplay(lv, inter);
			if (d == null) return InteractionResult.PASS;
			boolean shiny = d.entityTags().contains("bm.mg_shiny");
			float yaw = d.getYRot();
			for (int i = 1; i <= 8; i++) {
				float ny = yaw + i * 45f;
				Duo.later(i * 2, () -> { if (!d.isRemoved()) d.setYRot(ny); });
			}
			Life.at(d, shiny
				? "particle minecraft:wax_on ~ ~0.28 ~ 0.2 0.16 0.2 0 6"
				: "particle minecraft:end_rod ~ ~0.28 ~ 0.18 0.14 0.18 0.01 4");
			lv.playSound(null, d.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.55f, shiny ? 1.7f : 1.35f);
			p.sendOverlayMessage(Component.literal(shiny ? "✨ Shiny Metagross spins happily!" : "Metagross spins!").withColor(shiny ? 0xFFE070 : 0x7DF9FF));
			return InteractionResult.SUCCESS;
		});

		// Sneak + punch placed doll to pick it back up
		AttackEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
			if (level.isClientSide() || !(player instanceof ServerPlayer p) || !p.isShiftKeyDown() || !(level instanceof ServerLevel lv)) return InteractionResult.PASS;
			if (!(target instanceof Interaction inter) || !inter.entityTags().contains(BOX_TAG)) return InteractionResult.PASS;
			Display.ItemDisplay d = findDisplay(lv, inter);
			boolean shiny = d != null && d.entityTags().contains("bm.mg_shiny");
			if (d != null) d.discard();
			inter.discard();
			Decor.give(p, makeDoll(shiny));
			lv.playSound(null, p.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.6f, 1.3f);
			p.sendOverlayMessage(Component.literal(shiny ? "Picked up Shiny Metagross Nanoblock Doll." : "Picked up Metagross Nanoblock Doll.").withColor(shiny ? 0xFFE070 : 0x7DF9FF));
			return InteractionResult.SUCCESS;
		});
	}

	private static Display.ItemDisplay findDisplay(ServerLevel lv, Interaction inter) {
		for (Display.ItemDisplay d : lv.getEntitiesOfClass(Display.ItemDisplay.class, inter.getBoundingBox().inflate(0.5), e -> e.entityTags().contains(DISPLAY_TAG))) {
			return d;
		}
		return null;
	}

	private static void spawnPlaced(ServerLevel lv, Vec3 at, float yaw, boolean shiny) {
		Display.ItemDisplay d = Props.spawn(lv, at.add(0, 0.295, 0),
			"item_display:\"fixed\",transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[0.82f,0.82f,0.82f]}");
		if (d == null) return;
		d.removeTag("bm.lifeprop");
		d.addTag(DISPLAY_TAG);
		if (shiny) d.addTag("bm.mg_shiny");
		d.setYRot(yaw);
		d.getSlot(0).set(makeDoll(shiny));
		Seat.turn(d, new Quaternionf(), 0.82f, 0);

		Interaction box = EntityTypes.INTERACTION.create(lv, EntitySpawnReason.TRIGGERED);
		if (box != null) {
			box.addTag(BOX_TAG);
			box.setPos(at.x, at.y, at.z);
			box.setWidth(0.58f);
			box.setHeight(0.46f);
			lv.addFreshEntity(box);
		}
	}

	static void stopping() { SEEN_DAY.clear(); }

	static void tick() {
		if (Life.now % 10 != 7) return;
		// 1. Ground-forging near any active Gem of Creativity (field OR at home!)
		for (Life.S st : Life.STATES.values()) {
			TamableAnimal g = st.f;
			if (g == null || g.isRemoved() || !g.isAlive() || st.lying != 0 || !st.r.key.equals("gem") || !(g.level() instanceof ServerLevel lv)) continue;
			checkForge(lv, g);
		}
		// 2. Follower room admiration check (once every ~8 seconds)
		if (Life.now % 160 != 7) return;
		for (Rooms.Live l : Rooms.LIVE.values()) {
			if (l.host == null || l.scan == null || !l.host.isAlive() || !(l.host.level() instanceof ServerLevel lv)) continue;
			if (l.r.key.equals("gem") || l.r.key.equals("chaos") || (Life.STATES.get(l.host) instanceof Life.S st && (st.r.animal() || st.lying != 0))) continue;
			checkRoomAdmire(lv, l);
		}
	}

	private static void checkForge(ServerLevel lv, TamableAnimal gem) {
		List<ItemEntity> items = lv.getEntitiesOfClass(ItemEntity.class, gem.getBoundingBox().inflate(5.2), e -> e.isAlive() && !e.getItem().isEmpty() && e.onGround());
		if (items.size() < 2) return;
		ItemEntity iron = null, lapis = null, gold = null, silver = null;
		for (ItemEntity ie : items) {
			ItemStack st = ie.getItem();
			if (st.is(Items.GOLD_INGOT) && gold == null) gold = ie;
			else if (st.is(Items.LAPIS_LAZULI) && lapis == null) lapis = ie;
			else if (st.is(Items.IRON_INGOT) && iron == null) iron = ie;
			else if (isSilverIngot(st) && !st.is(Items.IRON_INGOT) && silver == null) silver = ie;
		}
		// Check Shiny first when gold + named/modded silver OR gold + iron (without lapis)
		boolean forgeShiny = false;
		ItemEntity a = null, b = null;
		if (gold != null && silver != null) {
			forgeShiny = true; a = gold; b = silver;
		} else if (iron != null && lapis != null) {
			forgeShiny = false; a = iron; b = lapis;
		} else if (gold != null && iron != null) {
			forgeShiny = true; a = gold; b = iron;
		}
		if (a == null || b == null) return;
		if (a.position().distanceToSqr(b.position()) > 3.2 * 3.2) return;

		Vec3 mid = a.position().add(b.position()).scale(0.5).add(0, 0.25, 0);
		consumeOne(a);
		consumeOne(b);

		// Creative forging animation & FX!
		float yaw = Care.toward(gem.position(), mid);
		gem.setYRot(yaw); gem.setYBodyRot(yaw); gem.setYHeadRot(yaw);
		if (Life.STATES.get(gem) instanceof Life.S st) {
			Life.gesture(gem, "scribble", 42, -1);
			Life.face(gem, st.r, "happy", 80);
		}
		final boolean isShiny = forgeShiny;
		Life.at(gem, String.format(Locale.ROOT, "particle minecraft:end_rod %.2f %.2f %.2f 0.22 0.25 0.22 0.04 18", mid.x, mid.y, mid.z));
		Life.at(gem, String.format(Locale.ROOT, "particle minecraft:dust{color:[%s],scale:1.0} %.2f %.2f %.2f 0.3 0.25 0.3 0 24",
			isShiny ? "0.95,0.82,0.22" : "0.15,0.68,0.95", mid.x, mid.y, mid.z));
		lv.playSound(null, BlockPos.containing(mid), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.9f, isShiny ? 1.55f : 1.25f);
		lv.playSound(null, BlockPos.containing(mid), SoundEvents.ANVIL_USE, SoundSource.NEUTRAL, 0.35f, 1.75f);

		ItemEntity drop = new ItemEntity(lv, mid.x, mid.y + 0.15, mid.z, makeDoll(isShiny));
		drop.setDeltaMovement(0, 0.22, 0);
		drop.setPickUpDelay(10);
		lv.addFreshEntity(drop);

		if (lv.getNearestPlayer(gem, 14) instanceof ServerPlayer sp) {
			sp.sendOverlayMessage(Component.literal(isShiny
				? "✦ The Gem of Creativity forged a Shiny Metagross Nanoblock Doll! ✦"
				: "✦ The Gem of Creativity forged a Metagross Nanoblock Doll! ✦")
				.withColor(isShiny ? 0xFFE070 : 0x7DF9FF));
		}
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

		boolean found = false, shiny = false;
		Vec3 at = null;
		// 1. Placed 3D Metagross doll inside room
		for (Display.ItemDisplay d : lv.getEntitiesOfClass(Display.ItemDisplay.class, l.host.getBoundingBox().inflate(10), e -> e.entityTags().contains(DISPLAY_TAG))) {
			if (l.scan.cells.contains(d.blockPosition()) || l.scan.cells.contains(d.blockPosition().below())) {
				found = true; shiny = d.entityTags().contains("bm.mg_shiny"); at = d.position(); break;
			}
		}
		// 2. Item frame inside room
		if (!found) {
			for (ItemFrame fr : lv.getEntitiesOfClass(ItemFrame.class, l.host.getBoundingBox().inflate(10))) {
				String k = dollKind(fr.getItem());
				if (k != null && (l.scan.cells.contains(fr.blockPosition()) || l.scan.cells.contains(fr.blockPosition().below()))) {
					found = true; shiny = "metagross_shiny".equals(k); at = fr.position(); break;
				}
			}
		}
		// 3. Shelf inside room
		if (!found) {
			for (BlockPos b : l.scan.boxes) {
				if (lv.getBlockEntity(b) instanceof ShelfBlockEntity s) {
					for (int i = 0; i < 3; i++) {
						String k = dollKind(s.getItem(i));
						if (k != null) { found = true; shiny = "metagross_shiny".equals(k); at = Vec3.atCenterOf(b); break; }
					}
					if (found) break;
				}
			}
		}
		if (!found || at == null) return;
		ServerPlayer near = lv.getNearestPlayer(l.host, 14) instanceof ServerPlayer sp ? sp : null;
		if (near == null || !Chatter.quiet(near)) return;

		SEEN_DAY.put(sk, today);
		float yaw = Care.toward(l.host.position(), at);
		l.host.setYRot(yaw); l.host.setYHeadRot(yaw);
		if (Life.STATES.get(l.host) instanceof Life.S st) {
			Life.face(l.host, st.r, "happy", 100);
			Life.gesture(l.host, "tilt", 36, -1);
			Hearts.feel(st, 2);
		}
		Life.particles(l.host, shiny ? "minecraft:wax_on" : "minecraft:happy_villager", 4);
		Words.say(near, l.host, admireLine(l.r.key, shiny), Chatter.Kind.REACT, "happy", "tilt");
	}

	private static String admireLine(String key, boolean shiny) {
		if ("leo".equals(key)) return shiny ? "Shiny Metagross. Clean build." : "Metagross doll. Solid.";
		if ("emma".equals(key)) return shiny ? "NO WAY—a SHINY Metagross nanoblock?! Look at that gold X!" : "Aww, look at the tiny nanoblock Metagross! So crisp!";
		if ("celi".equals(key)) return shiny ? "Okay, silver-and-gold Metagross goes ridiculously hard." : "Heh. Four chunky legs and an X. I dig it.";
		if ("ava".equals(key)) return shiny ? "A gilded shiny Metagross figurine! Truly museum-worthy." : "What charming little brickwork on that Metagross!";
		if ("demo".equals(key)) return shiny ? "Gold and silver. Proper craftsmanship on that Metagross." : "Steel and blue. Sturdy little thing.";
		if ("cecil".equals(key)) return shiny ? "Yo, the shiny Metagross?! The Gem snapped on that one!" : "A Metagross nanoblock! Nice shelf piece.";
		if ("dennis".equals(key)) return shiny ? "Look at them gold rivets on that shiny Metagross!" : "Tiny bricks? Solid engineering right there.";
		if ("capshun".equals(key)) return shiny ? "*Admires the gleaming shiny Metagross figurine.*" : "*Pokes a tiny nanoblock stud on the Metagross.*";
		return shiny ? "Ooh, a shiny Metagross nanoblock doll! It's so shiny!" : "Love the little Metagross nanoblock doll!";
	}
}
