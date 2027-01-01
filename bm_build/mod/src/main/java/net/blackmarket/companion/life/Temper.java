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
	/** combat-bond villainous bonus (2× XP & cap): canonically evil + undead/dark villains + Gem of Chaos */
	public static final Set<String> VILLAIN_COMBAT = Set.of(
		"kw", "demo", "count", "eggbert", "batty",
		"omega", "sovereign", "bones", "stalker", "wil", "lantern", "mireling", "ratking", "spawner", "chaos"
	);
	private static final int COMBAT_COOLDOWN = 200;          // 10s between regular-mob XP ticks per player
	private static final int CAP_NORMAL_DAY = 15;          // max regular-mob bond XP / day per standard follower
	private static final int CAP_VILLAIN_DAY = 30;         // max regular-mob bond XP / day per villainous follower
	private static final int CHUNK_WINDOW_TICKS = 6000;    // 5 minutes for anti-camping chunk memory
	private static final Map<String, Map<String, List<String>>> SAYS = new HashMap<>();

	private static final class SpotRecord { int kills; long resetAt; }
	private static final class Me {
		int hurt = -100000, killed = -100000, bolt = -1, lost = -100000;
		long day = -1, dayClockReset = -100000;
		final Map<String, Integer> combatXpToday = new HashMap<>();
		final Map<Long, SpotRecord> spots = new HashMap<>();
		final Map<UUID, int[]> pats = new HashMap<>();
	}
	private static final Map<UUID, Me> PLAYERS = new HashMap<>();
	private static Me me(ServerPlayer p) { return PLAYERS.computeIfAbsent(p.getUUID(), u -> new Me()); }
	private static final ArrayDeque<Object[]> LATER = new ArrayDeque<>();

	public static boolean evil(String key) { return EVIL.contains(key); }
	public static boolean villainCombat(String key) { return EVIL.contains(key) || VILLAIN_COMBAT.contains(key); }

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
			// Boss victories are handled by Hearts.beaten() / beatenRest() with no grinder cap
			if (e.entityTags().contains("bm.boss") || Sights.isBoss(e)) return;
			Entity by = src.getEntity();
			ServerPlayer p = by instanceof ServerPlayer sp ? sp : by instanceof TamableAnimal t && Followers.isPackFollower(t) && t.getOwner() instanceof ServerPlayer o ? o : null;
			// Anti-farm trap guard: require direct combat credit (player or follower hit), not fall/lava/cramming/cactus
			if (p != null && e.level() instanceof ServerLevel sl) slain(p, sl, e, src);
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

	// ------------------------------------------------------------------------------------------------------------------- a kill together (all followers + villainous 2x + anti-grinder guards)
	private static long spotKey(BlockPos pos) {
		long cx = pos.getX() >> 4, cz = pos.getZ() >> 4, cy = Math.floorDiv(pos.getY(), 8);
		return ((cx & 0xFFFFFL) << 40) | ((cz & 0xFFFFFL) << 20) | (cy & 0xFFFFFL);
	}

	/** 8.2j: Classify custom special mobs for larger combat bond XP boosts (2 = heavy custom threats, 1 = standard elites/lucky/tough, 0 = vanilla). */
	private static int specialMobTier(LivingEntity e) {
		var tags = e.entityTags();
		if (tags.contains("bm.dread") || tags.contains("bm.champion") || tags.contains("bm.blood")
				|| tags.contains("bm.mire") || tags.contains("bm.bmire") || tags.contains("bm.bio")
				|| tags.contains("bm.vorn") || tags.contains("bm.vsauc") || tags.contains("bm.vtroop")
				|| tags.contains("bm.stalker")) {
			return 2;
		}
		if (tags.contains("bm.elite") || tags.contains("bm.lucky") || tags.contains("bm.surge_mob")
				|| tags.contains("bm.tiered") || e.getMaxHealth() >= 40) {
			return 1;
		}
		return 0;
	}

	private static boolean isSpecialNight(ServerLevel sl) {
		return sl.dimension() == net.minecraft.world.level.Level.OVERWORLD && !Nightfall.which(sl.getServer()).isEmpty();
	}

	private static void slain(ServerPlayer p, ServerLevel sl, LivingEntity e, net.minecraft.world.damagesource.DamageSource src) {
		Me m = me(p);
		int tier = specialMobTier(e);
		boolean specialMob = tier > 0;
		boolean specialNight = isSpecialNight(sl);

		// Anti-grinder 1: Reject crammed mob-farm boxes (relaxed on special nights & special mobs so Blood Moon hordes aren't blocked)
		int cramLimit = (specialNight || specialMob) ? 12 : 5;
		int crammed = sl.getEntitiesOfClass(LivingEntity.class, e.getBoundingBox().inflate(1.5),
			x -> x != e && x.isAlive() && x.getType() == e.getType()).size();
		if (crammed >= cramLimit) return;

		// Anti-grinder 2: Reset daily counters on new in-game day OR after 24,000 ticks (handles paused daylight cycles)
		long day = sl.getDefaultClockTime() / 24000L;
		if (day != m.day || Life.now - m.dayClockReset >= 24000L) {
			m.day = day;
			m.dayClockReset = Life.now;
			m.combatXpToday.clear();
		}

		// Anti-grinder 3: Spatial chunk-camping diminishing returns (removed on special nights & bypassed for special mobs)
		long sk = spotKey(e.blockPosition());
		m.spots.entrySet().removeIf(en -> Life.now >= en.getValue().resetAt);
		SpotRecord sr = m.spots.computeIfAbsent(sk, k -> { SpotRecord r = new SpotRecord(); r.resetAt = Life.now + CHUNK_WINDOW_TICKS; return r; });
		if (!specialNight) {
			sr.kills++;
			if (!specialMob && sr.kills > 10) return;                                // 11+ regular kills in same chunk in 5 min -> 0 XP
		}

		int minCd;
		if (specialMob) minCd = specialNight ? 20 : 40;
		else if (specialNight) minCd = 40;
		else minCd = sr.kills > 5 ? COMBAT_COOLDOWN * 2 : COMBAT_COOLDOWN;
		if (Life.now - m.killed < minCd) return;

		// Collect ALL active nearby followers (including Gem of Chaos, World's End & non-roster pack followers)
		List<TamableAnimal> mine = Crew.mine(p, 32);
		boolean shadowOut = OwnShadow.out(p);
		if (mine.isEmpty() && !shadowOut) return;
		boolean uncapped = specialNight || specialMob;
		boolean awardedAny = false;
		for (TamableAnimal f : mine) {
			if (f.isOrderedToSit() || (Life.STATES.get(f) instanceof Life.S st && st.lying != 0)) continue;
			var info = Crew.info(f);
			if (info == null) continue;
			String key = info.key();
			boolean villain = villainCombat(key);
			int cap = villain ? CAP_VILLAIN_DAY : CAP_NORMAL_DAY;
			int used = m.combatXpToday.getOrDefault(key, 0);
			if (!uncapped && used >= cap) continue;
			int base = switch (tier) {
				case 2 -> villain ? 9 : 6;   // Heavy special mobs (Blood Moon, Dread, Champion, Mire, Vorn/Bio)
				case 1 -> villain ? 6 : 4;   // Standard special mobs (Elite, Lucky, Surge, high-HP)
				default -> villain ? 2 : 1;  // Regular hostiles
			};
			int amt = uncapped ? base : Math.min(base, cap - used);
			if (amt <= 0) continue;
			// Only count daytime/normal-night regular kills toward the daily grinder cap
			if (!specialNight) m.combatXpToday.put(key, used + amt);
			String up = Bonds.gain(p.getUUID(), key, amt);
			Bonds.touch();
			if (up != null || specialMob || specialNight || (used + amt) % 4 == 0) {
				int col = up != null ? 0xFFE066 : (specialMob ? 0xFFD070 : (villain ? 0xFFB070 : 0x90E890));
				Speech.note(p, f, Component.literal(up != null ? "bond up: " + up : "+" + amt + " bond").withColor(col));
			}
			awardedAny = true;
		}
		if (shadowOut) {
			int amt = switch (tier) { case 2 -> 9; case 1 -> 6; default -> 2; };
			int used = m.combatXpToday.getOrDefault("shadow", 0);
			if (uncapped || used < CAP_VILLAIN_DAY) {
				int give = uncapped ? amt : Math.min(amt, CAP_VILLAIN_DAY - used);
				if (give > 0) {
					if (!specialNight) m.combatXpToday.put("shadow", used + give);
					Bonds.gain(p.getUUID(), "shadow", give);
					Bonds.touch();
					awardedAny = true;
				}
			}
		}
		if (awardedAny) m.killed = Life.now;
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
		for (String t : e.entityTags()) if (t.equals("bm.boss") || t.equals("bm.elite") || t.equals("bm.champion") || t.equals("bm.blood") || t.equals("bm.mount")) return false;
		// (8.0e: never penalize or scold for slaying ANY undead mob or undead variant of a passive mob — skeleton horses, zombie horses, zombie camels/nautilus, etc., even if they spawn with Tame:1b!)
		String path = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath();
		if (e.isInvertedHealAndHarm() || e.is(net.minecraft.tags.EntityTypeTags.UNDEAD) || path.contains("zombie") || path.contains("skeleton") || path.contains("husk")) return false;
		return KIND.contains(path) || pet(e);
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
