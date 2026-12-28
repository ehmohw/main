package net.blackmarket.companion.mixin;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 4.1z: All 1,174 hold-to-use Black Market weapons/tools/relics use a long dummy
 * minecraft:consumable (consume_seconds=100000) so the datapack can detect right-clicks.
 * Vanilla starts consuming the main-hand weapon immediately on right-click, which blocks
 * eating food held in the off-hand when hungry.
 *
 * When the player is NOT sneaking, is hungry (foodLevel < 20), and holds edible food in
 * the off-hand, yield main-hand right-click (InteractionResult.PASS) so vanilla seamlessly
 * eats the off-hand food. Sneak+right-click and full-hunger weapon abilities stay untouched.
 */
@Mixin(ItemStack.class)
public abstract class OffhandFoodMixin {
	@Inject(method = "use", at = @At("HEAD"), cancellable = true)
	private void bm$yieldToOffhandFood(Level level, Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
		if (hand != InteractionHand.MAIN_HAND || player == null || player.isShiftKeyDown()) return;
		if (!player.canEat(false)) return;
		ItemStack off = player.getOffhandItem();
		if (off.isEmpty() || !off.has(DataComponents.FOOD) || !off.has(DataComponents.CONSUMABLE)) return;

		ItemStack self = (ItemStack) (Object) this;
		if (self.has(DataComponents.FOOD)) return;
		Consumable cons = self.get(DataComponents.CONSUMABLE);
		if (cons == null || cons.consumeSeconds() < 1000.0f) return;
		CustomData cd = self.get(DataComponents.CUSTOM_DATA);
		if (cd == null || !cd.copyTag().contains("bm")) return;

		cir.setReturnValue(InteractionResult.PASS);
	}
}
