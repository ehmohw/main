package net.blackmarket.companion.life;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.dialog.CommonButtonData;
import net.minecraft.server.dialog.CommonDialogData;
import net.minecraft.server.dialog.DialogAction;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.server.dialog.body.PlainMessage;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * [feet] Admin-gated Polish & Jewelry tab inside Accessories (codes 100200-100299).
 * Hidden and off by default until enabled with /bmcompanion polishmenu on.
 * All colors, finishes, patterns, and jewelry/anklets are available from the start.
 */
public final class PolishMenu {
	private PolishMenu() {}

	public static final int CODE = 100200, LAST = 100299;
	private static final Map<UUID, String> PAGE = new ConcurrentHashMap<>();
	private static final Map<UUID, Integer> SUB = new ConcurrentHashMap<>();

	private static final String[] COLOR_NAMES = {
		"Natural", "White", "Light Gray", "Gray", "Black", "Brown", "Red", "Orange", "Yellow",
		"Lime", "Green", "Cyan", "Light Blue", "Blue", "Purple", "Magenta", "Pink"
	};
	private static final int[] COLOR_RGB = {
		0, 0xF9FFFE, 0x9D9D97, 0x474F52, 0x1D1D21, 0x835432, 0xB02E26, 0xF9801D, 0xFED83D,
		0x80C71F, 0x5E7C16, 0x169C9C, 0x3AB3DA, 0x3C44AA, 0x8932B8, 0xC74EBD, 0xF38BAA
	};
	private static final String[] FINISH_NAMES = { "None", "French Tips", "Glow", "Glitter" };
	private static final String[] PATTERN_NAMES = {
		"Solid", "Gradient", "Rainbow", "Metallic", "Stripes", "Spirals",
		"Zigzag", "Iridescent", "Pearlescent", "Cat-Eye", "Floral", "Heart"
	};
	private static final String[] TOE_NAMES = { "Big Toe", "2nd Toe", "Middle Toe", "Ring Toe", "Pinky Toe" };
	private static final String[] JEWEL_NAMES = {
		"None", "Gold Anklet", "Sea-Glass & Shell", "Crystal & Gem Ring",
		"Silver Cuff & Rings", "Flower-Chain", "Jeweled Sandals", "Ankle Tape (Celi)"
	};

	static void at(ServerPlayer p, Rooms.Live l) { PAGE.put(p.getUUID(), l.id); }

	static void hub(ServerPlayer p, Rooms.Live l) {
		at(p, l);
		SUB.put(p.getUUID(), 0);
		if (!RoomShoes.hasRack(l.r.owner, l.r.key)) return;
		String name = l.info().name();
		boolean locked = RoomShoes.polishLocked(l.r.owner, l.r.key);
		List<ActionButton> a = new ArrayList<>();
		Accessories.at(p, l);
		a.add(Hearts.btn(Component.literal("← Shoes & socks").withColor(0xFFD098), "Go back to shoes and socks.", Laundry.CODE, 200));
		a.add(Hearts.btn(Component.literal("Polish changes: " + (locked ? "Locked" : "Automatic")).withColor(locked ? 0xFFE08A : 0x9AD0FF),
			locked ? name + " keeps the polish and jewelry you picked. Click to let them change it." : name + " may change polish and jewelry on their own. Click to lock it.", CODE + 1, 200));
		a.add(Hearts.btn(Component.literal("Colors").withColor(0xFFB0D8), "Pick a base polish color.", CODE + 2, 200));
		a.add(Hearts.btn(Component.literal("Finishes").withColor(0xFFE8A0), "French tips, subtle glow, or glitter topcoat.", CODE + 3, 200));
		a.add(Hearts.btn(Component.literal("Patterns").withColor(0xC8A8FF), "Gradient, rainbow, metallic, stripes, spirals, zigzag, floral, heart, and more.", CODE + 4, 200));
		a.add(Hearts.btn(Component.literal("Accent toes").withColor(0x8CE8FF), "Choose which toes get the accent color.", CODE + 5, 200));
		a.add(Hearts.btn(Component.literal("Every toe its own color").withColor(0xFF8AC8), "Rainbow and other sets of five, or pick a color for each toe.", CODE + 7, 200));
		a.add(Hearts.btn(Component.literal("Jewelry").withColor(0xFFE078), "Anklets, toe rings, and chime bells.", CODE + 6, 200));
		if (RoomShoes.kit(l.r.owner, l.r.key)) a.add(kit(l));
		String status = "Customize " + name + "'s polish and jewelry. Changes: " + (locked ? "Locked" : "Automatic") + ".";
		var common = new CommonDialogData(Component.literal(name + "'s Polish & Jewelry").withColor(l.info().color()),
			Optional.empty(), true, false, DialogAction.CLOSE,
			List.of(new PlainMessage(Component.literal(status).withColor(0xD8D8D8), 300)), List.of());
		p.openDialog(Holder.direct(new MultiActionDialog(common, a, Optional.of(new ActionButton(new CommonButtonData(Component.literal("Close"), 150), Optional.empty())), 2)));
	}

	/** (7.4c: here, and with their shoes while this page is off: Laundry) */
	static ActionButton kit(Rooms.Live l) { boolean off = RoomShoes.kitOff(l.r.owner, l.r.key); String name = l.info().name(); return Hearts.btn(Component.literal("Pedicure kit: " + (off ? "Off" : "On")).withColor(off ? 0xD0A8A8 : 0x8AE08A), off ? name + " leaves the kit at home. Click to have " + name + " bring it along." : name + " may change polish once a day while out with you. Click to turn this off.", CODE + 8, 200); }
	static ActionButton lock(Rooms.Live l) { boolean on = RoomShoes.polishLocked(l.r.owner, l.r.key); String name = l.info().name(); return Hearts.btn(Component.literal("Polish changes: " + (on ? "Locked" : "Automatic")).withColor(on ? 0xFFE08A : 0x9AD0FF), on ? name + " keeps the polish and jewelry on now. Click to let them change it." : name + " may change polish and jewelry on their own. Click to lock it.", CODE + 1, 200); }

	private static void subPage(ServerPlayer p, Rooms.Live l, int sub) {
		SUB.put(p.getUUID(), sub);
		String name = l.info().name();
		String owner = l.r.owner, key = l.r.key;
		List<ActionButton> a = new ArrayList<>();
		a.add(Hearts.btn(Component.literal("← Back").withColor(0xFFD098), "Go back to polish and jewelry.", CODE, 200));
		String title = name + "'s ";
		String status = "";
		if (sub == 2) {
			title += "Polish Colors";
			int cur = RoomShoes.polish(owner, key);
			for (int i = 0; i < COLOR_NAMES.length; i++) {
				boolean on = cur == COLOR_RGB[i];
				int col = COLOR_RGB[i] == 0 ? 0xD8D8D8 : COLOR_RGB[i];
				a.add(Hearts.btn(Component.literal((on ? "✔ " : "") + COLOR_NAMES[i]).withColor(col), "Use this color.", CODE + 20 + i, 200));
			}
			status = "Pick a base polish color (unlocked by default).";
		} else if (sub == 3) {
			title += "Finishes";
			int cur = RoomShoes.finish(owner, key);
			for (int i = 0; i < FINISH_NAMES.length; i++) {
				boolean on = cur == i;
				a.add(Hearts.btn(Component.literal((on ? "✔ " : "") + FINISH_NAMES[i]).withColor(0xFFE8A0), "Use this finish.", CODE + 40 + i, 200));
			}
			status = "Pick a polish finish (works on short and grown-out nails).";
		} else if (sub == 4) {
			title += "Patterns";
			int cur = RoomShoes.pattern(owner, key);
			for (int i = 0; i < PATTERN_NAMES.length; i++) {
				boolean on = cur == i;
				a.add(Hearts.btn(Component.literal((on ? "✔ " : "") + PATTERN_NAMES[i]).withColor(0xC8A8FF), "Use this pattern.", CODE + 50 + i, 200));
			}
			status = "Pick a polish pattern (seasonal designs are weighted on holidays, never locked).";
		} else if (sub == 5) {
			title += "Accent toes";
			int mask = RoomShoes.accentMask(owner, key);
			int curBase = RoomShoes.polish(owner, key);
			int curSec = RoomShoes.second(owner, key, curBase);
			String secName = "Same as Base";
			int secRgb = 0xFFE8A0;
			if (curSec != 0 && curSec != curBase) {
				for (int i = 1; i < COLOR_RGB.length; i++) if (COLOR_RGB[i] == curSec) { secName = COLOR_NAMES[i]; secRgb = COLOR_RGB[i]; break; }
			}
			a.add(Hearts.btn(Component.literal("◀ Accent Color").withColor(0xD8D8D8), "Previous accent color.", CODE + 75, 200));
			a.add(Hearts.btn(Component.literal("Accent: " + secName + " ▶").withColor(secRgb), "Next accent color.", CODE + 76, 200));
			for (int i = 0; i < TOE_NAMES.length; i++) {
				boolean on = (mask & (1 << i)) != 0;
				a.add(Hearts.btn(Component.literal((on ? "✔ " : "") + TOE_NAMES[i]).withColor(on ? 0x8CE8FF : 0xB8C0C8), "Click to turn the accent color on or off for this toe.", CODE + 70 + i, 200));
			}
			status = "Choose an accent color, then toggle which individual toes wear it.";
		} else if (sub == 6) {
			title += "Jewelry";
			int cur = RoomShoes.jewel(owner, key);
			boolean bell = RoomShoes.bell(owner, key);
			for (int i = 0; i < JEWEL_NAMES.length; i++) {
				if (i == 7 && !key.equals("celi")) continue;
				boolean on = cur == i;
				a.add(Hearts.btn(Component.literal((on ? "✔ " : "") + JEWEL_NAMES[i]).withColor(0xFFE078), "Wear this.", CODE + 80 + i, 200));
			}
			a.add(Hearts.btn(Component.literal((bell ? "✔ " : "") + "Anklet bell sound").withColor(bell ? 0xFFE888 : 0xB8B8C8), "Plays a soft chime with each step. Click to turn on or off.", CODE + 90, 200));
			status = "Pick any anklet or toe-ring variant.";
		}
		var common = new CommonDialogData(Component.literal(title).withColor(l.info().color()),
			Optional.empty(), true, false, DialogAction.CLOSE,
			List.of(new PlainMessage(Component.literal(status).withColor(0xD8D8D8), 300)), List.of());
		p.openDialog(Holder.direct(new MultiActionDialog(common, a, Optional.of(new ActionButton(new CommonButtonData(Component.literal("Close"), 150), Optional.empty())), 2)));
	}

	// ---------------------------------------------------------------- 5.8: a toe at a time
	private static Rooms.Live mine(ServerPlayer p, String id) { return Rooms.liveOrVirtual(id) instanceof Rooms.Live l && l.r.owner.equals(p.getUUID().toString()) ? l : null; }
	private static String colorName(int c) { for (int i = 1; i < COLOR_RGB.length; i++) if (COLOR_RGB[i] == c) return COLOR_NAMES[i]; return "Mixed"; }
	private static void each(ServerPlayer p, String id) {
		Rooms.Live l = mine(p, id); if (l == null) return; String owner = l.r.owner, key = l.r.key, name = l.info().name(); int base = RoomShoes.polish(owner, key); List<Integer> t = RoomShoes.toeColors(owner, key, base);
		var g = new net.blackmarket.companion.ui.Page(name + "'s Toes", l.info().color()).text("Click a toe to choose its color, or click a set to use all five colors at once.");
		g.button("Back", 0xFFD098, "Go back to polish and jewelry.", q -> { Rooms.Live m = mine(q, id); if (m != null) hub(q, m); });
		for (int i = 0; i < 5; i++) { int toe = i, c = t.isEmpty() ? 0 : t.get(i); g.button(TOE_NAMES[i] + ": " + (c == 0 ? "Natural" : colorName(c)), c == 0 ? 0xD8D8D8 : c, "Click to choose its color.", q -> pick(q, id, toe)); }
		for (int i = 0; i < RoomShoes.SETS.length; i++) { int[] s = RoomShoes.SETS[i]; g.button(RoomShoes.SET_NAMES[i], s[1], "Click to paint all five toes with this set.", q -> set(q, id, s)); }
		g.button("Surprise me", 0xFFFFFF, "Click for five colors at random.", q -> set(q, id, RoomShoes.anyFive())); g.show(p, 2);
	}
	private static void pick(ServerPlayer p, String id, int toe) {
		Rooms.Live l = mine(p, id); if (l == null) return;
		var g = new net.blackmarket.companion.ui.Page(TOE_NAMES[toe], l.info().color()); g.button("Back", 0xFFD098, "Go back to all five toes.", q -> each(q, id));
		for (int i = 1; i < COLOR_NAMES.length; i++) { int c = COLOR_RGB[i]; g.button(COLOR_NAMES[i], c == 0x1D1D21 ? 0x6A6A74 : c, "Click to use this color.", q -> {
			Rooms.Live m = mine(q, id); if (m == null) return; int base = RoomShoes.polish(m.r.owner, m.r.key); List<Integer> t = RoomShoes.toeColors(m.r.owner, m.r.key, base); int[] n = new int[5]; for (int k = 0; k < 5; k++) n[k] = k == toe || t.isEmpty() ? c : t.get(k); set(q, id, n); }); }
		g.show(p, 3);
	}
	private static void set(ServerPlayer p, String id, int[] five) { Rooms.Live l = mine(p, id); if (l == null) return; if (canApply(p, l)) { RoomShoes.setToes(l.r.owner, l.r.key, five); applyPolish(l, five[0]); } each(p, id); }

	private static final Map<String, Integer> COOLDOWN = new ConcurrentHashMap<>();
	private static boolean canApply(ServerPlayer p, Rooms.Live l) {
		String id = l.r.owner + "|" + l.r.key;
		int until = COOLDOWN.getOrDefault(id, 0);
		if (Life.now < until) {
			p.sendOverlayMessage(Component.literal("Wait for " + l.info().name() + "'s polish to finish drying!").withColor(0xFFE08A));
			return false;
		}
		return true;
	}
	private static void applyPolish(Rooms.Live l, int color) {
		COOLDOWN.put(l.r.owner + "|" + l.r.key, Life.now + ShoePose.DRY + 20);
		var target = Accessories.liveTarget(l);
		if (target == null) return;
		if (!Barefoot.nails(target, color, target.getYRot())) Barefoot.redress(target);
	}

	public static boolean action(ServerPlayer p, int c) {
		if (c < CODE || c > LAST) return false;
		if (!RoomShoes.polishMenuOn() && c != CODE + 1 && c != CODE + 8) return true;
		if (!(PAGE.get(p.getUUID()) instanceof String id) || !(Rooms.liveOrVirtual(id) instanceof Rooms.Live l) || !l.r.owner.equals(p.getUUID().toString())) return true;
		int n = c - CODE;
		String owner = l.r.owner, key = l.r.key;
		if (n == 0) { hub(p, l); return true; }
		if (n == 1) { RoomShoes.setPolishLocked(owner, key, !RoomShoes.polishLocked(owner, key)); if (RoomShoes.polishMenuOn()) hub(p, l); else Laundry.page(p, l); return true; }
		if (n == 8) { String k = owner + "|" + key; if (!RoomShoes.data.kitOff.remove(k)) RoomShoes.data.kitOff.add(k); RoomShoes.dirty = true; if (RoomShoes.polishMenuOn()) hub(p, l); else Laundry.page(p, l); return true; }
		if (n == 7) { each(p, l.id); return true; }
		if (n >= 2 && n <= 6) { subPage(p, l, n); return true; }
		if (n >= 20 && n < 20 + COLOR_NAMES.length) {
			if (!canApply(p, l)) { subPage(p, l, 2); return true; }
			int rgb = COLOR_RGB[n - 20];
			RoomShoes.setPolishPublic(owner, key, rgb);
			applyPolish(l, rgb);
			subPage(p, l, 2); return true;
		}
		if (n >= 40 && n < 40 + FINISH_NAMES.length) {
			if (!canApply(p, l)) { subPage(p, l, 3); return true; }
			RoomShoes.setFinish(owner, key, n - 40);
			applyPolish(l, RoomShoes.polish(owner, key));
			subPage(p, l, 3); return true;
		}
		if (n >= 50 && n < 50 + PATTERN_NAMES.length) {
			if (!canApply(p, l)) { subPage(p, l, 4); return true; }
			RoomShoes.setPattern(owner, key, n - 50);
			applyPolish(l, RoomShoes.polish(owner, key));
			subPage(p, l, 4); return true;
		}
		if (n >= 70 && n < 75) {
			if (!canApply(p, l)) { subPage(p, l, 5); return true; }
			int bit = 1 << (n - 70);
			RoomShoes.setAccentMask(owner, key, RoomShoes.accentMask(owner, key) ^ bit);
			applyPolish(l, RoomShoes.polish(owner, key));
			subPage(p, l, 5); return true;
		}
		if (n == 75 || n == 76) {
			if (!canApply(p, l)) { subPage(p, l, 5); return true; }
			int base = RoomShoes.polish(owner, key);
			int cur = RoomShoes.second(owner, key, base);
			int idx = 0;
			if (cur != 0 && cur != base) { for (int i = 1; i < COLOR_RGB.length; i++) if (COLOR_RGB[i] == cur) { idx = i; break; } }
			int next = Math.floorMod(idx + (n == 76 ? 1 : -1), COLOR_RGB.length);
			RoomShoes.setSecond(owner, key, next == 0 ? 0 : COLOR_RGB[next]);
			applyPolish(l, base);
			subPage(p, l, 5); return true;
		}
		if (n >= 80 && n < 80 + JEWEL_NAMES.length) {
			RoomShoes.setJewel(owner, key, n - 80);
			if (Accessories.liveTarget(l) instanceof net.minecraft.world.entity.TamableAnimal t) Barefoot.redress(t);
			subPage(p, l, 6); return true;
		}
		if (n == 90) {
			RoomShoes.setBell(owner, key, !RoomShoes.bell(owner, key));
			if (Accessories.liveTarget(l) instanceof net.minecraft.world.entity.TamableAnimal t) Barefoot.redress(t);
			subPage(p, l, 6); return true;
		}
		return true;
	}
}
