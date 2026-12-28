package net.blackmarket.companion.mixin;

import net.blackmarket.companion.life.Bond100;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Restores Bond 100 endless food items (e.g. Chef's Endless Golden Carrot) directly as the
 * return value of ItemStack.finishUsingItem — works identically in mainhand and offhand.
 */
@Mixin(ItemStack.class)
public abstract class Bond100EatMixin {
	@Unique private ItemStack bmcompanion$bond100Copy = ItemStack.EMPTY;

	@Inject(method = "finishUsingItem", at = @At("HEAD"))
	private void bmcompanion$bond100Capture(Level level, LivingEntity entity, CallbackInfoReturnable<ItemStack> cir) {
		ItemStack self = (ItemStack) (Object) this;
		if ("chef".equals(Bond100.keyOf(self))) {
			bmcompanion$bond100Copy = self.copyWithCount(1);
		} else {
			bmcompanion$bond100Copy = ItemStack.EMPTY;
		}
	}

	@Inject(method = "finishUsingItem", at = @At("RETURN"), cancellable = true)
	private void bmcompanion$bond100Restore(Level level, LivingEntity entity, CallbackInfoReturnable<ItemStack> cir) {
		if (!bmcompanion$bond100Copy.isEmpty()) {
			ItemStack kept = bmcompanion$bond100Copy;
			bmcompanion$bond100Copy = ItemStack.EMPTY;
			cir.setReturnValue(kept);
		}
	}
}
