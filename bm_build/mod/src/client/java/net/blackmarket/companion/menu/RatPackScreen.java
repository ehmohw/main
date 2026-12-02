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
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;

import java.util.*;

/**
 * THE RAT PACK, as the mod draws it: one screen, no pages.
 *   tabs down the side - each part of the Pack, with how many things are on it;
 *   the part's things as inventory slots (their own items, their own tooltips): left-click USES one (as using the item; a charm:
 *   its switch, the active ones lit), right-click TAKES IT BACK (to your inventory, else at your feet);
 *   your own inventory below: click anything the Pack can hold and it goes on - no off hand needed.
 * Partners, Bags, Collectors and Settings open the Pack's own pages, as their buttons always did.
 * The server end (ui/Pack) reads the datapack's scores and storage and runs its functions; without it (a server without the
 * mod) the Pack's own pages are shown instead, drawn by BmDialogScreen.
 */
public class RatPackScreen extends MultiButtonDialogScreen {
	static final int LEATHER = 0x7A5534, PURPLE = 0xB48CFF;

	record Tab(String key, String label, int code) {}

	static final List<Tab> TABS = List.of(
		new Tab("pocket", "Pocket", -1), new Tab("keys", "Keyring", -1), new Tab("charms", "Charms", -1), new Tab("maps", "Maps", -1),
		new Tab("mounts", "Mounts", -1), new Tab("rpow", "Powers", -1), new Tab("rpas", "Passives", -1), new Tab("rmat", "Materials", -1),
		new Tab("rarm", "Arms", -1), new Tab("partners", "Partners", 8661), new Tab("bags", "Bags", 8667), new Tab("cols", "Collectors", 8668),
		new Tab("settings", "Settings", 8669));

	static final Map<String, String> HINT = Map.of(
		"pocket", "Left-click: use it   Right-click: take it back", "keys", "On the Pack they count as carried.  Click: take one back",
		"charms", "Left-click: on / off   Right-click: take it back", "maps", "Left-click: break the seal   Right-click: take it back",
		"mounts", "Left-click: call it   Right-click: take it back", "rpow", "Left-click: use it   Right-click: take it back",
		"rpas", "They work as if carried.  Click: take one back", "rmat", "Kept safe.  Click: take the stack back",
		"rarm", "Kept exactly as they were.  Click: take one back");

	record Thing(String iid, String cat, String name, int col, int n, String kind, boolean use, boolean takeOnly, Boolean on, ItemStack stack) {}

	private final MultiActionDialog front;
	private final List<Thing> things = new ArrayList<>();
	private final Set<String> packable = new HashSet<>();
	private final Map<Integer, ActionButton> frontBtns = new HashMap<>();
	private String tab = "pocket";
	private boolean loaded;
	private int scroll;
	private String flash; private long flashAt;

	// laid out
	private int x0, y0, w, h, tabX, tabW, gridX, gridY, cols = 9, rowsShown = 4, invX, invY;

	public RatPackScreen(Screen prev, MultiActionDialog front, DialogConnectionAccess access) {
		super(prev, front, access);
		this.front = front;
		for (ActionButton b : front.actions()) frontBtns.put(BmMenus.code(b), b);
		ask("rp_open", null);
	}

	/** the server can do it: the mod is there (else the Pack's own pages) */
	public static boolean available() {
		try { return ClientPlayNetworking.canSend(BmPayload.ToServer.TYPE); } catch (Exception e) { return false; }
	}

	public static boolean isFront(MultiActionDialog d) {
		boolean partners = false, pocket = false;
		for (ActionButton b : d.actions()) { int c = BmMenus.code(b); partners |= c == 8661; pocket |= c == 8662; }
		return partners && pocket && d.common().title().getString().contains("RAT PACK");
	}

	private void ask(String op, java.util.function.Consumer<CompoundTag> more) {
		CompoundTag t = new CompoundTag();
		t.putString("op", op);
		if (more != null) more.accept(t);
		ClientPlayNetworking.send(new BmPayload.ToServer(t));
	}

	/** what the server says the Pack holds */
	public void update(CompoundTag t) {
		things.clear(); packable.clear();
		var ops = this.minecraft.level == null ? null : this.minecraft.level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
		for (Tag x : t.getListOrEmpty("entries")) {
			if (!(x instanceof CompoundTag c)) continue;
			ItemStack st = ItemStack.EMPTY;
			if (ops != null && c.get("item") != null) st = ItemStack.CODEC.parse(ops, c.get("item")).result().orElse(ItemStack.EMPTY);
			String name = c.getStringOr("name", "?");
			if (st.isEmpty()) {
				Identifier m = BmMenus.itemNamed(name);
				st = new ItemStack(Items.PAPER);
				if (m != null) st.set(DataComponents.ITEM_MODEL, m);
				st.set(DataComponents.ITEM_NAME, Component.literal(name).withStyle(Style.EMPTY.withColor(c.getIntOr("col", 0xFFFFFF))));
			}
			Boolean on = c.contains("on") ? c.getBooleanOr("on", false) : null;
			things.add(new Thing(c.getStringOr("iid", ""), c.getStringOr("cat", ""), name, c.getIntOr("col", 0xFFFFFF), c.getIntOr("n", 1),
				c.getStringOr("kind", "item"), c.getBooleanOr("use", false), c.getBooleanOr("takeOnly", false), on, st));
		}
		for (Tag x : t.getListOrEmpty("packable")) x.asString().filter(v -> !v.isEmpty()).ifPresent(packable::add);
		if (!loaded) {
			loaded = true;
			// (open on the first part that has anything on it)
			for (Tab tb : TABS) if (tb.code < 0 && count(tb.key) > 0) { tab = tb.key; break; }
		}
		clampScroll();
	}

	public void flash(String s) { flash = s; flashAt = System.currentTimeMillis(); }

	private List<Thing> shown() { return things.stream().filter(x -> x.cat.equals(tab)).toList(); }
	private int count(String cat) { int n = 0; for (Thing x : things) if (x.cat.equals(cat)) n++; return n; }

	// ================================================================ layout
	@Override
	protected void repositionElements() {
		super.repositionElements();
		w = Math.min(320, this.width - 8); h = Math.min(232, this.height - 6);
		x0 = (this.width - w) / 2; y0 = (this.height - h) / 2;
		tabX = x0 + 6; tabW = 62;
		gridX = tabX + tabW + 8; gridY = y0 + 40;
		cols = Math.max(5, Math.min(9, (x0 + w - 8 - gridX) / 18));
		rowsShown = 4;
		invX = gridX; invY = gridY + rowsShown * 18 + 22;
	}

	private void clampScroll() {
		int rows = (shown().size() + cols - 1) / cols;
		scroll = Math.max(0, Math.min(scroll, rows - rowsShown));
	}

	// ================================================================ drawing
	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
		Font f = this.font;
		new Theme.RatPack().body(g, x0, y0, x0 + w, y0 + h, PURPLE);
		// (the band)
		int bx1 = x0 + w - 3, by1 = y0 + 24;
		Pixel.rect(g, x0 + 3, y0 + 3, bx1, by1, 0xFF000000 | PURPLE);
		Pixel.rect(g, x0 + 3, y0 + 3, bx1, y0 + 4, 0xFF000000 | Pixel.lift(PURPLE, 0.45));
		Pixel.rect(g, x0 + 3, by1 - 2, bx1, by1, 0xFF000000 | Pixel.mul(PURPLE, 0.7));
		Pixel.rect(g, x0 + 3, by1, bx1, by1 + 1, 0xFF000000);
		Identifier rp = BmMenus.itemNamed("The Rat Pack");
		if (rp != null) g.item(stack(rp), x0 + 7, y0 + 5);
		g.text(f, Component.literal("THE RAT PACK").withStyle(Style.EMPTY.withBold(true)), x0 + 27, y0 + 9, 0xFFFFFFFF, true);
		String sub = "everything you carry";
		g.text(f, Component.literal(sub), x0 + 27 + f.width(Component.literal("THE RAT PACK").withStyle(Style.EMPTY.withBold(true))) + 8, y0 + 9, 0xFFEADCFF, true);

		// (the tabs)
		int ty = y0 + 30;
		String tipText = null;
		for (Tab tb : TABS) {
			boolean sel = tb.key.equals(tab), hov = in(mx, my, tabX, ty, tabW, 14);
			boolean dlg = tb.code >= 0;
			int base = dlg ? 0x5E4A3A : 0x8B6CC8;
			if (sel) base = 0xB48CFF;
			Pixel.button(g, tabX, ty, tabW, 14, base, hov, false);
			int n = dlg ? -1 : count(tb.key);
			g.text(f, Component.literal(tb.label + (dlg ? " ›" : "")), tabX + 4, ty + 3, n == 0 ? 0xFFC8B8E8 : 0xFFFFFFFF, true);
			if (n > 0) { String c = String.valueOf(n); g.text(f, Component.literal(c), tabX + tabW - 4 - f.width(c), ty + 3, 0xFFFFF2B0, true); }
			if (hov && dlg) tipText = "Opens the Pack's " + tb.label + " page";
			ty += 15;
		}

		// (the part's things)
		List<Thing> sh = shown();
		String hint = HINT.getOrDefault(tab, "");
		g.text(f, Component.literal(f.plainSubstrByWidth(hint, x0 + w - 8 - gridX)), gridX, gridY - 11, 0xFFE8D6B8, true);
		Pixel.well(g, gridX - 2, gridY - 2, gridX + cols * 18 + 2, gridY + rowsShown * 18 + 2, 0x24170E);
		Thing hover = null; List<Runnable> over = new ArrayList<>();
		for (int i = 0; i < rowsShown * cols; i++) {
			int sx = gridX + (i % cols) * 18, sy = gridY + (i / cols) * 18;
			Pixel.slot(g, sx, sy);
			int k = scroll * cols + i;
			if (k >= sh.size()) continue;
			Thing t = sh.get(k);
			boolean hov = in(mx, my, sx, sy, 18, 18);
			if (t.on != null && t.on) { Pixel.rect(g, sx, sy, sx + 18, sy + 18, 0xFF3FBF4F); Pixel.rect(g, sx + 1, sy + 1, sx + 17, sy + 17, 0xFF8B8B8B); }
			g.item(t.stack, sx + 1, sy + 1);
			if (t.n > 1) { String c = t.n > 999 ? "999+" : String.valueOf(t.n); final int fx = sx, fy = sy; over.add(() -> g.text(f, Component.literal(c), fx + 18 - f.width(c), fy + 10, 0xFFFFFFFF, true)); }
			if (t.on != null && !t.on) over.add(shade(g, sx, sy, 0xA0101010));
			if (hov) { over.add(shade(g, sx, sy, 0x80FFFFFF)); hover = t; }
		}
		if (sh.isEmpty() && loaded) {
			String e = "Nothing here yet - click something below to put it on.";
			var ls = f.split(Component.literal(e), cols * 18 - 16);
			Pixel.rect(g, gridX + 2, gridY + 2, gridX + cols * 18 - 2, gridY + 8 + ls.size() * 10, 0xE0241710);
			for (int li = 0; li < ls.size(); li++) g.text(f, ls.get(li), gridX + 6, gridY + 5 + li * 10, 0xFFF0E0C0, true);
		}
		int rows = (sh.size() + cols - 1) / cols;
		if (rows > rowsShown) {
			int bx = gridX + cols * 18 + 4, view = rowsShown * 18;
			Pixel.rect(g, bx, gridY, bx + 3, gridY + view, 0xFF000000);
			int th = Math.max(8, view * rowsShown / rows), tyy = gridY + (view - th) * scroll / Math.max(1, rows - rowsShown);
			Pixel.rect(g, bx, tyy, bx + 3, tyy + th, 0xFFB48CFF);
		}

		// (your inventory)
		g.text(f, Component.literal("Your inventory - click to put on"), invX, invY - 11, 0xFFE8D6B8, true);
		Pixel.well(g, invX - 2, invY - 2, invX + 9 * 18 + 2, invY + 4 * 18 + 6, 0x24170E);
		ItemStack invHover = null; int invHoverSlot = -1;
		var inv = this.minecraft.player == null ? null : this.minecraft.player.getInventory();
		for (int i = 0; i < 36 && inv != null; i++) {
			int slot = i < 27 ? i + 9 : i - 27;                      // (main inventory, then the hotbar - as the game shows them)
			int sx = invX + (i % 9) * 18, sy = invY + (i / 9) * 18 + (i >= 27 ? 4 : 0);
			Pixel.slot(g, sx, sy);
			ItemStack st = inv.getItem(slot);
			if (st.isEmpty()) continue;
			g.item(st, sx + 1, sy + 1);
			g.itemDecorations(f, st, sx + 1, sy + 1);
			boolean ok = packable.contains(bmId(st));
			if (!ok) over.add(shade(g, sx, sy, 0xB0241710));
			if (in(mx, my, sx, sy, 18, 18)) { over.add(shade(g, sx, sy, ok ? 0x80FFFFFF : 0x30FFFFFF)); invHover = st; invHoverSlot = ok ? slot : -2; }
		}

		g.nextStratum();                                             // (shades and counts over the items, not under them)
		for (Runnable r : over) r.run();

		// (Close)
		int cx = x0 + w - 58, cy = y0 + h - 22;
		boolean ch = in(mx, my, cx, cy, 50, 16);
		Pixel.button(g, cx, cy, 50, 16, 0x8A6A50, ch, false);
		g.centeredText(f, Component.literal("Close"), cx + 25, cy + 4, 0xFFFFFFFF);

		if (flash != null && System.currentTimeMillis() - flashAt < 3500) g.centeredText(f, Component.literal(flash), x0 + w / 2, y0 + h - 12, 0xFFFFE080);

		// (tooltips)
		if (hover != null) {
			List<Component> tip = new ArrayList<>(Screen.getTooltipFromItem(this.minecraft, hover.stack));
			tip.add(Component.empty());
			if (hover.takeOnly) tip.add(Component.literal("Click: take it back").withStyle(Style.EMPTY.withColor(0xAAAAAA)));
			else {
				String l = hover.on != null ? (hover.on ? "Left-click: rest it" : "Left-click: " + (hover.kind.equals("worn") ? "wear it" : "make it active"))
					: hover.use ? "Left-click: use it" : "Works by being carried";
				tip.add(Component.literal(l).withStyle(Style.EMPTY.withColor(0x7AFF7A)));
				tip.add(Component.literal("Right-click: take it back").withStyle(Style.EMPTY.withColor(0xAAAAAA)));
			}
			g.setComponentTooltipForNextFrame(f, tip, mx, my);
		} else if (invHover != null) {
			List<Component> tip = new ArrayList<>(Screen.getTooltipFromItem(this.minecraft, invHover));
			tip.add(Component.literal(invHoverSlot >= 0 ? "Click: put it on the Rat Pack" : "The Rat Pack doesn't hold this").withStyle(Style.EMPTY.withColor(invHoverSlot >= 0 ? 0x7AFF7A : 0x888888)));
			g.setComponentTooltipForNextFrame(f, tip, mx, my);
		} else if (tipText != null) g.setTooltipForNextFrame(f, Component.literal(tipText), mx, my);
	}

	private static boolean in(double mx, double my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }

	static String bmId(ItemStack st) {
		CustomData cd = st.get(DataComponents.CUSTOM_DATA);
		return cd == null ? "" : cd.copyTag().getStringOr("bm", "");
	}

	private final Map<Identifier, ItemStack> stacks = new HashMap<>();
	private ItemStack stack(Identifier m) { return stacks.computeIfAbsent(m, k -> { ItemStack s = new ItemStack(Items.PAPER); s.set(DataComponents.ITEM_MODEL, k); return s; }); }

	// ================================================================ input
	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
		double mx = e.x(), my = e.y();
		boolean left = e.button() == InputConstants.MOUSE_BUTTON_LEFT, right = e.button() == InputConstants.MOUSE_BUTTON_RIGHT;
		if (!left && !right) return false;
		int ty = y0 + 30;
		for (Tab tb : TABS) {
			if (in(mx, my, tabX, ty, tabW, 14)) {
				click();
				if (tb.code >= 0) { ActionButton b = frontBtns.get(tb.code); if (b != null) runAction(b.action().flatMap(x -> x.createAction(Map.of())), front.common().afterAction()); }
				else { tab = tb.key; scroll = 0; }
				return true;
			}
			ty += 15;
		}
		List<Thing> sh = shown();
		for (int i = 0; i < rowsShown * cols; i++) {
			int sx = gridX + (i % cols) * 18, sy = gridY + (i / cols) * 18;
			int k = scroll * cols + i;
			if (k >= sh.size() || !in(mx, my, sx, sy, 18, 18)) continue;
			Thing t = sh.get(k);
			click();
			boolean take = right || t.takeOnly;
			if (!take && !t.use && t.on == null) { flash(t.name + " works by being carried."); return true; }
			ask(take ? "rp_take" : "rp_use", x -> x.putString("iid", t.iid));
			return true;
		}
		var inv = this.minecraft.player == null ? null : this.minecraft.player.getInventory();
		for (int i = 0; i < 36 && inv != null; i++) {
			int slot = i < 27 ? i + 9 : i - 27;
			int sx = invX + (i % 9) * 18, sy = invY + (i / 9) * 18 + (i >= 27 ? 4 : 0);
			if (!in(mx, my, sx, sy, 18, 18)) continue;
			ItemStack st = inv.getItem(slot);
			if (st.isEmpty()) return true;
			if (!packable.contains(bmId(st))) { flash("The Rat Pack doesn't hold that."); return true; }
			click();
			ask("rp_put", x -> x.putInt("slot", slot));
			return true;
		}
		if (in(mx, my, x0 + w - 58, y0 + h - 22, 50, 16)) { click(); shut(); return true; }
		return false;
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double dx, double dy) {
		scroll -= (int) Math.signum(dy);
		clampScroll();
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		int k = e.key();
		if (k == InputConstants.KEY_UP || k == InputConstants.KEY_DOWN) { mouseScrolled(0, 0, 0, k == InputConstants.KEY_UP ? 1 : -1); return true; }
		if (this.minecraft.options.keyInventory.matches(e)) { onClose(); return true; }
		return super.keyPressed(e);
	}

	private static Runnable shade(GuiGraphicsExtractor g, int sx, int sy, int argb) { return () -> Pixel.rect(g, sx + 1, sy + 1, sx + 17, sy + 17, argb); }

	/** close, sending nothing (Esc - onClose - runs the page's own exit, as the game's dialog would) */
	public void shut() { runAction(Optional.empty(), net.minecraft.server.dialog.DialogAction.CLOSE); }

	private void click() { this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F)); }
}
