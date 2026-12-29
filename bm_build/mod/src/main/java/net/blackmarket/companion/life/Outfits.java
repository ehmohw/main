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
	static final List<String> FOUND = List.of("ne", "en", "hl", "he", "cv");
	private static final Map<String, String> NAME = new HashMap<>(Map.of("sp", "Spring", "su", "Summer", "au", "Autumn", "wi", "Winter", "ho", "Lounging", "ne", "Nether", "en", "End", "hl", "Hollow", "he", "Heist", "cv", "Caving"));
	static { NAME.put("re", "Regal"); }
	private static final Map<String, String> PRE = Map.of("emma", "em", "celi", "ce", "ava", "av", "pearlq", "pq", "leo", "le");
	private static final Map<TamableAnimal, String> WORN = new WeakHashMap<>();
	private record Want(String s, int since) {}
	private record Turn(int at, String to) {}
	private static final Map<TamableAnimal, Want> WANT = new WeakHashMap<>();
	private static final Map<TamableAnimal, Turn> TURN = new WeakHashMap<>();
	private static final Map<Display, Props.Prop> LEGS = new HashMap<>();
	/** owner|key: what it had on last, out or at home: the next body of it is made in that */
	private static final Map<String, String> LAST = new HashMap<>();

	static boolean does(String key) { return PRE.containsKey(key) && Seat.has("fit_ne_" + PRE.get(key) + "_body"); }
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
	static List<String> found(String owner, String key) { List<String> l = new ArrayList<>(); if (does(key)) for (String s : FOUND) if (Rooms.found(owner, key, s)) l.add(s); return l; }
	static boolean wears(String owner, String key, String s) { return of(key).contains(s) || found(owner, key).contains(s); }
	/** where you are, if it's one of those places: a job comes before the place it's in */
	private static String place(Life.S st) {
		if (st.owner != null && st.owner.entityTags().contains("bm.gvp")) return "he";
		return switch (st.f.level().dimension().identifier().toString()) { case "minecraft:the_nether" -> "ne"; case "minecraft:the_end" -> "en"; case "bm:hollow_throne" -> "hl"; default -> Footwear.rough((ServerLevel) st.f.level(), st.f.blockPosition()) && Seat.has("fit_cv_" + PRE.get(st.r.key) + "_body") ? "cv" : ""; };      // (4.4f: down a cave)
	}
	/** been there with you: it's in the wardrobe from now on */
	private static void find(Life.S st, String owner) {
		if (st.f.entityTags().contains(Rooms.PET) || st.owner == null || st.owner.isSpectator() || st.owner.level() != st.f.level() || st.f.distanceTo(st.owner) > 32) return;
		String s = place(st); if (s.isEmpty() || Rooms.found(owner, st.r.key, s)) return;
		Rooms.find(owner, st.r.key, s);
		st.owner.sendOverlayMessage(net.minecraft.network.chat.Component.literal("New outfit for " + st.r.name + ": " + name(s) + "!  It's in the Wardrobe.").withColor(0xFFE08A));
		Life.particles(st.f, "minecraft:wax_on", 14); Life.at(st.owner, "playsound minecraft:block.amethyst_block.chime player @s ~ ~ ~ 1 1.2");
	}
	/** (HomeWear) no helmet with a suit */
	static boolean bareheaded(TamableAnimal f) { return "he".equals(WORN.get(f)) && !Pajamas.on(f); }
	static List<String> of(String key) { String p = PRE.get(key); List<String> l = new ArrayList<>(); if (p != null) for (String s : ALL) if (Seat.has("fit_" + s + "_" + p + "_body")) l.add(s); return l; }
	static String name(String s) { return NAME.getOrDefault(s, s); }
	/** in one of them, now (and not in its pajamas, nor in a form that has none) */
	public static boolean on(Entity f) { return f instanceof TamableAnimal t && !WORN.getOrDefault(t, "").isEmpty() && !Pajamas.on(f) && Seat.part(t, "body") instanceof Display.ItemDisplay d && !cut(d, WORN.get(t), "fit_").isEmpty(); }
	static String worn(String owner, String key) { return LAST.getOrDefault(owner + "|" + key, ""); }
	/** (Footwear) it's in a spring one or a summer one: open toes, always */
	static boolean open(String owner, String key) { String s = worn(owner, key); return s.equals("sp") || s.equals("su"); }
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
	static void stopping() { for (Props.Prop p : LEGS.values()) p.discard(); LEGS.clear(); WORN.clear(); WANT.clear(); TURN.clear(); LAST.clear(); }

	/** you've chosen: "" by itself, own, or one of them. It changes there and then, if it can */
	static void choose(String owner, String key, String s) {
		Rooms.outfit(owner, key, s);
		for (Life.S st : List.copyOf(Life.STATES.values())) if (st.r.key.equals(key) && owner.equals(who(st))) { WANT.remove(st.f); String now = pick(st, owner); if (!now.equals(WORN.getOrDefault(st.f, "")) && st.lying == 0) turn(st, now); }
		if (!s.isEmpty() && !s.equals("cal") && !s.equals("rnd")) LAST.put(owner + "|" + key, s.equals("own") ? "" : s);
	}
	private static String who(Life.S st) { for (Rooms.Live l : Rooms.LIVE.values()) if (l.host == st.f) return l.r.owner; return st.owner == null ? null : st.owner.getUUID().toString(); }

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
	static final java.util.Set<String> COURT = java.util.Set.of("emma", "leo", "ava", "pearlq");
	private static String pick(Life.S st, String owner) {
		String key = st.r.key, c = Rooms.outfit(owner, key); List<String> has = of(key);
		if ((c.isEmpty() || c.equals("cal") || c.equals("rnd")) && COURT.contains(key) && kingdom(st.f)) return key.equals("pearlq") ? "re" : "";
		if (FOUND.contains(c)) return Rooms.found(owner, key, c) ? c : "";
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
			if (has.isEmpty()) return "";
			List<String> easy = casuals(st, owner);
			if (d >= 40 && d < 76 && !easy.isEmpty() && d % 3 != 0) return easy.get(d / 3 % easy.size());
			if (has.contains("ho")) return d < 40 ? "" : d < 76 ? "ho" : s.isEmpty() ? cal ? "" : has.get(d % (has.size() - 1)) : s;
			return d < 45 ? s.isEmpty() ? cal ? "" : has.get(d % has.size()) : s : "";                         // (the rest of the time it's in the clothes it's had for home all along)
		}
		String there = Rooms.isSmart(owner, key) ? place(st) : ""; if (!there.isEmpty()) return Rooms.found(owner, key, there) ? there : "";      // (dressed for it, once it's been)
		if (!Rooms.isSmart(owner, key) || has.isEmpty() || Footwear.rough(lv, at) || Rooms.dread(lv.getServer(), lv)) return "";
		List<String> easy = casuals(st, owner);
		if (sea(key) && (s.equals("sp") || s.equals("su")))          // (4.4e: these always go with open toes, and "her regular shoes [are] the most common option": so her own clothes are, too)
			return cal ? d < 68 ? "" : s : d < 55 ? "" : d < 85 ? s : easy.isEmpty() ? "" : easy.get(d % easy.size());
		if (cal) return d < 25 ? "" : s;
		if (!s.isEmpty()) return d < 72 ? s : d < 84 && !easy.isEmpty() && !s.equals("wi") ? easy.contains("cs") && s.equals("au") ? "cs" : easy.get(0) : d < 84 ? s : "";
		List<String> any = new ArrayList<>(has); any.remove("ho"); any.remove("wi"); any.addAll(easy); any.addAll(easy);
		return d < 70 || any.isEmpty() ? "" : any.get(d % any.size());                              // (nowhere in particular: her own, mostly)
	}
	private static void turn(Life.S st, String to) {
		TURN.put(st.f, new Turn(Life.now + 9, to));
		Life.gesture(st.f, "spin", 20, -1); Life.face(st.f, st.r, "happy", 60);
		Life.at(st.f, "playsound minecraft:item.armor.equip_leather neutral @a[distance=..12] ~ ~ ~ 0.7 1.2");
	}

	/** (Life, each second) */
	static void tick() {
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
			if (Life.now - w.since < (home ? 60 : 160) || st.lying != 0 || Life.busy(st) || st.f.getTarget() != null || Barefoot.posed(st.f) || Life.hovering(st.f)) continue;      // (a corner of another biome isn't a change of season)
			if (home && Rooms.LIVE.values().stream().anyMatch(l -> l.host == st.f && !l.task.isEmpty()) || !home && Rooms.fieldImmersive(owner, st.r.key) && Footwear.stillBlocked(st.f, st.owner)) continue;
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
			WORN.put(f, e.getValue().to); if (Life.STATES.get(f) instanceof Life.S st && who(st) instanceof String o) LAST.put(o + "|" + st.r.key, e.getValue().to);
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
		for (int i = 0; i < 3 && !m.isEmpty(); i++) { if (Seat.has(kind + s + "_" + m)) return kind + s + "_" + m; int u = m.lastIndexOf('_'); if (u < 3) break; m = m.substring(0, u); }
		return "";
	}
	private static final java.util.Set<Display> REGAL = java.util.Collections.newSetFromMap(new WeakHashMap<>());
	private static void dress(Display.ItemDisplay d, String s) {
		var id = ((ItemDisplayAccess) d).bm$item().get(DataComponents.ITEM_MODEL);
		if (id == null || !id.getNamespace().equals("bm")) return;
		String p = id.getPath();
		// (Queen Pearl's regal gown: the pack's own cut of each part, its face too, over whichever she's in)
		if (s.equals("re")) { String m = Seat.plain(d); if (m.startsWith("pq_") && !m.endsWith("_r") && Seat.has(m + "_r")) { REGAL.add(d); ((ItemDisplayAccess) d).bm$set(Seat.as(d, m + "_r")); } return; }
		if (REGAL.remove(d) && p.endsWith("_r")) { p = p.substring(0, p.length() - 2); ((ItemDisplayAccess) d).bm$set(Seat.as(d, p)); }
		if (p.startsWith("relax_le_head")) return;                       // (a hat on, or off for bed: no helmet, whichever)
		if (p.contains("le_leg") && !p.startsWith("le_leg") && !p.startsWith("fit_")) return;      // (Leo's legs are his own, boots and all, but not when he has his shoes off)
		String to = s.isEmpty() ? "" : cut(d, s, "fit_"), leg = s.isEmpty() ? "" : cut(d, s, "fitl_");
		if (!to.isEmpty()) { if (!p.equals(to)) Seat.over(d, to); }
		else if (p.startsWith("fit_")) Seat.back(d, p.substring(7));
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
