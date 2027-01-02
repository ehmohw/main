package net.blackmarket.companion.mixin.client;

import net.blackmarket.companion.body.ClientBodies;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 3.2n: THE HOST STAYS UNSEEN - the owner: "I still see invisible wolves". A custom mob (a follower, a boss) is a vanilla host
 * under its model, kept invisible by an effect; when that effect is lost (milk, a cleanse, a moment between commands) the wolf,
 * cat or husk underneath showed through. With the mod a host the server named as a body's (Bodies) is never drawn at all - its
 * model is what you see, and the crosshair already finds the model.
 */
@Mixin(EntityRenderDispatcher.class)
public abstract class HideHostMixin {
	@org.spongepowered.asm.mixin.Unique private static final java.util.Set<Entity> SEEN = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
	@Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
	private <E extends Entity> void bm$hideHost(E e, Frustum f, double x, double y, double z, float pt, CallbackInfoReturnable<Boolean> cir) {
		if (ClientBodies.host(e)) { SEEN.add(e); cir.setReturnValue(false); return; }
		// 8.3c: Never render floating "bm.deck" custom name label on Zib's Fleet / Axiom deck Interaction boxes!
		if (e instanceof net.minecraft.world.entity.Interaction && e.getCustomName() != null && "bm.deck".equals(e.getCustomName().getString())) {
			cir.setReturnValue(false);
			return;
		}
		// (4.4, the owner: "I still sometimes see flashes of an invisible mob when I summon a follower": it's drawn as a ghost of itself to whoever can see it for being on its side, till the server has said whose body it's under,
		//  and again as it goes. A tame thing nobody can see is never drawn here at all)
		if (e instanceof net.minecraft.world.entity.TamableAnimal && (e.isInvisible() || SEEN.contains(e))) { cir.setReturnValue(false); return; }
		var p = net.minecraft.client.Minecraft.getInstance().player;
		if (p != null && e == p.getVehicle() && e.isInvisible() && e instanceof net.minecraft.world.entity.animal.feline.Cat) {
			cir.setReturnValue(false);
		}
	}
}
