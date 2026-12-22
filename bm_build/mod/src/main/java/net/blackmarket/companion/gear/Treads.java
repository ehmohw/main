package net.blackmarket.companion.gear;

import net.blackmarket.companion.life.ChaosGem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;

/**
 * 3.6n: the Tombstride Treads (the Hollow King's, and the holy ones - one item, conq_boots) walk up a full block, as the Hero of Time's armour does.
 * The step is given while they're worn, so every pair there already is has it; the line about it is added to a pair the first time it's worn.
 */
public final class Treads {
	private Treads() {}

	private static final Identifier STEP = Identifier.fromNamespaceAndPath("bm", "tombstride_step");
	private static final String LINE = "You walk up a full block.";

	public static void tick(ServerPlayer p) {
		var a = p.getAttribute(Attributes.STEP_HEIGHT);
		if (a == null) return;
		ItemStack b = p.getItemBySlot(EquipmentSlot.FEET);
		boolean on = "conq_boots".equals(ChaosGem.bmId(b));
		if (on != a.hasModifier(STEP)) {
			if (on) a.addTransientModifier(new AttributeModifier(STEP, 0.5, AttributeModifier.Operation.ADD_VALUE));
			else a.removeModifier(STEP);
		}
		if (!on) return;
		ItemLore l = b.get(DataComponents.LORE);
		if (l == null || l.lines().stream().anyMatch(c -> c.getString().equals(LINE))) return;
		List<Component> lines = new ArrayList<>(l.lines());
		lines.add(Math.min(3, lines.size()), Component.literal(LINE).withStyle(s -> s.withColor(0x5555FF).withItalic(false)));
		b.set(DataComponents.LORE, new ItemLore(lines));
	}
}
