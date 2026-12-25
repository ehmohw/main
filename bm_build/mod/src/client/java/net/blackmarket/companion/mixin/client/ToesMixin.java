package net.blackmarket.companion.mixin.client;

import net.blackmarket.companion.life.ShoePose;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.CustomModelDataProperty;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** [feet] toes going, worked out for every frame that's drawn (the owner: "make toe-wiggling animations smoother and not choppy"): the server only says when a wiggle began and how long it is (Barefoot.dress), and the model has a pose for each step of it (shoes_art.py) */
@Mixin(CustomModelDataProperty.class)
public class ToesMixin {
	@Shadow @Final private int index;

	@Inject(method = "get", at = @At("HEAD"), cancellable = true)
	private void bm$toes(ItemStack it, ClientLevel level, ItemOwner owner, int seed, CallbackInfoReturnable<Float> cir) {
		if (index == ShoePose.FLAP) { cir.setReturnValue(net.blackmarket.companion.life.Flops.at(seed)); return; }
		if (index != ShoePose.TOES || level == null) return;
		var d = it.get(DataComponents.CUSTOM_MODEL_DATA);
		if (d == null || d.floats().size() <= ShoePose.TICKS || d.floats().get(ShoePose.TICKS) <= 0) return;
		float t = (float) Math.floorMod(level.getGameTime() - d.floats().get(ShoePose.BEGAN).longValue(), 100000L) + Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
		int mode = d.floats().size() > ShoePose.MODE ? Math.round(d.floats().get(ShoePose.MODE)) : ShoePose.MODE_NORMAL;
		cir.setReturnValue(ShoePose.toes(t, d.floats().get(ShoePose.TICKS), mode));
	}
}
