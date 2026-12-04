package net.blackmarket.companion.mixin;

import net.blackmarket.companion.guard.Guard;
import net.minecraft.world.entity.monster.Enderman;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 3.2l (Guard): an enderman near a protected place takes no block (and puts none down there - GuardEndermanPlaceMixin). */
@Mixin(targets = "net.minecraft.world.entity.monster.Enderman$EndermanTakeBlockGoal")
public abstract class GuardEndermanMixin {
	@Shadow @Final private Enderman enderman;

	@Inject(method = "canUse", at = @At("RETURN"), cancellable = true)
	private void bm$take(CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ() && Guard.near(enderman.level(), enderman.position())) cir.setReturnValue(false);
	}
}
