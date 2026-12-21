package net.blackmarket.companion.body;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreHolder;

import java.util.ArrayList;
import java.util.List;

/**
 * 3.5k: Dread Night Stalker safeguards:
 *  1. Creative-mode players can directly punch and kill Dread Stalkers (Survival players still cannot bypass their invulnerability).
 *  2. Whenever it is not a Dread Night (e.g. daytime after a Dread Night, even if chunks were unloaded at dawn),
 *     any loaded Dread Stalker (bm.stalker) and its display parts (bm.stkpart) automatically die and vanish.
 */
public final class DreadStalker {
	private DreadStalker() {}

	public static void init() {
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

		// 2. Hardcoded daytime / non-Dread-Night sweep (every second across all loaded chunks)
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			if (s.getTickCount() % 20 != 0) return;
			if (isDreadNight(s)) return;
			for (ServerLevel sl : s.getAllLevels()) {
				List<Entity> stalkers = new ArrayList<>();
				List<Entity> parts = new ArrayList<>();
				for (Entity e : sl.getAllEntities()) {
					if (e.isRemoved()) continue;
					var tags = e.entityTags();
					if (tags.contains("bm.stalker")) stalkers.add(e);
					else if (tags.contains("bm.stkpart")) parts.add(e);
				}
				for (Entity st : stalkers) vanish(sl, st);
				for (Entity pt : parts) if (!pt.isRemoved()) pt.discard();
			}
		});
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

	private static void vanish(ServerLevel sl, Entity stalker) {
		if (stalker.isRemoved()) return;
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
