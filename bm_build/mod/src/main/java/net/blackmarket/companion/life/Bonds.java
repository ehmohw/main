package net.blackmarket.companion.life;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 3.4a: BOND AND MEMORY - what each follower remembers of you, kept with the world (data/bmcompanion_life.json): your bond
 * (points: time together, pets, gifts, fights won - its level's name from the roster: New friends ... Kindred), the day you met,
 * the gifts you've given (its favourite: the one it loved most, most often), the place you spend most of your time together
 * (a 16-block square, by minutes spent standing about there), and how often you've petted it. Its lines draw on all of it.
 */
public final class Bonds {
	private Bonds() {}

	public static final class Memo {
		public int pts;
		public long met = -1;                  // (the world's day you met, as the mod first saw you together)
		public long metGameDay = -1;           // (8.2u: monotonic overworld gameTime/24000 day you met — immune to /time set!)
		public int minutesTogether;            // (8.2u: cumulative real minutes spent out together)
		public long lastDay = -1;              // (the day its anniversary line was last said)
		public transient long lastBedSay = -1;         // (3.5t: the night it last said good night)
		public long lastFedDay = -1;           // (3.5o: in-game day last fed — 1 meal per in-game day)
		public long lastGiftDay = -1;          // (3.5q: in-game day last gifted — 1 themed gift per in-game day)
		public long lastGiftAt = -100000;                    // (by the game's time: on a server whose clock's stopped, the day never turned)
		public boolean foundFavFood;           // (3.5o: whether player has discovered its favorite food)
		public int pets;
		public Map<String, Integer> gifts = new HashMap<>();      // item -> how much it liked them all (love 3, like 1)
		public Map<String, Integer> spots = new HashMap<>();      // "dim|cx|cz" -> minutes spent there together
		public java.util.Set<String> worn = new java.util.HashSet<>(); public Map<String, Integer> beats = new HashMap<>();      // (3.6i: Wardrobe's, what it has worn; Homecoming's, how far it's got)
		public boolean vanished;               // (3.6e, Modes: it saw you go into spectator, and hasn't had it out with you yet)
		public boolean greeted, kindred;       // (3.5v, Hearts: its first hello said; its keepsake given)
		public boolean cosmetic, portrait, bond100; // (4.1d: Lv 6/30 cosmetic; Lv 18 framed portrait; 4.3f: Lv 100 heirloom)
		public long secondWindDay = -1;        // (4.1d: Lv 24 Second Wind daily cooldown)
		public boolean matching, matched;      // (3.7o, Match: its piece is on you; it's said so)
		public int mood, wish = -1, wishes;    // (-100..100; the wish you took on; how many it's had)
		public long wishDay = -1;
		public String feel = "", about = ""; public long feelTill, since = -1, cheered = -1;      // (Ties: a mood with a reason, till when; a pair's: the day they fell out; the day somebody last cheered it up)
		public java.util.Set<String> songs = new java.util.LinkedHashSet<>(); public List<String> learned = new ArrayList<>(); public boolean jukebox;    // (3.5x, the Neighbor's: songs he's heard with you; what the Travelling Jukebox knows; given)
		public Map<String, Long> moments = new HashMap<>();       // "boss:<name>", "close", "storm" -> the day
		public transient long lastBossGain = -100000;
		public Map<String, Long> places = new HashMap<>();        // (3.5t) a place of the pack's -> the day you were last there together
		public String lastSpot;                // (the square you were last in together - "back at your spot" only after time away)
		public transient long awayFrom;        // (the tick you left it - this run)
		// (server ticks, this run only - a fresh server's count starts at 0, so these start long ago, and aren't saved)
		public transient long lastPetGain = -100000, lastGiftGain = -100000, lastFightGain = -100000;
	}

	private static Map<String, Map<String, Memo>> data = new HashMap<>();     // player uuid -> follower key -> memo
	private static Path file;
	private static boolean dirty;
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	public static void load(MinecraftServer s) {
		file = s.getWorldPath(LevelResource.ROOT).resolve("data").resolve("bmcompanion_life.json");
		data = new HashMap<>();
		try {
			if (Files.exists(file)) {
				Map<String, Map<String, Memo>> m = GSON.fromJson(Files.readString(file), new TypeToken<Map<String, Map<String, Memo>>>() {}.getType());
				if (m != null) {
					data = m;
					// 4.1d: Grandfather existing Level 6 Kindred players so they never lose their Matching Cosmetic
					// 8.2u: Backfill minutesTogether from accumulated spots so long-time followers never drop back to "1 day"
					long gDay = s.overworld().getGameTime() / 24000L;
					long cDay = s.overworld().getDefaultClockTime() / 24000L;
					for (var perPlayer : data.values()) if (perPlayer != null) for (Memo memo : perPlayer.values()) {
						if (memo == null) continue;
						if (memo.kindred && !memo.cosmetic) { memo.cosmetic = true; dirty = true; }
						if (memo.minutesTogether <= 0 && memo.spots != null && !memo.spots.isEmpty()) {
							int sum = 0; for (int v : memo.spots.values()) sum += Math.max(0, v);
							if (sum > 0) { memo.minutesTogether = sum; dirty = true; }
						}
						if (memo.metGameDay < 0 && (memo.met >= 0 || memo.minutesTogether > 0 || memo.pts > 0)) {
							long elapsed = 0;
							if (memo.met >= 0 && cDay >= memo.met) elapsed = Math.max(elapsed, cDay - memo.met);
							if (memo.minutesTogether > 0) elapsed = Math.max(elapsed, memo.minutesTogether / 20L);
							if (memo.pets >= 20) elapsed = Math.max(elapsed, memo.pets / 15L);
							memo.metGameDay = Math.max(0L, gDay - elapsed);
							if (memo.met > cDay) memo.met = Math.max(0L, cDay - elapsed);
							dirty = true;
						}
					}
				}
			}
		} catch (Exception e) {
			org.slf4j.LoggerFactory.getLogger("bmcompanion").warn("Black Market: follower memories didn't load: {}", e.toString());
		}
	}

	public static void save() {
		if (!dirty || file == null) return;
		net.blackmarket.companion.Perf.writeAtomic(file, GSON.toJson(data));
		dirty = false;
	}

	public static Memo of(UUID player, String key) {
		dirty = true;
		return data.computeIfAbsent(player.toString(), k -> new HashMap<>()).computeIfAbsent(key, k -> new Memo());
	}

	public static Memo peek(UUID player, String key) {
		var m = data.get(player.toString());
		return m == null ? null : m.get(key);
	}

	public static void touch() { dirty = true; }
	static Map<String, Memo> all(UUID player) { return data.getOrDefault(player.toString(), Map.of()); }

	/** add points; the new level's name if this crossed into one, else null */
	public static String gain(UUID player, String key, int n) {
		Memo m = of(player, key);
		int before = Roster.bondLevel(m.pts);
		m.pts = Math.max(0, m.pts + n);
		int after = Roster.bondLevel(m.pts);
		return after > before ? Roster.bondName(m.pts) : null;
	}

	/** its favourite gift (the item it liked most, all told), or null */
	public static String favourite(Memo m) {
		String best = null; int n = 0;
		for (var e : m.gifts.entrySet()) if (e.getValue() > n) { n = e.getValue(); best = e.getKey(); }
		return best;
	}

	/** 8.2u: Ensures met / metGameDay are stamped and heals clock-day rollbacks from /time set. */
	public static void noteMet(MinecraftServer s, Memo m) {
		if (s == null || m == null) return;
		long cDay = s.overworld().getDefaultClockTime() / 24000L;
		long gDay = s.overworld().getGameTime() / 24000L;
		boolean changed = false;
		if (m.met < 0) { m.met = cDay; changed = true; }
		if (m.metGameDay < 0) {
			long elapsed = 0;
			if (cDay >= m.met) elapsed = Math.max(elapsed, cDay - m.met);
			if (m.minutesTogether > 0) elapsed = Math.max(elapsed, m.minutesTogether / 20L);
			m.metGameDay = Math.max(0L, gDay - elapsed);
			changed = true;
		}
		if (m.met > cDay) {
			long monoElapsed = Math.max(0L, gDay - m.metGameDay);
			m.met = Math.max(0L, cDay - monoElapsed);
			changed = true;
		}
		if (changed) touch();
	}

	/** 8.2u: Accurate "Together" days that never get stuck at 1 day after /time set or sleep skips. */
	public static int daysTogether(MinecraftServer s, Memo m) {
		if (m == null || s == null) return 1;
		long cDay = s.overworld().getDefaultClockTime() / 24000L;
		long gDay = s.overworld().getGameTime() / 24000L;
		long byClock = (m.met >= 0 && cDay >= m.met) ? (cDay - m.met + 1L) : 1L;
		long byMono = (m.metGameDay >= 0 && gDay >= m.metGameDay) ? (gDay - m.metGameDay + 1L) : 1L;
		long mins = m.minutesTogether;
		if (mins <= 0 && m.spots != null && !m.spots.isEmpty()) {
			for (int v : m.spots.values()) mins += Math.max(0, v);
		}
		long byMins = (mins / 20L) + 1L;
		long best = Math.max(byClock, Math.max(byMono, byMins));
		return (int) Math.min(Integer.MAX_VALUE, Math.max(1L, best));
	}

	/** its favourite place with you: the square you've stood about in longest (5 minutes at least), or null */
	public static String spot(Memo m) {
		String best = null; int n = 4;
		for (var e : m.spots.entrySet()) if (e.getValue() > n) { n = e.getValue(); best = e.getKey(); }
		return best;
	}
}
