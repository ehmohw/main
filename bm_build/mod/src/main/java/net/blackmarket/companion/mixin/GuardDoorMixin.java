package net.blackmarket.companion.mixin;

import net.blackmarket.companion.guard.Guard;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.BreakDoorGoal;
import net.minecraft.world.entity.ai.goal.DoorInteractGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 3.2l (Guard): a zombie doesn't break down a protected place's door. */
@Mixin(BreakDoorGoal.class)
public abstract class GuardDoorMixin {
	@Inject(method = {"canUse", "canContinueToUse"}, at = @At("RETURN"), cancellable = true)
	private void bm$door(CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValueZ()) return;
		DoorGoalAccess g = (DoorGoalAccess) (Object) this;
		Mob m = g.bm$mob();
		BlockPos d = g.bm$doorPos();
		if (m != null && d != null && Guard.ground(m.level(), d) || m != null && net.blackmarket.companion.life.Latch.kept(m)) cir.setReturnValue(false);
	}
}
