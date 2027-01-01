package net.blackmarket.companion.life;

import com.mojang.math.Transformation;
import java.util.ArrayList;
import java.util.List;
import net.blackmarket.companion.body.Bodies;
import net.blackmarket.companion.mixin.DisplayAccess;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.phys.Vec3;

/** 7.0, the owner: "If you send Axiom home is his mega form, he shrinks and loses his lower jaw before playing the animation ... the larger model is trying to snap onto a smaller rig". Just so: the goodbye's written for the small one's joints. So Mega has one of his own: down on his legs, a roar out of every engine, and up, all of him, till he's gone */
public final class Liftoff {
	private Liftoff() {}
	/** (life/axiom/home_host, as he goes) true: seen to */
	public static boolean go(Entity e) {
		if (!(e instanceof TamableAnimal f) || !Grip.mega(f) || !(f.level() instanceof ServerLevel lv) || !(Bodies.of(f) instanceof Bodies.Body b)) return false; Vec3 c = f.position(); List<Display.ItemDisplay> l = new ArrayList<>(); List<Vec3> at = new ArrayList<>();
		for (Display d : b.parts) if (d instanceof Display.ItemDisplay i && !d.isRemoved() && !i.getItemStack().isEmpty()) {
			Transformation t = DisplayAccess.bm$transformation(d.getEntityData()); if (t.scale().x() < .05f) continue; Display.ItemDisplay q = Shadows.show(lv, d.position(), "qx_body", 1, d.getYRot()); q.setItemStack(i.getItemStack().copy()); q.setItemTransform(i.getItemTransform()); DisplayAccess a = (DisplayAccess) q; a.bm$setTransformation(t); a.bm$setGlide(2); a.bm$setView(6); l.add(q); at.add(d.position());
		}
		if (l.size() < 4) { l.forEach(Entity::discard); return false; }
		for (Display d : b.parts) { d.addTag("bm.xjfade"); d.stopRiding(); d.discard(); }          // (all of him at once: a head left behind for a moment is a follower that's fainted)
		Shadows.run(lv, c, "playsound minecraft:block.beacon.power_select neutral @a[distance=..40] ~ ~ ~ 1 0.5"); Shadows.run(lv, c, "playsound minecraft:block.piston.contract neutral @a[distance=..32] ~ ~ ~ 1 0.5");
		for (int i = 1; i <= 56; i++) {
			int k = i; Duo.later(i, () -> {
				double y = k < 14 ? -.75 * Math.sin(Math.PI / 2 * k / 13.0) : -.75 + .035 * (k - 14) * (k - 14); for (int j = 0; j < l.size(); j++) { Vec3 q = at.get(j); l.get(j).setPos(q.x, q.y + y, q.z); }
				if (k >= 8) { double fy = c.y + Math.max(.1, y + .6); for (int m = 0; m < 4; m++) { double a = Math.PI / 4 + m * Math.PI / 2; lv.sendParticles(ParticleTypes.FLAME, c.x + Math.cos(a) * 1.5, fy, c.z + Math.sin(a) * 1.5, 5, .12, .1, .12, .05); lv.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, c.x + Math.cos(a) * 1.5, fy - .2, c.z + Math.sin(a) * 1.5, k < 30 ? 2 : 1, .3, .05, .3, .03); } if (k < 24) for (int m = 0; m < 14; m++) { double a = m * Math.PI / 7; lv.sendParticles(ParticleTypes.POOF, c.x + Math.cos(a) * 2, c.y + .15, c.z + Math.sin(a) * 2, 0, Math.cos(a), .05, Math.sin(a), .35); } }
				if (k == 14) { Shadows.run(lv, c, "playsound minecraft:entity.firework_rocket.launch neutral @a[distance=..48] ~ ~ ~ 1.4 0.5"); Shadows.run(lv, c, "playsound minecraft:entity.generic.explode neutral @a[distance=..48] ~ ~ ~ 0.8 0.7"); }
				if (k == 24) Shadows.run(lv, c.add(0, y, 0), "playsound minecraft:entity.breeze.wind_burst neutral @a[distance=..48] ~ ~ ~ 0.35 1.15");
				if (k == 34) Shadows.run(lv, c.add(0, y, 0), "playsound minecraft:item.firecharge.use neutral @a[distance=..48] ~ ~ ~ 0.25 0.9");
				if (k == 56) l.forEach(Entity::discard);
			});
		}
		return true;
	}
}
