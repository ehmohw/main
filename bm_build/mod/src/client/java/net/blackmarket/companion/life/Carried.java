package net.blackmarket.companion.life;

import net.blackmarket.companion.body.ClientBodies;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.feline.Cat;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * 4.4: IN HER ARMS. The owner: "When I fly with Emma, I can see I'm mounted on an invisible cat. Can we fix that with the mod so it appears I'm seamlessly flying with Emma?" You ride her host, so the game sat you on it. Held under
 * the arms from behind, a body hangs: legs together, trailing back the faster you go, the arms out a little as if you'd wings of your own.
 */
public final class Carried {
	private Carried() {}
	private static final Map<AvatarRenderState, float[]> HELD = new WeakHashMap<>();
	private static final Map<Entity, float[]> WAY = new WeakHashMap<>();

	public static boolean by(Entity e) { return e.getVehicle() instanceof Cat c && ClientBodies.host(c); }

	public static void look(Entity e, AvatarRenderState s, float pt) {
		if (!by(e)) { HELD.remove(s); WAY.remove(e); return; }
		s.isPassenger = false; s.isCrouching = false; s.walkAnimationSpeed = 0;
		var v = e.getVehicle(); double x = v.getX() - v.xo, y = v.getY() - v.yo, z = v.getZ() - v.zo;
		float[] w = WAY.computeIfAbsent(e, k -> new float[3]);
		float t = e.tickCount + pt, k = Math.min(1, Math.max(0, t - w[2]) * 0.18f); w[2] = t;                       // (eased by the time gone, whatever the frame rate)
		w[0] += ((float) Math.min(1, Math.hypot(x, z) / 0.6) - w[0]) * k; w[1] += ((float) Math.max(-1, Math.min(1, y / 0.45)) - w[1]) * k;
		HELD.put(s, new float[] { w[0], w[1], t });
	}

	public static void pose(PlayerModel m, AvatarRenderState s) {
		float[] w = HELD.get(s);
		if (w == null) return;
		float go = w[0], up = w[1], sway = (float) Math.sin(w[2] * 0.11f), kick = (float) Math.sin(w[2] * 0.23f);
		float back = 0.10f + 0.85f * go - 0.18f * up;
		m.rightLeg.xRot = back + 0.07f * sway + 0.05f * kick * go; m.leftLeg.xRot = back * 0.9f + 0.16f - 0.07f * sway - 0.05f * kick * go;
		m.rightLeg.zRot = 0.04f; m.leftLeg.zRot = -0.04f; m.rightLeg.yRot = 0; m.leftLeg.yRot = 0;
		m.rightArm.xRot = m.rightArm.xRot * 0.3f - 0.25f + 0.55f * go; m.leftArm.xRot = m.leftArm.xRot * 0.3f - 0.25f + 0.55f * go;
		m.rightArm.zRot = 0.45f + 0.35f * go + 0.05f * sway; m.leftArm.zRot = -0.45f - 0.35f * go + 0.05f * sway;
	}
}
