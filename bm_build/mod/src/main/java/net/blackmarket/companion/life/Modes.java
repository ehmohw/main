package net.blackmarket.companion.life;

import net.blackmarket.companion.body.Crew;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.level.GameType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 3.6e: THEY NOTICE YOUR GAME MODE. The owner: "Emma may tease you for cheating if she notices you go into creative ... Or they may ask how you're flying.
 * Have them get visually freaked out when you hop into spectator (since you vanish). They should also leave after about 10 seconds if you go into
 * spectator ... When you summon them the next time, they will actually remember that you somehow vanished from right in front of them! (only if they were
 * an active follower when it occured)". Lines: data/bmcompanion/modes.txt. The remembering is Bonds.Memo.vanished, said once, for a hello (Hearts).
 */
final class Modes {
	private Modes() {}

	static final int LEAVE = 200;
	private static Map<String, Map<String, List<String>>> SAYS = Map.of();
	private static final class At { GameType mode; int since, creative = -100000, flew = -100000, air; boolean told, back; final Set<UUID> saw = new HashSet<>(); int gone = -1; }
	private static final Map<UUID, At> PLAYERS = new HashMap<>();

	static void init() { SAYS = Words.read("modes.txt"); }
	static void stopping() { PLAYERS.clear(); }

	/** (Hearts) what it says for a hello, having seen you vanish: once */
	static String remembers(ServerPlayer p, String key) {
		Bonds.Memo m = Bonds.peek(p.getUUID(), key);
		if (m == null || !m.vanished) return null;
		return Words.one(SAYS, key, "m");
	}

	/** ...and it's been said */
	static void said(ServerPlayer p, String key) { Bonds.of(p.getUUID(), key).vanished = false; Bonds.touch(); }

	/** this one, newly here, has that to say to you (not the body that's still on its way out) */
	static boolean owes(ServerPlayer p, TamableAnimal f, String key) {
		Bonds.Memo m = Bonds.peek(p.getUUID(), key);
		At a = PLAYERS.get(p.getUUID());
		return m != null && m.vanished && (a == null || !a.saw.contains(f.getUUID()));
	}

	/** (Life, every tick: a spectator's own loop is skipped elsewhere) */
	static void tick(MinecraftServer s) {
		if (Life.now % 5 != 0) return;
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			At a = PLAYERS.computeIfAbsent(p.getUUID(), u -> new At());
			GameType g = p.gameMode.getGameModeForPlayer();
			if (a.mode == null) { a.mode = g; a.since = Life.now; a.told = true; continue; }                     // (as you joined: nothing's changed)
			if (g != a.mode) {
				GameType was = a.mode;
				a.mode = g; a.since = Life.now; a.told = false; a.air = 0; a.back = g == GameType.SURVIVAL && was == GameType.CREATIVE;
				if (g == GameType.SPECTATOR) vanish(p, a);
				else if (was == GameType.SPECTATOR && a.gone >= 0) back(p, a);
			}
			if (g == GameType.SPECTATOR) { if (a.gone >= 0) missing(s, p, a); continue; }
			// (3.6g, the owner: "they don't seem to recognize creative, or going back into survival" - creative was tried once, two seconds after the switch, and lost for good
			//  if nobody was by just then. Now it's asked till somebody's said it, for two minutes.)
			if (a.back && Life.now - a.since >= 40) { if (Life.now - a.since > 2400 || one(p, "s", "smile", "nod")) a.back = false; }
			if (g != GameType.CREATIVE) continue;
			if (!a.told && Life.now - a.since >= 40) {
				if (Life.now - a.creative < 1200 || Life.now - a.since > 2400) a.told = true;
				else if (one(p, "c", "smirk", "point")) { a.told = true; a.creative = Life.now; }
			}
			a.air = p.getAbilities().flying ? a.air + 5 : 0;
			if (a.air >= 25 && Life.now - a.flew > 6000 && Life.now - a.creative > 160 && !Chase.active(p) && one(p, "f", "surprised", "lookup")) a.flew = Life.now;
		}
	}

	private static List<TamableAnimal> with(ServerPlayer p, double r) { List<TamableAnimal> l = new ArrayList<>(Crew.mine(p, r)); l.removeIf(f -> f.entityTags().contains("bm.ffpet") || Trance.active(f)); for (Rooms.Live x : Rooms.LIVE.values()) if (x.host != null && x.host.isAlive() && Rooms.yours(p, x.host) && !Trance.active(x.host) && x.host.level() == p.level() && x.host.distanceTo(p) < Math.min(r, 18) && !l.contains(x.host) && !asleep(x.host) && (x.scan != null && x.scan.cells.contains(p.blockPosition()) || x.host.hasLineOfSight(p))) l.add(x.host); return l; }
	/** (3.7x, the owner: "Add those same reactions to followers at home". Emma's Wraithfire is Chase's, and only ever for one who's out with you) */
	private static boolean asleep(TamableAnimal f) { return Life.STATES.get(f) instanceof Life.S st && st.lying != 0; }
	private static Rooms.Live home(TamableAnimal f) { for (Rooms.Live x : Rooms.LIVE.values()) if (x.host == f) return x; return null; }

	private static boolean one(ServerPlayer p, String k, String face, String move) {
		List<TamableAnimal> l = with(p, 24);
		l.removeIf(f -> { var i = Crew.info(f); return i == null || Words.one(SAYS, i.key(), k) == null || Life.STATES.get(f) != null && Life.STATES.get(f).lying != 0; });
		if (l.isEmpty()) return false;
		TamableAnimal f = l.get(ThreadLocalRandom.current().nextInt(l.size()));
		return Words.say(p, f, Words.one(SAYS, Crew.info(f).key(), k), Chatter.Kind.ANSWER, face, move);
	}

	/** 3.7e, the owner: "Some of the more intimidating followers (like Tullius, KillerWatt, Democratus, etc) shudder and cry when the player goes into spectator. I want them to react, still. But not appear
	 *  frightened. Frustrated or annoyed would work better." */
	private static final java.util.Set<String> STERN = java.util.Set.of("tul", "kw", "demo", "apo", "omega", "sovereign", "vexis", "celi", "leo", "count", "eggbert", "batty", "knight", "stalker", "ratking", "emerson", "steve");
	static boolean stern(TamableAnimal f) { var i = Crew.info(f); return i != null && STERN.contains(i.key()); }

	private static void vanish(ServerPlayer p, At a) {
		a.saw.clear(); a.gone = -1;
		for (TamableAnimal f : with(p, 24)) {
			a.saw.add(f.getUUID());
			var i = Crew.info(f);
			if (i != null && Words.one(SAYS, i.key(), "m") != null) { Bonds.of(p.getUUID(), i.key()).vanished = true; Bonds.touch(); }
			Life.S st = Life.STATES.get(f);
			if (home(f) instanceof Rooms.Live x) { RoomLife.breakUp(x); if (!x.task.isEmpty()) Rooms.stop(x); x.nextAct = Math.max(x.nextAct, Life.now + LEAVE + 40); }
			if (st != null) { if (!st.act.isEmpty() || st.scene != null) Life.end(st); Life.face(f, st.r, stern(f) ? "angry" : "shock", 200); if (!Life.busy(st)) Life.gesture(f, stern(f) ? "lookup" : "flinch", stern(f) ? 24 : 14, -1); }
			if (stern(f)) Life.particles(f, "minecraft:angry_villager", 1); else Life.particles(f, "minecraft:splash", 6);
		}
		if (a.saw.isEmpty()) return;
		a.gone = Life.now;
	}

	/** they look everywhere: ten seconds of it, and then they go home */
	private static void missing(MinecraftServer s, ServerPlayer p, At a) {
		int t = Life.now - a.gone;
		List<TamableAnimal> l = new ArrayList<>();
		for (var lv : s.getAllLevels()) for (UUID u : a.saw) if (lv.getEntity(u) instanceof TamableAnimal f && f.isAlive() && (f.getOwner() == p || Rooms.yours(p, f)) && !asleep(f) && !Trance.active(f)) l.add(f);
		if (l.isEmpty()) { a.gone = -1; return; }
		var r = ThreadLocalRandom.current();
		if (t >= LEAVE) {
			a.gone = -1;
			for (TamableAnimal f : l) {
				var i = Crew.info(f);
				if (i == null) continue;
				if (home(f) != null) { if (Life.STATES.get(f) instanceof Life.S st) { Life.gesture(f, stern(f) ? "shake" : "shrug", 30, -1); Life.face(f, st.r, stern(f) ? "serious" : "sad", 100); } continue; }      // (it's home already)
				if (i.key().equals("chaos")) { ChaosGem.dismissAllFor(p); continue; }
				if (i.key().equals("worldsend")) { WorldEnd.dismissAllFor(p); continue; }
				if (i.home().isEmpty()) continue;
				var src = s.createCommandSourceStack().withSuppressedOutput();
				for (String c : new String[] { "scoreboard players operation #me bm.pid = @s bm.pid", "function bm:" + i.home() }) s.getCommands().performPrefixedCommand(src, "execute as " + p.getStringUUID() + " at @s run " + c);
			}
			return;
		}
		if (t % 20 == 0) for (TamableAnimal f : l) {                                              // (this way, that way, up, down)
			if (stern(f)) {                                                                       // (a look round, a glare, a finger pointed at where you'd better be)
				if (t % 40 != 0) continue;
				float look = r.nextFloat(-70, 70);
				if (!f.isOrderedToSit() && !f.isPassenger()) { f.setYRot(f.getYRot() + look); f.setYHeadRot(f.getYRot()); f.setYBodyRot(f.getYRot()); }
				Life.S me = Life.STATES.get(f);
				if (me != null && !Life.busy(me)) { me.lookId = -1; Life.gesture(f, switch (r.nextInt(3)) { case 0 -> "lookup"; case 1 -> "shake"; default -> "point"; }, 24, -1); Life.face(f, me.r, "angry", 80); }
				if (r.nextInt(3) == 0) Life.particles(f, "minecraft:angry_villager", 1);
				continue;
			}
			float turn = r.nextFloat(-150, 150);
			if (!f.isOrderedToSit() && !f.isPassenger()) { f.setYRot(f.getYRot() + turn); f.setYHeadRot(f.getYRot()); f.setYBodyRot(f.getYRot()); }
			Life.S st = Life.STATES.get(f);
			if (st != null && !Life.busy(st)) { st.lookId = -1; Life.gesture(f, switch (r.nextInt(4)) { case 0 -> "lookup"; case 1 -> "shake"; case 2 -> "shiver"; default -> "hop"; }, 18, -1); Life.face(f, st.r, r.nextBoolean() ? "panic" : "worried", 60); }
			if (r.nextInt(2) == 0) Life.particles(f, "minecraft:splash", 4);
		}
		if (t == 20 || t == 90 || t == 150) {
			TamableAnimal f = l.get((t / 40) % l.size());
			var i = Crew.info(f);
			if (i != null) Words.say(p, f, Words.one(SAYS, i.key(), "g"), Chatter.Kind.ANSWER, "", "");
		}
	}

	/** back before they'd given up */
	private static void back(ServerPlayer p, At a) {
		a.gone = -1;
		for (UUID u : a.saw) if (p.level().getEntity(u) instanceof TamableAnimal f && f.isAlive()) { var i = Crew.info(f); if (i != null) { Bonds.of(p.getUUID(), i.key()).vanished = false; } }
		Bonds.touch();
		one(p, "b", "happy", "hop");
	}
}
