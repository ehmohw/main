package net.blackmarket.companion.life;

import net.blackmarket.companion.Rarity;
import net.blackmarket.companion.body.Crew;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.TamableAnimal;

import java.util.*;

/**
 * 8.3g: LORE-TRUE CROSS-FOLLOWER CHATTER FOR RARE, LEGENDARY & MYTHICAL COMPANIONS.
 *
 * Strictly in-world and true to each follower's history & voice — zero 4th-wall or meta tier words!
 * Respects existing Black Market lore (Emma & Ava's forgiveness of Apophiss, Tullius's frozen ghost
 * ship, Aurel/Dread Sovereign's fall and return, the Watchful Witch's opposite, etc.).
 * The Shadow is NEVER chosen as a speaker here.
 */
final class LegendChatter {
	private LegendChatter() {}

	private static final Map<UUID, Integer> LAST_ANY = new HashMap<>();
	private static final Map<String, Integer> LAST_PAIR = new HashMap<>();

	static void stopping() {
		LAST_ANY.clear();
		LAST_PAIR.clear();
	}

	private static final Map<String, String[]> PAIR_LINES = new HashMap<>();
	private static final Map<String, String[]> ABOUT_LEGEND = new HashMap<>();

	static {
		// ---- World's End ----
		pair("emma", "worldsend",
			"World's End is... strangely gentle when we're all getting along. Did its clock hand just dip in a bow?",
			"Whenever Mr. End stands near us, it feels like the whole afternoon slows down just a little.");
		pair("cecil", "worldsend",
			"Every clockmaker in the realm would faint if they saw that halo ticking without a single spring.",
			"Mr. End, if you ever know tomorrow's weather ahead of time, a subtle nod would save my robes.");
		pair("leo", "worldsend",
			"I don't understand what forged World's End, and I don't need to. It guards your flank without wavering.",
			"Quiet, steady, carries a scythe taller than a watchtower... I'll gladly share a watch with it.");
		pair("celi", "worldsend",
			"Hey, Mr. End! Race you to the next ridge—and no slowing down time, that's cheating!");
		pair("axiom", "worldsend",
			"TEMPORAL SIGNATURE DETECTED. DESIGNATION: MR. END. HOSTILITY TOWARD PARTNER: ZERO. ...IMPRESSIVE SCYTHE.");
		pair("allie", "worldsend",
			"Hi Mr. End!! See, when we all smile around you, your gold clock hands shine SO much warmer!");

		// ---- The Cerulean Maw ----
		pair("tul", "maw",
			"Hah! Hear them frozen timbers creak? The Cerulean Maw still remembers who carved her rudder!",
			"Easy, old girl! Keep yer frost-cannons pointed AWAY from the crew's boots!");
		pair("emma", "maw",
			"Tullius's ghost ship is actually sailing right behind us... Mom is NEVER going to believe this.",
			"I can feel the sea-spray from here! Mind the icicles on the bowsprit!");
		pair("pearlq", "maw",
			"By the tides, Tullius... you kept her hull in better shape than your own hat!",
			"Now THAT'S a proper vessel. Feels strange seeing her sail right over dry land.");
		pair("ava", "maw",
			"I thought the Cerulean Maw was lost beyond the frozen shelf... seeing her sail beside you warms my heart.");
		pair("leo", "maw",
			"Nothing says 'quiet patrol' like a frozen ghost galleon drifting overhead.");

		// ---- Lyra, the Starlight Mage ----
		pair("cecil", "starmage",
			"Lyra! Stop sketching my stance—wait, actually, make sure you get the angle of the hood right.",
			"Finally, another spellcaster who respects a proper brim! ...Just keep the star-dust out of my tea.");
		pair("emma", "starmage",
			"Lyra is the sweetest! After the Watchful Witch, it's such a relief meeting a hooded mage who throws starlight instead of hexes.",
			"Hey Lyra! Will you show me how your grimoire turns its own pages later?");
		pair("allie", "starmage",
			"Starlight and rainbows together?! Nobody's gloom is surviving this afternoon!");
		pair("demo", "starmage",
			"A hooded mage who actually apologizes when her sparkles land on your cloak. Refreshing.");

		// ---- Chomping Pipshark ----
		pair("bones", "pipshark",
			"(Bones circles little Pipshark approvingly—and visibly stiffens when the full school of glowing fish rallies around him.)");
		pair("emma", "pipshark",
			"Aww, look at the tiny baby shark! ...Wait, where did FIFTY glowing fish just come from?!",
			"Note to self: never underestimate the smallest fish in the ocean when it brings its friends.");
		pair("celi", "pipshark",
			"Starts out pocket-sized, turns into a sea-beast the second trouble shows up! I like this little guy!");
		pair("chef", "pipshark",
			"Non, non, non! Pipshark is a companion, NOT tonight's broth! ...Though his school IS remarkably brisk.");
		pair("tul", "pipshark",
			"Sawtooth's own opposite, eh? Little pip's got ten times the heart and a hundred times the crew!");
		pair("pearlq", "pipshark",
			"Sailors whisper about schooling sharks like that—one minute a minnow, next minute a wave with teeth.");

		// ---- Chubby, the Snowman ----
		pair("pistachio", "chubby",
			"Oh, Chubby, that mistletoe tophat is splendid! ...Good heavens, why did his arms just double in width?!",
			"Whatever you do, don't mention Snowbeasts near Chubby—he's already packing snow onto his shoulders.");
		pair("kettle", "chubby",
			"Chubby taught me a dance! Wiggle, hop, tip the hat! ...Just stay clear when he swings that star staff!",
			"He's so nice until a Snowbeast shows up, then he turns into a blizzard with biceps!");
		pair("emma", "chubby",
			"Chubby is the jolliest snowman I've ever met—WAIT, did he just sculpt snow-muscles onto his own arms?!",
			"I love his little crimson bowtie! ...Right up until he launches a monster twenty feet with his star wand.");
		pair("celi", "chubby",
			"Now THAT'S a snowman after my own heart! Dances one minute, swings a star-mace the next!");
		pair("leo", "chubby",
			"A snowman in a tophat and bowtie with arms thicker than my shield. Honestly, I wouldn't cross him either.");
		pair("dennis", "chubby",
			"Oi! Look at the snow-arms on Chubby! Doesn't even need a wrench when that star-staff hits like an anvil!");

		// ---- Sir Sizzle, the Gentleman Creeper ----
		pair("emma", "creeper",
			"A Creeper with a monocle and a red bowtie just bowed to me. I think I've officially seen everything.",
			"Sir Sizzle promised he won't singe a single flowerbed—and honestly, I trust a gentleman in a tophat!");
		pair("cecil", "creeper",
			"A monocle, a tophat, and zero property damage? Finally, a Creeper with some civilized restraint!",
			"Careful around the static, Sir Sizzle—my hair is already standing straight up under my hood.");
		pair("leo", "creeper",
			"Every instinct tells me to raise my shield when I hear a hiss... then he tips his hat and apologizes.",
			"Polite as a royal envoy, and hits like a lightning strike. Good to have him with us.");
		pair("pistachio", "creeper",
			"Good day, Sir Sizzle! Your bowtie is impeccably tied—and thank you for keeping the sparks off the rugs.");
		pair("dennis", "creeper",
			"A polite charged Creeper! Mate, you're a walkin' lightning generator in formalwear!");

		// ---- Lore-Accurate Legacy Heavyweights ----
		pair("emma", "apo",
			"I still remember what Apophiss did to the Underwater Kingdom... but Mom chose to stand beside him, so I'm trying too.",
			"Don't get me wrong—Apophiss still makes my heart race. Just... glad his coils are facing away from us now.");
		pair("ava", "apo",
			"You kept your word, Apophiss. Standing here together again still feels heavier than the tide, yet lighter too.");
		pair("leo", "apo",
			"I'll never forget the old wars, serpent. Still—you've fought honestly at their side. That counts for something.");
		pair("emma", "shadow",
			"Dread Shadows used to make my knees shake... strange seeing one walk quietly behind you instead.");
		pair("cecil", "shadow",
			"It's borrowing my silhouette again, isn't it? ...Wait, it actually got the hood drape right.");
		pair("axiom", "vornsuit",
			"CAPTURED VORN CHASSIS ALLY CONFIRMED. SMALL PILOT INSIDE EXHIBITS HIGH MORALE. JOINT PATROL APPROVED.");
		pair("dennis", "vornsuit",
			"There's a tiny Vorn in a full mech suit fightin' on OUR side now?! Let me tighten its bolts later!");
		pair("emma", "chaos",
			"The Gem of Chaos is behaving itself today... mostly. Keep an eye on anything shiny.");
		pair("glitch", "chaos",
			"CH40S G3M N34RBY. R34L1TY ST4B1L1TY: 14%. ...INTERESTING.");
		pair("emma", "gem",
			"Everything feels warmer and brighter when the Gem of Creativity is floating nearby.");
		pair("cecil", "ratking",
			"Good day, Your Majesty! ...Purely out of deep respect for the Market, of course. Please don't raise my stall rent.");
		pair("demo", "ratking",
			"The Rat King himself walking the dirt roads with us. Word of this would empty half the Market.");
		pair("emma", "keeper",
			"The Keeper of Bonds always looks at us like she remembers every single kindness we've ever shared.");
		pair("leo", "lightbringer",
			"Standing beside the Lightbringer feels like carrying dawn into the darkest cavern.");
		pair("leo", "sovereign",
			"Aurel... the Dread Sovereign himself walking under open sky beside us. I never thought I'd see the day.");
		pair("lightbringer", "sovereign",
			"Steady, Aurel. The road back is long, and we're walking it together.");
		pair("axiom", "vexis",
			"FORMER ARMADA COMMANDER VEXIS ON FLANK. TACTICAL ADVANTAGE: SIGNIFICANT.");
		pair("emma", "gdoodle",
			"I still don't know how a golden goose carries that much sheer chaos in one honk.");
		pair("capshun", "rex",
			"\"And then they brought a literal kaiju to a skeleton ambush. The skeletons reconsidered their life choices.\"");
		pair("gameboy", "galax",
			"BEEP-BOOP! Miniature galaxy detected! Starlight readings off the chart!");

		// ---- Lore-True General Reactions (NO meta/tier words!) ----
		about("worldsend",
			"Did the breeze just pause when World's End drifted past? Even the shadows went still.",
			"Don't stare too long at Mr. End's clockwork halo... you start hearing tomorrow ticking.",
			"Whatever old magic forged World's End, I'm deeply relieved it stands on our side.");
		about("maw",
			"A frozen ghost galleon sailing cleanly over dry land... only with you would this feel normal.",
			"Mind the frost-mist trailing off the Cerulean Maw's hull—my fingers are tingling!",
			"Hear those phantom planks groan? Tullius's old ship still has plenty of fight left in her.");
		about("starmage",
			"Lyra's starlight feels so warm—nothing at all like the Watchful Witch's cold hexes.",
			"Did you see Lyra's open grimoire flip its own pages? Her constellations light up the whole path.",
			"Somehow the dark feels half as heavy when Lyra's wand is glowing beside us.");
		about("pipshark",
			"How does one tiny little shark summon a whole ocean's worth of glowing fish on command?!",
			"He's adorable when he's minnow-sized—and genuinely jaw-dropping when his whole school rallies!",
			"Word of advice to anything hostile out here: don't poke the little luminous shark.");
		about("chubby",
			"Chubby's little hat-tipping dances keep everyone's spirits up—just don't make him buff up.",
			"Did you SEE the snow-muscles Chubby packs onto his arms when trouble starts?! That star wand hits like a hammer!",
			"A dapper snowman in a mistletoe tophat with a grudge against Snowbeasts... I'm glad he's with us.");
		about("creeper",
			"A Creeper who adjusts his monocle, tips his tophat, and apologizes before blasting monsters... what a gentleman!",
			"Hear that polite little hiss? Don't worry—Sir Sizzle's sparks never even scorch the grass.",
			"You can smell ozone whenever Sir Sizzle walks past, right underneath the scent of peppermint.");
		about("shadow",
			"A Dread Shadow walking quietly at our heel instead of hunting us... still gives me chills.",
			"It doesn't say a word, just watches the dark so we don't have to.");
		about("vornsuit",
			"I swear I just heard the tiny Vorn pilot inside that mech suit cheering!",
			"Seeing a captured Vorn chassis marching on our side is something I'll never get tired of.");
		about("chaos",
			"The Gem of Chaos crackles like dry lightning before a storm—good thing it's fond of you.",
			"Try not to blink when the Gem of Chaos starts spinning; the air bends right around it.");
		about("gem",
			"The Gem of Creativity makes even plain cobblestone look painted in gold and sunlight.",
			"Just being near the Gem of Creativity makes you want to build something wonderful.");
		about("rex",
			"Every time Rex takes a step, the pebbles bounce! ...So glad he's on our side.",
			"Bringing a kaiju along for a stroll certainly keeps the road clear.");
		about("talus",
			"Talus feels like walking beside a living mountain—nothing gets through him.",
			"Steady as bedrock, that one. Makes the whole crew feel safer.");
		about("trivyrn",
			"Look at Trivyrn carving arcs through the clouds up there!",
			"Nothing in the sky is going to bother us while Trivyrn is circling overhead.");
		about("fract",
			"Fractured Light splits sunbeams into colors I don't even have names for.",
			"Shield your eyes when Fractured Light flares up—those prism beams are dazzling.");
		about("galax",
			"Wait... is Galax-Wee literally carrying a pocketful of stars around inside itself?",
			"My compass needle keeps drifting toward Galax-Wee!");
		about("lightbringer",
			"Even the deepest shadows seem to step back when the Lightbringer raises his blade.",
			"Walking beside the Lightbringer feels like keeping sunrise close at hand.");
		about("gdoodle",
			"Never, ever underestimate that golden goose. One honk and the whole clearing shakes.",
			"All that glitters really is a very loud goose.");
		about("keeper",
			"The Keeper of Bonds remembers every promise made along this road.",
			"There's something deeply comforting about the Keeper watching over our crew.");
		about("ratking",
			"The Rat King himself out walking the open road! Half the Black Market would drop their crates.",
			"Keep your manners sharp—the sovereign of the Market is keeping pace with us.");
		about("apo",
			"Apophiss's shadow alone makes wild monsters turn right back into the trees.",
			"Still takes getting used to... fighting alongside the ancient serpent instead of against him.");
		about("omega",
			"Omega's spectral flame doesn't feel cold anymore—just watchful.",
			"An old king riding out beside us... makes you stand a little straighter.");
		about("sovereign",
			"The Dread Sovereign's presence still makes the air hum, yet it guards us all the same.",
			"From the Undercrown's throne to walking under open stars with us—quite a turn.");
		about("vexis",
			"Vexis's shields could turn aside a falling star. Sharp strategist, too.",
			"Even the clouds seem to fall into formation when Vexis is on watch.");
	}

	private static void pair(String speaker, String legend, String... lines) {
		PAIR_LINES.put(speaker + "->" + legend, lines);
	}

	private static void about(String legend, String... lines) {
		ABOUT_LEGEND.put(legend, lines);
	}

	static void tick(ServerPlayer p, List<Life.S> crew, boolean fight) {
		if (fight || p.isSpectator() || Chatter.hushed(p) || crew.isEmpty()) return;
		if (Life.now - LAST_ANY.getOrDefault(p.getUUID(), -100000) < 2600) return;
		if (!Life.chance(0.06)) return;
		trigger(p, crew, false);
	}

	static boolean trigger(ServerPlayer p, List<Life.S> crew, boolean force) {
		if (!force && !Chatter.quiet(p)) return false;
		List<String> legends = new ArrayList<>();
		for (TamableAnimal f : Crew.mine(p, 28)) {
			if (!f.isAlive() || f.level() != p.level()) continue;
			Crew.Info info = Crew.info(f);
			if (info != null && Rarity.isElevated(info.key()) && !legends.contains(info.key())) {
				legends.add(info.key());
			}
		}
		if (legends.isEmpty()) return false;

		List<Life.S> speakers = new ArrayList<>();
		for (Life.S st : crew) {
			if (st.lying != 0 || st.scene != null || st.f.distanceTo(p) > 20) continue;
			if (!st.f.isAlive()) continue;
			// The Shadow barely ever speaks and never initiates casual chatter!
			if ("shadow".equals(st.r.key)) continue;
			speakers.add(st);
		}
		if (speakers.isEmpty()) return false;
		Collections.shuffle(speakers);
		Collections.shuffle(legends);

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
