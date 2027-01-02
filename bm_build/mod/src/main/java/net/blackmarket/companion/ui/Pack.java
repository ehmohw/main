package net.blackmarket.companion.ui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.blackmarket.companion.net.BmPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;

import java.io.InputStreamReader;
import java.io.Reader;
import java.util.*;

/**
 * THE RAT PACK, served to the mod's screen. Everything is the datapack's: what's on the Pack is its scores (bm.rq_<item>) and
 * the items it keeps (storage bm:pw p<pid>.rq_<item>); every press runs the datapack's own function for that row as the player
 * (p277/e - use, or a charm's switch; p277/o - take it back; p277/add - put on what's in the off hand). The mod never writes
 * the Pack itself, so a world played with it reads exactly the same without it.
 * The entries come from the datapack build (phase277 writes mod_data/ratpack.json; mod/menu_data.py puts it in the jar).
 */
public final class Pack {
	private Pack() {}

	record Entry(String iid, String cat, String obj, String key, String kind, boolean use, String name, int col, String real, int code) {}

	static final List<Entry> ENTRIES = new ArrayList<>();
	static final Map<String, Entry> BY = new HashMap<>();
	static final Set<String> PACKABLE = new HashSet<>();
	static List<String> CATS = List.of();
	static Set<String> TAKE_ONLY = Set.of();

	static {
		try (Reader r = new InputStreamReader(Objects.requireNonNull(Pack.class.getResourceAsStream("/data/bmcompanion/ratpack.json")))) {
			JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
			List<String> cats = new ArrayList<>();
			o.getAsJsonArray("cats").forEach(c -> cats.add(c.getAsString()));
			CATS = cats;
			Set<String> to = new HashSet<>();
			o.getAsJsonArray("take_only").forEach(c -> to.add(c.getAsString()));
			TAKE_ONLY = to;
			for (var el : o.getAsJsonArray("entries")) {
				JsonObject e = el.getAsJsonObject();
				int col;
				try { col = Integer.parseInt(e.get("col").getAsString().replace("#", ""), 16); } catch (Exception x) { col = 0xFFFFFF; }
				Entry en = new Entry(e.get("iid").getAsString(), e.get("cat").getAsString(), e.get("obj").getAsString(), e.get("key").getAsString(),
					e.get("kind").getAsString(), e.get("use").getAsBoolean(), e.get("name").getAsString(), col, e.get("real").getAsString(), e.get("code").getAsInt());
				ENTRIES.add(en); BY.put(en.iid, en);
				if (!en.iid.equals("bm_handbook") && en.real != null && !en.real.isEmpty()) PACKABLE.add(en.real);
			}
			for (String b : List.of("backpack", "vacuum_satchel", "prime_cooler", net.blackmarket.companion.life.Week.ID, "shadow_tether", "vorn_key", "worlds_end_clock", "maw_helm", "starmage_grimoire", "pipshark_tooth", "chubby_tophat", "creeper_monocle", "weevil_acorn", "bloop_shell", "kitsy_bell", "brasswork_key", "golden_cross", "vorn_jammer", "tok_frost", "tok_hex", "tok_saw", "usummons", "wraithfire_heart", "shadow_essence", "vorn_dna")) PACKABLE.add(b);
		} catch (Exception e) {
			org.slf4j.LoggerFactory.getLogger("bmcompanion").warn("Black Market: no Rat Pack data in the jar - the Pack's own menus stay", e);
		}
	}

	public static boolean ready() { return !ENTRIES.isEmpty(); }

	// ---------------------------------------------------------------- reading the datapack's state
	static int score(MinecraftServer s, ServerPlayer p, String obj) {
		Objective o = s.getScoreboard().getObjective(obj);
		if (o == null) return 0;
		ReadOnlyScoreInfo i = s.getScoreboard().getPlayerScoreInfo(p, o);
		return i == null ? 0 : i.value();
	}

	static boolean has(ServerPlayer p, String tag) { return p.entityTags().contains(tag); }

	static String bmId(ItemStack st) {
		CustomData cd = st.get(DataComponents.CUSTOM_DATA);
		if (cd == null) return "";
		var t = cd.copyTag();
		String id = t.getStringOr("bm", "");
		return !id.isEmpty() ? id : t.getStringOr("bm_id", "");
	}

	/** the player carries a Rat Pack (anywhere in their inventory) - the screen does what using one does */
	public static boolean carries(ServerPlayer p) {
		Inventory inv = p.getInventory();
		for (int i = 0; i < inv.getContainerSize(); i++) if (bmId(inv.getItem(i)).equals("partner_wheel")) return true;
		return false;
	}

	/** 8.0j: keybind quick-add — attaches the player's held mainhand item directly to the Rat Pack without needing offhand + Rat Pack in hand */
	static void quickAdd(MinecraftServer s, ServerPlayer p) {
		if (!carries(p)) {
			p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("You need your Rat Pack in your inventory.").withColor(0xE8D8B0));
			return;
		}
		Inventory inv = p.getInventory();
		int slot = inv.getSelectedSlot();
		ItemStack st = inv.getItem(slot);
		if (st.isEmpty()) {
			p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("Hold an item to add it to your Rat Pack.").withColor(0xE8D8B0));
			return;
		}
		String bid = bmId(st);
		if ("partner_wheel".equals(bid)) {
			p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("You can't put the Rat Pack inside itself.").withColor(0xE8D8B0));
			return;
		}
		boolean javaItem = net.blackmarket.companion.life.Bond100.is(st)
			|| net.blackmarket.companion.life.Hearts.isKeepsake(st)
			|| net.blackmarket.companion.life.Tethers.handles(bid)
			|| net.blackmarket.companion.life.Week.ID.equals(bid)
			|| net.blackmarket.companion.life.RoomManager.ID.equals(bid)
			|| net.blackmarket.companion.life.RoomManager.isTool(st);
		if (!javaItem && !PACKABLE.contains(bid) && !goes(st)) {
			p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("The Rat Pack doesn't hold that.").withColor(0xE8D8B0));
			return;
		}
		net.minecraft.network.chat.Component name = st.getHoverName().copy();
		int before = st.getCount();
		put(s, p, slot);
		ItemStack after = inv.getItem(slot);
		int moved = after.isEmpty() ? before : Math.max(0, before - after.getCount());
		if (moved > 0) {
			p.sendOverlayMessage(name.copy().append(net.minecraft.network.chat.Component.literal((moved > 1 ? " x" + moved : "") + " is on your Rat Pack.").withColor(0xFFE08A)));
			Ui.run(s, p, "", "playsound minecraft:item.armor.equip_leather player @s ~ ~ ~ 0.8 1.2");
		} else if (!javaItem) {
			p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("That item is already on your Rat Pack (or full).").withColor(0xE8D8B0));
		}
	}

	/** (life/Stash) where the pack keeps that, and the score that says it has it */
	public static String[] where(String real) { for (Entry e : ENTRIES) if (real.equals(e.real)) return new String[] { e.key, e.obj }; return null; }
	private static String page(String real) { for (Entry e : ENTRIES) if (real.equals(e.real)) return e.cat; return ""; }
	/** 8.0: as many as you like (life/Stash). @return it went on */
	public static boolean more(ServerPlayer p, ItemStack it) { String id = bmId(it); if (it.isEmpty() || !net.blackmarket.companion.life.Stash.takes(id, page(id))) return false; net.blackmarket.companion.life.Stash.add(p, id, it); return true; }
	public static boolean goes(ItemStack it) { String id = bmId(it); return !it.isEmpty() && net.blackmarket.companion.life.Stash.takes(id, page(id)); }
	/** (life/Tethers) the Rat Pack used with it in your other hand */
	public static void offhand(MinecraftServer s, ServerPlayer p) { ItemStack it = p.getInventory().getItem(Inventory.SLOT_OFFHAND); String id = bmId(it); if (where(id) != null) Ui.run(s, p, "THE RAT PACK", "function bm:p277/add"); more(p, p.getInventory().getItem(Inventory.SLOT_OFFHAND)); }
	static CompoundTag snapshot(MinecraftServer s, ServerPlayer p) {
		CompoundTag t = new CompoundTag();
		t.putString("screen", "ratpack");
		int pid = score(s, p, "bm.pid");
		CompoundTag kept = s.getCommandStorage().get(Identifier.fromNamespaceAndPath("bm", "pw")).getCompound("p" + pid).orElse(new CompoundTag());
		ListTag list = new ListTag();
		for (Entry e : ENTRIES) {
			int n = e.obj.equals("bm.pwhb") ? (score(s, p, "bm.pwhb") > 0 ? 1 : 0) : score(s, p, e.obj);
			int extra = net.blackmarket.companion.life.Stash.count(p, e.real); n += extra; if (n <= 0) continue;
			CompoundTag c = new CompoundTag();
			c.putString("iid", e.iid); c.putString("cat", e.cat); c.putString("name", e.name); c.putInt("col", e.col); c.putInt("n", n);
			c.putString("kind", e.kind); c.putBoolean("use", e.use);
			c.putBoolean("takeOnly", TAKE_ONLY.contains(e.cat));
			kept.getCompound(e.key).ifPresent(it -> c.put("item", it.copy())); if (!c.contains("item") && extra > 0) net.minecraft.world.item.ItemStack.CODEC.encodeStart(net.minecraft.resources.RegistryOps.create(net.minecraft.nbt.NbtOps.INSTANCE, s.registryAccess()), net.blackmarket.companion.life.Stash.show(p, e.real)).result().ifPresent(it -> c.put("item", it));
			if (e.kind.equals("carry")) c.putBoolean("on", score(s, p, "bm.rqo_" + e.iid) != 1);
			if (e.kind.equals("worn")) c.putBoolean("on", has(p, "bm.rqw_" + e.iid));
			list.add(c);
		}
		for (var o : net.blackmarket.companion.life.Stash.OWN.entrySet()) { int n = net.blackmarket.companion.life.Stash.count(p, o.getKey()); if (n <= 0) continue; CompoundTag c = new CompoundTag(); c.putString("iid", o.getKey()); c.putString("cat", "rmat"); c.putString("name", o.getValue()); c.putInt("col", o.getKey().equals("vorn_dna") ? 0x5CFF70 : o.getKey().equals("shadow_essence") ? 0xC03050 : 0x5AD0FF); c.putInt("n", n); c.putString("kind", "item"); c.putBoolean("use", false); c.putBoolean("takeOnly", true); net.minecraft.world.item.ItemStack.CODEC.encodeStart(net.minecraft.resources.RegistryOps.create(net.minecraft.nbt.NbtOps.INSTANCE, s.registryAccess()), net.blackmarket.companion.life.Stash.show(p, o.getKey())).result().ifPresent(it -> c.put("item", it)); list.add(c); }
		net.blackmarket.companion.life.Match.entries(p, list);                    // (3.7o: what your Kindred have given you to wear)
		net.blackmarket.companion.life.Week.entry(p, list, CATS.isEmpty() ? "" : CATS.get(0));
		net.blackmarket.companion.life.RoomManager.entry(p, list, CATS.isEmpty() ? "" : CATS.get(0));
		net.blackmarket.companion.life.Heirlooms.entries(p, list, CATS.isEmpty() ? "" : CATS.get(0)); net.blackmarket.companion.life.Tethers.entries(p, list, CATS.isEmpty() ? "" : CATS.get(0));
		net.blackmarket.companion.life.Hearts.keepsakeEntries(p, list);
		t.put("entries", list);
		ListTag cats = new ListTag(); CATS.forEach(c -> cats.add(StringTag.valueOf(c))); t.put("cats", cats);
		ListTag pk = new ListTag(); PACKABLE.forEach(c -> pk.add(StringTag.valueOf(c))); t.put("packable", pk);
		return t;
	}

	// ---------------------------------------------------------------- the presses
	static void handle(MinecraftServer s, ServerPlayer p, CompoundTag ask) {
		String op = ask.getStringOr("op", "");
		if (!carries(p)) { Ui.send(p, closed("You need your Rat Pack with you.")); return; }
		switch (op) {
			case "rp_open" -> {}
			case "rp_use" -> {
				if (net.blackmarket.companion.life.Heirlooms.use(p, ask.getStringOr("iid", "")) || net.blackmarket.companion.life.Tethers.use(p, ask.getStringOr("iid", ""))) return;
				if (net.blackmarket.companion.life.Week.use(p, ask.getStringOr("iid", ""))) return;
				if (net.blackmarket.companion.life.RoomManager.use(p, ask.getStringOr("iid", ""))) return;
				if (net.blackmarket.companion.life.Match.toggle(p, ask.getStringOr("iid", ""))) break;
				Entry e = BY.get(ask.getStringOr("iid", ""));
				if (e != null && count(s, p, e) > 0) Ui.run(s, p, e.iid.equals("pwheel") ? "" : "THE RAT PACK", "tag @s remove bm.rqtb", "function bm:p277/e/" + e.iid);      // (3.2n: the wheel opens its Partners page - not held back as the Pack's own)
			}
			case "rp_take" -> {
				String ask0 = ask.getStringOr("iid", ""), real = BY.get(ask0) == null ? ask0 : BY.get(ask0).real; ItemStack out = net.blackmarket.companion.life.Stash.take(p, real, 64); if (!out.isEmpty()) { if (!p.getInventory().add(out) || !out.isEmpty()) net.blackmarket.companion.life.Stash.add(p, real, out); break; }
				if (net.blackmarket.companion.life.Heirlooms.take(p, ask.getStringOr("iid", "")) || net.blackmarket.companion.life.Tethers.take(p, ask.getStringOr("iid", "")) || net.blackmarket.companion.life.Hearts.takeKeepsake(p, ask.getStringOr("iid", ""))) break;
				if (net.blackmarket.companion.life.Week.take(p, ask.getStringOr("iid", ""))) break;
				if (net.blackmarket.companion.life.RoomManager.take(p, ask.getStringOr("iid", ""))) break;
				Entry e = BY.get(ask.getStringOr("iid", ""));
				if (e != null && count(s, p, e) > 0 && !e.iid.equals("bm_handbook")) Ui.run(s, p, "THE RAT PACK", "function bm:p277/o/" + e.iid);
			}
			case "rp_put" -> put(s, p, ask.getIntOr("slot", -1));
			default -> { return; }
		}
		Ui.send(p, snapshot(s, p));
	}

	static int count(MinecraftServer s, ServerPlayer p, Entry e) {
		return e.obj.equals("bm.pwhb") ? score(s, p, "bm.pwhb") : score(s, p, e.obj);
	}

	/** put on: the stack in that slot goes to the off hand for a moment and the Pack takes it as using the Pack would (p277/add);
	 *  whatever it didn't take goes back to the slot, and the off hand gets back what it held */
	static void put(MinecraftServer s, ServerPlayer p, int slot) {
		Inventory inv = p.getInventory();
		if (slot < 0 || slot >= 36) return;
		ItemStack st = inv.getItem(slot);
		String bid = bmId(st);
		if (net.blackmarket.companion.life.Heirlooms.put(p, st) || net.blackmarket.companion.life.Tethers.put(p, st) || net.blackmarket.companion.life.Hearts.putKeepsake(p, st)) return;
		if (where(bid) == null && more(p, st)) return;
		if (st.isEmpty() || !PACKABLE.contains(bid) && !net.blackmarket.companion.life.Week.ID.equals(bid) && !net.blackmarket.companion.life.RoomManager.ID.equals(bid) && !net.blackmarket.companion.life.RoomManager.isTool(st)) return;
		if (net.blackmarket.companion.life.Week.put(p, st)) return;
		if (net.blackmarket.companion.life.RoomManager.put(p, st)) return;
		ItemStack off = inv.getItem(Inventory.SLOT_OFFHAND);
		inv.setItem(Inventory.SLOT_OFFHAND, st);
		inv.setItem(slot, ItemStack.EMPTY);
		Ui.run(s, p, "THE RAT PACK", "function bm:p277/add");
		ItemStack left = inv.getItem(Inventory.SLOT_OFFHAND);
		more(p, left); inv.setItem(Inventory.SLOT_OFFHAND, off);
		if (!left.isEmpty()) { if (inv.getItem(slot).isEmpty()) inv.setItem(slot, left); else inv.placeItemBackInInventory(left, net.minecraft.util.Prediction.SERVER_ONLY); }
	}

	static CompoundTag closed(String why) {
		CompoundTag t = new CompoundTag(); t.putString("screen", "close"); t.putString("why", why); return t;
	}
}
