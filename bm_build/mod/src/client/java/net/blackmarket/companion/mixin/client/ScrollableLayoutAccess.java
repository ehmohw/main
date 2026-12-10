package net.blackmarket.companion.mixin.client;

import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.layouts.Layout;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** (3.3a) what a scroll area holds - its own visitWidgets stops at the scroll box (MerchantScreenMixin walks the trade buttons) */
@Mixin(ScrollableLayout.class)
public interface ScrollableLayoutAccess {
	@Accessor("content") Layout bm$content();
}
