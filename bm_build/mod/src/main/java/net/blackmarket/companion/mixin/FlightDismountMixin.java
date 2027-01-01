package net.blackmarket.companion.mixin;

import net.blackmarket.companion.life.Mounts;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 8.2k: While flying/riding Axiom (as owner) or carried by Wraithfire Emma, holding Shift descends smoothly
 * instead of ejecting you; pressing Shift + Space dismounts cleanly. All other mounts keep vanilla Shift dismount.
 */
@Mixin(Player.class)
public abstract class FlightDismountMixin {
	@Inject(method = "wantsToStopRiding", at = @At("HEAD"), cancellable = true)
	private void bm$flightDismount(CallbackInfoReturnable<Boolean> cir) {
		if ((Object) this instanceof ServerPlayer sp && Mounts.usesShiftDescent(sp)) {
			var in = sp.getLastClientInput();
			cir.setReturnValue(in.shift() && in.jump());
		}
	}
}
