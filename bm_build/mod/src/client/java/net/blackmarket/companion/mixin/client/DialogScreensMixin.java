package net.blackmarket.companion.mixin.client;

import net.blackmarket.companion.menu.BankScreen;
import net.blackmarket.companion.menu.BmDialogScreen;
import net.blackmarket.companion.menu.BmMenus;
import net.blackmarket.companion.menu.RatPackScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.dialog.DialogConnectionAccess;
import net.minecraft.client.gui.screens.dialog.DialogScreen;
import net.minecraft.client.gui.screens.dialog.DialogScreens;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.dialog.MultiActionDialog;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Where the game picks a screen for a dialog the server sent: one of the datapack's menus gets the mod's (BmMenus.takes). */
@Mixin(DialogScreens.class)
public class DialogScreensMixin {
	@Inject(method = "createFromData", at = @At("HEAD"), cancellable = true)
	private static <T extends Dialog> void bm$pixel(T dialog, Screen prev, DialogConnectionAccess access, CallbackInfoReturnable<DialogScreen<T>> cir) {
		try {
			if (dialog instanceof MultiActionDialog m && BmMenus.takes(m) && RatPackScreen.isFront(m) && RatPackScreen.available()) {
				@SuppressWarnings("unchecked") DialogScreen<T> s = (DialogScreen<T>) (DialogScreen<?>) new RatPackScreen(prev, m, access);
				cir.setReturnValue(s);
				return;
			}
			if (dialog instanceof MultiActionDialog m && BmMenus.takes(m) && net.blackmarket.companion.menu.PartnersScreen.isPage(m) && RatPackScreen.available()) {
				@SuppressWarnings("unchecked") DialogScreen<T> s = (DialogScreen<T>) (DialogScreen<?>) new net.blackmarket.companion.menu.PartnersScreen(prev, m, access);
				cir.setReturnValue(s);
				return;
			}
			if (dialog instanceof MultiActionDialog m && !BmMenus.pixel() && BmMenus.ours(m)) {      // (3.2l: classic, with a way back)
				@SuppressWarnings("unchecked") DialogScreen<T> s = (DialogScreen<T>) (DialogScreen<?>) new net.blackmarket.companion.menu.ClassicScreen(prev, m, access);
				cir.setReturnValue(s);
				return;
			}
			if (dialog instanceof MultiActionDialog m && BmMenus.takes(m) && BankScreen.isFront(m) && RatPackScreen.available()) {
				@SuppressWarnings("unchecked") DialogScreen<T> s = (DialogScreen<T>) (DialogScreen<?>) new BankScreen(prev, m, access);
				cir.setReturnValue(s);
				return;
			}
			if (dialog instanceof MultiActionDialog m && BmMenus.takes(m)) {
				@SuppressWarnings("unchecked") DialogScreen<T> s = (DialogScreen<T>) (DialogScreen<?>) new BmDialogScreen(prev, m, access);
				cir.setReturnValue(s);
			}
		} catch (Throwable t) {
			// (anything unexpected: the game's own dialog, as without the mod)
		}
	}
}
