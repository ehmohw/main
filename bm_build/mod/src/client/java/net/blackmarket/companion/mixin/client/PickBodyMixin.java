package net.blackmarket.companion.mixin.client;

import net.blackmarket.companion.body.ClientBodies;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 3.2j: your crosshair finds a custom mob by its model (ClientBodies), not its host's plain box: what you point at is what
 * you hit, right-click or attack. Nearer than whatever the game found, the body wins; where the game found only the host's
 * (or its click box's) plain box and the ray misses the model, you're pointing past it - at the block behind, or nothing.
 */
@Mixin(LocalPlayer.class)
public class PickBodyMixin {
	private static final boolean DEBUG = Boolean.getBoolean("bmcompanion.debug");      // (the dev client: log what the crosshair found, once a second)
	@Inject(method = "raycastHitResult", at = @At("RETURN"), cancellable = true)
	private void bm$body(float pt, Entity camera, CallbackInfoReturnable<HitResult> cir) {
		LocalPlayer self = (LocalPlayer) (Object) this;
		if (camera == null || !(camera.level() instanceof net.minecraft.client.multiplayer.ClientLevel level)) return;
		HitResult got = cir.getReturnValue();
		boolean plain = got instanceof EntityHitResult eh && ClientBodies.pickableMember(level, eh.getEntity());
		Vec3 eye = camera.getEyePosition(pt);
		double range = self.entityInteractionRange();
		Vec3 to = eye.add(camera.getViewVector(pt).scale(range));
		EntityHitResult body = ClientBodies.pick(level, camera, eye, to, pt);
		EntityHitResult big = net.blackmarket.companion.life.Stomp.pick(level, camera, eye, camera.getViewVector(pt), range); if (big != null && (body == null || eye.distanceToSqr(big.getLocation()) < eye.distanceToSqr(body.getLocation()))) body = big;
		double gotD = got == null || got.getType() == HitResult.Type.MISS || plain ? Double.MAX_VALUE : eye.distanceToSqr(got.getLocation());
		if (DEBUG && level.getGameTime() % 20 == 0)
			org.slf4j.LoggerFactory.getLogger("bmcompanion").info("pick: game {} plain {} body {}", got == null ? null : got.getType() + (got instanceof EntityHitResult e2 ? " " + e2.getEntity() : ""),
				plain, body == null ? null : body.getEntity() + " at " + body.getLocation());
		if (body != null && eye.distanceToSqr(body.getLocation()) < gotD) cir.setReturnValue(body);
		else if (plain) cir.setReturnValue(camera.pick(self.blockInteractionRange(), pt, false));
	}
}
