package net.blackmarket.companion.life;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 7.0: NOBODY SAYS A LINE THAT ISN'T THEIRS. The owner: "Axiom spoke out of character in a cherry blossom biome. Check for other followers where environmental reactions trigger chatter that doesn't match their character." The older moments (biomes, ore, sunsets, campfires, seats, gifts) had words for the followers there were at the time, and one plain line for whoever else:
 * and that's everybody who's come since. Those plain lines are all here. Whoever's about to say one says something of their own for the same moment instead (Hearts' h:, the roster's r:, or any of the line files' d:); and if they haven't one, nothing.
 * So a `default ->` with words in it, in a new switch, wants a row here; or better, no default at all.
 */
final class Own {
	private Own() {}
	private static final String[][] PLAIN = {
		{ "Think I.ll catch a quick nap on this bed", "d:bd.eve" },
		{ "Looks safe and quiet tonight", "d:dy.bed r:bed" },
		{ "Ooh, nice soft cushion", "r:seat" },
		{ "Nice little slab", "r:seat" },
		{ "Taking a quick breather right here", "r:seat" },
		{ "Group photo!", "r:cheer" },
		{ "Wait — didn.t that squid", "" },
		{ "That little melody fits", "d:cs.watch" },
		{ "Sounds like a feast worth", "d:ry.eat" },
		{ "Nice to pause by a warm fire", "h:hot d:st.quiet" },
		{ "True enough — nights like this", "d:gp.tale" },
		{ "Here.s to the crew", "d:dy.bed r:bed" },
		{ ".*!! Stay sharp — we.ve got your back!", "h:m.champ" },
		{ "Halfway there — keep up", "d:tm.cover" },
		{ "Look at that sunrise", "d:wd.sun h:am" },
		{ "What a sunset", "d:wd.sun h:night" },
		{ "Watch out — Creeper.s about to blow", "d:bl.creep" },
		{ "Nice reel! Great catch", "r:cheer" },
		{ "Heh, better luck on the next cast", "" },
		{ "Whoa, .*! Nice find!", "h:cave" },
		{ "Good call grabbing a bite", "h:hint" },
		{ "That campfire feels great", "d:st.quiet" },
		{ "Whew, the Nether never gets any cooler", "h:nether" },
		{ "Whoa, cherry blossoms everywhere", "h:cherry" },
		{ "Mushroom islands! At least", "h:p.odd" },
		{ "Just sitting here together after everything", "r:seat" },
		{ "You already gave me a gift today", "" },
		{ "What a lovely .* — thank you!", "r:like" },
		{ "A .*\\?! Stunning — thank you!", "r:love" },
		{ "Fine trophy — I.ll gladly take", "r:like" },
		{ "Great .* — handy for keeping gear repaired", "r:like" },
		{ "Thanks for the .*!", "r:like" },
		{ "Whoa, okay, boss music", "d:cs.watch" },
		{ "Wait, I recognize .*!", "d:cs.watch" },
		{ "Dramatic much\\? That.s", "d:cs.watch" },
		{ "Wait\\.\\.\\. is that .*\\?", "d:cs.watch" } };
	private static final List<Pattern> IS = new ArrayList<>(); static { for (String[] p : PLAIN) IS.add(Pattern.compile("^\"?" + p[0] + ".*", Pattern.DOTALL)); }
	/** the line, or theirs instead of it, or null: say nothing */
	static String fix(String key, String s) {
		if (s == null || s.length() < 9 || s.charAt(0) == '(') return s;
		for (int i = 0; i < PLAIN.length; i++) if (IS.get(i).matcher(s).matches()) { for (String w : PLAIN[i][1].split(" ")) { String o = w.length() < 3 ? null : one(key, w.charAt(0), w.substring(2)); if (o != null && !o.isEmpty() && o.indexOf('{') < 0) return o; } return null; }
		return s;
	}
	private static String one(String key, char from, String what) {
		if (from == 'd') return Dangers.has(key, what) ? Dangers.word(key, what) : null; List<String> l = from == 'h' ? Hearts.own(key, what) : Roster.get(key) == null ? null : Roster.get(key).lines.get(what); if (l == null || l.isEmpty()) return null; l = l.stream().filter(x -> x.indexOf('{') < 0).toList(); return l.isEmpty() ? null : Heard.pick(key + "|own|" + what, l);
	}
}
