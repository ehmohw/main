package net.blackmarket.companion.mixin;

import com.mojang.math.Transformation;
import net.blackmarket.companion.body.Rig;
import net.minecraft.world.entity.Display;
import net.minecraft.world.level.storage.ValueInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 3.7e, the owner: "a follower's head can sometimes lag behind their body when being sat down". A `data` command writes a display out, changes it and reads it all back; the start of its easing isn't among what's
 * written, so it was set afresh and sent, whatever was changed - and a client told only to start plays the last movement over. A face is changed that way, and a talking mouth changes every few ticks: the head
 * began its last movement again each time, and hung behind the body as it knelt. So on a display already in the world: the start only goes with a new shape, and a shape that hasn't changed isn't set.
 */
@Mixin(Display.class)
public abstract class DisplayReadMixin {
	@org.spongepowered.asm.mixin.Unique private boolean bm$moved = true;

	@Redirect(method = "readAdditionalSaveData", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Display;setTransformation(Lcom/mojang/math/Transformation;)V"))
	private void bm$shape(Display d, Transformation t, ValueInput in) {
		bm$moved = d.tickCount == 0 || !Rig.same(t, DisplayAccess.bm$transformation(d.getEntityData()));
		if (bm$moved) d.setTransformation(t);
	}

	@Redirect(method = "readAdditionalSaveData", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Display;setTransformationInterpolationDelay(I)V"))
	private void bm$start(Display d, int ticks, ValueInput in) { if (bm$moved) d.setTransformationInterpolationDelay(ticks); }
}
