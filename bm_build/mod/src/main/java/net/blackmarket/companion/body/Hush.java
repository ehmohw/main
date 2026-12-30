package net.blackmarket.companion.body;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreHolder;

import java.util.ArrayList;
import java.util.List;

/**
 * 3.5y: WHERE NOTHING RISES. The owner: Dread Nights with nothing but Stalkers, "with the use of the mod" - the pack could only throw a monster away once
 * it had spawned, and the game made another - and never by going peaceful, which takes the monsters people have named. So the game's own spawner is
 * asked first (HushSpawnMixin, HushCustomMixin, HushSpawnerMixin): what it won't start, nobody has to clear up, and what's already in the world is never touched.
 *   A DREAD NIGHT        the whole Overworld: no natural spawns, phantoms, patrols, sieges or traders, and spawner blocks rest. (The pack summons its
 *                        Stalkers itself, and so its bosses, NPCs and followers: none of that asks the spawner. New land still comes with its animals.)
 *   THE DREAD TOTEM      no monster within 32 blocks of whoever carries it.
 *   THE GOLDEN DONADO    no monster in the 64 x 64 round it, at any height.
 */
public final class Hush {
	private Hush() {}

	private static final int R = 32;
	private static boolean night;
	private static final List<ServerPlayer> TOTEMS = new ArrayList<>();
	/** the game's phantoms, patrols, sieges and traders are being made now (HushCustomMixin) */
	public static boolean custom;

	public static void init() {
		Present.watch("bm.gstat");
		ServerTickEvents.START_SERVER_TICK.register(s -> {
			if (s.getTickCount() % 10 != 0) return;
			night = dread(s);
			TOTEMS.clear();
			for (ServerPlayer p : s.getPlayerList().getPlayers()) if (p.entityTags().contains("bm.dtot") && !p.isSpectator()) TOTEMS.add(p);
		});
	}

	private static boolean dread(MinecraftServer s) {
		Objective o = s.getScoreboard().getObjective("bm.bm");
		var i = o == null ? null : s.getScoreboard().getPlayerScoreInfo(ScoreHolder.forNameOnly("#dnight"), o);
		return i != null && i.value() >= 1;
	}

	/** a Dread Night here: nothing spawns at all */
	public static boolean still(ServerLevel l) { return night && l.dimension() == Level.OVERWORLD; }

	/** no monster may rise here: a totem or a Golden Donado is near */
	public static boolean warded(ServerLevel l, BlockPos at) {
		if (net.blackmarket.companion.life.Outside.still(l, at) || net.blackmarket.companion.life.Concert.still(l, at) || net.blackmarket.companion.life.Concert.duel(l, at)) return true;                      // (5.3: followers, out for the evening)
		for (ServerPlayer p : TOTEMS) if (p.level() == l && p.distanceToSqr(at.getX() + 0.5, at.getY(), at.getZ() + 0.5) <= R * R) return true;
		for (Entity e : Present.watched("bm.gstat")) if (e.level() == l && Math.abs(e.getX() - at.getX() - 0.5) <= R && Math.abs(e.getZ() - at.getZ() - 0.5) <= R) return true;
		return false;
	}
}
