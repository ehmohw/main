package net.blackmarket.companion.life;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * [feet] TUNABLE HYPNO-TRON CHANNELS & GROUP TRANCE BAREFOOT BEHAVIORS.
 * Channels (cycled via Sneak + Right-Click or tuned via vanilla item):
 *   0: Classic Swirl (slip/kick shoes & socks off in front of TV, or half-off flip-flop/slipper dangle)
 *   1: Beach Vacation (Sand / Nautilus Shell — ocean audio, sunbathing pose, beach-trance murmurs)
 *   2: Spa / Pedicure Infomercial (Pink Dye / Honey / Amethyst — synced foot care & hypnotic purple/lavender polish)
 *   3: Synchronized Tiptoe / Ballet (Feather / Music Disc — unison barefoot tiptoe-march & pitter-patter)
 *   4: "Barefoot & Hypnotized..." (Soul Lantern — repetitive barefoot posing that increases barefoot frequency & permanence)
 * Strictly gated by RoomShoes.disabled() (/bmcompanion lounge off) and removed whole by bombs_away.py.
 */
final class HypnoFeet {
	private HypnoFeet() {}

	static final int CH_CLASSIC = 0, CH_BEACH = 1, CH_SPA = 2, CH_BALLET = 3, CH_BAREHYP = 4;
	private static final String[] NAMES = {
		"Classic Swirl",
		"Beach Vacation",
		"Spa & Pedicure Infomercial",
		"Synchronized Tiptoe Ballet",
		"Barefoot & Hypnotized..."
	};
	private static final int[] COLORS = { 0xC8A0FF, 0x8CE8FF, 0xFFB0E8, 0xFFE488, 0xE298FF };

	private static final class Entry {
		Life.S st; Display.ItemDisplay tv; UUID owner; int ch, since = Life.now, nextLine, nextPerm;
		boolean unshoed, dangling, appliedSpa;
	}
	private static final Map<TamableAnimal, Entry> TRANCED = new WeakHashMap<>();
	private static final Map<Display.ItemDisplay, Integer> WAVE_AT = new WeakHashMap<>();
	private static final Set<TamableAnimal> WAKING = java.util.Collections.newSetFromMap(new WeakHashMap<>());

	static void stopping() { clearAll(); }
	static int clearAll() {
		int n = TRANCED.size();
		TRANCED.clear(); WAVE_AT.clear(); WAKING.clear();
		return n;
	}

	static int channel(Display.ItemDisplay tv) {
		if (tv == null || tv.isRemoved()) return CH_CLASSIC;
		CustomData c = tv.getSlot(0).get().get(DataComponents.CUSTOM_DATA);
		return c == null ? CH_CLASSIC : Math.floorMod(c.copyTag().getIntOr("ch", 0), NAMES.length);
	}

	private static void setChannel(ServerPlayer p, Display.ItemDisplay tv, int ch) {
		ItemStack it = tv.getSlot(0).get().copy();
		CustomData c = it.get(DataComponents.CUSTOM_DATA);
		CompoundTag t = c == null ? new CompoundTag() : c.copyTag();
		t.putInt("ch", ch);
		it.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
		tv.getSlot(0).set(it);
		Life.at(tv, "playsound minecraft:block.note_block.chime neutral @a[distance=..12] ~ ~ ~ 0.6 " + (1.0f + ch * 0.14f));
		p.sendOverlayMessage(Component.literal("Hypno-Tron Channel: " + NAMES[ch]).withColor(COLORS[ch]));
	}

	static boolean stuck(TamableAnimal f) { return f != null && TRANCED.containsKey(f); }

	/** (Hypno.toggle) Sneak+Right-Click cycles channel; Right-Click with tuning item selects directly. True = handled tuning (don't toggle power). */
	static boolean tune(ServerPlayer p, ServerLevel lv, Display.ItemDisplay tv, ItemStack held) {
		if (RoomShoes.disabled()) return false;
		String path = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(held.getItem()).getPath();
		int pick = -1;
		if (held.is(Items.SAND) || held.is(Items.NAUTILUS_SHELL)) pick = CH_BEACH;
		else if (path.equals("pink_dye") || held.is(Items.HONEY_BOTTLE) || held.is(Items.AMETHYST_SHARD)) pick = CH_SPA;
		else if (held.is(Items.FEATHER) || held.has(DataComponents.JUKEBOX_PLAYABLE)) pick = CH_BALLET;
		else if (held.is(Items.SOUL_LANTERN)) pick = CH_BAREHYP;
		else if (p.isShiftKeyDown()) pick = (channel(tv) + 1) % NAMES.length;
		if (pick < 0) return false;
		setChannel(p, tv, pick);
		// Update any currently tranced followers watching this TV to the new channel!
		for (Entry e : TRANCED.values()) if (e.tv == tv) { e.ch = pick; e.nextLine = Life.now + 40; e.appliedSpa = false; }
		return true;
	}

	/** (Barefoot.dress / Footwear.leg) is f lazily dangling a flip-flop or slipper half-off while entranced? */
	static boolean dangling(TamableAnimal f) {
		if (RoomShoes.disabled() || f == null) return false;
		Entry e = TRANCED.get(f);
		return e != null && e.dangling;
	}

	/** (Hypno.tick) called whenever a follower enters deep trance at a Hypno-Tron */
	static void enter(Life.S st, Display.ItemDisplay tv, UUID owner) {
		if (RoomShoes.disabled() || st == null || !Barefoot.goes(st.r.key)) return;
		Entry e = new Entry();
		e.st = st; e.tv = tv; e.owner = owner; e.ch = channel(tv);
		e.nextLine = Life.now + 70; e.nextPerm = Life.now + 600;
		TRANCED.put(st.f, e);
		applyTranceFootwear(e);
	}

	private static void applyTranceFootwear(Entry e) {
		TamableAnimal f = e.st.f;
		if (!(f.level() instanceof ServerLevel lv) || e.owner == null) return;
		String who = e.owner.toString();
		String kind = Footwear.kind(who, e.st.r.key);
		// Channel 0 with flip-flops or slippers: 45% chance to leave them lazily half-dangling off toes instead of kicking off!
		if (e.ch == CH_CLASSIC && !Barefoot.off(f) && (kind.equals("flip") || kind.equals("slipper")) && Life.chance(0.45)) {
			e.dangling = true;
			return;
		}
		e.dangling = false;
		// Otherwise kick shoes (and socks!) off neatly in front of the TV
		if (!Barefoot.off(f) && Barefoot.wearer(e.st.r.key) && Barefoot.can(e.st)) {
			for (int k = 0; k < 8; k++) {
				if (Barefoot.floor(lv, e.st, who, f.position(), f.yBodyRot + 45 * k)) { e.unshoed = true; break; }
			}
		} else if (!Barefoot.off(f) && e.st.r.key.equals("keeper") && Barefoot.can(e.st)) {
			Barefoot.never(e.st, who, false);
			e.unshoed = true;
		}
		// Slip socks off too so bare feet are visible during trance channels!
		if (Barefoot.off(f) && Barefoot.sock(f) != null && !Barefoot.posed(f)) {
			Barefoot.sockNow(f, null);
		}
	}

	/** (Hypno.tick) called when a follower is roused from Hypno-Tron trance */
	static void rouse(ServerPlayer p, Life.S st) {
		Entry e = st == null ? null : TRANCED.remove(st.f);
		if (e == null || RoomShoes.disabled() || st.f.isRemoved()) return;
		TamableAnimal f = st.f;
		if (e.unshoed && Barefoot.off(f)) {
			WAKING.add(f);
			// Pause & look straight down at their bare feet / shoe pile!
			f.getLookControl().setLookAt(f.getX(), f.getY() - 0.8, f.getZ(), 45, 45);
			Life.face(f, st.r, "surprised", 80);
			if (p != null && p.level() == f.level() && p.distanceTo(f) < 16) {
				String line = Barefoot.word(st.r.key, "hy.wake");
				if (line != null && !line.isEmpty()) Words.say(p, f, line, Chatter.Kind.REACT, "surprised", "tilt");
			}
			// After 45 ticks, slip shoes back on unless Channel 4 permanence is high (>= 4)
			int hb = e.owner == null ? 0 : RoomShoes.hypnoBare(e.owner.toString(), st.r.key);
			Duo.later(45, () -> {
				WAKING.remove(f);
				if (f.isRemoved() || !f.isAlive() || !Barefoot.off(f)) return;
				if (hb < 4 && Barefoot.wearer(st.r.key)) Barefoot.wearAgain(f);
			});
		}
	}

	/** (Barefoot.tick) run per-channel visuals, audio, stadium-wave toe wiggles, and Channel 4 permanence */
	static void tick() {
		if (RoomShoes.disabled()) { if (!TRANCED.isEmpty()) clearAll(); return; }
		if (TRANCED.isEmpty()) return;

		Map<Display.ItemDisplay, List<Entry>> byTv = new HashMap<>();
		for (var it = TRANCED.entrySet().iterator(); it.hasNext(); ) {
			var kv = it.next();
			TamableAnimal f = kv.getKey();
			Entry e = kv.getValue();
			if (f.isRemoved() || !f.isAlive() || !Trance.on(f) || e.tv == null || e.tv.isRemoved()) { it.remove(); continue; }
			byTv.computeIfAbsent(e.tv, k -> new ArrayList<>()).add(e);
			tickEntry(e);
		}

		// Synced "Stadium Wave" Toe-Wiggles across 2-4 barefoot followers watching the same TV!
		for (var kv : byTv.entrySet()) {
			Display.ItemDisplay tv = kv.getKey();
			List<Entry> group = kv.getValue();
			group.removeIf(e -> !Barefoot.off(e.st.f) || !Barefoot.bare(e.st.f));
			if (group.size() < 2) continue;
			int nextW = WAVE_AT.getOrDefault(tv, 0);
			if (Life.now < nextW) continue;
			WAVE_AT.put(tv, Life.now + 95);
			// Order left-to-right across TV front axis
			double y = Math.toRadians(tv.getYRot());
			double sx = Math.cos(y), sz = Math.sin(y);
			group.sort(Comparator.comparingDouble(e -> (e.st.f.getX() - tv.getX()) * sx + (e.st.f.getZ() - tv.getZ()) * sz));
			long base = tv.level().getGameTime() % 100000L;
			for (int i = 0; i < Math.min(4, group.size()); i++) {
				Barefoot.syncWiggle(group.get(i).st.f, (base + i * 6L) % 100000L, ShoePose.WIGGLE * 2, ShoePose.MODE_SPLAY);
			}
		}
	}

	private static void tickEntry(Entry e) {
		TamableAnimal f = e.st.f;
		if (!(f.level() instanceof ServerLevel lv)) return;
		ServerPlayer p = e.owner == null || Life.server == null ? null : Life.server.getPlayerList().getPlayer(e.owner);
		boolean hear = p != null && p.level() == lv && p.distanceTo(f) < 16 && !Chatter.hushed(p);
		SitPose.Rig rig = Seat.part(f, "legr") instanceof Display.ItemDisplay leg ? Barefoot.rig(e.st.r.key, Seat.plain(leg)) : SitPose.of(e.st.r.key, false);

		switch (e.ch) {
			case CH_CLASSIC -> {
				if (Life.now % 80 == 0 && Barefoot.off(f) && Barefoot.bare(f)) Barefoot.wiggle(f, 2, ShoePose.MODE_NORMAL);
			}
			case CH_BEACH -> {
				if (Life.now % 90 == 10) Life.at(e.tv, "playsound minecraft:entity.boat.paddle_water ambient @a[distance=..14] ~ ~ ~ 0.25 0.7");
				if (rig != null && Life.now % 60 == 0 && !Barefoot.posed(f)) Life.gesture(f, ShoePose.name("rest", rig), 80, -1);
				if (Life.now >= e.nextLine) {
					e.nextLine = Life.now + 220 + Rooms.rnd(180);
					if (hear) Words.say(p, f, Barefoot.word(e.st.r.key, "hy.beach"), Chatter.Kind.REACT, "happy", "");
				}
			}
			case CH_SPA -> {
				if (rig != null && Life.now % 60 == 0 && !Barefoot.posed(f)) Life.gesture(f, ShoePose.name("nails", rig), 80, -1);
				if (!e.appliedSpa && Life.now - e.since > 120 && e.owner != null && Barefoot.off(f) && Barefoot.bare(f)) {
					e.appliedSpa = true;
					// Matching hypnotic purple-and-lavender two-tone polish!
					RoomShoes.setPolishPublic(e.owner.toString(), e.st.r.key, 0x9B59D0);
					RoomShoes.setSecond(e.owner.toString(), e.st.r.key, 0xD8B4FF);
					Barefoot.redress(f);
					Life.at(f, "particle minecraft:enchant ~ ~0.2 ~ 0.25 0.1 0.25 0.05 8");
				}
				if (Life.now % 35 == 0) Life.at(f, "particle minecraft:cloud ~ ~0.2 ~ 0.2 0.05 0.2 0.01 2");
				if (Life.now >= e.nextLine) {
					e.nextLine = Life.now + 220 + Rooms.rnd(180);
					if (hear) Words.say(p, f, Barefoot.word(e.st.r.key, "hy.spa"), Chatter.Kind.REACT, "happy", "");
				}
			}
			case CH_BALLET -> {
				if (rig != null && Life.now % 45 == 0 && !Barefoot.posed(f)) Life.gesture(f, ShoePose.name("hypballet", rig), 60, -1);
				if (Life.now % 18 == 0) Life.at(f, "playsound minecraft:block.wood.step neutral @a[distance=..12] ~ ~ ~ 0.14 1.85");
				if (Life.now >= e.nextLine) {
					e.nextLine = Life.now + 240 + Rooms.rnd(180);
					if (hear) Words.say(p, f, Barefoot.word(e.st.r.key, "hy.ballet"), Chatter.Kind.REACT, "happy", "");
				}
			}
			case CH_BAREHYP -> {
				if (rig != null && Life.now % 55 == 0 && !Barefoot.posed(f)) Life.gesture(f, ShoePose.name("cross", rig), 75, -1);
				if (Life.now % 50 == 0 && Barefoot.off(f) && Barefoot.bare(f)) Barefoot.wiggle(f, 2, ShoePose.MODE_SPLAY);
				if (Life.now >= e.nextLine) {
					e.nextLine = Life.now + 150 + Rooms.rnd(90);
					if (hear) Words.say(p, f, Barefoot.word(e.st.r.key, "hy.bfhyp"), Chatter.Kind.REACT, "happy", "");
				}
				// Increases barefoot frequency & permanence over time!
				if (e.owner != null && Life.now >= e.nextPerm) {
					e.nextPerm = Life.now + 1000;
					RoomShoes.addHypnoBare(e.owner.toString(), e.st.r.key, 1);
					Life.at(f, "particle minecraft:enchant ~ ~0.4 ~ 0.3 0.2 0.3 0.05 6");
				}
			}
		}
	}
}
