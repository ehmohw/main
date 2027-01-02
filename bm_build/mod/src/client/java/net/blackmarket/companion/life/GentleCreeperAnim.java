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
 * 8.3i: Joint-locked 60 FPS procedural animator for Sir Sizzle, the Gentleman Creeper (#84).
 * Uses shared root * tr * localJoint so hat, monocled head, body, bowtie & feet stay 100% connected!
 */
public final class GentleCreeperAnim {
	private GentleCreeperAnim() {}

	private static final float D = (float) Math.PI / 180f;

	public static final int ST_SIT   = 1 << 0;
	public static final int ST_WALK  = 1 << 1;
	public static final int ST_ATK   = 1 << 2;
	public static final int ST_HAPPY = 1 << 3;
	public static final int ST_ULT   = 1 << 4;

	private static final class Ease { int now, from; float at = -1e9f; }
	private static final Map<Integer, Ease> EASE = new HashMap<>();

	public static Display.RenderState wrap(Display d, Display.RenderState rs) {
		if (rs == null || !(d instanceof Display.ItemDisplay id)) return rs;
		ItemStack st = ((ItemDisplayAccess) id).bm$item();
		if (st == null || st.isEmpty()) return rs;
		CustomData cd = st.get(DataComponents.CUSTOM_DATA);
		if (cd == null) return rs;
		var tag = cd.copyTag();
		int role = tag.getIntOr("cr", 0);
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
		float over = (e.now & (ST_ATK | ST_ULT)) != 0 ? 4f : 8f;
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
		boolean ult   = (state & ST_ULT) != 0;

		float hop = sit ? -0.08f
			: ult ? 0.12f + 0.04f * (float) Math.sin(t * 0.65f)
			: happy ? 0.08f * (float) Math.abs(Math.sin(t * 0.36f))
			: walk ? 0.05f * (float) Math.abs(Math.sin(t * 0.42f))
			: 0.015f * (float) Math.sin(t * 0.10f);
		float bow = happy ? 10f * D : (ult ? 12f * D : (atk ? 7f * D : 0f));
		float swayZ = walk ? 4.5f * D * (float) Math.sin(t * 0.42f) : 0f;

		Matrix4f root = new Matrix4f()
			.translate(0f, hop, 0f)
			.rotate(new Quaternionf().rotateX(bow).rotateZ(swayZ));

		Matrix4f local = new Matrix4f();
		switch (role) {
			case 1 -> {
				float pulse = ult ? 1.0f + 0.09f * (float) Math.sin(t * 0.85f) : (atk ? 1.04f : 1.0f);
				if (pulse != 1f) local.scale(pulse, 1.0f, pulse);
			}
			case 2 -> {
				float tilt = happy ? 8f * D * (float) Math.sin(t * 0.32f) : 3f * D * (float) Math.sin(t * 0.08f);
				local.rotate(new Quaternionf().rotateZ(tilt));
			}
			case 3 -> {
				float tip = happy ? 20f * D * (float) Math.abs(Math.sin(t * 0.32f)) : (ult ? 22f * D : (atk ? 12f * D : 0f));
				float lift = (happy || ult) ? 0.045f * (float) Math.abs(Math.sin(t * 0.32f)) : 0f;
				local.translate(0f, lift, 0f).rotate(new Quaternionf().rotateX(tip));
			}
			case 4 -> local.rotate(new Quaternionf().rotateX(walk ? 10f * D * (float) Math.sin(t * 0.42f) : 0f));
			case 5 -> {
				float spin = t * (ult ? 0.32f : (atk ? 0.20f : 0.055f));
				float sc = ult ? 1.32f : (atk ? 1.14f : 1.0f);
				local.rotate(new Quaternionf().rotateY(spin).rotateZ(7f * D * (float) Math.sin(t * 0.14f))).scale(sc, sc, sc);
			}
			default -> {}
		}
		return root.mul(base).mul(local);
	}
}
