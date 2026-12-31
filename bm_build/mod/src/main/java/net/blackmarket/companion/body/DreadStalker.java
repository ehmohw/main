package net.blackmarket.companion.body;

import net.blackmarket.companion.life.DreadAtmosphere;
import net.blackmarket.companion.life.Seat;
import net.blackmarket.companion.mixin.DisplayAccess;
import net.blackmarket.companion.mixin.ItemDisplayAccess;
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
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreHolder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 3.5k / 8.0e: Dread Night Stalker safeguards, emergence animation, and unified rig sync:
 *  1. Creative-mode players can directly punch and kill Dread Stalkers (Survival remains unkillable via Resistance 10).
 *  2. Whenever it is not a Dread Night, any loaded Dread Stalker (bm.stalker) and its display parts vanish.
 *  3. Emergence (8.0e): Newly spawned Stalkers rise slowly out of a churning dark sculk/ash fissure in the ground
 *     over 34 ticks (1.7s) with bone-crack and rumble cues instead of popping in from thin air.
 *  4. Unified Rig Sync (8.0e): Places all 10 bm.stkpart displays at the host's exact origin and single eased yaw
 *     each tick and stamps {stk, stkh, stkb, stks} so client StalkerAnim solves the full 10-part FK skeleton at
 *     60 FPS with zero torso/limb disconnection.
 */
public final class DreadStalker {
	private DreadStalker() {}

	private static final int EMERGE_TICKS = 34;
	private static final DustParticleOptions DREAD_DUST = new DustParticleOptions(0x5A0610, 1.5f);
	private static final Map<UUID, int[]> EMERGE = new HashMap<>(); // uuid -> {age, startGameTick}
	private static final Map<UUID, Float> YAW = new HashMap<>();

	private static int roleOf(Entity d) {
		var tags = d.entityTags();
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

	public static void init() {
		Hush.init();
		Present.watch("bm.stalker", "bm.stkpart");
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

		// 2. Hardcoded daytime / non-Dread-Night sweep (every second, over the ones Present follows)
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			if (s.getTickCount() % 200 == 0) {
				var live = new java.util.HashSet<UUID>();
				for (Entity st : Present.watched("bm.stalker")) if (!st.isRemoved()) live.add(st.getUUID());
				EMERGE.keySet().retainAll(live);
				YAW.keySet().retainAll(live);
			}
			if (s.getTickCount() % 20 != 0) return;
			if (isDreadNight(s)) return;
			for (Entity st : Present.watched("bm.stalker")) if (st.level() instanceof ServerLevel sl) vanish(sl, st);
			for (Entity pt : Present.watched("bm.stkpart")) pt.discard();
		});
	}

	/** Called from Glue.beforeSend(level) every tick right before packets go out. */
	public static void syncParts(ServerLevel sl) {
		List<Entity> stalkers = Present.watched("bm.stalker");
		if (stalkers.isEmpty()) return;
		MinecraftServer s = sl.getServer();
		Objective stkaObj = s.getScoreboard().getObjective("bm.stka");
		int nowTick = (int) sl.getGameTime();

		for (Entity st : stalkers) {
			if (st.isRemoved() || st.level() != sl || !(st instanceof Mob mob) || !mob.isAlive()) continue;

			// Start emergence animation the first time we see a newly summoned Stalker
			if (!mob.entityTags().contains("bm.stk_risen")) {
				mob.addTag("bm.stk_risen");
				// (8.0e: 35% chance for a Stalker on a Dread Night to manifest as a pitch-black Shadow Stalker variant!)
				if (Seat.has("dsk_st_body") && sl.getRandom().nextInt(100) < 35) {
					mob.addTag("bm.stk_shadow");
				}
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

			// Smooth single yaw shared by all 10 parts so turning never twists the skeleton apart
			float targetYaw = mob.getYRot();
			float curYaw = YAW.getOrDefault(mob.getUUID(), targetYaw);
			float smoothYaw = curYaw + Mth.wrapDegrees(targetYaw - curYaw) * 0.35f;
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
			// Spawn glowing red shadow eyes once for Shadow Stalker variant (locked to R_HEAD by StalkerAnim)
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
					eyes.addTag("bm.stkpart");
					eyes.addTag("bm.stkp_head");
					eyes.addTag("bm.stk_eyes");
					if (sid >= 0) {
						Objective stkidObj = s.getScoreboard().getObjective("bm.stkid");
						if (stkidObj != null) s.getScoreboard().getOrCreatePlayerScore(eyes, stkidObj).set(sid);
					}
					sl.addFreshEntity(eyes);
				}
			}

			double px = mob.getX(), py = mob.getY() + sinkY, pz = mob.getZ();
			for (Entity e : sl.getEntities(mob, mob.getBoundingBox().inflate(8), x -> x instanceof Display.ItemDisplay && x.entityTags().contains("bm.stkpart"))) {
				if (sid >= 0 && stalkerId(s, e) != sid) continue;
				Display.ItemDisplay d = (Display.ItemDisplay) e;
				int role = roleOf(d);
				if (role <= 0) continue;

				// Lock every part to the exact same origin and yaw as the host
				d.setPos(px, py, pz);
				d.setYRot(smoothYaw);
				d.setXRot(0f);

				// Stamp synced CustomData (and Shadow Stalker dsk_* twin models) only when fields change
				ItemStack cur = ((ItemDisplayAccess) d).bm$item();
				if (cur == null || cur.isEmpty()) continue;
				Identifier wantModel = cur.get(DataComponents.ITEM_MODEL);
				boolean modelChanged = false;
				if (shadow && !d.entityTags().contains("bm.stk_eyes") && wantModel != null && wantModel.getNamespace().equals("bm")) {
					String mp = wantModel.getPath();
					if (!mp.startsWith("dsk_")) {
						String base = mp.replaceFirst("^st_head_x[a-z]+$", "st_head");
						String twin = "dsk_" + base;
						if (Seat.has(twin)) {
							wantModel = Identifier.fromNamespaceAndPath("bm", twin);
							modelChanged = true;
							((DisplayAccess) d).bm$setBrightness(new Brightness(0, 0));
						}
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
