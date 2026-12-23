package net.blackmarket.companion.mixin;

import com.mojang.brigadier.context.ContextChain;
import net.blackmarket.companion.body.Slim;
import net.minecraft.commands.execution.tasks.BuildContexts;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 3.6t: a function's command, parsed (never one a player types: those are another class) - body/Slim */
@Mixin(BuildContexts.Unbound.class)
public class SlimFunctionMixin {
	@Inject(method = "<init>", at = @At("TAIL"))
	private void bm$slim(String input, ContextChain<?> chain, CallbackInfo ci) { Slim.chain(chain); }
}
