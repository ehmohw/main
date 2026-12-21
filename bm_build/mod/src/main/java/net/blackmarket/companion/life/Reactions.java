package net.blackmarket.companion.life;

import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * 3.4a: THEY NOTICE THE WORLD. Thunder near (they flinch and look up), you hurt or nearly dead, a big kill (a cheer, a bond
 * point), the rain coming on and the cold (each as they feel about it), a jukebox playing near (they dance till it stops), you
 * going to bed (they settle by you and say good morning), and you going through a portal (the ones near you come along).
 */
final class Reactions {
	private Reactions() {}

	static void init() {
		ServerLivingEntityEvents.AFTER_DAMAGE.register((e, src, dealt, taken, blocked) -> { if (e instanceof ServerPlayer p && taken > 0) hurt(p, taken); });
		ServerLivingEntityEvents.AFTER_DEATH.register(Reactions::death);
		EntitySleepEvents.START_SLEEPING.register((e, pos) -> { if (e instanceof ServerPlayer p) bed(p, pos); });
		EntitySleepEvents.STOP_SLEEPING.register((e, pos) -> { if (e instanceof ServerPlayer p) wake(p); });
		ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register(Reactions::portal);
	}

	static void tick(ServerPlayer p, Life.P pp, List<Life.S> crew, boolean fight) {
		ServerLevel level = (ServerLevel) p.level();
		// thunder: a bolt within 48
		if (Life.now - pp.lastThunder > 200 && !level.getEntitiesOfClass(LightningBolt.class, p.getBoundingBox().inflate(48), b -> b.tickCount <= Life.RATE + 1).isEmpty()) {
			pp.lastThunder = Life.now;
			for (Life.S st : crew) { if (Life.busy(st) && !st.f.isOrderedToSit()) continue; Life.gesture(st.f, "flinch", 14, -1); Life.face(st.f, st.r, "surprised", 40); }
			Life.S t = Life.pick(crew);
			if (t != null) { Life.say(t, "thunder", null, true); Life.gesture(t.f, "lookup", 40, -1); }
		}
		// the rain coming on, where you stand
		boolean rain = level.isRainingAt(p.blockPosition().above());
		if (rain && !pp.wasRaining && !fight) {
			List<Life.S> mind = new ArrayList<>();
			for (Life.S st : crew) if (!st.r.wet().equals("fine")) mind.add(st);
			Life.S t = Life.pick(mind);
			if (t != null && Life.say(t, "rain", null, false)) {
				boolean likes = t.r.wet().equals("likes");
				Life.gesture(t.f, likes ? "hop" : "shake", 20, -1);
				Life.face(t.f, t.r, likes ? "happy" : "sad", 60);
			}
		}
		pp.wasRaining = rain;
		// the cold: freezing, in powder snow, or out in a snowy place
		boolean cold = p.getTicksFrozen() > 0 || p.isInPowderSnow
			|| (level.getBiome(p.blockPosition()).value().coldEnoughToSnow(p.blockPosition(), level.getSeaLevel()) && level.canSeeSky(p.blockPosition().above()));
		pp.cold = cold;
		if (cold && !fight && Life.now - pp.lastColdSay > 6000) {
			List<Life.S> mind = new ArrayList<>();
			for (Life.S st : crew) if (!st.r.chill().equals("fine")) mind.add(st);
			Life.S t = Life.pick(mind);
			if (t != null && Life.say(t, "cold", null, false)) {
				pp.lastColdSay = Life.now;
				boolean likes = t.r.chill().equals("likes");
				Life.gesture(t.f, likes ? "hop" : "shiver", likes ? 20 : 60, -1);
				if (!likes) Life.particles(t.f, "minecraft:snowflake", 6);
			}
		}
		// a jukebox playing near: they dance till it stops (preppy followers get signature dance animations!)
		if (Life.now % 20 == 0) {
			boolean music = jukebox(level, p.blockPosition(), 16);
			if (music && !fight) {
				Life.S first = null;
				for (Life.S st : crew) {
					if (st.f.distanceTo(p) >= 20) continue;
					String style = danceStyle(st.r.key);
					if (Life.free(st)) {
						Life.begin(st, "dance", 0); Life.gesture(st.f, style, 1200, -1); Life.face(st.f, st.r, "happy", 100);
						if (first == null) first = st;
					} else if (st.act.equals("dance") && Life.now - st.lastGesture > 900) {
						Life.gesture(st.f, style, 1200, -1); Life.face(st.f, st.r, "happy", 100);
					} else if (Life.hovering(st.f) && Life.chance(0.35)) {
						// (hovering Emma keeps her pose untouched for zero model separation, still vibes with notes + happy face)
						Life.face(st.f, st.r, "happy", 60);
						Life.particles(st.f, "minecraft:note", 2);
						if (Life.chance(0.4)) Life.particles(st.f, "minecraft:cherry_leaves", 4);
					}
				}
				if (first != null && Life.now - pp.lastDance > 1200) {
					pp.lastDance = Life.now;
					Life.say(first, "dance", null, true);
					Life.particles(first.f, "minecraft:note", 5);
				} else if (first == null) {
					for (Life.S st : crew) if (st.act.equals("dance") && Life.chance(0.35)) {
						Life.particles(st.f, "minecraft:note", 2);
						if ("emma".equals(st.r.key) && Life.chance(0.4)) Life.particles(st.f, "minecraft:cherry_leaves", 4);
						else if ("gdoodle".equals(st.r.key) && Life.chance(0.4)) Life.particles(st.f, "minecraft:heart", 2);
						else if ("pearlq".equals(st.r.key) && Life.chance(0.4)) Life.particles(st.f, "minecraft:end_rod", 3);
					}
				}
			} else if (pp.jukebox) for (Life.S st : crew) if (st.act.equals("dance")) Life.end(st);
			pp.jukebox = music;
		}
	}

	/** Signature jukebox / emote dance style per follower */
	static String danceStyle(String key) {
		return switch (key) {
			case "emma" -> "dance_twirl";
			case "pearlq" -> "dance_waltz";
			case "gdoodle", "bender", "henry", "nia" -> "dance_zoom";
			case "ava", "celi", "bloo", "fishy", "gem", "capshun" -> "dance_pop";
			default -> "dance";
		};
	}

	static boolean jukebox(ServerLevel level, BlockPos at, int r) {
		int cx = at.getX() >> 4, cz = at.getZ() >> 4;
		for (int x = cx - 1; x <= cx + 1; x++) for (int z = cz - 1; z <= cz + 1; z++) {
			if (!level.hasChunk(x, z)) continue;
			for (BlockEntity be : level.getChunk(x, z).getBlockEntities().values())
				if (be instanceof JukeboxBlockEntity j && be.getBlockPos().distSqr(at) < r * r && j.getSongPlayer().isPlaying()) return true;
		}
		return false;
	}

	/** you hurt (a real hit), or nearly dead */
	static void hurt(ServerPlayer p, float taken) {
		if (!Roster.ready()) return;
		Life.P pp = Life.player(p);
		List<Life.S> crew = Life.crew(p);
		crew.removeIf(st -> st.f.distanceTo(p) > 20);
		if (crew.isEmpty()) return;
		if (p.getHealth() < 6 && !pp.wasLow) {
			pp.wasLow = true;
			if (Life.now - pp.lastLowSay > 600) {
				pp.lastLowSay = Life.now;
				Life.S t = Life.pick(crew);
				Life.say(t, "low", null, true);
				Life.face(t.f, t.r, "surprised", 60);
				for (Life.S st : crew) { st.lookId = p.getId(); st.lookUntil = Life.now + 40; }
			}
			return;
		}
		if (p.getHealth() > 10) pp.wasLow = false;
		if (taken >= 4 && Life.now - pp.lastHurtSay > 400) {
			pp.lastHurtSay = Life.now;
			Life.S t = Life.pick(crew);
			if (Life.say(t, "hurt", null, false)) { Life.face(t.f, t.r, "surprised", 30); t.lookId = p.getId(); t.lookUntil = Life.now + 30; }
		}
	}

	/** a big kill (by you or one of them): a cheer, a point */
	static void death(LivingEntity dead, net.minecraft.world.damagesource.DamageSource src) {
		if (!Roster.ready() || dead instanceof Player || dead.level().isClientSide()) return;
		if (dead.getMaxHealth() < 40 && !dead.entityTags().contains("bm.boss")) return;
		Entity k = src.getEntity();
		ServerPlayer p = k instanceof ServerPlayer sp ? sp : k instanceof TamableAnimal ta && ta.getOwner() instanceof ServerPlayer sp ? sp : null;
		if (p == null) return;
		List<Life.S> crew = Life.crew(p);
		crew.removeIf(st -> st.f.distanceTo(p) > 32);
		if (crew.isEmpty()) return;
		for (Life.S st : crew) {
			Life.gesture(st.f, "cheer", 30, p.getId());
			Life.face(st.f, st.r, "happy", 60);
			Bonds.Memo m = Bonds.of(p.getUUID(), st.r.key);
			if (Life.now - m.lastFightGain > 600) { m.lastFightGain = Life.now; Memory.gain(st, 3); }
		}
		Life.S t = k instanceof TamableAnimal ta ? Life.STATES.get(ta) : null;
		if (t == null || !crew.contains(t)) t = Life.pick(crew);
		Life.say(t, "kill", null, true);
	}

	/** you lie down: they settle near you */
	static void bed(ServerPlayer p, BlockPos pos) {
		if (!Roster.ready()) return;
		Life.P pp = Life.player(p);
		pp.sleeping = true;
		List<Life.S> crew = Life.crew(p);
		Life.S talker = null;
		for (Life.S st : crew) {
			if (st.f.distanceTo(p) > 24 || Life.busy(st)) continue;
			Life.end(st);
			Life.begin(st, "bed", 0);
			Life.go(st, Vec3.atBottomCenterOf(pos), 2.2, 0.7);
			Life.gesture(st.f, st.r.naps() ? "nap" : "sit", 24000, -1);
			Life.face(st.f, st.r, "sleepy", 200);
			if (talker == null) talker = st;
		}
		if (talker != null) Life.say(talker, "bed", null, true);
	}

	/** you get up: good morning (if it is morning) */
	static void wake(ServerPlayer p) {
		if (!Roster.ready()) return;
		Life.P pp = Life.player(p);
		if (!pp.sleeping) return;
		pp.sleeping = false;
		Life.S talker = null;
		for (Life.S st : Life.crew(p)) {
			if (!st.act.equals("bed")) continue;
			Life.end(st);
			Life.gesture(st.f, "hop", 14, p.getId());
			if (talker == null) talker = st;
		}
		long t = p.level().getDefaultClockTime() % 24000L;
		if (talker != null && t < 2000) { Life.say(talker, "morning", null, true); Life.face(talker.f, talker.r, "happy", 60); }
	}

	/** through a portal: the ones near where you were (following, not sat or posted) come along */
	static void portal(ServerPlayer p, ServerLevel from, ServerLevel to) {
		if (!Roster.ready()) return;
		String a = from.dimension().identifier().getNamespace(), b = to.dimension().identifier().getNamespace();
		if (!a.equals("minecraft") || !b.equals("minecraft")) return;   // (the pack's own places keep their own rules)
		Life.P pp = Life.player(p);
		Vec3 was = pp.lastPos;
		List<TamableAnimal> come = new ArrayList<>();
		for (TamableAnimal f : from.getEntitiesOfClass(TamableAnimal.class, new net.minecraft.world.phys.AABB(was, was).inflate(16), net.blackmarket.companion.Followers::isPackFollower)) {
			if (f.getOwner() != p || !f.isAlive() || f.isPassenger() || f.isNoAi()) continue;
			Life.S st = Life.state(f);
			if (st == null || Life.busy(st)) continue;
			come.add(f);
		}
		int i = 0;
		Life.S talker = null;
		for (TamableAnimal f : come) {
			Life.S old = Life.STATES.remove(f);
			if (old != null) Life.drop(old);
			double ang = Math.toRadians(p.getYRot() + 140 + 40 * i++);
			Vec3 at = p.position().add(-Math.sin(ang) * 1.6, 0, Math.cos(ang) * 1.6);
			if (!to.noCollision(f, f.getDimensions(f.getPose()).makeBoundingBox(at))) at = p.position();
			Entity moved = f.teleport(new TeleportTransition(to, at, Vec3.ZERO, p.getYRot(), 0, TeleportTransition.DO_NOTHING));
			if (moved instanceof TamableAnimal nf) {
				Life.S st = Life.state(nf);
				if (st != null) { st.owner = p; if (talker == null) talker = st; }
			}
		}
		if (talker != null) Life.say(talker, "portal", null, true);
	}
}
