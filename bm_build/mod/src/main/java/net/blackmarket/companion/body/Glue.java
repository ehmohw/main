package net.blackmarket.companion.body;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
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
			Places.finishTick(s);
			if (s.getTickCount() % 200 == 0) {
				var live = new java.util.HashSet<java.util.UUID>();
				for (Bodies.Body b : Bodies.all()) {
					live.add(b.host.getUUID());
					live.add(b.host.getRootVehicle().getUUID());
				}
				LAST.keySet().retainAll(live);
			}
		});
	}

	/** 3.5i: invoked from SyncBodiesMixin right before ChunkMap.sendEntityChanges() so all parts go out in sync */
	public static void beforeSend(ServerLevel level) {
		net.blackmarket.companion.life.Life.holdSleepers();
		Places.run(level);
		glue(level);
		for (Bodies.Body b : Bodies.all()) if (b.host.level() == level && b.host instanceof net.minecraft.world.entity.TamableAnimal f) net.blackmarket.companion.life.Life.straighten(level, f, b.parts);
		net.blackmarket.companion.life.Seat.place(level);   // [skirts]
		net.blackmarket.companion.life.Barefoot.feet(level);   // [feet]
		net.blackmarket.companion.life.Steve.each(level);
		net.blackmarket.companion.life.Pocket.each(level); net.blackmarket.companion.life.Axiom.each(level);
		net.blackmarket.companion.life.HomeWear.each(level);
		net.blackmarket.companion.life.Pajamas.each(level);
		net.blackmarket.companion.life.Outfits.each(level); net.blackmarket.companion.life.CakeWear.each(level); net.blackmarket.companion.life.AxiomPlus.each(level); net.blackmarket.companion.life.Riders.each(level);
		net.blackmarket.companion.life.Arms.each(level);
		net.blackmarket.companion.life.ChaosGem.syncParts(level);
		net.blackmarket.companion.life.WorldEnd.syncParts(level);
		net.blackmarket.companion.life.MireGround.place(level);
		DreadStalker.syncParts(level);
		net.blackmarket.companion.life.Life.worn(level);
		net.blackmarket.companion.life.Shadows.each(level); net.blackmarket.companion.life.OwnShadow.each(level); net.blackmarket.companion.life.Watchers.each(level); net.blackmarket.companion.life.Ferro.each(level); net.blackmarket.companion.life.Elites.each(level); net.blackmarket.companion.life.OwnElite.each(level);
		net.blackmarket.companion.life.Classic.each(level);
		Honours.afterBones(level);
	}

	record AnchorMove(Vec3 from, Vec3 hn, Vec3 moved, boolean jumped) {}
	static final java.util.Map<java.util.UUID, Vec3> LAST = new java.util.HashMap<>();

	static void glue(ServerLevel level) {
		if (off(level.getServer())) return;
		java.util.Map<java.util.UUID, AnchorMove> moves = new java.util.HashMap<>();
		for (Bodies.Body b : Bodies.all()) {
			var h = b.host;
			if (h.level() != level || h.isRemoved() || !h.isAlive() || h.entityTags().contains("bm.npc")) continue;
			// (3.5i: a passenger like Capshun riding Bender moves with its root vehicle, not its own xo/yo/zo
			//  which can hold pre-mount coordinates or be clobbered by entity tick order.)
			Entity anchor = h.isPassenger() ? h.getRootVehicle() : h;
			AnchorMove am = moves.computeIfAbsent(anchor.getUUID(), u -> {
				Vec3 hn = anchor.position(), was = LAST.get(u);
				LAST.put(u, hn);
				boolean jumped = was != null && was.distanceToSqr(anchor.xo, anchor.yo, anchor.zo) > 4 * 4 && was.distanceToSqr(hn) > 4 * 4;
				Vec3 from = jumped ? was : new Vec3(anchor.xo, anchor.yo, anchor.zo);
				return new AnchorMove(from, hn, hn.subtract(from), jumped);
			});
			if (am.moved.lengthSqr() >= 1e-8) {
				for (Display d : b.parts) {
					if (d.isRemoved() || d.level() != level || d.isPassenger() || fading(d) || d.entityTags().contains("bm.npc")) continue;
					Vec3 now = d.position();
					if (now.distanceToSqr(am.from) > 32 * 32) continue;
					if (am.jumped && now.distanceToSqr(am.hn) < now.distanceToSqr(am.from)) continue;   // (already set down with it: an arrival)
					Vec3 to = now.add(am.moved);
					d.setPos(to.x, to.y, to.z);
				}
			}
			// (4.0u: Lift followers sitting on a Cushion so their legs & feet rest cleanly on top of the cushion without clipping into it.)
			if (h.getVehicle() instanceof net.minecraft.world.entity.decoration.Cushion cu) {
				Display body = null;
				if (h.entityTags().contains("bm.emmapet")) {
					for (Display d : b.parts) if (!d.isRemoved() && d.entityTags().contains("bm.ep_body")) { body = d; break; }
					if (body != null) {
						double targetY = cu.getY() + 0.74;
						double dy = targetY - body.getY();
						if (Math.abs(dy) > 0.005 && Math.abs(dy) < 1.2) {
							for (Display d : b.parts) {
								if (d.isRemoved() || d.level() != level || fading(d)) continue;
								d.setPos(d.getX(), d.getY() + dy, d.getZ());
							}
						}
					}
				} else if (h instanceof net.minecraft.world.entity.TamableAnimal ta && net.blackmarket.companion.life.Roster.of(ta) instanceof net.blackmarket.companion.life.Roster.F rf
					&& net.blackmarket.companion.life.SitPose.of(rf.key, false) instanceof net.blackmarket.companion.life.SitPose.Rig rig) {
					for (Display d : b.parts) if (!d.isRemoved() && d.entityTags().contains(rf.pre + "body")) { body = d; break; }
					if (body != null) {
						double targetY = cu.getY() + rig.waist() * rig.k() + 0.18;
						double dy = targetY - body.getY();
						if (dy > 0.005 && dy < 0.8) {
							for (Display d : b.parts) {
								if (d.isRemoved() || d.level() != level || fading(d)) continue;
								d.setPos(d.getX(), d.getY() + dy, d.getZ());
							}
						}
					}
				}
			}
			// (5.9, the owner: "Ava's body sometimes turns completely sideways apart from her head or appendages": a body's one way round, all of it. Its legs say which)
			if (h instanceof net.minecraft.world.entity.TamableAnimal ta && net.blackmarket.companion.life.Roster.of(ta) instanceof net.blackmarket.companion.life.Roster.F rf) {
				Float r = null, l = null; for (Display d : b.parts) { if (d.isRemoved() || d.isPassenger()) continue; if (d.entityTags().contains(rf.pre + "legr")) r = d.getYRot(); else if (d.entityTags().contains(rf.pre + "legl")) l = d.getYRot(); }
				if (r != null && l != null && Math.abs(net.minecraft.util.Mth.wrapDegrees(r - l)) < 2) for (Display d : b.parts) if (!d.isRemoved() && !d.isPassenger() && (d.entityTags().contains(rf.pre + "body") || d.entityTags().contains(rf.pre + "skirt") || d.entityTags().contains(rf.pre + "pool")) && Math.abs(net.minecraft.util.Mth.wrapDegrees(d.getYRot() - r)) > 3) d.setYRot(r);
			}
			// (4.1y/4.2b: Guard against detached/drifted torso displays — e.g. Leo's le_body separating horizontally from its host/limbs/regalia.
			//  Never snap during carried flights like Wraithfire Emma's bm.emcar, where the body intentionally rides ahead of the camera/host motion!)
			if (!h.isPassenger() && !net.blackmarket.companion.life.Life.carrying(h) && !h.entityTags().contains("bm.emcar") && h instanceof net.minecraft.world.entity.TamableAnimal ta && net.blackmarket.companion.life.Roster.of(ta) instanceof net.blackmarket.companion.life.Roster.F rf && rf.key.equals("leo")) {
				for (Display d : b.parts) {
					if (d.isRemoved() || d.level() != level || d.isPassenger() || fading(d)) continue;
					if (!d.entityTags().contains(rf.pre + "body")) continue;
					double dx = d.getX() - h.getX(), dz = d.getZ() - h.getZ();
					double distSq = dx * dx + dz * dz;
					if (distSq > 0.35 * 0.35 && distSq < 8.0 * 8.0) {
						d.teleportTo(level, h.getX(), d.getY(), h.getZ(), java.util.Set.of(), d.getYRot(), d.getXRot(), true);          // (5.9: and the way it was facing. It was turned to its host's, on its own)
					}
					break;
				}
			}
		}
	}
}
