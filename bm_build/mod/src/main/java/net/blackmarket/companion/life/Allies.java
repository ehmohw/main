package net.blackmarket.companion.life;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;

/** 3.6d: what gear/Partners asks of a follower's own body and voice */
public final class Allies {
	private Allies() {}

	/** Leo has just taken a blow meant for p */
	public static void guarded(TamableAnimal leo, LivingEntity by, ServerPlayer p) {
		Life.S st = Life.STATES.get(leo);
		if (st == null) return;
		if (!Life.busy(st)) Life.gesture(leo, "block", 24, by.getId());
		if (Life.chance(0.5)) Life.sayText(st, Life.chance(0.5) ? "Got it." : "Not while I'm here.", Chatter.Kind.REACT);
	}
}
