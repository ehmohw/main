package net.blackmarket.companion.mixin;

import net.blackmarket.companion.life.Bond100;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Makes dropped Bond 100 heirloom items indestructible (fire, lava, cactus, explosions, lightning). */
@Mixin(ItemEntity.class)
public abstract class Bond100ItemEntityMixin {
	@Shadow public abstract ItemStack getItem();

	@Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
	private void bmcompanion$protectBond100Item(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
		if (Bond100.is(getItem())) {
			cir.setReturnValue(false);
		}
	}
}
