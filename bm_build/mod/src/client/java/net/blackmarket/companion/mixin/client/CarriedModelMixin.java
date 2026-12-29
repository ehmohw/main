package net.blackmarket.companion.mixin.client;

import net.blackmarket.companion.life.Carried;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** ...and how they hang (life/Carried) */
@Mixin(PlayerModel.class)
public abstract class CarriedModelMixin {
	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
	private void bm$hang(AvatarRenderState s, CallbackInfo ci) { Carried.pose((PlayerModel) (Object) this, s); }
}
