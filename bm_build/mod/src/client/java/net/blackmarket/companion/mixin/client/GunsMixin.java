package net.blackmarket.companion.mixin.client;

import net.blackmarket.companion.BMCompanionClient;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 6.5: on Axiom's back the right button fires his guns (BMCompanionClient.fire), and doesn't open the chest you're looking at as well */
@Mixin(Minecraft.class)
public abstract class GunsMixin {
	@Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
	private void bmcompanion$guns(CallbackInfo ci) { if (BMCompanionClient.guns((Minecraft) (Object) this)) ci.cancel(); }
}
