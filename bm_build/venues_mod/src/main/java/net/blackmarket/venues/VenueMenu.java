package net.blackmarket.venues;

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

/**
 * Vanilla-safe MultiActionDialog UIs using ClickEvent.RunCommand("/bmvenues ...")
 * so zero trigger-code collisions occur with Black Market Companion.
 */
public final class VenueMenu {
	private VenueMenu() {}

	private static ActionButton cmdBtn(String text, int color, String tip, String cmd, int width) {
		return new ActionButton(
			new CommonButtonData(Component.literal(text).withColor(color), Optional.of(Component.literal(tip)), width),
			Optional.of(new StaticAction(new ClickEvent.RunCommand(cmd)))
		);
	}

	public static void openList(ServerPlayer p) {
		List<VenueData.Venue> all = Venues.venuesFor(p);
		List<DialogBody> body = new ArrayList<>();
		if (all.isEmpty()) {
			body.add(new PlainMessage(Component.literal("No official venues designated yet! Place a renamed item inside an item frame (e.g. \"Café\", \"Tavern\", \"Shop\", \"Market Stall\", \"Mine\", \"Lumber\", \"Quarry\", \"Church\", \"Bathroom\", \"Kitchen\", \"Library\", or \"Town Centerpiece\") and right-click it.").withColor(0xD8D8D8), 320));
		} else {
			body.add(new PlainMessage(Component.literal("Official Town Venues (" + all.size() + ") — click any venue to manage it.").withColor(0xD8D8D8), 320));
		}
		List<ActionButton> btns = new ArrayList<>();
		btns.add(cmdBtn("💰 Follower Wallets & Ledger", 0xFFE08A, "View Town Coin balances and recent town activity.", "/bmvenues wallet", 210));
		for (int i = 0; i < all.size() && i < 36; i++) {
			VenueData.Venue v = all.get(i);
			String tag = v.parentId != null ? " (sub-room)" : (v.open ? "" : " (closed)");
			btns.add(cmdBtn(v.kind().label + ": " + v.name + tag, v.kind().color, "Open " + v.name + " at (" + v.x + ", " + v.y + ", " + v.z + ").", "/bmvenues open " + i, 210));
		}
		CommonDialogData common = new CommonDialogData(Component.literal("Town Venues").withColor(0xFFE08A), Optional.empty(), true, false, DialogAction.CLOSE, body, List.of());
		p.openDialog(Holder.direct(new MultiActionDialog(common, btns, Optional.of(new ActionButton(new CommonButtonData(Component.literal("Close"), 150), Optional.empty())), 2)));
	}

	public static void openVenue(ServerPlayer p, VenueData.Venue v) {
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
		btns.add(cmdBtn("← Back to Venues", 0xFFD098, "Return to all town venues.", "/bmvenues list", 190));
		if (idx >= 0) {
			btns.add(cmdBtn(v.open ? "Set Closed" : "Set Open", v.open ? 0xE0A0A0 : 0x8AE08A, "Toggle venue open/closed.", "/bmvenues toggle " + idx, 190));
			if (v.kind() == VenueData.Type.CAFE || v.kind() == VenueData.Type.TAVERN || v.kind() == VenueData.Type.FLORIST || v.kind() == VenueData.Type.SPA) {
				btns.add(cmdBtn("Leave Tip (1 BM Token)", 0xFFE08A, "Tip the venue staff (+5 Town Coins).", "/bmvenues tip " + idx, 190));
			}
			if (v.kind() == VenueData.Type.CHURCH) {
				btns.add(cmdBtn("Donate (1 BM Token)", 0xFFF0C0, "Donate to the church community box (+6c).", "/bmvenues donate " + idx, 190));
			}
			if (v.kind() == VenueData.Type.CENTERPIECE) {
				btns.add(cmdBtn("★ Celebrate Gathering!", 0xFF9AC8, "Host a holiday/community gathering at the centerpiece!", "/bmvenues celebrate " + idx, 190));
			}
			if (v.kind().isShop()) {
				btns.add(cmdBtn("🛒 Open Shop Register", 0x8AE08A, "Buy surplus vanilla goods with BM Tokens, Medallions, or Trophies.", "/bmvenues shop " + idx, 190));
			}
			if (v.kind().isWorkStation()) {
				btns.add(cmdBtn("📅 Manage Work Days", 0x9AD0FF, "Schedule Emma, Celi, or Leo (max 3 days/week).", "/bmvenues schedule " + idx, 190));
			}
		}
		CommonDialogData common = new CommonDialogData(Component.literal(v.name).withColor(v.kind().color), Optional.empty(), true, false, DialogAction.CLOSE, body, List.of());
		p.openDialog(Holder.direct(new MultiActionDialog(common, btns, Optional.of(new ActionButton(new CommonButtonData(Component.literal("Close"), 150), Optional.empty())), 2)));
	}

	public static void openShop(ServerPlayer p, VenueData.Venue v, int venueIdx) {
		int tok = Economy.countCurrency(p, "token");
		int med = Economy.countCurrency(p, "medallion");
		int tro = Economy.countCurrency(p, "trophy");
		List<DialogBody> body = List.of(
			new PlainMessage(Component.literal("Your currency: " + tok + " Tokens  •  " + med + " Medallions  •  " + tro + " Trophies").withColor(0xFFE08A), 320),
			new PlainMessage(Component.literal("Surplus vanilla goods traded for Black Market currency (keeps grinding meaningful).").withColor(0xC0C0C0), 320)
		);
		List<ActionButton> btns = new ArrayList<>();
		btns.add(cmdBtn("← Back to " + v.name, 0xFFD098, "Return to venue page.", "/bmvenues open " + venueIdx, 200));
		for (int i = 0; i < Economy.SHOP_OFFERS.size(); i++) {
			Economy.Offer o = Economy.SHOP_OFFERS.get(i);
			btns.add(cmdBtn(o.label() + " (" + o.cost() + " " + o.currencyLabel() + ")", o.color(), "Buy " + o.label() + " for " + o.cost() + " " + o.currencyLabel() + ".", "/bmvenues buy " + venueIdx + " " + i, 200));
		}
		CommonDialogData common = new CommonDialogData(Component.literal(v.name + " — Register").withColor(0x8AE08A), Optional.empty(), true, false, DialogAction.CLOSE, body, List.of());
		p.openDialog(Holder.direct(new MultiActionDialog(common, btns, Optional.of(new ActionButton(new CommonButtonData(Component.literal("Close"), 150), Optional.empty())), 2)));
	}

	public static void openSchedule(ServerPlayer p, VenueData.Venue v, int venueIdx) {
		List<DialogBody> body = new ArrayList<>();
		body.add(new PlainMessage(Component.literal("Hard limit: max " + WorkStations.MAX_WORK_DAYS_PER_WEEK + " work days per week per follower.").withColor(0xFFE08A), 320));
		List<String> quick = List.of("emma", "celi", "leo", "ava", "chef", "dennis");
		for (String fk : quick) {
			int n = WorkStations.assignedDaysCount(v.owner, fk);
			body.add(new PlainMessage(Component.literal(Economy.capitalize(fk) + ": " + n + "/" + WorkStations.MAX_WORK_DAYS_PER_WEEK + " shifts this week").withColor(n >= 3 ? 0xFFAA88 : 0xB8E0A0), 320));
		}
		List<ActionButton> btns = new ArrayList<>();
		btns.add(cmdBtn("← Back to " + v.name, 0xFFD098, "Return to venue page.", "/bmvenues open " + venueIdx, 190));
		for (String fk : List.of("emma", "celi", "leo")) {
			for (int d = 1; d <= 5; d++) {
				boolean on = v.workDays.getOrDefault(fk, java.util.Collections.emptySet()).contains(d);
				btns.add(cmdBtn((on ? "✔ " : "") + Economy.capitalize(fk) + " " + WorkStations.DAYS[d], on ? 0x8AE08A : 0xC8D0D8, "Toggle " + Economy.capitalize(fk) + "'s " + WorkStations.DAYS[d] + " shift.", "/bmvenues work " + venueIdx + " " + fk + " " + d, 130));
			}
		}
		CommonDialogData common = new CommonDialogData(Component.literal(v.name + " — Work Schedule").withColor(0x9AD0FF), Optional.empty(), true, false, DialogAction.CLOSE, body, List.of());
		p.openDialog(Holder.direct(new MultiActionDialog(common, btns, Optional.of(new ActionButton(new CommonButtonData(Component.literal("Close"), 150), Optional.empty())), 3)));
	}

	public static void openWallet(ServerPlayer p) {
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
		List<ActionButton> btns = List.of(cmdBtn("← Back to Venues", 0xFFD098, "Return to Town Venues.", "/bmvenues list", 200));
		CommonDialogData common = new CommonDialogData(Component.literal("Town Economy & Ledger").withColor(0xFFE08A), Optional.empty(), true, false, DialogAction.CLOSE, body, List.of());
		p.openDialog(Holder.direct(new MultiActionDialog(common, btns, Optional.of(new ActionButton(new CommonButtonData(Component.literal("Close"), 150), Optional.empty())), 1)));
	}
}
