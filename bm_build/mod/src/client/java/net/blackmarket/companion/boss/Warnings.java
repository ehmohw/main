package net.blackmarket.companion.boss;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.List;

/**
 * 3.2l: THE HAZARDS, DRAWN - what the server's Fights sends a modded player: each circle about to burst, each shockwave ring,
 * the Sovereign's sweep as it winds up. The datapack draws only an outline; here each circle FILLS from its centre as its moment
 * comes (when the fill meets the edge, it bursts), a ring shows the band to jump, and the sweep's arc is marked on the floor
 * before the blade comes round. Particles of your own (no one else sees them; the server's are unchanged).
 */
public final class Warnings {
	private Warnings() {}
	record H(int k, double x, double y, double z, double r, double p, float yaw, int rgb, long at) {}
	private static final List<H> NOW = new ArrayList<>();
	private static long tick;

	public static void update(CompoundTag t) {
		NOW.clear();
		for (Tag x : t.getListOrEmpty("h")) {
			if (!(x instanceof CompoundTag c)) continue;
			NOW.add(new H(c.getIntOr("k", 0), c.getDoubleOr("x", 0), c.getDoubleOr("y", 0), c.getDoubleOr("z", 0), c.getDoubleOr("r", 1),
				c.getDoubleOr("p", -1), c.getFloatOr("w", 0), c.getIntOr("c", 0xff0000), tick));
		}
	}

	public static void clear() { NOW.clear(); }

	public static void tick(ClientLevel lv) {
		tick++;
		if (NOW.isEmpty()) return;
		for (H h : NOW) {
			if (tick - h.at > 10) continue;                       // (stale: the server stopped sending it)
			DustParticleOptions edge = new DustParticleOptions(h.rgb, 1.1f), fill = new DustParticleOptions(blend(h.rgb), 0.8f);
			double y = h.y + 0.08;
			switch (h.k) {
				case 0 -> {                                        // a circle: its edge, and the fill growing to meet it
					ring(lv, edge, h.x, y, h.z, h.r, 0, 360, 0.45);
					double p = h.p < 0 ? 0.5 + 0.5 * Math.sin(tick * 0.4) : h.p;
					if (p > 0.05) ring(lv, fill, h.x, y, h.z, h.r * p, 0, 360, 0.6);
					if (h.p >= 0.8) ring(lv, edge, h.x, y + 0.6, h.z, h.r, 0, 360, 0.9);     // (about to burst: a second ring above)
				}
				case 1 -> {                                        // a shockwave ring: the band it's in now, rolling out (r grows by p a tick)
					double r = h.r + h.p * (tick - h.at);
					ring(lv, edge, h.x, y, h.z, r + 0.8, 0, 360, 0.5);
					ring(lv, fill, h.x, y, h.z, Math.max(0, r - 0.8), 0, 360, 0.7);
				}
				case 2 -> {                                        // an arc: its two edges and its rim
					double half = 75, yaw = h.yaw;
					ring(lv, edge, h.x, y, h.z, h.r, yaw - half, yaw + half, 0.45);
					for (double side : new double[] { yaw - half, yaw + half })
						for (double d = 2.5; d <= h.r; d += 0.6) put(lv, edge, h.x, y, h.z, d, side);
					if (tick % 4 == 0) ring(lv, fill, h.x, y, h.z, h.r * 0.6, yaw - half, yaw + half, 0.8);
				}
				default -> {}
			}
		}
	}

	static int blend(int rgb) {
		int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
		return ((r + 255) / 2 << 16) | ((g + 255) / 2 << 8) | ((b + 255) / 2);
	}

	/** points round a circle (or an arc, by yaw in degrees), a step apart */
	static void ring(ClientLevel lv, DustParticleOptions o, double x, double y, double z, double r, double from, double to, double step) {
		if (r < 0.1) { lv.addParticle(o, x, y, z, 0, 0, 0); return; }
		double span = Math.toRadians(to - from), n = Math.max(6, Math.ceil(Math.abs(span) * r / step));
		for (int i = 0; i <= n; i++) put(lv, o, x, y, z, r, from + (to - from) * i / n);
	}

	static void put(ClientLevel lv, DustParticleOptions o, double x, double y, double z, double r, double yawDeg) {
		double a = Math.toRadians(yawDeg);
		lv.addParticle(o, x - Math.sin(a) * r, y, z + Math.cos(a) * r, 0, 0, 0);
	}
}
