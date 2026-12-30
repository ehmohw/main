package net.blackmarket.companion.life;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.math.Transformation;
import net.blackmarket.companion.mixin.DisplayAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * 5.4b: THE GEM OF CREATIVITY AND ITS BUDDIES, AT PLAY. The owner: "Allow the Gem of Creativity to spawn and play with the Buddies from its attacks for some of its idle animations".
 *   Out with you, when you've stopped, or at home: it draws up one to four of the ten it fights with, and they have a game: tag round it, ball, a dance, a parade, a show (each does its own trick), or peekaboo. Then they pop out again.
 *   They're pictures (Props), hurt nobody, and are gone the moment there's a fight, or you walk off. Their poses are the pack's own (buddies.json, mod/buddies_data.py). The pack's fighting ones (p231/bd) are nothing to do with these.
 *   /bmcompanion town buddies, or tag|ball|dance|parade|show|peekaboo after a "buddies" (buddiesball).
 */
final class Buddies {
	private Buddies() {}
	static final List<String> GAMES = List.of("tag", "ball", "dance", "parade", "show", "peekaboo");
	private record Part(String model, Quaternionf turn, Vector3f move) {}
	private record Kind(List<String> parts, Map<String, Map<String, Part>> poses, String a, String b) {}
	private static final Map<String, Kind> KINDS = new HashMap<>();
	private static final float SIZE = 0.8f;

	private static final class Bud { String n; Kind k; final Map<String, Props.Prop> parts = new HashMap<>(); final Map<String, String> model = new HashMap<>(); Vec3 at; float yaw; String pose = ""; int born; boolean in; double a; }
	private static final class Game { String what; Life.S st; ServerLevel lv; boolean home; int began = Life.now, until, next, turn = -1, from; final List<Bud> who = new ArrayList<>(); Props.Prop ball; Vec3 ballFrom; int thrown; double way = 1; boolean off; }
	private static final Map<TamableAnimal, Game> ON = new java.util.WeakHashMap<>();
	private static final Map<UUID, Integer> NEXT = new HashMap<>();
	private static final java.util.Random R = new java.util.Random();

	static void stopping() { for (Game g : ON.values()) clear(g); ON.clear(); NEXT.clear(); }
	private static void read() {
		if (!KINDS.isEmpty()) return;
		try (var in = Buddies.class.getResourceAsStream("/data/bmcompanion/buddies.json")) {
			if (in == null) return;
			JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			for (String n : o.keySet()) {
				JsonObject k = o.getAsJsonObject(n); List<String> parts = new ArrayList<>(); k.getAsJsonArray("parts").forEach(e -> parts.add(e.getAsString())); Map<String, Map<String, Part>> poses = new HashMap<>(); JsonObject ps = k.getAsJsonObject("poses");
				for (String q : ps.keySet()) { Map<String, Part> m = new HashMap<>(); for (var e : ps.getAsJsonObject(q).entrySet()) { JsonArray v = e.getValue().getAsJsonArray(); m.put(e.getKey(), new Part("bm:" + v.get(0).getAsString(), new Quaternionf(v.get(1).getAsFloat(), v.get(2).getAsFloat(), v.get(3).getAsFloat(), v.get(4).getAsFloat()), new Vector3f(v.get(5).getAsFloat(), v.get(6).getAsFloat(), v.get(7).getAsFloat()))); } poses.put(q, m); }
				KINDS.put(n, new Kind(parts, poses, k.getAsJsonArray("move").get(0).getAsString(), k.getAsJsonArray("move").get(1).getAsString()));
			}
		} catch (Exception x) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: the Buddies", x); }
	}

	// ---------------------------------------------------------------- when
	/** (Life, each tick) */
	static void run() {
		if (!ON.isEmpty()) for (Game g : List.copyOf(ON.values())) { boolean y; try { y = play(g); } catch (Exception x) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: the Gem's Buddies", x); y = false; } if (!y) end(g); }
		if (Life.now % 40 != 21) return;
		for (Life.S st : List.copyOf(Life.STATES.values())) {
			if (!st.r.key.equals("gem") || st.f.isRemoved() || ON.containsKey(st.f)) continue;
			int next = NEXT.computeIfAbsent(st.f.getUUID(), u -> Life.now + 1200 + R.nextInt(2400));
			if (Life.now < next || !able(st, false)) continue;
			NEXT.put(st.f.getUUID(), Life.now + 4800 + R.nextInt(6000)); start(st, null);
		}
	}
	private static Rooms.Live live(Life.S st) { for (Rooms.Live l : Rooms.LIVE.values()) if (l.host == st.f) return l; return null; }
	private static boolean able(Life.S st, boolean asked) {
		if (st.lying != 0 || st.f.getTarget() != null || !asked && !Life.free(st) && !(st.act.equals("wander") && !Life.busy(st)) || Trance.active(st.f) || !(st.f.level() instanceof ServerLevel lv) || Rooms.dread(lv.getServer(), lv)) return false;
		Rooms.Live l = live(st); if (l != null) { ServerPlayer p = lv.getNearestPlayer(st.f, 28) instanceof ServerPlayer q ? q : null; return p != null && (asked || Town.idle(l) && !Town.abed(lv, l)); }
		return st.owner != null && st.owner.level() == lv && st.f.distanceTo(st.owner) < 12 && (asked || Life.now - Life.player(st.owner).idleSince > 240 && Chatter.quiet(st.owner));
	}
	/** (a command) any of yours about, now */
	static boolean now(ServerPlayer p, String what) {
		for (Life.S st : List.copyOf(Life.STATES.values())) if (st.r.key.equals("gem") && !st.f.isRemoved() && st.f.level() == p.level() && st.f.distanceTo(p) < 40 && !ON.containsKey(st.f) && able(st, true) && start(st, what.isEmpty() ? null : what)) return true;
		return false;
	}

	private static boolean start(Life.S st, String what) {
		read(); if (KINDS.isEmpty() || !(st.f.level() instanceof ServerLevel lv)) return false;
		Game g = new Game(); g.st = st; g.lv = lv; g.home = live(st) != null; g.what = what != null && GAMES.contains(what) ? what : GAMES.get(R.nextInt(GAMES.size())); g.way = R.nextBoolean() ? 1 : -1;
		int n = switch (g.what) { case "tag", "peekaboo" -> 1; case "ball" -> 2; case "parade" -> 4; default -> 3; };
		List<String> names = new ArrayList<>(KINDS.keySet()); Collections.shuffle(names);
		if (g.what.equals("show") && names.indexOf("zapper") < 3) { names.remove("dessa"); names.add(names.indexOf("zapper") + 1, "dessa"); }                          // (he likes to light her up)
		for (int i = 0; i < n; i++) { Bud b = new Bud(); b.n = names.get(i); b.k = KINDS.get(b.n); b.a = angle(g, i, n); b.born = 14 + i * 9; g.who.add(b); }
		g.until = switch (g.what) { case "peekaboo" -> 300; case "show" -> 80 + n * 90; case "ball" -> 460; default -> 380; }; g.next = 60 + n * 9;
		if (!st.act.isEmpty()) Life.end(st); Life.begin(st, "buddies", 0); st.moveTo = null; st.moveToE = null; st.f.getNavigation().stop(); st.f.addTag("bm.lfz"); ON.put(st.f, g);
		Life.at(st.f, "particle minecraft:enchant ~ ~1.15 ~ 0.4 0.4 0.4 0.6 16"); Life.at(st.f, "playsound minecraft:block.amethyst_block.resonate neutral @a[distance=..16] ~ ~ ~ 0.6 1.4"); pose(st.f, "conjure"); Duo.later(30, () -> { if (!st.f.isRemoved()) pose(st.f, "idle_a"); });
		if (net.fabricmc.loader.api.FabricLoader.getInstance().isDevelopmentEnvironment()) net.blackmarket.companion.BMCompanion.LOG.info("BUDDIES {} {}", g.what, g.who.stream().map(b -> b.n).toList());
		return true;
	}
	private static void pose(TamableAnimal f, String p) { Life.at(f, "function bm:p231/pose/" + p); }
	private static double angle(Game g, int i, int n) {
		double yaw = Math.toRadians(g.st.f.yBodyRot) + Math.PI / 2;                                    // (straight ahead of it)
		return switch (g.what) { case "peekaboo" -> yaw + Math.PI; case "show" -> yaw + (i - (n - 1) / 2.0) * 0.75; case "ball" -> yaw + (i == 0 ? -0.8 : 0.8); case "parade" -> yaw - i * 0.8 * g.way; default -> yaw + Math.PI * 2 * i / n; };
	}

	// ---------------------------------------------------------------- them
	/** on the ground, that way and about that far, wherever there's room for it */
	private static Vec3 spot(Game g, double a, double r) {
		Vec3 c = g.st.f.position();
		for (double q = r; q >= 0.65; q -= 0.25) { double x = c.x + Math.cos(a) * q, z = c.z + Math.sin(a) * q; for (int dy : new int[] { 0, 1, -1 }) { BlockPos b = BlockPos.containing(x, c.y + dy + 0.1, z); var under = g.lv.getBlockState(b.below()).getCollisionShape(g.lv, b.below()); var in = g.lv.getBlockState(b).getCollisionShape(g.lv, b); if (under.isEmpty() || !in.isEmpty() && in.max(net.minecraft.core.Direction.Axis.Y) > 0.6 || !g.lv.getBlockState(b.above()).getCollisionShape(g.lv, b.above()).isEmpty()) continue; return new Vec3(x, in.isEmpty() ? b.getY() - 1 + under.max(net.minecraft.core.Direction.Axis.Y) : b.getY() + in.max(net.minecraft.core.Direction.Axis.Y), z); } }
		return new Vec3(c.x + Math.cos(a) * 0.65, c.y, c.z + Math.sin(a) * 0.65);
	}
	private static void show(Game g, Bud b, String pose, float grow, int ease) {
		Map<String, Part> m = b.k.poses.getOrDefault(pose, b.k.poses.get("idle_a")); b.pose = pose; float s = SIZE * Math.max(grow, 0.001f);
		for (String part : b.k.parts) {
			Part p = m.get(part); Props.Prop q = b.parts.get(part);
			if (q == null || q.e == null || q.e.isRemoved()) { if (p == null) continue; q = Outside.prop(g.lv, b.at, p.model, 0.001); if (q == null) continue; q.e.setYRot(b.yaw); b.parts.put(part, q); b.model.put(part, p.model); }
			if (p != null && !p.model.equals(b.model.get(part))) { q.e.getSlot(0).set(Props.stack(p.model)); b.model.put(part, p.model); }
			var d = (DisplayAccess) q.e; d.bm$setInterpolation(ease); d.bm$setInterpolationDelay(0);
			d.bm$setTransformation(p == null ? new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(0, 0, 0), new Quaternionf()) : new Transformation(new Vector3f(p.move).mul(s), new Quaternionf(p.turn), new Vector3f(s, s, s), new Quaternionf()));
		}
	}
	private static void move(Bud b, Vec3 to, float yaw) { b.at = to; b.yaw = yaw; for (Props.Prop q : b.parts.values()) if (q.e != null && !q.e.isRemoved()) q.e.snapTo(to.x, to.y, to.z, yaw, 0); }
	private static void gone(Bud b) { for (Props.Prop q : b.parts.values()) { Props.ALL.remove(q); q.discard(); } b.parts.clear(); }
	private static void clear(Game g) { for (Bud b : g.who) gone(b); if (g.ball != null) { Props.ALL.remove(g.ball); g.ball.discard(); g.ball = null; } }
	private static void end(Game g) { ON.remove(g.st.f); clear(g); if (g.st.f.isRemoved()) return; Life.letGo(g.st); if (g.st.lying == 0 && !Trance.active(g.st.f)) g.st.f.removeTag("bm.lfz"); if (g.st.act.equals("buddies")) Life.end(g.st); NEXT.put(g.st.f.getUUID(), Life.now + 4800 + R.nextInt(6000)); }
	private static void puff(Game g, Vec3 v, String part, double y, double w, double sp, int n) { Life.at(g.st.f, String.format(Locale.ROOT, "particle minecraft:%s %.2f %.2f %.2f %.2f %.2f %.2f %.3f %d", part, v.x, v.y + y, v.z, w, w, w, sp, n)); }
	private static void note(Game g, String s, double v, double p) { Life.at(g.st.f, String.format(Locale.ROOT, "playsound minecraft:%s neutral @a[distance=..16] ~ ~ ~ %.2f %.3f", s, v, p)); }
	private static void look(Game g, Vec3 at) { Life.hold(g.st, Care.toward(g.st.f.position(), at), 30); }
	/** its own trick, for show */
	private static void trick(Game g, Bud b) {
		switch (b.n) {
			case "zapper" -> { puff(g, b.at, "electric_spark", 0.5, 0.35, 0.3, 22); note(g, "block.copper_bulb.turn_on", 0.8, 1.6); for (Bud o : g.who) if (o.n.equals("dessa") && o.in) { show(g, o, "strike", 1.1f, 3); puff(g, o.at, "end_rod", 0.8, 0.3, 0.08, 18); Duo.later(22, () -> { if (!o.parts.isEmpty()) show(g, o, "happy", 1, 5); }); } }
			case "dessa" -> { puff(g, b.at, "end_rod", 0.8, 0.3, 0.1, 24); note(g, "block.amethyst_block.chime", 1, 1.6); }
			case "bubbles" -> { puff(g, b.at, "bubble_pop", 0.8, 0.5, 0.05, 26); note(g, "entity.puffer_fish.blow_out", 0.6, 1.6); }
			case "robo" -> { puff(g, b.at, "small_flame", 0.1, 0.15, 0.03, 14); note(g, "entity.iron_golem.step", 0.6, 1.5); }
			case "chase" -> { puff(g, b.at, "item_slime", 0.2, 0.35, 0.1, 14); note(g, "entity.slime.jump", 0.7, 1.3); }
			case "limer" -> { puff(g, b.at, "poof", 0.1, 0.35, 0.03, 9); note(g, "entity.slime.squish", 0.6, 0.9); }
			case "spike" -> { puff(g, b.at, "crit", 0.4, 0.4, 0.25, 22); note(g, "block.grindstone.use", 0.35, 1.6); }
			case "cheferoni" -> { puff(g, b.at, "dust{color:[0.95,0.3,0.2],scale:0.9}", 1.1, 0.35, 0.02, 12); puff(g, b.at, "dust{color:[1.0,0.85,0.4],scale:0.9}", 1.1, 0.35, 0.02, 12); note(g, "entity.egg.throw", 0.7, 0.9); }
			case "chico" -> { puff(g, b.at, "crit", 0.7, 0.3, 0.1, 8); note(g, "entity.chicken.ambient", 0.5, 1.4); }
			default -> { puff(g, b.at, "happy_villager", 0.8, 0.35, 0.02, 9); note(g, "entity.parrot.fly", 0.8, 1.7); }
		}
	}
	private static final float[] TUNE = { 1.0f, 1.26f, 1.498f, 1.26f, 1.682f, 1.498f, 1.26f, 1.122f };

	/** each tick; false: it's over */
	private static boolean play(Game g) {
		TamableAnimal f = g.st.f; int t = Life.now - g.began;
		if (f.isRemoved() || !f.isAlive() || f.level() != g.lv || f.getTarget() != null || g.st.lying != 0 || !g.st.act.equals("buddies") || Trance.active(f) || t > g.until + 40) return false;
		if (!g.home && (g.st.owner == null || g.st.owner.level() != g.lv || g.st.owner.distanceTo(f) > 13)) { if (!g.off) { g.off = true; g.until = Math.min(g.until, t + 1); } }
		if (t >= g.until && t < g.until + 12) { if (t == g.until) { for (Bud b : g.who) if (b.in) { show(g, b, "vanish", 1.2f, 3); } if (g.ball != null) { Props.ALL.remove(g.ball); g.ball.discard(); g.ball = null; } } if (t == g.until + 4) for (Bud b : g.who) if (b.in) { show(g, b, "vanish", 0, 5); puff(g, b.at, "end_rod", 0.5, 0.25, 0.02, 7); note(g, "block.note_block.bit", 0.4, 0.89); } return true; }
		if (t >= g.until + 12) { for (Bud b : g.who) gone(b); if (!g.off) { Life.gesture(f, "hop", 20, -1); Life.face(f, g.st.r, "happy", 90); } return false; }
		int up = 0;
		for (Bud b : g.who) {
			if (t < b.born) continue; up++;
			if (t == b.born) { b.at = spot(g, b.a, 1.5); b.yaw = Care.toward(b.at, f.position()); show(g, b, "appear", 0.15f, 0); b.in = true; puff(g, b.at, "end_rod", 0.6, 0.25, 0.03, 9); note(g, "block.note_block.bit", 0.6, 1.26 + 0.14 * g.who.indexOf(b)); }
			else if (t == b.born + 1) show(g, b, "appear", 1.15f, 4); else if (t == b.born + 7) show(g, b, "happy", 1, 4);
		}
		if (t < g.next && g.turn < 0 || up < g.who.size()) { if (t % 10 == 0 && !g.who.isEmpty()) look(g, g.who.get(0).at == null ? f.position().add(Math.cos(g.who.get(0).a), 0, Math.sin(g.who.get(0).a)) : g.who.get(0).at); return true; }
		if (g.turn < 0) { g.turn = 0; g.from = t; g.next = t; } int k = t - g.from;
		switch (g.what) {
			case "tag", "parade" -> {
				boolean tag = g.what.equals("tag"); int lap = k % 130; boolean stop = tag && lap >= 100;                                  // (round and round; a breather, a laugh, and off the other way)
				if (tag && lap == 100) { for (Bud b : g.who) { show(g, b, "happy", 1, 4); puff(g, b.at, "happy_villager", 0.8, 0.3, 0.02, 4); } Life.gesture(f, "hop", 20, -1); note(g, "block.note_block.bit", 0.6, 1.68); } if (tag && lap == 129) g.way = -g.way;
				for (Bud b : g.who) {
					if (stop) { if (k % 4 == 0) move(b, b.at, turn(b.yaw, Care.toward(b.at, f.position()), 40)); continue; }
					b.a += g.way * (tag ? 0.085 : 0.05); Vec3 to = spot(g, b.a, tag ? 1.55 : 1.7); to = new Vec3(b.at.x + (to.x - b.at.x) * 0.6, b.at.y + (to.y - b.at.y) * 0.35, b.at.z + (to.z - b.at.z) * 0.6); Vec3 go = to.subtract(b.at);
					move(b, to, go.horizontalDistanceSqr() > 1e-5 ? turn(b.yaw, Care.toward(b.at.subtract(go), b.at), 30) : b.yaw); if (k % 5 == 0) show(g, b, k % 10 == 0 ? b.k.a : b.k.b, 1, 5);
				}
				if (k % 6 == 0) look(g, g.who.get(0).at); if (!tag && k % 10 == 0) note(g, "block.note_block.bit", 0.35, TUNE[k / 10 % 8] / 1.0);
			}
			case "dance" -> {
				if (k % 8 == 0) { int n = k / 8; note(g, "block.note_block.bit", 0.45, TUNE[n % 8]); if (n % 2 == 0) note(g, "block.note_block.basedrum", 0.3, 1.2); for (int i = 0; i < g.who.size(); i++) { Bud b = g.who.get(i); show(g, b, n % 16 >= 14 ? "happy" : (n + i) % 2 == 0 ? b.k.a : b.k.b, 1, 6); } if (n % 4 == 0) puff(g, g.who.get(n / 4 % g.who.size()).at, "note", 1.3, 0.2, 1, 1); if (n % 8 == 4) Life.gesture(f, n % 16 == 4 ? "spin" : "hop", 20, -1); }
				for (Bud b : g.who) { b.a += g.way * 0.012; Vec3 v = spot(g, b.a, 1.45); double y = Math.abs(Math.sin(k * Math.PI / 8)) * 0.16; move(b, new Vec3(v.x, v.y + y, v.z), k / 64 % 2 == 1 ? b.yaw + 11.25f : turn(b.yaw, Care.toward(v, f.position()), 25)); }
			}
			case "show" -> {
				int i = k / 90, q = k % 90; if (i >= g.who.size()) { if (q == 0) { for (Bud b : g.who) show(g, b, "happy", 1, 4); Life.gesture(f, "hop", 20, -1); g.until = t + 50; } return true; }
				Bud b = g.who.get(i); if (q % 12 == 0) look(g, b.at); if (q < 24 && q % 6 == 0) show(g, b, q % 12 == 0 ? b.k.a : b.k.b, 1, 6); if (q == 26) show(g, b, "wind", 1, 8);
				if (q > 34 && q < 46) { double y = Math.sin((q - 34) * Math.PI / 12) * 0.45; move(b, new Vec3(b.at.x, spot(g, b.a, 1.5).y + y, b.at.z), b.yaw + 30); } if (q == 38) { show(g, b, "strike", 1.1f, 3); trick(g, b); }
				if (q == 46) move(b, spot(g, b.a, 1.5), Care.toward(b.at, f.position())); if (q == 54) { show(g, b, "happy", 1, 5); Life.gesture(f, R.nextBoolean() ? "hop" : "nod", 22, -1); Life.face(f, g.st.r, "happy", 60); note(g, "block.note_block.bit", 0.6, 1.68); }
			}
			case "peekaboo" -> {
				Bud b = g.who.get(0); int q = k % 64, n = k / 64; if (n >= 3) { if (q == 0) { show(g, b, "happy", 1, 4); Life.gesture(f, "hop", 20, -1); puff(g, b.at, "heart", 1.1, 0.25, 0, 3); g.until = t + 46; } return true; }
				if (q == 12) { look(g, b.at); show(g, b, "happy", 1, 3); Life.gesture(f, "hop", 16, -1); note(g, "block.note_block.bit", 0.7, 1.68); puff(g, b.at, "happy_villager", 0.9, 0.3, 0.02, 4); }                          // (boo!)
				if (q == 40) show(g, b, "vanish", 0, 4); if (q == 46) { puff(g, b.at, "end_rod", 0.5, 0.2, 0.02, 5); b.a += Math.PI * (0.7 + R.nextDouble() * 0.6); Vec3 v = spot(g, b.a, 1.35); move(b, v, Care.toward(v, f.position())); } if (q == 58) { show(g, b, "appear", 1.15f, 3); note(g, "block.note_block.bit", 0.35, 0.8); }
			}
			default -> {                                                                              // ball: it, one of them, the other...
				int n = g.who.size() + 1; if (g.ball == null) { g.ball = Outside.prop(g.lv, f.position().add(0, 0.7, 0), "bm:home_ball", 0.3); if (g.ball == null) return false; g.turn = 0; g.ballFrom = f.position().add(0, 0.7, 0); g.thrown = k + 6; Life.gesture(f, "nod", 14, -1); }
				Bud to = g.turn % n == n - 1 ? null : g.who.get(g.turn % n); Vec3 end = to == null ? f.position().add(0, 0.75, 0) : to.at.add(0, 0.55, 0); int d = k - g.thrown, fly = 15;
				if (d >= 0 && d <= fly) { double u = d / (double) fly; Vec3 v = g.ballFrom.lerp(end, u).add(0, Math.sin(u * Math.PI) * 0.75, 0); g.ball.e.snapTo(v.x, v.y, v.z, k * 20 % 360, 0); }
				if (d == fly - 5 && to != null) show(g, to, "wind", 1, 4);
				if (d == fly) { note(g, "block.wool.hit", 0.5, 1.5); note(g, "block.note_block.bit", 0.35, TUNE[g.turn % 8]); if (to != null) { show(g, to, "strike", 1, 3); Bud b = to; Duo.later(10, () -> { if (!b.parts.isEmpty()) show(g, b, "idle_a", 1, 5); }); } else Life.gesture(f, g.turn % 2 == 0 ? "hop" : "nod", 14, -1); g.ballFrom = end; g.turn++; g.thrown = k + (to == null ? 7 : 3); Vec3 s = to == null ? g.who.get(0).at : to.at; look(g, s); for (Bud b : g.who) if (b != to) move(b, b.at, Care.toward(b.at, end)); }
			}
		}
		return true;
	}
	private static float turn(float a, float to, float most) { float d = net.minecraft.util.Mth.wrapDegrees(to - a); return a + Math.max(-most, Math.min(most, d)); }
}
