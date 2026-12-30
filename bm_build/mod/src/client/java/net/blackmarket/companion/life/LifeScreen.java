package net.blackmarket.companion.life;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * 3.4a: FOLLOWER LIFE'S SETTINGS (Your Settings › "Follower Life…"). Speech bubbles and voice blips each on or off (the owner:
 * "the speech blips could get annoying, and so could the chat bubbles"), lines in chat, how much they chat on their own,
 * fetching, and their movement. On this computer; the chatter and fetching go to the server as you change them.
 */
public class LifeScreen extends Screen {
	private final Screen prev;

	public LifeScreen(Screen prev) { super(Component.literal("Follower Life")); this.prev = prev; }

	@Override public boolean isPauseScreen() { return false; }

	@Override
	protected void init() {
		LifeSettings.read();
		int cx = width / 2, y = height / 2 - 82;
		row(cx, y, () -> LifeSettings.calls(), () -> LifeSettings.pron = (LifeSettings.pron + 1) % 3,
			"How your followers speak of you.");
		row(cx, y += 24, () -> "What they say: " + LifeSettings.where.label, () -> LifeSettings.where = LifeSettings.Where.values()[(LifeSettings.where.ordinal() + 1) % LifeSettings.Where.values().length],
			"Where every follower's lines are shown: in a bubble over its head, in chat, above the hotbar, bubbles and chat, or nowhere.");
		row(cx, y += 24, () -> "Voice blips: " + on(LifeSettings.blips), () -> LifeSettings.blips = !LifeSettings.blips,
			"Their voices as a line types out: a blip a letter (a talker), a call once (an animal).");
		row(cx, y += 24, () -> "Chatter: " + switch (LifeSettings.chatter) { case 0 -> "Quiet"; case 2 -> "Lots"; default -> "Some"; },
			() -> LifeSettings.chatter = (LifeSettings.chatter + 1) % 3,
			"How much they talk on their own: never (Quiet), now and then, or often - and how often they play out little scenes together. They take turns, and always answer you.");
		row(cx, y += 24, () -> "Fetching: " + on(LifeSettings.fetch), () -> LifeSettings.fetch = !LifeSettings.fetch,
			"They bring you what drops out of your reach (never what you throw away).");
		row(cx, y += 24, () -> "Their movement: " + on(LifeSettings.motion), () -> LifeSettings.motion = !LifeSettings.motion,
			"Looking at things, tails and capes that swing, breathing, gestures. Off: the pack's poses only.");
		row(cx, y += 24, () -> "Armor sounds: " + on(LifeSettings.gear), () -> LifeSettings.gear = !LifeSettings.gear,
			"The heartbeats, chimes and hums that Black Market armor makes while you wear it. Off: your armor's quiet. Its powers still work.");
		Button more = Button.builder(Component.literal("Automatic changes..."), b -> { var t = new net.minecraft.nbt.CompoundTag(); t.putString("op", "trigger"); t.putString("cmd", "/trigger bm.act set 100367"); net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new net.blackmarket.companion.net.BmPayload.ToServer(t)); }).bounds(cx - 100, y += 24, 200, 20).build();
		more.setTooltip(Tooltip.create(Component.literal("Choose which clothes and held items your followers may change on their own."))); addRenderableWidget(more);
		addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose()).bounds(cx - 100, y + 32, 200, 20).build());
	}

	private void row(int cx, int y, java.util.function.Supplier<String> label, Runnable flip, String tip) {
		Button b = Button.builder(Component.literal(label.get()), x -> { flip.run(); LifeSettings.save(); x.setMessage(Component.literal(label.get())); })
			.bounds(cx - 100, y, 200, 20).build();
		b.setTooltip(Tooltip.create(Component.literal(tip)));
		addRenderableWidget(b);
	}

	static String on(boolean b) { return b ? "On" : "Off"; }

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		super.extractRenderState(g);
		g.centeredText(font, Component.literal("FOLLOWER LIFE").withStyle(s -> s.withBold(true)), width / 2, height / 2 - 122, 0xFFFFE08A);
		g.centeredText(font, Component.literal("A mod setting, on this computer"), width / 2, height / 2 - 109, 0xFFB0B0B0);
	}

	@Override public void onClose() { this.minecraft.gui.setScreen(prev); }
}
