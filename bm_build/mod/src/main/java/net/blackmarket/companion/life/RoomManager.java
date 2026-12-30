package net.blackmarket.companion.life;

import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.dialog.CommonButtonData;
import net.minecraft.server.dialog.CommonDialogData;
import net.minecraft.server.dialog.DialogAction;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.server.dialog.body.PlainMessage;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Remote Room Directory tool (codes 100400-100499).
 * Uses a vanilla Book with custom data (zero new registry entries).
 * Flow: Follower list -> that follower's active rooms (supports multiple) -> full Rooms.page UI.
 */
public final class RoomManager {
	private RoomManager() {}

	public static final String ID = "room_directory";
	private static boolean isPacked(ServerPlayer p) { return Town.of(p.getUUID()).did.getOrDefault("roomtool_packed", 0L) == 1L; }
	private static void setPacked(ServerPlayer p, boolean on) { if (on) Town.of(p.getUUID()).did.put("roomtool_packed", 1L); else Town.of(p.getUUID()).did.remove("roomtool_packed"); Town.dirty = true; }
	public static void entry(ServerPlayer p, net.minecraft.nbt.ListTag list, String cat) {
		if (!isPacked(p)) return;
		CompoundTag c = new CompoundTag();
		c.putString("iid", ID); c.putString("cat", cat); c.putString("name", "Room Directory");
		c.putInt("col", 0x78C8FF); c.putInt("n", 1); c.putString("kind", "item"); c.putBoolean("use", true); c.putBoolean("takeOnly", false);
		ItemStack.CODEC.encodeStart(net.minecraft.resources.RegistryOps.create(net.minecraft.nbt.NbtOps.INSTANCE, p.level().getServer().registryAccess()), tool()).result().ifPresent(t -> c.put("item", t));
		list.add(c);
	}
	public static boolean use(ServerPlayer p, String iid) { if (!ID.equals(iid)) return false; if (isPacked(p)) openFollowers(p); return true; }
	public static boolean take(ServerPlayer p, String iid) { if (!ID.equals(iid)) return false; if (isPacked(p)) { setPacked(p, false); Decor.give(p, tool()); } return true; }
	public static boolean put(ServerPlayer p, ItemStack it) { if (!isTool(it)) return false; setPacked(p, true); it.shrink(1); return true; }

	public static final int CODE = 100400, LAST = 100499;
	private static final Map<UUID, List<String>> FOLLOWER_LIST = new ConcurrentHashMap<>();
	private static final Map<UUID, List<String>> ROOM_LIST = new ConcurrentHashMap<>();

	public static final net.minecraft.resources.Identifier MODEL = net.minecraft.resources.Identifier.fromNamespaceAndPath("bm", "room_directory_book");
	public static ItemStack tool() {
		ItemStack it = new ItemStack(Items.PAPER);
		it.set(DataComponents.ITEM_MODEL, MODEL);
		it.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		it.set(DataComponents.MAX_STACK_SIZE, 1);
		it.set(DataComponents.ITEM_NAME, Component.literal("Room Directory").withColor(0x78C8FF));
		it.set(DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(List.of(
			Component.literal("Manage all active follower rooms remotely.").withColor(0xB0A090),
			Component.literal("Use it to open, or hold with your Rat Pack.").withColor(0x9AD0FF),
			Component.literal("It'll go on your Rat Pack.").withColor(0x808080))));
		CompoundTag t = new CompoundTag();
		t.putString("bm", ID);
		t.putBoolean("bmroomtool", true);
		CustomData.set(DataComponents.CUSTOM_DATA, it, t);
		return it;
	}

	private static boolean isPack(ItemStack it) {
		CustomData c = it.isEmpty() ? null : it.get(DataComponents.CUSTOM_DATA);
		return c != null && c.copyTag().getStringOr("bm", "").equals("partner_wheel");
	}

	public static boolean isTool(ItemStack it) {
		if (it.isEmpty()) return false;
		var cd = it.get(DataComponents.CUSTOM_DATA);
		if (cd == null) return false;
		CompoundTag tag = cd.copyTag();
		return ID.equals(tag.getStringOr("bm", "")) || tag.getBooleanOr("bmroomtool", false);
	}

	public static void init() {
		UseItemCallback.EVENT.register((player, level, hand) -> {
			if (level.isClientSide() || !(player instanceof ServerPlayer p)) return InteractionResult.PASS;
			InteractionHand other = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
			if (isPack(player.getItemInHand(hand)) && isTool(player.getItemInHand(other))) {
				put(p, player.getItemInHand(other));
				p.sendOverlayMessage(Component.literal("The Room Directory is on your Rat Pack, in the Pocket.").withColor(0xFFE08A));
				Life.at(p, "playsound minecraft:item.armor.equip_leather player @s ~ ~ ~ 0.8 1.2");
				return InteractionResult.SUCCESS;
			}
			if (!isTool(player.getItemInHand(hand)) || hand == InteractionHand.OFF_HAND && isPack(player.getMainHandItem())) return InteractionResult.PASS;
			player.getItemInHand(hand).set(DataComponents.ITEM_MODEL, MODEL);
			openFollowers(p);
			return InteractionResult.SUCCESS;
		});
	}

	public static com.mojang.brigadier.builder.LiteralArgumentBuilder<net.minecraft.commands.CommandSourceStack> command() {
		return net.minecraft.commands.Commands.literal("roomtool")
			.executes(ctx -> {
				if (ctx.getSource().getEntity() instanceof ServerPlayer p) {
					Decor.give(p, tool());
					ctx.getSource().sendSuccess(() -> Component.literal("Given Room Directory."), false);
					return 1;
				}
				return 0;
			});
	}

	public static void openFollowers(ServerPlayer p) {
		String owner = p.getUUID().toString();
		Map<String, Integer> counts = new LinkedHashMap<>();
		for (Rooms.Room r : Rooms.rooms()) {
			if (!r.owner.equals(owner)) continue;
			counts.merge(r.key, 1, Integer::sum);
		}
		List<String> keys = new ArrayList<>(counts.keySet());
		keys.sort((a, b) -> Rooms.info(a).name().compareToIgnoreCase(Rooms.info(b).name()));
		FOLLOWER_LIST.put(p.getUUID(), keys);
		List<ActionButton> a = new ArrayList<>();
		for (int i = 0; i < keys.size() && i < 45; i++) {
			String k = keys.get(i);
			var info = Rooms.info(k);
			int n = counts.get(k);
			a.add(Hearts.btn(
				Component.literal(info.name() + (n > 1 ? " (" + n + " rooms)" : "")).withColor(info.color()),
				"See " + info.name() + "'s rooms.",
				CODE + 1 + i, 200));
		}
		a.add(Hearts.btn(Component.literal("Town venues").withColor(0xFFE08A), "Cafés, shops, stages and the rest that you've set up.", net.blackmarket.venues.VenueMenu.CODE, 200));
		boolean nb = Rooms.noBroom(p.getStringUUID()); a.add(Hearts.btn(Component.literal("Brooms in rooms: " + (nb ? "Off" : "On")).withColor(nb ? 0xB0B0B0 : 0x7AFF7A), "The broom that stands in each room. Off: none of your rooms has one. Followers still sweep. Click to turn it " + (nb ? "on." : "off."), CODE + 49, 200));
		String msg = keys.isEmpty()
			? "You don't have any follower rooms yet. Rename an item \"Emma's Room\" (or any follower's name) and put it in an item frame."
			: "Pick a follower to manage their rooms from here.";
		var common = new CommonDialogData(Component.literal("Room Directory").withColor(0xFFE08A),
			Optional.empty(), true, false, DialogAction.CLOSE,
			List.of(new PlainMessage(Component.literal(msg).withColor(0xD8D8D8), 300)), List.of());
		p.openDialog(Holder.direct(new MultiActionDialog(common, a,
			Optional.of(new ActionButton(new CommonButtonData(Component.literal("Close"), 150), Optional.empty())), 2)));
	}

	private static void openRooms(ServerPlayer p, String key) {
		String owner = p.getUUID().toString();
		List<Rooms.Room> list = new ArrayList<>();
		for (Rooms.Room r : Rooms.rooms()) {
			if (r.owner.equals(owner) && r.key.equals(key)) list.add(r);
		}
		List<String> ids = new ArrayList<>();
		List<ActionButton> a = new ArrayList<>();
		a.add(Hearts.btn(Component.literal("← Room Directory").withColor(0xFFD098), "Go back to the follower list.", CODE, 200));
		var info = Rooms.info(key);
		for (int i = 0; i < list.size() && i < 45; i++) {
			Rooms.Room r = list.get(i);
			String id = Rooms.idOf(r);
			if (id == null) continue;
			ids.add(id);
			String dim = r.dim.contains(":") ? r.dim.split(":")[1] : r.dim;
			String label = "Room #" + (i + 1) + " (" + r.x + ", " + r.y + ", " + r.z + ")";
			a.add(Hearts.btn(Component.literal(label).withColor(info.color()), "Open this room's menu (" + dim + ").", CODE + 50 + ids.size() - 1, 220));
		}
		ROOM_LIST.put(p.getUUID(), ids);
		var common = new CommonDialogData(Component.literal(info.name() + "'s Active Rooms").withColor(info.color()),
			Optional.empty(), true, false, DialogAction.CLOSE,
			List.of(new PlainMessage(Component.literal("Pick a room to manage from here.").withColor(0xD8D8D8), 300)), List.of());
		p.openDialog(Holder.direct(new MultiActionDialog(common, a,
			Optional.of(new ActionButton(new CommonButtonData(Component.literal("Close"), 150), Optional.empty())), 1)));
	}

	public static boolean action(ServerPlayer p, int c) {
		if (c < CODE || c > LAST) return false;
		int n = c - CODE;
		if (n == 0) { openFollowers(p); return true; }
		if (n == 49) { Rooms.noBroom(p.getStringUUID(), !Rooms.noBroom(p.getStringUUID())); openFollowers(p); return true; }
		if (n >= 1 && n < 50) {
			List<String> keys = FOLLOWER_LIST.get(p.getUUID());
			int idx = n - 1;
			if (keys != null && idx < keys.size()) openRooms(p, keys.get(idx));
			return true;
		}
		if (n >= 50 && n < 100) {
			List<String> ids = ROOM_LIST.get(p.getUUID());
			int idx = n - 50;
			if (ids != null && idx < ids.size()) {
				String id = ids.get(idx);
				for (Rooms.Room r : Rooms.rooms()) {
					if (id.equals(Rooms.idOf(r))) { Rooms.openFromDirectory(p, id, r); return true; }
				}
			}
			return true;
		}
		return true;
	}
}
