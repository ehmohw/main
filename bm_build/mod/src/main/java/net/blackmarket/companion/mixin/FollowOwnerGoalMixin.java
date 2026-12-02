package net.blackmarket.companion.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.blackmarket.companion.Followers;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;

/** ...and while it's behind, it hurries: the further back, the faster (up to 1.8x its walk), easing off as it closes in. */
@Mixin(FollowOwnerGoal.class)
public abstract class FollowOwnerGoalMixin {
	@Shadow @Final private TamableAnimal tamable;
	@Shadow private LivingEntity owner;
	@Shadow @Final private PathNavigation navigation;
	@Shadow @Final private double speedModifier;

	@Inject(method = "tick", at = @At("TAIL"))
	private void bmcompanion$hurry(CallbackInfo ci) {
		if (owner == null || !Followers.isPackFollower(tamable)) return;
		double d = tamable.distanceTo(owner);
		double k = d > 6.0 ? 1.0 + Math.min(0.8, (d - 6.0) / 10.0) : 1.0;
		navigation.setSpeedModifier(speedModifier * k);
	}
}
