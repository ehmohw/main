package net.blackmarket.companion.mixin.client;

import net.blackmarket.companion.menu.TradeBank;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ScrollableLayout;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** (3.2j) The trade screen, with your Banker's Card: your Rat Bank balance of the currencies these trades cost, over the screen, and a
 *  small gold coin on each trade your pockets are short for but your bank covers (hover the trade: how much the bank puts in, under the screen). Without the
 *  card - or a server without the mod - nothing is drawn. */
@Mixin(MerchantScreen.class)
public abstract class MerchantScreenMixin extends AbstractContainerScreen<MerchantMenu> {
	@Shadow private ScrollableLayout tradeArea;      // (3.3a: 26.4 lists the trades as buttons in a scroll area - no more scrollOff)
	@Unique private double bm$savedScroll;

	protected MerchantScreenMixin() { super(null, null, null); }

	/** Preserve trade list scroll position when MerchantScreen rebuilds tradeArea on offer updates (e.g. Vesper & BM traders). */
	@Inject(method = "tradesChanged", at = @At("HEAD"))
	private void bm$saveTradeScroll(CallbackInfo ci) {
		this.bm$savedScroll = this.tradeArea != null ? this.tradeArea.getScrollAmount() : 0.0;
	}

	@Inject(method = "tradesChanged", at = @At("TAIL"))
	private void bm$restoreTradeScroll(CallbackInfo ci) {
		if (this.tradeArea != null && this.bm$savedScroll > 0.0) {
			this.tradeArea.setScrollAmount(this.bm$savedScroll);
		}
	}

	@Inject(method = "extractContents", at = @At("TAIL"))
	private void bm$bankMarks(GuiGraphicsExtractor g, CallbackInfo ci) {
		if (!TradeBank.on || TradeBank.CUR.isEmpty()) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return;
		Inventory inv = mc.player.getInventory();
		List<net.minecraft.world.item.ItemStack> pay = List.of(this.menu.getSlot(0).getItem(), this.menu.getSlot(1).getItem());
		var offers = this.menu.getOffers();
		Set<String> used = new LinkedHashSet<>();
		for (MerchantOffer o : offers) for (var st : List.of(o.getCostA(), o.getCostB())) { String id = TradeBank.bmId(st); if (TradeBank.CUR.containsKey(id)) used.add(id); }
		if (used.isEmpty()) return;
		// the balance line, over the screen
		List<Component> parts = new ArrayList<>();
		for (String id : used) { var c = TradeBank.CUR.get(id); parts.add(Component.literal(String.format("%,d ", c.bal())).withColor(0xFFFFFF).append(Component.literal(c.name()).withColor(c.col()))); }
		Component line = Component.literal("Your Rat Bank: ").withColor(0xE8D27A);
		for (int i = 0; i < parts.size(); i++) { if (i > 0) line = line.copy().append(Component.literal("  ·  ").withColor(0x808080)); line = line.copy().append(parts.get(i)); }
		g.centeredText(this.font, line, this.leftPos + this.imageWidth / 2, this.topPos - 11, 0xFFFFFFFF);
		// the marks: a trade the bank tops up
		g.nextStratum();
		if (tradeArea == null) return;
		int top = tradeArea.getY(), bot = top + tradeArea.getHeight();
		List<AbstractWidget> btns = new ArrayList<>();
		((ScrollableLayoutAccess) tradeArea).bm$content().visitWidgets(w -> { if (w instanceof TradeOfferAccess) btns.add(w); });
		for (AbstractWidget w : btns) {
			MerchantOffer o = ((TradeOfferAccess) w).bm$offer();
			int ta = TradeBank.topUp(inv, o.getCostA(), pay), tb = TradeBank.topUp(inv, o.getCostB(), pay);
			if (ta < 0 || tb < 0 || ta + tb == 0) continue;
			int x = w.getX() - 1, y = w.getY() + 1;      // (the cost's top-left corner - the button draws it at +5,+1 - its count is bottom-right)
			if (y < top || y + 6 > bot) continue;      // (scrolled out of the list)
			g.fill(x, y, x + 6, y + 6, 0xFF6A4A10); g.fill(x + 1, y + 1, x + 5, y + 5, 0xFFFFCF40); g.fill(x + 2, y + 2, x + 3, y + 3, 0xFFFFF2B0);
			if (w.isHovered()) {      // (hovering the trade: what the bank puts in, under the screen)
				Component tip = Component.literal("This trade: ").withColor(0xE8D27A);
				boolean first = true;
				for (var st : List.of(o.getCostA(), o.getCostB())) {
					int n = TradeBank.topUp(inv, st, pay);
					if (n <= 0) continue;
					tip = tip.copy().append(Component.literal((first ? "" : ", ") + "+" + n + " " + TradeBank.CUR.get(TradeBank.bmId(st)).name()).withColor(0xFFFFFF));
					first = false;
				}
				tip = tip.copy().append(Component.literal(" from your account").withColor(0xE8D27A));
				g.centeredText(this.font, tip, this.leftPos + this.imageWidth / 2, this.topPos + this.imageHeight + 3, 0xFFFFFFFF);
			}
		}
	}
}
