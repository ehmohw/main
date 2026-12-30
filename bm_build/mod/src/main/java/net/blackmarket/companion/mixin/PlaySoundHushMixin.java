package net.blackmarket.companion.mixin;

import net.blackmarket.companion.life.Handover;
import net.minecraft.server.commands.PlaySoundCommand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 3.7j (life/Handover): somebody at home who comes along with you, or stays behind, makes no entrance */
@Mixin(PlaySoundCommand.class)
public abstract class PlaySoundHushMixin {
	@Inject(method = "playSound", at = @At("HEAD"), cancellable = true)
	private static void bm$hush(net.minecraft.commands.CommandSourceStack src, java.util.Collection<?> to, net.minecraft.resources.Identifier id, net.minecraft.sounds.SoundSource kind, net.minecraft.world.phys.Vec3 at, float v, float p, float m, CallbackInfoReturnable<Integer> cir) {
		if (kind == net.minecraft.sounds.SoundSource.MUSIC || kind == net.minecraft.sounds.SoundSource.RECORDS || id.getPath().startsWith("music")) return;          // (7.3, the owner: "music isn't playing in any areas that have background music": the pack plays a place's music as you, and it was taken for your armor)
		if (Handover.hushed() || !id.getPath().startsWith("ui.") && net.blackmarket.companion.life.Life.quietGear(src.getEntity())) cir.setReturnValue(0);          // (6.2: and your armor, if you've asked it to be quiet)
	}
}
