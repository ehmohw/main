package net.blackmarket.companion.mixin.client;

import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 3.7x: a part's own pose as the pack has it now, before life/Anim bends it (its renderState() is the bent one) */
@Mixin(Display.class)
public interface DisplayStateAccess {
	@Accessor("renderState") Display.RenderState bm$raw();
}
