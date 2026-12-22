package net.blackmarket.companion.mixin;

import net.blackmarket.companion.Followers;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 3.5t, the owner: "a wolf sometimes flashes when followers are summoned and despawned quickly". A follower's body is an
 * invisible wolf or cat, and the game works out "invisible" from its effects a tick after it arrives - and drops every effect
 * as it dies, so a follower going home showed its wolf for the moment that took. A follower's body is never worked out visible.
 * (The flag only: its effect still runs out by itself with the mod gone, so the world shows it as a plain mob then.)
 */
@Mixin(LivingEntity.class)
public abstract class HostUnseenMixin {
	@Inject(method = "updateInvisibilityStatus", at = @At("RETURN"))
	private void bm$unseen(CallbackInfo ci) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (!self.isInvisible() && !self.level().isClientSide() && Followers.isPackFollower(self)) self.setInvisible(true);
	}
}
