package net.blackmarket.companion.mixin;

import net.blackmarket.companion.guard.Guard;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

/** 3.2l (Guard): an explosion breaks (and sets alight) nothing of a protected place - a creeper's, TNT's, a ghast's, a boss's. */
@Mixin(ServerExplosion.class)
public abstract class GuardBlastMixin {
	@Shadow @Final private ServerLevel level;
	@Shadow @Final private Vec3 center;

	@Inject(method = "calculateExplodedPositions", at = @At("RETURN"), cancellable = true)
	private void bm$spare(CallbackInfoReturnable<List<BlockPos>> cir) {
		List<BlockPos> all = cir.getReturnValue();
		if (all == null || all.isEmpty() || !Guard.near(level, center)) return;
		List<BlockPos> left = new ArrayList<>(all.size());
		for (BlockPos p : all) if (!Guard.ground(level, p)) left.add(p);
		if (left.size() != all.size()) cir.setReturnValue(left);
	}
}
