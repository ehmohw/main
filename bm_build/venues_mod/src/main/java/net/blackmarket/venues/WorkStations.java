package net.blackmarket.venues;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

/**
 * Work Station scheduling & vanilla-only resource shifts.
 * - Hard limit: max 3 work days per week per follower (across ALL stations for that owner).
 * - Unloaded chunks: queues up to 2 shift deposits safely and flushes them into a venue chest/barrel when loaded.
 */
public final class WorkStations {
	private WorkStations() {}

	public static final int MAX_WORK_DAYS_PER_WEEK = 3;
	public static final int MAX_QUEUED_SHIFTS = 2;
	public static final String[] DAYS = { "Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat" };

	/** Count total unique weekdays assigned to a follower across ALL venues owned by ownerUuid. */
	public static int assignedDaysCount(String ownerUuid, String followerKey) {
		Set<Integer> used = new HashSet<>();
		String fk = followerKey.toLowerCase(Locale.ROOT);
		for (VenueData.Venue v : VenueData.get().venues.values()) {
			if (!ownerUuid.equals(v.owner) || !v.kind().isWorkStation()) continue;
			Set<Integer> ds = v.workDays.get(fk);
			if (ds != null) used.addAll(ds);
		}
		return used.size();
	}

	/** Assign or unassign a follower's work shift for day (0..6). Enforces hard 3-day weekly limit. */
	public static String toggleWorkDay(ServerPlayer p, VenueData.Venue v, String followerKey, int day) {
		if (!v.kind().isWorkStation()) return "This venue is not a work station.";
		if (day < 0 || day > 6) return "Invalid day (0–6).";
		String fk = followerKey.toLowerCase(Locale.ROOT);
		Set<Integer> mine = v.workDays.computeIfAbsent(fk, k -> new HashSet<>());
		if (mine.contains(day)) {
			mine.remove(day);
			if (mine.isEmpty()) v.workDays.remove(fk);
			VenueData.dirty = true;
			return "Removed " + Economy.capitalize(fk) + "'s " + DAYS[day] + " shift (" + assignedDaysCount(v.owner, fk) + "/" + MAX_WORK_DAYS_PER_WEEK + " days).";
		}
		int total = assignedDaysCount(v.owner, fk);
		if (total >= MAX_WORK_DAYS_PER_WEEK) {
			return Economy.capitalize(fk) + " already has " + MAX_WORK_DAYS_PER_WEEK + " shifts this week — give them some rest!";
		}
		mine.add(day);
		if (!v.staff.contains(fk)) v.staff.add(fk);
		VenueData.dirty = true;
		return "Scheduled " + Economy.capitalize(fk) + " on " + DAYS[day] + " (" + (total + 1) + "/" + MAX_WORK_DAYS_PER_WEEK + " days).";
	}

	public static void tick(MinecraftServer server) {
		ServerLevel ow = server.overworld();
		if (ow == null) return;
		long worldDay = ow.getDefaultClockTime() / 24000L;
		int weekday = (int) Math.floorMod(worldDay, 7L);
		long tod = Math.floorMod(ow.getDefaultClockTime(), 24000L);

		for (VenueData.Venue v : VenueData.get().venues.values()) {
			if (!v.open || !v.kind().isWorkStation()) continue;
			ServerLevel lv = Venues.levelOf(server, v.dim);

			// 1. Flush queued deposits once chunk is loaded
			if (lv != null && !v.pendingDeposits.isEmpty()) {
				BlockPos center = new BlockPos(v.x, v.y, v.z);
				if (lv.isPositionEntityTicking(center)) {
					flushPending(lv, v);
				}
			}

			// 2. Run daily shift around mid-morning (tod >= 2500) once per day
			if (tod < 2500 || v.lastShiftDay == worldDay) continue;
			List<String> workers = new ArrayList<>();
			for (var e : v.workDays.entrySet()) {
				if (e.getValue() != null && e.getValue().contains(weekday)) workers.add(e.getKey());
			}
			if (workers.isEmpty()) {
				v.lastShiftDay = worldDay;
				VenueData.dirty = true;
				continue;
			}
			v.lastShiftDay = worldDay;
			Random rng = new Random(worldDay * 97L + v.id.hashCode());
			for (String w : workers) {
				int coins = 12 + rng.nextInt(13); // 12–24 Town Coins per shift
				VenueData.addCoins(v.owner, w, coins, worldDay, v.kind().label + " shift (" + DAYS[weekday] + ")");
				List<VenueData.PendingItem> haul = generateVanillaHaul(v.kind(), rng);
				if (lv != null && lv.isPositionEntityTicking(new BlockPos(v.x, v.y, v.z))) {
					List<VenueData.PendingItem> overflow = depositIntoVenue(lv, v, haul);
					if (!overflow.isEmpty() && v.queuedShifts < MAX_QUEUED_SHIFTS) {
						v.pendingDeposits.addAll(overflow);
						v.queuedShifts++;
					}
					ServerPlayer owner = server.getPlayerList().getPlayer(java.util.UUID.fromString(v.owner));
					if (owner != null) {
						owner.sendSystemMessage(Component.literal("[Venues] ").withColor(0xFFE08A)
							.append(Component.literal(Economy.capitalize(w) + " finished their " + v.kind().label + " shift (+ " + coins + " Town Coins).").withColor(v.kind().color)));
					}
				} else if (v.queuedShifts < MAX_QUEUED_SHIFTS) {
					v.pendingDeposits.addAll(haul);
					v.queuedShifts++;
				}
			}
			VenueData.dirty = true;
		}
	}

	private static List<VenueData.PendingItem> generateVanillaHaul(VenueData.Type kind, Random rng) {
		List<VenueData.PendingItem> out = new ArrayList<>();
		switch (kind) {
			case MINE -> {
				add(out, Items.COBBLESTONE, 12 + rng.nextInt(13));
				add(out, Items.COAL, 4 + rng.nextInt(7));
				add(out, Items.RAW_IRON, 2 + rng.nextInt(5));
				add(out, Items.RAW_COPPER, 4 + rng.nextInt(7));
				if (rng.nextDouble() < 0.35) add(out, Items.RAW_GOLD, 1 + rng.nextInt(3));
				if (rng.nextDouble() < 0.30) add(out, Items.REDSTONE, 3 + rng.nextInt(6));
				if (rng.nextDouble() < 0.25) add(out, Items.LAPIS_LAZULI, 2 + rng.nextInt(5));
			}
			case LUMBER -> {
				Item[] logs = { Items.OAK_LOG, Items.SPRUCE_LOG, Items.BIRCH_LOG, Items.DARK_OAK_LOG };
				Item log = logs[rng.nextInt(logs.length)];
				add(out, log, 10 + rng.nextInt(11));
				add(out, Items.STICK, 4 + rng.nextInt(9));
				if (rng.nextDouble() < 0.50) add(out, Items.OAK_SAPLING, 1 + rng.nextInt(3));
			}
			case QUARRY -> {
				add(out, Items.COBBLESTONE, 16 + rng.nextInt(17));
				add(out, Items.STONE, 6 + rng.nextInt(11));
				add(out, Items.DEEPSLATE, 4 + rng.nextInt(9));
				Item[] stones = { Items.ANDESITE, Items.DIORITE, Items.GRANITE, Items.GRAVEL };
				add(out, stones[rng.nextInt(stones.length)], 4 + rng.nextInt(7));
				if (rng.nextDouble() < 0.35) add(out, Items.FLINT, 1 + rng.nextInt(4));
			}
			default -> {}
		}
		return out;
	}

	private static void add(List<VenueData.PendingItem> out, Item item, int count) {
		out.add(new VenueData.PendingItem(BuiltInRegistries.ITEM.getKey(item).toString(), count));
	}

	private static List<VenueData.PendingItem> depositIntoVenue(ServerLevel lv, VenueData.Venue v, List<VenueData.PendingItem> items) {
		List<Container> boxes = findContainers(lv, new BlockPos(v.x, v.y, v.z), 8);
		List<VenueData.PendingItem> leftover = new ArrayList<>();
		for (VenueData.PendingItem pi : items) {
			Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(pi.itemId));
			if (item == Items.AIR) continue;
			int rem = pi.count;
			for (Container c : boxes) {
				if (rem <= 0) break;
				rem = insert(c, item, rem);
			}
			if (rem > 0) leftover.add(new VenueData.PendingItem(pi.itemId, rem));
		}
		return leftover;
	}

	private static void flushPending(ServerLevel lv, VenueData.Venue v) {
		List<VenueData.PendingItem> rem = depositIntoVenue(lv, v, v.pendingDeposits);
		if (rem.size() != v.pendingDeposits.size() || !rem.isEmpty()) {
			v.pendingDeposits = rem;
			if (rem.isEmpty()) v.queuedShifts = 0;
			VenueData.dirty = true;
		}
	}

	public static List<Container> findContainers(ServerLevel lv, BlockPos center, int r) {
		List<Container> out = new ArrayList<>();
		for (BlockPos bp : BlockPos.betweenClosed(center.offset(-r, -3, -r), center.offset(r, 3, r))) {
			BlockEntity be = lv.getBlockEntity(bp);
			if (be instanceof Container c) out.add(c);
		}
		return out;
	}

	private static int insert(Container c, Item item, int count) {
		int rem = count;
		for (int i = 0; i < c.getContainerSize() && rem > 0; i++) {
			ItemStack cur = c.getItem(i);
			if (cur.is(item) && cur.getCount() < cur.getMaxStackSize()) {
				int move = Math.min(rem, cur.getMaxStackSize() - cur.getCount());
				cur.grow(move);
				rem -= move;
			}
		}
		for (int i = 0; i < c.getContainerSize() && rem > 0; i++) {
			ItemStack cur = c.getItem(i);
			if (cur.isEmpty()) {
				int move = Math.min(rem, new ItemStack(item).getMaxStackSize());
				c.setItem(i, new ItemStack(item, move));
				rem -= move;
			}
		}
		c.setChanged();
		return rem;
	}
}
