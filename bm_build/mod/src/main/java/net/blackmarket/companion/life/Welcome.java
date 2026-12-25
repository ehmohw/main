package net.blackmarket.companion.life;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 3.7p: WHO COMES TO CALL. Two of the owner's yeses.
 *   A HOUSEWARMING   the first day or so in a new room, the neighbors come round, one after another, each with something of its own making (paper, a keepsake: worth nothing), and an opinion.
 *   YOUR USUAL HOUR  call on somebody at the same time of day, most days, and it gets to expect you: there's a mug put out. Don't come, and nobody's hurt: next time, you hear what you missed.
 * Lines: homelife.txt (hw.*, rg.*). Nothing here is ever held against you.
 */
final class Welcome {
	private Welcome() {}

	// ================================================================ a housewarming
	private static final Map<Rooms.Live, String> BRING = new HashMap<>();
	private static final Map<Rooms.Live, Props.Prop> MUGS = new HashMap<>();
	private static int next;
	static void stopping() { BRING.clear(); for (Props.Prop m : MUGS.values()) m.discard(); MUGS.clear(); next = 0; }

	/** (Rooms.find) a room of its own, or a new one */
	static void moved(Rooms.Home h) { long day = Ties.today(); if (h.warmDay >= 0 && day < h.warmDay + 10) return; h.warmDay = day; h.warmBy.clear(); Rooms.dirty = true; }

	/** (Town, every other second, by day) */
	static boolean warm(ServerLevel lv, List<Rooms.Live> home, boolean asked) {
		if (Life.now < next && !asked) return false;
		for (Rooms.Live l : home) {
			if (l.h.warmDay < 0 || Ties.today() > l.h.warmDay + 1 || !l.h.moved || l.h.warmBy.size() >= 5 || !Town.idle(l) || BRING.containsValue(l.id) || Quiet.on(l)) continue;
			List<Rooms.Live> can = new ArrayList<>(home); Collections.shuffle(can);
			for (Rooms.Live o : can) {
				if (o == l || l.h.warmBy.contains(o.r.key) || BRING.containsKey(o) || !Town.could(o) || !Town.near(o, l) || !Dangers.has(o.r.key, "hw.in") || Ties.out(UUID.fromString(l.r.owner), o.r.key, l.r.key) || !(Life.STATES.get(o.host) instanceof Life.S st) || !Duo.able(st)) continue;
				boolean y; Town.asking = true; try { y = Rooms.callOn(lv, o, st, null, l); } finally { Town.asking = false; }
				if (!y) continue;
				BRING.put(o, l.id); next = Life.now + 500 + Rooms.rnd(700); Town.last = ", " + o.r.key + " to " + l.r.key + "'s";
				Duo.later(1, () -> { if (o.host != null) RoomLife.hold(o, look(gift(o)), 1200, "", false); });
				return true;
			}
		}
		return false;
	}
	/** "pumpkin_pie=a pie I only dropped once" */
	private static String gift(Rooms.Live o) { return Dangers.LINES.get(o.r.key).get("hw.gift").get(0); }
	private static String look(String g) { String x = g.split("=", 2)[0]; return x.contains(":") ? x : "minecraft:" + x; }

	/** (Rooms.visit, as it comes in) what it says, if it's come with something; null: it's only a visit */
	static String in(ServerLevel lv, Rooms.Live l, Rooms.Live o) {
		String to = BRING.remove(l);
		if (to == null || !to.equals(o.id)) return null;
		String[] g = gift(l).split("=", 2);
		if (!o.h.warmBy.contains(l.r.key)) o.h.warmBy.add(l.r.key);
		o.warm = l.r.key; Rooms.dirty = true;
		Props.Prop x = l.prop;
		Duo.later(90, () -> {
			if (o.host == null || l.host == null) return;
			if (x != null && !x.done && x == l.prop) { Props.give(x, o.host, new Vec3(0, o.host.getBbHeight() * 0.7, 0.45)); x.dur = Life.now - x.t0 + 90; l.prop = null; }
			Life.particles(o.host, "minecraft:happy_villager", 5);
			String n = g[1].replaceFirst("^(a|an|some) ", "");
			Hobbies.keep(lv, o, look(gift(l)), Character.toUpperCase(n.charAt(0)) + n.substring(1), "hw" + l.r.key, "From " + Ties.name(l.r.key) + ", on moving day.");
			if (Life.STATES.get(l.host) instanceof Life.S a && Life.STATES.get(o.host) instanceof Life.S b) Ties.closer(UUID.fromString(o.r.owner), a, b, 10);
		});
		String w = Ties.word(l.r.key, "hw.in", o.r.key);
		return w == null ? null : Rooms.with(w, "{gift}", g[1]);
	}
	/** (Rooms.visit, the answer) */
	static String thanks(Rooms.Live o, Rooms.Live l) { if (o.warm == null || !o.warm.equals(l.r.key)) return null; o.warm = null; return Ties.word(o.r.key, "hw.ta", l.r.key); }

	// ================================================================ your usual hour
	private static final int WATCH = 3000;                                    // (an eighth of a day)
	private static final String[] WHEN = { "in the early morning", "in the morning", "around noon", "in the afternoon", "around sundown", "in the evening", "late at night", "before dawn" };
	private static int watch() { return (int) (Life.server.overworld().getDefaultClockTime() % 24000L / WATCH); }
	/** which of the day's eight watches it looks out for you in; -1: you come when you come */
	static int usual(Rooms.Home h) { int b = -1; for (int i = 0; i < h.hours.length; i++) if (h.hours[i] >= 4 && (b < 0 || h.hours[i] > h.hours[b])) b = i; return b; }
	/** (Town.page) */
	static String page(Rooms.Live l) { int u = l.h == null ? -1 : usual(l.h); return u < 0 ? null : "Expects you " + WHEN[u] + "."; }

	/** (RoomDays.presence) you've walked in */
	static void came(Rooms.Live l, ServerPlayer p) {
		int w = watch(); long day = Ties.today(); Rooms.Home h = l.h;
		if (h.hourLast[w] != day) { h.hourLast[w] = day; h.hours[w] = Math.min(9, h.hours[w] + 2); Rooms.dirty = true; }
		if (l.host == null || l.visiting != null || !(Life.STATES.get(l.host) instanceof Life.S st) || st.lying != 0) return;
		Props.Prop m = MUGS.remove(l);
		if (m != null || w == usual(h) && h.setDay == day && h.metDay != day) {
			h.metDay = day; h.missed = false; Rooms.dirty = true;
			if (m != null && !m.done) { Life.at(m.e, "particle minecraft:heart ~ ~0.3 ~ 0.1 0.1 0.1 0 2"); m.discard(); }
			st.lookId = p.getId(); st.lookUntil = Life.now + 140;
			if (!RoomLife.petLike(l.r.key)) Life.at(p, "playsound minecraft:entity.generic.drink neutral @s ~ ~ ~ 0.5 1.2");
			RoomDays.owe(p, l.host, l.r.key, "rg.wait", "happy");
			if (l.r.owner.equals(p.getUUID().toString())) { Rooms.bond(l, st, p, 2); Hearts.feel(st, 6); }
			return;
		}
		if (!h.missed) return;
		h.missed = false; Rooms.dirty = true;
		String line = Dangers.word(l.r.key, "rg.miss");
		if (line != null) RoomDays.owe(p, l.host, l.r.key, null, "happy", Rooms.with(line, "{what}", h.lately.isEmpty() ? "a nice quiet evening" : h.lately));
	}
	/** (RoomLife, Outlook) what they did, for anybody who missed it */
	static void did(Rooms.Live l, String what) { if (l.h != null && !what.isEmpty()) { l.h.lately = what; Rooms.dirty = true; } }
	static String called(String kind) {
		return switch (kind) { case "gossip" -> "a good long gossip"; case "tale" -> "story time"; case "tea" -> "a tea party"; case "eat", "meal" -> "a big supper"; case "books" -> "the book club"; case "dance" -> "a dance party"; case "fit" -> "everybody doing jumping jacks"; case "game" -> "a card game";
			case "bday" -> "a birthday party"; case "band" -> "band practice"; case "pillow" -> "a pillow fight"; case "ghost" -> "ghost stories"; case "gifts" -> "the presents"; case "newyear" -> "the countdown"; case "recall" -> "some old stories"; case "trick" -> "the trick-or-treaters"; default -> ""; };
	}

	/** (Town, every other second) the day's turned; it's nearly time; or it's gone by */
	static void tick(ServerPlayer p, ServerLevel lv, List<Rooms.Live> home) {
		long day = Ties.today(); int w = watch();
		for (Rooms.Live l : home) {
			Rooms.Home h = l.h;
			if (h.hourDay != day) { if (h.hourDay >= 0) for (int i = 0; i < h.hours.length; i++) h.hours[i] = Math.max(0, h.hours[i] - 1); h.hourDay = day; Rooms.dirty = true; }
			int u = usual(h); Props.Prop m = MUGS.get(l);
			if (m != null && (m.done || m.e == null || m.e.isRemoved())) { MUGS.remove(l); m = null; }
			if (m != null && !RoomLife.petLike(l.r.key) && Life.now % 80 < 20) Life.at(m.e, "particle minecraft:campfire_cosy_smoke ~ ~0.15 ~ 0.02 0.02 0.02 0.002 1");
			if (u != w) {
				if (m != null) { m.discard(); MUGS.remove(l); }
				if (h.setDay == day && h.metDay != day && !h.missed && w == (u + 1) % 8) { h.missed = true; h.metDay = day; Rooms.dirty = true; }
				continue;
			}
			if (h.setDay == day || h.metDay == day || !l.r.owner.equals(p.getUUID().toString()) || l.scan.cells.contains(p.blockPosition()) || !(Life.STATES.get(l.host) instanceof Life.S st) || l.visiting != null || !Duo.able(st)) continue;
			expect(lv, l, st);
		}
		MUGS.entrySet().removeIf(e -> { if (Rooms.LIVE.get(e.getKey().id) == e.getKey() && e.getKey().host != null) return false; e.getValue().discard(); return true; });
	}
	static boolean expect(ServerLevel lv, Rooms.Live l, Life.S st) {
		l.h.setDay = Ties.today(); l.h.metDay = -1; Rooms.dirty = true;
		// (by a seat, if there is one; or by the frame)
		Vec3 by = !l.scan.perches.isEmpty() ? l.scan.perches.get(Rooms.rnd(l.scan.perches.size())).at() : new Vec3(l.r.x + 0.5, l.r.y, l.r.z + 0.5);
		BlockPos best = null; double bd = 1e9;
		for (BlockPos b : l.scan.stands) { double d = Vec3.atBottomCenterOf(b).distanceToSqr(by); if (d < bd) { bd = d; best = b; } }
		return best != null && RoomLife.expect(l, st, best);
	}
	/** (RoomLife, when it's got there) down it goes */
	static void set(ServerLevel lv, Rooms.Live l, BlockPos b) {
		Props.Prop old = MUGS.remove(l); if (old != null) old.discard();
		String item = !RoomLife.petLike(l.r.key) ? "bm:coffee_mug" : switch (l.r.key) { case "bender" -> "minecraft:bone"; case "henry", "nia", "bones" -> "minecraft:cod"; case "gdoodle" -> "minecraft:wheat_seeds"; case "gem" -> "minecraft:amethyst_shard"; default -> "minecraft:redstone"; };
		Props.Prop m = Seat.prop(lv, new Vec3(b.getX() + 0.28, b.getY() + 0.13, b.getZ() + 0.28), 30, Props.stack(item));
		if (m == null) return;
		m.landed = true; Seat.turn(m.e, new org.joml.Quaternionf(), 0.28f, 0); MUGS.put(l, m);
		Life.at(m.e, "playsound minecraft:block.decorated_pot.place neutral @a[distance=..10] ~ ~ ~ 0.5 1.5");
	}
}
