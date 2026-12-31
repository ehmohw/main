package net.blackmarket.companion.life;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.joml.Quaternionf;

/**
 * 6.3: ON THE WALL. The owner: "Axiom can use his strong legs to grab onto walls and climb up them vertically. They can also twist to grab onto ceilings and carry you across them." Where a floor of his is, whichever way it faces: read by both halves (the server for where you sit, the client for all of him).
 * Everything's in his own frame: +z the way he faces, +x his left, +y up. The client's told by a modifier on his SCALE, as it's told where you sit (Mounts.mark).
 */
public final class Grip {
	private Grip() {}
	public static final Identifier WALL = Identifier.fromNamespaceAndPath("bm", "axiom_wall"), CEIL = Identifier.fromNamespaceAndPath("bm", "axiom_ceil");
	/** 6.4: he's in his great form (a real modifier: what he fits through is what it looks like) */
	public static final Identifier MEGA = Identifier.fromNamespaceAndPath("bm", "axiom_mega"); public static final float GROWN = 2.2f / 1.365f;
	/** 8.0d, the owner: "I would still like him to be large, but designed for speed": the Wraithfire Engine, a third as big again and a good deal quicker (told to the client the same way: a modifier on SCALE) */
	public static final Identifier BLAZE = Identifier.fromNamespaceAndPath("bm", "axiom_blaze"); public static final float FIRED = 1.337f, FIRE_GOAL = .55f;
	public static boolean fire(Entity f) { return f instanceof LivingEntity l && l.getAttribute(Attributes.SCALE) instanceof net.minecraft.world.entity.ai.attributes.AttributeInstance a && a.hasModifier(BLAZE); }
	public static boolean mega(Entity f) { return f instanceof LivingEntity l && l.getAttribute(Attributes.SCALE) instanceof net.minecraft.world.entity.ai.attributes.AttributeInstance a && a.hasModifier(MEGA); }
	/** 0: on his feet; 1: on a wall, nose up; 2: under a ceiling */
	public static int on(Entity f) { if (!(f instanceof LivingEntity l)) return 0; var a = l.getAttribute(Attributes.SCALE); return a == null ? 0 : a.hasModifier(WALL) ? 1 : a.hasModifier(CEIL) ? 2 : 0; }
	public static Quaternionf turn(int g) { return g == 1 ? new Quaternionf().rotationX((float) -Math.PI / 2) : g == 2 ? new Quaternionf().rotationZ((float) Math.PI) : new Quaternionf(); }
	/** (the owner: "Axiom would actually rotate his head to keep the rider right side up... His body is essentially on a gyro") Only his legs go round: the turret, and whoever's on it, stay as they were. In sixteenths of a small one's block: how high its middle is, and how far its legs hold that middle off whatever they're standing on */
	public static final float MID = 16, OFF_WALL = 16.5f, OFF_CEIL = 23;
	public static float off(int g) { return g == 1 ? OFF_WALL : g == 2 ? OFF_CEIL : MID; }
	/** a sixteenth of a small one's block, on this one */
	static double unit(TamableAnimal f) { return mega(f) ? 2.2 / 16 : f.entityTags().contains("bm.xjcz") ? .78 / 16 : 1.365 / 16; }
	/** how far from his side he keeps a wall, and from his head a ceiling */
	static double wall(TamableAnimal f) { return Math.max(0, OFF_WALL * unit(f) - f.getBbWidth() * .5); }
	static double ceil(TamableAnimal f) { return Math.max(0, (MID + OFF_CEIL) * unit(f) - f.getBbHeight()); }
}
