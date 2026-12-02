package net.blackmarket.companion;

import net.minecraft.world.entity.Entity;

/** Which entities are the Black Market's followers: their host carries the datapack's own tag, bm.<who>pet. */
public final class Followers {
	private Followers() {}

	public static boolean isPackFollower(Entity e) {
		for (String t : e.entityTags()) {
			if (t.startsWith("bm.") && t.endsWith("pet") && !t.equals("bm.ffpet")) return true;     // (bm.ffpet: a framed figure, not a follower)
		}
		return false;
	}
}
