package net.blackmarket.companion.mixin;

import net.blackmarket.companion.guard.Guard;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 3.2l (Guard): an item used on a block of protected ground (a block placed, a bucket, flint and steel) - Adventure's rule: only
 *  what its can_place_on allows. The block's own use (a door, a chest, a button) comes before this and is untouched. */
@Mixin(ItemStack.class)
public abstract class GuardItemMixin {
	@Inject(method = "useOn", at = @At("HEAD"), cancellable = true)
	private void bm$useOn(UseOnContext ctx, CallbackInfoReturnable<InteractionResult> cir) {
		Player p = ctx.getPlayer();
		if (p == null) return;
		BlockPos at = ctx.getClickedPos();
		if (!Guard.holds(p, ctx.getLevel(), at) && !Guard.holds(p, ctx.getLevel(), at.relative(ctx.getClickedFace()))) return;
		if (((ItemStack) (Object) this).canPlaceOnBlockInAdventureMode(new BlockInWorld(ctx.getLevel(), at, false))) return;
		Guard.tell(p);
		cir.setReturnValue(InteractionResult.PASS);
	}
}
