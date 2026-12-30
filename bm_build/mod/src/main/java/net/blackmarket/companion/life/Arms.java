package net.blackmarket.companion.life;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.blackmarket.companion.body.Bodies;
import net.blackmarket.companion.mixin.DisplayAccess;
import net.blackmarket.companion.mixin.ItemDisplayAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ShelfBlock;
import net.minecraft.world.level.block.entity.ShelfBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * 3.8c: WEAPONS PUT BY. The owner: "allow followers with weapons to lean them against the wall or mount them on the wall even if no shelf is available ... they must be protected against the player taking them. Breaking the block their on or dismissing the
 * follower from the room removes the weapon." At home, most days, it's put on an empty shelf, hung on a bit of wall with nothing on it, or stood against one, whichever that follower's like; and it isn't in its hand till it's wanted: called out, or on a
 * Dread Night. What's on the wall is a picture (a display, nothing to click or hit): there's nothing to take. With what's behind it gone (or something else put there), so is it, and it's back in hand; another place is found in a while.
 */
public final class Arms {
	private Arms() {}

	/** part: the role on its body. axis: the way it's long (sign: toward its head); at: its middle, from its model's; how long, how thick, at the body's size 1 (measured off the art) */
	private record Kind(String part, int axis, int sign, Vector3f at, float len, float thick, boolean hangs) {}
	private static final Map<String, Kind> KINDS = Map.ofEntries(
		Map.entry("emma", new Kind("armr", 2, -1, new Vector3f(0, 0, 0), 1.916f, 0.16f, false)),
		Map.entry("celi", new Kind("spear", 1, 1, new Vector3f(0, 0.491f, 0), 1.96f, 0.224f, false)),
		Map.entry("leo", new Kind("trident", 1, 1, new Vector3f(0, 0.436f, 0), 2.35f, 0.35f, true)),
		Map.entry("demo", new Kind("scythe", 1, 1, new Vector3f(0.4875f, 0.309f, 0), 2.27f, 0.34f, true)),
		Map.entry("dennis", new Kind("wrench", 1, 1, new Vector3f(0, -0.172f, -0.075f), 0.444f, 0.094f, true)),
		Map.entry("neighbor", new Kind("baton", 2, -1, new Vector3f(0, -0.019f, -0.231f), 0.488f, 0.088f, true)),
		Map.entry("capshun", new Kind("tool", 0, 1, new Vector3f(0.066f, -0.066f, 0), 0.531f, 0.03f, true)),
		Map.entry("tul", new Kind("gun", 2, -1, new Vector3f(0.0156f, -0.031f, -0.272f), 1.83f, 0.37f, false)),
		Map.entry("chef", new Kind("ladle", 1, 1, new Vector3f(0, -0.1125f, 0), 0.425f, 0.1375f, true)),
		Map.entry("lightbringer", new Kind("staff", 1, 1, new Vector3f(0, 0.297f, 0), 2.04f, 0.1125f, false)),
		Map.entry("sovereign", new Kind("weapon", 2, -1, new Vector3f(0, 0, -0.59f), 1.63f, 0.08f, true)));

	private static String weaponLabel(String key) {
		return switch (key) {
			case "emma" -> "Emma's Battle Axe";
			case "celi" -> "Celi's Spear";
			case "leo" -> "Leo's Trident";
			case "demo" -> "Democratus's Scythe";
			case "dennis" -> "Dennis's Wrench";
			case "neighbor" -> "Neighbor's Baton";
			case "capshun" -> "Capshun's Pencil";
			case "tul" -> "Tullius's Blaster";
			case "chef" -> "Chef's Ladle";
			case "lightbringer" -> "Lightbringer's Staff";
			case "sovereign" -> "Sovereign's Blade";
			default -> key + "'s Weapon";
		};
	}
	private static boolean isEmmaWraithArm(Display.ItemDisplay d) {
		if (d == null) return false;
		var id = ((ItemDisplayAccess) d).bm$item().get(DataComponents.ITEM_MODEL);
		if (id == null || !id.getNamespace().equals("bm")) return false;
		String p = id.getPath();
		return (p.startsWith("ew") || p.startsWith("ee") || p.startsWith("emkw")) && (p.endsWith("_armr") || p.endsWith("_armr_free"));
	}

	/** 4.2d: Persisted player-chosen weapon placement spots (owner|key -> dim, kind, pos, side). */
	private static final class SavedSpot { String dim = ""; int kind; long pos; String side = "north"; }
	private static Map<String, SavedSpot> SAVED = new HashMap<>();
	private static java.nio.file.Path file;
	private static boolean dirty;
	private static final com.google.gson.Gson GSON = new com.google.gson.GsonBuilder().setPrettyPrinting().create();
	static void load(net.minecraft.server.MinecraftServer s) {
		file = s.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("data").resolve("bmcompanion_arms.json");
		SAVED = new HashMap<>(); dirty = false;
		try {
			if (java.nio.file.Files.exists(file)) {
				var type = new com.google.gson.reflect.TypeToken<Map<String, SavedSpot>>() {}.getType();
				Map<String, SavedSpot> loaded = GSON.fromJson(java.nio.file.Files.readString(file), type);
				if (loaded != null) SAVED = loaded;
			}
		} catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: saved arm spots didn't load: {}", e.toString()); }
	}
	static void save() {
		if (!dirty || file == null) return;
		try {
			java.nio.file.Files.createDirectories(file.getParent());
			java.nio.file.Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
			java.nio.file.Files.writeString(tmp, GSON.toJson(SAVED));
			java.nio.file.Files.move(tmp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE);
			dirty = false;
		} catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: saved arm spots didn't save: {}", e.toString()); }
	}
	private static Spot savedSpot(ServerLevel lv, Rooms.Live l) {
		SavedSpot ss = SAVED.get(l.r.owner + "|" + l.r.key);
		if (ss == null || !ss.dim.equals(lv.dimension().identifier().toString())) return null;
		BlockPos base = BlockPos.of(ss.pos);
		Direction side = Direction.byName(ss.side);
		if (side == null || !side.getAxis().isHorizontal()) side = Direction.NORTH;
		List<BlockPos> cells = ss.kind == 2 ? List.of(base.immutable(), base.above().immutable()) : List.of(base.immutable());
		Spot sp = new Spot(ss.kind, cells, side);
		return stands(lv, sp) ? sp : null;
	}
	private static void rememberSpot(ServerLevel lv, Rooms.Live l, Spot sp) {
		SavedSpot ss = new SavedSpot();
		ss.dim = lv.dimension().identifier().toString();
		ss.kind = sp.kind;
		ss.pos = sp.cells.get(0).asLong();
		ss.side = sp.side.getName();
		SAVED.put(l.r.owner + "|" + l.r.key, ss);
		dirty = true;
		save();
	}

	private static final class At { long day = -1; boolean want, up; int next; Spot spot; Props.Prop p, p2; Interaction hit; TamableAnimal f; }
	/** kind 0: on a shelf, 1: on the wall, 2: against it. cells: what it's in front of (or on); side: the way it faces, out from the wall */
	private record Spot(int kind, List<BlockPos> cells, Direction side) {}
	private static final Map<Rooms.Live, At> ALL = new HashMap<>();
	/** (Ferro) which way a weapon lies: {axis, its middle x y z, how long} */
	static float[] lay(String key) { Kind k = KINDS.get(key); return k == null ? new float[] { 1, 0, 0, 0, 1 } : new float[] { k.axis, k.at.x, k.at.y, k.at.z, k.len }; }
	static boolean has(String key) { return KINDS.containsKey(key); }
	/** True while an at-home follower still has their weapon (or Cecil's staff) in hand and hasn't set it down yet. */
	static boolean armedAtHome(Rooms.Live l) {
		if (l == null || l.host == null || l.visiting != null) return false;
		if (HomeWear.staffInHand(l)) return true;
		Kind k = KINDS.get(l.r.key);
		if (k == null) return false;
		At a = ALL.get(l);
		if (a != null && a.up) return false;
		if (l.r.key.equals("emma")) {
			Display.ItemDisplay arm = Seat.part(l.host, k.part);
			return arm != null && isEmmaWraithArm(arm) && !(Life.STATES.get(l.host) instanceof Life.S st && st.lying != 0);
		}
		return Seat.part(l.host, k.part) != null;
	}
	/** Asks an armed at-home follower to put their weapon away before starting a hand-using activity. Returns true if walking to put it down now. */
	static boolean requestPutDown(ServerLevel lv, Rooms.Live l, Life.S st, ServerPlayer near) {
		if (!armedAtHome(l) || !has(l.r.key) || Rooms.dread(lv.getServer(), lv) || !Life.free(st) || st.moveTo != null || !l.task.isEmpty()) return false;
		At a = ALL.computeIfAbsent(l, x -> new At());
		a.day = Ties.today();
		a.want = true;
		a.next = 0;
		return live(lv, l, st, near);
	}
	static void stopping() { save(); ALL.values().forEach(Arms::down); ALL.clear(); }
	private static void down(At a) { if (a.p != null) a.p.discard(); a.p = null; if (a.p2 != null) a.p2.discard(); a.p2 = null; if (a.hit != null && !a.hit.isRemoved()) a.hit.discard(); a.hit = null; a.spot = null; a.up = false; }
	/** (Rooms.scan, Decor.clear) that's somebody's weapon there: nothing else goes on it */
	static boolean kept(BlockPos b) { for (At a : ALL.values()) if (a.up && a.spot.cells.contains(b)) return true; return false; }

	// ---------------------------------------------------------------- where
	private static boolean shelf(ServerLevel lv, BlockPos c) { return lv.getBlockState(c).getBlock() instanceof ShelfBlock && lv.getBlockEntity(c) instanceof ShelfBlockEntity s && s.getItems().stream().allMatch(ItemStack::isEmpty); }
	/** air, a sturdy wall behind it, no frame, painting, or bit of decoration on it */
	private static boolean wall(ServerLevel lv, BlockPos c, Direction side) {
		BlockPos w = c.relative(side.getOpposite());
		return lv.getBlockState(c).isAir() && lv.getBlockState(w).isFaceSturdy(lv, w, side) && lv.getEntitiesOfClass(net.minecraft.world.entity.decoration.HangingEntity.class, new AABB(c).deflate(0.02), e -> !e.isRemoved()).isEmpty()
			&& lv.getEntitiesOfClass(Interaction.class, new AABB(c).deflate(0.1), e -> e.entityTags().contains(Decor.PUT) || e.entityTags().contains(Trimmings.HIT)).isEmpty();
	}
	private static boolean stands(ServerLevel lv, Spot s) {
		if (s.kind == 0) return shelf(lv, s.cells.get(0));
		for (BlockPos c : s.cells) if (!wall(lv, c, s.side)) return false;
		return s.kind != 2 || lv.getBlockState(s.cells.get(0).below()).isFaceSturdy(lv, s.cells.get(0).below(), Direction.UP);
	}
	private static Spot spot(ServerLevel lv, Rooms.Live l, Kind k, float size) {
		// 4.2d: Always honor the player's saved weapon placement spot first!
		Spot saved = savedSpot(lv, l);
		if (saved != null) return saved;
		BlockPos home = new BlockPos(l.r.x, l.r.y, l.r.z), best = null;
		if (k.len * size > 0.8f) for (BlockPos c : l.scan.cells) if (shelf(lv, c) && !lv.getBlockState(c.below()).isFaceSturdy(lv, c.below(), Direction.UP) && !kept(c) && (best == null || c.asLong() < best.asLong())) best = c.immutable();
		if (best != null) return new Spot(0, List.of(best), lv.getBlockState(best).getValue(ShelfBlock.FACING));
		boolean hangs = k.hangs || Boolean.getBoolean("bmcompanion.hang");
		Spot a = hangs ? hung(lv, l, k, size, home) : leant(lv, l, k, size, home);
		return a != null ? a : hangs ? leant(lv, l, k, size, home) : hung(lv, l, k, size, home);
	}
	/** a bit of wall as long as it is, at the height of your chest */
	private static Spot hung(ServerLevel lv, Rooms.Live l, Kind k, float size, BlockPos home) {
		int n = k.len * size <= 0.8f ? 1 : (int) Math.ceil(k.len * size + 0.1f); Spot best = null; double bd = 1e9;
		for (BlockPos s : l.scan.stands) {
			BlockPos c = s.above();
			for (Direction d : Direction.Plane.HORIZONTAL) {
				double dist = c.distSqr(home); if (dist >= bd || !l.scan.cells.contains(c)) continue;
				List<BlockPos> run = new ArrayList<>(); Direction along = d.getCounterClockWise();
				for (int i = 0; i < n; i++) { BlockPos q = c.relative(along, i).immutable(); if (!l.scan.cells.contains(q) || kept(q) || !wall(lv, q, d) || !Trimmings.open(lv, q, d)) break; run.add(q); }
				if (run.size() == n) { bd = dist; best = new Spot(1, run, d); }
			}
		}
		return best;
	}
	/** a corner if there is one, or anywhere along a wall: with nobody's things there */
	private static Spot leant(ServerLevel lv, Rooms.Live l, Kind k, float size, BlockPos home) {
		if (k.len * size <= 0.8f) return null;
		Spot best = null; double bd = 1e9;
		for (BlockPos c : l.scan.stands) for (Direction d : Direction.Plane.HORIZONTAL) {
			BlockPos up = c.above(); if (kept(c) || kept(up) || !wall(lv, c, d) || !wall(lv, up, d) || !Trimmings.open(lv, up, d)) continue;
			if (!lv.getEntitiesOfClass(Display.ItemDisplay.class, new AABB(c), e -> e.entityTags().contains("bm.lifeprop")).isEmpty()) continue;
			int walls = 0; for (Direction q : Direction.Plane.HORIZONTAL) if (lv.getBlockState(c.relative(q)).isFaceSturdy(lv, c.relative(q), q.getOpposite())) walls++;
			double v = Math.sqrt(c.distSqr(home)) - (walls == 2 ? 6 : walls > 2 ? -3 : 0); if (c.distSqr(home) < 2.5) v += 8;       // (not right in the way in)
			if (v < bd) { bd = v; best = new Spot(2, List.of(c.immutable(), up.immutable()), d); }
		}
		return best;
	}

	/** it's put there: turned with its flat side to the wall */
	private static boolean put(ServerLevel lv, Rooms.Live l, At a, Kind k, Display.ItemDisplay arm, Spot s) {
		float size = size(arm), z = s.kind == 0 ? Math.min(size, 0.94f / k.len) : size, len = k.len * z, thick = k.thick * z; boolean small = len <= 0.8f && s.kind == 1;
		// (the model's own directions, half a turn round as a display draws it: along it, and through it)
		Vector3f along = new Vector3f(), thin = new Vector3f(-1, 0, 0), mid = new Vector3f(-k.at.x, k.at.y, -k.at.z); along.setComponent(k.axis, k.axis == 1 ? k.sign : -k.sign); if (k.axis == 1) thin.set(0, 0, -1);
		float lean = 0.2f; Vector3f to = s.kind == 2 ? new Vector3f(0, (float) Math.cos(lean), -(float) Math.sin(lean)) : small ? new Vector3f(0, 1, 0) : new Vector3f(1, 0, 0), out = s.kind == 2 ? new Vector3f(0, (float) Math.sin(lean), (float) Math.cos(lean)) : new Vector3f(0, 0, 1);
		Matrix3f turn = new Matrix3f(to, out, new Vector3f(to).cross(out)).mul(new Matrix3f(along, thin, new Vector3f(along).cross(thin)).transpose()); Quaternionf q = turn.getNormalizedRotation(new Quaternionf());
		Vec3 c = Vec3.ZERO; for (BlockPos b : s.cells) c = c.add(Vec3.atCenterOf(b)); c = c.scale(1.0 / s.cells.size());
		double back = 0.5 - thick / 2 - 0.015, y = c.y; if (s.kind == 0) { back = 0.13; y += 0.02; }
		if (s.kind == 2) { back = 0.5 - 0.015 - thick / 2 - len / 2 * Math.sin(lean); y = s.cells.get(0).getY() + len / 2 * Math.cos(lean) + thick / 2 * Math.sin(lean); }
		c = new Vec3(c.x - s.side.getStepX() * back, y, c.z - s.side.getStepZ() * back).subtract(Seat.turned(q.transform(mid).mul(z), s.side.toYRot()));
		ItemStack it = l.r.key.equals("emma") ? Props.stack("bm:suit_emma_axe") : real(arm); if (it.isEmpty()) return false;
		a.p = Seat.prop(lv, c, s.side.toYRot(), it.copy()); if (a.p == null) return false;
		a.p.landed = true; Seat.turn(a.p.e, q, z, 0); a.spot = s; a.up = true;
		if (l.r.key.equals("tul") && Seat.part(l.host, "harpoon") instanceof Display.ItemDisplay h && s.kind != 0) {                 // (6.1: and his harpoon by it: beside it on the floor, or under it on the wall)
			float hz = size(h); Vec3 w = c.add(s.kind == 2 ? new Vec3(-s.side.getStepZ() * 0.42, 0.12, s.side.getStepX() * 0.42) : new Vec3(0, -0.42, 0)); a.p2 = Seat.prop(lv, w, s.side.toYRot(), real(h).copy()); if (a.p2 != null) { a.p2.landed = true; Seat.turn(a.p2.e, q, hz, 0); }
		}
		if (a.hit != null && !a.hit.isRemoved()) a.hit.discard();
		var hb = net.minecraft.world.entity.EntityTypes.INTERACTION.create(lv, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
		if (hb != null) {
			hb.addTag("bm.armbox");
			hb.setPos(c.x, Math.max(s.cells.get(0).getY(), c.y - 0.55), c.z);
			hb.setWidth(0.55f); hb.setHeight(s.kind == 2 ? 1.55f : 0.75f);
			lv.addFreshEntity(hb);
			a.hit = hb;
		}
		return true;
	}
	/** 4.2d: Players can right-click placed follower weapons to pick them up, move them (saved persistently!), or hand them back to the follower at home. */
	static void initClick() {
		net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
			if (level.isClientSide() || hand != net.minecraft.world.InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || p.isSpectator() || !(level instanceof ServerLevel lv)) return net.minecraft.world.InteractionResult.PASS;
			ItemStack held = p.getMainHandItem();
			var cd = held.get(DataComponents.CUSTOM_DATA);
			if (cd != null && cd.copyTag().contains("bmarm")) {
				var tag = cd.copyTag();
				String owner = tag.getStringOr("owner", ""), key = tag.getStringOr("key", "");
				for (var e : ALL.entrySet()) {
					Rooms.Live l = e.getKey(); At a = e.getValue();
					if (l.host == null || !l.r.owner.equals(owner) || !l.r.key.equals(key) || l.host.level() != lv) continue;
					boolean hitIt = l.host == target || target.getVehicle() == l.host || (target instanceof Interaction && target.distanceToSqr(l.host) < 2.6 * 2.6);
					if (!hitIt) continue;
					if (!p.getAbilities().instabuild) held.shrink(1);
					down(a);
					a.want = false;
					a.next = Life.now + 6000 + Rooms.rnd(6000); // 5-10 minutes before putting it away again
					Life.gesture(l.host, "nod", 24, p.getId());
					Life.at(l.host, "playsound minecraft:item.armor.equip_iron neutral @a[distance=..12] ~ ~ ~ 0.65 1.15");
					p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("Handed " + weaponLabel(key) + " back to " + l.info().name() + ".").withColor(0x8AE08A));
					return net.minecraft.world.InteractionResult.SUCCESS;
				}
				return net.minecraft.world.InteractionResult.PASS;
			}
			if (target instanceof Interaction inter && inter.entityTags().contains("bm.armbox") && held.isEmpty()) {
				for (var e : ALL.entrySet()) {
					Rooms.Live l = e.getKey(); At a = e.getValue();
					if (a.hit != inter || !a.up || !l.r.owner.equals(p.getUUID().toString())) continue;
					ItemStack icon = a.p != null && a.p.e != null ? ((ItemDisplayAccess) a.p.e).bm$item().copy() : Props.stack("minecraft:iron_sword");
					icon.set(DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal(weaponLabel(l.r.key)).withColor(0xFFE08A));
					var tag = new net.minecraft.nbt.CompoundTag();
					tag.putString("bmarm", l.r.key); tag.putString("owner", l.r.owner); tag.putString("key", l.r.key);
					icon.set(DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(tag));
					down(a);
					a.want = true;
					a.next = Life.now + 12000;
					Decor.give(p, icon);
					Life.at(p, "playsound minecraft:item.armor.equip_iron neutral @a[distance=..10] ~ ~ ~ 0.6 1.25");
					p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("Picked up " + weaponLabel(l.r.key) + " — right-click a wall/shelf to save its spot, or hand it back!").withColor(0xFFE08A));
					return net.minecraft.world.InteractionResult.SUCCESS;
				}
			}
			return net.minecraft.world.InteractionResult.PASS;
		});
		net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (level.isClientSide() || hand != net.minecraft.world.InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || p.isSpectator() || !(level instanceof ServerLevel lv)) return net.minecraft.world.InteractionResult.PASS;
			ItemStack held = p.getMainHandItem();
			var cd = held.get(DataComponents.CUSTOM_DATA);
			if (cd == null || !cd.copyTag().contains("bmarm")) return net.minecraft.world.InteractionResult.PASS;
			var tag = cd.copyTag();
			String owner = tag.getStringOr("owner", ""), key = tag.getStringOr("key", "");
			if (!owner.equals(p.getUUID().toString())) return net.minecraft.world.InteractionResult.PASS;
			Rooms.Live l = null;
			for (Rooms.Live x : Rooms.LIVE.values()) if (x.r.owner.equals(owner) && x.r.key.equals(key) && x.r.dim.equals(lv.dimension().identifier().toString())) { l = x; break; }
			if (l == null || l.host == null) return net.minecraft.world.InteractionResult.PASS;
			Kind k = KINDS.get(key);
			if (k == null) return net.minecraft.world.InteractionResult.PASS;
			Display.ItemDisplay arm = Seat.part(l.host, k.part);
			if (arm == null) return net.minecraft.world.InteractionResult.PASS;
			BlockPos clicked = hit.getBlockPos();
			Direction face = hit.getDirection();
			Spot sp = null;
			if (shelf(lv, clicked)) {
				sp = new Spot(0, List.of(clicked.immutable()), lv.getBlockState(clicked).getValue(ShelfBlock.FACING));
			} else if (face.getAxis().isHorizontal()) {
				BlockPos front = clicked.relative(face);
				if (lv.getBlockState(front.below()).isFaceSturdy(lv, front.below(), Direction.UP) && wall(lv, front, face) && wall(lv, front.above(), face)) {
					sp = new Spot(2, List.of(front.immutable(), front.above().immutable()), face);
				} else if (wall(lv, front, face)) {
					sp = new Spot(1, List.of(front.immutable()), face);
				}
			} else if (face == Direction.UP) {
				BlockPos front = clicked.above();
				for (Direction d : Direction.Plane.HORIZONTAL) {
					if (wall(lv, front, d) && wall(lv, front.above(), d)) {
						sp = new Spot(2, List.of(front.immutable(), front.above().immutable()), d);
						break;
					}
				}
			}
			if (sp == null) {
				p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("Try clicking an empty shelf or a clear wall spot.").withColor(0xF0A0A0));
				return net.minecraft.world.InteractionResult.SUCCESS;
			}
			At a = ALL.computeIfAbsent(l, x -> new At());
			down(a);
			if (put(lv, l, a, k, arm, sp)) {
				rememberSpot(lv, l, sp);
				a.want = true; a.next = Life.now + 1200;
				if (!p.getAbilities().instabuild) held.shrink(1);
				Life.at(p, "playsound minecraft:block.wood.place neutral @a[distance=..10] ~ ~ ~ 0.6 1.2");
				p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("Saved " + weaponLabel(key) + "'s spot!").withColor(0x8AE08A));
			}
			return net.minecraft.world.InteractionResult.SUCCESS;
		});
	}
	private static float size(Display.ItemDisplay arm) { float s = DisplayAccess.bm$transformation(arm.getEntityData()).scale().x(); return s > 0.3f && s < 2.5f ? s : 0.9f; }

	// ---------------------------------------------------------------- when
	/** (Rooms.live) true: it's off to put it by, or to fetch it */
	static boolean live(ServerLevel lv, Rooms.Live l, Life.S st, ServerPlayer near) {
		Kind k = KINDS.get(l.r.key);
		if (k == null || l.visiting != null || Rooms.dread(lv.getServer(), lv)) return false;
		At a = ALL.computeIfAbsent(l, x -> new At());
		if (a.day != Ties.today()) { a.day = Ties.today(); a.want = l.r.key.equals("emma") || Life.chance(0.92); if (a.next < Life.now) a.next = Life.now + (l.r.key.equals("emma") ? 20 + Rooms.rnd(40) : 80 + Rooms.rnd(300)); }
		if (a.up == a.want || Life.now < a.next || st.lying != 0) return false;
		if (!a.want) { a.next = Life.now + 200; if (near != null && near.distanceTo(l.host) > 26) { down(a); return false; } }
		if (!Life.free(st) || st.moveTo != null || !l.task.isEmpty()) return false;
		Display.ItemDisplay arm = Seat.part(l.host, k.part);
		if (arm == null || (l.r.key.equals("emma") && !isEmmaWraithArm(arm))) { a.next = Life.now + (l.r.key.equals("emma") ? 100 : 600); return false; }
		if (a.want) { a.spot = spot(lv, l, k, size(arm)); if (a.spot == null) { a.next = Life.now + (l.r.key.equals("emma") ? 200 : 1200); return false; } if (near != null && near.distanceTo(l.host) > 26) { put(lv, l, a, k, arm, a.spot); return false; } }
		BlockPos c = a.spot.cells.get(a.spot.cells.size() / 2), floor = null; double bd = 1e9;
		for (BlockPos b : l.scan.stands) { if (a.spot.kind == 2 && b.equals(a.spot.cells.get(0))) continue; double d = Vec3.atBottomCenterOf(b).distanceToSqr(Vec3.atCenterOf(c).add(a.spot.side.getStepX() * 0.6, -1.2, a.spot.side.getStepZ() * 0.6)); if (d < bd) { bd = d; floor = b; } }
		if (floor == null) return false;
		l.at = c; Rooms.task(l, st, "hw:arms", c, Vec3.atBottomCenterOf(floor), 240);
		return true;
	}
	/** (Rooms.doing) */
	static boolean doing(ServerLevel lv, Rooms.Live l, Life.S st) {
		if (!l.task.equals("hw:arms")) return false;
		if (!st.arrived && Life.now < l.taskUntil) return true;
		At a = ALL.computeIfAbsent(l, x -> new At()); Kind k = KINDS.get(l.r.key); st.moveTo = null;
		if (l.at != null) {
			BlockPos at = l.at; l.at = null; l.taskUntil = Life.now + 50; st.arrived = false;
			Life.hold(st, Care.toward(l.host.position(), Vec3.atCenterOf(at)), 46); boolean low = a.spot != null && a.spot.kind == 2; Life.gesture(l.host, low ? "bow" : "point", 30, -1);
			Duo.later(14, () -> {
				if (l.host == null || l.host.isRemoved() || !l.task.equals("hw:arms")) return;
				if (a.up) down(a); else { Display.ItemDisplay arm = Seat.part(l.host, k.part); Spot s = a.spot; a.spot = null; if (arm == null || s == null || !stands(lv, s) || !put(lv, l, a, k, arm, s)) { a.next = Life.now + 600; return; } }
				Life.at(l.host, "playsound minecraft:" + (low ? "block.wood.place" : "item.armor.equip_iron") + " neutral @a[distance=..14] ~ ~ ~ 0.5 1.2"); a.next = Life.now + 400;
			});
			return true;
		}
		Rooms.stop(l);
		return true;
	}
	/** (Town, each second) is what it's on still there? */
	static void tick() {
		for (var e : ALL.entrySet()) {
			Rooms.Live l = e.getKey(); At a = e.getValue();
			if (!a.up || l.host == null || !(l.host.level() instanceof ServerLevel lv)) continue;
			if (Rooms.dread(lv.getServer(), lv)) { down(a); a.next = Life.now + 400; continue; }
			if (!lv.isLoaded(a.spot.cells.get(0))) continue;
			if (a.p.e == null || a.p.e.isRemoved() || !stands(lv, a.spot)) { down(a); a.next = Life.now + 900 + Rooms.rnd(900); }
		}
	}

	// ---------------------------------------------------------------- not in its hand
	private static final String GONE = "hung_up";                                          // (a model with nothing in it)
	private static final Map<Integer, ItemStack> HID = new HashMap<>();
	private static boolean gone(Display.ItemDisplay d) { var id = ((ItemDisplayAccess) d).bm$item().get(DataComponents.ITEM_MODEL); return id != null && id.getPath().equals(GONE); }
	private static ItemStack real(Display.ItemDisplay d) { return gone(d) ? HID.getOrDefault(d.getId(), ItemStack.EMPTY) : ((ItemDisplayAccess) d).bm$item(); }
	/** (body/Glue, each tick, before it's sent: the pack dresses it afresh every second) */
	public static void each(ServerLevel level) {
		if (ALL.isEmpty()) return;
		for (var it = ALL.entrySet().iterator(); it.hasNext(); ) {
			var e = it.next(); Rooms.Live l = e.getKey(); At a = e.getValue();
			if (l.host == null || l.host.isRemoved() || Rooms.LIVE.get(l.id) != l || a.f != null && a.f != l.host) { down(a); it.remove(); continue; }      // (away with you, and it has it with it)
			a.f = l.host;
			if (l.host.level() != level || !(Bodies.of(l.host) instanceof Bodies.Body)) continue;
			Display.ItemDisplay d = Seat.part(l.host, KINDS.get(l.r.key).part);
			if (d == null) continue;
			if (l.r.key.equals("emma")) {
				// 4.2d/4.2f: Swap Emma's Wraithfire armr model <-> armr_free (both when axe is placed on wall AND while sleeping in bed so it never stabs the ceiling!)
				if (!isEmmaWraithArm(d)) continue;
				boolean hideAxe = a.up || (Life.STATES.get(l.host) instanceof Life.S st && st.lying != 0);
				var id = ((ItemDisplayAccess) d).bm$item().get(DataComponents.ITEM_MODEL);
				String p = id.getPath();
				// (4.4, the owner: "with the ethereal outfit override, she still leans the axe with the wraithfire skin on the wall": it's whichever one she'd be holding, and changes when she does)
				String axe = "suit_" + p.substring(0, p.indexOf("_armr")) + "_axe";
				if (a.up && a.p != null && a.p.e instanceof Display.ItemDisplay shown && Seat.has(axe) && !net.minecraft.resources.Identifier.fromNamespaceAndPath("bm", axe).equals(((ItemDisplayAccess) shown).bm$item().get(DataComponents.ITEM_MODEL))) ((ItemDisplayAccess) shown).bm$set(Seat.as(shown, axe));
				if (hideAxe && !p.endsWith("_free")) {
					String freeModel = p + "_free";
					if (Seat.has(freeModel)) { HID.put(d.getId(), ((ItemDisplayAccess) d).bm$item().copy()); ((ItemDisplayAccess) d).bm$set(Seat.as(d, freeModel)); }
				} else if (!hideAxe && p.endsWith("_free") && HID.remove(d.getId()) instanceof ItemStack was) {
					((ItemDisplayAccess) d).bm$set(was);
				}
				continue;
			}
			if (l.r.key.equals("demo") || l.r.key.equals("tul")) relax(l.host, l.r.key, a.up);
			if (a.up && !gone(d)) { HID.put(d.getId(), ((ItemDisplayAccess) d).bm$item().copy()); ((ItemDisplayAccess) d).bm$set(Seat.as(d, GONE)); }
			else if (!a.up && gone(d) && HID.remove(d.getId()) instanceof ItemStack was) ((ItemDisplayAccess) d).bm$set(was);
		}
	}
	/** 6.1, the owner, of Democratus: "his arm is still raised upwards even though his scythe isn't against his shoulders"; of Tullius: "his arms should relax when he places it down". Nothing in it, so it hangs: as the other one does, and swinging against it as he walks. (Turned as it's written, before it's
	 *  sent; what it was left with is kept, so that it's never done twice.) Tullius puts his harpoon by with his gun */
	private static final Map<Display.ItemDisplay, com.mojang.math.Transformation> EASED = new java.util.WeakHashMap<>();
	private static void relax(TamableAnimal f, String key, boolean up) {
		if (key.equals("tul") && Seat.part(f, "harpoon") instanceof Display.ItemDisplay h) {
			if (up && !gone(h)) { HID.put(h.getId(), ((ItemDisplayAccess) h).bm$item().copy()); ((ItemDisplayAccess) h).bm$set(Seat.as(h, GONE)); }
			else if (!up && gone(h) && HID.remove(h.getId()) instanceof ItemStack was) ((ItemDisplayAccess) h).bm$set(was);
		}
		if (!up || f.isInSittingPose() || !(Life.STATES.get(f) instanceof Life.S st) || st.lying != 0 || !(Seat.part(f, "arml") instanceof Display.ItemDisplay l) || !(Seat.part(f, "armr") instanceof Display.ItemDisplay r)) return;
		var id = ((ItemDisplayAccess) l).bm$item().get(DataComponents.ITEM_MODEL); if (id != null && id.getPath().contains("arml_rest")) ((ItemDisplayAccess) l).bm$set(Seat.as(l, id.getPath().replace("arml_rest", "arml")));
		var a = DisplayAccess.bm$transformation(l.getEntityData()); if (EASED.get(l) instanceof com.mojang.math.Transformation t && net.blackmarket.companion.body.Rig.same(t, a)) return;
		var o = DisplayAccess.bm$transformation(r.getEntityData()).leftRotation(); var n = new com.mojang.math.Transformation(new Vector3f(a.translation()), new Quaternionf(-o.x(), -o.y(), -o.z(), o.w()), new Vector3f(a.scale()), new Quaternionf(a.rightRotation()));
		((DisplayAccess) l).bm$setTransformation(n); EASED.put(l, n);
	}
	/** (/bmcompanion town arms) */
	static boolean now(Rooms.Live l) { if (!has(l.r.key)) return false; At a = ALL.computeIfAbsent(l, x -> new At()); a.day = Ties.today(); a.want = !a.up; a.next = 0; l.nextAct = 0; if (!l.task.isEmpty() && !l.task.equals("hw:arms")) Rooms.stop(l); return true; }
}
