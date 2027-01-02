package net.blackmarket.companion.life;

import net.blackmarket.companion.body.Crew;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.dialog.CommonButtonData;
import net.minecraft.server.dialog.CommonDialogData;
import net.minecraft.server.dialog.DialogAction;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.server.dialog.body.PlainMessage;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.TamableAnimal;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * 4.4c, the owner: "Using the pick block key on a follower should open up their menu", "How can we rework and condense the follower menus?" A FRONT PAGE, the same for every one of them: six buttons at the most, and everything else a step behind one of
 * them. Codes 100380-100389, through Rooms.action.
 */
public final class Front {
	private Front() {}
	static final int CODE = 100380, LAST = 100389;
	private static final Map<UUID, String> WHO = new HashMap<>();
	private static ActionButton b(String t, int col, String tip, int n) { return Hearts.btn(Component.literal(t).withColor(col), tip, CODE + n, 200); }
	private static Rooms.Room room(ServerPlayer p, String key) { String me = p.getUUID().toString(); Rooms.Room best = null; for (Rooms.Room r : Rooms.rooms()) if (r.owner.equals(me) && r.key.equals(key) && (best == null || Rooms.isMain(r))) best = r; return best; }

	/** (Ui, "front": the pick key, on that one) */
	public static void pick(ServerPlayer p, int id) {
		var ent = p.level().getEntity(id);
		if (ent instanceof net.minecraft.world.entity.Interaction inter && inter.getVehicle() instanceof TamableAnimal veh) ent = veh;
		if (!(ent instanceof TamableAnimal f) || f.distanceTo(p) > 24) return;
		for (Rooms.Live l : Rooms.LIVE.values()) if (l.host == f) { if (l.r.owner.equals(p.getUUID().toString()) && Rooms.idOf(l.r) instanceof String i) Rooms.page(p, i, l.r); return; }      // (at home: its room's page is that)
		if (f.getOwner() == p) {
			if (f.entityTags().contains(OwnElite.PET) || f.entityTags().contains(OwnElite.HOST)) { vornsuit(p); return; }
			if (Crew.info(f) instanceof Crew.Info i) page(p, i);
		}
	}
	/** (the pack's own page is wanted: it was the front page that asked) */
	private static boolean direct;
	public static boolean zib(ServerPlayer p) { if (direct) return false; for (TamableAnimal f : Crew.mine(p, 64)) if (Crew.info(f) instanceof Crew.Info i && i.key().equals("zib")) { page(p, i); return true; } return false; }
	/** (CallFunctionMixin: what's in its own item's menu) true: it's out, and this is its page */
	public static boolean instead(ServerPlayer p, String key) { for (Life.S s : Life.crew(p)) if (s.r.key.equals(key) && Crew.info(s.f) instanceof Crew.Info i) { page(p, i); return true; } return false; }
	/** (Ui, "front_key": Menu tab on any follower's Wardrobe/Settings screen returns to their main menu) */
	public static void openKey(ServerPlayer p, String key) {
		if (key == null || key.isEmpty()) return;
		Crew.Info i = Rooms.info(key);
		if (i == null) i = Crew.named(key);
		if (i != null) page(p, i);
	}
	/** (OwnShadow / OwnElite) */
	static void shadow(ServerPlayer p) { if (Crew.named("shadow") instanceof Crew.Info i) page(p, i); }
	static void vornsuit(ServerPlayer p) {
		if (Crew.named("vornsuit") instanceof Crew.Info i) { page(p, i); return; }
		WHO.put(p.getUUID(), "vornsuit");
		var g = new net.blackmarket.companion.ui.Page("The Vorn Suit", 0x5CFF70).text(OwnElite.bond(p));
		boolean out = OwnElite.out(p);
		g.button(out ? "Send home" : "Call", out ? 0xD0A8A8 : 0x8AE08A, out ? "Lets the Vorn Suit go home." : "Drops the Vorn Suit in beside you.", q -> { OwnElite.action(q, OwnElite.TOGGLE); Duo.later(3, () -> { if (OwnElite.out(q)) vornsuit(q); }); });
		g.button("Suits & Combat", 0x5CFF70, "Choose Flayer, Voice, or Splicer, and whether it fights.", q -> OwnElite.open(q));
		if (room(p, "vornsuit") != null) g.button("Room", 0xB8E0A0, "Open The Vorn Suit's room menu.", q -> { if (room(q, "vornsuit") instanceof Rooms.Room r && Rooms.idOf(r) instanceof String id) Rooms.page(q, id, r); });
		g.show(p, 2);
	}
	static void page(ServerPlayer p, Crew.Info i) {
		if (i.key().equals("chaos")) { ChaosGem.openMenu(p); return; }
		if (i.key().equals("worldsend")) { WorldEnd.openMenu(p); return; }
		if (i.key().equals(CeruleanMaw.KEY)) { CeruleanMaw.openMenu(p); return; }
		if (i.key().equals(StarMage.KEY)) { StarMage.openMenu(p); return; }
		if (i.key().equals(Pipshark.KEY)) { Pipshark.openMenu(p); return; }
		if (i.key().equals(Chubby.KEY)) { Chubby.openMenu(p); return; }
		if (i.key().equals(GentleCreeper.KEY)) { GentleCreeper.openMenu(p); return; }
		if (MythicPack.BY_KEY.containsKey(i.key())) { MythicPack.openMenu(p, i.key()); return; }
		if (i.key().equals("vornsuit")) {
			WHO.put(p.getUUID(), i.key()); var g = new net.blackmarket.companion.ui.Page("The Vorn Suit", i.color()).text(OwnElite.bond(p)); boolean out = OwnElite.out(p);
			g.button(out ? "Send home" : "Call", out ? 0xD0A8A8 : 0x8AE08A, out ? "Lets the Vorn Suit go home." : "Drops the Vorn Suit in beside you.", q -> { OwnElite.action(q, OwnElite.TOGGLE); Duo.later(3, () -> { if (OwnElite.out(q)) vornsuit(q); }); });
			g.button("Suits & Combat", 0x5CFF70, "Choose Flayer, Voice, or Splicer, and whether it fights.", q -> OwnElite.open(q));
			if (room(p, "vornsuit") != null) g.button("Room", 0xB8E0A0, "Open The Vorn Suit's room menu.", q -> { if (room(q, "vornsuit") instanceof Rooms.Room r && Rooms.idOf(r) instanceof String id) Rooms.page(q, id, r); });
			g.show(p, 2); return;
		}
		if (i.key().equals("shadow")) {
			WHO.put(p.getUUID(), i.key()); var g = new net.blackmarket.companion.ui.Page("The Shadow", i.color()).text(OwnShadow.bond(p)); boolean out = OwnShadow.out(p);
			g.button(out ? "Send home" : "Call", out ? 0xD0A8A8 : 0x8AE08A, out ? "The Shadow lies down again." : "Call the Shadow to you.", q -> { OwnShadow.action(q, OwnShadow.TOGGLE); Duo.later(3, () -> { if (OwnShadow.out(q)) shadow(q); }); });
			g.button("Shapes", 0xE04060, "Whose shape it takes, and whether it fights.", q -> OwnShadow.open(q)); if (room(p, "shadow") != null) g.button("Room", 0xB8E0A0, "Open the Shadow's room menu.", q -> { if (room(q, "shadow") instanceof Rooms.Room r && Rooms.idOf(r) instanceof String id) Rooms.page(q, id, r); });
			g.show(p, 2); return;
		}
		WHO.put(p.getUUID(), i.key()); List<ActionButton> a = new ArrayList<>(); String name = i.key().equals("steve") ? Steve.known(p.getStringUUID()) : i.name();
		if (Hearts.has(i.key())) a.add(b("Talk", 0xFF9AC8, "See how " + name + " feels, your bond, and what " + name + " would like to do.", 1));
		a.add(b("Wardrobe", 0xFFE08A, "Outfits, colors, shoes, accessories and pajamas.", 2));
		if (i.key().equals("ferro")) a.add(b("Shield & weapon", 0x9A8AFF, "Who the Ferro shields, and what it fights with.", 7));
		a.add(b("Settings", 0x9AD0FF, "Chatter, particles, forms and returning items.", 3));
		if (room(p, i.key()) != null) a.add(b("Room", 0xB8E0A0, "Open " + name + "'s room menu.", 4));
		if (Heirlooms.lost(p, i.key())) a.add(b("Replace lost heirloom", 0xFFE066, "Ask " + name + " for another heirloom. Works once per day.", 6));
		if (i.key().equals("zib")) { a.add(b(net.blackmarket.companion.body.Fleet.modeName(p), 0x5AE8D8, net.blackmarket.companion.body.Fleet.modeTip(p), 9)); a.add(b("Call the fleet", 0x5AE8D8, net.blackmarket.companion.body.Fleet.how(p), 7)); if (net.blackmarket.companion.body.Fleet.any(p)) { a.add(b("Beam aboard", 0x9AF0E8, "Beam up onto the nearest ship. Sneak on deck to steer.", 8)); } }
		if (i.key().equals("axiom")) { a.add(Axiom.front()); a.add(Axiom.forms()); }
		if (i.key().equals("steve")) a.add(Steve.front());
		if (i.key().equals("gameboy")) a.add(Pocket.front()); if (i.key().equals("cake")) a.add(CakeWear.front());
		a.add(b("Send home", 0xD0A8A8, "Send " + name + " home.", 5));
		p.openDialog(Holder.direct(new MultiActionDialog(new CommonDialogData(Component.literal(name).withColor(i.color()), Optional.empty(), true, false, DialogAction.CLOSE, List.of(new PlainMessage(Component.literal(line(p, i.key())).withColor(0xD8D8D8), 300)), List.of()), a,
			Optional.of(new ActionButton(new CommonButtonData(Component.literal("Close"), 150), Optional.empty())), 2)));
	}
	private static String line(ServerPlayer p, String key) { if (key.equals("zib")) return net.blackmarket.companion.body.Fleet.bond(p); for (Life.S s : Life.crew(p)) if (s.r.key.equals(key)) return Hearts.feeling(s); return "At your side."; }
	static boolean action(ServerPlayer p, int c) {
		if (c < CODE || c > LAST) return false;
		String key = WHO.get(p.getUUID()); Crew.Info i = key == null ? null : Rooms.info(key); if (i == null) return true;
		var s = p.level().getServer(); var src = s.createCommandSourceStack().withSuppressedOutput(); String as = "execute as " + p.getStringUUID() + " at @s run ";
		switch (c - CODE) {
			case 0 -> page(p, i);
			case 1 -> Hearts.page(p, key);
			case 2 -> { if (!Dresser.instead(p, key)) { direct = true; s.getCommands().performPrefixedCommand(src, as + "function bm:p119/plain/" + key); direct = false; } }
			case 3 -> s.getCommands().performPrefixedCommand(src, as + "function bm:p260/fs/open/" + key);
			case 4 -> { if (room(p, key) instanceof Rooms.Room r && Rooms.idOf(r) instanceof String id) Rooms.page(p, id, r); }
			case 7 -> { if (key.equals("ferro")) { Ferro.page(p); break; } net.blackmarket.companion.body.Fleet.signal(p, false); }
			case 8 -> { if (!net.blackmarket.companion.body.Fleet.board(p)) p.sendOverlayMessage(Component.literal("None of the fleet is near you.")); }
			case 9 -> { net.blackmarket.companion.body.Fleet.turn(p); page(p, i); }
			case 6 -> { Heirlooms.again(p, key); page(p, i); }
			case 5 -> { s.getCommands().performPrefixedCommand(src, as + "scoreboard players operation #me bm.pid = @s bm.pid"); s.getCommands().performPrefixedCommand(src, as + "function bm:" + i.home()); }
			default -> {}
		}
		return true;
	}
}
