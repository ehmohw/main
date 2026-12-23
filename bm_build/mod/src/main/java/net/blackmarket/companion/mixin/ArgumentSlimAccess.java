package net.blackmarket.companion.mixin;

import com.mojang.brigadier.context.ParsedArgument;
import com.mojang.brigadier.context.StringRange;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 3.6t (body/Slim) */
@Mixin(value = ParsedArgument.class, remap = false)
public interface ArgumentSlimAccess {
	@Mutable @Accessor("range") void bm$range(StringRange r);
}
