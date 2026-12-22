package net.blackmarket.companion.mixin;

import net.blackmarket.companion.body.Hush;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobCategory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 3.5y (Hush): phantoms, patrols, sieges and traders - none on a Dread Night, and no monster of theirs near a ward. */
@Mixin(ServerLevel.class)
public abstract class HushCustomMixin {
	@Inject(method = "tickCustomSpawners", at = @At("HEAD"), cancellable = true)
	private void bm$still(boolean monsters, CallbackInfo ci) {
		if (Hush.still((ServerLevel) (Object) this)) ci.cancel(); else Hush.custom = true;
	}

	@Inject(method = "tickCustomSpawners", at = @At("RETURN"))
	private void bm$done(boolean monsters, CallbackInfo ci) { Hush.custom = false; }

	@Inject(method = "addEntity", at = @At("HEAD"), cancellable = true)
	private void bm$ward(Entity e, CallbackInfoReturnable<Boolean> cir) {
		if (Hush.custom && e.getType().getCategory() == MobCategory.MONSTER && Hush.warded((ServerLevel) (Object) this, e.blockPosition())) cir.setReturnValue(false);
	}
}
