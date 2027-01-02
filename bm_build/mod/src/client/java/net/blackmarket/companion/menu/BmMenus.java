package net.blackmarket.companion.menu;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.server.dialog.body.DialogBody;
import net.minecraft.server.dialog.body.ItemBody;
import net.minecraft.server.dialog.body.PlainMessage;
import net.fabricmc.loader.api.FabricLoader;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * Which dialogs the mod draws, and what it knows to draw them with.
 *
 * The mod only REDRAWS the datapack's own menus: same buttons, same /trigger commands, same text. A dialog is taken when every
 * button it has runs "/trigger bm.act ..." (or nothing), its body is plain text or items, and it asks for no input. Anything
 * else (another pack's dialog, a text box, a slider) is left to the game. Without the mod, the datapack's dialogs are exactly
 * as they were.
 */
public final class BmMenus {
	private BmMenus() {}

	/** a follower: their head icon and colour */
	public record Who(String key, int color) {
		public Identifier head() { return Identifier.fromNamespaceAndPath("bmcompanion", "textures/gui/heads/" + key + ".png"); }
	}

	private static Map<String, Who> followers;
	private static Map<String, Identifier> items;
	private static List<String> names;           // (longest first: "The Frog with Mustache" before "The Frog")

	// ---------------------------------------------------------------- the switch (config/bmcompanion.properties: menus=pixel|classic)
	private static Boolean pixel;

	private static Path cfg() { return FabricLoader.getInstance().getConfigDir().resolve("bmcompanion.properties"); }

	public static boolean pixel() {
		if (pixel == null) {
			pixel = true;
			try {
				Properties p = new Properties();
				if (Files.exists(cfg())) try (Reader r = Files.newBufferedReader(cfg())) { p.load(r); }
				pixel = !"classic".equalsIgnoreCase(p.getProperty("menus", "pixel").trim());
			} catch (Exception ignored) {}
		}
		return pixel;
	}

	public static void setPixel(boolean on) {
		pixel = on;
		try {
			Properties p = new Properties();
			p.setProperty("menus", on ? "pixel" : "classic");
			try (var w = Files.newBufferedWriter(cfg())) { p.store(w, "Black Market Companion: menus=pixel (the mod draws the pack's menus) or classic (the game's own dialogs)"); }
		} catch (Exception ignored) {}
	}

	// ---------------------------------------------------------------- which dialogs
	public static boolean takes(MultiActionDialog d) { return pixel() && ours(d); }

	/** one of the datapack's menus the mod can draw (whichever way the switch is) */
	public static boolean ours(MultiActionDialog d) {
		if (!d.common().inputs().isEmpty()) return false;
		for (DialogBody b : d.common().body()) if (!(b instanceof PlainMessage) && !(b instanceof ItemBody)) return false;
		boolean ours = false;
		List<ActionButton> all = new ArrayList<>(d.actions());
		d.exitAction().ifPresent(all::add);
		for (ActionButton a : all) {
			if (a.action().isEmpty()) continue;
			Optional<ClickEvent> ev;
			try { ev = a.action().get().createAction(Map.of()); } catch (Exception e) { return false; }
			if (ev.isEmpty()) continue;
			if (!(ev.get() instanceof ClickEvent.RunCommand rc)) return false;
			String c = rc.command().startsWith("/") ? rc.command().substring(1) : rc.command();
			if (!c.startsWith("trigger bm.")) return false;
			ours = true;
		}
		return ours;
	}

	/** the code a button sends (/trigger bm.act set N), or -1 */
	public static int code(ActionButton a) {
		try {
			Optional<ClickEvent> ev = a.action().flatMap(x -> x.createAction(Map.of()));
			if (ev.isPresent() && ev.get() instanceof ClickEvent.RunCommand rc) {
				String[] w = rc.command().trim().split("\\s+");
				if (w.length >= 4 && w[w.length - 2].equals("set")) return Integer.parseInt(w[w.length - 1]);
			}
		} catch (Exception ignored) {}
		return -1;
	}

	// ---------------------------------------------------------------- what the mod knows (mod/menu_data.py writes it at build)
	private static void load() {
		if (followers != null) return;
		followers = new HashMap<>(); items = new HashMap<>(); names = new ArrayList<>();
		var rm = Minecraft.getInstance().getResourceManager();
		try {
			var r = rm.getResource(Identifier.fromNamespaceAndPath("bmcompanion", "menu/followers.json"));
			if (r.isPresent()) try (Reader in = new InputStreamReader(r.get().open())) {
				JsonObject o = JsonParser.parseReader(in).getAsJsonObject();
				for (var e : o.entrySet()) {
					JsonObject v = e.getValue().getAsJsonObject();
					followers.put(e.getKey(), new Who(v.get("key").getAsString(), parse(v.get("color").getAsString())));
				}
			}
			var r2 = rm.getResource(Identifier.fromNamespaceAndPath("bmcompanion", "menu/items.json"));
			if (r2.isPresent()) try (Reader in = new InputStreamReader(r2.get().open())) {
				JsonObject o = JsonParser.parseReader(in).getAsJsonObject();
				for (var e : o.entrySet()) {
					Identifier id = Identifier.tryParse(e.getValue().getAsString());
					if (id != null) items.put(e.getKey(), id);
				}
			}
		} catch (Exception ignored) {}
		// 8.3g: Guarantee Companion-native Legendary & Mythical followers always resolve their 32x32 portrait icons!
		followers.putIfAbsent("World's End", new Who("worldsend", 0xE8D48A));
		followers.putIfAbsent("The Cerulean Maw", new Who("maw", 0x5EE8FF));
		followers.putIfAbsent("Cerulean Maw", new Who("maw", 0x5EE8FF));
		followers.putIfAbsent("Lyra", new Who("starmage", 0xC898FF));
		followers.putIfAbsent("Lyra, the Starlight Mage", new Who("starmage", 0xC898FF));
		followers.putIfAbsent("Chomping Pipshark", new Who("pipshark", 0x4CE4F2));
		followers.putIfAbsent("Pipshark", new Who("pipshark", 0x4CE4F2));
		followers.putIfAbsent("Chubby", new Who("chubby", 0xBCEEFF));
		followers.putIfAbsent("Chubby, the Snowman", new Who("chubby", 0xBCEEFF));
		followers.putIfAbsent("Sir Sizzle", new Who("creeper", 0x62E87A));
		followers.putIfAbsent("Sir Sizzle, the Gentleman Creeper", new Who("creeper", 0x62E87A));
		followers.putIfAbsent("Señor Weevil", new Who("weevil", 0xC89048));
		followers.putIfAbsent("Senor Weevil", new Who("weevil", 0xC89048));
		followers.putIfAbsent("The Bloop", new Who("bloop", 0x4890F0));
		followers.putIfAbsent("Bloop", new Who("bloop", 0x4890F0));
		followers.putIfAbsent("Kitsie", new Who("kitsy", 0xFF98C4));
		followers.putIfAbsent("Kitsy", new Who("kitsy", 0xFF98C4));
		followers.putIfAbsent("Aurelius-IX", new Who("brasswork", 0xE8B848));
		followers.putIfAbsent("Aurelius", new Who("brasswork", 0xE8B848));
		names.addAll(followers.keySet());
		names.sort((a, b) -> b.length() - a.length());
	}

	private static int parse(String hex) {
		try { return Integer.parseInt(hex.replace("#", ""), 16); } catch (Exception e) { return 0xb48cff; }
	}

	/** the follower a title is about ("The Gem of Creativity"), exactly */
	public static Who follower(String exact) { load(); return followers.get(exact.trim()); }

	/** the follower a line names ("Send Kettle home") */
	public static Who followerIn(String text) {
		load();
		for (String n : names) {
			int i = text.indexOf(n);
			if (i < 0) continue;
			boolean l = i == 0 || !Character.isLetterOrDigit(text.charAt(i - 1));
			int e = i + n.length();
			boolean r = e >= text.length() || !Character.isLetterOrDigit(text.charAt(e));
			if (!l || !r) continue;
			// (skip item-count trades like "32 Bones -> 1 Token" or "16 Cake": a number directly before the word is an item quantity, not the follower)
			if (text.substring(0, i).matches(".*\\b\\d+\\s*$")) continue;
			return followers.get(n);
		}
		return null;
	}

	/** the item model of an item a line names ("Gutter Coins" -> the Gutter Coin) */
	public static Identifier itemNamed(String name) {
		load();
		String n = name.trim();
		if (n.isEmpty()) return null;
		Identifier id = items.get(n);
		if (id == null && n.endsWith("s")) id = items.get(n.substring(0, n.length() - 1));
		if (id == null && n.endsWith("es")) id = items.get(n.substring(0, n.length() - 2));
		return id;
	}

	// ---------------------------------------------------------------- colours
	public static final int WHITE = 0xFFFFFF, GRAY = 0xAAAAAA, DARK_GRAY = 0x555555, BLACK = 0;

	/** the first colour in a line that says something (not white, grey or black) */
	public static int accent(Component c, int dflt) {
		for (Component part : BmMenus.flat(c)) {
			TextColor tc = part.getStyle().getColor();
			if (tc == null || part.getString().isBlank()) continue;
			int v = tc.getValue() & 0xFFFFFF;
			if (v == WHITE || v == GRAY || v == DARK_GRAY || v == BLACK || v == 0x808080) continue;
			return v;
		}
		return dflt;
	}

	/** every part of a line is dark grey: the datapack's way of showing a button that can't be pressed now */
	public static boolean dimmed(Component c) {
		boolean any = false;
		for (Component part : BmMenus.flat(c)) {
			if (part.getString().isBlank()) continue;
			TextColor tc = part.getStyle().getColor();
			if (tc == null || (tc.getValue() & 0xFFFFFF) != DARK_GRAY) return false;
			any = true;
		}
		return any;
	}

	/** a text's parts, each with its full style (26.4 dropped Component.toFlatList; this is what it did) */
	public static java.util.List<Component> flat(Component c) {
		java.util.List<Component> out = new java.util.ArrayList<>();
		c.visitUnbounded((st, s) -> { if (!s.isEmpty()) out.add(Component.literal(s).withStyle(st)); return java.util.Optional.empty(); },
				net.minecraft.network.chat.Style.EMPTY);
		return out;
	}
}
