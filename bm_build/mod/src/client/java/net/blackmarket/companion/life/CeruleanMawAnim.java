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
 * 8.3a: Smooth 60 FPS client-side procedural animator for The Cerulean Maw (Legendary Ghost Ship #80).
 * Reads synced CustomData {maw: role (1..5), st: stateBits} from each ItemDisplay's ItemStack:
 *   1 = hull    (nautical ocean heave & roll, settles calmly when anchored/sitting)
 *   2 = jaw     (living articulated ice-fang lower jaw — breathes gently, swings WIDE OPEN & CHOMPS on ST_ATK!)
 *   3 = sails   (billows & leans with ghostly wind, surges forward when moving/casting)
 *   4 = cannons (rolls with hull, recoils outward during Broadside Volley)
 *   5 = wake    (swirling frozen sea-spray ring rotating smoothly under the keel!)
 */
public final class CeruleanMawAnim {
	private CeruleanMawAnim() {}

	private static final float D = (float) Math.PI / 180f;

	public static final int ST_SIT   = 1 << 0;
	public static final int ST_WALK  = 1 << 1;
	public static final int ST_ATK   = 1 << 2;
	public static final int ST_HAPPY = 1 << 3;
	public static final int ST_CAST  = 1 << 4;

	private static final class Ease { int now, from; float at = -1e9f; }
	private static final Map<Integer, Ease> EASE = new HashMap<>();

	public static Display.RenderState wrap(Display d, Display.RenderState rs) {
		if (rs == null || !(d instanceof Display.ItemDisplay id)) return rs;
		ItemStack st = ((ItemDisplayAccess) id).bm$item();
		if (st == null || st.isEmpty()) return rs;
		CustomData cd = st.get(DataComponents.CUSTOM_DATA);
		if (cd == null) return rs;
		var tag = cd.copyTag();
		int role = tag.getIntOr("maw", 0);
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
		float over = ((e.from ^ e.now) & ST_SIT) != 0 ? 22f : ((e.now & (ST_ATK | ST_CAST)) != 0 ? 4f : 10f);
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
		boolean cast  = (state & ST_CAST) != 0;

		// Nautical ocean-swell heave, pitch, and gentle gunwale roll
		float heave = sit
			? -0.10f + 0.025f * (float) Math.sin(t * 0.07f)
			: 0.11f * (float) Math.sin(t * 0.11f) + (happy ? 0.08f * (float) Math.abs(Math.sin(t * 0.34f)) : 0f);
		float pitch = sit
			? 1.5f * D * (float) Math.sin(t * 0.06f)
			: (walk ? 6.5f * D : 0f) + (atk ? -8f * D : 0f) + 3.2f * D * (float) Math.sin(t * 0.09f);
		float roll = sit
			? 1.2f * D * (float) Math.cos(t * 0.05f)
			: (cast ? 9.5f * D * (float) Math.sin(t * 0.28f) : 4.2f * D * (float) Math.cos(t * 0.08f));

		return switch (role) {
			case 1 -> new Matrix4f()
				.translate(0f, heave, 0f)
				.rotate(new Quaternionf().rotateX(pitch).rotateZ(roll));
			case 2 -> { // Living Ice-Jaw Prow — swings WIDE OPEN & SNAPS SHUT on ST_ATK!
				float openDeg;
				if (atk) {
					float wave = (float) Math.sin(t * 0.72f);
					openDeg = 20f + 22f * wave; // rapid ferocious chomp!
				} else if (happy) {
					openDeg = 12f + 10f * (float) Math.abs(Math.sin(t * 0.38f));
				} else if (cast) {
					openDeg = 32f + 5f * (float) Math.sin(t * 0.40f);
				} else if (sit) {
					openDeg = 3f + 2f * (float) Math.sin(t * 0.06f);
				} else {
					openDeg = 7f + 4.5f * (float) Math.sin(t * 0.12f);
				}
				// Positive X rotation drops the -Z (forward) jaw downward in FIXED space!
				yield new Matrix4f()
					.translate(0f, heave, 0f)
					.rotate(new Quaternionf().rotateX(pitch + openDeg * D).rotateZ(roll));
			}
			case 3 -> { // Tattered Billowing Sails
				float billow = (walk ? 5f : 2.5f) * D * (float) Math.sin(t * 0.18f);
				float sScale = 1.0f + (cast ? 0.07f : 0.025f) * (float) Math.sin(t * 0.20f);
				yield new Matrix4f()
					.translate(0f, heave, 0f)
					.rotate(new Quaternionf().rotateX(pitch + billow).rotateZ(roll * 1.15f))
					.scale(sScale, 1.0f, sScale);
			}
			case 4 -> { // Broadside Cannons & Anchor Chains
				float recoil = (atk || cast) ? 0.07f * (float) Math.abs(Math.sin(t * 0.65f)) : 0f;
				yield new Matrix4f()
					.translate(0f, heave, 0f)
					.rotate(new Quaternionf().rotateX(pitch).rotateZ(roll))
					.scale(1.0f + recoil, 1.0f, 1.0f);
			}
			case 5 -> { // Swirling Frozen Sea-Spray Wake beneath keel
				float spin = t * (cast ? 0.16f : sit ? 0.02f : 0.055f);
				float wSc = cast ? 1.28f + 0.08f * (float) Math.sin(t * 0.4f) : sit ? 0.85f : 1.0f;
				yield new Matrix4f()
					.translate(0f, heave * 0.4f, 0f)
					.rotate(new Quaternionf().rotateY(spin))
					.scale(wSc, 1.0f, wSc);
			}
			default -> null;
		};
	}
}
