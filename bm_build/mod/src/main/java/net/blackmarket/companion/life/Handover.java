package net.blackmarket.companion.life;

import net.blackmarket.companion.body.Crew;
import net.blackmarket.companion.body.OneOfEach;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * 3.7j: THE SAME ONE. The owner: "If you summon a follower and they're right by you in their room - can you somehow just make that unactive follower come with you instead of having it play its despawn animation as the
 * spawn animation plays for a new model? Same for if you dismiss them right by their room - they just stop following and stay in their room." The one at home and the one that follows are two bodies (the pack makes
 * each its own way), so one's changed for the other between two ticks: the new one stands exactly where the old one did, facing as it did, with no entrance, puff or sound, and isn't shown till it's whole; the old one
 * is taken out as the new one's first drawn.
 *   CALLED      OneOfEach.gate notes who's at home near you (called); Arrivals sets the new one down in its place (take).
 *   SENT HOME   near its own room, the pack's going-home moment isn't played (stays); its body is left standing till the resident's (Rooms) is there.
 */
public final class Handover {
	private Handover() {}

	static final double NEAR = 16;
	private record Come(ServerPlayer p, String key, Rooms.Live l, TamableAnimal host, Vec3 at, float yaw, int tick, int lying) {}
	static final class Stay { TamableAnimal from; Rooms.Live l; Vec3 at; float yaw; int tick; List<Entity> old = new ArrayList<>(); TamableAnimal now; }
	private record Gone(int at, Runnable go) {}
	private static final List<Come> COMING = new ArrayList<>();
	static final List<Stay> STAYING = new ArrayList<>();
	private static final List<Gone> LATER = new ArrayList<>();
	private static int quiet = -1;

	static void stopping() { COMING.clear(); STAYING.clear(); LATER.clear(); quiet = -1; }

	/** (mixins: the pack's own puffs and sounds, for the tick it's done in) */
	public static boolean hushed() { return quiet >= 0 && Life.now <= quiet && !Life.speaking; }
	/** (Rooms: hush spawn particles/sounds when silently placing an at-home follower on login/chunk load) */
	static void hushFor(int ticks) { quiet = Math.max(quiet, Life.now + ticks); }

	/** is it being changed over (so Rooms mustn't see it off itself)? */
	static boolean holds(Rooms.Live l) { for (Come c : COMING) if (c.l == l) return true; return false; }

	// ---------------------------------------------------------------- called
	/** (OneOfEach.gate) p's calling key: if it's at home, right here, it's that one that comes */
	public static void called(ServerPlayer p, String key) {
		Footwear.clearArrived(p.getUUID().toString(), key);
		HomeWear.clearArrived(p.getUUID().toString(), key);
		Rooms.Live l = Rooms.resident(p, key);
		if (l == null) return;
		COMING.removeIf(c -> c.p == p && c.key.equals(key));
		COMING.add(new Come(p, key, l, l.host, l.host.position(), l.host.yBodyRot, Life.now, Life.STATES.get(l.host) instanceof Life.S st ? st.lying : 0));
		quiet = Life.now + 1;
	}

	/** (Arrivals) f's just been made: true if it's taken the place of the one at home (no entrance, then) */
	static boolean take(ServerLevel level, TamableAnimal f) {
		Crew.Info i = Crew.info(f);
		for (Stay s : STAYING) if (s.now == f) return true;                                                    // (the other way: it's the resident, already where it belongs)
		if (i == null || !(f.getOwner() instanceof ServerPlayer p)) return false;
		for (Come c : COMING) {
			if (c.p != p || !c.key.equals(i.key()) || Life.now - c.tick > 3 || c.host.level() != level) continue;
			put(level, f, c.at, c.yaw);
			var fb = body(level, f); var hb = body(level, c.host);
			HomeWear.freshCurrent(level, hb, c.l); HomeWear.freshCurrent(level, fb, c.l);
			Footwear.carryFromHome(c.l.r.owner, c.key, c.host, f, hb, fb);   // [feet]
			Pajamas.called(c.host, f, fb, c.lying != 0);
			// (asleep: the one that comes is asleep too, in the same bed, till everybody's been told so; and then it wakes)
			Life.S st = c.lying == 0 ? null : Life.state(f);
			int at = level.getServer().getTickCount() + (st == null ? 1 : 8);
			if (st != null) {
				st.already = Life.now + 34; Life.tell = Life.now + 12; net.blackmarket.companion.body.Bodies.soon(); LATER.add(new Gone(Life.now + 3, net.blackmarket.companion.body.Bodies::soon));
				f.setYRot(c.yaw); f.setYBodyRot(c.yaw);
				Life.lie(st, c.lying);
				LATER.add(new Gone(Life.now + 20, () -> { if (f.isAlive() && st.lying != 0) { Life.end(st); st.noSleepUntil = Life.now + 2400; RoomDays.woken(p, f, st.r.key); } }));
			}
			Arrivals.show(f, at);
			for (Entity d : body(level, f)) Arrivals.show(d, at);
			// (its crown and its robe: on this one from the start, and off with the other's as that one goes)
			List<Entity> robes = net.blackmarket.companion.body.Regalia.of(c.host); net.blackmarket.companion.body.Regalia.hold(robes);
			robes.addAll(Accessories.hold(c.host)); robes.addAll(Pajamas.hold(c.host));
			for (Entity d : net.blackmarket.companion.body.Regalia.now(f)) Arrivals.show(d, at);
			Eyewear.now(f, p.getUUID().toString());
			for (Entity d : Accessories.now(f, p.getUUID().toString(), body(level, f))) Arrivals.show(d, at);
			LATER.add(new Gone(at + 1, () -> { for (Entity d : robes) if (!d.isRemoved()) d.discard(); COMING.remove(c); Rooms.gone(c.l, c.host); }));
			return true;
		}
		return false;
	}

	// ---------------------------------------------------------------- sent home
	/** (OneOfEach.gate) f's going home: true if it's home already, and only has to stop following */
	public static boolean stays(TamableAnimal f) {
		Crew.Info i = Crew.info(f);
		if (i == null || f.getOwnerReference() == null || !(f.level() instanceof ServerLevel level)) return false;
		Rooms.Live l = Rooms.homeOf(f.getOwnerReference().getUUID(), i.key(), level, f.position());
		if (l == null) return false;
		Stay s = new Stay();
		s.l = l; s.at = f.position(); s.yaw = f.yBodyRot; s.tick = Life.now;
		s.old.addAll(body(level, f));
		for (Entity d : s.old) { d.addTag("bm.lfp"); if (d.isPassenger()) d.stopRiding(); }                    // (as the pack marks a body in its going-home moment: one that's left without its host is no faint)
		Footwear.captureDismiss(l.r.owner, l.r.key, f);
		HomeWear.captureDismiss(l.r.owner, l.r.key, f);
		HomeWear.freshArrived(level, s.old, l.r.owner, l.r.key);
		Footwear.freshArrived(s.old, l.r.owner, l.r.key);   // [feet]
		List<Entity> robes = net.blackmarket.companion.body.Regalia.of(f); net.blackmarket.companion.body.Regalia.hold(robes); s.old.addAll(robes);
		s.old.addAll(Accessories.hold(f)); s.old.addAll(Pajamas.hold(f)); s.from = f;
		if (f.tickCount > 2400 && Barefoot.goes(l.r.key)) FootSteps.sore(l.r.owner, l.r.key);   // [feet]
		STAYING.add(s);
		quiet = Life.now + 2;
		return true;
	}

	/** (Rooms) the one at home, made again where it stands (it's been dressed differently) */
	static void again(Rooms.Live l) {
		if (!(l.host.level() instanceof ServerLevel level)) return;
		Stay s = new Stay();
		s.l = l; s.at = l.host.position(); s.yaw = l.host.yBodyRot; s.tick = Life.now;
		s.old.addAll(body(level, l.host)); List<Entity> robes = net.blackmarket.companion.body.Regalia.of(l.host); net.blackmarket.companion.body.Regalia.hold(robes); s.old.addAll(robes);
		s.old.addAll(Accessories.hold(l.host)); s.old.addAll(Pajamas.hold(l.host)); s.from = l.host;
		for (Entity d : s.old) d.addTag("bm.lfp");
		quiet = Life.now + 2;
		Rooms.undress(l);
		STAYING.add(s);
	}

	/** (Rooms) the resident's out: into its place */
	static void settled(Stay s, TamableAnimal now) {
		s.now = now;
		if (now != null) Duo.later(1, () -> { if (now.isAlive()) net.blackmarket.companion.body.Regalia.now(now); });      // (once it's known for the resident: Rooms.lord)
		if (now != null && now.level() instanceof ServerLevel level) { put(level, now, s.at, s.yaw); var b = body(level, now); if (s.from != null) Pajamas.home(s.from, now, b); Accessories.now(now, s.l.r.owner, b); HomeWear.freshCurrent(level, b, s.l); Footwear.freshCurrent(b, s.l.r.owner, s.l.r.key, now); }   // [feet]
		LATER.add(new Gone(Life.now + (now == null ? 0 : 3), () -> { for (Entity e : s.old) if (!e.isRemoved()) e.discard(); STAYING.remove(s); }));
	}

	// ---------------------------------------------------------------- both
	private static List<? extends Entity> body(ServerLevel level, TamableAnimal f) { return OneOfEach.parts(level, f); }

	private static void feet(ServerLevel level, TamableAnimal f, String who, String key) { var b = body(level, f); if (key.equals("ava")) Footwear.casual(b, Footwear.casual(who, f)); Footwear.fresh(b, who, key); }   // [feet]
	/** (Rooms.in) one that's just come out at home */
	static void dressed(ServerLevel level, Rooms.Live l) {
		var b = body(level, l.host);
		net.blackmarket.companion.body.Regalia.now(l.host);
		Eyewear.now(l.host, l.r.owner);
		Accessories.now(l.host, l.r.owner, b);
		HomeWear.applyArrived(level, l);
		HomeWear.freshCurrent(level, b, l);
		Footwear.applyArrived(level, l, b);
		Footwear.freshCurrent(b, l.r.owner, l.r.key, l.host);   // [feet]
	}
	/** f and every part of it, to there, turned that way */
	private static void put(ServerLevel level, TamableAnimal f, Vec3 at, float yaw) {
		Vec3 from = f.position(), by = at.subtract(from);
		List<? extends Entity> parts = body(level, f);
		float now = f.getYRot();
		for (Entity d : parts) if (d instanceof Display && "body".equals(Roster.role(Roster.of(f) == null ? null : Roster.of(f), d))) { now = d.getYRot(); break; }
		float off = Mth.wrapDegrees(yaw - now);
		double a = Math.toRadians(off), cos = Math.cos(a), sin = Math.sin(a);
		for (Entity d : parts) {
			double x = d.getX() - from.x, z = d.getZ() - from.z;
			d.snapTo(from.x + by.x + cos * x - sin * z, d.getY() + by.y, from.z + by.z + sin * x + cos * z, d.getYRot() + off, d.getXRot());
			d.removeTag("bm.lfn");
		}
		f.snapTo(at.x, at.y, at.z, yaw, 0);
		f.setYHeadRot(yaw); f.setYBodyRot(yaw);
		f.getNavigation().stop();
	}

	/** (Arrivals, at the end of its tick, once what's due has been shown) */
	static void tick() {
		COMING.removeIf(c -> Life.now - c.tick > (c.lying != 0 ? 16 : 6));
		for (var it = List.copyOf(LATER).iterator(); it.hasNext();) { Gone g = it.next(); if (Life.now >= g.at || Life.now < g.at - 100) { LATER.remove(g); g.go.run(); } }
	}
}
