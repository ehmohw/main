package net.blackmarket.companion.mixin;

import net.blackmarket.companion.ui.Ui;
import net.minecraft.core.Holder;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A press on the mod's Rat Pack runs the datapack's function for it, which ends by reopening the Pack's own page; that page
 *  isn't sent (the mod's screen refreshes instead). Any other menu the press opens - the bank a Banker's Card opens - is. */
@Mixin(ServerPlayer.class)
public class QuietDialogMixin {
	@Inject(method = "openDialog", at = @At("HEAD"), cancellable = true)
	private void bm$quiet(Holder<Dialog> d, CallbackInfo ci) {
		ServerPlayer self = (ServerPlayer) (Object) this;
		if (!Ui.quiet(self)) return;
		try {
			if (d.value().common().title().getString().contains("THE RAT PACK")) ci.cancel();
		} catch (Exception ignored) {}
	}
}
