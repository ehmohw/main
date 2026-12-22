package net.blackmarket.companion.mixin.client;

import net.blackmarket.companion.net.BmPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 3.5t: a Black Market link in chat, a book or a sign is a press the mod sends itself too, as its menus' buttons are (SilentMenuMixin). */
@Mixin(Screen.class)
public abstract class SilentChatClickMixin {
	@Inject(method = "clickCommandAction", at = @At("HEAD"), cancellable = true)
	private static void bm$press(LocalPlayer player, String command, Screen screen, CallbackInfo ci) {
		String c = command.startsWith("/") ? command.substring(1).trim() : command.trim();
		if (!c.startsWith("trigger bm.") || !ClientPlayNetworking.canSend(BmPayload.ToServer.TYPE)) return;
		CompoundTag t = new CompoundTag();
		t.putString("op", "trigger");
		t.putString("cmd", c);
		ClientPlayNetworking.send(new BmPayload.ToServer(t));
		ci.cancel();
	}
}
