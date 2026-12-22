package net.blackmarket.companion.mixin;

import net.blackmarket.companion.life.Quips;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 3.5t: a line the pack prints for a follower who's there is said by the follower (life/Quips). */
@Mixin(ServerCommonPacketListenerImpl.class)
public class QuipMixin {
	@Inject(method = "send(Lnet/minecraft/network/protocol/Packet;)V", at = @At("HEAD"), cancellable = true)
	private void bm$quip(Packet<?> packet, CallbackInfo ci) {
		if ((Object) this instanceof ServerGamePacketListenerImpl g && Quips.take(g.player, packet)) ci.cancel();
	}
}
