package net.blackmarket.companion.mixin;

import net.blackmarket.companion.life.Axiom;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPunchPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 6.3: riding Axiom, a left-click is his blow (a wind charge, in the air), and swapping hands is the Skyfire */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class RideHandsMixin {
	@Shadow public ServerPlayer player;
	@Inject(method = "handlePunch", at = @At("TAIL"))
	private void bmcompanion$punch(ServerboundPunchPacket q, CallbackInfo ci) { if (net.blackmarket.companion.life.Dragging.punched(player)) return; net.blackmarket.companion.life.Hunters.punched(player); if (player.isPassenger()) Axiom.hand(player, false); else net.blackmarket.companion.life.Mounts.punched(player); }
	@Inject(method = "handlePlayerAction", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/protocol/game/ServerboundPlayerActionPacket;getAction()Lnet/minecraft/network/protocol/game/ServerboundPlayerActionPacket$Action;"), cancellable = true)
	private void bmcompanion$swap(ServerboundPlayerActionPacket q, CallbackInfo ci) { if (q.getAction() == ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND && Axiom.hand(player, true)) ci.cancel(); }
}
