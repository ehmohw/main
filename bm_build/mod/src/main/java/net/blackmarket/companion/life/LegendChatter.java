package net.blackmarket.companion.life;

import net.blackmarket.companion.Rarity;
import net.blackmarket.companion.body.Crew;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.TamableAnimal;

import java.util.*;

/**
 * 8.3e: CUSTOM CROSS-FOLLOWER CHATTER FOR ★ LEGENDARY & ✦ MYTHICAL FOLLOWERS.
 *
 * Whenever a player travels with a Legendary or Mythical follower (whether datapack-backed like
 * Apophiss, Omega, Rex, Talus, Trivyrn, Fractured Light, Galax-Wee, Gem of Creativity, Lightbringer,
 * Golden Doodle, Keeper of Bonds, Rat King, Dread Sovereign, Vexis — OR Companion-native like
 * World's End, Cerulean Maw, Lyra, Chomping Pipshark, Chubby the Snowman, The Shadow, Elite Vorn,
 * and Gem of Chaos), regular followers around them naturally chime in with bespoke character banter
 * AND personality-matched reactions!
 */
final class LegendChatter {
	private LegendChatter() {}

	private static final Map<UUID, Integer> LAST_ANY = new HashMap<>();
	private static final Map<String, Integer> LAST_PAIR = new HashMap<>();

	static void stopping() {
		LAST_ANY.clear();
		LAST_PAIR.clear();
	}

	/** Pair-specific bespoke lines: "speaker->legendKey" -> lines */
	private static final Map<String, String[]> PAIR_LINES = new HashMap<>();
	/** Per-legend general follower reactions (when any non-legendary follower is out with them) */
	private static final Map<String, String[]> ABOUT_LEGEND = new HashMap<>();

	static {
		// ---- World's End ----
		pair("emma", "worldsend",
			"World's End is... weirdly polite for an ancient chrono-deity. Wait—is its clock hand waving at me?!",
			"Don't tell Leo, but I think Mr. End gets softer whenever we're all getting along.");
		pair("cecil", "worldsend",
			"A living hourglass-scythe deity walks beside us and you didn't even ask for an autograph?!",
			"Mr. End, if you ever need someone to wind that brass clockwork halo—actually, never mind, I like my fingers.");
		pair("leo", "worldsend",
			"I don't care if it's called World's End. As long as it guards your flank, it has my respect.",
			"Quiet, steady, carries a scythe taller than a watchtower... honestly, solid squadmate.");
		pair("celi", "worldsend",
			"Hey, Mr. End! Race you to that ridge—no stopping time, that's cheating!");
		pair("axiom", "worldsend",
			"TEMPORAL ANOMALY DETECTED. DESIGNATION: MR. END. THREAT TO PARTNER: ZERO. ...RESPECTABLE SCYTHE.");
		pair("allie", "worldsend",
			"Hi Mr. End!! Look, I made your clock hands sparkle! Doesn't it look way less scary in pink?!");

		// ---- The Cerulean Maw ----
		pair("tul", "maw",
			"Hah! Hear them frozen timbers creak? The Cerulean Maw still remembers who built her rudder!",
			"Easy, old girl! Keep yer frost-cannons pointed AWAY from the crew's boots!");
		pair("emma", "maw",
			"A whole haunted ghost ship is just... floating behind us like a puppy?! Tullius, what did you FEED it?!",
			"Mom is NEVER going to believe we recruited a ship that sails through mid-air.");
		pair("pearlq", "maw",
			"By the tides, Tullius... you kept her hull in better shape than your own hat!",
			"Now THAT'S a proper flagship. Mind the icicles on the bowsprit, everyone!");
		pair("ava", "maw",
			"I thought the Cerulean Maw sank beyond the frozen shelf... seeing her sail beside you warms my heart.");
		pair("leo", "maw",
			"Nothing says 'subtle patrol' like a floating ghost galleon trailing frost-mist.");

		// ---- Lyra, the Starlight Mage ----
		pair("cecil", "starmage",
			"Lyra! Stop taking notes on my stance—wait, actually, write down that my hood angle is immaculate.",
			"Finally, a mage with proper arcane manners! ...Just keep those constellations out of my soup.");
		pair("emma", "starmage",
			"Lyra is the SWEETEST! A hooded mage who throws sparkles instead of hexes?! Ten out of ten!",
			"Hey Lyra! Can you show me that floating grimoire trick again later?!");
		pair("allie", "starmage",
			"Starlight AND rainbows on the same team?! Bad guys don't stand a CHANCE today!");
		pair("demo", "starmage",
			"A Witch's opposite who actually apologizes when her sparkles land on your cloak. Refreshing.");

		// ---- Chomping Pipshark ----
		pair("bones", "pipshark",
			"(Bones swims an approving circle around little Pipshark—and visibly gulps when the whole School Leviathan assembles!)");
		pair("emma", "pipshark",
			"AWWW look at the tiny baby shark!! Wait—why are there FIFTY glowing fish swirling around him—OH MY GOODNESS!",
			"Okay, note to self: NEVER underestimate a tiny fish with backup.");
		pair("celi", "pipshark",
			"Hah! Starts out bite-sized, turns into a sea monster the second somebody swings at us! I LOVE this little guy!");
		pair("chef", "pipshark",
			"Non, non, non! Pipshark is a FRIEND, NOT tonight's sashimi! ...Although his school DOES look remarkably fresh...");
		pair("tul", "pipshark",
			"Sawtooth's own opposite, eh? Little pip's got ten times the heart and a hundred times the friends!");
		pair("pearlq", "pipshark",
			"A schooling Pipshark! Sailors tell stories about these—one minute a minnow, next minute a tidal wave with teeth!");

		// ---- Chubby, the Snowman ----
		pair("pistachio", "chubby",
			"Oh! Chubby! That mistletoe tophat is SPLENDID! ...Wait—why did his snow arms just triple in size?!",
			"Please don't mention Snowbeasts around Chubby, he's already flexing his biceps again!");
		pair("kettle", "chubby",
			"Chubby taught me a dance! Look—wiggle, hop, twirl! ...Just don't get in front of his star-mace!",
			"He's so nice! Until a Snowbeast shows up, then he turns into a snow-muscle hurricane!");
		pair("emma", "chubby",
			"Chubby is literally the jolliest snowman ever—WAIT, DID HE JUST PACK SNOW ONTO HIS ARMS LIKE DUMBBELLS?!",
			"I love his bowtie!! And his glowing star wand!! ...Which he just used to launch a zombie twenty feet.");
		pair("celi", "chubby",
			"Now THAT'S a snowman after my own heart! Dances one second, benches a glacier the next!");
		pair("leo", "chubby",
			"A snowman with a tophat, a bowtie, and arms thicker than my shield. Honestly? I wouldn't mess with him either.");
		pair("dennis", "chubby",
			"Oi! Look at them snow-guns on Chubby! Bloke doesn't even need a wrench, he's got a glowing star-mace!");

		// ---- Other Mythicals & Legendaries ----
		pair("emma", "shadow",
			"I used to be terrified of Dread Shadows... now ours just quietly follows you like a big shadowy cat.");
		pair("cecil", "shadow",
			"It's mimicking my silhouette again, isn't it? ...Wait, it actually gets the hood right. Carry on.");
		pair("axiom", "vornsuit",
			"VORN CHASSIS ALLY CONFIRMED. TINY PILOT INSIDE SHOWS HIGH MORALE. JOINT OPERATIONS APPROVED.");
		pair("dennis", "vornsuit",
			"There's a tiny Vorn in a giant mech suit workin' for US now?! Brilliant! Let me check its bolts later!");
		pair("emma", "chaos",
			"The Gem of Chaos is behaving itself today... mostly. Keep an eye on anything shiny.");
		pair("glitch", "chaos",
			"CH40S G3M D3T3CT3D. R34L1TY ST4B1L1TY: 14%. ...C00L.");
		pair("emma", "gem",
			"Everything feels brighter when the Gem of Creativity is floating nearby!");
		pair("cecil", "ratking",
			"All hail the Rat King! ...Purely out of professional courtesy, of course. Please don't raise my rent.");
		pair("demo", "ratking",
			"The sovereign of the Black Market himself, walking the dirt roads with us. Times truly have changed.");
		pair("emma", "keeper",
			"The Keeper of Bonds always looks at us like she's proud of every single memory we've made.");
		pair("leo", "lightbringer",
			"Standing beside the Lightbringer feels like carrying sunrise in your pocket.");
		pair("cecil", "apo",
			"Apophiss is on OUR side now. I am going to brag about this at every tavern for the next fifty years.");
		pair("leo", "sovereign",
			"The Dread Sovereign walks beside us as an ally... I never thought I'd live to see the day.");
		pair("axiom", "vexis",
			"FORMER ARMADA COMMANDER VEXIS ON FLANK. TACTICAL ADVANTAGE: OVERWHELMING.");
		pair("emma", "gdoodle",
			"Wait... is that goose REALLY a Mythical?! ...Never mind, I just heard the Golden Honk. Definitely Mythical.");
		pair("capshun", "rex",
			"\"And then the heroes brought a literal Kaiju to a skeleton fight. The skeletons did not appreciate this.\"");
		pair("gameboy", "galax",
			"BEEP-BOOP! Galax-Wee detected! Cosmic star-power level: 9999!");

		// ---- General reactions per Legendary / Mythical ----
		about("worldsend",
			"Is it just me, or did the air get quieter when World's End arrived?",
			"Don't stare too long at Mr. End's clockwork halo... you start hearing tomorrow ticking.",
			"Honestly, having a Mythical deity of time on our side makes me feel WAY safer.");
		about("maw",
			"A living ghost ship sailing right over our heads... only with you would this feel normal!",
			"Careful around the Cerulean Maw's wake—my eyebrows nearly froze solid!",
			"That Legendary ship's cannons could rattle a mountain!");
		about("starmage",
			"Lyra's starlight feels so warm—nothing at all like the Watchful Witch's cold hexes!",
			"Did you see Lyra's grimoire flip its own pages? Now THAT is Mythical magic.",
			"I feel like nothing can knock us down while Lyra's constellations are watching over us.");
		about("pipshark",
			"Wait—how does one tiny Pipshark summon an entire ocean's worth of glowing fish on command?!",
			"He's SO cute when he's tiny... and terrifyingly awesome when his whole School assembles!",
			"Note to any hostile mobs: do NOT poke the tiny luminous shark.");
		about("chubby",
			"Chubby's little victory dances keep morale at a hundred percent! Just don't make him buff up...",
			"Have you SEEN the snow-muscles Chubby packs on when a fight starts?! That star-wand hits like a meteor!",
			"A Mythical snowman in a mistletoe tophat who hates Snowbeasts... I wouldn't trade this crew for anything.");
		about("shadow",
			"A tamed Dread Shadow fighting FOR us... still gives me chills, the good kind!",
			"You know we've made it when the scariest thing in the dark has our back.");
		about("vornsuit",
			"I swear I just heard the tiny Vorn pilot inside that Mythical mech cheering!",
			"Having an Elite Vorn chassis on OUR team feels almost unfair. Almost.");
		about("chaos",
			"The Gem of Chaos crackles like lightning before a storm—good thing it likes you!",
			"Mythical chaos power right beside us... try not to blink if reality bends a little.");
		about("gem",
			"The Gem of Creativity makes the whole world look painted in gold and prism-light!",
			"A true Legendary shard—just being near it makes me want to make something wonderful.");
		about("rex",
			"Every time Rex stomps, my teeth rattle! ...I'm SO glad he's on our side.",
			"Bringing a Legendary Kaiju out for a stroll? Classic.");
		about("talus",
			"Talus could hold up a falling sky without breaking a sweat. Solid Legendary backup!",
			"Feels like walking beside a living mountain when Talus is with us.");
		about("trivyrn",
			"Look at Trivyrn riding the wind up there—a true Legendary storm-drake!",
			"Nothing in the skies is going to bother us with Trivyrn circling overhead.");
		about("fract",
			"Fractured Light refracts into colors I don't even have names for!",
			"Watch your eyes when Fractured Light charges up—Legendary prism beams are NO joke.");
		about("galax",
			"Wait... is Galax-Wee literally a miniature galaxy floating along beside us?!",
			"My compass keeps spinning toward Galax-Wee! That's Legendary gravity for you.");
		about("lightbringer",
			"Darkness practically runs away when the Lightbringer steps forward.",
			"A Legendary paladin of pure dawn... it's an honor fighting alongside him.");
		about("gdoodle",
			"Never, EVER underestimate the Golden Doodle. That Mythical honk rattled my bones.",
			"All that glitters really IS a chaos goose.");
		about("keeper",
			"The Keeper of Bonds remembers every kindness we've ever shown each other.",
			"Walking beside the Keeper feels like carrying every friend's promise at once.");
		about("ratking",
			"The Rat King himself out in the field! Word of this is going to spread across the whole Market.",
			"Mythical royalty on patrol—keep your best manners sharp!");
		about("apo",
			"Apophiss's shadow alone makes regular monsters think twice.",
			"Having an ancient Mythical serpent watching our flank? Yeah, we're unstoppable.");
		about("omega",
			"Omega's spectral fire doesn't even feel cold anymore—it feels protective.",
			"A Mythical king of old, riding into battle for us!");
		about("sovereign",
			"The Dread Sovereign's aura still makes the air hum... glad that crown fights for us now.",
			"From Undercrown monarch to Mythical ally—what a story!");
		about("vexis",
			"Vexis's shields could bounce a meteor! Best Mythical strategist we could ask for.",
			"Even the stars look disciplined when Vexis is on duty.");
	}

	private static void pair(String speaker, String legend, String... lines) {
		PAIR_LINES.put(speaker + "->" + legend, lines);
	}

	private static void about(String legend, String... lines) {
		ABOUT_LEGEND.put(legend, lines);
	}

	/** Called periodically from Life.tick (~once per second). */
	static void tick(ServerPlayer p, List<Life.S> crew, boolean fight) {
		if (fight || p.isSpectator() || Chatter.hushed(p) || crew.isEmpty()) return;
		if (Life.now - LAST_ANY.getOrDefault(p.getUUID(), -100000) < 2600) return; // ~2.1 min cooldown
		if (!Life.chance(0.06)) return;
		trigger(p, crew, false);
	}

	/** Also usable via /bmcompanion town legendtalk for testing! */
	static boolean trigger(ServerPlayer p, List<Life.S> crew, boolean force) {
		if (!force && !Chatter.quiet(p)) return false;
		// Collect ALL active Legendary/Mythical follower keys around this player (datapack + native!)
		List<String> legends = new ArrayList<>();
		for (TamableAnimal f : Crew.mine(p, 28)) {
			if (!f.isAlive() || f.level() != p.level()) continue;
			Crew.Info info = Crew.info(f);
			if (info != null && Rarity.isElevated(info.key()) && !legends.contains(info.key())) {
				legends.add(info.key());
			}
		}
		if (legends.isEmpty()) return false;

		// Pick a regular (or any other) roster follower in Life.STATES who can speak
		List<Life.S> speakers = new ArrayList<>();
		for (Life.S st : crew) {
			if (st.lying != 0 || st.scene != null || st.f.distanceTo(p) > 20) continue;
			if (!st.f.isAlive()) continue;
			speakers.add(st);
		}
		if (speakers.isEmpty()) return false;
		Collections.shuffle(speakers);
		Collections.shuffle(legends);

		// Prefer bespoke pair lines first!
		for (Life.S sp : speakers) {
			for (String lg : legends) {
				if (sp.r.key.equals(lg)) continue;
				String pk = p.getUUID() + "|" + sp.r.key + "->" + lg;
				if (!force && Life.now - LAST_PAIR.getOrDefault(pk, -100000) < 12000) continue;
				String[] bespoke = PAIR_LINES.get(sp.r.key + "->" + lg);
				if (bespoke != null && bespoke.length > 0) {
					String line = bespoke[java.util.concurrent.ThreadLocalRandom.current().nextInt(bespoke.length)];
					if (Words.say(p, sp.f, line, Chatter.Kind.IDLE, "happy", "nod")) {
						LAST_ANY.put(p.getUUID(), Life.now);
						LAST_PAIR.put(pk, Life.now);
						return true;
					}
				}
			}
		}

		// Fallback to general reactions about that Legendary / Mythical follower!
		for (Life.S sp : speakers) {
			for (String lg : legends) {
				if (sp.r.key.equals(lg)) continue;
				String pk = p.getUUID() + "|" + sp.r.key + "->" + lg;
				if (!force && Life.now - LAST_PAIR.getOrDefault(pk, -100000) < 12000) continue;
				String[] gen = ABOUT_LEGEND.get(lg);
				if (gen != null && gen.length > 0) {
					String line = gen[java.util.concurrent.ThreadLocalRandom.current().nextInt(gen.length)];
					if (Words.say(p, sp.f, line, Chatter.Kind.IDLE, "surprised", "tilt")) {
						LAST_ANY.put(p.getUUID(), Life.now);
						LAST_PAIR.put(pk, Life.now);
						return true;
					}
				}
			}
		}
		return false;
	}
}
