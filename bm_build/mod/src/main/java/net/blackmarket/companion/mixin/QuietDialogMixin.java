package net.blackmarket.companion.mixin;

import net.blackmarket.companion.ui.Ui;
import net.minecraft.core.Holder;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A press on the mod's Rat Pack or bank screen runs the datapack's function for it, which ends by reopening its own page
 *  (the Pack's, the bank's); that page isn't sent (the mod's screen refreshes instead). Any other menu a press opens is. */
@Mixin(ServerPlayer.class)
public class QuietDialogMixin {
	@Inject(method = "openDialog", at = @At("HEAD"), cancellable = true)
	private void bm$quiet(Holder<Dialog> d, CallbackInfo ci) {
		ServerPlayer self = (ServerPlayer) (Object) this;
		try {
			if (Ui.quiet(self, d.value().common().title().getString())) ci.cancel();
		} catch (Exception ignored) {}
	}

	/** 3.5v: a main follower's own menu has "What's on your mind?" in it (life/Hearts) */
	@org.spongepowered.asm.mixin.injection.ModifyVariable(method = "openDialog", at = @At("HEAD"), argsOnly = true)
	private Holder<Dialog> bm$mind(Holder<Dialog> d) {
		try { return net.blackmarket.companion.life.FormButtons.tidy((ServerPlayer) (Object) this, net.blackmarket.companion.life.Hearts.withButton((ServerPlayer) (Object) this, d)); } catch (Exception e) { return d; }
	}
}
