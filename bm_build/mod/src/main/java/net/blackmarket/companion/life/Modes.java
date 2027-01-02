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

	/** 8.2b: Deliver remembered vanish reaction for Shadow / Elite Vorn / World's End upon re-summon. */
	static boolean sayRemembered(ServerPlayer p, TamableAnimal f, String key) {
		Bonds.Memo m = Bonds.peek(p.getUUID(), key);
		if (m == null || !m.vanished) return false;
		String line = modeLine(f, "m");
		if (line == null) return false;
		m.vanished = false;
		Bonds.touch();
		return speakSpecialOrCrew(p, f, line, "surprised", "tilt");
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
				StarMage.onGamemodeChange(p, g);
				Pipshark.onGamemodeChange(p, g);
				Chubby.onGamemodeChange(p, g);
				GentleCreeper.onGamemodeChange(p, g);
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

	/** 8.2b: Unique gamemode-change reactions for The Shadow (Dark & Purified), Elite Vorn, and World's End (Divine / Twilight / Dreadful), in both field and rooms! */
	private static final Map<String, Map<String, List<String>>> SPECIAL_SAYS = Map.of(
		"shadow_dark", Map.of(
			"c", List.of("(it tilts its head at your sudden stillness... nothing casts a shadow on you now.)", "(its pool ripples uneasily — you do not feel mortal anymore.)"),
			"f", List.of("(it stares straight up at where you float, its own shadow stretched thin below.)", "(it reaches one dark hand upward, trying to catch the edge of your heel.)"),
			"s", List.of("(its red eyes settle back on you. You have weight again.)", "(the ink at its feet calms as you return to the ground.)"),
			"g", List.of("(it freezes where you stood, searching the empty air with unblinking eyes.)", "(the shadow pool shudders — it cannot find what it is tethered to.)"),
			"m", List.of("(it lingers closer than before... checking that you are still really there.)")
		),
		"shadow_pure", Map.of(
			"c", List.of("(its soft light brightens in quiet wonder at the power around you.)", "(it watches you gently, unfazed — even light recognizes light.)"),
			"f", List.of("(it drifts a hair off the floor, tilting its head as you glide above.)", "(warm motes rise toward you as you float overhead.)"),
			"s", List.of("(it lowers its head in a calm nod as you walk beside it again.)", "(its halo hums softly now that your feet are back on the earth.)"),
			"g", List.of("(its halo dims slightly, drifting in slow circles where you vanished.)", "(it waits quietly in the empty spot where you stood, listening.)"),
			"m", List.of("(it glides warmly to your side, glad you stepped back into the light.)")
		),
		"vornsuit", Map.of(
			"c", List.of("BIOSCAN ALERT: Commander vitals read... INVINCIBLE?! Is this a Terran debug protocol?!", "Sensors overloaded! You just disabled all incoming damage! Teach me that trick!"),
			"f", List.of("Whoa—ZERO thrusters detected and you're STILL airborne?! Vorn physics does not approve!", "Telemetry check: Commander is defying gravity without a jump-pack. Logging anomaly!"),
			"s", List.of("Gravity and mortality restored! Standing by to cover you again, Commander.", "Back to standard combat parameters. Good — I actually have a job to do now!"),
			"g", List.of("TARGET LOST! Commander's bio-signature just dropped off radar completely!", "Hello?! Commander?! Did a rift swallow you?! Scanning... nothing!"),
			"m", List.of("Radar lock re-acquired! Don't phase out of reality without filing a flight plan, Commander!")
		),
		"worldsend_div", Map.of(
			"c", List.of("You walk untroubled by mortal bounds... almost as the First Architects did.", "Even the ticking slows when you step beyond harm's reach."),
			"f", List.of("You rise without wings or wind — a quiet miracle of your own making.", "The skies yield easily to you today, friend."),
			"s", List.of("You return to the fragile path. I shall walk beside you and guard every hour.", "Mortal again, and all the braver for it."),
			"g", List.of("Your thread slipped from the loom... Where have you stepped beyond sight?", "The hour tolls, yet you stand nowhere within it..."),
			"m", List.of("You stepped beyond the veil and returned. Even time held its breath.")
		),
		"worldsend_twi", Map.of(
			"c", List.of("Between law and whim, you have chosen whim. Curious.", "Untouchable for a moment... the balance tilts, yet holds."),
			"f", List.of("Neither earthbound nor starbound — drifting neatly between the two.", "Gravity remembers you, even if you choose to ignore it."),
			"s", List.of("Weight returns to your footsteps. The scales settle.", "Back among the ticking seconds. Good."),
			"g", List.of("One moment here, the next erased from the dial... unsettling.", "Even the eclipse cannot find where you went."),
			"m", List.of("You slipped between two ticks of the clock last time. Welcome back.")
		),
		"worldsend_drd", Map.of(
			"c", List.of("Hmph. Playing at godhood? Even borrowed eternity ends eventually.", "A hollow shield of pure authority... how terribly convenient."),
			"f", List.of("Hovering above the dirt like a petty deity. Do come down before the sky notices.", "Floating without consequence... you make the Dread look almost modest."),
			"s", List.of("Aha — vulnerability returns! Now the hours taste sharp again.", "Back in the fray where blades actually mean something."),
			"g", List.of("Vanished?! Cowardice, or a trick of the void?! Show yourself!", "The clock strikes empty air... infuriating!"),
			"m", List.of("Do not disappear like a phantom again. I dislike waiting on empty seconds.")
		)
	);

	private static String specialKey(TamableAnimal f) {
		if (f instanceof net.minecraft.world.entity.animal.wolf.Wolf w) {
			if (f.entityTags().contains(OwnShadow.PET) || f.entityTags().contains("bm.zqown")) {
				return OwnShadow.pure(w) ? "shadow_pure" : "shadow_dark";
			}
			if (f.entityTags().contains("bm.velown")) return "vornsuit";
			if (f.entityTags().contains(WorldEnd.HOST_TAG)) {
				int asp = WorldEnd.activeAspect(w);
				return asp == 3 ? "worldsend_drd" : asp == 2 ? "worldsend_twi" : "worldsend_div";
			}
		}
		return null;
	}

	private static String modeLine(TamableAnimal f, String k) {
		String sk = specialKey(f);
		if (sk != null) {
			List<String> pool = SPECIAL_SAYS.getOrDefault(sk, Map.of()).get(k);
			if (pool != null && !pool.isEmpty()) return pool.get(ThreadLocalRandom.current().nextInt(pool.size()));
		}
		var i = Crew.info(f);
		return i == null ? null : Words.one(SAYS, i.key(), k);
	}

	private static boolean speakSpecialOrCrew(ServerPlayer p, TamableAnimal f, String line, String face, String move) {
		if (line == null || line.isEmpty()) return false;
		if (f.entityTags().contains("bm.velown")) {
			String name = f.getCustomName() != null ? f.getCustomName().getString() : "Vorn Suit";
			return Speech.say(f, "vornsuit", name, 0x5CFF70, line, p, Chatter.Kind.ANSWER);
		}
		if (f.entityTags().contains(WorldEnd.HOST_TAG)) {
			int col = f instanceof net.minecraft.world.entity.animal.wolf.Wolf w && WorldEnd.activeAspect(w) == 3 ? 0xFF3A5C : WorldEnd.COLOR;
			return Speech.say(f, WorldEnd.KEY, "World's End", col, line, p, Chatter.Kind.ANSWER);
		}
		return Words.say(p, f, line, Chatter.Kind.ANSWER, face, move);
	}

	private static List<TamableAnimal> with(ServerPlayer p, double r) {
		List<TamableAnimal> l = new ArrayList<>(Crew.mine(p, r));
		l.removeIf(f -> f.entityTags().contains("bm.ffpet") || Trance.active(f));
		if (OwnElite.body(p) instanceof TamableAnimal vo && vo.level() == p.level() && vo.distanceTo(p) < r && !l.contains(vo)) l.add(vo);
		for (Rooms.Live x : Rooms.LIVE.values()) if (x.host != null && x.host.isAlive() && Rooms.yours(p, x.host) && !Trance.active(x.host) && x.host.level() == p.level() && x.host.distanceTo(p) < Math.min(r, 18) && !l.contains(x.host) && !asleep(x.host) && (x.scan != null && x.scan.cells.contains(p.blockPosition()) || x.host.hasLineOfSight(p))) l.add(x.host);
		return l;
	}
	/** (3.7x, the owner: "Add those same reactions to followers at home". Emma's Wraithfire is Chase's, and only ever for one who's out with you) */
	private static boolean asleep(TamableAnimal f) { return Life.STATES.get(f) instanceof Life.S st && st.lying != 0; }
	private static Rooms.Live home(TamableAnimal f) { for (Rooms.Live x : Rooms.LIVE.values()) if (x.host == f) return x; return null; }

	private static boolean one(ServerPlayer p, String k, String face, String move) {
		List<TamableAnimal> l = with(p, 24);
		l.removeIf(f -> modeLine(f, k) == null || Life.STATES.get(f) != null && Life.STATES.get(f).lying != 0);
		if (l.isEmpty()) return false;
		TamableAnimal f = l.get(ThreadLocalRandom.current().nextInt(l.size()));
		return speakSpecialOrCrew(p, f, modeLine(f, k), face, move);
	}

	/** 3.7e, the owner: "Some of the more intimidating followers (like Tullius, KillerWatt, Democratus, etc) shudder and cry when the player goes into spectator. I want them to react, still. But not appear
	 *  frightened. Frustrated or annoyed would work better." */
	private static final java.util.Set<String> STERN = java.util.Set.of("tul", "kw", "demo", "apo", "omega", "sovereign", "vexis", "celi", "leo", "count", "eggbert", "batty", "knight", "stalker", "ratking", "emerson", "steve", "shadow", "vornsuit", "worldsend");
	static boolean stern(TamableAnimal f) {
		if (f instanceof net.minecraft.world.entity.animal.wolf.Wolf w) {
			if (f.entityTags().contains(OwnShadow.PET) || f.entityTags().contains("bm.zqown")) return !OwnShadow.pure(w);
			if (f.entityTags().contains(WorldEnd.HOST_TAG)) return WorldEnd.activeAspect(w) == 3;
			if (f.entityTags().contains("bm.velown")) return true;
		}
		var i = Crew.info(f);
		return i != null && STERN.contains(i.key());
	}

	private static void vanish(ServerPlayer p, At a) {
		a.saw.clear(); a.gone = -1;
		for (TamableAnimal f : with(p, 24)) {
			a.saw.add(f.getUUID());
			var i = Crew.info(f);
			String bk = i != null ? i.key() : (f.entityTags().contains("bm.velown") ? "vornsuit" : null);
			if (bk != null && modeLine(f, "m") != null) { Bonds.of(p.getUUID(), bk).vanished = true; Bonds.touch(); }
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
				if (home(f) != null) { if (Life.STATES.get(f) instanceof Life.S st) { Life.gesture(f, stern(f) ? "shake" : "shrug", 30, -1); Life.face(f, st.r, stern(f) ? "serious" : "sad", 100); } continue; }      // (it's home already)
				if (f.entityTags().contains("bm.velown")) { OwnElite.dismiss(p); continue; }
				var i = Crew.info(f);
				if (i == null) continue;
				if (i.key().equals("shadow")) { OwnShadow.dismiss(p); continue; }
				if (i.key().equals("chaos")) { ChaosGem.dismissAllFor(p); continue; }
				if (i.key().equals("worldsend")) { WorldEnd.dismissAllFor(p); continue; }
				if (i.key().equals(CeruleanMaw.KEY)) { CeruleanMaw.dismissAllFor(p); continue; }
				if (i.key().equals(StarMage.KEY)) { StarMage.dismissAllFor(p); continue; }
				if (i.key().equals(Pipshark.KEY)) { Pipshark.dismissAllFor(p); continue; }
				if (i.key().equals(Chubby.KEY)) { Chubby.dismissAllFor(p); continue; }
				if (i.key().equals(GentleCreeper.KEY)) { GentleCreeper.dismissAllFor(p); continue; }
			if (MythicPack.BY_KEY.containsKey(i.key())) { MythicPack.dismissFor(p, i.key()); continue; }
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
			speakSpecialOrCrew(p, f, modeLine(f, "g"), "", "");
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
