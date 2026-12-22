package net.blackmarket.companion.mixin;

import net.blackmarket.companion.life.Doings;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 3.6j: something mended, joined or named at an anvil (life/Doings) */
@Mixin(AnvilMenu.class)
public abstract class AnvilMixin {
	@Inject(method = "onTake", at = @At("TAIL"))
	private void bmcompanion$mended(Player pl, ItemStack it, CallbackInfo ci) { if (pl instanceof ServerPlayer p) Doings.did(p, "a.anvil"); }
}
