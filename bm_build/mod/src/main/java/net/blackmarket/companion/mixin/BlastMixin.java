package net.blackmarket.companion.mixin;

import net.blackmarket.companion.life.Blasts;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 3.7f (life/Blasts): TNT or a creeper's gone off, and your followers heard it */
@Mixin(ServerExplosion.class)
public abstract class BlastMixin {
	@Shadow @Final private ServerLevel level;
	@Shadow @Final private Vec3 center;
	@Shadow @Final private Entity source;
	@Shadow @Final private float radius;

	@Inject(method = "explode", at = @At("RETURN"))
	private void bm$heard(CallbackInfoReturnable<Integer> cir) {
		try { Blasts.went(level, center, source, radius); } catch (Exception e) { org.slf4j.LoggerFactory.getLogger("bmcompanion").warn("Black Market: a blast went unheard: {}", e.toString()); }
	}
}
