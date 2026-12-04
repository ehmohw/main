package net.blackmarket.companion.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.DoorInteractGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(DoorInteractGoal.class)
public interface DoorGoalAccess {
	@Accessor("mob") Mob bm$mob();
	@Accessor("doorPos") BlockPos bm$doorPos();
}
