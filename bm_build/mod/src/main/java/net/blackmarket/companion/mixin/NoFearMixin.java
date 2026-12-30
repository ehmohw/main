package net.blackmarket.companion.mixin;

import net.blackmarket.companion.Followers;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.monster.Enemy;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 6.9, the owner: "Dread skeletons refuse to fight some followers, I assume bc of invisible wolf mounts?" Just so: every skeleton runs from a wolf, and there's one under most followers. Not from those: a real wolf still sees them off */
@Mixin(AvoidEntityGoal.class)
public abstract class NoFearMixin {
	@Shadow @Final protected PathfinderMob mob;
	@Shadow protected LivingEntity toAvoid;
	@Inject(method = "canUse", at = @At("RETURN"), cancellable = true)
	private void bmcompanion$brave(CallbackInfoReturnable<Boolean> cir) { if (cir.getReturnValue() && mob instanceof Enemy && toAvoid instanceof net.minecraft.world.entity.animal.wolf.Wolf && Followers.isPackFollower(toAvoid)) { toAvoid = null; cir.setReturnValue(false); } }
}
