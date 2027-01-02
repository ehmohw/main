package net.blackmarket.companion.life;

import net.blackmarket.companion.body.Present;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 8.0e: Dread Night uncanny atmosphere (no cheap jumpscares — pure tension & wrongness):
 *  1. Echo Footsteps: stopping after moving outdoors plays 1-2 faint footsteps behind you half a second later.
 *  2. Dead-Air Before Spawn: sub-rumble & heavy settling ash right as a Stalker begins clawing out.
 *  3. Lantern/Torch Flicker Aura: nearby torches/lanterns/campfires throw dark ash & smoke drawn toward Stalkers.
 *  4. Hushed Home Atmosphere: followers indoors glance at doors/windows and speak rare, quiet lines.
 *  5. Lingering Claw Marks / Cold Trail: Stalkers leave short-lived (~6s) dark sculk/crimson wisps on the ground.
 *  6. Dread Night survival tracking: unlocks Overworld Dread Shadow battles after surviving a Dread Night.
 */
public final class DreadAtmosphere {
	private DreadAtmosphere() {}

	private static final DustParticleOptions TRAIL_DUST = new DustParticleOptions(0x3E040C, 1.1f);
	private static final DustParticleOptions ASH_DUST   = new DustParticleOptions(0x1E1820, 0.9f);

	private static final class MoveTrack {
		double px, pz;
		boolean wasMoving;
		int echoCd;
	}

	private static final class TrailMark {
		final ServerLevel lv;
		final double x, y, z;
		final boolean shadow;
		int life;
		TrailMark(ServerLevel lv, double x, double y, double z, boolean shadow, int life) {
			this.lv = lv; this.x = x; this.y = y; this.z = z; this.shadow = shadow; this.life = life;
		}
	}

	private static final Map<UUID, MoveTrack> MOVES = new HashMap<>();
	private static final List<TrailMark> TRAILS = new ArrayList<>();
	/** 8.3k: Tracks players who died during the active Dread Night so bm:buffs/on_death resetting bm.deaths to 0 cannot grant Dread Essence! */
	private static final java.util.Set<UUID> DIED_TONIGHT = new java.util.HashSet<>();
	private static boolean wasDread;
	private static int nextHomeWhisper;

	/** Called by Duel's AFTER_DEATH hook whenever a player dies. */
	static void onPlayerDeath(ServerPlayer p) {
		MinecraftServer s = p.level().getServer();
		if (s == null || !Watchers.dread(s.overworld())) return;
		DIED_TONIGHT.add(p.getUUID());
		markDeadScore(s, p);
	}

	private static void markDeadScore(MinecraftServer s, ServerPlayer p) {
		var obj = s.getScoreboard().getObjective("bm.dnd0");
		if (obj != null) s.getScoreboard().getOrCreatePlayerScore(p, obj).set(-999);
	}

	static void stopping() {
		MOVES.clear();
		TRAILS.clear();
		DIED_TONIGHT.clear();
		wasDread = false;
	}

	private static final Set<String> SILENT_KEYS = Set.of(
		"gem", "chaos", "bender", "rufus", "henry", "nia", "frog", "don", "batty", "eggbert", "count",
		"dragon", "eraser", "cursor", "inkblot", "speech", "gdoodle", "sapling", "cake", "spawner", "ferro", "shadow"
	);

	private static final String[] HUSHED_LINES = {
		"Did you hear that?",
		"Keep the latch shut.",
		"Stay inside till dawn.",
		"Something's walking out there.",
		"Don't open the door.",
		"The lanterns feel colder tonight."
	};
	private static final String[] LEO_HUSHED = {
		"Door's barred. Stay in.",
		"Something's outside.",
		"Wait for dawn."
	};

	/** Called by DreadStalker when a new Stalker begins rising from the ground. */
	public static void onStalkerRise(ServerLevel lv, Vec3 at) {
		for (ServerPlayer p : lv.players()) {
			if (p.isSpectator() || p.distanceToSqr(at.x, at.y, at.z) > 48 * 48) continue;
			lv.playSound(null, p.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.AMBIENT, 0.7f, 0.55f);
			lv.playSound(null, p.blockPosition(), SoundEvents.AMBIENT_SOUL_SAND_VALLEY_MOOD.value(), SoundSource.AMBIENT, 0.6f, 0.45f);
			lv.sendParticles(p, ASH_DUST, true, false, p.getX(), p.getY() + 2.4, p.getZ(), 12, 3.5, 1.2, 3.5, 0.0);
		}
	}

	/** Whether this player has survived a Dread Night (or already encountered Dread Shadows/Essence). */
	public static boolean hasSurvivedDreadNight(ServerPlayer p) {
		Town.House h = Town.of(p.getUUID());
		if (h.did.getOrDefault("dread.survived", 0L) >= 1L) return true;
		if (h.did.containsKey("duel.won") || h.did.containsKey("duel.night") || h.did.containsKey("duel.count") || OwnShadow.owns(p)) return true;
		if (Stash.count(p, "dread_essence") > 0 || Stash.count(p, "shadow_essence") > 0) {
			h.did.put("dread.survived", 1L);
			Town.touch();
			return true;
		}
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			String id = ChaosGem.bmId(p.getInventory().getItem(i));
			if ("dread_essence".equals(id) || "shadow_essence".equals(id)) {
				h.did.put("dread.survived", 1L);
				Town.touch();
				return true;
			}
		}
		return false;
	}

	/** Called every server tick from Duel.tick(). */
	static void tick(MinecraftServer s) {
		ServerLevel ow = s.overworld();
		boolean dread = Watchers.dread(ow);

		// Track Dread Night -> Dawn transition to record Dread Night survival
		if (wasDread && !dread) {
			for (ServerPlayer p : ow.players()) {
				if (!p.isSpectator() && p.isAlive() && !DIED_TONIGHT.contains(p.getUUID())
						&& (p.entityTags().contains("bm.dnwas") || p.entityTags().contains("bm.dnh"))) {
					Town.House h = Town.of(p.getUUID());
					if (h.did.getOrDefault("dread.survived", 0L) < 1L) {
						h.did.put("dread.survived", 1L);
						Town.touch();
					}
				}
			}
			DIED_TONIGHT.clear();
		}
		if (!wasDread && dread) DIED_TONIGHT.clear();
		wasDread = dread;

		// 8.3k: Continuously keep bm.dnd0 = -999 for anyone who died tonight so dawn's p181/reward
		// (`unless score @s bm.deaths = @s bm.dnd0`) ALWAYS blocks Dread Essence even after bm:buffs/on_death resets bm.deaths to 0!
		if (dread && !DIED_TONIGHT.isEmpty()) {
			for (ServerPlayer p : s.getPlayerList().getPlayers()) {
				if (DIED_TONIGHT.contains(p.getUUID())) markDeadScore(s, p);
			}
		}

		// Tick lingering claw marks / cold trails even briefly past dawn until they fade
		if (!TRAILS.isEmpty() && Life.now % 6 == 0) {
			Iterator<TrailMark> it = TRAILS.iterator();
			while (it.hasNext()) {
				TrailMark m = it.next();
				m.life -= 6;
				if (m.life <= 0) { it.remove(); continue; }
				m.lv.sendParticles(m.shadow ? ParticleTypes.SQUID_INK : TRAIL_DUST, m.x, m.y, m.z, 1, 0.14, 0.02, 0.14, 0.0);
				if (m.life > 60 && Rooms.rnd(3) == 0) {
					m.lv.sendParticles(ParticleTypes.SCULK_SOUL, m.x, m.y + 0.05, m.z, 1, 0.08, 0.02, 0.08, 0.005);
				}
			}
		}

		if (!dread) {
			if (!MOVES.isEmpty()) MOVES.clear();
			return;
		}

		// 1. Echo Footsteps (every 2 ticks)
		if (Life.now % 2 == 0) {
			for (ServerPlayer p : ow.players()) {
				if (p.isSpectator() || !p.isAlive() || p.isPassenger()) continue;
				MoveTrack mt = MOVES.computeIfAbsent(p.getUUID(), k -> {
					MoveTrack n = new MoveTrack();
					n.px = p.getX(); n.pz = p.getZ();
					return n;
				});
				double dx = p.getX() - mt.px, dz = p.getZ() - mt.pz;
				double dist = Math.sqrt(dx * dx + dz * dz);
				mt.px = p.getX(); mt.pz = p.getZ();
				if (mt.echoCd > 0) mt.echoCd -= 2;

				boolean moving = dist > 0.24 && p.onGround();
				boolean stopped = dist < 0.02 && p.onGround();
				if (mt.wasMoving && stopped && mt.echoCd <= 0 && ow.canSeeSky(p.blockPosition().above())) {
					mt.wasMoving = false;
					mt.echoCd = 440 + Rooms.rnd(320); // 22-38s cooldown
					Vec3 back = Vec3.directionFromRotation(0, p.getYRot()).scale(-3.0);
					Vec3 stepPos = p.position().add(back);
					BlockPos under = BlockPos.containing(stepPos.x, stepPos.y - 0.5, stepPos.z);
					String surf = stepSurface(ow.getBlockState(under));
					Duo.later(9, () -> {
						if (p.isRemoved() || !Watchers.dread(ow)) return;
						Shadows.run(ow, stepPos, "playsound minecraft:block." + surf + ".step ambient " + p.getStringUUID() + " ~ ~ ~ 0.36 0.82");
					});
					if (Rooms.rnd(2) == 0) {
						Vec3 step2 = p.position().add(back.scale(0.75));
						Duo.later(15, () -> {
							if (p.isRemoved() || !Watchers.dread(ow)) return;
							Shadows.run(ow, step2, "playsound minecraft:block." + surf + ".step ambient " + p.getStringUUID() + " ~ ~ ~ 0.28 0.78");
						});
					}
				} else if (moving) {
					mt.wasMoving = true;
				} else if (!stopped) {
					mt.wasMoving = false;
				}
			}
		}

		// 3 & 5. Stalker Lantern/Torch Flicker Aura + Lingering Claw Marks
		List<Entity> stalkers = Present.watched("bm.stalker");
		if (!stalkers.isEmpty()) {
			if (Life.now % 5 == 0 && TRAILS.size() < 80) {
				for (Entity st : stalkers) {
					if (st.isRemoved() || st.level() != ow) continue;
					if (st.getDeltaMovement().horizontalDistanceSqr() > 0.004) {
						TRAILS.add(new TrailMark(ow, st.getX(), st.getY() + 0.06, st.getZ(), st.entityTags().contains("bm.stk_shadow"), 120));
					}
				}
			}
			if (Life.now % 6 == 0) {
				for (Entity st : stalkers) {
					if (st.isRemoved() || st.level() != ow) continue;
					BlockPos c = st.blockPosition();
					int found = 0;
					for (int dx = -7; dx <= 7 && found < 4; dx += 2) {
						for (int dy = -2; dy <= 4 && found < 4; dy += 2) {
							for (int dz = -7; dz <= 7 && found < 4; dz += 2) {
								BlockPos bp = c.offset(dx, dy, dz);
								if (!ow.isLoaded(bp)) continue;
								BlockState bs = ow.getBlockState(bp);
								if (isFlameLight(bs)) {
									found++;
									Vec3 from = Vec3.atCenterOf(bp);
									Vec3 pull = st.position().add(0, 1.0, 0).subtract(from).normalize().scale(0.14);
									ow.sendParticles(ParticleTypes.SMOKE, from.x, from.y + 0.15, from.z, 0, pull.x, pull.y, pull.z, 1.0);
									ow.sendParticles(ASH_DUST, from.x, from.y + 0.1, from.z, 1, 0.18, 0.15, 0.18, 0.0);
								}
							}
						}
					}
				}
			}
		}

		// 4. Hushed Home Atmosphere (every ~12-20 seconds)
		if (Life.now >= nextHomeWhisper) {
			nextHomeWhisper = Life.now + 240 + Rooms.rnd(180);
			List<Rooms.Live> indoors = new ArrayList<>();
			for (Rooms.Live l : Rooms.LIVE.values()) {
				if (l.host != null && l.host.isAlive() && l.host.level() == ow && !SILENT_KEYS.contains(l.r.key)) {
					indoors.add(l);
				}
			}
			if (!indoors.isEmpty()) {
				Rooms.Live pick = indoors.get(Rooms.rnd(indoors.size()));
				ServerPlayer near = null;
				for (ServerPlayer p : ow.players()) {
					if (!p.isSpectator() && !Chatter.hushed(p) && p.distanceTo(pick.host) < 16) { near = p; break; }
				}
				if (near != null && Life.STATES.get(pick.host) instanceof Life.S st && st.lying == 0) {
					String line = pick.r.key.equals("leo")
						? LEO_HUSHED[Rooms.rnd(LEO_HUSHED.length)]
						: HUSHED_LINES[Rooms.rnd(HUSHED_LINES.length)];
					Life.face(st.f, st.r, "serious", 60);
					Life.sayText(st, line, Chatter.Kind.IDLE);
				}
			}
		}
	}

	private static String stepSurface(BlockState bs) {
		if (bs.isAir()) return "grass";
		String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(bs.getBlock()).getPath();
		if (id.contains("snow")) return "snow";
		if (id.contains("sand")) return "sand";
		if (id.contains("gravel")) return "gravel";
		if (id.contains("wood") || id.contains("plank") || id.contains("log") || id.contains("oak") || id.contains("spruce") || id.contains("birch") || id.contains("dark_oak") || id.contains("cherry")) return "wood";
		if (id.contains("deepslate")) return "deepslate";
		if (id.contains("stone") || id.contains("cobble") || id.contains("brick") || id.contains("andesite") || id.contains("diorite") || id.contains("granite")) return "stone";
		return "grass";
	}

	private static boolean isFlameLight(BlockState bs) {
		return bs.is(Blocks.TORCH) || bs.is(Blocks.WALL_TORCH)
			|| bs.is(Blocks.SOUL_TORCH) || bs.is(Blocks.SOUL_WALL_TORCH)
			|| bs.is(Blocks.LANTERN) || bs.is(Blocks.SOUL_LANTERN)
			|| bs.is(Blocks.CAMPFIRE) || bs.is(Blocks.SOUL_CAMPFIRE);
	}
}
