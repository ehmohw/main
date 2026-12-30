package net.blackmarket.companion.mixin.client;

import net.blackmarket.companion.life.Bubbles;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 6.6: once a frame, whatever's on the screen: the HUD isn't drawn with F1 on, and the songs stopped with it */
@Mixin(Minecraft.class)
public abstract class FrameMixin {
	@Inject(method = "runTick", at = @At("TAIL"))
	private void bmcompanion$frame(boolean advance, CallbackInfo ci) { Bubbles.frame(); }
}
