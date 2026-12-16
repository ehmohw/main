package net.blackmarket.companion.mixin;

import net.blackmarket.companion.Outlive;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 3.4m (Outlive): the server stopping, before it saves anything. (Fabric's SERVER_STOPPING never fired on the 26.4 dedicated
 *  server - checked: no line in the log - so the stop is caught here, once.) */
@Mixin(MinecraftServer.class)
public class StopMixin {
	@Inject(method = "stopServer", at = @At("HEAD"))
	private void bm$stopping(CallbackInfo ci) { Outlive.stopping((MinecraftServer) (Object) this); }
}
