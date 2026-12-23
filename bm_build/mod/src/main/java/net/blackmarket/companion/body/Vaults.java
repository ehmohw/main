package net.blackmarket.companion.body;

import net.blackmarket.companion.life.ChaosGem;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.vault.VaultBlockEntity;

import java.util.Arrays;

/** 3.6y: a vault that won't open says why. The game's opens once for each player and then only goes dark, and one that wants another key only clunks. (Which keys fit: VaultKeyMixin.) */
public final class Vaults {
	private Vaults() {}

	public static void init() {
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || !(level.getBlockEntity(hit.getBlockPos()) instanceof VaultBlockEntity v)) return InteractionResult.PASS;
			ItemStack held = p.getMainHandItem();
			if (!held.is(Items.TRIAL_KEY) && !held.is(Items.OMINOUS_TRIAL_KEY)) return InteractionResult.PASS;
			ItemStack key = v.getConfig().keyItem();
			String want = ChaosGem.bmId(key);
			if (want == null || want.isEmpty()) return InteractionResult.PASS;
			if (!want.equals(ChaosGem.bmId(held))) p.sendOverlayMessage(Component.literal("This vault takes another key: ").withColor(0xAAAAAA).append(key.getHoverName()));
			else if (opened(p, v)) p.sendOverlayMessage(Component.literal("You've already opened this vault. It opens once for each player.").withColor(0xAAAAAA));
			return InteractionResult.PASS;
		});
	}

	private static boolean opened(ServerPlayer p, VaultBlockEntity v) {
		int[] me = UUIDUtil.uuidToIntArray(p.getUUID());
		for (var t : v.saveWithoutMetadata(p.registryAccess()).getCompoundOrEmpty("server_data").getListOrEmpty("rewarded_players"))
			if (t.asIntArray().filter(a -> Arrays.equals(a, me)).isPresent()) return true;
		return false;
	}
}
