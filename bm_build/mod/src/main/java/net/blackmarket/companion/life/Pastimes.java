package net.blackmarket.companion.life;

import com.mojang.math.Transformation;
import net.blackmarket.companion.life.Outside.One;
import net.blackmarket.companion.life.Outside.Play;
import net.blackmarket.companion.mixin.DisplayAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 5.3: MORE TO DO OUTSIDE. The owner, of a list of ideas: "Please add all of those outdoor activities. Also add dodgeball for 3 or more followers." Outside takes them out, finds the ground and brings them home; what they do there is here, a method each.
 *   KINDS says of each: how many, when (m the morning, d the day, a either, e the evening, r rain, t thunder, s in the snow), where (Outside's place asks fits), and who starts it, if it's somebody's own.
 *   Everything in anybody's hands, or on the ground, is a picture (Play.props), gone when they go in. Nothing of yours is touched but a crop, which Democratus may bring on a little.
 * Lines: pastimes.txt, og.<kind>; whoever has none for it says one of outside.txt's. A new one: a line in KINDS, a case in run, a model if it needs one (outside_art.py), a few lines, and it's a /bmcompanion town command by itself.
 */
final class Pastimes {
	private Pastimes() {}
	/** wide: how far from the middle they stand */
	record Kind(String id, int min, int most, double wide, String when, String where, Set<String> lead, boolean arms) {}
	private static Kind k(String id, int min, int most, double wide, String when, String where, String lead, boolean arms) { return new Kind(id, min, most, wide, when, where, lead.isEmpty() ? Set.of() : Set.of(lead.split(" ")), arms); }
	static final List<Kind> KINDS = List.of(
		k("yoga", 1, 5, 1.8, "m", "", "ava pearlq", true), k("laps", 1, 4, 2.5, "m", "", "leo celi", true), k("garden", 1, 3, 2, "a", "crop", "demo pistachio", false),
		k("picnic", 2, 5, 1.7, "d", "", "", false), k("kite", 1, 2, 2.6, "d", "", "", true), k("hide", 3, 6, 1.6, "d", "", "", false), k("dodge", 3, 7, 3.2, "a", "", "", false),
		k("fireflies", 1, 4, 2.4, "e", "", "", false), k("marsh", 2, 5, 1.8, "e", "", "", false), k("constellations", 1, 4, 1.6, "e", "", "omega", false), k("tales", 2, 6, 2.0, "ae", "sand", "pearlq tul", false),
		k("boats", 2, 4, 1.4, "r", "", "", false), k("storm", 1, 1, 0, "t", "hill", "kw", false),
		k("snowfight", 2, 6, 3.4, "s", "", "", false), k("snowman", 2, 3, 1.7, "s", "", "", false), k("skate", 1, 4, 1.8, "a", "ice", "", false),
		k("castle", 1, 3, 1.5, "d", "sand", "", false), k("shells", 1, 3, 2, "a", "sand", "", false),
		k("petals", 1, 4, 2, "a", "cherry", "", false), k("leaves", 2, 4, 2.6, "a", "leaf", "", false), k("duel", 2, 2, 0.5, "d", "bad", "", true),
		k("dig", 1, 1, 0, "a", "", "bender bones henry", false), k("forage", 1, 1, 0, "a", "wood", "chef", false), k("skip", 1, 3, 1.5, "a", "water", "ashur leo omega", true), k("busk", 1, 5, 2.4, "d", "", "neighbor", false), k("easel", 1, 3, 2.0, "a", "", "ava emma pearlq celi keeper cecil pistachio", true));
	static Kind of(String id) { for (Kind x : KINDS) if (x.id.equals(id)) return x; return null; }

	// ================================================================ when, and where
	static boolean now(Kind x, long t, boolean rain, boolean thunder, boolean snowy) {
		if (thunder) return x.when.equals("t"); if (rain) return x.when.equals("r"); if (x.when.equals("s")) return snowy && t < 11000;
		return t >= 12000 ? x.when.contains("e") && t < 15200 : t < 4600 ? x.when.contains("m") || x.when.contains("a") : x.when.contains("d") || x.when.contains("a");
	}
	static String biome(ServerLevel lv, BlockPos b) { return lv.getBiome(b).unwrapKey().map(q -> q.identifier().getPath()).orElse(""); }
	/** snow on the ground, or a place that has it */
	static boolean snowy(ServerLevel lv, BlockPos b) { return lv.getBiome(b).value().getPrecipitationAt(b, lv.getSeaLevel()) == net.minecraft.world.level.biome.Biome.Precipitation.SNOW; }
	static boolean fits(ServerLevel lv, BlockPos b, String where) {
		if (where.isEmpty() || where.equals("hill")) return true; String m = biome(lv, b);
		return switch (where) {
			case "sand" -> m.contains("beach") && lv.getBlockState(b.below()).is(net.minecraft.tags.BlockTags.SAND); case "cherry" -> m.contains("cherry"); case "bad" -> m.contains("badlands");
			case "leaf" -> m.contains("dappled") || m.contains("birch") || m.contains("dark_forest") || m.contains("old_growth") || m.contains("windswept_forest") || m.equals("forest"); case "wood" -> m.contains("forest") || m.contains("taiga") || m.contains("mushroom") || m.contains("swamp") || m.contains("grove");
			case "crop" -> { int n = 0; for (BlockPos q : BlockPos.betweenClosed(b.offset(-5, -1, -5), b.offset(5, 1, 5))) if (lv.getBlockState(q).getBlock() instanceof CropBlock) n++; yield n >= 6; }
			case "ice" -> { int n = 0; for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) if (lv.getBlockState(b.offset(x, -1, z)).is(net.minecraft.tags.BlockTags.ICE)) n++; yield n >= 30; }
			case "water" -> water(lv, b) != null; default -> true; };
	}
	/** which way there's open water, from here */
	static Vec3 water(ServerLevel lv, BlockPos b) {
		for (int i = 0; i < 8; i++) { double a = i * Math.PI / 4; int n = 0; for (int d = 2; d <= 8; d++) { BlockPos q = BlockPos.containing(b.getX() + 0.5 + Math.cos(a) * d, b.getY() - 1, b.getZ() + 0.5 + Math.sin(a) * d); if ((lv.getFluidState(q).is(FluidTags.WATER) || lv.getFluidState(q.below()).is(FluidTags.WATER)) && lv.getBlockState(q.above()).isAir()) n++; } if (n >= 5) return new Vec3(Math.cos(a), 0, Math.sin(a)); }
		return null;
	}

	// ================================================================ small things
	private static final java.util.Random R = new java.util.Random();
	private static Life.S st(One o) { return Life.STATES.get(o.l.host); }
	private static boolean idle(One o) { Life.S s = st(o); return s != null && s.moveTo == null; }
	private static void go(One o, Vec3 to, double near, double speed) { Life.S s = st(o); if (s == null || to == null) return; o.spot = to; Life.go(s, to, near, speed); }
	private static void act(One o, String g, int n) { Life.gesture(o.l.host, g, n, -1); }
	private static void face(One o, Vec3 to, int n) { Outside.face(o, to, n); }
	private static void sound(net.minecraft.world.entity.Entity e, String s, double v, double p) { Life.at(e, "playsound minecraft:" + s + " neutral @a[distance=..16] ~ ~ ~ " + v + " " + p); }
	private static void dust(net.minecraft.world.entity.Entity e, String s) { Life.at(e, "particle minecraft:" + s); }
	private static Props.Prop put(Play x, Vec3 at, String model, double size) { Props.Prop q = Outside.prop(x.lv, at, model, size); if (q != null) x.props.add(q); return q; }
	private static void gone(Play x, Props.Prop q) { if (q == null) return; x.props.remove(q); Props.ALL.remove(q); q.discard(); }
	private static void shape(Props.Prop q, Vector3f move, Quaternionf turn, float a, float b, float c, int ease) { if (q == null || q.e == null || q.e.isRemoved()) return; var d = (DisplayAccess) q.e; d.bm$setInterpolation(ease); d.bm$setInterpolationDelay(0); d.bm$setTransformation(new Transformation(move, turn, new Vector3f(a, b, c), new Quaternionf())); }
	private static Vec3 round(Play x, double r) { for (int i = 0; i < 8; i++) { double a = R.nextDouble() * 6.283, d = r * (0.4 + 0.6 * R.nextDouble()); Vec3 v = Outside.by(x, Math.cos(a) * d, Math.sin(a) * d); if (v != null) return v; } return x.mid; }
	private static List<One> here(Play x) { return x.who.stream().filter(o -> o.there && o.l.host != null && Life.STATES.containsKey(o.l.host)).toList(); }
	private static final Set<String> SIT = Set.of("picnic", "marsh", "constellations");

	/** each as it gets there */
	static void begin(Play x, One o, Life.S s) {
		o.at = Life.now + 20 + R.nextInt(40);
		if (SIT.contains(x.kind) || x.kind.equals("tales") && o != x.who.get(0)) { face(o, x.mid, 20); RoomLife.down(o.l); }
		switch (x.kind) {
			case "yoga" -> { Props.Prop q = put(x, o.spot.add(0, 0.02, 0), "bm:out_mat_" + Math.floorMod(o.l.r.key.hashCode(), 3), 1); if (q != null) q.e.setYRot(o.l.host.yBodyRot); }
			case "kite" -> { if (o.prop == null) { o.prop = put(x, o.spot.add(0, 2, 0), "bm:out_kite_" + Math.floorMod(o.l.r.key.hashCode(), 3), 1); o.more = put(x, o.spot.add(0, 1, 0), "bm:out_string", 1); } }
			case "boats" -> { if (o.prop == null) o.prop = put(x, x.mid, "bm:out_boat_" + x.who.indexOf(o) % 4, 0.6); }
			case "busk" -> { if (o == x.who.get(0)) { Care.holds(s, "jam", "minecraft:crossbow", Care.facing(s), x.until - Life.now); double a = Math.toRadians(Care.facing(s)); put(x, o.l.host.position().add(-Math.sin(a) * 0.9, 0, Math.cos(a) * 0.9), "bm:out_hat", 0.6); } }
			default -> {}
		}
	}

	/** (Outside.run, each tick, once somebody's there) */
	static void run(Play x) {
		List<One> in = here(x); if (in.isEmpty() || x.began < 0) return; int t = Life.now - x.began;
		switch (x.kind) {
			case "yoga" -> { if (t % 100 == 40) { String g = new String[] { "pray", "spread", "lookup", "lean", "pray", "cheer" }[t / 100 % 6]; for (One o : in) act(o, g, g.equals("cheer") ? 30 : 84); if (R.nextInt(3) == 0) sound(in.get(0).l.host, "block.amethyst_block.chime", 0.4, 0.8); } }
			case "laps" -> laps(x, in);
			case "garden" -> garden(x, in);
			case "picnic" -> picnic(x, in);
			case "kite" -> { for (One o : in) kite(x, o); }
			case "hide" -> hide(x, in);
			case "dodge" -> dodge(x, in);
			case "snowfight" -> snowfight(x, in);
			case "fireflies" -> fireflies(x, in);
			case "marsh" -> marsh(x, in);
			case "constellations" -> { if (t % 20 == 0) for (One o : in) if (Life.now >= o.at) { o.at = Life.now + 110 + R.nextInt(60); act(o, o == x.who.get(0) && R.nextBoolean() ? "point" : "lookup", 80); } if (t % 60 == 30) dust(in.get(0).l.host, "end_rod ~ ~4 ~ 3 0.6 3 0.005 2"); }
			case "tales" -> { One a = x.who.get(0); if (!a.there || t % 70 != 30) return; act(a, new String[] { "spread", "point", "lunge", "laugh", "cheer", "wave" }[R.nextInt(6)], 40); for (One o : in) if (o != a && R.nextInt(3) == 0) { int w = 16 + R.nextInt(20); Duo.later(w, () -> { if (!o.l.host.isRemoved()) act(o, R.nextBoolean() ? "laugh" : "nod", 30); }); } }
			case "boats" -> boats(x, in);
			case "storm" -> { One o = in.get(0); if (t % 90 == 20) act(o, t / 90 % 3 == 0 ? "spread" : "lookup", 70); if (t % 12 == 0) dust(o.l.host, "electric_spark ~ ~1.4 ~ 0.4 0.7 0.4 0.05 2"); }
			case "snowman" -> build(x, in, "bm:out_snowman_", 3, 260, "block.snow.place");
			case "castle" -> build(x, in, "bm:out_castle_", 3, 300, "block.sand.place");
			case "skate" -> skate(x, in);
			case "shells" -> pick(x, in, "bm:out_shell", 0.34, "block.sand.break", 5);
			case "petals" -> { if (t % 5 == 0) Life.at(in.get(t / 5 % in.size()).l.host, "particle minecraft:cherry_leaves ~ ~2.4 ~ 1.6 0.4 1.6 0 3"); for (One o : in) if (idle(o) && Life.now >= o.at) { o.at = Life.now + 70 + R.nextInt(50); int m = R.nextInt(4); if (m == 0) act(o, "spin", 20); else if (m == 1) act(o, "catch", 18); else go(o, round(x, 3.4), 0.4, 0.55); } }
			case "leaves" -> leaves(x, in);
			case "duel" -> duel(x, in);
			case "dig" -> dig(x, in.get(0));
			case "forage" -> forage(x, in.get(0));
			case "skip" -> { for (One o : in) skip(x, o); }
			case "busk" -> busk(x, in, t);
			case "easel" -> { for (One o : in) { Life.S s = st(o); if (s == null || !idle(o) || Life.now < o.at || Care.on(s)) continue; Vec3 d = o.spot.subtract(x.mid).multiply(1, 0, 1); d = d.lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : d.normalize(); Vec3 e = o.spot.add(d.scale(0.95)); o.at = Life.now + 660; if (Care.practice(s, "paint", new Practice.Plan(o.spot, e.add(0, 1, 0), null, BlockPos.containing(e)), 460)) Smudge.easel(x.lv, s, e, o.spot); } }
			default -> {}
		}
	}

	// ================================================================ one at a time
	private static void laps(Play x, List<One> in) {
		int i = 0; for (One o : in) { i++; if (!idle(o) || Life.now < o.at) continue;
			if (o.n > 0 && o.n % 16 == 0) { o.n++; o.at = Life.now + 120; act(o, R.nextBoolean() ? "cough" : "cheer", 30); sound(o.l.host, "entity.player.breath", 0.5, 1); continue; }
			double a = (o.n++) * Math.PI / 4 - i * 0.35; Vec3 to = Outside.by(x, Math.cos(a) * 4.6, Math.sin(a) * 4.6); if (to != null) go(o, to, 0.9, 1.0); }
	}
	private static void garden(Play x, List<One> in) {
		for (One o : in) {
			if (!idle(o) || Life.now < o.at) continue; var f = o.l.host;
			if (o.aim != null && f.position().distanceTo(o.aim) < 2.2) {
				Vec3 c = o.aim; o.aim = null; o.at = Life.now + 46; face(o, c, 40); act(o, "scribble", 34); BlockPos b = BlockPos.containing(c); BlockState s = x.lv.getBlockState(b);
				Duo.later(20, () -> { Life.at(f, String.format(java.util.Locale.ROOT, "particle minecraft:composter %.2f %.2f %.2f 0.3 0.2 0.3 0 6", c.x, c.y + 0.4, c.z)); sound(f, "item.hoe.till", 0.4, 1.3); if (R.nextInt(3) == 0 && x.lv.getBlockState(b) == s && s.getBlock() instanceof CropBlock k && !k.isMaxAge(s)) s.randomTick(x.lv, b, x.lv.getRandom()); }); continue;
			}
			List<BlockPos> l = new ArrayList<>(); for (BlockPos q : BlockPos.betweenClosed(BlockPos.containing(x.mid).offset(-6, -1, -6), BlockPos.containing(x.mid).offset(6, 1, 6))) if (x.lv.getBlockState(q).getBlock() instanceof CropBlock) l.add(q.immutable());
			if (l.isEmpty()) { o.at = Life.now + 100; continue; } o.aim = Vec3.atBottomCenterOf(l.get(R.nextInt(l.size()))); go(o, o.aim, 1.5, 0.55);
		}
	}
	private static final String[] FOOD = { "minecraft:sweet_berries", "minecraft:bread", "minecraft:cookie", "minecraft:pumpkin_pie", "minecraft:apple", "minecraft:honey_bottle" };
	private static void picnic(Play x, List<One> in) {
		if (x.stage == 0) { x.stage = 1; put(x, x.mid.add(0, 0.02, 0), "bm:out_blanket", 2.0); put(x, x.mid.add(0.1, 0.03, -0.1), "bm:out_basket", 0.7); for (int i = 0; i < 4; i++) { double a = i * 1.57 + 0.7; Props.Prop q = put(x, x.mid.add(Math.cos(a) * 0.62, 0.09, Math.sin(a) * 0.62), FOOD[R.nextInt(FOOD.length)], 0.34); shape(q, new Vector3f(), new Quaternionf().rotateY((float) a).rotateX((float) Math.PI / 2), 0.34f, 0.34f, 0.34f, 0); } }
		for (One o : in) if (Life.now >= o.at) { o.at = Life.now + 100 + R.nextInt(110); int m = R.nextInt(4); act(o, m == 0 ? "laugh" : m == 1 ? "nod" : "sip", 40); if (m > 1) { sound(o.l.host, "entity.generic.eat", 0.35, 1.1); dust(o.l.host, "item{item:\"minecraft:bread\"} ~ ~0.9 ~ 0.12 0.08 0.12 0.03 5"); } }
	}
	private static void kite(Play x, One o) {
		if (o.prop == null || o.more == null || o.prop.e == null || o.prop.e.isRemoved()) return; var f = o.l.host; int t = Life.now - x.began;
		if (idle(o) && Life.now >= o.at) { o.at = Life.now + 130 + R.nextInt(80); if (R.nextInt(3) > 0) go(o, round(x, 3.6), 0.5, 0.8); else act(o, "lookup", 60); }
		Vec3 h = Outside.hand(o).add(0, 0.12, 0); double w = 0.9 + Math.sin(t * 0.004) * 0.7, up = 5.6 + Math.sin(t * 0.05 + f.getId()) * 0.7; Vec3 k = h.add(Math.cos(w) * 3.4 + Math.sin(t * 0.07) * 0.5, up, Math.sin(w) * 3.4 + Math.cos(t * 0.09) * 0.4), at = o.prop.e.position();
		at = at.add(k.subtract(at).scale(0.12)); o.prop.e.setPos(at); o.prop.e.setYRot((float) Math.toDegrees(w) - 90 + (float) Math.sin(t * 0.08) * 14);
		if (t % 2 == 0) shape(o.prop, new Vector3f(), new Quaternionf().rotateX(-0.9f).rotateZ((float) Math.sin(t * 0.06) * 0.3f), 1.1f, 1.1f, 1.1f, 2);
		Vec3 d = at.subtract(h); float n = (float) d.length(); o.more.e.setPos(h); o.more.e.setYRot(0);
		shape(o.more, new Vector3f((float) d.x / 2, (float) d.y / 2, (float) d.z / 2), new Quaternionf().rotationTo(new Vector3f(0, 1, 0), new Vector3f((float) d.x / n, (float) d.y / n, (float) d.z / n)), 0.5f, n, 0.5f, 1);
		if (t % 120 == 60) sound(f, "item.elytra.flying", 0.05, 1.8);
	}
	/** one counts, the rest find somewhere. (Cecil's somewhere is right behind you) */
	private static void hide(Play x, List<One> in) {
		if (in.size() < 2) return; int t = Life.now - x.t0;
		if (x.stage == 0) {
			x.stage = 1; x.t0 = Life.now; List<One> can = in.stream().filter(o -> !o.l.r.key.equals("cecil")).toList(); x.has = can.isEmpty() ? in.get(0) : can.get(R.nextInt(can.size())); x.to = null;
			go(x.has, x.mid, 0.5, 0.7); for (One o : x.who) o.out = false;
			for (One o : in) if (o != x.has) { Vec3 best = null; for (int i = 0; i < 30 && best == null; i++) { Vec3 v = round(x, 7.5); BlockPos b = BlockPos.containing(v); for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL) if (x.lv.getBlockState(b.relative(d)).isCollisionShapeFullBlock(x.lv, b.relative(d)) && v.distanceTo(x.mid) > 3) best = v; } if (o.l.r.key.equals("cecil")) best = Outside.by(x, 0, 1.4); go(o, best == null ? round(x, 7.5) : best, 0.5, 0.95); act(o, "laugh", 14); }
			return;
		}
		if (x.has == null || !in.contains(x.has)) { x.stage = 0; return; }
		if (x.stage == 1) { if (t % 90 == 30) act(x.has, "pray", 84); if (t > 220) { x.stage = 2; act(x.has, "cheer", 24); sound(x.has.l.host, "block.note_block.pling", 0.5, 1); } else for (One o : in) if (o != x.has && idle(o) && t % 40 == 5) face(o, x.mid, 40); return; }
		if (x.stage == 2) {
			if (x.to != null && (x.to.out || !in.contains(x.to))) x.to = null;
			if (x.to == null) { for (One o : in) if (o != x.has && !o.out && (x.to == null || x.to.l.r.key.equals("cecil"))) x.to = o; if (x.to == null) { x.stage = 3; x.t0 = Life.now; for (One o : in) { act(o, "cheer", 26); go(o, round(x, 2.4), 0.6, 0.6); } return; } go(x.has, x.to.l.host.position(), 1.5, 0.7); x.at = Life.now; return; }
			if (x.has.l.host.distanceTo(x.to.l.host) < 2.4 || Life.now - x.at > 300) { One o = x.to; o.out = true; x.to = null; face(x.has, o.l.host.position(), 40); act(x.has, "point", 26); act(o, "flinch", 14); sound(o.l.host, "entity.experience_orb.pickup", 0.3, 1.2); Duo.later(16, () -> { if (!o.l.host.isRemoved()) act(o, "laugh", 30); }); }
			else if (idle(x.has) && Life.now % 20 == 0) go(x.has, x.to.l.host.position(), 1.5, 0.7);
			return;
		}
		if (t > 140) x.stage = 0;
	}
	// ---------------------------------------------------------------- things thrown
	static final class Shot { Props.Prop q; One from, to; int t0, fly; Vec3 a, b; boolean miss; double up; }
	private static Shot shoot(Play x, One a, One b, Props.Prop q, double pace, double miss) {
		Shot s = new Shot(); s.q = q; s.from = a; s.to = b; s.a = Outside.hand(a); s.miss = R.nextDouble() < miss; s.b = b.l.host.position().add(0, 0.9, 0); double d = s.a.distanceTo(s.b); s.up = 0.25 + d * 0.06; if (s.miss) s.b = s.b.add(s.b.subtract(s.a).normalize().scale(1.8)).add(0, -0.75, 0); s.fly = (int) Math.max(6, d * pace); s.t0 = Life.now + 6;
		face(a, b.l.host.position(), 40); act(a, Outside.arms(a.l) ? "throw" : "hop", 16); x.shots.add(s); return s;
	}
	/** each one a step on; whoever it's got to, or null */
	private static Shot land(Play x) {
		for (Shot s : x.shots) { int k = Life.now - s.t0; if (s.q == null || s.q.e == null || s.q.e.isRemoved()) { x.shots.remove(s); return s; } if (k < 0) { s.q.e.setPos(Outside.hand(s.from)); continue; } if (k == 0) sound(s.q.e, "entity.snowball.throw", 0.4, 0.8); double u = Math.min(1, k / (double) s.fly); s.q.e.setPos(s.a.add(s.b.subtract(s.a).scale(u)).add(0, 4 * s.up * u * (1 - u), 0)); if (k == Math.max(1, s.fly - 6) && s.miss) act(s.to, new String[] { "hop", "lean", "tumble", "spin" }[R.nextInt(4)], 16); if (k >= s.fly) { x.shots.remove(s); return s; } }
		return null;
	}
	/** the last one standing. Whoever's hit sits down at the side till it's over */
	private static void dodge(Play x, List<One> in) {
		List<One> up = in.stream().filter(o -> !o.out).toList();
		if (x.stage == 0) { if (in.size() < 3) return; x.stage = 1; x.has = in.get(R.nextInt(in.size())); x.at = Life.now + 40; if (x.ball == null) x.ball = Outside.prop(x.lv, Outside.hand(x.has), "bm:home_ball", 0.42); return; }
		if (x.stage == 2) { if (Life.now > x.at) { x.stage = 0; for (One o : in) { o.out = false; RoomLife.up(o.l); go(o, o.home, 0.5, 0.7); } } return; }
		if (x.ball == null || x.ball.e == null || x.ball.e.isRemoved()) { x.ball = null; x.stage = 0; x.shots.clear(); return; }
		if (up.size() <= 1) { x.stage = 2; x.at = Life.now + 170; x.shots.clear(); if (!up.isEmpty()) { One w = up.get(0); act(w, "cheer", 60); Life.particles(w.l.host, "minecraft:happy_villager", 10); sound(w.l.host, "entity.player.levelup", 0.4, 1.3); x.ball.e.setPos(w.l.host.position().add(0, 0.2, 0)); } for (One o : in) if (o.out) act(o, "nod", 30); return; }
		Shot s = land(x);
		if (s != null) {
			if (s.miss || !up.contains(s.to)) { sound(x.ball.e, "block.wool.hit", 0.6, 0.8); One n = null; for (One o : up) if (n == null || o.l.host.position().distanceToSqr(s.b) < n.l.host.position().distanceToSqr(s.b)) n = o; x.has = n; x.at = Life.now + 34; go(n, s.b.with(net.minecraft.core.Direction.Axis.Y, n.l.host.getY()), 0.8, 0.9); }
			else { One o = s.to; o.out = true; act(o, "flinch", 14); sound(o.l.host, "entity.player.attack.weak", 0.6, 1.2); dust(o.l.host, "poof ~ ~0.9 ~ 0.2 0.2 0.2 0.02 6"); act(s.from, "cheer", 20); Vec3 side = o.l.host.position().subtract(x.mid); side = side.lengthSqr() < 0.1 ? new Vec3(1, 0, 0) : side.normalize(); Vec3 v = Outside.by(x, side.x * 5.4, side.z * 5.4); go(o, v == null ? o.l.host.position() : v, 0.5, 0.6); Duo.later(70, () -> { if (o.out && !o.l.host.isRemoved() && x.stage == 1 && Outside.out(o.l)) { face(o, x.mid, 20); RoomLife.down(o.l); } }); x.has = up.stream().filter(q -> q != o).findAny().orElse(null); x.at = Life.now + 44; }
			return;
		}
		if (!x.shots.isEmpty()) return; if (x.has == null || !up.contains(x.has)) x.has = up.get(R.nextInt(up.size()));
		if (idle(x.has)) x.ball.e.setPos(Outside.hand(x.has)); if (Life.now % 50 == 0) for (One o : up) if (o != x.has && idle(o) && R.nextBoolean()) go(o, near(x, o, 1.4), 0.4, 0.9);
		if (Life.now < x.at || !idle(x.has)) return; List<One> at = up.stream().filter(o -> o != x.has).toList(); shoot(x, x.has, at.get(R.nextInt(at.size())), x.ball, 2.2, 0.5);
	}
	private static Vec3 near(Play x, One o, double r) { Vec3 v = Outside.by(x, o.home.x - x.mid.x + (R.nextDouble() - 0.5) * 2 * r, o.home.z - x.mid.z + (R.nextDouble() - 0.5) * 2 * r); return v == null ? o.home : v; }
	private static void snowfight(Play x, List<One> in) {
		for (Shot h = land(x); h != null; h = land(x)) { final Shot s = h; var e = s.q == null || s.q.e == null ? null : s.q.e; if (e != null && !e.isRemoved()) { dust(e, "item_snowball ~ ~ ~ 0.15 0.15 0.15 0.05 12"); sound(e, "block.snow.break", 0.7, 1.1); } gone(x, s.q); if (!s.miss && in.contains(s.to)) { act(s.to, "flinch", 14); if (R.nextInt(3) == 0) Duo.later(16, () -> { if (!s.to.l.host.isRemoved()) act(s.to, "laugh", 26); }); } }
		if (in.size() < 2) return;
		for (One o : in) if (Life.now >= o.at && idle(o)) {
			o.at = Life.now + 46 + R.nextInt(60); if (R.nextInt(4) == 0) { go(o, near(x, o, 2), 0.4, 0.95); continue; }
			One t = in.get(R.nextInt(in.size())); if (t == o) continue; if (R.nextInt(3) == 0) act(o, "scribble", 12); shoot(x, o, t, put(x, Outside.hand(o), "minecraft:snowball", 0.32), 2.4, 0.35);
		}
	}
	// ---------------------------------------------------------------- the evening
	private static void fireflies(Play x, List<One> in) {
		if (Life.now % 7 == 0) Life.at(in.get(0).l.host, String.format(java.util.Locale.ROOT, "particle minecraft:firefly %.2f %.2f %.2f 3.2 0.8 3.2 0 2", x.mid.x, x.mid.y + 1.1, x.mid.z));
		for (One o : in) {
			if (o.prop != null && o.prop.e != null) { o.prop.e.setPos(Outside.hand(o)); if (Life.now % 16 == 0) dust(o.prop.e, "firefly ~ ~ ~ 0.06 0.06 0.06 0 1"); }
			if (!idle(o) || Life.now < o.at) continue;
			if (o.aim == null) { o.aim = round(x, 3.8); go(o, o.aim, 0.5, 0.75); o.at = Life.now + 10; continue; }
			o.aim = null; o.at = Life.now + 60 + R.nextInt(60); act(o, "catch", 18); boolean got = R.nextInt(3) > 0; Duo.later(12, () -> { if (o.l.host.isRemoved() || !Outside.out(o.l)) return; if (got) { sound(o.l.host, "block.amethyst_block.chime", 0.6, 1.6); if (o.prop == null) { o.prop = put(x, Outside.hand(o), "bm:out_jar", 0.42); if (o.prop != null) ((DisplayAccess) o.prop.e).bm$setBrightness(new net.minecraft.util.Brightness(13, 13)); } act(o, "cheer", 22); } });
		}
	}
	private static void marsh(Play x, List<One> in) {
		if (x.stage == 0) { x.stage = 1; Props.Prop q = put(x, x.mid, "bm:out_fire", 1); if (q != null) ((DisplayAccess) q.e).bm$setBrightness(new net.minecraft.util.Brightness(15, 15)); }
		if (x.props.isEmpty()) return; var fire = x.props.get(0).e;
		if (Life.now % 9 == 0) dust(fire, "campfire_cosy_smoke ~ ~0.6 ~ 0.1 0.1 0.1 0.004 1"); if (Life.now % 4 == 0) dust(fire, "small_flame ~ ~0.35 ~ 0.14 0.1 0.14 0.006 1"); if (Life.now % 60 == 0) sound(fire, "block.campfire.crackle", 0.8, 1);
		for (One o : in) {
			if (o.prop == null) o.prop = put(x, Outside.hand(o), "bm:out_marsh", 0.9); if (o.prop == null || o.prop.e == null) continue; Vec3 h = Outside.hand(o), d = x.mid.add(0, 0.55, 0).subtract(h); float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z)); o.prop.e.setPos(h); if (Math.abs(net.minecraft.util.Mth.wrapDegrees(o.prop.e.getYRot() - yaw)) > 1) o.prop.e.setYRot(yaw);
			if (o.hot > 0 && Life.now % 3 == 0) { Vec3 tip = h.add(d.normalize().scale(0.75)); Life.at(o.l.host, String.format(java.util.Locale.ROOT, "particle minecraft:flame %.2f %.2f %.2f 0.03 0.03 0.03 0.005 1", tip.x, tip.y, tip.z)); if (--o.hot == 0) sound(o.l.host, "block.fire.extinguish", 0.4, 1.5); }
			if (Life.now < o.at) continue; o.at = Life.now + 150 + R.nextInt(120); if (R.nextInt(5) == 0 || o.l.r.key.equals("ashur")) { o.hot = 20; act(o, o.l.r.key.equals("ashur") ? "cheer" : "flinch", 20); } else { act(o, "sip", 40); sound(o.l.host, "entity.generic.eat", 0.3, 1.3); }
		}
	}
	// ---------------------------------------------------------------- rain, snow and sand
	private static void boats(Play x, List<One> in) {
		int t = Life.now - x.t0; if (x.stage == 0) { x.stage = 1; x.t0 = Life.now + 60; double a = R.nextDouble() * 6.283; x.from = new Vec3(Math.cos(a), 0, Math.sin(a)); for (One o : x.who) { o.run = 0; o.out = false; } return; }
		Vec3 d = x.from, side = new Vec3(-d.z, 0, d.x); int i = 0; boolean all = true;
		for (One o : x.who) {
			double off = (i++ - (x.who.size() - 1) / 2.0) * 0.55; if (o.prop == null || o.prop.e == null) continue; if (t > 0 && o.run < 7 && x.stage == 1) { o.run += 0.014 + 0.03 * R.nextDouble() * (0.6 + 0.4 * Math.sin(t * 0.03 + i * 2)); all = false; }
			Vec3 at = x.mid.add(d.scale(o.run - 3.5)).add(side.scale(off + Math.sin(t * 0.05 + i) * 0.1)); BlockPos g = Outside.ground(x.lv, (int) Math.floor(at.x), (int) Math.floor(at.z)); o.prop.e.setPos(at.x, g.getY() + 0.06 + Math.sin(Life.now * 0.2 + i) * 0.02, at.z); o.prop.e.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)) + (float) Math.sin(t * 0.1 + i) * 9); if (Life.now % 5 == 0) dust(o.prop.e, "splash ~ ~ ~ 0.14 0.02 0.14 0.02 3");
			if (x.stage == 1 && o.run >= 7) { x.stage = 2; x.t0 = Life.now; act(o, "cheer", 50); sound(o.l.host, "entity.player.levelup", 0.4, 1.5); for (One q : in) if (q != o) act(q, R.nextBoolean() ? "laugh" : "shake", 30); return; }
			if (x.stage == 1 && in.contains(o) && Life.now % 30 == i * 5 % 30) { Vec3 v = Outside.by(x, d.x * (o.run - 3.2) + side.x * (off < 0 ? -1.5 : 1.5), d.z * (o.run - 3.2) + side.z * (off < 0 ? -1.5 : 1.5)); if (v != null) go(o, v, 0.6, 0.6); }
		}
		if (x.stage == 2 && Life.now - x.t0 > 130) x.stage = 0;
	}
	/** a stage at a time, and everybody at it, from every side */
	private static void build(Play x, List<One> in, String model, int stages, int each, String snd) {
		int t = Life.now - x.began;
		for (One o : in) if (Life.now >= o.at && idle(o)) {
			if (x.stage > stages) { o.at = Life.now + 120 + R.nextInt(80); act(o, new String[] { "cheer", "laugh", "nod", "point" }[R.nextInt(4)], 34); continue; }
			o.at = Life.now + 60 + R.nextInt(40); if (R.nextInt(3) == 0) { double a = R.nextDouble() * 6.283; go(o, Outside.by(x, Math.cos(a) * 1.6, Math.sin(a) * 1.6), 0.4, 0.55); } else { face(o, x.mid, 50); act(o, "scribble", 40); sound(o.l.host, snd, 0.5, 1); }
		}
		int want = Math.min(stages, 1 + t / each); if (want > x.stage && x.stage < stages) { x.stage = want; if (x.ball != null) { Props.ALL.remove(x.ball); x.ball.discard(); } x.ball = Outside.prop(x.lv, x.mid.add(0, 0.01, 0), model + want, 1); if (x.ball != null) { sound(x.ball.e, snd, 1, 0.8); dust(x.ball.e, x.kind.equals("snowman") ? "item_snowball ~ ~0.6 ~ 0.4 0.3 0.4 0.02 14" : "falling_dust{block_state:\"minecraft:sand\"} ~ ~0.5 ~ 0.4 0.2 0.4 0 12"); } }
		if (t > stages * each && x.stage == stages) {
			x.stage++; for (One o : in) act(o, "cheer", 40);
			// (a snowman of one of them, with that very face on it)
			if (x.kind.equals("snowman") && in.size() > 1 && x.ball != null) { One of = in.get(R.nextInt(in.size())); Life.S s = st(of); x.to = of; if (s != null && Seat.part(of.l.host, headRole(s)) instanceof net.minecraft.world.entity.Display.ItemDisplay h) { Props.Prop q = put(x, x.mid.add(0, 1.17, 0), "minecraft:snowball", 0.8); if (q != null) { q.e.getSlot(0).set(h.getSlot(0).get().copy()); var tr = DisplayAccess.bm$transformation(h.getEntityData()).scale(); shape(q, new Vector3f(), new Quaternionf(), tr.x() * 0.9f, tr.y() * 0.9f, tr.z() * 0.9f, 0); q.e.setYRot(x.ball.e.getYRot()); } } }
		}
	}
	private static String headRole(Life.S s) { return !(s.r.j.get("bones") instanceof com.google.gson.JsonObject b) || !b.has("head") || b.get("head").isJsonNull() ? "head" : b.get("head").getAsString(); }
	private static void skate(Play x, List<One> in) {
		for (One o : in) {
			if (Life.now % 6 == 0 && st(o) != null && st(o).moveTo != null) dust(o.l.host, "snowflake ~ ~0.05 ~ 0.1 0 0.1 0.01 1"); if (!idle(o) || Life.now < o.at) continue;
			if (R.nextInt(o.l.r.key.equals("celi") ? 30 : 7) == 0) { o.at = Life.now + 60; act(o, "dead", 40); sound(o.l.host, "entity.player.small_fall", 0.7, 1); for (One q : in) if (q != o && R.nextBoolean()) act(q, "laugh", 24); continue; }
			o.n++; if (o.n % 6 == 0) { o.at = Life.now + 24; act(o, "spin", 20); sound(o.l.host, "block.glass.step", 0.5, 1.6); continue; }
			double a = o.n * 0.9 + in.indexOf(o) * 1.6; Vec3 v = Outside.by(x, Math.cos(a) * 3, Math.sin(a) * 3); if (v != null && x.lv.getBlockState(BlockPos.containing(v).below()).is(net.minecraft.tags.BlockTags.ICE)) { go(o, v, 0.8, 0.95); sound(o.l.host, "block.glass.step", 0.3, 1.8); }
		}
	}
	/** here and there, bending down for something, and a look at it */
	private static void pick(Play x, List<One> in, String model, double size, String snd, double r) {
		for (One o : in) {
			if (o.prop != null && o.prop.e != null) o.prop.e.setPos(Outside.hand(o).add(0, 0.1, 0)); if (!idle(o) || Life.now < o.at) continue;
			if (o.prop != null) { gone(x, o.prop); o.prop = null; o.n++; }
			if (o.aim == null) { o.aim = round(x, r); go(o, o.aim, 0.4, 0.55); o.at = Life.now + 10; continue; }
			o.aim = null; act(o, "scribble", 20); sound(o.l.host, snd, 0.5, 1.1); o.at = Life.now + 110; Duo.later(22, () -> { if (!o.l.host.isRemoved() && Outside.out(o.l) && o.prop == null) { o.prop = put(x, Outside.hand(o), model, size); act(o, R.nextBoolean() ? "nod" : "tilt", 40); } });
		}
	}
	private static void leaves(Play x, List<One> in) {
		if (x.stage == 0) { x.stage = 1; x.at = Life.now + 60; x.ball = Outside.prop(x.lv, x.mid.add(0, 0.01, 0), "bm:out_leaves", 1.6); } if (x.ball == null || x.ball.e == null) return;
		if (x.has != null) {
			var f = x.has.l.host; double d = Math.hypot(f.getX() - x.mid.x, f.getZ() - x.mid.z);
			if (x.stage == 1 && (idle(x.has) || Life.now - x.at > 80)) { x.stage = 2; x.at = Life.now; go(x.has, x.mid, 0.4, 1.1); return; }
			if (x.stage == 2 && (d < 1.1 || Life.now - x.at > 90)) { x.stage = 3; x.at = Life.now; act(x.has, new String[] { "tumble", "star", "dead" }[R.nextInt(3)], 34); Life.at(x.ball.e, "particle minecraft:block{block_state:\"minecraft:oak_leaves\"} ~ ~0.5 ~ 0.7 0.4 0.7 0.1 50"); dust(x.ball.e, "falling_dust{block_state:\"minecraft:orange_terracotta\"} ~ ~1 ~ 0.8 0.5 0.8 0 16"); sound(f, "block.grass.break", 1, 0.8); shape(x.ball, new Vector3f(), new Quaternionf(), 2.0f, 0.7f, 2.0f, 4); for (One o : in) if (o != x.has && R.nextBoolean()) act(o, "cheer", 20); return; }
			if (x.stage == 3 && Life.now - x.at > 60) { shape(x.ball, new Vector3f(), new Quaternionf(), 1.6f, 1.6f, 1.6f, 20); go(x.has, x.has.home, 0.5, 0.6); x.has = null; x.stage = 1; x.at = Life.now + 40; }
			return;
		}
		if (Life.now < x.at) return; x.has = in.get(x.n++ % in.size()); x.at = Life.now; Vec3 b = x.has.home.subtract(x.mid); b = b.lengthSqr() < 0.1 ? new Vec3(1, 0, 0) : b.normalize(); Vec3 v = Outside.by(x, b.x * 5, b.z * 5); go(x.has, v == null ? x.has.home : v, 0.6, 0.65);
	}
	/** back to back, three paces, and draw. (It's only fingers) */
	private static void duel(Play x, List<One> in) {
		if (in.size() < 2) return; One a = in.get(0), b = in.get(1); int t = Life.now - x.t0;
		switch (x.stage) {
			case 0 -> { x.stage = 1; x.t0 = Life.now; double w = R.nextDouble() * 6.283; x.from = new Vec3(Math.cos(w), 0, Math.sin(w)); go(a, x.mid.add(x.from.scale(0.5)), 0.4, 0.6); go(b, x.mid.add(x.from.scale(-0.5)), 0.4, 0.6); }
			case 1 -> { if (t > 70) { x.stage = 2; x.t0 = Life.now; for (int i = 0; i < 2; i++) { One o = i == 0 ? a : b; Vec3 v = Outside.by(x, x.from.x * (i == 0 ? 3.4 : -3.4), x.from.z * (i == 0 ? 3.4 : -3.4)); go(o, v == null ? o.home : v, 0.4, 0.45); } } }
			case 2 -> { if (t % 16 == 0 && t < 80) sound(a.l.host, "block.sand.step", 0.6, 0.8); if (t > 90) { x.stage = 3; x.t0 = Life.now; x.at = Life.now + 40 + R.nextInt(80); face(a, b.l.host.position(), 260); face(b, a.l.host.position(), 260); dust(a.l.host, "dust_plume ~ ~0.1 ~ 1.5 0 1.5 0.02 8"); } }
			case 3 -> { if (Life.now >= x.at) { x.stage = 4; x.t0 = Life.now; One w = R.nextBoolean() ? a : b, q = w == a ? b : a; x.has = w; act(w, "point", 34); sound(w.l.host, "entity.firework_rocket.blast", 0.6, 1.5); Duo.later(5, () -> { if (!q.l.host.isRemoved()) act(q, "point", 10); }); Duo.later(16, () -> { if (!q.l.host.isRemoved()) act(q, "dead", 70); }); } }
			case 4 -> { if (t == 40 && x.has != null) act(x.has, "cheer", 30); if (t > 100) { act(a, "laugh", 30); act(b, "laugh", 30); x.stage = 5; x.t0 = Life.now; } }
			default -> { if (t > 90) x.stage = 0; }
		}
	}
	// ---------------------------------------------------------------- their own
	private static final String[] TREASURE = { "minecraft:bone", "minecraft:stick", "minecraft:leather_boots", "minecraft:clay_ball", "minecraft:gold_nugget", "minecraft:flower_pot", "minecraft:rabbit_foot", "minecraft:spider_eye" };
	private static void dig(Play x, One o) {
		var f = o.l.host; if (o.prop != null && o.prop.e != null) { o.prop.e.setPos(f.position().add(0, 1.0 + 0.05 * Math.sin(Life.now * 0.12), 0)); o.prop.e.setYRot(Life.now * 4 % 360); }
		if (!idle(o) || Life.now < o.at && x.stage != 1) return;
		if (x.stage == 0) { gone(x, o.prop); o.prop = null; x.stage = 1; o.at = Life.now + 90; act(o, "playbow", 84); return; }
		if (x.stage == 1) { if (Life.now % 6 == 0) { String b = BuiltInRegistries.BLOCK.getKey(x.lv.getBlockState(f.getOnPos()).getBlock()).toString(); double a = Math.toRadians(f.yBodyRot); Life.at(f, String.format(java.util.Locale.ROOT, "particle minecraft:block{block_state:\"%s\"} ~%.2f ~0.1 ~%.2f 0.2 0.1 0.2 0.1 9", b, -Math.sin(a) * 0.5, Math.cos(a) * 0.5)); sound(f, "block.gravel.hit", 0.5, 1); } if (Life.now >= o.at) { x.stage = 2; o.at = Life.now + 110; o.prop = put(x, f.position().add(0, 1, 0), TREASURE[R.nextInt(TREASURE.length)], 0.42); act(o, "cheer", 40); Life.particles(f, "minecraft:wax_on", 10); sound(f, "entity.player.levelup", 0.4, 1.7); } return; }
		x.stage = 0; o.at = Life.now + 10; go(o, round(x, 4.5), 0.5, 0.7);
	}
	private static void forage(Play x, One o) {
		if (x.stage == 0) { x.stage = 1; for (int i = 0; i < 7; i++) { Vec3 v = round(x, 5.5); put(x, v, R.nextInt(3) == 0 ? "bm:out_mush_1" : "bm:out_mush_0", 0.7 + R.nextDouble() * 0.4); } }
		if (o.prop != null && o.prop.e != null && !o.prop.done) o.prop.e.setPos(Outside.hand(o).add(0, 0.05, 0)); if (!idle(o) || Life.now < o.at) return;
		if (o.prop != null) { gone(x, o.prop); o.prop = null; }
		if (x.props.isEmpty()) { o.at = Life.now + 200; act(o, "nod", 30); x.stage = 0; return; } Props.Prop q = x.props.get(0); Vec3 at = q.e.position();
		if (o.l.host.position().distanceTo(at) > 1.7) { if (++o.n % 12 == 0) gone(x, q); else go(o, at, 1.0, 0.55); return; }
		face(o, at, 30); act(o, "scribble", 24); sound(o.l.host, "block.fungus.break", 0.6, 1); o.at = Life.now + 100; Duo.later(20, () -> { if (!o.l.host.isRemoved() && q.e != null && !q.e.isRemoved()) { o.prop = q; act(o, R.nextInt(4) == 0 ? "shake" : "sniff", 40); } });
	}
	/** a flat one, across the water. Ashur's are on fire */
	private static void skip(Play x, One o) {
		if (o.dir == null) { o.dir = water(x.lv, BlockPos.containing(o.spot)); if (o.dir == null) o.dir = x.from == null ? x.from = water(x.lv, BlockPos.containing(x.mid)) : x.from; if (o.dir == null) return; }
		var f = o.l.host;
		if (o.prop != null && o.prop.e != null) {
			int k = Life.now - o.t0; if (k < 0) { o.prop.e.setPos(Outside.hand(o)); return; } double hop = 1.7 * Math.pow(0.86, o.n), dur = 9; double u = (k % dur) / dur; if (k > 0 && k % (int) dur == 0) { o.run += hop; o.n++; dust(o.prop.e, "splash ~ ~ ~ 0.1 0.02 0.1 0.05 9"); sound(o.prop.e, "entity.fishing_bobber.splash", 0.25, 1.6); if (o.n > o.hops) { dust(o.prop.e, "bubble_pop ~ ~ ~ 0.1 0 0.1 0.01 5"); gone(x, o.prop); o.prop = null; act(o, o.hops > 4 ? "cheer" : "shake", 26); return; } }
			double y = Life.server == null ? 0 : o.n == 0 ? Outside.hand(o).y + (o.aim.y - Outside.hand(o).y) * u : o.aim.y + Math.sin(Math.PI * u) * 0.45 * Math.pow(0.8, o.n); Vec3 a = f.position().add(o.dir.scale(0.8 + o.run + hop * u)); o.prop.e.setPos(a.x, y, a.z); o.prop.e.setYRot(k * 40 % 360); if (o.l.r.key.equals("ashur")) dust(o.prop.e, "flame ~ ~ ~ 0.03 0.03 0.03 0.005 2"); return;
		}
		if (!idle(o) || Life.now < o.at) return; o.at = Life.now + 120 + R.nextInt(60); BlockPos w = BlockPos.containing(f.position().add(o.dir.scale(4))); double top = f.getY() - 0.6; for (int d = 1; d >= -3; d--) if (x.lv.getFluidState(w.above(d)).is(FluidTags.WATER)) { top = w.getY() + d + 0.92; break; }
		o.aim = new Vec3(0, top, 0); o.run = 0; o.n = 0; o.hops = 2 + R.nextInt(5); o.t0 = Life.now + 7; o.prop = put(x, Outside.hand(o), "bm:out_stone", 0.3); face(o, f.position().add(o.dir.scale(5)), 60); act(o, "throw", 16);
	}
	private static final List<String> SONGS = new ArrayList<>();
	private static void busk(Play x, List<One> in, int t) {
		One a = x.who.get(0); if (!a.there) return; if (SONGS.isEmpty()) for (String s : Tunes.with(new String[0], "neighbor", "")) if (Tunes.has(s)) SONGS.add(s);
		if (!SONGS.isEmpty()) { if (x.song == null) { x.song = SONGS.get(R.nextInt(SONGS.size())); x.t0 = Life.now + 20; x.n = 0; } int[][] n = Tunes.notes(x.song); int ms = (Life.now - x.t0) * 50; while (n != null && x.n < n.length && n[x.n][1] <= ms) { int m = n[x.n++][0]; Life.at(a.l.host, String.format(java.util.Locale.ROOT, "playsound minecraft:block.note_block.guitar record @a[distance=..28] ~ ~ ~ 0.9 %.4f", Math.max(0.5, Math.min(2, Math.pow(2, (m - 66) / 12.0))))); if (x.n % 3 == 0) dust(a.l.host, "note ~ ~1.9 ~ 0.3 0.1 0.3 1 1"); } if (n == null || x.n >= n.length && ms > Tunes.ticks(x.song) * 50 + 3000) { x.song = null; for (One o : in) if (o != a) act(o, "cheer", 30); if (in.size() > 1) sound(a.l.host, "entity.experience_orb.pickup", 0.4, 0.7); } }
		for (One o : in) if (o != a && Life.now >= o.at && idle(o)) { o.at = Life.now + 130 + R.nextInt(60); act(o, new String[] { "dance", "dance_sway", "dance_twirl", "nod" }[R.nextInt(4)], 110); }
	}
}
