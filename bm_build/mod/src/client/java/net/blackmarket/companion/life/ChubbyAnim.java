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
 * 8.3e: Smooth 60 FPS client-side procedural animator for Chubby, the Snowman (Mythical #83).
 * Reads synced CustomData {cb: role (1..6), st: stateBits}:
 *   1 = body  (goofy bouncy waddle, joyful hip-wiggle dance jig, powerful forward lunge in Buff combat!)
 *   2 = head  (jolly head-bob, ecstatic dance nod, fierce battle glare when buffed up!)
 *   3 = hat   (tall black mistletoe tophat that tips & bounces playfully during dances!)
 *   4 = armr  (cheerful wave / dance swing in Kind form; HUGE muscular biceps flex & heavy mace smash in Buff form!)
 *   5 = arml  (happy jazz-hand dance swing in Kind form; muscular snow-arm power-flex & guard in Buff form!)
 *   6 = staff (large glowing Star Staff twirling joyfully when dancing; swung aggressively like a heavy Star-Mace in combat!)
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
		float over = ((e.from ^ e.now) & ST_BUFF) != 0 ? 7f : ((e.now & (ST_ATK | ST_ULT)) != 0 ? 3.5f : 8f);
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
		boolean dance = (state & ST_DANCE) != 0;
		boolean buff  = (state & ST_BUFF) != 0;
		boolean ult   = (state & ST_ULT) != 0;

		float hop = sit ? -0.10f
			: ult ? 0.36f * (float) Math.abs(Math.sin(t * 0.25f))
			: dance ? 0.16f * (float) Math.abs(Math.sin(t * 0.42f))
			: happy ? 0.13f * (float) Math.abs(Math.sin(t * 0.40f))
			: walk ? 0.08f * (float) Math.abs(Math.sin(t * 0.38f))
			: 0.025f * (float) Math.sin(t * 0.11f);
		float waddle = dance ? 12f * D * (float) Math.sin(t * 0.42f)
			: walk ? 8f * D * (float) Math.sin(t * 0.38f)
			: 2f * D * (float) Math.sin(t * 0.09f);
		float lean = ult ? 14f * D : (atk ? 16f * D : (buff ? 6f * D : 0f));

		return switch (role) {
			case 1 -> new Matrix4f() // Plump snowman body
				.translate(0f, hop, 0f)
				.rotate(new Quaternionf().rotateX(lean).rotateZ(waddle));
			case 2 -> { // Head
				float tilt = dance ? -14f * D * (float) Math.sin(t * 0.42f) : (happy ? 10f * D * (float) Math.sin(t * 0.36f) : 3f * D * (float) Math.sin(t * 0.08f));
				float nod = ult ? -12f * D : (buff ? 5f * D : 2f * D * (float) Math.cos(t * 0.12f));
				yield new Matrix4f()
					.translate(0f, hop, 0f)
					.rotate(new Quaternionf().rotateX(nod).rotateZ(tilt));
			}
			case 3 -> { // Tall black mistletoe tophat (extra playful bounce during dances!)
				float hatPop = dance ? hop + 0.08f * (float) Math.abs(Math.sin(t * 0.42f - 0.5f)) : hop;
				float hatTip = dance ? -18f * D * (float) Math.sin(t * 0.42f - 0.3f) : (happy ? -10f * D : 0f);
				yield new Matrix4f()
					.translate(0f, hatPop, 0f)
					.rotate(new Quaternionf().rotateX(hatTip).rotateZ(waddle * 1.2f));
			}
			case 4 -> { // Right arm (waves happily / swings HUGE muscular arm for Star-Mace smash!)
				float swingX = ult ? -115f * D + 145f * D * (float) Math.abs(Math.sin(t * 0.32f))
					: atk ? -85f * D + 115f * D * (float) Math.abs(Math.sin(t * 0.62f))
					: dance ? -48f * D + 36f * D * (float) Math.sin(t * 0.42f)
					: happy ? -55f * D + 24f * D * (float) Math.sin(t * 0.45f)
					: buff ? -28f * D + 12f * D * (float) Math.sin(t * 0.22f)
					: walk ? 22f * D * (float) Math.sin(t * 0.38f)
					: -10f * D + 5f * D * (float) Math.sin(t * 0.12f);
				float flexZ = buff ? -18f * D : -8f * D;
				yield new Matrix4f()
					.translate(0f, hop, 0f)
					.rotate(new Quaternionf().rotateX(swingX).rotateZ(flexZ));
			}
			case 5 -> { // Left arm (jazz-hands dance / muscular snow-bicep power flex!)
				float swingX = ult ? -75f * D + 30f * D * (float) Math.sin(t * 0.35f)
					: atk ? -48f * D + 28f * D * (float) Math.cos(t * 0.58f)
					: dance ? -48f * D - 36f * D * (float) Math.sin(t * 0.42f)
					: happy ? -50f * D + 22f * D * (float) Math.cos(t * 0.45f)
					: buff ? -36f * D + 10f * D * (float) Math.cos(t * 0.22f)
					: walk ? -22f * D * (float) Math.sin(t * 0.38f)
					: -8f * D + 5f * D * (float) Math.cos(t * 0.12f);
				float flexZ = buff ? 22f * D : 8f * D;
				yield new Matrix4f()
					.translate(0f, hop, 0f)
					.rotate(new Quaternionf().rotateX(swingX).rotateZ(flexZ));
			}
			case 6 -> { // Large Glowing Star Staff / Heavy Star-Mace!
				float swingX = ult ? -125f * D + 155f * D * (float) Math.abs(Math.sin(t * 0.32f))
					: atk ? -95f * D + 135f * D * (float) Math.abs(Math.sin(t * 0.62f))
					: dance ? -25f * D + 26f * D * (float) Math.sin(t * 0.42f)
					: buff ? -35f * D + 12f * D * (float) Math.sin(t * 0.22f)
					: -6f * D + 4f * D * (float) Math.sin(t * 0.12f);
				float spinY = dance ? t * 0.22f : 0f;
				yield new Matrix4f()
					.translate(0f, hop, 0f)
					.rotate(new Quaternionf().rotateX(swingX).rotateY(spinY).rotateZ(buff ? -14f * D : -6f * D));
			}
			default -> null;
		};
	}
}
