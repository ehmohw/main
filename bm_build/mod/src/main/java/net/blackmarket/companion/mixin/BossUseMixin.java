package net.blackmarket.companion.mixin;

import net.blackmarket.companion.boss.Fights;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 3.2l (Fights): no ender pearl or chorus fruit out of a hard boss's fight. */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class BossUseMixin {
	@Shadow public ServerPlayer player;

	@Inject(method = "handleUseItem", at = @At("HEAD"), cancellable = true)
	private void bm$noEscape(ServerboundUseItemPacket pkt, CallbackInfo ci) {
		if (player == null || player.level().getServer() == null || !player.level().getServer().isSameThread()) return;
		if (Fights.refuseUse(player, player.getItemInHand(pkt.hand()))) ci.cancel();
	}
}
