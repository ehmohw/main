package net.blackmarket.companion.menu;

import java.util.ArrayList;
import java.util.List;

/**
 * The clickable places of one frame, as they were drawn: a screen adds each button as it draws it, and a click goes to the
 * last one added under the mouse (the topmost). So what you see is exactly what you can click, with no layout kept twice.
 */
final class Hits {
	record Hit(int x, int y, int w, int h, Runnable left, Runnable right) {
		boolean in(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
	}

	private List<Hit> building = new ArrayList<>(), shown = new ArrayList<>();

	/** start drawing a frame */
	void begin() { building = new ArrayList<>(); }

	/** the frame is drawn: its places are the ones clicks go to */
	void end() { shown = building; }

	void add(int x, int y, int w, int h, Runnable left) { building.add(new Hit(x, y, w, h, left, null)); }

	void add(int x, int y, int w, int h, Runnable left, Runnable right) { building.add(new Hit(x, y, w, h, left, right)); }

	/** a click: true if something took it */
	boolean click(double mx, double my, boolean right) {
		for (int i = shown.size() - 1; i >= 0; i--) {
			Hit h = shown.get(i);
			if (!h.in(mx, my)) continue;
			Runnable r = right ? h.right : h.left;
			if (r == null) return true;           // (on a button, but it has nothing for this click)
			r.run();
			return true;
		}
		return false;
	}
}
