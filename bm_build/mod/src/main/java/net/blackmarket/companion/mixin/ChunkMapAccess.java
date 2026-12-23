package net.blackmarket.companion.mixin;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.server.level.ChunkMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 3.6z (life/Arrivals): the entities the game is showing to players, by id */
@Mixin(ChunkMap.class)
public interface ChunkMapAccess {
	@Accessor("entityMap") Int2ObjectMap<?> bm$tracked();
}
