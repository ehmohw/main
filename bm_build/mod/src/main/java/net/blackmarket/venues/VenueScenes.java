package net.blackmarket.venues;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * 0.2.0: Live venue visit functionality, required key-block verification,
 * and unique multi-line follower chatter per structure (including nested
 * Bathrooms, Libraries, Kitchens, medieval Apothecary/Infirmary, Cafés, & Taverns).
 */
public final class VenueScenes {
	private VenueScenes() {}

	private static final Map<String, Long> LAST_VISIT_TICK = new HashMap<>();
	private static long tickCount = 0;


	private static final Map<VenueData.Type, Map<String, List<String>>> LINES = Map.ofEntries(
		Map.entry(VenueData.Type.BATHROOM, Map.ofEntries(
			Map.entry("Emma", List.of("Okay, who used all the lavender soap in %s?!", "Fresh towel, warm water at %s. Heaven!")),
			Map.entry("Celi", List.of("Water's actually warm at %s. Respect.", "Quick wash-up at %s. Don't wait up.")),
			Map.entry("Leo", List.of("Clean basin. Good.", "Washed up at %s.")),
			Map.entry("Ava", List.of("How spotless %s is today! Truly civilized.", "A brisk splash at %s never hurts.")),
			Map.entry("Cecil", List.of("Yo, %s got that nice mirror lighting!", "Freshening up real quick at %s!")),
			Map.entry("Democratus", List.of("Clean water and dry stone. Good build at %s.", "Tidy washroom at %s.")),
			Map.entry("Neighbor", List.of("Just checking the plumbing at %s!", "Splendid acoustic echo in %s.")),
			Map.entry("Dennis", List.of("Solid water cauldron setup at %s.", "No leaks in %s. Nice work.")),
			Map.entry("Gem", List.of("(watches rainbow bubbles pop over the cauldron at %s)", "(draws a tiny rubber duck in the steam at %s)")),
			Map.entry("Chaos", List.of("(splashes one tiny ripple in the cauldron at %s, then vanishes)", "(taps the faucet rhythmically at %s)"))
		)),
		Map.entry(VenueData.Type.LIBRARY, Map.ofEntries(
			Map.entry("Emma", List.of("Ooh, %s has the cozy reading corner I love!", "Found a dusty fairy-tale tome at %s!")),
			Map.entry("Celi", List.of("Browsing combat manuals at %s. Don't stare.", "Pretty quiet in %s. I can dig it.")),
			Map.entry("Leo", List.of("Quiet shelves. Good.", "Reading history at %s.")),
			Map.entry("Ava", List.of("Oh! What a splendid archive at %s!", "Every kingdom deserves a sanctuary like %s.")),
			Map.entry("Cecil", List.of("Whoa, someone actually alphabetized %s!", "Gonna borrow one scroll from %s!")),
			Map.entry("Democratus", List.of("Old ink and cedar shelves at %s. Reminds me of home.", "Fine ledgers stocked in %s.")),
			Map.entry("Neighbor", List.of("Checking if the folios at %s are on the beat!", "Ah, the smell of parchment in %s.")),
			Map.entry("Dennis", List.of("Checking blueprint books over at %s.", "Good shelf carpentry in %s.")),
			Map.entry("Gem", List.of("(alphabetizes three colorful books by sparkle at %s)", "(peeks curiously at an illustrated atlas in %s)")),
			Map.entry("Chaos", List.of("(flips a single page backward in %s, then leaves it open)", "(perches silently on the top shelf of %s)"))
		)),
		Map.entry(VenueData.Type.KITCHEN, Map.ofEntries(
			Map.entry("Emma", List.of("Something smells AMAZING in %s!", "Who burned the cookies in %s?! Oh—nobody! Yum!")),
			Map.entry("Celi", List.of("Snacking by the hearth at %s. Tell no one.", "If the stew at %s is spicy, save me a bowl.")),
			Map.entry("Leo", List.of("Warm hearth. Good food.", "Checking supplies at %s.")),
			Map.entry("Ava", List.of("A bustling hearth makes a warm town—%s smells divine!", "Fresh herbs simmering at %s? Delightful!")),
			Map.entry("Cecil", List.of("Yo, who's baking bread at %s?! Hook me up!", "Smells like victory stew in %s!")),
			Map.entry("Democratus", List.of("Good flame under the pot at %s.", "Honest cooking in %s.")),
			Map.entry("Neighbor", List.of("Simmering right on tempo at %s!", "Ah, a pinch of nutmeg never hurt %s.")),
			Map.entry("Dennis", List.of("Hearth draft pulls cleanly at %s.", "Strong stove stone at %s.")),
			Map.entry("Gem", List.of("(floats excitedly above a warm loaf of bread at %s)", "(tastes the air over the simmering stew in %s)")),
			Map.entry("Chaos", List.of("(nudges the salt shaker two inches to the left at %s)", "(warms itself quietly by the embers of %s)"))
		)),
		Map.entry(VenueData.Type.APOTHECARY, Map.ofEntries(
			Map.entry("Emma", List.of("The dried herbs hanging in %s smell like mint and sage!", "Getting a honey-ginger tonic at %s just in case.")),
			Map.entry("Celi", List.of("Alright, the poultice from %s actually works. Don't gloat.", "Stocking up on salves at %s before the next hunt.")),
			Map.entry("Leo", List.of("Strong salve. Fair price.", "Restocked bandages at %s.")),
			Map.entry("Ava", List.of("A fine medieval infirmary—%s keeps our whole town hale!", "Brewing willow-bark tea at %s for chilly evenings.")),
			Map.entry("Cecil", List.of("Whoa, bubbling green flasks at %s! Hope it tastes like lime.", "Getting patched up at %s—ready for round two!")),
			Map.entry("Democratus", List.of("Mortar, pestle, and bitter roots. Proper medicine at %s.", "Good healer's craft in %s.")),
			Map.entry("Neighbor", List.of("A spoonful of elderberry syrup at %s cures any flat note!", "Checking the tincture shelves in %s.")),
			Map.entry("Dennis", List.of("Glasswork and herb racks look sturdy at %s.", "Picking up some liniment at %s for sore knees.")),
			Map.entry("Gem", List.of("(watches glowing potion bubbles drift upward at %s)", "(lines up the glass phials by color at %s)")),
			Map.entry("Chaos", List.of("(eyes the darkest crimson tincture at %s with fascination)", "(stirs the cooling herbal cauldron once, then backs away at %s)"))
		)),
		Map.entry(VenueData.Type.CAFE, Map.ofEntries(
			Map.entry("Emma", List.of("One extra-sweet honey latte from %s, please!", "Best cozy corner in town is right here at %s.")),
			Map.entry("Celi", List.of("Don't talk to me until I finish this cup from %s.", "Okay, %s makes a solid dark roast.")),
			Map.entry("Leo", List.of("Short coffee break at %s.", "Black coffee. Strong.")),
			Map.entry("Ava", List.of("Afternoon tea at %s is simply mandatory.", "Such refined pastries at %s today!")),
			Map.entry("Cecil", List.of("Double espresso from %s? Let's GO!", "Grabbing a warm muffin at %s!")),
			Map.entry("Democratus", List.of("Quiet cup at %s. Good start to the day.", "Not too sweet. Fine brew at %s.")),
			Map.entry("Neighbor", List.of("Coffee brewing in crisp 4/4 time at %s!", "Splendid foam on the lattes at %s.")),
			Map.entry("Dennis", List.of("Good strong mug of coffee at %s.", "Nice seating at %s.")),
			Map.entry("Gem", List.of("(spins happily beside the steaming brew stand at %s)", "(counts the sugar cubes neatly at %s)")),
			Map.entry("Chaos", List.of("(stares into a pitch-black espresso at %s)", "(taps the saucer twice and drifts out of %s)"))
		)),
		Map.entry(VenueData.Type.MUSEUM, Map.ofEntries(
			Map.entry("Emma", List.of("Fishy! FISHY! Is that one REAL?! It's a replica? It's a REALLY good replica!", "I'm looking with my EYES. Not my hands. My hands are very jealous.")),
			Map.entry("Celi", List.of("Bet I could've gotten that one faster.", "%s, huh. It's quieter than I thought. I don't hate it.")),
			Map.entry("Leo", List.of("Good plaques. Clear.", "I remember that one.")),
			Map.entry("Ava", List.of("Every one of these has a story behind it. I could stay all afternoon.", "What a credit to %s. And to you, for finding them.")),
			Map.entry("Cecil", List.of("Ha! I used to OWN one of those!", "I'd label that one differently. But I'd be wrong, so.")),
			Map.entry("Democratus", List.of("Some of these were better left unfound.", "He dusts them. Every one. I respect that.")),
			Map.entry("Neighbor", List.of("A museum should have a hush to it. %s has a very good hush.", "I should like to conduct this room.")),
			Map.entry("Dennis", List.of("Good joints on these cases.", "Level floor. Good light. Somebody took their time on %s.")),
			Map.entry("Gem", List.of("(presses up to the glass and turns the color of whatever's in it)", "(draws a tiny gold frame round the best one in %s)")),
			Map.entry("Chaos", List.of("(the case is still shut; the thing inside now faces the other way)", "(counts the exhibits in %s, and looks at the empty case)"))
		)),
		Map.entry(VenueData.Type.TAVERN, Map.ofEntries(
			Map.entry("Emma", List.of("Evening crowd at %s feels just like a festival!", "Someone play a lively song at %s!")),
			Map.entry("Celi", List.of("Warm bed upstairs, hearty roast downstairs. %s has it figured out.", "Passing through %s for the night.")),
			Map.entry("Leo", List.of("Good beds. Quiet loft.", "Resting at %s tonight.")),
			Map.entry("Ava", List.of("A lively inn like %s brings the whole realm together!", "Hospitality at %s is unmatched.")),
			Map.entry("Cecil", List.of("Yo, %s got the best evening hangout vibe!", "Calling dibs on the window bunk at %s!")),
			Map.entry("Democratus", List.of("Sturdy timber and warm beds at %s.", "Good place to dry your boots—%s.")),
			Map.entry("Neighbor", List.of("Now this is a tavern with rhythm—%s!", "Checking the bunks at %s.")),
			Map.entry("Dennis", List.of("Fine rafters overhead at %s.", "Solid inn beds at %s.")),
			Map.entry("Gem", List.of("(bobs along to the tavern hum at %s)", "(floats softly past the lanterns of %s)")),
			Map.entry("Chaos", List.of("(hums a low chord in the rafters of %s)", "(settles quietly on a corner beam at %s)"))
		))
	);

	public static void tick(MinecraftServer server) {
		tickCount++;
		ServerLevel ow = server.overworld();
		if (ow == null) return;
		long day = ow.getDefaultClockTime() / 24000L;
		long tod = Math.floorMod(ow.getDefaultClockTime(), 24000L);
		Random rng = new Random(day * 131L + tickCount);

		for (VenueData.Venue v : VenueData.get().venues.values()) {
			if (!v.open) continue;
			ServerLevel lv = Venues.levelOf(server, v.dim);
			if (lv == null) continue;
			BlockPos bp = new BlockPos(v.x, v.y, v.z);
			if (!lv.isPositionEntityTicking(bp)) continue;

			// Church morning bell chime
			if (v.kind() == VenueData.Type.CHURCH && tod >= 500 && tod < 900 && v.lastBellDay != day && v.functional) {
				v.lastBellDay = day;
				VenueData.dirty = true;
				lv.playSound(null, bp, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1.0f, 1.0f);
			}

			// Pop-up stall rain heads-up (once per day)
			if (v.kind() == VenueData.Type.POPUP_STALL && lv.isRaining() && v.lastShiftDay != day) {
				v.lastShiftDay = day;
				VenueData.dirty = true;
				notifyNearby(lv, bp, v.kind().color, "Rain is rolling in over " + v.name + "!");
			}

			// Periodic follower visits when a player is nearby (~every 90 seconds per venue)
			if (!LINES.containsKey(v.kind())) continue;
			long last = LAST_VISIT_TICK.getOrDefault(v.id, -10000L);
			if (tickCount - last < 1800L) continue;
			ServerPlayer near = nearestPlayer(lv, bp, 42.0);
			if (near == null) continue;

			LAST_VISIT_TICK.put(v.id, tickCount);
			Venues.scan(lv, v);
			// (5.7: only somebody who's really there, and it's they who say it: a line in chat from whoever isn't about is nobody's)
			Map<String, List<String>> pool = LINES.get(v.kind());
			if (!v.functional || !net.blackmarket.companion.life.Townsfolk.visit(lv, bp, pool, v.name)) { LAST_VISIT_TICK.put(v.id, tickCount - 1650L); continue; }
			if (v.kind() == VenueData.Type.BATHROOM) {
				lv.playSound(null, bp, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.35f, 1.1f);
			} else if (v.kind() == VenueData.Type.APOTHECARY) {
				lv.playSound(null, bp, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.4f, 1.05f);
			} else if (v.kind() == VenueData.Type.LIBRARY) {
				lv.playSound(null, bp, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 0.5f, 1.0f);
			}
		}
	}

	private static ServerPlayer nearestPlayer(ServerLevel lv, BlockPos bp, double radius) {
		double best = radius * radius;
		ServerPlayer out = null;
		for (ServerPlayer p : lv.players()) {
			double d = p.distanceToSqr(bp.getX() + 0.5, bp.getY() + 0.5, bp.getZ() + 0.5);
			if (d <= best) { best = d; out = p; }
		}
		return out;
	}

	private static void notifyNearby(ServerLevel lv, BlockPos bp, int color, String text) {
		Component msg = Component.literal("[Town] " + text).withColor(color);
		for (ServerPlayer p : lv.players()) {
			if (p.distanceToSqr(bp.getX() + 0.5, bp.getY() + 0.5, bp.getZ() + 0.5) <= 48 * 48) {
				p.sendSystemMessage(msg);
			}
		}
	}
}
