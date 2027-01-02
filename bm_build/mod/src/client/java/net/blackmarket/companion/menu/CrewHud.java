package net.blackmarket.companion.menu;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * 3.2r: THE CREW HUD - your followers near you, at the left of the screen, one line each (the server's feed: body/Crew):
 *   their head, a health bar in their colour, what they're doing (▶ following, ⏸ sitting, ■ holding, ⚔ fighting - red when
 *   it's your order), your battle mode for them (A / N / P), their signature move (✦ gold when it's ready, else its seconds),
 *   and a charge bar under it where they have one (Emma's wraithfire). Over it, your order's and rally's time left.
 * Hidden with the HUD (F1), with none out, or with its key (Controls › Black Market › Crew HUD) - remembered.
 */
public final class CrewHud {
	private CrewHud() {}

	record F(String key, String name, int col, float hp, float max, int st, int mode, int sp, boolean sg, int ch, boolean ord, BmMenus.Who face, int id,
		int blv, int bmax, float bpr, int bpts, int bnxt, int hon, boolean sh) {}

	static List<F> crew = List.of();
	static int focus = -1, rally = -1;
	static long at;

	public static void update(CompoundTag t) {
		List<F> out = new ArrayList<>();
		for (Tag x : t.getListOrEmpty("f")) {
			if (!(x instanceof CompoundTag c)) continue;
			String key = c.getStringOr("key", "");
			int col = c.getIntOr("col", 0xFFFFFF);
			out.add(new F(key, c.getStringOr("name", "?"), col, c.getFloatOr("hp", 0), Math.max(1, c.getFloatOr("max", 1)),
				c.getIntOr("st", 0), c.getIntOr("mode", 0), c.contains("sp") ? c.getIntOr("sp", 0) : -1, c.getBooleanOr("sg", false),
				c.contains("ch") ? c.getIntOr("ch", 0) : -1, c.getBooleanOr("ord", false), new BmMenus.Who(key, col), c.getIntOr("id", -1),
				c.contains("blv") ? c.getIntOr("blv", 0) : -1, c.getIntOr("bmax", 6), c.getFloatOr("bpr", 0f), c.getIntOr("bpts", 0), c.getIntOr("bnxt", 30), c.getIntOr("hon", 0), c.getBooleanOr("sh", false)));
		}
		crew = out;
		focus = t.contains("foc") ? t.getIntOr("foc", 0) : -1;
		rally = t.contains("rally") ? t.getIntOr("rally", 0) : -1;
		at = System.currentTimeMillis();
	}

	/** (3.2r) the nearest out follower with this name - for their own menu's side panel; null when none is near */
	static F of(String key, String name) {
		if (System.currentTimeMillis() - at > 3000) return null;
		for (F c : crew) if (c.key.equals(key)) return c;
		for (F c : crew) if (c.name.equalsIgnoreCase(name)) return c;
		return null;
	}

	public static void clear() { crew = List.of(); focus = rally = -1; }

	// ---------------------------------------------------------------- settings (config/bmcompanion.properties)
	// crewhud=on|off; crewhud.x / crewhud.y: where it sits, each 0..1 across the room the screen leaves it (0 left/top,
	// 1 right/bottom - so a HUD at the bottom grows upwards, one on the right stays on screen); moved in CrewHudEditor
	/** 7.1: a name too long for its place is said shorter ("The Hollow Statue": "Hollow Statue"), not cut off in the middle of a word */
	private static String fits(net.minecraft.client.gui.Font f, String n, int w) {
		if (f.width(n) <= w) return n; if (n.startsWith("The ")) n = n.substring(4); if (f.width(n) <= w) return n; if (n.startsWith("Gem of ")) return f.plainSubstrByWidth(n.substring(7), w);
		int i = n.lastIndexOf(' '); if (i > 0 && f.width(n.substring(0, i)) <= w) { String a = n.substring(i + 1), b = n.substring(0, i); return f.width(a) <= w && (b.length() < 5 || b.startsWith("King") || b.startsWith("Pale") || b.startsWith("Golden") || b.startsWith("Hollow")) ? a : b; } return f.plainSubstrByWidth(n, w);
	}
	private static Path cfg() { return FabricLoader.getInstance().getConfigDir().resolve("bmcompanion.properties"); }
	static final float DEF_X = 0f, DEF_Y = 0.45f;
	private static Boolean shown;
	static float fx = DEF_X, fy = DEF_Y;

	private static Properties load() {
		Properties p = new Properties();
		try { if (Files.exists(cfg())) try (Reader r = Files.newBufferedReader(cfg())) { p.load(r); } } catch (Exception ignored) {}
		return p;
	}

	private static void read() {
		if (shown != null) return;
		Properties p = load();
		shown = !"off".equalsIgnoreCase(p.getProperty("crewhud", "on").trim());
		try { fx = clamp(Float.parseFloat(p.getProperty("crewhud.x", "" + DEF_X))); } catch (Exception e) { fx = DEF_X; }
		try { fy = clamp(Float.parseFloat(p.getProperty("crewhud.y", "" + DEF_Y))); } catch (Exception e) { fy = DEF_Y; }
	}

	static float clamp(float v) { return Float.isNaN(v) ? 0 : Math.max(0, Math.min(1, v)); }

	static void save() {
		try {
			Properties p = load();
			p.setProperty("crewhud", shown() ? "on" : "off");
			p.setProperty("crewhud.x", String.valueOf(fx)); p.setProperty("crewhud.y", String.valueOf(fy));
			Files.createDirectories(cfg().getParent());
			try (Writer w = Files.newBufferedWriter(cfg())) { p.store(w, "Black Market companion"); }
		} catch (Exception ignored) {}
	}

	public static boolean shown() { read(); return shown; }

	public static void toggle() {
		read(); shown = !shown; save();
	}

	static void set(boolean on, float x, float y) { read(); shown = on; fx = clamp(x); fy = clamp(y); save(); }

	static final String[] STATE = {"▶", "⏸", "■", "⚔"};
	static final int[] STATE_COL = {0xFF9AD8FF, 0xFFB0B0B0, 0xFFFFD060, 0xFFFF8A6A};
	static final String[] MODE = {"A", "N", "P"};
	static final int[] MODE_COL = {0xFFFF6A5A, 0xFFE8D06A, 0xFF8AD08A};

	// ---------------------------------------------------------------- drawing
	public static void draw(GuiGraphicsExtractor g) {
		DeltaTracker dt = g.deltaTracker();   // (26.4: a HUD element gets only the graphics)
		Minecraft mc = Minecraft.getInstance();
		if (!shown() || mc.player == null || crew.isEmpty() || System.currentTimeMillis() - at > 3000) return;
		if (mc.gui.screen() instanceof PartnerWheel || mc.gui.screen() instanceof CrewHudEditor) return;   // (the wheel shows the same; the editor its own)
		int[] wh = size(crew, focus, rally);
		int[] xy = place(g.guiWidth(), g.guiHeight(), wh[0], wh[1]);
		render(g, crew, focus, rally, xy[0], xy[1]);
	}

	static final int ROW_H = 29, W = 130, MARGIN = 4;

	static List<String> heads(int focus, int rally) {
		List<String> heads = new ArrayList<>();
		if (focus >= 0) heads.add("⚔ Order " + focus + "s");
		if (rally >= 0) heads.add("✦ Rally " + rally + "s");
		return heads;
	}

	/** its width and height, as drawn */
	static int[] size(List<F> list, int focus, int rally) {
		int rows = Math.min(8, list.size());
		int h = rows * ROW_H + 2 + (heads(focus, rally).isEmpty() ? 0 : 13) + (list.size() > rows ? 12 : 0);
		return new int[]{W, h};
	}

	/** where it goes on a screen this size (its top-left) */
	static int[] place(int sw, int sh, int w, int h) {
		read();
		return new int[]{MARGIN + Math.round(fx * Math.max(0, sw - w - 2 * MARGIN)), MARGIN + Math.round(fy * Math.max(0, sh - h - 2 * MARGIN))};
	}

	static void render(GuiGraphicsExtractor g, List<F> list, int focus, int rally, int x, int y) {
		Minecraft mc = Minecraft.getInstance();
		Font f = mc.font;
		int rows = Math.min(8, list.size());
		int rowH = ROW_H, w = W;
		// (your order, your rally)
		List<String> heads = heads(focus, rally);
		if (!heads.isEmpty()) {
			String s = String.join("   ", heads);
			Pixel.rect(g, x, y, x + f.width(s) + 8, y + 11, 0x90000000);
			g.text(f, Component.literal(s), x + 4, y + 2, 0xFFFFE08A, true);
			y += 13;
		}
		Pixel.rect(g, x, y, x + w, y + rows * rowH + 2, 0x78000000);
		long nowMs = System.currentTimeMillis();
		for (int i = 0; i < rows; i++) {
			F c = list.get(i);
			int ry = y + 1 + i * rowH;
			int rar = net.blackmarket.companion.Rarity.of(c.key);
			// (subtle row separator)
			if (i > 0 && rar == net.blackmarket.companion.Rarity.NORMAL) Pixel.rect(g, x + 2, ry - 1, x + w - 2, ry, 0x26FFFFFF);
			// (8.3a: distinct Legendary Solar-Amber & Mythical Animated Iridescent row borders — separate from Kindred bond gold!)
			if (rar != net.blackmarket.companion.Rarity.NORMAL) {
				drawRarityRow(g, x, ry, x + w, ry + rowH - 1, rar, nowMs, i * 0.27f);
			}
			// (head — 22x22 framed portrait centered vertically in the 29px row)
			int hb = c.ord ? 0xFFFF5A3A : c.st == 3 ? 0xFFB0503A
				: rar == net.blackmarket.companion.Rarity.MYTHICAL ? net.blackmarket.companion.Rarity.iridescent(nowMs, 0.35f + i * 0.19f)
				: rar == net.blackmarket.companion.Rarity.LEGENDARY ? net.blackmarket.companion.Rarity.legendaryAmber(nowMs, 0.35f + i * 0.19f)
				: 0xFF000000;
			Pixel.rect(g, x + 2, ry + 3, x + 24, ry + 25, hb);
			Pixel.rect(g, x + 3, ry + 4, x + 23, ry + 24, 0xFF3A2A1E);
			var pose = g.pose(); pose.pushMatrix(); pose.translate(x + 3, ry + 4); pose.scale(20 / 32f, 20 / 32f);
			g.blit(GuiPipeline.TEXTURED, c.face.head(), 0, 0, 0, 0, 32, 32, 32, 32);
			pose.popMatrix();
			// (8.3k: Sparkly animated diamond-star shimmer frame when Shiny costume is unlocked!)
			if (c.sh) {
				drawShinyFrame(g, x + 2, ry + 3, x + 24, ry + 25, nowMs, i * 0.37f);
			}
			// (name, state, mode, special)
			int tx = x + 27;
			int nameW = w - 29 - 30;
			g.text(f, Component.literal(fits(f, c.name, nameW)), tx, ry + 2, 0xFF000000 | c.col, true);
			int ix = x + w - 30;
			g.text(f, Component.literal(STATE[Math.max(0, Math.min(3, c.st))]), ix, ry + 2, c.ord ? 0xFFFF5A3A : STATE_COL[Math.max(0, Math.min(3, c.st))], true);
			g.text(f, Component.literal(MODE[Math.max(0, Math.min(2, c.mode))]), ix + 10, ry + 2, MODE_COL[Math.max(0, Math.min(2, c.mode))], true);
			if (c.sp >= 0) {
				if (c.sg) g.text(f, Component.literal("✦"), ix + 19, ry + 2, 0xFFFFFFFF, true);
				else if (c.sp == 0) g.text(f, Component.literal("✦"), ix + 19, ry + 2, 0xFFFFD040, true);
				else g.text(f, Component.literal("✧"), ix + 19, ry + 2, 0xFF707070, true);
			}
			// (health bar)
			int bx = tx, bw = w - 27 - 4, by = ry + 12;
			float k = Math.max(0, Math.min(1, c.hp / c.max));
			Pixel.rect(g, bx, by, bx + bw, by + 4, 0xFF1A1A1A);
			int hc = k < 0.3f ? 0xFFE04030 : 0xFF000000 | Pixel.mul(c.col, 0.95);
			Pixel.rect(g, bx, by, bx + Math.round(bw * k), by + 4, hc);
			Pixel.rect(g, bx, by, bx + Math.round(bw * k), by + 1, 0xFF000000 | Pixel.lift(c.col, 0.4));
			// (charge bar, if present — e.g. Emma's Ethereal/Wraithfire meter)
			if (c.ch >= 0) {
				Pixel.rect(g, bx, by + 5, bx + bw, by + 7, 0xFF101018);
				Pixel.rect(g, bx, by + 5, bx + bw * Math.min(100, c.ch) / 100, by + 7, c.ch >= 100 ? 0xFFFFFFFF : 0xFF5AE0FF);
			}
			// (bond EXP bar + numerical level under health/charge)
			if (c.blv >= 0) {
				int ey = (c.ch >= 0) ? (ry + 21) : (ry + 19);
				boolean maxed = c.blv >= c.bmax;
				// (3.5v, the owner: "ensure player's know the level bar ... is for bond levels, since they may get confused and think it
				//  references attack strength": it says Bond, in a heart's pink; Queen Ava's honours, which ARE strength, a gold star;
				//  8.3a: Legendary gets solar ★III, Mythical gets animated iridescent ✦III)
				String hGlyph = rar == net.blackmarket.companion.Rarity.LEGENDARY ? "\u2605" : "\u2726";
				int shownTier = rar != net.blackmarket.companion.Rarity.NORMAL ? net.blackmarket.companion.Rarity.innateTier(c.key) : c.hon;
				String hon = shownTier > 0 ? hGlyph + net.blackmarket.companion.Rarity.tierRoman(shownTier) + " " : "", lvTxt = hon + "Bond " + c.blv;
				int lvW = Math.round(f.width(lvTxt) * 0.75f);
				int expW = Math.max(24, bw - lvW - 4);
				// Minecraft-style segmented EXP bar
				Pixel.rect(g, bx, ey, bx + expW, ey + 5, 0xFF0C140C);
				Pixel.rect(g, bx + 1, ey + 1, bx + expW - 1, ey + 4, 0xFF1E2D1E);
				int innerW = expW - 2;
				int fillW = Math.round(innerW * Math.max(0f, Math.min(1f, c.bpr)));
				int fillCol = maxed ? 0xFFFFCA38 : 0xFFFF6FA8;
				int hiCol = maxed ? 0xFFFFF090 : 0xFFFFB0D0;
				if (fillW > 0) {
					Pixel.rect(g, bx + 1, ey + 1, bx + 1 + fillW, ey + 4, fillCol);
					Pixel.rect(g, bx + 1, ey + 1, bx + 1 + fillW, ey + 2, hiCol);
				}
				// Subtle segment ticks (every 20%)
				for (int s = 1; s < 5; s++) {
					int sx = bx + 1 + (innerW * s) / 5;
					Pixel.rect(g, sx, ey + 1, sx + 1, ey + 4, 0x55000000);
				}
				// Crisp numerical Bond Level readout beside the bar
				int lvCol = maxed ? 0xFFFFE066 : 0xFFFF9CC8;
				int honCol = rar == net.blackmarket.companion.Rarity.MYTHICAL ? net.blackmarket.companion.Rarity.iridescent(nowMs, 0.1f + i * 0.2f)
					: rar == net.blackmarket.companion.Rarity.LEGENDARY ? net.blackmarket.companion.Rarity.legendaryAmber(nowMs, 0.1f + i * 0.2f)
					: 0xFFFFD040;
				pose.pushMatrix();
				pose.translate(bx + bw - lvW, ey);
				pose.scale(0.75f, 0.75f);
				if (!hon.isEmpty()) g.text(f, Component.literal(hon), 0, 0, honCol, true);
				g.text(f, Component.literal(lvTxt.substring(hon.length())), f.width(hon), 0, lvCol, true);
				pose.popMatrix();
			}
		}
		if (list.size() > rows) g.text(f, Component.literal("+" + (list.size() - rows) + " more"), x + 4, y + rows * rowH + 4, 0xFFB0B0B0, true);
	}

	/** 8.3a: Distinct animated Legendary (Celestial Solar-Amber) & Mythical (Iridescent Rainbow-Opal) HUD row frames. */
	private static void drawRarityRow(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int rar, long now, float phase) {
		boolean myth = rar == net.blackmarket.companion.Rarity.MYTHICAL;
		Pixel.rect(g, x0 + 1, y0 + 1, x1 - 1, y1 - 1, myth ? 0x26201238 : 0x24301D05);
		int segs = 10;
		int w = x1 - x0;
		for (int s = 0; s < segs; s++) {
			int sx0 = x0 + (w * s) / segs;
			int sx1 = x0 + (w * (s + 1)) / segs;
			float pTop = phase + s * 0.085f;
			float pBot = phase + 0.50f + (segs - 1 - s) * 0.085f;
			int cTop = myth ? net.blackmarket.companion.Rarity.iridescent(now, pTop) : net.blackmarket.companion.Rarity.legendaryAmber(now, pTop);
			int cBot = myth ? net.blackmarket.companion.Rarity.iridescent(now, pBot) : net.blackmarket.companion.Rarity.legendaryAmber(now, pBot);
			Pixel.rect(g, sx0, y0, sx1, y0 + 1, cTop);
			Pixel.rect(g, sx0, y1 - 1, sx1, y1, cBot);
		}
		int cLeft  = myth ? net.blackmarket.companion.Rarity.iridescent(now, phase + 0.78f) : net.blackmarket.companion.Rarity.legendaryAmber(now, phase + 0.78f);
		int cRight = myth ? net.blackmarket.companion.Rarity.iridescent(now, phase + 0.28f) : net.blackmarket.companion.Rarity.legendaryAmber(now, phase + 0.28f);
		Pixel.rect(g, x0, y0, x0 + 1, y1, cLeft);
		Pixel.rect(g, x1 - 1, y0, x1, y1, cRight);
		int pip = myth ? 0xFFF4ECFF : 0xFFFFF4B8;
		Pixel.rect(g, x0, y0, x0 + 2, y0 + 2, pip);
		Pixel.rect(g, x1 - 2, y0, x1, y0 + 2, pip);
		Pixel.rect(g, x0, y1 - 2, x0 + 2, y1, pip);
		Pixel.rect(g, x1 - 2, y1 - 2, x1, y1, pip);
	}

	/** 8.3k: Sparkly shimmering white/gold diamond border + dancing glints on a Shiny follower's HUD portrait frame. */
	private static void drawShinyFrame(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, long now, float phase) {
		double t = now * 0.004 + phase * 6.28;
		int pulse = 0xFF000000 | (235 + (int) (20 * Math.sin(t))) << 16 | (220 + (int) (35 * Math.sin(t + 0.8))) << 8 | (150 + (int) (105 * Math.sin(t + 1.6)));
		// Subtle shimmering outer sparkle rim
		Pixel.rect(g, x0, y0, x1, y0 + 1, pulse);
		Pixel.rect(g, x0, y1 - 1, x1, y1, pulse);
		Pixel.rect(g, x0, y0, x0 + 1, y1, pulse);
		Pixel.rect(g, x1 - 1, y0, x1, y1, pulse);
		// Orbiting bright white sparkle dots around the frame perimeter
		int perim = 2 * ((x1 - x0 - 2) + (y1 - y0 - 2));
		for (int s = 0; s < 3; s++) {
			int pos = (int) ((now / 70L + s * (perim / 3) + (int) (phase * 20)) % perim);
			int w = x1 - x0 - 2, h = y1 - y0 - 2;
			int sx, sy;
			if (pos < w) { sx = x0 + 1 + pos; sy = y0; }
			else if (pos < w + h) { sx = x1 - 1; sy = y0 + 1 + (pos - w); }
			else if (pos < 2 * w + h) { sx = x1 - 2 - (pos - w - h); sy = y1 - 1; }
			else { sx = x0; sy = y1 - 2 - (pos - 2 * w - h); }
			Pixel.rect(g, sx, sy, sx + 2, sy + 2, 0xFFFFFFFF);
		}
		// Corner star glints
		if (((now / 280L) + (int) (phase * 10)) % 2 == 0) {
			Pixel.rect(g, x1 - 3, y0 + 1, x1 - 1, y0 + 2, 0xFFFFFFFF);
			Pixel.rect(g, x1 - 2, y0, x1 - 1, y0 + 3, 0xFFFFF4B8);
		}
	}
}
