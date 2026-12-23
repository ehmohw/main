package net.blackmarket.companion.mixin;

import net.blackmarket.companion.life.Pets;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** 3.7m: a monster a follower keeps goes for nobody (a creeper behind bars can see you, and so can a skeleton) - but for whoever hits it */
@Mixin(Mob.class)
public abstract class PetMixin {
	@ModifyVariable(method = "setTarget", at = @At("HEAD"), argsOnly = true)
	private LivingEntity bmcompanion$tame(LivingEntity t) { Mob m = (Mob) (Object) this; return t != null && Pets.kept(m) && m.getLastHurtByMob() != t ? null : t; }
}
