package net.blackmarket.companion.menu;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.LinkedHashMap;
import java.util.Map;

/** (3.2j) What the player's Rat Bank holds, as the server last said (Bank.tradeInfo) - for the trade screen's marks: a trade the
 *  pockets are short for, that the bank covers, is shown so (the server takes the shortfall from the account when it's picked). */
public final class TradeBank {
	private TradeBank() {}

	public record Cur(String id, String name, int col, int bal) {}

	public static boolean on;
	public static final Map<String, Cur> CUR = new LinkedHashMap<>();

	public static void update(CompoundTag t) {
		on = t.getBooleanOr("on", false);
		CUR.clear();
		if (!on) return;
		for (var el : t.getListOrEmpty("cur")) {
			if (!(el instanceof CompoundTag e)) continue;
			Cur c = new Cur(e.getStringOr("id", ""), e.getStringOr("name", ""), e.getIntOr("col", 0xFFCF40), e.getIntOr("bal", 0));
			CUR.put(c.id, c);
		}
	}

	public static String bmId(ItemStack st) {
		CustomData cd = st.get(DataComponents.CUSTOM_DATA);
		return cd == null ? "" : cd.copyTag().getStringOr("bm", "");
	}

	public static int held(Inventory inv, String id) {
		int n = 0;
		for (ItemStack st : inv.getNonEquipmentItems()) if (bmId(st).equals(id)) n += st.getCount();
		return n;
	}

	/** how much of a cost the bank would put in: 0 if the pockets have it, -1 if the bank can't cover the rest either */
	public static int topUp(Inventory inv, ItemStack cost, java.util.List<ItemStack> inSlots) {
		if (cost.isEmpty()) return 0;
		Cur c = CUR.get(bmId(cost));
		if (c == null) return 0;
		int have = held(inv, c.id);
		for (ItemStack st : inSlots) if (bmId(st).equals(c.id)) have += st.getCount();      // (the payment slots go back to the pockets first)
		int need = cost.getCount() - have;
		if (need <= 0) return 0;
		return c.bal >= need ? need : -1;
	}
}
