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
}
