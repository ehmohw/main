package net.blackmarket.venues;

import net.blackmarket.companion.ui.Page;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.dialog.CommonButtonData;
import net.minecraft.server.dialog.CommonDialogData;
import net.minecraft.server.dialog.DialogAction;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.server.dialog.action.StaticAction;
import net.minecraft.server.dialog.body.DialogBody;
import net.minecraft.server.dialog.body.PlainMessage;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** The venues' pages. What their buttons do is ui/Page's to keep (5.7: they were commands). */
public final class VenueMenu {
	private VenueMenu() {}

	/** (the Room Directory's button) */
	public static final int CODE = Page.VENUES;
	private static List<java.util.function.Consumer<ServerPlayer>> now = new ArrayList<>();
	private static void fresh(ServerPlayer p) { now = Page.open(p); }
	/** (Rooms.action) */
	public static boolean action(ServerPlayer p, int c) { if (c == CODE) { openList(p); return true; } return Page.action(p, c); }
	private static ActionButton btn(String text, int color, String tip, int width, java.util.function.Consumer<ServerPlayer> does) {
		int c = Page.CODE + Math.min(now.size(), Page.LAST - Page.CODE); now.add(does);
		return new ActionButton(new CommonButtonData(Component.literal(text).withColor(color), Optional.of(Component.literal(tip).withColor(0xAAAAAA)), width), Optional.of(new StaticAction(new ClickEvent.RunCommand("/trigger bm.act set " + c))));
	}
	private static java.util.function.Consumer<ServerPlayer> with(String id, java.util.function.BiConsumer<ServerPlayer, VenueData.Venue> f) { return p -> { VenueData.Venue v = VenueData.get().venues.get(id); if (v == null) openList(p); else f.accept(p, v); }; }

	public static void openList(ServerPlayer p) {
		fresh(p);
		List<VenueData.Venue> all = Venues.venuesFor(p);
		List<DialogBody> body = new ArrayList<>();
		if (all.isEmpty()) {
			body.add(new PlainMessage(Component.literal("No official venues designated yet! Place a renamed item inside an item frame (e.g. \"Café\", \"Tavern\", \"Shop\", \"Market Stall\", \"Mine\", \"Lumber\", \"Quarry\", \"Church\", \"Bathroom\", \"Kitchen\", \"Library\", or \"Town Centerpiece\") and right-click it.").withColor(0xD8D8D8), 320));
		} else {
			body.add(new PlainMessage(Component.literal("Official Town Venues (" + all.size() + ") — click any venue to manage it.").withColor(0xD8D8D8), 320));
		}
		List<ActionButton> btns = new ArrayList<>();
		btns.add(btn("Town coins", 0xFFE08A, "What each follower has earned, and what's gone on lately.", 210, VenueMenu::openWallet));
		for (int i = 0; i < all.size() && i < 36; i++) {
			VenueData.Venue v = all.get(i);
			String tag = v.parentId != null ? " (sub-room)" : (v.open ? "" : " (closed)");
			btns.add(btn(v.name.equalsIgnoreCase(v.kind().label) ? v.name + tag : v.name + " (" + v.kind().label + ")" + tag, v.kind().color, "Click to manage it. It's at " + v.x + ", " + v.y + ", " + v.z + ".", 210, with(v.id, VenueMenu::openVenue)));
		}
		CommonDialogData common = new CommonDialogData(Component.literal("Town Venues").withColor(0xFFE08A), Optional.empty(), true, false, DialogAction.CLOSE, body, List.of());
		p.openDialog(Holder.direct(new MultiActionDialog(common, btns, Optional.of(new ActionButton(new CommonButtonData(Component.literal("Close"), 150), Optional.empty())), 2)));
	}

	public static void openVenue(ServerPlayer p, VenueData.Venue v) {
		fresh(p);
		List<VenueData.Venue> all = Venues.venuesFor(p);
		int idx = all.indexOf(v);
		List<DialogBody> body = new ArrayList<>();
		body.add(new PlainMessage(Component.literal(v.kind().label + "  •  " + (v.open ? "Open" : "Closed") + (v.parentId != null ? "  •  Nested Sub-Room" : "") + (v.kind().openAir ? "  •  Open-Air" : v.enclosed ? "  •  Enclosed" : "  •  Needs Roof")).withColor(v.kind().color), 320));
		body.add(new PlainMessage(Component.literal("Location: " + v.x + ", " + v.y + ", " + v.z + "   |   Coin Box: " + v.coinBox + "c").withColor(0xC0C0C0), 320));
		if (!v.features.isEmpty()) {
			body.add(new PlainMessage(Component.literal("Detected: " + String.join(", ", v.features)).withColor(0x9AD0FF), 320));
		}
		if (v.kind() == VenueData.Type.BATHROOM) {
			int occ = Venues.occupiedCount(v.id);
			body.add(new PlainMessage(Component.literal("Stalls: " + occ + " / " + v.stalls + " occupied" + (Venues.isBathroomFull(v) ? " (Full!)" : "")).withColor(Venues.isBathroomFull(v) ? 0xFF9888 : 0x8AE08A), 320));
		}
		if (v.kind().isWorkStation()) {
			body.add(new PlainMessage(Component.literal("Queued unloaded deposits: " + v.queuedShifts + "/" + WorkStations.MAX_QUEUED_SHIFTS + "  •  Hard limit: " + WorkStations.MAX_WORK_DAYS_PER_WEEK + " work days/week per follower").withColor(0xFFE08A), 320));
			if (!v.workDays.isEmpty()) {
				StringBuilder sb = new StringBuilder("Schedule: ");
				for (var e : v.workDays.entrySet()) {
					sb.append(Economy.capitalize(e.getKey())).append(" [");
					List<String> ds = new ArrayList<>();
					for (int d : e.getValue()) if (d >= 0 && d < 7) ds.add(WorkStations.DAYS[d]);
					sb.append(String.join(",", ds)).append("]  ");
				}
				body.add(new PlainMessage(Component.literal(sb.toString().trim()).withColor(0xB8E0A0), 320));
			}
		}
		List<VenueData.Venue> subs = Venues.subRoomsOf(v.id);
		if (!subs.isEmpty()) {
			List<String> names = new ArrayList<>();
			for (VenueData.Venue sv : subs) names.add(sv.kind().label + ": " + sv.name);
			body.add(new PlainMessage(Component.literal("Sub-rooms: " + String.join(", ", names)).withColor(0xE8C8F0), 320));
		}

		List<ActionButton> btns = new ArrayList<>();
		btns.add(btn("Back to all venues", 0xFFD098, "Go back to the list.", 190, VenueMenu::openList));
		if (idx >= 0) {
			btns.add(btn(v.open ? "Doors: Open" : "Doors: Closed", v.open ? 0x8AE08A : 0xE0A0A0, v.open ? "Followers can come by. Click to close it." : "Nobody comes by. Click to open it.", 190, with(v.id, (q, w) -> { w.open = !w.open; VenueData.dirty = true; openVenue(q, w); })));
			if (v.kind() == VenueData.Type.CAFE || v.kind() == VenueData.Type.TAVERN || v.kind() == VenueData.Type.FLORIST || v.kind() == VenueData.Type.SPA) {
				btns.add(btn("Leave a tip (1 Token)", 0xFFE08A, "Gives whoever works here 5 town coins.", 190, with(v.id, (q, w) -> { Economy.tipVenue(q, w); openVenue(q, w); })));
			}
			if (v.kind() == VenueData.Type.CHURCH) {
				btns.add(btn("Donate (1 Token)", 0xFFF0C0, "Puts 6 town coins in the community box.", 190, with(v.id, (q, w) -> { Economy.donateChurch(q, w); openVenue(q, w); })));
			}
			if (v.kind() == VenueData.Type.MUSEUM) {
				body.add(new PlainMessage(Component.literal("Every block of glass within 8 blocks is a case for one of Fishy's replicas (" + net.blackmarket.companion.life.Museum.count(p.level().getServer()) + " found). Show him rare things to fill them.").withColor(0xD8D8D8), 320));
				btns.add(btn("On display: " + net.blackmarket.companion.life.Museum.showing(v), 0xFFB45A, "Click for the next wing.", 190, with(v.id, (q, w) -> { net.blackmarket.companion.life.Museum.next(w); openVenue(q, w); })));
				btns.add(btn("The collection", 0xFFCF40, "Every exhibit there is, who found it, and hints for the rest.", 190, q -> net.blackmarket.companion.life.Museum.pages(q)));
			}
			if (v.kind() == VenueData.Type.CENTERPIECE) {
				btns.add(btn("Celebrate", 0xFF9AC8, "Everyone who's here gathers round and cheers.", 190, with(v.id, Centerpiece::celebrate)));
			}
			if (v.kind() == VenueData.Type.STAGE) {
				btns.add(btn("Concerts", 0xD89CFF, "Emma and the Gems, live: start a show, or choose who plays.", 190, with(v.id, net.blackmarket.companion.life.Concert::page)));
			}
			if (v.kind().isShop()) {
				btns.add(btn("Buy something", 0x8AE08A, "Building and food supplies, for Tokens, Medallions or Trophies.", 190, with(v.id, VenueMenu::openShop)));
			}
			if (v.kind().isWorkStation()) {
				btns.add(btn("Work days", 0x9AD0FF, "Choose who works here, and when. Three days a week each, at most.", 190, with(v.id, VenueMenu::openSchedule)));
			}
		}
		CommonDialogData common = new CommonDialogData(Component.literal(v.name).withColor(v.kind().color), Optional.empty(), true, false, DialogAction.CLOSE, body, List.of());
		p.openDialog(Holder.direct(new MultiActionDialog(common, btns, Optional.of(new ActionButton(new CommonButtonData(Component.literal("Close"), 150), Optional.empty())), 2)));
	}

	private static java.util.function.Consumer<ServerPlayer> buy(String id, int i) { return with(id, (q, w) -> { Economy.buyOffer(q, w, i); openShop(q, w); }); }
	public static void openShop(ServerPlayer p, VenueData.Venue v) {
		fresh(p);
		int tok = Economy.countCurrency(p, "token");
		int med = Economy.countCurrency(p, "medallion");
		int tro = Economy.countCurrency(p, "trophy");
		List<DialogBody> body = List.of(
			new PlainMessage(Component.literal("Your currency: " + tok + " Tokens  •  " + med + " Medallions  •  " + tro + " Trophies").withColor(0xFFE08A), 320),
			new PlainMessage(Component.literal("What the followers have to spare.").withColor(0xC0C0C0), 320)
		);
		List<ActionButton> btns = new ArrayList<>();
		btns.add(btn("Back to " + v.name, 0xFFD098, "Go back to its page.", 200, with(v.id, VenueMenu::openVenue)));
		for (int i = 0; i < Economy.SHOP_OFFERS.size(); i++) {
			Economy.Offer o = Economy.SHOP_OFFERS.get(i);
			btns.add(btn(o.label() + " (" + o.cost() + " " + o.currencyLabel() + ")", o.color(), "Click to buy " + o.label() + ".", 200, buy(v.id, i)));
		}
		CommonDialogData common = new CommonDialogData(Component.literal(v.name + ": Shop").withColor(0x8AE08A), Optional.empty(), true, false, DialogAction.CLOSE, body, List.of());
		p.openDialog(Holder.direct(new MultiActionDialog(common, btns, Optional.of(new ActionButton(new CommonButtonData(Component.literal("Close"), 150), Optional.empty())), 2)));
	}

	public static void openSchedule(ServerPlayer p, VenueData.Venue v) {
		fresh(p);
		List<DialogBody> body = new ArrayList<>();
		body.add(new PlainMessage(Component.literal("Click a day to put someone on, or take them off. Three days a week each, at most.").withColor(0xFFE08A), 320));
		List<String> who = net.blackmarket.companion.life.Townsfolk.workers(p);
		List<ActionButton> btns = new ArrayList<>();
		for (String fk : who) {
			int n = WorkStations.assignedDaysCount(v.owner, fk);
			String nm = net.blackmarket.companion.life.Townsfolk.name(fk);
			for (int d = 0; d < 7; d++) {
				boolean mine = v.workDays.getOrDefault(fk, java.util.Collections.emptySet()).contains(d); int day = d;
				btns.add(btn((d == 0 ? nm + " " : "") + WorkStations.DAYS[d], mine ? 0x8AE08A : n >= WorkStations.MAX_WORK_DAYS_PER_WEEK ? 0x808890 : 0xC8D0D8, nm + ", " + WorkStations.DAYS[d] + ": " + (mine ? "Working. Click to give them the day off." : n >= WorkStations.MAX_WORK_DAYS_PER_WEEK ? "They have their three days already." : "Off. Click to have them work."), d == 0 ? 110 : 38,
					with(v.id, (q, w) -> { String m = WorkStations.toggleWorkDay(q, w, fk, day); q.sendOverlayMessage(Component.literal(m).withColor(0xFFE08A)); openSchedule(q, w); })));
			}
		}
		btns.add(btn("Back to " + v.name, 0xFFD098, "Go back to its page.", 110, with(v.id, VenueMenu::openVenue)));
		CommonDialogData common = new CommonDialogData(Component.literal(v.name + ": Work days").withColor(0x9AD0FF), Optional.empty(), true, false, DialogAction.CLOSE, body, List.of());
		p.openDialog(Holder.direct(new MultiActionDialog(common, btns, Optional.of(new ActionButton(new CommonButtonData(Component.literal("Close"), 150), Optional.empty())), 7)));
	}

	public static void openWallet(ServerPlayer p) {
		fresh(p);
		String owner = p.getUUID().toString();
		List<DialogBody> body = new ArrayList<>();
		body.add(new PlainMessage(Component.literal("Town Coin Wallets").withColor(0xFFE08A), 320));
		boolean any = false;
		for (var e : VenueData.get().wallets.entrySet()) {
			if (!e.getKey().startsWith(owner + "|")) continue;
			String fk = e.getKey().substring(owner.length() + 1);
			body.add(new PlainMessage(Component.literal(Economy.capitalize(fk) + ": " + e.getValue() + " Town Coins").withColor(0x8AE08A), 320));
			any = true;
		}
		if (!any) body.add(new PlainMessage(Component.literal("No coins earned yet — assign a work shift or visit a café/shop!").withColor(0xAAAAAA), 320));
		body.add(new PlainMessage(Component.literal("Recent Ledger:").withColor(0xFFD098), 320));
		List<VenueData.LedgerEntry> led = VenueData.get().ledger;
		for (int i = 0; i < Math.min(8, led.size()); i++) {
			VenueData.LedgerEntry le = led.get(i);
			String d = le.delta == 0 ? "" : (le.delta > 0 ? " (+" + le.delta + "c)" : " (" + le.delta + "c)");
			body.add(new PlainMessage(Component.literal("• " + le.text + d).withColor(le.delta > 0 ? 0xB8E0A0 : le.delta < 0 ? 0xFFAAAA : 0xD0D0D0), 320));
		}
		List<ActionButton> btns = List.of(btn("Back to all venues", 0xFFD098, "Go back to the list.", 200, VenueMenu::openList));
		CommonDialogData common = new CommonDialogData(Component.literal("Town Economy & Ledger").withColor(0xFFE08A), Optional.empty(), true, false, DialogAction.CLOSE, body, List.of());
		p.openDialog(Holder.direct(new MultiActionDialog(common, btns, Optional.of(new ActionButton(new CommonButtonData(Component.literal("Close"), 150), Optional.empty())), 1)));
	}
}
