package net.blackmarket.companion.life;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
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
 * 3.7o: WHAT THEY MAKE OF WHAT'S IN THE ROOM. The owner: "followers should be able to play with and ring bells"; "Give followers interactions with: framed clocks, cakes ... empty flower pots, they may fill them on their own. If a flower pot has a plant in it, they will water it
 * sometimes ... dried ghasts (may lovingly nickname or desire to give it water), note blocks, copper golems (alive and statue form), Dragon egg ... buttons or levers, they may press or pull them out of curiosity (can be disabled in their room UI). Ensure protection against too much
 * repetition and competing tasks."
 *   It's a room task like any other ("ac:fd <kind>"), so nobody's at two things at once; one follower to a thing; each thing once a day for each of them, and not again by anybody for a few minutes (AGAIN); each kind a time or two a day (Habits); and all of it together, five a day.
 *   Nothing's used up or broken: a cake's only sniffed, an egg only looked at, a note block plays the note it's on, a ghast isn't watered (that's for you), a lever goes back where it was. What does change is an empty flower pot, which is what was asked for.
 */
final class Fiddle {
	private Fiddle() {}

	static final List<String> KINDS = List.of("bell", "clock", "cake", "pot", "water", "ghast", "note", "golem", "statue", "egg", "press");
	private static final int AGAIN = 3600, ADAY = 5;                                    // (and between any two: Habits' "fd")
	record Thing(String kind, BlockPos at, CopperGolem who) {}
	private static final Map<Rooms.Live, Thing> AT = new java.util.WeakHashMap<>();
	private static final Map<BlockPos, Integer> LAST = new HashMap<>();
	private static final String[] NAMES = { "Wheezy", "Raisin", "Little Cloud", "Dusty", "Puff", "Crouton", "Pickle", "Captain Crumbs", "Tumbleweed", "Noodle", "Sir Floats", "Peanut", "Whisper", "Moonpie", "Gus", "Prune" };
	private static final Block[] FLOWERS = { Blocks.POTTED_DANDELION, Blocks.POTTED_POPPY, Blocks.POTTED_BLUE_ORCHID, Blocks.POTTED_ALLIUM, Blocks.POTTED_AZURE_BLUET, Blocks.POTTED_RED_TULIP, Blocks.POTTED_ORANGE_TULIP, Blocks.POTTED_WHITE_TULIP, Blocks.POTTED_PINK_TULIP, Blocks.POTTED_OXEYE_DAISY, Blocks.POTTED_CORNFLOWER, Blocks.POTTED_FERN, Blocks.POTTED_CACTUS };
	private static final Map<String, Block> OWN = Map.of("dennis", Blocks.POTTED_BROWN_MUSHROOM, "bloo", Blocks.POTTED_OAK_SAPLING, "ashur", Blocks.POTTED_CRIMSON_FUNGUS, "kw", Blocks.POTTED_WITHER_ROSE, "tul", Blocks.POTTED_FERN, "celi", Blocks.POTTED_BLUE_ORCHID, "emma", Blocks.POTTED_PINK_TULIP);

	static void stopping() { LAST.clear(); AT.clear(); }

	/** what it's called a dried ghast: always the same one, for the same one */
	static String name(Rooms.Live l, BlockPos b) { return NAMES[Math.floorMod(b.hashCode() * 31 + l.r.key.hashCode(), NAMES.length)]; }

	private static String kind(ServerLevel lv, BlockPos b, BlockState s, Rooms.Live l) {
		Block k = s.getBlock();
		if (k instanceof BellBlock) return "bell";
		if (k instanceof CakeBlock || k instanceof CandleCakeBlock) return "cake";
		if (k == Blocks.FLOWER_POT) return "pot";
		if (k instanceof FlowerPotBlock) return "water";
		if (k instanceof DriedGhastBlock) return "ghast";
		if (k instanceof NoteBlock) return lv.getBlockState(b.above()).isAir() ? "note" : null;
		if (k instanceof CopperGolemStatueBlock) return "statue";
		if (k instanceof DragonEggBlock) return "egg";
		if (k instanceof ButtonBlock || k instanceof LeverBlock) return l.h != null && l.h.handsOff || s.getValue(BlockStateProperties.POWERED) && k instanceof ButtonBlock ? null : "press";
		return null;
	}

	/** (RoomLife.choose) something in here it hasn't been at lately, or null. (only: that kind, however lately: /bmcompanion athome) */
	static Thing pick(ServerLevel lv, Rooms.Live l, String only) {
		UUID o = UUID.fromString(l.r.owner);
		if (l.scan == null || only == null && (Habits.count(o, l.r.key, "fd") >= ADAY || !Habits.may(l, "fd"))) return null;
		List<Thing> all = new ArrayList<>(); Set<BlockPos> seen = new HashSet<>(); AABB box = null;
		for (BlockPos c : l.scan.cells) {
			box = box == null ? new AABB(c) : box.minmax(new AABB(c));
			for (int i = -1; i < 6; i++) {
				BlockPos b = i < 0 ? c : c.relative(Direction.values()[i]);
				if (!seen.add(b)) continue;
				String k = kind(lv, b, lv.getBlockState(b), l);
				if (k != null) all.add(new Thing(k, b.immutable(), null));
			}
		}
		for (ItemFrame f : l.scan.hung) if (f.isAlive() && f.getItem().is(Items.CLOCK)) all.add(new Thing("clock", f.blockPosition(), null));
		if (box != null) for (CopperGolem g : lv.getEntitiesOfClass(CopperGolem.class, box, x -> x.isAlive())) if (l.scan.cells.contains(g.blockPosition())) all.add(new Thing("golem", g.blockPosition(), g));
		boolean asleep = Rooms.night(lv) || Life.STATES.values().stream().anyMatch(s -> s.lying != 0 && s.f.level() == lv && s.f.distanceToSqr(l.host) < 20 * 20);
		all.removeIf(t -> only != null ? !t.kind.equals(only) : !Dangers.has(l.r.key, "fd." + t.kind) || !Habits.may(l, "ac:fd " + t.kind) || !Habits.may(l, "fd[" + key(t) + "]") || Life.now < LAST.getOrDefault(t.at, 0)
			|| asleep && (t.kind.equals("bell") || t.kind.equals("note")) || taken(l, t));
		if (all.isEmpty()) return null;
		// (one of each kind first: a wall of flower pots isn't all there is to do)
		List<String> kinds = new ArrayList<>(new HashSet<>(all.stream().map(Thing::kind).toList())); String k = kinds.get(Rooms.rnd(kinds.size()));
		all.removeIf(t -> !t.kind.equals(k)); Collections.shuffle(all);
		return all.get(0);
	}
	private static String key(Thing t) { return t.who != null ? t.who.getUUID().toString() : t.kind + " " + t.at.toShortString(); }
	private static boolean taken(Rooms.Live l, Thing t) { for (Rooms.Live o : Rooms.LIVE.values()) if (o != l && o.at != null && !o.task.isEmpty() && o.at.equals(t.at)) return true; return false; }

	static boolean go(ServerLevel lv, Rooms.Live l, Life.S st, String only) {
		Thing t = pick(lv, l, only);
		if (t == null || !RoomLife.over(l, st, "fd " + t.kind, t.at)) return false;
		AT.put(l, t);
		return true;
	}

	private static final java.util.Random RNG = new java.util.Random();
	private static void at(Life.S st, String what, BlockPos b, double up) { Life.at(st.f, String.format(java.util.Locale.ROOT, what, b.getX() + 0.5, b.getY() + up, b.getZ() + 0.5)); }

	/** it's there: how long it'll be at it (0: it's gone) */
	static int begin(ServerLevel lv, Rooms.Live l, Life.S st, ServerPlayer near, boolean close) {
		Thing t = AT.get(l);
		if (t == null || !still(lv, l, t)) return 0;
		LAST.put(t.at, Life.now + AGAIN); Habits.did(l, "fd"); Habits.did(l, "fd[" + key(t) + "]");
		boolean arms = st.r.kind.equals("biped") || st.r.kind.equals("robe");
		Life.gesture(st.f, switch (t.kind) { case "clock", "statue" -> "tilt"; case "egg", "cake" -> arms ? "headdown" : "sniff"; case "golem" -> arms ? "wave" : "tilt"; case "bell", "press" -> arms ? "slap" : "hop"; default -> arms ? "scribble" : "sniff"; }, t.kind.equals("bell") || t.kind.equals("press") ? 18 : 40, t.who == null ? -1 : t.who.getId());
		if (t.who != null) { st.lookId = t.who.getId(); st.lookUntil = Life.now + 120; }
		if (close && Life.chance(0.65) && Chatter.quiet(near)) {
			String w = Dangers.word(l.r.key, "fd." + t.kind);
			if (w != null) Words.say(near, st.f, Rooms.with(w, "{name}", name(l, t.at)), Chatter.Kind.ANSWER, t.kind.equals("ghast") ? "sad" : t.kind.equals("egg") ? "surprised" : "happy", "");
		}
		return switch (t.kind) { case "bell" -> 90; case "note" -> 110; case "press" -> 100; case "golem", "water", "ghast" -> 120; default -> 100; };
	}
	private static boolean still(ServerLevel lv, Rooms.Live l, Thing t) {
		if (t.who != null) return t.who.isAlive() && t.who.distanceTo(l.host) < 4;
		if (t.kind.equals("clock")) return l.scan.hung.stream().anyMatch(f -> f.isAlive() && f.getItem().is(Items.CLOCK) && f.blockPosition().equals(t.at));
		return t.kind.equals(kind(lv, t.at, lv.getBlockState(t.at), l)) || t.kind.equals("press");
	}

	/** (RoomLife.during, each second: k, from 1) false: that's that */
	static boolean during(ServerLevel lv, Rooms.Live l, Life.S st, int k) {
		Thing t = AT.get(l);
		if (t == null || k > 1 && !t.kind.equals("pot") && !still(lv, l, t)) return false;
		BlockState s = lv.getBlockState(t.at);
		boolean arms = st.r.kind.equals("biped") || st.r.kind.equals("robe");
		switch (t.kind) {
			case "bell" -> { if (k <= 2 && s.getBlock() instanceof BellBlock b) { if (k == 2) Life.gesture(st.f, arms ? "slap" : "hop", 18, -1); ring(b, s, lv, t.at, st); if (k == 2) Life.face(st.f, st.r, "happy", 80); } }
			case "clock" -> { if (k == 2) Life.gesture(st.f, "nod", 24, -1); if (k == 1 || k == 3) at(st, "playsound minecraft:block.lever.click neutral @a[distance=..8] %.2f %.2f %.2f 0.15 2", t.at, 0.5); }
			case "cake" -> { if (k == 1) at(st, "particle minecraft:heart %.2f %.2f %.2f 0.2 0.1 0.2 0 2", t.at, 0.9); if (k == 2) Life.at(st.f, "playsound minecraft:entity.fox.sniff neutral @a[distance=..8] ~ ~ ~ 0.4 1.5"); if (k == 3) Life.gesture(st.f, arms ? "clap" : "hop", 24, -1); }
			case "pot" -> { if (k == 2 && s.is(Blocks.FLOWER_POT)) {
				Block f = OWN.getOrDefault(l.r.key, null); if (f == null || RNG.nextInt(3) == 0) f = FLOWERS[RNG.nextInt(FLOWERS.length)];
				lv.setBlock(t.at, f.defaultBlockState(), 3);
				// (its own doing: nobody in here thanks you for it, or misses the empty pot)
				String id = BuiltInRegistries.BLOCK.getKey(f).getPath();
				for (Rooms.Live o : Rooms.LIVE.values()) if (o.scan != null && o.h != null && o.scan.cells.contains(l.host.blockPosition())) { o.h.kinds.add(id); o.h.talked.add(id); o.scan.loved.remove("flower_pot"); o.scan.many.remove("flower_pot"); o.scanAt = -1000; }
				Rooms.dirty = true;
				at(st, "playsound minecraft:block.grass.place neutral @a[distance=..12] %.2f %.2f %.2f 0.7 1.2", t.at, 0.3); at(st, "particle minecraft:happy_villager %.2f %.2f %.2f 0.2 0.2 0.2 0 5", t.at, 0.6);
			} }
			case "water" -> { if (k <= 4) { at(st, "particle minecraft:falling_water %.2f %.2f %.2f 0.12 0.05 0.12 0 7", t.at, 1.0); if (k % 2 == 1) at(st, "playsound minecraft:item.bottle.empty neutral @a[distance=..10] %.2f %.2f %.2f 0.4 1.3", t.at, 0.5); } if (k == 5) at(st, "particle minecraft:happy_villager %.2f %.2f %.2f 0.2 0.2 0.2 0 3", t.at, 0.6); }
			case "ghast" -> { if (k == 2) Life.gesture(st.f, arms ? "scribble" : "lean", 40, -1); if (k == 3) at(st, "particle minecraft:heart %.2f %.2f %.2f 0.25 0.1 0.25 0 2", t.at, 0.9); if (k == 4) at(st, "playsound minecraft:entity.ghastling.ambient neutral @a[distance=..10] %.2f %.2f %.2f 0.25 1.1", t.at, 0.5); }
			case "note" -> { if (k <= 4) { lv.blockEvent(t.at, s.getBlock(), 0, 0); if (k == 3) Duo.later(10, () -> { if (lv.getBlockState(t.at).is(s.getBlock())) lv.blockEvent(t.at, s.getBlock(), 0, 0); }); } if (k == 5) Life.face(st.f, st.r, "happy", 60); }
			case "golem" -> { Life.hold(st, Care.toward(st.f.position(), t.who.position()), 40); if (k == 2) { at(st, "particle minecraft:heart %.2f %.2f %.2f 0.2 0.1 0.2 0 2", t.who.blockPosition(), 1.2); Life.gesture(st.f, arms ? "clap" : "hop", 26, t.who.getId()); } }
			case "statue" -> { if (k == 2) at(st, "playsound minecraft:item.brush.brushing.generic neutral @a[distance=..10] %.2f %.2f %.2f 0.3 1.3", t.at, 0.5); if (k == 3) at(st, "particle minecraft:wax_on %.2f %.2f %.2f 0.2 0.3 0.2 0 5", t.at, 0.6); }
			case "egg" -> { if (k % 2 == 1) at(st, "particle minecraft:portal %.2f %.2f %.2f 0.3 0.3 0.3 0.2 8", t.at, 0.6); if (k == 3) Life.gesture(st.f, "tilt", 30, -1); }
			case "press" -> {
				if (k == 1 && s.getBlock() instanceof ButtonBlock b && !s.getValue(BlockStateProperties.POWERED)) b.press(s, lv, t.at, null);
				if (k == 1 && s.getBlock() instanceof LeverBlock v) {
					boolean was = s.getValue(BlockStateProperties.POWERED); v.pull(s, lv, t.at, null);
					// (and back as it was, whatever else comes up in the meantime)
					Duo.later(60, () -> { BlockState now = lv.getBlockState(t.at); if (now.getBlock() == v && now.getValue(BlockStateProperties.POWERED) != was) { if (l.task.equals("ac:fd press")) Life.gesture(st.f, arms ? "slap" : "hop", 18, -1); v.pull(now, lv, t.at, null); } });
				}
				if (k == 2) { Life.face(st.f, st.r, "surprised", 50); Life.gesture(st.f, "lookup", 24, -1); }
			}
			default -> { }
		}
		return true;
	}
	private static void ring(BellBlock b, BlockState s, ServerLevel lv, BlockPos at, Life.S st) {
		Direction d = Direction.getApproximateNearest(st.f.position().subtract(Vec3.atCenterOf(at)).multiply(1, 0, 1));
		b.attemptToRing(st.f, lv, at, d);
	}
}
