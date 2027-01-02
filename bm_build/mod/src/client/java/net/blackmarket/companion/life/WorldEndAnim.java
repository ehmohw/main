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
 * 8.1a: Smooth 60 FPS client-side procedural animator for World's End ("The End" / "Mr. End").
 * Reads synced CustomData {we: role (1..7), st: stateBits} directly from the ItemDisplay's ItemStack.
 *
 * Roles:
 *   1 = body   (mythic floating cuirass + pendulum cloak)
 *   2 = head   (hooded clock-visor crown helm)
 *   3 = halo   (astronomical clockwork halo — ticks forward in Divine/Twilight, BACKWARD in Dreadful!)
 *   4 = wingr  (right seraphic-clockwork wing — flaps gracefully, folds into mantle when sitting)
 *   5 = wingl  (left seraphic-clockwork wing)
 *   6 = armr   (right arm + Pendulum Chrono-Scythe — sweeping cleave on ST_ATK)
 *   7 = arml   (left arm + levitating Astral Hourglass — rises & spins on ST_CAST / ST_HAPPY)
 */
public final class WorldEndAnim {
	private WorldEndAnim() {}

	private static final float D = (float) Math.PI / 180f;

	// Synced state bitmask (must match WorldEnd.java)
	public static final int ST_SIT      = 1 << 0;
	public static final int ST_WALK     = 1 << 1;
	public static final int ST_ATK      = 1 << 2;
	public static final int ST_HAPPY    = 1 << 3;
	public static final int ST_DREAD    = 1 << 4;
	public static final int ST_TWILIGHT = 1 << 5;
	public static final int ST_CAST     = 1 << 6;

	private static final class Ease { int now, from; float at = -1e9f; }
	private static final Map<Integer, Ease> EASE = new HashMap<>();

	public static Display.RenderState wrap(Display d, Display.RenderState rs) {
		if (rs == null || !(d instanceof Display.ItemDisplay id)) return rs;
		ItemStack st = ((ItemDisplayAccess) id).bm$item();
		if (st == null || st.isEmpty()) return rs;
		CustomData cd = st.get(DataComponents.CUSTOM_DATA);
		if (cd == null) return rs;
		var tag = cd.copyTag();
		int role = tag.getIntOr("we", 0);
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
		float over = ((e.from ^ e.now) & ST_SIT) != 0 ? 28f : ((e.now & (ST_ATK | ST_CAST)) != 0 ? 4f : 12f);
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
		boolean sit   = (state & ST_SIT) != 0;
		boolean walk  = (state & ST_WALK) != 0;
		boolean atk   = (state & ST_ATK) != 0;
		boolean happy = (state & ST_HAPPY) != 0;
		boolean dread = (state & ST_DREAD) != 0;
		boolean cast  = (state & ST_CAST) != 0;

		// Serene mythological hover bob (slower & lower when sitting in lotus meditation)
		float hover = sit
			? -0.14f + 0.03f * (float) Math.sin(t * 0.08f)
			: 0.09f * (float) Math.sin(t * 0.10f) + (happy ? 0.06f * (float) Math.abs(Math.sin(t * 0.28f)) : 0f);
		float leanX = walk ? 10f * D : sit ? 4f * D : (dread ? 5f * D : 0f);
		float swayZ = dread
			? (float) Math.sin(t * 0.17f) * 2.6f * D + ((int) (t * 0.4f) % 29 == 0 ? 4.5f * D : 0f)
			: (float) Math.sin(t * 0.065f) * 1.8f * D;

		return switch (role) {
			case 1 -> { // Body
				yield new Matrix4f()
					.translate(0f, hover, 0f)
					.rotate(new Quaternionf().rotateX(leanX).rotateZ(swayZ));
			}
			case 2 -> { // Head — slow observant tilt, ticks slightly in Dreadful
				float nod = sit ? 8f * D : (happy ? (float) Math.sin(t * 0.35f) * 7f * D : (float) Math.sin(t * 0.07f) * 3f * D);
				float tilt = dread
					? (float) Math.sin(t * 0.13f) * 6.5f * D
					: (float) Math.sin(t * 0.05f) * 3.5f * D;
				yield new Matrix4f()
					.translate(0f, hover, 0f)
					.rotate(new Quaternionf().rotateX(leanX * 0.5f + nod).rotateZ(swayZ + tilt));
			}
			case 3 -> { // Astronomical Clockwork Halo — rotates smoothly forward (or BACKWARD in Dreadful!)
				float speed = cast ? 0.14f : (sit ? 0.018f : 0.036f);
				float dir = dread ? -1f : 1f;
				// Subtle mechanical escapement step feel blended with smooth motion
				float angle = dir * (t * speed + 0.05f * (float) Math.sin(t * 0.32f));
				float sc = cast ? 1.16f + 0.06f * (float) Math.sin(t * 0.45f) : (sit ? 0.92f : 1.0f);
				yield new Matrix4f()
					.translate(0f, hover + (sit ? 0.04f : 0.08f), 0f)
					.rotate(new Quaternionf().rotateZ(angle))
					.scale(sc, sc, sc);
			}
			case 4, 5 -> { // Wings (4 = right on -X, 5 = left on +X)
				float side = role == 4 ? -1f : 1f;
				float flap;
				float foldY;
				if (sit) {
					// Folded gracefully backward behind the shoulders during meditation (zero body clipping)
					flap = 3f * D * (float) Math.sin(t * 0.07f);
					foldY = side * 26f * D;
				} else if (atk || cast) {
					flap = (18f + 14f * (float) Math.sin(t * 0.42f)) * D;
					foldY = side * 8f * D;
				} else {
					float rate = walk ? 0.22f : (dread ? 0.15f : 0.10f);
					float amp = walk ? 12f : 8f;
					flap = (6f + amp * (float) Math.sin(t * rate)) * D;
					foldY = side * (12f * D + 5f * D * (float) Math.cos(t * rate));
				}
				yield new Matrix4f()
					.translate(0f, hover, 0f)
					.rotate(new Quaternionf().rotateY(foldY).rotateZ(side * flap));
			}
			case 6 -> { // Right arm + Pendulum Chrono-Scythe (8.2d: angled outward away from face/body with wide exterior combat cleave)
				float swingX;
				float swingY = 0f;
				float swingZ;
				if (atk) {
					float wave = (float) Math.sin(t * 0.55f);
					swingX = (-42f + 78f * wave) * D;
					swingY = (-14f - 22f * wave) * D;
					swingZ = 18f * D;
				} else if (sit) {
					swingX = -8f * D;
					swingZ = 8f * D;
				} else if (cast) {
					swingX = -38f * D + 8f * D * (float) Math.sin(t * 0.35f);
					swingZ = 20f * D;
				} else {
					swingX = (walk ? -12f : -4f) * D + 4.5f * D * (float) Math.sin(t * 0.12f);
					swingZ = 10f * D + 2.5f * D * (float) Math.cos(t * 0.09f);
				}
				yield new Matrix4f()
					.translate(0f, hover, 0f)
					.rotate(new Quaternionf().rotateY(swingY).rotateX(swingX).rotateZ(swingZ));
			}
			case 7 -> { // Left arm + Refined Lantern Astral Hourglass (8.2u: graceful lift/tilt without twisting the shoulder 360°)
				float liftX = cast
					? -36f * D + 6f * D * (float) Math.sin(t * 0.35f)
					: sit ? -18f * D : happy ? -28f * D + 8f * D * (float) Math.sin(t * 0.32f) : -8f * D + 4f * D * (float) Math.sin(t * 0.10f);
				float tiltZ = (cast || happy) ? (-10f * D + 6f * D * (float) Math.cos(t * 0.25f)) : (-6f * D + 2.5f * D * (float) Math.cos(t * 0.08f));
				yield new Matrix4f()
					.translate(0f, hover + (cast ? 0.08f : 0f), 0f)
					.rotate(new Quaternionf().rotateX(liftX).rotateZ(tiltZ));
			}
			default -> null;
		};
	}
}
