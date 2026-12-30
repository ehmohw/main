package net.blackmarket.companion.life;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.blackmarket.companion.ui.Ui;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.dialog.CommonButtonData;
import net.minecraft.server.dialog.CommonDialogData;
import net.minecraft.server.dialog.DialogAction;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.server.dialog.body.PlainMessage;
import net.minecraft.server.level.ServerPlayer;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 4.4c: THE PACK'S LOOKS, WHERE THEY BELONG. The owner: "How can we clearly communicate to the player that heist skins only work on a follower's default outfit? Move the cosmetic particles to a new accessory tab as well. And move the Pixel outfits and
 * Emma's killerwatt skin to the followers' outfits tab." The pack still owns them (its scores, what's been found): a button here is its own button, pressed with its page held back.
 *   Costumes: with the outfits (Dresser). Colors: a page behind the outfits, that says what they color. Auras: Accessories, Particles. Codes 100500-100599, through Rooms.action.
 */
public final class Looks {
	private Looks() {}
	static final int CODE = 100500, LAST = 100599, COLORS = CODE + 90, PARTICLES = CODE + 91, EVERYDAY = CODE + 92;
	record Row(char kind, String name, int color, int code, String row, String tip) {}
	private static Map<String, List<Row>> all; private static final Map<String, Integer> MENU = new HashMap<>();
	private static final Map<java.util.UUID, Character> FROM = new HashMap<>();

	private static Map<String, List<Row>> all() {
		if (all != null) return all;
		Map<String, List<Row>> m = new HashMap<>();
		try (var in = Looks.class.getResourceAsStream("/data/bmcompanion/looks.json")) {
			for (var e : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().entrySet()) {
				JsonObject o = e.getValue().getAsJsonObject(); List<Row> l = new ArrayList<>(); MENU.put(e.getKey(), o.get("menu").getAsInt());
				for (var r : o.getAsJsonArray("rows")) { JsonArray a = r.getAsJsonArray(); l.add(new Row(a.get(0).getAsString().charAt(0), a.get(1).getAsString(), a.get(2).getAsInt(), a.get(3).getAsInt(), a.get(4).getAsString(), a.get(5).getAsString())); }
				m.put(e.getKey(), l);
			}
		} catch (Exception e) { org.slf4j.LoggerFactory.getLogger("bmcompanion").warn("looks", e); }
		return all = m;
	}
	static boolean any(String key, char kind) { return all().getOrDefault(key, List.of()).stream().anyMatch(r -> r.kind == kind); }
	/** how each stands, as the pack's own page would say: wearing, owned, locked, on, off, ??? */
	private static CompoundTag state(ServerPlayer p, String key) {
		Ui.run(p.level().getServer(), p, "", "function bm:p99/wdst/" + key);
		return p.level().getServer().getCommandStorage().get(Identifier.fromNamespaceAndPath("bm", "ui")).getCompound("wd").orElse(new CompoundTag()).copy();
	}
	private static String word(CompoundTag s, Row r) { return s.getCompound(r.row).flatMap(c -> c.getString("text")).orElse(""); }

	/** (Outfits) yours, on or off? */
	static boolean owned(ServerPlayer p, String key, String row) { String w = state(p, key).getCompound(row).flatMap(c -> c.getString("text")).orElse("locked"); return !w.equals("locked") && !w.equals("???") && !w.isEmpty(); }

	/** (Axiom.wardrobe: one page for the lot) each row's name, color, how it stands, and what picks it */
	record Pick(String name, int color, char kind, String word, java.util.function.Consumer<ServerPlayer> pick) { boolean locked() { return word.equals("locked") || word.equals("???"); } boolean on() { return word.equals("wearing") || word.equals("on"); } }
	static List<Pick> picks(ServerPlayer p, String key) {
		CompoundTag s = state(p, key); List<Pick> o = new ArrayList<>();
		for (Row r : all().getOrDefault(key, List.of())) o.add(new Pick(r.name, r.color, r.kind, word(s, r), q -> Ui.run(q.level().getServer(), q, "wardrobe", "function bm:p99/menu/" + key, "scoreboard players set @s bm.act " + r.code, "function bm:p28/act"))); return o;
	}

	/** one kind of them, as buttons */
	static void rows(ServerPlayer p, String key, char kind, List<ActionButton> a) {
		CompoundTag s = state(p, key); List<Row> l = all().getOrDefault(key, List.of()); int locked = 0;
		for (int i = 0; i < l.size() && i < 90; i++) {
			Row r = l.get(i); if (r.kind != kind) continue;
			String w = word(s, r); boolean on = w.equals("wearing") || w.equals("on"), no = w.equals("locked") || w.equals("???");
			if (no && kind == 'o') continue;                                                       // (a costume you haven't found: nothing about it)
			String tip = no ? "Locked. Found in heists or sold by the Tailor." : on ? "Wearing now." + (w.equals("on") ? " Click to take it off." : "") : kind == 'a' ? "Click to turn these particles on." : "Click to wear this.";
			a.add(Hearts.btn(Component.literal((on ? "✔ " : "") + (kind == 'o' ? "Costume: " : "") + r.name + (no ? " (locked)" : "")).withColor(no ? 0x808080 : on ? 0xFFE08A : r.color), tip, CODE + i, 200));
		}
	}
	private static void show(ServerPlayer p, Rooms.Live l, String title, String text, List<ActionButton> a) {
		p.openDialog(Holder.direct(new MultiActionDialog(new CommonDialogData(Component.literal(title).withColor(l.info().color()), Optional.empty(), true, false, DialogAction.CLOSE, List.of(new PlainMessage(Component.literal(text).withColor(0xD8D8D8), 300)), List.of()), a, Optional.of(new ActionButton(new CommonButtonData(Component.literal("Close"), 150), Optional.empty())), 2)));
	}
	static void colors(ServerPlayer p, Rooms.Live l) {
		String name = l.info().name(); String now = Outfits.worn(l.r.owner, l.r.key); boolean hid = !now.isEmpty(); List<ActionButton> a = new ArrayList<>(); FROM.put(p.getUUID(), 'c');
		if (hid) a.add(Hearts.btn(Component.literal("Switch to Everyday outfit").withColor(0x8AE08A), "Locks " + name + " to the Everyday outfit, so you can see these colors.", EVERYDAY, 200));
		rows(p, l.r.key, 'c', a);
		a.add(Hearts.btn(Component.literal("← Outfits").withColor(0xFFD098), "Go back to outfits.", Dresser.CODE + 4, 200));
		show(p, l, name + "'s Everyday Colors", (Outfits.does(l.r.key) ? "These colors only change the Everyday outfit. Other outfits keep their own colors." : "Color variants for " + name + ".") + (hid ? " " + name + " is wearing the " + Outfits.name(now) + " outfit right now, so you won't see them." : ""), a);
	}
	static void particles(ServerPlayer p, Rooms.Live l) {
		List<ActionButton> a = new ArrayList<>(); FROM.put(p.getUUID(), 'a'); rows(p, l.r.key, 'a', a);
		a.add(Hearts.btn(Component.literal("← Accessories").withColor(0xFFD098), "Go back to accessories.", Accessories.CODE + 1, 200));
		show(p, l, l.info().name() + "'s Particles", "Particle effects that surround " + l.info().name() + ". They work with every outfit.", a);
	}
	static boolean action(ServerPlayer p, Rooms.Live l, int c) {
		if (c < CODE || c > LAST) return false;
		if (l == null) return true;
		if (c == COLORS) { colors(p, l); return true; }
		if (c == PARTICLES) { particles(p, l); return true; }
		if (c == EVERYDAY) { Dresser.wear(p, l, "own"); colors(p, l); return true; }
		List<Row> rows = all().getOrDefault(l.r.key, List.of()); int i = c - CODE; if (i >= rows.size()) return true;
		Row r = rows.get(i); String w = word(state(p, l.r.key), r);
		if (w.equals("locked") || w.equals("???")) p.sendOverlayMessage(Component.literal(r.name + " is locked. Look for it in heists or at the Tailor.").withColor(0xC8B090));
		else {
			Ui.run(p.level().getServer(), p, "wardrobe", "function bm:p99/menu/" + l.r.key, "scoreboard players set @s bm.act " + r.code, "function bm:p28/act");
			if (r.kind == 'o' && Outfits.does(l.r.key) && !w.equals("on") && !w.equals("wearing")) Dresser.wear(p, l, "own");      // (a costume goes over their own clothes: the season's would hide it)
		}
		if (r.kind == 'c') colors(p, l); else if (r.kind == 'a') particles(p, l); else Dresser.outfits(p, l);
		return true;
	}
}
