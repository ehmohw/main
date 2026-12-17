package net.blackmarket.companion.mixin;

import net.blackmarket.companion.body.Present;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 3.4n: a tag given or taken (one at a time, or all at once by its data: a summon's NBT, `data merge`) - Present keeps its counts */
@Mixin(Entity.class)
public abstract class PresentTagMixin {
	@Inject(method = "addTag", at = @At("RETURN"))
	private void bmcompanion$tag(String tag, CallbackInfoReturnable<Boolean> cir) { if (cir.getReturnValueZ()) Present.tagged((Entity) (Object) this, tag); }

	@Inject(method = "removeTag", at = @At("RETURN"))
	private void bmcompanion$untag(String tag, CallbackInfoReturnable<Boolean> cir) { if (cir.getReturnValueZ()) Present.untagged((Entity) (Object) this, tag); }

	@Inject(method = "load", at = @At("RETURN"))
	private void bmcompanion$load(net.minecraft.world.level.storage.ValueInput in, CallbackInfo ci) { Present.added((Entity) (Object) this); }
}
