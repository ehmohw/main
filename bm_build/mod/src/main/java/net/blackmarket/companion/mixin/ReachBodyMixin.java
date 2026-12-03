package net.blackmarket.companion.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.blackmarket.companion.body.Bodies;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 3.2j: a blow or a right-click on a custom mob's body (the client aims by the model: PickBodyMixin) is in reach when the
 * body is - the server's reach check measures to the whole body's box, not just the host's (or its click box's) plain one.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public class ReachBodyMixin {
	@WrapOperation(method = { "handleAttack", "handleInteract" },
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getBoundingBox()Lnet/minecraft/world/phys/AABB;"), require = 2)
	private AABB bm$body(Entity e, Operation<AABB> op) {
		AABB box = op.call(e);
		Bodies.Body b = Bodies.of(e);
		return b == null ? box : box.minmax(b.bounds());
	}
}
