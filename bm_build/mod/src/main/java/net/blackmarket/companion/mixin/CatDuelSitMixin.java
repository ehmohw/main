package net.blackmarket.companion.mixin;

import net.blackmarket.companion.life.Duel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.feline.Cat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 8.2s: Stops right-clicking a Cat follower (Emma, Henry, Nia, etc.) during an active Dread Shadow / Elite Vorn
 * battle from sitting them down or swallowing offhand/mainhand item uses.
 */
@Mixin(Cat.class)
public abstract class CatDuelSitMixin {
	@Inject(
		method = "mobInteract",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/feline/Cat;setOrderedToSit(Z)V"),
		cancellable = true
	)
	private void bmcompanion$blockCatDuelSit(CallbackInfoReturnable<InteractionResult> cir) {
		Cat self = (Cat) (Object) this;
		if (!self.level().isClientSide() && !self.isOrderedToSit() && Duel.blockSit(self)) {
			cir.setReturnValue(InteractionResult.PASS);
		}
	}
}
