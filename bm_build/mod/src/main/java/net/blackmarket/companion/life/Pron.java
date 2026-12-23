package net.blackmarket.companion.life;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 3.7i: WHO YOU ARE TO THEM. The owner: "Can you add an option for the player to select if they're male or female? The follower call me they or them and that's fine for it to default to, but it should be dynamic and
 * chooseable by the player." Your Settings > Follower Life > "They call you". A line that speaks of you says so with a slot: {they} {them} {their} {theirs} {themselves} {they're} {they've} {they'd} {they'll}
 * {are} {were} {have} {s} (they go, she goes{s}) {sir}, with a capital or all in capitals as it needs, or {~for they/for he/for she}. Filled as the line's said (Chatter); of another follower, with its own (of).
 */
final class Pron {
	private Pron() {}
	static final int THEY = 0, HE = 1, SHE = 2;

	private static final Map<String, String[]> WORDS = Map.ofEntries(e("they", "they", "he", "she"), e("them", "them", "him", "her"), e("their", "their", "his", "her"), e("theirs", "theirs", "his", "hers"),
		e("themselves", "themselves", "himself", "herself"), e("they're", "they're", "he's", "she's"), e("they've", "they've", "he's", "she's"), e("they'd", "they'd", "he'd", "she'd"), e("they'll", "they'll", "he'll", "she'll"),
		e("are", "are", "is", "is"), e("were", "were", "was", "was"), e("have", "have", "has", "has"), e("s", "", "s", "s"), e("sir", "sir", "sir", "madam"));
	private static Map.Entry<String, String[]> e(String k, String... v) { return Map.entry(k, v); }
	private static final Pattern SLOT = Pattern.compile("\\{(?:~([^/{}]*)/([^/{}]*)/([^/{}]*)|([A-Za-z']+))\\}");

	static String fill(String s, int who) {
		if (s == null || s.indexOf('{') < 0) return s;
		Matcher m = SLOT.matcher(s);
		StringBuilder o = new StringBuilder();
		while (m.find()) {
			String v = m.group();
			if (m.group(4) == null) v = m.group(1 + who);
			else {
				String k = m.group(4); String[] w = WORDS.get(k.toLowerCase(java.util.Locale.ROOT));
				if (w != null) {
					v = w[who];
					if (k.length() > 1 && k.equals(k.toUpperCase(java.util.Locale.ROOT))) v = v.toUpperCase(java.util.Locale.ROOT);
					else if (Character.isUpperCase(k.charAt(0)) && !v.isEmpty()) v = Character.toUpperCase(v.charAt(0)) + v.substring(1);
				}
			}
			m.appendReplacement(o, Matcher.quoteReplacement(v));
		}
		return m.appendTail(o).toString();
	}

	/** another follower's own (the roster's "pron"; one that isn't on it, or is an it: they) */
	static int of(String key) {
		Roster.F f = Roster.get(key);
		return f == null ? THEY : switch (f.pron) { case "him" -> HE; case "her" -> SHE; default -> THEY; };
	}
}
