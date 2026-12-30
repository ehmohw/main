package net.blackmarket.companion.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.world.entity.TamableAnimal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 6.4: riding a big follower up a cliff puts your eyes in the rock for a moment: the screen doesn't go black for it */
@Mixin(ScreenEffectRenderer.class)
public abstract class HeadInRockMixin {
	@Inject(method = "submitBlockSprite", at = @At("HEAD"), cancellable = true)
	private static void bmcompanion$seeOut(CallbackInfo ci) { var p = Minecraft.getInstance().player; if (p != null && p.getVehicle() instanceof TamableAnimal f && f.isInvisible()) ci.cancel(); }
}
