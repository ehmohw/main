package net.blackmarket.companion.mixin;

import net.blackmarket.companion.Park;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.PlayerDataStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 3.4m (Park): a player written to their file from inside a pack world is written at the Overworld's spawn (ParkPosMixin),
 *  their real spot in a tag - only around the file's own save. */
@Mixin(PlayerDataStorage.class)
public class ParkSaveMixin {
	@Inject(method = "save", at = @At("HEAD"))
	private void bm$park(Player player, CallbackInfo ci) { if (player instanceof ServerPlayer p) Park.before(p); }

	@Inject(method = "save", at = @At("RETURN"))
	private void bm$unpark(Player player, CallbackInfo ci) { if (player instanceof ServerPlayer p) Park.after(p); }
}
