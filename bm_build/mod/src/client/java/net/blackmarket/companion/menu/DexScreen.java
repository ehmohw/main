package net.blackmarket.companion.menu;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.storage.TagValueInput;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 3.5x: THE FOLLOWER DEX. Everyone there is, by number: their faces down the left, the one you've picked on the right - their real model, in the
 * screen itself, turning (drag it round; scroll over it to come closer) - with what they are, what's written about them, and how the two of you
 * are getting on. Someone you haven't met is a question mark and a hint where to look. Arrows or the wheel go from one to the next.
 */
public class DexScreen extends Screen {
	record One(int no, String key, String name, int col, String kind, String entry, String hint, JsonArray parts, JsonArray shinyParts, float fitCx, float fitCy, float fitCz, float fitTall) {}
	private static List<One> all;
	private final Map<String, CompoundTag> mine = new HashMap<>();
	private final Map<String, List<Entity>> models = new HashMap<>();
	private static int at, ids = -7_000_000; private static int filterMode; // 0=Everyone, 1=Met only, 2=Legendary, 3=Mythical
	private final Screen prev;
	private int x0, y0, x1, y1, gx1, scroll; private float turn = 20, zoom = 1; private long last; private boolean dragging, shinyView;
	private int shBtnX, shBtnY, shBtnW, shBtnH; private boolean shBtnShown;
	private static final int CELL = 24, COLS = 6;

	public DexScreen(Screen prev, CompoundTag t) {
		super(Component.literal("Follower Dex"));
		this.prev = prev;
		for (Tag x : t.getListOrEmpty("f")) if (x instanceof CompoundTag c) mine.put(c.getStringOr("k", ""), c);
	}

	private static List<One> all() {
		if (all != null) return all;
		List<One> l = new ArrayList<>();
		try (var in = new InputStreamReader(DexScreen.class.getResourceAsStream("/assets/bmcompanion/dex.json"), StandardCharsets.UTF_8)) {
			for (var e : JsonParser.parseReader(in).getAsJsonArray()) {
				JsonObject o = e.getAsJsonObject();
				JsonArray p = o.getAsJsonArray("p");
				float cx = 0f, cy = 0.72f, cz = 0f, tall = 1.62f;
				if (o.has("fit")) {
					JsonArray fit = o.getAsJsonArray("fit");
					cx = fit.get(0).getAsFloat(); cy = fit.get(1).getAsFloat(); cz = fit.get(2).getAsFloat(); tall = fit.get(3).getAsFloat();
				} else if (p != null && !p.isEmpty()) {
					float x0 = 1e9f, x1 = -1e9f, y0 = 1e9f, y1 = -1e9f, z0 = 1e9f, z1 = -1e9f;
					for (var pe : p) {
						JsonObject po = pe.getAsJsonObject();
						JsonArray t = po.getAsJsonArray("t"), s = po.getAsJsonArray("s");
						float tx = t.get(0).getAsFloat(), ty = t.get(1).getAsFloat(), tz = t.get(2).getAsFloat();
						float sx = Math.abs(s.get(0).getAsFloat()) * 0.45f, sy = Math.abs(s.get(1).getAsFloat()) * 0.45f, sz = Math.abs(s.get(2).getAsFloat()) * 0.45f;
						x0 = Math.min(x0, tx - sx); x1 = Math.max(x1, tx + sx);
						y0 = Math.min(y0, ty - sy); y1 = Math.max(y1, ty + sy);
						z0 = Math.min(z0, tz - sz); z1 = Math.max(z1, tz + sz);
					}
					cx = (x0 + x1) * 0.5f; cy = (y0 + y1) * 0.5f; cz = (z0 + z1) * 0.5f;
					tall = Math.max(1.25f, Math.max(y1 - y0, Math.max(x1 - x0, z1 - z0)) * 1.24f);
				}
				l.add(new One(l.size() + 1, o.get("k").getAsString(), o.get("n").getAsString(), Integer.parseInt(o.get("c").getAsString().replace("#", ""), 16), o.get("kind").getAsString(), o.get("e").getAsString(), o.get("h").getAsString(), p, o.has("sp") ? o.getAsJsonArray("sp") : null, cx, cy, cz, tall));
			}
		} catch (Exception e) { org.slf4j.LoggerFactory.getLogger("bmcompanion").warn("the Follower Dex didn't read", e); }
		return all = l;
	}

	private boolean met(One o) { CompoundTag c = mine.get(o.key); return c != null && c.getBooleanOr("met", false); }
	private List<One> shown() {
		return switch (filterMode) {
			case 1 -> all().stream().filter(this::met).toList();
			case 2 -> all().stream().filter(o -> net.blackmarket.companion.Rarity.isLegendary(o.key)).toList();
			case 3 -> all().stream().filter(o -> net.blackmarket.companion.Rarity.isMythical(o.key)).toList();
			default -> all();
		};
	}
	private One now() { List<One> l = shown(); return l.isEmpty() ? null : l.get(Math.clamp(at, 0, l.size() - 1)); }

	@Override public boolean isPauseScreen() { return false; }

	@Override
	protected void init() {
		int w = Math.min(width - 12, 440), h = Math.min(height - 12, 260);
		x0 = (width - w) / 2; y0 = (height - h) / 2; x1 = x0 + w; y1 = y0 + h;
		gx1 = x0 + 8 + COLS * CELL + 8;
		keep();
	}

	private int rows() { return Math.max(1, (y1 - 10 - gridY()) / CELL); }
	private int gridY() { return y0 + 34; }
	private void keep() {                                                    // (the one picked stays in sight)
		int r = Math.max(0, at) / COLS, n = (shown().size() + COLS - 1) / COLS;
		scroll = Math.clamp(scroll, Math.max(0, r - rows() + 1), r);
		scroll = Math.clamp(scroll, 0, Math.max(0, n - rows()));
	}

	private void pick(int i) {
		int n = shown().size();
		if (n == 0) return;
		at = Math.floorMod(i, n); turn = 20; zoom = 1; shinyView = false; keep();
		minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.3f, 0.4f));
	}

	/** its model, made once: a display a part, never added to the world */
	private List<Entity> model(One o, boolean shiny) {
		JsonArray src = (shiny && o.shinyParts != null && !o.shinyParts.isEmpty()) ? o.shinyParts : o.parts;
		String cacheKey = o.key + (src == o.shinyParts ? "#sh" : "");
		return models.computeIfAbsent(cacheKey, k -> {
			List<Entity> out = new ArrayList<>();
			var mc = Minecraft.getInstance();
			if (mc.level == null || mc.player == null) return out;
			for (var e : src) {
				JsonObject p = e.getAsJsonObject();
				try {
					CompoundTag t = new CompoundTag(), tr = new CompoundTag(), it = new CompoundTag(), co = new CompoundTag(), br = new CompoundTag();
					// 8.2u: Shift horizontally by (-fitCx, 0, -fitCz) so every follower spins around its true visual center!
					JsonArray tv = p.getAsJsonArray("t");
					ListTag shifted = new ListTag();
					shifted.add(FloatTag.valueOf(tv.get(0).getAsFloat() - o.fitCx));
					shifted.add(FloatTag.valueOf(tv.get(1).getAsFloat()));
					shifted.add(FloatTag.valueOf(tv.get(2).getAsFloat() - o.fitCz));
					tr.put("translation", shifted); tr.put("left_rotation", floats(p.getAsJsonArray("l"))); tr.put("scale", floats(p.getAsJsonArray("s"))); tr.put("right_rotation", floats(p.getAsJsonArray("r")));
					co.putString("minecraft:item_model", p.get("m").getAsString());
					it.putString("id", "minecraft:paper"); it.putInt("count", 1); it.put("components", co);
					br.putInt("block", 15); br.putInt("sky", 15);
					t.put("transformation", tr); t.put("item", it); t.put("brightness", br); t.putString("item_display", p.get("d").getAsString());
					Display.ItemDisplay d = new Display.ItemDisplay(EntityTypes.ITEM_DISPLAY, mc.level);
					d.setId(ids--);                                    // (never in the world, so it needs a number of its own: none, and the game crashes)
					d.load(TagValueInput.create(ProblemReporter.DISCARDING, mc.level.registryAccess(), t));
					d.setPos(mc.player.getX(), mc.player.getY(), mc.player.getZ());
					d.tick();
					out.add(d);
				} catch (RuntimeException ex) { org.slf4j.LoggerFactory.getLogger("bmcompanion").warn("dex: {} {}", o.key, ex.toString()); }
			}
			return out;
		});
	}

	private static ListTag floats(JsonArray a) { ListTag l = new ListTag(); for (var f : a) l.add(FloatTag.valueOf(f.getAsFloat())); return l; }

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		super.extractRenderState(g);
		int mx = g.mouseX(), my = g.mouseY();
		Font f = font;
		One o = now();
		int col = o == null ? 0xB48CFF : met(o) ? o.col : 0x606068;
		Pixel.window(g, x0, y0, x1, y1, 0x2A2433, 0x5A4C70, 0x1A1622);
		// ---- the grid
		long n = all().stream().filter(this::met).count();
		g.text(f, Component.literal("FOLLOWER DEX").withStyle(s -> s.withBold(true)), x0 + 10, y0 + 8, 0xFFFFE08A, true);
		g.text(f, Component.literal(n + " of " + all().size() + " met"), x0 + 10, y0 + 20, 0xFFB8AECB, false);
		int bx = gx1 - 62;
		boolean hb = mx >= bx && mx < bx + 54 && my >= y0 + 17 && my < y0 + 30;
		int btnBg = switch (filterMode) { case 1 -> 0x7A5AC0; case 2 -> 0xB87818; case 3 -> 0x6E4AA8; default -> 0x4A4060; };
		Pixel.button(g, bx, y0 + 17, 54, 13, btnBg, hb, false);
		String lb = switch (filterMode) { case 1 -> "Met only"; case 2 -> "\u2605 Legend"; case 3 -> "\u2726 Mythic"; default -> "Everyone"; };
		g.text(f, Component.literal(lb), bx + (54 - f.width(lb)) / 2, y0 + 20, 0xFFFFFFFF, false);
		Pixel.well(g, x0 + 6, gridY() - 2, gx1, gridY() + rows() * CELL + 2, 0x15121B);
		List<One> l = shown();
		long nowMs = System.currentTimeMillis();
		for (int r = 0; r < rows(); r++) for (int c = 0; c < COLS; c++) {
			int i = (r + scroll) * COLS + c;
			if (i >= l.size()) break;
			One a = l.get(i); int cx = x0 + 9 + c * CELL, cy = gridY() + r * CELL; boolean sel = a == o, hov = mx >= cx && mx < cx + CELL - 2 && my >= cy && my < cy + CELL - 2, m = met(a);
			boolean kin = m && mine.get(a.key).getBooleanOr("kin", false);                                  // (3.7o: Kindred: in a gold frame)
			int rar = net.blackmarket.companion.Rarity.of(a.key);
			int border = sel ? 0xFFFFFFFF
				: rar == net.blackmarket.companion.Rarity.MYTHICAL ? net.blackmarket.companion.Rarity.iridescent(nowMs, i * 0.09f)
				: rar == net.blackmarket.companion.Rarity.LEGENDARY ? net.blackmarket.companion.Rarity.legendaryAmber(nowMs, i * 0.09f)
				: hov ? 0xFFB8AECB : kin ? 0xFFFFCA38 : 0xFF000000;
			Pixel.rect(g, cx, cy, cx + CELL - 2, cy + CELL - 2, border);
			Pixel.rect(g, cx + 1, cy + 1, cx + CELL - 3, cy + CELL - 3, m ? Pixel.opaque(Pixel.mul(a.col, 0.45)) : 0xFF25222C);
			if (m) g.blit(GuiPipeline.TEXTURED, new BmMenus.Who(a.key, a.col).head(), cx + 1, cy + 1, 0, 0, 20, 20, 32, 32, 32, 32);
			else g.text(f, Component.literal("?"), cx + 8, cy + 7, 0xFF6A6478, false);
			if (rar == net.blackmarket.companion.Rarity.MYTHICAL) g.text(f, Component.literal("\u2726"), cx + 1, cy + 1, net.blackmarket.companion.Rarity.iridescent(nowMs, i * 0.13f), true);
			else if (rar == net.blackmarket.companion.Rarity.LEGENDARY) g.text(f, Component.literal("\u2605"), cx + 1, cy + 1, net.blackmarket.companion.Rarity.legendaryAmber(nowMs, i * 0.13f), true);
			if (m && mine.get(a.key).getBooleanOr("out", false)) Pixel.rect(g, cx + 17, cy + 2, cx + 20, cy + 5, 0xFF7AFF7A);
			if (m && mine.get(a.key).getBooleanOr("sh", false)) {
				int shCol = ((nowMs / 350L + i) % 2 == 0) ? 0xFFFFFFFF : 0xFFFFF090;
				g.text(f, Component.literal("\u2726"), cx + 14, cy + 12, shCol, true);
			}
			if (m && mine.get(a.key).getBooleanOr("kin", false)) g.text(f, Component.literal("♥"), cx + 1, cy + 12, 0xFFFF7AB8, true);
			if (hov) {
				String rTag = rar == net.blackmarket.companion.Rarity.MYTHICAL ? " \u2726 Mythical" : rar == net.blackmarket.companion.Rarity.LEGENDARY ? " \u2605 Legendary" : "";
				g.setTooltipForNextFrame(f, Component.literal(String.format("#%02d ", a.no) + (m ? cap(a.name) : "???") + rTag), mx, my);
			}
		}
		int pages = (l.size() + COLS - 1) / COLS;
		if (pages > rows()) { int th = rows() * CELL, k = Math.max(12, th * rows() / pages), ky = gridY() + (th - k) * scroll / Math.max(1, pages - rows()); Pixel.rect(g, gx1 - 5, ky, gx1 - 2, ky + k, 0xFF7A6A98); }
		if (o == null) { g.centeredText(f, Component.literal("Nobody yet. They're out there."), (gx1 + x1) / 2, (y0 + y1) / 2, 0xFFB8AECB); return; }
		// ---- the one picked
		boolean m = met(o); CompoundTag c = mine.getOrDefault(o.key, new CompoundTag());
		int rx = gx1 + 6, rw = x1 - 8 - rx, mid = rx + Math.min(150, rw * 11 / 20), top = y0 + 30;
		var words = f.split(Component.literal(m ? o.entry : "A hint: " + o.hint), rw - 14);
		int mb = y1 - 72 - Math.min(50, Math.max(0, words.size() - 5) * 10);                        // (the words get the room they need)
		Pixel.rect(g, rx, y0 + 6, x1 - 8, y0 + 27, Pixel.opaque(Pixel.mul(col, 0.6)));
		Pixel.rect(g, rx, y0 + 6, x1 - 8, y0 + 7, Pixel.opaque(Pixel.lift(col, 0.3)));
		String no = String.format("#%02d", o.no);
		g.text(f, Component.literal(no), rx + 5, y0 + 13, 0xFFFFFFFF, true);
		g.text(f, Component.literal(m ? cap(o.name) : "???").withStyle(s -> s.withBold(true)), rx + 9 + f.width(no), y0 + 13, 0xFFFFFFFF, true);
		if (m) { String k = o.kind; int kx = x1 - 12 - f.width(k); if (kx > rx + 22 + f.width(no) + f.width(Component.literal(cap(o.name)).withStyle(s -> s.withBold(true)))) g.text(f, Component.literal(k), kx, y0 + 13, 0xFFE8E0F4, false); }
		int selRar = net.blackmarket.companion.Rarity.of(o.key);
		Pixel.well(g, rx, top, mid, mb, m ? Pixel.mul(col, 0.22) : 0x15121B);
		if (selRar != net.blackmarket.companion.Rarity.NORMAL) {
			drawRarityWell(g, rx, top, mid, mb, selRar, nowMs);
		} else if (m && c.getBooleanOr("kin", false)) {
			int a0 = 0xFFFFCA38, a1 = 0xFF9A6A18, a2 = 0xFFFFF0B0;
			for (int i = 0; i < 2; i++) { int q = i == 0 ? a0 : a1; Pixel.rect(g, rx + i, top + i, mid - i, top + i + 1, q); Pixel.rect(g, rx + i, mb - i - 1, mid - i, mb - i, q); Pixel.rect(g, rx + i, top + i, rx + i + 1, mb - i, q); Pixel.rect(g, mid - i - 1, top + i, mid - i, mb - i, q); }
			for (int[] q : new int[][] { { rx, top }, { mid - 5, top }, { rx, mb - 5 }, { mid - 5, mb - 5 } }) { Pixel.rect(g, q[0], q[1], q[0] + 5, q[1] + 5, a1); Pixel.rect(g, q[0] + 1, q[1] + 1, q[0] + 4, q[1] + 4, a0); Pixel.rect(g, q[0] + 2, q[1] + 2, q[0] + 3, q[1] + 3, a2); }
		}
		long t = System.currentTimeMillis();
		if (!dragging && last != 0) turn += Math.min(100, t - last) * 0.02f;
		last = t;
		shBtnShown = false;
		if (m) {
			boolean canShiny = c.getBooleanOr("sh", false) && o.shinyParts != null && !o.shinyParts.isEmpty();
			boolean showSh = canShiny && shinyView;
			Pixel.rect(g, rx + 8, mb - 9, mid - 8, mb - 7, showSh ? 0x60FFE066 : 0x50000000);
			FollowerPreview.still(g, model(o, showSh), rx + 1, top + 1, mid - 1, mb - 1, turn, o.fitCy, o.fitTall / zoom);
			if (canShiny) {
				shBtnW = 46; shBtnH = 13; shBtnX = mid - shBtnW - 3; shBtnY = mb - shBtnH - 3; shBtnShown = true;
				boolean shHov = mx >= shBtnX && mx < shBtnX + shBtnW && my >= shBtnY && my < shBtnY + shBtnH;
				Pixel.button(g, shBtnX, shBtnY, shBtnW, shBtnH, showSh ? 0xC89624 : 0x3E3654, shHov, false);
				String slb = showSh ? "\u2726 Shiny" : "\u2727 Shiny";
				g.text(f, Component.literal(slb), shBtnX + (shBtnW - f.width(slb)) / 2, shBtnY + 3, showSh ? 0xFFFFF4B8 : 0xFFE6D48A, showSh);
				if (shHov) g.setTooltipForNextFrame(f, Component.literal(showSh ? "Showing unlocked Shiny look (click for normal)" : "Preview unlocked Shiny look"), mx, my);
			}
			if (mx >= rx && mx < mid && my >= top && my < mb && !dragging && !(shBtnShown && mx >= shBtnX && my >= shBtnY)) { String tip = "drag · scroll"; g.text(f, Component.literal(tip), rx + 5, top + 4, 0x90FFFFFF, false); }
		} else { var ps = g.pose(); ps.pushMatrix(); ps.translate((rx + mid) / 2f, (top + mb) / 2f - 24); ps.scale(6, 6); g.text(f, Component.literal("?"), -f.width("?") / 2, 0, 0xFF4A4458, false); ps.popMatrix(); }
		// ---- how you two are
		int sx = mid + 6, sy = top + 2, sw = x1 - 10 - sx;
		if (m) {
			int lv = c.getIntOr("lv", 0), mxl = c.getIntOr("max", 6);
			sy = stat(g, sx, sy, sw, "Bond", c.getStringOr("bn", ""), 0xFFFF9CC8);
			for (int i = 0; i < mxl; i++) { int hx = sx + i * Math.min(11, sw / mxl); g.text(f, Component.literal("♥"), hx, sy, i < lv ? 0xFFFF6FA8 : 0xFF4A3F50, false); }
			sy += 11;
			Pixel.rect(g, sx, sy, sx + sw, sy + 4, 0xFF000000); Pixel.rect(g, sx + 1, sy + 1, sx + 1 + Math.round((sw - 2) * c.getFloatOr("pr", 0)), sy + 3, lv >= mxl ? 0xFFFFCA38 : 0xFFFF6FA8); sy += 9;
			int hon = c.getIntOr("hon", 0);
			if (selRar == net.blackmarket.companion.Rarity.MYTHICAL) {
				sy = stat(g, sx, sy, sw, "Tier", "\u2726 V · Mythical", net.blackmarket.companion.Rarity.iridescent(nowMs, 0.15f));
			} else if (selRar == net.blackmarket.companion.Rarity.LEGENDARY) {
				sy = stat(g, sx, sy, sw, "Tier", "\u2605 IV · Legendary", net.blackmarket.companion.Rarity.legendaryAmber(nowMs, 0.15f));
			} else {
				sy = stat(g, sx, sy, sw, "Honour", hon == 0 ? "-" : hon >= 3 ? "Champion" : "Rank " + "I".repeat(hon), 0xFFFFD040);
			}
			if (c.contains("days")) sy = stat(g, sx, sy, sw, "Together", c.getIntOr("days", 1) + (c.getIntOr("days", 1) == 1 ? " day" : " days"), 0xFFFFFFFF);
			if (c.getIntOr("places", 0) > 0) sy = stat(g, sx, sy, sw, "Places seen", "" + c.getIntOr("places", 0), 0xFFFFFFFF);
			if (c.getIntOr("wishes", 0) > 0) sy = stat(g, sx, sy, sw, "Wishes", "" + c.getIntOr("wishes", 0), 0xFFFFFFFF);
			if (c.getIntOr("pets", 0) > 0) sy = stat(g, sx, sy, sw, "Pets", "" + c.getIntOr("pets", 0), 0xFFFFFFFF);
			if (c.contains("fav")) { g.text(f, Component.literal("Loves"), sx, sy, 0xFF9A90AC, false); sy += 10; g.text(f, Component.translatable(BuiltInRegistries.ITEM.getValue(Identifier.parse(c.getStringOr("fav", "minecraft:apple"))).getDescriptionId()), sx, sy, 0xFFFFE066, false); sy += 11; }
			if (c.getBooleanOr("out", false) && sy < mb - 10) g.text(f, Component.literal("● With you now"), sx, mb - 9, 0xFF7AFF7A, false);
		} else {
			g.text(f, Component.literal("Not met yet"), sx, sy, 0xFFB8AECB, false);
			if (selRar == net.blackmarket.companion.Rarity.MYTHICAL) {
				g.text(f, Component.literal("\u2726 Tier V · Mythical").withStyle(s -> s.withBold(true)), sx, sy + 13, net.blackmarket.companion.Rarity.iridescent(nowMs, 0.15f), true);
			} else if (selRar == net.blackmarket.companion.Rarity.LEGENDARY) {
				g.text(f, Component.literal("\u2605 Tier IV · Legendary").withStyle(s -> s.withBold(true)), sx, sy + 13, net.blackmarket.companion.Rarity.legendaryAmber(nowMs, 0.15f), true);
			}
		}
		// ---- what's written
		Pixel.well(g, rx, mb + 4, x1 - 8, y1 - 8, 0x15121B);
		int ly = mb + 10;
		for (FormattedCharSequence s : words) { if (ly > y1 - 17) break; g.text(f, s, rx + 7, ly, m ? 0xFFEDE6F6 : 0xFFB8AECB, false); ly += 10; }
	}

	private int stat(GuiGraphicsExtractor g, int x, int y, int w, String k, String v, int col) {
		g.text(font, Component.literal(k), x, y, 0xFF9A90AC, false);
		g.text(font, Component.literal(v), x + w - font.width(v), y, col, false);
		return y + 11;
	}

	private static String cap(String s) { return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1); }

	private boolean overModel(double mx, double my) { return mx >= gx1 + 6 && my >= y0 + 30 && my < y1 - 72 && mx < x1; }

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
		double mx = e.x(), my = e.y();
		if (mx >= gx1 - 62 && mx < gx1 - 8 && my >= y0 + 17 && my < y0 + 30) { One o = now(); filterMode = (filterMode + 1) % 4; pick(Math.max(0, shown().indexOf(o))); return true; }
		int c = (int) ((mx - x0 - 9) / CELL), r = (int) ((my - gridY()) / CELL), i = (r + scroll) * COLS + c;
		if (mx >= x0 + 9 && c < COLS && my >= gridY() && r < rows() && i < shown().size()) { pick(i); return true; }
		if (shBtnShown && mx >= shBtnX && mx < shBtnX + shBtnW && my >= shBtnY && my < shBtnY + shBtnH) {
			shinyView = !shinyView;
			minecraft.getSoundManager().play(SimpleSoundInstance.forUI(net.minecraft.core.Holder.direct(SoundEvents.AMETHYST_BLOCK_CHIME), shinyView ? 1.45f : 0.95f, 0.55f));
			return true;
		}
		if (overModel(mx, my)) { dragging = true; return true; }
		return super.mouseClicked(e, dbl);
	}

	@Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) { if (dragging) { turn += (float) dx * 1.4f; return true; } return super.mouseDragged(e, dx, dy); }
	@Override public boolean mouseReleased(MouseButtonEvent e) { dragging = false; return super.mouseReleased(e); }

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		if (overModel(mx, my)) { zoom = Math.clamp(zoom + (float) sy * 0.12f, 0.7f, 2.2f); return true; }
		int n = (shown().size() + COLS - 1) / COLS;
		scroll = Math.clamp(scroll - (int) Math.signum(sy), 0, Math.max(0, n - rows()));
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent e) {
		switch (e.key()) {
			case InputConstants.KEY_LEFT, InputConstants.KEY_A -> pick(at - 1);
			case InputConstants.KEY_RIGHT, InputConstants.KEY_D -> pick(at + 1);
			case InputConstants.KEY_UP, InputConstants.KEY_W -> pick(at - COLS);
			case InputConstants.KEY_DOWN, InputConstants.KEY_S -> pick(at + COLS);
			default -> { return super.keyPressed(e); }
		}
		return true;
	}

	@Override public void onClose() { minecraft.gui.setScreen(prev); }

	/** 8.3a: Distinct animated Iridescent (Mythical) & Celestial Solar-Amber (Legendary) frames around the Dex preview box. */
	private static void drawRarityWell(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int rar, long now) {
		boolean myth = rar == net.blackmarket.companion.Rarity.MYTHICAL;
		int segs = 12, w = x1 - x0, h = y1 - y0;
		for (int s = 0; s < segs; s++) {
			int hx0 = x0 + (w * s) / segs, hx1 = x0 + (w * (s + 1)) / segs;
			int vy0 = y0 + (h * s) / segs, vy1 = y0 + (h * (s + 1)) / segs;
			int ct = myth ? net.blackmarket.companion.Rarity.iridescent(now, s * 0.08f) : net.blackmarket.companion.Rarity.legendaryAmber(now, s * 0.08f);
			int cb = myth ? net.blackmarket.companion.Rarity.iridescent(now, 0.50f + (segs - 1 - s) * 0.08f) : net.blackmarket.companion.Rarity.legendaryAmber(now, 0.50f + (segs - 1 - s) * 0.08f);
			int cl = myth ? net.blackmarket.companion.Rarity.iridescent(now, 0.75f + (segs - 1 - s) * 0.06f) : net.blackmarket.companion.Rarity.legendaryAmber(now, 0.75f + (segs - 1 - s) * 0.06f);
			int cr = myth ? net.blackmarket.companion.Rarity.iridescent(now, 0.25f + s * 0.06f) : net.blackmarket.companion.Rarity.legendaryAmber(now, 0.25f + s * 0.06f);
			Pixel.rect(g, hx0, y0, hx1, y0 + 2, ct);
			Pixel.rect(g, hx0, y1 - 2, hx1, y1, cb);
			Pixel.rect(g, x0, vy0, x0 + 2, vy1, cl);
			Pixel.rect(g, x1 - 2, vy0, x1, vy1, cr);
		}
		int corner = myth ? 0xFFF8F0FF : 0xFFFFF4B0;
		int rim = myth ? 0xFF644898 : 0xFF8A4E0C;
		for (int[] q : new int[][] { { x0, y0 }, { x1 - 5, y0 }, { x0, y1 - 5 }, { x1 - 5, y1 - 5 } }) {
			Pixel.rect(g, q[0], q[1], q[0] + 5, q[1] + 5, rim);
			Pixel.rect(g, q[0] + 1, q[1] + 1, q[0] + 4, q[1] + 4, myth ? net.blackmarket.companion.Rarity.iridescent(now, 0.4f) : net.blackmarket.companion.Rarity.legendaryAmber(now, 0.4f));
			Pixel.rect(g, q[0] + 2, q[1] + 2, q[0] + 3, q[1] + 3, corner);
		}
	}
}
