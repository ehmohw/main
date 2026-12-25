package net.blackmarket.companion.life;

import net.blackmarket.companion.body.Bodies;
import net.blackmarket.companion.mixin.ItemDisplayAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.block.entity.ShelfBlockEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * [feet] WHAT ELSE THEY WEAR. The owner: "Add sandals and flip flops for followers that have shoe rack interactions. Right-clicking their shoe rack with leather unlocks both options for that follower. They can wear them as a follower, but only if
 * the shelf is up in their room with the option unlocked. You cannot activate it from the UI anywhere. And it is disabled with the admin command"; "Also add slippers as an option!"; "A follower that can interact with a shoe rack may just take
 * their shoes off and keep socks on. Or they may put on fuzzy socks, white socks, pink socks, etc. It can also match the holiday. Or the biome temp"; and "Give Ava a slightly more casual outfit that she can change into for home life".
 *   SHOES   which pair it's in is its own choice, a new one each day it's at home; the rack (life/RoomShoes) has to be up, wherever it is itself.
 *   SOCKS   Emma and Celi have some on in their shoes, and keep them on when those come off; Ava and Queen Pearl don't. On, off and a change of them are each something they sit down to do (ShoePose.socks). What comes off is on the floor till
 *           it's put away, "in the chest": nothing's ever in there.
 *   AVA     her day clothes, at home; and out with you, unless you've asked her not to (her frame's page).
 */
public final class Footwear {
	private Footwear() {}

	// ================================================================ which pair
	static final String[] KINDS = { "sandal", "flip", "slipper", "lace" };
	/** "": its own shoes */
	/** (the Keeper) has she her feet down at home? With a rack in there, most days; or as you've said on her frame's page */
	static boolean casual(Rooms.Live l, boolean rack) { String m = Rooms.wear(l.r.owner, l.r.key); return m.equals("on") || m.isEmpty() && rack && Math.floorMod(Ties.today() * 7 + l.r.owner.hashCode(), 10L) < 7; }
	static String kind(String who, String key) {
		if (RoomShoes.disabled() || who == null || !RoomShoes.data.open.contains(who + "|" + key) || !RoomShoes.data.up.contains(who + "|" + key)) return "";
		return RoomShoes.data.worn.getOrDefault(who + "|" + key, "");
	}
	static String kind(String who, String key, String leg) { String k = kind(who, key); return !k.isEmpty() && Seat.has(k + "_" + leg) ? k : ""; }
	/** the pair by itself, for the leg it's off (indoors: with no sock in it) */
	static String off(String who, String key, String leg, boolean indoors) {
		String k = kind(who, key, leg);
		return !k.isEmpty() ? k + "off_" + leg : indoors && Seat.has("shoeonly_" + leg) ? "shoeonly_" + leg : "shoe_" + leg;
	}
	/** (RoomShoes.first) off calling on somebody: which pair? The owner: "Followers will choose one of the 3 pairs to wear when visiting someone" */
	static void visiting(Rooms.Live l) { Day d = of(l); if (d.picked || !RoomShoes.data.open.contains(l.r.owner + "|" + l.r.key)) return; d.picked = true; choose(l.r.owner + "|" + l.r.key, true); Barefoot.reshoe(l.host); }
	private static void choose(String id) { choose(id, false); }
	static void choose(String id, boolean call) {
		List<String> k = new ArrayList<>(List.of("", "sandal", "sandal", "flip", "flip", "slipper", "slipper"));
		if (RoomShoes.data.lace.contains(id)) { k.add("lace"); k.add("lace"); }
		String was = RoomShoes.data.worn.getOrDefault(id, ""); if (id.endsWith("|keeper")) { k.add(""); k.add(""); k.add(""); }      // (she's none of her own: her feet as they are, or socks)
		k.removeIf(x -> x.equals(was) && !call || call && x.equals("slipper") || Rack.away(id, x));
		RoomShoes.data.worn.put(id, k.isEmpty() ? "" : k.get(Rooms.rnd(k.size()))); RoomShoes.dirty = true;
	}

	static String who(Life.S st) {
		for (Rooms.Live l : Rooms.LIVE.values()) if (l.host == st.f) return l.r.owner;
		return st.owner == null ? null : st.owner.getUUID().toString();
	}
	private static boolean home(TamableAnimal f) { for (Rooms.Live l : Rooms.LIVE.values()) if (l.host == f) return true; return false; }

	/** a leg as it should be with its shoes on: its own, or the pair it's in */
	static void leg(Display.ItemDisplay d, String who, String key, int foot) { leg(d, who, key, foot, null); }
	static void leg(Display.ItemDisplay d, String who, String key, int foot, TamableAnimal f) {
		String m = Seat.plain(d), k = kind(who, key, m);
		if (k.isEmpty()) { Seat.wear(d, m); return; }
		int c = RoomShoes.polish(who, key);
		ItemStack it = Seat.as(d, k + "_" + m); var was = it.getOrDefault(DataComponents.CUSTOM_MODEL_DATA, CustomModelData.EMPTY);
		it.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(
			Barefoot.floats(was.floats(), RoomShoes.length(who, key), 0, 0, 0, RoomShoes.finish(who, key), RoomShoes.jewel(who, key), 0),
			List.of(RoomShoes.gold(who, key), RoomShoes.bell(who, key), HypnoFeet.dangling(f)),
			was.strings(),
			c == 0 ? List.of() : List.of(c, RoomShoes.second(who, key, c))));
		set(d, it);
	}
	private static void set(Display.ItemDisplay d, ItemStack it) { var a = (ItemDisplayAccess) d; if (!ItemStack.isSameItemSameComponents(a.bm$item(), it)) a.bm$set(it); }

	// ================================================================ socks
	/** model: sock, stripe, fuzzy or long. a, b: the sock, and its cuff, heel, toe and stripes */
	record Sock(String model, int a, int b, String name) {}
	private static final List<Sock> PLAIN = List.of(new Sock("sock", 0xF6F6F2, 0xF6F6F2, "white socks"), new Sock("sock", 0xFF9CCB, 0xFFFFFF, "pink socks"), new Sock("sock", 0x8CC8F5, 0xFFFFFF, "sky blue socks"), new Sock("sock", 0xC3A5EA, 0xF3E9FF, "lavender socks"),
		new Sock("sock", 0xFFDD66, 0xFFF6D0, "yellow socks"), new Sock("sock", 0xA8E6C4, 0xFFFFFF, "mint socks"), new Sock("sock", 0x2F4C7A, 0xE8D9B0, "navy socks"), new Sock("sock", 0x5A5F69, 0xD8DCE2, "gray socks"), new Sock("sock", 0xF3E6CF, 0xC98F6A, "cream socks"),
		new Sock("stripe", 0xFFFFFF, 0xFF7FB8, "pink striped socks"), new Sock("stripe", 0xF6F6F2, 0x3F6FB5, "blue striped socks"), new Sock("stripe", 0x7E58C2, 0xFFD95A, "purple and yellow striped socks"), new Sock("stripe", 0xFF9A7A, 0xFFF1E2, "coral striped socks"));
	private static final List<Sock> WARM = List.of(new Sock("fuzzy", 0xFFB3D9, 0xFFFFFF, "fuzzy pink socks"), new Sock("fuzzy", 0xFAF0DE, 0xE3C9A6, "fuzzy cream socks"), new Sock("fuzzy", 0xBFE1F7, 0xFFFFFF, "fuzzy ice-blue socks"), new Sock("fuzzy", 0xCDB6F0, 0xFFFFFF, "fuzzy lilac socks"), new Sock("fuzzy", 0xB5E8CF, 0xFFFFFF, "fuzzy mint socks"));
	private static final Map<String, List<Sock>> SEASON = Map.of(
		"xmas", List.of(new Sock("stripe", 0xFFFFFF, 0xD0252C, "candy-cane socks"), new Sock("stripe", 0x2E8B45, 0xD0252C, "red and green socks"), new Sock("fuzzy", 0xD0252C, 0xFFFFFF, "fuzzy Santa socks"), new Sock("sock", 0x2E8B45, 0xF2C84B, "Christmas-tree socks")),
		"halloween", List.of(new Sock("stripe", 0x24202B, 0xF28A1E, "pumpkin-striped socks"), new Sock("stripe", 0x7B3FB5, 0x24202B, "witchy socks"), new Sock("fuzzy", 0xF28A1E, 0x24202B, "fuzzy pumpkin socks")),
		"thanks", List.of(new Sock("stripe", 0xE0762A, 0x8E2F2A, "harvest-striped socks"), new Sock("sock", 0x8E2F2A, 0xF2C84B, "cranberry socks"), new Sock("fuzzy", 0xF0A040, 0xFFF1E2, "fuzzy pumpkin-pie socks")),
		"easter", List.of(new Sock("stripe", 0xFFB7DC, 0xFFEE8C, "pink and yellow Easter socks"), new Sock("stripe", 0xBCEBD0, 0xCBB2F2, "Easter-egg socks"), new Sock("fuzzy", 0xFFF1A0, 0xFFFFFF, "fuzzy chick socks")));
	private static final List<Sock> STIRRUP = List.of(
		new Sock("stirrup", 0xFFB8D8, 0xFFF4F8, "pink stirrup lounge socks"),
		new Sock("stirrup", 0xB8DCFA, 0xFFFFFF, "sky stirrup lounge socks"),
		new Sock("stirrup", 0xD2B8F4, 0xFAF0FF, "lavender stirrup lounge socks"),
		new Sock("stirrup", 0xFAF0DE, 0xE6CCA8, "cream stirrup lounge socks"));
	/** what each takes to: words in a pair's name */
	private static final Map<String, List<String>> TASTE = Map.of("emma", List.of("pink", "yellow", "purple", "sky"), "celi", List.of("blue", "white", "gray", "ice"), "ava", List.of("cream", "lavender", "navy", "mint"), "pearlq", List.of("coral", "white", "pink", "cream"));
	/** in its shoes already, from what you can see of them: Emma's go to her knee */
	static Sock under(String key, String leg) { return key.equals("emma") ? Seat.has("long_" + leg) ? new Sock("long", 0xF6F6F2, 0xF6F6F2, "long white socks") : PLAIN.get(0) : key.equals("celi") ? new Sock("sock", 0xF6F6F2, 0x8CC8F5, "white and blue socks") : null; }

	private static float heat(ServerLevel lv, BlockPos b) { return lv.getBiome(b).value().getBaseTemperature(); }
	private static Sock pick(ServerLevel lv, Rooms.Live l, Sock on) {
		String season = Holidays.season(l); float heat = heat(lv, l.host.blockPosition()); List<Sock> from = new ArrayList<>();
		if (SEASON.containsKey(season) && Life.chance(0.6)) from.addAll(SEASON.get(season));
		else if (Life.chance(heat < 0.3 || lv.isRaining() ? 0.75 : heat > 1.2 ? 0.05 : 0.25)) from.addAll(WARM);
		else from.addAll(PLAIN);
		from.remove(on);
		List<Sock> like = new ArrayList<>(from); like.removeIf(s -> TASTE.getOrDefault(l.r.key, List.of()).stream().noneMatch(s.name::contains));
		if (!like.isEmpty() && Life.chance(0.65)) from = like;
		return from.get(Rooms.rnd(from.size()));
	}

	// ---- the owner: "Socks can actually get dirty if worn for too long. The follower will change into a new pair or take them off. Track which pair they wear, and have it take a day or two"; "a couple of levels of progression"
	/** kept with the world: which pair, and since when, by the world's time */
	static final class Pair { String model, name; int a, b; long since; }
	private static final int[] GRIME = { 14000, 30000, 54000 };
	/** 0 clean, 1 dusty, 2 dirty, 3 a disgrace */
	static int grime(String who, String key) {
		Pair p = RoomShoes.data.socks.get(who + "|" + key);
		if (p == null) return 0;
		long t = RoomShoes.time() - p.since, more = Math.floorMod(p.since * 31 + p.name.hashCode(), 9000L);      // (some last a bit longer than others)
		int g = 0; while (g < GRIME.length && t > GRIME[g] + more) g++;
		return g;
	}
	/** these are on, now. The same pair as it had on: as dirty as they were */
	static void wears(String who, String key, Sock s) {
		String id = who + "|" + key; Pair p = RoomShoes.data.socks.get(id);
		if (s == null) { if (p != null) { RoomShoes.data.socks.remove(id); RoomShoes.dirty = true; } return; }
		if (p != null && p.name.equals(s.name)) return;
		p = new Pair(); p.model = s.model; p.name = s.name; p.a = s.a; p.b = s.b; p.since = RoomShoes.time(); RoomShoes.data.socks.put(id, p); RoomShoes.dirty = true;
	}
	/** (Barefoot, dressing it again) the pair it was in */
	static Sock kept(String who, String key) { Pair p = RoomShoes.data.socks.get(who + "|" + key); return p == null ? null : new Sock(p.model, p.a, p.b, p.name); }
	/** (/bmcompanion town dirty) a day older */
	static boolean older(Rooms.Live l) { Pair p = RoomShoes.data.socks.get(l.r.owner + "|" + l.r.key); if (p == null) return false; p.since -= 20000; RoomShoes.dirty = true; of(l).next = Math.max(of(l).next, Life.now + 200); if (l.host != null) Barefoot.redress(l.host); return true; }
	private static List<Float> dirt(List<Float> was, int g) { Float[] f = new Float[12]; for (int i = 0; i < 12; i++) f[i] = i < 11 && i < was.size() ? was.get(i) : 0f; f[11] = (float) g; return List.of(f); }

	static void dress(Display.ItemDisplay d, String m, Sock s, int grime) {
		ItemStack it = Seat.as(d, s.model + "_" + m); var was = it.getOrDefault(DataComponents.CUSTOM_MODEL_DATA, CustomModelData.EMPTY);
		it.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(dirt(was.floats(), grime), was.flags(), was.strings(), List.of(s.a, s.b))); set(d, it);
	}
	/** one of them, off */
	static ItemStack item(Sock s, int grime) { ItemStack it = Props.stack("bm:" + s.model + "down_legr"); it.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(dirt(List.of(), grime), List.of(), List.of(), List.of(s.a, s.b))); return it; }

	/** what it means to have on its feet today (want: null, nothing), and when it'll see to it */
	private static final class Day { long day = -1; Sock want; int next, tidy; boolean begun, company, seen, stale, dog, picked, shoes; ItemStack thing; String put; TamableAnimal fed; int stage, began, bent; Props.Prop[] old; String spare, given; Rack.Place to; Sock got; int gotGrime, asked = -1; float yaw; int step; }
	private static final Map<Rooms.Live, Day> DAYS = new WeakHashMap<>();
	private static Day of(Rooms.Live l) { return DAYS.computeIfAbsent(l, x -> new Day()); }
	/** (RoomShoes) its shoes have just come off */
	static void loose(Rooms.Live l) { Day d = of(l); d.picked = false;
		 if (d.begun) return; d.next = Life.now + 100 + Rooms.rnd(260); }
	/** (RoomShoes.cold) that floor! */
	static void chilled(Rooms.Live l) { Day d = of(l); d.want = WARM.get(Rooms.rnd(WARM.size())); d.next = Life.now + 200; }
	/** (/bmcompanion town socks) */
	static boolean change(ServerLevel lv, Rooms.Live l) { if (l.host == null || !Barefoot.goes(l.r.key) || !Barefoot.off(l.host)) return false; Day d = of(l); Sock on = Barefoot.sock(l.host); d.day = Ties.today(); d.want = on != null && Life.chance(0.4) ? null : pick(lv, l, on); d.next = 0; l.nextAct = 0; return true; }
	/** (Tidy) the broom's been round: those are its own to pick up, next */
	static void soon(Rooms.Live l) { of(l).tidy = Life.now + 40; }
	static boolean tidies(Rooms.Live l) { if (l.host == null || Barefoot.dropped(l.host) == null) return false; of(l).tidy = 0; return true; }

	/** (RoomShoes.live) you gave it a pair, or asked for them off, and it hasn't yet */
	static boolean asked(ServerLevel lv, Rooms.Live l, Life.S st, ServerPlayer near) {
		if (st.lying != 0 || !Barefoot.goes(l.r.key) || !(DAYS.get(l) instanceof Day d) || Life.now >= d.asked || Life.now < d.next) return false;
		Sock on = Barefoot.sock(l.host); return !java.util.Objects.equals(d.want, on) && begin(lv, l, st, near, d, on);
	}
	/** (RoomShoes.live, with its shoes off) true: it's off to see to its socks */
	static boolean live(ServerLevel lv, Rooms.Live l, Life.S st, ServerPlayer near) {
		if (!Barefoot.goes(l.r.key)) return false;
		Day d = of(l); TamableAnimal f = l.host; Sock on = Barefoot.sock(f);
		today(lv, l, d, on);
		if (Life.now < d.asked && Life.now >= d.next && !java.util.Objects.equals(d.want, on)) return begin(lv, l, st, near, d, on);      // (you've asked: that, before anything)
		if (on != null && on.equals(d.want) && grime(l.r.owner, l.r.key) >= 2 && Life.now >= d.next && near.distanceTo(f) < 24) {       // (phew)
			d.want = Life.chance(0.3) ? null : pick(lv, l, on); d.next = Life.now + 60; d.stale = true;
			Life.face(f, st.r, "worried", 80); if (Chatter.quiet(near)) Words.say(near, f, Barefoot.word(l.r.key, "sh.dirty"), Chatter.Kind.REACT, "", "");
		}
		Vec3 left = Barefoot.dropped(f);
		if (left != null && !d.company && Town.expecting(l)) { d.company = true; if (Life.chance(0.6)) d.tidy = 0; }      // (somebody's coming! Up off the floor with those. Or not)
		if (Rack.sees(lv, l, st) || Laundry.day(lv, l, st)) return true;
		if (left == null) d.company = d.seen = d.dog = false;
		if (left != null && !d.dog && near.distanceTo(f) < 14) { d.dog = true; if (SockRun.maybe(lv, l, st, near)) return true; }      // (once for each pair)
		if (left != null && Life.now >= d.next && !java.util.Objects.equals(d.want, on) && !java.util.Objects.equals(d.want, Barefoot.fell(f))) d.tidy = 0;      // (those up first, before there are any more)
		if (left != null && Life.now > d.tidy) {                                                      // (somebody has to pick those up)
			if (near.distanceTo(f) > 28) return false;
			d.step = 0; Rooms.task(l, st, "ft:tidy", null, null, 400); Life.go(st, left, 0.7, 0.65); return true;
		}
		return Life.now >= d.next && !java.util.Objects.equals(d.want, on) && begin(lv, l, st, near, d, on);
	}
	/** (RoomShoes.live) shod or not: there are socks of its own on the floor, and it's time they weren't. (The owner: "the socks stay on the floor until washed or moved by the follower") */
	static boolean tidyUp(Rooms.Live l, Life.S st, ServerPlayer near) {
		Day d = of(l); Vec3 left = Barefoot.dropped(l.host);
		if (left == null || Life.now <= d.tidy || near.distanceTo(l.host) > 28) return false;
		d.step = 0; Rooms.task(l, st, "ft:tidy", null, null, 400); Life.go(st, left, 0.7, 0.65); return true;
	}
	/** what it's to be, today */
	private static void today(ServerLevel lv, Rooms.Live l, Day d, Sock on) {
		TamableAnimal f = l.host;
		if (d.day != Ties.today() && Life.now < d.asked) d.day = Ties.today();                    // (you've had a say in it today)
		if (d.day != Ties.today()) {
			boolean first = d.day < 0; d.day = Ties.today(); if (d.next < Life.now) d.next = Life.now + 200 + Rooms.rnd(600);
			float heat = heat(lv, f.blockPosition()); double socks = heat < 0.3 ? 0.85 : heat > 1.2 ? 0.2 : 0.55;
			int hb = RoomShoes.hypnoBare(l.r.owner, l.r.key);
			if (hb > 0) socks = Math.max(0.04, socks - hb * 0.14);   // "Barefoot & Hypnotized..." channel makes them prefer bare feet over socks!
			int g = grime(l.r.owner, l.r.key);
			d.want = hb >= 3 ? null : on != null && g < 2 && Life.chance(first ? 0.75 : g == 0 ? 0.6 : 0.35) ? on : !Life.chance(socks) ? null : pick(lv, l, on);
			String id = l.r.owner + "|" + l.r.key; if (l.r.key.equals("keeper") && !RoomShoes.data.open.contains(id)) d.want = null;      // (hers come with the leather)
			if (!first && RoomShoes.data.open.contains(id)) { choose(id); Barefoot.reshoe(f); }                       // (and another pair, on the rack for when it goes out)
		}
	}
	/** (Barefoot: its shoes are off, and it's still sat there) going barefoot? Then those come off next, before it gets up. The owner: "it's possible for Emma to continue sitting to take off her socks after her shoes should she decide to go barefoot" */
	static boolean straight(ServerLevel lv, TamableAnimal f, float yaw) {
		for (Rooms.Live l : Rooms.LIVE.values()) if (l.host == f && l.visiting == null) {
			Sock on = Barefoot.sock(f); Day d = of(l); boolean asked = Life.now < d.asked;           // (3.8b: the pair you gave it goes on there and then)
			if (on == null && !(asked && d.want != null)) return false;
			today(lv, l, d, on);
			if (d.want != null && !asked || java.util.Objects.equals(d.want, on) || !Barefoot.socks(f, d.want, yaw, true)) return false;
			d.begun = true; d.yaw = yaw; RoomShoes.used(lv, l); l.task = "ft:socks"; l.taskUntil = Life.now + 300; return true;
		}
		return false;
	}
	/** (Rooms.visit) o's calling on l, and there are l's socks. Said once, and then they're picked up */
	static void noticed(Rooms.Live o, Rooms.Live l, ServerPlayer near) {
		if (l.host == null || o.host == null || !(Barefoot.dropped(l.host) instanceof Vec3 at) || near == null || near.distanceTo(o.host) > 14 || !Chatter.quiet(near)) return;
		Day d = of(l);
		if (d.seen || !Life.chance(0.12)) return;
		if (!Words.say(near, o.host, Ties.word(o.r.key, "sk.see", l.r.key), Chatter.Kind.PACK, "", "")) return;
		d.seen = true; d.tidy = Life.now + 160; o.host.getLookControl().setLookAt(at);
		if (Life.STATES.get(l.host) instanceof Life.S st) Life.face(l.host, st.r, "blush", 120);
	}
	private static boolean begin(ServerLevel lv, Rooms.Live l, Life.S st, ServerPlayer near, Day d, Sock on) {
		float[] yaw = new float[1]; Vec3 to = near.distanceTo(l.host) > 28 ? null : RoomShoes.room(l, yaw);
		if (to == null) { Barefoot.sockNow(l.host, d.want); return false; }
		d.yaw = yaw[0]; d.begun = false; Rooms.task(l, st, "ft:socks", null, to, 240); return true;
	}
	/** (Rack.handed) that pair, now. Shoes off: it sits down with them where it is. Some others on: off with those first, and then these. Out with you: it changes on the spot */
	static void puton(Life.S st, String who, String kind) {
		TamableAnimal f = st.f; String id = who + "|" + st.r.key;
		if (st.r.key.equals("keeper")) { quick(st, id, kind); return; }
		for (Rooms.Live l : Rooms.LIVE.values()) if (l.host == f && l.visiting == null && RoomLife.party(l) == null && st.lying == 0 && f.level() instanceof ServerLevel) {
			Day d = of(l); d.picked = true;
			if (d.put == null && !Barefoot.off(f) && !Barefoot.posed(f) && kind.equals(kind(who, st.r.key))) return;
			drop(l, d); d.put = kind; d.given = id + "|" + kind; SPARE.add(d.given); d.stage = 0; d.began = Life.now; d.fed = f;                                 // (another pair, before it's done with the last: those, then)
			if (!Barefoot.posed(f)) take(l, st);
			return;
		}
		quick(st, id, kind);
	}
	private static void quick(Life.S st, String id, String kind) {
		TamableAnimal f = st.f;
		RoomShoes.data.worn.put(id, kind); RoomShoes.dirty = true; if (Barefoot.off(f) && !st.r.key.equals("keeper")) Barefoot.leave(f, true);
		if (!Life.busy(st) && st.lying == 0) Life.gesture(f, "spin", 24, -1);
		Life.at(f, "playsound minecraft:item.armor.equip_leather neutral @a[distance=..14] ~ ~ ~ 0.8 1.2"); Life.particles(f, "minecraft:cloud", 4);
	}
	private static void take(Rooms.Live l, Life.S st) { if (!l.task.isEmpty()) Rooms.stop(l); Rooms.task(l, st, "ft:hand", null, null, 1200); st.moveTo = null; st.moveToE = null; l.host.getNavigation().stop(); }
	/** its last pair, off, and not on the rack yet (id|kind): nobody's to see it in two places */
	private static final Set<String> SPARE = new HashSet<>();
	static boolean spare(String full) { return SPARE.contains(full); }
	private static void drop(Rooms.Live l, Day d) { if (d.given != null) SPARE.remove(d.given); d.given = null; if (d.old != null) for (Props.Prop p : d.old) if (p != null) p.discard(); if (d.spare != null && d.stage == 5) empty(l); d.old = null; if (d.spare != null) SPARE.remove(d.spare); d.spare = null; d.to = null; }
	/** (Rooms) nothing else comes into it till it's got them on */
	static boolean handing(Rooms.Live l) { return DAYS.get(l) instanceof Day d && d.put != null; }
	/**
	 * (Barefoot.tick, every tick) the pair you gave it: those off, its socks changed if they're for the one kind and not the other, and yours on, all in the one spot and one thing straight after another. The owner: "handing over new shoes seems to be
	 * buggy. Celi interrupted the action, left her shoes, put on socks, then came back on put on the boots": they were three things to do, with a rest after each, and off it went in between
	 */
	static void hands() {
		for (Rooms.Live l : List.copyOf(Rooms.LIVE.values())) {
			if (!(DAYS.get(l) instanceof Day d) || d.put == null) continue;
			String who = l.r.owner, id = who + "|" + l.r.key; TamableAnimal f = l.host;
			Life.S st = f == null ? null : Life.STATES.get(f);
			if (st == null || f != d.fed || f.isRemoved() || l.visiting != null || !(f.level() instanceof ServerLevel lv)) { drop(l, d); RoomShoes.data.worn.put(id, d.put); RoomShoes.dirty = true; d.put = null; if (l.task.equals("ft:hand")) Rooms.stop(l); continue; }      // (away with you, or changed for its other body: it has them on there)
			if (Life.now - d.began > 1700 || st.lying != 0 || RoomLife.party(l) != null) { String k = d.put; d.put = null; quick(st, id, k); over(l, d); continue; }
			if (Barefoot.posed(f)) continue;
			if (!l.task.equals("ft:hand")) take(l, st);
			switch (d.stage) {
				case 0 -> {                                                                            // (what it has on: off, here)
					if (!Barefoot.off(f)) {
						boolean sat = false; for (int k = 0; k < 8 && !sat; k++) sat = Barefoot.floor(lv, st, who, f.position(), f.yBodyRot + 45 * k);
						if (!sat) { String k = d.put; d.put = null; quick(st, id, k); over(l, d); }
						continue;
					}
					// (the owner: "Have them take the old pair of shoes back to the rack instead of a new pair immediately populating in its place")
					String was = kind(who, l.r.key);
					if (!was.equals(d.put) && d.old == null) { d.old = Barefoot.aside(f); if (d.old != null) { d.spare = id + "|" + was; SPARE.add(d.spare); } }
					RoomShoes.data.worn.put(id, d.put); RoomShoes.dirty = true; SPARE.remove(d.given); d.given = null;
					if (!Barefoot.here(f)) { String k = d.put; d.put = null; quick(st, id, k); over(l, d); continue; }
					d.stage = 1;
					Sock on = Barefoot.sock(f), in = d.put.isEmpty() && Seat.part(f, "legr") instanceof Display.ItemDisplay leg ? under(l.r.key, Seat.plain(leg)) : null;
					d.want = in == null || on == null ? in : on;
					if ((in == null) != (on == null) && Barefoot.socks(f, in, Barefoot.way(f), false)) d.stage = 2;
				}
				case 1, 2 -> {                                                                         // (yours, on)
					if (d.stage == 2) { d.stage = 1; if (Barefoot.dropped(f) != null) d.tidy = Life.now + 700 + Rooms.rnd(1500); }
					if (!Barefoot.off(f)) { if (d.spare == null || (d.to = Rack.place(lv, l)) == null) { d.put = null; over(l, d); continue; } d.stage = 3; d.bent = Life.now; RoomShoes.keepOn(l); Life.gesture(f, "bow", 24, -1); continue; }
					Vec3 at = Barefoot.seatOf(f);
					if (Barefoot.there(f, at)) { st.moveTo = null; Barefoot.wearAgain(f); } else if (st.moveTo == null || st.moveTo.distanceToSqr(at) > 0.01) Life.go(st, at, 0, 0.65);      // (pushed off it: back again)
				}
				case 3 -> {                                                                            // (and the ones it had on: up off the floor)
					if (Life.now - d.bent < 12) continue;
					if (d.old != null) { for (Props.Prop p : d.old) if (p != null) p.discard(); d.old = null; Life.at(f, "playsound minecraft:entity.item.pickup neutral @a[distance=..10] ~ ~ ~ 0.5 1.1"); hands(l, Rack.look(id, d.spare.substring(id.length() + 1)), 460, ""); }
					if (Life.now - d.bent > 24) { d.stage = 5; Life.go(st, Barefoot.stand(lv, d.to.rack(), d.to.slot()), 0, 0.65); }
				}
				case 5 -> {                                                                            // (over there with them, and down)
					Vec3 at = Barefoot.stand(lv, d.to.rack(), d.to.slot());
					if (!Barefoot.there(f, at) && Life.now - d.bent < 500) { if (st.moveTo == null || st.moveTo.distanceToSqr(at) > 0.01) Life.go(st, at, 0, 0.65); continue; }
					st.moveTo = null; Life.gesture(f, "bow", 24, -1); Life.at(f, "playsound minecraft:block.wood.place neutral @a[distance=..10] ~ ~ ~ 0.4 1.3");
					d.put = null; drop(l, d); Rack.keep(lv, l, true); over(l, d);
				}
				default -> d.stage = 0;
			}
		}
	}
	private static void over(Rooms.Live l, Day d) { drop(l, d); d.next = Life.now + 2400; d.picked = true; RoomShoes.keepOn(l); if (l.task.equals("ft:hand")) Rooms.stop(l); }
	/** (RoomShoes, before its shoes go on) socks first, for those who have them in their shoes; and for anything else, off with them. True: they're as they should be */
	static boolean ready(ServerLevel lv, Rooms.Live l, Life.S st, ServerPlayer near) {
		Sock on = Barefoot.sock(l.host); Display.ItemDisplay leg = Seat.part(l.host, "legr"); Sock in = leg == null || !kind(l.r.owner, l.r.key).isEmpty() ? null : under(l.r.key, Seat.plain(leg));
		if ((in == null) == (on == null)) return true;
		Day d = of(l); d.want = in; d.next = 0;
		return !begin(lv, l, st, near, d, on);
	}
	/** (SockRun) it's busy getting them back; and then, straight into the wash with them */
	static void waits(Rooms.Live l) { of(l).step = 9; }
	static void wash(Rooms.Live l, Life.S st, ItemStack it) {
		if (of(l).step == 9 && l.host.level() instanceof ServerLevel lv && washing(lv, l, st, it, false)) { hands(l, it, 460, ""); return; }
		hands(l, it, 300, "");
		if (l.scan.boxes.isEmpty()) { Rooms.stop(l); return; }
		l.at = l.scan.boxes.stream().min(java.util.Comparator.comparingDouble(b -> b.distToCenterSqr(l.host.position()))).get(); of(l).step = 1; l.taskUntil = Life.now + 240; Life.go(st, RoomLife.beside(l, l.at), 0.4, 0.8);
	}
	/** (Laundry) out of the basket with that, and into the wash */
	static void fetch(Rooms.Live l, Life.S st, BlockPos b, Sock s, int grime) { Day d = of(l); d.step = 9; d.got = s; d.gotGrime = grime; Rooms.task(l, st, "ft:tidy", b, null, 400); l.at = b; Life.go(st, RoomLife.beside(l, b), 0.4, 0.65); }
	/** (RoomShoes.bed) mark sock-removal animation as in-progress for bedtime */
	static void begunBed(Rooms.Live l) { Day d = of(l); d.want = null; d.begun = true; d.day = Ties.today(); }

	/** all there is in a drawer: plain, warm, holiday, plus unlocked stirrup lounge socks! */
	static List<Sock> drawer() { List<Sock> a = new ArrayList<>(PLAIN); a.addAll(WARM); if (!RoomShoes.data.stirrup.isEmpty()) a.addAll(STIRRUP); for (String k : new String[] { "xmas", "halloween", "easter", "thanks" }) a.addAll(SEASON.get(k)); return a; }
	static Sock sock(ItemStack it) { return new Sock(kind(it), c0(it, 0), c0(it, 1), it.getHoverName().getString().replaceFirst("^.*'s (Dusty |Dirty |Filthy )?", "").toLowerCase(java.util.Locale.ROOT)); }
	/** (Laundry) 1 shoes off, 2 on again, 3 socks off. Null: it will; or why it won't */
	static String ask(Rooms.Live l, Life.S st, int what) {
		TamableAnimal f = l.host; String name = l.info().name(); Day d = of(l);
		if (!Barefoot.can(st) && !Barefoot.off(f)) return name + " can't just now.";
		if (Barefoot.posed(f) || d.put != null) return name + " is seeing to that already.";
		if (l.r.key.equals("keeper") && what < 3) {                                                     // (none of her own: a pair off the rack, or none)
			String id = l.r.owner + "|" + l.r.key, k = kind(l.r.owner, l.r.key); if (what == 1 && k.isEmpty()) return name + " hasn't any on.";
			if (what == 2 && !k.isEmpty()) return "They're on.";
			if (what == 1) k = ""; else { List<String> can = new ArrayList<>(List.of(KINDS)); can.removeIf(x -> Rack.away(id, x)); if (!RoomShoes.data.open.contains(id) || can.isEmpty()) return name + " hasn't a pair to put on. Leather on her rack would see to that."; k = can.get(Rooms.rnd(can.size())); }
			quick(st, id, k); return null;
		}
		if (what == 2) { if (!Barefoot.off(f)) return "They're on."; Rooms.stop(l); Barefoot.till(f, Life.now); l.nextAct = 0; return null; }
		if (what == 1 && Barefoot.off(f)) return "They're off.";
		if (what == 3 && Barefoot.off(f) && Barefoot.sock(f) == null) return name + " is barefoot.";
		if (!l.task.isEmpty()) Rooms.stop(l);
		if (what == 3) { d.want = null; d.next = 0; d.picked = true; d.asked = Life.now + 6000; }
		if (!Barefoot.off(f)) { if (!RoomShoes.offNow(l, st)) return "There's nowhere for " + name + " to sit down to it."; if (what == 1) { d.want = f.level() instanceof ServerLevel && Seat.part(f, "legr") instanceof Display.ItemDisplay g ? under(l.r.key, Seat.plain(g)) : null; d.next = Life.now + 2400; d.asked = Life.now + 2400; } }
		else l.nextAct = 0;
		return null;
	}
	/** (handed) those, on, right where it is: once its shoes are off, if they aren't. The owner: "followers dont seem to swap socks when i hand them over": it went off to find a seat first, and never did at night. Null: it will; or why it won't */
	private static String wear(Life.S st, Sock s) {
		TamableAnimal f = st.f; String name = st.r.name;
		if (st.lying != 0) return name + " is asleep.";
		for (Rooms.Live l : Rooms.LIVE.values()) if (l.host == f) {
			Day d = of(l);
			if (l.visiting != null) return name + " is out visiting. Try again at home.";
			if (RoomLife.party(l) != null || Barefoot.posed(f) || d.put != null) return name + " is busy just now.";
			if (Barefoot.off(f) && s.equals(Barefoot.sock(f))) return name + " has those on already.";
			if (!l.task.isEmpty()) Rooms.stop(l);
			if (l.r.key.equals("keeper")) { if (!Barefoot.off(f)) return name + " has her feet up out of sight. That's for when she's in her casual wear (on this room's page)."; RoomShoes.data.worn.put(l.r.owner + "|" + l.r.key, ""); RoomShoes.dirty = true; }
			d.want = s; d.next = 0; d.picked = true; d.asked = Life.now + 6000; d.day = Ties.today();
			if (!Barefoot.off(f)) { if (RoomShoes.offNow(l, st)) return null; d.asked = -1; return "There's nowhere for " + name + " to sit down to it."; }
			if (!st.act.isEmpty() && !st.act.equals("room")) Life.end(st);
			st.moveTo = null; st.moveToE = null; f.getNavigation().stop();
			d.yaw = Seat.part(f, "body") instanceof Display.ItemDisplay b ? b.getYRot() : f.yBodyRot;
			if (Barefoot.socks(f, s, d.yaw, false)) { Rooms.task(l, st, "ft:socks", null, null, 300); d.begun = true; } else l.nextAct = 0;      // (not this very moment: next thing it does)
			return null;
		}
		return name + " changes socks at home, in their own room.";
	}
	/** (RoomShoes.doing) */
	static void doing(ServerLevel lv, Rooms.Live l, Life.S st, ServerPlayer near, boolean close) {
		Day d = of(l); TamableAnimal f = l.host;
		if (l.task.equals("ft:socks")) {
			if (d.begun) {
				d.begun = false; d.next = Life.now + 200; Sock on = Barefoot.sock(f); if (Barefoot.dropped(f) != null) d.tidy = Life.now + (Life.chance(0.35) ? 30 : 700 + Rooms.rnd(1500));      // (straight off, or in a while)
				if (close && Life.chance(0.6)) Words.say(near, f, on == null ? Barefoot.word(l.r.key, "sh.bye") : Rooms.with(java.util.Objects.requireNonNullElse(Barefoot.word(l.r.key, "sh.sock"), ""), "{socks}", on.name), Chatter.Kind.REACT, "happy", "");
				Rooms.stop(l); return;
			}
			if (!st.arrived && Life.now < l.taskUntil) return;
			if (st.arrived && Barefoot.socks(f, d.want, d.yaw, false)) { d.begun = true; return; }
			d.next = Life.now + (Life.now < d.asked ? 40 : 900); Rooms.stop(l); return;
		}
		if (d.step >= 5 && d.step <= 7) { scrub(lv, l, st, d, near, close); return; }
		if (d.step == 8 || d.step == 9) {                                                          // (the basket: in with them, or out)
			if (l.at == null || d.got == null) { Rooms.stop(l); return; }
			if (l.at.distToCenterSqr(f.position()) > 2.5 * 2.5 && Life.now < l.taskUntil) { if (st.moveTo == null) Life.go(st, RoomLife.beside(l, l.at), 0.4, 0.65); return; }
			st.moveTo = null; f.getLookControl().setLookAt(Vec3.atCenterOf(l.at));
			if (d.step == 8) { empty(l); Laundry.drop(lv, l, l.at, d.got, d.gotGrime); d.got = null; Rooms.stop(l); return; }
			Life.gesture(f, "bow", 24, -1); Life.at(f, "playsound minecraft:block.wool.break neutral @a[distance=..10] ~ ~ ~ 0.5 1.2"); ItemStack it = item(d.got, d.gotGrime); d.got = null;
			if (!washing(lv, l, st, it, false)) Rooms.stop(l); else hands(l, it, 460, "");
			return;
		}
		// ---- put away: over to them, down for them, and into the chest (if there's one it can get to)
		if (d.step == 0) {
			Vec3 left = Barefoot.dropped(f);
			if (left == null) { Rooms.stop(l); return; }
			if (f.position().distanceTo(left) > 1.5 && Life.now < l.taskUntil - 200) { if (st.moveTo == null) Life.go(st, left, 0.7, 0.65); return; }
			st.moveTo = null; Life.gesture(f, "bow", 24, -1); Life.at(f, "playsound minecraft:block.wool.break neutral @a[distance=..10] ~ ~ ~ 0.4 1.4");
			Sock was = Barefoot.fell(f); int g = Barefoot.fellGrime(f); Duo.later(10, () -> Barefoot.stow(f)); if (was != null) sniff(l, st, was, g, near); d.step = 1; l.at = l.scan.boxes.isEmpty() ? null : l.scan.boxes.stream().min(java.util.Comparator.comparingDouble(b -> b.distToCenterSqr(f.position()))).get();
			if (l.at == null) l.at = Laundry.basket(lv, l); if (l.at == null) { Rooms.stop(l); return; }
			l.taskUntil = Life.now + 260; Duo.later(62, () -> { if (l.host == f && l.task.equals("ft:tidy") && l.at != null) { if (g > 0 && Laundry.toss(lv, l, st)) { Day q = of(l); q.got = was; q.gotGrime = g; q.step = 8; return; } if (g > 0 && washing(lv, l, st, item(was, g), false)) return; Life.go(st, RoomLife.beside(l, l.at), 0.4, 0.65); } });
		} else if (d.step == 1 && (l.at.distToCenterSqr(f.position()) < 2.6 * 2.6 && st.arrived || Life.now > l.taskUntil)) {
			d.step = 2; empty(l); if (Life.now <= l.taskUntil) { f.getLookControl().setLookAt(Vec3.atCenterOf(l.at)); RoomLife.lid(lv, l.at, true); Life.gesture(f, "bow", 24, -1); }
			l.taskUntil = Life.now + 30;
		} else if (d.step == 2 && Life.now > l.taskUntil) Rooms.stop(l);
	}

	// ================================================================ helping out
	/** the owner: "players can help clean up socks off of the floor (with variants to match the grime level). They can go in your inventory and be handed to the follower to clean/store" */
	static final String BOX = "bm.hsock";
	private static final String[] STATE = { "", "Dusty ", "Dirty ", "Filthy " };
	static net.minecraft.world.entity.Interaction box(ServerLevel lv, Vec3 at) {
		var b = net.minecraft.world.entity.EntityTypes.INTERACTION.create(lv, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
		if (b != null) { b.addTag(BOX); b.setPos(at.x, at.y, at.z); b.setWidth(0.42f); b.setHeight(0.16f); lv.addFreshEntity(b); }
		return b;
	}
	static ItemStack pair(Roster.F r, Sock s, int grime) {
		ItemStack it = item(s, grime); String n = Character.toUpperCase(s.name.charAt(0)) + s.name.substring(1);
		it.set(DataComponents.ITEM_NAME, Component.literal(r.name + "'s " + STATE[grime] + n));
		it.set(DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(List.of(Component.literal(new String[] { "Hardly worn.", "They've been around the room a few times.", "They've been on an adventure. You can tell.", "Hold them at arm's length." }[grime]).withColor(0xB0A090), Component.literal((grime == 0 ? "Right-click " : "Sneak + right-click ") + r.name + ": put on. Right-click a composter: in with the laundry.").withColor(0x9AD0FF), Component.literal(grime == 0 ? "Off come the ones they have on." : "Right-click " + r.name + ": to be washed.").withColor(0x9AD0FF))));
		var t = new net.minecraft.nbt.CompoundTag(); t.putString("bmsock", r.key); t.putInt("grime", grime); net.minecraft.world.item.component.CustomData.set(DataComponents.CUSTOM_DATA, it, t);
		return it;
	}
	private static InteractionResult pick(net.minecraft.world.entity.player.Player player, net.minecraft.world.level.Level level, net.minecraft.world.entity.Entity e) {
		if (level.isClientSide() || !(player instanceof ServerPlayer p) || p.isSpectator() || !e.entityTags().contains(BOX) && !e.entityTags().contains(Rack.BOX)) return InteractionResult.PASS;
		if (e.entityTags().contains(Rack.BOX)) { ItemStack in = p.getMainHandItem(); return in.get(DataComponents.CUSTOM_DATA) instanceof net.minecraft.world.item.component.CustomData q && q.copyTag().contains("bmshoe") && Rack.of(e) instanceof BlockPos b ? Rack.back(p, (ServerLevel) level, in, b) : Rack.pick(p, e); }
		ItemStack it = Barefoot.taken(e);
		if (it != null) { p.sendOverlayMessage(it.getHoverName().copy().withColor(0xFFE08A)); Decor.give(p, it); Life.at(p, "playsound minecraft:block.wool.break neutral @a[distance=..10] ~ ~ ~ 0.5 1.4"); }
		return InteractionResult.SUCCESS;
	}
	private static String kind(ItemStack it) { return it.get(DataComponents.ITEM_MODEL).getPath().replace("down_legr", ""); }
	private static int c0(ItemStack it, int i) { var c = it.get(DataComponents.CUSTOM_MODEL_DATA); return c == null || c.colors().size() <= i ? 0xF4F4F0 : c.colors().get(i); }
	private static final Map<String, Long> HELPED = new java.util.HashMap<>();
	/** (Touch) p's clicked on somebody with a pair of socks in hand: true if that was what it was for */
	static boolean handed(ServerPlayer p, net.minecraft.world.entity.Entity target, ItemStack held) {
		var c = held.get(DataComponents.CUSTOM_DATA); String key = c == null ? "" : c.copyTag().getStringOr("bmsock", ""); boolean shoe = c != null && !c.copyTag().getStringOr("bmshoe", "").isEmpty();
		if (key.isEmpty() && !shoe) return false;
		Life.S best = null; double bd = 2.5 * 2.5;
		for (Life.S st : Life.STATES.values()) { if (st.f.level() != p.level() || st.f.isRemoved()) continue; double d = st.f == target || target.getVehicle() == st.f ? 0 : target instanceof net.minecraft.world.entity.Interaction ? target.distanceToSqr(st.f) : 1e9; if (d < bd) { bd = d; best = st; } }
		if (best == null) return false;
		if (shoe) return Rack.handed(p, best, held, c.copyTag());
		if (!best.r.key.equals(key)) { p.sendOverlayMessage(Component.literal("Those aren't " + best.r.name + "'s.").withColor(0xC8B090)); return true; }
		int grime = c.copyTag().getIntOr("grime", 0); ItemStack held0 = held.copy(); TamableAnimal f = best.f; Life.S st = best;
		boolean on = Barefoot.goes(key) && (grime == 0 || p.isShiftKeyDown());                       // (clean: on they go. Worn: to be washed, unless you're sneaking)
		String no = on ? wear(st, sock(held0)) : null;
		if (no != null) { p.sendOverlayMessage(Component.literal(no).withColor(0xC8B090)); return true; }      // (and they're still in your hand)
		held.shrink(1);
		Life.at(f, "playsound minecraft:entity.item.pickup neutral @a[distance=..10] ~ ~ ~ 0.5 1.2"); if (!on && !Life.busy(st) && st.lying == 0) Life.gesture(f, "nod", 20, p.getId()); Life.face(f, st.r, grime > 1 ? "blush" : "happy", 100);
		Words.say(p, f, Barefoot.word(key, on ? "sh.puton" : "sh.ta"), Chatter.Kind.ANSWER, "", "");
		if (on) return true;
		if (!java.util.Objects.equals(HELPED.put(p.getUUID() + key, Ties.today()), Ties.today())) { Memory.gain(st, 3); Speech.note(p, f, Component.literal("+3 bond").withColor(0xFF9AC8)); }
		// (and away with them: into the chest at home, if it's got nothing else on)
		for (Rooms.Live l : Rooms.LIVE.values()) if (l.host == f && l.scan != null && !l.scan.boxes.isEmpty() && l.task.isEmpty() && l.visiting == null && Life.free(st)) {
			BlockPos b = l.scan.boxes.stream().min(java.util.Comparator.comparingDouble(q -> q.distToCenterSqr(f.position()))).get(); Vec3 to = RoomLife.beside(l, b); Rooms.task(l, st, "ft:tidy", b, null, 300); of(l).step = 1; sniff(l, st, new Sock(kind(held0), c0(held0, 0), c0(held0, 1), ""), grime, p);
			Duo.later(62, () -> { if (l.host == f && l.task.equals("ft:tidy") && !(grime > 0 && f.level() instanceof ServerLevel w && washing(w, l, st, item(new Sock(kind(held0), c0(held0, 0), c0(held0, 1), ""), grime), false))) Life.go(st, to, 0.4, 0.65); });
		}
		return true;
	}

	/** the owner: "A follower may do a quick sniff test to see if the sock is clean, making a silly comment if they were really dirty" */
	/** (Rack, and here) over to the cauldron with it, whatever it is; and a good scrub. False: there isn't one */
	static boolean washing(ServerLevel lv, Rooms.Live l, Life.S st, ItemStack it, boolean shoes) {
		BlockPos b = Town.sink(lv, l);
		if (b == null || !Town.free(l, b)) return false;
		Day d = of(l); d.thing = it.copy(); d.shoes = shoes; d.step = 5;
		if (!l.task.equals("ft:tidy")) Rooms.task(l, st, "ft:tidy", b, null, 500); l.at = b; l.taskUntil = Life.now + 500; Life.go(st, RoomLife.beside(l, b), 0.4, 0.65);
		return true;
	}
	private static void scrub(ServerLevel lv, Rooms.Live l, Life.S st, Day d, ServerPlayer near, boolean close) {
		TamableAnimal f = l.host;
		switch (d.step) {
			case 5 -> {
				if (l.at.distToCenterSqr(f.position()) > 2.4 * 2.4 && Life.now < l.taskUntil - 200) { if (st.moveTo == null) Life.go(st, RoomLife.beside(l, l.at), 0.4, 0.65); return; }
				st.moveTo = null; d.step = 6; empty(l); l.taskUntil = Life.now + 110; float yaw = Care.toward(f.position(), Vec3.atCenterOf(l.at));
				if (Care.holds(st, "dish", "minecraft:paper", yaw, 100)) Care.thing(st, d.thing, 0.8f); else { Life.hold(st, yaw, 100); Life.gesture(f, "scribble", 90, -1); }
			}
			case 6 -> {
				if (Life.now % 20 < 10) { Life.at(f, "execute positioned " + (l.at.getX() + 0.5) + " " + (l.at.getY() + 1.02) + " " + (l.at.getZ() + 0.5) + " run particle minecraft:bubble_pop ~ ~ ~ 0.2 0.05 0.2 0.01 5"); Life.at(f, "playsound minecraft:entity.generic.splash neutral @a[distance=..10] ~ ~ ~ 0.12 1.7"); }
				if (Life.now < l.taskUntil) return;
				Care.end(st); Life.particles(f, "minecraft:happy_villager", 4); Life.face(f, st.r, "happy", 80);
				if (close && Life.chance(0.6)) Words.say(near, f, Barefoot.word(l.r.key, "sh.clean"), Chatter.Kind.REACT, "", "");
				if (!d.shoes) { ItemStack fresh = d.thing.copy(); var c = fresh.get(DataComponents.CUSTOM_MODEL_DATA); if (c != null) fresh.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(dirt(c.floats(), 0), c.flags(), c.strings(), c.colors())); wash(l, st, fresh); return; }                                                    // (socks: and into the chest)
				List<BlockPos> r = RoomShoes.shelves(lv, l); if (r.isEmpty()) { Rooms.stop(l); return; }
				l.at = r.get(0); d.step = 7; hands(l, Rack.dirt(d.thing.copy(), 0), 200, ""); l.taskUntil = Life.now + 160; Life.go(st, RoomLife.beside(l, l.at), 0.4, 0.65);
			}
			default -> { if (st.arrived || Life.now > l.taskUntil) { empty(l); Life.gesture(f, "bow", 20, -1); Life.at(f, "playsound minecraft:block.shelf.place_item neutral @a[distance=..12] ~ ~ ~ 0.7 1.1"); Rooms.stop(l); } }      // (and there they are: Rack)
		}
	}
	/** in its hands, wherever it goes with it */
	private static void hands(Rooms.Live l, ItemStack it, int ticks, String motion) { RoomLife.hold(l, "minecraft:paper", ticks, motion, false); if (l.prop != null && l.prop.e != null) { l.prop.item = it; l.prop.e.getSlot(0).set(it.copy()); } }
	private static void empty(Rooms.Live l) { if (l.prop != null && !l.prop.done) l.prop.discard(); l.prop = null; }
	private static void sniff(Rooms.Live l, Life.S st, Sock s, int grime, ServerPlayer near) {
		TamableAnimal f = st.f;
		Duo.later(22, () -> {
			if (l.host != f || f.isRemoved() || st.lying != 0) return;
			hands(l, item(s, grime), 32, "sip");
			Life.gesture(f, "sip", 24, -1); Life.at(f, "playsound minecraft:entity.fox.sniff neutral @a[distance=..10] ~ ~ ~ 0.5 1.3");
		});
		Duo.later(48, () -> {
			if (l.host != f || f.isRemoved() || st.lying != 0) return;
			if (l.task.equals("ft:tidy")) hands(l, item(s, grime), 460, "");                                 // (and carried, all the way there)
			Life.gesture(f, grime > 1 ? "shake" : "nod", 24, -1); Life.face(f, st.r, grime > 1 ? "surprised" : "happy", 80);
			if (grime > 1 && near != null && !near.isRemoved() && near.level() == f.level() && near.distanceTo(f) < 14) Words.say(near, f, Barefoot.word(l.r.key, "sh.sniff"), Chatter.Kind.REACT, "", "");
		});
	}

	// ================================================================ leather, for the rack
	static void init() {
		Laundry.init();
		net.blackmarket.companion.body.Present.watch(BOX); net.blackmarket.companion.body.Present.watch(Rack.BOX);
		net.fabricmc.fabric.api.event.player.AttackEntityCallback.EVENT.register((player, level, hand, e, hit) -> pick(player, level, e));
		net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.register((player, level, hand, e, hit) -> hand == net.minecraft.world.InteractionHand.MAIN_HAND ? pick(player, level, e) : InteractionResult.PASS);
		// (shoes and socks aren't slotted into a shelf as an ornament is)
		net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			var c = player.getItemInHand(hand).get(DataComponents.CUSTOM_DATA);
			if (c == null || !(level.getBlockState(hit.getBlockPos()).getBlock() instanceof net.minecraft.world.level.block.ShelfBlock) || !c.copyTag().contains("bmshoe") && !c.copyTag().contains("bmsock")) return InteractionResult.PASS;
			if (level.isClientSide()) return InteractionResult.SUCCESS;                                 // (a no here, and the server never hears of the click)
			if (player instanceof ServerPlayer p && level instanceof ServerLevel lv && c.copyTag().contains("bmshoe")) return Rack.back(p, lv, player.getItemInHand(hand), hit.getBlockPos());
			if (player instanceof ServerPlayer p) p.sendOverlayMessage(Component.literal("Hand them back to whoever they belong to, and they'll put them away.").withColor(0xC8B090));
			return InteractionResult.FAIL;
		});
		net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (level.isClientSide() || !(player instanceof ServerPlayer p) || !(level instanceof ServerLevel lv) || p.isSpectator() || p.isSecondaryUseActive() || ChaosGem.bmId(player.getItemInHand(hand)) != null || RoomShoes.disabled()) return InteractionResult.PASS;
			ItemStack held = player.getItemInHand(hand);
			BlockPos b = hit.getBlockPos();
			boolean isRack = RoomShoes.low(lv, b);
			boolean isLoom = lv.getBlockState(b).is(net.minecraft.world.level.block.Blocks.LOOM);
			if (!isRack && !isLoom) return InteractionResult.PASS;
			boolean isStringWool = held.is(Items.STRING) || held.is(net.minecraft.tags.ItemTags.WOOL);
			boolean isLaceMat = held.is(Items.GOLD_INGOT) || held.is(Items.AMETHYST_SHARD);
			if (!held.is(Items.LEATHER) && !isStringWool && !isLaceMat) return InteractionResult.PASS;
			List<Rooms.Live> all = new ArrayList<>();
			for (Rooms.Live l : Rooms.LIVE.values()) if (l.scan != null && Barefoot.goes(l.r.key) && l.r.dim.equals(lv.dimension().identifier().toString()) && l.r.owner.equals(p.getUUID().toString()) && l.scan.cells.contains(b)) all.add(l);
			if (all.isEmpty()) return InteractionResult.PASS;
			all.sort(java.util.Comparator.comparing(l -> l.host == null || !Barefoot.on(l.host, b)));
			if (isStringWool) {
				Rooms.Live l = all.stream().filter(x -> !RoomShoes.hasStirrup(x.r.owner, x.r.key)).findFirst().orElse(null);
				if (l == null) return InteractionResult.PASS;
				if (!p.getAbilities().instabuild) held.shrink(1);
				RoomShoes.unlockStirrup(l.r.owner, l.r.key);
				Life.at(p, "playsound minecraft:block.wool.place neutral @a[distance=..12] ~ ~ ~ 0.8 1.4");
				p.sendOverlayMessage(Component.literal("Unlocked Stirrup Lounge Socks in " + l.info().name() + "'s Sock Drawer!").withColor(0xFFB8E0));
				return InteractionResult.SUCCESS;
			}
			if (isLaceMat && isRack) {
				Rooms.Live l = all.stream().filter(x -> RoomShoes.data.open.contains(x.r.owner + "|" + x.r.key) && !RoomShoes.hasLace(x.r.owner, x.r.key)).findFirst().orElse(null);
				if (l == null) return InteractionResult.PASS;
				if (!p.getAbilities().instabuild) held.shrink(1);
				RoomShoes.unlockLace(l.r.owner, l.r.key);
				Life.at(p, "playsound minecraft:item.armor.equip_gold neutral @a[distance=..12] ~ ~ ~ 0.8 1.3");
				p.sendOverlayMessage(Component.literal(l.info().name() + " unlocked Strappy Lace-Up Adventure Sandals!").withColor(0xFFE08A));
				return InteractionResult.SUCCESS;
			}
			if (!held.is(Items.LEATHER) || !isRack) return InteractionResult.PASS;
			Rooms.Live l = all.stream().filter(x -> !RoomShoes.data.open.contains(x.r.owner + "|" + x.r.key)).findFirst().orElse(null);
			if (l == null) { p.sendOverlayMessage(Component.literal(all.get(0).info().name() + " has all the leather " + (all.size() > 1 ? "they need, and so does everybody else here." : "they need.")).withColor(0xC8B090)); return InteractionResult.SUCCESS; }
			String id = l.r.owner + "|" + l.r.key;
			if (!p.getAbilities().instabuild) p.getItemInHand(hand).shrink(1);
			RoomShoes.data.open.add(id); RoomShoes.data.up.add(id); RoomShoes.data.worn.put(id, ""); choose(id); if (l.host != null) Barefoot.reshoe(l.host);
			Life.at(p, "playsound minecraft:item.armor.equip_leather neutral @a[distance=..12] ~ ~ ~ 0.9 1.2");
			p.sendOverlayMessage(Component.literal(l.info().name() + " can wear sandals, flip-flops and slippers now.").withColor(0x8AE08A));
			if (l.host != null && l.host.distanceTo(p) < 16) { Life.face(l.host, Life.state(l.host) == null ? null : Life.state(l.host).r, "happy", 100); RoomDays.owe(p, l.host, l.r.key, null, "", Barefoot.word(l.r.key, "sh.open")); }
			return InteractionResult.SUCCESS;
		});
	}

	// ================================================================ is there a rack up? (every other second; a room that isn't loaded is as it was)
	static void racks() {
		for (net.minecraft.world.entity.Entity e : List.copyOf(net.blackmarket.companion.body.Present.watched(BOX))) if (!Barefoot.lies(e)) e.discard();      // (left by a crash)
		Set<String> gone = new HashSet<>(RoomShoes.data.up); gone.removeIf(id -> Rooms.lives(id.substring(0, id.indexOf('|')), id.substring(id.indexOf('|') + 1)));
		for (Rooms.Live l : Rooms.LIVE.values()) {
			if (l.scan == null || !Barefoot.goes(l.r.key) || Life.server == null) continue;
			ServerLevel lv = null; for (ServerLevel x : Life.server.getAllLevels()) if (x.dimension().identifier().toString().equals(l.r.dim)) lv = x;
			if (lv == null || !lv.isLoaded(new BlockPos(l.r.x, l.r.y, l.r.z))) continue;
			boolean up = false, all = true;
			for (BlockPos c : l.scan.cells) { if (!lv.isLoaded(c)) { all = false; continue; } if (RoomShoes.low(lv, c) && ((ShelfBlockEntity) lv.getBlockEntity(c)).getItems().stream().anyMatch(ItemStack::isEmpty)) { up = true; break; } }
			String id = l.r.owner + "|" + l.r.key;
			Rack.keep(lv, l, up && Rooms.here(l));
			if (up) { if (RoomShoes.data.up.add(id)) RoomShoes.dirty = true; } else if (all) gone.add(id);
		}
		if (RoomShoes.data.up.removeAll(gone)) RoomShoes.dirty = true;
		Rack.tick(); Laundry.tick();
	}

	// ================================================================ Ava's day clothes
	private static final Set<Integer> CASUAL = new HashSet<>();
	private static final Map<TamableAnimal, Boolean> WAS = new WeakHashMap<>();
	private static final String[][] PRE = { { "waist_", "casualw_" }, { "pool_", "casualp_" }, { "lapr_", "casualr_" }, { "lapl_", "casuall_" } };
	/** (Seat.wear) what this part should be in, for that */
	static String map(Display.ItemDisplay d, String model) {
		if (!CASUAL.contains(d.getId())) return model;
		String m = model.startsWith("av_") ? "casual_" + model : model;
		for (String[] x : PRE) if (model.startsWith(x[0])) m = x[1] + model.substring(x[0].length());
		return Seat.has(m) ? m : model;
	}
	private static String unmap(String m) { if (m.startsWith("casual_")) return m.substring(7); for (String[] x : PRE) if (m.startsWith(x[1])) return x[0] + m.substring(x[1].length()); return m; }
	static boolean casual(String who, TamableAnimal f) { if (who != null && !Rooms.wear(who, "ava").isEmpty()) { boolean on = Rooms.wear(who, "ava").equals("on"); return !RoomShoes.disabled() && on && (home(f) || !RoomShoes.data.inside.contains(who)); }
		return !RoomShoes.disabled() && who != null && RoomShoes.data.up.contains(who + "|ava") && (home(f) || !RoomShoes.data.inside.contains(who)); }
	/** (her frame's page) */
	static boolean out(String who) { return !RoomShoes.data.inside.contains(who); }
	static void out(String who, boolean on) { if (on) RoomShoes.data.inside.remove(who); else RoomShoes.data.inside.add(who); RoomShoes.dirty = true; }
	private static void ava(Life.S st, String who) {
		boolean on = casual(who, st.f); var b = Bodies.of(st.f);
		if (b == null) return;
		for (Display q : b.parts) {
			if (!(q instanceof Display.ItemDisplay d) || d.isRemoved()) continue;
			if (on) CASUAL.add(d.getId()); else CASUAL.remove(d.getId());
			var id = ((ItemDisplayAccess) d).bm$item().get(DataComponents.ITEM_MODEL);
			if (id == null || !id.getNamespace().equals("bm")) continue;
			String p = id.getPath(), to = on ? map(d, p) : unmap(p);
			if (!to.equals(p)) ((ItemDisplayAccess) d).bm$set(Seat.as(d, to));
		}
		Boolean was = WAS.put(st.f, on);
		if (was != null && was != on) {                                                             // (changed, there and then)
			Life.particles(st.f, "minecraft:cloud", 10); Life.at(st.f, "playsound minecraft:item.armor.equip_leather neutral @a[distance=..14] ~ ~ ~ 0.8 1.1"); if (!Life.busy(st) && st.lying == 0) Life.gesture(st.f, "spin", 24, -1);
			for (ServerPlayer p : ((ServerLevel) st.f.level()).players()) if (on && p.distanceTo(st.f) < 14 && p.getUUID().toString().equals(who)) RoomDays.owe(p, st.f, "ava", null, "", Barefoot.word("ava", "sh.casual"));
		}
	}

	/** (Handover) both bodies, while the one's changed for the other. The owner: "shoes quickly flash to their regular shoes before flashing back if they're summoned in their room or dismissed in their room": till a new body's known (Bodies), nobody
	 *  saw to its feet, and the pack puts it in its own */
	private record Fresh(List<Display.ItemDisplay> legs, List<Display.ItemDisplay> all, String who, String key, int until) {}
	private static final List<Fresh> FRESH = new ArrayList<>();
	static void fresh(java.util.Collection<? extends net.minecraft.world.entity.Entity> parts, String who, String key) {
		Roster.F r = Roster.get(key); List<Display.ItemDisplay> legs = new ArrayList<>(), all = new ArrayList<>();
		if (r == null || who == null || !Barefoot.wearer(key) || RoomShoes.disabled()) return;
		for (var e : parts) if (e instanceof Display.ItemDisplay d) { all.add(d); String q = Roster.role(r, d); if ("legr".equals(q) || "legl".equals(q)) legs.add(d); }
		Fresh x = new Fresh(legs, all, who, key, Life.now + 30); FRESH.add(x); dress(x);
	}
	private static void dress(Fresh x) {
		if (x.key.equals("ava") && (Rooms.wear(x.who, "ava").equals("on") || RoomShoes.data.up.contains(x.who + "|ava"))) for (Display.ItemDisplay d : x.all) {       // (and her day clothes)
			var id = ((ItemDisplayAccess) d).bm$item().get(DataComponents.ITEM_MODEL); if (id == null || !id.getNamespace().equals("bm") || d.isRemoved() || !CASUAL.contains(d.getId())) continue;
			String to = map(d, id.getPath()); if (!to.equals(id.getPath())) ((ItemDisplayAccess) d).bm$set(Seat.as(d, to));
		}
		Roster.F r = Roster.get(x.key); if (kind(x.who, x.key).isEmpty()) return;
		for (Display.ItemDisplay d : x.legs) if (!d.isRemoved()) { String m = Seat.plain(d); if (Seat.has(kind(x.who, x.key) + "_" + m)) leg(d, x.who, x.key, "legr".equals(Roster.role(r, d)) ? 0 : 1); }
	}
	/** (Handover) that body has her day clothes on from the start, as she'll have in a moment */
	static void casual(java.util.Collection<? extends net.minecraft.world.entity.Entity> parts, boolean on) { for (var e : parts) if (on) CASUAL.add(e.getId()); }

	/** in bed: out of whatever it has on its feet (the owner: "followers should always go to bed in socks or barefoot"). The most of them have taken them off already (RoomShoes.bed); this is for the ones who've no rack, or are asleep out with you */
	private static void asleep(Life.S st, String who) {
		for (int i = 0; i < 2; i++) if (Seat.part(st.f, i == 0 ? "legr" : "legl") instanceof Display.ItemDisplay d) {
			String m = Seat.plain(d); Sock s = kept(who, st.r.key) instanceof Sock k ? k : under(st.r.key, m);
			if (s != null && Seat.has(s.model + "_" + m)) dress(d, m, s, grime(who, st.r.key)); else if (Seat.has("unshod_" + m)) Barefoot.nude(d, who, st.r.key, m);
		}
	}

	/** (Barefoot.feet, each tick, before it's sent: the pack dresses them afresh each second) */
	static void each(ServerLevel level) {
		FRESH.removeIf(x -> Life.now > x.until || Life.now < x.until - 60 || x.all.stream().allMatch(net.minecraft.world.entity.Entity::isRemoved)); for (Fresh x : FRESH) if (!x.legs.isEmpty() && x.legs.get(0).level() == level) dress(x);
		for (Life.S st : Life.STATES.values()) {
			if (st.f.level() != level || st.f.isRemoved() || !Barefoot.wearer(st.r.key)) continue;
			String who = who(st);
			if (st.r.key.equals("ava")) ava(st, who);
			if (Barefoot.off(st.f) || who == null) continue;
			if (st.lying != 0 && !RoomShoes.disabled()) { asleep(st, who); continue; }
			FRESH.removeIf(x -> Seat.part(st.f, "legr") instanceof Display.ItemDisplay q && x.legs.contains(q));                    // (it's known now)
			for (String l : new String[] { "legr", "legl" }) if (Seat.part(st.f, l) instanceof Display.ItemDisplay d && (!kind(who, st.r.key).isEmpty() || Seat.changed(d))) leg(d, who, st.r.key, l.equals("legr") ? 0 : 1, st.f);
		}
		if (Life.now % 1200 == 7) CASUAL.removeIf(i -> Life.STATES.values().stream().noneMatch(s -> s.f.level().getEntity(i) != null));
	}
}
