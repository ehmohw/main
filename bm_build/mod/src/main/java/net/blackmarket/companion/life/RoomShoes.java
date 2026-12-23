package net.blackmarket.companion.life;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.blackmarket.companion.body.Crew;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ShelfBlock;
import net.minecraft.world.level.block.entity.ShelfBlockEntity;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * BAREFOOT AT HOME (Barefoot's other half). A shelf down on the floor is a shoe rack: shoes go on it as soon as somebody's in, and stay there while they walk about, till they feel like them again or you call. Now and then
 * they do their toenails, with whatever they fancy. What's on their nails, and the gold you've given them, is kept in a file of its own (bmcompanion_feet.json), so that nothing else in the world's any the wiser.
 */
final class RoomShoes {
	private RoomShoes() {}

	// ------------------------------------------------------------------------------------------------ kept with the world
	private static final class Data { Map<String, Integer> polish = new HashMap<>(); Set<String> gold = new HashSet<>(); boolean off; }
	private static Data data = new Data();
	private static Path file;
	private static boolean dirty;
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	static void load(MinecraftServer s) {
		file = s.getWorldPath(LevelResource.ROOT).resolve("data").resolve("bmcompanion_feet.json");
		data = new Data(); dirty = false; AT.clear();
		try { if (Files.exists(file)) { Data d = GSON.fromJson(Files.readString(file), Data.class); if (d != null && d.polish != null && d.gold != null) data = d; } }
		catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: followers' nails didn't load: {}", e.toString()); }
	}
	static void save() {
		if (!dirty || file == null) return;
		try {
			Files.createDirectories(file.getParent());
			Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
			Files.writeString(tmp, GSON.toJson(data));
			Files.move(tmp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE);
			dirty = false;
		} catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: followers' nails didn't save: {}", e.toString()); }
	}

	/** (Barefoot.command) all of it switched off, for good: kept with the world */
	static boolean disabled() { return data.off; }
	static void disable(boolean off) { data.off = off; dirty = true; for (Feet x : AT.values()) { x.coat = null; x.quick = false; x.lookAt = -1000; x.nextShoes = 0; } save(); }

	/** what's on somebody's toenails (0: nothing): at home, or out on a beach, till it's changed */
	static int polish(String owner, String key) { return data.polish.getOrDefault(owner + "|" + key, 0); }
	private static void setPolish(String owner, String key, int color) { if (color == 0) data.polish.remove(owner + "|" + key); else data.polish.put(owner + "|" + key, color); dirty = true; }
	/** has it the gold you gave it? (till it's cut off) */
	static boolean gold(String owner, String key) { return data.gold.contains(owner + "|" + key); }
	static void setGold(String owner, String key, boolean on) { if (on ? data.gold.add(owner + "|" + key) : data.gold.remove(owner + "|" + key)) dirty = true; }

	// ------------------------------------------------------------------------------------------------ the rack
	private static final class Coat { int color; String name = ""; float yaw; boolean begun; }
	private static final class Feet { boolean quick; int nextShoes, nextNails, lookAt = -1000; Coat coat; List<BlockPos> racks = List.of(); }
	private static final Map<Rooms.Live, Feet> AT = new WeakHashMap<>();
	private static Feet of(Rooms.Live l) { return AT.computeIfAbsent(l, x -> new Feet()); }

	private static boolean low(ServerLevel lv, BlockPos b) { return lv.getBlockEntity(b) instanceof ShelfBlockEntity && lv.getBlockState(b.below()).isFaceSturdy(lv, b.below(), Direction.UP); }

	/** (Rooms.scan) is this shelf for shoes, and not for ornaments? It's down on the floor with nothing on it, and somebody who goes barefoot lives here */
	static boolean rack(ServerLevel lv, BlockPos b, Rooms.Room r) {
		if (disabled() || !low(lv, b) || !((ShelfBlockEntity) lv.getBlockEntity(b)).isEmpty()) return false;
		if (Barefoot.goes(r.key)) return true;
		for (Rooms.Live o : Rooms.LIVE.values()) if (o.scan != null && Barefoot.goes(o.r.key) && o.scan.cells.contains(b)) return true;
		return false;
	}
	/** the ones in l's room with a place on them */
	private static List<BlockPos> racks(ServerLevel lv, Rooms.Live l) {
		Feet x = of(l);
		if (Life.now - x.lookAt < 60) return x.racks;
		x.lookAt = Life.now;
		return x.racks = racks(lv, l.scan);
	}
	private static List<BlockPos> racks(ServerLevel lv, Rooms.Scan s) {
		List<BlockPos> all = new ArrayList<>();
		for (BlockPos c : s.cells) if (lv.getBlockState(c).getBlock() instanceof ShelfBlock && low(lv, c) && s.stands.contains(c.relative(lv.getBlockState(c).getValue(ShelfBlock.FACING)))
			&& ((ShelfBlockEntity) lv.getBlockEntity(c)).getItems().stream().anyMatch(ItemStack::isEmpty)) all.add(c.immutable());
		return all;
	}

	/** (Rooms) its body's going: with its shoes on (dressed), or only to be made again (again: they'll be off already), or gone with you */
	static void leave(Rooms.Live l, TamableAnimal host, boolean dressed, boolean again) {
		boolean off = host != null && Barefoot.off(host);
		Barefoot.leave(host, dressed);
		Feet x = of(l); x.quick = again && off; x.coat = null;
	}

	// ------------------------------------------------------------------------------------------------ its day
	/** (Rooms.doing) true while it's about its feet */
	static boolean doing(ServerLevel lv, Rooms.Live l, Life.S st, ServerPlayer near, boolean close) {
		if (!l.task.startsWith("ft:")) return false;
		if (disabled()) { Rooms.stop(l); return true; }
		TamableAnimal f = l.host; Feet x = of(l);
		if (Barefoot.posed(f)) return true;
		switch (l.task) {
			case "ft:off" -> {                                                                    // (off, and onto the rack)
				if (Barefoot.off(f)) {
					if (close) Words.say(near, f, Barefoot.word(l.r.key, "sh.rack"), Chatter.Kind.REACT, "happy", "");
					x.nextNails = Math.max(x.nextNails, Life.now + 600); Rooms.stop(l); return true;
				}
				if (!st.arrived && Life.now < l.taskUntil) return true;
				int k = st.arrived && l.at != null ? Barefoot.free(lv, l.at) : -1;
				if (k < 0 || !Barefoot.rack(lv, st, l.r.owner, l.at, k, false)) { x.nextShoes = Life.now + 600; Rooms.stop(l); }
			}
			case "ft:on" -> {                                                                     // (and on again: it felt like it)
				if (!Barefoot.off(f)) { x.nextShoes = Life.now + 4000 + Rooms.rnd(5000); Rooms.stop(l); }
				else if (st.arrived) Barefoot.wearAgain(f);
				else if (Life.now > l.taskUntil) Rooms.stop(l);
			}
			default -> {
				if (x.coat != null && x.coat.begun) {
					Coat c = x.coat; x.coat = null;
					x.nextNails = Life.now + 30000 + Rooms.rnd(42000);                                // (a day and a half, or three)
					if (close) Words.say(near, f, c.color == 0 ? Barefoot.word(l.r.key, "sh.bare") : Rooms.with(Objects.requireNonNullElse(Barefoot.word(l.r.key, "sh.nails"), ""), "{color}", c.name), Chatter.Kind.REACT, "happy", "");
					Rooms.stop(l); return true;
				}
				if (!st.arrived && Life.now < l.taskUntil) return true;
				if (!st.arrived || x.coat == null || !Barefoot.off(f) || !Barefoot.nails(f, x.coat.color, x.coat.yaw)) { x.coat = null; x.nextNails = Life.now + 1200; Rooms.stop(l); return true; }
				x.coat.begun = true;
				setPolish(l.r.owner, l.r.key, x.coat.color);
			}
		}
		return true;
	}

	/** (Rooms.live) true if it's off to see to its feet: shoes on the rack as soon as it's home; now and then its nails; and once in a while, shoes on again for a bit. In between it goes about barefoot */
	static boolean live(ServerLevel lv, Rooms.Live l, Life.S st, ServerPlayer near) {
		if (disabled() || !Barefoot.goes(l.r.key)) return false;
		TamableAnimal f = l.host; Feet x = of(l);
		if (l.r.key.equals("keeper")) {                                                           // (hers come and go with the rack)
			if (racks(lv, l).isEmpty()) Barefoot.leave(f, true);
			else if (!Barefoot.off(f) && Barefoot.can(st)) Barefoot.never(st, l.r.owner, true);
		}
		if (l.visiting != null || !Life.free(st) || st.moveTo != null || !l.task.isEmpty()) return false;
		if (Barefoot.off(f)) {
			x.quick = false;
			if (st.lying != 0 || Rooms.night(lv)) return false;
			if (Barefoot.tires(f)) { Rooms.task(l, st, "ft:on", null, Barefoot.seatOf(f), 200); return true; }
			if (x.nextNails == 0) x.nextNails = Life.now + 1200 + Rooms.rnd(2400);
			if (Life.now < x.nextNails || Life.now < l.nextAct || near.distanceTo(f) > 20) return false;
			Coat c = coat(l);
			Vec3 to = c == null ? null : room(l, c);
			if (to == null) { x.nextNails = Life.now + 2400; return false; }
			x.coat = c;
			Rooms.task(l, st, "ft:nails", null, to, 200);
			return true;
		}
		if (!Barefoot.wearer(l.r.key) || Life.now < x.nextShoes || racks(lv, l).isEmpty() || !Barefoot.can(st)) return false;
		for (BlockPos b : racks(lv, l)) {
			int k = Barefoot.free(lv, b);
			if (k < 0) continue;
			if (x.quick || st.lying != 0 || near.distanceTo(f) > 18) { x.quick = false; if (!Barefoot.rack(lv, st, l.r.owner, b, k, true)) x.nextShoes = Life.now + 100; return false; }
			Rooms.task(l, st, "ft:off", b, Barefoot.stand(lv, b, k), 200);
			return true;
		}
		x.nextShoes = Life.now + 200;
		return false;
	}

	/** what color next: one of its own favorites that isn't on already; or, now and then, nothing at all */
	private static Coat coat(Rooms.Live l) {
		List<String> all = Barefoot.words(l.r.key, "sh.colors"), can = new ArrayList<>();
		int on = polish(l.r.owner, l.r.key);
		Coat c = new Coat();
		if (on != 0 && Life.chance(0.15)) return c;
		for (String w : all) if (Integer.parseInt(w.substring(w.indexOf('#') + 1).trim(), 16) != on) can.add(w);
		if (can.isEmpty()) return null;
		String w = can.get(Rooms.rnd(can.size())); int i = w.indexOf('#');
		c.name = w.substring(0, i).trim(); c.color = Integer.parseInt(w.substring(i + 1).trim(), 16);
		return c;
	}
	/** somewhere to sit with its legs out */
	private static Vec3 room(Rooms.Live l, Coat c) {
		List<BlockPos> s = new ArrayList<>(l.scan.stands);
		Collections.shuffle(s);
		for (BlockPos b : s) for (Direction d : Direction.Plane.HORIZONTAL) if (l.scan.stands.contains(b.relative(d)) && l.scan.stands.contains(b.relative(d.getClockWise()))) { c.yaw = d.toYRot(); return Vec3.atBottomCenterOf(b); }
		return null;
	}

	/** (Rooms.page) a line on the frame's page (it's worth no points: it's only nice to have) */
	static void page(List<Component> b, ServerLevel lv, Rooms.Room r, Rooms.Scan s, Rooms.Live l, Crew.Info i) {
		if (disabled() || !Barefoot.goes(r.key)) return;
		int on = polish(r.owner, r.key);
		boolean none = racks(lv, s).isEmpty(), off = l.host != null && Barefoot.off(l.host);
		String w = !Barefoot.wearer(r.key) ? none ? "With a shoe rack (a shelf against the wall, down on the floor), " + i.name() + " goes barefoot." : i.name() + " is barefoot."
			: none && !off ? "A shelf against the wall, down on the floor, makes a shoe rack." : off ? "Shoes on the rack." : "There's a shoe rack.";
		b.add(Component.literal(w).withColor(0xAAAAAA).append(on == 0 ? Component.literal("") : Component.literal("   Toenails: ").withColor(0xAAAAAA).append(Component.literal("\u25A0").withColor(on))));
	}
}
