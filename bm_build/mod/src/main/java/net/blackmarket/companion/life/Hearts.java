package net.blackmarket.companion.life;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.dialog.CommonButtonData;
import net.minecraft.server.dialog.CommonDialogData;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.dialog.DialogAction;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.server.dialog.action.StaticAction;
import net.minecraft.server.dialog.body.PlainMessage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.phys.Vec3;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 3.5v: WHAT'S THEIRS. The owner: "it needs to be personalized. Make the characters feel unique instead of copy pasting dialogue". Each of the
 * main followers has a page of its own words (data/bmcompanion/hearts_*.txt); this is what they're for:
 *   GREETING     called: a hello of its own, by the place, the hour, the weather, the biome.
 *   MEMORIES     the bosses you beat, the places you went, the day you nearly died: brought up another day, out of nowhere, the way people do.
 *   FRIENDS      two that travel together grow close: they say so, go and stand by each other, and look out for one another when one's hurt.
 *   MOODS        a hard day and a good one both show. Food, petting, rest and home help.
 *   WISHES       only if YOU ask ("What's on your mind?", in its menu and on the Partners page), one at a time. Taken where it asked, a moment
 *                of its own, and then it asks nothing for three days.
 *   KINDRED      bond level 6: a keepsake, a letter, and a small gift that lasts while it's with you.
 *   ITS MUSIC    its own theme on a jukebox near. Its tastes in food, hinted at (Touch asks here); and what the others say about them.
 * All of it goes through Chatter, so it's one voice at a time.
 */
public final class Hearts {
	private Hearts() {}

	record Wish(String kind, String what, String label, String ask, String go, String there, String after) {}
	record Gift(String item, String name, String effect, String when, String letter, String say) {}
	record Home(List<String> blocks, String move, String particle, List<String> say) {}
	static final class H {
		final Map<String, List<String>> lines = new HashMap<>(); final List<Wish> wishes = new ArrayList<>();
		Gift gift; Home home; String fav = ""; Set<String> likes = Set.of(), hates = Set.of(); List<String> biomes = List.of();
	}
	record Talk(String place, List<String> who, List<String[]> says) {}

	static final Map<String, H> ALL = new LinkedHashMap<>();
	private static final List<Talk> TALKS = new ArrayList<>();
	private static final Map<String, String> LAST = new HashMap<>();

	static H of(String key) { return ALL.get(key); }

	static void load() {
		if (!ALL.isEmpty()) return;
		for (int f = 1; f <= 4; f++) {
			H h = null;
			for (String l : read("/data/bmcompanion/hearts_" + f + ".txt")) {
				if (l.isBlank() || l.startsWith("#")) continue;
				if (l.startsWith("@")) { ALL.put(l.substring(1).trim(), h = new H()); continue; }
				int c = l.indexOf(": ");
				String k = l.substring(0, c).trim(), v = l.substring(c + 2).trim();
				switch (k) {
					case "wish" -> { String[] a = v.split(" ~ "); int d = a[0].indexOf(':'); h.wishes.add(new Wish(a[0].substring(0, d), a[0].substring(d + 1), a[1], a[2], a[3], a[4], a[5])); }
					case "k" -> { String[] a = v.split(" ~ "), e = a[2].split(":"); h.gift = new Gift(a[0], a[1], e[0], e.length > 1 ? e[1] : "", a[3], a[4]); }
					case "home" -> { String[] a = v.split(" ~ "); h.home = new Home(List.of(a[0].split(" ")), a[1], a[2], List.of(a[3].split(" \\| "))); }
					case "food" -> { String[] a = v.split(" ; "); h.fav = "minecraft:" + a[0].trim(); h.likes = ids(a[1]); h.hates = ids(a[2]); }
					case "biome" -> h.biomes = List.of(v.split(" "));
					default -> h.lines.put(k, List.of(v.split(" \\| ")));
				}
			}
		}
		Talk t = null;
		for (String l : read("/data/bmcompanion/talks.txt")) {
			if (l.isBlank() || l.startsWith("#")) continue;
			if (l.startsWith("@")) { String[] a = l.substring(1).trim().split(" "); TALKS.add(t = new Talk(a[0], List.of(a[1].split("\\+")), new ArrayList<>())); continue; }
			int c = l.indexOf(": ");
			t.says.add(new String[] { l.substring(0, c).trim(), l.substring(c + 2).trim() });
		}
		org.slf4j.LoggerFactory.getLogger("bmcompanion").info("Black Market: {} followers' own words, {} place talks", ALL.size(), TALKS.size());
	}

	private static Set<String> ids(String s) { Set<String> o = new HashSet<>(); for (String x : s.trim().split(" ")) o.add("minecraft:" + x); return o; }

	private static List<String> read(String f) {
		try (var in = new java.io.BufferedReader(new InputStreamReader(Hearts.class.getResourceAsStream(f), StandardCharsets.UTF_8))) { return in.lines().toList(); }
		catch (Exception e) { org.slf4j.LoggerFactory.getLogger("bmcompanion").warn("{} didn't read: {}", f, e.toString()); return List.of(); }
	}

	/** one of its lines for this, not the one it said last; null: it has none */
	static String line(String key, String what, String... fill) {
		H h = ALL.get(key);
		List<String> l = h == null ? null : h.lines.get(what);
		if (l == null) return null;
		String s = Heard.pick(key, l);
		for (int i = 0; i + 1 < fill.length; i += 2) {
			String slot = "{" + fill[i] + "}", v = fill[i + 1];
			if (fill[i].equals("boss")) { String bare = the(v).replaceFirst("^the ", ""); s = s.replace("the " + slot, "the " + bare).replace("good " + slot, "good " + bare); v = the(v); }
			if (!v.isEmpty()) s = Rooms.with(s, slot, v);
		}
		return s;
	}

	private static String you(ServerPlayer p, String s) { return s == null ? null : s.replace("{you}", p.getName().getString()); }

	private static final Set<String> TITLED = Set.of("king", "queen", "admiral", "captain", "lord", "lady", "sir", "mr.", "count", "president");
	/** 3.6p (Emma: "you stood your ground against Warden"): a boss as you'd say it - the Warden, the Hollow King; but Apophiss, King Omega */
	static String the(String name) {
		String n = name.contains(", ") ? name.substring(0, name.indexOf(", ")) : name;                 // ("Tullius, the Drowned Knight")
		if (n.regionMatches(true, 0, "the ", 0, 4)) return "the " + n.substring(4);
		for (var t : BuiltInRegistries.ENTITY_TYPE) if (t.getDescription().getString().equalsIgnoreCase(n)) return "the " + n;
		int sp = n.indexOf(' ');
		return sp < 0 || TITLED.contains(n.substring(0, sp).toLowerCase(java.util.Locale.ROOT)) ? n : "the " + n;      // (one word, or a title: it's their name)
	}

	static boolean say(Life.S st, String what, Chatter.Kind k, String... fill) {
		String s = line(st.r.key, what, fill);
		return s != null && Life.sayText(st, you(st.owner, s), k);
	}

	static Bonds.Memo memo(Life.S st) { return Bonds.of(st.owner.getUUID(), st.r.key); }
	static long day(ServerPlayer p) { return p.level().getServer().overworld().getDefaultClockTime() / 24000L; }

	// ------------------------------------------------------------------------------------------------ your side of it, this session
	private static final class Mine {
		final Map<String, Integer> with = new HashMap<>();               // follower -> last seen with you
		final Map<UUID, Integer> greet = new HashMap<>();                // host -> when it says hello
		int lastThought, lastTalk = -100000, minute, lastHelp = -100000, wishFor, lastMood, song = -100000; String songId = "";
		final Map<String, Long> talked = new HashMap<>();
		String open = "";                                                // (whose page is open)
	}
	private static final Map<UUID, Mine> MINE = new HashMap<>();
	private static Mine mine(ServerPlayer p) { return MINE.computeIfAbsent(p.getUUID(), u -> new Mine()); }
	static void stopping() { MINE.clear(); }

	static void tick(ServerPlayer p, Life.P pp, List<Life.S> crew, boolean fight) {
		if (!(p.level() instanceof ServerLevel level) || p.isSpectator()) return;
		Mine m = mine(p);
		greetings(level, p, m, crew);
		if (pp.sleeping) return;
		boolean away = Life.now - pp.idleSince > 3600;                    // (three minutes without a step: you're not there)
		if (Life.now - m.minute >= 1200) { m.minute = Life.now; if (!away) minute(level, p, crew); }
		if (Life.now % 40 == 0) {
			gifts(level, p, crew, fight);
			wish(level, p, m, crew, fight);
			music(level, p, m, crew);
			if (!fight && Life.now - m.lastMood > 700) mood(p, m, crew);
		}
	}

	// ------------------------------------------------------------------------------------------------ hello
	private static void greetings(ServerLevel level, ServerPlayer p, Mine m, List<Life.S> crew) {
		boolean joined = p.tickCount < 300;
		for (Life.S st : crew) {
			Integer was = m.with.put(st.r.key, Life.now);
			// (3.6g, the owner: "the custom greeting did work. Emma's just didn't" - one called back within a minute isn't greeted for; but one you vanished on has it to say)
			if (Modes.owes(p, st.f, st.r.key)) { m.greet.putIfAbsent(st.f.getUUID(), Life.now + 30); continue; }
			if ((was == null || Life.now - was > 1200) && ALL.containsKey(st.r.key) && (!joined || m.greet.isEmpty())) m.greet.put(st.f.getUUID(), Life.now + 30);
		}
		if (m.greet.isEmpty()) return;
		for (Life.S st : crew) {
			Integer at = m.greet.get(st.f.getUUID());
			if (at == null || Life.now < at || st.f.isNoAi() && Life.now - at < 200) continue;            // (once it's arrived)
			m.greet.remove(st.f.getUUID());
			Bonds.Memo me = memo(st);
			if (!me.greeted) { me.greeted = true; Bonds.touch(); if (st.f.tickCount < 400 && !Modes.owes(p, st.f, st.r.key)) continue; }      // (the very first time, the pack's own introduction)
			String s = Modes.remembers(p, st.r.key);                                              // (3.6e: you vanished in front of it)
			boolean cross = s != null;
			if (!cross) s = hello(level, p, st);
			if (s == null) continue;
			st.lookId = p.getId(); st.lookUntil = Life.now + 60;
			if (Life.sayText(st, you(p, s), Chatter.Kind.PACK) && cross) Modes.said(p, st.r.key);
			if (!Life.busy(st)) Life.gesture(st.f, cross ? "point" : "wave", 24, p.getId());
			Life.face(st.f, st.r, cross ? "worried" : "happy", cross ? 90 : 50);
		}
		if (Life.now % 400 == 0) m.greet.values().removeIf(t -> Life.now - t > 600);
	}

	/** (Quips) the pack's own arrival line for one that greets you itself: not said too */
	static boolean greets(TamableAnimal f, Roster.F r) {
		if (r == null || f.tickCount > 100 || !(f.getOwner() instanceof ServerPlayer p) || !ALL.containsKey(r.key)) return false;
		Bonds.Memo me = Bonds.peek(p.getUUID(), r.key);
		return me != null && me.greeted;
	}

	private static String hello(ServerLevel level, ServerPlayer p, Life.S st) {
		String key = st.r.key;
		List<String> fits = new ArrayList<>();
		String at = Sights.where(level, p.blockPosition());
		if (!at.isEmpty()) { String s = Sights.special(at, key); if (s != null && Life.chance(0.4)) return s; s = line(key, "p." + Sights.group(at)); if (s != null && Life.chance(0.7)) return s; }
		String dim = level.dimension().identifier().getPath(), bio = level.getBiome(p.blockPosition()).unwrapKey().map(k -> k.identifier().getPath()).orElse("");
		boolean over = dim.equals("overworld"), sky = level.canSeeSky(p.blockPosition().above());
		long t = level.getDefaultClockTime() % 24000L;
		if (dim.equals("the_nether")) fits.add("nether");
		if (dim.equals("the_end")) fits.add("end");
		if (over && sky && level.isRaining()) fits.add(level.getBiome(p.blockPosition()).value().coldEnoughToSnow(p.blockPosition(), level.getSeaLevel()) ? "snow" : "rain");
		if (over && (bio.contains("snow") || bio.contains("frozen") || bio.contains("ice"))) fits.add("snow");
		if (bio.contains("desert") || bio.contains("badlands")) fits.add("hot");
		if (bio.contains("ocean") || bio.contains("beach")) fits.add("ocean");
		if (bio.contains("cherry")) fits.add("cherry");
		if (over && !sky && p.getBlockY() < level.getSeaLevel() - 12) fits.add("cave");
		if (over && village(level, p.blockPosition())) fits.add("village");
		if (over && t >= 23000 || over && t < 3000) fits.add("am");
		if (over && t >= 13000 && t < 23000) fits.add("night");
		fits.removeIf(k -> !ALL.get(key).lines.containsKey(k));
		return line(key, !fits.isEmpty() && Life.chance(0.65) ? fits.get(ThreadLocalRandom.current().nextInt(fits.size())) : "hi");
	}

	static boolean village(ServerLevel level, BlockPos at) {
		var s = level.structureManager().getStructureWithPieceAt(at, StructureTags.VILLAGE);
		return s != null && !s.getPieces().isEmpty();
	}

	// ------------------------------------------------------------------------------------------------ a minute together
	private static void minute(ServerLevel level, ServerPlayer p, List<Life.S> crew) {
		String bio = level.getBiome(p.blockPosition()).unwrapKey().map(k -> k.identifier().getPath()).orElse(""), dim = level.dimension().identifier().getPath();
		for (Life.S st : crew) {
			H h = ALL.get(st.r.key);
			Bonds.Memo me = memo(st);
			if (me.mood != 0) me.mood -= Integer.signum(me.mood);
			if (h == null) continue;
			for (String b : h.biomes) if (bio.contains(b) || dim.contains(b)) { Memory.gain(st, 1); feel(st, 2); break; }    // (where it's happiest: a little, all the time)
		}
		for (int i = 0; i < crew.size(); i++) for (int j = i + 1; j < crew.size(); j++) if (crew.get(i).f.distanceTo(crew.get(j).f) < 12) closer(p, crew.get(i), crew.get(j), 1);
	}

	static void feel(Life.S st, int n) { if (st.owner == null) return; Bonds.Memo m = memo(st); m.mood = Math.clamp(m.mood + n, -100, 100); Bonds.touch(); }

	// ------------------------------------------------------------------------------------------------ friends
	static final int FRIENDS = 60, CLOSE = 260;
	static boolean known(String key) { return ALL.containsKey(key); }
	static String pair(String a, String b) { return a.compareTo(b) < 0 ? "&" + a + "+" + b : "&" + b + "+" + a; }
	static int friends(ServerPlayer p, String a, String b) { return friends(p.getUUID(), a, b); }
	static int friends(UUID p, String a, String b) { Bonds.Memo m = Bonds.peek(p, pair(a, b)); return (m == null ? 0 : m.pts) + (old(a, b) ? FRIENDS : 0); }

	/** they knew each other before you came (a scene of their own in the roster) */
	private static boolean old(String a, String b) {
		for (var sc : Roster.SCENES) {
			var w = sc.getAsJsonArray("who");
			boolean x = false, y = false;
			for (var e : w) { x |= e.getAsString().equals(a); y |= e.getAsString().equals(b); }
			if (x && y) return true;
		}
		return false;
	}

	static void closer(ServerPlayer p, Life.S a, Life.S b, int n) {
		if (!ALL.containsKey(a.r.key) || !ALL.containsKey(b.r.key)) return;
		int was = friends(p, a.r.key, b.r.key);
		Bonds.of(p.getUUID(), pair(a.r.key, b.r.key)).pts += n;
		int is = friends(p, a.r.key, b.r.key);
		if (was < CLOSE && is >= CLOSE) { chat(p, a, b); Speech.note(p, a.f, Component.literal(a.r.name + " and " + b.r.name + " are close friends now").withColor(0xFFB0D8)); Life.particles(a.f, "minecraft:heart", 4); Life.particles(b.f, "minecraft:heart", 4); }
	}

	static Life.S friend(ServerPlayer p, Life.S st, List<Life.S> crew) {
		Life.S best = null; int n = FRIENDS - 1;
		for (Life.S o : crew) if (o != st && o.lying == 0) { int k = friends(p, st.r.key, o.r.key); if (k > n) { n = k; best = o; } }
		return best;
	}

	/** a says something to b, and b answers */
	private static boolean chat(ServerPlayer p, Life.S a, Life.S b) {
		String s = line(a.r.key, "fr", "other", b.r.name), r = line(b.r.key, "re", "other", a.r.name);
		if (s == null || r == null || !Life.sayText(a, you(p, s), Chatter.Kind.IDLE)) return false;
		Life.sayText(b, you(p, r), Chatter.Kind.PACK);
		a.lookId = b.f.getId(); b.lookId = a.f.getId(); a.lookUntil = b.lookUntil = Life.now + 160;
		if (Life.free(a) && a.f.distanceTo(b.f) > 3) { Life.begin(a, "wander", 200); Life.go(a, b.f, 1.6, 0.65); }
		Life.face(a.f, a.r, "happy", 80); Life.face(b.f, b.r, "happy", 120);
		return true;
	}

	/** one of yours was hurt by a monster: whoever likes it best is beside it */
	static void hurt(LivingEntity e, LivingEntity by) {
		if (!(e instanceof TamableAnimal f) || by == null || !(f.getOwner() instanceof ServerPlayer p) || !Roster.ready()) return;
		Life.S st = Life.state(f);
		Mine m = mine(p);
		if (st == null || Life.now - m.lastHelp < 500 || by == p) return;
		st.owner = p;
		List<Life.S> crew = Life.crew(p);
		Life.S o = friend(p, st, crew);
		if (o == null || o.f.distanceTo(f) > 16 || o.f.isOrderedToSit()) return;
		m.lastHelp = Life.now;
		f.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 80, 0, true, false)); f.heal(4);
		Life.particles(f, "minecraft:heart", 3);
		o.lookId = by.getId(); o.lookUntil = Life.now + 60;
		if (Foes.caught(by, p) && o.f.getTarget() == null && ChaosGem.score(p.level().getServer(), o.f, "bm.fmode") != 2) o.f.setTarget(by);
		closer(p, st, o, 2); Team.covered(p, st, o);
	}
	/** (Town: as.hint) it's something to ask for, and you haven't been told */
	static boolean wants(ServerPlayer p, String key) { H h = ALL.get(key); Bonds.Memo m = Bonds.peek(p.getUUID(), key); return h != null && !h.wishes.isEmpty() && m != null && m.wish < 0 && (m.wishDay < 0 || m.wishDay <= day(p) - 3) && asked(p) == null; }

	// ------------------------------------------------------------------------------------------------ what's on its mind, aloud
	static final Map<String, String> NAMES = Map.ofEntries(Map.entry("p199_kingdom", "the Underwater Kingdom"), Map.entry("leo_fort", "the Seawatch"), Map.entry("tul_ship", "Tullius's ship"), Map.entry("om_palace", "Omega's palace"),
		Map.entry("black_market", "the Black Market"), Map.entry("db_snow", "the Frozen Folly"), Map.entry("db_witch", "the Hexen Hollow"), Map.entry("db_shark", "the Drowned Gate"), Map.entry("p2_brood", "the Broodmother's Nest"),
		Map.entry("p2_frost", "the Frostbound Spire"), Map.entry("p2_tide", "the Sunken Throne"), Map.entry("p2_hex", "the Hexbound Cathedral"), Map.entry("p2_keep", "Wilfrey's Keep"), Map.entry("p2_lucky", "the Gilded Roost"),
		Map.entry("graveyard", "that old graveyard"), Map.entry("frog_hut", "the frog's hut"), Map.entry("crash_site", "the crash site"), Map.entry("mothership", "the Mothership"), Map.entry("red_mothership", "the Dreadnought"),
		Map.entry("sword_shrine", "the sword's shrine"), Map.entry("p200_colossus_forge", "the Colossus's Forge"), Map.entry("p200_ember_outpost", "the Ember Outpost"), Map.entry("p200_observatory", "the Observatory"),
		Map.entry("p200_void_outpost", "the Void Outpost"), Map.entry("dim:undercrown", "the Undercrown"), Map.entry("dim:hollow", "the Hollow Throne"), Map.entry("dim:armada", "the Armada"), Map.entry("dim:gutter", "the Gutter"));

	/** 3.6f: /bmcompanion hum [tune] - Emma, near p, hums it now ("": as she pleases) */
	public static boolean hum(ServerPlayer p, String tune) {
		for (Life.S st : Life.crew(p)) if (st.r.key.equals("emma")) {
			Speech.say(st.f, st.r, "♪ hm hm hmm~ ♪" + (tune.isEmpty() ? "" : "|" + tune), p, Chatter.Kind.SCENE);
			Life.startHum(st, 110);
			return true;
		}
		return false;
	}

	/** (Idle: a thought aloud) one of these, if there's one to say: a memory, a friend, a mood, a craving */
	static boolean thought(ServerPlayer p, List<Life.S> crew) {
		if (!Chatter.open(p, Chatter.Kind.IDLE)) return false;
		if (Life.chance(0.14)) for (Life.S st : crew) if (st.r.key.equals("emma") && st.lying == 0 && st.scene == null && st.f.getTarget() == null && Life.now >= st.hummingUntil && Travelling.playing(p).isEmpty()) {      // (3.6c/4.1g: Emma, humming to herself)
			if (!Life.sayText(st, Life.chance(0.5) ? "♪ hm hm hmm~ ♪" : "♪ la la la~ ♪", Chatter.Kind.IDLE)) break;
			Life.startHum(st, 110);
			return true;
		}
		if (Life.chance(0.4) && Town.thought(p, crew)) return true;                                 // (what's on its mind today: a bad night, a row, a birthday)
		if (Life.chance(0.4) && Squabbles.start(p)) return true;
		if (Life.chance(0.45) && talk(p, "any", "any", crew)) return true;                       // (two of them, with something to say to each other)
		List<Life.S> up = new ArrayList<>();
		for (Life.S st : crew) if (ALL.containsKey(st.r.key) && st.lying == 0 && st.scene == null) up.add(st);
		Life.S st = Life.pick(up);
		if (st == null) return false;
		Bonds.Memo me = memo(st);
		long today = day(p);
		double r = ThreadLocalRandom.current().nextDouble();
		if (r < 0.34) {                                                              // a memory (not today's)
			List<String[]> mem = new ArrayList<>();
			for (var e : me.places.entrySet()) if (e.getValue() < today && NAMES.containsKey(e.getKey())) mem.add(new String[] { "r.place", "place", NAMES.get(e.getKey()) });
			for (var e : me.moments.entrySet()) if (e.getValue() < today) {
				if (e.getKey().startsWith("boss:")) for (int i = 0; i < 2; i++) mem.add(new String[] { "r.boss", "boss", e.getKey().substring(5) });
				else if (!e.getKey().startsWith("wish:")) mem.add(new String[] { "r." + e.getKey(), "", "" });      // (those are Town.thought's: as.mem)
			}
			if (!mem.isEmpty()) { String[] k = mem.get(ThreadLocalRandom.current().nextInt(mem.size())); st.lookId = p.getId(); st.lookUntil = Life.now + 80; return say(st, k[0], Chatter.Kind.IDLE, k[1], k[2]); }
		}
		if (r < 0.6) { Life.S o = friend(p, st, crew); if (o != null && o.f.distanceTo(st.f) < 16 && o.scene == null) return chat(p, st, o); }
		if (r < 0.74 && me.mood <= -30) return say(st, "low", Chatter.Kind.IDLE);
		if (r < 0.74 && me.mood >= 45) return say(st, "high", Chatter.Kind.IDLE);
		if (r < 0.9 && !me.foundFavFood && me.lastFedDay != p.level().getDefaultClockTime() / 24000L) return say(st, "hint", Chatter.Kind.IDLE);      // (never once it's eaten today)
		return false;
	}

	private static void mood(ServerPlayer p, Mine m, List<Life.S> crew) {
		m.lastMood = Life.now;
		Life.S st = Life.pick(crew);
		if (st == null || st.lying != 0 || st.scene != null) return;
		int mo = memo(st).mood;
		if (mo <= -30) { Life.face(st.f, st.r, "sad", 160); if (!Life.busy(st)) Life.gesture(st.f, "lean", 60, -1); }
		else if (mo >= 45 && Habits.may(st, "glad")) { Habits.did(st, "glad"); Life.face(st.f, st.r, "happy", 160); if (!Life.busy(st)) Life.gesture(st.f, Life.chance(0.5) ? "hop" : "spin", 20, -1); Life.particles(st.f, "minecraft:note", 2); }
	}

	static void remember(ServerPlayer p, String what) { if (what.equals("close")) News.add(p.getUUID(), "close", "", "", Life.crew(p).stream().filter(s -> s.f.distanceTo(p) < 40).map(s -> s.r.key).toList());
		for (Life.S st : Life.crew(p)) if (st.f.distanceTo(p) < 40) { memo(st).moments.merge(what, day(p), (a, b) -> b); if (memo(st).moments.size() > 60) memo(st).moments.remove(memo(st).moments.entrySet().stream().min(Map.Entry.comparingByValue()).get().getKey()); } Bonds.touch(); }

	/** a boss beaten with them there: the owner: "Defeating bosses with followers should grant large bond XP boosts" */
	static void beaten(ServerPlayer p, String name, boolean major) {
		List<Life.S> crew = Life.crew(p);
		crew.removeIf(st -> st.f.distanceTo(p) > 48);
		remember(p, "boss:" + name);
		News.add(p.getUUID(), "boss", name, "", crew.stream().map(s -> s.r.key).toList());
		for (Life.S st : crew) Ties.feel(p.getUUID(), st.r.key, "buzz", the(name), major ? 18000 : 9000);
		for (Life.S st : crew) {
			Bonds.Memo m = memo(st);
			if (Life.now - m.lastBossGain < 2400) continue;
			m.lastBossGain = Life.now;
			int n = major ? 50 : 25;
			feel(st, 30); Memory.gain(st, n);
			Speech.note(p, st.f, Component.literal("+" + n + " bond").withColor(0xFFE066));
		}
		for (int i = 0; i < crew.size(); i++) for (int j = i + 1; j < crew.size(); j++) closer(p, crew.get(i), crew.get(j), 8);
	}

	/** (the rest, without lines of their own to say: a boss's bond for every follower of yours near) */
	static void beatenRest(ServerPlayer p, boolean major) {
		for (TamableAnimal f : net.blackmarket.companion.body.Crew.mine(p, 48)) {
			if (Roster.of(f) != null) continue;
			var i = net.blackmarket.companion.body.Crew.info(f);
			Bonds.Memo m = Bonds.of(p.getUUID(), i.key());
			if (Life.now - m.lastBossGain < 2400) continue;
			m.lastBossGain = Life.now;
			Bonds.gain(p.getUUID(), i.key(), major ? 50 : 25);
			Speech.note(p, f, Component.literal("+" + (major ? 50 : 25) + " bond").withColor(0xFFE066));
		}
	}

	// ------------------------------------------------------------------------------------------------ talks about a place
	/** two or three of them with something to say to each other: about where they are, or (3.5w, "any") about anything at all. The two Gems and
	 *  Pearlman too, who have no page of their own here. True: they did */
	static boolean talk(ServerPlayer p, String group, String at, List<Life.S> crew) {
		Mine m = mine(p);
		if (Life.now - m.lastTalk < 2400 || !Chatter.quiet(p) || !Chatter.open(p, Chatter.Kind.IDLE)) return false;
		Map<String, TamableAnimal> here = new HashMap<>();
		for (TamableAnimal f : net.blackmarket.companion.body.Crew.mine(p, 16)) {
			Life.S st = Life.STATES.get(f);
			if (st != null && (st.lying != 0 || st.scene != null)) continue;
			here.putIfAbsent(st != null ? st.r.key : net.blackmarket.companion.body.Crew.info(f).key(), f);
		}
		List<Talk> fits = new ArrayList<>();
		for (Talk t : TALKS) {
			if (!t.place.equals(group) && !t.place.equals(at) || !here.keySet().containsAll(t.who)) continue;
			Long was = m.talked.get(t.says.get(0)[1]);
			if (was == null || was < day(p) - 3) fits.add(t);
		}
		if (fits.isEmpty()) return false;
		// (3.7f: one they've never had, or had longest ago)
		java.util.Collections.shuffle(fits);
		Talk t = java.util.Collections.max(fits, java.util.Comparator.comparingInt(x -> Heard.ago(x.says.get(0)[0], x.says.get(0)[1])));
		m.lastTalk = Life.now; m.talked.put(t.says.get(0)[1], day(p));
		int time = 60;
		for (String[] s : t.says) {
			TamableAnimal f = here.get(s[0]);
			Life.S st = Life.STATES.get(f);
			String line = you(p, s[1]);
			if (st != null) Life.sayText(st, line, Chatter.Kind.PACK);
			else { var i = net.blackmarket.companion.body.Crew.info(f); Speech.say(f, i.key(), i.name(), i.color(), line, p, Chatter.Kind.PACK); }
			time += Chatter.ticks(s[1]);
		}
		TamableAnimal lead = here.get(t.who.get(0));
		for (String w : t.who) {
			TamableAnimal f = here.get(w), o = f == lead ? here.get(t.who.get(1)) : lead;
			Life.S st = Life.STATES.get(f);
			if (st == null) { f.getLookControl().setLookAt(o, 40, 40); continue; }
			st.lookId = o.getId(); st.lookUntil = Life.now + time;
			if (Life.free(st) && f.distanceTo(o) > 3.5) { Life.begin(st, "wander", Math.min(time, 400)); Life.go(st, o, 2.0, 0.65); }
			for (String x : t.who) if (!x.equals(w) && Life.STATES.get(here.get(x)) instanceof Life.S b && w.compareTo(x) < 0) closer(p, st, b, 4);
		}
		return true;
	}

	// ------------------------------------------------------------------------------------------------ its own music
	private static final Map<String, String> SONGS = Map.ofEntries(Map.entry("bm:emma", "emma"), Map.entry("bm:killerwatt", "kw"), Map.entry("bm:democratus", "demo"), Map.entry("bm:apophiss", "apo"), Map.entry("bm:tullius", "tul"),
		Map.entry("bm:omega", "omega"), Map.entry("bm:sovereign", "sovereign"), Map.entry("bm:gdoodle", "gdoodle"), Map.entry("bm:medley", "neighbor"), Map.entry("bm:aurel", "lightbringer"), Map.entry("bm:pxapo", "glitch"),
		Map.entry("minecraft:pigstep", "ashur"), Map.entry("minecraft:chirp", "chef"), Map.entry("minecraft:otherside", "capshun"), Map.entry("minecraft:far", "keeper"), Map.entry("minecraft:relic", "ava"), Map.entry("minecraft:mellohi", "pistachio"));

	static String playing(ServerLevel level, BlockPos at, int r) {
		int cx = at.getX() >> 4, cz = at.getZ() >> 4;
		for (int x = cx - 1; x <= cx + 1; x++) for (int z = cz - 1; z <= cz + 1; z++) {
			if (!level.hasChunk(x, z)) continue;
			for (BlockEntity be : level.getChunk(x, z).getBlockEntities().values())
				if (be instanceof JukeboxBlockEntity j && be.getBlockPos().distSqr(at) < r * r && j.getSongPlayer().isPlaying()) {
					var song = j.getSongPlayer().getSong();
					var id = song == null ? null : level.registryAccess().lookupOrThrow(Registries.JUKEBOX_SONG).getKey(song);
					if (id != null) return id.toString();
				}
		}
		return "";
	}

	private static void music(ServerLevel level, ServerPlayer p, Mine m, List<Life.S> crew) {
		String id = playing(level, p.blockPosition(), 20);
		if (id.isEmpty()) id = Travelling.playing(p);                               // (3.5x: or on the Travelling Jukebox)
		if (id.equals(m.songId)) return;
		m.songId = id;
		if (!id.isEmpty() && Travelling.playing(p).isEmpty()) for (Life.S st : crew) if (st.r.key.equals("neighbor")) Travelling.heard(p, id, st);
		// (one of theirs that they can't stand)
		if (!id.isEmpty()) for (Life.S st : crew) if (st.lying == 0 && RoomLife.ear(st.r.key, id) < 0 && st.f.distanceTo(p) < 16) {
			boolean stern = Modes.stern(st.f);
			if (!Life.busy(st)) Life.gesture(st.f, "shake", 34, -1);
			Life.face(st.f, st.r, stern ? "angry" : "worried", 160);
			RoomDays.owe(p, st.f, st.r.key, "jk.hate", stern ? "angry" : "worried");
		}
		String who = SONGS.get(id);
		if (who == null) return;
		for (Life.S st : crew) {
			if (!st.r.key.equals(who) || st.lying != 0) continue;
			if (!say(st, "disc", Chatter.Kind.ANSWER)) return;
			Life.face(st.f, st.r, "love", 200);
			if (!Life.busy(st)) Life.gesture(st.f, "spin", 24, -1);
			Life.particles(st.f, "minecraft:note", 10); Life.particles(st.f, "minecraft:heart", 4);
			if (Life.now - m.song > 6000) { m.song = Life.now; feel(st, 25); Memory.gain(st, 8); }
			if (id.startsWith("bm:")) award(p, "theme_" + who);
			for (Life.S o : crew) if (o != st) { o.lookId = st.f.getId(); o.lookUntil = Life.now + 80; }
		}
	}

	static void award(ServerPlayer p, String id) {
		var a = p.level().getServer().getAdvancements().get(Identifier.fromNamespaceAndPath("bmcompanion", id));
		if (a != null) p.getAdvancements().award(a, "done");
	}

	// ------------------------------------------------------------------------------------------------ Kindred & Bond 30 Tiers
	private static void gifts(ServerLevel level, ServerPlayer p, List<Life.S> crew, boolean fight) {
		long today = day(p);
		for (Life.S st : crew) {
			H h = ALL.get(st.r.key);
			Bonds.Memo me = memo(st);
			int lv = Roster.bondLevel(me.pts);
			// Level 6 (Kindred): Personal Keepsake & passive effect
			if (h != null && h.gift != null && lv >= 6) {
				if (!me.kindred && !fight && st.f.distanceTo(p) < 8 && Chatter.quiet(p) && st.lying == 0 && Life.sayText(st, you(p, h.gift.say), Chatter.Kind.ANSWER)) {
					me.kindred = true; Bonds.touch();
					Life.give(p, keepsake(st.r, h.gift, p));
					st.lookId = p.getId(); st.lookUntil = Life.now + 200;
					if (!Life.busy(st)) Life.gesture(st.f, "bow", 40, p.getId());
					Life.face(st.f, st.r, "love", 200); Life.particles(st.f, "minecraft:heart", 14); Life.particles(st.f, "minecraft:end_rod", 20);
					Life.at(p, "playsound minecraft:ui.toast.challenge_complete player @a[distance=..16] ~ ~ ~ 0.7 1.2");
					Speech.note(p, st.f, Component.literal("Kindred (Bond 6). " + h.gift.name + " is yours").withColor(0xFFE066));
					award(p, "kindred");
					boolean all = true;
					for (String k : ALL.keySet()) { Bonds.Memo o = Bonds.peek(p.getUUID(), k); all &= o != null && o.kindred; }
					if (all) award(p, "kindred_all");
					return;
				}
				if (me.kindred && st.f.distanceTo(p) < 32 && (when(level, p, h.gift.when) || spirits(me))) effect(p, h.gift.effect, spirits(me));
				if (me.kindred && spirits(me) && !fight && Life.now % 200 < 20 && st.lying == 0) Life.at(st.f, "particle minecraft:wax_on ~ ~0.9 ~ 0.3 0.4 0.3 0 2");
			}
			// Level 12 (Devoted): Combat Synergy Boost (+attack / -20% damage taken near owner)
			if (lv >= 12 && st.f.isAlive() && st.f.distanceTo(p) < 24 && Life.now % 40 == 0) {
				st.f.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 120, 0, true, false, false));
				st.f.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 120, 0, true, false, false));
			}
			// Level 18 (Soulbound): Framed Self-Portrait (vanilla-safe Painting with custom ITEM_MODEL)
			if (lv >= 18 && !me.portrait && !fight && st.f.distanceTo(p) < 8 && Chatter.quiet(p) && st.lying == 0) {
				me.portrait = true; Bonds.touch();
				Life.give(p, portrait(st.r, h != null ? h.gift : null, p));
				st.lookId = p.getId(); st.lookUntil = Life.now + 180;
				if (!Life.busy(st)) Life.gesture(st.f, "bow", 36, p.getId());
				Life.face(st.f, st.r, "love", 180); Life.particles(st.f, "minecraft:heart", 10);
				Life.at(p, "playsound minecraft:ui.toast.challenge_complete player @a[distance=..16] ~ ~ ~ 0.7 1.35");
				Speech.note(p, st.f, Component.literal("Soulbound (Bond 18). " + st.r.name + " gave you their Framed Portrait!").withColor(0xFFE066));
				return;
			}
			// Level 24 (Legendary): Second Wind — once per in-game day when owner drops to 3 hearts or below
			if (lv >= 24 && me.secondWindDay != today && p.isAlive() && p.getHealth() <= 6.0f && st.f.isAlive() && st.f.distanceTo(p) < 24) {
				me.secondWindDay = today; Bonds.touch();
				p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 240, 1, true, false, true));
				p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 1, true, false, true));
				Life.particles(st.f, "minecraft:end_rod", 16);
				Life.at(p, "playsound minecraft:entity.player.levelup player @a[distance=..16] ~ ~ ~ 0.8 1.25");
				Speech.note(p, st.f, Component.literal("Second Wind! " + st.r.name + " steadies you.").withColor(0xFFE066));
			}
			// Level 30 (Eternal): Matching Follower Cosmetic unlocked in Rat Pack
			if (lv >= 30 && !me.cosmetic && !fight && st.f.distanceTo(p) < 10 && st.lying == 0) {
				me.cosmetic = true; Bonds.touch();
				st.lookId = p.getId(); st.lookUntil = Life.now + 200;
				if (!Life.busy(st)) Life.gesture(st.f, "cheer", 40, p.getId());
				Life.face(st.f, st.r, "love", 220); Life.particles(st.f, "minecraft:heart", 16); Life.particles(st.f, "minecraft:end_rod", 24);
				Life.at(p, "playsound minecraft:ui.toast.challenge_complete player @a[distance=..16] ~ ~ ~ 0.8 1.15");
				Speech.note(p, st.f, Component.literal("Eternal Bond (Bond 30)! " + st.r.name + "'s Matching Cosmetic unlocked in your Rat Pack.").withColor(0xFFE066));
				return;
			}
			// Level 100: an heirloom (Heirlooms)
			if (lv >= 100 && !me.bond100 && !fight && st.f.distanceTo(p) < 10 && st.lying == 0 && Heirlooms.give(p, st.f, st.r.key, st.r.name, 0xFFE066, me)) return;
		}
		// 8.3k: Full Claude-parity bond milestone rewards (Bond 6/12/18/24/30/100) for all Java-native followers (World's End, Cerulean Maw, Lyra, Pipshark, Chubby, Sir Sizzle, Senor Weevil, The Bloop, Kitsie, Aurelius-IX, etc.)
		giftsExtra(level, p, fight, today);
	}

	private static void giftsExtra(ServerLevel level, ServerPlayer p, boolean fight, long today) {
		for (TamableAnimal f : net.blackmarket.companion.body.Crew.mine(p, 32)) {
			if (Roster.of(f) != null || !f.isAlive()) continue;
			var info = net.blackmarket.companion.body.Crew.info(f);
			if (info == null) continue;
			String key = info.key();
			String name = info.name();
			int col = info.color();
			// 8.3k: Ensure recruit story advancement (and shiny advancement if already unlocked) are awarded cleanly
			var recAdv = level.getServer().getAdvancements().get(Identifier.fromNamespaceAndPath("bm", "story/" + key + "_friend"));
			if (recAdv != null && !p.getAdvancements().getOrStartProgress(recAdv).isDone()) {
				for (String c : p.getAdvancements().getOrStartProgress(recAdv).getRemainingCriteria()) p.getAdvancements().award(recAdv, c);
			}
			if (net.blackmarket.companion.ui.Dex.hasShiny(level.getServer(), p, key)) {
				var shAdv = level.getServer().getAdvancements().get(Identifier.fromNamespaceAndPath("bm", "story/shiny_" + key));
				if (shAdv != null && !p.getAdvancements().getOrStartProgress(shAdv).isDone()) {
					for (String c : p.getAdvancements().getOrStartProgress(shAdv).getRemainingCriteria()) p.getAdvancements().award(shAdv, c);
				}
			}
			H h = ALL.get(key);
			Bonds.Memo me = Bonds.of(p.getUUID(), key);
			int lv = Roster.bondLevel(me.pts);
			// Level 6 (Kindred): Personal Keepsake + passive effect + letter
			if (h != null && h.gift != null && lv >= 6) {
				if (!me.kindred && !fight && f.distanceTo(p) < 8 && Chatter.quiet(p)) {
					me.kindred = true; Bonds.touch();
					Speech.say(f, key, name, col, you(p, h.gift.say), p, Chatter.Kind.ANSWER);
					Life.give(p, keepsake(key, name, col, h.gift, p));
					Life.particles(f, "minecraft:heart", 14); Life.particles(f, "minecraft:end_rod", 20);
					Life.at(p, "playsound minecraft:ui.toast.challenge_complete player @a[distance=..16] ~ ~ ~ 0.7 1.2");
					Speech.note(p, f, Component.literal("Kindred (Bond 6). " + h.gift.name + " is yours").withColor(0xFFE066));
					award(p, "kindred");
					return;
				}
				if (me.kindred && f.distanceTo(p) < 32 && (when(level, p, h.gift.when) || spirits(me))) effect(p, h.gift.effect, spirits(me));
				if (me.kindred && spirits(me) && !fight && Life.now % 200 < 20) Life.at(f, "particle minecraft:wax_on ~ ~0.9 ~ 0.3 0.4 0.3 0 2");
			}
			// Level 12 (Devoted): Combat Synergy Boost (+attack / -20% damage taken near owner)
			if (lv >= 12 && f.distanceTo(p) < 24 && Life.now % 40 == 0) {
				f.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 120, 0, true, false, false));
				f.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 120, 0, true, false, false));
			}
			// Level 18 (Soulbound): Framed Self-Portrait (vanilla-safe Painting with custom ITEM_MODEL)
			if (lv >= 18 && !me.portrait && !fight && f.distanceTo(p) < 8 && Chatter.quiet(p)) {
				me.portrait = true; Bonds.touch();
				Life.give(p, portrait(key, name, col, h != null ? h.gift : null, p));
				Life.particles(f, "minecraft:heart", 10);
				Life.at(p, "playsound minecraft:ui.toast.challenge_complete player @a[distance=..16] ~ ~ ~ 0.7 1.35");
				Speech.note(p, f, Component.literal("Soulbound (Bond 18). " + name + " gave you their Framed Portrait!").withColor(0xFFE066));
				return;
			}
			// Level 24 (Legendary): Second Wind
			if (lv >= 24 && me.secondWindDay != today && p.isAlive() && p.getHealth() <= 6.0f && f.distanceTo(p) < 24) {
				me.secondWindDay = today; Bonds.touch();
				p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 240, 1, true, false, true));
				p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 1, true, false, true));
				Life.particles(f, "minecraft:end_rod", 16);
				Life.at(p, "playsound minecraft:entity.player.levelup player @a[distance=..16] ~ ~ ~ 0.8 1.25");
				Speech.note(p, f, Component.literal("Second Wind! " + name + " steadies you.").withColor(0xFFE066));
			}
			// Level 30 (Eternal): Matching Follower Cosmetic unlocked in Rat Pack
			if (lv >= 30 && !me.cosmetic && !fight && f.distanceTo(p) < 10) {
				me.cosmetic = true; Bonds.touch();
				Life.particles(f, "minecraft:heart", 16); Life.particles(f, "minecraft:end_rod", 24);
				Life.at(p, "playsound minecraft:ui.toast.challenge_complete player @a[distance=..16] ~ ~ ~ 0.8 1.15");
				Speech.note(p, f, Component.literal("Eternal Bond (Bond 30)! " + name + "'s Matching Cosmetic unlocked in your Rat Pack.").withColor(0xFFE066));
				return;
			}
			// Level 100: Bond 100 Heirloom
			if (lv >= 100 && !me.bond100 && !fight && f.distanceTo(p) < 10 && Heirlooms.give(p, f, key, name, col, me)) return;
		}
	}

	private static boolean when(ServerLevel level, ServerPlayer p, String w) {
		String bio = level.getBiome(p.blockPosition()).unwrapKey().map(k -> k.identifier().getPath()).orElse(""), dim = level.dimension().identifier().getPath();
		return switch (w) {
			case "low" -> p.getHealth() < p.getMaxHealth() * 0.5f;
			case "night" -> dim.equals("overworld") && level.getDefaultClockTime() % 24000L >= 13000;
			case "snow" -> bio.contains("snow") || bio.contains("frozen") || bio.contains("ice");
			case "storm" -> level.isRaining();
			case "hot" -> bio.contains("desert") || bio.contains("badlands") || bio.contains("savanna") || dim.equals("the_nether");
			case "cave" -> !level.canSeeSky(p.blockPosition().above()) && p.getBlockY() < level.getSeaLevel();
			case "water" -> p.isInWater();
			case "forest" -> bio.contains("forest") || bio.contains("taiga") || bio.contains("jungle") || bio.contains("grove");
			case "hungry" -> p.getFoodData().getFoodLevel() < 10;
			case "end" -> dim.equals("the_end");
			case "home" -> { var r = p.getRespawnConfig(); yield r != null && r.respawnData().dimension().equals(level.dimension()) && r.respawnData().pos().distSqr(p.blockPosition()) < 32 * 32; }
			default -> true;
		};
	}

	/**
	 * IN HIGH SPIRITS (the owner chose it): somebody Kindred who's happy too. What its keepsake does for you it does whatever the weather or the hour, and a level stronger; and its duo moves are ready half as soon again (body/Pairs). It goes when the mood does, and it's never the worse for being low
	 */
	static final int HIGH = 45;
	static boolean spirits(Bonds.Memo m) { return m != null && m.kindred && m.mood >= HIGH; }
	public static boolean spirits(net.minecraft.world.entity.Entity f) { return f instanceof net.minecraft.world.entity.TamableAnimal t && Life.STATES.get(t) instanceof Life.S st && st.owner != null && spirits(Bonds.peek(st.owner.getUUID(), st.r.key)); }

	private static void effect(ServerPlayer p, String e, boolean high) {
		if (e.equals("saturation")) { if (Life.now % 200 == 0) p.getFoodData().eat(1, 0.5f); return; }
		Holder<MobEffect> h = switch (e) {
			case "speed" -> MobEffects.SPEED; case "resistance" -> MobEffects.RESISTANCE; case "haste" -> MobEffects.HASTE; case "strength" -> MobEffects.STRENGTH; case "breath" -> MobEffects.WATER_BREATHING;
			case "night_vision" -> MobEffects.NIGHT_VISION; case "regen", "glowless_regen" -> MobEffects.REGENERATION; case "fire_res" -> MobEffects.FIRE_RESISTANCE; case "jump_boost" -> MobEffects.JUMP_BOOST;
			case "dolphin" -> MobEffects.DOLPHINS_GRACE; case "slow_fall" -> MobEffects.SLOW_FALLING; default -> MobEffects.LUCK;
		};
		// (a level more only where a level is anything: two of night vision is one)
		int amp = high && (h == MobEffects.SPEED || h == MobEffects.HASTE || h == MobEffects.STRENGTH || h == MobEffects.REGENERATION || h == MobEffects.JUMP_BOOST || h == MobEffects.RESISTANCE || h == MobEffects.LUCK) ? 1 : 0;
		var has = p.getEffect(h);
		if (has == null || has.getAmplifier() < amp || has.getAmplifier() == amp && has.getDuration() < (h == MobEffects.NIGHT_VISION ? 260 : 60)) p.addEffect(new MobEffectInstance(h, h == MobEffects.NIGHT_VISION ? 400 : 120, amp, true, false, true));
	}

	/** paper, wearing the thing's look: it can't be placed, eaten or used up by mistake */
	private static ItemStack keepsake(Roster.F r, Gift g, ServerPlayer p) {
		return keepsake(r.key, r.name, r.col, g, p);
	}

	private static ItemStack keepsake(String key, String name, int col, Gift g, ServerPlayer p) {
		ItemStack it = new ItemStack(Items.PAPER);
		it.set(DataComponents.ITEM_MODEL, Identifier.withDefaultNamespace(g.item));
		it.set(DataComponents.CUSTOM_NAME, Component.literal(g.name).withStyle(s -> s.withColor(col).withBold(true).withItalic(false)));
		it.set(DataComponents.MAX_STACK_SIZE, 1);
		it.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		List<Component> lore = new ArrayList<>();
		for (String l : wrap(you(p, g.letter), 40)) lore.add(Component.literal(l).withStyle(s -> s.withColor(0xE8DCC8).withItalic(true)));
		lore.add(Component.empty());
		lore.add(Component.literal("Kindred: ").withStyle(s -> s.withColor(0xFFE066).withItalic(false)).append(Component.literal("with " + name + " near you, " + perk(g)).withStyle(s -> s.withColor(0xAAAAAA).withItalic(false))));
		it.set(DataComponents.LORE, new ItemLore(lore));
		CompoundTag t = new CompoundTag(); t.putString("bm_keepsake", key);
		it.set(DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(t));
		return it;
	}

	/** 8.3e: Admin command `/bmcompanion keepsake <follower>` to recover a lost Kindred bond keepsake (e.g. `emma`, `kitsy`). */
	public static com.mojang.brigadier.builder.LiteralArgumentBuilder<net.minecraft.commands.CommandSourceStack> keepsakeCommand() {
		return net.minecraft.commands.Commands.literal("keepsake")
			.requires(net.minecraft.commands.Commands.hasPermission(new net.minecraft.server.permissions.PermissionCheck.Require(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)))
			.then(net.minecraft.commands.Commands.argument("follower", net.minecraft.commands.arguments.StringArgument.word()).executes(ctx -> {
				ServerPlayer p = ctx.getSource().getPlayerOrException();
				String key = net.minecraft.commands.arguments.StringArgument.getString(ctx, "follower").toLowerCase(java.util.Locale.ROOT);
				load();
				H h = ALL.get(key);
				Roster.F r = Roster.get(key);
				var ci = r == null ? net.blackmarket.companion.body.Crew.named(key) : null;
				if (h == null || h.gift == null || (r == null && ci == null)) {
					ctx.getSource().sendFailure(Component.literal("Unknown follower keepsake '" + key + "'. Example: /bmcompanion keepsake emma"));
					return 0;
				}
				String name = r != null ? r.name : ci.name();
				int col = r != null ? r.col : ci.color();
				Life.give(p, keepsake(key, name, col, h.gift, p));
				ctx.getSource().sendSuccess(() -> Component.literal("Gave " + name + "'s Kindred keepsake: " + h.gift.name).withColor(col), false);
				return 1;
			}));
	}

	// ================================================================ 8.2f: Kindred Keepsakes on the Rat Pack (Passives tab)
	public static final String KEEPSAKE_PRE = "keepsake:";

	public static String keepsakeKey(ItemStack st) {
		if (st == null || st.isEmpty()) return "";
		var cd = st.get(DataComponents.CUSTOM_DATA);
		return cd == null ? "" : cd.copyTag().getStringOr("bm_keepsake", "");
	}

	public static boolean isKeepsake(ItemStack st) { return !keepsakeKey(st).isEmpty(); }

	public static boolean putKeepsake(ServerPlayer p, ItemStack it) {
		String key = keepsakeKey(it);
		if (key.isEmpty()) return false;
		String sid = KEEPSAKE_PRE + key;
		if (Stash.count(p, sid) > 0) {
			p.sendOverlayMessage(Component.literal("That Kindred keepsake is already on your Rat Pack.").withColor(0xE8D8B0));
			return true;
		}
		Stash.add(p, sid, it.split(1));
		return true;
	}

	public static boolean takeKeepsake(ServerPlayer p, String iid) {
		if (iid == null || !iid.startsWith(KEEPSAKE_PRE)) return false;
		ItemStack out = Stash.take(p, iid, 1);
		if (out.isEmpty()) return false;
		if (!p.getInventory().add(out) || !out.isEmpty()) Stash.add(p, iid, out);
		return true;
	}

	public static void keepsakeEntries(ServerPlayer p, net.minecraft.nbt.ListTag list) {
		List<String> keys = Stash.keys(p, KEEPSAKE_PRE);
		if (keys.isEmpty()) return;
		var ops = net.minecraft.resources.RegistryOps.create(net.minecraft.nbt.NbtOps.INSTANCE, p.level().getServer().registryAccess());
		for (String sid : keys) {
			int n = Stash.count(p, sid);
			if (n <= 0) continue;
			ItemStack shown = Stash.show(p, sid);
			if (shown.isEmpty()) continue;
			var tc = shown.getHoverName().getStyle().getColor();
			int col = tc != null ? tc.getValue() : 0xFFE066;
			CompoundTag c = new CompoundTag();
			c.putString("iid", sid);
			c.putString("cat", "rpas");
			c.putString("name", shown.getHoverName().getString());
			c.putInt("col", col);
			c.putInt("n", n);
			c.putString("kind", "item");
			c.putBoolean("use", false);
			c.putBoolean("takeOnly", true);
			c.putBoolean("on", true);
			ItemStack.CODEC.encodeStart(ops, shown).result().ifPresent(t -> c.put("item", t));
			list.add(c);
		}
	}

	/** 4.1d: Animal Crossing-style Framed Self-Portrait (vanilla Painting with custom ITEM_MODEL; harmlessly reverts to a vanilla Painting if mod/RP removed) */
	private static ItemStack portrait(Roster.F r, Gift g, ServerPlayer p) {
		return portrait(r.key, r.name, r.col, g, p);
	}

	private static ItemStack portrait(String key, String name, int col, Gift g, ServerPlayer p) {
		ItemStack it = new ItemStack(Items.PAINTING);
		it.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", "portrait_" + key));
		String poss = name.endsWith("s") ? name + "'" : name + "'s";
		it.set(DataComponents.CUSTOM_NAME, Component.literal(poss + " Framed Portrait").withStyle(s -> s.withColor(col).withBold(true).withItalic(false)));
		it.set(DataComponents.MAX_STACK_SIZE, 1);
		List<Component> lore = new ArrayList<>();
		String quote = g != null && g.letter != null && !g.letter.isEmpty() ? you(p, g.letter) : "\"Always by your side.\"";
		int dot = quote.indexOf('.');
		if (dot > 12 && dot < 72) quote = quote.substring(0, dot + 1);
		for (String l : wrap("\"" + quote.replace("\"", "") + "\"", 38)) lore.add(Component.literal(l).withStyle(s -> s.withColor(0xE8DCC8).withItalic(true)));
		lore.add(Component.empty());
		lore.add(Component.literal("Soulbound (Bond 18): ").withStyle(s -> s.withColor(0xFFE066).withItalic(false)).append(Component.literal("Place in an Item Frame to display.").withStyle(s -> s.withColor(0xAAAAAA).withItalic(false))));
		it.set(DataComponents.LORE, new ItemLore(lore));
		CompoundTag t = new CompoundTag(); t.putString("bm_portrait", key);
		it.set(DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(t));
		return it;
	}

	private static String perk(Gift g) {
		String e = switch (g.effect) { case "regen", "glowless_regen" -> "you slowly heal"; case "fire_res" -> "fire can't hurt you"; case "breath" -> "you breathe underwater"; case "dolphin" -> "you swim like a dolphin"; case "slow_fall" -> "you fall softly";
			case "night_vision" -> "you see in the dark"; case "saturation" -> "you're kept from going hungry"; case "luck" -> "you're luckier"; case "haste" -> "you work faster"; case "speed" -> "you run faster"; case "jump_boost" -> "you jump higher"; case "strength" -> "you hit harder"; default -> "you're tougher"; };
		String w = switch (g.when) { case "low" -> " when you're badly hurt"; case "night" -> " at night"; case "snow" -> " in the snow"; case "storm" -> " in the rain"; case "hot" -> " where it's hot"; case "cave" -> " underground"; case "water" -> " in water"; case "forest" -> " among trees";
			case "hungry" -> " when you're hungry"; case "end" -> " in the End"; case "home" -> " near your bed"; default -> ""; };
		return e + w + ".";
	}

	private static List<String> wrap(String s, int n) {
		List<String> out = new ArrayList<>(); StringBuilder b = new StringBuilder();
		for (String w : s.split(" ")) { if (b.length() + w.length() > n && b.length() > 0) { out.add(b.toString()); b.setLength(0); } if (b.length() > 0) b.append(' '); b.append(w); }
		if (b.length() > 0) out.add(b.toString());
		return out;
	}

	// ------------------------------------------------------------------------------------------------ what's on your mind?
	/** 99600 + its place in the list opens its page; the rest act on the page that's open */
	static final int CODE = 99600, YES = 99640, NOT_NOW = 99641, LET_GO = 99642;
	static List<String> keys() { return new ArrayList<>(ALL.keySet()); }
	/** (Dex) its favourite food, or null */
	public static String favourite(String key) { H h = ALL.get(key); return h == null || h.fav.isEmpty() ? null : h.fav; }
	public static int code(String key) { int i = keys().indexOf(key); return i < 0 ? -1 : CODE + i; }

	/** a press of one of these (Ui, and a typed /trigger): true if it was */
	public static boolean action(ServerPlayer p, int c) {
		if (RexVariants.action(p, c)) return true;
		if (c < CODE || c > LET_GO) return false;
		Mine m = mine(p);
		if (c < CODE + ALL.size()) { page(p, keys().get(c - CODE)); return true; }
		Life.S st = null;
		for (Life.S s : Life.crew(p)) if (s.r.key.equals(m.open)) st = s;
		if (st == null) return true;
		Bonds.Memo me = memo(st);
		H h = ALL.get(m.open);
		if (c == YES && me.wish < 0) {
			String busy = asked(p);
			if (busy != null) return true;
			me.wish = me.wishes % h.wishes.size(); Bonds.touch();
			Life.sayText(st, you(p, h.wishes.get(me.wish).go), Chatter.Kind.ANSWER);
			Life.face(st.f, st.r, "happy", 100);
			if (!Life.busy(st)) Life.gesture(st.f, "hop", 20, p.getId());
		} else if (c == LET_GO) { me.wish = -1; Bonds.touch(); }
		return true;
	}

	/** whose wish you've taken on, if any */
	private static String asked(ServerPlayer p) { for (String k : ALL.keySet()) { Bonds.Memo o = Bonds.peek(p.getUUID(), k); if (o != null && o.wish >= 0) return k; } return null; }

	private static MutableComponent t(String s, int col) { return Component.literal(s).withStyle(x -> x.withColor(col).withItalic(false)); }
	static ActionButton btn(Component l, String tip, int code, int w) {
		return new ActionButton(new CommonButtonData(l, tip.isEmpty() ? Optional.empty() : Optional.of(t(tip, 0xAAAAAA)), w), Optional.of(new StaticAction(new ClickEvent.RunCommand("/trigger bm.act set " + code))));
	}

	static boolean has(String key) { return ALL.containsKey(key); }
	static List<String> own(String key, String what) { var h = ALL.get(key); return h == null ? null : h.lines.get(what); }
	/** (Front) in a line */
	static String feeling(Life.S st) { int m = memo(st) == null ? 0 : memo(st).mood; return st.r.name + (m <= -60 ? " is having a hard time." : m <= -30 ? " is a bit low." : m >= 75 ? " is on top of the world." : m >= 45 ? " is in high spirits." : m >= 15 ? " is content." : " is all right."); }
	static void page(ServerPlayer p, String key) {
		Life.S st = null;
		for (Life.S s : Life.crew(p)) if (s.r.key.equals(key)) st = s;
		if (st == null) { p.sendOverlayMessage(Component.literal("They're not with you just now.").withColor(0xAAAAAA)); return; }
		mine(p).open = key;
		H h = ALL.get(key); Bonds.Memo me = memo(st);
		long today = day(p);
		String mood = me.mood <= -60 ? "having a hard time" : me.mood <= -30 ? "a bit low" : me.mood >= 75 ? "on top of the world" : me.mood >= 45 ? "in high spirits" : me.mood >= 15 ? "content" : "all right";
		List<Component> body = new ArrayList<>();
		String saying, busy = asked(p);
		List<ActionButton> b = new ArrayList<>();
		if (me.wish >= 0) {
			Wish w = h.wishes.get(me.wish);
			saying = w.go;
			b.add(btn(t("Let it go", 0xAAAAAA), "It won't mind. You can always ask again.", LET_GO, 150));
		} else if (me.wishDay > today - 3 && me.wishDay >= 0) saying = null;
		else {
			Wish w = h.wishes.get(me.wishes % h.wishes.size());
			saying = w.ask;
			if (busy == null) b.add(btn(t(w.label, 0x7AFF7A), "Take this on. Nothing's lost if you never get to it.", YES, 200));
			else body.add(t("(You've already promised " + Roster.get(busy).name + " something. One at a time.)", 0xAAAAAA));
		}
		body.add(0, saying == null ? t("Nothing they'd ask for just now. They're glad you did.", 0xE8DCC8) : t(you(p, saying), 0xFFFFFF));
		Life.S best = null; String bf = null; int n = FRIENDS - 1;
		for (String o : ALL.keySet()) if (!o.equals(key)) { int k = friends(p, key, o) ; if (Bonds.peek(p.getUUID(), pair(key, o)) != null && k > n) { n = k; bf = o; } }
		MutableComponent s = t("Feeling ", 0xAAAAAA).append(t(mood, me.mood <= -30 ? 0x8AB0FF : me.mood >= 45 ? 0xFFE066 : 0xFFFFFF)).append(t(".  Bond: ", 0xAAAAAA)).append(t(Roster.bondName(me.pts), 0x7AFF7A));
		if (me.met >= 0 || me.metGameDay >= 0 || me.minutesTogether > 0 || me.pts > 0) {
			int dTogether = Bonds.daysTogether(p.level().getServer(), me);
			s.append(t("  -  " + dTogether + (dTogether == 1 ? " day together" : " days together"), 0xAAAAAA));
		}
		body.add(s);
		if (Ties.why(p.getUUID(), key) != null) { String y = Ties.why(p.getUUID(), key); body.add(t(Character.toUpperCase(y.charAt(0)) + y.substring(1) + ".", 0xE8DCC8)); }
		if (Ties.cross(p.getUUID(), key) != null) body.add(t("Not speaking to " + Ties.name(Ties.cross(p.getUUID(), key)) + " just now. It'll pass.", 0xE09060));
		if (Town.birthday(key) >= 0) body.add(t("Birthday: ", 0xAAAAAA).append(t(Town.birthday(key) == 0 ? "today!" : "in " + Town.birthday(key) + (Town.birthday(key) == 1 ? " day" : " days") + ".", Town.birthday(key) == 0 ? 0xFFE066 : 0xFFFFFF)));
		if (bf != null) body.add(t("Closest to ", 0xAAAAAA).append(t(Roster.get(bf) == null ? bf : Roster.get(bf).name, 0xFFB0D8)).append(t(n >= CLOSE ? " (close friends)." : ".", 0xAAAAAA)));
		String with = Ensemble.line(key); if (!with.isEmpty()) body.add(t("Fights well with: ", 0xAAAAAA).append(t(with + ".", 0xB8E0A0)));
		body.add(me.foundFavFood ? t("Favourite food: ", 0xAAAAAA).append(Component.translatable(BuiltInRegistries.ITEM.getValue(Identifier.parse(h.fav)).getDescriptionId()).withColor(0xFFE066)) : t("Favourite food: you haven't found it yet. Listen for hints.", 0xAAAAAA));
		b.add(btn(t("Another time", 0xAAAAAA), "", NOT_NOW, 150));
		var common = new CommonDialogData(t(st.r.name, st.r.col).withStyle(x -> x.withBold(true)), Optional.empty(), true, false, DialogAction.CLOSE, body.stream().<net.minecraft.server.dialog.body.DialogBody>map(c -> new PlainMessage(c, 320)).toList(), List.of());
		p.openDialog(Holder.direct(new MultiActionDialog(common, b, Optional.of(new ActionButton(new CommonButtonData(Component.literal("Close"), 150), Optional.empty())), 1)));
	}

	/** the "send home" button of each one's own menu: a dialog with it in is that follower's, out with you */
	private static final Map<Integer, String> MENUS = Map.ofEntries(Map.entry(2209, "dennis"), Map.entry(2229, "pistachio"), Map.entry(2289, "omega"), Map.entry(2431, "gdoodle"), Map.entry(2449, "ashur"), Map.entry(2509, "chef"), Map.entry(2549, "neighbor"),
		Map.entry(2589, "ava"), Map.entry(2609, "pearlq"), Map.entry(2629, "bloo"), Map.entry(2789, "bender"), Map.entry(2829, "bones"), Map.entry(2869, "capshun"), Map.entry(2929, "kettle"), Map.entry(4309, "henry"), Map.entry(4359, "nia"), Map.entry(4409, "gem"),
		Map.entry(4859, "lightbringer"), Map.entry(4959, "sovereign"), Map.entry(5259, "keeper"), Map.entry(5709, "glitch"), Map.entry(7309, "emma"), Map.entry(8609, "apo"), Map.entry(8629, "tul"), Map.entry(9149, "fishy"), Map.entry(9702, "demo"),
		Map.entry(5420, "emerson"), Map.entry(7165, "fract"), Map.entry(8549, "galax"), Map.entry(7230, "axel"), Map.entry(7260, "gameboy"), Map.entry(5580, "aristo"), Map.entry(7290, "axiom"), Map.entry(7130, "patch"), Map.entry(7375, "vivi"), Map.entry(3950, "allie"), Map.entry(3980, "steve"));
	private static final List<String> BY_TITLE = List.of("celi", "leo", "cecil", "kw");         // (theirs are their wardrobes: by the name over it)

	/** (openDialog) a follower's own menu gets the button */
	public static Holder<Dialog> withButton(ServerPlayer p, Holder<Dialog> d) {
		if (!Roster.ready() || !(d.value() instanceof MultiActionDialog m)) return d;
		String who = null;
		for (ActionButton a : m.actions()) {
			if (!(a.action().orElse(null) instanceof StaticAction s) || !(s.value() instanceof ClickEvent.RunCommand r) || !r.command().contains("bm.act set ")) continue;
			try { int c = Integer.parseInt(r.command().substring(r.command().indexOf("set ") + 4).trim()); if (c >= CODE && c <= LET_GO) return d; if (MENUS.containsKey(c)) who = MENUS.get(c); } catch (NumberFormatException ignored) {}
		}
		if (who == null) { String title = m.common().title().getString(); for (String k : BY_TITLE) if (Roster.get(k) != null && title.contains(Roster.get(k).name)) who = k; }
		if (who == null) return d;
		final String w = who;
		if (Life.crew(p).stream().noneMatch(s -> s.r.key.equals(w))) return d;
		List<ActionButton> l = new ArrayList<>(m.actions());
		l.add(btn(t("What's on your mind?", 0xFFB0D8), "How " + Roster.get(w).name + " is - and if there's anything they'd like.", code(w), 150));
		if ("rex".equals(w)) l.add(RexVariants.menuButton(p));
		return Holder.direct(new MultiActionDialog(m.common(), l, m.exitAction(), m.columns()));
	}

	/** (Ui) the Partners page: the same button, under each one that's out */
	public static void rows(ServerPlayer p, net.minecraft.nbt.ListTag acts) {
		for (Life.S st : Life.crew(p)) {
			int c = code(st.r.key);
			if (c < 0) continue;
			for (int i = 0; i < acts.size(); i++) {
				String s = acts.get(i).toString();
				if (!s.contains(st.r.name) || !s.contains("Send ") || !s.contains("home")) continue;
				CompoundTag b = new CompoundTag(), lb = new CompoundTag(), ac = new CompoundTag(), tp = new CompoundTag();
				lb.putString("text", "What's on your mind?"); lb.putString("color", "#ffb0d8"); lb.putBoolean("italic", false);
				ac.putString("command", "/trigger bm.act set " + c); tp.putString("text", "How they are - and if there's anything they'd like");
				b.put("label", lb); b.put("action", ac); b.put("tooltip", tp);
				acts.add(i + 1, b);
				break;
			}
		}
	}

	private static void wish(ServerLevel level, ServerPlayer p, Mine m, List<Life.S> crew, boolean fight) {
		Life.S st = null;
		for (Life.S s : crew) if (ALL.containsKey(s.r.key) && memo(s).wish >= 0) st = s;
		if (st == null || fight || st.f.distanceTo(p) > 14) { m.wishFor = 0; return; }
		Bonds.Memo me = memo(st);
		Wish w = ALL.get(st.r.key).wishes.get(me.wish);
		if (!there(level, p, w)) { m.wishFor = 0; return; }
		if (++m.wishFor < 3 || !Chatter.quiet(p)) return;                       // (there a few seconds, not passing through)
		m.wishFor = 0;
		if (!Life.sayText(st, you(p, w.there), Chatter.Kind.ANSWER)) return;
		Life.sayText(st, you(p, w.after), Chatter.Kind.PACK);
		News.add(p.getUUID(), "wish", st.r.key, "", crew.stream().map(s -> s.r.key).toList());
		me.wish = -1; me.wishes++; me.wishDay = day(p); me.moments.put("wish:" + w.label, day(p));
		if (!Life.busy(st)) { Life.end(st); Life.gesture(st.f, "lookup", 90, -1); }
		st.lookId = p.getId(); st.lookUntil = Life.now + 260;
		Life.face(st.f, st.r, "love", 300); Life.particles(st.f, "minecraft:heart", 8);
		feel(st, 60); Bonds.gain(p.getUUID(), st.r.key, 35);              // (no "bond up!" across the moment)
		Speech.note(p, st.f, Component.literal("+35 bond").withColor(0xFFE066));
		ExperienceOrb.award(level, st.f.position(), 40);
		award(p, "wish");
	}

	private static boolean there(ServerLevel level, ServerPlayer p, Wish w) {
		BlockPos at = p.blockPosition();
		String bio = level.getBiome(at).unwrapKey().map(k -> k.identifier().getPath()).orElse(""), dim = level.dimension().identifier().getPath();
		boolean over = dim.equals("overworld"), sky = level.canSeeSky(at.above());
		long t = level.getDefaultClockTime() % 24000L;
		return switch (w.kind) {
			case "biome" -> bio.contains(w.what);
			case "place" -> Sights.where(level, at).equals(w.what);
			case "night" -> over && sky && t > 13500 && t < 22800 && !level.isRaining();
			case "sunrise" -> over && sky && !level.isRaining() && (t > 23000 || t < 1200);
			case "sunset" -> over && sky && !level.isRaining() && t > 11600 && t < 13600;
			case "storm" -> over && sky && level.isRaining();
			case "warm" -> over && Idle.sunny(level, at);
			case "hot" -> bio.contains("desert") || bio.contains("badlands");
			case "high" -> over && sky && at.getY() >= Integer.parseInt(w.what);
			case "deep" -> over && at.getY() <= Integer.parseInt(w.what);
			case "cave" -> over && !sky && at.getY() < level.getSeaLevel() - 15 && level.getMaxLocalRawBrightness(at) < 5;
			case "nether" -> dim.equals("the_nether");
			case "village" -> over && t < 12500 && village(level, at);
			case "water" -> w.what.equals("boat") ? p.getVehicle() instanceof net.minecraft.world.entity.vehicle.boat.AbstractBoat : p.isInWater();
			case "music" -> !playing(level, at, 12).isEmpty() || !Travelling.playing(p).isEmpty();
			case "camp" -> { for (BlockPos b : BlockPos.betweenClosed(at.offset(-5, -2, -5), at.offset(5, 2, 5))) { var s = level.getBlockState(b); if (s.getBlock() instanceof CampfireBlock && s.getValue(CampfireBlock.LIT)) yield true; } yield false; }
			case "bring" -> { String id = BuiltInRegistries.ITEM.getKey(p.getMainHandItem().getItem()).getPath(); yield !p.getMainHandItem().isEmpty() && !Reactions.heirloom(p.getMainHandItem()) && (id.equals(w.what) || id.endsWith("_" + w.what)); }
			default -> false;
		};
	}

	// ------------------------------------------------------------------------------------------------ at home (HomeLife)
	/** its own habit by its own bit of the house: true if there's one near, and it's going there or doing it */
	static boolean habit(ServerLevel sl, TamableAnimal f, Roster.F r, Vec3 anchor, ServerPlayer near, HomeLife.HomeState hs) {
		H h = ALL.get(r.key);
		if (h == null || h.home == null) return false;
		if (hs.station == null || Life.now - hs.stationAt > 2400) {
			hs.stationAt = Life.now; hs.station = null;
			double bd = 1e9; BlockPos c = BlockPos.containing(anchor);
			for (BlockPos b : BlockPos.betweenClosed(c.offset(-7, -2, -7), c.offset(7, 3, 7))) {
				String id = BuiltInRegistries.BLOCK.getKey(sl.getBlockState(b).getBlock()).getPath();
				boolean ok = false; for (String k : h.home.blocks) ok |= id.contains(k);
				double d = b.distSqr(f.blockPosition()) + ThreadLocalRandom.current().nextDouble(30);
				if (ok && d < bd) { bd = d; hs.station = b.immutable(); }
			}
			if (hs.station == null) return false;
		}
		Vec3 at = Vec3.atBottomCenterOf(hs.station);
		if (f.position().distanceToSqr(at) > 2.6 * 2.6) { f.getNavigation().moveTo(at.x, at.y, at.z, 0.65); hs.nextAct = Life.now + 40; return ++hs.tries < 6 || (hs.tries = 0) > 0; }
		hs.tries = 0;
		f.getNavigation().stop(); f.getLookControl().setLookAt(at.x, at.y + 0.5, at.z);
		Life.gesture(f, h.home.move, 40, -1);
		if (!h.home.particle.equals("none")) Life.at(f, String.format(java.util.Locale.ROOT, "particle minecraft:%s %.2f %.2f %.2f 0.25 0.2 0.25 0.02 8", h.home.particle, at.x, at.y + 1.0, at.z));
		if (near != null && near.distanceTo(f) < 12 && Life.chance(0.4)) Speech.say(f, r, h.home.say.get(ThreadLocalRandom.current().nextInt(h.home.say.size())).replace("{you}", near.getName().getString()), near, Chatter.Kind.IDLE);
		return true;
	}

	// ------------------------------------------------------------------------------------------------ at the table (Touch)
	/** st turned food down, or ate it: somebody who feels otherwise says so, now and then */
	static void table(ServerPlayer p, Life.S st, String id, boolean ate) {
		if (!Life.chance(0.6)) return;
		List<Life.S> who = Life.crew(p);
		who.removeIf(o -> o == st || o.lying != 0 || o.f.distanceTo(st.f) > 10 || !ALL.containsKey(o.r.key) || (ate ? !ALL.get(o.r.key).hates.contains(id) : !(ALL.get(o.r.key).likes.contains(id) || ALL.get(o.r.key).fav.equals(id))));
		Life.S o = Life.pick(who);
		if (o == null) return;
		o.lookId = st.f.getId(); o.lookUntil = Life.now + 120;
		Life.sayText(o, you(p, line(o.r.key, ate ? "yuck" : "picky", "other", st.r.name)), Chatter.Kind.PACK);
		Life.face(o.f, o.r, "surprised", 80);
	}

	static void init() {
		load();
		net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DAMAGE.register((e, src, dealt, taken, blocked) -> { if (taken > 0 && src.getEntity() instanceof LivingEntity by) hurt(e, by); });
		// Prevent wall-placing Framed Portraits as random vanilla paintings (Item Frame placement uses UseEntityCallback, unaffected).
		net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
			ItemStack held = player.getItemInHand(hand);
			if (!held.is(Items.PAINTING)) return net.minecraft.world.InteractionResult.PASS;
			var cd = held.get(DataComponents.CUSTOM_DATA);
			if (cd == null || !cd.copyTag().contains("bm_portrait")) return net.minecraft.world.InteractionResult.PASS;
			if (!world.isClientSide() && player instanceof ServerPlayer sp) {
				sp.sendOverlayMessage(Component.literal("Place this Framed Portrait in an Item Frame to display it.").withColor(0xFFE08A));
			}
			return net.minecraft.world.InteractionResult.FAIL;
		});
	}
}
