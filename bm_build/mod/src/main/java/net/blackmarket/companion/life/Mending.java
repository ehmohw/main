package net.blackmarket.companion.life;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.TamableAnimal;

/** 7.0, the owner: "Axiom's health hasn't naturally regenerated since after the fight ... Once a fight is over and it's been safe for a bit, followers should naturally regen health." Ten seconds with nobody hurting them and nothing after you, and they mend: full again in about forty seconds, however much there is of them */
final class Mending {
	private Mending() {}
	private static final Map<TamableAnimal, float[]> WAS = new WeakHashMap<>();
	static void run() {
		if (Life.now % 20 != 7) return;
		for (Life.S st : List.copyOf(Life.STATES.values())) {
			TamableAnimal f = st.f; if (!f.isAlive() || !(f.getOwner() instanceof ServerPlayer p)) continue; float now = f.getHealth(), max = f.getMaxHealth(); float[] w = WAS.computeIfAbsent(f, k -> new float[] { now, -9000 }); if (now < w[0] - .01f) w[1] = Life.now; w[0] = now;
			if (now >= max || Life.now - w[1] < 200 || f.getTarget() != null || f.isOnFire() || p.level() == f.level() && !Duel.safe(p)) continue; f.heal(Math.max(1, max * .025f)); w[0] = f.getHealth(); if (Life.now % 60 == 7) Life.particles(f, "minecraft:heart", 1);
		}
	}
}
