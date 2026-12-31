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
public final class Decor {
	private Decor() {}

	static final String PUT = "bm.hput";
	/** where it goes */
	enum On { FLOOR, WALL, CEILING, DOOR }
	/** what it looks like, what it's called, how big it is, how wide and high its box is, and where it goes (a wreath: on a door, or a wall) */
	record Piece(String look, String name, float size, float wide, float high, On on) {}
	static final Map<String, Piece> ALL = new java.util.LinkedHashMap<>();
	private static void piece(String kind, String look, String name, double size, double wide, double high, On on) { ALL.put(kind, new Piece(look, name, (float) size, (float) wide, (float) high, on)); }
	static {
		piece("xmas", "bm:home_tree", "Christmas Tree", 1.42, 0.9, 1.4, On.FLOOR); piece("halloween", "minecraft:jack_o_lantern", "Porch Jack-o'-Lantern", 0.7, 0.9, 0.7, On.FLOOR); piece("easter", "bm:home_basket", "Easter Basket", 0.64, 0.9, 0.5, On.FLOOR);
		for (String t : new String[] { "xmas Christmas", "halloween Halloween", "easter Easter" }) piece("lights_" + t.split(" ")[0], "bm:home_lights_" + t.split(" ")[0] + "_1", t.split(" ")[1] + " Lights", 1, 0.28, 0.3, On.WALL);
		piece("door_xmas", "bm:home_wreath", "Christmas Wreath", 0.8, 0.5, 0.55, On.DOOR); piece("door_halloween", "bm:home_wreath_h", "Spooky Wreath", 0.8, 0.5, 0.55, On.DOOR); piece("door_easter", "bm:home_wreath_e", "Flower Wreath", 0.8, 0.5, 0.55, On.DOOR);
		piece("hang_xmas", "bm:home_mistletoe", "Mistletoe", 0.6, 0.5, 0.6, On.CEILING); piece("hang_halloween", "bm:home_bats", "Paper Bats", 0.95, 0.7, 0.9, On.CEILING); piece("hang_easter", "bm:home_eggs", "Hanging Eggs", 0.85, 0.7, 0.8, On.CEILING);
		piece("wall_xmas", "bm:home_stockings", "Stockings", 0.95, 0.5, 0.7, On.WALL); piece("wall_halloween", "bm:home_boo", "\"BOO\" Sign", 0.95, 0.5, 0.6, On.WALL); piece("wall_easter", "bm:home_hop", "Paper Bunny", 0.85, 0.5, 0.8, On.WALL);
		piece("birthday", "bm:home_balloons", "Birthday Balloons", 1.4, 0.9, 1.4, On.FLOOR); piece("lights_birthday", "bm:home_lights_birthday_1", "Birthday Lights", 1, 0.28, 0.3, On.WALL); piece("door_birthday", "bm:home_wreath_b", "Balloon Wreath", 0.8, 0.5, 0.55, On.DOOR);
		piece("hang_birthday", "bm:home_streamers", "Streamers", 0.95, 0.7, 0.8, On.CEILING); piece("wall_birthday", "bm:home_bunting", "Bunting", 0.95, 0.5, 0.5, On.WALL); piece("floor_birthday", "bm:home_gifts", "Pile of Presents", 0.95, 0.8, 0.8, On.FLOOR);
		piece("thanks", "bm:home_cornucopia", "Cornucopia", 0.94, 0.9, 0.6, On.FLOOR); piece("lights_thanks", "bm:home_lights_thanks_1", "Harvest Lights", 1, 0.28, 0.3, On.WALL); piece("door_thanks", "bm:home_wreath_t", "Leaf Wreath", 0.8, 0.5, 0.55, On.DOOR);
		piece("hang_thanks", "bm:home_leaves", "Falling Leaves", 0.95, 0.7, 0.9, On.CEILING); piece("wall_thanks", "bm:home_turkey", "Paper Turkey", 0.95, 0.5, 0.8, On.WALL); piece("floor_thanks", "bm:home_harvest", "Pumpkins and Hay", 0.95, 0.8, 0.7, On.FLOOR);
		piece("valentine", "bm:home_roses", "Rose Bouquet", 0.94, 0.75, 0.7, On.FLOOR); piece("lights_valentine", "bm:home_lights_valentine_1", "Valentine Lights", 1, 0.28, 0.3, On.WALL); piece("door_valentine", "bm:home_wreath_v", "Heart Wreath", 0.8, 0.5, 0.55, On.DOOR);
		piece("hang_valentine", "bm:home_hearts", "Paper Hearts", 0.95, 0.7, 0.9, On.CEILING); piece("wall_valentine", "bm:home_valbanner", "Heart Banner", 0.95, 0.5, 0.7, On.WALL); piece("floor_valentine", "bm:home_choco", "Chocolate Box", 0.85, 0.6, 0.7, On.FLOOR);
		piece("newyear", "bm:home_nyball", "Countdown Ball", 1.15, 0.8, 1.15, On.FLOOR); piece("lights_newyear", "bm:home_lights_newyear_1", "New Year's Lights", 1, 0.28, 0.3, On.WALL); piece("door_newyear", "bm:home_wreath_n", "Star Wreath", 0.8, 0.5, 0.55, On.DOOR);
		piece("hang_newyear", "bm:home_confetti", "Confetti Streamers", 0.95, 0.7, 0.9, On.CEILING); piece("wall_newyear", "bm:home_nyclock", "Countdown Clock", 0.95, 0.5, 0.7, On.WALL); piece("floor_newyear", "bm:home_champagne", "Sparkling Bucket", 0.85, 0.65, 0.75, On.FLOOR);
		piece("floor_xmas", "bm:home_canes", "Candy Canes", 0.95, 0.6, 0.9, On.FLOOR); piece("floor_halloween", "bm:home_grave", "Gravestone", 0.95, 0.8, 0.8, On.FLOOR); piece("floor_easter", "bm:home_bunny", "Chocolate Bunny", 0.75, 0.6, 0.75, On.FLOOR);
	}

	// ---- where a thing goes, whoever's putting it up
	/** at: the middle of it. box: the foot of the box you punch. yaw: the way it faces */
	record Spot(Vec3 at, Vec3 box, float yaw) {}
	/** the owner: "ensure the wall decor checks for item frames, paintings, and signs": is that bit of wall free? (A sign's a block, though you can walk through it; a painting's as big as it's drawn, not only where it was hung) */
	static boolean clear(ServerLevel lv, BlockPos cell) {
		return !Arms.kept(cell) && lv.getBlockState(cell).isAir() && lv.getEntitiesOfClass(net.minecraft.world.entity.decoration.HangingEntity.class, new AABB(cell).deflate(0.02), e -> !e.isRemoved()).isEmpty();
	}
	static Spot wall(ServerLevel lv, Piece x, BlockPos on, Direction side) {
		BlockPos b = on.relative(side);
		if (side.getAxis().isVertical() || !clear(lv, b) || !lv.getBlockState(on).isFaceSturdy(lv, on, side)) return null;
		// (a string of lights has its wall behind it already; the rest are flat, and drawn about their middle)
		Vec3 c = Vec3.atCenterOf(b); double back = x.look.contains("lights") ? 0 : 0.5 - 0.085 * x.size, out = 0.5 - x.wide / 2;
		return new Spot(c.add(-side.getStepX() * back, 0, -side.getStepZ() * back), c.add(-side.getStepX() * out, x.look.contains("lights") ? 0.2 : -x.high / 2, -side.getStepZ() * out), side.toYRot());
	}
	static Spot ceiling(ServerLevel lv, Piece x, BlockPos b, float yaw) {
		if (!lv.getBlockState(b).isAir() || !lv.getBlockState(b.above()).isFaceSturdy(lv, b.above(), Direction.DOWN)) return null;
		return new Spot(new Vec3(b.getX() + 0.5, b.getY() + 1 - x.size / 2, b.getZ() + 0.5), new Vec3(b.getX() + 0.5, b.getY() + 1 - x.high, b.getZ() + 0.5), yaw);
	}
	static Spot floor(ServerLevel lv, Piece x, BlockPos b, float yaw) {
		double y = Holidays.floor(lv, b);
		return Double.isNaN(y) ? null : new Spot(new Vec3(b.getX() + 0.5, y + x.size / 2, b.getZ() + 0.5), new Vec3(b.getX() + 0.5, y, b.getZ() + 0.5), yaw);
	}
	/** on the upper half of a door, and round with it as it swings. front: the side that's outside of it, shut (the face away from the way the door faces) */
	static Spot door(ServerLevel lv, Piece x, BlockPos upper, boolean front) { return door((net.minecraft.world.level.BlockGetter) lv, x, upper, front); }
	/** (the client: DoorPieces) where it belongs, by the door as it is there */
	public record Hung(Vec3 at, float yaw) {}
	public static Hung hung(net.minecraft.world.level.BlockGetter lv, String kind, long upper, boolean front) { Piece x = ALL.get(kind); Spot s = x == null ? null : door(lv, x, BlockPos.of(upper), front); return s == null ? null : new Hung(s.at, s.yaw); }
	private static Spot door(net.minecraft.world.level.BlockGetter lv, Piece x, BlockPos upper, boolean front) {
		var s = lv.getBlockState(upper);
		if (!(s.getBlock() instanceof net.minecraft.world.level.block.DoorBlock)) return null;
		boolean open = s.getValue(net.minecraft.world.level.block.DoorBlock.OPEN);
		Direction f = s.getValue(net.minecraft.world.level.block.DoorBlock.FACING), d = !open ? f : s.getValue(net.minecraft.world.level.block.DoorBlock.HINGE) == net.minecraft.world.level.block.state.properties.DoorHingeSide.RIGHT ? f.getCounterClockWise() : f.getClockWise();
		Direction n = front != open ? d.getOpposite() : d;                                          // (the panel's at the back of its block, d; swung open, what was the outside of it is the inside)
		Vec3 panel = Vec3.atCenterOf(upper).add(-d.getStepX() * 0.40625, -0.12, -d.getStepZ() * 0.40625); double off = 0.094 + 0.085 * x.size;
		Vec3 at = panel.add(n.getStepX() * off, 0, n.getStepZ() * off);
		return new Spot(at, panel.add(n.getStepX() * 0.02, -x.high / 2, n.getStepZ() * 0.02), n.toYRot());
	}
	/** which half of the door was clicked, and which face of it */
	static BlockPos upper(ServerLevel lv, BlockPos on) { return lv.getBlockState(on).getValue(net.minecraft.world.level.block.DoorBlock.HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER ? on : on.above(); }
	static boolean front(ServerLevel lv, BlockPos on, Vec3 from) { Spot a = door(lv, ALL.get("door_xmas"), upper(lv, on), true), b = door(lv, ALL.get("door_xmas"), upper(lv, on), false); return a != null && b != null && a.at.distanceToSqr(from) <= b.at.distanceToSqr(from); }

	/** ...on a door (which one, and which side of it: the client swings it round) */
	static ItemStack on(String kind, BlockPos door, boolean front) { ItemStack it = item(kind, 1); CompoundTag t = it.get(DataComponents.CUSTOM_DATA).copyTag(); t.putLong("door", door.asLong()); t.putBoolean("front", front); it.set(DataComponents.CUSTOM_DATA, CustomData.of(t)); return it; }
	static Display.ItemDisplay show(ServerLevel lv, Piece x, ItemStack it, Spot s) {
		Display.ItemDisplay d = Props.spawn(lv, s.at, (x.look.contains("lights") ? "brightness:{sky:15,block:15}," : "") + String.format(java.util.Locale.ROOT, "teleport_duration:2,item_display:\"none\",transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[%1$.3ff,%1$.3ff,%1$.3ff]}", x.size));
		if (d != null) { d.snapTo(s.at, s.yaw, 0); d.getSlot(0).set(it); }
		return d;
	}
	static Interaction box(ServerLevel lv, Piece x, Spot s, String tag) {
		Interaction hit = EntityTypes.INTERACTION.create(lv, EntitySpawnReason.TRIGGERED);
		if (hit == null) return null;
		hit.addTag(tag); hit.setPos(s.box.x, s.box.y, s.box.z); hit.setWidth(x.wide); hit.setHeight(x.high); lv.addFreshEntity(hit);
		return hit;
	}
	/** a click on the wreath's a click on the door it's on */
	static void open(ServerPlayer p, ServerLevel lv, BlockPos upper) {
		var s = lv.getBlockState(upper);
		if (s.getBlock() instanceof net.minecraft.world.level.block.DoorBlock b && b.type().canOpenByHand()) b.setOpen(p, lv, s, upper, !s.getValue(net.minecraft.world.level.block.DoorBlock.OPEN));
	}

	static ItemStack item(String kind, int n) {
		Piece x = ALL.get(kind); ItemStack it = Props.stack("bm:home_tree");
		it.set(DataComponents.ITEM_MODEL, net.minecraft.resources.Identifier.parse(x.look)); it.setCount(n);
		it.set(DataComponents.ITEM_NAME, Component.literal(x.name));
		it.set(DataComponents.LORE, new ItemLore(List.of(Component.literal((switch (x.on) { case DOOR -> "Right-click a door (or a wall) to hang it."; case WALL -> "Right-click a wall to hang it."; case CEILING -> "Right-click a ceiling to hang it."; default -> "Right-click the ground to set it down."; }) + " Punch it to take it back.").withStyle(s -> s.withColor(0xAAAAAA).withItalic(false)))));
		CompoundTag t = new CompoundTag(); t.putString("bmdecor", kind); CustomData.set(DataComponents.CUSTOM_DATA, it, t);
		return it;
	}
	private static String kind(ItemStack it) { CustomData c = it.isEmpty() ? null : it.get(DataComponents.CUSTOM_DATA); String k = c == null ? "" : c.copyTag().getStringOr("bmdecor", ""); return ALL.containsKey(k) ? k : null; }
	static void give(ServerPlayer p, ItemStack it) {
		if (!p.getInventory().add(it)) Life.give(p, it);
		Life.at(p, "playsound minecraft:entity.item.pickup neutral @s ~ ~ ~ 0.5 1.2");
	}

	static void init() {
		Week.init(); Tethers.init();
		net.blackmarket.companion.body.Present.watch(DOOR); net.blackmarket.companion.body.Present.watch(PUT);
		net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.register((player, level, hand, e, hit) -> {
			if (level.isClientSide() || !(player instanceof ServerPlayer p) || p.isSpectator() || !(e instanceof Interaction) || !e.entityTags().contains(PUT) || !(level instanceof ServerLevel lv)) return InteractionResult.PASS;
			return hand != InteractionHand.MAIN_HAND || through(p, lv, e) ? InteractionResult.SUCCESS : InteractionResult.PASS;
		});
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
			// (a door's own swings: it's wherever that is)
			for (Display.ItemDisplay d : lv.getEntitiesOfClass(Display.ItemDisplay.class, e.getBoundingBox().inflate(1.5), d -> d.entityTags().contains(PUT) && d.entityTags().contains("bm.hput_" + id))) { ItemStack it = item(kind(d.getSlot(0).get()), 1); d.discard(); if (!p.isCreative() || !p.getInventory().contains(it)) give(p, it); }
			e.discard();
			return InteractionResult.SUCCESS;
		});
	}

	private static final String DOOR = "bm.hputd";
	static final String MINE = PUT;
	/** null: it's there. Else why it isn't */
	private static String put(ServerLevel lv, ServerPlayer p, String kind, ItemStack it, BlockPos on, Direction side) {
		Piece x = ALL.get(kind); Spot s; CompoundTag door = null; float yaw = p.getYRot() + 180;
		boolean isDoor = lv.getBlockState(on).getBlock() instanceof net.minecraft.world.level.block.DoorBlock;
		switch (x.on) {
			case DOOR -> {
				if (isDoor) { BlockPos u = upper(lv, on); boolean f = front(lv, on, p.getEyePosition()); s = door(lv, x, u, f); door = new CompoundTag(); door.putLong("door", u.asLong()); door.putBoolean("front", f); }
				else s = wall(lv, x, on, side);
				if (s == null) return "Hang it on a door, or on a bit of wall with nothing on it.";
			}
			case WALL -> { s = isDoor ? null : wall(lv, x, on, side); if (s == null) return "Hang it on a bit of wall with nothing on it."; }
			case CEILING -> { s = side == Direction.DOWN ? ceiling(lv, x, on.below(), yaw) : null; if (s == null) return "Hang it from a ceiling."; }
			default -> {
				BlockPos b = lv.getBlockState(on).getBlock() instanceof net.minecraft.world.level.block.CarpetBlock ? on : on.relative(side);
				s = floor(lv, x, b, yaw);
				if (s == null) return "Set it down on the ground.";
				if (Holidays.taken(lv, b, false)) return "There's something there already.";
			}
		}
		Vec3 mid = s.box.add(0, x.high / 2, 0);
		if (x.on != On.FLOOR && !lv.getEntitiesOfClass(Interaction.class, new AABB(mid, mid).inflate(0.12), e -> e.entityTags().contains(PUT) || e.entityTags().contains(Trimmings.HIT)).isEmpty()) return "There's something hung there already.";
		ItemStack one = it.copyWithCount(1);
		if (door != null) { CompoundTag t = one.get(DataComponents.CUSTOM_DATA).copyTag(); t.merge(door); CustomData.set(DataComponents.CUSTOM_DATA, one, t); }
		Display.ItemDisplay d = show(lv, x, one, s); Interaction hit = d == null ? null : box(lv, x, s, PUT);
		if (hit == null) { if (d != null) d.discard(); return "Not here."; }
		d.removeTag("bm.lifeprop"); d.addTag(PUT); d.addTag("bm.hput_" + hit.getStringUUID()); if (door != null) d.addTag(DOOR);      // (it's yours, now: nothing of the mod's clears it away)
		lv.playSound(null, on, net.minecraft.sounds.SoundEvent.createVariableRangeEvent(net.minecraft.resources.Identifier.withDefaultNamespace("block.wool.place")), net.minecraft.sounds.SoundSource.BLOCKS, 0.8f, 1.1f);
		return null;
	}
	/** (Life, every tick) yours that are on doors: round with the door; and if the door's gone, it's on the floor for you */
	static void doors() {
		if (Life.now % 2 != 0) return;
		for (Entity e : List.copyOf(net.blackmarket.companion.body.Present.watched(DOOR))) {
			if (!(e instanceof Display.ItemDisplay d) || d.isRemoved() || !(d.level() instanceof ServerLevel lv)) continue;
			CustomData c = d.getSlot(0).get().get(DataComponents.CUSTOM_DATA);
			if (c == null) continue;
			CompoundTag t = c.copyTag(); BlockPos u = BlockPos.of(t.getLongOr("door", 0)); String kind = t.getStringOr("bmdecor", "");
			if (!lv.isLoaded(u) || !ALL.containsKey(kind)) continue;
			Interaction hit = null; for (String q : d.entityTags()) if (q.startsWith("bm.hput_")) try { if (lv.getEntity(java.util.UUID.fromString(q.substring(8))) instanceof Interaction i) hit = i; } catch (IllegalArgumentException ignored) {}
			Spot s = door(lv, ALL.get(kind), u, t.getBooleanOr("front", true));
			if (s == null) { d.discard(); if (hit != null) hit.discard(); lv.addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(lv, d.getX(), d.getY(), d.getZ(), item(kind, 1))); continue; }
			if (d.position().distanceToSqr(s.at) > 1e-4) { d.snapTo(s.at, s.yaw, 0); if (hit != null) hit.setPos(s.box.x, s.box.y, s.box.z); }
		}
	}
	/** (a click on yours: if it's on a door, that's the door) */
	private static boolean through(ServerPlayer p, ServerLevel lv, Entity hit) {
		for (Display.ItemDisplay d : lv.getEntitiesOfClass(Display.ItemDisplay.class, hit.getBoundingBox().inflate(1.5), d -> d.entityTags().contains(DOOR) && d.entityTags().contains("bm.hput_" + hit.getStringUUID()))) { open(p, lv, BlockPos.of(d.getSlot(0).get().get(DataComponents.CUSTOM_DATA).copyTag().getLongOr("door", 0))); return true; }
		return false;
	}
}
