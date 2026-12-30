package net.blackmarket.companion.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.blackmarket.companion.life.Stomp;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 6.3 (life/Stomp): whoever's riding Axiom goes over with him */
@Mixin(AvatarRenderer.class)
public abstract class RiderTurnMixin {
	@Inject(method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V", at = @At("HEAD"))
	private void bm$over(AvatarRenderState s, PoseStack st, float yaw, float scale, CallbackInfo ci) { Stomp.rider(s.id, st); }
}
