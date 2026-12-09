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
		ServerTickEvents.END_SERVER_TICK.register(s -> { if (s.getTickCount() % 10 == 0) tick(s); });
	}

	static void tick(MinecraftServer s) {
		Objective mode = s.getScoreboard().getObjective("bm.fmode");
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			if (!(p.level() instanceof ServerLevel level)) continue;
			List<TamableAnimal> near = level.getEntitiesOfClass(TamableAnimal.class, p.getBoundingBox().inflate(64), Followers::isPackFollower);
			for (TamableAnimal f : near) {
				if (!DONE.contains(f)) own(f);
				if (f.getOwner() == p) fight(f, p, mode == null ? 0 : modeOf(s, f, mode));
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
		g.bm$goals().addGoal(1, new FloatGoal(f));
		g.bm$goals().addGoal(2, new SitWhenOrderedToGoal(f));
		g.bm$goals().addGoal(4, new MeleeAttackGoal(f, 1.2, true));
		g.bm$goals().addGoal(6, new FollowOwnerGoal(f, 1.0, 6.0f, 2.5f));
		g.bm$goals().addGoal(9, new LookAtPlayerGoal(f, Player.class, 8.0f));
		g.bm$goals().addGoal(10, new RandomLookAroundGoal(f));
		f.setSilent(true);
	}

	/** its foe, by its owner's battle mode */
	static void fight(TamableAnimal f, ServerPlayer p, int mode) {
		LivingEntity t = f.getTarget();
		if (mode == 2 || f.isOrderedToSit()) { if (t != null) f.setTarget(null); return; }
		if (t != null && ok(f, p, t) && t.distanceToSqr(p) < 32 * 32) {
			if (mode == 0 || t == p.getLastHurtByMob() || t == recentHit(p)) return;
		}
		LivingEntity next = null;
		LivingEntity by = p.getLastHurtByMob();
		if (by != null && p.tickCount - p.getLastHurtByMobTimestamp() < HUNT && ok(f, p, by)) next = by;
		if (next == null && mode == 1) next = recentHit(p);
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

	static LivingEntity recentHit(ServerPlayer p) {
		LivingEntity h = p.getLastHurtMob();
		return h != null && p.tickCount - p.getLastHurtMobTimestamp() < HUNT ? h : null;
	}

	/** a foe it may go for: alive, not its owner, not one of the pack's own followers, not an invisible host or a framed figure */
	static boolean ok(TamableAnimal f, ServerPlayer p, LivingEntity e) {
		if (e == null || !e.isAlive() || e == p || e == f || e.isInvulnerable()) return false;
		if (e instanceof Player q && (q.isCreative() || q.isSpectator())) return false;
		if (Followers.isPackFollower(e)) return false;
		for (String t : e.entityTags()) if (t.equals("bm.npc") || t.equals("bm.ffpet")) return false;
		return true;
	}
}
