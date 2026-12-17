package net.blackmarket.companion.mixin;

import net.blackmarket.companion.body.Present;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.EntityLookup;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 3.4n: an entity joins or leaves the set a selector (@e) searches - Present keeps its tags' counts */
@Mixin(EntityLookup.class)
public abstract class PresentLookupMixin {
	@Inject(method = "add", at = @At("RETURN"))
	private void bmcompanion$add(EntityAccess e, CallbackInfo ci) { if (e instanceof Entity x) Present.added(x); }

	@Inject(method = "remove", at = @At("RETURN"))
	private void bmcompanion$remove(EntityAccess e, CallbackInfo ci) { if (e instanceof Entity x) Present.removed(x); }
}
