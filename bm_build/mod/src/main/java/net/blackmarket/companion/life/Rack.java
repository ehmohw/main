package net.blackmarket.companion.life;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * [feet] WHAT'S ON THE RACK. The owner: "ensure sandals and flip flops appear on the shoe rack once unlocked. Followers will choose one of the 3 pairs to wear when visiting someone. Sole imprints can be seen forming on the sandals/flip flops after
 * being used. They too can be cleaned, as the socks can. Players can take them off of the shelf and hand them to the follower to clean and reset. (This can be done at the cauldron, same for dirty socks). The shoes must always end up back on the rack.
 * If something happens to interrupt it (like getting summoned or someone visiting) the shoes will pop back on the rack. If they stay in the player's inventory for too long, the follower will 'get a new pair'."
 *   Every pair that isn't on its feet stands here: its own shoes, sandals, flip-flops, and slippers if there's still room (one place is always kept for the pair it has on). The pair it's just taken off is Barefoot's own to show.
 */
final class Rack {
	private Rack() {}
	static final String BOX = "bm.hrack";
	private static final String[] ORDER = { "", "sandal", "flip", "slipper", "lace" };
	private static final String[] ORDER_MALE = { "", "loafer", "slipper", "rain", "snow" };
	private static final String[] ORDER_DRY = { "", "loafer", "slipper", "snow" };
	private static String[] order(String owner, String key) { return Footwear.dry(key) ? ORDER_DRY : Barefoot.isMaleFoot(owner, key) ? ORDER_MALE : ORDER; }
	private static final Map<String, String> CALLED = Map.ofEntries(Map.entry("trek", "Adventure Boots"), Map.entry("", "Shoes"), Map.entry("sandal", "Sandals"), Map.entry("flip", "Flip-Flops"), Map.entry("slipper", "Slippers"), Map.entry("lace", "Lace-Up Sandals"), Map.entry("loafer", "Loafers"), Map.entry("rain", "Rain Boots"), Map.entry("snow", "Snow Boots"));
	/** how long somebody can keep them, and how much walking shows: in ticks, and in seconds on its feet */
	private static final long KEPT = 6000; private static final int[] TREAD = { 120, 420, 1000 };
	private static final class Stood { String kind, leg; int mud; BlockPos rack; int slot; final Props.Prop[] shoe = new Props.Prop[2]; Interaction box; }
	private static final Map<Rooms.Live, List<Stood>> UP = new HashMap<>();
	/** in the wash (id|kind): whose */
	private static final Map<String, Rooms.Live> WASH = new HashMap<>();
	/** 4.1g: Prevent infinite bond spam from repeatedly picking shoes off the rack and putting them back (max once per in-game day per follower). */
	private static final Map<String, Long> BOND_DAY = new HashMap<>();
	static void stopping() { for (List<Stood> l : UP.values()) l.forEach(Rack::gone); UP.clear(); WASH.clear(); BOND_DAY.clear(); }

	private static String id(Rooms.Live l) { return l.r.owner + "|" + l.r.key; }
	private static void gone(Stood s) { for (Props.Prop p : s.shoe) if (p != null) p.discard(); if (s.box != null) s.box.discard(); }
	/** (RoomShoes.rack) somebody's shoes are on it, or were just now */
	static boolean stood(BlockPos b) { for (List<Stood> l : UP.values()) for (Stood s : l) if (s.rack.equals(b)) return true; return Barefoot.racked(b); }
	/** (Barefoot.free) one of these is there */
	static boolean at(ServerLevel lv, BlockPos b, int slot) { for (var e : UP.entrySet()) for (Stood s : e.getValue()) if (s.shoe[0] != null && s.slot == slot && s.rack.equals(b) && s.shoe[0].e != null && s.shoe[0].e.level() == lv) return true; return false; }

	static int mud(String id, String kind) { int n = RoomShoes.data.tread.getOrDefault(id + "|" + kind, 0), g = 0; while (g < TREAD.length && n > TREAD[g]) g++; return kind.equals("slipper") || kind.isEmpty() ? 0 : g; }
	static boolean away(String id, String kind) { return RoomShoes.data.out.containsKey(id + "|" + kind) || WASH.containsKey(id + "|" + kind) || Footwear.spare(id + "|" + kind); }
	/** (Footwear) one of them, in its hands */
	static ItemStack look(String id, String kind) { return model(kind, RoomShoes.data.leg.getOrDefault(id, "em_legr").replace("_legl", "_legr"), mud(id, kind)); }
	record Place(BlockPos rack, int slot) {}
	/** where the next pair goes: inside, reserving 1 slot for this follower's own worn pair if still on; or else on top (null: there's no room) */
	static Place place(ServerLevel lv, Rooms.Live l) { return place(lv, l, false); }
	static Place place(ServerLevel lv, Rooms.Live l, boolean topFirst) {
		if (topFirst) {
			for (BlockPos b : RoomShoes.shelves(lv, l)) for (int i = 3; i < 6; i++) if (Barefoot.empty(lv, b, i)) return new Place(b, i);
		}
		int keep = Barefoot.wearer(l.r.key) && !(l.host != null && Barefoot.pair(l.host) != null) ? 1 : 0;
		int free = 0; Place at = null;
		for (BlockPos b : RoomShoes.shelves(lv, l)) for (int i = 0; i < 3; i++) if (Barefoot.empty(lv, b, i)) { free++; if (at == null) at = new Place(b, i); }
		if (at != null && free > keep) return at;
		for (BlockPos b : RoomShoes.shelves(lv, l)) for (int i = 3; i < 6; i++) if (Barefoot.empty(lv, b, i)) return new Place(b, i);
		return null;
	}
	private static final java.util.regex.Pattern OPEN = java.util.regex.Pattern.compile("(sandal|flip|lace)off_");
	/** (7.4c, the owner: "toe prints aren't visible on open toed shoes with grime": a pair off its feet took its leg's clean floats with it, and only the ones on the shelf were ever trodden in) m, that's just come off id's feet: with its prints in it */
	static ItemStack trod(ItemStack it, String m, String id) { var x = OPEN.matcher(m); if (it.isEmpty() || !x.find()) return it; int g = mud(id, x.group(1)); return g == 0 ? it : dirt(it, g); }
	static ItemStack dirt(ItemStack it, int mud) { Float[] f = new Float[12]; java.util.Arrays.fill(f, 0f); f[11] = (float) mud; it.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(f), List.of(), List.of(), List.of())); return it; }
	private static String modelName(String kind, String leg) {
		if (kind.isEmpty()) {
			if (Seat.has("shoeonly_" + leg)) return "shoeonly_" + leg;
			if (Seat.has("shoe_" + leg)) return "shoe_" + leg;
			return null;
		}
		String m = kind + "off_" + leg;
		return Seat.has(m) ? m : null;
	}
	private static ItemStack model(String kind, String leg, int mud) {
		String m = modelName(kind, leg);
		return m == null ? ItemStack.EMPTY : dirt(Props.stack("bm:" + m), mud);
	}

	/** (Footwear.racks: every other second) */
	static void keep(ServerLevel lv, Rooms.Live l, boolean up) {
		String id = id(l); List<Stood> have = UP.computeIfAbsent(l, k -> new ArrayList<>());
		String rRole = Barefoot.legRole(l.r.key, 0);
		if (l.host != null && Seat.part(l.host, rRole) instanceof net.minecraft.world.entity.Display.ItemDisplay d) { String m = Seat.plain(d); if ((Seat.has("sandaloff_" + m) || Seat.has("loaferoff_" + m)) && !m.equals(RoomShoes.data.leg.put(id, m))) RoomShoes.dirty = true; }
		if (l.r.key.equals("keeper")) RoomShoes.data.leg.put(id, "kb_legr");
		String leg = RoomShoes.data.leg.get(id);
		if (!up || leg == null || RoomShoes.disabled() || !RoomShoes.data.open.contains(id)) { have.forEach(Rack::gone); UP.remove(l); return; }
		String now = Footwear.kind(l.r.owner, l.r.key), right = leg.replace("_legl", "_legr").replace("_shinl", "_shinr");
		String leftModel = right.replace("_legr", "_legl").replace("_shinr", "_shinl");
		Barefoot.Pair pair = l.host == null ? null : Barefoot.pair(l.host); boolean off = pair != null && pair.rack != null;
		String[] ord = order(l.r.owner, l.r.key);
		List<BlockPos> mine = RoomShoes.shelves(lv, l);
		Set<String> want = new HashSet<>(List.of(ord));
		want.removeIf(k -> k.equals(now) || away(id, k) || k.isEmpty() && Barefoot.none(l.r.key) || k.equals("lace") && !RoomShoes.data.lace.contains(id) || modelName(k, right) == null || modelName(k, leftModel) == null);
		have.removeIf(s -> {
			boolean cur = s.kind.equals(now);
			boolean ok = cur ? off && s.box != null && !s.box.isRemoved() && s.rack.equals(pair.rack) && s.slot == pair.slot && s.shoe[0] == null : want.contains(s.kind) && s.leg.equals(right) && s.mud == mud(id, s.kind) && mine.contains(s.rack) && s.shoe[0] != null && s.shoe[0].e != null && !s.shoe[0].e.isRemoved() && s.box != null && !s.box.isRemoved()
				&& !(l.r.key.equals("leo") && s.kind.isEmpty() && s.slot < 3 && lv.getBlockState(s.rack.above()).isAir())
				&& RoomShoes.low(lv, s.rack) && (s.slot > 2 ? lv.getBlockState(s.rack.above()).isAir() : ((net.minecraft.world.level.block.entity.ShelfBlockEntity) lv.getBlockEntity(s.rack)).getItem(s.slot).isEmpty()) && !(off && s.rack.equals(pair.rack) && s.slot == pair.slot);
			if (!ok) gone(s); return !ok;
		});
		if (off && have.stream().noneMatch(s -> s.kind.equals(now)) && !Barefoot.posed(l.host)) { Stood s = new Stood(); s.kind = now; s.leg = right; s.rack = pair.rack; s.slot = pair.slot; box(lv, s); have.add(s); }      // (the pair Barefoot's showing: only something to click on)
		for (String k : ord) {
			if (!want.contains(k) || have.stream().anyMatch(s -> s.kind.equals(k))) continue;
			boolean topFirst = l.r.key.equals("leo") && k.isEmpty();
			if (!(place(lv, l, topFirst) instanceof Place at)) break;
			Stood s = new Stood(); s.kind = k; s.leg = right; s.mud = mud(id, k); s.rack = at.rack; s.slot = at.slot;
			Barefoot.display(lv, SitPose.rig(l.r.key, right), at.rack, at.slot, right, j -> model(k, j == 0 ? right : leftModel, s.mud), s.shoe);
			if (s.shoe[0] == null) continue;
			if (!k.isEmpty()) box(lv, s); else { s.box = null; }
			if (s.box == null) box(lv, s);
			have.add(s);
		}
	}
	private static void box(ServerLevel lv, Stood s) {
		Vec3 v = Barefoot.middle(lv, s.rack, s.slot);
		s.box = net.minecraft.world.entity.EntityTypes.INTERACTION.create(lv, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
		if (s.box != null) { s.box.addTag(BOX); s.box.setPos(v.x, v.y, v.z); s.box.setWidth(0.3f); s.box.setHeight(0.4f); lv.addFreshEntity(s.box); }
	}
	/** (Footwear.racks) the ones that are walked about in; the ones that are out too long; and any that are left over */
	static void tick() {
		UP.entrySet().removeIf(e -> { if (Rooms.LIVE.get(e.getKey().id) == e.getKey()) return false; e.getValue().forEach(Rack::gone); return true; });
		for (Entity e : List.copyOf(net.blackmarket.companion.body.Present.watched(BOX))) if (UP.values().stream().noneMatch(l -> l.stream().anyMatch(s -> s.box == e))) e.discard();
		for (Life.S st : Life.STATES.values()) {
			if (!Barefoot.wearer(st.r.key) || st.f.isRemoved() || Barefoot.off(st.f)) continue;
			String who = Footwear.who(st), k = who == null ? "" : Footwear.kind(who, st.r.key);
			if (k.isEmpty() || k.equals("slipper")) continue;
			Vec3 was = WALKED.put(st.f, st.f.position());
			if (was != null && was.distanceTo(st.f.position()) > 0.8) { RoomShoes.data.tread.merge(who + "|" + st.r.key + "|" + k, 2, Integer::sum); RoomShoes.dirty = true; }
		}
		// (the wash is over, or something came up: either way they're clean, and back they go)
		WASH.entrySet().removeIf(e -> { Rooms.Live l = e.getValue(); if (Rooms.LIVE.get(l.id) == l && l.host != null && l.task.equals("ft:tidy")) return false; clean(e.getKey()); return true; });
		for (var e : List.copyOf(RoomShoes.data.out.entrySet())) {
			String full = e.getKey();
			long age = RoomShoes.time() - e.getValue();
			boolean expired = age > KEPT || age < 0;
			boolean lost = false;
			if (!expired && age > 100) {
				String[] parts = full.split("\\|", 3);
				if (parts.length == 3) {
					try {
						ServerPlayer own = Life.server.getPlayerList().getPlayer(java.util.UUID.fromString(parts[0]));
						if (own != null) {
							String wantKind = parts[2].isEmpty() ? "own" : parts[2];
							boolean found = false;
							var inv = own.getInventory();
							for (int sl = 0; sl < inv.getContainerSize(); sl++) {
								if (matchesShoe(inv.getItem(sl), parts[0], parts[1], wantKind)) { found = true; break; }
							}
							if (!found && matchesShoe(own.containerMenu.getCarried(), parts[0], parts[1], wantKind)) found = true;
							if (!found) lost = true;
						}
					} catch (IllegalArgumentException ignored) { lost = true; }
				}
			}
			if (expired || lost) {
				RoomShoes.data.out.remove(full); RoomShoes.data.serial.merge(full, 1, Integer::sum); clean(full);
				for (Rooms.Live l : Rooms.LIVE.values()) if (full.startsWith(id(l) + "|") && l.host != null && l.host.level() instanceof ServerLevel lv) {
					keep(lv, l, true);
					if (expired && Life.server.getPlayerList().getPlayer(java.util.UUID.fromString(l.r.owner)) instanceof ServerPlayer p && p.level() == lv && p.distanceTo(l.host) < 14) RoomDays.owe(p, l.host, l.r.key, null, "", Barefoot.word(l.r.key, "sh.new"));
				}
			}
		}
	}
	private static boolean matchesShoe(ItemStack st, String owner, String key, String wantKind) {
		if (st.isEmpty()) return false;
		var cd = st.get(DataComponents.CUSTOM_DATA);
		if (cd == null) return false;
		var t = cd.copyTag();
		return wantKind.equals(t.getStringOr("bmshoe", "")) && owner.equals(t.getStringOr("owner", "")) && key.equals(t.getStringOr("key", ""));
	}
	private static final Map<TamableAnimal, Vec3> WALKED = new java.util.WeakHashMap<>();
	static void clean(String full) { RoomShoes.data.tread.remove(full); RoomShoes.dirty = true; }

	// ================================================================ off the shelf, and back
	static InteractionResult pick(ServerPlayer p, Entity e) {
		for (var x : UP.entrySet()) for (Stood s : List.copyOf(x.getValue())) if (s.box == e) {
			Rooms.Live l = x.getKey(); String id = id(l), name = l.info().name();
			if (!l.r.owner.equals(p.getUUID().toString())) { p.sendOverlayMessage(Component.literal(name + "'s " + CALLED.get(s.kind).toLowerCase() + ".").withColor(0xC8B090)); return InteractionResult.SUCCESS; }
			if (l.host != null && Barefoot.posed(l.host)) return InteractionResult.SUCCESS;
			int left = 0; for (String k : order(l.r.owner, l.r.key)) if ((!k.equals(s.kind) && !away(id, k) && modelName(k, s.leg) != null) || k.isEmpty() && Barefoot.none(l.r.key)) left++;
			if (left == 0) { p.sendOverlayMessage(Component.literal("That's the last pair " + name + " has!").withColor(0xC8B090)); return InteractionResult.SUCCESS; }
			ItemStack it = item(l, s.kind, s.leg, mud(id, s.kind)); RoomShoes.data.out.put(id + "|" + s.kind, RoomShoes.time()); RoomShoes.dirty = true;
			gone(s); x.getValue().remove(s);
			if (s.kind.equals(Footwear.kind(l.r.owner, l.r.key))) { Footwear.choose(id, false); if (l.host != null) swap(l, x.getValue()); }      // (it'll have to wear something else, then)
			Decor.give(p, it); p.sendOverlayMessage(it.getHoverName().copy().withColor(0xFFE08A)); Life.at(p, "playsound minecraft:item.armor.equip_leather neutral @a[distance=..10] ~ ~ ~ 0.6 1.4");
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.SUCCESS;
	}
	/** the pair it had just taken off's gone with you, and another's its own now: that one's on the rack already. (The owner: "Taking Emma's flip flops off of the rack replaced them with a duplicate pair of shoes") */
	private static void swap(Rooms.Live l, List<Stood> have) {
		String now = Footwear.kind(l.r.owner, l.r.key);
		for (Stood s : List.copyOf(have)) if (s.kind.equals(now) && s.shoe[0] != null) { gone(s); have.remove(s); if (s.slot < 3) Barefoot.shift(l.host, s.rack, s.slot); }
		Barefoot.reshoe(l.host);
		if (l.host.level() instanceof ServerLevel lv) keep(lv, l, true);
	}
	/** (Footwear) a pair of somebody's in your hand, and that shelf clicked, or a pair on it. The owner: "give players the ability to place them back on the rack" */
	static InteractionResult back(ServerPlayer p, ServerLevel lv, ItemStack held, BlockPos b) {
		var t = held.get(DataComponents.CUSTOM_DATA).copyTag(); String kind = t.getStringOr("bmshoe", "").replace("own", ""), key = t.getStringOr("key", ""), owner = t.getStringOr("owner", ""), full = owner + "|" + key + "|" + kind;
		Rooms.Live l = null; for (Rooms.Live o : Rooms.LIVE.values()) if (o.r.owner.equals(owner) && o.r.key.equals(key) && o.scan != null && o.r.dim.equals(lv.dimension().identifier().toString()) && RoomShoes.shelves(lv, o).contains(b)) l = o;
		String say = l == null ? "That isn't a shoe rack of theirs." : t.getIntOr("no", 0) != RoomShoes.data.serial.getOrDefault(full, 0) || !RoomShoes.data.out.containsKey(full) ? "They've a new pair by now. These are yours to keep." : null;
		if (say != null) { p.sendOverlayMessage(Component.literal(say).withColor(0xC8B090)); return InteractionResult.FAIL; }
		held.shrink(1); RoomShoes.data.out.remove(full); RoomShoes.dirty = true; keep(lv, l, true);
		String bondKey = owner + "|" + key;
		long today = Ties.today();
		boolean giveBond = l.host != null && Life.STATES.get(l.host) instanceof Life.S st && BOND_DAY.getOrDefault(bondKey, -1L) != today;
		if (giveBond) {
			BOND_DAY.put(bondKey, today);
			Memory.gain(Life.STATES.get(l.host), 2);
			Life.particles(l.host, "minecraft:happy_villager", 3);
		}
		Life.at(p, "playsound minecraft:block.wood.place neutral @a[distance=..10] ~ ~ ~ 0.5 1.3");
		p.sendOverlayMessage(Component.literal(giveBond ? "Back on the rack. (+2 bond)" : "Back on the rack.").withColor(0x8AE08A));
		return InteractionResult.SUCCESS;
	}
	/** which shelf that pair's on (null: none) */
	static BlockPos of(Entity box) { for (List<Stood> l : UP.values()) for (Stood s : l) if (s.box == box) return s.rack; return null; }
	static ItemStack item(Rooms.Live l, String kind, String leg, int mud) {
		ItemStack it = model(kind, leg, mud); String name = l.info().name();
		it.set(DataComponents.ITEM_NAME, Component.literal(name + "'s " + new String[] { "", "Worn ", "Well-Worn ", "Grubby " }[mud] + CALLED.get(kind)));
		it.set(DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(List.of(Component.literal(mud == 0 ? "Clean as anything." : new String[] { "", "You can just see where a heel goes.", "Five toes and a heel, plain as day.", "You could pick these feet out of a line-up." }[mud]).withColor(0xB0A090),
			Component.literal("Right-click " + name + ": washed, and back on the rack.").withColor(0x9AD0FF), Component.literal("Sneak + right-click " + name + ": put on, there and then.").withColor(0x9AD0FF), Component.literal("Right-click the rack: put back as they are.").withColor(0x9AD0FF), Component.literal("Keep them too long, and there'll be a new pair.").withColor(0x808080))));
		var t = new net.minecraft.nbt.CompoundTag(); t.putString("bmshoe", kind.isEmpty() ? "own" : kind); t.putString("key", l.r.key); t.putString("owner", l.r.owner); t.putInt("no", RoomShoes.data.serial.getOrDefault(id(l) + "|" + kind, 0)); t.putInt("mud", mud);
		net.minecraft.world.item.component.CustomData.set(DataComponents.CUSTOM_DATA, it, t); return it;
	}
	/** (Footwear.handed) */
	static boolean handed(ServerPlayer p, Life.S st, ItemStack held, net.minecraft.nbt.CompoundTag t) {
		String kind = t.getStringOr("bmshoe", "").replace("own", ""), key = t.getStringOr("key", ""), full = t.getStringOr("owner", "") + "|" + key + "|" + kind; TamableAnimal f = st.f;
		if (!st.r.key.equals(key) || !t.getStringOr("owner", "").equals(Footwear.who(st))) { p.sendOverlayMessage(Component.literal("Those aren't " + st.r.name + "'s.").withColor(0xC8B090)); return true; }
		boolean old = t.getIntOr("no", 0) != RoomShoes.data.serial.getOrDefault(full, 0) || !RoomShoes.data.out.containsKey(full); int mud = mud(t.getStringOr("owner", "") + "|" + key, kind); ItemStack one = held.copyWithCount(1); held.shrink(1);
		Life.at(f, "playsound minecraft:entity.item.pickup neutral @a[distance=..10] ~ ~ ~ 0.5 1.2"); if (!Life.busy(st) && st.lying == 0) Life.gesture(f, "nod", 20, p.getId()); Life.face(f, st.r, "happy", 100);
		// 4.1e: Clean shoes (mud == 0) put right on with a regular OR shift right-click; dirty shoes wash on right-click and put on with shift+right-click
		boolean on = (p.isShiftKeyDown() || mud == 0) && !old;
		Words.say(p, f, Barefoot.word(key, old ? "sh.old" : on ? "sh.puton" : "sh.shoes"), Chatter.Kind.ANSWER, "", "");
		if (old) return true;
		RoomShoes.data.out.remove(full); RoomShoes.dirty = true;
		if (on) { Footwear.puton(st, t.getStringOr("owner", ""), kind); return true; }
		for (Rooms.Live l : Rooms.LIVE.values()) if (l.host == f && l.visiting == null && !l.task.isEmpty() && !Barefoot.posed(f) && RoomLife.party(l) == null && st.lying == 0) Rooms.stop(l);      // (whatever it was at can wait)
		for (Rooms.Live l : Rooms.LIVE.values()) if (l.host == f && l.scan != null && l.task.isEmpty() && l.visiting == null && Life.free(st) && f.level() instanceof ServerLevel lv && Footwear.washing(lv, l, st, one, true)) { WASH.put(full, l); return true; }
		clean(full);                                                                                 // (nowhere to do it, or it's busy: a wipe, and there they are)
		return true;
	}
	/** (Footwear.live) it's noticed for itself: true if it's off to the cauldron with a pair */
	static boolean sees(ServerLevel lv, Rooms.Live l, Life.S st) {
		String id = id(l), leg = RoomShoes.data.leg.get(id);
		if (leg == null || Barefoot.isMaleFoot(l.r.owner, l.r.key) || !RoomShoes.data.open.contains(id) || !Habits.may(l, "shoewash")) return false;
		for (String k : new String[] { "sandal", "flip" }) if (mud(id, k) > 1 && !away(id, k) && UP.getOrDefault(l, List.of()).stream().anyMatch(s -> s.kind.equals(k)) && Life.chance(0.02) && Footwear.washing(lv, l, st, item(l, k, leg.replace("_legl", "_legr"), mud(id, k)), true)) { Habits.did(l, "shoewash"); WASH.put(id + "|" + k, l); return true; }
		return false;
	}
	/** (/bmcompanion town tread) a good long walk in them */
	static boolean walked(Rooms.Live l) { boolean y = false; for (String k : new String[] { "sandal", "flip" }) if (RoomShoes.data.open.contains(id(l))) { RoomShoes.data.tread.merge(id(l) + "|" + k, 400, Integer::sum); y = true; } return y; }
}
