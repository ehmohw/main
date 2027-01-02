package net.blackmarket.companion.body;

import net.blackmarket.companion.Followers;
import net.blackmarket.companion.mixin.MobGoalsAccess;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import net.minecraft.world.phys.AABB;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * 3.2n: A FOLLOWER IS ITS OWN MOB - the owner: "The mod should treat them as entirely new custom mobs with their own AI and hit
 * boxes ... The invisible wolf mechanic is only a fallback for the datapack."
 *
 * The datapack builds a follower on a hidden vanilla host (a wolf, two of them cats) and drives everything through it - its
 * model, its moves, its blows - so the host stays, as the server's anchor. With the mod, nothing of the wolf is left in it:
 *   SEEN       never drawn (HideHostMixin, the client); its model is all there is.
 *   HIT        by its model's parts (Bodies, PickBodyMixin, ProjectileBodyMixin, ReachBodyMixin) - never the host's box.
 *   HEARD      silent: the wolf's whines, growls, pants and yelps are gone (the follower's own sounds are the datapack's).
 *   ITS AI     the wolf's goals are taken out (begging for food, shaking off water, howling, chasing skeletons and sheep,
 *              attacking whatever its owner hits) and the follower's own put in: it keeps by you (FollowOwnerGoal, hurried
 *              when behind: FollowOwnerGoalMixin), sits when told, looks round, and fights by your battle mode (phase292's
 *              bm.fmode, on its host):
 *                Aggressive  the nearest hostile mob (the datapack's own #bm:hostile) near you, and whatever hurts you;
 *                Neutral     whatever you hit in the last 15 seconds - any mob, or a player - and whatever hurts you;
 *                Passive     nothing.
 * Without the mod the datapack's own fallback is unchanged.
 */
public final class FollowerAI {
	private FollowerAI() {}

	static final Set<TamableAnimal> DONE = Collections.newSetFromMap(new WeakHashMap<>());
	static final TagKey<EntityType<?>> HOSTILE = TagKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("bm", "hostile"));
	static final int HUNT = 15 * 20;          // (ticks: what you hit stays your followers' foe, in Neutral)
	static final double NEAR = 16;            // (how far round you a follower looks for a foe, in Aggressive)

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			tickUnderwaterSwim(s);
			if (net.blackmarket.companion.Perf.every(s.getTickCount(), 10, 7)) tick(s);
		});
	}

	/** 8.3c: Smooth 3D underwater swimming so followers dive and swim alongside you instead of bobbing on the surface! */
	private static boolean wantsUnderwaterSwim(TamableAnimal f, ServerPlayer owner) {
		if (owner == null || !f.isAlive() || f.isOrderedToSit() || f.isPassenger() || Crew.post(f) != null) return false;
		if (f.level() != owner.level()) return false;
		LivingEntity tgt = f.getTarget();
		if (tgt != null && tgt.isAlive() && tgt.isInWater() && (tgt.isUnderWater() || tgt.getY() < f.getY() - 0.6)) return true;
		return owner.isInWater() && (owner.isUnderWater() || owner.isSwimming() || owner.getY() < f.getY() - 0.8);
	}

	private static final java.util.Map<java.util.UUID, net.minecraft.world.phys.Vec3> LAST_SWIM_POS = new java.util.HashMap<>();
	private static final java.util.Map<java.util.UUID, Integer> OWNER_IDLE_WATER_TICKS = new java.util.HashMap<>();

	private static boolean isOwnerIdleUnderwater(ServerPlayer p) {
		return OWNER_IDLE_WATER_TICKS.getOrDefault(p.getUUID(), 0) >= 12;
	}

	private static void tickUnderwaterSwim(MinecraftServer s) {
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			if (!(p.level() instanceof ServerLevel lv)) continue;
			boolean pInWater = p.isInWater();
			if (pInWater) {
				net.minecraft.world.phys.Vec3 prev = LAST_SWIM_POS.put(p.getUUID(), p.position());
				boolean moved = prev == null || prev.distanceToSqr(p.position()) > 0.0035;
				OWNER_IDLE_WATER_TICKS.put(p.getUUID(), moved ? 0 : Math.min(200, OWNER_IDLE_WATER_TICKS.getOrDefault(p.getUUID(), 0) + 1));
			} else {
				LAST_SWIM_POS.remove(p.getUUID());
				OWNER_IDLE_WATER_TICKS.remove(p.getUUID());
			}
			if (!pInWater && (s.getTickCount() & 3) != 0) continue;
			boolean ownerIdle = isOwnerIdleUnderwater(p);
			for (TamableAnimal f : Crew.mine(p, 40)) {
				if (!f.isAlive() || f.level() != lv || !f.isInWater() || f.isOrderedToSit() || f.isPassenger()) continue;
				if (!wantsUnderwaterSwim(f, p)) continue;
				// Never drown while diving with the player!
				if (f.getAirSupply() < f.getMaxAirSupply()) f.setAirSupply(f.getMaxAirSupply());
				if (s.getTickCount() % 20 == 0) {
					f.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WATER_BREATHING, 80, 0, true, false, false));
				}
				LivingEntity tgt = f.getTarget();
				if (tgt != null && tgt.isAlive() && tgt.level() == lv && tgt.isInWater()) {
					net.minecraft.world.phys.Vec3 goal = tgt.position().add(0, tgt.getBbHeight() * 0.45, 0);
					net.minecraft.world.phys.Vec3 delta = goal.subtract(f.position());
					double dist = delta.length();
					if (dist > 1.6) {
						double spd = Math.min(0.32, 0.14 + dist * 0.025);
						net.minecraft.world.phys.Vec3 want = delta.scale(spd / dist);
						net.minecraft.world.phys.Vec3 cur = f.getDeltaMovement();
						f.setDeltaMovement(cur.x * 0.45 + want.x * 0.55, cur.y * 0.45 + want.y * 0.55, cur.z * 0.45 + want.z * 0.55);
						f.syncVelocity = true;
						float yaw = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
						f.setYRot(yaw); f.setYBodyRot(yaw); f.setYHeadRot(yaw);
					}
					continue;
				}
				// 8.3g: When the player is idle underwater, stop circling/pushing them — smoothly tread water in place!
				double distToOwner = f.distanceTo(p);
				if (ownerIdle && distToOwner <= 6.2) {
					f.getNavigation().stop();
					net.minecraft.world.phys.Vec3 cur = f.getDeltaMovement();
					double targetY = p.getY() + 0.15 + 0.08 * Math.sin((s.getTickCount() + f.getId() * 11) * 0.09);
					double dy = Math.clamp((targetY - f.getY()) * 0.14, -0.07, 0.07);
					double vx = cur.x * 0.45, vz = cur.z * 0.45;
					// If crowding right against the player, drift gently outward so we NEVER push them!
					if (distToOwner < 2.2) {
						net.minecraft.world.phys.Vec3 away = f.position().subtract(p.position()).multiply(1, 0, 1);
						if (away.lengthSqr() < 0.001) away = new net.minecraft.world.phys.Vec3(Math.cos(f.getId()), 0, Math.sin(f.getId()));
						away = away.normalize().scale(0.08);
						vx = away.x; vz = away.z;
					}
					f.setDeltaMovement(vx, dy, vz);
					f.syncVelocity = true;
					net.minecraft.world.phys.Vec3 toOwner = p.position().subtract(f.position());
					if (toOwner.horizontalDistanceSqr() > 0.05) {
						float yaw = (float) Math.toDegrees(Math.atan2(-toOwner.x, toOwner.z));
						f.setYRot(yaw); f.setYBodyRot(yaw); f.setYHeadRot(yaw);
					}
					continue;
				}
				// Swimming along with a moving player (keep a polite 3.0 block radius so they never collide)
				double rad = Math.toRadians(p.getYRot() + 180.0 + ((f.getId() % 3) - 1) * 48.0);
				net.minecraft.world.phys.Vec3 goal = p.position().add(-Math.sin(rad) * 3.0, 0.25, Math.cos(rad) * 3.0);
				net.minecraft.world.phys.Vec3 delta = goal.subtract(f.position());
				double dist = delta.length();
				if (dist > 28.0 && p.isUnderWater()) {
					net.minecraft.core.BlockPos bp = net.minecraft.core.BlockPos.containing(goal);
					if (lv.getFluidState(bp).is(net.minecraft.tags.FluidTags.WATER)) {
						f.teleportTo(goal.x, goal.y, goal.z);
						continue;
					}
				}
				if (dist > 2.2 && distToOwner > 2.4) {
					double spd = Math.min(0.32, 0.14 + dist * 0.025);
					net.minecraft.world.phys.Vec3 want = delta.scale(spd / dist);
					net.minecraft.world.phys.Vec3 cur = f.getDeltaMovement();
					f.setDeltaMovement(cur.x * 0.45 + want.x * 0.55, cur.y * 0.45 + want.y * 0.55, cur.z * 0.45 + want.z * 0.55);
					f.syncVelocity = true;
					float yaw = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
					f.setYRot(yaw); f.setYBodyRot(yaw); f.setYHeadRot(yaw);
				} else {
					f.getNavigation().stop();
					net.minecraft.world.phys.Vec3 cur = f.getDeltaMovement();
					double dy = Math.clamp((goal.y - f.getY()) * 0.14, -0.08, 0.08);
					f.setDeltaMovement(cur.x * 0.55, dy, cur.z * 0.55);
					f.syncVelocity = true;
				}
			}
		}
	}

	/** 8.3c: Replaces vanilla FloatGoal — floats normally on the surface unless diving underwater with owner/target! */
	static final class SmartSwimGoal extends FloatGoal {
		private final TamableAnimal f;
		SmartSwimGoal(TamableAnimal f) { super(f); this.f = f; }
		@Override public boolean canUse() {
			if (f.getOwner() instanceof ServerPlayer sp && wantsUnderwaterSwim(f, sp)) return false;
			return super.canUse();
		}
		@Override public boolean canContinueToUse() {
			if (f.getOwner() instanceof ServerPlayer sp && wantsUnderwaterSwim(f, sp)) return false;
			return super.canContinueToUse();
		}
	}

	static void tick(MinecraftServer s) {
		Objective mode = s.getScoreboard().getObjective("bm.fmode");
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			if (!(p.level() instanceof ServerLevel level)) continue;
			List<TamableAnimal> near = level.getEntitiesOfClass(TamableAnimal.class, p.getBoundingBox().inflate(64), Followers::isPackFollower);
			for (TamableAnimal f : near) {
				if (!DONE.contains(f)) own(f);
				if (f.getOwner() == p) { fight(f, p, mode == null ? 0 : modeOf(s, f, mode)); unstick(f, p); }
			}
		}
	}

	static int modeOf(MinecraftServer s, TamableAnimal f, Objective o) {
		ReadOnlyScoreInfo i = s.getScoreboard().getPlayerScoreInfo(f, o);
		return i == null ? 0 : i.value();
	}

	/** the wolf's goals out, the follower's in */
	static void own(TamableAnimal f) {
		DONE.add(f);
		MobGoalsAccess g = (MobGoalsAccess) f;
		g.bm$goals().removeAllGoals(x -> true);
		g.bm$targets().removeAllGoals(x -> true);
		g.bm$goals().addGoal(1, new SmartSwimGoal(f));
		// (3.2r) the way to you: through doors (opened, and shut behind - never in a protected place: GuardDoorMixin), and across
		// water rather than round every pond
		f.getNavigation().setCanOpenDoors(true);
		f.getNavigation().setCanFloat(true);
		f.setPathfindingMalus(net.minecraft.world.level.pathfinder.PathType.DOOR_WOOD_CLOSED, 0.0f);
		f.setPathfindingMalus(net.minecraft.world.level.pathfinder.PathType.WATER, 2.0f);
		f.setPathfindingMalus(net.minecraft.world.level.pathfinder.PathType.WATER_BORDER, 0.0f);
		// (3.3c) round the webs: cobwebs are on 26.4's "sticky" pathfinding list (phase298) - a follower goes further round than most
		f.setPathfindingMalus(net.minecraft.world.level.pathfinder.PathType.STICKY, 16.0f);
		g.bm$goals().addGoal(3, new net.minecraft.world.entity.ai.goal.OpenDoorGoal(f, true));
		g.bm$goals().addGoal(2, new SitWhenOrderedToGoal(f));
		g.bm$goals().addGoal(4, new MeleeAttackGoal(f, 1.2, true));
		g.bm$goals().addGoal(5, new HoldGoal(f));                 // (3.2r: Hold - its post, before following you)
		g.bm$goals().addGoal(5, new net.blackmarket.companion.life.Life.Walk(f));   // (3.4a: where its own life takes it - a seat, a fetch, a scene)
		g.bm$goals().addGoal(5, new net.blackmarket.companion.life.Life.Stay(f));   // (3.4f: in a scene, on its spot - not back to you mid-line)
		g.bm$goals().addGoal(6, new net.blackmarket.companion.life.March.Go(f));    // (its own place beside you, on the road)
		g.bm$goals().addGoal(7, new FollowOwnerGoal(f, 1.0, 5.0f, 2.5f));
		g.bm$goals().addGoal(8, new SpaceGoal(f));                // (3.5h: step aside via normal pathfinding if overlapping another follower)
		g.bm$goals().addGoal(9, new CalmFaceOwnerGoal(f));        // (3.5q: keep idle host yaw smoothly aligned with owner instead of spinning randomly 360°)
		g.bm$goals().addGoal(10, new LookAtPlayerGoal(f, Player.class, 10.0f));
		f.setSilent(true);
	}

	/** its foe, by its owner's battle mode */
	static void fight(TamableAnimal f, ServerPlayer p, int mode) {
		LivingEntity t = f.getTarget();
		// (3.2r) your order first: the one you set them on, whatever the mode; holding, only what comes near its post
		LivingEntity ord = f.isOrderedToSit() ? null : Crew.ordered(p);
		if (ord != null && ok(f, p, ord)) { if (t != ord) f.setTarget(ord); return; }
		if (t != null && net.blackmarket.companion.life.Temper.wont(f, p, t)) f.setTarget(t = null);          // (3.7e: an innocent, whom it would tell you off for hitting)
		net.minecraft.world.phys.Vec3 post = Crew.post(f);
		if (post != null) {
			if (t != null && (t.position().distanceToSqr(post) > Crew.HOLD_R * Crew.HOLD_R || !ok(f, p, t))) f.setTarget(t = null);
			if (mode == 2 || f.isOrderedToSit()) return;
			if (t == null) {
				for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(post, post).inflate(Crew.HOLD_R),
						e -> e.getType().builtInRegistryHolder().is(HOSTILE) || e == p.getLastHurtByMob())) {
					if (ok(f, p, e)) { f.setTarget(e); break; }
				}
			}
			return;
		}
		if (mode == 2 || f.isOrderedToSit()) { if (t != null) f.setTarget(null); return; }
		if (t != null && ok(f, p, t) && t.distanceToSqr(p) < 32 * 32) {
			// (3.6u: a player's never hunted for good: only while it's fresh, whatever the mode)
			boolean fresh = t == recentHit(p) || t == p.getLastHurtByMob() && (!(t instanceof Player) || p.tickCount - p.getLastHurtByMobTimestamp() < HUNT);
			if (mode == 0 && !(t instanceof Player) || fresh) return;
		}
		LivingEntity next = null;
		LivingEntity by = p.getLastHurtByMob();
		if (by != null && p.tickCount - p.getLastHurtByMobTimestamp() < HUNT && ok(f, p, by)) next = by;
		if (next == null && mode == 1) { next = recentHit(p); if (next != null && net.blackmarket.companion.life.Temper.wont(f, p, next)) next = null; }
		if (next == null && mode == 0) {
			double best = NEAR * NEAR;
			for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(NEAR), e -> e.getType().builtInRegistryHolder().is(HOSTILE))) {
				if (!ok(f, p, e)) continue;
				double d = e.distanceToSqr(f);
				if (d < best) { best = d; next = e; }
			}
		}
		if (next != t) f.setTarget(next);
	}

	/** (the owner: "Emma can suddenly jerk up if she's lounging at the beach": sitting still, seven blocks off, she was "stuck", and was fetched. Life.settled: not her)
	 *  3.2r: STUCK - following you, but it hasn't got anywhere for 4 s: a fresh path; for 8 s: it comes to you (a safe spot by you) */
	record Last(net.minecraft.world.phys.Vec3 at, int since) {}
	static final java.util.Map<TamableAnimal, Last> LAST = new WeakHashMap<>();
	static void unstick(TamableAnimal f, ServerPlayer p) {
		if (f.isOrderedToSit() || Crew.post(f) != null || Crew.stray(f) || f.getTarget() != null || f.isPassenger() || f.distanceToSqr(p) < 6 * 6 || f.distanceToSqr(p) < 20 * 20 && net.blackmarket.companion.life.Life.settled(f) || f.level() != p.level()) { LAST.remove(f); return; }
		Last l = LAST.get(f);
		if (l == null || l.at().distanceToSqr(f.position()) > 1.0) { LAST.put(f, new Last(f.position(), f.tickCount)); return; }
		int idle = f.tickCount - l.since();
		if (idle >= 160) { f.tryToTeleportToOwner(); LAST.remove(f); }
		else if (idle >= 80 && idle < 90) f.getNavigation().moveTo(p, 1.2);
	}

	/** a foe any follower of p's may go for */
	static boolean okFor(ServerPlayer p, LivingEntity e) { return ok(null, p, e); }

	/** 3.5h: distinct formation target behind/beside owner when 2+ pack followers are following (pure pathfinding, never touches velocity or displays) */
	public static net.minecraft.world.phys.Vec3 formationSpot(ServerLevel level, TamableAnimal f, LivingEntity owner) {
		List<TamableAnimal> group = level.getEntitiesOfClass(TamableAnimal.class, owner.getBoundingBox().inflate(24),
			e -> Followers.isPackFollower(e) && e.isAlive() && e.getOwner() == owner
				&& !e.isOrderedToSit() && !e.isInSittingPose() && !e.isPassenger() && e.getTarget() == null && Crew.post(e) == null);
		int count = group.size();
		if (count < 2 && net.blackmarket.companion.life.March.wide(f) <= 1.1) return null;
		// (4.4: each has as much of the fan behind you as its own body takes, and stands as far off as it needs to: a big one isn't in your face)
		group.sort(java.util.Comparator.comparingInt(net.minecraft.world.entity.Entity::getId));
		double all = 0, mine = 0, deep = 2.6;
		for (TamableAnimal e : group) { double r = net.blackmarket.companion.life.March.wide(e); if (e == f) mine = all + r + 0.35; all += 2 * r + 0.7; }
		if (!group.contains(f)) return null;
		deep = Math.max(deep, Math.max(all / Math.toRadians(230), net.blackmarket.companion.life.March.near(f) + 0.4));
		double rad = Math.toRadians(owner.getYRot() + 180.0) + (mine - all / 2) / deep;
		double tx = owner.getX() - Math.sin(rad) * deep;
		double tz = owner.getZ() + Math.cos(rad) * deep;
		return walkable(level, f, tx, owner.getY(), tz);
	}

	public static net.minecraft.world.phys.Vec3 stand(ServerLevel level, TamableAnimal f, double x, double y, double z) { return walkable(level, f, x, y, z); }
	static net.minecraft.world.phys.Vec3 walkable(ServerLevel level, TamableAnimal f, double x, double baseY, double z) {
		for (int dy = 2; dy >= -3; dy--) {
			net.minecraft.core.BlockPos at = net.minecraft.core.BlockPos.containing(x, baseY + dy, z);
			net.minecraft.core.BlockPos below = at.below();
			if (!level.getBlockState(below).isFaceSturdy(level, below, net.minecraft.core.Direction.UP)) continue;
			net.minecraft.world.phys.Vec3 v = new net.minecraft.world.phys.Vec3(x, at.getY(), z);
			AABB box = f.getDimensions(f.getPose()).makeBoundingBox(v);
			if (level.noCollision(f, box) && !level.containsAnyLiquid(box)) return v;
		}
		return null;
	}

	/** 3.5h: PERSONAL SPACE - when standing idle and overlapping a lower-ID follower, calmly walk ~1.9 blocks aside via vanilla PathNavigation */
	static final class SpaceGoal extends net.minecraft.world.entity.ai.goal.Goal {
		static final double GAP = 0.45;
		static final double[] FAN = { 0, 35, -35, 70, -70, 110, -110 };
		final TamableAnimal f;
		int cooldown;
		net.minecraft.world.phys.Vec3 dest;
		/** 6.2, the owner, of a film of the Lightbringer on a ledge: "Lots of weird sliding around": there was nowhere to step back to, so it stepped one way, was still too near, and stepped the other, for good. Somewhere it can really get to, or nowhere; and two goes at it, till you've moved */
		net.minecraft.world.phys.Vec3 stood; int tries;
		private boolean reach(net.minecraft.world.phys.Vec3 v) { var path = f.getNavigation().createPath(net.minecraft.core.BlockPos.containing(v), 0); return path != null && path.canReach(); }

		private static boolean great(TamableAnimal e) { return net.blackmarket.companion.life.Grip.mega(e); }
		private static boolean ahead(TamableAnimal a, TamableAnimal b) { return great(a) != great(b) ? great(a) : a.getId() < b.getId(); }
		SpaceGoal(TamableAnimal f) { this.f = f; setFlags(java.util.EnumSet.of(Flag.MOVE)); }

		@Override
		public boolean canUse() {
			if (net.blackmarket.companion.life.Life.settled(f)) return false;             // (at something: it isn't to be shuffled off it)
			if (cooldown > 0) { cooldown--; return false; }
			if (!(f.level() instanceof ServerLevel level)) return false;
			if (!f.isAlive() || f.isOrderedToSit() || f.isInSittingPose() || f.isPassenger() || f.isNoAi()
				|| f.getTarget() != null || Crew.post(f) != null || f.entityTags().contains("bm.lfh")
				|| !f.getNavigation().isDone()) return false;
			if (f.getOwner() instanceof LivingEntity o0) { if (stood == null || stood.distanceToSqr(o0.position()) > 1.5 * 1.5) { stood = o0.position(); tries = 0; } if (tries >= 2) return false; }
			double me = net.blackmarket.companion.life.March.wide(f);
			// (4.4: first of all, off YOU: a big one stood where its body's round your head, and you couldn't see)
			if (f.getOwner() instanceof net.minecraft.server.level.ServerPlayer p && p.level() == level && !p.isPassenger() && Math.abs(p.getY() - f.getY()) < 3) {
				double need = net.blackmarket.companion.life.March.near(f) - 0.5, dx = f.getX() - p.getX(), dz = f.getZ() - p.getZ(), d = Math.hypot(dx, dz);
				if (me > 0.9 && d < need) {
					double a0 = d < 0.05 ? Math.toRadians(p.getYRot() - 90) : Math.atan2(dz, dx);
					for (double deg : FAN) {
						double a = a0 + Math.toRadians(deg);
						net.minecraft.world.phys.Vec3 cand = walkable(level, f, p.getX() + Math.cos(a) * (need + 0.6), f.getY(), p.getZ() + Math.sin(a) * (need + 0.6));
						if (cand != null && Math.abs(cand.y - f.getY()) < 1.1 && reach(cand)) { dest = cand; return true; }
					}
				}
			}
			TamableAnimal closer = null;
			double best = 1e9, step = 1.9;
			for (TamableAnimal o : level.getEntitiesOfClass(TamableAnimal.class, f.getBoundingBox().inflate(7),
					// (6.9, the owner, of Leo with a claw of Mega Axiom's on his shoulder: "he also doesn't properly space out from other followers in mega form. leo is probably afwaid": whoever's smaller gets out from under, whichever was here first; and on a slope as well)
					e -> e != f && e.isAlive() && ahead(e, f) && Followers.isPackFollower(e) && !e.isPassenger())) {
				if (Math.abs(o.getY() - f.getY()) > (great(o) ? 4 : 1.5)) continue;
				double dx = f.getX() - o.getX(), dz = f.getZ() - o.getZ();
				double d2 = dx * dx + dz * dz;
				double want = Math.min(1.5, 0.5 * (me + net.blackmarket.companion.life.March.wide(o)) + GAP + 0.4) + Math.max(0, me + net.blackmarket.companion.life.March.wide(o) - 1.6) * 0.8;
				if (great(o)) want = Math.max(want, 3.6 + me * .5);
				if (d2 < want * want && d2 < best) { best = d2; closer = o; step = want + 0.4; }
			}
			if (closer == null) { cooldown = 10; return false; }
			double dx = f.getX() - closer.getX(), dz = f.getZ() - closer.getZ();
			double baseAng = (dx * dx + dz * dz < 1e-4) ? ((f.getId() * 2.399963229728653) % (Math.PI * 2)) : Math.atan2(dz, dx);
			for (double deg : FAN) {
				double a = baseAng + Math.toRadians(deg);
				double tx = closer.getX() + Math.cos(a) * step, tz = closer.getZ() + Math.sin(a) * step;
				net.minecraft.world.phys.Vec3 cand = walkable(level, f, tx, f.getY(), tz);
				if (cand == null) continue;
				boolean busy = false;
				for (TamableAnimal o : level.getEntitiesOfClass(TamableAnimal.class, new AABB(cand.x - 1.3, cand.y - 1.5, cand.z - 1.3, cand.x + 1.3, cand.y + 1.5, cand.z + 1.3),
						e -> e != f && e.isAlive() && Followers.isPackFollower(e))) {
					double ox = o.getX() - cand.x, oz = o.getZ() - cand.z;
					if (ox * ox + oz * oz < 1.3 * 1.3) { busy = true; break; }
				}
				if (!busy && Math.abs(cand.y - f.getY()) < (great(closer) ? 3.1 : 1.1) && reach(cand)) { dest = cand; return true; }
			}
			cooldown = 20;
			return false;
		}

		@Override
		public void start() {
			if (dest != null) f.getNavigation().moveTo(dest.x, dest.y, dest.z, 0.95);
			cooldown = 25; tries++;
		}

		@Override
		public boolean canContinueToUse() {
			return dest != null && !f.getNavigation().isDone() && !f.isOrderedToSit() && f.getTarget() == null && !f.isNoAi();
		}

		@Override
		public void stop() { dest = null; }
	}

	/** 3.5q: CALM IDLE FACING - replaces vanilla RandomLookAroundGoal so standing followers don't spin randomly 180° away
	 *  from the datapack's face_you yaw (which caused limbs to twist and clip across the torso when standing idle or within 1.5 blocks). */
	static final class CalmFaceOwnerGoal extends net.minecraft.world.entity.ai.goal.Goal {
		final TamableAnimal f;
		CalmFaceOwnerGoal(TamableAnimal f) { this.f = f; setFlags(java.util.EnumSet.of(Flag.LOOK)); }
		@Override
		public boolean canUse() {
			if (f.entityTags().contains("bm.rmpet")) return false;                       // (at home that's its stand)
			LivingEntity o = f.getOwner();
			return o != null && o.isAlive() && o.level() == f.level() && f.getTarget() == null
				&& !f.isOrderedToSit() && !f.isPassenger() && !f.isNoAi() && !f.entityTags().contains("bm.lfh")
				&& f.getNavigation().isDone() && f.distanceToSqr(o) <= 10.0 * 10.0;
		}
		@Override public boolean canContinueToUse() { return canUse(); }
		@Override
		public void tick() {
			LivingEntity o = f.getOwner();
			if (o == null) return;
			double dx = o.getX() - f.getX(), dz = o.getZ() - f.getZ();
			if (dx * dx + dz * dz < 0.04) return;
			float target = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
			float cur = f.getYRot();
			float diff = net.minecraft.util.Mth.wrapDegrees(target - cur);
			if (Math.abs(diff) > 2.0f) {
				float next = cur + Math.max(-8.0f, Math.min(8.0f, diff));
				f.setYRot(next);
				f.setYBodyRot(next);
				f.setYHeadRot(next);
			}
			f.getLookControl().setLookAt(o, 10.0f, 10.0f);
		}
	}

	/** 3.2r: HOLD - at its post: back to it when it's strayed (a fight over), else stand there - never following you */
	static final class HoldGoal extends net.minecraft.world.entity.ai.goal.Goal {
		final TamableAnimal f;
		HoldGoal(TamableAnimal f) { this.f = f; setFlags(java.util.EnumSet.of(Flag.MOVE)); }
		@Override public boolean canUse() { return Crew.post(f) != null && f.getTarget() == null && !f.isOrderedToSit(); }
		@Override public boolean canContinueToUse() { return canUse(); }
		@Override public void tick() {
			var post = Crew.post(f);
			if (post == null) return;
			if (f.position().distanceToSqr(post) > 2.25) { if (f.getNavigation().isDone()) f.getNavigation().moveTo(post.x, post.y, post.z, 1.1); }
			else if (!f.getNavigation().isDone()) f.getNavigation().stop();
		}
	}

	static LivingEntity recentHit(ServerPlayer p) {
		LivingEntity h = p.getLastHurtMob();
		return h != null && p.tickCount - p.getLastHurtMobTimestamp() < HUNT ? h : null;
	}

	/** a foe it may go for: alive, not its owner, not one of the pack's own followers, not an invisible host or a framed figure */
	static boolean ok(TamableAnimal f, ServerPlayer p, LivingEntity e) { if (e != null && e.entityTags().contains("bm.idlefoe")) return false;             // (6.9, the owner: "Aggressive followers will not attempt to attack them in their idle state")
		if (e == null || !e.isAlive() || e == p || e == f || e.isInvulnerable()) return false;
		if (e instanceof Player q && (q.isCreative() || q.isSpectator() || Truce.with(q))) return false;
		if (Followers.isPackFollower(e)) return false;
		for (String t : e.entityTags()) if (t.equals("bm.npc") || t.equals("bm.ffpet") || t.equals("bm.kept") || t.equals("bm.wanted")) return false;
		return true;
	}
}
