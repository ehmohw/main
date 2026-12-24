package net.blackmarket.companion.mixin;

import net.blackmarket.companion.life.Bells;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BellBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 3.7o: a bell that's rung, by whoever or whatever, wakes followers who are asleep within hearing of it (life/Nests.rang) */
@Mixin(BellBlock.class)
public class BellMixin {
	@Inject(method = "attemptToRing(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z", at = @At("RETURN"))
	private void bm$rang(Entity by, Level level, BlockPos at, Direction d, CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValue() && level instanceof ServerLevel lv) Bells.rang(lv, at);
	}
}
