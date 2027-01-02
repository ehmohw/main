package net.blackmarket.companion.life;

import net.blackmarket.companion.life.Rooms.Live;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.Cushion;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.entity.ShelfBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 3.7l: AT HOME. The owner: "Followers in rooms need more ways to talk, funny things to do, and activities they can partake in (such as loafing around, snacking, reading, sharpening weapons, letting out a fart when they
 * think no one is looking (lol), jumping jacks, push ups, dancing randomly)" / "If you give them a jukebox & some discs, they can play them. And they have favorites and dislikes" / "Followers may be seen visibly holding an
 * item if they're eating, reading, or having tea. Emma or Ava may pray at night by a window or bed, or by a golden cross if it's placed" / "If only one bed is available in a shared room, the followers may squabble over it.
 * Or, one may just fall asleep on the floor" / "Ensure the followers can actually sit on cushions, slabs, and stairs placed in their room. Any way they can visually open a chest" / "they can interact with shelves" /
 * "Follower's should prefer to have their own storage containers, and will get bothered by someone (even the player) trying to store their own items in it" / "Limit followers to visiting others to about 1-2 times a
 * day" / "they may sneakily snoop around or admire the room before politely leaving (unless they're a villain!)" / "Followers together may gossip, eat, have tea, book club, dance parties, exercise together, or tell stories".
 * Rooms does the rest of a resident's day and asks here first. Lines: room_life.txt. What's held is only a picture of the thing (Props).
 */
public final class RoomLife {
	private RoomLife() {}

	record Perch(BlockPos b, Vec3 at, float yaw) {}
	static final Set<String> WICKED = Set.of("kw", "demo", "count", "eggbert", "batty");
	private static int rnd(int n) { return Rooms.rnd(n); }
	private static boolean biped(Life.S st) { return st.r.kind.equals("biped") || st.r.kind.equals("robe"); }

	// ================================================================ the room, seen for this
	/** (Rooms.scan) slabs and stairs to sit on, jukeboxes, a golden cross */
	static void scan(ServerLevel lv, Rooms.Scan s, BlockPos p, BlockState st) {
		if (st.is(Blocks.JUKEBOX)) s.jukes.add(p);
		else if (st.is(Blocks.GOLD_BLOCK) && lv.getBlockState(p.above()).is(Blocks.GOLD_BLOCK) && lv.getBlockState(p.below()).is(Blocks.GOLD_BLOCK)
			&& (lv.getBlockState(p.east()).is(Blocks.GOLD_BLOCK) && lv.getBlockState(p.west()).is(Blocks.GOLD_BLOCK) || lv.getBlockState(p.north()).is(Blocks.GOLD_BLOCK) && lv.getBlockState(p.south()).is(Blocks.GOLD_BLOCK))) s.cross = p;
		if (st.getBlock() instanceof net.minecraft.world.level.block.IronBarsBlock && !st.is(Blocks.IRON_BARS) || BuiltInRegistries.BLOCK.getKey(st.getBlock()).getPath().endsWith("glass")) s.window = p;
		boolean slab = st.getBlock() instanceof SlabBlock && st.getValue(SlabBlock.TYPE) == SlabType.BOTTOM, stair = st.getBlock() instanceof StairBlock && st.getValue(StairBlock.HALF) == Half.BOTTOM;
		if (!slab && !stair || !s.cells.contains(p.above()) || !lv.getBlockState(p.above()).getCollisionShape(lv, p.above()).isEmpty() || s.perches.size() > 40) return;
		// Skip slabs/stairs holding an armor stand (display shelf) or without solid floor in front of the seat edge
		if (!lv.getEntitiesOfClass(net.minecraft.world.entity.decoration.ArmorStand.class, new net.minecraft.world.phys.AABB(p.above()).inflate(0.25), e -> !e.isRemoved()).isEmpty()) return;
		if (stair) {
			Direction out = st.getValue(StairBlock.FACING).getOpposite();
			BlockPos front = p.relative(out);
			if (lv.getBlockState(front).isCollisionShapeFullBlock(lv, front) || lv.getBlockState(front.below()).getCollisionShape(lv, front.below()).isEmpty()) return;
			s.perches.add(new Perch(p, new Vec3(p.getX() + 0.5 + out.getStepX() * 0.2, p.getY() + 0.5, p.getZ() + 0.5 + out.getStepZ() * 0.2), out.toYRot()));
		} else {
			// (a slab among slabs is a floor; one by itself's a seat)
			int same = 0; Direction out = null;
			for (Direction d : Direction.Plane.HORIZONTAL) {
				BlockState n = lv.getBlockState(p.relative(d));
				if (n.getBlock() instanceof SlabBlock) same++;
				else if (n.getCollisionShape(lv, p.relative(d)).isEmpty() && !lv.getBlockState(p.relative(d).below()).getCollisionShape(lv, p.relative(d).below()).isEmpty() && out == null) out = d;
			}
			if (same < 3 && out != null) s.perches.add(new Perch(p, new Vec3(p.getX() + 0.5 + out.getStepX() * 0.26, p.getY() + 0.5, p.getZ() + 0.5 + out.getStepZ() * 0.26), out.toYRot()));      // (near the edge, its legs over it)
		}
	}

	// ================================================================ what to do next
	private static final Map<String, String> BENT = Map.ofEntries(Map.entry("emma", "read read snack dance"), Map.entry("celi", "train fit read"), Map.entry("leo", "train train fit read"), Map.entry("cecil", "snack snack read dance tea"), Map.entry("kw", "read loaf train"),
		Map.entry("demo", "train snack read tea"), Map.entry("apo", "tea tea read loaf"), Map.entry("pearl", "snack dance fit"), Map.entry("tul", "train snack dance tea"), Map.entry("omega", "read loaf dance"), Map.entry("fishy", "tea read loaf"), Map.entry("dennis", "snack train tea fit"),
		Map.entry("pistachio", "tea tea train read"), Map.entry("ashur", "snack dance fit fit"), Map.entry("chef", "snack snack train tea"), Map.entry("neighbor", "dance dance tea read"), Map.entry("ava", "tea tea read snack"), Map.entry("pearlq", "snack tea dance train"),
		Map.entry("bloo", "loaf loaf loaf snack"), Map.entry("bender", "snack loaf dance fit"), Map.entry("bones", "snack fit loaf"), Map.entry("capshun", "read read read tea"), Map.entry("kettle", "tea tea dance snack"), Map.entry("henry", "loaf loaf loaf snack train"),
		Map.entry("nia", "dance train snack loaf"), Map.entry("lightbringer", "tea read loaf dance"), Map.entry("sovereign", "read tea fit"), Map.entry("glitch", "dance loaf snack"), Map.entry("gdoodle", "dance dance snack loaf"), Map.entry("gem", "train train dance read"),
		Map.entry("keeper", "tea train read"), Map.entry("vexis", "read tea train fit"), Map.entry("emerson", "read tea snack train"), Map.entry("axel", "snack snack dance dance fit"), Map.entry("gameboy", "dance dance loaf fit"), Map.entry("aristo", "tea read dance loaf"), Map.entry("axiom", "loaf train dance"), Map.entry("fract", "dance read loaf tea"), Map.entry("galax", "dance snack loaf dance"), Map.entry("patch", "dance snack loaf tea"), Map.entry("vivi", "tea dance read fit"), Map.entry("allie", "dance fit train snack"), Map.entry("zib", "train read snack dance tea"), Map.entry("steve", "snack loaf shelf train"));
	private static final String[] ALL = { "snack", "read", "tea", "fit", "dance", "loaf", "train" };

	/** pets, animals, and non-humanoids that shouldn't drink tea/coffee, brew, read books, play cards, or toss pillows */
	static boolean petLike(String key) {
		Roster.F f = Roster.get(key);
		if (f != null && (f.animal() || Set.of("quad", "fish", "bird").contains(f.kind))) return true;
		return Set.of("fract", "galax", "bender", "henry", "nia", "bones", "gdoodle", "gem", "glitch", "gameboy", "axiom").contains(key);
	}
	static boolean humanParty(String kind) { return kind.equals("game") || kind.equals("tea") || kind.equals("books"); }

	/** there's washing up to be done in here, whoever's it is */
	private static boolean dirty(Live l) {
		if (l.dishes > 0) return true;
		for (Live o : Rooms.LIVE.values()) if (o != l && o.dishes > 1 && o.host != null && l.scan.cells.contains(o.host.blockPosition())) return true;
		return false;
	}
	/** (Rooms.choose, once it's awake and not off to bed) true: it's found something */
	static boolean choose(ServerLevel lv, Live l, Life.S st, ServerPlayer near, boolean close) {
		if (!Dangers.has(l.r.key, "ac.snack")) return false;
		if (Zoomies.home(lv, l, st, near)) return true;
		boolean armed = Arms.armedAtHome(l);
		if (armed && Arms.requestPutDown(lv, l, st, near)) return true;
		if (!petLike(l.r.key) && !armed && dirty(l) && Life.chance(0.45) && Town.wash(lv, l)) return true;                              // (before anything else: with so much else to do, they stood about in the sink for days)
		if (petLike(l.r.key) && Life.chance(0.45)) {
			int roll = rnd(5);
			if (roll == 0 && nap(lv, l, st)) return true;                                                                      // sunbeam nap
			if (roll == 1 && l.scan.window != null && Outlook.gaze(lv, l, st, false)) return true;                             // window bird-watching
			if (roll == 2) {                                                                                                   // chasing dust motes
				Life.at(l.host, "particle minecraft:end_rod ~ ~0.9 ~ 0.35 0.25 0.35 0.01 6");
				Life.gesture(l.host, "cheer", 26, -1);
				return go(l, st, "loaf", null, Rooms.spot(l), 120);
			}
			if (roll == 3) {                                                                                                   // tail-chase spin
				float y0 = l.host.getYRot();
				for (int i = 1; i <= 4; i++) Duo.later(i * 6, () -> { if (l.host != null && l.host.isAlive()) { l.host.setYRot(l.host.getYRot() + 90f); l.host.setYBodyRot(l.host.getYRot()); } });
				Life.at(l.host, "particle minecraft:happy_villager ~ ~0.5 ~ 0.25 0.2 0.25 0.02 4");
				return go(l, st, "loaf", null, null, 80);
			}
			if (roll == 4) {                                                                                                   // bringing a stick/toy
				hold(l, "minecraft:stick", 160, "", false);
				Life.at(l.host, "particle minecraft:happy_villager ~ ~0.5 ~ 0.2 0.2 0.2 0.02 4");
				return go(l, st, "loaf", null, Rooms.spot(l), 140);
			}
		}
		String care = Care.choose(lv, l, st);
		if (care != null) { Care.did(lv, l, care); return care(l, st, care); }
		long day = Rooms.day(lv);
		if (Rooms.night(lv) && Dangers.has(l.r.key, "pr") && l.prayed != day && Life.chance(0.5)) {
			BlockPos b = l.scan.cross != null ? l.scan.cross : l.scan.window != null && Life.chance(0.6) ? l.scan.window : !l.scan.beds.isEmpty() ? l.scan.beds.get(0) : l.scan.window;
			if (b != null) { l.prayed = day; return go(l, st, "pray", b, nearest(l, b, l.scan.cross == b ? 2.4 : 1.4), 200); }
		}
		if (!armed && Holidays.todo(l) && Life.chance(0.35)) return go(l, st, "deck", null, Rooms.spot(l), 200);
		if (Temper.evil(l.r.key) && Life.chance(0.22) && Habits.may(l, "ac:evil")) return go(l, st, "evil", null, Rooms.spot(l), 200);      // (5.4: up to no good)
		if (!armed && Tidy.go(lv, l, st, false)) return true;
		if (l.scan.window != null && Outlook.gaze(lv, l, st, false)) return true;
		String own2 = armed ? null : Hobbies.choose(lv, l);
		if (!armed && Life.chance(0.16) && Habits.may(l, "ac:care cook") && Care.may(l, st, "cook") && care(l, st, "cook")) return true;
		if (own2 != null && (own2.equals("piece") || Habits.may(l, "ac:" + own2))) {
			if (own2.equals("memory")) { l.look = Hobbies.hung(l); return go(l, st, "memory", null, Hobbies.before(l, l.look), 200); }
			return go(l, st, own2, null, Rooms.spot(l), 160);
		}
		if (!armed && !petLike(l.r.key) && !l.scan.jukes.isEmpty() && Life.chance(0.22) && Habits.may(l, "ac:disc") && disc(lv, l, st)) return true;
		if (!l.h.pets.isEmpty() && Life.chance(0.16) && Habits.may(l, "ac:pet") && Pets.one(lv, l) instanceof net.minecraft.world.entity.Mob m) { l.pet = m; return go(l, st, "pet", null, nearest(l, m.blockPosition(), 1.3), 160); }
		if (!armed && !petLike(l.r.key) && Life.chance(0.08) && Habits.may(l, "ac:shelf")) for (BlockPos b : l.scan.boxes) if (lv.getBlockEntity(b) instanceof ShelfBlockEntity x && !x.isEmpty()) return go(l, st, "shelf", b, nearest(l, b, 1.3), 160);
		if (Life.chance(0.035) && Habits.may(l, "ac:fart") && (!close || !sees(near, l.host))) return go(l, st, "fart", null, null, 0);
		if (!armed && !petLike(l.r.key) && l.brewAt > 0 && Life.now >= l.brewAt) { l.brewAt = 0; if (Life.chance(0.75) && Brew.go(lv, l, st, null)) return true; }
		if (!armed && !petLike(l.r.key) && Life.chance(0.17) && Habits.may(l, "ac:brew") && Brew.go(lv, l, st, null)) return true;
		if (!petLike(l.r.key) && Life.chance(0.2) && Fiddle.go(lv, l, st, null)) return true;
		if (Life.chance(0.07) && Habits.may(l, "ac:nap") && nap(lv, l, st)) return true;
		if (!petLike(l.r.key) && !RoomDays.sick(l, lv)) for (String x : new String[] { "paint", "darts", "spar" }) if ((!armed || x.equals("spar")) && Life.chance(0.13) && Habits.may(l, "ac:" + x) && practice(lv, l, st, x)) return true;
		if (!Life.chance(0.62)) return false;
		String[] own = BENT.getOrDefault(l.r.key, "read snack loaf").split(" ");
		List<String> can = new ArrayList<>(List.of(ALL)); for (int i = 0; i < 2; i++) can.addAll(List.of(own));
		if (petLike(l.r.key)) can.removeIf(x -> x.equals("tea") || x.equals("read"));
		if (armed) can.removeIf(x -> x.equals("snack") || x.equals("read") || x.equals("tea"));
		if (RoomDays.sick(l, lv) || Quiet.why(l).equals("ill")) can.removeIf(x -> x.equals("fit") || x.equals("dance") || x.equals("train"));
		if (!Quiet.why(l).isEmpty()) can.removeIf(x -> x.equals("dance"));
		String mood = Ties.suits(l), a = mood != null && can.contains(mood) ? mood : Habits.pick(l, can, "ac:");
		if (a == null) return false;                                                             // (it's done all of that just lately)
		l.lastAct = a;
		return start(lv, l, st, a);
	}

	/** (/bmcompanion athome) */
	public static int now(ServerLevel lv, Vec3 at, String a) {
		int n = 0;
		for (Live l : List.copyOf(Rooms.LIVE.values())) {
			Life.S st = l.host == null ? null : Life.STATES.get(l.host);
			if (st == null || l.host.level() != lv || l.host.position().distanceTo(at) > 7 && !a.equals("visit") || l.scan == null) continue;
			Party p = party(l); if (p != null) over(p);
			if (l.visiting != null) { l.visitAt = -100000; continue; }
			if (!Set.of("mumble", "nightmare", "sleepwalk").contains(a)) Rooms.stop(l);
			boolean did = switch (a) {
				case "stop" -> true;
				case "treat", "belly", "sit", "fetch", "down", "roll", "dead" -> Tricks.choose(lv, List.copyOf(Rooms.LIVE.values()).stream().filter(x -> x.host != null && x.scan != null).toList(), a);
				case "mumble", "nightmare", "sleepwalk" -> Dreams.now(lv, l, st, a);
				case "write" -> { l.h.noteDay = -1; yield true; }
				case "visit" -> { l.h.calls = 0; Habits.forget(UUID.fromString(l.r.owner), l.r.key, "visit["); yield Life.chance(0.3) && Rooms.callOn(lv, l, st); }
				case "sick" -> { l.h.sickDay = Rooms.day(lv); l.moan = l.sneeze = 0; yield true; }
				case "snoop" -> { l.h.calls = 0; Live to = null; for (Live o : Rooms.LIVE.values()) if (o.host == null) to = o; yield to != null && Rooms.callOn(lv, l, st, null, to); }
				case "pet" -> { l.pet = Pets.one(lv, l); yield l.pet != null && go(l, st, "pet", null, nearest(l, l.pet.blockPosition(), 1.3), 160); }
				case "game" -> { l.nextParty = 0; force = game = true; gather(lv, l); force = game = false; yield PARTIES.containsKey(l.id); }
				case "hobby" -> { l.h.moved = true; if (l.h.hobbyStage < 3) l.h.hobbyDays = new int[] { 2, 5, 10 }[l.h.hobbyStage]; yield go(l, st, l.h.hobbyStage < 3 ? "piece" : "hobby", null, null, 0); }
				case "wall" -> { l.h.wallDay = -1; yield go(l, st, "wall", null, null, 0); }
				case "memory" -> { l.look = Hobbies.hung(l); yield l.look != null && go(l, st, "memory", null, Hobbies.before(l, l.look), 200); }
				case "over" -> { l.h.calls = 0; Habits.forget(UUID.fromString(l.r.owner), l.r.key, "visit["); l.force = true; yield Rooms.callOn(lv, l, st); }
				case "party" -> { l.nextParty = 0; force = true; gather(lv, l); force = false; yield PARTIES.containsKey(l.id); }
				case "evil" -> { if (!Temper.evil(l.r.key)) yield false; Villainy.turn(); yield go(l, st, "evil", null, Rooms.spot(l), 200); }
				case "window" -> Outlook.gaze(lv, l, st, true);
				case "tidy" -> Tidy.go(lv, l, st, true);
				case "deck" -> deck(l, st);
				case "expect" -> Welcome.expect(lv, l, st);
				case "disc" -> disc(lv, l, st);
				case "wash" -> Town.wash(lv, l);
				case "paint", "darts", "spar" -> practice(lv, l, st, a);
				case "nap" -> nap(lv, l, st);
				case "coffee", "potion" -> Brew.go(lv, l, st, a);
				case "jitters" -> Brew.over(l, st);
				case "ballet" -> { if (!l.r.key.equals("emma") && !l.r.key.equals("ava")) yield false; Reactions.ballet = true; Duo.later(300, () -> Reactions.ballet = false); yield start(lv, l, st, "dance"); }
				case "bedroll" -> Bedroll.preview(lv, l, st);
				case "sneeze", "cough", "snore" -> { if (a.equals("snore") && st.lying == 0) yield false; Unwell.now(st, a); yield true; }
				case "bell", "clock", "cake", "pot", "water", "ghast", "note", "golem", "statue", "egg", "press" -> Fiddle.go(lv, l, st, a);
				case "hair", "blush", "lotion", "cream", "teeth", "clean", "loo", "lift", "stretch", "yawn" -> Care.may(l, st, a) && care(l, st, a);
				case "pray" -> { BlockPos b = l.scan.cross != null ? l.scan.cross : l.scan.window != null ? l.scan.window : l.scan.beds.isEmpty() ? null : l.scan.beds.get(0); yield b != null && go(l, st, "pray", b, nearest(l, b, 1.4), 200); }
				case "shelf" -> { BlockPos b = l.scan.boxes.stream().filter(x -> lv.getBlockEntity(x) instanceof ShelfBlockEntity).findFirst().orElse(null); yield b != null && go(l, st, "shelf", b, nearest(l, b, 1.3), 160); }
				case "floor", "fart", "jacks", "pushup" -> go(l, st, a, null, null, 0);
				default -> start(lv, l, st, a);
			};
			if (did) n++;
		}
		return n;
	}
	private static boolean force;

	/** (Fiddle) over to something in the room. (Up on a wall, or on a table: from the floor by it) */
	static boolean over(Live l, Life.S st, String what, BlockPos at) {
		Vec3 to = side(l, at, 0);
		if (to == null) { BlockPos best = null; double bd = 1.75 * 1.75; for (BlockPos s : l.scan.stands) { double x = s.getX() - at.getX(), z = s.getZ() - at.getZ(), d = x * x + z * z; if (d < bd && Math.abs(s.getY() - at.getY()) <= 2) { bd = d; best = s; } } to = best == null ? null : Vec3.atBottomCenterOf(best); }
		return to != null && go(l, st, what, at, to, 200);
	}
	/** (Brew) out like a light, where it stands */
	static void flop(Live l, Life.S st) { go(l, st, "crash", null, null, 0); }
	/** the owner: "followers should be able to lounge or nap on their beds during the day". (The small ones: on a cushion or a wool slab) */
	static boolean nap(ServerLevel lv, Live l, Life.S st) {
		if (Rooms.night(lv) || Town.abed(lv, l) || Life.now < l.awake || st.lying != 0) return false;
		if (Nests.toBed(lv, l, st, "ac:nap")) { l.acUntil = 0; l.acStep = 0; l.tries = 0; return true; }
		if (Set.of("float", "fish", "serpent", "table").contains(st.r.kind)) return false;
		for (BlockPos b : l.scan.beds) {
			boolean used = lv.getBlockState(b).getValue(net.minecraft.world.level.block.BedBlock.OCCUPIED);
			for (Live o : Rooms.LIVE.values()) used |= o != l && b.equals(o.at);
			if (!used) return go(l, st, "nap", b, by(l, b), 240);
		}
		return false;
	}

	/** (Practice) over to a banner, a target or an armor stand, if there's one */
	static boolean practice(ServerLevel lv, Live l, Life.S st, String what) { Practice.Plan p = l.scan == null || st.lying != 0 ? null : Practice.find(lv, l, st, what); return p != null && go(l, st, what, p.at(), p.stand(), 240); }

	/** (Care) over to somewhere there's room, and at it */
	static boolean care(Live l, Life.S st, String what) {
		if (petLike(l.r.key) && !what.equals("stretch") && !what.equals("yawn")) return false;
		BlockPos c = !(l.host.level() instanceof ServerLevel lv) ? null : what.equals("clean") ? Town.sink(lv, l) : what.equals("loo") ? Town.loo(lv, l) : what.equals("cook") ? Town.stove(lv, l) : null;
		if (what.equals("teeth")) c = l.host.level() instanceof ServerLevel w && Life.now >= l.noSink ? Town.sink(w, l) : null;      // (at the sink, if there's one; anywhere, with a cup, if there isn't)
		if (what.equals("teeth") && c != null && Town.free(l, c)) return go(l, st, "care teeth", c, by(l, c), 240);
		if (what.equals("clean") || what.equals("loo") || what.equals("cook")) return c != null && Town.free(l, c) && go(l, st, "care " + what, c, by(l, c), 240);
		return go(l, st, "care " + what, null, Rooms.spot(l), 200);
	}
	private static final Map<Live, Lounge.Spot> SPOTS = new java.util.WeakHashMap<>();
	/** on its back with its feet up on something, or on its front with a book */
	static boolean lounge(ServerLevel lv, Live l, Life.S st, boolean book) {
		if (l.scan == null || l.visiting != null || party(l) != null) return false;
		Lounge.Spot s = book ? Lounge.prone(lv, st, l.scan.stands) : Lounge.up(lv, st, l.scan.stands);
		if (s == null) return false;
		SPOTS.put(l, s); l.perch = null; l.cushion = null;
		if (book) Habits.did(l, "ac:read");
		return go(l, st, book ? "prone" : "lounge", null, s.at(), 200);
	}

	/** (3.8d) a shelf with something on it to read, that it can stand at. The owner: "haven't seen Emma interact with chiseled bookshelves ever". A chiseled one first: you can see its books */
	private static BlockPos books(ServerLevel lv, Live l) {
		List<BlockPos> best = new ArrayList<>(), rest = new ArrayList<>();
		for (BlockPos c : l.scan.stands) for (Direction d : Direction.Plane.HORIZONTAL) for (int up = 0; up < 2; up++) {
			BlockPos b = c.relative(d).above(up); var s = lv.getBlockState(b);
			if (s.is(Blocks.BOOKSHELF)) rest.add(b);
			else if (s.getBlock() instanceof net.minecraft.world.level.block.ChiseledBookShelfBlock && s.getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING) == d.getOpposite() && net.minecraft.world.level.block.ChiseledBookShelfBlock.SLOT_OCCUPIED_PROPERTIES.stream().anyMatch(s::getValue)) best.add(b);
		}
		List<BlockPos> from = best.isEmpty() ? rest : best; return from.isEmpty() ? null : from.get(rnd(from.size())).immutable();
	}
	/** a book down off it (a picture of one: nothing's taken out of yours), read there, and back it goes */
	private static int browse(ServerLevel lv, Live l, Life.S st, ServerPlayer near, boolean close) {
		TamableAnimal f = l.host; BlockPos at = l.at; float yaw = Care.toward(f.position(), Vec3.atCenterOf(at));
		Life.hold(st, yaw, 480); Life.gesture(f, "point", 26, -1);
		String snd = "playsound minecraft:block.chiseled_bookshelf.%s neutral @a[distance=..12] ~ ~ ~ 0.9 1";
		Duo.later(20, () -> {
			if (l.host != f || f.isRemoved() || !l.task.equals("ac:read")) return;
			Life.at(f, String.format(snd, "pickup")); Care.holds(st, "book", l.r.key.equals("celi") || l.r.key.equals("emma") ? "minecraft:enchanted_book" : "minecraft:book", yaw, 420); say(l, near, close, "ac.read", 0.55);
		});
		Duo.later(446, () -> { if (l.host == f && !f.isRemoved() && l.task.equals("ac:read")) { Life.gesture(f, "point", 26, -1); Life.at(f, String.format(snd, "insert")); } });
		return 474;
	}
	private static boolean start(ServerLevel lv, Live l, Life.S st, String a) {
		if (petLike(l.r.key) && (a.equals("tea") || a.equals("read"))) return false;
		l.perch = null; l.cushion = null;
		if (a.equals("loaf") && Life.chance(0.55) && Habits.may(l, "ac:lounge") && lounge(lv, l, st, false)) return true;
		if (a.equals("read") && Life.chance(0.45) && Habits.may(l, "ac:prone") && Lounge.reads(st) && lounge(lv, l, st, true)) return true;
		if (a.equals("read") && biped(st) && Life.chance(0.65) && books(lv, l) instanceof BlockPos b) return go(l, st, a, b, nearest(l, b, 1.3), 200);
		if (Set.of("read", "tea", "snack", "loaf").contains(a) && Life.chance(0.75)) {
			TamableAnimal f = l.host;
			if (!Set.of("float", "fish", "serpent", "table").contains(st.r.kind)) {
				if (a.equals("loaf") || !biped(st) || !Care.can(st)) for (Cushion c : lv.getEntitiesOfClass(Cushion.class, f.getBoundingBox().inflate(14, 4, 14), x -> x.isAlive() && x.getPassengers().isEmpty())) if (l.scan.cells.contains(c.blockPosition())) { l.cushion = c; return go(l, st, a, null, c.position(), 200); }
				List<Perch> free = new ArrayList<>(l.scan.perches);
				free.removeIf(p -> taken(l, p));
				if (!free.isEmpty()) { l.perch = free.get(rnd(free.size())); return go(l, st, a, null, l.perch.at, 200); }
			}
		}
		return go(l, st, a, null, Life.chance(0.5) ? Rooms.spot(l) : null, 160);
	}

	private static boolean taken(Live l, Perch p) { for (Live o : Rooms.LIVE.values()) if (o != l && (p.equals(o.perch) || o.host != null && o.host.position().distanceToSqr(p.at) < 0.7)) return true; return false; }

	/** (Town) over to the sink */
	static boolean wash(Live l, Life.S st, BlockPos b) { return go(l, st, "wash", b, by(l, b), 200); }
	/** right in front of it, on the side it's come from (never across the top of it) */
	private static Vec3 by(Live l, BlockPos b) { return side(l, b, 0); }
	/** (n: the first choice, the next, ...) the sides of it there's room at: the ones it can walk to first, and of those the nearest. (null: there's no more of them) */
	static Vec3 beside(Live l, BlockPos b) { return side(l, b, 0); }
	private static Vec3 side(Live l, BlockPos b, int n) {
		record Side(Vec3 at, boolean way, double far) {}
		List<Side> all = new ArrayList<>();
		for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) for (int dy = 0; dy >= -1; dy--) {
			BlockPos q = b.relative(d).above(dy);
			if (!l.scan.stands.contains(q)) continue;
			var path = l.host.getNavigation().createPath(q, 0);
			all.add(new Side(Vec3.atBottomCenterOf(q), l.host.blockPosition().equals(q) || path != null && path.canReach(), l.host.position().distanceToSqr(Vec3.atBottomCenterOf(q))));
		}
		all.sort(java.util.Comparator.comparing((Side s) -> !s.way).thenComparingDouble(Side::far));
		return n < all.size() ? all.get(n).at : null;
	}
	/** what's done AT something: the sink, the stove. The owner: "follower is doing dishes quite a ways away from the cauldron" (it hadn't got there in time, and did them where it was) */
	private static final Set<String> THERE = Set.of("wash", "cook", "care clean", "care loo", "care cook", "care teeth", "nap");
	private static final Set<String> EXACT = Set.of("window", "paint", "darts", "spar", "read", "tea", "snack");
	/** not there: round to another side of it, twice; or it isn't done at all, and not tried again for a while. True: not yet */
	private static boolean short_(Live l, Life.S st, String a) {
		boolean fd = a.startsWith("fd ") || a.equals("brew");
		if (!THERE.contains(a) && !fd || l.at == null || Math.hypot(l.host.getX() - l.at.getX() - 0.5, l.host.getZ() - l.at.getZ() - 0.5) < (fd ? 2.4 : 1.6) && Math.abs(l.host.getY() - l.at.getY()) < 2.2) return false;
		Vec3 to = l.tries < 2 ? side(l, l.at, l.tries) : null;
		if (l.tries++ < 2 && to == null) to = side(l, l.at, 0);
		if (to == null) { if (!fd) l.noSink = Life.now + 3000; Rooms.stop(l); return true; }
		l.taskUntil = Life.now + 200; Life.go(st, to, 0.35, 0.7);
		return true;
	}
	/** ...and there it stays (with the walk over, it'd be drawn off after its stand) */
	private static void plant(Live l, Life.S st) { Vec3 v = by(l, l.at); if (v != null && Math.hypot(v.x - l.host.getX(), v.z - l.host.getZ()) < 1.6) Life.go(st, v, 0, 0.5); }
	/** (Town) over to the stove */
	static boolean cook(Live l, Life.S st, BlockPos b) { return go(l, st, "cook", b, by(l, b), 200); }
	private static boolean go(Live l, Life.S st, String what, BlockPos at, Vec3 to, int ticks) {
		Rooms.task(l, st, "ac:" + what, at, to, ticks);
		if (to == null) st.arrived = true;
		l.acUntil = 0; l.acStep = 0; l.tries = 0; l.nearAt = 0;
		if (to != null && (THERE.contains(what) || EXACT.contains(what))) st.moveDist = 0.13;            // (right there, on its own feet)
		return true;
	}

	/** (Outlook, Tidy, Welcome) */
	static boolean window(Live l, Life.S st, BlockPos glass, Vec3 stand) { return go(l, st, "window", glass, stand, 200); }
	static void stars(Live l, Life.S st, Vec3 at) { go(l, st, "stars", null, at, 1000); st.moveDist = 0.5; }
	static void outside(Live l, Life.S st, Vec3 at) { go(l, st, "outside", null, at, 1000); st.moveDist = 0.4; }      // (Outside)
	static boolean tidy(Live l, Life.S st, Vec3 to) { return go(l, st, "tidy", null, to, 200); }
	static boolean expect(Live l, Life.S st, BlockPos b) { return go(l, st, "expect", b, Vec3.atBottomCenterOf(b), 200); }
	static boolean deck(Live l, Life.S st) { return Holidays.todo(l) && go(l, st, "deck", null, null, 0); }
	static void down(Live l) { floor(l, Life.STATES.get(l.host)); }
	static void toWindow(Live l, Life.S st) { go(l, st, "rain", l.scan.window, nearest(l, l.scan.window, 1.2), 160); }
	static void stay(Live l, Life.S st, Vec3 to) { go(l, st, "stay", null, to, 160); st.moveDist = 1.3; }

	private static Vec3 nearest(Live l, BlockPos b, double off) {
		BlockPos best = null; double bd = 1e9;
		for (BlockPos s : l.scan.stands) { double d = Math.abs(Math.sqrt(s.distSqr(new BlockPos(b.getX(), s.getY(), b.getZ()))) - off) + Math.abs(s.getY() - b.getY()) * 0.3; if (d < bd) { bd = d; best = s; } }
		return best == null ? null : Vec3.atBottomCenterOf(best);
	}

	/** is it in front of p, more or less? */
	private static boolean sees(ServerPlayer p, TamableAnimal f) { Vec3 d = f.position().subtract(p.position()); return d.length() < 24 && d.normalize().dot(p.getLookAngle()) > 0.35; }

	// ================================================================ doing it
	/** (Rooms.doing) an "ac:" task: true while it's at it */
	static boolean doing(ServerLevel lv, Live l, Life.S st, ServerPlayer near, boolean close) {
		TamableAnimal f = l.host;
		String a = l.task.substring(3);
		if (a.equals("tidy")) return Tidy.doing(lv, l, st, near, close);
		if (l.acUntil == 0) {
			boolean by = l.perch != null && Math.hypot(f.getX() - l.perch.at.x, f.getZ() - l.perch.at.z) < 1 && Math.abs(f.getY() - l.perch.at.y) < 1.2;
			if (a.equals("stay") && f.level().getPlayerByUUID(l.with) instanceof ServerPlayer w && w.distanceTo(f) < 2.4) by = true;
			// (stopped a hair short of the very spot: that's there)
			// (but not till it's stood there a while: it's on its last steps, and begun from there it slid the rest of the way with its hands full)
			if (st.moveTo != null && f.getNavigation().isDone() && Math.hypot(f.getX() - st.moveTo.x, f.getZ() - st.moveTo.z) < 1.1 && Math.abs(f.getY() - st.moveTo.y) < 1.2) { if (l.nearAt == 0) l.nearAt = Life.now; by |= Life.now - l.nearAt > 45; } else l.nearAt = 0;
			if (!st.arrived && !by && Life.now < l.taskUntil) return true;
			if (short_(l, st, a)) return true;
			st.moveTo = null; st.moveToE = null; f.getNavigation().stop();
			int t = begin(lv, l, st, near, close, a);
			if (t <= 0) { Rooms.stop(l); return true; }
			l.acUntil = Life.now + t; l.acStep = 0; st.actUntil = 0;
			if ((STILL.contains(a) || a.startsWith("fd ") || a.equals("brew")) && !l.sat && !Lounge.on(st)) {
				Vec3 to = a.equals("memory") && l.look != null ? l.look.position() : l.at != null ? Vec3.atCenterOf(l.at) : null;
				var b = Seat.part(f, "body");
				Life.hold(st, to != null ? Care.toward(f.position(), to) : b != null ? b.getYRot() : f.yBodyRot, t);
			}
			return true;
		}
		if (Life.now >= l.acUntil || f.hurtTime > 0) { end(lv, l, st, a); Rooms.stop(l); return true; }
		l.acStep++;
		during(lv, l, st, near, close, a);
		return true;
	}

	/** what's done standing still, turned to it (or whichever way it was) */
	private static final Set<String> STILL = Set.of("window", "snack", "read", "tea", "fit", "jacks", "pushup", "train", "pray", "shelf", "rain", "wash", "cook", "hobby", "wall", "memory", "disc", "undisc", "spar");

	private static int begin(ServerLevel lv, Live l, Life.S st, ServerPlayer near, boolean close, String a) {
		TamableAnimal f = l.host;
		if (a.startsWith("fd ")) return Fiddle.begin(lv, l, st, near, close);
		if (a.equals("brew")) return Brew.begin(lv, l, st, near, close);
		if (a.equals("evil")) return Villainy.begin(lv, l, st, near, close);
		if (a.equals("crash")) { Life.lie(st, biped(st) ? 1 : 2); return 1300; }
		if (a.equals("nap")) {
			int t = 900 + rnd(700);
			if (l.nest != null) { if (!Nests.there(lv, l)) return 0; Nests.settle(l, st); }
			else {
				var b = lv.getBlockState(l.at);
				if (!(b.getBlock() instanceof net.minecraft.world.level.block.BedBlock) || b.getValue(net.minecraft.world.level.block.BedBlock.OCCUPIED)) return 0;
				if (Life.chance(0.55) && Lounge.bed(lv, st, l.at) instanceof Lounge.Spot s && Lounge.begin(st, s, t + 10)) Life.face(f, st.r, "happy", 300);
				else { st.bedPos = l.at; Idle.settleOnBed(lv, st, b); }
			}
			say(l, near, close, "ac.loaf", 0.5);
			return t;
		}
		if (a.startsWith("care ")) {
			boolean wet = a.equals("care clean") || a.equals("care loo") || a.equals("care cook");                              // (at something)
			if (a.equals("care teeth") && l.at != null) wet = true;
			else if (wet && (l.at == null || (a.equals("care cook") ? Town.stove(lv, l) : a.equals("care loo") ? Town.loo(lv, l) : Town.sink(lv, l)) == null)) return 0;
			if (wet && f.position().distanceTo(Vec3.atCenterOf(l.at)) > 2.6) return 0;                            // (it couldn't get to it)
			int n = Care.begin(st, a.substring(5), wet ? l.at : null);
			if (a.equals("care loo")) return n;                                                                   // (nothing said: what they say of a wash is about soap and faces)
			if (n > 0 && a.equals("care cream")) { if (close && Life.chance(0.6) && Chatter.quiet(near)) Words.say(near, f, Barefoot.word(l.r.key, "sh.cream"), Chatter.Kind.ANSWER, "", ""); return n; }   // [feet]
			if (n > 0) say(l, near, close, "sc." + a.substring(5), 0.6);
			return n;
		}
		if (a.equals("window")) return Outlook.begin(lv, l, st, near, close);
		if (a.equals("stars")) return Outlook.begin(l, st);
		if (a.equals("outside")) return Outside.begin(l, st);
		if (a.equals("tidy")) return Tidy.begin(l, st, near, close);
		if (a.equals("deck")) return Holidays.deck(lv, l, st, near, close);
		if (a.equals("expect")) { if (l.at == null || f.position().distanceTo(Vec3.atCenterOf(l.at)) > 2.5) return 0; if (petLike(l.r.key)) { Life.gesture(f, st.r.animal() ? "playbow" : "hop", 34, -1); return 40; } if (!Care.holds(st, "dish", "bm:coffee_mug", Care.facing(st), 44)) Life.gesture(f, "scribble", 40, -1); return 50; }
		if (a.equals("read") && l.at != null) return browse(lv, l, st, near, close);
		// (on its step with something in its hands: sat down our way, with a hold on it)
		String in = switch (a) { case "tea" -> "cup bm:tea_cup 304"; case "snack" -> "bite minecraft:" + Away.FOOD.getOrDefault(l.r.key, "bread") + " 184"; case "read" -> "book minecraft:" + (l.r.key.equals("celi") || l.r.key.equals("emma") ? "enchanted_book" : "book") + " 424"; default -> null; };
		if (in != null && l.cushion == null && l.perch != null && biped(st) && Care.can(st) && f.position().distanceTo(l.perch.at) <= 2.6 && !taken(l, l.perch)) {
			String[] w = in.split(" "); int t = Integer.parseInt(w[2]);
			f.teleportTo(l.perch.at.x, l.perch.at.y, l.perch.at.z); f.setYRot(l.perch.yaw); f.setYHeadRot(l.perch.yaw); f.setYBodyRot(l.perch.yaw);
			if (Care.holds(st, w[0], w[1], l.perch.yaw, t, true)) { say(l, near, close, "ac." + a, 0.55); return t; }
		}
		boolean sat = sit(l, st);
		switch (a) {
			case "snack" -> { if (!sat && Care.holds(st, "bite", "minecraft:" + Away.FOOD.getOrDefault(l.r.key, "bread"), Care.facing(st), 184)) { say(l, near, close, "ac.snack", 0.55); return 184; } hold(l, "minecraft:" + Away.FOOD.getOrDefault(l.r.key, "bread"), 180, "sip", sat); if (biped(st)) Life.gesture(f, "sip", 172, -1); say(l, near, close, "ac.snack", 0.55); return 180; }
			case "read" -> { if (!sat && Care.holds(st, "book", l.r.key.equals("celi") || l.r.key.equals("emma") ? "minecraft:enchanted_book" : "minecraft:book", Care.facing(st), 424)) { say(l, near, close, "ac.read", 0.55); return 424; } hold(l, l.r.key.equals("celi") || l.r.key.equals("emma") ? "minecraft:enchanted_book" : "minecraft:book", 420, "", sat); if (biped(st)) Life.gesture(f, "read", 412, -1); say(l, near, close, "ac.read", 0.55); return 420; }
			case "tea" -> { if (!sat && Care.holds(st, "cup", "bm:tea_cup", Care.facing(st), 304)) { say(l, near, close, "ac.tea", 0.55); return 304; } hold(l, "bm:tea_cup", 300, "sip", sat); if (biped(st)) Life.gesture(f, "sip", 292, -1); say(l, near, close, "ac.tea", 0.55); return 300; }
			case "fit", "jacks", "pushup" -> {
				if (a.equals("fit") && Life.chance(0.55) && Care.may(l, st, "lift")) { int n = Care.begin(st, "lift", null); if (n > 0) { say(l, near, close, "sc.lift", 0.7); return n; } }
				 Life.gesture(f, biped(st) ? !a.equals("fit") ? a : Life.chance(0.5) ? "jacks" : "pushup" : st.r.animal() ? "playbow" : "hop", biped(st) ? 200 : 40, -1); say(l, near, close, "ac.fit", 0.6); return 200; }
			case "dance" -> { String how = Reactions.danceStyle(l.r.key); if (how.equals(Reactions.BALLET)) { Life.gesture(f, how, SitPose.BALLET, -1); Life.face(f, st.r, "happy", SitPose.BALLET); if (!l.quiet) say(l, near, close, "ac.ballet", 0.7); l.quiet = false; return SitPose.BALLET; } Life.gesture(f, how, 170, -1); Life.face(f, st.r, "happy", 170); if (!l.quiet) say(l, near, close, "ac.dance", 0.6); l.quiet = false; return 170; }
			case "loaf" -> { if (!sat) floor(l, st); Life.face(f, st.r, "sleepy", 300); say(l, near, close, "ac.loaf", 0.5); return 360; }
			case "lounge" -> { if (!Lounge.begin(st, SPOTS.get(l), 620)) return 0; Life.face(f, st.r, "happy", 300); say(l, near, close, "ac.loaf", 0.5); return 600; }
			case "prone" -> { if (!Lounge.begin(st, SPOTS.get(l), 620)) return 0; if (l.prop != null && !l.prop.done) l.prop.discard(); l.prop = Lounge.book(st, 610); say(l, near, close, "ac.read", 0.55); return 600; }
			case "train" -> { Life.gesture(f, "scribble", 40, -1); say(l, near, close, "ac.train", 0.55); return 180; }
			case "fart" -> {
				Life.at(f, "playsound minecraft:block.slime_block.fall neutral @a[distance=..14] ~ ~ ~ 0.8 0.5");
				Life.at(f, "playsound minecraft:entity.llama.spit neutral @a[distance=..14] ~ ~ ~ 0.35 0.5");
				Life.at(f, "execute rotated as @s positioned ^ ^0.45 ^-0.35 run particle minecraft:dust{color:[0.62,0.72,0.3],scale:0.9} ~ ~ ~ 0.1 0.08 0.1 0 5");
				Life.face(f, st.r, "surprised", 60);
				if (!Life.busy(st)) Life.gesture(f, "flinch", 12, -1);
				return 60;
			}
			case "pray" -> {
				if (l.at != null) face(f, Vec3.atCenterOf(l.at));
				if (biped(st)) Life.gesture(f, "pray", 232, -1);
				Life.face(f, st.r, "asleep", 230);
				say(l, near, close, "pr", 0.9);
				return 240;
			}
			case "shelf" -> { face(f, Vec3.atCenterOf(l.at)); Life.gesture(f, "tilt", 40, -1); Life.face(f, st.r, "happy", 100); say(l, near, close, "sh.ad", 0.6); return 80; }
			case "pet" -> {
				if (l.pet == null || !l.pet.isAlive() || l.pet.distanceTo(f) > 5) return 0;
				face(f, l.pet.position()); st.lookId = l.pet.getId(); st.lookUntil = Life.now + 100;
				Life.gesture(f, biped(st) ? "scribble" : "sniff", 50, l.pet.getId()); Life.face(f, st.r, "happy", 100);
				if (!(l.pet instanceof net.minecraft.world.entity.monster.Enemy)) Life.particles(l.pet, "minecraft:heart", 2);
				String n = l.h.pets.get(l.pet.getUUID().toString()), line = Dangers.word(l.r.key, "pt.day");
				if (n != null && line != null && close && Life.chance(0.6) && Chatter.quiet(near)) Words.say(near, f, line.replace("{name}", n), Chatter.Kind.ANSWER, "", "");
				return 100;
			}
			case "stay" -> {
				if (!sat) floor(l, st);
				int t = RoomDays.begin(lv, l, st);
				if (t > 0 && l.how.equals("st.snack")) hold(l, "minecraft:" + Away.FOOD.getOrDefault(l.r.key, "bread"), t, "sip", true);
				return t;
			}
			case "rain" -> { if (l.at != null) face(f, Vec3.atCenterOf(l.at)); say(l, near, close, "dy.rain", 1); return 160; }
			case "wash" -> { if (l.at == null || Town.sink(lv, l) == null) return 0; face(f, Vec3.atCenterOf(l.at)); if (!Care.holds(st, "dish", "minecraft:bowl", Care.toward(f.position(), Vec3.atCenterOf(l.at)), 304)) { plant(l, st); hold(l, "minecraft:bowl", 290, "", false); Life.gesture(f, "scribble", 60, -1); } if (close) RoomDays.owe(near, f, l.r.key, "ry.wash", ""); return 300; }
			case "cook" -> { if (l.at != null) face(f, Vec3.atCenterOf(l.at)); if (!Care.holds(st, "dish", Town.dish(l.r.key), l.at == null ? Care.facing(st) : Care.toward(f.position(), Vec3.atCenterOf(l.at)), 244)) { if (l.at != null) plant(l, st); hold(l, Town.dish(l.r.key), 230, "", false); Life.gesture(f, "scribble", 60, -1); } return 240; }
			case "hobby" -> { if (sat || !Care.holds(st, "craft", Hobbies.look(l), Care.facing(st), 304)) { hold(l, Hobbies.look(l), 300, "", sat); Life.gesture(f, "scribble", 60, -1); } say(l, near, close, "hb.do", 0.7); return 300; }
			case "paint", "darts", "spar" -> {
				Practice.Plan p = Practice.PLANS.get(l); int t = a.equals("paint") ? 460 : a.equals("darts") ? 6 * net.blackmarket.companion.life.SitPose.THROW + 20 : 4 * net.blackmarket.companion.life.SitPose.BOUT;
				if (p == null || p.stand().distanceTo(f.position()) > 1.7 || p.foe() != null && !p.foe().isAlive()) return 0;
				if (!Care.practice(st, a, p, t) && !a.equals("spar")) return 0;                      // (no arms: it goes for it its own way. during)
				if (a.equals("paint")) { if (!(lv.getBlockState(p.at()).getBlock() instanceof net.minecraft.world.level.block.AbstractBannerBlock)) Smudge.easel(lv, st, p.goal().add(0, -1, 0), p.stand()); else if (Life.chance(0.5)) Duo.later(240, () -> { if (!st.f.isRemoved() && Care.on(st)) Smudge.get(st, "paint"); }); }
				say(l, near, close, a.equals("paint") ? "pn.do" : a.equals("darts") ? "tg.do" : "sp.do", 0.75);
				return t;
			}
			case "piece" -> { return Hobbies.finish(lv, l, near, close) ? 80 : 0; }
			case "wall" -> { if (!Hobbies.hang(lv, l, near, close)) return 0; Life.gesture(f, "point", 30, -1); Life.at(f, "playsound minecraft:entity.item_frame.add_item neutral @a[distance=..12] ~ ~ ~ 0.8 1"); return 80; }
			case "memory" -> { if (l.look == null || !l.look.isAlive()) return 0; face(f, l.look.position()); f.getLookControl().setLookAt(l.look); Life.gesture(f, "tilt", 40, -1); Life.face(f, st.r, "happy", 120); Hobbies.remember(lv, l, l.look, near, close); return 120; }
			case "disc" -> { return play(lv, l, st, near, close) ? 60 : 0; }
			case "undisc" -> { eject(lv, l, l.at); Life.gesture(f, "scribble", 24, -1); return 40; }
			case "floor" -> { Life.lie(st, biped(st) ? 1 : 2); say(l, near, close, "bd.floor", 0.8); return 24000; }
			default -> { return 0; }
		}
	}

	private static void during(ServerLevel lv, Live l, Life.S st, ServerPlayer near, boolean close, String a) {
		TamableAnimal f = l.host;
		int k = l.acStep;                                                                         // (seconds in)
		if (a.equals("window")) { Outlook.during(l, st, k); return; }
		if (a.equals("stars")) { if (!Outlook.during(lv, l, st, k)) l.acUntil = Life.now; return; }
		if (a.equals("outside")) { if (!Outside.during(lv, l, st, k)) { l.acUntil = Life.now; l.homing = true; } return; }
		if (a.equals("tidy")) { Tidy.during(l, st, k); return; }
		if (a.equals("evil")) { if (!Villainy.during(lv, l, st, near, close, k)) l.acUntil = Life.now; return; }
		if (a.equals("brew")) { if (!Brew.during(lv, l, st, near, close, k)) l.acUntil = Life.now; return; }
		if (a.startsWith("fd ")) { if (!Fiddle.during(lv, l, st, k)) l.acUntil = Life.now; return; }
		if (a.equals("nap")) { if (Town.abed(lv, l) || (l.nest != null ? !Nests.there(lv, l) : !(lv.getBlockState(l.at).getBlock() instanceof net.minecraft.world.level.block.BedBlock)) || st.lying == 0 && !Lounge.on(st)) l.acUntil = Life.now; return; }
		// (a wave or a nod came in the middle of it: back to how it was holding itself)
		String pose = !biped(st) || Care.on(st) ? null : switch (a) { case "read" -> "read"; case "tea", "snack" -> "sip"; case "pray" -> "pray"; default -> null; };
		if (pose != null && Life.now >= st.gestureEnds && l.acUntil - Life.now > 30 && (l.prop == null || (Life.now - l.prop.t0) % 60 == 0)) Life.gesture(f, pose, l.acUntil - Life.now - 8, -1);
		if (!Lounge.on(st) && (k == 1 || k == 3) && l.prop != null && !l.prop.done) l.prop.off = hands(l);          // (sat down since)
		switch (a) {
			case "snack" -> { if (k % 2 == 0) { Life.at(f, "playsound minecraft:entity.generic.eat neutral @a[distance=..10] ~ ~ ~ 0.35 1.1"); Life.at(f, "particle minecraft:item{item:\"minecraft:" + Away.FOOD.getOrDefault(l.r.key, "bread") + "\"} ~ ~" + String.format(java.util.Locale.ROOT, "%.2f", f.getBbHeight() * 0.7) + " ~ 0.1 0.05 0.1 0.02 3"); } }
			case "read", "prone" -> { if (k % 5 == 3) Life.at(f, "playsound minecraft:item.book.page_turn neutral @a[distance=..10] ~ ~ ~ 0.5 1.0"); }
			case "tea" -> { if (k % 3 == 1 && !Care.on(st)) Life.at(f, "playsound minecraft:entity.generic.drink neutral @a[distance=..8] ~ ~ ~ 0.25 1.3"); }
			case "fit" -> { if (!biped(st) && k % 2 == 0) Life.gesture(f, st.r.animal() ? "playbow" : "hop", 36, -1); if (k == 8) Life.at(f, "particle minecraft:splash ~ ~1 ~ 0.2 0.1 0.2 0 4"); }
			case "train" -> { if (k % 2 == 1) { Life.at(f, "playsound minecraft:block.grindstone.use neutral @a[distance=..10] ~ ~ ~ 0.18 1.5"); Life.at(f, "execute rotated as @s positioned ^ ^0.8 ^0.5 run particle minecraft:crit ~ ~ ~ 0.1 0.1 0.1 0.1 3"); } if (k == 5 && !Life.busy(st)) Life.gesture(f, "lunge", 16, -1); }
			case "fart" -> { if (k == 1) { boolean here = near.distanceTo(f) < 11; if (here) { st.lookId = near.getId(); st.lookUntil = Life.now + 80; f.getLookControl().setLookAt(near, 40, 40); say(l, near, true, "ac.fart", 1); } } }
			case "hobby" -> { if (k % 4 == 3 && !Care.on(st)) Life.gesture(f, "scribble", 60, -1); }
			case "wash" -> { if (l.at != null) { face(f, Vec3.atCenterOf(l.at)); Life.at(f, String.format(java.util.Locale.ROOT, "particle minecraft:splash %.2f %.2f %.2f 0.18 0.02 0.18 0 5", l.at.getX() + 0.5, l.at.getY() + 1.0, l.at.getZ() + 0.5)); if (k % 2 == 0) Life.at(f, String.format(java.util.Locale.ROOT, "particle minecraft:bubble_pop %.2f %.2f %.2f 0.2 0.1 0.2 0.01 3", l.at.getX() + 0.5, l.at.getY() + 1.15, l.at.getZ() + 0.5)); } if (k % 3 == 0 && !Care.on(st)) Life.gesture(f, "scribble", 60, -1); if (k % 4 == 1) Life.at(f, "playsound minecraft:entity.generic.splash neutral @a[distance=..10] ~ ~ ~ 0.12 1.7"); }
			case "cook" -> { if (l.at != null) { face(f, Vec3.atCenterOf(l.at)); if (k % 2 == 0) Life.at(f, String.format(java.util.Locale.ROOT, "particle minecraft:campfire_cosy_smoke %.2f %.2f %.2f 0.1 0.05 0.1 0.004 1", l.at.getX() + 0.5, l.at.getY() + 1.1, l.at.getZ() + 0.5)); } if (k % 3 == 0 && !Care.on(st)) Life.gesture(f, "scribble", 60, -1); if (k % 4 == 1) Life.at(f, "playsound minecraft:block.smoker.smoke neutral @a[distance=..12] ~ ~ ~ 0.7 1"); }
			case "memory" -> { if (l.look != null) face(f, l.look.position()); }
			case "shelf" -> { if (k == 2) arrange(lv, l); }
			case "paint", "darts" -> { if (!Care.on(st)) l.acUntil = Life.now; }
			case "spar" -> { if (!Care.on(st) && Practice.PLANS.get(l) instanceof Practice.Plan p && p.foe() != null) { if (!p.foe().isAlive()) l.acUntil = Life.now; else if (k % 2 == 1) { Life.gesture(f, st.r.kind.equals("biped") ? "slap" : "lunge", 16, -1); Duo.later(7, () -> Practice.strike(st, p.foe(), k % 6 == 5)); } } }
			case "pray", "rain" -> { if (l.at != null) face(f, Vec3.atCenterOf(l.at)); }
			case "stay" -> { if (!RoomDays.during(lv, l, st)) l.acUntil = Life.now; }
			case "floor" -> { if (!Town.abed(lv, l) || Life.now < l.awake || st.lying == 0) l.acUntil = Life.now; }
			default -> {}
		}
	}

	private static void end(ServerLevel lv, Live l, Life.S st, String a) { if (a.equals("cook") && Life.now >= l.acUntil) Town.cooked(lv, l); if (a.equals("wash")) Town.washed(l); if (a.equals("snack") || a.equals("tea")) l.dishes++; if (Set.of("snack", "read", "prone", "tea", "hobby").contains(a) && Life.now >= l.acUntil) Tidy.drop(lv, l, st, a, false); if (a.equals("tidy") && Life.now >= l.acUntil) Tidy.done(lv, l, st); if (a.equals("expect") && l.at != null) Welcome.set(lv, l, l.at); if (a.equals("stars")) Welcome.did(l, "the stars"); unsit(l); if (a.equals("nap")) return; if (st.lying != 0) Life.end(st); Life.gesture(l.host, "stop", 0, -1); }

	/** (Rooms.stop) whatever stopped it: up, and nothing left in its hand */
	static void stopped(Live l) { Tidy.stopped(l); if (l.host != null && Life.STATES.get(l.host) instanceof Life.S lo) { Lounge.end(lo); Care.end(lo); Life.letGo(lo); } unsit(l); if (l.prop != null) { if (!l.prop.done) l.prop.discard(); l.prop = null; } l.acUntil = 0; }

	static void hold(Live l, String item, int ticks, String motion, boolean sat) {
		if (l.host == null || item == null || item.isEmpty()) return;
		if (l.prop != null && !l.prop.done) l.prop.discard();
		Life.S a = Life.STATES.get(l.host);
		if (a != null && a.r.animal() && !item.startsWith("bm:")) {
			l.prop = Props.mouth(a, item, ticks);
			if (l.prop != null) return;
		}
		// 4.2f: Bone-glue held items directly to the follower's real hand/claw bone (fixes Omega, Apo, Keeper, Pistachio, Glitch, Cecil, and all bipeds!)
		if (a != null && l.host.level() instanceof ServerLevel lv && (motion.isEmpty() || motion.equals("sip") || motion.equals("dangle"))) {
			if (!item.equals("bm:home_broom") && l.visiting == null && Arms.armedAtHome(l)) return;
			float worldScale = item.equals("bm:home_broom") ? 0.85f : item.startsWith("minecraft:book") || item.equals("minecraft:enchanted_book") ? 0.34f : item.startsWith("bm:home_present") ? 0.32f : 0.28f;
			float rx = item.equals("bm:home_broom") ? 18f : item.contains("book") ? 35f : item.equals("bm:coffee_mug") || item.equals("bm:tea_cup") || item.equals("bm:brew_flask") ? 0f : 12f;
			float upOff = item.equals("bm:coffee_mug") || item.equals("bm:tea_cup") ? 0.04f : 0.0f;
			float fwdOff = item.equals("bm:coffee_mug") || item.equals("bm:tea_cup") || item.equals("bm:brew_flask") ? 0.06f : 0.03f;
			Props.Prop glued = Barefoot.glueHandWorld(a, lv, false, Props.stack(item), worldScale, rx, upOff, fwdOff, ticks);
			if (glued != null) { l.prop = glued; return; }
		}
		l.prop = Props.held(l.host, item, ticks, motion, hands(l), 0.34);
	}

	/** where its hands (or its mouth) are now. Uses the real arm/hand bone when present (supports serpents like Omega/Apo, floats, robes, and bipeds). */
	static Vec3 hands(Live l) {
		Life.S st = Life.STATES.get(l.host);
		String handRole = Barefoot.handRole(l.host, false);
		if (handRole != null && Seat.part(l.host, handRole) instanceof net.minecraft.world.entity.Display hand) {
			var t = net.blackmarket.companion.mixin.DisplayAccess.bm$transformation(hand.getEntityData());
			Vec3 rel = hand.position().subtract(l.host.position()).add(Seat.turned(new org.joml.Vector3f(t.translation()), hand.getYRot()));
			double fwd = Math.max(0.25, Math.hypot(rel.x, rel.z));
			return new Vec3(0, Math.max(0.3, rel.y - 0.12), fwd + 0.15);
		}
		net.minecraft.world.entity.Display head = null;
		String role = st == null || !(st.r.j.get("bones") instanceof com.google.gson.JsonObject b) || !b.has("head") || b.get("head").isJsonNull() ? "head" : b.get("head").getAsString();
		if (st != null) for (var d : l.host.level().getEntitiesOfClass(net.minecraft.world.entity.Display.class, l.host.getBoundingBox().inflate(2, 3, 2), x -> x.entityTags().contains(st.r.pre + role)))
			if (head == null || d.distanceToSqr(l.host) < head.distanceToSqr(l.host)) head = d;
		double y = l.host.getBbHeight() * 0.9, z = 0;
		if (head != null) {
			var t = net.blackmarket.companion.mixin.DisplayAccess.bm$transformation(head.getEntityData());
			y = head.getY() + t.translation().y() - l.host.getY();
			z = Math.hypot(head.getX() - l.host.getX(), head.getZ() - l.host.getZ()) + Math.max(0, t.translation().z());
		}
		return st != null && biped(st) ? new Vec3(-0.04, y - 0.3, 0.4) : new Vec3(0, y, z + 0.38);
	}



	static boolean say(Live l, ServerPlayer near, boolean close, String k, double chance) {
		if ("shadow".equals(l.r.key)) return false;
		return close && Life.chance(chance) && Chatter.quiet(near) && Words.say(near, l.host, Dangers.word(l.r.key, k), Chatter.Kind.ANSWER, "", "");
	}

	private static void face(TamableAnimal f, Vec3 at) {
		float yaw = (float) (Math.toDegrees(Math.atan2(at.z - f.getZ(), at.x - f.getX())) - 90);
		f.setYRot(yaw); f.setYHeadRot(yaw); f.setYBodyRot(yaw);
	}

	// ================================================================ seats
	/** onto the cushion or the step it came to */
	private static boolean sit(Live l, Life.S st) {
		TamableAnimal f = l.host;
		if (l.cushion != null) { if (f.distanceTo(l.cushion) < 2.4 && Cushions.mount(f, l.cushion)) return true; l.cushion = null; return false; }
		if (l.perch == null || f.position().distanceTo(l.perch.at) > 2.6 || taken(l, l.perch)) { l.perch = null; return false; }
		f.teleportTo(l.perch.at.x, l.perch.at.y, l.perch.at.z);
		f.setYRot(l.perch.yaw); f.setYHeadRot(l.perch.yaw); f.setYBodyRot(l.perch.yaw);
		f.setOrderedToSit(true); f.setInSittingPose(true); l.sat = true;
		return true;
	}

	/** down on the floor, where it is */
	private static void floor(Live l, Life.S st) { l.host.setOrderedToSit(true); l.host.setInSittingPose(true); l.sat = true; }

	static void up(Live l) { unsit(l); }
	private static void unsit(Live l) {
		if (l.host == null) return;
		if (l.sat) { l.sat = false; l.host.setOrderedToSit(false); l.host.setInSittingPose(false); }
		l.perch = null;
	}

	// ================================================================ the jukebox
	/** what each thinks of a record: loves ; can't stand (the songs' ids; anything else, it doesn't mind). Everybody loves their own */
	private static final Map<String, String[]> EARS = new HashMap<>();
	static {
		for (String s : ("fract: bm:aurel creator otherside relic ; 13 11 bm:dread|galax: cat chirp lava_chicken wait ; 11 13 5|emma: bm:emma cat mellohi creator_music_box lava_chicken ; 13 11 5 ward bm:dread bm:dread2 bm:blood_moon|celi: otherside precipice blocks ; mall 11|leo: strad wait relic ; 11 13 bm:pxapo|cecil: bm:medley chirp pigstep lava_chicken ; 5 bm:hollow|"
			+ "kw: bm:killerwatt 13 11 bm:blood_moon ; cat chirp lava_chicken|demo: bm:democratus stal far ; creator_music_box bm:apophiss|apo: bm:apophiss mellohi stal ; pigstep lava_chicken chirp|pearl: bm:market chirp mall ; 13 11|tul: bm:tullius far wait ; 11 ward|"
			+ "omega: bm:omega relic far strad ; pigstep bm:invasion|fishy: mellohi mall cat ; ward 5 bm:invasion|dennis: blocks pigstep bm:big_score ; mellohi 13|pistachio: mellohi creator_music_box bm:omega ; 13 11 5 bm:hollow|ashur: pigstep lava_chicken chirp ; 5 relic|"
			+ "chef: lava_chicken chirp stal ; 11 bm:pxapo|neighbor: bm:medley stal wait otherside ; 11 5|ava: relic cat bm:emma creator_music_box ; 13 ward bm:dread|pearlq: bm:tullius otherside precipice ; creator_music_box 5|bloo: far wait ; chirp bm:invasion|"
			+ "bender: cat bm:gdoodle blocks ; 11 13 ward|bones: bm:tullius strad 13 ; creator_music_box|capshun: otherside creator strad ; 11|kettle: chirp cat creator_music_box ; 13 11 5 bm:hollow bm:dread|henry: mellohi far ; pigstep bm:gdoodle bm:invasion|"
			+ "nia: cat chirp ; 13 ward bm:dread2|lightbringer: bm:aurel cat creator ; 13 5 bm:hollow bm:blood_moon|sovereign: bm:sovereign cat creator_music_box ; bm:dread 11 bm:blood_moon|glitch: bm:pxapo otherside pigstep ; 11|gdoodle: bm:gdoodle lava_chicken bm:lucky ; mellohi 5|"
			+ "gem: creator otherside cat ; 13 bm:hollow|keeper: far creator_music_box wait ; pigstep 13|vexis: bm:vexis relic creator otherside ; ward bm:invasion").split("\\|")) { int c = s.indexOf(": "); EARS.put(s.substring(0, c), s.substring(c + 2).split(" ; ")); }
	}

	/** 1 loves it, -1 can't stand it, 0 doesn't mind */
	static int ear(String key, String song) {
		String[] e = EARS.get(key);
		if (e == null || song.isEmpty()) return 0;
		String s = song.startsWith("minecraft:") ? song.substring(10) : song;
		for (String x : e[0].split(" ")) if (x.equals(s)) return 1;
		for (String x : e[1].split(" ")) if (x.equals(s)) return -1;
		return 0;
	}

	static String song(ItemStack st) {
		var p = st.get(DataComponents.JUKEBOX_PLAYABLE);
		return p == null ? "" : p.song().unwrapKey().map(k -> k.identifier().toString()).orElse("");
	}

	private record Disc(BlockPos box, int slot, int ear) {}

	/** a record it'd like, from the chests in here */
	private static Disc pick(ServerLevel lv, Live l) {
		List<Disc> all = new ArrayList<>();
		for (BlockPos b : l.scan.boxes) if (lv.getBlockEntity(b) instanceof Container c) for (int i = 0; i < c.getContainerSize(); i++) { String s = song(c.getItem(i)); if (!s.isEmpty()) { int e = ear(l.r.key, s); if (e >= 0) all.add(new Disc(b, i, e)); } }
		if (all.isEmpty()) return null;
		List<Disc> best = all.stream().filter(d -> d.ear > 0).toList();
		return !best.isEmpty() && Life.chance(0.7) ? best.get(rnd(best.size())) : all.get(rnd(all.size()));
	}

	/** (3.8h. The owner: "Ensure follower's won't play a new disc with one currently active. Neither will ones in range play a disc if another follower put one on") is there a record going anywhere you'd hear it from here? Anybody's: yours, too */
	private static boolean music(ServerLevel lv, BlockPos b) {
		for (int x = (b.getX() >> 4) - 4; x <= (b.getX() >> 4) + 4; x++) for (int z = (b.getZ() >> 4) - 4; z <= (b.getZ() >> 4) + 4; z++)
			if (lv.getChunkSource().getChunkNow(x, z) instanceof net.minecraft.world.level.chunk.LevelChunk c) for (var e : c.getBlockEntities().values()) if (e instanceof JukeboxBlockEntity j && j.getSongPlayer().isPlaying() && j.getBlockPos().distSqr(b) < 64 * 64) return true;
		return false;
	}
	private static boolean disc(ServerLevel lv, Live l, Life.S st) {
		if (music(lv, l.host.blockPosition())) return false;
		for (BlockPos b : l.scan.jukes) if (lv.getBlockEntity(b) instanceof JukeboxBlockEntity j && j.getTheItem().isEmpty() && pick(lv, l) != null) return go(l, st, "disc", b, nearest(l, b, 1.2), 200);
		return false;
	}

	private static boolean play(ServerLevel lv, Live l, Life.S st, ServerPlayer near, boolean close) {
		if (l.at == null || music(lv, l.at)) return false;                                         // (somebody else's got there first)
		Disc d = pick(lv, l);
		if (d == null || !(lv.getBlockEntity(l.at) instanceof JukeboxBlockEntity j) || !j.getTheItem().isEmpty() || !(lv.getBlockEntity(d.box) instanceof Container c)) return false;
		ItemStack it = c.getItem(d.slot).copyWithCount(1);
		c.removeItem(d.slot, 1); c.setChanged();
		j.setTheItem(it);
		DISCS.put(l.at.asLong(), new On(d.box, l.id, true));
		face(l.host, Vec3.atCenterOf(l.at));
		Life.gesture(l.host, "scribble", 24, -1);
		say(l, near, close, "jk.play", 0.7);
		return true;
	}
	/** a record one of them put on: from that chest, by whom, and whether it was still playing a second ago */
	private record On(BlockPos box, String by, boolean playing) {}
	private static final Map<Long, On> DISCS = new HashMap<>();
	/** how many records have a place to go back to in there */
	static int owed(BlockPos box) { int n = 0; for (On d : DISCS.values()) if (d.box.equals(box)) n++; return n; }

	/** out it comes, and back in its chest: that one first, then its own, then any in the room, then a shelf. The owner: "if their chest is full, it just drops on the ground. They should always prioritize putting the disc back into their chest":
	 *  with nowhere for it, it stays where it is till there is (never on the floor) */
	private static boolean eject(ServerLevel lv, Live l, BlockPos b) {
		if (b == null || !(lv.getBlockEntity(b) instanceof JukeboxBlockEntity j) || j.getTheItem().isEmpty()) return false;
		On from = DISCS.get(b.asLong());
		List<BlockPos> to = new ArrayList<>(); if (from != null) to.add(from.box);
		if (chest(lv, l) instanceof BlockPos own) to.add(own);
		for (BlockPos q : l.scan.boxes) if (lv.getBlockEntity(q) instanceof RandomizableContainerBlockEntity) to.add(q);
		for (BlockPos q : l.scan.boxes) if (lv.getBlockEntity(q) instanceof ShelfBlockEntity && !RoomShoes.isRack(lv, q)) to.add(q);   // [feet] was: for (BlockPos q : l.scan.boxes) if (lv.getBlockEntity(q) instanceof ShelfBlockEntity) to.add(q);
		for (BlockPos q : to) if (lv.getBlockEntity(q) instanceof Container c && !(c instanceof RandomizableContainerBlockEntity x && x.getLootTable() != null)) for (int i = 0; i < c.getContainerSize(); i++) if (c.getItem(i).isEmpty()) {
			ItemStack it = j.getTheItem().copy(); j.setTheItem(ItemStack.EMPTY); c.setItem(i, it); c.setChanged();
			if (c instanceof ShelfBlockEntity) lv.sendBlockUpdated(q, lv.getBlockState(q), lv.getBlockState(q), 3);
			DISCS.remove(b.asLong());
			return true;
		}
		NOWHERE.put(b.asLong(), Life.now + 300);
		return false;
	}
	private static final Map<Long, Integer> NOWHERE = new HashMap<>();

	/** the owner: "make it so that they can get sad, mad, or irritated if you turn their jukebox off after they start it (only if they themselves started it...)": its record's gone from there, in the middle, and it wasn't one of them that took it */
	private static void cutOff(ServerLevel lv, Live l, Life.S st, BlockPos b, ServerPlayer near) {
		On d = DISCS.get(b.asLong());
		if (d == null || !d.by.equals(l.id)) return;
		boolean there = lv.getBlockEntity(b) instanceof JukeboxBlockEntity j && !j.getTheItem().isEmpty(), on = there && ((JukeboxBlockEntity) lv.getBlockEntity(b)).getSongPlayer().isPlaying();
		if (there) { if (on != d.playing) DISCS.put(b.asLong(), new On(d.box, d.by, on)); return; }
		DISCS.remove(b.asLong());
		if (!d.playing || st.lying != 0 || near.distanceToSqr(Vec3.atCenterOf(b)) > 10 * 10) return;
		boolean mad = Modes.stern(l.host) || Set.of("celi", "henry", "gdoodle", "chef", "dennis", "apo").contains(l.r.key), sad = Set.of("emma", "kettle", "bender", "bones", "nia", "pistachio", "ava", "sovereign", "gem", "ashur", "omega", "fishy").contains(l.r.key);
		if (l.task.startsWith("ac:")) Rooms.stop(l);
		Life.gesture(l.host, sad ? "headdown" : "shake", 40, near.getId());
		Life.face(l.host, st.r, mad ? "angry" : sad ? "sad" : "worried", 160);
		st.lookId = near.getId(); st.lookUntil = Life.now + 120;
		RoomDays.owe(near, l.host, l.r.key, "jk.off", mad ? "angry" : sad ? "sad" : "worried");
	}

	/** (Rooms.live, each second, whatever it's at, in company or not) its record's been switched off; or there's one on that it can't stand. It doesn't wait till it's nothing else on to say so */
	static void ears(ServerLevel lv, Live l, Life.S st, ServerPlayer near) {
		for (BlockPos b : l.scan.jukes) {
			cutOff(lv, l, st, b, near);
			if (st.lying != 0 || Life.now < st.rising || l.visiting != null || st.act.equals("prank") || !(lv.getBlockEntity(b) instanceof JukeboxBlockEntity j) || j.getTheItem().isEmpty() || !j.getSongPlayer().isPlaying()) continue;
			String s = song(j.getTheItem());
			if (s.equals(l.heard) || ear(l.r.key, s) >= 0) continue;
			if (l.task.startsWith("ac:")) Rooms.stop(l);
			l.heard = s; l.heardAt = Life.now;
			boolean stern = Modes.stern(l.host);
			Life.gesture(l.host, "shake", 34, -1); Life.face(l.host, st.r, stern ? "angry" : "worried", 160);
			Life.particles(l.host, stern ? "minecraft:angry_villager" : "minecraft:smoke", 3);
			RoomDays.owe(near, l.host, l.r.key, "jk.hate", stern ? "angry" : "worried");
			return;
		}
	}

	/** (each second) what's playing in here, and what it thinks of that */
	private static void music(ServerLevel lv, Live l, Life.S st, ServerPlayer near, boolean close) {
		for (BlockPos b : l.scan.jukes) {
			if (!(lv.getBlockEntity(b) instanceof JukeboxBlockEntity j) || j.getTheItem().isEmpty()) continue;
			boolean on = j.getSongPlayer().isPlaying();
			boolean room = Life.now >= NOWHERE.getOrDefault(b.asLong(), 0);
			if (!on) { if (room && DISCS.containsKey(b.asLong()) && ready(l, st)) { go(l, st, "undisc", b, nearest(l, b, 1.2), 200); return; } continue; }
			String s = song(j.getTheItem());
			int e = ear(l.r.key, s);
			if (e == 0 || st.lying != 0) return;
			if (e < 0 && l.task.startsWith("ac:") && !l.task.endsWith("disc") && l.acUntil != 0 && !s.equals(l.heard)) Rooms.stop(l);      // (it can't read through that)
			if (!ready(l, st)) return;
			if (s.equals(l.heard) && Life.now - l.heardAt < (e > 0 ? 700 : 260)) return;
			boolean first = !s.equals(l.heard);
			l.heard = s; l.heardAt = Life.now;
			if (e > 0 && !first && !Habits.may(l, "ac:dance")) return;                              // (it can't dance to all of it)
			if (e > 0) { go(l, st, "dance", null, null, 0); l.quiet = true; if (first) say(l, near, close, "jk.love", 1); }
			else if (!room) { Life.gesture(l.host, "headdown", 40, -1); say(l, near, close, "jk.hate", 0.5); }      // (and nowhere to put it)
			else go(l, st, "undisc", b, nearest(l, b, 1.2), 200);                                  // (it's stood that for long enough)
			return;
		}
	}

	private static boolean ready(Live l, Life.S st) { return l.task.isEmpty() && l.visiting == null && Life.free(st) && st.moveTo == null && party(l) == null; }

	// ================================================================ chests and shelves
	/** its own chest: the one it had, else one nobody in here has */
	static BlockPos chest(ServerLevel lv, Live l) {
		List<BlockPos> can = new ArrayList<>();
		for (BlockPos b : l.scan.boxes) if (lv.getBlockEntity(b) instanceof RandomizableContainerBlockEntity c && c.getLootTable() == null) can.add(b);
		if (l.h.box != 0 && can.contains(BlockPos.of(l.h.box))) return BlockPos.of(l.h.box);
		for (Live o : Rooms.LIVE.values()) if (o != l && o.h != null && o.h.box != 0) can.remove(BlockPos.of(o.h.box));
		if (can.isEmpty()) return null;
		l.h.box = can.get(0).asLong(); Rooms.dirty = true;
		return can.get(0);
	}

	/** where it puts its things: its own chest, or now and then a shelf */
	static BlockPos box(ServerLevel lv, Live l) {
		List<BlockPos> shelves = new ArrayList<>();
		for (BlockPos b : l.scan.boxes) if (lv.getBlockEntity(b) instanceof ShelfBlockEntity x && !RoomShoes.isRack(lv, b) && x.getItems().stream().anyMatch(ItemStack::isEmpty)) shelves.add(b);   // [feet] was: for (BlockPos b : l.scan.boxes) if (lv.getBlockEntity(b) instanceof ShelfBlockEntity x && x.getItems().stream().anyMatch(ItemStack::isEmpty)) shelves.add(b);
		BlockPos own = chest(lv, l);
		if (!shelves.isEmpty() && (own == null || Life.chance(0.4))) return shelves.get(rnd(shelves.size()));
		if (own != null) return own;
		List<BlockPos> other = l.scan.boxes.stream().filter(b -> !RoomShoes.isRack(lv, b)).toList();   // [feet] was: List<BlockPos> other = l.scan.boxes;
		return other.isEmpty() ? null : other.get(rnd(other.size()));
	}

	/** (Rooms, "stock") it had no chest of its own, and that one's somebody's */
	static void borrowed(ServerLevel lv, Live l, ServerPlayer near) {
		if (l.at == null || l.h.box == l.at.asLong()) return;
		for (Live o : Rooms.LIVE.values()) {
			if (o == l || o.host == null || o.h.box != l.at.asLong() || o.host.distanceTo(near) > 14 || Life.now - o.bothered < 2400 || !Chatter.quiet(near)) continue;
			Life.S st = Life.STATES.get(o.host);
			if (st == null || st.lying != 0) continue;
			o.bothered = Life.now;
			st.lookId = l.host.getId(); st.lookUntil = Life.now + 100;
			Words.say(near, o.host, Dangers.word(o.r.key, "bx.mine"), Chatter.Kind.PACK, "serious", "point");
		}
	}

	/** (Rooms.snoop) one of o's own things out of its chests, and off with it. They're worth nothing; it finds another in a week, like anything of its that's gone */
	static void pinch(ServerLevel lv, Live l, Live o) {
		for (BlockPos b : o.scan.boxes) if (lv.getBlockEntity(b) instanceof Container c) for (int i = 0; i < c.getContainerSize(); i++) {
			String m = Rooms.marked(c.getItem(i));
			String[] p = m == null ? new String[0] : m.split(":");
			if (p.length != 3 || !p[0].equals(o.r.key) || !p[1].matches("\\d+") || !o.h.put.contains(p[1])) continue;
			ItemStack it = c.getItem(i).copy();
			c.setItem(i, ItemStack.EMPTY); c.setChanged();
			lid(lv, b, true);
			o.h.put.remove(p[1]); o.h.taken.put(p[1], -Rooms.day(lv) - 1); Rooms.dirty = true;
			hold(l, "minecraft:paper", 200, "", false);
			if (l.prop != null && l.prop.e != null) { l.prop.item = it; l.prop.e.getSlot(0).set(it.copy()); }
			return;
		}
	}

	private static final Map<BlockPos, Integer> LIDS = new HashMap<>();
	private static ServerLevel lidsIn;
	/** the owner: "Any way they can visually open a chest when they're putting items in it?" */
	static void lid(ServerLevel lv, BlockPos b, boolean open) {
		BlockState s = lv.getBlockState(b);
		if (s.getBlock() instanceof ChestBlock) lv.blockEvent(b, s.getBlock(), 1, open ? 1 : 0);
		else if (s.getBlock() instanceof BarrelBlock) lv.setBlock(b, s.setValue(BarrelBlock.OPEN, open), 3);
		else return;
		String k = s.getBlock() instanceof BarrelBlock ? "barrel" : "chest";
		lv.playSound(null, b, net.minecraft.sounds.SoundEvent.createVariableRangeEvent(net.minecraft.resources.Identifier.withDefaultNamespace("block." + k + (open ? ".open" : ".close"))), net.minecraft.sounds.SoundSource.BLOCKS, 0.4f, 1.1f);
		if (open) { LIDS.put(b, Life.now + 26); lidsIn = lv; } else LIDS.remove(b);
	}

	/** two of its own things on a shelf, changed about */
	private static void arrange(ServerLevel lv, Live l) {
		if (l.at == null || !(lv.getBlockEntity(l.at) instanceof ShelfBlockEntity x)) return;
		List<Integer> mine = new ArrayList<>();
		for (int i = 0; i < x.getContainerSize(); i++) if (x.getItem(i).isEmpty() || Rooms.marked(x.getItem(i)) != null) mine.add(i);
		if (mine.size() < 2) return;
		Collections.shuffle(mine);
		ItemStack a = x.getItem(mine.get(0)).copy(), b = x.getItem(mine.get(1)).copy();
		if (a.isEmpty() && b.isEmpty()) return;
		x.setItem(mine.get(0), b); x.setItem(mine.get(1), a); x.setChanged();
		lv.sendBlockUpdated(l.at, lv.getBlockState(l.at), lv.getBlockState(l.at), 3);
		Life.at(l.host, "playsound minecraft:block.wood.place neutral @a[distance=..10] ~ ~ ~ 0.4 1.4");
	}

	// ---------------------------------------------------------------- somebody's put something in it
	private static final class Look { Object menu; Live l; Map<String, Integer> was; }
	private static final Map<UUID, Look> LOOKS = new HashMap<>();

	private static Map<String, Integer> count(Container c) {
		Map<String, Integer> m = new HashMap<>();
		for (int i = 0; i < c.getContainerSize(); i++) { ItemStack s = c.getItem(i); if (!s.isEmpty() && Rooms.marked(s) == null) m.merge(BuiltInRegistries.ITEM.getKey(s.getItem()) + "/" + s.getHoverName().getString(), s.getCount(), Integer::sum); }
		return m;
	}

	private static void lids(ServerPlayer p) {
		Look k = LOOKS.get(p.getUUID());
		if (k != null && p.containerMenu == k.menu) return;
		if (k != null) {
			LOOKS.remove(p.getUUID());
			Live l = k.l;
			BlockPos b = l.h.box == 0 ? null : BlockPos.of(l.h.box);
			if (b == null || l.host == null || !l.host.isAlive() || l.host.level() != p.level() || !(p.level().getBlockEntity(b) instanceof Container c)) return;
			boolean more = false;
			for (var e : count(c).entrySet()) more |= e.getValue() > k.was.getOrDefault(e.getKey(), 0) && !(l.scan != null && !l.scan.jukes.isEmpty() && e.getKey().contains("music_disc"));     // (a record for the jukebox is a present)
			Life.S st = Life.STATES.get(l.host);
			if (!more || st == null || st.lying != 0 || l.visiting != null || p.distanceTo(l.host) > 14 || Life.now - l.bothered < 600) return;
			st.lookId = p.getId(); st.lookUntil = Life.now + 100;
			l.host.getLookControl().setLookAt(p, 40, 40);
			if (Words.say(p, l.host, Dangers.word(l.r.key, "bx.mine"), Chatter.Kind.ANSWER, "serious", l.host.isInSittingPose() ? "" : "shake")) l.bothered = Life.now;
			return;
		}
		if (!(p.containerMenu instanceof ChestMenu m)) return;
		for (Live l : Rooms.LIVE.values()) {
			if (l.h == null || l.h.box == 0 || l.host == null || l.host.level() != p.level()) continue;
			if (!(p.level().getBlockEntity(BlockPos.of(l.h.box)) instanceof Container c)) continue;
			if (m.getContainer() != c && !(m.getContainer() instanceof net.minecraft.world.CompoundContainer d && d.contains(c))) continue;
			Look n = new Look(); n.menu = m; n.l = l; n.was = count(c); LOOKS.put(p.getUUID(), n);
			return;
		}
	}

	// ================================================================ one bed
	/** (Rooms.choose) it's night, there's a bed, and somebody's got it: they have it out, or it sleeps on the floor. True: that's settled */
	static boolean noBed(ServerLevel lv, Live l, Life.S st, ServerPlayer near, boolean close) {
		if (!Dangers.has(l.r.key, "bd.floor") || l.scan.stands.isEmpty()) return false;
		long day = Rooms.day(lv);
		Live o = null;
		for (Live x : Rooms.LIVE.values()) if (x != l && x.host != null && x.task.equals("sleep") && l.scan.beds.contains(x.at) && x.visiting == null) o = x;
		Life.S os = o == null ? null : Life.STATES.get(o.host);
		if (o != null && os != null && l.fought != day) {
			l.fought = o.fought = day; Ties.sour(UUID.fromString(l.r.owner), l.r.key, o.r.key, 8);
			if (close && !Chatter.hushed(near) && Life.chance(0.75) && Dangers.has(o.r.key, "bd.fight")) {
				if (os.lying != 0) Life.end(os);
				st.lookId = o.host.getId(); os.lookId = l.host.getId(); st.lookUntil = os.lookUntil = Life.now + 200;
				face(l.host, o.host.position()); face(o.host, l.host.position());
				Words.say(near, l.host, Dangers.word(l.r.key, "bd.fight"), Chatter.Kind.PACK, "serious", "point");
				Words.say(near, o.host, Dangers.word(o.r.key, "bd.fight"), Chatter.Kind.PACK, "serious", "shake");
				BlockPos bed = o.at;
				boolean won = Life.chance(0.5);
				if (won) { Rooms.stop(o); o.nextAct = Life.now + 220; Rooms.task(l, st, "sleep", bed, Haunts.beside(lv, bed, l.host.position()), 300); return true; }
				l.nextAct = Life.now + 200;
				return true;
			}
		}
		return go(l, st, "floor", null, Rooms.spot(l), 200);
	}

	// ================================================================ together
	private static boolean game;
	static final class Party { Live star; Town.Project pr; String gap; boolean kept; Props.Prop seat; Vec3 gapAt, mid; boolean won, made; Hobbies.Memory mem; Live host; List<Live> who = new ArrayList<>(); String kind; int until, next, step; final Set<UUID> hello = new HashSet<>(); }
	private static final Map<String, Party> PARTIES = new HashMap<>();
	private static final String[] KINDS = { "gossip", "gossip", "tale", "tale", "tea", "tea", "eat", "books", "dance", "fit" };

	static Party party(Live l) { for (Party p : PARTIES.values()) if (p.who.contains(l)) return p; return null; }

	/** those together in host's room, if there's two or more of them with nothing on */
	private static void gather(ServerLevel lv, Live host) {
		boolean over = Rooms.LIVE.values().stream().anyMatch(l -> l.over && host.id.equals(l.visiting)) && Habits.may(host, "pillow");      // (somebody's staying the night)
		if (PARTIES.containsKey(host.id) || Life.now < host.nextParty && !over || host.scan == null || host.scan.stands.size() < 4) return;
		List<Live> in = new ArrayList<>();
		for (Live l : Rooms.LIVE.values()) {
			if (l.host == null || !l.host.isAlive() || l.host.level() != lv || !host.scan.cells.contains(l.host.blockPosition()) && !host.scan.cells.contains(l.host.blockPosition().above())) continue;
			Life.S st = Life.STATES.get(l.host);
			if (st == null || st.lying != 0 || RoomDays.sick(l, lv) || l.task.equals("ac:stay") || l.task.equals("ac:cook") || l.task.equals("ac:wash") || Town.expecting(l) || l.visiting != null && !l.arrived || !Dangers.has(l.r.key, "gp.tale") || party(l) != null || l.task.equals("sleep")) continue;
			if (Duo.in(st) || Tricks.in(st) || Pranks.in(st) || Zoomies.in(st) || !Quiet.why(l).isEmpty()) continue;
			if (!force && !Set.of("", "stroll", "liked", "seat").contains(l.task)) continue;            // (in the middle of something: it's let finish)
			if (l.visiting != null && Life.now - l.visitAt < 760) continue;                          // (they say their hellos first)
			in.add(l);
		}
		if (in.size() < 2 || !in.contains(host)) return;
		UUID who = UUID.fromString(host.r.owner);
		in.removeIf(l -> l != host && Ties.out(who, l.r.key, host.r.key));                          // (two who aren't speaking don't sit down together)
		for (int i = in.size() - 1; i > 0; i--) for (int j = 0; j < i; j++) if (in.get(i) != host && Ties.out(who, in.get(i).r.key, in.get(j).r.key)) { in.remove(i); break; }
		if (in.size() < 2) return;
		if (over && !force && Life.chance(0.6)) {
			Party q = new Party(); q.host = host; q.kind = "pillow"; Habits.did(host, "pillow"); q.until = Life.now + 760; q.next = Life.now + 60; q.who.addAll(in.subList(0, Math.min(5, in.size()))); if (!q.who.contains(host)) q.who.set(0, host); sit(q, host); return;
		}
		if (!force && !Life.chance(in.stream().anyMatch(l -> l.visiting != null) ? 0.5 : 0.02)) return;
		// (3.7p, "remember when": you're sat down with them, and somebody starts)
		ServerPlayer own = lv.getServer().getPlayerList().getPlayer(who); long clock = lv.getServer().overworld().getDefaultClockTime() % 24000L;
		boolean sits = recall || own != null && own.level() == lv && !own.isSpectator() && (host.scan.cells.contains(own.blockPosition()) || host.scan.cells.contains(own.blockPosition().above())) && (own.isPassenger() || Life.now - Life.player(own).idleSince > 300);
		if (sits && (recall || Habits.may(host, "recall") && Life.chance(clock > 10000 && clock < 14500 ? 0.5 : 0.1))) {
			List<Live> with = new ArrayList<>(in.subList(0, Math.min(5, in.size())));
			if (recall || with.stream().anyMatch(l -> !shared(l).isEmpty())) { Party q = new Party(); q.host = host; q.kind = "recall"; q.made = recall; Habits.did(host, "recall"); q.until = Life.now + 1100; q.next = Life.now + 80; q.who.addAll(with); if (!q.who.contains(host)) q.who.set(0, host); sit(q, host); return; }
		}
		Party p = new Party(); p.host = host;
		List<String> kinds = new ArrayList<>(List.of(KINDS));
		boolean hostPet = petLike(host.r.key);
		long nonPets = in.stream().filter(l -> !petLike(l.r.key)).count();
		if (hostPet || nonPets < 2) kinds.removeIf(RoomLife::humanParty);
		boolean canGame = !hostPet && nonPets >= 2;
		p.kind = (game && canGame) || (canGame && Habits.may(host, "game") && Life.chance(Rooms.evening(lv) || Rooms.night(lv) ? 0.18 : 0.04)) ? "game" : Habits.pick(host, kinds, "");
		if (p.kind == null) { if (!force || kinds.isEmpty()) return; p.kind = kinds.get(rnd(kinds.size())); }
		if (humanParty(p.kind)) in.removeIf(l -> petLike(l.r.key));
		if (in.size() < 2 || !in.contains(host)) return;
		Habits.did(host, p.kind);
		 p.until = Life.now + 700 + rnd(500); p.next = Life.now + 60;
		p.who.addAll(in.subList(0, Math.min(5, in.size())));
		sit(p, host);
	}

	private static boolean recall;
	private static final boolean DEBUG = Boolean.getBoolean("bmcompanion.debug");
	/** what it could bring up, of an evening (not the day you met: nobody else was there to say it wasn't so) */
	private static List<Hobbies.Memory> shared(Live l) { List<Hobbies.Memory> o = Hobbies.memories(l); o.removeIf(m -> m.id().equals("met")); return o; }

	/** (Town) those who were asked are here: a meal, a day's work on something, a birthday, game night */
	static boolean meet(ServerLevel lv, Live host, String kind, Live star, Town.Project pr) {
		if (PARTIES.containsKey(host.id)) return false;
		if (kind.equals("game")) Habits.did(host, kind);
		Party p = new Party(); p.host = host; p.kind = kind; p.star = star; p.pr = pr; p.until = Life.now + (kind.equals("game") ? 1300 : kind.equals("gifts") ? 1700 : kind.equals("newyear") ? 2400 : kind.equals("ghost") ? 1900 : kind.equals("pillow") ? 760 : kind.equals("bake") ? 3000 : 900); if (kind.equals("trick")) p.step = 1;      // (whoever's at the door speaks first)
		 p.next = Life.now + 80;
		for (Live l : Rooms.LIVE.values()) {
			if (l.host == null || !l.host.isAlive() || l.host.level() != lv || !host.scan.cells.contains(l.host.blockPosition()) && !host.scan.cells.contains(l.host.blockPosition().above()) || !(Life.STATES.get(l.host) instanceof Life.S st) || st.lying != 0 || party(l) != null || l.visiting != null && !l.arrived || !Duo.able(st) && l.visiting == null) continue;
			if (humanParty(kind) && petLike(l.r.key)) continue;
			if (pr != null && !l.r.key.equals(pr.a) && !l.r.key.equals(pr.b) || l != host && Ties.out(UUID.fromString(host.r.owner), l.r.key, host.r.key) || p.who.size() >= 6) continue;
			if (l == host) p.who.add(0, l); else p.who.add(l);
		}
		if (p.who.size() < 2 || !p.who.contains(host)) return false;
		Week.met(p);
		if (pr == null && !Set.of("band", "trick", "newyear", "ghost", "pillow", "spa", "bake").contains(kind)) p.gap = Town.missing(host, p.who);
		sit(p, host);
		for (Live l : p.who) if (l.visiting != null) { l.visitAt = Life.now - 300; l.answered = true; l.remark = 3; }
		return true;
	}

	/** round in a ring - with a place left, if there's somebody missing */
	private static void sit(Party p, Live host) {
		PARTIES.put(host.id, p); host.nextParty = p.until + 6000 + rnd(6000);
		Vec3 mid = p.mid = Rooms.spot(host);
		for (int i = 0; i < p.who.size(); i++) {
			Live l = p.who.get(i); Life.S st = Life.STATES.get(l.host);
			Rooms.stop(l); Life.begin(st, "room", 0);
			double a = Math.PI * 2 * i / (p.who.size() + (p.gap != null ? 1 : 0));
			Life.go(st, mid.add(Math.cos(a) * 1.3, 0, Math.sin(a) * 1.3), 0.6, 0.65);
			if (l.visiting != null) l.visitAt = Life.now - 760;                                      // (nobody leaves in the middle)
		}
		if (p.gap != null) { double a = Math.PI * 2 * p.who.size() / (p.who.size() + 1); p.gapAt = mid.add(Math.cos(a) * 1.3, 0, Math.sin(a) * 1.3); }
	}

	private static void run(MinecraftServer s, ServerLevel lv, Party p) {
		p.who.removeIf(l -> l.host == null || !l.host.isAlive() || Life.STATES.get(l.host) == null || Life.STATES.get(l.host).lying != 0);
		for (Live l : p.who) if (l.visiting != null) l.visitAt = Math.max(l.visitAt, Life.now - 1000);      // (nobody gets up and goes in the middle of it)
		if (!p.kind.equals("newyear") && !p.kind.equals("recall") && !p.kind.equals("ghost") && p.until - Life.now > 200 && Rooms.night(lv) && lv.getServer().overworld().getDefaultClockTime() % 24000L > 14800) p.until = Life.now + 200;      // (it's late)
		if (p.who.size() < 2 || Life.now > p.until || p.host.host == null || Rooms.dread(s, lv)) { over(p); return; }
		ServerPlayer near = null;
		for (ServerPlayer q : lv.players()) if (!q.isSpectator() && q.distanceTo(p.host.host) < 14 && (near == null || q.distanceTo(p.host.host) < near.distanceTo(p.host.host))) near = q;
		// (the owner: "Groups of followers will be excited to see the player stop by. Villainous players may not be so thrilled...")
		if (near != null && !Chatter.hushed(near) && p.host.scan.cells.contains(near.blockPosition()) && p.hello.add(near.getUUID())) {
			Live who = p.who.get(rnd(p.who.size()));
			for (Live l : p.who) { Life.S st = Life.STATES.get(l.host); st.lookId = near.getId(); st.lookUntil = Life.now + 80; boolean bad = WICKED.contains(l.r.key); if (!Life.busy(st)) Life.gesture(l.host, bad ? "shake" : l == who ? "cheer" : "wave", 30, near.getId()); Life.face(l.host, st.r, bad ? "serious" : "happy", 80); }
			Words.say(near, who.host, Dangers.word(who.r.key, "gp.hello"), Chatter.Kind.ANSWER, "", "");
			p.next = Life.now + 120;
			return;
		}
		if (p.kind.equals("newyear") && !Holidays.countdown(lv, p, near)) { over(p); return; }
		if (p.kind.equals("newyear") && (p.won || p.step >= 100)) return;
		if (p.kind.equals("pillow")) { if (!Nights.pillow(lv, p, near)) over(p); return; }
		if (p.kind.equals("ghost")) { if (!Nights.ghost(lv, p, near)) over(p); return; }
		if (p.kind.equals("bake")) { if (!Baking.run(lv, p, near)) over(p); return; }
		if (Life.now < p.next) return;
		if (p.kind.equals("band")) { p.next = Life.now; if (!Band.run(lv, p, near)) over(p); return; }
		if (p.kind.equals("game") && !p.won && p.step > 2 && p.until - Life.now < 300) {                 // (and the winner is)
			p.won = true; p.next = Life.now + 200;
			Live w = p.who.get(rnd(p.who.size()));
			for (Live l : p.who) { Life.S st = Life.STATES.get(l.host); if (l.prop != null) { if (!l.prop.done) l.prop.discard(); l.prop = null; } if (Care.on(st)) Care.end(st); Life.gesture(l.host, l == w ? "cheer" : Life.chance(0.7) ? "laugh" : "shake", 50, w.host.getId()); Life.face(l.host, st.r, "happy", 80); }
			if (near != null && Chatter.quiet(near)) Words.say(near, w.host, Dangers.word(w.r.key, "gm.win"), Chatter.Kind.PACK, "", "");
			return;
		}
		p.next = Life.now + 140 + rnd(80);
		if (p.kind.equals("gifts")) {                                                                   // (3.7p: round the ring, once)
			if (p.step >= p.who.size()) { p.until = Math.min(p.until, Life.now + 100); return; }
			Live a = p.who.get(p.step), b = p.who.get((p.step + 1) % p.who.size()); p.next = Life.now + 240;
			for (Live l : p.who) { Life.S st = Life.STATES.get(l.host); st.moveTo = null; l.host.getNavigation().stop(); Vec3 to = l == a ? b.host.position() : a.host.position(); face(l.host, to); Life.hold(st, Care.toward(l.host.position(), to), 250); }
			Holidays.give(lv, p, a, b, near); p.step++;
			return;
		}
		// (a place kept, with a candle at it)
		if (p.gap != null && p.seat == null && p.gapAt != null) { p.seat = new Props.Prop(); p.seat.e = Props.spawn(lv, p.gapAt.add(0, 0.2, 0), "item_display:\"fixed\",transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[0.5f,0.5f,0.5f]}"); if (p.seat.e == null) p.gap = null; else { p.seat.e.getSlot(0).set(Props.stack("minecraft:candle")); Props.ALL.add(p.seat); } }
		if (p.gap != null && !p.kept && p.step >= 2 && near != null && Chatter.quiet(near)) {
			UUID o = UUID.fromString(p.host.r.owner); Live l = java.util.Collections.max(p.who, java.util.Comparator.comparingInt(x -> Ties.fond(o, x.r.key, p.gap)));
			if (Words.say(near, l.host, Ties.word(l.r.key, "tr.chair", p.gap), Chatter.Kind.PACK, "happy", "")) { p.kept = true; l.host.getLookControl().setLookAt(p.gapAt); return; }
		}
		if (DEBUG) net.blackmarket.companion.BMCompanion.LOG.info("PARTY {} at {}'s, step {}, {} there, heard by {}, quiet {}", p.kind, p.host.r.key, p.step, p.who.size(), near == null ? "nobody" : near.getScoreboardName(), near != null && Chatter.quiet(near));
		Live who = p.who.get(p.step % p.who.size()), other = p.who.get((p.step + 1) % p.who.size());
		p.step++;
		boolean heard = near != null && Chatter.quiet(near);
		for (Live l : p.who) {
			Life.S st = Life.STATES.get(l.host);
			Live at = l == who ? other : who;
			st.moveTo = null; l.host.getNavigation().stop();
			if (Care.on(st)) continue;                                                          // (it's got its cards, and it's turned to the table)
			st.lookId = at.host.getId(); st.lookUntil = Life.now + 200; face(l.host, at.host.position());
			if (!p.kind.equals("dance")) Life.hold(st, Care.toward(l.host.position(), at.host.position()), 240);
			if (l.prop != null && !l.prop.done) continue;
			switch (p.kind) {
				case "tea" -> { if (petLike(l.r.key)) break; if (Care.holds(st, "cup", "bm:tea_cup", Care.toward(l.host.position(), at.host.position()), Math.min(400, p.until - Life.now - 20))) break; hold(l, "bm:tea_cup", 400, "sip", false); if (biped(st)) Life.gesture(l.host, "sip", 380, -1); }
				case "eat" -> { if (Care.holds(st, "bite", "minecraft:" + Away.FOOD.getOrDefault(l.r.key, "bread"), Care.toward(l.host.position(), at.host.position()), Math.min(400, p.until - Life.now - 20))) break; hold(l, "minecraft:" + Away.FOOD.getOrDefault(l.r.key, "bread"), 400, "sip", false); if (biped(st)) Life.gesture(l.host, "sip", 380, -1); }
				case "books" -> { if (petLike(l.r.key)) break; if (Care.holds(st, "book", "minecraft:book", Care.toward(l.host.position(), at.host.position()), Math.min(400, p.until - Life.now - 20))) break; hold(l, "minecraft:book", 400, "", false); if (biped(st)) Life.gesture(l.host, "read", 380, -1); }
				case "game" -> { if (petLike(l.r.key)) break; if (!p.won && (p.mid == null || !Care.cards(st, p.mid, p.until - Life.now - 200))) { hold(l, "minecraft:paper", 400, "", false); if (biped(st)) Life.gesture(l.host, "read", 380, -1); } }
				case "meal" -> { if (Care.holds(st, "bite", Town.dish(p.star.r.key), Care.toward(l.host.position(), at.host.position()), Math.min(400, p.until - Life.now - 20))) break; hold(l, Town.dish(p.star.r.key), 400, "sip", false); if (biped(st)) Life.gesture(l.host, "sip", 380, -1); }
				case "project" -> { if (l == who) hold(l, Town.look(p.pr), 260, "", false); Life.gesture(l.host, l == who ? "scribble" : "point", 60, at.host.getId()); }
				case "bday" -> { if (l == p.star) hold(l, "minecraft:cake", 900, "", false); else Life.gesture(l.host, Life.chance(0.5) ? "cheer" : "hop", 30, p.star.host.getId()); Life.face(l.host, st.r, "happy", 160); if (l == p.star && p.step == 1) Life.particles(l.host, "minecraft:firework", 6); }
				case "trick" -> { if (l == p.host) { hold(l, "minecraft:cookie", 200, "", false); Life.gesture(l.host, "spread", 34, at.host.getId()); } else Life.gesture(l.host, l == who ? "cheer" : "hop", 30, p.host.host.getId()); }
				case "spa" -> Week.spa(p, l, who, other, st);
				case "dance" -> Life.gesture(l.host, Reactions.danceStyle(l.r.key), 190, -1);
				case "fit" -> Life.gesture(l.host, biped(st) ? "jacks" : st.r.animal() ? "playbow" : "hop", biped(st) ? 180 : 40, -1);
				default -> { if (l != who && !Life.busy(st)) Life.gesture(l.host, new String[] { "laugh", "nod", "tilt" }[rnd(3)], 30, who.host.getId()); }
			}
		}
		// (a story has a first half and a second: neither's lost because somebody else was talking)
		if (!heard && near != null && (p.kind.equals("recall") || p.kind.equals("trick")) && p.until - Life.now > 200) { p.step--; p.next = Life.now + 30; return; }
		if (!heard) return;
		String k = switch (p.kind) { case "gossip" -> "gp.gos"; case "tale" -> "gp.tale"; case "game" -> p.won ? "gp.gos" : "gm.play"; case "tea" -> Life.chance(0.5) ? "gp.gos" : "ac.tea"; case "eat" -> Life.chance(0.5) ? "gp.tale" : "ac.snack"; case "books" -> "ac.read"; case "spa" -> "sp.say"; case "dance" -> "jk.love"; default -> "ac.fit"; };
		if (k.equals("gp.gos") && !p.kind.equals("game") && News.party(near, p.who, who, other)) return;
		String line = switch (p.kind) {
			case "meal" -> who == p.star ? Dangers.word(who.r.key, "gp.tale") : Ties.word(who.r.key, "ry.eat", p.star.r.key);
			case "trick" -> who == p.host ? Ties.word(who.r.key, "hd.treat", other.r.key) : Ties.word(who.r.key, "hd.trick", p.host.r.key);
			case "newyear" -> Dangers.word(who.r.key, "gp.tale");
			case "recall" -> {
				if (p.step % 2 == 1) { var m = shared(who); if (m.isEmpty() && p.made) m = List.of(new Hobbies.Memory("storm", "the night of that storm", "")); if (m.isEmpty()) { p.step++; p.next = Life.now + 20; yield null; } p.mem = m.get(rnd(m.size())); p.next = Life.now + 200; yield Rooms.with(Dangers.word(who.r.key, "rm.tell"), "{what}", p.mem.what()); }
				if (p.mem == null) yield null;
				p.mem = null; p.next = Life.now + 200; yield Ties.word(who.r.key, "rm.no", p.who.get((p.step - 2) % p.who.size()).r.key);
			}
			case "project" -> Town.fill(who.r.key, "pj.do", p.pr, other.r.key);
			case "bday" -> who == p.star ? Dangers.word(who.r.key, "tr.mine") : Ties.word(who.r.key, "tr.wish", p.star.r.key);
			default -> Dangers.word(who.r.key, k);
		};
		if (line == null) return;
		if (line.contains("{who}")) { String w = absent(p); if (w == null) return; line = Pron.fill(line.replace("{who}", w), Pron.of(keyOf(w))); }
		Words.say(near, who.host, line, Chatter.Kind.PACK, "", "");
	}

	private static String keyOf(String name) { for (var i : net.blackmarket.companion.body.Crew.everyone()) if (i.name().equals(name)) return i.key(); return ""; }

	/** somebody who isn't there to hear it */
	private static String absent(Party p) {
		List<String> can = new ArrayList<>();
		for (Roster.F f : Roster.all()) if (p.who.stream().noneMatch(l -> l.r.key.equals(f.key)) && !f.key.equals("gem") && !f.key.equals("fract")) can.add(f.name);
		return can.isEmpty() ? null : can.get(rnd(can.size()));
	}

	/** (/bmcompanion town) */
	static boolean recall(ServerLevel lv, Live l) { l.nextParty = 0; force = recall = true; try { gather(lv, l); } finally { force = recall = false; } return PARTIES.containsKey(l.id); }
	static void finish(Live l) { Party p = party(l); if (p != null) over(p); }
	static void breakUp(Live l) { Party p = party(l); if (p != null && !Town.busy(p.kind)) over(p); }
	private static void over(Party p) {
		PARTIES.remove(p.host.id);
		if (p.seat != null) p.seat.discard();
		UUID own = UUID.fromString(p.host.r.owner);
		for (Live a : p.who) for (Live b : p.who) if (a.r.key.compareTo(b.r.key) < 0 && a.host != null && b.host != null && Life.STATES.get(a.host) instanceof Life.S x && Life.STATES.get(b.host) instanceof Life.S y) Ties.closer(own, x, y, p.kind.equals("bday") || p.kind.equals("game") ? 5 : 3);
		if (p.pr != null && p.step > 2 && p.host.host != null && p.host.host.level() instanceof ServerLevel lv) Town.worked(lv, p.host, p.who, p.pr);
		if (p.kind.equals("meal") && p.star != null && p.star.host != null && p.star.host.level() instanceof ServerLevel lv) Town.eaten(lv, p.star, p.who);
		if (p.kind.equals("bday") && p.star != null) Ties.feel(own, p.star.r.key, "buzz", "their birthday", 9000);
		if (p.kind.equals("spa")) Week.after(p);
		if (p.kind.equals("bake")) Baking.over(p);
		if (p.kind.equals("ghost")) { for (Live l : p.who) unsit(l); Nights.after(p); }
		if (p.step > 0 || p.kind.equals("band")) for (Live l : p.who) Welcome.did(l, Welcome.called(p.kind));
		if (p.kind.equals("recall") && p.step > 2) for (Live l : p.who) if (l.host != null && Life.STATES.get(l.host) instanceof Life.S st) { Life.particles(l.host, "minecraft:heart", 2); Hearts.feel(st, 4); }
		for (Live l : p.who) { if (l.prop != null) { if (!l.prop.done) l.prop.discard(); l.prop = null; } if (l.host != null && Life.STATES.get(l.host) != null) { Life.letGo(Life.STATES.get(l.host)); Care.end(Life.STATES.get(l.host)); Life.gesture(l.host, "stop", 0, -1); Life.end(Life.STATES.get(l.host)); l.nextAct = Life.now + 100 + rnd(100); } }
	}

	// ================================================================ each second, and between
	/** (Rooms.live) the things that come to it, rather than it to them: true, it's busy with that */
	static boolean live(ServerLevel lv, Live l, Life.S st, ServerPlayer near, boolean close) {
		if (party(l) != null) return true;
		if (st == null) return false;
		if (l.r.owner.equals(near.getUUID().toString()) && !near.isSpectator() && l.scan.cells.contains(near.blockPosition())) Hobbies.day(l);
		if (l.h.seenId != null && l.scan != null && Rooms.has(l.scan, l.h.seenId) && close && st.lying == 0 && Chatter.quiet(near)) {
			String line = Dangers.word(l.r.key, "v.got"), t = l.h.seen;
			if (line == null || t == null || Words.say(near, l.host, Rooms.with(line, "{thing}", t), Chatter.Kind.ANSWER, "happy", "cheer")) { l.h.seenId = null; Rooms.dirty = true; }
		}
		if (Life.now % 100 < 20) chest(lv, l);                                                    // (which one's its own)
		if (l.visiting == null && RoomDays.live(lv, l, st, near, close)) return false;
		if (l.visiting == null && Pets.live(lv, l, st, near, close)) return false;
		if (l.visiting == null) music(lv, l, st, near, close);
		return false;
	}

	/** (Rooms.tick) */
	static void tick(MinecraftServer s) {
		if (Life.now % 4 == 0) for (ServerPlayer p : s.getPlayerList().getPlayers()) try { lids(p); } catch (Exception x) { LOOKS.remove(p.getUUID()); }
		if (!LIDS.isEmpty()) for (var e : List.copyOf(LIDS.entrySet())) if (Life.now >= e.getValue()) { if (lidsIn != null && lidsIn.isLoaded(e.getKey())) lid(lidsIn, e.getKey(), false); LIDS.remove(e.getKey()); }
		if (Life.now % 10 == 4) Pets.escort(s);
		if (Life.now % 20 != 9) return;
		for (Live l : List.copyOf(Rooms.LIVE.values())) if (l.host != null && l.host.level() instanceof ServerLevel lv && !Rooms.dread(s, lv) && !(Rooms.night(lv) && lv.getServer().overworld().getDefaultClockTime() % 24000L > 16000)) gather(lv, l);
		for (Party p : List.copyOf(PARTIES.values())) { if (p.host.host == null || !(p.host.host.level() instanceof ServerLevel lv)) over(p); else run(s, lv, p); }
	}

	static void stopping() { PARTIES.clear(); LOOKS.clear(); DISCS.clear(); if (lidsIn != null) for (BlockPos b : List.copyOf(LIDS.keySet())) lid(lidsIn, b, false); LIDS.clear(); lidsIn = null; }
}
