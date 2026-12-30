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
 * weapons on shelves." At home, most days: over to the armor stand, if there's one with nothing on it (or where it is, if there isn't), and what comes off is on that stand till it's wanted; where the trident, or the spear, goes is Arms. Called out, or on a Dread Night, they're in it again. Models: relax_art.py. (Ava's day clothes are Footwear's.)
 */
public final class HomeWear {
	private HomeWear() {}
	private static final Map<String, List<String>> SAYS = Map.of(
		"leo", List.of("At ease. Finally.", "Armor's off. Off duty.", "Feels strange. Good strange."),
		"celi", List.of("That coat weighs more than I do.", "Don't get used to it. It's warm in here, that's all.", "There. I've got ELBOWS. Look."),
		"tul", List.of("Off comes the hat. Feels lighter already.", "Captain's off duty. Coat's on the stand.", "Not a word about the hair, mate."),
		"pearl", List.of("Hat's off, case's down. Clock's officially stopped.", "Ooh, my wrist thanks me for settin' that thing down.", "Shop's closed, sweetheart. Pull up a chair."),
		"demo", List.of("Hood's down. Quiet in here.", "Good to let the air reach my ears for once.", "Not many get to see me with the hood off."),
		"dennis", List.of("Hard hat's on the stand. Clocked out.", "Ah. Forehead feels three pounds lighter.", "Safety gear stays right there till morning."),
		"neighbor", List.of("Beret's off. Evening's mine.", "Do try not to smudge the felt, would you?", "Even a conductor sets the hat down at home."),
		"cecil", List.of("The staff may rest here. Only here.", "A quiet room asks for lighter hands.", "It stays within reach, even at rest."));
	/** what comes off, and where on it that is (relax_art.py / gen_tp_wear.py, and each one's own art): model, right, up, floor */
	private record Piece(String model, float x, float y, boolean floor) {
		Piece(String model, float x, float y) { this(model, x, y, false); }
	}
	private static final Map<String, List<Piece>> SUIT = Map.of(
		"leo", List.of(new Piece("suit_le_body", 0, 14), new Piece("suit_le_head", 0, 26), new Piece("suit_le_armr", 5.4f, 24.2f), new Piece("suit_le_arml", -5.4f, 24.2f)),
		"celi", List.of(new Piece("suit_ce_body", 0, 16.5f), new Piece("suit_ce_armr", 5.5f, 23.8f), new Piece("suit_ce_arml", -5.5f, 23.8f)),
		"tul", List.of(new Piece("suit_tu_body", 0, 14f), new Piece("suit_tu_tails", 0, 14f), new Piece("suit_tu_head", 0, 26f), new Piece("suit_tu_armr", 5.5f, 22.8f), new Piece("suit_tu_arml", -5.5f, 22.8f)),
		"pearl", List.of(new Piece("suit_pmr_hat", 0, 25.5f), new Piece("suit_pmr_case", 10.5f, 0f, true)),
		"demo", List.of(new Piece("suit_dm_hood", 0, 25f)),
		"dennis", List.of(new Piece("suit_dw_helm", 0, 26f)),
		"neighbor", List.of(new Piece("suit_nb_beret", 0, 16.5f)),
		"cecil", List.of(new Piece("suit_cecil_staff", 6f, 20f)));
	private static float scale(String key) { return key.equals("leo") ? 0.96f : key.equals("celi") ? 1.06f : 1.0f; }
	private static String itemLabel(String key) {
		return switch (key) {
			case "leo" -> "Leo's Armor";
			case "celi" -> "Celi's Coat";
			case "tul" -> "Tullius's Coat & Hat";
			case "pearl" -> "Pearlman's Hat & Suitcase";
			case "demo" -> "Democratus's Hood";
			case "dennis" -> "Dennis's Helmet";
			case "neighbor" -> "Neighbor's Beret";
			case "cecil" -> "Cecil's Staff";
			default -> key + "'s Outfit";
		};
	}

	private static final class At { long day = -1; boolean want, on, going; int next; ArmorStand stand; Vec3 stood; float yaw; final List<Props.Prop> suit = new ArrayList<>(); }
	private static final Map<Rooms.Live, At> ALL = new HashMap<>();
	/** owner|key pairs currently in casual wear at home (so dynamic casual wear carries out with you on summon) */
	private static final Set<String> WAS_ON = new HashSet<>();
	private static final Map<TamableAnimal, Boolean> WAS_OUT = new java.util.WeakHashMap<>();
	/** Exact casual/formal state captured on dismiss so Celi/Leo arrive home wearing what they had on in the field. */
	private static final Map<String, Boolean> ARRIVED_WEAR = new HashMap<>();
	private record Fresh(List<Display.ItemDisplay> all, int until, Boolean forceOn) {}
	private static final List<Fresh> FRESH = new ArrayList<>();
	static boolean has(String key) { return SUIT.containsKey(key); }
	/** True while Cecil is at home and still holding his staff (not placed on the stand yet). */
	static boolean staffInHand(Rooms.Live l) {
		if (l == null || !"cecil".equals(l.r.key) || l.visiting != null || l.host == null) return false;
		At a = ALL.get(l);
		return a == null || !a.on;
	}
	static void stopping() { ALL.values().forEach(HomeWear::down); ALL.clear(); IDS.clear(); WAS_ON.clear(); WAS_OUT.clear(); ARRIVED_WEAR.clear(); FRESH.clear(); }
	public static void captureDismiss(String owner, String key, TamableAnimal f) {
		if (!has(key) || key.equals("cecil") || owner == null || f == null || f.entityTags().contains(Rooms.PET)) return;
		Boolean out = WAS_OUT.get(f);
		if (out == null) out = f.level() instanceof ServerLevel lv ? out(lv, f, owner, key) : WAS_ON.contains(owner + "|" + key);
		ARRIVED_WEAR.put(owner + "|" + key, out);
	}
	static void clearArrived(String owner, String key) { if (owner != null && key != null) ARRIVED_WEAR.remove(owner + "|" + key); }
	static void applyArrived(ServerLevel lv, Rooms.Live l) {
		if (l == null || l.host == null || !has(l.r.key)) return;
		Boolean was = ARRIVED_WEAR.remove(l.r.owner + "|" + l.r.key);
		if (was == null) return;
		At a = ALL.computeIfAbsent(l, k -> new At());
		a.on = was;
		a.day = -1; // 4.1e: force HomeWear.live to evaluate and visibly animate walking to armor stand to change into casual wear!
		a.next = Life.now + 80 + Rooms.rnd(120);
		down(a);
		if (a.on) up(lv, l, a);
		apply(lv, l.host, a.on);
	}
	static void freshArrived(ServerLevel lv, java.util.Collection<? extends net.minecraft.world.entity.Entity> parts, String owner, String key) {
		if (!has(key) || owner == null) return;
		Boolean force = ARRIVED_WEAR.get(owner + "|" + key);
		if (force == null) return;
		List<Display.ItemDisplay> all = new ArrayList<>();
		for (var e : parts) if (e instanceof Display.ItemDisplay d && !d.isRemoved()) { all.add(d); if (force) IDS.add(d.getId()); else IDS.remove(d.getId()); }
		if (all.isEmpty()) return;
		Fresh x = new Fresh(all, Life.now + 30, force); FRESH.add(x); dress(x);
	}
	static void freshCurrent(ServerLevel lv, java.util.Collection<? extends net.minecraft.world.entity.Entity> parts, Rooms.Live l) {
		if (l == null || !has(l.r.key)) return;
		At a = ALL.get(l);
		if (a == null) { fresh(lv, parts, l.host, l.r.owner, l.r.key); return; }
		List<Display.ItemDisplay> all = new ArrayList<>();
		for (var e : parts) if (e instanceof Display.ItemDisplay d && !d.isRemoved()) { all.add(d); if (a.on) IDS.add(d.getId()); else IDS.remove(d.getId()); }
		if (all.isEmpty()) return;
		Fresh x = new Fresh(all, Life.now + 30, a.on); FRESH.add(x); dress(x);
	}
	private static void down(At a) { a.suit.forEach(Props.Prop::discard); a.suit.clear(); a.stand = null; }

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

	/** (Rooms.live) true: it's off to change */
	static boolean live(ServerLevel lv, Rooms.Live l, Life.S st, ServerPlayer near) {
		if (!has(l.r.key) || l.visiting != null || Rooms.dread(lv.getServer(), lv)) return false;
		At a = ALL.computeIfAbsent(l, k -> new At());
		String mode = Rooms.wear(l.r.owner, l.r.key); if (!mode.isEmpty()) { a.day = Ties.today(); a.want = mode.equals("on"); }
		if (a.day != Ties.today()) { a.day = Ties.today(); a.want = Life.chance(l.r.key.equals("tul") || l.r.key.equals("pearl") || l.r.key.equals("cecil") ? 0.85 : 0.88); if (a.next < Life.now) a.next = Life.now + 60 + Rooms.rnd(400); }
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
			a.going = false; l.taskUntil = Life.now + 40; st.arrived = false; Life.gesture(l.host, "spin", 32, -1); Life.face(l.host, st.r, "happy", 60); Life.particles(l.host, "minecraft:cloud", 8); Life.at(l.host, "playsound minecraft:item.armor.equip_" + (l.r.key.equals("leo") ? "iron" : "leather") + " neutral @a[distance=..14] ~ ~ ~ 0.8 1");
			change(lv, l, a); a.next = Life.now + 600;
			if (close && a.on && Life.chance(0.7)) Words.say(near, l.host, SAYS.get(l.r.key).get(Rooms.rnd(SAYS.get(l.r.key).size())), Chatter.Kind.REACT, "happy", "");
			return true;
		}
		Rooms.stop(l);
		return true;
	}
	private static void change(ServerLevel lv, Rooms.Live l, At a) { a.on = a.want; String k = l.r.owner + "|" + l.r.key; if (a.on) WAS_ON.add(k); else WAS_ON.remove(k); down(a); if (a.on) up(lv, l, a); }
	/** what's come off, where it goes (armor stand first, then clear wall fallback) */
	private static void up(ServerLevel lv, Rooms.Live l, At a) {
		ArmorStand s = stand(l);
		if (s != null) { hangOn(lv, l, a, s); return; }
		float k = scale(l.r.key);
		// Wall-hang fallback when no armor stand is available (skip paintings, item frames, armor stands, or non-air fronts)
		if (l.scan == null || l.scan.cells.isEmpty()) return;
		for (BlockPos c : l.scan.cells) {
			if (!lv.getBlockState(c).isAir() || !lv.getBlockState(c.above()).isAir()) continue;
			for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
				BlockPos wall = c.relative(d);
				if (!lv.getBlockState(wall).isSolidRender() || !lv.getBlockState(wall.above()).isSolidRender()) continue;
				Vec3 mid = Vec3.atCenterOf(c).add(0, -0.5, 0);
				if (!lv.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, new net.minecraft.world.phys.AABB(mid, mid).inflate(0.8, 1.1, 0.8), e -> e instanceof net.minecraft.world.entity.decoration.HangingEntity || e instanceof ArmorStand).isEmpty()) continue;
				float yaw = d.getOpposite().toYRot();
				Vec3 base = Vec3.atBottomCenterOf(c).add(d.getStepX() * 0.42, 0.05, d.getStepZ() * 0.42);
				for (Piece p : SUIT.get(l.r.key)) {
					Vec3 at = p.floor ? base.add(Seat.turned(new Vector3f(-p.x * k / 16, 0.17f, 0.18f), yaw))
						: base.add(Seat.turned(new Vector3f(-p.x * k / 16, p.y * k / 16, 0), yaw));
					Props.Prop q = Seat.prop(lv, at, yaw + (p.floor ? 12 : 0), Props.stack("bm:" + p.model));
					if (q != null) { q.landed = true; Seat.turn(q.e, new Quaternionf(), p.floor ? 0.85f : k, 0); a.suit.add(q); }
				}
				return;
			}
		}
	}
	private static void hangOn(ServerLevel lv, Rooms.Live l, At a, ArmorStand s) {
		float k = scale(l.r.key);
		for (EquipmentSlot e : EquipmentSlot.values()) { String m = Rooms.marked(s.getItemBySlot(e)); if (m == null) continue; String[] w = m.split(":"); s.setItemSlot(e, net.minecraft.world.item.ItemStack.EMPTY); for (Rooms.Live o : Rooms.LIVE.values()) if (w.length == 3 && o.r.key.equals(w[0]) && o.r.owner.equals(l.r.owner)) { o.h.put.remove(w[1]); Rooms.dirty = true; } }
		a.stand = s; a.stood = s.position(); a.yaw = s.getYRot();
		for (Piece p : SUIT.get(l.r.key)) {
			Vec3 at = p.floor ? s.position().add(Seat.turned(new Vector3f(-p.x * k / 16, 0.22f, 0.12f), a.yaw))
				: s.position().add(Seat.turned(new Vector3f(-p.x * k / 16, p.y * k / 16, 0), a.yaw));
			Props.Prop q = Seat.prop(lv, at, a.yaw + (p.floor ? 12 : 0), Props.stack("bm:" + p.model));
			if (q != null) { q.landed = true; Seat.turn(q.e, new Quaternionf(), p.floor ? 0.85f : k, 0); a.suit.add(q); }
		}
	}
	/** Right-click an armor stand holding Leo's armor or Celi's coat to pick it up; right-click the follower to hand it back (worn 5-10 min minimum). */
	static void initClick() {
		net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
			if (level.isClientSide() || hand != net.minecraft.world.InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || p.isSpectator() || !(level instanceof ServerLevel lv)) return net.minecraft.world.InteractionResult.PASS;
			var held = p.getMainHandItem();
			var cd = held.get(DataComponents.CUSTOM_DATA);
			if (cd != null && cd.copyTag().contains("bmcoat")) {
				var tag = cd.copyTag();
				String owner = tag.getStringOr("owner", ""), key = tag.getStringOr("key", "");
				if (target instanceof ArmorStand as) {
					for (var e : ALL.entrySet()) {
						Rooms.Live l = e.getKey(); At a = e.getValue();
						if (!l.r.owner.equals(owner) || !l.r.key.equals(key)) continue;
						if (!bare(as)) {
							p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("That armor stand isn't empty.").withColor(0xF0A0A0));
							return net.minecraft.world.InteractionResult.SUCCESS;
						}
						if (!p.getAbilities().instabuild) held.shrink(1);
						down(a);
						a.on = true;
						hangOn(lv, l, a, as);
						Life.at(p, "playsound minecraft:item.armor.equip_" + (key.equals("leo") ? "iron" : "leather") + " neutral @a[distance=..10] ~ ~ ~ 0.7 1.1");
						p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("Hung " + itemLabel(key) + " back on the stand.").withColor(0x8AE08A));
						return net.minecraft.world.InteractionResult.SUCCESS;
					}
					return net.minecraft.world.InteractionResult.SUCCESS;
				}
				for (var e : ALL.entrySet()) {
					Rooms.Live l = e.getKey(); At a = e.getValue();
					if (l.host == null || !l.r.owner.equals(owner) || !l.r.key.equals(key) || l.host.level() != lv) continue;
					boolean hitIt = l.host == target || target.getVehicle() == l.host || (target instanceof net.minecraft.world.entity.Interaction && target.distanceToSqr(l.host) < 2.6 * 2.6);
					if (!hitIt) continue;
					if (!p.getAbilities().instabuild) held.shrink(1);
					a.want = false; change(lv, l, a);
					a.next = Life.now + 6000 + Rooms.rnd(6000);                                    // 5-10 minutes minimum before taking it back off
					Life.gesture(l.host, "spin", 26, -1);
					Life.particles(l.host, "minecraft:cloud", 8);
					Life.at(l.host, "playsound minecraft:item.armor.equip_" + (key.equals("leo") ? "iron" : "leather") + " neutral @a[distance=..14] ~ ~ ~ 0.8 1");
					p.sendOverlayMessage(net.minecraft.network.chat.Component.literal(l.info().name() + " put it back on.").withColor(0x8AE08A));
					return net.minecraft.world.InteractionResult.SUCCESS;
				}
				return net.minecraft.world.InteractionResult.PASS;
			}
			if (target instanceof ArmorStand as && held.isEmpty()) {
				for (var e : ALL.entrySet()) {
					Rooms.Live l = e.getKey(); At a = e.getValue();
					if (a.stand != as || !a.on || !l.r.owner.equals(p.getUUID().toString())) continue;
					down(a);
					net.minecraft.world.item.ItemStack it = new net.minecraft.world.item.ItemStack(l.r.key.equals("leo") ? net.minecraft.world.item.Items.IRON_CHESTPLATE : net.minecraft.world.item.Items.LEATHER_CHESTPLATE);
					var pieces = SUIT.get(l.r.key);
					if (pieces != null && !pieces.isEmpty()) it.set(DataComponents.ITEM_MODEL, net.minecraft.resources.Identifier.fromNamespaceAndPath("bm", pieces.get(0).model));
					it.set(DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal(itemLabel(l.r.key)).withColor(0xFFE08A));
					var tag = new net.minecraft.nbt.CompoundTag();
					tag.putString("bmcoat", l.r.key); tag.putString("owner", l.r.owner); tag.putString("key", l.r.key);
					it.set(DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(tag));
					Decor.give(p, it);
					p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("Picked up " + itemLabel(l.r.key) + ".").withColor(0xFFE08A));
					Life.at(p, "playsound minecraft:item.armor.equip_leather neutral @a[distance=..10] ~ ~ ~ 0.7 1.2");
					return net.minecraft.world.InteractionResult.SUCCESS;
				}
			}
			return net.minecraft.world.InteractionResult.PASS;
		});
	}

	/** (Town, each second) whoever's gone out, or has to be ready; a stand or a shelf that's been moved, or wanted */
	static void tick() {
		ALL.entrySet().removeIf(e -> {
			Rooms.Live l = e.getKey(); At a = e.getValue();
			if (Rooms.LIVE.get(l.id) != l || l.host == null || l.host.isRemoved() || !(l.host.level() instanceof ServerLevel lv)) { down(a); return true; }
			if (!a.on) return false;
			if (Rooms.dread(lv.getServer(), lv)) { a.want = false; change(lv, l, a); return false; }
			boolean moved = a.stand != null && (!bare(a.stand) || a.stand.isRemoved() || a.stand.position().distanceToSqr(a.stood) > 1e-3 || Math.abs(a.stand.getYRot() - a.yaw) > 0.5) || a.suit.stream().anyMatch(p -> p.e == null || p.e.isRemoved());
			if (l.scan != null && (moved || Life.now % 200 < 20 && a.stand == null && stand(l) != null)) { down(a); up(lv, l, a); }
			return false;
		});
	}

	// ================================================================ on it (the pack dresses it afresh each second)
	private static final Set<Integer> IDS = new HashSet<>();
	/** (Seat.wear) what this part should be in, for that */
	static String map(Display.ItemDisplay d, String m) {
		if (!IDS.contains(d.getId())) return m;
		if (m.startsWith("cec2_arm")) return Seat.has("bare_" + m) ? "bare_" + m : m;
		String to = m.startsWith("waist_") ? "relaxw_" + m.substring(6) : m.startsWith("pool_") ? "relaxp_" + m.substring(5) : m.startsWith("lapr_") ? "relaxr_" + m.substring(5) : m.startsWith("lapl_") ? "relaxl_" + m.substring(5) : "relax_" + m;
		if ((m.equals("le_trident") || m.equals("ce_spear"))) return m;
		return Seat.has(to) ? to : m;
	}
	private static String unmap(String m) {
		if (m.startsWith("bare_cec2_arm")) return m.substring(5);
		for (String[] x : new String[][] { { "relax_", "" }, { "relaxw_", "waist_" }, { "relaxp_", "pool_" }, { "relaxr_", "lapr_" }, { "relaxl_", "lapl_" } }) if (m.startsWith(x[0])) return x[1] + m.substring(x[0].length());
		return m;
	}
	/** should an active summoned follower wear casual clothes while following you? */
	static boolean out(ServerLevel lv, TamableAnimal f, String owner, String key) {
		if (!has(key) || owner == null || key.equals("cecil")) return false;
		if (f != null && !formless(f)) return false;
		int fm = Rooms.fieldMode(owner, key);
		if (fm == Rooms.FM_OFF || f != null && Outfits.COURT.contains(key) && Outfits.kingdom(f) && !Rooms.wear(owner, key).equals("on")) return false;
		String mode = Rooms.wear(owner, key);
		if (mode.equals("off")) return false;
		if (fm == Rooms.FM_MANUAL || Rooms.keeps(owner, key, "clothes")) return mode.equals("on") || WAS_ON.contains(owner + "|" + key);
		if (fm == Rooms.FM_ALWAYS) return true;
		// FM_SMART: battle-ready in the Nether/End, during Dread Night, or in cold/snowy biomes (< 0.15f); casual on warm beaches for Leo & Celi
		if (lv != null) {
			String dim = lv.dimension().identifier().getPath();
			if (dim.equals("the_nether") || dim.equals("the_end")) return false;
			if (Rooms.dread(lv.getServer(), lv)) return false;
			if (f != null) {
				var bioHolder = lv.getBiome(f.blockPosition());
				if (bioHolder.value().getBaseTemperature() < 0.15f) return false;
				String bio = bioHolder.unwrapKey().map(k -> k.identifier().getPath()).orElse("");
				if ((bio.contains("beach") || bio.contains("dappled_forest")) && (key.equals("leo") || key.equals("celi"))) return true;
			}
		}
		if (key.equals("demo") || key.equals("dennis")) return mode.equals("on");                       // (6.1: out with you, the hood's up, and the helmet's on)
		return mode.equals("on") || WAS_ON.contains(owner + "|" + key);
	}
	/** 4.1f: Any worn hat (straw hat, beanie, cowboy hat, holiday hat, etc.) overrides Leo's helmet with his modeled casual bare head. */
	private static boolean leoHatOff(TamableAnimal f) {
		if (f == null || f.isRemoved() || !f.isAlive()) return false;
		var ci = net.blackmarket.companion.body.Crew.info(f);
		return ci != null && ci.key().equals("leo") && formless(f) && (Accessories.wearingHat(f) || Holidays.wearingHat(f));
	}
	/** (Handover, Arrivals) dress a newly created body in casual wear immediately before anyone sees it (zero flash) */
	static void fresh(ServerLevel lv, java.util.Collection<? extends net.minecraft.world.entity.Entity> parts, TamableAnimal f, String owner, String key) {
		boolean casualOn = out(lv, f, owner, key);
		boolean headOnly = !casualOn && key.equals("leo") && leoHatOff(f);
		if (!casualOn && !headOnly) return;
		List<Display.ItemDisplay> all = new ArrayList<>();
		for (var e : parts) if (e instanceof Display.ItemDisplay d && !d.isRemoved()) {
			if (headOnly) {
				var id = ((ItemDisplayAccess) d).bm$item().get(DataComponents.ITEM_MODEL);
				if (id == null || !id.getNamespace().equals("bm") || !unmap(id.getPath()).startsWith("le_head")) continue;
			}
			all.add(d); IDS.add(d.getId());
		}
		if (all.isEmpty()) return;
		Fresh x = new Fresh(all, Life.now + 30, Boolean.TRUE); FRESH.add(x); dress(x);
	}
	private static void dress(Fresh x) {
		boolean on = x.forceOn == null || x.forceOn;
		for (Display.ItemDisplay d : x.all) {
			if (d.isRemoved()) continue;
			if (on) IDS.add(d.getId()); else IDS.remove(d.getId());
			var id = ((ItemDisplayAccess) d).bm$item().get(DataComponents.ITEM_MODEL);
			if (id == null || !id.getNamespace().equals("bm")) continue;
			String p = id.getPath(), was = unmap(p), to = on ? map(d, was) : was;
			if (!to.equals(p)) ((ItemDisplayAccess) d).bm$set(Seat.as(d, to));
		}
	}
	private static void apply(ServerLevel level, TamableAnimal f, boolean on) {
		var b = Bodies.of(f);
		if (b == null) return;
		boolean hatHead = !on && (leoHatOff(f) || Pajamas.hatless(f) || Outfits.bareheaded(f));
		for (Display q : b.parts) {
			if (!(q instanceof Display.ItemDisplay d) || d.isRemoved()) continue;
			var id = f.level() != level ? null : ((ItemDisplayAccess) d).bm$item().get(DataComponents.ITEM_MODEL);
			if (id == null || !id.getNamespace().equals("bm")) continue;
			String p = id.getPath(), was = unmap(p);
			boolean partOn = on || (hatHead && (was.contains("_head") || was.endsWith("_hat")));
			if (partOn) IDS.add(d.getId());
			String to = partOn ? map(d, was) : was;
			if (!to.equals(p)) ((ItemDisplayAccess) d).bm$set(Seat.as(d, to));
		}
	}
	private static final Map<TamableAnimal, Integer> OUT_AT = new java.util.WeakHashMap<>();

	/** (body/Glue, each tick, before it's sent) */
	public static void each(ServerLevel level) {
		IDS.clear();
		FRESH.removeIf(x -> Life.now > x.until || Life.now < x.until - 60 || x.all.stream().allMatch(net.minecraft.world.entity.Entity::isRemoved));
		for (Fresh x : FRESH) if (!x.all.isEmpty() && x.all.get(0).level() == level) dress(x);
		Set<TamableAnimal> residents = new HashSet<>();
		for (var e : ALL.entrySet()) {
			TamableAnimal f = e.getKey().host; At a = e.getValue();
			if (f == null || f.isRemoved()) continue;
			residents.add(f);
			if (a.on) WAS_ON.add(e.getKey().r.owner + "|" + e.getKey().r.key);
			apply(level, f, a.on && !Outfits.on(f) || Pajamas.on(f));
		}
		for (Life.S st : Life.STATES.values()) {
			TamableAnimal f = st.f;
			if (f.level() != level || f.isRemoved() || residents.contains(f) || !has(st.r.key)) continue;
			if (f.entityTags().contains(Rooms.PET)) { apply(level, f, false); continue; }
			Boolean was = WAS_OUT.get(f);
			Integer at = OUT_AT.get(f);
			boolean on;
			if (was != null && at != null && Life.now - at < 10 && Life.now >= at) {
				on = was;
			} else {
				OUT_AT.put(f, Life.now);
				var ref = f.getOwnerReference();
				String owner = ref == null ? null : ref.getUUID().toString();
				on = out(level, f, owner, st.r.key);
				if (was != null && was != on && Rooms.fieldImmersive(owner, st.r.key) && Footwear.stillBlocked(f, st.owner)) on = was;
			}
			if (Bodies.of(f) != null) FRESH.removeIf(x -> x.all.stream().anyMatch(d -> Bodies.of(f).parts.contains(d)));
			apply(level, f, on && !Outfits.on(f) || Pajamas.on(f));
			WAS_OUT.put(f, on);
			if (was != null && was != on) {
				Life.particles(f, "minecraft:cloud", 8);
				Life.at(f, "playsound minecraft:item.armor.equip_" + (st.r.key.equals("leo") ? "iron" : "leather") + " neutral @a[distance=..14] ~ ~ ~ 0.8 1");
				if (!Life.busy(st) && st.lying == 0) { Life.gesture(f, "spin", 32, -1); Life.face(f, st.r, "happy", 60); }
			}
		}
	}
	/** (Rooms: the button on its page) as soon as it's a moment */
	static void asked(Rooms.Live l) { At a = ALL.get(l); if (a != null) { a.next = 0; if (Rooms.wear(l.r.owner, l.r.key).isEmpty()) a.day = -1; } l.nextAct = 0; }
	/** (/bmcompanion town relax) */
	static boolean now(ServerLevel lv, Rooms.Live l) { if (!has(l.r.key)) return false; At a = ALL.computeIfAbsent(l, k -> new At()); a.day = Ties.today(); a.want = !a.on; a.next = 0; l.nextAct = 0; return true; }
}
