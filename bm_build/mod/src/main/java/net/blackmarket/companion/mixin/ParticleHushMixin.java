package net.blackmarket.companion.mixin;

import net.blackmarket.companion.Followers;
import net.blackmarket.companion.body.Crew;
import net.blackmarket.companion.life.Life;
import net.blackmarket.companion.life.Rooms;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.commands.ParticleCommand;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TamableAnimal;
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
		// 8.3b: Petting / feeding heart particles must ALWAYS appear, even when ambient follower particles or room particles are hushed!
		if (what == ParticleTypes.HEART) return;
		Entity e = src.getEntity();
		// 4.1d: Honor follower particle toggles (bm.fnop, bm.fnopp, bm.fnp_<key>) even when Life.speaking is true (e.g. max-bond wax_on sparkles)
		if (e instanceof TamableAnimal f && Followers.isPackFollower(f) && f.getOwner() instanceof ServerPlayer op) {
			var info = Crew.info(f);
			if (op.entityTags().contains("bm.fnop") || op.entityTags().contains("bm.fnopp") || info != null && op.entityTags().contains("bm.fnp_" + info.key())) {
				cir.setReturnValue(0);
				return;
			}
		}
		if (net.blackmarket.companion.life.Handover.hushed() || !Life.speaking && Rooms.resting(e, src.getLevel(), at)) { cir.setReturnValue(0); return; }
		if (Life.speaking) return;
		// Honor Particle Toggler ("Armour" / "Everything") ONLY for tight player-body gear auras — never cancel wide world/special-night ambience!
		if (e instanceof ServerPlayer sp) {
			boolean npArmor = sp.entityTags().contains("bm.np_armor");
			boolean npAll = npArmor && sp.entityTags().contains("bm.np_charm") && sp.entityTags().contains("bm.np_weap");
			boolean tightOnPlayer = !force && spread.x <= 1.5 && spread.y <= 2.2 && spread.z <= 1.5 && at.distanceToSqr(sp.position()) <= 6.25;
			if (tightOnPlayer && (npAll || npArmor && (what == ParticleTypes.SOUL_FIRE_FLAME || what == ParticleTypes.SOUL))) { cir.setReturnValue(0); return; }
		}
	}
}
