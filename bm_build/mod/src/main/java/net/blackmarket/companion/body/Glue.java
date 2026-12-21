package net.blackmarket.companion.body;

import net.minecraft.server.MinecraftServer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.world.entity.Display;
import net.minecraft.world.phys.Vec3;


/**
 * 3.4m: A BODY KEPT TOGETHER (the server's half). The datapack places a custom mob's parts round its host when the server's
 * functions run - at the start of each tick, before the host itself moves. So on the server every part sat where the host
 * WAS: a tick behind it on the move, a whole stride behind at a run, and wherever the host had been when it was teleported
 * to you (a body arriving in pieces). The owner: "Bender's legs often get left behind ... the entire follower's body seems
 * to slide around".
 *
 * Here, after the tick, each part is carried on by however far its host moved in that same tick: the place the pack meant,
 * round where the host now is. (Whether or not the pack placed it this tick, a part sits at the host's old place plus its
 * offset - the pack's place, or the one carried on last tick - so the same carry is right for both.) A part fading away
 * (tagged ...fade) or sent far off (a throw) goes its own way. Nothing is saved or added: positions only, which the pack
 * sets afresh every tick anyway - without the mod, it's as before. Off with: scoreboard players set #noglue bm.mod 1.
 */
public final class Glue {
	private Glue() {}

	static final boolean DEBUG = Boolean.getBoolean("bmcompanion.debug");

	/** the switch: scoreboard players set #noglue bm.mod 1 - the pack's own placing alone, as without the mod (a test's A/B, or a way out) */
	static boolean off(net.minecraft.server.MinecraftServer s) {
		var o = s.getScoreboard().getObjective("bm.mod");
		if (o == null) return false;
		var i = s.getScoreboard().getPlayerScoreInfo(net.minecraft.world.scores.ScoreHolder.forNameOnly("#noglue"), o);
		return i != null && i.value() >= 1;
	}

	/** a switch the pack (or a test) sets: #<name> bm.mod >= 1 */
	public static boolean flag(net.minecraft.server.MinecraftServer s, String name) {
		var o = s.getScoreboard().getObjective("bm.mod");
		if (o == null) return false;
		var i = s.getScoreboard().getPlayerScoreInfo(net.minecraft.world.scores.ScoreHolder.forNameOnly(name), o);
		return i != null && i.value() >= 1;
	}

	static boolean fading(Display d) {
		for (String t : d.entityTags()) if (t.endsWith("fade")) return true;
		return false;
	}

	static String fmt(Vec3 v) { return String.format("%.3f,%.3f,%.3f", v.x, v.y, v.z); }

	public static void init() {
		Places.init();
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			Places.run(s);
			glue(s);
			Honours.afterBones(s);                                // (3.4q: the regalia onto the bones where they end the tick)
		});
	}

	static final java.util.Map<java.util.UUID, Vec3> LAST = new java.util.HashMap<>();

	static void glue(MinecraftServer s) {
		if (s.getTickCount() % 200 == 0) LAST.keySet().removeIf(u -> Bodies.all().stream().noneMatch(b -> b.host.getUUID().equals(u)));
		{
			if (off(s)) return;
			for (Bodies.Body b : Bodies.all()) {
				var h = b.host;
				if (h.isRemoved() || !h.isAlive() || h.entityTags().contains("bm.npc")) continue;              // (3.4u: a host dying - dropped 500 down by its going home - takes no parts with it; NPCs stay put)
				// (3.4w, the owner: "followers with catch up mode can have their models get stuck upon catching up". A host
				//  teleported to its owner has its old place reset to the new one, so it read as not having moved and its parts
				//  stayed behind. Where the host ended the last tick is kept here: a jump carries every part still back there.)
				Vec3 hn = h.position(), was = LAST.get(h.getUUID());
				LAST.put(h.getUUID(), hn);
				boolean jumped = was != null && was.distanceToSqr(h.xo, h.yo, h.zo) > 4 * 4 && was.distanceToSqr(hn) > 4 * 4;
				Vec3 from = jumped ? was : new Vec3(h.xo, h.yo, h.zo);
				Vec3 moved = hn.subtract(from);
				if (moved.lengthSqr() < 1e-8) continue;
				for (Display d : b.parts) {
					if (d.isRemoved() || d.level() != h.level() || fading(d) || d.entityTags().contains("bm.npc")) continue;
					Vec3 now = d.position();
					if (now.distanceToSqr(from) > 32 * 32) continue;
					if (jumped && now.distanceToSqr(hn) < now.distanceToSqr(from)) continue;   // (already set down with it: an arrival)
					Vec3 to = now.add(moved);
					d.setPos(to.x, to.y, to.z);
				}
			}
		}
	}
}
