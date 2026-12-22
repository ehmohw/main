package net.blackmarket.companion.mixin;

import net.blackmarket.companion.life.Perils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.warden.WardenSpawnTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.OptionalInt;

/** 3.6g: a shrieker you set off, and how near it's brought the warden (life/Perils) */
@Mixin(WardenSpawnTracker.class)
public abstract class ShriekMixin {
	@Inject(method = "tryWarn", at = @At("RETURN"))
	private static void bmcompanion$heard(ServerLevel level, BlockPos pos, ServerPlayer p, CallbackInfoReturnable<OptionalInt> cir) {
		OptionalInt n = cir.getReturnValue();
		if (p != null && n != null && n.isPresent()) Perils.shriek(p, n.getAsInt());
	}
}
