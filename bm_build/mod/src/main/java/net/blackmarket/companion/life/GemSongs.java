package net.blackmarket.companion.life;

import net.blackmarket.companion.body.Crew;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 4.2c: Server coordinator for Gem of Creativity & Gem of Chaos chiptune singing,
 * music-disc inspiration (right-click with any disc — never consumed!),
 * fair ambient cooldowns, and nearby follower tune recognition chatter.
 */
public final class GemSongs {
	private GemSongs() {}

	private static final String[] GEM_SONGS = {
		"mario", "pikmin", "pokemon", "zelda", "dk", "mii", "terraria", "dr_mario",
		"ac", "kirby", "sonic", "banjo", "yoshi", "splatoon", "godzilla", "spiderman"
	};
	private static final String[] CHAOS_SONGS = {
		"mario_boss", "pikmin_boss", "pokemon_boss", "zelda_boss", "dk_boss", "terraria_boss",
		"kirby_boss", "sonic_boss", "banjo_boss", "yoshi_boss", "splatoon_boss", "godzilla_boss", "spiderman_boss"
	};

	private static final Map<String, String> LABEL = Map.ofEntries(
		Map.entry("mario", "Super Mario"),
		Map.entry("pikmin", "Pikmin"),
		Map.entry("pokemon", "Pokémon"),
		Map.entry("zelda", "Zelda"),
		Map.entry("dk", "Donkey Kong"),
		Map.entry("mii", "the Mii Channel"),
		Map.entry("terraria", "Terraria"),
		Map.entry("dr_mario", "Dr. Mario"),
		Map.entry("ac", "Animal Crossing"),
		Map.entry("kirby", "Kirby"),
		Map.entry("sonic", "Sonic"),
		Map.entry("banjo", "Banjo-Kazooie"),
		Map.entry("yoshi", "Yoshi's Island"),
		Map.entry("splatoon", "Splatoon"),
		Map.entry("godzilla", "Godzilla"),
		Map.entry("spiderman", "Spider-Man"),
		Map.entry("mario_boss", "Bowser's theme"),
		Map.entry("pikmin_boss", "a boss theme"),
		Map.entry("pokemon_boss", "a battle theme"),
		Map.entry("zelda_boss", "Ganon's theme"),
		Map.entry("dk_boss", "King K. Rool's theme"),
		Map.entry("terraria_boss", "a Terraria boss theme"),
		Map.entry("kirby_boss", "King Dedede's theme"),
		Map.entry("sonic_boss", "Eggman's theme"),
		Map.entry("banjo_boss", "Gruntilda's theme"),
		Map.entry("yoshi_boss", "a final boss theme"),
		Map.entry("splatoon_boss", "DJ Octavio's theme"),
		Map.entry("godzilla_boss", "Godzilla's rampage"),
		Map.entry("spiderman_boss", "a sinister swing")
	);

	private static final Map<UUID, Integer> NEXT_SING = new HashMap<>();
	private static final Map<UUID, Integer> DISC_CD = new HashMap<>();
	private static final Map<UUID, String> LAST_SONG = new HashMap<>();

	public static void init() {
		UseEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p)) return InteractionResult.PASS;
			ItemStack held = p.getMainHandItem();
			if (held.isEmpty() || !held.has(DataComponents.JUKEBOX_PLAYABLE)) return InteractionResult.PASS;
			Entity e = target instanceof Interaction inter && inter.getVehicle() != null ? inter.getVehicle() : target;
			if (!(e instanceof TamableAnimal f) || !f.isAlive()) return InteractionResult.PASS;
			boolean isChaos = f instanceof Wolf w && w.entityTags().contains(ChaosGem.HOST_TAG);
			boolean isGem = !isChaos && Roster.of(f) instanceof Roster.F rf && rf.key.equals("gem");
			if (!isChaos && !isGem) return InteractionResult.PASS;
			int cd = DISC_CD.getOrDefault(f.getUUID(), 0);
			if (Life.now < cd) return InteractionResult.SUCCESS;
			DISC_CD.put(f.getUUID(), Life.now + 60);
			play(p, f, isChaos, null, true);
			return InteractionResult.SUCCESS;
		});
	}

	static void stopping() { NEXT_SING.clear(); DISC_CD.clear(); LAST_SONG.clear(); }

	static void tick() {
		if (Life.now % 20 != 13) return;
		for (Life.S st : Life.STATES.values()) {
			TamableAnimal f = st.f;
			if (f == null || f.isRemoved() || !f.isAlive() || st.lying != 0 || !st.r.key.equals("gem")) continue;
			tickOne(f, false);
		}
		if (Life.server != null) {
			for (TamableAnimal cw : ChaosGem.activeChaos(Life.server)) tickOne(cw, true);
		}
	}
	private static void tickOne(TamableAnimal f, boolean isChaos) {
		if (!(f.level() instanceof ServerLevel lv)) return;
		int next = NEXT_SING.getOrDefault(f.getUUID(), 0);
		if (next == 0) {
			// First sing arrives fairly soon (45–90s) so players notice it naturally without waiting forever
			NEXT_SING.put(f.getUUID(), Life.now + 900 + Rooms.rnd(900));
			return;
		}
		// Chaos loves singing boss themes when combat starts!
		boolean fighting = f.getTarget() != null;
		if (!isChaos && fighting) return;
		if (isChaos && fighting && Life.now < next - 1800) {
			NEXT_SING.put(f.getUUID(), Life.now + 100);
			return;
		}
		if (Life.now < next) return;
		ServerPlayer near = lv.getNearestPlayer(f, 16) instanceof ServerPlayer sp ? sp : null;
		if (near == null) { NEXT_SING.put(f.getUUID(), Life.now + 400); return; }
		play(near, f, isChaos, null, false);
		// Fair cooldown: ~2.5 to 4.5 minutes (3000–5400 ticks), faster for Chaos mid-fight
		NEXT_SING.put(f.getUUID(), Life.now + (isChaos && fighting ? 1600 + Rooms.rnd(1200) : 3000 + Rooms.rnd(2400)));
	}

	public static void play(ServerPlayer p, TamableAnimal f, boolean chaos, String forcedId, boolean fromDisc) {
		if (f == null || f.isRemoved() || !(f.level() instanceof ServerLevel lv)) return;
		String[] pool = chaos ? CHAOS_SONGS : GEM_SONGS;
		String last = LAST_SONG.get(f.getUUID());
		String id = forcedId;
		if (id == null || id.isEmpty()) {
			List<String> picks = new ArrayList<>();
			for (String s : pool) if (!s.equals(last)) picks.add(s);
			id = picks.get(Rooms.rnd(picks.size()));
		}
		LAST_SONG.put(f.getUUID(), id);
		NEXT_SING.put(f.getUUID(), Life.now + 3000 + Rooms.rnd(2400));

		// Send chiptune packet directly via "say" with ♪ prefix so Bubbles launches Chiptune.start()
		String key = chaos ? "chaos" : "gem";
		String name = chaos ? "The Gem of Chaos" : "The Gem of Creativity";
		int col = chaos ? 0xA855F7 : 0x55FFFF;
		String msg = chaos ? "♪ (chiptune boss riff) ♪|" + id : "♪ (chiptune melody) ♪|" + id;
		var tag = new CompoundTag();
		tag.putString("screen", "say");
		tag.putInt("a", f.getId());
		tag.putString("k", key);
		tag.putString("n", name);
		tag.putInt("c", col);
		tag.putString("t", msg);
		for (ServerPlayer sp : lv.players()) {
			if (sp.distanceTo(f) < 26 && ServerPlayNetworking.canSend(sp, net.blackmarket.companion.net.BmPayload.ToClient.TYPE)) {
				ServerPlayNetworking.send(sp, new net.blackmarket.companion.net.BmPayload.ToClient(tag));
			}
		}
		// Happy dance/sway reaction
		if (Life.STATES.get(f) instanceof Life.S st && st.lying == 0) {
			Life.gesture(f, chaos ? "cheer" : "dance_sway", 64, p == null ? -1 : p.getId());
			Life.face(f, st.r, "happy", 72);
		}
		if (fromDisc) {
			Life.particles(f, "minecraft:note", 6);
			if (p != null) {
				String hint = chaos
					? "(inspired by the disc, it breaks into a chiptune boss theme!)"
					: "(inspired by the disc, it chimes out a retro chiptune!)";
				p.sendOverlayMessage(net.minecraft.network.chat.Component.literal(hint).withColor(chaos ? 0xC084FC : 0x7DF9FF));
			}
		}
		// Nearby follower recognition chatter (~2.2s into the tune)
		final String songId = id;
		if (p != null && Life.chance(fromDisc ? 0.90 : 0.72)) {
			Duo.later(44, () -> recognize(lv, p, f, songId, chaos));
		}
	}

	private static void recognize(ServerLevel lv, ServerPlayer p, TamableAnimal singer, String songId, boolean chaos) {
		if (singer == null || singer.isRemoved() || !singer.isAlive() || p.isRemoved() || p.level() != lv) return;
		List<Life.S> hearers = new ArrayList<>();
		for (Life.S st : Life.STATES.values()) {
			if (st.f == singer || st.f.isRemoved() || st.lying != 0 || st.f.level() != lv) continue;
			if (st.f.distanceToSqr(singer) > 14 * 14) continue;
			if (st.r.animal() || st.r.key.equals("gem") || st.r.key.equals("chaos")) continue;
			hearers.add(st);
		}
		if (hearers.isEmpty()) return;
		Life.S pick = hearers.get(Rooms.rnd(hearers.size()));
		String line = recognitionLine(pick.r.key, songId, chaos);
		if (line != null && !line.isEmpty()) {
			Words.say(p, pick.f, line, Chatter.Kind.REACT, chaos ? "surprised" : "happy", "tilt");
		}
	}

	private static String recognitionLine(String who, String songId, boolean chaos) {
		String lbl = LABEL.getOrDefault(songId, "that tune");
		// Respect Leo's strict voice: short lines (<8 words), no jokes!
		if (who.equals("leo")) {
			return chaos ? "Sounds like a battle march." : "I know that melody.";
		}
		if (who.equals("emma")) {
			return switch (songId) {
				case "mario" -> "Wait — that's Super Mario! Do the jump part!";
				case "zelda" -> "Ooh, Zelda! Makes me wanna go on a quest!";
				case "mii" -> "Pfft — is it doing the Mii Channel right now?!";
				case "kirby" -> "Aww, Kirby! That fits it so well!";
				case "sonic" -> "Green Hill Zone! Okay, now I'm hyped!";
				case "pokemon" -> "Hold on — I feel healed just hearing that!";
				case "godzilla" -> "Uh... why do I suddenly hear boss footsteps?";
				case "spiderman" -> "Spider-Man, Spider-Man... okay, stuck in my head now.";
				case "ac" -> "So cozy... that's totally Animal Crossing.";
				case "splatoon" -> "Whoa, Splatoon! Fresh little rock!";
				default -> chaos ? "Whoa, okay, boss music?! What are we fighting?!" : "Wait, I recognize " + lbl + "!";
			};
		}
		if (who.equals("celi")) {
			return switch (songId) {
				case "terraria" -> "Hey, I know Terraria! Good taste, pebble.";
				case "pikmin" -> "Pikmin? Cute. Don't tell anyone I smiled.";
				case "dk" -> "Okay, Donkey Kong goes pretty hard actually.";
				case "godzilla", "godzilla_boss" -> "Okay, who gave the rock Godzilla?";
				default -> chaos ? "Dramatic much? That's " + lbl + "." : "Wait... is that " + lbl + "?";
			};
		}
		if (who.equals("cecil")) {
			return chaos ? "Hold up — that boss theme actually slaps." : "Yo, wait, is it playing " + lbl + "? Nice.";
		}
		if (who.equals("demo")) {
			return chaos ? "Ha! Now THAT'S proper fight music." : "Hm. " + lbl + ". Decent taste for a crystal.";
		}
		if (who.equals("ava")) {
			return chaos ? "A regal boss theme. How wonderfully dramatic." : "How delightful — " + lbl + "!";
		}
		if (who.equals("dennis")) {
			return chaos ? "Easy, rock! Thought a boss spawned!" : "Well I'll be — that sounds like " + lbl + "!";
		}
		if (who.equals("neighbor")) {
			return chaos ? "A rather menacing tempo for a Tuesday." : "Ah, " + lbl + ". A classic composition.";
		}
		if (who.equals("capshun")) {
			return chaos ? "*Dramatic boss chiptune intensifies.*" : "*Nods along to " + lbl + ".*";
		}
		return chaos
			? "Whoa, why is " + lbl + " playing right now?!"
			: "Wait — is it playing " + lbl + "?";
	}
}
