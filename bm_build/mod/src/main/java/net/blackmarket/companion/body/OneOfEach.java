package net.blackmarket.companion.body;

import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 3.5z: NEVER TWO OF ANYBODY.
 *   THE BREATHER   the owner: "a cooldown for spawning and sending home followers, so you can't see two copies ... per follower". A follower who has
 *                  just gone home can't be called for 2 seconds (CallFunctionMixin asks gate() before the pack's own call runs: from the wheel, a
 *                  menu, their item, anywhere). Only that follower: call the others as fast as you like. And whatever's still fading of them goes as they come.
 *   ALONG WITH YOU the owner: after a /tp or a fast travel "follower models stay in those chunks and new copies are spawned via Keep Up". With Keep up on,
 *                  a jump of yours takes them with you in the same tick, body and all, before the chunk they stood in is put away: nobody's left behind.
 *   NO FAREWELLS   one that's out of date all the same (its chunk was put away with it: its ticket is old) is taken out the moment it loads, quietly -
 *                  no send-off for somebody who's already beside you. The same for a body that was put away half faded, and one nobody was near to see go.
 */
public final class OneOfEach {
	private OneOfEach() {}

	static final int REST = 40, JUMP = 40;
	/** the pack bringing somebody back by itself: Keep up, a heist's end, a bench */
	private static boolean ours(String f) {
		return f.startsWith("p179/k/") || f.startsWith("p103/fol/") || f.startsWith("p173/") || f.startsWith("p98/") && (f.startsWith("p98/leave") || f.startsWith("p98/bench") || f.startsWith("p98/call/"));
	}
	private static final Map<String, Crew.Info> CALLS = new HashMap<>(), HOMES = new HashMap<>();
	private static final Map<String, Long> LEFT = new HashMap<>();                 // owner's id + follower -> the tick they went
	private static final Map<UUID, Long> AUTO = new HashMap<>();                   // (the pack bringing them back itself: Keep up, a heist's end)
	private record Was(ServerLevel level, Vec3 at) {}
	private static final Map<UUID, Was> WAS = new HashMap<>();
	private static final List<Entity> LOADED = new ArrayList<>();
	private static long now;

	static void init() {
		Present.watch("bm.pmstd", "bm.pmst");
		for (Crew.Info i : Crew.everyone()) { if (!i.call().isEmpty()) CALLS.put(i.call(), i); if (!i.home().isEmpty()) HOMES.put(i.home(), i); }
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register((e, level) -> {
			if (e instanceof Display d && Glue.fading(d) || e instanceof TamableAnimal && Crew.info(e) != null) LOADED.add(e);
		});
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(s -> { LEFT.clear(); AUTO.clear(); WAS.clear(); LOADED.clear(); });
	}

	private static String key(UUID owner, Crew.Info i) { return owner + i.key(); }

	/** (CallFunctionMixin) one of the pack's functions is about to run as e: true to stop it. (Thousands a tick: nothing dear before the quick tests.) */
	public static boolean gate(net.minecraft.resources.Identifier fn, Entity e) {
		String id = fn.getPath();
		if (!(e instanceof ServerPlayer p)) {
			if (id.endsWith("host") && id.startsWith("life/") && id.contains("/home") && e instanceof TamableAnimal f) {
				Crew.Info i = Crew.info(f);
				var o = f.getOwnerReference();
				if (net.blackmarket.companion.life.Handover.stays(f)) return true;                        // (3.7j: at home already)
				if (i != null && o != null) {
					net.blackmarket.companion.life.Footwear.captureDismiss(o.getUUID().toString(), i.key(), f);
					net.blackmarket.companion.life.HomeWear.captureDismiss(o.getUUID().toString(), i.key(), f);
					LEFT.put(key(o.getUUID(), i), now);
				}
			}
			return false;
		}
		Crew.Info i = CALLS.get(id);
		if (i != null && UfoWar.held(p, i.key(), i.name())) return true;          // (7.2: aboard a Harvester)
		if (i == null) {
			i = HOMES.get(id);
			if (i != null) { for (TamableAnimal f : Crew.mine(p, 128)) if (Crew.info(f) == i) {
				net.blackmarket.companion.life.Axiom.ejectRiders(f);
				net.blackmarket.companion.life.Footwear.captureDismiss(p.getUUID().toString(), i.key(), f);
				net.blackmarket.companion.life.HomeWear.captureDismiss(p.getUUID().toString(), i.key(), f);
				LEFT.put(key(p.getUUID(), i), now);
				break;
			} }
			else if (ours(id)) AUTO.put(p.getUUID(), now);
			return false;
		}
		Long t = LEFT.get(key(p.getUUID(), i));
		if (t != null && now - t < REST && now >= t && !Long.valueOf(now).equals(AUTO.get(p.getUUID()))) {
			p.sendOverlayMessage(Component.literal(i.name().substring(0, 1).toUpperCase() + i.name().substring(1) + " only just left. One moment.").withColor(i.color()));
			return true;
		}
		for (ServerLevel l : p.level().getServer().getAllLevels()) if (l == p.level()) sweep(l, p.position(), 96, p, i);
		net.blackmarket.companion.life.Handover.called(p, i.key());
		return false;
	}

	static Integer val(Scoreboard sb, Entity e, Objective o) { var i = o == null ? null : sb.getPlayerScoreInfo(e, o); return i == null ? null : i.value(); }
	private static Integer pid(Entity e) { Scoreboard sb = e.level().getServer().getScoreboard(); return val(sb, e, sb.getObjective("bm.pid")); }

	/** what's still fading of p's follower i, near there */
	private static void sweep(ServerLevel l, Vec3 at, double r, ServerPlayer p, Crew.Info i) {
		Integer me = pid(p);
		if (me == null) return;
		for (Display d : l.getEntitiesOfClass(Display.class, new net.minecraft.world.phys.AABB(at, at).inflate(r), Glue::fading))
			if (stem(d, i.tag()) && me.equals(pid(d))) d.discard();
	}

	/** a part of the follower with that host tag: a shared tag stem, as Bodies.kin has it */
	private static boolean stem(Entity d, String tag) {
		for (String t : d.entityTags()) if (t.length() >= 5 && t.startsWith("bm.") && tag.length() >= 5 && t.charAt(3) == tag.charAt(3) && t.charAt(4) == tag.charAt(4)) return true;
		return false;
	}

	/** f's own displays, wherever they are round it */
	private static List<Display> body(ServerLevel l, TamableAnimal f, Crew.Info i) {
		Integer me = pid(f);
		return l.getEntitiesOfClass(Display.class, f.getBoundingBox().inflate(6), d -> !d.isPassenger() && stem(d, i.tag()) && !Bodies.skipPart(d) && (pid(d) == null ? d.distanceTo(f) < 2.5 : pid(d).equals(me)));
	}

	public static List<Display> parts(ServerLevel l, TamableAnimal f) { return body(l, f); }
	public static void remove(ServerLevel l, TamableAnimal f) { quietly(l, f); }

	static List<Display> body(ServerLevel l, TamableAnimal f) { Crew.Info i = Crew.info(f); return i == null ? List.of() : body(l, f, i); }

	/** gone, with nothing to see or hear */
	static void quietly(ServerLevel l, TamableAnimal f) {
		Crew.Info i = Crew.info(f);
		if (i != null) for (Display d : body(l, f, i)) d.discard();
		for (Entity r : new ArrayList<>(f.getPassengers())) if (!(r instanceof ServerPlayer)) r.discard();
		f.discard();
	}

	/** is anybody there to see it? */
	static boolean seen(ServerLevel l, Vec3 at) { for (ServerPlayer p : l.players()) if (p.distanceToSqr(at) < 80 * 80) return true; return false; }

	/** a golden Pearlman that walked off with him before 3.6c, put back on its own spot (its click box never moved) */
	private static void statues() {
		List<Entity> spots = new ArrayList<>(Present.watched("bm.pmst")), all = Present.watched("bm.pmstd"), off = new ArrayList<>();
		for (Entity d : all) if (!spots.removeIf(b -> b.level() == d.level() && b.distanceToSqr(d) < 0.09)) off.add(d);
		for (Entity d : off) {
			Entity near = null;
			for (Entity b : spots) if (b.level() == d.level() && (near == null || b.distanceToSqr(d) < near.distanceToSqr(d))) near = b;
			if (near == null) continue;
			spots.remove(near);
			d.setPos(near.getX(), near.getY(), near.getZ());
		}
	}

	/** (Follow, each tick, before its rules) */
	static void tick(MinecraftServer s) {
		now = s.getTickCount();
		if (now % 40 == 7) statues();
		if (!LOADED.isEmpty()) {
			List<Entity> in = new ArrayList<>(LOADED); LOADED.clear();
			for (Entity e : in) {
				if (e.isRemoved() || !(e.level() instanceof ServerLevel l)) continue;
				if (e instanceof Display) { e.discard(); continue; }
				if (Follow.stale(e)) quietly(l, (TamableAnimal) e);
			}
		}
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			ServerLevel l = (ServerLevel) p.level();
			Was w = WAS.put(p.getUUID(), new Was(l, p.position()));
			if (w == null || w.level != l || w.at.distanceToSqr(p.position()) < JUMP * JUMP || p.isSpectator() || !p.isAlive()) continue;
			if (p.entityTags().contains("bm.pwkeep") && !p.entityTags().contains("bm.gvp")) along(p, l, w.at);
		}
	}

	private static void along(ServerPlayer p, ServerLevel l, Vec3 from) {
		int n = 0;
		for (Crew.Info i : Crew.everyone()) {
			Set<Entity> all = Present.entities(i.tag());
			if (all == null) continue;
			for (Entity e : all.toArray(Entity[]::new)) {
				if (!(e instanceof TamableAnimal f) || f.level() != l || !f.isAlive() || f.getOwner() != p || f.isOrderedToSit() || f.isPassenger() || f.isVehicle() && f.getFirstPassenger() instanceof ServerPlayer) continue;
				if (f.entityTags().contains(Crew.HELD) || f.entityTags().contains("bm.ffpet") || f.distanceToSqr(from) > 96 * 96 || f.distanceToSqr(p) < JUMP * JUMP) continue;
				double a = Math.toRadians(p.getYRot() + 140 + 40 * n++), r = 1.8;               // (behind you, side by side)
				Vec3 to = new Vec3(p.getX() - Math.sin(a) * r, p.getY(), p.getZ() + Math.cos(a) * r);
				if (!l.noCollision(f, f.getDimensions(f.getPose()).makeBoundingBox(to))) to = p.position();
				List<Display> body = body(l, f, i);
				Vec3 by = to.subtract(f.position());
				f.getNavigation().stop(); f.setTarget(null);
				f.teleportTo(to.x, to.y, to.z);
				for (Display d : body) d.teleportTo(d.getX() + by.x, d.getY() + by.y, d.getZ() + by.z);
			}
		}
	}
}
