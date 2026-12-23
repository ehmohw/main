package net.blackmarket.companion.body;

import net.blackmarket.companion.Followers;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * 3.6u: DYING SETTLES IT. The owner: "My friend attacked my Emma and is now getting continuously killed. She won't forgive him even after death." A follower's target is kept by who they are,
 * and somebody who's respawned is the same somebody: so she went on, for ever. Now a player who dies is let off by every follower, and stays so until they hurt a player or a follower again.
 */
public final class Truce {
	private Truce() {}

	private static final Set<UUID> FORGIVEN = new HashSet<>();

	public static boolean with(Player p) { return FORGIVEN.contains(p.getUUID()); }

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(s -> FORGIVEN.clear());
		ServerLivingEntityEvents.AFTER_DEATH.register((e, src) -> { if (e instanceof ServerPlayer p) over(p); });
		ServerLivingEntityEvents.AFTER_DAMAGE.register((e, src, dealt, taken, blocked) -> {
			if (src.getEntity() instanceof ServerPlayer by && by != e && (e instanceof Player || e instanceof TamableAnimal a && Mine.ours(a))) FORGIVEN.remove(by.getUUID());
		});
		// (Donado and Wilfrey fight as plain wolves, not by FollowerAI: so what it does for the rest - nobody forgiven, nobody at all on Passive - is done for them here)
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			if (s.getTickCount() % 5 != 2) return;
			var o = s.getScoreboard().getObjective("bm.fmode");
			for (ServerPlayer p : s.getPlayerList().getPlayers()) for (TamableAnimal f : p.level().getEntitiesOfClass(TamableAnimal.class, p.getBoundingBox().inflate(48), x -> Mine.ours(x) && !Followers.isPackFollower(x) && x.getOwner() == p)) {
				if (f.getTarget() == null) continue;
				var m = o == null ? null : s.getScoreboard().getPlayerScoreInfo(p, o);
				if (m != null && m.value() == 2 || f.getTarget() instanceof Player t && with(t) || net.blackmarket.companion.life.Temper.wont(f, p, f.getTarget())) { f.setTarget(null); if (f instanceof net.minecraft.world.entity.NeutralMob n) n.stopBeingAngry(); f.getNavigation().stop(); }
			}
		});
	}

	private static void over(ServerPlayer p) {
		MinecraftServer s = p.level().getServer();
		if (s == null) return;
		FORGIVEN.add(p.getUUID());
		Crew.FOCUS.values().removeIf(f -> f.who().equals(p.getUUID()));                              // (an order to attack them, too)
		var sb = s.getScoreboard();
		for (String o : new String[] { "bm.ptg", "bm.ptt" }) { var x = sb.getObjective(o); if (x != null) sb.resetSinglePlayerScore(p, x); }      // (the pack's own mark, in Neutral)
		for (var l : s.getAllLevels()) for (ServerPlayer q : l.players()) for (TamableAnimal f : l.getEntitiesOfClass(TamableAnimal.class, q.getBoundingBox().inflate(96), Mine::ours))
			if (f.getTarget() instanceof Player t && t.getUUID().equals(p.getUUID())) { f.setTarget(null); f.getNavigation().stop(); }
	}
}
