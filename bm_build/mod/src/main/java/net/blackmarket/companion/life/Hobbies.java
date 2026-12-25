package net.blackmarket.companion.life;

import net.blackmarket.companion.life.Rooms.Live;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.entity.ShelfBlockEntity;
import net.minecraft.world.phys.Vec3;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 3.7o: WHAT GROWS. The starred ideas the owner said yes to: "hobbies that grow over real days" (each has one; it gets a step further on real days that you call in, and the piece it's on goes up in the room, the next in its place) and "a
 * wall about you" (what you've done together - a boss beaten, a storm sat out, somewhere you've been - hung in an empty item frame, or put on a shelf). Lines: hobbies.txt. It's all named paper: worth nothing to anybody but them.
 */
final class Hobbies {
	private Hobbies() {}

	/** real days called in, for each piece */
	private static final int[] DAYS = { 2, 5, 10 };

	record Piece(Item look, String name) {}
	record Memory(String id, String what, String look) {}

	static String hobby(String key) { var m = Dangers.LINES.get(key); var h = m == null ? null : m.get("hb"); return h == null ? null : h.get(0); }

	private static Piece piece(String key, int stage) {
		String[] p = Dangers.LINES.get(key).get("hb").get(Math.clamp(stage, 1, 3)).split("=", 2);
		return new Piece(BuiltInRegistries.ITEM.getOptional(Identifier.withDefaultNamespace(p[0])).orElse(net.minecraft.world.item.Items.PAPER), p[1]);
	}

	/** (the frame's page) */
	static String page(Live l) {
		String h = hobby(l.r.key);
		if (h == null || l.h == null || l.h.hobbyDays < 1) return null;
		return (h.startsWith("(") ? "Lately: " : "Hobby: ") + h + (l.h.hobbyStage == 0 ? ", just begun." : l.h.hobbyStage == 1 ? ", coming along." : l.h.hobbyStage == 2 ? ", nearly there!" : ", and very good at it, too.");
	}

	private static String mark(Live l, String what) { return l.r.key + ":" + what + ":" + l.r.owner.substring(0, 8); }

	private static ItemStack paper(Live l, Item look, String name, String mark, String lore) {
		ItemStack it = Rooms.keepsake(look);
		it.set(DataComponents.ITEM_NAME, Component.literal(name));
		CompoundTag tag = new CompoundTag(); tag.putString("bmb", mark);
		CustomData.set(DataComponents.CUSTOM_DATA, it, tag);
		it.set(DataComponents.LORE, new ItemLore(List.of(Component.literal(lore).withStyle(s -> s.withColor(0xFF9AC8).withItalic(true)))));
		return it;
	}

	/** is there one marked so in here? (with: put this in its place) */
	private static boolean find(ServerLevel lv, Live l, String mark, ItemStack with) {
		for (List<ItemFrame> fs : List.of(l.scan.hung, l.scan.empty)) for (ItemFrame f : fs) if (f.isAlive() && mark.equals(Rooms.marked(f.getItem()))) { if (with != null) f.setItem(with); return true; }
		for (BlockPos b : l.scan.boxes) if (lv.getBlockEntity(b) instanceof Container c) for (int i = 0; i < c.getContainerSize(); i++) if (mark.equals(Rooms.marked(c.getItem(i)))) {
			if (with != null) { c.setItem(i, with); c.setChanged(); lv.sendBlockUpdated(b, lv.getBlockState(b), lv.getBlockState(b), 3); }
			return true;
		}
		return false;
	}

	/** up in an empty frame, or onto a shelf (or, chest, into its own) */
	private static boolean put(ServerLevel lv, Live l, ItemStack it, boolean chest) {
		for (ItemFrame f : l.scan.empty) if (f.isAlive() && f.getItem().isEmpty()) { f.setItem(it); return true; }
		for (BlockPos b : l.scan.boxes) if (lv.getBlockEntity(b) instanceof ShelfBlockEntity x && !RoomShoes.isRack(lv, b)) for (int i = 0; i < x.getContainerSize(); i++) if (x.getItem(i).isEmpty()) {   // [feet] was: for (BlockPos b : l.scan.boxes) if (lv.getBlockEntity(b) instanceof ShelfBlockEntity x) for (int i = 0; i < x.getContainerSize(); i++) if (x.getItem(i).isEmpty()) {
			x.setItem(i, it); x.setChanged(); lv.sendBlockUpdated(b, lv.getBlockState(b), lv.getBlockState(b), 3); return true;
		}
		BlockPos own = chest ? RoomLife.chest(lv, l) : null;
		if (own != null && lv.getBlockEntity(own) instanceof Container c) for (int i = 0; i < c.getContainerSize(); i++) if (c.getItem(i).isEmpty()) { c.setItem(i, it); c.setChanged(); return true; }
		return false;
	}
	/** (Town) something two of them made, put up in l's room */
	static boolean keep(ServerLevel lv, Live l, Item look, String name, String what, String lore) { boolean y = put(lv, l, paper(l, look, name, mark(l, what), lore), true); if (y) l.scanAt = -1000; return y; }
	/** (Holidays, Welcome) the same, by what it looks like: one of the game's, or a model of the pack's */
	static boolean keep(ServerLevel lv, Live l, String look, String name, String what, String lore) {
		Identifier id = Identifier.parse(look);
		if (!id.getNamespace().equals("bm")) return keep(lv, l, BuiltInRegistries.ITEM.getOptional(id).orElse(net.minecraft.world.item.Items.PAPER), name, what, lore);
		ItemStack it = paper(l, net.minecraft.world.item.Items.PAPER, name, mark(l, what), lore);
		it.set(DataComponents.ITEM_MODEL, id);
		boolean y = put(lv, l, it, false); if (y) l.scanAt = -1000; return y;
	}
	static boolean has(ServerLevel lv, Live l, String what) { return find(lv, l, mark(l, what), null); }
	/** (Holidays) down again, wherever it's got to in here */
	static void drop(ServerLevel lv, Live l, String what) { for (int i = 0; i < 4 && find(lv, l, mark(l, what), ItemStack.EMPTY); i++) { } }
	private static boolean space(ServerLevel lv, Live l) {
		for (ItemFrame f : l.scan.empty) if (f.isAlive() && f.getItem().isEmpty()) return true;
		for (BlockPos b : l.scan.boxes) if (lv.getBlockEntity(b) instanceof ShelfBlockEntity x && !RoomShoes.isRack(lv, b)) for (ItemStack i : x.getItems()) if (i.isEmpty()) return true;   // [feet] was: for (BlockPos b : l.scan.boxes) if (lv.getBlockEntity(b) instanceof ShelfBlockEntity x) for (ItemStack i : x.getItems()) if (i.isEmpty()) return true;
		return false;
	}

	// ================================================================ the hobby
	/** (RoomLife.live, each second its owner's in the room) */
	static void day(Live l) {
		long real = LocalDate.now().toEpochDay();
		if (l.h.hobbyReal == real || !l.h.moved || hobby(l.r.key) == null) return;
		l.h.hobbyReal = real; l.h.hobbyDays++; Rooms.dirty = true;
	}

	private static int due(Live l) { int s = 0; for (int d : DAYS) if (l.h.hobbyDays >= d) s++; return s; }

	/** (RoomLife.choose) what it's to do about any of this, or null */
	static String choose(ServerLevel lv, Live l) {
		if (hobby(l.r.key) == null) return null;
		if (l.h.hobbyDays > 0 && due(l) > l.h.hobbyStage) return "piece";
		if (l.h.hobbyDays > 0 && Life.chance(0.13)) return "hobby";
		long day = Rooms.day(lv);
		if (l.h.wallDay != day && Life.chance(0.3) && space(lv, l) && unhung(lv, l) != null) return "wall";
		if (Life.chance(0.06) && hung(l) != null) return "memory";
		return null;
	}

	/** the next piece, done */
	static boolean finish(ServerLevel lv, Live l, ServerPlayer near, boolean close) {
		if (due(l) <= l.h.hobbyStage) return false;
		int s = l.h.hobbyStage + 1;
		Piece p = piece(l.r.key, s);
		String name = Rooms.info(l.r.key).name(), was = mark(l, "h" + (s - 1));
		ItemStack it = paper(l, p.look, p.name, mark(l, "h" + s), "Made by " + name + ", over many days.");
		if (!(s > 1 && find(lv, l, was, it)) && !put(lv, l, it, true)) return false;
		l.h.hobbyStage = s; Rooms.dirty = true; l.scanAt = -1000;
		Life.particles(l.host, "minecraft:happy_villager", 6);
		String line = Dangers.word(l.r.key, "hb.done");
		if (close && line != null) Words.say(near, l.host, Rooms.with(line, "{piece}", p.name.startsWith("(") ? p.name.substring(1).replaceAll("[).]+$", "") : p.name.matches("(A|An|The) .*") ? Character.toLowerCase(p.name.charAt(0)) + p.name.substring(1) : p.name), Chatter.Kind.ANSWER, "happy", "cheer");
		return true;
	}

	/** what it has in hand while it's at it */
	static String look(Live l) { return BuiltInRegistries.ITEM.getKey(piece(l.r.key, Math.min(3, l.h.hobbyStage + 1)).look).toString(); }

	// ================================================================ the wall
	static List<Memory> memories(Live l) {
		List<Memory> o = new ArrayList<>();
		Bonds.Memo m = Bonds.peek(UUID.fromString(l.r.owner), l.r.key);
		if (m == null) return o;
		if (m.met >= 0) o.add(new Memory("met", "the day we met", "clock"));
		for (String k : m.moments.keySet()) {
			if (k.startsWith("boss:")) o.add(new Memory(k, "the day we beat " + Hearts.the(k.substring(5)), "iron_sword"));
			else if (k.equals("storm")) o.add(new Memory(k, "the night of that storm", "lightning_rod"));
			else if (k.equals("close")) o.add(new Memory(k, "the time we nearly didn't make it", "totem_of_undying"));
		}
		for (String k : m.places.keySet()) if (Hearts.NAMES.containsKey(k)) o.add(new Memory("place:" + k, "our trip to " + Hearts.NAMES.get(k), "filled_map"));
		return o;
	}
	private static String id(Live l, Memory m) { return mark(l, "m" + Integer.toHexString(m.id.hashCode())); }

	private static Memory unhung(ServerLevel lv, Live l) {
		List<Memory> can = new ArrayList<>();
		int up = 0;
		for (Memory m : memories(l)) if (find(lv, l, id(l, m), null)) up++; else can.add(m);
		return can.isEmpty() || up >= 8 ? null : can.get(Rooms.rnd(can.size()));
	}

	static boolean hang(ServerLevel lv, Live l, ServerPlayer near, boolean close) {
		Memory m = unhung(lv, l);
		if (m == null) return false;
		String w = m.what;
		ItemStack it = paper(l, BuiltInRegistries.ITEM.getOptional(Identifier.withDefaultNamespace(m.look)).orElse(net.minecraft.world.item.Items.PAPER), Character.toUpperCase(w.charAt(0)) + w.substring(1), id(l, m),
			Rooms.info(l.r.key).name() + " and " + l.r.ownerName + ".");
		if (!put(lv, l, it, false)) return false;
		l.h.wallDay = Rooms.day(lv); Rooms.dirty = true; l.scanAt = -1000;
		if (close) Words.say(near, l.host, Rooms.with(Dangers.word(l.r.key, "wl.hang"), "{what}", w), Chatter.Kind.ANSWER, "happy", "nod");
		return true;
	}

	/** one of them that's up in a frame */
	static ItemFrame hung(Live l) {
		List<ItemFrame> can = new ArrayList<>();
		for (ItemFrame f : l.scan.hung) { String m = f.isAlive() ? Rooms.marked(f.getItem()) : null; if (m != null && m.startsWith(l.r.key + ":m") && m.endsWith(l.r.owner.substring(0, 8))) can.add(f); }
		return can.isEmpty() ? null : can.get(Rooms.rnd(can.size()));
	}

	static void remember(ServerLevel lv, Live l, ItemFrame f, ServerPlayer near, boolean close) {
		String m = Rooms.marked(f.getItem());
		for (Memory x : memories(l)) if (id(l, x).equals(m)) { if (close && Chatter.quiet(near)) Words.say(near, l.host, Rooms.with(Dangers.word(l.r.key, "wl.look"), "{what}", x.what), Chatter.Kind.ANSWER, "happy", ""); return; }
	}

	/** somewhere to stand and look at it */
	static Vec3 before(Live l, ItemFrame f) {
		BlockPos by = null; double bd = 1e9;
		for (BlockPos b : l.scan.stands) { double d = Math.abs(Math.sqrt(b.distToCenterSqr(f.position())) - 1.9); if (d < bd) { bd = d; by = b; } }
		return by == null ? null : Vec3.atBottomCenterOf(by);
	}
}
