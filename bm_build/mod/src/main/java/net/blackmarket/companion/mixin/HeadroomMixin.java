package net.blackmarket.companion.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.blackmarket.companion.life.Headroom;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

/** A follower as tall as a player doesn't path through a gap a cat would (life/Headroom). */
@Mixin(WalkNodeEvaluator.class)
public abstract class HeadroomMixin {
	@Inject(method = "getPathTypeOfMob", at = @At("RETURN"), cancellable = true)
	private void bmcompanion$head(PathfindingContext c, int x, int y, int z, Mob mob, CallbackInfoReturnable<PathType> cir) {
		// (life/Latch: a gate's a way through to somebody at home, or a door isn't)
		int way = net.blackmarket.companion.life.Latch.through(mob, c.getBlockState(new net.minecraft.core.BlockPos(x, y, z)));
		if (way != 0) { cir.setReturnValue(way > 0 ? PathType.WALKABLE_DOOR : PathType.BLOCKED); return; }
		float h = Headroom.of(mob);
		if (h <= 1 || cir.getReturnValue() == PathType.BLOCKED || cir.getReturnValue() == PathType.OPEN) return;
		if (Headroom.low(c.level(), x, y, z, h)) cir.setReturnValue(PathType.BLOCKED);
	}
}
