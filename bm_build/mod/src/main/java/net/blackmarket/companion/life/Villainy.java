package net.blackmarket.companion.life;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 5.4: WHAT THE WICKED DO AT HOME. The owner: "Add unique villainous activities for the evil followers" (Temper.EVIL). Never anything against you, and nothing's ever broken: it's all talk, and pictures.
 *   Any of them: PLOT (a board, string from pin to pin, and a laugh), PUPPETS (the rest of the household, in miniature, and what's going to happen to them), TRAP (a bucket on a string, for whoever comes by. It's nearly always the one who set it), THRONE (a speech to nobody, with thunder).
 *   And one each: KillerWatt bottles sparks and whispers to them; Democratus sharpens the scythe, and writes letters he doesn't send; the Count counts; Eggbert drills his army; Batty swoops at nobody.
 * Task "ac:evil" (RoomLife), twice a day at most. Lines: evil.txt (ev.*); what the good ones say to it: ev.see.
 */
final class Villainy {
	private Villainy() {}
	private static final class On { String kind; Rooms.Live l; int t0 = Life.now; Vec3 at; float yaw; final List<Props.Prop> put = new ArrayList<>(); boolean seen, sprung; }
	private static final Map<Rooms.Live, On> ON = new HashMap<>();
	static void stopping() { for (On o : ON.values()) clear(o); ON.clear(); }
	private static void clear(On o) { for (Props.Prop q : o.put) { Props.ALL.remove(q); q.discard(); } o.put.clear(); }
	private static final Map<String, String> OWN = Map.of("kw", "sparks", "demo", "letters", "count", "coins", "eggbert", "army", "batty", "swoop");
	/** (/bmcompanion athome evil) which, next time */
	private static int next;

	private static Props.Prop put(On o, Vec3 at, String model, double size, float yaw) { Props.Prop q = Outside.prop((ServerLevel) o.l.host.level(), at, model, size); if (q != null) { o.put.add(q); q.e.setYRot(yaw); } return q; }
	private static void sound(On o, String s, double v, double p) { Life.at(o.l.host, "playsound minecraft:" + s + " neutral @a[distance=..14] ~ ~ ~ " + v + " " + p); }
	private static Vec3 front(On o, double f, double side, double up) { double a = Math.toRadians(o.yaw); return o.at.add(-Math.sin(a) * f + Math.cos(a) * side, up, Math.cos(a) * f + Math.sin(a) * side); }

	static int begin(ServerLevel lv, Rooms.Live l, Life.S st, ServerPlayer near, boolean close) {
		On o = new On(); o.l = l; o.at = l.host.position(); o.yaw = Care.facing(st); List<String> k = new ArrayList<>(List.of("plot", "puppets", "trap", "throne")); String own = OWN.get(l.r.key); if (own != null) { k.add(own); k.add(own); }
		o.kind = next > 0 ? k.get((next++ - 1) % (own == null ? 4 : 5)) : k.get(Rooms.rnd(k.size())); On was = ON.put(l, o); if (was != null) clear(was);
		Life.hold(st, o.yaw, 620); Life.face(l.host, st.r, "smirk", 600);
		switch (o.kind) {
			case "plot" -> put(o, front(o, 1.0, 0, 0), "bm:evil_board", 1, o.yaw + 180);
			case "puppets" -> { List<Rooms.Live> all = new ArrayList<>(Rooms.LIVE.values()); all.removeIf(x -> x.r.key.equals(l.r.key) || !Seat.has("doll_" + x.r.key)); java.util.Collections.shuffle(all); int n = 0; for (Rooms.Live x : all) if (n < 3) put(o, front(o, 0.95, (n++ - 1) * 0.55, 0.22), "bm:doll_" + x.r.key, 0.5, o.yaw + 180); if (n == 0) put(o, front(o, 0.95, 0, 0.22), "bm:doll_emma3d", 0.5, o.yaw + 180); }
			case "trap" -> { put(o, front(o, 1.3, 0, 2.35), "minecraft:water_bucket", 0.6, o.yaw); put(o, front(o, 1.3, 0, 0.02), "minecraft:cookie", 0.3, o.yaw); }
			case "sparks" -> { for (int i = 0; i < 3; i++) put(o, front(o, 0.9, (i - 1) * 0.4, 0), "bm:evil_jar", 0.42, o.yaw + i * 30); }
			case "coins" -> { for (int i = 0; i < 3; i++) put(o, front(o, 0.85, (i - 1) * 0.42, 0), "bm:evil_coins", 0.4 + 0.12 * (i % 2), i * 40); }
			case "army" -> { for (int i = 0; i < 6; i++) put(o, front(o, 1.0 + (i / 3) * 0.42, (i % 3 - 1) * 0.42, 0.12), "minecraft:egg", 0.34, o.yaw); }
			default -> {}
		}
		sound(o, o.kind.equals("throne") ? "block.end_portal_frame.fill" : "item.book.page_turn", 0.6, 0.7);
		return o.kind.equals("swoop") ? 300 : 560;
	}
	/** (RoomLife.during, each second) k from 1; false: that's enough wickedness */
	static boolean during(ServerLevel lv, Rooms.Live l, Life.S st, ServerPlayer near, boolean close, int k) {
		On o = ON.get(l); if (o == null) return false; var f = l.host;
		if (k == 2 && near != null && Chatter.quiet(near)) Words.say(near, f, Dangers.word(l.r.key, Dangers.has(l.r.key, "ev." + o.kind) ? "ev." + o.kind : "ev.plot"), Chatter.Kind.PACK, "", "");
		switch (o.kind) {
			case "plot" -> { if (k % 6 == 1) Life.gesture(f, "point", 40, -1); if (k % 6 == 4) Life.gesture(f, "scribble", 30, -1); if (k == 20) { Life.gesture(f, "laugh", 60, -1); sound(o, "entity.witch.celebrate", 0.5, 0.7); } }
			case "puppets" -> { if (o.put.isEmpty()) return false; int i = k / 5 % o.put.size(); Props.Prop q = o.put.get(i); if (k % 5 == 1) { Life.gesture(f, "scribble", 30, -1); tip(q, 0); sound(o, "block.wood.step", 0.5, 1.5); } if (k % 5 == 3) { tip(q, 1); sound(o, "block.wood.hit", 0.6, 1.1); Life.gesture(f, "laugh", 30, -1); } if (k == 24) for (Props.Prop x : o.put) tip(x, 0); }
			case "trap" -> {
				if (k < 10 && k % 4 == 1) Life.gesture(f, k < 5 ? "point" : "laugh", 34, -1);
				if (k == 12) { Life.gesture(f, "tilt", 40, -1); sound(o, "block.tripwire.click_on", 0.6, 1); }
				if (k == 15) { Life.letGo(st); Life.go(st, front(o, 1.3, 0, 0), 0.2, 0.5); }                                    // (nobody's come. It'll just go and see that it works)
				if (k >= 17 && !o.sprung && (f.position().distanceTo(front(o, 1.3, 0, 0)) < 0.8 || k > 20)) { o.sprung = true; Props.Prop q = o.put.get(0); if (q.e != null) { q.e.setPos(f.position().add(0, f.getBbHeight() + 1.0, 0)); q.e.getSlot(0).set(Props.stack("minecraft:bucket")); } Life.at(f, "particle minecraft:splash ~ ~1.6 ~ 0.3 0.3 0.3 0.2 60"); Life.at(f, "particle minecraft:falling_water ~ ~2.2 ~ 0.25 0.2 0.25 0 24"); sound(o, "entity.generic.splash", 0.8, 1.1); sound(o, "block.anvil.land", 0.15, 1.8); Life.gesture(f, "flinch", 16, -1); if (near != null && Chatter.quiet(near)) Duo.later(24, () -> { if (!f.isRemoved()) Words.say(near, f, Dangers.word(l.r.key, "ev.wet"), Chatter.Kind.PACK, "", "shake"); }); }
				if (o.sprung && k % 3 == 0) Life.at(f, "particle minecraft:dripping_water ~ ~1.3 ~ 0.25 0.3 0.25 0 5");
			}
			case "throne" -> { if (k % 5 == 1) Life.gesture(f, new String[] { "spread", "fist", "point", "cheer" }[k / 5 % 4], 60, -1); if (k == 8 || k == 19) { Life.at(f, "playsound minecraft:entity.lightning_bolt.thunder neutral @a[distance=..20] ~ ~10 ~ 0.7 0.8"); if (k == 19) Life.gesture(f, "laugh", 60, -1); } if (k % 2 == 0) Life.at(f, "particle minecraft:smoke ~ ~0.1 ~ 0.5 0.02 0.5 0.005 4"); }
			case "sparks" -> { if (o.put.isEmpty()) return false; Props.Prop q = o.put.get(k / 4 % o.put.size()); if (q.e != null) Life.at(q.e, "particle minecraft:electric_spark ~ ~0.3 ~ 0.08 0.1 0.08 0.02 4"); if (k % 8 == 2) Life.gesture(f, "scribble", 30, -1); if (k % 8 == 5) { Life.gesture(f, "tilt", 50, -1); sound(o, "block.beacon.ambient", 0.4, 1.9); } }
			case "letters" -> { if (k == 1) Life.gesture(f, "read", 150, -1); if (k % 4 == 2) sound(o, "item.book.page_turn", 0.5, 0.9); if (k == 13) { Life.gesture(f, "scribble", 60, -1); sound(o, "ui.cartography_table.take_result", 0.5, 0.8); } if (k == 21) { Life.gesture(f, "throw", 16, -1); sound(o, "item.book.page_turn", 0.9, 0.5); put(o, front(o, 1.2, 0.3, 0.05), "minecraft:paper", 0.2, 40); } }
			case "coins" -> { if (k % 3 == 1) { Life.gesture(f, "scribble", 20, -1); sound(o, "block.chain.place", 0.5, 1.6 + (k % 9) * 0.03); } if (k == 24) { Life.gesture(f, "laugh", 60, -1); sound(o, "entity.witch.celebrate", 0.4, 0.6); } }
			case "army" -> { if (k % 4 == 1) { Life.gesture(f, "point", 30, -1); sound(o, "block.note_block.snare", 0.7, 1); Duo.later(8, () -> sound(o, "block.note_block.snare", 0.7, 1.2)); for (Props.Prop q : o.put) if (q.e != null) { Vec3 v = q.e.position(); Duo.later(6, () -> { if (!q.e.isRemoved()) q.e.setPos(v.add(0, 0.18, 0)); }); Duo.later(10, () -> { if (!q.e.isRemoved()) q.e.setPos(v); }); } } if (k == 22 && !o.put.isEmpty()) { tip(o.put.get(4), 1); sound(o, "entity.turtle.egg_crack", 0.8, 1); Life.gesture(f, "flinch", 14, -1); } }
			case "swoop" -> { if (k % 3 == 1 && st.moveTo == null) { Life.letGo(st); Life.go(st, Rooms.spot(l), 0.5, 1.05); Life.gesture(f, "spread", 40, -1); sound(o, "entity.bat.takeoff", 0.5, 1.2); } }
			default -> {}
		}
		// (and there's usually somebody to say "really?")
		if (k == 23 && !o.seen && near != null && Chatter.quiet(near)) for (Life.S x : Life.STATES.values()) if (x != st && x.f.level() == lv && x.f.distanceTo(f) < 10 && x.lying == 0 && !Temper.evil(x.r.key) && Dangers.has(x.r.key, "ev.see")) { o.seen = Words.say(near, x.f, Ties.word(x.r.key, "ev.see", l.r.key), Chatter.Kind.PACK, "", "shake"); break; }
		return true;
	}
	private static void tip(Props.Prop q, int over) { if (q.e == null || q.e.isRemoved()) return; var d = (net.blackmarket.companion.mixin.DisplayAccess) q.e; float s = net.blackmarket.companion.mixin.DisplayAccess.bm$transformation(q.e.getEntityData()).scale().x(); d.bm$setInterpolation(4); d.bm$setInterpolationDelay(0); d.bm$setTransformation(new com.mojang.math.Transformation(new Vector3f(0, over > 0 ? -s * 0.28f : 0, 0), new Quaternionf().rotateX(over > 0 ? -1.5f : 0), new Vector3f(s, s, s), new Quaternionf())); }
	/** (Town, each second) whoever's been called off it takes it all with them */
	static void sweep() { ON.entrySet().removeIf(e -> { if (e.getKey().host != null && e.getKey().task.equals("ac:evil")) return false; clear(e.getValue()); return true; }); }
	/** (/bmcompanion athome evil) one after another */
	static void turn() { if (next == 0) next = 1; }
}
