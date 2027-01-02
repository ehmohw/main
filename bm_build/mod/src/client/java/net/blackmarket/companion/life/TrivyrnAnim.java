package net.blackmarket.companion.life;

import com.mojang.math.Transformation;
import net.blackmarket.companion.mixin.ItemDisplayAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Display;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/**
 * 8.3i: Subtle 60 FPS client-side living-dragon polish for Trivyrn's ItemDisplay parts (tw_*):
 *  - Independent three-headed dragon sway & alert micro-nods for Squall (center), Cinder (right), and Hush (left)
 *  - Smooth serpentine tail-tip undulation (tail1 -> tail2 -> tail3)
 *  - Gentle living wing breath on inner & outer wings (strictly local pivot so wing joints NEVER separate!)
 */
public final class TrivyrnAnim {
	private TrivyrnAnim() {}

	private static final float D = (float) Math.PI / 180f;

	public static Display.RenderState wrap(Display d, Display.RenderState rs) {
		if (rs == null || !(d instanceof Display.ItemDisplay id)) return rs;
		ItemStack st = ((ItemDisplayAccess) id).bm$item();
		if (st == null || st.isEmpty()) return rs;
		Identifier model = st.get(DataComponents.ITEM_MODEL);
		if (model == null || !"bm".equals(model.getNamespace())) return rs;
		String p = model.getPath();
		if (!p.startsWith("tw_")) return rs;
		String role = p.substring(3);
		// Strip palette suffixes if any (e.g. shiny / classic / etc.)
		int us = role.indexOf('_');
		if (us > 0 && !role.startsWith("fx_")) role = role.substring(0, us);

		int kind = classify(role);
		if (kind == 0) return rs;
		final int k = kind;
		final int entId = d.getId();
		var inner = rs.transformation();
		return new Display.RenderState(prog -> apply(inner.get(prog), k, entId),
			rs.billboardConstraints(), rs.brightnessOverride(), rs.shadowRadius(), rs.shadowStrength(), rs.glowColorOverride());
	}

	private static int classify(String role) {
		return switch (role) {
			case "hs", "js" -> 1;   // Center head (Squall)
			case "hc", "jc" -> 2;   // Right head (Cinder)
			case "hh", "jh" -> 3;   // Left head (Hush)
			case "n2s", "n2c", "n2h" -> 4; // Upper necks
			case "tail1" -> 5;
			case "tail2" -> 6;
			case "tail3" -> 7;
			case "wr", "wr2" -> 8;  // Right wing
			case "wl", "wl2" -> 9;  // Left wing
			default -> 0;
		};
	}

	private static Transformation apply(Transformation tr, int kind, int entId) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) return tr;
		float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		float t = (mc.level.getGameTime() % 100000L) + pt;
		float ph = (entId & 7) * 0.35f;

		Quaternionf q = new Quaternionf();
		switch (kind) {
			case 1 -> q.rotateY(4.5f * D * (float) Math.sin(t * 0.08f + ph))
				.rotateX(3.0f * D * (float) Math.cos(t * 0.11f));
			case 2 -> q.rotateY(6.0f * D * (float) Math.sin(t * 0.095f + 1.9f))
				.rotateZ(3.5f * D * (float) Math.sin(t * 0.075f + 0.7f));
			case 3 -> q.rotateY(5.5f * D * (float) Math.cos(t * 0.085f + 3.4f))
				.rotateZ(-3.5f * D * (float) Math.cos(t * 0.07f + 1.2f));
			case 4 -> q.rotateX(2.5f * D * (float) Math.sin(t * 0.09f + ph));
			case 5 -> q.rotateY(4.0f * D * (float) Math.sin(t * 0.10f));
			case 6 -> q.rotateY(6.5f * D * (float) Math.sin(t * 0.10f - 0.8f));
			case 7 -> q.rotateY(9.5f * D * (float) Math.sin(t * 0.10f - 1.6f));
			case 8 -> q.rotateZ(2.6f * D * (float) Math.sin(t * 0.08f));
			case 9 -> q.rotateZ(-2.6f * D * (float) Math.sin(t * 0.08f));
			default -> { return tr; }
		}
		// Multiply in local part space (tr * R_local) so the part pivots cleanly around its own joint without ever detaching!
		Matrix4f m = new Matrix4f(tr.getMatrix()).rotate(q);
		return new Transformation(m);
	}
}
