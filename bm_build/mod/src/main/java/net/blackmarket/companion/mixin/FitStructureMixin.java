package net.blackmarket.companion.mixin;

import net.blackmarket.companion.fit.Fit;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/** 3.2j: the pack's structures fit their ground (Fit). */
@Mixin(Structure.class)
public abstract class FitStructureMixin {
	@Shadow public abstract Optional<Structure.GenerationStub> findValidGenerationPoint(Structure.GenerationContext ctx);

	@Inject(method = "findValidGenerationPoint", at = @At("RETURN"), cancellable = true)
	private void bm$fit(Structure.GenerationContext ctx, CallbackInfoReturnable<Optional<Structure.GenerationStub>> cir) {
		Optional<Structure.GenerationStub> out = Fit.fit((Structure) (Object) this, ctx, cir.getReturnValue(), this::findValidGenerationPoint);
		if (out != cir.getReturnValue()) cir.setReturnValue(out);
	}
}
