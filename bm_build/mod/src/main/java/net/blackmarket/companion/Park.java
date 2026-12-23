package net.blackmarket.companion;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** 3.4m: NOBODY IS SAVED INSIDE THE PACK'S WORLDS. The Gutter and the Hollow Throne are the datapack's dimensions: with the pack
 *  gone (a later Minecraft it never caught up with), a player saved in one comes back in the Overworld at the same coordinates -
 *  high in the air, or inside the rock. So whenever a player standing in a pack dimension is written to their player file
 *  (a logout, an autosave, the stop), the file says: the Overworld's spawn, on the ground. Where they really were rides along in
 *  a plain entity tag (bm.park=<dimension>@x,y,z,yaw,pitch), which vanilla keeps and ignores. Only the file changes: in the game,
 *  `data get`, the pack, nothing sees it.
 *  Back with the Companion: the moment they join, the tag puts them back where they were (at the start of the next tick, before the pack's).
 *  Without it: they wake at the Overworld's spawn, safe - the pack's own ways out of its worlds would have brought them there
 *  anyway. */
public final class Park {
	public static final String TAG = "bm.park=";
	/** (the Overworld spot the file gets, while one player is being written - read by ParkSaveMixin) */
	public static final ThreadLocal<Vec3> SPOT = new ThreadLocal<>();

	private static final List<ServerPlayer> JOINED = new ArrayList<>();

	public static boolean packWorld(Level l) { return "bm".equals(l.dimension().identifier().getNamespace()); }

	/** PlayerDataStorage.save, before: a player in a pack world gets the tag and the spot. */
	public static void before(ServerPlayer p) {
		clear(p);
		if (!packWorld(p.level())) return;
		ServerLevel ow = p.level().getServer().overworld();
		BlockPos s = ow.getRespawnData().pos();
		ow.getChunk(s.getX() >> 4, s.getZ() >> 4);              // (the height is only known with the chunk loaded: unloaded, it reads the world's floor)
		int y = ow.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, s.getX(), s.getZ());
		if (y <= ow.getMinY()) y = s.getY();
		SPOT.set(new Vec3(s.getX() + 0.5, y, s.getZ() + 0.5));
		p.addTag(TAG + p.level().dimension().identifier() + "@" + String.format(Locale.ROOT, "%.3f,%.3f,%.3f,%.1f,%.1f",
				p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot()));
	}

	/** ...and after: the live player as it was. */
	public static void after(ServerPlayer p) { SPOT.remove(); clear(p); }

	private static void clear(ServerPlayer p) {
		for (String t : new ArrayList<>(p.entityTags())) if (t.startsWith(TAG)) p.removeTag(t);
	}

	/** Joining: a parked player goes back where they were (if that world is here). */
	static void unpark(ServerPlayer p) {
		String park = null;
		for (String t : new ArrayList<>(p.entityTags())) if (t.startsWith(TAG)) { park = t; p.removeTag(t); }
		if (park == null) return;
		try {
			String[] dp = park.substring(TAG.length()).split("@", 2);
			String[] v = dp[1].split(",");
			ServerLevel l = p.level().getServer().getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.parse(dp[0])));
			if (l == null) return;
			p.teleportTo(l, Double.parseDouble(v[0]), Double.parseDouble(v[1]), Double.parseDouble(v[2]), Set.of(),
					Float.parseFloat(v[3]), Float.parseFloat(v[4]), false);
		} catch (RuntimeException e) { BMCompanion.LOG.warn("Black Market: couldn't put {} back ({})", p.getScoreboardName(), park, e); }
	}

	public static void init() {
		// (3.6w, the owner: "mobs appearing and floating around in the hollow throne... as if the game is rendering mobs from the overworld". JOIN comes before the game has put the player in their
		//  world: moved then, they were put in the Overworld as well, and stood in both, its mobs spawning round them and shown to them. So they're moved at the start of the next tick, before the pack's.)
		ServerPlayConnectionEvents.JOIN.register((h, sender, server) -> { if (h.player.entityTags().stream().anyMatch(t -> t.startsWith(TAG))) JOINED.add(h.player); });
		ServerTickEvents.START_SERVER_TICK.register(s -> {
			if (JOINED.isEmpty()) return;
			List<ServerPlayer> now = new ArrayList<>(JOINED); JOINED.clear();
			for (ServerPlayer p : now) if (!p.hasDisconnected() && s.getPlayerList().getPlayer(p.getUUID()) == p) unpark(p);
		});
	}

	private Park() {}
}
