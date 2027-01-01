package net.blackmarket.companion.life;

import com.mojang.math.Transformation;
import net.blackmarket.companion.body.Present;
import net.blackmarket.companion.mixin.DisplayAccess;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Brightness;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 8.2h: DREAD NIGHT SHADOWY CHAINED HANDS — anti-cheese aerial & sky-perch hazard.
 *
 * 1. Activated Elytra > 15s (300 ticks) on Dread Nights:
 *    - Strictly checks {@code p.isFallFlying()}, NEVER merely high Y-level (mountains, towers, sky bases are safe).
 *    - Warnings at 8s and 12s (chain rattles, ash particles below, eerie actionbar cues).
 *    - At 15s: shadowy chained hands & dark-iron chain coils materialize around the player, forcibly closing
 *      the Elytra, dragging them steadily down to the ground, dealing periodic constriction damage while bound,
 *      and inflicting height-scaled fall/slam damage on impact (higher grab altitude = heavier slam).
 *
 * 2. Small Elevated Sky-Cheese Platforms (1x1, 2x2, 3x3 perches) on Dread Nights:
 *    - Detects genuine isolated small sky platforms outdoors (<= 14 connected surface blocks across dy in {-1,0,+1},
 *      with a >= 6-block steep drop in at least 6 of 8 surrounding compass directions — never triggers on mountains,
 *      hills, cliffs, normal roofs, or inside buildings).
 *    - Warning at 5s; at 9s shadowy chained hands erupt behind the player and hurl them cleanly off the edge.
 *
 * Respects Creative/Spectator immunity and physically placed Golden Cross safe zones (same as Dread Stalkers).
 */
public final class DreadChains {
	private DreadChains() {}

	public static final String TAG = "bm.dchain";

	private static final int ELYTRA_WARN_1 = 160;   // 8s
	private static final int ELYTRA_WARN_2 = 240;   // 12s
	private static final int ELYTRA_GRAB   = 300;   // 15s
	private static final int MAX_BIND_TICKS = 220;  // 11s safety cap

	private static final int PERCH_WARN    = 100;   // 5s
	private static final int PERCH_SWIPE   = 180;   // 9s
	private static final int MAX_FOOTPRINT = 18;    // 1x1, 2x2, 3x3, small guarded perches
	private static final int DROP_DEPTH    = 7;     // blocks of steep drop around perch
	private static final int MAX_LINKS     = 10;

	private static final DustParticleOptions CRIMSON_DUST = new DustParticleOptions(0xA81234, 1.35f);
	private static final DustParticleOptions SHADOW_DUST  = new DustParticleOptions(0x160C1C, 1.55f);

	private static final int[][] PROBE_DIRS = {
		{ 3, 0 }, { -3, 0 }, { 0, 3 }, { 0, -3 },
		{ 2, 2 }, { 2, -2 }, { -2, 2 }, { -2, -2 }
	};

	private static final class Track {
		int elytraTicks;
		boolean warn1Sent;
		boolean warn2Sent;
		int grabCd;

		int perchTicks;
		boolean perchWarnSent;
		int perchCd;
		Vec3 lastOpenDir;
	}

	private static final class Bind {
		final UUID playerId;
		final ServerLevel level;
		final double grabY;
		double groundY;
		int age;
		Display.ItemDisplay handL;
		Display.ItemDisplay handR;
		Display.ItemDisplay coil1;
		Display.ItemDisplay coil2;
		Display.ItemDisplay portal;
		final List<Display.ItemDisplay> links = new ArrayList<>();

		Bind(ServerPlayer p, ServerLevel lv, double groundY) {
			this.playerId = p.getUUID();
			this.level = lv;
			this.grabY = p.getY();
			this.groundY = groundY;
		}

		void cleanup() {
			discard(handL);
			discard(handR);
			discard(coil1);
			discard(coil2);
			discard(portal);
			for (Display.ItemDisplay d : links) discard(d);
			links.clear();
		}
	}

	private static final class Swipe {
		final ServerLevel level;
		final Vec3 origin;
		final Vec3 dir; // unit horizontal push direction
		int age;
		final int life = 24;
		Display.ItemDisplay handL;
		Display.ItemDisplay handR;
		final List<Display.ItemDisplay> links = new ArrayList<>();

		Swipe(ServerLevel lv, Vec3 origin, Vec3 dir) {
			this.level = lv;
			this.origin = origin;
			this.dir = dir;
		}

		void cleanup() {
			discard(handL);
			discard(handR);
			for (Display.ItemDisplay d : links) discard(d);
			links.clear();
		}
	}

	private static final Map<UUID, Track> TRACKS = new HashMap<>();
	private static final Map<UUID, Bind> BINDS = new HashMap<>();
	private static final List<Swipe> SWIPES = new ArrayList<>();

	public static void init() {
		Present.watch(TAG);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			UUID id = handler.player.getUUID();
			TRACKS.remove(id);
			Bind b = BINDS.remove(id);
			if (b != null) b.cleanup();
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> clearAll());
	}

	private static void clearAll() {
		for (Bind b : BINDS.values()) b.cleanup();
		BINDS.clear();
		for (Swipe sw : SWIPES) sw.cleanup();
		SWIPES.clear();
		TRACKS.clear();
		for (Entity e : List.copyOf(Present.watched(TAG))) {
			if (!e.isRemoved()) e.discard();
		}
	}

	/** Called every server tick from Duel.tick(). */
	static void tick(MinecraftServer s) {
		ServerLevel ow = s.overworld();
		if (ow == null) return;

		boolean dread = Watchers.dread(ow);
		if (!dread) {
			if (!BINDS.isEmpty() || !SWIPES.isEmpty() || !TRACKS.isEmpty()) {
				clearAll();
			} else if (Life.now % 60 == 0 && !Present.watched(TAG).isEmpty()) {
				for (Entity e : List.copyOf(Present.watched(TAG))) {
					if (!e.isRemoved()) e.discard();
				}
			}
			return;
		}

		// 1. Tick active Elytra binds
		Iterator<Map.Entry<UUID, Bind>> bit = BINDS.entrySet().iterator();
		while (bit.hasNext()) {
			Map.Entry<UUID, Bind> entry = bit.next();
			Bind b = entry.getValue();
			ServerPlayer p = s.getPlayerList().getPlayer(b.playerId);
			if (p == null || !p.isAlive() || p.isCreative() || p.isSpectator() || p.level() != ow) {
				b.cleanup();
				bit.remove();
				continue;
			}
			if (tickBind(ow, p, b)) {
				b.cleanup();
				bit.remove();
			}
		}

		// 2. Tick active sky-platform swipe visuals
		Iterator<Swipe> sit = SWIPES.iterator();
		while (sit.hasNext()) {
			Swipe sw = sit.next();
			sw.age++;
			if (sw.age >= sw.life) {
				sw.cleanup();
				sit.remove();
			}
		}

		// 3. Track Overworld players for Elytra flight & sky-cheese perches
		boolean checkPerch = (Life.now % 5 == 0);
		for (ServerPlayer p : ow.players()) {
			UUID id = p.getUUID();
			if (!p.isAlive() || p.isCreative() || p.isSpectator()) {
				TRACKS.remove(id);
				continue;
			}
			if (BINDS.containsKey(id)) continue;

			Track t = TRACKS.computeIfAbsent(id, k -> new Track());
			if (t.grabCd > 0) t.grabCd--;
			if (t.perchCd > 0) t.perchCd--;

			// Physically placed Golden Cross creates a safe ward (same rule as Dread Stalkers)
			if (Wards.nearPlacedCross(ow, p.position(), Wards.SAFE_RADIUS) || Shadows.on(p) || Elites.on(p)) {
				t.elytraTicks = Math.max(0, t.elytraTicks - 4);
				t.perchTicks = 0;
				t.warn1Sent = false;
				t.warn2Sent = false;
				t.perchWarnSent = false;
				continue;
			}

			// ---- Trigger 1: Activated Elytra (isFallFlying ONLY — never plain high Y-level)
			if (p.isFallFlying() && t.grabCd <= 0) {
				t.elytraTicks++;
				if (t.elytraTicks >= ELYTRA_WARN_1 && !t.warn1Sent) {
					t.warn1Sent = true;
					ow.playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_CHAIN.value(), SoundSource.HOSTILE, 0.9f, 0.6f);
					ow.playSound(null, p.blockPosition(), SoundEvents.WARDEN_TENDRIL_CLICKS, SoundSource.HOSTILE, 0.75f, 0.65f);
					ow.sendParticles(p, SHADOW_DUST, true, false, p.getX(), p.getY() - 1.2, p.getZ(), 10, 0.8, 0.5, 0.8, 0.0);
					p.sendOverlayMessage(Component.literal("Something rattles in the dark below...").withColor(0xB85A70).withStyle(st -> st.withItalic(true)));
				} else if (t.elytraTicks >= ELYTRA_WARN_2 && !t.warn2Sent) {
					t.warn2Sent = true;
					ow.playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_CHAIN.value(), SoundSource.HOSTILE, 1.1f, 0.45f);
					ow.playSound(null, p.blockPosition(), SoundEvents.WARDEN_NEARBY_CLOSER, SoundSource.HOSTILE, 0.9f, 0.6f);
					ow.sendParticles(p, CRIMSON_DUST, true, false, p.getX(), p.getY() - 1.0, p.getZ(), 14, 0.9, 0.7, 0.9, 0.0);
					p.sendOverlayMessage(Component.literal("Shadowy chains reach up from the dark!").withColor(0xE03E58).withStyle(st -> st.withItalic(true)));
				} else if (t.elytraTicks >= ELYTRA_WARN_2 && t.elytraTicks % 8 == 0) {
					ow.sendParticles(p, SHADOW_DUST, true, false, p.getX(), p.getY() - 0.8, p.getZ(), 6, 0.6, 0.5, 0.6, 0.0);
				}

				if (t.elytraTicks >= ELYTRA_GRAB) {
					startBind(ow, p, t);
					continue;
				}
			} else if (t.elytraTicks > 0) {
				t.elytraTicks = Math.max(0, t.elytraTicks - 3);
				if (t.elytraTicks < ELYTRA_WARN_1 - 20) t.warn1Sent = false;
				if (t.elytraTicks < ELYTRA_WARN_2 - 20) t.warn2Sent = false;
			}

			// ---- Trigger 2: Small Elevated Sky-Cheese Platform (1x1..3x3 perched high in the air)
			if (checkPerch && t.perchCd <= 0) {
				Vec3 openDir = null;
				if (p.onGround() && !p.isPassenger() && !p.isInWater() && ow.canSeeSky(p.blockPosition())) {
					openDir = detectSkyPlatformOpenDir(ow, p.blockPosition());
				}
				if (openDir != null) {
					t.perchTicks += 5;
					t.lastOpenDir = openDir;
					if (t.perchTicks >= PERCH_WARN && !t.perchWarnSent) {
						t.perchWarnSent = true;
						ow.playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_CHAIN.value(), SoundSource.HOSTILE, 0.95f, 0.55f);
						ow.playSound(null, p.blockPosition(), SoundEvents.WARDEN_TENDRIL_CLICKS, SoundSource.HOSTILE, 0.8f, 0.6f);
						ow.sendParticles(SHADOW_DUST, p.getX(), p.getY() + 0.1, p.getZ(), 14, 0.9, 0.25, 0.9, 0.0);
						p.sendOverlayMessage(Component.literal("Chains scrape up the edges of your perch...").withColor(0xC4566E).withStyle(st -> st.withItalic(true)));
					} else if (t.perchTicks >= PERCH_WARN) {
						ow.sendParticles(SHADOW_DUST, p.getX(), p.getY() + 0.15, p.getZ(), 5, 0.8, 0.2, 0.8, 0.0);
						ow.sendParticles(CRIMSON_DUST, p.getX(), p.getY() + 0.2, p.getZ(), 3, 0.6, 0.2, 0.6, 0.0);
					}
					if (t.perchTicks >= PERCH_SWIPE) {
						triggerPlatformSwipe(ow, p, t, openDir);
					}
				} else if (t.perchTicks > 0) {
					t.perchTicks = Math.max(0, t.perchTicks - 10);
					if (t.perchTicks < PERCH_WARN - 15) t.perchWarnSent = false;
				}
			}
		}
	}

	/** Called every tick right before entity packets go out (Glue.beforeSend) for silky-smooth 20Hz visuals. */
	public static void sync(ServerLevel lv) {
		if (BINDS.isEmpty() && SWIPES.isEmpty()) return;
		MinecraftServer s = lv.getServer();

		for (Bind b : BINDS.values()) {
			if (b.level != lv) continue;
			ServerPlayer p = s.getPlayerList().getPlayer(b.playerId);
			if (p == null || !p.isAlive() || p.level() != lv) continue;
			syncBindVisuals(lv, p, b);
		}
		for (Swipe sw : SWIPES) {
			if (sw.level != lv) continue;
			syncSwipeVisuals(sw);
		}
	}

	// ================================================================ ELYTRA BIND
	private static void startBind(ServerLevel ow, ServerPlayer p, Track t) {
		t.elytraTicks = 0;
		t.warn1Sent = false;
		t.warn2Sent = false;
		t.perchTicks = 0;
		t.perchWarnSent = false;

		p.stopFallFlying();
		p.resetFallDistance();

		double gY = findGroundY(ow, p.blockPosition());
		Bind b = new Bind(p, ow, gY);

		Vec3 pos = p.position();
		b.handL = spawnPart(ow, pos, "dread_chain_hand_l");
		b.handR = spawnPart(ow, pos, "dread_chain_hand_r");
		b.coil1 = spawnPart(ow, pos, "dread_chain_coil");
		b.coil2 = spawnPart(ow, pos, "dread_chain_coil");
		b.portal = spawnPart(ow, new Vec3(pos.x, gY + 0.05, pos.z), "dread_chain_portal");
		for (int i = 0; i < MAX_LINKS; i++) {
			Display.ItemDisplay lnk = spawnPart(ow, pos, "dread_chain_link");
			if (lnk != null) b.links.add(lnk);
		}

		BINDS.put(p.getUUID(), b);
		syncBindVisuals(ow, p, b);

		ow.playSound(null, p.blockPosition(), SoundEvents.WARDEN_EMERGE, SoundSource.HOSTILE, 0.9f, 0.7f);
		ow.playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_CHAIN.value(), SoundSource.HOSTILE, 1.3f, 0.45f);
		ow.playSound(null, p.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.45f, 0.5f);
		ow.sendParticles(ParticleTypes.SQUID_INK, pos.x, pos.y + 1.0, pos.z, 20, 0.55, 0.7, 0.55, 0.05);
		ow.sendParticles(CRIMSON_DUST, pos.x, pos.y + 1.0, pos.z, 18, 0.65, 0.75, 0.65, 0.0);
		p.sendOverlayMessage(Component.literal("Shadowy chains bind you and drag you down!").withColor(0xFF3858).withStyle(st -> st.withBold(true)));
	}

	/** Returns true when bind should end and release the player. */
	private static boolean tickBind(ServerLevel ow, ServerPlayer p, Bind b) {
		b.age++;

		// Keep Elytra locked shut while bound
		if (p.isFallFlying()) p.stopFallFlying();
		p.resetFallDistance();

		// Update ground anchor Y beneath player as they drift slightly
		if (b.age % 4 == 0) {
			b.groundY = findGroundY(ow, p.blockPosition());
		}

		// Pull player steadily downward & damp horizontal escape
		Vec3 cur = p.getDeltaMovement();
		double pullY = -Math.min(0.84, 0.48 + b.age * 0.012);
		double nx = cur.x * 0.55;
		double ny = Math.min(cur.y, pullY);
		double nz = cur.z * 0.55;
		p.setDeltaMovement(nx, ny, nz);
		p.syncVelocity = true;
		p.needsSync = true;

		// Periodic constriction damage while wrapped in chains
		if (b.age == 12 || (b.age > 12 && (b.age - 12) % 16 == 0)) {
			p.hurtServer(ow, ow.damageSources().magic(), 2.0f);
			ow.playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_CHAIN.value(), SoundSource.HOSTILE, 0.9f, 0.55f);
			ow.sendParticles(CRIMSON_DUST, p.getX(), p.getY() + 1.0, p.getZ(), 10, 0.45, 0.55, 0.45, 0.0);
		}
		if (b.age % 3 == 0) {
			ow.sendParticles(SHADOW_DUST, p.getX(), p.getY() + 0.9, p.getZ(), 4, 0.45, 0.5, 0.45, 0.0);
			ow.sendParticles(ParticleTypes.SQUID_INK, p.getX(), b.groundY + 0.25, p.getZ(), 3, 0.7, 0.15, 0.7, 0.02);
		}

		// Check touchdown / water impact / timeout
		boolean landed = b.age >= 6 && (p.onGround() || p.isInWater() || b.age >= MAX_BIND_TICKS);
		if (!landed) return false;

		double drop = Math.max(0.0, b.grabY - p.getY());
		if (p.isInWater()) {
			if (drop > 4.0) {
				float splashDmg = (float) Math.min(6.0, drop * 0.14);
				p.setInvulnerableTime(0);
				p.hurtServer(ow, ow.damageSources().magic(), splashDmg);
			}
		} else if (drop > 3.5) {
			// Height-scaled fall slam damage (Feather Falling & Protection still reduce it naturally via fall() source)
			float slamDmg = (float) Math.min(26.0, (drop - 2.5) * 0.48);
			p.setInvulnerableTime(0);
			p.hurtServer(ow, ow.damageSources().fall(), slamDmg);
		}

		ow.playSound(null, p.blockPosition(), SoundEvents.MACE_SMASH_GROUND, SoundSource.HOSTILE, 0.95f, 0.7f);
		ow.playSound(null, p.blockPosition(), SoundEvents.WARDEN_ATTACK_IMPACT, SoundSource.HOSTILE, 0.7f, 0.8f);
		ow.sendParticles(ParticleTypes.SCULK_SOUL, p.getX(), p.getY() + 0.25, p.getZ(), 18, 0.9, 0.2, 0.9, 0.06);
		ow.sendParticles(CRIMSON_DUST, p.getX(), p.getY() + 0.35, p.getZ(), 24, 1.0, 0.3, 1.0, 0.0);
		ow.sendParticles(ParticleTypes.SQUID_INK, p.getX(), p.getY() + 0.3, p.getZ(), 20, 0.9, 0.25, 0.9, 0.08);

		Track t = TRACKS.computeIfAbsent(p.getUUID(), k -> new Track());
		t.grabCd = 60; // 3s breather after slam
		t.elytraTicks = 0;
		return true;
	}

	private static void syncBindVisuals(ServerLevel lv, ServerPlayer p, Bind b) {
		double px = p.getX(), py = p.getY(), pz = p.getZ();
		float yawRad = (float) Math.toRadians(p.getYRot());
		// Right & forward unit vectors relative to player's facing
		double fx = -Math.sin(yawRad), fz = Math.cos(yawRad);
		double rx = -fz, rz = fx;

		// Smooth wrap-in scale over first 5 ticks
		float intro = Math.min(1.0f, b.age / 5.0f);
		float pulse = 1.0f + 0.05f * Mth.sin(b.age * 0.45f);
		float hs = (0.92f * intro + 0.15f) * pulse;
		float gripSpread = 0.66f - 0.18f * intro; // hands clench inward around torso

		// Left shadowy hand gripping player's left side/shoulder
		if (b.handL != null && !b.handL.isRemoved()) {
			b.handL.setPos(px - rx * gripSpread + fx * 0.12, py + 1.05 + 0.04 * Mth.sin(b.age * 0.35f), pz - rz * gripSpread + fz * 0.12);
			b.handL.setYRot(p.getYRot() + 90f);
			b.handL.setXRot(0f);
			Quaternionf rotL = new Quaternionf().rotateX((float) Math.toRadians(16f)).rotateZ((float) Math.toRadians(-14f));
			((DisplayAccess) b.handL).bm$setTransformation(new Transformation(null, rotL, new Vector3f(hs, hs, hs), null));
		}

		// Right shadowy hand gripping player's right side/shoulder
		if (b.handR != null && !b.handR.isRemoved()) {
			b.handR.setPos(px + rx * gripSpread + fx * 0.12, py + 1.05 + 0.04 * Mth.cos(b.age * 0.35f), pz + rz * gripSpread + fz * 0.12);
			b.handR.setYRot(p.getYRot() - 90f);
			b.handR.setXRot(0f);
			Quaternionf rotR = new Quaternionf().rotateX((float) Math.toRadians(16f)).rotateZ((float) Math.toRadians(14f));
			((DisplayAccess) b.handR).bm$setTransformation(new Transformation(null, rotR, new Vector3f(hs, hs, hs), null));
		}

		// Two counter-rotating shadow-iron chain coils wrapped tightly around chest & waist
		float cs = (1.18f * intro + 0.15f) * pulse;
		if (b.coil1 != null && !b.coil1.isRemoved()) {
			b.coil1.setPos(px, py + 1.18, pz);
			b.coil1.setYRot(0f);
			Quaternionf q1 = new Quaternionf().rotateY(b.age * 0.22f).rotateX(0.22f);
			((DisplayAccess) b.coil1).bm$setTransformation(new Transformation(null, q1, new Vector3f(cs, cs * 0.85f, cs), null));
		}
		if (b.coil2 != null && !b.coil2.isRemoved()) {
			b.coil2.setPos(px, py + 0.68, pz);
			b.coil2.setYRot(0f);
			Quaternionf q2 = new Quaternionf().rotateY(-b.age * 0.26f).rotateZ(0.20f);
			((DisplayAccess) b.coil2).bm$setTransformation(new Transformation(null, q2, new Vector3f(cs * 0.94f, cs * 0.85f, cs * 0.94f), null));
		}

		// Swirling ground portal directly below
		if (b.portal != null && !b.portal.isRemoved()) {
			b.portal.setPos(px, b.groundY + 0.06, pz);
			b.portal.setYRot(0f);
			float ps = 1.65f * intro + 0.2f * Mth.sin(b.age * 0.25f);
			Quaternionf qp = new Quaternionf().rotateY(b.age * 0.14f);
			((DisplayAccess) b.portal).bm$setTransformation(new Transformation(null, qp, new Vector3f(ps, 1.0f, ps), null));
		}

		// Vertical taut chain links stretching from ground portal up to the player's waist
		double span = Math.max(0.4, (py + 0.55) - (b.groundY + 0.1));
		int n = b.links.size();
		if (n > 0) {
			double step = span / n;
			float linkScaleY = (float) Math.max(0.45, Math.min(3.2, step * 1.15));
			float linkScaleXZ = 0.68f * intro + 0.1f;
			for (int i = 0; i < n; i++) {
				Display.ItemDisplay d = b.links.get(i);
				if (d == null || d.isRemoved()) continue;
				double frac = (i + 0.5) / n;
				double ly = (b.groundY + 0.1) + span * frac;
				// Slight taut vibration as chains drag downward
				double vib = 0.05 * Math.sin(b.age * 0.9 + i * 1.3);
				d.setPos(px + vib * rx, ly, pz + vib * rz);
				d.setYRot(0f);
				Quaternionf ql = new Quaternionf().rotateY((i % 2 == 0 ? 0f : (float) (Math.PI * 0.25)) + b.age * 0.05f);
				((DisplayAccess) d).bm$setTransformation(new Transformation(null, ql, new Vector3f(linkScaleXZ, linkScaleY, linkScaleXZ), null));
			}
		}
	}

	// ================================================================ SKY-CHEESE PLATFORM SWIPE
	/**
	 * Detects genuine small isolated sky-cheese platforms (e.g. 1x1, 2x2, 3x3 high pillars/platforms).
	 * Returns a horizontal unit vector pointing toward an open drop edge if detected, or null otherwise.
	 * Never triggers on mountains, hills, normal roofs, large structures, or indoor floors.
	 */
	private static Vec3 detectSkyPlatformOpenDir(ServerLevel ow, BlockPos feet) {
		BlockPos stand = feet.below();
		if (!isSolid(ow, stand)) return null;

		// 1. Bounded flood-fill across connected solid surface blocks (dy in {-1, 0, +1}).
		// Mountains, hills, ridges, and large roofs immediately exceed MAX_FOOTPRINT.
		Set<Long> visited = new HashSet<>();
		ArrayDeque<BlockPos> queue = new ArrayDeque<>();
		queue.add(stand);
		visited.add(stand.asLong());

		int[][] dirs4 = { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } };
		while (!queue.isEmpty()) {
			BlockPos cur = queue.poll();
			for (int[] d : dirs4) {
				for (int dy = -1; dy <= 1; dy++) {
					BlockPos nxt = cur.offset(d[0], dy, d[1]);
					long key = nxt.asLong();
					if (visited.contains(key)) continue;
					// Only count surface-adjacent solid blocks (part of the standing platform / terrain)
					if (isSolid(ow, nxt) && !isSolid(ow, nxt.above())) {
						visited.add(key);
						if (visited.size() > MAX_FOOTPRINT) return null;
						queue.add(nxt);
					}
				}
			}
		}

		// 2. Check 8 surrounding compass probes at radius ~3 blocks for steep drop (>= DROP_DEPTH blocks)
		int steepCount = 0;
		List<Vec3> openDirs = new ArrayList<>();
		for (int[] probe : PROBE_DIRS) {
			int px = stand.getX() + probe[0];
			int pz = stand.getZ() + probe[1];
			boolean hasGroundNear = false;
			for (int y = stand.getY() + 1; y >= stand.getY() - DROP_DEPTH; y--) {
				if (isSolid(ow, new BlockPos(px, y, pz))) {
					hasGroundNear = true;
					break;
				}
			}
			if (!hasGroundNear) {
				steepCount++;
				openDirs.add(new Vec3(probe[0], 0.0, probe[1]).normalize());
			}
		}

		// Require at least 6 of 8 directions to drop off steeply -> true isolated high sky platform
		if (steepCount < 6 || openDirs.isEmpty()) return null;
		return openDirs.get(Rooms.rnd(openDirs.size()));
	}

	private static void triggerPlatformSwipe(ServerLevel ow, ServerPlayer p, Track t, Vec3 openDir) {
		t.perchTicks = 0;
		t.perchWarnSent = false;
		t.perchCd = 160; // 8s before next swipe

		Vec3 pos = p.position();
		Swipe sw = new Swipe(ow, pos, openDir);
		sw.handL = spawnPart(ow, pos.subtract(openDir.scale(1.4)), "dread_chain_hand_l");
		sw.handR = spawnPart(ow, pos.subtract(openDir.scale(1.4)), "dread_chain_hand_r");
		for (int i = 0; i < 4; i++) {
			Display.ItemDisplay lnk = spawnPart(ow, pos.subtract(openDir.scale(2.0)), "dread_chain_link");
			if (lnk != null) sw.links.add(lnk);
		}
		SWIPES.add(sw);
		syncSwipeVisuals(sw);

		// Shove player cleanly off the sky platform toward the open drop!
		p.setDeltaMovement(openDir.x * 0.98, 0.42, openDir.z * 0.98);
		p.syncVelocity = true;
		p.needsSync = true;
		p.hurtServer(ow, ow.damageSources().magic(), 3.5f);

		ow.playSound(null, p.blockPosition(), SoundEvents.WARDEN_ATTACK_IMPACT, SoundSource.HOSTILE, 0.95f, 0.75f);
		ow.playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_CHAIN.value(), SoundSource.HOSTILE, 1.2f, 0.5f);
		ow.sendParticles(ParticleTypes.SQUID_INK, pos.x, pos.y + 1.0, pos.z, 18, 0.5, 0.6, 0.5, 0.08);
		ow.sendParticles(CRIMSON_DUST, pos.x, pos.y + 1.0, pos.z, 18, 0.6, 0.6, 0.6, 0.0);
		p.sendOverlayMessage(Component.literal("Shadowy hands hurl you off the platform!").withColor(0xFF3858).withStyle(st -> st.withBold(true)));
	}

	private static void syncSwipeVisuals(Swipe sw) {
		float progress = sw.age / (float) sw.life;
		// Lunge forward cleanly over first 7 ticks, hold briefly, then shrink back into the dark
		float lunge = progress < 0.30f ? (progress / 0.30f) : 1.0f;
		float fade = progress > 0.65f ? Math.max(0.05f, 1.0f - (progress - 0.65f) / 0.35f) : 1.0f;
		float hs = 1.25f * fade;

		Vec3 dir = sw.dir;
		Vec3 right = new Vec3(-dir.z, 0.0, dir.x);
		float faceYaw = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));

		// Hands sweep from -1.4 blocks behind origin to +0.85 blocks forward
		double fwd = -1.4 + 2.25 * lunge;
		Vec3 center = sw.origin.add(dir.scale(fwd)).add(0.0, 1.05 + 0.18 * lunge, 0.0);
		double side = 0.62 - 0.22 * lunge;

		if (sw.handL != null && !sw.handL.isRemoved()) {
			Vec3 pL = center.subtract(right.scale(side));
			sw.handL.setPos(pL.x, pL.y, pL.z);
			sw.handL.setYRot(faceYaw);
			Quaternionf rotL = new Quaternionf().rotateX((float) Math.toRadians(68f)).rotateZ((float) Math.toRadians(-18f));
			((DisplayAccess) sw.handL).bm$setTransformation(new Transformation(null, rotL, new Vector3f(hs, hs, hs), null));
		}
		if (sw.handR != null && !sw.handR.isRemoved()) {
			Vec3 pR = center.add(right.scale(side));
			sw.handR.setPos(pR.x, pR.y, pR.z);
			sw.handR.setYRot(faceYaw);
			Quaternionf rotR = new Quaternionf().rotateX((float) Math.toRadians(68f)).rotateZ((float) Math.toRadians(18f));
			((DisplayAccess) sw.handR).bm$setTransformation(new Transformation(null, rotR, new Vector3f(hs, hs, hs), null));
		}

		// Trailing chains behind the swiping hands
		for (int i = 0; i < sw.links.size(); i++) {
			Display.ItemDisplay d = sw.links.get(i);
			if (d == null || d.isRemoved()) continue;
			boolean isLeft = (i % 2 == 0);
			int step = (i / 2) + 1;
			Vec3 anchor = center.add(right.scale(isLeft ? -side : side)).subtract(dir.scale(0.85 * step)).add(0.0, -0.35 * step, 0.0);
			d.setPos(anchor.x, anchor.y, anchor.z);
			d.setYRot(faceYaw);
			Quaternionf ql = new Quaternionf().rotateX((float) Math.toRadians(55f));
			float ls = 0.72f * fade;
			((DisplayAccess) d).bm$setTransformation(new Transformation(null, ql, new Vector3f(ls, ls * 1.15f, ls), null));
		}
	}

	// ================================================================ HELPERS
	private static Display.ItemDisplay spawnPart(ServerLevel lv, Vec3 at, String model) {
		Display.ItemDisplay d = EntityTypes.ITEM_DISPLAY.create(lv, EntitySpawnReason.EVENT);
		if (d == null) return null;
		ItemStack st = new ItemStack(Items.PAPER);
		st.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", model));
		d.setItemStack(st);
		d.setItemTransform(ItemDisplayContext.FIXED);
		d.setPos(at.x, at.y, at.z);
		d.addTag(TAG);
		((DisplayAccess) d).bm$setGlide(1);
		((DisplayAccess) d).bm$setInterpolation(2);
		((DisplayAccess) d).bm$setView(2.8f);
		((DisplayAccess) d).bm$setBrightness(new Brightness(15, 15));
		lv.addFreshEntity(d);
		return d;
	}

	private static void discard(Display.ItemDisplay d) {
		if (d != null && !d.isRemoved()) d.discard();
	}

	private static boolean isSolid(ServerLevel lv, BlockPos pos) {
		return !lv.getBlockState(pos).getCollisionShape(lv, pos).isEmpty();
	}

	private static double findGroundY(ServerLevel lv, BlockPos start) {
		int minY = lv.getMinY();
		int x = start.getX(), z = start.getZ();
		BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos(x, start.getY(), z);
		for (int y = start.getY(); y >= Math.max(minY, start.getY() - 96); y--) {
			mp.set(x, y, z);
			if (!lv.getBlockState(mp).getCollisionShape(lv, mp).isEmpty()) {
				return y + 1.0;
			}
		}
		return Math.max(minY, start.getY() - 24);
	}
}
