package net.blackmarket.companion.guard;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 3.2l: PROTECTED GROUND, KEPT - the owner: "use the mod to ensure structures get protected like they're supposed to? adventure
 * mode enforcement has been broken for a long time in the datapack."
 *
 * The datapack protects a place by switching a Survival player in it to Adventure (guard.py), and only while they stand where it
 * looks (a market's own floor, near its marker): a switch that doesn't stick, a block reached from just outside, a player on a
 * block of their own - and the walls come down. With the mod the ground itself is protected, by the game's own Adventure rules
 * (a tool's can_break, an item's can_place_on still work), whatever mode the player is in:
 *   THE TAGS    a player holding any place's tag (the datapack's way in gave it: bm.adv, bm.advs...) is under Adventure's rules
 *               everywhere until the place lets them go - so a switch that didn't stick no longer matters.
 *   THE GROUND  the blocks of every protected place are under them whoever reaches for them, from inside or out: within reach
 *               of a market's, crypt's or dungeon's marker (the radii the datapack's way in uses), a ship's beam, the Kingdom's
 *               marker; the Undercrown, the Armada, the Loom Sanctuary, the Locker Hall and the Lounge by their boxes; all of
 *               the Hollow Throne.
 *   BLASTS      an explosion breaks nothing of a protected place (a creeper at a market's wall, a boss's blast in a dungeon).
 * Creative and Spectator players are left alone, as in the datapack (an operator builds in Creative). phase289 checks at build
 * time that the datapack's places still stand where this says.
 */
public final class Guard {
	private Guard() {}

	/** the datapack's places' tags (guard.IN) */
	public static final Set<String> TAGS = Set.of("bm.adv", "bm.advs", "bm.kadv", "bm.uadv", "bm.aadv", "bm.kbadv", "bm.lkadv", "bm.lgadv", "bm.gvadv");

	/** a marker's ground: its tag, how far it reaches, and where from (an offset from the marker) */
	record Ring(String tag, double r, Vec3 off) {}
	static final List<Ring> RINGS = List.of(
		new Ring("bm.zone_m", 30, Vec3.ZERO),            // (a market - zone/tick: 28 to come in, 30 to leave)
		new Ring("bm.zone_c", 32, Vec3.ZERO),            // (a crypt)
		new Ring("bm.zone_d", 36, Vec3.ZERO),            // (a dungeon)
		new Ring("bm.kingdom", 33, new Vec3(0, -4, -6))); // (the Underwater Kingdom - p199)
	/** a ship's beam marker: the box round it (p148: ~-25 ~-5 ~-25, dx 50 dy 19 dz 50) */
	static final String[] SHIPS = {"bm.tbeam", "bm.tbeam_red"};

	/** fixed boxes: dimension, from, to (inclusive) */
	record Box(String dim, int x0, int y0, int z0, int x1, int y1, int z1) {
		boolean has(BlockPos p) { return p.getX() >= x0 && p.getX() <= x1 && p.getY() >= y0 && p.getY() <= y1 && p.getZ() >= z0 && p.getZ() <= z1; }
	}
	static final List<Box> BOXES = List.of(
		new Box("minecraft:the_nether", 2560, 6, -2560, 2783, 117, -2337),       // (the Undercrown - p237)
		new Box("minecraft:the_end", 2560, 150, -3328, 2799, 245, -3089),        // (the Armada - p241)
		new Box("minecraft:overworld", -2600, 262, 2600, -2574, 292, 2626),      // (the Loom Sanctuary - p253)
		new Box("bm:gutter", -256, 60, -256, -241, 72, -241),                    // (the Locker Hall - p84)
		new Box("bm:gutter", -321, 60, -257, -295, 80, -231));                   // (the Lounge - p121)
	static final Set<String> WHOLE = Set.of("bm:hollow_throne");

	static String dim(Level l) { return l.dimension().identifier().toString(); }

	/** is this block part of a protected place? */
	public static boolean ground(Level l, BlockPos pos) {
		String d = dim(l);
		if (WHOLE.contains(d)) return true;
		for (Box b : BOXES) if (b.dim.equals(d) && b.has(pos)) return true;
		Vec3 at = Vec3.atCenterOf(pos);
		for (Marker m : l.getEntitiesOfClass(Marker.class, new AABB(at, at).inflate(40), m -> !m.entityTags().isEmpty())) {
			Set<String> t = m.entityTags();
			for (Ring r : RINGS)
				if (t.contains(r.tag) && m.position().add(r.off).distanceTo(at) <= r.r) return true;
			for (String s : SHIPS)
				if (t.contains(s)) {
					Vec3 o = m.position().add(-25, -5, -25);
					if (at.x >= o.x && at.x <= o.x + 51 && at.y >= o.y && at.y <= o.y + 20 && at.z >= o.z && at.z <= o.z + 51) return true;
				}
		}
		return false;
	}

	/** anywhere near a protected place (an explosion's quick look before it checks block by block) */
	public static boolean near(Level l, Vec3 at) {
		String d = dim(l);
		if (WHOLE.contains(d)) return true;
		BlockPos c = BlockPos.containing(at);
		for (Box b : BOXES) if (b.dim.equals(d) && new Box(d, b.x0 - 16, b.y0 - 16, b.z0 - 16, b.x1 + 16, b.y1 + 16, b.z1 + 16).has(c)) return true;
		return !l.getEntitiesOfClass(Marker.class, new AABB(at, at).inflate(56), m -> {
			Set<String> t = m.entityTags();
			for (Ring r : RINGS) if (t.contains(r.tag)) return true;
			for (String s : SHIPS) if (t.contains(s)) return true;
			return false;
		}).isEmpty();
	}

	/** is this player held to Adventure's rules at this block? */
	public static boolean holds(Player p, Level l, BlockPos pos) {
		if (!(p instanceof ServerPlayer sp) || sp.isCreative() || sp.isSpectator()) return false;
		for (String t : sp.entityTags()) if (TAGS.contains(t)) return true;
		return ground(l, pos);
	}

	static final Map<UUID, Long> TOLD = new HashMap<>();

	/** a refusal, said now and then (as the datapack's own word on the way in) */
	public static void tell(Player p) {
		if (!(p instanceof ServerPlayer sp) || sp.gameMode() == net.minecraft.world.level.GameType.ADVENTURE) return;
		long t = sp.level().getServer().getTickCount();
		Long last = TOLD.get(sp.getUUID());
		if (last != null && t - last < 60) return;
		TOLD.put(sp.getUUID(), t);
		sp.sendSystemMessage(Component.literal("Protected ground: blocks cannot be broken or placed here.")
			.withStyle(s -> s.withColor(TextColor.fromRgb(0x00aaaa))), true);
	}
}
