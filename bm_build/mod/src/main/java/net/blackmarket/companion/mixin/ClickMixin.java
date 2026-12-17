package net.blackmarket.companion.mixin;

import net.blackmarket.companion.body.Clicks;
import net.minecraft.world.entity.Interaction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 3.4n: an interaction's click data changed (a click, a punch, or its data set from outside) - Clicks answers it next tick */
@Mixin(Interaction.class)
public abstract class ClickMixin {
	@Inject(method = "interact", at = @At("RETURN"))
	private void bmcompanion$use(CallbackInfoReturnable<?> cir) { Clicks.touched((Interaction) (Object) this); }

	@Inject(method = "skipAttackInteraction", at = @At("RETURN"))
	private void bmcompanion$hit(CallbackInfoReturnable<Boolean> cir) { Clicks.touched((Interaction) (Object) this); }

	@Inject(method = "readAdditionalSaveData", at = @At("RETURN"))
	private void bmcompanion$read(CallbackInfo ci) { Clicks.touched((Interaction) (Object) this); }
}
