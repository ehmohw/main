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
		String k = RoomShoes.data.worn.getOrDefault(who + "|" + key, "");
		return Barefoot.isMaleFoot(who, key) && isOpenToe(k) ? "loafer" : k;
	}
	/** the owner, of Leo in bright yellow ones: "No rain boots for Leo.. pls.. what are those?! or tullius... or democratus..." */
	static boolean dry(String key) { return key.equals("leo") || key.equals("tul") || key.equals("demo"); }
	/** Weather/biome-aware footwear selection for active followers. */
	private static String rawWeatherKind(ServerLevel lv, BlockPos at, String who, String key) {
		if (key.equals("keeper") || !Barefoot.wearer(key) || RoomShoes.disabled() || !RoomShoes.hasRack(who, key) && Barefoot.isMaleFoot(who, key)) return "";      // (4.4: out of doors, no rack's asked for)
		int fm = Rooms.fieldMode(who, key);
		boolean male = Barefoot.isMaleFoot(who, key);
		boolean keep = fm == Rooms.FM_MANUAL || Rooms.keeps(who, key, "shoes");
		if (keep || fm == Rooms.FM_OFF) {
			String cur = keep ? RoomShoes.data.worn.getOrDefault(who + "|" + key, "") : "";
			return dry(key) && cur.equals("rain") ? "" : male && isOpenToe(cur) ? "loafer" : cur;
		}
		String biome = lv.getBiome(at).unwrapKey().map(k -> k.identifier().getPath()).orElse("");
		float temp = Outfits.high(lv, at) ? 0 : lv.getBiome(at).value().getBaseTemperature();
		if (male) {
			if (rough(lv, at)) return "";
			if (temp < 0.15f) return "snow";
			if (!dry(key) && lv.isRaining() && Moments.exposedToRain(lv, at)) return "rain";
			if (biome.contains("beach") || temp >= 1.2f) return "loafer";
			return "";
		}
		String themed = fitToes(lv, at, who, key, biome, temp); if (themed != null) return themed;
		if (Outfits.COURT.contains(key) && Outfits.kingdom(lv, net.minecraft.world.phys.Vec3.atCenterOf(at))) return "";
		if (rough(lv, at)) return "trek";
		if (Outfits.open(who, key) && (!key.equals("celi") || hot(biome, temp))) return temp < 0.15f ? "snow" : openToeChoice(who, key);          // (4.4b, the owner: "for spring/summer outfits - the followers always choose open-toed shoes")
		if (temp < 0.15f) return key.equals("celi") ? "" : "snow";
		if (lv.isRaining() && Moments.exposedToRain(lv, at)) return "rain";
		if (!airy(lv, at, biome, temp)) return "";
		if (biome.contains("beach")) return key.equals("ava") || key.equals("pearlq") ? "sandal" : "flip";
		// (4.4, the owner: "In appropriate biomes give all female followers a chance to change into open-toed shoes": hot places nearly always, mild ones on about two days in five, each on her own days)
		int day = Math.floorMod((int) (Ties.today() * 31L + key.hashCode() * 13L + biome.hashCode()), 100);
		// (4.4e, the owner: "have her regular shoes weighted at the most common option, with open-toed shoes weighed as 2nd most common. Same for Ava and Pearl"; "Celi has worn boots most of her life and only tends to wear open-toed in hot or beachy biomes".
		//  Where a spring or summer outfit comes up by itself, those days are open-toed already: fewer of the others are. All told it's about 45 days in 100, or 35)
		int open = key.equals("allie") ? temp >= 1.2f ? 95 : temp >= 0.6f ? 65 : 35 : key.equals("celi") ? hot(biome, temp) ? 70 : 4 : Outfits.sea(key) ? Outfits.breezy(lv, at, who, key) ? 20 : 35 : temp >= 1.2f ? 85 : temp >= 0.7f ? 42 : 20;
		return day < open * Outfits.toes(who, key) ? openToeChoice(who, key) : "";
	}
	static boolean hot(String biome, float temp) { return temp >= 0.95f || biome.contains("beach") && temp > 0.3f; }
	/** (choose) in its room: is it somewhere hot? */
	private static boolean hotAt(String id) {
		for (Rooms.Live l : Rooms.LIVE.values()) if (l.host != null && id.equals(l.r.owner + "|" + l.r.key)) { var b = l.host.level().getBiome(l.host.blockPosition()); return hot(b.unwrapKey().map(k -> k.identifier().getPath()).orElse(""), b.value().getBaseTemperature()); }
		return false;
	}
	/** 4.4: a place for boots, not toes: the Nether, the End, the pack's own dungeons, and deep underground */
	static boolean rough(ServerLevel lv, BlockPos at) {
		if (Outfits.kingdom(lv, net.minecraft.world.phys.Vec3.atCenterOf(at))) return false;                 // (it's a palace, whatever's over it)
		if (lv.dimension() != net.minecraft.world.level.Level.OVERWORLD) return true;
		return at.getY() < lv.getSeaLevel() - 12 && lv.getBrightness(net.minecraft.world.level.LightLayer.SKY, at.above()) == 0;
	}
	/** a place for open toes: up in the open air, dry, by day or a warm evening, nothing nasty about */
	private static boolean airy(ServerLevel lv, BlockPos at, String biome, float temp) {
		if (rough(lv, at) || lv.isRaining() && lv.getBiome(at).value().hasPrecipitation() || Rooms.dread(lv.getServer(), lv)) return false;
		if (at.getY() < lv.getSeaLevel() - 6 || lv.getBrightness(net.minecraft.world.level.LightLayer.SKY, at.above()) < 8) return false;
		for (String no : new String[] { "deep_dark", "dripstone", "sulfur", "swamp", "dark_forest", "pale_garden", "peaks", "windswept", "grove", "slope", "taiga", "snow", "frozen", "ice", "ocean" }) if (biome.contains(no) && !biome.contains("mangrove")) return false;
		return temp >= 0.5f && (temp >= 1.2f || lv.getDefaultClockTime() % 24000L < 13000L);
	}
	/** Returns the follower's daily open-toed shoe pick (heavily weighted toward flip-flops; sandals and unlocked lace-up sandals also in rotation). */
	/** 5.7, the owner: "add open-toed shoe variants to all of their different outfits. They can choose at random to wear them, with the royals preferring them just slightly less than the main closed-toe footwear"; "These can be worn in the nether and end, too, though it still
	 *  leans towards safety boots". Its own sandals (open_art.py), a different choice each day and for each outfit; null: not today, or it's in nothing that has any */
	private static String fitToes(ServerLevel lv, BlockPos at, String who, String key, String biome, float temp) {
		String fit = Outfits.worn(who, key); if (fit.isEmpty() || !Outfits.sandals(fit, key)) return null;
		boolean celi = key.equals("celi"), warm = fit.equals("sp") || fit.equals("su"), wet = lv.isRaining() && Moments.exposedToRain(lv, at);
		int odds = rough(lv, at) ? celi ? 12 : 24 : temp < 0.15f ? celi ? 15 : 28 : wet ? 15 : warm && (!celi || hot(biome, temp)) ? 100 : celi ? hot(biome, temp) ? 70 : 30 : Outfits.sea(key) ? 40 : 55;
		// (5.8, the owner: "Ava nor Pearl seem to have the open-toed preference. It definitely worked for Emma": one day's roll was next to the last one's, and it was six days of the one and then five of the other. Shaken up properly now; and never more than four days closed in a row, for whoever's fond of them)
		long day = Ties.today(); int h = roll(day, key, fit); if (h >= odds && odds >= 40) { boolean dry = true; for (int i = 1; i < 5; i++) dry &= roll(day - i, key, fit) >= odds; if (dry) h = h % odds; }
		if (h >= odds) return null;
		int w = Math.floorMod(h * 7 + (int) Ties.today(), 20);
		return !rough(lv, at) && temp >= 0.15f && !wet && w < 8 ? "flip" : w % 5 < 2 ? "lace" : "sandal";             // (nobody goes into the Nether, or snow, in flip-flops)
	}
	private static int roll(long day, String key, String fit) { long x = day * 0x9E3779B97F4A7C15L + key.hashCode() * 0xC2B2AE3D27D4EB4FL + fit.hashCode() * 0x165667B19E3779F9L; x ^= x >>> 31; x *= 0xBF58476D1CE4E5B9L; x ^= x >>> 29; return (int) Math.floorMod(x, 100L); }
	private static String openToeChoice(String who, String key) {
		String id = who + "|" + key;
		int r = Math.floorMod((int) (Ties.today() * 31L + key.hashCode() * 17L), 100);
		if (RoomShoes.data.lace.contains(id)) {
			if (r < 65) return "flip";
			if (r < 85) return "sandal";
			return "lace";
		}
		return r < 75 ? "flip" : "sandal";
	}
	private record Handed(String kind, String biome, boolean rain) {}
	private static final Map<String, Handed> HANDED_OVERRIDE = new java.util.HashMap<>();
	private static final Map<TamableAnimal, String> BIO_KIND_CACHE = new java.util.WeakHashMap<>();
	private static final Map<TamableAnimal, Integer> BIO_KIND_AT = new java.util.WeakHashMap<>();

	private static String smartKind(ServerLevel lv, BlockPos at, String who, String key) { return smartKind(lv, at, who, key, null); }
	/** Biome/weather-aware footwear for active field followers in Dynamic (FM_SMART) mode (4.1e: honors player-handed shoes until biome/weather changes, cached 20 ticks). */
	private static String smartKind(ServerLevel lv, BlockPos at, String who, String key, TamableAnimal f) {
		if (RoomShoes.disabled() || !RoomShoes.hasRack(who, key) && Barefoot.isMaleFoot(who, key)) return "";
		String id = who + "|" + key;
		if (f != null) {
			Integer cachedAt = BIO_KIND_AT.get(f);
			if (cachedAt != null && Life.now - cachedAt < 20 && Life.now >= cachedAt && !HANDED_OVERRIDE.containsKey(id)) {
				String ck = BIO_KIND_CACHE.get(f);
				if (ck != null) return ck;
			}
		}
		String biome = lv.getBiome(at).unwrapKey().map(k -> k.identifier().getPath()).orElse("");
		boolean rain = lv.isRaining() && Moments.exposedToRain(lv, at);
		Handed ho = HANDED_OVERRIDE.get(id);
		if (ho != null) {
			if (ho.biome.equals(biome) && ho.rain == rain) return ho.kind;
			HANDED_OVERRIDE.remove(id);
		}
		String out = rawWeatherKind(lv, at, who, key);
		if (f != null) { BIO_KIND_CACHE.put(f, out); BIO_KIND_AT.put(f, Life.now); }
		return out;
	}
	static String kind(String who, String key, String leg) { return kind(who, key, leg, null); }
	static String kind(String who, String key, String leg, TamableAnimal f) {
		String k = (f != null && !f.entityTags().contains(Rooms.PET) && f.level() instanceof ServerLevel lv)
			? smartKind(lv, f.blockPosition(), who, key, f)
			: kind(who, key);
		String baseLeg = leg.endsWith("_r") || leg.endsWith("_g") ? leg.substring(0, leg.length() - 2) : leg;
		if (!k.isEmpty() && !Seat.has(k + "_" + leg) && !Seat.has(k + "_" + baseLeg) && k.equals("flip") && (Seat.has("sandal_" + leg) || Seat.has("sandal_" + baseLeg))) k = "sandal";
		return !k.isEmpty() && (Seat.has(k + "_" + leg) || Seat.has(k + "_" + baseLeg)) ? k : "";
	}
	/** 6.4 [feet], the owner: "their shoes removed often change to a different model than what they actually removed": what's on that foot this moment, by itself ("": there's no telling) */
	static String took(Display.ItemDisplay leg, boolean indoors) {
		var id = leg == null ? null : leg.getSlot(0).get().get(DataComponents.ITEM_MODEL); if (id == null) return ""; var m = java.util.regex.Pattern.compile("^(fit_[a-z0-9]+_)?(?:(snow|rain|trek|sandal|lace|flip|slipper|loafer)_)?(.*)$").matcher(id.getPath()); if (!m.matches()) return "";
		String fit = m.group(1) == null ? "" : m.group(1), kind = m.group(2), g = m.group(3); if (g.startsWith("shoeonly_") || g.startsWith("sock") || g.startsWith("bare") || g.startsWith("foot")) return "";
		for (int i = 0; i < 4; i++) { for (String f : fit.isEmpty() ? new String[] { "" } : new String[] { fit, "" }) for (String k : kind != null ? new String[] { kind + "off_" } : indoors ? new String[] { "shoeonly_", "shoe_" } : new String[] { "shoe_", "shoeonly_" }) if (Seat.has(f + k + g)) return f + k + g; int u = g.lastIndexOf('_'); if (u < 3) break; g = g.substring(0, u); }
		return "";
	}
	/** the pair by itself, for the leg it's off (indoors: with no sock in it); returns "" if no off-shoe model exists */
	static String off(String who, String key, String leg, boolean indoors) {
		String hs = indoors ? homeShoe(who, key) : null;
		String k = hs != null ? (!hs.isEmpty() && Seat.has(hs + "_" + leg) ? hs : "") : kind(who, key, leg);
		if (k.equals("sandal") || k.equals("lace") || k.equals("flip")) { String fit = Outfits.worn(who, key), g = leg; if (!fit.isEmpty()) for (int i = 0; i < 3; i++) { if (Seat.has("fit_" + fit + "_" + k + "off_" + g)) return "fit_" + fit + "_" + k + "off_" + g; int u = g.lastIndexOf('_'); if (u < 3) break; g = g.substring(0, u); } }
		if (!k.isEmpty() && Seat.has(k + "off_" + leg)) return k + "off_" + leg;
		{ String fit = Outfits.worn(who, key), g = leg; if (!fit.isEmpty()) for (int i = 0; i < 3; i++) { String q = "fit_" + fit + (indoors ? "_shoeonly_" : "_shoe_") + g; if (k.isEmpty() && Seat.has(q)) return q; int u = g.lastIndexOf('_'); if (u < 3) break; g = g.substring(0, u); } }      // (5.8: the outfit's own)
		if (indoors && Seat.has("shoeonly_" + leg)) return "shoeonly_" + leg;
		if (Seat.has("shoe_" + leg)) return "shoe_" + leg;
		if (Seat.has("shoeonly_" + leg)) return "shoeonly_" + leg;
		return "";
	}
	static String effectiveKind(String who, String key) { String hs = homeShoe(who, key); return hs != null ? hs : kind(who, key); }
	/** (RoomShoes.first) off calling on somebody: which pair? The owner: "Followers will choose one of the 3 pairs to wear when visiting someone" */
	static void visiting(Rooms.Live l) { Day d = of(l); if (d.picked || Barefoot.barefooter(l.r.key) || !RoomShoes.data.open.contains(l.r.owner + "|" + l.r.key)) return; d.picked = true; choose(l.r.owner + "|" + l.r.key, true); Barefoot.reshoe(l.host); }
	private static void choose(String id) { choose(id, false); }
	static void choose(String id, boolean call) {
		int bar = id.indexOf('|');
		String owner = bar > 0 ? id.substring(0, bar) : "", key = bar > 0 ? id.substring(bar + 1) : id;
		if (Barefoot.barefooter(key)) { HOME_SHOE.remove(id); RoomShoes.data.worn.put(id, ""); RoomShoes.setFootLockChoice(owner, key, "bare", "", null); RoomShoes.dirty = true; return; }
		boolean male = Barefoot.isMaleFoot(owner, key);
		List<String> k = male
			? new ArrayList<>(List.of("", "loafer", "loafer", "slipper", "slipper"))
			: new ArrayList<>(List.of("", "sandal", "sandal", "flip", "flip", "slipper", "slipper"));
		if (!male && RoomShoes.data.lace.contains(id)) { k.add("lace"); k.add("lace"); }
		boolean boots = key.equals("celi") && !hotAt(id);
		if (boots) { k.removeIf(Footwear::isOpenToe); k.add(""); }
		if (!male && !boots && Outfits.open(owner, key)) k.removeIf(x -> x.isEmpty() || x.equals("slipper"));
		String was = RoomShoes.data.worn.getOrDefault(id, ""); if (id.endsWith("|keeper")) { k.add(""); k.add(""); k.add(""); }      // (she's none of her own: her feet as they are, or socks)
		k.removeIf(x -> x.equals(was) && !call || call && x.equals("slipper") || Rack.away(id, x));
		HOME_SHOE.remove(id);
		RoomShoes.data.worn.put(id, k.isEmpty() ? "" : k.get(Rooms.rnd(k.size()))); RoomShoes.dirty = true;
	}

	static String who(Life.S st) {
		for (Rooms.Live l : Rooms.LIVE.values()) if (l.host == st.f) return l.r.owner;
		return st.owner == null ? null : st.owner.getUUID().toString();
	}
	private static boolean home(TamableAnimal f) { for (Rooms.Live l : Rooms.LIVE.values()) if (l.host == f) return true; return false; }

	/** a leg as it should be with its shoes on: its own, or the pair it's in */
	/** Remembers the last footwear worn in the field so followers come home wearing those exact shoes. */
	private static final Map<String, String> LAST_FIELD = new java.util.HashMap<>();
	/** Active follower standing inside their own room: 0 = barefoot, 1 = socks, 2 = slippers. */
	private static final Map<java.util.UUID, Integer> OWN_ROOM_PICK = new java.util.HashMap<>();
	/** Tracks followers who slipped into their default navy shoes / Celi's boots without socks (no phantom socks on removal!). */
	private static final Set<String> SOCKLESS = new HashSet<>();
	static boolean isSockless(String who, String key) { return who != null && key != null && SOCKLESS.contains(who + "|" + key); }
	static void setSockless(String who, String key, boolean on) { if (who == null || key == null) return; if (on) SOCKLESS.add(who + "|" + key); else SOCKLESS.remove(who + "|" + key); }
	/** One step of a real physical footwear/sock change sequence. */
	private enum PhaseKind { REMOVE_SHOE, REMOVE_SOCK, PUT_SOCK, PUT_SHOE }
	private static final class SwapPhase {
		final PhaseKind kind; final String to, g; final int dur; final int[] pop; final boolean seated, mirror;
		int start; final boolean[] did = { false, false }; final boolean[] placed = { false, false };
		final Vec3[] flyFrom = new Vec3[2], flyTo = new Vec3[2]; final int[] flyAt = { -1, -1 }; final float[] flyYaw = new float[2];
		SwapPhase(PhaseKind kind, String to, String g, int dur, int pop0, int pop1, boolean seated) {
			this(kind, to, g, dur, pop0, pop1, seated, false);
		}
		SwapPhase(PhaseKind kind, String to, String g, int dur, int pop0, int pop1, boolean seated, boolean mirror) {
			this.kind = kind; this.to = to; this.g = g; this.dur = Math.max(24, dur); this.pop = new int[] { pop0, pop1 }; this.seated = seated; this.mirror = mirror;
		}
	}
	/** Immersive field clothing swap state per active follower. */
	private static final class FieldSwap {
		String shown = null, finalTo = null;
		final String[] foot = { null, null };
		final java.util.ArrayDeque<SwapPhase> queue = new java.util.ArrayDeque<>();
		SwapPhase cur;
		boolean swapping;
		int at; int stillTicks, chainUntil;
		double lastX, lastZ;
		boolean hasPos;
		final Props.Prop[] hand = new Props.Prop[2];
		final Props.Prop[] dropped = new Props.Prop[2];
		final Props.Prop[] droppedSocks = new Props.Prop[2];
		int dropPuffAt;
		/** 7.4, the owner: "Even better if they could battle with a missing shoe or sock or even barefoot if they got interrupted mid shoe change for battle or if you run off (a gag)": a foot that isn't as the other is */
		boolean mixed() { return shown != null && foot[0] != null && foot[1] != null && (!shown.equals(foot[0]) || !shown.equals(foot[1])); }
	}
	private static final Map<java.util.UUID, FieldSwap> FIELD_SWAPS = new java.util.HashMap<>();
	/** (Pedicure) what its feet are in, out with you */
	static String showing(TamableAnimal f) { FieldSwap fs = FIELD_SWAPS.get(f.getUUID()); return fs == null || fs.shown == null ? "" : fs.shown; }
	static boolean swapping(TamableAnimal f) {
		if (f == null) return false; if (Pedicure.on(f)) return true;
		FieldSwap fs = FIELD_SWAPS.get(f.getUUID());
		return fs != null && fs.swapping;
	}
	static boolean isChaining(TamableAnimal f) {
		FieldSwap fs = f == null ? null : FIELD_SWAPS.get(f.getUUID());
		return fs != null && (!fs.queue.isEmpty() || Life.now < fs.chainUntil);
	}
	static boolean isFieldBare(TamableAnimal f) {
		FieldSwap fs = f == null ? null : FIELD_SWAPS.get(f.getUUID());
		return fs != null && "__bare".equals(fs.shown);
	}
	/** (Handover.take) Carries the at-home follower's EXACT shoes/socks/barefoot state onto the summoned field body so footwear never vanishes on summon. */
	static void carryFromHome(String owner, String key, TamableAnimal fromHome, TamableAnimal toField, java.util.Collection<? extends net.minecraft.world.entity.Entity> homeParts, java.util.Collection<? extends net.minecraft.world.entity.Entity> fieldParts) {
		if (owner == null || key == null || fromHome == null || toField == null) return;
		if (RoomShoes.disabled() || !RoomShoes.hasRack(owner, key) && Barefoot.isMaleFoot(owner, key)) {
			FieldSwap fs0 = FIELD_SWAPS.computeIfAbsent(toField.getUUID(), u -> new FieldSwap());
			fs0.shown = ""; fs0.foot[0] = fs0.foot[1] = "";
			OWN_ROOM_PICK.remove(toField.getUUID());
			return;
		}
		String state; Sock sock = null; int grime = 0;
		Barefoot.Pair bp = Barefoot.pair(fromHome);
		if (bp != null && (bp.off[0] || bp.off[1])) {
			Sock on = Barefoot.sock(fromHome);
			if (on != null) { state = "__socks"; sock = on; grime = bp.grime; }
			else state = "__bare";
		} else {
			String hs = homeShoe(owner, key);
			state = hs != null ? hs : kind(owner, key);
		}
		FieldSwap fs = FIELD_SWAPS.computeIfAbsent(toField.getUUID(), u -> new FieldSwap());
		fs.shown = state;
		fs.foot[0] = fs.foot[1] = state;
		if (state.equals("__bare")) OWN_ROOM_PICK.put(toField.getUUID(), 0);
		else if (state.equals("__socks")) OWN_ROOM_PICK.put(toField.getUUID(), 1);
		else if (state.equals("slipper")) OWN_ROOM_PICK.put(toField.getUUID(), 2);
		else OWN_ROOM_PICK.remove(toField.getUUID());
		Boolean avaCas = key.equals("ava") ? (AVA_KEEP.containsKey(fromHome) ? AVA_KEEP.get(fromHome) : casual(owner, fromHome)) : null;
		freshForced(homeParts, owner, key, fromHome, state, sock, grime, avaCas);
		freshForced(fieldParts, owner, key, toField, state, sock, grime, avaCas);
	}
	/** True when an active follower's owner is still moving (or the follower is busy/fighting), used to defer immersive field swaps. */
	static boolean stillBlocked(TamableAnimal f, ServerPlayer p) {
		if (f == null || Life.carrying(f) || f.entityTags().contains("bm.emcar") || f.getTarget() != null || f.entityTags().contains("bm.lfh") || f.isNoAi() || Trance.active(f) || Barefoot.posed(f)) return true;
		// 4.1y: Hovering followers (Wraithfire/Ethereal Emma) only start immersive seated shoe swaps when over solid ground
		if (Life.hovering(f) && f.level() instanceof ServerLevel sl && sl.getBlockState(f.blockPosition().below()).getCollisionShape(sl, f.blockPosition().below()).isEmpty()) return true;
		if (p == null) return false;
		FieldSwap fs = FIELD_SWAPS.computeIfAbsent(f.getUUID(), u -> new FieldSwap());
		if (fs.hasPos) {
			double dx = p.getX() - fs.lastX, dz = p.getZ() - fs.lastZ;
			if (dx * dx + dz * dz > 0.0225) fs.stillTicks = 0; // moved > 0.15 blocks
			else fs.stillTicks = Math.min(200, fs.stillTicks + Math.max(0, Math.min(40, Life.now - fs.at)));      // (by the clock: Leo and Cecil are only asked about once a second)
		}
		fs.lastX = p.getX(); fs.lastZ = p.getZ(); fs.hasPos = true; fs.at = Life.now;
		return fs.stillTicks < 35;
	}
	/**
	 * 5.8, the owner: "Emma does change her shoes a lot. Aside from biome, dimension, weather, dynamic changes... may be good to put in a cooldown for how often she changes them as a follower if she's been in the same biome with the same weather". Whatever it's in stays on for ten
	 * minutes, as long as it's the same place, the same weather and the same outfit; the corner of another biome isn't another place for half a minute; and from one room to the next, indoors, isn't outside.
	 */
	private static final class Settled { String on, where, dim; int since, inside = -100000; boolean room, after; }
	private static final Map<TamableAnimal, Settled> SETTLED = new WeakHashMap<>();
	private static final int COOL = 12000;
	private static String where(ServerLevel lv, TamableAnimal f, String who, String key, Settled t) {
		BlockPos at = f.blockPosition(); boolean in = ownRoom(lv, f, who, key) != null; if (in) { t.inside = Life.now; t.room = true; } else if (t.room && (Life.now - t.inside > 2400 || lv.canSeeSky(at))) t.room = false;
		return lv.dimension().identifier() + "|" + lv.getBiome(at).unwrapKey().map(k -> k.identifier().getPath()).orElse("") + "|" + (lv.isRaining() && Moments.exposedToRain(lv, at)) + "|" + t.room + "|" + rough(lv, at) + "|" + Outfits.worn(who, key);
	}
	/** (FootSpa) it's changed too lately to go changing again of its own accord */
	static boolean settled(TamableAnimal f, String who, String key) { Settled t = SETTLED.get(f); return t != null && t.on != null && Life.now >= t.since && Life.now - t.since < COOL && f.level() instanceof ServerLevel lv && where(lv, f, who, key, t).equals(t.where); }
	/** (FootSpa, as a moment without them ends) */
	static void release(TamableAnimal f) { Settled t = new Settled(); t.after = true; SETTLED.put(f, t); }
	private static String wantField(ServerLevel lv, TamableAnimal f, String who, String key) {
		String want = wantNow(lv, f, who, key), id = who + "|" + key;
		if (who == null || RoomShoes.disabled() || Barefoot.barefooter(key) || RoomShoes.footLocked(who, key) || Rooms.fieldMode(who, key) != Rooms.FM_SMART || Rooms.keeps(who, key, "shoes") || HANDED_OVERRIDE.containsKey(id) || FootSpa.whim(f) != null) { SETTLED.remove(f); return want; }
		Settled t = SETTLED.computeIfAbsent(f, k -> new Settled()); String w = where(lv, f, who, key, t), dim = lv.dimension().identifier().toString();
		if (t.on == null) { t.on = want; t.where = w; t.dim = dim; t.since = t.after ? Life.now : Life.now - COOL; return want; }                                   // (just out: whatever it's in is where it starts from)
		if (want.equals(t.on)) { t.where = w; t.dim = dim; return want; }
		if (Life.now >= t.since && dim.equals(t.dim) && Life.now - t.since < (w.equals(t.where) ? COOL : 600)) return t.on;
		t.on = want; t.where = w; t.dim = dim; t.since = Life.now; return want;
	}
	private static String wantNow(ServerLevel lv, TamableAnimal f, String who, String key) {
		if (Barefoot.barefooter(key) && !RoomShoes.disabled()) {                                   // (Ashur: whatever the place, or the weather)
			String lm = RoomShoes.footLockState(who, key), sh = RoomShoes.footLockShoe(who, key);
			return "socks".equals(lm) ? "__socks" : "shoes".equals(lm) && !sh.isEmpty() ? sh : "__bare";
		}
		if (RoomShoes.disabled() || !RoomShoes.hasRack(who, key) && Barefoot.isMaleFoot(who, key)) return "";
		// (5.4, the owner: "if shoes are locked to flip flops, but outfits are set to dynamic... Will followers keep their flip flops in any outfit": yes, and wherever they are. A lock's a lock)
		if (RoomShoes.footLocked(who, key) && Rooms.fieldMode(who, key) == Rooms.FM_SMART) { String lm = RoomShoes.footLockState(who, key), sh = RoomShoes.footLockShoe(who, key); if ("bare".equals(lm)) return "__bare"; if ("socks".equals(lm)) return "__socks"; if ("shoes".equals(lm)) return sh == null ? "" : sh; }
		int fm = Rooms.fieldMode(who, key);
		if (fm == Rooms.FM_MANUAL || fm == Rooms.FM_OFF || Rooms.keeps(who, key, "shoes")) return fm != Rooms.FM_OFF ? RoomShoes.data.worn.getOrDefault(who + "|" + key, "") : "";
		if (!RoomShoes.disabled() && ownRoom(lv, f, who, key) != null) {
			if (RoomShoes.footLocked(who, key)) {
				String lm = RoomShoes.footLockState(who, key);
				if ("bare".equals(lm)) return "__bare";
				if ("socks".equals(lm)) return "__socks";
				if ("shoes".equals(lm)) return RoomShoes.footLockShoe(who, key);
			}
			int pick = ownRoomChoice(f, who, key);
			if (Barefoot.isMaleFoot(who, key)) return pick == 0 ? "__socks" : "slipper";
			return pick == 0 ? "__bare" : pick == 1 ? "__socks" : "slipper";
		}
		OWN_ROOM_PICK.remove(f.getUUID());
		if (!HANDED_OVERRIDE.containsKey(who + "|" + key)) { String w = FootSpa.whim(f); if (w != null) return w; }      // (5.4: a pool, puddles, a fire: FootSpa.whims)
		FieldSwap fs = FIELD_SWAPS.get(f.getUUID());
		// Beach flip-flop guard: if already wearing flip-flops, never trigger a redundant swap when entering a beach biome.
		String sk = smartKind(lv, f.blockPosition(), who, key);
		if (fs != null && "flip".equals(fs.shown) && "flip".equals(sk)) return "flip";
		return sk;
	}
	/** what's coming off: the very one that's on that foot, if it's a shoe */
	private static ItemStack comingOff(TamableAnimal f, int n, String state, String who, String key, String leg) {
		if (state != null && state.startsWith("__")) return droppedItem(state, who, key, leg);
		String m = took(Seat.part(f, n == 0 ? "legr" : "legl"), false); return m.isEmpty() ? droppedItem(state, who, key, leg) : Rack.trod(Props.stack("bm:" + m), m, who + "|" + key);
	}
	private static ItemStack droppedItem(String state, String who, String key, String leg) {
		if (state == null || state.equals("__bare")) return ItemStack.EMPTY;
		if (state.equals("__socks")) {
			Sock s = kept(who, key) instanceof Sock sk ? sk : under(key, leg);
			if (s == null) s = PLAIN.get(Math.floorMod(key.hashCode() + (int) Ties.today(), PLAIN.size()));
			return item(s, grime(who, key));
		}
		// (7.3b, the owner: "Spawned shoe models (that appear next to a follower in the field) often dont match what followers actually end up putting on": it was the plain one of its sort, whatever they'd got on. The outfit's own, first)
		String fit = Outfits.worn(who, key), g = leg; if (fit != null && !fit.isEmpty()) for (int i = 0; i < 4; i++) { for (String k : state.isEmpty() ? new String[] { "shoe_", "shoeonly_" } : new String[] { state + "off_" }) if (Seat.has("fit_" + fit + "_" + k + g)) return Rack.trod(Props.stack("bm:fit_" + fit + "_" + k + g), k, who + "|" + key); int u = g.lastIndexOf('_'); if (u < 3) break; g = g.substring(0, u); }
		String model = state.isEmpty() ? (Seat.has("shoeonly_" + leg) ? "shoeonly_" + leg : Seat.has("shoe_" + leg) ? "shoe_" + leg : "")
			: Seat.has(state + "off_" + leg) ? state + "off_" + leg
			: Seat.has("shoeonly_" + leg) ? "shoeonly_" + leg : Seat.has("shoe_" + leg) ? "shoe_" + leg : "";
		return model.isEmpty() ? ItemStack.EMPTY : Rack.trod(Props.stack("bm:" + model), model, who + "|" + key);
	}
	private static void clearHands(FieldSwap fs) {
		for (int n = 0; n < 2; n++) { if (fs.hand[n] != null) fs.hand[n].discard(); fs.hand[n] = null; }
	}
	private static void puffProp(ServerLevel lv, FieldSwap fs) {
		for (Props.Prop[] arr : new Props.Prop[][] { fs.dropped, fs.droppedSocks }) {
			for (int n = 0; n < 2; n++) {
				Props.Prop pr = arr[n];
				if (pr == null) continue;
				if (pr.e != null && !pr.e.isRemoved()) {
					Vec3 at = pr.e.position();
					lv.getServer().getCommands().performPrefixedCommand(
						lv.getServer().createCommandSourceStack().withSuppressedOutput().withLevel(lv).withPosition(at),
						"particle minecraft:poof ~ ~0.12 ~ 0.14 0.06 0.14 0.02 5");
				}
				pr.discard();
				arr[n] = null;
			}
		}
		fs.dropPuffAt = 0;
	}
	private static Sock currentSock(String who, String key, String legR) {
		Sock s = kept(who, key) instanceof Sock sk ? sk : under(key, legR);
		return s != null ? s : PLAIN.get(Math.floorMod(key.hashCode() + (int) Ties.today(), PLAIN.size()));
	}
	private static Props.Prop spawnShoeAt(ServerLevel lv, TamableAnimal f, SitPose.Rig rig, String state, String who, String key, int n, ShoePose.Shoe sh, float yaw) {
		String legR = Seat.part(f, "legr") instanceof Display.ItemDisplay ld ? Seat.plain(ld) : key.substring(0, 2) + "_legr";
		String leg = n == 0 ? legR : legR.replace("_legr", "_legl");
		ItemStack it = droppedItem(state, who, key, leg);
		if (it.isEmpty()) return null;
		Props.Prop p = Seat.prop(lv, f.position().add(Seat.turned(sh.at(), yaw)), yaw - sh.turn(), it);
		if (p != null) { p.landed = true; Seat.turn(p.e, new org.joml.Quaternionf().rotateX((float) Math.toRadians(sh.tip())), rig.k() * 16f * sh.size(), 0); }
		return p;
	}
	private static void moveShoe(Props.Prop p, TamableAnimal f, SitPose.Rig rig, ShoePose.Shoe sh, float yaw) {
		if (p == null || p.e == null || sh == null) return;
		p.e.snapTo(f.position().add(Seat.turned(sh.at(), yaw)), yaw - sh.turn(), 0);
		Seat.turn(p.e, new org.joml.Quaternionf().rotateX((float) Math.toRadians(sh.tip())), rig.k() * 16f * sh.size(), 2);
	}
	private static void dropPair(ServerLevel lv, TamableAnimal f, String state, String who, String key, FieldSwap fs) {
		puffProp(lv, fs);
		if (state == null || state.equals("__bare")) return;
		float yaw = Seat.part(f, "body") instanceof Display.ItemDisplay bd ? bd.getYRot() : f.yBodyRot;
		String legR = Seat.part(f, "legr") instanceof Display.ItemDisplay ld ? Seat.plain(ld) : key.substring(0, 2) + "_legr";
		SitPose.Rig rig = SitPose.rig(key, legR);
		if (state.equals("__socks")) {
			ItemStack it = item(currentSock(who, key, legR), grime(who, key));
			for (int n = 0; n < 2; n++) {
				Props.Prop p = Seat.prop(lv, f.position().add(Seat.turned(new org.joml.Vector3f(n == 0 ? -0.28f : -0.44f, 0.02f, n == 0 ? 0.22f : 0.30f), yaw)), yaw + (n == 0 ? 25 : -35), it.copy());
				if (p != null) { p.landed = true; Seat.turn(p.e, new org.joml.Quaternionf(), rig.k() * 14f, 0); }
				fs.dropped[n] = p;
			}
		} else {
			for (int n = 0; n < 2; n++) fs.dropped[n] = spawnShoeAt(lv, f, rig, state, who, key, n, ShoePose.rest(rig, false, n, true), yaw);
		}
		fs.dropPuffAt = Life.now + 75;
	}
	private static boolean hasUnderSock(String state, String key, String legM) {
		return state != null && (state.isEmpty() || state.equals("snow") || state.equals("rain") || state.equals("trek")) && under(key, legM) != null;
	}
	static boolean isOpenToe(String state) {
		return "sandal".equals(state) || "flip".equals(state) || "lace".equals(state);
	}
	private static void startNextPhase(ServerLevel lv, Life.S st, FieldSwap fs, String who, String key) {
		clearHands(fs);
		TamableAnimal f = st.f;
		SwapPhase ph = fs.queue.poll();
		if (ph == null) {
			fs.cur = null;
			fs.swapping = false;
			fs.shown = fs.finalTo != null ? fs.finalTo : fs.shown;
			fs.foot[0] = fs.foot[1] = fs.shown;
			fs.finalTo = null;
			if (!Trance.active(f) && st.lying == 0) f.removeTag("bm.lfz");
			return;
		}
		fs.cur = ph;
		for (int n = 0; n < 2; n++) {
			int foot = ph.mirror ? (1 - n) : n;
			if (fs.foot[foot] != null) {
				String on = fs.foot[foot];
				boolean off = on.startsWith("__");
				ph.did[n] = switch (ph.kind) { case REMOVE_SHOE -> off; case REMOVE_SOCK -> !off || on.equals("__bare"); case PUT_SOCK -> !off || on.equals("__socks"); default -> on.equals(ph.to); };
			}
		}      // (going on with one it was called away from: that foot's been seen to)
		ph.start = Life.now;
		fs.swapping = true;
		st.moveTo = null; st.moveToE = null; st.later = "";
		f.getNavigation().stop();
		f.setDeltaMovement(0, f.getDeltaMovement().y, 0);
		f.setInSittingPose(false);
		f.addTag("bm.lfz");
		// If putting shoes ON, either pick up her own removed pair (no duplicate!) or place the new pair beside her (mirrored left when old shoes sit on her right).
		if (ph.kind == PhaseKind.PUT_SHOE) {
			float yaw = Seat.part(f, "body") instanceof Display.ItemDisplay bd ? bd.getYRot() : f.yBodyRot;
			String legR = Seat.part(f, "legr") instanceof Display.ItemDisplay ld ? Seat.plain(ld) : key.substring(0, 2) + "_legr";
			SitPose.Rig rig = SitPose.rig(key, legR);
			for (int n = 0; n < 2; n++) {
				int foot = ph.mirror ? (1 - n) : n;
				if (!ph.mirror && fs.dropped[n] != null && fs.dropped[n].e != null && !fs.dropped[n].e.isRemoved()) {
					fs.hand[n] = fs.dropped[n];
					fs.dropped[n] = null;
				} else {
					ShoePose.Shoe rest = ShoePose.rest(rig, false, n, true);
					if (ph.mirror) rest = ShoePose.mirror(rest);
					fs.hand[n] = spawnShoeAt(lv, f, rig, ph.to, who, key, foot, rest, yaw);
				}
			}
		}
		if (ph.seated) fs.chainUntil = Life.now + 20;
		// Pad intermediate phases extra so network/tick skew never triggers an early stand-up fade-out before the next seated phase arrives.
		int sendTicks = fs.queue.isEmpty() ? ph.dur + SitPose.UP : ph.dur + SitPose.UP + 20;
		Life.gesture(f, ph.g, sendTicks, -1);
		Life.at(f, "playsound minecraft:item.armor.equip_leather neutral @a[distance=..12] ~ ~ ~ 0.6 " + (ph.kind == PhaseKind.PUT_SHOE || ph.kind == PhaseKind.PUT_SOCK ? "1.15" : "0.95"));
	}
	private static void beginFieldSwap(ServerLevel lv, Life.S st, FieldSwap fs, String who, String key, String target) {
		TamableAnimal f = st.f;
		clearHands(fs);
		fs.queue.clear();
		fs.finalTo = target;
		String from = fs.shown == null ? "" : fs.shown;
		for (int n = 0; n < 2; n++) if (fs.foot[n] == null || !fs.mixed()) fs.foot[n] = from;
		String legM = Seat.part(f, "legr") instanceof Display.ItemDisplay ld ? Seat.plain(ld) : "";
		SitPose.Rig rig = SitPose.rig(key, legM);
		ShoePose.Times tm = ShoePose.times(rig);
		boolean fromShoe = !from.equals("__bare") && !from.equals("__socks");
		boolean toShoe = !target.equals("__bare") && !target.equals("__socks");
		boolean male = Barefoot.isMaleFoot(who, key);
		boolean fromSock = male || from.equals("__socks") || (!isSockless(who, key) && hasUnderSock(from, key, legM));
		// Emma & Celi can sometimes slip into their default navy shoes / boots barefoot without socks (30% chance); males NEVER go sockless!
		boolean goSockless = !male && target.isEmpty() && under(key, legM) != null && !fromSock && Rooms.rnd(10) < 3;
		if (target.isEmpty() && under(key, legM) != null) setSockless(who, key, goSockless);
		boolean toSock = male || target.equals("__socks") || (hasUnderSock(target, key, legM) && !isSockless(who, key));
		boolean seatedNow = false;
		// Phase 1: Remove old shoes (one foot at a time — footwear-aware dynamic standing kick-off / heel-slip / hand-tug, or seated for gowns/multi-step!)
		if (fromShoe) {
			String afterShoe = fromSock ? "__socks" : "__bare";
			boolean multi = (fromSock && !toSock) || (!fromSock && toSock) || toShoe;
			boolean slipOn = "flip".equals(from) || "slipper".equals(from);
			boolean sandal = "sandal".equals(from) || "lace".equals(from);
			boolean useSeated = rig.gown() || multi || (slipOn ? Rooms.rnd(10) == 0 : Rooms.rnd(4) == 0);
			if (useSeated) {
				fs.queue.add(new SwapPhase(PhaseKind.REMOVE_SHOE, afterShoe, ShoePose.name(false, false, false, rig), tm.end, tm.pop[0], tm.pop[1], true));
				seatedNow = true;
			} else if (slipOn) {
				if (Rooms.rnd(10) < 6) fs.queue.add(new SwapPhase(PhaseKind.REMOVE_SHOE, afterShoe, ShoePose.name("kickoff", rig), ShoePose.KICK_END, ShoePose.KICK_POP[0], ShoePose.KICK_POP[1], false));
				else fs.queue.add(new SwapPhase(PhaseKind.REMOVE_SHOE, afterShoe, ShoePose.name("toeoff", rig), ShoePose.TOE_END, ShoePose.TOE_POP[0], ShoePose.TOE_POP[1], false));
			} else if (sandal) {
				if (Rooms.rnd(2) == 0) fs.queue.add(new SwapPhase(PhaseKind.REMOVE_SHOE, afterShoe, ShoePose.name("toeoff", rig), ShoePose.TOE_END, ShoePose.TOE_POP[0], ShoePose.TOE_POP[1], false));
				else fs.queue.add(new SwapPhase(PhaseKind.REMOVE_SHOE, afterShoe, ShoePose.name("standoff", rig), ShoePose.STAND_END, ShoePose.STAND_POP[0], ShoePose.STAND_POP[1], false));
			} else {
				fs.queue.add(new SwapPhase(PhaseKind.REMOVE_SHOE, afterShoe, ShoePose.name("standoff", rig), ShoePose.STAND_END, ShoePose.STAND_POP[0], ShoePose.STAND_POP[1], false));
			}
		}
		// Phase 2: Remove old socks (one foot at a time, held in hand!)
		if (fromSock && !toSock) {
			boolean quickPeel = !rig.gown() && !seatedNow && !toShoe && Rooms.rnd(2) == 0;
			if (quickPeel) {
				fs.queue.add(new SwapPhase(PhaseKind.REMOVE_SOCK, "__bare", ShoePose.name("peeloff", rig), ShoePose.PEEL_END, ShoePose.PEEL_POP[0], ShoePose.PEEL_POP[1], false));
			} else {
				String sName = seatedNow ? "sockoff+" : "sockoff";
				boolean mirrorSock = seatedNow && fromShoe;
				int dur = ShoePose.sockEnd("sockoff") - (seatedNow ? ShoePose.SAT : 0);
				fs.queue.add(new SwapPhase(PhaseKind.REMOVE_SOCK, "__bare", ShoePose.name(sName, false, mirrorSock, rig), dur, ShoePose.SOCK0 + ShoePose.TOE_OFF - (seatedNow ? ShoePose.SAT : 0), ShoePose.SOCK0 + ShoePose.SOCK + ShoePose.TOE_OFF - (seatedNow ? ShoePose.SAT : 0), true, mirrorSock));
				seatedNow = true;
			}
		}
		// Phase 3: Put new socks ON first (one foot at a time, held in hand!)
		if (!fromSock && toSock) {
			String sName = seatedNow ? "sockon+" : "sockon";
			int dur = ShoePose.sockEnd("sockon") - (seatedNow ? ShoePose.SAT : 0);
			fs.queue.add(new SwapPhase(PhaseKind.PUT_SOCK, "__socks", ShoePose.name(sName, rig), dur, ShoePose.SOCK0 + ShoePose.TOE_ON - (seatedNow ? ShoePose.SAT : 0), ShoePose.SOCK0 + ShoePose.SOCK + ShoePose.TOE_ON - (seatedNow ? ShoePose.SAT : 0), true));
			seatedNow = true;
		}
		// Phase 4: Put new shoes ON (one foot at a time, moving visibly from ground -> hand -> foot; mirrored left when old shoes sit on her right!)
		if (toShoe) {
			boolean mirrorNew = fromShoe;
			int dur = seatedNow ? ShoePose.backStayTicks(rig) : ShoePose.backTicks(rig);
			String pName = seatedNow ? ShoePose.name("on+", false, mirrorNew, rig) : ShoePose.name(true, false, mirrorNew, rig);
			fs.queue.add(new SwapPhase(PhaseKind.PUT_SHOE, target, pName, dur, tm.pop[0], tm.pop[1], true, mirrorNew));
		}
		if (fs.queue.isEmpty()) { fs.shown = target; fs.foot[0] = fs.foot[1] = target; fs.finalTo = null; return; }
		startNextPhase(lv, st, fs, who, key);
	}
	private static void tickFieldSwap(ServerLevel lv, Life.S st, String who, String key) {
		TamableAnimal f = st.f;
		if (f.entityTags().contains(Rooms.PET) || who == null || who.isEmpty()) return;
		FieldSwap fs = FIELD_SWAPS.computeIfAbsent(f.getUUID(), u -> new FieldSwap());
		if ((fs.dropped[0] != null || fs.dropped[1] != null || fs.droppedSocks[0] != null || fs.droppedSocks[1] != null) && Life.now >= fs.dropPuffAt) puffProp(lv, fs);
		// (a pair that's set down beside it is the pair that it goes home in: nothing else is picked while they're off, nor for ten minutes after)
		if (fs.shown != null && !fs.swapping && Barefoot.pair(f) instanceof Barefoot.Pair off && !off.never && !off.indoors) {
			if (Life.now % 20 == 0) { Settled t = new Settled(); t.on = fs.shown; t.dim = lv.dimension().identifier().toString(); t.since = Life.now; t.where = where(lv, f, who, key, t); SETTLED.put(f, t); } return;
		}
		String want = wantField(lv, f, who, key);
		if (fs.shown == null) { fs.shown = want; fs.foot[0] = fs.foot[1] = want; return; }
		boolean imm = Rooms.fieldImmersive(who, key);
		int fm = Rooms.fieldMode(who, key);
		if (RoomShoes.disabled() || !RoomShoes.hasRack(who, key) && Barefoot.isMaleFoot(who, key)) {      // (4.4: no rack's asked for out of doors)
			if (fs.swapping) {
				clearHands(fs); puffProp(lv, fs); fs.queue.clear(); fs.cur = null;
				fs.swapping = false;
				f.setInSittingPose(false);
				if (!Trance.active(f) && st.lying == 0 && !Barefoot.posed(f)) f.removeTag("bm.lfz");
			}
			fs.shown = ""; fs.foot[0] = fs.foot[1] = "";
			return;
		}
		if (!imm || fm == Rooms.FM_MANUAL || fm == Rooms.FM_OFF) {
			if (fs.swapping) { clearHands(fs); fs.queue.clear(); fs.cur = null; f.setInSittingPose(false); if (!Trance.active(f) && st.lying == 0) f.removeTag("bm.lfz"); fs.swapping = false; }
			fs.shown = want; fs.foot[0] = fs.foot[1] = want;
			return;
		}
		ServerPlayer owner = st.owner;
		boolean blocked = stillBlocked(f, owner) || st.lying != 0;
		if (fs.swapping && fs.cur != null) {
			SwapPhase ph = fs.cur;
			int t = Life.now - ph.start;
			boolean abort = Life.carrying(f) || f.entityTags().contains("bm.emcar") || f.getTarget() != null || st.lying != 0 || owner != null && owner.distanceTo(f) > 7;
			if (abort) {
				fs.swapping = false;
				fs.cur = null;
				fs.queue.clear();
				clearHands(fs);
				Life.gesture(f, "stop", 0, -1);
				if (!Trance.active(f) && st.lying == 0) f.removeTag("bm.lfz");
				fs.finalTo = null;                                                    // (what's on each foot stays on each foot: it goes on with it when it's let. What's on the floor is gone)
				puffProp(lv, fs);
				return;
			}
			float yaw = Seat.part(f, "body") instanceof Display.ItemDisplay bd ? bd.getYRot() : f.yBodyRot;
			String legR = Seat.part(f, "legr") instanceof Display.ItemDisplay ld ? Seat.plain(ld) : key.substring(0, 2) + "_legr";
			SitPose.Rig rig = SitPose.rig(key, legR);
			ShoePose.Times tm = ShoePose.times(rig);
			switch (ph.kind) {
				case REMOVE_SHOE -> {
					for (int n = 0; n < 2; n++) {
						if (ph.seated) {
							if (t == tm.pop[n] && !ph.did[n]) {
								ph.did[n] = true;
								String old = fs.foot[n] != null ? fs.foot[n] : fs.shown;
								fs.foot[n] = ph.to;
								ItemStack was = comingOff(f, n, old, who, key, n == 0 ? legR : legR.replace("_legr", "_legl")); fs.hand[n] = spawnShoeAt(lv, f, rig, old, who, key, n, ShoePose.shoe(rig, false, n, t), yaw); if (fs.hand[n] != null && fs.hand[n].e != null && !was.isEmpty()) fs.hand[n].e.getSlot(0).set(was);
								Life.at(f, "playsound minecraft:item.armor.equip_leather neutral @a[distance=..12] ~ ~ ~ 0.65 " + (n == 0 ? "1.2" : "1.4"));
							}
							if (t >= tm.pop[n] && t <= tm.set[n] && fs.hand[n] != null) moveShoe(fs.hand[n], f, rig, ShoePose.shoe(rig, false, n, t), yaw);
							if (t == tm.set[n] && fs.hand[n] != null) {
								if (fs.dropped[n] != null) fs.dropped[n].discard();
								fs.dropped[n] = fs.hand[n]; fs.hand[n] = null; fs.dropPuffAt = Life.now + 75;
								Life.at(f, "playsound minecraft:block.wool.hit neutral @a[distance=..10] ~ ~ ~ 0.4 1.3");
							}
						} else {
							boolean isKick = ph.g.contains("/kickoff/");
							boolean isToe = ph.g.contains("/toeoff/");
							int flyDur = isKick ? 11 : isToe ? 8 : 10;
							if (t == ph.pop[n] && !ph.did[n]) {
								ph.did[n] = true;
								String old = fs.foot[n] != null ? fs.foot[n] : fs.shown;
								fs.foot[n] = ph.to;
								if (fs.dropped[n] != null) fs.dropped[n].discard();
								SitPose.Pose sp = SitPose.read(ph.g, key, t, lv.getGameTime() % 100000L);
								Vec3 startPos = sp != null ? f.position().add(Seat.turned(new org.joml.Vector3f(sp.foot[n]), yaw)) : f.position().add(0, 0.12, 0);
								int side = n == 0 ? -1 : 1;
								org.joml.Vector3f landLocal = isKick
									? new org.joml.Vector3f(side * (0.20f + 0.05f * n), 0.01f, 0.44f + 0.08f * n)
									: isToe
										? new org.joml.Vector3f(side * (0.16f + 0.04f * n), 0.01f, 0.26f + 0.05f * n)
										: new org.joml.Vector3f(side * 0.40f, 0.01f, 0.14f);
								ph.flyFrom[n] = startPos;
								ph.flyTo[n] = f.position().add(Seat.turned(landLocal, yaw));
								ph.flyAt[n] = t;
								ph.flyYaw[n] = yaw + (isKick ? (n == 0 ? 18f : -14f) : (n == 0 ? 10f : -12f));
								String leg = n == 0 ? legR : legR.replace("_legr", "_legl");
								ItemStack it = comingOff(f, n, old, who, key, leg);
								if (!it.isEmpty()) {
									Props.Prop pr = Seat.prop(lv, startPos, yaw, it);
									if (pr != null) { pr.landed = true; Seat.turn(pr.e, new org.joml.Quaternionf(), rig.k() * 16f, 0); }
									fs.dropped[n] = pr;
								}
								fs.dropPuffAt = Life.now + 75;
								Life.at(f, "playsound minecraft:item.armor.equip_leather neutral @a[distance=..12] ~ ~ ~ 0.65 " + (n == 0 ? "1.2" : "1.4"));
							}
							if (ph.flyAt[n] >= 0 && fs.dropped[n] != null && fs.dropped[n].e != null) {
								int dt = t - ph.flyAt[n];
								if (dt <= flyDur) {
									float u = Math.min(1f, dt / (float) flyDur);
									Vec3 curPos;
									float pitchDeg;
									if (!isKick && !isToe && u < 0.45f) {
										// standoff: slide off lifted foot into hand, then set/drop down beside her
										SitPose.Pose sp = SitPose.read(ph.g, key, t, lv.getGameTime() % 100000L);
										Vec3 hPos = sp != null ? f.position().add(Seat.turned(new org.joml.Vector3f(sp.hand[n]), yaw)) : ph.flyFrom[n].lerp(ph.flyTo[n], 0.4f);
										curPos = ph.flyFrom[n].lerp(hPos, u / 0.45f);
										pitchDeg = -20f * (1f - u / 0.45f);
									} else {
										float arc = isKick ? 0.22f * 4f * u * (1f - u) : isToe ? 0.03f * 4f * u * (1f - u) : 0.14f * (1f - u);
										curPos = ph.flyFrom[n].lerp(ph.flyTo[n], u).add(0, arc, 0);
										pitchDeg = isKick ? (1f - u) * 145f : isToe ? (1f - u) * 18f : (1f - u) * 28f;
									}
									float curYaw = yaw + (ph.flyYaw[n] - yaw) * u;
									fs.dropped[n].e.snapTo(curPos, curYaw, 0);
									Seat.turn(fs.dropped[n].e, new org.joml.Quaternionf().rotateX((float) Math.toRadians(pitchDeg)), rig.k() * 16f, 1);
									if (dt == flyDur) {
										ph.flyAt[n] = -1;
										Life.at(f, "playsound minecraft:block.wool.hit neutral @a[distance=..10] ~ ~ ~ 0.35 1.35");
									}
								}
							}
						}
					}
				}
				case PUT_SHOE -> {
					float back = tm.end - t * ShoePose.BACK;
					for (int n = 0; n < 2; n++) {
						if (ph.did[n]) continue;
						int foot = ph.mirror ? (1 - n) : n;
						ShoePose.Shoe sh = ShoePose.shoe(rig, false, n, back);
						if (ph.mirror && sh != null) sh = ShoePose.mirror(sh);
						if (sh != null) {
							if (back < tm.pat) moveShoe(fs.hand[n], f, rig, sh, yaw);
						} else {
							ph.did[n] = true;
							if (fs.hand[n] != null) { fs.hand[n].discard(); fs.hand[n] = null; }
							fs.foot[foot] = ph.to;
							Life.at(f, "playsound minecraft:item.armor.equip_leather neutral @a[distance=..14] ~ ~ ~ 0.7 " + (n == 0 ? "1.25" : "1.1"));
						}
					}
				}
				case PUT_SOCK, REMOVE_SOCK -> {
					boolean putting = ph.kind == PhaseKind.PUT_SOCK;
					int offset = ph.g.contains("+") ? ShoePose.SAT : 0;
					int st0 = t + offset;
					int s = Math.floorDiv(st0 - ShoePose.SOCK0, ShoePose.SOCK), u = Math.floorMod(st0 - ShoePose.SOCK0, ShoePose.SOCK);
					if (s >= 0 && s < 2) {
						int foot = ph.mirror ? (1 - s) : s;
						SitPose.Pose sp = SitPose.read(ph.g, key, t, lv.getGameTime() % 100000L);
						Vec3 handPos = sp != null ? f.position().add(Seat.turned(new org.joml.Vector3f(sp.hand[ph.mirror ? 1 : 0]), yaw)) : f.position().add(0, 0.5, 0);
						if (putting) {
							if (u == 0 && fs.hand[s] == null) {
								fs.hand[s] = Seat.prop(lv, handPos, yaw, item(currentSock(who, key, legR), grime(who, key)));
							}
							if (u >= ShoePose.TOE_ON && !ph.did[s]) {
								ph.did[s] = true;
								if (fs.hand[s] != null) { fs.hand[s].discard(); fs.hand[s] = null; }
								fs.foot[foot] = "__socks";
								Life.at(f, "playsound minecraft:item.armor.equip_leather neutral @a[distance=..10] ~ ~ ~ 0.4 1.6");
							}
						} else {
							if (u >= ShoePose.TOE_OFF && !ph.did[s]) {
								ph.did[s] = true;
								fs.foot[foot] = "__bare";
								fs.hand[s] = Seat.prop(lv, handPos, yaw, item(currentSock(who, key, legR), grime(who, key)));
								Life.at(f, "playsound minecraft:block.wool.hit neutral @a[distance=..10] ~ ~ ~ 0.4 1.6");
							}
							if (u >= 25 && fs.hand[s] != null) {
								if (fs.droppedSocks[s] != null) fs.droppedSocks[s].discard();
								fs.droppedSocks[s] = fs.hand[s]; fs.hand[s] = null;
								float sx = ph.mirror ? (s == 0 ? 0.36f : 0.50f) : (s == 0 ? -0.28f : -0.44f);
								fs.droppedSocks[s].e.snapTo(f.position().add(Seat.turned(new org.joml.Vector3f(sx, 0.02f, s == 0 ? 0.22f : 0.30f), yaw)), yaw + (s == 0 ? 25 : -35), 0);
								Seat.turn(fs.droppedSocks[s].e, new org.joml.Quaternionf(), rig.k() * 14f, 0);
								fs.dropPuffAt = Life.now + 75;
							}
						}
						if (fs.hand[s] != null && fs.hand[s].e != null) {
							fs.hand[s].e.snapTo(handPos, yaw, 0);
							Seat.turn(fs.hand[s].e, new org.joml.Quaternionf().rotateX(1.25f), rig.k() * 16f, 1);
						}
					}
				}
			}
			if (t >= ph.dur) {
				fs.shown = ph.to;
				for (int n = 0; n < 2; n++) if (ph.kind == PhaseKind.REMOVE_SHOE || fs.foot[n] == null || fs.foot[n].startsWith("__") || !ph.to.startsWith("__")) fs.foot[n] = ph.to;      // (but for the one that's in its new shoe already)
				startNextPhase(lv, st, fs, who, key);
			}
			return;
		}
		if (!fs.swapping && fs.mixed() && fs.foot[0].equals(fs.foot[1])) fs.shown = fs.foot[0];                            // (called away with both of them off: that's what it's got on)
		boolean mixed = fs.mixed(); if (want.equals(fs.shown) && !mixed) return;
		if (blocked || Life.busy(st)) return;
		// (the owner: "Let the outfit change occur first, locking out the shoe change until it's done playing")
		if (Outfits.pending(f) || Pedicure.on(f)) return;
		if (mixed && want.equals(fs.shown)) { String off = fs.foot[0].startsWith("__") ? fs.foot[0] : fs.foot[1]; if (!off.startsWith("__") || want.startsWith("__") && !want.equals(off)) { fs.foot[0] = fs.foot[1] = want; return; } fs.shown = off; }      // (it's to be the old pair after all: the one that's off goes back on)
		beginFieldSwap(lv, st, fs, who, key, want);
	}
	/** Exact footwear/outfit snapshot captured when a field follower is dismissed so they arrive home unchanged and animate any changes later. */
	private record Arrived(String state, Sock sock, int grime, boolean avaCasual, int atTick) {}
	private static final Map<String, Arrived> ARRIVED = new java.util.HashMap<>();
	/** While an at-home follower is still wearing the shoes they came home in (until they take them off or change). */
	private static final Map<String, String> HOME_SHOE = new java.util.HashMap<>();
	/** Holds Ava's arrived dress/casual choice briefly on arrival home so she spins into her room outfit instead of snapping. */
	private static final Map<TamableAnimal, Boolean> AVA_KEEP = new WeakHashMap<>();
	private static final Map<TamableAnimal, Integer> AVA_WAIT = new WeakHashMap<>();
	static String homeShoe(String who, String key) { return who == null || key == null || RoomShoes.disabled() ? null : HOME_SHOE.get(who + "|" + key); }
	static void clearHomeShoe(String who, String key) { if (who != null && key != null) HOME_SHOE.remove(who + "|" + key); }
	static void clearArrived(String owner, String key) { if (owner != null && key != null) ARRIVED.remove(owner + "|" + key); }
	/** True when this follower currently has a live field-swap or arrived-home shoe state that Barefoot.right() must not reset. */
	static boolean hasActiveState(TamableAnimal f, String who, String key) {
		if (f == null || RoomShoes.disabled()) return false;
		if (home(f) && who != null && key != null && HOME_SHOE.containsKey(who + "|" + key)) return true;
		FieldSwap fs = FIELD_SWAPS.get(f.getUUID());
		return fs != null && fs.shown != null;
	}
	/** Captures the exact visible state of an active field follower right before dismiss (both near-room handover and far-away dismiss). */
	public static void captureDismiss(String owner, String key, TamableAnimal f) {
		if (owner == null || key == null || f == null || f.entityTags().contains(Rooms.PET)) return;
		if (!Barefoot.wearer(key) && !key.equals("keeper")) return;
		String id = owner + "|" + key;
		String state;
		Sock sock = null;
		int grime = 0;
		Barefoot.Pair bp = Barefoot.pair(f);
		if (bp != null && (bp.off[0] || bp.off[1])) {
			Sock on = Barefoot.sock(f);
			if (on != null) { state = "__socks"; sock = on; grime = bp.grime; }
			else { state = "__bare"; }
		} else {
			FieldSwap fs = FIELD_SWAPS.get(f.getUUID());
			String active = fs != null && fs.shown != null ? fs.shown : (OWN_ROOM_PICK.containsKey(f.getUUID()) ? switch (OWN_ROOM_PICK.get(f.getUUID())) { case 0 -> "__bare"; case 1 -> "__socks"; default -> "slipper"; } : null);
			if (active == null && f.level() instanceof ServerLevel lv) active = wantField(lv, f, owner, key);
			state = active == null ? "" : active;
			if (state.equals("__socks")) {
				sock = kept(owner, key);
				if (sock == null) {
					String legM = Seat.part(f, "legr") instanceof Display.ItemDisplay ld ? Seat.plain(ld) : key.substring(0, 2) + "_legr";
					sock = under(key, legM);
				}
				if (sock == null) sock = PLAIN.get(Math.floorMod(key.hashCode() + (int) Ties.today(), PLAIN.size()));
				grime = grime(owner, key);
			}
		}
		boolean avaCas = key.equals("ava") && (WAS.containsKey(f) ? Boolean.TRUE.equals(WAS.get(f)) : casual(owner, f));
		ARRIVED.put(id, new Arrived(state, sock, grime, avaCas, Life.now));
	}
	/** Applies the captured dismiss state onto the newly spawned at-home resident so they arrive unchanged and animate any home changes afterward. */
	static void applyArrived(ServerLevel lv, Rooms.Live l, java.util.Collection<? extends net.minecraft.world.entity.Entity> parts) {
		if (l == null || l.host == null) return;
		String id = l.r.owner + "|" + l.r.key;
		Arrived arr = ARRIVED.remove(id);
		if (arr == null) return;
		if (l.r.key.equals("ava")) {
			AVA_KEEP.put(l.host, arr.avaCasual);
			AVA_WAIT.put(l.host, Life.now + 80 + Rooms.rnd(120));
			WAS.put(l.host, arr.avaCasual);
			for (var e : parts) if (e instanceof Display.ItemDisplay d && !d.isRemoved()) { if (arr.avaCasual) CASUAL.add(d.getId()); else CASUAL.remove(d.getId()); }
		}
		if (!Barefoot.wearer(l.r.key) && !l.r.key.equals("keeper") || RoomShoes.disabled()) return;
		freshForced(parts, l.r.owner, l.r.key, l.host, arr.state, arr.sock, arr.grime, l.r.key.equals("ava") ? arr.avaCasual : null);
		if (arr.state.equals("__bare") || arr.state.equals("__socks")) {
			HOME_SHOE.remove(id);
			Barefoot.adoptArrived(lv, l, parts, arr.state.equals("__socks") ? arr.sock : null, arr.grime);
			if (arr.state.equals("__socks")) of(l).next = Math.max(of(l).next, Life.now + 140 + Rooms.rnd(200));
		} else {
			HOME_SHOE.put(id, arr.state);
			if (!arr.state.equals("snow") && !arr.state.equals("rain") && !arr.state.equals("trek") && RoomShoes.data.open.contains(id) && (arr.state.isEmpty() || !Rack.away(id, arr.state))) {
				RoomShoes.data.worn.put(id, arr.state);
				RoomShoes.dirty = true;
			}
			RoomShoes.delayNextShoes(l, 80 + Rooms.rnd(120));
		}
	}
	/** Keeps a discarding field body (Handover.stays) in the exact state just captured for the handover ticks. */
	static void freshArrived(java.util.Collection<? extends net.minecraft.world.entity.Entity> parts, String who, String key) {
		Arrived arr = who == null || key == null ? null : ARRIVED.get(who + "|" + key);
		if (arr == null) { fresh(parts, who, key); return; }
		freshForced(parts, who, key, null, arr.state, arr.sock, arr.grime, key.equals("ava") ? arr.avaCasual : null);
	}
	/** Keeps an already-adopted at-home body in its current arrived/live state across Handover.settled. */
	static void freshCurrent(java.util.Collection<? extends net.minecraft.world.entity.Entity> parts, String who, String key, TamableAnimal host) {
		if (who == null || key == null || host == null) return;
		Barefoot.Pair bp = Barefoot.pair(host);
		Boolean avaCas = key.equals("ava") ? (AVA_KEEP.containsKey(host) ? AVA_KEEP.get(host) : casual(who, host)) : null;
		if (bp != null && (bp.off[0] || bp.off[1])) {
			Sock on = Barefoot.sock(host);
			freshForced(parts, who, key, host, on != null ? "__socks" : "__bare", on, bp.grime, avaCas);
			return;
		}
		String hs = homeShoe(who, key);
		if (hs != null) { freshForced(parts, who, key, host, hs, null, 0, avaCas); return; }
		fresh(parts, who, key, host);
	}
	private static Rooms.Live ownRoom(ServerLevel lv, TamableAnimal f, String who, String key) {
		if (who == null || f.entityTags().contains(Rooms.PET)) return null;
		String dim = lv.dimension().identifier().toString();
		BlockPos pos = f.blockPosition();
		for (Rooms.Live l : Rooms.LIVE.values()) {
			if (l.r.owner.equals(who) && l.r.key.equals(key) && l.r.dim.equals(dim) && l.scan != null && l.scan.cells.contains(pos)) return l;
		}
		// (5.8, the owner: "I'd let all followers kick off shoes/socks if they recognize they're in a room. Unless it's a follower they're not comfortable with...")
		for (Rooms.Live l : Rooms.LIVE.values()) if (l.r.owner.equals(who) && l.r.dim.equals(dim) && l.scan != null && l.scan.cells.contains(pos) && comfy(who, key, l.r.key)) return l;
		return null;
	}
	/** at ease in this one's room: they get on, and it isn't one of the wicked ones' (nor, for a wicked one, anybody's but another's) */
	private static boolean comfy(String who, String key, String host) {
		if (Temper.EVIL.contains(key) != Temper.EVIL.contains(host)) return false;
		try { return Ties.strain(java.util.UUID.fromString(who), key, host) > -15; } catch (IllegalArgumentException e) { return true; }
	}
	private static int ownRoomChoice(TamableAnimal f, String who, String key) {
		Integer had = OWN_ROOM_PICK.get(f.getUUID()); if (had != null) return had;
		Rooms.Live l = f.level() instanceof ServerLevel lv ? ownRoom(lv, f, who, key) : null; boolean guest = l != null && !l.r.key.equals(key);      // (its slippers are in its own room; and some would sooner keep their socks on, in somebody else's)
		int n = key.equals("allie") ? Rooms.rnd(10) < 8 ? 0 : 1 : guest ? Rooms.rnd(10) < (key.equals("celi") ? 2 : key.equals("emma") ? 4 : 6) ? 0 : 1 : Rooms.rnd(3);
		OWN_ROOM_PICK.put(f.getUUID(), n); return n;
	}
	static void leg(Display.ItemDisplay d, String who, String key, int foot) { leg(d, who, key, foot, null); }
	static void leg(Display.ItemDisplay d, String who, String key, int foot, TamableAnimal f) {
		String m = Seat.plain(d);
		if (f != null && !f.entityTags().contains(Rooms.PET) && !who.isEmpty() && !RoomShoes.disabled() && f.level() instanceof ServerLevel lv) {
			boolean male = Barefoot.isMaleFoot(who, key);
			FieldSwap fs = FIELD_SWAPS.get(f.getUUID());
			String perFoot = fs != null && fs.foot[foot] != null ? fs.foot[foot] : null;
			String active = perFoot != null ? perFoot : (fs != null && fs.shown != null ? fs.shown : wantField(lv, f, who, key));
			if (male && "__bare".equals(active)) active = "__socks";
			if (male && !active.startsWith("__") && isOpenToe(active)) active = "loafer";
			if (!male && active.equals("__bare") && Seat.has("unshod_" + m)) { Barefoot.nude(d, who, key, m); return; }
			if (active.equals("__socks")) {
				Sock s = kept(who, key) instanceof Sock sk ? sk : under(key, m);
				if (s == null) s = PLAIN.get(Math.floorMod(key.hashCode() + (int) Ties.today(), PLAIN.size()));
				if (Seat.has(s.model + "_" + m)) { dress(d, m, s, grime(who, key)); return; }
			}
			if (!active.startsWith("__")) {
				String k = !active.isEmpty() && Seat.has(active + "_" + m) ? active : "";
				String id = who + "|" + key;
				if (!fsIsOwn(lv, f, who, key) && !k.equals(LAST_FIELD.getOrDefault(id, ""))) {
					LAST_FIELD.put(id, k);
					RoomShoes.data.worn.put(id, k);
					RoomShoes.dirty = true;
					if (!Rooms.fieldImmersive(who, key)) Life.at(f, "particle minecraft:poof ~ ~0.14 ~ 0.18 0.06 0.18 0.02 5");
				}
				if (k.isEmpty()) { Seat.wear(d, m); return; }
				int c = male ? 0 : RoomShoes.polish(who, key);
				ItemStack it = Seat.as(d, k + "_" + m); var was = it.getOrDefault(DataComponents.CUSTOM_MODEL_DATA, CustomModelData.EMPTY);
				it.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(
					Barefoot.floats(was.floats(), male ? 0 : RoomShoes.length(who, key), 0, 0, 0, male ? 0 : RoomShoes.finish(who, key), male ? 0 : RoomShoes.jewel(who, key), 0),
					List.of(!male && RoomShoes.gold(who, key), !male && RoomShoes.bell(who, key)),
					was.strings(),
					c == 0 ? List.of() : RoomShoes.toeColors(who, key, c)));
				set(d, it);
				return;
			}
		}
		boolean isHome = f != null && f.entityTags().contains(Rooms.PET);
		String hs = isHome ? homeShoe(who, key) : null;
		String k = hs != null ? (!hs.isEmpty() && Seat.has(hs + "_" + m) ? hs : "") : kind(who, key, m, f);
		if (f != null && !isHome && !who.isEmpty()) {
			String id = who + "|" + key;
			if (!k.equals(LAST_FIELD.getOrDefault(id, ""))) {
				LAST_FIELD.put(id, k);
				RoomShoes.data.worn.put(id, k);
				RoomShoes.dirty = true;
				Life.at(f, "particle minecraft:poof ~ ~0.14 ~ 0.18 0.06 0.18 0.02 5");
			}
		}
		if (k.isEmpty()) { Seat.wear(d, m); return; }
		int c = RoomShoes.polish(who, key);
		ItemStack it = Seat.as(d, k + "_" + m); var was = it.getOrDefault(DataComponents.CUSTOM_MODEL_DATA, CustomModelData.EMPTY);
		it.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(
			Barefoot.floats(was.floats(), RoomShoes.length(who, key), 0, 0, 0, RoomShoes.finish(who, key), RoomShoes.jewel(who, key), 0),
			List.of(RoomShoes.gold(who, key), RoomShoes.bell(who, key)),
			was.strings(),
			c == 0 ? List.of() : RoomShoes.toeColors(who, key, c)));
		set(d, it);
	}
	private static boolean fsIsOwn(ServerLevel lv, TamableAnimal f, String who, String key) { return ownRoom(lv, f, who, key) != null; }
	private static void set(Display.ItemDisplay d, ItemStack it) { Seat.put(d, it); }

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
		"valentine", List.of(new Sock("stripe", 0xFF88B8, 0xD0253A, "heart-striped socks"), new Sock("sock", 0xD0253A, 0xFFF0F4, "rose-red socks"), new Sock("fuzzy", 0xFFAAD0, 0xFFFFFF, "fuzzy valentine socks")),
		"easter", List.of(new Sock("stripe", 0xFFB7DC, 0xFFEE8C, "pink and yellow Easter socks"), new Sock("stripe", 0xBCEBD0, 0xCBB2F2, "Easter-egg socks"), new Sock("fuzzy", 0xFFF1A0, 0xFFFFFF, "fuzzy chick socks")));
	private static final List<Sock> STIRRUP = List.of(
		new Sock("stirrup", 0xFFB8D8, 0xFFF4F8, "pink stirrup lounge socks"),
		new Sock("stirrup", 0xB8DCFA, 0xFFFFFF, "sky stirrup lounge socks"),
		new Sock("stirrup", 0xD2B8F4, 0xFAF0FF, "lavender stirrup lounge socks"),
		new Sock("stirrup", 0xFAF0DE, 0xE6CCA8, "cream stirrup lounge socks"));
	/** what each takes to: words in a pair's name */
	/** 5.8, the owner: "Add preferred sock colors/types to the female followers"; "Allie is prone to wearing fuzzy or holey socks". The pairs that are each one's own, that nobody else has... */
	private static final Map<String, List<Sock>> OWN = Map.of(
		"emma", List.of(new Sock("long", 0xFF8AC0, 0xF6F6F2, "long pink socks"), new Sock("stripe", 0xFFD23C, 0x9A5BE0, "yellow and purple striped socks"), new Sock("long", 0x58B7F5, 0xFFD23C, "long sky blue socks")),
		"celi", List.of(new Sock("sock", 0x2F6FB0, 0xF2F6FA, "blue sports socks"), new Sock("sock", 0xF2F6FA, 0x8A94A8, "white sports socks"), new Sock("stripe", 0x2A3A5A, 0x8CC8F5, "navy striped socks")),
		"ava", List.of(new Sock("sock", 0xF6EBD6, 0xE8C33A, "cream silk socks with gold tops"), new Sock("sock", 0xC8B4E8, 0xFFFFFF, "lavender silk socks"), new Sock("long", 0x2A3A6A, 0xF6EBD6, "long navy stockings")),
		"pearlq", List.of(new Sock("stripe", 0xF6F6F2, 0xC8303A, "red and white sailor socks"), new Sock("stripe", 0xFF7A5A, 0xFFF4E8, "coral striped socks"), new Sock("fuzzy", 0x2AC0C0, 0xFFF4E8, "fuzzy sea-green socks")),
		"ashur", List.of(new Sock("stirrup", 0x3A2A2A, 0xFF8A2A, "charcoal stirrup socks"), new Sock("stirrup", 0xC23A1C, 0xFFC23C, "ember stirrup socks")),
		"keeper", List.of(new Sock("fuzzy", 0xFFF4DC, 0xE0B84A, "fuzzy ivory socks"), new Sock("long", 0xE6A8D8, 0xFFF4DC, "long rose socks")),
		"vivi", List.of(new Sock("long", 0x7A2A5A, 0xFFF0E4, "plum and cream stockings"), new Sock("long", 0xE0A040, 0x4A1C3A, "gold silk stockings"), new Sock("stripe", 0xD8307A, 0xFFD86A, "very expensive striped socks"), new Sock("holey", 0xA8A098, 0x6A625A, "old gray socks, darned nine times")),
		"allie", List.of(new Sock("fuzzy", 0xFF6AB0, 0xFFE23A, "fuzzy pink hero socks"), new Sock("fuzzy", 0x3AC8F0, 0xFFFFFF, "fuzzy sky blue socks"), new Sock("holey", 0xE8262E, 0xFFD21E, "holey red hero socks"), new Sock("holey", 0x8A4AF0, 0xFFE23A, "holey purple socks"), new Sock("holey", 0x3AC84A, 0xFFFFFF, "holey green socks")));
	private static final Map<String, String> LEG_OF = Map.of("emma", "em", "celi", "ce", "ava", "av", "pearlq", "pq", "ashur", "as", "keeper", "kb", "allie", "al", "vivi", "vv", "lightbringer", "lb");
	/** ...and how often it's one of them, in a hundred; which kinds it likes of the rest */
	private static final Map<String, Integer> OWN_ODDS = Map.of("emma", 45, "celi", 60, "ava", 60, "pearlq", 50, "ashur", 80, "keeper", 50, "allie", 65, "vivi", 60);
	private static final Map<String, List<String>> SORT = Map.of("emma", List.of("long", "stripe"), "celi", List.of("sock"), "ava", List.of("sock", "long"), "pearlq", List.of("stripe"), "ashur", List.of("stirrup"), "keeper", List.of("fuzzy"), "allie", List.of("fuzzy", "holey"), "vivi", List.of("long", "stripe"));
	private static final Map<String, List<String>> TASTE = Map.of("vivi", List.of("purple", "yellow", "pink", "cream"), "allie", List.of("pink", "yellow", "red", "sky"), "ashur", List.of("orange", "red"), "keeper", List.of("cream", "white", "yellow"), "emma", List.of("pink", "yellow", "purple", "sky"), "celi", List.of("blue", "white", "gray", "ice"), "ava", List.of("cream", "lavender", "navy", "mint"), "pearlq", List.of("coral", "white", "pink", "cream"));
	private static final List<Sock> MALE_SOCKS = List.of(
		new Sock("msock_black", 0xFFFFFF, 0xFFFFFF, "black socks"),
		new Sock("msock_white", 0xFFFFFF, 0xFFFFFF, "white socks"),
		new Sock("msock_gray", 0xFFFFFF, 0xFFFFFF, "gray socks"));
	static boolean isMaleSock(Sock s) { return s != null && (s.model.equals("msock_black") || s.model.equals("msock_white") || s.model.equals("msock_gray")); }
	static Sock maleSockFor(String who, String key) {
		Sock k = kept(who, key);
		if (isMaleSock(k)) return k;
		return MALE_SOCKS.get(Math.floorMod((who == null ? 0 : who.hashCode()) + (key == null ? 0 : key.hashCode()), MALE_SOCKS.size()));
	}
	/** in its shoes already, from what you can see of them: Emma's go to her knee; male followers always wear black/white/gray socks */
	static Sock under(String key, String leg) {
		if (Barefoot.isMaleFoot("", key)) return MALE_SOCKS.get(Math.floorMod(key.hashCode(), MALE_SOCKS.size()));
		return key.equals("emma") ? Seat.has("long_" + leg) ? new Sock("long", 0xF6F6F2, 0xF6F6F2, "long white socks") : PLAIN.get(0) : key.equals("celi") ? new Sock("sock", 0xF6F6F2, 0x8CC8F5, "white and blue socks") : null;
	}

	private static final List<Sock> HOLEY = List.of(
		new Sock("holey", 0xF6F6F2, 0xD8D4CC, "holey white socks"),
		new Sock("holey", 0xFF9CCB, 0xF6F6F2, "holey pink socks"),
		new Sock("holey", 0x8CC8F5, 0xF6F6F2, "holey sky blue socks"),
		new Sock("holey", 0xC3A5EA, 0xF3E9FF, "holey lavender socks"));
	/** Mismatched left/right sock pair tracking (Emma & Celi love mismatched pairs!) */
	private static final Map<Rooms.Live, Sock> MISMATCH = new WeakHashMap<>();
	/** Single sock kicked off during sleep (room -> next wake tick cooldown) */
	private static final Map<Rooms.Live, Integer> KICKED = new WeakHashMap<>();
	private static final Map<TamableAnimal, Boolean> WAS_SLEEP = new WeakHashMap<>();

	private static float heat(ServerLevel lv, BlockPos b) { return lv.getBiome(b).value().getBaseTemperature(); }
	private static Sock pick(ServerLevel lv, Rooms.Live l, Sock on) {
		if (Barefoot.isMaleFoot(l.r.owner, l.r.key)) {
			List<Sock> ms = new ArrayList<>(MALE_SOCKS);
			ms.remove(on);
			return ms.get(Rooms.rnd(ms.size()));
		}
		String season = Holidays.season(l); float heat = heat(lv, l.host.blockPosition()); List<Sock> from = new ArrayList<>();
		double holeyChance = l.r.key.equals("ava") ? 0.06 : l.r.key.equals("allie") ? 0.5 : l.r.key.equals("emma") || l.r.key.equals("celi") ? 0.22 : 0.14;
		boolean dressed = SEASON.containsKey(season) && Life.chance(0.45);                                                     // (something for the holiday, over what it likes)
		if (!dressed && Rooms.rnd(100) < OWN_ODDS.getOrDefault(l.r.key, 0)) { List<Sock> own = new ArrayList<>(OWN.getOrDefault(l.r.key, List.of())); own.remove(on); own.removeIf(x -> !Seat.has(x.model + "_" + LEG_OF.getOrDefault(l.r.key, "em") + "_legr")); if (!own.isEmpty()) { MISMATCH.remove(l); if ((l.r.key.equals("emma") || l.r.key.equals("allie")) && own.size() > 1 && Life.chance(0.35)) { Sock a = own.remove(Rooms.rnd(own.size())); MISMATCH.put(l, own.get(Rooms.rnd(own.size()))); return a; } return own.get(Rooms.rnd(own.size())); } }
		if (Life.chance(holeyChance)) from.addAll(HOLEY);
		else if (SEASON.containsKey(season) && Life.chance(0.6)) from.addAll(SEASON.get(season));
		else if (Life.chance(heat < 0.3 || lv.isRaining() ? 0.75 : heat > 1.2 ? 0.05 : 0.25)) from.addAll(WARM);
		else from.addAll(PLAIN);
		from.remove(on);
		List<Sock> like = new ArrayList<>(from); like.removeIf(s -> TASTE.getOrDefault(l.r.key, List.of()).stream().noneMatch(s.name::contains));
		if (!like.isEmpty() && Life.chance(0.65)) from = like;
		List<Sock> sort = new ArrayList<>(from); sort.removeIf(x -> SORT.getOrDefault(l.r.key, List.of()).stream().noneMatch(x.model::startsWith)); if (!sort.isEmpty() && Life.chance(0.6)) from = sort;
		Sock chosen = from.get(Rooms.rnd(from.size()));
		// Emma & Celi are likely to wear mismatched socks
		if ((l.r.key.equals("emma") || l.r.key.equals("celi")) && Life.chance(0.45)) {
			List<Sock> alt = new ArrayList<>(PLAIN); alt.addAll(HOLEY); alt.remove(chosen);
			MISMATCH.put(l, alt.get(Rooms.rnd(alt.size())));
		} else MISMATCH.remove(l);
		return chosen;
	}

	// ---- the owner: "Socks can actually get dirty if worn for too long. The follower will change into a new pair or take them off. Track which pair they wear, and have it take a day or two"; "a couple of levels of progression"
	/** kept with the world: which pair, and since when, by the world's time */
	static final class Pair { String model, name; int a, b; long since; }
	private static final int[] GRIME = { 14000, 30000, 54000 };
	/** 0 clean, 1 dusty, 2 dirty, 3 a disgrace */
	static int grime(String who, String key) {
		if (!RoomShoes.hasRack(who, key)) return 0;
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
		SOCKLESS.remove(id);
		if (p != null && p.name.equals(s.name)) return;
		p = new Pair(); p.model = s.model; p.name = s.name; p.a = s.a; p.b = s.b; p.since = RoomShoes.time(); RoomShoes.data.socks.put(id, p); RoomShoes.dirty = true;
	}
	/** (Barefoot, dressing it again) the pair it was in */
	static Sock kept(String who, String key) { Pair p = RoomShoes.data.socks.get(who + "|" + key); return p == null ? null : new Sock(p.model, p.a, p.b, p.name); }
	/** (/bmcompanion town dirty) a day older */
	static boolean older(Rooms.Live l) { Pair p = RoomShoes.data.socks.get(l.r.owner + "|" + l.r.key); if (p == null) return false; p.since -= 20000; RoomShoes.dirty = true; of(l).next = Math.max(of(l).next, Life.now + 200); if (l.host != null) Barefoot.redress(l.host); return true; }
	private static List<Float> dirt(List<Float> was, int g) { Float[] f = new Float[12]; for (int i = 0; i < 12; i++) f[i] = i < 11 && i < was.size() ? was.get(i) : 0f; f[11] = (float) g; return List.of(f); }

	static void dress(Display.ItemDisplay d, String m, Sock s, int grime) {
		if (!Seat.has(s.model + "_" + m)) return;
		ItemStack it = Seat.as(d, s.model + "_" + m); var was = it.getOrDefault(DataComponents.CUSTOM_MODEL_DATA, CustomModelData.EMPTY);
		it.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(dirt(was.floats(), grime), was.flags(), was.strings(), s.model.startsWith("msock_") ? List.of(0xFFFFFF, 0xFFFFFF) : List.of(s.a, s.b))); set(d, it);
	}
	/** one of them, off */
	static ItemStack item(Sock s, int grime) {
		String mod = s.model + "down_legr";
		if (!Seat.has(mod)) mod = "sockdown_legr";
		int ca = s.model.equals("msock_black") ? 0x222228 : s.model.equals("msock_gray") ? 0x848892 : s.model.equals("msock_white") ? 0xF2F2F6 : s.a;
		int cb = s.model.equals("msock_black") ? 0x34343C : s.model.equals("msock_gray") ? 0x9CA0AA : s.model.equals("msock_white") ? 0xFFFFFF : s.b;
		ItemStack it = Props.stack("bm:" + mod);
		it.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(dirt(List.of(), grime), List.of(), List.of(), List.of(ca, cb)));
		return it;
	}

	/** what it means to have on its feet today (want: null, nothing), and when it'll see to it */
	private static final class Day { long day = -1; Sock want; int next, tidy, holdUntil; boolean begun, company, seen, stale, dog, picked, shoes; ItemStack thing; String put; TamableAnimal fed; int stage, began, bent; Props.Prop[] old; net.minecraft.world.entity.Interaction oldBox; String spare, given; Rack.Place to; Sock got; int gotGrime, asked = -1; float yaw; int step; }
	private static final Map<Rooms.Live, Day> DAYS = new WeakHashMap<>();
	private static Day of(Rooms.Live l) { return DAYS.computeIfAbsent(l, x -> new Day()); }
	static boolean holdingHome(Rooms.Live l) { return l != null && DAYS.get(l) instanceof Day d && Life.now < d.holdUntil; }
	static Sock pendingWant(Rooms.Live l) { return l != null && DAYS.get(l) instanceof Day d ? d.want : null; }
	static String pendingShoe(Rooms.Live l) { return l != null && DAYS.get(l) instanceof Day d && d.put != null ? d.put : effectiveKind(l.r.owner, l.r.key); }
	/** (RoomShoes) its shoes have just come off */
	static void loose(Rooms.Live l) {
		Day d = of(l); d.picked = false;
		if (d.begun) return;
		Sock on = l.host == null ? null : Barefoot.sock(l.host);
		if (Life.now < d.holdUntil && java.util.Objects.equals(d.want, on)) { d.next = Math.max(d.next, d.holdUntil); return; }
		if (Life.now < d.asked && !java.util.Objects.equals(d.want, on)) { d.next = 0; return; }
		d.next = Life.now + 100 + Rooms.rnd(260);
	}
	/** (RoomShoes.cold) that floor! */
	static void chilled(Rooms.Live l) {
		Day d = of(l);
		if (RoomShoes.footLocked(l.r.owner, l.r.key) || Life.now < d.holdUntil || RoomShoes.holdingHome(l)) return;
		d.want = WARM.get(Rooms.rnd(WARM.size())); d.next = Life.now + 200;
	}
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
		boolean locked = RoomShoes.footLocked(l.r.owner, l.r.key);
		String lockMode = locked ? RoomShoes.footLockState(l.r.owner, l.r.key) : null;
		boolean holding = Life.now < d.holdUntil || RoomShoes.holdingHome(l);
		if (locked) {
			d.day = Ties.today();
			if ("bare".equals(lockMode)) d.want = null;
			else if ("socks".equals(lockMode)) {
				Sock target = RoomShoes.footLockSock(l.r.owner, l.r.key);
				if (target == null) target = kept(l.r.owner, l.r.key);
				d.want = target != null ? target : on;
			}
		} else if (!holding) {
			today(lv, l, d, on);
		}
		if (Life.now < d.asked && Life.now >= d.next && !java.util.Objects.equals(d.want, on)) return begin(lv, l, st, near, d, on);      // (you've asked: that, before anything)
		int swapAt = l.r.key.equals("celi") ? 3 : 2;
		if (!locked && !holding && on != null && on.equals(d.want) && grime(l.r.owner, l.r.key) >= swapAt && Life.now >= d.next && near.distanceTo(f) < 24) {       // (phew; Celi waits till they're pretty dirty)
			d.want = Life.chance(0.3) ? null : pick(lv, l, on); d.next = Life.now + 60; d.stale = true;
			Life.face(f, st.r, "worried", 80); if (Chatter.quiet(near)) Words.say(near, f, Barefoot.word(l.r.key, "sh.dirty"), Chatter.Kind.REACT, "", "");
		}
		Vec3 left = Barefoot.dropped(f);
		if (left != null && !d.company && Town.expecting(l)) { d.company = true; if (Life.chance(0.6)) d.tidy = 0; }      // (somebody's coming! Up off the floor with those. Or not)
		boolean armed = Arms.armedAtHome(l);
		if (!armed && (Rack.sees(lv, l, st) || Laundry.day(lv, l, st))) return true;
		if (left == null) d.company = d.seen = d.dog = false;
		if (left != null && !d.dog && near.distanceTo(f) < 14) { d.dog = true; if (SockRun.maybe(lv, l, st, near)) return true; }      // (once for each pair)
		if (left != null && Life.now >= d.next && !java.util.Objects.equals(d.want, on) && !java.util.Objects.equals(d.want, Barefoot.fell(f))) d.tidy = 0;      // (those up first, before there are any more)
		if (!armed && left != null && Life.now > d.tidy) {                                                      // (somebody has to pick those up)
			if (near.distanceTo(f) > 28) return false;
			d.step = 0; Rooms.task(l, st, "ft:tidy", null, null, 400); Life.go(st, left, 0.7, 0.65); return true;
		}
		if (locked) {
			if ("shoes".equals(lockMode)) return false;
			return !java.util.Objects.equals(d.want, on) && Life.now >= d.next && begin(lv, l, st, near, d, on);
		}
		if (holding) return false;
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
		if (RoomShoes.footLocked(l.r.owner, l.r.key) || Life.now < d.holdUntil || RoomShoes.holdingHome(l)) { d.day = Ties.today(); return; }
		if (d.day != Ties.today() && Life.now < d.asked) d.day = Ties.today();                    // (you've had a say in it today)
		if (d.day != Ties.today()) {
			boolean first = d.day < 0; d.day = Ties.today(); if (d.next < Life.now) d.next = Life.now + 200 + Rooms.rnd(600);
			float heat = heat(lv, f.blockPosition()); double socks = heat < 0.3 ? 0.85 : heat > 1.2 ? 0.2 : 0.55;
			int g = grime(l.r.owner, l.r.key);
			if (!Barefoot.isMaleFoot(l.r.owner, l.r.key) && Outfits.sea(l.r.key)) socks = Outfits.lounging(f) ? 0.2 : socks * 0.5;      // (5.4, the owner: "ensure they still wear socks a bit at home")
			d.want = on != null && Outfits.sea(l.r.key) && !Life.chance(0.3) ? null : on != null && g < 2 && Life.chance(first ? 0.75 : g == 0 ? 0.6 : 0.35) ? on : !Barefoot.isMaleFoot(l.r.owner, l.r.key) && !Life.chance(socks) ? null : pick(lv, l, on);
			String id = l.r.owner + "|" + l.r.key; if (l.r.key.equals("keeper") && !RoomShoes.data.open.contains(id)) d.want = null;      // (hers come with the leather)
			if (!first && RoomShoes.data.open.contains(id)) { choose(id); Barefoot.reshoe(f); }                                             // (and another pair, on the rack for when it goes out)
		}
	}
	/** (Barefoot: its shoes are off, and it's still sat there) going barefoot? Then those come off next, before it gets up. The owner: "it's possible for Emma to continue sitting to take off her socks after her shoes should she decide to go barefoot" */
	static boolean straight(ServerLevel lv, TamableAnimal f, float yaw) {
		for (Rooms.Live l : Rooms.LIVE.values()) if (l.host == f && l.visiting == null) {
			Sock on = Barefoot.sock(f); Day d = of(l); boolean asked = Life.now < d.asked;           // (3.8b: the pair you gave it goes on there and then)
			boolean locked = RoomShoes.footLocked(l.r.owner, l.r.key);
			if (locked) {
				String lm = RoomShoes.footLockState(l.r.owner, l.r.key);
				if ("shoes".equals(lm)) return false;
				if ("bare".equals(lm)) { d.want = null; asked = true; }
				else if ("socks".equals(lm)) {
					Sock target = RoomShoes.footLockSock(l.r.owner, l.r.key);
					if (target != null) { d.want = target; asked = true; }
				}
			}
			if (on == null && !(asked && d.want != null)) return false;
			if (!locked) today(lv, l, d, on);
			if (d.want != null && !asked || java.util.Objects.equals(d.want, on) || !Barefoot.socks(f, d.want, yaw, true)) return false;
			d.begun = true; d.yaw = yaw; l.task = "ft:socks"; l.taskUntil = Life.now + 300; return true;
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
	/** (Rack.handed / Laundry) that pair, now. Shoes off: it sits down with them where it is. Some others on: off with those first, and then these. Out with you: it changes on the spot */
	static void puton(Life.S st, String who, String kind) {
		TamableAnimal f = st.f; String id = who + "|" + st.r.key;
		RoomShoes.setFootLockChoice(who, st.r.key, "shoes", kind, null);
		// 4.1e: Record player-handed shoe override so Dynamic mode honors the handed pair until biome/weather changes
		if (f.level() instanceof ServerLevel lv) {
			String bio = lv.getBiome(f.blockPosition()).unwrapKey().map(k -> k.identifier().getPath()).orElse("");
			HANDED_OVERRIDE.put(id, new Handed(kind, bio, lv.isRaining() && Moments.exposedToRain(lv, f.blockPosition())));
			BIO_KIND_AT.remove(f);
		}
		if (st.r.key.equals("keeper")) {
			for (Rooms.Live l : Rooms.LIVE.values()) if (l.host == f) { int hold = RoomShoes.holdHome(l); Day d = of(l); d.holdUntil = hold; d.day = Ties.today(); break; }
			quick(st, id, kind); return;
		}
		for (Rooms.Live l : Rooms.LIVE.values()) if (l.host == f && l.visiting == null && RoomLife.party(l) == null && st.lying == 0 && f.level() instanceof ServerLevel) {
			Day d = of(l); d.picked = true;
			int hold = RoomShoes.holdHome(l);
			d.holdUntil = hold; d.day = Ties.today();
			// Only skip if visually wearing that exact pair right now (never skip if barefoot or wearing another homeShoe!)
			String cur = effectiveKind(who, st.r.key);
			if (d.put == null && !Barefoot.off(f) && !Barefoot.posed(f) && kind.equals(cur)) return;
			drop(l, d); d.put = kind; d.given = id + "|" + kind; SPARE.add(d.given); d.stage = 0; d.began = Life.now; d.fed = f;                                 // (another pair, before it's done with the last: those, then)
			if (!Barefoot.posed(f)) take(l, st);
			return;
		}
		quick(st, id, kind);
	}
	static void restoreLockedKeeper(Life.S st, String who, String kind) { quick(st, who + "|" + st.r.key, kind); }
	private static void quick(Life.S st, String id, String kind) {
		TamableAnimal f = st.f;
		RoomShoes.data.worn.put(id, kind); RoomShoes.dirty = true; HOME_SHOE.remove(id); if (Barefoot.off(f) && !st.r.key.equals("keeper")) Barefoot.leave(f, true);
		if (!Life.busy(st) && st.lying == 0) Life.gesture(f, "spin", 24, -1);
		Life.at(f, "playsound minecraft:item.armor.equip_leather neutral @a[distance=..14] ~ ~ ~ 0.8 1.2"); Life.particles(f, "minecraft:cloud", 4);
	}
	private static void take(Rooms.Live l, Life.S st) { if (!l.task.isEmpty()) Rooms.stop(l); Rooms.task(l, st, "ft:hand", null, null, 1200); st.moveTo = null; st.moveToE = null; l.host.getNavigation().stop(); }
	/** its last pair, off, and not on the rack yet (id|kind): nobody's to see it in two places */
	private static final Set<String> SPARE = new HashSet<>();
	static boolean spare(String full) { return SPARE.contains(full); }
	private static void drop(Rooms.Live l, Day d) { if (d.given != null) SPARE.remove(d.given); d.given = null; if (d.old != null) for (Props.Prop p : d.old) if (p != null) p.discard(); if (d.oldBox != null) { d.oldBox.discard(); d.oldBox = null; } if (d.spare != null && d.stage == 5) empty(l); d.old = null; if (d.spare != null) SPARE.remove(d.spare); d.spare = null; d.to = null; }
	static boolean isOldBox(net.minecraft.world.entity.Entity e) { for (Day d : DAYS.values()) if (d.oldBox == e) return true; return false; }
	private static ItemStack takeOldShoe(ServerPlayer p, net.minecraft.world.entity.Entity box) {
		for (var e : DAYS.entrySet()) {
			Rooms.Live l = e.getKey(); Day d = e.getValue();
			if (d.oldBox != box || d.spare == null) continue;
			String owner = l.r.owner, key = l.r.key;
			if (!owner.equals(p.getUUID().toString())) return null;
			String kind = d.spare.substring((owner + "|" + key + "|").length());
			String defLeg = switch (key) {
				case "chef" -> "cf_legr";
				case "demo" -> "dm_legr";
				case "dennis" -> "dw_legr";
				case "neighbor" -> "nb_legr";
				case "tul" -> "tu_legr"; case "emerson" -> "ek_legr"; case "axel" -> "au_legr"; case "aristo" -> "hr_legr";
				case "leo" -> "le_legr";
				case "capshun" -> "cs_shinr";
				default -> key.substring(0, 2) + "_legr";
			};
			String leg = RoomShoes.data.leg.getOrDefault(owner + "|" + key, defLeg).replace("_legl", "_legr");
			ItemStack it = Rack.item(l, kind, leg, Rack.mud(owner + "|" + key, kind));
			RoomShoes.data.out.put(d.spare, RoomShoes.time()); RoomShoes.dirty = true;
			if (d.old != null) for (Props.Prop pr : d.old) if (pr != null) pr.discard();
			d.old = null; d.oldBox.discard(); d.oldBox = null;
			SPARE.remove(d.spare); d.spare = null; d.to = null;
			if (d.stage >= 3) { d.put = null; over(l, d); }
			return it;
		}
		return null;
	}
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
			if (Life.now - d.began > 600 || st.lying != 0 || RoomLife.party(l) != null) { String k = d.put; d.put = null; quick(st, id, k); over(l, d); continue; }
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
					if (!was.equals(d.put) && d.old == null) {
						d.old = Barefoot.aside(f);
						if (d.old != null) {
							d.spare = id + "|" + was; SPARE.add(d.spare);
							if (d.old[0] != null && d.old[0].e != null) d.oldBox = box(lv, d.old[0].e.position());
						}
					}
					RoomShoes.data.worn.put(id, d.put); RoomShoes.dirty = true; HOME_SHOE.remove(id); SPARE.remove(d.given); d.given = null;
					if (!Barefoot.here(f)) { String k = d.put; d.put = null; quick(st, id, k); over(l, d); continue; }
					d.stage = 1; d.bent = Life.now;
					Sock on = Barefoot.sock(f), in = d.put.isEmpty() && Seat.part(f, "legr") instanceof Display.ItemDisplay leg ? under(l.r.key, Seat.plain(leg)) : null;
					d.want = in == null || on == null ? in : on;
					if ((in == null) != (on == null) && Barefoot.socks(f, in, Barefoot.way(f), false)) d.stage = 2;
				}
				case 1, 2 -> {                                                                         // (yours, on)
					if (d.stage == 2) { d.stage = 1; d.bent = Life.now; if (Barefoot.dropped(f) != null) d.tidy = Life.now + 700 + Rooms.rnd(1500); }
					if (!Barefoot.off(f)) { if (d.spare == null || (d.to = Rack.place(lv, l)) == null) { d.put = null; over(l, d); continue; } d.stage = 3; d.bent = Life.now; RoomShoes.keepOn(l); Life.gesture(f, "bow", 24, -1); continue; }
					if (Life.now - d.bent > 100) { String k = d.put; d.put = null; quick(st, id, k); over(l, d); continue; }   // (interrupted e.g. by soup while unwell: never freeze in place!)
					Vec3 at = Barefoot.seatOf(f);
					if (Barefoot.there(f, at)) { st.moveTo = null; Barefoot.wearAgain(f); } else if (st.moveTo == null || st.moveTo.distanceToSqr(at) > 0.01) Life.go(st, at, 0, 0.65);      // (pushed off it: back again)
				}
				case 3 -> {                                                                            // (and the ones it had on: up off the floor)
					if (Life.now - d.bent < 12) continue;
					if (d.old != null) { for (Props.Prop p : d.old) if (p != null) p.discard(); d.old = null; if (d.oldBox != null) { d.oldBox.discard(); d.oldBox = null; } Life.at(f, "playsound minecraft:entity.item.pickup neutral @a[distance=..10] ~ ~ ~ 0.5 1.1"); hands(l, Rack.look(id, d.spare.substring(id.length() + 1)), 460, ""); }
					if (Life.now - d.bent > 24) { d.stage = 5; Life.go(st, Barefoot.stand(lv, d.to.rack(), d.to.slot()), 0, 0.65); }
				}
				case 5 -> {                                                                            // (over there with them, and down)
					Vec3 at = Barefoot.stand(lv, d.to.rack(), d.to.slot());
					if (!Barefoot.there(f, at) && Life.now - d.bent < 260) { if (st.moveTo == null) Life.go(st, at, 0, 0.65); continue; }
					st.moveTo = null; Life.gesture(f, "bow", 24, -1); Life.at(f, "playsound minecraft:block.wood.place neutral @a[distance=..10] ~ ~ ~ 0.4 1.3");
					d.put = null; drop(l, d); Rack.keep(lv, l, true); over(l, d);
				}
				default -> d.stage = 0;
			}
		}
	}
	private static void over(Rooms.Live l, Day d) {
		int hold = RoomShoes.holdHome(l);
		drop(l, d); d.holdUntil = Math.max(d.holdUntil, hold); d.next = Math.max(d.next, d.holdUntil); d.picked = true;
		if (l.task.equals("ft:hand")) Rooms.stop(l);
		if (l.host != null && !l.host.isRemoved() && Life.STATES.get(l.host) instanceof Life.S st && !Trance.active(l.host) && st.lying == 0 && !Barefoot.posed(l.host)) l.host.removeTag("bm.lfz");
	}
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

	/** all there is in a drawer: males strictly black/white/gray; females plain, warm, holiday, plus unlocked stirrup lounge socks! */
	static List<Sock> drawer(String owner, String key) { return Barefoot.isMaleFoot(owner, key) ? new ArrayList<>(MALE_SOCKS) : drawer(); }
	static List<Sock> drawer() { List<Sock> a = new ArrayList<>(PLAIN); a.addAll(WARM); if (!RoomShoes.data.stirrup.isEmpty()) a.addAll(STIRRUP); for (String k : new String[] { "xmas", "halloween", "easter", "thanks" }) a.addAll(SEASON.get(k)); return a; }
	static Sock sock(ItemStack it) { return new Sock(kind(it), c0(it, 0), c0(it, 1), it.getHoverName().getString().replaceFirst("^.*'s (Dusty |Dirty |Filthy )?", "").toLowerCase(java.util.Locale.ROOT)); }
	/** (Laundry) 1 shoes off, 2 on again, 3 socks off. Null: it will; or why it won't */
	static String ask(Rooms.Live l, Life.S st, int what) {
		TamableAnimal f = l.host; String name = l.info().name(); Day d = of(l);
		if (!Barefoot.can(st) && !Barefoot.off(f)) return name + " can't just now.";
		if (Barefoot.posed(f) || d.put != null) return name + " is seeing to that already.";
		int hold = RoomShoes.holdHome(l);
		if (l.r.key.equals("keeper") && what < 3) {                                                     // (none of her own: a pair off the rack, or none)
			String id = l.r.owner + "|" + l.r.key, k = kind(l.r.owner, l.r.key); if (what == 1 && k.isEmpty()) return name + " hasn't any on.";
			if (what == 2 && !k.isEmpty()) return "They're on.";
			if (what == 1) k = ""; else { List<String> can = new ArrayList<>(List.of(KINDS)); can.removeIf(x -> Rack.away(id, x)); if (!RoomShoes.data.open.contains(id) || can.isEmpty()) return name + " hasn't a pair to put on. Leather on her rack would see to that."; k = can.get(Rooms.rnd(can.size())); }
			d.holdUntil = hold; d.day = Ties.today();
			Sock on = Barefoot.sock(f);
			RoomShoes.setFootLockChoice(l.r.owner, l.r.key, what == 1 ? (on != null ? "socks" : "bare") : "shoes", k, on);
			quick(st, id, k); return null;
		}
		if (what == 2 && Barefoot.barefooter(l.r.key)) {
			if (!Barefoot.off(f)) return "They're on.";
			String id = l.r.owner + "|" + l.r.key; List<String> can = new ArrayList<>(List.of(KINDS)); can.removeIf(x -> x.isEmpty() || Rack.away(id, x));
			if (!RoomShoes.data.open.contains(id) || can.isEmpty()) return name + " hasn't got a pair to put on. Leather on her rack would see to that.";
			puton(st, l.r.owner, can.get(Rooms.rnd(can.size()))); return null;
		}
		if (what == 2) {
			if (!Barefoot.off(f)) return "They're on.";
			Rooms.stop(l);
			d.holdUntil = hold; d.day = Ties.today();
			RoomShoes.setFootLockChoice(l.r.owner, l.r.key, "shoes", effectiveKind(l.r.owner, l.r.key), null);
			Barefoot.till(f, Life.now); l.nextAct = 0; return null;
		}
		if (what == 1 && Barefoot.off(f)) return "They're off.";
		if (what == 3 && Barefoot.isMaleFoot(l.r.owner, l.r.key)) return name + " keeps his socks on.";
		if (what == 3 && Barefoot.off(f) && Barefoot.sock(f) == null) return name + " is barefoot.";
		if (!l.task.isEmpty()) Rooms.stop(l);
		if (what == 3) {
			d.want = null; d.next = 0; d.picked = true; d.asked = hold; d.holdUntil = hold; d.day = Ties.today();
			RoomShoes.setFootLockChoice(l.r.owner, l.r.key, "bare", "", null);
		}
		if (!Barefoot.off(f)) {
			if (!RoomShoes.offNow(l, st)) return "There's nowhere for " + name + " to sit down to it.";
			RoomShoes.holdHomeUntil(l, hold);
			if (what == 1) {
				Sock u = f.level() instanceof ServerLevel && Seat.part(f, "legr") instanceof Display.ItemDisplay g && !isSockless(l.r.owner, l.r.key) ? under(l.r.key, Seat.plain(g)) : null;
				d.want = u; d.next = hold; d.asked = hold; d.holdUntil = hold; d.day = Ties.today();
				RoomShoes.setFootLockChoice(l.r.owner, l.r.key, u != null ? "socks" : "bare", "", u);
			}
		} else {
			Barefoot.till(f, hold);
			RoomShoes.holdHomeUntil(l, hold);
			l.nextAct = 0;
		}
		return null;
	}
	/** (handed) those, on, right where it is: once its shoes are off, if they aren't. The owner: "followers dont seem to swap socks when i hand them over": it went off to find a seat first, and never did at night. Null: it will; or why it won't */
	private static String wear(Life.S st, Sock s) {
		TamableAnimal f = st.f; String name = st.r.name;
		if (st.lying != 0) return name + " is asleep.";
		if (Barefoot.isMaleFoot(Footwear.who(st), st.r.key) && !isMaleSock(s)) return name + " only wears black, white, or gray socks.";
		for (Rooms.Live l : Rooms.LIVE.values()) if (l.host == f) {
			Day d = of(l);
			if (l.visiting != null) return name + " is out visiting. Try again at home.";
			if (RoomLife.party(l) != null || Barefoot.posed(f) || d.put != null) return name + " is busy just now.";
			if (Barefoot.off(f) && s.equals(Barefoot.sock(f))) return name + " has those on already.";
			if (!l.task.isEmpty()) Rooms.stop(l);
			if (l.r.key.equals("keeper")) { if (!Barefoot.off(f)) return name + " has her feet up out of sight. That's for when she's in her casual wear (on this room's page)."; RoomShoes.data.worn.put(l.r.owner + "|" + l.r.key, ""); RoomShoes.dirty = true; }
			int hold = RoomShoes.holdHome(l);
			d.want = s; d.next = 0; d.picked = true; d.asked = hold; d.holdUntil = hold; d.day = Ties.today();
			RoomShoes.setFootLockChoice(l.r.owner, l.r.key, "socks", "", s);
			if (!Barefoot.off(f)) {
				if (RoomShoes.offNow(l, st)) { RoomShoes.holdHomeUntil(l, hold); return null; }
				d.asked = -1; return "There's nowhere for " + name + " to sit down to it.";
			}
			Barefoot.till(f, hold);
			RoomShoes.holdHomeUntil(l, hold);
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
				d.begun = false; d.next = Math.max(d.holdUntil, Life.now + 200);
				if (d.holdUntil > Life.now) Barefoot.till(f, Math.max(d.holdUntil, Life.now + 12000));
				Sock on = Barefoot.sock(f); if (Barefoot.dropped(f) != null) d.tidy = Life.now + (Life.chance(0.35) ? 30 : 700 + Rooms.rnd(1500));      // (straight off, or in a while)
				if (close && Life.chance(0.6)) Words.say(near, f, on == null ? Barefoot.word(l.r.key, "sh.bye") : Rooms.with(java.util.Objects.requireNonNullElse(Barefoot.word(l.r.key, "sh.sock"), ""), "{socks}", on.name), Chatter.Kind.REACT, "happy", "");
				Rooms.stop(l); return;
			}
			if (!st.arrived && Life.now < l.taskUntil) return;
			if (st.arrived && Barefoot.socks(f, d.want, d.yaw, false)) { d.begun = true; return; }
			d.next = Life.now + (Life.now < d.asked ? 40 : 900); Rooms.stop(l); return;
		}
		if (d.step == 3) {
			if (Life.now > l.taskUntil) { empty(l); d.step = 0; d.got = null; d.thing = null; if (!Life.minds(st.act) && st.lying == 0 && !Trance.active(f) && !Barefoot.posed(f)) f.removeTag("bm.lfz"); Rooms.stop(l); }
			return;
		}
		if (d.step >= 5 && d.step <= 7) { scrub(lv, l, st, d, near, close); return; }
		if (d.step == 8 || d.step == 9) {                                                          // (the basket: in with them, or out)
			if (l.at == null || d.got == null || !lv.getBlockState(l.at).is(net.minecraft.world.level.block.Blocks.COMPOSTER)) {
				empty(l); d.step = 0; d.got = null; d.thing = null;
				if (!Life.minds(st.act) && st.lying == 0 && !Trance.active(f) && !Barefoot.posed(f)) f.removeTag("bm.lfz");
				Rooms.stop(l); return;
			}
			if (l.at.distToCenterSqr(f.position()) > 2.5 * 2.5 && Life.now < l.taskUntil) { if (st.moveTo == null) Life.go(st, RoomLife.beside(l, l.at), 0.4, 0.65); return; }
			st.moveTo = null; f.getLookControl().setLookAt(Vec3.atCenterOf(l.at));
			if (d.step == 8) { empty(l); Laundry.drop(lv, l, l.at, d.got, d.gotGrime); d.got = null; d.step = 0; Rooms.stop(l); return; }
			Life.gesture(f, "bow", 24, -1); Life.at(f, "playsound minecraft:block.wool.break neutral @a[distance=..10] ~ ~ ~ 0.5 1.2"); ItemStack it = item(d.got, d.gotGrime); d.got = null;
			if (!washing(lv, l, st, it, false)) { d.step = 0; Rooms.stop(l); } else hands(l, it, 460, "");
			return;
		}
		// ---- put away: over to them, down for them, and into the composter/basket (if there is one), wash cauldron, or chest
		if (d.step == 0) {
			Vec3 left = Barefoot.dropped(f);
			if (left == null) { empty(l); if (!Life.minds(st.act) && st.lying == 0 && !Trance.active(f) && !Barefoot.posed(f)) f.removeTag("bm.lfz"); Rooms.stop(l); return; }
			if (f.position().distanceTo(left) > 1.5 && Life.now < l.taskUntil - 200) { if (st.moveTo == null) Life.go(st, left, 0.7, 0.65); return; }
			st.moveTo = null; Life.gesture(f, "bow", 24, -1); Life.at(f, "playsound minecraft:block.wool.break neutral @a[distance=..10] ~ ~ ~ 0.4 1.4");
			Sock was = Barefoot.fell(f); int g = Barefoot.fellGrime(f); Duo.later(10, () -> Barefoot.stow(f));
			if (was != null) sniff(l, st, was, g, near);
			BlockPos basket = Laundry.basket(lv, l);
			BlockPos chest = l.scan.boxes.isEmpty() ? null : l.scan.boxes.stream().min(java.util.Comparator.comparingDouble(b -> b.distToCenterSqr(f.position()))).get();
			l.at = basket != null ? basket : chest;
			if (was == null || (l.at == null && (g <= 0 || Town.sink(lv, l) == null))) { empty(l); d.step = 0; if (!Life.minds(st.act) && st.lying == 0 && !Trance.active(f) && !Barefoot.posed(f)) f.removeTag("bm.lfz"); Rooms.stop(l); return; }
			d.step = 3; d.got = was; d.gotGrime = g; l.taskUntil = Life.now + 260;
			Duo.later(78, () -> {
				if (l.host != f || !l.task.equals("ft:tidy") || swapping(f)) return;
				Day q = of(l);
				if (q.step != 3 || q.got == null) return;
				if (!Life.minds(st.act) && st.lying == 0 && !Trance.active(f) && !Barefoot.posed(f)) f.removeTag("bm.lfz");
				Life.gesture(f, "stop", 0, -1);
				if (Laundry.toss(lv, l, st)) { q.step = 8; l.taskUntil = Life.now + 300; return; }
				if (g > 0 && washing(lv, l, st, item(q.got, g), false)) return;
				BlockPos dst = chest != null ? chest : l.at;
				if (dst != null) { l.at = dst; q.step = 1; l.taskUntil = Life.now + 260; Life.go(st, RoomLife.beside(l, dst), 0.4, 0.65); return; }
				empty(l); q.step = 0; q.got = null; Rooms.stop(l);
			});
		} else if (d.step == 1 && (l.at == null || l.at.distToCenterSqr(f.position()) < 2.6 * 2.6 && st.arrived || Life.now > l.taskUntil)) {
			d.step = 2; empty(l); if (l.at != null && Life.now <= l.taskUntil) { f.getLookControl().setLookAt(Vec3.atCenterOf(l.at)); RoomLife.lid(lv, l.at, true); Life.gesture(f, "bow", 24, -1); }
			l.taskUntil = Life.now + 30;
		} else if (d.step == 2 && Life.now > l.taskUntil) { d.step = 0; d.got = null; Rooms.stop(l); }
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
		if (it == null) it = takeOldShoe(p, e);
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
		// (and away with them: composter basket, wash cauldron, or chest at home, if it's got nothing else on)
		for (Rooms.Live l : Rooms.LIVE.values()) if (l.host == f && l.scan != null && l.task.isEmpty() && l.visiting == null && Life.free(st) && f.level() instanceof ServerLevel w) {
			Sock sk = new Sock(kind(held0), c0(held0, 0), c0(held0, 1), held0.getHoverName().getString().replaceFirst("^.*'s (Dusty |Dirty |Filthy )?", "").toLowerCase(java.util.Locale.ROOT));
			BlockPos basket = Laundry.basket(w, l);
			BlockPos chest = l.scan.boxes.isEmpty() ? null : l.scan.boxes.stream().min(java.util.Comparator.comparingDouble(q -> q.distToCenterSqr(f.position()))).get();
			BlockPos b = basket != null ? basket : chest;
			if (b == null && (grime <= 0 || Town.sink(w, l) == null)) continue;
			Vec3 to = b != null ? RoomLife.beside(l, b) : f.position();
			Rooms.task(l, st, "ft:tidy", b, null, 300); Day q = of(l); q.step = 3; q.got = sk; q.gotGrime = grime;
			sniff(l, st, sk, grime, p);
			Duo.later(78, () -> {
				if (l.host != f || !l.task.equals("ft:tidy") || swapping(f) || q.step != 3) return;
				if (!Life.minds(st.act) && st.lying == 0 && !Trance.active(f) && !Barefoot.posed(f)) f.removeTag("bm.lfz");
				Life.gesture(f, "stop", 0, -1);
				if (grime > 0 && Laundry.toss(w, l, st)) { q.step = 8; l.taskUntil = Life.now + 300; return; }
				if (grime > 0 && washing(w, l, st, item(sk, grime), false)) return;
				if (chest != null) { l.at = chest; q.step = 1; l.taskUntil = Life.now + 260; Life.go(st, RoomLife.beside(l, chest), 0.4, 0.65); return; }
				if (b != null) { l.at = b; q.step = 1; l.taskUntil = Life.now + 260; Life.go(st, to, 0.4, 0.65); return; }
				empty(l); q.step = 0; q.got = null; Rooms.stop(l);
			});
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
				if (Care.holds(st, "dish", "minecraft:paper", yaw, 100)) Care.thing(st, d.thing, d.shoes ? 0.72f : 0.88f); else { Life.hold(st, yaw, 100); Life.gesture(f, "scribble", 90, -1); }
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
	/** in its hands, wherever it goes with it (4.1g: glued directly to hand/forearm bone via bmwear so washed socks & carried shoes never float by the skirt!) */
	private static void hands(Rooms.Live l, ItemStack it, int ticks, String motion) {
		String mp = it.get(DataComponents.ITEM_MODEL) instanceof net.minecraft.resources.Identifier id ? id.getPath() : "";
		boolean sock = mp.contains("down_leg");
		if (motion.isEmpty() && l.host != null && l.host.level() instanceof ServerLevel lv && Life.STATES.get(l.host) instanceof Life.S st) {
			empty(l);
			SitPose.Rig rig = SitPose.of(l.r.key, false);
			float k = rig != null ? rig.k() : 0.056f;
			float sc = sock ? k * 15.5f : k * 13.5f;
			Props.Prop glued = Barefoot.glueHand(st, lv, false, it, sc, sock ? 72f : -12f, Math.max(40, ticks));
			if (glued != null) { l.prop = glued; return; }
		}
		String useMotion = sock && motion.isEmpty() ? "dangle" : motion;
		RoomLife.hold(l, "minecraft:paper", ticks, useMotion, false);
		if (l.prop != null && l.prop.e != null) {
			l.prop.item = it;
			l.prop.e.getSlot(0).set(it.copy());
			if (sock) {
				org.joml.Quaternionf q = new org.joml.Quaternionf().rotateX((float) Math.toRadians(90)).rotateZ((float) Math.toRadians(12));
				Seat.turn(l.prop.e, q, 0.90f, 0);
				l.prop.off = l.prop.off.add(0.14, -0.18, 0.14);
			} else {
				Seat.turn(l.prop.e, new org.joml.Quaternionf().rotateX((float) Math.toRadians(-12)), 0.72f, 0);
				l.prop.off = l.prop.off.add(0.0, -0.04, 0.08);
			}
		}
	}
	private static void empty(Rooms.Live l) { if (l.prop != null && !l.prop.done) l.prop.discard(); l.prop = null; }
	/** (Laundry) player manually put socks in the basket: abort any in-progress sock tidy so the follower never gets stuck idle. */
	static void cancelTidy(Rooms.Live l) {
		if (l == null || !l.task.equals("ft:tidy")) return;
		Day d = DAYS.get(l);
		if (d != null && (d.step <= 3 || d.step == 8)) {
			d.step = 0; d.got = null; d.thing = null;
			empty(l);
			if (l.host != null && Life.STATES.get(l.host) instanceof Life.S st && !Life.minds(st.act) && st.lying == 0 && !Trance.active(l.host) && !Barefoot.posed(l.host)) l.host.removeTag("bm.lfz");
			Rooms.stop(l);
		}
	}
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
			Life.gesture(f, grime > 1 ? "shake" : "nod", 18, -1); Life.face(f, st.r, grime > 1 ? "surprised" : "happy", 80);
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
			all.sort(java.util.Comparator.comparing(l -> !b.equals(RoomShoes.claimedRack(l))));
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
		if (RoomShoes.disabled()) { Rack.stopping(); return; }
		Set<String> gone = new HashSet<>(RoomShoes.data.up); gone.removeIf(id -> Rooms.lives(id.substring(0, id.indexOf('|')), id.substring(id.indexOf('|') + 1)));
		Set<String> activeIds = new HashSet<>();
		List<Rooms.Live> sorted = new ArrayList<>(Rooms.LIVE.values());
		sorted.sort(java.util.Comparator.comparing(l -> l.r.owner + "|" + l.r.key));
		for (Rooms.Live l : sorted) if (Barefoot.goes(l.r.key)) activeIds.add(l.r.owner + "|" + l.r.key);
		RoomShoes.releaseMissingRacks(activeIds);
		for (Rooms.Live l : sorted) {
			if (l.scan == null || !Barefoot.goes(l.r.key) || Life.server == null) continue;
			ServerLevel lv = null; for (ServerLevel x : Life.server.getAllLevels()) if (x.dimension().identifier().toString().equals(l.r.dim)) lv = x;
			if (lv == null || !lv.isLoaded(new BlockPos(l.r.x, l.r.y, l.r.z))) continue;
			boolean all = true;
			for (BlockPos c : l.scan.cells) if (!lv.isLoaded(c)) all = false;
			boolean up = !RoomShoes.shelves(lv, l).isEmpty();
			String id = l.r.owner + "|" + l.r.key;
			if (l.r.key.equals("lightbringer")) RoomShoes.syncLightbringer(lv, l);
			// Male followers have all closed-toe shoe variants baked in and visible on racks by default (no leather unlock needed).
			if (up && Barefoot.isMaleFoot(l.r.owner, l.r.key) && RoomShoes.data.open.add(id)) RoomShoes.dirty = true;
			Rack.keep(lv, l, up && Rooms.here(l));
			if (up) { if (RoomShoes.data.up.add(id)) RoomShoes.dirty = true; } else if (all) gone.add(id);
		}
		if (RoomShoes.data.up.removeAll(gone)) {
			RoomShoes.dirty = true;
			for (String id : gone) lockoutRackless(id);
		}
		Rack.tick(); Laundry.tick();
	}
	/** Worldwide lockout when /bmcompanion lounge off runs: cancels all active swaps/barefoot states and reverts everyone to default shoes & socks without erasing saved progression. */
	static void lockoutAll() {
		HOME_SHOE.clear();
		ARRIVED.clear();
		SOCKLESS.clear();
		OWN_ROOM_PICK.clear();
		// Reset all existing sock grime to clean!
		long nowT = RoomShoes.time();
		for (Pair sp : RoomShoes.data.socks.values()) if (sp != null) sp.since = nowT;
		RoomShoes.dirty = true;
		for (FieldSwap fs : FIELD_SWAPS.values()) {
			clearHands(fs); fs.queue.clear(); fs.cur = null;
			fs.swapping = false;
			fs.shown = ""; fs.foot[0] = fs.foot[1] = "";
		}
		for (Life.S st : Life.STATES.values()) {
			if (st.f.isRemoved() || !Barefoot.goes(st.r.key)) continue;
			if (Barefoot.off(st.f)) Barefoot.leave(st.f, true);
			if (!Trance.active(st.f) && st.lying == 0) st.f.removeTag("bm.lfz");
		}
	}
	/** Immediately reverts a follower to default shoes & socks when their last shoe rack is removed. */
	private static void lockoutRackless(String id) {
		int bar = id.indexOf('|');
		if (bar <= 0) return;
		String owner = id.substring(0, bar), key = id.substring(bar + 1);
		HOME_SHOE.remove(id);
		ARRIVED.remove(id);
		SOCKLESS.remove(id);
		Pair sp = RoomShoes.data.socks.get(id);
		if (sp != null) { sp.since = RoomShoes.time(); RoomShoes.dirty = true; }
		for (Life.S st : Life.STATES.values()) {
			if (!st.r.key.equals(key) || !owner.equals(who(st)) || st.f.isRemoved()) continue;
			if (Barefoot.off(st.f)) Barefoot.leave(st.f, true);
			FieldSwap fs = FIELD_SWAPS.get(st.f.getUUID());
			if (fs != null) {
				clearHands(fs); fs.queue.clear(); fs.cur = null;
				fs.swapping = false;
				fs.shown = ""; fs.foot[0] = fs.foot[1] = "";
			}
			if (!Trance.active(st.f) && st.lying == 0) st.f.removeTag("bm.lfz");
		}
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
	private static final Map<TamableAnimal, Boolean> AVA_BEACH_CACHE = new WeakHashMap<>();
	private static final Map<TamableAnimal, Integer> AVA_BEACH_AT = new WeakHashMap<>();
	/** 4.1f: Beach biomes count as casual for Ava in Dynamic clothing mode (FM_SMART), cached 10 ticks. */
	private static boolean avaBeachCasual(String who, TamableAnimal f) {
		if (who == null || f == null || home(f) || !(f.level() instanceof ServerLevel lv)) return false;
		if (Rooms.fieldMode(who, "ava") != Rooms.FM_SMART || Rooms.wear(who, "ava").equals("off")) return false;
		Integer at = AVA_BEACH_AT.get(f);
		if (at != null && Life.now - at < 10 && Life.now >= at) return Boolean.TRUE.equals(AVA_BEACH_CACHE.get(f));
		AVA_BEACH_AT.put(f, Life.now);
		boolean yes = false;
		String dim = lv.dimension().identifier().getPath();
		if (!dim.equals("the_nether") && !dim.equals("the_end") && !Rooms.dread(lv.getServer(), lv)) {
			var bioHolder = lv.getBiome(f.blockPosition());
			String bio = bioHolder.unwrapKey().map(k -> k.identifier().getPath()).orElse("");
			yes = bio.contains("beach") && bioHolder.value().getBaseTemperature() >= 0.15f;
		}
		AVA_BEACH_CACHE.put(f, yes);
		return yes;
	}
	static boolean casual(String who, TamableAnimal f) {
		if (RoomShoes.disabled() || who == null || Outfits.on(f)) return false;
		if (avaBeachCasual(who, f)) return true;
		if (!Rooms.wear(who, "ava").isEmpty()) { boolean on = Rooms.wear(who, "ava").equals("on"); return on && (home(f) || !RoomShoes.data.inside.contains(who)); }
		return RoomShoes.data.up.contains(who + "|ava") && (home(f) || !RoomShoes.data.inside.contains(who));
	}
	/** (her frame's page) */
	static boolean out(String who) { return !RoomShoes.data.inside.contains(who); }
	static void out(String who, boolean on) { if (on) RoomShoes.data.inside.remove(who); else RoomShoes.data.inside.add(who); RoomShoes.dirty = true; }
	private static void ava(Life.S st, String who) {
		boolean on = casual(who, st.f); var b = Bodies.of(st.f);
		if (b == null) return;
		Boolean keep = AVA_KEEP.get(st.f);
		if (keep != null) {
			if (Life.now < AVA_WAIT.getOrDefault(st.f, 0)) on = keep;
			else { AVA_KEEP.remove(st.f); AVA_WAIT.remove(st.f); }
		}
		Boolean prev = WAS.get(st.f);
		if (prev != null && prev != on && !home(st.f) && Rooms.fieldImmersive(who, "ava") && stillBlocked(st.f, st.owner)) on = prev;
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
			Life.particles(st.f, "minecraft:cloud", 10); Life.at(st.f, "playsound minecraft:item.armor.equip_leather neutral @a[distance=..14] ~ ~ ~ 0.8 1.1"); if (!Life.busy(st) && st.lying == 0) { Life.gesture(st.f, "spin", 32, -1); Life.face(st.f, st.r, "happy", 60); }
			for (ServerPlayer p : ((ServerLevel) st.f.level()).players()) if (on && p.distanceTo(st.f) < 14 && p.getUUID().toString().equals(who)) RoomDays.owe(p, st.f, "ava", null, "", Barefoot.word("ava", "sh.casual"));
		}
	}

	/** (Handover) both bodies, while the one's changed for the other. The owner: "shoes quickly flash to their regular shoes before flashing back if they're summoned in their room or dismissed in their room": till a new body's known (Bodies), nobody
	 *  saw to its feet, and the pack puts it in its own */
	private record Fresh(List<Display.ItemDisplay> legs, List<Display.ItemDisplay> all, String who, String key, int until, TamableAnimal host, String forceState, Sock forceSock, int forceGrime, Boolean forceAva) {}
	private static final List<Fresh> FRESH = new ArrayList<>();
	static void fresh(java.util.Collection<? extends net.minecraft.world.entity.Entity> parts, String who, String key) { fresh(parts, who, key, null); }
	static void fresh(java.util.Collection<? extends net.minecraft.world.entity.Entity> parts, String who, String key, TamableAnimal host) {
		freshForced(parts, who, key, host, null, null, 0, null);
	}
	private static void freshForced(java.util.Collection<? extends net.minecraft.world.entity.Entity> parts, String who, String key, TamableAnimal host, String forceState, Sock forceSock, int forceGrime, Boolean forceAva) {
		Roster.F r = Roster.get(key); List<Display.ItemDisplay> legs = new ArrayList<>(), all = new ArrayList<>();
		if (r == null || who == null || !Barefoot.wearer(key) && !key.equals("keeper") || RoomShoes.disabled()) return;
		for (var e : parts) if (e instanceof Display.ItemDisplay d) { all.add(d); String q = Roster.role(r, d); if (Barefoot.legRole(key, 0).equals(q) || Barefoot.legRole(key, 1).equals(q)) legs.add(d); }
		Fresh x = new Fresh(legs, all, who, key, Life.now + 30, host, forceState, forceSock, forceGrime, forceAva); FRESH.add(x); dress(x);
	}
	private static void dress(Fresh x) {
		if (x.key.equals("ava")) {
			boolean wantAva = x.forceAva != null ? x.forceAva : (x.host != null ? casual(x.who, x.host) : (Rooms.wear(x.who, "ava").equals("on") || RoomShoes.data.up.contains(x.who + "|ava")));
			for (Display.ItemDisplay d : x.all) {
				if (d.isRemoved()) continue;
				if (x.forceAva != null || x.host != null) { if (wantAva) CASUAL.add(d.getId()); else CASUAL.remove(d.getId()); }
				var id = ((ItemDisplayAccess) d).bm$item().get(DataComponents.ITEM_MODEL); if (id == null || !id.getNamespace().equals("bm")) continue;
				String p = id.getPath(), to = wantAva ? map(d, unmap(p)) : unmap(p); if (!to.equals(p)) ((ItemDisplayAccess) d).bm$set(Seat.as(d, to));
			}
		}
		String hs = x.forceState != null ? x.forceState : (x.host != null && x.host.entityTags().contains(Rooms.PET) ? homeShoe(x.who, x.key) : null);
		String wantKind = hs != null ? hs : (x.host != null && !x.host.entityTags().contains(Rooms.PET) && x.host.level() instanceof ServerLevel lv)
			? wantField(lv, x.host, x.who, x.key)
			: kind(x.who, x.key);
		if (wantKind.equals("__bare") && !Barefoot.isMaleFoot(x.who, x.key)) {
			for (Display.ItemDisplay d : x.legs) if (!d.isRemoved()) { String m = Seat.plain(d); if (Seat.has("unshod_" + m)) Barefoot.nude(d, x.who, x.key, m); }
			return;
		}
		if (wantKind.equals("__socks")) {
			for (Display.ItemDisplay d : x.legs) if (!d.isRemoved()) {
				String m = Seat.plain(d);
				Sock s = x.forceSock != null ? x.forceSock : (kept(x.who, x.key) instanceof Sock sk ? sk : under(x.key, m));
				if (s == null) s = PLAIN.get(Math.floorMod(x.key.hashCode() + (int) Ties.today(), PLAIN.size()));
				if (Seat.has(s.model + "_" + m)) dress(d, m, s, x.forceSock != null ? x.forceGrime : grime(x.who, x.key));
			}
			return;
		}
		if (wantKind.isEmpty()) {
			if (x.forceState != null) for (Display.ItemDisplay d : x.legs) if (!d.isRemoved()) Seat.wear(d, Seat.plain(d));
			return;
		}
		for (Display.ItemDisplay d : x.legs) if (!d.isRemoved()) {
			String m = Seat.plain(d);
			if (!Seat.has(wantKind + "_" + m)) continue;
			int c = RoomShoes.polish(x.who, x.key);
			ItemStack it = Seat.as(d, wantKind + "_" + m); var was = it.getOrDefault(DataComponents.CUSTOM_MODEL_DATA, CustomModelData.EMPTY);
			it.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(
				Barefoot.floats(was.floats(), RoomShoes.length(x.who, x.key), 0, 0, 0, RoomShoes.finish(x.who, x.key), RoomShoes.jewel(x.who, x.key), 0),
				List.of(RoomShoes.gold(x.who, x.key), RoomShoes.bell(x.who, x.key)),
				was.strings(),
				c == 0 ? List.of() : RoomShoes.toeColors(x.who, x.key, c)));
			set(d, it);
		}
	}
	/** (Handover) that body has her day clothes on from the start, as she'll have in a moment */
	static void casual(java.util.Collection<? extends net.minecraft.world.entity.Entity> parts, boolean on) { for (var e : parts) if (on) CASUAL.add(e.getId()); }

	/** in bed at home: out of whatever it has on its feet. In the field, shoes/socks/barefoot stay exactly as they are. */
	private static void asleep(Life.S st, String who) {
		if (!home(st.f) || !RoomShoes.hasRack(who, st.r.key)) return;
		boolean male = Barefoot.isMaleFoot(who, st.r.key);
		for (int i = 0; i < 2; i++) if (Seat.part(st.f, Barefoot.legRole(st.r.key, i)) instanceof Display.ItemDisplay d) {
			String m = Seat.plain(d);
			Sock s = male ? maleSockFor(who, st.r.key) : (kept(who, st.r.key) instanceof Sock k ? k : under(st.r.key, m));
			if (s != null && Seat.has(s.model + "_" + m)) dress(d, m, s, male ? 0 : grime(who, st.r.key)); else if (!male && Seat.has("unshod_" + m)) Barefoot.nude(d, who, st.r.key, m);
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
			boolean wasSlp = Boolean.TRUE.equals(WAS_SLEEP.put(st.f, st.lying != 0));
			if (st.lying != 0 && !RoomShoes.disabled()) { asleep(st, who); continue; }
			if (wasSlp && st.lying == 0 && home(st.f) && RoomShoes.hasRack(who, st.r.key)) {
				boolean male = Barefoot.isMaleFoot(who, st.r.key);
				Sock sk = male ? maleSockFor(who, st.r.key) : kept(who, st.r.key);
				Barefoot.wakeKeepSocks(st, who, sk);
				if (!male && sk != null && Life.chance(0.22)) {
					for (Rooms.Live l : Rooms.LIVE.values()) if (l.host == st.f && Life.now >= KICKED.getOrDefault(l, 0)) {
						KICKED.put(l, Life.now + 600);
						Vec3 spot = st.bedPos != null ? Haunts.beside(level, st.bedPos, st.f.position()) : null;
						if (spot == null) spot = st.f.position().add(0.75, 0, 0.55);
						Barefoot.dropSock(level, st.f, sk, grime(who, st.r.key), spot);
						if (level.getNearestPlayer(st.f, 12) instanceof ServerPlayer np && Chatter.quiet(np)) Words.say(np, st.f, "Wait... I kicked a sock off in my sleep!", Chatter.Kind.REACT, "surprised", "");
						break;
					}
				}
				continue;
			}
			FRESH.removeIf(x -> Seat.part(st.f, "legr") instanceof Display.ItemDisplay q && x.legs.contains(q));                    // (it's known now)
			if (!st.f.entityTags().contains(Rooms.PET)) tickFieldSwap(level, st, who, st.r.key);
			FieldSwap fs = FIELD_SWAPS.get(st.f.getUUID());
			boolean hasSwap = fs != null && fs.shown != null && !fs.shown.isEmpty();
			boolean inOwn = !st.f.entityTags().contains(Rooms.PET) && !RoomShoes.disabled() && ownRoom(level, st.f, who, st.r.key) != null;
			if (!inOwn && (fs == null || !fs.swapping)) OWN_ROOM_PICK.remove(st.f.getUUID());
			boolean keepHome = home(st.f) && HOME_SHOE.containsKey(who + "|" + st.r.key);
			for (int i = 0; i < 2; i++) if (Seat.part(st.f, Barefoot.legRole(st.r.key, i)) instanceof Display.ItemDisplay d && (hasSwap || keepHome || inOwn || !kind(who, st.r.key, Seat.plain(d), st.f).isEmpty() || Seat.changed(d))) leg(d, who, st.r.key, i, st.f);
		}
		if (Life.now % 1200 == 7) CASUAL.removeIf(i -> Life.STATES.values().stream().noneMatch(s -> s.f.level().getEntity(i) != null));
	}
}
