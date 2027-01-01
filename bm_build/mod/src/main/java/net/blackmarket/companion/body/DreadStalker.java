package net.blackmarket.companion.body;

import net.blackmarket.companion.life.DreadAtmosphere;
import net.blackmarket.companion.life.Seat;
import net.blackmarket.companion.mixin.DisplayAccess;
import net.blackmarket.companion.mixin.ItemDisplayAccess;
import net.blackmarket.companion.mixin.MobGoalsAccess;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Brightness;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreHolder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 3.5k / 8.0e / 8.0g: Dread Night Stalker safeguards, emergence animation, AI target lock, and unified rig sync:
 *  1. Creative-mode players can directly punch and kill Dread Stalkers (Survival remains unkillable via Resistance 10).
 *  2. Whenever it is not a Dread Night, any loaded Dread Stalker (bm.stalker) and its display parts vanish.
 *  3. Emergence (8.0e): Newly spawned Stalkers rise slowly out of a churning dark sculk/ash fissure in the ground
 *     over 34 ticks (1.7s) with bone-crack and rumble cues instead of popping in from thin air.
 *  4. AI Target Lock (8.0g): Strips vanilla Zombie targeting goals so Stalkers NEVER attack Iron Golems or Villagers,
 *     keeps Iron Golems from aggroing Stalkers, and locks directly onto the assigned player quarry (avoiding the
 *     datapack's 3-second fake-damage hurt stutter).
 *  5. Unified Rig Sync (8.0g): Takes full ownership of all 10 bm.stkpart displays (plus glowing shadow eyes for the
 *     35% Shadow Stalker variant) and detaches their bm.stkid score from the datapack's p181/stk/tick so the datapack
 *     never fights Java with offset teleports, pose overwrites, or normal-head model flashes.
 */
public final class DreadStalker {
	private DreadStalker() {}

	private static final int EMERGE_TICKS = 34;
	private static final DustParticleOptions DREAD_DUST = new DustParticleOptions(0x5A0610, 1.5f);
	private static final Map<UUID, int[]> EMERGE = new HashMap<>(); // uuid -> {age, startGameTick}
	private static final Map<UUID, Float> YAW = new HashMap<>();
	private static final Map<UUID, List<Display.ItemDisplay>> PARTS = new HashMap<>();

	private static int roleOf(Entity d) {
		var tags = d.entityTags();
		if (tags.contains("bm.stk_eyes"))   return 2; // locked to R_HEAD without bm.stkp_head
		if (tags.contains("bm.stkp_body"))  return 1;
		if (tags.contains("bm.stkp_head"))  return 2;
		if (tags.contains("bm.stkp_armr"))  return 3;
		if (tags.contains("bm.stkp_forer")) return 4;
		if (tags.contains("bm.stkp_arml"))  return 5;
		if (tags.contains("bm.stkp_forel")) return 6;
		if (tags.contains("bm.stkp_legr"))  return 7;
		if (tags.contains("bm.stkp_shinr")) return 8;
		if (tags.contains("bm.stkp_legl"))  return 9;
		if (tags.contains("bm.stkp_shinl")) return 10;
		return 0;
	}

	private static String partModelForRole(int role) {
		return switch (role) {
			case 1 -> "st_body";
			case 2 -> "st_head";
			case 3 -> "st_armr";
			case 4 -> "st_forer";
			case 5 -> "st_arml";
			case 6 -> "st_forel";
			case 7 -> "st_legr";
			case 8 -> "st_shinr";
			case 9 -> "st_legl";
			case 10 -> "st_shinl";
			default -> null;
		};
	}

	public static void init() {
		Hush.init();
		Present.watch("bm.stalker", "bm.stkpart");

		// Block Iron Golems and Stalkers from ever damaging each other
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
			Entity attacker = source.getEntity();
			if (entity.entityTags().contains("bm.stalker") && attacker instanceof IronGolem) return false;
			if (entity instanceof IronGolem && attacker != null && attacker.entityTags().contains("bm.stalker")) return false;
			return true;
		});

		// 1. Creative-only kill on punch (Survival remains unkillable via Resistance 10)
		AttackEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
			if (level.isClientSide() || !(player instanceof ServerPlayer p) || !(level instanceof ServerLevel sl)) return InteractionResult.PASS;
			if (!p.isCreative()) return InteractionResult.PASS;

			if (target.entityTags().contains("bm.stalker")) {
				vanish(sl, target);
				return InteractionResult.SUCCESS;
			}
			if (target instanceof Display.ItemDisplay d && d.entityTags().contains("bm.stkpart")) {
				for (Entity nearby : sl.getEntities(d, d.getBoundingBox().inflate(6), e -> e.entityTags().contains("bm.stalker"))) {
					vanish(sl, nearby);
				}
				d.discard();
				return InteractionResult.SUCCESS;
			}
			return InteractionResult.PASS;
		});

		// 2. Clean up orphaned parts when a Stalker disappears + non-Dread-Night sweep
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			if (net.blackmarket.companion.Perf.every(s.getTickCount(), 20, 15)) {
				Set<UUID> live = new HashSet<>();
				for (Entity st : Present.watched("bm.stalker")) {
					if (!st.isRemoved() && st instanceof Mob m && m.isAlive()) live.add(st.getUUID());
				}
				// Discard any tracked parts whose Stalker vanished (e.g. via datapack p181/stk/vanish)
				var pit = PARTS.entrySet().iterator();
				while (pit.hasNext()) {
					var entry = pit.next();
					if (!live.contains(entry.getKey())) {
						for (Display.ItemDisplay d : entry.getValue()) if (!d.isRemoved()) d.discard();
						pit.remove();
					}
				}
				EMERGE.keySet().retainAll(live);
				YAW.keySet().retainAll(live);

				if (!isDreadNight(s)) {
					for (Entity st : Present.watched("bm.stalker")) if (st.level() instanceof ServerLevel sl) vanish(sl, st);
					for (Entity pt : Present.watched("bm.stkpart")) pt.discard();
					PARTS.clear();
				}
			}
		});
	}

	/** Called from Glue.beforeSend(level) every tick right before packets go out. */
	public static void syncParts(ServerLevel sl) {
		List<Entity> stalkers = Present.watched("bm.stalker");
		if (stalkers.isEmpty()) return;
		MinecraftServer s = sl.getServer();
		Objective stkaObj = s.getScoreboard().getObjective("bm.stka");
		Objective stkidObj = s.getScoreboard().getObjective("bm.stkid");
		Objective stkrObj = s.getScoreboard().getObjective("bm.stkr");
		Objective pidObj = s.getScoreboard().getObjective("bm.pid");
		int nowTick = (int) sl.getGameTime();

		for (Entity st : stalkers) {
			if (st.isRemoved() || st.level() != sl || !(st instanceof Mob mob) || !mob.isAlive()) continue;

			// Strip vanilla Zombie target goals once so Stalkers never target Iron Golems, Villagers, or Turtles
			if (!mob.entityTags().contains("bm.stk_ai")) {
				mob.addTag("bm.stk_ai");
				((MobGoalsAccess) mob).bm$targets().removeAllGoals(g -> true);
			}

			// 8.2h: Faster Dread Night Stalkers (~5.0 b/s: faster than walking 4.32 b/s, still cleanly out-sprintable at 5.61 b/s)
			if (!mob.entityTags().contains("bm.stk_spd")) {
				mob.addTag("bm.stk_spd");
				var spd = mob.getAttribute(Attributes.MOVEMENT_SPEED);
				if (spd != null && spd.getBaseValue() < 0.385) spd.setBaseValue(0.385);
			}

			// Suppress datapack's 3-second fake player_attack hurt stutter; we maintain quarry targeting cleanly in Java
			if (stkrObj != null) {
				var ri = s.getScoreboard().getPlayerScoreInfo(mob, stkrObj);
				if (ri != null && ri.value() > 0) s.getScoreboard().getOrCreatePlayerScore(mob, stkrObj).set(0);
			}

			// Enforce player-only quarry targeting and stop nearby Iron Golems from aggroing the Stalker
			ServerPlayer quarry = findQuarry(sl, s, mob, pidObj);
			if (!EMERGE.containsKey(mob.getUUID())) {
				if (mob.getTarget() != quarry) mob.setTarget(quarry);
			} else {
				if (mob.getTarget() != null) mob.setTarget(null);
			}
			if (nowTick % 5 == 0) {
				for (IronGolem g : sl.getEntitiesOfClass(IronGolem.class, mob.getBoundingBox().inflate(24))) {
					if (g.getTarget() == mob) g.setTarget(null);
				}
			}

			// (8.0h: All Dread Night Stalkers manifest as pitch-black Shadow Stalkers with glowing red eyes —
			//  implying the recruited Stalker follower is one that shed its shadowy shell.)
			if (!mob.entityTags().contains("bm.stk_shadow") && Seat.has("dsk_st_body")) {
				mob.addTag("bm.stk_shadow");
			}

			// Start emergence animation the first time we see a newly summoned Stalker
			if (!mob.entityTags().contains("bm.stk_risen")) {
				mob.addTag("bm.stk_risen");
				if (mob.tickCount <= 12) {
					EMERGE.put(mob.getUUID(), new int[] { 0, nowTick });
					mob.setNoAi(true);
					BlockPos bp = mob.blockPosition();
					DreadAtmosphere.onStalkerRise(sl, mob.position());
					sl.playSound(null, bp, SoundEvents.WARDEN_EMERGE, SoundSource.HOSTILE, 0.9f, 0.55f);
					sl.playSound(null, bp, SoundEvents.WARDEN_DIG, SoundSource.HOSTILE, 1.0f, 0.5f);
					sl.sendParticles(ParticleTypes.SCULK_SOUL, mob.getX(), mob.getY() + 0.2, mob.getZ(), 18, 0.55, 0.2, 0.55, 0.04);
					sl.sendParticles(ParticleTypes.SQUID_INK, mob.getX(), mob.getY() + 0.2, mob.getZ(), 16, 0.5, 0.15, 0.5, 0.03);
					sl.sendParticles(DREAD_DUST, mob.getX(), mob.getY() + 0.15, mob.getZ(), 20, 0.65, 0.1, 0.65, 0.0);
				}
			}

			double sinkY = 0.0;
			int emergeStart = -1;
			int[] em = EMERGE.get(mob.getUUID());
			if (em != null) {
				int age = em[0];
				emergeStart = em[1];
				if (age < EMERGE_TICKS) {
					mob.setNoAi(true);
					mob.setDeltaMovement(0.0, mob.getDeltaMovement().y, 0.0);
					float p = age / (float) EMERGE_TICKS;
					float ease = 1f - (1f - p) * (1f - p) * (1f - p); // easeOutCubic
					sinkY = -2.35 * (1.0 - ease);
					if (age % 2 == 0) {
						sl.sendParticles(ParticleTypes.SCULK_SOUL, mob.getX(), mob.getY() + 0.15, mob.getZ(), 3, 0.45, 0.15, 0.45, 0.03);
						sl.sendParticles(ParticleTypes.LARGE_SMOKE, mob.getX(), mob.getY() + 0.1, mob.getZ(), 4, 0.4, 0.1, 0.4, 0.015);
						sl.sendParticles(DREAD_DUST, mob.getX(), mob.getY() + 0.12, mob.getZ(), 5, 0.55, 0.1, 0.55, 0.0);
					}
					if (age == 10) sl.playSound(null, mob.blockPosition(), SoundEvents.SKELETON_HURT, SoundSource.HOSTILE, 0.9f, 0.5f);
					if (age == 22) sl.playSound(null, mob.blockPosition(), SoundEvents.WARDEN_NEARBY_CLOSER, SoundSource.HOSTILE, 0.8f, 0.6f);
					em[0] = age + 1;
				} else {
					EMERGE.remove(mob.getUUID());
					mob.setNoAi(false);
					sl.playSound(null, mob.blockPosition(), SoundEvents.WARDEN_ANGRY, SoundSource.HOSTILE, 0.7f, 1.35f);
				}
			}

			// Smooth single yaw shared by all parts; bias toward actual travel heading when moving to eliminate pathfinding twitch
			double vx = mob.getX() - mob.xo, vz = mob.getZ() - mob.zo;
			float targetYaw = (vx * vx + vz * vz > 0.0025)
				? (float) Math.toDegrees(Math.atan2(-vx, vz))
				: mob.getYRot();
			float curYaw = YAW.getOrDefault(mob.getUUID(), targetYaw);
			float smoothYaw = curYaw + Mth.wrapDegrees(targetYaw - curYaw) * 0.28f;
			YAW.put(mob.getUUID(), smoothYaw);

			int sid = stalkerId(s, mob);
			int stateCode = 0;
			if (stkaObj != null) {
				var si = s.getScoreboard().getPlayerScoreInfo(mob, stkaObj);
				if (si != null) stateCode = si.value();
			}

			boolean shadow = mob.entityTags().contains("bm.stk_shadow");
			if (shadow && sl.getGameTime() % 3 == 0) {
				sl.sendParticles(ParticleTypes.SQUID_INK, mob.getX(), mob.getY() + 0.7, mob.getZ(), 2, 0.35, 0.4, 0.35, 0.01);
				sl.sendParticles(DREAD_DUST, mob.getX(), mob.getY() + 0.4, mob.getZ(), 1, 0.3, 0.25, 0.3, 0.0);
			}

			// Adopt all 10 datapack parts into Java ownership and detach their bm.stkid score so p181/stk/tick stops fighting us!
			List<Display.ItemDisplay> owned = PARTS.computeIfAbsent(mob.getUUID(), k -> new ArrayList<>());
			owned.removeIf(Entity::isRemoved);
			if (owned.size() < 10) {
				for (Entity e : sl.getEntities(mob, mob.getBoundingBox().inflate(8), x -> x instanceof Display.ItemDisplay && x.entityTags().contains("bm.stkpart"))) {
					Display.ItemDisplay d = (Display.ItemDisplay) e;
					if (owned.contains(d)) continue;
					if (d.entityTags().contains("bm.stk_owned")) continue;
					if (sid >= 0 && stalkerId(s, d) != sid) continue;
					if (roleOf(d) <= 0) continue;
					d.addTag("bm.stk_owned");
					// Detach from datapack p181/stk/tick (which matches bm.stkid == #sid >= 1) so datapack never teleports or overwrites it!
					if (stkidObj != null) s.getScoreboard().getOrCreatePlayerScore(d, stkidObj).set(-1);
					((DisplayAccess) d).bm$setGlide(2);
					((DisplayAccess) d).bm$setInterpolation(1);
					((DisplayAccess) d).bm$setView(2.0f);
					owned.add(d);
				}
			}

			// Spawn glowing red shadow eyes once for Shadow Stalker variant (NO bm.stkp_head tag, bm.stkid = -1!)
			if (shadow && !mob.entityTags().contains("bm.stk_eyes_up") && Seat.has("dsh_eyes_st_head")) {
				mob.addTag("bm.stk_eyes_up");
				Display.ItemDisplay eyes = EntityTypes.ITEM_DISPLAY.create(sl, EntitySpawnReason.EVENT);
				if (eyes != null) {
					ItemStack est = new ItemStack(Items.PAPER);
					est.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", "dsh_eyes_st_head"));
					eyes.setPos(mob.getX(), mob.getY() + sinkY, mob.getZ());
					eyes.setYRot(smoothYaw);
					eyes.setItemStack(est);
					eyes.setItemTransform(ItemDisplayContext.FIXED);
					((DisplayAccess) eyes).bm$setBrightness(new Brightness(15, 15));
					((DisplayAccess) eyes).bm$setGlide(2);
					((DisplayAccess) eyes).bm$setInterpolation(1);
					((DisplayAccess) eyes).bm$setView(2.0f);
					eyes.addTag("bm.stkpart");
					eyes.addTag("bm.stk_eyes");
					eyes.addTag("bm.stk_owned");
					if (stkidObj != null) s.getScoreboard().getOrCreatePlayerScore(eyes, stkidObj).set(-1);
					sl.addFreshEntity(eyes);
					owned.add(eyes);
				}
			}

			double px = mob.getX(), py = mob.getY() + sinkY, pz = mob.getZ();
			for (Display.ItemDisplay d : owned) {
				if (d.isRemoved()) continue;
				int role = roleOf(d);
				if (role <= 0) continue;

				// Lock every part to the exact same origin and smooth yaw as the host
				d.setPos(px, py, pz);
				d.setYRot(smoothYaw);
				d.setXRot(0f);

				ItemStack cur = ((ItemDisplayAccess) d).bm$item();
				if (cur == null || cur.isEmpty()) continue;

				// Enforce exact model (Shadow Stalker always stays pure dsk_st_* + dsh_eyes_st_head; normal Stalker stays st_*)
				Identifier wantModel = cur.get(DataComponents.ITEM_MODEL);
				boolean modelChanged = false;
				if (shadow) {
					if (d.entityTags().contains("bm.stk_eyes")) {
						Identifier eyeId = Identifier.fromNamespaceAndPath("bm", "dsh_eyes_st_head");
						if (!eyeId.equals(wantModel)) { wantModel = eyeId; modelChanged = true; }
					} else {
						String base = partModelForRole(role);
						if (base != null && Seat.has("dsk_" + base)) {
							Identifier twinId = Identifier.fromNamespaceAndPath("bm", "dsk_" + base);
							if (!twinId.equals(wantModel)) {
								wantModel = twinId;
								modelChanged = true;
								((DisplayAccess) d).bm$setBrightness(new Brightness(0, 0));
							}
						}
					}
				} else if (role == 2 && !d.entityTags().contains("bm.stk_eyes")) {
					// Normal Stalker jaw opens wide while chasing/screaming/lunging
					String headName = (stateCode >= 1) ? "st_head_xwide" : "st_head";
					if (Seat.has(headName)) {
						Identifier hid = Identifier.fromNamespaceAndPath("bm", headName);
						if (!hid.equals(wantModel)) { wantModel = hid; modelChanged = true; }
					}
				}

				CustomData cd = cur.get(DataComponents.CUSTOM_DATA);
				CompoundTag tag = cd != null ? cd.copyTag() : new CompoundTag();
				if (modelChanged || tag.getIntOr("stk", 0) != role || tag.getIntOr("stkh", 0) != mob.getId()
						|| tag.getIntOr("stkb", -1) != emergeStart || tag.getIntOr("stks", 0) != stateCode) {
					tag.putInt("stk", role);
					tag.putInt("stkh", mob.getId());
					tag.putInt("stkb", emergeStart);
					tag.putInt("stks", stateCode);
					ItemStack copy = cur.copy();
					if (modelChanged && wantModel != null) copy.set(DataComponents.ITEM_MODEL, wantModel);
					copy.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
					((ItemDisplayAccess) d).bm$set(copy);
				}
			}
		}
	}

	private static ServerPlayer findQuarry(ServerLevel sl, MinecraftServer s, Mob mob, Objective pidObj) {
		int mobPid = -1;
		if (pidObj != null) {
			var pi = s.getScoreboard().getPlayerScoreInfo(mob, pidObj);
			if (pi != null) mobPid = pi.value();
		}
		ServerPlayer fallback = null;
		double bestDist = 64.0 * 64.0;
		for (ServerPlayer p : sl.players()) {
			if (!p.isAlive() || p.isCreative() || p.isSpectator() || !p.entityTags().contains("bm.dnh")) continue;
			if (mobPid > 0 && pidObj != null) {
				var ppi = s.getScoreboard().getPlayerScoreInfo(p, pidObj);
				if (ppi != null && ppi.value() == mobPid) return p;
			}
			double d2 = p.distanceToSqr(mob);
			if (d2 < bestDist) { bestDist = d2; fallback = p; }
		}
		return fallback;
	}

	private static boolean isDreadNight(MinecraftServer s) {
		Objective bm = s.getScoreboard().getObjective("bm.bm");
		if (bm == null) return false;
		var info = s.getScoreboard().getPlayerScoreInfo(ScoreHolder.forNameOnly("#dnight"), bm);
		return info != null && info.value() >= 1;
	}

	private static int stalkerId(MinecraftServer s, Entity e) {
		Objective obj = s.getScoreboard().getObjective("bm.stkid");
		if (obj == null) return -1;
		var info = s.getScoreboard().getPlayerScoreInfo(e, obj);
		return info == null ? -1 : info.value();
	}

	public static void vanish(ServerLevel sl, Entity stalker) {
		if (stalker.isRemoved()) return;
		EMERGE.remove(stalker.getUUID());
		YAW.remove(stalker.getUUID());
		List<Display.ItemDisplay> owned = PARTS.remove(stalker.getUUID());
		if (owned != null) {
			for (Display.ItemDisplay d : owned) if (!d.isRemoved()) d.discard();
		}
		MinecraftServer s = sl.getServer();
		int sid = stalkerId(s, stalker);
		sl.sendParticles(ParticleTypes.SCULK_SOUL, stalker.getX(), stalker.getY() + 1.3, stalker.getZ(), 22, 0.4, 1.0, 0.4, 0.03);
		sl.sendParticles(ParticleTypes.LARGE_SMOKE, stalker.getX(), stalker.getY() + 1.3, stalker.getZ(), 14, 0.3, 1.0, 0.3, 0.02);
		sl.playSound(null, BlockPos.containing(stalker.position()), SoundEvents.WARDEN_DIG, SoundSource.HOSTILE, 0.6f, 1.4f);

		List<Display.ItemDisplay> toDrop = new ArrayList<>();
		for (Entity e : sl.getEntities(stalker, stalker.getBoundingBox().inflate(12), x -> x instanceof Display.ItemDisplay && x.entityTags().contains("bm.stkpart"))) {
			if (sid < 0 || stalkerId(s, e) == sid || e.distanceToSqr(stalker) <= 4.0 * 4.0) {
				toDrop.add((Display.ItemDisplay) e);
			}
		}
		for (Display.ItemDisplay d : toDrop) d.discard();
		stalker.discard();
	}
}
