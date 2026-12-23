package net.blackmarket.companion.mixin;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 3.7h (life/Bits): is it lit, and what does it give? */
@Mixin(BeaconBlockEntity.class)
public interface BeaconAccess {
	@Accessor("levels") int bm$levels();
	@Accessor("primaryPower") Holder<MobEffect> bm$primary();
	@Accessor("secondaryPower") Holder<MobEffect> bm$secondary();
}
