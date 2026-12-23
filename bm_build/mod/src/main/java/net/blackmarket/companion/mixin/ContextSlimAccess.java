package net.blackmarket.companion.mixin;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.context.ParsedArgument;
import com.mojang.brigadier.context.ParsedCommandNode;
import com.mojang.brigadier.context.StringRange;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;
import java.util.Map;

/** 3.6t (body/Slim) */
@Mixin(value = CommandContext.class, remap = false)
public interface ContextSlimAccess<S> {
	@Accessor("source") S bm$source();
	@Mutable @Accessor("source") void bm$source(S s);
	@Accessor("arguments") Map<String, ParsedArgument<S, ?>> bm$arguments();
	@Mutable @Accessor("arguments") void bm$arguments(Map<String, ParsedArgument<S, ?>> m);
	@Accessor("nodes") List<ParsedCommandNode<S>> bm$nodes();
	@Mutable @Accessor("nodes") void bm$nodes(List<ParsedCommandNode<S>> l);
	@Mutable @Accessor("range") void bm$range(StringRange r);
}
