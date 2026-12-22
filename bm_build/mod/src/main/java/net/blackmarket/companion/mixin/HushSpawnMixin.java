package net.blackmarket.companion.mixin;

import net.blackmarket.companion.body.Hush;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/** 3.5y (Hush): on a Dread Night the game's spawner doesn't run; near a Dread Totem or a Golden Donado it makes no monsters. */
@Mixin(NaturalSpawner.class)
public abstract class HushSpawnMixin {
	@Inject(method = "spawnForChunk", at = @At("HEAD"), cancellable = true)
	private static void bm$still(ServerLevel level, LevelChunk chunk, NaturalSpawner.SpawnState state, List<MobCategory> categories, CallbackInfo ci) {
		if (Hush.still(level)) ci.cancel();
	}

	@Inject(method = "isValidSpawnPostitionForType", at = @At("HEAD"), cancellable = true)
	private static void bm$ward(ServerLevel level, MobCategory category, StructureManager sm, ChunkGenerator gen, MobSpawnSettings.SpawnerData data, BlockPos.MutableBlockPos pos, double d,
			CallbackInfoReturnable<Boolean> cir) {
		if (category == MobCategory.MONSTER && Hush.warded(level, pos)) cir.setReturnValue(false);
	}
}
