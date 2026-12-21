package net.blackmarket.companion.mixin;

import net.blackmarket.companion.body.Glue;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.BooleanSupplier;

/**
 * 3.5i: Run Places, Glue, and Honours regalia right before ChunkMap.sendEntityChanges() inside ServerLevel.tick().
 * Previously these ran on END_SERVER_TICK (after sendEntityChanges() had already sent the tick's packets), which sent
 * each custom mob's root part at the new tick's yaw while its limbs/head/tail were still at the previous tick's yaw
 * and positions — tearing models like Bender apart whenever they turned or moved.
 */
@Mixin(ServerLevel.class)
public abstract class SyncBodiesMixin {
	@Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ChunkMap;sendEntityChanges()V"))
	private void bmcompanion$beforeSendEntityChanges(BooleanSupplier haveTime, CallbackInfo ci) {
		Glue.beforeSend((ServerLevel) (Object) this);
	}
}
