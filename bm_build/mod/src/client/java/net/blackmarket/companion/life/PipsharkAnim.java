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
 * 8.3e: Smooth 60 FPS client-side procedural animator for Chomping Pipshark (Mythical #82).
 * Reads synced CustomData {ps: role (1..6), st: stateBits}:
 *   1 = body   (fluid aquatic swim-bob, slight roll on turn, dramatic breach tilt on ultimate!)
 *   2 = head   (cute nose bob in Solo; ferocious snapping jaw chomp in School Leviathan form!)
 *   3 = tail   (brisk figure-eight shark tail wag — fast propulsion when swimming or attacking!)
 *   4 = fins   (graceful pectoral fin paddle in Solo; mighty gliding sweep in School form!)
 *   5 = flankl (left orbiting minnow buddy in Solo / swirling vortex of glowing school fish in School!)
 *   6 = flankr (right orbiting minnow buddy in Solo / counter-swirling school vortex in School!)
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
		float over = ((e.from ^ e.now) & ST_SCHOOL) != 0 ? 10f : ((e.now & (ST_ATK | ST_ULT)) != 0 ? 4f : 8f);
		float k = (t - e.at) / over;
		Matrix4f to = pose(role, state, t);
		if (to == null) return tr;
		if (k >= 0f && k < 1f) {
			k = k * k * (3f - 2f * k);
			Matrix4f from = pose(role, e.from, t);
			if (from != null) {
				to = new Matrix4f(new Transformation(from).slerp(new Transformation(to), k).getMatrix());
			}
		}
		return new Transformation(to.mul(tr.getMatrix()));
	}

	private static Matrix4f pose(int role, int state, float t) {
		boolean sit    = (state & ST_SIT) != 0;
		boolean walk   = (state & ST_WALK) != 0;
		boolean atk    = (state & ST_ATK) != 0;
		boolean happy  = (state & ST_HAPPY) != 0;
		boolean school = (state & ST_SCHOOL) != 0;
		boolean ult    = (state & ST_ULT) != 0;

		float swimSpd = ult ? 0.55f : (atk ? 0.48f : (walk ? 0.34f : 0.16f));
		float bob = sit
			? -0.05f + 0.03f * (float) Math.sin(t * 0.09f)
			: (happy ? 0.16f * (float) Math.abs(Math.sin(t * 0.46f)) : 0f)
				+ (ult ? 0.28f * (float) Math.sin(t * 0.28f) : (school ? 0.11f : 0.07f) * (float) Math.sin(t * 0.14f));
		float swayYaw = (school ? 6f : 9f) * D * (float) Math.sin(t * swimSpd);
		float pitch = ult ? -16f * D * (float) Math.sin(t * 0.26f) : (walk ? 6f * D : 0f);

		return switch (role) {
			case 1 -> new Matrix4f() // Body
				.translate(0f, bob, 0f)
				.rotate(new Quaternionf().rotateY(swayYaw).rotateX(pitch).rotateZ(4f * D * (float) Math.sin(t * swimSpd * 0.6f)));
			case 2 -> { // Head (cute curious tilt in Solo; fierce chomping snap in School!)
				float chomp = atk ? -14f * D + 22f * D * (float) Math.abs(Math.sin(t * 0.68f))
					: (ult ? -18f * D + 14f * D * (float) Math.sin(t * 0.50f) : 0f);
				float tilt = happy ? 14f * D * (float) Math.sin(t * 0.44f) : 3f * D * (float) Math.cos(t * 0.12f);
				yield new Matrix4f()
					.translate(0f, bob, 0f)
					.rotate(new Quaternionf().rotateY(-swayYaw * 0.4f).rotateX(pitch + chomp).rotateZ(tilt));
			}
			case 3 -> { // Tail (snappy propulsion wag!)
				float wagAmp = ult ? 34f : (atk ? 30f : (walk ? 24f : (happy ? 28f : 14f)));
				float wag = wagAmp * D * (float) Math.sin(t * swimSpd * 1.45f - 0.8f);
				yield new Matrix4f()
					.translate(0f, bob, 0f)
					.rotate(new Quaternionf().rotateY(wag).rotateX(pitch * 0.5f));
			}
			case 4 -> { // Pectoral & dorsal fins
				float flap = (happy ? 18f : (walk ? 12f : 7f)) * D * (float) Math.sin(t * swimSpd * 0.9f + 0.5f);
				yield new Matrix4f()
					.translate(0f, bob, 0f)
					.rotate(new Quaternionf().rotateY(swayYaw * 0.6f).rotateX(pitch + flap));
			}
			case 5 -> { // Left orbiting minnow / swirling school fish vortex
				float ang = t * (ult ? 0.24f : (school ? 0.14f : 0.09f));
				float rad = school ? 0.22f : 0.10f;
				float ox = (float) Math.cos(ang) * rad;
				float oy = bob + (float) Math.sin(ang * 1.7f) * (school ? 0.18f : 0.08f);
				float oz = (float) Math.sin(ang) * rad;
				yield new Matrix4f()
					.translate(ox, oy, oz)
					.rotate(new Quaternionf().rotateY(-ang + 15f * D * (float) Math.sin(t * 0.3f)));
			}
			case 6 -> { // Right counter-orbiting minnow / swirling school fish vortex
				float ang = -t * (ult ? 0.24f : (school ? 0.14f : 0.09f)) + 2.4f;
				float rad = school ? 0.22f : 0.10f;
				float ox = (float) Math.cos(ang) * rad;
				float oy = bob + (float) Math.cos(ang * 1.5f) * (school ? 0.18f : 0.08f);
				float oz = (float) Math.sin(ang) * rad;
				yield new Matrix4f()
					.translate(ox, oy, oz)
					.rotate(new Quaternionf().rotateY(-ang - 15f * D * (float) Math.cos(t * 0.3f)));
			}
			default -> null;
		};
	}
}
