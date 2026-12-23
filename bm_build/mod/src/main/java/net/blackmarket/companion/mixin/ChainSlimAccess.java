package net.blackmarket.companion.mixin;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.context.ContextChain;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

/** 3.6t (body/Slim) */
@Mixin(value = ContextChain.class, remap = false)
public interface ChainSlimAccess<S> {
	@Accessor("modifiers") List<CommandContext<S>> bm$modifiers();
	@Accessor("executable") CommandContext<S> bm$executable();
}
