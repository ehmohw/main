package net.blackmarket.companion.mixin;

import net.blackmarket.companion.life.Doings;
import net.minecraft.advancements.triggers.BrewedPotionTrigger;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.alchemy.PotionContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 3.6j: a potion taken off the stand (life/Doings) */
@Mixin(BrewedPotionTrigger.class)
public abstract class BrewMixin {
	@Inject(method = "trigger", at = @At("HEAD"))
	private void bmcompanion$brewed(ServerPlayer p, PotionContents c, CallbackInfo ci) { Doings.did(p, "a.brew"); }
}
