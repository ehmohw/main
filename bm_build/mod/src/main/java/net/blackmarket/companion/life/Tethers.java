package net.blackmarket.companion.life;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** 7.3: the Shadow Tether and the Vorn Command Key, on the Rat Pack (ui/Pack asks each of these in turn). Using either from there opens its page, which calls it and sends it away as well */
public final class Tethers {
	private Tethers() {}
	public static final java.util.List<String> IDS = java.util.List.of("shadow_tether", "vorn_key");
	/** 7.7, the owner: "shadow tether still won't go on ratpack": it did, by its screen, but not by using the Rat Pack with it in your other hand: that asks the pack's own list, which knows nothing of these (nor of the heirlooms) */
	static void init() {
		net.fabricmc.fabric.api.event.player.UseItemCallback.EVENT.register((player, level, hand) -> {
			String on = ChaosGem.bmId(player.getItemInHand(hand)); boolean wheel = "pwheel".equals(on); if (!wheel && !"partner_wheel".equals(on)) return net.minecraft.world.InteractionResult.PASS;
			ItemStack it = player.getItemInHand(hand == net.minecraft.world.InteractionHand.MAIN_HAND ? net.minecraft.world.InteractionHand.OFF_HAND : net.minecraft.world.InteractionHand.MAIN_HAND); String id = ChaosGem.bmId(it);
			if (!wheel && net.blackmarket.companion.ui.Pack.goes(it)) { if (player instanceof ServerPlayer p) { net.minecraft.network.chat.Component name = it.getHoverName().copy(); int n = it.getCount(); net.blackmarket.companion.ui.Pack.offhand(p.level().getServer(), p); p.sendOverlayMessage(name.copy().append(net.minecraft.network.chat.Component.literal(" x" + n + " is on your Rat Pack.").withColor(0xFFE08A))); Life.at(p, "playsound minecraft:item.armor.equip_leather player @s ~ ~ ~ 0.8 1.2"); } return net.minecraft.world.InteractionResult.SUCCESS; }
			if (!(id != null && IDS.contains(id)) && (wheel || !Bond100.is(it))) return net.minecraft.world.InteractionResult.PASS;
			if (player instanceof ServerPlayer p) { net.minecraft.network.chat.Component name = it.getHoverName().copy(); int n = it.getCount(); if ((put(p, it) || Heirlooms.put(p, it)) && it.getCount() < n) { p.sendOverlayMessage(name.copy().append(net.minecraft.network.chat.Component.literal(wheel ? " is on your Partner Wheel." : " is on your Rat Pack.").withColor(0xFFE08A))); Life.at(p, "playsound minecraft:item.armor.equip_leather player @s ~ ~ ~ 0.8 1.2"); } }
			return net.minecraft.world.InteractionResult.SUCCESS;
		});
	}
	/** (/bmcompanion town tether) straight onto it, whether it's with you or not */
	static void grant(ServerPlayer p) { OwnShadow.pack(p, true); for (int i = 0; i < p.getInventory().getContainerSize(); i++) if ("shadow_tether".equals(ChaosGem.bmId(p.getInventory().getItem(i)))) { p.getInventory().getItem(i).shrink(1); break; } p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("The Shadow Tether is on your Rat Pack.").withColor(0xFFE08A)); }
	private static boolean on(ServerPlayer p, String id) { return id.equals("vorn_key") ? OwnElite.packed(p) : OwnShadow.packed(p); }
	private static void set(ServerPlayer p, String id, boolean on) { if (id.equals("vorn_key")) OwnElite.pack(p, on); else OwnShadow.pack(p, on); }
	private static ItemStack made(String id) { return id.equals("vorn_key") ? OwnElite.made() : OwnShadow.made(); }
	public static void entries(ServerPlayer p, ListTag list, String cat) {
		for (String id : IDS) if (on(p, id)) {
			ItemStack it = made(id); CompoundTag c = new CompoundTag(); c.putString("iid", id); c.putString("cat", cat); c.putString("name", it.getHoverName().getString()); c.putInt("col", id.equals("vorn_key") ? 0x5CFF70 : 0xE04060); c.putInt("n", 1); c.putString("kind", "item"); c.putBoolean("use", true); c.putBoolean("takeOnly", false);
			ItemStack.CODEC.encodeStart(RegistryOps.create(NbtOps.INSTANCE, p.level().getServer().registryAccess()), it).result().ifPresent(t -> c.put("item", t)); list.add(c);
		}
	}
	public static boolean use(ServerPlayer p, String id) { if (!IDS.contains(id)) return false; if (on(p, id)) { if (id.equals("vorn_key")) OwnElite.open(p); else OwnShadow.open(p); } return true; }
	public static boolean take(ServerPlayer p, String id) { if (!IDS.contains(id)) return false; if (on(p, id)) { set(p, id, false); Life.give(p, made(id)); } return true; }
	public static boolean put(ServerPlayer p, ItemStack it) {
		String id = ChaosGem.bmId(it); if (id == null || !IDS.contains(id)) return false;
		if (on(p, id)) p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("That one's on there already.").withColor(0xFFE08A)); else { set(p, id, true); it.shrink(1); } return true;
	}
}
