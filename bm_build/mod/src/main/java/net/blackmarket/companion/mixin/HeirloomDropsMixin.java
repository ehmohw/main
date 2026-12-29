package net.blackmarket.companion.mixin;

import net.blackmarket.companion.life.Heirlooms;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/** 5.1: a torch, a scaffold or a line of redstone that an heirloom put down gives nothing, whatever breaks it */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class HeirloomDropsMixin {
	@Inject(method = "getDrops", at = @At("HEAD"), cancellable = true)
	private void bm$heirloom(LootParams.Builder b, CallbackInfoReturnable<List<ItemStack>> cir) {
		var at = b.getOptionalParameter(LootContextParams.ORIGIN);
		if (at != null && Heirlooms.ours(b.getLevel(), BlockPos.containing(at), (BlockState) (Object) this)) cir.setReturnValue(List.of());
	}
}
