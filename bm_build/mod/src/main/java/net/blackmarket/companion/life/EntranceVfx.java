package net.blackmarket.companion.life;

import com.mojang.math.Transformation;
import net.blackmarket.companion.mixin.DisplayAccess;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.*;

/**
 * 8.3g: BESPOKE CHARACTERFUL SPAWN & LEAVE ANIMATIONS for Legendary & Mythical followers!
 *
 * Replaces abrupt instant poof-in/poof-out with multi-tick choreographed arrival & departure
 * sequences (smoothly animating the follower's Display parts rising, spinning, diving, or
 * dissolving with layered rings, trails, and signature sound effects — zero orphan entities!).
 *
 * Supported followers:
 *   - worldsend : Golden-obsidian chrono clockwork rift & descending/dissolving hourglass sands
 *   - maw       : Breaching spectral tide & freezing whirlpool dive with foghorn timber creak
 *   - starmage  : Drawing lavender constellation circle, twirling down / spiraling into shooting stars
 *   - pipshark  : Aqua ocean geyser leap-in / mid-air flip dive into a shimmering bubble portal
 *   - chubby    : Stacking snow-flurry swirl + chime / polite tophat spin away in glittering snow
 *   - creeper   : Crisp blue-gold gentleman lightning drop / polite spark vanish (zero fire/damage!)
 */
public final class EntranceVfx {
	private EntranceVfx() {}

	private static final DustParticleOptions GOLD   = new DustParticleOptions(0xF5D26B, 1.45f);
	private static final DustParticleOptions OBSID  = new DustParticleOptions(0x2E1C44, 1.50f);
	private static final DustParticleOptions ICE    = new DustParticleOptions(0x64EEFF, 1.45f);
	private static final DustParticleOptions DEEP   = new DustParticleOptions(0x1E6CA8, 1.55f);
	private static final DustParticleOptions STAR   = new DustParticleOptions(0xD29CFF, 1.40f);
	private static final DustParticleOptions AQUA   = new DustParticleOptions(0x4CF2FF, 1.40f);
	private static final DustParticleOptions SNOW   = new DustParticleOptions(0xE8F8FF, 1.40f);
	private static final DustParticleOptions SPARK  = new DustParticleOptions(0x62F4FF, 1.45f);
	private static final DustParticleOptions EMER   = new DustParticleOptions(0x5CF288, 1.35f);

	private static final class Arrival {
		final ServerLevel lv;
		final String key;
		final Vec3 pos;
		final int maxTicks;
		int tick;
		Arrival(ServerLevel lv, String key, Vec3 pos, int maxTicks) {
			this.lv = lv; this.key = key; this.pos = pos; this.maxTicks = maxTicks;
		}
	}

	private static final class Departure {
		final ServerLevel lv;
		final String key;
		final Vec3 origin;
		final List<UUID> parts;
		final int maxTicks;
		int tick;
		Departure(ServerLevel lv, String key, Vec3 origin, Collection<UUID> partIds, int maxTicks) {
			this.lv = lv; this.key = key; this.origin = origin;
			this.parts = new ArrayList<>(partIds);
			this.maxTicks = maxTicks;
		}
	}

	private static final List<Arrival> ARRIVALS = new ArrayList<>();
	private static final List<Departure> DEPARTURES = new ArrayList<>();

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(EntranceVfx::tick);
		ServerLifecycleEvents.SERVER_STOPPING.register(s -> cleanupAll());
	}

	private static void cleanupAll() {
		for (Departure dep : DEPARTURES) {
			for (UUID id : dep.parts) {
				Entity e = dep.lv.getEntity(id);
				if (e != null && !e.isRemoved()) e.discard();
			}
		}
		ARRIVALS.clear();
		DEPARTURES.clear();
	}

	/** Plays a 22-tick signature arrival choreography at spawn point. */
	public static void playArrive(ServerLevel sl, String key, Vec3 pos) {
		if (sl == null || pos == null) return;
		ARRIVALS.add(new Arrival(sl, key, pos, 22));
		BlockPos bp = BlockPos.containing(pos);
		switch (key) {
			case "worldsend" -> {
				sl.playSound(null, bp, SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 0.85f, 0.65f);
				sl.playSound(null, bp, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.65f, 0.8f);
			}
			case "maw" -> {
				sl.playSound(null, bp, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 0.9f, 0.65f);
				sl.playSound(null, bp, SoundEvents.ELDER_GUARDIAN_AMBIENT, SoundSource.PLAYERS, 0.55f, 0.72f);
			}
			case "starmage" -> {
				sl.playSound(null, bp, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.95f, 1.35f);
				sl.playSound(null, bp, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.8f, 1.25f);
			}
			case "pipshark" -> {
				sl.playSound(null, bp, SoundEvents.DOLPHIN_SPLASH, SoundSource.PLAYERS, 0.95f, 1.25f);
				sl.playSound(null, bp, SoundEvents.TRIDENT_RIPTIDE_1.value(), SoundSource.PLAYERS, 0.7f, 1.35f);
			}
			case "chubby" -> {
				sl.playSound(null, bp, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.95f, 1.25f);
				sl.playSound(null, bp, SoundEvents.SNOW_GOLEM_SHOOT, SoundSource.PLAYERS, 0.85f, 1.05f);
			}
			case "creeper" -> {
				sl.playSound(null, bp, SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.55f, 1.45f);
				sl.playSound(null, bp, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.85f, 1.55f);
			}
			case "weevil" -> {
				sl.playSound(null, bp, SoundEvents.NOTE_BLOCK_BANJO.value(), SoundSource.PLAYERS, 0.9f, 1.35f);
				sl.playSound(null, bp, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.8f, 1.2f);
			}
			case "bloop" -> {
				sl.playSound(null, bp, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 1.0f, 0.55f);
				sl.playSound(null, bp, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundSource.PLAYERS, 0.9f, 0.8f);
			}
			case "kitsy" -> {
				sl.playSound(null, bp, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.95f, 1.5f);
				sl.playSound(null, bp, SoundEvents.FOX_AMBIENT, SoundSource.PLAYERS, 0.8f, 1.15f);
			}
			case "brasswork" -> {
				sl.playSound(null, bp, SoundEvents.PISTON_EXTEND, SoundSource.PLAYERS, 0.85f, 1.25f);
				sl.playSound(null, bp, SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 0.65f, 1.45f);
			}
		}
	}

	/**
	 * Hands over a dismissing follower's Display parts for an 18-tick choreographed farewell animation,
	 * then cleanly discards every single part! (Returns true if animated; caller clears its own map.)
	 */
	public static boolean playLeave(ServerLevel sl, String key, Vec3 pos, Collection<UUID> partIds) {
		if (sl == null || partIds == null || partIds.isEmpty()) return false;
		DEPARTURES.add(new Departure(sl, key, pos, partIds, 18));
		BlockPos bp = BlockPos.containing(pos);
		switch (key) {
			case "worldsend" -> sl.playSound(null, bp, SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.75f, 0.75f);
			case "maw"       -> sl.playSound(null, bp, SoundEvents.TRIDENT_RIPTIDE_2.value(), SoundSource.PLAYERS, 0.75f, 0.75f);
			case "starmage"  -> sl.playSound(null, bp, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.85f, 1.6f);
			case "pipshark"  -> sl.playSound(null, bp, SoundEvents.DOLPHIN_SPLASH, SoundSource.PLAYERS, 0.85f, 1.45f);
			case "chubby"    -> sl.playSound(null, bp, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.85f, 1.5f);
			case "creeper"   -> sl.playSound(null, bp, SoundEvents.CREEPER_PRIMED, SoundSource.PLAYERS, 0.45f, 1.75f);
			case "weevil"    -> sl.playSound(null, bp, SoundEvents.NOTE_BLOCK_BANJO.value(), SoundSource.PLAYERS, 0.85f, 0.95f);
			case "bloop"     -> sl.playSound(null, bp, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.95f, 0.65f);
			case "kitsy"     -> sl.playSound(null, bp, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.85f, 1.7f);
			case "brasswork" -> sl.playSound(null, bp, SoundEvents.PISTON_CONTRACT, SoundSource.PLAYERS, 0.85f, 1.1f);
		}
		return true;
	}

	private static void tick(MinecraftServer s) {
		// 1. Tick arrival VFX
		var ait = ARRIVALS.iterator();
		while (ait.hasNext()) {
			Arrival a = ait.next();
			a.tick++;
			float u = a.tick / (float) a.maxTicks;
			tickArrivalVfx(a, u);
			if (a.tick >= a.maxTicks) ait.remove();
		}

		// 2. Tick departure choreography & animate rig parts smoothly out of the world!
		var dit = DEPARTURES.iterator();
		while (dit.hasNext()) {
			Departure d = dit.next();
			d.tick++;
			float u = d.tick / (float) d.maxTicks;
			float shrink = Math.max(0.02f, 1.0f - u * u);
			boolean done = d.tick >= d.maxTicks;

			for (UUID id : d.parts) {
				Entity ent = d.lv.getEntity(id);
				if (!(ent instanceof Display.ItemDisplay disp) || disp.isRemoved()) continue;
				if (done) {
					disp.discard();
					continue;
				}
				// Animate vertical slide + graceful spin/sink depending on follower character!
				double dy = switch (d.key) {
					case "maw"      -> -0.14 * (1.0 + u); // sinks gracefully into a spectral whirlpool!
					case "pipshark" -> (u < 0.45f ? 0.14 : -0.22); // cute arc jump & dive into bubble portal!
					case "worldsend"-> 0.08 * (1.0 - u * 0.3); // ascends softly into chrono sands
					case "starmage" -> 0.10; // twirls upward into shooting stars
					case "chubby"   -> 0.05 * Math.sin(u * Math.PI); // spins in place in snowy whirlwind
					default         -> 0.06;
				};
				disp.setPos(disp.getX(), disp.getY() + dy, disp.getZ());
				float spin = switch (d.key) {
					case "starmage", "chubby" -> 22f;
					case "worldsend"          -> -14f;
					case "pipshark"           -> 18f;
					case "creeper"            -> 16f;
					default                   -> 6f;
				};
				disp.setYRot(disp.getYRot() + spin);
				((DisplayAccess) disp).bm$setInterpolation(2);
				((DisplayAccess) disp).bm$setTransformation(new Transformation(
					new Vector3f(0f, 0f, 0f),
					new Quaternionf().rotateY((float) Math.toRadians(spin * d.tick * 0.35f)),
					new Vector3f(shrink, shrink, shrink),
					new Quaternionf()
				));
			}
			tickDepartVfx(d, u);
			if (done) dit.remove();
		}
	}

	private static void tickArrivalVfx(Arrival a, float u) {
		ServerLevel lv = a.lv;
		Vec3 p = a.pos;
		double ang = a.tick * 0.55;
		switch (a.key) {
			case "worldsend" -> {
				// Rotating golden clock-ring + dark obsidian time spiral descending
				double r = 1.6 * (1.0 - u * 0.45);
				for (int i = 0; i < 3; i++) {
					double th = ang + i * (Math.PI * 2.0 / 3.0);
					lv.sendParticles(GOLD, p.x + Math.cos(th) * r, p.y + 0.3 + u * 2.0, p.z + Math.sin(th) * r, 2, 0.05, 0.05, 0.05, 0.01);
					lv.sendParticles(OBSID, p.x + Math.cos(-th) * r * 0.85, p.y + 2.4 - u * 1.8, p.z + Math.sin(-th) * r * 0.85, 2, 0.06, 0.06, 0.06, 0.01);
				}
				if (a.tick == a.maxTicks) lv.sendParticles(ParticleTypes.END_ROD, p.x, p.y + 1.3, p.z, 22, 0.7, 0.9, 0.7, 0.07);
			}
			case "maw" -> {
				// Expanding spectral frost wave & foaming wake spray!
				double r = 0.8 + u * 2.4;
				for (int i = 0; i < 6; i++) {
					double th = ang + i * (Math.PI / 3.0);
					lv.sendParticles(ICE, p.x + Math.cos(th) * r, p.y + 0.4 + Math.sin(u * Math.PI) * 0.8, p.z + Math.sin(th) * r, 2, 0.1, 0.1, 0.1, 0.02);
					lv.sendParticles(ParticleTypes.SPLASH, p.x + Math.cos(th) * r * 0.8, p.y + 0.6, p.z + Math.sin(th) * r * 0.8, 3, 0.15, 0.2, 0.15, 0.08);
				}
				lv.sendParticles(ParticleTypes.SNOWFLAKE, p.x, p.y + 1.2, p.z, 4, 1.0, 0.7, 1.0, 0.03);
			}
			case "starmage" -> {
				// Drawing a lavender-gold starlight constellation circle!
				double r = 1.45;
				double th = u * Math.PI * 4.0;
				lv.sendParticles(STAR, p.x + Math.cos(th) * r, p.y + 0.2 + u * 1.6, p.z + Math.sin(th) * r, 3, 0.05, 0.05, 0.05, 0.01);
				lv.sendParticles(GOLD, p.x + Math.cos(th + Math.PI) * r, p.y + 0.2 + u * 1.6, p.z + Math.sin(th + Math.PI) * r, 2, 0.05, 0.05, 0.05, 0.01);
				lv.sendParticles(ParticleTypes.END_ROD, p.x, p.y + 0.4 + u * 1.4, p.z, 2, 0.35, 0.25, 0.35, 0.03);
			}
			case "pipshark" -> {
				double r = 1.2 * (1.0 - u * 0.5);
				lv.sendParticles(ParticleTypes.SPLASH, p.x + Math.cos(ang) * r, p.y + 0.3 + Math.sin(u * Math.PI) * 1.3, p.z + Math.sin(ang) * r, 5, 0.15, 0.15, 0.15, 0.1);
				lv.sendParticles(AQUA, p.x, p.y + 0.5 + Math.sin(u * Math.PI) * 0.9, p.z, 3, 0.4, 0.3, 0.4, 0.02);
				lv.sendParticles(ParticleTypes.BUBBLE_POP, p.x, p.y + 0.7, p.z, 3, 0.5, 0.4, 0.5, 0.03);
			}
			case "chubby" -> {
				// Swirling snowy flurry stacking upward with starlight sparkle!
				double r = 1.1 * (1.0 - u * 0.4);
				lv.sendParticles(ParticleTypes.SNOWFLAKE, p.x + Math.cos(ang) * r, p.y + u * 1.9, p.z + Math.sin(ang) * r, 4, 0.15, 0.15, 0.15, 0.02);
				lv.sendParticles(SNOW, p.x + Math.cos(ang + Math.PI) * r, p.y + u * 1.9, p.z + Math.sin(ang + Math.PI) * r, 2, 0.1, 0.1, 0.1, 0.01);
				if (a.tick >= a.maxTicks - 4) lv.sendParticles(GOLD, p.x, p.y + 1.9, p.z, 4, 0.35, 0.25, 0.35, 0.03);
			}
			case "creeper" -> {
				// Clean vertical electric column + polite gold-cyan spark burst!
				if (a.tick <= 8) {
					for (double yy = 0; yy <= 5.0; yy += 0.6) {
						lv.sendParticles(SPARK, p.x + (Math.sin(yy * 2 + a.tick) * 0.2), p.y + yy, p.z + (Math.cos(yy * 2 + a.tick) * 0.2), 2, 0.05, 0.05, 0.05, 0.01);
					}
				} else {
					double r = 0.5 + (u - 0.35) * 2.0;
					lv.sendParticles(SPARK, p.x + Math.cos(ang) * r, p.y + 0.9, p.z + Math.sin(ang) * r, 3, 0.1, 0.2, 0.1, 0.02);
					lv.sendParticles(EMER, p.x, p.y + 1.0, p.z, 2, 0.35, 0.45, 0.35, 0.02);
				}
			}
			case "weevil" -> {
				double r = 1.1 * (1.0 - u * 0.4);
				lv.sendParticles(GOLD, p.x + Math.cos(ang) * r, p.y + 0.4 + u * 1.1, p.z + Math.sin(ang) * r, 2, 0.08, 0.08, 0.08, 0.01);
				lv.sendParticles(ParticleTypes.CHERRY_LEAVES, p.x, p.y + 1.2, p.z, 3, 0.45, 0.35, 0.45, 0.02);
			}
			case "bloop" -> {
				double r = 0.6 + u * 2.2;
				for (int i = 0; i < 6; i++) {
					double th = ang + i * (Math.PI / 3.0);
					lv.sendParticles(AQUA, p.x + Math.cos(th) * r, p.y + 0.55, p.z + Math.sin(th) * r, 1, 0.05, 0.05, 0.05, 0.01);
				}
				lv.sendParticles(ParticleTypes.BUBBLE_POP, p.x, p.y + 0.8, p.z, 4, 0.45, 0.4, 0.45, 0.04);
			}
			case "kitsy" -> {
				double r = 1.4 * (1.0 - u * 0.35);
				lv.sendParticles(ParticleTypes.CHERRY_LEAVES, p.x + Math.cos(ang) * r, p.y + 0.5 + u * 1.4, p.z + Math.sin(ang) * r, 3, 0.12, 0.12, 0.12, 0.01);
				lv.sendParticles(ParticleTypes.END_ROD, p.x + Math.cos(ang + Math.PI) * r, p.y + 0.5 + u * 1.4, p.z + Math.sin(ang + Math.PI) * r, 2, 0.08, 0.08, 0.08, 0.02);
			}
			case "brasswork" -> {
				lv.sendParticles(ParticleTypes.CLOUD, p.x, p.y + 0.4 + u * 1.2, p.z, 4, 0.35, 0.25, 0.35, 0.03);
				lv.sendParticles(GOLD, p.x + Math.cos(ang) * 1.1, p.y + 0.9, p.z + Math.sin(ang) * 1.1, 3, 0.08, 0.12, 0.08, 0.01);
				lv.sendParticles(ParticleTypes.FLAME, p.x, p.y + 0.8, p.z, 2, 0.25, 0.2, 0.25, 0.02);
			}
		}
	}

	private static void tickDepartVfx(Departure d, float u) {
		ServerLevel lv = d.lv;
		Vec3 p = d.origin;
		double ang = d.tick * 0.65;
		switch (d.key) {
			case "worldsend" -> {
				double r = 0.4 + u * 1.4;
				lv.sendParticles(GOLD, p.x + Math.cos(ang) * r, p.y + 0.8 + u * 1.4, p.z + Math.sin(ang) * r, 3, 0.08, 0.08, 0.08, 0.02);
				lv.sendParticles(OBSID, p.x, p.y + 1.1 + u, p.z, 3, 0.4, 0.5, 0.4, 0.02);
			}
			case "maw" -> {
				double r = 2.0 * (1.0 - u * 0.55);
				for (int i = 0; i < 4; i++) {
					double th = ang + i * (Math.PI * 0.5);
					lv.sendParticles(DEEP, p.x + Math.cos(th) * r, p.y + 0.3, p.z + Math.sin(th) * r, 2, 0.1, 0.08, 0.1, 0.01);
					lv.sendParticles(ICE, p.x + Math.cos(th) * r * 0.75, p.y + 0.5, p.z + Math.sin(th) * r * 0.75, 2, 0.1, 0.12, 0.1, 0.02);
				}
			}
			case "starmage" -> {
				lv.sendParticles(STAR, p.x + Math.cos(ang) * 0.9, p.y + 0.9 + u * 1.5, p.z + Math.sin(ang) * 0.9, 3, 0.1, 0.1, 0.1, 0.02);
				lv.sendParticles(ParticleTypes.END_ROD, p.x, p.y + 1.0 + u * 1.4, p.z, 3, 0.35, 0.35, 0.35, 0.05);
			}
			case "pipshark" -> {
				lv.sendParticles(ParticleTypes.SPLASH, p.x, p.y + 0.5, p.z, 6, 0.5, 0.3, 0.5, 0.1);
				lv.sendParticles(AQUA, p.x + Math.cos(ang) * 0.8, p.y + 0.4, p.z + Math.sin(ang) * 0.8, 3, 0.1, 0.1, 0.1, 0.02);
			}
			case "chubby" -> {
				lv.sendParticles(ParticleTypes.SNOWFLAKE, p.x + Math.cos(ang) * 0.9, p.y + 0.6 + u * 1.2, p.z + Math.sin(ang) * 0.9, 5, 0.2, 0.2, 0.2, 0.04);
				lv.sendParticles(GOLD, p.x, p.y + 1.4, p.z, 2, 0.3, 0.3, 0.3, 0.02);
			}
			case "creeper" -> {
				lv.sendParticles(SPARK, p.x, p.y + 1.0, p.z, 6, 0.45, 0.55, 0.45, 0.06);
				lv.sendParticles(GOLD, p.x + Math.cos(ang) * 0.7, p.y + 1.2, p.z + Math.sin(ang) * 0.7, 2, 0.08, 0.08, 0.08, 0.02);
			}
		}
	}
}
