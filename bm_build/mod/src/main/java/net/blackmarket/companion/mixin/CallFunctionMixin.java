package net.blackmarket.companion.mixin;

import net.blackmarket.companion.body.OneOfEach;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.ExecutionCommandSource;
import net.minecraft.commands.execution.ExecutionContext;
import net.minecraft.commands.execution.Frame;
import net.minecraft.commands.execution.tasks.CallFunction;
import net.minecraft.commands.functions.InstantiatedFunction;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 3.5z (OneOfEach): a follower who has only just gone home isn't called again yet. */
@Mixin(CallFunction.class)
public abstract class CallFunctionMixin<T extends ExecutionCommandSource<T>> {
	@Shadow @Final private InstantiatedFunction<T> function;
	@Shadow @Final private boolean returnParentFrame;

	@Inject(method = "execute(Lnet/minecraft/commands/ExecutionCommandSource;Lnet/minecraft/commands/execution/ExecutionContext;Lnet/minecraft/commands/execution/Frame;)V", at = @At("HEAD"), cancellable = true)
	private void bm$gate(T source, ExecutionContext<T> context, Frame frame, CallbackInfo ci) {
		if (!((Object) source instanceof CommandSourceStack c) || c.getEntity() == null || !OneOfEach.gate(this.function.id(), c.getEntity())) return;
		if (this.returnParentFrame) { frame.returnFailure(); frame.discard(); }
		ci.cancel();
	}
}
