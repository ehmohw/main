package net.blackmarket.companion.mixin;

import net.blackmarket.companion.body.Bodies;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * 3.2j: an arrow (a trident, a snowball, anything thrown) hits a custom mob where its model is (Bodies). The vanilla search,
 * the same in every other way: the nearest hit along the throw wins; a custom host is tested by its body instead of its
 * plain box, and is found by its body even when its plain box is nowhere near the throw. Arrows gather every hit along
 * their flight (getManyEntityHitResult, for piercing): there a custom host's plain-box hit (or its click box's) is taken
 * out, and its body's put in.
 */
@Mixin(ProjectileUtil.class)
public class ProjectileBodyMixin {
	@Inject(method = "getEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;F)Lnet/minecraft/world/phys/EntityHitResult;",
		at = @At("HEAD"), cancellable = true)
	private static void bm$bodies(Level level, Entity proj, Vec3 from, Vec3 to, AABB box, Predicate<Entity> pred, float margin, CallbackInfoReturnable<EntityHitResult> cir) {
		if (!(level instanceof ServerLevel) || !Bodies.any(level)) return;
		double best = Double.MAX_VALUE; Entity hit = null; Vec3 at = null;
		for (Entity e : level.getEntities(proj, box, pred)) {
			if (Bodies.of(e) != null) continue;                    // (a custom host, or its click box: by its body, below)
			Optional<Vec3> o = e.getBoundingBox().inflate(margin).clip(from, to);
			if (o.isPresent()) {
				double d = from.distanceToSqr(o.get());
				if (d < best) { best = d; hit = e; at = o.get(); }
			}
		}
		for (Bodies.Body b : Bodies.near(level, box)) {
			if (b.host == proj || !pred.test(b.host)) continue;
			double t = b.clip(from, to, margin);
			if (t < 0) continue;
			Vec3 p = from.add(to.subtract(from).scale(t));
			double d = from.distanceToSqr(p);
			if (d < best) { best = d; hit = b.host; at = p; }
		}
		cir.setReturnValue(hit == null ? null : new EntityHitResult(hit, at));
	}

	@Inject(method = "getManyEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;FLnet/minecraft/world/level/ClipContext$Block;ZZ)Ljava/util/Collection;",
		at = @At("RETURN"), cancellable = true)
	private static void bm$bodiesMany(Level level, Entity proj, Vec3 from, Vec3 to, AABB box, Predicate<Entity> pred, float margin,
	                                  net.minecraft.world.level.ClipContext.Block clip, boolean a, boolean b, CallbackInfoReturnable<Collection<EntityHitResult>> cir) {
		if (!(level instanceof ServerLevel) || !Bodies.any(level)) return;
		List<EntityHitResult> out = new ArrayList<>();
		for (EntityHitResult h : cir.getReturnValue()) if (Bodies.of(h.getEntity()) == null) out.add(h);
		for (Bodies.Body body : Bodies.near(level, box)) {
			if (body.host == proj || !pred.test(body.host)) continue;
			double t = body.clip(from, to, margin);
			if (t >= 0) out.add(new EntityHitResult(body.host, from.add(to.subtract(from).scale(t))));
		}
		out.sort(Comparator.comparingDouble(h -> from.distanceToSqr(h.getLocation())));
		cir.setReturnValue(out);
	}
}
