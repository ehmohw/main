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
	private static boolean dreadNight;
	public static boolean on(ServerPlayer p) { return !ON.isEmpty() && ON.contains(p.getUUID()); }
	/** 8.0e: Dread Nights completely suppress Night Vision (including from custom armors) until the night ends. */
	public static boolean dreadNight(ServerPlayer p) { return dreadNight && p.level().dimension() == net.minecraft.world.level.Level.OVERWORLD && !p.isSpectator(); }
	/**
	 * 6.9, the owner: "Don't let darkness be spammed - same for Dread Mobs in general. it should occur as they spawn and as they enter phase II. Spammed darkness is unfair and annoying at this rate." Whoever it's from (a Dread mob's cold is every two seconds), it takes once, and then it's a minute before it takes again.
	 * Not the Warden's, nor a heist's, nor what a cutscene does (those are long ones, and there's one of each).
	 */
	private static final java.util.Map<UUID, int[]> DIM = new java.util.HashMap<>(); private static boolean ours;
	public static boolean dark(ServerPlayer p, int ticks) {
		if (ours || p.entityTags().contains("bm.gvp") || !p.level().getEntitiesOfClass(net.minecraft.world.entity.monster.warden.Warden.class, p.getBoundingBox().inflate(48)).isEmpty()) return true; int now = p.level().getServer().getTickCount(); int[] a = DIM.get(p.getUUID()); if (a != null && now >= a[0] && now - a[0] > 1 && now - a[0] < (ticks > 90 ? 200 : 1200)) return false; DIM.put(p.getUUID(), new int[] { now }); return true;
	}
	static void dim(ServerPlayer p, int ticks) { ours = true; try { p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DARKNESS, ticks, 0, false, false)); } finally { ours = false; } DIM.put(p.getUUID(), new int[] { p.level().getServer().getTickCount() }); }
	static void tick(MinecraftServer s) {
		ON.clear();
		var sb = s.getScoreboard();
		var bm = sb.getObjective("bm.bm");
		var dn = bm == null ? null : sb.getPlayerScoreInfo(ScoreHolder.forNameOnly("#dnight"), bm);
		dreadNight = dn != null && dn.value() >= 1;
		var o = sb.getObjective("bm.nul");
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			if (o != null) {
				var i = sb.getPlayerScoreInfo(ScoreHolder.forNameOnly(p.getScoreboardName()), o);
				if (i != null && i.value() > 0) ON.add(p.getUUID());
			}
			if (dreadNight(p) && p.hasEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION)) {
				p.removeEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION);
			}
		}
	}
}
