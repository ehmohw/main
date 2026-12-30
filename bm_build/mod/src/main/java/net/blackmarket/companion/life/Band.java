package net.blackmarket.companion.life;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * 3.7p: THE BAND. Where there's a note block or a jukebox in somebody's room, two to four of them get together of an afternoon and play: really play, note by note, each on its own instrument, some of them well. They're no good to begin with. Every real day they practice, they're better.
 * (Old tunes, everybody's by now.) A get-together of its own kind (RoomLife.Party "band"). Lines: homelife.txt (bn.*).
 */
final class Band {
	private Band() {}

	/** sound of a note block, what it holds, what part it takes (0 the tune, 1 along with it, 2 the bass, 3 the drum), and how good it is, of ten */
	private record Plays(String sound, String item, int part, int good) {}
	private static final Map<String, Plays> WHO = new HashMap<>();
	static {
		for (String s : ("emma bell bell 1 4|celi banjo wooden_shovel 1 5|leo basedrum stick 3 8|cecil didgeridoo bamboo 2 1|kw chime amethyst_shard 1 7|demo bass goat_horn 2 6|apo harp bow 0 5|pearl banjo wooden_shovel 0 3|tul didgeridoo goat_horn 2 5|omega chime amethyst_shard 0 9|fishy flute bamboo 0 6|"
			+ "dennis basedrum stick 3 4|pistachio harp bow 0 8|ashur snare stick 3 3|chef hat bowl 3 6|vexis bit redstone_torch 1 9|neighbor guitar crossbow 0 10|ava harp bow 0 8|pearlq iron_xylophone bone 1 4|bloo bass goat_horn 2 2|bender basedrum bone 3 1|bones xylophone bone 1 6|capshun flute bamboo 0 5|"
			+ "kettle bell bell 0 2|henry pling string 1 0|nia bell bell 1 2|lightbringer chime amethyst_shard 0 7|sovereign basedrum stick 3 5|glitch bit redstone_torch 0 6|gdoodle cow_bell goat_horn 1 1|gem pling brush 1 7|keeper harp string 1 8|emerson bass goat_horn 2 6|axel banjo wooden_shovel 0 4|gameboy bit redstone_torch 0 8|aristo harp bow 0 7|axiom basedrum stick 3 7|patch xylophone bone 1 2").split("\\|")) { String[] w = s.split(" "); WHO.put(w[0], new Plays(w[1], "minecraft:" + w[2], Integer.parseInt(w[3]), Integer.parseInt(w[4]))); }
	}
	/** each note as how many semitones over the tune's own C, and how many beats (half a beat to a step) */
	private static final Map<String, String> TUNES = Map.of(
		"ode", "4:2 4:2 5:2 7:2 7:2 5:2 4:2 2:2 0:2 0:2 2:2 4:2 4:3 2:1 2:4 4:2 4:2 5:2 7:2 7:2 5:2 4:2 2:2 0:2 0:2 2:2 4:2 2:3 0:1 0:4",
		"star", "0:2 0:2 7:2 7:2 9:2 9:2 7:4 5:2 5:2 4:2 4:2 2:2 2:2 0:4 7:2 7:2 5:2 5:2 4:2 4:2 2:4 0:2 0:2 7:2 7:2 9:2 9:2 7:4 5:2 5:2 4:2 4:2 2:2 2:2 0:4",
		"john", "0:2 2:2 4:2 0:2 0:2 2:2 4:2 0:2 4:2 5:2 7:4 4:2 5:2 7:4 7:1 9:1 7:1 5:1 4:2 0:2 7:1 9:1 7:1 5:1 4:2 0:2 0:2 -5:2 0:4 0:2 -5:2 0:4",
		"bells", "4:2 4:2 4:4 4:2 4:2 4:4 4:2 7:2 0:3 2:1 4:8 5:2 5:2 5:3 5:1 5:2 4:2 4:2 4:1 4:1 4:2 2:2 2:2 4:2 2:4 7:4 4:2 4:2 4:4 4:2 4:2 4:4 4:2 7:2 0:3 2:1 4:8 5:2 5:2 5:3 5:1 5:2 4:2 4:2 4:1 4:1 7:2 7:2 5:2 2:2 0:8",
		"syne", "-5:2 0:3 0:1 0:2 4:2 2:3 0:1 2:2 4:2 0:3 0:1 4:2 7:2 9:6 9:2 7:3 4:1 4:2 0:2 2:3 0:1 2:2 4:2 0:3 -3:1 -3:2 -5:2 0:6",
		"king", "-3:1 -1:1 0:1 2:1 4:1 0:1 4:2 3:1 -1:1 3:2 2:1 -2:1 2:2 -3:1 -1:1 0:1 2:1 4:1 0:1 4:1 9:1 7:1 4:1 0:1 4:1 7:4 -3:1 -1:1 0:1 2:1 4:1 0:1 4:2 3:1 -1:1 3:2 2:1 -2:1 2:2 -3:1 -1:1 0:1 2:1 4:1 0:1 4:1 9:1 7:1 4:1 0:1 4:1 7:4");
	private static final int STEP = 5;

	private record Note(int at, Rooms.Live by, String sound, float pitch, float loud) {}
	private static final class Show { RoomLife.Party p; List<Note> notes; int start, i, end; boolean said, over; }
	private static final Map<RoomLife.Party, Show> SHOWS = new HashMap<>();
	static void stopping() { SHOWS.clear(); }

	/** how many real days they've practiced */
	static int practiced(UUID p) { return (int) (long) Town.of(p).did.getOrDefault("bandn", 0L); }

	/** somewhere to play: a note block or a jukebox in the room, with nothing on it */
	static boolean room(ServerLevel lv, Rooms.Live l) {
		for (BlockPos b : l.scan.jukes) if (lv.getBlockEntity(b) instanceof JukeboxBlockEntity j && j.getSongPlayer().isPlaying()) return false;
		if (!l.scan.jukes.isEmpty()) return true;
		for (BlockPos c : l.scan.cells) for (Direction d : Direction.values()) if (lv.getBlockState(c.relative(d)).getBlock() instanceof NoteBlock) return true;
		return false;
	}

	/** (RoomLife.run, each second) false: they've played it, and taken their bows */
	static boolean run(ServerLevel lv, RoomLife.Party p, ServerPlayer near) {
		Show s = SHOWS.get(p);
		if (s == null) {
			SHOWS.keySet().removeIf(x -> Life.now > x.until + 200);
			s = new Show(); s.p = p; SHOWS.put(p, s); s.start = Life.now + 70;
			UUID id = UUID.fromString(p.host.r.owner); Town.House h = Town.of(id);
			long real = LocalDate.now().toEpochDay();
			s.notes = write(p, practiced(id)); s.end = s.start + (s.notes.isEmpty() ? 0 : s.notes.get(s.notes.size() - 1).at) + 20;
			if (h.did.getOrDefault("bandday", -1L) != real) { h.did.put("bandday", real); h.did.merge("bandn", 1L, Long::sum); Town.touch(); }
			p.until = s.end + 300;
			for (Rooms.Live l : p.who) if (Life.STATES.get(l.host) instanceof Life.S st) {
				Plays w = WHO.get(l.r.key); st.moveTo = null; l.host.getNavigation().stop();
				float yaw = p.mid == null || p.mid.distanceTo(l.host.position()) < 0.4 ? Care.facing(st) : Care.toward(l.host.position(), p.mid);
				if (w == null) continue;
				if (!Care.holds(st, "jam", w.item, yaw, s.end - Life.now)) { RoomLife.hold(l, w.item, s.end - Life.now, "", false); Life.hold(st, yaw, s.end - Life.now); }
			}
			if (near != null) { Rooms.Live w = p.who.get(Rooms.rnd(p.who.size())); RoomDays.owe(near, w.host, w.r.key, "bn.play", ""); }
			return true;
		}
		if (Life.now < s.end) { for (Rooms.Live l : p.who) if (Life.STATES.get(l.host) instanceof Life.S st && !Care.on(st) && (Life.now / 20 + l.r.key.hashCode()) % 3 == 0) Life.gesture(l.host, "nod", 24, -1); return true; }
		if (!s.over) {
			s.over = true;
			for (Rooms.Live l : p.who) if (Life.STATES.get(l.host) instanceof Life.S st) { if (Care.on(st)) Care.end(st); if (l.prop != null) { if (!l.prop.done) l.prop.discard(); l.prop = null; } Life.gesture(l.host, Life.chance(0.6) ? "cheer" : "laugh", 40, -1); Life.face(l.host, st.r, "happy", 160); }
			if (near != null) { Rooms.Live w = p.who.get(Rooms.rnd(p.who.size())); Duo.later(24, () -> { if (w.host != null && !near.isRemoved()) Words.say(near, w.host, Dangers.word(w.r.key, "bn.done"), Chatter.Kind.PACK, "happy", ""); }); }
		}
		return Life.now < s.end + 130;
	}

	/** the whole of it, written out beforehand: every slip too */
	private static List<Note> write(RoomLife.Party p, int days) {
		String season = Holidays.season(), name = Holidays.eve() ? "syne" : season.equals("xmas") && Life.chance(0.7) ? "bells" : season.equals("halloween") ? "king" : List.of("ode", "star", "john").get(Rooms.rnd(3));
		int[][] tune = java.util.Arrays.stream(TUNES.get(name).split(" ")).map(x -> { String[] w = x.split(":"); return new int[] { Integer.parseInt(w[0]), Integer.parseInt(w[1]) }; }).toArray(int[][]::new);
		Random r = new Random(); List<Note> o = new ArrayList<>();
		boolean lead = p.who.stream().anyMatch(l -> WHO.containsKey(l.r.key) && WHO.get(l.r.key).part == 0);
		int key = 57 + r.nextInt(4), first = 0;                                                          // (its C: inside what a note block can play, whichever tune it is)
		for (Rooms.Live l : p.who) {
			Plays w = WHO.get(l.r.key);
			if (w == null) continue;
			int part = !lead && first++ == 0 && w.part != 3 ? 0 : w.part;                              // (somebody's got to have the tune)
			double slip = Math.max(0.01, (10 - w.good) * 0.035 - days * 0.018);
			int t = 0, beat = 0;
			for (int[] n : tune) {
				if (part == 3) {
					for (int k = 0; k < n[1]; k++, beat++) if (beat % 2 == 0 && r.nextDouble() > slip * 0.5) o.add(new Note((t + k) * STEP + (r.nextDouble() < slip ? 2 : 0), l, beat % 8 == 4 ? "snare" : beat % 4 == 0 ? w.sound : "hat", 1, beat % 8 == 0 ? 0.6f : 0.35f));
				} else if (part != 2 || t % 4 == 0) {
					int pitch = key + (part == 0 ? n[0] : part == 1 ? n[0] - (n[0] == 5 || n[0] == 0 ? 5 : n[0] == 2 || n[0] == 7 || n[0] == 9 ? 3 : 4) : n[0] == 5 || n[0] == 9 ? 5 : n[0] == 2 || n[0] == 7 || n[0] == -5 ? -5 : 0);
					double x = r.nextDouble();
					if (x < slip) pitch += r.nextBoolean() ? 1 : -1;                                          // (not that one)
					if (x < slip * 1.3 || x > 1.0001 - slip * 0.15) o.add(new Note(t * STEP + 2, l, w.sound, pitch(pitch), 0.5f));
					else o.add(new Note(t * STEP, l, w.sound, pitch(pitch), part == 0 ? 0.8f : 0.42f));
				}
				t += n[1];
			}
		}
		o.sort(java.util.Comparator.comparingInt(Note::at));
		return o;
	}
	private static float pitch(int midi) { while (midi < 54) midi += 12; while (midi > 78) midi -= 12; return (float) Math.pow(2, (midi - 66) / 12.0); }

	/** (every tick) */
	static void play() {
		if (SHOWS.isEmpty()) return;
		for (Show s : SHOWS.values()) {
			if (s.over || Life.now < s.start) continue;
			while (s.i < s.notes.size() && s.notes.get(s.i).at <= Life.now - s.start) {
				Note n = s.notes.get(s.i++);
				if (n.by.host == null || n.by.host.isRemoved() || !s.p.who.contains(n.by) || RoomLife.party(n.by) != s.p) continue;
				Life.at(n.by.host, String.format(java.util.Locale.ROOT, "playsound minecraft:block.note_block.%s neutral @a[distance=..24] ~ ~1 ~ %.2f %.3f", n.sound, n.loud, n.pitch));
				if (n.loud > 0.7f && s.i % 3 == 0) Life.at(n.by.host, String.format(java.util.Locale.ROOT, "particle minecraft:note ~ ~%.2f ~ 0.3 0.1 0.3 1 1", n.by.host.getBbHeight() + 0.9));
			}
		}
	}
}
