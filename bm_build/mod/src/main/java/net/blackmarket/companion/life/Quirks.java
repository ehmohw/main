package net.blackmarket.companion.life;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Map;

/**
 * 6.3: SOMETHING TO DO WHILE IT WAITS. The owner: "all the new followers need some good idle animations. Axel seems a bit stiff", and of Axiom: "some cool idle animations of him twisting his legs and doing flips". Each of the eight has its own few, played out a beat at a time (the small movements in between are the client's: Breath).
 * A beat: when, what it does, how long, its face, a sound, a particle, what's in hand.
 */
final class Quirks {
	private Quirks() {}
	private record Beat(int at, String g, int n, String face, String sound, String dust, String prop) {}
	private static Beat b(int at, String g, int n, String face, String sound, String dust, String prop) { return new Beat(at, g, n, face, sound, dust, prop); }
	private static Beat b(int at, String g, int n, String face) { return new Beat(at, g, n, face, "", "", ""); }
	private static final Map<String, List<List<Beat>>> ALL = Map.of(
		"axiom", List.of(
			List.of(b(0, "ax_drill", 68, "happy", "block.piston.extend 0.7 0.7", "", ""), b(12, "", 0, "happy", "entity.breeze.whirl 0.5 1.4", "minecraft:electric_spark", ""), b(30, "", 0, "", "entity.breeze.whirl 0.5 1.6", "minecraft:electric_spark", ""), b(58, "", 0, "happy", "entity.iron_golem.step 0.7 0.6", "minecraft:poof", "")),
			List.of(b(0, "ax_scan", 66, "serious", "block.beacon.ambient 0.45 1.5", "", ""), b(22, "", 0, "", "block.piston.extend 0.35 1.3", "minecraft:poof", ""), b(44, "", 0, "", "block.beacon.ambient 0.45 1.75", "minecraft:poof", "")),
			List.of(b(0, "ax_hover", 64, "happy", "entity.breeze.jump 0.65 0.7", "minecraft:poof", ""), b(16, "", 0, "", "block.beacon.ambient 0.45 1.2", "", ""), b(54, "", 0, "happy", "entity.iron_golem.step 0.85 0.55", "minecraft:poof", "")),
			List.of(b(0, "ax_flip", 32, "happy", "block.piston.contract 0.8 0.5", "", ""), b(9, "", 0, "", "entity.breeze.jump 0.8 0.6", "", ""), b(24, "", 0, "", "entity.iron_golem.step 1 0.5", "minecraft:poof", "")),
			List.of(b(0, "ax_twist", 58, "happy", "block.piston.extend 0.4 0.8", "", ""), b(15, "", 0, "", "block.piston.contract 0.4 0.9", "", ""), b(26, "", 0, "", "block.piston.extend 0.4 1", "", ""), b(37, "", 0, "", "block.piston.contract 0.4 1.1", "", "")),
			List.of(b(0, "ax_turret", 70, "surprised", "block.beacon.ambient 0.5 1.4", "", ""), b(34, "", 0, "", "block.beacon.ambient 0.5 1.7", "", "")),
			List.of(b(0, "ax_stretch", 70, "sleepy", "block.iron_door.open 0.4 0.5", "", ""), b(58, "", 0, "happy", "block.chain.place 0.6 0.7", "minecraft:wax_off", "")),
			List.of(b(0, "ax_flip", 32, "happy", "block.piston.contract 0.8 0.5", "", ""), b(24, "", 0, "", "entity.iron_golem.step 1 0.5", "minecraft:poof", ""), b(34, "ax_flip", 32, "happy", "entity.breeze.jump 0.8 0.6", "", ""), b(58, "", 0, "", "entity.iron_golem.step 1 0.5", "minecraft:poof", ""), b(68, "ax_bow", 28, "happy", "block.beacon.power_select 0.5 1.6", "", ""))),
		"axel", List.of(
			List.of(b(0, "point", 24, "happy", "", "", "minecraft:orange_tulip"), b(26, "spin", 18, "happy", "block.azalea_leaves.break 0.6 1.2", "minecraft:pale_oak_leaves", ""), b(46, "bow", 24, "wink"), b(72, "laugh", 20, "happy")),
			List.of(b(0, "scribble", 26, "blush"), b(28, "wave", 26, "happy", "block.azalea_leaves.step 0.6 1.4", "", ""), b(56, "nod", 14, "serious"), b(72, "fist", 18, "happy")),
			List.of(b(0, "throw", 22, "happy", "entity.snowball.throw 0.5 1.4", "minecraft:pale_oak_leaves", "minecraft:red_mushroom"), b(26, "lookup", 24, "surprised"), b(52, "catch", 18, "happy", "entity.item.pickup 0.5 1", "", ""))),
		"emerson", List.of(
			List.of(b(0, "pray", 40, "sleepy", "block.bubble_column.upwards_ambient 0.5 1", "minecraft:bubble_pop", ""), b(44, "nod", 16, "happy")),
			List.of(b(0, "aim", 26, "serious", "item.trident.return 0.5 0.9", "", ""), b(30, "swat", 16, "serious", "entity.player.attack.sweep 0.4 0.8", "", ""), b(50, "bow", 26, "happy"))),
		"aristo", List.of(
			List.of(b(0, "swat", 14, "serious"), b(18, "spin", 18, "happy", "item.armor.equip_leather 0.7 1.1", "", ""), b(40, "bow", 24, "happy", "", "minecraft:wax_on", "")),
			List.of(b(0, "read", 60, "serious", "item.book.page_turn 0.6 1", "", ""), b(64, "laugh", 18, "happy"), b(84, "shake", 14, "serious"))),
		"vivi", List.of(
			List.of(b(0, "scribble", 40, "happy", "block.chain.place 0.4 1.8", "minecraft:wax_on", ""), b(44, "nod", 14, "happy", "block.note_block.bell 0.4 2", "", "")),
			List.of(b(0, "spin", 16, "happy", "item.elytra.flying 0.12 2", "", ""), b(20, "bow", 24, "happy"), b(48, "laugh", 24, "happy")),
			List.of(b(0, "lean", 26, "serious", "block.tripwire.click_on 0.4 1.8", "", ""), b(30, "shake", 14, "serious"), b(48, "fist", 20, "happy", "block.note_block.bell 0.4 1.6", "", ""))),
		"allie", List.of(
			List.of(b(0, "fist", 22, "serious", "block.note_block.bell 0.5 1.4", "", ""), b(24, "spin", 16, "happy"), b(42, "tumble", 24, "surprised", "entity.player.small_fall 0.6 1.3", "minecraft:poof", ""), b(70, "cheer", 26, "happy", "block.note_block.bell 0.5 1.9", "minecraft:heart", "")),
			List.of(b(0, "jacks", 60, "happy"), b(62, "flinch", 14, "hurt"), b(78, "laugh", 20, "happy")),
			List.of(b(0, "lunge", 16, "serious", "entity.player.attack.sweep 0.5 1.5", "", ""), b(18, "swat", 14, "serious", "entity.player.attack.sweep 0.5 1.7", "", ""), b(34, "hop", 14, "happy"), b(50, "wave", 24, "happy"))),
		"steve", List.of(
			List.of(b(0, "swat", 10, "happy", "block.stone.hit 0.5 1", "", "minecraft:iron_pickaxe"), b(12, "swat", 10, "", "block.stone.hit 0.5 1", "", ""), b(24, "swat", 10, "", "block.stone.break 0.6 1", "", ""), b(38, "hop", 12, "happy", "entity.item.pickup 0.4 1", "", "")),
			List.of(b(0, "hop", 11, "happy"), b(12, "hop", 11, "happy"), b(24, "hop", 11, "happy"), b(38, "bow", 10, ""), b(50, "bow", 10, ""), b(62, "nod", 14, "happy"))),
		"gameboy", List.of(
			List.of(b(0, "hop", 12, "happy", "block.note_block.bit 0.5 1.2", "", ""), b(12, "hop", 12, "happy", "block.note_block.bit 0.5 1.5", "", ""), b(24, "tumble", 22, "surprised", "block.note_block.bit 0.6 1.9", "minecraft:note", ""), b(50, "spin", 16, "happy", "block.note_block.bit 0.6 2", "minecraft:firework", "")),
			List.of(b(0, "dance_pop", 70, "happy", "block.note_block.bit 0.5 1", "minecraft:note", ""), b(20, "", 0, "", "block.note_block.bit 0.5 1.3", "minecraft:note", ""), b(40, "", 0, "", "block.note_block.bit 0.5 1.6", "minecraft:note", ""))),
		"patch", List.of(
			List.of(b(0, "shiver", 18, "surprised", "block.decorated_pot.hit 0.7 1.2", "", ""), b(20, "roll", 24, "happy", "block.amethyst_block.step 0.8 1", "minecraft:wax_on", ""), b(48, "shake", 16, "happy", "block.amethyst_block.chime 0.8 1.3", "", "")),
			List.of(b(0, "throw", 20, "happy", "entity.snowball.throw 0.6 1.2", "", "minecraft:slime_ball"), b(22, "lookup", 22, "surprised"), b(46, "flinch", 12, "hurt", "entity.slime.squish_small 0.8 1.4", "minecraft:item_slime", ""), b(60, "laugh", 24, "happy"))));

	private static boolean hasRider(Life.S st) {
		return st.f.getPassengers().stream().anyMatch(e -> !(e instanceof net.minecraft.world.entity.Interaction));
	}

	/** (Life, once a second for whoever's out) */
	static void tick(ServerPlayer p, List<Life.S> crew, boolean fight) {
		if (fight || Chatter.hushed(p)) return; boolean still = Life.now - Life.player(p).idleSince > 60;
		for (Life.S st : crew) {
			var all = ALL.get(st.r.key); if (all == null || !Life.free(st) || hasRider(st) || st.moveTo != null || !st.f.onGround() || Life.carrying(st.f) || Life.now < st.quirk || st.f.distanceTo(p) > 14 || !(st.f.level() instanceof ServerLevel lv) || Life.now < st.gestureEnds) continue; if (!still && st.f.getDeltaMovement().horizontalDistance() > .03) continue;
			if (st.quirk == 0) { st.quirk = Life.now + 200 + Rooms.rnd(300); continue; } if (Rooms.rnd(4) != 0) continue;
			play(st, all.get(Rooms.rnd(all.size()))); return;
		}
	}
	static boolean show(Life.S st) { var all = ALL.get(st.r.key); if (all == null || !Life.free(st) || hasRider(st) || Life.carrying(st.f)) return false; st.quirk = Math.max(1, st.quirk); play(st, all.get((int) (st.quirks++ % all.size()))); return true; }
	private static void play(Life.S st, List<Beat> l) {
		Beat z = l.getLast(); int n = z.at + Math.max(10, z.n); st.quirk = Life.now + n + 500 + Rooms.rnd(700); Life.begin(st, "quirk", n + 4); st.f.getNavigation().stop(); int began = st.begun; Props.Prop[] held = { null };
		for (Beat b : l) Duo.later(Math.max(1, b.at), () -> {
			if (!st.f.isAlive() || st.f.isRemoved() || !st.act.equals("quirk") || st.begun != began || hasRider(st)) return;
			if (!b.g.isEmpty()) Life.gesture(st.f, b.g, b.n, -1); if (!b.face.isEmpty()) Life.face(st.f, st.r, b.face, Math.max(20, b.n)); if (!b.dust.isEmpty()) Life.particles(st.f, b.dust, 8);
			if (!b.sound.isEmpty()) { String[] s = b.sound.split(" "); Life.at(st.f, "playsound minecraft:" + s[0] + " neutral @a[distance=..16] ~ ~ ~ " + s[1] + " " + s[2]); }
			if (!b.prop.isEmpty()) held[0] = Props.held(st.f, b.prop, b.n + 4, "", new Vec3(-.42, st.f.getBbHeight() * .62, .42), .42);
		});
	}
}
