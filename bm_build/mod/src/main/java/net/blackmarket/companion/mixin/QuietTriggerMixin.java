package net.blackmarket.companion.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.commands.TriggerCommand;
import net.minecraft.world.scores.Objective;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.function.Supplier;

/** Silences vanilla "Triggered [bm.*]" chat feedback when any Black Market trigger runs (chat click links, classic dialogs, etc.). */
@Mixin(TriggerCommand.class)
public class QuietTriggerMixin {
	@WrapOperation(
		method = { "addValue", "setValue", "simpleTrigger" },
		at = @At(value = "INVOKE", target = "Lnet/minecraft/commands/CommandSourceStack;sendSuccess(Ljava/util/function/Supplier;Z)V")
	)
	private static void bm$quietTrigger(CommandSourceStack src, Supplier<Component> msg, boolean broadcast, Operation<Void> orig,
			@Local(argsOnly = true) Objective objective) {
		if (objective != null && objective.getName().startsWith("bm.")) return;
		orig.call(src, msg, broadcast);
	}
}
