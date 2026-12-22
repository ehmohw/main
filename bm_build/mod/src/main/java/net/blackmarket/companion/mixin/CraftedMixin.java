package net.blackmarket.companion.mixin;

import net.blackmarket.companion.life.Doings;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 3.6j: something taken out of a crafting grid or a furnace (life/Doings) */
@Mixin(ItemStack.class)
public abstract class CraftedMixin {
	@Inject(method = "onCraftedBy", at = @At("TAIL"))
	private void bmcompanion$made(Player pl, int count, CallbackInfo ci) { if (pl instanceof ServerPlayer p) Doings.made(p); }
}
