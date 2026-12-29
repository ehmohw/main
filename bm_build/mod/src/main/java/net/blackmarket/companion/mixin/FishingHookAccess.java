package net.blackmarket.companion.mixin;

import net.minecraft.world.entity.projectile.FishingHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 5.1: Pearlman's Lucky Shell (life/Heirlooms): a bite, now */
@Mixin(FishingHook.class)
public interface FishingHookAccess {
	@Accessor("timeUntilLured") void bm$lured(int t);
	@Accessor("timeUntilHooked") void bm$hooked(int t);
}
