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
 * All colors/finishes/patterns are unlocked by default for players; jewelry unlocks on first gold ingot or day 7 barefoot progression.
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
		boolean jUnlocked = RoomShoes.jewelUnlocked(l.r.owner, l.r.key);
		List<ActionButton> a = new ArrayList<>();
		Accessories.at(p, l);
		a.add(Hearts.btn(Component.literal("← Back to Accessories").withColor(0xFFD098), "Return to accessory categories.", Accessories.CODE + 1, 200));
		a.add(Hearts.btn(Component.literal("Mode: " + (locked ? "Locked" : "Dynamic")).withColor(locked ? 0xFFE08A : 0x9AD0FF),
			locked ? "Locked: keeps the exact polish & jewelry you selected." : "Dynamic: " + name + " can change polish & jewelry naturally.", CODE + 1, 200));
		a.add(Hearts.btn(Component.literal("Colors").withColor(0xFFB0D8), "Pick a base polish color.", CODE + 2, 200));
		a.add(Hearts.btn(Component.literal("Finishes").withColor(0xFFE8A0), "French tips, subtle glow, or glitter topcoat.", CODE + 3, 200));
		a.add(Hearts.btn(Component.literal("Patterns").withColor(0xC8A8FF), "Gradient, rainbow, metallic, stripes, spirals, zigzag, floral, heart, and more.", CODE + 4, 200));
		a.add(Hearts.btn(Component.literal("Toe Accents").withColor(0x8CE8FF), "Choose which individual toes get the accent color.", CODE + 5, 200));
		a.add(Hearts.btn(Component.literal("Jewelry" + (jUnlocked ? "" : " (Locked)")).withColor(jUnlocked ? 0xFFE078 : 0x888898),
			jUnlocked ? "Anklets, toe rings, and chime bells." : "Give a gold ingot or reach barefoot day 7 to unlock.", CODE + 6, 200));
		String status = "Customize " + name + "'s polish and jewelry. Mode: " + (locked ? "Locked" : "Dynamic") + ".";
		var common = new CommonDialogData(Component.literal(name + "'s Polish & Jewelry").withColor(l.info().color()),
			Optional.empty(), true, false, DialogAction.CLOSE,
			List.of(new PlainMessage(Component.literal(status).withColor(0xD8D8D8), 300)), List.of());
		p.openDialog(Holder.direct(new MultiActionDialog(common, a, Optional.of(new ActionButton(new CommonButtonData(Component.literal("Close"), 150), Optional.empty())), 2)));
	}

	private static void subPage(ServerPlayer p, Rooms.Live l, int sub) {
		SUB.put(p.getUUID(), sub);
		String name = l.info().name();
		String owner = l.r.owner, key = l.r.key;
		List<ActionButton> a = new ArrayList<>();
		a.add(Hearts.btn(Component.literal("← Back").withColor(0xFFD098), "Return to Polish & Jewelry.", CODE, 200));
		String title = name + "'s ";
		String status = "";
		if (sub == 2) {
			title += "Polish Colors";
			int cur = RoomShoes.polish(owner, key);
			for (int i = 0; i < COLOR_NAMES.length; i++) {
				boolean on = cur == COLOR_RGB[i];
				int col = COLOR_RGB[i] == 0 ? 0xD8D8D8 : COLOR_RGB[i];
				a.add(Hearts.btn(Component.literal((on ? "✔ " : "") + COLOR_NAMES[i]).withColor(col), "Set base polish color.", CODE + 20 + i, 200));
			}
			status = "Pick a base polish color (unlocked by default).";
		} else if (sub == 3) {
			title += "Finishes";
			int cur = RoomShoes.finish(owner, key);
			for (int i = 0; i < FINISH_NAMES.length; i++) {
				boolean on = cur == i;
				a.add(Hearts.btn(Component.literal((on ? "✔ " : "") + FINISH_NAMES[i]).withColor(0xFFE8A0), "Set topcoat finish.", CODE + 40 + i, 200));
			}
			status = "Pick a polish finish (works on short and grown-out nails).";
		} else if (sub == 4) {
			title += "Patterns";
			int cur = RoomShoes.pattern(owner, key);
			for (int i = 0; i < PATTERN_NAMES.length; i++) {
				boolean on = cur == i;
				a.add(Hearts.btn(Component.literal((on ? "✔ " : "") + PATTERN_NAMES[i]).withColor(0xC8A8FF), "Set nail art pattern.", CODE + 50 + i, 200));
			}
			status = "Pick a polish pattern (seasonal designs are weighted on holidays, never locked).";
		} else if (sub == 5) {
			title += "Toe Accents";
			int mask = RoomShoes.accentMask(owner, key);
			int curBase = RoomShoes.polish(owner, key);
			int curSec = RoomShoes.second(owner, key, curBase);
			String secName = "Same as Base";
			int secRgb = 0xFFE8A0;
			if (curSec != 0 && curSec != curBase) {
				for (int i = 1; i < COLOR_RGB.length; i++) if (COLOR_RGB[i] == curSec) { secName = COLOR_NAMES[i]; secRgb = COLOR_RGB[i]; break; }
			}
			a.add(Hearts.btn(Component.literal("◀ Accent Color").withColor(0xD8D8D8), "Previous accent color.", CODE + 75, 200));
			a.add(Hearts.btn(Component.literal("Accent: " + secName + " ▶").withColor(secRgb), "Next accent color (saved immediately).", CODE + 76, 200));
			for (int i = 0; i < TOE_NAMES.length; i++) {
				boolean on = (mask & (1 << i)) != 0;
				a.add(Hearts.btn(Component.literal((on ? "✔ " : "") + TOE_NAMES[i]).withColor(on ? 0x8CE8FF : 0xB8C0C8), "Toggle accent on " + TOE_NAMES[i] + ".", CODE + 70 + i, 200));
			}
			status = "Choose an accent color, then toggle which individual toes wear it.";
		} else if (sub == 6) {
			title += "Jewelry";
			boolean jUnlocked = RoomShoes.jewelUnlocked(owner, key);
			int cur = RoomShoes.jewel(owner, key);
			boolean bell = RoomShoes.bell(owner, key);
			if (!jUnlocked) {
				status = "Locked — hand " + name + " a gold ingot or reach barefoot day 7 to unlock all jewelry variants.";
			} else {
				for (int i = 0; i < JEWEL_NAMES.length; i++) {
					if (i == 7 && !key.equals("celi")) continue;
					boolean on = cur == i;
					a.add(Hearts.btn(Component.literal((on ? "✔ " : "") + JEWEL_NAMES[i]).withColor(0xFFE078), "Equip jewelry variant.", CODE + 80 + i, 200));
				}
				a.add(Hearts.btn(Component.literal((bell ? "✔ " : "") + "Anklet Chime Bell").withColor(bell ? 0xFFE888 : 0xB8B8C8), "Toggle soft step chimes.", CODE + 90, 200));
				status = "Pick any anklet or toe-ring variant.";
			}
		}
		var common = new CommonDialogData(Component.literal(title).withColor(l.info().color()),
			Optional.empty(), true, false, DialogAction.CLOSE,
			List.of(new PlainMessage(Component.literal(status).withColor(0xD8D8D8), 300)), List.of());
		p.openDialog(Holder.direct(new MultiActionDialog(common, a, Optional.of(new ActionButton(new CommonButtonData(Component.literal("Close"), 150), Optional.empty())), 2)));
	}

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
		if (!RoomShoes.polishMenuOn()) return true;
		if (!(PAGE.get(p.getUUID()) instanceof String id) || !(Rooms.LIVE.get(id) instanceof Rooms.Live l) || !l.r.owner.equals(p.getUUID().toString())) return true;
		int n = c - CODE;
		String owner = l.r.owner, key = l.r.key;
		if (n == 0) { hub(p, l); return true; }
		if (n == 1) { RoomShoes.setPolishLocked(owner, key, !RoomShoes.polishLocked(owner, key)); hub(p, l); return true; }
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
		if (n >= 80 && n < 80 + JEWEL_NAMES.length && RoomShoes.jewelUnlocked(owner, key)) {
			RoomShoes.setJewel(owner, key, n - 80);
			if (Accessories.liveTarget(l) instanceof net.minecraft.world.entity.TamableAnimal t) Barefoot.redress(t);
			subPage(p, l, 6); return true;
		}
		if (n == 90 && RoomShoes.jewelUnlocked(owner, key)) {
			RoomShoes.setBell(owner, key, !RoomShoes.bell(owner, key));
			if (Accessories.liveTarget(l) instanceof net.minecraft.world.entity.TamableAnimal t) Barefoot.redress(t);
			subPage(p, l, 6); return true;
		}
		return true;
	}
}
