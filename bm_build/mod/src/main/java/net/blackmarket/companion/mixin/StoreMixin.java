package net.blackmarket.companion.mixin;

import net.blackmarket.companion.body.Store;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.functions.CommandFunction;
import net.minecraft.commands.functions.CommandParser;
import net.minecraft.resources.Identifier;
import net.minecraft.server.ServerFunctionLibrary;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

/** 3.7b (body/Store): the mod's functions go in among the datapacks', before the function tags are made up from them */
@Mixin(ServerFunctionLibrary.class)
public abstract class StoreMixin {
	@Shadow private volatile Map<Identifier, CommandFunction<CommandSourceStack>> functions;
	@Shadow @Final private CommandParser.Provider<CommandSourceStack> parserProvider;

	@Inject(method = "lambda$reload$5", at = @At(value = "INVOKE", target = "Lnet/minecraft/tags/TagLoader;build(Ljava/util/Map;)Ljava/util/Map;"))
	private void bm$ours(com.mojang.datafixers.util.Pair<?, ?> read, CallbackInfo ci) { this.functions = Store.with(this.functions, this.parserProvider); }
}
