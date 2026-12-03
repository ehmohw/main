package net.blackmarket.companion.menu;

import com.mojang.blaze3d.platform.InputConstants;
import net.blackmarket.companion.net.BmPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.dialog.DialogConnectionAccess;
import net.minecraft.client.gui.screens.dialog.MultiButtonDialogScreen;
import net.minecraft.client.input.CharacterEvent;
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
 * THE RAT BANK and THE GUTTER BANK, as the mod draws them: one counting table instead of an account page, a currencies page and
 * a page per currency.
 *   left: every currency the bank keeps, by name, with your balance - click one (or Up / Down) to pick it;
 *   right: the one picked - in your account, in your pockets - then HOW MANY (type a number, or - / +, or 1 / 10 / 64 / All),
 *   then two buttons that say what they'll do ("Deposit 250", "Take out 250"), grey when they can't. A take bigger than your
 *   pockets hold says so before you press it.
 *   below: the account's other buttons (Deposit everything, Savings, Exchange, ... and the way back), which open the bank's own
 *   pages; their "« Your account" comes back here.
 * The amount is the mod's alone: the datapack's pages offer 1, 10 or all. The server end (ui/Bank, ui/Gutter) runs the bank's
 * own functions with it. Without the mod, the bank's own pages (drawn by BmDialogScreen).
 */
public class BankScreen extends MultiButtonDialogScreen {
	static final int GOLD = 0xFFCF40, DEP = 0x3E7A52, TAKE = 0x8A6A2A, MUTED = 0xFF8FAE98, TEXT = 0xFFE8F0D8;
	static final int ROW = 14, MAX = 999_999;

	record Cur(String id, String item, String name, int col, int bal, int held, ItemStack stack) {}

	private final MultiActionDialog front;
	private final boolean gutter;                     // (the vault's Gutter Bank, else the Rat Bank)
	private final List<ActionButton> extra = new ArrayList<>();
	private final List<Cur> cur = new ArrayList<>();
	private final Hits hits = new Hits();
	private String pick;
	private int amount = 1;                           // (how many; with `all`, everything there is)
	private boolean all, typing;                      // (typing: the next digit adds on, rather than starting a new number)
	private int listScroll;
	private boolean loaded;
	private String flash; private long flashAt;

	private int x0, y0, w, h, lx, ly, lw, px, py, pw;

	public BankScreen(Screen prev, MultiActionDialog front, DialogConnectionAccess access) {
		super(prev, front, access);
		this.front = front;
		this.gutter = isGutter(front);
		for (ActionButton b : front.actions()) { int c = BmMenus.code(b); if (gutter ? c < 7970 || c > 7978 : c != 4094) extra.add(b); }
		front.exitAction().filter(b -> b.action().isPresent()).ifPresent(extra::add);    // ("« Rat Pack", "« The Office")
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
			cur.add(new Cur(c.getStringOr("id", ""), c.getStringOr("item", c.getStringOr("id", "")), c.getStringOr("name", "?"), c.getIntOr("col", 0xFFFFFF), c.getIntOr("bal", 0), c.getIntOr("held", 0), st));
		}
		loaded = true;
		if (pick == null || picked() == null) {
			// (open on the first currency you have any of, else the first)
			pick = cur.isEmpty() ? null : cur.get(0).id;
			for (Cur c : cur) if (c.bal > 0 || c.held > 0) { pick = c.id; break; }
		}
	}

	public void flash(String s) { flash = s; flashAt = System.currentTimeMillis(); }

	private Cur picked() { for (Cur c : cur) if (c.id.equals(pick)) return c; return null; }

	private void pickAt(int i) {
		if (i < 0 || i >= cur.size()) return;
		pick = cur.get(i).id;
		typing = false;
		int fit = rowsFit();
		if (i < listScroll) listScroll = i;
		if (i >= listScroll + fit) listScroll = i - fit + 1;
	}

	private int index() { for (int i = 0; i < cur.size(); i++) if (cur.get(i).id.equals(pick)) return i; return -1; }

	// ================================================================ how many
	/** what a deposit (dep) or a take would move now: the amount, but never more than there is */
	private int moves(Cur c, boolean dep) {
		int have = dep ? c.held : c.bal;
		return all ? have : Math.min(amount, have);
	}

	/** room in the player's pockets for more of this currency (whole free slots, and the rest of its own stacks) */
	private int room(Cur c) {
		var p = this.minecraft.player;
		if (p == null) return Integer.MAX_VALUE;
		var inv = p.getInventory();
		int r = 0;
		for (int i = 0; i < 36; i++) {
			ItemStack s = inv.getItem(i);
			if (s.isEmpty()) r += 64;
			else if (RatPackScreen.bmId(s).equals(c.item)) r += Math.max(0, s.getMaxStackSize() - s.getCount());
		}
		return r;
	}

	private void setAmount(int n) { all = false; amount = Math.max(0, Math.min(MAX, n)); typing = false; }

	private void press(Cur c, boolean dep) {
		int n = moves(c, dep);
		if (n <= 0) {
			flash(dep ? "You have no " + c.name + " on you." : all || amount > 0 ? "No " + c.name + " in your account." : "Type how many first.");
			return;
		}
		click();
		int send = all ? 0 : n;                       // (0: all - the bank's own "all", which also covers a balance past what fits)
		ask(op(dep ? "dep" : "take"), t -> { t.putString("cur", c.id); t.putInt("n", send); });
		typing = false;
	}

	// ================================================================ layout
	@Override
	protected void repositionElements() {
		super.repositionElements();
		w = Math.min(400, this.width - 8); h = Math.min(236, this.height - 6);
		x0 = (this.width - w) / 2; y0 = (this.height - h) / 2;
		lx = x0 + 8; ly = y0 + 42; lw = Math.min(150, (w - 24) * 2 / 5);
		px = lx + lw + 10; py = y0 + 32; pw = x0 + w - 8 - px;
	}

	/** the amount box takes typing for as long as the screen is open (the game sends typed characters only while asked to) */
	@Override
	public void added() {
		super.added();
		this.minecraft.textInputManager().startTextInput(this);
	}

	@Override
	public void removed() {
		this.minecraft.textInputManager().stopTextInput(this);
		super.removed();
	}

	private int rowsFit() { return Math.max(3, (y0 + h - 10 - ly) / ROW); }

	static String num(int n) { return String.format(Locale.ROOT, "%,d", n); }

	// ================================================================ drawing
	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
		Font f = this.font;
		hits.begin();
		new Theme.Bank().body(g, x0, y0, x0 + w, y0 + h, GOLD);
		// (the band: dark green leather, a gold edge; the close cross at its end)
		int bx1 = x0 + w - 3, by1 = y0 + 24;
		Pixel.rect(g, x0 + 3, y0 + 3, bx1, by1, 0xFF14301F);
		Pixel.rect(g, x0 + 3, by1 - 2, bx1, by1, 0xFF9A7418);
		Pixel.rect(g, x0 + 3, by1, bx1, by1 + 1, 0xFF000000);
		Identifier icon = BmMenus.itemNamed(gutter ? "Gutter Coin" : "Banker's Card");
		if (icon != null) g.item(stack(icon), x0 + 7, y0 + 5);
		Component title = Component.literal(gutter ? "THE GUTTER BANK" : "THE RAT BANK").withStyle(Style.EMPTY.withBold(true));
		g.text(f, title, x0 + 27, y0 + 9, 0xFF000000 | GOLD, true);
		g.text(f, Component.literal(gutter ? "coins and spoils" : "your account"), x0 + 27 + f.width(title) + 8, y0 + 9, 0xFFB8D8C0, true);
		String tip = null;
		int cx = x0 + w - 20, cy = y0 + 6;
		boolean ch = in(mx, my, cx, cy, 13, 13);
		Pixel.button(g, cx, cy, 13, 13, 0x6E3030, ch, false);
		g.centeredText(f, Component.literal("x"), cx + 7, cy + 2, 0xFFFFFFFF);
		hits.add(cx, cy, 13, 13, () -> { click(); shut(); });
		if (ch) tip = "Close";

		// (the list: every currency, its name and balance)
		g.text(f, Component.literal(gutter ? "Coins and spoils" : "Currencies"), lx, ly - 10, TEXT, true);
		g.text(f, Component.literal("in bank"), lx + lw - f.width("in bank"), ly - 10, MUTED, false);
		int fit = rowsFit();
		listScroll = Math.max(0, Math.min(listScroll, cur.size() - fit));
		Pixel.well(g, lx - 2, ly - 2, lx + lw + 2, ly + fit * ROW + 2, 0x10241A);
		Cur hover = null;
		for (int r = 0; r < fit && listScroll + r < cur.size(); r++) {
			int i = listScroll + r;
			Cur c = cur.get(i);
			int ry = ly + r * ROW;
			boolean sel = c.id.equals(pick), hov = in(mx, my, lx, ry, lw, ROW);
			if (sel) { Pixel.rect(g, lx, ry, lx + lw, ry + ROW, 0xFF000000 | GOLD); Pixel.rect(g, lx + 1, ry + 1, lx + lw - 1, ry + ROW - 1, 0xFF2F5C3F); }
			else if (hov) Pixel.rect(g, lx, ry, lx + lw, ry + ROW, 0xFF1C3A28);
			g.pose().pushMatrix();
			g.pose().translate(lx + 2, ry + 1);
			g.pose().scale(0.75f, 0.75f);
			g.item(c.stack, 0, 0);
			g.pose().popMatrix();
			String bal = num(c.bal);
			int nameW = lw - 20 - f.width(bal) - 6;
			g.text(f, Component.literal(f.plainSubstrByWidth(c.name, nameW)), lx + 17, ry + 3, c.bal > 0 || c.held > 0 ? 0xFF000000 | c.col : 0xFF6E8A78, true);
			g.text(f, Component.literal(bal), lx + lw - 3 - f.width(bal), ry + 3, c.bal > 0 ? 0xFFFFFFFF : 0xFF6E8A78, true);
			final int idx = i;
			hits.add(lx, ry, lw, ROW, () -> { click(); pickAt(idx); });
			if (hov) hover = c;
		}
		if (cur.size() > fit) {
			int bx = lx + lw + 3, view = fit * ROW;
			Pixel.rect(g, bx, ly, bx + 2, ly + view, 0xFF000000);
			int th = Math.max(8, view * fit / cur.size()), ty = ly + (view - th) * listScroll / Math.max(1, cur.size() - fit);
			Pixel.rect(g, bx, ty, bx + 2, ty + th, 0xFF000000 | GOLD);
		}
		if (!loaded) g.text(f, Component.literal("Counting..."), lx + 4, ly + 4, 0xFFB8D8C0, true);

		// (the one picked)
		Cur c = picked();
		Pixel.well(g, px - 2, py - 2, px + pw + 2, y0 + h - 8, 0x10241A);
		if (c != null) {
			g.pose().pushMatrix();
			g.pose().translate(px + 4, py + 3);
			g.pose().scale(2f, 2f);
			g.item(c.stack, 0, 0);
			g.pose().popMatrix();
			g.text(f, Component.literal(c.name).withStyle(Style.EMPTY.withBold(true)), px + 42, py + 4, 0xFF000000 | c.col, true);
			g.text(f, Component.literal("In the bank  ").append(Component.literal(num(c.bal)).withStyle(Style.EMPTY.withColor(GOLD).withBold(true))), px + 42, py + 16, 0xFFB8D8C0, true);
			g.text(f, Component.literal("In your pockets  ").append(Component.literal(num(c.held)).withStyle(Style.EMPTY.withColor(0xFFFFFF))), px + 42, py + 26, 0xFFB8D8C0, true);

			// (how many: - [ field ] +, then the quick amounts)
			int ay = py + 42;
			g.text(f, Component.literal("Amount"), px + 4, ay + 4, TEXT, true);
			int fx = px + 62, fw = Math.max(40, pw - 62 - 4 - 16);
			tip = stepper(g, f, mx, my, fx - 16, ay, "-", () -> { if (all) { all = false; amount = Math.max(c.bal, c.held); } setAmount(amount - 1); }, tip, "One less (scroll on the box: 1, Shift: 10)");
			Pixel.well(g, fx, ay, fx + fw, ay + 16, 0x0A160F);
			String shown = all ? "All" : amount == 0 && typing ? "" : String.valueOf(amount);
			boolean caret = (System.currentTimeMillis() / 500) % 2 == 0;
			g.text(f, Component.literal(shown), fx + fw / 2 - f.width(shown) / 2, ay + 4, 0xFFFFFFFF, true);
			if (caret) Pixel.rect(g, fx + fw / 2 + f.width(shown) / 2 + 1, ay + 3, fx + fw / 2 + f.width(shown) / 2 + 2, ay + 13, 0xFFFFFFFF);
			hits.add(fx, ay, fw, 16, () -> { typing = false; flash("Type a number - it goes in the box."); });
			if (in(mx, my, fx, ay, fw, 16)) tip = "Type a number, or scroll here to change it";
			tip = stepper(g, f, mx, my, fx + fw, ay, "+", () -> { if (all) { all = false; amount = Math.max(c.bal, c.held); } setAmount(amount + 1); }, tip, "One more (scroll on the box: 1, Shift: 10)");

			int qy = ay + 20, qn = 4, qw = (pw - 8 - (qn - 1) * 2) / qn;
			int[] quick = {1, 10, 64, -1};
			for (int k = 0; k < qn; k++) {
				int n = quick[k], qx = px + 4 + k * (qw + 2);
				boolean on = n < 0 ? all : !all && amount == n, hov = in(mx, my, qx, qy, qw, 14);
				Pixel.button(g, qx, qy, qw, 14, on ? 0x9A7418 : 0x2F5C3F, hov, false);
				g.centeredText(f, Component.literal(n < 0 ? "All" : String.valueOf(n)), qx + qw / 2, qy + 3, 0xFFFFFFFF);
				hits.add(qx, qy, qw, 14, () -> { click(); if (n < 0) { all = true; typing = false; } else setAmount(n); });
			}

			// (the two buttons, saying what they'll do)
			int by = qy + 20, bw = (pw - 8 - 4) / 2;
			int dn = moves(c, true), tn = moves(c, false);
			tip = action(g, f, mx, my, px + 4, by, bw, DEP, "Deposit " + (all ? "all " : "") + num(dn), dn > 0, () -> press(c, true), tip,
				dn > 0 ? "Put " + num(dn) + " " + c.name + " from your pockets into the bank  (Shift+Enter)" : c.held == 0 ? "You have none on you" : "Pick how many first");
			tip = action(g, f, mx, my, px + 8 + bw, by, bw, TAKE, "Take out " + (all ? "all " : "") + num(tn), tn > 0, () -> press(c, false), tip,
				tn > 0 ? "Take " + num(tn) + " " + c.name + " out of the bank, into your pockets  (Enter)" : c.bal == 0 ? "None in the bank" : "Pick how many first");
			int ny = by + 24;
			int room = room(c);
			if (tn > room) g.text(f, Component.literal("Only " + num(room) + " fit in your pockets - the rest drops at your feet."), px + 4, ny, 0xFFFFB050, false);
			else if (!all && amount > Math.max(c.bal, c.held) && amount > 0)
				g.text(f, Component.literal("That's more than you have - it moves what there is."), px + 4, ny, MUTED, false);

			// (the account's other buttons)
			int my0 = ny + 12;
			g.text(f, Component.literal(gutter ? "More at the Gutter Bank" : "More at the bank"), px + 4, my0, TEXT, true);
			int ew = (pw - 8 - 2) / 2;
			for (int i = 0; i < extra.size(); i++) {
				ActionButton b = extra.get(i);
				int ex = px + 4 + (i % 2) * (ew + 2), ey = my0 + 11 + (i / 2) * 15;
				if (ey + 14 > y0 + h - 10) break;
				boolean hov = in(mx, my, ex, ey, ew, 14);
				Pixel.button(g, ex, ey, ew, 14, 0x24503A, hov, false);
				Component l = b.button().label();
				g.text(f, Component.literal(f.plainSubstrByWidth(l.getString().trim(), ew - 6)).withStyle(Style.EMPTY.withColor(BmMenus.accent(l, 0xFFFFFF))), ex + 3, ey + 3, 0xFFFFFFFF, true);
				hits.add(ex, ey, ew, 14, () -> { click(); runAction(b.action().flatMap(x -> x.createAction(Map.of())), front.common().afterAction()); });
				if (hov) tip = b.button().tooltip().map(Component::getString).orElse(l.getString());
			}
		}

		if (flash != null && System.currentTimeMillis() - flashAt < 3500) {
			int fw2 = f.width(flash) + 8, fx2 = x0 + (w - fw2) / 2, fy2 = y0 + h - 22;
			Pixel.rect(g, fx2, fy2, fx2 + fw2, fy2 + 13, 0xE0101010);
			g.centeredText(f, Component.literal(flash), x0 + w / 2, fy2 + 3, 0xFFFFE080);
		}

		if (hover != null) {
			List<Component> tl = new ArrayList<>();
			tl.add(Component.literal(hover.name).withStyle(Style.EMPTY.withColor(hover.col)));
			tl.add(Component.literal("In the bank: " + num(hover.bal)).withStyle(Style.EMPTY.withColor(GOLD)));
			tl.add(Component.literal("In your pockets: " + num(hover.held)).withStyle(Style.EMPTY.withColor(0xAAAAAA)));
			g.setComponentTooltipForNextFrame(f, tl, mx, my);
		} else if (tip != null) g.setTooltipForNextFrame(f, Component.literal(tip), mx, my);
		hits.end();
	}

	private String stepper(GuiGraphicsExtractor g, Font f, int mx, int my, int x, int y, String label, Runnable r, String tip, String says) {
		boolean hov = in(mx, my, x, y, 16, 16);
		Pixel.button(g, x, y, 16, 16, 0x2F5C3F, hov, false);
		g.centeredText(f, Component.literal(label), x + 8, y + 4, 0xFFFFFFFF);
		hits.add(x, y, 16, 16, () -> { click(); r.run(); });
		return hov ? says : tip;
	}

	private String action(GuiGraphicsExtractor g, Font f, int mx, int my, int x, int y, int bw, int col, String label, boolean ok, Runnable r, String tip, String says) {
		boolean hov = in(mx, my, x, y, bw, 20);
		Pixel.button(g, x, y, bw, 20, col, hov && ok, !ok);
		g.centeredText(f, Component.literal(f.plainSubstrByWidth(label, bw - 6)).withStyle(Style.EMPTY.withBold(ok)), x + bw / 2, y + 6, ok ? 0xFFFFFFFF : 0xFF8A8A8A);
		hits.add(x, y, bw, 20, r);
		return hov ? says : tip;
	}

	private static boolean in(double mx, double my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }

	private final Map<Identifier, ItemStack> stacks = new HashMap<>();
	private ItemStack stack(Identifier m) { return stacks.computeIfAbsent(m, k -> { ItemStack s = new ItemStack(Items.PAPER); s.set(DataComponents.ITEM_MODEL, k); return s; }); }

	// ================================================================ input
	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
		boolean left = e.button() == InputConstants.MOUSE_BUTTON_LEFT, right = e.button() == InputConstants.MOUSE_BUTTON_RIGHT;
		if (!left && !right) return false;
		return hits.click(e.x(), e.y(), right) || in(e.x(), e.y(), x0, y0, w, h);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double dx, double dy) {
		int d = (int) Math.signum(dy);
		if (in(mx, my, lx, ly, lw, rowsFit() * ROW)) { listScroll -= d; return true; }
		if (in(mx, my, px, py, pw, 60) && d != 0) {
			Cur c = picked();
			if (all) { all = false; amount = c == null ? 0 : Math.max(c.bal, c.held); }
			setAmount(amount + d * (hasShift() ? 10 : 1));
			return true;
		}
		return true;
	}

	private boolean hasShift() {
		return InputConstants.isKeyDown(InputConstants.KEY_LSHIFT) || InputConstants.isKeyDown(InputConstants.KEY_RSHIFT);
	}

	@Override
	public boolean charTyped(CharacterEvent e) {
		int ch = e.codepoint();
		if (ch >= '0' && ch <= '9') {
			int d = ch - '0';
			if (!typing || all) { all = false; amount = d; typing = true; }
			else amount = (int) Math.min(MAX, amount * 10L + d);
			return true;
		}
		if (ch == 'a' || ch == 'A') { all = true; typing = false; return true; }
		return super.charTyped(e);
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		int k = e.key();
		if (k == InputConstants.KEY_BACKSPACE) { all = false; typing = true; amount /= 10; return true; }
		if (k == InputConstants.KEY_UP || k == InputConstants.KEY_DOWN) { int i = index(); if (i >= 0) pickAt(i + (k == InputConstants.KEY_UP ? -1 : 1)); return true; }
		Cur c = picked();
		// (Enter takes out, Shift+Enter deposits - as the buttons' tooltips say)
		if (c != null && e.isConfirmation()) { press(c, e.hasShiftDown()); return true; }
		if (this.minecraft.options.keyInventory.matches(e)) { shut(); return true; }
		return super.keyPressed(e);
	}

	/** close, sending nothing (Esc - onClose - runs the page's own exit, as the game's dialog would) */
	public void shut() { runAction(Optional.empty(), net.minecraft.server.dialog.DialogAction.CLOSE); }

	private void click() { this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F)); }
}
