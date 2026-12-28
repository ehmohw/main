package net.blackmarket.companion.life;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * 4.2c: Drawing & creating animation overhaul for the Gem of Creativity!
 * Spawns a floating pencil prop in front of the Gem that actively traces glowing 3D shapes
 * (heart, star, crown, smile, duck, hat, spiral, flower) using colored dust & sparkle particles.
 * Fires both during idle moments near the player and automatically on drawing-themed chatter!
 */
public final class GemDraw {
	private GemDraw() {}

	private enum Shape { HEART, STAR, CROWN, SMILE, DUCK, HAT, SWIRL, FLOWER }

	private static final class Active {
		final TamableAnimal f;
		final ServerLevel lv;
		final Shape shape;
		final int color;
		final int start;
		final int dur = 68;
		final float yaw;
		final Props.Prop pencil;
		Active(TamableAnimal f, ServerLevel lv, Shape shape, int color, float yaw, Props.Prop pencil) {
			this.f = f; this.lv = lv; this.shape = shape; this.color = color;
			this.start = Life.now; this.yaw = yaw; this.pencil = pencil;
		}
		void discard() { if (pencil != null) pencil.discard(); }
	}

	private static final Map<UUID, Active> ACTIVE = new HashMap<>();
	private static final Map<UUID, Integer> NEXT_IDLE = new HashMap<>();
	private static final int[] PALETTE = { 0x55FFFF, 0xFF77C8, 0xFFE066, 0x7CFF9B, 0xB388FF, 0xFF9E55 };

	static void stopping() {
		ACTIVE.values().forEach(Active::discard);
		ACTIVE.clear();
		NEXT_IDLE.clear();
	}

	/** Automatically trigger a drawing animation when the Gem's chatter mentions creating/drawing something! */
	public static void onChatter(TamableAnimal f, String text) {
		if (f == null || text == null || f.isRemoved() || !(f.level() instanceof ServerLevel lv)) return;
		if (!(Roster.of(f) instanceof Roster.F rf) || !rf.key.equals("gem")) return;
		String lo = text.toLowerCase(java.util.Locale.ROOT);
		if (!lo.contains("draw") && !lo.contains("sketch") && !lo.contains("doodl") && !lo.contains("paint")
			&& !lo.contains("scribbl") && !lo.contains("picture") && !lo.contains("sparkl")) return;
		Shape sh = lo.contains("duck") ? Shape.DUCK
			: lo.contains("hat") ? Shape.HAT
			: lo.contains("crown") ? Shape.CROWN
			: lo.contains("heart") || lo.contains("<3") ? Shape.HEART
			: lo.contains("star") || lo.contains("sparkl") ? Shape.STAR
			: lo.contains("smil") || lo.contains(":)") || lo.contains(":d") ? Shape.SMILE
			: lo.contains("flower") ? Shape.FLOWER
			: null;
		start(f, lv, sh);
	}

	static void start(TamableAnimal f, ServerLevel lv, Shape chosen) {
		Active prev = ACTIVE.remove(f.getUUID());
		if (prev != null) prev.discard();
		Shape shape = chosen != null ? chosen : Shape.values()[Rooms.rnd(Shape.values().length)];
		int col = PALETTE[Rooms.rnd(PALETTE.length)];
		float yaw = f.yBodyRot;
		Vec3 p0 = canvasPoint(f, yaw, 0f, shape);
		Props.Prop pencil = Seat.prop(lv, p0, yaw, Props.stack("bm:capshun_pencil"));
		if (pencil != null) {
			pencil.landed = true;
			Seat.turn(pencil.e, new Quaternionf().rotateX((float) Math.toRadians(35)).rotateZ((float) Math.toRadians(-30)), 0.55f, 0);
		}
		ACTIVE.put(f.getUUID(), new Active(f, lv, shape, col, yaw, pencil));
		NEXT_IDLE.put(f.getUUID(), Life.now + 760 + Rooms.rnd(640));
		if (Life.STATES.get(f) instanceof Life.S st && st.lying == 0) {
			Life.gesture(f, "scribble", 74, -1);
			Life.face(f, st.r, "happy", 80);
		}
		Life.at(f, "playsound minecraft:item.brush.brushing.generic neutral @a[distance=..10] ~ ~0.9 ~ 0.35 1.4");
	}

	static void tick() {
		// Spontaneous idle drawings when standing near the player
		if (Life.now % 20 == 7) {
			for (Life.S st : Life.STATES.values()) {
				TamableAnimal f = st.f;
				if (f == null || f.isRemoved() || !f.isAlive() || st.lying != 0 || !st.r.key.equals("gem")) continue;
				if (ACTIVE.containsKey(f.getUUID()) || f.getTarget() != null || !(f.level() instanceof ServerLevel lv)) continue;
				int next = NEXT_IDLE.getOrDefault(f.getUUID(), 0);
				if (next == 0) { NEXT_IDLE.put(f.getUUID(), Life.now + 400 + Rooms.rnd(400)); continue; }
				if (Life.now < next) continue;
				if (lv.getNearestPlayer(f, 12) instanceof ServerPlayer) start(f, lv, null);
				else NEXT_IDLE.put(f.getUUID(), Life.now + 300);
			}
		}
		if (ACTIVE.isEmpty()) return;
		Iterator<Map.Entry<UUID, Active>> it = ACTIVE.entrySet().iterator();
		while (it.hasNext()) {
			Active a = it.next().getValue();
			if (a.f.isRemoved() || !a.f.isAlive() || a.f.level() != a.lv) { a.discard(); it.remove(); continue; }
			int el = Life.now - a.start;
			if (el < 0 || el >= a.dur) {
				// Finishing flourish sparkle burst!
				Vec3 c = canvasCenter(a.f, a.yaw);
				a.lv.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 8, 0.22, 0.22, 0.12, 0.02);
				Life.at(a.f, "playsound minecraft:block.amethyst_block.chime neutral @a[distance=..12] ~ ~1 ~ 0.45 1.5");
				a.discard();
				it.remove();
				continue;
			}
			// Trace smoothly during first 52 ticks, admire during final 16 ticks
			if (el <= 52) {
				float u = el / 52f;
				Vec3 pt = canvasPoint(a.f, a.yaw, u, a.shape);
				DustParticleOptions dust = new DustParticleOptions(a.color, 0.85f);
				a.lv.sendParticles(dust, pt.x, pt.y, pt.z, 2, 0.015, 0.015, 0.015, 0.0);
				if (a.pencil != null && a.pencil.e != null && !a.pencil.e.isRemoved()) {
					a.pencil.e.snapTo(pt.add(0.06, 0.11, 0.0), a.yaw + (float) Math.sin(el * 0.6) * 8f, 0);
					Seat.turn(a.pencil.e, new Quaternionf().rotateX((float) Math.toRadians(35 + 10 * Math.sin(el * 0.5))).rotateZ((float) Math.toRadians(-30)), 0.55f, 1);
				}
				if (el % 12 == 0) Life.at(a.f, "playsound minecraft:item.brush.brushing.generic neutral @a[distance=..8] ~ ~0.9 ~ 0.22 1.65");
			} else if (el == 56) {
				// Quick shimmer outline re-draw of the completed sketch
				DustParticleOptions dust = new DustParticleOptions(0xFFFFFF, 0.65f);
				for (int i = 0; i < 14; i++) {
					Vec3 pt = canvasPoint(a.f, a.yaw, i / 14f, a.shape);
					a.lv.sendParticles(dust, pt.x, pt.y, pt.z, 1, 0.0, 0.0, 0.0, 0.0);
				}
			}
		}
	}

	private static Vec3 canvasCenter(TamableAnimal f, float yaw) {
		return f.position().add(Seat.turned(new Vector3f(0f, 1.08f, 0.72f), yaw));
	}

	private static Vec3 canvasPoint(TamableAnimal f, float yaw, float u, Shape shape) {
		float t = u * (float) (Math.PI * 2.0);
		float x, y;
		switch (shape) {
			case HEART -> {
				float s = 0.019f;
				x = s * (16f * (float) Math.pow(Math.sin(t), 3));
				y = s * (13f * (float) Math.cos(t) - 5f * (float) Math.cos(2 * t) - 2f * (float) Math.cos(3 * t) - (float) Math.cos(4 * t));
			}
			case STAR -> {
				float r = (Math.floorMod((int) (u * 10), 2) == 0 ? 0.34f : 0.14f);
				float ang = t - (float) (Math.PI / 2);
				float nextR = (Math.floorMod((int) (u * 10) + 1, 2) == 0 ? 0.34f : 0.14f);
				float nextAng = ((int) (u * 10) + 1) / 10f * (float) (Math.PI * 2) - (float) (Math.PI / 2);
				float baseAng = ((int) (u * 10)) / 10f * (float) (Math.PI * 2) - (float) (Math.PI / 2);
				float seg = (u * 10f) - (int) (u * 10f);
				x = (float) (Math.cos(baseAng) * r * (1 - seg) + Math.cos(nextAng) * nextR * seg);
				y = (float) (Math.sin(baseAng) * r * (1 - seg) + Math.sin(nextAng) * nextR * seg);
			}
			case CROWN -> {
				float[][] pts = { { -0.32f, -0.14f }, { -0.36f, 0.18f }, { -0.16f, 0.02f }, { 0f, 0.24f }, { 0.16f, 0.02f }, { 0.36f, 0.18f }, { 0.32f, -0.14f }, { -0.32f, -0.14f } };
				float pos = u * (pts.length - 1);
				int i = Math.min(pts.length - 2, (int) pos);
				float seg = pos - i;
				x = pts[i][0] * (1 - seg) + pts[i + 1][0] * seg;
				y = pts[i][1] * (1 - seg) + pts[i + 1][1] * seg;
			}
			case SMILE -> {
				if (u < 0.65f) {
					float a = u / 0.65f * (float) (Math.PI * 2);
					x = 0.28f * (float) Math.cos(a); y = 0.28f * (float) Math.sin(a);
				} else if (u < 0.72f) { x = -0.10f; y = 0.09f; }
				else if (u < 0.79f) { x = 0.10f; y = 0.09f; }
				else {
					float a = (u - 0.79f) / 0.21f * (float) Math.PI;
					x = -0.15f * (float) Math.cos(a); y = -0.06f - 0.10f * (float) Math.sin(a);
				}
			}
			case DUCK -> {
				float[][] pts = { { -0.26f, -0.08f }, { -0.18f, -0.18f }, { 0.14f, -0.18f }, { 0.22f, -0.02f }, { 0.18f, 0.14f }, { 0.28f, 0.16f }, { 0.16f, 0.22f }, { 0.04f, 0.20f }, { -0.02f, 0.04f }, { -0.22f, 0.04f }, { -0.26f, -0.08f } };
				float pos = u * (pts.length - 1);
				int i = Math.min(pts.length - 2, (int) pos);
				float seg = pos - i;
				x = pts[i][0] * (1 - seg) + pts[i + 1][0] * seg;
				y = pts[i][1] * (1 - seg) + pts[i + 1][1] * seg;
			}
			case HAT -> {
				float[][] pts = { { -0.34f, -0.10f }, { 0.34f, -0.10f }, { 0.18f, -0.10f }, { 0.16f, 0.24f }, { -0.16f, 0.24f }, { -0.18f, -0.10f }, { -0.34f, -0.10f } };
				float pos = u * (pts.length - 1);
				int i = Math.min(pts.length - 2, (int) pos);
				float seg = pos - i;
				x = pts[i][0] * (1 - seg) + pts[i + 1][0] * seg;
				y = pts[i][1] * (1 - seg) + pts[i + 1][1] * seg;
			}
			case FLOWER -> {
				float r = 0.20f + 0.13f * (float) Math.cos(5f * t);
				x = r * (float) Math.cos(t); y = r * (float) Math.sin(t);
			}
			default -> { // SWIRL
				float r = 0.04f + 0.30f * u;
				x = r * (float) Math.cos(t * 2.2f); y = r * (float) Math.sin(t * 2.2f);
			}
		}
		return canvasCenter(f, yaw).add(Seat.turned(new Vector3f(x, y, 0f), yaw));
	}
}
