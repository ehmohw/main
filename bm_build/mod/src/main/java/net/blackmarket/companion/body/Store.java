package net.blackmarket.companion.body;

import net.blackmarket.companion.BMCompanion;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.FunctionInstantiationException;
import net.minecraft.commands.functions.CommandFunction;
import net.minecraft.commands.functions.CommandParser;
import net.minecraft.commands.functions.InstantiatedFunction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.Inflater;

/**
 * 3.7b: THE PACK'S FUNCTIONS ARE THE MOD'S. The owner: "I want this done so we can save memory and retire the datapack". All 79,000 of them (close on a million commands) were in the datapack, and the game
 * reads and keeps every one from the start: most of them a building's blocks, placed once in a world's life. They're out of the pack now and in the mod's jar, packed small (functions.bin: package.py's
 * modstore.py writes it); the game is handed one light object for each, and a function is only read when it's first run. One that hasn't run for ten minutes is let go again.
 * To the game, and to everything that calls one, they're functions like any other: `function bm:..`, tags, advancements, schedules.
 */
public final class Store {
	private Store() {}

	private static final int KEEP = 20 * 60 * 10;
	private static byte[][] blocks;                      // (deflated, some 256 KB of text in each)
	private static int[] sizes;
	private static String[] names;
	private static int[] where, from, len;               // (each function: its block, and its place in it)
	private static int now;
	private static final Map<Integer, byte[]> OPEN = new LinkedHashMap<>(8, 0.75f, true) {
		@Override protected boolean removeEldestEntry(Map.Entry<Integer, byte[]> e) { return size() > 6; }
	};

	private static synchronized boolean open() {
		if (names != null) return names.length > 0;
		try (var in = Store.class.getResourceAsStream("/functions.bin")) {
			if (in == null) { names = new String[0]; return false; }
			var d = new DataInputStream(new java.io.BufferedInputStream(in, 1 << 16));
			int nb = d.readInt();
			blocks = new byte[nb][]; sizes = new int[nb];
			for (int i = 0; i < nb; i++) { sizes[i] = d.readInt(); blocks[i] = new byte[d.readInt()]; d.readFully(blocks[i]); }
			byte[] idx = new byte[d.readInt()], z = new byte[d.readInt()];
			d.readFully(z);
			inflate(z, idx);
			var x = new DataInputStream(new ByteArrayInputStream(idx));
			int n = x.readInt();
			String[] ns = new String[n]; where = new int[n]; from = new int[n]; len = new int[n];
			for (int i = 0; i < n; i++) { ns[i] = x.readUTF(); where[i] = x.readInt(); from[i] = x.readInt(); len[i] = x.readInt(); }
			names = ns;
		} catch (IOException e) { throw new RuntimeException("Black Market: the mod's functions didn't read", e); }
		return true;
	}

	private static void inflate(byte[] z, byte[] out) {
		Inflater f = new Inflater();
		try {
			f.setInput(z);
			int at = 0;
			while (at < out.length) { int k = f.inflate(out, at, out.length - at); if (k <= 0) throw new RuntimeException("Black Market: functions.bin is damaged"); at += k; }
		} catch (java.util.zip.DataFormatException e) { throw new RuntimeException(e); }
		finally { f.end(); }
	}

	private static synchronized List<String> lines(int i) {
		if (names[i].startsWith("p221/roll/")) return List.of(); // 8.3k: Old 1-in-100 on-summon shiny roll retired — replaced by Shiny Charm!
		byte[] b = OPEN.computeIfAbsent(where[i], k -> { byte[] o = new byte[sizes[k]]; inflate(blocks[k], o); return o; });
		return new String(b, from[i], len[i], StandardCharsets.UTF_8).lines().toList();
	}

	/** (from StoreMixin, each time the game loads its functions) the pack's, and the mod's over them */
	public static Map<Identifier, CommandFunction<CommandSourceStack>> with(Map<Identifier, CommandFunction<CommandSourceStack>> pack, CommandParser.Provider<CommandSourceStack> parser) {
		if (!open()) return pack;
		reader = parser;
		Map<Identifier, CommandFunction<CommandSourceStack>> all = new HashMap<>((names.length + pack.size()) * 4 / 3 + 1);
		all.putAll(pack);
		List<Lazy> mine = new ArrayList<>(names.length);
		for (int i = 0; i < names.length; i++) { Lazy l = new Lazy(Identifier.fromNamespaceAndPath("bm", names[i]), i, parser); mine.add(l); all.put(l.id, l); }
		synchronized (Store.class) { current = mine; }
		BMCompanion.LOG.info("Black Market: {} functions kept by the Companion ({} from datapacks)", names.length, pack.size());
		if (Boolean.getBoolean("bmcompanion.parseall")) {                         // (a check: does every one of them read?)
			int[] bad = { 0 };
			mine.parallelStream().forEach(l -> { try { l.read(); l.whole = null; } catch (RuntimeException e) { synchronized (bad) { bad[0]++; } BMCompanion.LOG.error("{}: {}", l.id, e.getMessage()); } });
			BMCompanion.LOG.info("Black Market: every function read, {} of them bad", bad[0]);
		}
		return all;
	}

	private static List<Lazy> current = List.of();

	static CommandParser.Provider<CommandSourceStack> reader;

	public static void init() {
		RigTest.init();
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			now = s.getTickCount();
			if (now % 1200 != 611) return;
			int kept = 0;
			for (Lazy l : current) if (l.whole != null) { if (now - l.used > KEEP) l.whole = null; else kept++; }
			held = kept;
		});
	}
	public static int held;

	/** (3.7c) a function's lines: the models' done by the mod (Rig), the rest as the game reads them. One with a macro line, or a line carried over, is the game's whole */
	static CommandFunction<CommandSourceStack> parse(Identifier id, CommandParser.Provider<CommandSourceStack> parser, List<String> ls) {
		// 4.1g: Gate Emma's cutesy jump-and-wave fidget (fid1 = 11) so random idle rolls only play look-around (fid0 = 10); fid1 plays only when tagged bm.emgreet!
		if (id.getNamespace().equals("bm")) {
			String path = id.getPath();
			if (path.equals("life/emma/fidget")) {
				List<String> patched = new ArrayList<>(ls.size() + 2);
				for (String l : ls) {
					if (l.contains("random value 10..11")) {
						patched.add("execute unless entity @s[tag=bm.emgreet] run scoreboard players set @e[type=minecraft:marker,tag=bm.lfnew,distance=..1] bm.lfm 10");
						patched.add("execute if entity @s[tag=bm.emgreet] run scoreboard players set @e[type=minecraft:marker,tag=bm.lfnew,distance=..1] bm.lfm 11");
						patched.add("tag @s remove bm.emgreet");
					} else patched.add(l);
				}
				ls = patched;
			} else if (path.startsWith("p176/broll/")) {
				// 8.2i: Hard Mode Blood Moon rebalance — trim Dread Mob pre-roll from 15% -> 8% so Blood Moon mobs aren't starved out.
				List<String> patched = new ArrayList<>(ls.size());
				for (String l : ls) patched.add(l.replace("matches 1..150 ", "matches 1..80 "));
				ls = patched;
			} else if (path.startsWith("mobs/blood_roll/")) {
				// 8.2i: Rebalance Blood Moon rolls so Blood Moon mobs are the star of the night across all mob types:
				//   Lucky 0.6% (1..6), Blood Moon 40% (7..406 -> 36.8% effective in Hard Mode, up from 6.8%),
				//   Champion 13% (407..536 -> 12.0% Hard), Elite 20% (537..736 -> 18.4% Hard), Vanilla 26.4%.
				List<String> patched = new ArrayList<>(ls.size());
				for (String l : ls) {
					l = l.replace("matches 7..86 ", "matches 7..406 ");
					l = l.replace("matches 87..286 ", "matches 407..536 ");
					l = l.replace("matches 287..636 ", "matches 537..736 ");
					patched.add(l);
				}
				ls = patched;
			} else if (path.equals("p130/carry/start")) {
				// 8.2l: Update Wraithfire Emma carry hint for WASD, sprint boost, ground Space charge launch, Shift descent, Shift+Space land
				List<String> patched = new ArrayList<>(ls.size());
				for (String l : ls) {
					l = l.replace("Walk forward to fly; look up (or jump) to rise, down to sink; let go to hover. ",
						"WASD to fly, Sprint to boost, Space to rise (hold on ground to charge launch!), Shift to sink. ");
					l = l.replace("Sneak to land.", "Shift + Space to land.");
					patched.add(l);
				}
				ls = patched;
			} else if (path.equals("p130/carry/tick")) {
				// 8.2l: Wraithfire Emma carry movement (equal-speed WASD, sprint boost, Shift descent, ground Space charge launch)
				// is now driven natively in Java by life/Mounts.emmaCarry; keep only passenger/form guards, pose flags, and ambient flame here.
				List<String> patched = new ArrayList<>(8);
				for (String l : ls) {
					if (l.startsWith("scoreboard players set #rid ")
						|| l.contains("scoreboard players set #rid ")
						|| l.contains("function bm:p130/carry/end")
						|| l.contains("function bm:p130/carry/drop")
						|| l.contains("Sitting set value 1b")
						|| l.contains("NoGravity set value 1b")
						|| l.contains("particle minecraft:soul_fire_flame")) {
						patched.add(l);
					}
				}
				ls = patched;
			} else if (path.equals("p152/tick") || path.equals("p152/near")) {
				// 8.2j: Scorching Arachno-Lantern battle music (bm:music.boss_blood) is now driven smoothly by life/ArachnoLantern + BattleMusic.
				List<String> patched = new ArrayList<>(ls.size());
				for (String l : ls) {
					if (l.contains("tag=bm.salboss")) continue;
					patched.add(l);
				}
				ls = patched;
			} else if (path.startsWith("p274/pose/") || path.startsWith("cs/p274/pose/")) {
				// 8.3i: Fix Trivyrn wing quaternion sign-flips (negative w causing backwards 360° wing spins between idle & flight/attacks)
				List<String> patched = new ArrayList<>(ls.size());
				for (String l : ls) patched.add(normalizeQuatW(l));
				ls = patched;
			} else if (path.equals("p274/anim/0")) {
				// 8.3i: Make Trivyrn's idle cycle fluid & alive instead of freezing for 5 seconds between poses
				List<String> patched = new ArrayList<>(ls.size());
				for (String l : ls) {
					l = l.replace("#300 bm.rng", "#180 bm.rng")
						.replace("matches 100 run", "matches 60 run")
						.replace("matches 200 run", "matches 120 run");
					patched.add(l);
				}
				ls = patched;
			} else if (path.equals("p19/surge_at")) {
				// 8.2i: Overworld Blood Moon surge rift mobs (zombie/skeleton/spider) convert into Blood Moon mobs instead of staying plain vanilla.
				List<String> patched = new ArrayList<>(ls.size() + 9);
				for (String l : ls) {
					if (l.contains("matches 59..66 run return run summon minecraft:zombie ")) {
						patched.add("execute if score #r bm.rng matches 59..66 run summon minecraft:zombie ~ ~ ~ {Tags:[\"bm.surge_mob\",\"bm.seen\",\"bm.snew\"]}");
						patched.add("execute if score #r bm.rng matches 59..66 as @e[type=minecraft:zombie,tag=bm.snew,distance=..2,limit=1] at @s run function bm:mobs/blood/zombie");
						patched.add("execute if score #r bm.rng matches 59..66 run tag @e[type=minecraft:zombie,tag=bm.snew,distance=..2] remove bm.snew");
						patched.add("execute if score #r bm.rng matches 59..66 run return 1");
					} else if (l.contains("matches 67..73 run return run summon minecraft:skeleton ")) {
						patched.add("execute if score #r bm.rng matches 67..73 run summon minecraft:skeleton ~ ~ ~ {Tags:[\"bm.surge_mob\",\"bm.seen\",\"bm.snew\"]}");
						patched.add("execute if score #r bm.rng matches 67..73 as @e[type=minecraft:skeleton,tag=bm.snew,distance=..2,limit=1] at @s run function bm:mobs/blood/skeleton");
						patched.add("execute if score #r bm.rng matches 67..73 run tag @e[type=minecraft:skeleton,tag=bm.snew,distance=..2] remove bm.snew");
						patched.add("execute if score #r bm.rng matches 67..73 run return 1");
					} else if (l.contains("matches 74..78 run return run summon minecraft:spider ")) {
						patched.add("execute if score #r bm.rng matches 74..78 run summon minecraft:spider ~ ~ ~ {Tags:[\"bm.surge_mob\",\"bm.seen\",\"bm.snew\"]}");
						patched.add("execute if score #r bm.rng matches 74..78 as @e[type=minecraft:spider,tag=bm.snew,distance=..2,limit=1] at @s run function bm:mobs/blood/spider");
						patched.add("execute if score #r bm.rng matches 74..78 run tag @e[type=minecraft:spider,tag=bm.snew,distance=..2] remove bm.snew");
						patched.add("execute if score #r bm.rng matches 74..78 run return 1");
					} else {
						patched.add(l);
					}
				}
				ls = patched;
			}
		}
		if (NORIG) return CommandFunction.fromLines(id, parser, ls);
		List<net.minecraft.commands.execution.UnboundEntryAction<CommandSourceStack>> es = new ArrayList<>(ls.size());
		boolean ours = false;
		for (String l : ls) if (l.startsWith("$") || l.endsWith("\\")) return CommandFunction.fromLines(id, parser, ls);
		try (CommandParser<CommandSourceStack> p = parser.create(id)) {
			for (String l : ls) {
				var e = Rig.entry(l.trim());
				if (e != null) { es.add(e); ours = true; continue; }
				if (!ours && es.isEmpty() && ls.size() == 1) return CommandFunction.fromLines(id, parser, ls);
				try { es.add(CommandFunction.parseCommand(p, new com.mojang.brigadier.StringReader(l.trim()))); }
				catch (com.mojang.brigadier.exceptions.CommandSyntaxException x) { throw new IllegalArgumentException(x.getMessage()); }
			}
		}
		return new net.minecraft.commands.functions.PlainTextFunction<>(id, List.copyOf(es));
	}
	private static final boolean NORIG = Boolean.getBoolean("bmcompanion.norig");      // (an A/B: every line the game's)

	private static final java.util.regex.Pattern QUAT_PAT = java.util.regex.Pattern.compile(
		"left_rotation:\\[\\s*(-?[0-9.eE+-]+)f?\\s*,\\s*(-?[0-9.eE+-]+)f?\\s*,\\s*(-?[0-9.eE+-]+)f?\\s*,\\s*(-?[0-9.eE+-]+)f?\\s*\\]"
	);

	/** 8.3i: Ensure quaternion w >= 0 so ItemDisplay slerp always takes the shortest arc (fixes Trivyrn's 360° wing flip). */
	private static String normalizeQuatW(String line) {
		if (!line.contains("left_rotation:")) return line;
		var m = QUAT_PAT.matcher(line);
		if (!m.find()) return line;
		try {
			float x = Float.parseFloat(m.group(1));
			float y = Float.parseFloat(m.group(2));
			float z = Float.parseFloat(m.group(3));
			float w = Float.parseFloat(m.group(4));
			if (w >= 0f) return line;
			String rep = String.format(java.util.Locale.ROOT, "left_rotation:[%.5ff,%.5ff,%.5ff,%.5ff]", -x, -y, -z, -w);
			return m.replaceFirst(java.util.regex.Matcher.quoteReplacement(rep));
		} catch (Exception ignored) {
			return line;
		}
	}

	public static int size() { return count(); }

	/** (RigTest: every function's lines) */
	static int count() { return open() ? names.length : 0; }
	static List<String> text(int i) { return lines(i); }

	static final class Lazy implements CommandFunction<CommandSourceStack> {
		final Identifier id; final int i; final CommandParser.Provider<CommandSourceStack> parser;
		volatile CommandFunction<CommandSourceStack> whole;
		int used;

		Lazy(Identifier id, int i, CommandParser.Provider<CommandSourceStack> parser) { this.id = id; this.i = i; this.parser = parser; }

		CommandFunction<CommandSourceStack> read() {
			CommandFunction<CommandSourceStack> w = whole;
			if (w == null) whole = w = parse(id, parser, lines(i));
			return w;
		}

		@Override public Identifier id() { return id; }

		@Override public InstantiatedFunction<CommandSourceStack> instantiate(CompoundTag args) throws FunctionInstantiationException {
			used = now;
			try { return read().instantiate(args); }
			catch (IllegalArgumentException e) {                                     // (one that doesn't parse: the game would have left it out at the start, and said so)
				BMCompanion.LOG.error("Black Market: {} didn't read: {}", id, e.getMessage());
				throw new FunctionInstantiationException(net.minecraft.network.chat.Component.literal(id + " didn't read"));
			}
		}
	}
}
