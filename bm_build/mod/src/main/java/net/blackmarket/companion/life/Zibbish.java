package net.blackmarket.companion.life;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 7.3: DONADIAN. The owner: "He should talk in alien chatter." Zib's lines are written as what he means (mod/design/lines/zib.txt, and the pack's own): this says them in his language, with the meaning after it in brackets, as Galax-Wee's are.
 * It's a language, not a noise: a word's always the same word (it's worked out from the English), little ones are left out, and names are names. So you can learn it. What he does ("(he salutes)") stays as it is, and so does anything he's written down.
 */
final class Zibbish {
	private Zibbish() {}
	private static final Set<String> SMALL = Set.of("a", "an", "the", "is", "are", "am", "was", "were", "be", "been", "of", "to", "it", "its", "that", "and", "in", "on", "at", "for", "with", "has", "have", "had", "will", "would", "do", "does", "did", "as", "so", "by", "from", "there", "this");
	/** the ones worth knowing */
	private static final Map<String, String> KNOWN = new HashMap<>();
	static {
		String[] w = { "commander", "zorgon", "i", "zi", "my", "zim", "me", "zi", "you", "vu", "your", "vum", "we", "zivu", "our", "zivum", "yes", "zib-zib", "no", "nub", "not", "nub", "hello", "bleep", "friend", "zuvi", "squad", "zuvizu", "trooper", "drozz", "ship", "vroo", "mothership", "vroo-vroo", "star", "plim",
			"stars", "plim-plim", "sky", "ploo", "home", "vroozi", "fire", "skrrt", "food", "nomblik", "cookie", "nomzib", "good", "glip", "excellent", "glip-glip", "bad", "grox", "enemy", "groxu", "vorn", "Vorn", "sorry", "wubu", "thank", "bliv", "love", "zuv", "sleep", "mrrm", "night", "mrro", "morning", "plimmo", "cow", "moomzog", "chicken", "bokzog", "earth", "Urf", "planet", "orbo" };
		for (int i = 0; i < w.length; i += 2) KNOWN.put(w[i], w[i + 1]);
	}
	private static final String[] ON = { "z", "bl", "v", "gl", "k", "n", "zw", "m", "sn", "g", "pl", "d", "kr", "b", "f", "shl", "t", "w" }, IN = { "i", "o", "ee", "u", "a", "oo", "i", "e", "o", "ur" }, OFF = { "", "p", "b", "x", "rp", "nk", "", "zz", "k", "m", "", "rf" };
	private static final Pattern WORD = Pattern.compile("[A-Za-z][A-Za-z']*");
	private static final int MOST = 7;

	static String say(String key, String s) {
		if (!"zib".equals(key) || s == null || s.isBlank() || s.startsWith("(") || s.startsWith("\u266a")) return s;
		String q = s.strip(); if (q.length() > 1 && q.startsWith("\"") && q.endsWith("\"")) q = q.substring(1, q.length() - 1);
		StringBuilder o = new StringBuilder(); Matcher m = WORD.matcher(q); int n = 0, at = 0; boolean first = true, cut = false;
		while (m.find()) {
			String between = q.substring(at, m.start()), w = m.group(), low = w.toLowerCase(Locale.ROOT); at = m.end();
			String stop = marks(between); if (!stop.isEmpty() && o.length() > 0) { trim(o); o.append(stop); if (n >= MOST - 2 && stop.matches(".*[.!?].*")) { cut = true; break; } o.append(' '); first = stop.matches(".*[.!?].*"); }
			boolean all = w.length() > 1 && w.equals(w.toUpperCase(Locale.ROOT)), name = !first && !all && Character.isUpperCase(w.charAt(0)) && w.length() > 1 && !KNOWN.containsKey(low); String z = name ? w : SMALL.contains(low) ? "" : word(low);
			if (z.isEmpty()) continue; if (n >= MOST) { cut = true; break; }
			if (all && !name) z = z.toUpperCase(Locale.ROOT); else if (first) z = Character.toUpperCase(z.charAt(0)) + z.substring(1);
			o.append(z).append(' '); first = false; n++;
		}
		if (n == 0) return s; trim(o); if (!cut) { String end = marks(q.substring(at)); o.append(end); } char e = o.charAt(o.length() - 1); if (".!?".indexOf(e) < 0) o.append(q.endsWith("!") ? "!" : q.endsWith("?") ? "?" : cut ? "..." : ".");
		return o + " (" + q + ")";
	}
	private static void trim(StringBuilder o) { while (o.length() > 0 && o.charAt(o.length() - 1) == ' ') o.setLength(o.length() - 1); }
	private static String marks(String s) { StringBuilder b = new StringBuilder(); for (char c : s.toCharArray()) if (".,!?:".indexOf(c) >= 0) b.append(c); return b.toString(); }
	/** always the same one for the same word: a long word's longer, and two of them that share a root mostly share a start */
	static String word(String w) {
		w = w.replace("'", ""); String k = KNOWN.get(w); if (k != null) return k; int h = 7; for (int i = 0; i < Math.min(4, w.length()); i++) h = h * 31 + w.charAt(i); int g = w.hashCode(); int n = w.length() < 4 ? 1 : w.length() < 8 ? 2 : 3; StringBuilder b = new StringBuilder();
		for (int i = 0; i < n; i++) { int x = Math.floorMod((i == 0 ? h : g) * (i * 7919 + 104729) >>> 3, 1 << 20); b.append(ON[x % ON.length]).append(IN[(x / 18) % IN.length]); if (i == n - 1 || x % 5 == 0) b.append(OFF[(x / 180) % OFF.length]); }
		return b.toString();
	}
	public static void main(String[] a) { for (String s : a) System.out.println(say("zib", s)); }
}
