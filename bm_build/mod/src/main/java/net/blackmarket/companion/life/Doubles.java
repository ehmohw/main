package net.blackmarket.companion.life;

import net.blackmarket.companion.Followers;
import net.blackmarket.companion.body.Crew;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TamableAnimal;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 3.6i: THEIR DOUBLES. The owner: "Give followers ability to recognize other character's duplicate followers. For example, one Emma meeting another player's
 * Emma. Or Emma seeing a passive Emma on an item frame and being confused." Yours sees the other: they turn to each other, it speaks, the other one answers -
 * and somebody else with you may remark that there are two. One at a frame doesn't answer, which is what's odd about it. Lines: mirror.txt, t.*
 */
final class Doubles {
	private Doubles() {}

	private record Owed(int at, UUID player, TamableAnimal who, Entity look, String line, String face, String move) {}
	private static final Map<String, Integer> LAST = new HashMap<>();
	private static final List<Owed> OWED = new ArrayList<>();
	static void stopping() { LAST.clear(); OWED.clear(); }

	private static void look(TamableAnimal a, Entity b) { a.getLookControl().setLookAt(b, 40, 40); Life.S st = Life.STATES.get(a); if (st != null) { st.lookId = b.getId(); st.lookUntil = Life.now + 90; } }

	/** (Life, once a second) */
	static void tick(ServerLevel level, ServerPlayer p, List<Life.S> crew, boolean fight) {
		for (var it = OWED.iterator(); it.hasNext(); ) {
			Owed o = it.next();
			if (!o.player.equals(p.getUUID()) || Life.now < o.at) continue;
			it.remove();
			if (o.who.isAlive() && o.look.isAlive() && o.who.level() == level && o.who.distanceTo(o.look) < 16) { look(o.who, o.look); Words.say(p, o.who, o.line, Chatter.Kind.ANSWER, o.face, o.move); }
		}
		if (fight || !Chatter.still(p) || Chatter.hushed(p)) return;
		for (Life.S st : crew) {
			if (st.lying != 0 || st.scene != null || st.f.distanceTo(p) > 20) continue;
			for (TamableAnimal o : level.getEntitiesOfClass(TamableAnimal.class, st.f.getBoundingBox().inflate(9), x -> x != st.f && x.isAlive() && Followers.isPackFollower(x))) {
				var i = Crew.info(o);
				if (i == null || !i.key().equals(st.r.key) || !st.f.hasLineOfSight(o)) continue;
				boolean framed = o.entityTags().contains("bm.ffpet");
				if (!framed && (o.getOwner() == p || !(o.getOwner() instanceof ServerPlayer))) continue;                    // (your own second one is Crew's and OneOfEach's business)
				String pair = framed ? p.getUUID() + "/" + st.r.key : st.f.getUUID().compareTo(o.getUUID()) < 0 ? st.f.getUUID() + "/" + o.getUUID() : o.getUUID() + "/" + st.f.getUUID();
				if (Life.now - LAST.getOrDefault(pair, -100000) < 12000) continue;
				String s = Dangers.word(st.r.key, framed ? "t.frame" : "t.meet");
				if (s == null || !Words.say(p, st.f, s, Chatter.Kind.ANSWER, "surprised", framed ? "tilt" : "wave")) return;
				LAST.put(pair, Life.now);
				look(st.f, o);
				int then = Life.now + Chatter.ticks(s) + 8;
				if (framed) return;
				look(o, st.f);
				String re = Dangers.word(st.r.key, "t.re");
				if (re != null) { OWED.add(new Owed(then, o.getOwner().getUUID(), o, st.f, re, "happy", "wave")); then += Chatter.ticks(re) + 8; }
				List<Life.S> rest = new ArrayList<>();
				for (Life.S c : crew) if (c != st && c.lying == 0 && c.f.distanceTo(st.f) < 14 && Dangers.has(c.r.key, "t.two")) rest.add(c);
				Life.S c = Life.pick(rest);
				if (c != null && Life.chance(0.7)) OWED.add(new Owed(then, p.getUUID(), c.f, o, Dangers.word(c.r.key, "t.two").replace("{other}", Ties.name(st.r.key)), "surprised", "tilt"));
				return;
			}
		}
	}
}
