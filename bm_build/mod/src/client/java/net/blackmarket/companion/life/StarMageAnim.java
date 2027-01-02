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
 * 8.3i: Joint-locked 60 FPS procedural animator for Lyra, the Starlight Mage (Mythical #81).
 * Uses shared root * tr * localJoint so hood, ponytail, robes, arms & wand NEVER separate!
 * Extra bubbly giggle bounce on ST_HAPPY!
 */
public final class StarMageAnim {
	private StarMageAnim() {}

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
		int role = tag.getIntOr("sm", 0);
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
		float over = ((e.from ^ e.now) & ST_SIT) != 0 ? 16f : ((e.now & (ST_ATK | ST_CAST)) != 0 ? 4f : 8f);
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

		float bob = sit
			? -0.05f + 0.02f * (float) Math.sin(t * 0.08f)
			: (happy ? 0.13f * (float) Math.abs(Math.sin(t * 0.52f)) : 0f)
				+ (cast ? 0.20f + 0.045f * (float) Math.sin(t * 0.24f) : 0.055f * (float) Math.sin(t * 0.13f));
		float lean = walk ? 7f * D : (cast ? -5f * D : 2f * D * (float) Math.sin(t * 0.08f));
		float swayZ = happy ? 5.5f * D * (float) Math.sin(t * 0.52f) : 2.2f * D * (float) Math.sin(t * 0.09f);

		Matrix4f root = new Matrix4f()
			.translate(0f, bob, 0f)
			.rotate(new Quaternionf().rotateX(lean).rotateZ(swayZ));

		Matrix4f local = new Matrix4f();
		switch (role) {
			case 2 -> { // Cute hooded head + ponytail with bubbly giggle bob!
				float tilt = happy ? 10f * D * (float) Math.sin(t * 0.48f)
					: (sit ? 6f * D * (float) Math.sin(t * 0.06f) : 4f * D * (float) Math.sin(t * 0.09f));
				float nod = cast ? -9f * D : (happy ? -7f * D * (float) Math.abs(Math.sin(t * 0.52f)) : 2f * D * (float) Math.sin(t * 0.11f));
				local.rotate(new Quaternionf().rotateX(nod).rotateZ(tilt));
			}
			case 3 -> { // Right arm + Crescent Starlight Wand
				float swingX = cast ? -68f * D + 14f * D * (float) Math.sin(t * 0.52f)
					: atk ? -52f * D + 32f * D * (float) Math.sin(t * 0.72f)
					: happy ? -34f * D + 22f * D * (float) Math.sin(t * 0.52f)
					: walk ? 15f * D * (float) Math.sin(t * 0.35f)
					: -12f * D + 5f * D * (float) Math.sin(t * 0.12f);
				local.rotate(new Quaternionf().rotateX(swingX).rotateZ(cast ? -14f * D : -8f * D));
			}
			case 4 -> { // Left arm
				float swingX = cast ? -48f * D + 12f * D * (float) Math.cos(t * 0.44f)
					: happy ? -30f * D + 18f * D * (float) Math.cos(t * 0.52f)
					: walk ? -15f * D * (float) Math.sin(t * 0.35f)
					: -16f * D + 4f * D * (float) Math.sin(t * 0.11f);
				local.rotate(new Quaternionf().rotateX(swingX).rotateZ(10f * D));
			}
			case 5 -> { // Floating Starlight Grimoire
				float bookBob = 0.07f * (float) Math.sin(t * 0.17f + 1.2f) + (cast ? 0.14f : 0f);
				float spin = cast ? t * 0.18f : 12f * D * (float) Math.sin(t * 0.09f);
				local.translate(0f, bookBob, 0f).rotate(new Quaternionf().rotateY(spin).rotateX(14f * D));
			}
			case 6 -> { // Spinning constellation star halo
				float spinZ = t * (cast ? 0.14f : happy ? 0.10f : 0.032f);
				local.rotate(new Quaternionf().rotateZ(spinZ));
			}
			default -> {}
		}
		return root.mul(base).mul(local);
	}
}
