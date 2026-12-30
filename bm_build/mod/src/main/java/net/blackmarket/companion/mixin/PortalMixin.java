package net.blackmarket.companion.mixin;

import net.blackmarket.companion.Followers;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 6.3, the owner: "Active followers can go into nether portals (and probably end portals too) ... They don't need to go thru unless the player does": they're brought along when you go. One you're riding goes with you on it */
@Mixin(Entity.class)
public abstract class PortalMixin {
	@Inject(method = "canUsePortal", at = @At("HEAD"), cancellable = true)
	private void bmcompanion$portal(boolean riders, CallbackInfoReturnable<Boolean> cir) {
		Entity e = (Entity) (Object) this; if (e instanceof Player || e.level().isClientSide()) return;
		if (Followers.isPackFollower(e) || e.entityTags().contains("bm.ffpet") || e instanceof net.minecraft.world.entity.Display) { for (Entity r : e.getPassengers()) if (r instanceof Player) return; cir.setReturnValue(false); }
	}
}
