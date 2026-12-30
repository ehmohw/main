package net.blackmarket.companion.life;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * 6.3: ON THE WALL. The owner: "Axiom can use his strong legs to grab onto walls and climb up them vertically. They can also twist to grab onto ceilings and carry you across them." Where a floor of his is, whichever way it faces: read by both halves (the server for where you sit, the client for all of him).
 * Everything's in his own frame: +z the way he faces, +x his left, +y up. The client's told by a modifier on his SCALE, as it's told where you sit (Mounts.mark).
 */
public final class Grip {
	private Grip() {}
	public static final Identifier WALL = Identifier.fromNamespaceAndPath("bm", "axiom_wall"), CEIL = Identifier.fromNamespaceAndPath("bm", "axiom_ceil");
	/** 0: on his feet; 1: on a wall, nose up; 2: under a ceiling */
	public static int on(Entity f) { if (!(f instanceof LivingEntity l)) return 0; var a = l.getAttribute(Attributes.SCALE); return a == null ? 0 : a.hasModifier(WALL) ? 1 : a.hasModifier(CEIL) ? 2 : 0; }
	public static Quaternionf turn(int g) { return g == 1 ? new Quaternionf().rotationX((float) -Math.PI / 2) : g == 2 ? new Quaternionf().rotationZ((float) Math.PI) : new Quaternionf(); }
	/** where the middle of his feet is */
	public static Vector3f foot(int g, Entity f) { return g == 1 ? new Vector3f(0, f.getBbHeight() * 0.5f, f.getBbWidth() * 0.5f + 0.02f) : g == 2 ? new Vector3f(0, f.getBbHeight() + 0.02f, 0) : new Vector3f(); }
	/** a seat on his back (his frame), carried round with him; whoever's in it is upright, about their own middle: the client turns what's seen of them */
	static Vec3 seat(int g, Entity f, double x, double y, double z) {
		if (g == 0) return new Vec3(x, y, z); Vector3f v = turn(g).transform(new Vector3f((float) x, (float) y + 0.9f, (float) z)).add(foot(g, f)); return new Vec3(v.x, v.y - 0.9, v.z);
	}
}
