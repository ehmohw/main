package net.blackmarket.companion.mixin;

import net.minecraft.world.entity.Display;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** 3.2j: an item display's item and its display mode (which of a model's shapes it shows) */
@Mixin(Display.ItemDisplay.class)
public interface ItemDisplayAccess {
	@Invoker("getItemStack") ItemStack bm$item();
	@Invoker("setItemStack") void bm$set(ItemStack it);
	@Invoker("getItemTransform") ItemDisplayContext bm$mode();
}
