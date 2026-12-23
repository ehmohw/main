package net.blackmarket.companion.mixin;

import net.blackmarket.companion.life.ChaosGem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.vault.VaultConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 3.6y, the owner: "Vaults in dungeons don't accept keys". The game wants a key the very same as the vault's, in everything it carries: but the pack stamps its items with their version, and the Armada's and the
 * Undercrown's vaults keep the stamp of the version that built them; and what comes off the Rat Pack has a mark on it (bm_rpno). One of the pack's keys is known by which key it is.
 */
@Mixin(targets = "net.minecraft.world.level.block.entity.vault.VaultBlockEntity$Server")
public abstract class VaultKeyMixin {
	@Inject(method = "isValidToInsert", at = @At("HEAD"), cancellable = true)
	private static void bm$key(VaultConfig config, ItemStack held, CallbackInfoReturnable<Boolean> cir) {
		String want = ChaosGem.bmId(config.keyItem());
		if (want != null && !want.isEmpty() && want.equals(ChaosGem.bmId(held)) && held.getCount() >= config.keyItem().getCount()) cir.setReturnValue(true);
	}
}
