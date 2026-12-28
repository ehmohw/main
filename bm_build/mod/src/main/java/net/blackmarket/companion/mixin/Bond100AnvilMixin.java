package net.blackmarket.companion.mixin;

import net.blackmarket.companion.life.Bond100;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.ItemCombinerMenuSlotDefinition;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Blocks renaming, repairing, or combining Bond 100 heirloom items in an anvil. */
@Mixin(AnvilMenu.class)
public abstract class Bond100AnvilMixin extends ItemCombinerMenu {
	protected Bond100AnvilMixin(MenuType<?> type, int id, Inventory inv, ContainerLevelAccess access, ItemCombinerMenuSlotDefinition def) {
		super(type, id, inv, access, def);
	}

	@Inject(method = "createResult", at = @At("HEAD"), cancellable = true)
	private void bmcompanion$blockBond100Anvil(CallbackInfo ci) {
		if (Bond100.is(this.inputSlots.getItem(0)) || Bond100.is(this.inputSlots.getItem(1))) {
			this.resultSlots.setItem(0, ItemStack.EMPTY);
			ci.cancel();
		}
	}
}
