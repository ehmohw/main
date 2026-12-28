package net.blackmarket.companion.mixin;

import net.blackmarket.companion.life.Bond100;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Restores Bond 100 endless food items (e.g. Chef's Endless Golden Carrot) immediately into the same hand after eating. */
@Mixin(LivingEntity.class)
public abstract class Bond100EatMixin {
	@Shadow public abstract InteractionHand getUsedItemHand();
	@Shadow public abstract ItemStack getUseItem();

	@Unique private ItemStack bmcompanion$bond100Before = ItemStack.EMPTY;
	@Unique private InteractionHand bmcompanion$bond100Hand = InteractionHand.MAIN_HAND;

	@Inject(method = "completeUsingItem", at = @At("HEAD"))
	private void bmcompanion$bond100Capture(CallbackInfo ci) {
		bmcompanion$bond100Before = ItemStack.EMPTY;
		if ((Object) this instanceof ServerPlayer) {
			ItemStack use = getUseItem();
			if (Bond100.is(use)) {
				bmcompanion$bond100Before = use.copyWithCount(1);
				bmcompanion$bond100Hand = getUsedItemHand();
			}
		}
	}

	@Inject(method = "completeUsingItem", at = @At("RETURN"))
	private void bmcompanion$bond100Restore(CallbackInfo ci) {
		if (!bmcompanion$bond100Before.isEmpty() && (Object) this instanceof ServerPlayer sp) {
			ItemStack kept = bmcompanion$bond100Before;
			InteractionHand hand = bmcompanion$bond100Hand;
			bmcompanion$bond100Before = ItemStack.EMPTY;
			Bond100.restoreAfterEat(sp, hand, kept);
		}
	}
}
