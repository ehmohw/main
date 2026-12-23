package net.blackmarket.companion.life;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * FIGHTING SIDE BY SIDE. A friend already comes to whoever's hurt (Hearts.hurt); now they say so. Whoever sees it shouts when there's something coming up behind you (not creepers: those have their own warnings), and goes for it. And afterwards, once it's quiet, two of them
 * go over how it went: well done, or what was THAT. Words: ties.txt (tm.*).
 */
final class Team {
	private Team() {}

	private static final class War { boolean on; int since, last, behind = -100000, said = -100000, talked = -100000; String by, whom; }
	private static final Map<UUID, War> WARS = new HashMap<>();
	static void stopping() { WARS.clear(); }

	/** (Hearts.hurt) o's beside st, who was hurt */
	static void covered(ServerPlayer p, Life.S st, Life.S o) {
		War w = WARS.computeIfAbsent(p.getUUID(), u -> new War());
		w.by = o.r.key; w.whom = st.r.key;
		if (Life.now - w.said > 900 && st.f.getHealth() < st.f.getMaxHealth() * 0.7f && Words.say(p, o.f, Ties.word(o.r.key, "tm.cover", st.r.key), Chatter.Kind.REACT, "serious", "")) w.said = Life.now;
	}

	/** (Life, each half second) */
	static void tick(ServerPlayer p, List<Life.S> crew, boolean fight) {
		War w = WARS.computeIfAbsent(p.getUUID(), u -> new War());
		if (fight) {
			if (!w.on) { w.on = true; w.since = Life.now; }
			w.last = Life.now;
			if (Life.now - w.behind > 900) behind(p, crew, w);
			return;
		}
		if (!w.on || Life.now - w.last < 90) return;
		boolean real = w.last - w.since > 120;
		w.on = false;
		String by = w.by, whom = w.whom; w.by = w.whom = null;
		if (real && Life.now - w.talked > 4800 && !Chatter.hushed(p)) Duo.later(60, () -> { if (after(p, by, whom)) w.talked = Life.now; });
	}

	private static void behind(ServerPlayer p, List<Life.S> crew, War w) {
		Vec3 look = p.getLookAngle().multiply(1, 0, 1).normalize();
		LivingEntity worst = null; double bd = 49;
		for (Mob e : p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(7, 3, 7), x -> x instanceof Enemy && !(x instanceof Creeper) && x.isAlive() && x.getTarget() == p && Foes.caught(x, p))) {
			Vec3 d = e.position().subtract(p.position()).multiply(1, 0, 1); double q = d.lengthSqr();
			if (q < bd && q > 1 && d.normalize().dot(look) < -0.35) { bd = q; worst = e; }
		}
		if (worst == null) return;
		Life.S st = null; double sd = 1e9;
		for (Life.S o : crew) { double d = o.f.distanceTo(p); if (o.lying == 0 && o.scene == null && d < sd && d < 14 && o.f.hasLineOfSight(worst) && Dangers.has(o.r.key, "tm.behind")) { sd = d; st = o; } }
		if (st == null || !Words.say(p, st.f, Dangers.word(st.r.key, "tm.behind"), Chatter.Kind.URGENT, "angry", "point")) return;
		w.behind = Life.now;
		st.lookId = worst.getId(); st.lookUntil = Life.now + 40;
		if (!st.f.isOrderedToSit() && ChaosGem.score(Life.server, st.f, "bm.fmode") != 2) st.f.setTarget(worst);
	}

	/** how it went */
	private static boolean after(ServerPlayer p, String by, String whom) {
		List<Life.S> crew = Life.crew(p); crew.removeIf(s -> s.f.distanceTo(p) > 20 || !Duo.able(s) || !Hearts.known(s.r.key));
		if (crew.size() < 2 || !Chatter.quiet(p)) return false;
		Life.S a = null, b = null;
		for (Life.S s : crew) { if (s.r.key.equals(whom)) a = s; if (s.r.key.equals(by)) b = s; }
		boolean good = a != null && b != null;                                                    // (whoever was looked after says thank you)
		UUID id = p.getUUID();
		if (!good) {
			java.util.Collections.shuffle(crew); a = crew.get(0); b = crew.get(1);
			if (Ties.out(id, a.r.key, b.r.key)) return false;
			good = Life.chance(Ties.fond(id, a.r.key, b.r.key) >= Hearts.FRIENDS ? 0.65 : 0.4);
		}
		final Life.S x = a, y = b; final boolean g = good;
		String back = g ? Hearts.line(y.r.key, "re", "other", x.r.name) : null;
		return Duo.start(p, x, y, Ties.word(x.r.key, g ? "tm.good" : "tm.gripe", y.r.key), back, g ? "happy" : "angry", g ? "nod" : "point", () -> { if (g) Ties.closer(id, x, y, 5); else Ties.sour(id, x.r.key, y.r.key, 7); });
	}
	/** (/bmcompanion town) */
	static boolean now(ServerPlayer p) { return after(p, null, null); }
}
