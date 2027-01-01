package net.blackmarket.companion.mixin;

import net.blackmarket.companion.body.Bodies;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.commands.SummonCommand;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.illager.Pillager;
import net.minecraft.world.entity.monster.illager.Vindicator;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.piglin.PiglinBrute;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.monster.skeleton.WitherSkeleton;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 3.7c (body/Bodies.born): a part a mob's own rig summons is that mob's - known as it's made, not guessed after from its tags and who's nearest.
 * 8.2c: /summon with NBT (e.g. Champion minions, Frost strays, Elite Vorn troops, Vigil waves) sets fin=false and skips Mob.finalizeSpawn(),
 * leaving summoned skeletons/strays/bogged/parched without bows (and pillagers/vindicators/wither skeletons/piglins without default weapons).
 * Restore vanilla default mainhand equipment on active combat mobs when no explicit equipment NBT was supplied.
 */
@Mixin(SummonCommand.class)
public abstract class SummonMixin {
	@Inject(method = "createEntity", at = @At("RETURN"))
	private static void bm$born(CommandSourceStack source, net.minecraft.core.Holder.Reference<?> type, net.minecraft.world.phys.Vec3 at, net.minecraft.nbt.CompoundTag nbt, boolean fin, CallbackInfoReturnable<Entity> cir) {
		Entity e = cir.getReturnValue();
		if (e instanceof Display d && source.getEntity() instanceof Mob m) {
			Bodies.born(d, m);
			return;
		}
		if (fin || !(e instanceof Mob mob)) return;
		if (mob.isNoAi() || !mob.getMainHandItem().isEmpty()) return;
		if (nbt != null && (nbt.contains("equipment") || nbt.contains("HandItems"))) return;
		var tags = mob.entityTags();
		if (tags.contains("bm.npc") || tags.contains("bm.ally") || tags.contains("bm.wil_body") || tags.contains("bm.fbody")) return;
		if (mob instanceof AbstractSkeleton sk) {
			sk.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(sk instanceof WitherSkeleton ? Items.STONE_SWORD : Items.BOW));
			sk.reassessWeaponGoal();
		} else if (mob instanceof Pillager) {
			mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.CROSSBOW));
		} else if (mob instanceof Vindicator) {
			mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
		} else if (mob instanceof PiglinBrute) {
			mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.GOLDEN_AXE));
		} else if (mob instanceof Piglin) {
			mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(mob.getRandom().nextBoolean() ? Items.CROSSBOW : Items.GOLDEN_SWORD));
		}
	}
}
