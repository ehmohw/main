package net.blackmarket.companion.mixin;

import net.blackmarket.companion.ui.Bank;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.MerchantContainer;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

/** Picking a trade (the game then moves its payment in from your pockets): with your Banker's Card, what your pockets are short
 *  of, of a currency the Rat Bank keeps, comes out of your account first (Bank.payFor). Nothing else about trading changes. */
@Mixin(MerchantMenu.class)
public abstract class MerchantPayMixin {
	@Shadow @Final private Merchant trader;
	@Shadow @Final private MerchantContainer tradeContainer;

	@Inject(method = "tryMoveItems", at = @At("HEAD"))
	private void bm$payFromBank(int i, CallbackInfo ci) {
		try {
			if (!(trader.getTradingPlayer() instanceof ServerPlayer p)) return;
			MerchantMenu self = (MerchantMenu) (Object) this;
			if (i < 0 || i >= self.getOffers().size()) return;
			MerchantOffer o = self.getOffers().get(i);
			List<ItemStack> costs = new ArrayList<>();
			costs.add(o.getCostA());
			costs.add(o.getCostB());
			Bank.payFor(p, costs, List.of(tradeContainer.getItem(0), tradeContainer.getItem(1)));
		} catch (Exception e) {
			org.slf4j.LoggerFactory.getLogger("bmcompanion").warn("Black Market: paying a trade from the bank failed", e);
		}
	}

	/** (3.2j) a trader's screen opened on the server: tell the player's client what their bank holds, for the offers' marks */
	@Inject(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/item/trading/Merchant;)V", at = @At("RETURN"))
	private void bm$tellBank(int id, net.minecraft.world.entity.player.Inventory inv, Merchant m, CallbackInfo ci) {
		try { if (inv.player instanceof ServerPlayer p) Bank.tradeInfo(p); }
		catch (Exception e) { org.slf4j.LoggerFactory.getLogger("bmcompanion").warn("Black Market: the trade screen's bank line failed", e); }
	}
}
