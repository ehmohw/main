package net.blackmarket.companion.mixin;

import net.blackmarket.companion.life.Bond100;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Predicate;

/**
 * 8.1c: Rabbits, horses, donkeys, mules, pigs, etc. ignore Chef's Endless Golden Carrot
 * so holding the heirloom never causes passive mobs to chase the player down.
 */
@Mixin(TemptGoal.class)
public abstract class Bond100TemptMixin {
	@Shadow @Final private Predicate<ItemStack> items;

	@Inject(method = "shouldFollow", at = @At("HEAD"), cancellable = true)
	private void bm$ignoreChefCarrot(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
		ItemStack main = entity.getMainHandItem();
		ItemStack off = entity.getOffhandItem();
		boolean mainChef = "chef".equals(Bond100.keyOf(main));
		boolean offChef = "chef".equals(Bond100.keyOf(off));
		if (!mainChef && !offChef) return;
		boolean mainOk = !mainChef && this.items.test(main);
		boolean offOk = !offChef && this.items.test(off);
		if (!mainOk && !offOk) {
			cir.setReturnValue(false);
		}
	}
}
