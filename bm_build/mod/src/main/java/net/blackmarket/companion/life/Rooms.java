package net.blackmarket.companion.life;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.blackmarket.companion.body.Crew;
import net.blackmarket.companion.body.Present;
import net.blackmarket.companion.ui.Dex;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.dialog.CommonButtonData;
import net.minecraft.server.dialog.CommonDialogData;
import net.minecraft.server.dialog.DialogAction;
import net.minecraft.server.dialog.NoticeDialog;
import net.minecraft.server.dialog.body.DialogBody;
import net.minecraft.server.dialog.body.PlainMessage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.Cushion;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.decoration.painting.Painting;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.entity.ShelfBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.ScoreHolder;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 3.6o: ROOMS OF THEIR OWN. The owner: "Implement the rooms, a place for followers to stay if they aren't active, only if a frame is up. Certain followers should
 * like certain things in their rooms ... If you put chests or other storage containers in their rooms, they will fill them with custom belongings (and they prefer
 * if you don't steal them). The more you decorate and improve their room, the more bonus bond points you get."
 *
 * An item renamed "<Name>'s Room" in an item frame makes the room round it theirs. While that follower isn't out with you, it's in there. The body is the pack's own framed
 * follower's (p68): a hidden stand is its owner, carrying your scores for it, so it wears what you've dressed it in. Call it and it's gone from its room;
 * send it home and it's back. Nothing of it is saved standing: it's put away when nobody's near and when the server stops.
 */
public final class Rooms {
	private Rooms() {}

	static final String ANCHOR = "bm.rma", PET = "bm.rmpet";
	private static final String[] TIER = { "A bare spot", "A start", "Snug", "Homely", "Splendid", "Perfect" };
	private static final int[] TIER_AT = { 0, 20, 40, 60, 80, 95 };
	private static final Pattern SIGN = Pattern.compile("(?i)^\\s*(.+?)\\s+room(?:\\s+#?(\\d{1,6}))?\\s*$");

	// ------------------------------------------------------------------------------------------------ what's kept with the world
	static final class Room { String dim, owner, ownerName, key; int x, y, z, no; transient int outSince, backSince; }
	static final class Home { long placed = Long.MIN_VALUE; float placedYaw; long broomPos = Long.MIN_VALUE; float broomYaw; String awayGiftFrom = ""; long awayGiftPos = Long.MIN_VALUE; final Set<String> down = new HashSet<>(); final Map<String, String> spots = new HashMap<>(); boolean starred; String theme = "", noTree = "", noLights = "", decked = "", lately = ""; long warmDay = -1, hourDay = -1, setDay = -1, metDay = -1; boolean missed; final Set<String> warmBy = new HashSet<>(); final int[] hours = new int[8]; final long[] hourLast = { -1, -1, -1, -1, -1, -1, -1, -1 }; Size.Was size; String quiet = ""; long quietTill, quietDay = -1; boolean quietYou, handsOff, shutIn, inside; long wetDay = -1; List<Diary.Page> book = new ArrayList<>(); long giftBox; int giftSlot = -1; String giftId = ""; int hobbyDays, hobbyStage; long hobbyReal = -1, wallDay = -1, overDay = -10; long sickDay = -1, nextSick = -1, stayDay = -1, doorDay = -10; final Map<String, String> pets = new LinkedHashMap<>(); boolean caged; long askDay = -10; long box, callDay = -1; int calls; String seenId; int best; long visitDay = -1; boolean moved; Map<String, Long> taken = new HashMap<>(); Set<String> put = new HashSet<>(), shown = new HashSet<>(), kinds = new HashSet<>(), feared = new HashSet<>(), noted = new HashSet<>(), talked = new HashSet<>(); List<String> news = new ArrayList<>(), wants = new ArrayList<>(); long noteDay = -1, treatDay = -1; String treat, seen; }
	static final class Data { Set<String> noBroom;       // (6.2: whoever wants no brooms stood about)
		Map<String, Room> rooms = new HashMap<>(); Map<String, Home> homes = new HashMap<>(); Map<String, Integer> main = new HashMap<>(), fieldMode = new HashMap<>(); Map<String, String> at = new HashMap<>(), wear = new HashMap<>(); Set<String> wearIn = new HashSet<>(), fieldInstant = new HashSet<>(); Map<String, Set<String>> keeps = new HashMap<>(); Map<String, String> outfit = new HashMap<>(); Set<String> found = new HashSet<>(), autoOff = new HashSet<>(); Map<String, Boolean> autoAll = new HashMap<>(); }
	private static Data data = new Data();
	private static Path file;
	static boolean dirty;
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	/** kind: b in a chest, w on an armor stand, s in a frame (furnish_own.txt) */
	record Thing(net.minecraft.world.item.Item item, String name, String note, char kind, int dye, String trim) {}
	record Taste(List<String> blocks, Set<String> items, Set<String> loves, Set<String> fears) {}
	private static final Map<String, String[][]> TREATS = new HashMap<>();
	private static final Map<String, Taste> LIKES = new HashMap<>();
	record Pic(String id, String name, Vec3 at) {}
	private static final Map<String, List<Thing>> THINGS = new HashMap<>();

	// ------------------------------------------------------------------------------------------------ and what isn't
	static final class Scan {
		long frame;
		boolean closed, bed, light; int tall, score, decor, favs, seats, gifts, frames; final Map<String, String> loved = new LinkedHashMap<>(), around = new HashMap<>(); final List<Pic> pics = new ArrayList<>(); final Set<String> comforts = new HashSet<>();
		final List<BlockPos> lecterns = new ArrayList<>(); final List<ArmorStand> racks = new ArrayList<>(); final List<ItemFrame> hung = new ArrayList<>(); final List<Pic> love = new ArrayList<>(), fear = new ArrayList<>();
		final Map<String, Integer> many = new HashMap<>(); final List<BlockPos> jukes = new ArrayList<>(); final List<RoomLife.Perch> perches = new ArrayList<>(); BlockPos cross, window; final Set<BlockPos> cells = new HashSet<>(); final List<BlockPos> stands = new ArrayList<>(), boxes = new ArrayList<>(), beds = new ArrayList<>(), liked = new ArrayList<>();
		final List<ItemFrame> empty = new ArrayList<>();
	}
	static final class Live {
		final Map<String, Integer> away = new HashMap<>(); final Set<String> met = new HashSet<>();      // (Pets)
		final Map<String, RoomDays.Lost> broken = new HashMap<>(); String sorry, glad; int sorryAt = -100000, gladAt = -100000, sadAt = -100000;
		boolean homing, force, over; long overAsked = -1; ItemFrame look;                      // (staying the night; Hobbies)
		BlockPos ownBed; boolean knocked, door, slept, rained; int bedAt = -100000, triedAt = -100000, doorAt = -1, barged = -100000, sneeze, moan; long bedDay = -1; UUID with; String how = "";      // (RoomDays)
		net.minecraft.world.entity.Mob pet; RoomLife.Perch perch; Props.Prop prop; String lastAct = "", heard = ""; long prayed = -1, fought = -1; int acUntil, acStep, heardAt = -100000, bothered = -100000, nextParty, nextCall; boolean sat, quiet, snoop, took, quit; int snoops; // (RoomLife)
		boolean toss;                                    // (stock: something old goes, and something new comes)
		Vec3 nest;                                        // (Nests: what it's asleep on, if that isn't a bed)
		int brewAt;                                       // (Brew: another cup, by then)
		int tries, noSink, nearAt;                                // (RoomLife.short_: how often it's tried to get to what it's doing; and no more of that till then)
		int dishes;                                       // (Town: eaten off since the last washing up)
		String warm;                                        // (Welcome: who's just brought it something, and hasn't been thanked)
		int astray, awake;                                                  // (woken: no bed till then)
		Crew.Info info() { return Rooms.info(r.key); }
		String id; Room r; Home h; TamableAnimal host; ArmorStand anchor; Scan scan;
		int scanAt = -1000, retry, nextAct, nextStock, nextHint, nextDread, nextChat, lastIn = -100000, outside, changed, seenScore = -1, miss, taskUntil;
		String task = ""; BlockPos at; Cushion cushion;
		String visiting; int visitAt; boolean arrived, answered, remoteVisit; int remark; String about; Pic pic; ArmorStand rack; final Map<String, Integer> gone = new HashMap<>();
	}
	static final Map<String, Live> LIVE = new HashMap<>();
	private static final Map<String, Props.Prop> AWAY_GIFTS = new HashMap<>();
	private static final Map<UUID, Integer> STRAY = new HashMap<>(), TOLD = new HashMap<>();
	/** (Quips) the pack's own notes about a framed follower aren't about this */
	private static int hushUntil = -1;
	static boolean hush(Component c) { if (Life.now > hushUntil) return false; String t = c.getString(); return t.contains("frame") || t.contains("goes home") || t.contains("heads home") || t.contains("won't come out"); }

	public static void init() {
		Pets.init(); RoomDays.init(); Holidays.init();
		Present.watch(ANCHOR, PET, Holidays.HIT);
		Bunks.init();
		String who = null;
		for (String l : Words.lines("belongings.txt")) {
			if (l.startsWith("@")) { who = l.substring(1).trim(); THINGS.put(who, new ArrayList<>()); continue; }
			int c = l.indexOf(": "), t = l.indexOf(" ~ ");
			var item = BuiltInRegistries.ITEM.getOptional(Identifier.withDefaultNamespace(l.substring(0, c)));
			if (item.isPresent()) THINGS.get(who).add(new Thing(item.get(), l.substring(c + 2, t), l.substring(t + 3), 'b', -1, null));
		}
		// (after its belongings, the second file after the first: a thing is known by its number)
		Pattern own = Pattern.compile("(wear|show|keep) (\\w+)(?:#(\\w+))?(?:\\+(\\w+/\\w+))?: (.+?) ~ (.+)");
		for (String file : new String[] { "furnish_own.txt", "furnish_own2.txt" }) for (String l : Words.lines(file)) {
			if (l.startsWith("@")) { who = l.substring(1).trim(); continue; }
			Matcher m = own.matcher(l);
			var item = m.matches() ? BuiltInRegistries.ITEM.getOptional(Identifier.withDefaultNamespace(m.group(2))) : Optional.<net.minecraft.world.item.Item>empty();
			if (item.isPresent()) THINGS.computeIfAbsent(who, k -> new ArrayList<>()).add(new Thing(item.get(), m.group(5), m.group(6), switch (m.group(1)) { case "wear" -> 'w'; case "show" -> 's'; default -> 'b'; }, m.group(3) == null ? -1 : Integer.parseInt(m.group(3), 16), m.group(4)));
			else net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: {}: {}", file, l);
		}
		for (String l : Words.lines("treats.txt")) { String[] w = l.split(" \\| "); TREATS.put(w[0].trim(), new String[][] { w[1].trim().split(" "), w[2].trim().split(" ") }); }
		for (String l : Words.lines("furnish.txt")) {
			String[] w = l.split(" \\| ");
			LIKES.put(w[0].trim(), new Taste(List.of(w[1].trim().split(" ")), Set.of(w[2].trim().split(" ")), Set.of(w[3].trim().split(" ")), Set.of(w[4].trim().split(" "))));
		}
		net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.register((player, level, hand, e, hit) -> {
			if (!(player instanceof ServerPlayer p) || !(e instanceof ItemFrame) || p.isSecondaryUseActive() || p.isSpectator()) return InteractionResult.PASS;
			Room r = data.rooms.get(e.getUUID().toString());
			if (r == null) return InteractionResult.PASS;
			FROM_DIR.remove(p.getUUID());
			page(p, e.getUUID().toString(), r);
			return InteractionResult.SUCCESS;
		});
	}

	static void load(MinecraftServer s) {
		file = s.getWorldPath(LevelResource.ROOT).resolve("data").resolve("bmcompanion_rooms.json");
		data = new Data(); LIVE.clear(); TALK.clear(); BY.clear(); Bunks.clear(); STRAY.clear(); TOLD.clear(); hushUntil = -1; dirty = false;
		try { if (Files.exists(file)) { Data d = GSON.fromJson(Files.readString(file), Data.class); if (d != null && d.rooms != null && d.homes != null) data = d; if (data.main == null) data.main = new HashMap<>(); if (data.fieldMode == null) data.fieldMode = new HashMap<>(); if (data.at == null) data.at = new HashMap<>(); if (data.wear == null) data.wear = new HashMap<>(); if (data.wearIn == null) data.wearIn = new HashSet<>(); if (data.fieldInstant == null) data.fieldInstant = new HashSet<>(); } }
		catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: followers' rooms didn't load: {}", e.toString()); }
	}

	static void save() {
		if (!dirty || file == null) return;
		net.blackmarket.companion.Perf.writeAtomic(file, GSON.toJson(data));
		dirty = false;
	}

	/** (Outlive, before the pack's own stop): nobody's saved standing in a room */
	public static void stopping(MinecraftServer s) {
		RoomLife.stopping(); Pets.stopping(); RoomDays.stopping();
		for (Props.Prop p : AWAY_GIFTS.values()) if (p != null) p.discard();
		AWAY_GIFTS.clear();
		for (Live l : LIVE.values()) away(l);
		LIVE.clear();
		save();
	}

	private static Home home(Room r) { return data.homes.computeIfAbsent(homeKey(r), k -> new Home()); }

	// ================================================================ 3.8g: MORE THAN ONE ROOM EACH
	// The owner: "Follower's can have multiple rooms and can dynamically visit them depending on where their "owner" is. Or, you can set a main room and manually call them to other rooms ... "Emma's Room 2" ... There is no limit on the number of rooms."
	// Any number of frames; and it lives in one of them at a time (data.at). Every loaded one has its Live, but only that one has a host: to everything else here, the others are rooms whose follower's out.
	private static String mine(Room r) { return r.owner + "|" + r.key; }
	// The owner: "Make casual wear toggleable in room UI for all followers that have it (dynamic or manual)"
	static final Set<String> CASUAL = Set.of("leo", "celi", "ava", "keeper", "tul", "pearl");
	/** "": as it likes, "on" or "off" */
	/** 4.4b (Outfits): "" by itself, own, or a season's */
	static String outfit(String owner, String key) { return data.outfit == null ? "" : data.outfit.getOrDefault(owner + "|" + key, ""); }
	static void outfit(String owner, String key, String s) { if (data.outfit == null) data.outfit = new HashMap<>(); if (s.isEmpty()) data.outfit.remove(owner + "|" + key); else data.outfit.put(owner + "|" + key, s); dirty = true; }
	/** (Outfits) the hidden ones, once they've been where they're for: owner|key|which */
	static boolean found(String owner, String key, String s) { return data.found != null && data.found.contains(owner + "|" + key + "|" + s); }
	static void find(String owner, String key, String s) { if (data.found == null) data.found = new HashSet<>(); data.found.add(owner + "|" + key + "|" + s); dirty = true; }
	static void wear(Room r, String s) { if (s.isEmpty()) data.wear.remove(mine(r)); else data.wear.put(mine(r), s); dirty = true; }
	static boolean many(Room r) { return all(mine(r)).size() > 1; }
	static boolean isMain(Room r) { return data.main.getOrDefault(mine(r), 0) == no(r); }
	static void at(ServerPlayer p, String id) { PAGE.put(p.getUUID(), id); }
	static String wear(String owner, String key) { return data.wear.getOrDefault(owner + "|" + key, ""); }
	/** 4-mode field outfit system: 0=Off, 1=Smart (weather + Nether/End battle-ready), 2=Always Casual, 3=Manual/Locked (zero auto-swapping). */
	public static final int FM_OFF = 0, FM_SMART = 1, FM_ALWAYS = 2, FM_MANUAL = 3;
	/** Per-follower field outfit gate: locked to FM_OFF until that specific follower has a room set up. */
	static boolean hasHome(String owner, String key) { return owner != null && key != null && lives(owner, key); }
	static int fieldMode(String owner, String key) {
		if (!hasHome(owner, key)) return FM_OFF;
		String id = owner + "|" + key;
		Integer m = data.fieldMode.get(id);
		if (m != null) return Math.max(0, Math.min(3, m));
		return smartAll(owner) ? FM_SMART : FM_OFF;                                               // (4.4c: nothing of its own: everyone's)
	}
	static void fieldMode(String owner, String key, int mode) {
		String id = owner + "|" + key;
		int m = Math.max(0, Math.min(3, mode));
		if (data.autoAll == null || !data.autoAll.containsKey(owner)) smartAll(owner, smartAll(owner));       // (4.4e: one of them let is one of them, not all)
		data.fieldMode.put(id, m);
		if (m == FM_OFF) data.wearIn.add(id); else data.wearIn.remove(id);
		dirty = true;
	}
	static boolean isManual(String owner, String key) { return owner != null && fieldMode(owner, key) == FM_MANUAL; }
	static boolean isSmart(String owner, String key) { return owner != null && fieldMode(owner, key) == FM_SMART; }
	/** 4.4, the owner: "Please add new options so I can disable specific categories of accessories from being worn, while others can still dynamically change. For example, locking hat changes, but still allowing followers to
	 *  change shoes or glasses in the field": what this one leaves as you've put it (Accessories.choices has the list), whatever the weather or the place */
	static boolean keeps(String owner, String key, String what) { if (owner == null) return false; int o = own(owner, key, what); return o < 0 || o == 0 && Auto.kind(what) && autoOff(owner, what); }
	/** 4.4c (Auto) an exception of its own: 1 on, -1 off; 0: it goes by everyone's */
	static int own(String owner, String key, String what) { Set<String> k = data.keeps == null ? Set.of() : data.keeps.getOrDefault(owner + "|" + key, Set.of()); return k.contains(what) ? -1 : k.contains("+" + what) ? 1 : 0; }
	static void own(String owner, String key, String what, int o) { if (data.keeps == null) data.keeps = new HashMap<>(); Set<String> k = data.keeps.computeIfAbsent(owner + "|" + key, x -> new HashSet<>()); k.remove(what); k.remove("+" + what); if (o != 0) k.add(o < 0 ? what : "+" + what); dirty = true; }
	/** 4.4e, the owner: "By default, also set all dynamic accessory changes to Off": an accessory's off till you've turned it on (autoOff "+kind"); clothes and shoes go by "Change clothes while traveling", which is off to begin with as well */
	static boolean autoOff(String owner, String what) { return data.autoOff != null && data.autoOff.contains(owner + "|" + what) || Auto.accessory(what) && (data.autoOff == null || !data.autoOff.contains(owner + "|+" + what)); }
	static void autoOff(String owner, String what, boolean off) { if (data.autoOff == null) data.autoOff = new HashSet<>(); if (off) { data.autoOff.add(owner + "|" + what); data.autoOff.remove(owner + "|+" + what); } else { data.autoOff.remove(owner + "|" + what); if (Auto.accessory(what)) data.autoOff.add(owner + "|+" + what); } dirty = true; }
	/** clothes that change out with you, for everyone: as you've said; or, never having said, if you've let any one of them */
	static boolean smartAll(String owner) { Boolean b = data.autoAll == null ? null : data.autoAll.get(owner); if (b != null) return b; for (var e : data.fieldMode.entrySet()) if (e.getValue() == FM_SMART && e.getKey().startsWith(owner + "|")) return true; return false; }
	static void smartAll(String owner, boolean on) { if (data.autoAll == null) data.autoAll = new HashMap<>(); data.autoAll.put(owner, on); dirty = true; }
	static boolean ownMode(String owner, String key) { return data.fieldMode.containsKey(owner + "|" + key); }
	static int exceptions(String owner) { int n = 0; for (var e : data.fieldMode.keySet()) if (e.startsWith(owner + "|")) n++; if (data.keeps != null) for (var e : data.keeps.entrySet()) if (e.getKey().startsWith(owner + "|")) for (String k : e.getValue()) if (!k.equals("clothes") && Auto.kind(k.startsWith("+") ? k.substring(1) : k)) n++; return n; }
	/** (an outfit you've locked it to is what you chose, not an exception: that stays) */
	static void clearExceptions(String owner) { boolean on = smartAll(owner); smartAll(owner, on); data.fieldMode.keySet().removeIf(e -> e.startsWith(owner + "|")); if (data.keeps != null) for (var e : data.keeps.entrySet()) if (e.getKey().startsWith(owner + "|")) e.getValue().removeIf(k -> !k.equals("clothes") && Auto.kind(k.startsWith("+") ? k.substring(1) : k)); dirty = true; }
	static void keeps(String owner, String key, String what, boolean on) {
		if (data.keeps == null) data.keeps = new HashMap<>();
		Set<String> k = data.keeps.computeIfAbsent(owner + "|" + key, x -> new HashSet<>());
		if (on) k.add(what); else k.remove(what);
		dirty = true;
	}
	static boolean noBroom(String owner) { return data.noBroom != null && data.noBroom.contains(owner); }
	static void noBroom(String owner, boolean off) { if (data.noBroom == null) data.noBroom = new HashSet<>(); if (off) data.noBroom.add(owner); else data.noBroom.remove(owner); dirty = true; Tidy.brooms(owner, off); }
	static boolean fieldImmersive(String owner, String key) { return owner == null || !data.fieldInstant.contains(owner + "|" + key); }
	static void fieldImmersive(String owner, String key, boolean on) {
		if (owner == null) return;
		String id = owner + "|" + key;
		if (on) data.fieldInstant.remove(id); else data.fieldInstant.add(id);
		dirty = true;
	}
	/** may this follower wear casual clothes when summoned out with you? */
	static boolean wearOut(String owner, String key) { return fieldMode(owner, key) != FM_OFF; }
	static void wearOut(String owner, String key, boolean on) { fieldMode(owner, key, on ? FM_SMART : FM_OFF); }
	/** has its owner turned its gifts off? (the Keeper of Bonds' and the Rat King's settings) */
	static boolean giftless(Room r) { ServerPlayer p = owner(Life.server, r); String t = r.key.equals("keeper") ? "bm.nogift_kb" : r.key.equals("ratking") || r.key.equals("king") ? "bm.nogift_rk" : null; return t != null && p != null && p.entityTags().contains(t); }
	static int no(Room r) { return Math.max(1, r.no); }
	private static String homeKey(Room r) { return mine(r) + (no(r) > 1 ? "|" + no(r) : ""); }
	private static String title(Room r) { return info(r.key).name() + "'s Room" + (no(r) > 1 ? " " + no(r) : ""); }
	/** all of that follower's, the first first */
	private static List<Map.Entry<String, Room>> all(String mine) { List<Map.Entry<String, Room>> a = new ArrayList<>(); for (var e : data.rooms.entrySet()) if (mine(e.getValue()).equals(mine)) a.add(e); a.sort(Comparator.comparingInt(e -> no(e.getValue()))); return a; }
	/** the one it lives in now */
	private static String at(String mine) {
		String id = data.at.get(mine); if (id != null && data.rooms.get(id) instanceof Room r && mine(r).equals(mine)) return id;
		var a = all(mine); int main = data.main.getOrDefault(mine, 0);
		for (var e : a) if (no(e.getValue()) == main) return e.getKey();
		return a.isEmpty() ? null : a.get(0).getKey();
	}
	/** is that the one it's living in? */
	static boolean here(Live l) { return l.id != null && l.id.equals(at(mine(l.r))); }
	private static final Map<String, Integer> STOOD = new HashMap<>();                               // (how long you've been stood in another of its rooms)
	private static double off(ServerPlayer o, Room r) { return !o.level().dimension().identifier().toString().equals(r.dim) ? 1e9 : Math.sqrt(o.distanceToSqr(r.x + 0.5, r.y, r.z + 0.5)); }
	// The owner: "add an intelligent solution to rooms that are too close together for the same follower". Two frames in what's all one room (they've a good part of a floor between them: Holidays.one) are one room: the lower number's. A wall between them, and they're
	// two; the wall out again, and they're one. And next door to each other, it doesn't run to and fro after you: you've to be in the other a good while first, and it stays a while once it's come
	/** the one of its rooms this is really a part of, or null: it's a room of its own */
	private static Room part(String id, Room r) {
		if (!(LIVE.get(id) instanceof Live l) || l.scan == null) return null;
		for (var e : all(mine(r))) if (no(e.getValue()) < no(r) && e.getValue().dim.equals(r.dim) && LIVE.get(e.getKey()) instanceof Live x && x.scan != null && Holidays.one(x.scan, l.scan)) return e.getValue();
		return null;
	}
	/** (find) a new frame: is there one of its rooms round it already? */
	private static Room within(ServerLevel lv, ItemFrame f, Room r) {
		Scan mine = null;
		for (var e : all(mine(r))) {
			Room o = e.getValue(); if (!o.dim.equals(r.dim) || new BlockPos(o.x, o.y, o.z).distSqr(new BlockPos(r.x, r.y, r.z)) > 48 * 48) continue;
			Scan there = LIVE.get(e.getKey()) instanceof Live x && x.scan != null ? x.scan : lv.getEntity(UUID.fromString(e.getKey())) instanceof ItemFrame g ? scan(lv, g, o) : null;
			if (there == null) continue;
			if (mine == null) mine = scan(lv, f, r);
			if (Holidays.one(there, mine) || there.cells.contains(f.blockPosition()) && there.closed) return o;
		}
		return null;
	}
	private static final Map<String, Integer> CAME = new HashMap<>();
	/** (each second) where each one with a few of them ought to be: where you are; or in its main one, but for while you've called it to another */
	private static void places(MinecraftServer s) {
		Map<String, Integer> many = new HashMap<>(); for (Room r : data.rooms.values()) many.merge(mine(r), 1, Integer::sum);
		for (var m : many.entrySet()) {
			if (m.getValue() < 2) continue;
			String mine = m.getKey(), cur = at(mine); Room c = data.rooms.get(cur); ServerPlayer o = owner(s, c);
			if (cur != null && LIVE.get(cur) instanceof Live dl && dl.host != null && !Quiet.why(dl).isEmpty()) { STOOD.remove(mine); continue; }      // (Do Not Disturb: it stays in this one)
			if (o == null || out(s, c)) { STOOD.remove(mine); continue; }
			if (part(cur, c) instanceof Room whole) { for (var e : all(mine)) if (e.getValue() == whole) move(s, mine, e.getKey()); STOOD.remove(mine); continue; }
			int main = data.main.getOrDefault(mine, 0); var a = all(mine); a.removeIf(e -> part(e.getKey(), e.getValue()) != null);
			if (main > 0 && a.stream().noneMatch(e -> no(e.getValue()) == main)) { data.main.remove(mine); dirty = true; continue; }      // (its frame's gone)
			if (main > 0) {
				if (no(c) != main && off(o, c) > 100) for (var e : a) if (no(e.getValue()) == main) move(s, mine, e.getKey());
				continue;
			}
			String to = null; double best = 48;
			if (off(o, c) > 48) { for (var e : a) { double d = off(o, e.getValue()); if (d < best) { best = d; to = e.getKey(); } } if (to != null) move(s, mine, to); STOOD.remove(mine); continue; }
			// (both of them close by: it comes over once you've settled in the other. Not out of its bed, or in the middle of something with somebody)
			Live now = LIVE.get(cur); BlockPos b = o.blockPosition();
			if (now == null || now.host == null || now.scan == null || now.scan.cells.contains(b) || o.isSpectator()) { STOOD.remove(mine); continue; }
			for (var e : a) if (!e.getKey().equals(cur) && LIVE.get(e.getKey()) instanceof Live x && x.scan != null && (x.scan.cells.contains(b) || x.scan.cells.contains(b.above()))) to = e.getKey();
			if (to == null) { STOOD.remove(mine); continue; }
			boolean next = data.rooms.get(to) instanceof Room q && new BlockPos(q.x, q.y, q.z).distSqr(new BlockPos(c.x, c.y, c.z)) < 20 * 20;
			if (STOOD.merge(mine, 1, Integer::sum) < (next ? 15 : 6) || Life.now - CAME.getOrDefault(mine, -100000) < (next ? 1200 : 400)) continue;
			Life.S st = Life.STATES.get(now.host);
			if (st != null && (st.lying != 0 || !Duo.able(st) || now.visiting != null)) continue;
			STOOD.remove(mine); move(s, mine, to);
		}
	}
	/** it lives there now: over it walks, if that's near enough to walk to; else it's gone from the one and it's there in the other */
	private static void move(MinecraftServer s, String mine, String id) {
		String cur = at(mine); data.at.put(mine, id); dirty = true; CAME.put(mine, Life.now);
		Live a = cur == null || cur.equals(id) ? null : LIVE.get(cur), b = LIVE.get(id);
		if (a != null && a.host != null) {
			Life.S st = Life.STATES.get(a.host);
			boolean walk = b != null && b.host == null && b.scan != null && !b.scan.stands.isEmpty() && st != null && a.host.isAlive() && a.host.level() == level(s, b.r) && a.host.distanceToSqr(b.r.x, b.r.y, b.r.z) < 50 * 50 && !a.host.entityTags().contains(Trance.TAG) && !Handover.holds(a);
			if (!walk) away(a);
			else {
				if (RoomLife.party(a) != null) RoomLife.finish(a);
				RoomShoes.leave(a, a.host, true, false);   // [feet]
				stop(a); if (st.lying != 0) Life.end(st);
				b.host = a.host; b.anchor = a.anchor; a.host = null; a.anchor = null; a.visiting = null; a.homing = false; Trips.forget(a);
				b.visiting = null; b.task = ""; b.at = null; b.astray = 0; b.outside = 0; b.homing = true; b.nextAct = Life.now + 60;
			}
		}
		if (b != null && b.host == null) b.retry = Life.now + 10;
	}
	/** (you've called in on it today already, in another of its rooms) */
	private static boolean called(Live l, long day) { for (var e : all(mine(l.r))) { Home h = data.homes.get(homeKey(e.getValue())); if (h != null && h != l.h && h.visitDay == day) return true; } return false; }
	static ServerPlayer owner(MinecraftServer s, Room r) { return s.getPlayerList().getPlayer(UUID.fromString(r.owner)); }
	static Crew.Info info(String key) { for (Crew.Info i : Crew.everyone()) if (i.key().equals(key)) return i; return null; }
	static ServerLevel level(MinecraftServer s, Room r) { for (ServerLevel l : s.getAllLevels()) if (l.dimension().identifier().toString().equals(r.dim)) return l; return null; }
	static java.util.Collection<Room> rooms() { return data.rooms.values(); }
	static int tier(int score) { int t = 0; for (int i = 0; i < TIER_AT.length; i++) if (score >= TIER_AT[i]) t = i; return t; }

	/** "Emma's Room" -> emma */
	/** (the pack's own name for its framed body: Donado's "don" to the crew, and "donado" there. He "won't settle down in a room", it said) */
	private static String body(String key) { return key.equals("don") ? "donado" : key; }
	static String who(ItemStack st) {
		Component n = st.get(DataComponents.CUSTOM_NAME);
		if (n == null) return null;
		Matcher m = SIGN.matcher(n.getString().replace('\u2019', '\'').replace('\u2018', '\'').replace('`', '\''));
		if (!m.matches()) return null;
		String t = m.group(1).toLowerCase(Locale.ROOT).trim();
		String k = named(t.replaceAll("('s|'|s')$", ""));
		if (k == null && t.endsWith("s'")) k = named(t.substring(0, t.length() - 1));
		return k != null ? k : t.endsWith("s") ? named(t.substring(0, t.length() - 1)) : null;
	}

	/** "Emma's Room 2" -> 2. "Emma's Room" and "Emma's Room 1" are the one room */
	private static int number(ItemStack st) {
		Component n = st.get(DataComponents.CUSTOM_NAME); Matcher m = n == null ? null : SIGN.matcher(n.getString());
		return m == null || !m.matches() || m.group(2) == null ? 1 : Math.max(1, Integer.parseInt(m.group(2)));
	}

	private static String named(String t) {
		t = t.replaceAll("^(the|mr\\.?|your|my) ", "");
		if (t.isEmpty()) return null;
		if (t.equals("end") || t.equals("world's end") || t.equals("worlds end") || t.equals("worldsend")) return WorldEnd.KEY;
		if (t.equals("maw") || t.equals("cerulean maw") || t.equals("ghost ship") || t.equals("ship")) return CeruleanMaw.KEY;
		if (t.equals("lyra") || t.equals("starmage") || t.equals("starlight mage") || t.equals("mage")) return StarMage.KEY;
		if (t.equals("pipshark") || t.equals("chomping pipshark") || t.equals("pip")) return Pipshark.KEY;
		if (t.equals("chubby") || t.equals("snowman") || t.equals("chubby the snowman") || t.equals("chubby, the snowman")) return Chubby.KEY;
		if (t.equals("creeper") || t.equals("sir sizzle") || t.equals("sizzle") || t.equals("gentleman creeper")) return GentleCreeper.KEY;
		if (t.equals("weevil") || t.equals("senor weevil") || t.equals("se\u00f1or weevil")) return MythicPack.KEY_WEEVIL;
		if (t.equals("bloop") || t.equals("the bloop")) return MythicPack.KEY_BLOOP;
		if (t.equals("kitsy") || t.equals("kitsune")) return MythicPack.KEY_KITSY;
		if (t.equals("brasswork") || t.equals("aurelius") || t.equals("aurelius-ix")) return MythicPack.KEY_BRASS;
		for (Crew.Info i : Crew.everyone()) if (i.key().equals(t) || i.name().toLowerCase(Locale.ROOT).replaceAll("^(the|mr\\.?) ", "").equals(t)) return i.key();
		for (Crew.Info i : Crew.everyone()) for (String w : i.name().toLowerCase(Locale.ROOT).split("[ ,.]+")) if (w.length() > 2 && w.equals(t) && !Set.of("the", "king", "queen", "dread").contains(w)) return i.key();
		return null;
	}

	// ------------------------------------------------------------------------------------------------ every tick (Life)
	static void tick(MinecraftServer s) {
		RoomLife.tick(s);
		if (Life.now % 5 == 0) for (Live l : LIVE.values()) if (l.host != null && out(s, l.r)) away(l);
		if (Life.now % 40 == 7) for (ServerPlayer p : s.getPlayerList().getPlayers()) if (p.level() instanceof ServerLevel lv) find(s, lv, p);
		for (Handover.Stay h : List.copyOf(Handover.STAYING)) if (h.now == null && Life.now > h.tick) {              // (3.7j: sent home, and home already)
			try {
				if (h.l.host == null && level(s, h.l.r) instanceof ServerLevel lv && lv.getEntity(UUID.fromString(h.l.id)) instanceof ItemFrame f && Life.now - h.tick < 5 && !out(s, h.l.r)) { in(s, lv, h.l, f, h.at); Handover.settled(h, h.l.host); }
				else if (Life.now - h.tick >= 5) Handover.settled(h, null);
			} catch (Exception x) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: {} staying home", h.l.r.key, x); Handover.settled(h, null); }
		}
		if (Life.now % 20 != 3) return;
		RoomDays.presence(s);
		RoomDays.owed();
		strays();
		places(s);
		for (var e : List.copyOf(data.rooms.entrySet())) {
			Room rm = e.getValue();                                                               // (3.7h: is its owner right away from here?)
			ServerPlayer o = owner(s, rm);
			if (o == null || !o.level().dimension().identifier().toString().equals(rm.dim) || o.distanceToSqr(rm.x, rm.y, rm.z) > 100 * 100) { if (rm.outSince == 0) rm.outSince = Math.max(1, Life.now); rm.backSince = 0; }
			else if (rm.outSince != 0 && rm.backSince == 0) rm.backSince = Life.now;
			try { room(s, e.getKey(), e.getValue()); }
			catch (Exception x) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: {}'s room", e.getValue().key, x); LIVE.remove(e.getKey()); }
		}
		if (Life.now % 40 == 3) for (Live l : List.copyOf(LIVE.values())) looks(s, l);
		if (Life.now % 6000 == 3) save();
	}

	/** frames with a name on them, round you */
	private static void find(MinecraftServer s, ServerLevel lv, ServerPlayer p) {
		for (ItemFrame f : lv.getEntitiesOfClass(ItemFrame.class, p.getBoundingBox().inflate(16))) {
			String key = who(f.getItem()), id = f.getUUID().toString();
			if (key == null || f.entityTags().contains("bm.ff") || p.isSpectator()) continue;
			Room had = data.rooms.get(id);
			int no1 = number(f.getItem());
			if (had != null && had.key.equals(key) && no(had) == no1) continue;
			ServerPlayer near = p;
			for (ServerPlayer q : lv.players()) if (!q.isSpectator() && q.distanceToSqr(f) < near.distanceToSqr(f)) near = q;
			if (near.distanceTo(f) > 8) continue;
			String no = null, name = info(key).name();
			if (!key.equals("chaos") && !key.equals("shadow") && !key.equals("worldsend") && !key.equals(CeruleanMaw.KEY) && !key.equals(StarMage.KEY) && !key.equals(Pipshark.KEY) && !key.equals(Chubby.KEY) && !key.equals(GentleCreeper.KEY) && !MythicPack.BY_KEY.containsKey(key) && s.getFunctions().get(Identifier.fromNamespaceAndPath("bm", "p68/spawn_" + body(key))).isEmpty()) no = name + " won't settle down in a room.";
			else if (!Dex.met(near, key)) no = "You haven't met " + name + " yet.";
			else for (var e : data.rooms.entrySet()) if (!e.getKey().equals(id) && e.getValue().key.equals(key) && no(e.getValue()) == no1 && e.getValue().owner.equals(near.getUUID().toString()))
				no = (no1 == 1 ? name + " has a room already" : name + " has a Room " + no1 + " already") + ", at " + e.getValue().x + " " + e.getValue().y + " " + e.getValue().z + ". Another one's \"" + name + "'s Room " + (no(all(near.getUUID() + "|" + key).getLast().getValue()) + 1) + "\".";
			if (no != null) {
				if (Life.now - TOLD.getOrDefault(f.getUUID(), -100000) > 1200) { TOLD.put(f.getUUID(), Life.now); near.sendOverlayMessage(Component.literal(no).withColor(0xC8B090)); }
				continue;
			}
			if (had != null && had.key.equals(key)) {                                               // (the same room, with another number to it)
				Home h = data.homes.remove(homeKey(had)); had.no = no1; if (h != null) data.homes.put(homeKey(had), h); dirty = true; continue;
			}
			Room r = new Room(); r.no = no1;
			r.dim = lv.dimension().identifier().toString(); r.owner = near.getUUID().toString(); r.ownerName = near.getScoreboardName(); r.key = key;
			BlockPos b = f.blockPosition(); r.x = b.getX(); r.y = b.getY(); r.z = b.getZ();
			if (within(lv, f, r) instanceof Room o) {
				if (Life.now - TOLD.getOrDefault(f.getUUID(), -100000) > 1200) { TOLD.put(f.getUUID(), Life.now); near.sendOverlayMessage(Component.literal("This is all one room with " + title(o) + ". Put a wall or a door between them, and it'll be " + title(r) + ".").withColor(0xC8B090)); }
				continue;
			}
			Live old = LIVE.remove(id);
			if (old != null) { if (!old.r.key.equals(key)) Holidays.leaving(lv, old); away(old); }
			data.rooms.put(id, r); dirty = true; Welcome.moved(home(r));
			boolean hasTool = false;
			for (int sl = 0; sl < near.getInventory().getContainerSize(); sl++) if (RoomManager.isTool(near.getInventory().getItem(sl))) { hasTool = true; break; }
			String ownId = near.getUUID().toString();
			if (!hasTool && data.rooms.values().stream().filter(q -> q.owner.equals(ownId)).count() == 1) {
				Decor.give(near, RoomManager.tool());
				near.sendSystemMessage(Component.literal(info(key).name() + " handed you a Room Directory! Right-click it anytime to manage rooms remotely.").withColor(0xFFE08A));
			}
			near.sendOverlayMessage(Component.literal(title(r) + "! ").withColor(info(key).color()).append(Component.literal("Right-click the frame to see how it's doing.").withColor(0xAAAAAA)));
		}
	}

	/** its follower's out with its owner */
	private static boolean out(MinecraftServer s, Room r) {
		Crew.Info i = info(r.key);
		Set<Entity> all = i == null ? null : Present.entities(i.tag());
		if (all == null) { ServerPlayer p = owner(s, r); if (p != null) for (TamableAnimal f : Crew.mine(p, 64)) if (Crew.info(f) == i) return true; return false; }
		for (Entity e : all) if (e instanceof TamableAnimal t && t.isAlive() && !t.entityTags().contains("bm.ffpet") && t.getOwnerReference() != null && t.getOwnerReference().getUUID().toString().equals(r.owner)) return true;
		return false;
	}

	private static void room(MinecraftServer s, String id, Room r) {
		ServerLevel lv = level(s, r);
		BlockPos b = new BlockPos(r.x, r.y, r.z);
		Live l = LIVE.get(id);
		if (l != null && l.remoteVisit && l.host != null && l.host.isAlive() && l.visiting != null) {
			Live hostRoom = LIVE.get(l.visiting);
			if (hostRoom != null && hostRoom.host != null && hostRoom.host.isAlive() && hostRoom.host.level() == lv) {
				ServerPlayer hostNear = null;
				for (ServerPlayer p : lv.players()) if (p.distanceToSqr(l.host.position()) < 96 * 96 && (hostNear == null || p.distanceToSqr(l.host.position()) < hostNear.distanceToSqr(l.host.position()))) hostNear = p;
				if (hostNear != null) {
					unseen = hostNear.isSpectator();
					try { live(s, lv, l, hostNear); } finally { unseen = false; }
					return;
				}
			}
		}
		if (lv == null || !lv.isPositionEntityTicking(b)) { if (l != null) { away(l); LIVE.remove(id); } return; }
		ServerPlayer near = null;
		// 4.1g: Keep rooms & holiday decor loaded out to 96 blocks (unload hysteresis at 112 blocks) so decor never vanishes or visibly pops back in!
		double keepR = l != null ? 112.0 * 112.0 : 96.0 * 96.0;
		for (boolean all : new boolean[] { false, true }) if (near == null) for (ServerPlayer p : lv.players()) if (p.isSpectator() == all && p.distanceToSqr(Vec3.atCenterOf(b)) < keepR && (near == null || p.distanceToSqr(Vec3.atCenterOf(b)) < near.distanceToSqr(Vec3.atCenterOf(b)))) near = p;
		if (near == null) { if (l != null) { away(l); LIVE.remove(id); } return; }
		if (l == null) { l = new Live(); l.id = id; l.r = r; l.h = home(r); l.nextStock = Life.now + 100; l.nextHint = Life.now + 600; l.retry = Life.now + 30; LIVE.put(id, l); }
		if (!(lv.getEntity(UUID.fromString(id)) instanceof ItemFrame f) || !r.key.equals(who(f.getItem()))) {
			if (++l.miss < 3) return;                                             // (the chunk's things may come in after it)
			Holidays.leaving(lv, l); away(l); LIVE.remove(id); data.rooms.remove(id); dirty = true; return;
		}
		l.miss = 0;
		boolean firstScan = l.scan == null;
		if (firstScan || Life.now - l.scanAt >= 100) { Scan had = l.scan; l.scan = scan(lv, f, r); if (had != null) RoomDays.compare(l, had, near); l.scanAt = Life.now; Holidays.seen(l); news(l); if (l.anchor != null) size(s, l, l.anchor); if (firstScan) Holidays.ensureRoom(s, lv, l); }
		// (carried off - a boat, a portal, a push: put away, and home again in a moment; 4.1e: never despawn mid-visit up to 180 blocks or remoteVisit!)
		if (l.host != null && !l.remoteVisit && (l.host.level() != lv || l.visiting == null && l.host.distanceToSqr(Vec3.atCenterOf(b)) > 56 * 56 || l.visiting != null && l.host.distanceToSqr(Vec3.atCenterOf(b)) > 200 * 200)) { away(l); l.retry = Life.now + 40; return; }
		if (out(s, r)) { if (l.host != null) away(l); l.retry = Life.now + 60; return; }
		if (!here(l)) { if (l.host != null) away(l); l.retry = Life.now + 10; return; }                // (it's in another of its rooms)
		double nearDistSq = near.distanceToSqr(Vec3.atCenterOf(b));
		if (l.host != null && nearDistSq > 72 * 72 && l.visiting == null) { away(l); l.retry = Life.now + 20; return; }
		if (l.host == null || !l.host.isAlive()) {
			if (nearDistSq > 64 * 64) return;                                     // (room & holiday decor stay loaded out to 112 blocks; resident spawns once within 64)
			if (l.host != null) { away(l); l.retry = Life.now + 200; }
			if (Life.now < l.retry) return;
			l.retry = Life.now + 600;
			in(s, lv, l, f);
			if (l.host == null) return;
		}
		unseen = near.isSpectator();
		try { live(s, lv, l, near); } finally { unseen = false; }
	}
	/** (Words) nobody to hear it */
	static boolean unseen;

	// ------------------------------------------------------------------------------------------------ in and out
	private static void in(MinecraftServer s, ServerLevel lv, Live l, ItemFrame f) { in(s, lv, l, f, null); }
	private static void in(MinecraftServer s, ServerLevel lv, Live l, ItemFrame f, Vec3 stay) {
		if (l.scan.stands.isEmpty()) return;
		BlockPos at = l.scan.stands.get(0);
		for (BlockPos b : l.scan.stands) if (b.distSqr(f.blockPosition()) < at.distSqr(f.blockPosition())) at = b;
		Vec3 v = stay != null ? stay : Vec3.atBottomCenterOf(at);
		// Re-adopt an existing at-home host in this room before spawning a new one (prevents login/chunk-load respawn animation and duplicates)
		if (stay == null) {
			TamableAnimal found = null;
			for (TamableAnimal t : lv.getEntitiesOfClass(TamableAnimal.class, f.getBoundingBox().inflate(24), x -> x.isAlive() && x.entityTags().contains("bm.ffpet") && x.entityTags().contains(PET))) {
				Crew.Info ti = Crew.info(t);
				if (ti == null || !ti.key().equals(l.r.key)) continue;
				if (!l.scan.cells.contains(t.blockPosition()) && t.distanceToSqr(v) > 36) continue;
				boolean taken = false;
				for (Live o : LIVE.values()) if (o != l && o.host == t) { taken = true; break; }
				if (taken) continue;
				if (found == null) found = t;
				else t.discard(); // remove duplicate stray for this same room
			}
			if (found != null) {
				l.host = found;
				for (ArmorStand as : lv.getEntitiesOfClass(ArmorStand.class, found.getBoundingBox().inflate(12), x -> x.entityTags().contains(ANCHOR))) {
					boolean taken = false;
					for (Live o : LIVE.values()) if (o != l && o.anchor == as) { taken = true; break; }
					if (!taken) { l.anchor = as; break; }
				}
				Handover.dressed(lv, l);
				Life.at(l.host, "data merge entity @s {Invulnerable:1b}");
				l.host.setHealth(l.host.getMaxHealth());
				l.nextAct = Life.now + 60; l.task = ""; l.visiting = null; l.outside = 0;
				return;
			}
		}
		UUID u = UUID.randomUUID();
		String ints = (int) (u.getMostSignificantBits() >> 32) + "," + (int) u.getMostSignificantBits() + "," + (int) (u.getLeastSignificantBits() >> 32) + "," + (int) u.getLeastSignificantBits();
		Life.at(f, String.format(Locale.ROOT, "summon minecraft:armor_stand %.2f %.2f %.2f {UUID:[I;%s],Rotation:[%.1ff,0f],Tags:[\"%s\"],Marker:1b,Invisible:1b,NoGravity:1b,Invulnerable:1b,Silent:1b}",
			v.x, v.y, v.z, ints, f.getDirection().getAxis().isHorizontal() ? f.getDirection().toYRot() : 0f, ANCHOR));
		if (!(lv.getEntity(u) instanceof ArmorStand a)) return;
		// (your scores for it: its form, its outfit, its honours)
		var sb = s.getScoreboard();
		for (var e : List.copyOf(sb.listPlayerScores(ScoreHolder.forNameOnly(l.r.ownerName)).object2IntEntrySet())) {
			String o = e.getKey().getName();
			if (e.getIntValue() == 0 && !o.equals("bm.lhform") || !o.startsWith("bm.") || o.startsWith("bm.ff") || e.getKey().getCriteria().isReadOnly() || Set.of("bm.pid", "bm.act", "bm.menu", "bm.orph").contains(o)) continue;
			sb.getOrCreatePlayerScore(a, e.getKey()).set(e.getIntValue());
		}
		// (6.2, the owner: "Lightbringer switches to the male form at home, even if the female form is active in the field": she is 0, and a 0 was left out: with none, the pack tossed a coin)
		if (l.r.key.equals("lightbringer") && sb.getObjective("bm.lhform") instanceof net.minecraft.world.scores.Objective lh) { var i = sb.getPlayerScoreInfo(ScoreHolder.forNameOnly(l.r.ownerName), lh); sb.getOrCreatePlayerScore(a, lh).set(i == null ? 0 : i.value()); }
		hushUntil = Life.now + 5;
		Handover.hushFor(4);
		Life.at(a, "function bm:p21/pid");
		Life.at(a, "scoreboard players operation #ff bm.pid = @s bm.pid");
		Life.at(a, "scoreboard players operation #me bm.pid = @s bm.pid");                        // (3.8g: whose it is, to whatever dresses it: the Gem of Creativity's art skin is worn by "#me", and that was whoever had been dressed last)
		// (the owner: "non-active followers with assigned rooms should still be out on dread nights": they won't be CALLED on one, but they're home already)
		boolean dread = dread(s, lv);
		size(s, l, a);
		if (dread) Life.at(a, "scoreboard players set #dnight bm.bm 0");
		// (the owner: "Changing a follower's look from the Room UI doesn't change how they actually look in their room": the pack dresses a framed one from its stand's scores, and finds the stand by this tag. Only while it's
		//  made: a stand that keeps the tag is taken for a frame's, and cleared away)
		for (String t : looksOf(l)) a.addTag(t);                                                   // (and the looks that are a tag on you, not a score: Emma's KillerWatt look, the 8-bit outfits)
		a.addTag("bm.nogift_kb"); a.addTag("bm.nogift_rk");                                       // (their little gifts are for a pocket, and a stand has none: it was handed them, whatever you'd said. At home it's the chest)
		a.addTag("bm.ffa");
		if (l.r.key.equals("shadow")) {
			try { l.host = OwnShadow.roomHost(lv, l.r.owner, v, f.getDirection().getAxis().isHorizontal() ? f.getDirection().toYRot() : 0f); } finally { a.removeTag("bm.ffa"); if (dread) Life.at(a, "scoreboard players set #dnight bm.bm 1"); }
		} else if (l.r.key.equals("chaos")) {
			try {
				float fyaw = f.getDirection().getAxis().isHorizontal() ? f.getDirection().toYRot() : 0f;
				l.host = ChaosGem.spawnRoomHost(lv, l.r.owner, l.r.ownerName, v, fyaw, UUID.fromString(l.id));
			} finally { a.removeTag("bm.ffa"); if (dread) Life.at(a, "scoreboard players set #dnight bm.bm 1"); }
		} else if (l.r.key.equals("worldsend")) {
			try {
				float fyaw = f.getDirection().getAxis().isHorizontal() ? f.getDirection().toYRot() : 0f;
				l.host = WorldEnd.spawnRoomHost(lv, l.r.owner, v, fyaw);
			} finally { a.removeTag("bm.ffa"); if (dread) Life.at(a, "scoreboard players set #dnight bm.bm 1"); }
		} else if (l.r.key.equals(CeruleanMaw.KEY)) {
			try {
				float fyaw = f.getDirection().getAxis().isHorizontal() ? f.getDirection().toYRot() : 0f;
				l.host = CeruleanMaw.spawnRoomHost(lv, l.r.owner, v, fyaw);
			} finally { a.removeTag("bm.ffa"); if (dread) Life.at(a, "scoreboard players set #dnight bm.bm 1"); }
		} else if (l.r.key.equals(StarMage.KEY)) {
			try {
				float fyaw = f.getDirection().getAxis().isHorizontal() ? f.getDirection().toYRot() : 0f;
				l.host = StarMage.spawnRoomHost(lv, l.r.owner, v, fyaw);
			} finally { a.removeTag("bm.ffa"); if (dread) Life.at(a, "scoreboard players set #dnight bm.bm 1"); }
		} else if (l.r.key.equals(Pipshark.KEY)) {
			try {
				float fyaw = f.getDirection().getAxis().isHorizontal() ? f.getDirection().toYRot() : 0f;
				l.host = Pipshark.spawnRoomHost(lv, l.r.owner, v, fyaw);
			} finally { a.removeTag("bm.ffa"); if (dread) Life.at(a, "scoreboard players set #dnight bm.bm 1"); }
		} else if (l.r.key.equals(Chubby.KEY)) {
			try {
				float fyaw = f.getDirection().getAxis().isHorizontal() ? f.getDirection().toYRot() : 0f;
				l.host = Chubby.spawnRoomHost(lv, l.r.owner, v, fyaw);
			} finally { a.removeTag("bm.ffa"); if (dread) Life.at(a, "scoreboard players set #dnight bm.bm 1"); }
		} else if (l.r.key.equals(GentleCreeper.KEY)) {
			try {
				float fyaw = f.getDirection().getAxis().isHorizontal() ? f.getDirection().toYRot() : 0f;
				l.host = GentleCreeper.spawnRoomHost(lv, l.r.owner, v, fyaw);
			} finally { a.removeTag("bm.ffa"); if (dread) Life.at(a, "scoreboard players set #dnight bm.bm 1"); }
		} else if (MythicPack.BY_KEY.containsKey(l.r.key)) {
			try {
				float fyaw = f.getDirection().getAxis().isHorizontal() ? f.getDirection().toYRot() : 0f;
				l.host = MythicPack.spawnRoomHost(lv, l.r.owner, l.r.key, v, fyaw);
			} finally { a.removeTag("bm.ffa"); if (dread) Life.at(a, "scoreboard players set #dnight bm.bm 1"); }
		} else {
			try { Life.at(a, "execute at @s run function bm:p68/spawn_" + body(l.r.key)); }
			finally { a.removeTag("bm.ffa"); if (dread) Life.at(a, "scoreboard players set #dnight bm.bm 1"); }
			var pid = sb.getObjective("bm.pid");
			var mine = pid == null ? null : sb.getPlayerScoreInfo(a, pid);
			if (mine != null) for (TamableAnimal t : lv.getEntitiesOfClass(TamableAnimal.class, a.getBoundingBox().inflate(10), x -> x.entityTags().contains("bm.ffpet"))) {
				var i = sb.getPlayerScoreInfo(t, pid);
				if (i != null && i.value() == mine.value()) { l.host = t; break; }
			}
		}
		if (l.host == null) { sb.resetAllPlayerScores(a); a.discard(); return; }                    // (it won't come out just now: a Dread Night, a rest after a faint)
		l.anchor = a;
		l.host.addTag(PET);
		l.host.addTag("bm.rmsilent");
		Handover.dressed(lv, l);                                                                   // (shoes and regalia, before anybody sees it without)
		Life.at(l.host, "data merge entity @s {Invulnerable:1b}");
		l.host.setHealth(l.host.getMaxHealth());
		if (stay == null && !l.scan.cells.contains(l.host.blockPosition())) l.host.teleportTo(v.x, v.y, v.z);
		l.nextAct = Life.now + 60; l.task = ""; l.visiting = null; l.outside = 0;
	}

	static long day(ServerLevel lv) { return lv.getServer().overworld().getDefaultClockTime() / 24000L; }
	static boolean dread(MinecraftServer s, ServerLevel lv) {
		var o = s.getScoreboard().getObjective("bm.bm");
		var i = o == null ? null : s.getScoreboard().getPlayerScoreInfo(ScoreHolder.forNameOnly("#dnight"), o);
		return i != null && i.value() == 1 && lv.dimension() == net.minecraft.world.level.Level.OVERWORLD;
	}

	/** (the owner: "Ensure large followers like Apophiss don't go into full size mode (unless the room fits them)") Companion size at home; its full size only if that's
	 *  what you've chosen for it, and it's a hall: seven blocks clear, and the floor to go with it. (The pack reads its owner's switch all the time: here, the stand's.) */
	private static void size(MinecraftServer s, Live l, ArmorStand a) {
		boolean hall = l.scan.closed && l.scan.tall >= 7 && l.scan.stands.size() >= 80;
		var sb = s.getScoreboard();
		for (var z : net.blackmarket.companion.body.HeistSize.small().entrySet()) {
			var o = sb.getObjective(z.getKey());
			if (o == null) continue;
			var his = sb.getPlayerScoreInfo(ScoreHolder.forNameOnly(l.r.ownerName), o);
			int want = hall && his != null ? his.value() : z.getValue();
			var now = sb.getPlayerScoreInfo(a, o);
			if (now == null || now.value() != want) sb.getOrCreatePlayerScore(a, o).set(want);
		}
	}

	/** (Touch) is it one of p's, at home? */
	public static boolean yours(ServerPlayer p, Entity f) { for (Live l : LIVE.values()) if (l.host == f) return l.r.owner.equals(p.getUUID().toString()); return false; }

	static boolean lives(String owner, String key) { return data.rooms.values().stream().anyMatch(r -> r.owner.equals(owner) && r.key.equals(key)); }   // [feet]
	/** (Match) how a resident is with whoever it lives with */
	static Bonds.Memo memo(Entity f) { for (Live l : LIVE.values()) if (l.host == f) return Bonds.peek(UUID.fromString(l.r.owner), l.r.key); return null; }

	/** (Handover) the one of p's that's at home, right by p */
	static Live resident(ServerPlayer p, String key) {
		for (Live l : LIVE.values()) if (l.host != null && l.host.isAlive() && l.r.key.equals(key) && l.r.owner.equals(p.getUUID().toString()) && l.host.level() == p.level() && l.host.distanceTo(p) < Handover.NEAR
			&& !l.host.entityTags().contains(Trance.TAG)) return l;
		return null;
	}

	/** (Handover) its room, if it's standing in it or right by it, and nobody's in */
	static Live homeOf(UUID owner, String key, ServerLevel lv, Vec3 at) {
		for (Live l : LIVE.values()) {
			if (l.host != null || l.scan == null || l.scan.stands.isEmpty() || !l.r.key.equals(key) || !l.r.owner.equals(owner.toString()) || !l.r.dim.equals(lv.dimension().identifier().toString())) continue;
			BlockPos b = BlockPos.containing(at.x, at.y + 0.1, at.z);
			if (l.scan.cells.contains(b) || l.scan.cells.contains(b.above()) || at.distanceTo(new Vec3(l.r.x + 0.5, l.r.y, l.r.z + 0.5)) < 10) { if (!here(l)) { data.at.put(mine(l.r), l.id); dirty = true; } return l; }
		}
		return null;
	}

	/** (Handover) it's gone with you: its body at home is taken out, and nothing's made of it */
	static void gone(Live l, TamableAnimal host) {
		if (l.host == host) {
			if (l.cushion != null) { l.cushion = null; Cushions.off(host); }
			RoomShoes.leave(l, host, false, false);   // [feet]
			RoomLife.stopped(l);
			l.task = ""; l.at = null; l.host = null; l.visiting = null; l.retry = Life.now + 60;
			if (l.anchor != null) { if (l.anchor.level().getServer() != null) l.anchor.level().getServer().getScoreboard().resetAllPlayerScores(l.anchor); l.anchor.discard(); l.anchor = null; }
		}
		if (host instanceof net.minecraft.world.entity.animal.wolf.Wolf cw && cw.entityTags().contains(ChaosGem.HOST_TAG)) ChaosGem.discardRoomHost(cw);
		else if (host instanceof net.minecraft.world.entity.animal.wolf.Wolf ww && ww.entityTags().contains(WorldEnd.HOST_TAG)) WorldEnd.discardRoomHost(ww);
		else if (host instanceof net.minecraft.world.entity.animal.wolf.Wolf mw && mw.entityTags().contains(CeruleanMaw.HOST_TAG) && mw.level() instanceof ServerLevel mlv) CeruleanMaw.discardRoomHost(mlv, mw);
		else if (host instanceof net.minecraft.world.entity.animal.wolf.Wolf smw && smw.entityTags().contains(StarMage.HOST_TAG)) StarMage.discardRoomHost(smw);
		else if (host instanceof net.minecraft.world.entity.animal.wolf.Wolf psw && psw.entityTags().contains(Pipshark.HOST_TAG)) Pipshark.discardRoomHost(psw);
		else if (host instanceof net.minecraft.world.entity.animal.wolf.Wolf cbw && cbw.entityTags().contains(Chubby.HOST_TAG)) Chubby.discardRoomHost(cbw);
		else if (host instanceof net.minecraft.world.entity.animal.wolf.Wolf crw && crw.entityTags().contains(GentleCreeper.HOST_TAG)) GentleCreeper.discardRoomHost(crw);
		else if (host instanceof net.minecraft.world.entity.animal.wolf.Wolf mpw && MythicPack.ALL.stream().anyMatch(sp -> mpw.entityTags().contains(sp.hostTag()))) MythicPack.discardRoomHost(mpw);
		else if (!host.isRemoved() && host.level() instanceof ServerLevel lv) net.blackmarket.companion.body.OneOfEach.remove(lv, host);
	}

	/** (Handover) its host gone, its parts left standing for the moment */
	static void undress(Live l) {
		RoomShoes.leave(l, l.host, false, true);   // [feet]
		stop(l);
		if (l.host != null) l.host.discard();
		if (l.anchor != null) { if (l.anchor.level().getServer() != null) l.anchor.level().getServer().getScoreboard().resetAllPlayerScores(l.anchor); l.anchor.discard(); }
		l.host = null; l.anchor = null; l.visiting = null; l.homing = false; Trips.forget(l);
	}

	private static void away(Live l) {
		if (Handover.holds(l)) return;
		RoomShoes.leave(l, l.host, true, false);   // [feet]
		stop(l);
		if (l.host != null && l.host.isAlive()) {
			if (l.host instanceof net.minecraft.world.entity.animal.wolf.Wolf cw && cw.entityTags().contains(ChaosGem.HOST_TAG)) ChaosGem.discardRoomHost(cw);
			else if (l.host instanceof net.minecraft.world.entity.animal.wolf.Wolf ww && ww.entityTags().contains(WorldEnd.HOST_TAG)) WorldEnd.discardRoomHost(ww);
			else if (l.host instanceof net.minecraft.world.entity.animal.wolf.Wolf mw && mw.entityTags().contains(CeruleanMaw.HOST_TAG) && mw.level() instanceof ServerLevel mlv) CeruleanMaw.discardRoomHost(mlv, mw);
			else if (l.host instanceof net.minecraft.world.entity.animal.wolf.Wolf smw && smw.entityTags().contains(StarMage.HOST_TAG)) StarMage.discardRoomHost(smw);
			else if (l.host instanceof net.minecraft.world.entity.animal.wolf.Wolf psw && psw.entityTags().contains(Pipshark.HOST_TAG)) Pipshark.discardRoomHost(psw);
			else if (l.host instanceof net.minecraft.world.entity.animal.wolf.Wolf cbw && cbw.entityTags().contains(Chubby.HOST_TAG)) Chubby.discardRoomHost(cbw);
			else if (l.host instanceof net.minecraft.world.entity.animal.wolf.Wolf crw && crw.entityTags().contains(GentleCreeper.HOST_TAG)) GentleCreeper.discardRoomHost(crw);
			else if (l.host instanceof net.minecraft.world.entity.animal.wolf.Wolf mpw && MythicPack.ALL.stream().anyMatch(sp -> mpw.entityTags().contains(sp.hostTag()))) MythicPack.discardRoomHost(mpw);
			else { hushUntil = Life.now + 5; Life.at(l.host, "execute at @s run function bm:p68/drop"); }
		}
		if (l.anchor != null) { if (l.anchor.level().getServer() != null) l.anchor.level().getServer().getScoreboard().resetAllPlayerScores(l.anchor); l.anchor.discard(); }
		l.host = null; l.anchor = null; l.visiting = null; l.homing = false; Trips.forget(l);
	}

	/** one that's been left standing somehow (a crash, a chunk that went first) */
	private static void strays() {
		Set<Entity> ours = Collections.newSetFromMap(new IdentityHashMap<>());
		for (Live l : LIVE.values()) { if (l.host != null) ours.add(l.host); if (l.anchor != null) ours.add(l.anchor); }
		for (Entity e : Present.watched(ANCHOR)) if (!ours.contains(e)) e.discard();
		for (Entity e : Present.watched(PET)) {
			if (ours.contains(e)) continue;
			int n = STRAY.merge(e.getUUID(), 1, Integer::sum);
			if (n == 3 || n == 8) {
				if (e instanceof net.minecraft.world.entity.animal.wolf.Wolf cw && cw.entityTags().contains(ChaosGem.HOST_TAG)) ChaosGem.discardRoomHost(cw);
				else if (e instanceof net.minecraft.world.entity.animal.wolf.Wolf ww && ww.entityTags().contains(WorldEnd.HOST_TAG)) WorldEnd.discardRoomHost(ww);
				else if (e instanceof net.minecraft.world.entity.animal.wolf.Wolf mw && mw.entityTags().contains(CeruleanMaw.HOST_TAG) && mw.level() instanceof ServerLevel mlv) CeruleanMaw.discardRoomHost(mlv, mw);
				else if (e instanceof net.minecraft.world.entity.animal.wolf.Wolf smw && smw.entityTags().contains(StarMage.HOST_TAG)) StarMage.discardRoomHost(smw);
				else if (e instanceof net.minecraft.world.entity.animal.wolf.Wolf psw && psw.entityTags().contains(Pipshark.HOST_TAG)) Pipshark.discardRoomHost(psw);
				else if (e instanceof net.minecraft.world.entity.animal.wolf.Wolf cbw && cbw.entityTags().contains(Chubby.HOST_TAG)) Chubby.discardRoomHost(cbw);
				else if (e instanceof net.minecraft.world.entity.animal.wolf.Wolf crw && crw.entityTags().contains(GentleCreeper.HOST_TAG)) GentleCreeper.discardRoomHost(crw);
				else if (e instanceof net.minecraft.world.entity.animal.wolf.Wolf mpw && MythicPack.ALL.stream().anyMatch(sp -> mpw.entityTags().contains(sp.hostTag()))) MythicPack.discardRoomHost(mpw);
				else { hushUntil = Life.now + 5; Life.at(e, "execute at @s run function bm:p68/drop"); }
			}
			if (n > 14) { e.discard(); STRAY.remove(e.getUUID()); }
		}
		if (Life.now % 1200 == 3) STRAY.clear();
	}

	// ------------------------------------------------------------------------------------------------ the room itself
	/** what it's at, at home */
	static String at(Life.S st) { Live l = Duo.live(st); return l == null ? "" : l.task; }
	static boolean wall(ServerLevel lv, BlockPos p, BlockState b) {
		Block k = b.getBlock();
		return b.isCollisionShapeFullBlock(lv, p) || k instanceof DoorBlock || k instanceof TrapDoorBlock || k instanceof FenceBlock || k instanceof FenceGateBlock || k instanceof WallBlock
			|| k instanceof IronBarsBlock || k instanceof StairBlock || k instanceof SlabBlock;
	}

	private static Set<BlockPos> flood(ServerLevel lv, BlockPos from) {
		Set<BlockPos> in = new HashSet<>();
		if (wall(lv, from, lv.getBlockState(from))) return null;
		ArrayDeque<BlockPos> q = new ArrayDeque<>(); q.add(from); in.add(from);
		while (!q.isEmpty()) {
			BlockPos c = q.poll();
			for (Direction d : Direction.values()) {
				BlockPos n = c.relative(d);
				if (in.contains(n) || !lv.isLoaded(n) || wall(lv, n, lv.getBlockState(n))) continue;
				if (in.size() > 1600 || Math.abs(n.getX() - from.getX()) > 18 || Math.abs(n.getZ() - from.getZ()) > 18 || Math.abs(n.getY() - from.getY()) > 12) return null;
				in.add(n); q.add(n);
			}
		}
		return in.size() < 4 ? null : in;
	}

	private static final String[] DECOR = { "potted", "flower_pot", "carpet", "banner", "candle", "lantern", "_head", "skull", "decorated_pot", "bookshelf", "stained_glass", "jukebox", "campfire", "bell",
		"chain", "glazed", "leaves", "sapling", "cake", "lectern", "loom", "cartography", "anvil", "enchanting", "brewing", "cauldron", "note_block", "amethyst", "coral", "sea_pickle", "shelf", "wool",
		"quartz", "vine", "moss", "azalea", "globe", "target", "smithing", "grindstone", "lightning_rod", "copper_bulb", "end_rod", "beacon", "dragon_egg", "tinted", "sculk", "froglight", "curtain", "statue" };

	/** is there anything over it? */
	private static boolean roof(ServerLevel lv, BlockPos b) {
		for (int y = 1; y <= 12; y++) if (!lv.getBlockState(b.above(y)).getCollisionShape(lv, b.above(y)).isEmpty()) return true;
		return false;
	}

	private static Set<BlockPos> reach(ServerLevel lv, BlockPos from, boolean roofed) {
		Set<BlockPos> in = new HashSet<>();
		ArrayDeque<BlockPos> q = new ArrayDeque<>(); q.add(from); in.add(from);
		int r = roofed ? 9 : 5;
		while (!q.isEmpty() && in.size() < 1600) {
			BlockPos c = q.poll();
			for (Direction d : Direction.values()) {
				BlockPos n = c.relative(d);
				if (in.contains(n) || !lv.isLoaded(n) || Math.abs(n.getX() - from.getX()) > r || Math.abs(n.getZ() - from.getZ()) > r || Math.abs(n.getY() - from.getY()) > 5 || wall(lv, n, lv.getBlockState(n)) || roofed && !roof(lv, n)) continue;
				in.add(n); q.add(n);
			}
		}
		return in;
	}

	static Scan scan(ServerLevel lv, ItemFrame f, Room r) {
		Scan s = new Scan();
		BlockPos b = f.blockPosition();
		Set<BlockPos> in = flood(lv, b);
		boolean roofed = roof(lv, b);
		if (in == null && !roofed) in = flood(lv, b.relative(f.getDirection().getOpposite(), 2));            // (hung outside, by the door)
		s.closed = in != null; s.frame = b.asLong();
		// (3.7k, the owner: "Ava somehow got stuck outside of her room despite the frame being inside": with a gap anywhere, the room was a box round the frame, straight through its walls, and the ground outside counted
		//  as home. Now it's what can be reached from the frame without going through a wall, or out from under the roof)
		if (in == null) s.cells.addAll(reach(lv, b, roofed));
		if (in != null) s.cells.addAll(in);
		Set<BlockPos> seen = new HashSet<>(s.cells);
		for (BlockPos c : s.cells) for (Direction d : Direction.values()) seen.add(c.relative(d));
		Set<String> decor = new HashSet<>();
		for (BlockPos p : seen) {
			BlockState st = lv.getBlockState(p);
			if (st.isAir()) continue;
			String id = BuiltInRegistries.BLOCK.getKey(st.getBlock()).getPath();
			if (st.getLightEmission() >= 7) s.light = true;
			if (st.getBlock() instanceof BedBlock && st.getValue(BedBlock.PART) == BedPart.HEAD) { s.bed = true; s.beds.add(p); }
			comfort(s, id, st);
			RoomLife.scan(lv, s, p, st);
			if (st.getBlock() instanceof LecternBlock) s.lecterns.add(p);
			if (likes(r.key, st, id)) { s.many.merge(id, 1, Integer::sum); s.loved.putIfAbsent(id, nice(id)); if (s.liked.size() < 32) s.liked.add(p); }
			else if (st.is(BlockTags.FLOWERS)) decor.add(id);
			else for (String k : DECOR) if (id.contains(k)) { decor.add(id); break; }
			if (st.hasBlockEntity() && s.boxes.size() < 24) {
				var be = lv.getBlockEntity(p);
				if (RoomShoes.rack(lv, p, r)) continue;   // [feet]
				if (Arms.kept(p)) continue;
				if (be instanceof ShelfBlockEntity || be instanceof RandomizableContainerBlockEntity x && x.getLootTable() == null && x.getContainerSize() >= 27) s.boxes.add(p);
			}
		}
		for (BlockPos c : s.cells) if (lv.getBlockState(c).getCollisionShape(lv, c).isEmpty() && lv.getFluidState(c).isEmpty() && lv.getBlockState(c.above()).getCollisionShape(lv, c.above()).isEmpty()
			&& lv.getBlockState(c.below()).isFaceSturdy(lv, c.below(), Direction.UP)) s.stands.add(c);
		for (BlockPos c : s.stands) { int h = 1; while (h < 12 && s.cells.contains(c.above(h))) h++; s.tall = Math.max(s.tall, h); }
		AABB box = null;
		for (BlockPos c : s.cells) box = box == null ? new AABB(c) : box.minmax(new AABB(c));
		int hung = 0;
		Taste taste = LIKES.get(r.key);
		if (box != null) {
			for (Painting p : lv.getEntitiesOfClass(Painting.class, box.inflate(0.6))) {
				if (!s.cells.contains(p.blockPosition())) continue;                     // (the other side of the wall)
				if (hung < 3) hung++;
				s.comforts.add("picture");
				var v = p.getVariant();
				String id = v.unwrapKey().map(k -> k.identifier().getPath()).orElse("");
				Pic pic = new Pic(id, v.value().title().map(Component::getString).orElse("that picture"), p.position());
				s.pics.add(pic);
				if (taste != null && taste.loves.contains(id)) { s.love.add(pic); s.loved.putIfAbsent("painting:" + id, pic.name); }
				if (taste != null && taste.fears.contains(id)) s.fear.add(pic);
			}
			int frames = 0;
			for (ItemFrame i : lv.getEntitiesOfClass(ItemFrame.class, box.inflate(0.3))) {
				if (i == f || !s.cells.contains(i.blockPosition())) continue;
				s.frames++; s.comforts.add("frame");
				if (i.getItem().isEmpty()) { s.empty.add(i); continue; }
				s.hung.add(i);
				if (frames++ < 3) hung++;
				shown(s, i.getItem(), r);
			}
			for (ArmorStand a : lv.getEntitiesOfClass(ArmorStand.class, box, a -> !a.isMarker() && !a.isInvisible() && s.cells.contains(a.blockPosition()) && a.entityTags().stream().noneMatch(t -> t.startsWith("bm.")))) { s.racks.add(a); s.comforts.add("stand"); }
			s.seats = lv.getEntitiesOfClass(Cushion.class, box, c -> true).size();
		}
		for (BlockPos p : s.boxes) if (lv.getBlockEntity(p) instanceof ShelfBlockEntity x) for (ItemStack i : x.getItems()) if (!i.isEmpty()) shown(s, i, r);
		// (things that aren't blocks: Leo's armor stands, a painting for the Gem, Henry's cushion)
		List<String> fond = new ArrayList<>(); if (Tastes.of(r.key) != null) fond.addAll(Tastes.of(r.key).blocks()); if (taste != null) fond.addAll(taste.blocks);
		if (fond.contains("armor_stand") && !s.racks.isEmpty()) s.loved.put("armor_stand", "an armor stand");
		if (fond.contains("painting") && s.comforts.contains("picture")) s.loved.put("painting", "a painting");
		if (fond.contains("cushion") && s.seats > 0) s.loved.put("cushion", "a cushion");
		for (String d : decor) s.around.put(d, nice(d));
		s.around.putAll(s.loved);
		s.decor = decor.size() + hung;
		s.favs = s.loved.size();
		int fav = taste == null ? Math.min(24, Math.max(0, s.decor - 6) * 6) : Math.min(24, s.favs * 4);
		s.score = (s.closed ? 15 + Math.min(5, s.cells.size() / 12) : 0) + (s.bed ? 8 : 0) + (s.light ? 8 : 0) + (s.seats > 0 ? 4 : 0) + (s.boxes.isEmpty() ? 0 : 4) + Math.min(18, 3 * s.comforts.size()) + fav + Math.min(14, s.decor * 3 / 2)
			+ (s.gifts > 0 ? 4 : 0) - 6 * Math.min(2, s.fear.size());
		s.score = Math.clamp(s.score, 0, s.closed ? 100 : 45);
		return s;
	}

	/** the comforts nearly all of them like: what the page calls each */
	private static final Map<String, String> COMFORTS = new LinkedHashMap<>();
	static { for (String[] c : new String[][] { { "stand", "an armor stand" }, { "rug", "a rug" }, { "window", "a window" }, { "plant", "a plant" }, { "hearth", "a fireplace" }, { "music", "some music" }, { "books", "some books" }, { "picture", "a painting" }, { "frame", "an item frame" } }) COMFORTS.put(c[0], c[1]); }

	private static void comfort(Scan s, String id, BlockState st) {
		if (id.endsWith("carpet")) s.comforts.add("rug");
		else if (id.contains("glass")) s.comforts.add("window");
		else if (id.startsWith("potted") || st.is(BlockTags.FLOWERS) || id.contains("azalea") || id.endsWith("sapling")) s.comforts.add("plant");
		else if (id.contains("campfire") || id.endsWith("furnace") || id.equals("smoker")) s.comforts.add("hearth");
		else if (id.equals("jukebox") || id.equals("note_block") || id.equals("bell")) s.comforts.add("music");
		else if (id.contains("bookshelf") || id.equals("lectern")) s.comforts.add("books");
	}

	static boolean likes(String key, BlockState st, String id) {
		if (Tastes.likes(key, st)) return true;
		Taste t = LIKES.get(key);
		if (t != null) for (String b : t.blocks) if (("_" + id + "_").contains("_" + b + "_")) return true;
		return false;
	}

	/** something in a frame, or on a shelf: a thing it loves, or that you gave it (its own things on show aren't counted) */
	private static void shown(Scan s, ItemStack st, Room r) {
		String own = marked(st);
		if (own != null) { if (own.equals("gift")) s.gifts++; return; }
		String id = BuiltInRegistries.ITEM.getKey(st.getItem()).getPath();
		Taste t = LIKES.get(r.key);
		if (t != null && t.items.contains(id)) s.loved.putIfAbsent(id, nice(id));
		if (present(st, r) || s.loved.containsKey(id)) s.gifts++;
	}

	/** something it's fond of, or that you gave it, on show */
	private static boolean present(ItemStack st, Room r) {
		String id = BuiltInRegistries.ITEM.getKey(st.getItem()).toString();
		Bonds.Memo m = Bonds.peek(UUID.fromString(r.owner), r.key);
		return Tastes.gift(r.key, id) || m != null && (m.gifts.containsKey(id) || m.gifts.containsKey(id.substring(id.indexOf(':') + 1)));
	}

	// ------------------------------------------------------------------------------------------------ living in it
	private static void live(MinecraftServer s, ServerLevel lv, Live l, ServerPlayer near) {
		TamableAnimal f = l.host;
		ServerPlayer own = owner(s, l.r);
		if (own != null && (own.level() != lv || own.isSpectator() || own.distanceTo(f) > 48)) own = null;
		Life.S st = Life.state(f);
		if (st != null) {
			st.owner = own != null ? own : near;
			st.flags = (f.isInSittingPose() ? 1 : 0) | (f.isPassenger() ? 2 : 0) | (st.lying != 0 ? 4 | (st.lying == 1 ? 128 : 256) | (Life.now < st.already ? 512 : 0) : 0) | ((l.sat || st != null && st.sat.startsWith("sits/sat")) && l.perch != null && !Life.STILL_LEGS.contains(l.r.key) ? 1024 : 0) | (f.isNoAi() ? 32 : 0) | (Life.steady(st) || Care.on(st) ? 4 : 0);
			if (st.lookUntil < Life.now) st.lookId = -1;
		}
		if (Concert.has(l)) return;                                                                 // (6.6: up on a stage, or watching)
		// (on its way home: Trips)
		if (l.homing && (st == null || l.visiting != null || f.entityTags().contains(Trance.TAG))) { l.homing = false; Trips.forget(l); }
		if (l.homing) {
			if (st.lying != 0) Life.end(st);
			if (!l.task.isEmpty()) stop(l);
			if (!st.act.equals("room")) Life.begin(st, "room", 0);
			l.astray = 0;
			if (l.scan.stands.isEmpty() || Trips.on(lv, l, st, l.scan, true) != 0) { l.homing = false; Life.end(st); l.nextAct = Life.now + 60; }
			return;
		}
		// (3.7k: whatever it was at, ten seconds out of its room and it's home again)
		BlockPos on = f.blockPosition();
		Live host = l.visiting == null ? null : LIVE.get(l.visiting);                              // (the owner: "make sure visiting followers also don't teleport outside of the room they're visiting")
		Scan where = l.visiting == null ? l.scan : host != null && l.arrived ? host.scan : null;
		if (Outlook.out(l) || Outside.out(l) || Shade.away(l)) where = null;                                                           // (up on the roof)
		if (where == null || where.stands.isEmpty() || where.cells.contains(on) || where.cells.contains(on.above()) || l.visiting == null && Latch.in(l, on)) l.astray = 0;
		else if (host != null) { if (++l.astray >= 5) { Vec3 to = spot(host); f.teleportTo(to.x, to.y, to.z); if (l.anchor != null) l.anchor.setPos(to.x, to.y, to.z); l.astray = 0; if (st != null) { st.moveTo = null; st.moveToE = null; } } }
		else if (++l.astray >= 10) { bring(l); return; }
		boolean close = near.distanceTo(f) < 14, trance = f.entityTags().contains(Trance.TAG);
		boolean dread = dread(s, lv);
		if (dread && l.visiting != null) l.visitAt = -100000;                                      // (home, now)
		if (l.r.key.equals("shadow") && Shade.live(lv, l, dread)) return;                          // (7.4c: it's being somebody else's)
		if (!dread && st != null && !trance && !l.scan.jukes.isEmpty()) RoomLife.ears(lv, l, st, own != null ? own : near);
		if (!dread && RoomLife.party(l) != null) return;                                           // (a few of them together: RoomLife has them)
		if (l.visiting != null) { visit(lv, l, st, near, close); return; }
		if (trance) return;
		if (st != null && Life.isSinging(f)) return;
		Display.ItemDisplay cross = roomCross(lv, l);
		boolean villain = isVillainRoom(l);
		if (dread && st != null) {
			if (!villain && cross == null) { night(lv, l, st, own != null ? own : near); return; }
			dreadCalmOrVillain(lv, l, st, own != null ? own : near, villain, cross);
		} else if (villain && cross != null && st != null) {
			glareAtCross(lv, l, st, own != null ? own : near, cross, false);
		}
		if (st != null && Footwear.handing(l)) return;   // [feet]
		if (own != null && st != null && home(l, st, own)) return;
		if (own != null && st != null && RoomDays.enter(lv, l, st, own)) return;
		if (own != null) welcome(l, st, own);
		if (st != null && Life.free(st) && Bunks.tick(lv, l, st, own != null ? own : near, LIVE.values())) return;
		belongings(lv, l, st, near);
		if (st == null && Nests.curl(lv, l)) { Lodgers.bed(l, near); return; }
		if (st == null) { Lodgers.risen(l); if (!tether(l, null)) Lodgers.live(lv, l, near, own); return; }          // (7.3: they only wandered)
		if (st != null && Life.free(st) && awayGiftCheck(lv, l, st, near, close)) return;
		if (RoomLife.live(lv, l, st, near, close)) return;
		if (doing(lv, l, st, near, close)) return;
		if (Arms.live(lv, l, st, near)) return;
		if (RoomShoes.live(lv, l, st, near)) return;   // [feet]
		if (HomeWear.live(lv, l, st, near)) return;
		if (Life.free(st) && st.moveTo == null && writes(lv, l, st)) return;
		if (tether(l, st) || Life.now < l.nextAct || !Life.free(st) || st.moveTo != null) return;
		if (Town.ready(l)) return;
		choose(lv, l, st, near, close);
	}

	static int rnd(int n) { return ThreadLocalRandom.current().nextInt(n); }

	private static final Set<String> SCARED = Set.of("galax", "pearl", "fishy", "pistachio", "kettle", "ashur", "capshun", "glitch", "nia", "bender", "gem", "bones", "vexis", "gdoodle", "chef", "axel", "gameboy", "aristo", "patch");
	/** a Dread Night: it stays in. The nervous get into a corner; the rest stand where they can see the door. Come in, and they'll tell you to stay safe. */
	private static void night(ServerLevel lv, Live l, Life.S st, ServerPlayer p) {
		TamableAnimal f = l.host;
		boolean scared = SCARED.contains(l.r.key);
		if (st.lying != 0 || !l.task.isEmpty() && !l.task.equals("dread")) stop(l);
		if (l.task.isEmpty() && Life.free(st) && st.moveTo == null && !l.scan.stands.isEmpty() && Life.now >= l.nextAct) {
			BlockPos at = l.scan.stands.get(0); double best = -1e9;
			BlockPos door = new BlockPos(l.r.x, l.r.y, l.r.z);
			for (BlockPos b : l.scan.stands) {
				int walls = 0; for (Direction d : Direction.Plane.HORIZONTAL) if (!l.scan.cells.contains(b.relative(d))) walls++;
				double v = scared ? walls * 6 + Math.sqrt(b.distSqr(door)) : -Math.abs(Math.sqrt(b.distSqr(door)) - 2.5);
				if (v > best) { best = v; at = b; }
			}
			task(l, st, "dread", null, Vec3.atBottomCenterOf(at), 0);
		}
		if (Life.now % 80 < 20) {
			Life.face(f, st.r, scared ? "surprised" : "angry", 120);
			if (scared) Life.gesture(f, Life.chance(0.6) ? "flinch" : "lean", 40, -1);
		}
		boolean in = l.scan.cells.contains(p.blockPosition()) || l.scan.cells.contains(p.blockPosition().above());
		if (p.distanceTo(f) < 16) { st.lookId = p.getId(); st.lookUntil = Life.now + 40; f.getLookControl().setLookAt(p, 30, 30); }
		if (in && Life.now >= l.nextDread && Words.say(p, f, Dangers.word(l.r.key, "r.dread"), l.nextDread == 0 || Life.now - l.nextDread > 1200 ? Chatter.Kind.ANSWER : Chatter.Kind.REACT, "", "")) l.nextDread = Life.now + 700 + rnd(500);
	}

	private static final Set<String> SILENT_CROSS = Set.of("gem", "chaos", "wil", "stalker", "mireling", "spawner", "bones", "lantern", "shadow", "worldsend");

	/** Finds a placed Golden Cross (bm.gcd) inside or mounted on the walls of this follower's room. */
	private static Display.ItemDisplay roomCross(ServerLevel lv, Live l) {
		if (l.scan == null || l.scan.cells.isEmpty()) return null;
		BlockPos door = new BlockPos(l.r.x, l.r.y, l.r.z);
		Display.ItemDisplay best = null;
		double bestDist = Double.MAX_VALUE;
		for (Display.ItemDisplay d : lv.getEntitiesOfClass(Display.ItemDisplay.class, new AABB(door).inflate(14, 8, 14), e -> e.entityTags().contains("bm.gcd"))) {
			BlockPos bp = d.blockPosition();
			boolean inside = l.scan.cells.contains(bp) || l.scan.cells.contains(bp.above());
			if (!inside) {
				for (Direction dir : Direction.Plane.HORIZONTAL) {
					if (l.scan.cells.contains(bp.relative(dir))) { inside = true; break; }
				}
			}
			if (!inside) continue;
			double dist = l.host != null ? d.distanceToSqr(l.host) : d.distanceToSqr(door.getX(), door.getY(), door.getZ());
			if (dist < bestDist) { bestDist = dist; best = d; }
		}
		return best;
	}

	private static boolean isVillainRoom(Live l) {
		if (OwnShadow.KEY.equals(l.r.key)) {
			return !(l.host instanceof net.minecraft.world.entity.animal.wolf.Wolf w && OwnShadow.pure(w));
		}
		return Temper.villainCombat(l.r.key);
	}

	/** On a Dread Night: good/neutral followers with a Golden Cross stay calm & unafraid; villains enjoy Dread Nights (unless a Golden Cross angers them). */
	private static void dreadCalmOrVillain(ServerLevel lv, Live l, Life.S st, ServerPlayer p, boolean villain, Display.ItemDisplay cross) {
		TamableAnimal f = l.host;
		if (villain && cross != null) {
			glareAtCross(lv, l, st, p, cross, true);
			return;
		}
		boolean in = l.scan != null && (l.scan.cells.contains(p.blockPosition()) || l.scan.cells.contains(p.blockPosition().above()));
		boolean silent = st.r.animal() || SILENT_CROSS.contains(l.r.key);
		if (villain) {
			// Villainous followers actually like Dread Nights
			if (Life.now % 100 < 20 && st.lying == 0) {
				Life.face(f, st.r, "happy", 120);
				if (Life.free(st) && Life.chance(0.35)) Life.gesture(f, "laugh", 36, -1);
			}
			if (in && !silent && Life.now >= l.nextDread) {
				String[] lines = {
					"Now THIS is my kind of night.",
					"Do you feel that air? Dread Nights have the best atmosphere.",
					"Finally, a little darkness worth staying up for.",
					"Let the Dread howl. I'm enjoying every second of it."
				};
				if (Words.say(p, f, lines[rnd(lines.length)], Chatter.Kind.REACT, "happy", "")) {
					l.nextDread = Life.now + 900 + rnd(600);
				}
			}
		} else if (cross != null) {
			// Good/neutral follower protected by a Golden Cross — not scared at all!
			if (l.task.equals("dread")) stop(l);
			if (Life.now % 120 < 20 && st.lying == 0) {
				Life.face(f, st.r, "happy", 120);
				if (Life.free(st) && f.distanceTo(cross) < 12) {
					f.getLookControl().setLookAt(cross.getX(), cross.getY() + 0.5, cross.getZ(), 20, 20);
				}
			}
			if (in && !silent && Life.now >= l.nextDread) {
				String line;
				if ("leo".equals(l.r.key)) {
					line = rnd(2) == 0 ? "The cross holds. Rest easy." : "The light keeps this room.";
				} else {
					String[] lines = {
						"That golden cross in here makes all the difference tonight.",
						"With the cross watching over this room, the Dread doesn't bother me.",
						"I feel safe in here with the cross up. Stay careful out there."
					};
					line = lines[rnd(lines.length)];
				}
				if (Words.say(p, f, line, Chatter.Kind.REACT, "happy", "")) {
					l.nextDread = Life.now + 900 + rnd(600);
				}
			}
		}
	}

	/** Villainous followers look with anger at a Golden Cross in their room and what it represents. */
	private static void glareAtCross(ServerLevel lv, Live l, Life.S st, ServerPlayer p, Display.ItemDisplay cross, boolean dreadNight) {
		TamableAnimal f = l.host;
		if (st.lying != 0) return;
		int period = dreadNight ? 80 : 180;
		if (Life.now % period < 20) {
			Life.face(f, st.r, "angry", 140);
			f.getLookControl().setLookAt(cross.getX(), cross.getY() + 0.5, cross.getZ(), 35, 35);
			if (Life.free(st)) {
				Life.hold(st, Care.toward(f.position(), cross.position()), 70);
				if (Life.chance(dreadNight ? 0.65 : 0.4)) {
					Life.gesture(f, Life.chance(0.5) ? "shake" : "point", 26, -1);
				}
			}
			lv.sendParticles(net.minecraft.core.particles.ParticleTypes.ANGRY_VILLAGER, f.getX(), f.getY() + f.getBbHeight() + 0.2, f.getZ(), 2, 0.25, 0.15, 0.25, 0);
		}
		boolean in = l.scan != null && (l.scan.cells.contains(p.blockPosition()) || l.scan.cells.contains(p.blockPosition().above()));
		boolean silent = st.r.animal() || SILENT_CROSS.contains(l.r.key);
		if (in && !silent && Life.now >= l.nextDread) {
			String[] lines = dreadNight
				? new String[] {
					"Ruining a perfectly good Dread Night with that golden cross. I despise what it stands for.",
					"Get that gilded thing out of my sight. I know what that cross represents.",
					"A golden cross in my room, on a night like this? Take it down."
				}
				: new String[] {
					"A golden cross in my room? You know I despise what that represents.",
					"That symbol makes my skin crawl. Take it down.",
					"Don't leave that cross staring at me. I hate everything it stands for."
				};
			if (Words.say(p, f, lines[rnd(lines.length)], Chatter.Kind.REACT, "angry", "shake")) {
				l.nextDread = Life.now + 900 + rnd(600);
			}
		}
	}

	/** you've come in; you've done it up; what's wanting */
	/** (Touch) p's clicked on a sleeper: theirs to wake, if it's out with them, or if it's its own room they're in */
	static boolean wake(ServerPlayer p, TamableAnimal f) {
		Life.S st = Life.STATES.get(f);
		if (st == null || st.lying == 0 && !Dreams.walks(f) || f.getOwner() != p && !f.entityTags().contains(PET)) return false;
		if (st.lying == 0) Life.gesture(f, "stop", 0, -1);
		for (Live l : LIVE.values()) if (l.host == f) { stop(l); l.awake = Life.now + 2400; l.nextAct = Life.now + 200; }                 // (up for a couple of minutes, now)
		if (st.lying != 0) Life.end(st);
		st.noSleepUntil = Life.now + 2400;
		st.lookId = p.getId(); st.lookUntil = Life.now + 120;
		RoomDays.woken(p, f, st.r.key);
		return true;
	}

	/** is this the pack's sparkle on somebody at home in their room? (run as it, or as anyone right where it is) */
	public static boolean resting(net.minecraft.world.entity.Entity by, ServerLevel lv, Vec3 at) {
		if (by != null && by.entityTags().contains(PET)) return true;
		if (by instanceof ServerPlayer || LIVE.isEmpty()) return false;
		for (Live l : LIVE.values()) if (l.host != null && l.host.level() == lv && Math.abs(l.host.getX() - at.x) < 1.5 && Math.abs(l.host.getZ() - at.z) < 1.5 && Math.abs(l.host.getY() + 1.2 - at.y) < 2.6) return true;
		return false;
	}

	/** 3.7h, the owner: "Frame followers will welcome you back you come home. Followers living in a room should do the same if they don't already": you've been right away from here (100 blocks, another world, or out of the
	 *  game) for a minute or more, and now you're back: it comes to the door and calls out, wherever you've come in */
	private static boolean home(Live l, Life.S st, ServerPlayer p) {
		double d = p.distanceTo(l.host);
		if (d > 20 || l.r.outSince == 0 || l.r.backSince == 0) return false;
		if (Life.now - l.r.backSince > 2400) { l.r.outSince = l.r.backSince = 0; return false; }                      // (home a while: it's no news now)
		if (l.r.backSince - l.r.outSince < 1200) { l.r.outSince = l.r.backSince = 0; return false; }
		if (st.lying != 0 || !Words.say(p, l.host, Dangers.word(l.r.key, "hm.back"), Chatter.Kind.ANSWER, "happy", l.host.isInSittingPose() || l.r.key.equals("emma") ? "" : "wave")) return false;
		if (l.r.key.equals("emma")) Life.emmaGreet(l.host, p);
		l.r.outSince = l.r.backSince = 0; l.lastIn = Life.now;
		st.lookId = p.getId(); st.lookUntil = Life.now + 120;
		Life.particles(l.host, "minecraft:heart", 3);
		return true;
	}

	private static void welcome(Live l, Life.S st, ServerPlayer p) {
		TamableAnimal f = l.host;
		boolean in = l.scan.cells.contains(p.blockPosition()) || l.scan.cells.contains(p.blockPosition().above());
		if (!in) return;
		String key = l.r.key, name = info(key).name();
		boolean lines = st != null;
		int score = l.scan.score;
		if (l.seenScore != score) { l.seenScore = score; l.changed = Life.now; }
		boolean fresh = Life.now - l.lastIn > 500;
		boolean longTime = l.lastIn > 0 && Life.now - l.lastIn > 4800;
		l.lastIn = Life.now;
		if (st != null && st.lying != 0) return;                                                    // (let it sleep)
		if (longTime && key.equals("emma") && st != null && Life.free(st) && l.task.isEmpty()) Life.emmaGreet(f, p);
		if (lines && l.h.moved) {
			for (Pic x : l.scan.fear) if (!l.h.feared.contains(x.id)) {
				if (Words.say(p, f, with(Objects.requireNonNullElse(Dangers.word(key, "r.scare"), ""), "{painting}", x.name), Chatter.Kind.ANSWER, "surprised", "flinch")) { l.h.feared.add(x.id); dirty = true; }
				return;
			}
			for (var e : l.scan.loved.entrySet()) if (!l.h.kinds.contains(e.getKey())) {
				boolean pic = e.getKey().startsWith("painting:");
				if (!Words.say(p, f, with(Objects.requireNonNullElse(Dangers.word(key, pic ? "r.love" : "r.new"), ""), pic ? "{painting}" : "{thing}", e.getValue()), Chatter.Kind.ANSWER, "happy", "cheer")) return;
				l.h.kinds.addAll(l.scan.loved.keySet()); dirty = true;                             // (one thank-you for the lot)
				Hearts.feel(st, 5);
				if (score > l.h.best) { bond(l, st, p, Math.max(1, score / 2 - l.h.best / 2)); l.h.best = score; }
				return;
			}
			if (l.h.feared.retainAll(l.scan.fear.stream().map(Pic::id).toList())) dirty = true;      // (taken down: put up again, it'll say so again)
		}
		if (lines && l.h.moved && l.host.level() instanceof ServerLevel at && Size.tick(at, l, st, p)) return;
		if (score > l.h.best && (Life.now - l.changed >= 100 || l.h.best == 0)) {
			int was = l.h.best, n = Math.max(1, score / 2 - was / 2);
			String what = !l.h.moved ? "r.move" : score >= 95 && was < 95 ? "r.top" : "r.better";
			if (lines && !Words.say(p, f, Dangers.word(key, what), Chatter.Kind.ANSWER, "happy", "cheer")) return;       // (it'll say so when it can)
			l.h.best = score; l.h.moved = true; l.h.kinds.addAll(l.scan.loved.keySet()); dirty = true;
			bond(l, st, p, n);
			Life.particles(f, "minecraft:heart", 4);
			if (tier(score) > tier(was)) p.sendOverlayMessage(Component.literal(title(l.r) + ": ").withColor(info(key).color()).append(Component.literal(TIER[tier(score)] + "  " + score + "/100").withColor(0xFFE08A)));
			l.nextHint = Math.max(l.nextHint, Life.now + 400);
			return;
		}
		long day = Hearts.day(p);
		if (l.h.visitDay != day && called(l, day)) { l.h.visitDay = day; dirty = true; }
		if (l.h.visitDay != day) {
			if (lines && !Words.say(p, f, Dangers.word(key, "r.home"), Chatter.Kind.ANSWER, "happy", "wave")) return;
			l.h.visitDay = day; dirty = true;
			bond(l, st, p, 1 + 2 * tier(score));                                                  // (the better the room, the more it's worth to call in)
			if (st != null) Hearts.feel(st, 4 + 2 * tier(score));
			return;
		}
		if (!lines) return;
		if (l.h.treat != null) {
			if (Words.say(p, f, with(Objects.requireNonNullElse(Dangers.word(key, "r.treat"), ""), "{thing}", l.h.treat), Chatter.Kind.ANSWER, "happy", "nod")) { l.h.treat = null; dirty = true; }
			return;
		}
		if (fresh) { Words.say(p, f, Dangers.word(key, "r.home"), Chatter.Kind.REACT, "happy", "wave"); return; }
		// (the owner: "Ensure these followers still greet and chatter with the player when they're in their room")
		if (l.nextChat == 0) l.nextChat = Life.now + 300 + rnd(300);
		if (Life.now >= l.nextChat && Chatter.quiet(p)) {
			String chat = Life.chance(0.3) ? null : Dangers.word(key, "r.chat");
			st.lookId = p.getId(); st.lookUntil = Life.now + 100;
			if (chat == null ? Life.say(st, "idle", null, false) : Words.say(p, f, chat, Chatter.Kind.IDLE, "happy", "")) { l.nextChat = Life.now + 700 + rnd(900); return; }
			l.nextChat = Life.now + 100;
		}
		if (Life.now < l.nextHint || !Chatter.quiet(p)) return;
		List<String> want = new ArrayList<>();
		if (!l.scan.closed) want.add("r.open");
		if (!l.scan.bed) want.add("r.bed");
		if (!l.scan.light && !Bunks.dim(key)) want.add("r.light");
		if (l.scan.favs < 6 || l.scan.comforts.size() < 6) want.add("r.fav");
		if (l.scan.decor < 9) want.add("r.decor");
		if (l.scan.empty.isEmpty() && l.scan.frames < 4 && own(l, 's')) want.add("r.frame");
		if (!l.scan.fear.isEmpty()) want.add("r.scare");
		if (want.isEmpty()) { l.nextHint = Life.now + 6000; return; }
		String what = want.get(rnd(want.size())), line = Dangers.word(key, what);
		if (line != null && line.contains("{thing}")) { String t = missing(l); if (t == null) return; line = with(line, "{thing}", t); }
		if (what.equals("r.scare") && line != null) line = with(line, "{painting}", l.scan.fear.get(rnd(l.scan.fear.size())).name);
		if (Words.say(p, f, line, Chatter.Kind.REACT, "", "")) l.nextHint = Life.now + 2400 + rnd(1600);
	}

	static void bond(Live l, Life.S st, ServerPlayer p, int n) {
		if (st != null) { st.owner = p; Memory.gain(st, n); } else Bonds.gain(p.getUUID(), l.r.key, n);
		Speech.note(p, l.host, Component.literal((n > 0 ? "+" : "") + n + " bond").withColor(n > 0 ? 0xFF9AC8 : 0xC08080));
	}

	private static final Map<String, String> NICE = Map.ofEntries(Map.entry("bed", "a bed"), Map.entry("carpet", "a carpet"), Map.entry("wool", "some wool"), Map.entry("flower", "some flowers"),
		Map.entry("coral", "some coral"), Map.entry("leaves", "some leaves"), Map.entry("log", "a good log"), Map.entry("sapling", "a sapling"), Map.entry("berry", "a berry bush"), Map.entry("moss", "some moss"),
		Map.entry("azalea", "an azalea"), Map.entry("stained_glass", "some colored glass"), Map.entry("glazed_terracotta", "some glazed terracotta"), Map.entry("amethyst", "some amethyst"), Map.entry("shelf", "a shelf"),
		Map.entry("snow", "some snow"), Map.entry("ice", "a bit of ice"), Map.entry("blue_ice", "some blue ice"), Map.entry("packed_ice", "some packed ice"), Map.entry("hay_block", "a hay bale"), Map.entry("gold_block", "a block of gold"),
		Map.entry("emerald_block", "a block of emerald"), Map.entry("raw_gold", "a block of raw gold"), Map.entry("raw_iron_block", "a block of raw iron"), Map.entry("deepslate", "some deepslate"), Map.entry("obsidian", "some obsidian"),
		Map.entry("glowstone", "some glowstone"), Map.entry("tnt", "some TNT"), Map.entry("rail", "a bit of rail"), Map.entry("scaffolding", "some scaffolding"), Map.entry("kelp", "some kelp"), Map.entry("sea_pickle", "a sea pickle"),
		Map.entry("water_cauldron", "a cauldron of water"), Map.entry("lava_cauldron", "a cauldron of lava"), Map.entry("magma", "a magma block"), Map.entry("sculk", "a bit of sculk"), Map.entry("chiseled_quartz", "some carved quartz"),
		Map.entry("tripwire", "a tripwire hook"), Map.entry("potted", "a potted plant"), Map.entry("gold", "a block of gold"), Map.entry("netherite_boots", "some boots"), Map.entry("brown_carpet", "a brown carpet"), Map.entry("vine", "a few vines"), Map.entry("clock", "a clock"), Map.entry("cartography", "a cartography table"), Map.entry("repeater", "a repeater"), Map.entry("redstone", "some redstone"), Map.entry("flowering", "a flowering azalea"), Map.entry("chain", "a length of chain"),
		Map.entry("iron_chain", "a length of chain"), Map.entry("trapdoor", "a trapdoor"), Map.entry("enchanting_table", "an enchanting table"), Map.entry("anvil", "an anvil"), Map.entry("observer", "an observer"), Map.entry("shroomlight", "a shroomlight"));
	private static final Set<String> SKIP = Set.of("chiseled", "command", "fire", "lava", "shield", "string", "farmland");

	/** words you'd say "some" to, not "a" */
	private static final Set<String> SOME = Set.of("wool", "glass", "planks", "bricks", "stone", "ice", "moss", "leaves", "petals", "sand", "quartz", "copper", "prismarine", "kelp", "sponge", "vine", "mushroom", "roots", "coral", "obsidian", "blackstone",
		"netherrack", "bars", "gold", "iron", "dust", "bread", "string", "leather", "wheat", "potatoes", "dye", "cream", "tnt", "water", "beef", "hide", "powder", "berries", "deepslate", "amethyst", "seeds", "shears", "oak", "tuff", "mud", "terracotta", "concrete", "chain", "ladder");

	/** "purple_carpet" -> "a purple carpet" */
	static String nice(String id) {
		if (NICE.containsKey(id)) return NICE.get(id);
		String w = id.replace('_', ' '), last = id.substring(id.lastIndexOf('_') + 1);
		if (id.startsWith("music_disc")) return "a music disc";
		if (id.endsWith("glazed")) w += " terracotta";
		return (SOME.contains(last) || id.endsWith("glazed") ? "some " : "aeiou".indexOf(id.charAt(0)) >= 0 ? "an " : "a ") + w;
	}

	/** what it loves that isn't here: things of its own, then the comforts */
	private static List<String> wants(Live l) {
		List<String> out = new ArrayList<>(), all = new ArrayList<>();
		Tastes.Taste t = Tastes.of(l.r.key);
		Taste u = LIKES.get(l.r.key);
		if (t != null) all.addAll(t.blocks());
		if (u != null) all.addAll(u.blocks);
		for (String b : all) {
			boolean has = false;
			for (String k : l.scan.loved.keySet()) has |= ("_" + k + "_").contains("_" + b + "_") || b.equals("flower") && !k.contains("pot");
			if (!has && !SKIP.contains(b) && !out.contains(nice(b))) out.add(nice(b));
		}
		return out;
	}
	private static List<String> comfortsWanted(Live l) { List<String> o = new ArrayList<>(); for (var c : COMFORTS.entrySet()) if (!l.scan.comforts.contains(c.getKey()) && !c.getKey().equals("frame")) o.add(c.getValue()); return o; }
	private static String missing(Live l) {
		List<String> w = l.scan.favs < 6 ? wants(l) : new ArrayList<>(), c = comfortsWanted(l);
		if (!c.isEmpty() && (w.isEmpty() || Life.chance(0.4))) w = c;
		return w.isEmpty() ? null : w.get(rnd(w.size()));
	}
	/** it's still got something of its own to put out (w: to wear, s: to show) */
	private static boolean own(Live l, char kind) { return next(l, kind) >= 0; }
	private static int next(Live l, char kind) {
		List<Thing> a = THINGS.get(l.r.key);
		List<Integer> can = new ArrayList<>();
		if (a != null) for (int i = 0; i < a.size(); i++) if (a.get(i).kind == kind && !l.h.put.contains(String.valueOf(i)) && !l.h.taken.containsKey(String.valueOf(i))) can.add(i);
		return can.isEmpty() ? -1 : can.get(rnd(can.size()));
	}

	/** a name put into a line, with a capital where a sentence starts, and all in capitals for one who talks in them */
	private static final Pattern ARTICLE = Pattern.compile("^(a|an|some|the) "), NONE = Pattern.compile("(?i)\\b(a|an|the|that|this|your|my|its|no|one|good|proper|unusual|whole|little|big|nice|lovely|own|new|spare|single) $");
	/** one that's there already: "a lectern" -> "the lectern" (a painting's name stays as it is) */
	static String the(String t) { return t == null ? null : t.replaceFirst("^(a|an|some) ", "the "); }

	static String with(String line, String slot, String t) {
		if (line == null) return null;
		if ("{other}".equals(slot) && "The Gem of Creativity".equals(t)) t = "Gem";
		StringBuilder b = new StringBuilder(line);
		boolean loud = line.replace(slot, "").chars().noneMatch(Character::isLowerCase) && line.replace(slot, "").chars().filter(Character::isUpperCase).count() >= 14;
		for (int i; (i = b.indexOf(slot)) >= 0; ) {
			String before = b.substring(0, i).replaceAll("[\\s\"'(]+$", "");
			// ("that a lectern" -> "that lectern"; but "is that a lectern?")
			String t0 = t;
			if (ARTICLE.matcher(t).find() && NONE.matcher(b.substring(0, i)).find() && !b.substring(0, i).toLowerCase(Locale.ROOT).endsWith("is that ")) t = ARTICLE.matcher(t).replaceFirst("");
			boolean start = before.isEmpty() || ".!?:".indexOf(before.charAt(before.length() - 1)) >= 0;
			b.replace(i, i + slot.length(), loud ? t.toUpperCase(Locale.ROOT) : start ? Character.toUpperCase(t.charAt(0)) + t.substring(1) : t);
			t = t0;
		}
		return b.toString();
	}

	// ------------------------------------------------------------------------------------------------ its belongings
	private static String mark(Live l, int i) { return l.r.key + ":" + i + ":" + l.r.owner.substring(0, 8); }
	static String marked(ItemStack st) { if (st.isEmpty()) return null; CustomData c = st.get(DataComponents.CUSTOM_DATA); return c == null ? null : c.copyTag().getStringOr("bmb", null); }

	/** 3.6q, the owner: nothing they put out is worth stealing. It's a piece of paper that looks like the thing: not to be eaten, used or crafted with */
	private static ItemStack costume(Live l, Thing t) {
		ItemStack like = new ItemStack(t.item);
		var e = like.get(DataComponents.EQUIPPABLE);
		ItemStack it = new ItemStack(e == null ? Items.LEATHER_CHESTPLATE : switch (e.slot()) { case HEAD -> Items.LEATHER_HELMET; case LEGS -> Items.LEATHER_LEGGINGS; case FEET -> Items.LEATHER_BOOTS; default -> Items.LEATHER_CHESTPLATE; });
		if (e != null) { it.set(DataComponents.EQUIPPABLE, e); it.set(DataComponents.ITEM_MODEL, like.get(DataComponents.ITEM_MODEL)); }
		if (t.trim != null && l.host != null) {
			var reg = l.host.level().registryAccess();
			var m = reg.lookupOrThrow(net.minecraft.core.registries.Registries.TRIM_MATERIAL).get(Identifier.withDefaultNamespace(t.trim.split("/")[0]));
			var p = reg.lookupOrThrow(net.minecraft.core.registries.Registries.TRIM_PATTERN).get(Identifier.withDefaultNamespace(t.trim.split("/")[1]));
			if (m.isPresent() && p.isPresent()) it.set(DataComponents.TRIM, new net.minecraft.world.item.equipment.trim.ArmorTrim(m.get(), p.get()));
		}
		return it;
	}

	static ItemStack keepsake(net.minecraft.world.item.Item like) {
		ItemStack it = new ItemStack(Items.PAPER);
		Identifier look = new ItemStack(like).get(DataComponents.ITEM_MODEL);
		if (look != null) it.set(DataComponents.ITEM_MODEL, look);
		it.set(DataComponents.MAX_STACK_SIZE, 1);
		Boolean glint = new ItemStack(like).get(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
		if (glint != null) it.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, glint);
		return it;
	}
	/** (one from before that was the real thing) */
	private static ItemStack safe(Live l, ItemStack st) {
		String m = marked(st);
		if (m == null || st.is(Items.PAPER) || !m.startsWith(l.r.key + ":")) return null;
		int i = Integer.parseInt(m.split(":")[1]);
		return i < THINGS.get(l.r.key).size() && THINGS.get(l.r.key).get(i).kind != 'w' && mark(l, i).equals(m) ? thing(l, i) : null;
	}

	private static ItemStack thing(Live l, int i) {
		Thing t = THINGS.get(l.r.key).get(i);
		ItemStack it = t.kind == 'w' ? costume(l, t) : keepsake(t.item);
		if (t.dye >= 0) it.set(DataComponents.DYED_COLOR, new net.minecraft.world.item.component.DyedItemColor(t.dye));
		CompoundTag c = new CompoundTag(); c.putString("bmb", mark(l, i));
		CustomData.set(DataComponents.CUSTOM_DATA, it, c);
		Crew.Info in = info(l.r.key);
		it.set(DataComponents.CUSTOM_NAME, Component.literal(t.name).withStyle(s -> s.withColor(in.color()).withItalic(false)));
		it.set(DataComponents.LORE, new ItemLore(List.of(Component.literal(t.note).withStyle(s -> s.withColor(0xAAAAAA).withItalic(true)), Component.literal("Belongs to " + in.name() + (t.kind == 'w' ? ". Only leather, whatever it looks like." : "")).withStyle(s -> s.withColor(0x707070).withItalic(false)))));
		return it;
	}

	private static void belongings(ServerLevel lv, Live l, Life.S st, ServerPlayer near) {
		List<Thing> all = THINGS.get(l.r.key);
		if (all == null || Life.now % 40 >= 20) return;
		for (ServerPlayer p : lv.players()) if (p.containerMenu != p.inventoryMenu && p.distanceTo(l.host) < 40) return;         // (somebody's looking through them: wait and see)
		Map<String, Integer> have = new HashMap<>();
		for (BlockPos b : l.scan.boxes) if (lv.getBlockEntity(b) instanceof Container c) for (int k = 0; k < c.getContainerSize(); k++) { String m = marked(c.getItem(k)); if (m != null) { have.merge(m, 1, Integer::sum); ItemStack p = safe(l, c.getItem(k)); if (p != null) { c.setItem(k, p); c.setChanged(); } } }
		for (ItemFrame x : l.scan.hung) if (x.isAlive()) { String m = marked(x.getItem()); if (m != null) have.merge(m, 1, Integer::sum); }
		for (ItemFrame x : l.scan.empty) if (x.isAlive()) { String m = marked(x.getItem()); if (m != null) have.merge(m, 1, Integer::sum); }
		for (ArmorStand x : l.scan.racks) if (x.isAlive()) for (EquipmentSlot e : EquipmentSlot.values()) { String m = marked(x.getItemBySlot(e)); if (m != null) have.merge(m, 1, Integer::sum); }
		long day = lv.getServer().overworld().getDefaultClockTime() / 24000L;
		for (int i = 0; i < all.size(); i++) {
			String m = mark(l, i), n = String.valueOf(i);
			boolean here = have.containsKey(m);
			if (here && l.h.taken.containsKey(n)) {                                                      // (you put it back)
				if (st != null && st.lying == 0 && near.distanceTo(l.host) < 16 && !Words.say(near, l.host, Dangers.word(l.r.key, "r.back"), Chatter.Kind.ANSWER, "happy", "nod")) return;
				long was = l.h.taken.remove(n);
				l.h.put.add(n); dirty = true;
				if (was >= 0 && near.getUUID().toString().equals(l.r.owner)) { bond(l, st, near, 2); if (st != null) Hearts.feel(st, 12); }
				return;
			}
			if (here) { l.gone.remove(n); if (l.h.put.add(n)) dirty = true; continue; }
			if (!l.h.put.contains(n)) continue;
			ServerPlayer thief = null;
			for (ServerPlayer p : lv.players()) if (p.distanceTo(l.host) < 32) for (int k = 0; k < p.getInventory().getContainerSize() && thief == null; k++) if (m.equals(marked(p.getInventory().getItem(k)))) thief = p;
			if (thief == null && l.gone.merge(n, 1, Integer::sum) < 4) continue;                        // (it may be on the floor still, on its way to somebody's pocket)
			l.gone.remove(n);
			if (thief != null && st != null && !st.f.entityTags().contains(Trance.TAG)) {
				if (st.lying != 0) { Life.end(st); stop(l); }                                       // (it felt that, even asleep)
				l.host.getLookControl().setLookAt(thief, 40, 40);
				st.lookId = thief.getId(); st.lookUntil = Life.now + 120;
				if (!Words.say(thief, l.host, with(Dangers.word(l.r.key, "r.steal"), "{item}", all.get(i).name), Chatter.Kind.ANSWER, "sad", "shake")) return;
			}
			boolean you = thief != null && thief.getUUID().toString().equals(l.r.owner);
			l.h.put.remove(n); l.h.taken.put(n, you ? day : -day - 1); dirty = true;
			if (you) { bond(l, st, thief, -2); if (st != null) Hearts.feel(st, -12); }
			return;
		}
		treat(lv, l, near);
		if (l.h.taken.entrySet().removeIf(e -> day - (e.getValue() >= 0 ? e.getValue() : -e.getValue() - 1) >= 7)) dirty = true;      // (a week on, it finds another)
		if (l.scan.boxes.isEmpty() || Life.now < l.nextStock || !l.task.isEmpty() || !Habits.may(l, "stock")) return;
		if (l.h.put.stream().filter(n -> all.size() > Integer.parseInt(n) && all.get(Integer.parseInt(n)).kind == 'b').count() >= Math.min(9, 2 + l.scan.score / 12)) {      // (it's got all it wants. Unless it fancies a change)
			if (!Habits.may(l, "toss") || !Life.chance(0.3)) { l.nextStock = Life.now + 5000 + rnd(5000); return; }
			l.toss = true;
		}
		l.nextStock = Life.now + 260 + rnd(300);
		BlockPos b = RoomLife.box(lv, l);
		if (b == null) return;
		if (st != null && Life.free(st) && near.distanceTo(l.host) < 24) { Vec3 to = Haunts.beside(lv, b, l.host.position()); if (to != null) { task(l, st, "stock", b, to, 160); return; } }
		if (st == null || st.lying == 0) stock(lv, l, b);
	}

	/** What each of them would part with. The owner: "Followers can trash their own items to make space for new ones if they'd like." The rest are keepsakes: nobody throws out the candle for the window */
	private static final Map<String, Set<String>> JUNK = Map.ofEntries(
		Map.entry("emma", Set.of("Emergency Cookie", "Berries for a Horse", "Bookmark No. 1")),
		Map.entry("celi", Set.of("Something Sharp", "List of People I'd Fight")),
		Map.entry("leo", Set.of("Emma's Lunch", "Mending Thread", "Spare Buckle")),
		Map.entry("cecil", Set.of("Sandwich (Old)", "Potion?", "IOU")),
		Map.entry("kw", Set.of("A Little Dark")),
		Map.entry("demo", Set.of("Half a Loaf", "Pencil", "Work Gloves")),
		Map.entry("apo", Set.of("A Horrid Cold Thing", "Scale Polish (Evening)", "Gold Paint")),
		Map.entry("pearl", Set.of("Receipt", "Lunch Meeting", "Snake Oil")),
		Map.entry("tul", Set.of("Supper", "Empty Bottle", "...Don't Ask")),
		Map.entry("omega", Set.of("Quill")),
		Map.entry("fishy", Set.of("Salad", "Spare Water")),
		Map.entry("dennis", Set.of("Butty", "Sneezing Powder", "Bag of Bolts")),
		Map.entry("pistachio", Set.of("Polish", "Night Candle", "Apron Strings")),
		Map.entry("ashur", Set.of("Volcano Bits", "Drawing Thing")),
		Map.entry("chef", Set.of("Understudy", "Tasting Bowl")),
		Map.entry("neighbor", Set.of("Low E", "Drumstick")),
		Map.entry("ava", Set.of("End of the Loaf", "From the Path")),
		Map.entry("pearlq", Set.of("Laws I'd Rather Not", "Eyepatch")),
		Map.entry("bloo", Set.of("Winter Berries", "Good Moss")),
		Map.entry("bender", Set.of("Tuesday's Bone", "Another Boot")),
		Map.entry("bones", Set.of("Half a Fish", "A Tooth")),
		Map.entry("capshun", Set.of("Spare Commas", "Blurb")),
		Map.entry("kettle", Set.of("Treasure!!!", "Spare Me")),
		Map.entry("henry", Set.of("The One That Got Away", "Evidence")),
		Map.entry("nia", Set.of("Fluff", "Fish for Later")),
		Map.entry("lightbringer", Set.of("A Bit of June")),
		Map.entry("sovereign", Set.of("SMALL LIGHT")),
		Map.entry("glitch", Set.of("\"SP4R3 P1X3LS\"")),
		Map.entry("gdoodle", Set.of("Tribute", "Lesser Feather")),
		Map.entry("gem", Set.of(". . .")),
		Map.entry("keeper", Set.of("The Red That Runs")),
		Map.entry("vexis", Set.of("Cookie, Second Kind")), Map.entry("emerson", Set.of("Bent Quill")), Map.entry("axel", Set.of("Emergency Snack", "From a Really Good Goose")), Map.entry("gameboy", Set.of("Battery Crumbs", "A Spare A")), Map.entry("aristo", Set.of("A Button", "The Last of the '09")), Map.entry("axiom", Set.of("Oil, Emergency", "Off-cut")), Map.entry("fract", Set.of("Sweepings", "A Friend's Tooth")), Map.entry("galax", Set.of("Goo", "Comet")), Map.entry("patch", Set.of("Not Broken Yet", "A Good Corner")), Map.entry("vivi", Set.of("Spare Heart Part", "Perfume")), Map.entry("allie", Set.of("Mystery Goo", "Aerodynamics")), Map.entry("zib", Set.of("Do Not Touch")), Map.entry("steve", Set.of("Still No Flint", "Extra Stick")));
	/** one of its own out of that chest (its mark's on it: never anything of yours, nor what it's left there for you): which slot it was in, or -1. It finds itself another in a week */
	private static int throwOut(ServerLevel lv, Live l, BlockPos b, Container c) {
		List<Thing> all = THINGS.get(l.r.key); Set<String> junk = JUNK.getOrDefault(l.r.key, Set.of());
		List<int[]> can = new ArrayList<>();
		// (only what carries its own mark, on the paper it was made of: never a thing you put in there, nor its present to you)
		for (int k = 0; k < c.getContainerSize(); k++) { String m = c.getItem(k).is(Items.PAPER) ? marked(c.getItem(k)) : null; if (m != null) for (int i = 0; i < all.size(); i++) if (all.get(i).kind == 'b' && junk.contains(all.get(i).name) && m.equals(mark(l, i))) can.add(new int[] { k, i }); }
		if (can.isEmpty()) return -1;
		int[] it = can.get(rnd(can.size())); String n = String.valueOf(it[1]);
		c.setItem(it[0], ItemStack.EMPTY);
		l.h.put.remove(n); l.gone.remove(n); l.h.taken.put(n, -(lv.getServer().overworld().getDefaultClockTime() / 24000L) - 1); dirty = true;
		Habits.did(l, "toss");
		var f = l.host;
		if (f != null && Life.STATES.get(f) instanceof Life.S st) {
			// (the owner: "if followers trash an item from their chest, it should instantly vanish instead of sitting on the floor")
			Life.gesture(f, "lunge", 14, -1); Life.at(f, String.format(Locale.ROOT, "particle minecraft:poof %.2f %.2f %.2f 0.15 0.1 0.15 0.01 6", b.getX() + 0.5, b.getY() + 1.0, b.getZ() + 0.5)); Life.at(f, "playsound minecraft:block.composter.fill_success neutral @a[distance=..10] ~ ~ ~ 0.6 0.9");
			if (lv.getNearestPlayer(f, 14) instanceof ServerPlayer p && !p.isSpectator()) { String w = Dangers.word(l.r.key, "bl.toss"); if (w != null) RoomDays.owe(p, f, l.r.key, null, "", with(w, "{item}", all.get(it[1]).name)); }
		}
		return it[0];
	}
	/** (/bmcompanion town trash) */
	static boolean trash(ServerLevel lv, Live l) {
		if (l.host == null || l.scan == null || l.scan.boxes.isEmpty() || !l.task.isEmpty() || !(Life.STATES.get(l.host) instanceof Life.S st) || !Life.free(st)) return false;
		for (BlockPos b : l.scan.boxes) if (lv.getBlockEntity(b) instanceof Container c) for (int k = 0; k < c.getContainerSize(); k++) if (marked(c.getItem(k)) instanceof String m && m.startsWith(l.r.key + ":")) for (int i = 0; i < THINGS.get(l.r.key).size(); i++)
			if (m.equals(mark(l, i)) && JUNK.getOrDefault(l.r.key, Set.of()).contains(THINGS.get(l.r.key).get(i).name)) { Vec3 to = Haunts.beside(lv, b, l.host.position()); if (to == null) continue; l.toss = true; task(l, st, "stock", b, to, 160); return true; }
		return false;
	}
	private static int free(Container c) { int n = 0; for (int k = 0; k < c.getContainerSize(); k++) if (c.getItem(k).isEmpty()) n++; return n; }
	private static void stock(ServerLevel lv, Live l, BlockPos b) {
		if (l.visiting != null || b == null || RoomShoes.isRack(lv, b)) return;   // [feet] (4.1d: visitors never write to another follower's storage)
		for (Live o : LIVE.values()) if (o != l && o.h != null && o.h.box == b.asLong()) return;
		if (!(lv.getBlockEntity(b) instanceof Container c) || c instanceof RandomizableContainerBlockEntity x && x.getLootTable() != null) return;
		List<Integer> left = new ArrayList<>(), slots = new ArrayList<>();
		for (int i = 0; i < THINGS.get(l.r.key).size(); i++) if (THINGS.get(l.r.key).get(i).kind == 'b' && !l.h.put.contains(String.valueOf(i)) && !l.h.taken.containsKey(String.valueOf(i))) left.add(i);
		for (int k = 0; k < c.getContainerSize(); k++) if (c.getItem(k).isEmpty()) slots.add(k);
		boolean full = slots.size() <= 1 + RoomLife.owed(b), change = l.toss || full && Habits.may(l, "toss") && Life.chance(0.6);
		l.toss = false;
		if (!left.isEmpty() && change && slots.size() >= 1 + RoomLife.owed(b)) { int k = throwOut(lv, l, b, c); if (k >= 0) { slots.add(k); full = false; } else return; }
		if (left.isEmpty() || full) return;                              // (there is always a place left, and one for every record that is out: they go back in the chest)
		int i = left.get(rnd(left.size()));
		c.setItem(slots.get(rnd(slots.size())), thing(l, i));
		c.setChanged();
		if (c instanceof ShelfBlockEntity) lv.sendBlockUpdated(b, lv.getBlockState(b), lv.getBlockState(b), 3);
		l.h.put.add(String.valueOf(i)); dirty = true;
	}

	/** (the owner: "No harm in letting the followers store some items that are useful to the player (such as the occasional BM token or ingot)") A present in the
	 *  chest, real and yours to take: every other day (each day, from a splendid room), if you've called in since the last. */
	private static void treat(ServerLevel lv, Live l, ServerPlayer near) {
		if (l.visiting != null) return;   // (4.1d: visitors never leave items in another follower's storage containers)
		String[][] t = TREATS.get(l.r.key);
		long day = lv.getServer().overworld().getDefaultClockTime() / 24000L;
		if (t == null || giftless(l.r) || l.scan.score < 40 || !l.h.moved || l.h.visitDay < 0 || l.h.treatDay >= 0 && (day < l.h.treatDay + (l.scan.score >= 80 ? 1 : 2) || l.h.visitDay <= l.h.treatDay)) return;
		List<BlockPos> boxes = l.scan.boxes.stream().filter(b -> lv.getBlockEntity(b) instanceof RandomizableContainerBlockEntity).toList();
		if (boxes.isEmpty()) return;
		// (the owner: "only let 1 gift to the player max sit in their storage at a time, to stop clutter")
		if (l.h.giftSlot >= 0 && lv.getBlockEntity(BlockPos.of(l.h.giftBox)) instanceof Container g && l.h.giftSlot < g.getContainerSize() && BuiltInRegistries.ITEM.getKey(g.getItem(l.h.giftSlot).getItem()).toString().equals(l.h.giftId)) return;
		String[] of = t[l.scan.score >= 60 && Life.chance(0.45) ? 1 : 0], w = of[rnd(of.length)].split("\\*");
		int n = 1 + rnd(Integer.parseInt(w[1]));
		BlockPos b = RoomLife.chest(lv, l);
		if (b == null) b = boxes.get(rnd(boxes.size()));
		if (!(lv.getBlockEntity(b) instanceof Container c)) return;
		int slot = -1;
		for (int k = 0; k < c.getContainerSize() && slot < 0; k++) if (c.getItem(k).isEmpty()) slot = k;
		if (slot < 0 || free(c) <= 1 + RoomLife.owed(b)) return;
		List<ItemStack> had = new ArrayList<>(); for (int k = 0; k < c.getContainerSize(); k++) had.add(c.getItem(k).copy());
		if (w[0].startsWith("bm:")) for (int k = 0; k < n; k++) Life.at(l.host, "loot insert " + b.getX() + " " + b.getY() + " " + b.getZ() + " loot bm:items/" + w[0].substring(3));
		else BuiltInRegistries.ITEM.getOptional(Identifier.withDefaultNamespace(w[0])).ifPresent(i -> { for (int k = 0; k < c.getContainerSize(); k++) if (c.getItem(k).isEmpty()) { c.setItem(k, new ItemStack(i, n)); break; } });
		c.setChanged();
		l.h.giftSlot = -1;
		for (int k = 0; k < c.getContainerSize() && l.h.giftSlot < 0; k++) if (!ItemStack.matches(had.get(k), c.getItem(k))) { l.h.giftSlot = k; l.h.giftBox = b.asLong(); l.h.giftId = BuiltInRegistries.ITEM.getKey(c.getItem(k).getItem()).toString(); }
		l.h.treatDay = day; dirty = true;
		l.h.treat = w[0].equals("bm:token") ? n == 1 ? "a Black Market token" : "some Black Market tokens" : n == 1 ? nice(w[0]) : plural(w[0]);
	}
	private static final Set<String> MASS = Set.of("coal", "charcoal", "cod", "salmon", "redstone", "gunpowder", "chicken", "meal", "lazuli", "glowstone", "cobblestone", "crystals", "flesh");
	/** (Holidays) a present for you: what, and at most how many */
	static String[] treat(String key) { String[][] t = TREATS.get(key); if (t == null) return null; String[] of = t[Life.chance(0.5) ? 1 : 0]; return of[rnd(of.length)].split("\\*"); }
	/** (Holidays) something it'd like to be given */
	static String wish(String key) { Taste t = LIKES.get(key); return t == null || t.items.isEmpty() ? null : List.copyOf(t.items).get(rnd(t.items.size())); }

	private static String plural(String id) {
		String w = id.replace('_', ' '), last = id.substring(id.lastIndexOf('_') + 1);
		return "some " + (SOME.contains(last) || MASS.contains(last) ? w : last.equals("berry") ? w.substring(0, w.length() - 1) + "ies" : last.endsWith("ch") || last.endsWith("s") || last.endsWith("potato") ? w + "es" : w + "s");
	}

	// ------------------------------------------------------------------------------------------------ what's new, and what it writes and says about it
	/** what's worth a word: what it loves, and the comforts */
	private static Map<String, String> notable(Live l) {
		Map<String, String> m = new LinkedHashMap<>(l.scan.loved);
		for (String c : l.scan.comforts) if (!c.equals("frame") && !c.equals("picture") && !c.equals("books")) m.put("c:" + c, COMFORTS.get(c));
		if (l.scan.bed) m.put("c:bed", "a bed");
		m.keySet().removeIf(k -> k.startsWith("painting:"));
		return m;
	}
	private static void news(Live l) {
		if (!l.h.moved) return;
		for (var e : notable(l).entrySet()) if (l.h.talked.add(e.getKey())) { dirty = true; if (!l.h.news.contains(e.getValue())) l.h.news.add(e.getValue()); }
		while (l.h.news.size() > 6) l.h.news.remove(rnd(l.h.news.size()));
		List<String> w = l.scan.favs < 6 ? wants(l) : new ArrayList<>();
		w.addAll(comfortsWanted(l));
		Collections.shuffle(w);
		if (l.h.seen != null) { if (notable(l).containsValue(l.h.seen)) l.h.seen = null; else { w.remove(l.h.seen); w.add(0, l.h.seen); } }       // (what it saw at a neighbor's comes first)
		l.h.wants = new ArrayList<>(w.subList(0, Math.min(6, w.size())));
	}

	/** its own book on a lectern with none (never in place of yours): a new one each day, or when there's something to say thank you for */
	private static boolean writes(ServerLevel lv, Live l, Life.S st) {
		if (l.scan.lecterns.isEmpty() || !l.h.moved || !Dangers.has(l.r.key, "n.open") || Life.now % 100 >= 20) return false;
		long day = lv.getServer().overworld().getDefaultClockTime() / 12000L;
		boolean fresh = !l.h.noted.containsAll(notable(l).keySet());
		for (BlockPos b : l.scan.lecterns) {
			if (!(lv.getBlockEntity(b) instanceof LecternBlockEntity e)) continue;
			ItemStack on = e.getBook();
			boolean ours = mine(l, on);
			if (!on.isEmpty() && !ours || ours && day == l.h.noteDay && !fresh || on.isEmpty() && lv.getBlockState(b).getValue(LecternBlock.HAS_BOOK)) continue;
			Vec3 to = Haunts.beside(lv, b, l.host.position());
			task(l, st, "write", b, to == null ? spot(l) : to, 160);
			return true;
		}
		return false;
	}
	static boolean mine(Live l, ItemStack on) { String m = marked(on); return m != null && m.startsWith(l.r.key + ":note:"); }

	private static void write(ServerLevel lv, Live l, ServerPlayer near) {
		if (!(lv.getBlockEntity(l.at) instanceof LecternBlockEntity e) || !e.getBook().isEmpty() && !mine(l, e.getBook())) return;
		Crew.Info in = info(l.r.key);
		String k = l.r.key, you = l.r.ownerName;
		ServerPlayer mine = owner(lv.getServer(), l.r);
		int who = mine == null ? 0 : Life.player(mine).pron;                                     // (3.7i: he, she or they)
		List<String> fresh = new ArrayList<>();
		for (var x : notable(l).entrySet()) if (l.h.noted.add(x.getKey())) fresh.add(x.getValue());
		Collections.shuffle(fresh);
		if (l.h.book == null) l.h.book = new ArrayList<>();
		Diary.write(l, fresh, you, who);
		l.h.noteDay = lv.getServer().overworld().getDefaultClockTime() / 12000L;
		put(lv, l, l.at, who);
	}
	/** its book, as it is now, on that lectern */
	static void put(ServerLevel lv, Live l, BlockPos at, int who) {
		if (!(lv.getBlockEntity(at) instanceof LecternBlockEntity e)) return;
		Crew.Info in = info(l.r.key);
		String k = l.r.key;
		List<Component> pages = Diary.bind(l, who);
		ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
		book.set(DataComponents.WRITTEN_BOOK_CONTENT, new net.minecraft.world.item.component.WrittenBookContent(net.minecraft.server.network.Filterable.passThrough("Notes from " + in.name()), in.name(), 0,
			pages.stream().map(net.minecraft.server.network.Filterable::passThrough).toList(), true));
		CompoundTag c = new CompoundTag(); c.putString("bmb", k + ":note:" + l.r.owner.substring(0, 8));
		CustomData.set(DataComponents.CUSTOM_DATA, book, c);
		e.setBook(book);
		BlockState b = lv.getBlockState(at);
		if (!b.getValue(LecternBlock.HAS_BOOK)) LecternBlock.resetBookState(l.host, lv, at, b, true);
		e.setChanged();
		dirty = true;
		if (l.host != null) Life.at(l.host, "playsound minecraft:item.book.put neutral @a[distance=..12] ~ ~ ~ 0.8 1");
	}

	private static final Map<UUID, Integer> TALK = new HashMap<>();
	private static final Map<String, Integer> BY = new HashMap<>();
	/** (Life, once a second) out with you, one of them on its room: thank you for something, something it would like, or only that it's thinking of it */
	static void abroad(ServerPlayer p, List<Life.S> crew, boolean fight) {
		if (!fight && !crew.isEmpty() && Life.now % 40 < 20 && !Chatter.hushed(p)) for (var e : data.rooms.entrySet()) {              // (you've brought it by its own room)
			Room r = e.getValue();
			if (!r.owner.equals(p.getUUID().toString()) || p.distanceToSqr(r.x + 0.5, r.y, r.z + 0.5) > 11 * 11 || !r.dim.equals(p.level().dimension().identifier().toString()) || !home(r).moved) continue;
			if (Life.now - BY.getOrDefault(e.getKey(), -100000) < 7200) continue;
			for (Life.S st : crew) if (st.r.key.equals(r.key) && st.lying == 0 && st.scene == null && st.f.distanceTo(p) < 14) {
				st.f.getLookControl().setLookAt(r.x + 0.5, r.y, r.z + 0.5);
				if (Words.say(p, st.f, Dangers.word(r.key, "o.here"), Chatter.Kind.REACT, "happy", "cheer")) { BY.put(e.getKey(), Life.now); TALK.put(p.getUUID(), Life.now + 260 + rnd(200)); }      // (and more to say about it, in a moment)
				return;
			}
		}
		int at = TALK.computeIfAbsent(p.getUUID(), u -> Life.now + 1200 + rnd(1800));
		if (fight || Life.now < at || crew.isEmpty() || !Chatter.quiet(p)) return;
		List<Life.S> can = new ArrayList<>();
		Map<Life.S, Home> of = new HashMap<>();
		String me = p.getUUID().toString();
		for (Life.S st : crew) {
			if (st.lying != 0 || st.scene != null || st.f.distanceTo(p) > 16) continue;
			for (Room r : data.rooms.values()) if (r.key.equals(st.r.key) && r.owner.equals(me)) { Home h = home(r); if (h.moved) { can.add(st); of.put(st, h); } }
		}
		if (can.isEmpty()) { TALK.put(p.getUUID(), Life.now + 600); return; }
		Life.S st = null;
		for (Life.S x : can) if (!of.get(x).news.isEmpty() && (st == null || Life.chance(0.5))) st = x;      // (somebody with a thank-you still to say)
		if (st == null) st = Life.pick(can);
		Home h = of.get(st);
		double q = ThreadLocalRandom.current().nextDouble();
		String line;
		int said = -1;
		if (!h.news.isEmpty() && q < 0.75) { said = rnd(h.news.size()); line = with(Objects.requireNonNullElse(Dangers.word(st.r.key, "o.thanks"), ""), "{thing}", the(h.news.get(said))); }
		// (4.4, the owner: "Don't let followers ask the player for room items while they're in the field": what it would like in its room, it says there)
		else line = Dangers.word(st.r.key, "o.room");
		st.lookId = p.getId(); st.lookUntil = Life.now + 100;
		if (!Words.say(p, st.f, line, Chatter.Kind.IDLE, "happy", "")) return;
		if (said >= 0) { h.news.remove(said); dirty = true; }
		TALK.put(p.getUUID(), Life.now + 4800 + rnd(4800));                                          // (every four to eight minutes, between all of them)
	}

	/** what you've given it goes up where it can be seen: in a frame with nothing in it, or on a shelf */
	private static boolean show(ServerLevel lv, Live l) {
		Bonds.Memo m = Bonds.peek(UUID.fromString(l.r.owner), l.r.key);
		if (m != null) for (String g : m.gifts.keySet()) {
			Identifier id = Identifier.tryParse(g);
			if (id == null || !id.getNamespace().equals("minecraft") || l.h.shown.contains(g)) continue;
			var item = BuiltInRegistries.ITEM.getOptional(id);
			if (item.isEmpty() || item.get() == Items.AIR) continue;
			if (new ItemStack(item.get()).has(DataComponents.FOOD)) continue;
			ItemStack it = keepsake(item.get());
			it.set(DataComponents.ITEM_NAME, new ItemStack(item.get()).getHoverName());
			CompoundTag tag = new CompoundTag(); tag.putString("bmb", "gift");
			CustomData.set(DataComponents.CUSTOM_DATA, it, tag);
			it.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("A present from " + l.r.ownerName + ". " + info(l.r.key).name() + " kept it.").withStyle(s -> s.withColor(0xFF9AC8).withItalic(true)))));
			for (ItemFrame f : l.scan.empty) if (f.isAlive() && f.getItem().isEmpty()) { f.setItem(it); return shown(l, g); }
			for (BlockPos b : l.scan.boxes) if (lv.getBlockEntity(b) instanceof ShelfBlockEntity x && !RoomShoes.isRack(lv, b)) for (int k = 0; k < x.getContainerSize(); k++) if (x.getItem(k).isEmpty()) {   // [feet] was: for (BlockPos b : l.scan.boxes) if (lv.getBlockEntity(b) instanceof ShelfBlockEntity x) for (int k = 0; k < x.getContainerSize(); k++) if (x.getItem(k).isEmpty()) {
				x.setItem(k, it); x.setChanged(); lv.sendBlockUpdated(b, lv.getBlockState(b), lv.getBlockState(b), 3); return shown(l, g);
			}
			return false;
		}
		int i = next(l, 's');
		if (i >= 0) for (ItemFrame f : l.scan.empty) if (f.isAlive() && f.getItem().isEmpty()) { f.setItem(thing(l, i)); l.h.put.add(String.valueOf(i)); return shown(l, "own:" + i); }
		return false;
	}

	/** a piece of its own onto an armor stand with room for it (never one you've dressed yourself) */
	private static boolean dress(Live l, Life.S st, ServerPlayer near, boolean close) {
		ArmorStand a = l.rack;
		int i = a == null || !a.isAlive() ? -1 : piece(l, a);
		if (i < 0) return false;
		ItemStack it = thing(l, i);
		a.setItemSlot(slot(it), it);
		l.h.put.add(String.valueOf(i)); dirty = true;
		Life.at(l.host, "playsound minecraft:item.armor.equip_leather neutral @a[distance=..14] ~ ~ ~ 0.8 1");
		if (close && Life.chance(0.6)) Words.say(near, l.host, with(Objects.requireNonNullElse(Dangers.word(l.r.key, "r.stand"), ""), "{piece}", THINGS.get(l.r.key).get(i).name), Chatter.Kind.REACT, "happy", "");
		return true;
	}
	/** a piece it hasn't put out yet that would go on that stand (-1: none) */
	private static int piece(Live l, ArmorStand a) {
		if (HomeWear.kept(a)) return -1;
		List<Integer> can = new ArrayList<>();
		List<Thing> t = THINGS.get(l.r.key);
		for (int i = 0; i < t.size(); i++) if (t.get(i).kind == 'w' && !l.h.put.contains(String.valueOf(i)) && !l.h.taken.containsKey(String.valueOf(i)) && free(l, a, i)) can.add(i);
		return can.isEmpty() ? -1 : can.get(rnd(can.size()));
	}
	private static EquipmentSlot slot(ItemStack it) { var e = it.get(DataComponents.EQUIPPABLE); return e == null ? EquipmentSlot.CHEST : e.slot(); }
	private static boolean free(Live l, ArmorStand a, int i) {
		if (HomeWear.kept(a)) return false;
		for (EquipmentSlot e : EquipmentSlot.values()) { ItemStack on = a.getItemBySlot(e); String m = marked(on); if (!on.isEmpty() && (m == null || !m.startsWith(l.r.key + ":"))) return false; }
		return a.getItemBySlot(slot(new ItemStack(THINGS.get(l.r.key).get(i).item))).isEmpty();
	}
	private static boolean shown(Live l, String g) { l.h.shown.add(g); dirty = true; l.scanAt = -1000; Life.particles(l.host, "minecraft:happy_villager", 5); return true; }

	// ------------------------------------------------------------------------------------------------ its day
	static void task(Live l, Life.S st, String what, BlockPos at, Vec3 to, int ticks) {
		l.task = what; l.at = at; l.taskUntil = Life.now + ticks;
		Habits.did(l, what);
		if (DEBUG) net.blackmarket.companion.BMCompanion.LOG.info("TASK {} {}", l.r.key, what);
		Life.begin(st, "room", 0);
		if (to != null) Life.go(st, to, 0.5, 0.65);
	}

	private static final boolean DEBUG = Boolean.getBoolean("bmcompanion.debug");
	/** once it's up: down off the bed it's still standing on (asked again for a while: it may be saying something, or have a moment of its own just then) */
	private static void offBed(Live l, Life.S up, BlockPos bed, int in, int tries) {
		Duo.later(in, () -> {
			if (l.host == null || !(l.host.level() instanceof ServerLevel lv) || Life.STATES.get(l.host) != up || up.lying != 0) return;
			if (l.host.getY() < bed.getY() + 0.4 || l.host.distanceToSqr(Vec3.atCenterOf(bed)) > 6) return;              // (off it already)
			Vec3 to = l.task.isEmpty() && Life.free(up) && up.moveTo == null ? Haunts.beside(lv, bed, l.host.position()) : null;
			if (to != null) task(l, up, "stroll", null, to, 60);
			if (tries > 0) offBed(l, up, bed, to != null ? 70 : 15, tries - 1);
		});
	}
	static void stop(Live l) {
		if (l.task.isEmpty()) return;
		if (DEBUG && l.task.startsWith("ac:") && l.acUntil - Life.now > 20) net.blackmarket.companion.BMCompanion.LOG.info("CUT {} {} with {} to go, by {}", l.r.key, l.task, l.acUntil - Life.now, java.util.Arrays.stream(new Throwable().getStackTrace()).skip(1).limit(3).map(x -> x.getFileName().replace(".java", "") + ":" + x.getLineNumber()).toList());
		if ((l.task.equals("sleep") || l.task.equals("ac:nap")) && l.at != null && l.host != null && Life.STATES.get(l.host) instanceof Life.S up && (up.lying != 0 || l.task.equals("ac:nap"))) {      // (up, and then down off the bed: it stood about on it till it had thought of something to do)
			offBed(l, up, l.at, Life.RISE + 3, 8);
		}
		l.task = ""; l.at = null; l.nest = null; l.nextAct = Life.now + 60 + rnd(160);
		RoomLife.stopped(l);
		if (l.host == null) return;
		if (l.cushion != null) { l.cushion = null; l.host.setOrderedToSit(false); l.host.setInSittingPose(false); Cushions.off(l.host); }
		Life.S st = Life.STATES.get(l.host);
		if (st != null) Life.end(st);
	}

	static boolean night(ServerLevel lv) { long t = lv.getServer().overworld().getDefaultClockTime() % 24000L; return t >= 12800 && t < 23300; }

	/** the end of the afternoon: when somebody might drop in and stay */
	static boolean evening(ServerLevel lv) { long t = lv.getServer().overworld().getDefaultClockTime() % 24000L; return t >= 11000 && t < 12800; }

	/** true while it's about something */
	private static boolean doing(ServerLevel lv, Live l, Life.S st, ServerPlayer near, boolean close) {
		if (l.task.isEmpty()) return false;
		TamableAnimal f = l.host;
		if (RoomShoes.doing(lv, l, st, near, close)) return true;   // [feet]
		if (HomeWear.doing(lv, l, st, near, close)) return true;
		if (Arms.doing(lv, l, st)) return true;
		if (l.task.equals("dm:walk")) { Dreams.walking(lv, l, st, near, close); return true; }
		if (l.task.startsWith("ac:")) return RoomLife.doing(lv, l, st, near, close);
		if (l.task.equals("sleep")) {
			BlockState b = lv.getBlockState(l.at);
			if (!Town.abed(lv, l) || (l.nest != null ? !Nests.there(lv, l) : !(b.getBlock() instanceof BedBlock) || b.getValue(BedBlock.OCCUPIED)) || st.lying != 0 && st.laidAt != null && f.position().distanceToSqr(st.laidAt) > 1) { stop(l); return true; }
			// (the owner: "Followers spin wildly on their beds before going to bed": with no floor beside it, it made for a spot inside the mattress, and went round and round on top of it for ten seconds. At the bed is near enough)
			boolean at = Math.hypot(f.getX() - l.at.getX() - 0.5, f.getZ() - l.at.getZ() - 0.5) < 1.7 && Math.abs(f.getY() - l.at.getY()) < 1.2;
			if (st.lying == 0 && (st.arrived || at && f.blockPosition().distManhattan(l.at) <= 2 || Life.now > l.taskUntil)) { if (l.nest != null) Nests.settle(l, st); else { l.ownBed = l.at; st.bedPos = l.at; Idle.settleOnBed(lv, st, b); } }
			return true;
		}
		if (l.task.equals("seat")) {
			if (l.cushion == null || !l.cushion.isAlive() || Life.now > l.taskUntil || f.isPassenger() && f.getVehicle() != l.cushion) { stop(l); return true; }
			if (!f.isPassenger() && f.distanceTo(l.cushion) < 2.4 && !Cushions.mount(f, l.cushion)) stop(l);
			return true;
		}
		if (!st.arrived && Life.now < l.taskUntil) return true;
		if (!st.arrived && !l.task.equals("stock")) { stop(l); return true; }                       // (it can't get there)
		if (l.at != null) f.getLookControl().setLookAt(Vec3.atCenterOf(l.at));
		switch (l.task) {
			case "stock" -> {
				RoomLife.lid(lv, l.at, true);
				int had = l.h.put.size(); long gift = l.h.giftBox;
				stock(lv, l, l.at);
				if (l.h.put.size() == had && l.h.giftBox == gift) l.nextStock = Life.now + 9000 + rnd(6000);      // (no room in it, or nothing to put away: it went back to try again every quarter of a minute, all day long)
				RoomLife.borrowed(lv, l, near);
				Life.gesture(f, "scribble", 30, -1);
			}
			case "write" -> { if (l.at != null) write(lv, l, near); Life.gesture(f, "scribble", 50, -1); }
			case "dress" -> { if (dress(l, st, near, close)) Life.gesture(f, "nod", 24, -1); }
			case "art" -> {
				if (l.pic == null) break;
				boolean bad = l.scan.fear.contains(l.pic);
				f.getLookControl().setLookAt(l.pic.at);
				Life.gesture(f, bad ? "flinch" : "tilt", 40, -1);
				Life.face(f, st.r, bad ? "surprised" : "happy", 100);
				if (close && Chatter.quiet(near) && Life.chance(0.4)) Words.say(near, f, with(Objects.requireNonNullElse(Dangers.word(l.r.key, bad ? "r.scare" : "r.love"), ""), "{painting}", l.pic.name), Chatter.Kind.IDLE, "", "");
			}
			case "show" -> { if (show(lv, l)) { Life.gesture(f, "nod", 24, -1); Life.face(f, st.r, "happy", 100); } }
			case "liked" -> {
				Hearts.H h = Hearts.ALL.get(l.r.key);
				Life.gesture(f, h != null && h.home != null ? h.home.move() : st.r.animal() ? "wag" : "nod", 50, -1);
				Life.face(f, st.r, "happy", 100);
				if (close && Chatter.quiet(near) && Life.chance(0.35)) {
					String line = h != null && h.home != null && Life.chance(0.4) ? h.home.say().get(rnd(h.home.say().size())) : Dangers.word(l.r.key, "c.near");
					Words.say(near, f, line, Chatter.Kind.IDLE, "", "");
				}
			}
			default -> {}
		}
		stop(l);
		return true;
	}

	private static void choose(ServerLevel lv, Live l, Life.S st, ServerPlayer near, boolean close) {
		TamableAnimal f = l.host;
		l.nextAct = Life.now + 140 + rnd(220);
		String kind = st.r.kind;
		boolean legs = !Set.of("float", "fish", "serpent", "table").contains(kind) && !l.r.key.equals("gem");
		if (Town.abed(lv, l) && Life.now >= l.awake && Pajamas.bed(l, st)) return;
		if (Town.abed(lv, l) && Life.now >= l.awake && RoomShoes.bed(lv, l, st)) return;   // [feet]
		if (Town.abed(lv, l) && Life.now >= l.awake && Nests.toBed(lv, l, st, "sleep")) return;
		if (Town.abed(lv, l) && legs && Life.now >= l.awake && !l.scan.beds.isEmpty()) {
			for (BlockPos b : l.scan.beds) {
				boolean used = lv.getBlockState(b).getValue(BedBlock.OCCUPIED);
				Vec3 bc = Vec3.atCenterOf(b);
				for (Live o : LIVE.values()) used |= o != l && (o.task.equals("sleep") || o.task.equals("ac:nap")) && b.equals(o.at);
				if (!used) for (Life.S os : Life.STATES.values()) if (os.f != f && os.f.level() == lv && !os.f.isRemoved() && (b.equals(os.bedPos) || os.lying != 0 && os.f.position().distanceToSqr(bc) < 1.8 * 1.8)) { used = true; break; }
				if (used) continue;
				Vec3 to = Haunts.beside(lv, b, f.position());
				task(l, st, "sleep", b, to == null ? Vec3.atBottomCenterOf(b) : to, 200);
				return;
			}
			if (RoomLife.noBed(lv, l, st, near, close)) return;                                     // (and only the one bed)
		}
		if (own(l, 'w') && Life.chance(0.7) && Habits.may(l, "dress")) for (ArmorStand a : l.scan.racks) if (a.isAlive() && piece(l, a) >= 0) {
			l.rack = a;
			Vec3 to = Haunts.beside(lv, a.blockPosition(), f.position());
			task(l, st, "dress", null, to == null ? spot(l) : to, 160);
			return;
		}
		if ((l.h.shown.size() < 40 || own(l, 's')) && (!l.scan.empty.isEmpty() || l.scan.boxes.stream().anyMatch(b -> lv.getBlockEntity(b) instanceof ShelfBlockEntity && !RoomShoes.isRack(lv, b))) && Life.chance(0.4)) { task(l, st, "show", null, spot(l), 160); return; }   // [feet] was: if ((l.h.shown.size() < 40 || own(l, 's')) && (!l.scan.empty.isEmpty() || l.scan.boxes.stream().anyMatch(b -> lv.getBlockEntity(b) instanceof ShelfBlockEntity)) && Life.chance(0.4)) { task(l, st, "show", null, spot(l), 160); return; }
		if (Life.chance(0.14) && Habits.may(l, "art") && l.scan.love.size() + l.scan.fear.size() > 0) {
			List<Pic> all = new ArrayList<>(l.scan.love); all.addAll(l.scan.fear);
			l.pic = all.get(rnd(all.size()));
			BlockPos by = null; double bd = 1e9;
			for (BlockPos b : l.scan.stands) { double d = Math.abs(Math.sqrt(b.distToCenterSqr(l.pic.at)) - 2.2); if (d < bd) { bd = d; by = b; } }
			if (by != null) { task(l, st, "art", null, Vec3.atBottomCenterOf(by), 200); return; }
		}
		if (!night(lv) && !RoomDays.sick(l, lv) && Life.now >= l.nextCall && Life.chance((evening(lv) ? 0.12 : 0.05) * (Ties.low(UUID.fromString(l.r.owner), l.r.key) ? 0.3 : 1)) && callOn(lv, l, st)) return;
		if (!night(lv) && !RoomDays.sick(l, lv) && Life.now % 400 < 40 && Life.chance(0.06) && inviteRemote(lv, l, near, close)) return;
		if (RoomLife.choose(lv, l, st, near, close)) return;
		int r = rnd(100);
		List<BlockPos> fond = new ArrayList<>(l.scan.liked); fond.removeIf(b -> !Habits.may(l, "liked[" + b.toShortString() + "]"));      // (each of them once a day)
		if (r < 40 && !fond.isEmpty() && Habits.may(l, "liked")) {
			BlockPos b = fond.get(rnd(fond.size()));
			Vec3 to = Haunts.beside(lv, b, f.position());
			if (to != null && l.scan.cells.contains(BlockPos.containing(to))) { task(l, st, "liked", b, to, 180); Habits.did(l, "liked[" + b.toShortString() + "]"); return; }
		}
		if (r < 60 && legs && l.scan.seats > 0 && Habits.may(l, "seat")) {
			for (Cushion c : lv.getEntitiesOfClass(Cushion.class, f.getBoundingBox().inflate(14, 4, 14), x -> x.isAlive() && x.getPassengers().isEmpty())) {
				if (!l.scan.cells.contains(c.blockPosition())) continue;
				task(l, st, "seat", c.blockPosition(), c.position(), 700 + rnd(500));
				l.cushion = c;
				return;
			}
		}
		if (r < 72 && close && Habits.may(l, "greet")) { Habits.did(l, "greet"); st.lookId = near.getId(); st.lookUntil = Life.now + 100; f.getLookControl().setLookAt(near, 30, 30); Life.gesture(f, Life.chance(0.5) ? "wave" : "tilt", 28, near.getId()); return; }
		wander(l, st);
	}

	static Vec3 spot(Live l) { return l.scan.stands.isEmpty() ? l.host.position() : Vec3.atBottomCenterOf(l.scan.stands.get(rnd(l.scan.stands.size()))); }

	private static void wander(Live l, Life.S st) {
		Vec3 to = st == null ? null : Latch.out(l); boolean far = to != null; if (!far) to = spot(l);
		if (st != null) task(l, st, "stroll", null, to, far ? 300 : 160); else l.host.getNavigation().moveTo(to.x, to.y, to.z, 0.65);
	}

	/** into the middle of its room, now */
	static void bring(Live l) {
		stop(l);
		Vec3 to = spot(l);
		if (l.host.isPassenger()) l.host.stopRiding();
		l.host.teleportTo(to.x, to.y, to.z); l.outside = l.astray = 0; l.visiting = null; l.homing = false; Trips.forget(l);
		if (l.anchor != null) l.anchor.setPos(to.x, to.y, to.z);
	}

	/** out of its room and not on a visit: home again */
	private static boolean tether(Live l, Life.S st) {
		BlockPos b = l.host.blockPosition();
		if (l.scan.stands.isEmpty() || l.scan.cells.contains(b) || l.scan.cells.contains(b.above())) { l.outside = 0; return false; }
		Vec3 to = spot(l);
		if (st != null && ++l.outside > 3) { l.homing = true; l.outside = 0; return true; }
		if (st == null && ++l.outside > 8) { l.host.teleportTo(to.x, to.y, to.z); l.outside = 0; return true; }
		if (st != null) { if (st.act.isEmpty() && st.moveTo == null) Life.go(st, to, 0.5, 0.8); } else l.host.getNavigation().moveTo(to.x, to.y, to.z, 0.8);
		return true;
	}

	// ------------------------------------------------------------------------------------------------ calling on each other
	/** (the owner: "Limit followers to visiting others to about 1-2 times a day so they're not constantly vanishing all over the place") one day it's one, another two */
	private static boolean mayCall(ServerLevel lv, Live l) {
		long d = day(lv);
		if (l.h.callDay != d) { l.h.callDay = d; l.h.calls = 0; dirty = true; }
		return l.h.calls < 1 + (int) Math.floorMod(d * 7 + l.r.key.hashCode(), 2L);
	}

	static boolean callOn(ServerLevel lv, Live l, Life.S st) { return callOn(lv, l, st, null, null); }

	/** (with: the one it goes along with; to: where they've settled on) */
	static boolean callOn(ServerLevel lv, Live l, Life.S st, Live with, Live to3) {
		if (!Town.asking && !mayCall(lv, l)) return false;
		if (!Town.asking) for (Live x : LIVE.values()) if (x != with && l.id.equals(x.visiting)) return false;      // (the owner: "Leo left to visit another follower whilst Emma was visiting him": not with company, or somebody on the way)
		if (!Quiet.why(l).isEmpty() || Trance.active(l.host)) return false;                        // (alone or mid-trance: stay put)
		List<Live> can = new ArrayList<>();
		UUID pUuid = UUID.fromString(l.r.owner);
		for (Live o : LIVE.values()) {
			if (Quiet.isAvoiding(pUuid, l.r.key, o.r.key)) continue;
			if (o.host != null && (Trance.active(o.host) || FootSpa.active(o.host))) continue;         // (never interrupt a trance or foot spa)
			if (Quiet.on(o) && !Quiet.mayBypass(l, o)) continue;
			if (o == l || o == with || o.visiting != null || o.scan == null || o.scan.stands.isEmpty() || o.r.key.equals(l.r.key) || !Town.near(l, o)) continue;
			if (o.scan.cells.contains(l.host.blockPosition())) continue;                               // (they share it)
			// (nobody in: "they may sneakily snoop around or admire the room before politely leaving")
			if (o.host != null ? o.host.level() != lv || Life.STATES.get(o.host) == null || Life.STATES.get(o.host).lying != 0 : !out(lv.getServer(), o.r) || !Dangers.has(l.r.key, "sn.in")) continue;
			boolean busy = false;
			for (Live x : LIVE.values()) busy |= x != with && o.id.equals(x.visiting);
			if (!busy || Town.asking) can.add(o);
		}
		if (can.isEmpty() || to3 != null && !can.contains(to3)) return false;
		if (RoomShoes.first(l, st)) return false;   // [feet]
		Live o = to3 != null ? to3 : Ties.choose(l, can);
		if (o == null) return false;                                                             // (there's only somebody it isn't speaking to)
		if (!Town.asking) { l.h.calls++; Habits.did(l, "visit[" + o.r.key + "]"); } dirty = true; l.nextCall = Life.now + 5000 + rnd(4000); l.snoop = o.host == null; l.took = false; l.snoops = 0;
		l.visiting = o.id; l.visitAt = Life.now; l.arrived = false; l.answered = false; l.remark = 0; l.about = null;
		Life.begin(st, "room", 0);
		Vec3 to = spot(o);
		Trips.forget(l); l.homing = false;
		return true;
	}

	private static void visit(ServerLevel lv, Live l, Life.S st, ServerPlayer near, boolean close) {
		Live o = LIVE.get(l.visiting);
		TamableAnimal f = l.host;
		int t = Life.now - l.visitAt;
		if (l.snoop && o != null && o.host == null && st != null && t < 1500) { snoop(lv, l, o, st, near, close, t); return; }
		// (3.7o: a visit that's run into the night may turn into a sleepover)
		if (l.arrived && !l.quit && night(lv) && !l.over && l.overAsked != day(lv) && o != null && o.host != null && st != null && l.visitAt > 0) {
			l.overAsked = day(lv);
			if ((l.force || Life.chance(0.55) && l.h.overDay + 3 < day(lv)) && Dangers.has(l.r.key, "so.over")) {
				l.force = false; l.over = true; l.h.overDay = day(lv); dirty = true;
				if (close && !Chatter.hushed(near)) Words.say(near, f, Dangers.word(l.r.key, "so.over"), Chatter.Kind.PACK, "happy", "cheer");
			}
		}
		if (l.over) {
			if (st == null || o == null || o.host == null || !night(lv) || l.visitAt < 0 && t > 50000) { l.over = false; if (st != null && st.lying != 0) Life.end(st); l.visitAt = Life.now - 1501; t = 1501; }
			else {
				long clock = lv.getServer().overworld().getDefaultClockTime() % 24000L;
				if (st.lying == 0 && Life.now >= l.awake && (clock > 15000 || clock > 13800 && o.task.equals("sleep"))) {
					if (RoomShoes.nightOff(lv, l, st)) return;   // [feet]
					if (Bedroll.lays(lv, l, o, st)) return;
					st.moveTo = null; f.getNavigation().stop(); float way = Bedroll.way(st); if (!Float.isNaN(way)) { f.setYRot(way); f.setYBodyRot(way); f.setYHeadRot(way); }
					Life.lie(st, Set.of("biped", "robe").contains(st.r.kind) ? 1 : 2);
				}
				else if (st.lying == 0 && t % 200 < 20) { f.getLookControl().setLookAt(o.host, 40, 40); Life.gesture(f, new String[] { "nod", "laugh", "tilt" }[rnd(3)], 30, o.host.getId()); }
				return;
			}
		}
		// (the owner: "Two followers visiting and chatting may decide to visit a third follower together")
		if (st != null && !l.quit && o != null && o.host != null && l.arrived && t > 1500 && !night(lv) && o.visiting == null && Life.STATES.get(o.host) instanceof Life.S os && Life.free(os) && o.task.isEmpty() && Life.chance(0.4)) {
			l.h.calls = Math.max(0, l.h.calls - 1);                                                // (it's all the one outing)
			if (callOn(lv, l, st, o, null)) { Live third = LIVE.get(l.visiting); if (third == null || !callOn(lv, o, os, l, third)) o.nextCall = Life.now + 2000; return; }
			l.h.calls++;
		}
		if (RoomShoes.leaves(l, st, st != null && (o == null || o.host == null || t > 1500))) return;   // [feet]
		if (st == null || o == null || o.host == null || t > 1500) {
			RoomLife.stopped(l);
			Vec3 to = spot(l);
			Trips.forget(l);
			if (l.remoteVisit) {
				// 4.1e/4.3i: Off-screen long-distance visitor departs cleanly without looping inside the absent host's room!
				if (t < 1650 && !Trips.unseen(lv, f.position())) {
					if (o != null && o.scan != null && st != null && st.moveTo == null) {
						Vec3 door = Vec3.atBottomCenterOf(new BlockPos(o.r.x, o.r.y, o.r.z));
						Life.go(st, door, 0.5, 0.7);
					}
					return;
				}
				away(l);
				l.visiting = null; l.remoteVisit = false; l.snoop = false; l.outside = 0; l.quit = false;
				return;
			}
			l.snoop = false; l.visiting = null; l.outside = 0; l.quit = false;
			if (st != null) { Life.end(st); l.homing = true; } else if (l.anchor != null) l.anchor.setPos(to.x, to.y, to.z);
			return;
		}
		if (!st.act.equals("room")) Life.begin(st, "room", 0);
		if (!l.arrived) {
			int in = Trips.on(lv, l, st, o.scan, false);
			if (in == 0) { l.visitAt = Life.now; return; }                                         // (on the way, however long that takes)
			if (in < 0) { l.visiting = null; l.h.calls = Math.max(0, l.h.calls - 1); Life.end(st); l.homing = true; return; }      // (no way there, or not without being seen to vanish: another time)
			l.arrived = true; l.visitAt = Life.now - 300;
			if (Life.STATES.get(o.host) instanceof Life.S hs) Ties.closer(UUID.fromString(l.r.owner), st, hs, 6);
			st.moveTo = null;
			f.getLookControl().setLookAt(o.host, 40, 40);
			Life.gesture(f, "wave", 30, o.host.getId());
			String bring = Welcome.in(lv, l, o); Baking.in(l, o);
			String dndWhy = Quiet.why(o);
			if (dndWhy.equals("ill") && RoomDays.sick(o, lv)) {
				Life.at(f, "playsound minecraft:block.wood.hit neutral @a[distance=..14] ~ ~ ~ 0.9 0.7");
				RoomLife.hold(l, "minecraft:suspicious_stew", 260, "", false);
				if (close && !Chatter.hushed(near)) Words.say(near, f, "Saw your Do Not Disturb sign — brought you some medicine!", Chatter.Kind.PACK, "happy", "");
				if (Life.STATES.get(o.host) instanceof Life.S hs && hs.lying == 0 && near.distanceTo(o.host) < 14 && !Chatter.hushed(near)) Words.say(near, o.host, "I'm not feeling well today... thank you for bringing that.", Chatter.Kind.PACK, "sad", "");
				l.answered = true;
			} else if (dndWhy.equals("grumpy")) {
				Life.at(f, "playsound minecraft:block.wood.hit neutral @a[distance=..14] ~ ~ ~ 0.8 0.8");
				boolean ok = Life.chance(0.5);
				UUID ownerId = UUID.fromString(l.r.owner);
				if (ok) {
					if (o.h != null) { o.h.quiet = ""; dirty = true; }
					if (Life.STATES.get(o.host) instanceof Life.S hs) Ties.closer(ownerId, st, hs, 18);
					if (close && !Chatter.hushed(near)) Words.say(near, f, "Hey... I know you're upset, I came to apologize.", Chatter.Kind.PACK, "sad", "");
					if (Life.STATES.get(o.host) instanceof Life.S hs && near.distanceTo(o.host) < 14 && !Chatter.hushed(near)) Words.say(near, o.host, "Alright... thanks for coming by. We're good.", Chatter.Kind.PACK, "happy", "");
				} else {
					Quiet.avoid(ownerId, l.r.key, o.r.key, 3);
					if (close && !Chatter.hushed(near)) Words.say(near, f, "Hey, sorry about earlier...", Chatter.Kind.PACK, "sad", "");
					if (Life.STATES.get(o.host) instanceof Life.S hs && near.distanceTo(o.host) < 14 && !Chatter.hushed(near)) Words.say(near, o.host, "Not right now. Give me a few days.", Chatter.Kind.PACK, "serious", "");
					l.quit = true; l.visitAt = Life.now - 1440;
				}
				l.answered = true;
			} else if (close && !Chatter.hushed(near)) {
				boolean farTrip = l.scan != null && !l.scan.stands.isEmpty() && o.scan != null && !o.scan.stands.isEmpty()
					&& Math.hypot(l.scan.stands.get(0).getX() - o.scan.stands.get(0).getX(), l.scan.stands.get(0).getZ() - o.scan.stands.get(0).getZ()) > 64.0;
				if (!"shadow".equals(l.r.key)) {
					String line = bring != null ? bring : farTrip ? "Wow, I had to travel a ways to get here — nice place!" : with(Objects.requireNonNullElse(Dangers.word(l.r.key, "r.visit"), ""), "{other}", info(o.r.key).name());
					Words.say(near, f, line, Chatter.Kind.PACK, "happy", "");
				}
			}
			return;
		}
		if (l.quit) return;                                                                      // (saying goodbye: Quiet.farewell)
		if (RoomShoes.guest(lv, l, o, st, near, close)) return;   // [feet]
		if (Life.now % 40 < 20) Footwear.noticed(l, o, near);   // [feet]
		if (Manners.visit(lv, l, o, st, near, close)) return;
		Life.S h = Life.STATES.get(o.host);
		if (!l.answered && t > 380) {
			l.answered = true;
			if (h != null && h.lying == 0) {
				o.host.getLookControl().setLookAt(f, 40, 40);
				Life.gesture(o.host, "nod", 28, f.getId());
				String ta = Welcome.thanks(o, l);
				if (!"shadow".equals(o.r.key) && near.distanceTo(o.host) < 14 && !Chatter.hushed(near)) Words.say(near, o.host, ta != null ? ta : with(Objects.requireNonNullElse(Dangers.word(o.r.key, "r.host"), ""), "{other}", info(l.r.key).name()), Chatter.Kind.PACK, "happy", "");
			}
			return;
		}
		if (l.remark == 0 && t > 560) { l.remark = remark(l, o, near, close) ? 1 : 3; return; }
		if (l.remark == 1 && t > 700) {
			l.remark = 3;
			if (!"shadow".equals(o.r.key) && h != null && h.lying == 0 && near.distanceTo(o.host) < 14 && !Chatter.hushed(near) && l.about != null) Words.say(near, o.host, with(with(Objects.requireNonNullElse(Dangers.word(o.r.key, "v.reply"), ""), "{thing}", the(l.about)), "{other}", info(l.r.key).name()), Chatter.Kind.PACK, "", "tilt");
			return;
		}
		if (t % 200 < 20) { f.getLookControl().setLookAt(o.host, 40, 40); Life.gesture(f, new String[] { "nod", "laugh", "tilt" }[rnd(3)], 30, o.host.getId()); }
	}

	/** 4.1e: Zero-lag long-distance drop-by visit from ANY unloaded or faraway home in the same dimension (no chunk loading, no duplicates). */
	private static boolean inviteRemote(ServerLevel lv, Live hostRoom, ServerPlayer near, boolean close) {
		if (hostRoom.host == null || hostRoom.scan == null || hostRoom.scan.stands.isEmpty() || Quiet.on(hostRoom)) return false;
		for (Live x : LIVE.values()) if (hostRoom.id.equals(x.visiting)) return false;
		UUID ownerId = UUID.fromString(hostRoom.r.owner);
		List<Live> far = new ArrayList<>();
		for (Live v : LIVE.values()) {
			if (v == hostRoom || v.host != null || v.visiting != null || v.r.key.equals(hostRoom.r.key) || !v.r.owner.equals(hostRoom.r.owner) || !v.r.dim.equals(hostRoom.r.dim)) continue;
			if (out(lv.getServer(), v.r) || Quiet.isAvoiding(ownerId, v.r.key, hostRoom.r.key) || Ties.out(ownerId, v.r.key, hostRoom.r.key)) continue;
			if (v.h != null && !mayCall(lv, v)) continue;
			far.add(v);
		}
		if (far.isEmpty()) return false;
		// Find an unseen spot just inside the host's door so the visitor arrives naturally
		Vec3 at = null;
		BlockPos door = new BlockPos(hostRoom.r.x, hostRoom.r.y, hostRoom.r.z);
		List<BlockPos> byDoor = new ArrayList<>(hostRoom.scan.stands);
		byDoor.sort(java.util.Comparator.comparingDouble(b -> b.distSqr(door)));
		for (int i = 0; i < Math.min(16, byDoor.size()); i++) {
			Vec3 cand = Vec3.atBottomCenterOf(byDoor.get(i));
			if (Trips.unseen(lv, cand)) { at = cand; break; }
		}
		if (at == null) return false;
		Live v = far.get(rnd(far.size()));
		var frames = lv.getEntitiesOfClass(ItemFrame.class, new AABB(door).inflate(2.5), x -> x.isAlive());
		if (frames.isEmpty()) return false;
		ItemFrame hostFrame = frames.get(0);
		v.scan = hostRoom.scan;
		in(lv.getServer(), lv, v, hostFrame, at);
		if (v.host == null) return false;
		v.visiting = hostRoom.id; v.remoteVisit = true; v.arrived = true; v.answered = false; v.remark = 0; v.about = null; v.visitAt = Life.now - 300;
		if (v.h != null) { v.h.calls++; dirty = true; }
		lv.playSound(null, BlockPos.containing(at), net.minecraft.sounds.SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace("block.wooden_door.close")), net.minecraft.sounds.SoundSource.NEUTRAL, 0.6f, 1f);
		Life.S vs = Life.state(v.host);
		if (vs != null) {
			Life.begin(vs, "room", 0);
			v.host.getLookControl().setLookAt(hostRoom.host, 40, 40);
			Life.gesture(v.host, "wave", 30, hostRoom.host.getId());
			if (close && near != null && !Chatter.hushed(near)) {
				String hname = Ties.name(hostRoom.r.key);
				String line = vs.r.animal() || v.r.key.equals("gem") ? "(trots in from all the way across town to see " + hname + "!)" : v.r.key.equals("leo") ? "Long trip. Good to see you, " + hname + "." : "Made the trip all the way across town to visit, " + hname + "!";
				Words.say(near, v.host, line, Chatter.Kind.PACK, "happy", "");
			}
		}
		return true;
	}

	/** in somebody's room, and they're out: a look round, and off. (The wicked: "they may try to take something..." - one of that follower's own bits and pieces, never anything of yours) */
	private static void snoop(ServerLevel lv, Live l, Live o, Life.S st, ServerPlayer near, boolean close, int t) {
		TamableAnimal f = l.host;
		if (!st.act.equals("room")) Life.begin(st, "room", 0);
		String name = info(o.r.key).name();
		if (!l.arrived) {
			int in = Trips.on(lv, l, st, o.scan, false);
			if (in == 0) { if (t > 1200) { l.snoop = false; l.visiting = null; l.h.calls = Math.max(0, l.h.calls - 1); Life.end(st); l.homing = true; } return; }
			if (in < 0) { l.snoop = false; l.visiting = null; l.h.calls = Math.max(0, l.h.calls - 1); Life.end(st); l.homing = true; return; }
			l.arrived = true; l.visitAt = Life.now - 300; st.moveTo = null;
			if (close && !Chatter.hushed(near)) Words.say(near, f, with(Objects.requireNonNullElse(Dangers.word(l.r.key, "sn.in"), ""), "{other}", name), Chatter.Kind.PACK, "", "tilt");
			return;
		}
		if (l.snoops < 4) {
			if (st.moveTo != null && !st.arrived && t < 420 + l.snoops * 160) return;
			if (l.at != null) { f.getLookControl().setLookAt(Vec3.atCenterOf(l.at)); Life.gesture(f, Life.chance(0.5) ? "sniff" : "tilt", 36, -1); l.at = null; st.moveTo = null; return; }
			if (t < 360 + l.snoops * 160) return;
			l.snoops++;
			List<BlockPos> look = new ArrayList<>(o.scan.boxes); look.addAll(o.scan.liked);
			if (look.isEmpty()) { Life.go(st, spot(o), 0.5, 0.55); return; }
			BlockPos b = look.get(rnd(look.size()));
			Vec3 to = Haunts.beside(lv, b, f.position());
			l.at = b; Life.go(st, to != null && o.scan.cells.contains(BlockPos.containing(to)) ? to : spot(o), 0.5, 0.55);
			return;
		}
		if (!l.took) {
			l.took = true; l.at = null;
			if (RoomLife.WICKED.contains(l.r.key) && Life.chance(0.6)) RoomLife.pinch(lv, l, o);
			else if (o.h != null && (o.h.awayGiftFrom == null || o.h.awayGiftFrom.isEmpty()) && o.scan != null && !o.scan.stands.isEmpty() && Life.chance(0.55)) {
				// 4.1d: Friendly visitor stops by an away resident's room and leaves a wrapped gift box on a clear floor spot
				BlockPos spot = null;
				for (BlockPos c : o.scan.stands) {
					if (c.distSqr(new BlockPos(o.r.x, o.r.y, o.r.z)) >= 4 && !Double.isNaN(Holidays.floor(lv, c)) && !Holidays.taken(lv, c, false) && !Tidy.hasBroom(c)) { spot = c; break; }
				}
				if (spot != null) {
					o.h.awayGiftFrom = l.r.key; o.h.awayGiftPos = spot.asLong(); dirty = true;
					spawnAwayGift(lv, o, spot);
					Life.gesture(f, "bow", 24, -1);
					Life.at(f, "playsound minecraft:block.wool.place neutral @a[distance=..12] ~ ~ ~ 0.6 1.2");
					if (close && !Chatter.hushed(near)) {
						String msg = st.r.animal() || l.r.key.equals("gem") || l.r.key.equals("fract") ? "(leaves a little wrapped gift for " + name + ".)" : l.r.key.equals("leo") ? "Left a gift for " + name + "." : "Left a little surprise for " + name + "!";
						Words.say(near, f, msg, Chatter.Kind.PACK, "happy", "");
					}
					l.visitAt = Life.now - 1380;
					return;
				}
			}
			if (close && !Chatter.hushed(near)) Words.say(near, f, with(Objects.requireNonNullElse(Dangers.word(l.r.key, "sn.out"), ""), "{other}", name), Chatter.Kind.PACK, "", "");
			l.visitAt = Life.now - 1380;                                                              // (and off, in a moment)
		}
	}

	private static void spawnAwayGift(ServerLevel lv, Live o, BlockPos spot) {
		Props.Prop old = AWAY_GIFTS.remove(o.id); if (old != null) old.discard();
		double y = Holidays.floor(lv, spot);
		if (Double.isNaN(y)) y = spot.getY();
		int variant = Math.floorMod((o.r.key + o.h.awayGiftFrom).hashCode(), 3);
		Props.Prop pr = Seat.prop(lv, new Vec3(spot.getX() + 0.5, y + 0.25, spot.getZ() + 0.5), (spot.hashCode() & 3) * 90f, Props.stack("bm:home_present_" + variant));
		if (pr != null) { pr.landed = true; AWAY_GIFTS.put(o.id, pr); }
	}

	/** 4.1d: When a resident comes home to a visitor's wrapped gift box, walk over and open it happily */
	private static boolean awayGiftCheck(ServerLevel lv, Live l, Life.S st, ServerPlayer near, boolean close) {
		if (l.h == null || l.h.awayGiftFrom == null || l.h.awayGiftFrom.isEmpty() || l.h.awayGiftPos == Long.MIN_VALUE) return false;
		BlockPos spot = BlockPos.of(l.h.awayGiftPos);
		Props.Prop pr = AWAY_GIFTS.get(l.id);
		if (pr == null || pr.e == null || pr.e.isRemoved()) spawnAwayGift(lv, l, spot);
		if (!l.task.isEmpty() || st.lying != 0) return false;
		Vec3 target = Vec3.atBottomCenterOf(spot);
		if (l.host.position().distanceToSqr(target) > 2.2 * 2.2) {
			if (st.moveTo == null) Life.go(st, target, 0.45, 0.55);
			return true;
		}
		Props.Prop done = AWAY_GIFTS.remove(l.id); if (done != null) done.discard();
		String fromKey = l.h.awayGiftFrom;
		String fromName = info(fromKey) != null ? info(fromKey).name() : fromKey;
		l.h.awayGiftFrom = ""; l.h.awayGiftPos = Long.MIN_VALUE; dirty = true;
		st.moveTo = null; l.host.getNavigation().stop();
		Life.gesture(l.host, "cheer", 30, -1);
		Life.face(l.host, st.r, "happy", 120);
		Life.particles(l.host, "minecraft:happy_villager", 8);
		Life.particles(l.host, "minecraft:heart", 4);
		Life.at(l.host, "playsound minecraft:entity.item.pickup neutral @a[distance=..12] ~ ~ ~ 0.7 1.3");
		Hearts.feel(st, 10);
		if (close && near != null && !Chatter.hushed(near)) {
			String msg = st.r.animal() || l.r.key.equals("gem") || l.r.key.equals("fract") ? "(opens the gift " + fromName + " left behind, thrilled!)" : l.r.key.equals("leo") ? fromName + " left a gift. Nice." : "Ooh, " + fromName + " stopped by and left a gift for me!";
			Words.say(near, l.host, msg, Chatter.Kind.REACT, "happy", "");
		}
		l.nextAct = Life.now + 100;
		return true;
	}

	/** has it one of those itself? (3.7k, the owner: "Emma just expressed jealousy over Ava's flower pot, stating she didn't have... But she does!": hers had another flower in it, so it was another thing. A pot of one
	 *  flower's as good as a pot of another) */
	static boolean has(Scan s, String id) {
		if (s.around.containsKey(id) || s.loved.containsKey(id)) return true;
		String k = sort(id);
		for (String o : s.around.keySet()) if (sort(o).equals(k)) return true;
		for (String o : s.loved.keySet()) if (sort(o).equals(k)) return true;
		return false;
	}

	/** what sort of thing it is, whatever its wood, color or flower */
	private static String sort(String id) {
		for (String k : new String[] { "potted", "flower_pot", "carpet", "banner", "candle", "lantern", "bookshelf", "stained_glass", "campfire", "cushion", "armor_stand", "shelf", "leaves", "coral", "wool", "froglight", "head", "skull", "bed" })
			if (id.contains(k)) return k.equals("flower_pot") ? "potted" : k.equals("skull") ? "head" : k;
		return id;
	}

	/** (the owner: "They may even be jealous of something they have, or dislike a piece of decor (politely worded unless it's a villain)") */
	private static boolean remark(Live l, Live o, ServerPlayer near, boolean close) {
		if (!close || Chatter.hushed(near) || l.scan == null || Life.chance(0.25)) return false;
		String key = l.r.key, what;
		Taste t = LIKES.get(key);
		List<String> envy = new ArrayList<>(), not = new ArrayList<>(), same = new ArrayList<>();
		for (var e : o.scan.around.entrySet()) {
			String b = "_" + e.getKey() + "_";
			boolean likes = false;
			List<String> fond = new ArrayList<>(); if (Tastes.of(key) != null) fond.addAll(Tastes.of(key).blocks()); if (t != null) { fond.addAll(t.blocks); fond.addAll(t.items); }
			for (String x : fond) likes |= b.contains("_" + x + "_");
			if (likes && !has(l.scan, e.getKey())) envy.add(e.getValue());
			else if (likes) same.add(e.getValue());
			else if (!likes && !e.getKey().startsWith("painting")) not.add(e.getValue());
		}
		if (t != null) for (Pic x : o.scan.pics) { if (t.loves.contains(x.id) && l.scan.love.stream().noneMatch(y -> y.id.equals(x.id))) envy.add(x.name); if (t.fears.contains(x.id)) { not.clear(); not.add(x.name); break; } }
		// (3.7l: they've one just like it at home)
		if (!same.isEmpty() && Life.chance(envy.isEmpty() ? 0.6 : 0.3) && Dangers.has(key, "v.same")) {
			Words.say(near, l.host, with(with(Dangers.word(key, "v.same"), "{thing}", same.get(rnd(same.size()))), "{other}", info(o.r.key).name()), Chatter.Kind.PACK, "happy", "nod");
			return false;
		}
		boolean wants = !envy.isEmpty() && (not.isEmpty() || Life.chance(0.6));
		List<String> of = wants ? envy : not;
		if (of.isEmpty()) return false;
		l.about = of.get(rnd(of.size()));
		what = with(with(Objects.requireNonNullElse(Dangers.word(key, wants ? "v.envy" : "v.dislike"), ""), "{thing}", wants ? l.about : the(l.about)), "{other}", info(o.r.key).name());
		if (!Words.say(near, l.host, what, Chatter.Kind.PACK, wants ? "surprised" : "", wants ? "tilt" : "shake")) return false;
		if (wants) { l.h.wants.remove(l.about); l.h.wants.add(0, l.about); l.h.seen = l.about; l.h.seenId = null; for (var e : o.scan.around.entrySet()) if (e.getValue().equals(l.about)) l.h.seenId = e.getKey(); dirty = true; }                 // (and it'll be wanting one of those)
		return true;
	}

	// ------------------------------------------------------------------------------------------------ the frame, clicked
	static String idOf(Room r) { for (var e : data.rooms.entrySet()) if (e.getValue() == r) return e.getKey(); return null; }
	static void page(ServerPlayer p, String id, Room r) {
		if (!(p.level() instanceof ServerLevel lv)) return;
		ItemFrame f = lv.getEntity(UUID.fromString(id)) instanceof ItemFrame fr ? fr : null;
		Live l = LIVE.get(id);
		if (l == null) { l = new Live(); l.r = r; l.h = home(r); }
		Scan s = f != null ? scan(lv, f, r) : l.scan;
		boolean unloaded = s == null;
		if (unloaded) s = new Scan();
		else { l.scan = s; if (l.id != null) l.scanAt = Life.now; }
		Crew.Info i = info(r.key);
		List<Component> b = new ArrayList<>();
		if (unloaded) {
			b.add(Component.literal("Room chunks are currently unloaded.").withColor(0xE0C080));
			b.add(Component.literal("Walk closer to scan room details & comforts. Remote settings below still work.").withColor(0xAAAAAA));
		} else {
			int t = tier(s.score);
			b.add(Component.literal(TIER[t]).withColor(0xFFE08A).append(Component.literal("   " + s.score + " / 100").withColor(0xFFFFFF)));
			b.add(Component.literal("■".repeat(s.score / 5)).withColor(i.color()).append(Component.literal("■".repeat(20 - s.score / 5)).withColor(0x404040)));
		}
		b.add(Component.literal(l.host != null ? l.visiting != null ? i.name() + " is out calling on a neighbor." : i.name() + " is at home." : out(lv.getServer(), r) ? i.name() + " is out with " + r.ownerName + "." : l.id != null && !here(l) && data.rooms.get(at(mine(r))) instanceof Room x ? i.name() + " is in " + (no(x) > 1 ? "Room " + no(x) : "the first room") + " just now, at " + x.x + " " + x.y + " " + x.z + "." : i.name() + " will be along in a moment.").withColor(0xAAAAAA));
		if (!unloaded) {
			if (part(id, r) instanceof Room whole) b.add(Component.literal("This is all one room with " + title(whole) + " now. A wall or a door between them makes it two again.").withColor(0xE0C080));
			b.add(tick(s.closed, "Walls, a roof and a door").append("   ").append(tick(s.light, "Light")).append("   ").append(tick(s.bed, "A bed")));
			b.add(tick(!s.boxes.isEmpty(), "Somewhere to keep things").append("   ").append(tick(s.seats > 0, "A cushion")).append("   ").append(tick(s.gifts > 0, "A present on show")));
			var row = Component.literal("");
			int n = 0;
			for (var c : COMFORTS.entrySet()) {
				String w = c.getValue();
				row.append(n % 5 == 0 ? "" : "   ").append(tick(s.comforts.contains(c.getKey()), Character.toUpperCase(w.charAt(0)) + w.substring(1)));
				if (++n % 5 == 0) { b.add(row); row = Component.literal(""); }
			}
			b.add(row);
			b.add(Component.literal("Things " + i.name() + " loves: ").withColor(0xAAAAAA).append(Component.literal(Math.min(6, s.favs) + " of 6").withColor(s.favs >= 6 ? 0x8AE08A : 0xFFFFFF))
				.append(Component.literal("      Decoration: ").withColor(0xAAAAAA)).append(Component.literal(Math.min(9, s.decor) + " of 9").withColor(s.decor >= 9 ? 0x8AE08A : 0xFFFFFF)));
			List<String> w = wants(l);
			if (s.favs < 6 && !w.isEmpty()) {
				Collections.shuffle(w);
				Taste u = LIKES.get(r.key);
				String more = u == null ? "" : " And, in a frame: " + nice(List.copyOf(u.items).get(rnd(u.items.size()))) + ".";
				b.add(Component.literal(i.name() + " would love " + String.join(", ", w.subList(0, Math.min(3, w.size()))) + "." + more).withColor(0xFF9AC8));
			}
			if (!s.fear.isEmpty()) b.add(Component.literal(i.name() + " doesn't like the look of " + String.join(" or ", s.fear.stream().map(Pic::name).distinct().toList()) + ".").withColor(0xE09060));
			b.add(Component.literal("Visit once a day for +" + (1 + 2 * tier(s.score)) + " bond. Improving the room earns more.").withColor(0x808080));
		}
		if (r.owner.equals(p.getUUID().toString())) b.add(Week.line(p));
		if (RoomDays.sick(l, lv)) b.add(Component.literal(i.name() + " is under the weather today. A bowl of soup would help.").withColor(0xE0C080));
		if (Hobbies.page(l) != null) b.add(Component.literal(Hobbies.page(l)).withColor(0xB8E0A0));
		if (Town.page(l) != null) b.add(Component.literal(Town.page(l)).withColor(0xE8C8F0));
		for (String x : Pets.page(l)) b.add(Component.literal(x).withColor(0x9AD0FF));
		if (!l.h.taken.isEmpty()) b.add(Component.literal("Something of theirs is missing.").withColor(0xC08080));
		var common = new CommonDialogData(Component.literal(title(r)).withColor(i.color()), Optional.empty(), true, false, DialogAction.CLOSE,
			b.stream().<DialogBody>map(c -> new PlainMessage(c, 320)).toList(), List.of());
		// (3.7k, the owner: "The menu that pulls up when you right click a room frame should allow you to call them back or change their look")
		if (!r.owner.equals(p.getUUID().toString())) { p.openDialog(Holder.direct(new NoticeDialog(common, new ActionButton(new CommonButtonData(Component.literal("Close"), 150), Optional.empty())))); return; }
		PAGE.put(p.getUUID(), id);
		boolean sign = !Quiet.why(l).isEmpty();
		List<ActionButton> a = new ArrayList<>();
		boolean home = l.host != null && l.host.isAlive();
		if (home) a.add(Hearts.btn(Component.literal("Come with me").withColor(0x7AFF7A), i.name() + " joins you from here.", CODE, 200));
		else a.add(Hearts.btn(Component.literal(all(mine(r)).size() > 1 ? "Call to this room" : "Call home").withColor(0x7AFF7A), i.name() + " comes home to this room.", CODE + 1, 200));
		if (home && l.visiting == null) a.add(Hearts.btn(Component.literal("Stay a while").withColor(0x9AD0FF), "Hear a story, share a snack, or sit together.", CODE + 4, 200));
		if (home) a.add(Hearts.btn(Component.literal("Bring to frame").withColor(0xFFE08A), "Moves " + i.name() + " here. Useful if they're stuck or visiting someone.", CODE + 2, 200));
		if (home) a.add(Hearts.btn(Component.literal("Decorations").withColor(0xFFE08A), "Choose holiday decorations for this room.", CODE + 10, 200));
		// (4.4b, the owner: "move forward with Menu clean ups": what they wear is all in the one place now, and the switches are behind "Room options")
		if (r.key.equals("steve")) a.add(Steve.front()); if (r.key.equals("axiom")) { a.add(Axiom.front()); a.add(Axiom.forms()); } if (r.key.equals("gameboy")) a.add(Pocket.front()); if (r.key.equals("cake")) a.add(CakeWear.front());          // (6.2, the owner: "There is no \"Steve's Setup\" button in his menu")
		if (l.h != null) a.add(Hearts.btn(Component.literal("Wardrobe").withColor(0xFF9AC8), "Outfits, colors, shoes, accessories and pajamas.", Dresser.CODE, 200));
		if (l.h != null) a.add(Hearts.btn(Component.literal(sign ? "Room options (Do Not Disturb is on)" : "Room options").withColor(sign ? 0xFFE3B0 : 0xD8D0B0), "Main room, Do Not Disturb, and what " + i.name() + " may use.", Dresser.OPTIONS, 200));
		if (FROM_DIR.contains(p.getUUID())) a.add(Hearts.btn(Component.literal("← Room Directory").withColor(0xFFE08A), "Go back to the Room Directory.", RoomManager.CODE, 200));
		p.openDialog(Holder.direct(new net.minecraft.server.dialog.MultiActionDialog(common, a, Optional.of(new ActionButton(new CommonButtonData(Component.literal("Close"), 150), Optional.empty())), 2)));
	}

	/** (body/Honours, body/Regalia) whose is that one at home? The stand it's owned by loses the pack's tag for one as soon as its body's made, so its rank read as nothing, and its regalia went (the owner: "As it is now, they vanish") */
	public static ServerPlayer lord(Entity host) { for (Live l : LIVE.values()) if (l.host == host) return Life.server.getPlayerList().getPlayer(UUID.fromString(l.r.owner)); return null; }
	public static ArmorStand stand(Entity host) { for (Live l : LIVE.values()) if (l.host == host) return l.anchor; return null; }

	static final int CODE = 99800, SWAP_CODE = 100300;
	static final int FOOT_LOCK_CODE = 100301;   // [feet]
	private static final Set<UUID> FROM_DIR = new HashSet<>();
	static void openFromDirectory(ServerPlayer p, String id, Room r) { FROM_DIR.add(p.getUUID()); page(p, id, r); }
	private static final Map<UUID, String> PAGE = new HashMap<>();
	static String page(ServerPlayer p) { return PAGE.get(p.getUUID()); }
	/** Return the loaded Live room, or a lightweight virtual Live backed by saved Room data so remote Accessories work in the field. */
	static Live liveOrVirtual(String id) {
		if (id == null) return null;
		Live l = LIVE.get(id);
		if (l != null) return l;
		Room r = data.rooms.get(id);
		if (r == null) return null;
		l = new Live(); l.id = id; l.r = r; l.h = home(r);
		return l;
	}

	/** a button of the page: true if it was one */
	public static boolean action(ServerPlayer p, int c) {
		if (BuildMode.action(p, c) || Collectors.action(p, c) || ExtraHonours.action(p, c) || Dresser.action(p, c) || Front.action(p, c) || Axiom.action(p, c) || Steve.action(p, c) || Pocket.action(p, c) || CakeWear.action(p, c) || Heirlooms.action(p, c) || net.blackmarket.venues.VenueMenu.action(p, c)) return true;
		if ((c < CODE || c > CODE + 29) && c != CODE + 50 && c != SWAP_CODE && c != FOOT_LOCK_CODE) return false;   // [feet] was: if ((c < CODE || c > CODE + 29) && c != CODE + 50 && c != SWAP_CODE) return false;
		String id = PAGE.get(p.getUUID());
		Room r = id == null ? null : data.rooms.get(id);
		if (r == null || !r.owner.equals(p.getUUID().toString()) || !(p.level() instanceof ServerLevel lv)) return true;
		Live l = LIVE.get(id);
		Crew.Info i = info(r.key);
		MinecraftServer s = lv.getServer();
		var src = s.createCommandSourceStack().withSuppressedOutput();
		switch (c - CODE) {
			case 0 -> { if (l != null && l.visiting != null) bring(l); s.getCommands().performPrefixedCommand(src, "execute as " + p.getStringUUID() + " at @s run function bm:" + i.call()); }
			case 27 -> { if (CASUAL.contains(r.key)) { String m = wear(r.owner, r.key), k = mine(r); if (m.isEmpty()) data.wear.put(k, "on"); else if (m.equals("on")) data.wear.put(k, "off"); else data.wear.remove(k); dirty = true; if (l != null) HomeWear.asked(l); page(p, id, r); } }
			case 28 -> { if (HomeWear.has(r.key) || Barefoot.goes(r.key)) { fieldMode(r.owner, r.key, (fieldMode(r.owner, r.key) + 1) % 4); page(p, id, r); } }
			case SWAP_CODE - CODE -> { if (HomeWear.has(r.key) || Barefoot.goes(r.key)) { fieldImmersive(r.owner, r.key, !fieldImmersive(r.owner, r.key)); page(p, id, r); } }
			case FOOT_LOCK_CODE - CODE -> { if (l != null && Barefoot.goes(r.key) && RoomShoes.hasRack(r.owner, r.key)) { boolean on = RoomShoes.toggleFootLock(l); p.sendOverlayMessage(Component.literal(on ? "Locked " + i.name() + "'s home footwear (" + RoomShoes.footLockSummary(r.owner, r.key) + ")." : "Unlocked " + i.name() + "'s home footwear.").withColor(on ? 0xFFE08A : 0x8AE08A)); page(p, id, r); } }   // [feet]
			case 29 -> { if (l != null) { Holidays.theme(l, "valentine"); Holidays.page(p, l); } }
			case 50 -> { if (l != null) { Holidays.theme(l, "newyear"); Holidays.page(p, l); } }
			case 26 -> { if (data.main.getOrDefault(mine(r), 0) == no(r)) data.main.remove(mine(r)); else { data.main.put(mine(r), no(r)); if (!out(s, r)) move(s, mine(r), id); } dirty = true; Dresser.options(p, liveOrVirtual(id)); }
			case 1 -> {
				if (!out(s, r) && !id.equals(at(mine(r)))) move(s, mine(r), id); else if (out(s, r)) { data.at.put(mine(r), id); dirty = true; }
				if (out(s, r)) for (String q : new String[] { "scoreboard players operation #me bm.pid = @s bm.pid", "function bm:" + i.home() }) s.getCommands().performPrefixedCommand(src, "execute as " + p.getStringUUID() + " at @s run " + q);
				else p.sendOverlayMessage(Component.literal(i.name() + " is on the way.").withColor(i.color()));
				if (l != null) l.retry = Math.min(l.retry, Life.now + 30);
			}
			case 2 -> { if (l != null && l.host != null && l.scan != null && !l.scan.stands.isEmpty()) {
				BlockPos b = new BlockPos(r.x, r.y, r.z), at = l.scan.stands.get(0);
				for (BlockPos q : l.scan.stands) if (q.distSqr(b) < at.distSqr(b)) at = q;
				bring(l); l.host.teleportTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5); l.nextAct = Life.now + 100;
				Life.S st = Life.STATES.get(l.host); if (st != null) { st.lookId = p.getId(); st.lookUntil = Life.now + 100; }
			} }
			case 8 -> { if (l != null) { Quiet.press(p, l); Dresser.options(p, l); } }
			case 21 -> { if (l != null && r.key.equals("ava")) { Footwear.out(r.owner, !Footwear.out(r.owner)); page(p, id, r); } }   // [feet]
			case 22 -> Week.another(p);
			case 25 -> { if (l != null && l.h != null && l.scan != null) Holidays.press(p, lv, l, 15); }
			case 23 -> { if (l != null && l.h != null && l.scan != null) Holidays.press(p, lv, l, 13); }
			case 24 -> { if (l != null && l.h != null) { l.h.shutIn = !l.h.shutIn; l.scanAt = -1000; dirty = true; Dresser.options(p, l); } }
			case 9 -> { if (l != null && l.h != null) { l.h.handsOff = !l.h.handsOff; dirty = true; Dresser.options(p, l); } }
			case 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20 -> { if (l != null && l.h != null && l.scan != null) Holidays.press(p, lv, l, c - CODE - 10); }
			case 4 -> { if (l != null && l.host != null) RoomDays.ask(p, l); }
			case 5, 6, 7 -> { if (l != null) RoomDays.stay(p, l, c - CODE - 5); }
			case 3 -> s.getCommands().performPrefixedCommand(src, "execute as " + p.getStringUUID() + " at @s run function bm:p119/plain/" + i.key());
			default -> {}
		}
		return true;
	}

	/** what you've dressed it in since it came out: changed for the same one in that (Handover), where it stands */
	private static Set<String> looksOf(Live l) {
		Set<String> o = new java.util.HashSet<>(); ServerPlayer p = Life.server.getPlayerList().getPlayer(UUID.fromString(l.r.owner));
		if (p != null) for (String t : p.entityTags()) if (t.startsWith("bm.pxo_") || t.equals("bm.emkw_o") && l.r.key.equals("emma") || t.equals("bm.cgplain") && l.r.key.equals("gem")) o.add(t);      // (cgplain: the Gem of Creativity's art skin, turned off)
		return o;
	}
	private static void looks(MinecraftServer s, Live l) {
		if (l.anchor == null || l.host == null || l.scan == null || Handover.holds(l)) return;
		if (Life.server.getPlayerList().getPlayer(UUID.fromString(l.r.owner)) != null) {
			Set<String> its = new java.util.HashSet<>(); for (String t : l.anchor.entityTags()) if (t.startsWith("bm.pxo_") || t.equals("bm.emkw_o")) its.add(t);
			Set<String> yours = looksOf(l); if (yours.contains("bm.emkw_o") != its.contains("bm.emkw_o") || yours.contains("bm.cgplain") != l.anchor.entityTags().contains("bm.cgplain") || yours.contains("bm.pxo_" + l.r.key) != its.contains("bm.pxo_" + l.r.key)) { Handover.again(l); return; }
		}
		var sb = s.getScoreboard();
		List<String> of = new ArrayList<>(Wardrobe.scores(l.r.key)); if (l.r.key.equals("lightbringer") && !of.contains("bm.lhform")) of.add("bm.lhform");
		for (String o : of) {
			var ob = sb.getObjective(o);
			if (ob == null) continue;
			var his = sb.getPlayerScoreInfo(ScoreHolder.forNameOnly(l.r.ownerName), ob); var its = sb.getPlayerScoreInfo(l.anchor, ob);
			if ((his == null ? 0 : his.value()) == (its == null ? 0 : its.value())) continue;
			Handover.again(l);
			return;
		}
	}

	private static net.minecraft.network.chat.MutableComponent tick(boolean on, String what) { return Component.literal((on ? "✔ " : "✘ ") + what).withColor(on ? 0x8AE08A : 0x909090); }
}
