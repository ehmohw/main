package net.blackmarket.companion.mixin.client;

import net.blackmarket.companion.menu.BankScreen;
import net.blackmarket.companion.menu.RatPackScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** (3.2j) What the server says on the action bar ("Deposited 25 Tokens.", "Savings accounts are opened in person...") is hidden
 *  behind the mod's bank and Rat Pack screens - so while one is open, it says it too, in its own note line. (TAIL: the handlers
 *  first hop to the main thread and run again there; only that second run reaches the end.) */
@Mixin(ClientPacketListener.class)
public abstract class ActionBarMixin {
	@Inject(method = "setActionBarText", at = @At("TAIL"))
	private void bm$bar(ClientboundSetActionBarTextPacket pk, CallbackInfo ci) { bm$tell(pk.text()); }

	@Inject(method = "handleSystemChat", at = @At("TAIL"))
	private void bm$overlay(ClientboundSystemChatPacket pk, CallbackInfo ci) { if (pk.overlay()) bm$tell(pk.content()); }

	private static void bm$tell(Component c) {
		if (c == null) return;
		String s = c.getString().strip();
		if (s.isEmpty()) return;
		var sc = Minecraft.getInstance().gui.screen();
		if (sc instanceof BankScreen b) b.flash(s);
		else if (sc instanceof RatPackScreen r) r.flash(s);
	}
}
