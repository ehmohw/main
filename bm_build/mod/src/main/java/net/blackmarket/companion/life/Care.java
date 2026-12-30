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

	static final Set<String> HER = Set.of("emma", "celi", "ava", "pearlq", "ashur", "keeper", "allie", "vivi");
	private static final Set<String> GROWN = Set.of("ava", "pearlq", "keeper", "emma", "celi");   // [feet]
	static final Map<String, Integer> LONG = Map.ofEntries(Map.entry("hair", 330), Map.entry("blush", 250), Map.entry("lotion", 200), Map.entry("cream", 260), Map.entry("teeth", 262), Map.entry("clean", 330), Map.entry("loo", 330), Map.entry("lift", 326), Map.entry("cook", 300), Map.entry("stretch", 186), Map.entry("yawn", 58));
	/** who lifts weights, and what (the owner: "they could shoulder press iron ingots, for example") */
	static final Map<String, String> WEIGHTS = Map.ofEntries(Map.entry("leo", "iron_ingot"), Map.entry("celi", "iron_ingot"), Map.entry("dennis", "iron_ingot"), Map.entry("demo", "copper_ingot"), Map.entry("pearlq", "gold_ingot"), Map.entry("ashur", "netherite_ingot"), Map.entry("chef", "iron_ingot"), Map.entry("vexis", "netherite_ingot"), Map.entry("emma", "copper_ingot"), Map.entry("neighbor", "gold_ingot"), Map.entry("sovereign", "iron_block"), Map.entry("tul", "iron_ingot"), Map.entry("pearl", "gold_ingot"), Map.entry("emerson", "iron_ingot"), Map.entry("axel", "copper_ingot"), Map.entry("aristo", "gold_ingot"), Map.entry("vivi", "gold_ingot"), Map.entry("allie", "gold_ingot"), Map.entry("zib", "redstone"), Map.entry("steve", "iron_ingot"));
	/** what each of them makes: raw, and done. (Out of nowhere: nothing of yours) */
	private static final Map<String, String> DISH = Map.ofEntries(Map.entry("emma", "potato baked_potato"), Map.entry("celi", "cod cooked_cod"), Map.entry("leo", "beef cooked_beef"), Map.entry("cecil", "potato poisonous_potato"), Map.entry("demo", "potato baked_potato"), Map.entry("dennis", "porkchop cooked_porkchop"), Map.entry("ashur", "chicken charcoal"), Map.entry("pearlq", "salmon cooked_salmon"), Map.entry("tul", "salmon cooked_salmon"), Map.entry("chef", "beef cooked_beef"), Map.entry("ava", "chicken cooked_chicken"), Map.entry("pearl", "beef cooked_beef"), Map.entry("bloo", "mutton cooked_mutton"), Map.entry("fishy", "kelp dried_kelp"), Map.entry("emerson", "cod cooked_cod"), Map.entry("axel", "potato baked_potato"), Map.entry("aristo", "mutton charcoal"), Map.entry("patch", "clay_ball brick"), Map.entry("vivi", "egg honey_bottle"), Map.entry("allie", "potato baked_potato"), Map.entry("zib", "potato baked_potato"), Map.entry("steve", "beef cooked_beef"));
	/** who sees to that of a morning (the others: before bed). The owner: "Some followers prefer to clean themselves in the morning, and some do it at night before bed" */
	private static final Set<String> EARLY = Set.of("celi", "leo", "chef", "pistachio", "omega", "neighbor", "vexis", "capshun", "keeper", "pearl", "pearlq", "fishy", "henry", "nia", "gdoodle", "bloo", "emerson", "axel", "allie", "vivi", "steve");

	private static final class On { final List<String> hid = new java.util.ArrayList<>(); net.minecraft.core.BlockPos by; String what; int at, ticks; SitPose.Rig r; float yaw, leftScale = 0.26f; Vec3 spot, goal, from, to; int away; double off; boolean eased; net.minecraft.world.entity.decoration.ArmorStand foe; Props.Prop right, left, fly; final java.util.List<Props.Prop> fan = new java.util.ArrayList<>(); String name = ""; double top; }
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
		if ("lightbringer".equals(l.r.key)) return null;
		if (RoomLife.petLike(l.r.key)) return can(st) && Life.chance(0.35) ? (Life.chance(0.5) ? "stretch" : "yawn") : null;
		if (Smudge.dirty(st) && st.lying == 0 && !Arms.armedAtHome(l) && may(l, st, "clean")) return "clean";                     // (5.4: paint, or flour, all down its front)
		String w = when(lv, l);
		if (w == null || st.lying != 0 || !Life.chance(0.45)) return null;
		boolean armed = Arms.armedAtHome(l);
		java.util.List<String> k = new java.util.ArrayList<>();
		if (!armed && may(l, st, "teeth") && !done(lv, l, "teeth", w) && Life.chance(0.6)) return "teeth";                     // (twice a day)
		if (may(l, st, "loo") && !done(lv, l, "loo", w) && Life.chance(0.6)) return "loo";                           // (and so's that)
		if (!armed && EARLY.contains(l.r.key) == w.equals("am") && !done(lv, l, "clean", w) && may(l, st, "clean")) k.add("clean");
		if (!armed && HER.contains(l.r.key) && can(st)) { k.add("hair"); k.add("lotion"); if (w.equals("am")) k.add("blush"); }
		if (can(st)) { k.add("stretch"); if (w.equals("am") && !done(lv, l, "stretch", w) && Life.chance(0.4)) return "stretch"; }      // (the owner: "Add stretching as a new routine in the morning or evening")
		if (!armed && can(st) && feet(l, st)) k.add("cream");   // [feet]
		k.removeIf(x -> done(lv, l, x, w));
		return k.isEmpty() ? null : k.get(Rooms.rnd(k.size()));
	}
	private static boolean feet(Rooms.Live l, Life.S st) { return GROWN.contains(l.r.key) && Barefoot.bare(st.f); }   // [feet]
	/** (a command) is that one of hers, as she is? */
	static boolean may(Rooms.Live l, Life.S st, String what) {
		if ("lightbringer".equals(l.r.key)) return false;
		if (what.equals("stretch") || what.equals("yawn")) return can(st);
		if (RoomLife.petLike(l.r.key)) return false;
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
		if (r == null) { ON.put(st, o); st.satYaw = o.yaw; Life.hold(st, o.yaw, n); return n; }
		boolean fire = what.equals("cook") && by != null && lv.getBlockState(by).getBlock() instanceof net.minecraft.world.level.block.CampfireBlock;
		o.top = fire ? 0.5 : 1.02;
		String name = SitPose.name(fire ? "grill" : what, r);
		if (what.equals("cream")) name = ShoePose.name("cream", r);   // [feet]
		o.name = name; Life.gesture(st.f, name, n, -1); st.satYaw = o.yaw;
		String[] w = switch (what) { case "hair" -> new String[] { "minecraft:brush", "" }; case "blush" -> new String[] { "minecraft:pink_wool", "minecraft:pink_dye" }; case "teeth" -> new String[] { "minecraft:brush", "minecraft:glass_bottle" }; case "clean", "stretch", "yawn" -> new String[] { "", "" };
			case "lift" -> { String x = "minecraft:" + WEIGHTS.getOrDefault(st.r.key, "iron_ingot"); yield new String[] { x, x }; } case "cook" -> new String[] { "minecraft:wooden_shovel", "minecraft:" + DISH.getOrDefault(st.r.key, "chicken cooked_chicken").split(" ")[0] }; default -> new String[] { "", "minecraft:honey_bottle" }; };
		o.right = w[0].isEmpty() ? null : Seat.prop(lv, st.f.position().add(0, 0.6, 0), o.yaw, new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(w[0]))));
		o.left = w[1].isEmpty() ? null : Seat.prop(lv, st.f.position().add(0, 0.6, 0), o.yaw, new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(w[1]))));
		ON.put(st, o);
		if (what.equals("lotion") || what.equals("cream")) Life.at(st.f, "playsound minecraft:item.bottle.empty neutral @a[distance=..10] ~ ~ ~ 0.35 1.5");
		return n;
	}
	/** a move of SitPose's, stood right there and turned that way (null: it's no arms for it, or it's up in the air) */
	private static On pose(Life.S st, String what, Vec3 spot, float yaw, int ticks) {
		if (!can(st) || ticks < 40 || !(st.f.level() instanceof ServerLevel)) return null;
		if (ON.containsKey(st)) end(st);                                                             // (whatever it had in its hands goes)
		On o = new On(); o.what = what; o.at = Life.now; o.spot = spot; o.ticks = ticks; o.r = rig(st); o.yaw = yaw; o.eased = true; o.name = SitPose.name(what, o.r);
		st.f.addTag("bm.lfz"); st.moveTo = null; st.f.getNavigation().stop(); st.f.setYRot(yaw); st.f.setYBodyRot(yaw); st.f.setYHeadRot(yaw);
		Life.gesture(st.f, o.name, ticks, -1); st.satYaw = yaw;
		ON.put(st, o);
		return o;
	}
	private static void lay(Life.S st, Props.Prop x, Vector3f at, Quaternionf q, float size, float yaw) { if (x == null || x.e == null) return; x.e.snapTo(st.f.position().add(Seat.turned(at, yaw)), yaw, 0); Seat.turn(x.e, q, size, 1); }
	static float toward(Vec3 from, Vec3 to) { return (float) Math.toDegrees(Math.atan2(-(to.x - from.x), to.z - from.z)); }
	/** (Footwear) that exact thing in its hand, in place of whatever holds() was told */
	static void thing(Life.S st, net.minecraft.world.item.ItemStack it, float size) { On o = ON.get(st); if (o != null && o.left != null && o.left.e != null) { o.left.e.getSlot(0).set(it.copy()); o.leftScale = size > 0 ? size : 0.26f; } }   // [feet]
	private static Props.Prop item(Life.S st, On o, String id) { Props.Prop x = Seat.prop((ServerLevel) st.f.level(), st.f.position().add(0, 0.6, 0), o.yaw, Props.stack(id)); if (x != null) Seat.turn(x.e, new Quaternionf(), 0.001f, 0); return x; }

	/** (RoomLife: a party's game) a hand of cards, stood where it is and turned to the middle of them all. False: it's no hands to hold them in, or it's up in the air */
	static boolean cards(Life.S st, Vec3 mid, int ticks) {
		On o = pose(st, "cards", st.f.position(), toward(st.f.position(), mid), ticks);
		if (o == null) return false;
		for (int i = 0; i < 3; i++) o.fan.add(item(st, o, "bm:playing_card_" + i));
		o.right = item(st, o, "bm:playing_card_3");
		return true;
	}
	/** (Practice) at a banner, a target or an armor stand */
	static boolean practice(Life.S st, String what, Practice.Plan at, int ticks) {
		On o = pose(st, what, at.stand(), toward(at.stand(), at.goal()), ticks);
		if (o == null) return false;
		o.goal = at.goal(); o.foe = at.foe();
		if (what.equals("paint")) { o.right = item(st, o, "minecraft:brush"); o.left = item(st, o, "minecraft:bowl"); }
		if (what.equals("darts")) o.right = item(st, o, "minecraft:arrow");
		return true;
	}
	/** (RoomLife) a cup, a bite, a book, a dish, or something it's working on: in its hands, and going where they go. The owner: "followers dont hold their tea cups correctly" (it hung in the air about where a hand might be). False: it's no hands for it, or it's sat in some way of the pack's own */
	static boolean holds(Life.S st, String what, String thing, float yaw, int ticks) { return holds(st, what, thing, yaw, ticks, false); }
	/** (sat: down where it is, on a step or the floor, by a pose of ours and not the pack's: a cup, a bite or a book) */
	static boolean holds(Life.S st, String what, String thing, float yaw, int ticks, boolean sat) {
		if (st.f.isPassenger() || st.f.isInSittingPose()) return false;
		if (!"spar".equals(what) && !"swing".equals(what)) {
			for (Rooms.Live l : Rooms.LIVE.values()) if (l.host == st.f && l.visiting == null && Arms.armedAtHome(l)) return false;
		}
		On o = pose(st, sat ? "sat" + what : what, st.f.position(), yaw, ticks);
		if (o == null) return false;
		o.what = what;
		if (HANDS.contains(what)) for (String h : Lounge.HELD) if (Seat.part(st.f, h) != null) { Seat.show(st.f, h, false); o.hid.add(h); }      // (it takes both: the trident's put by)
		if (what.equals("dish")) o.left = item(st, o, thing); else if (what.equals("craft") || what.equals("jam")) o.left = item(st, o, thing); else o.right = item(st, o, thing);
		return true;
	}
	private static final Set<String> HANDS = Set.of("sweep", "glass", "jam", "swing");
	static float facing(Life.S st) { var b = Seat.part(st.f, "body"); return b != null ? b.getYRot() : st.f.yBodyRot; }
	static boolean on(Life.S st) { return ON.containsKey(st); }
	/** where it's stood for it (null: it isn't at anything) */
	static Vec3 spot(Life.S st) { On o = ON.get(st); return o == null ? null : o.spot; }
	static boolean playing(Life.S st) { On o = ON.get(st); return o != null && o.what.equals("cards"); }

	/**
	 * (body/Glue, before a tick's movement is sent) where it stands is where it stands, and which way it's turned is the way it's turned. The owner: "Emma's model shook violently from side to side whilst she applied lotion". It was put right only after the tick had gone
	 * out: all the while the pack was turning it round to its stand, and it went to and fro, eight degrees of it, every other tick
	 */
	static void hold() {
		for (var e : ON.entrySet()) {
			Life.S st = e.getKey(); On o = e.getValue(); var f = st.f;
			if (f.isRemoved() || !f.isAlive() || st.lying != 0 || st.moveTo != null || f.isPassenger()) continue;
			Vec3 step = o.spot.subtract(f.position()).multiply(1, 0, 1); double far = step.length();
			if (far > 1e-4 && far < 2) { if ((o.by != null || o.eased) && far > 0.09) step = step.scale(0.09 / far); f.setPos(f.getX() + step.x, f.getY(), f.getZ() + step.z); }
			f.setDeltaMovement(0, Math.min(0, f.getDeltaMovement().y), 0); f.setYRot(o.yaw); f.setYBodyRot(o.yaw); f.setYHeadRot(o.yaw);
		}
	}

	private static final int[] PAINTS = { 0xE8453C, 0xF2A33A, 0xF7DC4B, 0x57B65A, 0x3F8FE0, 0x8A5BD6, 0xF7F3EA };
	private static final java.util.Random RNG = new java.util.Random();
	/** the dart, out of its hand and into the target: near enough the middle, now and then right in it */
	private static void dart(Life.S st, On o, SitPose.Pose p, int t) {
		int c = t % SitPose.THROW;
		put(st, o, o.right, p.hand[0], new Vector3f(0, 0.10f, 1).normalize(), p.hold == 1 ? 0.34f : 0.001f, true);
		if (c == SitPose.AWAY && t < o.ticks - 14) {
			Vec3 from = st.f.position().add(Seat.turned(new Vector3f(p.hand[0]).add(0, 0, 0.1f), o.yaw)), way = o.goal.subtract(from).multiply(1, 0, 1).normalize();
			double a = RNG.nextDouble() * Math.PI * 2, far = Math.min(0.42, Math.abs(RNG.nextGaussian()) * 0.17);
			o.from = from; o.to = o.goal.add(-way.z * Math.cos(a) * far, Math.sin(a) * far, way.x * Math.cos(a) * far); o.off = far; o.away = t; o.fly = item(st, o, "minecraft:arrow");
			Life.at(st.f, "playsound minecraft:entity.snowball.throw neutral @a[distance=..12] ~ ~ ~ 0.45 1.4");
		}
		if (o.fly == null || o.fly.e == null) return;
		float n = Math.max(3, (float) (o.from.distanceTo(o.to) * 1.5)), u = Math.min(1, (t - o.away) / n);
		Vec3 line = o.to.subtract(o.from), at = o.from.add(line.scale(u)).add(0, 0.18 * 4 * u * (1 - u), 0), dir = line.normalize().add(0, 0.18 * 4 * (1 - 2 * u) / line.length(), 0).normalize();
		o.fly.e.snapTo(at.subtract(dir.scale(0.13)), 0, 0);
		Seat.turn(o.fly.e, new Quaternionf().rotationTo(new Vector3f(0.74f, 0.67f, 0), new Vector3f((float) dir.x, (float) dir.y, (float) dir.z)), 0.34f, 0);
		if (u < 1) return;
		o.fan.add(o.fly); o.fly = null;
		if (o.fan.size() > 4) o.fan.remove(0).discard();
		boolean mid = o.off < 0.10;
		Life.at(st.f, String.format(java.util.Locale.ROOT, "playsound minecraft:entity.arrow.hit neutral @a[distance=..14] %.2f %.2f %.2f 0.6 1.2", o.to.x, o.to.y, o.to.z));
		if (!mid) return;
		Life.at(st.f, String.format(java.util.Locale.ROOT, "playsound minecraft:entity.arrow.hit_player neutral @a[distance=..14] %.2f %.2f %.2f 0.35 1.3", o.to.x, o.to.y, o.to.z));
		Life.at(st.f, String.format(java.util.Locale.ROOT, "particle minecraft:wax_on %.2f %.2f %.2f 0.15 0.15 0.15 0 8", o.to.x, o.to.y, o.to.z));
		Life.face(st.f, st.r, "happy", 70);
		if (st.owner != null && st.owner.distanceTo(st.f) < 14 && Chatter.quiet(st.owner)) Words.say(st.owner, st.f, Dangers.word(st.r.key, "tg.hit"), Chatter.Kind.ANSWER, "", "");
	}

	/** the fan stands up out of its palm, spread, and tipped to its eyes; the one it's playing goes from there down flat */
	private static void deal(Life.S st, On o, SitPose.Pose p) {
		for (int i = 0; i < o.fan.size(); i++) {
			Props.Prop x = o.fan.get(i); if (x == null || x.e == null) continue;
			Quaternionf q = new Quaternionf().rotateX((float) Math.toRadians(20)).rotateZ((float) Math.toRadians(-20 * (i - 1)));
			x.e.snapTo(st.f.position().add(Seat.turned(new Vector3f(0, 0.10f, 0).rotate(q).add(p.hand[1]).add(0, 0, 0.03f + 0.006f * i), o.yaw)), o.yaw, 0);
			Seat.turn(x.e, q, 0.2f, 1);
		}
		if (o.right == null || o.right.e == null) return;
		o.right.e.snapTo(st.f.position().add(Seat.turned(new Vector3f(p.hand[0]).add(0.02f, 0.04f, 0.06f), o.yaw)), o.yaw, 0);
		Seat.turn(o.right.e, new Quaternionf().rotateX((float) Math.toRadians(50)), p.hold == 1 ? 0.2f : 0.001f, 1);
	}

	/** (Life, every tick) what's in its hands goes with them */
	static void run() {
		if (ON.isEmpty()) return;
		for (var e : List.copyOf(ON.entrySet())) {
			Life.S st = e.getKey(); On o = e.getValue(); int t = Life.now - o.at;
			if (!st.f.isAlive() || st.f.isRemoved() || t >= o.ticks || o.foe != null && !o.foe.isAlive() || st.lying != 0 || !st.act.equals("room") || st.moveTo != null || o.r != null && !(st.sat.equals(o.name) || st.sat.startsWith("shoes/" + o.what))) { end(st); continue; }
			if (o.what.equals("teeth") || o.what.equals("clean") || o.what.equals("loo")) fizz(st, o, t);
			SitPose.Pose p = o.r == null ? null : SitPose.read(st.sat, st.r.key, t, st.f.level().getGameTime() % 100000L, o.r);
			if (p == null && o.r != null) { end(st); continue; }
			st.f.getNavigation().stop();                                                             // (and it's kept where it is by hold: or it's drawn off after its stand, brush and all)
			if (p != null) switch (o.what) {
				case "clean" -> { }
				case "cards" -> deal(st, o, p);
				case "darts" -> dart(st, o, p, t);
				case "cup" -> { float u = SitPose.up(t); lay(st, o.right, new Vector3f(p.hand[0]).add(0.05f, 0.07f, 0.05f), new Quaternionf().rotateX(-0.45f * u), 0.24f, o.yaw); if (t % SitPose.SIP == 62) Life.at(st.f, "playsound minecraft:entity.generic.drink neutral @a[distance=..8] ~ ~ ~ 0.25 1.3"); if (t % 24 == 3 && u < 0.2f) { Vec3 v = st.f.position().add(Seat.turned(new Vector3f(p.hand[0]).add(0.05f, 0.2f, 0.05f), o.yaw)); Life.at(st.f, String.format(java.util.Locale.ROOT, "particle minecraft:white_smoke %.2f %.2f %.2f 0.02 0.03 0.02 0.002 1", v.x, v.y, v.z)); } }
				case "bite" -> lay(st, o.right, new Vector3f(p.hand[0]).add(0.03f, 0.06f, 0.06f), new Quaternionf(), 0.24f, o.yaw);
				case "book" -> lay(st, o.right, new Vector3f(p.hand[1]).add(-0.12f, 0.08f, 0.05f), new Quaternionf().rotateX(0.75f), 0.34f, o.yaw);
				case "dish" -> lay(st, o.left, new Vector3f(p.hand[1]).add(-0.05f, 0.05f, 0.05f), new Quaternionf().rotateX(0.9f), o.leftScale, o.yaw);
				case "craft" -> lay(st, o.left, new Vector3f(p.hand[1]).add(-0.04f, 0.06f, 0.05f), new Quaternionf().rotateY(0.25f * (float) Math.sin(t * 0.05)).rotateX(0.35f), 0.26f, o.yaw);
				case "swing" -> lay(st, o.right, new Vector3f(p.hand[0]).add(0.08f, 0.06f, 0.16f), new Quaternionf().rotateX(p.hold == 1 ? 1.1f : 0.1f), 0.62f, o.yaw);
				case "sweep" -> { Vector3f[] b = SitPose.broom(o.r, st.f.level().getGameTime() % 100000L + Math.abs(st.r.key.hashCode() % 997)); float z = SitPose.broomSize(o.r); lay(st, o.right, new Vector3f(b[0]).add(new Vector3f(b[1]).mul(10.7f / 16 * z)), new Quaternionf().rotationTo(new Vector3f(0, 1, 0), b[1]), z, o.yaw); }
				case "glass" -> { Vector3f h = p.hand[0]; boolean up = h.y > (o.r.shY() * o.r.k()) - 0.2f; put(st, o, o.right, new Vector3f(h).add(0, 0.06f, 0.02f), up ? new Vector3f(0, 0.62f, 0.78f).normalize() : new Vector3f(0.5f, 0.3f, 0.8f).normalize(), 0.42f, true); }
				case "jam" -> lay(st, o.left, new Vector3f(p.hand[1]).add(-0.07f, 0.05f, 0.06f), new Quaternionf().rotateX(0.2f).rotateZ(0.12f * (float) Math.sin(t * Math.PI / 20)), 0.42f, o.yaw);
				case "wipe" -> put(st, o, o.right, p.hand[0], new Vector3f(0, 0.25f, 1).normalize(), 0.30f, true);
				case "paint" -> {
					put(st, o, o.left, new Vector3f(p.hand[1]).add(0, 0.05f, 0.04f), null, 0.2f, false);
					Vector3f h = p.hand[0]; boolean dips = h.z < 0.40f;
					put(st, o, o.right, h, dips ? new Vector3f(0.25f, -0.75f, 0.35f).normalize() : new Vector3f(0, 0.25f, 1).normalize(), 0.32f, true);
					if (!dips && t % 9 == 0) { int c = PAINTS[(t / 110 + (st.r.key.hashCode() & 7)) % PAINTS.length]; Vec3 v = st.f.position().add(Seat.turned(new Vector3f(h).add(0, 0.09f, 0.32f), o.yaw)); Life.at(st.f, String.format(java.util.Locale.ROOT, "particle minecraft:dust{color:[%.2f,%.2f,%.2f],scale:0.7} %.2f %.2f %.2f 0.02 0.02 0.02 0 2", (c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, v.x, v.y, v.z)); }
					if (!dips && t % 26 == 5) Life.at(st.f, "playsound minecraft:item.brush.brushing.generic neutral @a[distance=..8] ~ ~ ~ 0.12 1.6");
				}
				case "spar" -> { for (int b : SitPose.BLOWS) if (t % SitPose.BOUT == b) Practice.strike(st, o.foe, b == SitPose.BLOWS[2]); }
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
				case "hair" -> { int i = p.hold; Vector3f h = p.hand[i]; float over = SitPose.pass(t); put(st, o, o.right, h, new Vector3f(i == 0 ? 0.5f : -0.5f, 0.75f, 0.1f).lerp(new Vector3f(0, 0.95f, 0.25f), over).normalize(), 0.26f, true); if (over == 0 && (t < 160 ? t - 10 : t - 188) % 46 == 4) Life.at(st.f, "playsound minecraft:item.brush.brushing.generic neutral @a[distance=..8] ~ ~ ~ 0.14 1.5"); }
				case "blush" -> { int i = p.hold; put(st, o, o.right, SitPose.puff(o.r, p, t, st.f.level().getGameTime() % 100000L + Math.abs(st.r.key.hashCode() % 997)), null, 0.075f, false); put(st, o, o.left, new Vector3f(p.hand[1 - i]).add(0, 0.05f, 0.04f), null, 0.16f, false); if (t == 40 || t == 120) Life.face(st.f, st.r, "blush", 120); }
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
		if (o.what.equals("clean") && Life.now - o.at > 120) Smudge.wash(st, true);
		if (o.right != null) o.right.discard();
		if (o.left != null) o.left.discard();
		for (Props.Prop x : o.fan) if (x != null) x.discard();
		if (o.fly != null) o.fly.discard();
		if (st.f.isRemoved()) return;
		for (String h : o.hid) Seat.show(st.f, h, true);
		if (st.lying == 0 && !Trance.active(st.f) && !Barefoot.posed(st.f) && !FootSpa.active(st.f)) st.f.removeTag("bm.lfz");
		if (!Trance.active(st.f)) Life.gesture(st.f, "stop", 0, -1);
		if (o.what.equals("blush")) Life.face(st.f, st.r, "blush", 200);
	}
}
