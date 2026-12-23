package net.blackmarket.companion.mixin;

import net.blackmarket.companion.life.Handover;
import net.minecraft.server.commands.PlaySoundCommand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 3.7j (life/Handover): somebody at home who comes along with you, or stays behind, makes no entrance */
@Mixin(PlaySoundCommand.class)
public abstract class PlaySoundHushMixin {
	@Inject(method = "playSound", at = @At("HEAD"), cancellable = true)
	private static void bm$hush(CallbackInfoReturnable<Integer> cir) { if (Handover.hushed()) cir.setReturnValue(0); }
}
