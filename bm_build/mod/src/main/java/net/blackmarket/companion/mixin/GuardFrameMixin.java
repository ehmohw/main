package net.blackmarket.companion.mixin;

import net.blackmarket.companion.guard.Guard;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.BlockAttachedEntity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 3.2l (Guard): a protected place's item frames and paintings outlast a blast or a mob. */
@Mixin({BlockAttachedEntity.class, ItemFrame.class})
public abstract class GuardFrameMixin {
	@Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
	private void bm$frame(ServerLevel level, DamageSource src, float amount, CallbackInfoReturnable<Boolean> cir) {
		Entity by = src.getEntity();
		boolean mob = by != null && !(by instanceof Player);
		if ((src.is(DamageTypeTags.IS_EXPLOSION) || mob) && Guard.ground(level, ((Entity) (Object) this).blockPosition())) cir.setReturnValue(false);
	}
}
