package net.blackmarket.companion.mixin;

import net.minecraft.server.level.ChunkMap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.UpdateInterval;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * 3.4m: A BODY KEPT TOGETHER - a custom mob's host (a pack mob: tagged bm.*) is sent to players every tick, as its parts are.
 * A wolf is sent every third tick, so the client got the parts' new places each tick but the host's only every third: the
 * two drifted apart between, and the body slid on its host. (Positions only; nothing is saved.)
 */
@Mixin(ChunkMap.class)
public class HostSyncMixin {
	@ModifyArg(method = "addEntity", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/server/level/ChunkMap$TrackedEntity;<init>(Lnet/minecraft/server/level/ChunkMap;Lnet/minecraft/world/entity/Entity;ILnet/minecraft/world/entity/UpdateInterval;Z)V"), index = 3)
	private UpdateInterval bm$everyTick(ChunkMap self, Entity e, int range, UpdateInterval every, boolean delta) {
		if (!(e instanceof Mob)) return every;
		for (String t : e.entityTags()) if (t.startsWith("bm.")) return UpdateInterval.periodic(1);
		return every;
	}
}
