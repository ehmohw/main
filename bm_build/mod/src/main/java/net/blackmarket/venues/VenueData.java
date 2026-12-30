package net.blackmarket.venues;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Persisted JSON state for Town Venues & the Follower Economy.
 * Stored separately in world/data/bm_venues.json so removing the patch mod never breaks vanilla saves.
 */
public final class VenueData {
	private VenueData() {}

	public static final Logger LOG = LoggerFactory.getLogger("bmvenues");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static Path file;
	public static boolean dirty;

	public enum Type {
		CAFE("cafe", "Café", 0xFFD2A6, false, false),
		TAVERN("tavern", "Tavern", 0xE89C68, false, false),
		SHOP("shop", "Follower Shop", 0x8AE08A, false, false),
		POPUP_STALL("popup_stall", "Market Stall", 0xA8F0A0, false, true),
		MINE("mine", "Mine", 0xA0B8D0, false, false),
		QUARRY("quarry", "Quarry", 0xB8B8C0, false, false),
		LUMBER("lumber", "Lumber Camp", 0x9CD078, false, false),
		CHURCH("church", "Church", 0xFFF0C0, false, false),
		CENTERPIECE("centerpiece", "Town Centerpiece", 0xFF9AC8, false, true),
		FLORIST("florist", "Florist", 0xFFB0D8, false, false),
		LIBRARY("library", "Library", 0x9AD0FF, true, false),
		KITCHEN("kitchen", "Kitchen", 0xFFC080, true, false),
		BATHROOM("bathroom", "Bathroom", 0x9CE8E8, true, false),
		APOTHECARY("apothecary", "Apothecary", 0x98E8B0, true, false),
		SPA("spa", "Bathhouse / Spa", 0x88E0F0, false, false),
		POST_OFFICE("post_office", "Post Office", 0xFFE08A, false, false),
		STAGE("stage", "Stage", 0xD89CFF, false, true),
		MUSEUM("museum", "Fishy's Museum", 0xFFB45A, false, false);

		public final String id;
		public final String label;
		public final int color;
		/** True when this venue type may nest inside an existing building/venue. */
		public final boolean canNest;
		/** True when this venue type does not require enclosed walls/roof. */
		public final boolean openAir;

		Type(String id, String label, int color, boolean canNest, boolean openAir) {
			this.id = id;
			this.label = label;
			this.color = color;
			this.canNest = canNest;
			this.openAir = openAir;
		}

		public boolean isWorkStation() {
			return this == MINE || this == QUARRY || this == LUMBER;
		}

		public boolean isShop() {
			return this == SHOP || this == POPUP_STALL;
		}

		public static Type byId(String id) {
			for (Type t : values()) if (t.id.equals(id)) return t;
			return null;
		}
	}

	public static final class PendingItem {
		public String itemId;
		public int count;

		public PendingItem() {}
		public PendingItem(String itemId, int count) {
			this.itemId = itemId;
			this.count = count;
		}
	}

	public static final class LedgerEntry {
		public long day;
		public String who;
		public String text;
		public int delta;

		public LedgerEntry() {}
		public LedgerEntry(long day, String who, String text, int delta) {
			this.day = day;
			this.who = who;
			this.text = text;
			this.delta = delta;
		}
	}

	public static final class Venue {
		public String id;
		public String type;
		public String name;
		public String dim;
		public String owner;
		public String ownerName;
		public int x, y, z;
		public String parentId;
		public int stalls = 1;
		public boolean open = true;
		public boolean enclosed = false;
		public boolean functional = false;
		public String missingReason = "";
		public int coinBox = 0;
		/** (a museum: which wing is out, 0 for all of them; and where Fishy stands) */
		public int show = 0;
		public int[] keeper;
		public int queuedShifts = 0;
		public long lastShiftDay = -1;
		public long lastBellDay = -1;
		public long lastGatherDay = -1;
		/** (a stage) which of the three sit it out (a bit each), and whether they never play unless they're asked: life/Concert */
		public int sitOut = 0; public boolean noShows = false;
		public List<String> features = new ArrayList<>();
		public List<String> staff = new ArrayList<>();
		/** followerKey -> set of weekday indices (0..6). Hard cap: 3 total days/week per follower across all stations! */
		public Map<String, Set<Integer>> workDays = new LinkedHashMap<>();
		public List<PendingItem> pendingDeposits = new ArrayList<>();

		public Type kind() {
			Type t = Type.byId(type);
			return t != null ? t : Type.SHOP;
		}
	}

	public static final class State {
		public Map<String, Venue> venues = new LinkedHashMap<>();
		/** ownerUuid|followerKey -> virtual Town Coins (non-negative). */
		public Map<String, Integer> wallets = new HashMap<>();
		/** Rolling recent transaction/activity ledger. */
		public List<LedgerEntry> ledger = new ArrayList<>();
	}

	private static State state = new State();

	public static State get() {
		return state;
	}

	public static void load(MinecraftServer server) {
		file = server.getWorldPath(LevelResource.ROOT).resolve("data").resolve("bm_venues.json");
		state = new State();
		dirty = false;
		if (!Files.exists(file)) return;
		try {
			String raw = Files.readString(file, StandardCharsets.UTF_8);
			State loaded = GSON.fromJson(raw, State.class);
			if (loaded != null) {
				if (loaded.venues == null) loaded.venues = new LinkedHashMap<>();
				if (loaded.wallets == null) loaded.wallets = new HashMap<>();
				if (loaded.ledger == null) loaded.ledger = new ArrayList<>();
				state = loaded;
			}
			LOG.info("BMVenues: loaded {} venues, {} wallets", state.venues.size(), state.wallets.size());
		} catch (Exception e) {
			LOG.warn("BMVenues: failed reading {}: {}", file, e.getMessage());
		}
	}

	public static void save() {
		if (file == null || !dirty) return;
		try {
			Files.createDirectories(file.getParent());
			Files.writeString(file, GSON.toJson(state), StandardCharsets.UTF_8);
			dirty = false;
		} catch (IOException e) {
			LOG.warn("BMVenues: failed saving {}: {}", file, e.getMessage());
		}
	}

	public static void log(long day, String who, String text, int delta) {
		state.ledger.add(0, new LedgerEntry(day, who, text, delta));
		while (state.ledger.size() > 60) state.ledger.remove(state.ledger.size() - 1);
		dirty = true;
	}

	public static int wallet(String ownerUuid, String followerKey) {
		return Math.max(0, state.wallets.getOrDefault(ownerUuid + "|" + followerKey, 0));
	}

	public static void addCoins(String ownerUuid, String followerKey, int amount, long day, String reason) {
		String k = ownerUuid + "|" + followerKey;
		int next = Math.max(0, state.wallets.getOrDefault(k, 0) + amount);
		state.wallets.put(k, next);
		log(day, followerKey, reason, amount);
		dirty = true;
	}

	public static boolean spendCoins(String ownerUuid, String followerKey, int amount, long day, String reason) {
		if (amount <= 0) return true;
		String k = ownerUuid + "|" + followerKey;
		int cur = Math.max(0, state.wallets.getOrDefault(k, 0));
		if (cur < amount) return false;
		state.wallets.put(k, cur - amount);
		log(day, followerKey, reason, -amount);
		dirty = true;
		return true;
	}
}
