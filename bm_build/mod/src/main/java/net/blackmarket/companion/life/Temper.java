package net.blackmarket.companion.life;

import net.blackmarket.companion.Followers;
import net.blackmarket.companion.body.Crew;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.levelgen.Heightmap;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 3.6d: THE WICKED ONES. The owner: "Have a couple of canonically evil characters reject being petted ... lowering bond if you continue trying (they will
 * also hit you for half a heart). They earn higher bond for killing mobs alongside the player and being gifted mob drops. If they hit you ... good
 * followers (like Emma) will scold them or threaten them. Have followers react to you hitting certain passive mobs ... negatively; *unless* they're
 * canonically evil. It actually should raise bond for evil followers. Having an evil and good follower active when this occurs might result in a verbal
 * argument ... In rain or thunderstorms, Democratus or KillerWatt may have lightning strike nearby for fun". Apophiss is redeemed: he's one of the good.
 * Everybody's words: data/bmcompanion/tempers.txt.
 */
public final class Temper {
	private Temper() {}

	/** canonically evil: Democratus (unrepentant), the Dread Eldritch, and Buddie Haven's three villainous Buddies */
	public static final Set<String> EVIL = Set.of("kw", "demo", "count", "eggbert", "batty");
	private static final Map<String, Map<String, List<String>>> SAYS = new HashMap<>();

	private static final class Me { int hurt = -100000, killed = -100000, killDay, day = -1, bolt = -1, lost = -100000; final Map<UUID, int[]> pats = new HashMap<>(); }
	private static final Map<UUID, Me> PLAYERS = new HashMap<>();
	private static Me me(ServerPlayer p) { return PLAYERS.computeIfAbsent(p.getUUID(), u -> new Me()); }
	private static final ArrayDeque<Object[]> LATER = new ArrayDeque<>();

	public static boolean evil(String key) { return EVIL.contains(key); }

	static void init() {
		String who = null;
		try (var in = new java.io.BufferedReader(new InputStreamReader(Temper.class.getResourceAsStream("/data/bmcompanion/tempers.txt"), StandardCharsets.UTF_8))) {
			for (String l : in.lines().toList()) {
				if (l.isBlank() || l.startsWith("#")) continue;
				if (l.startsWith("@")) { SAYS.put(who = l.substring(1).trim(), new HashMap<>()); continue; }
				int c = l.indexOf(": ");
				SAYS.get(who).put(l.substring(0, c), List.of(l.substring(c + 2).split(" \\| ")));
			}
		} catch (Exception e) { org.slf4j.LoggerFactory.getLogger("bmcompanion").warn("tempers.txt didn't read: {}", e.toString()); }
		ServerLivingEntityEvents.AFTER_DAMAGE.register((e, src, base, taken, blocked) -> { if (src.getDirectEntity() instanceof ServerPlayer p && harmless(e, p)) harmed(p, e); });
		ServerLivingEntityEvents.AFTER_DEATH.register((e, src) -> {
			if (!(e instanceof Enemy) || e.entityTags().contains("bm.npc")) return;
			Entity by = src.getEntity();
			ServerPlayer p = by instanceof ServerPlayer sp ? sp : by instanceof TamableAnimal t && Followers.isPackFollower(t) && t.getOwner() instanceof ServerPlayer o ? o : null;
			if (p != null) slain(p, e);
		});
	}

	static void stopping() { PLAYERS.clear(); LATER.clear(); }

	private static List<TamableAnimal> near(ServerPlayer p, boolean wicked) {
		List<TamableAnimal> l = new ArrayList<>();
		for (TamableAnimal f : Crew.mine(p, 24)) { var i = Crew.info(f); if (i != null && evil(i.key()) == wicked && SAYS.containsKey(i.key()) && (Life.STATES.get(f) == null || Life.STATES.get(f).lying == 0)) l.add(f); }
		return l;
	}

	private static TamableAnimal one(List<TamableAnimal> l) { return l.isEmpty() ? null : l.get(ThreadLocalRandom.current().nextInt(l.size())); }

	private static void say(ServerPlayer p, TamableAnimal f, String what, Chatter.Kind k, String face, String move) {
		if (f == null || !f.isAlive()) return;
		var i = Crew.info(f);
		var l = i == null || !SAYS.containsKey(i.key()) ? null : SAYS.get(i.key()).get(what);
		if (l == null) return;
		String s = l.get(ThreadLocalRandom.current().nextInt(l.size())).replace("{you}", p.getGameProfile().name());
		Life.S st = Life.STATES.get(f);
		if (st != null) {
			Life.sayText(st, s, k);
			if (!face.isEmpty()) Life.face(st.f, st.r, face, 80);
			if (!move.isEmpty() && !Life.busy(st)) Life.gesture(st.f, move, 24, p.getId());
		} else Speech.say(f, i.key(), i.name(), i.color(), s, p, k);
	}

	private static void bond(ServerPlayer p, TamableAnimal f, int n) {
		var i = Crew.info(f);
		if (i == null) return;
		String up = Bonds.gain(p.getUUID(), i.key(), n);
		Bonds.touch();
		Speech.note(p, f, Component.literal(up != null ? "bond up: " + up : (n > 0 ? "+" : "") + n + " bond").withColor(n > 0 ? 0x90E890 : 0xE07A7A));
	}

	private static void later(int ticks, Runnable r) { LATER.add(new Object[] { Life.now + ticks, r }); }

	// ------------------------------------------------------------------------------------------------------------------- petting
	/** (Touch) a pat for f: true if it's one of the wicked, who won't have it */
	static boolean refuses(ServerPlayer p, TamableAnimal f) {
		var i = Crew.info(f);
		if (i == null || !evil(i.key())) return false;
		int[] t = me(p).pats.computeIfAbsent(f.getUUID(), u -> new int[] { 0, -1000 });           // (how many, and when the last was)
		if (Life.now - t[1] < 12) return true;
		if (Life.now - t[1] > 600) t[0] = 0;                                                           // (half a minute's peace, and it's forgotten)
		t[1] = Life.now; t[0]++;
		f.getLookControl().setLookAt(p, 40, 40);
		if (t[0] == 1) { say(p, f, "no", Chatter.Kind.ANSWER, "angry", "shake"); return true; }
		Life.particles(f, "minecraft:angry_villager", 2);
		if (t[0] == 2) { say(p, f, "warn", Chatter.Kind.ANSWER, "angry", "point"); bond(p, f, -2); return true; }
		say(p, f, "hit", Chatter.Kind.ANSWER, "angry", "swat");
		bond(p, f, -4);
		if (p.getHealth() > 2) p.hurtServer((ServerLevel) p.level(), p.damageSources().magic(), 1f);      // (half a heart, armour or no: never the last one)
		Life.at(f, "playsound minecraft:entity.player.attack.knockback neutral @a[distance=..12] ~ ~ ~ 0.8 1.2");
		t[0] = 1;
		TamableAnimal g = one(near(p, false));
		if (g != null) later(35, () -> { g.getLookControl().setLookAt(f, 40, 40); say(p, g, "scold", Chatter.Kind.ANSWER, "angry", "point"); });
		return true;
	}

	/** (Touch) a gift of a monster's leavings means more to them */
	static int gift(String key, String theme, int xp) { return evil(key) && "mobdrop".equals(theme) ? xp + 6 : xp; }

	// ------------------------------------------------------------------------------------------------------------------- a kill together
	private static void slain(ServerPlayer p, LivingEntity e) {
		Me m = me(p);
		if (Life.now - m.killed < 60) return;
		int day = (int) (p.level().getDefaultClockTime() / 24000L);
		if (day != m.day) { m.day = day; m.killDay = 0; }
		List<TamableAnimal> l = near(p, true);
		if (l.isEmpty() || m.killDay >= 30) return;                                                    // (thirty a day: a grinder doesn't buy a friend)
		m.killed = Life.now; m.killDay++;
		int n = e.getMaxHealth() >= 40 ? 3 : 1;
		for (TamableAnimal f : l) bond(p, f, n);
	}

	// ------------------------------------------------------------------------------------------------------------------- hurting the harmless
	private static final Set<String> KIND = Set.of("villager", "wandering_trader", "cat", "wolf", "horse", "donkey", "mule", "trader_llama", "camel", "parrot", "fox", "panda", "dolphin", "axolotl", "turtle", "allay",
		"snow_golem", "copper_golem", "iron_golem", "happy_ghast", "ocelot", "bee", "frog", "armadillo", "sniffer", "nautilus", "polar_bear");

	/**
	 * something nobody ought to hit: people, pets, golems and the gentle ones - nothing that's going for you. (3.7e, the owner: "I don't want the good followers to nag you for killing livestock. Just animals and
	 * mobs that serve no purpose to kill (villagers, pets, Iron Golems, etc)": so not cows, pigs, sheep, chickens, rabbits, goats, llamas... nor their young - unless it's somebody's: tame, or with a name.)
	 */
	private static boolean harmless(LivingEntity e, ServerPlayer p) {
		if (e instanceof ServerPlayer || e instanceof Enemy || Followers.isPackFollower(e) || e.isInvisible() || e instanceof Mob m && m.getTarget() == p) return false;
		if (e instanceof net.minecraft.world.entity.NeutralMob n && n.isAngry()) return false;
		for (String t : e.entityTags()) if (t.equals("bm.boss") || t.equals("bm.elite") || t.equals("bm.champion") || t.equals("bm.blood")) return false;
		return KIND.contains(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath()) || pet(e);
	}

	private static boolean pet(LivingEntity e) {
		if (e instanceof net.minecraft.world.entity.TamableAnimal t && t.isTame() || e instanceof net.minecraft.world.entity.animal.equine.AbstractHorse h && h.isTamed()) return true;
		return e instanceof net.minecraft.world.entity.animal.Animal && e.hasCustomName() && e.entityTags().stream().noneMatch(t -> t.startsWith("bm."));
	}

	/**
	 * 3.7e, the owner: "certain followers would reprimand you for attacking certain innocent mobs - however, if they are in neutral mode, they will attack those same passive mobs if you do". The ones who'd
	 * tell you off (all but the wicked) don't join in. (An order to attack is still an order.)
	 */
	public static boolean wont(TamableAnimal f, ServerPlayer p, LivingEntity e) {
		var i = Crew.info(f);
		return (i == null || !evil(i.key())) && harmless(e, p);
	}
	/** is anyone wicked with p, who'd join in? (else the pack's own mark on what p hit, which a signature blow goes by, isn't put on an innocent) */
	public static boolean sparedMark(LivingEntity e, ServerPlayer p) { return harmless(e, p) && near(p, true).isEmpty(); }

	private static void harmed(ServerPlayer p, LivingEntity e) {
		Me m = me(p);
		if (Life.now - m.hurt < 200) return;
		m.hurt = Life.now;
		List<TamableAnimal> good = near(p, false), bad = near(p, true);
		if (Life.now - m.lost > 400) { m.lost = Life.now; for (TamableAnimal f : good) bond(p, f, -2); for (TamableAnimal f : bad) bond(p, f, 3); }
		TamableAnimal g = one(good), w = one(bad);
		if (g != null) { g.getLookControl().setLookAt(p, 40, 40); say(p, g, "oh", Chatter.Kind.ANSWER, "sad", "shake"); }
		if (w == null) return;
		if (g == null) { say(p, w, "yes", Chatter.Kind.ANSWER, "smirk", "laugh"); return; }
		// (both: they have it out)
		later(50, () -> { look(w, g); say(p, w, "yes", Chatter.Kind.ANSWER, "smirk", "laugh"); });
		later(115, () -> { look(w, g); say(p, w, "back", Chatter.Kind.ANSWER, "angry", "shake"); });
		later(180, () -> { look(g, w); say(p, g, "last", Chatter.Kind.ANSWER, "angry", "point"); });
	}

	private static void look(TamableAnimal a, TamableAnimal b) { if (a.isAlive() && b.isAlive()) { a.getLookControl().setLookAt(b, 40, 40); Life.S st = Life.STATES.get(a); if (st != null) { st.lookId = b.getId(); st.lookUntil = Life.now + 60; } } }

	// ------------------------------------------------------------------------------------------------------------------- lightning, for fun
	/** (Life, each second) */
	static void tick(ServerLevel l, ServerPlayer p, boolean fight) {
		for (int n = LATER.size(); n > 0; n--) { Object[] o = LATER.poll(); if ((int) o[0] <= Life.now) { try { ((Runnable) o[1]).run(); } catch (RuntimeException ignored) {} } else LATER.add(o); }
		Me m = me(p);
		if (!l.isRaining() || !l.isRainingAt(p.blockPosition().above()) || fight || p.isSleeping()) { if (!l.isRaining()) m.bolt = -1; return; }
		boolean storm = l.isThundering();
		if (m.bolt < 0) { m.bolt = Life.now + (storm ? 1200 : 2400) + ThreadLocalRandom.current().nextInt(storm ? 2400 : 4800); return; }
		if (Life.now < m.bolt) return;
		m.bolt = -1;
		List<TamableAnimal> l2 = near(p, true); l2.removeIf(f -> { String k = Crew.info(f).key(); return !k.equals("kw") && !k.equals("demo"); });
		TamableAnimal f = one(l2);
		if (f == null) return;
		var r = ThreadLocalRandom.current();
		double a = Math.toRadians(p.getYRot() + r.nextDouble(-45, 45)), d = r.nextDouble(6, 10);             // (where you'll see it: in front, not on you)
		BlockPos at = l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, BlockPos.containing(p.getX() - Math.sin(a) * d, 0, p.getZ() + Math.cos(a) * d));
		if (Math.abs(at.getY() - p.getY()) > 12) return;
		LightningBolt b = EntityTypes.LIGHTNING_BOLT.create(l, EntitySpawnReason.TRIGGERED);
		if (b == null) return;
		b.setVisualOnly(true);                                                                          // (all noise: no fire, no harm, no witches)
		b.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
		l.addFreshEntity(b);
		later(40, () -> say(p, f, "bolt", Chatter.Kind.ANSWER, "smirk", "laugh"));
	}
}
