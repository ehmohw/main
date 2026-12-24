package net.blackmarket.companion.life;

import net.blackmarket.companion.body.Bodies;
import net.blackmarket.companion.mixin.ItemDisplayAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.ShelfBlock;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 3.7v: OUT OF UNIFORM. The owner: "Celi should be able to take off her long, fluffy jacket at home for casualness. Leo can take off his armor and tunic for a more relaxed outfit with loafers ... Their armor can be placed on armor stand and their
 * weapons on shelves." At home, most days: over to the armor stand, if there's one with nothing on it (or where it is, if there isn't), and what comes off is on that stand till it's wanted; the trident, or the spear, is on a shelf with nothing on
 * it, or leant by the stand. Neither, and it's kept in hand. Called out, or on a Dread Night, they're in it again. Models: relax_art.py. (Ava's day clothes are Footwear's.)
 */
public final class HomeWear {
	private HomeWear() {}
	private static final Map<String, List<String>> SAYS = Map.of("leo", List.of("At ease. Finally.", "Armor's off. Don't tell the captain.", "Feels strange. Good strange."),
		"celi", List.of("That coat weighs more than I do.", "Don't get used to it. It's warm in here, that's all.", "There. I've got ELBOWS. Look."));
	/** what comes off, and where on it that is (relax_art.py, and each one's own art): model, right, up */
	private record Piece(String model, float x, float y) {}
	private static final Map<String, List<Piece>> SUIT = Map.of("leo", List.of(new Piece("suit_le_body", 0, 14), new Piece("suit_le_head", 0, 26), new Piece("suit_le_armr", 5.4f, 24.2f), new Piece("suit_le_arml", -5.4f, 24.2f)),
		"celi", List.of(new Piece("suit_ce_body", 0, 13), new Piece("suit_ce_armr", 4.7f, 23.2f), new Piece("suit_ce_arml", -4.7f, 23.2f)));
	private static float scale(String key) { return key.equals("leo") ? 0.96f : 0.85f; }
	private static String arm(String key) { return key.equals("leo") ? "le_trident" : "ce_spear"; }

	private static final class At { long day = -1; boolean want, on, unarmed, going; int next; ArmorStand stand; Vec3 stood; float yaw; BlockPos shelf; final List<Props.Prop> suit = new ArrayList<>(); Props.Prop arms; }
	private static final Map<Rooms.Live, At> ALL = new HashMap<>();
	static boolean has(String key) { return SUIT.containsKey(key); }
	static void stopping() { ALL.values().forEach(HomeWear::down); ALL.clear(); IDS.clear(); }
	private static void down(At a) { a.suit.forEach(Props.Prop::discard); a.suit.clear(); if (a.arms != null) a.arms.discard(); a.arms = null; a.shelf = null; a.stand = null; }

	private static boolean bare(ArmorStand s) { for (EquipmentSlot e : EquipmentSlot.values()) if (!s.getItemBySlot(e).isEmpty()) return false; return s.isAlive(); }
	/** with nothing on it but what somebody who lives here has hung there (their own bits: Rooms.THINGS) */
	private static boolean theirs(ArmorStand s) { for (EquipmentSlot e : EquipmentSlot.values()) { var it = s.getItemBySlot(e); if (!it.isEmpty() && Rooms.marked(it) == null) return false; } return s.isAlive(); }
	/** one stand's kept for each of them: a bare one first, else one with keepsakes on it, which come down */
	private static ArmorStand stand(Rooms.Live l) {
		ArmorStand best = null;
		for (ArmorStand s : l.scan.racks) if (theirs(s) && !s.isSmall() && ALL.values().stream().noneMatch(a -> a.stand == s) && (best == null || bare(s) && !bare(best))) best = s;
		return best;
	}
	/** (Rooms.free: nobody hangs anything on it) */
	static boolean kept(ArmorStand s) { return ALL.values().stream().anyMatch(a -> a.stand == s); }
	/** (Rooms.scan: nor puts anything on that shelf) */
	static boolean kept(BlockPos b) { return ALL.values().stream().anyMatch(a -> b.equals(a.shelf)); }
	private static BlockPos shelf(ServerLevel lv, Rooms.Live l) {
		BlockPos best = null;
		for (BlockPos c : l.scan.cells) if (empty(lv, c) && !(lv.getBlockState(c.below()).isFaceSturdy(lv, c.below(), net.minecraft.core.Direction.UP)) && ALL.values().stream().noneMatch(a -> c.equals(a.shelf)) && (best == null || c.asLong() < best.asLong())) best = c.immutable();
		return best;
	}
	private static boolean empty(ServerLevel lv, BlockPos c) { return lv.getBlockState(c).getBlock() instanceof ShelfBlock && lv.getBlockEntity(c) instanceof net.minecraft.world.level.block.entity.ShelfBlockEntity s && s.getItems().stream().allMatch(net.minecraft.world.item.ItemStack::isEmpty); }

	/** (Rooms.live) true: it's off to change */
	static boolean live(ServerLevel lv, Rooms.Live l, Life.S st, ServerPlayer near) {
		if (!has(l.r.key) || l.visiting != null || Rooms.dread(lv.getServer(), lv)) return false;
		At a = ALL.computeIfAbsent(l, k -> new At());
		if (a.day != Ties.today()) { a.day = Ties.today(); a.want = Life.chance(0.88); if (a.next < Life.now) a.next = Life.now + 60 + Rooms.rnd(400); }
		if (a.on == a.want || Life.now < a.next || st.lying != 0 || !formless(l.host)) return false;
		if (near.distanceTo(l.host) > 26) { change(lv, l, a); return false; }
		if (!Life.free(st) || st.moveTo != null || !l.task.isEmpty()) return false;
		ArmorStand s = a.on ? a.stand : stand(l); a.going = true;
		Rooms.task(l, st, "hw:change", null, s == null ? Rooms.spot(l) : s.position().add(Seat.turned(new Vector3f(0, 0, 1.0f), s.getYRot())), 240);
		return true;
	}
	/** (a form's clothes are its own) */
	private static boolean formless(TamableAnimal f) { var d = Seat.part(f, "head"); var c = d == null ? null : ((ItemDisplayAccess) d).bm$item().get(DataComponents.CUSTOM_MODEL_DATA); return c == null || c.floats().isEmpty() || c.floats().get(0) < 0.5f; }
	/** (Rooms.doing) */
	static boolean doing(ServerLevel lv, Rooms.Live l, Life.S st, ServerPlayer near, boolean close) {
		if (!l.task.equals("hw:change")) return false;
		if (!st.arrived && Life.now < l.taskUntil) return true;
		At a = ALL.computeIfAbsent(l, k -> new At()); st.moveTo = null;
		if (a.going) {
			a.going = false; l.taskUntil = Life.now + 40; st.arrived = false; Life.gesture(l.host, "spin", 26, -1); Life.particles(l.host, "minecraft:cloud", 8); Life.at(l.host, "playsound minecraft:item.armor.equip_" + (l.r.key.equals("leo") ? "iron" : "leather") + " neutral @a[distance=..14] ~ ~ ~ 0.8 1");
			change(lv, l, a); a.next = Life.now + 600;
			if (close && a.on && Life.chance(0.7)) Words.say(near, l.host, SAYS.get(l.r.key).get(Rooms.rnd(SAYS.get(l.r.key).size())), Chatter.Kind.REACT, "happy", "");
			return true;
		}
		Rooms.stop(l);
		return true;
	}
	private static void change(ServerLevel lv, Rooms.Live l, At a) { a.on = a.want; down(a); if (a.on) up(lv, l, a); a.unarmed = a.arms != null; }
	/** what's come off, where it goes */
	private static void up(ServerLevel lv, Rooms.Live l, At a) {
		float k = scale(l.r.key); ArmorStand s = stand(l);
		if (s != null) {
			for (EquipmentSlot e : EquipmentSlot.values()) { String m = Rooms.marked(s.getItemBySlot(e)); if (m == null) continue; String[] w = m.split(":"); s.setItemSlot(e, net.minecraft.world.item.ItemStack.EMPTY); for (Rooms.Live o : Rooms.LIVE.values()) if (w.length == 3 && o.r.key.equals(w[0]) && o.r.owner.equals(l.r.owner)) { o.h.put.remove(w[1]); Rooms.dirty = true; } }      // (put away: nobody's taken it)
			a.stand = s; a.stood = s.position(); a.yaw = s.getYRot();
			for (Piece p : SUIT.get(l.r.key)) { Props.Prop q = Seat.prop(lv, s.position().add(Seat.turned(new Vector3f(-p.x * k / 16, p.y * k / 16, 0), a.yaw)), a.yaw, Props.stack("bm:" + p.model)); if (q != null) { q.landed = true; Seat.turn(q.e, new Quaternionf(), k, 0); a.suit.add(q); } }
		}
		BlockPos b = shelf(lv, l); boolean tri = l.r.key.equals("leo"); float mid = tri ? 5.6f : 8.0f;
		if (b != null) {
			var d = lv.getBlockState(b).getValue(ShelfBlock.FACING); float z = tri ? 0.42f : 0.46f, yaw = d.toYRot(); a.shelf = b;
			a.arms = Seat.prop(lv, Vec3.atCenterOf(b).add(-d.getStepX() * 0.13, 0.02, -d.getStepZ() * 0.13).add(Seat.turned(new Vector3f(mid / 16 * z, 0, 0), yaw)), yaw, Props.stack("bm:" + arm(l.r.key)));
			if (a.arms != null) { a.arms.landed = true; Seat.turn(a.arms.e, new Quaternionf().rotateZ((float) Math.PI / 2), z, 0); }
		} else if (s != null) {                                                                      // (leant there, by its armor)
			a.arms = Seat.prop(lv, s.position().add(Seat.turned(new Vector3f(-0.62f, (tri ? 11.8f : 7.8f) * k / 16, 0.05f), a.yaw)), a.yaw, Props.stack("bm:" + arm(l.r.key)));
			if (a.arms != null) { a.arms.landed = true; Seat.turn(a.arms.e, new Quaternionf().rotateZ(-0.09f), k, 0); }
		}
	}
	/** (Town, each second) whoever's gone out, or has to be ready; a stand or a shelf that's been moved, or wanted */
	static void tick() {
		ALL.entrySet().removeIf(e -> {
			Rooms.Live l = e.getKey(); At a = e.getValue();
			if (Rooms.LIVE.get(l.id) != l || l.host == null || l.host.isRemoved() || !(l.host.level() instanceof ServerLevel lv)) { down(a); return true; }
			if (!a.on) return false;
			if (Rooms.dread(lv.getServer(), lv)) { a.want = false; change(lv, l, a); return false; }
			boolean moved = a.stand != null && (!bare(a.stand) || a.stand.isRemoved() || a.stand.position().distanceToSqr(a.stood) > 1e-3 || Math.abs(a.stand.getYRot() - a.yaw) > 0.5) || a.shelf != null && !empty(lv, a.shelf) || a.suit.stream().anyMatch(p -> p.e == null || p.e.isRemoved()) || a.arms != null && (a.arms.e == null || a.arms.e.isRemoved());
			if (l.scan != null && (moved || Life.now % 200 < 20 && (a.stand == null && stand(l) != null || a.shelf == null && shelf(lv, l) != null))) { down(a); up(lv, l, a); a.unarmed = a.arms != null; }
			return false;
		});
	}

	// ================================================================ on it (the pack dresses it afresh each second)
	private static final Set<Integer> IDS = new HashSet<>(), ARMLESS = new HashSet<>();
	/** (Seat.wear) what this part should be in, for that */
	static String map(Display.ItemDisplay d, String m) {
		if (!IDS.contains(d.getId())) return m;
		String to = m.startsWith("waist_") ? "relaxw_" + m.substring(6) : m.startsWith("pool_") ? "relaxp_" + m.substring(5) : m.startsWith("lapr_") ? "relaxr_" + m.substring(5) : m.startsWith("lapl_") ? "relaxl_" + m.substring(5) : "relax_" + m;
		if ((m.equals("le_trident") || m.equals("ce_spear")) && !ARMLESS.contains(d.getId())) return m;
		return Seat.has(to) ? to : m;
	}
	private static String unmap(String m) { for (String[] x : new String[][] { { "relax_", "" }, { "relaxw_", "waist_" }, { "relaxp_", "pool_" }, { "relaxr_", "lapr_" }, { "relaxl_", "lapl_" } }) if (m.startsWith(x[0])) return x[1] + m.substring(x[0].length()); return m; }
	/** (body/Glue, each tick, before it's sent) */
	public static void each(ServerLevel level) {
		IDS.clear(); ARMLESS.clear();
		for (var e : ALL.entrySet()) {
			TamableAnimal f = e.getKey().host; At a = e.getValue();
			if (f == null || f.isRemoved()) continue;
			var b = Bodies.of(f);
			if (b == null) continue;
			for (Display q : b.parts) {
				if (!(q instanceof Display.ItemDisplay d) || d.isRemoved()) continue;
				if (a.on) { IDS.add(d.getId()); if (a.unarmed) ARMLESS.add(d.getId()); }
				var id = f.level() != level ? null : ((ItemDisplayAccess) d).bm$item().get(DataComponents.ITEM_MODEL);
				if (id == null || !id.getNamespace().equals("bm")) continue;
				String p = id.getPath(), was = unmap(p), to = a.on ? map(d, was) : was;
				if (!to.equals(p)) ((ItemDisplayAccess) d).bm$set(Seat.as(d, to));
			}
		}
	}
	/** (/bmcompanion town relax) */
	static boolean now(ServerLevel lv, Rooms.Live l) { if (!has(l.r.key)) return false; At a = ALL.computeIfAbsent(l, k -> new At()); a.day = Ties.today(); a.want = !a.on; a.next = 0; l.nextAct = 0; return true; }
}
