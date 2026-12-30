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
		if (on(p, id)) p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("That one's on your Rat Pack already.").withColor(0xFFE08A)); else { set(p, id, true); it.shrink(1); } return true;
	}
}
