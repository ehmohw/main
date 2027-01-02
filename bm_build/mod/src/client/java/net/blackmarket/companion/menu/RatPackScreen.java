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
 *   the part's things as inventory slots (their own items, their own tooltips; active charms lit green): click one to pick it;
 *   a card on the right shows the one picked - what it is, what it does - and its buttons, worded for it (Use, Call it, Make it
 *   active, Rest it...; Take back). Shortcuts: double-click (or Enter) does the main button, right-click takes back;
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
		new Tab("rarm", "Arms", -1), new Tab("match", "Matching", -1), new Tab("bags", "Bags", 8667), new Tab("cols", "Collectors", 8668),
		new Tab("settings", "Settings", 8669));

	/** what each part of the Pack is for (the line above its slots) */
	static final Map<String, String> HINT = Map.ofEntries(
		Map.entry("pocket", "Things you use"),
		Map.entry("keys", "Keys count as carried"),
		Map.entry("charms", "Charms work while on"),
		Map.entry("maps", "Sealed treasure maps"),
		Map.entry("mounts", "Mounts you can call"),
		Map.entry("rpow", "Powers you use"),
		Map.entry("rpas", "Passives work on the Pack"),
		Map.entry("rmat", "Materials, kept safe"),
		Map.entry("rarm", "Arms, kept as they were"),
		Map.entry("match", "Over any armor"));

	/** the main button's word for a part's things */
	static final Map<String, String> VERB = Map.of("pocket", "Use", "maps", "Break the seal", "mounts", "Call it", "rpow", "Use");

	record Thing(String iid, String cat, String name, int col, int n, String kind, boolean use, boolean takeOnly, Boolean on, ItemStack stack) {}

	private final MultiActionDialog front;
	private final List<Thing> things = new ArrayList<>();
	private final Set<String> packable = new HashSet<>();
	private final Map<Integer, ActionButton> frontBtns = new HashMap<>();
	private String tab = "pocket";
	private String sel;                                // (the thing picked: its card is shown on the right)
	private final Hits hits = new Hits();
	private boolean loaded;
	private int scroll;
	private String flash; private long flashAt;
	private String query = ""; private boolean searching;      // (3.2j: the search - every part of the Pack at once)

	// laid out
	private int x0, y0, w, h, tabX, tabW, gridX, gridY, cols = 9, rowsShown = 4, invX, invY, cardX, cardW;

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
		return pocket && d.common().title().getString().contains("RAT PACK");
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
		if (sel != null && selected() == null) sel = null;
		clampScroll();
	}

	public void flash(String s) { flash = s; flashAt = System.currentTimeMillis(); }

	private List<Thing> shown() {
		if (!query.isEmpty()) { String q = query.toLowerCase(java.util.Locale.ROOT); return things.stream().filter(x -> x.name.toLowerCase(java.util.Locale.ROOT).contains(q)).toList(); }
		return things.stream().filter(x -> x.cat.equals(tab)).toList();
	}
	private int count(String cat) { int n = 0; for (Thing x : things) if (x.cat.equals(cat)) n++; return n; }

	// ================================================================ layout
	@Override
	protected void repositionElements() {
		super.repositionElements();
		w = Math.min(400, this.width - 8); h = Math.min(232, this.height - 6);
		x0 = (this.width - w) / 2; y0 = (this.height - h) / 2;
		tabX = x0 + 6; tabW = 62;
		gridX = tabX + tabW + 8; gridY = y0 + 40;
		cols = Math.max(5, Math.min(9, (x0 + w - 8 - 120 - gridX) / 18));
		cardX = gridX + cols * 18 + 10; cardW = x0 + w - 8 - cardX;
		rowsShown = 4;
		invX = gridX; invY = gridY + rowsShown * 18 + 22;
	}

	private void clampScroll() {
		int rows = (shown().size() + cols - 1) / cols;
		scroll = Math.max(0, Math.min(scroll, rows - rowsShown));
	}

	// ================================================================ drawing
	private Thing selected() { if (sel == null) return null; for (Thing t : things) if (t.iid.equals(sel)) return t; return null; }

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		int mx = g.mouseX(), my = g.mouseY(); float a = g.partialTicks();   // (26.4: the mouse and the partial tick come with the graphics)
		Font f = this.font;
		hits.begin();
		new Theme.RatPack().body(g, x0, y0, x0 + w, y0 + h, PURPLE);
		// (the band, and the close cross at its end)
		int bx1 = x0 + w - 3, by1 = y0 + 24;
		Pixel.rect(g, x0 + 3, y0 + 3, bx1, by1, 0xFF000000 | PURPLE);
		Pixel.rect(g, x0 + 3, y0 + 3, bx1, y0 + 4, 0xFF000000 | Pixel.lift(PURPLE, 0.45));
		Pixel.rect(g, x0 + 3, by1 - 2, bx1, by1, 0xFF000000 | Pixel.mul(PURPLE, 0.7));
		Pixel.rect(g, x0 + 3, by1, bx1, by1 + 1, 0xFF000000);
		Identifier rp = BmMenus.itemNamed("The Rat Pack");
		if (rp != null) g.item(stack(rp), x0 + 7, y0 + 5);
		Component title = Component.literal("THE RAT PACK").withStyle(Style.EMPTY.withBold(true));
		g.text(f, title, x0 + 27, y0 + 9, 0xFFFFFFFF, true);
		g.text(f, Component.literal("everything you carry"), x0 + 27 + f.width(title) + 8, y0 + 9, 0xFFEADCFF, true);
		String tipText = null;
		int cx = x0 + w - 20, cy = y0 + 6;
		boolean ch = in(mx, my, cx, cy, 13, 13);
		Pixel.button(g, cx, cy, 13, 13, 0x6E3030, ch, false);
		g.centeredText(f, Component.literal("x"), cx + 7, cy + 2, 0xFFFFFFFF);
		hits.add(cx, cy, 13, 13, () -> { click(); shut(); });
		if (ch) tipText = "Close";

		// (the tabs: the Pack's parts, then the pages it opens)
		int ty = y0 + 30;
		for (Tab tb : TABS) {
			if (tb.code >= 0 && !frontBtns.containsKey(tb.code)) continue;      // (3.2n: Partners only once the wheel is on the Pack)
			boolean selTab = tb.key.equals(tab) && query.isEmpty(), hov = in(mx, my, tabX, ty, tabW, 14);
			boolean dlg = tb.code >= 0;
			int base = dlg ? 0x5E4A3A : 0x8B6CC8;
			if (selTab) base = 0xB48CFF;
			Pixel.button(g, tabX, ty, tabW, 14, base, hov, false);
			int n = dlg ? -1 : count(tb.key);
			g.text(f, Component.literal(tb.label + (dlg ? " ›" : "")), tabX + 4, ty + 3, n == 0 ? 0xFFC8B8E8 : 0xFFFFFFFF, true);
			if (n > 0) { String c = String.valueOf(n); g.text(f, Component.literal(c), tabX + tabW - 4 - f.width(c), ty + 3, 0xFFFFF2B0, true); }
			if (hov) tipText = dlg ? "Opens the Pack's " + tb.label + " page" : n > 0 ? n + " on the Pack" : "Nothing here yet";
			hits.add(tabX, ty, tabW, 14, () -> {
				click();
				if (tb.code >= 0) { ActionButton b = frontBtns.get(tb.code); if (b != null) runAction(b.action().flatMap(x -> x.createAction(Map.of())), front.common().afterAction()); }
				else { tab = tb.key; scroll = 0; sel = null; query = ""; searching = false; }
			});
			ty += 15;
		}

		// (the part's things)
		List<Thing> sh = shown();
		// (the search box, at the end of the hint's row: click it, or press /, and type - the whole Pack is searched)
		int sw = 74, sx0 = gridX + cols * 18 + 2 - sw, sy0 = gridY - 13;
		boolean sh0 = in(mx, my, sx0, sy0, sw, 11);
		Pixel.rect(g, sx0, sy0, sx0 + sw, sy0 + 11, searching ? 0xFFFFE080 : sh0 ? 0xFFB48CFF : 0xFF5E4A3A);
		Pixel.rect(g, sx0 + 1, sy0 + 1, sx0 + sw - 1, sy0 + 10, 0xFF1A120C);
		String shownQ = query.isEmpty() && !searching ? "Search  ( / )" : f.plainSubstrByWidth(query + (searching && (System.currentTimeMillis() / 400) % 2 == 0 ? "_" : ""), sw - 6, true);
		g.text(f, Component.literal(shownQ), sx0 + 3, sy0 + 2, query.isEmpty() && !searching ? 0xFF8C7A68 : 0xFFFFFFFF, false);
		hits.add(sx0, sy0, sw, 11, () -> { click(); searching = true; });
		if (sh0) tipText = "Search everything on the Pack - Esc clears";
		String hint = query.isEmpty() ? HINT.getOrDefault(tab, "") : sh.size() + " found";
		g.text(f, Component.literal(f.plainSubstrByWidth(hint, cols * 18 + 4 - sw - 4)), gridX, gridY - 11, 0xFFE8D6B8, true);
		Pixel.well(g, gridX - 2, gridY - 2, gridX + cols * 18 + 2, gridY + rowsShown * 18 + 2, 0x24170E);
		Thing hover = null; List<Runnable> over = new ArrayList<>();
		for (int i = 0; i < rowsShown * cols; i++) {
			int sx = gridX + (i % cols) * 18, sy = gridY + (i / cols) * 18;
			Pixel.slot(g, sx, sy);
			int k = scroll * cols + i;
			if (k >= sh.size()) continue;
			Thing t = sh.get(k);
			boolean hov = in(mx, my, sx, sy, 18, 18), picked = t.iid.equals(sel);
			if (t.on != null && t.on) { Pixel.rect(g, sx, sy, sx + 18, sy + 18, 0xFF3FBF4F); Pixel.rect(g, sx + 1, sy + 1, sx + 17, sy + 17, 0xFF8B8B8B); }
			g.item(t.stack, sx + 1, sy + 1);
			if (t.n > 1) { String c = t.n > 999 ? "999+" : String.valueOf(t.n); final int fx = sx, fy = sy; over.add(() -> g.text(f, Component.literal(c), fx + 18 - f.width(c), fy + 10, 0xFFFFFFFF, true)); }
			if (t.on != null && !t.on) over.add(shade(g, sx, sy, 0xA0101010));
			if (picked) { final int fx = sx, fy = sy; over.add(() -> { int c = 0xFFFFE080; Pixel.rect(g, fx, fy, fx + 18, fy + 1, c); Pixel.rect(g, fx, fy + 17, fx + 18, fy + 18, c); Pixel.rect(g, fx, fy, fx + 1, fy + 18, c); Pixel.rect(g, fx + 17, fy, fx + 18, fy + 18, c); }); }
			if (hov) { over.add(shade(g, sx, sy, 0x60FFFFFF)); hover = t; }
			hits.add(sx, sy, 18, 18, () -> { click(); if (t.iid.equals(sel) && doubleClick()) primary(t); else sel = t.iid; lastClick = System.currentTimeMillis(); },
				() -> { click(); takeBack(t); });
		}
		if (sh.isEmpty() && loaded) {
			String e = query.isEmpty() && tab.equals("match") ? "Become Kindred with a follower, and they'll give you something of theirs to wear." : query.isEmpty() ? "Nothing here yet - click something in your inventory below to put it on." : "Nothing on the Pack is called that.";
			var ls = f.split(Component.literal(e), cols * 18 - 16);
			Pixel.rect(g, gridX + 2, gridY + 2, gridX + cols * 18 - 2, gridY + 8 + ls.size() * 10, 0xE0241710);
			for (int li = 0; li < ls.size(); li++) g.text(f, ls.get(li), gridX + 6, gridY + 5 + li * 10, 0xFFF0E0C0, true);
		}
		int rows = (sh.size() + cols - 1) / cols;
		if (rows > rowsShown) {
			int bx = gridX + cols * 18 + 3, view = rowsShown * 18;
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
			boolean ok = packable.contains(bmId(st)) || net.blackmarket.companion.life.Bond100.is(st) || net.blackmarket.companion.life.Hearts.isKeepsake(st);
			if (!ok) over.add(shade(g, sx, sy, 0xB0241710));
			if (in(mx, my, sx, sy, 18, 18)) { over.add(shade(g, sx, sy, ok ? 0x80FFFFFF : 0x30FFFFFF)); invHover = st; invHoverSlot = ok ? slot : -2; }
			hits.add(sx, sy, 18, 18, () -> {
				if (!ok) { flash("The Rat Pack doesn't hold that."); return; }
				click(); ask("rp_put", x -> x.putInt("slot", slot));
			});
		}

		// (the card: the thing picked - what it is, what it does, its buttons)
		int kx = cardX, ky = gridY - 2, kw = cardW, kb = y0 + h - 8;
		Pixel.well(g, kx, ky, kx + kw, kb, 0x24170E);
		Thing t = selected();
		if (t == null) {
			int ly = ky + 6;
			for (String para : new String[] {"Pick something on the Pack to see what it does.", "Click anything in your inventory to put it on the Pack.",
				"Shortcuts: double-click uses, right-click takes back."}) {
				for (var l : f.split(Component.literal(para), kw - 10)) { g.text(f, l, kx + 5, ly, 0xFFB8A890, false); ly += 10; }
				ly += 5;
			}
		} else {
			g.pose().pushMatrix();
			g.pose().translate(kx + 5, ky + 5);
			g.pose().scale(2f, 2f);
			g.item(t.stack, 0, 0);
			g.pose().popMatrix();
			int tx = kx + 42;
			for (var l : f.split(Component.literal(t.name).withStyle(Style.EMPTY.withColor(t.col).withBold(true)), kw - 46).stream().limit(2).toList()) { g.text(f, l, tx, ky + 6, 0xFFFFFFFF, true); ky += 10; }
			ky = gridY - 2;
			String state = t.on == null ? (t.n > 1 ? t.n + " on the Pack" : "On the Pack")
				: t.on ? (t.kind.equals("worn") ? "Worn" : "Active") : "Resting";
			g.text(f, Component.literal(state), tx, ky + 27, t.on == null ? 0xFFE8D6B8 : t.on ? 0xFF7AFF7A : 0xFFB0A090, true);
			// (what it does: its own tooltip, less its name)
			int ly = ky + 42;
			List<Component> tip = Screen.getTooltipFromItem(this.minecraft, t.stack);
			int maxY = kb - 50;
			for (int i = 1; i < tip.size() && ly < maxY; i++) {
				for (var l : f.split(tip.get(i), kw - 10)) { if (ly >= maxY) break; g.text(f, l, kx + 5, ly, 0xFFC8B8A0, false); ly += 9; }
			}
			// (its buttons)
			int bw = kw - 10, by = kb - 42;
			String verb = primaryLabel(t);
			if (verb != null) {
				boolean hov = in(mx, my, kx + 5, by, bw, 18);
				Pixel.button(g, kx + 5, by, bw, 18, 0x6E9A4A, hov, false);
				g.centeredText(f, Component.literal(verb).withStyle(Style.EMPTY.withBold(true)), kx + 5 + bw / 2, by + 5, 0xFFFFFFFF);
				hits.add(kx + 5, by, bw, 18, () -> { click(); primary(t); });
				if (hov) tipText = "Double-click the item does this too";
			} else {
				for (var l : f.split(Component.literal("It works just by being on the Pack."), bw)) { g.text(f, l, kx + 5, by + 4, 0xFFB8A890, false); by += 9; }
				by = kb - 42;
			}
			if (!t.iid.equals("bm_handbook") && !t.cat.equals("match")) {
				int b2 = by + 21;
				boolean hov = in(mx, my, kx + 5, b2, bw, 16);
				Pixel.button(g, kx + 5, b2, bw, 16, 0x8A6A50, hov, false);
				g.centeredText(f, Component.literal("Take back"), kx + 5 + bw / 2, b2 + 4, 0xFFFFFFFF);
				hits.add(kx + 5, b2, bw, 16, () -> { click(); takeBack(t); });
				if (hov) tipText = "Back to your inventory (right-click the item does this too)";
			}
		}

		g.nextStratum();                                             // (shades and counts over the items, not under them)
		for (Runnable r : over) r.run();

		if (flash != null && System.currentTimeMillis() - flashAt < 3500) {
			Pixel.note(g, f, flash, x0 + w / 2, y0 + h - 9, w - 24);
		}

		// (tooltips)
		if (hover != null) {
			List<Component> tip = new ArrayList<>(Screen.getTooltipFromItem(this.minecraft, hover.stack));
			tip.add(Component.literal(hover.iid.equals(sel) ? "Its buttons are on the right" : "Click to pick it").withStyle(Style.EMPTY.withColor(0x7AFF7A)));
			g.setComponentTooltipForNextFrame(f, tip, mx, my);
		} else if (invHover != null) {
			List<Component> tip = new ArrayList<>(Screen.getTooltipFromItem(this.minecraft, invHover));
			tip.add(Component.literal(invHoverSlot >= 0 ? "Click: put it on the Rat Pack" : "The Rat Pack doesn't hold this").withStyle(Style.EMPTY.withColor(invHoverSlot >= 0 ? 0x7AFF7A : 0x888888)));
			g.setComponentTooltipForNextFrame(f, tip, mx, my);
		} else if (tipText != null) g.setTooltipForNextFrame(f, Component.literal(tipText), mx, my);
		hits.end();
	}

	/** the main button's words for a thing, or null when it only works by being carried */
	private String primaryLabel(Thing t) {
		if (t.takeOnly) return null;
		if (t.on != null) return t.kind.equals("worn") ? (t.on ? "Take it off" : "Wear it") : (t.on ? "Rest it" : "Make it active");
		if (!t.use) return null;
		return VERB.getOrDefault(t.cat, "Use");
	}

	private void primary(Thing t) {
		if (primaryLabel(t) == null) { flash(t.name + " works by being on the Pack."); return; }
		ask("rp_use", x -> x.putString("iid", t.iid));
	}

	private void takeBack(Thing t) {
		if (t.iid.equals("bm_handbook")) { flash("The handbook stays on the Pack."); return; }
		if (t.cat.equals("match")) { if (Boolean.TRUE.equals(t.on)) primary(t); else flash("It stays on the Pack: it's from a friend."); return; }
		ask("rp_take", x -> x.putString("iid", t.iid));
	}

	private long lastClick;
	private boolean doubleClick() { return System.currentTimeMillis() - lastClick < 350; }

	private static boolean in(double mx, double my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }

	static String bmId(ItemStack st) {
		CustomData cd = st.get(DataComponents.CUSTOM_DATA);
		if (cd == null) return "";
		var t = cd.copyTag();
		String id = t.getStringOr("bm", "");
		return !id.isEmpty() ? id : t.getStringOr("bm_id", "");
	}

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
		scroll -= (int) Math.signum(dy);
		clampScroll();
		return true;
	}

	@Override
	public void added() { super.added(); this.minecraft.textInputManager().startTextInput(this); }

	@Override
	public void removed() { this.minecraft.textInputManager().stopTextInput(this); super.removed(); }

	@Override
	public boolean charTyped(net.minecraft.client.input.CharacterEvent e) {
		int ch = e.codepoint();
		if (!searching) { if (ch == '/') { searching = true; return true; } return super.charTyped(e); }
		if (ch >= 32 && ch != 127 && query.length() < 32) { query += new String(Character.toChars(ch)); scroll = 0; sel = null; }
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		int k = e.key();
		if (searching) {      // (typing: letters go in the box - E doesn't close; Esc clears, Enter keeps the results)
			if (k == InputConstants.KEY_BACKSPACE) { if (!query.isEmpty()) query = query.substring(0, query.offsetByCodePoints(query.length(), -1)); scroll = 0; return true; }
			if (k == InputConstants.KEY_ESCAPE) { query = ""; searching = false; scroll = 0; return true; }
			if (e.isConfirmation()) { searching = false; return true; }
			if (k != InputConstants.KEY_UP && k != InputConstants.KEY_DOWN) return true;
		}
		if (k == InputConstants.KEY_ESCAPE && !query.isEmpty()) { query = ""; scroll = 0; return true; }
		if (k == InputConstants.KEY_UP || k == InputConstants.KEY_DOWN) { mouseScrolled(0, 0, 0, k == InputConstants.KEY_UP ? 1 : -1); return true; }
		Thing t = selected();
		if (t != null && e.isConfirmation()) { click(); primary(t); return true; }
		if (this.minecraft.options.keyInventory.matches(e)) { shut(); return true; }
		return super.keyPressed(e);
	}

	private static Runnable shade(GuiGraphicsExtractor g, int sx, int sy, int argb) { return () -> Pixel.rect(g, sx + 1, sy + 1, sx + 17, sy + 17, argb); }

	/** close, sending nothing (Esc - onClose - runs the page's own exit, as the game's dialog would) */
	public void shut() { runAction(Optional.empty(), net.minecraft.server.dialog.DialogAction.CLOSE); }

	private void click() { this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK)); }
}
