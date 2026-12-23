package net.blackmarket.companion.mixin;

import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.UUID;

/** 3.6x (Spoils): whose a dropped item is - the only player who may pick it up */
@Mixin(ItemEntity.class)
public interface ItemTargetAccess {
	@Accessor("target") UUID bm$target();
}
