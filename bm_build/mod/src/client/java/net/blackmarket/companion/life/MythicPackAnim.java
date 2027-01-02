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
 * 8.3i: Joint-locked 60 FPS client-side procedural animator for the Mythic Pack (#85..#88):
 *   kind 1 = Senor Weevil (tapping boots, twitchy snoot, bouncing sombrero, orbiting fruit aura)
 *   kind 2 = The Bloop    (squishy mantle pulse, 8 waving tentacles, pulsing sonar ring!)
 *   kind 3 = Kitsy        (graceful fox trotting, 4 fanning tails swaying independently, 4 orbiting seasonal foxfire orbs!)
 *   kind 4 = Aurelius-IX  (heavy brass steam-robot stride, piston punches, spinning back cogwheels!)
 *
 * Uses strict root * base * localJoint matrix order so ZERO parts ever separate!
 */
public final class MythicPackAnim {
	private MythicPackAnim() {}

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
		int kind = tag.getIntOr("mpk", 0);
		int role = tag.getIntOr("mpr", 0);
		if (kind <= 0 || role <= 0) return rs;
		int state = tag.getIntOr("st", 0);
		int entId = d.getId();

		var inner = rs.transformation();
		return new Display.RenderState(p -> applyRig(inner.get(p), kind, role, state, entId),
			rs.billboardConstraints(), rs.brightnessOverride(), rs.shadowRadius(), rs.shadowStrength(), rs.glowColorOverride());
	}

	private static Transformation applyRig(Transformation tr, int kind, int role, int state, int id) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) return tr;
		float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		float t = (mc.level.getGameTime() % 100000L) + pt;

		if (EASE.size() > 600) EASE.clear();
		Ease e = EASE.get(id);
		if (e == null) { e = new Ease(); e.now = e.from = state; EASE.put(id, e); }
		if (e.now != state) { e.from = e.now; e.now = state; e.at = t; }
		float over = (e.now & (ST_ATK | ST_ULT)) != 0 ? 4f : 8f;
		float k = (t - e.at) / over;

		Matrix4f m = compose(tr.getMatrix(), kind, role, state, t);
		if (k >= 0f && k < 1f) {
			k = k * k * (3f - 2f * k);
			Matrix4f fromM = compose(tr.getMatrix(), kind, role, e.from, t);
			m = new Matrix4f(new Transformation(fromM).slerp(new Transformation(m), k).getMatrix());
		}
		return new Transformation(m);
	}

	private static Matrix4f compose(org.joml.Matrix4fc base, int kind, int role, int state, float t) {
		boolean sit   = (state & ST_SIT) != 0;
		boolean walk  = (state & ST_WALK) != 0;
		boolean atk   = (state & ST_ATK) != 0;
		boolean happy = (state & ST_HAPPY) != 0;
		boolean ult   = (state & ST_ULT) != 0;

		float hop = sit ? -0.07f
			: ult ? 0.18f * (float) Math.abs(Math.sin(t * 0.36f))
			: happy ? 0.11f * (float) Math.abs(Math.sin(t * 0.44f))
			: walk ? 0.06f * (float) Math.abs(Math.sin(t * 0.42f))
			: (kind == 2 ? 0.07f * (float) Math.sin(t * 0.13f) : 0.02f * (float) Math.sin(t * 0.11f));
		float sway = walk ? 5f * D * (float) Math.sin(t * 0.42f) : 2f * D * (float) Math.sin(t * 0.09f);
		float lean = ult ? 12f * D : (atk ? 10f * D : 0f);

		Matrix4f root = new Matrix4f().translate(0f, hop, 0f).rotate(new Quaternionf().rotateX(lean).rotateZ(sway));
		Matrix4f local = new Matrix4f();

		switch (kind) {
			case 1 -> { // Senor Weevil (1=body, 2=head/snoot, 3=hat, 4=boots, 5=aura)
				switch (role) {
					case 2 -> local.rotate(new Quaternionf().rotateX((atk ? 16f : 4f) * D * (float) Math.sin(t * (atk ? 0.7f : 0.16f))).rotateZ(4f * D * (float) Math.cos(t * 0.11f)));
					case 3 -> local.rotate(new Quaternionf().rotateX((happy ? -14f : 3f) * D * (float) Math.sin(t * 0.36f)));
					case 4 -> local.rotate(new Quaternionf().rotateX((walk || happy ? 14f : 2f) * D * (float) Math.sin(t * 0.55f)));
					case 5 -> local.rotate(new Quaternionf().rotateY(t * (ult ? 0.28f : 0.08f)));
					default -> {}
				}
			}
			case 2 -> { // The Bloop (1=body, 2=head, 3=tents_f, 4=tents_b, 5=sonar ring)
				switch (role) {
					case 1 -> { float sq = 1f + (ult ? 0.12f : 0.045f) * (float) Math.sin(t * (ult ? 0.5f : 0.16f)); local.scale(sq, 2f - sq, sq); }
					case 2 -> local.rotate(new Quaternionf().rotateZ(4f * D * (float) Math.sin(t * 0.14f)));
					case 3 -> local.rotate(new Quaternionf().rotateX((atk ? -24f : 12f) * D * (float) Math.sin(t * (atk ? 0.65f : 0.22f))));
					case 4 -> local.rotate(new Quaternionf().rotateX(14f * D * (float) Math.cos(t * 0.22f)));
					case 5 -> { float sc = (atk || ult) ? (1.15f + 0.35f * (float) Math.abs(Math.sin(t * 0.35f))) : 0.78f; local.rotate(new Quaternionf().rotateY(t * 0.12f)).scale(sc, 1f, sc); }
					default -> {}
				}
			}
			case 3 -> { // Kitsy (1=body, 2=head, 3=tails_l, 4=tails_r, 5=foxfire orbs)
				switch (role) {
					case 2 -> local.rotate(new Quaternionf().rotateZ((happy ? 10f : 4f) * D * (float) Math.sin(t * 0.18f)));
					case 3 -> local.rotate(new Quaternionf().rotateY(16f * D * (float) Math.sin(t * (ult ? 0.45f : 0.18f))).rotateX(6f * D * (float) Math.cos(t * 0.15f)));
					case 4 -> local.rotate(new Quaternionf().rotateY(-16f * D * (float) Math.sin(t * (ult ? 0.45f : 0.18f) + 0.7f)).rotateX(6f * D * (float) Math.sin(t * 0.15f)));
					case 5 -> local.rotate(new Quaternionf().rotateY(t * (ult ? 0.24f : 0.09f)));
					default -> {}
				}
			}
			case 4 -> { // Aurelius-IX Steampunk Robot (1=body, 2=head, 3=armr, 4=arml, 5=gears)
				switch (role) {
					case 2 -> local.rotate(new Quaternionf().rotateY(5f * D * (float) Math.sin(t * 0.10f)));
					case 3 -> local.rotate(new Quaternionf().rotateX(ult ? -90f * D + 115f * D * (float) Math.abs(Math.sin(t * 0.45f)) : atk ? -75f * D + 95f * D * (float) Math.abs(Math.sin(t * 0.65f)) : walk ? 22f * D * (float) Math.sin(t * 0.42f) : -8f * D));
					case 4 -> local.rotate(new Quaternionf().rotateX(atk ? -35f * D : walk ? -22f * D * (float) Math.sin(t * 0.42f) : -12f * D));
					case 5 -> local.rotate(new Quaternionf().rotateZ(t * (ult ? 0.35f : (atk ? 0.22f : 0.08f))));
					default -> {}
				}
			}
			default -> {}
		}
		return root.mul(base).mul(local);
	}
}
