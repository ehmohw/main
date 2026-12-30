package net.blackmarket.companion.life;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.blackmarket.companion.net.BmPayload;
import net.blackmarket.companion.ui.Page;
import net.blackmarket.venues.VenueData;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 6.6: A CONCERT. The owner: "If a stage venue is set up, and Emma/the Gems have homes, they can perform a concert (solo, duet, or all 3!). They'll do 2-3 songs with an encore if cheered on enough."
 *   Who plays: Emma, the Gem of Creativity and the Gem of Chaos, whichever have a room of theirs and are near enough to walk over (at home, or out with you), less any who's been told to sit it out on the stage's page.
 *   Where: the stage's own item frame says. On a wall, they stand before it, facing the way it does; on the front of a platform, they're up on top, behind it. Whoever else is at home, or with you, comes to watch.
 *   What: Tunes' own (anybody's to play), done for a stage (Tunes.live, client Stage): two or three, quick ones first and last, never one from the last show. Then it's up to you: crouch, jump, wave your fist, toss a flower. Enough of that and there's one more.
 *   When: some evenings, if you're about, or whenever you ask on the stage's page. Nothing's ever lost by not clapping. Words: concert.txt (cs.*).
 */
public final class Concert {
	private Concert() {}
	private static final List<String> STARS = List.of("emma", "gem", "chaos");
	private static final int NEAR = 72, NEEDED = 100;
	private static final class Act { TamableAnimal f; String key, name; Rooms.Live l; Vec3 spot; boolean star, there; int since = Life.now, next, under; Life.S st() { return Life.STATES.get(f); } }
	private static final class Show {
		ServerLevel lv; VenueData.Venue v; ServerPlayer p; Vec3 mid, face; final List<Act> stars = new ArrayList<>(), crowd = new ArrayList<>(); String stage = "come"; int at = Life.now, n, mask, len; List<String> set = new ArrayList<>(); String song = "";
		double cheer; boolean more, fire; final Map<UUID, boolean[]> was = new HashMap<>(); final Set<Integer> flowers = new HashSet<>(); final Set<UUID> clapped = new HashSet<>();
		void to(String s) { stage = s; at = Life.now; }
	}
	private static final List<Show> ON = new ArrayList<>(); private static final List<String> PLAYED = new ArrayList<>();
	/** the Gem of Chaos, going home (it's got no feet to go home on: Rooms walks everybody else) */
	private static final Map<Rooms.Live, Integer> GOING = new HashMap<>();
	static void stopping() { for (Show x : List.copyOf(ON)) end(x); ON.clear(); GOING.clear(); }

	/** (Rooms.live) it's at a show: its room leaves it be */
	static boolean has(Rooms.Live l) { if (l.host == null) return false; if (GOING.containsKey(l)) return true; for (Show x : ON) for (List<Act> w : List.of(x.stars, x.crowd)) for (Act a : w) if (a.f == l.host) { l.astray = 0; return true; } return false; }
	private static boolean in(TamableAnimal f) { for (Show x : ON) for (List<Act> w : List.of(x.stars, x.crowd)) for (Act a : w) if (a.f == f) return true; return false; }
	/** (body/Hush) nothing rises round a show */
	public static boolean still(ServerLevel lv, BlockPos at) { for (Show x : ON) if (x.lv == lv && x.mid.distanceToSqr(at.getX(), at.getY(), at.getZ()) < 40 * 40) return true; return false; }

	public static boolean duel(ServerLevel lv, BlockPos at) { return Duel.still(lv, at); }

	// ================================================================ where they stand
	private static boolean free(ServerLevel lv, BlockPos b) { return lv.getBlockState(b).getCollisionShape(lv, b).isEmpty() && lv.getFluidState(b).isEmpty(); }
	/** the floor in that column, about that high: null if there's none to stand on */
	private static Vec3 floor(ServerLevel lv, int x, int y, int z, int up, int down) {
		for (int k = up; k >= -down; k--) { BlockPos b = new BlockPos(x, y + k, z); if (!free(lv, b) || !free(lv, b.above()) || free(lv, b.below())) continue; var s = lv.getBlockState(b.below()).getCollisionShape(lv, b.below()); double top = s.max(Direction.Axis.Y); if (top > 1.01) continue; return new Vec3(x + 0.5, b.getY() - 1 + top, z + 0.5); }
		return null;
	}
	private static boolean place(Show x) {
		BlockPos c = new BlockPos(x.v.x, x.v.y, x.v.z); Direction d = null;
		for (ItemFrame f : x.lv.getEntitiesOfClass(ItemFrame.class, new AABB(c).inflate(1.5))) if (d == null || f.blockPosition().equals(c)) d = f.getDirection();
		if (d == null || d.getAxis() == Direction.Axis.Y) { Vec3 to = x.p.position().subtract(Vec3.atCenterOf(c)); d = Direction.getApproximateNearest(to.x, 0, to.z); if (d.getAxis() == Direction.Axis.Y) d = Direction.SOUTH; }
		int dx = d.getStepX(), dz = d.getStepZ(); x.face = new Vec3(dx, 0, dz);
		// (on the front of a platform: there's floor a block or two up, behind it, and room to stand on it)
		Vec3 behind = null; if (!free(x.lv, c.offset(-dx, 0, -dz))) for (int k = 1; k <= 2 && behind == null; k++) { BlockPos b = c.offset(-dx * 2, k, -dz * 2), e = c.offset(-dx, k, -dz); if (free(x.lv, b) && free(x.lv, b.above()) && !free(x.lv, b.below()) && free(x.lv, e) && free(x.lv, e.above())) behind = Vec3.atBottomCenterOf(b); }
		Vec3 best = behind; if (best == null) for (int k : new int[] { 2, 1, 3, 0 }) { best = floor(x.lv, c.getX() + dx * k, c.getY(), c.getZ() + dz * k, 1, 4); if (best != null) break; }
		if (best == null) return false; x.mid = best; int n = x.stars.size(), i = 0;
		for (Act a : x.stars) { double side = n == 1 ? 0 : n == 2 ? (i == 0 ? -1.25 : 1.25) : new double[] { 0, -2.1, 2.1 }[i]; i++; a.spot = side(x, side, n == 3 && side == 0 ? 0.5 : 0); }
		int k = 0; List<Act> no = new ArrayList<>(); double edge = 3.6;
		for (Act a : x.crowd) { int row = k / 4, q = k % 4; k++; double s = (q == 0 ? -0.9 : q == 1 ? 0.9 : q == 2 ? -2.7 : 2.7) + (row % 2) * 0.7, f = edge + 1.2 + row * 1.7; Vec3 w = x.mid.add(dx * f - dz * s, 0, dz * f + dx * s); w = floor(x.lv, (int) Math.floor(w.x), (int) Math.floor(w.y), (int) Math.floor(w.z), 1, 5); a.spot = w; if (w == null) no.add(a); }
		x.crowd.removeAll(no); return true;
	}
	/** so far along the stage, if it's as wide as that */
	private static Vec3 side(Show x, double s, double f) {
		for (double k = 1; k > 0; k -= 0.25) { Vec3 w = x.mid.add(x.face.x * f - x.face.z * s * k, 0, x.face.z * f + x.face.x * s * k); BlockPos b = BlockPos.containing(w.x, w.y + 0.1, w.z); if (free(x.lv, b) && free(x.lv, b.above()) && !free(x.lv, b.below())) return w; }
		return x.mid;
	}

	// ================================================================ who comes
	private static Act act(TamableAnimal f, String key, Rooms.Live l) { Act a = new Act(); a.f = f; a.key = key; a.name = key.equals("chaos") ? "the Gem of Chaos" : key.equals("gem") ? "the Gem of Creativity" : Townsfolk.name(key); a.l = l; a.star = STARS.contains(key); return a; }
	private static boolean able(TamableAnimal f, Vec3 c) { return f != null && !f.isRemoved() && f.isAlive() && f.getTarget() == null && f.position().distanceTo(c) < NEAR && !in(f) && !f.entityTags().contains(Trance.TAG) && !f.isPassenger() && !Axiom.ridden(f); }
	private static boolean sits(VenueData.Venue v, String key) { return (v.sitOut & 1 << STARS.indexOf(key)) != 0; }
	/** everybody who could: the players first */
	private static void who(Show x) {
		String id = x.p.getUUID().toString(); Vec3 c = new Vec3(x.v.x, x.v.y, x.v.z); Set<String> had = new HashSet<>(); List<Act> l = new ArrayList<>();
		for (Life.S st : Life.crew(x.p)) if (st.f.level() == x.lv && able(st.f, c) && had.add(st.r.key)) l.add(act(st.f, st.r.key, null));
		for (TamableAnimal w : ChaosGem.activeChaos(Life.server)) if (w.level() == x.lv && !w.entityTags().contains("bm.rmpet") && w.getOwnerReference() != null && w.getOwnerReference().getUUID().equals(x.p.getUUID()) && able(w, c) && had.add("chaos")) l.add(act(w, "chaos", null));
		for (Rooms.Live r : Rooms.LIVE.values()) if (r.host != null && r.r.owner.equals(id) && r.host.level() == x.lv && r.visiting == null && !GOING.containsKey(r) && able(r.host, c) && (STARS.contains(r.r.key) || Life.STATES.get(r.host) instanceof Life.S st && Quiet.why(r).isEmpty() && !RoomDays.sick(r, x.lv) && Town.idle(r)) && had.add(r.r.key)) l.add(act(r.host, r.r.key, r));
		for (String k : STARS) for (Act a : l) if (a.key.equals(k) && Rooms.hasHome(id, k) && !sits(x.v, k)) x.stars.add(a);
		l.removeAll(x.stars); l.removeIf(a -> STARS.contains(a.key) && sits(x.v, a.key) && a.st() == null); Collections.shuffle(l); l.sort(java.util.Comparator.comparingInt(a -> a.l == null ? 0 : 1)); x.crowd.addAll(l.subList(0, Math.min(10, l.size())));
	}
	/** "" if it's on, else why it isn't */
	static String start(ServerPlayer p, VenueData.Venue v) {
		if (!(p.level() instanceof ServerLevel lv) || !v.dim.equals(lv.dimension().identifier().toString())) return "Go to the stage first.";
		for (Show x : ON) if (x.v == v || x.p == p) return "There's a show on already.";
		BlockPos c = new BlockPos(v.x, v.y, v.z); if (!lv.isPositionEntityTicking(c)) return "Go to the stage first.";
		if (!v.open) return "The stage is closed."; if (Rooms.dread(lv.getServer(), lv)) return "Not on a Dread Night.";
		if (lv.isRainingAt(c.above()) || lv.isThundering() && lv.canSeeSky(c.above())) return "It's too wet. Put a roof over the stage, or wait."; if (danger(lv, Vec3.atCenterOf(c))) return "There are monsters by the stage.";
		String id = p.getUUID().toString(); boolean any = false; for (String k : STARS) any |= Rooms.hasHome(id, k) && !sits(v, k); if (!any) return "Emma or one of the Gems needs a room before they'll play here.";
		Show x = new Show(); x.lv = lv; x.v = v; x.p = p; who(x); if (x.stars.isEmpty()) return "Nobody who plays is near enough. Bring them along, or build a stage nearer home.";
		if (!place(x)) return "There's nowhere to stand by the stage's sign.";
		for (List<Act> w : List.of(x.stars, x.crowd)) for (Act a : w) call(x, a); x.crowd.removeIf(a -> a.f == null);
		ON.add(x); v.lastGatherDay = Rooms.day(lv); VenueData.dirty = true; List<String> all = Tunes.ids(); all.removeAll(PLAYED); all.removeIf(q -> Tunes.liveTicks(q, 7) > 1020); Collections.shuffle(all); int many = 2 + Rooms.rnd(2) + 1;      // (and one kept back)
		List<String> quick = new ArrayList<>(all), slow = new ArrayList<>(); quick.removeIf(t -> { if (Tunes.bpm(t) < 110) { slow.add(t); return true; } return false; });
		for (int i = 0; i < many; i++) x.set.add(i == 1 && many > 3 && !slow.isEmpty() ? slow.remove(0) : quick.isEmpty() ? slow.remove(0) : quick.remove(0));
		PLAYED.addAll(x.set); while (PLAYED.size() > 14) PLAYED.remove(0);
		tell(x, bill(x) + " " + (x.stars.size() == 1 ? "is" : "are") + " playing at " + v.name + "!", 0xD89CFF); lv.playSound(null, c, net.minecraft.sounds.SoundEvents.BELL_BLOCK, net.minecraft.sounds.SoundSource.RECORDS, 1.4f, 1.2f); return "";
	}
	private static String bill(Show x) { List<String> n = x.stars.stream().map(a -> a.name).toList(); String s = n.size() == 1 ? n.get(0) : n.size() == 2 ? n.get(0) + " and " + n.get(1) : n.get(0) + ", " + n.get(1) + " and " + n.get(2); return Character.toUpperCase(s.charAt(0)) + s.substring(1); }
	private static boolean danger(ServerLevel lv, Vec3 at) { return !lv.getEntitiesOfClass(Mob.class, new AABB(at, at).inflate(14, 8, 14), m -> m instanceof Enemy && m.isAlive() && !m.entityTags().contains(Rooms.PET) && !m.entityTags().contains("bm.kept") && !(m instanceof net.minecraft.world.entity.NeutralMob)).isEmpty(); }
	private static void call(Show x, Act a) {
		Life.S st = a.st(); if (a.l != null) { if (st != null && st.lying != 0) Life.end(st); if (RoomLife.party(a.l) != null) RoomLife.finish(a.l); Rooms.stop(a.l); Trips.forget(a.l); a.l.homing = false; a.l.task = "ac:outside"; a.l.taskUntil = Life.now + 12000; }
		if (a.f.isInSittingPose() || a.f.isOrderedToSit()) { if (a.l == null && !a.star) { a.f = null; return; } a.f.setOrderedToSit(false); a.f.setInSittingPose(false); }      // (you'd told it to sit: it's got a seat)
		if (st != null) { if (!st.act.isEmpty()) Life.end(st); Life.begin(st, "concert", 0); }
	}
	private static void let(Show x, Act a) {
		if (a.f == null || a.f.isRemoved()) return; Life.S st = a.st(); Trips.far(a.f, false); if (st != null) { st.singingUntil = 0; Life.letGo(st); st.moveTo = null; Life.gesture(a.f, "stop", 0, -1); if (st.act.equals("concert")) Life.end(st); }
		if (a.l != null && a.l.host == a.f) { Rooms.stop(a.l); a.l.task = ""; if (st != null) { if (a.l.scan == null || !a.l.scan.cells.contains(a.f.blockPosition())) a.l.homing = true; } else GOING.put(a.l, Life.now); }
	}

	// ================================================================ the show
	private static List<Act> all(Show x) { List<Act> l = new ArrayList<>(x.stars); l.addAll(x.crowd); return l; }
	private static void tell(Show x, String s, int col) { for (ServerPlayer q : x.lv.players()) if (q.position().distanceTo(x.mid) < 64) q.sendOverlayMessage(Component.literal(s).withColor(col)); }
	private static void send(Show x, CompoundTag t, double r) { for (ServerPlayer q : x.lv.players()) if (q.position().distanceTo(x.mid) < r && ServerPlayNetworking.canSend(q, BmPayload.ToClient.TYPE)) ServerPlayNetworking.send(q, new BmPayload.ToClient(t)); }
	private static void hush(Show x) { CompoundTag t = new CompoundTag(); t.putString("screen", "show"); t.putBoolean("on", false); send(x, t, 128); }
	private static void end(Show x) { ON.remove(x); hush(x); for (Act a : all(x)) try { let(x, a); } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: concert", e); } }
	private static void say(Show x, Act a, String what, String mood) { if (x.p.isRemoved() || x.p.level() != x.lv || !Dangers.has(a.key, what)) return; Words.say(x.p, a.f, Dangers.word(a.key, what), Chatter.Kind.SCENE, mood, ""); }
	private static void move(Act a, String g, int n) { if (a.st() != null && a.there) Life.gesture(a.f, g, n, -1); }

	/** (Life, each tick) */
	static void run() {
		for (Show x : List.copyOf(ON)) try { step(x); } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: concert", e); end(x); }
		if (!GOING.isEmpty() && Life.now % 10 == 0) GOING.entrySet().removeIf(e -> {
			Rooms.Live l = e.getKey(); if (l.host == null || l.host.isRemoved() || l.scan == null || l.scan.stands.isEmpty() || l.scan.cells.contains(l.host.blockPosition())) { if (l.host != null) Trips.far(l.host, false); return true; }
			Trips.far(l.host, true); BlockPos b = l.scan.stands.get(0); l.host.getNavigation().moveTo(b.getX() + 0.5, b.getY(), b.getZ() + 0.5, 1.1); if (Life.now - e.getValue() < 600) return false;
			Life.at(l.host, "particle minecraft:portal ~ ~0.8 ~ 0.3 0.5 0.3 0.3 30"); l.host.teleportTo(b.getX() + 0.5, b.getY(), b.getZ() + 0.5); Trips.far(l.host, false); return true;
		});
	}
	private static void step(Show x) {
		int k = Life.now - x.at; if (x.p.isRemoved()) { ServerPlayer q = Life.server.getPlayerList().getPlayer(x.p.getUUID()); if (q == null) { end(x); return; } x.p = q; }
		x.stars.removeIf(a -> a.f.isRemoved() || !a.f.isAlive() || a.l != null && a.l.host != a.f); x.crowd.removeIf(a -> a.f.isRemoved() || !a.f.isAlive() || a.l != null && a.l.host != a.f);
		if (x.stars.isEmpty()) { end(x); return; }
		if (Life.now % 20 == 0) {
			boolean anyone = false; for (ServerPlayer q : x.lv.players()) anyone |= q.position().distanceTo(x.mid) < 64; if (!anyone) { end(x); return; }
			if (danger(x.lv, x.mid) || Rooms.dread(x.lv.getServer(), x.lv) || x.lv.isRainingAt(BlockPos.containing(x.mid).above())) { tell(x, "The show's been cut short.", 0xE0A0A0); end(x); return; }
		}
		for (Act a : all(x)) walk(x, a);
		boolean here = x.stars.stream().allMatch(a -> a.there); clap(x);
		switch (x.stage) {
			case "come" -> { if (here && k > 40) { say(x, x.stars.get(0), "cs.hello", "happy"); for (Act a : x.stars) move(a, "wave", 40); x.to("hello"); } else if (k > 1200) { x.stars.removeIf(a -> { if (!a.there) let(x, a); return !a.there; }); if (x.stars.isEmpty()) { tell(x, "Nobody could get to the stage.", 0xE0A0A0); end(x); } } }
			case "hello" -> { if (k == 90) sing(x); }
			case "song" -> {
				for (Act a : x.crowd) if (a.there && Life.now >= a.next) { boolean quick = Tunes.bpm(x.song) >= 110; a.next = Life.now + 60 + Rooms.rnd(80); move(a, quick ? new String[] { "dance_sway", "dance_pop", "hop", "cheer", "nod" }[Rooms.rnd(5)] : Rooms.rnd(3) == 0 ? "nod" : "dance_sway", quick ? 50 : 70); }
				if (k % 40 == 20) for (Act a : x.stars) if (a.st() == null) Life.at(a.f, "particle minecraft:witch ~ ~0.9 ~ 0.3 0.4 0.3 0 6");
				if (k == x.len / 2 && !x.crowd.isEmpty()) { Act a = x.crowd.get(Rooms.rnd(x.crowd.size())); if (a.there && !Chatter.hushed(x.p)) say(x, a, "cs.watch", "happy"); }
				if (k >= x.len) done(x);
			}
			case "claps" -> { if (k == 40) say(x, x.stars.get(Rooms.rnd(x.stars.size())), "cs.next", "happy"); if (k == 130) sing(x); }
			case "wait" -> {                                                              // (they've said good night. It's up to you)
				if (k == 30) { List<Act> w = x.crowd.stream().filter(a -> a.there && Dangers.has(a.key, "cs.more")).toList(); if (!w.isEmpty()) say(x, w.get(Rooms.rnd(w.size())), "cs.more", "excited"); }
				if (k % 20 == 0) x.cheer += Math.min(3, x.crowd.size() * 0.5); if (Life.now % 50 == 0) for (Act a : x.crowd) if (Rooms.rnd(2) == 0) move(a, "cheer", 34);
				if (k % 4 == 0) { int n = (int) Math.min(20, x.cheer / NEEDED * 20); tell(x, "Encore!  " + "|".repeat(n) + ".".repeat(20 - n) + "  crouch, jump, clap", n >= 14 ? 0xFFE08A : 0xD89CFF); }
				if (x.cheer >= NEEDED) { x.more = true; tell(x, "They're coming back out!", 0xFFE08A); say(x, x.stars.get(0), "cs.encore", "excited"); for (Act a : x.stars) move(a, "cheer", 40); applause(x, 1.2); x.to("back"); } else if (k > 340) bow(x);
			}
			case "back" -> { if (k == 80) sing(x); }
			case "bow" -> { if (k == 12) for (Act a : x.stars) move(a, "bow", 40); if (k == 70) say(x, x.stars.get(Rooms.rnd(x.stars.size())), "cs.bye", "happy"); if (k > 190) { thanks(x); end(x); } }
			default -> end(x);
		}
	}
	private static void walk(Show x, Act a) {
		Life.S st = a.st(); double off = Math.hypot(a.f.getX() - a.spot.x, a.f.getZ() - a.spot.z); if (a.l != null) { a.l.astray = 0; a.l.task = "ac:outside"; if (a.l.anchor != null) a.l.anchor.setPos(a.f.getX(), a.f.getY(), a.f.getZ()); }
		if (st != null && st.lying != 0) { Life.end(st); return; }
		if (st != null && !st.act.equals("concert") && a.f.getTarget() == null) Life.begin(st, "concert", 0);
		if (off < (a.star ? 0.3 : 0.75) && Math.abs(a.f.getY() - a.spot.y) < 1.2) {
			if (!a.there) { a.there = true; Trips.far(a.f, false); if (st != null) st.moveTo = null; a.f.getNavigation().stop(); }
		} else if (a.there && off > 1.4) a.there = false;
		if (a.there) {
			Vec3 to = a.star ? a.f.position().add(x.face.scale(6)) : x.mid; if (st != null) { if (Life.now % 10 == 0 || !Life.steady(st)) Life.hold(st, Care.toward(a.f.position(), to), 40); }
			else { float y = Care.toward(a.f.position(), to); a.f.getNavigation().stop(); a.f.setYRot(y); a.f.yBodyRot = y; a.f.setYHeadRot(y); if (off > 0.02) a.f.setPos(a.spot.x, a.f.getY(), a.spot.z); }
			return;
		}
		int k = Life.now - a.since;
		if (off < 5 && Math.abs(a.f.getY() - a.spot.y) > 0.9) a.under++; else a.under = 0;                          // (no steps up to it)
		if ((k > 560 || a.under > 50) && a.star || k > 400 && Trips.unseen(x.lv, a.f.position()) && Trips.unseen(x.lv, a.spot)) {        // (a star makes an entrance)
			if (a.star) { x.lv.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, a.spot.x, a.spot.y + 0.8, a.spot.z, 40, 0.35, 0.6, 0.35, 0.06); x.lv.playSound(null, BlockPos.containing(a.spot), net.minecraft.sounds.SoundEvents.ILLUSIONER_MIRROR_MOVE, net.minecraft.sounds.SoundSource.NEUTRAL, 0.8f, 1.3f); }
			a.f.teleportTo(a.spot.x, a.spot.y, a.spot.z); a.f.getNavigation().stop(); a.since = Life.now; return;
		}
		if (k > 1100 && !a.star) { x.crowd.remove(a); let(x, a); return; }
		if (st != null) { if (Life.now % 20 == 0 && (st.moveTo == null || st.arrived || !st.moveTo.equals(a.spot))) { Trips.far(a.f, true); Life.letGo(st); Life.go(st, a.spot, a.star ? 0.13 : 0.5, 0.95); } }
		else if (Life.now % 10 == 0) { Trips.far(a.f, true); a.f.getNavigation().moveTo(a.spot.x, a.spot.y, a.spot.z, 1.15); if (off < 1.3) a.f.setPos(a.spot.x, a.f.getY(), a.spot.z); }
	}
	private static void sing(Show x) {
		x.song = x.more ? x.set.get(x.set.size() - 1) : x.set.get(x.n); x.n++; x.mask = 0; CompoundTag t = new CompoundTag(); t.putString("screen", "show"); t.putBoolean("on", true); t.putString("k", x.song);
		// (three of them: the middle song's for two, now and then; everybody's in the last)
		List<Act> now = new ArrayList<>(x.stars); if (x.stars.size() == 3 && !x.more && x.n < x.set.size() - 1) now.remove(Rooms.rnd(3));
		for (Act a : now) { x.mask |= a.key.equals("gem") ? 1 : a.key.equals("chaos") ? 2 : 4; t.putInt(a.key.equals("gem") ? "g" : a.key.equals("chaos") ? "c" : "e", a.f.getId()); }
		t.putInt("m", x.mask); t.putDouble("x", x.mid.x); t.putDouble("y", x.mid.y); t.putDouble("z", x.mid.z); t.putDouble("fx", x.face.x); t.putDouble("fz", x.face.z); send(x, t, 80); x.len = Tunes.liveTicks(x.song, x.mask);
		for (Act a : now) { Life.startSinging(a.f, x.len); if (a.st() != null) Life.gesture(a.f, "dance_sway", x.len, -1); }
		for (Act a : x.stars) if (!now.contains(a)) move(a, "dance_sway", x.len);
		tell(x, (x.more ? "Encore: " : "") + Tunes.label("p_" + x.song), 0xFFE08A); x.to("song"); if (net.blackmarket.companion.BMCompanion.LOG.isDebugEnabled() || Boolean.getBoolean("bmcompanion.debug")) net.blackmarket.companion.BMCompanion.LOG.info("CONCERT {} by {} for {} ticks, {} watching, cheer {}", x.song, x.mask, x.len, x.crowd.size(), x.cheer);
	}
	private static void done(Show x) {
		applause(x, x.more ? 1.4 : 1); for (Act a : x.crowd) move(a, "cheer", 50); for (Act a : x.stars) if (a.st() != null) a.st().singingUntil = 0; for (Act a : x.stars) move(a, "bow", 30);
		if (x.more) { fireworks(x); bow(x); } else if (x.n < x.set.size() - 1) x.to("claps"); else { x.cheer = Math.min(NEEDED * 0.45, x.cheer * 0.5); say(x, x.stars.get(0), "cs.last", "happy"); x.to("wait"); }
	}
	private static void bow(Show x) { x.to("bow"); }
	/** hands, and hooves, and whatever they've got: as many as are there */
	private static void applause(Show x, double k) { int n = Math.min(14, 4 + x.crowd.size()); for (int i = 0; i < n; i++) { int q = i; Duo.later(1 + i * 3 + Rooms.rnd(4), () -> { Vec3 at = q < x.crowd.size() && !x.crowd.get(q).f.isRemoved() ? x.crowd.get(q).f.position() : x.mid.add(x.face.scale(5)); x.lv.playSound(null, at.x, at.y + 1, at.z, net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_WEAK, net.minecraft.sounds.SoundSource.NEUTRAL, (float) (0.5 * k), 1.3f + Rooms.rnd(6) * 0.08f); }); } }
	/** up over the back of the stage, well over everybody's head: they're lights, and never touch anyone */
	private static void fireworks(Show x) {
		if (!x.lv.canSeeSky(BlockPos.containing(x.mid).above(2))) return; int[] col = { 0xFF9AC8, 0x7DF9FF, 0xC084FC, 0xFFE08A };
		for (int i = 0; i < 5; i++) { int n = i; Duo.later(10 + i * 14, () -> { if (x.stars.isEmpty() || x.stars.get(0).f.isRemoved()) return; Vec3 at = x.mid.add(x.face.scale(-3)).add(-x.face.z * (n % 3 - 1) * 4, 2, x.face.x * (n % 3 - 1) * 4); Life.at(x.stars.get(0).f, String.format(java.util.Locale.ROOT, "summon minecraft:firework_rocket %.2f %.2f %.2f {LifeTime:%d,FireworksItem:{id:\"minecraft:firework_rocket\",count:1,components:{\"minecraft:fireworks\":{flight_duration:1b,explosions:[{shape:\"%s\",colors:[I;%d,%d],has_twinkle:1b,has_trail:1b}]}}}}", at.x, at.y, at.z, 24 + n * 2, n % 2 == 0 ? "large_ball" : "star", col[n % 4], col[(n + 1) % 4])); }); }
	}
	/** you, making a noise: crouching up and down, jumping, swinging your fist, and flowers thrown up on the stage (they're still yours, if you want them back) */
	private static void clap(Show x) {
		boolean count = Set.of("song", "claps", "wait").contains(x.stage) && !x.more; int people = 0;
		for (ServerPlayer q : x.lv.players()) {
			if (q.isSpectator() || q.position().distanceTo(x.mid) > 26) continue; people++; boolean[] w = x.was.computeIfAbsent(q.getUUID(), u -> new boolean[3]); boolean c = q.isCrouching(), a = !q.onGround() && !q.getAbilities().flying, s = q.isSwinging() && Life.now % 7 != 0; double add = 0;
			if (c && !w[0]) add += 4; if (a && !w[1]) add += 4; if (s && !w[2]) { add += 3; if (Life.now % 2 == 0) x.lv.playSound(null, q.getX(), q.getY() + 1, q.getZ(), net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_WEAK, net.minecraft.sounds.SoundSource.PLAYERS, 0.4f, 1.5f); } w[0] = c; w[1] = a; w[2] = s;
			if (add > 0 && count) { x.cheer += x.stage.equals("wait") ? add : add * 0.5; x.clapped.add(q.getUUID()); if (Rooms.rnd(5) == 0) x.lv.sendParticles(net.minecraft.core.particles.ParticleTypes.HEART, q.getX(), q.getY() + 2.2, q.getZ(), 1, 0.2, 0.1, 0.2, 0); }
		}
		if (Life.now % 5 == 0) for (ItemEntity e : x.lv.getEntitiesOfClass(ItemEntity.class, new AABB(x.mid, x.mid).inflate(4, 2, 4), e -> e.getItem().getItem() instanceof net.minecraft.world.item.BlockItem i && i.getBlock().defaultBlockState().is(net.minecraft.tags.BlockTags.FLOWERS) && e.getOwner() instanceof ServerPlayer)) if (x.flowers.add(e.getId())) {
			x.cheer += 12; x.clapped.add(e.getOwner().getUUID()); Act a = x.stars.get(Rooms.rnd(x.stars.size())); Life.particles(a.f, "minecraft:heart", 4); if (!x.stage.equals("song") && x.flowers.size() < 3) say(x, a, "cs.flower", "love");
		}
	}
	/** once a day each: it's nice to have been there, and nicer to have made a noise */
	private static void thanks(Show x) {
		Town.House h = Town.of(x.p.getUUID()); long day = Ties.today(); if (x.p.position().distanceTo(x.mid) > 48) return;
		for (Act a : x.stars) if (Town.once(h, "cs:" + a.key, day)) { int n = x.clapped.contains(x.p.getUUID()) ? x.more ? 5 : 3 : 2; Bonds.gain(x.p.getUUID(), a.key, n); Life.particles(a.f, "minecraft:heart", 5); }
		for (int i = 0; i < x.stars.size(); i++) for (int j = i + 1; j < x.stars.size(); j++) if (x.stars.get(i).st() != null && x.stars.get(j).st() != null) Ties.closer(x.p.getUUID(), x.stars.get(i).st(), x.stars.get(j).st(), 4);
		VenueData.log(Rooms.day(x.lv), Townsfolk.name(x.stars.get(0).key), "played a show at " + x.v.name + (x.more ? ", with an encore" : ""), 0);
	}

	// ================================================================ some evenings, and the stage's page
	private static VenueData.Venue near(ServerPlayer p, boolean asked) {
		VenueData.Venue best = null; double d = 64 * 64; for (VenueData.Venue v : VenueData.get().venues.values()) if (v.kind() == VenueData.Type.STAGE && v.open && (asked || !v.noShows) && v.dim.equals(p.level().dimension().identifier().toString())) { double q = p.distanceToSqr(v.x, v.y, v.z); if (q < d) { d = q; best = v; } }
		return best;
	}
	/** (Life, every other second) towards sunset, every two or three days */
	static void tick(net.minecraft.server.MinecraftServer s) {
		long t = s.overworld().getDefaultClockTime() % 24000L; if (t < 10800 || t > 13400) return;
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			if (p.isSpectator() || !(p.level() instanceof ServerLevel lv) || Chatter.hushed(p)) continue; VenueData.Venue v = near(p, false); if (v == null) continue; long day = Rooms.day(lv); if (v.lastGatherDay >= 0 && day - v.lastGatherDay < 2) continue;
			Town.House h = Town.of(p.getUUID()); if (h.did.getOrDefault("csno", -1L) == day || !Life.chance(0.03)) continue; if (Life.chance(0.35)) { Town.once(h, "csno", day); continue; } start(p, v);
		}
	}
	static boolean now(ServerPlayer p) { VenueData.Venue v = near(p, true); String s = v == null ? "There's no stage near you. Name an item \"Stage\" and put it in an item frame." : start(p, v); if (!s.isEmpty()) p.sendOverlayMessage(Component.literal(s).withColor(0xE0A0A0)); return s.isEmpty(); }
	/** (net.blackmarket.venues.VenueMenu) */
	public static void page(ServerPlayer p, VenueData.Venue v) {
		String id = p.getUUID().toString(); Page g = new Page("Concerts at " + v.name, 0xD89CFF).text("Emma and the two Gems can play here: two or three songs, by themselves or together. Each of them needs a room of their own nearby.").text("Want an encore? When they've finished, crouch, jump and clap (punch the air). Flowers thrown on the stage help, too.");
		boolean on = false; for (Show x : ON) on |= x.v == v; final boolean playing = on;
		g.button(on ? "End the show" : "Start a concert", on ? 0xE0A0A0 : 0x8AE08A, on ? "Everybody goes home early." : "Whoever's free comes over and plays.", q -> { if (playing) { for (Show x : List.copyOf(ON)) if (x.v == v) end(x); page(q, v); } else { String s = start(q, v); if (s.isEmpty()) q.closeContainer(); else { q.sendOverlayMessage(Component.literal(s).withColor(0xE0A0A0)); new Page("Concerts at " + v.name, 0xD89CFF).text(s, 0xE0A0A0).button("Back", 0xFFD098, "Back to the stage's concerts.", z -> page(z, v)).show(q, 1); } } });
		g.button("Evening shows: " + (v.noShows ? "Off" : "On"), v.noShows ? 0xE0A0A0 : 0x8AE08A, v.noShows ? "They only play when you ask. Click to turn on." : "Every few days, towards sunset, they play by themselves. Click to turn off.", q -> { v.noShows = !v.noShows; VenueData.dirty = true; page(q, v); });
		for (String k : STARS) { boolean home = Rooms.hasHome(id, k), out = sits(v, k); String n = k.equals("emma") ? "Emma" : k.equals("gem") ? "Gem of Creativity" : "Gem of Chaos"; g.button(n + ": " + (!home ? "No room yet" : out ? "Sitting out" : "Playing"), !home ? 0x909090 : out ? 0xE0A0A0 : 0x8AE08A, !home ? "Put \"" + (k.equals("emma") ? "Emma's Room" : n + "'s Room") + "\" in an item frame at home, and they can play." : out ? "Click to put them back in the show." : "Click to leave them out of the show.", q -> { v.sitOut ^= 1 << STARS.indexOf(k); VenueData.dirty = true; page(q, v); }); }
		g.show(p, 2);
	}
}
