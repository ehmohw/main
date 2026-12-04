package net.blackmarket.companion.mixin;

import net.blackmarket.companion.boss.Fights;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 3.2l (Fights): a block placed in a hard boss's fight crumbles a moment later (no pillars, no walls, no cobwebs). */
@Mixin(BlockItem.class)
public abstract class BossPlaceMixin {
	@Inject(method = "place", at = @At("RETURN"))
	private void bm$placed(BlockPlaceContext ctx, CallbackInfoReturnable<InteractionResult> cir) {
		if (ctx.getPlayer() instanceof ServerPlayer p && cir.getReturnValue().consumesAction()) Fights.placed(p, ctx.getClickedPos());
	}
}
