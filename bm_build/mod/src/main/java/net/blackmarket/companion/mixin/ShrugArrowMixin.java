package net.blackmarket.companion.mixin;

import net.blackmarket.companion.boss.Shrug;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** 3.3c (Shrug): a tipped arrow in a boss (the effects go on in doPostHurtEffects' lambda). */
@Mixin(Arrow.class)
public abstract class ShrugArrowMixin {
	@Redirect(method = "lambda$doPostHurtEffects$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z"))
	private static boolean bm$shrug(LivingEntity t, MobEffectInstance in, Entity src) { return t.addEffect(Shrug.cut(t, in, src), src); }
}
