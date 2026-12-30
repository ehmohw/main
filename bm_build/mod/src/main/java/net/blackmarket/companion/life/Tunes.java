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

	// ================================================================ 6.6: on a stage (Concert; the client's Stage plays it)
	/** what's playing what, on a stage */
	public static final int SQUARE = 0, FLUTE = 1, GROWL = 2, BASS = 3, KICK = 4, SNARE = 5, HAT = 6, HARP = 7, BELL = 8, STICKS = 9;
	private record Live(int[][] notes, int ticks) {}
	private static final Map<String, Live> LIVE = new HashMap<>();
	/** the tunes there are, for a stage */
	public static List<String> ids() { return new ArrayList<>(all().keySet()); }
	/** slow ones, for the middle of a show, and quick ones, for the end */
	public static double bpm(String id) { T t = all().get(id); return t == null ? 120 : t.bpm; }
	public static int liveTicks(String id, int mask) { Live l = live(id, mask); return l == null ? 0 : l.ticks; }
	public static int[][] liveNotes(String id, int mask) { Live l = live(id, mask); return l == null ? null : l.notes; }
	/**
	 * a tune the way it's done for an audience. mask: 1 the Gem of Creativity, 2 the Gem of Chaos, 4 Emma. {note, ms, whose (0, 1, 2; 3 the band behind them), what on, how loud (100)}
	 * They're counted in; the first time through it's one of them with next to nothing behind; then the next, with the drums; and the last time it's everybody, a harmony under the tune, and a big finish.
	 */
	private static synchronized Live live(String id, int mask) {
		T t = all().get(id); if (t == null || mask == 0) return null;
		Live had = LIVE.get(id + mask); if (had != null) return had;
		int lo = 127, hi = 0; for (Note n : t.tune) { lo = Math.min(lo, n.midi); hi = Math.max(hi, n.midi); }
		int by = 0, off = 99; for (int k = -36; k <= 36; k++) { int bad = Math.max(0, 54 - lo - k) + Math.max(0, hi + k - 78), cost = bad * 40 + (k % 12 == 0 ? 0 : 6) + Math.abs(k) / 4; if (cost < off || k == -36) { off = cost; by = k; } }
		List<Integer> who = new ArrayList<>(); if ((mask & 4) != 0) who.add(2); if ((mask & 1) != 0) who.add(0); if ((mask & 2) != 0) who.add(1);
		int[] on = { SQUARE, GROWL, FLUTE }; double ms = 60000 / t.bpm; boolean slow = t.bpm < 100;
		int three = 0, all = 0; for (Chord c : t.chords) if (!c.none) { all++; if (Math.abs(c.len / 1.5 - Math.round(c.len / 1.5)) < 0.01 && c.len % 2 != 0) three++; } int bar = three * 2 > all ? 3 : 4;
		int times = Math.max(who.size() > 1 ? 3 : 2, Math.min(5, (int) Math.round(40000 / (t.beats * ms)))); if (t.beats * ms > 21000) times = 2;
		List<int[]> o = new ArrayList<>(); double at = 0;
		if (!slow) { for (int i = 0; i < bar; i++) o.add(new int[] { 72, (int) (i * ms), 3, STICKS, 70 }); at = bar; }
		for (int p = 0; p < times; p++) {
			boolean last = p == times - 1, first = p == 0; int lead = last ? who.get(0) : who.get(p % who.size()), base = p;
			for (Note n : t.tune) {
				double w = at + n.at; int m = n.midi + by; o.add(note(m, w * ms, lead, on[lead], 100));
				if (last && who.size() > 1) { Chord c = under(t, n.at); if (c != null) o.add(note(below(m, c, by), w * ms, who.get(1), on[who.get(1)], 62)); }
				else if (last && n.at % 1 == 0) { Chord c = under(t, n.at); if (c != null) o.add(note(below(m, c, by), w * ms, lead, on[lead], 45)); }
			}
			for (Chord c : t.chords) if (!c.none) {
				int root = 54 + Math.floorMod(c.root + by - 54, 12); double step = t.bpm > 118 ? 1 : 0.5; int n = 0;
				int arp = last && who.size() > 2 ? who.get(2) : 3;
				for (double b = 0; b < c.len - 0.01; b += step, n++) o.add(note(root + new int[] { 0, c.third, 7, 12 }[n % 4], (at + c.at + b) * ms, arp, arp == 3 ? HARP : on[arp], arp == 3 ? first ? 55 : 45 : 38));
				for (double b = 0; b < c.len - 0.01; b += first || slow ? bar == 3 ? 3 : 2 : 1) o.add(note(root + ((int) Math.round(b) % (bar == 3 ? 3 : 4) >= 2 ? 7 : 0), (at + c.at + b) * ms, 3, BASS, 90));
			}
			if (!first) for (double b = 0; b < t.beats - 0.01; b += 0.5) {
				int k = (int) Math.floor(b + 1e-6) % bar; boolean half = b % 1 != 0; double w = (at + b) * ms;
				if (slow) { if (!half) o.add(note(74, w, 3, HAT, k == 0 ? 34 : 20)); if (last && k == 0 && !half) o.add(note(60, w, 3, KICK, 45)); continue; }
				if (!half && (k == 0 || bar == 4 && k == 2)) o.add(note(60, w, 3, KICK, 95)); if (!half && (bar == 4 ? k % 2 == 1 : k > 0)) o.add(note(66, w, 3, SNARE, bar == 4 ? 60 : 32));
				if (last || !half) o.add(note(76, w, 3, HAT, half ? 22 : 34)); if (last && bar == 4 && k == 3 && half && t.bpm < 150) o.add(note(60, w, 3, KICK, 60));
			}
			if (!slow && !last) for (int i = 0; i < 4; i++) o.add(note(62 + i * 3, (at + t.beats - 1 + i * 0.25) * ms, 3, SNARE, 40 + i * 12));      // (round it goes again)
			at += t.beats;
		}
		Chord c = null; for (int i = t.chords.size() - 1; i >= 0 && c == null; i--) if (!t.chords.get(i).none) c = t.chords.get(i);
		if (c != null) {                                                            // (and there they stop, all of them)
			int root = 54 + Math.floorMod(c.root + by - 54, 12); double w = at * ms; int[] ch = { root, root + c.third, root + 7, root + 12 };
			for (int i = 0; i < 4; i++) { o.add(note(ch[i], w + i * 45, 3, HARP, 70)); o.add(note(ch[i], w + 180 + i * 70, 3, BELL, 45)); } for (int i = 0; i < who.size(); i++) o.add(note(ch[(3 - i * 1) & 3], w, who.get(i), on[who.get(i)], 85));
			o.add(note(root, w, 3, BASS, 100)); if (!slow) { o.add(note(60, w, 3, KICK, 100)); o.add(note(70, w, 3, SNARE, 70)); }
		}
		o.sort(java.util.Comparator.comparingInt(x -> x[1])); Live l = new Live(o.toArray(new int[0][]), (int) Math.ceil(at * ms / 50) + 30); LIVE.put(id + mask, l); return l;
	}
	private static int[] note(int m, double w, int who, int on, int loud) { return new int[] { m, (int) Math.round(w), who, on, loud }; }
	private static Chord under(T t, double at) { for (Chord c : t.chords) if (!c.none && at >= c.at - 0.01 && at < c.at + c.len - 0.01) return c; return null; }
	/** the next note of the chord down from there, a third or so off */
	private static int below(int m, Chord c, int by) { for (int k = 3; k < 13; k++) { int q = Math.floorMod(m - k - c.root - by, 12); if (q == 0 || q == c.third || q == 7) return m - k; } return m - 12; }
}
