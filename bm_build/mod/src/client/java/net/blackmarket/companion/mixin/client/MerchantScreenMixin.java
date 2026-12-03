package net.blackmarket.companion.mixin.client;

import net.blackmarket.companion.menu.TradeBank;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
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
	@Shadow private int scrollOff;

	protected MerchantScreenMixin() { super(null, null, null); }

	@Inject(method = "extractContents", at = @At("TAIL"))
	private void bm$bankMarks(GuiGraphicsExtractor g, int mx, int my, float a, CallbackInfo ci) {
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
		int y0 = this.topPos + 18;
		for (int i = 0; i < 7 && i + scrollOff < offers.size(); i++) {
			MerchantOffer o = offers.get(i + scrollOff);
			int ta = TradeBank.topUp(inv, o.getCostA(), pay), tb = TradeBank.topUp(inv, o.getCostB(), pay);
			if (ta < 0 || tb < 0 || ta + tb == 0) continue;
			int x = this.leftPos + 4, y = y0 + i * 20 + 1;      // (the cost's top-left corner: its count is bottom-right)
			g.fill(x, y, x + 6, y + 6, 0xFF6A4A10); g.fill(x + 1, y + 1, x + 5, y + 5, 0xFFFFCF40); g.fill(x + 2, y + 2, x + 3, y + 3, 0xFFFFF2B0);
			int bx = this.leftPos + 5, by = y0 + i * 20;
			if (mx >= bx && mx < bx + 88 && my >= by && my < by + 20) {      // (hovering the trade: what the bank puts in, under the screen)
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
