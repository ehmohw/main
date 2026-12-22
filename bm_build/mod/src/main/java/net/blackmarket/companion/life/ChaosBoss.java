package net.blackmarket.companion.life;

import net.blackmarket.companion.body.DreadStalker;
import net.blackmarket.companion.body.Present;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.ScoreHolder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 3.5t: THE GEM OF CHAOS, FOUGHT. The owner: "its boss fight was a bit underwhelming. Maybe stalkers shouldn't spawn (any active
 * ones despawn) while the player battles it." It was a floating target whose shards never missed. Now every blow is shown before
 * it lands, and can be got away from:
 *   VOLLEY       shards thrown straight at where you are: step aside, or put a wall between you
 *   CROSSED RIFTS  lines drawn on the ground through you; they tear open a second later
 *   SHARDFALL    marks under everyone's feet, and round them; a spire drops on each
 *   SINGULARITY  (from two thirds) it pulls you in for two seconds, then goes off: run the other way
 *   MIRROR       (from two thirds) three of it. One is it. Strike a wrong one and it breaks in your face
 *   THE SWEEP    (the last third) two blades of light turning about it at knee height: jump them
 * THE ANCHORS: at three quarters, half and a quarter of its health it shuts itself in, and four crystals hold it shut. Break all
 * four: it drops to the ground, cracked open, for five seconds - unarmoured. No blow, however big, skips an anchor.
 * It comes only on a Dread Night; dawn, or everyone gone for 15 seconds, and it folds away and the prism comes back.
 */
final class ChaosBoss {
	private ChaosBoss() {}

	private static final int REST = 0, VOLLEY = 1, RIFTS = 2, FALL = 3, PULL = 4, MIRROR = 5, SWEEP = 6;
	private static final double ARENA = 56;

	private record Mark(Vec3 at, int due) {}
	private static final class Bolt { UUID display; Vec3 pos, vel; int life = 60; }

	private static final class F {
		final UUID host, summoner; final ServerBossEvent bar; final Map<String, UUID> parts = new HashMap<>();
		final Map<UUID, Map<String, UUID>> images = new HashMap<>();
		final List<UUID> anchors = new ArrayList<>();
		final List<Mark> marks = new ArrayList<>();
		final List<double[]> lines = new ArrayList<>();      // {x, z, dx, dz, y}
		final List<Bolt> bolts = new ArrayList<>();
		final Map<UUID, Integer> struck = new HashMap<>();
		int t, phase = 1, move = REST, last = REST, mt, rest = 40, broken, open, dying = -1, alone, lastBits = -1;
		float yaw; double turn; Vec3 mark = Vec3.ZERO; String eye = "battle"; Vec3 from;
		F(UUID host, UUID summoner, ServerBossEvent bar, Vec3 from) { this.host = host; this.summoner = summoner; this.bar = bar; this.from = from; }
		boolean shut() { return !anchors.isEmpty(); }
	}

	private static F f;                          // (one at a time)

	static boolean on() { return f != null; }
	static boolean owns(UUID id) { return f != null && (f.host.equals(id) || f.images.containsKey(id)); }
	static void parts(Set<UUID> out) {
		if (f == null) return;
		out.addAll(f.parts.values());
		for (var m : f.images.values()) out.addAll(m.values());
		for (Bolt b : f.bolts) out.add(b.display);
	}

	static void init() {
		// its last blow isn't its last moment; and an image, struck, breaks
		ServerLivingEntityEvents.ALLOW_DEATH.register((e, src, amt) -> {
			if (f == null || !e.getUUID().equals(f.host)) return true;
			if (f.dying < 0) { f.dying = 0; clear((ServerLevel) e.level()); }
			e.setHealth(1f);
			return false;
		});
		ServerLivingEntityEvents.AFTER_DEATH.register((e, src) -> {
			if (f == null || !(e.level() instanceof ServerLevel sl) || !f.images.containsKey(e.getUUID())) return;
			Vec3 c = e.position().add(0, 1.2, 0);
			ChaosGem.discardParts(sl.getServer(), f.images.remove(e.getUUID()));
			burst(sl, c, ChaosGem.DUST_CYAN, 40, 1.2);
			sound(sl, c, named("block.glass.break"), 1.2f, 0.6f);
			for (ServerPlayer p : near(sl, c, 4)) { hit(p, 8); p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1)); }
			e.discard();
		});
	}

	// ------------------------------------------------------------------------------------------------ its coming
	static void start(ServerPlayer p) {
		if (f != null || !(p.level() instanceof ServerLevel sl)) return;
		Vec3 look = p.getLookAngle().multiply(1, 0, 1).normalize();
		Vec3 at = floor(sl, p.position().add(look.scale(9)));
		Husk h = body(sl, at.add(0, -2.5, 0), 1024);
		if (h == null) return;
		int crowd = Math.max(1, near(sl, at, ARENA).size());
		h.getAttribute(Attributes.MAX_HEALTH).setBaseValue(900 + 300 * (crowd - 1));
		h.setHealth(h.getMaxHealth());
		h.setPermanentlyInvulnerable(true);
		ServerBossEvent bar = new ServerBossEvent(UUID.randomUUID(), Component.literal("The Gem of Chaos").withStyle(s -> s.withColor(0xFF3080).withBold(true)),
			BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_20);
		f = new F(h.getUUID(), p.getUUID(), bar, at);
		f.yaw = ChaosGem.yawToward(at, p.position());
		ChaosGem.spawnRigParts(sl, h, f.parts, 1.35f, 0, false, false, "sleep", ChaosGem.ST_BOSS);
		quietNight(sl.getServer(), true);
		sound(sl, at, SoundEvents.WARDEN_EMERGE, 1.6f, 0.5f);
		for (ServerPlayer q : near(sl, at, ARENA)) q.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 90, 0, true, false, false));
	}

	private static Husk body(ServerLevel sl, Vec3 at, double hp) {
		Husk h = ChaosGem.createEntity(sl, "minecraft:husk");
		if (h == null) return null;
		h.setPos(at.x, at.y, at.z);
		h.setNoAi(true); h.setNoGravity(true); h.setSilent(true); h.setPersistenceRequired();
		h.addTag(ChaosGem.BOSS_TAG); h.addTag("bm.seen");
		h.getAttribute(Attributes.MAX_HEALTH).setBaseValue(hp); h.setHealth((float) hp);
		h.getAttribute(Attributes.ARMOR).setBaseValue(12);
		h.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 7, false, false, false));
		h.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 1000000, 0, false, false, false));
		h.setInvisible(true);
		h.setCustomName(Component.literal("The Gem of Chaos").withStyle(s -> s.withColor(0xFF2870).withBold(true)));
		sl.addFreshEntity(h);
		return h;
	}

	/** no Stalkers while it's here: the pack makes none (#cxfight bm.bm), and the ones about leave */
	private static void quietNight(MinecraftServer s, boolean on) { ChaosGem.setScore(s, ScoreHolder.forNameOnly("#cxfight"), "bm.bm", on ? 1 : 0); }

	// ------------------------------------------------------------------------------------------------ the fight, a tick
	static void tick(MinecraftServer s) {
		if (f == null) return;
		if (!(ChaosGem.findEntity(s, f.host) instanceof Husk h) || !(h.level() instanceof ServerLevel sl)) { over(s, null, true); return; }
		f.t++;
		if (f.t % 20 == 0) {
			h.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 7, false, false, false));
			for (Entity st : Present.watched("bm.stalker")) if (st.level() == sl && st.distanceToSqr(h) < 128 * 128) DreadStalker.vanish(sl, st);
		}
		List<ServerPlayer> all = near(sl, h.position(), ARENA);
		for (ServerPlayer p : sl.players()) { if (p.distanceToSqr(h) <= 72 * 72) f.bar.addPlayer(p); else f.bar.removePlayer(p); }
		f.bar.setProgress(Math.clamp(h.getHealth() / h.getMaxHealth(), 0f, 1f));
		bolts(sl, h);
		if (f.dying >= 0) { die(sl, h, all); sync(sl, h); return; }
		if (all.isEmpty() || !ChaosGem.isDreadNight(s)) {
			if (++f.alone > (all.isEmpty() ? 300 : 60)) { leave(sl, h); return; }
		} else f.alone = 0;
		if (f.t <= 90) { rise(sl, h, all); sync(sl, h); return; }
		if (all.isEmpty()) { sync(sl, h); return; }
		ServerPlayer target = all.stream().min(java.util.Comparator.comparingDouble(p -> p.distanceToSqr(h))).get();

		// the anchors: three times, and no blow skips one
		float frac = h.getHealth() / h.getMaxHealth(), gate = 0.75f - 0.25f * f.broken;
		if (f.broken < 3 && !f.shut() && f.open <= 0 && frac <= gate) { h.setHealth(h.getMaxHealth() * gate); shut(sl, h); }
		if (f.shut()) shutTick(sl, h, all);
		else if (f.open > 0) openTick(sl, h);
		else {
			int ph = frac > 0.66f ? 1 : frac > 0.33f ? 2 : 3;
			if (ph != f.phase) { f.phase = ph; turned(sl, h, all); }
			if (f.move == REST) {
				hover(h, target);
				if (--f.rest <= 0) next(sl, h, target);
			} else move(sl, h, target, all);
		}
		face(h, target);
		sync(sl, h);
	}

	private static void rise(ServerLevel sl, Husk h, List<ServerPlayer> all) {
		double u = Math.min(1, f.t / 70.0);
		h.setPos(f.from.x, f.from.y - 2.5 + 5.0 * u * u, f.from.z);
		if (f.t % 2 == 0) {
			ring(sl, f.from, 5.5 * (1 - u) + 1, ChaosGem.DUST_MAG, 26);
			sl.sendParticles(ParticleTypes.REVERSE_PORTAL, f.from.x, f.from.y + 0.4, f.from.z, 14, 1.4, 0.3, 1.4, 0.25);
		}
		if (f.t % 18 == 0) ChaosGem.playChaosChime(sl, f.from, 0.5f + f.t * 0.008f);
		if (f.t != 78) return;
		f.eye = "battle"; h.setPermanentlyInvulnerable(false);
		burst(sl, h.position().add(0, 1.3, 0), ChaosGem.DUST_CRIM, 90, 2.2);
		sound(sl, h.position(), SoundEvents.WITHER_SPAWN, 1.0f, 1.3f);
		for (ServerPlayer p : all) title(p, "THE GEM OF CHAOS", 0xFF3080, "the other side of the drawing");
	}

	private static void hover(Husk h, ServerPlayer t) {
		f.turn += f.phase == 3 ? 0.045 : 0.03;
		double r = f.phase == 3 ? 6.5 : 8;
		Vec3 to = new Vec3(t.getX() + Math.cos(f.turn) * r, t.getY() + 1.7 + 0.5 * Math.sin(f.t * 0.08), t.getZ() + Math.sin(f.turn) * r);
		Vec3 at = h.position().lerp(to, 0.10);
		h.setPos(at.x, at.y, at.z);
	}

	private static void next(ServerLevel sl, Husk h, ServerPlayer t) {
		int[] pool = f.phase == 1 ? new int[] { VOLLEY, RIFTS, FALL } : f.phase == 2 ? new int[] { VOLLEY, RIFTS, FALL, PULL, PULL, MIRROR } : new int[] { RIFTS, FALL, PULL, MIRROR, SWEEP, SWEEP };
		int m;
		do m = pool[ThreadLocalRandom.current().nextInt(pool.length)]; while (m == f.last);
		f.move = f.last = m; f.mt = 0; f.marks.clear(); f.lines.clear(); f.struck.clear();
	}

	private static void done() { f.move = REST; f.rest = f.phase == 1 ? 44 : f.phase == 2 ? 32 : 22; }

	private static void move(ServerLevel sl, Husk h, ServerPlayer t, List<ServerPlayer> all) {
		int k = ++f.mt;
		switch (f.move) {
			case VOLLEY -> {
				hover(h, t);
				if (k == 1) sound(sl, h.position(), SoundEvents.AMETHYST_BLOCK_RESONATE, 1.4f, 0.7f);
				if (k < 16 && k % 2 == 0) burst(sl, h.position().add(0, 1.6, 0), ChaosGem.DUST_CRIM, 4, 0.5);
				int waves = f.phase + 1;
				if (k >= 16 && (k - 16) % 14 == 0 && (k - 16) / 14 < waves) for (ServerPlayer p : all) for (int i = -1; i <= 1; i++) throwBolt(sl, h, p, i * 11);
				if (k > 16 + waves * 14) done();
			}
			case RIFTS -> {
				hover(h, t);
				if (k == 1 || k == 24 && f.phase > 1) {
					f.lines.clear();
					for (ServerPlayer p : all) {
						double a = ThreadLocalRandom.current().nextDouble(Math.PI);
						for (int i = 0; i < 2 + f.phase / 2; i++) { double b = a + i * Math.PI / (2 + f.phase / 2); f.lines.add(new double[] { p.getX(), p.getZ(), Math.cos(b), Math.sin(b), floor(sl, p.position()).y }); }
					}
					sound(sl, t.position(), SoundEvents.BEACON_POWER_SELECT, 0.9f, 1.7f);
				}
				int u = k > 24 && f.phase > 1 ? k - 23 : k;
				for (double[] l : f.lines) for (double d = -9; d <= 9; d += u >= 20 ? 0.45 : 1.1) {
					double x = l[0] + l[2] * d, z = l[1] + l[3] * d;
					if (u < 20) { if (u % 3 == 0) dust(sl, ChaosGem.DUST_CRIM, x, l[4] + 0.12, z, 1, 0); }
					else if (u == 20) { dust(sl, ChaosGem.DUST_MAG, x, l[4] + 0.8, z, 2, 0.35); sl.sendParticles(ParticleTypes.END_ROD, x, l[4] + 0.2, z, 1, 0, 0.1, 0, 0.12); }
				}
				if (u == 20) {
					sound(sl, t.position(), SoundEvents.TRIDENT_THUNDER.value(), 0.8f, 1.5f);
					for (ServerPlayer p : all) for (double[] l : f.lines) {
						double dx = p.getX() - l[0], dz = p.getZ() - l[1], along = dx * l[2] + dz * l[3], off = Math.abs(dx * l[3] - dz * l[2]);
						if (Math.abs(along) <= 9.5 && off < 0.85 && Math.abs(p.getY() - l[4]) < 2.5) { hit(p, 13); break; }
					}
				}
				if (k > (f.phase > 1 ? 48 : 26)) done();
			}
			case FALL -> {
				hover(h, t);
				if (k == 1) {
					int n = 0;
					for (ServerPlayer p : all) for (int i = 0; i < 5 + 2 * f.phase; i++) {
						Vec3 at = p.position().add(i == 0 ? 0 : ChaosGem.randOff(6.5), 0, i == 0 ? 0 : ChaosGem.randOff(6.5));
						f.marks.add(new Mark(floor(sl, at), 26 + 3 * (n++ % 12)));
					}
				}
				for (Mark m : f.marks) {
					if (k < m.due && k % 4 == 0) ring(sl, m.at.add(0, 0.12, 0), 1.7, k > m.due - 10 ? ChaosGem.DUST_CRIM : ChaosGem.DUST_MAG, 14);
					if (k < m.due && k > m.due - 6) dust(sl, ChaosGem.DUST_CYAN, m.at.x, m.at.y + (m.due - k) * 2.2, m.at.z, 6, 0.15);
					if (k != m.due) continue;
					sl.sendParticles(ParticleTypes.EXPLOSION, m.at.x, m.at.y + 0.4, m.at.z, 1, 0, 0, 0, 0);
					burst(sl, m.at.add(0, 0.5, 0), ChaosGem.DUST_MAG, 14, 0.7);
					sound(sl, m.at, named("block.amethyst_cluster.break"), 1.3f, 0.6f);
					for (ServerPlayer p : all) if (flat(p.position(), m.at) < 1.9 && Math.abs(p.getY() - m.at.y) < 2.5) hit(p, 12);
				}
				if (k > 26 + 3 * 12 + 4) done();
			}
			case PULL -> {
				if (k == 1) { f.mark = floor(sl, t.position()); sound(sl, f.mark, SoundEvents.BEACON_DEACTIVATE, 1.4f, 0.5f); }
				Vec3 c = f.mark.add(0, 0.9, 0);
				Vec3 up = h.position().lerp(f.mark.add(0, 5, 0), 0.08); h.setPos(up.x, up.y, up.z);
				if (k < 46) {
					if (k % 2 == 0) { ring(sl, f.mark.add(0, 0.12, 0), 5.2, ChaosGem.DUST_CRIM, 30); ring(sl, f.mark.add(0, 0.12, 0), 11.0 * (1 - k / 46.0), ChaosGem.DUST_MAG, 22); }
					sl.sendParticles(ParticleTypes.REVERSE_PORTAL, c.x, c.y, c.z, 10, 0.4, 0.4, 0.4, 0.6);
					for (ServerPlayer p : all) {
						double d = flat(p.position(), f.mark);
						if (d < 0.6 || d > 12 || p.isCreative()) continue;
						Vec3 in = c.subtract(p.position()).multiply(1, 0, 1).normalize().scale(0.055 + 0.02 * f.phase);
						shove(p, in.x, 0, in.z);
					}
				}
				if (k == 46) {
					sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y, c.z, 1, 0, 0, 0, 0);
					burst(sl, c, ChaosGem.DUST_CRIM, 80, 2.6);
					sound(sl, c, SoundEvents.WARDEN_SONIC_BOOM, 1.4f, 0.7f);
					for (ServerPlayer p : all) if (flat(p.position(), f.mark) < 5.2 && Math.abs(p.getY() - f.mark.y) < 4) { hit(p, 18); shove(p, 0, 0.7, 0); }
				}
				if (k > 54) done();
			}
			case MIRROR -> mirror(sl, h, t, all, k);
			case SWEEP -> {
				if (k == 1) { f.mark = floor(sl, h.position().lerp(t.position(), 0.5)); f.turn = Math.atan2(t.getZ() - f.mark.z, t.getX() - f.mark.x) + 1.2; }
				Vec3 to = h.position().lerp(f.mark.add(0, 1.2, 0), 0.15); h.setPos(to.x, to.y, to.z);
				if (k == 8) sound(sl, f.mark, SoundEvents.BEACON_ACTIVATE, 1.4f, 0.7f);
				boolean live = k > 34;
				if (live) f.turn += 0.036;
				for (int arm = 0; arm < 2; arm++) {
					double a = f.turn + arm * Math.PI, cx = Math.cos(a), cz = Math.sin(a);
					if (k % 2 == 0) for (double d = 1.4; d <= 15; d += live ? 0.6 : 1.2) dust(sl, live ? ChaosGem.DUST_CRIM : ChaosGem.DUST_MAG, f.mark.x + cx * d, f.mark.y + 0.45, f.mark.z + cz * d, 1, 0);
					if (live) for (ServerPlayer p : all) {
						double dx = p.getX() - f.mark.x, dz = p.getZ() - f.mark.z, along = dx * cx + dz * cz, off = Math.abs(dx * cz - dz * cx);
						if (along < 1 || along > 15.5 || off > 0.6 || p.getY() > f.mark.y + 0.75 || p.getY() < f.mark.y - 2 || f.struck.getOrDefault(p.getUUID(), -99) > k - 16) continue;
						f.struck.put(p.getUUID(), k);
						hit(p, 11); shove(p, cx * 0.5, 0.35, cz * 0.5);
					}
				}
				if (live && k % 12 == 0) sound(sl, f.mark, SoundEvents.TRIDENT_RIPTIDE_1.value(), 0.7f, 0.6f);
				if (k > 34 + 170) done();
			}
			default -> done();
		}
	}

	// ------------------------------------------------------------------------------------------------ the mirror
	private static void mirror(ServerLevel sl, Husk h, ServerPlayer t, List<ServerPlayer> all, int k) {
		if (k == 1) { sound(sl, h.position(), SoundEvents.ILLUSIONER_PREPARE_MIRROR, 1.4f, 0.7f); burst(sl, h.position().add(0, 1.3, 0), ChaosGem.DUST_CYAN, 50, 1.0); }
		if (k == 12) {
			double a = ThreadLocalRandom.current().nextDouble(Math.PI * 2); int me = ThreadLocalRandom.current().nextInt(3);
			f.mark = t.position();
			for (int i = 0; i < 3; i++) {
				Vec3 at = t.position().add(Math.cos(a + i * 2.094) * 7, 1.6, Math.sin(a + i * 2.094) * 7);
				burst(sl, at.add(0, 1.2, 0), ChaosGem.DUST_CYAN, 24, 0.6);
				if (i == me) { h.setPos(at.x, at.y, at.z); continue; }
				Husk x = body(sl, at, 1);
				if (x == null) continue;
				x.getAttribute(Attributes.ARMOR).setBaseValue(0);
				Map<String, UUID> ps = new HashMap<>();
				f.images.put(x.getUUID(), ps);
				ChaosGem.spawnRigParts(sl, x, ps, 1.35f, 0, f.phase == 3, false, f.eye, ChaosGem.ST_BOSS | (f.phase == 3 ? ChaosGem.ST_OVERDRIVE : 0));
			}
			sound(sl, t.position(), SoundEvents.ILLUSIONER_MIRROR_MOVE, 1.4f, 0.6f);
			f.turn = h.getHealth();
		}
		if (k > 12) {
			boolean found = h.getHealth() < f.turn - 0.01f;        // (it, struck: the others go)
			if (k % 40 == 0) { throwBolt(sl, h, t, 0); for (UUID id : f.images.keySet()) if (sl.getEntity(id) instanceof Husk x) throwBolt(sl, x, t, 0); }
			if (found || f.images.isEmpty() || k > 160) {
				images(sl); f.turn = Math.atan2(h.getZ() - t.getZ(), h.getX() - t.getX());
				if (found) { h.hurtServer(sl, sl.damageSources().generic(), h.getMaxHealth() * 0.02f); sound(sl, h.position(), named("block.glass.break"), 1.4f, 1.2f); }
				done();
			}
		}
	}

	private static void images(ServerLevel sl) {
		for (var e : f.images.entrySet()) {
			ChaosGem.discardParts(sl.getServer(), e.getValue());
			Entity x = sl.getEntity(e.getKey());
			if (x != null) { burst(sl, x.position().add(0, 1.2, 0), ChaosGem.DUST_CYAN, 16, 0.5); x.discard(); }
		}
		f.images.clear();
	}

	// ------------------------------------------------------------------------------------------------ the anchors
	private static void shut(ServerLevel sl, Husk h) {
		clear(sl);
		h.setPermanentlyInvulnerable(true);
		f.move = REST; f.eye = "sleep"; f.mark = floor(sl, h.position());
		int n = 4 + Math.max(0, near(sl, h.position(), ARENA).size() - 2);
		for (int i = 0; i < n; i++) {
			double a = i * Math.PI * 2 / n + 0.4;
			Vec3 at = floor(sl, f.mark.add(Math.cos(a) * 9, 0, Math.sin(a) * 9)).add(0, 0.9, 0);
			UUID id = ChaosGem.spawnCrystal(sl, at, h.getUUID(), true, 6000);
			if (id != null) f.anchors.add(id);
		}
		sound(sl, h.position(), SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), 1.6f, 0.5f);
		for (ServerPlayer p : near(sl, h.position(), ARENA)) p.sendOverlayMessage(Component.literal("It has shut itself in. Break the anchors.").withStyle(s -> s.withColor(0xFF70A0)));
	}

	private static void shutTick(ServerLevel sl, Husk h, List<ServerPlayer> all) {
		Vec3 to = h.position().lerp(f.mark.add(0, 3.2, 0), 0.08); h.setPos(to.x, to.y, to.z);
		f.anchors.removeIf(id -> sl.getEntity(id) == null);
		if (f.t % 3 == 0) for (UUID id : f.anchors) { Entity a = sl.getEntity(id); ChaosGem.drawBeam(sl, a.position(), h.position().add(0, 1.3, 0), ChaosGem.DUST_CRIM, 12); }
		if (f.t % 34 == 0 && !f.anchors.isEmpty()) {
			Entity a = sl.getEntity(f.anchors.get(ThreadLocalRandom.current().nextInt(f.anchors.size())));
			ServerPlayer p = all.get(ThreadLocalRandom.current().nextInt(all.size()));
			bolt(sl, a.position(), p.position().add(0, 0.9, 0), 0);
		}
		if (!f.anchors.isEmpty()) return;
		f.broken++; f.open = 100; f.eye = "calm";
		h.setPermanentlyInvulnerable(false); h.getAttribute(Attributes.ARMOR).setBaseValue(0);
		sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, h.getX(), h.getY() + 1.2, h.getZ(), 1, 0, 0, 0, 0);
		sound(sl, h.position(), SoundEvents.WARDEN_DEATH, 1.2f, 1.5f);
		for (ServerPlayer p : all) p.sendOverlayMessage(Component.literal("It's open! Now!").withStyle(s -> s.withColor(0x60F0FF).withBold(true)));
	}

	private static void openTick(ServerLevel sl, Husk h) {
		Vec3 to = h.position().lerp(f.mark, 0.22); h.setPos(to.x, to.y, to.z);
		if (f.t % 4 == 0) dust(sl, ChaosGem.DUST_CYAN, h.getX(), h.getY() + 1.2, h.getZ(), 6, 0.6);
		if (--f.open > 0) return;
		h.getAttribute(Attributes.ARMOR).setBaseValue(12);
		f.eye = f.phase == 3 ? "overdrive" : "battle"; done();
		for (ServerPlayer p : near(sl, h.position(), 5)) { Vec3 a = p.position().subtract(h.position()).multiply(1, 0, 1).normalize(); shove(p, a.x * 0.9, 0.4, a.z * 0.9); }
		burst(sl, h.position().add(0, 1, 0), ChaosGem.DUST_CRIM, 50, 1.5);
		sound(sl, h.position(), SoundEvents.WITHER_SHOOT, 1.0f, 0.6f);
	}

	private static void turned(ServerLevel sl, Husk h, List<ServerPlayer> all) {
		f.eye = f.phase == 3 ? "overdrive" : "battle";
		burst(sl, h.position().add(0, 1.2, 0), ChaosGem.DUST_CRIM, 70, 1.8);
		sound(sl, h.position(), SoundEvents.ENDER_DRAGON_GROWL, 1.0f, 1.4f);
		if (f.phase == 3) { f.bar.setColor(BossEvent.BossBarColor.RED); for (ServerPlayer p : all) title(p, "", 0xFF2050, "it stops drawing, and starts tearing"); }
	}

	// ------------------------------------------------------------------------------------------------ its shards
	private static void throwBolt(ServerLevel sl, Husk from, ServerPlayer p, float spread) { bolt(sl, from.position().add(0, 1.4, 0), p.position().add(0, 0.9, 0), spread); }

	private static void bolt(ServerLevel sl, Vec3 from, Vec3 to, float spread) {
		Vec3 v = to.subtract(from).normalize().yRot(spread * Mth.DEG_TO_RAD);
		UUID id = ChaosGem.shardDisplay(sl, from, f.phase == 3, false);
		if (id == null) return;
		Bolt b = new Bolt(); b.display = id; b.pos = from; b.vel = v.scale(0.62 + 0.09 * f.phase);
		f.bolts.add(b);
		sound(sl, from, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0f, 0.8f);
	}

	private static void bolts(ServerLevel sl, Husk h) {
		f.bolts.removeIf(b -> {
			Entity d = sl.getEntity(b.display);
			if (d == null) return true;
			Vec3 to = b.pos.add(b.vel);
			boolean wall = sl.clip(new ClipContext(b.pos, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, d)).getType() != HitResult.Type.MISS;
			ServerPlayer got = null;
			for (ServerPlayer p : near(sl, to, 4)) if (p.getBoundingBox().inflate(0.35).clip(b.pos, to).isPresent() || p.getBoundingBox().inflate(0.35).contains(to)) { got = p; break; }
			if (got != null) { hit(got, 9); got.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0)); }
			if (wall || got != null || --b.life <= 0) { burst(sl, to, ChaosGem.DUST_CRIM, 10, 0.25); d.discard(); return true; }
			b.pos = to; d.setPos(to.x, to.y, to.z); d.setYRot(ChaosGem.yawToward(b.pos, b.pos.add(b.vel)));
			dust(sl, f.phase == 3 ? ChaosGem.DUST_CRIM : ChaosGem.DUST_MAG, to.x, to.y, to.z, 1, 0.04);
			return false;
		});
	}

	// ------------------------------------------------------------------------------------------------ its end
	private static void die(ServerLevel sl, Husk h, List<ServerPlayer> all) {
		int k = ++f.dying;
		if (k == 1) { h.setPermanentlyInvulnerable(true); f.eye = "calm"; f.mark = floor(sl, h.position()); sound(sl, h.position(), SoundEvents.WARDEN_DEATH, 1.6f, 0.6f); }
		Vec3 to = h.position().lerp(f.mark.add(0, 2.2 + ThreadLocalRandom.current().nextDouble(0.12) * k / 20, 0), 0.1); h.setPos(to.x, to.y, to.z);
		f.yaw += k * 0.5f;
		Vec3 c = h.position().add(0, 1.3, 0);
		if (k % Math.max(2, 14 - k / 6) == 0) { burst(sl, c, k % 4 == 0 ? ChaosGem.DUST_CYAN : ChaosGem.DUST_CRIM, 18, 0.9); sound(sl, c, named("block.amethyst_cluster.break"), 1.2f, 0.5f + k * 0.012f); }
		if (k > 40) for (int i = 0; i < 3; i++) { double a = k * 0.25 + i * 2.1; for (double d = 0.6; d < 8; d += 0.7) dust(sl, ChaosGem.DUST_MAG, c.x + Math.cos(a) * d, c.y + Math.sin(a * 0.7 + i) * d * 0.5, c.z + Math.sin(a) * d, 1, 0); }
		if (k < 90) return;
		sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y, c.z, 3, 1, 1, 1, 0);
		sl.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 120, 0.4, 0.4, 0.4, 0.35);
		burst(sl, c, ChaosGem.DUST_MAG, 120, 3);
		sound(sl, c, SoundEvents.GENERIC_EXPLODE.value(), 1.6f, 0.6f); sound(sl, c, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE.value(), 1.0f, 1.0f);
		ExperienceOrb.award(sl, c, 1500);
		MinecraftServer s = sl.getServer();
		Set<ServerPlayer> won = new HashSet<>(all);
		ServerPlayer sum = s.getPlayerList().getPlayer(f.summoner);
		if (sum != null) won.add(sum);
		over(s, h, false);
		for (ServerPlayer p : won) ChaosGem.unlockFollower(s, p, true);
	}

	private static void leave(ServerLevel sl, Husk h) {
		Vec3 c = h.position().add(0, 1.2, 0);
		sl.sendParticles(ParticleTypes.REVERSE_PORTAL, c.x, c.y, c.z, 80, 0.6, 1, 0.6, 0.4);
		sound(sl, c, SoundEvents.ENDERMAN_TELEPORT, 1.2f, 0.5f);
		over(sl.getServer(), h, true);
	}

	/** what a move leaves about: images, marks, shards in the air, anchors */
	private static void clear(ServerLevel sl) {
		images(sl); f.marks.clear(); f.lines.clear();
		for (Bolt b : f.bolts) { Entity d = sl.getEntity(b.display); if (d != null) d.discard(); }
		f.bolts.clear();
		for (UUID id : f.anchors) ChaosGem.dropCrystal(sl, id);
		f.anchors.clear();
	}

	private static void over(MinecraftServer s, Husk h, boolean unfinished) {
		F was = f;
		if (was == null) return;
		for (ServerLevel l : s.getAllLevels()) clear(l);
		was.bar.removeAllPlayers();
		ChaosGem.discardParts(s, was.parts);
		if (h != null) h.discard();
		f = null;
		quietNight(s, false);
		if (unfinished) ChaosGem.refund(s, was.summoner);
	}

	static void stopping(MinecraftServer s) { if (f != null) over(s, ChaosGem.findEntity(s, f.host) instanceof Husk h ? h : null, true); }

	// ------------------------------------------------------------------------------------------------ helpers
	private static void face(Husk h, ServerPlayer t) {
		if (f.move != SWEEP) f.yaw = Mth.approachDegrees(f.yaw, ChaosGem.yawToward(h.position(), t.position()), 12f);
		h.setYRot(f.yaw); h.setYHeadRot(f.yaw); h.setYBodyRot(f.yaw);
	}

	private static void sync(ServerLevel sl, Husk h) {
		boolean blow = f.move != REST && f.mt < 30;
		int bits = ChaosGem.ST_BOSS | (f.phase == 3 && f.dying < 0 ? ChaosGem.ST_OVERDRIVE : 0) | (blow ? ChaosGem.ST_ATK : 0) | (f.open > 0 || f.shut() ? ChaosGem.ST_SIT : 0) | f.eye.hashCode() << 8;
		if (bits == f.lastBits) return;
		f.lastBits = bits;
		ChaosGem.syncRigItems(sl, f.parts, 0, f.phase == 3 && f.dying < 0, false, f.eye, bits & 255);
	}

	/** (Glue, before the send) its parts and its images', where they stand now */
	static void place(ServerLevel sl) {
		if (f == null) return;
		if (sl.getEntity(f.host) instanceof Husk h) ChaosGem.placeFiveParts(sl, f.parts, h.getX(), h.getY(), h.getZ(), 1.25, f.yaw, 1.35 / 0.78);
		for (var e : f.images.entrySet()) if (sl.getEntity(e.getKey()) instanceof Husk x) {
			float yaw = ChaosGem.yawToward(x.position(), f.mark);
			ChaosGem.placeFiveParts(sl, e.getValue(), x.getX(), x.getY(), x.getZ(), 1.25, yaw, 1.35 / 0.78);
		}
	}

	private static List<ServerPlayer> near(ServerLevel sl, Vec3 c, double r) {
		List<ServerPlayer> out = new ArrayList<>();
		for (ServerPlayer p : sl.players()) if (p.isAlive() && !p.isSpectator() && p.position().distanceToSqr(c) <= r * r) out.add(p);
		return out;
	}

	private static void shove(ServerPlayer p, double x, double y, double z) {
		p.push(x, y, z);
		p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(p));
	}

	private static void hit(ServerPlayer p, float n) {
		if (p.isCreative() || p.isSpectator() || !(p.level() instanceof ServerLevel sl)) return;
		Entity h = f == null ? null : sl.getEntity(f.host);
		p.hurtServer(sl, h == null ? sl.damageSources().magic() : sl.damageSources().indirectMagic(h, h), n);
	}

	/** the ground at, under or just over v */
	private static Vec3 floor(ServerLevel sl, Vec3 v) {
		for (int dy = 3; dy >= -8; dy--) {
			BlockPos b = BlockPos.containing(v.x, v.y + dy, v.z);
			if (sl.getBlockState(b.below()).isFaceSturdy(sl, b.below(), Direction.UP) && sl.getBlockState(b).getCollisionShape(sl, b).isEmpty()) return new Vec3(v.x, b.getY(), v.z);
		}
		return v;
	}

	private static SoundEvent named(String id) { return net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.getValue(net.minecraft.resources.Identifier.withDefaultNamespace(id)); }
	private static double flat(Vec3 a, Vec3 b) { return Math.hypot(a.x - b.x, a.z - b.z); }
	private static void dust(ServerLevel sl, DustParticleOptions d, double x, double y, double z, int n, double s) { sl.sendParticles(d, x, y, z, n, s, s, s, 0); }
	private static void burst(ServerLevel sl, Vec3 c, DustParticleOptions d, int n, double s) { sl.sendParticles(d, c.x, c.y, c.z, n, s, s, s, 0.05); }
	private static void ring(ServerLevel sl, Vec3 c, double r, DustParticleOptions d, int n) { for (int i = 0; i < n; i++) { double a = i * Math.PI * 2 / n; dust(sl, d, c.x + Math.cos(a) * r, c.y, c.z + Math.sin(a) * r, 1, 0); } }
	private static void sound(ServerLevel sl, Vec3 c, SoundEvent e, float v, float p) { sl.playSound(null, BlockPos.containing(c), e, SoundSource.HOSTILE, v, p); }

	private static void title(ServerPlayer p, String big, int col, String small) {
		p.connection.send(new ClientboundSetTitlesAnimationPacket(6, 44, 16));
		p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(small).withStyle(s -> s.withColor(0xE8C8E0).withItalic(true))));
		p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(big).withStyle(s -> s.withColor(col).withBold(true))));
	}
}
