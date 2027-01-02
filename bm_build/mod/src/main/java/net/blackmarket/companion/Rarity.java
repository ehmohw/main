package net.blackmarket.companion;

import java.util.Set;

/**
 * 8.3b: LEGENDARY & MYTHICAL FOLLOWER TIERS (shared server + client).
 *
 * Legendary (8): Rex, Talus, Trivyrn, Fractured Light, Galax-Wee, The Cerulean Maw,
 *                The Gem of Creativity, The Lightbringer.
 * Mythical (12): The Gem of Chaos, Elite Vorn (The Vorn Suit), The Shadow, Golden Doodle,
 *                World's End, Keeper of Bonds, The Rat King, Apophiss, Omega,
 *                The Dread Sovereign, Vexis, Lyra (Starlight Mage).
 *
 * All Legendary & Mythical followers arrive Tier III battle-ready out of the box (no Queen Ava's
 * Honours required), are excluded from Ava's Honours menus, receive full Champion stats automatically,
 * and render distinct Celestial Gold (Legendary) and Animated Iridescent Opal (Mythical) borders in
 * both the left-side Party HUD and Follower Dex.
 */
public final class Rarity {
	private Rarity() {}

	public static final int NORMAL    = 0;
	public static final int LEGENDARY = 1;
	public static final int MYTHICAL  = 2;

	public static final Set<String> LEGENDARIES = Set.of(
		"axiom", "kw", "fract", "galax", "maw", "gem", "lightbringer", "brasswork"
	);

	public static final Set<String> MYTHICALS = Set.of(
		"rex", "talus", "trivyrn",
		"chaos", "vornsuit", "shadow", "gdoodle", "worldsend", "keeper", "ratking",
		"apo", "omega", "sovereign", "vexis", "starmage", "pipshark", "chubby", "creeper",
		"weevil", "bloop", "kitsy"
	);

	/** Tide Conch (p201/far/list_dlg) action codes for Legendary/Mythical followers — stripped from Ava's Honours. */
	public static final Set<Integer> HONOUR_SKIP_CODES = Set.of(
		4125, // kw (KillerWatt)
		4128, // apo
		4136, // omega
		4156, // gem
		4165, // lightbringer
		4167, // sovereign
		4168, // vexis
		4170, // keeper
		4171, // ratking
		4180, // rex
		4181, // talus
		4182, // trivyrn
		4183, // gdoodle
		4188, // axiom
		4193, // fract
		4194  // galax
	);

	/** Display names stripped from Tide Font / Tide Conch Queen Ava's Honours dialogs. */
	public static final Set<String> HONOUR_SKIP_NAMES = Set.of(
		"axiom", "killerwatt", "killer watt", "rex", "the atomic rex", "talus", "trivyrn", "fractured light", "galax-wee", "the cerulean maw", "cerulean maw",
		"the gem of creativity", "gem of creativity", "lightbringer", "the lightbringer",
		"the gem of chaos", "gem of chaos", "the vorn suit", "vorn suit", "elite vorn",
		"the shadow", "shadow", "golden doodle", "the golden goose", "golden goose",
		"world's end", "keeper of bonds", "the keeper of bonds", "the rat king", "rat king",
		"apophiss", "omega", "dread sovereign", "the dread sovereign", "vexis",
		"lyra", "starlight mage", "lyra, the starlight mage",
		"chomping pipshark", "pipshark", "chubby", "chubby, the snowman", "chubby the snowman",
		"sir sizzle", "sir sizzle, the gentleman creeper", "gentleman creeper",
		"senor weevil", "señor weevil", "the bloop", "bloop", "kitsie", "kitsy",
		"aurelius", "brasswork", "aurelius-ix", "gilded automaton"
	);

	public static int of(String key) {
		if (key == null || key.isEmpty()) return NORMAL;
		if (MYTHICALS.contains(key)) return MYTHICAL;
		if (LEGENDARIES.contains(key)) return LEGENDARY;
		return NORMAL;
	}

	/** 8.3c: Legendaries are innate Tier IV; Mythicals are innate Tier V! */
	public static int innateTier(String key) {
		return switch (of(key)) {
			case MYTHICAL -> 5;
			case LEGENDARY -> 4;
			default -> 0;
		};
	}

	public static String tierRoman(int tier) {
		return switch (tier) {
			case 1 -> "I";
			case 2 -> "II";
			case 3 -> "III";
			case 4 -> "IV";
			case 5 -> "V";
			default -> tier > 5 ? "V" : "";
		};
	}

	public static boolean isLegendary(String key) { return of(key) == LEGENDARY; }
	public static boolean isMythical(String key) { return of(key) == MYTHICAL; }
	public static boolean isElevated(String key) { return of(key) != NORMAL; }

	public static String label(String key) {
		return switch (of(key)) {
			case MYTHICAL -> "Mythical";
			case LEGENDARY -> "Legendary";
			default -> "";
		};
	}

	public static String glyph(String key) {
		return switch (of(key)) {
			case MYTHICAL -> "\u2726";  // ✦
			case LEGENDARY -> "\u2605"; // ★
			default -> "";
		};
	}

	/**
	 * Smooth animated Iridescent / Prismatic Opal ARGB color (distinct from Kindred's static gold!).
	 * Sweeps through pearlescent cyan -> violet -> magenta-rose -> pale gold -> seafoam mint.
	 */
	public static int iridescent(long nowMs, float phase) {
		float h = ((nowMs % 3600L) / 3600.0f + phase) % 1.0f;
		if (h < 0f) h += 1f;
		// Pearlescent high-value, medium-high saturation HSV -> RGB
		float s = 0.56f + 0.14f * (float) Math.sin((nowMs * 0.004) + phase * 6.283f);
		float v = 0.98f;
		float hh = h * 6.0f;
		int i = (int) Math.floor(hh) % 6;
		float f = hh - (float) Math.floor(hh);
		float p = v * (1.0f - s);
		float q = v * (1.0f - f * s);
		float t = v * (1.0f - (1.0f - f) * s);
		float r, g, b;
		switch (i) {
			case 0 -> { r = v; g = t; b = p; }
			case 1 -> { r = q; g = v; b = p; }
			case 2 -> { r = p; g = v; b = t; }
			case 3 -> { r = p; g = q; b = v; }
			case 4 -> { r = t; g = p; b = v; }
			default -> { r = v; g = p; b = q; }
		}
		return 0xFF000000 | ((Math.round(r * 255f) & 0xFF) << 16) | ((Math.round(g * 255f) & 0xFF) << 8) | (Math.round(b * 255f) & 0xFF);
	}

	/**
	 * Molten celestial solar-amber ARGB color with subtle sweeping starlight shimmer for Legendary borders.
	 * Warm deep bronze-amber <-> blazing sun-gold (distinct from static Kindred gold & Mythical iridescence!).
	 */
	public static int legendaryAmber(long nowMs, float phase) {
		float w = 0.5f + 0.5f * (float) Math.sin((nowMs * 0.0032) + phase * 6.283f);
		int r = Math.round(238 + 17 * w);
		int g = Math.round(142 + 94 * w);
		int b = Math.round(28 + 102 * w);
		return 0xFF000000 | ((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (b & 0xFF);
	}
}
