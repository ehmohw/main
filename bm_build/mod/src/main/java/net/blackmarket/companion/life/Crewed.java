package net.blackmarket.companion.life;

import net.blackmarket.companion.body.Crew;
import net.minecraft.world.entity.Entity;

/** 5.6: which follower this is, by its key ("" if it's nobody's). */
final class Crewed {
	private Crewed() {}
	static String key(Entity e) { return Crew.info(e) instanceof Crew.Info i ? i.key() : ""; }
}
