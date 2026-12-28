package net.blackmarket.companion.gear;

import net.blackmarket.companion.life.ChaosGem;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.scores.Objective;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 3.6n: the Tombstride Treads (the Hollow King's, and the holy ones - one item, conq_boots) walk up a full block, as the Hero of Time's armour does.
 * 4.1l: Shift + right-click toggles in main hand (matching Gravedigger's Maw style):
 *   - Wings of the First Light / Last Night / Damned (bm_dwings:1b): disable/enable ground launch (keeps infinite in-air sneak boost)
 *   - Tombstride Treads + holy variant (conq_boots): disable/enable walking up full blocks
 *   - Apophiss's Crown / True Crown / Unbound Crown: disable/enable fang attack & mid-air sneak wingbeat lift
 */
public final class Treads {
	private Treads() {}

	private static final Identifier STEP = Identifier.fromNamespaceAndPath("bm", "tombstride_step");
	private static final String LINE = "You walk up a full block.";
	private static final String TAG_NO_LAUNCH = "bm_nolaunch";
	private static final String TAG_NO_STEP = "bm_nostep";
	private static final String TAG_NO_CROWN = "bm_nocrownact";
	private static final String TAG_NO_NOVA = "bm_nonova";
	private static final Set<String> CROWNS = Set.of("apophiss_crown", "apo_true_crown", "apo_unbound_crown");
	private static final Set<String> NOVA_ARMOR = Set.of("conq_helmet", "conq_chestplate", "conq_leggings");

	private static boolean isWings(ItemStack it) {
		if (it.isEmpty()) return false;
		CustomData cd = it.get(DataComponents.CUSTOM_DATA);
		if (cd != null && cd.copyTag().getBooleanOr("bm_dwings", false)) return true;
		String id = ChaosGem.bmId(it);
		return id != null && (id.equals("sov_wings_holy") || id.equals("sov_wings") || id.equals("hollow_wings") || id.equals("angel_hollow_wings"));
	}
	private static boolean isBoots(ItemStack it) {
		return !it.isEmpty() && "conq_boots".equals(ChaosGem.bmId(it));
	}
	private static boolean isCrown(ItemStack it) {
		if (it.isEmpty()) return false;
		String id = ChaosGem.bmId(it);
		return id != null && CROWNS.contains(id);
	}
	private static boolean isNovaArmor(ItemStack it) {
		if (it.isEmpty()) return false;
		String id = ChaosGem.bmId(it);
		return id != null && NOVA_ARMOR.contains(id);
	}
	private static boolean flag(ItemStack it, String key) {
		CustomData cd = it.get(DataComponents.CUSTOM_DATA);
		return cd != null && cd.copyTag().getBooleanOr(key, false);
	}
	private static void setFlag(ItemStack it, String key, boolean on) {
		CustomData cd = it.get(DataComponents.CUSTOM_DATA);
		CompoundTag t = cd != null ? cd.copyTag() : new CompoundTag();
		if (on) t.putBoolean(key, true); else t.remove(key);
		CustomData.set(DataComponents.CUSTOM_DATA, it, t);
	}
	private static boolean toggleFlag(ItemStack it, String key) {
		boolean next = !flag(it, key);
		setFlag(it, key, next);
		return next;
	}
	private static void setStatusLore(ItemStack it, String prefix, String text, int color) {
		ItemLore l = it.get(DataComponents.LORE);
		List<Component> lines = l == null ? new ArrayList<>() : new ArrayList<>(l.lines());
		lines.removeIf(c -> c.getString().startsWith(prefix));
		lines.add(Component.literal(text).withStyle(s -> s.withColor(color).withItalic(false)));
		it.set(DataComponents.LORE, new ItemLore(lines));
	}

	public static void init() {
		UseItemCallback.EVENT.register((player, level, hand) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !player.isShiftKeyDown() || !(player instanceof ServerPlayer p)) {
				return InteractionResult.PASS;
			}
			ItemStack held = p.getItemInHand(hand);
			if (isWings(held)) {
				boolean off = toggleFlag(held, TAG_NO_LAUNCH);
				setStatusLore(held, "Launch: ", off ? "Launch: OFF (in-air sneak boost active)" : "Launch: ON (sneak + jump)", off ? 0xFF8888 : 0x8AE08A);
				p.sendOverlayMessage(Component.literal(off ? "Wing launch: OFF (in-air sneak boost still active)" : "Wing launch: ON").withColor(off ? 0xFFAA88 : 0x8AE08A));
				level.playSound(null, p.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.7f, off ? 0.85f : 1.2f);
				return InteractionResult.SUCCESS;
			}
			if (isBoots(held)) {
				// 4.1s: Cycle both Full-block step & Wither/Solar Nova: (ON,ON) -> (OFF,ON) -> (OFF,OFF) -> (ON,OFF)
				boolean stepOff = flag(held, TAG_NO_STEP);
				boolean novaOff = flag(held, TAG_NO_NOVA);
				boolean nextStepOff, nextNovaOff;
				if (!stepOff && !novaOff) { nextStepOff = true; nextNovaOff = false; }
				else if (stepOff && !novaOff) { nextStepOff = true; nextNovaOff = true; }
				else if (stepOff && novaOff) { nextStepOff = false; nextNovaOff = true; }
				else { nextStepOff = false; nextNovaOff = false; }
				setFlag(held, TAG_NO_STEP, nextStepOff);
				setFlag(held, TAG_NO_NOVA, nextNovaOff);
				String summary = "Step: " + (nextStepOff ? "OFF" : "ON") + "  •  Nova: " + (nextNovaOff ? "OFF" : "ON");
				setStatusLore(held, "Step: ", summary, (nextStepOff && nextNovaOff) ? 0xFF8888 : (nextStepOff || nextNovaOff) ? 0xFFE08A : 0x8AE08A);
				p.sendOverlayMessage(Component.literal("Tombstride Treads — " + summary).withColor((nextStepOff && nextNovaOff) ? 0xFFAA88 : (nextStepOff || nextNovaOff) ? 0xFFE08A : 0x8AE08A));
				level.playSound(null, p.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.7f, (nextStepOff || nextNovaOff) ? 0.85f : 1.2f);
				tick(p);
				return InteractionResult.SUCCESS;
			}
			if (isCrown(held)) {
				boolean off = toggleFlag(held, TAG_NO_CROWN);
				setStatusLore(held, "Fang, jump & nova: ", off ? "Fang, jump & nova: OFF" : "Fang, jump & nova: ON", off ? 0xFF8888 : 0x8AE08A);
				p.sendOverlayMessage(Component.literal(off ? "Crown fangs, mid-air jump & Wither/Solar Nova: OFF" : "Crown fangs, mid-air jump & Wither/Solar Nova: ON").withColor(off ? 0xFFAA88 : 0x8AE08A));
				level.playSound(null, p.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.7f, off ? 0.85f : 1.2f);
				if (!off) p.removeTag("bm.uwsk");
				return InteractionResult.SUCCESS;
			}
			if (isNovaArmor(held)) {
				boolean off = toggleFlag(held, TAG_NO_NOVA);
				setStatusLore(held, "Wither/Solar Nova: ", off ? "Wither/Solar Nova: OFF" : "Wither/Solar Nova: ON", off ? 0xFF8888 : 0x8AE08A);
				p.sendOverlayMessage(Component.literal(off ? "Wither/Solar Nova: OFF" : "Wither/Solar Nova: ON").withColor(off ? 0xFFAA88 : 0x8AE08A));
				level.playSound(null, p.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.7f, off ? 0.85f : 1.2f);
				return InteractionResult.SUCCESS;
			}
			return InteractionResult.PASS;
		});
	}

	/** Called every tick so disabled wing launch & crown active triggers are suppressed immediately before firing. */
	public static void tickFast(ServerPlayer p) {
		var sb = p.level().getServer().getScoreboard();
		ItemStack chest = p.getItemBySlot(EquipmentSlot.CHEST);
		if (isWings(chest) && flag(chest, TAG_NO_LAUNCH)) {
			Objective ewg = sb.getObjective("bm.ewg");
			if (ewg != null) sb.getOrCreatePlayerScore(p, ewg).set(0);
		}
		ItemStack head = p.getItemBySlot(EquipmentSlot.HEAD);
		if (isCrown(head) && flag(head, TAG_NO_CROWN)) {
			Objective crj = sb.getObjective("bm.crj");
			if (crj != null) sb.resetSinglePlayerScore(p, crj);
			// 4.1s: Also suppress p131/crown/wrath automatic fangs by keeping its cooldown above 0
			Objective crw = sb.getObjective("bm.crw");
			if (crw != null) sb.getOrCreatePlayerScore(p, crw).set(200);
			// Suppress Unbound Crown mid-air sneak wingbeat lift cleanly without triggering chat spam
			p.addTag("bm.uwsk");
		}
		ItemStack feet = p.getItemBySlot(EquipmentSlot.FEET);
		// 4.1q/4.1s: Suppress Hollow King's Regalia Wither Nova / Solar Nova (bm.rgu) if any worn piece has it disabled
		boolean noNova = (isCrown(head) && flag(head, TAG_NO_CROWN))
			|| (isNovaArmor(head) && flag(head, TAG_NO_NOVA))
			|| (isNovaArmor(chest) && flag(chest, TAG_NO_NOVA))
			|| (isNovaArmor(p.getItemBySlot(EquipmentSlot.LEGS)) && flag(p.getItemBySlot(EquipmentSlot.LEGS), TAG_NO_NOVA))
			|| (isBoots(feet) && flag(feet, TAG_NO_NOVA));
		if (noNova) {
			Objective rgu = sb.getObjective("bm.rgu");
			if (rgu != null) sb.getOrCreatePlayerScore(p, rgu).set(0);
		}
	}

	public static void tick(ServerPlayer p) {
		var a = p.getAttribute(Attributes.STEP_HEIGHT);
		if (a == null) return;
		ItemStack b = p.getItemBySlot(EquipmentSlot.FEET);
		boolean hasBoots = isBoots(b);
		boolean on = hasBoots && !flag(b, TAG_NO_STEP);
		if (on != a.hasModifier(STEP)) {
			if (on) a.addTransientModifier(new AttributeModifier(STEP, 0.5, AttributeModifier.Operation.ADD_VALUE));
			else a.removeModifier(STEP);
		}
		if (!hasBoots) return;
		ItemLore l = b.get(DataComponents.LORE);
		if (l == null || l.lines().stream().anyMatch(c -> c.getString().equals(LINE))) return;
		List<Component> lines = new ArrayList<>(l.lines());
		lines.add(Math.min(3, lines.size()), Component.literal(LINE).withStyle(s -> s.withColor(0x5555FF).withItalic(false)));
		b.set(DataComponents.LORE, new ItemLore(lines));
	}
}
