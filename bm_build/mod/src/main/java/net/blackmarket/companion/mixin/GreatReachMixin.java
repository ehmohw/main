package net.blackmarket.companion.mixin;

import net.blackmarket.companion.life.Grip;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 6.4b, the owner: "I. Can't. Pet. Mega. Axiom!!": his click box is the size of a dog, up in the middle of him; he isn't. (Asked of an entity by the client, before it so much as sends the click) */
@Mixin(Player.class)
public abstract class GreatReachMixin {
	@Inject(method = "isWithinEntityInteractionRange(Lnet/minecraft/world/entity/Entity;D)Z", at = @At("RETURN"), cancellable = true)
	private void bmcompanion$great(Entity e, double more, CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValue()) return; Entity h = e.getVehicle() != null ? e.getVehicle() : e; if (Grip.mega(h) && h.distanceTo((Entity) (Object) this) < 7) cir.setReturnValue(true);
	}
}
