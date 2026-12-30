package net.blackmarket.companion.life;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
 * [feet] BAREFOOT AT HOME (Barefoot's other half). A shelf down on the floor is a shoe rack: shoes go on it as soon as somebody's in, and stay there while they walk about, till they feel like them again or you call. Now and then
 * they do their toenails, with whatever they fancy. Somebody who calls on somebody else leaves theirs on the host's rack, or by the door, and puts them on again to go. What's on their nails, and the gold you've given them, is kept in a file of its own (bmcompanion_feet.json), so that nothing else in the world's any the wiser.
 */
final class RoomShoes {
	private RoomShoes() {}

	// ------------------------------------------------------------------------------------------------ kept with the world
	static final class Data {
		Map<String, List<Laundry.Load>> basket = new HashMap<>();
		Set<String> open = new HashSet<>(), up = new HashSet<>(), inside = new HashSet<>(), bell = new HashSet<>(), stirrup = new HashSet<>(), lace = new HashSet<>();
		Map<String, String> worn = new HashMap<>();
		Map<String, Footwear.Pair> socks = new HashMap<>();
		Map<String, Long> ran = new HashMap<>(), out = new HashMap<>(), flowerDay = new HashMap<>();
		Map<String, Integer> tread = new HashMap<>(), serial = new HashMap<>(), finish = new HashMap<>(), jewel = new HashMap<>();
		Map<String, String> leg = new HashMap<>();
		Map<String, Integer> polish = new HashMap<>(), third = new HashMap<>(), fourth = new HashMap<>(), pattern = new HashMap<>(), accentMask = new HashMap<>();
		Set<String> gold = new HashSet<>(), polishLock = new HashSet<>(), jewelUnlocked = new HashSet<>(), footLock = new HashSet<>();
		Map<String, String> footLockState = new HashMap<>(), footLockShoe = new HashMap<>();
		Map<String, Footwear.Pair> footLockSock = new HashMap<>();
		Map<String, Nails> nails = new HashMap<>();
		Map<String, Integer> second = new HashMap<>();
		Map<String, int[]> toes = new HashMap<>();          // (5.8: a color of its own on every toe, big one first)
		Map<String, Used> used = new HashMap<>();
		boolean off, polishMenu;
		Set<String> kit = new HashSet<>(), kitOff = new HashSet<>(); Map<String, Long> kitDay = new HashMap<>();
	}
	/** legacy saved field kept for backwards-compatible JSON loading (barefoot progression removed in 4.1h) */
	private static final class Used { int days; long last = -1; boolean own; }
	/** cut: when they were last cut, by the world's time; held: how long they are while there are shears in its room, where they grow no longer (-1: there aren't any); said: the length it's had something to say about */
	private static final class Nails { long cut; int held = -1, said; }
	/** (open: whose rack's had its leather; up: whose rack is up; worn: the pair it's in; inside: whose Ava keeps her day clothes for the house. All Footwear's) */
	static Data data = new Data();
	private static Path file;
	private static MinecraftServer server;
	static boolean dirty;
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	static void load(MinecraftServer s) {
		file = s.getWorldPath(LevelResource.ROOT).resolve("data").resolve("bmcompanion_feet.json");
		data = new Data(); dirty = false; AT.clear(); RACK_CLAIM.clear(); server = s;
		try { if (Files.exists(file)) { Data d = GSON.fromJson(Files.readString(file), Data.class); if (d != null && d.polish != null && d.gold != null && d.nails != null) data = d; if (data.kit == null) data.kit = new HashSet<>(); if (data.kitOff == null) data.kitOff = new HashSet<>(); if (data.kitDay == null) data.kitDay = new HashMap<>(); if (data.basket == null) data.basket = new HashMap<>(); if (data.second == null) data.second = new HashMap<>(); if (data.third == null) data.third = new HashMap<>(); if (data.fourth == null) data.fourth = new HashMap<>(); if (data.pattern == null) data.pattern = new HashMap<>(); if (data.accentMask == null) data.accentMask = new HashMap<>(); if (data.used == null) data.used = new HashMap<>(); if (data.open == null || data.up == null || data.inside == null || data.worn == null) { data.open = new HashSet<>(); data.up = new HashSet<>(); data.inside = new HashSet<>(); data.worn = new HashMap<>(); } if (data.socks == null) data.socks = new HashMap<>(); if (data.ran == null) data.ran = new HashMap<>(); if (data.out == null || data.tread == null || data.serial == null || data.leg == null) { data.out = new HashMap<>(); data.tread = new HashMap<>(); data.serial = new HashMap<>(); data.leg = new HashMap<>(); } if (data.finish == null) data.finish = new HashMap<>(); if (data.jewel == null) data.jewel = new HashMap<>(); if (data.flowerDay == null) data.flowerDay = new HashMap<>(); if (data.bell == null) data.bell = new HashSet<>(); if (data.stirrup == null) data.stirrup = new HashSet<>(); if (data.lace == null) data.lace = new HashSet<>(); if (data.polishLock == null) data.polishLock = new HashSet<>(); if (data.jewelUnlocked == null) data.jewelUnlocked = new HashSet<>(); if (data.footLock == null) data.footLock = new HashSet<>(); if (data.footLockState == null) data.footLockState = new HashMap<>(); if (data.footLockShoe == null) data.footLockShoe = new HashMap<>(); if (data.footLockSock == null) data.footLockSock = new HashMap<>(); } }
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
	static void disable(boolean off) {
		data.off = off; dirty = true;
		RACK_CLAIM.clear();
		for (Feet x : AT.values()) { x.coat = null; x.quick = false; x.lookAt = -1000; x.nextShoes = 0; x.racks = List.of(); }
		// Force immediate room re-scan so floor-level shelves switch cleanly between normal storage shelves (off) and shoe racks (on).
		for (Rooms.Live l : Rooms.LIVE.values()) l.scanAt = 0;
		if (off) {
			Rack.stopping();
			Footwear.lockoutAll();
		} else {
			Footwear.racks();
		}
		save();
	}

	/** what's on somebody's toenails (0: nothing): at home, or out on a beach, till it's changed */
	static int polish(String owner, String key) { return data.polish.getOrDefault(owner + "|" + key, 0); }
	private static void setPolish(String owner, String key, int color) { if (color == 0) data.polish.remove(owner + "|" + key); else data.polish.put(owner + "|" + key, color); if (data.toes != null) data.toes.remove(owner + "|" + key); dirty = true; }
	static boolean polishMenuOn() { return !disabled() && data.polishMenu; }
	static void setPolishMenu(boolean on) { data.polishMenu = on; dirty = true; save(); }
	/** True only when the follower currently has a live shoe rack in their room (removing all racks locks out barefoot/footwear content). */
	static boolean hasRack(String owner, String key) { return !disabled() && owner != null && key != null && data.up.contains(owner + "|" + key); }
	static boolean polishLocked(String owner, String key) { return data.polishLock.contains(owner + "|" + key); }
	static void setPolishLocked(String owner, String key, boolean on) { if (on ? data.polishLock.add(owner + "|" + key) : data.polishLock.remove(owner + "|" + key)) dirty = true; }
	/** 4.1h: Barefoot progression removed — all polishes and anklets/jewelry are available from the start. */
	static boolean jewelUnlocked(String owner, String key) { return true; }
	static void unlockJewel(String owner, String key) { if (data.jewelUnlocked.add(owner + "|" + key)) dirty = true; }
	/** 4.1h: Per-follower home footwear lock (keeps chosen shoes/socks/barefoot at home; bedtime removal & dynamic field changes still allowed). */
	static boolean footLocked(String owner, String key) { return owner != null && key != null && (Barefoot.barefooter(key) || data.footLock.contains(owner + "|" + key)); }
	static String footLockState(String owner, String key) { return owner == null || key == null ? null : data.footLockState.getOrDefault(owner + "|" + key, Barefoot.barefooter(key) ? "bare" : null); }
	static String footLockShoe(String owner, String key) { return owner == null || key == null ? "" : data.footLockShoe.getOrDefault(owner + "|" + key, ""); }
	static Footwear.Sock footLockSock(String owner, String key) {
		if (owner == null || key == null) return null;
		Footwear.Pair p = data.footLockSock.get(owner + "|" + key);
		return p == null ? null : new Footwear.Sock(p.model, p.a, p.b, p.name);
	}
	static void setFootLockChoice(String owner, String key, String state, String shoeKind, Footwear.Sock sock) {
		if (owner == null || key == null || !footLocked(owner, key)) return;
		String id = owner + "|" + key;
		data.footLockState.put(id, state);
		if ("shoes".equals(state)) {
			data.footLockShoe.put(id, shoeKind == null ? "" : shoeKind);
			data.footLockSock.remove(id);
		} else if ("socks".equals(state) && sock != null) {
			Footwear.Pair p = new Footwear.Pair();
			p.model = sock.model(); p.name = sock.name(); p.a = sock.a(); p.b = sock.b(); p.since = time();
			data.footLockSock.put(id, p);
			data.footLockShoe.remove(id);
		} else {
			data.footLockShoe.remove(id);
			data.footLockSock.remove(id);
		}
		dirty = true;
	}
	static boolean toggleFootLock(Rooms.Live l) {
		if (l == null) return false;
		String owner = l.r.owner, key = l.r.key, id = owner + "|" + key;
		if (Barefoot.barefooter(key)) { setFootLockChoice(owner, key, "bare", "", null); return true; }      // (hers is always as you've said: back to bare feet)
		if (data.footLock.remove(id)) {
			data.footLockState.remove(id);
			data.footLockShoe.remove(id);
			data.footLockSock.remove(id);
			dirty = true;
			return false;
		}
		data.footLock.add(id);
		String state = "shoes";
		String shoe = Footwear.effectiveKind(owner, key);
		Footwear.Sock sock = null;
		TamableAnimal host = l.host;
		if (host != null && !host.isRemoved()) {
			if (Footwear.handing(l) || l.task.equals("ft:on")) {
				state = "shoes";
				shoe = Footwear.pendingShoe(l);
			} else if (l.task.equals("ft:off") || l.task.equals("ft:socks")) {
				Footwear.Sock want = Footwear.pendingWant(l);
				if (want != null) { state = "socks"; sock = want; }
				else state = "bare";
			} else if (key.equals("keeper")) {
				String k = Footwear.kind(owner, key);
				if (!k.isEmpty()) { state = "shoes"; shoe = k; }
				else if (Barefoot.sock(host) instanceof Footwear.Sock sk) { state = "socks"; sock = sk; }
				else state = "bare";
			} else if (Barefoot.off(host)) {
				if (Barefoot.sock(host) instanceof Footwear.Sock sk) { state = "socks"; sock = sk; }
				else state = "bare";
			} else {
				state = "shoes";
				shoe = Footwear.effectiveKind(owner, key);
			}
		} else {
			TamableAnimal tgt = Accessories.liveTarget(l);
			if (tgt != null && Footwear.isFieldBare(tgt)) state = "bare";
			else if (Footwear.kept(owner, key) instanceof Footwear.Sock sk) { state = "socks"; sock = sk; }
			else { state = "shoes"; shoe = Footwear.kind(owner, key); }
		}
		setFootLockChoice(owner, key, state, shoe, sock);
		return true;
	}
	static String footLockSummary(String owner, String key) {
		String s = footLockState(owner, key);
		if ("bare".equals(s)) return "barefoot";
		if ("socks".equals(s)) {
			Footwear.Sock sk = footLockSock(owner, key);
			return sk != null ? sk.name() : "socks";
		}
		String sh = footLockShoe(owner, key);
		return sh.isEmpty() ? "shoes" : switch (sh) { case "sandal" -> "sandals"; case "flip" -> "flip-flops"; case "slipper" -> "slippers"; case "lace" -> "lace-up sandals"; case "loafer" -> "loafers"; case "rain" -> "rain boots"; case "snow" -> "snow boots"; case "trek" -> "adventure boots"; default -> "shoes"; };
	}
	static int pattern(String owner, String key) { return data.pattern.getOrDefault(owner + "|" + key, 0); }
	static void setPattern(String owner, String key, int p) { String id = owner + "|" + key; if (p <= 0) data.pattern.remove(id); else data.pattern.put(id, p); dirty = true; }
	static int third(String owner, String key) { return data.third.getOrDefault(owner + "|" + key, 0); }
	static void setThird(String owner, String key, int c) { String id = owner + "|" + key; if (c == 0) data.third.remove(id); else data.third.put(id, c); dirty = true; }
	static int fourth(String owner, String key) { return data.fourth.getOrDefault(owner + "|" + key, 0); }
	static void setFourth(String owner, String key, int c) { String id = owner + "|" + key; if (c == 0) data.fourth.remove(id); else data.fourth.put(id, c); dirty = true; }
	static int accentMask(String owner, String key) { return data.accentMask.getOrDefault(owner + "|" + key, 0) & 31; }
	static void setAccentMask(String owner, String key, int mask) { String id = owner + "|" + key; mask &= 31; if (mask == 0) data.accentMask.remove(id); else data.accentMask.put(id, mask); dirty = true; }
	/** the color on every other toe (the same as the rest, unless it's two-tone) */
	static int second(String owner, String key, int color) { int c = data.second.getOrDefault(owner + "|" + key, 0); return c == 0 || polish(owner, key) != color ? color : c; }
	/** Per-toe colors (indices 0..4 = Big Toe -> Pinky Toe) driven by accentMask; falls back to alternating two-tone when accentMask is 0. */
	static List<Integer> toeColors(String owner, String key, int primary) {
		if (primary == 0) return List.of();
		int[] own = toes(owner, key); if (own != null) return List.of(own[0], own[1], own[2], own[3], own[4]);
		int sec = second(owner, key, primary);
		int mask = accentMask(owner, key);
		if (mask == 0) return List.of(primary, sec, primary, sec, primary);
		return List.of(
			(mask & 1) != 0 ? sec : primary,
			(mask & 2) != 0 ? sec : primary,
			(mask & 4) != 0 ? sec : primary,
			(mask & 8) != 0 ? sec : primary,
			(mask & 16) != 0 ? sec : primary
		);
	}

	/**
	 * 5.8, the owner: "Allie actually really likes being barefoot and fun, multicolored polishes"; "add rainbow polishes for the female followers. They can also paint each toe in any different color now". Sets of five, a toe each. In shoes.txt a color that's a set is "its name #first #-n":
	 * the n'th of these; 9 is any five there are.
	 */
	static final String[] SET_NAMES = { "Rainbow", "Superhero", "Candy shop", "Sunset", "Mermaid", "Comic book", "Spring garden", "Autumn leaves" };
	static final int[][] SETS = { { 0xE8362E, 0xFF9A2A, 0xFFE23A, 0x3AC84A, 0x2A7AF0 }, { 0xE8262E, 0xFFD21E, 0x2468F0, 0xE8262E, 0xFFD21E }, { 0xFF8AC8, 0x9AF0D0, 0xFFF08A, 0xC8A8FF, 0xFFB88A }, { 0xFFD24A, 0xFF9A3C, 0xFF6A5A, 0xD84A9A, 0x6A3AB0 },
		{ 0x2AD0C8, 0x3A9AF0, 0x9A7AF0, 0x5AE0A0, 0xF0E8FF }, { 0x18C8F0, 0xFF3AA8, 0xFFE81E, 0x1E1E28, 0xFFFFFF }, { 0xF8B8D8, 0xFFF0A0, 0xB8E8A8, 0xC8B8F8, 0xFFFFFF }, { 0xB8321E, 0xE8782A, 0xF0B83A, 0x8A5A2A, 0x6A7A2A } };
	private static final int[] ANY = { 0xE8362E, 0xFF9A2A, 0xFFE23A, 0x8AE03A, 0x2AB86A, 0x2AD0C8, 0x3AB3F0, 0x2A5AF0, 0x8A4AF0, 0xE04AD0, 0xFF8AC0, 0xFFFFFF };
	static int[] toes(String owner, String key) { int[] t = data.toes == null ? null : data.toes.get(owner + "|" + key); return t == null || t.length < 5 || polish(owner, key) == 0 ? null : t; }
	static void setToes(String owner, String key, int[] t) { setPolish(owner, key, t[0]); if (data.toes == null) data.toes = new HashMap<>(); data.toes.put(owner + "|" + key, t.clone()); dirty = true; }
	static int[] anyFive() { List<Integer> l = new ArrayList<>(); for (int c : ANY) l.add(c); Collections.shuffle(l); int[] t = new int[5]; for (int i = 0; i < 5; i++) t[i] = l.get(i); return t; }
	/** (as a coat goes on) its other color, or the set it is */
	private static void also(String owner, String key, int second) { if (second < 0) { data.second.remove(owner + "|" + key); setToes(owner, key, second == -9 ? anyFive() : SETS[Math.min(SETS.length, -second) - 1]); } else if (second != 0) data.second.put(owner + "|" + key, second); else data.second.remove(owner + "|" + key); }

	/** has it the gold you gave it? (till it's cut off) */
	static boolean gold(String owner, String key) { return data.gold.contains(owner + "|" + key) || jewel(owner, key) == 1; }
	static void setGold(String owner, String key, boolean on) {
		if (on ? data.gold.add(owner + "|" + key) : data.gold.remove(owner + "|" + key)) dirty = true;
		if (on) { setJewel(owner, key, 1); unlockJewel(owner, key); }
		else if (jewel(owner, key) == 1) setJewel(owner, key, 0);
	}

	static void setPolishPublic(String owner, String key, int color) { setPolish(owner, key, color); }
	static void setSecond(String owner, String key, int color) {
		String id = owner + "|" + key;
		if (color == 0) data.second.remove(id); else data.second.put(id, color);
		dirty = true;
	}
	static int finish(String owner, String key) { return data.finish.getOrDefault(owner + "|" + key, 0); }
	static void setFinish(String owner, String key, int fin) {
		String id = owner + "|" + key;
		if (fin <= 0) data.finish.remove(id); else data.finish.put(id, fin);
		dirty = true;
	}
	static int jewel(String owner, String key) {
		String id = owner + "|" + key;
		int j = data.jewel.getOrDefault(id, 0);
		if (j == 0 && data.gold.contains(id)) return 1;
		// Flower-chain anklet wilts after 2 in-game days
		if (j == 5) {
			long day = data.flowerDay.getOrDefault(id, -1L);
			if (day >= 0 && Ties.today() - day >= 2) { data.jewel.remove(id); data.flowerDay.remove(id); dirty = true; return 0; }
		}
		return j;
	}
	static void setJewel(String owner, String key, int j) {
		String id = owner + "|" + key;
		if (j <= 0) { data.jewel.remove(id); data.gold.remove(id); data.flowerDay.remove(id); }
		else {
			data.jewel.put(id, j);
			if (j == 1) data.gold.add(id); else data.gold.remove(id);
			if (j == 5) data.flowerDay.put(id, Ties.today()); else data.flowerDay.remove(id);
		}
		dirty = true;
	}
	static boolean bell(String owner, String key) { return data.bell.contains(owner + "|" + key); }
	static void setBell(String owner, String key, boolean on) { if (on ? data.bell.add(owner + "|" + key) : data.bell.remove(owner + "|" + key)) dirty = true; }
	static boolean hasStirrup(String owner, String key) { return data.stirrup.contains(owner + "|" + key); }
	static void unlockStirrup(String owner, String key) { if (data.stirrup.add(owner + "|" + key)) dirty = true; }
	static boolean hasLace(String owner, String key) { return data.lace.contains(owner + "|" + key); }
	static void unlockLace(String owner, String key) { if (data.lace.add(owner + "|" + key)) dirty = true; }

	// ------------------------------------------------------------------------------------------------ how long they've grown
	/** the owner's: "Their toenails can visibly grow longer if the player doesn't leave a pair of shears in their room (3 tiers). They won't mind and there's no penalty to longer nails"; and then: "only 1 stage". Two days of the world's own time (a night slept
	 *  through isn't one, and the clock put back does nothing), and that's as long as they get. With shears in a chest in its room it keeps them short, and the shears stay where they are */
	private static final long[] GROWN = { 0, 48000 };
	static long time() { return server == null ? 0 : server.overworld().getGameTime(); }
	private static Nails nails(String owner, String key) { return data.nails.computeIfAbsent(owner + "|" + key, k -> { Nails n = new Nails(); n.cut = time(); dirty = true; return n; }); }
	/** 0 (short) or 1 (grown): at home, or out on a beach */
	static int length(String owner, String key) {
		Nails n = nails(owner, key); int g = 0;
		while (g < GROWN.length - 1 && time() - n.cut >= GROWN[g + 1]) g++;
		return n.held >= 0 ? Math.min(g, n.held) : g;
	}
	private static void cut(String owner, String key) { Nails n = nails(owner, key); n.cut = time(); n.said = 0; if (n.held > 0) n.held = 0; dirty = true; }
	private static boolean shears(ServerLevel lv, Rooms.Live l) {
		for (BlockPos b : l.scan.boxes) if (lv.getBlockEntity(b) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity c) for (int k = 0; k < c.getContainerSize(); k++) if (c.getItem(k).is(net.minecraft.world.item.Items.SHEARS)) return true;
		return false;
	}
	/** (live, now and then) are there shears for it? And a word when they're longer than they were: it likes them */
	private static final Map<String, Integer> LAST_LB_FORM = new HashMap<>();
	/** 4.2b: Immediately refresh Lightbringer's shoe rack & worn footwear when bm.lhform (0=female, 1=male) toggles. */
	static void syncLightbringer(ServerLevel lv, Rooms.Live l) {
		if (l == null || !l.r.key.equals("lightbringer")) return;
		int cur = Barefoot.lightbringerForm(l.r.owner);
		Integer prev = LAST_LB_FORM.put(l.r.owner, cur);
		if (prev == null || prev == cur) return;
		String id = l.r.owner + "|lightbringer";
		String worn = data.worn.getOrDefault(id, "");
		if (cur == 1) {
			// Switching female -> male: enforce closed-toe only, no bare feet, no polish/anklets, 3 male sock colors only
			if (Footwear.isOpenToe(worn)) { data.worn.put(id, "loafer"); dirty = true; }
			data.polish.remove(id); data.second.remove(id); data.third.remove(id); data.fourth.remove(id);
			data.finish.remove(id); data.jewel.remove(id); data.gold.remove(id); data.bell.remove(id);
			if ("bare".equals(data.footLockState.get(id))) { data.footLockState.put(id, "socks"); dirty = true; }
			Footwear.Sock sk = Footwear.kept(l.r.owner, "lightbringer");
			if (sk == null || !Footwear.isMaleSock(sk)) Footwear.wears(l.r.owner, "lightbringer", Footwear.maleSockFor(l.r.owner, "lightbringer"));
			if (l.host != null && Barefoot.off(l.host)) Barefoot.sockNow(l.host, Footwear.maleSockFor(l.r.owner, "lightbringer"));
			dirty = true;
		}
		if (l.host != null) { Barefoot.reshoe(l.host); Barefoot.redress(l.host); }
		Rack.keep(lv, l, hasRack(l.r.owner, "lightbringer") && Rooms.here(l));
	}
	static void grow(ServerLevel lv, Rooms.Live l, Feet x, ServerPlayer near) {
		if (Barefoot.isMaleFoot(l.r.owner, l.r.key)) return;
		if (Life.now < x.nextLook) return;
		x.nextLook = Life.now + 60;
		String o = l.r.owner, key = l.r.key; Nails n = nails(o, key); int g = length(o, key);
		boolean kit = shears(lv, l);
		if (kit && n.held < 0) { n.held = g; dirty = true; }
		else if (!kit && n.held >= 0) { n.cut = Math.max(n.cut, time() - GROWN[Math.min(n.held, GROWN.length - 1)]); n.held = -1; dirty = true; }        // (gone again: on they grow, from as long as they are)
		if (kit && g > 0 && !Barefoot.off(l.host) && racks(lv, l).isEmpty()) { cut(o, key); return; }                         // (no rack, so nobody's to see it: but it's done)
		if (g > n.said && Barefoot.off(l.host) && !Barefoot.posed(l.host) && near.distanceTo(l.host) < 9 && Words.say(near, l.host, Barefoot.word(key, "sh.long"), Chatter.Kind.REACT, "happy", "")) { n.said = g; dirty = true; }
	}
	/** (/bmcompanion town grow) grown, there and then */
	static boolean longer(Rooms.Live l) {
		Nails n = nails(l.r.owner, l.r.key); int g = length(l.r.owner, l.r.key);
		if (!Barefoot.goes(l.r.key) || Barefoot.isMaleFoot(l.r.owner, l.r.key) || g >= GROWN.length - 1) return false;
		n.cut = time() - GROWN[g + 1]; if (n.held >= 0) n.held = g + 1; dirty = true; return true;
	}
	/** (Week) after spa night: a fresh coat (and optional finish/anklet), if it's barefoot, picked at random from all polishes & anklets */
	static void pampered(Rooms.Live l) {
		if (disabled() || !Barefoot.goes(l.r.key) || Barefoot.isMaleFoot(l.r.owner, l.r.key) || !hasRack(l.r.owner, l.r.key) || !Barefoot.off(l.host) || !Barefoot.bare(l.host) && !l.r.key.equals("keeper")) return;
		Coat c = coat(l);
		if (c != null && c.color != 0) {
			setPolish(l.r.owner, l.r.key, c.color);
			also(l.r.owner, l.r.key, c.second); setAccentMask(l.r.owner, l.r.key, c.accent);
			if (c.finish >= 0) setFinish(l.r.owner, l.r.key, c.finish);
			if (c.jewel >= 0) setJewel(l.r.owner, l.r.key, c.jewel);
			dirty = true;
			Barefoot.redress(l.host);
		}
	}
	/** (/bmcompanion town trim) */
	static boolean trims(Rooms.Live l) { if (l.host == null || !Barefoot.off(l.host) || nails(l.r.owner, l.r.key).held < 0) return false; of(l).trimNow = true; of(l).nextTrim = 0; l.nextAct = 0; return true; }

	// ------------------------------------------------------------------------------------------------ the rack
	private static final class Coat { boolean trim, bold; int color, second, finish, jewel, accent; String name = ""; float yaw; boolean begun; }
	private static final class Feet {
		boolean quick, trimNow, show; int nextLook, nextTrim, nextShoes, nextNails, holdUntil, lookAt = -1000; Coat coat; List<BlockPos> racks = List.of(); final Map<BlockPos, Integer> cannot = new HashMap<>();      // (cannot: a shelf it couldn't get to, till when)
		int guest, until, nextCold, nextBed; BlockPos rack; int slot; Vec3 spot; float yaw;                                  // (calling on somebody: 1 on its way to leave them, 2 taking them off, 3 done, 4 kept on, 5 going back for them)
	}
	private static final Map<Rooms.Live, Feet> AT = new WeakHashMap<>();
	private static Feet of(Rooms.Live l) { return AT.computeIfAbsent(l, x -> new Feet()); }

	static boolean low(ServerLevel lv, BlockPos b) { return lv.getBlockEntity(b) instanceof ShelfBlockEntity && lv.getBlockState(b.below()).isFaceSturdy(lv, b.below(), Direction.UP); }

	/** is this block a shelf designated as a shoe rack (floor-level shelf or holding shoes)? */
	static boolean isRack(ServerLevel lv, BlockPos b) { return !disabled() && (low(lv, b) || Rack.stood(b)); }

	/** (Rooms.scan) is this shelf for shoes, and not for ornaments? Every floor-level shelf is designated as a shoe rack (for residents and barefoot guests alike) */
	static boolean rack(ServerLevel lv, BlockPos b, Rooms.Room r) {
		return isRack(lv, b);
	}
	/** 1 shoe rack (floor-level shelf block) exclusively owned per follower, even in shared rooms. */
	private static final Map<String, BlockPos> RACK_CLAIM = new HashMap<>();
	private static final Map<String, String> RACK_DIM = new HashMap<>();
	private static boolean validShelf(ServerLevel lv, BlockPos c) {
		return lv.isLoaded(c) && lv.getBlockState(c).getBlock() instanceof ShelfBlock && low(lv, c)
			&& ((ShelfBlockEntity) lv.getBlockEntity(c)).getItems().stream().anyMatch(ItemStack::isEmpty);
	}
	static void releaseMissingRacks(Set<String> activeIds) {
		RACK_CLAIM.entrySet().removeIf(e -> !activeIds.contains(e.getKey()));
		RACK_DIM.entrySet().removeIf(e -> !activeIds.contains(e.getKey()));
	}
	static BlockPos claimedRack(Rooms.Live l) { return l == null ? null : RACK_CLAIM.get(l.r.owner + "|" + l.r.key); }
	private static boolean claimedByOther(String dim, BlockPos b, String myId) {
		for (var e : RACK_CLAIM.entrySet()) {
			if (!e.getKey().equals(myId) && b.equals(e.getValue()) && dim.equals(RACK_DIM.get(e.getKey()))) return true;
		}
		return false;
	}
	/** the single floor-level shelf exclusively assigned to l (or empty if every shelf in a shared room is taken) */
	private static List<BlockPos> racks(ServerLevel lv, Rooms.Live l) {
		Feet x = of(l);
		if (Life.now - x.lookAt < 40 && !x.racks.isEmpty() && validShelf(lv, x.racks.get(0))) return x.racks;
		x.lookAt = Life.now;
		if (disabled() || l.scan == null) return x.racks = List.of();
		String id = l.r.owner + "|" + l.r.key, dim = l.r.dim;
		BlockPos held = RACK_CLAIM.get(id);
		if (held != null && dim.equals(RACK_DIM.get(id)) && l.scan.cells.contains(held) && validShelf(lv, held)
			&& l.scan.stands.contains(held.relative(lv.getBlockState(held).getValue(ShelfBlock.FACING)))
			&& !claimedByOther(dim, held, id)) {
			return x.racks = List.of(held);
		}
		RACK_CLAIM.remove(id);
		RACK_DIM.remove(id);
		List<BlockPos> cands = racks(lv, l.scan);
		cands.sort(java.util.Comparator.comparingLong(BlockPos::asLong));
		for (BlockPos b : cands) {
			if (!claimedByOther(dim, b, id)) {
				BlockPos imm = b.immutable();
				RACK_CLAIM.put(id, imm);
				RACK_DIM.put(id, dim);
				return x.racks = List.of(imm);
			}
		}
		return x.racks = List.of();
	}
	static List<BlockPos> shelves(ServerLevel lv, Rooms.Live l) { return racks(lv, l); }
	private static List<BlockPos> racks(ServerLevel lv, Rooms.Scan s) {
		if (disabled()) return List.of();
		List<BlockPos> all = new ArrayList<>();
		for (BlockPos c : s.cells) if (lv.isLoaded(c) && lv.getBlockState(c).getBlock() instanceof ShelfBlock && low(lv, c) && s.stands.contains(c.relative(lv.getBlockState(c).getValue(ShelfBlock.FACING)))
			&& ((ShelfBlockEntity) lv.getBlockEntity(c)).getItems().stream().anyMatch(ItemStack::isEmpty)) all.add(c.immutable());
		return all;
	}

	/** (Rooms) its body's going: with its shoes on (dressed), or only to be made again (again: they'll be off already), or gone with you */
	static void leave(Rooms.Live l, TamableAnimal host, boolean dressed, boolean again) {
		boolean off = host != null && Barefoot.off(host);
		Barefoot.leave(host, dressed);
		Feet x = of(l); x.quick = again && off; x.coat = null; x.guest = 0;
	}

	// ------------------------------------------------------------------------------------------------ its day
	/** (Rooms.doing) true while it's about its feet */
	static boolean doing(ServerLevel lv, Rooms.Live l, Life.S st, ServerPlayer near, boolean close) {
		if (!l.task.startsWith("ft:")) return false;
		if (disabled() || !hasRack(l.r.owner, l.r.key)) { Rooms.stop(l); return true; }
		TamableAnimal f = l.host; Feet x = of(l);
		if (Barefoot.posed(f)) return true;
		if (l.task.equals("ft:hand")) { if (!Footwear.handing(l)) Rooms.stop(l); return true; }                 // (Footwear.hands sees to it)
		if (l.task.equals("ft:socks") || l.task.equals("ft:tidy")) { Footwear.doing(lv, l, st, near, close); return true; }
		switch (l.task) {
			case "ft:off" -> {                                                                    // (off, and onto the rack)
				if (Barefoot.off(f)) {
					Footwear.loose(l);
					if (x.holdUntil > Life.now) Barefoot.till(f, Math.max(x.holdUntil, Life.now + 12000));
					if (close) Words.say(near, f, Barefoot.word(l.r.key, "sh.rack"), Chatter.Kind.REACT, "happy", "");
					x.nextShoes = Math.max(x.nextShoes, Life.now + 6000);
					x.nextNails = Math.max(x.nextNails, Life.now + 600); Rooms.stop(l); return true;
				}
				int k = l.at == null ? -1 : (l.r.key.equals("leo") && Footwear.effectiveKind(l.r.owner, l.r.key).isEmpty() ? Barefoot.freeTop(lv, l.at) : Barefoot.free(lv, l.at));
				Vec3 to = k < 0 ? null : Barefoot.stand(lv, l.at, k);
				if (to != null && walking(l, st, to)) return true;
				if (to == null || !Barefoot.rack(lv, st, l.r.owner, l.at, k, false)) {                // (no way to it, or it's full: on they stay, and another shelf next time)
					if (l.at != null) x.cannot.put(l.at, Life.now + 6000);
					x.nextShoes = Life.now + 2400; st.moveTo = null; Rooms.stop(l);
				}
			}
			case "ft:on" -> {                                                                     // (and on again: it felt like it)
				if (!Barefoot.off(f)) { x.nextShoes = Math.max(x.holdUntil, Life.now + 4000 + Rooms.rnd(5000)); Rooms.stop(l); }
				else if (!walking(l, st, Barefoot.seatOf(f))) {
					if (Barefoot.there(f, Barefoot.seatOf(f))) Barefoot.wearAgain(f);
					else { Barefoot.notNow(f); st.moveTo = null; Rooms.stop(l); }
				}
			}
			case "ft:show" -> {                                                                   // (over to you, to be admired)
				if (st.moveTo != null && Life.now < l.taskUntil) return true;
				if (close && near.distanceTo(f) < 6) { st.lookId = near.getId(); st.lookUntil = Life.now + 100; Life.gesture(f, "spin", 24, -1); Life.face(f, st.r, "happy", 100); Words.say(near, f, Barefoot.word(l.r.key, "sh.show"), Chatter.Kind.ANSWER, "happy", ""); }
				Rooms.stop(l);
			}
			case "ft:rug" -> { if (st.moveTo == null || Life.now > l.taskUntil) { Life.face(f, st.r, "happy", 60); Rooms.stop(l); } }
			default -> {
				if (x.coat != null && x.coat.begun) {
					Coat c = x.coat; x.coat = null;
					if (c.trim) { x.nextNails = Math.max(x.nextNails, Life.now + 1200); if (close) Words.say(near, f, Barefoot.word(l.r.key, "sh.trim"), Chatter.Kind.REACT, "happy", ""); Rooms.stop(l); return true; }
					if (c.bold) { x.show = true; x.nextNails = Life.now + 16000 + Rooms.rnd(20000); Rooms.stop(l); return true; }
					x.nextNails = Life.now + 30000 + Rooms.rnd(42000);                                // (a day and a half, or three)
					if (close) Words.say(near, f, c.color == 0 ? Barefoot.word(l.r.key, "sh.bare") : Rooms.with(Objects.requireNonNullElse(Barefoot.word(l.r.key, "sh.nails"), ""), "{color}", c.name), Chatter.Kind.REACT, "happy", "");
					Rooms.stop(l); return true;
				}
				if (!st.arrived && Life.now < l.taskUntil) return true;
				if (!st.arrived || x.coat == null || !Barefoot.off(f) || !(x.coat.trim ? Barefoot.trim(f, x.coat.yaw) : Barefoot.nails(f, x.coat.color, x.coat.yaw))) { if (l.task.equals("ft:trim")) x.nextTrim = Life.now + 600; else x.nextNails = Life.now + 1200; x.coat = null; Rooms.stop(l); return true; }
				x.coat.begun = true;
				if (x.coat.trim) cut(l.r.owner, l.r.key); else { setPolish(l.r.owner, l.r.key, x.coat.color); also(l.r.owner, l.r.key, x.coat.second); setAccentMask(l.r.owner, l.r.key, x.coat.accent); if (x.coat.finish >= 0) setFinish(l.r.owner, l.r.key, x.coat.finish); if (x.coat.jewel >= 0) setJewel(l.r.owner, l.r.key, x.coat.jewel); dirty = true; }
			}
		}
		return true;
	}

	/** 4.1h: 5–10 minutes (6,000–12,000 ticks) hold for player-chosen footwear/socks/barefoot when unlocked at home. */
	static int holdDuration() { return 6000 + Rooms.rnd(6000); }
	static int holdHome(Rooms.Live l) {
		int until = Life.now + holdDuration();
		holdHomeUntil(l, until);
		return until;
	}
	static void holdHomeUntil(Rooms.Live l, int until) {
		Feet x = of(l);
		x.holdUntil = Math.max(x.holdUntil, until);
		x.nextShoes = Math.max(x.nextShoes, until);
	}
	static boolean holdingHome(Rooms.Live l) { return l != null && Life.now < of(l).holdUntil; }
	/** (Footwear) it's just been given those: they stay on 5–10 minutes */
	static void keepOn(Rooms.Live l) { holdHome(l); }
	/** (Footwear.applyArrived) pause briefly after arriving home in field shoes before animating them off */
	static void delayNextShoes(Rooms.Live l, int ticks) { Feet x = of(l); x.nextShoes = Math.max(x.nextShoes, Life.now + ticks); x.quick = false; }
	private static void to(Rooms.Live l, Life.S st, String what, BlockPos at, Vec3 to) { Rooms.task(l, st, what, at, null, 300); Life.go(st, to, 0, 0.65); }
	/** still on its way there? (Something else may have sent it off somewhere, or stopped it: on it goes) */
	private static boolean walking(Rooms.Live l, Life.S st, Vec3 to) {
		if (Barefoot.there(st.f, to)) { st.moveTo = null; return false; }                             // (go's distance is 0: it holds the spot till it's looked at. Let go of, it's off after its stand)
		if (Life.now >= l.taskUntil) return false;
		if (st.moveTo == null || st.moveTo.distanceToSqr(to) > 0.01) Life.go(st, to, 0, 0.65);
		return true;
	}

	// ------------------------------------------------------------------------------------------------ calling on somebody
	/** (Rooms.callOn) it's barefoot: shoes on, before it goes anywhere. (True: not yet, then) */
	static boolean first(Rooms.Live l, Life.S st) {
		if (!Barefoot.off(l.host) || !Barefoot.wearer(l.r.key)) return false;
		Footwear.visiting(l);
		if (l.visiting == null && l.task.isEmpty() && !Barefoot.posed(l.host) && l.host.level() instanceof ServerLevel lv && lv.getServer().getPlayerList().getPlayer(java.util.UUID.fromString(l.r.owner)) instanceof ServerPlayer p && p.level() == lv && !Footwear.ready(lv, l, st, p)) { l.nextCall = Life.now + 300; return true; }
		if (l.visiting == null && l.task.isEmpty() && !Barefoot.posed(l.host)) { to(l, st, "ft:on", null, Barefoot.seatOf(l.host)); l.nextCall = Life.now + 400; }
		return true;
	}

	/** (Rooms.visit, once it's said hello) shoes off at the door: on the host's rack, if there's room on it; or else on the floor by the door. True while it's at it */
	static boolean guest(ServerLevel lv, Rooms.Live l, Rooms.Live o, Life.S st, ServerPlayer near, boolean close) {
		Feet x = of(l); TamableAnimal f = l.host;
		if (disabled() || !Barefoot.wearer(l.r.key) || x.guest > 2 || st.lying != 0) return false;
		if (Barefoot.posed(f)) return true;
		switch (x.guest) {
			case 0 -> {
				x.guest = 4; x.rack = null;
				if (Barefoot.off(f) || !Barefoot.can(st)) return false;
				for (BlockPos b : racks(lv, o.scan)) if (Barefoot.free(lv, b) >= 0) { x.rack = b; x.slot = Barefoot.free(lv, b); x.spot = Barefoot.stand(lv, b, x.slot); break; }
				if (x.rack == null && !door(lv, o, x)) return false;
				x.guest = 1; x.until = Life.now + 260;
				Life.go(st, x.spot, 0, 0.65);
			}
			case 1 -> {
				if (!Barefoot.there(f, x.spot)) {
					if (Life.now > x.until) { x.guest = 4; st.moveTo = null; return false; }
					if (st.moveTo == null || st.moveTo.distanceToSqr(x.spot) > 0.01) Life.go(st, x.spot, 0, 0.65);
					return true;
				}
				x.guest = (x.rack != null ? Barefoot.free(lv, x.rack) == x.slot && Barefoot.rack(lv, st, l.r.owner, x.rack, x.slot, false) : Barefoot.floor(lv, st, l.r.owner, x.spot, x.yaw)) ? 2 : 4;
			}
			default -> {
				x.guest = Barefoot.off(f) ? 3 : 4;
				if (x.guest == 3 && close) Words.say(near, f, Barefoot.word(l.r.key, "sh.guest"), Chatter.Kind.REACT, "happy", "");
			}
		}
		return x.guest < 3;
	}
	/** by the door, and out of the way of it */
	private static boolean door(ServerLevel lv, Rooms.Live o, Feet x) {
		Set<BlockPos> doors = new HashSet<>();
		for (BlockPos c : o.scan.cells) for (BlockPos q : new BlockPos[] { c, c.north(), c.south(), c.east(), c.west() }) if (lv.getBlockState(q).getBlock() instanceof net.minecraft.world.level.block.DoorBlock) doors.add(q);
		double best = 1e9; boolean any = false;
		for (BlockPos c : o.scan.stands) {
			double d = 1e9;
			for (BlockPos q : doors) if (q.getY() == c.getY()) d = Math.min(d, Math.sqrt(q.distSqr(c)));
			if (d < 1.3 || d > 4.3 || d >= best) continue;
			for (Direction way : Direction.Plane.HORIZONTAL) {
				if (!o.scan.stands.contains(c.relative(way))) continue;
				boolean at = false;
				for (BlockPos q : doors) at |= q.distSqr(c.relative(way.getClockWise())) < 1.1 || q.distSqr(c.relative(way.getCounterClockWise())) < 1.1;       // (not where they'd be trodden on)
				if (at || Barefoot.side(lv, SitPose.of("celi", false), Vec3.atBottomCenterOf(c), way.toYRot()) < 0) continue;
				best = d; any = true; x.spot = Vec3.atBottomCenterOf(c); x.yaw = way.toYRot(); break;
			}
		}
		return any;
	}

	/** (Rooms.visit) time to go (go): over to its shoes, and on with them, first. True: not gone yet */
	static boolean leaves(Rooms.Live l, Life.S st, boolean go) {
		Feet x = of(l); TamableAnimal f = l.host;
		if (!go || st == null || f == null) return false;
		if (l.r.key.equals("keeper") && Barefoot.off(f) && !Barefoot.posed(f)) Barefoot.leave(f, true);
		if (!Barefoot.off(f) || !Barefoot.wearer(l.r.key)) { if (Barefoot.posed(f)) return true; x.guest = 0; return false; }
		if (Barefoot.posed(f)) return true;
		Vec3 at = Barefoot.seatOf(f);
		if (x.guest != 5) { x.guest = 5; x.until = Life.now + 260; if (st.lying != 0) Life.end(st); Life.begin(st, "room", 0); Life.go(st, at, 0, 0.7); return true; }
		if (Barefoot.there(f, at)) { Barefoot.wearAgain(f); return true; }
		if (Life.now > x.until || f.distanceToSqr(at) > 30 * 30) { Barefoot.leave(f, true); x.guest = 0; return false; }
		if (st.moveTo == null) Life.go(st, at, 0, 0.7);
		return true;
	}

	/** (/bmcompanion town nails) */
	static boolean soon(Rooms.Live l) { if (l.host == null || !Barefoot.off(l.host)) return false; of(l).nextNails = 1; l.nextAct = 0; return true; }
	/** (Rooms.live) true if it's off to see to its feet: shoes on the rack as soon as it's home; now and then its nails; and once in a while, shoes on again for a bit. In between it goes about barefoot */
	static boolean live(ServerLevel lv, Rooms.Live l, Life.S st, ServerPlayer near) {
		if (!disabled() && Barefoot.barefooter(l.r.key) && !Barefoot.off(l.host) && !Barefoot.posed(l.host) && l.task.isEmpty() && !"shoes".equals(footLockState(l.r.owner, l.r.key))) {      // (rack or none)
			data.worn.put(l.r.owner + "|" + l.r.key, ""); dirty = true; Barefoot.adoptArrived(lv, l, List.of(), "socks".equals(footLockState(l.r.owner, l.r.key)) ? footLockSock(l.r.owner, l.r.key) : null, 0); Barefoot.till(l.host, Integer.MAX_VALUE);
		}
		if (!disabled() && Barefoot.wearer(l.r.key) && !hasRack(l.r.owner, l.r.key) && !Barefoot.isMaleFoot(l.r.owner, l.r.key)) {          // (4.4b: nowhere to put a pair; but nobody lounges about in their shoes)
			boolean at = Outfits.lounging(l.host); TamableAnimal q = l.host;
			if (at && !Barefoot.off(q) && !Barefoot.posed(q) && l.task.isEmpty() && st.lying == 0 && !Life.busy(st)) {
				Barefoot.adoptArrived(lv, l, List.of(), Life.chance(Outfits.sea(l.r.key) ? 0.08 : 0.5) && !Footwear.drawer(l.r.owner, l.r.key).isEmpty() ? Footwear.drawer(l.r.owner, l.r.key).get(Rooms.rnd(4)) : null, 0); Barefoot.till(q, Integer.MAX_VALUE);
			} else if (!at && Barefoot.off(q) && !Barefoot.posed(q) && l.task.isEmpty() && st.lying == 0) Barefoot.leave(q, true);
		}
		if (disabled() || !Barefoot.goes(l.r.key) || !hasRack(l.r.owner, l.r.key)) return false;
		TamableAnimal f = l.host; Feet x = of(l);
		if (l.r.key.equals("keeper") && l.visiting != null) { if (Barefoot.off(f)) Barefoot.leave(f, true); return false; }      // (at home, and on a beach. The owner: "shouldn't have visible feet unless")
		if (l.r.key.equals("keeper")) {                                                           // (hers come and go with the rack)
			if (!Footwear.casual(l, !racks(lv, l).isEmpty())) { if (Barefoot.off(f) && !Barefoot.posed(f)) Barefoot.leave(f, true); return false; }
			else if (!Barefoot.off(f) && Barefoot.can(st)) Barefoot.never(st, l.r.owner, true);
		}
		if (l.visiting != null || !Life.free(st) || st.moveTo != null || !l.task.isEmpty()) return false;
		boolean male = Barefoot.isMaleFoot(l.r.owner, l.r.key);
		if (l.r.key.equals("lightbringer")) syncLightbringer(lv, l);
		FootSteps.consumePendingSore(l.r.owner, l.r.key, f);
		if (!male) grow(lv, l, x, near);
		if (x.guest != 0) { x.guest = 0; if (Barefoot.off(f) && Barefoot.wearer(l.r.key) && !l.scan.cells.contains(BlockPos.containing(Barefoot.seatOf(f)))) Barefoot.leave(f, true); }      // (fetched home without them)
		boolean locked = footLocked(l.r.owner, l.r.key);
		String lockMode = locked ? footLockState(l.r.owner, l.r.key) : null;
		boolean holding = holdingHome(l) || Footwear.holdingHome(l);
		if (Barefoot.off(f)) {
			x.quick = false;
			if (!male && FootSteps.homeRoutine(lv, l, st, near)) return true;
			if (!male && FootSpa.homeRoutine(lv, l, st, near)) return true;
			if (!male && Barefoot.bare(f) && !Barefoot.barefooter(l.r.key) && cold(lv, l, st, x, near)) return true;
			if (Footwear.asked(lv, l, st, near)) return true;                                           // (at night, too)
			if (st.lying != 0 || Rooms.night(lv) || Town.abed(lv, l)) return false;
			if (locked && "shoes".equals(lockMode)) {
				String lockShoe = footLockShoe(l.r.owner, l.r.key);
				if (l.r.key.equals("keeper")) {
					if (Footwear.kind(l.r.owner, l.r.key).isEmpty() && !lockShoe.isEmpty() && !Rack.away(l.r.owner + "|" + l.r.key, lockShoe)) {
						Footwear.restoreLockedKeeper(st, l.r.owner, lockShoe);
						return true;
					}
				} else {
					String id = l.r.owner + "|" + l.r.key;
					if (!lockShoe.equals(Footwear.kind(l.r.owner, l.r.key)) && (lockShoe.isEmpty() || (data.open.contains(id) && !Rack.away(id, lockShoe)))) {
						data.worn.put(id, lockShoe); dirty = true; Barefoot.reshoe(f);
					}
					if (!Footwear.ready(lv, l, st, near)) return !l.task.isEmpty();
					Vec3 seat = Barefoot.seatOf(f);
					Barefoot.Pair bp = Barefoot.pair(f);
					if (seat != null && bp != null && !bp.noProps) { to(l, st, "ft:on", null, seat); return true; }
					Footwear.puton(st, l.r.owner, lockShoe);
					return true;
				}
			}
			if (!locked && !holding && Barefoot.tires(f) && Outfits.lounging(f) && !Life.chance(0.06)) Barefoot.till(f, Life.now + 6000);      // (4.4b: shoes are for going out in)
			if (!locked && !holding && Barefoot.tires(f)) {
				if (!Footwear.ready(lv, l, st, near)) return !l.task.isEmpty();
				to(l, st, "ft:on", null, Barefoot.seatOf(f)); return true;
			}
			if (Footwear.live(lv, l, st, near)) return true;
			if (male || !Barefoot.bare(f) || l.r.key.equals("keeper") && !Footwear.kind(l.r.owner, l.r.key).isEmpty()) return false;                          // (nothing to be done to toes in socks or on male followers)
			if (x.show && near.distanceTo(f) < 14 && l.scan.cells.contains(near.blockPosition())) {
				x.show = false; Vec3 way = f.position().subtract(near.position()); double d = Math.max(0.1, way.horizontalDistance());
				Rooms.task(l, st, "ft:show", null, near.position().add(way.x / d * 1.8, 0, way.z / d * 1.8), 160); return true;
			}
			if (Arms.armedAtHome(l)) return false;
			Nails n = nails(l.r.owner, l.r.key);
			if (n.held >= 0 && Life.now >= x.nextTrim && Life.now >= l.nextAct && near.distanceTo(f) <= 20 && (x.trimNow || n.held > 0 || time() - n.cut > GROWN[1])) {       // (long, or it's been a while)
				Coat c = new Coat(); c.trim = true; Vec3 to = room(l, c); x.trimNow = false;
				if (to == null) x.nextTrim = Life.now + 2400;
				else { x.coat = c; Rooms.task(l, st, "ft:trim", null, to, 200); return true; }
			}
			if (x.nextNails == 0) x.nextNails = Life.now + 1200 + Rooms.rnd(2400);
			if (Life.now < x.nextNails || Life.now < l.nextAct || near.distanceTo(f) > 20) return false;
			Coat c = coat(l);
			Vec3 to = c == null ? null : room(l, c);
			if (to == null) { x.nextNails = Life.now + 2400; return false; }
			x.coat = c;
			Rooms.task(l, st, "ft:nails", null, to, 200);
			return true;
		}
		if (Barefoot.goes(l.r.key) && Footwear.tidyUp(l, st, near)) return true;
		// Notice own shoes left on the floor and put them neatly back on the rack
		if (Barefoot.wearer(l.r.key) && Barefoot.onFloor(f) && !racks(lv, l).isEmpty() && st.lying == 0 && Life.chance(0.35)) {
			for (BlockPos b : racks(lv, l)) {
				int k = Barefoot.free(lv, b);
				if (k >= 0 && Barefoot.moveShoesToRack(lv, f, b, k)) {
					if (near != null && near.distanceTo(f) < 14 && Chatter.quiet(near)) Words.say(near, f, "Oops, left my shoes on the floor — putting them away.", Chatter.Kind.REACT, "happy", "");
					return true;
				}
			}
		}
		// 4.1h: Respect home footwear lock (shoes stay on unless bedtime) and 5–10 min unlocked hold!
		if (locked && "shoes".equals(lockMode)) {
			String lockShoe = footLockShoe(l.r.owner, l.r.key);
			String curShoe = Footwear.effectiveKind(l.r.owner, l.r.key);
			if (Life.now >= x.nextShoes && st.lying == 0 && !lockShoe.equals(curShoe) && (lockShoe.isEmpty() || (data.open.contains(l.r.owner + "|" + l.r.key) && !Rack.away(l.r.owner + "|" + l.r.key, lockShoe)))) {
				Footwear.puton(st, l.r.owner, lockShoe);
				return true;
			}
			return false;
		}
		if (!locked && holding) return false;
		if (!locked && Outfits.lounging(f) && x.nextShoes > Life.now + 100) x.nextShoes = Life.now + 40 + Rooms.rnd(60);                     // (in its things for home: off they come)
		// Post-adventure sore feet or messy kick-off near door!
		if (Barefoot.wearer(l.r.key) && FootSteps.isSore(f) && Barefoot.can(st) && st.lying == 0) {
			if (!racks(lv, l).isEmpty() && Tidy.neat(l.r.key)) {
				for (BlockPos b : racks(lv, l)) { int k = Barefoot.free(lv, b); if (k >= 0) { to(l, st, "ft:off", b, Barefoot.stand(lv, b, k)); return true; } }
			}
			for (int k = 0; k < 8; k++) {
				Rooms.task(l, st, "ft:off", null, null, 400);
				if (Barefoot.floor(lv, st, l.r.owner, f.position(), f.yBodyRot + 45 * k)) {
					if (near != null && near.distanceTo(f) < 14) Words.say(near, f, Barefoot.word(l.r.key, "sh.sore"), Chatter.Kind.REACT, "happy", "");
					return true;
				}
				Rooms.stop(l);
			}
		}
		if (!Barefoot.wearer(l.r.key) || Life.now < x.nextShoes || racks(lv, l).isEmpty() || !Barefoot.can(st)) return false;
		// Messy kick-off on messy days (e.g. Emma): crooked floor kick-off near door, tidied later!
		if (!Tidy.neat(l.r.key) && !x.quick && st.lying == 0 && near.distanceTo(f) < 28 && Life.chance(0.28) && door(lv, l, x)) {
			to(l, st, "ft:off", null, x.spot);
			return true;
		}
		for (BlockPos b : racks(lv, l)) {
			int k = Barefoot.free(lv, b);
			if (k < 0 || Life.now < x.cannot.getOrDefault(b, 0)) continue;
			if (x.quick || near.distanceTo(f) > 28) { x.quick = false; if (!Barefoot.rack(lv, st, l.r.owner, b, k, true)) x.nextShoes = Life.now + 100; return false; }      // (the same one, in other clothes; or nobody near enough to see)
			if (st.lying != 0) return false;
			to(l, st, "ft:off", b, Barefoot.stand(lv, b, k));
			return true;
		}
		x.nextShoes = Life.now + 200;
		return false;
	}

	/** (Footwear) you've asked: off, over at the rack; or right here, if there isn't one */
	static boolean offNow(Rooms.Live l, Life.S st) {
		if (!(l.host.level() instanceof ServerLevel lv)) return false;
		of(l).nextShoes = 0;
		for (BlockPos b : racks(lv, l)) { int k = Barefoot.free(lv, b); if (k < 0) continue; to(l, st, "ft:off", b, Barefoot.stand(lv, b, k)); return true; }
		for (int k = 0; k < 8; k++) { Rooms.task(l, st, "ft:off", null, null, 400); if (Barefoot.floor(lv, st, l.r.owner, l.host.position(), l.host.yBodyRot + 45 * k)) return true; Rooms.stop(l); }
		return false;
	}
	/** (Rooms.visit) it's staying the night, and has its shoes on: off with them first, by where it'll lie, and they're there in the morning. The owner: "I woke a sleeping Emma and her shoes magically appeared on her feet.. She was at a sleepover" */
	static boolean nightOff(ServerLevel lv, Rooms.Live l, Life.S st) {
		TamableAnimal f = l.host; Feet x = of(l);
		if (Barefoot.posed(f)) return true;
		if (disabled() || !hasRack(l.r.owner, l.r.key) || !Barefoot.wearer(l.r.key) || Barefoot.off(f) || !Barefoot.can(st) || Life.now < x.nextBed) { if (Barefoot.off(f)) x.guest = 3; return false; }
		x.nextBed = Life.now + 600; st.moveTo = null;
		for (int k = 0; k < 8; k++) if (Barefoot.floor(lv, st, l.r.owner, f.position(), f.yBodyRot + 45 * k)) return true;
		return false;
	}
	/** (Rooms.choose) before bed: always play shoe-removal animation if shod; and if wearing socks & deciding to sleep barefoot, play sock-removal animation too! */
	static boolean bed(ServerLevel lv, Rooms.Live l, Life.S st) {
		TamableAnimal f = l.host; Feet x = of(l);
		if (disabled() || !hasRack(l.r.owner, l.r.key) || l.visiting != null || st.lying != 0) return false;
		if (Barefoot.posed(f)) return true;
		// (4.4, the owner: "if the player has locked a followers outfit at home, they shouldn't be able to use shoe racks or take their shoes/socks off before bed": what you've locked stays on, in bed too)
		String lock = footLocked(l.r.owner, l.r.key) ? footLockState(l.r.owner, l.r.key) : "";
		if ("shoes".equals(lock)) return false;
		// 1) Shoes still on -> ALWAYS remove them first at home before getting into bed (never skip while waiting on nextBed!)
		if (Barefoot.wearer(l.r.key) && !Barefoot.off(f) && Barefoot.can(st)) {
			if (Life.now < x.nextBed) return true;
			x.nextBed = Life.now + 40;
			for (BlockPos b : racks(lv, l)) {
				int k = Barefoot.free(lv, b);
				if (k < 0 || Life.now < x.cannot.getOrDefault(b, 0)) continue;
				to(l, st, "ft:off", b, Barefoot.stand(lv, b, k));
				return true;
			}
			for (int k = 0; k < 8; k++) {
				Rooms.task(l, st, "ft:off", null, null, 400);
				if (Barefoot.floor(lv, st, l.r.owner, f.position(), f.yBodyRot + 45 * k)) { Barefoot.till(f, Life.now + 9000); return true; }
				Rooms.stop(l);
			}
			// Fallback if standing cramped right against bed: step to an open floor spot to take shoes off!
			float[] yaw = new float[1]; Vec3 open = room(l, yaw);
			if (open != null) { to(l, st, "ft:off", null, open); return true; }
			return true;
		}
		// 2) Shoes off, still wearing socks -> females choose whether to remove socks too; males ALWAYS keep socks on!
		if (!"socks".equals(lock) && !Barefoot.isMaleFoot(l.r.owner, l.r.key) && Barefoot.goes(l.r.key) && Barefoot.off(f) && Barefoot.sock(f) != null && Life.now >= x.nextBed) {
			x.nextBed = Life.now + 2400; // decide once per bedtime
			int grime = Footwear.grime(l.r.owner, l.r.key);
			float temp = lv.getBiome(f.blockPosition()).value().getBaseTemperature();
			double bareChance = grime >= 1 ? 0.85 : temp > 1.0f ? 0.70 : 0.45;
			if (Life.chance(bareChance)) {
				float yaw = Seat.part(f, "body") instanceof net.minecraft.world.entity.Display.ItemDisplay bd ? bd.getYRot() : f.yBodyRot;
				if (Barefoot.socks(f, null, yaw, false)) {
					Rooms.task(l, st, "ft:socks", null, null, 300);
					Footwear.begunBed(l);
					return true;
				}
			}
		}
		return false;
	}
	/** the owner's: "cold floors". Stone, tile, metal or ice under bare feet, and there's a hop, a word, and off to the nearest rug (Celi doesn't mind; it's only the one of them that goes for the rug there is) */
	private static boolean cold(ServerLevel lv, Rooms.Live l, Life.S st, Feet x, ServerPlayer near) {
		if (Life.now < x.nextCold || !st.f.onGround() || st.f.isPassenger() || near.distanceTo(st.f) > 16) return false;
		BlockPos on = st.f.blockPosition();
		if (!lv.getBlockState(on).isAir() || !chilly(lv.getBlockState(on.below()))) return false;
		if (Rooms.rnd(5) != 0) return false;
		x.nextCold = Life.now + 2400 + Rooms.rnd(2400);
		BlockPos rug = null; double bd = 1e9;
		for (BlockPos c : l.scan.cells) if (lv.getBlockState(c).is(net.minecraft.tags.BlockTags.WOOL_CARPETS) && c.distSqr(on) < bd && lv.getBlockState(c.above()).getCollisionShape(lv, c.above()).isEmpty()) { bd = c.distSqr(on); rug = c; }
		Life.gesture(st.f, "hop", 16, -1); Life.face(st.f, st.r, l.r.key.equals("celi") ? "smile" : "surprised", 80);
		RoomDays.owe(near, st.f, l.r.key, null, "", Barefoot.word(l.r.key, "sh.cold")); if (Barefoot.wearer(l.r.key) && !l.r.key.equals("celi")) Footwear.chilled(l);
		if (rug != null) { Life.begin(st, "room", 0); l.task = "ft:rug"; l.at = null; l.taskUntil = Life.now + 160; Life.go(st, Vec3.atBottomCenterOf(rug).add(0, 0.0625, 0), 0.5, 1.0); }
		return rug != null;
	}
	private static boolean chilly(net.minecraft.world.level.block.state.BlockState s) {
		if (s.is(net.minecraft.tags.BlockTags.ICE) || s.is(net.minecraft.tags.BlockTags.SNOW) || s.is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD) || s.is(net.minecraft.tags.BlockTags.STONE_BRICKS)) return true;
		String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
		for (String k : new String[] { "stone", "brick", "tile", "deepslate", "quartz", "polished", "calcite", "tuff", "concrete", "glazed", "iron", "copper", "marble", "basalt", "prismarine", "obsidian" }) if (id.contains(k)) return !id.contains("red") && !id.contains("glow");
		return false;
	}

	/** 4.1h: All polishes (standard, vivid, pastel, two-tone), finishes, and anklets/jewelry are available at random from the start! */
	private static Coat coat(Rooms.Live l) { return coat(l.r.owner, l.r.key); }
	private static Coat coat(String owner, String key) {
		if (Barefoot.isMaleFoot(owner, key) || polishLocked(owner, key)) return null;
		int on = polish(owner, key);
		Coat c = new Coat(); c.finish = -1; c.jewel = -1;
		int maxJewel = key.equals("celi") ? 7 : 6;
		if (on != 0 && Life.chance(0.15)) {
			c.finish = 0;
			if (Life.chance(0.25)) c.jewel = 0;
			return c;
		}
		List<String> pool = new ArrayList<>();
		List<String> base = Barefoot.words(key, "sh.colors");
		List<String> extra = Barefoot.words(key, "sh.bold");
		for (String w : base) if (Integer.parseInt(w.split("#")[1].trim(), 16) != on) pool.add(w);
		int baseCount = pool.size();
		for (String w : extra) if (Integer.parseInt(w.split("#")[1].trim(), 16) != on) pool.add(w);
		if (pool.isEmpty()) return null;
		int pickIdx = Rooms.rnd(pool.size());
		String[] w = pool.get(pickIdx).split("#");
		c.bold = pickIdx >= baseCount && Life.chance(0.35);
		c.name = w[0].trim();
		c.color = Integer.parseInt(w[1].trim(), 16);
		c.second = w.length > 2 ? Integer.parseInt(w[2].trim(), 16) : 0;
		c.finish = Life.chance(0.65) ? 1 + Rooms.rnd(3) : 0;   // Plain, French tips, Glow, or Glitter
		// (6.4, the owner: "I've never seen a female follower apply a custom top coat, assign an accent toe, or do multiple alternating colors?": they'd only ever picked a color. Now one time in three it's just that; the rest, it's got something to it)
		if (c.second == 0) {
			int k = Rooms.rnd(100); int[] metal = { 0xF0C040, 0xE8ECF4, 0xFFFFFF, 0xF2B8A0 }; List<Integer> two = new ArrayList<>(); for (String q : pool) { int v = Integer.parseInt(q.split("#")[1].trim(), 16); if (v != c.color && v > 0) two.add(v); } int other = two.isEmpty() || Life.chance(0.4) ? metal[Rooms.rnd(metal.length)] : two.get(Rooms.rnd(two.size())); if (other == c.color) other = 0xFFFFFF;
			if (k < 26) { c.second = other; c.accent = new int[] { 1, 8, 8, 9, 17 }[Rooms.rnd(5)]; c.finish = Math.max(c.finish, Rooms.rnd(4)); }                 // (one toe of another color: the big one, the ring one; or two)
			else if (k < 50) c.second = other;                                                                                                       // (turn and turn about)
			else if (k < 62) c.second = -1 - Rooms.rnd(SETS.length); else if (k < 68) c.second = -9;                                                   // (a set of five; or any five)
		}
		if (Life.chance(0.55)) c.jewel = 1 + Rooms.rnd(maxJewel);  // Any anklet/jewelry from day 1!
		else if (Life.chance(0.18)) c.jewel = 0;
		return c;
	}
	/** (Pedicure) a coat out of its kit, with nobody's help: the color it'll be (null: it likes what it has on), and then, as it goes on, the rest of it */
	static Integer fancy(String owner, String key) { Coat c = coat(owner, key); if (c == null) return null; KIT.put(owner + "|" + key, c); return c.color; }
	static void lay(String owner, String key) {
		Coat c = KIT.remove(owner + "|" + key); if (c == null || polishLocked(owner, key)) return; setPolish(owner, key, c.color); also(owner, key, c.second); setAccentMask(owner, key, c.accent); if (c.finish >= 0) setFinish(owner, key, c.finish); if (c.jewel >= 0) setJewel(owner, key, c.jewel); dirty = true;
	}
	private static final Map<String, Coat> KIT = new HashMap<>();
	/** 7.4c: whose got the kit; whose is put away; and the last day each looked into it */
	static boolean kit(String owner, String key) { return data.kit.contains(owner + "|" + key); }
	static boolean kitOff(String owner, String key) { return data.kitOff.contains(owner + "|" + key); }
	/** somewhere to sit with its legs out */
	static Vec3 room(Rooms.Live l, float[] yaw) { Coat c = new Coat(); Vec3 v = room(l, c); yaw[0] = c.yaw; return v; }
	private static Vec3 room(Rooms.Live l, Coat c) {
		List<BlockPos> s = new ArrayList<>(l.scan.stands);
		Collections.shuffle(s);
		for (BlockPos b : s) for (Direction d : Direction.Plane.HORIZONTAL) if (l.scan.stands.contains(b.relative(d)) && l.scan.stands.contains(b.relative(d.getClockWise()))) { c.yaw = d.toYRot(); return Vec3.atBottomCenterOf(b); }
		return null;
	}
}
