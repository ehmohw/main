package net.blackmarket.companion.mixin;

import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 3.2l: max health past 1024 - vanilla stops it there, which capped the hard bosses' party scaling and left a staged death no
 * room for its buffer. Up to a million with the mod. Without it, a saved boss above 1024 is simply held at 1024 again.
 */
@Mixin(RangedAttribute.class)
public abstract class MaxHealthMixin {
	@Inject(method = "sanitizeValue", at = @At("HEAD"), cancellable = true)
	private void bm$roomier(double v, CallbackInfoReturnable<Double> cir) {
		if (!"attribute.name.max_health".equals(((Attribute) (Object) this).getDescriptionId())) return;
		cir.setReturnValue(Double.isNaN(v) ? 1.0 : Math.max(1.0, Math.min(1_000_000.0, v)));
	}
}
