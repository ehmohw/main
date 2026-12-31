package net.blackmarket.companion.mixin;

import net.blackmarket.companion.life.Bond100;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.sensing.TemptingSensor;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 8.1c: Brain-based mobs using TemptingSensor also ignore Chef's Endless Golden Carrot.
 */
@Mixin(TemptingSensor.class)
public abstract class Bond100TemptSensorMixin {
	@Inject(method = "isTemptation", at = @At("HEAD"), cancellable = true)
	private void bm$ignoreChefCarrot(PathfinderMob mob, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
		if ("chef".equals(Bond100.keyOf(stack))) {
			cir.setReturnValue(false);
		}
	}
}
