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
 * 8.3b: Smooth 60 FPS client-side procedural animator for Lyra, the Starlight Mage (Mythical #81).
 * Reads synced CustomData {sm: role (1..6), st: stateBits}:
 *   1 = body  (graceful floaty hover, leans slightly forward when gliding, gentle tuck when seated)
 *   2 = head  (cute head-bob, playful curious tilt, happy pet nod, upward gaze when casting Starfall)
 *   3 = armr  (Crescent Starlight Wand sways gently, flicks briskly on Starlight Bolt, raises high on Cast!)
 *   4 = arml  (graceful left hand conducting her floating Grimoire)
 *   5 = book  (floating open Starlight Grimoire orbiting & bobbing beside her, spins up during spells!)
 *   6 = halo  (constellation star ring smoothly spinning behind her oversized starry hood!)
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

		float bob = sit
			? -0.06f + 0.025f * (float) Math.sin(t * 0.08f)
			: (happy ? 0.14f * (float) Math.abs(Math.sin(t * 0.42f)) : 0f)
				+ (cast ? 0.22f + 0.05f * (float) Math.sin(t * 0.24f) : 0.06f * (float) Math.sin(t * 0.13f));
		float lean = walk ? 8f * D : (cast ? -6f * D : 2f * D * (float) Math.sin(t * 0.08f));

		return switch (role) {
			case 1 -> new Matrix4f()
				.translate(0f, bob, 0f)
				.rotate(new Quaternionf().rotateX(lean).rotateZ(2.5f * D * (float) Math.sin(t * 0.09f)));
			case 2 -> { // Cute hooded head with playful tilt!
				float tilt = happy ? 11f * D * (float) Math.sin(t * 0.36f)
					: (sit ? 7f * D * (float) Math.sin(t * 0.06f) : 4.5f * D * (float) Math.sin(t * 0.08f));
				float nod = cast ? -10f * D : (happy ? -6f * D * (float) Math.abs(Math.sin(t * 0.42f)) : 2.5f * D * (float) Math.sin(t * 0.11f));
				yield new Matrix4f()
					.translate(0f, bob, 0f)
					.rotate(new Quaternionf().rotateX(nod).rotateZ(tilt));
			}
			case 3 -> { // Right arm + Crescent Starlight Wand!
				float swingX = cast ? -72f * D + 14f * D * (float) Math.sin(t * 0.52f)
					: atk ? -55f * D + 34f * D * (float) Math.sin(t * 0.72f)
					: happy ? -38f * D + 22f * D * (float) Math.sin(t * 0.46f)
					: walk ? 16f * D * (float) Math.sin(t * 0.35f)
					: -14f * D + 6f * D * (float) Math.sin(t * 0.12f);
				float swayZ = cast ? -18f * D : -10f * D + 4f * D * (float) Math.cos(t * 0.10f);
				yield new Matrix4f()
					.translate(0f, bob, 0f)
					.rotate(new Quaternionf().rotateX(swingX).rotateZ(swayZ));
			}
			case 4 -> { // Left arm conducting her Grimoire
				float swingX = cast ? -52f * D + 12f * D * (float) Math.cos(t * 0.44f)
					: happy ? -32f * D + 18f * D * (float) Math.cos(t * 0.46f)
					: walk ? -16f * D * (float) Math.sin(t * 0.35f)
					: -20f * D + 5f * D * (float) Math.sin(t * 0.11f);
				yield new Matrix4f()
					.translate(0f, bob, 0f)
					.rotate(new Quaternionf().rotateX(swingX).rotateZ(12f * D));
			}
			case 5 -> { // Floating open Starlight Grimoire!
				float bookBob = bob + 0.08f * (float) Math.sin(t * 0.17f + 1.2f) + (cast ? 0.16f : 0f);
				float spin = cast ? t * 0.18f : 12f * D * (float) Math.sin(t * 0.09f);
				float pitch = cast ? 18f * D : 14f * D + 5f * D * (float) Math.cos(t * 0.12f);
				yield new Matrix4f()
					.translate(0f, bookBob, 0f)
					.rotate(new Quaternionf().rotateY(spin).rotateX(pitch));
			}
			case 6 -> { // Spinning constellation star halo behind her hood!
				float spinZ = t * (cast ? 0.14f : happy ? 0.09f : 0.032f);
				yield new Matrix4f()
					.translate(0f, bob, 0f)
					.rotate(new Quaternionf().rotateZ(spinZ));
			}
			default -> null;
		};
	}
}
