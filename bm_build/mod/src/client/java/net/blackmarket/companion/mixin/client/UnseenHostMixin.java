package net.blackmarket.companion.mixin.client;

import net.blackmarket.companion.body.ClientBodies;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 6.3, the owner: "i see an invisible dog under axiom as i fly": whatever you're riding is drawn whether or not it's been asked for (HideHostMixin was never asked), and one on your side is drawn as a ghost of itself. A body under a model is nothing at all */
@Mixin(LivingEntityRenderer.class)
public abstract class UnseenHostMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V", at = @At("TAIL"))
	private void bm$unseen(LivingEntity e, LivingEntityRenderState s, float pt, CallbackInfo ci) { if (ClientBodies.host(e) || e instanceof net.minecraft.world.entity.TamableAnimal && e.isInvisible()) { s.isInvisible = true; s.isInvisibleToPlayer = true; s.shadowPieces.clear(); } }
}
