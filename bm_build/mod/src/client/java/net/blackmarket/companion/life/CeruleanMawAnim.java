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
 * 8.3i: Joint-locked 60 FPS client-side procedural animator for The Cerulean Maw (Legendary Ghost Ship #80).
 * Uses shared root * tr * localJoint so hull, prow jaw, sails & cannons stay 100% connected!
 * Supports dramatic Anchor Windup/Launch, Broadside Cannon Recoil, and Maw Dash & Swallow Whole chomping!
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
		float over = ((e.from ^ e.now) & ST_SIT) != 0 ? 20f : ((e.now & (ST_ATK | ST_CAST)) != 0 ? 4f : 10f);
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
		boolean sit   = (state & ST_SIT) != 0;
		boolean walk  = (state & ST_WALK) != 0;
		boolean atk   = (state & ST_ATK) != 0;
		boolean happy = (state & ST_HAPPY) != 0;
		boolean cast  = (state & ST_CAST) != 0;

		float heave = sit
			? -0.08f + 0.02f * (float) Math.sin(t * 0.07f)
			: 0.09f * (float) Math.sin(t * 0.11f) + (happy ? 0.07f * (float) Math.abs(Math.sin(t * 0.34f)) : 0f);
		float pitch = sit
			? 1.5f * D * (float) Math.sin(t * 0.06f)
			: (walk ? 5.5f * D : 0f) + (atk ? -7f * D : 0f) + 2.8f * D * (float) Math.sin(t * 0.09f);
		float roll = sit
			? 1.0f * D * (float) Math.cos(t * 0.05f)
			: (cast ? 8.5f * D * (float) Math.sin(t * 0.30f) : 3.6f * D * (float) Math.cos(t * 0.08f));

		if (role == 5) {
			float spin = t * (cast ? 0.18f : sit ? 0.02f : 0.055f);
			float wSc = cast ? 1.28f + 0.08f * (float) Math.sin(t * 0.4f) : sit ? 0.85f : 1.0f;
			return new Matrix4f()
				.translate(0f, heave * 0.35f, 0f)
				.mul(base)
				.rotate(new Quaternionf().rotateY(spin))
				.scale(wSc, 1.0f, wSc);
		}

		Matrix4f root = new Matrix4f()
			.translate(0f, heave, 0f)
			.rotate(new Quaternionf().rotateX(pitch).rotateZ(roll));

		Matrix4f local = new Matrix4f();
		switch (role) {
			case 2 -> { // Living Ice-Jaw Prow — opens WIDE for Swallow Dash & chomps ferociously!
				float openDeg = (atk && cast) ? (26f + 22f * (float) Math.sin(t * 0.82f))
					: atk ? (22f + 20f * (float) Math.sin(t * 0.72f))
					: cast ? (34f + 5f * (float) Math.sin(t * 0.40f))
					: happy ? (12f + 8f * (float) Math.abs(Math.sin(t * 0.38f)))
					: sit ? (3f + 1.5f * (float) Math.sin(t * 0.06f))
					: (7f + 4f * (float) Math.sin(t * 0.12f));
				local.rotate(new Quaternionf().rotateX(openDeg * D));
			}
			case 3 -> {
				float billow = (walk ? 4.5f : 2.2f) * D * (float) Math.sin(t * 0.18f);
				float sScale = 1.0f + (cast ? 0.07f : 0.025f) * (float) Math.sin(t * 0.20f);
				local.rotate(new Quaternionf().rotateX(billow)).scale(sScale, 1.0f, sScale);
			}
			case 4 -> {
				float recoil = (atk || cast) ? 0.08f * (float) Math.abs(Math.sin(t * 0.65f)) : 0f;
				float anchorSwing = atk ? 18f * D * (float) Math.sin(t * 0.55f) : 0f;
				local.rotate(new Quaternionf().rotateY(anchorSwing)).scale(1.0f + recoil, 1.0f, 1.0f);
			}
			default -> {}
		}
		return root.mul(base).mul(local);
	}
}
