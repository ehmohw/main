package net.blackmarket.companion.mixin;

import net.blackmarket.companion.life.Nulls;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 6.8, the owner: "Nullified can cause night vision to flicker on and off rapidly if a follower or item is trying to grant it while nullify clears it. In fact, all my buffs flash between active and gone during nullify."
 * The pack takes them off every tick (phase280), and whatever gives them puts them on again. So while it lasts, they don't take. Speed's let through: the pack cancels its push instead, so that the view doesn't jump; and a cutscene's own shelter (Resistance V and up) too.
 */
@Mixin(LivingEntity.class)
public abstract class NullifiedMixin {
	@Inject(method = "canBeAffected", at = @At("HEAD"), cancellable = true)
	private void bmcompanion$null(MobEffectInstance e, CallbackInfoReturnable<Boolean> cir) {
		if ((Object) this instanceof ServerPlayer p && e.is(MobEffects.NIGHT_VISION) && Nulls.dreadNight(p)) { cir.setReturnValue(false); return; }
		if ((Object) this instanceof ServerPlayer q && e.is(MobEffects.DARKNESS) && !Nulls.dark(q, e.getDuration())) { cir.setReturnValue(false); return; }
		if ((Object) this instanceof ServerPlayer p && Nulls.on(p) && e.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL && !e.is(MobEffects.SPEED) && !(e.is(MobEffects.RESISTANCE) && e.getAmplifier() >= 4)) cir.setReturnValue(false);
	}
}
