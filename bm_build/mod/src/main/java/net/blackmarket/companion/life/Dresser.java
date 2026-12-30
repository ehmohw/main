package net.blackmarket.companion.life;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.dialog.CommonButtonData;
import net.minecraft.server.dialog.CommonDialogData;
import net.minecraft.server.dialog.DialogAction;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.server.dialog.body.DialogBody;
import net.minecraft.server.dialog.body.PlainMessage;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.TamableAnimal;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 4.4b, the owner: "move forward with Menu clean ups". ONE WARDROBE: everything a follower wears, on one page, whether you came from the wheel, its own item, its room's frame or the Room Directory. It had been a page in the pack, a hub of
 * accessories, a drawer of shoes and socks, and five more switches down the side of the frame's page, two of which did the same thing.
 *   Outfit      by itself, or one that stays (it's at home and out alike: no more "casual wear", "field outfit" and "day clothes")
 *   Changes     one page, one switch for each kind of thing: by itself, or as you put it. (Shoes: at home too, which was a lock of its own)
 *   Options     what's about the room and not about them (Rooms.page), on a page behind it
 * Codes 100320-100379, answered through Rooms.action.
 */
public final class Dresser {
	private Dresser() {}
	static final int CODE = 100320, LAST = 100379, OPTIONS = CODE + 45;
	private static boolean looks;                                                                   // (the pack's own page of colors and dresses, asked for from here)

	private static ActionButton b(String t, int col, String tip, int c) { return Hearts.btn(Component.literal(t).withColor(col), tip, c, 200); }
	private static void show(ServerPlayer p, Component title, List<DialogBody> body, List<ActionButton> a) {
		p.openDialog(Holder.direct(new MultiActionDialog(new CommonDialogData(title, Optional.empty(), true, false, DialogAction.CLOSE, body, List.of()), a, Optional.of(new ActionButton(new CommonButtonData(Component.literal("Close"), 150), Optional.empty())), 2)));
	}
	private static Rooms.Live at(ServerPlayer p) { return Rooms.page(p) instanceof String id && Rooms.liveOrVirtual(id) instanceof Rooms.Live l && l.r.owner.equals(p.getUUID().toString()) ? l : null; }

	/** (CallFunctionMixin) the pack's wardrobe, opened from anywhere: this one, if that follower has a room. True: it's seen to */
	public static boolean instead(ServerPlayer p, String key) {
		if (key.equals("axiom") && !Axiom.more) { Axiom.wardrobe(p); return true; }                    // (7.0: his skins first, and the rest of it behind a button)
		if (Classic.has(key) && !key.equals("axiom") && !Classic.more) { Classic.wardrobe(p, key); return true; }                    // (7.1: how they look first)
		if (looks) return false;
		String me = p.getUUID().toString(); Rooms.Room best = null;
		for (Rooms.Room r : Rooms.rooms()) if (r.owner.equals(me) && r.key.equals(key) && (best == null || Rooms.idOf(r) instanceof String i && Rooms.LIVE.containsKey(i))) best = r;
		if (best == null || !(Rooms.idOf(best) instanceof String id)) return false;
		Rooms.at(p, id); page(p, Rooms.liveOrVirtual(id)); return true;
	}

	private static boolean casual(String key) { return HomeWear.has(key) || Rooms.CASUAL.contains(key); }
	/** what it's set to: "" by itself, own, casual, or a season's */
	private static String set(Rooms.Room r) {
		String o = Rooms.outfit(r.owner, r.key), w = Rooms.wear(r.owner, r.key);
		if (!o.isEmpty() && !o.equals("own")) return o;
		return w.equals("on") ? "casual" : o.equals("own") || w.equals("off") ? "own" : "";
	}
	private static String called(String key, String s) { return s.equals("cal") ? "Calendar" : s.equals("rnd") ? "Random" : s.isEmpty() ? Outfits.seasons(key) ? "Biome" : "Automatic" : s.equals("own") ? "Everyday" : s.equals("casual") ? "Casual" : Outfits.name(s); }

	static void page(ServerPlayer p, Rooms.Live l) {
		if (l == null) return;
		String name = l.info().name(), key = l.r.key, owner = l.r.owner; List<ActionButton> a = new ArrayList<>(); TamableAnimal t = Accessories.liveTarget(l);
		Accessories.at(p, l);
		if (Outfits.does(key) || casual(key) || Looks.any(key, 'o') || Looks.any(key, 'c')) a.add(b("Outfit: " + called(key, set(l.r)), 0xFFE08A, "Choose what " + name + " wears, or let " + name + " match the biome or the calendar.", CODE + 4));
		if (Barefoot.goes(key) && RoomShoes.hasRack(owner, key)) { Laundry.at(p, l); a.add(b("Shoes & socks", 0xFFD098, "Shoes, socks, nail polish and anklets.", Laundry.CODE)); }   // [feet]
		a.add(b("Accessories & glasses", 0xE8C8F0, "Glasses, hats, necklaces, backpacks, scarves, hair accents, wristwear, shoulder buddies and belt charms.", Accessories.CODE + 1));
		if (Pajamas.has(key)) { boolean pj = Pajamas.yours(owner, key); a.add(b("Pajamas: " + (pj ? "On" : "Off"), 0xC8B8FF, pj ? "Click to change back into regular clothes." : "Click to put pajamas on now. " + name + " also changes into them at bedtime.", CODE + 6)); }
		a.add(b("Automatic changes", 0x9AE0C8, "Choose which clothes and held items may change with the weather and the place.", CODE + 5));
		a.add(b("← " + name + "'s room", 0xB0B0B0, "Go to " + name + "'s room menu.", CODE + 46));
		show(p, Component.literal(name + "'s Wardrobe").withColor(l.info().color()), List.of(new PlainMessage(Component.literal("Choose what " + name + " wears, at home and while traveling with you.").withColor(0xD8D8D8), 300)), a);
	}

	/** the owner: "A.) Biome matched. B.) Calendar matched ... C.) Locked/Off (Player's Selection)": the first two, and then everything it can be locked to */
	static void outfits(ServerPlayer p, Rooms.Live l) {
		String name = l.info().name(), key = l.r.key, now = set(l.r); boolean does = Outfits.seasons(key); List<ActionButton> a = new ArrayList<>();
		String[][] all = { { "", does ? "Match the biome" : name + " decides", does ? "Wears an outfit that suits the biome you're in. Wears the everyday outfit in mild or dangerous places." : name + " decides when to change." }, { "cal", "Match the calendar", "Wears an outfit for the current real-world season." },
			{ "rnd", "Random", "Wears a random outfit each day at home. Matches the biome while traveling." },
			{ "own", "Everyday", name + "'s original outfit." }, { "casual", "Casual", name + "'s casual clothes." }, { "sp", "Spring", "" }, { "su", "Summer", "" }, { "au", "Autumn", "" }, { "wi", "Winter", "" }, { "ho", "Lounging", "Comfortable clothes for home." }, { "ne", "Nether", "" }, { "en", "End", "" }, { "hl", "Hollow", "" }, { "he", "Heist", "" }, { "cv", "Caving", "" }, { "lu", "Lucky", "" }, { "bl", "Blood Moon", "" }, { "do", "Donadian", "" }, { "vo", "Vorn", "" }, { "dr", "Dread", "" }, { "hy", "Holy", "" }, { "ws", "Western", "" }, { "hw", "Spooky", "" }, { "sc", "Sculk", "" }, { "ar", "Aurora", "" }, { "ex", "Explorer", "" }, { "ro", "Royal", "" }, { "qu", "Queen's Gown", "" }, { "pd", "Plague Doctor", "" }, { "st", "Steampunk", "" }, { "pi", "Pirate", "" }, { "mu", "Mushroom", "" }, { "at", "Athletic", "Worn on its own for games outside." }, { "co", "Cool", "Comes with sunglasses." }, { "xm", "Christmas", "Worn on its own on December 24 and 25." }, { "ea", "Easter", "Worn on its own on Easter Sunday." }, { "tg", "Thanksgiving", "Worn on its own on Thanksgiving Day." }, { "va", "Valentine's", "Worn on its own on February 14." }, { "ha", "Halloween", "Worn on its own on October 31." }, { "rt", "Retro Hero", "Found by traveling with the Glitch." }, { "rp", "Adventuring Party", "Found by traveling with the Glitch." }, { "gz", "Ghost Maze", "Found by traveling with the Glitch." }, { "g4", "Four-Shade", "Found by traveling with the Glitch." }, { "bk", "Black Market", "" } };
		for (int i = 0; i < all.length; i++) {
			String s = all[i][0]; if (s.equals("cal") ? !does : s.equals("rnd") ? !does && Outfits.found(l.r.owner, key).isEmpty() : s.equals("casual") ? !casual(key) : i > 4 && !Outfits.wears(l.r.owner, key, s)) continue;
			boolean on = now.equals(s), auto = i < 3;
			a.add(b((on ? "✔ " : "") + (auto ? "" : "Lock: ") + all[i][1], on ? 0xFFE08A : auto ? 0x9AE0C8 : 0xD8E8F0, auto ? all[i][2] + (does && i < 2 ? " Still wears the everyday outfit at home on some days." : "") : (all[i][2].isEmpty() ? "" : all[i][2] + " ") + "Always wears this, at home and while traveling. Shoes can still be changed.", code(i)));
		}
		Looks.rows(p, key, 'o', a);
		if (Looks.any(key, 'c')) a.add(b("Everyday colors →", 0xFF9AC8, "Color variants for the Everyday outfit, from heists and the Tailor.", Looks.COLORS));
		a.add(b("← Wardrobe", 0xFFD098, "Go back to the wardrobe.", CODE));
		show(p, Component.literal(name + "'s Outfit").withColor(l.info().color()), List.of(new PlainMessage(Component.literal("Current setting: " + (now.isEmpty() || now.equals("cal") || now.equals("rnd") ? "" : "Locked to ") + called(key, now) + ".").withColor(0xD8D8D8), 300)), a);
	}
	private static final String[] ORDER = { "", "cal", "rnd", "own", "casual", "sp", "su", "au", "wi", "ho", "ne", "en", "hl", "he", "cv", "lu", "bl", "do", "vo", "dr", "hy", "ws", "hw", "sc", "ar", "ex", "ro", "qu", "pd", "st", "pi", "mu", "at", "co", "xm", "ea", "tg", "va", "ha", "rt", "rp", "gz", "g4", "bk" };
	/** its button: the first thirty-two are after the page's own, the rest in a block of theirs (100640-100699) */
	private static int code(int i) { return i < 32 ? CODE + 10 + i : 100640 + i - 32; }
	static void wear(ServerPlayer p, Rooms.Live l, String s) {
		String key = l.r.key, owner = l.r.owner;
		boolean auto = s.isEmpty() || s.equals("cal") || s.equals("rnd");
		if (s.equals("casual") ? !casual(key) : s.equals("cal") ? !Outfits.seasons(key) : s.equals("rnd") ? !Outfits.does(key) : !s.isEmpty() && !s.equals("own") && !Outfits.wears(owner, key, s)) return;
		if (casual(key)) { Rooms.wear(l.r, s.equals("casual") ? "on" : auto ? "" : "off"); if (key.equals("ava")) Footwear.out(owner, true); if (Rooms.LIVE.containsValue(l)) HomeWear.asked(l); }   // [feet] was: if (casual(key)) { Rooms.wear(l.r, s.equals("casual") ? "on" : auto ? "" : "off"); if (Rooms.LIVE.containsValue(l)) HomeWear.asked(l); }
		Rooms.own(owner, key, "clothes", auto ? Rooms.autoOff(owner, "clothes") ? 1 : 0 : -1);
		if (!auto && Rooms.fieldMode(owner, key) == Rooms.FM_OFF || auto && !Rooms.isSmart(owner, key)) Rooms.fieldMode(owner, key, Rooms.FM_SMART);      // (out with you as well)
		if (Outfits.does(key)) Outfits.choose(owner, key, s.equals("casual") ? "own" : s);
	}

	/** (Rooms.page) what's about the room */
	static void options(ServerPlayer p, Rooms.Live l) {
		Rooms.Room r = l.r; String name = l.info().name(); List<ActionButton> a = new ArrayList<>(); int c = Rooms.CODE;
		if (Rooms.many(r)) { boolean main = Rooms.isMain(r); a.add(b(main ? "✔ Main room" : "Make this the main room", main ? 0xFFE08A : 0xD8D0B0, main ? name + " lives in this room unless you call them to another one. Click to let " + name + " move to whichever room is nearest you." : "Click to have " + name + " live in this room.", c + 26)); }
		boolean sign = !Quiet.why(l).isEmpty();
		a.add(b("Do Not Disturb: " + (sign ? "On" : "Off"), sign ? 0xFFE3B0 : 0xD0A8A8, sign ? "" + name + " stays in this room, with no visitors. Click to end it." : "Click to keep " + name + " in this room, with no visitors, visits or trips outside. You can always come in.", c + 8));
		a.add(b("Use buttons & levers: " + (l.h.handsOff ? "Off" : "On"), l.h.handsOff ? 0xD0A8A8 : 0xB8E0A0, l.h.handsOff ? name + " leaves buttons and levers alone. Click to allow it." : name + " sometimes plays with buttons and levers in this room. Click to stop this.", c + 9));
		if (Dangers.has(r.key, "ot.go")) a.add(b("Play outside: " + (l.h.inside ? "Off" : "On"), l.h.inside ? 0xD0A8A8 : 0xB8E0A0, l.h.inside ? name + " stays indoors. Click to let " + name + " go out." : name + " may go out by day to play, read or nap near home. They come back on their own. Click to keep " + name + " indoors.", CODE + 44));
		a.add(b("Open doors & gates: " + (l.h.shutIn ? "Off" : "On"), l.h.shutIn ? 0xD0A8A8 : 0xB8E0A0, l.h.shutIn ? name + " leaves closed doors and gates closed. Click to allow opening them." : name + " opens doors and gates to get around, and closes gates afterward. Click to stop this.", c + 24));
		if (Week.lost(p)) a.add(b("Replace lost Weekly Planner", 0xFFD890, "You don't have a Weekly Planner on you or in your Rat Pack. Click to get a new one.", c + 22));
		a.add(b("← " + name + "'s room", 0xFFD098, "Go back to the room menu.", CODE + 46));
		show(p, Component.literal(name + "'s Room Options").withColor(l.info().color()), List.of(new PlainMessage(Component.literal("Settings for this room.").withColor(0xD8D8D8), 300)), a);
	}

	static boolean action(ServerPlayer p, int c) {
		if (c >= Looks.CODE && c <= Looks.LAST) { Duo.later(1, () -> Looks.action(p, at(p), c)); return true; }      // (4.4e: the pack is asked what's been found, and inside a command it only answers once that's over)
		if ((c < CODE || c > LAST) && (c < 100640 || c > 100699)) return false;
		Rooms.Live l = at(p);
		if (Auto.action(p, l, c)) return true;
		if (l == null) return true;
		int n = c - CODE; String owner = l.r.owner, key = l.r.key;
		if (n == 1) { looks = true; try { p.level().getServer().getCommands().performPrefixedCommand(p.level().getServer().createCommandSourceStack().withSuppressedOutput(), "execute as " + p.getStringUUID() + " at @s run function bm:p119/plain/" + key); } finally { looks = false; } return true; }
		if (n == 4) { Duo.later(1, () -> outfits(p, l)); return true; }
		if (n == 5) { Auto.open(p, l); return true; }
		if (n == 6) { if (Accessories.tgtLies(l)) p.sendOverlayMessage(Component.literal(l.info().name() + " is asleep.").withColor(0xC8B090)); else Pajamas.press(p, l); page(p, l); return true; }
		int k = c >= 100640 ? c - 100640 + 32 : n >= 10 && n < 42 ? n - 10 : -1;
		if (k >= 0 && k < ORDER.length) { wear(p, l, ORDER[k]); Duo.later(1, () -> outfits(p, l)); return true; }
		if (n == 44) { l.h.inside = !l.h.inside; Rooms.dirty = true; options(p, l); return true; }
		if (n == 45) { options(p, l); return true; }
		if (n == 46) { if (Rooms.page(p) instanceof String id) Rooms.page(p, id, l.r); return true; }
		page(p, l); return true;
	}
}
