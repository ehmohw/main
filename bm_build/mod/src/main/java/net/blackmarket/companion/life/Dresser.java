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
	private static String called(String key, String s) { return s.equals("cal") ? "Calendar" : s.equals("rnd") ? "Surprise me" : s.isEmpty() ? Outfits.does(key) ? "Biome" : "By itself" : s.equals("own") ? "Everyday" : s.equals("casual") ? "Casual" : Outfits.name(s); }

	static void page(ServerPlayer p, Rooms.Live l) {
		if (l == null) return;
		String name = l.info().name(), key = l.r.key, owner = l.r.owner; List<ActionButton> a = new ArrayList<>(); TamableAnimal t = Accessories.liveTarget(l);
		Accessories.at(p, l);
		if (Outfits.does(key) || casual(key)) a.add(b("Outfit: " + called(key, set(l.r)), 0xFFE08A, "What " + name + " wears, at home and out with you: left up to " + name + ", or one that stays on.", CODE + 4));
		a.add(b("Looks & colors", 0xFF9AC8, "The colors, cosmetics and forms you've found for " + name + ".", CODE + 1));
		if (Barefoot.goes(key) && RoomShoes.hasRack(owner, key)) { Laundry.at(p, l); a.add(b("Shoes & socks", 0xFFD098, "Pick a pair, the sock drawer, shoes off; and polish and anklets.", Laundry.CODE)); }   // [feet]
		a.add(b("Accessories & glasses", 0xE8C8F0, "Glasses, hats, necklaces, packs, scarves, hair accents, wristwear, shoulder buddies and charms.", Accessories.CODE + 1));
		if (Pajamas.has(key)) { boolean pj = Pajamas.yours(owner, key); a.add(b("Pajamas: " + (pj ? "on" : "off"), 0xC8B8FF, pj ? "Back into its own clothes." : "Into its pajamas, now. (It puts them on for bed by itself.)", CODE + 6)); }
		a.add(b("Automatic changes", 0x9AE0C8, "Which things " + name + " may change with the weather and the place, and which stay as you've put them.", Accessories.CODE + 60));
		a.add(b("← " + name + "'s room", 0xB0B0B0, "The room's own page.", CODE + 46));
		show(p, Component.literal(name + "'s Wardrobe").withColor(l.info().color()), List.of(new PlainMessage(Component.literal("Everything " + name + " wears. What you put on stays on, at home and out with you, unless it's one of the things that change by themselves.").withColor(0xD8D8D8), 300)), a);
	}

	/** the owner: "A.) Biome matched. B.) Calendar matched ... C.) Locked/Off (Player's Selection)": the first two, and then everything it can be locked to */
	private static void outfits(ServerPlayer p, Rooms.Live l) {
		String name = l.info().name(), key = l.r.key, now = set(l.r); boolean does = Outfits.does(key); List<ActionButton> a = new ArrayList<>();
		String[][] all = { { "", does ? "Match the biome" : "By itself", does ? "Dresses for wherever you are, and wears the everyday one where it's mild or dangerous." : name + " changes when it suits." }, { "cal", "Match the calendar", "Dresses for the season it really is, by today's date." },
			{ "rnd", "Surprise me", "At home, anything " + name + " fancies, a new one each day, whatever the weather or the date. Out with you, to match the biome." },
			{ "own", "Everyday", "What " + name + " always wore." }, { "casual", "Casual", "The clothes for home, everywhere." }, { "sp", "Spring", "" }, { "su", "Summer", "" }, { "au", "Autumn", "" }, { "wi", "Winter", "" }, { "ho", "Lounging", "Something comfortable." } };
		for (int i = 0; i < all.length; i++) {
			String s = all[i][0]; if (s.equals("cal") || s.equals("rnd") ? !does : s.equals("casual") ? !casual(key) : i > 4 && !Outfits.of(key).contains(s)) continue;
			boolean on = now.equals(s), auto = i < 3;
			a.add(b((on ? "✔ " : "") + (auto ? "" : "Lock: ") + all[i][1], on ? 0xFFE08A : auto ? 0x9AE0C8 : 0xD8E8F0, auto ? all[i][2] + (does && i < 2 ? " Some days at home, the everyday one all the same." : "") : (all[i][2].isEmpty() ? "" : all[i][2] + " ") + "Stays on, at home and out with you. Any shoes go with it.", CODE + 10 + i));
		}
		a.add(b("← Wardrobe", 0xFFD098, "Back.", CODE));
		show(p, Component.literal(name + "'s Outfit").withColor(l.info().color()), List.of(new PlainMessage(Component.literal(now.isEmpty() && !does ? name + " chooses." : now.isEmpty() ? "Matching the biome." : now.equals("rnd") ? "Anything goes, at home." : now.equals("cal") ? "Matching the calendar." : "Locked: " + called(key, now) + ".").withColor(0xD8D8D8), 300)), a);
	}
	private static final String[] ORDER = { "", "cal", "rnd", "own", "casual", "sp", "su", "au", "wi", "ho" };
	private static void wear(ServerPlayer p, Rooms.Live l, String s) {
		String key = l.r.key, owner = l.r.owner;
		boolean auto = s.isEmpty() || s.equals("cal") || s.equals("rnd");
		if (s.equals("casual") ? !casual(key) : s.equals("cal") || s.equals("rnd") ? !Outfits.does(key) : !s.isEmpty() && !s.equals("own") && !Outfits.of(key).contains(s)) return;
		if (casual(key)) { Rooms.wear(l.r, s.equals("casual") ? "on" : auto ? "" : "off"); if (key.equals("ava")) Footwear.out(owner, true); if (Rooms.LIVE.containsValue(l)) HomeWear.asked(l); }   // [feet] was: if (casual(key)) { Rooms.wear(l.r, s.equals("casual") ? "on" : auto ? "" : "off"); if (Rooms.LIVE.containsValue(l)) HomeWear.asked(l); }
		Rooms.keeps(owner, key, "clothes", !auto);
		if (!auto && Rooms.fieldMode(owner, key) == Rooms.FM_OFF || auto && !Rooms.isSmart(owner, key)) Rooms.fieldMode(owner, key, Rooms.FM_SMART);      // (out with you as well)
		if (Outfits.does(key)) Outfits.choose(owner, key, s.equals("casual") ? "own" : s);
	}

	/** (Rooms.page) what's about the room */
	static void options(ServerPlayer p, Rooms.Live l) {
		Rooms.Room r = l.r; String name = l.info().name(); List<ActionButton> a = new ArrayList<>(); int c = Rooms.CODE;
		if (Rooms.many(r)) { boolean main = Rooms.isMain(r); a.add(b(main ? "✔ Main room" : "Make this the main room", main ? 0xFFE08A : 0xD8D0B0, main ? name + " lives here, and goes to another room only when you call from its frame. Press to have " + name + " go by where you are, instead." : name + " would live here, and go to another only when called from its frame.", c + 26)); }
		boolean sign = !Quiet.why(l).isEmpty();
		a.add(b("Do Not Disturb: " + (sign ? "on" : "off"), sign ? 0xFFE3B0 : 0xD0A8A8, sign ? "Press to let visitors in again." : "No other follower calls here, and " + name + " doesn't go calling. You can come in whenever you like.", c + 8));
		a.add(b("Buttons & levers: " + (l.h.handsOff ? "hands off" : "they may"), l.h.handsOff ? 0xD0A8A8 : 0xB8E0A0, l.h.handsOff ? "Left alone. Press to let them." : "Now and then " + name + " presses one, out of curiosity. Press to stop that.", c + 9));
		a.add(b("Doors & gates: " + (l.h.shutIn ? "hands off" : "they may"), l.h.shutIn ? 0xD0A8A8 : 0xB8E0A0, l.h.shutIn ? "Shut ones are left shut. Press to let them." : name + " opens doors and fence gates to get about, and shuts the gates after. Press to stop that.", c + 24));
		if (Week.lost(p)) a.add(b("Ask for another planner", 0xFFD890, "The Weekly Planner: you haven't got it on you, or on your Rat Pack.", c + 22));
		a.add(b("← " + name + "'s room", 0xFFD098, "Back.", CODE + 46));
		show(p, Component.literal(name + "'s room: options").withColor(l.info().color()), List.of(new PlainMessage(Component.literal("How the room's run.").withColor(0xD8D8D8), 300)), a);
	}

	/** (Accessories.choices) the two that go before the rest */
	static void first(Rooms.Live l, List<ActionButton> a) {
		boolean on = Rooms.isSmart(l.r.owner, l.r.key), imm = Rooms.fieldImmersive(l.r.owner, l.r.key);
		a.add(b("Changes out with you: " + (on ? "on" : "off"), on ? 0x8AE08A : 0xD0A8A8, on ? "Press to have nothing at all change out there." : "Nothing changes out there. Press to let it, and choose which things.", CODE + 2));
		if (on) a.add(b("How: " + (imm ? "takes its time" : "at once"), imm ? 0x9AD0FF : 0xFFE08A, imm ? "Waits till you've stopped, and changes where you can see it. Press for at once." : "Changed as soon as the weather or the place has. Press to have it take its time.", CODE + 3));
	}

	static boolean action(ServerPlayer p, int c) {
		if (c < CODE || c > LAST) return false;
		Rooms.Live l = at(p); if (l == null) return true;
		int n = c - CODE; String owner = l.r.owner, key = l.r.key;
		if (n == 1) { looks = true; try { p.level().getServer().getCommands().performPrefixedCommand(p.level().getServer().createCommandSourceStack().withSuppressedOutput(), "execute as " + p.getStringUUID() + " at @s run function bm:p119/plain/" + key); } finally { looks = false; } return true; }
		if (n == 2) { Rooms.fieldMode(owner, key, Rooms.isSmart(owner, key) ? Rooms.FM_MANUAL : Rooms.FM_SMART); Accessories.choices(p, l); return true; }
		if (n == 3) { Rooms.fieldImmersive(owner, key, !Rooms.fieldImmersive(owner, key)); Accessories.choices(p, l); return true; }
		if (n == 4) { outfits(p, l); return true; }
		if (n == 6) { if (Accessories.tgtLies(l)) p.sendOverlayMessage(Component.literal(l.info().name() + " is asleep.").withColor(0xC8B090)); else Pajamas.press(p, l); page(p, l); return true; }
		if (n >= 10 && n < 10 + ORDER.length) { wear(p, l, ORDER[n - 10]); outfits(p, l); return true; }
		if (n == 45) { options(p, l); return true; }
		if (n == 46) { if (Rooms.page(p) instanceof String id) Rooms.page(p, id, l.r); return true; }
		page(p, l); return true;
	}
}
