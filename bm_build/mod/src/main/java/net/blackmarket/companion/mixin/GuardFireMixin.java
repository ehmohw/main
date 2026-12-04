package net.blackmarket.companion.mixin;

import net.blackmarket.companion.guard.Guard;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FireBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 3.2l (Guard): fire (a blaze's, a ghast's, a lightning strike's) doesn't burn a protected place's blocks away. */
@Mixin(FireBlock.class)
public abstract class GuardFireMixin {
	@Inject(method = "checkBurnOut", at = @At("HEAD"), cancellable = true)
	private void bm$burn(Level level, BlockPos pos, int chance, RandomSource rnd, int age, CallbackInfo ci) {
		if (Guard.ground(level, pos)) ci.cancel();
	}
}
