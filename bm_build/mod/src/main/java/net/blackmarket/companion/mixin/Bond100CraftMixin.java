package net.blackmarket.companion.mixin;

import net.blackmarket.companion.life.Bond100;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Blocks Bond 100 heirloom items from being consumed in crafting grids. */
@Mixin(CraftingMenu.class)
public abstract class Bond100CraftMixin {
	@Inject(method = "slotChangedCraftingGrid", at = @At("HEAD"), cancellable = true)
	private static void bmcompanion$blockBond100Craft(
		AbstractContainerMenu menu,
		ServerLevel level,
		Player player,
		CraftingContainer craftSlots,
		ResultContainer resultSlots,
		RecipeHolder<CraftingRecipe> recipeHint,
		CallbackInfo ci
	) {
		for (int i = 0; i < craftSlots.getContainerSize(); i++) {
			if (Bond100.is(craftSlots.getItem(i))) {
				resultSlots.setItem(0, ItemStack.EMPTY);
				ci.cancel();
				return;
			}
		}
	}
}
