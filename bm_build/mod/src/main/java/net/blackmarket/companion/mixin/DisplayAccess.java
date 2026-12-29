package net.blackmarket.companion.mixin;

import com.mojang.math.Transformation;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** 3.2j: a display's transformation as the server holds it (the body shapes read it; the client reads its interpolated one) */
@Mixin(Display.class)
public interface DisplayAccess {
	@Invoker("getBillboardConstraints") Display.BillboardConstraints bm$billboard();
	@Invoker("createTransformation") static Transformation bm$transformation(SynchedEntityData data) { throw new AssertionError(); }
	@Invoker("setTransformation") void bm$setTransformation(Transformation t);                  // (3.4o: the regalia - body/Honours)
	@Invoker("getPackedBrightnessOverride") int bm$packedBrightness();                                  // (3.7o: a Kindred follower's glow - life/Match)
	@Invoker("setBrightnessOverride") void bm$setBrightness(net.minecraft.util.Brightness b);
	@Invoker("getTransformationInterpolationDuration") int bm$interpolation();
	@Invoker("setTransformationInterpolationDuration") void bm$setInterpolation(int ticks);
	@Invoker("setTransformationInterpolationDelay") void bm$setInterpolationDelay(int ticks);
	@Invoker("setPosRotInterpolationDuration") void bm$setGlide(int ticks);                              // (5.0: the ships - body/Ufos)
	@Invoker("setGlowColorOverride") void bm$glow(int c);
	@Invoker("setViewRange") void bm$setView(float k);
}
