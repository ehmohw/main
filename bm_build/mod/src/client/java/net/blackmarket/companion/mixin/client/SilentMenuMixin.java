package net.blackmarket.companion.mixin.client;

import net.blackmarket.companion.net.BmPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.screens.dialog.DialogScreen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.server.dialog.DialogAction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;

/** Routes Black Market menu/dialog button triggers over the mod's own binary packet (BmPayload.ToServer) instead of
 *  sending vanilla /trigger chat commands, eliminating chat spam while preserving DialogAction screen transitions. */
@Mixin(DialogScreen.class)
public abstract class SilentMenuMixin {
	@Shadow
	public abstract void runAction(Optional<ClickEvent> action, DialogAction afterAction);

	@Inject(method = "runAction(Ljava/util/Optional;Lnet/minecraft/server/dialog/DialogAction;)V", at = @At("HEAD"), cancellable = true)
	private void bm$silentTrigger(Optional<ClickEvent> action, DialogAction afterAction, CallbackInfo ci) {
		if (action.isEmpty() || !(action.get() instanceof ClickEvent.RunCommand rc)) return;
		String cmd = rc.command().trim();
		if (cmd.startsWith("/")) cmd = cmd.substring(1).trim();
		if (!cmd.startsWith("trigger bm.")) return;
		if (!ClientPlayNetworking.canSend(BmPayload.ToServer.TYPE)) return;
		CompoundTag t = new CompoundTag();
		t.putString("op", "trigger");
		t.putString("cmd", cmd);
		ClientPlayNetworking.send(new BmPayload.ToServer(t));
		this.runAction(Optional.empty(), afterAction);
		ci.cancel();
	}
}
