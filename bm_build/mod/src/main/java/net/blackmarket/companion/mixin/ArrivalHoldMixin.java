package net.blackmarket.companion.mixin;

import net.blackmarket.companion.life.Arrivals;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 3.4t: a called follower's new parts aren't sent to players until the walk-in has set them down, whole (life/Arrivals.hold). */
@Mixin(ChunkMap.class)
public class ArrivalHoldMixin {
	@Inject(method = "addEntity", at = @At("HEAD"), cancellable = true)
	private void bm$hold(Entity e, CallbackInfo ci) {
		if (Arrivals.hold(e)) ci.cancel();
	}

	@Inject(method = "removeEntity", at = @At("HEAD"))
	private void bm$letGo(Entity e, CallbackInfo ci) { Arrivals.letGo(e); }
}
