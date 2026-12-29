package net.blackmarket.companion.mixin.client;

import net.blackmarket.companion.life.Carried;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Hud;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** ...and the hearts of what's under them aren't shown over your food (it's a cat's) */
@Mixin(Hud.class)
public abstract class CarriedHudMixin {
	@Inject(method = "getPlayerVehicleWithHealth", at = @At("HEAD"), cancellable = true)
	private void bm$noCat(CallbackInfoReturnable<LivingEntity> cir) { var p = Minecraft.getInstance().player; if (p != null && Carried.by(p)) cir.setReturnValue(null); }
}
