package net.blackmarket.companion.life;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;

/**
 * 3.7q: DECORATIONS OF YOUR OWN. The owner: "shift + left click lets you pick it up and keep it. the follower will place a new one down. this is how you can collect the items to decorate with yourself."
 * Each is a piece of paper that looks like the thing (worth nothing, and nothing new to the game). Right-click the ground with it (a string of lights: a wall) and it's there, for good: a display and a box to punch, both the game's own, kept with the world. Punch it, and it's back in your pocket.
 */
final class Decor {
	private Decor() {}

	static final String PUT = "bm.hput";
	/** what it looks like, what it's called, how big it is, how high its box is */
	private record Piece(String look, String name, float size, float high) {}
	private static final Map<String, Piece> ALL = Map.of("xmas", new Piece("bm:home_tree", "Christmas Tree", 1.42f, 1.4f), "halloween", new Piece("minecraft:jack_o_lantern", "Porch Jack-o'-Lantern", 0.7f, 0.7f), "easter", new Piece("bm:home_basket", "Easter Basket", 0.64f, 0.5f),
		"lights_xmas", new Piece("bm:home_lights_xmas_1", "Christmas Lights", 1, 0.3f), "lights_halloween", new Piece("bm:home_lights_halloween_1", "Halloween Lights", 1, 0.3f), "lights_easter", new Piece("bm:home_lights_easter_1", "Easter Lights", 1, 0.3f));

	static ItemStack item(String kind, int n) {
		Piece x = ALL.get(kind); ItemStack it = Props.stack("bm:home_tree");
		it.set(DataComponents.ITEM_MODEL, net.minecraft.resources.Identifier.parse(x.look)); it.setCount(n);
		it.set(DataComponents.ITEM_NAME, Component.literal(x.name));
		it.set(DataComponents.LORE, new ItemLore(List.of(Component.literal(kind.startsWith("lights") ? "Right-click a wall to hang it. Punch it to take it back." : "Right-click the ground to set it down. Punch it to take it back.").withStyle(s -> s.withColor(0xAAAAAA).withItalic(false)))));
		CompoundTag t = new CompoundTag(); t.putString("bmdecor", kind); CustomData.set(DataComponents.CUSTOM_DATA, it, t);
		return it;
	}
	private static String kind(ItemStack it) { CustomData c = it.isEmpty() ? null : it.get(DataComponents.CUSTOM_DATA); String k = c == null ? "" : c.copyTag().getStringOr("bmdecor", ""); return ALL.containsKey(k) ? k : null; }
	static void give(ServerPlayer p, ItemStack it) {
		if (!p.getInventory().add(it)) Life.give(p, it);
		Life.at(p, "playsound minecraft:entity.item.pickup neutral @s ~ ~ ~ 0.5 1.2");
	}

	static void init() {
		net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (level.isClientSide() || !(player instanceof ServerPlayer p) || p.isSpectator() || !(level instanceof ServerLevel lv)) return InteractionResult.PASS;
			ItemStack it = p.getItemInHand(hand); String k = kind(it);
			if (k == null || !p.isSecondaryUseActive() && lv.getBlockState(hit.getBlockPos()).getMenuProvider(lv, hit.getBlockPos()) != null) return InteractionResult.PASS;
			if (!p.mayBuild() || !lv.mayInteract(p, hit.getBlockPos())) return InteractionResult.PASS;
			String no = put(lv, p, k, it, hit.getBlockPos(), hit.getDirection());
			if (no != null) { p.sendOverlayMessage(Component.literal(no).withColor(0xC8B090)); return InteractionResult.FAIL; }
			if (!p.isCreative()) it.shrink(1);
			return InteractionResult.SUCCESS;
		});
		net.fabricmc.fabric.api.event.player.AttackEntityCallback.EVENT.register((player, level, hand, e, hit) -> {
			if (level.isClientSide() || !(player instanceof ServerPlayer p) || p.isSpectator() || !(e instanceof Interaction) || !e.entityTags().contains(PUT) || !(level instanceof ServerLevel lv) || !p.mayBuild() || !lv.mayInteract(p, e.blockPosition())) return InteractionResult.PASS;
			String id = e.getStringUUID();
			for (Display.ItemDisplay d : lv.getEntitiesOfClass(Display.ItemDisplay.class, e.getBoundingBox().inflate(1.5), d -> d.entityTags().contains(PUT) && d.entityTags().contains("bm.hput_" + id))) { ItemStack it = d.getSlot(0).get().copyWithCount(1); d.discard(); if (!p.isCreative() || !p.getInventory().contains(it)) give(p, it); }
			e.discard();
			return InteractionResult.SUCCESS;
		});
	}

	/** null: it's there. Else why it isn't */
	private static String put(ServerLevel lv, ServerPlayer p, String kind, ItemStack it, BlockPos on, Direction side) {
		boolean lights = kind.startsWith("lights"); Piece x = ALL.get(kind); Vec3 at, box; float yaw; BlockPos b;
		if (lights) {
			b = on.relative(side);
			if (side.getAxis().isVertical() || !lv.getBlockState(b).getCollisionShape(lv, b).isEmpty() || !lv.getBlockState(on).isFaceSturdy(lv, on, side)) return "Hang it on the side of a wall.";
			yaw = side.toYRot(); at = Vec3.atCenterOf(b); box = at.add(-side.getStepX() * 0.36, 0.2, -side.getStepZ() * 0.36);
			if (!lv.getEntitiesOfClass(Interaction.class, new AABB(box, box).inflate(0.1), e -> e.entityTags().contains(PUT)).isEmpty()) return "There are lights there already.";
		} else {
			b = lv.getBlockState(on).getBlock() instanceof net.minecraft.world.level.block.CarpetBlock ? on : on.relative(side);
			double y = Holidays.floor(lv, b);
			if (Double.isNaN(y)) return "Set it down on the ground.";
			if (Holidays.taken(lv, b, false)) return "There's something there already.";
			yaw = p.getYRot() + 180; box = new Vec3(b.getX() + 0.5, y, b.getZ() + 0.5); at = box.add(0, x.size / 2, 0);
		}
		Interaction hit = EntityTypes.INTERACTION.create(lv, EntitySpawnReason.TRIGGERED);
		if (hit == null) return "Not here.";
		hit.addTag(PUT); hit.setPos(box.x, box.y, box.z); hit.setWidth(lights ? 0.28f : 0.9f); hit.setHeight(x.high);
		Display.ItemDisplay d = Props.spawn(lv, at, (lights ? "brightness:{sky:15,block:15}," : "") + String.format(java.util.Locale.ROOT, "item_display:\"none\",transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[%1$.3ff,%1$.3ff,%1$.3ff]}", x.size));
		if (d == null) return "Not here.";
		d.removeTag("bm.lifeprop"); d.addTag(PUT); d.addTag("bm.hput_" + hit.getStringUUID());        // (it's yours, now: nothing of the mod's clears it away)
		d.snapTo(at, yaw, 0); d.getSlot(0).set(it.copyWithCount(1));
		lv.addFreshEntity(hit);
		lv.playSound(null, b, net.minecraft.sounds.SoundEvent.createVariableRangeEvent(net.minecraft.resources.Identifier.withDefaultNamespace("block.wool.place")), net.minecraft.sounds.SoundSource.BLOCKS, 0.8f, 1.1f);
		return null;
	}
}
