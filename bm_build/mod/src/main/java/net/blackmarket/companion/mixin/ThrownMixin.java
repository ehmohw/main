package net.blackmarket.companion.mixin;

import net.blackmarket.companion.life.Bits;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.entity.projectile.throwableitemprojectile.IceBall;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEgg;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 3.7h (life/Bits): you've thrown a snowball, an egg or an ice ball at one of them */
@Mixin(Projectile.class)
public abstract class ThrownMixin {
	@Inject(method = "hitTargetOrDeflectSelf", at = @At("HEAD"))
	private void bm$thrown(HitResult hit, CallbackInfoReturnable<ProjectileDeflection> cir) {
		Projectile me = (Projectile) (Object) this;
		String what = me instanceof Snowball ? "snow" : me instanceof ThrownEgg ? "egg" : me instanceof IceBall ? "ice" : null;
		if (what == null || !(hit instanceof EntityHitResult e) || !(me.getOwner() instanceof ServerPlayer p)) return;
		try { Bits.hit(p, e.getEntity(), what); } catch (Exception x) { org.slf4j.LoggerFactory.getLogger("bmcompanion").warn("Black Market: a throw went unnoticed: {}", x.toString()); }
	}
}
