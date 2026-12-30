package net.blackmarket.companion.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.blackmarket.companion.Followers;
import net.blackmarket.companion.body.FollowerAI;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.phys.Vec3;

/** ...and while it's behind, it hurries: the further back, the faster (up to 1.8x its walk), easing off as it closes in.
 *  When 2+ pack followers follow the same owner, each paths to its own formation slot behind the owner so they don't walk inside one another. */
@Mixin(FollowOwnerGoal.class)
public abstract class FollowOwnerGoalMixin {
	@Shadow @Final private TamableAnimal tamable;
	@Shadow private LivingEntity owner;
	@Shadow @Final private PathNavigation navigation;
	@Shadow @Final private double speedModifier;

	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ai/navigation/PathNavigation;moveTo(Lnet/minecraft/world/entity/Entity;D)Z"))
	private boolean bmcompanion$formation(PathNavigation nav, Entity target, double speed, Operation<Boolean> orig) {
		if (owner != null && Followers.isPackFollower(tamable) && tamable.level() instanceof ServerLevel level) {
			Vec3 slot = FollowerAI.formationSpot(level, tamable, owner);
			if (slot != null && nav.moveTo(slot.x, slot.y, slot.z, speed)) return true;
		}
		return orig.call(nav, target, speed);
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private void bmcompanion$hurry(CallbackInfo ci) {
		if (owner == null || !Followers.isPackFollower(tamable)) return;
		double d = tamable.distanceTo(owner);
		double k = 1.0 + Math.max(0, Math.min(1.1, (d - 4.0) / 8.0));
		navigation.setSpeedModifier(speedModifier * k);
	}

	/** 6.4b, the owner, of Mega Axiom: "he constantly walks into me": he doesn't shuffle up for every step you take */
	@Inject(method = "canUse", at = @At("RETURN"), cancellable = true)
	private void bmcompanion$berth(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) { if (cir.getReturnValue() && tamable.getOwner() != null && net.blackmarket.companion.life.Grip.mega(tamable) && tamable.distanceTo(tamable.getOwner()) < 9.5) cir.setReturnValue(false); }

	/** 4.4: a big one stops where its body isn't round you */
	@Inject(method = "canContinueToUse", at = @At("RETURN"), cancellable = true)
	private void bmcompanion$room(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValue() && owner != null && Followers.isPackFollower(tamable) && net.blackmarket.companion.life.March.wide(tamable) > 0.9 && tamable.distanceTo(owner) < net.blackmarket.companion.life.March.near(tamable)) cir.setReturnValue(false);
	}

	/** At home its owner's a stand nobody sees (life/Rooms), and following it was most of the gliding about: whatever they were at held them to it, and this walked them back to the stand, a tick of each. (The room has its own tether) */
	@Inject(method = { "canUse", "canContinueToUse" }, at = @At("HEAD"), cancellable = true)
	private void bmcompanion$home(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) { if (tamable.entityTags().contains("bm.rmpet") || net.blackmarket.companion.life.Life.still(tamable)) cir.setReturnValue(false); }
}
