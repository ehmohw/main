package net.blackmarket.companion.mixin;

import net.blackmarket.companion.life.Duel;
import net.minecraft.world.entity.TamableAnimal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 8.2s: Prevents followers from being sat down during an active Dread Shadow or Elite Vorn battle
 * (covers both direct setOrderedToSit calls and mcfunction NBT Sitting:1b modifications).
 * Standing up an already-sitting follower is still permitted, and dying/fleeing/winning unlocks immediately.
 */
@Mixin(TamableAnimal.class)
public abstract class DuelSitMixin {
	@Shadow private boolean orderedToSit;
	@Shadow public abstract void setInSittingPose(boolean sitting);
	@Unique private boolean bm$wasOrderedToSit;

	@Inject(method = "setOrderedToSit", at = @At("HEAD"), cancellable = true)
	private void bmcompanion$blockDuelSit(boolean orderedToSit, CallbackInfo ci) {
		if (orderedToSit && Duel.blockSit((TamableAnimal) (Object) this)) {
			ci.cancel();
		}
	}

	@Inject(method = "readAdditionalSaveData", at = @At("HEAD"))
	private void bmcompanion$rememberSit(CallbackInfo ci) {
		this.bm$wasOrderedToSit = this.orderedToSit;
	}

	@Inject(method = "readAdditionalSaveData", at = @At("RETURN"))
	private void bmcompanion$blockNbtDuelSit(CallbackInfo ci) {
		TamableAnimal self = (TamableAnimal) (Object) this;
		if (self.tickCount > 0 && !this.bm$wasOrderedToSit && this.orderedToSit && Duel.blockSit(self)) {
			this.orderedToSit = false;
			this.setInSittingPose(false);
		}
	}
}
