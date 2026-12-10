package net.blackmarket.companion.mixin.client;

import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** (3.3a) 26.4's trade screen draws each trade as its own button: the trade it shows, for MerchantScreenMixin's bank marks */
@Mixin(targets = "net.minecraft.client.gui.screens.inventory.MerchantScreen$TradeOfferButton")
public interface TradeOfferAccess {
	@Accessor("offer") MerchantOffer bm$offer();
}
