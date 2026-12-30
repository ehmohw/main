package net.blackmarket.companion.life;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 3.6h: THE ONES WHO DON'T TALK. The owner: "please make sure non-verbal characters don't accidentally get speaking lines". The animals (their own noises
 * are allowed), the Gem of Chaos and Fractured Light (what they do, no more) and the Gem of Creativity (faces and drawings). Every line
 * anyone says goes through Chatter.offer, and so through here: words from one of these are turned into something it does, wherever they came from.
 */
final class Silent {
	private Silent() {}

	private static final Set<String> BEASTS = Set.of("bender", "bones", "henry", "nia", "gdoodle");
	private static final Pattern DOING = Pattern.compile("\\([^()]*\\)|\\*[^*]+\\*|\\[[^\\[\\]]*\\]"), WORD = Pattern.compile("[A-Za-z][A-Za-z']+");
	private static final Pattern NOISE = Pattern.compile("(?i)w+o+f+|a+r+f+|r+u+f+|bark|ya?p|yip|aw?oo+|gr+|g?rowl|snr?ff|m+r+r*[pow]+|me+o*w+|purr+|p?r+t|hiss+|ho+nk+|blub|jingle+|chomp|snap|ta|da|psst|hm+");
	private static final Set<String> GEM = Set.of("lol", "xd", "owo", "uwu", "gg", "ty", "brb", "zzz", "why");
	private static final Map<String, List<String>> ELSE = Map.of(
		"bender", List.of("(his tail says it for him)", "(he tips his head right over to one side)", "(he leans on your leg)"),
		"bones", List.of("(a slow loop round you)", "(he shows you all his teeth, kindly)"),
		"henry", List.of("(a long, slow blink)", "(one ear turns. The rest of him doesn't.)"),
		"nia", List.of("(jingle!)", "(she bumps your hand with her head)"),
		"gdoodle", List.of("(HONK.)", "(she lifts her chin a little higher)"),
		"fract", List.of("(a slow wash of color, from one side of it to the other)", "(its eye finds you, and opens a little wider)", "(tink)", "(it tips one wing)"),
		"chaos", List.of("(it turns, very slowly, until it's facing you)", "(its needles tick round, one place)"));

	static boolean silent(String key) { return key.equals("chaos") || key.equals("fract") || key.equals("gem") || BEASTS.contains(key); }

	private static String pick(List<String> l) { return l.get(ThreadLocalRandom.current().nextInt(l.size())); }

	/** what's left once everything it DOES is taken out */
	private static String outside(String s) { String o = s, n; while (!(n = DOING.matcher(o).replaceAll(" ")).equals(o)) o = n; return o; }

	/** the line as this one could give it */
	static String fix(String key, String s) {
		if (!silent(key)) return s;
		if (key.equals("gem")) return faces(s);
		String o = outside(s);
		boolean words = false;
		for (Matcher m = WORD.matcher(o); m.find(); ) if (key.equals("chaos") || key.equals("fract") || !NOISE.matcher(m.group()).matches()) { words = true; break; }
		if (!words) return s;
		StringBuilder kept = new StringBuilder();
		for (Matcher m = DOING.matcher(s); m.find(); ) kept.append(kept.isEmpty() ? "" : " ").append('(').append(m.group(), 1, m.group().length() - 1).append(')');
		return !kept.isEmpty() ? kept.toString() : pick(ELSE.get(key));
	}

	/** the Gem of Creativity: its faces, and what it draws; never a word */
	private static String faces(String s) {
		if (s.equals("no u")) return s;                                                        // (the one time it had something to say)
		StringBuilder o = new StringBuilder();
		int depth = 0;
		for (String t : s.split(" ")) {
			boolean in = depth > 0 || t.matches("\\([A-Za-z\"'.].*");
			if (in) for (char c : t.toCharArray()) depth += c == '(' ? 1 : c == ')' ? -1 : 0;
			depth = Math.max(0, depth);
			String bare = t.replaceAll("[^A-Za-z']", "").toLowerCase();
			boolean word = !in && Pattern.compile("[A-Za-z]{2,}").matcher(t).find() && !GEM.contains(bare) || !in && t.matches("[uiaUIA2][!?.,]*");
			if (!word) o.append(o.isEmpty() ? "" : " ").append(t);
		}
		String r = o.toString().strip();
		return r.isEmpty() ? s.contains("?") ? "?" : s.contains("!") ? ":O" : ":)" : r;
	}
}
