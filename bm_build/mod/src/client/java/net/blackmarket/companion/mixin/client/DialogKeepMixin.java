package net.blackmarket.companion.mixin.client;

import net.blackmarket.companion.menu.BmMenus;
import net.blackmarket.companion.menu.PartnersScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.dialog.DialogConnectionAccess;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.core.Holder;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.dialog.MultiActionDialog;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 3.4u (the owner: "the partner wheel menu quickly flashes away when you summon or send home a partner. it should remain
 *  entirely"): a call or a send-home on the Partners page reopens that page (p179/w/reopen, 2 ticks on). While the mod's
 *  Partners screen is already up, it stays up and only asks for its rows again - no new screen, no empty frame. */
@Mixin(ClientCommonPacketListenerImpl.class)
public class DialogKeepMixin {
	@Inject(method = "showDialog(Lnet/minecraft/core/Holder;Lnet/minecraft/client/gui/screens/dialog/DialogConnectionAccess;Lnet/minecraft/client/gui/screens/Screen;)V", at = @At("HEAD"), cancellable = true)
	private void bm$keepPartners(Holder<Dialog> dialog, DialogConnectionAccess access, Screen prev, CallbackInfo ci) {
		try {
			if (Minecraft.getInstance().gui.screen() instanceof PartnersScreen ps && dialog.value() instanceof MultiActionDialog m
				&& BmMenus.takes(m) && PartnersScreen.isPage(m)) {
				ps.refresh();
				ci.cancel();
			}
		} catch (Throwable t) {
			// (anything unexpected: the game opens it as usual)
		}
	}
}
