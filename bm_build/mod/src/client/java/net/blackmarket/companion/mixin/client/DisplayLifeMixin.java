package net.blackmarket.companion.mixin.client;

import net.blackmarket.companion.body.StalkerAnim;
import net.blackmarket.companion.life.Anim;
import net.blackmarket.companion.life.ChaosAnim;
import net.blackmarket.companion.life.WorldEndAnim;
import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 3.4a: a roster follower's part is drawn bent by its life - its look, its springs, its gestures (life/Anim) */
@Mixin(Display.class)
public class DisplayLifeMixin {
	@Inject(method = "renderState", at = @At("RETURN"), cancellable = true)
	private void bm$life(CallbackInfoReturnable<Display.RenderState> cir) {
		Display.RenderState rs = cir.getReturnValue();
		if (rs == null) return;
		Display self = (Display) (Object) this;
		try {
			Display.RenderState sw = StalkerAnim.wrap(self, rs);
			if (sw != rs) { cir.setReturnValue(sw); return; }
			Display.RenderState cw = ChaosAnim.wrap(self, rs);
			if (cw != rs) { cir.setReturnValue(cw); return; }
			Display.RenderState ww = WorldEndAnim.wrap(self, rs);
			if (ww != rs) { cir.setReturnValue(ww); return; }
			Display.RenderState mw = net.blackmarket.companion.life.CeruleanMawAnim.wrap(self, rs);
			if (mw != rs) { cir.setReturnValue(mw); return; }
			Display.RenderState sm = net.blackmarket.companion.life.StarMageAnim.wrap(self, rs);
			if (sm != rs) { cir.setReturnValue(sm); return; }
			Display.RenderState ps = net.blackmarket.companion.life.PipsharkAnim.wrap(self, rs);
			if (ps != rs) { cir.setReturnValue(ps); return; }
			Display.RenderState cb = net.blackmarket.companion.life.ChubbyAnim.wrap(self, rs);
			if (cb != rs) { cir.setReturnValue(cb); return; }
			Display.RenderState cr = net.blackmarket.companion.life.GentleCreeperAnim.wrap(self, rs);
			if (cr != rs) { cir.setReturnValue(cr); return; }
			Display.RenderState tv = net.blackmarket.companion.life.TrivyrnAnim.wrap(self, rs);
			if (tv != rs) { cir.setReturnValue(tv); return; }
			Display.RenderState mp = net.blackmarket.companion.life.MythicPackAnim.wrap(self, rs);
			if (mp != rs) { cir.setReturnValue(mp); return; }
			Display.RenderState w = Anim.wrap(self, rs);
			Integer host = net.blackmarket.companion.life.Stomp.riding(self); if (host != null) w = net.blackmarket.companion.life.Stomp.over(self, host, w);       // (6.3: whoever's on Axiom goes over with him)
			if (w != rs && w != null) cir.setReturnValue(w);
		} catch (Exception ignored) {
			// 8.3j: Defensive guard against mid-teleport / partial entity renderState crashes
		}
	}
}
