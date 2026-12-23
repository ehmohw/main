package net.blackmarket.companion.life;

import net.blackmarket.companion.body.Crew;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * THE BOOK ON ITS LECTERN, kept. The owner: "Followers should be able to edit or remove pages beyond the first 3 on their lectern. I've noticed Emma hasnt written anything new after page 3. Or edited any of the first 3 pages in a while. You could give
 * them a vast array of things to write about in these books." It used to be four pages made afresh, from four spare lines each. Now the pages are kept with the room (Home.book): twice a day it writes one or two more (diary.txt, and thanks, wishes and
 * secrets from notes.txt), and goes back over the old ones - adds a word, crosses one out, tears one out. And somebody else may write in it (Pranks).
 */
final class Diary {
	private Diary() {}

	/** by: who wrote it, if it wasn't the one whose book it is */
	static final class Page { String t = "", ps = "", by = ""; boolean cut; }
	private static final int MOST = 32;

	static List<Component> write(Rooms.Live l, List<String> fresh, String you, int pron) {
		var rng = ThreadLocalRandom.current();
		String k = l.r.key;
		List<Page> b = l.h.book;
		if (b.isEmpty() || rng.nextInt(6) == 0) { Page p = page(Rooms.with(Dangers.word(k, "n.open"), "{you}", you)); if (b.isEmpty()) b.add(p); else b.set(0, p); }
		// ---- the old pages first
		boolean forged = false;
		for (Page p : b) if (!p.by.isEmpty() && !p.cut) { p.cut = true; p.ps = fill(l, Dangers.word(k, "pr.cross"), you); forged = true; }
		if (!forged && b.size() > 2 && rng.nextInt(10) < 7) {
			int i = 1 + rng.nextInt(b.size() - 1), how = rng.nextInt(10);
			Page p = b.get(i);
			if (how < 6 && p.ps.isEmpty()) p.ps = fill(l, Dangers.word(k, "di.ps"), you);
			else if (how < 8 && !p.cut && p.ps.isEmpty()) { p.cut = true; p.ps = fill(l, Dangers.word(k, "di.ps"), you); }
			else if (b.size() > 6) b.remove(i);
		}
		// ---- and what's new
		for (int i = 0; i < Math.min(2, fresh.size()); i++) add(b, Rooms.with(Dangers.word(k, "n.thanks"), "{thing}", Rooms.the(fresh.get(i))));
		int n = b.size() < 4 ? 3 : 1 + rng.nextInt(2);
		for (int tries = 0; n > 0 && tries < 14; tries++) if (add(b, some(l, you, rng.nextInt(100)))) n--;
		while (b.size() > MOST) b.remove(1);
		return bind(l, pron);
	}

	private static String some(Rooms.Live l, String you, int r) {
		String k = l.r.key;
		if (r < 10 && !l.h.wants.isEmpty()) return Rooms.with(Dangers.word(k, "n.wish"), "{thing}", l.h.wants.get(Rooms.rnd(l.h.wants.size())));
		return fill(l, Dangers.word(k, r < 18 ? "n.egg" : r < 40 ? "di.day" : r < 52 ? "di.you" : r < 64 ? "di.other" : r < 82 ? "di.think" : r < 92 ? "di.list" : "di.verse"), you);
	}
	/** {you}, and {other}: somebody it knows from next door, or one of the others you've got */
	private static String fill(Rooms.Live l, String s, String you) {
		if (s == null) return null;
		if (s.contains("{other}")) {
			List<String> all = new ArrayList<>();
			for (Rooms.Live o : Rooms.LIVE.values()) if (o != l && !o.r.key.equals(l.r.key)) all.add(Rooms.info(o.r.key).name());
			if (all.isEmpty()) return null;
			s = s.replace("{other}", all.get(Rooms.rnd(all.size())));
		}
		return s.replace("{you}", you);
	}
	private static Page page(String t) { Page p = new Page(); p.t = t == null ? "" : t; return p; }
	private static boolean add(List<Page> b, String t) {
		if (t == null || t.isBlank()) return false;
		for (Page p : b) if (p.t.equals(t)) return false;
		return b.add(page(t));
	}

	/** (Pranks) a page in l's book by somebody else, passing itself off as l's */
	static void forge(Rooms.Live l, String by, String t) { Page p = page(t); p.by = by; l.h.book.add(Math.max(1, l.h.book.size() - Rooms.rnd(2)), p); Rooms.dirty = true; }

	/** the pages, as they're to be read */
	static List<Component> bind(Rooms.Live l, int pron) {
		List<Component> out = new ArrayList<>();
		Crew.Info own = Rooms.info(l.r.key);
		for (Page p : l.h.book) {
			Crew.Info hand = p.by.isEmpty() || Rooms.info(p.by) == null ? own : Rooms.info(p.by);           // (in its own color of ink, whoever it says it is)
			boolean lines = p.t.contains(" / ");
			String t = say(hand, pron, p.t).replace(" / ", "\n");
			MutableComponent c = Component.literal(t).withStyle(x -> x.withColor(p.cut ? 0x9A8F80 : 0x202020).withStrikethrough(p.cut));
			if (!p.ps.isEmpty()) c.append(Component.literal((lines ? "\n" : "\n\n") + say(own, pron, p.ps)).withStyle(x -> x.withColor(dark(own.color())).withStrikethrough(false)));
			c.append(Component.literal("\n\n~ " + own.name()).withStyle(x -> x.withColor(dark(hand.color())).withStrikethrough(false).withItalic(true)));
			out.add(c);
		}
		return out;
	}
	private static String say(Crew.Info i, int pron, String s) { return Kin.fix(i.key(), Pron.fill(s, pron)); }
	private static int dark(int c) { return ((c >> 16 & 255) * 55 / 100) << 16 | ((c >> 8 & 255) * 55 / 100) << 8 | (c & 255) * 55 / 100; }
}
