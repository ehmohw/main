package net.blackmarket.companion.mixin;

import net.blackmarket.companion.guard.Guard;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 3.2l (Guard): on protected ground a Survival player breaks and uses items on blocks by Adventure's rules. */
@Mixin(Player.class)
public abstract class GuardPlayerMixin {
	// (Adventure's own rule, asked directly: a Survival player's abilities say mayBuild, which would end the vanilla check first)
	@Inject(method = "blockActionRestricted", at = @At("HEAD"), cancellable = true)
	private void bm$adventure(Level level, BlockPos pos, GameType type, CallbackInfoReturnable<Boolean> cir) {
		Player p = (Player) (Object) this;
		if (type != GameType.SURVIVAL || !Guard.holds(p, level, pos)) return;
		ItemStack main = p.getMainHandItem();
		boolean no = main.isEmpty() || !main.canBreakBlockInAdventureMode(new BlockInWorld(level, pos, false));
		if (no) Guard.tell(p);
		cir.setReturnValue(no);
	}

	@Inject(method = "mayUseItemAt", at = @At("HEAD"), cancellable = true)
	private void bm$useAt(BlockPos pos, Direction face, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
		Player p = (Player) (Object) this;
		BlockPos on = pos.relative(face.getOpposite());
		if (Guard.holds(p, p.level(), pos) || Guard.holds(p, p.level(), on)) {
			boolean ok = stack.canPlaceOnBlockInAdventureMode(new BlockInWorld(p.level(), on, false));
			if (!ok) Guard.tell(p);
			cir.setReturnValue(ok);
		}
	}
}
