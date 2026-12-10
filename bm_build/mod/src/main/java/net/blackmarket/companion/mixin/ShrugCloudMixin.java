package net.blackmarket.companion.mixin;

import net.blackmarket.companion.boss.Shrug;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** 3.3c (Shrug): a lingering potion's cloud on a boss (each touch of the cloud, cut short: it holds only while it stands in it). */
@Mixin(AreaEffectCloud.class)
public abstract class ShrugCloudMixin {
	@Redirect(method = "serverTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z"))
	private boolean bm$shrug(LivingEntity t, MobEffectInstance in, Entity src) { return t.addEffect(Shrug.cut(t, in, src), src); }
}
