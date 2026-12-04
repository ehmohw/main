package net.blackmarket.companion.mixin;

import net.blackmarket.companion.guard.Guard;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 3.2l (Guard): no mob breaks a block of a protected place (the Wither, a ravager, silverfish - any block a mob destroys). */
@Mixin(Level.class)
public abstract class GuardMobMixin {
	@Inject(method = "destroyBlock(Lnet/minecraft/core/BlockPos;ZLnet/minecraft/world/entity/Entity;I)Z", at = @At("HEAD"), cancellable = true)
	private void bm$mob(BlockPos pos, boolean drop, Entity by, int depth, CallbackInfoReturnable<Boolean> cir) {
		Level l = (Level) (Object) this;
		if (by != null && !(by instanceof Player) && !l.isClientSide() && Guard.ground(l, pos)) cir.setReturnValue(false);
	}
}
