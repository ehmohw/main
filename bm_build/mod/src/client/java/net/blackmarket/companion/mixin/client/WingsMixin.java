package net.blackmarket.companion.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.blackmarket.companion.wear.WearLayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.WingsLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 3.2j: the flat wing layer stands aside on a player whose wings (or tendrils) the mod draws in 3D (WearLayer). */
@Mixin(WingsLayer.class)
public abstract class WingsMixin {
	@Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/HumanoidRenderState;FF)V", at = @At("HEAD"), cancellable = true)
	private void bm$stepAside(PoseStack ps, SubmitNodeCollector out, int light, HumanoidRenderState s, float yRot, float xRot, CallbackInfo ci) {
		if (s instanceof AvatarRenderState && WearLayer.covers(s)) ci.cancel();
	}
}
