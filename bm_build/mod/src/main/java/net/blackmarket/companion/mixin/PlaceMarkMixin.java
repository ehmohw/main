package net.blackmarket.companion.mixin;

import net.blackmarket.companion.body.Places;
import net.minecraft.server.ServerScoreboard;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Score;
import net.minecraft.world.scores.ScoreHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 3.4n: the parts a place function marks (bm.mpg) are noted as the score is set - no sweep of every score holder (Places). */
@Mixin(ServerScoreboard.class)
public abstract class PlaceMarkMixin {
	@Inject(method = "onScoreChanged", at = @At("HEAD"))
	private void bmcompanion$mark(ScoreHolder holder, Objective objective, Score score, CallbackInfo ci) {
		Places.mark(holder, objective);
	}
}
