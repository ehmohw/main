package net.blackmarket.companion.life;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.blackmarket.companion.body.Crew;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 3.4a: DUO AND TRIO SCENES. When you've stood about a while with two or three of the roster out, now and then they play a
 * little scene together (life_lines.py: Ava fussing over Emma, Pearl's twirl lesson, the old team's hands-in, Bender sniffing
 * a newcomer hello, the zoomies ...). A scene gathers its cast close, then plays its beats on time: lines, looks, faces,
 * gestures, chases, circling, particles, sounds. Anything real (a fight, you walking off, one of them sat or called away)
 * ends it at once, for all of them. How often: the chatter setting (quiet: rarely; lots: often); each scene waits 10 minutes
 * before it can come again.
 */
final class Scenes {
	private Scenes() {}

	static final List<Run> RUNS = new ArrayList<>();
	static final boolean DEBUG = Boolean.getBoolean("bmcompanion.debug");   // (logs why a scene stopped early)

	static final class Run {
		final String name; final Life.S[] cast; final JsonArray beats; final ServerPlayer owner;
		int start, idx, end; boolean done, gathered;
		final int gatherUntil;
		final Vec3 from;                                   // (where you were as it began: wander off 8 blocks and it ends)
		final List<int[]> moves = new ArrayList<>();      // {kind 0 chase / 1 circle, a, b, until}
		// 3.4b
		int packUntil;                                    // (the pack is posing them - its own moment, a 'dp' beat - till then)
		final List<Props.Prop> props = new ArrayList<>();
		final List<int[]> fetches = new ArrayList<>();    // {a, j, prop index, stage}  (stage 2: done)
		final java.util.Set<String> hidden = new java.util.HashSet<>();   // ("a:role" - shown again when it ends)
		final Map<Integer, Integer> turns = new HashMap<>();             // (a -> who it keeps its body turned to: -1 you)
		int waitA = -1, waitUntil, pausedFor;

		Run(String name, Life.S[] cast, JsonArray beats, ServerPlayer owner) {
			this.name = name; this.cast = cast; this.beats = beats; this.owner = owner;
			gatherUntil = Life.now + 60;
			from = owner.position();
			int last = 0;
			for (var b : beats) last = Math.max(last, b.getAsJsonArray().get(0).getAsInt());
			end = last + 50;
		}

		/** stop it, for everyone in it */
		void abort() { abort("ended"); }

		void abort(String why) {
			if (done) return;
			if (DEBUG) org.slf4j.LoggerFactory.getLogger("bmcompanion").info("scene {} stopped: {}", name, why);
			done = true;
			cleanup();
			for (Life.S c : cast) if (c.scene == this) { c.scene = null; Life.end(c); Life.gesture(c.f, "stop", 0, -1); }
		}

		void finish() {
			if (done) return;
			done = true;
			cleanup();
			for (Life.S c : cast) if (c.scene == this) { c.scene = null; Life.end(c); }
		}

		/** its props gone, every part back, nothing left in a mouth */
		void cleanup() {
			for (Props.Prop p : props) p.discard();
			for (String h : hidden) { String[] k = h.split(":", 2); Life.gesture(cast[Integer.parseInt(k[0])].f, "show:" + k[1], 0, -1); }
			for (int[] f : fetches) if (f[3] < 2) { Life.S c = cast[f[0]]; c.carried = ItemStack.EMPTY; Life.carry(c.f, ItemStack.EMPTY); }
		}

		net.minecraft.world.entity.Entity who(int j) { return j < 0 ? owner : cast[j].f; }

		/** "other": the one it plays to (the next in the cast) */
		String other(int a) { return cast[(a + 1) % cast.length].r.name; }

		void step() {
			for (Life.S c : cast) if (c.scene != this || !c.f.isAlive() || Life.held(c) || c.f.getTarget() != null) {
				abort(c.r.key + (c.scene != this ? " left it" : !c.f.isAlive() ? " gone" : Life.held(c) ? " held" : " fighting")); return; }
			// (the pack posing one of them for a moment - its own idle move, a jolt: the scene waits for it, 10 s at most)
			boolean posed = false;
			if (Life.now >= packUntil) for (Life.S c : cast) if (c.f.isNoAi()) posed = true;
			if (posed) {
				if (++pausedFor > 200) { abort("held by the pack"); return; }
				if (gathered) start++;
				return;
			}
			for (Props.Prop p : props) Props.tick(p);
			if (!gathered) {
				Life.S lead = cast[0];
				boolean close = true;
				for (int i = 1; i < cast.length; i++) {
					Life.S c = cast[i];
					if (c.f.distanceTo(lead.f) > 3.2) { close = false; if (c.moveTo == null) Life.go(c, lead.f, 2.2, 0.9); }
				}
				if (!close && Life.now < gatherUntil) return;
				if (!close) { abort("couldn't gather"); return; }
				gathered = true; start = Life.now;
				for (Life.S c : cast) { c.moveTo = null; c.moveToE = null; c.f.getNavigation().stop(); }
			}
			fetches(); turns();
			if (waitA >= 0) {                                // (held till the fetch is done)
				boolean pending = false;
				for (int[] f : fetches) if (f[0] == waitA && f[3] < 2) pending = true;
				if (pending && Life.now < waitUntil) { start++; moves(Life.now - start); return; }
				waitA = -1;
			}
			int t = Life.now - start;
			while (idx < beats.size() && beats.get(idx).getAsJsonArray().get(0).getAsInt() <= t && waitA < 0) beat(beats.get(idx++).getAsJsonArray());
			moves(t);
			if (t >= end) finish();
		}

		void beat(JsonArray b) {
			int a = b.get(1).getAsInt();
			Life.S c = cast[a];
			String act = b.get(2).getAsString();
			switch (act) {
				case "look" -> { c.lookId = who(b.get(3).getAsInt()).getId(); c.lookUntil = Life.now + 200; }
				case "say" -> {
					String text = b.get(3).getAsString();
					Map<String, String> fill = new HashMap<>();
					fill.put("other", other(a)); fill.put("you", owner.getName().getString());
					if (text.startsWith("@")) text = Speech.pick(c.r, text.substring(1), fill);
					else text = Speech.fill(text, fill);
					if (text != null) Life.sayText(c, text);
				}
				case "face" -> Life.face(c.f, c.r, b.get(3).getAsString(), b.get(4).getAsInt());
				case "g" -> Life.gesture(c.f, b.get(3).getAsString(), b.get(4).getAsInt(), c.lookId);
				case "go" -> { turns.remove(a); Life.go(c, cast[b.get(3).getAsInt()].f, b.get(4).getAsDouble(), b.size() > 5 ? b.get(5).getAsDouble() : 0.9); }
				case "chase" -> moves.add(new int[] { 0, a, b.get(3).getAsInt(), Life.now + b.get(4).getAsInt() });
				case "circle" -> moves.add(new int[] { 1, a, b.get(3).getAsInt(), Life.now + b.get(4).getAsInt() });
				case "px" -> Life.particles(c.f, "minecraft:" + b.get(3).getAsString(), b.get(4).getAsInt());
				case "snd" -> Life.at(c.f, String.format(java.util.Locale.ROOT, "playsound %s neutral @a ~ ~ ~ 0.8 %.2f", b.get(3).getAsString(), b.get(4).getAsDouble()));
				// 3.4b
				case "turn" -> { turns.put(a, b.get(3).getAsInt()); c.moveTo = null; c.moveToE = null; c.f.getNavigation().stop(); }
				case "toss" -> {
					Props.Prop p = Props.toss(c, b.get(3).getAsString(), b.get(4).getAsDouble(), b.get(5).getAsInt(), owner);
					if (p != null) { props.add(p); hidden.add(a + ":" + p.part); Life.gesture(c.f, "hide:" + p.part, 2400, -1); }
				}
				case "fetchp" -> { if (!props.isEmpty()) fetches.add(new int[] { a, b.get(3).getAsInt(), props.size() - 1, 0 }); }
				case "wait" -> { waitA = a; waitUntil = Life.now + b.get(3).getAsInt(); }
				case "fling" -> {
					Vec3 away = c.f.position().subtract(cast[b.get(3).getAsInt()].f.position()).multiply(1, 0, 1);
					if (away.lengthSqr() < 0.01) away = Vec3.directionFromRotation(0, cast[b.get(3).getAsInt()].f.getYRot());
					double pw = b.get(4).getAsDouble();
					turns.remove(a); c.moveTo = null; c.moveToE = null; c.f.getNavigation().stop();
					c.f.setDeltaMovement(away.normalize().scale(0.75 * pw).add(0, 0.42 * pw, 0));
					c.f.needsSync = true;
					Life.at(c.f, "playsound minecraft:entity.player.attack.knockback neutral @a ~ ~ ~ 1 1.2");
				}
				case "hide" -> { hidden.add(a + ":" + b.get(3).getAsString()); Life.gesture(c.f, "hide:" + b.get(3).getAsString(), b.get(4).getAsInt() + 40, -1); }
				case "show" -> { hidden.remove(a + ":" + b.get(3).getAsString()); Life.gesture(c.f, "show:" + b.get(3).getAsString(), 0, -1); }
				case "pxat" -> Life.at(c.f, String.format(java.util.Locale.ROOT, "execute rotated as @s rotated ~ 0 run particle minecraft:%s ^%.2f ^%.2f ^%.2f %.2f %.2f %.2f 0.01 %d",
					b.get(3).getAsString(), b.get(5).getAsDouble(), b.get(6).getAsDouble(), b.get(7).getAsDouble(),
					b.get(8).getAsDouble(), b.get(8).getAsDouble(), b.get(8).getAsDouble(), b.get(4).getAsInt()));
				case "dp" -> {
					for (Life.S o : cast) if (o != c) o.f.addTag("bm.life_o");
					packUntil = Life.now + b.get(4).getAsInt();
					Life.at(c.f, "function bm:" + b.get(3).getAsString());
					for (Life.S o : cast) o.f.removeTag("bm.life_o");
				}
				case "sketch" -> {
					Props.Prop p = Props.sketch(c, b.get(3).getAsString(), b.get(4).getAsInt(), who(b.get(5).getAsInt()));
					if (p != null) props.add(p);
				}
				default -> {}
			}
		}

		/** a fetch: to what was tossed, pick it up, back to j - who takes it */
		void fetches() {
			for (int[] f : fetches) {
				if (f[3] >= 2) continue;
				Life.S c = cast[f[0]], j = cast[f[1]];
				Props.Prop p = props.get(f[2]);
				if (f[3] == 0) {
					if (!p.landed) continue;
					Vec3 at = p.to;
					if (c.moveTo == null || c.moveTo.distanceToSqr(at) > 1) Life.go(c, at, 0.6, 1.35);
					if (c.f.position().distanceToSqr(at) < 1.6 * 1.6) {
						p.discard();
						c.carried = p.item.copy(); Life.carry(c.f, c.carried);
						Life.at(c.f, "playsound minecraft:item.trident.return neutral @a ~ ~ ~ 0.7 1.4");
						f[3] = 1;
						Life.go(c, j.f, 1.5, 1.1);
					}
				} else {
					if (c.moveToE != j.f) Life.go(c, j.f, 1.5, 1.1);
					if (c.arrived || c.f.distanceTo(j.f) < 1.9) {
						c.carried = ItemStack.EMPTY; Life.carry(c.f, ItemStack.EMPTY);
						c.moveTo = null; c.moveToE = null;
						hidden.remove(f[1] + ":" + p.part);
						Life.gesture(j.f, "show:" + p.part, 0, -1);
						Life.gesture(j.f, "catch", 14, c.f.getId());
						j.lookId = c.f.getId(); j.lookUntil = Life.now + 60;
						f[3] = 2;
					}
				}
			}
		}

		/** the ones told to turn keep their bodies turned (standing still) */
		void turns() {
			for (var e : turns.entrySet()) {
				Life.S c = cast[e.getKey()];
				if (c.moveTo != null || c.moveToE != null) continue;
				net.minecraft.world.entity.Entity to = who(e.getValue());
				Vec3 d = to.position().subtract(c.f.position());
				float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
				c.f.setYRot(yaw); c.f.setYBodyRot(yaw); c.f.setYHeadRot(yaw);
			}
		}

		/** the chases (a after b, b running off - kept near you) and the circling (a round b) */
		void moves(int t) {
			moves.removeIf(m -> {
				Life.S a = cast[m[1]], b = cast[m[2]];
				if (Life.now > m[3]) { a.moveTo = null; a.moveToE = null; if (m[0] == 0) { b.moveTo = null; b.moveToE = null; } return true; }
				if (m[0] == 0) {
					Life.go(a, b.f, 1.0, 1.3);
					if (b.moveTo == null || b.arrived || b.f.distanceTo(a.f) < 2.5) {
						Vec3 away = b.f.position().subtract(a.f.position()).multiply(1, 0, 1);
						if (away.lengthSqr() < 0.01) away = new Vec3(1, 0, 0);
						Vec3 to = b.f.position().add(away.normalize().scale(4));
						if (to.distanceTo(owner.position()) > 7) to = owner.position().add(owner.position().subtract(b.f.position()).multiply(1, 0, 1).normalize().scale(3));
						Vec3 spot = Idle.near((net.minecraft.server.level.ServerLevel) owner.level(), to, 0, 1.5);
						Life.go(b, spot != null ? spot : to, 0.8, 1.2);
					}
				} else {
					double ang = (Life.now % 80) / 80.0 * Math.PI * 2;
					Vec3 to = b.f.position().add(Math.cos(ang) * 2.2, 0, Math.sin(ang) * 2.2);
					Life.go(a, to, 0.6, 1.0);
				}
				return false;
			});
		}
	}

	static void tick(ServerPlayer p, Life.P pp, List<Life.S> crew, boolean fight) {
		// the scenes on (this player's)
		for (Run r : new ArrayList<>(RUNS)) {
			if (r.owner != p) continue;
			if (fight || pp.sleeping || r.from.distanceToSqr(p.position()) > 64 || p.level() != r.cast[0].f.level())
				r.abort(fight ? "a fight" : pp.sleeping ? "you slept" : "you moved off");
			else r.step();
		}
		RUNS.removeIf(r -> r.done);
		boolean idle = !fight && Life.now - pp.idleSince > Idle.STILL + 100 && !pp.sleeping;
		int gap = pp.chatter == 0 ? 4800 : pp.chatter == 2 ? 900 : 2000;
		if (!idle || Life.now - pp.lastScene < gap || !Life.chance(0.08)) return;
		for (Run r : RUNS) if (r.owner == p) return;
		start(p, pp, crew);
	}

	/** a scene the free ones out with p can play (weighted), started; false if none fits */
	static boolean start(ServerPlayer p, Life.P pp, List<Life.S> crew) {
		List<Life.S> free = new ArrayList<>();
		for (Life.S st : crew) if (Life.free(st) && st.scene == null && st.f.distanceTo(p) < 12) free.add(st);
		if (free.size() < 2) return false;
		long t = p.level().getDefaultClockTime() % 24000L;
		boolean day = t < 12000 && !p.level().isRaining();
		List<Object[]> fits = new ArrayList<>();
		double total = 0;
		for (JsonObject sc : Roster.SCENES) {
			String name = sc.get("name").getAsString(), when = sc.has("when") ? sc.get("when").getAsString() : "idle";
			if (when.equals("day") && !day || when.equals("cold") && !pp.cold) continue;
			Integer at = pp.sceneAt.get(name);
			if (at != null && Life.now - at < 12000) continue;
			Life.S[] cast = cast(sc.getAsJsonArray("who"), free);
			if (cast == null) continue;
			double w = sc.has("weight") ? sc.get("weight").getAsDouble() : 1;
			if (!when.equals("idle")) w *= 2;
			fits.add(new Object[] { sc, cast, w });
			total += w;
		}
		if (fits.isEmpty()) return false;
		double r = ThreadLocalRandom.current().nextDouble(total);
		for (Object[] f : fits) {
			r -= (double) f[2];
			if (r > 0) continue;
			JsonObject sc = (JsonObject) f[0];
			return play(p, pp, sc, (Life.S[]) f[1]);
		}
		return false;
	}

	static boolean play(ServerPlayer p, Life.P pp, JsonObject sc, Life.S[] cast) {
		String name = sc.get("name").getAsString();
		Run run = new Run(name, cast, sc.getAsJsonArray("beats"), p);
		for (Life.S c : cast) { Life.begin(c, "scene", 2400); c.scene = run; }
		RUNS.add(run);
		pp.lastScene = Life.now;
		pp.sceneAt.put(name, Life.now);
		return true;
	}

	/** the named ones first, then "any" from who's left (shuffled) */
	static Life.S[] cast(JsonArray who, List<Life.S> free) {
		Life.S[] out = new Life.S[who.size()];
		List<Life.S> left = new ArrayList<>(free);
		for (int i = 0; i < who.size(); i++) {
			String k = who.get(i).getAsString();
			if (k.equals("any")) continue;
			Life.S m = null;
			for (Life.S s : left) if (s.r.key.equals(k)) { m = s; break; }
			if (m == null) return null;
			out[i] = m; left.remove(m);
		}
		java.util.Collections.shuffle(left);
		for (int i = 0; i < who.size(); i++) {
			if (out[i] != null) continue;
			if (left.isEmpty()) return null;
			out[i] = left.remove(0);
		}
		return out;
	}

	/** a named scene, now (the test hook: /bmlife scene) */
	static String force(ServerPlayer p, String name) {
		Life.P pp = Life.player(p);
		List<Life.S> crew = Life.crew(p);
		List<Life.S> free = new ArrayList<>();
		for (Life.S st : crew) if (!Life.held(st)) { if (!st.act.isEmpty()) Life.end(st); free.add(st); }
		for (JsonObject sc : Roster.SCENES) {
			if (!sc.get("name").getAsString().equals(name)) continue;
			Life.S[] cast = cast(sc.getAsJsonArray("who"), free);
			if (cast == null) {
				StringBuilder why = new StringBuilder("not everyone in it is out and free");
				for (Life.S st : crew) if (Life.held(st)) why.append(" (").append(st.r.key).append(": ").append(st.f.isOrderedToSit() ? "told to sit" : st.f.isPassenger() ? "riding"
					: Crew.post(st.f) != null ? "at a post" : "cuddled").append(')');
				return why.toString();
			}
			play(p, pp, sc, cast);
			return null;
		}
		return "no such scene";
	}
}
