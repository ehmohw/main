package net.blackmarket.companion.mixin;

import java.util.List;
import java.util.Set;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.server.commands.TeleportCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.Relative;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 6.3: the pack sends a follower home by dropping its host five hundred blocks under the world, and whoever was riding it went along: leave the world while you're on Axiom, and you came back in the void. Whoever's on it gets off first, and is put on the ground */
@Mixin(TeleportCommand.class)
public abstract class GoneHomeMixin {
	@Inject(method = "performTeleport", at = @At("HEAD"))
	private static void bmcompanion$off(CommandSourceStack src, Entity e, ServerLevel level, double x, double y, double z, Set<Relative> rel, float yaw, float pitch, @org.jspecify.annotations.Nullable @org.spongepowered.asm.mixin.injection.Coerce Object look, CallbackInfo ci) {
		if (!(e instanceof TamableAnimal f) || y > level.getMinY() - 64 && y > -300 || !e.isVehicle()) return;
		net.blackmarket.companion.life.Axiom.ejectRiders(f);
	}
}
