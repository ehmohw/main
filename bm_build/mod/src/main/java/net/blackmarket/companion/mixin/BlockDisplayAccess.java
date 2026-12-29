package net.blackmarket.companion.mixin;

import net.minecraft.world.entity.Display;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** 3.2j: a block display's block (a part made of one fills its unit cube) */
@Mixin(Display.BlockDisplay.class)
public interface BlockDisplayAccess {
	@Invoker("getBlockState") BlockState bm$block();
	@Invoker("setBlockState") void bm$block(BlockState s);
}
