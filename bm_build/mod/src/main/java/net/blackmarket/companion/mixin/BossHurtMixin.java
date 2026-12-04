package net.blackmarket.companion.mixin;

import net.blackmarket.companion.boss.Fights;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 3.2l (Fights): the hard bosses' blows and the blows on them. On a player: a parry, the combo rule (a different blow straight
 * after another lands in full) and the boss's measure of them. On a boss: where the blow landed (its weak points), and who's
 * shooting it. Healing in a fight, and the one totem a fight.
 */
@Mixin(LivingEntity.class)
public abstract class BossHurtMixin {
	@Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
	private void bm$blow(ServerLevel level, DamageSource src, float amount, CallbackInfoReturnable<Boolean> cir) {
		Object self = this;
		if (self instanceof ServerPlayer p) {
			if (Fights.blow(p, src, amount) || net.blackmarket.companion.gear.Kit.dodge(p, src, amount)) cir.setReturnValue(false);
		} else {
			Fights.Fight f = Fights.ofHost((LivingEntity) self);
			if (f != null) Fights.struck(f, src, amount);
		}
	}

	@ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float bm$amount(float amount, ServerLevel level, DamageSource src) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (self instanceof ServerPlayer) return Fights.adapt(self, src, amount);
		amount = net.blackmarket.companion.gear.Kit.dealt(self, src, amount);      // (3.2l: the sets' tricks, the pairs, trios and openings)
		Fights.Fight f = Fights.ofHost(self);
		return f == null ? amount : amount * Fights.weak(f, src);
	}

	@ModifyVariable(method = "heal", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private float bm$heal(float amount) {
		return Fights.heal((LivingEntity) (Object) this, amount);
	}

	@Inject(method = "checkTotemDeathProtection", at = @At("HEAD"), cancellable = true)
	private void bm$totem(DamageSource src, CallbackInfoReturnable<Boolean> cir) {
		if (!Fights.totemAllowed((LivingEntity) (Object) this)) cir.setReturnValue(false);
	}

	@Inject(method = "checkTotemDeathProtection", at = @At("RETURN"))
	private void bm$totemUsed(DamageSource src, CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ()) Fights.totemUsed((LivingEntity) (Object) this);
	}
}
