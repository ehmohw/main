package net.blackmarket.companion.mixin.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** (3.2r) the GUI's render state, so a screen can hand it a picture-in-picture of its own (menu/FollowerPreview) */
@Mixin(GuiGraphicsExtractor.class)
public interface GuiStateAccess {
	@Accessor("guiRenderState") GuiRenderState bm$state();
}
