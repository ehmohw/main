package net.blackmarket.companion.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.blackmarket.companion.Followers;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;

/**
 * A Black Market follower that falls behind RUNS to catch up instead of snapping to your side: it teleports only when it's far
 * (32 blocks) or truly can't get to you (no path, past vanilla's 12). Without the mod: vanilla's teleport at 12, as always.
 */
@Mixin(TamableAnimal.class)
public abstract class TeleportToOwnerMixin {
	private static final double FAR_SQ = 32.0 * 32.0;
	private static final double VANILLA_SQ = 12.0 * 12.0;

	/** (life/Headroom: nor is it put down in a gap it doesn't fit) */
	@Inject(method = "canTeleportTo", at = @At("RETURN"), cancellable = true)
	private void bmcompanion$head(net.minecraft.core.BlockPos b, CallbackInfoReturnable<Boolean> cir) {
		TamableAnimal self = (TamableAnimal) (Object) this;
		if (cir.getReturnValue() && net.blackmarket.companion.life.Headroom.low(self.level(), b.getX(), b.getY(), b.getZ(), net.blackmarket.companion.life.Headroom.of(self))) cir.setReturnValue(false);
	}

	@Inject(method = "shouldTryTeleportToOwner", at = @At("HEAD"), cancellable = true)
	private void bmcompanion$runFirst(CallbackInfoReturnable<Boolean> cir) {
		TamableAnimal self = (TamableAnimal) (Object) this;
		if (!Followers.isPackFollower(self)) return;
		if (net.blackmarket.companion.body.Crew.post(self) != null) { cir.setReturnValue(false); return; }   // (3.2r: holding its post)
		if (net.blackmarket.companion.body.Crew.stray(self)) { cir.setReturnValue(false); return; }      // (3.2s: a marked stray waits for the twin check)
		if (net.blackmarket.companion.life.Axiom.aloft(self) || net.blackmarket.companion.life.HeroFlight.on(self)) { cir.setReturnValue(false); return; }      // (6.0: flying after you, or being stood on)
		if (net.blackmarket.companion.life.Chase.carried(self)) { cir.setReturnValue(false); return; }      // (3.6n: in Emma's arms)
		LivingEntity owner = self.getOwner();
		if (owner == null) return;
		double d2 = self.distanceToSqr(owner);
		PathNavigation nav = self.getNavigation();
		boolean cantReach = nav.isStuck() || nav.isDone();
		cir.setReturnValue(d2 >= FAR_SQ || (d2 >= VANILLA_SQ && cantReach));
	}
}
