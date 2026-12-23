package net.blackmarket.companion.mixin;

import net.blackmarket.companion.body.Bodies;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.commands.SummonCommand;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 3.7c (body/Bodies.born): a part a mob's own rig summons is that mob's - known as it's made, not guessed after from its tags and who's nearest */
@Mixin(SummonCommand.class)
public abstract class SummonMixin {
	@Inject(method = "createEntity", at = @At("RETURN"))
	private static void bm$born(CommandSourceStack source, net.minecraft.core.Holder.Reference<?> type, net.minecraft.world.phys.Vec3 at, net.minecraft.nbt.CompoundTag nbt, boolean fin, CallbackInfoReturnable<Entity> cir) {
		if (cir.getReturnValue() instanceof Display d && source.getEntity() instanceof Mob m) Bodies.born(d, m);
	}
}
