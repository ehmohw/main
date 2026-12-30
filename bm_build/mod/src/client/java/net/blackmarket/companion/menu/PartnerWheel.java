package net.blackmarket.companion.menu;

import com.mojang.blaze3d.platform.InputConstants;
import net.blackmarket.companion.net.BmPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.EntityHitResult;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * 3.2r: THE PARTNER WHEEL, AS A WHEEL - the owner: "the radial favorite menu so the partner wheel actually functions as a wheel".
 * Hold its key (Controls › Black Market › Partner Wheel, V unless you change it):
 *   OUTER RING   up to eight of your partners - your favourites (★ them on the Partners page), else the first eight. Let go of
 *                the key (or click) over one: called, or sent home if they're out - the Partners page's own button, run by the
 *                server as that page would (ui/Ui "pw_do"). Right-click one: their own menu.
 *   INNER RING   your orders (body/Crew): ⚔ Attack (what you were looking at as you opened it) · ■ Hold / Follow · ↺ Regroup ·
 *                ✦ Rally. These work without the Partner Wheel item; the partners need it with you (or on your Rat Pack), as
 *                the item itself does.
 *   EMOTES       (3.4a) hold Shift with the wheel open: the inner ring is your emotes - wave, cheer, dance, sit with me,
 *                come here - and the followers near you answer (life/Life.emote).
 *   TAP          the key pressed and let go without picking anything: the Partners page, as using the wheel opens it.
 * The middle names what you're over. Esc or letting go in the middle: nothing.
 */
public class PartnerWheel extends Screen {
	static final int PURPLE = 0xB48CFF, OUT = 0x55E06A;
	static final int R_IN = 26, R_CMD = 52, R_SPLIT = 78, R_OUT = 104;

	record P(String name, boolean out, boolean dim, int col, String lead, String menu, String tip, BmMenus.Who face) {}
	record Cmd(String id, String glyph, String label, String tip, int col) {}
	static final Cmd[] CMDS = {
		new Cmd("attack", "⚔", "Attack", "Set everyone near on what you were looking at (20 s - any battle mode)", 0xE0604A),
		new Cmd("hold", "■", "Hold", "Stay where you stand - and fight what comes near. Again: follow me.", 0xE8C050),
		new Cmd("regroup", "↺", "Regroup", "Orders dropped - everyone back to your side", 0x7AC85A),
		new Cmd("special", "✦", "Rally", "Their signature moves, ready now (every 30 s)", 0xD0A0FF)};
	static final Cmd[] EMOTES = {
		new Cmd("wave", "☺", "Wave", "Wave to them - they wave back", 0x6AC8E8),
		new Cmd("cheer", "★", "Cheer", "A cheer - they cheer with you", 0xE8C050),
		new Cmd("dance", "♪", "Dance", "Dance - they dance too, a while", 0xE080C0),
		new Cmd("sit", "▾", "Sit", "They come and sit by you, till you move", 0x9AD06A),
		new Cmd("come", "➜", "Come", "They come to you", 0xD0A0FF),
		new Cmd("pose", "✦", "Pose!", "Line up beside you and hold a group photo pose (8 s)", 0xFF80C8)};

	private boolean emo() { return minecraft != null && minecraft.hasShiftDown(); }

	/** 3.5v: the wheel you came from, while the menu it opened (and the ones past that) is up: Esc goes back to it */
	static PartnerWheel via; private static int gone;
	static void back() { PartnerWheel w = via; via = null; PartnerWheel n = new PartnerWheel(w.key); n.kept = true; n.sawRelease = true; Minecraft.getInstance().gui.setScreen(n); }
	public static void watch(Minecraft mc) { if (via == null) return; gone = mc.gui.screen() instanceof BmDialogScreen || mc.gui.screen() instanceof ClassicScreen ? 0 : gone + 1; if (gone > 30) via = null; }

	private final KeyMapping key;
	private final int target;                         // (what you were looking at: Attack's mob, -1 none)
	private final String targetName;
	private final long opened = System.currentTimeMillis();
	private final List<P> partners = new ArrayList<>();
	private final List<P> active = new ArrayList<>(); // (3.5k: all currently summoned followers, always shown at the top of the wheel)
	private int page;                                 // (3.5c: 8 partners per page, scroll or arrows to flip through up to 64 favourites)
	private static final int PER_PAGE = 8;
	private boolean loaded, noWheel;
	private int hover = -1;                           // (0-3 a command, 10+ a partner)
	private boolean picked;
	private boolean kept = true;                      // (3.5e: tap V to open and stay open; press V again, Esc, or click outside to close)
	private boolean sawRelease;                       // (3.5d: ignore OS key-repeat while V is held down)
	private long again;                               // (when the ring was last asked for again)
	public static long closedAt;                      // (3.5d: debounce reopen after closing so holding V never pops up Partners menu)
	private int dragIdx = -1;                         // (3.5e: index in partners being click-dragged to reorder, -1 none)
	private double dragStartX, dragStartY;
	private boolean dragging;
	static final String[] MODE_NAMES = { "Aggressive", "Neutral", "Passive" };
	static final int[] MODE_COLS = { 0xE05A4A, 0xD8B840, 0x58B86A };

	public PartnerWheel(KeyMapping key) {
		super(Component.literal("Partner Wheel"));
		this.key = key;
		Minecraft mc = Minecraft.getInstance();
		Entity t = net.blackmarket.companion.BMCompanionClient.aimed(mc);      // (3.3a: out to 32 blocks, not just in reach)
		target = t == null ? -1 : t.getId();
		targetName = t == null ? null : t.getName().getString();
		CompoundTag q = new CompoundTag(); q.putString("op", "pw_list");
		if (ClientPlayNetworking.canSend(BmPayload.ToServer.TYPE)) ClientPlayNetworking.send(new BmPayload.ToServer(q));
	}

	@Override public boolean isPauseScreen() { return false; }

	// ================================================================ the partners (the same list the Partners page gets)
	public void update(CompoundTag t) {
		partners.clear();
		active.clear();
		var ops = minecraft.level == null ? null : minecraft.level.registryAccess().createSerializationContext(NbtOps.INSTANCE);
		List<P> all = new ArrayList<>();
		String name = null, lead = null, tip = null, menu = null; boolean out = false, dim = false;
		for (Tag x : t.getListOrEmpty("acts")) {
			if (!(x instanceof CompoundTag a)) continue;
			Component label = comp(ops, a.get("label"));
			String cmd = a.getCompound("action").map(c -> c.getStringOr("command", "")).orElse("");
			String text = label.getString().trim();
			if (PartnersScreen.codeOf(cmd) == 3507) continue;
			if (text.startsWith("Take the")) continue;
			if (text.startsWith("What's on your mind")) continue;                    // (3.6o: under each one that's out (Hearts.rows): it was read as another partner, and took their Menu button)
			if (text.contains("Menu") && name != null && menu == null) { menu = cmd; continue; }
			if (name != null) all.add(make(name, out, dim, lead, menu, tip));
			name = PartnersScreen.nameOf(text); lead = cmd; menu = null; out = text.contains("Send ") && text.contains(" home"); dim = BmMenus.dimmed(label);
			tip = comp(ops, a.get("tooltip")).getString();
		}
		if (name != null) all.add(make(name, out, dim, lead, menu, tip));
		for (P p : all) if (p.out) active.add(p);
		List<String> fav = Favourites.list();
		if (!fav.isEmpty()) {
			for (String n : fav) for (P p : all) if (p.name.equals(n) && partners.size() < Favourites.MAX) partners.add(p);
		}
		if (partners.isEmpty()) {
			for (P p : all) if (p.out && partners.size() < Favourites.MAX) partners.add(p);
			for (P p : all) if (!p.out && partners.size() < Favourites.MAX) partners.add(p);
		}
		int maxPage = Math.max(0, (partners.size() - 1) / PER_PAGE);
		if (page > maxPage) page = maxPage;
		loaded = true;
	}

	public void noWheel() { noWheel = true; loaded = true; }

	private static P make(String name, boolean out, boolean dim, String lead, String menu, String tip) {
		BmMenus.Who face = BmMenus.follower(name);
		if (face == null) face = BmMenus.followerIn(name);
		return new P(name, out, dim, face != null ? face.color() : 0xFFFFFF, lead, menu, tip, face);
	}

	private static Component comp(net.minecraft.resources.RegistryOps<Tag> ops, Tag t) {
		if (t == null) return Component.empty();
		try { return ComponentSerialization.CODEC.parse(ops != null ? ops : NbtOps.INSTANCE, t).result().orElse(Component.empty()); }
		catch (Exception e) { return Component.empty(); }
	}

	private int pageCount() { return Math.max(1, (partners.size() + PER_PAGE - 1) / PER_PAGE); }
	private int pageStart() { return page * PER_PAGE; }
	private int pageSize() { return Math.max(0, Math.min(PER_PAGE, partners.size() - pageStart())); }
	private void flip(int delta) {
		int pc = pageCount();
		if (pc <= 1) return;
		page = Math.floorMod(page + delta, pc);
		minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
	}

	// ================================================================ picking: by the mouse's direction from the middle
	private int at(double mx, double my) {
		int cx = width / 2, cy = height / 2;
		// (3.5k: active followers bar at the top of the wheel: 100 + i)
		if (!active.isEmpty()) {
			int as = 22, agap = 6, ay = Math.max(16, cy - R_OUT - 48);
			int totalW = active.size() * as + (active.size() - 1) * agap;
			int ax0 = cx - totalW / 2;
			if (my >= ay - 2 && my <= ay + as + 2) {
				for (int i = 0; i < active.size(); i++) {
					int bx = ax0 + i * (as + agap);
					if (mx >= bx - 2 && mx <= bx + as + 2) return 100 + i;
				}
			}
		}
		if (pageCount() > 1) {
			int py = cy + R_OUT + 31;
			if (my >= py && my <= py + 14) {
				if (mx >= cx - 74 && mx <= cx - 60) return 30;      // (< prev page)
				if (mx >= cx + 60 && mx <= cx + 74) return 31;      // (> next page)
			}
		}
		// (3.5e: battle mode buttons at the bottom: 40=Aggressive, 41=Neutral, 42=Passive; 3.5i: 43=Send All Home below Neutral)
		int my0 = Math.min(height - 38, cy + R_OUT + 58);
		if (my >= my0 && my <= my0 + 16) {
			int bw = 64, gap = 6, startX = cx - (bw * 3 + gap * 2) / 2;
			for (int i = 0; i < 3; i++) {
				int bx = startX + i * (bw + gap);
				if (mx >= bx && mx <= bx + bw) return 40 + i;
			}
		}
		int my1 = my0 + 20, hw = 92;
		if (my >= my1 && my <= my1 + 16 && mx >= cx - hw / 2 && mx <= cx + hw / 2) return 43;
		double dx = mx - cx, dy = my - cy, d = Math.hypot(dx, dy);
		if (d < R_IN * 0.8) return -1;
		double ang = (Math.toDegrees(Math.atan2(dx, -dy)) + 360) % 360;   // (0 up, clockwise)
		if ((d < R_SPLIT || partners.isEmpty()) && emo()) return 20 + (int) (((ang + 30) % 360) / 60);
		if (d < R_SPLIT || partners.isEmpty()) return (int) (((ang + 45) % 360) / 90);
		int n = pageSize();
		if (n <= 0) return -1;
		return 10 + (int) (((ang + 180.0 / n) % 360) / (360.0 / n));
	}

	private static int[] spot(double ang, int r, int cx, int cy) {
		double a = Math.toRadians(ang);
		return new int[]{cx + (int) Math.round(Math.sin(a) * r), cy - (int) Math.round(Math.cos(a) * r)};
	}

	// ================================================================ drawing
	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		int mx = g.mouseX(), my = g.mouseY(); float a = g.partialTicks();   // (26.4: the mouse and the partial tick come with the graphics)
		Font f = font;
		int cx = width / 2, cy = height / 2;
		g.fill(0, 0, width, height, 0x50000000);
		hover = at(mx, my);
		// (the rings: dots round each)
		for (int i = 0; i < 72; i++) {
			int[] o = spot(i * 5, R_SPLIT, cx, cy); Pixel.rect(g, o[0], o[1], o[0] + 1, o[1] + 1, 0x60FFFFFF);
			int[] p = spot(i * 5, R_OUT + 22, cx, cy); Pixel.rect(g, p[0], p[1], p[0] + 1, p[1] + 1, 0x40B48CFF);
		}
		// (the middle)
		Pixel.rect(g, cx - R_IN, cy - R_IN, cx + R_IN, cy + R_IN, 0xC0181020);
		Pixel.rect(g, cx - R_IN, cy - R_IN, cx + R_IN, cy - R_IN + 1, 0xFFB48CFF);
		// (a line from the middle to what you're over)
		if (hover >= 0) {
			double dx = mx - cx, dy = my - cy, d = Math.max(1, Math.hypot(dx, dy));
			for (int s = R_IN; s < Math.min(d, R_OUT + 20); s += 3) Pixel.rect(g, cx + (int) (dx / d * s), cy + (int) (dy / d * s), cx + (int) (dx / d * s) + 1, cy + (int) (dy / d * s) + 1, 0x90FFFFFF);
		}
		// ---------------------------------------------------------- TOP: active followers bar (always visible at top!)
		if (!active.isEmpty()) {
			int as = 22, agap = 6, ay = Math.max(16, cy - R_OUT - 48);
			int totalW = active.size() * as + (active.size() - 1) * agap;
			int ax0 = cx - totalW / 2;
			Pixel.rect(g, ax0 - 6, ay - 13, ax0 + totalW + 6, ay + as + 5, 0xA0140E1C);
			Pixel.rect(g, ax0 - 6, ay - 13, ax0 + totalW + 6, ay - 12, 0xFF3FBF4F);
			g.centeredText(f, Component.literal("Active (" + active.size() + ")"), cx, ay - 11, 0xFF70E880);
			for (int i = 0; i < active.size(); i++) {
				P ap = active.get(i);
				int bx = ax0 + i * (as + agap);
				boolean hov = hover == 100 + i;
				int border = hov ? 0xFFFFE080 : 0xFF3FBF4F;
				Pixel.rect(g, bx - 2, ay - 2, bx + as + 2, ay + as + 2, border);
				Pixel.rect(g, bx, ay, bx + as, ay + as, 0xFF3A2A1E);
				if (ap.face != null) {
					var pose = g.pose(); pose.pushMatrix(); pose.translate(bx, ay); pose.scale(as / 32f, as / 32f);
					g.blit(GuiPipeline.TEXTURED, ap.face.head(), 0, 0, 0, 0, 32, 32, 32, 32);
					pose.popMatrix();
				} else g.centeredText(f, Component.literal(ap.name.isEmpty() ? "?" : ap.name.substring(0, 1)), bx + as / 2, ay + as / 2 - 4, 0xFFFFFFFF);
			}
		}
		// ---------------------------------------------------------- INNER: your orders
		for (int i = 0; i < (emo() ? EMOTES.length : 4); i++) {
			if (emo()) {      // (3.4a: Shift - your emotes; 3.5o: 6 evenly-spaced slices including Group Pose!)
				Cmd c = EMOTES[i];
				int[] o = spot(i * (360.0 / EMOTES.length), R_CMD, cx, cy);
				Pixel.button(g, o[0] - 21, o[1] - 13, 42, 26, c.col(), hover == 20 + i, false);
				g.centeredText(f, Component.literal(c.glyph()), o[0], o[1] - 9, 0xFFFFFFFF);
				g.centeredText(f, Component.literal(f.plainSubstrByWidth(c.label(), 40)), o[0], o[1] + 2, 0xFFFFFFFF);
				continue;
			}
			Cmd c = CMDS[i];
			int[] o = spot(i * 90, R_CMD, cx, cy);
			boolean hov = hover == i, dim = i == 0 && target < 0;
			int bw = 44, bh = 26;
			Pixel.button(g, o[0] - bw / 2, o[1] - bh / 2, bw, bh, c.col(), hov, dim);
			g.centeredText(f, Component.literal(c.glyph()), o[0], o[1] - 9, dim ? 0xFFA0A0A0 : 0xFFFFFFFF);
			String lab = c.id().equals("hold") && CrewHud.crew.stream().anyMatch(x -> x.st() == 2) ? "Follow" : c.label();
			g.centeredText(f, Component.literal(lab), o[0], o[1] + 2, dim ? 0xFFA0A0A0 : 0xFFFFFFFF);
		}
		// ---------------------------------------------------------- OUTER: your partners (paged, 8 per ring)
		int start = pageStart(), n = pageSize(), pc = pageCount();
		for (int i = 0; i < n; i++) {
			int idx = start + i;
			P p = partners.get(idx);
			int[] o = spot(i * 360.0 / n, R_OUT, cx, cy);
			boolean hov = hover == 10 + i;
			boolean isDragged = dragging && dragIdx == idx;
			int s = hov ? 30 : 26;
			int bx = o[0] - s / 2, by = o[1] - s / 2;
			int border = isDragged ? 0x60FFE080 : hov ? (dragging ? 0xFF60FFFF : 0xFFFFE080) : p.out ? 0xFF3FBF4F : 0xFF000000;
			Pixel.rect(g, bx - 2, by - 2, bx + s + 2, by + s + 2, border);
			Pixel.rect(g, bx, by, bx + s, by + s, 0xFF3A2A1E);
			if (p.face != null) {
				var pose = g.pose(); pose.pushMatrix(); pose.translate(bx, by); pose.scale(s / 32f, s / 32f);
				g.blit(GuiPipeline.TEXTURED, p.face.head(), 0, 0, 0, 0, 32, 32, 32, 32);
				pose.popMatrix();
			} else g.centeredText(f, Component.literal(p.name.isEmpty() ? "?" : p.name.substring(0, 1)), o[0], o[1] - 4, 0xFFFFFFFF);
			if (p.dim || isDragged) Pixel.rect(g, bx, by, bx + s, by + s, 0x90000000);
			String nm = f.plainSubstrByWidth(p.name, 64);
			int ty = by + s + 4;
			Pixel.rect(g, o[0] - f.width(nm) / 2 - 2, ty - 1, o[0] + f.width(nm) / 2 + 2, ty + 9, 0xA0000000);
			g.centeredText(f, Component.literal(nm), o[0], ty, 0xFF000000 | p.col);
		}
		// (3.5e: draw dragged partner icon following the cursor)
		if (dragging && dragIdx >= 0 && dragIdx < partners.size()) {
			P dp = partners.get(dragIdx);
			int ds = 28, dbx = mx - ds / 2, dby = my - ds / 2;
			Pixel.rect(g, dbx - 2, dby - 2, dbx + ds + 2, dby + ds + 2, 0xFFFFE080);
			Pixel.rect(g, dbx, dby, dbx + ds, dby + ds, 0xFF3A2A1E);
			if (dp.face != null) {
				var pose = g.pose(); pose.pushMatrix(); pose.translate(dbx, dby); pose.scale(ds / 32f, ds / 32f);
				g.blit(GuiPipeline.TEXTURED, dp.face.head(), 0, 0, 0, 0, 32, 32, 32, 32);
				pose.popMatrix();
			} else g.centeredText(f, Component.literal(dp.name.isEmpty() ? "?" : dp.name.substring(0, 1)), mx, my - 4, 0xFFFFFFFF);
		}
		// ---------------------------------------------------------- the middle: what you're over
		String l1, l2 = null; int c1 = 0xFFFFFFFF;
		if (hover >= 0 && hover < 4) {
			Cmd c = CMDS[hover];
			l1 = c.glyph() + " " + c.label();
			l2 = hover == 0 ? (targetName != null ? "→ " + targetName : "Look at a mob first") : c.tip();
			c1 = 0xFF000000 | c.col();
		} else if (hover >= 20 && hover < 20 + EMOTES.length) {
			Cmd c = EMOTES[hover - 20];
			l1 = c.glyph() + " " + c.label(); l2 = c.tip(); c1 = 0xFF000000 | c.col();
		} else if (hover >= 40 && hover <= 42) {
			int m = hover - 40;
			l1 = "Battle Mode: " + MODE_NAMES[m];
			l2 = m == 0 ? "Attack nearby hostiles automatically" : m == 1 ? "Fight what you hit or what hurts you" : "Never attack — stay peaceful";
			c1 = 0xFF000000 | MODE_COLS[m];
		} else if (hover == 43) {
			l1 = "Send All Home";
			l2 = "Dismiss every follower you currently have out";
			c1 = 0xFFD0A0FF;
		} else if (hover == 30 || hover == 31) {
			l1 = hover == 30 ? "◀ Previous page" : "Next page ▶";
			l2 = "Page " + (page + 1) + " of " + pc + " (or scroll mouse wheel)";
			c1 = 0xFF000000 | PURPLE;
		} else if (hover >= 100 && hover - 100 < active.size()) {
			P ap = active.get(hover - 100);
			l1 = "Send " + ap.name + " home";
			l2 = "Active follower · Click: send home · Right-click: menu";
			c1 = 0xFF000000 | ap.col;
		} else if (hover >= 10 && hover - 10 < n) {
			P p = partners.get(start + hover - 10);
			if (dragging && dragIdx >= 0 && dragIdx < partners.size()) {
				P dp = partners.get(dragIdx);
				l1 = dragIdx == start + hover - 10 ? "Drag onto another slot to swap" : "Swap " + dp.name + " ↔ " + p.name;
				l2 = "Release to reorder your favourites";
				c1 = 0xFF60FFFF;
			} else {
				l1 = (p.out ? "Send " + p.name + " home" : "Call " + p.name);
				l2 = p.dim ? p.tip : "Drag: reorder · Right-click: menu";
				c1 = 0xFF000000 | p.col;
			}
		} else {
			l1 = "Partner Wheel";
			l2 = !loaded ? "…" : noWheel ? "No Partner Wheel with you - orders only"
				: partners.isEmpty() ? "No partners on your wheel yet"
				: Favourites.list().isEmpty() ? "★ favourites on the Partners page (tap the key)"
				: emo() ? null
				: pc > 1 ? "Scroll / ◀▶: page " + (page + 1) + "/" + pc + " · Hold Shift: emotes"
				: "Hold Shift: emotes";
			c1 = 0xFF000000 | PURPLE;
		}
		int by = cy + R_OUT + 34;
		if (pc > 1) {
			Pixel.button(g, cx - 74, by - 3, 14, 14, PURPLE, hover == 30, false);
			g.centeredText(f, Component.literal("◀"), cx - 67, by, 0xFFFFFFFF);
			Pixel.button(g, cx + 60, by - 3, 14, 14, PURPLE, hover == 31, false);
			g.centeredText(f, Component.literal("▶"), cx + 67, by, 0xFFFFFFFF);
		}
		g.centeredText(f, Component.literal(l1), cx, by, c1);
		if (l2 != null) for (var line : f.split(Component.literal(l2), 260)) { by += 10; g.centeredText(f, line, cx, by, 0xFFD8D0E0); }
		// (3.5e: bottom battle mode buttons - Aggressive / Neutral / Passive; 3.5i: Send All Home directly below Neutral)
		int my0 = Math.min(height - 38, cy + R_OUT + 58);
		int bw = 64, gap = 6, startX = cx - (bw * 3 + gap * 2) / 2;
		int curMode = CrewHud.crew.isEmpty() ? -1 : CrewHud.crew.get(0).mode();
		boolean allSame = !CrewHud.crew.isEmpty() && CrewHud.crew.stream().allMatch(x -> x.mode() == curMode);
		for (int i = 0; i < 3; i++) {
			int bx = startX + i * (bw + gap);
			boolean hov = hover == 40 + i;
			boolean active = allSame && curMode == i;
			if (active) Pixel.rect(g, bx - 1, my0 - 1, bx + bw + 1, my0 + 17, 0xFFFFE080);
			Pixel.button(g, bx, my0, bw, 16, MODE_COLS[i], hov, false);
			g.centeredText(f, Component.literal(MODE_NAMES[i]), bx + bw / 2, my0 + 4, 0xFFFFFFFF);
		}
		int my1 = my0 + 20, hw = 92;
		boolean anyOut = !CrewHud.crew.isEmpty() || partners.stream().anyMatch(P::out);
		Pixel.button(g, cx - hw / 2, my1, hw, 16, 0x9E64C8, hover == 43, !anyOut);
		g.centeredText(f, Component.literal("Send All Home"), cx, my1 + 4, anyOut ? 0xFFFFFFFF : 0xFFA0A0A0);
		// (the HUD's line for each, in the middle box: how many are out, plus page count if >1 page)
		if (pc > 1) {
			g.centeredText(f, Component.literal((page + 1) + "/" + pc), cx, cy - 10, 0xFFFFE080);
			g.centeredText(f, Component.literal(CrewHud.crew.size() + " near"), cx, cy + 2, 0xFFA898C0);
		} else {
			g.centeredText(f, Component.literal(String.valueOf(CrewHud.crew.size())), cx, cy - 8, 0xFFFFFFFF);
			g.centeredText(f, Component.literal("near"), cx, cy + 2, 0xFFA898C0);
		}
	}

	// ================================================================ doing it
	private void act(int h, boolean right) {
		if (picked) return;
		if (h >= 0 && h < 4) {
			picked = true;
			Cmd c = CMDS[h];
			CompoundTag t = new CompoundTag(); t.putString("op", "cmd"); t.putString("c", c.id());
			if (c.id().equals("attack")) t.putInt("id", target);
			send(t);
		} else if (h >= 20 && h < 20 + EMOTES.length) {      // (3.4a/3.5o: an emote)
			picked = true;
			CompoundTag t = new CompoundTag(); t.putString("op", "emote"); t.putString("e", EMOTES[h - 20].id());
			send(t);
		} else if (h >= 40 && h <= 42) {
			CompoundTag t = new CompoundTag(); t.putString("op", "cmd"); t.putString("c", "mode"); t.putInt("m", h - 40);
			send(t);
			kept = true;
			minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
			return;
		} else if (h == 43) {
			CompoundTag t = new CompoundTag(); t.putString("op", "cmd"); t.putString("c", "home_all");
			send(t);
			kept = true; again = System.currentTimeMillis();
			minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
			CompoundTag q = new CompoundTag(); q.putString("op", "pw_list"); send(q);
			return;
		} else if (h == 30) { flip(-1); return; }
		else if (h == 31) { flip(1); return; }
		else if (h >= 100 && h - 100 < active.size()) {
			P p = active.get(h - 100);
			String cmd = right ? p.menu : p.lead;
			if (cmd == null) return;
			CompoundTag t = new CompoundTag(); t.putString("op", "pw_do"); t.putString("cmd", cmd.startsWith("/") ? cmd.substring(1) : cmd);
			send(t);
			if (!right) {
				kept = true; again = System.currentTimeMillis();
				minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
				CompoundTag q = new CompoundTag(); q.putString("op", "pw_list"); send(q);
				return;
			}
			picked = true; via = this; gone = 0;
		} else if (h >= 10 && h - 10 < pageSize()) {
			P p = partners.get(pageStart() + h - 10);
			String cmd = right ? p.menu : p.lead;
			if (cmd == null) return;
			CompoundTag t = new CompoundTag(); t.putString("op", "pw_do"); t.putString("cmd", cmd.startsWith("/") ? cmd.substring(1) : cmd);
			send(t);
			if (!right) {
				// (3.4u, the owner: "the partner wheel menu quickly flashes away when you summon or send home a partner. it
				// should remain entirely" - a call or a send-home leaves the wheel up, its ring asked for again as they go or
				// come; Esc, a click outside or the key again shuts it)
				kept = true; again = System.currentTimeMillis();
				minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
				CompoundTag q = new CompoundTag(); q.putString("op", "pw_list"); send(q);
				return;
			}
			picked = true; via = this; gone = 0;
		} else return;
		minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
		onClose();
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		if (pageCount() > 1 && sy != 0) { flip(sy < 0 ? 1 : -1); return true; }
		return super.mouseScrolled(mx, my, sx, sy);
	}

	@Override
	public void onClose() {
		closedAt = System.currentTimeMillis();
		while (key.consumeClick()) {}
		super.onClose();
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		if (key.matches(e)) {
			if (kept && sawRelease) onClose();
			return true;
		}
		if (pageCount() > 1) {
			if (e.key() == InputConstants.KEY_LEFT || e.key() == InputConstants.KEY_A) { flip(-1); return true; }
			if (e.key() == InputConstants.KEY_RIGHT || e.key() == InputConstants.KEY_D) { flip(1); return true; }
		}
		return super.keyPressed(e);
	}

	@Override
	public void tick() {
		super.tick();
		// (the ring once more a moment after a pick: an arrival or a goodbye can take the pack a beat to settle)
		if (again > 0 && System.currentTimeMillis() - again > 600) {
			again = 0;
			CompoundTag q = new CompoundTag(); q.putString("op", "pw_list"); send(q);
		}
	}

	static void send(CompoundTag t) { if (ClientPlayNetworking.canSend(BmPayload.ToServer.TYPE)) ClientPlayNetworking.send(new BmPayload.ToServer(t)); }

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
		int h = at(e.x(), e.y());
		if (h < 0) { onClose(); return true; }
		boolean right = e.button() == InputConstants.MOUSE_BUTTON_RIGHT;
		if (!right && h >= 10 && h - 10 < pageSize() && !Favourites.list().isEmpty()) {
			dragIdx = pageStart() + (h - 10);
			dragStartX = e.x(); dragStartY = e.y();
			dragging = false;
			return true;
		}
		act(h, right);
		return true;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
		if (dragIdx >= 0 && !dragging && Math.hypot(e.x() - dragStartX, e.y() - dragStartY) > 6.0) {
			dragging = true;
			kept = true;
		}
		return dragging || super.mouseDragged(e, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent e) {
		if (dragIdx >= 0 && e.button() == InputConstants.MOUSE_BUTTON_LEFT) {
			int from = dragIdx;
			boolean wasDrag = dragging;
			dragIdx = -1; dragging = false;
			int h = at(e.x(), e.y());
			if (wasDrag) {
				if (h >= 10 && h - 10 < pageSize()) {
					int to = pageStart() + (h - 10);
					if (from != to && from < partners.size() && to < partners.size()) {
						P a = partners.get(from), b = partners.get(to);
						partners.set(from, b); partners.set(to, a);
						Favourites.swap(a.name, b.name);
						minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
					}
				}
				return true;
			}
			if (h >= 10 && h - 10 < pageSize()) act(h, false);
			return true;
		}
		return super.mouseReleased(e);
	}

	@Override
	public boolean keyReleased(KeyEvent e) {
		if (key.matches(e)) {
			sawRelease = true;                        // (3.5e: wheel stays open on release; next fresh press of V closes it)
			return true;
		}
		return super.keyReleased(e);
	}

	// ================================================================ favourites (config/bmcompanion_favourites.txt, one name a line)
	public static final class Favourites {
		public static final int MAX = Integer.MAX_VALUE;     // (6.1, the owner: "I can only have 65 favorites. Please remove the limit")
		private static List<String> list;
		private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("bmcompanion_favourites.txt"); }
		public static List<String> list() {
			if (list == null) {
				list = new ArrayList<>();
				try { if (Files.exists(file())) for (String l : Files.readAllLines(file())) if (!l.isBlank()) list.add(l.trim()); } catch (Exception ignored) {}
			}
			return list;
		}
		public static boolean has(String name) { return list().contains(name); }
		/** on or off; the wheel has as many pages as it takes */
		public static boolean toggle(String name) {
			List<String> l = list();
			if (l.remove(name)) { save(); return true; }
			if (l.size() >= MAX) return false;
			l.add(name); save(); return true;
		}
		public static void swap(String a, String b) {
			List<String> l = list();
			int ia = l.indexOf(a), ib = l.indexOf(b);
			if (ia >= 0 && ib >= 0 && ia != ib) {
				l.set(ia, b); l.set(ib, a);
				save();
			}
		}
		private static void save() { try { Files.createDirectories(file().getParent()); Files.write(file(), list()); } catch (Exception ignored) {} }
	}
}
