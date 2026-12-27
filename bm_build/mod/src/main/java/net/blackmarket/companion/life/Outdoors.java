package net.blackmarket.companion.life;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 3.6l: THE COLD, THE HEAT, AND THE SEASIDE. The owner: "temperature related biome reactions ... Emma may shiver in the cold, while Celi enjoys it. Leo may sweat in
 * the heat, but Ashur enjoys it. On beaches - followers may kick back and relax. Bender, if out, may steal a shoe ... resulting in a funny chase scene."
 *   CLIMATE  one says how it feels, and somebody who feels the other way answers; after that they only show it, now and then: a shiver, a drip, a skip.
 *   SHORE    stay about one spot on a beach by day, and each settles to its own idea of an afternoon: a castle, a paddle, a snooze, a stroll, a watch kept.
 *   CAPER    Bender, and one boot; its owner after him, round and round you. Get in his way, or let him tire.
 * How each feels is tastes.txt, the words are outdoors.txt.
 */
final class Outdoors {
	private Outdoors() {}

	private static final class At {
		String climate = ""; int said = -100000, second = -1; UUID first; final Map<String, Integer> last = new HashMap<>();
		boolean shore; int shoreSince, words, nextWord;
		final List<Props.Prop> castle = new ArrayList<>(); int castleGoes = -1, castleAt;
		Life.S dog, owner; Barefoot.Pair pair; int stage, since, turn, capered = -100000; double angle;   // [feet] was: Life.S dog, owner; int stage, since, turn, capered = -100000; double angle;
	}
	private static final Map<UUID, At> PLAYERS = new HashMap<>();
	static void stopping() { for (At a : PLAYERS.values()) for (Props.Prop c : a.castle) c.discard(); PLAYERS.clear(); }

	private static Life.S one(ServerPlayer p, List<Life.S> crew, java.util.function.Predicate<Life.S> ok) {
		List<Life.S> l = new ArrayList<>();
		for (Life.S st : crew) if (st.lying == 0 && st.scene == null && st.f.distanceTo(p) < 16 && Tastes.of(st.r.key) != null && ok.test(st)) l.add(st);
		return Life.pick(l);
	}

	/** (each second, whoever's about) the owner: "the sand castle emma made in the sand wont go away": only somebody still with followers out, and off the beach, ever had the tide come in. Now it's had three minutes since the last of it was built, or you've gone */
	static void tide(net.minecraft.server.MinecraftServer s) {
		for (var e : PLAYERS.entrySet()) {
			At a = e.getValue();
			if (a.castle.isEmpty()) continue;
			ServerPlayer p = s.getPlayerList().getPlayer(e.getKey());
			Vec3 at = a.castle.get(0).from;
			if (p != null && Life.now - a.castleAt < 3600 && (a.castleGoes < 0 || Life.now <= a.castleGoes) && a.castle.get(0).e != null && p.level() == a.castle.get(0).e.level() && p.position().distanceTo(at) < 48) continue;
			for (Props.Prop c : a.castle) c.discard();
			a.castle.clear(); a.castleGoes = -1;
		}
	}

	/** (Life, once a second) */
	static void tick(ServerLevel level, ServerPlayer p, Life.P pp, List<Life.S> crew, boolean fight) {
		At a = PLAYERS.computeIfAbsent(p.getUUID(), u -> new At());
		climate(level, p, a, crew, fight);
		shore(level, p, pp, a, crew, fight);
	}

	// ------------------------------------------------------------------------------------------------------------------- how it feels
	private static String weather(ServerLevel level, ServerPlayer p) {
		BlockPos at = p.blockPosition();
		var bio = level.getBiome(at).value();
		boolean open = level.canSeeSky(at.above());
		if (p.getTicksFrozen() > 0 || open && bio.coldEnoughToSnow(at, level.getSeaLevel())) return "cold";
		if (level.dimension() == Level.NETHER) return "hot";
		return open && !level.isRaining() && !level.isDarkOutside() && bio.getBaseTemperature() >= 1.5f && level.dimension() == Level.OVERWORLD ? "hot" : "";
	}

	private static String feels(Life.S st, String w) { Tastes.Taste t = Tastes.of(st.r.key); return t == null ? "fine" : w.equals("cold") ? t.cold() : t.hot(); }

	private static void climate(ServerLevel level, ServerPlayer p, At a, List<Life.S> crew, boolean fight) {
		String w = weather(level, p);
		if (!w.equals(a.climate)) { a.climate = w; a.second = -1; }
		if (w.isEmpty() || fight || crew.isEmpty()) return;
		if (a.second > 0 && Life.now >= a.second) {                                    // (somebody who doesn't see it that way)
			a.second = -1;
			Life.S was = null;
			for (Life.S st : crew) if (st.f.getUUID().equals(a.first)) was = st;
			String felt = was == null ? "" : feels(was, w);
			Life.S st = one(p, crew, s -> !s.f.getUUID().equals(a.first) && !feels(s, w).equals(felt));
			if (st != null) speak(p, st, w);
		}
		if (Life.now - a.last.getOrDefault(w, -100000) > 12000 && Chatter.open(p, Chatter.Kind.REACT)) {
			Life.S st = one(p, crew, s -> !feels(s, w).equals("fine"));
			if (st == null) st = one(p, crew, s -> true);
			if (st != null && speak(p, st, w)) { a.last.put(w, Life.now); a.first = st.f.getUUID(); a.second = crew.size() > 1 ? Life.now + 150 : -1; }
			return;
		}
		if (ThreadLocalRandom.current().nextInt(14) != 0) return;
		Life.S st = one(p, crew, s -> !feels(s, w).equals("fine") && !Life.busy(s) && Life.now >= s.gestureEnds && (s.act.isEmpty() || s.act.equals("wander")));
		if (st != null) show(st, w);
	}

	private static boolean speak(ServerPlayer p, Life.S st, String w) {
		String f = feels(st, w);
		if (!Words.say(p, st.f, Dangers.word(st.r.key, "c." + w), Chatter.Kind.REACT, f.equals("like") ? "happy" : f.equals("hate") ? "worried" : "smile", "")) return false;
		show(st, w);
		return true;
	}

	/** a shiver, a drip, or a skip for joy */
	private static void show(Life.S st, String w) {
		String f = feels(st, w);
		boolean still = !Life.busy(st);
		if (f.equals("like")) { if (still) Life.gesture(st.f, ThreadLocalRandom.current().nextBoolean() ? "hop" : "spin", 20, -1); return; }
		if (!f.equals("hate")) return;
		if (still) Life.gesture(st.f, w.equals("cold") ? "shiver" : "headdown", 60, -1);
		Life.particles(st.f, w.equals("cold") ? "minecraft:snowflake" : "minecraft:falling_water", w.equals("cold") ? 5 : 3);
	}

	// ------------------------------------------------------------------------------------------------------------------- the seaside
	private static boolean beach(ServerLevel level, BlockPos at) { return level.getBiome(at).unwrapKey().map(k -> k.identifier().getPath()).orElse("").contains("beach") || FootSteps.cozyBiome(level, at); }   // [feet] was: private static boolean beach(ServerLevel level, BlockPos at) { return level.getBiome(at).unwrapKey().map(k -> k.identifier().getPath()).orElse("").contains("beach"); }

	private static void shore(ServerLevel level, ServerPlayer p, Life.P pp, At a, List<Life.S> crew, boolean fight) {
		if (a.castleGoes > 0 && Life.now > a.castleGoes) { for (Props.Prop c : a.castle) c.discard(); a.castle.clear(); a.castleGoes = -1; }      // (the tide's had it)
		boolean on = !fight && !pp.sleeping && !level.isRaining() && !level.isDarkOutside() && !Chatter.hushed(p)
			&& level.dimension() == Level.OVERWORLD && beach(level, p.blockPosition()) && !level.getBiome(p.blockPosition()).value().coldEnoughToSnow(p.blockPosition(), level.getSeaLevel());
		// (the owner: "Emma can suddenly jerk up if she's lounging at the beach": you'd only to walk a few steps and it was all over. It takes your stopping somewhere to start it; after that you can wander about among them)
		if (on && (pp.spot == null || Life.now - pp.spotSince <= 160)) { boolean by = false; if (a.shore) for (Life.S st : crew) by |= st.act.equals("shore") && st.f.distanceTo(p) < 11.5; on = by; }
		if (!on) {
			Barefoot.leaving(p, crew, fight);   // [feet]
			if (a.shore) { a.shore = false; for (Life.S st : crew) if (st.act.equals("shore")) Life.end(st); if (!a.castle.isEmpty()) a.castleGoes = Life.now + 1200; }
			return;
		}
		if (!a.shore) { a.shore = true; a.shoreSince = Life.now; a.words = 0; a.nextWord = Life.now + 60; }
		var rng = ThreadLocalRandom.current();
		for (Life.S st : crew) {
			Tastes.Taste t = Tastes.of(st.r.key);
			if (t == null) continue;
			String how = t.shore();
			if (Barefoot.busy(st.f)) continue;   // [feet]
			if (st.act.equals("shore") && Barefoot.wading(level, p, st, () -> edge(level, p.position()))) continue;   // [feet]
			if (!st.act.equals("shore")) {
				if (!Life.free(st) || Life.now - a.shoreSince < 40 || rng.nextInt(4) != 0) continue;
				Vec3 to = !Barefoot.wants(st) && (how.equals("splash") || how.equals("stroll")) ? edge(level, p.position()) : sand(level, p.position(), crew);   // [feet] was: Vec3 to = how.equals("splash") || how.equals("stroll") ? edge(level, p.position()) : sand(level, p.position(), crew);
				Vec3 towel = Barefoot.wants(st) ? Towels.pick(level, p, crew, st) : null;   // [feet]
				if (towel != null) to = towel;   // [feet]
				if (to == null) continue;
				Life.begin(st, "shore", 0);
				Life.go(st, to, 0.5, 0.65);
				if (towel != null) st.moveDist = 0.3;   // [feet]
				continue;
			}
			if (st.f.distanceTo(p) > 16) { Life.end(st); continue; }
			if (!st.arrived) { if (++st.stage > 400) Life.end(st); continue; }
			if (st.stage < 1000 && Barefoot.wants(st) && Towels.at(st.f) == null && Towels.pick(level, p, crew, st) instanceof Vec3 one) { Life.go(st, one, 0.3, 0.65); st.stage++; continue; }   // [feet]
			if (st.stage < 1000 && Barefoot.wants(st)) { toSea(level, st); if (Barefoot.beach(level, p, st)) continue; }   // [feet]
			if (st.stage < 1000) { st.stage = 1000; if (!how.equals("splash") && !how.equals("stroll")) toSea(level, st); settle(level, p, a, st, how); continue; }
			st.stage++;
			int k = st.stage - 1000;
			switch (how) {
				case "splash" -> {
					if (k % 3 == 0) { Life.gesture(st.f, rng.nextInt(3) == 0 ? "spin" : "hop", 18, -1); Life.particles(st.f, "minecraft:splash", 14); Life.at(st.f, "playsound minecraft:entity.generic.splash neutral @a[distance=..14] ~ ~ ~ 0.25 1.5"); }
					if (k % 9 == 8) again(level, p, st, true);
				}
				case "stroll" -> { if (k % 5 == 4) again(level, p, st, true); }
				case "dig" -> {
					if (k % 2 == 0) { if (!Life.busy(st)) Life.gesture(st.f, st.r.animal() ? "pounce" : "scribble", 24, -1); sandy(st, 12); }
					if (k % 20 == 19) again(level, p, st, false);
				}
				case "castle" -> { if (k % 5 == 0) { if (!Life.busy(st)) Life.gesture(st.f, "scribble", 40, -1); sandy(st, 6); if (k % 10 == 0) build(level, a, st); } }
				case "dance" -> { if (k % 12 == 0) { Life.gesture(st.f, Reactions.danceStyle(st.r.key), 260, -1); Life.particles(st.f, "minecraft:note", 2); } }
				case "guard" -> { if (k == 25) Life.gesture(st.f, "sit", 6000, -1); }                  // (nothing's coming. He sits down, eventually)
				default -> {}
			}
		}
		if (a.words < 5 && Life.now >= a.nextWord && Chatter.open(p, Chatter.Kind.REACT)) {
			Life.S st = one(p, crew, s -> s.act.equals("shore") && s.stage >= 1000);
			if (st != null && Words.say(p, st.f, Dangers.word(st.r.key, "c.shore"), Chatter.Kind.REACT, "happy", "")) { a.words++; a.nextWord = Life.now + 500 + rng.nextInt(600); if (a.words == 1) Hearts.feel(st, 6); }
		}   // [feet]
		if (a.dog == null && Life.now - a.capered > 6000 && rng.nextInt(12) == 0 && Barefoot.lying(p, crew) instanceof Barefoot.Pair shoes && one(p, crew, s -> s.r.key.equals("bender") && !Life.busy(s)) instanceof Life.S dog) {   // [feet]
			Life.end(dog);   // [feet]
			a.dog = dog; a.owner = shoes.st; a.pair = shoes; a.stage = 0; a.since = Life.now; a.capered = Life.now;   // [feet]
			Life.begin(dog, "caper", 0); Life.go(dog, shoes.at, 0.9, 1.1);                          // (round the side, as if he were only passing)   // [feet]
		}
		if (a.dog == null && Life.now - a.shoreSince > 600 && Life.now - a.capered > 18000 && rng.nextInt(30) == 0) caper(p, a, crew);
	}

	private static void settle(ServerLevel level, ServerPlayer p, At a, Life.S st, String how) {
		switch (how) {
			case "sit", "castle" -> Life.gesture(st.f, "sit", 6000, -1);
			case "nap" -> Life.lie(st, 2);
			case "guard" -> Life.gesture(st.f, "lookup", 60, -1);
			default -> {}
		}
	}

	private static void sandy(Life.S st, int n) { Life.at(st.f, "particle minecraft:block{block_state:\"minecraft:sand\"} ~ ~0.1 ~ 0.3 0.1 0.3 0.05 " + n); Life.at(st.f, "playsound minecraft:block.sand.hit neutral @a[distance=..10] ~ ~ ~ 0.4 1.2"); }

	private static void again(ServerLevel level, ServerPlayer p, Life.S st, boolean edge) {
		Vec3 to = edge ? edge(level, p.position()) : Idle.near(level, p.position(), 2.5, 7);
		if (to != null) { Life.go(st, to, 0.5, 0.55); st.arrived = false; st.stage = 1; }
	}

	/** one more bit of a castle in front of it (seven, and it's done) */
	private static void build(ServerLevel level, At a, Life.S st) {
		int n = a.castle.size();
		if (n >= 7) return;
		Vec3 f = Vec3.directionFromRotation(0, st.f.getYRot()), c = n == 0 ? st.f.position().add(f.scale(1.3)) : a.castle.get(0).from;
		double[][] at = { { 0, 0.17, 0, 0.9, 0.35 }, { 0.32, 0.3, 0.32, 0.3, 0.55 }, { -0.32, 0.3, 0.32, 0.3, 0.55 }, { 0.32, 0.3, -0.32, 0.3, 0.55 }, { -0.32, 0.3, -0.32, 0.3, 0.55 }, { 0, 0.5, 0, 0.4, 0.5 }, { 0, 0.86, 0, 0.3, 0.3 } };
		double[] q = at[n];
		var d = Props.spawn(level, c, String.format(java.util.Locale.ROOT, "item:{id:\"minecraft:%s\"},item_display:\"none\",transformation:{translation:[%.2ff,%.2ff,%.2ff],left_rotation:[0f,0f,0f,1f],scale:[%.2ff,%.2ff,%.2ff],right_rotation:[0f,0f,0f,1f]}",
			n == 6 ? "nautilus_shell" : n == 0 ? "sand" : "sandstone", q[0], q[1], q[2], q[3], q[4], q[3]));
		if (d == null) return;
		Props.Prop pr = new Props.Prop();
		pr.e = d; pr.from = c;
		Props.ALL.add(pr); a.castle.add(pr);
		a.castleGoes = -1; a.castleAt = Life.now;
	}

	/** facing the water */
	private static void toSea(ServerLevel level, Life.S st) {
		BlockPos c = st.f.blockPosition(), best = null; double bd = 1e9;
		for (BlockPos b : BlockPos.betweenClosed(c.offset(-12, -3, -12), c.offset(12, 1, 12))) if (b.distSqr(c) < bd && level.getFluidState(b).is(FluidTags.WATER)) { bd = b.distSqr(c); best = b.immutable(); }
		if (best == null) return;
		float yaw = (float) Math.toDegrees(Math.atan2(-(best.getX() - c.getX()), best.getZ() - c.getZ()));
		st.f.setYRot(yaw); st.f.setYBodyRot(yaw); st.f.setYHeadRot(yaw);
	}

	private static Vec3 sand(ServerLevel level, Vec3 c, List<Life.S> crew) {
		for (int i = 0; i < 10; i++) {
			Vec3 v = Idle.near(level, c, 2, 6);
			if (v == null || !level.getBlockState(BlockPos.containing(v).below()).is(net.minecraft.tags.BlockTags.SAND)) continue;
			boolean near = false;
			for (Life.S o : crew) if (o.act.equals("shore") && (o.moveTo != null ? o.moveTo : o.f.position()).distanceToSqr(v) < 1.7 * 1.7) near = true;
			if (!near) return v;
		}
		return null;
	}

	/** a dry place right at the water */
	private static Vec3 edge(ServerLevel level, Vec3 c) {
		for (int i = 0; i < 24; i++) {
			Vec3 v = Idle.near(level, c, 2, 9);
			if (v == null) continue;
			BlockPos b = BlockPos.containing(v);
			for (Direction d : Direction.Plane.HORIZONTAL) if (level.getFluidState(b.relative(d)).is(FluidTags.WATER) || level.getFluidState(b.relative(d).below()).is(FluidTags.WATER)) return v;
		}
		return null;
	}

	// ------------------------------------------------------------------------------------------------------------------- the boot
	private static void caper(ServerPlayer p, At a, List<Life.S> crew) {
		Life.S dog = one(p, crew, s -> s.r.key.equals("bender") && !Life.busy(s));
		if (dog == null) return;
		Life.S who = one(p, crew, s -> s != dog && !Life.busy(s) && !Barefoot.off(s.f) && Dangers.has(s.r.key, "c.boot") && s.f.distanceTo(dog.f) < 14);   // [feet] was: Life.S who = one(p, crew, s -> s != dog && !Life.busy(s) && Dangers.has(s.r.key, "c.boot") && s.f.distanceTo(dog.f) < 14);
		if (who == null) return;
		Life.end(dog); Life.end(who);
		a.dog = dog; a.owner = who; a.pair = null; a.stage = 0; a.since = Life.now; a.capered = Life.now;   // [feet] was: a.dog = dog; a.owner = who; a.stage = 0; a.since = Life.now; a.capered = Life.now;
		Life.begin(dog, "caper", 0); Life.begin(who, "caper", 0);
		Life.go(dog, who.f, 1.3, 1.15);
	}

	/** (Life, every tick) */
	static void run(ServerPlayer p, boolean fight) {
		At a = PLAYERS.get(p.getUUID());
		if (a == null || a.dog == null) return;
		Life.S d = a.dog, w = a.owner;
		if (fight || !d.f.isAlive() || !w.f.isAlive() || !d.act.equals("caper") || !(a.pair != null && a.stage == 0) && !w.act.equals("caper") || a.pair != null && !Barefoot.still(a.pair) || d.f.level() != p.level() || d.f.distanceTo(p) > 30) { over(a); return; }   // [feet] was: if (fight || !d.f.isAlive() || !w.f.isAlive() || !d.act.equals("caper") || !w.act.equals("caper") || d.f.level() != p.level() || d.f.distanceTo(p) > 30) { over(a); return; }
		int t = Life.now - a.since;
		switch (a.stage) {
			case 0 -> {
				if (a.pair != null ? d.f.position().distanceTo(a.pair.at) > 1.3 && t < 120 : d.f.distanceTo(w.f) > 1.9 && t < 100) return;   // [feet] was: if (d.f.distanceTo(w.f) > 1.9 && t < 100) return;
				if (a.pair != null) {   // [feet]
					if (Life.busy(w)) { over(a); return; }   // [feet]
					Barefoot.grab(a.pair, d.f); Life.end(w); Life.begin(w, "caper", 0);   // [feet]
				}   // [feet]
				a.stage = 1; a.since = Life.now; a.turn = 0; a.angle = Math.atan2(d.f.getZ() - p.getZ(), d.f.getX() - p.getX());
				if (a.pair == null) Life.carry(d.f, new ItemStack(Items.LEATHER_BOOTS));   // [feet] was: Life.carry(d.f, new ItemStack(Items.LEATHER_BOOTS));
				Life.at(d.f, "playsound minecraft:item.armor.equip_leather neutral @a[distance=..16] ~ ~ ~ 1 1.3");
				Life.particles(d.f, "minecraft:poof", 5);
				Life.gesture(w.f, "hop", 16, -1);
				Words.say(p, w.f, a.pair != null ? Barefoot.word(w.r.key, "sh.steal") : Dangers.word(w.r.key, "c.boot"), Chatter.Kind.ANSWER, "surprised", "");   // [feet] was: Words.say(p, w.f, Dangers.word(w.r.key, "c.boot"), Chatter.Kind.ANSWER, "surprised", "");
				Words.say(p, d.f, a.pair != null ? Barefoot.word("bender", "sh.got") : Dangers.word("bender", "c.steal"), Chatter.Kind.PACK, "happy", "");   // [feet] was: Words.say(p, d.f, Dangers.word("bender", "c.steal"), Chatter.Kind.PACK, "happy", "");
			}
			case 1 -> {
				boolean you = t > 40 && d.f.distanceTo(p) < 1.7;
				if (you || t > 300) {
					a.stage = you ? 3 : 2; a.since = Life.now;
					if (you) { Memory.gain(w, 3); Speech.note(p, w.f, Component.literal("+3 bond").withColor(0x90E890)); Life.gesture(d.f, "playbow", 30, p.getId()); }
					Life.go(d, w.f, 1.5, 0.8); w.moveTo = null; w.moveToE = null;
					return;
				}
				if (Life.now >= a.turn) {                                                  // (round and round you, a bit wider, a bit closer)
					a.turn = Life.now + 14; a.angle += 0.75;
					double r = 4.6 + 1.2 * Math.sin(t * 0.05);
					Vec3 to = new Vec3(p.getX() + Math.cos(a.angle) * r, p.getY(), p.getZ() + Math.sin(a.angle) * r);
					Life.go(d, to, 0.6, 1.35);
					Life.go(w, d.f, 1.2, 1.2);
					if (d.f.level() instanceof ServerLevel) Life.particles(d.f, "minecraft:poof", 1);
				}
				if (t % 60 == 59 && !Life.busy(w)) Life.gesture(w.f, w.r.animal() ? "hop" : "fist", 24, d.f.getId());
			}
			default -> {
				if (d.f.distanceTo(w.f) > 2.2 && t < 120) return;
				Life.carry(d.f, ItemStack.EMPTY);
				Life.at(w.f, "playsound minecraft:item.armor.equip_leather neutral @a[distance=..16] ~ ~ ~ 1 0.9");
				Words.say(p, d.f, Dangers.word("bender", "c.caught"), Chatter.Kind.ANSWER, "happy", "wag");
				Life.face(w.f, w.r, "happy", 60);
				if (a.pair != null) { Barefoot.Pair b = a.pair; a.pair = null; over(a); Barefoot.back(b); Words.say(p, w.f, Barefoot.word(w.r.key, "sh.back"), Chatter.Kind.PACK, "happy", ""); return; }   // [feet]
				over(a);
			}
		}
	}

	private static void over(At a) {
		if (a.pair != null) { Barefoot.dropped(a.pair); a.pair = null; }   // [feet]
		for (Life.S s : new Life.S[] { a.dog, a.owner }) if (s != null && s.act.equals("caper")) Life.end(s);
		if (a.dog != null && a.dog.f.isAlive()) Life.carry(a.dog.f, ItemStack.EMPTY);
		a.dog = a.owner = null;
	}
}
