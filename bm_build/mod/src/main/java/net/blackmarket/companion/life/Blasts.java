package net.blackmarket.companion.life;

import net.blackmarket.companion.body.Crew;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.vehicle.minecart.MinecartTNT;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 3.7f: BLASTS. The owner: "I'd love if followers reacted TNT and creeper blasts." Lit TNT near you: one calls out, and those on their feet back off from it. When it goes (or a creeper does): they flinch - the stern
 * ones only glare at it - anyone asleep near it wakes, and when the dust's settled one has something to say; if it got you, it's you they talk to. Lines: data/bmcompanion/blasts.txt (read with Dangers').
 * The game's side: mixin/BlastMixin.
 */
public final class Blasts {
	private Blasts() {}

	private static final class At { int warned = -100000, last = -100000, due; String owed = ""; UUID spoke; }
	private static final Map<UUID, At> PLAYERS = new HashMap<>();
	private static At at(ServerPlayer p) { return PLAYERS.computeIfAbsent(p.getUUID(), u -> new At()); }
	static void stopping() { PLAYERS.clear(); }

	private static boolean ours(Entity e) { for (String t : e.entityTags()) if (t.startsWith("bm.")) return true; return false; }

	/** (the game: an explosion's done its work) */
	public static void went(ServerLevel l, Vec3 c, Entity src, float radius) {
		if (!Roster.ready() || radius < 2 || src != null && (ours(src) || !(src instanceof Creeper || src instanceof PrimedTnt || src instanceof MinecartTNT || src instanceof EndCrystal))) return;
		for (ServerPlayer p : l.players()) {
			if (p.isSpectator() || p.position().distanceToSqr(c) > 26 * 26) continue;
			At a = at(p);
			boolean chain = Life.now - a.last < 60;                                            // (a whole row of it going up: they flinch once, and speak when it's over)
			a.last = Life.now;
			if (!chain) for (TamableAnimal f : Crew.mine(p, 28)) {
				Life.S st = Life.STATES.get(f);
				double d = f.position().distanceTo(c);
				if (st == null || d > 24 || st.scene != null) continue;
				if (st.lying != 0) { if (d < 16) { Life.up(st); Life.end(st); st.noSleepUntil = Life.now + 1200; } else continue; }
				boolean stern = Modes.stern(f);
				Life.face(f, st.r, stern ? "angry" : d < 9 ? "panic" : "shock", 50);
				if (!Life.busy(st) && !f.isOrderedToSit()) Life.gesture(f, stern ? "lookup" : "flinch", stern ? 20 : 16, -1);
			}
			String k = p.hurtTime > 7 && p.isAlive() ? "bl.hurt" : src instanceof Creeper ? "bl.creep" : "bl.boom";
			if (!a.owed.equals("bl.hurt")) a.owed = k;
			a.due = Life.now + 28;
		}
	}

	/** (Life, each second, for each player) */
	static void tick(ServerPlayer p) {
		At a = at(p);
		if (!a.owed.isEmpty() && Life.now >= a.due) {
			if (Life.now > a.due + 160 || p.isDeadOrDying()) a.owed = "";
			else if (say(p, a, a.owed, a.owed.equals("bl.hurt") ? Chatter.Kind.ANSWER : Chatter.Kind.REACT)) a.owed = "";
		}
		if (Life.now - a.warned < 500 || p.isSpectator()) return;
		List<PrimedTnt> lit = p.level().getEntitiesOfClass(PrimedTnt.class, p.getBoundingBox().inflate(10), t -> t.isAlive() && t.getFuse() > 15 && !ours(t));
		if (lit.isEmpty()) return;
		PrimedTnt t = lit.get(0);
		if (!say(p, a, "bl.tnt", Chatter.Kind.URGENT)) return;
		a.warned = Life.now;
		for (TamableAnimal f : Crew.mine(p, 24)) {
			Life.S st = Life.STATES.get(f);
			if (st == null || !Life.free(st) || f.isOrderedToSit() || f.isPassenger() || st.lying != 0 || f.distanceTo(t) > 9) continue;
			Vec3 away = f.position().subtract(t.position()).multiply(1, 0, 1);
			away = away.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : away.normalize();
			Life.begin(st, "wander", 70); Life.go(st, f.position().add(away.scale(7)), 1.2, 1.15);
		}
	}

	/** one of them, not the one who spoke last time if there's another */
	private static boolean say(ServerPlayer p, At a, String k, Chatter.Kind kind) {
		TamableAnimal who = null; String line = null; int best = -1;
		for (TamableAnimal f : Crew.mine(p, 26)) {
			Life.S st = Life.STATES.get(f);
			if (st != null && (st.lying != 0 || st.scene != null)) continue;
			String s = Dangers.word(Crew.info(f).key(), k);
			if (s == null) continue;
			int n = Math.min(Heard.ago(Crew.info(f).key(), s), 240) + java.util.concurrent.ThreadLocalRandom.current().nextInt(60) - (f.getUUID().equals(a.spoke) ? 400 : 0) + 1000;
			if (n > best) { best = n; who = f; line = s; }
		}
		if (who == null) { a.owed = ""; return false; }
		boolean stern = Modes.stern(who);
		if (!Words.say(p, who, line, kind, stern ? "angry" : k.equals("bl.tnt") ? "panic" : k.equals("bl.hurt") ? "worried" : "surprised", k.equals("bl.hurt") ? "lean" : "")) return false;
		a.spoke = who.getUUID();
		return true;
	}
}
