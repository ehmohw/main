package net.blackmarket.companion.life;

import net.blackmarket.companion.body.Geom;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 3.7p: THE REAL HOLIDAYS, by the real calendar. The owner said yes to all of it.
 *   CHRISTMAS    (Dec 10 to Jan 2) a tree in the room and a wreath in an empty frame, put up by whoever lives there, and gone again after. The 24th to the 26th they get together and give each other presents (what they're given stays: a keepsake, up in their room), and each has one for you, once a year.
 *   HALLOWEEN    (Oct 20 to 31) a jack-o'-lantern; from the 25th they're in costume at home, and of an evening they go from door to door.
 *   NEW YEAR'S   (Dec 31 and Jan 1) they stay up, get together, and count down to midnight - the world's midnight, once each real day; and there are rockets.
 * All that's put up is paper (nothing worth taking), or a picture of a thing. /bmcompanion town xmas | halloween | newyear makes it that day till the server stops; offseason, no day at all; today, whatever it really is. Lines: homelife.txt (hd.*).
 */
final class Holidays {
	private Holidays() {}

	private static String forced = "";
	private static final class Deck { final List<Props.Prop> all = new ArrayList<>(); BlockPos at; Props.Prop hat; Display bone; String season = ""; int retry; }
	private static final Map<Rooms.Live, Deck> DECKS = new HashMap<>();
	private static final int FROM = 17800, MIDNIGHT = 18000;

	static void stopping() { for (Deck d : DECKS.values()) bare(d); DECKS.clear(); forced = ""; }
	static void force(String s) { forced = s; for (Rooms.Live l : Rooms.LIVE.values()) if (l.h != null) l.h.decked = l.h.decked.isEmpty() ? "" : "?"; }

	private static int date() { LocalDate d = LocalDate.now(); return d.getMonthValue() * 100 + d.getDayOfMonth(); }
	static int year() { LocalDate d = LocalDate.now(); return d.getMonthValue() == 1 ? d.getYear() - 1 : d.getYear(); }      // (January's still last year's Christmas)
	/** what's up on the walls */
	static String season() {
		if (!forced.isEmpty()) return forced.equals("newyear") ? "xmas" : forced.equals("none") ? "" : forced;
		int d = date();
		return d >= 1210 || d <= 102 ? "xmas" : d >= 1020 && d <= 1031 ? "halloween" : "";
	}
	static boolean gifts() { int d = date(); return forced.equals("xmas") || forced.isEmpty() && d >= 1224 && d <= 1226; }
	static boolean costumes() { int d = date(); return forced.equals("halloween") || forced.isEmpty() && d >= 1025 && d <= 1031; }
	static boolean eve() { int d = date(); return forced.equals("newyear") || forced.isEmpty() && (d == 1231 || d == 101); }
	private static long clock() { return Life.server.overworld().getDefaultClockTime() % 24000L; }
	/** (Town.abed) nobody goes to bed before midnight on New Year's Eve */
	static boolean up(UUID p) { return eve() && clock() < MIDNIGHT + 400 && clock() > 6000 && Town.of(p).did.getOrDefault("newyear", -1L) != LocalDate.now().toEpochDay(); }

	// ================================================================ what's put up
	private static String id() { String s = season(); return s.isEmpty() ? "" : s + year(); }
	/** (RoomLife.choose) is there anything to put up? */
	static boolean todo(Rooms.Live l) { return l.h.moved && !season().isEmpty() && !id().equals(l.h.decked) && Dangers.has(l.r.key, "hd.tree"); }
	/** (RoomLife.begin "deck") */
	static int deck(ServerLevel lv, Rooms.Live l, Life.S st, ServerPlayer near, boolean close) {
		if (!todo(l)) return 0;
		boolean x = season().equals("xmas");
		l.h.decked = id(); Rooms.dirty = true;
		Hobbies.keep(lv, l, x ? "bm:home_wreath" : new String[] { "minecraft:cobweb", "minecraft:jack_o_lantern", "minecraft:candle" }[Rooms.rnd(3)], x ? "The Wreath" : "Something Spooky", "hx", x ? "Up till January." : "Boo.");
		Life.gesture(l.host, "point", 34, -1); Life.face(l.host, st.r, "happy", 140);
		Life.particles(l.host, x ? "minecraft:snowflake" : "minecraft:smoke", 8);
		Life.at(l.host, "playsound minecraft:entity.item_frame.add_item neutral @a[distance=..12] ~ ~ ~ 0.8 1");
		if (x) { Life.at(l.host, "playsound minecraft:block.note_block.bell neutral @a[distance=..14] ~ ~ ~ 0.5 1.5"); if (close) RoomDays.owe(near, l.host, l.r.key, "hd.tree", "happy"); }
		return 100;
	}

	/** (Rooms.room, each time it's looked over) nobody walks through the tree */
	static void seen(Rooms.Live l) { for (Deck d : DECKS.values()) if (d.at != null && l.scan.stands.size() > 8) l.scan.stands.remove(d.at); }

	private static void bare(Deck d) { for (Props.Prop p : d.all) p.discard(); d.all.clear(); d.at = null; if (d.hat != null) d.hat.discard(); d.hat = null; d.bone = null; }

	/** a corner, out of the way: with walls at its back, not under the frame, and nothing standing there that anybody needs to get to */
	private static BlockPos corner(ServerLevel lv, Rooms.Live l) {
		BlockPos best = null; double bv = 1.5; BlockPos frame = new BlockPos(l.r.x, l.r.y, l.r.z);
		for (BlockPos b : l.scan.stands) {
			if (!l.scan.cells.contains(b.above()) || !lv.getBlockState(b).isAir()) continue;
			double v = 0;
			for (Direction d : Direction.Plane.HORIZONTAL) {
				var s = lv.getBlockState(b.relative(d));
				if (s.getBlock() instanceof net.minecraft.world.level.block.DoorBlock || s.getBlock() instanceof net.minecraft.world.level.block.BedBlock || s.hasBlockEntity()) v -= 3;
				else if (!l.scan.cells.contains(b.relative(d))) v += 1;
			}
			if (b.distSqr(frame) < 5) v -= 1;
			v += (b.hashCode() & 7) * 0.01;
			if (v > bv) { bv = v; best = b; }
		}
		return best;
	}

	private static Props.Prop stood(ServerLevel lv, Vec3 at, String item, float yaw, double size) {
		String s = String.format(java.util.Locale.ROOT, "%.3ff", size);
		Props.Prop p = new Props.Prop(); p.from = at; p.landed = true;
		p.e = Props.spawn(lv, at, "item_display:\"none\",transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[" + s + "," + s + "," + s + "]}");
		if (p.e == null) return null;
		p.e.snapTo(at, yaw, 0); p.e.getSlot(0).set(Props.stack(item)); Props.ALL.add(p);
		return p;
	}

	/** (Town, each second) the tree's up while it's the season and somebody's in; costumes on; and it's all taken down after */
	static void tick(MinecraftServer s) {
		String now = season();
		DECKS.entrySet().removeIf(e -> { if (Rooms.LIVE.get(e.getKey().id) == e.getKey()) return false; bare(e.getValue()); return true; });
		for (Rooms.Live l : Rooms.LIVE.values()) {
			if (l.h == null || l.scan == null || l.host == null || !(l.host.level() instanceof ServerLevel lv)) { Deck d = DECKS.remove(l); if (d != null) bare(d); continue; }
			if (!l.h.decked.isEmpty() && !l.h.decked.equals(id())) {                                      // (it's over: down it comes)
				Hobbies.drop(lv, l, "hx"); l.h.decked = ""; Rooms.dirty = true; l.scanAt = -1000;
				Deck d = DECKS.remove(l); if (d != null) bare(d);
			}
			Deck d = DECKS.computeIfAbsent(l, k -> new Deck());
			if (!now.isEmpty() && now.equals(d.season) && d.at != null && (!lv.getBlockState(d.at).isAir() || !l.scan.cells.contains(d.at))) { for (Props.Prop p : d.all) p.discard(); d.all.clear(); d.at = null; }
			if (!now.isEmpty() && !l.h.decked.isEmpty() && d.at == null && Life.now >= d.retry && DECKS.entrySet().stream().noneMatch(e -> e.getValue().at != null && l.scan.cells.contains(e.getValue().at))) {
				d.retry = Life.now + 400; d.season = now;
				BlockPos b = l.scan.stands.size() < 8 ? null : corner(lv, l);
				if (b != null) {
					d.at = b; Vec3 v = Vec3.atBottomCenterOf(b); float yaw = (b.hashCode() & 3) * 90;
					if (now.equals("xmas")) {
						double k = l.scan.cells.contains(b.above()) && l.scan.cells.contains(b.above(2)) ? 1.7 : 1.35;
						add(d, stood(lv, v.add(0, k / 2, 0), "bm:home_tree", yaw, k));
						for (int i = 0; i < 3; i++) { double a = Math.toRadians(yaw + 40 + i * 115); Vec3 q = v.add(Math.cos(a) * 0.46, 0.15, Math.sin(a) * 0.46); add(d, stood(lv, q, "bm:home_present_" + i, i * 37f, 0.3)); }
					} else add(d, stood(lv, v.add(0, 0.35, 0), "minecraft:jack_o_lantern", toward(v, Rooms.spot(l)), 0.7));
					l.scan.stands.remove(b);
				}
			}
			if (now.equals("xmas") && d.at != null && Life.now % 80 < 20 && !d.all.isEmpty()) Life.at(d.all.get(0).e, "particle minecraft:end_rod ~ ~0.1 ~ 0.25 0.4 0.25 0.002 1");
			if (costumes()) dress(lv, l, d); else if (d.hat != null) { d.hat.discard(); d.hat = null; d.bone = null; }
		}
	}
	private static void add(Deck d, Props.Prop p) { if (p != null) d.all.add(p); }
	private static float toward(Vec3 a, Vec3 b) { return Care.toward(a, b); }

	// ================================================================ costumes
	/** "witch=a witch": what it's going as */
	private static String[] as(String key) { String w = Dangers.word(key, "hd.as"); return w == null ? null : w.split("=", 2); }

	/** on its head, and drawn there by the client in the head's own pose, as a Champion's regalia is (Bodies.boneTag, ClientBodies.wear) */
	private static void dress(ServerLevel lv, Rooms.Live l, Deck d) {
		Life.S st = Life.STATES.get(l.host);
		if (st == null) return;
		if (d.hat != null && !d.hat.done && d.hat.e != null && !d.hat.e.isRemoved() && d.bone != null && !d.bone.isRemoved()) return;
		if (d.hat != null) d.hat.discard();
		d.hat = null; d.bone = null;
		String[] as = as(l.r.key);
		String role = !(st.r.j.get("bones") instanceof com.google.gson.JsonObject b) || !b.has("head") || b.get("head").isJsonNull() ? "head" : b.get("head").getAsString();
		Display.ItemDisplay head = Seat.part(l.host, role);
		float[][] boxes = head == null || as == null ? null : Geom.boxesOf(head);
		if (boxes == null || boxes.length == 0) return;
		float[] big = boxes[0]; double most = -1;
		for (float[] b : boxes) { double v = (double) (b[3] - b[0]) * (b[4] - b[1]) * (b[5] - b[2]); if (v > most) { most = v; big = b; } }
		if (big[4] - big[1] < 0.6f * Math.max(big[3] - big[0], big[5] - big[2])) {                     // (a crown or a brim: it's the lot of them that's the head)
			big = big.clone();
			for (float[] b : boxes) if ((double) (b[3] - b[0]) * (b[4] - b[1]) * (b[5] - b[2]) > most * 0.2) for (int i = 0; i < 3; i++) { big[i] = Math.min(big[i], b[i]); big[i + 3] = Math.max(big[i + 3], b[i + 3]); }
		}
		float w = Math.max(big[3] - big[0], big[5] - big[2]), h = big[4] - big[1], cx = -(big[0] + big[3]) / 2, cz = -(big[2] + big[5]) / 2, size, y;      // (the boxes are about the middle of the model; and a display's drawn half a turn round from it)
		boolean hat = as[0].equals("bm:home_witch") || as[0].equals("bm:home_santa");
		if (hat) { size = w * 1.25f; y = big[4] + size * (l.r.key.equals("kettle") ? 0.2f : 0.47f); }
		else { size = Math.max(w, h) * 1.14f; y = (big[1] + big[4]) / 2; }
		ItemStack it = Props.stack(as[0]);
		CompoundTag t = new CompoundTag(); t.putString("a", st.r.pre + role); t.putBoolean("bmwear", true);
		t.putFloat("x", cx); t.putFloat("y", y); t.putFloat("z", cz); t.putFloat("s", size);
		CustomData.set(DataComponents.CUSTOM_DATA, it, t);
		Props.Prop p = new Props.Prop(); p.from = head.position(); p.landed = true;
		// (nothing to be seen of it, till the client knows whose head it's on)
		p.e = Props.spawn(lv, head.position(), "item_display:\"none\",transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[0f,0f,0f]}");
		if (p.e == null) return;
		p.e.getSlot(0).set(it); Props.ALL.add(p);
		d.hat = p; d.bone = head; net.blackmarket.companion.body.Bodies.soon();
	}
	/** (every tick) */
	static void run() { for (Deck d : DECKS.values()) if (d.hat != null && d.hat.e != null && d.bone != null && !d.bone.isRemoved()) d.hat.e.setPos(d.bone.position()); }

	// ================================================================ the day itself
	private static boolean once(Town.House h, String what, long n) { if (h.did.getOrDefault(what, -1L) == n) return false; h.did.put(what, n); Town.touch(); return true; }

	/** (Town, every other second, with somebody at home) */
	static void day(ServerPlayer p, ServerLevel lv, List<Rooms.Live> home, Town.House h, long day, long t) {
		if (gifts() && t >= 2500 && t < 11500) {
			if (h.did.getOrDefault("gifts", -1L) != day && (forced.isEmpty() || h.did.getOrDefault("gifts", -1L) < day)) { Rooms.Live big = Town.biggest(home); if (big != null && Town.gather(lv, big, "gifts", 5)) once(h, "gifts", day); }
			for (Rooms.Live l : home) if (yours(p, l, h)) return;
		}
		if (costumes()) {
			for (Rooms.Live l : home) {
				if (!in(l, p) || h.did.getOrDefault("boo:" + l.r.key, -1L) == day || !Chatter.quiet(p) || !(Life.STATES.get(l.host) instanceof Life.S st) || st.lying != 0 || !Life.free(st)) continue;
				if (boo(p, l, st)) { once(h, "boo:" + l.r.key, day); return; }
			}
			if (t >= 10000 && t < 12700 && h.did.getOrDefault("trick:3", -1L) != day) for (Rooms.Live l : home) {
				if (h.did.getOrDefault("trickat:" + l.r.key, -1L) == day || !Town.gather(lv, l, "trick", 3)) continue;
				once(h, "trickat:" + l.r.key, day);
				for (int i = 1; i <= 3; i++) if (once(h, "trick:" + i, day)) break;
				break;
			}
		}
		if (up(p.getUUID()) && t >= 16200 && t < 17500 && Life.now >= asked) { asked = Life.now + 400; Rooms.Live big = Town.biggest(home); if (big != null) Town.gather(lv, big, "newyear", 5); }
	}
	private static int asked;
	private static boolean in(Rooms.Live l, ServerPlayer p) { return l.scan.cells.contains(p.blockPosition()) || l.scan.cells.contains(p.blockPosition().above()); }

	static boolean boo(ServerPlayer p, Rooms.Live l, Life.S st) {
		String[] as = as(l.r.key); String line = Dangers.word(l.r.key, "hd.boo");
		if (as == null || line == null || !Words.say(p, l.host, Rooms.with(line, "{costume}", as[1]), Chatter.Kind.ANSWER, "happy", "spread")) return false;
		st.lookId = p.getId(); st.lookUntil = Life.now + 100;
		return true;
	}

	/** its present to you: a small one, a real one, once a year from each */
	static boolean yours(ServerPlayer p, Rooms.Live l, Town.House h) {
		if (!in(l, p) || p.isSpectator() || h.did.getOrDefault("xyou:" + l.r.key, -1L) == year() || !l.h.moved || !Chatter.quiet(p) || !(Life.STATES.get(l.host) instanceof Life.S st) || !Life.free(st) || !l.task.isEmpty() || p.distanceTo(l.host) > 7) return false;
		String[] what = Rooms.treat(l.r.key);
		if (what == null || !Words.say(p, l.host, Dangers.word(l.r.key, "hd.you"), Chatter.Kind.ANSWER, "happy", "")) return false;
		once(h, "xyou:" + l.r.key, year());
		st.lookId = p.getId(); st.lookUntil = Life.now + 160;
		Life.begin(st, "room", 80);
		Duo.later(1, () -> { if (l.host == st.f && !p.isRemoved() && !Care.holds(st, "dish", "bm:home_present_" + Rooms.rnd(3), Care.toward(l.host.position(), p.position()), 70)) RoomLife.hold(l, "bm:home_present_" + Rooms.rnd(3), 70, "", false); });
		Duo.later(70, () -> {
			if (p.isRemoved()) return;
			for (int i = 0, n = 1 + Rooms.rnd(Integer.parseInt(what[1])); i < n; i++) {
				if (what[0].startsWith("bm:")) { Life.at(p, "loot give @s loot bm:items/" + what[0].substring(3)); continue; }
				ItemStack it = new ItemStack(BuiltInRegistries.ITEM.getOptional(Identifier.withDefaultNamespace(what[0])).orElse(Items.COOKIE));
				if (!p.getInventory().add(it)) Life.give(p, it);
			}
			Life.at(p, "playsound minecraft:item.bundle.drop_contents neutral @s ~ ~ ~ 0.9 1.1"); Life.at(p, "playsound minecraft:block.note_block.bell neutral @s ~ ~ ~ 0.5 1.8");
			if (l.host != null) { Speech.note(p, l.host, Component.literal("a present, from " + Ties.name(l.r.key)).withColor(0xFFB0B0)); Life.particles(l.host, "minecraft:heart", 3); }
			if (l.host != null && Life.STATES.get(l.host) == st && st.act.equals("room") && l.task.isEmpty()) Life.end(st);
		});
		return true;
	}

	// ================================================================ together (RoomLife.Party)
	/** (RoomLife.run) somebody's turn to give: who to other, and what they're given goes up in their room */
	static void give(ServerLevel lv, RoomLife.Party p, Rooms.Live who, Rooms.Live other, ServerPlayer near) {
		RoomLife.hold(who, "bm:home_present_" + (p.step % 3), 200, "", false);
		Props.Prop x = who.prop;
		Life.gesture(who.host, "spread", 30, other.host.getId());
		if (near != null) Words.say(near, who.host, Ties.word(who.r.key, "hd.gift", other.r.key), Chatter.Kind.PACK, "happy", "");
		Duo.later(80, () -> {
			if (other.host == null || who.host == null || x == null || x.done) return;
			Props.give(x, other.host, new Vec3(0, other.host.getBbHeight() * 0.7, 0.45)); x.dur = Life.now - x.t0 + 70;
			Life.at(other.host, "playsound minecraft:item.bundle.insert neutral @a[distance=..12] ~ ~ ~ 0.9 1");
			if (Life.STATES.get(other.host) instanceof Life.S o) { Life.gesture(other.host, "cheer", 34, who.host.getId()); Life.face(other.host, o.r, "happy", 160); if (Life.STATES.get(who.host) instanceof Life.S w) Ties.closer(UUID.fromString(p.host.r.owner), w, o, 8); }
			Life.particles(other.host, "minecraft:happy_villager", 6);
			if (near != null && !near.isRemoved()) Words.say(near, other.host, Ties.word(other.r.key, "hd.ta", who.r.key), Chatter.Kind.PACK, "happy", "");
			Town.House h = Town.of(UUID.fromString(other.r.owner));
			if (h.did.getOrDefault("xgot:" + other.r.key, -1L) == year()) return;                          // (one a year goes up on the wall)
			String look = Rooms.wish(other.r.key);
			if (look != null && other.scan != null && Hobbies.keep(lv, other, "minecraft:" + look, "From " + Ties.name(who.r.key) + ", Christmas " + year(), "x" + year(), "Unwrapped very carefully, and kept.")) once(h, "xgot:" + other.r.key, year());
		});
	}

	/** (RoomLife.run, each second) waiting for midnight. False: it's gone by, or somebody slept through it */
	static boolean countdown(ServerLevel lv, RoomLife.Party p, ServerPlayer near) {
		long t = clock(); UUID id = UUID.fromString(p.host.r.owner);
		if (p.won) return Life.now < p.next;
		if (t < 12000 || t > MIDNIGHT + 300) return false;
		p.until = Life.now + 400;
		if (t < FROM) return true;
		if (t < MIDNIGHT) {
			int n = (int) ((MIDNIGHT - t + 19) / 20);
			if (n > 10 || n == p.step - 100) return true;
			p.step = 100 + n;
			if (near != null) near.sendOverlayMessage(Component.literal(n + "...").withColor(0xFFE066).withStyle(s -> s.withBold(true)));
			Life.at(p.host.host, "playsound minecraft:block.note_block.pling neutral @a[distance=..20] ~ ~ ~ 0.7 " + (n <= 3 ? "1.4" : "1.0"));
			for (Rooms.Live l : p.who) if ((n + l.r.key.hashCode()) % 2 == 0) Life.gesture(l.host, "hop", 16, -1);
			return true;
		}
		p.won = true; p.next = Life.now + 360;
		once(Town.of(id), "newyear", LocalDate.now().toEpochDay());
		if (near != null) near.sendOverlayMessage(Component.literal("Happy New Year!").withColor(0xFFE066).withStyle(s -> s.withBold(true)));
		int i = 0;
		for (Rooms.Live l : p.who) {
			if (!(Life.STATES.get(l.host) instanceof Life.S st)) continue;
			Life.gesture(l.host, "cheer", 60, -1); Life.face(l.host, st.r, "happy", 300); Life.particles(l.host, "minecraft:firework", 12);
			Ties.feel(id, l.r.key, "buzz", "New Year's Eve", 9000);
			if (near != null && i++ < 4) { final int k = i; Duo.later(10 + k * 50, () -> { if (l.host != null && !near.isRemoved()) Words.say(near, l.host, Dangers.word(l.r.key, "hd.year"), Chatter.Kind.PACK, "happy", ""); }); }
		}
		Life.at(p.host.host, "playsound minecraft:block.bell.use neutral @a[distance=..30] ~ ~ ~ 1 1.2");
		BlockPos c = p.host.host.blockPosition(); int top = lv.getHeight(Heightmap.Types.MOTION_BLOCKING, c.getX(), c.getZ());
		int[] colors = { 0xFFD84A, 0xE8453C, 0x57B65A, 0x3F8FE0, 0xE58FAE, 0xF4F1EA };
		if (lv.dimensionType().hasSkyLight()) for (int k = 0; k < 7; k++) {
			int kk = k; double x = c.getX() + 0.5 + Rooms.rnd(13) - 6, z = c.getZ() + 0.5 + Rooms.rnd(13) - 6;
			Duo.later(6 + k * 22, () -> { if (p.host.host != null) Life.at(p.host.host, String.format(java.util.Locale.ROOT, "summon minecraft:firework_rocket %.1f %d %.1f {LifeTime:%d,FireworksItem:{id:\"minecraft:firework_rocket\",count:1,components:{\"minecraft:fireworks\":{flight_duration:2b,explosions:[{shape:\"%s\",colors:[I;%d,%d],has_twinkle:true}]}}}}",
				x, top + 2, z, 24 + Rooms.rnd(8), kk % 3 == 0 ? "large_ball" : kk % 3 == 1 ? "star" : "burst", colors[kk % 6], colors[(kk + 2) % 6])); });
		}
		return true;
	}
}
