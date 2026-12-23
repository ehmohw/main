package net.blackmarket.companion.body;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.world.scores.ScoreHolder;

/** 3.7e, the owner: "Bar void storms from occurring when a player is in the Vorn Armada". While anyone's aboard (bm.ain) the next one is held off, and one that's blowing passes. */
public final class Storms {
	private Storms() {}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			if (s.getTickCount() % 20 != 9 || s.getPlayerList().getPlayers().stream().noneMatch(p -> p.entityTags().contains("bm.ain"))) return;
			var sb = s.getScoreboard(); var o = sb.getObjective("bm.bm");
			if (o == null) return;
			var on = sb.getPlayerScoreInfo(ScoreHolder.forNameOnly("#vst"), o);
			if (on != null && on.value() > 0) {
				sb.getOrCreatePlayerScore(ScoreHolder.forNameOnly("#vst"), o).set(0);
				s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), "function bm:p200/vst/end");
			}
			// (p200/minute takes 60 from this and only rolls for a storm at nothing)
			var wait = sb.getOrCreatePlayerScore(ScoreHolder.forNameOnly("#vstcd"), o);
			if (wait.get() < 130) wait.set(130);
		});
	}
}
