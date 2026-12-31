package net.blackmarket.companion.life;

import net.blackmarket.companion.net.BmPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.scores.ScoreHolder;

/** 6.6: which of the special nights it is, for the music that goes with it (client NightMusic; night_music.py). (7.7, the owner: "i actually would like a tense dread night ambience": a Dread Night has one of its own now) */
final class Nightfall {
	private Nightfall() {}
	private static boolean on(MinecraftServer s, String who) { var o = s.getScoreboard().getObjective("bm.bm"); var i = o == null ? null : s.getScoreboard().getPlayerScoreInfo(ScoreHolder.forNameOnly(who), o); return i != null && i.value() >= 1; }
	static String which(MinecraftServer s) { return on(s, "#dnight") ? "dread" : on(s, "#inv") ? "invasion" : on(s, "#active") ? "blood" : on(s, "#lnight") ? "lucky" : ""; }
	/** (Life, every other second) */
	static void tick(MinecraftServer s) {
		String w = which(s); if (w.isEmpty()) return;
		CompoundTag t = new CompoundTag(); t.putString("screen", "night"); t.putString("k", w);
		for (ServerPlayer p : s.getPlayerList().getPlayers()) if (p.level().dimension() == Level.OVERWORLD && ServerPlayNetworking.canSend(p, BmPayload.ToClient.TYPE)) ServerPlayNetworking.send(p, new BmPayload.ToClient(t));
	}
}
