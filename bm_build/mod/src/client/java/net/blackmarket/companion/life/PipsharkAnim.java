package net.blackmarket.companion.life;

import com.mojang.math.Transformation;
import net.blackmarket.companion.mixin.ItemDisplayAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Display;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.HashMap;
import java.util.Map;

/**
 * 8.3i: Joint-locked 60 FPS procedural animator for Chomping Pipshark (Mythical #82).
 * Uses shared root * tr * localJoint so head, body, tail, and fins stay 100% connected!
 * In School Leviathan mode (ST_SCHOOL), coils aggressively with predatory forward pitch,
 * snapping abyssal jaws, rapid tail-whip propulsion, and a tight swirling vortex of school fish!
 */
public final class PipsharkAnim {
	private PipsharkAnim() {}

	private static final float D = (float) Math.PI / 180f;

	public static final int ST_SIT    = 1 << 0;
	public static final int ST_WALK   = 1 << 1;
	public static final int ST_ATK    = 1 << 2;
	public static final int ST_HAPPY  = 1 << 3;
	public static final int ST_SCHOOL = 1 << 4;
	public static final int ST_ULT    = 1 << 5;

	private static final class Ease { int now, from; float at = -1e9f; }
	private static final Map<Integer, Ease> EASE = new HashMap<>();

	public static Display.RenderState wrap(Display d, Display.RenderState rs) {
		if (rs == null || !(d instanceof Display.ItemDisplay id)) return rs;
		ItemStack st = ((ItemDisplayAccess) id).bm$item();
		if (st == null || st.isEmpty()) return rs;
		CustomData cd = st.get(DataComponents.CUSTOM_DATA);
		if (cd == null) return rs;
		var tag = cd.copyTag();
		int role = tag.getIntOr("ps", 0);
		if (role <= 0) return rs;
		int state = tag.getIntOr("st", 0);
		int entId = d.getId();

		var inner = rs.transformation();
		return new Display.RenderState(p -> applyRig(inner.get(p), role, state, entId),
			rs.billboardConstraints(), rs.brightnessOverride(), rs.shadowRadius(), rs.shadowStrength(), rs.glowColorOverride());
	}

	private static Transformation applyRig(Transformation tr, int role, int state, int id) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) return tr;
		float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		float t = (mc.level.getGameTime() % 100000L) + pt;

		if (EASE.size() > 400) EASE.clear();
		Ease e = EASE.get(id);
		if (e == null) { e = new Ease(); e.now = e.from = state; EASE.put(id, e); }
		if (e.now != state) { e.from = e.now; e.now = state; e.at = t; }
		float over = ((e.from ^ e.now) & ST_SCHOOL) != 0 ? 8f : ((e.now & (ST_ATK | ST_ULT)) != 0 ? 3.5f : 8f);
		float k = (t - e.at) / over;

		Matrix4f m = compose(tr.getMatrix(), role, state, t);
		if (k >= 0f && k < 1f) {
			k = k * k * (3f - 2f * k);
			Matrix4f fromM = compose(tr.getMatrix(), role, e.from, t);
			m = new Matrix4f(new Transformation(fromM).slerp(new Transformation(m), k).getMatrix());
		}
		return new Transformation(m);
	}

	private static Matrix4f compose(org.joml.Matrix4fc base, int role, int state, float t) {
		boolean sit    = (state & ST_SIT) != 0;
		boolean walk   = (state & ST_WALK) != 0;
		boolean atk    = (state & ST_ATK) != 0;
		boolean happy  = (state & ST_HAPPY) != 0;
		boolean school = (state & ST_SCHOOL) != 0;
		boolean ult    = (state & ST_ULT) != 0;

		float swimSpd = ult ? 0.58f : (atk ? 0.52f : (school ? 0.36f : (walk ? 0.32f : 0.14f)));
		float bob = sit
			? -0.04f + 0.025f * (float) Math.sin(t * 0.09f)
			: (happy ? 0.13f * (float) Math.abs(Math.sin(t * 0.44f)) : 0f)
				+ (ult ? 0.24f * (float) Math.sin(t * 0.28f) : (school ? 0.09f : 0.055f) * (float) Math.sin(t * 0.14f));
		float swayYaw = (school ? 5.5f : 6.5f) * D * (float) Math.sin(t * swimSpd);
		float pitch = ult ? -16f * D * (float) Math.sin(t * 0.26f)
			: atk ? 10f * D
			: school ? 7f * D + 2.5f * D * (float) Math.cos(t * 0.24f)
			: (walk ? 4.5f * D : 0f);
		float roll = (school ? 5f : 3f) * D * (float) Math.sin(t * swimSpd * 0.65f);

		// Shared aquatic root transform — keeps body, head, tail & fins 100% unified!
		Matrix4f root = new Matrix4f()
			.translate(0f, bob, 0f)
			.rotate(new Quaternionf().rotateY(swayYaw).rotateX(pitch).rotateZ(roll));

		if (role == 5 || role == 6) {
			// Orbiting minnow buddies (Solo) / swirling menacing abyssal fish vortex (School)
			float dir = role == 5 ? 1f : -1f;
			float ang = dir * t * (ult ? 0.28f : (school ? 0.19f : 0.09f)) + (role == 6 ? 2.4f : 0f);
			float rad = school ? 0.18f : 0.09f;
			float ox = (float) Math.cos(ang) * rad;
			float oy = (float) Math.sin(ang * 1.7f) * (school ? 0.14f : 0.06f);
			float oz = (float) Math.sin(ang) * rad;
			return new Matrix4f()
				.translate(ox, bob + oy, oz)
				.mul(base)
				.rotate(new Quaternionf().rotateY(-ang + 14f * D * (float) Math.sin(t * 0.3f)));
		}

		// Local joint rotation around each part's OWN pivot!
		Matrix4f local = new Matrix4f();
		switch (role) {
			case 1 -> {
				if (school) {
					float swell = 1.04f + 0.03f * (float) Math.sin(t * 0.32f);
					local.scale(swell, swell, 1.0f);
				}
			}
			case 2 -> { // Head — cute curious tilt in Solo, ferocious snapping jaw lunge in School!
				float chomp = atk ? -14f * D + 26f * D * (float) Math.abs(Math.sin(t * 0.72f))
					: (ult ? -18f * D + 18f * D * (float) Math.sin(t * 0.52f)
					: (school ? -6f * D + 7f * D * (float) Math.sin(t * 0.34f) : 0f));
				float tilt = happy ? 11f * D * (float) Math.sin(t * 0.42f) : (school ? 0f : 2.5f * D * (float) Math.cos(t * 0.12f));
				local.rotate(new Quaternionf().rotateX(chomp).rotateZ(tilt));
			}
			case 3 -> { // Tail — brisk local propulsion wag!
				float wagAmp = ult ? 32f : (atk ? 28f : (school ? 22f : (walk ? 18f : (happy ? 22f : 11f))));
				float wag = wagAmp * D * (float) Math.sin(t * swimSpd * 1.45f - 0.8f);
				local.rotate(new Quaternionf().rotateY(wag));
			}
			case 4 -> { // Pectoral & dorsal fins — graceful paddle / fierce predator sweep!
				float flap = (school ? 14f : (happy ? 15f : (walk ? 10f : 6f))) * D * (float) Math.sin(t * swimSpd * 0.95f + 0.5f);
				local.rotate(new Quaternionf().rotateX(flap));
			}
			default -> {}
		}
		return root.mul(base).mul(local);
	}
}
