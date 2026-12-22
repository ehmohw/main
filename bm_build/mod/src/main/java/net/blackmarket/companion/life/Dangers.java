package net.blackmarket.companion.life;

import net.blackmarket.companion.body.Present;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.scores.ScoreHolder;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 3.6c: WHAT FRIGHTENS THEM, AND WHAT THEY SAY ON A JOB. The owner: "let's have our main followers react to the special nights and the dangers they bring.
 * let's also give them unique heist lines. They should also react to major vanilla mobs (the ender dragon, the warden, etc) and the most menacing vanilla
 * biomes." The lines are data/bmcompanion/dangers.txt; this only notices when. One voice as a thing begins, sometimes a second after it.
 */
final class Dangers {
	private Dangers() {}

	private static final Map<String, Map<String, List<String>>> LINES = new HashMap<>();
	private static final class At { String night = "", place = "", owed = ""; int stage, second, mob = -100000, spot = -100000; UUID first; final Map<String, Integer> last = new HashMap<>(); }
	private static final Map<UUID, At> PLAYERS = new HashMap<>();
	private static final Map<String, String> MOBS = Map.of("ender_dragon", "v.dragon", "wither", "v.wither", "warden", "v.warden", "elder_guardian", "v.elder", "ravager", "v.ravager", "creaking", "v.creaking");

	static void init() {
		Present.watch("bm.gvinst");
		String who = null;
		try (var in = new java.io.BufferedReader(new InputStreamReader(Dangers.class.getResourceAsStream("/data/bmcompanion/dangers.txt"), StandardCharsets.UTF_8))) {
			for (String l : in.lines().toList()) {
				if (l.isBlank() || l.startsWith("#")) continue;
				if (l.startsWith("@")) { LINES.put(who = l.substring(1).trim(), new HashMap<>()); continue; }
				int c = l.indexOf(": ");
				LINES.get(who).put(l.substring(0, c), List.of(l.substring(c + 2).split(" \\| ")));
			}
		} catch (Exception e) { org.slf4j.LoggerFactory.getLogger("bmcompanion").warn("dangers.txt didn't read: {}", e.toString()); }
	}

	static void stopping() { PLAYERS.clear(); }

	private static String line(Life.S st, String k) {
		var m = LINES.get(st.r.key);
		var l = m == null ? null : m.get(k);
		return l == null ? null : l.get(ThreadLocalRandom.current().nextInt(l.size()));
	}

	/** one of them says theirs (not the one who's said it already) */
	private static Life.S say(List<Life.S> crew, String k, Chatter.Kind kind, UUID but) {
		List<Life.S> can = new ArrayList<>();
		for (Life.S st : crew) if (st.lying == 0 && st.scene == null && !st.f.getUUID().equals(but) && line(st, k) != null) can.add(st);
		Life.S st = Life.pick(can);
		if (st == null || !Life.sayText(st, line(st, k), kind)) return null;
		boolean glad = k.equals("n.lucky") || k.equals("h.vault") || k.equals("h.win");
		Life.face(st.f, st.r, glad ? "happy" : k.startsWith("v.") || k.equals("h.boss") ? "angry" : "surprised", 70);
		if (!Life.busy(st)) Life.gesture(st.f, glad ? "hop" : k.startsWith("n.") ? "lookup" : k.equals("v.warden") ? "shiver" : k.startsWith("v.") || k.equals("h.boss") ? "block" : "flinch", glad ? 24 : 30, -1);
		return st;
	}

	private static void begin(At a, List<Life.S> crew, String k, Chatter.Kind kind) {
		Life.S st = say(crew, k, kind, null);
		if (st == null) return;
		a.last.put(k, Life.now);
		if (crew.size() > 1 && Life.chance(0.45)) { a.owed = k; a.second = Life.now + 140; a.first = st.f.getUUID(); }
	}

	private static int score(MinecraftServer s, String holder, String obj) {
		var o = s.getScoreboard().getObjective(obj);
		var i = o == null ? null : s.getScoreboard().getPlayerScoreInfo(ScoreHolder.forNameOnly(holder), o);
		return i == null ? Integer.MIN_VALUE : i.value();
	}

	/** what sort of night it is, over the Overworld ("": an ordinary one, or the day) */
	private static String night(MinecraftServer s) {
		if (score(s, "#dnight", "bm.bm") == 1) return "n.dread";
		if (score(s, "#inv", "bm.bm") == 1) return "n.inv";
		int tod = score(s, "#tod", "bm.bm");
		if (tod < 13000 || tod > 22999) return "";
		if (score(s, "#bday", "bm.bm") == 1) return "n.blood";
		return score(s, "#lucky", "bm.bm") == 1 && score(s, "#lday", "bm.bm") == score(s, "#day", "bm.bm") ? "n.lucky" : "";
	}

	/** (Life, once a second) */
	static void tick(ServerLevel level, ServerPlayer p, List<Life.S> crew, boolean fight) {
		At a = PLAYERS.computeIfAbsent(p.getUUID(), u -> new At());
		if (crew.isEmpty()) return;
		MinecraftServer s = level.getServer();
		if (!a.owed.isEmpty() && Life.now >= a.second) { if (Life.now < a.second + 200) say(crew, a.owed, Chatter.Kind.REACT, a.first); a.owed = ""; }
		if (p.entityTags().contains("bm.gvp")) { heist(s, p, a, crew); return; }
		a.stage = 0;
		if (level.dimension() == Level.OVERWORLD) {
			String n = night(s);
			if (!n.equals(a.night)) { a.night = n; if (!n.isEmpty()) { begin(a, crew, n, Chatter.Kind.REACT); return; } }
		}
		// ---- the ones you'd remember meeting (the bosses among them have their cry in Moments; here, only what isn't one)
		if (Life.now - a.mob > 600) for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(20), x -> key(x) != null && x.isAlive())) {
			String k = key(e);
			if (Life.now - a.last.getOrDefault(k, -100000) < 9600 || !e.entityTags().isEmpty() && e.entityTags().stream().anyMatch(t -> t.startsWith("bm.") && !t.equals("bm.seen")) || !p.hasLineOfSight(e) && !k.equals("v.warden")) continue;
			a.mob = Life.now; begin(a, crew, k, Chatter.Kind.REACT); return;
		}
		if (fight) return;
		String b = level.getBiome(p.blockPosition()).unwrapKey().map(x -> x.identifier().getPath()).orElse("");
		String at = b.equals("deep_dark") ? "b.deep" : b.equals("soul_sand_valley") ? "b.soul" : b.equals("basalt_deltas") ? "b.basalt" : b.equals("pale_garden") ? "b.pale" : level.dimension() == Level.END ? "b.void" : "";
		if (!at.equals(a.place)) {
			a.place = at;
			if (!at.isEmpty() && Life.now - a.spot > 1200 && Life.now - a.last.getOrDefault(at, -100000) > 12000) { a.spot = Life.now; begin(a, crew, at, Chatter.Kind.IDLE); }
		}
	}

	private static String key(Entity e) { return MOBS.get(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath()); }

	/** a job: in, the vault, away with it - or not (the heist's own marker keeps its stage: 2 running, 3 the vault's open, 4 paid, 5 lost) */
	private static void heist(MinecraftServer s, ServerPlayer p, At a, List<Life.S> crew) {
		var sb = s.getScoreboard();
		var gi = sb.getObjective("bm.gvi"); var gs = sb.getObjective("bm.gvst");
		if (gi == null || gs == null) return;
		var mine = sb.getPlayerScoreInfo(p, gi);
		if (mine == null) return;
		for (Entity m : Present.watched("bm.gvinst")) {
			var i = sb.getPlayerScoreInfo(m, gi); var st = sb.getPlayerScoreInfo(m, gs);
			if (i == null || st == null || i.value() != mine.value()) continue;
			int now = st.value();
			if (now == a.stage) return;
			a.stage = now;
			String k = now == 2 ? "h.in" : now == 3 ? "h.vault" : now == 4 ? "h.win" : now == 5 ? "h.fail" : "";
			if (!k.isEmpty()) begin(a, crew, k, Chatter.Kind.REACT);
			return;
		}
	}

	/** (Moments, a boss just met) what one of them says of it, if it's one of these; false: it has the usual cry */
	static boolean boss(ServerPlayer p, LivingEntity boss, List<Life.S> crew) {
		String k = boss.entityTags().contains("bm.gvboss") ? "h.boss" : boss.entityTags().stream().anyMatch(t -> t.startsWith("bm.") && !t.equals("bm.seen")) ? null : key(boss);
		if (k == null) return false;
		At a = PLAYERS.computeIfAbsent(p.getUUID(), u -> new At());
		if (Life.now - a.last.getOrDefault(k, -100000) < 2400) return false;
		begin(a, crew, k, Chatter.Kind.REACT);
		a.mob = Life.now;
		return a.last.getOrDefault(k, 0) == Life.now;
	}
}
