package net.blackmarket.companion.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.commands.TriggerCommand;
import net.minecraft.world.scores.Objective;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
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

	/** 3.5s: the Gem of Chaos's own codes, typed or pressed in a plain dialog (a client without the mod): the pack has no router
	 *  for them, so every button of its menu did nothing there. The mod's screens come in by Ui.trigger, not here. */
	@Inject(method = "setValue", at = @At("HEAD"), cancellable = true)
	private static void bm$chaos(CommandSourceStack src, ServerPlayer p, Objective objective, int value, CallbackInfoReturnable<Integer> cir) {
		if (!"bm.act".equals(objective.getName())) return;
		if (net.blackmarket.companion.life.Laundry.action(p, value) || net.blackmarket.companion.life.PolishMenu.action(p, value) || net.blackmarket.companion.life.RoomManager.action(p, value)) { cir.setReturnValue(value); return; }   // [feet]
		if (net.blackmarket.companion.life.Eyewear.action(p, value) || net.blackmarket.companion.life.Accessories.action(p, value) || net.blackmarket.companion.life.Hearts.action(p, value) || net.blackmarket.companion.life.Travelling.action(p, value) || net.blackmarket.companion.life.Rooms.action(p, value) || net.blackmarket.companion.life.Week.action(p, value)) { cir.setReturnValue(value); return; }
		if (net.blackmarket.companion.life.ChaosGem.handleAction(p.level().getServer(), p, value)) cir.setReturnValue(value);
	}
}
