package net.blackmarket.companion.menu;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Blocky drawing, a GUI pixel at a time: Minecraft's bevels (light top-left, dark bottom-right, a black outline). */
final class Pixel {
	private Pixel() {}

	static void rect(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int argb) { if (x1 > x0 && y1 > y0) g.fill(x0, y0, x1, y1, argb); }

	static int mul(int c, double k) {
		int r = (int) Math.max(0, Math.min(255, ((c >> 16) & 255) * k)), gg = (int) Math.max(0, Math.min(255, ((c >> 8) & 255) * k)), b = (int) Math.max(0, Math.min(255, (c & 255) * k));
		return (r << 16) | (gg << 8) | b;
	}

	static int lift(int c, double k) {
		int r = (c >> 16) & 255, gg = (c >> 8) & 255, b = c & 255;
		return ((int) (r + (255 - r) * k) << 16) | ((int) (gg + (255 - gg) * k) << 8) | (int) (b + (255 - b) * k);
	}

	static int grey(int c) { int l = (int) (lum(c) * 255); return (l << 16) | (l << 8) | l; }

	static double lum(int c) { return (0.299 * ((c >> 16) & 255) + 0.587 * ((c >> 8) & 255) + 0.114 * (c & 255)) / 255.0; }

	static int opaque(int c) { return c | 0xFF000000; }

	/** a window: black outline with its corners notched, a light rim top-left and a dark one bottom-right, the body */
	static void window(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int body, int hi, int lo) {
		rect(g, x0 + 1, y0, x1 - 1, y0 + 1, 0xFF000000); rect(g, x0 + 1, y1 - 1, x1 - 1, y1, 0xFF000000);
		rect(g, x0, y0 + 1, x0 + 1, y1 - 1, 0xFF000000); rect(g, x1 - 1, y0 + 1, x1, y1 - 1, 0xFF000000);
		rect(g, x0 + 1, y0 + 1, x1 - 1, y1 - 1, opaque(body));
		rect(g, x0 + 1, y0 + 1, x1 - 2, y0 + 3, opaque(hi)); rect(g, x0 + 1, y0 + 1, x0 + 3, y1 - 2, opaque(hi));
		rect(g, x0 + 3, y1 - 3, x1 - 1, y1 - 1, opaque(lo)); rect(g, x1 - 3, y0 + 3, x1 - 1, y1 - 1, opaque(lo));
	}

	/** a sunken well for words and slots: dark, its rims the other way round (dark top-left, light bottom-right) */
	static void well(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int fill) {
		rect(g, x0, y0, x1, y1, 0xFF000000);
		rect(g, x0 + 1, y0 + 1, x1 - 1, y1 - 1, opaque(fill));
		rect(g, x0 + 1, y0 + 1, x1 - 1, y0 + 2, opaque(mul(fill, 0.55)));
		rect(g, x0 + 1, y0 + 1, x0 + 2, y1 - 1, opaque(mul(fill, 0.55)));
		rect(g, x0 + 2, y1 - 2, x1 - 1, y1 - 1, opaque(lift(fill, 0.18)));
		rect(g, x1 - 2, y0 + 2, x1 - 1, y1 - 1, opaque(lift(fill, 0.18)));
	}

	/** a button: black outline, the colour, a light top and left, a darker band below; hovered, a white outline; unavailable, sunk and grey */
	static void button(GuiGraphicsExtractor g, int x, int y, int w, int h, int col, boolean hover, boolean dim) {
		if (dim) {
			int c = mul(grey(col), 0.55);
			rect(g, x, y, x + w, y + h, 0xFF000000);
			rect(g, x + 1, y + 1, x + w - 1, y + h - 1, opaque(c));
			rect(g, x + 1, y + 1, x + w - 1, y + 2, opaque(mul(c, 0.6)));
			return;
		}
		int c = hover ? lift(col, 0.12) : col;
		if (lum(c) > 0.74) c = mul(c, 0.82);       // (a very light colour darkens a little, so white words still read)
		rect(g, x, y, x + w, y + h, hover ? 0xFFFFFFFF : 0xFF000000);
		rect(g, x + 1, y + 1, x + w - 1, y + h - 1, opaque(c));
		rect(g, x + 1, y + 1, x + w - 1, y + 2, opaque(lift(c, 0.4)));
		rect(g, x + 1, y + 1, x + 2, y + h - 1, opaque(lift(c, 0.25)));
		rect(g, x + 1, y + h - 3, x + w - 1, y + h - 1, opaque(mul(c, 0.66)));
		rect(g, x + w - 2, y + 2, x + w - 1, y + h - 1, opaque(mul(c, 0.78)));
	}

	/** Minecraft's own inventory slot (18 x 18) */
	static void slot(GuiGraphicsExtractor g, int x, int y) {
		rect(g, x, y, x + 18, y + 18, 0xFF8B8B8B);
		rect(g, x, y, x + 17, y + 1, 0xFF373737); rect(g, x, y, x + 1, y + 17, 0xFF373737);
		rect(g, x + 1, y + 17, x + 18, y + 18, 0xFFFFFFFF); rect(g, x + 17, y + 1, x + 18, y + 18, 0xFFFFFFFF);
	}

	/** (3.2j) a screen's note line - its own, or what the server said on the action bar - wrapped to fit, sitting on bottomY */
	static void note(net.minecraft.client.gui.GuiGraphicsExtractor g, net.minecraft.client.gui.Font f, String msg, int cx, int bottomY, int maxW) {
		var lines = f.split(net.minecraft.network.chat.Component.literal(msg), maxW - 8);
		int lw = 0; for (var l : lines) lw = Math.max(lw, f.width(l));
		int bw = lw + 8, bh = lines.size() * 10 + 3, bx = cx - bw / 2, by = bottomY - bh;
		rect(g, bx, by, bx + bw, by + bh, 0xE0101010);
		for (int k = 0; k < lines.size(); k++) g.centeredText(f, lines.get(k), cx, by + 3 + k * 10, 0xFFFFE080);
	}
}
