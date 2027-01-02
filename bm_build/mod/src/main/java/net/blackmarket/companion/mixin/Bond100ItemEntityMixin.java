package net.blackmarket.companion.mixin;

import net.blackmarket.companion.life.Bond100;
import net.blackmarket.companion.life.Tethers;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Makes dropped Bond 100 heirlooms and ALL follower items immune to fire, lava, explosions, and cactus. */
@Mixin(ItemEntity.class)
public abstract class Bond100ItemEntityMixin {
	@Shadow public abstract ItemStack getItem();

	@Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
	private void bmcompanion$protectBond100Item(ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
		ItemStack st = getItem();
		if (Bond100.is(st)) {
			((ItemEntity) (Object) this).clearFire();
			cir.setReturnValue(false);
			return;
		}
		if (Tethers.isProtectedFollowerItem(st) && (
			source.is(DamageTypeTags.IS_FIRE)
			|| source.is(DamageTypeTags.IS_EXPLOSION)
			|| source.is(DamageTypes.CACTUS)
			|| source.is(DamageTypeTags.IS_LIGHTNING))) {
			((ItemEntity) (Object) this).clearFire();
			cir.setReturnValue(false);
		}
	}
}
