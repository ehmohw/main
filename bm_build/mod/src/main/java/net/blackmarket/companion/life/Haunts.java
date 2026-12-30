package net.blackmarket.companion.life;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 3.6l: WHAT THEY LIKE TO BE NEAR. The owner: "Have characters react to certain blocks they like, like Emma liking bookshelves because she likes reading, or Leo
 * enjoying being around smithing tables or anvils." While you're about the place, one of them now and then wanders over to something it's fond of, has a good look
 * at it, and says so; the first of a day does its heart good. What each likes is tastes.txt; the words are outdoors.txt's c.near. (Those left at a frame have
 * their own habits: Hearts.habit.)
 */
final class Haunts {
	private Haunts() {}

	private static final Map<Life.S, int[]> NEXT = new WeakHashMap<>();                // (when it may next go looking)
	private static final Map<Life.S, BlockPos> AT = new WeakHashMap<>();
	static void stopping() { NEXT.clear(); AT.clear(); }

	/** (Life, once a second) */
	static void tick(ServerLevel level, ServerPlayer p, Life.P pp, List<Life.S> crew, boolean fight) {
		var rng = ThreadLocalRandom.current();
		boolean settled = !fight && !Chatter.hushed(p) && pp.spot != null && Life.now - pp.spotSince > 120 && !pp.sleeping;
		for (Life.S st : crew) {
			if (!st.act.equals("haunt")) continue;
			BlockPos b = AT.get(st);
			if (fight || b == null || st.f.distanceTo(p) > 18 || !Tastes.likes(st.r.key, level.getBlockState(b))) { Life.end(st); continue; }
			if (!st.arrived) continue;
			st.f.getLookControl().setLookAt(Vec3.atCenterOf(b));
			if (st.stage == 0) {
				st.stage = 1; st.actUntil = Life.now + 200;
				Life.gesture(st.f, switch (rng.nextInt(3)) { case 0 -> "nod"; case 1 -> "tilt"; default -> st.r.animal() ? "wag" : "scribble"; }, 40, -1);
				Life.face(st.f, st.r, "happy", 90);
				Life.particles(st.f, "minecraft:happy_villager", 4);
				if (Words.say(p, st.f, Dangers.word(st.r.key, wild(level, b) ? "c.wild" : "c.near"), Chatter.Kind.REACT, "", "")) {
					Bonds.Memo m = Bonds.of(p.getUUID(), st.r.key);
					long day = Hearts.day(p);
					if (m.places.getOrDefault("haunt", -1L) != day) { m.places.put("haunt", day); Memory.gain(st, 2); Hearts.feel(st, 6); Bonds.touch(); }
				}
			}
		}
		if (!settled || crew.isEmpty() || rng.nextInt(6) != 0) return;
		List<Life.S> can = new ArrayList<>();
		for (Life.S st : crew) if (Life.free(st) && st.f.distanceTo(p) < 12 && Life.now >= NEXT.computeIfAbsent(st, x -> new int[] { Life.now + 200 + rng.nextInt(600) })[0]) can.add(st);
		Life.S st = Life.pick(can);
		if (st == null) return;
		NEXT.get(st)[0] = Life.now + 400;                                             // (nothing here: look again in a bit)
		BlockPos c = st.f.blockPosition(), best = null; double bd = 1e9;
		for (BlockPos b : BlockPos.betweenClosed(c.offset(-7, -1, -7), c.offset(7, 2, 7))) {
			double d = b.distSqr(c) + rng.nextInt(20);
			if (d < bd && Tastes.likes(st.r.key, level.getBlockState(b)) && Habits.may(st, thing(level, b)) && b.distSqr(p.blockPosition()) < 13 * 13) { bd = d; best = b.immutable(); }
		}
		if (best == null) return;
		Vec3 to = beside(level, best, st.f.position());
		if (to == null) return;
		NEXT.get(st)[0] = Life.now + 6000 + rng.nextInt(4000);
		AT.put(st, best); Habits.did(st, thing(level, best));                                     // (one of each kind a day)
		Life.begin(st, "haunt", 260);
		Life.go(st, to, 0.5, 0.65);
	}

	private static final List<String> GROWS = List.of("flower", "azalea", "petals", "snow", "ice", "magma", "sculk", "deepslate", "lava", "fire", "leaves", "moss", "log", "sapling", "berry", "coral", "kelp", "pickle", "cobweb", "amethyst", "glowstone", "shroomlight", "obsidian", "pumpkin", "melon", "leaf_litter", "oak", "grass_block", "redstone", "gold", "iron", "copper", "bush", "tulip", "rose", "lilac", "peony", "orchid", "dandelion", "poppy", "daisy", "wool");
	/** 5.9, the owner, of Ava among the cherry petals ("Now that's a kind thing to have by a door"): "Ava said this in the field?" Something that's come up by itself, with nothing anybody built within six blocks of it */
	static boolean wild(ServerLevel level, BlockPos b) {
		String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(b).getBlock()).getPath(); if (id.contains("pot") || id.contains("lantern") || GROWS.stream().noneMatch(id::contains)) return false;
		int made = 0; for (BlockPos q : BlockPos.betweenClosed(b.offset(-6, -2, -6), b.offset(6, 4, 6))) {
			var s = level.getBlockState(q); if (s.isAir()) continue; String k = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
			if (k.contains("planks") || k.contains("bricks") || k.contains("door") || k.contains("stairs") || k.contains("slab") || k.contains("glass") || k.contains("torch") || k.contains("lantern") || k.contains("fence") || k.contains("carpet") || k.contains("concrete") || k.contains("terracotta") && k.contains("glazed") || k.equals("dirt_path") || k.contains("stripped") || k.contains("crafting") || k.contains("chest") || k.contains("polished")) if (++made >= 3) return false;
		}
		return true;
	}
	private static String thing(ServerLevel level, BlockPos b) { return "haunt[" + net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(b).getBlock()).getPath() + "]"; }
	/** a place to stand by it: the nearest open side */
	static Vec3 beside(ServerLevel level, BlockPos b, Vec3 from) {
		Vec3 best = null; double bd = 1e9;
		for (Direction d : Direction.Plane.HORIZONTAL) for (int dy = 0; dy >= -2; dy--) {
			BlockPos at = b.relative(d).above(dy);
			if (!level.getBlockState(at.below()).isFaceSturdy(level, at.below(), Direction.UP) || !level.getBlockState(at).getCollisionShape(level, at).isEmpty()
				|| !level.getBlockState(at.above()).getCollisionShape(level, at.above()).isEmpty() || !level.getFluidState(at).isEmpty()) continue;
			double q = Vec3.atBottomCenterOf(at).distanceToSqr(from);
			if (q < bd) { bd = q; best = Vec3.atBottomCenterOf(at); }
		}
		return best;
	}
}
