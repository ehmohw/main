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
 * 8.3i: Joint-locked 60 FPS procedural animator for Chubby, the Snowman (Mythical #83).
 * Uses shared root * tr * localJoint so parts NEVER separate during idle, dancing, or combat!
 * In Buff combat mode (ST_BUFF), Chubby hunches into a menacing frost-brawler stance with
 * heavy breathing heaves, fierce forward glare, flexed muscular snow-arms, and huge overhead mace slams!
 */
public final class ChubbyAnim {
	private ChubbyAnim() {}

	private static final float D = (float) Math.PI / 180f;

	public static final int ST_SIT   = 1 << 0;
	public static final int ST_WALK  = 1 << 1;
	public static final int ST_ATK   = 1 << 2;
	public static final int ST_HAPPY = 1 << 3;
	public static final int ST_DANCE = 1 << 4;
	public static final int ST_BUFF  = 1 << 5;
	public static final int ST_ULT   = 1 << 6;

	private static final class Ease { int now, from; float at = -1e9f; }
	private static final Map<Integer, Ease> EASE = new HashMap<>();

	public static Display.RenderState wrap(Display d, Display.RenderState rs) {
		if (rs == null || !(d instanceof Display.ItemDisplay id)) return rs;
		ItemStack st = ((ItemDisplayAccess) id).bm$item();
		if (st == null || st.isEmpty()) return rs;
		CustomData cd = st.get(DataComponents.CUSTOM_DATA);
		if (cd == null) return rs;
		var tag = cd.copyTag();
		int role = tag.getIntOr("cb", 0);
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
		float over = ((e.from ^ e.now) & ST_BUFF) != 0 ? 6f : ((e.now & (ST_ATK | ST_ULT)) != 0 ? 3.5f : 8f);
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
		boolean dance = (state & ST_DANCE) != 0;
		boolean buff  = (state & ST_BUFF) != 0;
		boolean ult   = (state & ST_ULT) != 0;

		// 1. Shared whole-body root motion (applied identically to EVERY part so zero parts ever separate!)
		float hop = sit ? -0.08f
			: ult ? 0.30f * (float) Math.abs(Math.sin(t * 0.28f))
			: dance ? 0.14f * (float) Math.abs(Math.sin(t * 0.42f))
			: happy ? 0.11f * (float) Math.abs(Math.sin(t * 0.40f))
			: walk ? (buff ? 0.06f : 0.07f) * (float) Math.abs(Math.sin(t * (buff ? 0.44f : 0.38f)))
			: buff ? 0.025f * (float) Math.sin(t * 0.22f)
			: 0.018f * (float) Math.sin(t * 0.10f);
		float waddle = dance ? 9f * D * (float) Math.sin(t * 0.42f)
			: walk ? (buff ? 5f : 7f) * D * (float) Math.sin(t * 0.38f)
			: buff ? 2.5f * D * (float) Math.sin(t * 0.20f)
			: 1.5f * D * (float) Math.sin(t * 0.09f);
		float lean = ult ? 16f * D : (atk ? 18f * D : (buff ? 11f * D : 0f));
		float buffScale = (buff && role == 1) ? (1.04f + 0.025f * (float) Math.sin(t * 0.26f)) : 1.0f;

		Matrix4f root = new Matrix4f()
			.translate(0f, hop, 0f)
			.rotate(new Quaternionf().rotateX(lean).rotateZ(waddle));

		// 2. Local joint transform around the part's OWN center/pivot (NEVER detaches from body!)
		Matrix4f local = new Matrix4f();
		switch (role) {
			case 1 -> {
				if (buffScale != 1f) local.scale(buffScale, 1.0f, buffScale);
			}
			case 2 -> { // Head — jolly tilt in kind mode, fierce menacing low glare in buff mode!
				float tilt = buff ? 3f * D * (float) Math.sin(t * 0.25f)
					: dance ? -10f * D * (float) Math.sin(t * 0.42f)
					: happy ? 8f * D * (float) Math.sin(t * 0.36f)
					: 2.5f * D * (float) Math.sin(t * 0.08f);
				float nod = ult ? -10f * D : (buff ? 8f * D : 1.5f * D * (float) Math.cos(t * 0.11f));
				local.rotate(new Quaternionf().rotateX(nod).rotateZ(tilt));
			}
			case 3 -> { // Tophat — stays planted on head, cute bounce only during dance/happy!
				float pop = dance ? 0.045f * (float) Math.abs(Math.sin(t * 0.42f - 0.4f)) : 0f;
				float tip = dance ? -12f * D * (float) Math.sin(t * 0.42f - 0.3f) : (buff ? 7f * D : 0f);
				local.translate(0f, pop, 0f).rotate(new Quaternionf().rotateX(tip));
			}
			case 4 -> { // Right arm — waves joyfully, or flexes & slams Star-Mace menacingly in Buff mode!
				float swingX = ult ? -120f * D + 150f * D * (float) Math.abs(Math.sin(t * 0.34f))
					: atk ? -95f * D + 130f * D * (float) Math.abs(Math.sin(t * 0.65f))
					: dance ? -42f * D + 32f * D * (float) Math.sin(t * 0.42f)
					: happy ? -48f * D + 22f * D * (float) Math.sin(t * 0.45f)
					: buff ? -38f * D + 14f * D * (float) Math.sin(t * 0.24f)
					: walk ? 18f * D * (float) Math.sin(t * 0.38f)
					: -6f * D + 4f * D * (float) Math.sin(t * 0.11f);
				float flexZ = buff ? -16f * D : -5f * D;
				float armBulk = buff ? 1.12f : 1.0f;
				local.rotate(new Quaternionf().rotateX(swingX).rotateZ(flexZ)).scale(armBulk, armBulk, armBulk);
			}
			case 5 -> { // Left arm — jazz hands in dance, massive clenched brawler guard in Buff mode!
				float swingX = ult ? -70f * D + 28f * D * (float) Math.sin(t * 0.35f)
					: atk ? -55f * D + 26f * D * (float) Math.cos(t * 0.60f)
					: dance ? -42f * D - 32f * D * (float) Math.sin(t * 0.42f)
					: happy ? -44f * D + 20f * D * (float) Math.cos(t * 0.45f)
					: buff ? -48f * D + 12f * D * (float) Math.cos(t * 0.24f)
					: walk ? -18f * D * (float) Math.sin(t * 0.38f)
					: -6f * D + 4f * D * (float) Math.cos(t * 0.11f);
				float flexZ = buff ? 20f * D : 5f * D;
				float armBulk = buff ? 1.12f : 1.0f;
				local.rotate(new Quaternionf().rotateX(swingX).rotateZ(flexZ)).scale(armBulk, armBulk, armBulk);
			}
			case 6 -> { // Star Staff / Heavy Star-Mace!
				float swingX = ult ? -125f * D + 155f * D * (float) Math.abs(Math.sin(t * 0.34f))
					: atk ? -100f * D + 140f * D * (float) Math.abs(Math.sin(t * 0.65f))
					: dance ? -22f * D + 24f * D * (float) Math.sin(t * 0.42f)
					: buff ? -42f * D + 14f * D * (float) Math.sin(t * 0.24f)
					: -5f * D + 3f * D * (float) Math.sin(t * 0.11f);
				float spinY = dance ? t * 0.22f : 0f;
				float maceBulk = buff ? 1.18f : 1.0f;
				local.rotate(new Quaternionf().rotateX(swingX).rotateY(spinY).rotateZ(buff ? -14f * D : -4f * D))
					.scale(maceBulk, maceBulk, maceBulk);
			}
			default -> {}
		}
		return root.mul(base).mul(local);
	}
}
