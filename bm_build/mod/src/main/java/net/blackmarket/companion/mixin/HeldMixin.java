package net.blackmarket.companion.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 6.3 (life/Axiom): ridden, in the air, or in the middle of a blow, it has no ideas of its own: "Pls stop him from walking when I'm mounted on him" */
@Mixin(Mob.class)
public abstract class HeldMixin {
	@Inject(method = "serverAiStep", at = @At("HEAD"), cancellable = true)
	private void bmcompanion$held(CallbackInfo ci) { Mob m = (Mob) (Object) this; if (net.blackmarket.companion.life.Axiom.held(m)) { m.setZza(0); m.setXxa(0); m.setYya(0); m.setSpeed(0); ci.cancel(); } }
}
