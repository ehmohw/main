package net.blackmarket.companion.mixin.client;

import net.blackmarket.companion.life.Carried;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 4.4, the owner: "When I fly with Emma, I can see I'm mounted on an invisible cat": somebody she's carrying isn't sat on anything (life/Carried) */
@Mixin(AvatarRenderer.class)
public abstract class CarriedPoseMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
	private void bm$carried(Avatar e, AvatarRenderState s, float pt, CallbackInfo ci) { Carried.look(e, s, pt); }
}
