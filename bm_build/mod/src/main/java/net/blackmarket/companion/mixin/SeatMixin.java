package net.blackmarket.companion.mixin;

import net.blackmarket.companion.life.Mounts;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 6.0 (life/Mounts, life/Axiom): where you sit on Axiom's roof and Omega's shoulder; and Axiom hanging in the air is something to stand on (an interaction named "bm.deck": nobody sees its name) */
@Mixin(Entity.class)
public abstract class SeatMixin {
	@Inject(method = "getPassengerAttachmentPoint", at = @At("HEAD"), cancellable = true)
	private void bmcompanion$seat(Entity rider, EntityDimensions d, float scale, CallbackInfoReturnable<Vec3> cir) { Vec3 v = Mounts.seat((Entity) (Object) this, rider); if (v != null) cir.setReturnValue(v); }
	@Inject(method = "canBeCollidedWith", at = @At("HEAD"), cancellable = true)
	private void bmcompanion$deck(Entity by, CallbackInfoReturnable<Boolean> cir) { if ((Object) this instanceof Interaction i && i.getCustomName() != null && "bm.deck".equals(i.getCustomName().getString())) cir.setReturnValue(true); }
}
