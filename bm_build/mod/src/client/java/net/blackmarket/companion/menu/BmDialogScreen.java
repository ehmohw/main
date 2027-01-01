package net.blackmarket.companion.menu;

import com.mojang.blaze3d.platform.InputConstants;
import net.blackmarket.companion.net.BmPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.dialog.DialogConnectionAccess;
import net.minecraft.client.gui.screens.dialog.MultiButtonDialogScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.ObjectContents;
import net.minecraft.network.chat.contents.PlainTextContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.server.dialog.body.DialogBody;
import net.minecraft.server.dialog.body.ItemBody;
import net.minecraft.server.dialog.body.PlainMessage;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.*;

/**
 * The datapack's menus, drawn by the mod: blocky and pixel by pixel, in Minecraft's own GUI language (its font, bevelled
 * panels, black-outlined buttons), coloured by each menu's own colours. Nothing about what a menu DOES changes: every button
 * is the dialog's own, and pressing it runs the dialog's own action (vanilla's runAction - the same /trigger, the same
 * after-action). Esc is the dialog's own exit.
 *
 * What it adds is reading: a follower's head on their menu and on any button that names them; an item's icon beside any
 * button that names it; the Rat Pack's lists as inventory slots (icon, name, count); a bank's amounts lined up on the right;
 * buttons the pack shows as unavailable (all dark grey) look pressed-in and quiet; 1-9 press the first nine buttons.
 * The Rat Pack, the banks and the heist get their own look (a stitched leather pack, a felt-and-gold counting table,
 * a blueprint).
 */
public class BmDialogScreen extends MultiButtonDialogScreen {
	private final MultiActionDialog dlg;
	private final Screen prev;
	private final DialogConnectionAccess access;

	// ---------------------------------------------------------------- what's on it
	enum Kind { BUTTON, SLOT, NAV }

	static final class Btn {
		final ActionButton ab; final Kind kind; final int code;
		Component text = Component.empty();      // (the words, re-coloured to sit on the button)
		Component value;                          // (an amount, drawn to the right: "Gutter Coins   123")
		Component sprite;                         // (the label's own atlas icon: the Rat Pack's rows)
		BmMenus.Who who; Identifier item;         // (a follower's head; an item's icon)
		String count; boolean back;               // (a slot's "×3"; a slot in "take back" mode: "↩")
		int accent; boolean dim;
		int x, y, w, h;                           // (laid out, in content coordinates)
		Runnable run; Component tip;              // (3.2s: a button of the mod's own, not the dialog's - no action of its own)
		Btn(ActionButton ab, Kind kind, int code) { this.ab = ab; this.kind = kind; this.code = code; }
	}

	private final List<Btn> btns = new ArrayList<>();
	private Btn exit;
	private Theme theme;
	private Component titleMain = Component.empty(), titleSub = Component.empty();
	private int accent;
	private BmMenus.Who titleWho;
	private Identifier titleItem;
	private final Map<Identifier, ItemStack> stacks = new HashMap<>();

	// (3.2r) a follower's own pages: tabs over the panel (Menu / Settings / Wardrobe - the pages' own buttons, lifted out of
	// the grid), and a side panel at its left: their live model and how they're doing (the crew feed, as the HUD has it)
	private int page;                                   // 0 their menu, 1 settings, 2 wardrobe
	private Btn tabSet, tabWd, tabBack;
	private final int[][] tabBox = new int[3][];
	private boolean side;
	private int sx0, sy0, sh;
	static final int SIDE_W = 118, TAB_H = 15;
	private static float turn;                          // (the turntable: kept across pages, dragged by the mouse)
	private static long turnAt;
	private boolean dragging;

	// ---------------------------------------------------------------- laid out
	private int px0, py0, pw, ph;          // the panel
	private int headH;                      // the header band
	private int viewY0, viewY1;             // the scrolling middle (screen y)
	private int contentH;                   // its full height
	private double scroll;
	private int footY;
	private final List<FormattedCharSequence[]> bodyLines = new ArrayList<>();
	private int bodyH, slotsY, slotsH, btnsY;
	private final List<ItemBody> itemBodies = new ArrayList<>();

	public BmDialogScreen(Screen prev, MultiActionDialog dlg, DialogConnectionAccess access) {
		super(prev, dlg, access);
		this.dlg = dlg; this.prev = prev; this.access = access;
		read();
	}

	// ================================================================ reading the dialog
	private void read() {
		Component t = dlg.common().title();
		List<Component> parts = BmMenus.flat(t);
		// (the title: its first part is the name, bold and coloured; the rest, "  ·  Pocket", the subtitle)
		int i = 0;
		while (i < parts.size() && parts.get(i).getString().isBlank()) i++;
		if (i < parts.size()) {
			titleMain = parts.get(i).copy();
			MutableComponent sub = Component.empty();
			for (int j = i + 1; j < parts.size(); j++) sub.append(parts.get(j));
			String s = sub.getString().replaceFirst("^[\\s·•\\-–—:]+", "");
			titleSub = s.isBlank() ? Component.empty() : Component.literal(s);
		}
		accent = BmMenus.accent(t, 0xb48cff);
		String name = titleMain.getString();
		titleWho = BmMenus.follower(name);
		if (titleWho != null) accent = titleWho.color();

		boolean fullHouse = name.trim().equalsIgnoreCase("A FULL HOUSE");
		java.util.Set<String> seenFh = fullHouse ? new java.util.HashSet<>() : null;
		for (ActionButton ab : dlg.actions()) {
			Btn b = classify(ab);
			if (seenFh != null && !seenFh.add(b.text.getString())) continue;
			btns.add(b);
		}
		exit = dlg.exitAction().map(this::classify).orElse(null);
		if (titleWho != null) tabs();
		// (3.2s) Your Settings: the crew HUD's own settings, a button of the mod's beside the page's
		if (name.trim().equalsIgnoreCase("YOUR SETTINGS")) {
			Btn b = new Btn(null, Kind.BUTTON, -1);
			b.text = Component.literal("Crew HUD…");
			b.tip = Component.literal("The crew HUD (your followers at the side of the screen): on or off, and where it sits. A mod setting, on this computer.");
			b.run = () -> this.minecraft.gui.setScreen(new CrewHudEditor(this));
			btns.add(b);
			Btn l = new Btn(null, Kind.BUTTON, -1);      // (3.4a) follower life: bubbles, blips, chat, chatter, fetching, movement
			l.text = Component.literal("Follower Life…");
			l.tip = Component.literal("Your followers' speech bubbles and voice blips (each on or off), lines in chat, how much they chatter, fetching, and their movement. A mod setting, on this computer.");
			l.run = () -> this.minecraft.gui.setScreen(new net.blackmarket.companion.life.LifeScreen(this));
			btns.add(l);
			// (3.4l: the owner - "need to be able to disable follower's picking up items for you": it was in Follower Life…, a
			// page in; now a switch right here too)
			net.blackmarket.companion.life.LifeSettings.read();
			Btn f = new Btn(null, Kind.BUTTON, -1);
			Runnable lab = () -> f.text = Component.literal("Followers fetch items: " + (net.blackmarket.companion.life.LifeSettings.fetch ? "On" : "Off"));
			lab.run();
			f.tip = Component.literal("On: out of a fight, a follower brings you what drops out of your reach (never what you throw away). Off: they leave items be. A mod setting, on this computer.");
			f.run = () -> { net.blackmarket.companion.life.LifeSettings.fetch = !net.blackmarket.companion.life.LifeSettings.fetch;
				net.blackmarket.companion.life.LifeSettings.save(); lab.run(); };
			btns.add(f);
			Btn who = new Btn(null, Kind.BUTTON, -1);    // (3.7i: how they speak of you)
			who.text = Component.literal(net.blackmarket.companion.life.LifeSettings.calls());
			who.tip = Component.literal("How your followers speak of you: they, he or she. Yours alone.");
			who.run = () -> { net.blackmarket.companion.life.LifeSettings.pron = (net.blackmarket.companion.life.LifeSettings.pron + 1) % 3; net.blackmarket.companion.life.LifeSettings.save(); who.text = Component.literal(net.blackmarket.companion.life.LifeSettings.calls()); };
			btns.add(who);
		}
		theme = Theme.of(name + " " + titleSub.getString(), btns);
		if (theme.icon != null) titleItem = BmMenus.itemNamed(theme.icon);
		if (titleItem == null && titleWho == null) titleItem = BmMenus.itemNamed(titleCase(name));
		for (DialogBody b : dlg.common().body()) if (b instanceof ItemBody ib) itemBodies.add(ib);
	}

	private void tabs() {
		String sub = titleSub.getString().toLowerCase(Locale.ROOT);
		page = sub.contains("settings") ? 1 : sub.contains("wardrobe") ? 2 : 0;
		for (Btn b : btns) {
			if (b.kind != Kind.BUTTON) continue;
			String t = strip(b.text.getString());
			if (tabSet == null && t.equals("Settings")) tabSet = b;
			else if (tabWd == null && t.startsWith("Wardrobe")) tabWd = b;
		}
		if (tabSet == null && tabWd == null && !(titleWho != null && page != 0)) return;                  // (not one of their pages: no tabs)
		btns.remove(tabSet); btns.remove(tabWd);
		if (page != 0) {
			if (titleWho != null) {
				String key = titleWho.key();
				Runnable goFront = () -> {
					CompoundTag t = new CompoundTag();
					t.putString("op", "front_key");
					t.putString("k", key);
					ClientPlayNetworking.send(new BmPayload.ToServer(t));
				};
				Btn frontBtn = new Btn(null, Kind.NAV, -1);
				frontBtn.text = Component.literal("Menu");
				frontBtn.run = goFront;
				tabBack = frontBtn;
				// Also fix the datapack "« Back" button on Wardrobe/Settings so it lands cleanly on the follower's main menu
				for (Btn b : btns) if (b.kind == Kind.NAV && b.text.getString().contains("Back")) { b.run = goFront; break; }
			} else {
				for (Btn b : btns) if (b.kind == Kind.NAV && b.text.getString().contains("Back")) { tabBack = b; break; }
			}
		}
	}

	private boolean tabbed() { return tabSet != null || tabWd != null || tabBack != null; }

	/** a tab's button: its page's own (null where it isn't here, or it's this page) */
	private Btn tabBtn(int i) { return i == page ? null : i == 0 ? tabBack : i == 1 ? tabSet : tabWd; }

	private static String titleCase(String s) {
		StringBuilder b = new StringBuilder();
		for (String w : s.toLowerCase(Locale.ROOT).split(" ")) {
			if (w.isEmpty()) continue;
			if (b.length() > 0) b.append(' ');
			b.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
		}
		return b.toString();
	}

	private Btn classify(ActionButton ab) {
		Component label = ab.button().label();
		List<Component> parts = flat(label);
		String plain = textOf(parts);
		Component sprite = null;
		for (Component p : parts) if (p.getContents() instanceof ObjectContents) { sprite = p; break; }
		String trimmed = plain.trim();
		Kind kind = sprite != null ? Kind.SLOT
			: (trimmed.startsWith("‹") || trimmed.startsWith("«") || trimmed.matches("^(Next|More)\\b.*›.*")) ? Kind.NAV : Kind.BUTTON;
		Btn b = new Btn(ab, kind, BmMenus.code(ab));
		b.sprite = sprite;
		b.dim = BmMenus.dimmed(label);
		b.accent = BmMenus.accent(label, -1);

		// (an amount at the end - three or more spaces, then a number: the bank's "Gutter Coins   123")
		MutableComponent words = Component.empty();
		List<Component> kept = new ArrayList<>();
		for (Component p : parts) if (!(p.getContents() instanceof ObjectContents)) kept.add(p);
		if (kind == Kind.SLOT) {
			// (the Rat Pack's row: icon, " ↩ " or " ", the name, " ×N")
			for (Component p : kept) {
				String s = p.getString();
				if (s.trim().equals("↩")) { b.back = true; continue; }
				if (s.trim().startsWith("×")) { b.count = s.trim().substring(1); continue; }
				words.append(Component.literal(s).withStyle(p.getStyle()));
			}
			b.text = trimComponent(words);
			return b;
		}
		int last = kept.size() - 1;
		while (last >= 0 && kept.get(last).getString().isBlank()) last--;
		if (last > 0 && kept.get(last).getString().matches("^\\s{2,}\\S.*") && kept.get(last).getString().trim().length() <= 14) {
			b.value = Component.literal(kept.get(last).getString().trim()).withStyle(kept.get(last).getStyle());
			kept = kept.subList(0, last);
		}
		for (Component p : kept) words.append(Component.literal(p.getString()).withStyle(p.getStyle()));
		b.text = trimComponent(words);
		String said = b.text.getString();
		b.who = BmMenus.followerIn(said);
		if (b.who == null && !titleMain.getString().endsWith("'s Accessories") && (b.code < 100000 || b.code > 100199)) {
			// (an item it names: the coloured words, or all of it; skip Accessories hub/tab buttons so "Backpacks" doesn't show the Rat Pack icon)
			for (Component p : kept) {
				if (p.getStyle().getColor() == null) continue;
				int c = p.getStyle().getColor().getValue() & 0xFFFFFF;
				if (c == BmMenus.WHITE || c == BmMenus.GRAY || c == BmMenus.DARK_GRAY) continue;
				String key = strip(p.getString());
				if (key.equalsIgnoreCase("Backpacks")) continue;
				b.item = BmMenus.itemNamed(key);
				if (b.item != null) break;
			}
		}
		return b;
	}

	/** a line's parts, each with its full style - keeping the inline icons (the game's own toFlatList turns those into text) */
	static List<Component> flat(Component c) { List<Component> out = new ArrayList<>(); flat(c, Style.EMPTY, out); return out; }

	private static void flat(Component c, Style parent, List<Component> out) {
		Style st = c.getStyle().applyTo(parent);
		if (c.getContents() instanceof ObjectContents) out.add(MutableComponent.create(c.getContents()).withStyle(st));
		else {
			String s = MutableComponent.create(c.getContents()).getString();
			if (!s.isEmpty()) out.add(Component.literal(s).withStyle(st));
		}
		for (Component sib : c.getSiblings()) flat(sib, st, out);
	}

	private static String textOf(List<Component> parts) {
		StringBuilder s = new StringBuilder();
		for (Component p : parts) if (!(p.getContents() instanceof ObjectContents)) s.append(p.getString());
		return s.toString();
	}

	private static String strip(String s) { return s.replaceAll("[^\\p{L}\\p{N}\\s'\\-.,&!?:()]", " ").replaceAll("\\s+", " ").trim(); }

	private static Component trimComponent(MutableComponent c) {
		List<Component> ps = BmMenus.flat(c);
		MutableComponent out = Component.empty();
		boolean lead = true;
		for (int i = 0; i < ps.size(); i++) {
			String s = ps.get(i).getString();
			if (lead) { s = s.replaceFirst("^\\s+", ""); if (s.isEmpty()) continue; lead = false; }
			out.append(Component.literal(s).withStyle(ps.get(i).getStyle()));
		}
		return out;
	}

	// ================================================================ layout
	static final boolean DEBUG = Boolean.getBoolean("bmcompanion.debug");
	static final int PAD = 7, GAP = 4, BH = 20, SLOT_H = 22;

	@Override
	protected void repositionElements() {
		super.repositionElements();
		layout();
	}

	private void layout() {
		// (the dialog's own columns; where that runs off the screen, a column more - up to three - while buttons stay 100 wide)
		int cols = Math.max(1, Math.min(dlg.columns(), 4));
		layout(cols);
		long plain = btns.stream().filter(b -> b.kind == Kind.BUTTON).count();
		while (scrolls() && cols < 3 && plain > cols * 3L && (pw - 2 * PAD - cols * GAP) / (cols + 1) >= 100) layout(++cols);
	}

	private void layout(int cols) {
		Font f = this.font;
		int want = 0;
		for (DialogBody b : dlg.common().body()) if (b instanceof PlainMessage pm) want = Math.max(want, pm.width() + 12);
		int bw = 0;
		for (Btn b : btns) if (b.kind == Kind.BUTTON && b.ab != null) bw = Math.max(bw, b.ab.button().width());
		want = Math.max(want, cols * Math.max(bw, 120) + (cols - 1) * GAP);
		want = Math.max(want, f.width(titleMain) + f.width(titleSub) + 80);
		side = titleWho != null && this.width >= Math.max(want + 2 * PAD, 236) + SIDE_W + 6 + 16;
		pw = Math.min(Math.max(want + 2 * PAD, 236), this.width - 16 - (side ? SIDE_W + 6 : 0));
		int inner = pw - 2 * PAD;

		headH = (titleWho != null || titleItem != null) ? 40 : (titleSub.getString().isEmpty() ? 24 : 32);

		// (the body: plain messages wrapped into the well)
		bodyLines.clear();
		int y = 0;
		bodyH = 0;
		for (DialogBody b : dlg.common().body()) {
			if (b instanceof PlainMessage pm) {
				List<FormattedCharSequence> ls = f.split(pm.contents(), Math.min(inner - 12, Math.max(pm.width(), 100)));
				bodyLines.add(ls.toArray(new FormattedCharSequence[0]));
				bodyH += ls.size() * 10 + 4;
			} else if (b instanceof ItemBody ib) {
				bodyH += Math.max(20, ib.height()) + 4;
			}
		}
		if (bodyH > 0) bodyH += 6;
		y += bodyH > 0 ? bodyH + GAP : 0;

		// (the slots: two to a row, each a slot, a name, a count)
		List<Btn> slots = btns.stream().filter(b -> b.kind == Kind.SLOT).toList();
		slotsY = y;
		int sc = slots.size() > 4 || cols > 1 ? 2 : 1;
		int sw = (inner - 8 - (sc - 1) * GAP) / sc;
		for (int i = 0; i < slots.size(); i++) {
			Btn b = slots.get(i);
			b.x = 4 + (i % sc) * (sw + GAP); b.y = slotsY + 4 + (i / sc) * SLOT_H; b.w = sw; b.h = SLOT_H - 2;
		}
		slotsH = slots.isEmpty() ? 0 : ((slots.size() + sc - 1) / sc) * SLOT_H + 6;
		y += slotsH > 0 ? slotsH + GAP : 0;

		// (the buttons: the dialog's own columns)
		List<Btn> plain = btns.stream().filter(b -> b.kind == Kind.BUTTON).toList();
		btnsY = y;
		int cw = (inner - (cols - 1) * GAP) / cols;
		for (int i = 0; i < plain.size(); i++) {
			Btn b = plain.get(i);
			b.x = (i % cols) * (cw + GAP); b.y = btnsY + (i / cols) * (BH + GAP); b.w = cw; b.h = BH;
		}
		// (a lone last button in a row of two is centred)
		if (cols > 1 && plain.size() % cols != 0) {
			int left = plain.size() % cols;
			int rowW = left * cw + (left - 1) * GAP;
			for (int k = plain.size() - left; k < plain.size(); k++) plain.get(k).x += (inner - (cols * cw + (cols - 1) * GAP)) / 2 + ((cols - left) * (cw + GAP)) / 2;
		}
		y += plain.isEmpty() ? 0 : ((plain.size() + cols - 1) / cols) * (BH + GAP);
		contentH = Math.max(0, y - GAP);

		// (the footer: page turns and the exit, one row)
		List<Btn> foot = new ArrayList<>(btns.stream().filter(b -> b.kind == Kind.NAV).toList());
		if (exit != null) foot.add(exit);
		int footH = foot.isEmpty() ? 0 : BH + 8;

		int maxH = this.height - 16 - (tabbed() ? TAB_H : 0);
		int fixed = headH + 6 + footH + PAD;
		int view = Math.min(contentH, maxH - fixed);
		ph = fixed + view + 2;
		px0 = (this.width - pw - (side ? SIDE_W + 6 : 0)) / 2 + (side ? SIDE_W + 6 : 0);
		py0 = Math.max(8 + (tabbed() ? TAB_H : 0), (this.height - ph + (tabbed() ? TAB_H : 0)) / 2);
		if (side) { sx0 = px0 - SIDE_W - 6; sy0 = py0; sh = Math.max(ph, Math.min(170, this.height - 8 - py0)); }
		if (tabbed()) {
			int tw = 64, x = px0 + 8;
			for (int i = 0; i < 3; i++) {
				tabBox[i] = null;
				if (i == 1 && tabSet == null || i == 2 && tabWd == null) continue;
				if (i == 0 && page != 0 && tabBack == null) continue;
				tabBox[i] = new int[]{x, py0 - TAB_H + 1, x + tw, py0 + 1};
				x += tw + 2;
			}
		}
		viewY0 = py0 + headH + 6;
		viewY1 = viewY0 + view;
		footY = viewY1 + 6;
		if (!foot.isEmpty()) {
			int n = foot.size();
			int fw = Math.min(120, (inner - (n - 1) * GAP) / n);
			int total = n * fw + (n - 1) * GAP;
			for (int k = 0; k < n; k++) { Btn b = foot.get(k); b.x = (inner - total) / 2 + k * (fw + GAP); b.y = 0; b.w = fw; b.h = BH; }
		}
		scroll = Math.max(0, Math.min(scroll, contentH - (viewY1 - viewY0)));
	}

	private boolean scrolls() { return contentH > viewY1 - viewY0; }

	private int sx(Btn b) { return px0 + PAD + b.x; }
	private int sy(Btn b) {
		if (b.kind == Kind.NAV || b == exit) return footY + b.y;
		return viewY0 + b.y - (int) scroll;
	}

	private boolean over(Btn b, double mx, double my) {
		int x = sx(b), y = sy(b);
		if (mx < x || mx >= x + b.w || my < y || my >= y + b.h) return false;
		if (b.kind != Kind.NAV && b != exit && (my < viewY0 || my >= viewY1)) return false;
		return true;
	}

	// ================================================================ drawing
	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		int mx = g.mouseX(), my = g.mouseY(); float a = g.partialTicks();   // (26.4: the mouse and the partial tick come with the graphics)
		Font f = this.font;
		if (tabbed()) tabStrip(g, mx, my);
		theme.panel(g, px0, py0, px0 + pw, py0 + ph, accent);
		header(g);
		if (side) sidePanel(g, mx, my);

		g.enableScissor(px0 + 3, viewY0, px0 + pw - 3, viewY1);
		int ox = px0 + PAD, oy = viewY0 - (int) scroll;
		int inner = pw - 2 * PAD;
		if (bodyH > 0) {
			Pixel.well(g, ox, oy, ox + inner, oy + bodyH, theme.well);
			int y = oy + 5;
			int li = 0, ii = 0;
			for (DialogBody b : dlg.common().body()) {
				if (b instanceof PlainMessage) {
					for (FormattedCharSequence l : bodyLines.get(li)) { g.text(f, l, ox + 6, y, 0xFFFFFFFF, true); y += 10; }
					y += 4; li++;
				} else if (b instanceof ItemBody ib) {
					ItemStack st = ib.item().create();
					g.item(st, ox + 6, y);
					if (ib.showDecorations()) g.itemDecorations(f, st, ox + 6, y);
					int ty = y + 4;
					if (ib.description().isPresent()) g.text(f, ib.description().get().contents(), ox + 28, ty, 0xFFFFFFFF, true);
					if (ib.showTooltip() && mx >= ox + 6 && mx < ox + 22 && my >= y && my < y + 16) g.setTooltipForNextFrame(f, st, mx, my);
					y += Math.max(20, ib.height()) + 4; ii++;
				}
			}
		}
		if (slotsH > 0) Pixel.well(g, ox, oy + slotsY, ox + inner, oy + slotsY + slotsH, theme.well);
		Btn hover = null;
		for (Btn b : btns) {
			if (b.kind == Kind.NAV) continue;
			boolean h = over(b, mx, my);
			if (h) hover = b;
			if (b.kind == Kind.SLOT) slot(g, b, h); else button(g, b, h);
		}
		g.disableScissor();
		if (scrolls()) scrollbar(g);

		for (Btn b : btns) if (b.kind == Kind.NAV) { boolean h = over(b, mx, my); if (h) hover = b; button(g, b, h); }
		if (exit != null) { boolean h = over(exit, mx, my); if (h) hover = exit; button(g, exit, h); }

		// (the switch back to the game's own dialogs: a small tab on the panel's corner)
		int tx = px0 + pw - 13, ty = py0 + 4;
		boolean th = mx >= tx && mx < tx + 9 && my >= ty && my < ty + 9;
		Pixel.rect(g, tx, ty, tx + 9, ty + 9, 0xFF000000);
		Pixel.rect(g, tx + 1, ty + 1, tx + 8, ty + 8, th ? 0xFFFFFFA0 : Pixel.lift(accent, 0.55) | 0xFF000000);
		Pixel.rect(g, tx + 2, ty + 3, tx + 7, ty + 4, 0xFF000000); Pixel.rect(g, tx + 2, ty + 5, tx + 7, ty + 6, 0xFF000000);
		if (th) g.setTooltipForNextFrame(f, Component.literal("Switch to classic menus (the game's own dialogs) - a \"Mod menus\" button on them switches back"), mx, my);

		if (hover != null) {
			List<Component> tip = new ArrayList<>();
			if (hover.kind == Kind.SLOT) tip.add(hover.text);
			if (hover.ab != null) hover.ab.button().tooltip().ifPresent(tip::add); else if (hover.tip != null) tip.add(hover.tip);
			if (!tip.isEmpty()) g.setComponentTooltipForNextFrame(f, tip, mx, my);
		}
	}

	static final String[] TAB_NAMES = {"Menu", "⚙ Settings", "Wardrobe"};

	private void tabStrip(GuiGraphicsExtractor g, int mx, int my) {
		Font f = this.font;
		for (int i = 0; i < 3; i++) {
			int[] b = tabBox[i];
			if (b == null) continue;
			boolean on = i == page, h = !on && in(b, mx, my);
			Pixel.rect(g, b[0], b[1], b[2], b[3], 0xFF000000);
			int bg = on ? accent | 0xFF000000 : h ? Pixel.mul(accent, 0.75) | 0xFF000000 : Pixel.mul(accent, 0.45) | 0xFF000000;
			Pixel.rect(g, b[0] + 1, b[1] + 1, b[2] - 1, b[3], bg);
			if (on) Pixel.rect(g, b[0] + 1, b[1] + 1, b[2] - 1, b[1] + 2, Pixel.lift(accent, 0.45) | 0xFF000000);
			boolean light = on && Pixel.lum(accent) > 0.78;
			int ink = light ? Pixel.mul(accent, 0.22) | 0xFF000000 : on ? 0xFFFFFFFF : h ? 0xFFFFFFA0 : 0xFFD8D8D8;
			String t = TAB_NAMES[i];
			g.text(f, Component.literal(t), (b[0] + b[2] - f.width(t)) / 2, b[1] + 4, ink, !light);
		}
	}

	private static boolean in(int[] b, double mx, double my) { return b != null && mx >= b[0] && mx < b[2] && my >= b[1] && my < b[3]; }

	private int[] modelBox() { return new int[]{sx0 + 6, sy0 + 6, sx0 + SIDE_W - 6, sy0 + 6 + Math.min(112, sh - 70)}; }

	static final String[] STATE_NAME = {"Following", "Sitting", "Holding here", "Fighting"};
	static final String[] MODE_NAME = {"Aggressive", "Neutral", "Passive"};

	private void sidePanel(GuiGraphicsExtractor g, int mx, int my) {
		Font f = this.font;
		theme.panel(g, sx0, sy0, sx0 + SIDE_W, sy0 + sh, accent);
		int[] m = modelBox();
		Pixel.well(g, m[0], m[1], m[2], m[3], theme.well);
		long now = System.currentTimeMillis();
		if (!dragging) turn += (turnAt == 0 ? 0 : Math.min(100, now - turnAt)) * 0.02f;
		turnAt = now;
		CrewHud.F c = CrewHud.of(titleWho.key(), titleMain.getString());
		var mc = this.minecraft;
		net.minecraft.world.entity.Entity host = c != null && mc.level != null ? mc.level.getEntity(c.id()) : null;
		boolean drew;
		try { drew = FollowerPreview.draw(g, host, m[0] + 1, m[1] + 1, m[2] - 1, m[3] - 1, turn); }
		catch (RuntimeException ex) { drew = false; }                    // (never a broken menu: their head instead)
		if (!drew) {
			int s = 48, hx = (m[0] + m[2] - s) / 2, hy = (m[1] + m[3] - s) / 2 - 4;
			g.blit(GuiPipeline.TEXTURED, titleWho.head(), hx, hy, 0, 0, s, s, 32, 32, 32, 32);
			String t = c != null ? "" : "Not out right now";                        // (3.5v: their health's right there: they're out)
			g.text(f, Component.literal(t), (m[0] + m[2] - f.width(t)) / 2, hy + s + 4, 0xFFB0B0B0, true);
		} else if (in(m, mx, my) && !dragging) {
			g.setTooltipForNextFrame(f, Component.literal("Drag to turn them round"), mx, my);
		}
		int x = sx0 + 7, y = m[3] + 5, w = SIDE_W - 14;
		if (c == null) return;
		// (health)
		float k = Math.max(0, Math.min(1, c.hp() / c.max()));
		String hp = Math.round(c.hp()) + " / " + Math.round(c.max());
		g.text(f, Component.literal("Health"), x, y, 0xFFE4E4E4, true);
		g.text(f, Component.literal(hp), x + w - f.width(hp), y, 0xFFFFFFFF, true);
		y += 10;
		Pixel.rect(g, x, y, x + w, y + 5, 0xFF000000);
		Pixel.rect(g, x + 1, y + 1, x + 1 + Math.round((w - 2) * k), y + 4, k < 0.3f ? 0xFFE04030 : Pixel.mul(c.col(), 0.95) | 0xFF000000);
		y += 8;
		if (c.ch() >= 0) {
			String ch = c.ch() + "%";
			g.text(f, Component.literal("Charge"), x, y, 0xFFE4E4E4, true);
			g.text(f, Component.literal(ch), x + w - f.width(ch), y, 0xFFFFFFFF, true);
			y += 10;
			Pixel.rect(g, x, y, x + w, y + 4, 0xFF000000);
			Pixel.rect(g, x + 1, y + 1, x + 1 + Math.round((w - 2) * c.ch() / 100f), y + 3, c.ch() >= 100 ? 0xFFFFE070 : Pixel.lift(c.col(), 0.3) | 0xFF000000);
			y += 7;
		}
		if (c.blv() >= 0) {
			boolean maxed = c.blv() >= c.bmax();
			if (c.hon() > 0) {                                                       // (Queen Ava's honours: how strong she's made them)
				String ho = c.hon() >= 3 ? "Rank III: Champion" : "Rank " + "I".repeat(c.hon()) + " of III";
				g.text(f, Component.literal("✦"), x, y, 0xFFFFD040, true);
				g.text(f, Component.literal(ho), x + w - f.width(ho), y, 0xFFFFE9A0, true);
				y += 11;
			}
			String lv = "Bond Lv." + c.blv();
			String xp = maxed ? "MAX" : (c.bpts() + "/" + c.bnxt());
			g.text(f, Component.literal(lv), x, y, maxed ? 0xFFFFE066 : 0xFFFF9CC8, true);
			g.text(f, Component.literal(xp), x + w - f.width(xp), y, 0xFFD0E8D0, true);
			y += 10;
			Pixel.rect(g, x, y, x + w, y + 5, 0xFF0C140C);
			Pixel.rect(g, x + 1, y + 1, x + w - 1, y + 4, 0xFF1E2D1E);
			int iw = w - 2;
			int fw = Math.round(iw * Math.max(0f, Math.min(1f, c.bpr())));
			if (fw > 0) {
				Pixel.rect(g, x + 1, y + 1, x + 1 + fw, y + 4, maxed ? 0xFFFFCA38 : 0xFFFF6FA8);
				Pixel.rect(g, x + 1, y + 1, x + 1 + fw, y + 2, maxed ? 0xFFFFF090 : 0xFFFFB0D0);
			}
			for (int s = 1; s < 5; s++) Pixel.rect(g, x + 1 + (iw * s) / 5, y + 1, x + 2 + (iw * s) / 5, y + 4, 0x55000000);
			y += 8;
		}
		int st = Math.max(0, Math.min(3, c.st()));
		g.text(f, Component.literal(CrewHud.STATE[st] + " " + (c.ord() ? "On your order" : STATE_NAME[st])), x, y, c.ord() ? 0xFFFF7A5A : CrewHud.STATE_COL[st], true);
		y += 10;
		int md = Math.max(0, Math.min(2, c.mode()));
		g.text(f, Component.literal("Mode: " + MODE_NAME[md]), x, y, CrewHud.MODE_COL[md], true);
		y += 10;
		if (c.sp() >= 0) {
			String sp = c.sg() ? "✦ Signature: now!" : c.sp() == 0 ? "✦ Signature ready" : "✧ Signature in " + c.sp() + "s";
			g.text(f, Component.literal(sp), x, y, c.sg() ? 0xFFFFFFFF : c.sp() == 0 ? 0xFFFFD040 : 0xFF909090, true);
		}
	}

	private void header(GuiGraphicsExtractor g) {
		Font f = this.font;
		int x0 = px0 + 3, y0 = py0 + 3, x1 = px0 + pw - 3, y1 = py0 + headH;
		Pixel.rect(g, x0, y0, x1, y1, accent | 0xFF000000);
		Pixel.rect(g, x0, y0, x1, y0 + 1, Pixel.lift(accent, 0.45) | 0xFF000000);
		Pixel.rect(g, x0, y1 - 2, x1, y1, Pixel.mul(accent, 0.7) | 0xFF000000);
		Pixel.rect(g, x0, y1, x1, y1 + 1, 0xFF000000);
		theme.headerDeco(g, x0, y0, x1, y1, accent);
		int tx = x0 + 6;
		if (titleWho != null || titleItem != null) {
			int bx = x0 + 3, by = y0 + 2;
			Pixel.rect(g, bx, by, bx + 34, by + 34, 0xFF000000);
			Pixel.rect(g, bx + 1, by + 1, bx + 33, by + 33, Pixel.lift(accent, 0.55) | 0xFF000000);
			Pixel.rect(g, bx + 1, by + 31, bx + 33, by + 33, Pixel.lift(accent, 0.3) | 0xFF000000);
			if (titleWho != null) g.blit(GuiPipeline.TEXTURED, titleWho.head(), bx + 1, by + 1, 0, 0, 32, 32, 32, 32);
			else {
				var pose = g.pose();
				pose.pushMatrix(); pose.translate(bx + 1, by + 1); pose.scale(2f, 2f);
				g.item(stack(titleItem), 0, 0);
				pose.popMatrix();
			}
			tx = bx + 40;
		}
		boolean light = Pixel.lum(accent) > 0.78;
		int ink = light ? (Pixel.mul(accent, 0.22) | 0xFF000000) : 0xFFFFFFFF;
		int sub = light ? (Pixel.mul(accent, 0.38) | 0xFF000000) : (Pixel.lift(accent, 0.72) | 0xFF000000);
		Component main = Component.literal(titleMain.getString()).withStyle(Style.EMPTY.withBold(true));
		int ty = titleSub.getString().isEmpty() ? (y0 + y1) / 2 - 4 : (headH >= 40 ? y0 + 9 : y0 + 5);
		g.text(f, main, tx, ty, ink, !light);
		if (!titleSub.getString().isEmpty()) {
			String s = f.plainSubstrByWidth(titleSub.getString(), x1 - tx - 16);
			g.text(f, Component.literal(s), tx, ty + 12, sub, !light);
		}
	}

	private void button(GuiGraphicsExtractor g, Btn b, boolean hover) {
		Font f = this.font;
		int x = sx(b), y = sy(b);
		int col = b.accent >= 0 ? b.accent : (b == exit || b.kind == Kind.NAV ? theme.quiet : theme.button(accent));
		if (b.who != null) col = b.who.color();
		Pixel.button(g, x, y, b.w, b.h, col, hover && !b.dim, b.dim);
		int ix = -1;
		if (b.who != null) { g.blit(GuiPipeline.TEXTURED, b.who.head(), x + 2, y + 2, 0, 0, 16, 16, 32, 32, 32, 32); ix = 20; }
		else if (b.item != null) { g.item(stack(b.item), x + 2, y + 2); ix = 20; }
		int textCol = b.dim ? 0xFFB0B0B0 : (hover ? 0xFFFFFFA0 : 0xFFFFFFFF);
		Component words = recolour(b.text, b.dim);
		int vw = b.value != null ? f.width(b.value) + 6 : 0;
		int room = b.w - (ix > 0 ? ix + 4 : 8) - vw - 4;
		FormattedCharSequence line = clip(words, room);
		int lw = f.width(line);
		int lx = ix > 0 || b.value != null ? x + (ix > 0 ? ix + 2 : 6) : x + (b.w - lw) / 2;
		g.text(f, line, lx, y + (b.h - 8) / 2, textCol, true);
		if (b.value != null) {
			Component v = Component.literal(b.value.getString()).withStyle(Style.EMPTY.withBold(true));
			g.text(f, v, x + b.w - 6 - f.width(v), y + (b.h - 8) / 2, b.dim ? 0xFFB0B0B0 : 0xFFFFF2B0, true);
		}
	}

	/** the Rat Pack's row: an inventory slot (its icon, its count), the name beside it */
	private void slot(GuiGraphicsExtractor g, Btn b, boolean hover) {
		Font f = this.font;
		int x = sx(b), y = sy(b);
		if (hover) Pixel.rect(g, x - 1, y - 1, x + b.w + 1, y + b.h + 1, 0x40FFFFFF);
		Pixel.slot(g, x + 1, y + 1);
		if (b.sprite != null) {
			var pose = g.pose();
			pose.pushMatrix(); pose.translate(x + 2, y + 2); pose.scale(2f, 2f);
			g.text(f, b.sprite, 0, 0, 0xFFFFFFFF, false);
			pose.popMatrix();
		}
		if (b.count != null && !b.count.isBlank()) {
			String c = b.count.trim();
			g.nextStratum();
			g.text(f, Component.literal(c), x + 19 - f.width(c), y + 11, 0xFFFFFFFF, true);
		}
		if (b.back) {
			Pixel.rect(g, x + 1, y + 1, x + 8, y + 8, 0xFF000000);
			Pixel.rect(g, x + 2, y + 2, x + 7, y + 7, 0xFFFF8A7A);
			g.text(f, Component.literal("↩"), x + 2, y + 1, 0xFF000000, false);
		}
		FormattedCharSequence name = clip(b.text, b.w - 26);
		g.text(f, name, x + 23, y + 6, b.dim ? 0xFF808080 : 0xFFFFFFFF, true);
	}

	private void scrollbar(GuiGraphicsExtractor g) {
		int x = px0 + pw - 6, y0 = viewY0, y1 = viewY1;
		int view = y1 - y0;
		Pixel.rect(g, x, y0, x + 3, y1, 0xFF000000);
		int th = Math.max(10, view * view / Math.max(1, contentH));
		int ty = y0 + (int) ((view - th) * (scroll / Math.max(1, contentH - view)));
		Pixel.rect(g, x, ty, x + 3, ty + th, Pixel.lift(accent, 0.4) | 0xFF000000);
	}

	/** a label's words, to sit on its button: the accent colour gives way to white; the greys stay, lightened */
	private static Component recolour(Component c, boolean dim) {
		MutableComponent out = Component.empty();
		for (Component p : BmMenus.flat(c)) {
			Style s = p.getStyle();
			int v = s.getColor() == null ? BmMenus.WHITE : s.getColor().getValue() & 0xFFFFFF;
			int nc = dim ? 0xB0B0B0 : (v == BmMenus.GRAY ? 0xE4E4E4 : v == BmMenus.DARK_GRAY ? 0xC8C8C8 : 0xFFFFFF);
			out.append(Component.literal(p.getString()).withStyle(s.withColor(nc)));
		}
		return out;
	}

	private FormattedCharSequence clip(Component c, int w) {
		if (this.font.width(c) <= w) return c.getVisualOrderText();
		var parts = this.font.split(c, Math.max(10, w - this.font.width("…")));
		return parts.isEmpty() ? FormattedCharSequence.EMPTY : FormattedCharSequence.composite(parts.get(0), Component.literal("…").getVisualOrderText());
	}

	private ItemStack stack(Identifier model) {
		return stacks.computeIfAbsent(model, m -> { ItemStack s = new ItemStack(Items.PAPER); s.set(DataComponents.ITEM_MODEL, m); return s; });
	}

	// ================================================================ input
	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
		if (DEBUG) org.slf4j.LoggerFactory.getLogger("bmcompanion").info("[menu] click {} {} {} -> {}", e.button(), e.x(), e.y(), btns.stream().filter(b -> over(b, e.x(), e.y())).map(b -> b.text.getString()).toList());
		if (e.button() != InputConstants.MOUSE_BUTTON_LEFT) return false;
		double mx = e.x(), my = e.y();
		int tx = px0 + pw - 13, ty = py0 + 4;
		if (mx >= tx && mx < tx + 9 && my >= ty && my < ty + 9) {
			click();
			BmMenus.setPixel(false);
			this.minecraft.gui.setScreen(new MultiButtonDialogScreen(prev, dlg, access));
			return true;
		}
		for (Btn b : btns) if (over(b, mx, my)) { press(b); return true; }
		if (exit != null && over(exit, mx, my)) { press(exit); return true; }
		if (tabbed()) for (int i = 0; i < 3; i++) if (in(tabBox[i], mx, my) && tabBtn(i) != null) { press(tabBtn(i)); return true; }
		if (side && in(modelBox(), mx, my)) { dragging = true; return true; }
		return false;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
		if (dragging) { turn += (float) dx * 2.2f; return true; }
		return super.mouseDragged(e, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent e) {
		if (dragging) { dragging = false; return true; }
		return super.mouseReleased(e);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double dx, double dy) {
		if (!scrolls()) return false;
		scroll = Math.max(0, Math.min(contentH - (viewY1 - viewY0), scroll - dy * 12));
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		// (3.5v, the owner: "If you open a follower's settings menu from the quick access wheel ... pressing ESC takes you [to] the rat pack
		//  partner page instead of back to the wheel")
		if (e.key() == InputConstants.KEY_ESCAPE && PartnerWheel.via != null) { PartnerWheel.back(); return true; }
		if (DEBUG) org.slf4j.LoggerFactory.getLogger("bmcompanion").info("[menu] key {} {} {}", e.key(), e.keycode(), e.input());
		int k = e.key();
		if (k >= InputConstants.KEY_1 && k <= InputConstants.KEY_9) {     // (1-9: the first nine buttons, in their order)
			int i = k - InputConstants.KEY_1;
			if (i < btns.size()) { press(btns.get(i)); return true; }
		}
		if (k == InputConstants.KEY_UP || k == InputConstants.KEY_DOWN) { mouseScrolled(0, 0, 0, k == InputConstants.KEY_UP ? 1 : -1); return true; }
		return super.keyPressed(e);                     // (Esc: the dialog's own exit)
	}

	private void press(Btn b) {
		click();
		if (b.run != null) { b.run.run(); return; }
		runAction(b.ab.action().flatMap(a -> a.createAction(Map.of())), dlg.common().afterAction());
	}

	private void click() {
		this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
	}
}
