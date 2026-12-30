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
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * 4.4c: WHAT CHANGES BY ITSELF, on one page. The owner: "need a way to disable all or specific conditional held items in the field (umbrellas, lanterns, etc). For accessories & outfits, need both a universal, per-category toggle and a per-follower
 * toggle. Please help me incorporate this cleanly."
 *   The page is the same one twice over: everyone's, and a follower's own. Everyone's says on or off, a kind of thing at a time. A follower's says "same as everyone" till you've made an exception of it: on, or off, whatever everyone's is.
 *   A new thing that comes and goes by itself is a line in KINDS, and asks Auto.off before it does. Never a switch of its own anywhere else.
 * Kept in Rooms.data: autoOff "owner|kind" for everyone's, keeps "kind" (an exception: off) and "+kind" (an exception: on).
 */
public final class Auto {
	private Auto() {}
	static final int EVERYONE = Dresser.CODE + 47, ONE = Dresser.CODE + 48, CLEAR = Dresser.CODE + 49, ROW = Dresser.CODE + 50;
	/** what it is, what it's called, what it means; c clothes (go by "Out with you"), h held */
	private static final String[][] KINDS = {
		{ "clothes", "Outfits", "Seasonal and location outfits.", "c" }, { "shoes", "Shoes", "Sandals in warm places, boots in snow and dangerous places.", "c" }, { "hat", "Hats", "Straw hats on beaches, beanies in snow.", "c" }, { "hair", "Hair accents", "Flowers and ribbons in spring-like places.", "c" }, { "scarf", "Scarves & cloaks", "Worn in cold places.", "c" },
		{ "back", "Backpacks", "Worn on trips.", "c" }, { "waist", "Belt charms", "Small charms worn on the belt.", "c" }, { "glasses", "Sunglasses", "Worn in sunny places.", "c" }, { "umbrella", "Umbrellas", "Held when it rains.", "h" }, { "lantern", "Lanterns", "Held in the dark: one lantern for every three followers.", "h" }, { "nights", "Special days", "Holiday costumes, and Lucky, Blood Moon and Dread outfits on those nights once found.", "n" } };
	private static final Set<UUID> ALL = new HashSet<>();                                          // (who's looking at everyone's)
	/** (ten of them end the Dresser's block; the next few are a little before it, after the outfits) */
	private static int row(int i) { return i < 10 ? ROW + i : Dresser.CODE + 33 + i; }
	static boolean kind(String s) { for (String[] k : KINDS) if (k[0].equals(s)) return true; return false; }
	/** an accessory (not clothes, nor shoes): off till it's turned on */
	static boolean accessory(String s) { return kind(s) && !s.equals("clothes") && !s.equals("shoes") && !s.equals("nights"); }
	/** (whatever comes and goes by itself) not for this one? */
	static boolean off(Life.S st, String kind) { return st.owner != null && Rooms.keeps(st.owner.getUUID().toString(), st.r.key, kind); }

	private static ActionButton b(String t, int col, String tip, int c) { return Hearts.btn(Component.literal(t).withColor(col), tip, c, 200); }
	static void page(ServerPlayer p, Rooms.Live l) {
		boolean every = l == null || ALL.contains(p.getUUID()); String me = p.getUUID().toString(), name = every ? "Everyone" : l.info().name(), key = every ? "" : l.r.key; List<ActionButton> a = new ArrayList<>();
		if (l != null) a.add(every ? b("Edit " + l.info().name() + " only →", 0x9AD0FF, "Give " + l.info().name() + " settings that differ from your other followers.", ONE) : b("Edit all followers →", 0x9AD0FF, "Change the defaults that every follower uses.", EVERYONE));
		boolean out = every ? Rooms.smartAll(me) : Rooms.isSmart(me, key);
		a.add(b("Change clothes while traveling: " + (out ? "On" : "Off"), out ? 0x8AE08A : 0xD0A8A8, out ? "Clothes and accessories change to suit the weather and the place. Click to turn this off." : "Clothes and accessories stay the same while traveling. Click to let them change.", Dresser.CODE + 2));
		for (int i = 0; i < KINDS.length; i++) {
			String[] k = KINDS[i];
			if (k[3].equals("c") && !out || !every && (k[0].equals("shoes") && !Barefoot.goes(key) || k[0].equals("nights") && !Outfits.does(key) || k[0].equals("clothes") && !HomeWear.has(key) && !Outfits.does(key) || k[0].equals("umbrella") && !Moments.umbrellas(key))) continue;
			boolean off = every ? Rooms.autoOff(me, k[0]) : Rooms.keeps(me, key, k[0]); int own = every ? 0 : Rooms.own(me, key, k[0]);
			a.add(b(k[1] + ": " + (every || own != 0 ? off ? "Off" : "On" : "Default (" + (off ? "Off" : "On") + ")"), off ? 0xD0A8A8 : own != 0 ? 0xFFE08A : 0x8AE08A, k[2] + (every ? " Click to turn " + (off ? "on" : "off") + " for all followers." : own == 0 ? " Using your setting for all followers. Click to change it for " + name + " only." : off ? " Off for " + name + ". Click to use the default again." : " On for " + name + ". Click to turn off for " + name + "."), row(i)));
		}
		if (!every && out) { boolean imm = Rooms.fieldImmersive(me, key); a.add(b("Changing speed: " + (imm ? "Natural" : "Instant"), imm ? 0x9AD0FF : 0xFFE08A, imm ? "Waits until you stop moving, then plays a changing animation. Click for Instant." : "Changes right away, with no animation. Click for Natural.", Dresser.CODE + 3)); }
		int ex = every ? Rooms.exceptions(me) : 0; if (ex > 0) a.add(b("Reset " + ex + " custom setting" + (ex == 1 ? "" : "s"), 0xFFD098, "Some followers have their own settings. Click to make them all use this page.", CLEAR));
		if (l != null) a.add(b("← Wardrobe", 0xFFD098, "Go back to the wardrobe.", Dresser.CODE));
		p.openDialog(Holder.direct(new MultiActionDialog(new CommonDialogData(Component.literal(every ? "Automatic Changes: All Followers" : name + "'s Automatic Changes").withColor(every ? 0xFFE08A : l.info().color()), Optional.empty(), true, false, DialogAction.CLOSE,
			List.of(new PlainMessage(Component.literal(every ? "Choose what your followers may change on their own. These are the defaults for every follower." : "Choose what " + name + " may change on their own. \"Default\" uses your setting for all followers.").withColor(0xD8D8D8), 300)), List.of()),
			a, Optional.of(new ActionButton(new CommonButtonData(Component.literal("Close"), 150), Optional.empty())), 2)));
	}

	/** (Dresser.action) l: whose wardrobe it was opened from, if any */
	static boolean action(ServerPlayer p, Rooms.Live l, int c) {
		String me = p.getUUID().toString();
		if (c == EVERYONE) { ALL.add(p.getUUID()); page(p, l); return true; }
		if (c == ONE) { ALL.remove(p.getUUID()); page(p, l); return true; }
		boolean every = l == null || ALL.contains(p.getUUID());
		if (c == CLEAR) { Rooms.clearExceptions(me); done(); page(p, l); return true; }
		if (c == Dresser.CODE + 2) { if (every) Rooms.smartAll(me, !Rooms.smartAll(me)); else Rooms.fieldMode(me, l.r.key, Rooms.isSmart(me, l.r.key) ? Rooms.FM_MANUAL : Rooms.FM_SMART); done(); page(p, l); return true; }
		if (c == Dresser.CODE + 3 && l != null) { Rooms.fieldImmersive(me, l.r.key, !Rooms.fieldImmersive(me, l.r.key)); page(p, l); return true; }
		int i = -1; for (int j = 0; j < KINDS.length; j++) if (row(j) == c) i = j; if (i < 0) return false;
		String k = KINDS[i][0];
		if (every) Rooms.autoOff(me, k, !Rooms.autoOff(me, k)); else { int o = Rooms.own(me, l.r.key, k); Rooms.own(me, l.r.key, k, o == 0 ? Rooms.autoOff(me, k) ? 1 : -1 : o == 1 ? -1 : 0); }
		if (k.equals("shoes")) for (Rooms.Room r : List.copyOf(Rooms.rooms())) if (r.owner.equals(me) && (every || r.key.equals(l.r.key)) && RoomShoes.hasRack(me, r.key) && !Barefoot.barefooter(r.key) && RoomShoes.footLocked(me, r.key) != Rooms.keeps(me, r.key, k) && Rooms.liveOrVirtual(Rooms.idOf(r)) instanceof Rooms.Live q) RoomShoes.toggleFootLock(q);   // [feet]
		done(); page(p, l); return true;
	}
	/** (opened from a follower's own wardrobe: its own) */
	static void open(ServerPlayer p, Rooms.Live l) { ALL.remove(p.getUUID()); page(p, l); }
	private static void done() { Accessories.fresh(); }
}
