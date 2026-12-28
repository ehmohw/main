package net.blackmarket.venues;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;

import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Follower Economy & Anti-Cheese Black Market shop register.
 * - Internal Town Coins handle follower-to-follower fun (tips, donations, snacks, gifts) with zero debt.
 * - Player purchases of surplus vanilla materials strictly cost BM Tokens, Medallions, or Trophies!
 */
public final class Economy {
	private Economy() {}

	public record Offer(String label, String currencyId, String currencyLabel, int cost, Item item, int count, int color) {}

	public static final List<Offer> SHOP_OFFERS = List.of(
		new Offer("Oak Logs ×32", "token", "BM Token", 1, Items.OAK_LOG, 32, 0x9CD078),
		new Offer("Spruce Logs ×32", "token", "BM Token", 1, Items.SPRUCE_LOG, 32, 0x88B878),
		new Offer("Cobblestone ×64", "token", "BM Token", 1, Items.COBBLESTONE, 64, 0xC0C0C8),
		new Offer("Coal ×24", "token", "BM Token", 1, Items.COAL, 24, 0x888898),
		new Offer("Bread ×16", "token", "BM Token", 1, Items.BREAD, 16, 0xF0C878),
		new Offer("Lanterns ×8", "token", "BM Token", 2, Items.LANTERN, 8, 0xFFD888),
		new Offer("Raw Iron ×16", "medallion", "Medallion", 1, Items.RAW_IRON, 16, 0xD8C0A8),
		new Offer("Raw Copper ×32", "medallion", "Medallion", 1, Items.RAW_COPPER, 32, 0xE89868),
		new Offer("Raw Gold ×12", "medallion", "Medallion", 2, Items.RAW_GOLD, 12, 0xFFE070),
		new Offer("Golden Apples ×4", "trophy", "Trophy", 1, Items.GOLDEN_APPLE, 4, 0xFFE868),
		new Offer("Diamond Block ×1", "trophy", "Trophy", 2, Items.DIAMOND_BLOCK, 1, 0x7AE8FF)
	);

	private static final Set<String> NON_SPEAKERS = Set.of("bender", "henry", "nia", "gem", "chaos", "gdoodle", "bones", "fishy");

	public static String bmCurrencyId(ItemStack stack) {
		if (stack.isEmpty()) return "";
		CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
		if (cd == null) return "";
		return cd.copyTag().getStringOr("bm", "");
	}

	public static int countCurrency(ServerPlayer p, String bmId) {
		int total = 0;
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			ItemStack st = p.getInventory().getItem(i);
			if (bmId.equals(bmCurrencyId(st))) total += st.getCount();
		}
		return total;
	}

	public static boolean consumeCurrency(ServerPlayer p, String bmId, int amount) {
		if (countCurrency(p, bmId) < amount) return false;
		int left = amount;
		for (int i = 0; i < p.getInventory().getContainerSize() && left > 0; i++) {
			ItemStack st = p.getInventory().getItem(i);
			if (!bmId.equals(bmCurrencyId(st))) continue;
			int take = Math.min(left, st.getCount());
			st.shrink(take);
			left -= take;
		}
		return true;
	}

	public static boolean buyOffer(ServerPlayer p, VenueData.Venue v, int idx) {
		if (idx < 0 || idx >= SHOP_OFFERS.size()) return false;
		Offer o = SHOP_OFFERS.get(idx);
		if (!consumeCurrency(p, o.currencyId(), o.cost())) {
			p.sendOverlayMessage(Component.literal("Need " + o.cost() + " " + o.currencyLabel() + (o.cost() > 1 ? "s" : "") + " for " + o.label() + ".").withColor(0xFF9888));
			p.level().playSound(null, p.blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.7f, 1.0f);
			return false;
		}
		ItemStack reward = new ItemStack(o.item(), o.count());
		if (!p.getInventory().add(reward)) p.level().addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(p.level(), p.getX(), p.getY() + 0.3, p.getZ(), reward));
		long day = p.level().getDefaultClockTime() / 24000L;
		v.coinBox += o.cost() * 5;
		String earner = v.staff.isEmpty() ? v.ownerName : v.staff.get(0);
		if (!v.staff.isEmpty()) VenueData.addCoins(v.owner, v.staff.get(0), o.cost() * 5, day, "Shop sale: " + o.label());
		else VenueData.log(day, earner, "Sold " + o.label() + " at " + v.name, o.cost() * 5);
		VenueData.dirty = true;
		p.sendOverlayMessage(Component.literal("Purchased " + o.label() + " for " + o.cost() + " " + o.currencyLabel() + (o.cost() > 1 ? "s" : "") + "!").withColor(0x8AE08A));
		p.level().playSound(null, p.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7f, 1.25f);
		return true;
	}

	public static void tipVenue(ServerPlayer p, VenueData.Venue v) {
		if (!consumeCurrency(p, "token", 1)) {
			p.sendOverlayMessage(Component.literal("Hold at least 1 BM Token to leave a tip.").withColor(0xE0B088));
			return;
		}
		long day = p.level().getDefaultClockTime() / 24000L;
		v.coinBox += 5;
		if (!v.staff.isEmpty()) {
			String staff = v.staff.get(0);
			VenueData.addCoins(v.owner, staff, 5, day, "Player tip at " + v.name);
			String msg = tipLine(staff);
			p.sendSystemMessage(Component.literal(capitalize(staff) + ": ").withColor(v.kind().color).append(Component.literal(msg).withColor(0xE8E8E8)));
		} else {
			VenueData.log(day, v.name, "Player left a tip jar token", 5);
		}
		VenueData.dirty = true;
		p.level().playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 1.4f);
	}

	public static void donateChurch(ServerPlayer p, VenueData.Venue v) {
		if (!consumeCurrency(p, "token", 1)) {
			p.sendOverlayMessage(Component.literal("Need 1 BM Token to donate to the community box.").withColor(0xE0B088));
			return;
		}
		long day = p.level().getDefaultClockTime() / 24000L;
		v.coinBox += 6;
		VenueData.log(day, p.getName().getString(), "Donated 1 BM Token to " + v.name, 6);
		VenueData.dirty = true;
		p.sendOverlayMessage(Component.literal("Donated to " + v.name + "'s community box! (+6 Town Coins)").withColor(0xFFF0C0));
		p.level().playSound(null, p.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 0.7f, 1.3f);
	}

	private static String tipLine(String key) {
		String k = key.toLowerCase(Locale.ROOT);
		if (NON_SPEAKERS.contains(k)) return "(gives a happy little nod beside the tip jar)";
		return switch (k) {
			case "emma" -> "Aww, thank you! I'm saving this for cute ribbons and cupcakes!";
			case "celi" -> "Ooh, shiny! Don't tell anyone I keep the best tips for snacks.";
			case "leo" -> "Appreciated. Goes toward town upkeep.";
			case "chef" -> "Much obliged! Next round's got extra garlic butter.";
			case "ava" -> "How thoughtful! I'll put this straight into the bouquet fund.";
			default -> "Thanks for the tip! Glad you stopped by!";
		};
	}

	public static String capitalize(String s) {
		if (s == null || s.isEmpty()) return "";
		return Character.toUpperCase(s.charAt(0)) + s.substring(1);
	}
}
