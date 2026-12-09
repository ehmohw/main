package net.blackmarket.companion.menu;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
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

	record F(String key, String name, int col, float hp, float max, int st, int mode, int sp, boolean sg, int ch, boolean ord, BmMenus.Who face, int id) {}

	static List<F> crew = List.of();
	static int focus = -1, rally = -1;
	static long at;
	private static Boolean shown;

	public static void update(CompoundTag t) {
		List<F> out = new ArrayList<>();
		for (Tag x : t.getListOrEmpty("f")) {
			if (!(x instanceof CompoundTag c)) continue;
			String key = c.getStringOr("key", "");
			int col = c.getIntOr("col", 0xFFFFFF);
			out.add(new F(key, c.getStringOr("name", "?"), col, c.getFloatOr("hp", 0), Math.max(1, c.getFloatOr("max", 1)),
				c.getIntOr("st", 0), c.getIntOr("mode", 0), c.contains("sp") ? c.getIntOr("sp", 0) : -1, c.getBooleanOr("sg", false),
				c.contains("ch") ? c.getIntOr("ch", 0) : -1, c.getBooleanOr("ord", false), new BmMenus.Who(key, col), c.getIntOr("id", -1)));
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

	// ---------------------------------------------------------------- shown or not (config/bmcompanion.properties: crewhud=on|off)
	private static Path cfg() { return FabricLoader.getInstance().getConfigDir().resolve("bmcompanion.properties"); }

	public static boolean shown() {
		if (shown == null) {
			shown = true;
			try {
				Properties p = new Properties();
				if (Files.exists(cfg())) try (Reader r = Files.newBufferedReader(cfg())) { p.load(r); }
				shown = !"off".equalsIgnoreCase(p.getProperty("crewhud", "on").trim());
			} catch (Exception ignored) {}
		}
		return shown;
	}

	public static void toggle() {
		shown = !shown();
		try {
			Properties p = new Properties();
			if (Files.exists(cfg())) try (Reader r = Files.newBufferedReader(cfg())) { p.load(r); }
			p.setProperty("crewhud", shown ? "on" : "off");
			Files.createDirectories(cfg().getParent());
			try (Writer w = Files.newBufferedWriter(cfg())) { p.store(w, "Black Market companion"); }
		} catch (Exception ignored) {}
	}

	static final String[] STATE = {"▶", "⏸", "■", "⚔"};
	static final int[] STATE_COL = {0xFF9AD8FF, 0xFFB0B0B0, 0xFFFFD060, 0xFFFF8A6A};
	static final String[] MODE = {"A", "N", "P"};
	static final int[] MODE_COL = {0xFFFF6A5A, 0xFFE8D06A, 0xFF8AD08A};

	// ---------------------------------------------------------------- drawing
	public static void draw(GuiGraphicsExtractor g, DeltaTracker dt) {
		Minecraft mc = Minecraft.getInstance();
		if (!shown() || mc.player == null || crew.isEmpty() || System.currentTimeMillis() - at > 3000) return;
		if (mc.gui.screen() instanceof PartnerWheel) return;               // (the wheel shows the same)
		Font f = mc.font;
		int rows = Math.min(8, crew.size());
		int rowH = 22, w = 118;
		int x = 4, y = Math.max(4, g.guiHeight() / 2 - (rows * rowH + 14) / 2 - 20);
		// (your order, your rally)
		List<String> heads = new ArrayList<>();
		if (focus >= 0) heads.add("⚔ Order " + focus + "s");
		if (rally >= 0) heads.add("✦ Rally " + rally + "s");
		if (!heads.isEmpty()) {
			String s = String.join("   ", heads);
			Pixel.rect(g, x, y, x + f.width(s) + 8, y + 11, 0x90000000);
			g.text(f, Component.literal(s), x + 4, y + 2, 0xFFFFE08A, true);
			y += 13;
		}
		Pixel.rect(g, x, y, x + w, y + rows * rowH + 2, 0x70000000);
		for (int i = 0; i < rows; i++) {
			F c = crew.get(i);
			int ry = y + 1 + i * rowH;
			// (head)
			int hb = c.ord ? 0xFFFF5A3A : c.st == 3 ? 0xFFB0503A : 0xFF000000;
			Pixel.rect(g, x + 2, ry + 1, x + 22, ry + 21, hb);
			Pixel.rect(g, x + 3, ry + 2, x + 21, ry + 20, 0xFF3A2A1E);
			var pose = g.pose(); pose.pushMatrix(); pose.translate(x + 3, ry + 2); pose.scale(18 / 32f, 18 / 32f);
			g.blit(RenderPipelines.GUI_TEXTURED, c.face.head(), 0, 0, 0, 0, 32, 32, 32, 32);
			pose.popMatrix();
			// (name, state, mode, special)
			int tx = x + 25;
			int nameW = w - 27 - 30;
			g.text(f, Component.literal(f.plainSubstrByWidth(c.name, nameW)), tx, ry + 2, 0xFF000000 | c.col, true);
			int ix = x + w - 30;
			g.text(f, Component.literal(STATE[Math.max(0, Math.min(3, c.st))]), ix, ry + 2, c.ord ? 0xFFFF5A3A : STATE_COL[Math.max(0, Math.min(3, c.st))], true);
			g.text(f, Component.literal(MODE[Math.max(0, Math.min(2, c.mode))]), ix + 10, ry + 2, MODE_COL[Math.max(0, Math.min(2, c.mode))], true);
			if (c.sp >= 0) {
				if (c.sg) g.text(f, Component.literal("✦"), ix + 19, ry + 2, 0xFFFFFFFF, true);
				else if (c.sp == 0) g.text(f, Component.literal("✦"), ix + 19, ry + 2, 0xFFFFD040, true);
				else g.text(f, Component.literal("✧"), ix + 19, ry + 2, 0xFF707070, true);
			}
			// (health)
			int bx = tx, bw = w - 27 - 3, by = ry + 12;
			float k = Math.max(0, Math.min(1, c.hp / c.max));
			Pixel.rect(g, bx, by, bx + bw, by + 4, 0xFF1A1A1A);
			int hc = k < 0.3f ? 0xFFE04030 : 0xFF000000 | Pixel.mul(c.col, 0.95);
			Pixel.rect(g, bx, by, bx + Math.round(bw * k), by + 4, hc);
			Pixel.rect(g, bx, by, bx + Math.round(bw * k), by + 1, 0xFF000000 | Pixel.lift(c.col, 0.4));
			// (a charge, under it)
			if (c.ch >= 0) {
				Pixel.rect(g, bx, by + 5, bx + bw, by + 7, 0xFF101018);
				Pixel.rect(g, bx, by + 5, bx + bw * Math.min(100, c.ch) / 100, by + 7, c.ch >= 100 ? 0xFFFFFFFF : 0xFF5AE0FF);
			}
		}
		if (crew.size() > rows) g.text(f, Component.literal("+" + (crew.size() - rows) + " more"), x + 4, y + rows * rowH + 4, 0xFFB0B0B0, true);
	}
}
