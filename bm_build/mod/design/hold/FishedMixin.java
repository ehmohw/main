package net.blackmarket.companion.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** 5.7: whatever your line brings in, Steve's does as well, if he's fishing beside you (life/Steve.caught). */
@Mixin(FishingHook.class)
public abstract class FishedMixin {
	@ModifyExpressionValue(method = "retrieve", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/storage/loot/LootTable;getRandomItems(Lnet/minecraft/world/level/storage/loot/LootParams;)Lit/unimi/dsi/fastutil/objects/ObjectArrayList;"))
	private ObjectArrayList<ItemStack> bm$steve(ObjectArrayList<ItemStack> l) {
		if (((FishingHook) (Object) this).getPlayerOwner() instanceof ServerPlayer p) for (ItemStack i : java.util.List.copyOf(l)) net.blackmarket.companion.life.Steve.caught(p, i);
		return l;
	}
}
