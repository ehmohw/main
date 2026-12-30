package net.blackmarket.companion.life;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 5.4: BAKING, TOGETHER. The owner: "add cake baking as an at home group activity. Certain followers are more inclined to do it. They go through all the actual steps of baking and mixing (with animations)" / "Cookie baking, too, please".
 *   A get-together of its own kind (RoomLife.Party "bake") in a room with an oven (a furnace, a smoker, a campfire): a table's put out, and round it they measure, crack the eggs, mix, pour it out (or roll and cut), wait for the oven, and do the decorating a turn each. Then it's eaten, and there's some for you.
 *   Everything's a picture but what you're given: three cookies or a cake, once a day. The oven's yours, and isn't touched. Who asks first, and who's asked first: BAKERS. Some shouldn't be left alone with it: HOPELESS. Lines: bake.txt (bk.*).
 */
final class Baking {
	private Baking() {}
	static final Set<String> BAKERS = Set.of("ava", "chef", "emma", "keeper", "pistachio", "celi", "kettle", "fishy", "pearlq", "neighbor");
	private static final Set<String> HOPELESS = Set.of("cecil", "ashur", "apo", "dennis", "pearl", "leo", "glitch");
	/** (Town) which it's to be, if it was asked for: "cake", "cookies" */
	static String force = "";
	private static final class Bake { boolean cookies, burnt; BlockPos oven, counter; final Map<Rooms.Live, Vec3> spot = new HashMap<>(); final Map<String, Props.Prop> on = new HashMap<>(); Rooms.Live carrier; int stage, hot; }
	private static final Map<RoomLife.Party, Bake> ON = new HashMap<>();
	static void stopping() { for (Bake b : ON.values()) clear(b); ON.clear(); ROUND.clear(); KEPT.clear(); force = ""; }
	private static void clear(Bake b) { for (Props.Prop q : b.on.values()) { Props.ALL.remove(q); q.discard(); } b.on.clear(); }
	/** (RoomLife.over) */
	static void over(RoomLife.Party p) { Bake b = ON.remove(p); if (b != null) clear(b); }

	private static void put(ServerLevel lv, Bake b, String slot, String model, Vec3 at, double size, float yaw) { take(b, slot); Props.Prop q = Outside.prop(lv, at, model, size); if (q != null) { b.on.put(slot, q); q.e.setYRot(yaw); } }
	private static void take(Bake b, String slot) { Props.Prop q = b.on.remove(slot); if (q != null) { Props.ALL.remove(q); q.discard(); } }
	private static void sound(Rooms.Live l, String s, double v, double p) { Life.at(l.host, "playsound minecraft:" + s + " neutral @a[distance=..14] ~ ~ ~ " + v + " " + p); }
	private static void at(ServerLevel lv, Rooms.Live l, Vec3 v, String part, double sx, double sy, double sp, int n) { Life.at(l.host, String.format(java.util.Locale.ROOT, "particle minecraft:%s %.2f %.2f %.2f %.2f %.2f %.2f %.3f %d", part, v.x, v.y, v.z, sx, sy, sx, sp, n)); }
	private static boolean paws(Rooms.Live l) { return RoomLife.petLike(l.r.key); }
	private static void say(ServerPlayer near, Rooms.Live l, String what) { if (near != null && Chatter.quiet(near)) Words.say(near, l.host, Dangers.has(l.r.key, what) ? Dangers.word(l.r.key, what) : null, Chatter.Kind.PACK, "happy", ""); }
	/** the one after the last who has hands for it */
	private static Rooms.Live turn(RoomLife.Party p, Bake b) { return turn(p, p.step, b); }
	/** (whoever's got a place at it; the rest look on) */
	private static Rooms.Live turn(RoomLife.Party p, int n, Bake b) { List<Rooms.Live> l = p.who.stream().filter(x -> !paws(x) && b.spot.containsKey(x)).toList(); return l.isEmpty() ? p.who.get(0) : l.get(n % l.size()); }
	private static void all(RoomLife.Party p, Rooms.Live but, String[] g, int ticks) { for (Rooms.Live l : p.who) if (l != but && Life.chance(0.55) && Life.STATES.get(l.host) instanceof Life.S st && !Care.on(st)) Life.gesture(l.host, g[Rooms.rnd(g.length)], ticks, -1); }

	/**
	 * 5.8, the owner: "baking station got placed in a corner and all the followers are cramping in. I can't move it, either. Can we change this so that followers use existing vanilla blocks to bake? And remove this custom one?" So: on a crafting table in the room, the roomiest if there
	 * are more; or on top of the furnace or smoker it goes in. null: nowhere to do it (or nobody could get at it)
	 */
	static BlockPos counter(ServerLevel lv, Rooms.Live l) {
		if (l.scan == null) return null; java.util.Set<BlockPos> all = new java.util.HashSet<>(); for (BlockPos c : l.scan.stands) for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) all.add(c.relative(d));
		BlockPos best = null; int most = 0;
		for (BlockPos b : all) {
			var t = lv.getBlockState(b); boolean table = t.is(net.minecraft.world.level.block.Blocks.CRAFTING_TABLE), hob = t.is(net.minecraft.world.level.block.Blocks.FURNACE) || t.is(net.minecraft.world.level.block.Blocks.SMOKER); if (!table && !hob || !lv.getBlockState(b.above()).isAir()) continue;
			int room = spots(l, b).size(); if (room == 0) continue; int n = room + (table ? 100 : 0); if (n > most) { most = n; best = b.immutable(); }
		}
		return best;
	}
	/** where there's to stand round it, nearest first, nobody on anybody's toes */
	private static List<Vec3> spots(Rooms.Live l, BlockPos b) {
		Vec3 m = Vec3.atBottomCenterOf(b); List<Vec3> can = new ArrayList<>(), out = new ArrayList<>(); for (BlockPos c : l.scan.stands) { Vec3 v = Vec3.atBottomCenterOf(c); double d = Math.hypot(v.x - m.x, v.z - m.z); if (Math.abs(v.y - m.y) < 0.6 && d > 0.9 && d < 2.9) can.add(v); }
		can.sort(java.util.Comparator.comparingDouble(m::distanceToSqr)); for (Vec3 v : can) if (out.size() < 6 && out.stream().allMatch(o -> o.distanceTo(v) > 0.95)) out.add(v); return out;
	}

	/** (RoomLife.run, each second) false: every crumb's gone */
	static boolean run(ServerLevel lv, RoomLife.Party p, ServerPlayer near) {
		Bake b = ON.get(p); if (p.mid == null) return false;
		if (b == null) { b = new Bake(); b.oven = Town.stove(lv, p.host); b.counter = counter(lv, p.host); if (b.oven == null || b.counter == null) return false; p.mid = Vec3.atBottomCenterOf(b.counter); b.cookies = force.equals("cookies") || force.isEmpty() && Life.chance(0.5); force = ""; ON.put(p, b); p.until = Life.now + 3000; p.step = 0;
			List<Vec3> free = spots(p.host, b.counter); List<Rooms.Live> hands = new ArrayList<>(p.who); hands.sort(java.util.Comparator.comparing(Baking::paws)); for (Rooms.Live l : hands) if (!free.isEmpty() && l.host != null) { Vec3 v = free.stream().min(java.util.Comparator.comparingDouble(l.host.position()::distanceToSqr)).get(); free.remove(v); b.spot.put(l, v); } }
		if (lv.getBlockState(b.counter).isAir() || !lv.getBlockState(b.counter.above()).isAir()) return false;            // (it's been moved, or something's been put on it: that's that, then)
		Vec3 top = p.mid.add(0, 1.01, 0);
		if (b.stage == 5 && Life.now % 40 < 20) at(lv, p.host, Vec3.atCenterOf(b.oven).add(0, 0.7, 0), b.burnt && p.next - Life.now < 80 ? "large_smoke" : "smoke", 0.15, 0.1, 0.01, b.burnt ? 5 : 2);
		if (Life.now < p.next) return true;
		// (round the table, and facing it: whoever's not got something in its hands)
		for (Rooms.Live l : p.who) { if (!(Life.STATES.get(l.host) instanceof Life.S st) || l == b.carrier) continue; Vec3 v = b.spot.get(l); if (v != null && Math.hypot(l.host.getX() - v.x, l.host.getZ() - v.z) > 0.7 && st.moveTo == null) Life.go(st, v, 0.3, 0.6); else if (!Care.on(st)) Life.hold(st, Care.toward(l.host.position(), p.mid), 240); }
		Rooms.Live who = turn(p, b); Life.S w = Life.STATES.get(who.host); if (w == null) return false; float yaw = Care.toward(who.host.position(), p.mid); p.step++; final Bake k = b;
		switch (b.stage) {
			case 0 -> {                                                                               // everything out
				put(lv, b, "bowl", "bm:bake_bowl", top, 0.55, 20); put(lv, b, "flour", "bm:bake_flour", top.add(0.36, 0, 0.12), 0.5, 40); put(lv, b, "eggs", "bm:bake_eggs", top.add(-0.34, 0, 0.16), 0.45, -20); if (b.cookies) put(lv, b, "pin", "bm:bake_pin", top.add(0, 0.02, 0.32), 0.5, 80); else put(lv, b, "tin", "bm:bake_tin_0", top.add(0.02, 0, -0.32), 0.5, 0);
				sound(who, "block.barrel.open", 0.6, 1.2); all(p, null, new String[] { "cheer", "nod", "hop" }, 26); if (near != null) RoomDays.owe(near, p.host.host, p.host.r.key, Dangers.has(p.host.r.key, "bk.go") ? "bk.go" : "gp.hello", "happy"); b.stage = 1; p.next = Life.now + 90;
			}
			case 1 -> {                                                                               // the flour. (it gets on people)
				Life.gesture(who.host, "scribble", 40, -1); Duo.later(18, () -> { at(lv, who, top.add(0, 0.25, 0), "dust{color:[0.98,0.96,0.92],scale:1.1}", 0.12, 0.12, 0.01, 16); sound(who, "block.sand.place", 0.6, 1.5); });
				if (Life.chance(HOPELESS.contains(who.r.key) ? 0.8 : 0.3)) Duo.later(44, () -> { if (who.host == null || who.host.isRemoved()) return; Life.at(who.host, "particle minecraft:dust{color:[0.98,0.96,0.92],scale:1.5} ~ ~1.3 ~ 0.25 0.25 0.25 0.02 34"); sound(who, "block.sand.break", 0.7, 1.2); Life.gesture(who.host, "sneeze", 28, -1); Smudge.get(w, "flour"); all(p, who, new String[] { "laugh" }, 34); say(near, who, "bk.flour"); });
				b.stage = 2; p.next = Life.now + 130;
			}
			case 2 -> {                                                                               // three eggs, one after another
				for (int n = 0; n < 3; n++) { int m = n; Duo.later(10 + n * 26, () -> { if (who.host == null || who.host.isRemoved()) return; Life.gesture(who.host, "scribble", 14, -1); sound(who, "entity.turtle.egg_crack", 0.7, 1.1 + m * 0.1); at(lv, who, top.add(0, 0.2, 0), "item{item:\"minecraft:egg\"}", 0.05, 0.05, 0.04, 5); if (m == 2) take(k, "eggs"); }); }
				if (HOPELESS.contains(who.r.key)) say(near, who, "bk.egg"); b.stage = 3; p.next = Life.now + 110;
			}
			case 3 -> {                                                                               // round and round, a turn each
				take(b, "bowl"); if (!Care.holds(w, "dish", "bm:bake_bowl", yaw, 170)) { put(lv, b, "bowl", "bm:bake_bowl", top, 0.55, 20); Life.gesture(who.host, "scribble", 120, -1); }
				if (Life.chance(0.3)) Smudge.get(w, "flour");
				for (int n = 0; n < 6; n++) Duo.later(16 + n * 24, () -> { if (who.host != null && !who.host.isRemoved()) { sound(who, "block.honey_block.slide", 0.35, 1.3); Life.at(who.host, "particle minecraft:dust{color:[0.96,0.88,0.7],scale:0.6} ~ ~1 ~ 0.2 0.08 0.2 0.01 3"); } });
				say(near, who, "bk.mix"); p.next = Life.now + 190; if (b.hot++ >= Math.min(2, p.who.size() - 1)) { b.stage = 4; b.hot = 0; }
				Rooms.Live lick = turn(p, p.step + 1, b); if (lick != who && Life.chance(0.6)) Duo.later(110, () -> { if (lick.host != null && !lick.host.isRemoved()) { Life.gesture(lick.host, "sip", 40, -1); sound(lick, "entity.generic.eat", 0.3, 1.4); } });
			}
			case 4 -> {                                                                               // into its tin; or rolled, cut and laid out
				put(lv, b, "bowl", "bm:bake_bowl", top.add(-0.34, 0, 0.1), 0.5, 20); take(b, "flour"); Life.gesture(who.host, "scribble", 60, -1); sound(who, b.cookies ? "block.wool.step" : "item.honey_bottle.drink", 0.6, 0.9);
				Duo.later(30, () -> { if (ON.containsValue(k)) { if (k.cookies) put(lv, k, "tin", "bm:bake_tray_0", top, 0.62, 0); else put(lv, k, "tin", "bm:bake_tin_1", top, 0.55, 0); sound(who, "block.copper.place", 0.5, 1.4); } });
				if (b.cookies) all(p, who, new String[] { "scribble" }, 50); b.stage = 5; b.burnt = HOPELESS.contains(p.host.r.key) ? Life.chance(0.4) : Life.chance(0.08); b.carrier = null; p.next = Life.now + 100;
			}
			case 5 -> {                                                                               // over to the oven with it, and now they wait. (It's the hard part)
				if (b.carrier == null) { b.carrier = who; take(b, "tin"); Vec3 o = RoomLife.beside(p.host, b.oven); Life.letGo(w); Life.go(w, o == null ? Vec3.atCenterOf(b.oven) : o, 0.6, 0.6); RoomLife.hold(who, b.cookies ? "bm:bake_tray_0" : "bm:bake_tin_1", 100, "", false); p.next = Life.now + 90; return true; }
				if (b.hot == 0) { b.hot = 1; Rooms.Live c = b.carrier; if (c.prop != null && !c.prop.done) c.prop.discard(); if (Life.STATES.get(c.host) instanceof Life.S s) Life.hold(s, Care.toward(c.host.position(), Vec3.atCenterOf(b.oven)), 40); Life.gesture(c.host, "scribble", 24, -1); sound(c, "block.iron_trapdoor.open", 0.5, 1.2); Duo.later(16, () -> sound(c, "block.furnace.fire_crackle", 1, 1)); p.next = Life.now + 60; return true; }
				if (b.hot < 5) { b.hot++; all(p, null, new String[] { "lookup", "sniff", "tilt", "nod", "hop" }, 40); if (b.hot == 3) say(near, turn(p, p.step, b), "bk.wait"); p.next = Life.now + 100; return true; }
				Rooms.Live c = b.carrier; sound(c, "block.note_block.bell", 0.8, 1.6); Life.gesture(c.host, "scribble", 22, -1); if (b.burnt) { at(lv, c, Vec3.atCenterOf(b.oven).add(0, 0.8, 0), "large_smoke", 0.3, 0.3, 0.02, 30); sound(c, "block.fire.extinguish", 0.7, 1); all(p, null, new String[] { "cough", "flinch", "laugh" }, 34); say(near, p.host, "bk.burnt"); }
				if (Life.STATES.get(c.host) instanceof Life.S s) { Life.letGo(s); Life.go(s, b.spot.getOrDefault(c, p.mid.add(c.host.position().subtract(p.mid).normalize().scale(1.3))), 0.3, 0.6); RoomLife.hold(c, b.cookies ? "bm:bake_tray_1" : "bm:bake_cake_0", 80, "", false); }
				b.stage = 6; b.hot = 0; p.next = Life.now + 90;
			}
			case 6 -> {                                                                               // icing, and whatever goes on top: everybody has a go
				if (b.hot == 0) { Rooms.Live c = b.carrier; b.carrier = null; if (c != null && c.prop != null && !c.prop.done) c.prop.discard(); take(b, "bowl"); put(lv, b, "tin", b.cookies ? "bm:bake_tray_1" : "bm:bake_cake_0", top, b.cookies ? 0.62 : 0.7, 0); }
				b.hot++; Life.gesture(who.host, "scribble", 44, -1); int n = b.hot; Duo.later(26, () -> { if (!ON.containsValue(k)) return; if (!k.cookies && n <= 2) put(lv, k, "tin", "bm:bake_cake_" + n, top, 0.7, 0); if (k.cookies && n == 1) put(lv, k, "tin", "bm:bake_tray_2", top, 0.62, 0); for (String c : new String[] { "1,0.4,0.7", "0.5,0.8,1", "1,0.9,0.3", "0.6,1,0.6" }) at(lv, who, top.add(0, 0.45, 0), "dust{color:[" + c + "],scale:0.5}", 0.16, 0.08, 0, 4); sound(who, "block.amethyst_block.chime", 0.5, 1.7); });
				if (Life.chance(0.6)) say(near, who, "bk.ice"); p.next = Life.now + 110; if (b.hot >= Math.max(2, Math.min(4, p.who.size()))) { b.stage = 7; b.hot = 0; }
			}
			case 7 -> {                                                                               // and then the best bit
				all(p, null, new String[] { "cheer" }, 40); Life.at(p.host.host, String.format(java.util.Locale.ROOT, "particle minecraft:heart %.2f %.2f %.2f 0.4 0.2 0.4 0 6", top.x, top.y + 0.7, top.z)); sound(p.host, "entity.player.levelup", 0.4, 1.5);
				for (Rooms.Live l : p.who) if (Life.STATES.get(l.host) instanceof Life.S st) { if (!paws(l) && !Care.holds(st, "bite", b.cookies ? "minecraft:cookie" : "bm:bake_slice", Care.toward(l.host.position(), p.mid), 260)) RoomLife.hold(l, b.cookies ? "minecraft:cookie" : "bm:bake_slice", 240, "sip", false); Hearts.feel(st, 3); }
				if (!b.cookies) put(lv, b, "tin", "bm:bake_cake_3", top, 0.7, 0);
				if (near != null) { Town.House h = Town.of(near.getUUID()); say(near, p.host, "bk.done"); if (near.getUUID().equals(UUID.fromString(p.host.r.owner)) && near.distanceTo(p.host.host) < 9 && h.did.getOrDefault("baked", -1L) != Ties.today()) { h.did.put("baked", Ties.today()); Life.give(near, b.cookies ? new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COOKIE, 3) : new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CAKE)); near.sendOverlayMessage(net.minecraft.network.chat.Component.literal(p.host.info().name() + " saved you " + (b.cookies ? "some cookies." : "a cake.")).withColor(0xFFD8A0)); } }
				share(lv, p, b.cookies); b.stage = 8; p.next = Life.now + 280;
			}
			default -> { return false; }
		}
		return true;
	}

	// ---------------------------------------------------------------- 5.4, the owner: "Allow them to gift the baked good to you or their neighbors"
	private static final Map<Rooms.Live, String[]> ROUND = new HashMap<>();       // (who's taking some round: whose room, what)
	private static final Map<UUID, String[]> KEPT = new HashMap<>();              // (some kept for you, if you weren't there: by whom, what)
	private static void share(ServerLevel lv, RoomLife.Party p, boolean cookies) {
		UUID me = UUID.fromString(p.host.r.owner); Town.House h = Town.of(me); String what = cookies ? "cookies" : "cake";
		if (h.did.getOrDefault("baked", -1L) != Ties.today()) KEPT.put(me, new String[] { p.host.r.key, what });
		List<Rooms.Live> who = new ArrayList<>(p.who);
		Duo.later(420, () -> { for (Rooms.Live l : who) if (take(lv, l, who, cookies)) return; });
	}
	private static boolean take(ServerLevel lv, Rooms.Live l, List<Rooms.Live> who, boolean cookies) {
		if (l.host == null || paws(l) || l.visiting != null || !(Life.STATES.get(l.host) instanceof Life.S st) || !Duo.able(st)) return false;
		List<Rooms.Live> to = new ArrayList<>(Rooms.LIVE.values()); java.util.Collections.shuffle(to); to.sort(java.util.Comparator.comparing(who::contains));       // (somebody who wasn't there, for choice)
		for (Rooms.Live o : to) {
			if (o == l || o.host == null || !o.r.owner.equals(l.r.owner) || o.r.key.equals(l.r.key) || !Town.near(l, o) || Ties.out(UUID.fromString(l.r.owner), l.r.key, o.r.key)) continue;
			// (somebody it shares a room with, who missed it: only across the floor)
			if (l.scan != null && l.scan.cells.contains(o.host.blockPosition())) {
				if (who.contains(o) && who.size() > 1 || !(Life.STATES.get(o.host) instanceof Life.S os) || !Duo.able(os)) continue;
				ROUND.put(l, new String[] { o.id, cookies ? "cookies" : "cake" }); Life.go(st, o.host, 1.3, 0.6); RoomLife.hold(l, cookies ? "bm:bake_tray_2" : "bm:bake_cake_3", 300, "", false); Duo.later(90, () -> in(l, o));
				if (net.fabricmc.loader.api.FabricLoader.getInstance().isDevelopmentEnvironment()) net.blackmarket.companion.BMCompanion.LOG.info("BAKED {} hands {} to {}", l.r.key, cookies ? "cookies" : "cake", o.r.key); return true;
			}
			boolean y; Town.asking = true; try { y = Rooms.callOn(lv, l, st, null, o); } finally { Town.asking = false; }
			if (!y) continue;
			ROUND.put(l, new String[] { o.id, cookies ? "cookies" : "cake" }); Duo.later(1, () -> { if (l.host != null) RoomLife.hold(l, cookies ? "bm:bake_tray_2" : "bm:bake_cake_3", 1200, "", false); });
			if (net.fabricmc.loader.api.FabricLoader.getInstance().isDevelopmentEnvironment()) net.blackmarket.companion.BMCompanion.LOG.info("BAKED {} takes {} to {}", l.r.key, cookies ? "cookies" : "cake", o.r.key);
			return true;
		}
		return false;
	}
	/** (Town, a command) somebody goes round with some now */
	static boolean give(ServerLevel lv, List<Rooms.Live> home) { for (Rooms.Live l : home) if (BAKERS.contains(l.r.key) && take(lv, l, List.of(l), Life.chance(0.5))) return true; return false; }
	/** (Rooms.visit, as it comes in) */
	static void in(Rooms.Live l, Rooms.Live o) {
		String[] g = ROUND.remove(l); if (g == null || !g[0].equals(o.id) || l.host == null || o.host == null) return; Props.Prop x = l.prop;
		ServerPlayer near = l.host.level().getNearestPlayer(l.host, 16) instanceof ServerPlayer q ? q : null;
		if (near != null && Dangers.has(l.r.key, "bk.gift")) RoomDays.owe(near, l.host, l.r.key, null, "happy", Rooms.with(Dangers.word(l.r.key, "bk.gift"), "{what}", g[1].equals("cake") ? "cake" : "cookies"));
		Duo.later(80, () -> {
			if (o.host == null || l.host == null) return;
			if (x != null && !x.done && x == l.prop) { Props.give(x, o.host, new Vec3(0, o.host.getBbHeight() * 0.7, 0.45)); x.dur = Life.now - x.t0 + 100; l.prop = null; }
			Life.particles(o.host, "minecraft:heart", 4); Life.gesture(o.host, "cheer", 30, -1); if (near != null && Dangers.has(o.r.key, "bk.thanks")) RoomDays.owe(near, o.host, o.r.key, "bk.thanks", "happy");
			if (Life.STATES.get(l.host) instanceof Life.S a && Life.STATES.get(o.host) instanceof Life.S b) Ties.closer(UUID.fromString(o.r.owner), a, b, 10);
		});
	}
	/** (Life, each tick) there's some put by for you, the next time you're about */
	static void saved() {
		if (Life.now % 20 != 6 || KEPT.isEmpty() || Life.server == null) return;
		KEPT.entrySet().removeIf(e -> {
			ServerPlayer p = Life.server.getPlayerList().getPlayer(e.getKey()); if (p == null || p.isSpectator()) return false; Town.House h = Town.of(e.getKey()); if (h.did.getOrDefault("baked", -1L) == Ties.today()) return true;
			for (Rooms.Live l : Rooms.LIVE.values()) {
				if (l.host == null || !l.r.key.equals(e.getValue()[0]) || !l.r.owner.equals(p.getUUID().toString()) || l.host.level() != p.level() || l.host.distanceTo(p) > 6 || l.visiting != null || !(Life.STATES.get(l.host) instanceof Life.S st) || !Duo.able(st) || Chatter.hushed(p)) continue;
				boolean cookies = e.getValue()[1].equals("cookies"); h.did.put("baked", Ties.today()); st.lookId = p.getId(); st.lookUntil = Life.now + 80; Life.gesture(l.host, "wave", 26, p.getId());
				Life.give(p, cookies ? new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COOKIE, 3) : new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CAKE));
				p.sendOverlayMessage(net.minecraft.network.chat.Component.literal(l.info().name() + " saved you " + (cookies ? "some cookies." : "a cake.")).withColor(0xFFD8A0)); if (Dangers.has(l.r.key, "bk.saved")) RoomDays.owe(p, l.host, l.r.key, "bk.saved", "happy"); Hearts.feel(st, 4); return true;
			}
			return false;
		});
	}
}
