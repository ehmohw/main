package net.blackmarket.companion.mixin;

import net.blackmarket.companion.life.Pets;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 3.7m: "You may not rest now, there are monsters nearby" - not for one a follower keeps in a cage */
@Mixin(Monster.class)
public abstract class RestMixin {
	@Inject(method = "isPreventingPlayerRest", at = @At("HEAD"), cancellable = true)
	private void bmcompanion$kept(ServerLevel level, Player p, CallbackInfoReturnable<Boolean> cir) { if (Pets.kept((Monster) (Object) this)) cir.setReturnValue(false); }
}
