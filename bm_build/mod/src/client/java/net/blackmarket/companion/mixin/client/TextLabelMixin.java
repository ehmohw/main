package net.blackmarket.companion.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.DisplayRenderer;
import net.minecraft.client.renderer.entity.state.TextDisplayEntityRenderState;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Display;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 3.2j: READABLE LABELS. The pack hangs a lot of floating text - names, prices, "Right-click" hints, signs - much of it small,
 * and with no backing behind it, pale text is lost against the sky, water or a lit wall. With the mod:
 *  - a label with little or no backing (and no shadow of its own) gets a soft dark outline (as glow-ink signs have), so it reads against anything;
 *  - a label that turns to face you (never one fixed to a wall) never shrinks below a readable size: within reading distance
 *    it grows as you step back - up to nearly twice its size - instead of fading into a blur.
 * The text, its colours and its backing are the pack's own; without the mod, labels are as they always were.
 */
@Mixin(DisplayRenderer.TextDisplayRenderer.class)
public abstract class TextLabelMixin {
	@Unique private static final float MIN_PX = 7f, MAX_GROW = 1.8f, READ_DIST = 32f;
	@Unique private static boolean bm$outline;

	@Inject(method = "submitInner(Lnet/minecraft/client/renderer/entity/state/TextDisplayEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;IF)V", at = @At("HEAD"))
	private void bm$readable(TextDisplayEntityRenderState s, PoseStack ps, SubmitNodeCollector out, int light, float pt, CallbackInfo ci) {
		bm$outline = false;
		if (s.textRenderState == null) return;
		int bg = s.textRenderState.backgroundColor().get(s.interpolationProgress);
		boolean defaultBg = (s.textRenderState.flags() & Display.TextDisplay.FLAG_USE_DEFAULT_BACKGROUND) != 0;
		bm$outline = !defaultBg && (bg >>> 24) < 0x60;
		if (s.renderState == null || s.renderState.billboardConstraints() == Display.BillboardConstraints.FIXED) return;
		Matrix4f m = ps.last().pose();
		Vector3f at = m.getTranslation(new Vector3f());
		float dist = at.length();
		if (dist < 1f || dist > READ_DIST) return;
		Minecraft mc = Minecraft.getInstance();
		float glyph = 9 * 0.025f * m.getColumn(1, new Vector3f()).length();             // (a line's height, in blocks)
		double fov = Math.toRadians(mc.options.fov().get());
		float px = (float) (mc.getWindow().getHeight() / 2.0 / Math.tan(fov / 2)) * glyph / dist;
		if (px <= 0 || px >= MIN_PX) return;
		float f = Math.min(MAX_GROW, MIN_PX / px);
		ps.scale(f, f, f);
	}

	@WrapOperation(method = "submitInner(Lnet/minecraft/client/renderer/entity/state/TextDisplayEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;IF)V",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitText(Lcom/mojang/blaze3d/vertex/PoseStack;FFLnet/minecraft/util/FormattedCharSequence;ZLnet/minecraft/client/gui/Font$DisplayMode;IIII)V"))
	private void bm$outlined(SubmitNodeCollector out, PoseStack ps, float x, float y, FormattedCharSequence text, boolean shadow, Font.DisplayMode mode,
			int light, int color, int bg, int outline, Operation<Void> op) {
		if (bm$outline && !shadow && outline == 0) outline = ((color >>> 24) * 9 / 16) << 24;     // (a soft black: a label with its own shadow needs none)
		op.call(out, ps, x, y, text, shadow, mode, light, color, bg, outline);
	}
}
