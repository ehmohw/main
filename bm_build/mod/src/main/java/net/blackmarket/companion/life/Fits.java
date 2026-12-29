package net.blackmarket.companion.life;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.TamableAnimal;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * 5.2: WHAT THEY SAY OF THEIR OUTFITS (Outfits). The owner: "Add new dialogs and chatter for them". Whoever's just changed has a word about it: always, the first time it's ever worn that one, and now and then after. Somebody near it may say something back
 * (fx.see), and two of them who are dressed alike have a talk about it (fit_talks.txt), out with you or at home. Lines: fits.txt. All small talk but the first: Chatter has the last word on when.
 */
final class Fits {
	private Fits() {}
	private record Talk(String[] who, String[] fit, List<String[]> says) {}
	private static final List<Talk> TALKS = new ArrayList<>();
	private record Due(String fit, int from) {}
	private static final Map<TamableAnimal, Due> DUE = new WeakHashMap<>();
	private static final Map<UUID, Integer> NEXT = new HashMap<>();
	private static final Map<String, Long> HAD = new HashMap<>();
	private static final Map<String, Long> TOLD = new HashMap<>();
	static void stopping() { DUE.clear(); NEXT.clear(); HAD.clear(); TOLD.clear(); }

	static void init() {
		for (String l : Words.lines("fit_talks.txt")) {
			String[] w = l.split(" \\| "); List<String[]> says = new ArrayList<>();
			for (int i = 2; i < w.length; i++) says.add(new String[] { w[i].substring(0, w[i].indexOf(": ")).trim(), w[i].substring(w[i].indexOf(": ") + 2) });
			String[] f = w[1].trim().split(" "); TALKS.add(new Talk(w[0].trim().split(" "), new String[] { f[0], f.length > 1 ? f[1] : f[0] }, says));
		}
	}
	/** (Outfits) it's just changed into that */
	static void changed(TamableAnimal f, String fit) { if (fit.isEmpty()) DUE.remove(f); else DUE.put(f, new Due(fit, Life.now + 30)); }

	/** who's near enough to hear, of whoever it belongs to */
	private static ServerPlayer near(Life.S st) {
		if (!(st.f.level() instanceof net.minecraft.server.level.ServerLevel lv)) return null;
		for (ServerPlayer p : lv.players()) if (!p.isSpectator() && mine(p, st.f) && p.distanceTo(st.f) < 20) return p;
		return null;
	}
	private static boolean mine(ServerPlayer p, TamableAnimal f) { return f.getOwner() == p || Rooms.yours(p, f); }
	private static String fit(Life.S st) { return Outfits.on(st.f) ? Outfits.now(st.f) : ""; }
	private static boolean can(Life.S st) { return st.f.isAlive() && st.lying == 0 && st.scene == null && st.f.getTarget() == null; }

	/** (Life, once a second) */
	static void tick() {
		for (var e : List.copyOf(DUE.entrySet())) {
			TamableAnimal f = e.getKey(); Due d = e.getValue(); Life.S st = Life.STATES.get(f);
			if (st == null || f.isRemoved() || Life.now > d.from + 1200) { DUE.remove(f); continue; }
			if (Life.now < d.from || !can(st)) continue; ServerPlayer p = near(st); if (p == null) continue;
			Bonds.Memo m = Bonds.of(p.getUUID(), st.r.key); String id = "fit:" + d.fit; boolean first = !m.worn.contains(id); long day = Ties.today(); String told = p.getUUID() + st.r.key + d.fit;
			if (!first && (TOLD.getOrDefault(told, -9L) >= day - 1 || Life.chance(0.35))) { DUE.remove(f); continue; }      // (not each time it goes in and out of the jungle)
			String s = Dangers.word(st.r.key, "fx." + d.fit); if (s == null) { DUE.remove(f); continue; }
			if (!Words.say(p, f, s, first ? Chatter.Kind.ANSWER : Chatter.Kind.REACT, "happy", first ? "spin" : "nod")) continue;
			DUE.remove(f); TOLD.put(told, day); if (first) { m.worn.add(id); Bonds.touch(); }
			if (Life.chance(first ? 0.55 : 0.3)) {                                                    // (and somebody has something to say to that)
				List<Life.S> by = new ArrayList<>(); for (Life.S x : Life.STATES.values()) if (x != st && x.f.level() == f.level() && x.f.distanceTo(f) < 12 && can(x) && mine(p, x.f) && Dangers.has(x.r.key, "fx.see")) by.add(x);
				if (by.isEmpty()) return; Life.S x = by.get(f.getRandom().nextInt(by.size())); String w = Dangers.word(x.r.key, "fx.see"); if (w == null) return; boolean up = x.r.key.equals("sovereign") || x.r.key.equals("glitch"); String n = Rooms.the(st.r.name), o = Outfits.name(d.fit); String line = Rooms.with(w.replace("{outfit}", up ? o.toUpperCase(java.util.Locale.ROOT) : o), "{other}", up ? n.toUpperCase(java.util.Locale.ROOT) : n);
				Duo.later(70, () -> { if (x.f.isAlive() && can(x)) { x.lookId = f.getId(); x.lookUntil = Life.now + 60; Words.say(p, x.f, line, Chatter.Kind.REACT, "happy", "nod"); } });
			}
			return;
		}
		if (Life.now % 200 >= 20) return;
		for (ServerPlayer p : Life.server.getPlayerList().getPlayers()) {
			if (p.isSpectator() || Life.now < NEXT.getOrDefault(p.getUUID(), 600) || !Chatter.quiet(p) || Chatter.hushed(p)) continue;
			Map<String, Life.S> here = new HashMap<>(); for (Life.S st : Life.STATES.values()) if (can(st) && st.f.level() == p.level() && st.f.distanceTo(p) < 16 && mine(p, st.f)) here.putIfAbsent(st.r.key, st);
			List<Talk> l = new ArrayList<>(); long day = Ties.today();
			for (Talk t : TALKS) { Life.S a = here.get(t.who[0]), b = here.get(t.who[1]); if (a == null || b == null || a.f.distanceTo(b.f) > 9 || !fit(a).equals(t.fit[0]) || !t.fit[1].equals("-") && !fit(b).equals(t.fit[1])) continue; if (HAD.getOrDefault(p.getUUID() + t.says.get(0)[1], -9L) < day - 2) l.add(t); }
			if (l.isEmpty() || !Life.chance(0.4)) continue;
			Talk t = l.get(p.getRandom().nextInt(l.size())); HAD.put(p.getUUID() + t.says.get(0)[1], day); NEXT.put(p.getUUID(), Life.now + 3600);
			Life.S a = here.get(t.who[0]), b = here.get(t.who[1]); a.lookId = b.f.getId(); b.lookId = a.f.getId(); a.lookUntil = b.lookUntil = Life.now + 60 * t.says.size();
			for (String[] s : t.says) Words.say(p, here.get(s[0]).f, s[1], Chatter.Kind.PACK, "", "");
		}
	}
}
