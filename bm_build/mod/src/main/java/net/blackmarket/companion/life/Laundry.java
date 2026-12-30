package net.blackmarket.companion.life;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 3.7z [feet] THE LAUNDRY BASKET, AND THE SOCK DRAWER. The owner: "Designate the composter as a laundry basket for storing dirty socks. it can actually pile up and the socks can be removed from there to wash. Also designate a reasonable block to be used
 * as a sock drawer so the player can choose socks for the follower the same way they can choose shoes."
 *   THE BASKET is a composter in the room of somebody who wears socks. Dirty ones go in there off the floor, and lie in it in a heap (pictures: a composter's still a composter). An empty hand takes the top pair out; a pair in your hand goes in.
 *   Three pairs or more, or a day gone by, and there's a full cauldron: one after another they're washed, and put away. Break it, and they're on the floor.
 *   THE DRAWER is a loom in the room (sneak, and it's a loom as ever). Pick a pair, and it's in your hand: sneak + right-click them with it, and on it goes. The same page asks them to take their shoes or their socks off (it's on the frame's page, too).
 */
public final class Laundry {
	private Laundry() {}

	/** (kept with the world: RoomShoes.data) */
	static final class Load { String model, name, key, owner; int a, b, grime; long at; Footwear.Sock sock() { return new Footwear.Sock(model, a, b, name); } }
	private static final int MOST = 14; private static int looked = 0;
	private static final class Heap { List<Props.Prop> all = new ArrayList<>(); int count = -1; ServerLevel lv; BlockPos at; }
	private static final Map<String, Heap> HEAPS = new HashMap<>();
	private static final Map<Rooms.Live, Integer> NEXT = new WeakHashMap<>();
	private static final Map<Rooms.Live, Rooms.Scan> LOOKED = new WeakHashMap<>();
	private static final Map<Rooms.Live, BlockPos> BASKET = new WeakHashMap<>();
	static void stopping() { HEAPS.values().forEach(Laundry::gone); HEAPS.clear(); }
	private static void gone(Heap h) { for (Props.Prop p : h.all) if (p != null) p.discard(); h.all.clear(); h.count = -1; }

	private static String id(ServerLevel lv, BlockPos b) { return lv.dimension().identifier() + " " + b.getX() + " " + b.getY() + " " + b.getZ(); }
	private static List<Load> in(ServerLevel lv, BlockPos b) { return RoomShoes.data.basket.computeIfAbsent(id(lv, b), k -> new ArrayList<>()); }
	/** the one in l's room (null: there isn't one) */
	static BlockPos basket(ServerLevel lv, Rooms.Live l) {
		if (l.scan == null || !Barefoot.goes(l.r.key) || RoomShoes.disabled()) return null;
		BlockPos had = BASKET.get(l);
		if (LOOKED.get(l) == l.scan) return had != null && lv.getBlockState(had).is(Blocks.COMPOSTER) ? had : null;
		LOOKED.put(l, l.scan); BlockPos best = null;
		for (BlockPos c : l.scan.cells) { if (lv.getBlockState(c).is(Blocks.COMPOSTER)) best = c.immutable(); if (best == null) for (Direction d : Direction.values()) if (lv.getBlockState(c.relative(d)).is(Blocks.COMPOSTER)) best = c.relative(d).immutable(); if (best != null) break; }
		BASKET.put(l, best); return best;
	}

	/** (Footwear: it's got a dirty pair off the floor) true: over to the basket with them */
	static boolean toss(ServerLevel lv, Rooms.Live l, Life.S st) {
		BlockPos b = basket(lv, l);
		if (b == null || in(lv, b).size() >= MOST) return false;
		l.at = b; l.taskUntil = Life.now + 300; Life.go(st, RoomLife.beside(l, b), 0.4, 0.65); return true;
	}
	static void drop(ServerLevel lv, Rooms.Live l, BlockPos b, Footwear.Sock s, int grime) {
		put(lv, b, s, grime, l.r.key, l.r.owner);
		Life.gesture(l.host, "bow", 24, -1); Life.at(l.host, "playsound minecraft:block.composter.fill neutral @a[distance=..12] ~ ~ ~ 0.7 0.9");
	}
	private static void put(ServerLevel lv, BlockPos b, Footwear.Sock s, int grime, String key, String owner) {
		Load x = new Load(); x.model = s.model(); x.a = s.a(); x.b = s.b(); x.name = s.name(); x.grime = grime; x.key = key; x.owner = owner; x.at = RoomShoes.time(); in(lv, b).add(x); RoomShoes.dirty = true;
	}
	/** (Footwear.live, with nothing else to see to) wash day: the top one of its own out of there, and over to the cauldron */
	static boolean day(ServerLevel lv, Rooms.Live l, Life.S st) {
		BlockPos b = basket(lv, l);
		if (b == null || Life.now < NEXT.getOrDefault(l, 0) || st.lying != 0) return false;
		List<Load> all = in(lv, b); Load mine = null; int n = 0; boolean old = false;
		for (Load x : all) if (x.key.equals(l.r.key) && x.owner.equals(l.r.owner)) { mine = x; n++; old |= RoomShoes.time() - x.at > 24000; }
		if (mine == null || !old && all.size() < 3 && !WASHING.contains(l) || Town.sink(lv, l) == null || !Town.free(l, Town.sink(lv, l))) { WASHING.remove(l); NEXT.put(l, Life.now + 400); return false; }
		if (n > 1) WASHING.add(l); else WASHING.remove(l);                                     // (all of them, once it's begun)
		all.remove(mine); RoomShoes.dirty = true; NEXT.put(l, Life.now + 260);
		final Load x = mine; Footwear.fetch(l, st, b, x.sock(), x.grime); return true;
	}
	private static final java.util.Set<Rooms.Live> WASHING = java.util.Collections.newSetFromMap(new WeakHashMap<>());

	// ---------------------------------------------------------------- the heap
	/** (Footwear.racks, every other second) as much of a heap as there are pairs in it; and none where there's no basket any more */
	/** 7.4b, the owner: "Allow followers to clean grimy socks off screen even without a cauldron at home". Every twenty seconds: whatever's dirty, at home, where nobody can see it, gets washed somehow; on its feet, on the floor or in the basket. With a cauldron in the room and you about, it's still done where you can watch */
	private static void away() {
		boolean ch = false; Map<String, Rooms.Live> home = new HashMap<>(); for (Rooms.Live l : Rooms.LIVE.values()) if (l.host != null && !l.host.isRemoved()) home.put(l.r.owner + "|" + l.r.key, l);
		java.util.Set<String> out = new java.util.HashSet<>(); for (Life.S st : Life.STATES.values()) if (!st.f.isRemoved() && !st.f.entityTags().contains(Rooms.PET) && st.f.getOwner() != null) out.add(st.f.getOwner().getStringUUID() + "|" + st.r.key);
		for (var e : RoomShoes.data.socks.entrySet()) {
			String id = e.getKey(); int u = id.indexOf('|'); if (u < 0 || out.contains(id)) continue; Rooms.Live l = home.get(id);
			if (l != null && (!(l.host.level() instanceof ServerLevel lv) || l.scan == null || Town.sink(lv, l) != null || !Trips.unseen(lv, l.host.position()))) continue;
			if (l != null && Barefoot.dropped(l.host) instanceof Vec3 at && Trips.unseen((ServerLevel) l.host.level(), at)) Barefoot.stow(l.host);
			if (Footwear.grime(id.substring(0, u), id.substring(u + 1)) < 2 || Rooms.rnd(3) != 0) continue;
			e.getValue().since = RoomShoes.time(); ch = true; if (l != null) Barefoot.redress(l.host);
		}
		// (and, the owner: "Followers can also wash shoes on their own, with or without a cauldron")
		for (String full : List.copyOf(RoomShoes.data.tread.keySet())) {
			int u = full.lastIndexOf('|'); if (u < 0) continue; String id = full.substring(0, u), kind = full.substring(u + 1); if (out.contains(id) || Rack.mud(id, kind) < 1 || Rack.away(id, kind) || Rooms.rnd(3) != 0) continue; Rooms.Live l = home.get(id);
			if (l != null && (!(l.host.level() instanceof ServerLevel lv) || l.scan == null || Town.sink(lv, l) != null && Rack.mud(id, kind) > 1 || !Trips.unseen(lv, l.host.position()) || RoomShoes.shelves(lv, l).stream().anyMatch(b -> !Trips.unseen(lv, Vec3.atCenterOf(b))))) continue;
			Rack.clean(full); if (l != null) Barefoot.reshoe(l.host);
		}
		for (var e : RoomShoes.data.basket.entrySet()) {
			String[] w = e.getKey().split(" "); BlockPos b = new BlockPos(Integer.parseInt(w[1]), Integer.parseInt(w[2]), Integer.parseInt(w[3])); boolean busy = false;
			for (ServerLevel lv : Life.server.getAllLevels()) if (lv.dimension().identifier().toString().equals(w[0]) && !Trips.unseen(lv, Vec3.atCenterOf(b))) busy = true;
			for (Rooms.Live l : home.values()) if (l.scan != null && l.host.level() instanceof ServerLevel lv && lv.dimension().identifier().toString().equals(w[0]) && b.equals(basket(lv, l)) && Town.sink(lv, l) != null) busy = true;
			if (!busy) ch |= e.getValue().removeIf(x -> RoomShoes.time() - x.at > 6000 && !out.contains(x.owner + "|" + x.key));          // (washed, and back in the drawer)
		}
		if (ch) RoomShoes.dirty = true;
	}
	static void tick() {
		if (!RoomShoes.disabled() && Life.now - looked >= 400) { looked = Life.now; away(); }
		if (RoomShoes.data.basket.isEmpty()) return;
		java.util.Set<String> near = new java.util.HashSet<>();
		for (Rooms.Live l : Rooms.LIVE.values()) if (l.host != null && l.host.level() instanceof ServerLevel lv && basket(lv, l) instanceof BlockPos b) {
			String id = id(lv, b); if (!near.add(id)) continue;
			Heap h = HEAPS.computeIfAbsent(id, k -> new Heap()); h.lv = lv; h.at = b; List<Load> in = in(lv, b);
			if (h.count == in.size() && h.all.stream().allMatch(p -> p != null && p.e != null && !p.e.isRemoved())) continue;
			gone(h); h.count = in.size(); double floor = Math.min(0.9, (lv.getBlockState(b).getValue(ComposterBlock.LEVEL) == 0 ? 2 : 1 + 2 * lv.getBlockState(b).getValue(ComposterBlock.LEVEL)) / 16.0);
			for (int i = 0; i < in.size(); i++) for (int k = 0; k < 2; k++) {
				Load x = in.get(i); java.util.Random r = new java.util.Random(x.at * 31 + x.name.hashCode() + k * 7919L); double y = Math.max(floor + 0.08, i < 5 ? 0.42 + i * 0.125 : 1.0 + (i - 5) * 0.045), wide = i < 5 ? 0.22 : Math.max(0.1, 0.27 - (i - 5) * 0.018);      // (five pairs, and it's full; the rest are heaped on top)
				Props.Prop p = Seat.prop(lv, new Vec3(b.getX() + 0.5 + (r.nextDouble() - 0.5) * 2 * wide, b.getY() + y, b.getZ() + 0.5 + (r.nextDouble() - 0.5) * 2 * wide), r.nextInt(360), Footwear.item(x.sock(), x.grime));
				if (p == null) continue;
				p.landed = true; Seat.turn(p.e, new Quaternionf().rotateZ((float) Math.toRadians(r.nextInt(50) - 25)).rotateX((float) Math.toRadians(r.nextInt(60) - 30)), 0.9f, 0); h.all.add(p);
			}
		}
		HEAPS.entrySet().removeIf(e -> { if (near.contains(e.getKey())) return false; gone(e.getValue()); return true; });
		// (broken, with things in it: out they fall)
		for (var e : List.copyOf(RoomShoes.data.basket.entrySet())) {
			if (e.getValue().isEmpty()) { RoomShoes.data.basket.remove(e.getKey()); continue; }
			String[] w = e.getKey().split(" "); BlockPos b = new BlockPos(Integer.parseInt(w[1]), Integer.parseInt(w[2]), Integer.parseInt(w[3]));
			for (ServerLevel lv : Life.server.getAllLevels()) if (lv.dimension().identifier().toString().equals(w[0]) && lv.isLoaded(b) && lv.isPositionEntityTicking(b) && !lv.getBlockState(b).is(Blocks.COMPOSTER)) {
				for (Load x : e.getValue()) if (Roster.get(x.key) instanceof Roster.F r) lv.addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(lv, b.getX() + 0.5, b.getY() + 0.4, b.getZ() + 0.5, Footwear.pair(r, x.sock(), x.grime)));
				RoomShoes.data.basket.remove(e.getKey()); RoomShoes.dirty = true;
			}
		}
	}

	// ---------------------------------------------------------------- your hand in it
	private static List<Rooms.Live> yours(ServerPlayer p, ServerLevel lv, BlockPos b) {
		List<Rooms.Live> o = new ArrayList<>();
		for (Rooms.Live l : Rooms.LIVE.values()) if (l.scan != null && l.r.owner.equals(p.getUUID().toString()) && l.r.dim.equals(lv.dimension().identifier().toString())) { boolean in = l.scan.cells.contains(b); for (Direction d : Direction.values()) in |= l.scan.cells.contains(b.relative(d)); if (in) o.add(l); }
		return o;
	}
	static void init() {
		net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (level.isClientSide() || !(player instanceof ServerPlayer p) || !(level instanceof ServerLevel lv) || p.isSpectator() || hand != InteractionHand.MAIN_HAND || RoomShoes.disabled()) return InteractionResult.PASS;
			BlockPos b = hit.getBlockPos(); var s = lv.getBlockState(b);
			if (s.is(Blocks.LOOM) && !p.isSecondaryUseActive()) {
				List<Rooms.Live> o = yours(p, lv, b); o.removeIf(l -> !Barefoot.goes(l.r.key) || !RoomShoes.hasRack(l.r.owner, l.r.key));
				if (o.isEmpty()) return InteractionResult.PASS;
				Life.at(p, "playsound minecraft:block.barrel.open neutral @a[distance=..10] ~ ~ ~ 0.6 1.3"); if (o.size() == 1) page(p, o.get(0)); else who(p, o); return InteractionResult.SUCCESS;
			}
			if (!s.is(Blocks.COMPOSTER)) return InteractionResult.PASS;
			ItemStack held = p.getItemInHand(hand); var c = held.get(DataComponents.CUSTOM_DATA); List<Load> in = RoomShoes.data.basket.get(id(lv, b));
			if (c != null && c.copyTag().contains("bmsock")) {
				if (yours(p, lv, b).stream().noneMatch(l -> Barefoot.goes(l.r.key))) return InteractionResult.PASS;
				if (in(lv, b).size() >= MOST) { p.sendOverlayMessage(Component.literal("It's full to the top!").withColor(0xC8B090)); return InteractionResult.SUCCESS; }
				Footwear.Sock k = Footwear.sock(held); put(lv, b, k, c.copyTag().getIntOr("grime", 0), c.copyTag().getStringOr("bmsock", ""), p.getUUID().toString()); held.shrink(1);
				for (Rooms.Live l : yours(p, lv, b)) Footwear.cancelTidy(l);
				Life.at(p, "playsound minecraft:block.composter.fill neutral @a[distance=..12] ~ ~ ~ 0.7 0.9"); tick(); return InteractionResult.SUCCESS;
			}
			if (held.isEmpty() && in != null && !in.isEmpty()) {
				Load x = in.remove(in.size() - 1); RoomShoes.dirty = true; if (Roster.get(x.key) instanceof Roster.F r) Decor.give(p, Footwear.pair(r, x.sock(), x.grime));
				Life.at(p, "playsound minecraft:block.wool.break neutral @a[distance=..10] ~ ~ ~ 0.5 1.4"); tick(); return InteractionResult.SUCCESS;
			}
			return InteractionResult.PASS;
		});
	}

	// ================================================================ the drawer
	static final int CODE = 99851, LAST = 99899, LOCK_CODE = 100302, SHOES_CODE = 100310;
	private static final String[] SHOE_KEYS = { "", "sandal", "flip", "slipper", "lace" };
	private static final String[] SHOE_NAMES = { "Own Shoes", "Sandals", "Flip-Flops", "Slippers", "Lace-Up Sandals" };
	private static final Map<java.util.UUID, String> PAGE = new HashMap<>();
	private static final Map<java.util.UUID, List<String>> WHO = new HashMap<>();
	private static net.minecraft.server.dialog.ActionButton b(String s, int col, String tip, int code) { return Hearts.btn(Component.literal(s).withColor(col), tip, code, 200); }
	private static void open(ServerPlayer p, String title, int col, String text, List<net.minecraft.server.dialog.ActionButton> a, int wide) {
		var common = new net.minecraft.server.dialog.CommonDialogData(Component.literal(title).withColor(col), java.util.Optional.empty(), true, false, net.minecraft.server.dialog.DialogAction.CLOSE, List.of(new net.minecraft.server.dialog.body.PlainMessage(Component.literal(text).withColor(0xD8D8D8), 300)), List.of());
		p.openDialog(net.minecraft.core.Holder.direct(new net.minecraft.server.dialog.MultiActionDialog(common, a, java.util.Optional.of(new net.minecraft.server.dialog.ActionButton(new net.minecraft.server.dialog.CommonButtonData(Component.literal("Close"), 150), java.util.Optional.empty())), wide)));
	}
	private static void who(ServerPlayer p, List<Rooms.Live> o) {
		List<net.minecraft.server.dialog.ActionButton> a = new ArrayList<>(); List<String> ids = new ArrayList<>();
		for (Rooms.Live l : o) { a.add(b(l.info().name(), l.info().color(), "", CODE + 40 + ids.size())); ids.add(l.id); if (ids.size() == 8) break; }
		WHO.put(p.getUUID(), ids); open(p, "The Dresser", 0xE8C8A0, "Whose drawer?", a, 1);
	}
	static void at(ServerPlayer p, Rooms.Live l) { PAGE.put(p.getUUID(), l.id); }
	private static net.minecraft.server.dialog.ActionButton lockButton(Rooms.Live l) {
		String name = l.info().name();
		boolean locked = RoomShoes.footLocked(l.r.owner, l.r.key);
		return b("Home footwear: " + (locked ? "Locked" : "Unlocked"), locked ? 0xFFE08A : 0x8AE08A,
			locked ? "Locked (" + RoomShoes.footLockSummary(l.r.owner, l.r.key) + "). " + name + " keeps this on at home, except in bed. Click to unlock."
				: name + " may change footwear at home. Anything you pick lasts 5 to 10 minutes. Click to lock what they're wearing now.",
			LOCK_CODE);
	}
	static void page(ServerPlayer p, Rooms.Live l) {
		if (!RoomShoes.hasRack(l.r.owner, l.r.key)) return;
		PAGE.put(p.getUUID(), l.id); String name = l.info().name(); boolean home = l.host != null && l.visiting == null, off = home && (l.r.key.equals("keeper") ? Footwear.kind(l.r.owner, l.r.key).isEmpty() : Barefoot.off(l.host)); Footwear.Sock on = off ? Barefoot.sock(l.host) : null;
		boolean locked = RoomShoes.footLocked(l.r.owner, l.r.key);
		List<net.minecraft.server.dialog.ActionButton> a = new ArrayList<>();
		Accessories.at(p, l); a.add(b("← Wardrobe", 0xFFD098, "Go back to the wardrobe.", Dresser.CODE));
		if (RoomShoes.polishMenuOn() && !Barefoot.isMaleFoot(l.r.owner, l.r.key)) { PolishMenu.at(p, l); a.add(b("Polish & jewelry", 0xFFB8E0, "Nail polish, finishes and anklets.", PolishMenu.CODE)); }
		if (!RoomShoes.polishMenuOn() && Pedicure.can(l.r.owner, l.r.key)) { PolishMenu.at(p, l); a.add(PolishMenu.lock(l)); if (RoomShoes.kit(l.r.owner, l.r.key)) a.add(PolishMenu.kit(l)); }
		if (home) a.add(off ? b("Put shoes on", 0x9AD0FF, name + " puts shoes back on.", CODE + 2) : b("Take shoes off", 0x9AD0FF, name + " puts them on the rack.", CODE + 1));
		boolean male = Barefoot.isMaleFoot(l.r.owner, l.r.key);
		if (home && !male) a.add(b("Take socks off", 0x9AD0FF, off && on == null ? name + " isn't wearing socks." : off ? "Takes off the " + on.name() + "." : "Takes off shoes first, then socks.", CODE + 3));
		if (RoomShoes.data.open.contains(l.r.owner + "|" + l.r.key)) {
			a.add(b("Choose shoes", 0xFFD890, "Pick which shoes " + name + " wears.", SHOES_CODE));
		}
		List<Footwear.Sock> all = Footwear.drawer(l.r.owner, l.r.key); for (int i = 0; i < all.size() && i < 36; i++) { Footwear.Sock s = all.get(i); a.add(b(Character.toUpperCase(s.name().charAt(0)) + s.name().substring(1), lighter(s.a()), "Takes this pair out of the drawer. Right-click " + name + " with them to put them on.", CODE + 4 + i)); }
		String state = !home ? name + " isn't home, but you can still use the sock drawer." : off ? on == null ? name + " is barefoot." : name + " is wearing the " + on.name() + "." : name + " is wearing shoes.";
		if (locked) state += " Footwear at home is locked (" + RoomShoes.footLockSummary(l.r.owner, l.r.key) + ").";
		open(p, name + "'s Shoes & Socks", l.info().color(), state, a, 2);
	}
	private static void shoesPage(ServerPlayer p, Rooms.Live l) {
		if (!RoomShoes.hasRack(l.r.owner, l.r.key)) return;
		PAGE.put(p.getUUID(), l.id);
		String name = l.info().name(), owner = l.r.owner, key = l.r.key, id = owner + "|" + key;
		TamableAnimal tgt = Accessories.liveTarget(l);
		boolean wearingShoes = tgt != null && (key.equals("keeper") ? !Footwear.kind(owner, key).isEmpty() : !Barefoot.off(tgt));
		String cur = wearingShoes ? Footwear.effectiveKind(owner, key) : null;
		List<net.minecraft.server.dialog.ActionButton> a = new ArrayList<>();
		a.add(b("← Shoes & socks", 0xFFD098, "Go back to shoes and socks.", CODE));
		a.add(lockButton(l));
		for (int i = 0; i < SHOE_KEYS.length; i++) {
			String k = SHOE_KEYS[i];
			if (k.isEmpty() && Barefoot.none(key)) continue;
			if (k.equals("lace") && !RoomShoes.hasLace(owner, key)) continue;
			boolean on = cur != null && cur.equals(k);
			boolean away = Rack.away(id, k);
			a.add(b((on ? "✔ " : "") + SHOE_NAMES[i] + (away ? " (not on the rack)" : ""), away ? 0x909098 : on ? 0xFFE08A : 0xB8E0A0,
				away ? "These are in your inventory or being washed." : "Have " + name + " put on " + SHOE_NAMES[i].toLowerCase(java.util.Locale.ROOT) + ".", SHOES_CODE + 1 + i));
		}
		String status = RoomShoes.footLocked(owner, key)
			? "Pick shoes for " + name + ". They stay on at home, except in bed."
			: "Pick shoes for " + name + ". At home, they last 5 to 10 minutes unless footwear is locked.";
		open(p, name + "'s Shoes", l.info().color(), status, a, 2);
	}
	private static int lighter(int c) { int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255; return Math.max(r, 90) << 16 | Math.max(g, 90) << 8 | Math.max(b, 90); }
	/** a button of it */
	public static boolean action(ServerPlayer p, int c) {
		if ((c < CODE || c > LAST) && c != LOCK_CODE && (c < SHOES_CODE || c > SHOES_CODE + SHOE_KEYS.length)) return false;
		if (c == LAST) { String id = Rooms.page(p); if (id != null && Rooms.liveOrVirtual(id) instanceof Rooms.Live l && l.r.owner.equals(p.getUUID().toString())) page(p, l); return true; }      // (from the frame's page)
		if (c >= CODE + 40 && c <= LAST) { List<String> ids = WHO.get(p.getUUID()); int n = c - CODE - 40; if (ids != null && n < ids.size() && Rooms.liveOrVirtual(ids.get(n)) instanceof Rooms.Live l && l.r.owner.equals(p.getUUID().toString())) page(p, l); return true; }
		if (!(PAGE.get(p.getUUID()) instanceof String id) || !(Rooms.liveOrVirtual(id) instanceof Rooms.Live l) || !l.r.owner.equals(p.getUUID().toString())) return true;
		if (c == LOCK_CODE) {
			boolean on = RoomShoes.toggleFootLock(l);
			p.sendOverlayMessage(Component.literal(on ? "Locked " + l.info().name() + "'s home footwear (" + RoomShoes.footLockSummary(l.r.owner, l.r.key) + ")." : "Unlocked " + l.info().name() + "'s home footwear.").withColor(on ? 0xFFE08A : 0x8AE08A));
			page(p, l);
			return true;
		}
		if (c == SHOES_CODE) { shoesPage(p, l); return true; }
		if (c > SHOES_CODE && c <= SHOES_CODE + SHOE_KEYS.length) {
			int idx = c - SHOES_CODE - 1;
			String kind = SHOE_KEYS[idx];
			String fullId = l.r.owner + "|" + l.r.key;
			if (!RoomShoes.data.open.contains(fullId) || (kind.isEmpty() && Barefoot.none(l.r.key)) || (kind.equals("lace") && !RoomShoes.hasLace(l.r.owner, l.r.key))) { shoesPage(p, l); return true; }
			if (Rack.away(fullId, kind)) { p.sendOverlayMessage(Component.literal("Those are in your inventory or being washed.").withColor(0xC8B090)); shoesPage(p, l); return true; }
			TamableAnimal tgt = Accessories.liveTarget(l);
			Life.S st = tgt == null ? null : Life.STATES.get(tgt);
			if (st == null || (l.host == tgt && (l.visiting != null || RoomLife.party(l) != null)) || st.lying != 0 || Barefoot.posed(tgt)) {
				p.sendOverlayMessage(Component.literal(l.info().name() + (st != null && st.lying != 0 ? " is asleep." : " is busy just now.")).withColor(0xC8B090));
				shoesPage(p, l);
				return true;
			}
			Footwear.puton(st, l.r.owner, kind);
			p.sendOverlayMessage(Component.literal(l.info().name() + " will put on " + SHOE_NAMES[idx].toLowerCase(java.util.Locale.ROOT) + ".").withColor(0x8AE08A));
			Life.gesture(tgt, "nod", 18, p.getId());
			shoesPage(p, l);
			return true;
		}
		int n = c - CODE; Life.S st = l.host == null ? null : Life.STATES.get(l.host);
		if (n == 0) { page(p, l); return true; }
		if (n >= 4) {
			List<Footwear.Sock> all = Footwear.drawer(l.r.owner, l.r.key); if (n - 4 >= all.size() || !(Roster.get(l.r.key) instanceof Roster.F r)) return true;
			ItemStack it = Footwear.pair(r, all.get(n - 4), 0); p.sendOverlayMessage(it.getHoverName().copy().withColor(0xFFE08A)); Decor.give(p, it); Life.at(p, "playsound minecraft:block.wool.break neutral @a[distance=..10] ~ ~ ~ 0.5 1.4"); return true;
		}
		if (st == null || l.visiting != null || RoomLife.party(l) != null || st.lying != 0) { p.sendOverlayMessage(Component.literal(l.info().name() + (st != null && st.lying != 0 ? " is asleep." : " is busy just now.")).withColor(0xC8B090)); return true; }
		String no = Footwear.ask(l, st, n);
		p.sendOverlayMessage(Component.literal(no == null ? l.info().name() + " nods." : no).withColor(no == null ? 0x8AE08A : 0xC8B090));
		if (no == null) Life.gesture(l.host, "nod", 18, p.getId());
		return true;
	}
}
