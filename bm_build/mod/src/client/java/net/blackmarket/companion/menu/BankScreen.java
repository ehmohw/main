package net.blackmarket.companion.menu;

import com.mojang.blaze3d.platform.InputConstants;
import net.blackmarket.companion.net.BmPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.dialog.DialogConnectionAccess;
import net.minecraft.client.gui.screens.dialog.MultiButtonDialogScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.*;
import java.util.function.Consumer;

/**
 * THE RAT BANK, as the mod draws it: one counting table instead of an account page, a currencies page and a page per currency.
 *   left: every currency the bank keeps, as a coin slot with your balance on it; click one to pick it;
 *   right: the one picked - in your account, on you - with Deposit 1 / 10 / 64 / all and Take 1 / 10 / 64 / all;
 *   below the coins: the account's other buttons (Deposit everything, Savings, Exchange, Auto-deposit, Send, the Pots), as they
 *   always were - they open the bank's own pages, whose "« Your account" comes back here.
 * The server end (ui/Bank) reads the bank's scores and runs its functions. Without it, the bank's own pages (BmDialogScreen).
 */
public class BankScreen extends MultiButtonDialogScreen {
	static final int FELT = 0x23452F, GOLD = 0xFFCF40;
	static final int[] AMTS = {1, 10, 64, 0};          // (0: all)

	record Cur(String id, String name, int col, int bal, int held, ItemStack stack) {}

	private final MultiActionDialog front;
	private final boolean gutter;                     // (the vault's Gutter Bank, else the Rat Bank)
	private final List<ActionButton> extra = new ArrayList<>();
	private final List<Cur> cur = new ArrayList<>();
	private String pick;
	private String flash; private long flashAt;

	private int x0, y0, w, h, gx, gy, px, py, pw;
	static final int GC = 5, CELL = 22;

	public BankScreen(Screen prev, MultiActionDialog front, DialogConnectionAccess access) {
		super(prev, front, access);
		this.front = front;
		this.gutter = isGutter(front);
		for (ActionButton b : front.actions()) { int c = BmMenus.code(b); if (gutter ? c < 7970 || c > 7978 : c != 4094) extra.add(b); }
		ask(op("open"), null);
	}

	private String op(String o) { return (gutter ? "gb_" : "bank_") + o; }

	/** the Rat Bank's account page (Currencies ›, Deposit everything) */
	public static boolean isRat(MultiActionDialog d) {
		boolean cur = false, every = false;
		for (ActionButton b : d.actions()) { int c = BmMenus.code(b); cur |= c == 4094; every |= c == 4071; }
		return cur && every && d.common().title().getString().contains("Rat Bank");
	}

	/** the Gutter Bank's account page (its coins' buttons, Deposit everything) */
	public static boolean isGutter(MultiActionDialog d) {
		boolean coins = false, every = false;
		for (ActionButton b : d.actions()) { int c = BmMenus.code(b); coins |= c == 7970; every |= c == 7840; }
		return coins && every && d.common().title().getString().toUpperCase().contains("GUTTER BANK");
	}

	public static boolean isFront(MultiActionDialog d) { return isRat(d) || isGutter(d); }

	private void ask(String op, Consumer<CompoundTag> more) {
		CompoundTag t = new CompoundTag();
		t.putString("op", op);
		if (more != null) more.accept(t);
		ClientPlayNetworking.send(new BmPayload.ToServer(t));
	}

	public void update(CompoundTag t) {
		cur.clear();
		for (Tag x : t.getListOrEmpty("cur")) {
			if (!(x instanceof CompoundTag c)) continue;
			ItemStack st = new ItemStack(Items.PAPER);
			Identifier m = Identifier.tryParse(c.getStringOr("model", ""));
			if (m != null) st.set(DataComponents.ITEM_MODEL, m);
			cur.add(new Cur(c.getStringOr("id", ""), c.getStringOr("name", "?"), c.getIntOr("col", 0xFFFFFF), c.getIntOr("bal", 0), c.getIntOr("held", 0), st));
		}
		if (pick == null || picked() == null) {
			// (open on the first currency you have any of, else the first)
			pick = cur.isEmpty() ? null : cur.get(0).id;
			for (Cur c : cur) if (c.bal > 0 || c.held > 0) { pick = c.id; break; }
		}
	}

	public void flash(String s) { flash = s; flashAt = System.currentTimeMillis(); }

	private Cur picked() { for (Cur c : cur) if (c.id.equals(pick)) return c; return null; }

	// ================================================================ layout
	@Override
	protected void repositionElements() {
		super.repositionElements();
		w = Math.min(340, this.width - 8); h = Math.min(226, this.height - 6);
		x0 = (this.width - w) / 2; y0 = (this.height - h) / 2;
		gx = x0 + 10; gy = y0 + 42;
		px = gx + GC * CELL + 12; py = y0 + 32; pw = x0 + w - 10 - px;
	}

	private int rowsOfCoins() { return Math.max(1, (cur.size() + GC - 1) / GC); }
	private int extraY() { return gy + rowsOfCoins() * CELL + 6; }

	static String abbr(int n) {
		if (n < 1000) return String.valueOf(n);
		if (n < 10000) return String.format(Locale.ROOT, "%.1fk", n / 1000.0).replace(".0k", "k");
		if (n < 1000000) return (n / 1000) + "k";
		return (n / 1000000) + "M";
	}

	private static String amt(int a) { return a == 0 ? "All" : String.valueOf(a); }

	// ================================================================ drawing
	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
		Font f = this.font;
		new Theme.Bank().body(g, x0, y0, x0 + w, y0 + h, GOLD);
		// (the band: dark green leather, a gold edge)
		int bx1 = x0 + w - 3, by1 = y0 + 24;
		Pixel.rect(g, x0 + 3, y0 + 3, bx1, by1, 0xFF14301F);
		Pixel.rect(g, x0 + 3, by1 - 2, bx1, by1, 0xFF9A7418);
		Pixel.rect(g, x0 + 3, by1, bx1, by1 + 1, 0xFF000000);
		Identifier card = BmMenus.itemNamed(gutter ? "Gutter Coin" : "Banker's Card");
		if (card != null) g.item(stack(card), x0 + 7, y0 + 5);
		Component title = Component.literal(gutter ? "THE GUTTER BANK" : "THE RAT BANK").withStyle(Style.EMPTY.withBold(true));
		g.text(f, title, x0 + 27, y0 + 9, 0xFF000000 | GOLD, true);
		g.text(f, Component.literal(gutter ? "coins and spoils" : "your account"), x0 + 27 + f.width(title) + 8, y0 + 9, 0xFFB8D8C0, true);
		new Theme.Bank().headerDeco(g, x0, y0, x0 + w, by1, GOLD);

		// (the coins)
		g.text(f, Component.literal(gutter ? "Coins and spoils" : "Currencies"), gx, gy - 10, 0xFFE8F0D8, true);
		Pixel.well(g, gx - 2, gy - 2, gx + GC * CELL + 2, gy + rowsOfCoins() * CELL + 2, 0x10241A);
		Cur hover = null;
		List<Runnable> over = new ArrayList<>();
		for (int i = 0; i < cur.size(); i++) {
			Cur c = cur.get(i);
			int sx = gx + (i % GC) * CELL, sy = gy + (i / GC) * CELL;
			boolean sel = c.id.equals(pick), hov = in(mx, my, sx, sy, CELL, CELL);
			Pixel.rect(g, sx + 1, sy + 1, sx + CELL - 1, sy + CELL - 1, sel ? 0xFF000000 | GOLD : 0xFF0C1A12);
			Pixel.slot(g, sx + 2, sy + 2);
			g.item(c.stack, sx + 3, sy + 3);
			if (c.bal == 0) over.add(() -> Pixel.rect(g, sx + 3, sy + 3, sx + 19, sy + 19, 0x90101010));
			if (c.bal > 0) { String s = abbr(c.bal); over.add(() -> g.text(f, Component.literal(s), sx + 20 - f.width(s), sy + 12, 0xFFFFFFFF, true)); }
			if (c.held > 0) over.add(() -> { Pixel.rect(g, sx + 3, sy + 3, sx + 6, sy + 6, 0xFF000000); Pixel.rect(g, sx + 3, sy + 3, sx + 5, sy + 5, 0xFF7AFF7A); });
			if (hov) { over.add(() -> Pixel.rect(g, sx + 3, sy + 3, sx + 19, sy + 19, 0x60FFFFFF)); hover = c; }
		}
		if (cur.isEmpty()) g.text(f, Component.literal("Counting..."), gx + 4, gy + 6, 0xFFB8D8C0, true);

		// (the account's other buttons)
		int ey = extraY();
		ActionButton extraHover = null;
		for (int i = 0; i < extra.size(); i++) {
			ActionButton b = extra.get(i);
			int bw = GC * CELL, bx = gx, by = ey + i * 15;
			boolean hov = in(mx, my, bx, by, bw, 14);
			Pixel.button(g, bx, by, bw, 14, 0x2F5C3F, hov, false);
			Component l = b.button().label();
			g.text(f, Component.literal(f.plainSubstrByWidth(l.getString(), bw - 6)).withStyle(Style.EMPTY.withColor(BmMenus.accent(l, 0xFFFFFF))), bx + 4, by + 3, 0xFFFFFFFF, true);
			if (hov) extraHover = b;
		}

		// (the one picked)
		Cur c = picked();
		Pixel.well(g, px - 2, py - 2, px + pw + 2, y0 + h - 30, 0x10241A);
		String tip = null;
		if (c != null) {
			g.pose().pushMatrix();
			g.pose().translate(px + 4, py + 4);
			g.pose().scale(2f, 2f);
			g.item(c.stack, 0, 0);
			g.pose().popMatrix();
			g.text(f, Component.literal(c.name).withStyle(Style.EMPTY.withBold(true)), px + 42, py + 6, 0xFF000000 | c.col, true);
			g.text(f, Component.literal("In your account  ").append(Component.literal(String.format(Locale.ROOT, "%,d", c.bal)).withStyle(Style.EMPTY.withColor(GOLD).withBold(true))),
				px + 42, py + 18, 0xFFB8D8C0, true);
			g.text(f, Component.literal("On you  ").append(Component.literal(String.format(Locale.ROOT, "%,d", c.held)).withStyle(Style.EMPTY.withColor(0xFFFFFF))),
				px + 42, py + 28, 0xFFB8D8C0, true);

			int ry = py + 46;
			for (int row = 0; row < 2; row++) {
				boolean dep = row == 0;
				int have = dep ? c.held : c.bal;
				g.text(f, Component.literal(dep ? "Deposit" : "Take out"), px + 4, ry + 4, dep ? 0xFF7AFF7A : 0xFFFFD27A, true);
				int bx = px + 50, bw = (pw - 54 - 6) / 4;
				for (int k = 0; k < 4; k++) {
					int n = AMTS[k];
					boolean ok = have > 0;
					int x = bx + k * (bw + 2);
					boolean hov = in(mx, my, x, ry, bw, 16);
					Pixel.button(g, x, ry, bw, 16, dep ? 0x3E7A52 : 0x8A6A2A, hov && ok, !ok);
					g.centeredText(f, Component.literal(amt(n)), x + bw / 2, ry + 4, ok ? 0xFFFFFFFF : 0xFF8A8A8A);
					if (hov && ok) tip = (dep ? "Put " : "Take ") + (n == 0 ? "all " + String.format(Locale.ROOT, "%,d", have) : (n > have ? have : n) + "") + " " + c.name + (dep ? " into your account" : " out");
				}
				ry += 22;
			}
			int ly = ry + 4;
			for (var l : f.split(Component.literal(gutter ? "The Armory and the shops pay from here first, then from your pockets. A dot on a coin: you carry some."
				: "Kept against your name: safe from death, lava and thieves. A dot on a coin: you carry some."), pw - 8)) { g.text(f, l, px + 4, ly, 0xFF7E9A88, false); ly += 10; }
		}

		// (back / close)
		int cy = y0 + h - 24;
		ActionButton exit = front.exitAction().orElse(null);
		boolean hasBack = exit != null && exit.action().isPresent();
		int cx = x0 + w - 60;
		boolean ch = in(mx, my, cx, cy, 50, 16);
		Pixel.button(g, cx, cy, 50, 16, 0x5E7A68, ch, false);
		g.centeredText(f, Component.literal("Close"), cx + 25, cy + 4, 0xFFFFFFFF);
		if (hasBack) {
			int bx = cx - 82;
			boolean bh = in(mx, my, bx, cy, 78, 16);
			Pixel.button(g, bx, cy, 78, 16, 0x5E7A68, bh, false);
			g.centeredText(f, exit.button().label(), bx + 39, cy + 4, 0xFFFFFFFF);
		}

		g.nextStratum();
		for (Runnable r : over) r.run();

		if (flash != null && System.currentTimeMillis() - flashAt < 3500) g.text(f, Component.literal(flash), gx, y0 + h - 20, 0xFFFFE080, true);

		if (hover != null) {
			List<Component> tl = new ArrayList<>();
			tl.add(Component.literal(hover.name).withStyle(Style.EMPTY.withColor(hover.col)));
			tl.add(Component.literal("In your account: " + String.format(Locale.ROOT, "%,d", hover.bal)).withStyle(Style.EMPTY.withColor(GOLD)));
			tl.add(Component.literal("On you: " + String.format(Locale.ROOT, "%,d", hover.held)).withStyle(Style.EMPTY.withColor(0xAAAAAA)));
			g.setComponentTooltipForNextFrame(f, tl, mx, my);
		} else if (extraHover != null) {
			Component tt = extraHover.button().tooltip().orElse(extraHover.button().label());
			g.setComponentTooltipForNextFrame(f, List.of(extraHover.button().label(), tt), mx, my);
		} else if (tip != null) g.setTooltipForNextFrame(f, Component.literal(tip), mx, my);
	}

	private static boolean in(double mx, double my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }

	private final Map<Identifier, ItemStack> stacks = new HashMap<>();
	private ItemStack stack(Identifier m) { return stacks.computeIfAbsent(m, k -> { ItemStack s = new ItemStack(Items.PAPER); s.set(DataComponents.ITEM_MODEL, k); return s; }); }

	// ================================================================ input
	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
		double mx = e.x(), my = e.y();
		if (e.button() != InputConstants.MOUSE_BUTTON_LEFT) return false;
		for (int i = 0; i < cur.size(); i++) {
			int sx = gx + (i % GC) * CELL, sy = gy + (i / GC) * CELL;
			if (in(mx, my, sx, sy, CELL, CELL)) { click(); pick = cur.get(i).id; return true; }
		}
		int ey = extraY();
		for (int i = 0; i < extra.size(); i++) {
			int bw = GC * CELL, bx = gx, by = ey + i * 15;
			if (in(mx, my, bx, by, bw, 14)) { click(); press(extra.get(i)); return true; }
		}
		Cur c = picked();
		if (c != null) {
			int ry = py + 46;
			for (int row = 0; row < 2; row++) {
				boolean dep = row == 0;
				int have = dep ? c.held : c.bal;
				int bx = px + 50, bw = (pw - 54 - 6) / 4;
				for (int k = 0; k < 4; k++) {
					int x = bx + k * (bw + 2);
					if (!in(mx, my, x, ry, bw, 16)) continue;
					if (have <= 0) { flash(dep ? "You have no " + c.name + " on you." : "No " + c.name + " in your account."); return true; }
					click();
					int n = AMTS[k];
					ask(op(dep ? "dep" : "take"), t -> { t.putString("cur", c.id); t.putInt("n", n); });
					return true;
				}
				ry += 22;
			}
		}
		int cy = y0 + h - 24, cx = x0 + w - 60;
		if (in(mx, my, cx, cy, 50, 16)) { click(); shut(); return true; }
		ActionButton exit = front.exitAction().orElse(null);
		if (exit != null && exit.action().isPresent() && in(mx, my, cx - 82, cy, 78, 16)) { click(); press(exit); return true; }
		return false;
	}

	private void press(ActionButton b) { runAction(b.action().flatMap(x -> x.createAction(Map.of())), front.common().afterAction()); }

	@Override
	public boolean keyPressed(KeyEvent e) {
		int k = e.key();
		// (arrows walk the coins)
		int i = -1;
		for (int j = 0; j < cur.size(); j++) if (cur.get(j).id.equals(pick)) i = j;
		if (i >= 0) {
			int d = k == InputConstants.KEY_LEFT ? -1 : k == InputConstants.KEY_RIGHT ? 1 : k == InputConstants.KEY_UP ? -GC : k == InputConstants.KEY_DOWN ? GC : 0;
			if (d != 0) { int n = i + d; if (n >= 0 && n < cur.size()) pick = cur.get(n).id; return true; }
		}
		if (this.minecraft.options.keyInventory.matches(e)) { onClose(); return true; }
		return super.keyPressed(e);
	}

	/** close, sending nothing (Esc - onClose - runs the page's own exit, as the game's dialog would) */
	public void shut() { runAction(Optional.empty(), net.minecraft.server.dialog.DialogAction.CLOSE); }

	private void click() { this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F)); }
}
