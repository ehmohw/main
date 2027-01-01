package net.blackmarket.companion.life;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;

/**
 * 8.2r: Client-side atmospheric fog tint & subtle perimeter HUD vignette for Dread Shadow and Elite Vorn duels.
 * - Non-conflicting: yields cleanly to Darkness/Blindness mob effects, water/lava/powder-snow fog, and never widens tighter fog.
 * - Dynamic distance attenuation: smoothly eases down if you sprint away to heal, and right back in when you re-engage.
 * - Guaranteed cleanup: clears on explicit server packet, disconnect, dimension change, or 2.5s heartbeat timeout.
 */
public final class DuelAmbienceClient {
	private DuelAmbienceClient() {}

	private static boolean active;
	private static boolean isVorn;
	private static int accentCol = 0xD01838;
	private static boolean phase2;
	private static float dist = 16f;
	private static long lastHeardMs;
	private static ResourceKey<Level> lastDim;

	private static float strength;     // smoothed 0..1 overall ambience intensity
	private static float pulse;        // decaying 0..1 brief telegraph pulse
	private static float victoryWash;  // decaying 0..1 clean pale clearing flash on victory

	public static void told(CompoundTag t) {
		boolean on = t.getBooleanOr("on", false);
		if (!on) {
			active = false;
			if (t.getBooleanOr("v", false) && strength > 0.1f) {
				victoryWash = 0.85f;
			}
			return;
		}
		active = true;
		isVorn = "vorn".equals(t.getStringOr("k", "shadow"));
		accentCol = t.getIntOr("c", isVorn ? 0x5CFF70 : 0xD01838);
		phase2 = t.getBooleanOr("p2", false);
		dist = t.getFloatOr("d", 16f);
		float pl = t.getFloatOr("pl", 0f);
		if (pl > pulse) pulse = Math.min(1f, pl);
		lastHeardMs = System.currentTimeMillis();
		Minecraft mc = Minecraft.getInstance();
		if (mc.level != null) lastDim = mc.level.dimension();
	}

	public static void clear() {
		active = false;
		phase2 = false;
		strength = 0f;
		pulse = 0f;
		victoryWash = 0f;
		lastHeardMs = 0L;
		lastDim = null;
	}

	/** Called each client tick (20Hz) from BMCompanionClient. */
	public static void tick(Minecraft mc) {
		if (mc.level == null || mc.player == null) {
			if (strength > 0f || active) clear();
			return;
		}
		// Dimension change -> instant clean reset
		if (lastDim != null && !lastDim.equals(mc.level.dimension())) {
			clear();
			return;
		}
		// 2.5s heartbeat failsafe -> guarantees zero stuck ambience even if a clear packet was missed
		long now = System.currentTimeMillis();
		if (active && !mc.isPaused() && now - lastHeardMs > 2500L) {
			active = false;
		}

		float target = 0f;
		if (active) {
			// Full strength within 30 blocks; eases smoothly down to 0.25 if sprinting out to 58 blocks to heal
			float distFactor = dist <= 30f ? 1f : Math.clamp(1f - (dist - 30f) / 36f, 0.22f, 1f);
			target = distFactor;
		}
		// Smooth ease in (~1.4s), slightly faster ease out (~0.9s) when fight ends
		float rate = target > strength ? 0.045f : 0.075f;
		strength = Mth.lerp(rate, strength, target);
		if (strength < 0.004f && target == 0f) strength = 0f;

		if (pulse > 0f) pulse = Math.max(0f, pulse - 0.045f);
		if (victoryWash > 0f) victoryWash = Math.max(0f, victoryWash - 0.032f);
	}

	private static boolean blockedByOtherDarkness(Minecraft mc) {
		if (mc.player == null) return true;
		return mc.player.hasEffect(MobEffects.DARKNESS) || mc.player.hasEffect(MobEffects.BLINDNESS);
	}

	/** Non-conflicting fog tint & gentle horizon tightening (called from DuelFogMixin). */
	public static void applyFog(FogData fog, Camera camera, ClientLevel level) {
		if (fog == null || camera == null) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || camera.getFogType() != FogType.NONE) return;
		if (strength <= 0.005f && victoryWash <= 0.005f) return;

		// Victory clearing wash: briefly brightens/clears horizon smoothly back to sky
		if (victoryWash > 0.005f && !active) {
			float w = victoryWash * 0.25f;
			fog.color.x = Mth.lerp(w, fog.color.x, isVorn ? 0.72f : 0.88f);
			fog.color.y = Mth.lerp(w, fog.color.y, isVorn ? 0.85f : 0.86f);
			fog.color.z = Mth.lerp(w, fog.color.z, isVorn ? 0.90f : 0.78f);
			return;
		}

		// Never conflict with Dread Night Darkness, Warden Darkness, or Blindness
		if (blockedByOtherDarkness(mc)) return;

		float s = strength;
		float tr, tg, tb, blend;
		if (!isVorn) {
			// Deep charcoal-crimson umbral horizon
			tr = 0.09f;
			tg = 0.022f;
			tb = 0.042f;
			blend = s * (phase2 ? 0.48f : 0.34f);
		} else {
			// Deep alien slate subtly tinted by the active Elite's color
			float cr = ((accentCol >> 16) & 0xFF) / 255f;
			float cg = ((accentCol >> 8) & 0xFF) / 255f;
			float cb = (accentCol & 0xFF) / 255f;
			tr = 0.05f + cr * 0.14f;
			tg = 0.06f + cg * 0.14f;
			tb = 0.08f + cb * 0.14f;
			blend = s * (phase2 ? 0.40f : 0.28f);
		}
		fog.color.x = Mth.lerp(blend, fog.color.x, tr);
		fog.color.y = Mth.lerp(blend, fog.color.y, tg);
		fog.color.z = Mth.lerp(blend, fog.color.z, tb);

		// Gently pull far horizon in (never closer than 50-72 blocks so the boss & terrain stay crisp, and never widens tighter fog!)
		float desiredEnd = isVorn ? (phase2 ? 62f : 82f) : (phase2 ? 52f : 70f);
		float lerpedEnd = Mth.lerp(s, fog.environmentalEnd, desiredEnd);
		if (lerpedEnd < fog.environmentalEnd) {
			fog.environmentalEnd = lerpedEnd;
			fog.environmentalStart = Math.min(fog.environmentalStart, Math.max(8f, lerpedEnd * 0.22f));
		}
		if (lerpedEnd < fog.skyEnd) {
			fog.skyEnd = Mth.lerp(s * 0.65f, fog.skyEnd, desiredEnd);
		}
	}

	/** Subtle, non-distracting screen-edge vignette & Phase 2 Vorn outer-rim scanline (center 74% completely untouched). */
	public static void draw(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) return;
		if (strength <= 0.005f || blockedByOtherDarkness(mc)) return;

		int w = g.guiWidth();
		int h = g.guiHeight();
		if (w <= 0 || h <= 0) return;

		float time = (System.currentTimeMillis() % 60000L) / 1000f;
		float breath = 0.88f + 0.12f * Mth.sin(time * (phase2 ? 3.2f : 1.8f));

		float maxAlpha;
		int rgb;
		if (!isVorn) {
			rgb = 0x360510;
			maxAlpha = strength * ((phase2 ? 0.26f : 0.18f) * breath + pulse * 0.10f);
		} else {
			// Darkened Elite accent color so it never washes out the screen
			int r = (((accentCol >> 16) & 0xFF) * 35) / 100;
			int gr = (((accentCol >> 8) & 0xFF) * 35) / 100;
			int b = ((accentCol & 0xFF) * 35) / 100;
			rgb = (r << 16) | (gr << 8) | b;
			maxAlpha = strength * ((phase2 ? 0.20f : 0.13f) * breath + pulse * 0.08f);
		}
		maxAlpha = Math.clamp(maxAlpha, 0f, 0.36f);

		// Draw 6 soft concentric edge bands covering only the outer ~13% perimeter
		int bands = 6;
		int edgeX = Math.max(12, (int) (w * 0.12f));
		int edgeY = Math.max(10, (int) (h * 0.13f));
		for (int i = 0; i < bands; i++) {
			float f0 = i / (float) bands;
			float f1 = (i + 1) / (float) bands;
			float falloff = (1f - f0) * (1f - f0);
			int alpha = Math.round(maxAlpha * falloff * 255f);
			if (alpha <= 1) continue;
			int col = (alpha << 24) | rgb;

			int x0 = Math.round(edgeX * f0), x1 = Math.round(edgeX * f1);
			int y0 = Math.round(edgeY * f0), y1 = Math.round(edgeY * f1);
			// Top & bottom strips (full width between side strips)
			g.fill(x0, y0, w - x0, y1, col);
			g.fill(x0, h - y1, w - x0, h - y0, col);
			// Left & right strips (between top & bottom inner bounds)
			g.fill(x0, y1, x1, h - y1, col);
			g.fill(w - x1, y1, w - x0, h - y1, col);
		}

		// Elite Vorn Phase 2 / pulse: occasional faint 1px translucent outer-edge scanline glint (non-intrusive)
		if (isVorn && (phase2 || pulse > 0.15f)) {
			float scanPhase = (time * 0.55f) % 1f;
			int sy = (int) (scanPhase * h);
			int sa = Math.round(strength * (phase2 ? 22f : 16f) * (1f + pulse * 0.5f));
			if (sa > 2) {
				int scanCol = (Math.min(48, sa) << 24) | (accentCol & 0xFFFFFF);
				int margin = Math.max(18, w / 8);
				// Only along left and right outer margins so the crosshair/center view is 100% clean
				g.fill(0, sy, margin, sy + 1, scanCol);
				g.fill(w - margin, sy, w, sy + 1, scanCol);
			}
		}
	}
}
