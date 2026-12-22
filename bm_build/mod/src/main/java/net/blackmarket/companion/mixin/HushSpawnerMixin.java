package net.blackmarket.companion.mixin;

import net.blackmarket.companion.body.Hush;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BaseSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 3.5y (Hush): a spawner block rests on a Dread Night and near a ward, and goes on where it was afterwards. */
@Mixin(BaseSpawner.class)
public abstract class HushSpawnerMixin {
	@Inject(method = "serverTick", at = @At("HEAD"), cancellable = true)
	private void bm$rest(ServerLevel level, BlockPos pos, CallbackInfo ci) {
		if (Hush.still(level) || Hush.warded(level, pos)) ci.cancel();
	}
}
