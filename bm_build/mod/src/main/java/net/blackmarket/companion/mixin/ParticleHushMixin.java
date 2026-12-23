package net.blackmarket.companion.mixin;

import net.blackmarket.companion.life.Life;
import net.blackmarket.companion.life.Rooms;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.commands.ParticleCommand;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collection;

/** 3.7h, the owner: "Can we disable all particles on follower's relaxing in their rooms? unless it's temporary for some kind of scene or dialogue?" - the pack's own sparkles and auras round one that's at home in its room
 *  aren't drawn; the mod's (Life.at: a heart, a hello, a scene) are */
@Mixin(ParticleCommand.class)
public abstract class ParticleHushMixin {
	@Inject(method = "sendParticles", at = @At("HEAD"), cancellable = true)
	private static void bm$atHome(CommandSourceStack src, ParticleOptions what, Vec3 at, Vec3 spread, float speed, int count, boolean force, Collection<ServerPlayer> to, CallbackInfoReturnable<Integer> cir) {
		if (net.blackmarket.companion.life.Handover.hushed() || !Life.speaking && Rooms.resting(src.getEntity(), src.getLevel(), at)) cir.setReturnValue(0);
	}
}
