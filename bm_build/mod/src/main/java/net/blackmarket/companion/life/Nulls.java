package net.blackmarket.companion.life;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.ScoreHolder;

/** 6.8: who's Nullified (the pack's bm.nul: ticks left), looked at once a tick (NullifiedMixin asks for every effect anybody's given) */
public final class Nulls {
	private Nulls() {}
	private static final Set<UUID> ON = new HashSet<>();
	public static boolean on(ServerPlayer p) { return !ON.isEmpty() && ON.contains(p.getUUID()); }
	static void tick(MinecraftServer s) { ON.clear(); var o = s.getScoreboard().getObjective("bm.nul"); if (o != null) for (ServerPlayer p : s.getPlayerList().getPlayers()) { var i = s.getScoreboard().getPlayerScoreInfo(ScoreHolder.forNameOnly(p.getScoreboardName()), o); if (i != null && i.value() > 0) ON.add(p.getUUID()); } }
}
