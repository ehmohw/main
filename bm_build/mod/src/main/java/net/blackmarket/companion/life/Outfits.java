package net.blackmarket.companion.life;

import net.blackmarket.companion.body.Bodies;
import net.blackmarket.companion.mixin.ItemDisplayAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TamableAnimal;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 4.4b: AN OUTFIT FOR EACH SEASON. The owner: "Please add summer, spring, autumn, and winter outfits for Emma, as well as a casual at-home outfit. She wears her dress in neutral biomes ... Celi should get similar outfit (minus winter, as that is her
 * default outfit.) Same for Queen Pearl and Ava ... These outfits can be toggled at home a[nd] also locked to specific ones. It goes in with the dynamic field changes."
 *   The clothes (fits_art): fit_<season>_<part> instead of a part, fitl_ over a leg (shorts). Shoes, socks and bare feet are on their legs, and stay as they are.
 *   Which: "A.) Biome matched. B.) Calendar matched. (Goes with the real-world calendar). C.) Locked/Off (Player's Selection). If option A or B are selected, [a] follower should still be able to wear their regular outfit at home sometimes."
 *   Their own in the Nether, the End, the deep, a Dread Night, and in a form. "For spring/summer outfits - the followers always choose open-toed shoes" (open).
 *   Celi's and Ava's clothes for home are HomeWear's and Footwear's, from before; this gives way to those, and they to this.
 */
public final class Outfits {
	private Outfits() {}
	static final List<String> ALL = List.of("sp", "su", "au", "wi", "ho");
	/** the owner: "nether-themed, end-themed, hollow-themed, and heist-themed outfits for these followers (and Leo) that stay hidden until you visit those dimensions with them" */
	static final List<String> FOUND = List.of("ne", "en", "hl", "he", "cv", "lu", "bl", "do", "vo", "dr", "hy", "ws", "hw", "sc", "ar", "ex", "ro", "qu", "pd", "st", "pi", "mu", "at", "co", "xm", "ea", "tg", "va", "ha", "rt", "rp", "gz", "g4", "bk");
	/** 5.5: after old games: found with the Glitch along */
	static final List<String> RETRO = List.of("rt", "rp", "gz", "g4", "bk");
	/** everybody has these from the start */
	static final java.util.Set<String> FREE = java.util.Set.of("at", "xm", "ea", "tg", "va", "ha");
	static boolean got(String owner, String key, String s) { return FREE.contains(s) || Rooms.found(owner, key, s); }
	private static final Map<String, String> NAME = new HashMap<>(Map.of("sp", "Spring", "su", "Summer", "au", "Autumn", "wi", "Winter", "ho", "Lounging", "ne", "Nether", "en", "End", "hl", "Hollow", "he", "Heist", "cv", "Caving"));
	static { NAME.putAll(Map.of("rt", "Retro Hero", "rp", "Adventuring Party", "gz", "Ghost Maze", "g4", "Four-Shade")); NAME.put("re", "Regal"); NAME.put("bk", "Black Market"); NAME.putAll(Map.of("lu", "Lucky", "bl", "Blood Moon", "do", "Donadian", "vo", "Vorn", "dr", "Dread", "hy", "Holy", "ws", "Western", "hw", "Spooky", "sc", "Sculk", "ar", "Aurora")); NAME.putAll(Map.of("ex", "Explorer", "ro", "Royal", "qu", "Queen's Gown", "pd", "Plague Doctor", "st", "Steampunk", "pi", "Pirate", "mu", "Mushroom", "kw", "KillerWatt", "at", "Athletic", "co", "Cool")); NAME.putAll(Map.of("xm", "Christmas", "ea", "Easter", "tg", "Thanksgiving", "va", "Valentine's", "ha", "Halloween")); }
	/** 5.2: where you find the ones that are everybody's at once; the rest are found by whoever's there with you (place) */
	static final Map<String, String> HOW = Map.ofEntries(Map.entry("bk", "Visit a Black Market"), Map.entry("rt", "Travel with the Gameboy"), Map.entry("rp", "Travel with the Gameboy"), Map.entry("gz", "Travel with the Gameboy"), Map.entry("g4", "Travel with the Gameboy"), Map.entry("lu", "Live through a Lucky Night"), Map.entry("bl", "Live through a Blood Moon"), Map.entry("do", "Visit an ally Mothership"), Map.entry("vo", "Board a Vorn Dreadnought"), Map.entry("dr", "Visit the Undercrown"), Map.entry("hy", "Defeat the Dread Sovereign"));
	private static final Map<String, String> PRE = Map.of("emma", "em", "celi", "ce", "ava", "av", "pearlq", "pq", "leo", "le", "cecil", "cec2", "demo", "dm");
	private static final Map<TamableAnimal, String> WORN = new WeakHashMap<>();
	private record Want(String s, int since) {}
	private record Turn(int at, String to) {}
	private static final Map<TamableAnimal, Want> WANT = new WeakHashMap<>();
	private static final Map<TamableAnimal, Turn> TURN = new WeakHashMap<>();
	private static final Map<Display, Props.Prop> LEGS = new HashMap<>();
	/** owner|key: what it had on last, out or at home: the next body of it is made in that */
	private static final Map<String, String> LAST = new HashMap<>();

	static boolean does(String key) { return has(key, "ne") || has(key, "ro"); }
	private static boolean has(String key, String s) { return PRE.get(key) instanceof String p && Seat.has("fit_" + s + "_" + p + "_body"); }
	/** 4.4d, the owner: "Emma may swap into those two outfits at-home or in biomes where she may put on her casual wear, since they look very casual": her Flower Top and her Cozy Sweater, if you've found them */
	private static final Map<String, List<String>> FOUND_CASUAL = new HashMap<>(); private static final Map<String, Integer> LOOKED = new HashMap<>();
	private static List<String> casuals(Life.S st, String owner) {
		if (!st.r.key.equals("emma")) return List.of();
		if (Life.now - LOOKED.getOrDefault(owner, -100000) > 1200 && Life.server.getPlayerList().getPlayer(java.util.UUID.fromString(owner)) instanceof net.minecraft.server.level.ServerPlayer p) {
			LOOKED.put(owner, Life.now); List<String> l = new ArrayList<>(); if (Looks.owned(p, "emma", "r_outfit1")) l.add("ft"); if (Looks.owned(p, "emma", "r_outfit2")) l.add("cs"); FOUND_CASUAL.put(owner, l);
		}
		return FOUND_CASUAL.getOrDefault(owner, List.of());
	}
	/** has it one for each season? (Leo hasn't) */
	static boolean seasons(String key) { return !of(key).isEmpty(); }
	/** those of the hidden ones that aren't, any more */
	static List<String> found(String owner, String key) { List<String> l = new ArrayList<>(); if (does(key)) for (String s : FOUND) if (has(key, s) && got(owner, key, s)) l.add(s); return l; }
	static boolean wears(String owner, String key, String s) { return of(key).contains(s) || found(owner, key).contains(s); }
	/** where you are, if it's one of those places: a job comes before the place it's in */
	private static String place(Life.S st) {
		if (st.owner != null && st.owner.entityTags().contains("bm.gvp")) return "he";
		return switch (st.f.level().dimension().identifier().toString()) { case "minecraft:the_nether" -> "ne"; case "minecraft:the_end" -> "en"; case "bm:hollow_throne" -> "hl"; default -> land((ServerLevel) st.f.level(), st.f.blockPosition()); };
	}
	/** 5.2, the owner: "cowboy/western outfits ... for badland biomes", "Halloween themed outfits for Pale Gardens & Sculk outfits for Deep Dark", "aurora themed outfits for Ice Spikes", "Explorer outfits for jungles", "Caving outfits for all underground biomes" */
	private static String land(ServerLevel lv, net.minecraft.core.BlockPos at) {
		if (lv.dimension() != net.minecraft.world.level.Level.OVERWORLD) return "";
		String b = lv.getBiome(at).unwrapKey().map(k -> k.identifier().getPath()).orElse("");
		// ("Steampunk outfits in trial chambers and pirate outfits in warm oceans")
		if (at.getY() < 20) for (var e : lv.structureManager().getAllStructuresAt(at).keySet()) if (lv.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).getKey(e) instanceof net.minecraft.resources.Identifier k && k.getPath().equals("trial_chambers") && lv.structureManager().getStructureAt(at, e).getBoundingBox().inflatedBy(4).isInside(at)) return "st";
		if (b.equals("deep_dark")) return "sc"; if (Footwear.rough(lv, at) || b.contains("cave")) return "cv";
		return b.contains("badlands") ? "ws" : b.equals("pale_garden") ? "hw" : b.equals("ice_spikes") ? "ar" : b.contains("jungle") ? "ex" : b.endsWith("warm_ocean") ? "pi" : b.contains("mushroom") ? "mu" : b.contains("savanna") ? "co" : "";
	}
	/** a special night, while it's on ("These special outfits will supersede all other outfits while the night is active") */
	private static String night(net.minecraft.server.MinecraftServer s, net.minecraft.world.level.Level lv) {
		if (lv.dimension() != net.minecraft.world.level.Level.OVERWORLD) return ""; var o = s.getScoreboard().getObjective("bm.bm"); if (o == null) return "";
		for (String[] n : new String[][] { { "#dnight", "dr" }, { "#active", "bl" }, { "#lnight", "lu" } }) { var i = s.getScoreboard().getPlayerScoreInfo(net.minecraft.world.scores.ScoreHolder.forNameOnly(n[0]), o); if (i != null && i.value() >= 1) return n[1]; }
		return "";
	}
	/** aboard: the Vorn's (a Dreadnought, the Armada), or a friendly mothership */
	private static String aboard(ServerLevel lv, net.minecraft.world.phys.Vec3 at) {
		String w = Sights.where(lv, net.minecraft.core.BlockPos.containing(at)); if (w.equals("dim:armada") || w.equals("red_mothership")) return "vo";
		for (Entity c : net.blackmarket.companion.body.Present.watched("bm.dread_core")) if (c.level() == lv && c.position().distanceTo(at) < 48) return "vo";
		for (Entity h : net.blackmarket.companion.body.Present.watched("bm.xholo")) if (h.level() == lv && h.position().distanceTo(at) < 48) return "do";
		for (var p : lv.players()) if (p.entityTags().contains("bm.mkin") && p.position().distanceTo(at) < 24) return "bk";                 // (7.4: in a Black Market)
		return "";
	}
	private static final Map<TamableAnimal, String> ABOARD = new WeakHashMap<>();
	/** every five seconds: what you've been to, or done: all of theirs, at once */
	private static void been(net.minecraft.server.MinecraftServer s) {
		for (var p : s.getPlayerList().getPlayers()) {
			if (p.isSpectator()) continue; String o = p.getUUID().toString(); List<String> l = new ArrayList<>(); ServerLevel lv = p.level();
			String n = night(s, lv), a = aboard(lv, p.position()); if (!n.isEmpty()) l.add(n); if (!a.isEmpty()) l.add(a);
			if (Sights.where(lv, p.blockPosition()).equals("dim:undercrown")) l.add("dr");
			if (p.entityTags().contains("bm.mkin")) l.add("bk");                  // (7.4: the first time you're in a Black Market)
			var won = s.getAdvancements().get(net.minecraft.resources.Identifier.fromNamespaceAndPath("bm", "story/sovereign")); if (won != null && p.getAdvancements().getOrStartProgress(won).isDone()) l.add("hy");
			for (String w : l) { boolean any = false; for (String key : PRE.keySet()) if (has(key, w) && !Rooms.found(o, key, w)) { Rooms.find(o, key, w); any = true; }
				if (any) { p.sendSystemMessage(net.minecraft.network.chat.Component.literal("New outfits: " + name(w) + "!  Emma, Celi, Ava, Queen Pearl, Leo and Cecil each have one, in the Wardrobe of their room.").withColor(0xFFE08A)); Life.at(p, "playsound minecraft:block.amethyst_block.chime player @s ~ ~ ~ 1 1.2"); } }
		}
	}
	/** been there with you: it's in the wardrobe from now on */
	private static void find(Life.S st, String owner) {
		if (st.f.entityTags().contains(Rooms.PET) || st.owner == null || st.owner.isSpectator() || st.owner.level() != st.f.level() || st.f.distanceTo(st.owner) > 32) return;
		// (what the kingdom has to give: robes for Cecil, a gown for Emma, and what Democratus wore there, and what he could)
		String s = place(st); if (kingdom(st.f)) for (String k : List.of("ro", "qu", "pd")) if (has(st.r.key, k) && !Rooms.found(owner, st.r.key, k)) { s = k; break; }
		// (5.5, the owner: "summoning them alongside the glitch can unlock retro themed outfits for them based off of classic games")
		if (has(st.r.key, "g4") && !Rooms.found(owner, st.r.key, "g4") && glitch(st)) {
			int n = 0; for (String k : RETRO) if (has(st.r.key, k) && !Rooms.found(owner, st.r.key, k)) { Rooms.find(owner, st.r.key, k); n++; }
			if (n > 0) { st.owner.sendOverlayMessage(net.minecraft.network.chat.Component.literal(n + (n == 1 ? " retro outfit for " : " retro outfits for ") + st.r.name + "! See the Wardrobe.").withColor(0x9FFCFF)); Life.particles(st.f, "minecraft:electric_spark", 24); Life.at(st.f, "playsound minecraft:block.note_block.bit neutral @a[distance=..16] ~ ~ ~ 1 1.68"); return; }
		}
		if (s.isEmpty() || !has(st.r.key, s) || Rooms.found(owner, st.r.key, s)) return;
		Rooms.find(owner, st.r.key, s);
		st.owner.sendOverlayMessage(net.minecraft.network.chat.Component.literal("New outfit for " + st.r.name + ": " + name(s) + "!  It's in the Wardrobe.").withColor(0xFFE08A));
		Life.particles(st.f, "minecraft:wax_on", 14); Life.at(st.owner, "playsound minecraft:block.amethyst_block.chime player @s ~ ~ ~ 1 1.2");
	}
	/** (6.1, the owner: "the Gameboy should trigger the unlock ... not the glitch") the Gameboy is out with you too, and near it */
	private static boolean glitch(Life.S st) { for (Life.S x : Life.STATES.values()) if (x.r.key.equals("gameboy") && x.owner == st.owner && !x.f.isRemoved() && !x.f.entityTags().contains(Rooms.PET) && x.f.level() == st.f.level() && x.f.distanceTo(st.f) < 28) return true; return false; }
	/** (HomeWear) no helmet with a suit */
	static boolean bareheaded(TamableAnimal f) { String s = WORN.getOrDefault(f, ""); return (s.equals("he") || s.equals("sp") || s.equals("lu") || s.equals("ex")) && !Pajamas.on(f); }
	/** (Accessories) there's something on its head already: a cowboy hat, a crown, that mask */
	static boolean hatted(TamableAnimal f) { String s = WORN.getOrDefault(f, ""); return (s.equals("ws") || FREE.contains(s) || RETRO.contains(s) && !s.equals("g4") || s.equals("mu") || (s.equals("su") || s.equals("au") || s.equals("wi") || s.equals("co")) && Life.STATES.get(f) instanceof Life.S st && st.r.key.equals("leo") || s.equals("qu") || s.equals("pd") || s.equals("at") || s.equals("st") || s.equals("pi") || s.equals("bk")) && !Pajamas.on(f); }
	static List<String> of(String key) { String p = PRE.get(key); List<String> l = new ArrayList<>(); if (p != null) for (String s : ALL) if (Seat.has("fit_" + s + "_" + p + "_body")) l.add(s); return l; }
	static String wearing(TamableAnimal f) { return f == null ? "" : WORN.getOrDefault(f, ""); }
	static String name(String s) { return NAME.getOrDefault(s, s); }
	/** in one of them, now (and not in its pajamas, nor in a form that has none) */
	public static boolean on(Entity f) { return f instanceof TamableAnimal t && !WORN.getOrDefault(t, "").isEmpty() && !Pajamas.on(f) && Seat.part(t, "body") instanceof Display.ItemDisplay d && !cut(d, WORN.get(t), "fit_").isEmpty(); }
	static String worn(String owner, String key) { return LAST.getOrDefault(owner + "|" + key, ""); }
	/** (Footwear) it's in a spring one or a summer one: open toes, always */
	static boolean open(String owner, String key) { if (key.equals("leo")) return false; String s = worn(owner, key); return s.equals("sp") || s.equals("su"); }
	/** the owner: "Casual wear outfits are almost always barefoot or socked if at home": it's at home, in what it has for that */
	static boolean lounging(TamableAnimal f) {
		if (f == null || !f.entityTags().contains(Rooms.PET) || !(Seat.part(f, "body") instanceof Display.ItemDisplay d)) return false;
		var id = ((ItemDisplayAccess) d).bm$item().get(DataComponents.ITEM_MODEL); String p = id == null ? "" : id.getPath();
		return p.startsWith("fit_ho_") || p.startsWith("fit_ft_") || p.startsWith("fit_cs_") || p.startsWith("casual_") || p.startsWith("casualw_") || p.startsWith("relax_") || p.startsWith("relaxw_") || p.startsWith("pj_");
	}
	/** "Emma, Ava, and Pearl prefer being barefoot (due to a life under the sea.)" */
	static boolean sea(String key) { return key.equals("emma") || key.equals("ava") || key.equals("pearlq"); }
	/** by the real world's calendar */
	private static String month() { return switch (java.time.LocalDate.now().getMonthValue()) { case 3, 4, 5 -> "sp"; case 6, 7, 8 -> "su"; case 9, 10, 11 -> "au"; default -> "wi"; }; }
	/** (Footwear) how much likelier open toes are with it: "open-toed would be rarer [in] an autumn biome, but still possible" */
	static double toes(String owner, String key) { return switch (worn(owner, key)) { case "au" -> 0.4; case "cs" -> 0.2; case "wi" -> 0; default -> 1; }; }
	private static final Map<String, String> LEG = Map.of("emma", "em", "celi", "ce", "ava", "av", "pearlq", "pq", "allie", "al", "vivi", "vv");
	/** 5.7: there's a pair of open-toed shoes to go with it (open_art.py) */
	static boolean sandals(String s, String key) { String l = LEG.get(key); return l != null && Seat.has("fit_" + s + "_sandal_" + l + "_legr"); }
	static String now(Entity f) { return f instanceof TamableAnimal t ? WORN.getOrDefault(t, "") : ""; }
	static void stopping() { Fits.stopping(); STOOD.clear(); ABOARD.clear(); for (Props.Prop p : LEGS.values()) p.discard(); LEGS.clear(); WORN.clear(); WANT.clear(); TURN.clear(); LAST.clear(); }

	/** you've chosen: "" by itself, own, or one of them. It changes there and then, if it can */
	static void choose(String owner, String key, String s) {
		Rooms.outfit(owner, key, s);
		for (Life.S st : List.copyOf(Life.STATES.values())) if (st.r.key.equals(key) && owner.equals(who(st))) { WANT.remove(st.f); String now = pick(st, owner); if (!now.equals(WORN.getOrDefault(st.f, "")) && st.lying == 0) turn(st, now); }
		if (!s.isEmpty() && !s.equals("cal") && !s.equals("rnd")) LAST.put(owner + "|" + key, s.equals("own") ? "" : s);
	}
	static String who(Life.S st) { for (Rooms.Live l : Rooms.LIVE.values()) if (l.host == st.f) return l.r.owner; return st.owner == null ? null : st.owner.getUUID().toString(); }

	/** 4.4f, the owner: "High y-levels should activate winter clothing": up where a mountain has its snow, whatever grows at the foot of it */
	static boolean high(ServerLevel lv, net.minecraft.core.BlockPos at) { return lv.dimension() == net.minecraft.world.level.Level.OVERWORLD && at.getY() >= lv.getSeaLevel() + 77; }
	private static String season(ServerLevel lv, net.minecraft.core.BlockPos at, List<String> has) {
		var b = lv.getBiome(at); String bio = b.unwrapKey().map(k -> k.identifier().getPath()).orElse(""); float t = b.value().getBaseTemperature(); String s = "";
		if (high(lv, at) || t < 0.15f || bio.contains("snow") || bio.contains("frozen") || bio.contains("ice")) s = "wi";
		else if (bio.contains("cherry") || bio.contains("flower") || bio.contains("meadow") || bio.contains("lush")) s = "sp";
		else if (bio.contains("beach") && t > 0.3f || t >= 0.95f || bio.contains("mangrove") || bio.contains("jungle")) s = "su";
		else if (bio.contains("dappled") || bio.contains("dark_forest") || bio.contains("pale_garden") || bio.contains("old_growth") || bio.contains("taiga") || bio.contains("windswept") || bio.contains("swamp")) s = "au";
		return has.contains(s) ? s : "";
	}
	/** what it'd have on, here and now */
	/** (Footwear) does a spring or a summer outfit come up here by itself? */
	static boolean breezy(ServerLevel lv, net.minecraft.core.BlockPos at, String owner, String key) {
		String c = Rooms.outfit(owner, key); if (!c.isEmpty() && !c.equals("cal") && !c.equals("rnd")) return false;
		String s = season(lv, at, of(key)); if (c.equals("cal") && !s.equals("wi")) s = month();
		return s.equals("sp") || s.equals("su");
	}
	/** 5.0, the owner: "Have Leo, Emma and the Royals wear their regular outfits (with Pearl wearing her regal outfit) in the Underwater Kingdom all the time, unless the player has locked it to something else": inside its dome? */
	static boolean kingdom(Entity e) { return e != null && kingdom(e.level(), e.position()); }
	static boolean kingdom(net.minecraft.world.level.Level lv, net.minecraft.world.phys.Vec3 at) { for (Entity m : net.blackmarket.companion.body.Present.watched("bm.kingdom")) if (m.level() == lv && m.position().add(0, -4, -6).distanceTo(at) < 34) return true; return false; }
	static final java.util.Set<String> COURT = java.util.Set.of("emma", "leo", "ava", "pearlq", "cecil");      // (Cecil's there in his own robe: he doesn't like them)
	private static String pick(Life.S st, String owner) {
		String key = st.r.key, c = Rooms.outfit(owner, key); List<String> has = of(key);
		String sp = night(st.f.level().getServer(), st.f.level()); if (!sp.isEmpty() && Rooms.hasHome(owner, key) && has(key, sp) && Rooms.found(owner, key, sp) && !Rooms.keeps(owner, key, "nights")) return sp;
		if (c.isEmpty() || c.equals("cal") || c.equals("rnd")) { String ab = ABOARD.getOrDefault(st.f, ""); if (!ab.isEmpty() && Rooms.hasHome(owner, key) && has(key, ab) && Rooms.found(owner, key, ab)) return ab; }
		if ((c.isEmpty() || c.equals("cal") || c.equals("rnd")) && COURT.contains(key) && kingdom(st.f)) return key.equals("pearlq") ? "re" : "";
		if (FOUND.contains(c)) return got(owner, key, c) ? c : "";
		// (5.3, the owner: "athletic outfits for outdoor games")
		// (5.4, the owner: "Christmas, Easter, Thanksgiving, Valentines, and Halloween costumes ... Followers will wear them for the entire day (superseding other outfits unless locked)")
		if (c.isEmpty() || c.equals("cal") || c.equals("rnd")) { String hol = Holidays.outfit(); if (!hol.isEmpty() && has(key, hol) && Rooms.hasHome(owner, key) && !Rooms.keeps(owner, key, "nights")) return hol; }
		if (has(key, "at") && Outside.sport(st.f) && !Rooms.keeps(owner, key, "clothes")) return "at";
		boolean cal = c.equals("cal"); boolean any1 = c.equals("rnd"); if (!c.isEmpty() && !cal && !any1) return has.contains(c) ? c : "";
		if (!(st.f.level() instanceof ServerLevel lv)) return "";
		var at = st.f.blockPosition(); boolean home = st.f.entityTags().contains(Rooms.PET);
		int d = Math.floorMod((Ties.today() * 31 + key.hashCode() * 7L + owner.hashCode()) * 2654435761L >>> 7, 100);
		String s = season(lv, at, has);
		if (cal && !(s.equals("wi") || lv.getBiome(at).value().getBaseTemperature() < 0.15f || high(lv, at))) s = has.contains(month()) ? month() : "";      // (but nobody's in sandals in the snow)
		if (Rooms.keeps(owner, key, "clothes")) return WORN.getOrDefault(st.f, worn(owner, key));
		if (home) {
			if (Rooms.dread(lv.getServer(), lv) || Rooms.wear(owner, key).equals("on")) return "";
			if (any1) has.addAll(found(owner, key));
			if (any1) { int k = Math.floorMod(d * 7 + (int) Ties.today(), has.size() + 1); return k == has.size() ? "" : has.get(k); }      // (the owner: "a random option, where the follower can choose any outfit they want at home regardless of biome or calendar day": out with you, it goes by the biome)
			// (5.2, "random at-home changes": one day in six or so it's one it's found somewhere, just for fun)
			List<String> fun = found(owner, key); fun.removeAll(FREE); if (!fun.isEmpty() && Math.floorMod(d * 13 + 5, 100) < (has.isEmpty() ? 34 : 16)) return fun.get(Math.floorMod(d * 7 + (int) Ties.today(), fun.size()));
			if (has.isEmpty()) return "";
			List<String> easy = casuals(st, owner);
			if (d >= 40 && d < 76 && !easy.isEmpty() && d % 3 != 0) return easy.get(d / 3 % easy.size());
			if (has.contains("ho")) return d < 40 ? "" : d < 76 ? "ho" : s.isEmpty() ? cal ? "" : has.get(d % (has.size() - 1)) : s;
			return d < 45 ? s.isEmpty() ? cal ? "" : has.get(d % has.size()) : s : "";                         // (the rest of the time it's in the clothes it's had for home all along)
		}
		// (5.3, the owner: "give Emma a rare chance to change into her KW outfit in the field if there's a thunderstorm": one stormy day in seven, if she has it. It's never in the wardrobe: her costume is)
		if (key.equals("emma") && lv.isThundering() && Rooms.isSmart(owner, key) && lv.getBrightness(net.minecraft.world.level.LightLayer.SKY, at) > 7 && Math.floorMod(d * 11 + 3, 100) < 15 && st.owner != null && st.owner.entityTags().contains("bm.emkw_u") && has(key, "kw")) return "kw";
		if (Rooms.isSmart(owner, key) && Math.floorMod(d * 17 + 9, 100) < 40 && glitch(st)) { List<String> r = new ArrayList<>(RETRO); r.removeIf(x -> !has(key, x) || !Rooms.found(owner, key, x)); if (!r.isEmpty()) return r.get(Math.floorMod(d + (int) Ties.today(), r.size())); }
		String there = Rooms.isSmart(owner, key) ? place(st) : ""; there = also(owner, key, there, d); if (!there.isEmpty()) return has(key, there) && Rooms.found(owner, key, there) ? there : Footwear.rough(lv, at) || !st.f.level().dimension().equals(net.minecraft.world.level.Level.OVERWORLD) ? "" : s;      // (dressed for it, once it's been)
		if (!Rooms.isSmart(owner, key) || has.isEmpty() || Footwear.rough(lv, at) || Rooms.dread(lv.getServer(), lv)) return "";
		List<String> easy = casuals(st, owner);
		// (5.9, the owner: "Do all followers have a chance to change back into normal clothes in a seasonal biome when dynamic outfit changes are on? Celi changed back": not once they've dressed for it, whoever it is, till you've left)
		if (!s.isEmpty() && WORN.getOrDefault(st.f, "").equals(s)) return s;
		if (sea(key) && (s.equals("sp") || s.equals("su")))          // (4.4e: these always go with open toes, and "her regular shoes [are] the most common option": so her own clothes are, too)
			return cal ? d < 68 ? "" : s : d < 55 ? "" : d < 85 ? s : easy.isEmpty() ? "" : easy.get(d % easy.size());
		// (5.8, the owner: "Emma is staying in her regular outfit now? She changed into the Autumn one then switched back": the day had turned, and one day in six was her own clothes. In the fall and the cold it's always something for it, and it stays on till you've left)
		String on = WORN.getOrDefault(st.f, ""); if (!s.isEmpty() && (on.equals(s) || on.equals("cs") && easy.contains("cs"))) return on;
		if (cal && s.isEmpty()) return "";
		if (!s.isEmpty()) return d < 80 || easy.isEmpty() || s.equals("wi") ? s : easy.contains("cs") && s.equals("au") ? "cs" : s;
		List<String> any = new ArrayList<>(has); any.remove("ho"); any.remove("wi"); any.addAll(easy); any.addAll(easy);
		return d < 70 || any.isEmpty() ? "" : any.get(d % any.size());                              // (nowhere in particular: her own, mostly)
	}
	/** "a follower can equip any of the alien sets in the end, but it's weighed towards the normal end one"; "a chance to equip blood moon, Dread, or nether in the nether" */
	private static String also(String owner, String key, String there, int d) {
		String[] o = switch (there) { case "en" -> new String[] { "vo", "do" }; case "ne" -> new String[] { "bl", "dr" }; default -> null; };
		if (o == null || d < 64) return there; String x = o[d < 82 ? 0 : 1]; return has(key, x) && Rooms.found(owner, key, x) ? x : there;
	}
	private static final Map<TamableAnimal, Integer> SPUN = new WeakHashMap<>();
	/** (Footwear) it's about to change its clothes, or it's in the middle of it: its shoes come after */
	static boolean pending(TamableAnimal f) { Want w = WANT.get(f); return TURN.containsKey(f) || Life.now < SPUN.getOrDefault(f, 0) || w != null && Life.now - w.since < 500; }
	private static void turn(Life.S st, String to) {
		SPUN.put(st.f, Life.now + 30);
		TURN.put(st.f, new Turn(Life.now + 9, to));
		Life.gesture(st.f, "spin", 20, -1); Life.face(st.f, st.r, "happy", 60);
		Life.at(st.f, "playsound minecraft:item.armor.equip_leather neutral @a[distance=..12] ~ ~ ~ 0.7 1.2");
	}

	private record Stood(net.minecraft.world.phys.Vec3 at, int since) {}
	private static final Map<java.util.UUID, Stood> STOOD = new HashMap<>();
	/** out with you: it's fighting, carrying somebody, or you haven't stood still for two seconds (asked once a second, of everybody: Footwear's own count is only kept for those with shoes to change) */
	private static boolean moving(Life.S st) {
		var f = st.f; if (Life.carrying(f) || f.getTarget() != null || f.isNoAi() || f.entityTags().contains("bm.emcar") || f.entityTags().contains("bm.lfh") || Trance.active(f)) return true;
		return st.owner != null && Life.now - (STOOD.get(st.owner.getUUID()) instanceof Stood o ? o.since : Life.now) < 40;
	}
	/** (Life, each second) */
	static void tick() {
		if (Life.now % 100 == 7) been(Life.server);
		for (var p : Life.server.getPlayerList().getPlayers()) { Stood o = STOOD.get(p.getUUID()); if (o == null || o.at.distanceToSqr(p.position()) > 0.5) STOOD.put(p.getUUID(), new Stood(p.position(), Life.now)); }
		if (Life.now % 60 == 7) for (Life.S st : Life.STATES.values()) if (does(st.r.key) && st.f.level() instanceof ServerLevel lv) ABOARD.put(st.f, aboard(lv, st.f.position()));
		for (Life.S st : Life.STATES.values()) {
			if (!does(st.r.key) || st.f.isRemoved()) continue;
			String owner = who(st); if (owner == null) continue;
			String id = owner + "|" + st.r.key; find(st, owner);
			if (!WORN.containsKey(st.f)) { WORN.put(st.f, LAST.computeIfAbsent(id, k -> pick(st, owner))); continue; }
			String now = WORN.get(st.f), want = pick(st, owner);
			if (TURN.containsKey(st.f) || Pajamas.on(st.f)) continue;
			if (want.equals(now)) { WANT.remove(st.f); continue; }
			Want w = WANT.get(st.f); if (w == null || !w.s.equals(want)) { WANT.put(st.f, new Want(want, Life.now)); continue; }
			boolean home = st.f.entityTags().contains(Rooms.PET);
			boolean late = Life.now - w.since > (want.equals(night(st.f.level().getServer(), st.f.level())) ? 200 : 900);                          // (there's always somebody to fight on a Blood Moon: it doesn't wait for ever)
			if (Life.now - w.since < (home ? 60 : 160) || st.lying != 0 || Life.busy(st) || st.f.getTarget() != null && !late || Footwear.swapping(st.f) || Barefoot.posed(st.f) || Life.hovering(st.f)) continue;      // (a corner of another biome isn't a change of season)
			if (home && Rooms.LIVE.values().stream().anyMatch(l -> l.host == st.f && !l.task.isEmpty() && !Outside.out(l)) || !home && Rooms.fieldImmersive(owner, st.r.key) && !late && moving(st)) continue;
			WANT.remove(st.f); turn(st, want);
		}
	}

	/** (Handover) one body for another: in the same */
	static void handed(TamableAnimal from, TamableAnimal to, Collection<? extends Entity> parts) {
		String s = WORN.get(from); if (s == null) return;
		WORN.put(to, s); if (Pajamas.on(from)) return;
		for (Entity e : parts) if (e instanceof Display.ItemDisplay d) dress(d, s);
	}
	static List<Entity> hold(TamableAnimal f) {
		List<Entity> out = new ArrayList<>();
		if (Bodies.of(f) instanceof Bodies.Body b) for (Display d : b.parts) if (LEGS.remove(d) instanceof Props.Prop q && q.e != null) { Props.ALL.remove(q); out.add(q.e); }
		return out;
	}

	/** (body/Glue, each tick, after Pajamas.each, before it's sent) */
	public static void each(ServerLevel level) {
		TURN.entrySet().removeIf(e -> {
			TamableAnimal f = e.getKey(); if (f.isRemoved()) return true;
			if (f.level() != level || Life.now < e.getValue().at) return false;
			WORN.put(f, e.getValue().to); if (Life.STATES.get(f) instanceof Life.S st && who(st) instanceof String o) LAST.put(o + "|" + st.r.key, e.getValue().to); Fits.changed(f, e.getValue().to);
			Life.particles(f, "minecraft:cloud", 9); Life.particles(f, "minecraft:happy_villager", 3);
			return true;
		});
		for (var e : WORN.entrySet()) {
			TamableAnimal f = e.getKey();
			if (f == null || f.isRemoved() || f.level() != level || !(Bodies.of(f) instanceof Bodies.Body b)) continue;
			String s = Pajamas.on(f) ? "" : e.getValue();
			for (Display q : b.parts) if (q instanceof Display.ItemDisplay d && !d.isRemoved()) dress(d, s);
		}
		LEGS.entrySet().removeIf(e -> { if (!e.getKey().isRemoved() && e.getValue().e != null && !e.getValue().e.isRemoved()) return false; e.getValue().discard(); return true; });
	}
	/** its model as the pack gave it, down to one that has these clothes: "" if there are none (a form, Ava's ghost) */
	private static String cut(Display.ItemDisplay d, String s, String kind) {
		String m = Seat.plain(d);
		if (m.startsWith("av_") && (m.endsWith("_g") || m.contains("_g_"))) return "";
		for (int i = 0; i < 5 && !m.isEmpty(); i++) { if (Seat.has(kind + s + "_" + m)) return kind + s + "_" + m; int u = m.lastIndexOf('_'); if (u < 3) break; m = m.substring(0, u); }
		return "";
	}
	private static final java.util.Set<Display> REGAL = java.util.Collections.newSetFromMap(new WeakHashMap<>());
	/** Leo's heads in these are bare ones, with something on or painted: they go for his helmetless head as well */
	private static final java.util.Set<String> HEADED = java.util.Set.of("ws", "st", "pi", "mu", "at", "co", "su", "au", "wi", "xm", "ea", "tg", "va", "ha", "rt", "rp", "gz", "g4");
	private static void dress(Display.ItemDisplay d, String s) {
		var id = ((ItemDisplayAccess) d).bm$item().get(DataComponents.ITEM_MODEL);
		if (id == null || !id.getNamespace().equals("bm")) return;
		String p = id.getPath();
		// (Queen Pearl's regal gown: the pack's own cut of each part, its face too, over whichever she's in)
		if (s.equals("re") && (p.contains("sandal_pq") || p.contains("lace_pq") || p.contains("flip_pq"))) { String o = cut(d, s, "fit_"); if (!o.isEmpty() && !p.equals(o)) Seat.over(d, o); return; }
		if (s.equals("re")) { String m = Seat.plain(d); if (m.startsWith("pq_") && !m.endsWith("_r") && Seat.has(m + "_r")) { REGAL.add(d); ((ItemDisplayAccess) d).bm$set(Seat.as(d, m + "_r")); } return; }
		if (REGAL.remove(d) && p.endsWith("_r")) { p = p.substring(0, p.length() - 2); ((ItemDisplayAccess) d).bm$set(Seat.as(d, p)); }
		if (p.startsWith("relax_le_head") && !s.isEmpty()) {              // (5.4: no helmet on, at home or under a hat; but this outfit has a head of its own: a cowboy hat, a painted face)
			String h = p.substring(6); for (int i = 0; i < 4; i++) { if (Seat.has("fit_" + s + "_" + h)) { if (HEADED.contains(s)) Seat.over(d, "fit_" + s + "_" + h); break; } int u = h.lastIndexOf('_'); if (u < 6) break; h = h.substring(0, u); }
			return;
		}
		if (p.startsWith("relax_le_head")) return;                       // (a hat on, or off for bed: no helmet, whichever)
		if (p.contains("le_leg") && !p.startsWith("le_leg") && !p.startsWith("fit_")) return;      // (Leo's legs are his own, boots and all, but not when he has his shoes off)
		String to = s.isEmpty() ? "" : cut(d, s, "fit_"), leg = s.isEmpty() ? "" : cut(d, s, "fitl_");
		// (5.4, the owner: "followers can still change shoes and socks or go barefoot ... in all their outfit variants": so it's whatever's on that foot now, made up; and her own shoe is only gone from one of them)
		if (s.equals("g4") && p.contains("_leg")) { String on = p.startsWith("fit_g4_") ? p.substring(7) : p; for (int i = 0; i < 4 && !Seat.has("fit_g4_" + on); i++) { int u = on.lastIndexOf('_'); if (u < 4) break; on = on.substring(0, u); } to = Seat.has("fit_g4_" + on) ? "fit_g4_" + on : ""; }
		if (s.equals("ha") && (p.contains("em_leg") || p.contains("pq_leg"))) { String on = p.startsWith("fit_ha_") ? p.substring(7) : p; if (on.startsWith("em_leg") || on.startsWith("pq_leg")) on = on.substring(0, 7); to = Seat.has("fit_ha_" + on) ? "fit_ha_" + on : ""; if (!on.startsWith("em_leg") && !on.startsWith("pq_leg") && !to.isEmpty()) leg = ""; if (on.startsWith("em_legl")) leg = ""; }
		// (5.9, the owner: Ava's gold sandals with her spring dress, and Celi's "leg's sitting model glitches quite a bit": it asked what leg it was, and not what was on it, so nobody's sandals ever were the outfit's; and once there were closed ones to go with it, they went on over sandals, socks and bare feet, and
		//  came off again, every tick. What's on that foot now, in the outfit's own; and if it has none of that sort, as it is)
		if (!s.isEmpty() && !s.equals("g4") && !s.equals("ha") && p.contains("_leg") && !p.contains("le_leg")) {
			String on = p.startsWith("fit_") ? p.substring(7) : p; to = ""; for (int i = 0; i < 4 && to.isEmpty(); i++) { if (Seat.has("fit_" + s + "_" + on)) to = "fit_" + s + "_" + on; int u = on.lastIndexOf('_'); if (u < 4 || !on.substring(0, u).contains("_leg")) break; on = on.substring(0, u); }
		}
		if (!to.isEmpty()) { if (!p.equals(to)) Seat.over(d, to); }
		else if (p.startsWith("fit_")) Seat.back(d, p.substring(7));
		if (to.equals("fit_ha_em_legl") && Life.now % 20 == 3) for (var e : WORN.keySet()) if (e != null && Bodies.of(e) instanceof Bodies.Body b && b.parts.contains(d) && Life.STATES.get(e) instanceof Life.S st) { Barefoot.lone(d, who(st), "emma"); break; }   // [feet]
		Props.Prop had = LEGS.get(d);
		if (had != null && (leg.isEmpty() || !leg.equals(had.tag))) { LEGS.remove(d); had.discard(); had = null; }
		if (leg.isEmpty() || had != null || !(d.level() instanceof ServerLevel lv)) return;
		Props.Prop q = new Props.Prop(); q.from = d.position(); q.landed = true; q.bone = d; q.dur = Integer.MAX_VALUE; q.tag = leg;
		q.e = Props.spawn(lv, d.position(), Props.WORN);
		if (q.e == null) return;
		String tag = null; for (String t : d.entityTags()) if (t.startsWith("bm.") && (tag == null || t.length() > tag.length())) tag = t;
		var it = Props.stack("bm:" + leg); var t = new net.minecraft.nbt.CompoundTag(); t.putString("a", tag == null ? "" : tag); t.putBoolean("bmwear", true); t.putFloat("s", 1);
		net.minecraft.world.item.component.CustomData.set(DataComponents.CUSTOM_DATA, it, t);
		q.e.getSlot(0).set(it); Props.ALL.add(q); LEGS.put(d, q); Bodies.soon();
	}
}
