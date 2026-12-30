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
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.Style;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.dialog.DialogAction;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.sounds.SoundEvents;

import java.util.*;

/**
 * 3.2l: THE PARTNERS PAGE, redrawn. The owner: "the follower wheel UI is incredibly messy on the mod, very difficult to read and
 * follow". The datapack builds each partner as three loose buttons (Call / Send home, ⚙ Menu, Take the item back) cut into
 * pages of 24, and drawn in columns a partner's Menu sat under someone else's name. Here:
 *   LEFT    what acts on everyone (Send all home, Bring them all, Sit all, Teams, Gallery, Show, Sort) and « Rat Pack;
 *   MIDDLE  every partner on the Pack, one line each - their face, their name, and OUT (green) or home - no pages;
 *   RIGHT   the one picked, large: their name, where they are, and three buttons worded for them ("Call Celi", "Celi's menu",
 *           "Take Celi's Moon Charm off the Pack" - that last one asks twice).
 * Every button is the datapack's own (its /trigger, as the page sends it): the list comes from the datapack's own rows
 * (ui/Ui.partners runs p259/w/rows), the left column from the page that was sent. Without the server end, the page as drawn
 * by BmDialogScreen.
 */
public class PartnersScreen extends MultiButtonDialogScreen {
	static final int PURPLE = 0xB48CFF, OUT = 0x55E06A;
	static final Set<Integer> NAV = Set.of(3440, 3441, 3424);          // (the page's own paging: there are no pages here)

	/** a partner: the row's lead button (call / send home / launch), its menu and its take-back */
	static final class Who {
		String name = "?"; boolean out, dim; int col = 0xFFFFFF;
		Component lead, leadTip, icon; String leadCmd;
		String menuCmd; Component menuTip;
		String takeCmd; String takeWhat;
		BmMenus.Who face;
	}

	private final MultiActionDialog page;
	private final List<ActionButton> global = new ArrayList<>();
	private final List<Who> all = new ArrayList<>();
	private boolean loaded;
	private static String picked;                        // (kept while the page is re-sent after a press)
	private String confirmTake; private long confirmAt;
	private int scroll;
	private final Hits hits = new Hits();
	private String flash; private long flashAt;

	private int x0, y0, w, h, leftX, leftW, listX, listY, listW, listH, colW, rowH = 18, cols = 2, cardX, cardW;

	public PartnersScreen(Screen prev, MultiActionDialog page, DialogConnectionAccess access) {
		super(prev, page, access);
		this.page = page;
		for (ActionButton b : page.actions()) if (!NAV.contains(BmMenus.code(b))) global.add(b);
		ask();
	}

	/** the datapack's Partners page (THE RAT PACK · Partners) */
	public static boolean isPage(MultiActionDialog d) {
		if (!d.common().title().getString().contains("Partners") || !d.common().title().getString().contains("RAT PACK")) return false;
		for (ActionButton b : d.actions()) { int c = BmMenus.code(b); if (c == 3352 || c == 3449) return true; }
		return false;
	}

	/** the page came back (a call or a send-home reopens it): the same screen, its rows asked for again */
	public void refresh() { ask(); }

	// ---- 6.7, the owner: "Allow me to sort the partners page in true met order, alphabetical order, or default pack order": here, and not the pack's (its own only knew who'd been met since 3.2). What order, and when each was met, come with the list
	private static final String[] SORTS = { "Pack order", "Order met", "A to Z" };
	private final Map<String, Integer> rank = new HashMap<>(); private final Map<String, Long> met = new HashMap<>();
	private static String bare(String n) { String s = n.toLowerCase(Locale.ROOT).trim(); return s.startsWith("the ") ? s.substring(4) : s; }
	private void sort() {
		net.blackmarket.companion.life.LifeSettings.read(); int how = net.blackmarket.companion.life.LifeSettings.partners; Comparator<Who> pack = Comparator.comparingInt(x -> rank.getOrDefault(bare(x.name), 9999)), az = Comparator.comparing(x -> bare(x.name));
		all.sort(how == 2 ? az : how == 1 ? Comparator.<Who>comparingLong(x -> met.getOrDefault(bare(x.name), Long.MAX_VALUE)).thenComparing(pack) : pack);
	}

	private void ask() {
		CompoundTag t = new CompoundTag(); t.putString("op", "pw_list");
		ClientPlayNetworking.send(new BmPayload.ToServer(t));
	}

	// ================================================================ the list, from the server
	public void update(CompoundTag t) {
		all.clear();
		var ops = this.minecraft.level == null ? null : this.minecraft.level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
		Set<Integer> rowCodes = new HashSet<>();
		Who cur = null;
		for (Tag x : t.getListOrEmpty("acts")) {
			if (!(x instanceof CompoundTag a)) continue;
			Component label = comp(ops, a.get("label")), tip = comp(ops, a.get("tooltip"));
			String cmd = a.getCompound("action").map(c -> c.getStringOr("command", "")).orElse("");
			int code = codeOf(cmd);
			rowCodes.add(code);
			if (code == 3507) continue;                                     // ("nobody's out - show everyone": the Show button does it)
			String text = label.getString().trim();
			if (text.startsWith("What's on your mind")) continue;               // (3.6o: it's in their own menu; read as a partner, it took the Menu and Take buttons of the one above)
			if (text.startsWith("Take the") && cur != null) {
				cur.takeCmd = cmd;
				String tp = tip.getString();
				int k = tp.indexOf(" comes off");
				cur.takeWhat = k > 0 ? tp.substring(0, k) : text.substring(4);
			} else if (text.contains("Menu") && cur != null && cur.menuCmd == null) {
				cur.menuCmd = cmd; cur.menuTip = tip;
			} else {
				cur = new Who();
				cur.lead = label; cur.leadTip = tip; cur.leadCmd = cmd;
				cur.dim = BmMenus.dimmed(label);
				cur.name = nameOf(text);
				cur.out = text.contains("Send ") && text.contains(" home");
				cur.face = BmMenus.follower(cur.name);
				if (cur.face == null) cur.face = BmMenus.followerIn(cur.name);
				cur.col = cur.face != null ? cur.face.color() : BmMenus.accent(label, 0xFFFFFF);
				if (!label.getSiblings().isEmpty() && !label.getSiblings().get(0).getString().contains(" ")) cur.icon = label.getSiblings().get(0);
				all.add(cur);
			}
		}
		global.removeIf(b -> rowCodes.contains(BmMenus.code(b)) && BmMenus.code(b) != 3507);
		rank.clear(); met.clear(); int n = 0; for (Tag x : t.getListOrEmpty("order")) rank.put(bare(x.asString().orElse("")), n++); t.getCompound("met").ifPresent(c -> { for (String k : c.keySet()) met.put(bare(k), c.getLongOr(k, Long.MAX_VALUE)); }); sort();
		loaded = true;
		if (picked == null || find(picked) == null) picked = all.isEmpty() ? null : all.get(0).name;
		clampScroll();
	}

	private static Component comp(net.minecraft.resources.RegistryOps<Tag> ops, Tag t) {
		if (t == null) return Component.empty();
		try { return ComponentSerialization.CODEC.parse(ops != null ? ops : NbtOps.INSTANCE, t).result().orElse(Component.empty()); }
		catch (Exception e) { return Component.empty(); }
	}

	static int codeOf(String cmd) {
		String[] w = cmd.trim().split("\\s+");
		try { return w.length >= 2 ? Integer.parseInt(w[w.length - 1]) : -1; } catch (Exception e) { return -1; }
	}

	/** "◆ Call Celi" / "◆ Send Celi home" / "Launch your Skiff Escort" / "Send your Skiff Escort home": the name */
	static String nameOf(String text) {
		String s = text;
		int i;
		if ((i = s.indexOf("Call ")) >= 0) s = s.substring(i + 5);
		else if ((i = s.indexOf("Send ")) >= 0) { s = s.substring(i + 5); if (s.endsWith(" home")) s = s.substring(0, s.length() - 5); }
		else if ((i = s.indexOf("Launch ")) >= 0) s = s.substring(i + 7);
		if (s.startsWith("your ")) s = s.substring(5);
		int p = s.indexOf(" (");
		if (p > 0) s = s.substring(0, p);
		return s.trim();
	}

	private Who find(String n) { for (Who x : all) if (x.name.equals(n)) return x; return null; }
	private int outCount() { int n = 0; for (Who x : all) if (x.out) n++; return n; }

	// ================================================================ layout
	@Override
	protected void repositionElements() {
		super.repositionElements();
		w = Math.min(470, this.width - 8); h = Math.min(250, this.height - 6);
		x0 = (this.width - w) / 2; y0 = (this.height - h) / 2;
		leftX = x0 + 7; leftW = 92;
		cardW = Math.max(118, Math.min(150, w / 3));
		cardX = x0 + w - 7 - cardW;
		listX = leftX + leftW + 7; listY = y0 + 44;
		listW = cardX - 7 - listX;
		cols = listW >= 190 ? 2 : 1;
		colW = listW / cols;
		listH = (y0 + h - 10 - listY) / rowH * rowH;
	}

	private int rowsShown() { return listH / rowH; }
	private void clampScroll() { int rows = (all.size() + cols - 1) / cols; scroll = Math.max(0, Math.min(scroll, rows - rowsShown())); }

	// ================================================================ drawing
	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		int mx = g.mouseX(), my = g.mouseY(); float a = g.partialTicks();   // (26.4: the mouse and the partial tick come with the graphics)
		Font f = this.font;
		hits.begin();
		String tip = null; List<Component> tipLines = null;
		new Theme.RatPack().body(g, x0, y0, x0 + w, y0 + h, PURPLE);
		// (the band)
		int bx1 = x0 + w - 3, by1 = y0 + 24;
		Pixel.rect(g, x0 + 3, y0 + 3, bx1, by1, 0xFF000000 | PURPLE);
		Pixel.rect(g, x0 + 3, y0 + 3, bx1, y0 + 4, 0xFF000000 | Pixel.lift(PURPLE, 0.45));
		Pixel.rect(g, x0 + 3, by1 - 2, bx1, by1, 0xFF000000 | Pixel.mul(PURPLE, 0.7));
		Pixel.rect(g, x0 + 3, by1, bx1, by1 + 1, 0xFF000000);
		Component title = Component.literal("PARTNERS").withStyle(Style.EMPTY.withBold(true));
		g.text(f, title, x0 + 9, y0 + 9, 0xFFFFFFFF, true);
		String sub = loaded ? all.size() + " on your Rat Pack  ·  " + outCount() + " out with you" : "…";
		g.text(f, Component.literal(sub), x0 + 9 + f.width(title) + 10, y0 + 9, 0xFFEADCFF, true);
		int cx = x0 + w - 20, cy = y0 + 6;
		boolean ch = in(mx, my, cx, cy, 13, 13);
		Pixel.button(g, cx, cy, 13, 13, 0x6E3030, ch, false);
		g.centeredText(f, Component.literal("x"), cx + 7, cy + 2, 0xFFFFFFFF);
		hits.add(cx, cy, 13, 13, () -> { click(); shut(); });
		if (ch) tip = "Close";

		// ---------------------------------------------------------- LEFT: everyone at once
		g.text(f, Component.literal("Everyone"), leftX, y0 + 31, 0xFFE8D6B8, true);
		int ly = y0 + 43;
		ActionButton back = null;
		for (ActionButton b : global) {
			int code = BmMenus.code(b);
			if (code == 8672) { back = b; continue; }
			if (b.button().label().getString().contains("Sort:")) continue;           // (ours, below)
			if (code == 2 || code < 0) continue;                               // (Close: the cross does it)
			String words = b.button().label().getString().trim();
			boolean dim = BmMenus.dimmed(b.button().label());
			boolean hov = in(mx, my, leftX, ly, leftW, 16);
			int col = code == 3449 ? 0xB0703A : code == 3448 ? 0x6A8FC8 : code == 3507 || code == 3508 ? 0x5E4A3A : 0x8B6CC8;
			Pixel.button(g, leftX, ly, leftW, 16, col, hov, dim);
			g.text(f, Component.literal(f.plainSubstrByWidth(words, leftW - 8)), leftX + 4, ly + 4, dim ? 0xFFA0A0A0 : 0xFFFFFFFF, true);
			if (hov) tipLines = b.button().tooltip().map(List::of).orElse(null);
			final ActionButton fb = b;
			if (!dim) hits.add(leftX, ly, leftW, 16, () -> { click(); runAction(fb.action().flatMap(x -> x.createAction(Map.of())), page.common().afterAction()); });
			ly += 18;
		}
		{
			int how = net.blackmarket.companion.life.LifeSettings.partners; boolean hov = in(mx, my, leftX, ly, leftW, 16); Pixel.button(g, leftX, ly, leftW, 16, 0x8B6CC8, hov, false); g.text(f, Component.literal("Sort: " + SORTS[how]), leftX + 4, ly + 4, 0xFFFFFFFF, true);
			if (hov) tip = switch (how) { case 1 -> "The order you met them in. Click for A to Z."; case 2 -> "By name. Click for the pack's order."; default -> "The best known first. Click for the order you met them in."; };
			hits.add(leftX, ly, leftW, 16, () -> { click(); net.blackmarket.companion.life.LifeSettings.partners = (net.blackmarket.companion.life.LifeSettings.partners + 1) % 3; net.blackmarket.companion.life.LifeSettings.save(); sort(); scroll = 0; }); ly += 18;
		}
		if (back != null) {
			int byy = y0 + h - 26;
			boolean hov = in(mx, my, leftX, byy, leftW, 16);
			Pixel.button(g, leftX, byy, leftW, 16, 0x5E4A3A, hov, false);
			g.text(f, Component.literal("« Rat Pack"), leftX + 4, byy + 4, 0xFFFFFFFF, true);
			final ActionButton fb = back;
			hits.add(leftX, byy, leftW, 16, () -> { click(); runAction(fb.action().flatMap(x -> x.createAction(Map.of())), page.common().afterAction()); });
			if (hov) tip = "Back to the Rat Pack";
		}

		// ---------------------------------------------------------- MIDDLE: every partner, one line each
		g.text(f, Component.literal("Your partners - click one"), listX, y0 + 31, 0xFFE8D6B8, true);
		Pixel.well(g, listX - 2, listY - 2, listX + listW + 2, listY + listH + 2, 0x24170E);
		if (!loaded) g.text(f, Component.literal("…"), listX + 6, listY + 6, 0xFFB8A890, false);
		else if (all.isEmpty()) {
			int yy = listY + 6;
			for (var l : f.split(Component.literal("No partners on your Rat Pack yet. Hold a follower's own item in your off hand and use the Rat Pack to put them on."), listW - 12)) { g.text(f, l, listX + 6, yy, 0xFFF0E0C0, false); yy += 10; }
		}
		for (int i = 0; i < rowsShown() * cols; i++) {
			int k = scroll * cols + i;
			if (k >= all.size()) break;
			Who p = all.get(k);
			int rx = listX + (i % cols) * colW, ry = listY + (i / cols) * rowH, rw = colW - (i % cols == cols - 1 ? 0 : 2);
			boolean sel = p.name.equals(picked), hov = in(mx, my, rx, ry, rw, rowH - 1);
			int bg = sel ? 0xFF5A4380 : hov ? 0xFF3A2A1E : ((i / cols) % 2 == 0 ? 0xFF2C1F15 : 0xFF261A11);
			Pixel.rect(g, rx, ry, rx + rw, ry + rowH - 1, bg);
			if (sel) { Pixel.rect(g, rx, ry, rx + 2, ry + rowH - 1, 0xFFFFE080); }
			face(g, f, p, rx + 3, ry + 1, 16);
			if (PartnerWheel.Favourites.has(p.name)) g.text(f, Component.literal("★"), rx + 13, ry + 9, 0xFFFFE070, true);
			int nameW = rw - 24 - (p.out ? 26 : 0);
			g.text(f, Component.literal(f.plainSubstrByWidth(p.name, nameW)).withStyle(Style.EMPTY.withColor(p.col)), rx + 23, ry + 5, 0xFFFFFFFF, true);
			if (p.out) {
				int ox = rx + rw - 26;
				Pixel.rect(g, ox, ry + 4, ox + 23, ry + 13, 0xFF1E5A28);
				g.text(f, Component.literal("OUT"), ox + 3, ry + 5, 0xFF8CFF9A, false);
			}
			hits.add(rx, ry, rw, rowH - 1, () -> { click(); if (p.name.equals(picked) && doubleClick()) lead(p); picked = p.name; confirmTake = null; lastClick = System.currentTimeMillis(); });
			if (hov) { tipLines = new ArrayList<>(); tipLines.add(Component.literal(p.name).withStyle(Style.EMPTY.withColor(p.col).withBold(true)));
				tipLines.add(Component.literal(p.out ? "Out with you" : "At home").withStyle(Style.EMPTY.withColor(p.out ? OUT : 0xAAAAAA)));
				tipLines.add(Component.literal("Double-click: " + (p.out ? "send home" : "call")).withStyle(Style.EMPTY.withColor(0x888888))); }
		}
		int rows = (all.size() + cols - 1) / cols;
		if (rows > rowsShown()) {
			int sx = listX + listW + 3;
			Pixel.rect(g, sx, listY, sx + 3, listY + listH, 0xFF000000);
			int th = Math.max(10, listH * rowsShown() / rows), ty = listY + (listH - th) * scroll / Math.max(1, rows - rowsShown());
			Pixel.rect(g, sx, ty, sx + 3, ty + th, 0xFFB48CFF);
		}

		// ---------------------------------------------------------- RIGHT: the one picked
		int kx = cardX, ky = y0 + 29, kb = y0 + h - 8;
		Pixel.well(g, kx, ky, kx + cardW, kb, 0x24170E);
		Who p = picked == null ? null : find(picked);
		if (p == null) {
			int yy = ky + 8;
			for (var l : f.split(Component.literal(loaded && all.isEmpty() ? "" : "Pick a partner on the left."), cardW - 12)) { g.text(f, l, kx + 6, yy, 0xFFB8A890, false); yy += 10; }
		} else {
			face(g, f, p, kx + (cardW - 40) / 2, ky + 6, 40);
			// (3.2r) ★ on the wheel: your favourites are the ones the Partner Wheel's key rings round you (eight at most)
			{
				boolean fav = PartnerWheel.Favourites.has(p.name);
				int sx = kx + cardW - 18, sy = ky + 4;
				boolean hov = in(mx, my, sx, sy, 14, 14);
				Pixel.button(g, sx, sy, 14, 14, fav ? 0xC89A2A : 0x4A3A2A, hov, false);
				g.centeredText(f, Component.literal(fav ? "★" : "☆"), sx + 7, sy + 3, fav ? 0xFFFFF0A0 : 0xFFC0B0A0);
				hits.add(sx, sy, 14, 14, () -> { click();
					if (!PartnerWheel.Favourites.toggle(p.name)) flash("Your wheel holds " + PartnerWheel.Favourites.MAX + " - take one off first.");
					else flash(PartnerWheel.Favourites.has(p.name) ? p.name + " is on your wheel (hold " + net.blackmarket.companion.BMCompanionClient.wheelKey() + ")." : p.name + " is off your wheel."); });
				if (hov) tip = fav ? "On your Partner Wheel's ring - click to take off" : "Put on your Partner Wheel's ring (hold its key: G)";
			}
			int yy = ky + 50;
			for (var l : f.split(Component.literal(p.name).withStyle(Style.EMPTY.withColor(p.col).withBold(true)), cardW - 10).stream().limit(2).toList()) { g.centeredText(f, l, kx + cardW / 2, yy, 0xFFFFFFFF); yy += 10; }
			String where = p.out ? "● Out with you" : "At home";
			g.centeredText(f, Component.literal(where), kx + cardW / 2, yy + 1, p.out ? 0xFF7AFF8A : 0xFFB0A090);
			yy += 16;
			int bw = cardW - 12, bx = kx + 6;
			// (1) call / send home
			{
				String words = p.leadCmd == null ? null : p.lead.getString().contains("Launch") ? "Launch it" : p.out ? "Send " + shortName(p) + " home" : "Call " + shortName(p);
				if (words != null) {
					boolean hov = in(mx, my, bx, yy, bw, 20);
					Pixel.button(g, bx, yy, bw, 20, p.out ? 0xB0703A : 0x4E9A3E, hov, p.dim);
					g.centeredText(f, Component.literal(f.plainSubstrByWidth(words, bw - 6)).withStyle(Style.EMPTY.withBold(true)), bx + bw / 2, yy + 6, p.dim ? 0xFFA0A0A0 : 0xFFFFFFFF);
					if (!p.dim) hits.add(bx, yy, bw, 20, () -> { click(); lead(p); });
					if (hov) tipLines = List.of(p.leadTip);
					yy += 23;
				}
			}
			// (2) their own menu
			if (p.menuCmd != null) {
				boolean hov = in(mx, my, bx, yy, bw, 18);
				Pixel.button(g, bx, yy, bw, 18, 0x4A6FA8, hov, false);
				g.centeredText(f, Component.literal(f.plainSubstrByWidth("⚙ " + shortName(p) + "'s menu", bw - 6)), bx + bw / 2, yy + 5, 0xFFFFFFFF);
				hits.add(bx, yy, bw, 18, () -> { click(); run(p.menuCmd); });
				if (hov) tipLines = List.of(p.menuTip);
				yy += 20;
				g.centeredText(f, Component.literal("wardrobe · buffs · choices"), kx + cardW / 2, yy, 0xFF8C7A68);
				yy += 12;
			}
			// (3) take their item off the Pack - asks twice
			if (p.takeCmd != null) {
				int ty = Math.max(yy + 4, kb - 24);
				boolean asking = p.name.equals(confirmTake) && System.currentTimeMillis() - confirmAt < 4000;
				boolean hov = in(mx, my, bx, ty, bw, 16);
				Pixel.button(g, bx, ty, bw, 16, asking ? 0xA03A3A : 0x6A5040, hov, false);
				g.centeredText(f, Component.literal(asking ? "Click again to take it off" : "Take off the Pack"), bx + bw / 2, ty + 4, 0xFFFFFFFF);
				hits.add(bx, ty, bw, 16, () -> {
					click();
					if (p.name.equals(confirmTake) && System.currentTimeMillis() - confirmAt < 4000) { confirmTake = null; run(p.takeCmd); }
					else { confirmTake = p.name; confirmAt = System.currentTimeMillis(); }
				});
				if (hov) tip = (p.takeWhat == null ? "Their item" : p.takeWhat) + " comes off the Rat Pack, back to your inventory";
			}
		}

		if (flash != null && System.currentTimeMillis() - flashAt < 3500) Pixel.note(g, f, flash, x0 + w / 2, y0 + h - 9, w - 24);
		if (tipLines != null && !tipLines.isEmpty()) g.setComponentTooltipForNextFrame(f, tipLines, mx, my);
		else if (tip != null) g.setTooltipForNextFrame(f, Component.literal(tip), mx, my);
		hits.end();
	}

	/** a partner's face: their head (the mod's portrait), or the sprite their row shows, or their initial */
	private void face(GuiGraphicsExtractor g, Font f, Who p, int x, int y, int size) {
		Pixel.rect(g, x - 1, y - 1, x + size + 1, y + size + 1, p.out ? 0xFF3FBF4F : 0xFF000000);
		Pixel.rect(g, x, y, x + size, y + size, 0xFF3A2A1E);
		if (p.face != null) {
			var pose = g.pose(); pose.pushMatrix(); pose.translate(x, y); pose.scale(size / 32f, size / 32f);
			g.blit(GuiPipeline.TEXTURED, p.face.head(), 0, 0, 0, 0, 32, 32, 32, 32);
			pose.popMatrix();
		} else if (p.icon != null) {
			var pose = g.pose(); pose.pushMatrix(); pose.translate(x + size / 2f - 4 * size / 16f, y + size / 2f - 4 * size / 16f); pose.scale(size / 16f, size / 16f);
			g.text(f, p.icon, 0, 0, 0xFFFFFFFF, false);
			pose.popMatrix();
		} else g.centeredText(f, Component.literal(p.name.isEmpty() ? "?" : p.name.substring(0, 1)), x + size / 2, y + size / 2 - 4, 0xFFFFFFFF);
	}

	/** the name as the buttons say it */
	private static String shortName(Who p) { return p.name; }

	private void lead(Who p) {
		if (p.dim) { flash(p.leadTip.getString()); return; }
		if (p.leadCmd != null) run(p.leadCmd);
	}

	/** a row button: its own command, as the page would send it (the page comes back with the change) */
	private void run(String cmd) {
		runAction(Optional.of(new ClickEvent.RunCommand(cmd.startsWith("/") ? cmd.substring(1) : cmd)), DialogAction.NONE);
	}

	public void flash(String s) { flash = s; flashAt = System.currentTimeMillis(); }

	private long lastClick;
	private boolean doubleClick() { return System.currentTimeMillis() - lastClick < 350; }
	private static boolean in(double mx, double my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }

	// ================================================================ input
	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
		boolean left = e.button() == InputConstants.MOUSE_BUTTON_LEFT;
		if (!left) return false;
		return hits.click(e.x(), e.y(), false) || in(e.x(), e.y(), x0, y0, w, h);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double dx, double dy) { scroll -= (int) Math.signum(dy); clampScroll(); return true; }

	@Override
	public boolean keyPressed(KeyEvent e) {
		int k = e.key();
		if (k == InputConstants.KEY_UP || k == InputConstants.KEY_DOWN) {        // (up/down: the next partner)
			int i = Math.max(0, all.indexOf(picked == null ? null : find(picked)));
			i = Math.max(0, Math.min(all.size() - 1, i + (k == InputConstants.KEY_UP ? -1 : 1)));
			if (!all.isEmpty()) { picked = all.get(i).name; int row = i / cols; if (row < scroll) scroll = row; if (row >= scroll + rowsShown()) scroll = row - rowsShown() + 1; }
			return true;
		}
		Who p = picked == null ? null : find(picked);
		if (p != null && e.isConfirmation()) { click(); lead(p); return true; }
		if (this.minecraft.options.keyInventory.matches(e)) { shut(); return true; }
		return super.keyPressed(e);
	}

	public void shut() { runAction(Optional.empty(), DialogAction.CLOSE); }

	private void click() { this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK)); }
}
