package net.blackmarket.companion.life;

import net.blackmarket.companion.body.Present;
import com.mojang.math.Transformation;
import net.blackmarket.companion.Followers;
import net.blackmarket.companion.body.Bodies;
import net.blackmarket.companion.mixin.DisplayAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 6.5: DREAD SHADOWS. The owner: "Y'know Dark Link? You could add dread shadows - dark, shadowy versions of your most powerful followers that can appear at night or in caves in low light (hard mode), targeting the follower they've copied and doing extra damage to them. They spawn with champion minions." And: "Dread shadows
 * should be hard. And menacing. With really cool ranged/choreographed attacks that play out both beautifully and menacingly (with effects, custom sound effects, etc). They have their weaknesses (crosses, holy weapons)... but still very strong. They also spawn with a dread mire. Red, glowing eyes, strong against followers (even
 * tier 3) ... They drop shadow essence. Enough of it can spawn your own shadow (life/OwnShadow) ... they are all the more eager to fight a player using Apophiss' crown or final boss armor/tools."
 * It IS that follower: every part of its body, whatever it has on, with no light on any of it (what glows of its own still does), doing what the real one does, half a second late; red eyes where its eyes are; smoke where its feet would be. (shadow_art.py: what it fights with, and its sounds.)
 *   LANCES five of them, drawn out of the air behind it, and sent one by one.   WALTZ three crescents, each with a step between them to stand in.   CLAWS a ring on the ground, and then a hand.
 *   MIRRORS four more of it, round whoever it's after; each goes through in turn, and the real one's last.   THE BLACK SUN up it goes; everything leans in; then it lets go. Stand behind something.
 *   Under six tenths of its health it knows the last two; under three it doesn't rest between. Every blow's shown before it lands.
 *   Weak to: anything holy (it's of the Dread, bm.dread: the pack's own holy bane; here a holy blow stops whatever it was doing), a Golden Cross within twelve blocks (it can do nothing but back away, and burns), and light.
 *   6.7: it comes up out of a ring of black fire, and what it does is in phrases, one move into the next, with a breath after. CUTS, BEHIND, THE LEAP. At half its health it goes down on a knee and gets up worse: tentacles out of its back, THE FLURRY (hands, and hands), THE STORM, and no blessing of yours takes till it's over (Duel). THE BLACK SUN can be hit back.
 *   And when it's beaten there's a light comes down on it, and there isn't one any more.
 *   Two or three champions, and a Dread Mire. In hard mode, and on a Blood Moon in any; for followers with at least one of Ava's honors; once in a good while, twice as often for whoever wears a boss's crown or armor, and then it's after you as well.
 * Nothing of it's saved: it's gone at a stop, and at dawn. /bmcompanion switch dreadshadows; /bmcompanion town shadow (operators).
 */
public final class Shadows {
	private Shadows() {}
	public static final String HOST = "bm.zqhost", PART = "bm.zq_p";
	private static final class Beat { final Map<Integer, Object[]> at = new HashMap<>(); }
	private static final class Sh { Limbs grab; int jab = Life.now + 200, scorch; int grabAt, high, reach; boolean gripped; int wet; Vec3 land;
		boolean wait, poked, idled; int stir; long clock; Life.S first; int tier; Display.ItemDisplay rift;
		int pitTicks, pitCd, holyWrath, holyWarn;
		int mimicTier, scaledPlayers = 1, multiCd, titanCd;
		double baseMaxHp;
		Mob host; TamableAnimal of; ServerPlayer p; final Map<Integer, Display.ItemDisplay> parts = new HashMap<>(); final Deque<Beat> film = new ArrayDeque<>(); ServerBossEvent bar; int born = Life.now, blow = Life.now + 40, lunge = Life.now + 120, n, lost; String name = ""; double tall = 1.8; boolean going, eager, crossed, kept, seen; int seq, busy, last = -1, second, maw = Life.now + 300; Display.ItemDisplay eyes; int head = -1; String eye = ""; LivingEntity prey; final List<Mob> crew = new ArrayList<>(); final List<Display> held = new ArrayList<>(); int stun; final OwnShadow.Drips drip = new OwnShadow.Drips(); final OwnShadow.Belly belly = new OwnShadow.Belly(); OwnShadow.Puppet pup; Display.ItemDisplay trunk; String trunkOf = ""; Vec3 stood = Vec3.ZERO; String as = ""; final Duel.Hide hide = new Duel.Hide(); float sink; int rageAt, dying, swing = -100, rest, gone; boolean raging; final Deque<Integer> verse = new ArrayDeque<>(); int way = 1, gone0, shut, fury, madAt = Life.now + 200, snuffAt = Life.now + 420; Limbs limbs; Snare snare; int hold = Life.now + 460; Duel.Volley ball; Display.ItemDisplay beam, halo, cross; OwnShadow.Belly belly() { return pup != null ? pup.belly : belly; }
	}
	private static final List<Sh> ALL = new ArrayList<>();
	private static final Map<UUID, Integer> NEXT = new HashMap<>(); private static final Map<UUID, Long> DRAWN = new HashMap<>();
	static final boolean LIVE = true;
	private static final int LATE = 10;
	static void init() {
		// (what the world does to it, it doesn't notice. Its own weaknesses are all magic: the light, the cross, the holy)
		net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, src, n) -> {
			if (!e.entityTags().contains(HOST) && !e.entityTags().contains("bm.velhost") || src.getEntity() != null || !(e.level() instanceof ServerLevel lv)) return true;
			if (src.is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL) || src.is(net.minecraft.world.damagesource.DamageTypes.FELL_OUT_OF_WORLD) || src.is(net.minecraft.world.damagesource.DamageTypes.MAGIC) || src.is(net.minecraft.world.damagesource.DamageTypes.INDIRECT_MAGIC) || !src.typeHolder().unwrapKey().map(k -> k.identifier().getNamespace().equals("minecraft")).orElse(false)) return true;
			boolean lava = src.is(net.minecraft.world.damagesource.DamageTypes.LAVA); if (lava || src.is(net.minecraft.world.damagesource.DamageTypes.IN_FIRE) || src.is(net.minecraft.world.damagesource.DamageTypes.CAMPFIRE)) for (Sh x : ALL) if (x.host == e) back(lv, x, lava); e.clearFire(); return false;
		});
		net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.ALLOW_DEATH.register((e, src, n) -> {
			if (!e.entityTags().contains(HOST)) return true; if (src.is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL)) { e.addTag("bm.zqkill"); return true; } for (Sh x : ALL) if (x.host == e) {
				if (!x.raging) { e.setHealth(e.getMaxHealth() * .5f); if (x.rageAt == 0) worse(x); return false; }          // (it doesn't go down without the second half of it, whatever you hit it with)
				if (x.dying == 0) { e.setHealth(1); x.dying = Life.now; e.setPermanentlyInvulnerable(true); } return false;
			} return true;
		});
	}
	/** (Duel) one of them's near there */
	static boolean at(ServerLevel lv, BlockPos b, double r) { for (Sh x : ALL) if (x.host.level() == lv && x.host.distanceToSqr(b.getX(), b.getY(), b.getZ()) < r * r) return true; return false; }
	static boolean on(ServerPlayer p) { for (Sh x : ALL) if (x.p == p) return true; return false; }
	/** 8.2s: True once the Dread Shadow battle has actively begun (not waiting/countdown, not dying) and player hasn't died/fled. */
	static boolean fighting(ServerPlayer p) {
		for (Sh x : ALL) {
			if (x.wait || x.dying > 0 || x.host.isRemoved() || !x.host.isAlive() || x.host.level() != p.level()) continue;
			if (Duel.diedIn(p, x.host.getUUID())) continue;
			if (x.p == p && x.host.distanceTo(p) <= 56) return true;
			if (x.host.distanceTo(p) <= Duel.RING) return true;
		}
		return false;
	}
	static void collectActive(ServerPlayer p, java.util.Set<UUID> out) {
		for (Sh x : ALL) {
			if (x.wait || x.dying > 0 || x.host.isRemoved() || !x.host.isAlive() || x.host.level() != p.level()) continue;
			if (x.p == p || x.host.distanceTo(p) <= Duel.RING) out.add(x.host.getUUID());
		}
	}
	static void stopping() { for (Display d : THINGS) d.discard(); THINGS.clear(); for (Sh s : List.copyOf(ALL)) end(s, false); ALL.clear(); NEXT.clear(); }

	static int score(MinecraftServer s, String who, String obj) { var o = s.getScoreboard().getObjective(obj); var i = o == null ? null : s.getScoreboard().getPlayerScoreInfo(net.minecraft.world.scores.ScoreHolder.forNameOnly(who), o); return i == null ? 0 : i.value(); }
	public static boolean hard(MinecraftServer s) { return score(s, "#hard", "bm.cfg") == 1; }
	/** how far Ava's honored this one: 0 to 3 */
	public static int honors(ServerPlayer p, String key) { return tier(p, key); }
	static int tier(ServerPlayer p, String key) {
		if (net.blackmarket.companion.Rarity.isElevated(key)) return net.blackmarket.companion.Rarity.innateTier(key); // 8.3c: Legendaries = Tier IV, Mythicals = Tier V!
		var sb = p.level().getServer().getScoreboard(); var o = sb.getObjective("bm.hn_" + key); var i = o == null ? null : sb.getPlayerScoreInfo(p, o); if (i == null) return 0; int d = Math.floorMod(i.value(), 1000), lo = Math.min(d / 100, Math.min(d / 10 % 10, d % 10)); return lo >= 5 ? 3 : lo >= 4 ? 2 : lo >= 2 ? 1 : 0;
	}
	/** the strongest you've got out with you */
	static Life.S best(ServerPlayer p) {
		Life.S b = null; double bd = -1;
		for (Life.S st : Life.crew(p)) { if (st.r.key.equals("sovereign") || !st.f.isAlive() || st.f.isInvulnerable() || st.f.level() != p.level() || st.f.distanceTo(p) > 28 || !(Bodies.of(st.f) instanceof Bodies.Body)) continue; int t = tier(p, st.r.key); if (t < 1) continue; double v = t * 1000 + st.f.getMaxHealth() + 6 * st.f.getAttributeValue(Attributes.ATTACK_DAMAGE) + Rooms.rnd(12); if (v > bd) { bd = v; b = st; } }
		return b;
	}
	/** 8.3c: Reliable Overworld night check (handles MC 26.4 isDarkOutside edge cases at dusk/night). */
	private static boolean isNightSky(ServerLevel lv) {
		if (lv.dimension() != net.minecraft.world.level.Level.OVERWORLD) return false;
		if (lv.isDarkOutside()) return true;
		long tod = lv.getDefaultClockTime() % 24000L;
		return tod >= 12600L && tod <= 23400L;
	}
	private static final Map<UUID, String> LAST_FAIL = new HashMap<>();

	/** somewhere a thing like that could be: dark, and wild */
	static boolean dark(ServerLevel lv, BlockPos b) { boolean over = lv.dimension() == net.minecraft.world.level.Level.OVERWORLD; if (!over && lv.dimension() != net.minecraft.world.level.Level.NETHER) return false; if (lv.getBrightness(LightLayer.BLOCK, b) > 5) return false; return !over || lv.getBrightness(LightLayer.SKY, b) < 4 || isNightSky(lv); }

	/** (8.0g) A placed Golden Cross (bm.gcd) wards off Dread Shadow spawns within radius blocks (64 blocks keeps a base safe). */
	static boolean nearCross(ServerLevel lv, Vec3 at, double radius) {
		double r2 = radius * radius;
		return !lv.getEntitiesOfClass(Display.ItemDisplay.class, new AABB(at, at).inflate(radius),
			e -> e.entityTags().contains("bm.gcd") && e.position().distanceToSqr(at) <= r2).isEmpty();
	}

	/** what'd draw one: a boss's crown on your head, or its armor, or what it fought with */
	static boolean bait(ServerPlayer p) { for (net.minecraft.world.entity.EquipmentSlot e : net.minecraft.world.entity.EquipmentSlot.values()) { String id = ChaosGem.bmId(p.getItemBySlot(e)); if (id != null && (id.startsWith("apo") || id.startsWith("dread_") || id.startsWith("hollow_") || id.contains("sovereign") || id.contains("unbound") || id.equals("admiral_crown"))) return true; } return false; }
	/** (Life, each second, for each of you) */
	static void look(MinecraftServer s, ServerPlayer p) {
		// (6.7, the owner: "Shadow followers can spawn on blood moon nights": hard mode or not. And when there may be another at all, Duel.may says)
		// (8.0f: never spawn hostile Dread Shadows on custom nights outside of Blood Moons — blocks Invasion, Lucky, Dread, etc.)
		String night = p.level().dimension() == net.minecraft.world.level.Level.OVERWORLD ? Nightfall.which(s) : "";
		if (!night.isEmpty() && !night.equals("blood")) return;
		boolean moon = night.equals("blood");
		if (!LIVE || p.isSpectator() || p.isCreative() || !hard(s) && !moon || score(s, "#sw_shadow", "bm.cfg") == 1 || !(p.level() instanceof ServerLevel lv) || lv.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) return;
		// (8.0e: Overworld Dread Shadow battles are foreshadowed by silent Watchers on Dread Nights and unlock once the player survives a Dread Night)
		if (lv.dimension() == net.minecraft.world.level.Level.OVERWORLD && !DreadAtmosphere.hasSurvivedDreadNight(p)) return;
		// (8.2c: 30s login grace normally, ~20s when The Shadow is out at night)
		boolean drawn = OwnShadow.out(p);
		if (p.tickCount < (drawn ? 400 : 600)) return;
		boolean dimNight = lv.dimension() == net.minecraft.world.level.Level.NETHER || isNightSky(lv);
		if (!moon) {
			long d = Ties.today();
			if (drawn && dimNight) {
				// 8.3c: Having The Shadow follower out at night guarantees a timely Dread Shadow check (never stuck 15-26 min away!)
				int curNext = NEXT.getOrDefault(p.getUUID(), Integer.MAX_VALUE);
				if (!Long.valueOf(d).equals(DRAWN.put(p.getUUID(), d)) || (Duel.may(p, "duel") && curNext > Life.now + 900)) {
					NEXT.put(p.getUUID(), Math.min(curNext, Life.now + 300 + Rooms.rnd(400)));
				}
			}
			if (!drawn && Math.floorMod((d * 31 + p.getUUID().hashCode()) * 2654435761L >>> 9, 2) == 0) return;
		}
		if (moon) { if (Life.chance(.0045)) NEXT.put(p.getUUID(), 0); else if (!hard(s)) return; }
		int at = NEXT.computeIfAbsent(p.getUUID(), k -> Life.now + (drawn ? 300 + Rooms.rnd(400) : Rooms.rnd(1200))); if (Life.now < at) return;
		// (8.1e / 8.2a / 8.3c: at night outdoors in the Overworld, don't fail just because the player stands near torches/lamps — spot() still places the Shadow 24-44 blocks away, and Golden Crosses still ward normally.)
		boolean canHere = (lv.dimension() == net.minecraft.world.level.Level.OVERWORLD && isNightSky(lv))
			|| (drawn ? dimNight : dark(lv, p.blockPosition()));
		boolean ridingBlocked = p.isPassenger() && !(p.getVehicle() instanceof TamableAnimal ax && Axiom.is(ax));
		if (!canHere || nearCross(lv, p.position(), 64.0) || Tethers.hasPackedCross(p) || Tethers.holdsCross(p) || !Duel.may(p, "duel") || Chatter.hushed(p) || ridingBlocked) { NEXT.put(p.getUUID(), Life.now + (drawn ? 100 : 200)); return; }
		// (8.2c: Dread Shadows can spawn regardless of whether any follower is out; non-Tier-3 followers flee once the countdown activates!)
		Life.S st = best(p);
		if (st == null) {
			for (Life.S cand : Life.crew(p)) {
				if (!cand.r.key.equals("sovereign") && cand.f.isAlive() && !cand.f.isInvulnerable() && cand.f.level() == lv && cand.f.distanceTo(p) <= 32 && Bodies.of(cand.f) instanceof Bodies.Body) { st = cand; break; }
			}
		}
		boolean up = rise(p, st, true, false);
		if (up) {
			Duel.came(p, "duel");
			LAST_FAIL.remove(p.getUUID());
		} else {
			LAST_FAIL.put(p.getUUID(), nearCross(lv, p.position(), 104.0) ? "surrounding ground 22-48 blocks away is inside a Golden Cross's 64-block safe radius" : "no valid dry ground found 22-48 blocks away (water/forest/cliffs)");
		}
		NEXT.put(p.getUUID(), Life.now + (up ? bait(p) ? 9000 + Rooms.rnd(9000) : 17000 + Rooms.rnd(15000) : (drawn ? 160 : 400)));
	}
	/** a bit of floor, out of the light, some way off (8.3c: uses Overworld surface heightmap first so cliffs, roofs, and dense forests never swallow valid spawns!) */
	static Vec3 spot(ServerLevel lv, ServerPlayer p, double near, double far, boolean must) {
		return spot(lv, p, near, far, must, false);
	}
	static Vec3 spot(ServerLevel lv, ServerPlayer p, double near, double far, boolean must, boolean ignoreCross) {
		boolean over = lv.dimension() == net.minecraft.world.level.Level.OVERWORLD;
		for (int i = 0; i < 96; i++) {
			double a = Rooms.rnd(628) / 100.0, r = near + Rooms.rnd(100) / 100.0 * (far - near);
			int qx = (int) Math.floor(p.getX() + Math.cos(a) * r), qz = (int) Math.floor(p.getZ() + Math.sin(a) * r);
			if (over && i < 64) {
				BlockPos topCheck = new BlockPos(qx, (int) p.getY(), qz);
				if (!lv.isLoaded(topCheck)) continue;
				int sy = lv.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, qx, qz);
				if (sy > lv.getMinY() + 2 && Math.abs(sy - p.getY()) <= 32) {
					BlockPos b = new BlockPos(qx, sy, qz);
					if (!lv.getBlockState(b.below()).getCollisionShape(lv, b.below()).isEmpty()
						&& lv.getBlockState(b).getCollisionShape(lv, b).isEmpty()
						&& lv.getBlockState(b.above()).getCollisionShape(lv, b.above()).isEmpty()
						&& lv.getFluidState(b).isEmpty()
						&& lv.getFluidState(b.below()).isEmpty()
						&& (!must || dark(lv, b))
						&& (ignoreCross || !nearCross(lv, Vec3.atBottomCenterOf(b), 64.0))) {
						return Vec3.atBottomCenterOf(b);
					}
				}
			}
			BlockPos q = BlockPos.containing(qx + 0.5, p.getY() + 14, qz + 0.5);
			for (int y = 0; y < 28; y++) { BlockPos b = q.below(y); if (!lv.isLoaded(b)) break; if (!lv.getBlockState(b.below()).getCollisionShape(lv, b.below()).isEmpty() && lv.getBlockState(b).getCollisionShape(lv, b).isEmpty() && lv.getBlockState(b.above()).getCollisionShape(lv, b.above()).isEmpty() && lv.getFluidState(b).isEmpty() && (!must || dark(lv, b)) && (ignoreCross || !nearCross(lv, Vec3.atBottomCenterOf(b), 64.0))) return Vec3.atBottomCenterOf(b); }
		}
		return null;
	}

	/** whose shape it's come in: anybody's that you've ever had, by lot, and never the last one's again; and, if you've got them any other form, as often as not in that. (The owner: "both Dread Shadows I've fought have taken on Axiom's form by default. It's meant to be random every time. And they have access to Mega/Ethereal/Wraithfire forms too, *if* you have unlocked them.") "": the first's, just as it is */
	/** 8.3i: Chooses a random unlocked follower (including all newly added followers!), giving unlocked Legendary/Mythical/Ethereal/Wraithfire/Mega forms an uncommon (~28%) chance to appear! */
	private static final Map<UUID, String> LAST = new HashMap<>();
	private static String as(ServerPlayer p, Life.S st) {
		List<String> all = OwnShadow.could(p);
		List<String> specials = OwnShadow.unlockedSpecialForms(p);
		java.util.LinkedHashSet<String> regular = new java.util.LinkedHashSet<>();
		java.util.LinkedHashSet<String> apex = new java.util.LinkedHashSet<>();
		for (String k : all) {
			String w = k.contains(":") ? k.substring(0, k.indexOf(':')) : k;
			if (SMALL.contains(w)) continue;
			if (k.contains(":") || net.blackmarket.companion.Rarity.isElevated(w)) apex.add(k);
			else regular.add(w);
		}
		for (String s : specials) {
			String w = s.contains(":") ? s.substring(0, s.indexOf(':')) : s;
			if (!SMALL.contains(w)) apex.add(s);
		}
		if (st != null) {
			if (net.blackmarket.companion.Rarity.isElevated(st.r.key)) apex.add(st.r.key);
			else regular.add(st.r.key);
		}
		String prev = LAST.getOrDefault(p.getUUID(), "");
		if (apex.size() > 1) apex.remove(prev);
		if (regular.size() > 1) regular.remove(prev);
		String pick;
		if (!apex.isEmpty() && (regular.isEmpty() || Rooms.rnd(100) < 28)) {
			pick = List.copyOf(apex).get(Rooms.rnd(apex.size()));
		} else if (!regular.isEmpty()) {
			pick = List.copyOf(regular).get(Rooms.rnd(regular.size()));
		} else {
			pick = "emma";
		}
		LAST.put(p.getUUID(), pick);
		if (!pick.contains(":")) {
			List<String> f = new ArrayList<>();
			for (String s : specials) if (s.startsWith(pick + ":")) f.add(s);
			if (!f.isEmpty() && Rooms.rnd(100) < 48) return f.get(Rooms.rnd(f.size()));
		}
		return st != null && !pick.contains(":") && (pick.equals(st.r.key) || !all.contains(pick)) ? "" : pick;
	}
	/** 0 = regular, 1 = Legendary or Ethereal, 2 = Mythical, Wraithfire, or Mega. */
	private static int mimicTierOf(String key) {
		if (key == null || key.isEmpty()) return 0;
		if (key.endsWith(":wf") || key.endsWith(":mega")) return 2;
		String base = key.contains(":") ? key.substring(0, key.indexOf(':')) : key;
		if (net.blackmarket.companion.Rarity.isMythical(base)) return 2;
		if (key.endsWith(":eth") || net.blackmarket.companion.Rarity.isLegendary(base)) return 1;
		return 0;
	}
	private static final java.util.Set<String> SMALL = java.util.Set.of("cursor", "speech", "eraser", "inkblot", "sapling", "cake", "spawner", "frog", "batty", "don", "wil");
	/** and who isn't frightened of it (the owner: "Lightbringer is one of the few followers not afraid.") */
	static final java.util.Set<String> BRAVE = java.util.Set.of("fract", "lightbringer", "axiom", "omega", "sovereign", "leo");
	/** up out of the ground */
	/** 8.2q: Find clear ground ~17 blocks ahead of the player (strictly outside the 15-block countdown ring) for summon commands. */
	static Vec3 commandSpot(ServerLevel lv, ServerPlayer p) {
		double baseYaw = Math.toRadians(p.getYRot());
		double[] offsets = { 0, 15, -15, 30, -30, 45, -45, 70, -70, 105, -105, 145, -145, 180 };
		double[] dists = { 17.0, 18.0, 16.5, 19.0 };
		for (double deg : offsets) {
			double a = baseYaw + Math.toRadians(deg);
			double fx = -Math.sin(a), fz = Math.cos(a);
			for (double dist : dists) {
				BlockPos q = BlockPos.containing(p.getX() + fx * dist, p.getY() + 14, p.getZ() + fz * dist);
				for (int y = 0; y < 28; y++) {
					BlockPos b = q.below(y);
					if (!lv.isLoaded(b)) break;
					if (lv.getBlockState(b.below()).isFaceSturdy(lv, b.below(), net.minecraft.core.Direction.UP)
							&& lv.getBlockState(b).getCollisionShape(lv, b).isEmpty()
							&& lv.getBlockState(b.above()).getCollisionShape(lv, b.above()).isEmpty()
							&& lv.getFluidState(b).isEmpty()) {
						Vec3 cand = Vec3.atBottomCenterOf(b);
						if (cand.distanceTo(p.position()) >= 16.0) return cand;
					}
				}
			}
		}
		Vec3 any = spot(lv, p, 16.5, 20.0, false, true);
		if (any != null && any.distanceTo(p.position()) >= 16.0) return any;
		return floor(lv, p.position().add(-Math.sin(baseYaw) * 17.0, 0, Math.cos(baseYaw) * 17.0));
	}

	/** far: 6.9, the owner: "They should never spawn on top of the player. They should spawn at a distance where they can't lock on to the player, with a warning appearing to the player so they can choose to engage or flee" */
	static boolean rise(ServerPlayer p, Life.S st, boolean far) { return rise(p, st, far, false, false); }
	static boolean rise(ServerPlayer p, Life.S st, boolean far, boolean ignoreCross) { return rise(p, st, far, ignoreCross, false); }
	static boolean rise(ServerPlayer p, Life.S st, boolean far, boolean ignoreCross, boolean cmdIdle) {
		if (!(p.level() instanceof ServerLevel lv)) return false;
		Bodies.Body body = st != null && st.f.isAlive() ? Bodies.of(st.f) : null;
		Vec3 at;
		if (cmdIdle) {
			at = commandSpot(lv, p);
		} else {
			at = far ? spot(lv, p, 26, 42, true, ignoreCross) : spot(lv, p, 9, 14, true, ignoreCross);
			if (at == null) at = far ? spot(lv, p, 20, 48, false, ignoreCross) : spot(lv, p, 8, 16, false, ignoreCross);
			if (at == null && ignoreCross) at = floor(lv, p.position().add(-Math.sin(Math.toRadians(p.getYRot())) * (far ? 28 : 10), 0, Math.cos(Math.toRadians(p.getYRot())) * (far ? 28 : 10)));
			if (at == null || (!ignoreCross && at.distanceTo(p.position()) < (far ? 19 : 7))) return false;
		}
		if (at == null) return false;
		Mob h = EntityTypes.HUSK.create(lv, EntitySpawnReason.EVENT); if (h == null) return false;
		int tier = st != null ? Math.max(1, tier(p, st.r.key)) : 3;
		TamableAnimal ref = st != null ? st.f : WorldEnd.findActivePet(p);
		if (ref == null) ref = OwnShadow.body(p);
		Sh x = new Sh(); x.host = h; x.of = ref; x.p = p; x.name = st != null ? st.r.name : "Emma";
		h.setPos(at.x, at.y, at.z); h.setYRot((float) Math.toDegrees(Math.atan2(-(p.getX() - at.x), p.getZ() - at.z))); made(h); h.addTag(HOST); h.addTag("bm.seen"); h.addTag("bm.elite"); h.setPersistenceRequired(); h.setSilent(true); h.setCanPickUpLoot(false); h.setDropChance(net.minecraft.world.entity.EquipmentSlot.MAINHAND, 0);
		h.setCustomName(Component.literal("Dread Shadow of " + (x.name.startsWith("The ") ? "the " + x.name.substring(4) : x.name)).withColor(0xB01838)); h.setCustomNameVisible(false);
		double refHp = ref != null ? ref.getMaxHealth() : 160.0;
		double hp = Duel.health(p, 700 + refHp * .8, 230); set(h, Attributes.MAX_HEALTH, hp); h.setHealth((float) hp); set(h, Attributes.ATTACK_DAMAGE, 6 + 3 * tier); set(h, Attributes.MOVEMENT_SPEED, .23); set(h, Attributes.FOLLOW_RANGE, 48); set(h, Attributes.KNOCKBACK_RESISTANCE, .6); set(h, Attributes.ARMOR, 4 + 3 * tier); set(h, Attributes.STEP_HEIGHT, 1.2); set(h, Attributes.SPAWN_REINFORCEMENTS_CHANCE, 0);
		var sc = h.getAttribute(Attributes.SCALE); if (sc != null) sc.setBaseValue(Math.clamp((ref != null ? ref.getBbHeight() : 1.95) / 1.95 * (ref != null && Grip.mega(ref) ? 1.6 : 1), .5, 2.6)); h.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 7, false, false)); h.setInvisible(true);
		x.tall = body != null ? Math.clamp(body.bounds().maxY - st.f.getY(), .8, 6) : 1.9; lv.addFreshEntity(h); if (ref != null) h.setTarget(ref); else h.setTarget(p);
		String as = as(p, st);
		if (body == null && as.isEmpty()) as = "emma";
		String mimicKey = as.isEmpty() ? (st != null ? st.r.key : "emma") : as;
		if (as.isEmpty() && st != null && st.r.key.equals("axiom")) {
			if (Grip.mega(st.f)) mimicKey = "axiom:mega";
			else if (Grip.fire(st.f)) mimicKey = "axiom:wf";
		} else if (as.isEmpty() && st != null) {
			String fm = Forms.of(p, st);
			if (!fm.isEmpty()) mimicKey = st.r.key + ":" + fm;
		}
		x.mimicTier = mimicTierOf(mimicKey);
		if (x.mimicTier >= 1) {
			double hpBoost = x.mimicTier >= 2 ? 1.35 : 1.22;
			double boostedHp = h.getMaxHealth() * hpBoost;
			set(h, Attributes.MAX_HEALTH, boostedHp);
			h.setHealth((float) boostedHp);
			set(h, Attributes.ATTACK_DAMAGE, h.getAttributeBaseValue(Attributes.ATTACK_DAMAGE) + (x.mimicTier >= 2 ? 4.5 : 2.5));
			set(h, Attributes.ARMOR, h.getAttributeBaseValue(Attributes.ARMOR) + (x.mimicTier >= 2 ? 5.0 : 3.0));
		}
		if (as.isEmpty()) { film(x); dress(lv, x); } else { x.as = as; x.pup = new OwnShadow.Puppet(lv, p, as, at); x.name = OwnShadow.label(as); h.setCustomName(Component.literal((x.mimicTier >= 1 ? "Apex Dread Shadow of " : "Dread Shadow of ") + (x.name.startsWith("The ") ? "the " + x.name.substring(4) : x.name)).withColor(x.mimicTier >= 2 ? 0xD82068 : 0xB01838)); }
		x.bar = new ServerBossEvent(UUID.randomUUID(), h.getCustomName(), x.mimicTier >= 2 ? BossEvent.BossBarColor.PURPLE : BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_6); ALL.add(x);
		x.first = st; x.tier = tier; x.eager = bait(p); x.sink = (float) x.tall + .4f; x.baseMaxHp = h.getMaxHealth(); h.setPermanentlyInvulnerable(true);
		if (!far && !cmdIdle) return begin(lv, x);
		x.wait = x.idled = true; x.sink = 0; h.setPermanentlyInvulnerable(false); h.addTag(Duel.IDLE); h.addTag("bm.named"); h.setTarget(null); x.rift = show(lv, at.add(0, .06, 0), "dsh_rift", 2.1f, 0); int d = (int) at.distanceTo(p.position()); snd(lv, p.position(), "whisper", .3, .8); p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket(40, 60, 30));          /* (7.9c, the owner: "a bit loud ... so I don't get jump scurt lol") */ p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket(Component.literal((x.mimicTier >= 1 ? "An Apex Dread Shadow is near. " : "A Dread Shadow is near. ") + "Approach to fight, or walk away").withColor(x.mimicTier >= 2 ? 0xE060A8 : 0xB07080))); p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(Component.literal(" ")));
		p.sendSystemMessage(Component.literal((x.mimicTier >= 1 ? "An Apex Dread Shadow is waiting, " : "A Dread Shadow is waiting, ") + d + " blocks to the " + wind(p, at) + ". It has " + x.name + "'s shape" + (x.mimicTier >= 1 ? " — stronger than usual, carrying bonus essence!" : ".") + " ").withColor(x.mimicTier >= 2 ? 0xD82068 : 0xB01838).append(Component.literal("It won't move till you do. Enter its outer ring and you've ten seconds to back away; step too close or attack it, and battle begins immediately. Keep away, and in a minute it'll be gone.").withColor(0xC8C8C8)));
		return true;
	}
	static String wind(ServerPlayer p, Vec3 at) { double a = Math.toDegrees(Math.atan2(at.x - p.getX(), -(at.z - p.getZ()))); return new String[] { "north", "northeast", "east", "southeast", "south", "southwest", "west", "northwest" }[Math.floorMod((int) Math.round(a / 45), 8)]; }
	private static final double OUTER_ZONE = 15.0, DANGER_ZONE = 6.5;

	/** Ground height near baseY so idle zone rings hug uneven terrain. */
	private static double ringY(ServerLevel lv, double x, double baseY, double z) {
		int bx = (int) Math.floor(x), bz = (int) Math.floor(z), by = (int) Math.floor(baseY);
		for (int dy = 4; dy >= -4; dy--) {
			BlockPos b = new BlockPos(bx, by + dy, bz);
			if (!lv.isLoaded(b)) return baseY + 0.15;
			if (lv.getBlockState(b).getCollisionShape(lv, b).isEmpty() && !lv.getBlockState(b.below()).getCollisionShape(lv, b.below()).isEmpty()) {
				return b.getY() + 0.14;
			}
		}
		return baseY + 0.15;
	}

	/** 8.0j: Sparse particles outlining the 15-block 10s countdown zone, intensifying in the 6.5-block immediate danger zone. */
	private static void zoneParticles(ServerLevel lv, Sh x, Vec3 c, int k) {
		List<ServerPlayer> viewers = new ArrayList<>();
		for (ServerPlayer q : lv.players()) if (q.distanceToSqr(c) < 56.0 * 56.0) viewers.add(q);
		if (viewers.isEmpty()) return;

		// Outer 10-second countdown ring (15 blocks): sparse dark-crimson wisps
		if (k % 4 == 0) {
			int outerCol = x.stir > 0 ? 0xC81C3E : 0x7A1026;
			double baseA = k * 0.015;
			for (int i = 0; i < 10; i++) {
				double a = baseA + i * (Math.PI * 2.0 / 10.0);
				double px = c.x + Math.cos(a) * OUTER_ZONE, pz = c.z + Math.sin(a) * OUTER_ZONE;
				double py = ringY(lv, px, c.y, pz);
				for (ServerPlayer q : viewers) {
					lv.sendParticles(q, new DustParticleOptions(outerCol, 1.35f), true, true, px, py + 0.08, pz, 1, 0.12, 0.08, 0.12, 0);
					if (i % 2 == 0) lv.sendParticles(q, ParticleTypes.SMOKE, true, true, px, py + 0.12, pz, 1, 0.06, 0.06, 0.06, 0.008);
				}
			}
		}

		// Inner immediate danger ring (6.5 blocks): intensified pulsing scarlet + void haze
		if (k % 2 == 0) {
			double baseA = -k * 0.045;
			double pulse = 0.12 + 0.14 * Math.sin(k * 0.18);
			for (int i = 0; i < 14; i++) {
				double a = baseA + i * (Math.PI * 2.0 / 14.0);
				double px = c.x + Math.cos(a) * DANGER_ZONE, pz = c.z + Math.sin(a) * DANGER_ZONE;
				double py = ringY(lv, px, c.y, pz);
				for (ServerPlayer q : viewers) {
					lv.sendParticles(q, new DustParticleOptions(0xFF1836, 2.0f), true, true, px, py + pulse, pz, 1, 0.08, 0.14, 0.08, 0);
					if (i % 2 == 0) lv.sendParticles(q, new DustParticleOptions(0x1E030A, 2.2f), true, true, px, py + 0.06, pz, 1, 0.1, 0.06, 0.1, 0);
					if (i % 4 == 0) lv.sendParticles(q, ParticleTypes.LARGE_SMOKE, true, true, px, py + 0.15, pz, 1, 0.08, 0.08, 0.08, 0.014);
					if (k % 4 == 0 && i % 7 == 0) lv.sendParticles(q, ParticleTypes.SCULK_SOUL, true, true, px, py + 0.25, pz, 1, 0.08, 0.1, 0.08, 0.015);
				}
			}
		}
	}

	/** it's stood where it is, and so are you: a red smoke you can see from there, and a heart going. Near enough (fifteen blocks), and up it comes; step inside the danger ring (6.5 blocks) and battle begins at once; holding or packing a Golden Cross while it waits makes it flee */
	private static void lurk(ServerLevel lv, Sh x) {
		Mob h = x.host; Vec3 c = h.position(); h.getNavigation().stop(); h.setTarget(null); h.setDeltaMovement(0, Math.min(0, h.getDeltaMovement().y), 0); int k = Life.now - x.born; if (x.p.isAlive()) face(h, x.p.position()); ServerPlayer near = null;
		// 8.0j: If a Golden Cross is attached to the Rat Pack or held in hand while the Dread Shadow is still idle, it flees! (Never applies once battle starts)
		ServerPlayer warder = null;
		if (!x.p.isRemoved() && x.p.level() == lv && x.p.distanceTo(h) <= 64 && (Tethers.hasPackedCross(x.p) || Tethers.holdsCross(x.p))) warder = x.p;
		else for (ServerPlayer q : lv.players()) if (q.isAlive() && !q.isSpectator() && q.distanceTo(h) <= 48 && (Tethers.hasPackedCross(q) || Tethers.holdsCross(q))) { warder = q; break; }
		if (warder != null) {
			snd(lv, c, "scream", 1.2, 1.15);
			snd(lv, c, "whisper", 1.2, 1.1);
			lv.sendParticles(ParticleTypes.END_ROD, c.x, c.y + x.tall * 0.5, c.z, 24, 0.5, 0.6, 0.5, 0.08);
			lv.sendParticles(new DustParticleOptions(0xFFD75A, 1.6f), c.x, c.y + x.tall * 0.5, c.z, 18, 0.5, 0.5, 0.5, 0);
			warder.sendOverlayMessage(Component.literal("The Dread Shadow recoils from your Golden Cross and flees into the dark.").withColor(0xFFE08A));
			if (warder != x.p && !x.p.isRemoved()) x.p.sendOverlayMessage(Component.literal("The Dread Shadow recoils from the Golden Cross and flees.").withColor(0xFFE08A));
			end(x, true);
			return;
		}
		if (k % 3 == 0) for (ServerPlayer q : lv.players()) if (q.distanceTo(h) < 90) { double y = (k * .11) % 9; lv.sendParticles(q, new DustParticleOptions(0xB01020, 3f), true, true, c.x, c.y + y, c.z, 3, .25, .3, .25, 0); lv.sendParticles(q, ParticleTypes.LARGE_SMOKE, true, true, c.x, c.y + .3, c.z, 2, .5, .1, .5, .02); }
		zoneParticles(lv, x, c, k);
		if (k % 36 == 0) snd(lv, c, "heart", 2.4, .7); if (k % 200 == 90) snd(lv, c, "whisper", 1.6, .8);
		// 8.0j: Stepping into the immediate danger zone (<= 6.5 blocks, unobstructed) initiates battle immediately, just like attacking/shooting it early
		if (!x.poked && k >= 20) {
			for (ServerPlayer o : lv.players()) {
				if (o.isAlive() && !o.isSpectator() && o.distanceTo(h) <= DANGER_ZONE && Duel.inView(o, h, true)) {
					x.poked = true;
					snd(lv, c, "scream", 1.4, 0.85);
					o.sendOverlayMessage(Component.literal("Too close! The Dread Shadow lunges!").withColor(0xFF2040));
					break;
				}
			}
		}
		int go = Duel.stir(lv, h, x.poked, x.stir, k, "The shadow is taking form...", 0xE04060); x.stir = Math.max(0, go);
		if (go > 0) Duel.cow(x.p, h, null, "fl.dread");
		if (go > 0 && go % 20 == 1) snd(lv, c, "heart", 2.4, .8 + go * .003); if (go < 0) { near = Duel.nearest(lv, h, 200); if (near != null && near != x.p && !on(near)) x.p = near; begin(lv, x); return; }
		if (k > 1200 && go == 0 || x.p.isRemoved() || x.p.level() != lv || x.p.distanceTo(h) > 80) { if (!x.p.isRemoved()) { x.p.sendOverlayMessage(Component.literal("The Dread Shadow sinks back into the dark.").withColor(0xB01838)); NEXT.put(x.p.getUUID(), Life.now + 900); } end(x, true); }
	}
	/** and now it's a fight: the whole of its entrance, every time */
	private static boolean begin(ServerLevel lv, Sh x) {
		Vec3 at = x.host.position(); Mob h = x.host; ServerPlayer p = x.p; Life.S st = x.first; int tier = x.tier; x.wait = false; Duel.with(x.p); h.addTag("bm.dread"); h.removeTag(Duel.IDLE); h.removeTag("bm.named"); h.setPermanentlyInvulnerable(true); x.born = Life.now; x.blow = Life.now + 40; x.lunge = Life.now + 120; x.maw = Life.now + 300; x.hold = Math.max(x.hold, Life.now + 300); x.busy = Life.now + COMES; x.baseMaxHp = h.getMaxHealth(); x.scaledPlayers = 1; x.multiCd = Life.now + 180; x.titanCd = Life.now + 220; syncGroupScale(lv, x); if (x.rift != null) { x.rift.discard(); x.rift = null; } dim(lv, at);
		// its champions: a skeleton and a zombie; and a third by the third honor
		String[] who = { "zombie", "skeleton" }; for (int i = 0; i < 2; i++) { int q = i; Vec3 c = at; Duo.later(COMES + 6 + i * 12, () -> { if (x.host.isAlive()) crew(lv, x, who[q], c.add(Math.cos(q * 2.1) * 2.4, 0, Math.sin(q * 2.1) * 2.4)); }); }
		Vec3 at0 = at; Display.ItemDisplay rift = show(lv, at.add(0, .06, 0), "dsh_rift", .2f, 0); for (int i = 1; i <= 12; i++) { int q = i; Duo.later(i, () -> size(rift, .2f + q * .16f)); } for (int i = 0; i < 12; i++) { int q = i; Duo.later(50 + i, () -> size(rift, 2.1f - q * .17f)); } Duo.later(64, rift::discard);
		Duo.later(COMES + 30, () -> mire(lv, x)); Duo.later(COMES + 110, () -> { if (Life.now - x.born < 500) mire(lv, x); }); for (int w : new int[] { 70, 130 }) Duo.later(COMES + w, () -> { if (!x.host.isAlive() || x.dying > 0 || Life.now - x.born > 400) return; int n = 0; for (Mob m : x.crew) if (!m.entityTags().contains("bm.mire")) n++; for (; n < 2; n++) crew(lv, x, who[n], floor(lv, x.host.position().add(2.4 - n * 4.8, 0, 1.5))); });           // (the owner: "They had no followers": it's looked at twice)
		for (int i = 0; i < 24; i++) { int q = i; Vec3 c = at; Duo.later(i, () -> { for (int j = 0; j < 6; j++) { double a = q * .5 + j * Math.PI / 3, r = 1.9 - q * .06; lv.sendParticles(ParticleTypes.LARGE_SMOKE, c.x + Math.cos(a) * r, c.y + q * .05, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0); lv.sendParticles(new DustParticleOptions(0x2A0410, 2.2f), c.x + Math.cos(a) * r, c.y + .1 + q * .07, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0); } }); }
		snd(lv, at, "wake", .4, .9); Duo.later(50, () -> snd(lv, at0, "whisper", .45, 1));
		p.sendSystemMessage(Component.literal("Something gets up out of the dark. It has " + x.name + "'s shape.").withColor(0xB01838).withStyle(z -> z.withItalic(true)));
		if (st != null) { Life.face(st.f, st.r, BRAVE.contains(st.r.key) ? "serious" : "surprised", 90); Duo.later(COMES - 14, () -> { if (x.host.isAlive()) others(p, x, st); }); Duo.later(COMES + 4, () -> { if (st.f.isAlive() && x.host.isAlive()) Words.say(p, st.f, Dangers.word(st.r.key, "ds.me"), Chatter.Kind.URGENT, BRAVE.contains(st.r.key) ? "serious" : "panic", BRAVE.contains(st.r.key) ? "point" : "flinch"); }); }
		return true;
	}
	private static boolean Present0(ServerLevel lv, Vec3 at) { return lv.getEntitiesOfClass(Entity.class, new AABB(at, at).inflate(48), e -> e.entityTags().contains("bm.mire")).isEmpty(); }
	static void snd(ServerLevel lv, Vec3 at, String s, double v, double pi) { run(lv, at, String.format(java.util.Locale.ROOT, "playsound bmcompanion:shadow.%s hostile @a[distance=..48] ~ ~ ~ %.2f %.2f", s, v, pi)); }
	private static final org.joml.Quaternionf NO = new org.joml.Quaternionf();
	/** one of its things (shadow_art.py), set down in the air; its yaw's its way */
	static Display.ItemDisplay show(ServerLevel lv, Vec3 at, String model, float k, float yaw) {
		Display.ItemDisplay d = EntityTypes.ITEM_DISPLAY.create(lv, EntitySpawnReason.EVENT); net.minecraft.world.item.ItemStack it = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.PAPER); it.set(net.minecraft.core.component.DataComponents.ITEM_MODEL, net.minecraft.resources.Identifier.fromNamespaceAndPath("bm", model));
		d.setPos(at.x, at.y, at.z); d.setYRot(yaw); d.setItemStack(it); d.addTag("bm.hput"); made(d); d.addTag(PART); DisplayAccess a = (DisplayAccess) d; a.bm$setTransformation(new Transformation(new org.joml.Vector3f(), NO, new org.joml.Vector3f(k), NO)); a.bm$setGlide(2); a.bm$setView(3); lv.addFreshEntity(d); THINGS.add(d); return d;
	}
	private static final List<Display> THINGS = new ArrayList<>();
	static void size(Display d, float k) { turn(d, k, NO); }
	static void turn(Display d, float k, org.joml.Quaternionf q) { if (d.isRemoved()) return; DisplayAccess a = (DisplayAccess) d; a.bm$setTransformation(new Transformation(new org.joml.Vector3f(), new org.joml.Quaternionf(q), new org.joml.Vector3f(k), NO)); a.bm$setInterpolation(2); a.bm$setInterpolationDelay(0); }
	/** pointed: its -z at there */
	static org.joml.Quaternionf aim(Vec3 way) { Vec3 w = way.normalize(); return new org.joml.Quaternionf().rotationTo(new org.joml.Vector3f(0, 0, -1), new org.joml.Vector3f((float) w.x, (float) w.y, (float) w.z)); }
	/** a Mire, somewhere near: if there isn't one about already */
	private static void mire(ServerLevel lv, Sh x) { if (!x.host.isAlive() || x.dying > 0) return; Vec3 m = spot(lv, x.p, 7, 13, false); if (m == null) m = spot(lv, x.p, 4, 18, false); if (m == null) m = x.host.position(); for (Mob o : x.crew) if (o.entityTags().contains("bm.mire")) return; if (!Present0(lv, m)) return; run(lv, m, "function bm:p246/spawn"); for (Mob q : lv.getEntitiesOfClass(Mob.class, new AABB(m, m).inflate(3), e -> e.entityTags().contains("bm.mire"))) { x.crew.add(q); q.addTag("bm.svm"); q.setPersistenceRequired(); Duo.later(8, () -> { if (q.isAlive()) awake(q); }); } }          // (svm: in a world where the Sovereign's been beaten, the pack melts every mire within a second. The owner: "The dread shadow still didn't spawn it's convoy. Didntr see a dread mire")
	private static void crew(ServerLevel lv, Sh x, String kind, Vec3 at) {
		Vec3 c = at; if (!lv.getBlockState(BlockPos.containing(c)).getCollisionShape(lv, BlockPos.containing(c)).isEmpty()) c = x.host.position(); String t = "bm.zqnew";
Mob m = (switch (kind) { case "skeleton" -> EntityTypes.SKELETON; case "spider" -> EntityTypes.SPIDER; default -> EntityTypes.ZOMBIE; }).create(lv, EntitySpawnReason.EVENT); if (m == null) return; m.setPos(c.x, c.y, c.z); m.addTag("bm.seen"); made(m); m.addTag("bm.zqcrew"); m.setPersistenceRequired(); lv.addFreshEntity(m); x.crew.add(m); runAs(m, "function bm:mobs/champion/" + kind); set(m, Attributes.MAX_HEALTH, Math.max(m.getAttributeBaseValue(Attributes.MAX_HEALTH) * 1.7, x.host.getMaxHealth() * .13)); m.setHealth(m.getMaxHealth()); m.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 160, 3, false, false)); m.setTarget(Rooms.rnd(2) == 0 ? x.of : x.p);
		run(lv, c, "particle minecraft:sculk_soul ~ ~0.6 ~ 0.4 0.5 0.4 0.03 16"); run(lv, c, "playsound minecraft:entity.zombie_villager.converted hostile @a[distance=..24] ~ ~ ~ 0.4 0.6");
	}
	static void set(LivingEntity e, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> a, double v) { var i = e.getAttribute(a); if (i != null) i.setBaseValue(v); }
	static void run(ServerLevel lv, Vec3 at, String c) { lv.getServer().getCommands().performPrefixedCommand(lv.getServer().createCommandSourceStack().withSuppressedOutput(), String.format(java.util.Locale.ROOT, "execute in %s positioned %.3f %.3f %.3f run %s", lv.dimension().identifier(), at.x, at.y, at.z, c)); }
	static void runAs(Entity e, String c) { if (e.level() instanceof ServerLevel lv) lv.getServer().getCommands().performPrefixedCommand(lv.getServer().createCommandSourceStack().withSuppressedOutput(), "execute as " + e.getStringUUID() + " at @s run " + c); }

	// ================================================================ its body: the other one's, half a second ago
	private static final Map<String, String> TWIN = new HashMap<>();
	/** a part of somebody -> the same part of a shadow (shadow_art.skins): the shape and nothing else; "" if it's not got one, and then it's left out */
	static String twin(String m) {
		return TWIN.computeIfAbsent(m, k -> { String q = k.replaceFirst("^(fit|fitl)_[a-z0-9]+_", "").replaceFirst("^(relax|suit|casual|waist|bare|unshod|shoe|sandal|flip|lace|slipper|sock|long|stripe|fuzzy|holey|stirrup|snow|rain|trek|pj|polish)_", ""); for (String t : new String[] { k, q }) for (String w = t; w.length() > 3; w = w.substring(0, w.lastIndexOf('_'))) { if (Seat.has("dsk_" + w)) return "dsk_" + w; if (w.lastIndexOf('_') < 2) break; } return ""; });
	}
	static net.minecraft.world.item.ItemStack dark(net.minecraft.world.item.ItemStack it) { var m = it.get(net.minecraft.core.component.DataComponents.ITEM_MODEL); String t = m == null ? "" : twin(m.getPath()); if (t.isEmpty()) return net.minecraft.world.item.ItemStack.EMPTY; net.minecraft.world.item.ItemStack q = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.PAPER); q.set(net.minecraft.core.component.DataComponents.ITEM_MODEL, net.minecraft.resources.Identifier.fromNamespaceAndPath("bm", t)); return q; }
	private static void film(Sh x) {
		if (!(Bodies.of(x.of) instanceof Bodies.Body b)) return; Beat f = new Beat(); Vec3 o = x.of.position(); double r = Math.toRadians(x.of.yBodyRot), c = Math.cos(r), s = Math.sin(r);
		for (Display d : b.parts) if (d instanceof Display.ItemDisplay i && !d.isRemoved()) { Vec3 q = d.position().subtract(o); f.at.put(d.getId(), new Object[] { new Vec3(c * q.x + s * q.z, q.y, -s * q.x + c * q.z), d.getYRot() - x.of.yBodyRot, DisplayAccess.bm$transformation(d.getEntityData()), i.getItemStack().copy(), i.getItemTransform() }); }
		x.film.addLast(f); while (x.film.size() > LATE) x.film.removeFirst();
	}
	private static void dress(ServerLevel lv, Sh x) {
		Beat f = x.film.peekFirst(); if (f == null) return; Vec3 o = stands(x); double r = Math.toRadians(x.host.yBodyRot), c = Math.cos(r), s = Math.sin(r); boolean more = false;
		for (var e : f.at.entrySet()) {
			Object[] v = e.getValue(); Vec3 q = (Vec3) v[0]; Display.ItemDisplay d = x.parts.get(e.getKey()); Vec3 to = o.add(c * q.x - s * q.z, q.y, s * q.x + c * q.z); float yr = x.host.yBodyRot + (Float) v[1]; Transformation t = (Transformation) v[2]; net.minecraft.world.item.ItemStack it = dark((net.minecraft.world.item.ItemStack) v[3]);
			if (d != null && x.trunk != d && x.trunkOf.isEmpty() && ((net.minecraft.world.item.ItemStack) v[3]).get(net.minecraft.core.component.DataComponents.ITEM_MODEL) instanceof net.minecraft.resources.Identifier id && OwnShadow.Belly.of(id.getPath()) != null) { x.trunk = d; x.trunkOf = id.getPath(); }
			if (d == null || d.isRemoved()) {
				d = EntityTypes.ITEM_DISPLAY.create(lv, EntitySpawnReason.EVENT); if (d == null) continue; d.setPos(to.x, to.y, to.z); d.setYRot(yr); d.setItemStack(it); d.setItemTransform((net.minecraft.world.item.ItemDisplayContext) v[4]); DisplayAccess a = (DisplayAccess) d; a.bm$setBrightness(new net.minecraft.util.Brightness(0, 0)); a.bm$setTransformation(t); a.bm$setGlide(2); a.bm$setInterpolation(3); made(d); d.addTag(PART); d.addTag("bm.td"); lv.addFreshEntity(d); x.parts.put(e.getKey(), d); more = true; continue;
			}
			d.setPos(to.x, to.y, to.z); d.setYRot(yr); if (!net.minecraft.world.item.ItemStack.matches(d.getItemStack(), it)) d.setItemStack(it);
			Transformation was = DisplayAccess.bm$transformation(d.getEntityData()); if (!was.translation().equals(t.translation()) || !was.leftRotation().equals(t.leftRotation()) || !was.scale().equals(t.scale()) || !was.rightRotation().equals(t.rightRotation())) { DisplayAccess a = (DisplayAccess) d; a.bm$setTransformation(t); a.bm$setInterpolation(3); a.bm$setInterpolationDelay(0); }
		}
		look(lv, x, f);
		if (f.at.isEmpty()) return; x.parts.entrySet().removeIf(e -> { if (f.at.containsKey(e.getKey())) return false; e.getValue().discard(); return true; }); if (more) Bodies.soon();
	}
	/** its eyes: on whichever of its parts has any (data/bmcompanion/eyes.json), and put just as that one is */
	private static java.util.Set<String> EYES;
	private static void look(ServerLevel lv, Sh x, Beat f) {
		if (EYES == null) { EYES = new java.util.HashSet<>(); try (var in = Shadows.class.getResourceAsStream("/data/bmcompanion/eyes.json")) { EYES.addAll(new com.google.gson.Gson().fromJson(new java.io.InputStreamReader(in), com.google.gson.JsonObject.class).keySet()); } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: eyes.json", e); } }
		for (var e : f.at.entrySet()) {
			var m = ((net.minecraft.world.item.ItemStack) e.getValue()[3]).get(net.minecraft.core.component.DataComponents.ITEM_MODEL); if (m == null) continue; String k = m.getPath(); while (!EYES.contains(k) && k.lastIndexOf('_') > 3) k = k.substring(0, k.lastIndexOf('_')); if (!EYES.contains(k)) continue; Display.ItemDisplay on = x.parts.get(e.getKey()); if (on == null) return;
			if (x.eyes == null || x.eyes.isRemoved()) { x.eyes = show(lv, on.position(), "dsh_eyes_" + k, 1, 0); x.eyes.setItemTransform((net.minecraft.world.item.ItemDisplayContext) e.getValue()[4]); ((DisplayAccess) x.eyes).bm$setInterpolation(3); x.eye = k; }
			else if (!x.eye.equals(k)) { net.minecraft.world.item.ItemStack it = x.eyes.getItemStack().copy(); it.set(net.minecraft.core.component.DataComponents.ITEM_MODEL, net.minecraft.resources.Identifier.fromNamespaceAndPath("bm", "dsh_eyes_" + k)); x.eyes.setItemStack(it); x.eye = k; }
			x.eyes.setPos(on.getX(), on.getY(), on.getZ()); x.eyes.setYRot(on.getYRot()); Transformation t = (Transformation) e.getValue()[2], was = DisplayAccess.bm$transformation(x.eyes.getEntityData()); if (!was.translation().equals(t.translation()) || !was.leftRotation().equals(t.leftRotation()) || !was.scale().equals(t.scale())) { DisplayAccess a = (DisplayAccess) x.eyes; a.bm$setTransformation(t); a.bm$setInterpolation(3); a.bm$setInterpolationDelay(0); } return;
		}
	}
	/** where it's drawn: down in the floor, as it comes; shaking, when it's hurt badly enough */
	private static Vec3 stands(Sh x) { double j = x.dying > 0 && x.beam == null || x.rageAt > 0 && !x.raging ? .05 : 0; return x.host.position().add((Rooms.rnd(100) - 50) / 50.0 * j, -x.sink, (Rooms.rnd(100) - 50) / 50.0 * j); }
	/** (body/Glue.beforeSend) */
	public static void each(ServerLevel lv) {
		for (Sh x : ALL) if (x.host.level() == lv && x.host.isAlive()) {
			if (x.gone > 0) continue; Vec3 at = x.host.position(), o = stands(x); if (x.limbs != null) x.limbs.each(lv, o, x.host.yBodyRot, x.tall);
			if (x.pup != null) { LivingEntity t = x.host.getTarget(); x.pup.each(lv, o, x.host.yBodyRot, Math.clamp(net.minecraft.util.Mth.wrapDegrees(x.host.getYHeadRot() - x.host.yBodyRot), -60, 60) * (float) Math.PI / 180, Life.now - x.swing < 2 || Life.now < x.blow && x.blow - Life.now > 16 && t != null); x.tall = x.pup.tall(); continue; }
			if (x.of.isAlive() && x.of.level() == lv) film(x); dress(lv, x); if (x.belly.on() && x.trunk != null && !x.trunk.isRemoved()) x.belly.each(lv, x.trunk, x.trunkOf); else x.belly.gone(); x.drip.each(lv, at, x.host.yBodyRot, x.tall, at.distanceToSqr(x.stood) > .003); x.stood = at;
		}
	}

	// ================================================================ what it does
	/** (Life, every tick) */
	static void tick(MinecraftServer s) { if (Life.now % 40 == 0) THINGS.removeIf(Entity::isRemoved); for (Sh x : List.copyOf(ALL)) try { one(x); } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: a Dread Shadow", e); end(x, false); } }
	private static void one(Sh x) {
		Mob h = x.host; if (!(h.level() instanceof ServerLevel lv)) { end(x, false); return; }
		// (some of what's done to it doesn't ask first: a follower's extra blow takes the health straight off. It still has its second half, and its end)
		if (!h.isRemoved() && !h.isAlive() && !h.entityTags().contains("bm.zqkill")) { h.deathTime = 0; if (x.dying > 0) h.setHealth(1); else if (!x.raging) { h.setHealth(h.getMaxHealth() * .5f); if (x.rageAt == 0) worse(x); } else { h.setHealth(1); x.dying = Life.now; h.setPermanentlyInvulnerable(true); } }
		if (x.p.isRemoved()) { ServerPlayer q = Life.server.getPlayerList().getPlayer(x.p.getUUID()); if (q != null) x.p = q; }
		// 8.3h: unloaded/discarded OR player already died in this fight is NEVER a win - no duel cooldown
		if (h.isRemoved() && h.getRemovalReason() != Entity.RemovalReason.KILLED && x.dying == 0) { if (Duel.diedIn(x.p, h.getUUID())) Duel.clearOnLoss(x.p, "duel"); if (x.seen) NEXT.put(x.p.getUUID(), Life.now + 600); end(x, true); return; }
		if (h.isRemoved() || !h.isAlive()) { if (Duel.diedIn(x.p, h.getUUID())) { Duel.clearOnLoss(x.p, "duel"); end(x, true); } else fell(lv, x); return; }
		// (the owner: "there seemed to be no spawn animation that gave me time to prep", "They move way too fast and don't seem choreographed": a server that's fallen behind runs its ticks all in a heap to catch up, and a whole entrance could go by in one breath. It doesn't hurry for that)
		if (Duel.rushed(lv, x.clock)) { x.born++; x.blow++; x.lunge++; x.busy++; x.rest++; x.stun++; x.maw++; x.hold++; x.gone0++; if (x.holyWrath > Life.now) x.holyWrath++; if (x.rageAt > 0) x.rageAt++; if (x.dying > 0) x.dying++; h.getNavigation().stop(); h.setDeltaMovement(0, h.getDeltaMovement().y, 0); return; } x.clock = System.nanoTime();
		if (x.wait) { lurk(lv, x); return; }
		boolean with = x.of != null && x.of.isAlive() && !x.of.isRemoved() && x.of.level() == lv && x.of.distanceTo(h) < 56, me = x.p.isAlive() && !x.p.isCreative() && !x.p.isSpectator() && x.p.distanceTo(h) < 56, there = !x.p.isRemoved() && x.p.level() == lv && (with || me || x.dying > 0);      // (6.7: whoever it copied has fainted, or gone home: then it's you)
		 x.lost = there ? 0 : x.lost + 1;
		// (the owner: "they don't vanish or flee during the day, either. If you start a fight with one and the sun comes up... They'll keep fighting you.")
		if (x.lost > 100 || Life.now - x.born > 36000) { if (x.lost > 100 && x.dying == 0 && !x.p.isCreative()) { Duel.fled(x.p, "duel"); Duel.jingle(x.p, "shadow.fled"); NEXT.put(x.p.getUUID(), Life.now + 600); } end(x, true); return; }
		if (Life.now % 20 == 0) { h.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 7, false, false)); h.setRemainingFireTicks(0); for (Mob m : x.crew) m.setNoActionTime(0); if (Life.now - x.born > COMES && x.dying == 0) syncGroupScale(lv, x); }                       // (the owner: "Ensure their own followers do not get despawned")
		int age = Life.now - x.born; if (age > COMES && x.dying == 0 && (x.rageAt == 0 || x.raging)) x.hide.each(h, Life.now < x.rest && x.verse.isEmpty() || Life.now < x.stun || x.snare != null && x.snare.busy()); x.bar.setProgress(age < COMES ? Math.clamp((age - 20) / (float) (COMES - 26), 0, 1) : Math.clamp(h.getHealth() / h.getMaxHealth(), 0, 1)); if (Life.now % 10 == 0) { for (ServerPlayer q : lv.players()) if (x.seen && q.distanceTo(h) < 48) x.bar.addPlayer(q); else x.bar.removePlayer(q); } /* (6.6: it's there from when it's seen you, as the music is) */
		if (x.dying > 0) { goes(lv, x, Life.now - x.dying); return; }
		if (age <= COMES) { comes(lv, x, age); return; }
		// (6.5b, the owner: "their own tense battle music that kicks in when they first see/target you (not simply when you're near them)": up out of the ground, after one of yours or you, and it can see you)
		if (!x.seen && h.getTarget() != null && x.p.isAlive() && h.distanceTo(x.p) < 32 && h.hasLineOfSight(x.p)) { x.seen = true; x.bar.addPlayer(x.p); music(lv, x, true); } if (x.seen && Life.now % 20 == 0) music(lv, x, true);
		if (x.seen) DuelAmbience.tickShadow(lv, h, x.p, x.raging, x.tall);
		if (!x.raging && x.rageAt == 0 && h.getHealth() <= h.getMaxHealth() * .5f) worse(x); if (x.rageAt > 0 && !x.raging) { worsens(lv, x, Life.now - x.rageAt); return; }
		if (x.raging) for (ServerPlayer q : lv.players()) if (q.distanceTo(h) < Duel.RING) Duel.nullify(q, "it", 0xE04060);      // (till it's down, or you're away)
		if (Life.now % 150 == 0) snd(lv, h.position(), "dread", 1.3, x.raging ? 1.12 : 1);
		if (x.ball != null) { x.busy = Math.max(x.busy, Life.now + 6); if (!x.ball.step()) { x.ball = null; h.setNoGravity(false); } }
		int light = lv.getBrightness(LightLayer.BLOCK, h.blockPosition()); boolean lit = light > 7;
		// smoke where its feet would be; two red points; and it burns in the light
		if (Life.now % 2 == 0) {
			lv.sendParticles(ParticleTypes.SMOKE, h.getX(), h.getY() + .1, h.getZ(), 5, .3, .06, .3, .01); lv.sendParticles(new DustParticleOptions(0x12040A, 1.9f), h.getX(), h.getY() + .15, h.getZ(), 4, .32, .08, .32, 0); if (x.eyes == null) { double r = Math.toRadians(h.yBodyRot), fx = -Math.sin(r), fz = Math.cos(r), y = h.getY() + x.tall * .84, k = Math.min(.42, x.tall * .17); for (int m = -1; m <= 1; m += 2) lv.sendParticles(new DustParticleOptions(0xFF1028, .75f), h.getX() + fx * k * 1.25 + fz * m * k * .42, y, h.getZ() + fz * k * 1.25 - fx * m * k * .42, 1, 0, 0, 0, 0); }
			if (lit) lv.sendParticles(ParticleTypes.SCULK_SOUL, h.getX(), h.getY() + x.tall * .5, h.getZ(), 1, .3, .4, .3, .02);
		}
		if (Life.now < x.holyWrath && Life.now % 3 == 0) {
			lv.sendParticles(new DustParticleOptions(0xFF2038, 1.8f), h.getX(), h.getY() + x.tall * .55, h.getZ(), 4, .45, .5, .45, 0);
			lv.sendParticles(new DustParticleOptions(0xFFE070, 1.4f), h.getX(), h.getY() + x.tall * .6, h.getZ(), 3, .4, .45, .4, 0);
			lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, h.getX(), h.getY() + x.tall * .55, h.getZ(), 3, .35, .45, .35, .14);
		}
		if (lit && Life.now % 20 == 0) { h.setInvulnerableTime(0); h.hurtServer(lv, lv.damageSources().magic(), 2 + (light - 7) * .8f); h.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 1, false, false)); if (!x.going) { x.going = true; x.p.sendOverlayMessage(Component.literal("It can't stand the light!").withColor(0xFFE08A)); } }
		if (!there) return; Duel.cow(x.p, h, null, "fl.dread"); LivingEntity t = with ? x.of : x.p; if (with && x.of.getTarget() == null && !x.of.isOrderedToSit() && Life.now % 20 == 0) x.of.setTarget(h); if (Life.now % 24 == 0) snd(lv, h.position(), "heart", .9, 1 + .3 * (1 - h.getHealth() / h.getMaxHealth()));
		// (8.0j: once battle has initiated, Golden Crosses — placed, held, or on the Rat Pack — do not stop, repel, or burn the Dread Shadow; the player must win, die, or flee)
		x.crossed = false;
		boolean you = x.p.isAlive() && !x.p.isCreative() && !x.p.isSpectator() && x.p.distanceTo(h) < 24;
		var party = Duel.partyScale(lv, h.position());
		ServerPlayer chosenPlayer = x.p;
		if (party.combatants().size() > 1) {
			chosenPlayer = party.combatants().get(Math.floorMod((Life.now - x.born) / 90, party.combatants().size()));
			you = chosenPlayer.isAlive() && chosenPlayer.distanceTo(h) < 36;
		}
		int turn = (Life.now - x.born) / 90 % 5; LivingEntity prey = you && (turn % 2 == 0 || x.raging && turn == 1 || x.eager && turn == 3) ? chosenPlayer : t;
		// 8.3i: Multi-player / multi-follower simultaneous barrage when 2+ players or 4+ followers engage!
		if ((party.players() >= 2 || party.followers() >= 4) && Life.now >= x.multiCd && x.stun < Life.now && Life.now >= x.busy && x.dying == 0) {
			x.multiCd = Life.now + Math.max(95, (x.raging ? 130 : 175) - (party.players() - 1) * 18);
			multiAssault(lv, x, party);
		}
		// 8.3i: Fair telegraphed Anti-Titan Counter against Mega/Wraithfire Axiom or Apophiss!
		if (Life.now >= x.titanCd && x.stun < Life.now && Life.now >= x.busy && x.dying == 0) {
			TamableAnimal titan = findTitan(lv, h);
			if (titan != null) {
				x.titanCd = Life.now + (x.raging ? 240 : 320);
				titanCounter(lv, x, titan);
			}
		}
		// (7.0, the owner: "don't seem to target players much ... they should be menacing enough to land hits on you while still taking out your followers (even if 3 are active)": three phrases in five are for you, four when it's enraged; and while it's busy with one of yours, something comes up out of your own shadow all the same)
		if (you && prey != x.p && Life.now >= x.jab && x.stun < Life.now && Life.now >= x.rest) { x.jab = Life.now + (x.raging ? 46 : 74) + Rooms.rnd(24); spike(lv, x, x.p); } x.prey = prey; if (h.getTarget() != prey) h.setTarget(prey);
		// (the Lightbringer: she lifts a hand, and it flinches)
		if (Life.now % 160 == 0 && !x.crossed) for (Life.S o : Life.crew(x.p)) if (o.r.key.equals("lightbringer") && o.f.isAlive() && o.f.distanceTo(h) < 12) { stop(x); x.belly().gone(); x.busy = Life.now + 40; h.setInvulnerableTime(0); h.hurtServer(lv, lv.damageSources().magic(), 6 + h.getMaxHealth() * .03f); snd(lv, h.position(), "scream", 1.3, 1.2); Vec3 a = o.f.position().add(0, 1.6, 0), b = h.position().add(0, x.tall * .6, 0); for (int i = 0; i <= 14; i++) { Vec3 q = a.lerp(b, i / 14.0); lv.sendParticles(ParticleTypes.END_ROD, q.x, q.y, q.z, 1, .03, .03, .03, 0); } lv.sendParticles(ParticleTypes.END_ROD, b.x, b.y, b.z, 24, .3, .6, .3, .12); Life.gesture(o.f, "point", 30, h.getId()); }
		if (x.belly().on()) { x.belly().pull(h, prey, n -> harm(lv, x, prey, n), 18 + 7 * Math.max(1, x.of != null && Roster.of(x.of) != null ? tier(x.p, Roster.of(x.of).key) : x.tier)); }
		TamableAnimal wh = wheel(x); if (wh != null) { Vec3 w = h.position().subtract(wh.position()).multiply(1, 0, 1); if (w.length() < 11) { w = w.lengthSqr() < .01 ? new Vec3(1, 0, 0) : w.normalize(); double k = w.length() < 6 ? .5 : .24; h.setDeltaMovement(w.x * k, h.onGround() ? .08 : h.getDeltaMovement().y, w.z * k); h.needsSync = true; h.getNavigation().stop(); if (Life.now % 4 == 0) lv.sendParticles(ParticleTypes.END_ROD, h.getX() - w.x * .7, h.getY() + x.tall * .5, h.getZ() - w.z * .7, 2, .2, .5, .2, .02); if (!x.kept) { x.kept = true; snd(lv, h.position(), "scream", 1.3, 1.1); x.p.sendOverlayMessage(Component.literal("It can't come near the wheel. It's drawing a bow.").withColor(0xFFE08A)); } } if (Life.now >= x.busy && prey.isAlive()) { face(h, prey.position()); if (Life.now >= x.lunge && h.distanceTo(prey) < 30) { x.seq++; if (Life.chance(.65)) arrows(lv, x, prey); else lances(lv, x, prey); x.lunge = x.busy + 26 + Rooms.rnd(24); } return; } }
		if (dry(lv, x, prey)) return;
		if (Life.now % 20 == 0) for (Mob m : x.crew) if (m.isAlive() && m.entityTags().contains("bm.mire")) awake(m);
		if (cornered(lv, x)) return;
		if (escapeHole(lv, x)) return;
		if (snuff(lv, x)) return;
		if (yank(lv, x)) return;
		if (x.snare == null && Life.now > x.hold) x.snare = Snare.start(lv, h, "bm.mire", "dsh_limb", "dsh_limbtip", 0xD01838, x.p, () -> x.host.isAlive() && x.dying == 0); if (x.snare == null && x.raging && Life.now > x.hold) x.snare = Snare.self(lv, h, null, 0xD01838, x.p, () -> x.host.isAlive() && x.dying == 0);
		if (x.snare != null && x.snare.busy()) { x.verse.clear(); x.busy = Math.max(x.busy, Life.now + 8); }
		if (x.snare != null && x.snare.over()) { x.hold = Life.now + x.snare.cool(); x.snare = null; }
		if (x.snare != null && x.snare.ripe() && Life.now >= x.busy && !x.crossed) { LivingEntity q = x.snare.who(); x.snare.mine = true; x.verse.clear(); x.seq++; x.busy = Life.now + 54; snd(lv, h.position(), "whisper", 1.8, .6); for (int k = 0; k < 34; k++) then(x, k, () -> { Vec3 v = q.position().subtract(h.position()).multiply(1, 0, 1); double dd = v.length(); if (dd > 2.2) step(x, v.scale(Math.min(.55, dd - 2) / dd).add(0, -.1, 0)); face(h, q.position()); }); then(x, 24, () -> arc(lv, x, 3.6)); then(x, 38, () -> { slash(lv, x, 1.45f, 1.8f); if (x.snare != null) x.snare.blow(lv, h); }); return; }
		if (x.crossed || Life.now < x.busy) { if (Life.now < x.busy) { h.getNavigation().stop(); if (prey.isAlive()) face(h, prey.position()); } return; }
		double d = h.distanceTo(prey), reach = 1.9 + (h.getBbWidth() + prey.getBbWidth()) * .5, hp = h.getHealth() / h.getMaxHealth();
		// ---- 6.7, the owner: "Make these enemies fight very choreographed": it walks round you, a little way off; it does a whole phrase, one move into the next; and it stops for breath, and that's yours
		if (x.raging && x.limbs != null && Life.now >= x.gone0 && d < 9 + x.tall) { x.gone0 = Life.now + 44 + Rooms.rnd(26); Vec3 g = floor(lv, prey.position()); stab(lv, x, g, 18, 9); }
		if (!x.verse.isEmpty()) { int k = x.verse.poll(); x.last = k; x.seq++; h.getNavigation().stop(); face(h, prey.position()); play(lv, x, prey, k); x.busy += x.raging ? 8 : 13; if (x.verse.isEmpty()) { boolean one = prey == x.p && (x.of == null || !x.of.isAlive() || x.of.distanceTo(h) > 40); boolean wrath = Life.now < x.holyWrath; double cadence = (1.0 - 0.12 * Math.max(0, x.scaledPlayers - 1)) * (x.mimicTier >= 1 ? 0.90 : 1.0) * (wrath ? .72 : 1.0); x.rest = x.busy + Math.max(14, (int) (((x.raging ? 34 : 48) - (one ? 12 : 0)) * cadence)); x.lunge = x.rest + Math.max(12, (int) (((x.raging ? 26 + Rooms.rnd(20) : 46 + Rooms.rnd(36)) / (one ? 2 : 1)) * cadence)); } return; }
		if (Life.now < x.rest) { h.getNavigation().stop(); if (Life.now % 5 == 0) lv.sendParticles(ParticleTypes.LARGE_SMOKE, h.getX(), h.getY() + x.tall * .8, h.getZ(), 2, .12, .08, .12, .01); return; }
		if (Life.now >= x.lunge && d < 22 && h.hasLineOfSight(prey)) {
			if (d < 6 && Life.now > x.maw && Life.chance(.18) && (x.pup != null ? x.pup.toothy() : x.trunk != null)) { x.maw = Life.now + 900; x.last = -1; h.getNavigation().stop(); x.belly().open(lv, h.position()); x.busy = Life.now + OwnShadow.Belly.LONG; x.lunge = x.busy + 50; ring(lv, h.position(), 6, 0x8A1024, 1.4f); return; }                    // (rare: its belly)
			boolean far = d > 7 || !prey.onGround(); int[][] can = x.raging ? far ? RAGE_FAR : RAGE_NEAR : far ? FAR : NEARBY; int[] v = can[Rooms.rnd(can.length)]; if (v[0] == x.last) v = can[Rooms.rnd(can.length)]; if (x.second == 0 && (hp < .74 || x.raging)) { x.second = 1; v = new int[] { SUN }; } else if (x.raging && x.second == 1) { x.second = 2; v = new int[] { STORM, FLURRY }; } else if (hp > .74 && !x.raging && (v[0] == MIRRORS || v[0] == SUN)) v = far ? FAR[0] : NEARBY[0];
			for (int k : v) x.verse.add(k); return;
		}
		if (d < 9 && h.onGround() && prey.isAlive()) {                                                 // (round, and round, and its eyes don't leave you)
			if (Rooms.rnd(90) == 0) x.way = -x.way; h.getNavigation().stop(); Vec3 v = prey.position().subtract(h.position()).multiply(1, 0, 1); double n = Math.max(.1, v.length()); v = v.scale(1 / n); double go = x.raging ? .13 : .09; Vec3 m = new Vec3(-v.z * x.way * go + v.x * (n - 4.6) * .07, -.08, v.x * x.way * go + v.z * (n - 4.6) * .07); double was = h.position().distanceToSqr(prey.position()); h.move(net.minecraft.world.entity.MoverType.SELF, m); if (h.horizontalCollision) x.way = -x.way; h.needsSync = true; face(h, prey.position());
		}
		if (Life.now >= x.blow && d < reach && h.hasLineOfSight(prey)) { x.blow = Life.now + Math.max(14, (lit ? 36 : x.raging ? 20 : 26) - (Life.now < x.holyWrath ? 4 : 0)); x.swing = Life.now; x.n++; blow(lv, x, prey, .8); Vec3 at = h.position(), fw = prey.position().subtract(at).multiply(1, 0, 1).normalize(); for (LivingEntity e : near(lv, at, reach + .6)) if (e != prey && e.position().subtract(at).multiply(1, 0, 1).normalize().dot(fw) > .2) blow(lv, x, e, .55); }          // (and it's a wide swing: whoever else is in front of it)
	}
	private static final int LANCES = 0, WALTZ = 1, CLAWS = 2, MIRRORS = 3, SUN = 4, ARROWS = 5, CUTS = 6, BEHIND = 7, LEAP = 8, FLURRY = 9, STORM = 10;
	private static final int[][] FAR = { { ARROWS, BEHIND, CUTS }, { LANCES, LEAP }, { LEAP, CUTS }, { WALTZ, BEHIND }, { MIRRORS }, { SUN } }, NEARBY = { { CUTS, WALTZ }, { BEHIND, CUTS, LEAP }, { CLAWS, LEAP }, { CUTS, BEHIND, LANCES }, { MIRRORS }, { WALTZ, CUTS } };
	private static final int[][] RAGE_FAR = { { BEHIND, FLURRY }, { ARROWS, LEAP, CUTS, STORM }, { LANCES, BEHIND, CUTS }, { LEAP, STORM, FLURRY }, { SUN }, { MIRRORS, FLURRY } }, RAGE_NEAR = { { CUTS, FLURRY }, { STORM, CUTS, BEHIND }, { BEHIND, CUTS, LEAP, STORM }, { WALTZ, FLURRY }, { CLAWS, LEAP, CUTS }, { FLURRY, SUN }, { MIRRORS, STORM } };
	private static void play(ServerLevel lv, Sh x, LivingEntity t, int k) {
		switch (k) { case LANCES -> lances(lv, x, t); case WALTZ -> waltz(lv, x, t); case CLAWS -> claws(lv, x, t); case MIRRORS -> mirrors(lv, x, t); case ARROWS -> arrows(lv, x, t); case CUTS -> cuts(lv, x, t); case BEHIND -> behind(lv, x, t); case LEAP -> leap(lv, x, t); case FLURRY -> flurry(lv, x, t); case STORM -> storm(lv, x, t); default -> sun(lv, x, t); }
	}

	// ================================================================ how it comes (the owner: "really cool battle start animations and battle death animations. With black/red fire, goopy sludge, and spooky ambience")
	/** (Duel) somebody's shot at it, where it stood */
	static void poke(LivingEntity e) { for (Sh x : ALL) if (x.host == e && x.wait) x.poked = true; }
	private static final int COMES = 82;
	private static void comes(ServerLevel lv, Sh x, int k) {
		Mob h = x.host; Vec3 c = h.position(); h.getNavigation().stop(); h.setDeltaMovement(0, Math.min(0, h.getDeltaMovement().y), 0); if (x.p.isAlive()) face(h, x.p.position()); double full = x.tall + .4;
		if (k >= 6 && k < 38 && (k - 6) % 4 == 0) { int i = (k - 6) / 4; double a = i * Math.PI / 4 + Math.toRadians(h.yBodyRot); Vec3 g = floor(lv, c.add(Math.cos(a) * 5, 0, Math.sin(a) * 5)); Duel.rise(lv, g, "dsh_blaze", 1.7f, COMES + 10 - k); snd(lv, g, "blaze", 1.1, .7 + i * .05); snd(lv, c, "hit", .5, .5); }      // (eight fires, one after another, all the way round)
		if (k == 26 || k == 38 || k == 50) { snd(lv, c, "ooze", 1.8, .7 + k * .004); for (int i = 0; i < 4; i++) { double a = i * 1.571 + k; Duel.rise(lv, floor(lv, c.add(Math.cos(a) * (1.2 + k * .02), 0, Math.sin(a) * (1.2 + k * .02))), "dsh_ooze", .7f + k * .008f, 14); } }
		if (k > 22 && k % 2 == 0) lv.sendParticles(ParticleTypes.SQUID_INK, c.x, c.y + .1, c.z, 6, .5, .05, .5, .04); if (k > 24 && k % 12 == 0) snd(lv, c, "heart", 1.6, .8 + k * .005);
		x.sink = x.idled && k < 14 ? (float) (full * Math.pow(k / 14.0, 1.6)) : k < 22 ? (float) full : (float) (full * Math.pow(1 - Math.min(1, (k - 22) / 40.0), 1.5));                    // (and up it comes, not quickly)
		if (k == 66) {
			x.sink = 0; x.swing = Life.now; snd(lv, c, "scream", 2.2, .85); Shadows.run(lv, c, "playsound minecraft:entity.generic.explode hostile @a[distance=..40] ~ ~ ~ 0.5 0.6"); for (int i = 1; i <= 9; i++) { int q = i; Duo.later(i, () -> { ring(lv, c, q * .9, 0xFF1028, 1.8f); ring(lv, c, q * .9 - .4, 0x12040A, 2.4f); }); }
			for (LivingEntity e : near(lv, c, 5)) { Vec3 v = e.position().subtract(c).multiply(1, 0, 1).normalize(); e.setDeltaMovement(v.x * .9, .35, v.z * .9); e.syncVelocity = true; } if (x.p.isAlive() && h.distanceTo(x.p) < 32) { x.seen = true; x.bar.addPlayer(x.p); music(lv, x, true); Duel.title(lv, c, "Dread Shadow", "It has " + x.name + "'s shape", 0xD01838); }
		}
		if (k == COMES) { h.setPermanentlyInvulnerable(false); x.sink = 0; x.lunge = Life.now + 24; if (x.p.isAlive() && h.getTarget() == null) h.setTarget(x.of.isAlive() ? x.of : x.p); }
	}
	// ================================================================ how it gets worse (the owner: "Dread shadow fights should transition into a phase 2... They permanently nullify blessings in this (until the player escapes or defeats them). And they become enraged")
	private static final int TURNS = 118;
	private static void worse(Sh x) { if (x.snare != null) x.snare.let(true); x.rageAt = Life.now; x.verse.clear(); stop(x); x.belly().gone(); x.host.setPermanentlyInvulnerable(true); x.busy = Life.now + TURNS; if (x.host.level() instanceof ServerLevel lv) { music(lv, x, false); snd(lv, x.host.position(), "scream", 2, .7); DuelAmbience.pulseShadow(lv, x.host, x.p, true); } }
	/** the owner: "a proper transition animation to phase 2": it melts, all of it, and there's only the pool; and it's quiet; and then hands, and then arms, that aren't hands or arms, and it pulls itself back out by them */
	private static void worsens(ServerLevel lv, Sh x, int k) {
		Mob h = x.host; Vec3 c = h.position(); h.getNavigation().stop(); h.setDeltaMovement(0, Math.min(0, h.getDeltaMovement().y), 0); double full = x.tall + .4;
		x.sink = (float) (k < 14 ? x.tall * .2 * k / 14 : k < 44 ? x.tall * .2 + (full - x.tall * .2) * Math.pow((k - 14) / 30.0, 1.5) : k < 78 ? full : k < 98 ? full * Math.pow(1 - (k - 78) / 20.0, 1.4) : 0);
		if (k == 1) { Display.ItemDisplay pool = show(lv, c.add(0, .05, 0), "dsh_pool", .1f, 0); x.held.add(pool); for (int t = 0; t < 104; t++) { int q = t; Duo.later(t, () -> { if (!pool.isRemoved()) turn(pool, (float) (q < 44 ? .3 + q * .06 : q < 96 ? 2.95 + Math.sin(q * .4) * .12 : 2.95 * (104 - q) / 8.0), new org.joml.Quaternionf().rotateY(q * .02f)); }); } Duo.later(104, () -> { pool.discard(); x.held.remove(pool); }); }
		if (java.util.Set.of(6, 18, 30, 42, 58, 66, 73, 79, 84, 88, 92).contains(k)) { snd(lv, c, "heart", 2, .7 + k * .008); lv.sendParticles(new DustParticleOptions(0xFF1028, 2.2f), c.x, c.y + .5, c.z, 22, .5, .2, .5, 0); }
		if (k % 6 == 0 && k < 44) { double a = k * 1.1, r = .5 + k * .04; Vec3 g = floor(lv, c.add(Math.cos(a) * r, 0, Math.sin(a) * r)); Duel.rise(lv, g, k % 12 == 0 ? "dsh_ooze" : "dsh_blaze", .9f + k * .01f, 22); snd(lv, g, "ooze", 1.2, .6 + k * .006); lv.sendParticles(ParticleTypes.SQUID_INK, c.x, c.y + x.tall * .5 * (1 - k / 44.0), c.z, 8, .3, .3, .3, .06); }
		if (k == 48) x.p.sendOverlayMessage(Component.literal("...Is it over?").withColor(0xB8B0C8));
		if (k >= 58 && k < 76 && k % 3 == 0) { double a = k * .74, r = 1.2 + (k % 2) * .8; Vec3 g = floor(lv, c.add(Math.cos(a) * r, 0, Math.sin(a) * r)); Duel.rise(lv, g, "dsh_hand", 1.1f, 30); snd(lv, g, "hands", 1.2, .8 + Rooms.rnd(40) / 100.0); }                       // (hands)
		if (k == 70) { x.limbs = new Limbs(Math.min(6, 4 + (x.tall > 2.6 ? 2 : 0)), "dsh_limb", "dsh_limbtip", .8f); x.limbs.grown = .1f; snd(lv, c, "lash", 2, .6); }
		if (k >= 74 && k < 92 && k % 4 == 2) { double a = (k - 74) / 4 * 1.571 + .4; Vec3 g = floor(lv, c.add(Math.cos(a) * 3.2, 0, Math.sin(a) * 3.2)); x.limbs.strike(g, 8); Duo.later(8, () -> { snd(lv, g, "lash", 1.6, .7); AxiomFight.dust(lv, g, .8, 12); }); }                    // (and it gets a grip, one at a time, all the way round)
		if (k > 78 && k < 98) for (int i = 0; i < 5; i++) { double a = k * .21 + i * 1.257, r = 7 * (1 - (k % 19) / 19.0) + .4; lv.sendParticles(new DustParticleOptions(i % 2 == 0 ? 0x14040A : 0xFF1028, 1.8f), c.x + Math.cos(a) * r, c.y + .2 + (7 - r) * .22, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0); }
		if (k == 100) {
			if (x.seen) music(lv, x, true); x.sink = 0; x.gone0 = Life.now + 60; snd(lv, c, "scream", 3, .65); snd(lv, c, "lash", 2, .7); lv.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y + x.tall * .6, c.z, 3, .6, .5, .6, 0); lv.sendParticles(ParticleTypes.SQUID_INK, c.x, c.y + x.tall * .7, c.z, 60, .3, .3, .3, .35);
			for (int i = 1; i <= 12; i++) { int q = i; Duo.later(i, () -> { ring(lv, c, q, 0xFF1028, 2f); ring(lv, c, q - .5, 0x12040A, 2.6f); }); } for (int i = 0; i < 6; i++) { double a = i * Math.PI / 3; Duel.rise(lv, floor(lv, c.add(Math.cos(a) * 3.4, 0, Math.sin(a) * 3.4)), "dsh_blaze", 2.2f, 26); }
			for (LivingEntity e : near(lv, c, 7)) { Vec3 v = e.position().subtract(c).multiply(1, 0, 1).normalize(); e.setDeltaMovement(v.x * 1.3, .45, v.z * 1.3); e.syncVelocity = true; }
			Duel.title(lv, c, "Enraged", "Your blessings can't reach you", 0xFF2038); x.bar.setName(Component.literal(h.getCustomName().getString() + ", Enraged").withColor(0xFF2038)); x.bar.setCreateWorldFog(true); set(h, Attributes.MOVEMENT_SPEED, .28); dim(lv, c);
			// (no more of them, now or ever. The owner: "Don't let a mire respawn in phase 2. Shadows and Elite are hard on their own. Also limit them to 2 champion/bioengineered mobs. With no more spawning. So a convey of 4")
		}
		if (k >= TURNS) { x.raging = true; h.setPermanentlyInvulnerable(false); x.busy = x.rest = 0; x.lunge = Life.now + 6; x.hold = Life.now + 300; x.second = Math.max(1, x.second); x.last = -1; if (x.seen) music(lv, x, true); }
	}
	// ================================================================ and how it goes (the owner: "a beam of holy light falling from the heavens to eradicate it (in its defeated animation), implying the Divine One permanently eradicated that shadow")
	private static void goes(ServerLevel lv, Sh x, int k) {
		Mob h = x.host; Vec3 c = h.position(); h.getNavigation().stop(); h.setNoGravity(false); h.setDeltaMovement(0, Math.min(0, h.getDeltaMovement().y), 0);
		if (k <= 1) { if (x.snare != null) x.snare.let(true); x.verse.clear(); stop(x); x.belly().gone(); music(lv, x, false); snd(lv, c, "scream", 2.4, .8); for (Mob m : x.crew) if (m.isAlive()) m.setTarget(null); }
		if (k < 58) {                                                                                 // (it won't have it)
			x.sink = (float) (x.tall * .28 * Math.min(1, k / 26.0)); if (k % 4 == 0) { double a = k * 2.4, r = .4 + (k % 12) * .1; Duel.rise(lv, c.add(Math.cos(a) * r, 0, Math.sin(a) * r), "dsh_blaze", .8f + (k % 3) * .3f, 9); } if (k % 11 == 0) { snd(lv, c, "ooze", 1.8, .6); Duel.rise(lv, floor(lv, c.add(Math.cos(k) * 1.8, 0, Math.sin(k) * 1.8)), "dsh_ooze", 1.1f, 16); snd(lv, c, "blaze", 1, .7); }
			if (x.limbs != null && k % 7 == 2 && k < 44) { double a = Rooms.rnd(628) / 100.0; x.limbs.strike(floor(lv, c.add(Math.cos(a) * 3.4, 0, Math.sin(a) * 3.4)), 6); snd(lv, c, "lash", 1, .8 + Rooms.rnd(40) / 100.0); } lv.sendParticles(ParticleTypes.SQUID_INK, c.x, c.y + x.tall * .5, c.z, 3, .3, .4, .3, .08);
		}
		if (k == 34) { x.halo = show(lv, c.add(0, .08, 0), "dsh_halo", .05f, 0); bright(x.halo); run(lv, c, "playsound minecraft:block.beacon.power_select master @a[distance=..40] ~ ~ ~ 1.2 0.7"); }
		if (k > 34 && k < 60) { size(x.halo, .05f + (k - 34) * .075f); for (int i = 0; i < 4; i++) lv.sendParticles(ParticleTypes.END_ROD, c.x + (Rooms.rnd(400) - 200) / 100.0, c.y + 3 + Rooms.rnd(700) / 100.0, c.z + (Rooms.rnd(400) - 200) / 100.0, 0, 0, -.35, 0, 1); }
		if (k == 46) { if (x.limbs != null) x.limbs.limp = true; x.beam = show(lv, c, "dsh_beam", .01f, 0); bright(x.beam); column(x.beam, .12f, 3.4f, 3); }                                                                                              // (first a thread of it)
		if (k == 60) {
			snd(lv, c, "holy", 4, 1); run(lv, c, "playsound minecraft:entity.lightning_bolt.thunder weather @a[distance=..64] ~ ~ ~ 1.6 1.3"); column(x.beam, 2.3f, 3.4f, 3); lv.sendParticles(ParticleTypes.END_ROD, c.x, c.y + 1.5, c.z, 1, 0, 0, 0, 0); lv.sendParticles(ParticleTypes.END_ROD, c.x, c.y + 1, c.z, 160, .5, 1.2, .5, .35);
			for (int i = 1; i <= 14; i++) { int q = i; Duo.later(i, () -> { ring(lv, c, q * .8, 0xFFF0B8, 2f); ring(lv, c, q * .8 - .3, 0xFFFFFF, 1.4f); }); } x.cross = show(lv, c.add(0, x.tall + 5, 0), "dsh_cross", .05f, x.p.isAlive() ? (float) Math.toDegrees(Math.atan2(-(x.p.getX() - c.x), x.p.getZ() - c.z)) : 0); bright(x.cross); if (x.limbs != null) { x.limbs.gone(); x.limbs = null; }
			for (Mob m : x.crew) if (m.isAlive() && !m.entityTags().contains("bm.mire") && m.distanceTo(h) < 24) { lv.sendParticles(ParticleTypes.END_ROD, m.getX(), m.getY() + 1, m.getZ(), 20, .3, .6, .3, .1); m.setInvulnerableTime(0); m.hurtServer(lv, lv.damageSources().magic(), m.getMaxHealth() * .6f); }          // (and what it brought feels it, too)
		}
		if (k > 60 && k < 98) { x.sink = (float) (x.tall * .28 * Math.max(-.6, 1 - (k - 60) / 12.0)); if (k < 70) size(x.cross, (k - 60) * .25f); lv.sendParticles(ParticleTypes.END_ROD, c.x, c.y + .4, c.z, 7, .45, .3, .45, .02); for (int i = 0; i < 5; i++) { double a = k * .4 + i * 1.257, r = 1.5; lv.sendParticles(new DustParticleOptions(0xFFE8A0, 1.4f), c.x + Math.cos(a) * r, c.y + (k * .13 + i * .7) % 4.5, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0); } if (k % 6 == 0) column(x.beam, 2.3f + (k % 12 == 0 ? .25f : 0), 3.4f, 5); }
		if (k == 84) { x.gone = 1; lv.sendParticles(ParticleTypes.END_ROD, c.x, c.y + x.tall * .5, c.z, 220, .25, x.tall * .3, .25, .16); lv.sendParticles(ParticleTypes.WHITE_ASH, c.x, c.y + 1, c.z, 60, .5, 1, .5, .02); body(x, false); run(lv, c, "playsound minecraft:block.amethyst_block.resonate master @a[distance=..40] ~ ~ ~ 2 1.2"); }                                   // (there's nothing left of it to come back)
		if (k == 100) { column(x.beam, .04f, 3.4f, 12); size(x.halo, .3f); } if (k > 100 && k < 112) size(x.cross, Math.max(.01f, 2.4f * (1 - (k - 100) / 12f)));
		if (k >= 114) { for (Display d : new Display[] { x.beam, x.halo, x.cross, x.rift }) if (d != null) d.discard(); x.host.setPermanentlyInvulnerable(false); fell(lv, x); }
	}
	private static void bright(Display d) { ((DisplayAccess) d).bm$setBrightness(new net.minecraft.util.Brightness(15, 15)); }
	static void column(Display d, float wide, float high, int ticks) { if (d == null || d.isRemoved()) return; DisplayAccess a = (DisplayAccess) d; a.bm$setTransformation(new Transformation(new org.joml.Vector3f(0, high * 8, 0), NO, new org.joml.Vector3f(wide, high * 16, wide), NO)); a.bm$setInterpolation(ticks); a.bm$setInterpolationDelay(0); }
	/** all of what you see of it */
	private static void body(Sh x, boolean keep) { for (Display d : x.parts.values()) d.discard(); x.parts.clear(); if (x.pup != null) x.pup.gone(); if (x.eyes != null) x.eyes.discard(); x.drip.gone(); x.belly.gone(); if (x.limbs != null) { x.limbs.gone(); x.limbs = null; } }

	// ================================================================ its new moves
	private static void step(Sh x, Vec3 v) { x.host.move(net.minecraft.world.entity.MoverType.SELF, v); x.host.needsSync = true; }
	/** what a cut looks like: a crescent, on edge or over, that opens as it goes */
	private static void slash(ServerLevel lv, Sh x, float roll, float k) { Mob h = x.host; double r = Math.toRadians(h.yBodyRot); Vec3 f = new Vec3(-Math.sin(r), 0, Math.cos(r)), a = h.position().add(0, x.tall * .5, 0).add(f.scale(.5)); Display.ItemDisplay d = show(lv, a, "dsh_moon", .1f, h.yBodyRot + 180); x.held.add(d); x.swing = Life.now; snd(lv, a, "moon", 1.1, 1.15 + Rooms.rnd(20) / 100.0); for (int i = 1; i <= 5; i++) { int q = i; Duo.later(i, () -> { if (d.isRemoved()) return; Vec3 w = a.add(f.scale(q * .42)); d.setPos(w.x, w.y, w.z); turn(d, k * (.45f + q * .14f), new org.joml.Quaternionf().rotateZ(roll)); }); } Duo.later(7, d::discard); for (int i = 0; i < 16; i++) { double u = (i / 15.0 - .5) * 2.2; Vec3 w = a.add(f.scale(1.9 * Math.cos(u))).add(-f.z * Math.sin(u) * 1.9 * Math.cos(roll), Math.sin(u) * 1.9 * Math.sin(roll), f.x * Math.sin(u) * 1.9 * Math.cos(roll)); lv.sendParticles(new DustParticleOptions(i % 3 == 0 ? 0xFF1028 : 0x1A0610, 1.5f), w.x, w.y, w.z, 1, 0, 0, 0, 0); } }
	/** whoever's in front of it, that near */
	private static List<LivingEntity> front(ServerLevel lv, Sh x, double r) { Mob h = x.host; double a = Math.toRadians(h.yBodyRot); Vec3 f = new Vec3(-Math.sin(a), 0, Math.cos(a)); List<LivingEntity> l = new ArrayList<>(near(lv, h.position(), r)); l.removeIf(e -> { Vec3 v = e.position().subtract(h.position()).multiply(1, 0, 1); return v.length() > 1.1 && v.normalize().dot(f) < .3; }); return l; }
	private static void arc(ServerLevel lv, Sh x, double r) { Mob h = x.host; double b = Math.toRadians(h.yBodyRot) + Math.PI / 2; Vec3 c = h.position(); for (int i = -7; i <= 7; i++) { double a = b + i * .165; lv.sendParticles(new DustParticleOptions(0xFF1028, 1.1f), c.x + Math.cos(a) * r, c.y + .12, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0); } }
	// ---- CUTS: in, and across; and back; and then, a beat late, straight down
	private static void cuts(ServerLevel lv, Sh x, LivingEntity t) {
		int n = x.raging ? 4 : 3, gap = x.raging ? 11 : 14; x.busy = Life.now + n * gap + 16; Mob h = x.host;
		for (int s = 0; s < n; s++) { boolean end = s == n - 1; int st = s, t0 = s * gap + (end ? 8 : 0);
			then(x, t0 + 1, () -> { face(h, t.position()); arc(lv, x, end ? 3.9 : 3.3); if (end) { snd(lv, h.position(), "draw", 1, 1.6); lv.sendParticles(ParticleTypes.LARGE_SMOKE, h.getX(), h.getY() + x.tall + .3, h.getZ(), 8, .2, .1, .2, .01); } });
			for (int k = 3; k < 7; k++) then(x, t0 + k, () -> { Vec3 v = t.position().subtract(h.position()).multiply(1, 0, 1); double d = v.length(); if (d > 2) step(x, v.scale(Math.min(1.05, d - 1.9) / d).add(0, -.1, 0)); lv.sendParticles(new DustParticleOptions(0x1A0610, 2f), h.getX(), h.getY() + x.tall * .4, h.getZ(), 5, .2, .4, .2, 0); });
			then(x, t0 + 8, () -> { slash(lv, x, end ? 1.45f : st % 2 == 0 ? .45f : -.45f, end ? 1.5f : 1.15f); for (LivingEntity e : front(lv, x, end ? 3.9 : 3.3)) { harm(lv, x, e, end ? 15 : 8); Vec3 v = e.position().subtract(h.position()).multiply(1, 0, 1).normalize().scale(end ? .9 : .25); e.setDeltaMovement(v.x, end ? .4 : .12, v.z); e.syncVelocity = true; } if (end) { Vec3 c = h.position(); double b = Math.toRadians(h.yBodyRot) + Math.PI / 2; for (int i = 1; i <= 6; i++) { int q = i; Duo.later(i, () -> { Vec3 g = floor(lv, c.add(Math.cos(b) * q * 1.1, 0, Math.sin(b) * q * 1.1)); Duel.rise(lv, g, "dsh_blaze", .7f, 6); }); } AxiomFight.dust(lv, h.position(), 1.6, 16); } });
		}
	}
	// ---- BEHIND: it's not there. It's never there. You've time to hear it
	private static void behind(ServerLevel lv, Sh x, LivingEntity t) {
		x.busy = Life.now + 38; Mob h = x.host; Vec3 was = h.position(); lv.sendParticles(ParticleTypes.LARGE_SMOKE, was.x, was.y + x.tall * .5, was.z, 26, .3, .6, .3, .02); snd(lv, was, "mirror", .9, 1.3); for (int k = 0; k < 5; k++) { int q = k; then(x, k, () -> x.sink = (float) (x.tall + .3) * (q + 1) / 5f); }
		then(x, 9, () -> { double r = Math.toRadians(t.getYHeadRot()); Vec3 b = floor(lv, t.position().add(Math.sin(r) * 2.3, 0, -Math.cos(r) * 2.3)); if (!lv.noCollision(h, h.getDimensions(h.getPose()).makeBoundingBox(b.add(0, .05, 0)))) b = floor(lv, t.position().add(-Math.sin(r) * 2.3, 0, Math.cos(r) * 2.3)); if (Math.abs(b.y - t.getY()) < 3 && lv.noCollision(h, h.getDimensions(h.getPose()).makeBoundingBox(b.add(0, .05, 0)))) h.teleportTo(b.x, b.y, b.z); face(h, t.position()); snd(lv, h.position(), "whisper", 1.5, 1.5); lv.sendParticles(ParticleTypes.SQUID_INK, h.getX(), h.getY() + .2, h.getZ(), 18, .4, .1, .4, .05); });
		for (int k = 10; k < 16; k++) { int q = k; then(x, k, () -> x.sink = (float) (x.tall + .3) * Math.max(0, 15 - q) / 5f); } then(x, 13, () -> arc(lv, x, 3.4));
		then(x, 22, () -> { x.sink = 0; slash(lv, x, .1f, 1.5f); for (LivingEntity e : front(lv, x, 3.5)) { harm(lv, x, e, 13); Vec3 v = e.position().subtract(h.position()).multiply(1, 0, 1).normalize(); e.setDeltaMovement(v.x * .7, .3, v.z * .7); e.syncVelocity = true; } });
	}
	// ---- THE LEAP: up; there's a ring where it's coming down; and there it is
	private static void leap(ServerLevel lv, Sh x, LivingEntity t) {
		int up = x.raging ? 17 : 22; x.busy = Life.now + up + 24; Mob h = x.host; Vec3 a = h.position(); Vec3[] b = { floor(lv, t.position()) }; snd(lv, a, "lash", 1.4, .7); h.setNoGravity(true); AxiomFight.dust(lv, a, 1.2, 14);
		for (int k = 1; k <= up; k++) { int q = k; then(x, k, () -> { if (q == up / 2) b[0] = floor(lv, t.position()); double u = q / (double) up; Vec3 w = a.lerp(b[0], u).add(0, Math.sin(u * Math.PI) * 5.5, 0); if (lv.noCollision(h, h.getDimensions(h.getPose()).makeBoundingBox(w))) h.teleportTo(w.x, w.y, w.z); h.setDeltaMovement(Vec3.ZERO); face(h, t.position()); if (q % 2 == 0 && q >= up / 2) ring(lv, b[0], 3.2, 0xFF1028, 1.3f); lv.sendParticles(ParticleTypes.LARGE_SMOKE, w.x, w.y + .4, w.z, 2, .2, .2, .2, .01); }); }
		then(x, up + 1, () -> { h.setNoGravity(false); Vec3 c = floor(lv, h.position()); x.swing = Life.now; snd(lv, c, "claw", 2, .7); run(lv, c, "playsound minecraft:entity.generic.explode hostile @a[distance=..40] ~ ~ ~ 0.6 0.7"); AxiomFight.dust(lv, c, 3, 40); for (int i = 0; i < 8; i++) { double w = i * Math.PI / 4; Duel.rise(lv, floor(lv, c.add(Math.cos(w) * 2.4, 0, Math.sin(w) * 2.4)), i % 2 == 0 ? "dsh_ooze" : "dsh_blaze", 1.1f, 8); } for (LivingEntity e : near(lv, c, 3.3)) { harm(lv, x, e, 15); Vec3 v = e.position().subtract(c).multiply(1, 0, 1).normalize(); e.setDeltaMovement(v.x * .8, .6, v.z * .8); e.syncVelocity = true; } });
	}
	// ---- THE FLURRY (the owner: "Give them a shadow hand flurry attack"): the split opens behind it, and it's full of hands. Never stand still; and when they stop, jump back
	private static void flurry(ServerLevel lv, Sh x, LivingEntity t) {
		int n = 20; x.busy = Life.now + 18 + n * 3 + 34; Mob h = x.host; double r0 = Math.toRadians(h.yBodyRot); Vec3 back = h.position().add(Math.sin(r0) * .9, x.tall * .62, -Math.cos(r0) * .9); Display.ItemDisplay[] gate = { show(lv, back, "dsh_rift", .1f, h.yBodyRot) }; x.held.add(gate[0]); snd(lv, back, "sun", 1.2, 1.9); snd(lv, back, "whisper", 1.6, .7);
		for (int k = 1; k <= 14; k++) { int q = k; then(x, k, () -> { face(h, t.position()); turn(gate[0], q * .13f, new org.joml.Quaternionf().rotateX(1.571f)); if (q % 3 == 0) { double b = Math.toRadians(h.yBodyRot) + Math.PI / 2; for (int m = -1; m <= 1; m += 2) for (double w = 1.5; w < 11; w += .7) lv.sendParticles(new DustParticleOptions(0xFF1028, .9f), h.getX() + Math.cos(b + m * .3) * w, h.getY() + .12, h.getZ() + Math.sin(b + m * .3) * w, 1, 0, 0, 0, 0); } }); }
		for (int i = 0; i < n; i++) { int q = i; then(x, 16 + i * 3, () -> {
			if (!t.isAlive()) return; face(h, t.position()); double r = Math.toRadians(h.yBodyRot), sd = (q % 2 == 0 ? 1 : -1) * (.4 + Rooms.rnd(100) / 90.0), hi = x.tall * .45 + Rooms.rnd(100) / 100.0 * x.tall * .75; Vec3 a = h.position().add(-Math.cos(r) * sd + Math.sin(r) * .6, hi, -Math.sin(r) * sd - Math.cos(r) * .6), b = t.position().add((Rooms.rnd(100) - 50) / 70.0, t.getBbHeight() * (.25 + Rooms.rnd(60) / 100.0), (Rooms.rnd(100) - 50) / 70.0), v = b.subtract(a); double L = Math.min(11, v.length() + .8); Vec3 w = v.normalize(); Display.ItemDisplay d = show(lv, a, "dsh_hand", .2f, 0); x.held.add(d); turn(d, .95f, aim(w).rotateZ((q % 5 - 2) * .5f)); if (q % 2 == 0) snd(lv, a, "hands", 1, .85 + q * .02); if (q % 5 == 0) x.swing = Life.now; boolean[] hit = { false };
			for (int k = 1; k <= 9; k++) { int u = k; Duo.later(k, () -> { if (d.isRemoved()) return; double g = u <= 5 ? u / 5.0 : (9 - u) / 4.0; Vec3 p1 = a.add(w.scale(L * g)), p0 = a.add(w.scale(L * Math.max(0, u - 1) / 5.0)); d.setPos(p1.x, p1.y, p1.z); lv.sendParticles(new DustParticleOptions(u % 2 == 0 ? 0x14060E : 0x8A0A1E, 1.3f), p1.x, p1.y, p1.z, 1, .05, .05, .05, 0); if (u <= 5 && !hit[0]) for (LivingEntity e : near(lv, p1, 2.5)) if (e.getBoundingBox().inflate(.25).clip(p0, p1).isPresent()) { hit[0] = true; harm(lv, x, e, 5); break; } if (u == 9) d.discard(); }); }
		}); }
		int e0 = 16 + n * 3 + 2; Vec3[] c = { null }; for (int k = 0; k < 16; k += 2) { int q = k; then(x, e0 + k, () -> { if (c[0] == null) { c[0] = floor(lv, t.position()); snd(lv, c[0], "draw", 1.4, .8); } ring(lv, c[0], 2.1, q % 4 == 0 ? 0xFF1028 : 0x8A0A1E, 1.4f); }); }
		then(x, e0 + 8, () -> { double b = Math.toRadians(h.yBodyRot); for (int m = -1; m <= 1; m += 2) { Vec3 sd = new Vec3(-Math.cos(b) * m, 0, -Math.sin(b) * m), a = c[0].add(sd.scale(4.2)).add(0, 1.1, 0); Display.ItemDisplay d = show(lv, a, "dsh_hand", .4f, 0); x.held.add(d); turn(d, 2.6f, aim(sd.scale(-1)).rotateZ(m * 1.4f)); for (int k = 1; k <= 10; k++) { int q = k; Duo.later(k, () -> { if (d.isRemoved()) return; Vec3 w = a.subtract(sd.scale(q < 5 ? 0 : (q - 4) / 6.0 * 3.4)); d.setPos(w.x, w.y, w.z); }); } Duo.later(18, d::discard); } });
		then(x, e0 + 18, () -> { gate[0].discard(); snd(lv, c[0], "claw", 2, .8); snd(lv, c[0], "burst", 1, 1.5); lv.sendParticles(ParticleTypes.SQUID_INK, c[0].x, c[0].y + 1, c[0].z, 40, .3, .5, .3, .25); for (LivingEntity e : near(lv, c[0], 2.1)) { harm(lv, x, e, 16); e.setDeltaMovement(0, .7, 0); e.syncVelocity = true; } });
	}
	// ---- THE TENTACLES: one at a time, wherever you were; and then all of them, round, along the ground. Jump
	private static void stab(ServerLevel lv, Sh x, Vec3 g, int wind, double n) {
		if (x.limbs == null || !x.limbs.strike(g, wind)) return; for (int k = 0; k < wind; k += 3) { int q = k; Duo.later(k, () -> { ring(lv, g, 1.2, 0xFF1028, 1.1f); ring(lv, g, 1.2 * (1 - q / (double) wind), 0x2A0410, 1.5f); }); }
		Duo.later(wind + 1, () -> { if (!ALL.contains(x) || x.dying > 0) return; snd(lv, g, "lash", 1.4, .85 + Rooms.rnd(30) / 100.0); lv.sendParticles(ParticleTypes.SQUID_INK, g.x, g.y + .2, g.z, 14, .2, .1, .2, .14); AxiomFight.dust(lv, g, .8, 10); for (LivingEntity e : near(lv, g, 1.2)) { limb(lv, x, e, n); e.setDeltaMovement(0, .35, 0); e.syncVelocity = true; } });
	}
	private static void storm(ServerLevel lv, Sh x, LivingEntity t) {
		if (x.limbs == null) { claws(lv, x, t); return; } Mob h = x.host; x.busy = Life.now + 96; snd(lv, h.position(), "scream", 1.1, 1.3); for (int i = 0; i < 6; i++) { int q = i; then(x, 4 + i * 7, () -> { if (t.isAlive()) stab(lv, x, floor(lv, t.position().add(t.getDeltaMovement().multiply(q % 2 * 7, 0, q % 2 * 7))), 14, 10); }); }
		for (int k = 52; k < 66; k += 2) then(x, k, () -> ring(lv, h.position(), 5.2, 0xFF1028, 1.5f)); then(x, 52, () -> { if (x.limbs != null) x.limbs.sweep(14, 14); for (ServerPlayer q : lv.players()) if (q.distanceTo(h) < 9) q.sendOverlayMessage(Component.literal("Jump!").withColor(0xFF5A6A)); });
		java.util.Set<LivingEntity> had = new java.util.HashSet<>(); for (int k = 66; k < 80; k++) { int q = k; then(x, k, () -> { if (q % 5 == 1) snd(lv, h.position(), "lash", 1.5, .8); for (LivingEntity e : near(lv, h.position(), 5.4)) if (e.getY() < h.getY() + .45 && e.onGround() && had.add(e)) { limb(lv, x, e, 12); Vec3 v = e.position().subtract(h.position()).multiply(1, 0, 1).normalize(); e.setDeltaMovement(v.x * .7, .45, v.z * .7); e.syncVelocity = true; } }); }
	}
	private static void face(Mob h, Vec3 to) { float y = (float) Math.toDegrees(Math.atan2(-(to.x - h.getX()), to.z - h.getZ())); h.setYRot(y); h.yBodyRot = y; h.setYHeadRot(y); }
	private static void stop(Sh x) { if (x.grab != null) { x.grab.gone(); x.grab = null; x.high = 0; } x.seq++; x.verse.clear(); if (x.ball != null) { x.ball.over = true; x.ball.d.discard(); x.ball = null; } for (Display d : x.held) d.discard(); x.held.clear(); x.host.setNoGravity(false); }
	/** 7.9d, the owner: "a Dread Shadow's mire should immediately activate instead of waiting for the player to approach": it's up, and it stays up */
	private static void awake(Mob q) { runAs(q, "scoreboard players set @s bm.mq 0"); runAs(q, "execute if score @s bm.ms matches 0 run function bm:p246/rise0"); }
	/** 7.9d, the owner: "a reasonable counter to ethereal and wraithfire forms (it has a cooldown but can be devastating to players and followers alike; players can also dodge or move their followers out of the way with the R key)". THE SNUFFING: it puts a hand up to whoever's brightest; a ring's round them, and goes with them for a second; then it's
	 *  where it is for a second and a half, going white; and the dark comes down on it, all at once. Nobody in the ring, nobody hurt. Three quarters of a minute between */
	private static boolean snuff(ServerLevel lv, Sh x) {
		Mob h = x.host; if (Life.now < x.snuffAt || Life.now < x.busy || x.crossed || x.stun > Life.now || Life.now % 10 != 0) return false;
		// (the owner: "Dread Shadow can counter multiple ethereal/wraithfire forms at once. Again, not a pushover!": a ring for every one of them)
		List<Life.S> lit = new ArrayList<>(); for (Life.S o : Life.crew(x.p)) if (o.f.isAlive() && o.f.level() == lv && o.f.distanceTo(h) < 26 && !pawn(o.f) && !Forms.of(x.p, o).isEmpty()) lit.add(o); if (lit.isEmpty()) { x.snuffAt = Life.now + 40; return false; }
		x.snuffAt = Life.now + (x.raging ? 760 : 960); stop(x); x.belly().gone(); x.busy = Life.now + 66; h.getNavigation().stop(); x.swing = Life.now; snd(lv, h.position(), "draw", 1.6, .7); DuelAmbience.pulseShadow(lv, h, x.p, x.raging); double r = 4.2; Vec3[] at = new Vec3[lit.size()]; int[] col = new int[at.length]; for (int i = 0; i < at.length; i++) { at[i] = floor(lv, lit.get(i).f.position()); col[i] = Forms.of(x.p, lit.get(i)).equals("wf") ? 0x3AD8FF : 0xFFF0B8; }
		for (ServerPlayer q : lv.players()) if (q.distanceTo(h) < 40) q.sendOverlayMessage(Component.literal(lit.size() == 1 ? "It's reaching for " + lit.get(0).r.name + "'s light! Out of the ring, and call your followers to you!" : "It's reaching for all of their light! Out of the rings, and call your followers to you!").withColor(0xFF5A70));
		for (int k = 0; k < 50; k += 2) { int q = k; then(x, k, () -> { for (int n = 0; n < at.length; n++) { TamableAnimal t = lit.get(n).f; if (q <= 20 && t.isAlive() && t.level() == lv) at[n] = floor(lv, t.position()); Vec3 c = at[n]; if (n == 0) { face(h, c); if (q % 8 == 0) snd(lv, c, "heart", 1, .8 + q * .012); } ring(lv, c, r, q <= 20 ? 0xFF1028 : 0xFFFFFF, 1.6f); ring(lv, c, r * (1 - q / 50.0), 0x12040A, 2f);
			Vec3 a = c.add(0, 1, 0), b = h.position().add(0, x.tall * .8, 0); for (int i = 0; i < 5; i++) { Vec3 v = a.lerp(b, (i + (q % 10) / 10.0) / 5); lv.sendParticles(new DustParticleOptions(col[n], 1.2f), v.x, v.y, v.z, 1, .03, .03, .03, 0); } } }); }
		then(x, 52, () -> { java.util.Set<LivingEntity> had = new java.util.HashSet<>(); for (int n = 0; n < at.length; n++) { Vec3 c = at[n]; Display.ItemDisplay d = show(lv, c, "dsh_beam", .01f, 0); bright(d); column(d, 1.5f, 3.4f, 3); Duo.later(9, () -> column(d, .02f, 3.4f, 5)); Duo.later(16, d::discard); if (n == 0) snd(lv, c, "burst", 1.8, .6); lv.sendParticles(ParticleTypes.SQUID_INK, c.x, c.y + .6, c.z, 60, r * .4, .5, r * .4, .12); for (int i = 1; i <= 6; i++) { int q = i; Duo.later(i, () -> ring(lv, c, r * q / 6.0, 0x12040A, 2.2f)); }
			for (LivingEntity e : near(lv, c, r)) { if (!had.add(e)) continue; boolean glows = e instanceof TamableAnimal f && Life.STATES.get(f) instanceof Life.S o && !Forms.of(x.p, o).isEmpty(); if (e instanceof TamableAnimal ax && AxiomFire.on(ax)) AxiomFire.feed(ax); harm(lv, x, e, glows ? 34 : e instanceof ServerPlayer ? 17 : 20); if (glows && e.isAlive()) { harm(lv, x, e, e.getMaxHealth() * .12); e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 1)); e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1)); } e.setDeltaMovement(0, .35, 0); e.syncVelocity = true; } } });
		return true;
	}
	// ---- 7.9b, the owner: "the dread shadow should get very mad if you push it into a corner (it has a counter attack) or a small hole meant to trap it"
	/** how many ways, of eight, there's a wall right by it */
	private static int walls(ServerLevel lv, Entity h, Vec3 at, double y) { int n = 0; Vec3 a = at.add(0, y, 0); for (int i = 0; i < 8; i++) { double q = i * Math.PI / 4; if (lv.clip(new net.minecraft.world.level.ClipContext(a, a.add(Math.cos(q) * 1.9, 0, Math.sin(q) * 1.9), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, h)).getType() != net.minecraft.world.phys.HitResult.Type.MISS) n++; } return n; }
	/** the owner: "ensure the counters to holes/corners r fair ... don't want the player to get accidentally punished when fighting one in a cave or tight space they hadn't prepared for": only from somewhere with room to move, five blocks and more in five ways of eight, so it was you that chose the corner */
	private static boolean roomy(ServerLevel lv, ServerPlayer p) { int n = 0; Vec3 a = p.getEyePosition(); for (int i = 0; i < 8; i++) { double q = i * Math.PI / 4; if (lv.clip(new net.minecraft.world.level.ClipContext(a, a.add(Math.cos(q) * 5, 0, Math.sin(q) * 5), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p)).getType() == net.minecraft.world.phys.HitResult.Type.MISS) n++; } return n >= 5; }
	/** walled in for three seconds, and hit by you all the while: a second and a half of warning (a ring, filling), everybody near it thrown off their feet, and it's out of there and in among you, and angry for eight seconds */
	private static boolean cornered(ServerLevel lv, Sh x) {
		Mob h = x.host; if (Life.now % 5 != 0 || x.crossed || x.stun > Life.now || Life.now < x.madAt || x.p.distanceTo(h) > 26) return false; int low = walls(lv, h, h.position(), .55), high = walls(lv, h, h.position(), 1.5); boolean hole = low >= 7, corner = high >= 5 && x.p.distanceTo(h) < 8;
		boolean you = h.getLastHurtByMob() == x.p && h.tickCount - h.getLastHurtByMobTimestamp() < 50; if (!hole && !corner || !you || !roomy(lv, x.p)) { x.shut = Math.max(0, x.shut - 5); return false; } x.shut += 5; if (x.shut < 60) return false; x.shut = 0; x.madAt = Life.now + 500; stop(x); x.belly().gone(); x.busy = Life.now + 58; x.fury = Life.now + 180; Vec3 c = h.position();
		snd(lv, c, "scream", 2.2, .7); snd(lv, c, "wake", 1.4, 1.3); for (ServerPlayer q : lv.players()) if (q.distanceTo(h) < 26) q.sendOverlayMessage(Component.literal(hole ? "You can't keep it in there. GET BACK!" : "You've cornered it. GET BACK!").withColor(0xFF3050));
		for (int i = 0; i < 32; i += 2) { int q = i; then(x, i, () -> { ring(lv, c, 4.5, 0xFF1028, 1.5f); ring(lv, c, 4.5 * q / 32.0, 0x2A0410, 1.8f); lv.sendParticles(ParticleTypes.SQUID_INK, c.x, c.y + x.tall * .5, c.z, 8, .5, .6, .5, .1); }); }
		then(x, 33, () -> { snd(lv, c, "burst", 2.4, .8); if (x.limbs != null) x.limbs.sweep(12, 12); for (int i = 1; i <= 7; i++) { int q = i; Duo.later(i, () -> { ring(lv, c, q * .66, 0xFF1028, 2f); ring(lv, c, q * .66 - .4, 0x12040A, 2.2f); }); } for (int i = 0; i < 6; i++) { double a = i * Math.PI / 3; Duel.rise(lv, floor(lv, c.add(Math.cos(a) * 2.6, 0, Math.sin(a) * 2.6)), "dsh_blaze", 1.7f, 16); }
			for (LivingEntity e : near(lv, c, 4.5)) { harm(lv, x, e, 9); Vec3 v = e.position().subtract(c).multiply(1, 0, 1); v = v.lengthSqr() < .01 ? new Vec3(1, 0, 0) : v.normalize(); e.setDeltaMovement(v.x * 1.0, .4, v.z * 1.0); e.syncVelocity = true; } });
		then(x, 42, () -> { Vec3 to = null; for (int i = 0; i < 12 && to == null; i++) { Vec3 v = spot(lv, x.p, 3, 9, false); if (v != null && walls(lv, h, v, .55) < 4 && walls(lv, h, v, 1.5) < 4 && lv.noCollision(h, h.getDimensions(h.getPose()).makeBoundingBox(v.add(0, .05, 0)))) to = v; } if (to == null) return;
			for (Vec3 q : new Vec3[] { h.position(), to }) { lv.sendParticles(ParticleTypes.SQUID_INK, q.x, q.y + .6, q.z, 40, .4, .7, .4, .06); ring(lv, q, 1.2, 0xD01838, 1.4f); } snd(lv, to, "whisper", 2, .7); h.teleportTo(to.x, to.y, to.z); h.resetFallDistance(); face(h, x.p.position()); });
		then(x, 56, () -> { x.rest = 0; x.lunge = Life.now; h.addEffect(new MobEffectInstance(MobEffects.SPEED, 160, 1, false, false)); }); return true;
	}
	/** 8.0k: Dread Shadow hole-escape teleport ("Abyssal Sink & Re-Emerge") when knocked into a pit while the player stays on the surface. */
	private static boolean escapeHole(ServerLevel lv, Sh x) {
		Mob h = x.host;
		if (Life.now % 5 != 0 || x.dying > 0 || x.crossed || x.stun > Life.now || Life.now < x.busy || Life.now < x.pitCd) return false;
		if (x.snare != null && x.snare.busy()) return false;
		if (!x.p.isAlive() || x.p.level() != lv || x.p.distanceTo(h) > 54) { x.pitTicks = 0; return false; }
		double dy = x.p.getY() - h.getY();
		boolean trappedBelow = dy > 3.2 || (dy > 1.8 && h.distanceTo(x.p) > 12 && !h.hasLineOfSight(x.p));
		if (!trappedBelow) { x.pitTicks = Math.max(0, x.pitTicks - 10); return false; }
		x.pitTicks += 5;
		if (x.pitTicks < 65) return false;
		Vec3 to = null;
		for (int i = 0; i < 14 && to == null; i++) {
			Vec3 v = spot(lv, x.p, 5, 10, false);
			if (v != null && Math.abs(v.y - x.p.getY()) <= 2.5 && lv.noCollision(h, h.getDimensions(h.getPose()).makeBoundingBox(v.add(0, .05, 0)))) to = v;
		}
		if (to == null) to = floor(lv, x.p.position().add(4.5, 0, 0));
		if (to == null || !lv.noCollision(h, h.getDimensions(h.getPose()).makeBoundingBox(to.add(0, .05, 0)))) return false;

		x.pitTicks = 0; x.pitCd = Life.now + 240;
		stop(x); x.belly().gone(); x.busy = Life.now + 34; x.rest = 0;
		Vec3 from = h.position(); Vec3 dest = to;
		Display.ItemDisplay poolIn = show(lv, from.add(0, .04, 0), "dsh_sink_ring", .35f, Rooms.rnd(360));
		x.held.add(poolIn);
		snd(lv, from, "whisper", 1.7, .65);
		// Ticks 0..12: smoothly sink down into the shadow pool in the hole
		for (int k = 0; k <= 12; k++) {
			int q = k;
			then(x, k, () -> {
				x.sink = (float) ((x.tall + .6) * (q / 12.0));
				size(poolIn, .35f + (q / 12f) * 1.15f);
				if (q % 2 == 0) {
					lv.sendParticles(ParticleTypes.SQUID_INK, from.x, from.y + .4, from.z, 8, .4, .3, .4, .06);
					ring(lv, from, 1.0 + q * .08, 0xD01838, 1.3f);
				}
			});
		}
		// Tick 13: vanish completely from pit + telegraph rising shadow pool on the surface
		then(x, 13, () -> {
			x.gone = 1;
			poolIn.discard();
			Display.ItemDisplay poolOut = show(lv, dest.add(0, .04, 0), "dsh_sink_ring", 1.45f, Rooms.rnd(360));
			x.held.add(poolOut);
			Duel.rise(lv, dest, "dsh_ooze", 1.5f, 22);
			snd(lv, dest, "draw", 1.6, .8);
			ring(lv, dest, 2.2, 0xFF1028, 1.5f);
			Duo.later(22, poolOut::discard);
		});
		// Tick 17: teleport onto surface & begin rising out of the pool
		then(x, 17, () -> {
			h.teleportTo(dest.x, dest.y, dest.z);
			h.resetFallDistance();
			h.setDeltaMovement(Vec3.ZERO);
			face(h, x.p.position());
			x.gone = 0;
			snd(lv, dest, "wake", 1.5, 1.1);
			lv.sendParticles(ParticleTypes.SQUID_INK, dest.x, dest.y + .5, dest.z, 26, .45, .5, .45, .1);
		});
		for (int k = 17; k <= 30; k++) {
			int q = k - 17;
			then(x, k, () -> {
				x.sink = (float) Math.max(0, (x.tall + .5) * (1.0 - q / 13.0));
				if (q % 3 == 0) ring(lv, dest, 1.6 - q * .06, 0xD01838, 1.3f);
			});
		}
		then(x, 31, () -> { x.sink = 0; x.lunge = Math.min(x.lunge, Life.now + 20); });
		return true;
	}
	/** (AxiomPlus) Axiom's Holy Lightning provokes a Dread Shadow into temporarily buffed retaliatory attacks. */
	static void provokeByHoly(LivingEntity e, ServerPlayer p, int ticks) {
		if (!e.entityTags().contains(HOST) || !(e.level() instanceof ServerLevel lv)) return;
		for (Sh x : ALL) {
			if (x.host != e || x.wait || x.dying > 0 || Life.now - x.born <= COMES) continue;
			x.holyWrath = Math.max(x.holyWrath, Life.now + ticks);
			if (Life.now >= x.holyWarn) {
				x.holyWarn = Life.now + 120;
				Vec3 c = e.position();
				snd(lv, c, "scream", 1.5, .82);
				ring(lv, c, 3.2, 0xFFE070, 1.8f);
				ring(lv, c, 2.5, 0xFF2038, 2.0f);
				lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, c.x, c.y + x.tall * .55, c.z, 24, .5, .6, .5, .2);
				for (ServerPlayer q : lv.players()) if (q.distanceTo(e) < 40) q.sendOverlayMessage(Component.literal("Holy wrath! The Dread Shadow's attacks are surging — watch your followers!").withColor(0xFF3858));
			}
		}
	}
	/** (Touch's ALLOW_DAMAGE) something holy: whatever it was doing, it isn't */
	static void holy(LivingEntity e, ServerPlayer p) {
		if (!e.entityTags().contains(HOST) || !(e.level() instanceof ServerLevel lv)) return; var cd = p.getMainHandItem().get(net.minecraft.core.component.DataComponents.CUSTOM_DATA); if (cd == null || !cd.copyTag().contains("bm_angel")) return;
		for (Sh x : ALL) if (x.host == e && Life.now > x.stun && x.dying == 0 && (x.rageAt == 0 || x.raging) && Life.now - x.born > COMES) { x.stun = Life.now + 60; stop(x); x.busy = Life.now + 34; x.lunge = Math.max(x.lunge, Life.now + 60); snd(lv, e.position(), "scream", 1.6, 1.15); lv.sendParticles(ParticleTypes.END_ROD, e.getX(), e.getY() + x.tall * .6, e.getZ(), 40, .3, .6, .3, .16); Shadows.run(lv, e.position(), "playsound minecraft:block.bell.use player @a[distance=..24] ~ ~ ~ 1 1.6"); }
	}
	/** the Dread Sovereign: "smiles at his pawns (the only follower they won't attack)" (the owner) */
	static boolean pawn(Entity e) { return e instanceof TamableAnimal f && Roster.of(f) instanceof Roster.F r && r.key.equals("sovereign"); }
	/** the Lightbringer, in her true form, near enough: it can't come close (the owner: "in Ophanim form, repels them, but they still shoot flaming arrows (custom model) and ranged attacks") */
	private static TamableAnimal wheel(Sh x) { for (Life.S o : Life.crew(x.p)) if (o.r.key.equals("lightbringer") && o.f.isAlive() && o.f.level() == x.host.level() && o.f.distanceTo(x.host) < 30 && !o.f.level().getEntitiesOfClass(Display.ItemDisplay.class, o.f.getBoundingBox().inflate(4, 6, 4), d -> d.entityTags().contains("bm.oph")).isEmpty()) return o.f; return null; }
	private static void arrows(ServerLevel lv, Sh x, LivingEntity t) {
		x.busy = Life.now + 44; Mob h = x.host; snd(lv, h.position(), "draw", 1.1, 1.4);
		for (int i = 0; i < 6; i++) { int q = i; then(x, 12 + i * 5, () -> {
			if (!t.isAlive()) return; double r = Math.toRadians(h.yBodyRot); Vec3 a0 = h.position().add(-Math.sin(r) * .7 - Math.cos(r) * (q % 2 == 0 ? .5 : -.5), x.tall * .68, Math.cos(r) * .7 - Math.sin(r) * (q % 2 == 0 ? .5 : -.5)), b = t.position().add(t.getDeltaMovement().multiply(4, 0, 4)).add(0, t.getBbHeight() * .5, 0), v = b.subtract(a0).add((Rooms.rnd(100) - 50) / 90.0, (Rooms.rnd(100) - 50) / 140.0, (Rooms.rnd(100) - 50) / 90.0).normalize(); Display.ItemDisplay d = show(lv, a0, "dsh_arrow", .1f, 0); turn(d, .8f, aim(v)); run(lv, a0, "playsound minecraft:entity.arrow.shoot hostile @a[distance=..32] ~ ~ ~ 1 0.6"); run(lv, a0, "playsound minecraft:item.firecharge.use hostile @a[distance=..32] ~ ~ ~ 0.5 1.3"); boolean[] hit = { false };
			for (int k = 1; k <= 16; k++) { Vec3 p0 = a0.add(v.scale((k - 1) * 1.7)), p1 = a0.add(v.scale(k * 1.7)); boolean end = k == 16; Duo.later(k, () -> { if (d.isRemoved()) return; d.setPos(p1.x, p1.y, p1.z); lv.sendParticles(ParticleTypes.FLAME, p0.x, p0.y, p0.z, 2, .05, .05, .05, .01); lv.sendParticles(ParticleTypes.SMOKE, p0.x, p0.y, p0.z, 1, .05, .05, .05, .01); for (LivingEntity e : near(lv, p1, 3)) if (!hit[0] && e.getBoundingBox().inflate(.35).clip(p0, p1).isPresent()) { hit[0] = true; harm(lv, x, e, 6); if (!pawn(e)) e.igniteForSeconds(3); d.discard(); return; } if (end || !lv.getBlockState(BlockPos.containing(p1)).getCollisionShape(lv, BlockPos.containing(p1)).isEmpty()) { lv.sendParticles(ParticleTypes.LAVA, p1.x, p1.y, p1.z, 3, .1, .1, .1, 0); d.discard(); } }); }
		}); }
	}
	/** and what the rest of them make of it (the owner has said how it is with each) */
	private static void others(ServerPlayer p, Sh x, Life.S st) {
		for (Life.S o : Life.crew(p)) if (o.f.isAlive() && o.f.distanceTo(p) < 24) switch (o.r.key) {
			case "kw" -> { Life.go(o, x.host, 4.5, 1); Life.face(o.f, o.r, "happy", 120); Duo.later(46, () -> { if (o.f.isAlive() && x.host.isAlive()) Life.gesture(o.f, "hug", 60, x.host.getId()); }); }        // ("seeks to merge with them")
			case "sovereign" -> { Life.face(o.f, o.r, "happy", 160); Life.gesture(o.f, "bow", 40, x.host.getId()); }
			case "leo" -> { Life.face(o.f, o.r, "surprised", 24); Duo.later(26, () -> { if (o.f.isAlive()) { Life.face(o.f, o.r, "serious", 120); Life.gesture(o.f, "block", 40, x.host.getId()); } }); }                                                         // ("stands his ground despite fear")
			case "emma" -> { Life.face(o.f, o.r, "panic", 50); Life.gesture(o.f, "shiver", 40, x.host.getId()); Duo.later(60, () -> { if (o.f.isAlive()) { Life.face(o.f, o.r, "serious", 80); Life.gesture(o.f, "pray", 30, -1); } }); }            // ("feels genuine fear but tries to have faith")
			case "aristo" -> { Life.face(o.f, o.r, "surprised", 90); Life.gesture(o.f, "lean", 50, x.host.getId()); }
			case "demo" -> Life.gesture(o.f, "tilt", 30, x.host.getId());
			case "axiom" -> Life.gesture(o.f, "ax_rear", 30, x.host.getId());
			default -> { if (!BRAVE.contains(o.r.key)) { Life.face(o.f, o.r, "surprised", 60); if (o != st && Life.chance(.5)) Life.gesture(o.f, "flinch", 24, x.host.getId()); } }
		}
		String[] first = { "sovereign", "kw", "emma", "lightbringer", "aristo", "leo", "demo", "axiom" }; int n = 0; for (String k : first) for (Life.S o : Life.crew(p)) if (o != st && o.r.key.equals(k) && n < 2 && o.f.isAlive()) { int w = 110 + 90 * n++; Duo.later(w, () -> { if (o.f.isAlive() && x.host.isAlive()) Words.say(p, o.f, Dangers.word(k, "ds.me"), Chatter.Kind.URGENT, k.equals("emma") ? "panic" : k.equals("sovereign") || k.equals("kw") ? "happy" : "serious", "point"); }); }
	}
	private static void then(Sh x, int n, Runnable r) { int q = x.seq; Duo.later(n, () -> { if (x.seq == q && x.host.isAlive() && ALL.contains(x)) try { r.run(); } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: a shadow's blow", e); } }); }
	/** to a follower: so much, and a share of all it has (three honors are no use to it); to you, as anything would */
	private static void harm(ServerLevel lv, Sh x, LivingEntity t, double n) {
		if (t == null || !t.isAlive() || pawn(t)) return; boolean wrath = Life.now < x.holyWrath; double k = (x.eager ? 1.25 : 1) * (x.raging ? 1.25 : 1) * (Life.now < x.fury ? 1.15 : 1) * (t == x.of ? 1.1 : 1); Duel.hit(lv, x.host, t, n * k, wrath);
		x.host.heal((float) (n * .3)); lv.sendParticles(new DustParticleOptions(wrath ? 0xFFE070 : 0xFF1028, 1.5f), t.getX(), t.getY() + t.getBbHeight() * .6, t.getZ(), 12, .25, .3, .25, 0); snd(lv, t.position(), "hit", 1.1, .9 + Rooms.rnd(20) / 100.0);
	}
	/** with a tentacle: it finds the gaps in a forcefield */
	private static void limb(ServerLevel lv, Sh x, LivingEntity t, double n) { AxiomPlus.through = true; try { harm(lv, x, t, n); } finally { AxiomPlus.through = false; } }
	/** whoever's yours, and you, round a spot */
	private static List<LivingEntity> near(ServerLevel lv, Vec3 c, double r) { return lv.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r, 3, r), e -> e.isAlive() && e.position().multiply(1, 0, 1).distanceTo(c.multiply(1, 0, 1)) < r + e.getBbWidth() * .5 && (e instanceof ServerPlayer p && !p.isCreative() && !p.isSpectator() || Followers.isPackFollower(e) && !e.entityTags().contains(Rooms.PET))); }
	static void ring(ServerLevel lv, Vec3 c, double r, int col, float k) { int n = (int) (10 + r * 9); for (int i = 0; i < n; i++) { double a = i * Math.PI * 2 / n; lv.sendParticles(new DustParticleOptions(col, k), c.x + Math.cos(a) * r, c.y + .12, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0); } }

	// ---------------- LANCES: out of the air behind it, five in a fan; a red thread from each to whoever it's for; and then, one, by one
	private static void lances(ServerLevel lv, Sh x, LivingEntity t) {
		x.busy = Life.now + 76; Mob h = x.host; snd(lv, h.position(), "draw", 1.6, 1);
		for (int i = 0; i < 5; i++) {
			double a = Math.toRadians(-64 + i * 32); int q = i; then(x, i * 4, () -> {
				double r = Math.toRadians(h.yBodyRot), rx = -Math.cos(r), rz = -Math.sin(r); Vec3 at = h.position().add(rx * Math.sin(a) * 2.6 + Math.sin(r) * .7, x.tall * .55 + Math.cos(a) * 2.1, rz * Math.sin(a) * 2.6 - Math.cos(r) * .7); Display.ItemDisplay d = show(lv, at, "dsh_lance", .1f, 0); x.held.add(d); lv.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, at.y, at.z, 14, .1, .1, .1, .05);
				int go = 34 + q * 7 - q * 4; for (int k = 1; k < go; k += 2) { int w = k; then(x, k, () -> { if (d.isRemoved() || !t.isAlive()) return; Vec3 b = t.position().add(0, t.getBbHeight() * .55, 0), v = b.subtract(d.position()); turn(d, Math.min(1.15f, .1f + w * .09f), aim(v)); if (w > go - 16) { int n = (int) (v.length() * 1.5); for (int j = 1; j < n; j++) { Vec3 m = d.position().add(v.scale(j / (double) n)); lv.sendParticles(new DustParticleOptions(0xFF1028, .4f), m.x, m.y, m.z, 1, 0, 0, 0, 0); } } }); }
				then(x, go, () -> {
					Vec3 a0 = d.position(), b = t.position().add(0, t.getBbHeight() * .5, 0), v = b.subtract(a0).normalize(); turn(d, 1.15f, aim(v)); snd(lv, a0, "lance", 1.5, .9 + q * .06); boolean[] hit = { false }; double L = Math.min(26, a0.distanceTo(b) + 7); int fly = (int) Math.ceil(L / 2.4);
					for (int k = 1; k <= fly; k++) { Vec3 p1 = a0.add(v.scale(k * 2.4)), p0 = a0.add(v.scale((k - 1) * 2.4)); boolean end = k == fly; then(x, k, () -> { if (d.isRemoved()) return; d.setPos(p1.x, p1.y, p1.z); for (double s = 0; s < 1; s += .25) { Vec3 m = p0.lerp(p1, s); lv.sendParticles(new DustParticleOptions(0x1A0610, 1.8f), m.x, m.y, m.z, 1, .05, .05, .05, 0); lv.sendParticles(new DustParticleOptions(0xFF1028, .8f), m.x, m.y, m.z, 1, 0, 0, 0, 0); }
						if (!hit[0]) for (LivingEntity e : near(lv, p1, 3)) if (e.getBoundingBox().inflate(.45).clip(p0, p1).isPresent()) { hit[0] = true; harm(lv, x, e, 9); e.setDeltaMovement(v.x * .5, .2, v.z * .5); e.syncVelocity = true; } boolean wall = !lv.getBlockState(BlockPos.containing(p1)).getCollisionShape(lv, BlockPos.containing(p1)).isEmpty(); if (wall || end) { lv.sendParticles(ParticleTypes.LARGE_SMOKE, p1.x, p1.y, p1.z, 6, .1, .1, .1, .03); d.discard(); } }); }
				});
			});
		}
	}
	// ---------------- THE WALTZ: it turns, and a moon goes out of it, flat over the ground; and turns; and turns. Between two moons there's room for one
	private static void waltz(ServerLevel lv, Sh x, LivingEntity t) {
		x.busy = Life.now + 88; Mob h = x.host; Vec3 w0 = t.position().subtract(h.position()).multiply(1, 0, 1).normalize(); double base = Math.atan2(w0.z, w0.x);
		for (int s = 0; s < 3; s++) {
			int st = s, t0 = 6 + s * 22, n = s == 1 ? 2 : 3; double[] off = s == 1 ? new double[] { -.36, .36 } : new double[] { -.72, 0, .72 };
			for (int i = 0; i < n; i++) { double a = base + off[i]; then(x, t0, () -> { Vec3 c = h.position(); for (double q = 1.5; q < 15; q += .6) lv.sendParticles(new DustParticleOptions(0x8A0A1E, .9f), c.x + Math.cos(a) * q, c.y + .12, c.z + Math.sin(a) * q, 1, .02, 0, .02, 0); }); }        // (the ways they'll go)
			for (int k = 0; k < 10; k++) { int q = k; then(x, t0 + 4 + k, () -> { float y = h.yBodyRot + 36; h.yBodyRot = y; h.setYRot(y); double a = q * .63 + st; for (int j = 0; j < 5; j++) lv.sendParticles(new DustParticleOptions(j % 2 == 0 ? 0x1A0610 : 0xFF1028, 1.5f), h.getX() + Math.cos(a - j * .16) * 1.7, h.getY() + x.tall * .5, h.getZ() + Math.sin(a - j * .16) * 1.7, 1, 0, .1, 0, 0); }); }
			then(x, t0 + 15, () -> { Vec3 c = h.position(); snd(lv, c, "moon", 1.6, .92 + st * .1); for (int i = 0; i < n; i++) {
				double a = base + off[i]; Vec3 v = new Vec3(Math.cos(a), 0, Math.sin(a)); float yaw = (float) Math.toDegrees(Math.atan2(-v.x, v.z)) + 180; Display.ItemDisplay d = show(lv, c.add(v).add(0, .75, 0), "dsh_moon", .5f, yaw); x.held.add(d); java.util.Set<LivingEntity> had = new java.util.HashSet<>();
				for (int k = 1; k <= 13; k++) { int q = k; then(x, k, () -> { if (d.isRemoved()) return; Vec3 at = c.add(v.scale(1 + q * 1.15)); d.setPos(at.x, c.y + .75, at.z); size(d, .5f + q * .085f); lv.sendParticles(new DustParticleOptions(0xFF1028, 1.1f), at.x, c.y + .3, at.z, 5, .7, .05, .7, 0); lv.sendParticles(ParticleTypes.SMOKE, at.x, c.y + .2, at.z, 4, .6, .05, .6, .01); double wide = .75 + q * .1; for (LivingEntity e : near(lv, at, wide)) if (e.getY() < c.y + 1.5 && had.add(e)) { harm(lv, x, e, 11); e.setDeltaMovement(v.x * .8, .3, v.z * .8); e.syncVelocity = true; } if (q == 13) d.discard(); }); }
			} });
		}
	}
	// ---------------- THE CLAWS: a ring under whoever it is, and two more where they might go; and then it's got them
	private static void claws(ServerLevel lv, Sh x, LivingEntity t) {
		x.busy = Life.now + 92; for (int s = 0; s < 3; s++) { int st = s; then(x, 2 + s * 24, () -> {
			if (!t.isAlive()) return; List<Vec3> at = new ArrayList<>(List.of(floor(lv, t.position()))); double b = Rooms.rnd(628) / 100.0; for (int i = 0; i < 1 + st; i++) at.add(floor(lv, t.position().add(Math.cos(b + i * 2.2) * 3.4, 0, Math.sin(b + i * 2.2) * 3.4))); snd(lv, t.position(), "whisper", 1, 1.3);
			for (Vec3 c : at) { for (int k = 0; k < 20; k += 2) { int q = k; then(x, k, () -> { ring(lv, c, 1.7, q % 4 == 0 ? 0xFF1028 : 0x8A0A1E, 1.1f); ring(lv, c, 1.7 * (1 - q / 20.0), 0x2A0410, 1.5f); }); }
				then(x, 20, () -> { snd(lv, c, "claw", 1.4, .9 + Rooms.rnd(25) / 100.0); Display.ItemDisplay d = show(lv, c.add(0, -2.6, 0), "dsh_claw", 1.7f, Rooms.rnd(360)); x.held.add(d); for (int k = 1; k <= 5; k++) { int q = k; then(x, k, () -> { if (!d.isRemoved()) d.setPos(c.x, c.y - 2.6 + q * .68, c.z); }); } AxiomFight.dust(lv, c, 1.3, 22); lv.sendParticles(ParticleTypes.SQUID_INK, c.x, c.y + .4, c.z, 24, .5, .4, .5, .12);
					for (LivingEntity e : near(lv, c, 1.7)) { harm(lv, x, e, 10); e.setDeltaMovement(0, .1, 0); e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 5, false, false)); e.syncVelocity = true; } for (int k = 0; k < 6; k++) { int q = k; then(x, 18 + k, () -> { if (!d.isRemoved()) d.setPos(c.x, c.y + .8 - q * .7, c.z); }); } then(x, 25, d::discard); }); }
		}); }
	}
	private static Vec3 floor(ServerLevel lv, Vec3 v) { BlockPos b = BlockPos.containing(v.x, v.y + 1, v.z); for (int i = 0; i < 6; i++) { if (!lv.getBlockState(b.below(i + 1)).getCollisionShape(lv, b.below(i + 1)).isEmpty()) return new Vec3(v.x, b.below(i).getY(), v.z); } return v; }
	// ---------------- THE MIRRORS: it isn't there; and then there are five of it, all the way round
	private static void mirrors(ServerLevel lv, Sh x, LivingEntity t) {
		x.busy = Life.now + 104; Mob h = x.host; Vec3 was = h.position(); snd(lv, was, "mirror", 1.8, 1); DuelAmbience.pulseShadow(lv, h, x.p, x.raging); lv.sendParticles(ParticleTypes.LARGE_SMOKE, was.x, was.y + x.tall * .5, was.z, 30, .3, .6, .3, .03); Beat f = x.film.peekFirst(); if (f == null) return; List<List<Display.ItemDisplay>> all = new ArrayList<>(); double b = Rooms.rnd(628) / 100.0; Vec3 c = t.position(); int real = 4;
		for (int i = 0; i < 5; i++) {
			double a = b + i * Math.PI * 2 / 5; Vec3 at = floor(lv, c.add(Math.cos(a) * 5.2, 0, Math.sin(a) * 5.2)); float yaw = (float) Math.toDegrees(Math.atan2(-(c.x - at.x), c.z - at.z)); int q = i;
			if (i == real) { then(x, 8, () -> { if (lv.noCollision(h, h.getDimensions(h.getPose()).makeBoundingBox(at))) h.teleportTo(at.x, at.y, at.z); }); continue; }
			then(x, 6 + i * 3, () -> { List<Display.ItemDisplay> l = new ArrayList<>(); double r = Math.toRadians(yaw), cs = Math.cos(r), sn = Math.sin(r); for (Object[] v : f.at.values()) { Vec3 o = (Vec3) v[0]; Display.ItemDisplay d = EntityTypes.ITEM_DISPLAY.create(lv, EntitySpawnReason.EVENT); d.setPos(at.x + cs * o.x - sn * o.z, at.y + o.y, at.z + sn * o.x + cs * o.z); d.setYRot(yaw + (Float) v[1]); d.setItemStack(dark((net.minecraft.world.item.ItemStack) v[3])); d.setItemTransform((net.minecraft.world.item.ItemDisplayContext) v[4]); DisplayAccess da = (DisplayAccess) d; da.bm$setBrightness(new net.minecraft.util.Brightness(0, 0)); da.bm$setTransformation((Transformation) v[2]); da.bm$setGlide(3); d.addTag("bm.hput"); made(d); d.addTag(PART); lv.addFreshEntity(d); THINGS.add(d); l.add(d); x.held.add(d); } all.add(l); lv.sendParticles(ParticleTypes.SMOKE, at.x, at.y + .5, at.z, 16, .3, .5, .3, .02); lv.sendParticles(new DustParticleOptions(0xFF1028, 1f), at.x + (c.x - at.x) * .07, at.y + x.tall * .84, at.z + (c.z - at.z) * .07, 3, .12, 0, .12, 0); });
		}
		for (int i = 0; i < 5; i++) {
			int q = i, go = 34 + i * 12; double a = b + i * Math.PI * 2 / 5; Vec3 from = c.add(Math.cos(a) * 5.2, 0, Math.sin(a) * 5.2); Vec3[] to = { Vec3.ZERO };
			then(x, go - 10, () -> { to[0] = t.position().subtract(from).multiply(1, 0, 1).normalize(); for (double s = 0; s < 10; s += .4) lv.sendParticles(new DustParticleOptions(0xFF1028, .8f), from.x + to[0].x * s, from.y + .15, from.z + to[0].z * s, 1, 0, 0, 0, 0); });
			then(x, go, () -> { Vec3 v = to[0]; snd(lv, from, "moon", 1.2, 1.2 + q * .07); boolean[] hit = { false }; for (int k = 1; k <= 5; k++) { int w = k; then(x, k, () -> { Vec3 p1 = from.add(v.scale(w * 2)), p0 = from.add(v.scale(w * 2 - 2)); if (q < real) { if (all.size() > q) for (Display.ItemDisplay d : all.get(q)) d.setPos(d.getX() + v.x * 2, d.getY(), d.getZ() + v.z * 2); } else if (lv.noCollision(h, h.getDimensions(h.getPose()).makeBoundingBox(p1))) h.teleportTo(p1.x, p1.y, p1.z); for (int j = 0; j < 6; j++) { Vec3 m = p0.lerp(p1, j / 6.0); lv.sendParticles(new DustParticleOptions(j % 2 == 0 ? 0x1A0610 : 0xFF1028, 1.7f), m.x, m.y + x.tall * .5, m.z, 2, .1, .4, .1, 0); }
				if (!hit[0]) for (LivingEntity e : near(lv, p1, 1.3)) { hit[0] = true; harm(lv, x, e, q == real ? 13 : 7); break; } if (w == 5 && q < real && all.size() > q) { for (Display.ItemDisplay d : all.get(q)) d.discard(); lv.sendParticles(ParticleTypes.LARGE_SMOKE, p1.x, p1.y + x.tall * .5, p1.z, 14, .3, .5, .3, .02); } }); } });
		}
	}
	// ---------------- THE BLACK SUN: up, and it grows, and everything leans in to it; and it lets go. Anything solid between you and it's enough
	private static void sun(ServerLevel lv, Sh x, LivingEntity prey) {
		x.busy = Life.now + 112; Mob h = x.host; Vec3 c = h.position(); h.setNoGravity(true); snd(lv, c, "sun", 2.4, 1); DuelAmbience.pulseShadow(lv, h, x.p, x.raging); for (ServerPlayer p : lv.players()) if (p.distanceTo(h) < 26) { p.sendOverlayMessage(Component.literal("Get behind something, or get ready to hit it back!").withColor(0xFF5A6A)); }
		for (int k = 1; k <= 14; k++) { int q = k; then(x, k, () -> { double y = c.y + Math.min(3, q * .22); if (lv.noCollision(h, h.getDimensions(h.getPose()).makeBoundingBox(new Vec3(c.x, y, c.z)))) h.teleportTo(c.x, y, c.z); }); } Display.ItemDisplay[] d = { null };
		then(x, 10, () -> { d[0] = show(lv, h.position().add(0, x.tall + 1.8, 0), "dsh_sun", .05f, 0); x.held.add(d[0]); });
		for (int k = 12; k < 88; k += 2) { int q = k; then(x, k, () -> { if (d[0] == null || d[0].isRemoved()) return; h.setDeltaMovement(Vec3.ZERO); Vec3 o = h.position().add(0, x.tall + 1.8, 0); d[0].setPos(o.x, o.y, o.z); float g = .05f + (q - 10) / 78f * 2.7f; turn(d[0], g, new org.joml.Quaternionf().rotateY(q * .05f).rotateZ(q * .11f)); for (int j = 0; j < 8; j++) { double a = j * Math.PI / 4 + q * .07, r = 11 - (q % 20) * .5; lv.sendParticles(new DustParticleOptions(j % 2 == 0 ? 0x2A0410 : 0xFF1028, 1.4f), o.x + Math.cos(a) * r, c.y + .4 + (11 - r) * .45, o.z + Math.sin(a) * r, 1, 0, 0, 0, 0); } ring(lv, c, 10, 0x8A0A1E, 1.2f);
			for (LivingEntity e : near(lv, c, 11)) { Vec3 v = c.subtract(e.position()).multiply(1, 0, 1); if (v.length() > 1.5) { v = v.normalize().scale(.055); e.setDeltaMovement(e.getDeltaMovement().add(v)); e.syncVelocity = true; } } }); }
		// (6.7, the owner: "Allow players to parry the blackened sun attack back at them": it's thrown, now, and not fast. Swing at it as it gets to you. In its second half it'll send it back, and you'll have to again)
		then(x, 90, () -> {
			if (d[0] == null || d[0].isRemoved()) { h.setNoGravity(false); return; } x.held.remove(d[0]); LivingEntity to = x.p.isAlive() && !x.p.isCreative() && !x.p.isSpectator() && x.p.distanceTo(h) < 30 && h.hasLineOfSight(x.p) ? x.p : prey; if (to == null || !to.isAlive()) { d[0].discard(); h.setNoGravity(false); return; } x.swing = Life.now; snd(lv, h.position(), "lance", 2, .6); snd(lv, h.position(), "blaze", 2, .7);
			Duel.Volley q = new Duel.Volley(); q.lv = lv; q.d = d[0]; q.at = d[0].position(); q.from = h; q.to = to; q.rally = x.raging ? 1 + Rooms.rnd(2) : 0; q.speed = x.raging ? .52 : .42; q.k = 2.5f; q.burst = at -> sunburst(lv, x, at);
			q.swat = () -> { x.swing = Life.now; slash(lv, x, .2f, 1.4f); snd(lv, h.position(), "parry", 2, .7); lv.sendParticles(ParticleTypes.SCULK_SOUL, q.at.x, q.at.y, q.at.z, 16, .3, .3, .3, .1); };
			q.struck = by -> { Vec3 o = h.position().add(0, x.tall * .6, 0); h.setNoGravity(false); stop(x); snd(lv, o, "burst", 2.4, 1.2); snd(lv, o, "scream", 1.8, .9); lv.sendParticles(ParticleTypes.EXPLOSION, o.x, o.y, o.z, 5, .7, .7, .7, 0); lv.sendParticles(ParticleTypes.END_ROD, o.x, o.y, o.z, 50, .4, .6, .4, .2); h.setInvulnerableTime(0); h.hurtServer(lv, by != null ? lv.damageSources().playerAttack(by) : lv.damageSources().magic(), 1); h.setHealth(Math.max(1, h.getHealth() - h.getMaxHealth() * .09f)); x.hide.skip(h); x.busy = Life.now + 74; x.rest = x.busy; x.lunge = x.busy + 24; if (by != null) by.sendOverlayMessage(Component.literal("It's staggered! Now!").withColor(0xFFE08A)); };
			x.ball = q;
		});
	}
	/** and if nobody does: it lets go of everything it's drawn in, wherever it's got to. Anything solid between you and that's enough */
	private static void sunburst(ServerLevel lv, Sh x, Vec3 o) {
		Vec3 c = floor(lv, o); snd(lv, o, "burst", 3, 1); lv.sendParticles(ParticleTypes.EXPLOSION, o.x, o.y, o.z, 6, 1.2, .8, 1.2, 0); lv.sendParticles(ParticleTypes.SCULK_SOUL, o.x, o.y, o.z, 60, .6, .6, .6, .22); for (int k = 1; k <= 8; k++) { int q = k; Duo.later(k, () -> { ring(lv, c, q, 0xFF1028, 1.9f); ring(lv, c, q - .4, 0x12040A, 2.4f); }); }
		for (LivingEntity e : near(lv, c, 8)) { var hit = lv.clip(new net.minecraft.world.level.ClipContext(o.add(0, .4, 0), e.getEyePosition(), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, x.host)); if (hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) continue; harm(lv, x, e, 17); Vec3 v = e.position().subtract(c).multiply(1, 0, 1).normalize(); e.setDeltaMovement(v.x * 1.3, .55, v.z * 1.3); e.syncVelocity = true; }
		for (int i = 0; i < 9; i++) { double a = Rooms.rnd(628) / 100.0, r = 2 + Rooms.rnd(70) / 10.0; Vec3 g = floor(lv, c.add(Math.cos(a) * r, 0, Math.sin(a) * r)); int w = 14 + i * 2; for (int k = 0; k < w; k += 3) then(x, k, () -> ring(lv, g, .9, 0xFF1028, .9f)); then(x, w - 6, () -> { Display.ItemDisplay l = show(lv, g.add(0, 9, 0), "dsh_lance", 1, 0); x.held.add(l); turn(l, 1, aim(new Vec3(0, -1, 0))); for (int k = 1; k <= 6; k++) { int q = k; then(x, k, () -> { if (!l.isRemoved()) l.setPos(g.x, g.y + 9 - q * 1.4, g.z); }); } then(x, 6, () -> { snd(lv, g, "lance", .8, 1.2); for (LivingEntity e : near(lv, g, 1)) harm(lv, x, e, 8); }); then(x, 22, l::discard); }); }
	}
	/** half as hard again as it'd be to anybody else; and it takes a little of what it takes */
	private static void blow(ServerLevel lv, Sh x, LivingEntity t, double k) {
		if (t == null || !t.isAlive() || pawn(t)) return; boolean wrath = Life.now < x.holyWrath; double n = x.host.getAttributeValue(Attributes.ATTACK_DAMAGE) * (t == x.of ? 1.5 : 1) * k; Duel.hit(lv, x.host, t, n, wrath); Vec3 w = t.position().subtract(x.host.position()).multiply(1, 0, 1).normalize(); t.setDeltaMovement(w.x * .5, .22, w.z * .5); t.syncVelocity = true; x.host.heal((float) (n * .25));
		Vec3 c = t.position().add(0, t.getBbHeight() * .55, 0); for (int i = 0; i < 14; i++) { double u = (i / 13.0 - .5) * 2.4; lv.sendParticles(new DustParticleOptions(i % 3 == 0 ? (wrath ? 0xFFE070 : 0xFF1028) : 0x1A0610, 1.5f), c.x + w.z * u * .7, c.y + u * .6 * (x.n % 2 == 0 ? 1 : -1), c.z - w.x * u * .7, 1, 0, 0, 0, 0); }
		snd(lv, c, "hit", 1.3, .9 + Rooms.rnd(25) / 100.0);
	}

	/** 8.3i: Dynamic 1-4 player & multi-follower HP/damage scaling (preserves damage progress when allies join mid-fight). */
	private static void syncGroupScale(ServerLevel lv, Sh x) {
		var cp = Duel.partyScale(lv, x.host.position());
		int effP = cp.players();
		int extraF = Math.max(0, cp.followers() - 3);
		double targetHp = x.baseMaxHp * (1.0 + 0.40 * (effP - 1) + 0.05 * Math.min(9, extraF));
		double curMax = x.host.getMaxHealth();
		if (targetHp > curMax + 10.0) {
			double delta = targetHp - curMax;
			set(x.host, Attributes.MAX_HEALTH, targetHp);
			x.host.setHealth((float) Math.min(targetHp, x.host.getHealth() + delta));
		}
		if (effP > x.scaledPlayers) {
			int addP = effP - x.scaledPlayers;
			x.scaledPlayers = effP;
			set(x.host, Attributes.ATTACK_DAMAGE, x.host.getAttributeBaseValue(Attributes.ATTACK_DAMAGE) + 1.5 * addP);
			for (ServerPlayer q : cp.combatants()) {
				q.sendOverlayMessage(Component.literal("The Dread Shadow swells against " + effP + " challengers!").withColor(0xFF3860));
			}
		}
	}
	/** 8.3i: Multi-target shadow spike & dark lance barrage for 2-4 players or 4+ followers. */
	private static void multiAssault(ServerLevel lv, Sh x, Duel.CombatParty party) {
		List<LivingEntity> targets = new ArrayList<>();
		for (ServerPlayer q : party.combatants()) if (q.isAlive() && q.distanceTo(x.host) < 38) targets.add(q);
		for (LivingEntity e : near(lv, x.host.position(), 26)) {
			if (targets.size() >= 6) break;
			if (!targets.contains(e) && !pawn(e)) targets.add(e);
		}
		if (targets.isEmpty()) return;
		snd(lv, x.host.position(), "scream", 1.7, 0.92);
		ring(lv, x.host.position(), 5.0, 0xFF1840, 1.8f);
		for (int i = 0; i < Math.min(5, targets.size()); i++) {
			LivingEntity tgt = targets.get(i);
			Duo.later(i * 4, () -> { if (ALL.contains(x) && x.host.isAlive() && x.dying == 0 && tgt.isAlive()) spike(lv, x, tgt); });
		}
	}
	private static TamableAnimal findTitan(ServerLevel lv, Mob h) {
		for (var f : lv.getEntitiesOfClass(TamableAnimal.class, h.getBoundingBox().inflate(22),
				e -> e.isAlive() && !e.isOrderedToSit() && Followers.isPackFollower(e))) {
			String k = Crewed.key(f);
			if ("apo".equals(k) || ("axiom".equals(k) && (Grip.mega(f) || Grip.fire(f)))) return f;
		}
		return null;
	}
	/** 8.3i: Fair telegraphed Anti-Titan Counter against Mega/Wraithfire Axiom or Apophiss (clear 18-tick warning, never instant/unfair). */
	private static void titanCounter(ServerLevel lv, Sh x, TamableAnimal titan) {
		String k = Crewed.key(titan);
		boolean isApo = "apo".equals(k);
		Vec3 g = floor(lv, titan.position());
		snd(lv, x.host.position(), "bind", 1.6, 0.72);
		for (ServerPlayer q : lv.players()) {
			if (q.distanceTo(x.host) < 36) q.sendOverlayMessage(Component.literal(isApo ? "The Dread Shadow counters Apophiss — brace!" : "The Dread Shadow siphons Axiom's reactor — stay back!").withColor(0xFF4068));
		}
		for (int t = 0; t < 18; t += 3) {
			int q = t;
			then(x, t, () -> {
				Vec3 c = floor(lv, titan.position());
				ring(lv, c, 3.2 - q * 0.08, 0xFF1840, 1.7f);
				Vec3 a = x.host.position().add(0, x.tall * 0.6, 0), b = titan.position().add(0, titan.getBbHeight() * 0.5, 0);
				for (int i = 1; i < 10; i++) {
					Vec3 m = a.lerp(b, i / 10.0);
					lv.sendParticles(new DustParticleOptions(i % 2 == 0 ? 0xD01848 : 0x16040C, 1.4f), m.x, m.y, m.z, 1, 0.04, 0.04, 0.04, 0);
				}
			});
		}
		then(x, 18, () -> {
			if (!titan.isAlive() || x.dying > 0) return;
			Vec3 c = titan.position();
			snd(lv, c, "burst", 1.7, 0.85);
			ring(lv, c, 4.2, 0xFF1840, 2.0f);
			lv.sendParticles(ParticleTypes.SCULK_SOUL, c.x, c.y + 1.0, c.z, 26, 0.5, 0.6, 0.5, 0.08);
			titan.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 1, false, false));
			for (LivingEntity e : near(lv, c, 4.5)) {
				harm(lv, x, e, e == titan ? 15 : 8);
				Vec3 push = e.position().subtract(x.host.position()).multiply(1, 0, 1);
				if (push.lengthSqr() > 0.01) {
					push = push.normalize().scale(0.95);
					e.setDeltaMovement(push.x, 0.38, push.z);
					e.syncVelocity = true;
				}
			}
		});
	}
	// ================================================================ and that's the end of it
	private static void fell(ServerLevel lv, Sh x) {
		if (!x.p.isRemoved()) {
			Duel.honors(x.p);
			ShinyCharm.onDuelVictory(lv, x.host.position(), x.p, x.mimicTier >= 1);
		}
		Duel.won(x.p, "duel"); Duel.jingle(x.p, "shadow.victory");
		Vec3 at = x.host.position(); DuelAmbience.victoryShadow(lv, at, x.p); int tier = Math.max(1, x.of != null && Roster.of(x.of) != null ? tier(x.p, Roster.of(x.of).key) : x.tier); if (x.dying == 0) { lv.sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y + x.tall * .5, at.z, 50, .5, x.tall * .3, .5, .06); snd(lv, at, "die", 2.4, 1); } stop(x);
		run(lv, at, "summon minecraft:experience_orb ~ ~0.6 ~ {Value:" + (120 + 60 * tier + x.mimicTier * 90) + "s}");
		if (x.mimicTier >= 1) {
			// 8.3k: Apex Dread Shadows drop ONLY 1 Dread Essence + 3 Shadow Essence (no extra champion junk or dread tokens)
			run(lv, at, "loot spawn ~ ~0.6 ~ loot bm:items/dread_essence");
			net.minecraft.world.entity.item.ItemEntity es = new net.minecraft.world.entity.item.ItemEntity(lv, at.x, at.y + .6, at.z, OwnShadow.essence(3));
			lv.addFreshEntity(es);
			if (!x.p.isRemoved()) x.p.sendSystemMessage(Component.literal("Apex Dread Shadow defeated! Dropped 1 Dread Essence + 3 Shadow Essence!").withColor(0xF068A8));
		} else {
			run(lv, at, "loot spawn ~ ~0.6 ~ loot bm:entities/champion/zombie");
			for (int i = 0; i < tier; i++) run(lv, at, "loot spawn ~ ~0.6 ~ loot bm:items/dread_token");
			net.minecraft.world.entity.item.ItemEntity es = new net.minecraft.world.entity.item.ItemEntity(lv, at.x, at.y + .6, at.z, OwnShadow.essence(1));
			lv.addFreshEntity(es);
		}
		if (x.as != null && !x.as.isEmpty() && !x.p.isRemoved()) OwnShadow.beat(x.p, x.as.contains(":") ? x.as.substring(0, x.as.indexOf(':')) : x.as);
		if (x.of != null && x.of.isAlive() && Life.STATES.get(x.of) instanceof Life.S st && x.p.level() == lv) { Bonds.of(x.p.getUUID(), st.r.key); Memory.gain(st, 6); OwnShadow.beat(x.p, st.r.key); st.f.heal(st.f.getMaxHealth() * .5f); st.f.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 2400, 0, true, false)); Life.face(st.f, st.r, "happy", 60); x.p.sendSystemMessage(Component.literal("The light closes, and there's nothing where it stood. That one won't be back. " + st.r.name + " stands a little taller.").withColor(0xE8B0C0).withStyle(z -> z.withItalic(true))); Duo.later(26, () -> { if (st.f.isAlive()) Words.say(x.p, st.f, Dangers.word(st.r.key, "ds.won"), Chatter.Kind.SCENE, "happy", "cheer"); }); relief(x.p, st, "ds.slain", 140); }
		end(x, false);
	}
	/** the owner: "Followers are greatly relieved when these things are slain (maybe minus some of the villainous ones or the dread sovereign)": two or three of them say so, one after another */
	static void relief(ServerPlayer p, Life.S but, String what, int first) {
		List<Life.S> l = new ArrayList<>(Life.crew(p)); java.util.Collections.shuffle(l); int n = 0; for (Life.S o : l) { if (o == but || !o.f.isAlive() || o.f.distanceTo(p) > 28) continue; boolean sour = Temper.EVIL.contains(o.r.key) || o.r.key.equals("sovereign"); int w = 16 + Rooms.rnd(24); Duo.later(w, () -> { if (o.f.isAlive()) { Life.face(o.f, o.r, sour ? "serious" : "happy", 120); Life.gesture(o.f, sour ? "tilt" : new String[] { "cheer", "lean", "hug", "pray" }[Rooms.rnd(4)], 34, p.getId()); } });
			if (n < 3 && Dangers.has(o.r.key, what)) { int at = first + 110 * n++; Duo.later(at, () -> { if (o.f.isAlive() && !p.isRemoved()) Words.say(p, o.f, Dangers.word(o.r.key, what), Chatter.Kind.SCENE, sour ? "serious" : "happy", ""); }); } }
	}
	/** (client BattleMusic) it plays while it's told to, once a second, and fades when it isn't; and the second half has its own (rage_music.py) */
	/** 7.0, the owner: "don't let dread shadow sinks into water. they will move out": up to the top of it, and for the nearest dry ground, toward whoever it's after; and if it's not out in two seconds, it goes down into its own dark and comes up on land */
	private static boolean dry(ServerLevel lv, Sh x, LivingEntity prey) {
		Mob h = x.host; if (!h.isInWater() && !h.isInLava()) { x.wet = 0; x.land = null; return false; } x.wet++; h.getNavigation().stop(); h.setAirSupply(h.getMaxAirSupply());
		if (x.land == null || x.wet % 20 == 0) { Vec3 best = null; double bd = 1e9; for (int i = 0; i < 40; i++) { double a = Rooms.rnd(628) / 100.0, r = 2 + Rooms.rnd(180) / 10.0; Vec3 c = h.position().add(Math.cos(a) * r, 0, Math.sin(a) * r); BlockPos q = BlockPos.containing(c.x, h.getY() + 6, c.z); for (int y = 0; y < 14; y++) { BlockPos b = q.below(y); if (!lv.isLoaded(b)) break; if (!lv.getFluidState(b).isEmpty()) break; if (!lv.getBlockState(b.below()).isFaceSturdy(lv, b.below(), net.minecraft.core.Direction.UP)) continue; if (!lv.getBlockState(b).getCollisionShape(lv, b).isEmpty() || !lv.getBlockState(b.above()).getCollisionShape(lv, b.above()).isEmpty()) break; double d = r + .4 * Math.sqrt(prey.distanceToSqr(Vec3.atBottomCenterOf(b))); if (d < bd) { bd = d; best = Vec3.atBottomCenterOf(b); } break; } } if (best != null) x.land = best; }
		boolean under = !lv.getFluidState(BlockPos.containing(h.getX(), h.getY() + .7, h.getZ())).isEmpty(); if (x.land == null) { h.setDeltaMovement(h.getDeltaMovement().x * .8, under ? .24 : .02, h.getDeltaMovement().z * .8); h.needsSync = true; return false; }
		Vec3 v = x.land.subtract(h.position()).multiply(1, 0, 1); double n = v.length(); if (n > .05) v = v.scale(1 / n); if (x.wet > 40) { Vec3 a = h.position(), b = x.land; for (Vec3 q : new Vec3[] { a, b }) { lv.sendParticles(ParticleTypes.SQUID_INK, q.x, q.y + .6, q.z, 40, .4, .7, .4, .06); ring(lv, q, 1.2, 0xD01838, 1.4f); } h.teleportTo(b.x, b.y, b.z); snd(lv, b, "wake", 1.4, 1.3); x.wet = 0; x.land = null; return false; }
		h.setDeltaMovement(v.x * .46, under ? .30 : n < 3 ? .42 : .06, v.z * .46); h.needsSync = true; face(h, x.land); if (x.wet % 4 == 0) lv.sendParticles(ParticleTypes.SQUID_INK, h.getX(), h.getY() + .5, h.getZ(), 4, .3, .2, .3, .02); return true;
	}
	/** out of whoever's own shadow: a black patch under their feet, half a second and more to be off it */
	private static void spike(ServerLevel lv, Sh x, LivingEntity t) {
		Vec3 g = floor(lv, t.position()); snd(lv, g, "whisper", .9, 1.5); for (int k = 0; k < 15; k += 2) { int q = k; Duo.later(k, () -> { ring(lv, g, 1.4, 0xFF1028, 1.2f); ring(lv, g, 1.4 * (1 - q / 15.0), 0x2A0410, 1.6f); }); }
		Duo.later(16, () -> { if (!ALL.contains(x) || x.dying > 0 || !x.host.isAlive()) return; Display.ItemDisplay d = Duel.rise(lv, g, "dsh_blaze", 1.9f, 8); snd(lv, g, "claw", 1.4, .8); lv.sendParticles(ParticleTypes.SQUID_INK, g.x, g.y + .5, g.z, 18, .2, .5, .2, .08); for (LivingEntity e : near(lv, g, 1.4)) { harm(lv, x, e, 7 + 1.5 * x.tier); e.setDeltaMovement(0, .42, 0); e.syncVelocity = true; } });
	}
	/** 7.0, the owner: "give them fire and drowning immunity. Shadows are resistant to all environmental damage. Trying to burn one or put it in lava has it shoot it back at you. (Fire aspect doesn't activate this counterattack)": what it's standing in goes into it; and then it comes out, at you */
	private static void back(ServerLevel lv, Sh x, boolean lava) {
		if (Life.now < x.scorch || Life.now - x.born < COMES || x.dying > 0 || !x.p.isAlive() || x.p.isCreative() || x.p.isSpectator() || x.p.level() != lv || x.p.distanceTo(x.host) > 40) return; x.scorch = Life.now + 90; Mob h = x.host; snd(lv, h.position(), "scream", 1.5, 1.2); x.p.sendOverlayMessage(Component.literal(lava ? "It's drinking the lava!" : "It's swallowed the fire!").withColor(0xFF7A2A));
		for (int k = 0; k < 14; k++) { int q = k; Duo.later(k, () -> { Vec3 c = h.position().add(0, x.tall * .7, 0); for (int i = 0; i < 8; i++) { double a = i * Math.PI / 4 + q * .4, r = 2.4 * (1 - q / 14.0); lv.sendParticles(ParticleTypes.FLAME, c.x + Math.cos(a) * r, c.y - (1 - q / 14.0) * x.tall * .6, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0); } }); }
		for (int b = 0; b < (lava ? 3 : 2); b++) Duo.later(16 + b * 9, () -> {
			if (!ALL.contains(x) || !h.isAlive() || !x.p.isAlive()) return; Vec3 a = h.position().add(0, x.tall * .75, 0), c = x.p.position().add(0, .8, 0); run(lv, a, "playsound minecraft:entity.blaze.shoot hostile @a[distance=..40] ~ ~ ~ 1.2 0.6"); int T = (int) Math.clamp(a.distanceTo(c) / 1.1, 6, 26); Vec3 to = c.add(c.subtract(a).normalize().scale(2)); boolean[] hit = { false };
			for (int k = 1; k <= T; k++) { double u = k / (double) T; Duo.later(k, () -> { if (hit[0]) return; Vec3 q = a.lerp(to, u); lv.sendParticles(lava ? ParticleTypes.LAVA : ParticleTypes.FLAME, q.x, q.y, q.z, lava ? 3 : 10, .15, .15, .15, .02); lv.sendParticles(ParticleTypes.FLAME, q.x, q.y, q.z, 6, .12, .12, .12, .01); lv.sendParticles(new DustParticleOptions(0x140408, 1.8f), q.x, q.y, q.z, 3, .1, .1, .1, 0);
				for (LivingEntity e : near(lv, q, 1.1)) { hit[0] = true; harm(lv, x, e, lava ? 9 : 6); e.igniteForSeconds(5); } }); }
		});
	}
	/**
	 * 7.0, the owner: "dread shadows can pull flying players (not creative mode) out of the air and slam them down for an armor bypassing attack. They don't like when you try to cheese them from the air..." An arm goes up for whoever's been off the ground a second and a half: on wings, on Axiom, on anything. A second and a bit to come down by yourself, and it misses;
	 * or it's got you, and you're on the ground, and so much of that goes past whatever you're wearing. Once in eighteen seconds (twelve, enraged).
	 */
	private static boolean aloft(ServerPlayer p) { if (p.isCreative() || p.isSpectator() || !p.isAlive() || p.isInWater()) return false; Entity r = p.getRootVehicle(); if (r.onGround() || p.onGround()) return false; for (int i = 1; i <= 4; i++) { BlockPos b = BlockPos.containing(r.getX(), r.getY() - i, r.getZ()); if (!p.level().getBlockState(b).getCollisionShape(p.level(), b).isEmpty()) return false; } return true; }
	private static boolean yank(ServerLevel lv, Sh x) {
		Mob h = x.host; ServerPlayer p = x.p; if (x.grab == null) {
			boolean up = aloft(p) && p.level() == lv && p.distanceTo(h) < 56; x.high = up ? x.high + 1 : Math.max(0, x.high - 3); if (x.high < 30 || Life.now < x.reach || !x.verse.isEmpty() || Life.now < x.stun || Life.now < x.busy || x.snare != null && x.snare.busy()) return false;
			stop(x); x.grab = new Limbs(1, "dsh_limb", "dsh_limbtip", 1.5f); x.grabAt = Life.now; x.gripped = false; snd(lv, h.position(), "bind", 2.4, .7); snd(lv, p.position(), "whisper", 1.4, .7); p.sendOverlayMessage(Component.literal("It's reaching up for you - LAND!").withColor(0xFF3050)); return true;
		}
		int k = Life.now - x.grabAt; h.getNavigation().stop(); h.setDeltaMovement(0, Math.min(0, h.getDeltaMovement().y), 0); face(h, p.position()); x.busy = Math.max(x.busy, Life.now + 10); Vec3 at = h.position(), c = p.position().add(0, .9, 0); boolean ok = p.isAlive() && p.level() == lv && !p.isCreative() && !p.isSpectator();
		if (!ok || k > 90 || !x.gripped && k >= 26 && (!aloft(p) || p.distanceTo(h) > 64)) { if (ok && !x.gripped) p.sendOverlayMessage(Component.literal("It missed.").withColor(0xC8C8C8)); x.grab.gone(); x.grab = null; x.high = 0; x.reach = Life.now + (ok && !x.gripped ? 200 : x.raging ? 240 : 360); return false; }
		x.grab.pull = x.gripped ? c : at.add(0, x.tall, 0).lerp(c, Math.clamp(k / 26.0, 0, 1)); x.grab.each(lv, at, h.yBodyRot, x.tall); if (!x.gripped && k % 5 == 0) for (int i = 0; i < 16; i++) { double a = i * Math.PI / 8, r = 1.6 - k * .04; lv.sendParticles(new DustParticleOptions(i % 2 == 0 ? 0xD01838 : 0x0A0208, 1.6f), c.x + Math.cos(a) * r, c.y, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0); }
		if (!x.gripped && k >= 26) { x.gripped = true; x.grabAt = Life.now; p.stopRiding(); p.stopFallFlying(); if (p.getAbilities().flying) { p.getAbilities().flying = false; p.onUpdateAbilities(); } snd(lv, c, "lash", 2, .7); snd(lv, c, "scream", 1.4, .9); p.sendOverlayMessage(Component.literal("It's got you.").withColor(0xFF3050)); return true; }
		if (x.gripped) {
			Vec3 d = at.subtract(p.position()).multiply(1, 0, 1); double n = d.length(); Vec3 in = n < 3 ? Vec3.ZERO : d.scale(Math.min(.9, n * .09) / n); p.stopFallFlying(); p.setDeltaMovement(in.x, -Math.min(2.6, .5 + k * .32), in.z); p.syncVelocity = true; p.resetFallDistance(); lv.sendParticles(ParticleTypes.SQUID_INK, c.x, c.y + .6, c.z, 3, .2, .3, .2, .02);
			if (k > 3 && (p.onGround() || !aloft(p) && k > 5 || p.isInWater())) {
				p.resetFallDistance(); p.setInvulnerableTime(0); float dmg = (5 + 1.5f * x.tier + (x.raging ? 3 : 0)) * (Life.now < x.holyWrath ? 1.38f : 1f); p.hurtServer(lv, lv.damageSources().source(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DAMAGE_TYPE, net.minecraft.resources.Identifier.fromNamespaceAndPath("bm", "sunder")), h, h), dmg); p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 2, false, false));
				Vec3 g = p.position(); lv.sendParticles(ParticleTypes.EXPLOSION, g.x, g.y + .3, g.z, 2, .4, .1, .4, 0); lv.sendParticles(ParticleTypes.SQUID_INK, g.x, g.y + .2, g.z, 40, .8, .1, .8, .12); for (int i = 0; i < 30; i++) { double a = i * Math.PI / 15; lv.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, lv.getBlockState(BlockPos.containing(g.x, g.y - .5, g.z))), g.x + Math.cos(a) * 1.5, g.y + .15, g.z + Math.sin(a) * 1.5, 3, .1, .05, .1, .2); }
				snd(lv, g, "burst", 2, .7); run(lv, g, "playsound minecraft:item.mace.smash_ground_heavy hostile @a[distance=..40] ~ ~ ~ 1.2 0.7"); x.grab.gone(); x.grab = null; x.high = 0; x.reach = Life.now + (x.raging ? 240 : 360); x.busy = Life.now + 24;
			}
		}
		return true;
	}
	private static void music(ServerLevel lv, Sh x, boolean on) {
		String base = x.dying > 0 ? "shadow.ending" : x.rageAt > 0 && Life.now - x.rageAt < 100 ? "shadow.turning" : !on ? "" : x.raging || x.rageAt > 0 ? "shadow.rage" : "shadow.battle";
		String track = (x.mimicTier >= 1 && !base.isEmpty() && !base.equals("shadow.ending")) ? "apex:" + base : base;
		Duel.music(lv, x.host.position(), x.p, track);
	}
	/** the light goes, for as long as a breath: as it comes, and as it gets worse, and never else (Nulls.dark) */
	private static void dim(ServerLevel lv, Vec3 at) { for (ServerPlayer q : lv.players()) if (!q.isCreative() && !q.isSpectator() && q.position().distanceTo(at) < 32) Nulls.dim(q, 70); }
	private static void end(Sh x, boolean seen) {
		if (x.dying == 0) Duel.away(x.crew);
		ALL.remove(x); Duel.battleOver(x.host.getUUID()); if (x.rift != null) { x.rift.discard(); x.rift = null; }          /* (8.0, the owner: "a dread shadow naturally despawned in its idle pose after the 60 second timeout and left this") */
		if (x.grab != null) { x.grab.gone(); x.grab = null; } if (x.snare != null) x.snare.let(false); if (x.limbs != null) x.limbs.gone(); for (Display d : new Display[] { x.beam, x.halo, x.cross }) if (d != null) d.discard(); if (x.seen && x.host.level() instanceof ServerLevel ml && ALL.stream().noneMatch(o -> o.seen && o.p == x.p)) { music(ml, x, false); DuelAmbience.clear(ml, x.host.position(), x.p, false); } stop(x); x.drip.gone(); x.belly.gone(); if (x.pup != null) x.pup.gone(); if (x.eyes != null) x.eyes.discard(); if (x.bar != null) x.bar.removeAllPlayers(); if (seen && x.host.level() instanceof ServerLevel lv && !x.host.isRemoved()) { Vec3 at = x.host.position(); lv.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + x.tall * .5, at.z, 50, .4, x.tall * .3, .4, .02); run(lv, at, "playsound minecraft:entity.phantom.death hostile @a[distance=..24] ~ ~ ~ 0.8 0.5"); }
		for (Display d : x.parts.values()) d.discard(); x.parts.clear(); if (!x.host.isRemoved() && x.host.isAlive()) x.host.discard();
	}
	/**
	 * Anything of a great fight's that's left over from a server that stopped in the middle of one: gone as it loads. (7.0: there was something for this before, and nothing ever called it, so a shadow stood where it was, for good, a statue nobody could touch.)
	 * What's been made since the server started is in MADE; whatever else turns up with one of these tags came out of the save.
	 */
	private static final java.util.Set<Entity> MADE = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>()), OLD = new java.util.HashSet<>();
	static void made(Entity e) { MADE.add(e); }
	static void load(Entity e) { if (MADE.contains(e)) return; var t = e.entityTags(); if (t.contains(PART) || t.contains(HOST) || t.contains(Elites.HOST) || t.contains("bm.zqcrew") || t.contains("bm.velcrew")) OLD.add(e); }
	static void sweep(MinecraftServer s) {
		if (!OLD.isEmpty()) { for (Entity e : List.copyOf(OLD)) if (!MADE.contains(e) && !e.isRemoved()) { for (Entity r : List.copyOf(e.getPassengers())) if (r instanceof Display) r.discard(); e.discard(); } OLD.clear(); }
		// (and never more than two of Apophiss's death scenes at a time: each one moves every body of his that's there)
		if (Life.now % 20 == 3) { List<Entity> l = new ArrayList<>(); for (Entity e : Present.watched("bm.apend")) if (e.isAlive()) l.add(e); for (int i = 2; i < l.size(); i++) l.get(i).discard(); }
	}
	/** (/bmcompanion town shadowsun, and so on) whatever it's at, it does this next */
	static boolean turn(ServerPlayer p) { for (Sh x : ALL) if (x.p == p && Life.now - x.born > COMES && x.dying == 0 && x.rageAt == 0) { x.host.setHealth(x.host.getMaxHealth() * .5f); x.hide.skip(x.host); worse(x); return true; } return false; }
	static boolean force(ServerPlayer p, int k) { for (Sh x : ALL) if (x.p == p && Life.now - x.born > COMES && x.dying == 0) { x.verse.clear(); x.verse.add(k); x.second = 2; x.rest = 0; return true; } return false; }
	/** (/bmcompanion town shadow) — admin force-summon bypasses Golden Cross ward & works even with no crew nearby */
	/** 8.2q: /bmcompanion town shadow spawns ~17 blocks away (outside the 15-block countdown zone) in idle mode so you can initiate normally. */
	static boolean now(ServerPlayer p) { return now(p, false); }
	static boolean now(ServerPlayer p, boolean far) {
		Life.S b = best(p);
		if (b == null) for (Life.S st : Life.crew(p)) if (st.f.isAlive() && Bodies.of(st.f) instanceof Bodies.Body) { b = st; break; }
		if (b == null) for (Life.S st : Life.crew(p)) if (st.f.isAlive()) { b = st; break; }
		return rise(p, b, far, true, !far);
	}
	/** (/bmcompanion town shadowcheck) — report why natural Dread Shadow spawns are or aren't eligible right now */
	static String diagnose(ServerPlayer p) {
		if (!(p.level() instanceof ServerLevel lv)) return "not in level";
		MinecraftServer s = lv.getServer();
		List<String> reasons = new ArrayList<>();
		String night = lv.dimension() == net.minecraft.world.level.Level.OVERWORLD ? Nightfall.which(s) : "";
		if (!night.isEmpty() && !night.equals("blood")) reasons.add("custom night=" + night);
		if (p.isCreative() || p.isSpectator()) reasons.add("creative/spectator");
		if (!hard(s) && !night.equals("blood")) reasons.add("not hard mode");
		if (score(s, "#sw_shadow", "bm.cfg") == 1) reasons.add("switch dreadshadows=off");
		if (lv.dimension() == net.minecraft.world.level.Level.OVERWORLD && !DreadAtmosphere.hasSurvivedDreadNight(p)) reasons.add("need to survive a Dread Night first");
		if (Tethers.hasPackedCross(p)) reasons.add("Golden Cross packed on Rat Pack");
		if (Tethers.holdsCross(p)) reasons.add("holding Golden Cross");
		if (nearCross(lv, p.position(), 64.0)) reasons.add("placed Golden Cross within 64 blocks");
		if (lv.dimension() == net.minecraft.world.level.Level.OVERWORLD && !isNightSky(lv) && !dark(lv, p.blockPosition())) reasons.add("daytime / too bright");
		String duelWhy = Duel.whyBlocked(p, "duel");
		if (!duelWhy.isEmpty()) reasons.add(duelWhy);
		if (Chatter.hushed(p)) reasons.add("hushed/low-HP/vault");
		if (p.tickCount < (OwnShadow.out(p) ? 400 : 600)) reasons.add("login grace (" + (((OwnShadow.out(p) ? 400 : 600) - p.tickCount + 19) / 20) + "s left)");
		if (p.isPassenger() && !(p.getVehicle() instanceof TamableAnimal ax && Axiom.is(ax))) reasons.add("riding non-Axiom mount");
		if (!OwnShadow.out(p) && night.isEmpty() && Math.floorMod((Ties.today() * 31 + p.getUUID().hashCode()) * 2654435761L >>> 9, 2) == 0) reasons.add("tonight is a quiet night for you (1 in 2 nights; having The Shadow out overrides this)");
		String lf = LAST_FAIL.get(p.getUUID());
		int wait = Math.max(0, (NEXT.getOrDefault(p.getUUID(), 0) - Life.now) / 20);
		return reasons.isEmpty() ? "eligible (next check in ~" + wait + "s, shadowOut=" + OwnShadow.out(p) + (lf != null ? "; last spot attempt: " + lf : "") + ")" : "blocked by: " + String.join(", ", reasons);
	}
}
