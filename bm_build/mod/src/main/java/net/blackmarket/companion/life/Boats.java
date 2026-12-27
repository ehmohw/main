package net.blackmarket.companion.life;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Follower Boats: after the player has been riding a boat for ~3 seconds (60 ticks),
 * 1 fitting active follower boards the player's boat (Pet & Gem followers prioritized first),
 * and up to 2 other fitting followers spawn & steer their own matching-type boats in formation.
 * Companion boats are removed ~3 seconds after exit with zero item drops/duping.
 */
final class Boats {
	private Boats() {}

	static final String TAG = "bm.lifeboat";
	private static final int BOARD_DELAY = 60, DESPAWN_DELAY = 60;
	private static final Set<String> BIG = Set.of("kw", "bloo", "sovereign", "lightbringer");

	private static final class PState {
		int inBoatTicks;
		UUID lastBoat;
		final List<BoatEntry> owned = new ArrayList<>();
	}
	private static final class BoatEntry {
		final AbstractBoat boat;
		final TamableAnimal rider;
		final int slot; // 0 = right rear, 1 = left rear
		int emptyAt = -1;
		BoatEntry(AbstractBoat boat, TamableAnimal rider, int slot) { this.boat = boat; this.rider = rider; this.slot = slot; }
	}
	private static final Map<UUID, PState> STATES = new HashMap<>();

	static void stopping() {
		for (PState ps : STATES.values()) {
			for (BoatEntry be : ps.owned) {
				if (be.rider.isPassenger() && be.rider.getVehicle() == be.boat) be.rider.stopRiding();
				if (be.boat.isAlive()) be.boat.discard();
			}
			ps.owned.clear();
		}
		STATES.clear();
	}

	private static boolean fitsInBoat(Life.S st) {
		if (st == null || !st.f.isAlive() || st.f.isRemoved()) return false;
		if (st.lying != 0 || st.f.isOrderedToSit() || st.f.getTarget() != null || Trance.active(st.f) || Footwear.swapping(st.f) || Barefoot.posed(st.f)) return false;
		String k = st.r.kind;
		if (k.equals("float") || k.equals("fish") || k.equals("serpent") || Life.hovering(st.f)) return false;
		if (BIG.contains(st.r.key)) return false;
		return st.f.getBbWidth() <= 1.15f && st.f.getBbHeight() <= 2.25f;
	}

	private static int seatPriority(Life.S st) {
		if (st.r.animal() || RoomLife.petLike(st.r.key)) return 0;
		if ("gem".equals(st.r.key) || st.f.entityTags().contains(ChaosGem.HOST_TAG)) return 1;
		return 2;
	}

	static void tick(ServerPlayer p, List<Life.S> crew, boolean fight) {
		if (!(p.level() instanceof ServerLevel lv)) return;
		PState ps = STATES.computeIfAbsent(p.getUUID(), u -> new PState());
		AbstractBoat pb = !fight && p.getVehicle() instanceof AbstractBoat b ? b : null;

		if (pb == null) {
			ps.inBoatTicks = 0;
			ps.lastBoat = null;
			// Dismount any follower still riding the player's previous boat and schedule companion boat cleanup
			for (Life.S st : crew) {
				if (st.f.getVehicle() instanceof AbstractBoat eb && eb.entityTags().contains(TAG)) {
					st.f.stopRiding();
				}
			}
			for (var it = ps.owned.iterator(); it.hasNext(); ) {
				BoatEntry be = it.next();
				if (!be.boat.isAlive()) { it.remove(); continue; }
				if (be.emptyAt < 0) {
					be.emptyAt = Life.now + DESPAWN_DELAY;
					if (be.rider.getVehicle() == be.boat) be.rider.stopRiding();
				}
				if (Life.now >= be.emptyAt) {
					Life.at(be.boat, "particle minecraft:poof ~ ~0.3 ~ 0.35 0.15 0.35 0.02 6");
					Life.at(be.boat, "playsound minecraft:block.wood.break neutral @a[distance=..14] ~ ~ ~ 0.35 1.2");
					be.boat.discard();
					it.remove();
				}
			}
			return;
		}

		if (ps.lastBoat == null || !ps.lastBoat.equals(pb.getUUID())) {
			ps.lastBoat = pb.getUUID();
			ps.inBoatTicks = 0;
		}
		ps.inBoatTicks++;

		// Maintain formation steering for active companion boats
		float yaw = pb.getYRot();
		double rad = Math.toRadians(yaw);
		double backX = Math.sin(rad), backZ = -Math.cos(rad);
		double sideX = Math.cos(rad), sideZ = Math.sin(rad);
		for (var it = ps.owned.iterator(); it.hasNext(); ) {
			BoatEntry be = it.next();
			if (!be.boat.isAlive() || !be.rider.isAlive() || be.rider.isRemoved()) {
				if (be.boat.isAlive()) be.boat.discard();
				it.remove();
				continue;
			}
			if (be.rider.getVehicle() != be.boat) {
				if (be.emptyAt < 0) be.emptyAt = Life.now + DESPAWN_DELAY;
				if (Life.now >= be.emptyAt) {
					Life.at(be.boat, "particle minecraft:poof ~ ~0.3 ~ 0.35 0.15 0.35 0.02 6");
					be.boat.discard();
					it.remove();
				}
				continue;
			}
			be.emptyAt = -1;
			double lat = be.slot == 0 ? 2.3 : -2.3;
			double tx = pb.getX() + backX * 2.7 + sideX * lat;
			double tz = pb.getZ() + backZ * 2.7 + sideZ * lat;
			double dx = tx - be.boat.getX(), dz = tz - be.boat.getZ();
			double dist = Math.hypot(dx, dz);
			if (dist > 18) {
				be.boat.teleportTo(tx, pb.getY(), tz);
				be.boat.setDeltaMovement(Vec3.ZERO);
			} else if (dist > 0.35) {
				double spd = Math.min(0.42, 0.06 + dist * 0.085);
				Vec3 cur = be.boat.getDeltaMovement();
				double vx = cur.x * 0.55 + (dx / dist) * spd * 0.45;
				double vz = cur.z * 0.55 + (dz / dist) * spd * 0.45;
				be.boat.setDeltaMovement(vx, cur.y, vz);
				float wantYaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
				be.boat.setYRot(wantYaw);
				be.rider.setYRot(wantYaw);
				be.rider.setYBodyRot(wantYaw);
			} else {
				Vec3 cur = be.boat.getDeltaMovement();
				be.boat.setDeltaMovement(cur.x * 0.7, cur.y, cur.z * 0.7);
				be.boat.setYRot(yaw);
			}
		}

		if (ps.inBoatTicks < BOARD_DELAY || crew.isEmpty()) return;

		// Only run boarding allocation every second once past the 3s threshold
		if ((ps.inBoatTicks - BOARD_DELAY) % 20 != 0) return;

		Set<TamableAnimal> already = new HashSet<>();
		for (var pass : pb.getPassengers()) if (pass instanceof TamableAnimal t) already.add(t);
		for (BoatEntry be : ps.owned) already.add(be.rider);

		List<Life.S> cands = new ArrayList<>();
		for (Life.S st : crew) {
			if (!already.contains(st.f) && !st.f.isPassenger() && fitsInBoat(st) && st.f.distanceTo(pb) <= 24) {
				cands.add(st);
			}
		}
		if (cands.isEmpty()) return;
		cands.sort(Comparator.comparingInt(Boats::seatPriority));

		// 1) Board 1 priority follower into the player's boat back seat if a seat is open
		if (pb.getPassengers().size() < 2) {
			Life.S pick = cands.remove(0);
			if (pick.f.startRiding(pb)) {
				already.add(pick.f);
				Life.at(pick.f, "playsound minecraft:entity.boat.paddle_water neutral @a[distance=..12] ~ ~ ~ 0.4 1.3");
			}
		}

		// 2) Spawn matching wood-type companion boats for up to 2 remaining fitting followers
		for (int slot = 0; slot < 2 && !cands.isEmpty(); slot++) {
			final int sIdx = slot;
			if (ps.owned.stream().anyMatch(be -> be.slot == sIdx)) continue;
			Life.S pick = cands.remove(0);
			AbstractBoat nb = (AbstractBoat) pb.getType().create(lv, EntitySpawnReason.TRIGGERED);
			if (nb == null) continue;
			double lat = slot == 0 ? 2.3 : -2.3;
			double bx = pb.getX() + backX * 2.7 + sideX * lat;
			double bz = pb.getZ() + backZ * 2.7 + sideZ * lat;
			nb.setPos(bx, pb.getY(), bz);
			nb.setYRot(yaw);
			nb.addTag(TAG);
			lv.addFreshEntity(nb);
			if (pick.f.startRiding(nb)) {
				ps.owned.add(new BoatEntry(nb, pick.f, slot));
				Life.at(nb, "particle minecraft:splash ~ ~0.2 ~ 0.35 0.1 0.35 0.05 8");
			} else {
				nb.discard();
			}
		}
	}
}
