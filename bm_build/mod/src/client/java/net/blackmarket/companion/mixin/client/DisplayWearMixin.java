package net.blackmarket.companion.mixin.client;

import net.blackmarket.companion.body.ClientBodies;
import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 3.2j: a Champion's medal or regalia is drawn in its bone's pose, at the bone's point in it (ClientBodies.boneOf) */
@Mixin(Display.class)
public class DisplayWearMixin {
	@Shadow private Display.RenderState renderState;

	// (only the bone's pose: the piece keeps its own light, shadow and glow - a second shadow under the follower would show)
	@Inject(method = "renderState", at = @At("HEAD"), cancellable = true)
	private void bm$wornState(CallbackInfoReturnable<Display.RenderState> cir) {
		Display bone = ClientBodies.boneOf((Display) (Object) this);
		Display.RenderState own = this.renderState, b = bone == null ? null : bone.renderState();
		if (own != null && b != null)
			cir.setReturnValue(new Display.RenderState(ClientBodies.fitted((Display) (Object) this, b.transformation()), own.billboardConstraints(), own.brightnessOverride(),
				own.shadowRadius(), own.shadowStrength(), own.glowColorOverride()));
	}

	@Inject(method = "calculateInterpolationProgress", at = @At("HEAD"), cancellable = true)
	private void bm$wornProgress(float pt, CallbackInfoReturnable<Float> cir) {
		Display bone = ClientBodies.boneOf((Display) (Object) this);
		if (bone != null) cir.setReturnValue(bone.calculateInterpolationProgress(pt));
	}
}
