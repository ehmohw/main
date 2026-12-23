package net.blackmarket.companion.life;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.blackmarket.companion.body.Crew;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.BlockPos;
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
 * ends it at once, for all of them. How often: 3.4e - one every 15-30 minutes (quiet chatter: 30-60; lots: 7.5-15); each scene waits 10 minutes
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
		// 3.4e
		final List<Object[]> seats = new ArrayList<>();    // {a, fallback j, text if none} - headed for a cushion
		final List<int[]> grabs = new ArrayList<>();       // {a (has it), j (it's theirs)} with the part in hidden
		final List<Object[]> threads = new ArrayList<>();  // {j, k, until, "r,g,b"} - a line of light between two of them

		// 3.4f
		Vec3[] marks;                                      // (each one's spot for the scene)

		Run(String name, Life.S[] cast, JsonArray beats, ServerPlayer owner) {
			this.name = name; this.cast = cast; this.beats = beats; this.owner = owner;
			gatherUntil = Life.now + 90;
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
			if (owner != null) Life.player(owner).nextScene = Math.min(Life.player(owner).nextScene, Life.now + 2400);      // (cut short: another soon, not the whole wait over)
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
			for (int[] g : grabs) { Life.S c = cast[g[0]]; c.carried = ItemStack.EMPTY; Life.carry(c.f, ItemStack.EMPTY); }
			grabs.clear();
		}

		net.minecraft.world.entity.Entity who(int j) { return j < 0 ? owner : cast[j].f; }

		/** "other": the one it plays to (the next in the cast) */
		String other(int a) { return cast[(a + 1) % cast.length].r.name; }

		void step() {
			for (Life.S c : cast) if (c.scene != this || !c.f.isAlive() || Life.held(c) && c.cushion == null || c.f.getTarget() != null) {
				abort(c.r.key + (c.scene != this ? " left it" : !c.f.isAlive() ? " gone" : Life.held(c) ? " held" : " fighting")); return; }
			// (the pack posing one of them for a moment - its own idle move, a jolt: the scene waits for it, 10 s at most)
			boolean posed = false;
			if (Life.now >= packUntil) for (Life.S c : cast) if (c.f.isNoAi()) posed = true;
			if (posed) {
				if (++pausedFor > 200) { abort("held by the pack"); return; }
				if (gathered) start++;
				return;
			}
			for (Props.Prop p : props) { p.scene = true; Props.tick(p); }
			if (!gathered) {
				Life.S lead = cast[0];
				if (marks == null) marks = marks();
				boolean close = true;                          // (3.4f: each to a spot of their own - spaced, facing you - not a huddle)
				for (int i = 0; i < cast.length; i++) {
					Life.S c = cast[i];
					if (flat(c.f.position(), marks[i]) > 0.8) {
						close = false;
						if (c.moveTo == null || c.moveTo.distanceToSqr(marks[i]) > 0.04) Life.go(c, marks[i], 0.3, 0.9);
					}
				}
				if (!close && Life.now < gatherUntil) return;
				if (DEBUG) {
					StringBuilder w = new StringBuilder("scene " + name + " gathered" + (close ? "" : " (not all on their spots)") + ":");
					for (int k = 0; k < cast.length; k++) w.append(' ').append(cast[k].r.key).append(String.format(" %.1f off [%.1f %.1f %.1f] at [%.1f %.1f %.1f]", flat(cast[k].f.position(), marks[k]), marks[k].x, marks[k].y, marks[k].z, cast[k].f.getX(), cast[k].f.getY(), cast[k].f.getZ()));
					w.append(String.format(" you [%.1f %.1f]", owner.getX(), owner.getZ()));
					org.slf4j.LoggerFactory.getLogger("bmcompanion").info(w.toString());
				}
				if (!close) {                                  // (someone couldn't reach their spot: close enough to the lead will do)
					for (int i = 1; i < cast.length; i++) if (cast[i].f.distanceTo(lead.f) > 3.6) {
						StringBuilder w = new StringBuilder("couldn't gather:");
						for (int k = 0; k < cast.length; k++) w.append(' ').append(cast[k].r.key).append(String.format(" %.1f off its spot (moving %s)", flat(cast[k].f.position(), marks[k]), cast[k].moveTo != null));
						abort(w.toString()); return;
					}
				}
				gathered = true; start = Life.now;
				for (Life.S c : cast) { c.moveTo = null; c.moveToE = null; c.f.getNavigation().stop(); }
				for (Life.S c : cast) {                        // (3.4f: half to the others, half to you - a little stage)
					Vec3 t = Vec3.ZERO; int k = 0;
					for (Life.S o : cast) if (o != c) { t = t.add(o.f.position()); k++; }
					t = k > 0 ? t.scale(1.0 / k).add(owner.position()).scale(0.5) : owner.position();
					float yaw = (float) (Math.toDegrees(Math.atan2(t.z - c.f.getZ(), t.x - c.f.getX())) - 90);
					c.f.setYRot(yaw); c.f.setYBodyRot(yaw); c.f.setYHeadRot(yaw);
				}
			}
			fetches(); turns(); seats(); threads();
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
					int alt = text.indexOf("||");                     // (3.4e: "spoken||wordless" - an animal cast as 'any' (Bender: a dog) never talks)
					if (alt >= 0) text = c.r.animal() ? text.substring(alt + 2) : text.substring(0, alt);
					Map<String, String> fill = new HashMap<>();
					fill.put("other", other(a)); fill.put("you", owner.getName().getString()); fill.put("me", c.r.name);
					boolean rev = text.startsWith("@!");                 // (3.4e: one of its lines, backwards - the Glitch's rewind gone wrong)
					if (rev) { text = Speech.pick(c.r, text.substring(2), fill); if (text != null) text = new StringBuilder(text).reverse().toString(); }
					else if (text.startsWith("@")) text = Speech.pick(c.r, text.substring(1), fill);
					else text = Speech.fill(text, fill);
					if (text != null) Life.sayText(c, text, Chatter.Kind.SCENE);
				}
				case "face" -> Life.face(c.f, c.r, b.get(3).getAsString(), b.get(4).getAsInt());
				case "g" -> Life.gesture(c.f, b.get(3).getAsString(), b.get(4).getAsInt(), c.lookId);
				case "go" -> { turns.remove(a); Life.go(c, cast[b.get(3).getAsInt()].f, b.get(4).getAsDouble(), b.size() > 5 ? b.get(5).getAsDouble() : 0.9); }
				case "back" -> moves.add(new int[] { 2, a, b.get(3).getAsInt(), Life.now + b.get(4).getAsInt() });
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
				// 3.4e
				case "prop" -> {                                   // ('prop', item, ticks, motion, x, y, z, scale[, "size:j"])  item "doll:j": j's own doll
					String item = b.get(3).getAsString();
					if (item.startsWith("doll:")) { Life.S d = cast[Integer.parseInt(item.substring(5))]; item = d.r.j.has("doll") ? d.r.j.get("doll").getAsString() : "minecraft:totem_of_undying"; }
					double sc = b.get(9).getAsDouble();
					if (b.size() > 10 && b.get(10).getAsString().startsWith("size:")) sc *= size(cast[Integer.parseInt(b.get(10).getAsString().substring(5))]);
					Props.Prop p = Props.held(c.f, item, b.get(4).getAsInt(), b.get(5).getAsString(),
						new Vec3(b.get(6).getAsDouble(), b.get(7).getAsDouble(), b.get(8).getAsDouble()), sc);
					if (p != null) props.add(p);
				}
				case "give" -> {                                   // ('give', j, x, y, z)  the last prop, to j (-1: you)
					Props.Prop p = last();
					if (p != null) { Props.give(p, who(b.get(3).getAsInt()), new Vec3(b.get(4).getAsDouble(), b.get(5).getAsDouble(), b.get(6).getAsDouble()));
						p.motion = "hold"; }
				}
				case "drop" -> { Props.Prop p = last(); if (p != null) { Life.at(p.e, "particle minecraft:poof ~ ~ ~ 0.1 0.1 0.1 0.01 4"); p.discard(); } }
				case "pmove" -> { Props.Prop p = last(); if (p != null) { p.motion = b.get(3).getAsString(); p.t0 = Life.now; p.dur = Math.max(p.dur, 24); } }
				case "grab" -> {                                   // ('grab', j, part)  snatched off j: it's in a's mouth now
					Life.S j = cast[b.get(3).getAsInt()];
					String part = b.get(4).getAsString();
					ItemStack it = Props.part(j, part);
					if (it.isEmpty()) break;
					hidden.add(b.get(3).getAsInt() + ":" + part); Life.gesture(j.f, "hide:" + part, 2400, -1);
					c.carried = it; Life.carry(c.f, it);
					grabs.add(new int[] { a, b.get(3).getAsInt() });
					Life.at(c.f, "playsound minecraft:entity.item.pickup neutral @a ~ ~ ~ 0.8 1.2");
				}
				case "return" -> {                                 // ('return', j, part)  given back
					int jj = b.get(3).getAsInt(); String part = b.get(4).getAsString();
					grabs.removeIf(g -> g[0] == a && g[1] == jj);
					c.carried = ItemStack.EMPTY; Life.carry(c.f, ItemStack.EMPTY);
					hidden.remove(jj + ":" + part); Life.gesture(cast[jj].f, "show:" + part, 0, -1);
					Life.gesture(cast[jj].f, "catch", 14, c.f.getId());
				}
				case "seat" -> {                                   // ('seat', j, text)  onto a free cushion; none: to j (-2: stay), and text
					int jj = b.get(3).getAsInt(); String text = b.size() > 4 ? b.get(4).getAsString() : "";
					seats.removeIf(o -> (int) o[0] == a);
					if (!Cushions.sits(c) || !(c.f.level() instanceof net.minecraft.server.level.ServerLevel level)) { noSeat(a, jj, text); break; }
					var cu = Cushions.free(level, owner.position(), 8, java.util.Arrays.asList(cast));
					if (cu == null) { noSeat(a, jj, text); break; }
					turns.remove(a);
					c.cushion = cu; c.stage = 0; Life.go(c, cu, 1.5, 1.15);
					seats.add(new Object[] { a, jj, text });
				}
				case "rise" -> {
					seats.removeIf(o -> (int) o[0] == a);
					if (c.cushion != null) { c.cushion = null; c.f.setOrderedToSit(false); c.f.setInSittingPose(false); Cushions.off(c.f); }
				}
				case "thread" -> {                                 // ('thread', j, k, ticks, "r,g,b" | "col:i")  i's own colour
					String col = b.get(6).getAsString();
					if (col.startsWith("col:")) { int rgb = cast[Integer.parseInt(col.substring(4))].r.col;
						col = String.format(java.util.Locale.ROOT, "%.2f,%.2f,%.2f", (rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f); }
					threads.add(new Object[] { b.get(3).getAsInt(), b.get(4).getAsInt(), Life.now + b.get(5).getAsInt(), col });
					Life.at(c.f, "playsound minecraft:block.amethyst_block.resonate neutral @a ~ ~ ~ 0.7 1.5");
				}
				default -> {}
			}
		}

		Props.Prop last() { for (int i = props.size() - 1; i >= 0; i--) if (props.get(i).holder != null && !props.get(i).done) return props.get(i); return null; }

		/** how big someone is (life_lines' SIZE: Bender's sticks) */
		static double flat(Vec3 a, Vec3 b) { double x = a.x - b.x, z = a.z - b.z; return Math.sqrt(x * x + z * z); }

		/** (3.4f) the cast's spots: a shallow arc across your view, facing you, at least 3.2 blocks off - the lead in the
		 *  middle, and the bigger the two neighbours, the wider the gap between them - each on ground they can stand on */
		Vec3[] marks() {
			int n = cast.length;
			Vec3 o = owner.position(), a = cast[0].f.position();
			Vec3 d = a.subtract(o).multiply(1, 0, 1);
			if (d.lengthSqr() < 0.25) d = Vec3.directionFromRotation(0, owner.getYRot());
			d = d.multiply(1, 0, 1).normalize();
			if (flat(a, o) < 3.2) a = new Vec3(o.x + d.x * 3.2, a.y, o.z + d.z * 3.2);
			Vec3 side = new Vec3(-d.z, 0, d.x);
			int[] seq = new int[n];                            // (left to right: the lead in the middle, the rest either side)
			int mid = (n - 1) / 2; seq[mid] = 0;
			for (int i = 1, l = mid - 1, r = mid + 1; i < n; i++) { if (i % 2 == 1 && r < n) seq[r++] = i; else if (l >= 0) seq[l--] = i; else seq[r++] = i; }
			double[] off = new double[n];
			for (int k = 1; k < n; k++) off[k] = off[k - 1] + Math.min(4.0, 0.8 + 0.85 * (size(cast[seq[k - 1]]) + size(cast[seq[k]])));
			double shift = n == 2 ? (off[0] + off[1]) / 2 : off[mid];
			Vec3[] m = new Vec3[n];
			var level = (net.minecraft.server.level.ServerLevel) owner.level();
			for (int k = 0; k < n; k++) {
				double x = off[k] - shift;
				Vec3 p = a.add(side.scale(x)).subtract(d.scale(0.18 * Math.abs(x)));   // (the ends a little nearer you)
				m[seq[k]] = stand(level, p);
			}
			return m;
		}

		static Vec3 stand(net.minecraft.server.level.ServerLevel level, Vec3 p) {
			BlockPos b = BlockPos.containing(p);
			for (int dy = 2; dy >= -3; dy--) {
				BlockPos at = b.above(dy);
				if (level.getBlockState(at.below()).isFaceSturdy(level, at.below(), net.minecraft.core.Direction.UP)
					&& level.getBlockState(at).getCollisionShape(level, at).isEmpty() && level.getBlockState(at.above()).getCollisionShape(level, at.above()).isEmpty()
					&& level.getFluidState(at).isEmpty())
					return new Vec3(p.x, at.getY(), p.z);
			}
			Vec3 near = Idle.near(level, p, 0, 1.2);
			return near != null ? near : p;
		}

		static double size(Life.S s) { return s.r.j.has("size") ? s.r.j.get("size").getAsDouble() : 1; }

		void noSeat(int a, int j, String text) {
			Life.S c = cast[a];
			if (j > -2) Life.go(c, who(j).position(), 0.9, 1.0);
			if (!text.isEmpty()) {
				Map<String, String> fill = new HashMap<>();
				fill.put("other", other(a)); fill.put("you", owner.getName().getString()); fill.put("me", c.r.name);
				Life.sayText(c, Speech.fill(text, fill), Chatter.Kind.SCENE);
			}
		}

		/** the ones headed for a cushion: on it when beside it; beaten to it - another, or none left */
		void seats() {
			for (var it = seats.iterator(); it.hasNext(); ) {
				Object[] o = it.next();
				int a = (int) o[0];
				Life.S c = cast[a];
				var cu = c.cushion;
				if (cu == null) { it.remove(); continue; }
				if (c.f.getVehicle() == cu) { it.remove(); continue; }
				boolean taken = !cu.isAlive() || !cu.getPassengers().isEmpty();
				if (taken) {
					var other = c.f.level() instanceof net.minecraft.server.level.ServerLevel level ? Cushions.free(level, owner.position(), 8, java.util.List.of()) : null;
					if (other != null) { c.cushion = other; Life.go(c, other, 1.5, 1.15); continue; }
					c.cushion = null; it.remove();
					Life.gesture(c.f, "shake", 16, -1);
					noSeat(a, (int) o[1], (String) o[2]);
					continue;
				}
				double d = c.f.position().distanceTo(cu.position());
				if (d >= 2.2 && c.moveTo == null) Life.go(c, cu, 1.2, 1.15);         // (its walk there given up short - again)
				if (d < 2.2 && Cushions.mount(c.f, cu)) {
					c.stage = 1; c.moveTo = null; c.moveToE = null; c.f.getNavigation().stop();
					it.remove();
				}
			}
		}

		/** the lines of light (the Keeper's threads; Dennis's tape) */
		void threads() {
			threads.removeIf(o -> Life.now > (int) o[2]);
			if (Life.now % 2 != 0) return;
			for (Object[] o : threads) {
				var a = who((int) o[0]); var b = who((int) o[1]);
				Vec3 p = a.position().add(0, a.getBbHeight() * 0.65, 0), q = b.position().add(0, b.getBbHeight() * 0.65, 0);
				double len = p.distanceTo(q);
				int n = (int) Math.min(24, Math.max(4, len * 5));
				StringBuilder cmd = new StringBuilder();
				for (int i = 0; i <= n; i++) {
					double u = i / (double) n;
					Vec3 x = p.add(q.subtract(p).scale(u)).add(0, -0.25 * Math.sin(Math.PI * u), 0);   // (a little slack in it)
					Life.at(a, String.format(java.util.Locale.ROOT, "particle minecraft:dust{color:[%s],scale:0.5} %.3f %.3f %.3f 0 0 0 0 1", o[3], x.x, x.y, x.z));
				}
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
				Life.S a = cast[m[1]], b = m[2] < 0 ? null : cast[m[2]];
				if (Life.now > m[3]) { a.moveTo = null; a.moveToE = null; if (m[0] == 0 && b != null) { b.moveTo = null; b.moveToE = null; } return true; }
				if (m[0] == 2) {                                   // backing off from j, still facing it
					net.minecraft.world.entity.Entity j = who(m[2]);
					Vec3 d = a.f.position().subtract(j.position()).multiply(1, 0, 1);
					if (d.lengthSqr() < 0.01) d = new Vec3(0, 0, 1);
					d = d.normalize();
					a.moveTo = null; a.moveToE = null; a.f.getNavigation().stop();
					float yaw = (float) Math.toDegrees(Math.atan2(d.x, -d.z));
					a.f.setYRot(yaw); a.f.setYBodyRot(yaw); a.f.setYHeadRot(yaw);
					a.f.move(net.minecraft.world.entity.MoverType.SELF, new Vec3(d.x * 0.3, 0, d.z * 0.3));   // (a step back each scene step, every 5 ticks - walls still stop it)
					return false;
				}
				if (b == null) {                                   // (circling you)
					double ang = (Life.now % 120) / 120.0 * Math.PI * 2 + m[1] * Math.PI * 2 / cast.length;
					Life.go(a, owner.position().add(Math.cos(ang) * 2.6, 0, Math.sin(ang) * 2.6), 0.6, 1.1);
					return false;
				}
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
			boolean hush = Chatter.hushed(p);
			if (fight || hush || pp.sleeping || r.from.distanceToSqr(p.position()) > 64 || p.level() != r.cast[0].f.level())
				r.abort(fight ? "a fight" : hush ? "no time for it" : pp.sleeping ? "you slept" : "you moved off");
			else r.step();
		}
		RUNS.removeIf(r -> r.done);
		// 3.5v, the owner: "I think we made the scenes with duos/trios a bit *too* rare ... balance it better without making them incredibly
		//  rare": you needn't stand like a post - pottering about in one place (within 6 blocks, 15 seconds) will do
		if (pp.spot == null || pp.spot.distanceToSqr(p.position()) > 36) { pp.spot = p.position(); pp.spotSince = Life.now; }
		boolean idle = !fight && Life.now - pp.spotSince > 300 && !p.isSprinting() && !pp.sleeping;
		// 3.4e (the owner: "if they happen too often, it doesn't feel special - once every 15-30 minutes"): the next scene comes a
		// random 15-30 minutes after the last (quiet chatter: 30-60; lots: 7.5-15), and only once you've stood about a while
		if (pp.nextScene < 0) pp.nextScene = Life.now + 3600 + ThreadLocalRandom.current().nextInt(2400);        // (the first: 3 to 5 minutes in)
		if (!idle || Life.now < pp.nextScene || !Chatter.quiet(p) || !Life.chance(0.08)) return;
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
			if (when.equals("day") && !day || when.equals("cold") && !pp.cold || when.equals("night") && (t < 13000 || t > 23000)) continue;
			Integer at = pp.sceneAt.get(name);
			if (at != null && Life.now - at < 36000) continue;                          // (3.5v: more often, so not the same one twice in half an hour)
			if (sc.has("cushions") && !cushionsFit(p, sc)) continue;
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

	/** 3.4e: ticks till the next scene may start - 15 to 30 minutes (halved on lots of chatter, doubled on quiet) */
	static int gap(Life.P pp) {
		int g = 8400 + ThreadLocalRandom.current().nextInt(6001);              // (3.5v: 7 to 12 minutes; it was 15 to 30)
		return pp.chatter == 0 ? g * 2 : pp.chatter == 2 ? g / 2 : g;
	}

	/** 3.4e: a cushion scene needs its cushions free near you (musical cushions: one fewer than them, exactly) */
	static boolean cushionsFit(ServerPlayer p, JsonObject sc) {
		int n = 0;
		for (var cu : p.level().getEntitiesOfClass(net.minecraft.world.entity.decoration.Cushion.class, p.getBoundingBox().inflate(8, 2, 8)))
			if (cu.isAlive() && cu.getPassengers().isEmpty()) n++;
		int min = sc.get("cushions").getAsInt(), max = sc.has("cmax") ? sc.get("cmax").getAsInt() : 99;
		return n >= min && n <= max;
	}

	static boolean play(ServerPlayer p, Life.P pp, JsonObject sc, Life.S[] cast) {
		String name = sc.get("name").getAsString();
		Run run = new Run(name, cast, sc.getAsJsonArray("beats"), p);
		for (Life.S c : cast) { Life.begin(c, "scene", 2400); c.scene = run; }
		RUNS.add(run);
		pp.lastScene = Life.now;
		pp.nextScene = Life.now + gap(pp);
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
