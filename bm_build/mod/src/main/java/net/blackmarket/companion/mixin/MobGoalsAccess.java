package net.blackmarket.companion.mixin;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 3.2n: a mob's goals, for the followers' own AI (body/FollowerAI) */
@Mixin(Mob.class)
public interface MobGoalsAccess {
	@Accessor("goalSelector") GoalSelector bm$goals();
	@Accessor("targetSelector") GoalSelector bm$targets();
}
