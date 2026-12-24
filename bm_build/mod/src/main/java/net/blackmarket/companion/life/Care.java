package net.blackmarket.companion.life;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * GETTING READY, AND WINDING DOWN. The owner: "Add self-care routines for female followers (applying blush, lotioning their hands or feet (only if bare), brushing their hair). These can happen in the morning or at night (except for applying blush, which is only in the
 * morning)." At home, by their own clock (Town.abed: a late riser's morning is late): each of them once in a morning and once in an evening, and not all of them every day. The poses are SitPose's (sits/hair, blush, lotion), and what's in their hands follows them, as the nail
 * brush does. Hands for everybody; feet only for Ava, Queen Pearl, the Keeper, Emma and Celi, and only if they're bare already (Barefoot). Words: zoomies.txt (sc.*).
 */
final class Care {
	private Care() {}

	static final Set<String> HER = Set.of("emma", "celi", "ava", "pearlq", "ashur", "keeper", "lightbringer");
	private static final Set<String> GROWN = Set.of("ava", "pearlq", "keeper", "emma", "celi");   // [feet]
	static final Map<String, Integer> LONG = Map.of("hair", 330, "blush", 250, "lotion", 200, "cream", 260, "teeth", 262, "clean", 330, "loo", 330, "lift", 326, "cook", 300);
	/** who lifts weights, and what (the owner: "they could shoulder press iron ingots, for example") */
	static final Map<String, String> WEIGHTS = Map.ofEntries(Map.entry("leo", "iron_ingot"), Map.entry("celi", "iron_ingot"), Map.entry("dennis", "iron_ingot"), Map.entry("demo", "copper_ingot"), Map.entry("pearlq", "gold_ingot"), Map.entry("ashur", "netherite_ingot"), Map.entry("chef", "iron_ingot"), Map.entry("vexis", "netherite_ingot"), Map.entry("emma", "copper_ingot"), Map.entry("neighbor", "gold_ingot"), Map.entry("sovereign", "iron_block"), Map.entry("tul", "iron_ingot"), Map.entry("pearl", "gold_ingot"));
	/** what each of them makes: raw, and done. (Out of nowhere: nothing of yours) */
	private static final Map<String, String> DISH = Map.ofEntries(Map.entry("emma", "potato baked_potato"), Map.entry("celi", "cod cooked_cod"), Map.entry("leo", "beef cooked_beef"), Map.entry("cecil", "potato poisonous_potato"), Map.entry("demo", "potato baked_potato"), Map.entry("dennis", "porkchop cooked_porkchop"), Map.entry("ashur", "chicken charcoal"), Map.entry("pearlq", "salmon cooked_salmon"), Map.entry("tul", "salmon cooked_salmon"), Map.entry("chef", "beef cooked_beef"), Map.entry("ava", "chicken cooked_chicken"), Map.entry("pearl", "beef cooked_beef"), Map.entry("bloo", "mutton cooked_mutton"), Map.entry("fishy", "kelp dried_kelp"));
	/** who sees to that of a morning (the others: before bed). The owner: "Some followers prefer to clean themselves in the morning, and some do it at night before bed" */
	private static final Set<String> EARLY = Set.of("celi", "leo", "chef", "pistachio", "omega", "neighbor", "vexis", "capshun", "keeper", "lightbringer", "pearl", "pearlq", "fishy", "henry", "nia", "gdoodle", "bloo");

	private static final class On { net.minecraft.core.BlockPos by; String what; int at, ticks; SitPose.Rig r; float yaw; Vec3 spot; Props.Prop right, left; String name = ""; double top; }
	private static final Map<Life.S, On> ON = new HashMap<>();
	static void stopping() { ON.clear(); }

	/** "am", "pm", or neither (null): by when it gets up and goes to bed itself */
	static String when(ServerLevel lv, Rooms.Live l) {
		if (Town.abed(lv, l)) return null;
		long t = lv.getServer().overworld().getDefaultClockTime() % 24000L;
		return t > 21500 || t < 4200 ? "am" : t > 11600 && t < 17000 ? "pm" : null;
	}
	/** (RoomLife.choose) which it'll do now, or null */
	static String choose(ServerLevel lv, Rooms.Live l, Life.S st) {
		String w = when(lv, l);
		if (w == null || st.lying != 0 || !Life.chance(0.45)) return null;
		java.util.List<String> k = new java.util.ArrayList<>();
		if (may(l, st, "teeth") && !done(lv, l, "teeth", w) && Life.chance(0.6)) return "teeth";                     // (twice a day)
		if (may(l, st, "loo") && !done(lv, l, "loo", w) && Life.chance(0.6)) return "loo";                           // (and so's that)
		if (EARLY.contains(l.r.key) == w.equals("am") && !done(lv, l, "clean", w) && may(l, st, "clean")) k.add("clean");
		if (HER.contains(l.r.key) && can(st)) { k.add("hair"); k.add("lotion"); if (w.equals("am")) k.add("blush"); }
		if (can(st) && feet(l, st)) k.add("cream");   // [feet]
		k.removeIf(x -> done(lv, l, x, w));
		return k.isEmpty() ? null : k.get(Rooms.rnd(k.size()));
	}
	private static boolean feet(Rooms.Live l, Life.S st) { return GROWN.contains(l.r.key) && Barefoot.off(st.f); }   // [feet]
	/** (a command) is that one of hers, as she is? */
	static boolean may(Rooms.Live l, Life.S st, String what) {
		if (what.equals("cream")) return feet(l, st) && can(st);   // [feet]
		if (what.equals("teeth")) return st.lying == 0 && Dangers.has(l.r.key, "sc.teeth");
		if (what.equals("lift")) return WEIGHTS.containsKey(l.r.key) && Dangers.has(l.r.key, "sc.lift") && can(st);
		if (what.equals("cook")) return can(st) && Dangers.has(l.r.key, "sc.cook") && l.host.level() instanceof ServerLevel lv && Town.stove(lv, l) != null;
		if (what.equals("loo")) return st.lying == 0 && Dangers.has(l.r.key, "sc.clean") && l.host.level() instanceof ServerLevel lv && Town.loo(lv, l) != null;
		if (what.equals("clean")) return st.lying == 0 && Dangers.has(l.r.key, "sc.clean") && l.host.level() instanceof ServerLevel lv && Town.sink(lv, l) != null;
		return HER.contains(l.r.key) && can(st) && !what.equals("cream");
	}
	/** (the world's day turns over in the middle of a morning: one that's begun before it does belongs to the day that's coming) */
	private static long day(ServerLevel lv) { long t = lv.getServer().overworld().getDefaultClockTime(); return (t + 4000) / 24000L; }
	private static boolean done(ServerLevel lv, Rooms.Live l, String what, String w) { return Town.of(UUID.fromString(l.r.owner)).did.getOrDefault("care:" + l.r.key + " " + what + " " + w, -1L) == day(lv); }
	static void did(ServerLevel lv, Rooms.Live l, String what) { String w = when(lv, l); if (w != null) { Town.of(UUID.fromString(l.r.owner)).did.put("care:" + l.r.key + " " + what + " " + w, day(lv)); Town.touch(); } }

	static boolean can(Life.S st) { return st.lying == 0 && !Life.hovering(st.f) && rig(st) != null; }
	private static SitPose.Rig rig(Life.S st) {
		var d = Seat.part(st.f, "legr");
		SitPose.Rig r = SitPose.rig(st.r.key, d == null ? "" : Seat.plain(d));
		if (r != null) return r;
		// (measured, as the client measures it: Anim.measured)
		Vector3f hip = at(st, "legr"), sh = at(st, "armr"), mid = at(st, "body"), el = at(st, "forer");
		if (!st.r.kind.equals("biped") || hip == null || sh == null || mid == null || hip.y < 0.2f || sh.y <= hip.y) return null;
		float waist = Math.min(mid.y, hip.y + 0.15f), palm = hip.y * 0.95f, sx = Math.abs(sh.x);
		return new SitPose.Rig(1, Math.max(0.05f, Math.abs(hip.x)), hip.y, waist, sx, sh.y, sx, el == null ? (sh.y + palm) / 2 : el.y, sx, palm, el != null, 0, 0, 0, 0, 0, false);
	}
	private static Vector3f at(Life.S st, String role) {
		var d = role.isEmpty() ? null : Seat.part(st.f, role);
		if (d == null) return null;
		var t = net.blackmarket.companion.mixin.DisplayAccess.bm$transformation(d.getEntityData()).translation();
		Vec3 v = d.position().subtract(st.f.position()).add(Seat.turned(new Vector3f(t), d.getYRot()));
		double a = Math.toRadians(-d.getYRot()), s = Math.sin(a), c = Math.cos(a);
		return new Vector3f((float) (c * v.x - s * v.z), (float) v.y, (float) (s * v.x + c * v.z));
	}

	/** it's where it means to do it: ticks it'll take (0: it can't) */
	static int begin(Life.S st, String what, net.minecraft.core.BlockPos by) {
		boolean loo = what.equals("loo"), wet = loo || what.equals("clean");                             // (the toilet: a wash's suds and shine, stood at it, and no washing its face in there)
		SitPose.Rig r = loo || Life.hovering(st.f) ? null : rig(st);                                            // (null: no arms to do it with. Teeth and a wash, all the same, in its own way)
		if (r == null && !wet && !what.equals("teeth") || !(st.f.level() instanceof ServerLevel lv)) return 0;
		int n = LONG.get(what);
		On o = new On(); o.what = what; o.at = Life.now; o.spot = st.f.position(); o.ticks = n; o.r = r;
		var body = Seat.part(st.f, "body"); o.yaw = body != null ? body.getYRot() : st.f.getYRot();
		if (by != null) { Vec3 d = Vec3.atCenterOf(by).subtract(st.f.position()); o.yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z)); st.f.setYRot(o.yaw); st.f.setYBodyRot(o.yaw); st.f.setYHeadRot(o.yaw); o.by = by;
			// (right up to it, square on: from where the walk ends its hands don't reach)
			boolean x = Math.abs(d.x) > Math.abs(d.z); Vec3 c = Vec3.atBottomCenterOf(by), at = new Vec3(x ? c.x - Math.signum(d.x) * 0.88 : c.x, st.f.getY(), x ? c.z : c.z - Math.signum(d.z) * 0.88);
			if (at.distanceToSqr(st.f.position()) < 3.2 && lv.noCollision(st.f, st.f.getBoundingBox().move(at.subtract(st.f.position())).deflate(0.06))) { o.spot = at; o.yaw = x ? d.x > 0 ? -90 : 90 : d.z > 0 ? 0 : 180; }
		}
		st.f.addTag("bm.lfz"); st.moveTo = null; st.f.getNavigation().stop();
		if (r == null) { ON.put(st, o); st.satYaw = o.yaw; return n; }
		boolean fire = what.equals("cook") && by != null && lv.getBlockState(by).getBlock() instanceof net.minecraft.world.level.block.CampfireBlock;
		o.top = fire ? 0.5 : 1.02;
		String name = SitPose.name(fire ? "grill" : what, r);
		if (what.equals("cream")) name = ShoePose.name("cream", r);   // [feet]
		o.name = name; Life.gesture(st.f, name, n, -1); st.satYaw = o.yaw;
		String[] w = switch (what) { case "hair" -> new String[] { "minecraft:brush", "" }; case "blush" -> new String[] { "minecraft:pink_wool", "minecraft:pink_dye" }; case "teeth" -> new String[] { "minecraft:brush", "minecraft:glass_bottle" }; case "clean" -> new String[] { "", "" };
			case "lift" -> { String x = "minecraft:" + WEIGHTS.getOrDefault(st.r.key, "iron_ingot"); yield new String[] { x, x }; } case "cook" -> new String[] { "minecraft:wooden_shovel", "minecraft:" + DISH.getOrDefault(st.r.key, "chicken cooked_chicken").split(" ")[0] }; default -> new String[] { "", "minecraft:honey_bottle" }; };
		o.right = w[0].isEmpty() ? null : Seat.prop(lv, st.f.position().add(0, 0.6, 0), o.yaw, new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(w[0]))));
		o.left = w[1].isEmpty() ? null : Seat.prop(lv, st.f.position().add(0, 0.6, 0), o.yaw, new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(w[1]))));
		ON.put(st, o);
		if (what.equals("lotion") || what.equals("cream")) Life.at(st.f, "playsound minecraft:item.bottle.empty neutral @a[distance=..10] ~ ~ ~ 0.35 1.5");
		return n;
	}
	/** (Life, every tick) what's in its hands goes with them */
	static void run() {
		if (ON.isEmpty()) return;
		for (var e : List.copyOf(ON.entrySet())) {
			Life.S st = e.getKey(); On o = e.getValue(); int t = Life.now - o.at;
			if (!st.f.isAlive() || st.f.isRemoved() || t >= o.ticks || st.lying != 0 || !st.act.equals("room") || st.moveTo != null || o.r != null && !(st.sat.equals(o.name) || st.sat.startsWith("shoes/" + o.what))) { end(st); continue; }
			if (o.what.equals("teeth") || o.what.equals("clean") || o.what.equals("loo")) fizz(st, o, t);
			SitPose.Pose p = o.r == null ? null : SitPose.read(st.sat, st.r.key, t, st.f.level().getGameTime() % 100000L, o.r);
			if (p == null && o.r != null) { end(st); continue; }
			Vec3 step = o.spot.subtract(st.f.position()).multiply(1, 0, 1); double far = step.length();
			if (far < 2) { if (o.by != null && far > 0.09) step = step.scale(0.09 / far); st.f.setPos(st.f.getX() + step.x, st.f.getY(), st.f.getZ() + step.z); }      // (or it's drawn off after its stand, brush and all)
			st.f.setDeltaMovement(0, Math.min(0, st.f.getDeltaMovement().y), 0); st.f.getNavigation().stop(); st.f.setYRot(o.yaw); st.f.setYBodyRot(o.yaw); st.f.setYHeadRot(o.yaw);
			if (p != null) switch (o.what) {
				case "clean" -> { }
				case "lift" -> {
					float z = st.r.key.equals("sovereign") ? 0.22f : 0.30f;
					for (int i = 0; i < 2; i++) put(st, o, i == 0 ? o.right : o.left, new Vector3f(p.hand[i]).add((i == 0 ? -1 : 1) * 0.03f, 0.02f, z * 0.3f + 0.10f), null, z, false);      // (in front of the fist, not through it)
					if (t == 150) Life.face(st.f, st.r, "serious", 40);
					if (t == 172 || t == 316) { Life.at(st.f, String.format(java.util.Locale.ROOT, "particle minecraft:splash ~ ~%.2f ~ 0.2 0.1 0.2 0 5", o.r.shY() * o.r.k() + 0.2)); Life.at(st.f, "playsound minecraft:block.chain.place neutral @a[distance=..8] ~ ~ ~ 0.25 0.8"); }
					if (t == 306) Life.face(st.f, st.r, "happy", 100);
				}
				case "cook" -> {
					if (o.by == null) { end(st); continue; }
					put(st, o, o.right, p.hand[0], new Vector3f(0.25f, -0.95f, 0.25f).normalize(), 0.34f, true);
					String[] d = DISH.getOrDefault(st.r.key, "chicken cooked_chicken").split(" ");
					Vec3 c = Vec3.atBottomCenterOf(o.by); double y = o.top + (t > 158 && t < 186 ? 0.75 * Math.sin(Math.PI * (t - 158) / 28.0) : 0);
					if (o.left != null && o.left.e != null) {
						if (t == 172) { o.left.discard(); o.left = Seat.prop((ServerLevel) st.f.level(), new Vec3(c.x, c.y + y, c.z), o.yaw, new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse("minecraft:" + d[1])))); }
						o.left.e.snapTo(c.x, c.y + y + 0.03, c.z, o.yaw, 0);
						Seat.turn(o.left.e, new Quaternionf().rotateX((float) Math.PI / 2 + (t > 158 && t < 186 ? (float) (2 * Math.PI) * (t - 158) / 28f : 0)), 0.42f, 1);
					}
					if (t % 9 == 0) Life.at(st.f, String.format(java.util.Locale.ROOT, "particle minecraft:%s %.2f %.2f %.2f 0.12 0.04 0.12 0.005 1", t % 27 == 0 ? "lava" : "smoke", c.x, c.y + o.top + 0.1, c.z));
					if (t % 40 == 5) Life.at(st.f, "playsound minecraft:block.campfire.crackle neutral @a[distance=..10] ~ ~ ~ 0.8 1.1");
					if (t == 160 || t == 186) Life.at(st.f, "playsound minecraft:entity.generic.extinguish_fire neutral @a[distance=..8] ~ ~ ~ 0.10 1.9");
					if (t == 240) Life.face(st.f, st.r, "happy", 120);
				}
				case "teeth" -> { { Vector3f m = new Vector3f(0, o.r.shY() * o.r.k() + 0.16f, 0.27f).sub(p.hand[0]); boolean at = t < 178 && m.length() > 0.02f; put(st, o, o.right, new Vector3f(p.hand[0]), at ? m.normalize() : new Vector3f(0.2f, 0.95f, 0.2f).normalize(), 0.2f, true); } put(st, o, o.left, new Vector3f(p.hand[1]).add(0, 0.05f, 0.04f), null, 0.17f, false); }
				case "hair" -> { int i = p.hold; Vector3f h = p.hand[i]; put(st, o, o.right, h, new Vector3f(i == 0 ? 0.5f : -0.5f, 0.75f, 0.1f).normalize(), 0.26f, true); if (t % 46 == 14) Life.at(st.f, "playsound minecraft:item.brush.brushing.generic neutral @a[distance=..8] ~ ~ ~ 0.14 1.5"); }
				case "blush" -> { put(st, o, o.right, p.hand[0], null, 0.075f, false); put(st, o, o.left, new Vector3f(p.hand[1]).add(0, 0.05f, 0.04f), null, 0.16f, false); if (t == 40 || t == 120) Life.face(st.f, st.r, "blush", 120); }
				default -> { if (t == 34 && o.left != null) { o.left.discard(); o.left = null; } put(st, o, o.left, new Vector3f(p.hand[1]).add(0, 0.07f, 0.05f), null, 0.2f, false); }
			}
		}
	}
	/** suds, and a shine at the end of it: everybody keeps their clothes on */
	private static void fizz(Life.S st, On o, int t) {
		var f = st.f; double h = Math.max(0.5, o.r == null ? f.getBbHeight() : o.r.shY() * o.r.k() + 0.15), a = Math.toRadians(o.yaw), fx = -Math.sin(a), fz = Math.cos(a);
		if (o.what.equals("teeth")) {
			if (t > 10 && t < 176 && t % 7 == 0) Life.at(f, spray("bubble_pop", fx * 0.36, h, fz * 0.36, 0.05, 0.04, 2));
			if (t > 10 && t < 176 && t % 11 == 0) Life.at(f, "playsound minecraft:item.brush.brushing.generic neutral @a[distance=..8] ~ ~ ~ 0.10 1.9");
			if (o.r == null && t % 50 == 20) Life.gesture(f, "shake", 24, -1);
			if (t == 206) Life.at(f, "playsound minecraft:item.bottle.empty neutral @a[distance=..8] ~ ~ ~ 0.25 1.7");
			if (t == 230) { Life.face(f, st.r, "happy", 80); Life.at(f, spray("wax_off", fx * 0.38, h + 0.04, fz * 0.38, 0.08, 0.06, 5)); Life.at(f, "playsound minecraft:block.amethyst_block.chime neutral @a[distance=..8] ~ ~ ~ 0.35 1.9"); }
			return;
		}
		if (o.by != null && (t == 20 || t == 128 || t == 238)) {
			Vec3 c = Vec3.atCenterOf(o.by).add(0, 0.45, 0).subtract(f.position());
			Life.at(f, spray("splash", c.x, c.y, c.z, 0.2, 0.04, 14)); Life.at(f, "playsound minecraft:entity.generic.splash neutral @a[distance=..10] ~ ~ ~ 0.16 1.6");
		}
		if (t > 40 && t < 310 && t % 5 == 0) Life.at(f, spray("bubble_pop", 0, h * 0.75, 0, 0.32, h * 0.32, 4));
		if (t > 40 && t < 310 && t % 24 == 0) Life.at(f, "playsound minecraft:block.bubble_column.bubble_pop neutral @a[distance=..8] ~ ~ ~ 0.5 1.4");
		if (o.r == null && t % 60 == 30) Life.gesture(f, t % 120 == 30 ? "shake" : "tilt", 30, -1);
		if (t == 312) { Life.face(f, st.r, "happy", 100); Life.at(f, spray("wax_off", 0, h * 0.7, 0, 0.35, h * 0.35, 16)); Life.at(f, spray("end_rod", 0, h * 0.8, 0, 0.3, h * 0.3, 4)); Life.at(f, "playsound minecraft:block.amethyst_block.chime neutral @a[distance=..10] ~ ~ ~ 0.5 1.6"); }
	}
	private static String spray(String what, double x, double y, double z, double wide, double tall, int n) { return String.format(java.util.Locale.ROOT, "particle minecraft:%s ~%.2f ~%.2f ~%.2f %.2f %.2f %.2f 0.01 %d", what, x, y, z, wide, tall, wide, n); }
	private static void put(Life.S st, On o, Props.Prop x, Vector3f at, Vector3f way, float size, boolean brush) {
		if (x == null || x.e == null) return;
		Vector3f v = new Vector3f(at); if (way != null) v.add(new Vector3f(way).mul(0.3f * size));
		x.e.snapTo(st.f.position().add(Seat.turned(v, o.yaw)), o.yaw, 0);
		Seat.turn(x.e, brush ? new Quaternionf().rotationTo(new Vector3f(0.74f, 0.67f, 0), way) : new Quaternionf(), size, 1);
	}
	static void end(Life.S st) {
		On o = ON.remove(st);
		if (o == null) return;
		if (o.right != null) o.right.discard();
		if (o.left != null) o.left.discard();
		if (st.f.isRemoved()) return;
		if (st.lying == 0) st.f.removeTag("bm.lfz");
		Life.gesture(st.f, "stop", 0, -1);
		if (o.what.equals("blush")) Life.face(st.f, st.r, "blush", 200);
	}
}
