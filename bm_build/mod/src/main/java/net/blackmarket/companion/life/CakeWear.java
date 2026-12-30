package net.blackmarket.companion.life;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.blackmarket.companion.body.Bodies;
import net.blackmarket.companion.body.Present;
import net.blackmarket.companion.mixin.ItemDisplayAccess;
import net.blackmarket.companion.ui.Page;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TamableAnimal;

/**
 * 6.9: what the Cake dresses up as. The owner: "the Cake follower needs some alternate costumes for the field and at home: Classic MC cake, Wedding Cake, ... Christmas Tree Cake, Cosmic brownie, Cookie."
 * The bodies are cakes_art.py's (fit_<q1-q5>_ck_<part>), on the Cake's own joints; put on just before the game sends anything (Glue), so whatever face the pack has it pull is still the costume's. By owner: out with you and at home alike. bmcompanion_cake.json.
 */
public final class CakeWear {
	private CakeWear() {}
	static final int CODE = Page.VENUES + 3; static final String KEY = "cake";
	private static final String[][] ALL = { { "", "Birthday Cake", "Strawberry icing, a cherry and a candle. What it was born in." }, { "q1", "Classic Cake", "Square, with white icing. It goes on a table." }, { "q2", "Wedding Cake", "Three tiers, pearls, and two very small people on top." }, { "q3", "Christmas Tree Cake", "White icing, green piping, red sprinkles. A legend." }, { "q4", "Cosmic Brownie", "Fudge, ganache, and candy from outer space." }, { "q5", "Cookie", "Chocolate chip. Somebody's had a bite. It has its own milk." } };
	private static final int[] COL = { 0xFF9CCB, 0xC8784A, 0xFFF0E0, 0x4CC066, 0xB06AFF, 0xE8B06A };
	private static Map<String, String> worn = new HashMap<>(); private static MinecraftServer from; private static java.nio.file.Path file;
	static void init() { Present.watch("bm.czpet"); }
	static void stopping() { from = null; }
	private static Map<String, String> load(MinecraftServer s) { if (from != s) { from = s; worn = new HashMap<>(); file = s.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("data").resolve("bmcompanion_cake.json"); try { if (java.nio.file.Files.exists(file)) { Map<String, String> k = new com.google.gson.Gson().fromJson(java.nio.file.Files.readString(file), new com.google.gson.reflect.TypeToken<Map<String, String>>() {}.getType()); if (k != null) worn = new HashMap<>(k); } } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: what the Cake had on", e); } } return worn; }
	private static void save() { try { java.nio.file.Files.createDirectories(file.getParent()); java.nio.file.Files.writeString(file, new com.google.gson.Gson().toJson(worn)); } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: what the Cake had on wasn't kept", e); } }
	private static String owner(TamableAnimal f) { for (Rooms.Live l : Rooms.LIVE.values()) if (l.host == f) return l.r.owner; return f.getOwner() instanceof ServerPlayer p ? p.getStringUUID() : ""; }

	/** (Glue.beforeSend) */
	public static void each(ServerLevel lv) {
		for (Entity e : Present.watched("bm.czpet")) {
			if (e.level() != lv || !(e instanceof TamableAnimal f) || f.isRemoved() || !(Bodies.of(f) instanceof Bodies.Body b)) continue; String s = load(lv.getServer()).getOrDefault(owner(f), "");
			for (Display q : b.parts) if (q instanceof Display.ItemDisplay d && !d.isRemoved()) {
				var id = ((ItemDisplayAccess) d).bm$item().get(DataComponents.ITEM_MODEL); if (id == null) continue; String p = id.getPath(), own = p.startsWith("fit_q") ? p.substring(7) : p; if (!own.startsWith("ck_")) continue;
				if (s.isEmpty()) { if (p != own) Seat.back(d, own); continue; } String[] w = own.split("_"); String to = "fit_" + s + "_ck_" + w[1] + (w.length > 2 && w[2].startsWith("x") ? "_" + w[2] : ""); if (!to.equals(p) && Seat.has(to)) Seat.over(d, to);
			}
		}
	}
	static ActionButton front() { return Hearts.btn(Component.literal("Costumes").withColor(0xFF9CCB), "Classic, wedding, Christmas tree, brownie or cookie.", CODE, 200); }
	static boolean action(ServerPlayer p, int c) { if (c != CODE) return false; page(p); return true; }
	private static boolean by;
	/** (CallFunctionMixin) the Wardrobe button in its item's menu: this; and the pack's own, with its icing and its aura, is a button on it */
	public static boolean wardrobe(ServerPlayer p) { if (by) return false; page(p); return true; }
	private static void page(ServerPlayer p) {
		String now = load(p.level().getServer()).getOrDefault(p.getStringUUID(), ""); Page g = new Page("The Cake's Costumes", 0xFF9CCB).text("It wears the same one out with you and at home.");
		for (int i = 0; i < ALL.length; i++) { String[] a = ALL[i]; g.button((a[0].equals(now) ? "\u2714 " : "") + a[1], COL[i], a[2], q -> { if (a[0].isEmpty()) worn.remove(q.getStringUUID()); else worn.put(q.getStringUUID(), a[0]); save(); for (Entity e : Present.watched("bm.czpet")) if (e instanceof TamableAnimal f && owner(f).equals(q.getStringUUID())) { Life.particles(f, "minecraft:cloud", 9); Life.particles(f, "minecraft:happy_villager", 5); Life.at(f, "playsound minecraft:entity.armor_stand.place neutral @a[distance=..16] ~ ~ ~ 1 1.6"); } page(q); }); }
		g.button("Icing and aura", 0xFFE0A0, "The birthday cake's flavors, and its particles.", q -> { by = true; try { q.level().getServer().getCommands().performPrefixedCommand(q.level().getServer().createCommandSourceStack().withSuppressedOutput(), "execute as " + q.getStringUUID() + " at @s run function bm:p119/plain/cake"); } finally { by = false; } });
		g.show(p, 2);
	}
}
