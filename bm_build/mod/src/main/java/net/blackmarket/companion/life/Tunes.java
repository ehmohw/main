package net.blackmarket.companion.life;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 4.4, the owner: "most of them are very far off from the actual tunes they're based off of", and "check the tunes you're able to against public domain options". The tunes in data/bmcompanion/tunes.txt are anybody's, and are written there note for note,
 * each with its chords; here it's shared out between whoever's playing (0 the Gem of Creativity, 1 the Gem of Chaos, 2 Emma), so a duet and a trio are the one tune, and in tune. Read by both halves: the client plays it, and the server has to know how long it is.
 * A song's id is its pool's and then p_ and the tune's: p_ode, duo_p_ode, eg_p_ode, ec_p_ode, trio_p_ode.
 */
public final class Tunes {
	private Tunes() {}
	private record Note(int midi, double at) {}
	private record Chord(int root, int third, boolean none, double at, double len) {}
	private static final class T { String id, label, who; double bpm, beats; final List<Note> tune = new ArrayList<>(); final List<Chord> chords = new ArrayList<>(); }
	private static Map<String, T> all;
	private static final Map<String, int[][]> MADE = new HashMap<>();
	private static final int[] STEP = { 9, 11, 0, 2, 4, 5, 7 };      // (a b c d e f g)

	private static synchronized Map<String, T> all() {
		if (all != null) return all;
		Map<String, T> m = new LinkedHashMap<>();
		try (var in = Tunes.class.getResourceAsStream("/data/bmcompanion/tunes.txt"); var r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
			T t = null;
			for (String l; (l = r.readLine()) != null; ) {
				l = l.strip();
				if (l.startsWith("@")) { String[] v = l.substring(1).split("\\|"); t = new T(); t.id = v[0].strip(); t.label = v[1].strip(); t.bpm = Double.parseDouble(v[2].strip()); t.who = " " + v[3].strip() + " "; m.put(t.id, t); continue; }
				if (t == null || !l.startsWith("m:") && !l.startsWith("k:")) continue;
				double at = 0, len = 1; boolean notes = l.startsWith("m:");
				for (String q : l.substring(2).strip().split("\\s+")) {
					int c = q.indexOf(':'); String n = c < 0 ? q : q.substring(0, c); if (c >= 0) len = Double.parseDouble(q.substring(c + 1));
					boolean up = n.length() > 1 && n.charAt(1) == '#', down = n.length() > 1 && n.charAt(1) == 'b'; int by = up ? 1 : down ? -1 : 0;
					if (notes) { if (!n.equals("r")) t.tune.add(new Note(12 * (n.charAt(n.length() - 1) - '0' + 1) + STEP[n.charAt(0) - 'a'] + by, at)); }
					else if (n.equals("N")) t.chords.add(new Chord(0, 0, true, at, len)); else t.chords.add(new Chord(STEP[n.charAt(0) - 'A'] + by, n.endsWith("m") ? 3 : 4, false, at, len));
					at += len;
				}
				if (notes) t.beats = at;
			}
		} catch (Exception e) { org.slf4j.LoggerFactory.getLogger("bmcompanion").warn("tunes", e); }
		return all = m;
	}
	private static String bare(String id) { for (String p : new String[] { "duo_", "eg_", "ec_", "trio_" }) if (id.startsWith(p)) id = id.substring(p.length()); return id.startsWith("p_") ? id.substring(2) : ""; }
	private static T of(String id) { return id == null ? null : all().get(bare(id)); }
	public static boolean has(String id) { return of(id) != null; }
	public static String label(String id) { T t = of(id); return t == null ? null : t.label; }
	/** in ticks, to the end of the last note */
	public static int ticks(String id) { T t = of(id); return t == null ? 0 : (int) Math.ceil(t.beats * 1200 / t.bpm) + 6; }
	/** what was there, and these after it: for g, c, d, e, h or t (tunes.txt) */
	static String[] with(String[] had, String who, String pre) { List<String> l = new ArrayList<>(List.of(had)); for (T t : all().values()) if (t.who.contains(" " + who + " ")) l.add(pre + "p_" + t.id); return l.toArray(new String[0]); }

	/** {note, ms, whose} in the order they come. A note block plays two octaves, 54 to 78: the tune's moved by whole octaves to fit if it will, else by as little as does it, and its chords with it */
	public static synchronized int[][] notes(String id) {
		T t = of(id); if (t == null) return null;
		int[][] done = MADE.get(id); if (done != null) return done;
		int lo = 127, hi = 0; for (Note n : t.tune) { lo = Math.min(lo, n.midi); hi = Math.max(hi, n.midi); }
		int by = 0; boolean fits = false;
		for (int o : new int[] { 0, 12, -12, 24, -24 }) if (!fits && lo + o >= 54 && hi + o <= 78) { by = o; fits = true; }
		for (int k = 1; k < 24 && !fits; k++) for (int s : new int[] { k, -k }) if (!fits && lo + s >= 54 && hi + s <= 78) { by = s; fits = true; }
		boolean duo = id.startsWith("duo_"), eg = id.startsWith("eg_"), ec = id.startsWith("ec_"), trio = id.startsWith("trio_"), many = duo || eg || ec || trio;
		double ms = 60000 / t.bpm; List<int[]> out = new ArrayList<>(); int lead = duo || !many ? 0 : 2;
		for (Note n : t.tune) out.add(many ? new int[] { n.midi + by, (int) Math.round(n.at * ms), lead } : new int[] { n.midi + by, (int) Math.round(n.at * ms) });
		double half = t.bpm > 118 ? 1 : 0.5;                                                       // (a broken chord, no quicker than it can be heard)
		if (many) for (Chord c : t.chords) if (!c.none) {
			int root = 54 + Math.floorMod(c.root + by - 54, 12), n = 0;
			if (eg || trio) for (double b = 0; b < c.len - 0.01; b += half, n++) out.add(new int[] { root + new int[] { 0, c.third, 7, c.third }[n % 4], (int) Math.round((c.at + b) * ms), 0 });
			n = 0;
			if (duo || ec || trio) for (double b = 0; b < c.len - 0.01; b += half * (trio ? 2 : 1), n++) out.add(new int[] { root + (n % 2 == 0 ? 0 : 7), (int) Math.round((c.at + b) * ms), 1 });
		}
		out.sort(java.util.Comparator.comparingInt(x -> x[1]));
		int[][] a = out.toArray(new int[0][]); MADE.put(id, a); return a;
	}
}
