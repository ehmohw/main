package net.blackmarket.venues;

import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Renamed item-frame venue designation, prop scanning, nested sub-rooms,
 * pop-up stalls, and live bathroom multi-stall occupancy tracking.
 */
public final class Venues {
	private Venues() {}

	/** Live bathroom occupancy: venueId -> set of occupying follower/player UUIDs. */
	private static final Map<String, Set<UUID>> BATHROOM_OCCUPANTS = new HashMap<>();

	public static void init() {
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || !(level instanceof ServerLevel lv)) {
				return InteractionResult.PASS;
			}
			if (!(entity instanceof ItemFrame frame) || p.isShiftKeyDown()) return InteractionResult.PASS;
			String frameId = frame.getUUID().toString();
			VenueData.Venue existing = VenueData.get().venues.get(frameId);
			ItemStack framed = frame.getItem();
			VenueData.Type matched = matchName(framed);

			// Existing venue clicked -> refresh scan & open VenueMenu!
			if (existing != null) {
				if (matched == null && !framed.isEmpty()) {
					// Item renamed/replaced away from venue keyword -> unregister cleanly
					net.blackmarket.companion.life.Museum.gone(lv.getServer(), existing);
					VenueData.get().venues.remove(frameId);
					BATHROOM_OCCUPANTS.remove(frameId);
					VenueData.dirty = true;
					p.sendOverlayMessage(Component.literal("Removed venue designation (" + existing.name + ").").withColor(0xD8B090));
					return InteractionResult.SUCCESS;
				}
				scan(lv, existing);
				VenueMenu.openVenue(p, existing);
				return InteractionResult.SUCCESS;
			}

			// New designation from a renamed vanilla item inside the item frame!
			if (matched == null) return InteractionResult.PASS;
			VenueData.Venue v = register(lv, p, frame, matched, customNameOf(framed));
			scan(lv, v);
			String nestedNote = v.parentId != null ? " (linked as sub-room)" : "";
			String readyNote = v.functional ? " [Ready!]" : " [Missing: " + v.missingReason + "]";
			p.sendOverlayMessage(Component.literal("Designated " + v.kind().label + ": " + v.name + nestedNote + readyNote).withColor(v.functional ? v.kind().color : 0xF0B080));
			lv.playSound(null, frame.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.85f, 1.2f);
			VenueMenu.openVenue(p, v);
			return InteractionResult.SUCCESS;
		});
	}

	private static String customNameOf(ItemStack st) {
		if (st.isEmpty()) return "";
		Component cn = st.get(DataComponents.CUSTOM_NAME);
		return cn == null ? "" : cn.getString().trim();
	}

	/** as a word of its own, or words ("Barry's" isn't a bar, nor is "Miner" a mine), with an s or not */
	private static boolean is(String name, String word) { return java.util.regex.Pattern.compile("(?<![\\p{L}])" + java.util.regex.Pattern.quote(word) + "s?(?![\\p{L}])").matcher(name).find(); }
	public static VenueData.Type matchName(ItemStack st) {
		String raw = customNameOf(st);
		if (raw.isEmpty()) return null;
		String n = raw.toLowerCase(Locale.ROOT);
		if (is(n, "museum") || is(n, "cabinet of curiosities") || is(n, "gallery") || is(n, "exhibit")) return VenueData.Type.MUSEUM;
		if (is(n, "café") || is(n, "cafe") || is(n, "coffee") || is(n, "bakery")) return VenueData.Type.CAFE;
		if (is(n, "tavern") || is(n, "restaurant") || is(n, "inn") || is(n, "pub") || is(n, "bar")) return VenueData.Type.TAVERN;
		if (is(n, "stall") || is(n, "pop-up") || is(n, "popup") || is(n, "market stall")) return VenueData.Type.POPUP_STALL;
		if (is(n, "shop") || is(n, "store") || is(n, "market")) return VenueData.Type.SHOP;
		if (is(n, "mine") || is(n, "forge") || is(n, "smithy")) return VenueData.Type.MINE;
		if (is(n, "quarry")) return VenueData.Type.QUARRY;
		if (is(n, "lumber") || is(n, "sawmill") || is(n, "woodshop")) return VenueData.Type.LUMBER;
		if (is(n, "church") || is(n, "chapel") || is(n, "sanctuary") || is(n, "shrine")) return VenueData.Type.CHURCH;
		if (is(n, "centerpiece") || is(n, "plaza") || is(n, "town tree") || is(n, "statue") || is(n, "square")) return VenueData.Type.CENTERPIECE;
		if (is(n, "florist") || is(n, "greenhouse") || is(n, "flower shop")) return VenueData.Type.FLORIST;
		if (is(n, "library") || is(n, "study") || is(n, "school") || is(n, "learning center") || is(n, "archive")) return VenueData.Type.LIBRARY;
		if (is(n, "kitchen") || is(n, "pantry") || is(n, "cookhouse") || is(n, "mess hall")) return VenueData.Type.KITCHEN;
		if (is(n, "bathroom") || is(n, "restroom") || is(n, "washroom") || is(n, "outhouse") || n.equals("wc")) return VenueData.Type.BATHROOM;
		if (is(n, "apothecary") || is(n, "infirmary") || is(n, "herbalist") || is(n, "healer") || is(n, "sickbay") || is(n, "remedy") || is(n, "clinic")) return VenueData.Type.APOTHECARY;
		if (is(n, "spa") || is(n, "bathhouse") || is(n, "hot spring") || is(n, "onsen")) return VenueData.Type.SPA;
		if (is(n, "post office") || is(n, "mail") || is(n, "notice board")) return VenueData.Type.POST_OFFICE;
		if (is(n, "stage") || is(n, "amphitheater") || is(n, "theater")) return VenueData.Type.STAGE;
		return null;
	}

	private static VenueData.Venue register(ServerLevel lv, ServerPlayer p, ItemFrame frame, VenueData.Type type, String name) {
		VenueData.Venue v = new VenueData.Venue();
		v.id = frame.getUUID().toString();
		v.type = type.id;
		v.name = name.isEmpty() ? type.label : name;
		v.dim = lv.dimension().identifier().toString();
		v.owner = p.getUUID().toString();
		v.ownerName = p.getName().getString();
		BlockPos bp = frame.blockPosition();
		v.x = bp.getX(); v.y = bp.getY(); v.z = bp.getZ();
		v.open = true;

		// Auto-link nested sub-rooms (Bathroom, Kitchen, Library) inside an existing parent building
		if (type.canNest) {
			VenueData.Venue bestParent = null;
			double bestD2 = 16 * 16;
			for (VenueData.Venue other : VenueData.get().venues.values()) {
				if (other.id.equals(v.id) || other.kind().canNest || !other.dim.equals(v.dim)) continue;
				double d2 = bp.distToCenterSqr(other.x + 0.5, other.y + 0.5, other.z + 0.5);
				if (d2 < bestD2) { bestD2 = d2; bestParent = other; }
			}
			if (bestParent != null) v.parentId = bestParent.id;
		}
		VenueData.get().venues.put(v.id, v);
		VenueData.dirty = true;
		return v;
	}

	/** Scan nearby blocks for venue props, stalls (for bathrooms), and enclosure status. */
	public static void scan(ServerLevel lv, VenueData.Venue v) {
		BlockPos c = new BlockPos(v.x, v.y, v.z);
		if (!lv.isPositionEntityTicking(c)) return;
		int r = v.kind().canNest ? 5 : (v.kind() == VenueData.Type.CENTERPIECE ? 10 : 8);
		int glass = 0, containers = 0, cauldrons = 0, waterCauldrons = 0, brewingStands = 0, beds = 0, craftTables = 0, anvils = 0, smokers = 0, furnaces = 0, campfires = 0, bells = 0, lecterns = 0, candles = 0, jukeboxes = 0, shelves = 0, doors = 0, levers = 0, seats = 0;
		for (BlockPos bp : BlockPos.betweenClosed(c.offset(-r, -3, -r), c.offset(r, 4, r))) {
			BlockState st = lv.getBlockState(bp);
			if (net.blackmarket.companion.life.Museum.glass(st)) glass++;
			if (st.is(Blocks.CHEST) || st.is(Blocks.TRAPPED_CHEST) || st.is(Blocks.BARREL)) containers++;
			else if (st.is(Blocks.WATER_CAULDRON)) { waterCauldrons++; cauldrons++; }
			else if (st.is(Blocks.CAULDRON)) cauldrons++;
			else if (st.is(Blocks.BREWING_STAND)) brewingStands++;
			else if (st.getBlock() instanceof BedBlock) beds++;
			else if (st.is(Blocks.CRAFTING_TABLE)) craftTables++;
			else if (st.is(Blocks.ANVIL) || st.is(Blocks.CHIPPED_ANVIL) || st.is(Blocks.DAMAGED_ANVIL)) anvils++;
			else if (st.is(Blocks.SMOKER)) smokers++;
			else if (st.is(Blocks.FURNACE) || st.is(Blocks.BLAST_FURNACE)) furnaces++;
			else if (st.is(Blocks.CAMPFIRE) || st.is(Blocks.SOUL_CAMPFIRE)) campfires++;
			else if (st.is(Blocks.BELL)) bells++;
			else if (st.is(Blocks.LECTERN)) lecterns++;
			else if (st.is(Blocks.JUKEBOX)) jukeboxes++;
			else if (st.is(Blocks.BOOKSHELF) || st.is(Blocks.CHISELED_BOOKSHELF)) shelves++;
			else if (st.is(Blocks.LEVER)) levers++;
			else if (st.getBlock() instanceof DoorBlock) doors++;
			else if (st.getBlock().getDescriptionId().contains("candle")) candles++;
			else if (st.getBlock().getDescriptionId().contains("stairs") || st.getBlock().getDescriptionId().contains("slab")) seats++;
		}
		List<String> feat = new ArrayList<>();
		if (containers > 0) feat.add("Storage/Counter (" + containers + ")");
		if (waterCauldrons > 0) feat.add("Water Cauldron (" + waterCauldrons + ")");
		else if (cauldrons > 0) feat.add("Empty Cauldron (" + cauldrons + ")");
		if (brewingStands > 0) feat.add("Brewing Stand (" + brewingStands + ")");
		if (beds > 0) feat.add("Beds (" + Math.max(1, beds / 2) + ")");
		if (craftTables > 0) feat.add("Crafting Table (" + craftTables + ")");
		if (anvils > 0) feat.add("Anvil (" + anvils + ")");
		if (smokers > 0) feat.add("Smoker (" + smokers + ")");
		if (furnaces > 0) feat.add("Furnace (" + furnaces + ")");
		if (campfires > 0) feat.add("Campfire (" + campfires + ")");
		if (bells > 0) feat.add("Bell (" + bells + ")");
		if (lecterns > 0) feat.add("Lectern (" + lecterns + ")");
		if (shelves > 0) feat.add("Bookshelves (" + shelves + ")");
		if (candles > 0) feat.add("Candles (" + candles + ")");
		if (jukeboxes > 0) feat.add("Jukebox (" + jukeboxes + ")");
		if (seats > 0) feat.add("Seating/Tables");
		if (v.kind() == VenueData.Type.MUSEUM && glass > 0) feat.add("Display cases (" + glass + ")");
		v.features = feat;

		// Required key-block check per venue type (1-3 key blocks needed for followers to use it!)
		String missing = switch (v.kind()) {
			case BATHROOM -> waterCauldrons > 0 ? "" : "a water-filled cauldron";
			case LIBRARY -> (shelves > 0 || lecterns > 0) ? "" : "bookshelves or a lectern";
			case KITCHEN -> (smokers + furnaces + campfires > 0) ? "" : "a furnace, smoker, or campfire";
			case TAVERN -> beds > 0 ? "" : "at least one bed";
			case CAFE -> (brewingStands > 0 && (seats > 0 || containers > 0)) ? "" : "a brewing stand and table/seating";
			case APOTHECARY -> (brewingStands > 0 && (cauldrons + beds + lecterns > 0)) ? "" : "a brewing stand and a cauldron, bed, or lectern";
			case CHURCH -> (bells > 0 || lecterns > 0) ? "" : "a bell or lectern";
			case MUSEUM -> glass > 0 ? "" : "a block of glass, for a display case";
			case SHOP, POPUP_STALL -> containers > 0 ? "" : "a chest or barrel";
			case MINE, QUARRY, LUMBER -> (craftTables + anvils + furnaces + containers > 0) ? "" : "a crafting table, anvil, furnace, or chest";
			default -> "";
		};
		v.functional = missing.isEmpty();
		v.missingReason = missing;
		// Bathroom multi-stall count: estimate stalls from cauldrons/doors/levers (min 1)
		if (v.kind() == VenueData.Type.BATHROOM) {
			int byFixtures = Math.max(cauldrons, levers);
			int byDoors = Math.max(1, doors / 2); // each door is 2 block states (upper/lower)
			v.stalls = Math.max(1, Math.min(8, Math.max(byFixtures, byDoors)));
		} else {
			v.stalls = 1;
		}
		// Simple roof check above frame
		boolean roof = false;
		for (int dy = 1; dy <= 6; dy++) {
			if (!lv.getBlockState(c.above(dy)).getCollisionShape(lv, c.above(dy)).isEmpty()) { roof = true; break; }
		}
		v.enclosed = v.kind().openAir || roof;
		VenueData.dirty = true;
	}

	/** Clean up venues whose item frame has been broken in loaded chunks. */
	public static void sweepBroken(MinecraftServer server) {
		List<String> drop = new ArrayList<>();
		for (VenueData.Venue v : VenueData.get().venues.values()) {
			ServerLevel lv = levelOf(server, v.dim);
			if (lv == null) continue;
			BlockPos bp = new BlockPos(v.x, v.y, v.z);
			if (!lv.isPositionEntityTicking(bp)) continue;
			if (!(lv.getEntity(UUID.fromString(v.id)) instanceof ItemFrame f) || matchName(f.getItem()) == null) {
				drop.add(v.id);
			}
		}
		for (String id : drop) {
			net.blackmarket.companion.life.Museum.gone(server, VenueData.get().venues.get(id));
			VenueData.get().venues.remove(id);
			BATHROOM_OCCUPANTS.remove(id);
			VenueData.dirty = true;
		}
	}

	// ---- Bathroom occupancy & multi-stall API
	public static int occupiedCount(String venueId) {
		return BATHROOM_OCCUPANTS.getOrDefault(venueId, Collections.emptySet()).size();
	}

	public static boolean isBathroomFull(VenueData.Venue v) {
		if (v.kind() != VenueData.Type.BATHROOM) return false;
		return occupiedCount(v.id) >= Math.max(1, v.stalls);
	}

	public static boolean tryEnterBathroom(VenueData.Venue v, UUID occupant) {
		if (v.kind() != VenueData.Type.BATHROOM) return true;
		Set<UUID> occ = BATHROOM_OCCUPANTS.computeIfAbsent(v.id, k -> new HashSet<>());
		if (occ.contains(occupant)) return true;
		if (occ.size() >= Math.max(1, v.stalls)) return false;
		occ.add(occupant);
		return true;
	}

	public static void leaveBathroom(String venueId, UUID occupant) {
		Set<UUID> occ = BATHROOM_OCCUPANTS.get(venueId);
		if (occ != null) {
			occ.remove(occupant);
			if (occ.isEmpty()) BATHROOM_OCCUPANTS.remove(venueId);
		}
	}

	public static List<VenueData.Venue> subRoomsOf(String parentId) {
		List<VenueData.Venue> out = new ArrayList<>();
		for (VenueData.Venue v : VenueData.get().venues.values()) {
			if (parentId.equals(v.parentId)) out.add(v);
		}
		return out;
	}

	public static List<VenueData.Venue> venuesFor(ServerPlayer p) {
		List<VenueData.Venue> out = new ArrayList<>();
		for (VenueData.Venue v : VenueData.get().venues.values()) out.add(v);
		return out;
	}

	public static ServerLevel levelOf(MinecraftServer server, String dimStr) {
		Identifier id = Identifier.tryParse(dimStr);
		if (id == null) return server.overworld();
		for (ServerLevel lv : server.getAllLevels()) {
			if (lv.dimension().identifier().equals(id)) return lv;
		}
		return null;
	}
}
