package net.blackmarket.companion.life;

import net.blackmarket.companion.body.Present;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 3.5t: THEY KNOW WHERE THEY ARE. The owner: "having them react to specific mod structures, dread mobs, nearby lightning bolts, and
 * mod-specific bosses". Whoever has a reason to speak does: Emma at the kingdom's gate, Tullius on his own deck, Omega in his palace,
 * the Sovereign when its old hounds come. Others only when nobody closer to it is with you.
 *   PLACES     walking into one of the pack's structures or realms. The first time together is remembered for good (Memo.places);
 *              after that it's said again only on another day, now and then, as a place you've been.
 *   DREAD      the first of its kind you meet in a while: all of them turn to it, hackles up. A Stalker behind you is said at once.
 *   LIGHTNING  close by. KillerWatt is delighted. Most aren't.
 *   BOSSES     (Moments asks) their own words for one they know - or were.
 */
final class Sights {
	private Sights() {}

	private static final class Seen { String place = ""; int lastPlace = -100000, lastDread = -100000, lastStalk = -100000; final Map<String, Integer> kinds = new HashMap<>(); int lastMob = -100000, more; }
	private static final Map<UUID, Seen> SEEN = new HashMap<>();
	private static final Map<String, Map<String, String>> PLACES = new HashMap<>(), DREAD = new HashMap<>(), BOSSES = new HashMap<>();
	/** a dread thing's tag -> what it is here */
	private static final Map<String, String> TAGS = new LinkedHashMap<>();
	/** a boss's tag -> whose lines (the ones the pack doesn't tag bm.boss, too) */
	private static final Map<String, String> BOSS_TAGS = new LinkedHashMap<>();

	/** key, line, key, line... ("*": anyone who talks; "~": an animal, or KillerWatt, who doesn't much) */
	private static void add(Map<String, Map<String, String>> to, String what, String... kv) {
		Map<String, String> m = to.computeIfAbsent(what, k -> new HashMap<>());
		for (int i = 0; i < kv.length; i += 2) m.put(kv[i], kv[i + 1]);
	}

	static {
		add(PLACES, "p199_kingdom",
			"emma", "That's the gate. That's my gate. ...Sorry. Give me a second.",
			"ava", "Home. It has kept its shape, at least. More than I did.",
			"pearlq", "Oh, look at the state of it. Nobody has dusted in an age.",
			"leo", "I know every stone. Stood watch here.",
			"tul", "They left the lamps out. ...I'll not be sentimental about it.",
			"celi", "Big castle. Bigger dome. Nice craftsmanship, though.",
			"apo", "I have not been welcome here in a very long time. I shall keep my voice down.",
			"omega", "So this is what we quarreled over. It looked larger.",
			"bones", "(he goes very still, then does a fast, joyful lap of the bubble)",
			"demo", "Big shiny house. My family would've loved it. That's not a compliment.",
			"capshun", "\"'Not always underwater,' the narrator noted, with quiet vindication.\"",
			"*", "A whole castle, down here. And the sea just... holding its breath over it.",
			"~", "(looks up at the water where the sky should be)");
		add(PLACES, "leo_fort",
			"leo", "Seawatch. My post. Somebody's let the lamps go out.",
			"celi", "Oh no. He's going to give us the tour. Every time, the tour.",
			"emma", "Leo used to write to us from here. Very short letters.",
			"tul", "Ha. His tidy little fort. I used to sail past it just to annoy him.",
			"*", "Somebody kept a good watch from up here, once.");
		add(PLACES, "tul_ship",
			"tul", "Mind the third plank. She bites. ...Hello, old girl.",
			"leo", "His ship. Stay by me on the deck.",
			"celi", "Now THIS is weather. Finally, a ship with some bite to it.",
			"*", "The lanterns are lit. Who's lighting the lanterns?",
			"~", "(recoils from the biting frost on the rail)");
		add(PLACES, "om_palace",
			"omega", "My palace. You may look at the throne. You may not sit in it.",
			"pistachio", "The Palace! Oh, the carpets - forgive me, I must straighten something.",
			"apo", "My brother's house. He always did build tall when he was unhappy.",
			"ava", "So much silence in one hall. I hope he found peace at last.",
			"*", "It's a palace for one. That's a lonely lot of rooms.");
		add(PLACES, "black_market",
			"cecil", "Keep your hands where people can see them, and your coins where they can't.",
			"dennis", "Smell that? That's money. Old money. Under the floor.",
			"bender", "(his nose goes one way, his tail another; he has already stolen something)",
			"demo", "Finally. Honest crooks.",
			"leo", "I don't approve of this place.",
			"pearlq", "What a wicked little place. I love it. Don't tell the court.",
			"*", "Stay close in here. Everything has a price, and somebody's always reading the tags.");
		add(PLACES, "db_snow",
			"pistachio", "My hat. It was only a hat, and it was frightened. ...Do be careful with whatever's under it.",
			"tul", "This isn't my cold. Mine's honest.",
			"sovereign", "\"I made a hand here. Out of fear. It was not hard to find.\"",
			"*", "The Frozen Folly. Even the snow's trying to get out.");
		add(PLACES, "db_witch",
			"cecil", "She was my friend. Before. Don't let her tell you it was the books' fault.",
			"sovereign", "\"She looked at me for so long. I am sorry that I looked back.\"",
			"*", "The Hexen Hollow. I keep thinking something blinked.");
		add(PLACES, "db_shark",
			"demo", "Nope. No. I've been inside that thing. I'll be right behind you. FAR behind you.",
			"ava", "The Drowned Gate. We built it to keep something in. Mind that, when you open it.",
			"bones", "(he bares every tooth he has at the dark water)",
			"sovereign", "\"I woke a jailer here, and gave it a war. It only ever wanted to sleep.\"",
			"*", "The Drowned Gate. That's a lot of teeth for a door.");
		add(PLACES, "p2_brood", "chef", "Eggs! ...No. Not those eggs. Put it down.", "*", "The Broodmother's Nest. If something soft touches your neck, it's not me.", "~", "(steps very carefully over every strand)");
		add(PLACES, "p2_frost", "tul", "A proper chill. Somebody up there has good taste, and good aim.", "ashur", "I'm going to melt this whole tower. Watch me.", "*", "The Frostbound Spire. He'll have seen us by now. Keep moving.");
		add(PLACES, "p2_tide", "ava", "The Sunken Throne. A tyrant's chair. The sea has had better ideas since.", "emma", "That's not one of ours. We'd never put a throne somewhere this mean.", "fishy", "A throne of the wrong period entirely! ...Do duck.", "*", "The Sunken Throne. Something's still sitting in it.");
		add(PLACES, "p2_hex", "cecil", "Hexwork. Sloppy, showy hexwork. ...Fine, some of it's quite good.", "lightbringer", "They took the light out of this house. Walk near me.", "*", "The Hexbound Cathedral. Don't read anything out loud.");
		add(PLACES, "p2_keep", "capshun", "\"Wilfrey's Keep stood ahead. There were, the narrator observed, several bones to pick.\"", "bender", "(BONES. SO many bones. He doesn't know where to begin.)", "*", "Wilfrey's Keep. The guard here never went off duty. Not even after.");
		add(PLACES, "p2_lucky", "gdoodle", "(she sees the Gilded Roost and stands two inches taller. Finally: taste.)", "dennis", "GOLD! This time it's REALLY gold!", "*", "The Gilded Roost. It feels lucky. That's usually how it gets you.");
		add(PLACES, "graveyard", "omega", "Good evening, all. ...They never answer. It's restful.", "tul", "Take your hat off, if you've got one. Somebody dug these with care.", "bender", "(he looks at the graves, and at you, and very nobly does not dig)", "nia", "(Nia picks the sunniest headstone, and sits on it)", "*", "Mind the stones. And the ones who are only pretending to be under them.");
		add(PLACES, "frog_hut", "bones", "(he and the frog look at each other for a long time)", "kettle", "He's got a MUSTACHE!", "chef", "I do not cook frog. Relax, little sir.", "*", "Is that frog wearing a mustache? ...I'm not going to ask it.");
		add(PLACES, "crash_site", "glitch", "\"N0T FR0M H3RE. S4ME.\"", "dennis", "Now THAT'S metalwork. Don't touch it. Let me touch it.", "*", "Whatever this was, it came down hard. And something walked away from it.");
		add(PLACES, "mothership", "glitch", "\"TH3IR C0MPUTER S4YS H3LLO. 1T 1S LY1NG.\"", "leo", "Vorn. One spots us, they all know.", "bloo", "Bad metal. No roots in it.", "*", "It hums. The walls hum. Can we not touch the walls?");
		add(PLACES, "red_mothership", "leo", "A Dreadnought. No prisoners. Stay sharp.", "omega", "A warship. At last, somebody who dresses for the occasion.", "*", "This one's red. The red ones are never the friendly ones.");
		add(PLACES, "sword_shrine", "emma", "Somebody loved that sword enough to build it a house.", "leo", "Wipe your boots. A blade's resting here.", "lightbringer", "This place was kept, once. It remembers being kept.", "*", "It's quiet in here. The good kind.");
		add(PLACES, "p200_colossus_forge", "ashur", "Oh, NOW it's warm. Can we live here?", "dennis", "Look at that anvil. LOOK at it.", "*", "Who builds an anvil that size? ...Who swings the hammer?");
		add(PLACES, "p200_ember_outpost", "cecil", "A rat with a shop in the Nether. That's not courage, that's rent.", "*", "Walls! Real walls! Let's just stand in here a minute.");
		add(PLACES, "p200_observatory", "glitch", "\"1T C0UNTS ST4RS. 0NE 1S M1SSING.\"", "apo", "They watched the dark, hoping it would not watch back.", "*", "All this glass, pointed at nothing. I hope it's nothing.");
		add(PLACES, "p200_void_outpost", "keeper", "\"The threads get thin out here. Hold on to somebody.\"", "*", "Somebody set up shop on the edge of nothing. You've got to respect it.");
		for (String r : new String[] { "ruins_overworld", "ruins_nether", "ruins_end" })
			add(PLACES, r, "fishy", "A ruin! Untouched! Well - touched. But politely, I hope.", "dennis", "Shh. Tap the wall. ...Hollow. Heh.", "bender", "(his ears go up: something in here is worth digging for)", "*", "Somebody lived in here. I wonder what they'd make of us.");
		// the realms
		add(PLACES, "dim:undercrown",
			"lightbringer", "There was a herald before me. This is where he went. Please - go gently with what's left.",
			"sovereign", "\"I know these chains by their names. ...Stay close. I would not like to be left here twice.\"",
			"leo", "Trident ready. Bottom of everything.",
			"emma", "I'm scared. I'm still coming. Both of those.",
			"*", "It goes down, and down. And it knows we're on the stairs.",
			"~", "(presses hard against your leg, and doesn't make a sound)");
		add(PLACES, "dim:hollow", "omega", "A king set to guard a door until he was nothing. I'll not laugh at that one.", "sovereign", "\"He sat above me for so long. I could hear him trying to remember his name.\"", "*", "The Hollow Throne. Somebody's been sitting there far too long.");
		add(PLACES, "dim:armada", "glitch", "\"1 C4N H34R TH3 H1VE. 1T 1S ALL 0NE V0ICE.\"", "leo", "Their ground. Eyes everywhere. Stay close.", "celi", "Is that their STAR? They're DRINKING it?", "*", "So this is where they come from. I liked it better when I didn't know.");
		add(PLACES, "dim:gutter", "cecil", "Ah, the Gutter. I had a bench here once. Better bench than most.", "bender", "(home! Well - near enough. He knows EVERY smell here.)", "pearlq", "I'm gonna need a bath after this. Several.", "*", "Right. In, out, and nobody count anything till we're home.");

		TAGS.put("bm.mire", "mire"); TAGS.put("bm.kh_dread", "sentinel"); TAGS.put("bm.udread", "knight"); TAGS.put("bm.monstrosity", "monstrosity");
		TAGS.put("bm.revenant", "revenant");
		add(DREAD, "mire", "sovereign", "\"THAT IS WHAT I LEAVE BEHIND WHEN I LEAN ON A PLACE. I AM SORRY ABOUT IT.\"", "chef", "THAT is what happens when nobody cleans the pot.", "*", "Dread Mire. Don't let it get around your feet.", "~", "(backs away from it in disgust)");
		add(DREAD, "sentinel", "leo", "A Sentinel. Knight's stance. Stay sharp.", "sovereign", "\"IT GUARDS A DOOR I NO LONGER WANT SHUT. FORGIVE IT, IF YOU CAN. THEN BREAK IT.\"", "*", "Dread Sentinel. Big, slow, and it only has to be right once.");
		// (3.6c: Pearlman, everywhere)
		add(PLACES, "p199_kingdom", "pearl", "Hey, my dock! Best pitch on the whole coast. Five years I worked this dock.");
		add(PLACES, "leo_fort", "pearl", "Good walls. No sign. Ya gotta have a SIGN, Leo!");
		add(PLACES, "tul_ship", "pearl", "I could move this whole ship. 'One careful owner. Deceased.'");
		add(PLACES, "om_palace", "pearl", "Classy joint! Lamps are all lit. Somebody takes care of this place.");
		add(PLACES, "black_market", "pearl", "AHHH, smell that? That's commerce, sweetheart. And also fish.");
		add(PLACES, "db_snow", "pearl", "Snow INSIDE? Who do I talk to? I wanna move in!");
		add(PLACES, "db_witch", "pearl", "Don't buy the soup. I'm serious. I SOLD her that soup.");
		add(PLACES, "db_shark", "pearl", "That's a lotta teeth for a doorway.");
		add(PLACES, "p2_brood", "pearl", "Spiders. Eight feet each. Eight SHOES each! ...No, focus, Pearlman.");
		add(PLACES, "p2_frost", "pearl", "Now this is a tower. Good bones. Great chill.");
		add(PLACES, "p2_tide", "pearl", "I swim better than I walk, pal. Follow the feet!");
		add(PLACES, "p2_hex", "pearl", "Everybody's chantin' and nobody's passin' a plate. Amateurs.");
		add(PLACES, "p2_keep", "pearl", "Kid's grandpa's place, huh? Big. Drafty. I'd stage it with cushions.");
		add(PLACES, "p2_lucky", "pearl", "Gold on the WALLS! They put it on the WALLS!");
		add(PLACES, "graveyard", "pearl", "(he takes off his hat, and leaves a small, smooth pebble on the nearest stone)");
		add(PLACES, "frog_hut", "pearl", "That frog owes me for a mustache comb.");
		add(PLACES, "crash_site", "pearl", "Salvage rights! I called it! Everybody heard me call it!");
		add(PLACES, "mothership", "pearl", "They come from the STARS and nobody packed snacks?");
		add(PLACES, "red_mothership", "pearl", "The red one's extra. Red's always extra.");
		add(PLACES, "sword_shrine", "pearl", "A sword in a rock. Know what ya charge for that? Per PULL.");
		add(PLACES, "dim:undercrown", "pearl", "Whole city under a city, and not one of 'em's seen a hat in a thousand years. Pal. PAL.");
		add(PLACES, "dim:hollow", "pearl", "I don't like the chair. Don't sit in the chair.");
		add(PLACES, "dim:armada", "pearl", "Ya know what this fleet needs? A penguin. ...No. No, it don't. Let's go home.");
		add(PLACES, "dim:gutter", "pearl", "My people!");
		add(DREAD, "knight", "leo", "Dread Knight. Mine.", "tul", "A dead man in good armor. I'll try not to take it personal.", "lightbringer", "There was light in that armor, once.", "*", "Dread Knight. Watch the seams - that's where it's thin.", "~", "(a long, low growl, all the way down)");
		add(DREAD, "monstrosity", "chef", "Whatever that is, it has been left out of the icebox.", "celi", "That's not a monster, that's ALL of them!", "*", "That's not one thing. That's several things that lost an argument.");
		add(DREAD, "revenant", "omega", "Risen without a by-your-leave. No manners in the dead these days.", "tul", "Lie down, friend. It's over. ...No? Right, then.", "*", "It's gotten up again. Things shouldn't get up red like that.");

		for (String[] b : new String[][] { { "bm.kxboss", "kw" }, { "bm.tuboss", "tul" }, { "bm.apboss", "apo" }, { "bm.omboss", "omega" }, { "bm.dmboss", "demo" }, { "bm.salboss", "lantern" }, { "bm.usov", "sovereign" }, { "bm.avx", "vexis" },
			{ "bm.boss_hollow", "hollow" }, { "bm.boss_hex", "hex" }, { "bm.boss_tide", "tide" }, { "bm.boss_brood", "brood" }, { "bm.boss_frost", "frost" }, { "bm.boss_keep", "keep" }, { "bm.gvboss", "heist" }, { ChaosGem.BOSS_TAG, "chaos" } }) BOSS_TAGS.put(b[0], b[1]);
		add(DREAD, "knight", "pearl", "Dread Knight! I got a buyer for that armor, so don't dent it!");
		add(DREAD, "mire", "pearl", "It's MUD! It's angry MUD!");
		add(DREAD, "monstrosity", "pearl", "Okay! That's a big one! I'm gonna be over HERE, bein' supportive!");
		add(DREAD, "revenant", "pearl", "Pal, ya already closed! Go lie down!");
		add(DREAD, "sentinel", "pearl", "Big fella! Eyes on me! Ya in the market for a new head?");
		add(BOSSES, "apo", "pearl", "Hey, big fella! That's not you! You're the nice one! You like PIE!");
		add(BOSSES, "tul", "pearl", "Captain! Special offer! STOP SHOOTIN' AT US!");
		add(BOSSES, "demo", "pearl", "This fella needs a sandwich and a long talk!");
		add(BOSSES, "omega", "pearl", "Your majesty! Loved the palace! Please don't kill us!");
		add(BOSSES, "sovereign", "pearl", "I don't do business with that one. Nobody does. Read the... just HIT it!");
		// 5.6: the six new ones
		add(BOSSES, "apo", "emerson", "That's the one. ...No. I won't ask you for revenge. Just come out of it alive.");
		add(BOSSES, "demo", "aristo", "Little brother. Put it down. Please. ...You never would.", "emerson", "An old quarrel of my house. Let's be the ones who end it.");
		add(BOSSES, "tide", "emerson", "A tyrant, with a tide. They were never his to order about.");
		add(BOSSES, "sovereign", "emerson", "Everyone I've got is behind me. That's all the reason I need.", "axel", "It's turning everything GRAY! Not on MY hill!", "axiom", "IT TOOK THE GATE. IT WILL NOT TAKE THIS.", "patch", "It wants everything broken and NOTHING kept! GET it!", "gameboy", "THIS IS IT! THE ONE AT THE END!", "aristo", "I know that sort of throne. Pull it down.");
		add(BOSSES, "vexis", "axiom", "MACHINES WITH ONE MIND. I WAS OFFERED THAT ONCE.", "gameboy", "THREE DECOYS! ONE IS REAL! WATCH THE SHADOW!");
		add(DREAD, "sentinel", "axiom", "A GUARD THAT CANNOT STAND DOWN. I WILL RELIEVE IT. GENTLY.");
		add(DREAD, "monstrosity", "patch", "They got stuck together, and nobody ASKED them. That's not how you DO it.");
		add(PLACES, "p199_kingdom", "emerson", "...They kept the lamps lit. Give me a moment. I'm home.", "aristo", "That's the wall. They've hung a rather nice tapestry on it. Good.", "axel", "This is where Emma grew UP? It GLOWS! Do I look okay? Is there seaweed on me?", "axiom", "THIS KINGDOM STILL HAS ITS GATE. WELL DONE, WHOEVER YOU ARE.", "patch", "It's a whole town in a BOWL! Nobody DROP it!", "gameboy", "WATER LEVEL HUB WORLD! THE GOOD KIND!");
		add(PLACES, "black_market", "aristo", "My father would have burned it down. I've bought three hats.", "patch", "SECOND-HAND! It ALL is! I LOVE it here!");
		// 5.8: Allie and Steve
		add(BOSSES, "sovereign", "vivi", "All that power, and he never once thought to CHARGE for it.");
		add(BOSSES, "tide", "vivi", "It's rising! Things that rise are supposed to be GOOD!");
		add(PLACES, "p199_kingdom", "vivi", "So this is what she grew up in. ALL of this. ...She never even mentioned it.");
		add(PLACES, "black_market", "vivi", "Oh, it's beautiful. It's so CROOKED. I'm home.");
		add(BOSSES, "sovereign", "allie", "That's a LOT of eyes! They can all watch me WIN! ...Please let me win!", "steve", "final boss");
		add(BOSSES, "tide", "allie", "Somebody pull his PLUG!");
		add(PLACES, "p199_kingdom", "allie", "A whole city! Under the SEA! Who's their HERO?! Are they HIRING?!", "steve", "who built this");
		add(PLACES, "black_market", "allie", "This whole place is a CRIME! It's a really FUN crime!", "steve", "good trades here");
		add(BOSSES, "vexis", "vexis", "That is who I was. Do not hesitate on my account. Cut the link. Somebody is still in there; somebody was.");
		add(BOSSES, "sovereign", "vexis", "It says 'I', and it means everybody. I know that trick. Break it.");
		add(DREAD, "sentinel", "vexis", "It is still guarding the door. Nobody has told it that it may stop. I would like to tell it.");
		add(DREAD, "monstrosity", "vexis", "So many, forced to be one. ...I am going to need a moment. No. I am going to need to HIT it.");
		add(PLACES, "dim:gutter", "vexis", "Nobody here agrees about anything. I could live here.");
		add(PLACES, "p199_kingdom", "vexis", "They built a whole kingdom under a lid, and somebody still thought to put in windows.");
		add(PLACES, "graveyard", "vexis", "One stone for each. One. I would like to read all of the names, please. Take as long as you need; I shall be some time.");
		add(PLACES, "black_market", "vexis", "Everyone is shouting a different number. It's the loveliest noise.");
		add(BOSSES, "vexis", "pearl", "Lady, whatever you're sellin', we already got one!");
		add(BOSSES, "lantern", "pearl", "That's a GOURD! That's a prize-winnin', fire-breathin' GOURD!");
		add(BOSSES, "chaos", "pearl", "The other one's evil?! There's an EVIL one?!");
		add(BOSSES, "kw", "emma", "Don't listen to him! Whatever he says to you, DON'T LISTEN!", "demo", "That's my hatred. I'd know it anywhere. Put it down.", "apo", "I made that. Allow me to assist in unmaking it.", "pearl", "Hey, KillerWatt! Still usin' the name, I see!", "leo", "Off the high ground! He strikes from above!", "celi", "Get him wet - wait, no, DON'T get him wet!");
		add(BOSSES, "tul", "leo", "Tullius. ...It's been a long time. Guard up.", "celi", "Leo's old rival! You two going to talk about it? No? Okay, FIGHTING!", "emma", "He was one of ours, once. Don't hurt him more than you have to.");
		add(BOSSES, "apo", "ava", "You took my life, serpent. You won't take another while I stand here.", "omega", "Brother. You look dreadful. Let us get this over with.", "emma", "That's him. That's the one who - stay close. Please.");
		add(BOSSES, "omega", "apo", "Brother! Must we? ...Yes. I suppose we must.", "pistachio", "Your Majesty! Oh - oh dear, he isn't listening. Do mind the vases!");
		add(BOSSES, "demo", "leo", "He fights dirty. Watch the other hand.", "celi", "The scythe guy! Dibs!");
		add(BOSSES, "lantern", "ashur", "Finally, something ELSE that's on fire.", "henry", "(Henry looks up. And up. It has too many legs. He tells it so.)", "*", "It's walking over the TREES. Get out from under it!");
		add(BOSSES, "sovereign", "lightbringer", "Aurel. If any of you is still in there - we came. We came as soon as we could.", "emma", "Everyone we love is up there. So we don't lose. That's all.", "leo", "This is what the oath was for.", "apo", "I have been the monster in a room. Trust me: it can be ended.", "keeper", "\"Every thread you've ever tied is holding you up. Lean on them.\"");
		add(BOSSES, "vexis", "glitch", "\"0NE V0ICE. CUT TH3 L1NK. TH3N 1T 1S ONLY 0NE.\"", "leo", "Break the link. Then it's just a soldier.", "sovereign", "\"It has never once been alone. It is about to be. Be quick.\"");
		add(BOSSES, "hollow", "omega", "Stand down, sire. You have kept your watch.", "sovereign", "\"HE WAS MY LOCK. HE NEVER KNEW HE WAS THE ONLY ONE WHO KEPT ME COMPANY.\"", "leo", "He held his post. End it kindly.");
		add(BOSSES, "hex", "cecil", "Archmage. Who voted? Nobody voted!", "lightbringer", "Put the light back where you found it.");
		add(BOSSES, "tide", "ava", "Tyrant. There are queens present. Kneel, or be knelt.", "emma", "You don't get to call that a crown!");
		add(BOSSES, "brood", "henry", "(Henry has decided the big one is his)", "nia", "(Nia's tail is a bottle brush. She does not back up.)", "chef", "TOO MANY LEGS IN THIS KITCHEN!");
		add(BOSSES, "frost", "tul", "Good shot, are you? So am I.", "leo", "Marksman, up high. Keep something between you and him.");
		add(BOSSES, "keep", "bender", "(it's a fight. But it's also BONES. He's having the best day.)", "capshun", "\"The skeleton had, the narrator noted, several bones to pick.\"");
		add(BOSSES, "heist", "cecil", "There's always one who actually works here.", "demo", "You grab the loot. I'll take the big one.", "bender", "(growls around a mouthful of somebody's coins)");
		add(BOSSES, "chaos", "gem", "D: !!", "sovereign", "\"THAT IS NOT MINE. I WOULD LIKE THAT NOTED.\"", "keeper", "\"It's every color, pulled apart. Mind the ends.\"", "emma", "It's like Creativity's gem, but nobody told it to be nice!");
	}

	/** the line st has for this (its own, or one anyone could say) */
	private static String line(Map<String, String> m, Life.S st, boolean own) {
		if (m == null) return null;
		String s = m.get(st.r.key);
		if (s != null || own) return s;
		if ("gem".equals(st.r.key)) return ":O";
		return m.get(st.r.animal() ? "~" : "*");
	}

	/** who speaks: one with words of its own, before one with anybody's */
	private static Life.S speaker(Map<String, String> m, List<Life.S> crew) {
		List<Life.S> own = new ArrayList<>(), any = new ArrayList<>();
		for (Life.S st : crew) if (st.lying == 0 && st.scene == null) { if (line(m, st, true) != null) own.add(st); else if (line(m, st, false) != null) any.add(st); }
		return own.isEmpty() ? Life.pick(any) : Life.pick(own);
	}

	static void tick(ServerPlayer p, Life.P pp, List<Life.S> all, boolean fight) {
		if (pp.sleeping || p.isSpectator() || !(p.level() instanceof ServerLevel level)) return;
		List<Life.S> crew = new ArrayList<>(all);
		crew.removeIf(st -> st.f.level() != level || st.f.distanceToSqr(p) > 24 * 24);
		if (crew.isEmpty()) return;
		Seen s = SEEN.computeIfAbsent(p.getUUID(), u -> new Seen());
		if (Life.now % 20 == 0) dread(level, p, s, crew);
		if (Life.now % 40 == 0 && !fight) place(level, p, s, crew);
		if (Life.now % 20 == 10) mobs(level, p, s, crew);
	}

	// ------------------------------------------------------------------------------------------------ places
	private static boolean in(BlockPos b, int x, int y, int z, int x2, int y2, int z2) { return b.getX() >= x && b.getX() < x2 && b.getY() >= y && b.getY() < y2 && b.getZ() >= z && b.getZ() < z2; }

	static String where(ServerLevel level, BlockPos at) {
		var id = level.dimension().identifier();
		if (id.getPath().equals("the_nether") && in(at, 2560, 6, -2560, 2784, 118, -2336)) return "dim:undercrown";          // (p2/undercfg, p2/armadacfg: ORIGIN, SIZE)
		if (id.getPath().equals("the_end") && in(at, 2560, 150, -3328, 2800, 246, -3088)) return "dim:armada";
		if (id.getNamespace().equals("bm")) for (String k : PLACES.keySet()) if (k.startsWith("dim:") && id.getPath().contains(k.substring(4))) return k;
		var sm = level.structureManager();
		var in = sm.getAllStructuresAt(at);
		if (in.isEmpty()) return "";
		var reg = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
		for (var st : in.keySet()) {
			var k = reg.getKey(st);
			if (k != null && k.getNamespace().equals("bm") && PLACES.containsKey(k.getPath())) {
				var start = sm.getStructureAt(at, st);
				if (start != null && !start.getPieces().isEmpty() && start.getBoundingBox().inflatedBy(6).isInside(at)) return k.getPath();
			}
		}
		return "";
	}

	private static void place(ServerLevel level, ServerPlayer p, Seen s, List<Life.S> crew) {
		String at = where(level, p.blockPosition());
		if (at.equals(s.place)) {                                                                  // (3.5v: still here - they talk to each other about it, or another has a word)
			if (at.isEmpty() || Life.now - s.lastPlace < 500 || s.more <= 0 || !Chatter.quiet(p)) return;
			if (Life.chance(0.6) && Hearts.talk(p, group(at), at, crew)) { s.more--; s.lastPlace = Life.now + 1200; return; }
			Life.S t = Life.pick(crew.stream().filter(x -> x.lying == 0 && x.scene == null && Hearts.of(x.r.key) != null).toList());
			if (t != null && Life.chance(0.25) && Hearts.say(t, "p." + group(at), Chatter.Kind.IDLE)) { s.more--; s.lastPlace = Life.now + 1800; if (!Life.busy(t)) Life.gesture(t.f, "lookup", 36, -1); }
			return;
		}
		if (at.isEmpty()) { if (Life.now - s.lastPlace > 600) s.place = ""; return; }           // (a step outside isn't leaving)
		Map<String, String> m = PLACES.get(at);
		long day = level.getServer().overworld().getDefaultClockTime() / 24000L;
		List<Life.S> fresh = new ArrayList<>(), back = new ArrayList<>();
		for (Life.S st : crew) {
			Long was = Bonds.of(p.getUUID(), st.r.key).places.get(at);
			if (was == null) fresh.add(st); else if (was < day - 1) back.add(st);
		}
		Life.S t = speaker(m, fresh);
		boolean first = t != null;
		if (!first && !back.isEmpty() && Life.chance(0.5)) t = Life.pick(back);
		if (t == null) { s.place = at; s.lastPlace = Life.now; s.more = 3; note(p, crew, at, day); return; }
		if (!Chatter.open(p, Chatter.Kind.REACT)) return;                                          // (its turn will come: ask again)
		String own = line(m, t, true), theirs = Hearts.line(t.r.key, "p." + group(at));
		String say = first && own != null && (theirs == null || Life.chance(0.7)) ? own : theirs != null && (first || Life.chance(0.7)) ? theirs : first ? line(m, t, false) : again(t);
		if (say != null) say = say.replace("{you}", p.getName().getString());
		if (say == null || !Life.sayText(t, say, Chatter.Kind.REACT)) return;
		s.place = at; s.lastPlace = Life.now; s.more = 4;
		note(p, crew, at, day);
		boolean home = first && line(m, t, true) != null;
		for (Life.S st : crew) if (!Life.busy(st)) { st.lookId = st == t ? p.getId() : t.f.getId(); st.lookUntil = Life.now + 50; if (st != t && Life.chance(0.5)) Life.gesture(st.f, "lookup", 36, -1); }
		if (first) Life.face(t.f, t.r, "surprised", 50);
		if (!Life.busy(t)) Life.gesture(t.f, first ? "lookup" : "nod", 36, -1);
		if (home) Memory.gain(t, 2);                                                               // (you took it somewhere that matters to it)
	}

	/** the one line written for this follower and this very place */
	static String special(String at, String key) { Map<String, String> m = PLACES.get(at); return m == null ? null : m.get(key); }

	/** what kind of place it is (hearts_*.txt: p.<group>) */
	static String group(String at) {
		return switch (at) {
			case "black_market", "dim:gutter" -> "market";
			case "mothership", "red_mothership", "crash_site", "dim:armada" -> "ship";
			case "graveyard" -> "grave";
			case "p199_kingdom", "leo_fort", "tul_ship", "om_palace" -> "old";
			case "db_snow", "db_witch", "db_shark" -> "dread";
			case "dim:undercrown", "dim:hollow" -> "deep";
			case "p200_colossus_forge", "p200_ember_outpost", "ruins_nether" -> "nether";
			case "ruins_overworld", "ruins_end", "sword_shrine" -> "ruin";
			case "p2_brood", "p2_frost", "p2_tide", "p2_hex", "p2_keep" -> "dungeon";
			default -> "odd";
		};
	}

	/** 3.5v: Elites, Champions and Blood Moon things, a word now and then: ONE clock for all three (5 minutes), and 10 for each kind */
	private static final String[][] MOBS = { { "bm.champion", "champ" }, { "bm.elite", "elite" }, { "bm.blood", "blood" } };
	private static void mobs(ServerLevel level, ServerPlayer p, Seen s, List<Life.S> crew) {
		if (Life.now - s.lastMob < 6000 || Life.now - s.lastDread < 600) return;
		for (String[] k : MOBS) {
			if (Life.now - s.kinds.getOrDefault("m." + k[1], -100000) < 12000) continue;
			for (Entity x : Present.watched(k[0])) {
				if (x.level() != level || !x.isAlive() || x.distanceToSqr(p) > 14 * 14 || !p.hasLineOfSight(x)) continue;
				Life.S t = Life.pick(crew.stream().filter(c -> c.lying == 0 && Hearts.of(c.r.key) != null).toList());
				if (t == null || !Hearts.say(t, "m." + k[1], Chatter.Kind.REACT)) return;
				s.lastMob = Life.now; s.kinds.put("m." + k[1], Life.now);
				t.lookId = x.getId(); t.lookUntil = Life.now + 60;
				Life.face(t.f, t.r, "angry", 60);
				return;
			}
		}
	}

	/** Dread Nights: only the Gem of Chaos and the Stalker come out in them - so they're the two with something to do about it */
	static void night(ServerPlayer p) {
		if (Life.now % 1200 != 0 || !ChaosGem.isDreadNight(p.level().getServer())) return;
		for (var f : net.blackmarket.companion.body.Crew.mine(p, 32)) {
			var i = net.blackmarket.companion.body.Crew.info(f);
			boolean gem = i.key().equals("chaos");
			if (!gem && !i.key().equals("stalker") || !Life.chance(0.5)) continue;
			boolean hunted = !Present.watched("bm.stalker").isEmpty();
			String[] l = gem ? hunted ? new String[] { "(every needle in its crown turns to point at the same patch of dark)", "(it hums the hunter's own note back at it, slightly wrong. Something out there stops walking.)" }
				: new String[] { "(it's humming. It's never sounded so well rested.)", "(it has rearranged the dark a little. It's roomier now.)", "(it looks at the moon the way you'd look at somebody wearing your coat)" }
				: hunted ? new String[] { "(it lifts its head. One of its own is out there. It steps between you.)", "(a low sound, not for you. Somewhere in the dark, something answers, and thinks better of it.)" }
				: new String[] { "(it stands very still, with its hollow face turned to the red sky. It isn't afraid. It's remembering.)", "(it walks where the dark is thickest, so you needn't)" };
			Speech.say(f, i.key(), i.name(), i.color(), l[ThreadLocalRandom.current().nextInt(l.length)], p, Chatter.Kind.REACT);
			return;
		}
	}

	private static void note(ServerPlayer p, List<Life.S> crew, String at, long day) { if (Hearts.NAMES.containsKey(at) && crew.stream().anyMatch(s -> !Bonds.of(p.getUUID(), s.r.key).places.containsKey(at))) News.add(p.getUUID(), "place", at, "", crew.stream().map(s -> s.r.key).toList());
		for (Life.S st : crew) Bonds.of(p.getUUID(), st.r.key).places.put(at, day); }

	private static String again(Life.S st) {
		if ("gem".equals(st.r.key)) return ":)";
		if ("kw".equals(st.r.key)) return "We've been here. You were less sure of yourself.";
		if (st.r.animal()) return "(knows this place, and goes in first)";
		String[] l = { "Here again? All right. We know the way this time.", "I remember this place.", "Back again. It hasn't got any friendlier." };
		return l[ThreadLocalRandom.current().nextInt(l.length)];
	}

	// ------------------------------------------------------------------------------------------------ dread
	private static void dread(ServerLevel level, ServerPlayer p, Seen s, List<Life.S> crew) {
		for (var e : TAGS.entrySet()) {
			boolean stalk = e.getValue().equals("stalker");
			double r = stalk ? 20 : 16;
			Entity near = null;
			for (Entity x : Present.watched(e.getKey()))
				if (x.level() == level && x.isAlive() && x.distanceToSqr(p) < r * r && (near == null || x.distanceToSqr(p) < near.distanceToSqr(p))) near = x;
			if (near == null) continue;
			if (Life.now - s.kinds.getOrDefault(e.getValue(), -100000) < (stalk ? 1800 : 6000)) { s.kinds.computeIfPresent(e.getValue(), (k, v) -> stalk ? v : Math.max(v, Life.now - 5000)); continue; }
			if (!stalk && (Life.now - s.lastDread < 500 || !p.hasLineOfSight(near))) continue;
			Life.S t = speaker(DREAD.get(e.getValue()), crew);
			if (t == null) continue;
			Vec3 to = near.position().subtract(p.position()).normalize();
			boolean behind = p.getLookAngle().dot(to) < 0.2;
			if (!Life.sayText(t, line(DREAD.get(e.getValue()), t, false), stalk && behind ? Chatter.Kind.URGENT : Chatter.Kind.REACT)) continue;
			s.kinds.put(e.getValue(), Life.now); s.lastDread = Life.now;
			for (Life.S st : crew) {
				if (st.lying != 0) continue;
				st.lookId = near.getId(); st.lookUntil = Life.now + (stalk ? 120 : 60);
				Life.face(st.f, st.r, "angry", 60);
			}
			if (!Life.busy(t)) Life.gesture(t.f, "flinch", 14, near.getId());
			return;
		}
	}

	// ------------------------------------------------------------------------------------------------ lightning
	/** a bolt close by. True: it's been answered here */
	static boolean bolt(ServerPlayer p, List<Life.S> crew, LightningBolt b) {
		if (b.distanceToSqr(p) > 20 * 20) return false;
		Map<String, String> m = BOLT;
		Life.S t = speaker(m, crew);
		for (Life.S st : crew) {
			if (st.lying != 0) continue;
			st.lookId = b.getId(); st.lookUntil = Life.now + 20;
			if ("kw".equals(st.r.key)) {
				Life.face(st.f, st.r, "happy", 100);
				if (!Life.busy(st)) Life.gesture(st.f, "cheer", 40, -1);
				Life.particles(st.f, "minecraft:electric_spark", 30);
				Life.at(st.f, "playsound minecraft:block.beacon.power_select neutral @a[distance=..16] ~ ~ ~ 0.7 1.8");
				continue;
			}
			Life.face(st.f, st.r, "surprised", 50);
			if (Life.busy(st)) continue;
			Life.gesture(st.f, "flinch", 14, -1);
			if (st.r.animal() && Life.free(st)) { Life.begin(st, "come", 100); Life.go(st, p, 1.4, 1.1); }     // (to you, quickly)
		}
		if (t != null) Life.sayText(t, line(m, t, false), Chatter.Kind.REACT);
		Hearts.remember(p, "storm");
		return true;
	}

	private static final Map<String, String> BOLT = Map.ofEntries(
		Map.entry("kw", "It thinks I'm still in the scythe. It always comes to look."),
		Map.entry("emma", "That was RIGHT there! ...Is my hair standing up? It's standing up."),
		Map.entry("leo", "Too close. Keep off high ground."),
		Map.entry("celi", "One jellyfish, two jellyfish - okay, that was ZERO jellyfish!"),
		Map.entry("pearl", "WHOA! Okay! That one's above my price range!"),
		Map.entry("vexis", "That was four meters away. I would like it to be more meters."),
		Map.entry("tul", "I've ridden out worse on a wetter deck. Not much worse."),
		Map.entry("cecil", "That wasn't me! ...This time it really wasn't me!"),
		Map.entry("ashur", "Show-off."),
		Map.entry("omega", "The sky forgets itself. I shall have a word."),
		Map.entry("fishy", "Good heavens! My water's gone all tingly!"),
		Map.entry("kettle", "DO IT AGAIN!"),
		Map.entry("pearlq", "Well! Somebody up there is in a mood."),
		Map.entry("bloo", "Tree will burn. Tree will grow. Move."),
		Map.entry("glitch", "\"P0WER SURG3. 1 S4W TOMORR0W.\""),
		Map.entry("gem", "O_O"),
		Map.entry("bender", "(he is under you. He is somehow entirely under you.)"),
		Map.entry("henry", "(Henry is not frightened. Henry simply prefers to stand here now, behind your legs.)"),
		Map.entry("nia", "(one jingle, and Nia is gone from where she was to where you are)"),
		Map.entry("gdoodle", "(she honks back at the sky, louder)"),
		Map.entry("*", "That was close! Are you all right?"),
		Map.entry("~", "(jumps, and comes to stand against your legs)"), Map.entry("emerson", "Everybody in. Now. I'll come last."), Map.entry("axel", "WHOA! It hit the TREE! Is the tree okay?!"), Map.entry("gameboy", "WARNING! CAMERA FLASH FROM SKY!"), Map.entry("aristo", "That was aimed at ME. I'm the tallest. It's the hair."), Map.entry("axiom", "STRIKE DISTANCE: TOO SMALL. STAND AWAY FROM ME. I AM THE POLE."), Map.entry("patch", "It CRACKED! Right THERE! I heard it go!"), Map.entry("vivi", "Nobody's insured for THAT!"), Map.entry("allie", "It's my SIGNAL! ...It hit a tree! It's a VERY strong signal!"), Map.entry("steve", "close one"));

	// ------------------------------------------------------------------------------------------------ bosses (Moments)
	static boolean isBoss(LivingEntity e) {
		var tags = e.entityTags();
		if (tags.contains("bm.omcalm") || tags.contains("bm.npc")) return false;                  // (Omega, before he's challenged)
		for (String t : BOSS_TAGS.keySet()) if (tags.contains(t)) return true;
		return false;
	}

	private static Map<String, String> words(LivingEntity e) {
		for (var b : BOSS_TAGS.entrySet()) if (e.entityTags().contains(b.getKey())) return BOSSES.get(b.getValue());
		return null;
	}

	/** who has something of its own to say to this one (null: nobody, in particular) */
	static Life.S knows(LivingEntity boss, List<Life.S> crew) {
		Map<String, String> m = words(boss);
		List<Life.S> l = new ArrayList<>();
		if (m != null) for (Life.S st : crew) if (st.lying == 0 && (m.containsKey(st.r.key) || m.containsKey("*") && !st.r.animal() && !"gem".equals(st.r.key) && !"kw".equals(st.r.key))) l.add(st);
		List<Life.S> own = new ArrayList<>(l);
		own.removeIf(st -> !m.containsKey(st.r.key));
		return own.isEmpty() ? Life.pick(l) : Life.pick(own);
	}

	static String say(LivingEntity boss, Life.S st) { Map<String, String> m = words(boss); return m == null ? null : line(m, st, false); }

	static void init() { for (String t : TAGS.keySet()) Present.watch(t); Present.watch("bm.stalker", "bm.elite", "bm.champion", "bm.blood"); }

	static void stopping() { SEEN.clear(); }
}
