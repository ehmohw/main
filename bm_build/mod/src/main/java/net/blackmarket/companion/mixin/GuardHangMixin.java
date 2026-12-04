package net.blackmarket.companion.mixin;

import net.blackmarket.companion.guard.Guard;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.decoration.BlockAttachedEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 3.2l (Guard): a blast's shove (or a piston's) pops an item frame or painting off its wall - not on protected ground. */
@Mixin(BlockAttachedEntity.class)
public abstract class GuardHangMixin {
	private boolean bm$kept() {
		Entity e = (Entity) (Object) this;
		return !e.level().isClientSide() && Guard.ground(e.level(), e.blockPosition());
	}

	@Inject(method = "push(DDD)V", at = @At("HEAD"), cancellable = true)
	private void bm$push(double x, double y, double z, CallbackInfo ci) { if (bm$kept()) ci.cancel(); }

	@Inject(method = "move", at = @At("HEAD"), cancellable = true)
	private void bm$move(MoverType type, Vec3 by, CallbackInfo ci) { if (bm$kept()) ci.cancel(); }
}
