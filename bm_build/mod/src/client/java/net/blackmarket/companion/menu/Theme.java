package net.blackmarket.companion.menu;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.List;

/**
 * A menu's look. Most menus are a window in a pale tint of their own colour (a follower's menu in theirs). Three places get
 * their own: the Rat Pack (a leather pack, stitched round, purple-banded), the banks (green baize and a gold rule, a counting
 * table) and the heist (a blueprint: navy, a faint grid). Which one is read from the title, else from the codes its buttons
 * send (BUTTON_CODES.md: the Rat Pack's blocks, the bank's, the vault's).
 */
abstract class Theme {
	int well = 0x17141F;          // (the dark well words and slots sit in)
	int quiet = 0x8C88A8;         // (page turns and Close)
	String icon;                  // (an item shown in the header)

	abstract void body(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int accent);

	int button(int accent) { return accent; }

	void headerDeco(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int accent) {}

	final void panel(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int accent) { body(g, x0, y0, x1, y1, accent); }

	// ---------------------------------------------------------------- which
	static Theme of(String title, List<BmDialogScreen.Btn> btns) {
		String t = title.toUpperCase();
		if (t.contains("RAT PACK")) return new RatPack();
		if (t.contains("BANK") || t.contains("COMMUNITY POTS")) return new Bank();
		int rp = 0, bank = 0, heist = 0;
		for (BmDialogScreen.Btn b : btns) {
			int c = b.code;
			if (c < 0) continue;
			if ((c >= 8660 && c <= 8999) || (c >= 9160 && c <= 9249) || (c >= 9704 && c <= 9799) || (c >= 5640 && c <= 5659)) rp++;
			else if ((c >= 4000 && c <= 4099) || (c >= 3300 && c <= 3349)) bank++;
			else if ((c >= 7601 && c <= 7613) || (c >= 7720 && c <= 7732) || (c >= 7800 && c <= 8099) || (c >= 8280 && c <= 8336) || (c >= 8501 && c <= 8507)) heist++;
		}
		int n = Math.max(rp, Math.max(bank, heist));
		if (n == 0) return new Plain();
		if (n == rp) return new RatPack();
		if (n == bank) return new Bank();
		return new Heist();
	}

	// ---------------------------------------------------------------- the looks
	static final class Plain extends Theme {
		void body(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int a) {
			int body = Pixel.lift(a, 0.78);
			Pixel.window(g, x0, y0, x1, y1, body, 0xFFFFFF, Pixel.mul(body, 0.62));
		}
	}

	/** a leather pack: brown, a stitched seam all round, its band the Rat Pack's purple */
	static final class RatPack extends Theme {
		RatPack() { well = 0x24170E; quiet = 0x8A6A50; icon = "The Rat Pack"; }
		int button(int a) { return 0x8B6CC8; }
		void body(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int a) {
			int leather = 0x7A5534;
			Pixel.window(g, x0, y0, x1, y1, leather, 0x9C7048, 0x4E3420);
			// (grain: a scatter of darker flecks, the same every frame)
			for (int y = y0 + 4; y < y1 - 4; y += 3)
				for (int x = x0 + 4 + ((y * 7) % 5); x < x1 - 4; x += 9)
					if (((x * 31 + y * 17) & 7) == 0) Pixel.rect(g, x, y, x + 1, y + 1, 0xFF6A4A2C);
			// (the seam: a dashed line 4 in from the edge)
			int s = 0xFFD9B98A;
			for (int x = x0 + 6; x < x1 - 6; x += 4) { Pixel.rect(g, x, y1 - 5, x + 2, y1 - 4, s); }
			for (int y = y0 + 6; y < y1 - 6; y += 4) { Pixel.rect(g, x0 + 4, y, x0 + 5, y + 2, s); Pixel.rect(g, x1 - 5, y, x1 - 4, y + 2, s); }
		}
		void headerDeco(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int a) {
			// (two buckles on the band)
			for (int bx : new int[] {x1 - 40, x1 - 26}) {
				Pixel.rect(g, bx, y1 - 9, bx + 8, y1 + 3, 0xFF000000);
				Pixel.rect(g, bx + 1, y1 - 8, bx + 7, y1 + 2, 0xFFE0C060);
				Pixel.rect(g, bx + 3, y1 - 6, bx + 5, y1, 0xFF6A4A2C);
			}
		}
	}

	/** a counting table: green baize, a gold rule inside the rim */
	static final class Bank extends Theme {
		Bank() { well = 0x10241A; quiet = 0x6E8A78; icon = "Gutter Coin"; }
		int button(int a) { return 0x3E7A52; }
		void body(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int a) {
			int felt = 0x23452F;
			Pixel.window(g, x0, y0, x1, y1, felt, 0x2F5C3F, 0x152A1C);
			// (3.2n: the felt's weave as faint bands - it was a dot every 4 pixels, ~11,000 rects a frame: the owner's FPS drop)
			for (int y = y0 + 6; y < y1 - 6; y += 4) Pixel.rect(g, x0 + 4, y, x1 - 4, y + 1, 0xFF264B33);
			int gold = 0xFFFFCF40, dk = 0xFF9A7418;
			Pixel.rect(g, x0 + 4, y1 - 6, x1 - 4, y1 - 5, gold); Pixel.rect(g, x0 + 4, y1 - 5, x1 - 4, y1 - 4, dk);
			Pixel.rect(g, x0 + 4, y0 + 4, x0 + 5, y1 - 4, gold); Pixel.rect(g, x1 - 5, y0 + 4, x1 - 4, y1 - 4, dk);
		}
		void headerDeco(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int a) {
			// (a stack of three coins at the band's end)
			for (int i = 0; i < 3; i++) {
				int cy = y1 - 8 - i * 3, cx = x1 - 30;
				Pixel.rect(g, cx, cy, cx + 14, cy + 4, 0xFF000000);
				Pixel.rect(g, cx + 1, cy + 1, cx + 13, cy + 3, 0xFFFFCF40);
				Pixel.rect(g, cx + 1, cy + 2, cx + 13, cy + 3, 0xFFC08A20);
			}
		}
	}

	/** a blueprint: navy, a faint grid, pale rims */
	static final class Heist extends Theme {
		Heist() { well = 0x0E1626; quiet = 0x5E7298; icon = "Fixer's Ledger"; }
		int button(int a) { return 0x3F5F94; }
		void body(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int a) {
			int navy = 0x1B2B48;
			Pixel.window(g, x0, y0, x1, y1, navy, 0x2E4A78, 0x0F1830);
			for (int x = x0 + 8; x < x1 - 3; x += 8) Pixel.rect(g, x, y0 + 3, x + 1, y1 - 3, 0xFF233A60);
			for (int y = y0 + 8; y < y1 - 3; y += 8) Pixel.rect(g, x0 + 3, y, x1 - 3, y + 1, 0xFF233A60);
			// (corner ticks, as a draughtsman marks a sheet)
			int t = 0xFF8FB4E8;
			Pixel.rect(g, x0 + 4, y1 - 5, x0 + 12, y1 - 4, t); Pixel.rect(g, x0 + 4, y1 - 12, x0 + 5, y1 - 4, t);
			Pixel.rect(g, x1 - 12, y1 - 5, x1 - 4, y1 - 4, t); Pixel.rect(g, x1 - 5, y1 - 12, x1 - 4, y1 - 4, t);
		}
	}
}
