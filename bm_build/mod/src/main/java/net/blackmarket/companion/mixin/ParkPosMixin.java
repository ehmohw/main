package net.blackmarket.companion.mixin;

import net.blackmarket.companion.Park;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 3.4m (Park): while ParkSaveMixin writes a player from a pack world, the file gets the Overworld's spawn, at rest. */
@Mixin(ServerPlayer.class)
public class ParkPosMixin {
	@Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
	private void bm$spot(ValueOutput out, CallbackInfo ci) {
		Vec3 s = Park.SPOT.get();
		if (s == null) return;
		out.putString("Dimension", "minecraft:overworld");
		out.store("Pos", Vec3.CODEC, s);
		out.store("Motion", Vec3.CODEC, Vec3.ZERO);
		out.putDouble("fall_distance", 0);
		out.discard("RootVehicle");
	}
}
