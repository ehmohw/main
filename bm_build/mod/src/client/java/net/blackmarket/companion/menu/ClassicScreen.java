package net.blackmarket.companion.menu;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.dialog.DialogConnectionAccess;
import net.minecraft.client.gui.screens.dialog.DialogScreens;
import net.minecraft.client.gui.screens.dialog.MultiButtonDialogScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.dialog.MultiActionDialog;

/**
 * 3.2l: one of the datapack's menus with the switch on CLASSIC - the game's own dialog, as without the mod, plus one small
 * button in the top corner that turns the mod's menus back on (the owner: "if you switch it to the classic datapack UI, you
 * can't switch it back" - the way back was a key nobody had bound). BMCompanionClient adds the button once the screen is laid out.
 */
public class ClassicScreen extends MultiButtonDialogScreen {
	private final Screen prev;
	private final MultiActionDialog dlg;
	private final DialogConnectionAccess access;

	public ClassicScreen(Screen prev, MultiActionDialog dlg, DialogConnectionAccess access) {
		super(prev, dlg, access);
		this.prev = prev; this.dlg = dlg; this.access = access;
	}

	public AbstractWidget wayBack(int screenW) {
		Button b = Button.builder(Component.literal("Mod menus"), x -> {
			BmMenus.setPixel(true);
			this.minecraft.gui.setScreen(DialogScreens.createFromData(dlg, prev, access));   // (the same menu, drawn by the mod)
		}).bounds(screenW - 74, 4, 70, 16).build();
		b.setTooltip(Tooltip.create(Component.literal("Switch back to the Black Market's own menus (drawn by the companion mod)")));
		return b;
	}
}
