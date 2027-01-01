package net.blackmarket.companion.mixin;

import net.blackmarket.companion.life.Duel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.wolf.Wolf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 8.2s: Stops right-clicking a Wolf follower during an active Dread Shadow / Elite Vorn battle
 * before vanilla mobInteract clears navigation and combat target, while still allowing feeding and standing up.
 */
@Mixin(Wolf.class)
public abstract class WolfDuelSitMixin {
	@Inject(
		method = "mobInteract",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/wolf/Wolf;setOrderedToSit(Z)V"),
		cancellable = true
	)
	private void bmcompanion$blockWolfDuelSit(CallbackInfoReturnable<InteractionResult> cir) {
		Wolf self = (Wolf) (Object) this;
		if (!self.level().isClientSide() && !self.isOrderedToSit() && Duel.blockSit(self)) {
			cir.setReturnValue(InteractionResult.PASS);
		}
	}
}
