package net.blackmarket.companion.ui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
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

/**
 * 5.7: A PAGE WITH NO CODES TO KEEP TRACK OF. (The owner: "Is it still necessary to check free buttons if the mod took over menus?" No.) Every new menu is one of these: say what each button says and what it does, and show it.
 * What the buttons do is kept for whoever has the page open, and they're numbered as they stand (100700-100779), so nothing has to be free and nothing goes in BUTTON_CODES.md.
 *   new Page("Title", 0xFFE08A).text("...").button("Digging: On", 0x8AE08A, "Click to turn it off.", p -> {...}).show(p, 2);
 */
public final class Page {
	public static final int CODE = 100700, LAST = 100779;
	private static final Map<UUID, List<Consumer<ServerPlayer>>> OPEN = new HashMap<>();
	private final Component title; private final List<DialogBody> body = new ArrayList<>(); private final List<ActionButton> buttons = new ArrayList<>(); private final List<Consumer<ServerPlayer>> does = new ArrayList<>(); private int width = 190;

	public Page(String title, int color) { this.title = Component.literal(title).withColor(color); }
	public Page wide(int w) { width = w; return this; }
	public Page text(String s) { return text(s, 0xD8D8D8); }
	public Page text(String s, int color) { body.add(new PlainMessage(Component.literal(s).withColor(color), 320)); return this; }
	public Page button(String s, int color, String tip, Consumer<ServerPlayer> what) { return button(s, color, tip, width, what); }
	public Page button(String s, int color, String tip, int w, Consumer<ServerPlayer> what) {
		if (does.size() > LAST - CODE) return this; int c = CODE + does.size(); does.add(what);
		buttons.add(new ActionButton(new CommonButtonData(Component.literal(s).withColor(color), Optional.of(Component.literal(tip).withColor(0xAAAAAA)), w), Optional.of(new StaticAction(new ClickEvent.RunCommand("/trigger bm.act set " + c)))));
		return this;
	}
	public void show(ServerPlayer p, int columns) {
		OPEN.put(p.getUUID(), does);
		p.openDialog(Holder.direct(new MultiActionDialog(new CommonDialogData(title, Optional.empty(), true, false, DialogAction.CLOSE, body, List.of()), buttons, Optional.of(new ActionButton(new CommonButtonData(Component.literal("Close"), 150), Optional.empty())), columns)));
	}
	/** (a page put together elsewhere) what its buttons do, to be filled in order */
	public static List<Consumer<ServerPlayer>> open(ServerPlayer p) { List<Consumer<ServerPlayer>> l = new ArrayList<>(); OPEN.put(p.getUUID(), l); return l; }
	/** (Rooms.action) a button of whatever page they have open: true if it was one */
	public static boolean action(ServerPlayer p, int c) {
		if (c < CODE || c > LAST) return false;
		var l = OPEN.get(p.getUUID()); if (l != null && c - CODE < l.size()) l.get(c - CODE).accept(p);
		return true;
	}
	/** (a button that's on a page of another sort, and opens one of these) */
	public static final int VENUES = 100780;
}
