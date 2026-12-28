package net.blackmarket.venues;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.List;
import java.util.Random;

/**
 * Lightweight ambient venue life:
 * - Church morning bell chime
 * - Pop-up stall rain heads-up
 * - Friendly café/tavern peak-hour town chatter & small coin circulation
 */
public final class VenueScenes {
	private VenueScenes() {}

	private static long lastAmbientDay = -1;
	private static final List<String> CAFE_LINES = List.of(
		"Emma picked up a warm pastry from %s!",
		"Celi grabbed the last honey latte at %s.",
		"Leo stopped by %s. Short coffee break.",
		"The Gem of Chaos: (drifts beside the window of %s, eyeing the sugar cubes)"
	);
	private static final List<String> TAVERN_LINES = List.of(
		"Evening crowd gathered at %s!",
		"Chef shared a roast recipe at %s.",
		"Everyone raised a mug at %s tonight.",
		"The Gem of Chaos: (hums a low chord in the rafters of %s)"
	);
	private static final List<String> LIBRARY_LINES = List.of(
		"Mr. Capshun shelved three notebooks at %s.",
		"The Gem of Chaos: (turns a page at %s without touching it, then puts it back)"
	);

	public static void tick(MinecraftServer server) {
		ServerLevel ow = server.overworld();
		if (ow == null) return;
		long day = ow.getDefaultClockTime() / 24000L;
		long tod = Math.floorMod(ow.getDefaultClockTime(), 24000L);
		Random rng = new Random(day * 131L);

		for (VenueData.Venue v : VenueData.get().venues.values()) {
			if (!v.open) continue;
			ServerLevel lv = Venues.levelOf(server, v.dim);
			if (lv == null) continue;
			BlockPos bp = new BlockPos(v.x, v.y, v.z);

			// Church morning bell chime
			if (v.kind() == VenueData.Type.CHURCH && tod >= 500 && tod < 900 && v.lastBellDay != day && lv.isPositionEntityTicking(bp)) {
				v.lastBellDay = day;
				VenueData.dirty = true;
				lv.playSound(null, bp, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1.0f, 1.0f);
			}

			// Ambient peak-hour community activity once per day
			if (v.kind() == VenueData.Type.CAFE && tod >= 1500 && tod < 1800 && lastAmbientDay != day) {
				lastAmbientDay = day;
				String line = String.format(CAFE_LINES.get(rng.nextInt(CAFE_LINES.size())), v.name);
				VenueData.log(day, v.name, line, 0);
				notifyNearby(lv, bp, v.kind().color, line);
			} else if (v.kind() == VenueData.Type.TAVERN && tod >= 13000 && tod < 13300 && lastAmbientDay != day + 100000L) {
				lastAmbientDay = day + 100000L;
				String line = String.format(TAVERN_LINES.get(rng.nextInt(TAVERN_LINES.size())), v.name);
				VenueData.log(day, v.name, line, 0);
				notifyNearby(lv, bp, v.kind().color, line);
			} else if (v.kind() == VenueData.Type.LIBRARY && tod >= 6000 && tod < 6300 && lastAmbientDay != day + 200000L) {
				lastAmbientDay = day + 200000L;
				String line = String.format(LIBRARY_LINES.get(rng.nextInt(LIBRARY_LINES.size())), v.name);
				VenueData.log(day, v.name, line, 0);
				notifyNearby(lv, bp, v.kind().color, line);
			}

			// Pop-up stall rain heads-up (once per day)
			if (v.kind() == VenueData.Type.POPUP_STALL && lv.isRaining() && lv.isPositionEntityTicking(bp) && v.lastShiftDay != day) {
				v.lastShiftDay = day;
				VenueData.dirty = true;
				notifyNearby(lv, bp, 0x9AD0FF, v.name + " is open in the rain — pop-up canopy might get soggy!");
			}
		}
	}

	private static void notifyNearby(ServerLevel lv, BlockPos bp, int color, String msg) {
		for (ServerPlayer p : lv.players()) {
			if (p.blockPosition().distSqr(bp) < 64 * 64) {
				p.sendSystemMessage(Component.literal("[Venues] ").withColor(0xFFE08A).append(Component.literal(msg).withColor(color)));
			}
		}
	}
}
