package net.blackmarket.companion.menu;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 3.2s: THE CREW HUD'S OWN SETTINGS - the owner: "make the crew hud toggle-able and also give the player the option to move
 * where it's positioned". Its switch (on / off), and the HUD itself, dragged where you like it: it snaps to the edges and the
 * middles, and stays put as the window changes size (its place is kept as a share of the room the screen leaves it).
 * Opened from Your Settings (the button BmDialogScreen adds there: "Crew HUD…"), or its key (Controls › Black Market).
 * With nobody out, it shows a sample crew to place.
 */
public class CrewHudEditor extends Screen {
	private final Screen prev;
	private boolean on;
	private float x, y;
	private boolean dragging;
	private double grabX, grabY;
	private Button toggle;

	public CrewHudEditor(Screen prev) {
		super(Component.literal("Crew HUD"));
		this.prev = prev;
		this.on = CrewHud.shown();
		this.x = CrewHud.fx; this.y = CrewHud.fy;
	}

	@Override public boolean isPauseScreen() { return false; }

	@Override
	protected void init() {
		int cx = width / 2, cy = height / 2;
		toggle = addRenderableWidget(Button.builder(label(), b -> { on = !on; b.setMessage(label()); }).bounds(cx - 75, cy - 22, 150, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Reset position"), b -> { x = CrewHud.DEF_X; y = CrewHud.DEF_Y; }).bounds(cx - 75, cy + 2, 150, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose()).bounds(cx - 75, cy + 26, 150, 20).build());
	}

	private Component label() { return Component.literal("Crew HUD: " + (on ? "On" : "Off")); }

	/** what to place: your crew as it is, or a sample */
	private List<CrewHud.F> rows() {
		if (!CrewHud.crew.isEmpty() && System.currentTimeMillis() - CrewHud.at < 3000) return CrewHud.crew;
		List<CrewHud.F> out = new ArrayList<>();
		String[][] sample = {{"Emma", "0", "0"}, {"Leo", "2", "1"}, {"Celi", "1", "0"}};
		int[] sampleLv = { 4, 2, 6 };
		float[] samplePr = { 0.65f, 0.40f, 1.0f };
		for (String[] s : sample) {
			BmMenus.Who w = BmMenus.follower(s[0]);
			int col = w != null ? w.color() : 0xCCCCCC;
			int idx = out.size();
			out.add(new CrewHud.F(w != null ? w.key() : "", s[0], col, 15 + idx * 4, 20, Integer.parseInt(s[1]), Integer.parseInt(s[2]),
				idx == 0 ? 0 : 12, false, idx == 0 ? 60 : -1, false, w != null ? w : new BmMenus.Who("", col), -1,
				sampleLv[idx], 6, samplePr[idx], sampleLv[idx] * 150, (sampleLv[idx] + 1) * 200, 2, idx == 0));
		}
		return out;
	}

	private int[] box() {
		List<CrewHud.F> r = rows();
		int[] wh = CrewHud.size(r, -1, -1);
		int m = CrewHud.MARGIN;
		int px = m + Math.round(x * Math.max(0, width - wh[0] - 2 * m)), py = m + Math.round(y * Math.max(0, height - wh[1] - 2 * m));
		return new int[]{px, py, wh[0], wh[1]};
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		int mx = g.mouseX(), my = g.mouseY(); float a = g.partialTicks();   // (26.4: the mouse and the partial tick come with the graphics)
		super.extractRenderState(g);
		int[] b = box();
		CrewHud.render(g, rows(), -1, -1, b[0], b[1]);
		if (!on) Pixel.rect(g, b[0], b[1], b[0] + b[2], b[1] + b[3], 0xA0000000);
		boolean over = mx >= b[0] && mx < b[0] + b[2] && my >= b[1] && my < b[1] + b[3];
		int oc = dragging ? 0xFFFFE070 : over ? 0xFFFFFFFF : 0xFFA0A0A0;
		dashed(g, b[0] - 2, b[1] - 2, b[0] + b[2] + 2, b[1] + b[3] + 2, oc);
		if (!on) g.centeredText(font, Component.literal("hidden"), b[0] + b[2] / 2, b[1] + b[3] / 2 - 4, 0xFFFFFFFF);
		g.centeredText(font, Component.literal("CREW HUD").withStyle(s -> s.withBold(true)), width / 2, height / 2 - 52, 0xFFFFE08A);
		g.centeredText(font, Component.literal("Drag it where you like it - it snaps to the edges and the middle"), width / 2, height / 2 - 38, 0xFFD0D0D0);
		if (dragging) {           // (the guides it snaps to)
			if (x == 0.5f) Pixel.rect(g, width / 2, 0, width / 2 + 1, height, 0x60FFE070);
			if (y == 0.5f) Pixel.rect(g, 0, height / 2, width, height / 2 + 1, 0x60FFE070);
		}
	}

	private static void dashed(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int c) {
		for (int x = x0; x < x1; x += 4) { Pixel.rect(g, x, y0, Math.min(x + 2, x1), y0 + 1, c); Pixel.rect(g, x, y1 - 1, Math.min(x + 2, x1), y1, c); }
		for (int y = y0; y < y1; y += 4) { Pixel.rect(g, x0, y, x0 + 1, Math.min(y + 2, y1), c); Pixel.rect(g, x1 - 1, y, x1, Math.min(y + 2, y1), c); }
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
		if (super.mouseClicked(e, dbl)) return true;
		int[] b = box();
		if (e.x() >= b[0] && e.x() < b[0] + b[2] && e.y() >= b[1] && e.y() < b[1] + b[3]) {
			dragging = true; grabX = e.x() - b[0]; grabY = e.y() - b[1];
			return true;
		}
		return false;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
		if (!dragging) return super.mouseDragged(e, dx, dy);
		int[] b = box();
		int m = CrewHud.MARGIN;
		float roomX = Math.max(1, width - b[2] - 2 * m), roomY = Math.max(1, height - b[3] - 2 * m);
		x = snap((float) ((e.x() - grabX - m) / roomX), roomX);
		y = snap((float) ((e.y() - grabY - m) / roomY), roomY);
		return true;
	}

	/** 0, ½ and 1 pull it in from 6 pixels off */
	private static float snap(float v, float room) {
		v = CrewHud.clamp(v);
		for (float t : new float[]{0f, 0.5f, 1f}) if (Math.abs(v - t) * room < 6) return t;
		return v;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent e) {
		if (dragging) { dragging = false; return true; }
		return super.mouseReleased(e);
	}

	@Override
	public void onClose() {
		CrewHud.set(on, x, y);
		this.minecraft.gui.setScreen(prev);
	}
}
