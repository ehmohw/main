package net.blackmarket.companion.life;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.DamageResistant;
import net.minecraft.world.item.component.ItemLore;

import java.util.List;

/**
 * Bond 100 heirloom rewards (design doc: docs/BOND_100_REWARDS.md).
 * Currently implements Chef's Endless Golden Carrot; other followers are design-only.
 */
public final class Bond100 {
	private Bond100() {}

	public static final String TAG = "bm_bond100";

	public static boolean is(ItemStack stack) {
		return !keyOf(stack).isEmpty();
	}

	public static String keyOf(ItemStack stack) {
		if (stack == null || stack.isEmpty()) return "";
		CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
		return cd == null ? "" : cd.copyTag().getStringOr(TAG, "");
	}

	/** Base fire/lava resistance + unstackable + heirloom glint + custom tag. */
	private static ItemStack decorate(ServerPlayer p, ItemStack it, String key, Component name, List<Component> lore) {
		it.set(DataComponents.MAX_STACK_SIZE, 1);
		it.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		if (p != null) {
			var fireTag = p.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE).getOrThrow(DamageTypeTags.IS_FIRE);
			it.set(DataComponents.DAMAGE_RESISTANT, new DamageResistant(fireTag));
		}
		it.set(DataComponents.CUSTOM_NAME, name);
		it.set(DataComponents.LORE, new ItemLore(lore));
		CompoundTag t = new CompoundTag();
		t.putString(TAG, key);
		it.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
		return it;
	}

	public static ItemStack chefCarrot(ServerPlayer p) {
		return decorate(
			p,
			new ItemStack(Items.GOLDEN_CARROT),
			"chef",
			Component.literal("Chef's Endless Golden Carrot").withStyle(s -> s.withColor(0xFFAA33).withBold(true).withItalic(false)),
			List.of(
				Component.literal("Always crisp. Never runs out.").withStyle(s -> s.withColor(0xE8DCC8).withItalic(true)),
				Component.literal("Replenishes immediately in whichever hand it is eaten from.").withStyle(s -> s.withColor(0x9AD0FF).withItalic(false)),
				Component.literal("Standard Golden Carrot nourishment — no extra buffs.").withStyle(s -> s.withColor(0xAAAAAA).withItalic(false)),
				Component.empty(),
				Component.literal("Bond 100 Heirloom (Chef)").withStyle(s -> s.withColor(0xFFE066).withItalic(false)),
				Component.literal("Fireproof · Cannot be crafted · Reclaimable if lost").withStyle(s -> s.withColor(0x888888).withItalic(false))
			)
		);
	}

	public static ItemStack make(ServerPlayer p, String key) {
		return switch (key) {
			case "chef" -> chefCarrot(p);
			default -> ItemStack.EMPTY;
		};
	}

	public static void giveChefCarrot(ServerPlayer p) {
		Life.give(p, chefCarrot(p));
	}

	/** Called when a ServerPlayer finishes eating a Bond 100 food item. Restores it into the exact hand it was held in. */
	public static void restoreAfterEat(ServerPlayer p, InteractionHand hand, ItemStack before) {
		String key = keyOf(before);
		if (!"chef".equals(key)) return;
		ItemStack fresh = before.copyWithCount(1);
		if (p.getItemInHand(hand).isEmpty()) {
			p.setItemInHand(hand, fresh);
		} else if (!keyOf(p.getItemInHand(hand)).equals(key)) {
			Life.give(p, fresh);
		}
	}

	public static boolean has(ServerPlayer p, String key) {
		var inv = p.getInventory();
		for (int i = 0; i < inv.getContainerSize(); i++) {
			if (key.equals(keyOf(inv.getItem(i)))) return true;
		}
		var ec = p.getEnderChestInventory();
		for (int i = 0; i < ec.getContainerSize(); i++) {
			if (key.equals(keyOf(ec.getItem(i)))) return true;
		}
		return false;
	}
}
