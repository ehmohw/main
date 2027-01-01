package net.blackmarket.companion.mixin.client;

import net.blackmarket.companion.life.DuelAmbienceClient;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 8.2r: Applies subtle, non-conflicting atmospheric fog tinting during Dread Shadow and Elite Vorn duels.
 * Yields automatically to Darkness/Blindness, water/lava/powder-snow fog, and never widens tighter fog.
 */
@Mixin(FogRenderer.class)
public abstract class DuelFogMixin {
	@Inject(method = "setupFog", at = @At("RETURN"))
	private void bm$duelFog(Camera camera, int renderDistance, DeltaTracker deltaTracker, float darkenWorldAmount,
			ClientLevel level, boolean isFoggy, CallbackInfoReturnable<FogData> cir) {
		DuelAmbienceClient.applyFog(cir.getReturnValue(), camera, level);
	}
}
