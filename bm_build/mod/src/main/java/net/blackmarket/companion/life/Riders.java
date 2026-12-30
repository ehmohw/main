package net.blackmarket.companion.life;

import net.blackmarket.companion.body.Present;
import net.blackmarket.companion.mixin.DisplayAccess;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * 6.9, two small ones. The owner: "Champion mobs on mounts should be slightly faster than base player sprinting speed, so they're a bit more of a threat" (5.6 blocks a second; a mob goes by the square of its speed: .375 is 6.2);
 * and "Emma's iconic "Frik you!" white chat bubble doesn't properly spawn over her head when she's flying in wraithfire or ethereal form": it rode her host, which is a good way under her then: so it's kept over her head itself.
 */
public final class Riders {
	private Riders() {}
	private static final net.minecraft.resources.Identifier CHARGE = net.minecraft.resources.Identifier.fromNamespaceAndPath("bmcompanion", "charge"); private static final double FAST = .375;
	static void init() { Present.watch("bm.mount", "bm.emfrik"); }
	static void tick() {
		if (Life.now % 20 != 9) return;
		for (Entity e : Present.watched("bm.mount")) if (e instanceof Mob m && m.isAlive() && m.getAttribute(Attributes.MOVEMENT_SPEED) instanceof net.minecraft.world.entity.ai.attributes.AttributeInstance a) {
			boolean up = m.getFirstPassenger() instanceof Mob r && r.getTarget() != null; double base = a.getBaseValue(); boolean has = a.hasModifier(CHARGE); if (up && !has && base < FAST) a.addTransientModifier(new AttributeModifier(CHARGE, FAST - base, AttributeModifier.Operation.ADD_VALUE)); else if (!up && has) a.removeModifier(CHARGE);
		}
	}
	/** (Glue.beforeSend) */
	public static void each(ServerLevel lv) {
		for (Entity e : Present.watched("bm.emfrik")) {
			if (e.level() != lv || !(e instanceof Display.TextDisplay t) || t.isRemoved()) continue; TamableAnimal f = t.getVehicle() instanceof TamableAnimal v ? v : null; if (f == null) for (Life.S st : Life.STATES.values()) if (st.r.key.equals("emma") && st.f.level() == lv && !st.f.isRemoved() && st.f.distanceTo(t) < 9 && (f == null || st.f.distanceTo(t) < f.distanceTo(t))) f = st.f; if (f == null || !(Seat.part(f, "head") instanceof Display.ItemDisplay d)) continue;
			Vector3f o = DisplayAccess.bm$transformation(d.getEntityData()).translation() instanceof org.joml.Vector3fc c ? new Vector3f(c) : new Vector3f(); o.rotateY((float) Math.toRadians(-d.getYRot())); Vec3 at = d.position().add(o.x, o.y + .62, o.z); if (at.y - f.getY() < 1.9 && t.getVehicle() == f) continue;
			if (t.getVehicle() != null) { t.stopRiding(); DisplayAccess a = (DisplayAccess) t; var was = DisplayAccess.bm$transformation(t.getEntityData()); a.bm$setTransformation(new com.mojang.math.Transformation(new Vector3f(), was.leftRotation(), was.scale(), was.rightRotation())); } t.setPos(at.x, at.y, at.z);
		}
	}
}
