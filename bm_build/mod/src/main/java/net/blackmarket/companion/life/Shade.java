package net.blackmarket.companion.life;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.phys.Vec3;

/**
 * 7.4c: YOUR SHADOW AT HOME, WITH THE OTHERS. The owner: "It should also get duo/trio bonds [and] home functionality." It isn't on the roster, so it can't pay a visit as they do (Rooms.visit); and it wouldn't. It sinks into its own floor, comes up out of somebody else's
 * wearing them, and is their shadow for a while: it turns as they turn, and walks where they walk. They've each got their own to say about that (shade.txt), and they get fonder of it (a pair's points, as everybody's: Hearts.pair). With two or more of them there it puts on a shadow show.
 * Then it's home the way it came. Nothing here costs anybody anything. (Its duos and trios out with you: Ensemble, shadow_bonds.txt)
 */
final class Shade {
	private Shade() {}
	private static final class Out { Rooms.Live to; Wolf w; int stage, at = Life.now, show, shown; boolean said, told; }
	private static final Map<Rooms.Live, Out> ON = new WeakHashMap<>(); private static final Map<Rooms.Live, Integer> NEXT = new WeakHashMap<>();
	static final int STAY = 760;

	static boolean away(Rooms.Live l) { return ON.get(l) instanceof Out o && o.w == l.host; }
	/** (OwnShadow.each) who it's being the shadow of */
	static net.minecraft.world.entity.LivingEntity of(Wolf w) { for (Out o : ON.values()) if (o.w == w && o.stage == 1 && o.to.host != null && !o.to.host.isRemoved()) return o.to.host; return null; }

	private static boolean fit(ServerLevel lv, Rooms.Live l, Rooms.Live o) {
		if (o == l || o.host == null || !o.host.isAlive() || o.host.level() != lv || !o.r.owner.equals(l.r.owner) || o.scan == null || o.scan.stands.isEmpty() || o.visiting != null || o.homing || l.scan == null || !Dangers.has(o.r.key, "sw.come")) return false;
		return Life.STATES.get(o.host) instanceof Life.S st && st.lying == 0 && !Quiet.on(o) && Quiet.why(o).isEmpty() && !Trance.active(o.host) && o.host.getTarget() == null && Town.near(l, o);
	}
	static int fond(Rooms.Live l, String key) { Bonds.Memo m = Bonds.peek(java.util.UUID.fromString(l.r.owner), Hearts.pair(OwnShadow.KEY, key)); return m == null ? 0 : m.pts; }
	/** fonder of each other; said once, when they're close */
	static void closer(ServerPlayer p, java.util.UUID owner, String key, int n) {
		Bonds.Memo m = Bonds.of(owner, Hearts.pair(OwnShadow.KEY, key)); int was = m.pts; m.pts += n; Bonds.touch();
		if (p != null && was < Hearts.CLOSE && m.pts >= Hearts.CLOSE) p.sendSystemMessage(Component.literal("The Shadow and " + Ties.name(key) + " are close friends now.").withColor(0xFFB0D8));
	}
	private static ServerPlayer by(ServerLevel lv, Vec3 at) { ServerPlayer b = null; for (ServerPlayer p : lv.players()) if (!p.isSpectator() && p.position().distanceTo(at) < 16 && (b == null || p.distanceToSqr(at) < b.distanceToSqr(at))) b = p; return b; }

	/** (Rooms.live, once a second) true: it's away being somebody else's, or on its way */
	static boolean live(ServerLevel lv, Rooms.Live l, boolean dread) {
		if (!(l.host instanceof Wolf w)) return false; Out o = ON.get(l); if (o != null && o.w != w) { ON.remove(l); o = null; }
		if (o == null) {
			int next = NEXT.computeIfAbsent(l, k -> Life.now + 900 + Rooms.rnd(900)); if (Life.now < next || dread || w.isInSittingPose() || !Quiet.why(l).isEmpty()) return false; return go(lv, l);
		}
		int t = Life.now - o.at; w.getNavigation().stop(); l.astray = l.outside = 0;
		if (o.stage == 0) return true;                                                            // (it's going down: go())
		if (o.stage == 2) return true;
		boolean gone = dread || o.to.host == null || o.to.host.isRemoved() || !o.to.host.isAlive() || o.to.host.level() != lv || !(Life.STATES.get(o.to.host) instanceof Life.S x) || x.lying != 0 || o.to.visiting != null; if (gone || t > STAY) { home(lv, l, o, !gone); return true; }
		var f = o.to.host; ServerPlayer p = by(lv, f.position()); Life.S st = Life.STATES.get(f); double d = w.distanceTo(f);
		if (d > 9) { Vec3 at = behind(o.to); w.teleportTo(at.x, at.y, at.z); } else if (d > 2.1 && o.show == 0) w.getNavigation().moveTo(f, 1.0);
		if (!o.said && t > 24) { o.said = true; int fond = fond(l, o.to.r.key); if (p != null) { String key = OwnShadow.pure(w) && Dangers.has(o.to.r.key, "sw.pure") ? "sw.pure" : fond >= Hearts.FRIENDS && Dangers.has(o.to.r.key, "sw.fond") ? "sw.fond" : "sw.come"; Words.say(p, f, Dangers.word(o.to.r.key, key), Chatter.Kind.REACT, "happy", Life.busy(st) ? "" : "wave"); if (OwnShadow.pure(w)) Life.particles(f, "minecraft:heart", 3); } }
		if (!o.told && t > 150) { o.told = true; if (p != null) Words.say(p, w, Dangers.word(OwnShadow.KEY, "sh.copy"), Chatter.Kind.IDLE, "", ""); }
		if (o.show == 0 && t > 300 && t < STAY - 260) { List<Rooms.Live> in = watching(lv, o.to); if (in.size() >= 2) { o.show = Life.now; if (p != null) Words.say(p, w, Dangers.word(OwnShadow.KEY, "sh.show"), Chatter.Kind.REACT, "", ""); for (Rooms.Live i : in) closer(p, java.util.UUID.fromString(l.r.owner), i.r.key, 3); } }
		if (o.show != 0 && Life.now - o.show < 220) {                                              // (a wolf, a ship, everybody, one after another)
			if ((Life.now - o.show) % 40 < 20) OwnShadow.reshape(w, any(l)); for (Rooms.Live i : watching(lv, o.to)) { i.host.getLookControl().setLookAt(w); if (Life.STATES.get(i.host) instanceof Life.S s && Life.free(s) && Rooms.rnd(4) == 0) Life.gesture(i.host, "cheer", 24, w.getId()); }
		} else if (o.show > 0 && o.shown == 0) { o.shown = 1; OwnShadow.reshape(w, o.to.r.key); o.show = 0; o.at = Math.min(o.at, Life.now - STAY + 200); }
		return true;
	}
	private static List<Rooms.Live> watching(ServerLevel lv, Rooms.Live r) { List<Rooms.Live> in = new ArrayList<>(); for (Rooms.Live x : Rooms.LIVE.values()) if (x.host != null && x.host.level() == lv && !x.r.key.equals(OwnShadow.KEY) && (r.scan.cells.contains(x.host.blockPosition()) || r.scan.cells.contains(x.host.blockPosition().above())) && Life.STATES.get(x.host) instanceof Life.S st && st.lying == 0) in.add(x); return in; }
	private static String any(Rooms.Live l) { for (ServerPlayer p : Life.server.getPlayerList().getPlayers()) if (p.getStringUUID().equals(l.r.owner)) { List<String> all = OwnShadow.could(p).stream().filter(k -> !k.contains(":")).toList(); if (!all.isEmpty()) return all.get(Rooms.rnd(all.size())); } return "emma"; }
	/** a bit of floor at its back, or near it */
	private static Vec3 behind(Rooms.Live o) {
		double r = Math.toRadians(o.host.yBodyRot); Vec3 want = o.host.position().add(Math.sin(r) * 1.5, 0, -Math.cos(r) * 1.5); BlockPos best = null; double bd = 1e9;
		for (BlockPos b : o.scan.stands) { Vec3 v = Vec3.atBottomCenterOf(b); if (v.distanceTo(o.host.position()) < 1) continue; double d = v.distanceTo(want); if (d < bd) { bd = d; best = b; } } return best == null ? o.host.position() : Vec3.atBottomCenterOf(best);
	}

	/** (/bmcompanion town shade, too) down it goes */
	static boolean go(ServerLevel lv, Rooms.Live l) {
		if (!(l.host instanceof Wolf w) || away(l)) return false; NEXT.put(l, Life.now + 3000 + Rooms.rnd(3600)); Rooms.Live to = null; double best = -1; for (Rooms.Live o : Rooms.LIVE.values()) if (fit(lv, l, o)) { double s = 1 + Math.min(300, fond(l, o.r.key)) / 60.0 + Rooms.rnd(100) / 14.0; if (s > best) { best = s; to = o; } }
		if (to == null) { if (Boolean.getBoolean("bmcompanion.debug")) for (Rooms.Live o : Rooms.LIVE.values()) if (o != l) System.out.println("SHADE " + o.r.key + " host=" + (o.host != null) + " scan=" + (o.scan != null) + " visiting=" + o.visiting + " homing=" + o.homing + " st=" + (o.host != null && Life.STATES.get(o.host) != null) + " quiet=" + Quiet.on(o) + "/" + Quiet.why(o) + " words=" + Dangers.has(o.r.key, "sw.come") + " near=" + (o.scan != null && !o.scan.stands.isEmpty() && Town.near(l, o)) + " own=" + o.r.owner.equals(l.r.owner)); return false; } Out o = new Out(); o.to = to; o.w = w; ON.put(l, o); w.setOrderedToSit(false); w.setInSittingPose(false); w.getNavigation().stop(); OwnShadow.sink(w, true); Rooms.Live q = to;
		Duo.later(22, () -> { if (ON.get(l) != o) return; if (w.isRemoved()) { ON.remove(l); return; } if (q.host == null || q.host.isRemoved()) { o.stage = 1; return; } Vec3 at = behind(q); w.teleportTo(at.x, at.y, at.z); OwnShadow.reshape(w, q.r.key); OwnShadow.sink(w, false); o.stage = 1; o.at = Life.now; if (!OwnShadow.pure(w)) Shadows.snd(lv, at, "whisper", .5f, 1.2f); });
		return true;
	}
	private static void home(ServerLevel lv, Rooms.Live l, Out o, boolean well) {
		o.stage = 2; Wolf w = o.w; ServerPlayer own = null; for (ServerPlayer p : lv.players()) if (p.getStringUUID().equals(l.r.owner)) own = p; ServerPlayer p = own; if (well) closer(own, java.util.UUID.fromString(l.r.owner), o.to.r.key, OwnShadow.pure(w) ? 16 : 8);          // (they'd sooner have it like this) OwnShadow.sink(w, true);
		Duo.later(22, () -> { ON.remove(l, o); if (w.isRemoved() || l.host != w) return; Vec3 at = Rooms.spot(l); w.teleportTo(at.x, at.y, at.z); OwnShadow.reshape(w, null); OwnShadow.sink(w, false); if (well && by(lv, at) instanceof ServerPlayer n) Duo.later(40, () -> { if (!w.isRemoved()) Words.say(n, w, Dangers.word(OwnShadow.KEY, "sh.back"), Chatter.Kind.IDLE, "", ""); }); });
	}
}
