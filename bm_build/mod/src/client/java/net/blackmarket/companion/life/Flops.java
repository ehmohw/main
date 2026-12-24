package net.blackmarket.companion.life;

import net.blackmarket.companion.mixin.ItemDisplayAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Mob;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * [feet] FLIP-FLOPS. The owner: "the flip flops should work as actual flip flops, creating slight smacking sounds and actually having the foot come up a bit as they walk". As a leg goes back and its heel comes up, the sole stays behind, hanging from the
 * toe; and as it swings forward again, up it comes against the heel: smack. The model has the sole at each angle (shoes_art.HANG); which of them it is, this says, every frame (ToesMixin).
 */
public final class Flops {
	private Flops() {}
	private static final class F { float was, now; boolean hangs, bare; }
	private static final Map<Integer, F> ALL = new HashMap<>();

	public static void tick(Minecraft mc) {
		if (mc.level == null) { ALL.clear(); return; }
		Set<Integer> seen = new HashSet<>();
		for (ClientLife.Body b : ClientLife.BODIES.values()) for (int i = 0; i < b.parts.length && i < b.roles.length; i++) {
			if (!b.roles[i].equals("legr") && !b.roles[i].equals("legl") || !(mc.level.getEntity(b.parts[i]) instanceof Display.ItemDisplay d) || !(mc.level.getEntity(b.host) instanceof Mob h)) continue;
			var id = ((ItemDisplayAccess) d).bm$item().get(DataComponents.ITEM_MODEL);
			boolean bare = id != null && (id.getPath().startsWith("unshod_") || id.getPath().startsWith("polish_"));
			if (id == null || !bare && !id.getPath().startsWith("flip_") || !(Anim.RAW.get(d.getId()) instanceof Display.RenderState rs)) continue;
			seen.add(d.getId()); F f = ALL.computeIfAbsent(d.getId(), k -> new F()); if (f.bare) f.bare = false; else f.was = f.now;
			double go = Math.hypot(h.getX() - h.xo, h.getZ() - h.zo);
			Quaternionf q = new Quaternionf().rotateX(Steps.angle(b.host, b.roles[i]) * (float) Math.PI / 180f).mul(new Quaternionf(rs.transformation().get(d.calculateInterpolationProgress(1)).leftRotation()));
			float back = (float) Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, -new Vector3f(0, -1, 0).rotate(q).z))));
			if (bare) {                                                                                // (the owner: "a pitter patter sound if a follower is walking barefoot": as each foot comes down in front)
				if (go > 0.015 && h.onGround() && !h.isPassenger()) {
					f.was = Math.min(f.was, back);
					if (f.was < -5 && back > f.was + 3) { f.was = 90; sound(mc, h, "entity.chicken.step", 0.30f, 1.25f); }
					if (back > 4) f.was = 0;
				} else f.was = 0;
				f.now = 0; f.bare = true; continue;
			}
			float to = go > 0.015 && h.onGround() && !h.isPassenger() ? Math.max(0, Math.min(1, (back - 1.5f) / 11f)) * 21 : 0;
			f.now += (to - f.now) * (to < f.now ? 0.7f : 0.5f);
			if (f.now > 7) f.hangs = true;
			else if (f.hangs && f.now < 3) {
				f.hangs = false;
				sound(mc, h, "item.book.put", 0.22f, 1.55f);
			}
		}
		ALL.keySet().retainAll(seen);
	}
	private static void sound(Minecraft mc, Mob h, String what, float loud, float pitch) {
		mc.level.playLocalSound(h.getX(), h.getY(), h.getZ(), net.minecraft.sounds.SoundEvent.createVariableRangeEvent(net.minecraft.resources.Identifier.withDefaultNamespace(what)), net.minecraft.sounds.SoundSource.NEUTRAL, loud, pitch + mc.level.getRandom().nextFloat() * 0.25f, false);
	}
	/** which of the sole's models, for that part (by its number) */
	public static float at(int id) { F f = ALL.get(id); return f == null ? 0 : (f.was + (f.now - f.was) * Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false)) / 2f; }
}
