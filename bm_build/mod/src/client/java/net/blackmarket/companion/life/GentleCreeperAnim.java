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
 * 8.3g: Smooth 60 FPS client-side procedural animator for Sir Sizzle, the Gentleman Creeper (#84).
 * Reads synced CustomData {cr: role (1..5), st: stateBits}:
 *   1 = body  (dapper upright posture, polite bow when greeting/casting, swelling pulse on Supernova!)
 *   2 = head  (curious monocle tilt, polite nod when happy, intense charged focus during combat)
 *   3 = hat   (tall black silk tophat that gracefully tips forward in a gentlemanly bow!)
 *   4 = feet  (jaunty Creeper 4-foot walk trot)
 *   5 = aura  (rotating crackling cyan-gold static halo rings — spins briskly when supercharged!)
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
		boolean ult   = (state & ST_ULT) != 0;

		float hop = sit ? -0.10f
			: ult ? 0.14f + 0.05f * (float) Math.sin(t * 0.65f)
			: happy ? 0.09f * (float) Math.abs(Math.sin(t * 0.36f))
			: walk ? 0.06f * (float) Math.abs(Math.sin(t * 0.42f))
			: 0.015f * (float) Math.sin(t * 0.10f);
		float bow = happy ? 12f * D : (ult ? 14f * D : (atk ? 8f * D : 0f));
		float pulse = ult ? 1.0f + 0.10f * (float) Math.sin(t * 0.85f) : (atk ? 1.05f : 1.0f);

		return switch (role) {
			case 1 -> new Matrix4f() // Body + red bowtie
				.translate(0f, hop, 0f)
				.rotate(new Quaternionf().rotateX(bow).rotateZ(walk ? 5f * D * (float) Math.sin(t * 0.42f) : 0f))
				.scale(pulse, 1.0f, pulse);
			case 2 -> { // Head + golden monocle
				float tilt = happy ? 9f * D * (float) Math.sin(t * 0.32f) : 3.5f * D * (float) Math.sin(t * 0.08f);
				yield new Matrix4f()
					.translate(0f, hop, 0f)
					.rotate(new Quaternionf().rotateX(bow * 1.15f).rotateZ(tilt));
			}
			case 3 -> { // Tall black silk tophat — tips forward politely!
				float tip = happy ? 24f * D * (float) Math.abs(Math.sin(t * 0.32f))
					: ult ? 28f * D : (atk ? 16f * D : 0f);
				float lift = (happy || ult) ? 0.06f * (float) Math.abs(Math.sin(t * 0.32f)) : 0f;
				yield new Matrix4f()
					.translate(0f, hop + lift, 0f)
					.rotate(new Quaternionf().rotateX(bow + tip).rotateZ(happy ? -8f * D : 0f));
			}
			case 4 -> new Matrix4f() // 4-foot spats trot
				.translate(0f, sit ? -0.10f : 0f, 0f)
				.rotate(new Quaternionf().rotateX(walk ? 10f * D * (float) Math.sin(t * 0.42f) : 0f));
			case 5 -> { // Crackling charged lightning halo!
				float spin = t * (ult ? 0.32f : (atk ? 0.20f : 0.055f));
				float sc = ult ? 1.35f : (atk ? 1.15f : 1.0f);
				yield new Matrix4f()
					.translate(0f, hop + 0.04f * (float) Math.sin(t * 0.22f), 0f)
					.rotate(new Quaternionf().rotateY(spin).rotateZ(8f * D * (float) Math.sin(t * 0.14f)))
					.scale(sc, sc, sc);
			}
			default -> null;
		};
	}
}
