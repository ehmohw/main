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
public abstract class HeadroomMixin extends net.minecraft.world.level.pathfinder.NodeEvaluator {
	/** (life/Headroom.panel) to the game every trapdoor's a gap: a wall of open ones was a way through, and a follower walked at it with the door right there beside it */
	@Inject(method = "getNeighbors", at = @At("RETURN"), cancellable = true)
	private void bmcompanion$panels(net.minecraft.world.level.pathfinder.Node[] out, net.minecraft.world.level.pathfinder.Node from, CallbackInfoReturnable<Integer> cir) {
		if (this.mob == null || !(this.mob instanceof net.minecraft.world.entity.TamableAnimal f) || !net.blackmarket.companion.Followers.isPackFollower(f)) return;
		int n = cir.getReturnValueI(), k = 0;
		for (int i = 0; i < n; i++) if (!Headroom.panel(f.level(), from.x, from.y, from.z, out[i].x, out[i].y, out[i].z)) out[k++] = out[i];
		if (k != n) cir.setReturnValue(k);
	}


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
