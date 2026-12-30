package net.blackmarket.companion.mixin;

import net.minecraft.world.entity.animal.wolf.Wolf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 6.2, the owner, of a film of the Lightbringer in the rain: "the wet particles that shake off indicate an invisible host". There's a wolf under most of them (so that a world opens without the mod); it's never to be seen being one: it's never wet, so it never shakes itself dry */
@Mixin(Wolf.class)
public abstract class DryHostMixin {
	@Shadow private boolean isWet;
	@Inject(method = "aiStep", at = @At("HEAD"))
	private void bmcompanion$dry(CallbackInfo ci) { Wolf w = (Wolf) (Object) this; if (this.isWet && !w.level().isClientSide()) for (String t : w.entityTags()) if (t.startsWith("bm.")) { this.isWet = false; return; } }
}
