package net.blackmarket.companion.mixin.client;

import net.blackmarket.companion.body.ClientBodies;
import net.blackmarket.companion.net.BmPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 4.4c, the owner: "Using the pick block key on a follower should open up their menu." (life/Front) */
@Mixin(Minecraft.class)
public class PickKeyMixin {
	@Inject(method = "pickBlockOrEntity", at = @At("HEAD"), cancellable = true)
	private void bm$front(CallbackInfo ci) {
		Minecraft mc = (Minecraft) (Object) this;
		if (!(mc.hitResult instanceof EntityHitResult h) || mc.level == null || !ClientPlayNetworking.canSend(BmPayload.ToServer.TYPE)) return;
		var hitEnt = h.getEntity();
		var resolved = mc.level.getEntity(ClientBodies.hostOf(hitEnt));
		if (!(resolved instanceof net.minecraft.world.entity.TamableAnimal) && hitEnt.getVehicle() instanceof net.minecraft.world.entity.TamableAnimal v) resolved = v;
		if (!(resolved instanceof net.minecraft.world.entity.TamableAnimal) && hitEnt instanceof net.minecraft.world.entity.TamableAnimal t0) resolved = t0;
		if (!(resolved instanceof net.minecraft.world.entity.TamableAnimal f)) return;
		CompoundTag t = new CompoundTag(); t.putString("op", "front"); t.putInt("id", f.getId());
		ClientPlayNetworking.send(new BmPayload.ToServer(t)); ci.cancel();
	}
}
