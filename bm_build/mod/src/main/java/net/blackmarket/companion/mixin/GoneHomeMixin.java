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
		if (!(e instanceof TamableAnimal) || y > level.getMinY() - 64 && y > -300 || !e.isVehicle()) return;
		for (Entity r : List.copyOf(e.getPassengers())) {
			if (!(r instanceof ServerPlayer) && !(r instanceof TamableAnimal)) continue; double px = r.getX(), py = Math.max(r.getY(), e.getY()), pz = r.getZ(); r.stopRiding(); if (r instanceof TamableAnimal t) { t.setOrderedToSit(false); t.setInSittingPose(false); }
			BlockPos b = BlockPos.containing(px, py + 0.5, pz); for (int i = 0; i < 400 && b.getY() > level.getMinY() && level.getBlockState(b.below()).getCollisionShape(level, b.below()).isEmpty() && level.getFluidState(b.below()).isEmpty(); i++) b = b.below(); double to = b.getY() <= level.getMinY() ? py : b.getY();
			if (r instanceof ServerPlayer p) p.connection.teleport(px, to, pz, p.getYRot(), p.getXRot()); else r.setPos(px, to, pz); r.resetFallDistance(); r.setDeltaMovement(0, 0, 0);
		}
	}
}
