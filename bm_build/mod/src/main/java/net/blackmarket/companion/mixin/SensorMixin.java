package net.blackmarket.companion.mixin;

import net.blackmarket.companion.life.Perils;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.SculkSensorBlockEntity;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.vibrations.VibrationSystem;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 3.6g: followers don't set off sculk sensors - neither by the noise they make, nor by treading on one */
@Mixin(VibrationSystem.Listener.class)
public abstract class SensorMixin {
	@Shadow @Final private VibrationSystem system;

	@Inject(method = "handleGameEvent", at = @At("HEAD"), cancellable = true)
	private void bmcompanion$soft(ServerLevel level, Holder<GameEvent> event, GameEvent.Context ctx, Vec3 at, CallbackInfoReturnable<Boolean> cir) {
		if (system instanceof SculkSensorBlockEntity && ctx.sourceEntity() != null && Perils.soft(ctx.sourceEntity())) cir.setReturnValue(false);
	}

	@Inject(method = "forceScheduleVibration", at = @At("HEAD"), cancellable = true)
	private void bmcompanion$tread(ServerLevel level, Holder<GameEvent> event, GameEvent.Context ctx, Vec3 at, CallbackInfo ci) {
		if (system instanceof SculkSensorBlockEntity && ctx.sourceEntity() != null && Perils.soft(ctx.sourceEntity())) ci.cancel();
	}
}
