package net.blackmarket.companion.body;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Ravager;

import java.util.ArrayList;
import java.util.List;

/**
 * 3.6v: THE HOLLOW THRONE'S LAST WAVES. The owner: "A ton of hollow ravagers spawned in the last wave of the first battle area". Three at each of seven spawn points, one in three a ravager: five to eight of
 * them at once. Two is the most in a room now; each one over makes way for a knight or an archer of the wave before (the pack's own, so the room still counts it). Rooms already full are put right as they load.
 */
public final class Waves {
	private Waves() {}

	private static final int MOST = 2;
	private static final String[] ROOMS = { "1", "5" };
	private static final List<Ravager> NEW = new ArrayList<>();

	private static String room(Entity e) { for (String r : ROOMS) if (e.entityTags().contains("bm.wm_hollow" + r)) return r; return null; }

	public static void init() {
		ServerEntityEvents.ENTITY_LOAD.register((e, l) -> { if (e instanceof Ravager r) NEW.add(r); });
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			if (NEW.isEmpty()) return;
			List<Ravager> now = new ArrayList<>(NEW); NEW.clear();
			for (Ravager r : now) {
				String k = room(r);
				if (k == null || !r.isAlive() || !(r.level() instanceof ServerLevel l)) continue;
				if (l.getEntitiesOfClass(Ravager.class, r.getBoundingBox().inflate(81), x -> x.isAlive() && k.equals(room(x))).size() <= MOST) continue;
				var at = s.createCommandSourceStack().withLevel(l).withPosition(r.position()).withSuppressedOutput();
				r.discard();
				s.getCommands().performPrefixedCommand(at, "function bm:p2/hollow/pz" + k + "_one3");
			}
		});
	}
}
