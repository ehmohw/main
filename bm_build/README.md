# Black Market — v3.4l (Java 26.4)

The Black Market now ships as **one complete pack, boss dungeons included** (the old "Phase 2 TEST" build is the main version). This README covers the market and the world; `README_PHASE2.md` covers the seven boss dungeons and the Hollow King's gear.

A data pack + resource pack. No mods required, and it works alongside Fabric.

## Install

**Single-player:** put `BlackMarket_DP.zip` in your world's `datapacks` folder. Then enable `BlackMarket_RP.zip` in Options → Resource Packs.

**Server (multiplayer):**
1. Put `BlackMarket_DP.zip` in `world/datapacks/`, then run `/reload` (or restart).
2. Host `BlackMarket_RP.zip` somewhere with a direct download link. In `server.properties`, set:
   ```
   resource-pack=<direct link>
   resource-pack-sha1=<sha1 from SHA1.txt>
   require-resource-pack=true
   ```

New structures only generate in **chunks that haven't been explored yet**. Fly out to fresh land, or use the admin commands below to place one for testing.

Without the resource pack, the tokens, keys, hats and rats show as missing textures. Everything still works.

## New in 3.4q: the Companion runs much of the pack, followers walk in, and fixes

- **The Companion runs much of the datapack's work, so the server does less.** Part placing, clicks, faces, the follow rules, honours, display cases, auras, pairs, Champion strikes and regalia, golden dolls' gifts and more are now worked out in the mod. A tick takes about half the time it did. Without the mod everything still works the old way; remove it and the world keeps running on the datapack.
- **Called followers walk in** (with the Companion): they appear on solid ground a few strides behind you and run to you, instead of popping up beside you.
- **Follower bodies hold together** (with the Companion): parts move with their follower every tick, so bodies no longer slide or trail while running.
- **Champion regalia stays exactly on its follower** while they walk (with the Companion it trailed a step behind).
- **The Hollow Gate is built of real blocks** (deepslate and crying obsidian). Breaking it drops the gate and its emblems.
- **Followers called in a costume wear it again** (Leo, Democratus, Celi, Apophiss and Tullius came out in their plain look).
- **Calling a follower right after sending another home** no longer makes the new one vanish.
- **Emma's Ethereal strike never targets Wilfrey.**
- **Signature leaps land on their target** (Bloo's pounce was cut short mid-air).
- **Undercrown waves are their full size** (they were capped at 12 foes), **a Dread wave stays put** when you step out of its room, and the last stragglers of a wave are always cleared.
- **Mobs the pack summons** (Leo's drowned and others) no longer roll random diamond gear.
- **A world opens even with both the pack and the mod removed.** Invisible hosts show as their plain mob within a minute, and followers go home when the server stops.

## New in 3.4l: Ava's Tide Conch, forms off with powers kept, and a batch of fixes

- **The Tide Conch: Queen Ava's Honours anywhere.** Bring your Ava, Emma and Queen Pearl home to the Underwater Kingdom together, and Ava gives you her conch. Use it anywhere to open her Honours for any follower you've met, whether they're out or not, at the Font's usual prices. Lost it? The Font gives you another.
- **Hide a form, keep its powers.** Every follower with an Ethereal or Wraithfire form can now hide it and still keep everything it gives. Emma, the Guardian of the Cosmos, the Lightbringer and the elemental followers have it in their menus; Cecil, KillerWatt and Apophiss have a new row in their wardrobes.
- **Followers called while the group is on Hold hold too**, instead of wandering after you.
- **The Partner Wheel's "full house" card works:** choosing who goes home sends them and brings the new follower.
- **Followers fetching items:** a switch on the Your Settings page (it was only under Follower Life).
- **Xenite from the Dreadnought's guards:** about one shard a guard now, down from about three. Looting never changed it; the guards' own drops were too generous.
- **The mothership's pilot can see out:** the cockpit walls facing the pilot are gone; from outside it looks the same.
- **Follower models stay together while following** (Leo's limbs, Bender's legs, bodies sliding after Hold and Follow).
- **Champion regalia** goes with its follower, never left behind when they die.
- **Emma** rebuilds her body if it falls apart while she's alive, and comes back on her own if her first return fails. Flying with her, looking up or down only climbs or dives while you hold forward.
- **Poplar logs** are in the heist crate and count for the Wood Box. Headsman's Grief fells poplars.
- **Followers in Aggressive mode never attack player-named mobs**, and passive armour damage (the final boss's set and its holy version) spares them. Only player-named mobs; the pack's own named mobs are fair game.
- **The final boss's boots and their holy version step up a full block**, like the Triforce set. Boots you already have get it too.

## New in 3.4k: hands off your own followers, the wheel's menus fixed

- **Your own followers don't take your blows.** Emma could be hurt by her owner (her body is a cat, which the game doesn't protect the way it does a wolf), and in Neutral mode your other followers then went after her. A punch on your own follower now does nothing.
- **Menus opened from the Partner Wheel work again.** Since 3.4h, a follower's own menu opened from the wheel had every button refused, so Emma's Settings, and her Wraithfire form, couldn't be reached. Fixed; V still just calls your partner.

## New in 3.4j: Emma's slim outfits, the Gem's twirl

- **Emma's arms stay outside her chest in the Flower Top and the Cozy Sweater.** Her dress's puffy bodice hid where her clasped arms crossed her body; the slimmer tops didn't. In those two outfits her shoulders sit a pixel wider and her hands rest loosely together. Her dress and other forms are unchanged.
- **The Gem of Creativity's wings no longer swing through it when it twirls.** The twirl now goes all the way round in quick steps, and its plain happy pose is a small turn on its toes.

## New in 3.4i: framed followers stay put, V just calls

- **Framed followers can't be hurt.** A follower that came out of an item frame never faints, and nothing appears in chat. If one wanders too far from its frame it vanishes and is back beside the frame a moment later, with no cooldown. Taking the item out (or breaking the frame) still sends it away.
- **V on the Partner Wheel just calls.** Releasing V over a partner calls them (or sends them home) without opening a menu. Tapping V still opens the Partners page, and right-clicking a partner still opens their own menu.

## New in 3.4h: statues and a rounder bubble

- **Followers on armor stands skip their entrance and exit.** Placing one on a stand, or taking it down, no longer plays the arrival or going-home moment (no particles, sounds or chat): it simply appears or vanishes.
- **Bones's giant bubble stays round.** Its wobble used to squash it into a big flat disc.
- A full sweep of every follower's idles, walking and poses turned up nothing else.

## New in 3.4g: steadier followers

- **No more walking jitter.** Followers' models no longer shudder or dip into the floor as they walk. The model is drawn
  right on its follower, instead of being nudged a tick ahead on some frames and not others.
- **A head turn first, then the body.** A follower standing near you turns just its head to look at you. Its body only
  turns once you've moved well round it (or when it walks off), and then smoothly.
- **Gentler motion.** Leaning into turns, breathing and the swing of capes, tails and wings are all much softer, so
  followers no longer look squishy or fling their parts about when they turn.
- **Heads keep up when sitting.** When a follower sits and turns to face you, its head turns with its body instead of
  trailing half a second behind.
- **The Gem of Creativity's face is always visible.** Its face no longer turns edge-on into the gem to "look" at you.
- **Followers on armor stands are statues.** A follower on a stand settles into its pose (standing or sitting, a new
  look, form or size) and then holds perfectly still. Sneak + right-click still turns it slowly round if you want.

## New in 3.4f: room to perform, and talking mouths

- **Scenes give everyone their own spot.** Before a scene starts, each character in it walks to a spot of their own:
  a shallow arc across your view, facing you, at least 3 blocks away. The one leading the scene stands in the middle,
  and bigger characters get wider gaps. Once everyone is on their spot, they turn half towards each other and half
  towards you, and the scene begins. No more huddles where nobody can see who's talking. (If someone can't reach their
  spot, say in a narrow corridor, the scene plays anyway as long as they're close.)
- **Emma, Celi and Leo move their mouths when they talk.** Each has a new open-mouthed face. While one of them is
  speaking, the mouth opens and shuts in syllables, in time with the speech bubble typing out. Actions in brackets
  aren't spoken, so the mouth stays still for those. A face a scene or a mood is showing (a smirk, a wince, a blink)
  is left alone. Cecil is only glowing eyes, so his face doesn't change.
- (Needs the Companion mod: both features run in it.)

## New in 3.4e: thirty new scenes, and the Keeper of Bonds comes alive

Still Minecraft Java 26.4; a drop-in update over 3.4d. Everything here needs the Companion mod.

**The Keeper of Bonds** is now part of follower life, and she's a she now (she was "it" before):
- **Idle:** her two rings of motes tip and settle, her six wings breathe open and shut, and the loom at her heart sways.
  Now and then she works an unseen loom, or spreads her wings wide in a shower of light.
- **Lines:** her own lines for weather, gifts, petting, fights and more. She loves string and hates shears.
- **Scenes:**
  - She ties a thread of light between you and another follower.
  - She double-knots two followers together.
  - She counts the motes and finds someone's.
  - She ties Bender a little bow.
  - She talks stories with Mr. Capshun.
  - She tells Emma which mote is hers.

**Scenes are rarer now, so each one feels special.** A scene starts at most once every 15 to 30 minutes (chosen at random
each time), and only while you've been standing around for a while. The chatter setting still scales it: quiet is 30 to
60 minutes, lots is 7.5 to 15.

**New scenes:**
- **Props:**
  - Cecil conjures someone's own doll and appraises it.
  - Tullius flips his coin: heads he wins, tails you lose.
  - Pistachio lifts the cloche on a cake, and the Chef is outraged. Or he lifts it on a tiny Chef doll.
- **Rewind gone wrong:** the Glitch rewinds someone. They walk backwards and say their line backwards.
- **Fire and ice, again:** Leo ends up between Ashur and Celi, half singed and half frosted.
- **On cushions:**
  - **Musical cushions:** three followers and only two free cushions. The one left standing sulks.
  - **Story time:** Cecil tells Kettle a grim story. With the Gem of Creativity instead, it sketches the ghost. With Mr.
    Capshun instead, he "corrects" the story.
  - **Nap pile:** Henry, Nia and Bloo pile onto the cushions, or onto each other.
- **Quick ones:**
  - The Golden Doodle steals Leo's trident, or Tullius's coin mid-flip, and gets chased.
  - Fishy and Bones have a staring contest.
  - Dennis measures Democratus for a suit of gold.
  - Omega and the Dread Sovereign trade threats until somebody coughs.
  - The Neighbor sings Henry or Nia to sleep (at night).
- **Trios:**
  - The old team again: Emma teases Leo and Celi.
  - KillerWatt tries possessing Emma and Apophiss at once.
  - The Lightbringer breaks up Leo and Tullius.
- **The everyone-partners:**
  - Bender brings every follower a stick sized to them: a twig for Nia, a log for Bloo.
  - Mr. Capshun interviews every follower, and each answers in its own words.

## New in 3.4d: Cecil sits too

Still Minecraft Java 26.4; a drop-in update over 3.4c. With the Companion mod, Cecil was treated as a floater (he has a
robe down to the floor, not legs). He isn't one: he now takes cushions and seats like the others, sits without sinking
into the floor, and no longer bobs up and down as if hovering.

## New in 3.4c: followers sit on cushions

Still Minecraft Java 26.4; a drop-in update over 3.4b. With the Companion mod, 26.3's cushions are seats for your
followers too. On a cushion a follower really sits: it rides the cushion, in its own seated pose.

- **You sit, they join you.** Sit down on a cushion, and after a moment the followers with you each take a free cushion
  nearby (never yours, never the same one). Get up and walk off, and they get up and come along.
- **Taking a seat.** When you stand around for a while, a follower looking for somewhere to sit picks a free cushion
  before a stair or a slab.
- **Told to sit by a cushion.** Sneak + right-click a follower to sit it down (as always): right beside a free cushion,
  it sits on the cushion instead. A right-click stands it up and off it.
- The ones that float or slither and don't sit (Cecil, Pistachio, the Glitch, the Gem, Bones, Apophiss and Omega) leave the
  cushions alone, and Emma won't sit while she's
  carrying you.

## New in 3.4b: new scenes, and the Gem joins in

Still Minecraft Java 26.4; a drop-in update over 3.4a. With the Companion mod, nine new scenes, and the Gem of Creativity
comes to life too (29 followers):

- **Emma and Bender play.** Bender drops into a play bow, Emma pounces, and they chase each other round.
- **Emma and Leo train.** Leo lunges, Emma blocks; they trade a few lines.
- **Trident fetch.** Leo throws his trident (it really leaves his hand and flies), Bender runs it down and carries it
  back in his jaws, and Leo catches it.
- **The Gem's sketches.** The Gem of Creativity draws little animated sketches in the air: a duck that waddles, then flies
  off (for Kettle), a tiny Mr. Capshun (he narrates it), and a butterfly that turns into a crown (for Emma).
- **Democratus' power.** He closes his fist; his eye glows and his staff crackles.
- **KillerWatt tries to possess someone.** He dives into Emma or Apophiss and vanishes into them; they shiver, and
  then slap him (Emma) or swat him (Apophiss) back out, and he's thrown clear.
- **Tullius "accidentally" aims at Leo.** For a long, awkward moment.
- **Leo blushes when Celi eyes him.** He has a new blush face.
- **The hug, polished.** Emma's hug of Cecil is now one of the scenes. She runs to him, he says no, she hugs him anyway
  (the pack's own side hug), and he blushes and gives in ("Tell no one." "I'm telling EVERYONE."). With the mod, its
  lines are in bubbles instead of chat. Without the mod, the hug is as it was.

## New in 3.4a: follower life (with the Companion mod)

Still Minecraft Java 26.4; a drop-in update over 3.3c. With the Companion mod on both the server and your client, 28
followers come to life: Emma, Celi, Leo, Cecil, KillerWatt, Democratus, Apophiss, Tullius, Omega, Fishy, Dennis, Pistachio,
Ashur, the Chef, the Neighbor, Ava, the Pearl Queen, Bloo, Bender, Bones, Mr. Capshun, Kettle, Henry, Nia, the Lightbringer,
the Dread Sovereign, the Glitch and the Golden Doodle. Without the mod, everything is as it was.

- **They look at things.** Their heads turn to you when you're close, to whoever they're talking to, and to whatever
  they're reacting to. Their eyes follow.
- **Secondary motion.** Tails, ears, capes and hair swing and settle on springs. They breathe, lean into turns, and squash
  a little when they land.
- **Feet on the ground.** Followers no longer float a little above the floor, and they don't bob when running in.
- **Speech bubbles and voice blips.** Lines type out in a bubble over a follower's head, in its colour and with its name,
  and each character has a voice: a blip per letter for the talkers, one call per line for the animals (Bender, Henry,
  Nia, Bones, the Golden Doodle). Bubbles stack when several followers talk at once, dim behind walls and fade with distance.
  **Each one can be turned off on its own** (see Settings below). A player without the mod sees the lines in chat
  ("Bender: ...").
- **They react to the world.** Thunder, rain (some love it, some hate it), the cold, a jukebox (they dance), you getting
  hurt or nearly dying, a big kill, you going to bed and the morning after, and following you through a portal.
- **Idle life.** Stand still a while and they wander, sit on a nearby stair or slab, nap in the sun, and chat.
- **Duos and trios.** Followers who know each other play out little scenes when they're out together: Ava and Emma,
  the Pearl Queen and Ava, the royal family, the old team (Emma, Celi and Leo), Leo and Tullius's rivalry, Apophiss and
  Omega, Pistachio's palace, the Lightbringer and the Dread Sovereign at dawn and dusk, the Glitch rewinding Mr. Capshun,
  zoomies with Bender, Henry and Nia, and about thirty more. Bender, Mr. Capshun, Henry and Nia have a scene with everyone:
  Bender greets them, Mr. Capshun narrates them, Henry sits on their legs, and Nia climbs up and sits on them.
- **Petting and gifts.** Sneak + right-click a follower with an empty hand to pet it. Sneak + right-click with an item to
  offer it: each character loves, likes or hates certain things (a bone for Bender), and won't take what it hates. Other
  items work as before (sneak + right-click still sits them down).
- **The emote ring.** Hold Shift on the Partner Wheel for Wave, Cheer, Dance, Sit and Come. Your followers answer.
- **Bond and memory.** Time together, pets, gifts and fights build a bond with each follower, from "New friends" up to
  "Kindred", and they say so when it grows. They remember the day you met (and mark anniversaries) and your favourite
  spot together.
- **Fetching.** A drop out of your reach (from a mob or a dig, never something you threw away) gets carried back to you
  in a follower's mouth or hands.
- **Pathing.** Followers come through portals after you rather than popping in later.

**Settings:** Your Settings › **Follower Life…**, saved on your computer. Speech bubbles on/off, voice blips on/off, lines
in chat (when bubbles are off / always / never), chatter (quiet / some / lots: how often they talk and play scenes on their
own), fetching on/off, and their movement on/off.

## New in 3.3c: bosses shrug off potion tricks, and mobs walk round cobwebs

Still Minecraft Java 26.4; a drop-in update over 3.3b. Two of 26.4's new lists, put to work.

- **Bosses shrug off potion tricks** (with the Companion mod). A Splash or Lingering Potion, or a tipped arrow, that would
  slow, weaken, poison, wither, float or freeze a boss now lasts **2 seconds at most** on it, and the thrower is told
  "It shrugs it off". This covers every boss with a bossbar: the seven boss dungeons, the Dread three, the Sovereign,
  Vexis, the Monstrosity, the vault guardians and the rest. Ordinary mobs take potions as always. The bosses' own fight
  mechanics and the market's ability items are left alone: only potions and tipped arrows are cut short. In a lingering
  cloud a boss stays affected while it stands in it, but each touch lasts 2 seconds.
  - 26.4's own "immune to" lists work per mob *type*, and the bosses are husks, drowned and vindicators like any others,
    so listing those types would have made every husk in the world immune. The pack keeps its own list instead,
    `#bm:boss_shrugs` (Slowness, Weakness, Poison, Wither, Levitation, Freezing). Edit it in a data pack to change which
    effects bosses shrug off. Without the mod nothing reads it, and fights are as before.
- **Mobs walk round cobwebs.** Cobwebs are on 26.4's "sticky" pathfinding list now (with honey), so walking mobs go
  round a web when there's a way, rather than straight into it. That means followers in crypts and dungeons no longer get
  stuck in the webs on their way to you. With the mod, followers go further round than other mobs.

## New in 3.3b: the Partner Wheel's key, and longer attack orders

Still Minecraft Java 26.4; a drop-in update over 3.3a (the same world, the same Fabric Loader and Fabric API).

- **The Partner Wheel opens with V.** 26.4's own **Quick Actions** key is also G, and it took the press first, so holding
  G opened the Party dialog and the wheel never came up. The wheel now defaults to **V**, and if yours was still on G it
  moves to V by itself the first time you join. Rebind it under Options → Controls → Black Market.
- **Attack orders reach farther.** The attack key and the wheel's Attack slot pick the mob under your crosshair up to about
  32 blocks away, not just within arm's reach. Your own pets are never picked.
- 26.4's new **Repeat Recipe/Trade** key is R. The Rat Pack's key is unbound by default, so they don't clash; if you bound
  the Pack to R yourself, pick another key for one of them.

## New in 3.3a: Java 26.4 (Deep Freeze)

The whole pack now runs on **Minecraft Java 26.4**. It needs 26.4: 26.3 won't load this version (keep 3.2t for a 26.3 world).

- **Pack formats:** the data pack is format 129 and the resource pack is format 104. Install them the same way as before.
- **Your world comes along:** open a 26.3 world in 26.4 with this pack, and everything you own carries over. 26.4 removed the
  "silent" sound that some ability items used. Older copies of those items still work, but they make a default sound
  until they're replaced. New copies from the market are silent again.
- **Merchants restock:** 26.4 throws away a villager's trade list if any trade names that sound. The market's own
  traders rebuild their lists the first time they load, so every shop is stocked as usual.
- **The Companion mod** (`BlackMarket_Companion-3.3a.jar`) is built for 26.4. It needs Fabric Loader 0.20.1 or newer
  and **Fabric API 0.169.3+26.4** or newer. Its screens (the Partner Wheel, the crew HUD, the bank, the Rat Pack and the
  menus) are rebuilt for 26.4's new menu drawing. 26.4 also rebuilt the trade screen, so the Banker's Card marks (the
  gold coin on a trade your bank can top up, and the "+N from your account" line) now follow the new scrolling trade
  list. Everything else works as in 3.2t.
- **The Cairn's ore:** the two glowing ore chunks on the Cairn's chest never showed. Their file names had capital
  letters, which the game skips. They're renamed and show now, and the build checks every file name from now on.
  A Cairn that's already out gets them the next time you call it.
- The snowball sparkle some effects use is drawn with 26.4's item particle; it looks the same.

## New in 3.2t: try on any look - framed followers, display-case figurines, and followers on armor stands

A **preview** for everyone: any outfit or form, even ones you haven't unlocked. Nothing is bought or unlocked, and your own
follower isn't changed.

- **A follower in an item frame:** right-click the frame (it used to sit them down) for their menu:
  - **Look ›** goes through every outfit in their wardrobe, the locked and hidden ones too, and **‹ Back a look** goes back.
    The button names the look they're wearing.
  - **Form ›** goes through their forms: Ethereal and Wraithfire for the gem-takers, the Gentry's chibi looks, Queen Ava's
    ghostly form, Queen Pearl's regal outfit, the Keeper's Sunlit hood, the Lightbringer's Herald and Ophanim, the
    Sovereign's Armored, Broken and True shapes, Vexis's three, the Mireling full-grown, the Golden Doodle's forms, the
    Ferro's copies, and the Doodle Mob's mobs.
  - **Size** switches the big ones (Apophiss, Omega, the Rat King, the Lightbringer) between full and companion size.
  - **Sit down / Stand up**, **Back into the frame / Out of the frame** (sneak + right-click still does this too), and
    **Their own look again**.
  - The frame keeps the choice: a framed follower who faints comes back wearing it. Taking the item out ends it.
- **A figurine in a display case:** punch the case (it used to swap the figurine for the item) for its menu: **Look ›**,
  **Form ›** (where their models have one), **Show the item instead**, and **Their own look again**. The case keeps the look
  while you swap between the item and the figurine; a new item in the case starts plain.
- **A follower on an armor stand:** hold a follower's summoning item and right-click a plain armor stand (visible, wearing
  and holding nothing). The item goes onto the stand, the stand turns invisible, and the follower stands on it at full size,
  holding still and unhurtable.
  - **Right-click:** sit down / stand up. **Sneak + right-click:** turn slowly round, or stop.
  - **Punch:** the stand's menu: **Look ›**, **Form ›** and **Size** (as in a frame), **Sit**, **Turn**, **Their own look
    again**, and **Take them down** (the item back in your hand, the stand a plain stand again).
  - Each stand is the follower's own "owner", so every stand, every frame and your own follower can wear a different look
    of the same follower at once, and changing one never changes another.
  - If the stand is destroyed, the item drops where it stood. Followers won't go on display where they won't come out (the
    market, dungeons).
  - While you hold a follower's item, plain stands near you take your right-click for this; put the item away and they're
    ordinary stands again.
- **A doll brings them back:** set a follower's doll down and right-click it holding the gift that follower loves. The
  gift is taken and their summoning item is yours again, as long as you've met them and their item isn't anywhere about you:
  not on your Partner Wheel, in your inventory, off hand, ender chest, or a bag or shulker box you carry. Otherwise the doll
  says why and keeps nothing. Each doll's tooltip names its gift. The Lightbringer keeps her own way back (her doll by a
  Golden Cross). The gifts:
  Emma: a cooked salmon, Cecil: an amethyst shard, Celi: blue ice, Leo: a nautilus shell, Democratus: a lightning rod,
  KillerWatt: a block of redstone, Apophiss: a soul lantern, Tullius: prismarine crystals, Zib: glowstone dust,
  Pearlman: a raw cod, Donado: a bone, Wilfrey: a lily of the valley, the Frog: a slimeball, Fishy: dried kelp, Dennis:
  an iron ingot, Pistachio: a pumpkin pie, King Omega: a soul torch, Ashur: magma cream, the Chef: a baked potato, the
  Neighbor: a note block, Queen Ava: a blue orchid, Queen Pearl: an ender pearl, Bloo: blaze powder, The Stalker: a
  spider eye, The Arachno-Lantern: a carved pumpkin, Bender: a snowball, Bones: a cooked cod, Mr. Capshun: a sheet of
  paper, Kettle: a feather, Rufus Gnaw: an emerald (his fee), Henry: a raw salmon, Nia: a bell, The Gem of Creativity: a
  diamond, Batty: glow berries, Eggbert: an egg, The Count: a clock, 8-Bit Cecil: an amethyst shard, 8-Bit Leo: a
  nautilus shell, 8-Bit Emma: a cooked salmon, The Sky Buddies: white wool (a cloud), The Doodle Mob: black dye (a
  crayon), The Eraser: pink dye, The Cursor: white dye, The Ink Blot: an ink sac, The Speech Bubble: a book and quill,
  The Pale Dryad: a brown mushroom, The Bound Sovereign: an iron chain, Vexis, the Unlinked: an eye of ender, The Mireling: a
  lily pad, The Keeper of Bonds: a lead, The Rat King: a gold ingot, The Glitch: redstone dust, The Cake: sugar, The
  Sapling: bone meal, The Spawner: a blaze rod, The Cairn: a honeycomb (amber), The Hollow Statue Knight: a shield, The
  Mimic: a chest, The Ferro: a compass, The Atomic Rex: a glow ink sac, Talus: a moss block, Trivyrn: a fire charge, The
  Golden Doodle: a golden carrot.
- **A fix to the new menus:** opening one forgets the last you opened, so a button always acts on the frame, case or stand
  you opened it from.
- **The Frog wears his looks again:** since he moved to his newer body, his recolours, gold skins and shiny skin didn't show
  on him (on your wheel or anywhere else). Every part of his body takes the look now, and his head keeps it when he blinks.
- **Emma doesn't dip as you set off:** in her Wraithfire (or Ethereal) Form, walking off from a standstill had her drop to the
  ground for a moment and fly straight back up. She stays in the air now, and only touches down to walk once she has been
  walking slowly beside you for half a second.
- **The display case's "Show the item instead"** says "The item itself. (Punch again for the figurine.)" again.
- **With the companion mod:**
  - **No host under a model.** A custom mob's invisible host could still be drawn under its model, as under the Gem of
    Creativity. Every invisible Black Market mob near you is now hidden.
  - **Any follower in a look** (the Gem's, for one) is now a full custom body again. That means hits landing on its model, and
    its wings and face keeping up as it spins. The mod only knew the shapes of each follower's plain models, not of their looks.

## New in 3.2s: a crew HUD you can move, and holds that never make a second copy

Again with the **companion mod**; without it, nothing changes.

- **Turn the crew HUD on or off, and put it where you like.** Open **Your Settings** (from the Black Market menu) and press
  **Crew HUD…**:
  - **Crew HUD: On / Off** turns it on or off.
  - **Drag the HUD** anywhere on the screen. It snaps to the edges and the middle, with guide lines to show where.
  - **Reset position** puts it back at the left.
  - With nobody out, it shows a sample crew so you can still place it.
  - Your choice is remembered, and the HUD keeps its place when you resize the window.
  - Two keys can do this too (unbound until you set them, under **Options → Controls → Black Market**): **Crew HUD**
    turns it on or off, and **Crew HUD settings** opens the same screen.
- **Hold no longer risks a duplicate follower.** Before, a follower held while you went far away could be left in a chunk
  that unloaded. The pack then saw them as "not out", and a call from the wheel or **Keep up** summoned a second one.
  Now:
  - **A post has a leash.** If you go more than 48 blocks from it (less on a server with a short view distance), the
    follower leaves the post to catch up with you, and tells you so. The same happens if you teleport, warp or use a pearl.
    If you change dimension, they stay behind and are handled by the safety net below.
  - **A held follower's chunk stays loaded** for as long as they hold, so they can't drop out of the world behind you.
  - **A safety net for the rest** (a dimension change, or a crash or restart while someone was holding). The follower keeps
    a mark, and when they load again the mod looks for a second copy of them that's yours. If it finds one, it removes the old copy. If
    not, it takes the mark off and brings them to you. Until then, nothing teleports them.

## New in 3.2r: your crew, with the companion mod

These need the **Black Market companion mod** (Fabric). Without it, the pack plays exactly as before. The new keys are under
**Options → Controls → Black Market**. Only the Partner Wheel has a key by default (**G**); bind the others as you like.

- **The Partner Wheel is now a real wheel.** Hold **G**:
  - **The outer ring** shows up to eight partners: your **favourites**, or the first eight if you haven't picked any.
    Mark a favourite with the **★** on their card on the Partners page.
  - Let go of the key (or click) over a partner to **call them**, or **send them home** if they're out. Right-click a
    partner to open **their own menu**.
  - **The inner ring** holds your four orders (below).
  - **A quick tap** of G opens the Partners page, as using the wheel item does.
  - The partners still need the Partner Wheel with you (or on your Rat Pack), just like the item. The wheel runs the
    Partners page's own buttons, so nothing about the item changes.
- **Orders for your followers.** Each is on the wheel's inner ring and on its own key:
  - **⚔ Attack:** your followers go after the mob you're looking at, for 20 seconds. It works in any battle mode. Wraithfire
    Emma marks it, just as your own blow would.
  - **■ Hold / Follow:** they stay where they stand and fight anything that comes near. Press it again to have them follow.
  - **↺ Regroup:** cancels holds and orders and brings everyone back to you. With the Partner Wheel, they use its recall.
  - **✦ Rally:** every follower nearby gets their signature move ready at once. It can be used every 30 seconds.
- **The crew HUD**, at the left of the screen, shows each follower near you on one line: their head, name, health, what they're
  doing (▶ following, ⏸ sitting, ■ holding, ⚔ fighting; red when it's your order), their battle mode (A/N/P) and
  their signature move (✦ gold when it's ready). Followers with a charge also get a charge bar, such as Emma's wraithfire.
  It hides while the wheel is open, and its own key turns it off (the setting is remembered). (3.2s: you can also move it.)
- **Followers' menus became proper screens:**
  - **Tabs** along the top: **Menu · ⚙ Settings · Wardrobe**. These are the pages' own buttons, moved out of the grid.
  - **A side panel** shows the follower **live in 3D**, exactly as they stand right now: their form, their outfit, sitting
    or not. They turn slowly, and you can drag them round. Below that are their health, charge, state, battle mode and
    signature move.
  - If they're not out, the panel shows their portrait instead.
- **Smarter pathing:** followers open wooden doors and swim instead of avoiding water. When stuck, they first try a new route and
  only teleport after about eight seconds. They never teleport off a Hold post.

## New in 3.2q: softer style colours

- **Emma's battle style colours are softer**, keeping the same hues: a dusky lavender for Guardian, a pale sea glass for
  Huntress and a muted cavalry blue for Tempest. This covers her armour, her aura and strike particles, and the style's
  name in her menu.

## New in 3.2p: Emma's menu, tidied, and a colour for each battle style

**Emma's menu, tidied.** Her menu had grown into a wall of a dozen buttons; it's now a short main page with sub-pages:

- **Her main page** shows a status line at the top (her buff and charge; in her Wraithfire Form, also the form, her style and
  her look) and only a few buttons: **✦ Buff ›**, **Wardrobe ›**, **Settings** and **Send her home**.
- **In her Wraithfire Form**, the form's own buttons sit on that page as well: **Wraithfire Form: on/off**, **Fly with me**,
  **⚔ Style ›** and **Look**.
- **Buff ›** opens a page with her five buffs, the one she's using ticked ✔. Pick one and you're back on her menu.
- **Style ›** opens her three battle styles in the same way, each with a line on how she fights.
- **Each battle style has its own colour:** Guardian is **purple**, Huntress **sea-glass green** and Tempest **cavalry blue**.
  Her **armour itself** takes the colour (her wings stay frosted soul-blue), and changes the moment you pick a style. You also see it in a ring and drift of light round her every second in her Wraithfire Form, in her strikes and their crescents,
  in a burst when you pick the style, and on its name in her menu.
- **Esc** (« Back) on a sub-page returns to her menu. On the main page it closes the menu, or returns to the Partners page if
  you came from there.
- A **›** after a button's name means it opens another page.

## New in 3.2o: Emma sits and walks in her Ethereal Form, Wraithfire Emma's looks, and a quieter cheer

**Which files do you need?** With the companion mod you need only `BlackMarket_Companion-3.2o.jar` and the **Fabric API** in
`mods` (it carries the datapack and the resource pack). The two zips are for a plain install without the mod.

- **Ethereal Emma sits:** right-click her empty-handed in her Ethereal Form and she sits down (wings and all), as she does in
  her everyday form; right-click again and she's back up, hovering.
- **Ethereal Emma walks:** when she touches down and follows you at a walking pace, she walks on the ground instead of
  gliding along in her hover pose. Moving fast, she still flies; she still lifts off to strike.
- **A quieter cheer:** Emma used to throw her hands up every time she buffed you (every 3 seconds). Now it's about one buff
  in ten, and her **Settings** page has a **Buff cheer** switch to turn it off altogether.
- **Wraithfire Emma's look:** her menu (sneak + use her ribbon) has a **Look** button: her Wraithfire armour, **her dress**
  (whatever her wardrobe has her in) or her **Ethereal** white. Only the look changes - she keeps her wings, still flies,
  fights and can carry you. It's your choice, so it stays when you call her again.
- **An Emma out of an item frame buffs nobody** (and lends Cecil no Harmony) - she's there to be looked at.

## New in 3.2n: battle modes, quiet followers, and a round of fixes

**Which files do you need?** With the companion mod you need only `BlackMarket_Companion-3.2n.jar` and the **Fabric API** in
`mods` (it carries the datapack and the resource pack). The two zips are for a plain install without the mod.

- **Battle modes for every follower.** On the Partners page (use your Partner Wheel), the **Battle** button cycles:
  **Aggressive** (as before: they attack every hostile mob in range), **Neutral** (they attack whatever you attack - any mob,
  passive or not, or another player - for 15 seconds after your hit), and **Passive** (they never attack). It's your setting
  and applies to every follower you have out.
- **Follower particles off.** The **Particles** button beside it turns off your followers' particles (their attacks', their
  moves', their arrivals and goodbyes). Each follower's own **Settings** page also has a **Particles** switch, to quiet just
  that one.
- **The Rat Pack:** the Partners tab is gone. Put your Partner Wheel on the Pack and use it from the Pocket (double-click it in
  the mod's Rat Pack screen): the Partners page opens. The Pack no longer pulls your wheel onto itself with auto-pack.
  Things on the Pack count as carried again - the Black Market key, the Handbook, Collectors.
- **The Armada:** its Vorn are much tougher (twice the health, harder blows, armour), they can't keep or pick up gear (no more
  floating crossbows or helmets), and the reactor rooms' reinforcements drop one shard at most, with no Looting bonus (and no more
  than six beam in at once).
- **Heists:** a follower sent home because the crew was full (the Gem of Creativity, for one) now takes its whole model with it.
- **Protected places** no longer flip you between Adventure and Survival where two of them meet (the chat spam of "Set game
  mode to Survival").
- **With the mod:** the bank screen no longer drops your frame rate. Custom followers are their own mobs: the wolf or cat
  underneath is never drawn and never heard, the mod runs their AI (follow, sit, fight by your battle mode), and you hit and
  pick them by their own model's hitbox. The hidden host stays only so the datapack (and a plain install without the mod)
  still knows where they are.

## New in 3.2m: followers arrive where you can see them, the Partner Wheel back on its own, and a round of fixes

**Which files do you need?** With the companion mod you need only `BlackMarket_Companion-3.2m.jar` and the **Fabric API** in
`mods` (it carries the datapack and the resource pack). The two zips are for a plain install without the mod.

- **Followers arrive in front of you**, about three blocks out (beside or behind you if that spot is blocked), standing on the
  floor - never on top of you, and never hanging in the air because you happened to look up or down while calling them.
- **The Partner Wheel is its own item again**, sold by the Fence beside the Rat Pack. Partners go on the wheel (a partner's item
  in your off hand, use the wheel); used alone it opens the Partners page. Put the wheel on your Rat Pack (wheel in the off hand,
  use the Pack) and the Pack takes partners and opens Partners too - without it, the Pack says so. If you already had partners,
  you're handed a Partner Wheel once; nobody is lost.
- **Weapons keep up**: Leo's trident, Celi's spear and Democratus's scythe stay in their hands through arrivals, faints,
  going home and idle fidgets.
- **Emma's wings** stay out through her fidgets in her Ethereal and Wraithfire forms; **her hair** now covers the sides and back
  of her head.
- **Kettle and Mr. Capshun** keep their creative-form hats while blinking (and with every other expression).
- **Creative forms can be switched off**: the Gem of Creativity's menu, "Creative forms: on / off" - your followers beside it
  keep their own look (the pair's gifts stay).
- **The Gallery** shows a follower you haven't met as a big "?" - nothing of them until you've met them.
- **The Gem's art skin**: the stray crown spike is gone, every face fits the front facet, and the hole in its back is closed.

## New in 3.2l: protected places that stay protected, a trick for every armour set, harder fights, and the characters' themes

**Which files do you need?** With the companion mod you need only `BlackMarket_Companion-3.2l.jar` and the **Fabric API** in
`mods`: the jar carries the datapack and the resource pack and puts the datapack in the world for you (an older copy already
in the world's `datapacks` folder is updated in place, so there's nothing to remove). The two zips are for a plain install without the mod (vanilla or Paper), where everything
below marked "with the mod" is left out.

- **Protected places stay protected (with the mod).** The datapack's Adventure switch only worked while you stood on a market's
  own floor, so walls could still come down. Now the ground itself is protected:
  - a Survival player can't break or place blocks or empty buckets there, even reaching in from just outside;
  - creeper and TNT blasts, mobs (ravagers, withers and the like), zombies at doors, endermen and fire can't damage it either;
  - item frames and paintings survive blasts and mobs.
  This covers markets, crypts, dungeons, the Underwater Kingdom, ships, the Undercrown, the Armada, the Loom Sanctuary, the
  Locker Hall, the Lounge and the Hollow Throne. Creative players (operators building) are left alone.
- **A trick for every fitting armour set (with the mod).** Each has a cooldown or a condition, and the pieces' tooltips name it:
  Shadowstep/Umbral **Ambush**, Juggernaut/Bastion **Shoulder Check**, Architect/Master Mason **Vein** mining,
  Tidecaller/Tidewarden/Leviathan **Undertow**, Crimson Revenant/Sanguine Lord **Blood Price**, Vampire Lord/Nosferatu
  **Mist Step**, Hero of Time/Fierce Deity **Spin Attack**, Lucky **Lucky Break**, Dawnbringer **Sunstrike**,
  Xenoplate/Bounty Hunter **Low Gravity** (and the Hunter's **Screw Attack**), Plumber **Ground Pound**, Eldritch **Void Skin**,
  Starforged **Star-shield**.
- **Followers fight together (with the mod).** A follower's signature move leaves the foe **open** (your next blow +35%); a
  pair **tag-teams** (the second blow +20%); a trio makes a **formation strike** when you all hit one foe.
- **The hard fights are harder (with the mod).** The Dread bosses, the Dread Sovereign and Vexis:
  - the Sovereign's Sweep hits its true arc, and its cover is a real line of sight;
  - weak points (a helm, a heart, an eye, a cockpit) take more, armour plate less;
  - blocks placed mid-fight crumble, ender pearls and chorus fruit are refused, and the boss answers cheese;
  - modded players see the hazards marked as they come;
  - bigger health pools, less healing and one totem per fight;
  - a well-timed shield parry turns the blow back, and mixed combos skip the hit delay.
- **The last four bosses die in style.** The Blood Moon Monstrosity's heart slows and stops; the Vorn Warlord is pulled up by a
  failing beam; the Abductor spirals down and crashes; the Overseer's core breaches.
- **The characters' themes.**
  - Democratus's and KillerWatt's fights have their own music, and a first win gives the record.
  - Emma sometimes hums her theme in the Underwater Kingdom when she's with you.
  - Place a jukebox by a follower who has a theme while the Neighbor is out, and he conducts their record into being.
  - Own Emma's, Democratus's and KillerWatt's records and the medley, *The Ethereal Gem*, comes to you.
- **The older followers fidget too** (Emma, Celi, Cecil, Leo and the rest), like the newer ones since 3.2k.

## New in 3.2k: followers come and go in their own way, and fidget while they wait

- **Every follower arrives, faints and goes home in its own way.** Called, sent home or knocked out, each one now plays a short moment of its own instead of just appearing or vanishing, with its own poses, particles and sound, and no two alike. A few of them:
  - **Zib** beams down in a light from above and beams back up; knocked out, his distress beacon calls him back.
  - **KillerWatt** arrives in a lightning strike, faints in a short circuit, and leaves as a bolt.
  - **Wilfrey** rises from the grave, crumbles to bone when he falls, and fades to ash going home.
  - **The Frog with Mustache and Donado** hop off their seat for the moment and back on after.
  - **Pearlman** can't be knocked out, so he only arrives and leaves.
  This covers all of them, the oldest (Emma, Celi, Cecil, Leo, Democratus, Apophiss, Tullius, Fishy, Omega, Ashur, the Chef, the Neighbor, Dennis and Pistachio) as well as the newest. While a moment plays, the follower can't be hurt and stays where it is; afterwards nothing is left behind.
- **Followers fidget while they wait.** A follower standing about by you now does something every half minute or so instead of only breathing on a loop:
  - it looks around and blinks, cocks its head at you, stretches, or glances up at the sky;
  - at night it's more likely to yawn, eyes heavy;
  - it has a move all its own, with its own particles and sound: Bloo shakes off water, Henry kneads and purrs, Queen Pearl twirls and winks, Bender sniffs and digs, the Glitch stutters and rewinds, the Mimic disguises itself as a chest, the Cairn's stones loosen and click back together, Talus beats his chest, and so on.
  Walk off and it comes after you at once, dropping the fidget. This covers 44 followers; the 8-Bit followers have the shared fidgets only, and the older followers listed above don't fidget yet.
- **Bloo's face takes his look's colours.** Every look but his own blue kept his blue face (very plain on his pink shiny). Now the fur of his face is recoloured with the rest of him, and his yellow eyes, nose and snarl stay as they are. **Bones** (his grey face on the orange shiny) and **Batty** (his navy face on the gold fur) are fixed the same way.

## New in 3.2j: heists without the alarm

- **Heists have no alarm any more.** It was a switch on the tries page (off unless you turned it on); now there is no switch at all, and every job runs quiet: no alarm, no patrols, no lockdown, no "Ghost" contract, and mistakes in the rooms just start you over. Every win gets the clean-getaway share the alarm used to pay. The bar shows your tries and the pot.
- **The Alarm Jammer is retired.** Goldtooth no longer sells it, and any you still carry are bought back for what they cost: 20 Gutter Coins each. The Smoke Bomb keeps its cloud of invisibility.
- **With the companion mod, a key opens the Rat Pack.** Controls › Black Market › "Open the Rat Pack" (unbound until you choose a key). It does what using the Pack does, so it works from anywhere in your inventory, not just your hand. Without the Pack on you, it says so.
- **With the companion mod, the trade screen shows your bank.** With your Banker's Card on you, a trader's screen shows your Rat Bank balance of the currencies its trades cost, and a small gold coin on each trade your pockets are short for but your bank covers. Hover the trade to see how much the bank puts in ("This trade: +25 Tokens from your account"). Without the card, the screen is as it always was.
- **With the companion mod, custom mobs have their own hitboxes.** A follower, a boss or a kaiju is drawn by its model, but without the mod you hit the plain box of the creature hidden inside it (and the click boxes laid over it): swing at a tail or a wing and nothing happens, swing at the air above a head and it lands. With the mod, the model is the hitbox: every part of it, turned and posed as you see it. Your crosshair, your blows, your right-clicks and your arrows (thrown things too) all land where the model is, and pass by where it isn't. A blow on a boss still goes through its relay boxes as before, now from wherever you strike it. Without the mod, the datapack's boxes work as they always have. (`/bmcompanion bodies` lists the custom mobs near you that have them.)
- **With the companion mod, custom mobs turn smoothly.** A big model used to cut the corner when it turned: its tail, wings and arms slid straight across to their new places, so the whole creature shrank for an instant and swelled back (very plain on bosses and kaiju). With the mod, the whole body swings round together, every part on its arc, and its hitbox moves with what you see.
- **With the companion mod, a Champion's regalia keeps up.** A Champion's medal and regalia used to copy their follower a tick late, so they trailed behind on the run (half a block, sometimes more) and slid back into place when the follower stopped. With the mod they're drawn on the follower's own head and body every frame, in step with every move and pose.
- **With the companion mod, the great wings are real wings on you.** The Seraph's Wings, the Dread Carapace, the Last Night and the First Light have 3D models, but those used to be displays chasing you a tick behind (so they were off unless you switched them on), and worn they were the flat elytra layer. With the mod everyone with it sees the real 3D wings as part of your own model: folded at rest, lifted when you sneak, spread wide when you glide or fall, settled while you ride, easing from one pose into the next. They never lag, and they hide when you're invisible, swimming or asleep. If you switched on the pack's own 3D wings, those stay as they are.
- **With the companion mod, KillerWatt's Tendrils are his tendrils.** Worn, they were a flat layer; with the mod they're KillerWatt's own two pairs of 3D tendrils, sized for you and rooted between your shoulder blades: swaying spread out, flared wide when you sneak, drawn in and coiled in RANGED, thrown out white-hot on a strike, swept back when you glide. Their Ethereal colours follow your look. Without the mod they're the flat layer, as ever.
- **With the companion mod, structures fit their ground.** The game sets each of the pack's structures down by one point, the ground (or sea floor) at one chunk's centre, whatever the land round it does: a fort could hang off a slope or stand in a lake, and an Underwater Kingdom could reach into the shallows. With the mod, the whole footprint is looked at first, and if it doesn't fit, the best-fitting spot a chunk or two away is used instead: dry, level ground for the ones on land; water all the way across for the Underwater Kingdom, the Tide shrine, the shark's den and the Ghost Ship. A kingdom that finds nowhere under water across its whole footprint isn't built there at all. Only newly explored land is affected; everything already built stays where it is, and without the mod the game places them as ever.
- **With the companion mod, floating labels are easier to read.** Names, prices, "Right-click" hints and the rest: a pale label with no backing and no shadow (lost against the sky or a lit wall before) gets a soft dark outline, like glow-ink signs, and a label that turns to face you no longer shrinks into a blur as you step back: within 32 blocks it grows (up to nearly twice its size) to stay readable. Labels fixed to walls keep their size. Without the mod, labels look as they always have.
- **With the companion mod, the Rat Pack has a search box.** Press `/` (or click the box) and type: everything on the Pack whose name matches shows at once, whatever its tab. Esc clears it.
- **With the companion mod, notes reach you inside the menus.** The bank and Rat Pack screens show the action-bar notes the pack sends (a savings tip, "not enough Tokens") along their bottom edge, so you no longer have to close the screen to read them.

## New in 3.2i: savings that can't run away, and the companion mod's new menus

- **Savings accounts pay differently now.** They used to pay every in-game day, in every currency, and catch up a week of days you were away - so on a server that runs all day, a full account turned into a stream of Tokens, Medallions and Trophies from nothing. Now:
  - savings pay **in Tokens and Lucky Tokens only** - the currencies the Exchange can't turn into Tokens; your others are still kept safe, but don't grow;
  - once for every **hour you play** - your own time online, not the server's clock - and time away pays nothing;
  - on the **least you kept in the bank all that hour**: money put in just before payday, or passed to another account, earns nothing;
  - **1 for every 100 kept: never more than 10 Tokens and 3 Lucky Tokens an hour** - past 1,000 Tokens, keeping more earns nothing more.
  The savings page shows how long until the next payout and what it will be paid on. Accounts already open carry on under the new rules.
- **Honours cost fewer Royal Pearls.** Rank I is now **3** pearls (was 8) and a tribute; rank II **10** (was 16) and 1 Dread Token; rank III **24** (was 28) with its 3 Dread Tokens, signature treasure and Elemental Gem as before - 37 pearls a follower instead of 52. Ranks already bought are kept.
- **Every heist won pays Royal Pearls**, to each of the crew: 1 at Tiers I-II, 2 at III-IV, 3 at Tier V, whatever haul you picked. Honouring your followers now comes from playing, not only from the daily tribute.
- **The optional auction interest** (`/function bm:admin/bank_interest_on`) pays the same way: 1 Token per 100 held, at most 10 each Dark Auction (it had no cap at all).
- **With the companion mod, the banks are one screen.** The Rat Bank and the Gutter Bank list every currency by name with your balance; pick one, then say **how many** - type any number, use - and +, or 1 / 10 / 64 / All - and the two buttons say exactly what they'll do ("Deposit 250", "Take out 250"), greyed out when they can't. If what you take won't fit in your pockets, it says so first. Enter takes out, Shift+Enter deposits. (Without the mod, the bank's own pages are unchanged.)
- **With the companion mod, the Rat Pack is one screen**: every part of the Pack as a tab, the things on it as their real items. Pick one to see what it does and press its buttons (Use, Switch on, Take back); click anything in your inventory to put it on. Charms say **Rest it** / **Make it active**; double-click uses, right-click takes back.
- **With the companion mod, trades can come out of your Rat Bank account.** With your Banker's Card on you (or at the Teller's counter), picking a trade that costs a bank currency you're short of - Tokens, Lucky Tokens, Medallions and the rest - takes just the shortfall out of your account and into the trade. Only what fits in your pockets is taken, and if you close the trade without buying, it stays in your pockets. Without the card nothing is touched. (Without the mod, you take the currency out first, as ever.)

## New in 3.2h: the Gem of Creativity's art skin, and the companion mod

- **The Gem of Creativity wears your drawing now.** Its new default look comes from the story art: each side painted its own colour (cyan, lavender, pink, crimson, red, gold, yellow-green, green) with wet paint dripping and a few sparkles, the rainbow swirl on its table with its notes drifting in it, a silver edge on every facet, a crown of pale glass shards, long glassy wings in aqua and blush, and a ring of confetti cubes over its crown. Its faces are its emoticons, as ever.
- **Its shiny and its forms in the new shape.** Its shiny is smooth black and pearl, with the gold in its edge light, crown shards and confetti. With "Art skin over forms" on, its Ethereal Form keeps the new shape in the five gems' colours (ruby, topaz, emerald, sapphire, amethyst) with gem-glass wings, and its Wraithfire Form becomes calm, cool dark glass with soul-blue glass wings. The wardrobe's looks recolour the art skin too.
- **Its colours swirl round it,** as the plain gem's do: each painted side slowly passes its colour on to the next, and the colour wheel on its table turns.
- **It glows by its own light.** The Gem (every look and form) is now as bright in the dark as at noon, and every second two faint motes of light drift off it, each second the next colour of the rainbow.
- **Two switches on its ⚙ Settings page** (yours alone, as its owner):
  - **Art skin: on / off.** Off is the plain gem it always was.
  - **Art skin over forms: on / off** (off unless you turn it on). With it on, the Gem keeps the art skin in its Ethereal and Wraithfire Forms too. The forms' powers stay exactly the same; only the look changes.
- **A full house asks instead of refusing.** With three followers out (the Keeper of Bonds never counts), calling a fourth used to say "Send one home first" and stop. Now a card opens: a "Send <them> home" button for each of the three out. Press one and they go home, the one you called comes, and you're back on its own menu. "Never mind" (or Esc) sends nobody home and takes you back to the menu of the one you called. This is the datapack, so it works with or without the mod.
- **The Black Market Companion mod (Fabric 26.3)** is one jar that carries both the datapack and the resource pack.
  - **The world keeps its own copy.** On every start, the mod makes sure the world's `datapacks` folder has the Black Market datapack, putting one in or updating an older one in place (under the same file name, so it stays enabled). On a dedicated server this happens before the world loads, so the first start just works. A newer copy you put there yourself is left alone.
  - **Removing the mod never touches your world.** The datapack it put in the world stays, and the world runs exactly as a plain datapack install. This was tested on a real Fabric server: a fresh world, the mod removed, an older copy updated, a newer copy kept.
  - **Players with the mod** get the resource pack built in, switched on by default.
  - The separate datapack and resource pack zips are still in every release.
  - **Installing it:** on a Fabric 26.3 server (Fabric Loader 0.20.1 or newer), put `BlackMarket_Companion-3.2h.jar` and the **Fabric API** mod (0.168.0+26.3 or newer) in the `mods` folder, then start the server. Players who want the built-in resource pack can put the same two jars in their own Fabric client's `mods` folder; players without the mod can still join.
  - **From Paper:** Fabric expects the Nether and the End inside the world folder, where Paper keeps them in `world_nether` and `world_the_end`. A migration script that copies (never moves) them into place is coming next. Until then, try Fabric on a copy of your world.

## New in 3.2g: the characters sound like themselves

Their lines now follow the voices set out in the story document and the companion guide. Nothing about the story, the bosses or who lives changed: only what people say.

- **Emma** (sixteen when this was written; twenty-one since 3.7o) is sweet with a temper, playful, polite with strangers ("If you don't mind me asking..."), rambling when she's excited, and fond of exact numbers. She calls Bender "Bendy Boo" and sings "Fender Bender, dog defender". She calls her mother "Mother", not "Mama".
- **Leo** is a Royal Guard, not a storybook knight: short, plain lines, mostly under eight words ("Left.", "Not this time.", "Heck. We actually held."). "Ho there, traveller", "For honour!" and "my liege" are gone. At the palace he no longer claims to have carried Emma out: he was at the outer gate that night, and got there too late.
- **Cecil** sounds like a casual grouch ("Yeah, I mind. Okay, bye now."). He and Democratus are the same age, and Cecil is the one who stopped him, not the one who helped him.
- **Apophiss** is dry, never a cartoon villain: no "Hsss-hss-hss!" or "KNEEL!". After the truce he is plain and honest ("I did. It was a very good shield. ...I am sorry, guardsman."). He knows he made KillerWatt.
- **Pearlman** speaks for himself now ("I", never "Pearlman is honoured"), in his brash hawker's voice. He asks about the fine print.
- **Queen Pearl** is the sailor she grew up as: she calls everyone "love", and she's trying not to swear. **Queen Ava** forgives, and keeps the doors open. Pearl is the one who found Bender, and Ava remembers it.
- **Tullius is the Drowned Knight**, as the elves call him: the Royal Guard who deserted centuries ago rather than burn what people remembered, kept alive in the ice. He is no longer Ava's guard captain. His boss bar, title card, achievement, doll, music and Mr. Capshun's ballad all use the new name, and the log on his ghost ship tells his real story.
- **Mr. Capshun** narrates in the present tense, and doesn't know he's in a story: no chapters, readers or spoilers. Sometimes he still sounds like the little girl he was made from ("And the brave girl climbs the BIG rock, and the crowd goes wild!").
- **The Gem of Creativity** still never speaks. Its faces are now its canon emoticons only (;-; ToT >_< uwu XD :P :v >.> :/ and the rest), and "lol", its signature, has joined them.
- **Pistachio** calls Cecil "sir", and no longer counts the years he can't remember. **King Omega** is regal and dry ("I am Omega, king of Omega Palace, on Omega Island. Quite redundant, I know."). **Bloo** is slow to speak and never threatening. **Fishy** has words, and offers sugar. **KillerWatt** stays cold, even with the cats.
- Spelling in dialogue is American, as in the books (color, favorite, armor).
- Renamed pairs: Leo and Bender are now "Guard Dog"; Ava and Tullius are "The Queen's Knight".

## New in 3.2f: the guides' eyes, and the monument's dolls fixed

- **The Suitcase and the Little Handbook have their eyes again.** Their eyes are a separate plate laid just in front of the face. While building the resource pack, the pass that stops faces flickering against each other moved the face plate forward, past the eyes, which then sat hidden behind it. The pass now carries any plate stacked in front of a face it moves (eyes, a mouth, a marking) along with it, so the layering stays as drawn. When two plates are the same size, the one already in front stays in front. The Wisp and the Butterfly have no eyes by design.
- **The Fifty's dolls look right.**
  - **Nia, Henry and Bender** have their heads back on. A doll's head is grown big for the chibi look, but it was grown from a point on the body's centre line. A four-legged follower's head sits well forward of that, so it drifted away from the body. Each head now grows from its own neck.
  - **Neighbor has his face back.** A face plate lies a hair in front of the head it's painted on. Shrunk down to doll size, that hair was lost and the face sank behind the head. Face and eye plates are now set slightly proud of what they're painted on.
  - The same dolls are the ones Cecil sells and the ones in display cases, so those are fixed too.
- **Behind the scenes:** every one of the 63 dolls in the pack was rendered front and side, as the monument places them, and checked.

## New in 3.2e: form items always come back, and Nullify stops shaking the screen

- **Fixed: handing a follower the other form item could lose the one it held.** Give a Wraithfire Heart to a follower holding an Ethereal Gem (or the other way round), and it handed the old item back *before* taking the new one from your hand. With a full inventory there was no room, so the old item dropped at your feet with no message. Now the new item leaves your hand first, and the old one goes into the slot it leaves. This was wrong for every follower with both forms: the Gem of Creativity, Bender, Mr. Capshun, Celi, Democratus, Donado, the Eraser, the Keeper of Bonds, the Arachno-Lantern, Leo, the Bound Sovereign, Pearlman and Apophiss. Each one now tells you it gave the item back.
- **Nullify no longer jerks your view in and out.** It strips every blessing, and Speed is the one that changes your field of view. A follower or gear that re-grants Speed every second made the screen zoom in and out all through a boss fight. Now Speed is left on and its boost cancelled, so you walk at normal speed and the view holds still. Strength, Regeneration and every other blessing are still stripped.
- **Behind the scenes:**
  - The Gem (t296), Pearlman (t352) and Apophiss (t159) tests hand over the Wraithfire Heart with every other inventory slot full.
  - A build scan confirms no follower's hand-over gives back before taking.
  - New test t416 Nullifies the player while Speed is re-granted every second: Speed never drops off and walking speed holds at normal.
  - t296 and t352 look for the form switch on ⚙ Settings, where it moved in 3.0i.

## New in 3.2d: keys and materials can't get stuck on the Rat Pack any more

- **Keys and materials are kept as a number.** That covers the Keyring, plus everything on Relics › Materials: Heartstones, Fallen Stars, the hearts and stars, Power Cells, the nine elemental gems, Tide Scales, the six Essences and the skiff parts. Taking them back makes fresh items from the current version, as many as the row counts. The copy saved on the Pack is never read, so no future update can trap them again. Whatever was already on your Pack is counted, so you get the full stack back.
- **Fixed: "That one wouldn't come off" for Heartstones, elemental gems and Rings of Ten Burrows saved by a much older version.** Those were saved in an item format the current game can no longer read, so the hand-back got nothing back and refused. For everything that still keeps its own copy (weapons, armour, rings, tools), a copy that can't be read is now rebuilt from the item itself, keeping its count and its own data. A Ring of Ten Burrows keeps its number, and so its burrows.
- **Weapons and armour are unchanged:** they still keep their exact copy, so enchantments, wear and trims come back as they were.
- **Behind the scenes:** t415 now plays all of this as a regular player: a Heartstone under an old ID, a stack of 3 Heartstones and of 4 Fire Gems saved in the old format, a Rime Key whose saved copy is pure junk (2 fresh keys come back), and an old-format Ring of Ten Burrows 2 that comes back with its number.

## New in 3.2c: relics and keys from older versions come off the Rat Pack again

- **Fixed: "That one wouldn't come off" for everything an older version put on your Rat Pack.** When the Pack hands an item back, it checks that the item really reached you before letting go of its copy. That check also required the item to carry the row's own internal ID, and items stored by an older version can carry an older one. So after updating, those relics and keys were refused every time and stayed on the Pack. The check now accepts whatever is actually stored, so they come off as normal. Nothing was lost: they were safe on the Pack the whole time.
- **Behind the scenes:** a new test (t415) puts a Heartstone on the Pack under an old ID, as an older world would have it, and takes it back as a regular player through Relics › Materials: it comes off into the pockets and its row goes.

## New in 3.2b: Admiral Vexis's warframe goes down fighting

- **The broken warframe no longer kneels wherever it happened to stop.** When its first health pool runs out, the warframe reels and limps off to one side of the bridge, its guns silent, round the shield pylons and never through them. It goes to whichever side is nearer, square to the great window: off the middle of the floor and out of your view of the star. There it kneels, facing into the room, and the rest of the change plays as before: the cockpit blows and Vexis climbs out.
- **You can see the warframe breaking down.** From half its first health pool it starts to spark and smoke, and the closer it gets to the end, the worse it gets: then flame in its shoulders and chest, a column of smoke, lava spitting from its joints, and at the very end black smoke pouring out while the frame groans.
- **The wreck sputters, blows and burns.** Once Vexis has climbed out, the empty shell sputters for about 13 seconds, with sparks and fire building and a rising whine. Then it blows: a burst of flame, debris and a bang, though nobody is hurt. After that it burns for the rest of the fight, with flames in its joints, a column of smoke and sparks now and then. When Vexis bursts into star dust at the very end, the wreck goes up in one last explosion and is gone.
- **Fixed: the wreck stopped counting as cover in the last phase.** The cleanup at the end of the second phase removed the wreck's hidden marker along with the other effects. From then on the wreck gave off no smoke, and it no longer shielded you from the star-flares, even though the game tells you to hide behind it. It now stays in place until the fight ends.
- **Behind the scenes:** the Vexis fight test (t318) plays all of this as a regular player and checks it: no sparks above half health, sparks at half and flames near the end, the warframe walking to its berth (14 steps, never within 8 blocks of a pylon) and ending 22 blocks from the middle, the wreck sputtering, blowing and burning, still there in the third phase, and gone at the end.

## New in 3.2a: Democratus finds his feet again, and the last loose tests

- **Democratus goes back to himself after a special move.** Once he had used his Storm Reap or his Piercing Blow, his model stayed in the move's state for good: no walking, no idle, and right-clicking him to sit left him standing as he was. The attack kit pauses a follower's own animation while a special plays, and for Democratus that pause sat on the very function that would have ended it. His animation now resumes as soon as the move is over.
- **The Skiff Escort's description tells the truth.** It said a shot-down escort needs five minutes of repairs; since 2.94 it has been one minute.
- **Behind the scenes:**
  - **Apophiss's test (t134) passes in full, 98/98, twice:** his den, the seal, his coming, both phases of the fight, his defeat and the sealing scene. Run on its own, it needed no game change; in the 3.1z sweep, what earlier tests left behind threw it off.
  - **t72 and t100 pass in full** (48/48, and 41/41 three runs in a row):
    - **t100** sends every follower home before it starts, lets Democratus finish a special move before it asks him to sit, and brings the player down to three hearts from whatever health they have.
    - **t72** measures the heist kits' extra health against the player's own, since earlier tests leave lasting heart upgrades behind. It also expects the escort's one-minute repairs.
  - **Twelve tests used game rule names that Minecraft 26.3 no longer accepts** (`doMobSpawning`, `doDaylightCycle`). The command failed quietly, so monsters kept spawning in tests that meant to stop them. That is the likeliest reason Democratus sometimes took heavy damage and vanished mid-test in t100; with the rule working, it passed three runs in a row. They use the new names (`spawn_mobs`, `advance_time`) now.
  - **A test can't leave a game rule changed any more.** Whatever rule a test sets is put back as it was when the test ends, even if it crashes, the same way the chunks it force-loads are released.

## New in 3.1z: the dungeons and bosses swept

- **The Armada's Victor's Key opens something now.** Felling Admiral Vexis gives every victor a Victor's Key, but its vault stood inside the Hive Vault. That door opens only with six Hive Sigils, which most victors never carry, so the key opened nothing. The Victor's Vault now stands out on the deck, by the Hive Vault's door at the edge of the arena, so every victor can turn their key in before the fleet re-forms, or any time after. The Armada re-forms once in every world to move it, carrying out anyone aboard.
- **The Stair of a Thousand Eyes is fair.** It took note of where you stood when the lids twitched, before the eyes opened. So if you were still walking when the warning came, you were caught the moment they opened, however still you then stood. A crewmate who stepped onto the stair just after the warning was caught too. Now it takes note when the eyes open, with a moment's grace to stop.
- **No more doubled Statue Knights.** If a room's knights were woken and then left standing, and the room reset while nobody was near, the reset couldn't reach them. The next time the room was solved, two more woke beside them. A knight whose statue isn't awake now leaves on its own.
- **Boss bars read true.** The Armada's Cipher guardians are tougher than their everyday cousins, but their bars used the everyday maximum. The Brood guardian's bar sat full until it had lost 200 health, and the Overseer's never showed more than three quarters. Each bar now uses its boss's own maximum health.
- **The Dread Sovereign's Mires stand in a rematch.** Once the Sovereign had fallen, every Dread Mire melted. That included the ones the Sovereign itself raises in its last phase, so in a rematch that attack fizzled. Its own Mires now stand and fight.
- **A Cipher guardian's fall counts for its own trial.** The kill went to whichever trial was nearest the killer. The Brood and Forge ships' trials are 77 blocks apart, so an archer could solve the wrong one, and the right guardian rose again.
- **The Ferro learns by mimicry.** It is meant to learn any follower of yours that stands within six blocks of it for three seconds. It didn't: it kept "the follower I'm watching" in the same counter that one of its attacks ticks down every moment, so it lost track every second. It now keeps its own count. It also skips followers it already knows, or that you haven't met, so a known friend standing beside it no longer stops it learning a new one.
- **The Ferro's Magnetic Pull pulls.** It hurt its target but left it where it stood: the second half of the pull took the target's own facing, not the Ferro's, and carried it straight back out. A foe three to eight blocks off is now yanked in.
- **No more leftover Mire puddles.** A Dread Mire left alone far from any player can vanish like any monster. Its body went, but its puddle and the rest of its model stayed on the ground for good. A Mire whose body is gone now takes its whole model with it.
- **Apophiss's seal is one seal.** Arriving in the Hollow King's throne room, the room's blocks load a moment before its things do, so the seal was sometimes laid again on top of itself. One test world had three stacked, each stirring and speaking in turn. Each spot now keeps one.
- **The Dread Sovereign burns away cleanly.** Felled while in its frenzy, the frenzy kept counting through its eradication. When it ran out, the Sovereign went back to its idle stance mid-cinematic, so the parts the holy fire had already burned popped back whole, and "The eye shuts - strike it now!" appeared over the scene. The frenzy now ends when it falls.
- **One name over each Undercrown sigil.** A rebuild of the Undercrown couldn't clear a name label in a part of the world nobody was near, so the new one appeared beside it. Each sigil now keeps one label.
- **Behind the scenes:**
  - **A read-through** covered the Undercrown and the Sovereign, the Armada and Vexis, the Statue Knights, the Mires, and the roaming and dungeon bosses.
  - **The tests:** I ran the 24 dungeon and boss tests as a regular player. In the final runs, 23 pass in full. Three of them (t228, t318, t319) each missed one check once and passed in full when run again; t228's totem forge looks timing-dependent. The 24th, t134 (Apophiss, written for 2.77), now gets through the den, the seal, his coming and both phases of the fight, but its checks of his defeat (the sealing scene and the drops) still fail. That is next.
  - **Four tests were passing when they shouldn't have:** t72, t100, t154 and t396 checked a player with a selector the game can't read. The game's error message quoted the check, and the test took that as a pass. That is how the Ferro's mimicry went unnoticed. Two older follower tests, t72 and t100, show some failures now that their checks are honest; they're outside this sweep.
  - **Old tests updated:** several still expected things that have since changed on purpose:
    - the locked camera, which has been free since 3.1f;
    - the form buttons, which moved to each follower's Settings page;
    - followers still resting from a faint left by an earlier test;
    - hard mode or the Sovereign's fall left over from an earlier test;
    - the Undercrown's version (t319, t322), a player left in creative or with extra health by an earlier test (t134, t72, t100), and followers killed by a test that the game then brought back (t134).

## New in 3.1y: the heist sweep, closed

- **The leader's choice really does go round the crew now.** 3.1w's fix for passing the choice on didn't work as meant. The game checks every raider before acting on any, so the "next in turn" always landed on the same raider. With three in the crew, the choice reached one of them and then stayed there, and the third never got it. The choice now goes to the next raider in turn, then the one after, then back round to the leader. Three regular players have played it through to check.
- **The Coin Scramble crowns whoever grabbed the most.** Its winner was meant to be the raider with the most coins, but the same mistake made it the last raider in the list with any coins at all. With two or more in the crew, the prize could go to the wrong one.
- **Behind the scenes:**
  - **A new logic check** looks for this mistake (a running highest or lowest worked out over many players or entities in one line) everywhere in the pack. These two were the only places it occurred.
  - **New tests, as players:**
    - **t413:** three players and the leader's choice going round them.
    - **t414:** Emma waits outside the vault and comes back after a trip to the Lounge.
  - **Older tests made reliable:**
    - **t217:** its "flaky" swinging-lamp hook was never lag. The hook lent back after the drop went into the pack, not the hotbar, so the test never threw it.
    - **t65k:** the Volley Quiver check read an old arrow left in the ground instead of the volley's own.
    - **t87:** the hidden vaults and the Gentry pass in full again (31/31).
  - **t86 and t105 brought up to date:**
    - **t86:** the fee back now arrives in your pockets, as Tokens that pass the coat check, so it counts them there (t104 covers this as a player).
    - **t105:** it now sets up its own switches, so it no longer depends on whatever the test before it left behind.
  - **Where the sweep stands:**
    - **Tests:** every heist bot test passed in its latest full run. That's 59 tests, from the room puzzles to the payout, the Lounge and three-player crews.
    - **One known intermittent failure:** t112's Mason's Plan walk-in check twice found no blocks handed out in a full run, then passed in full (44/44). The cause isn't found yet. The test now reports the room's state when it misses.
    - **Code:** all the heist rooms and systems have had a read-through over the last four versions.

## New in 3.1x: the last of the heist rooms swept

- **More rooms look after the crew still crossing.** Like the crossing rooms fixed in 3.1w, these rooms stopped looking after the rest of the crew once someone finished:
  - **The Crumbling Rafters (all three kinds):** the beams that had given way never came back, and a fall into the hay left you stuck below the ledges. Now, once the room is beaten, the beams come back (the Blinking Beams stop blinking and stay solid). A fall carries you to the far ledge, with no alarm.
  - **The Falling Stair:** the steps that had dropped stayed gone, leaving a crewmate partway up with no way to the top. Once the stair is beaten, they come back.
  - **The Sky Isles:** after the last guard fell, a slip off the narrow bridges on the way out stranded you in the hay or knocked you out in the void. Now it carries you to the island by the exit.
- **The Lying Coffers say whose left.** "Somewhere to my left" was meant as your left as you face the row, but it read as the coffer's own left. Half of the puzzles had a different answer, or none, when read that way. The clues now say "left of me, as you face us".
- **No double counts.**
  - **The Signal Lamps:** two buttons pressed in the same moment could count the second press after the room was already beaten. That paid the room twice, or set off a wrong-note alarm and re-armed a finished room. A press now counts only while it's your turn.
  - **The Shell Game:** two chests opened in the same moment were both judged, the second against the next round's gold. Now one pick counts at a time.
- **The Bell Tower wants a raider on its plate.** An arrow lobbed onto the landing plate used to beat the tower without the climb. Now someone has to stand on it.
- **Behind the scenes:**
  - **A third read-through:** it covered the rooms left over: the Combination Room, the Weighing Room, the Coffers, the Signal Lamps, the Lamp Floor, the Tumbler Lock, the Bell Tower, the Rafters, the Sky Isles, the Strongroom Siege and the hidden vault. It found the problems above; everything else checked out.
  - **New test:** t412 covers the Rafters, the Bell Tower plate and the Isles as a player (12/12).
  - **The Mimic's test now passes 54/54.** Its Disguise and stash steps were tripped by the test's own leftover practice monsters and their dropped loot, not by the Mimic.
  - **Older tests updated:** the Rat Pack (the Escort's launch is on its Partners page), the Bell Tower (a raider stands on the plate), and t105's two-player heist flow.

## New in 3.1w: the heists swept again

- **The Fifty looks finished.** Each tier now has a gold band with a quartz top set into it, instead of bare stacked blocks. The dolls are spread 28 around the bottom, 16 on the middle tier and 6 at the top, so none of them crowd each other.
- **Heist fixes:**
  - **The crew still crossing isn't stranded.** Once the first raider beat a crossing room, the room stopped looking after everyone else.
    - **The Grapple:** the Fixer's hook stopped working for the others. In the Chasm and the Swinging Lamps the near ledge is too far to jump from, and the way back was barred, so they were stuck.
    - **Every crossing room:** a fall stopped bringing you back. A straggler who fell into the hay or the coin pit stayed there.
    - **Now:** after the room is beaten, the hook stays lent. A fall carries you on to the far side, with no alarm. This covers the Grapple, the Tile Floor, the Minecart Run and the Spire.
    - **The Tile Floor:** its dropped tiles still come back after it's beaten.
  - **The Fixer won't take his own kit.**
    - **The problem:** the Tinker's Bench and the Apothecary accepted the loaned kit's items.
      - The kit bow, the Tank's shield, or the Support's splash Healing II could answer an order that asked for one. That solved the room, flawless bonus included, without crafting or brewing anything.
      - The item was gone for the rest of the heist.
      - The other way round, the kit bow or a kit potion handed in for the wrong order was poured out, and the alarm rang.
    - **Now:** he says "That's my own kit - I lent you that. Make your own." and you keep it.
  - **The choice passes round the whole crew.** When the leader doesn't choose in time, the choice now goes to the next raider in turn. It used to go to whoever was first in the player list, so two raiders who'd stepped away passed it back and forth and the third never got it.
  - **Followers come back after a trip to the Lounge.** Followers who wait outside the vault come back three seconds after you're home. Choosing "Go to the Lounge" at the end of a heist used to cancel that, so they stayed away until after your next heist. Leaving through the Lounge's door now brings them back, and so does leaving the Lounge any other way.
- **Behind the scenes:**
  - **Heist sweep, part 2:**
    - I ran the rest of the heist tests as a regular player.
    - A second read-through covered every room's solve logic, the Lounge and the Locker Hall, the carry-on, the Raid Crew, the ready check and the Gentry fights. It found the four problems above. Everything else it traced works as intended, including the dial, tile and laser rooms, the Library, the Pipes, the Mason, the Dig, the six fight rooms and the Gentry.
  - **New as-a-player tests:**
    - **t409:** the Endless Vault and the Pit, planned through the Ledger (19/19). It replaces old t65k's function-driven pass.
    - **t410:** raid contracts and the coat check (10/10). It replaces t89's first vault trip.
    - **t411:** the crew still crossing, and the kit at the bench hatch (13/13).
  - **Stale tests brought up to date:**
    - **Staging:** the multiplayer Lounge test switches off hard-mode guardians, and the Locker Hall test clears the "hurt recently" mark left by its own search drop.
    - **Moved switches:** Wilfrey's "Back after a faint" lives on his Settings page since 3.0j. The fee multiplier is a chat line.
    - **Collectors:** the Ore Magnet and Spirit Jar tests follow 3.1's collector accounts.
    - **Stock:** no elemental gems in the heist shop since 3.0g.
    - **Kit:** the kit resupply test sets a role.

## New in 3.1v: The Fifty, and the heists swept

- **The Fifty: a monument to every follower of the Compass of Bonds.**
  - **How you get it:** it comes with the Compass of Bonds, once you've met all fifty. If you already have the compass, it's in your pack the next time you play.
  - **What it is:** three tiers of white quartz with gold edges. On them stand all fifty followers as their own chibi dolls, facing out: 26 around the bottom, 16 on the middle tier and 8 at the top. The Compass of Bonds turns slowly above them. A plaque on the side facing you reads "THE FIFTY - every friend who walked beside you".
  - **Setting it up:** sneak and use it on the top of a block. It needs a clear space 5 by 5 and 3 blocks high, and no other monument within 9 blocks. It's made only of display pieces, so nothing can be broken or griefed.
  - **Using it:** right-click it for a word and a shimmer. Sneak and punch it to fold it back into your pack; a plain punch only tells you how.
- **Heist fixes:**
  - **Leaving a heist now leaves its unwon finds behind**, as the leave card says. Hidden hoards, caches and champion finds used to wait and pay out at your next win, even a Tier I one.
  - **No free Ghost contract when the alarm is off.** "Keep the alarm under 25%" was drawn for alarm-off jobs, the default, where it was always met. It paid 2 shares and a purse for nothing. Those jobs now draw one of the other two contracts.
  - **A skipped room isn't a beaten one.** Skipping a cursed room, or a hard-way room at a fork, no longer pays the "curse lifts" coins or the "hard way pays" cut, and no longer logs the curse as lifted in the Codex. The skip already said "no coins for the pot". This applies to the Fixer's mercy too.
  - **The Alarm Jammer is kept on a job with no alarm.** It says "This job has no alarm - keep the jammer for one that does" instead of being used up. When a jammer runs out, the bar shows your tries and the pot again.
  - **The fee multiplier is announced in the chat.** "2x YOUR FEE!" was a title, but the end-of-heist card covers the screen at that moment, so nobody saw it.
  - **The end card's extras come before its full stop.** The crew share, clean crew, mercy, win streak, Medallions and Trophy were all added after the closing ".", so it read "...0 coins., clean crew +1 Token".
  - **Wording:** the tries tooltip no longer promises a try per extra crewmate, which hasn't been true since 2.82b. Losing a try in Memory Match or at a cracked strongbox now says "That cost a try!", not "Out of time".
- **Behind the scenes:**
  - **The heist sweep:** I ran 31 heist tests as a regular player, covering planning, every room kind, the fights, game night, curses and forks, the vault and its guardian, the payout, the coat check and the Lounge. I also read through the heist code for bugs; that review found the economy and wording problems above.
  - **Stale tests brought up to date:**
    - In hard mode a vault in three is guarded by a Mire or a Statue Knight, so tests that fight the usual guardian now switch those off while they run.
    - The 2.85d fight rooms are counted as fights.
    - A breeze over the void is a Vault Hexer.
    - A room kind never appears twice in one heist.
    - The Rat Pack button heads every menu.
    - The bank's currencies have a page of their own.
    - The aura list now covers all 64 auras.
    - A splash potion doesn't stack.
    - A Prime guard's health is read as you walk in.
  - **New tests:** t407 (The Fifty, 23/23) and t408 (the heist fixes, 14/14).

## New in 3.1u: the Treasurer's Scepter's Coin Storm works

- **The Treasurer's Scepter casts its Coin Storm.** Right-clicking it did nothing at all. It's a carrot on a stick underneath, and a carrot on a stick only counts as "used" while you ride a pig, so the pack never saw the click. Its right-click now reaches the pack the same way the Ray Gun's and the Grappling Hook's do. Gold rains on every monster within 6 blocks (12 damage, flung up), every 20 seconds. Scepters you already have work as they are (item version 50).
- **Behind the scenes:**
  - The item sweep can now set up what an item needs, as a regular player on a stone floor: a monster that can't walk, 4 blocks ahead (`STAGE=mob`); a wall 3 blocks ahead (`wall`); looking down at the floor (`floor`); a sneak (`sneak`); or several at once (`wall+sneak`). It also counts blocks changed nearby and whether the monster was hurt, frozen or moved.
  - Every item the plain sweep couldn't confirm was run through each setup. All of them work, apart from the scepter (now fixed). The Blue Marlin only mounts on a wall while you sneak, as its tooltip says.
  - The menu check now measures how tall a menu is, not how many buttons it has. It used to flag 59 menus, nearly all of them 13-button wardrobes only 7 rows tall. Emma's 25-button wardrobe is three columns, 9 rows. No menu is taller than 11 rows, which fits on screen without scrolling.

## New in 3.1t: tooltips that fit, and Cecil's robes speak up

- **Long tooltip lines are wrapped.** 181 lore lines across the pack ran past 64 characters, so their tooltips stretched far across the screen. Each is now split at about 52 characters, and a "· " list line never starts a wrapped line on its own. Items you already have pick up the tidier tooltips on their own (item version 49).
- **Cecil's robes say something when you use them.** Using one of Cecil's cosmetics while he wasn't out did nothing you could see. Every other follower's cosmetic says "isn't with you - he'll wear it next time". Cecil's now says it too. With him out, he sparkles as he changes, like everyone else.
- **Behind the scenes:**
  - The build fails if any lore line runs past 64 characters.
  - The item sweep is working again. A bot used each of the 1290 items that do something on right-click or when eaten, as a regular player. It held each one for that item's own use time, with an empty-handed background reading taken first, and watched for anything visible: messages, dialogs, sounds, particles, effects, new entities, items given or taken.
  - Cecil's robes were the only real find. The rest of the "nothing happened" items need a target: a monster to aim at, a block to pour on or set down on, a sneak, or Cecil out.
  - `tools/bots/active_json.py` rebuilds the sweep's item list from the build.

## New in 3.1s: two names put right

- **The Golden Doodle's golden doll is the "Solid-Gold Golden Doodle Doll"**, not the "Golden Golden Doodle Doll". Dolls you already have pick up the new name on their own (item version 48).
- **The Rat Bank's Trophies page** says "Every Trophy you carry, into your account" (it said "Trophie").
- **Behind the scenes:**
  - This round's sweep checked the whole pack for values, entity tags and stored data that are read but never set, objectives used but never created, help-text commands that no longer exist, repeated names, and spelling. These two were the only real finds.
  - If the test server is stopped mid-test, the chunks that test force-loaded are now released by the next test (they used to stay loaded).
  - A few leftover lines of dead code are gone.
  - New test t406: 6/6.

## New in 3.1r: Hearth and Ember gets its own synergy

- **Hearth and Ember (the Arachno-Lantern and Ashur) sets off its own synergy attack.** The pair and the Hearth Guard trio (Ashur, Emma and Leo) share a name, so the trio's synergy had replaced the pair's. With the Lantern and Ashur out, a full charge said "Trio Synergy! The Hearth Guard" and marked Emma and Leo, even when they weren't there. Now the pair gets "Synergy! Hearth and Ember" (Combined Strike), and the trio keeps its Shield Wall.
- **Behind the scenes:** the build now lists every function and data file that a later part of the build replaces, where each was made, and what the replacement dropped. The build fails if the same line makes two things under one name (the cause of the Hearth bug); none are left. Each of the others was checked and is a deliberate later version. A new test (t405) calls both bonds as a regular player and checks each one's synergy: 7/7. The synergy test t255 still passes 18/18.

## New in 3.1q: the Undercrown's first site, worn back into the Nether

- **The old Undercrown site is a cavern again.** Worlds that built the Undercrown at its first spot (2.98 to 2.99a, near 1536, -1536 in the Nether) had that copy taken down when it moved in 3.0. The teardown filled the whole site with netherrack: a solid 224 by 112 by 224 cube with flat faces. The next time someone goes near it, the pack now carves the cube into a Nether cavern: a rolling floor with lava pools, a high uneven roof, pillars, hanging glowstone, and faces broken open to whatever is around it. It takes about 15 seconds, once. Only netherrack is cut, so anything you built there stays. Worlds that never had the cube there are left alone, and the check loads no chunks of its own.
- **Uninstall lets go of every chunk the pack keeps loaded.** That includes the Gutter's den, the Lounge, the Locker Hall, and any dungeon box a build left loaded part-way through.
- **Behind the scenes:** the Bender-and-friends test (t301) no longer trips on a slow server. It waits for Henry to settle before the Dog Pile, and says what blocked a ride when one fails. It passes 28/28. A new test (t404) walks a player up to the old cube and checks the carve: 10/10.

## New in 3.1p: switches that show their state

- **⚙ Settings shows each switch's state.** Every follower switch that read "on / off" (Companion size, Full size, Gifts, and the rest) now reads "Companion size: on" or "Gifts: off". Pressing one brings the page straight back with its new state, instead of closing.
- **"The Keeper of Bonds' gifts"** in its message, not "Bonds's".
- **Behind the scenes:** the Rat King's test goes through ⚙ Settings (where his switches have been since 3.1j) and checks both switches' states. It passes 69/69.

## New in 3.1o: their own icons

- **Three items had borrowed another item's look.** Each has its own now, in hand and when worn:
  - **Halo of Thorns:** black thorns and red drops, not the Angel Halo.
  - **Crown of the Hollow King:** pale iron set with crying obsidian. The Hollow King himself wears it too.
  - **Rat King's Crown:** gold set with amethyst, not the shop's Golden Crown.
- **Existing copies update** to their new icon (item version 47). The Crown of the Hollow King is the exception: like all gear, its copies keep their current look so any reskin you've given them stays. New ones drop with the new icon.
- **Clean-up:** a stray developer tool moved into `tools/`.

**The resource pack changed this time:** use the new BlackMarket_RP.zip (its SHA1 is in SHA1.txt).

## New in 3.1n: tidying up

- **Follower menus say "Companion size" and "Full size" consistently.** Some said "Companion Size".
- **Behind the scenes:** the player tests for Kettle, Nia and the Cake follow their 3.1j score names. With that, they all pass as a regular player: Nia 47/47, the Cake 45/45, Kettle 47/48 (his one miss is the random sunny-meadow encounter).

## New in 3.1m: the Undercrown, exposed

- **The Undercrown stands in its lava lake as a fortress.** No netherrack is laid over it or banked against its sides any more, so its own carved rock and the Sovereign's gate show. Rock only holds it up: from under its lowest blocks, a rough skirt slopes out and down into the lava.
- **It still can't be broken into from outside:**
  - **Adventure Mode** for anyone within 10 blocks of the dungeon (beyond any player's reach), not just inside it. You go back to Survival a few seconds after leaving.
  - **No explosives near it.** Primed TNT, TNT minecarts, wither skulls, ghast fireballs, end crystals, creepers and withers are removed within a quarter of a second. That includes the Vorn Skiff's charged bombs.
  - **No teleporting in.** Pearls and chorus fruit already sent you back if you turned up in a room you hadn't reached; that hasn't changed.
- **Existing worlds re-carve and rebuild it once.** The usual warning: anything built in the lake cavern is lost. Anyone nearby is moved to the safe spot on the east road.

## New in 3.1l: fixes and clean-up

- **Wardrobes have a « Back.** Opened from a follower's own menu, it goes back to that menu. Opened any other way, it just closes.
- **The Glitch's and the Cake's items** no longer keep a frame of their trick as their icon when taken out of a frame. They're back to their own icon within a second.
- **Long lore wrapped:** the Dread-forged armour's set bonuses, the Ruin Tokens' carried and set-down effects, and the relics' "they fuse" hints.
- **Bosses' fire attacks:** they could never set a player alight (the game doesn't allow it), so the commands failed silently. They now show a burst of flame on you, and still set mobs alight.
- **The Armada's rebuild** clears the old copy over about 24 seconds instead of six million blocks in one tick.
- **Faster ticks:** followers' fading parts share one countdown (two entity scans a tick instead of about 130). Two animation lines that only called empty stubs are gone.
- **Clean-up:**
  - dead code and an unused constant removed;
  - the build lists any function made twice;
  - the finished Undercrown plan note retired;
  - the Fishy test checks the wardrobe's « Back.

## New in 3.1k: the cavern's edges

- **No wall at the lake's rim.** The cavern used to fill every cave above its roof right up to the shore, which left a tall flat face of rock wherever the Nether outside was open. Now only the roof's seal goes on at the rim, deepening further in, so the Nether outside meets its own rock.
- **The roof domes up over the forecourts.** It rises to the forecourts' own height round them instead of leaving two flat-walled notches cut into a lower roof.
- **The Undercrown's biome covers the whole lake cavern,** not just the dungeon's box. No more ghasts cratering the shores, and the fog and music no longer change at the box's edge.
- **Long doll descriptions are wrapped,** and how to use each doll gets its own blue line. This affects the newer followers' dolls, such as the Golden Doodle's.
- **Wardrobe titles start with a capital** ("The Chef · wardrobe").
- **Behind the scenes:** room for more followers in Raid Contracts, and the build stops instead of overflowing a full score.
- **Existing worlds** re-carve the lake once more. As in 3.1j, anything built in the lava cavern round the Undercrown is lost.

## New in 3.1j: the final sweep

A full review of items, followers, menus, terrain and the per-tick code, and the fixes it turned up.

**Bugs fixed**
- **Followers sending each other home.** Kettle and the Chef, Nia and the Neighbor, and the Cake and the Count shared their score names, so calling one sent the other home within a second. Each now has its own. Kettle, Nia and the Cake may need calling once after updating.
- **Golden Bones doll.** Every new follower renumbered him, so a Golden Bones doll set down in 3.0k–3.1i gave the Glitch's gift and dropped a Glitch doll when punched. He's fixed in place now, and every set-down golden doll re-checks itself once by the doll it shows.
- **Raid Crew switches.** Turning Pistachio (or Omega) off also turned off the Frog (or Donado) hireling. The hirelings have their own switches now. Hireling switches you had turned off are back on.
- **Locker bay 1** could never be refilled: its items always went to Lost & Found.
- **Dawnbreaker Hourglass** now refuses on a Dread Night, as its text always said.
- **Ray guns and the Roc's crook** no longer share one cooldown.
- **Emma's Bloomheart:** the boosted use (by day, or with Emma) gave a weaker shield than the plain one. It's Absorption II now too.
- **Mimic stashes** side by side no longer swap contents when one closes; each finds its own cart.
- **Keeper of Bonds' send-off** counts the Compass's fifty, not every follower.
- **The Tailor** can't be shopped from anywhere by typing a button code.

**Menus**
- **End-of-heist cards** keep their "Decide later" again instead of jumping to the Rat Pack.
- **Ledger wardrobes** now match the follower wardrobes (⚙ Settings, the current layout).
- **⚙ Settings now includes** the newer followers' "Companion size", "Full size" and "Gifts" switches.
- **Ring of Ten Burrows:** "Go" and "Dig a burrow here" are on separate pages, so one slip can't overwrite a saved burrow.
- **"Back" buttons:** the « Rat Pack and « Partners codes work only with a Pack on you. Exits that only closed now say "Close".
- **Text fixes:**
  - "is hims for good" now reads "his".
  - "went home… call him again" now uses each follower's own pronoun, and "the The Bond Thread" is gone.
  - Speakers in duo banter show their own colours and capitals.
  - "the Sky Buddies's" is now "the Sky Buddies'".
  - Doodle Mob forms no longer repeat their names.
  - Pearlman's card has its separators back.
  - Plurals like "Ring of Ten Burrowss" are fixed.

**Items**
- **Same-name pairs renamed:**
  - the off-hand **Clover Pendant**, which has its own icon now instead of the Lucky Token's;
  - the **Lucky Night Horseshoe**;
  - the **Vault Rat's Signet**;
  - **Smuggler's Soft Boots**;
  - the **Witch's Hexed Map**.
- **Auras renamed:** the Mimic's aura is **Treasure Glint**, and the 8-bit auras have their own colours in their names.
- **Dread-forged weapons** say what their bonus is "over".
- **The Heartgeode and its Seed** say to drop them, and the drums now tell you when no geode is near.
- **Other text fixes:** Cabinet Rosette names, Bond Sigil wording, and a version number left in a lore line.
- **The Gilded Feather** now updates with the pack like every other item.

**Followers**
- **Kettle and Bender** have their duo: Fetch the Plane.

**The Undercrown's ground, again**
- **The Maw court** stands on rock again. It had been left on a thin shell over a deep void.
- **Lava falls:** the cavern roof is sealed six blocks deep, and lava above it up to y 122 is turned to rock.
- **Safe refuge during the re-carve:** anyone near it waits on the east road, past the lake, with Fire Resistance, Slow Falling and Resistance. The old refuge was the Maw court, whose floor was cut out from under it.
- **Existing worlds re-place it once more.** Anything built in the lake cavern, within about 180 blocks of the Undercrown, is lost. Move a portal or base out first.
- **New kingdoms** no longer drain the water round them. That clean-up was only ever meant for old ones.

**Server safety**
- **Falling-block failsafe.** More than 2,500 falling blocks at once are removed, and operators are told. This guards against the floods that crashed the server twice.
- **Uninstall** also removes every attribute modifier the pack can put on a player, such as Heartstone hearts.

## New in 3.1i: the Undercrown's ground

- **No more cube.** The Undercrown used to sit in a giant six-block netherrack box with flat faces, and the lake was cut straight down from a flat ceiling, leaving sheer walls. The dungeon now stands on a rounded mountain that slopes down into the lava on every side, with five blocks of rock kept over every room and nothing loose stuck to it.
- **Beaches and a domed roof.** Around the lake the floor rises as a sloped shore. The cavern roof is a slow, uneven dome that comes down to meet the shore, so there are no cut-offs and no flat walls.
- **Forecourts and roads stay open.** The mountain slopes down to them instead of being sliced off, and the roof eases up over the roads.
- **No lava falls.** A few blocks of lava just above the cavern roof are turned to rock, so lava no longer pours out of the ceiling.
- **Existing worlds:** the Undercrown is placed again with the new ground. Anyone inside is carried out first, and the dungeon is rebuilt.

## New in 3.1h: the Golden Doodle's fight, Heartstones kept

- **The Golden Doodle's boss music plays** (her themes were added to the boss music's list after it had been read).
- **She can't get stuck in the walls of her pond any more:** found in a wall, she's set back in the middle of it.
- **The Gilded Roost's secret room (Whiskers' Stash) has the Horseshoe Charm** that Fishy's Cabinet's riddle sends you for (luck for your off hand).
- **Heartstones can't be forgotten:** your count can never fall below the bonus hearts you really have; if it was lost, it's put right from them.

## New in 3.1g: the Bound Sovereign's three forms

- **The Bound Sovereign's Form button** (yours once you've felled the Sovereign a second time) now cycles **Bound → Armored → Broken → True → Bound**. Each is the form as it stood against you, at its full size, in that form's own armour: the Broken with its torn plate, the True larger and burning. It walks, idles and fights in each. A Bound Sovereign that was already Unbound comes up Armored, as before.

## New in 3.1f: hard mode hits back

**Restart your server (or reload the world) after installing: this adds a new damage type.**

### Nullify
Followers' blessings and potions made hard mode's fights easy. Now its foes can strip them.
- **Nullified:** for as long as it lasts, every positive effect is stripped, every tick. That means followers', potions', beacons' and gear's: Regeneration, Strength, Resistance, Absorption, Speed, Fire Resistance, Water Breathing, Night Vision and the rest. None can be put back until it ends. The action bar counts it down, and you're told when your strength returns.
- **Bosses** (hard mode): every boss, plus every awake Statue Knight. Friendly knights at home never do it. Every 45 seconds of a fight it warns you ("NULLIFY in 2 s!", a dark ring), then pulses: everyone within 28 blocks is Nullified for 25 seconds. Never during its cutscenes.
- **The Mires:** a Dread Mire's or Brood-Mire's grab or stab that lands, 20 seconds.
- **Dread mobs** (the Overworld's and the Undercrown's) and **the Armada's own Vorn and guards:** one blow in four, 15 seconds, then they can't do it to you again for 45 seconds. Not in the Dread Sovereign's fight, where its own pulse is enough.

### More
- **Admiral Vexis's Solar Lance, star-flares and ring shockwave now Sunder:** they go past armour and Protection (the Dread's own blows already did).
- **Free cameras:** the Dread Sovereign's and Admiral Vexis's cutscenes no longer turn, slow (the zooming) or slide you, and their shake is a rumble, not a jolt to your view.
- **Gifts: on / off** in the Keeper of Bonds' and the Rat King's menus (the Keeper's gifts; the King's loans and the King's Cut), for tidier pockets.
- **The Hive Vault's stair** has its last step back (it couldn't be climbed out of without jump boost). Your Armada's is fixed in place.
- **A wrong answer in a dungeon puzzle** now calls one punishment, not a dozen: a struck target stays lit a moment, and was being counted wrong again and again.
- **The Malevolent Snowbeast's model** (and any Dread boss's) no longer stays behind when its boss is gone.

## New in 3.1e: the Underwater Kingdom's throne room, clearer

- **The Royal Steward is invisible again** under his rat. If anything ever clears his invisibility, it's put back within a second.
- **The signs no longer sink into the walls.** The Royal Treasury and Request Stand signs are smaller, sit right over what they describe, and are drawn through the walls around them.
- **What to click is marked.** A bobbing "▼ Right-click ▼" floats over the Steward's barrels (the daily tribute) and over the Request Stand's lectern. Everything you can click in the kingdom (the barrels, the lectern, the Tide Font, the Dome Heart and the alcove's plinth) sparkles while you're near.

## New in 3.1d: the Safekeeper, and the Underwater Kingdom set down deep

(3.1c was withdrawn: start from 3.1b or this.)

### The Safekeeper: your progress can't be lost again

Everything you own in this pack is filed under your Pack ID: your Rat Pack, your partners, your collectors, every unlock. If your scores were ever lost (a new name, a scoreboard reset, a lost scoreboard file), the Pack ID went with them. The next menu then handed you a new one, and your whole history looked gone, though it was all still there. Now:

- **A registry** keeps your Pack ID under your account's UUID, in a file of its own. If your Pack ID ever goes missing or changes, it's put back at once, with a message. Your lost scores, tags and Rat Pack rows come back with it.
- **Snapshots**, every 10 minutes, of every score the pack keeps on you, your tags and a copy of your Rat Pack. They're light: about 100 values a second for 35 seconds, then nothing until the next one.
- **No reused IDs:** the highest Pack ID ever handed out is remembered, so no new player is ever given an old one.
- **By hand:**
  - `/function bm:admin/safe_restore`: your Pack ID, every score and tag you lost, and your Rat Pack's rows, from the last snapshot.
  - `/function bm:admin/safe_pack`: puts back anything your Rat Pack held at the last snapshot and no longer holds. Anything you took out since then comes back too.
  - `/function bm:admin/safe_status`: your Pack ID, what the registry holds for you, and the snapshot clock.
  - `/function bm:admin/rp_relink`: rebuilds your Rat Pack's rows from what it keeps.
- **Not kept:** advancements (granting them again would hand out their rewards again) and the world's own counters.

### The Underwater Kingdom

- **It sits deep now.** The check that was meant to set a kingdom down below the waves never worked: kingdoms were built wherever the sea floor was, and on a high one the dome and a square of water stood out of the sea. Now every new kingdom is set down to y 22, with its dome's top at y 48 or lower: at least 15 blocks of sea over it.
- **It's dug into the sea floor.** Its square is cleared of the sea bed up to just under the surface, and the ground round it is cut back in a crater, 1:1 near the dome and steeper further out, until it meets the sea floor. Ridges are cut back too. The banks are sand over sandstone, so nothing collapses into the caves underneath.
- **Kingdoms already in your world:** any water standing above the sea within 80 blocks of one is cleared, once.

## New in 3.1b: keys come off the Keyring again, « Rat Pack on item menus

- **Keys (and everything else) come off the Rat Pack again.** A take-back needs a little holder kept in the gutter. In a world where the gutter's chunk wasn't loaded, nothing could be handed back, and every key on the Keyring said "that one wouldn't come off". Now, when the gutter's holder can't be reached, one is made where you stand for that hand-off and cleared right after.
- **« Rat Pack on item menus.** An item's own menu (the Banker's Card's, for example) has a « Rat Pack button that takes you back to the Pack, but only while that item is on the Pack. Opened from the item in your hand, the menu is as it was.
- **The Banker's Card is on Pocket page 1.**
- **Rufus Gnaw no longer sends his daily messages** about an empty or nearly-empty purse. The Payday notice stays.
- **The Armada's Vorn no longer have crossbows, iron helmets and diamond swords floating about them.** Their bodies are invisible hosts under the Vorn model, and the hosts' gear showed through. The gear is gone, and its damage and armour are kept on the Vorn themselves, so they hit just as hard. Vorn already in your world are fixed too.
- **The Spirit Jar always leaves you one arrow.** With auto-collect on, it takes plain arrows from your pack but keeps one on you, so your bow is never left empty. Arrows in your hotbar are never touched, as before.

## New in 3.1a: safer Rat Pack hand-backs, more Relics, and a round of fixes

### The Rat Pack

- **Taking things back is safe now.** What you take off the Pack goes straight into your inventory's first empty slot, or at your feet only if you're full, where no satchel or collector takes it. The Pack lets go of its copy only once the item is really in your hands; if it can't hand it back, the item stays on the Pack and you're told. Before, a hand-back could be filled into a stray item left somewhere else in the world, and the item - Regalia, Heartstones, anything - was lost.
- **Getting lost items back.** `/function bm:admin/rp_dump` lists everything the Pack keeps for you, even items whose row has gone; `/function bm:admin/rp_restore` hands every one of them back.
- **Using a row that moves you** (the Smuggler's Waytoken) no longer loses the Pack from your hand.
- **95 more Relics.**
  - **Arms & Armour:** KillerWatt's Tendrils and the Ethereal Tendrils; Tullius's Blunderbuss and Harpoon; the six roaming bosses' weapons and every variant (the Horseman's heads, the Crooks, the Talons, the Branches, the Gauntlets, the Scepters); the Kingdom's armoury (Leo's Aegis, Emma's Crescent, the Tide-Breaker, Leo's Trident, the Tidewarden and Pearlguard sets); the Serpent King's Mace in every form; Apophiss's crowns and the 8-Bit Crown; the Scythe, the Count's Cane, the Gutter King's Cutlass, the Treasurer's Scepter; the Wings of the Rat King; the Dread, Eldritch and Starforged sets; the Vorn blades.
  - **Powers:** the six roaming bosses' summons and the Smouldering Gourd, the Tidecaller Shell, and the Warpstone of the Hollow Throne.
  - **Passives:** the Sea-Glass Locket, the Regent's Seal, Emma's Bloomheart and the Ethereal Gem.
  - **Materials:** Tide Scales and the six bosses' Essences.
- **Royal Pearls** go into the Rat Bank with the Banker's Card's auto-deposit too, everywhere but the Kingdom (where the Steward trades for them from your pockets). Every pearl price paid by menu - Ava's honours, the Tide's Haste, the dome's mending, the armoury's again - counts your bank's pearls too.
- **Send all home** keeps the Partners page open.

### Fixes

- **Ashur looks like Ashur again.** The Cairn's model shared her internal name prefix, so its head, arms, legs and face overwrote hers in the resource pack (and its face was hers). They each have their own now. A Cairn already out may need calling again.
- **The heist's bell room works.** The hook rings a bell whether it strikes the bell or the target block under it (it used to meet the bell first and say it "won't bite").
- **Bloo and the Pale Dryad step out onto the ground**, not into it - their spot was measured along your look, and planting a sapling or standing in the moss you look down.
- **The Holy Wings** - the Wings of the Damned, purified - are called the **Holy Wings of Blessing**, and no longer show the missing-texture checks on your back by day (the purified Regalia's daytime trim had no texture on wings; it's left off them now).
- **Saving your health for a rejoin** copies the game's own health score instead of reading the player's data each second - next to free.

## New in 3.0z: the Stone Collector and the Wood Box, and collectors that work like a bank

**Two new collectors at the Fence (16 Tokens each): the Stone Collector and the Wood Box.** They work like the Banker's Card: each is the key to an account kept for you, not in the item. Any copy opens the same account, and nothing in it is lost if the item is. **Dennis's Ore Magnet and Pistachio's Spirit Jar work the same way now**, and Dennis and Pistachio still sell them.

**Use one** (right-click, from either hand, or from its row on the Rat Pack) to open its account:
- **The front page** has a button for each category with its total, **Deposit everything** (everything in your inventory it keeps) and **Auto-collect: on / off**. Opened from the Rat Pack, it also has **Take it off the Pack** and « Collectors.
- **A category** lists every kind you have some of, with its picture, name and count, eight to a page. It says "(nothing yet)" while it's empty.
- **A kind's page** shows the item and how many you have. It has **Take a stack**, **Take all** (into your inventory, the rest at your feet) and **Deposit all of these**.

**Auto-collect.** It starts off on the Stone Collector and the Wood Box, and on for the Magnet and the Jar (which always collected). While you carry one (pockets, off hand, or on the Rat Pack), once a second its kinds of dropped item within 8 blocks go into the account, and so do its kinds in your inventory's main rows. It never takes from your hotbar or off hand, so the blocks you're building with stay in hand. It never works in a heist or the gutter. It only takes plain items: never anything renamed, enchanted or with the pack's own data. The switch belongs to the account, so it's the same for every copy.

**What each keeps:**
- **Stone Collector**, full blocks only (never stairs, slabs or walls):
  - **Natural**: stone, cobblestone, mossy cobblestone, granite, diorite, andesite, deepslate, cobbled deepslate, tuff, calcite, dripstone, blackstone, basalt, smooth basalt, netherrack, end stone, sandstone, red sandstone, obsidian.
  - **Polished**: the polished stones, smooth stone, the smooth and cut sandstones, smooth quartz, the quartz block, purpur.
  - **Bricks**: every brick and tile block, including mud, prismarine, quartz and resin bricks.
  - **Chiseled**: every chiseled block, plus the quartz and purpur pillars.
- **Wood Box**: **Logs** (logs, wood, stems, hyphae, the block of bamboo), **Stripped logs** and **Planks** (bamboo planks and mosaic too), for every wood.
- **Ore Magnet**: **Ores** (every ore, both kinds, the nether ores and ancient debris), **Raw & ingots** (raw metals, ingots, nuggets, netherite scrap, the raw blocks) and **Gems & dusts** (coal, charcoal, redstone, lapis, quartz, amethyst, diamond, emerald, flint, glowstone, echo shards).
- **Spirit Jar**: **Monster drops**, **Animal goods** (with every wool), **Fish & sea** and **Rare** (the mob heads, the Totem of Undying, the Heavy Core, the Trial Key, saddles).
  - The bows, swords, trident and goat horn it used to gather are no longer taken. An account can't keep an item's wear, enchantments or horn type.
  - The iron and copper ingots, gold nuggets and emeralds belong to the Magnet now, so each kind has one home.

**On the Rat Pack** the Collectors page has one row each for the Stone Collector, the Wood Box, the Ore Magnet and the Spirit Jar (pressing one opens its account), plus your Prime Coolers as before. You only need one of each: they're accounts, not bags. **Deposit all they take** fills the accounts on the Pack too. Auto-pack's Collectors switch puts one of each on.

**Your old jars and magnets move over by themselves, and nothing is lost.** This covers an old Spirit Jar or Ore Magnet in your pockets or off hand, on the Rat Pack (all ten of them), or unfolded as a barrel (it folds first):
- every stack it can keep goes into your account;
- anything else (a custom item, or a kind it doesn't keep) is handed back at your feet;
- the item becomes a key to its account;
- chat says how many items moved and how many things were handed back.

The Rat Pack keeps the first jar and the first magnet. The others come back to you empty, with a note.

### Also

- **Saving your health for a rejoin costs next to nothing now.** It copies the game's own health score each second instead of reading the player's data. Health is still topped up two seconds after you rejoin, and a note saved by 3.0y is read correctly.

## New in 3.0y: Relics on the Rat Pack, Rings of Ten Burrows, and fixes

### The Rat Pack: Relics

**A Relics page on the Rat Pack** (Relics › on its front page) for the major boss drops and the things that matter. It has four pages of its own, each with « Relics to go back. Put a relic on the usual way: hold it in your off hand and use the Pack, and it goes on the page it belongs to.

- **Powers**: boss drops that *do* something. These are the Fire Extinguisher, the Dread Ember, the Echo of the Hollow King, the Shard of the Hollow Throne, the Hollow Gate, the Serpent's Summons and the Dread Bell. Press one and it works just as if you'd right-clicked it (Press to: Use / Take back, as on the Pocket). The Fire Extinguisher still goes into a heist only if you carry it loose, because the Pack waits at the coat check.
- **Passives**: they keep working from the Pack exactly as if carried. These are the Talisman of the Three Nights, the Ravenous Heart, the Scorching Heart (its fire-proofing; set it down by hand), the Forgeheart, the Void Totem (used up from the Pack when it saves you), the Dread Totem, the Heart of the Dread, the Ember, Void and Three Skies Mantles, the Star Cloak, the Obsidian Skull and the seven dungeon relics (the Broodmother's Heartsilk, the Rimeheart, the Tyrant's Pearl, the Archmage's Focus, Bobbery's Fuse, the Hollow Crownshard and the Golden Egg of Plenty).
- **Materials**: kept a stack each, with the count on every row. These are Vorn Power Cells, Heartstones, Fallen Stars, Starhearts, Emberhearts, Voidhearts, Hellstars, Voidstars, the six Skiff parts and the nine elemental Gems. Press one to take the stack back.
- **Arms & Armour**: the bosses' weapons and armour, kept exactly as they were (enchantments, wear and all). These come from the Undercrown, the Armada, the Hollow King (his whole set and the Sepulchre), the dungeon bosses, the Golden Goose's gilded set, the Serpent King's Mace, the Eldritch tools, the Dread Carapace and the Crown of the Deep. Press one to take it back to wield or wear it. The Pack keeps one of each kind.

**Auto-pack** has two new switches on the Pack's ⚙ Settings. **Relics** (on to start with) covers powers, passives and materials. **Arms & armour** is off to start with, so nobody's sword vanishes onto the Pack. Auto-pack never takes what's in your hand or what you're wearing.

**Up to five Rings of Ten Burrows** fit in the Pocket, each on its own row ("Ring of Ten Burrows 1".."5", or its own name if you named it). Each ring keeps its own ten burrows. Press a row to open that ring's menu, as if you held it. A ring already on your Pack is ring 1. A sixth is refused with a note.

**The Black Market Key on the Keyring counts at the market's doors**, along with every other check written late in the build, now that the Pack's "counts as carried" runs a second time at the end.

### The Ring of Ten Burrows

The Ring of Three Burrows is now the **Ring of Ten Burrows**: ten homes a ring. **Each ring keeps its own ten.** A ring is numbered the first time it's used, and its homes stay with it. The burrows a player set before go to the first ring they use, so nothing is lost. Its menu works from the Rat Pack too: you no longer have to hold the ring to press Go or Set.

### More from the Rat Pack

- **Collectors take plain vanilla items only.** Most Black Market items are built on a totem of undying, which the Spirit Jar's list takes (an evoker drops one). So "Deposit" could put the Rat Pack itself into a jar, and the Ore Magnet could take custom items on iron or emerald bases. The pick-up, the Pack's auto-collect, Deposit and "Deposit all they take" now leave every custom item alone. Anything already in a jar comes out with Withdraw all, or by unfolding the jar.
- **Withdraw all stays withdrawn.** A collector on the Pack no longer sucks the stack you just took straight back in off the ground.
- **The Spirit Jar, Ore Magnet and Vacuum Satchel unfold wherever a backpack does.** That includes the markets, the crypts, the dungeons and the Vorn ships, in the backpack's careful way: on open floor in front of you, never beside the place's own works, and the space put back as it was. They also get the backpack's safety copy, so a rebuild or an explosion loses nothing. Never on a heist.
- **The Crew Flare stays off the Pack.** It's a heist tool, and the Pack waits at the coat check. A flare already on a Pack is handed back.
- **« Partners from a partner's menu.** A partner's own menu, opened while they're on your Rat Pack, has a **« Partners** button at the bottom that takes you back to the Partners page. Without the Pack, it's Close as before.
- Keys, the Ledger and the Ravenous Heart on the Pack count as carried again, after a slip in the build's last pass.

### Fixes

- **Health survives a rejoin.** With bonus hearts from armour, Heartstones or buffs, the game used to cut your health to 10 hearts when you logged back in. Now your health is noted each second, and two seconds after you're back it's topped up to what it was.
- **The Tide's Haste (Swift Return) works on every follower.** It only shortened the faint timers of the older followers. Now level I cuts a faint to 80 seconds and level II to 45 seconds, for every partner.
- **The Dark Auction's pedestal clears itself.** A lot, its glow and the price board stuck on their last second ("7s") are put away whenever no sale is running. That happened if the hall was out of range when the sale closed, or the pack reloaded mid-sale.
- **The Stalker's Grin sits on your face** instead of inside your head. The band runs over the crown and the strap goes behind.
- Earlier in 3.0y: the Banker's Card, the Ring, the Pocket Rift, the Fair Weather Bell and the Champion's Ribbon go in the Pocket. The Lodestone Locket and the Four-Leaf Charm work from the Pack. The Partners page's "Page N of M" opens a page picker, and the Partners page stays open after you call or send someone home. No more blazes in Blood Moons.

## New in 3.0x: the Rat Pack

### The Rat Pack (was the Partner Wheel)

**The Partner Wheel is now the Rat Pack**, the one thing you carry for everything else. A wheel you already have turns into a Rat Pack as soon as it's in your pocket, and it keeps every partner and setting. What it holds is kept for you, not in the item, so a new Pack opens with the same things on it. **The Fence sells it now**, at the price Cecil charged. Cecil doesn't any more.

**Putting things on.** Hold something in your off hand and use the Pack: it goes on, and chat tells you which page it's on. **Taking things back.** Press the item on its page. You get the same item back, once, at your feet. **While you carry the Pack, everything on it counts as carried**: a key at the market gate, a charm's effect, the Ledger's welcome gift, the bond compass on the Keeper's island, and so on. If something would be used up (a renewal key, for example), it comes off the Pack instead.

**The front page** is a short list of sections: Partners ›, Pocket ›, Keyring ›, Charms ›, Maps ›, Mounts ›, Bags ›, Collectors ›, ⚙ Settings ›, the Handbook (once it's in the Pocket) and Guide ›. Each section is a page of its own, with « Rat Pack to come back. Long lists show eight items a page (‹ Previous / Next ›). An empty page tells you how to put something on it. Sneak + use still calls your partners to your side.

- **Partners**: the old wheel. Call or send home, each partner's menu, Gallery, Teams, Send all home.
- **Pocket**: your everyday tools. These are the Handbook, the Fixer's Ledger, the Particle Toggler, the Smuggler's Waytoken, the Crew Flare, the Courier Whistle, the Fixer's Calling Card, the Key of New Beginnings, the Ender Pouch, the Wayfarer's Lodestar, the Enchanted Sundial, the Merchant's Bell, the Lodestone Locket, the Compass of Bonds, the Chorus Compass, the Surface Charm and the Lava Wader Charm. Press one and it works as if you'd used the item.
- **Keyring**: the market keys (Black Market, Silver, Gold, Rat King's), the Mailbox Key, the Trial Key Fob, every dungeon's key, vault key and victor's key, and the Undercrown and Armada keys. Press one to take it back. A market key on the ring still turns into the next one as your tier grows. Vault and altar keys still have to be in your hand when you turn them in, so take one out first.
- **Charms**: every charm you've put on, with ● (active) or ○ (resting). Press one to switch it. The Four-Leaf Charm, the Lucky Horseshoe, the Mudlark's Charm and the Fletcher's Charm only work in the off hand, so the Pack *wears* one of them at a time. The first one you put on is worn.
- **Maps**: your sealed maps, the Hive-Star Coordinates and messages in bottles. Press one to break its seal, as if you'd opened it (one is used up).
- **Mounts**: your Vorn Skiff or Mothership Key (call it, send it home), the Mecha Rex Remote and the Ember and Void Rats' calls.

**Each page has a "Press to: Use / Take back" switch** that sets what pressing a row does. The Keyring only takes back.

**Bags and Collectors.** The Pack holds up to **10 each** of Backpacks, Vacuum Satchels, Pistachio's Spirit Jars, Dennis's Ore Magnets and Prime Coolers. It refuses an 11th of a kind with a note. Each one keeps its own load. The list shows each one's fill and first stacks, for example "Backpack 1 12/27 Iron Ingot ×32, Coal ×12…". Press a row for **a look inside**: its stacks shown as item icons with their counts (hover for the tooltip). From there you can:
- **Unfold** it into a barrel in front of you, just as using the item does. It folds back onto the Pack when you sneak, walk off, after five minutes or when you open another bag.
- **Take it back**, with its load.
- Switch a satchel's **Vacuum** on or off.
- Switch a collector's **Auto-collect** on or off. Switched-on ones keep collecting while the Pack is on you, first-with-room-first.
- Switch the Prime Cooler's **Cuts → Tokens** on or off.
- **Deposit** what a collector takes from your inventory, or **Withdraw a stack** / **Withdraw all**.

The Collectors page also has **Deposit all they take**. No bags inside bags, as before.

**Auto-pack** (⚙ Settings): a switch for each kind of thing: followers' items, Pocket tools, keys, charms, maps, mount calls, bags and collectors. The first five are on to start with. Once a second, anything of a switched-on kind in your own inventory goes on the Pack, and chat says so: "[Rat Pack] The Gold Key is on your Rat Pack now (Keyring page). Take it out any time from there." It never takes from your off hand, a chest or a bundle, and never in a heist. It never takes what the Pack can't hold, and never something you took back on purpose (until you put it on again yourself). Settings also has a link to ⚙ Your settings.

**On a heist the Rat Pack waits at the coat check** with the rest of your things, and nothing on it works inside. Instead, **every raider is handed a Heist Ledger on every way in**: the Fixer's Ledger for that job, whatever Ledger you own. You can't lose it. Drop it, frame it or put it in a chest near you, and it's back in your pocket at once. A fresh one turns up if it ever goes missing. The Fixer takes it back when you leave, however you leave, and nobody outside a heist can keep one. Your own Fixer's Ledger works from the Pack, and the Fixer's welcome gift counts it, so nobody gets a second.

## New in 3.0w: the Guide, and the Handbook on the Partner Wheel

- **The Guide** (your Black Market Handbook: right-click it, then **Guide ›**). A little friend who comes along with you. It isn't a follower: it doesn't fight, gives no buffs and doesn't count toward your followers or your Raid Crew. Switch it on from the Handbook's Guide page and pick how it looks:
  - **Wisp**: a ball of warm light on four little feathered wings, two big and two small, fluttering out of step.
  - **Rainbow Butterfly**: a bright, sticker-style rainbow butterfly.
  - **Suitcase**: a little caramel-leather case on stubby legs, with a luggage tag and travel stickers. It walks beside you and hops to keep up.
  - **Little Handbook**: your Handbook itself, awake, with a cute face on its cover and a ribbon tail.

  The Wisp, the Butterfly and the Book float just behind your right shoulder. They bob gently when you stop and turn to look at you. The Wisp and Butterfly flutter faster when they follow you, and the Book flaps its cover. The Suitcase and the Book blink now and then. If you leave it behind, it hurries after you, and if you get far away it pops back to your side. After a portal or an ender pearl it reappears beside you a moment later. **Right-click it** and it does a happy little twirl and opens your Handbook (sneak + right-click opens Your settings). Hitting it does nothing.

  Your choice of on/off and form is kept through death, logging out and other dimensions. It disappears while you're dead, in spectator mode or logged out, and comes back when you return. You can have one at a time. Change its form or switch it off on the same Guide page.

- **The Handbook on the Partner Wheel.** You don't have to carry the Handbook separately. Hold it in your off hand and use the Partner Wheel, and it goes onto the wheel the same way a partner's item does. The wheel's menu then has a **Black Market Handbook** button that opens it, a **Guide ›** shortcut, and **Take the Handbook back**, which gives you the same Handbook back, just once. It stays on the wheel if you die. The **Guide ›** shortcut is also on the wheel's menu when the Handbook isn't, as long as there are partners on the wheel.

### Fixes
- **The Block Temple can't seal you in any more.** On the medium layout, a gold switch sat right inside the doorway, so solving
  the puzzle put a stone there and sealed you inside (the reset button is outside). That switch has moved down the side
  corridor, and in every layout the square just inside the door never takes a stone, so the way out is always open.

## New in 3.0v: free cameras in the boss fights, and the Keeper on your crew

- **No more locked cutscenes for the Dread Sovereign or Admiral Vexis.** Only the Sovereign's very first scene, the coming as you
  enter the throne room, still holds your camera. Broken's and True's entrances, the Last Light, and every one of Vexis's scenes
  now play while you keep your camera and can move, so you can watch them from wherever you like. You're still unhurt while they
  play, and kept clear of Darkness.
- **The Keeper of Bonds never takes a Raid Crew slot.** Raid Crew (three when you raid alone) counted the Keeper, so with it
  along you could only take two others. Now it rides free, as it already did outside heists.

## New in 3.0u: the Golden Doodle, fixed up

- **The Clover Pond wakes any time,** day or night; it no longer waits for a Lucky Night. Stand anywhere on the clover ring
  round the pond (or closer) with your Lightbringer, Keeper of Bonds and Bound Sovereign out, and the egg hatches. (The ring's
  outer edge didn't count before.) The door sign now reads "bring the sun, thread & crown".
- **You always get her.** If one big blow (a Piercing Blow, a mace smash) killed her before the Lightbringer's cure could start,
  nothing was paid. Now everyone who fought her past the crown bite still gets the first-win spoils and the Doodle Egg.
- **"Three out already."** When a new follower joins while you already have three out, you're told it waits in its item (send
  one home, then call it), instead of nothing happening. If you won before this and have no egg, run
  `/loot give @s loot bm:items/doodle_egg`.
- **No more locked cutscenes in her fight.** Her entrance, the crown bite and the cure still play, but you keep your camera and
  can move. You're still shielded while they play.
- **Her second head is fixed.** Its skull sat on her midline, in front of her face (the odd ball) while its jaws floated off to
  the side. It now sits on the end of its own neck, out to her side, with eyes round the back and sides.

## New in 3.0t: the Gilded Eldritch, tidied

- **Her wings fold properly.** Folded, the gilded-bone wings now lie snug along her flanks, the fingers swept back and down. They
  used to stack into a boxy frame on her back, with a bone spike standing up behind it.
- **Half-open wings stay level.** In her idle menace, her hurt pose and her beam, lunge and egg wind-ups, the wings spread evenly; no finger droops to the floor.
- **Her second head reads as a head.** The Dread's split now rises on its own longer, gold-ringed neck, set out from the main one,
  with a bigger head, shorter hooked jaws and larger eyes. It used to look like a claw floating by her neck.
- **No clipping when she rears back.** In the roar, hurt, and the Lunge and Beam wind-ups she now rears from her body and upper
  neck, so the base of her neck stays in front of the wing roots instead of tipping back through them; the second head no longer
  presses into the main neck.

## New in 3.0s: the Golden Doodle, the 64th follower

### The Golden Doodle

A gilded, sparkly goose. She has two waddly feet, a long neck and a goofy body, and she is very proud of herself. Once she bit
the wrong crown and turned into **the Gilded Eldritch**. The Lightbringer cured her, and left her a third form of her own.

- **Meeting her: the Clover Pond.**
  - It is a new room off the Gilded Roost's Counting House: a still golden pond in a ring of clover, with a gilded stone (a great
    golden egg) on its island.
  - Three hollows are carved round the stone: a **sun**, a **thread** and a **crown**. Right-click the stone and it tells you
    which hollow is still dark.
  - Any time, day or night: stand in the clover ring with the right three of your own followers out, and the
    stone hatches.
- **Her fight.**
  - **The entrance:** the pond fizzes, a lucky rainbow arcs over it, and a gold geyser bursts up. She is flung out of it and
    lands on her face. Then she pops up, shakes herself off and strikes a pose: **HONK.** Her title card reads "THE GOLDEN
    DOODLE: she is very important", and the kazoo starts.
  - **Phase 1, the joke:**
    - **Honk:** a cone, slowing you.
    - **The Waddle Charge:** straight at you. If she charges into a wall she BONKS and is stunned.
    - **The Egg Drop:** golden eggs land round you and pop: a coin, and sometimes a Lucky Token.
    - **The Neck-Whip Slap.**
    - **The Lucky Coin:** on heads she's quick and tough. On tails you all get Luck II, and she sulks.
  - **The turn:** she sits down, dazed. Then she waddles over to the Bound Sovereign and **bites its crown**. A sliver of the
    Dread sticks to her...
  - **Phase 2, the Gilded Eldritch:**
    - **The Dread Beam:** it sweeps. Get behind something, or hold up a **Lucky Token** to reflect it once.
    - **The Shriek:** jump the rings.
    - **The Wing Slam:** jump the shockwave.
    - **The Lunge.**
    - **The Unlucky:** a black clover sigil appears under you. Step off it, because it heals while you stand there.
    - **ALL IN:** at a quarter of its health the coin lands on its edge. Then it tires: strike it!
  - **The cure:** the Lightbringer steps in ("Hush, little one. That isn't yours to carry."). The shard burns away, and the goose
    is back: HONK.
  - **Rewards:**
    - **First win:** Lucky and Dread Tokens, a **Gilded Feather** (in your off hand: Luck and Slow Falling, Luck II on a Lucky
      Night), and **the Doodle Egg**. She comes along.
    - **Later wins:** tokens and three Lucky Scratch Cards.
  - The pond rests a full day after a win.
  - **Music:** the fight has its own music, the Doodle theme. A playful kazoo loop has a record-scratch turn, then goes menacing
    in a minor key. "Music off" keeps it quiet.
- **Her three forms.** Her menu's **Form** button cycles **the goose**, **the Gilded Eldritch** and **her Lightbringer form**.
  - She keeps the form until you change it, across a recall, a logout and a faint.
  - Her hitbox follows her form.
  - The two big forms have **Companion Size** (about 2 blocks).
- **Her ways (by form):**
  - **The goose:**
    - **Honk.**
    - **The Neck-Whip Slap.**
    - **The Waddle Charge:** she runs at the monster.
    - **The Golden Honk:** a monster near loses its weapon.
    - **The Lucky Coin.**
    - **The Golden Egg:** out of a fight, every 5 minutes, she lays a gold nugget; sometimes a Lucky Token or a Scratch Card.
      Twice as often on a Lucky Night.
  - **The Eldritch:** the Lunge, the Wing Slam, the Dread Beam, the Shriek and its Menace.
  - **Her Lightbringer form:**
    - **The Wing Gust.**
    - **The Holy Beam:** stronger on the undead, and the struck monster glows.
    - **The Sunburst.**
    - **The Blessing:** Regeneration for you and every follower near.
  - **Her Piercing Blow, the Lucky Streak,** plays out on screen in every form.
  - **Lucky:** while she's out in the Overworld, a Lucky Night is twice as likely.
- **Everything every follower has:**
  - sitting: right-click and she plops down; sneak and she settles into her nest;
  - a wardrobe: **Rose Gold** and **Platinum** (drawn on all three forms), **Midnight Gold**, and the metal feathers;
  - a rare aura, **Jackpot**;
  - a shiny, **Shiny Four-Leaf**;
  - the Partner Wheel and the honours;
  - a frame: right-click it for a HONK, and once each Lucky Night a gold nugget drops at its foot;
  - the display case, and a Raid Contract.
- **Cecil's doll:** set it down, then sneak + right-click it to cycle her three forms.
- **Pairs:** with Bender ("Goose Chase"), Mr. Capshun ("Subtitles Available"), Henry ("Even Odds") and Nia ("Golden Bells").

### Fixes
- **"Get down first."** The rider checks (no calling a mount, a Kraken or the Skiff while you ride something) never fired: a
  predicate they use was missing from the pack. It's back.
- **Trivyrn's scales stay in the portal.** Thrown into a lit Nether portal, a scale used to ride through to the Nether before the fusion could happen. Now each scale (and the Three-World Egg) is held in the portal until all three are in and fuse.

## New in 3.0r: Talus and Trivyrn complete the Kaiju trio

### Talus (62) and Trivyrn (63)

The old mountain that guards the jungle: a knuckle-walking stone ape with a moss pelt and an amethyst crystal ridge.

- **Its size.** It walks at a companion's size (about 2.6 blocks). Its menu's **Full Size** gives the mountain's own (about 8
  blocks), with its hitbox.
- **Meeting it.** It needs your Rex's roar to wake it.
  1. **The Echo:** ride your Atomic Rex (or the Mecha) and roar in a jungle. A boulder crashes down, and in its dust lies a
     **Heartgeode Seed**.
  2. **The Geode:** drop the seed on budding amethyst in a Lush Cave. After 60 s it's a **Heartgeode**.
  3. **The Drums:** carry it up a mountain (the Jagged, Frozen or Stony Peaks, above y 160) at dawn, set it down, and play eight
     beats on note blocks within 10 s.

  Talus climbs up out of the peak. If your Rex is out, the two roar at each other first. Right-click it for **the Mossback Drum**.
- **Its ways:**
  - **Climbing Leap:** 8.
  - **Ground Pound:** 10 to all, knocked up.
  - **Boulder Throw:** 12, with a splash.
  - **War-Drum:** allies get Strength and Resistance, monsters are weakened.
  - **Its Piercing Blow, the Fist Flurry,** plays out on screen: a flurry of fists, then both brought down at once, its ridge lit.
- **Riding it.** Press its menu's **Ride**. Use its drum while riding: look level for the boulder, down for the pound, up for the
  war-drum. Sneak to get off.
- **Everything every follower has:**
  - sitting;
  - a wardrobe: **Autumn Moss**, **Snowcap** (both drawn), **Basalt Moss**, and the metal pelts;
  - a rare aura, **Geode Heart**;
  - a shiny, **Shiny Living Jade**;
  - the Partner Wheel, a frame, the display case, Cecil's doll, the honours and a Raid Contract.
- **Pairs:** with Bender ("For Fossils"), Mr. Capshun ("A Crown"), Henry ("Mossy Saddle") and Nia ("The View").

#### New: Trivyrn, the Three-World Wyrm (the 63rd follower)

A three-headed wyrm with a head from each world: **Squall** (storm), **Cinder** (fire) and **Hush** (the void).

- **Its size.** A companion's size by default (about 2.45 blocks); its menu's **Full Size** gives about 7.6.
- **Meeting it.** Its scales only shed once your Rex is hatched.
  1. **Three scales:** a Squall Scale (from a Breeze, 1 in 40), a Cinder Scale (from Ancient Debris, 1 in 300, or a Magma Cube in
     a Basalt Delta, 1 in 40) and a Hush Scale (from a Shulker, 1 in 30).
  2. **The portal:** throw all three into a lit Nether portal together. They fuse into the **Three-World Egg**.
  3. **Three cracks,** one in each world:
     - drop the egg on a peak above y 150 in a thunderstorm;
     - drop it on magma in a Basalt Delta;
     - drop it on End stone more than 1000 blocks out.

     The last crack hatches it. Cinder gives you **the Triune Horn**.
- **Its ways:**
  - **The Lash:** three snake-strikes, 8 each.
  - **Wing Gust:** knocked far back.
  - **Tri-Breath:** a bolt that chains, fire, and a void lift.
  - **Its Piercing Blow, Lightning Breath,** plays out on screen: the storm crackles over its scales from tail to heads, then a
    braided lightning stream pours from every head.
- **Riding it.** Press its menu's **Ride**. Use its horn while riding: look level for a breath, down for the gust, up for all
  three at once. It **glides** when it drops off a height.
- **Everything every follower has:**
  - sitting;
  - a wardrobe: **Dawnscale**, **Abyssal** (both drawn), **Storm Grey**, and the metal scales;
  - a rare aura, **the Three Worlds**;
  - a shiny, **Shiny Opal**;
  - the Partner Wheel, a frame, the display case, Cecil's doll (three big heads, each grown on its own neck), the honours and a
    Raid Contract.
- **Pairs:** with Bender ("Bark-Off"), Mr. Capshun ("Three Hats"), Henry ("Tail Fan") and Nia ("Show-Off").

#### The Kaiju Trio

With the Atomic Rex, Talus and Trivyrn all out:
- **Three Titans:** allies within 16 get Resistance.
- **The Triple Threat:** once a day, all three Piercing Blows land on one monster, one after the other: the beam, the flurry,
  then the storm. It comes with a hidden advancement, "The Kaiju Trio".

#### For the build

- **Switches:** `fol5flag.py` now has TALUS and TRIVYRN on.
- **Phases:**
  - phase273 is Talus; phase274 is Trivyrn and the trio.
  - `kaiju_ride.py` is a shared mount for big rigs, built from phase249's horse host.
  - `dolls_bake` can grow each of several heads about its own neck (groups named `head:<name>`).
- **Codes:**

  | Follower | Menu | Ride | Full Size | Wardrobe |
  |---|---|---|---|---|
  | Talus | 6910 | 6916 | 6917 | 6930-6949 |
  | Trivyrn | 6960 | 6966 | 6967 | 6980-6999 |

- **Tests:**

  | Test | What it covers |
  |---|---|
  | `t398.js` | Talus |
  | `t399.js` | Trivyrn |
  | `node t395.js talus,trivyrn` | the smoke test |

  Both are also in the every-follower lists (`tools/bots/f5.js`).

### Fixes

- **No Darkness in the Dread Sovereign fight.** His shadow attack now sends a wave of soul particles instead, and everyone in the arena is kept clear of Darkness and Blindness every tick, so the Dread mobs he summons can't darken you either.
- **Glass Cannon is rarer in heists.** When it's drawn it now sticks only 1 time in 3 (otherwise the draw goes again), so it comes up about a third as often as before.

## New in 3.0q: the Ferro and the Atomic Rex as followers

### The Ferro (60)

A metallic, sheeny black ferrofluid creature: friendly, cute, and a bit terrifying. It **mimics**.

- **Meeting it.**
  - **Where:** deep under the deepslate, below y -40, in the dark, standing on deepslate.
  - **Who must be out:** KillerWatt, and the Ink Blot or the Mireling.
  - **What happens:** now and then a second Ink Blot falls in behind yours. It's the Ferro, wearing it, and it tails you three
    blocks back. Walk up to it, and KillerWatt crackles. Its spikes bristle out of its top ("...that's not mine.") and it melts
    out of the disguise as itself.
  - **Then:** right-click it for **the Lodestone Vial**. It comes along, with KillerWatt and the Ink Blot already learned.
- **Its own ways:**
  - **Lash:** a foe within 3, every 3 s. A beaded pseudopod whip, for 5.
  - **Spike Burst:** a foe within 2, every 8 s. A ring of spikes out of the floor: 4 to all within 2, knocked up.
  - **Magnetic Pull:** a foe 3-8 blocks away, every 10 s. The foe is yanked 4 blocks in, for 1, and its lash is ready at once.
  - **Engulf:** charged, every 20 s. A goo shell closes over one foe (never a boss): 1 damage every half second for 2 s, then
    it's spat 4 blocks for 6.
- **Mimicry:**
  - **Learning:** keep another of your followers within 6 blocks for 3 s, one you've met yourself, and the Ferro learns it for
    good.
  - **The Forms page:** its menu's **Forms** lists every follower it has learned. Press one and it turns into that follower: a
    sludgy goo copy wearing that follower's own eyes in oil-slick. It waddles like a goo puppet. Press **Its own shape** to turn
    it back.
  - **In a form:** it fights with a simplified version of that follower's move (a bite, slam, shot, spin, kindness or a curse)
    at 60%. A form taller than 3.4 blocks is copied at 3.4.
  - **Recall:** called, sent home or taken back, it comes back as itself.
- **Everything every follower has:**
  - sitting: right-click and it melts into a puddle, then rises into a little goo armchair; **sneak + right-click** and it dozes
    as a puddle;
  - a wardrobe: **Quicksilver** and **Gold Leaf** (drawn), **Deep Violet**, and the metal goos. Every form wears them too.
  - a rare aura, **Magnetar**;
  - a shiny, **Shiny Oil Slick**;
  - the Partner Wheel, a frame (it climbs out; right-click the frame and the vial bristles), the display case, Cecil's doll, the
    honours and a Raid Contract;
  - its Piercing Blow, **Spike Tide**, played out on screen: a wave of goo across the ground, spikes bursting up round the
    monster, two lashes and an engulf.
- **Pairs:** with Bender ("Who's a Good Goo?"), Mr. Capshun ("Life Drawing"), Henry ("Warm Puddle") and Nia ("Droplet Chase").

#### For the build

- **Switch:** `fol5flag.py` now has FERRO on.
- **Phase:** phase271 holds its rig, its ways, the encounter and mimicry.
- **Forms:**
  - The resource pack builds every follower's form from its display-case figure (`ferro_pet_art.ferro_form`): 60 forms, each
    with its own eyes.
  - It writes their sizes to `out_p2/fe_forms.json`, which the datapack reads. So build the resource pack before the datapack.
- **Codes:**

  | What | Codes |
  |---|---|
  | The Ferro's menu | 5520 |
  | Its Forms button | 5526 |
  | Its wardrobe | 5540-5559 |
  | The Forms page | 7620 (7621 its own shape; 7630 + n the forms) |

- **Other changes:**
  - The Tailor's per-follower pages now run on into 3910-3999 (phase103).
  - `gen_dp.py` and `gen_rp.py` take `BM_OUT`, for scratch builds.
- **Tests:**

  | Test | What it covers |
  |---|---|
  | `t396.js` | the Ferro |
  | `node t395.js ferro` | the smoke test |

  It is also in the every-follower lists (`tools/bots/f5.js`).

### The Atomic Rex (61)

The hidden mount is a follower now: the nuclear dinosaur, with charcoal hide and three rows of glowing blue dorsal plates.

- **Meeting it** is as before:
  - mine a Rex Fossil out of deep deepslate;
  - let lightning strike it on a rod in a storm;
  - drop the egg into the Nether's lava.

  It hatches, thinks you are its mother, and follows you. The **Atomic Whistle** is its summoning item.
- **Its size.** It walks at a companion's size, about 2.5 blocks. Its menu's **Full Size** turns it into the kaiju (about 7.5
  blocks), with its hitbox. The choice is kept when it's recalled.
- **Riding it.** Press its menu's **Ride**, and it stands up to its full size and kneels for you. Ride it as before: WASD, jump
  and sprint. Use the whistle while riding: look ahead or up for **Atomic Breath**, down for **Stomp**, and up past 60 for
  **Roar**. Sneak to get off, and it's your follower again.
- **The Mecha** is a **costume** now, the first look in its wardrobe: the war machine, every part swapped. It's earned as before
  in the Armada's hidden hangar (three blueprints and the core), but the dormant machine **needs a pilot**: a rex you've hatched.
  Wearing it, your rex rides as the Mecha Rex (laser breath, rocket fist). The old **Mecha Rex Remote** calls your rex in its
  costume.
- **Its ways:**
  - **Tail Swipe:** a foe within 3, every 3 s. 6, and knocked back.
  - **Stomp:** two foes within 3, every 8 s. A shockwave: 5 to all, knocked up.
  - **Atomic Breath:** a foe 3-10 blocks away, every 12 s. Three blasts of blue fire, 3 each, setting it alight.
  - **Roar:** charged, every 30 s. Every monster within 8 slowed and weakened for 5 s.
- **Its Piercing Blow, the Atomic Beam,** plays out on screen. Its plates light up one row at a time from the tail to the head,
  its chest glows and a hum rises. Then it braces and pours a thick, sustained beam of blue fire into the monster.
- **Everything every follower has:**
  - sitting: right-click it, or sneak + right-click;
  - a wardrobe: the **Mecha** (earned, never sold), **Ember Rex**, **Glacier Rex**, and the metal rexes;
  - a rare aura, **Meltdown**;
  - a shiny, **Shiny Bone White**;
  - the Partner Wheel (the Mounts page keeps the Vorn Skiff and the Mothership), a frame, the display case, Cecil's doll, the
    honours and a Raid Contract.
- **Pairs:** with Bender ("Fetch, But Bigger"), Mr. Capshun ("Monster Movie"), Henry ("Nap on the Tail") and Nia ("Big Friend").
- **The kaiju:** it carries the `bm.kaiju` tag, for the trio bond with Talus and Trivyrn to come.
- **Old worlds lose nothing:**
  - A rex hatched before is a follower you've already met.
  - A Mecha built before is the costume, and the follower too.
  - A rex kept on the old Mounts page comes back off it: its whistle or remote is returned to you, to put on the Partner Wheel.

#### For the build

- **Switch:** `fol5flag.py` now has REX on.
- **Phases:**
  - phase272 builds on phase249's mount: its models, its riding, its hatching and its hangar.
  - phase249's Mounts page drops its rex slot while the Rex is a follower.
  - `gen_dp.py` runs each new follower's `late()` after phase249.
- **Codes:**

  | What | Codes |
  |---|---|
  | The Rex's menu | 5100 |
  | Ride | 5106 |
  | Full Size | 5107 |
  | Its wardrobe | 5120-5139 |
  | The old rex-slot buttons on the Mounts page (5641, 5642) | gone, with their functions |

  The menu inventory lost nothing.
- **Tests:**

  | Test | What it covers |
  |---|---|
  | `t397.js` | the Rex |
  | `node t395.js rex` | the smoke test |

  It is also in the every-follower lists (`tools/bots/f5.js`).

## New in 3.0p: the Hollow Statue Knight, the Mimic, the Lightbringer's cross, and on-screen Piercing Blows

### The Hollow Statue Knight (58) and the Mimic (59)

An Undercrown statue knight's armour with a soul serpent coiled inside it: **Sir Aldous Vane**, once Captain of King Omega's
guard, and Pistachio's old master ("Mind the door, Pip").

- **Meeting him.** Set up a dread knight statue you've won, and stand by it with **Pistachio and King Omega** out. Pistachio
  BARKS (his first bark). Omega: "...Aldous? Is that you in there?" Two yellow eyes open in the eye-slit, and the armour steps down
  beside the statue; the statue stays yours. Right-click him, and he gives you **the Hollow Knight's Token**, his summoning item.
- **His size.** He stands as tall as the statue knights (about 3 blocks). His menu's **Companion Size** brings him down to about
  your height; his hitbox follows, and the choice is kept when he's recalled.
- **Two in one.** The armour and the serpent are two rigs on one follower. In most poses the serpent is inside, and only its eyes
  in the slit and its coils through the plate show. It slithers out of the visor, drapes over his shoulders when he kneels, and
  fights on its own when the armour breaks. It has its own arms.
- **His ways:**
  - **The Mace:** a foe within 2.8 - a swing for 7, or 9 on a foe the serpent is holding.
  - **Hiss:** two foes within 4, every 12 s. The serpent comes out beside him, jaw open; cold mist gives Slowness II for 3 s.
  - **Coil:** a foe 3-8 blocks away, every 6 s. The serpent streaks out and winds round in front of him; the foe gets Slowness
    III and can't jump for 3 s, and is held.
  - **The Spin:** charged, every minute. The giant mace swung round, 9 to every monster within 3.5.
  - **Broken:** once his health drops under a third, the armour collapses into a heap for 30 s, and the serpent fights alone
    (bites of 5). Then the armour stands again, healed.
- **Everything every follower has:**
  - sitting: right-click for the vigil (he kneels, the serpent draped over his shoulders); **sneak + right-click** for the statue
    stance;
  - a wardrobe:
    - **Freed** is earned, never sold: hand him a Totem of Undying, with a golden apple in your pack and Pistachio by to serve
      it. That gives the holy finish (silver, gold, a white cloak, the serpent pale gold).
    - The **Crimson** and **Verdant Guard** cloaks, and the Gilded, Diamond and Netherite plate.
  - a rare aura, **the Candle Vigil**;
  - a shiny, **Shiny Starlit**;
  - the Partner Wheel, a frame (the token's eyes blink; right-click it for a whisper), the display case, Cecil's doll (the
    serpent curled round the helm), the honours and a Raid Contract.
- **Pairs:** with Bender ("Old Dog, New Tricks"), Mr. Capshun ("Restoration"), Henry and Nia.

#### New: the Mimic (the 59th follower)

A real Minecraft chest with teeth, wearing the game's own chest texture.

- **Meeting it.** In a heist of **Tier III or higher**, one Three Coffers room in forty has a coffer that **looks back at you**:
  now and then a latch clicks somewhere in the row. Open the wrong coffer there, and instead of the vault's Mimic you get *the*
  Mimic, in a **30-second tantrum**: it hops after you and snaps, and a bite is 1 heart. Live through it, or hand it a
  **Gutter Coin** (it eats it, delighted). It calms down and licks you. Right-click it, and it gives you **the Mimic's Key**,
  its summoning item.
- **Its ways:**
  - **Snap Lunge:** a foe within 2.6, every 1.5 s. The lid flies open, it hops, and slams shut on the foe for 4.
  - **Disguise:** standing still for 5 s with no foe near, it tucks its feet and shuts its eyes, and is just a chest. A monster
    that walks up to it is **ambushed**: the snap does double.
  - **Swallow and Spit:** charged, every 18 s. A foe within 3 (never a boss) is swallowed: unseen and frozen for 2 s inside it.
    Then it's spat out 3 blocks with a burst of coins, for 6 and one roll of its loot.
  - **The Stash:** **sneak + right-click** it, and it opens wide with its tongue out like a welcome mat. Reach into its mouth
    for **27 slots of your own**. They're kept on you, never in a chest block. It shuts when you walk off (6 blocks) or after
    60 s.
- **Everything every follower has:**
  - sitting: right-click to settle, with the lid chattering on a coin, until it dozes off and snores;
  - a wardrobe: **Trapped Chest** and **Christmas Chest** (on the game's own chest textures), **Black Tongue**, the metal
    chests, and the **Treasure Chest** outfit (its first look, the dark oak strongbox with iron straps and brass claw feet,
    swapped in whole);
  - a rare aura, **the Jackpot**;
  - a shiny, **Shiny Voidbox**;
  - the Partner Wheel and the display case;
  - a frame: the key becomes a tiny chest that snaps at whoever right-clicks it, and one time in ten, once a day, spits out a
    Gutter Coin;
  - Cecil's doll, a chibi chest of its own;
  - the honours and a Raid Contract.
- **Pairs:** with Bender ("Fetch"), Mr. Capshun ("Counterfeit"), Henry ("Cat in a Box") and Nia ("Tongue Twister").

#### For the build

- **Switches:** `fol5flag.py` now has KNIGHT and MIMIC on.
- **Phases:**

  | Phase | What |
  |---|---|
  | phase269 | the Knight: every pose written for both rigs at once; Companion Size through compsize |
  | phase270 | the Mimic: the vault encounter, the stash, the Treasure Chest (look 8, after its shiny at 7) |

- **The Mimic's chest textures** are the game's own, by resource path (`minecraft:entity/chest/normal`, `trapped`,
  `christmas`), added to the block atlas. No chest texture is copied into the pack, except two cases:
  - the shiny's Voidbox, which is the art's own painted chest;
  - the golden doll's gold-tinted sheet, made the same way the existing golden dolls make theirs from vanilla textures.
- **Shared changes:**
  - `phase134.BAKE_ONLY`: a doll's own source figure is never shown in a display case.
  - `fol5wire.rp` takes the face part from another rig (`FACE_BASE`).
  - `check262_nbt.py` now knows the chest minecart's fields (checked on a live 26.3 server: `DisplayState` is gone,
    `DisplayOffset` stays).
- **Codes:**

  | What | Codes |
  |---|---|
  | The Knight's menu | 5950 |
  | The Knight's Companion Size button | 5956 |
  | The Knight's wardrobe | 5970-5989 |
  | The Mimic's menu | 5600 |
  | The Mimic's wardrobe | 5620-5639 (the Treasure Chest is 5628) |

- **Tests:**

  | Test | What it covers |
  |---|---|
  | `t393.js` | the Knight |
  | `t394.js` | the Mimic, through a Tier III heist |
  | `t395.js` | the smoke test for both |

  Both followers are also in t138, t145, t146, t156 and t158 (through `tools/bots/f5.js`).

### The Lightbringer comes by a cross, and the menus tidied

- **The Lightbringer comes once to every player.** In hard mode, the first Golden Cross you set down in the Overworld by day,
  under the open sky, she comes: a soft puff of sparkles and light gathers high above, and she glides down out of it with her
  wings open, slowing as she nears the ground. She kneels a moment, rises, smiles, and joins you with her feather. It works
  whether or not the Dread Sovereign has fallen.
  - That is now the only way to meet her. She no longer turns up at random by day for players wearing something holy, and the
    Sovereign's Summons no longer sends her down. Anyone who already has her keeps her. Holy things still make her stronger
    (Holy Favour).
  - **Lost her feather?** Set her doll (Cecil's Lightbringer Doll) down beside a Golden Cross and she comes down again the same
    way, with a new feather. This works only if you've met her before, her feather isn't on your Partner Wheel or anywhere on
    you (inventory, off hand, ender chest, a bag), and hard mode is on. Otherwise the doll's halo just flickers and you get a
    gentle hint. The doll stays where you set it down.
- **The Dread Ember, checked.** Kindling it after the Sovereign's fall brings back full hard mode: the Dread Nights roll at dusk
  again (and can be rung), and the Dread Mires rise again.
- **Menus:**
  - Grey text no longer comes out bold beside a bold word (titles like "RAID CREW · 5 on - who comes into the vault with you",
    "Emma · settings", and the "on" in "Back after a faint on"). A text list's later parts no longer pick up the first part's
    bold (`nbt.unbold`, applied to every component the pack writes, apart from item names and lore).
  - The Partner Wheel's "⚙ Menu" tooltips say "his ways", "its ways" and "their ways" (they said "him ways", "it ways" and "them ways").
  - "⌂ Send all home" (it used to scroll), and Emma's "Wraithfire Form: on/off". Every row on a follower's Settings page is
    150 wide.
  - Emma's Settings page shows "Wraithfire Form" and "Take back the heart" only while she holds the heart.
  - The Handbook counts every follower there is to meet, the Skiff Escort included: "Followers met: N of 60".
  - **Queen Ava's Honours fit on screen.** The next rank's price is a line of text above the button ("Next rank: 16 Royal
    Pearls + 1 Dread Token + ..."), and the button just says "Honour +1"; the Tide's Haste likewise ("Next: ..."). The
    followers' rows say "his / its / their honours" (they said "her" for everyone) and are 260 wide.
  - **No more scrolling labels** (checked against the client's glyph widths). Followers with long names have shorter menu
    buttons: "Call Arachno-Lantern", "Bound Sovereign's ways", "His ways" (rigpet.menu_words). The wardrobes' rows (not
    Emma's three columns) and every Settings row are 200 wide, so a look's name and its state fit. King Omega's "Offer your
    souls", and the operators' Blood Moon buttons are 110 wide.

#### tools/bots/README.md

Index row:

| `t396.js` | 3.0p: the Lightbringer's cross, her doll and the Dread Ember, as a regular player. (a) Hard mode, noon, never met her: a Golden Cross set down (sneak + use) brings the puff of light, then her descent (her rig's translation eases down from about 7 blocks, interpolated, while its parts never move), then her feather, bm:met/lightbringer and her follower; a second cross brings nothing. (b) Her feather gone, she goes home. Her doll set by the cross brings her down again with a new feather ("You lost my feather"). With the feather on the Partner Wheel (off hand, wheel used), only a hint; not in hard mode, only a hint. (c) The Sovereign fallen (admin/under/fell, bm.dfin), TestRat fresh again: a cross by day still brings her. (d) The Dread Ember used: #dfell 0; with the count past its mark, the normal dusk roll books tonight ("Tonight is a Dread Night"), the Dread Night falls at 13000, and dawn ends it. Menus: the Handbook's "Followers met: N of <every bm:met/>" and "Places found: 6 of 6"; its Followers page title isn't inherited-bold; the wheel's "⌂ Send all home" and Cecil's "his ways" tooltip. |

Changed rows:
- `t309.js`: her meeting is now rcon's admin-style placement. She comes down, waits, says "Not yet" outside hard mode, and gives
  her feather in hard mode. The holy-helmet and bm.dfin steps are gone with those rules. t396 covers the cross and the doll.
- `t326.js`: the herald is placed with `p236l/enc/spawn` (was `enc/place`), and the test waits for her descent to end before
  right-clicking her.
- `rigpet_t.js`: the menu's ways and call buttons are matched by `menuWords` (the same rule as rigpet.menu_words: a long name
  drops "The", then is cut at its comma, then becomes the pronoun - "His ways", "Call him").
- `t396.js lean`: only the first cross and one doll respawn.

Gotchas (replace the "Hard mode hands out the Sovereign's Summons" bullet's Lightbringer half):
- (3.0p) **The Lightbringer is met only by a Golden Cross by day (once per player, `bm.lhcross`) or her doll by a cross.**
  `bm.usum` no longer brings her, and neither does a holy item. Her encounter plays a 9.5 s descent first (`bm.lzsh` > 0), and
  a click during it is dropped, so wait for `bm.lzsh` 0 before right-clicking a placed herald. `admin/reckoned` and
  `admin/unreckoned` are gone: bm.dfin no longer keeps her away.
- (3.0p) **Text lists in commands and JSON no longer inherit bold** (`nbt.unbold` adds `bold:false` to the later parts). A
  build step that string-matches a serialized component must allow a trailing `,bold:false` (phase261's crew title does).

### Piercing Blows play out on screen

| `t397.js` | 3.1a, as a regular player: the Piercing Blow SEEN - forty Champions (rcon: honours at rank III; their other blow and kid-1/2 signatures held by rcon) called with their own item beside a still zombie in full diamond (armour 20, toughness 8, 200 health): each one's Rank III move (atk.sig kid 3, phase226b) plays out on screen - no part of the model ever hidden (no `bm.prhid`), the host never moving more than ~1.5 blocks a game tick (an eased dash, no teleport), and 24.5 (14 x Might V) landing through the armour over its blows. Then Cecil, one of the seven who still vanish (KEEP): hidden, one blow of 24.5, whole again. `ONLY=celi,zib` picks. |

#### Gotchas
- (3.1a) **Only seven followers still vanish for the Piercing Blow** (King Omega, Cecil, the Glitch, the Stalker, Pistachio, Wilfrey, the Mireling). The rest assault on screen (`bm.ksw` 3 while it plays). t289's FLAV path ("they vanish") now only fits those seven; check the others with t397's (no `bm.prhid`, a tick-by-tick step under 1.5 blocks).
- (3.1a) **A step "per tick" measured over rcon:** two rcon replies can be several ticks apart. Divide the host's move by the game-time difference (`time query gametime` after each `data get ... Pos`), never by the sample count, or an eased dash looks like a jump (t397).
- (3.1a) **The converted moves wait for their follower to be free** (phase226b `free`: the trigger also needs the follower's own busy score at 0). A follower stuck in a long move of its own starts its Piercing Blow late; hold its other moves (`bm.kcd1`, `bm.kcd2`, `bm.chcd`) when you time one (t397).
- (3.1a) **The Frog and Donado now have blow tags** (`bm.fgme`, `bm.dnme`, added to atk.ME at build time) and a small move tick of their own (`p226/lite/frog`, `p226/lite/don`): their baked-pose rigs have no state machine, so the move holds `p63/<w>/anim` while it plays.

## New in 3.0o: the Sapling, the Spawner and the Cairn

### New: the Sapling (the 55th follower)

The Pale Dryad's golden apple has a pip with a heartbeat. **By day, with Kettle out,** hand **the Pale Dryad a Golden Apple**
(right-click her holding it):
- The Pale Dryad: "Ooh. A seed with a heartbeat."
- Kettle: "Can I water it?"
- The Pale Dryad: "With the WATERING can, Kettle."

She plants the pip at your feet: a little mound of earth with a golden pip in it.

- **The mound.** Right-click it: "It's growing - ready in N days." Use a water bottle on it once, and it's a day sooner.
- **Day 1: the Sprout.** It climbs out of the mound. Right-click it, and it gives you **the Golden Pip**, its summoning item.
- **It grows wherever it is:**
  - day 3, the **Sapling**: a burl head and a crown of leaves;
  - day 5, the **Tree Spirit**: all canopy, with a golden apple at its cheek.

  Each growth is a burst of leaves. The stage is yours, so sending it home or calling it from the Partner Wheel keeps it.
  It follows you further at each stage: 8 blocks, then 16, then as far as anyone. Its click box grows with it.
- **Its ways:**
  - **Rootsnare:** a foe within 9, every 10 s. Roots burst up round it: Slowness IV and no jumping for 1, 2 or 3 s, by stage.
  - **Seed Shot:** a foe 2.5-9 blocks away, every 4 s. One, two or three golden pips, 3 each. At its biggest, each pip
    sprouts a tuft of grass under the foe; it's only particles, never a block.
  - **Golden Sap:** when you're hurt and a monster is near, every 20 s. A golden drop gives you Regeneration II and a little
    Absorption, and your followers near you get Regeneration too.
- **Everything every follower has:**
  - sitting: a right-click to plop down, swaying; **sneak + right-click** to take root, and by night it slowly heals;
  - a wardrobe: the **Autumn Crown** (drawn on every stage), the **Frost** and **Twilight Crowns**, and the Gilded, Diamond
    and Netherite Crowns;
  - a rare aura, **the Golden Bloom**;
  - a shiny, **Shiny Cherry Blossom**, on every stage;
  - the Partner Wheel, the display case, Cecil's doll, the honours (Overgrowth; Taproot) and a Raid Contract;
  - an item frame: it climbs out, and its pip in the frame sprouts a day at a time into a little potted Tree Spirit.
    Right-click the frame for a burst of golden apple.
- **Pairs:** with Bender ("Good Boy, Good Soil"), Mr. Capshun ("Still Life"), Henry ("Shade Nap") and Nia ("Up the Tree").

### New: the Spawner (the 56th follower)

A dungeon spawner's pilot light, bored of making monsters.

- **The vigil.** Place a **Soul Lantern** within 3 blocks of a dungeon's monster spawner, and hold the room through three waves
  (3, 4 and 5 monsters, the vigil's own). Keep the spawner standing and stay within 16 blocks. After the third wave, its pilot
  light hops out. Right-click it, and it gives you **the Pilot Light**, its summoning item. The real spawner is never touched.
- **Feeding.** Right-click it holding one of these, and its ember changes colour:

  | Food | Ember | Minions |
  |---|---|---|
  | rotten flesh | sickly green | zombies |
  | string | violet | spiders |
  | a blaze rod | blaze yellow | blazes |

  Unfed, it's orange and makes a mix. The type stays until you feed it again.
- **Its ways.** It never fights itself; it conjures.
  - When a monster is within 10, its ember flares and a **ghost minion** pops out. It keeps two out at a time (three for 10 s
    after a kill), one every 1.5 s. The minions rush in a loose swarm, each in its own lane:
    - **Zombies** grab: 2, and Slowness III.
    - **Spiders** circle, then lunge and web: 2, and Slowness IV.
    - **Blazes** hover and pelt it with three little fireballs, 2 each, which set nothing alight.
  - A minion lasts 5 s or 3 hits, then pops into soul puffs.
  - Minions are displays: they drop no loot, start no fire and touch no block. They go when it's sent home, faints or is
    left behind.
- **Everything every follower has:**
  - sitting: a right-click for feet tucked and the flame guttering; **sneak + right-click** turns it down to a pilot light,
    with no minions, and it slowly heals;
  - a wardrobe: **Oxidised** and **Amethyst** (drawn), **Soot Black**, and the metal bars. The fed colours still show over
    them;
  - a rare aura, **the Ring of Souls**;
  - a shiny, **Shiny Gilded Cage**;
  - the Partner Wheel, the display case, Cecil's doll, the honours (Full Swarm; Pilot Light) and a Raid Contract;
  - an item frame: it climbs out, and a tiny ghost spins in its lantern. Right-click the frame for soul smoke and a squeak.
- **Pairs:** with Bender ("Herding Dog"), Mr. Capshun ("Paint-Ghosts"), Henry ("Warm Cage") and Nia ("Smoke Chase").

### New: the Cairn (the 57th follower)

A walking waystone. Its body is **copies of the land around it**; only its two amber eyes and its warm heart are its own.

- **Meeting it.** At **dusk**, with **the Gem of Creativity out**, stack **five different blocks** into a little column on high,
  open ground, and **crouch** beside it. Two amber eyes open in your waystone, and the Cairn copies itself out of the column and
  stands beside it. Your blocks stay exactly as they were. Right-click it, and it gives you **the Waystone Heart**, its
  summoning item.
- **Made of here.** Every 5 s it looks at the ground around it: 9 fixed spots, never a scan. Its 22 blocks become copies of
  the land there:
  - **plains:** grass, dirt, cobblestone and oak;
  - **desert:** sand and sandstone, with a cactus tuft;
  - **deep cave:** deepslate, tuff and amethyst;
  - **the Nether:** nylium, netherrack, nether bricks and shroomlight.

  The block under its feet can even become its head. A new land means a quick re-assembly, a block at a time from the feet up.
- **No griefing.** It never sets, breaks, places or moves a real block. Its body, the block it flings and its storm are all
  display copies, and they hurt only monsters.
- **Its ways:**
  - **Pebble Bonk:** 4.
  - **Fling:** a foe 2-7 blocks away, every 4 s. A copy of its fist block flies at it: 5, and knocked back.
  - **Block Storm:** charged, every 30 s. 18 copies of its blocks whirl round the foe in a rising vortex for 3 s: 2 every
    half second to every monster inside, pulled in. Then they slam down.
  - When it's summoned it **assembles**: its blocks fly in from the ground and snap the last bit into place.
- **Everything every follower has:**
  - sitting: a right-click to sit down heavily; **sneak + right-click** to settle into a tidy waystone, with a faint amber beam
    above it at night that only you see, within 64 blocks;
  - a wardrobe of whole palettes: **Stained Glass**, **Mossy**, **Snowcap**, and gold, diamond and netherite blocks;
  - a rare aura, **the Orbit**;
  - a shiny, **Shiny Gilded Cairn**: gold blocks and diamond fists;
  - the Partner Wheel, the display case (the whole golem), Cecil's doll, the honours (Landslide; Rockfall) and a Raid Contract;
  - an item frame: it climbs out, and the frame shows a little cairn of the land it hangs in.
- **Pairs:** with Bender ("Found It!"), Mr. Capshun ("Primary Colours"), Henry ("Warm Stone": it doesn't re-skin while he
  sleeps on its head) and Nia ("Cat Tree").

### For the build

- **Switches:** `fol5flag.py` now has SAPLING, SPAWNER and CAIRN on.
- **Phases:**

  | Phase | What |
  |---|---|
  | phase266 | the Sapling: three stage rigs on one set of displays (`fol5wire.form_pose`), the mound, growing |
  | phase267 | the Spawner: the vigil, feeding, the minion displays |
  | phase268 | the Cairn: block_display body, the sampler, the storm |

- **The Cairn's figurine and doll** use the game's own block textures by path. No Mojang textures are copied into the pack.
- **Codes:**

  | What | Codes |
  |---|---|
  | The Sapling's menu | 5800 |
  | The Sapling's wardrobe | 5820-5839 |
  | The Spawner's menu | 5850 |
  | The Spawner's wardrobe | 5870-5889 |
  | The Cairn's menu | 5900 |
  | The Cairn's wardrobe | 5920-5939 |
  | The Tailor's outfits past the 352nd | a new block, 7400-7599 (`phase103.scode`) |

- **Tests:**

  | Test | What it covers |
  |---|---|
  | `t390.js` | the Sapling |
  | `t391.js` | the Spawner |
  | `t392.js` | the Cairn |

  All three are also in t138, t145, t146, t156 and t158 (through `tools/bots/f5.js`).

### New eyes

Each new follower now has its own eyes: the Cake small glossy chocolate-chip eyes (gold dragées on its shiny), the Sprout seed dots, the Sapling and Tree Spirit glowing knot-holes, the Mimic smug keyhole cat eyes, the Cairn glowing amber gems under brow-stones, and the Spawner white-hot flame eyes.

## New in 3.0n: the Doodle Mob, the Glitch and the Cake

### The Doodle Dragon is now the Doodle Mob

Kettle has started drawing him as Minecraft's own mobs. He keeps his drawing, his save and everything he had; only his name
changes, to **the Doodle Mob**. He now has a crayon costume for each of these mobs, and each costume comes with its own moves:

| Form | Unlock: hand him (right-click him holding it) | His moves |
|---|---|---|
| **Doodle Zombie** (the new default) | rotten flesh (it also switches him back) | Grab (a hug-bite, held a moment), Shamble (a lurching lunge), Horde Hug, BRAAAINS (a groan that weakens every monster within 6), Undead Hug (Absorption and Regeneration for you) |
| **Doodle Skeleton** | a bone | Bone Bonk, Bone Arrow, Rattle, Volley (two volleys over everything within 8), Lucky Bone (Luck and Haste) |
| **Doodle Chicken Jockey** | an egg, once he has killed a baby zombie | Flap Charge (knockback), Egg Toss (sticky: slowed), Peck Peck, Stampede, Feather Fall (Slow Falling and Speed) |
| **Doodle Iron Golem** | a block of iron | Iron Fist, Iron Toss (flung into the air), Ground Slam, Big Toss, A Poppy (Regeneration II and Resistance) |
| **Doodle Axolotl** | a bucket of axolotl (he hugs the axolotl, lets it go, and gives you the bucket back) | Nibble, Bubble (slowed), Splash (weakened), Play Dead (Regeneration II for you and him, then a bubble burst), Axolotl Hug |
| **Doodle Enderman** | an ender pearl | Swipe, Blink (to the monster's back, then a strike), the Stare (frozen in place), Void Rush, Grass Gift (Haste and Night Vision) |
| **Doodle Ender Dragon** | a bottle of dragon's breath | his old moves: Claw, Crayon Fire, Stomp, Big Blaze, Warm |

- **Old friends keep the dragon.** If he joined you before this version, he stays the Ender Dragon, and that form is already
  unlocked. A new friend meets Kettle's dragon drawing as before; the moment he joins, Kettle scribbles him into a zombie
  ("I've been practising MOBS!").
- **Switching forms.** A form you've unlocked is a row in his wardrobe: pick it there, or hand him its item again. The Doodle
  Creeper and Crayon Green belong to the Ender Dragon form, and turning either one on puts him back in it.
- **Looks still apply.** Every look (the three Scales, the metals, the shiny) recolours every form.
- **His ways follow the form.** His menu's ways page shows the form he's in.
- **His click box fits the form.** It is wide for the Iron Golem and tall for the Enderman.

### New: the Glitch (the 53rd follower)

Three sprites on one screen were more than the old cartridge could draw. Use a **Glitched Cartridge** with **8-Bit Cecil,
8-Bit Leo and 8-Bit Emma all out** at once. The screen tears into coloured lines, and the leftover pixels climb out:
"H3LL0 PL4YER 0NE." Right-click it, and it gives you **A Cracked Cartridge**, its summoning item.

- **How it moves.** It never moves smoothly:
  - its poses snap, with no in-between frames;
  - frames are held, doubled or dropped;
  - its three slices desync, the head first and the slices a tick or three behind;
  - a red and cyan RGB split flickers on it, and afterimages are left behind;
  - its slices jitter sideways at random;
  - it walks in stepped jumps;
  - now and then it **rewinds** (REW on its screen, the last frames backwards);
  - every 20-40 s its whole palette flickers: DMG green, Virtual Red or INVERTED.
- **Sitting** is the one smooth thing it does.
- **Its ways:**
  - **Punch:** both voxel fists, 6.
  - **Teleport-Stutter:** a foe 2.6-6 blocks away, every 5 s. Three jittery blinks to it, then a double-fist punch, 8.
  - **Corrupt:** a foe within 7, every 12 s. An ERR cage snaps round it for 3 s: Weakness II and Slowness II.
  - **SEGFAULT:** charged, every minute. It tears itself apart (10 to every monster within 3, thrown back), then rewinds
    itself back together.
- **Everything every follower has:**
  - sitting: a right-click for a happy heap of pixels, **sneak + right-click** for a doze, dreaming in snow;
  - a wardrobe for its **CRT Bezel**: Beige 1989, Clear Purple, Atomic Teal, plus the Gilded, Diamond and Netherite bezels;
  - a rare aura, **the Dead Pixel Halo**;
  - a shiny, **Shiny Clean Signal**: gold and pearl, and its afterimages are gold too;
  - the Partner Wheel (at the end of its list), the display case, Cecil's doll, the honours (its Champion blow, Stack Overflow;
    its Piercing Blow, Frame Skip) and a Raid Contract;
  - an item frame: it climbs out, and its cartridge in the frame flicks through the channels (rest, SNOW, ERR, a smile).
    Right-click the frame for a burst of shards.
- **Pairs:** with Bender ("Good B0Y.exe"), Mr. Capshun ("Patch Notes"), Henry ("Pixel Cat") and Nia ("Warm Telly").

### New: the Cake (the 54th follower)

Queen Pearl always wanted someone to finish the cake. With **the Chef out**, hand **Queen Pearl a cake** (right-click her
holding one):
- Queen Pearl: "I am cake... I always wanted someone to finish the cake."
- The Chef finishes it, and it hops off the plate.

Right-click it, and it hands you **The Cake's Candle**, its summoning item. Without the Chef, Queen Pearl only says the cake
isn't finished, and you keep it.

- **Its ways:**
  - **Tiny Fork:** a wind-up, then a jab, 5.
  - **I Am Cake: Hop + Boop:** a foe within 3, every 12 s. A happy hop, then a frosting dollop on the foe's nose: 3 damage,
    Slowness II for 3 s, and the foe drops what it was holding.
  - **Layer Slam:** charged, every 20 s. A great bounce, then a plop: 7 to every monster within 2.5, slowed.
  - **Sprinkle Shower:** when you're hurt and a monster is near, every 25 s. A Sugar Rush for you: Regeneration I and Speed I
    for 5 s (Regeneration for your followers near you too).
  - It walks with a little hop every step.
- **Everything every follower has:**
  - sitting: a right-click to plonk down, the flame flickering; **sneak + right-click** for a doze, the hat slipped
    ("...frosting...");
  - a wardrobe of **Flavours**, each a whole drawn cake: Mint, Lemon, Chocolate, plus Gilded, Diamond and Netherite Icing;
  - a rare aura, **the Birthday Wish**;
  - a shiny, **Shiny Midnight Velvet**;
  - the Partner Wheel, the display case, Cecil's doll, the honours (Last Slice; Surprise Party) and a Raid Contract;
  - an item frame: it climbs out, and the candle in the frame goes out with a puff of smoke and relights. Right-click the frame:
    "Make a wish!"
- **Pairs:** with Bender ("Good Boy Gets Cake"), Mr. Capshun ("Party Hat"), Henry ("Cherry Thief") and Nia ("Kneaded").

### For the build

- **Switches:** `bm_build/fol5flag.py` has DOODLEMOB, GLITCH and CAKE (and, still off, the next five). With a switch off, the
  pack builds exactly as before.
- **Registry:** `fol5.py` puts the new followers in every registry, in their save-number order, after the Rat King. Each
  registry module calls it once, next to its Rat King line.
- **Art:** `fol5art.py` adapts their fol5_kit art for the game.
- **Wiring:** `fol5wire.py` holds what all seven share: registration, the doll, the faces, the sneak-sit and the frame trick.
- **Phases:**
  - phase263: the Doodle Mob's forms (phase235 calls it for his name and his wardrobe rows);
  - phase264: the Glitch, including its MOTION player;
  - phase265: the Cake.
- **Not counted by the Compass of Bonds:** the new followers aren't part of the "every other follower met" for the Keeper and
  the Rat King (`fol5.NOT_IN_COMPASS`).
- **Codes:**

  | What | Codes |
  |---|---|
  | The Glitch's menu | 5700 (5701-5709) |
  | The Glitch's wardrobe | 5720-5739 |
  | The Cake's menu | 5750 |
  | The Cake's wardrobe | 5770-5789 |
  | The Doodle Mob's form rows | 4630-4636 (in his wardrobe) |
  | The Ledger's Raid Crew page | a fourth block, 7936-7949 (`phase98.ccode`) |

- **Tests:**

  | Test | What it covers |
  |---|---|
  | `t387.js` | the Glitch |
  | `t388.js` | the Cake |
  | `t389.js` | the Doodle Mob's forms |

  t304 (the Doodle Dragon test) puts him in his dragon form for its dragon steps. t138, t145, t146, t156 and t158 list the new
  followers through `tools/bots/f5.js`, which reads fol5flag.

## New in 3.0m: the Rat King, the Keeper of Bonds' counterpart

The Keeper of Bonds weaves every bond you've made. The Rat King keeps count of them ("a debt is a bond too, if you ask me").
He is the 52nd follower, and like the Keeper he is found only once **all fifty other followers** are met. Neither of them counts
toward the other.

- **The King's Coin.** When the Compass of Bonds comes to you, its dark twin comes too: a heavy gold coin, gnawed at the edge.
  Its needle points **down**, at the very spot the compass points up at. If you already had the compass, the coin arrives the
  first time you play this version.
- **The way down.** Stand in the column under the Loom Sanctuary (the spot where the compass draws you up), hold the coin, and
  **sneak for three seconds**. The floor gives way to a rat-run, and you slide down to his **Counting House**, at the bottom of
  the world. It's a hall of gold: a throne on a heap of coins, crimson banners, and a counting table with five court rats.
  Nothing in it can be broken. **The way up:** step into the **mouse hole** in the east wall, and you're back exactly where you came down. Your followers near you come with you, both ways.
- **The audience.** He lounges on his throne at his full, imposing size, about 2.8 blocks to the tip of his crown. Speak to him:
  - **The Tribute.** "A king takes his cut." Pay one of these, once: **32 Gold Ingots**, **16 Gutter Coins**, or a
    **Golden Cheese Wheel** ("MY cheese! Where did you - never mind.").
  - **The Shell of Rats.** "One of my court has pinched my favourite coin." The thief glints, pops the coin in its cheek, and the
    five rats shuffle. **Punch the thief.** A miss costs nothing: "Pfah. Again." A new thief, a new shuffle.
  - Catch the thief and he writes you the **Royal Marker**, an IOU sealed in gold wax: "The bearer owes the Rat King one (1)
    adventure." Then he comes along.
- **His size.** He walks beside you at his own heist-boss size. His menu has **Companion Size**, which shrinks him to about
  1.55 blocks, a head shorter than you. His hitbox shrinks with him. He keeps the size you chose when you send him home and call
  him again.
- **His ways:**
  - **Sceptre Swat:** 7 to a foe within reach.
  - **Sceptre Slam:** two or more foes near, every 12 s. He rears up and slams the sceptre down: 6 to each, knocked back and slowed.
  - **The Court:** charged, every minute. A whistle, and his court rats boil up round every foe within 8 and bite twice
    (4 and 4), leaving them weakened.
  - **A Loan, With Interest:** out of a fight, every minute, a coin's worth of something.
  - **The King's Cut:** every monster you kill with him near has a one-in-three chance to pay a tithe: gold nuggets, now and
    then an emerald, and very rarely a Token.
  - **Bonds and Debts:** with the Keeper out too, you get Luck and Haste.
  - **The Royal Decree** is his Piercing Blow (Queen Ava's rank III). He drops down a rat-run and bursts up under the monster.
- **Everything every follower has:**
  - sitting (on his haunches, then counting his hoard);
  - a wardrobe for his **Cape**: Midnight, Emerald Court, Royal Purple, and the Gilded, Diamond and Netherite capes, the same at
    both sizes;
  - a rare aura, **the Golden Hoard**;
  - a shiny, **Shiny Moonlit Albino**: white fur, pink eyes, a platinum crown and a sapphire cape;
  - the Partner Wheel (at the end of its list), an item frame, the display case, Cecil's doll, the honours (his Champion blow,
    **the Royal Hoard**) and a Raid Contract;
  - pairs with Bender ("Good Boy, Bad Debts"), Mr. Capshun ("Royal Biographer"), Henry ("The Royal Mouser") and Nia
    ("Lap of Luxury").
- **The Champion's Pit:** a heist crew with a friend of his in it never draws the Rat King there (he won't fight a friend's crew).
  A Vault Ravager comes instead.

## Fix: a follower's hitbox follows its size

The owner: "a follower's hitbox shrinks while it's in companion mode". Every follower whose size changes now changes its hitbox
with it: the host mob's own box and the click box on it.
- **Apophiss and King Omega:** they already did, at Companion Size.
- **The Rat King:** Companion Size.
- **The Ophanim form:** a large box round the great wheel, a small one at companion size, and the Lightbringer's own box when the
  form is off.
- **The Bound Sovereign, Unbound:** a giant's box. It goes back to its own when Bound again.
- **Vexis:** a full-size form has a box grown to match. Companion size uses its own box.

Sending a follower home and calling it again keeps the size and hitbox you chose.

## For the build

- Everything of his sits behind `rkflag.ON` (`bm_build/rkflag.py`). With it off, the pack builds exactly as before.
- **Code:**
  - `phase262.py`: the follower, the coin, the Counting House, the audience, the King's Cut, Companion Size.
  - `ratking_pet_art.py`: the rig, faces, the shiny and the icons.
  - `compsize.resize` and `hit=`, and rigpet's `BOX_FIT`: the hitbox.
- **Menu codes:**
  - his menu: 5450 (5451-5459, 5456 Companion Size);
  - his wardrobe: 5470-5489;
  - the tribute dialog: menu 5500, buttons 5501-5503.
- **Codes:** phase173's "Back after a faint" row gets a third block from 3902 (3486-3504 is full at 50; 3505 is the wheel's Teams button).
- **Tests:** t145's stale "Vault gems" steps are trimmed (the Recruiter hasn't had that page since 3.0g).
- **Test:** `tools/bots/t384.js`. He's also added to t138, t145, t146, t156 and t158, but only while `rkflag.ON`.
- **Version:** bump `VERSION2`, and give the README section the text above.

## New in 3.0l: the Vorn walk, the Stalker crawls

- **The Vorn walk properly now.** Troopers, the Warlord and the Armada's crew were one stiff model flipped between two poses every
  4 ticks, gliding over the ground and turning in snaps (the Armada's crew didn't turn at all). Each is now a jointed rig of eight
  parts (torso, head, two antennae, two arms, two legs) driven by the ground it really covers: its feet stay planted as it walks,
  it breaks into a run when it's in a hurry, its body bobs, leans into the motion and sways over the planted foot, the shoulders
  twist against the hips, arms swing opposite the legs (the rifle or hammer arm less), the head turns back against the twist and
  nods a beat behind, and the antennae sweep back and spring after the bob. Stopping, it eases into its stance and breathes;
  setting off, its first steps ease out of it; its turns ease too. Vorn already out in a world are re-rigged the moment they're seen.
- **The Dread Night's Stalker crawls like something wrong.** Its gait now goes with the ground it covers, so every claw and foot
  plants and slides back under it (no more skating, no flicker between crawl and sprint); it hugs the ground, pitched almost flat,
  its four limbs out of step with each other in an uneven, skittering rhythm, each limb snapping forward and planting. Now and
  then its head jerks to one side with a crack and slowly comes back. Closing in, it sometimes stops dead - folded low, trembling,
  clicking - for a second, then lunges at you claws first. Its facing eases instead of snapping, and it costs the server less
  (one pass over its parts a tick instead of ten).
- **A Dread Night called after dawn now comes.** `/function bm:admin/dread_night` between 23000 and 24000 turned the clock back to
  13000, which the pack counts as a new day - so the night was booked for the day that had just ended and never fell.

## New in 3.0k: menus, tidied

- **The menus, tidied** (phase261, from the approved menu proposal). Nothing was removed: every moved button keeps its code
  and router, and `tools/menu_inventory.py --check` reports 0 lost routes.
- **Long lists come in pages**, 12 to a page (the wheel: 8 partners), with "‹ Previous" and "Next ›  n/m". Each list is still
  built as before; a pager (`p261/pg/<key>`) cuts out the page you're on.
  - Pages: the Recruiter's book, the Tailor's followers and their Auras, the Ledger's Outfits page, and the Partner Wheel's
    partners (the wheel also shows "Page n of m").
  - The page is remembered per player (`bm.pg_<key>`), so a purchase or a call brings you back to the same page. It is
    clamped to the list.
  - Codes: Recruiter 8098/8099, Outfits 7966/7967, Tailor 8450/8451, Auras 8452/8453, wheel 3440/3441. Each is routed in
    its page's own router, under that page's menu.
- **The Partner Wheel**: Chatter and Keep up moved to "⚙ Your settings" (they are also on every follower's Settings page).
- **The Rat Bank card**: the account page shows your four main balances, then Currencies ›, Deposit everything, Savings,
  Exchange, Auto-deposit, Send to a player and Community Pots. Currencies › (4094) lists all 13 currencies, each with the
  same page as before.
- **The Raid Crew page**: its title says how many are switched on. The two rules paragraphs moved into the tooltip of a
  "? How the crew works" button.
- **Follower menus use the same words**: "Call <name>" (it was "Call for <name>", "Call him over" and so on) and "Sit /
  follow" (Pearlman's was "Wait here / follow me"). 148 Sit / Send home / Call buttons that had no tooltip now have one.
  Your settings and the Particle Toggler close with "Close".
- **`menu_inventory.lint`** prints warnings in the build log: dialogs with more than 12 buttons (25 left, mostly wardrobes
  and shops, which show their whole stock) and dialogs with no way out (0).
- **Tests**: `t386` walks every page of all of the above as a non-op player. These older tests were updated for the moves:
  `t226` (chatter is now on Settings / Your settings), `t272` (Keep up on Your settings), `t220` and `t338` (Currencies ›),
  `rigpet_t`, `t163`, `t183` and `t125` ("Call <name>"). `t338` also now scans 90 offers instead of 40.

## New in 3.0j: the Handbook and tidier menus

- **The Black Market Handbook** (phase260). Everyone gets one the first time they join (tag `bm.hbgot`). The Fence sells it
  for 1 Token, and a book plus a gold nugget crafts another. Right-click it for a dialog that keeps itself up to date from
  what the pack already records:
  - **Followers met** (`bm:met/*`, with the Follower Gallery's hints for the next three unmet);
  - **Bosses beaten** and **Dungeons & heists cleared** (the story advancements);
  - **Places found** (new tags `bm.hb_*`, set the first second you're in the market, the Gutter, the Hollow Throne, the
    Undercrown or the Armada; the Loom Sanctuary counts once its Keeper is met);
  - **Currencies**: what each one is (its lore) and which traders take it (read from the trades).
  Sneak + right-click opens Your settings.
- **One Settings page per follower** (block 6100 + 11 i, its menu the block's first code). It holds Chatter, Keep up,
  Back after a faint and the aura, plus every switch that used to crowd their menu or wardrobe: forms, elements and
  giving them back, companion size, Ophanim, joke forms. Each of those is a proxy that presses the old code, in the old menu,
  through the old router.
  - "⚙ Settings" (5661) takes the chatter switch's place on every follower's menu and wardrobe.
  - The menus are reordered: the verbs first, then the follower's own actions, then Ways / Wardrobe / Settings.
- **Your settings** (5670), from the Handbook, the Partner Wheel ("⚙ Your settings") and the Particle Toggler ("« Your
  settings"). Every switch is a tag on the player:
  - Music (`bm.nomus`, which all 74 `playsound bm:music.*` lines respect);
  - Market music (`bm.nomkm`) and Ship music (`bm.noshp`), which used to be operator switches only;
  - Screen shake (`bm.noshk`, which used to be on for everyone);
  - Follower chatter (`bm.hush`, already per player) and Keep up (`bm.pwkeep`, already per player), surfaced here;
  - gear particles, which open the Particle Toggler.
- **Raid Crew page**: followers you've met without a contract, and hirelings you haven't hired, are on their own page,
  "Not signed yet (N)" (5681).
- **`tools/menu_inventory.py`** lists every button: its code, words, dialog, menu and the function its press ends in.
  - `--check tools/menu_baseline.json` lists every function a button used to reach that no button reaches now. It follows
    the proxies. gen_dp runs it after the button legend and fails the build on any loss.
  - `--save` takes a new baseline. Do that only when a button is removed on purpose.
- Tests:
  - `t380` crawls every follower's menu, Settings page and wardrobe, plus the crew page and its "Not signed yet" page, and
    checks that every button shown is routed;
  - `t381` the Handbook;
  - `t383` the per-player music, chatter and screen shake switches, with two players.
- **Scorching Heart every time:** every Arachno-Lantern kill now gives a Scorching Heart (after the first it was only a 35% chance).

## New in 3.0i: teams, transfers and tidier heists

- **Partner Wheel: Teams.** A new **Teams** button on the wheel opens three line-ups, Team 1 to 3. Each team's members are listed under its name. Press **Save who's out as Team N** to store the followers out with you right now. Press **Call Team N** and anyone out who isn't on that team goes home, then the rest are called, each their own way. The three-follower limit and the Keeper of Bonds' fourth place still apply. A member whose summoning item is neither on your wheel nor on you is skipped, with a message. (The team names are fixed: a dialog's text box can only send a number to `/trigger`, so a typed name can't reach the pack.)
- **Partner Wheel: Show and Sort.** Two switches, kept per player. **Show: All / Out now** lists every partner, or only the ones out with you. **Sort: Met order / A-Z** orders them by when you met them, or alphabetically. From 3.0i on, meeting a follower records the order. Anyone you met before 3.0i comes first, in the wheel's usual order.
- **Partner Wheel: Sit all / Stand all.** The button appears while any follower of yours is out. If any of them is standing, everyone sits; if they're all sitting, everyone stands. The label shows which of the two it will do. Each follower uses their own sit toggle, so you get their line and their seated pose. A follower who is riding something, or being ridden, is left alone.
- **Rat Bank: Send to a player.** This is a new button on the account page (Banker's Card or Teller). Pick someone online, then any currency the bank keeps (Royal Pearls included), then an amount: 1, 10, 64, All, or a typed number. Confirm, and it moves from your account into theirs, with a message to both of you. You can't send to yourself or send more than you have.
- **The Haul.** At the end of every heist, won or lost, a card lists everything you came out with that you didn't take in, plus what went straight into your Rat Bank. Each line shows its worth in Tokens, and the card gives a total. Worth comes from the Scrap Bin's buy-back (half a trader's price, or Old Barnaby's buy-backs for found gear). Currencies use the Fence's ladder: Medallion 5, Trophy 20, Lucky Token 5, Blood Crystal 1, Dread Token 100. Gutter coins use the Gutter Bank's rate of 32 to a Token. Anything nobody buys is listed without a price.
- **Bag previews.** The Backpack, Vacuum Satchel, Prime Cooler, Ore Magnet and Spirit Jar now show their contents in their tooltip. The text reads "Contains: N stacks", then the first six ("• 32× Cobblestone"), then "…and N more". It is rewritten each time a bag folds up, and each time the satchel picks something up. The bag's own description lines stay as they were.
- **Follower Gallery.** The 3D pages are computed from the roster: #49 to #51 have their own page (code 3422). Codes 3422 to 3425 are now reserved for pages, which covers up to 80 followers.
- **Pearlman's card.** Pearlman no longer hands you another Business Card on every trade. He gives one only if you have none. He checks your inventory, ender chest and cursor, any bag or shulker box you carry, your Partner Wheel (whether or not you're carrying it) and whether he's out with you. If you still have one, he says so ("You still have my card, I see..."). Lose it, and he gives you another. The statue's check now also looks in bags.
- **Wraithfire Emma in heists.** Emma's Wraithfire form, unlocked out in the world, now stays on in the vault too, and comes back out with you. Her vault self no longer drops it at the door. The other forms (the ten elemforms followers, the Lightbringer, the Gem, Cecil, KillerWatt, Apophiss) were checked and were already kept.
- **Protected ground, fixed for everyone.** Entering markets, crypts and dungeons no longer runs in the big fast loop, and no longer depends on a tag left over from before. It now has its own small function on the game's tick (every 4 ticks), alongside the exit and the lock. A Survival player standing on a protected floor near the place's marker is put in Adventure whatever tags they hold. The loops also schedule their next run first, so a run that gets cut short still comes round again.
- **The Blaze Forge.** Forge Embers and the other forge monsters no longer spawn inside the basalt columns and suffocate. Their spawn spots are now open floor, and any spot that isn't open air three blocks high sends its monster to the middle of the room.

## New in 3.0h: proper forms, clean terrain, clearer places

- **Royal Pearls for Trophies at the Royal Steward:** the Underwater Kingdom's Steward trades 4 Royal Pearls for a Black Market Trophy (the Fence no longer does).
- **The Undercrown's waves:** 12, 13 and 15 foes, 5, 6 and 7 of them Dread.
- **Signs at the Dread altars.** Every Dread altar now has a floating sign over it with the altar's name and ruin, the three followers it wakes for, and what to do: bring them and right-click the altar to summon its boss (hard mode only). Ruins built before 3.0h get the sign the next time someone comes by.
- **Signs in the Underwater Kingdom's throne room.** Two floating signs mark the side spots either side of the Tide Font: **The Royal Treasury** (right-click the Steward's barrels once a day for Royal Pearls and a gift) and **The Request Stand** (right-click the lectern for today's royal request, and bring it for Royal Pearls and favour). Kingdoms built before 3.0h get them too.
- **Dread ruins sit properly in the land.** Each ruin used to be built one block too low, so the ground closed over its floor, and hills could stand right through the court. Now its floor sits at ground level. The court is cleared of land and trees above it, the ground around it is sloped back and banked further, and nothing is left hanging over a drop. The Drowned Gate only ever cuts rock and weed to water, so it never leaves water standing above the sea.
- **Sword shrines sit flush.** The shrine was also built one block low, which left its floor under the grass with a trench one block deep around it. It now sits level with the ground, with any hillside or tree over it cleared and its edges banked. (`/function bm:admin/shrine` still builds one where you stand.)
- Already-built ruins and shrines keep their old ground. Only newly found ones get the fix.
- **Every surface structure now sits flush with the land.** The same one-block-low fault turned up across the pack. These are now level with the ground around them, and the trench that ran around each one is gone:
  - Seawatch Forts on the beach
  - the Omega Palace
  - the Ghost Ship, which now rides at its proper waterline
  - the Void Rat's Outpost and the Voidwalker's Observatory, which no longer sit sunk into their End islands
  - the Sunken Throne, which now stands on the sea floor rather than a block into it
  - the graveyards, the Frostbound Spire, the Hexbound Cathedral and Wilfrey's Keep
- **The Omega Palace settles into the dark wood.** The hills around it are cut back from its walls, nearby trees are cleared, and the ground is banked up to its edge.
- Structures already generated keep their old ground; only newly found ones get the fix.
- **Ethereal and Wraithfire forms for ten more followers**: Bender, Mr. Capshun, the Bound Sovereign, the Keeper of Bonds, the Arachno-Lantern, Leo, Celi, Democratus, and two joke forms (the Eraser's and Donado's). Hand one of them an **Ethereal Gem** or a **Wraithfire Heart** and it keeps it and takes that form. Switch the form on or off, or ask for the gem or heart back, from two new rows in its wardrobe. Every form is a proper new look, not a recolour. As with Emma's form, only the outfit, armour, weapon and accessories change colour, the eyes glow (violet in Ethereal, cyan in Wraithfire), and skin, fur and hair stay their own. The new parts move with them in every pose:
  - **Bender**: Ethereal gives crystal wings at his shoulders, a radiant halo, crystal ear tips, a crystal breastplate, saddle and greaves, a gold collar and a crystal tail plume. Wraithfire gives a great soul-fire mane, a blazing tail, flaming ears and paws, and a spiked soul-iron harness and collar.
  - **Mr. Capshun**: Ethereal gives a halo, angel wings drawn in lines of gold and a crystal quill. Wraithfire gives soul-fire hair, a scribbled-sun ring behind his head, a flaming pencil and flames at his feet.
  - **The Bound Sovereign**: Ethereal gives pearl-silver plate with gold-lit cracks, a crystal sunburst halo, crystal shoulder spires and ice-crystal horns. Wraithfire gives cyan cracks and chains, a tall crown of soul fire and fire pouring off its shoulders.
  - **The Keeper of Bonds**: Ethereal gives stained-glass wings, a crystal tiara, a gold halo set with crystal spindles and prisms floating round it. Wraithfire gives smoke wings, a wreath of soul fire behind its head and flames licking up its hem.
  - **The Arachno-Lantern**: Ethereal gives a crown of crystals where its stem was, crystal claw tips and floating crystal seeds. Wraithfire gives soul fire streaming off its top like a comet and flames at its knees; its eyes and inner flame glow in the form's colour.
  - **Leo**: Ethereal gives a crystal fin crest, crystal shell pauldrons and a crystal trident. Wraithfire gives a soul-fire crest, flaming pauldrons and a trident with tines of soul fire.
  - **Celi**: Ethereal gives an ice crown with a little moon over it, ice-crystal wings and a moon-glaive spear. Wraithfire gives soul-fire hair, orbiting soul-crystal shards and a flaming spear.
  - **Democratus**: Ethereal gives a great crystal scythe blade, a storm halo and crystal shoulder spikes. Wraithfire gives a scythe blade of soul fire, a flaming cape hem and shoulder wisps.
  - **The Eraser (joke)**: Ethereal gives a halo of glittering crumbs, big feathered wings and its name in gold. Wraithfire draws a dashed "selected for erasure" outline round it, with soul fire on top and at its heels.
  - **Donado (joke)**: Ethereal puts a little UFO halo over his head and gives him a holographic shirt. Wraithfire gives soul-fire speed lines, flaming ears, tail and paws, and a hot-rod flame shirt.
- **Pearlman's eyes** now have life in his own look and both forms: a white, a round iris (violet in Ethereal, cyan in Wraithfire), a pupil, a catchlight and a lid.
- **Pearlman's Wraithfire "Soul Broker" form**, redone clean. His own feathers, belly, beak and feet stay. He gets a tall black hat with a lit band and one tall soul flame, a crisp white collar, a long soul-fire necktie pinned with his soul gem, a sealed contract, and a black case with a lit clasp.
- **The Gem of Creativity's shiny is now "Shiny Harlequin"**: every facet a harlequin of black obsidian (starlit) and pearl white, leaded in polished gold. Its wing shards are black and pearl in turn, edged and tipped in gold, and its crown points are gold. For the first time the shiny reaches its **Wraithfire Form** too (the smoky glass in black and pearl); every other look still leaves the Wraithfire Form its own colours.

## New in 3.0g: the big fix round

- The Undercrown stands in its own lava lake, carved once: about 40 s, and it clears everything near it. Its forecourts stand on plinths, its roads cross on causeways, and other places' blocks in it are cleaned out. No outpost builds near it. `admin/under/lake` carves it again; `admin/under/nolake` skips it.
- Settling uses the dimension's own ground first: Nether outposts are never on grass or dirt again.
- The Underwater Kingdom sits at y 33 or lower, so its dome's top is at y 60. Water above the sea is cleared once round old kingdoms.
- Royal Pearls: 4 for a Trophy at the Fence; the Rat Bank keeps them (auto-deposit skips them). With Queen Pearl at honour rank III, every monster you kill has a 3% chance to give you a pearl.
- Pearlman always brings one gem you haven't bought from him yet (a cycle per player).
- Protected ground: no action-bar spam, and a Survival player inside is locked from breaking blocks, ops included. Creative players are exempt.

- **The Undercrown's combat rooms, saner.** Each wave is now counted, not 12/12/18 Dread mobs: 8, 9 and 10 foes, of whom only
  5, 5 and 6 are Dread - the rest come in enchanted diamond or netherite (nothing of it drops). The waves no longer soft-lock:
  a wave is cleared once none of its foes is left in the room for 3 seconds - however they went (another mob's blow, lava,
  despawned, carried off); a stray outside the room is fetched back in with the next wave; after 90 s the last one or two of a
  wave glow, and after 150 s they're taken and the wave is done. Stepping out of the door for a moment no longer calls the waves
  off (5 s grace).
- **The Dread bosses and the Dread Sovereign fight harder.** No single blow - nor half a second of them - takes more than 25 off
  them (THE HIT CAP; for the Sovereign 8 more for each extra fighter, 50 at most), so the final boss's sword no longer deletes
  them. Their heavy attacks are Dread now: they go through armour and its Protection (Resistance still helps).
- **The Dread Ward.** At half of its Armored pool, and again at half of its Broken one, the Sovereign wards itself - nothing can
  hurt it - and four Dread Anchors rise around the hall with its Dread Knights. Break each (four blows or arrows) and the ward
  shatters: it reels, without its Resistance, for 8 seconds.
- **Cutscenes in the light.** The Sovereign's and Admiral Vexis's cinematics no longer darken the screen, and while the camera holds
  you no Dread mob's aura or Mark can lay Darkness or Blindness on you.
- **Dread Mires** have more armour (16, toughness 10) and the hit cap (20 a blow).
- **The Statue Knights** have more health (420 Dread / 340 Vorn), armour 16 with toughness 10, a Dread slam that goes through
  armour, and the hit cap (20). A fallen knight's stone now crumbles away instead of being left in the room, and no part of a
  knight is ever left behind (any way it goes).
- **Friendly knights.** A Statue Knight woken at home (on guard or duelling you) is never burned by a Hearthfire or a Wraithfire
  Heart and takes no element from an Ethereal blow. Right-click the knight itself (not just its plinth) for its dialog ("Rest");
  sneak + right-click it (or sneak + punch it) and it's a statue in your pack again.
- **The Arachno-Lantern waits out its Blood Moon.** A naturally risen Lantern no longer leaves because nobody came near: it stays
  until the Blood Moon ends (or nobody is online). One grown from a Smouldering Gourd still leaves when it's left alone.

- No bags on a job: any bag (Backpack, Vacuum Satchel, Prime Cooler, Ore Magnet, Spirit Jar), or anything with one packed inside, is taken off a coat-checked player in the gutter within 1/4 s (incl. a bag left unfolded outside that folds back into your hands) and comes home with your gear.
- The Mirror Mage (or any heist rider) thrown off during the guardian's entrance is no longer left frozen and invulnerable.
- Spire checkpoints clear on every new plan (new heist or a failed attempt's fresh plan) and when you leave.
- Vault guardians, hard-mode guardians and pit champions are put back in their room if pushed through a wall, a doorway, into the treasury or the floor; vault guardians +0.4 knockback resistance.
- No Soul Vials in the gutter / on a heist.
- A Haul, Haul Crate or Crate Desk crate broken by hand never drops the barrel; no plain barrel drops from blocks in the gutter.
- The Rat King is a rig (ratking_art): crowned rat with cape and cheese sceptre; idle, walk, sceptre attack, Royal Decree (shockwave + Plague Rats), hurt flinch, staged arrival and death.
- Four vault halls drawn per heist: Weighing Floor (plates), Pylon Hall, Crumbling Hall, Turning Blade (admin/heist_hall_0..3, _any).
- Hard mode: ~1 vault in 3 guarded by a Dread Mire, Brood-Mire or Statue Knight (their own summons), heist-scaled, pays the pot + a find, opens the vault (admin/heist_hard_always/never/any/mire/brood/knight).
- The Recruiter no longer sells the nine vault gems; Cecil/KillerWatt/Apophiss gems and forms (Ethereal, Wraithfire) now carry through the Fixer's door; a pre-3.0g lobby gem is handed back as the item.
- Followers never turn on Wilfrey: his wither-skeleton body is skipped by every "nearest monster" selector (allies.py); every follower host now carries a shared `bm.ally` tag that friendly-fire lists skip.
- Emma's rank III Axe Roll (her area slam) only comes in her Ethereal Form.
- A mob finished off by a follower's own move counts as your kill: player loot, XP, kill counts, contracts.
- KillerWatt's tendrils no longer flicker: the worn Tendrils' two wings stop painting the same spot, and his rig's tendril pieces stand clear of each other.
- Ethereal KillerWatt always drops the Ethereal Tendrils on your first win over him, however he was brought down.
- The Gem of Creativity's Wraithfire Form is multicoloured again, in cool colours: blues, turquoise, sea-glass green and purple.
- Partner Wheel: while any follower is out, a top row with "Send all followers home", "Bring them all to me" and "Close".
- Pearlman, the follower, is now the trader's size and a full rig: idle, waddle, run, hop, sit, swim, a tip of the hat, a briefcase swing and a flinch.
- Pearlman's joke forms (right-click him holding the gem or heart; on/off and give-back in his wardrobe):
  - Ethereal, "Gem Appraiser of the Cosmos": a prismatic beam for 18; villager deals always give an emerald back and 1 in 3 a gem; Luck III.
  - Wraithfire, "Soul Broker": a soul contract for 14 plus fire and wither; every monster you kill near him pays 1-3 emeralds, and 1 in 4 a token; Fire Resistance.
- Not in this version: the new Ethereal and Wraithfire forms for Bender, Capshun, the Bound Sovereign, the Keeper, the Arachno-Lantern, Leo, Celi, Democratus, the Eraser and Donado - they are being redrawn as proper new looks.

## New in 3.0f: the Backpack goes everywhere

- **The Backpack now opens in the Black Markets and every other protected place** - the crypts, aboard the Vorn ships, the dungeons. There it takes its careful way: it unfolds only into open air over solid floor, clear of the place's own fixtures, and folding it puts back exactly that air. Only a heist still refuses it (the coat check keeps your pack in the gutter).

## New in 3.0e: the Vorn Armada in the sky, and no Mires aboard

- **The Vorn Armada now floats high in the End's sky.** The whole fleet sits at **y 150 to 245** (its hulls from about y 173 up), far above every outer island, so **no islands are cut away** to make room for it any more. The Hive-Star Coordinates' tractor beam, the Dock, the beam-out pad and rifts, the star's burn, the trials, the Statue Knights, the Mecha Rex's hangar, the music and Admiral Vexis's fight all moved up with it.
- **Falling off the fleet** is caught a couple of blocks below its underside, long before you'd reach the islands far below, and the tractor beam sets you back where you last stood (hurt, as before).
- **Existing worlds' fleet moves up on its own.** The next time the Armada is wanted, its old copy (from 3.0-3.0d, low among the islands, or 2.99's, further out) comes down first, once. Anyone aboard is carried out to where they signalled from, and its blocks go back to the void's air. Then the new one is placed in the sky. Islands the old build cut away stay cut.
- **No Dread Mires in the Armada.** They're the Dread's, not the Vorn's. None rises aboard or within 48 blocks of the fleet, and a Mire Heart can't be planted there. If one gets in anyway, it melts away. The Undercrown keeps its Mires, and the Mireling is unchanged.
- **The Brood-Mire (hard mode).** The Vorn took a Dread Mire aboard the Brood-Carrier and "improved" it: a heap of purple sacs, green-veined, covered in blinking yellow eyes, with four sucker-lined tentacles (an eye at each tip) and a lamprey maw with more eyes in its throat. It comes **only while the hive has your world in mind**: none comes once Admiral Vexis has fallen, and it returns when the hive remembers your world.
  - **Where:** the **outer End** (now and then a monster rising far from the main island comes up as one instead - one a day for each player); the **Vorn Armada** (the Bio-Wave's last wave brings one down a tractor beam, and rarely one lies in wait in a quiet hall - never a guardian's, a vault or a relic room); and **Invasion Nights** (a saucer lowers one down its beam - one a night for each player; at dawn they melt away). Never in the Nether or the Undercrown, and never in the Overworld outside an invasion.
  - **Its attacks:** the Dread Mire's grab and stab, plus an **acid spit** at range (it poisons you and leaves a slowing pool). Worn to half, three **Broodlings** burst out of it. It **melts into a bubbling purple-green goop** when it dies.
  - **What repels it:** a **Signal Jammer** switched on within 12 blocks. It shrieks, sinks and slips away, and none rises near it. Jammers now also work **in the End** (for 10 minutes). **Holding the Severed Link**, it won't rise for you.
- **Kettle now turns up on grass** (a Minecraft change had made his 'standing on grass' check always fail), **and Bender digs in grass again.**
- **Kettle can now find room to skip in among flowers** - in a sunflower plain he almost never could.
- **The Arachno-Lantern no longer gutters out while you're still walking to it** (it waits two minutes for anyone within 160 blocks).
- **Elite, Champion, Blood Moon and Dread monsters now notice you from only a little further than ordinary ones** (+25%, +40%, +40% and +50% of their kind's own range, instead of 40-96 blocks).
- **The Dread Mire is a real threat now** (and the Brood-Mire with it):
  - **Tougher:** 400 health (was 150), armour 12, toughness 8. The Brood-Mire has 460.
  - **Hits harder:** its grab and its stab each do **10 (5 hearts), straight through armour**. Protection enchantments and Resistance still help.
  - **It chases you:** risen, it slides after the nearest player within 24 blocks, a little faster than you walk, climbing 1-block steps. It strikes when you're in reach. The Undercrown's Mires (and the Armada's) stay near where they rose.
  - **It sits on the ground:** one made in mid-air settles onto the ground below, and its puddle floats a hair above the block top.
- **Brood Ichor** (its drop, with green or violet Xenite). It does what Shadow Remnants do, in the hive's way:
  - **4 used: Hive Scent.** Drink it, and for 5 minutes the Vorn's guns pass you over, nothing drops near you, and no Brood-Mire rises for you or fights you.
  - **16, sneak + used: a Brood Pod.** Plant it (sneak + use on a block) and a **Bound Brood-Mire** guards the spot. It fights the monsters that come near, spits at the ones out of reach, and keeps creepers away. Sneak + punch it to take it back.
  - **Queen Ava** takes 8 Brood Ichor for the Mireling's honour in place of 8 Shadow Remnants.
- **The Brood Mireling.** Use a Brood Ichor beside your Mireling and it drinks it: its veins go green, more eyes blink open, and the **Brood Mireling** look is in its wardrobe for good (every pose, face and sit works in it). Own the Mireling's shiny too and you also get **Shiny Pearl Brood**. **Full-Grown** in either costume, it grows into a Brood-Mire instead of a Dread Mire. Purely cosmetic.

## New in 3.0d: three dramatic deaths, the Ophanim for good, companion sizes

- **The Dread Sovereign burns up in holy fire.** Inside the Last Light, after the Divine One smites it, His light sets it ablaze. White-gold flames climb it from its feet. Each part glows white-hot, then chars black, then crumbles away into rising ash: shins, legs, sword, arms, its three pairs of wings, body and chest. The helm and its great eye go last. A final white flash and a ring of light follow, and nothing is left but ash and feathers of light drifting down while He speaks. It's timed to the old unmaking's beats, and the music, the camera and the spoils are unchanged.
- **Admiral Vexis bursts into radiant star dust.** At the end of the Unlinking, after "Show me?", light breaks out of it from within. Glowing seams crack over its chest and head, then its arms, legs and pods, while it trembles and chimes rise. Then, part by part from the feet up, it comes apart into sparkling star dust that spirals out and up. A nova flash flings two rings of star dust outward, and the dust drifts and twinkles out before the title. The Severed Link, the record and the Victor's Key arrive as before.
- **A Dread Mire melts.** When it falls, the risen worm mass sags and squashes, and its tentacles droop and sink. It slumps flat into a **bubbling pile of glossy black goop**, with bubbles swelling and popping on it for a few seconds. Then the goop shrinks into the ground and is gone, leaving its Shadow Remnants (and the Mireling's Seed, for the one who earns it) where it was. It can't be hurt and doesn't fight while it melts. The sweeps, the cross, the light and the Dread's fall still clear a Mire away at once, goop and all.
- These effects use new **death sprites**: small drawn "particles" (holy flames, embers, ash flakes, feathers of light, star dust and twinkles, cracks of light, bubbles). Each one fades away by itself in under three seconds. `/function bm:admin/dfx` shows them all.
- **The Lightbringer's Ophanim form, for good.** Once Queen Ava has honoured the Lightbringer to **rank III**, the herald's menu has a new row, **Ophanim form: on / off** (below rank III it says what it needs). When it's on, the herald *is* the Ophanim at full size, standing where the herald would be: a wheel within a wheel, full of eyes, its rings always turning on their own axes, bobbing gently, its lowest flames just clear of the ground. It still fights. Smite comes as a ray of light from the wheel's centre. The charged Ophanim doesn't grow it (it's already full size): the wheel **flares** instead, spinning twice as fast and pouring off light, and the light falls three times as before. Sitting, it sinks a little and turns slowly. The choice is kept through send-home, fainting and logging out. (The wheel is the same for she and he and in every element.)
- **Companion size for the very large followers.** A new menu row, **Companion size: on / off**, shrinks the whole rig to stand beside you (about two blocks tall, in proportion), with its hitbox to match. Attacks and stats are unchanged, it's off by default, and it's kept on you. It's on **Apophiss** (he won't be ridden at that size), **King Omega** (both about 9 blocks tall and 20 long at full size), and the **Ophanim form** (a small wheel of light hovering where the herald walks). The Bound Sovereign and Vexis already have their own size buttons. Every other follower is at most about three blocks tall, so they're unchanged.
- **The Gem of Creativity bobs gently** at rest. Its idle drifts slowly up and down about an eighth of a block, every two seconds, and its wings, halo and forms move with it.

## New in 3.0c: flat wings by default, 3D wings for screenshots

- **Worn wings no longer lag behind you.** The four wings that showed full 3D models on your back - the **Seraph's Wings**, the **Dread Carapace**, the **Wings of the Last Night** and the **Wings of the First Light** - now show as the flat elytra layer by default. The flat layer is part of your player model, so it stays with you however fast you fly. Each one has a new full-size elytra texture drawn from its own art. The Seraph's has pearl feathers, a gold leading edge, holy fire at the ends, eyes and a sapphire. The Dread Carapace has black membrane on bone with red veins, eyes and a torn, smouldering hem. The Last Night has the Sovereign's void membrane with glowing red eyes and a burning edge. The First Light has white-gold feathers banded in gold, white fire at the ends and gems of light.
- **3D wings, for screenshots.** The 3D models are still there, and they look great standing still, but a model kept on a player trails behind when you move fast (nothing can ride a player). Switch them on for a screenshot, off again to fly:
  - with the **Particle Toggler**: its menu has a new row, **3D wings (for screenshots): ON / OFF**;
  - without one: type **`/trigger bm.wings3d`** (each use flips it; the action bar says ON or OFF). The wings' tooltips say so too.
  - It's a per-player setting, OFF by default, and it's kept through deaths, relogs and new versions. While it's on, the wings work exactly as before: folded at rest, a mantle when you sneak, spread when you glide, beating when you fall. 3D wings already out in an existing world go away the moment you load 3.0c.
- **The wings as display pieces.** Hang the **Dread Carapace** or the **Seraph's Wings** in an item frame, or put them in a display case, and they show their 3D wings spread wide, as the Sovereign's wings already did. In your hand and inventory they keep their usual icons.

## New in 3.0b

- **The Particle Toggler** (the Fence, 1 Token). Right-click it for a little menu: switch off the particles your own gear gives off - **Charms** (carried charms, trinkets, relics and their auras), **Armour** (set effects, crowns, halos, hats, boots, wings and elytra trails), **Weapons** (a held weapon's idle glow), or **Everything**. Sneak + right-click flips everything at once. It's never used up, and it remembers your choice through deaths and relogs. Only your own gear goes quiet: followers, fights, bosses and the world keep their sparkle, and so do the particles that tell you something (a proc firing, a ward up, a charge building). Movement exhaust always shows, whatever you switch off: rocket boots, spring and triple-jump boots, the Squad Jetpack, the Starforged jet and the Gravitic Core's trail.

- **The Pixel Creeper** (the Arcade's Pixel Villager, 3 Dread Tokens - hard mode). A tiny 8-bit creeper, drawn by PixelLab in the Arcade's own style. It isn't a follower - no menu, no fighting, nothing to call: keep it anywhere on you (inventory, hotbar or off hand) and a little pixel creeper hops along beside you. It hops about you in small squashy hops, turns to look at you between them, hops up a step or down a drop, leaps after you when you move off, and pops back out beside you after a portal or an ender pearl. Now and then it stops, goes white-hot, swells... and lets out a tiny hiss and a puff of smoke. Only a hiss - it never explodes and never hurts anything. Put the item away, die, log out or go spectator and it vanishes in a puff (one per player, however many you carry). **Display it:** in an item frame it hops in place (and hisses now and then), and in a display case it stands on the cushion as a hopping figurine.

- **The Doodle Creeper** (the Doodle Dragon's new costume). Hand him some gunpowder (right-click him holding it) and he sniffs it, sneezes, and scribbles himself into a crayon creeper: green, square, four stubby feet, the frowny face, and every one of his expressions in creeper form. After that it's a row in his wardrobe, next to Crayon Green: on or off, one or the other. It stays on through a send-home, a faint or a relog. As a creeper his moves change too (his ways list them):
  - **Pop:** a hiss and a scribbled POP! on a monster beside him: 6, and it's blown well back.
  - **Spark Breath:** a cone of gunpowder sparks; a beat later everything in it pops: 7 each, knocked back, no fire.
  - **Fizz Stomp:** two or more monsters close: 5, and slowed.
  - **KABOOM** (charged, every minute): he hisses, crouches, swells up and flashes white, then goes off: 10 to every monster within 4 blocks, blown away. No block is ever broken, and you and your followers are never hurt. Then he scribbles himself back together, a little dizzy.
  - **A Little Spark:** out of a fight beside you, Absorption and Regeneration for you.
  - His shiny, in this costume, is a **charged creeper**: light-blue crayon swirls crackling over him. Every wardrobe look colours him too.

## New in 3.0a: the Gem's forms, and the doodles come to life

- **The Gem of Creativity, in flight.** The glints in its halo now circle it without stopping. And when the Creative Spark calls it down, it makes an entrance: high above you, a slow spiral down, twice round you at shoulder height, then up over your head. Its drop falls for you alone, right where you stand (miss it, and it's given to you).
- **The Gem's Ethereal and Wraithfire forms.** Right-click the Gem holding the Ethereal Gem: it keeps it and takes its **Ethereal Form** - diamond wings, a crystal crown, and a Prism that hits harder (7). Hand it a **Wraithfire Heart** instead for wings of soul fire: its Prism sets foes alight, and its Inspiration keeps fire off you. Its menu turns the form on or off and gives back what it holds (or sneak + right-click it empty-handed). The form stays across a send-home, and its wardrobe looks colour the Ethereal wings too.
- **The doodles, brought to life by the Gem.** Each doodle is now made real by the Gem of Creativity, with an entrance show of its own. With the Gem out:
  - **The Doodle Dragon:** with Kettle out too, hand Kettle a dye. A pencil draws him in the air, the Gem's beam strikes, crayon fills him in, out come his wings - and a roar.
  - **The Eraser:** hand the Gem paper, a fresh start. A smudge in the air, the Gem's beam, a swirl of crumbs - and out pops its old mistake, dusting itself off.
  - **The Cursor:** use a Glitched Cartridge with the Gem beside you. A glitch, a blinking I-beam, then *click*: an arrow. (With nobody beside you the cartridge only buzzes.)
  - **The Ink Blot:** with Mr. Capshun out too, hand him an ink sac. A drop falls off his pen in slow motion and splats; in the Gem's beam the puddle draws itself up, blinks, and wonders "?".
  - **The Speech Bubble:** with Mr. Capshun out too, hand him a book and quill. "LOOK AT THAT!!" types itself over his head and drifts over, swells in the Gem's beam, goes POP!, bounces twice - "AND THEN!!"
  - Without the Gem, Kettle and Mr. Capshun only give you a hint, and keep what you offered. Nothing answers a click while a show plays; when it's over, right-click the doodle and it comes along.
  - **The Pale Dryad** has an entrance now too: mushroom-light glows up through the pale moss, she rises still asleep, blinks awake and hops up.
- **The Doodle Ender Dragon.** Kettle drew his dragon again - this time as Minecraft's own Ender Dragon, the way a kid draws the final boss: black crayon pressed hard, a boxy Ender head with grey horns and spines, big glowing purple eyes with ender particles doodled round them, and great bat wings. His eyes glow at night and stay purple in every wardrobe look.
  - **Crayon Green** (a new row of his wardrobe): Kettle's very first drawing, the green crayon dragon with purple wings, kept exactly as it was - every look and face still on him.
- **The Lightbringer's Ethereal and Wraithfire forms.** Right-click the herald holding an Ethereal Gem or a Wraithfire Heart: she (or he) keeps it and takes that form. Ethereal: her smite hits harder (+3). Wraithfire: what she smites burns, and beside her fire can't touch you. Her menu's **Element** button steps through the forms she holds, and **Give back the gem & heart** returns them. Every form works as she or he, the Ophanim included - six looks in all.
- **The Undercrown, easier to reach and fairer to finish.**
  - **An open-air approach.** Before each of the Maw's mouths there's now an open forecourt, and the roads are bored on until they break into open air, so the way in is open whatever the terrain - even if the court opens on a cave. The Summons points at the court. *(The Undercrown re-forms once to take them; anyone inside is carried out.)*
  - **The reset waits for the vault.** After the Sovereign falls the Undercrown holds - no countdown - until the Victor's Key is turned in the Victor's Vault, and only then do the three minutes start. A victor with no key isn't waited for, and it never holds for ever.
  - **A smoother fight camera.** Every cutscene - the coming, each form's entrance, the Last Light - holds your view the same way, framed from across the hall: anyone too close to what's being shown glides back over the floor. You get control back the moment it ends, even if you die, walk out or log out partway through. Nobody's game mode is changed.
- **No stray spawns in the final dungeons.** Nothing rises in the Undercrown or the Vorn Armada but their own: no natural spawns, patrols or raids, and anything that wanders in is gone within moments. Their rooms' monsters stay, and so do your pets and the Undercrown's own Dread Mires.

## New in 3.0: EVERY BOND - the fiftieth and fifty-first followers, and the send-off

Thank you for playing. 3.0 rounds the Black Market off with its last two followers, a capstone for collecting them all, and a pass over the final dungeons.

- **The Keeper of Bonds - the 51st and final follower.** Meet every other follower (all fifty) and the **Compass of Bonds** comes to you, its needle pointing up. High above the Overworld's clouds, the **Loom Sanctuary** is woven into the sky: a small island of white-and-gold arches strung with rainbow threads, a great loom on its dais. Stand right under it holding the compass and a thread of light draws you up; step off the edge and you drift gently down. The Keeper waits at the loom, a cloaked weaver with smiling eyes of light, a soft blush, a mother-of-pearl robe and six shimmering rainbow wings, with fifty little motes turning round it, one for every friend you've made. Speak to it for its send-off, and the last thread is yours.
  - **Tug** (a thread yanks a foe in), **Mend** (you and every follower near you healed), **The Weave** (charged: every foe near bound in a web of threads), **Gift** (out of a fight, a small present) and **Bond**: each other follower you have out makes you stronger - Luck, then Regeneration, then (with three) Resistance and Strength - and gives your followers near it a harder hit.
  - **The Fourth Thread.** The Keeper never counts toward your limit of three followers: with it out, three others can walk with you too - four in all - and it comes whatever else is out. Calling it from the Partner Wheel and Keep up agree. (A heist's Raid Crew size is its own rule, and there it counts like anyone.)
  - **Lifeline.** Once a Minecraft day, while the Keeper is out within 24 blocks, a blow that would kill you is caught by its thread instead: you live, wrapped in rainbow threads, with Regeneration and a little Absorption, and it rests until the next dawn. Its menu shows *Lifeline: ready* or *resting until dawn*. It works like a totem, so it rests unseen in your **empty off hand** (it steps aside the moment you put anything there). With that hand full it can only catch you at the brink - two hearts or less after a hit - so one huge blow from higher health gets past it. Like a totem, it can't save you from the void or /kill.
  - **Sunlit** (its wardrobe): the Keeper lowers its hood - pearl hair combed back into a tight ponytail in a gold band, and a glowing sunburst behind it.
- **The Mireling - the 50th follower.** A little Dread Mire, all puddle and tentacles and one orange-red eye. Hard mode: slay wild Dread Mires; the fourth leaves a Mireling's Seed in its puddle, for you alone. It lashes, snares, grabs and stabs, shields you when you're hurt, lends you night vision, and while it's near, the Stalkers sometimes pass you over. Honoured to **rank III by Queen Ava**, its menu's **Grown** button lets it stand as a full-grown Mire.
- **Statue Knights.** The Undercrown's Throne Gate and the Armada's Command Lock are guarded by knights of stone that wake when the room's puzzle is solved, giant maces slamming and whirling. Fell both and the door opens - and their statues are yours to place at home.
  - **At home** (right-click a placed statue you own): **Stand guard** - it wakes and keeps its post, striking down monsters that come near (never you, your pets or your followers, and never a block); **Duel me** - a rematch, mace and all, and when it falls it gives its statue back; **Rest** - stone again.
- **The Dread Mire.** A rare shadow beast of hard mode's dark places, in all three dimensions: a black puddle that rises into a mass of worms and tentacles that grab and stab. Never in bright light, held off by crosses, gone once the Dread Sovereign falls (unless Dread Nights are rekindled), and only one a night for each player. It drops **Shadow Remnants**: mix them into **Shadow Musk** to hide your scent from the Stalkers, or bind sixteen into a **Mire Heart** - a Bound Mire that guards your base, fights hostile mobs and keeps creepers away (a puddle by day). In the Undercrown they're rarer, never in solved rooms or the boss fight - but the Sovereign can call them.
- **Dennis: Rich Seam.** Honoured by Queen Ava to rank III, Dennis gives a 1 in 10 chance that natural ground you mine - stone, dirt, sand, gravel, logs and their kin - drops twice (ores keep his Fortune V; nothing valuable or with things inside doubles).
- **Holy against the Dread.** Holy weapons hit Dread mobs, their bosses and the Sovereign harder; holy armour turns aside one in four of the Dread's and the Stalkers' armour-piercing blows, stops Mires from rising round you in the Undercrown, and makes the Sovereign's Mire summons fail.
- **The Lightbringer** descends to anyone granted the Sovereign's Summons, to help, and gains her true form: **the Ophanim**, a wheel within a wheel, full of eyes - with three or more monsters near, light falls three times on everything within 16.
  - **He or she.** The first time the herald comes to you it's a she or a he, at random; its menu's **Form** button switches between the two whenever you like, and its words follow.
  - **Light in the dark.** By night, underground or beyond the Overworld, the herald shines - every feather of it.
- **The Dread Ember** now always lets you fight the Sovereign again.
- **The final dungeons, fair and far.** The Undercrown and the Vorn Armada now stand 2.5k-5k blocks out from 0,0 (an old copy comes down once, by itself), and there's no way in but their own - the Throne Gate with the Summons, the Armada's tractor beam - and no skipping a trial: pearls, elytra, riptide, mounts or teleports into a room before its gate is open send you back.
- **Music.** The Black Market's "Members Only" now has a version for each special night - Lucky, Blood Moon, Invasion and Dread - and the Mothership ("Tractor Beam Bossa") and the Dreadnought ("The Deep Hive") have their own themes, each with an invasion-night version. Operators can switch market and ship music off separately in the server settings.
- **Armour.** The Dread Visage and the Seraph's helm simplified to the pack's square-eyed style; the Hero of Time and the 8-bit sets remodelled to be more Minecraft-y and closer to their sources.

## Also new since 2.99

- **The Backpack** (the Fence, 5 Tokens): a plain 27-slot leather bag for clogged inventories. Right-click it and it unfolds into a barrel in front of you, as the Vacuum Satchel does. Sneak or walk away and it packs back up with everything inside. Each backpack keeps its own load, so carry as many as you like. It also works in the boss dungeons (the seven Phase 2 dungeons, the Hollow Throne, the Undercrown and the Vorn Armada), where it needs open floor clear of the dungeon's works and leaves the dungeon exactly as it found it. A dungeon rebuild or reset never eats what's inside. It doesn't work on a heist, where the coat check keeps it. Bags don't go inside bags.
- **Two hidden mounts: the Atomic Rex and the Mecha Rex.** Grey kaiju with blue highlights, about 7.5 blocks tall, that you ride. They are not followers: each comes when you use its item, and you can put it on the Partner Wheel's new **Mounts** page.
  - **Riding.** Right-click the rex to climb into its saddle. WASD walks, sprint runs, jump jumps, sneak gets off. Nobody else can ride your rex. Riding, use its item (or the wheel, if the rex is on it): look ahead for the **breath**, a blue beam (the Mecha's is a laser); look down for the Atomic's **stomp** or the Mecha's **rocket fist**; look straight up to **roar**, which slows and weakens everything hostile nearby. It never harms players, pets or followers. Badly hurt, it retreats and needs two minutes to recover.
  - **The item.** Use it to call your rex, or bring it to your side if it's already out. Sneak + use sends it home. You get one rex at a time. A rex won't come into the vault, a heist, a market or a dungeon.
  - **Finding the Atomic Rex (any mode).** Something old sleeps in the deepslate, deep below zero. Keep mining there. What you find wants a storm and a lightning rod, and after that it wants fire: the kind that only flows in the Nether.
  - **Finding the Mecha Rex (the Vorn Armada, hard mode).** Three blueprints are hidden where the Armada keeps its secrets: two in its secret rooms and one in a room only an old friend can open. A Mecha Core waits in the Hive Vault, or among the Admiral's spoils the first time it falls. Then search the Flagship's antechamber for a way into its hangar, and bring all four to what's sleeping there.
  - **The Mounts page.** Open it with the Partner Wheel's **Mounts** button. It holds one rex (whistle or remote) and the **Vorn Skiff** or **Mothership**. Hold the item in your off hand and use the wheel to put it on. From the page you can call it, send it home or take it back off. Carrying the wheel counts as carrying the item, and riding, the wheel fires just as the key would.
- **The Black Market has its own music.** Come in through the vault door carrying a key, and the band strikes up "Members Only", a sly noir-swing loop with a walking bass, brushes, a muted trumpet's hook, a clarinet, Rhodes, vibes and a little accordion. It plays as long as you're inside, even if you set your key down, and stops when you leave. It steps aside for boss themes and the other area music, and never plays on a heist. It uses the game's Music channel, so your Music volume slider controls it. Operators can switch it off for everyone in the server settings (`/function bm:admin/settings`, "Market music").

## New in 2.99: THE VORN ARMADA - the Vorn's hard-mode dungeon, and Admiral Vexis

**Finding it (hard mode only).** Sabotage a Dreadnought's reactor and its vault gives up **the Hive-Star Coordinates**. Go to the End, out past the dragon's island, and use them.
- The signal goes out and a **tractor beam** answers: you are lifted into the dark for seven seconds, the title reads *THE VORN ARMADA*, and you are set down on the Dock.
- The Dock's beam-out pad (and the rifts deeper in) take you back to where you signalled from.

**The fleet.** Seven ships circle **the Hive-Star**, a blazing sphere far out in the End's void. Get too close and it scorches you.
- **Hard-light bridges** join the ships, and each one switches on only when its ship's trials are solved.
- Fall into the void and a tractor beam drops you back where you last stood, with a hard hit. Nothing is lost.
- Inside, survival players are put in **Adventure mode**, and they return to Survival when they leave.

**Eighteen trials, ship by ship:**
- **The Dock:** the gravity-lift levers (the manifest gives the pattern).
- **The Brood-Carrier:** the specimen tanks' sequence, a bio-wave, the quarantine grid (lights-out), and **the Brood-Warden**.
- **The Star-Forge:** rerouting the conduits, forge drones, feeding green, violet and cyan Xenite into its furnaces, and **the Forgemaster**.
- **The Navigator:** shooting the star-chart's constellations in order, the zero-G crossing (one wrong plate shocks you), saucer squadrons, and **the Star-Seer**.
- **The twin Dreadnoughts:** sabotage each reactor under fire by smashing its four conduits while troopers beam in, plus a wave of Vorn Guardians.
- **The Flagship:** **the Command Lock** (drop the three Command Ciphers on their slots), then **the Gauntlet**, a corridor swept by sentry lasers.
- Each guardian (the Abductor, the Warlord and the Overseer, renamed and much tougher) falls with a **Command Cipher**, a Star-Core and an Armada Key.

**Hidden rooms.** Four open only for the followers who'd know the way:
- **Zib's Lost Squad**, with Zib's Squad Jetpack: in your off hand, sneak in mid-air for a burst upward.
- **The Specimen Kennel**, which Donado sniffs out. It holds Specimen 117's Collar: your followers get Speed and Resistance.
- **The Mainframe Core**, which the Cursor hacks open. It holds the Hive Override Chip: every Vorn near you freezes.
- **The Hull Garden**, reached by the Sky Buddies. It holds the Stardust Kite: a slow fall and night vision.

Two more are classic secret rooms. Each room also gives a **Hive Sigil**, and six Sigils open **the Hive Vault** behind the helm once the Admiral has fallen.

**THE BOSS: ADMIRAL VEXIS, Voice of the Hive.** This is the second-hardest fight in the game, after the Dread Sovereign. Each phase has its own entrance, title and music, and every player's view is held on Vexis while it plays.
- **The coming (20 s):** the bulkhead seals and the bridge goes dark. The 12-block warframe kneeling at the helm lights up section by section, while the great window behind it floods with the star's red light. It stands, its missile pods open, and it roars.
- **I. THE WARFRAME:**
  - Its attacks: a plasma-cannon sweep (get a pylon between you and the cannon), missiles (step out of the red circles), a stomp shockwave (jump it) and drop-pods of troopers.
  - **Four shield pylons** turn away most of every blow. Each one glows in turn; **strike it while it glows** and it overloads. With all four down, the frame is exposed.
- **The turn (14 s):** the cockpit cracks and blows. Vexis climbs out of the wreck and rises into the air on gravity, leaving the empty shell kneeling on the deck.
- **II. THE HIVE-LINK:**
  - **Gravity wells** drag you in, then implode.
  - **The improvement beam** slows, weakens and burns you while Vexis can see you. Break its line of sight.
  - **Clones:** four of it, all firing. Strike the real one; a clone you hit bursts in your face.
  - It also calls hive drones.
- **The turn (15 s):** it turns to the window, reaches for the star, and the star's fire pours into it.
- **III. STARFIRE:**
  - **Star-flares** sweep in from the window. Shelter behind a pylon or the wreck.
  - **The solar lance:** a thin red aim line, then a burning beam.
  - **Gravity flips** throw you up and drop you, and the improvement beam is still in play.
  - At a quarter of its health it **frenzies**, then tires: strike it.
- **The fall, THE UNLINKING (30 s):** the hive screams its name and the implants burn out one by one. Then silence. It sinks to its knees and shrinks to what it was: *"...one. I am only one."*

**What its fall changes:**
- **The invasion nights end.** None is rolled, and the Fleet Beacon gets no answer.
- The Armada drifts for three minutes, then re-forms, beaming out anyone still aboard.
- **Bringing them back:** attack a Dreadnought again. Kill a guardian over your world, start a reactor sabotage, or break one of the Armada's twin reactors. *"The hive remembers this world."* The invasions return, and Vexis will rise again for whoever did it. Once you've felled it, it won't wake for you until then.
- **Spoils:** a Victor's Key, Star-Cores, red Xenite, and one of its weapons:
  - **the Starfire Lance:** a charged swing fires a bolt of starfire.
  - **the Hive-Breaker:** double damage to the Vorn.
  - **the Singularity Launcher:** its bolt becomes a small star that drags monsters together and crushes them.
  - **the Admiral's Crown:** Vorn near you are slowed.
- **The Starforged set**, the new top tier of alien gear, above the Warplate. At **the Starforge** aboard the Dock, hold a Warplate piece and carry 2 Star-Cores and 8 red Xenite. The full set gives hover-jets (a slow fall, and sneak in mid-air for a burst) and a star-shield that soaks a heavy blow once a minute.

**THE MOTHERSHIP.** The first time you fell Vexis, you also get **the Admiral's Command Module**: an upgrade for your Vorn Skiff. Use it with a Vorn Skiff Key in your pack, so you still have to gather the six skiff parts and build the skiff first. Your key becomes **the Mothership Key**: the Admiral's own skiff, bigger, darker and far more menacing. It flies faster and is twice as tough. Aboard:
- **Right-click:** the **Hive Cannon**, three beams at once.
- **Look down and right-click:** the charged TNT bomb.
- **Look up and right-click:** the tractor beam.

A red searchlight sweeps the ground beneath it, and it hums the hive's anthem.

**VEXIS, THE UNLINKED: a follower (hard mode).** The first time you fell it, **the Severed Link** is yours. It comes with the full follower checklist:
- **Its powers:** Hive-Grip, Plasma Bolt, Gravity Well, Deflector and Scout Drone. The Vorn near it hesitate, slowed and weakened.
- **Everything every follower has:** its menu, sitting, a wardrobe (six mantles), a rare aura (Starlit Orbit), a shiny, the Partner Wheel, a frame trick, a display-case figurine and Cecil's doll.
- **Duos** with Bender, Mr. Capshun, Henry and Nia, and *Old Enemies* with Zib.
- **All of its forms:** its menu's **Form** button cycles Unlinked, **the Warframe**, **the Hive-Link** and **Starfire**. All three boss forms are yours from the first fall, at a companion's size: the warframe stands about 3.5 blocks tall.
- **Full size:** fell Admiral Vexis a second time and **Size: Companion / Full** makes any of the three forms as vast as it stood against you.

**THE SERAPH'S RAIMENT, REDONE.** The holy twin of the Dreadborne set has new art throughout:
- **The plate:** pearl, with gold filigree and sapphires, an eye in a sunburst on the breast, feathered pauldrons and tassets, and eyes on the shoulders and knees.
- **The Seraph's Gaze:** a new 3D helm, with two eyed wings crossed over the face, burning tips and a burning halo set with eyes.
- **Six real wings:** wearing the Seraph's Wings, you now carry 3D wings that everyone sees. The two over your face are the helm's.
  - The two great wings fold down your back like a cloak with a burning hem and sway gently. They draw round you when you sneak, rise into a beating V as you fall, and spread wide, beating slowly, as you glide.
  - Two lower wings cover your legs.
- **New icons** for the three Seraph pieces.

**THE DREADBORNE SET, REDONE.** The Dread twin of the Seraph's Raiment:
- **The plate:** new black-and-bone armour layers with red eyes and veins.
- **The Dread Visage** keeps its original look (2.90b). It's worn by players and the Dread mobs alike.
- **The Dread Wings** are now 3D membrane wings that everyone sees, like the Seraph's. They fold as a cloak, rise as you fall and spread as you glide, and the elytra itself is cut back to a mantle beneath them.
- **New icons** for the set.

**THE WINGS OF THE DAMNED, REDRAWN.** The Wings of the Damned and their purified holy twin get new feathers: tattered black-violet flight feathers burning out in violet-to-cyan soul fire, and the holy pair in pearl and lavender with a gold leading edge and light at the tips. Both have new icons too. They stay elytra-shaped, a step below the 3D wings of the Seraph, the Dread and the Sovereign.

**FOLLOWER ITEMS, REDRAWN.** Thirty of the newer followers' summoning items now match the rest of the pack: outlined, shaded 16x16 icons. They cover Dennis through Mr. Capshun, the Kettle, Henry, Nia, the Gem of Creativity, the Gutter Gentry, the Doodles, the Lightbringer, the Pale Dryad, the three cartridges and the Sky Mobile.

**THE VORN SKIFF, REFRESHED.** The base skiff is a little sleeker, with a cleaner hull and a new green-and-white default paint.

**THE SOVEREIGN'S WINGS.** The Dread Sovereign's fall now also gives every fighter two new elytra. They have the Wings of the Damned's powers: unbreakable, flying into a wall never hurts you, sneak while gliding to drive on, and crouch then jump to be thrown skyward.
- **The Wings of the Last Night:** the Sovereign's own wings, black and full of eyes.
- **The Wings of the First Light:** Aurel's wings as they were before the dark, white fire and gold, with a holy trail.
- Both are shown in 3D on your back. If you felled the Sovereign before 2.99, you receive both the next time you log in.

**Music:** the Armada has its own soundtrack: five exploration tiers that build ship by ship, its combat tracks, and Vexis's intro, three phases, two entrances and the unlinking. Its record drops the first time you fell it.

## New in 2.98c: the Last Light - the Divine One, the Maw, and the Sovereign again

**The Divine One.** When the Dread Sovereign's last strength is spent, the dark breaks.
- A beam of light pierces the hall's dome and drags the Sovereign into it.
- Then **He** comes down through the light: the god the Lightbringer and Aurel served, robed in white and gold, about 26 blocks tall, with four great wings and a triple halo.
- He opens His wings and looks down on it. The Sovereign speaks once, and He calls it by the name it had forgotten: *"AUREL."*
- He raises His hand and smites, and the Sovereign comes apart into light, the eye last.
- *"Rest now, my first light."* Then He rises and fades.
- It lasts 28 seconds, with its own music. **Every player's view is held on what matters** throughout: following Him down, the naming, the smiting, and His departure. Then come the spoils.

**Each form has its own entrance.** When the Sovereign changes form, everyone's camera is held on it and it gets its own music.
- **The Broken (12 s):** it drops to one knee and its plate splits and bursts. Its six wings unfurl and their eyes open one by one. It roars, and you are thrown back.
- **The True (15 s):** its helm cracks and shatters, and the great eye opens. Then your camera is released, with time to reach the centre or an island before the floor falls.

**Fight it again.** Once you've felled it, it no longer wakes for you; it tells you so when you cross its hall. **Kindle the Dread Ember** and the Nights return, and the Sovereign rises for you again.

**Its Unbound form.** Fell it a second time and the Bound Sovereign remembers what it was. Its menu gains **Unbound / Bound**. Unbound, it walks beside you as vast as it stood against you, at full boss size, with its own idle, walk, kneel and attack poses.

**THE MAW: the Undercrown's entrance, rebuilt** large, menacing and impossible to miss.
- **The court:** the hidden seam is gone. In its place is a vast court whose west wall is the Sovereign's crowned helm carved into the cliff: a burning slit of eyes, horns, a crown of spikes, and chains across its brow. **The gate is its mouth**, between bone fangs.
- **The approach:** a grand red stair climbs to it over a lava moat, lined with soul-fire braziers and watched by two colossal chained knights. The Dread Tokens go on three altars at the top.
- **The roads:** paved, walled roads, hung with soul lanterns, are cut 48 blocks out into the Nether from both of the court's mouths.
- **Finding it:** a bell tolls from the Maw to anyone within 160 blocks, and the first time you come near, its name is shown.
- *(The Undercrown re-forms once to take its new entrance; anyone inside is carried out.)*

**Adventure mode in the Undercrown.** Its stone will not break: survival players inside are put in Adventure mode, and return to Survival when they leave.

**Fixed:**
- **The Partner Wheel, audited end to end.** Every one of the 48 partners was put on the wheel, called, opened, sent home and taken off again by a test player, and all 243 checks pass. The mislabels came from the slot shift fixed in 2.98b.
- **The Sovereign's Broken-form turn** played the True form's turn in its second half, floor collapse included.

## New in 2.98b: your partners, back where they belong

**Fixed: worlds from an older version saw the wrong partners on their Partner Wheel.** The wheel saved each partner by its *number* in the list of followers, and new followers had been slotted into the middle of that list. Everyone after them was renumbered, so a world from 2.94 or 2.95 read its 8-Bit Leo, 8-Bit Emma and Sky Buddies as Rufus, Henry and Nia.
- **The repair:** the wheel always kept the actual summoning item you put on it. The first time each player logs in to 2.98b, every slot is checked against the item it holds and the partner goes back to its own place. You'll see *"Your partners are back in their own places on the wheel."* Nothing is lost: any item that belongs to nobody is dropped at your feet.
- **Golden dolls** you'd set down had the same problem: a doll could give another's gift, or drop another's doll when punched. Each one is re-tagged by the doll it shows.
- **For good:** the wheel's and the golden dolls' order is now frozen, and new followers only ever join at the end.

## New in 2.98a: the Undercrown's soundtrack

**The Undercrown has its own score now, scored for strings:** solo violin, a violin section, cellos and an **electric violin**. Everything is in F minor and built on the Dread Sovereign's own motif, so when the boss's music comes it is where the dungeon was heading. It grows darker and fuller the deeper you go.

**Six tiers** follow the trials you've solved:
- **I. The Descent** (the Hall of Chains and the Frozen Ward): a drone, far-off chains, a tolling bell and a heartbeat. The solo violin carries the Sovereign's motif, low and slow.
- **II. The Hexed Dark:** a cello pulse, a hex melody, the monks' choir, and a theremin sliding in the dark.
- **III. The Drowned Deep:** driving low strings, drums, organ and ship's bells. The electric violin enters from far off.
- **IV. The Throne Gate:** full drums. The electric violin takes the lead, and the violin cries the Dread's theme three times, once for each Shard.
- **V. A Thousand Eyes:** held breath. A ticking, the eye's tritone, whispers and the electric violin's wails, with one great swell.
- **VI. The Last Door:** the final battle. Bells, the great organ, the full choir and double-kick drums, with the violins in octaves under the electric violin. Once, the light breaks through: the motif in F major on a single violin.

**Fights** have their own tracks: **The Thralls** in the upper wards and **The Dread Knights** from the Drowned Ward down. The Echoes and the Sovereign keep their own music. After the Sovereign falls, **Aurel** plays once.

**Smooth transitions:** every track shares one tempo and one grid. A new tier comes in on a phrase boundary under a 2-second swell (a reversed cymbal, a riser and a timpani roll), so it sounds like the same piece turning a page. A fight cuts in on the next bar with its own impact, and hands back through the swell. The Nether's own music is silenced inside the Undercrown.

**Fixed:** the game's "inside the Undercrown" check was off for half of every second.

## New in 2.98: THE UNDERCROWN - the final dungeon, and the Dread Sovereign

**Hard mode.** Beat all three Dread bosses (the Malevolent Snowbeast, the Watchful Witch and the Chomping Sawshark) and a voice speaks: *"You broke my three. Come, then."* You receive **the Sovereign's Summons**, a compass that, in the Nether, points to the Undercrown. Elsewhere it spins.

**The story.** Before the Lightbringer there was another herald of the Divine One, the first and the brightest: **Aurel**. He was sent down into the Nether to keep the dark from rising. He listened to it too long, and the first light went out. What wore what was left is **the Dread Sovereign**. It was chained beneath the Nether, and a warden was set over it: the Hollow King. When you broke the King, the lid slid, and the Dread rose. The three Dread bosses were the Sovereign's hands: fear, hunger and war. The books in the Undercrown tell the rest.

**The Undercrown** is the largest dungeon in the game: 224 x 224 blocks, the full height of the Nether, cut into its rock. From outside it is only a seam of crying obsidian in a cliff. Carry the three Dread Tokens to it and it opens.
- **The Hall of Chains:** a shaft 80 blocks deep, with colossal chains over a lava pool and floors of tinted glass. A spiral stair inside its walls leads down past three wards, gated below each one.
- **Three wards, each sealed by the followers its Dread boss demanded:**
  - *The Frozen Ward:* Pistachio, Celi and Tullius.
  - *The Hexed Ward:* Cecil, Apophiss and King Omega.
  - *The Drowned Ward:* Emma, Bones and Queen Pearl.
- **Follower sigils:** a follower's emblem is set in the floor, with its name above. Lead that follower onto it, and sit it there when a door needs two. Anyone's followers count.
- **Inside the wards:**
  - the Frozen Falls (strike the targets in the order fear arrives);
  - an ice bridge over a lava lake;
  - the inverted Hexed library (hex sigils);
  - a serpent crawl and an ossuary;
  - a warship of the Underwater Kingdom hanging in chains over the lava, where you ring the Kingdom's Song on its bells;
  - waves of Dread Thralls and Dried Drowned.
- **The Echoes:** at the end of each ward, the echo of its Dread boss rises. Beat it for its **Crown Shard** and an Undercrown Key.
- **The Throne Gate:** drop the three Crown Shards on their sockets.
- **The Stair of a Thousand Eyes:** the walls are eyelids. When the eyes open, anyone who moves is seen: Darkness, a wound, and Dread Knights step out of the walls. Move while they're shut.
- **Hidden rooms**, opened by followers nobody is promised. Each holds a relic, a Black Seal and a chest:
  - **the Last Light** (the Lightbringer): the Dawnshard;
  - **the Lantern Crawl** (the Arachno-Lantern; a pitch-dark maze): the Lantern's Wick;
  - **the Erased Archive** (the Eraser rubs out a painted-over wall): the Page of Unwriting;
  - **the Chainmaker's Forge** (Bender): the Sovereign's Chain, a whip;
  - **Nine Lives** (Henry and Nia, through the cat-flap): the Ninth Life;
  - **the Ossuary of the Unbound** (Wilfrey): an Unbound Knight's Helm.
- **Two classic secret rooms**, and **the Sovereign's Hoard** behind the throne, opened after the fall by six Black Seals.

**The Dread Sovereign** kneels on its throne, about 11 blocks tall, until someone crosses the hall.
- **Its entrance (20 seconds):** the battle door slams and the dark falls. Its six chains burn one by one and the Wellsprings kindle. It lifts its head and speaks, the chains snap, and it rises from the throne, drags its greatsword up off the floor, raises it, and roars with its wings flung open. It has its own music.
- **Armored:** it slams (jump the shockwave), sweeps (get behind a pillar), lunges, drags you in with its chains, and calls Dread Knights. Six Wellsprings on the pillars mend it until you shatter them.
- **Broken:** its six wings unfurl, every eye in them open. It throws homing bolts, pulses its heart in rings (stand between them) and gusts you back. It also uses its three's own moves: the Snowbeast's ice volley, the Witch's curse circles and the Sawshark's whirlpool. Shoot out all six wing-eyes and it crashes down, its heart open.
- **True:** the helm shatters, showing one vast red eye. The hall's outer floor falls into the lava. It sweeps an eye beam (get something solid between you, or hold up the Dawnshard), roots you in place and calls the dark. Every 40 seconds another island falls. At the end it frenzies, then tires, and the eye shuts: strike it.
- Each form has its own pool of health, scaled to how many fight it. Each has its own music (the turns too), and its record drops from the ashes.

**When it falls:**
- **The Dread Nights end.** None comes, and the Dread Bell will not ring.
- **The Dread Ember**, from its ashes, kindles them again. Kindle it again to end them.
- Everyone who fought it gets **the reckoning**, so the Lightbringer is no longer to be found.
- Its spoils: **Sovereign's Edge** (a greatsword whose full swings cut a void arc), **the Black Crown**, **the Heart of the Dread** (once a day it keeps you standing), a Victor's Key and its record. A second win brings *Aurel*, an elegy for the first light.
- After three minutes **the Undercrown comes apart and is rebuilt**: everyone inside is carried out, and every block, trial, sigil and chest is reset.

**The Bound Sovereign** (the Sovereign's Eye, hard mode, the first time it falls) is what's left of it, bound to you by its own chains. It comes with the full follower list.
- Its powers: Cleave, Eye Bolt, Chains, Dread Ward, a Vigil out of a fight, and the Dread near it are weakened.
- It pairs with Bender, Mr. Capshun, Henry and Nia, and, if she was ever yours, with **the Lightbringer** (*The First and the Last Light*).

## New in 2.97: seven new followers - the Doodles, the Lightbringer and the Pale Dryad

Each one comes with the full follower list: a menu and its ways, sitting, a wardrobe (three colours, then gilded, diamond and netherite), a rare aura, a shiny form, the Partner Wheel, a frame trick, a display-case figure, Cecil's doll, the Champion blow and Piercing Blow, a Raid Contract, and a pair with Bender, Mr. Capshun, Henry and Nia.

**The Doodles** - the Gem of Creativity's makings, out of Kettle's and Mr. Capshun's drawn world. Normal mode. *(Since 3.0a the Gem brings each one to life with an entrance of its own: see "New in 3.0a" for how to meet them.)*
- **The Doodle Dragon** (Kettle's Dragon Drawing): Kettle drew him in crayon. He claws, stomps and breathes **crayon fire** - a scribbled red, orange and yellow flame that sets monsters alight - and once a minute lets out a Big Blaze. Out of a fight he keeps you warm (Fire Resistance).
- **The Eraser** (The Eraser's Lucky Crumb): the Gem's mistake - it can unmake, and it's very sorry about it. A pink eraser in the classic blue-and-white paper sleeve. It rubs monsters out, bounces on them, and once a minute UNMAKES one; every blow **leaves pink crumbs on the ground** for a few seconds. Out of a fight it rubs out your troubles (poison, wither, slowness and the rest). Mr. Capshun is terrified of it.
- **The Cursor** (The Cursor's Mouse): "the player's hand". It clicks, SELECTS a monster (it glows and weakens), DRAGS them in, and turns into an hourglass - LOADING... - freezing everything near, then hitting them all. Out of a fight: Undo.
- **The Ink Blot** (A Little Ink Pot): a glossy drop of blue-black fountain-pen ink spilled from Mr. Capshun's pen - his pen's gold nib still stuck in its head, standing in its own splat - and a shapeshifter - a fist to punch, a pen nib to spike, a splash of ink in their eyes, a shield round you.
- **The Speech Bubble** (A Blank Caption Card): Mr. Capshun's narration, come to life. It fights in comic sound effects - BAM!, POW!, and when it puffs itself up, KRAK! and ZAP! - raises the alarm ("!") when monsters close in, and thinks ("...") to inspire you.

**The Lightbringer** (The Herald's Feather) - **hard mode only**, and only before you face what stands behind the Dread. A herald of the Divine One: translucent, in white and gold with royal blue and purple, a halo and a staff of light. By day, in the open, wearing something holy (anything a Golden Cross has made holy), she may come down to you. She smites monsters with pillars of light (the undead hardest), blesses you when you're hurt, wards you and your followers with her wings, and prays over you out of a fight. **She loves it when you wear holy things**: beside her you heal, and her smite, blessing and prayer grow stronger.

**The Pale Dryad** (A Glowing Mushroom): a little spirit of the Pale Garden, all blue and orange mushrooms, who **glows softly at night**. Find her in a Pale Garden at night and offer her a mushroom. She swipes, puffs drowsy spores, bursts roots up under monsters, heals you and your followers, and blooms for you out of a fight.

**Eye shines, fixed:** on several faces the white shine in the eyes was mirrored, so it sat on different sides of the two eyes. Both eyes now catch the light on the same side - Emma (and her KillerWatt look), Celi, Leo, Democratus, Queen Ava, Queen Pearl, Ashur, Bloo, Batty, Eggbert and the Malevolent Snowbeast.

## New in 2.96e: square Buddies

- **The round Buddies are blocks now**, like a slime or a vanilla mob's head, each with its face across the front: Bubbles and her little one, Dessa's bulb, Chase, Limer, Chico, Zapper's body, Spike's hub and Grace's head and body. Their pixel-shaded coats and drawn faces stay. Robo is unchanged.
- **Cheferoni** is a square pizza, filling his slab right out to the crust.
- **Grace's eyes** are black with a little white shine. Her wide white eye from the drawing is now her startled face, and she only wears it when she's surprised.

## New in 2.96d: the Gem's Buddies, blockier and closer to the drawings

- **The blocky look:** every Buddy except Robo now has the pack's blocky style. Their round shapes are built from a few chunky, rounded-block layers, like a vanilla mob's head, instead of many thin slices. Their coats are pixel-shaded in small square cells, like a block's texture, instead of smoothly airbrushed. Their faces stay as drawn. Robo is unchanged.
- **Grace:** her wings are broad and swept back, tapering in steps out to the tip. Her long beak curves down, and her crest is a fuller fan of feathers swept back off her head.
- **Chase** is one gummy now, as in the original art: his lower half is his head turned upside down. It's the same round shape under his face, with its three lobes hanging down where the top's stand up He floats a little above the ground, has no nose, and one eye is a little bigger than the other. No mole by his grin. His lobes go round his middle like an octopus's tentacles: three on top and three below, spread evenly round him and splaying outward, so none hangs limp in the middle. He has no separate arms; the lobes under him do the job, waving when he's happy and reaching out when he tackles.
- **Zapper** is no longer a lightning bolt. He's an unevenly rounded little body with broad, jagged lightning spikes all the way round, every one its own size, and pale blue glints between them. Two of the spikes are his arms. When he zaps, his left arm stretches out into the long zigzag bolt from the drawing, the one he uses to touch the light bulb and light her up.

## New in 2.96c: together - riding Bender, the night cuddle, and two very different cats

- **Riding Bender.** Out with Bender, Mr. Capshun, Kettle or the rat mercenary will now and then hop up onto his back and ride along, astride him with their legs down either side. Their seat rises and falls with his back through every walk, run and jump, and turns as he turns. Only one rides at a time, and every so often they hop off for a walk.
  - **They hop off** before he uses a charged move (Good Boy!, Rage!), and when he sits, digs, sniffs out treasure or swims. When things are calm again, they climb back on.
  - **Right-click a rider** to sit it: it gets down and sits.
- **The night cuddle.** With Bender, Henry and Nia all out together at night, everything calm and you close by, there's a chance every second that they lie down together. Bender flops down asleep, and Henry and Nia curl up one on each side of his chest, all three facing the same way. They breathe, purr and snore. If you go to bed near them, they settle at once.
  - **They wake** at morning, when a monster comes near, when you walk off, or when you sit one of them.
  - A hidden achievement goes with it: *A Dog and Two Cats, Asleep*.
- **Nia is the gentle one now: a support follower.** She almost never scratches; her only blow is a soft swat at a monster that has just hurt her.
  - **Comfort:** while you're hurt in a fight, she purrs against you, healing you and your followers nearby.
  - **Guardian Curl:** when you drop to a third of your health, she runs to you and curls round your feet (Regeneration II, Resistance II, Absorption II).
  - **Bell Chime:** her charged move, every 45 seconds. It heals you and your followers, and makes the monsters round her glow and slow without hurting them.
  - **Shoo:** a soft hiss that pushes monsters back without harming them.
  - **Starlight:** at night, it soothes your followers near her.
  - **Her pairings:** every pairing of hers now looks after you (Regeneration always, never Strength), now and then soothes your other followers, and her trios lean the same way.
- **Henry has flair, and a temper.** Now and then he bites instead of swiping.
  - **Nine Lives Flurry:** his charged move is a choreography, like Bender's Rage. He leaps onto a monster's chest: swipe, feint, rake, bite. Then he backflips onto the next monster (up to three), lands, and struts off with his tail high. You get Luck II.
- **Dog Pile (Henry and Bender).** With Bender beside him, Henry's charged move becomes a double act. He springs onto Bender's back and rides him into the fight, swiping at whatever Bender charges into. Then he leaps off onto a monster for the finish, and Bender bites it at the same moment. Bender holds his own charged moves while they do it.
- **No clipping:** every seat and the cuddle are fitted by measuring each character's real model against Bender's in every pose, so no part sinks into another.
- **The Gem's Buddies:**
  - **Chase, reworked** (and redone again in 2.96d, to match the art).
  - **Spike:** the green smudge is gone from his face.
- Henry's and Nia's paws and tails no longer dip below the ground in their swipe, pounce, loaf, lying and kneading poses.

## New in 2.96b: Creative Forms, redesigned

Each of the twelve now has an outfit of their own, made for who they are, worn on their real model. It goes on while they walk beside the Gem of Creativity and comes off a few seconds after they part. It stays on through every pose, face, form and look. The drawn characters wear drawn pieces, flat and in their own style.

- **Fishy, Rainbow Fin:** a betta's tail flowing out behind his tank, and fins sweeping up off his shoulders.
- **Batty, Prism Wings:** his own wings turned to stained glass, with their bones as the lead; a prism on a gold chain.
- **Eggbert, Golden Yolk:** a Fabergé egg. His shell is ruby enamel with a gold lattice and pearls, his spots are set sapphires, and a jewelled finial sits on top.
- **The Count, Starlit Gentleman:** a midnight opera cape strewn with stars and lined in red satin, with a high collar; a starlit band on his topper.
- **Mr. Capshun, Full Colour:** drawn in his own ink lines and coloured in: a red beret and a blue neckerchief.
- **Kettle, First Sketch:** drawn in crayon: a paper crown and a scribbled hero's cape.
- **The Sky Buddies, Aurora:** in their pixel style, the aurora's ribbons in the sky behind them and stars twinkling round the moon.
- **Emma, Dream Petals:** a crown of flowers, and fairy wings of great pink petals swept back behind her.
- **Queen Ava, Living Tide:** a train of living water from her shoulders, pooling behind her, and a necklace of shells and pearls.
- **Democratus, Painted Reaper:** a garland of marigolds round his shoulders, and marigolds tucked in his hood.
- **KillerWatt, Rainbow Current:** his lightning running through every colour, with rainbow current crackling down his arms.
- **Queen Pearl, Pearlescent:** two strands of pearls at her collar, and a pearlescent overskirt in three tiers with pearls along each hem.

## New in 2.96a: the Gem's face

- **The Gem's emoticons are on its face now.** Each one is lit on the gem's front facet, white with a dark outline so it reads over the swirl. No line of text floats over it any more.
  - **Its faces:** `:)` `c:` `:3` `o3o` `^-^` `:o` `;)` `:D` `owo` `<3` `;(` `D:` `:c` `T_T` `>:(` `>:o` `:|` `-_-` `zZz` `u_u` `\o/` `*o*`, and new: `o.o` `O.o` `o.O` `o.e`.
  - **They follow its mood:** an angry face in a fight, worried when you're hurt, sleepy when it sits, a heart beside you, and a new face now and then when it's idle.
## New in 2.96: Rufus for keeps, Henry and Nia, the Gem of Creativity and the Gutter Gentry

Seven new followers. Each one has everything a follower has:
- sitting poses;
- a wardrobe of six looks (including gilded, diamond and netherite) and a rare aura;
- a shiny look;
- a frame, a display-case figurine and a doll from Cecil;
- the Partner Wheel, a Raid Contract, and Queen Ava's Honours (a Champion blow and a Piercing Blow);
- a pair with each of Bender, Mr. Capshun, Henry and Nia.

- **Rufus Gnaw, rat for hire, for keeps.** The old mercenary is a full follower now, and his contract never runs out: use the Mercenary Contract once and he signs on for good.
  - **Payday:** from his menu, pay a week's wages into his purse (4 Tokens for 7 days). Each new day he takes a day's wage. **Paid today:**
    - his blows hit 30% harder and he's tougher;
    - you get Luck;
    - he scavenges twice as often;
    - his charged **Payday Volley** is his to use.

    **Unpaid**, he grumbles, but he stays and fights.
  - **Ranks by days paid:** Veteran at 7 and Captain at 28. Each adds health and harder blows.
  - **How he fights:** Crossbow, Blade, Dirty Trick (a smoke bomb) and Scavenge (he hands you things he found).
  - **Bonds:** pairs with Bender, Mr. Capshun, Dennis, Leo, Tullius, Emma and Cecil. Trios: **Soldiers of Fortune** (Leo, Tullius), **Odd Jobs** (Bender, Capshun) and **The Heist Crew** (Dennis, Pistachio).
- **Henry, the black cat** (red collar, silver tag). He's found in a village at night, watching you; offer him a fish and he's yours.
  - **How he fights:** Swipe, Pounce, Hiss and Black Cat's Luck (Luck II for you).
  - **Purr:** out of a fight, Regeneration and Absorption.
  - **Night Prowler:** by night his blows hit harder, and you see in the dark beside him.
- **Nia, the tortoiseshell, in loving memory.** On a clear, starry night with Henry beside you, a bell rings in the grass, and there she is. She was always waiting for him. Stroke her and she stays, and her bell is yours: "In loving memory of Nia".
  - **Bell Chime:** Regeneration II for you all, and the monsters round her glow.
  - **Knead:** out of a fight, Regeneration and a bite to eat.
  - **Her special pairs:**
    - **Emma:** every 30 s she curls up in Emma's lap and a shower of petals heals you all.
    - **Queen Ava:** every 30 s a glowing tide heals you all, and you can breathe underwater.
- **Henry and Nia's bonds:** they have a pair with every follower, like Bender and Mr. Capshun. They also have eleven trios:
  - Two Cats and a Dog (with Bender);
  - The Night Court (Emma, Cecil, Henry);
  - The Autumn Court (Emma, Cecil, Nia);
  - The Wild Pride, The Gentle Giant and The Night Hunt (with Bloo);
  - The Queen's Garden (Emma, Ava, Nia);
  - Playdate and The Midnight Romp (with Emma and Bender);
  - Emma's Cats (Emma, Henry, Nia);
  - The Fishbowl Standoff (Fishy, Henry, Nia).
- **The Gem of Creativity.** It made every Buddy there is.
  - **Getting it:** walk with **Mr. Capshun, Kettle and Emma** at once (the trio **The Creative Spark**), and the Gem comes down out of the sky to you, once.
  - **It feels in text:** an emoticon on its face changes with its mood: `:)` `c:` `:3` `o3o` `^-^` `:o` `;(` `>:(` `<3` `-_-` and more.
  - **Conjure:** it fights by conjuring its Buddies in 3D (Grace, Robo, Zapper, Dessa, Bubbles, Chase, Limer, Chico, Spike, Cheferoni). Each one pops out of a sparkle at a monster with its own attack.
  - **Masterpiece (charged):** three Buddies at once.
  - **Prism:** a flash off its facets at anything close.
  - **Inspiration:** out of a fight, Haste and Luck for you.
- **The Creative Forms.** Walk the Gem beside one of its Buddies and that Buddy takes on a creative form: it sparkles in the Gem's colours, and the two of them give you something nobody else does. The Buddies with a form are Fishy, Batty, Eggbert, the Count, Mr. Capshun, the Sky Buddies and Kettle. Emma, Queen Ava, Democratus, KillerWatt and Queen Pearl have one too. And Bender just chases its sparkles (**Fetch the Rainbow**).
- **The Gutter Gentry, reformed: Batty, Eggbert and the Count.** The Gem made them too, but the Gutter made them outlaws, and you're their second chance.
  - **Getting them:** each win over the Gutter Gentry leaves one of them a Calling Token: Batty's first, then Eggbert's, then the Count's. Use it and he answers.
  - **Their chibi costume:** each has one, as his second form (from the menu).
  - **Batty:** Bite, Screech, Wing Gust and Night Flight.
  - **Eggbert:** Claw, Goo (thrown), Ooze Spill and Yolk.
  - **The Count:** Cane, Bloblings, A Gentleman's Duel and Noblesse Oblige.
  - **All three at once:** **The Gutter Gentry, Reformed** gives you Strength, Speed and Luck. Every 20 s the Gentry also ambush the monsters round you.
- **Adventure mode across the whole Gutter.** The den, the lobby before a heist starts, a crewmate left waiting: anyone in survival there is put in adventure, so nobody can dig through the vault's walls. You're back in survival when you leave.
- **Fixed under the hood:**
  - The Fixer's Ledger, the Recruiter and the Tailor ran out of button codes with the new followers; each has a new block now.
  - Recoloured animated textures (the Gem's looks and shiny) now keep their animation.

## New in 2.95f: Emma's Axe Roll

- **Emma's Piercing Blow is now the Axe Roll.** She dashes in, leaps into the air in a tucked somersault with her axe held overhead in both hands, and slams it down on the monster: 14 armour-piercing damage. Anything standing round it is caught in a shockwave of petals (4 more).
- Her two aerial specials (Crescent Dive and Petal Waltz) are unchanged.

## New in 2.95e: blows that suit who's swinging them

- **Not everyone vanishes for the Piercing Blow any more.** The fighters go in where you can see them, on their own poses, landing the same 14 of armour-piercing damage in several blows:
  - **Bender: Savage Maul.** He pounces, claws the monster four times, then clambers up onto its head and chomps on it.
  - **Leo: Shield Bash.** A bash of the shield stuns it (it can't move or hit back for a moment), then he runs it through with the trident three times.
  - **Bloo: Feral Frenzy.** A pounce, a frenzy of claws, and a roar over it.
  - **Bones: Death Roll.** His jaws clamp on, and he rolls it, thrashing.
  - **Democratus: Reaper's Toll.** The scythe comes down through its guard and reaps it on the backswing.
  - **The Chef: Order Up!** He tenderises it with a flurry of whacks, then serves the finisher.
  - **Tullius: Hook and Broadside.** He harpoons it and drags it in, runs it through twice, and finishes it with the blunderbuss, point-blank.
  - The ones who vanish still do, because it's who they are: Omega's ghastly realm, Cecil's shadows, the Stalker's dark, Pistachio through the walls, Wilfrey's grave, Mr. Capshun's eraser, Kettle's hide-and-seek.
- **The Partner Wheel shows each partner's summoning item** as a little icon beside their name.
- **Kettle is now exactly as tall as Mr. Capshun.**
- **Fixed:** every signature move (Emma's Crescent Dive, Leo's Shield Charge and the rest) skipped its very first moment, so the wind-up pose and sound never played. They play now.

## New in 2.95d: Kettle, the first Buddy

- **Kettle** is the very first Buddy the Gem of Creativity ever made: a tall stick figure, flat as a drawing, and the embodiment of childlike simplicity and fun. He isn't a narrator and he doesn't know he's in a game. He just wants to play.
- **Finding him:** on a sunny day in a meadow, plain, flower field or cherry grove, he comes skipping by now and then, bouncing a ball off his head. Hand him a **sheet of paper** and he folds you **Kettle's Paper Plane**: use it to call him, and sneak + use for his menu. He turns up three times as often with Mr. Capshun beside you.
- **How he fights (the way a kid plays):**
  - **Tag:** "you're it!" The monster is slowed, weakened and lit up.
  - **Paper Planes:** three at a time.
  - **Kickball:** the ball bounces on to the next monster.
  - **Cartwheel:** he cartwheels into a monster and sends it flying.
  - **Jump Rope:** when a crowd gathers round him, he trips them up as he skips.
  - **Recess! (charged):** every monster nearby is tossed into the air, and you and your followers get Speed II and Jump Boost.
  - **Let's Play!:** out of a fight, he tags you for Speed and Jump Boost.
- **Sketch & Play, with Mr. Capshun:** you get Speed, Jump Boost and Luck. Every 20 seconds Capshun sketches a toy over a monster for Kettle to play with: a ball bounced on its head, a kite that lifts it off its feet, or a slide it tumbles down and away. Kettle also has bonds with **Fishy** (Fish Out of Water) and the **Sky Buddies** (Cloud Watching).
- **Everything a follower has:**
  - he sits cross-legged, or lies back watching the clouds;
  - his wardrobe is **Crayon** (red, blue, green, gilded, diamond, netherite), and his rare aura is **Playground Chalk**;
  - a shiny look (**Shiny Sidewalk Chalk**);
  - a frame, a display-case figurine and a doll from Cecil;
  - the Partner Wheel and a Raid Contract;
  - Queen Ava's Honours: his Champion blow is **Tag Team**, and his Piercing Blow is **Hide and Seek**.
- **Fixed under the hood:**
  - Some per-player records (who comes back after a faint, which of Cecil's dolls you've unlocked) kept one bit per follower in a single number, and a 32nd follower would have overflowed it. They now spill into a second number.
  - Two new build checks catch the mistakes that slipped past before: a number too big for a score, and a time check missing its clock. Either one stops the pack from loading.

## New in 2.95c: the Piercing Blow

- **Every Champion of the Tide** (a follower honoured to rank III by Queen Ava) learns a second signature move that **goes straight through armour**. In a fight, every 18 seconds, they vanish (their whole model, regalia and all), come back at the monster's back, beneath it or above it, and land one blow of **Rend**: 14 damage, scaled by their Might (24.5 at Might V). Armour and shields don't stop it, and neither does the half-second a monster is untouchable just after being hit.
- **Each one does it their own way:**
  - **King Omega** dives into the ghastly realm and lunges out of it beneath the monster.
  - **Cecil** veils himself in shadows and strikes from inside them.
  - **Emma** slips into sea-spray. **Celi** drops out of a whiteout above.
  - **KillerWatt** pours himself into the ground as current and erupts under his prey.
  - **Apophiss** rises from the earth as a shadow. **Dennis** tunnels up, pick first. **Wilfrey** climbs out of a grave.
  - **Mr. Capshun** erases himself and redraws himself behind it. **The Lantern** snuffs his flame and re-lights there.
  - **Bender** is simply too fast to see. **The Sky Buddies** come down out of a thundercloud.
  - The rest each have their own way too.
- Your Champions already have it. The Champion's announcement names it for any made from now on.

## New in 2.95b: the ones who shine, and KillerWatt as he really is

- **Glowing again:** **KillerWatt** (he's living current), the **Sky Buddies** (sun, star and storm), and **Cecil in his Ethereal or Wraithfire Form** all shine by themselves again, day or night. Back in his own robes, Cecil is lit by the world as before; his eyes still glow. **Emma's Ethereal Form** still shines too. Followers already out in your world pick this up within a second or two.
- **KillerWatt, in character:** he's Democratus's successor, the pure embodiment of his sin: all the depravity with none of the conscience, a parasite who takes living things over through his current. The shard on his chest was cut from Democratus's scythe, and before that from the Ethereal Gem that Emma's family kept. His lines with Emma now play it that way. He covets her light and she won't flinch. **Sparks Fly** keeps its bonus, but the bonus comes from the friction between them, not from affection. Emma's **KillerWatt look** is now the mark left by a possession she threw off. His lines with **Democratus** (who sees his own anger with nothing left to answer to), **Apophiss**, **Cecil** and **Bender** were rewritten to match.

## New in 2.95a: followers lit by the world, and every room that isn't a fight can be skipped

- **No more glowing followers:** the Chef, King Omega, Ashur, the Neighbor, Pistachio, Cecil and the Arachno-Lantern were as bright at midnight as at noon. They now take the light of wherever they stand. The only parts still lit are those meant to glow: Cecil's eyes and the Lantern's pumpkin head. Followers already out in your world are put right within a second or two.
- **Skip any room that isn't a fight:** the Ledger's **Skip this room** button (and the "Stuck?" offer in the chat as you walk in) now works in the game and event rooms too, not just the puzzles. That covers the Button Dash, Shooting Gallery, Girder Climb, Tall Grass, Pipe Plaza, Block Temple, Block Party, Red Light Green Light, Rat Says, Whack-a-Rat, the Coin Scramble, the Bumper Brawl, the Minecart Run, the Rat Rave, the Storm Vault, the Enchanted Grove, the Vorn Landing, the Stalker's Ward, the Void Garden and the Hollow Reliquary. It still costs the crew a try and isn't allowed on your last one. A skipped room is left as its own finish would leave it: the Stalker's creakings gone, riders off the carts, Block Party's floor and the Brawl's ring put back.
- Fights still can't be skipped, since beating the enemies is the way on. Nor can the den, the vault, the Fork, the Throne's coffer or a room that's already open when you walk in.

## New in 2.94z

- **The Tailor:** Mr. Capshun's and the Sky Buddies' pages didn't open, and nor did Bones's or the 8-Bit trio's. Their buttons now work.
- **Bender's RAGE!, chomp by chomp:** he chomps the first monster in the chain **3 times** before backflipping to the next, then **once** on each after. Fully honoured by Queen Ava (Vitality, Bulwark and Might all V), it's **5 chomps** on the first and **2** on each after. The chomps come half a second apart, so each lands in full. While he's on a monster, his own wolf bite no longer slips in between.
- **Adventure mode on heists:** a raider who set off from inside a Black Market could be dropped back into survival in the vault, because the market's "you've left the market" check ran as they arrived. It now leaves raiders alone, along with anyone in the Lounge, the Locker Hall, a ship or the Kingdom.

## New in 2.94y: new art, relics worth more, Dread Tokens from Dread mobs

- **Redrawn as vanilla items are** (16 × 16, a dark one-pixel outline, lit from the top left):
  - the **Dread Token** (a skull struck on crimson in an iron rim) and the **Ravenous Heart** (a fanged maw, dripping);
  - the five **alien weapons**: the Ray Gun's green bulb, the Vorn Plasma Blaster, the Shrink Ray's narrowing pink emitter, the Growth Ray's flared red dish, and the Tractor Beam's violet orb;
  - the **Smuggler's Waytoken**, now a rat in profile inlaid in silver on brass.
- **The Wings of the Damned** have their own look, worn and in your inventory: a charred membrane on bone ribs, with soul fire at the torn tips. **Purified**, they become the Holy Wings: white feathers in rows, a gold leading edge and gold-tipped feathers, with a faint pearl sheen.
- **The Dark Auction's relics** (Auroral Crown, Brass Wing Scroll, Rat Familiar, Bloomwalker Boots, Showstopper Charm, Market Crest Scroll) now scrap for **a Trophy and 2 Medallions** each, up from 3 Medallions. That's as much as it can be while staying under their backroom price, so buying one to scrap never pays.
- **Dread mobs** now have a **5% chance to drop a Dread Token** when you kill them. Looting doesn't change the odds.

## New in 2.94x: the Smuggler's Waytoken

**The Fence** now sells the **Smuggler's Waytoken** (3 Medallions; 2 on a Lucky Night): a brass token that takes you to a Black Market of your choosing, and back.
- **Stamp it:** use it inside a Black Market. It's stamped for that one, and its description says which ("Stamped: the Black Market at X, Z"). Sneak + use it inside another market to restamp it.
- **Go:** use it anywhere in the Overworld, the Nether or the End, and you're on that market's doorstep. The token remembers where you were.
- **Come back:** use it again at that market, and you're back where you were, on the same block and facing the same way.
- Each token keeps its own stamp and its own way back, so you can carry a few, each stamped for a different market. If you're riding, you're set down first. The token doesn't work on a heist or in the pack's own worlds (the Gutter, the Hollow Throne).

**Fixed:**
- **Heist guards on Blood Moon and Lucky Night heists** dropped emeralds, charms and Tokens: dressing them for the night gave them the night's loot. Their drops are now a guard's again. They keep the night's look and strength, and the Crimson Ledger still heals you on every kill.
- **Opening a hidden passage** in a heist (the two cracked bricks) put the bricks in your pack. The wall still crumbles, but nothing drops.
- **Coming back from a heist** at negative coordinates set you down one block over, sometimes inside a wall. It's the right block now.

## New in 2.94w: Keep up fixes

- **Sending a partner home with Keep up on** (from the Partner Wheel, their menu, or anywhere else) brought them straight back, as if they'd got lost. Now they go home and stay there until you call them.
- **A partner who faints with Keep up on** no longer gets "*... got lost*". Their own comeback after the faint brings them back, as before.

## New in 2.94v: the attack kit, the rest of the way

- **The Frog with Mustache, Donado and Wilfrey** fight with their own bites, and now those bites land with the same impact as everyone else's: a burst of crits in their colour and the heavier hit sound.
- **Leo's Guard:** when you're hurt with monsters near, Leo used to snap to your side. He now **dashes** to you, shield up, the same smooth glide as the others. That was the last instant teleport in a follower's fighting. The Stalker's blink behind its prey stays on purpose: it's a horror.

## New in 2.94u: how followers fight

Every fighting follower now fights with more weight and more style.
- **Blows land harder:** every follower blow gives a short **hit freeze** (their animation holds a beat on the impact), a burst of crits in their own colour, and a heavier hit sound.
- **No more blinking across the field:** followers who used to teleport onto a monster (Bloo's pounce, Bender's bound, Bones' torpedo, Queen Ava's flit, Emma's Falling Star) now **dash** there: a quick, smooth glide that you can follow, with a trail behind them. They stop just short of the target and never pass through walls.
- **Alternate swings:** 20 followers now swing their ordinary blow one of two ways, at random. Dennis brings the wrench overhead; Democratus brings the scythe down; Bones thrashes; Leo and Celi stab overhand; and so on. Both swings use poses the follower already had, and land on the same beat.
- **Signature moves:** each fighter now has a move of their own, which they use every so often in a fight. Each one has a wind-up, a strike and a recovery. Follow-up blows land at least half a second after the first, so each hits in full.

| Follower | Move | What it does |
|---|---|---|
| Emma | **Crescent Dive** | In her Ethereal Form: she swoops to a monster up to 14 away, cleaves it, and glides back to you |
| Emma | **Petal Waltz** | In her Ethereal Form, with 2+ monsters near: she dances from one to the next, slashing each, then rises and slams down in a ring of petals |
| Leo | **Shield Charge** | Charges in behind his shield: a bash (slowed), then the overhead smite |
| Celi | **Lunge and Vault** | A spear lunge across the gap (slowed), then she vaults back off it |
| Democratus | **Reaping Whirl** | With 2+ monsters near: he spins, the scythe drawing them in and cutting them three times, then a great sweep |
| Apophiss | **Coil and Strike** | Coils, strikes from range (poisoned), then lashes with his tail all round |
| Ashur | **Fire Wheel** | Cartwheels through the line to the farthest monster, burning all she passes, and erupts where she lands |
| Cecil | **Staff Twirl** | Rings of magic orbit his staff, then a beam blasts his foe and those beside it |
| KillerWatt | **Storm Leap** | Leaps onto a monster and slams down: a shockwave all round, then a roar |
| Zib | **Orbital Strike** | Aims at the sky; a beam comes down on his target and those beside it |
| Tullius | **Anchor's Away** | Throws his harpoon, reels himself in, thrusts, then fires the blunderbuss in a cone |
| Fishy | **Tidal Bubble** | With 2+ monsters near: bubbles lift them, then thunder slams down all round |
| Dennis | **Mother Lode Rush** | Charges in with a whack, then slams the ground in a burst of gold |
| Pistachio | **Silver Service** | Glides in with a slap, then wails (all round, weakened) |
| King Omega | **Soul Glide** | Glides in on the dark, claws, then sweeps soul fire all round |
| The Chef | **Kitchen Fury** | Charges in: two cleaver whacks |
| The Neighbor | **Grand Finale** | With 2+ monsters near: he conducts, builds to a crescendo, and the final note blasts all round |
| Queen Ava | **Riptide** | Rides the current in, strikes, then the tide crashes all round |
| Queen Pearl | **Royal Twirl** | Twirls in, flicks, then a proclamation all round (slowed) |
| Bloo | **Savage Leap** | Leaps in with a withering swipe, then roars (all round, weakened) |
| The Stalker | **Night Hunt** | Sprints in on all fours, rends, then screams (all round, darkness) |
| The Arachno-Lantern | **Ember Pounce** | Leaps in and stomps, then flares embers all round (set alight) |
| Bones | **Death Roll** | Charges in with a bite, then rolls with it, twice |
| Mr. Capshun | **Ink Rush** | Dashes in with a brush swipe, then flings a splat of paint all round |
| The Sky Buddies | **Storm Front** | Gather a storm and a drizzle, then a beam comes down on the target and those beside it |
| 8-Bit Emma | **Super Stomp** | Powers up, jumps onto a monster, and stomps all round |
| 8-Bit Leo | **Dash Slash** | Dashes in: a slash, then a second all round |
| 8-Bit Cecil | **Hex Bolt** | Draws a hex, then blasts his target and those beside it |

A follower doesn't start their signature move while sitting or in the middle of another move, and their own moves wait while it plays.

**Fixed:** the Frog with Mustache now holds his sword in his front foot. It stands up beside him and follows the foot when he hops, swims and sits. It used to hang in the air off his side.

## New in 2.94t: shiny followers

Like a shiny in Pokémon: every follower has a **shiny look**, a rare colouring all their own (Emma's Shiny Lilac Gown, Apophiss's Shiny Albino, Bloo's Shiny Rose Pelt, KillerWatt's Shiny Ultraviolet, and so on).
- **Finding one:** now and then (one summon in a hundred) a follower you call turns up **trying something new today**. You get a burst of sparkles, "✦ Shiny! ✦" on screen, and a line from them about it. The shiny look goes into their wardrobe for good, and they're wearing it now. Change back any time from their menu.
- A follower whose shiny look you already have doesn't roll again. Shiny looks are **never sold**: the Tailor and Goldtooth don't stock them.
- **A shiny follower glitters:** a few gold motes around them, and now and then a star, whatever else they're wearing.
- **The Follower Gallery** shows a gold ✦ beside each follower whose shiny look you've found.
- Admins: `/function bm:admin/shiny_next` makes your next summon a shiny one.

## New in 2.94s

- **Keep up, for partners frozen in unloaded chunks:** a partner left in a chunk that has unloaded (you pearled, sailed or portalled away) used to be frozen there, unseen. With **Keep up** on, they now despawn and come back to your side, under the same rules as before: once you're on the ground or in water, in survival or adventure. You'll see "*Emma got lost - back at your side...*". The frozen copy goes home by itself if its chunk ever loads again, so you never get two.
- **Queen Pearl's cake line**, again: "*Darling, I never go ANYWHERE without cake. There's a slice in my handbag - don't tell your mother.*"

## New in 2.94r: the Follower Gallery

A Pokédex of partners, opened from the **Partner Wheel's** page with the new **Gallery** button.
- **The list:** every follower in the pack, numbered #01 to #32, with how many you've met. Ones you've met show in their own colour. Ones you haven't show as **???**; hover for a hint where to look.
- **View in 3D:** eight at a time, as their own figurines (from their real models), about 1.4 blocks tall, in an arc in front of you. Each turns slowly on a turntable with its number and name above it. Followers you haven't met stand as **dark silhouettes** under "???". A page stays a minute, or until you open another.

## New in 2.94r: more bonds

**Bender** now has a pair with every follower, and so does **Mr. Capshun**. There are seven more pairs, and three new trios. They follow the same rules as the old ones. A pair forms when the two are out together, within 16 blocks of each other, with you close by. It has a hidden achievement and an introduction the first time, then banter now and then. A trio needs all three at your side, and one trio runs at a time.

**Bender + ...** Tullius *Ship's Dog* (Water Breathing, Dolphin's Grace) · the Frog *Frog and Dog* (Jump Boost II, Speed) · Wilfrey *The Gentle One* (Regeneration, Hero of the Village) · Pistachio *Ghost Dog* (Night Vision, Luck; a biscuit every 30 s) · King Omega *The King's Good Boy* (Resistance; the undead burn) · Ashur *Hot Dog* (Fire Resistance, Speed) · the Chef *Table Scraps* (a bite to eat every 20 s; both heal) · the Neighbor *Howl Along* (Speed, Jump Boost) · Queen Ava *A Dog for the Palace* (Water Breathing, Regeneration) · Queen Pearl *Spoiled Rotten* (Luck, Speed; cake every 30 s) · Bloo *Hackles Down* (Strength, Speed) · the Arachno-Lantern *Chase!* (Fire Resistance; embers every 10 s) · 8-Bit Cecil *A Wild Dog Appeared* (Haste II, Luck) · 8-Bit Leo *Pixel Hound* (Strength, Resistance) · 8-Bit Emma *Press A to Pet* (Speed, Jump Boost II) · the Sky Buddies *Chasing Clouds* (Jump Boost II, Slow Falling).

**Mr. Capshun + ...** Celi *The Ice Queen's Chronicle* · Zib *First Contact* · Cecil *The Wizard's Biography* · KillerWatt *Shocking Twist* · Leo *The Hero's Journey* · Democratus *A Dark Chapter* · Tullius *The Ballad of the Drowned Knight* · the Frog *The Frog Prince (Unauthorised)* · Donado *The Collar Tag Chronicles* · Pearlman *Product Placement* · Wilfrey *The Gentle One's Tale* · Dennis *Dig Deeper* · Pistachio *The Butler Did It* · King Omega *Epilogue* · Ashur *Plot Heat* · the Chef *A Recipe for Adventure* · Queen Ava *The Lost Queen* · Queen Pearl *The Regent's Gossip* · Bloo *The Beast of the Old Songs* · the Stalker *A Horror Story* · the Arachno-Lantern *A Spooky Tale* · Bones *Jaws, but Nice* · 8-Bit Cecil *Retcon* · 8-Bit Leo *Sprite Work* · 8-Bit Emma *Fan Art*. (Each gives its own buff. The full list is in `phase219.py`.)

**More pairs:** Tullius + Bones *Shark and Sailor* · Queen Ava + Bones *The Kingdom's Guardian* · Fishy + Bones *Natural Predators* · the Chef + Pistachio *Below Stairs* · Dennis + Pearlman *Weighed in Gold* · Zib + Donado *The Away Team* · the Sky Buddies + the Arachno-Lantern *Harvest Moon*.

**New trios:**
- **The Haunting** (King Omega, Pistachio, Wilfrey): Night Vision, Resistance and Regeneration. Every 15 s the undead round you are laid to rest.
- **The Tide Court** (Queen Ava, Tullius, Bones): Water Breathing, Conduit Power, Dolphin's Grace and Strength. Every 20 s a wave throws the monsters back.
- **The Market Guild** (Pearlman, Dennis, Pistachio): Luck II, Haste II and Hero of the Village, plus your cut, an emerald, every minute.

## New in 2.94q: the Partner Wheel's "Keep up"

A new switch on the Partner Wheel's page: **Keep up: on / off** (off at first).

- With it on, a partner left too far behind (or stranded in another dimension) still goes home, but comes back to your side once you're **on the ground or in water**, in **survival or adventure**.
- It waits while you're gliding, falling, riding or in creative. You'll see "*Emma fell behind - back at your side once you're on solid ground or in water.*"
- It only applies while you still carry the partner's item, or it's on your wheel. Put the item away and they stay home.
- In a heist, a partner still waits outside the vault, as before.
- Switched off, it's the old way: "*...couldn't keep up and went home.*"
- (2.94s) A partner frozen in a chunk that has since unloaded comes back too.

Also in 2.94q:
- **The Scorching Arachno-Lantern** is five times as common in hard mode: 1 in 500 Blood Moon spawns under the open sky, up from 1 in 2,500. Normal mode is unchanged. Its spawn rules were checked again: a Blood Moon, the Overworld, under the open sky, not in water, one at a time.
- **Queen Pearl's** answer to "Did you bring cake?" now makes sense: "*Darling, I never go ANYWHERE without cake. There's a slice in my handbag - don't tell your mother.*"

## New in 2.94p: the Prime Cooler's auto-convert

**Use** the Prime Cooler to cycle it: **gathering** (Prime cuts nearby fly in) -> **gathering and AUTO-CONVERT** -> **off**, and round again. Sneak + use still opens it.

- **Auto-convert** turns every two cuts of any kind (Prime Beef, Porkchop, Mutton, Chicken...) into one Token, about once a second. An odd cut waits in the cooler for its pair. It glows while it's on.
- It works from your inventory or your off hand.
- **Fixed:** a single cut flying into a cooler (or a Vacuum Satchel) that already held one of the same kind could be lost. Both now merge the stacks correctly.

## New in 2.94o: the raid reward overhaul

Rare finds rise with the tier now (a Tier V heist is 10-15 minutes), with three promises on top. Per raider, per won heist:

|                  | I   | II  | III | IV  | V   | was |
|------------------|-----|-----|-----|-----|-----|-----|
| Rare find        | 6%  | 8%  | 10% | 13% | 16% | 5% flat |
| Legendary        | 3%  | 4%  | 6%  | 8%  | 10% | 3% flat |
| **Mythic**       | 1%  | 2%  | 3%  | 5%  | 7%  | 1% flat |
| Aura             | -   | -   | 2%  | 4%  | 6%  | 0.8 / 1.5 / 2.5% |
| Boss summon      | -   | -   | 3%  | 6%  | 10% | 1 / 3 / 5% |
| The tier's gear  | 8%  | 10% | 12% | 15% | 18% | 6-10% |
| BM Medallion     | -   | -   | 8%  | 20% | 35% | 5 / 12 / 22% |
| BM Trophy        | -   | -   | -   | -   | 5%  | 1.5% |

Gutter Coins a share at Tiers IV and V are half again (8-12 and 11-15). At Tier V a mythic comes about once in fourteen
wins - three hours or so.

- **No duplicates.** A rare, legendary or mythic find gives the one of its pair you haven't found yet; the tier's gear, a
  piece you haven't had from a heist; an aura, one you don't own. Once you have them all, any.
- **Bad-luck protection.** Every won Tier IV or V heist without a mythic counts. After 20 in a row, the next one brings a
  mythic for certain. The count shows at the end of each Tier IV-V win ("Mythic luck: 4/20").
- **Your first Tier V win of the day** brings a legendary at least: if the haul has no legendary or mythic, one is added.
- **Raid Odds** in the Ledger: the Office, then the Codex, then Raid Odds - the table, your mythic count, today's bonus.

## New in 2.94n: fixes

- **The Arcade's own props face the room** in every market. A summon takes no rotation, so the arcade cabinet, the Warp
  Pipe and the ? block always faced south - right only in a market laid out that way, edge-on in any other. They're turned
  to the market's facing now, and props already standing turn themselves round the next time the market is patched.
- **Followers in the dark.** Ava, Queen Pearl, Bloo, the Stalker, Bender, Bones, Mr. Capshun, the Sky Buddies and the 8-bit
  trio were drawn at a fixed brightness - as bright at midnight as at noon. They're lit by the world now, like Emma, Cecil
  and the rest (only the Arachno-Lantern's lit pumpkin still shines).
- **No breezes in the Flooded Vault.** Its guard can no longer be a breeze (a Vault Hexer comes instead), as in the rooms
  with drops.
- **"THE FIXER'S HATCH"** sign in the Tinker's Bench and the Apothecary was inside the hatch's top gold block; it sits
  on top of it now.

## New in 2.94m: Emma's Easter eggs

- **A hug for Cecil.** When Emma and Cecil are both out with you, idle and close, with no monster near, Emma may (rarely)
  throw her arms round him: a side hug at his left, one arm across his chest and the other round to his back, her head on
  his hood. Cecil is put out at first ("Personal space, Emma!"), then gives in, glances aside and blushes. It's rare: about
  one second in 600 while they idle together, then not again for half an hour.
- **Her KillerWatt look.** Call KillerWatt while Emma is with you, or Emma while he is, and a jolt arcs between them. She
  comes out of it in his green and yellow, with four lightning tendrils off her back. It's hers for good from then on: on
  or off in her wardrobe ("KillerWatt look"). Until then the row only hints at how to get it.
- **"Frik you!"** Hit too often in quick succession (about five blows), Emma rounds on them: an angry face, "Frik you!" in
  a bubble over her head and in chat. Then not again for 30 seconds.
- **Panic.** At a third of her health or less she may panic: wide eyes swimming with tears, a wobbling wail, a line in
  chat (then not again for 20 seconds).

## New in 2.94l: chips or tunings, tool chips, the Eject Button, plainer 8-bit meetings

- **Glitched Cartridges are one a follower, and spent when used.** Since every follower needs their own, every won heist
  (any tier) now finds one one time in five, for every raider. (It was one in twenty.)
- **An 8-bit follower who glitches in is plainly a new follower to recruit.** When 8-Bit Emma, Leo or Cecil tumbles out
  of a cartridge, your screen says "8-BIT EMMA APPEARED! / Right-click her to recruit her", a "▶ PRESS START -
  right-click to recruit" sign hangs over them, their model glows in their colour, and chat says what to do. The sign
  goes once they join you.
- **Chips or tunings, never both.** The 8-bit chips and Vesper's tunings overlap (damage, speed, luck, mining), so one
  weapon or tool takes one or the other. A chip won't go into an item Vesper has tuned, and Vesper won't tune an item
  with a chip in it. Each one tells you how to clear the item: Vesper unbinds his tunings for every token back, and an
  Eject Button pops the chips out.
- **The Eject Button** (the Pixel Villager, 1 Dread Token): press it with a chipped weapon or tool in your off hand. Every
  chip comes out and goes back to you as a chip, with its lore line and bonus gone. The button is used up.
- **Chips for tools**, from the Pixel Villager, onto a pickaxe, shovel, hoe or axe in your off hand: the **Speedrun Chip**
  (+6 mining efficiency, 3 Dread Tokens), the **Warp Zone Chip** (+1.5 reach, 3) and the **Lucky Block Chip** (+2 luck,
  4). Weapon chips stay on weapons and tool chips on tools. An axe counts as both.

## New in 2.94k: a clean-up of the last two days

- **The 8-Bit Serpent King has his own battle theme**, as an old cartridge would play it (two pulse channels, a triangle
  bass, a noise kit) - and it's a record: his first defeat always gives it, then one in five.
- **Dome raids are clearer.** Every crack has a sign over it ("⚠ CRACK - right-click to seal") that shows through the walls;
  while the dome leaks, the Dome Heart glows red with a sign over it saying how to mend it.
- **Adventure mode in the Underwater Kingdom.** Survival players inside the dome can't dig up the royal halls; you're back
  in Survival as soon as you leave.
- **Z-fighting, pack-wide.** A new build pass (zfix.py) finds faces of a model that share a plane and show different
  pixels, and brings the smaller one forward a hair. Models with visible z-fighting went from 2,899 to 118.
- **The Chomping Sawshark had the Soul Serpent's name.** Both used the `ss_` prefix, so one boss's body and textures
  overwrote the other's. The Sawshark is `sk_` now.
- **Clipping:** the Snowbeast's arms no longer swing into its head (the slam, the roar); the Arachno-Lantern rears up and
  out, not through its own pumpkin.
- **Followers sit down, lie down and get up in steps.** Every part used to swing straight to the new pose, so a head
  could leave its shoulders on the way. Three blended in-between keys now carry them there (every rigged follower).
- **The Stalker's crawl and sprint are rebuilt.** Each claw and foot is solved onto the ground: planted through its
  stance, lifted forward in an arc. No more floating or sinking.
- **Bender (and every wolf follower) leaves Wilfrey alone.** His body is a wither skeleton, and wolves hunt skeletons.
  Champions, the 8-bit trio and every rigged follower's abilities skip him and Omega's Risen too.
- **The Nimbus bed** no longer moves your spawn when you click it by day (or with monsters near); its spawn is only ever
  its owner's; a broken one drops nothing.
- **Exploits closed:** the Void Storm's rifts (a shard every pass), the ? Block (picked up and set down: Tokens forever),
  the Tide Raiders' scales (dropped even when a breach's end cleared them), the forge and observatory bosses (a win when
  merely led away), the Eruption and Void Storm survivor rewards (only for those through half of it), the 8-Bit Serpent
  King (back at once; now five minutes), the Crescent bought back from your off hand.
- **The Dread altars** rest one at a time (not every ruin of that kind in the world), hint only for your own trio, and
  the boss bar starts each fight in its own colour.
- **The Arcade's props** only go down in the Overworld, the Nether and the End; only their owner picks them up; a Warp
  Pipe picked up and set down pairs again properly.
- **Fixed:** the Tidal Charge and Ethereal Step stopping after a block when you looked down; the Crescent's own wave
  setting off another; the Void Mantle setting you a block off at negative coordinates; the Dread Carapace forge
  sometimes not taking the plate or wings; mending a whole dome or paying while it wasn't loaded; Wilfrey's pixel costume
  (his body showed through); a Champion's regalia floating over a pixel costume; a big last blow on the 8-Bit Serpent
  King paying nothing; another player taking your glitched 8-bit encounter; the Partner Wheel's recall setting a partner
  over a drop or past a wall; Bones stuck behind a reef; a pixel costume's sit playing only its last frame.

## New in 2.94j: fixes, a recall, and tougher Dread bosses

- **The Partner Wheel calls everyone back.** Sneak + use the wheel and every partner of yours out in this world comes to
  your side at once, in a ring round you (8 seconds between). Handy when they're stuck behind a wall, sitting, or a floor below.
- **The Sky Buddies have a pixel costume.** All four of them on one 16-bit sprite drawn from the painting, idle, drifting,
  resting and flaring. A Glitched Cartridge used beside them unlocks it; it's a row in their wardrobe.
- **The Dread bosses are tougher.** Health to the cap, armour toughness, and Resistance II at all times: the Soulreaver
  shredded them.
- **The enrage is a frenzy.** At half health a Dread boss can't be hurt for 16 seconds, and sigils open under everyone near
  and burst a moment later. It's magic, so armour won't help: keep moving. Then it tires for 7 seconds, still and open.
  Strike now.
- **The altars rest.** A Dread boss beaten, its altar sleeps a full day (20 minutes) before it wakes that boss again, so it
  can't be farmed back to back. Right-click it to see how long is left.
- **The altars hint.** Stand by one and its words and its three hollows tell you who it waits for, then "Right-click it",
  as the Serpent's Seal does. It stirs as the three come near.
- **MissingNo. is rarer** (one kill in 64, was one in four) and **never touches a currency**: no item made as a currency
  (Tokens, Medallions, Trophies, Gutter Coins, Royal Pearls, Dread and Omni Tokens, Blood Crystals, Xenite...) glitches up.
- **Bones swims underwater.** He follows you down instead of bobbing at the surface and turning circles.
- **The Underwater Kingdom stays dry.** Its walls, lanterns, campfires, slabs, stairs and chests were set down waterlogged,
  so with the dome whole they poured water in. They're dried when the dome mends, and once in a world that already has one.
- **The Arcade's traders are sprites again.** A market sweep kept taking their invisibility away, so plain villagers showed.
- **The Chomping Sawshark's mouth no longer flickers** (faces sharing a plane in its jaw, brow and flanks).

## New in 2.94i: a sharper opening

- **The opening sting no longer sounds like a victory.** A Dread boss's opening (its big attack spent, 3 seconds to strike)
  now plays a snare roll into power-chord stabs, violins hammering a climbing minor figure, and a hard, clipped C-minor hit
  that cuts off: your turn, not a win.

## New in 2.94i: the turn into the Lament

- **The warning and opening stings are gone**, and so is the 3-second opening after a big attack: cutting in over the music
  broke up the song. The Dread bosses fight as they did before 2.94h.
- **A turn between the two themes.** When a Dread boss enrages at half health, The Dread no longer cuts straight to the
  Lament: an 8-second bridge plays. A great stab as it enrages, the strings tumbling down, the bell tolling, a slowing
  heartbeat, then the violin left alone on the note the Lament begins on.

## New in 2.94h: The Dread - Lament, and the music of the fight

- **The Dread - Lament**: a desperate, melancholy variation of the Dread bosses' theme. A lone violin over piano and a
  heartbeat swells into the theme's plea for the full strings and choir, collapses, and rises once more. It plays in a Dread
  boss's **second phase**, its last stand. It's a music disc too: your second Dread boss win gives it (The Dread comes
  first), and after that one win in five gives one of the two.
- **Incoming!** When a Dread boss gathers itself for one of its big attacks, a worrisome sting plays over the music and
  your action bar warns you. The big attacks are:
  - the Snowbeast's frost nova, glare and blizzard;
  - the Witch's curse, life drain and shades;
  - the Sawshark's saw charge, whirlpool and guardians.
- **An opening!** When one of those attacks is spent, the boss stands for 3 seconds with its armour gone. An epic sting
  plays and the action bar says "STRIKE NOW!".

## New in 2.94g: The Dread

The three Dread bosses (the Malevolent Snowbeast, the Watchful Witch and the Chomping Sawshark) have a battle theme of their
own: **The Dread**. It's desperate and wicked, in C minor at 168 BPM:
- a tolling intro of organ, choir and bells;
- a frantic chase of driving strings and war drums under the violin's theme;
- a pleading section where the violin climbs over the choir;
- a half-time, wicked passage of organ and chanting where the violin tears through runs;
- then everything at once.

It plays while one of them is near and stops the moment it starts to fall.

It's also a **music disc**. Beating a Dread boss gives it the first time, and one time in five after that. It plays in any
jukebox and isn't one of the six records for "Crate Digger".

## New in 2.94f: Nimbus's face, and a little more room

- **Nimbus's eyes and smile sit flat on his face**, on one panel, instead of stepping across his puffs.
- **The Sky Buddies spread out a little**: Snooze and Twinkle float further from Sunny, and Nimbus a little lower.
- **Nimbus's face sits lower on his cloud**, no longer right at the top of his head.
- **Each moves to their own rhythm**: Sunny bobs and rocks, Snooze sways on a slow swing, Twinkle bounces twice as fast as
  anyone, and Nimbus drifts side to side.

### The Sky Buddies, fully honoured
Once Queen Ava has honoured the Sky Buddies all the way (her Honours, rank III), two new buttons in the Sky Mobile's menu work:
- **Change the weather**: Clear skies, Rain or Thunderstorm, at your word, every 2 minutes.
- **A bed on Nimbus**: Nimbus makes you a real bed on open, flat ground beside you, anywhere in the Overworld. Sleep in it,
  and the night passes and your spawn stays where you slept. Half a minute after you get up (or if you walk off), the bed
  is gone. It leaves nothing behind and can't be broken for a free bed.

Before then, both buttons say what it takes.

### The Neighbor
- His Great Finale no longer plays the achievement jingle; a high chime rings out instead.

### 8-bit walks, steady
The 8-bit walks were drawn a frame at a time, so the faces changed as they walked: 8-Bit Emma's mouth opened and shut, Leo's
eyes came and went, and some frames were a size off. Now every walk frame (front and back) wears the character's own standing
head, moving with the walk's bob and sway, and a frame drawn the wrong size is brought back to height. The legs and arms still
walk as drawn. This covers 8-Bit Emma, Leo and Cecil, and every pixel costume.

### 8-Bit Cecil
- **No more "GAME OVER" when you call him.** His Game Over move is charged, and now it starts charging when he's summoned,
  instead of going off straight away whenever a monster is near.
- When it does go off, it's a line on your action bar, not a title across your screen.

## New in 2.94e: the Sky Buddies, modelled anew

The weather trio are **brand-new 3D models**, designed from the painting rather than made out of it. They're built of
boxes and painted in pixel art, like Emma:
- **Sunny** is a round, stepped ball of a sun with 3D shades: two black lenses with their glints, a bridge, a bar across
  the top, and arms running back along his sides. His brows and smirk are painted on, and his twelve rays are stepped
  wedges that still spin. The shades slide down his nose when he's surprised and go up on his forehead when he's sleepy.
- **Snooze** is a slim, chunky crescent traced from the painting's outline, with the long lower horn, her crater and a
  sleepy face. Her **nightcap** is a cone of boxes that leans over, with a fur band and a bobble. It still takes every
  colour from the Tailor.
- **Twinkle** is a fat little five-point star, scowling.
- **Nimbus** is a cloud of puffs on a flat base, with a big ":3". A darker cloud sits behind him.

Every face, pose, the doll, the golden doll, the figurine and the frame use the new models.

## New in 2.94d: the Arcade, pixel followers you can walk round, the Sky Buddies in 3D

### The Arcade (hard mode)
The empty house west of Fountain Plaza opens as **the Arcade** while the world is in hard mode. Two pixel traders keep it,
flat as paper dolls and drawn front and back: **Bit**, a rat in a backwards cap, and a **Pixel Villager**. Right-click either
to trade, in Dread Tokens. Out of hard mode the house is empty again.
- **Four armour sets** (homages; netherite and more, +2 health a piece, unbreakable):
  - **Bounty Hunter** power suit: fire and lava can't hurt you, the visor sees in the dark, Jump Boost II and Speed.
  - **Blue Bomber**: every blow fires a buster shot at the nearest monster too; Strength.
  - **Plumber**: no fall damage, Jump Boost II, and **STOMP**: land on a monster from above for 14, and bounce off it
    (monster to monster, a chain).
  - **Vampire Hunter**: the undead take 8 more from every blow; Regeneration by night.
- **Weapons**:
  - **8-Bit Blade**: at full health, right-click for a sword beam.
  - **Vampire Killer**: a whip with 3 blocks more reach, and 8 more to the undead.
  - **Arm Buster**: right-click for buster shots.
  - **Fire Flower**: fireballs that set what they hit alight.
- **Chips**, a weapon's upgrades. Hold the chip with the weapon in your off hand and use it; any sword, axe, mace, trident or
  arcade weapon takes one of each, for good.
  - **Glitch**: one blow in five does 6 more and blinks the monster away.
  - **MissingNo.**: a kill, one time in four, adds one to the stack in your sixth hotbar slot.
  - **Game Genie**: +4 attack damage.
  - **Turbo**: +0.8 attack speed.
- **Props**, set down on a block (sneak + punch to pick up):
  - **? Block**: a Token a day.
  - **Warp Pipes**: set two down, and one takes you to the other, anywhere.
  - **Arcade Cabinet**: a game, a score, and Luck.
  - **Blade in the Stone** and **Triangles of Power**: for show.
  - **Save Point**: sets your spawn and heals you.
- **Practical items**:
  - **Heart Container**: +1 heart for good, up to 3.
  - **Super Star**: 10 s invincible; whatever you touch is hurt.
  - **Power Mushroom**: a minute bigger and stronger.
  - **1-UP Mushroom**: held when you'd die, you live.

### Pixel followers, flat and two-sided
- **No more billboards.** 8-Bit Emma, Leo and Cecil, every pixel costume and the 8-Bit Serpent King are flat sprites
  with a back drawn too, turned the way they face. Seen from the side they're a line. They used to turn to face you always:
  from above, you saw them looking up at you.
- **Redrawn:** **8-Bit Emma** is playful now (a big smile, a bounce, a wink). **King Omega** has his spikes down his head
  and back. **The Neighbor** has his musical-note wings. **Apophiss's** costume is his Hollow boss sprite. **Donado's** is
  smaller.
- **New bonds:**
  - Emma and 8-Bit Emma, *Player Two Has Joined*.
  - Leo and 8-Bit Leo, *Knight of Two Worlds*.
  - Cecil and 8-Bit Cecil, *The Remaster*.
  - Bender and Donado, *Good Boys*.
  - Bender and Zib, *Space Dog*.
  - All three of Bender, Donado and Zib, *The Space Pack*: Speed, Jump Boost and Luck, and every 20 seconds Donado's
    tractor beam lifts the monsters round you.

### The Sky Buddies in 3D
Sunny, Snooze, Twinkle and Nimbus are blocky 3D now: each a voxel sculpture of the painting (pixel art at about 36 pixels a
block), puffed out like a soft toy, its face on the front and its painting without the face behind. They no longer turn
to face you.

### Fixes
- **Snooze's full moon** reads the real moon: 26.3's moon timeline. The day count it used before was no moon at all.
- **The Dread and Seraph pieces never wear a trim** (it has no texture on their own art). Any trim, even one from a
  smithing table, comes off within a second.
- **Bones's Guardian of the Kingdom**: Dolphin's Grace now reaches you whenever you stand in water near him, not only
  while swimming (it was checking the water under him).

## New in 2.94c: the Dark Auction on servers, pixel costumes in the wardrobe

- **The Dark Auction begins at midnight again.** In a world that had never held a sale, the auction's state was never set,
  and the doors only opened from the "closed" state. The gate sign said "tonight!" all night and nothing happened. The
  state now starts closed when the pack loads, and the schedule checks it too. In a world stuck this way, the doors open
  within a second of loading 2.94c if it's a sale night; past midnight, the first lot is called straight away.
- **Pixel costumes are in each follower's own wardrobe.** A **Pixel costume** row sits beside their aura: *locked* until
  you use a Glitched Cartridge beside them, then *on* or *off*. The separate Pixel Wardrobe (sneak + use a cartridge) is
  gone. Emma, Leo and Cecil are unchanged: the cartridge still brings out their 8-bit selves as followers of their own.
- **Bender's pixel costume stands on four legs.** He was drawn upright on two.
- **8-Bit Emma walks properly:** a new walk cycle, her steps alternating and her eyes open, facing you.
- **The 8-bit dolls have backs.** The back of each doll is that follower's real back view (the back of Cecil's hood, Emma's
  ponytail, Leo's armour). It used to repeat the front, so Cecil's face showed on the back of his hood.
- **No more constant dust.** Bender no longer kicks up dust at every run, and Bones no longer sprays bubbles at every swim.
  Bender's Rage now throws up one burst of dust as he launches; Bones's Torpedo keeps its wake.

## New in 2.94b: the pack loads again

2.94a's datapack zip was packaged while a rebuild was still writing it, so it held only 3039 of the pack's 28453 files.
Worlds using it failed to load ("must start in Safe Mode": the enchantments couldn't find the `#bm:hostile` tag). 2.94b
is the same content, packaged whole. The build now stamps each pack once it is finished, and packaging refuses a pack
without its stamp or with a different file count. It also checks that every file made it into the zip.

**If your world was stuck:** replace `BlackMarket_DP.zip` (and the resource pack) with 2.94b's, then open the world normally.
Opening it in Safe Mode doesn't damage it, but it would have run without the pack, so re-enable the pack under Data Packs if
it was turned off.

## New in 2.94: the Sky Buddies, the 8-bit trio, pixel costumes and effect sprites

### The Sky Buddies: the first trio follower
Sunny (the sun in his shades), Snooze (the sleepy crescent moon in her nightcap) with her grumpy little star Twinkle, and
Nimbus (the ":3" cloud). They're Buddies, like Mr. Capshun, and the first follower that's three at once: one heart between
them, one of your three places. They're painted 2D sprites that always face you and float; Sunny's rays turn on their own.

- **Finding them:** witness the sky. Under the open sky in the Overworld, each shows itself once, high up: Sunny at a clear
  noon, Snooze and Twinkle at a full-moon midnight, Nimbus in a rainstorm. Once you've seen all three, they drift down to
  you; right-click them for **the Sky Mobile** (use: call them; sneak + use: their menu).
- **Sunbeam** (a monster within 14, every 4 s): 8, or 13 by day under the open sky, and it burns.
- **Star Shot** (3-16 away, every 2.5 s): Twinkle hurls herself, 7, and the monster glows.
- **Zap** (within 12, every 5 s): a bolt from Nimbus, 7, or 13 in the rain.
- **Lullaby** (three or more within 7, every 20 s): slowed to a crawl and weakened; at night longer, and blinded.
- **Drizzle** (you burning, or down to 6 hearts): Regeneration and Fire Resistance, and your followers' fires go out.
- **What the Sky Gives** (every 30 s, no fight near): Haste by day, Night Vision and Speed at night, Regeneration in rain.
- **The Forecast** (charged, every minute): all four at once, 16 to every monster within 9, alight, slowed and lit up.
- **Today's Forecast** (their menu): what the sky's giving you right now.
- The full set: sitting (right-click; they settle on Nimbus), Snooze's nightcap at the Tailor (Bubblegum Pink, Mint Dream,
  Lavender Night, and Gilded, Diamond and Netherite), the rare aura **Starry Sky**, a frame trick, a display-case figurine,
  a chibi doll from Cecil (and a golden one from the Ember Rat), the Raid Contract, and a place on the Partner Wheel.
- Bonds: **Daydreamers** with Mr. Capshun, **Moon and Frost** with Celi.

### The Glitched Cartridge, and the 8-bit trio
A grey cartridge whose picture keeps changing: **5% for every raider in any won heist, any tier.**
- **Beside your Emma, Leo or Cecil:** the game glitches and their 8-bit self tumbles out, a hidden follower of its own
  (PixelLab sprites, always facing you, every move frame by frame). Right-click it for its cartridge.
- **8-Bit Emma:** Fireball (a bouncing, burning projectile), Stomp (everything within 3, dazed), Extra Life (you down to 4
  hearts: a 1-UP), Power Star (charged: three monsters near all take 12; you get Resistance and Speed).
- **8-Bit Leo:** Sword Beam (only while your health is full), Slash, Shield Block (you hurt: Resistance II, the monsters
  shoved back), Coin Block (no fight near: experience and Luck), Spin Attack (charged).
- **8-Bit Cecil:** Hex Bolt (withering), Hex (a crowd slowed, weakened and lit up), Game Over (charged: 18 to everything
  within 9).
- Each has the full set: sitting (the seated sprite breathes), palettes at the Tailor (**Game Boy**, **Virtual Boy**, **Sepia
  Print**, and Gilded, Diamond and Netherite Pixels: every frame recoloured), the rare aura **Scanlines**, a frame trick, a
  figurine, a pixel doll from Cecil (the sprite itself, every pixel a little block), the Raid Contract, and the Partner Wheel.
- All three together: **the 8-Bit Bane** (Resistance, Speed, Regeneration; Strength for them) - and their own banter.

### Pixel costumes
- **Beside any other follower,** a Glitched Cartridge unlocks their **pixel costume**: a PixelLab sprite of them that stands
  in for their model, walking, sitting and fighting as they do. Their own model is only hidden, and comes back when it's off.
- **Wearing it:** a **Pixel costume** row in the follower's own wardrobe, on or off (2.94c; it began as a Pixel Wardrobe
  off the cartridge).
- Every follower but the Sky Buddies has one (Emma, Leo and Cecil have their 8-bit selves instead).

### The 8-Bit Serpent King
Bring 8-Bit Emma, Leo and Cecil onto Apophiss's seal in the Hollow King's throne room, with a conqueror of the Hollow King:
the seal doesn't break, it glitches, and Apophiss rears out of the static in sixteen colours (480 health, a boss bar).
**Bite** (withering), **Black Fire** (a burning stream), **Tail Slam** (everyone within 6 thrown up), and below half a
**Roar** (darkness, slowness). Everyone near when he falls shatters him into pixels and wins **the 8-Bit Crown**: his crown
in pixels, a real 3D crown (four walls of little blocks) you wear for armour and health, with Luck while an 8-bit follower
is out. (After the first, a Glitched Cartridge instead.)

### Mr. Capshun's pencil and paintbrush
- He holds **one tool at a time** now, in his right hand: PixelLab drew him a yellow pencil and a red-handled brush with red,
  yellow and blue bristles, and he swaps between them for each attack.
- **Brush Swipe** (up close, every second): the brush, and a splash of colour (8). It burns, slows, lights up, poisons or lifts.
  The pencil jab is gone.
- **Drawn to Life** (new; every 5 s, a monster 4-16 away): he sketches something in pencil, black and white, and it's real.
  A **sketch bomb** he throws (9, and 6 to everything round it, in a scribbled blast), a **sketch anvil** dropped on its head
  (12, and dazed), or **three sketch arrows** (4 each).
- Sketch, Paint Splat, Wet Paint, Fresh Coat and the Rainbow Stroke are as they were, each with the right tool in hand.

### Effect sprites, and Dennis's searing throws
- The big blows are drawn now, not only sparkled: the duo and trio synergy attacks, Dennis's Mother Lode, Mr. Capshun's
  Rainbow Stroke, the champions' Black Flame Coil and Inferno, the Sky Buddies' and the 8-bit trio's attacks each play a
  PixelLab effect as a flipbook on a billboarded display.
- **Dennis's Gold Rush** throws two homing, glowing-hot diamonds or ingots (iron, gold, copper or netherite) instead of nuggets.

### New bonds
- **The Reaper and the Rose** (Democratus and Emma): Regeneration; monsters near you slowed; both heal.
- **Crown and Scythe** (Democratus and Queen Ava): Resistance and Strength; both tougher.
- **Once Upon a Time** (Mr. Capshun and Emma): Luck and Regeneration; both heal.
- **The Villain's Monologue** (Mr. Capshun and Apophiss): Strength; monsters near you weakened; Apophiss tougher.
- **The Family Reunited** (Emma, Queen Ava and Democratus): Regeneration, two more hearts, Resistance; Strength for the three.
- **Happily Ever After** (Mr. Capshun, Emma and Leo): Regeneration, Resistance, Speed and Luck; the three tougher.

### Queen Ava's Honours, simpler
- **One Honour, three ranks**, instead of Vitality, Bulwark and Might at five ranks each. Each rank raises all three together:
  rank I to II, rank II to IV, rank III to V. The top is the same as before.
- **Far less grind:** rank I is 3 Royal Pearls and a tribute; rank II is 10 and 1 Dread Token; rank III is 24 and 3 Dread
  Tokens, their signature treasure, and **any one** Elemental Gem (Water, Rock or Fire). Before, it was 33 Dread Tokens and
  three particular gems for every follower. Ranks already bought are kept.
- **Easier to find:** the Tide Font now has a floating label (right-click it, with Queen Ava beside you, for her Honours), and
  Ava tells you as much when you walk up to it with her.

- **The Partner Wheel takes more than thirty partners:** the codes past the thirtieth go to a second bank (3700 and up).
- **The Sky Buddies' back cloud** is drawn whole; its left end was cut off.
- **Snooze waits for the real full moon:** the check now reads the world's own day (the moon you see), not the pack's day count.
- **The Sealed Royal Chart** moved from the Royal Steward to Vesper (2 Dread Tokens): you only meet the Steward once you're in the castle.
- **Queen Ava sits properly:** her gown's lower tiers fold away and the rest pools around her on the floor; nothing goes
  through the ground. Swimming, her gown trails behind her (her legs used to hang down out of it).
- **Bender's tail** curls up over his back, as a happy dog's does. He runs at a dog's pace now, not a zip (his Good Boy
  rush is Speed I); his Rage charge is as fast as ever (2.94c: one burst of dust as he launches, no dust at every run).
- **Mr. Capshun smiles:** his default face is a smile with his eyes open; the puzzled look of the sketch is one of his idles.
- **The Seraph's carapace and plate** no longer turn into the missing-texture checks by day: the holy set's daytime gold trim
  is kept off pieces with their own art (and taken off any that already had it).
- **The Dread and Seraph sets have auras:** worn whole, the Dread shows crimson motes and drifting souls, the Seraph gold
  light, glints and a ring of light at your crown; gliding in the carapace leaves a trail.
- **Finding Queen Ava, made clear:** place a Conduit (it doesn't need to be active, and any biome will do) at night with
  Emma beside you, once the world is in hard mode (someone has beaten the Hollow King). With Emma there, a conduit that
  can't bring Ava back yet gets a line from Emma saying why: not dark enough yet (no hard mode), or not night.
- **The Skiff Escort** is back a minute after it's shot down (it was five).
- **Vorn Scout Saucers** are easier to hit (their hitbox now spans the disc you see) and fire every 10 seconds, not 3.
  Their bite does what it did. Every Vorn craft you down (saucers, abductors, overseers) has a 5% chance to drop a Vorn Skiff
  part (it was 1 in 200).
- **Boss trophies face you** on the trophy stand (they had their backs turned).
- **Emma's sand-dollar buckle** no longer flickers against her dress.
- **The Stalker crawls:** eight frames a stride, not four, and each limb lifts as it swings forward and plants as it pushes
  back. It used to glide along on all fours.
- **The dome dries out fully:** raising or mending it now also clears kelp, seagrass and bubble columns that grew in the flood,
  and goes over it twice more a few seconds later for water that was still flowing. A breach that bursts says how to mend it
  (sneak + right-click the Dome Heart), and the Dome Heart has a label saying so. While it leaks, it drips and reminds you.
- **The Ember Rat's golden dolls** past the thirty-first follower no longer overflow his list (the list is kept in groups of thirty).

## New in 2.93e: detailed textures for Pearlman and the newer followers

The newer followers now get the same material detail as Emma: weave, folds, fur, gleams. Their faces and designs are unchanged.

- **Pearlman:** sleek, softly feathered plumage with a sheen, a fluffier belly, a felt top hat (now a texture of its own, not
  his body's), a satin bow tie, a leather briefcase and scaly feet. All four seasonal forms are detailed the same way, with a
  woven straw boater for summer.
- **Fabrics** (Ava, Pearl, Ashur, the Chef, the Neighbor, Dennis, Pistachio): a fine weave, soft folds and light from above.
  Satin bodices, ties and gloves get a diagonal sheen; Pearl's gown and cape are velvet; Dennis has denim twill and a knit cuff.
- **Fur and hide:** Bender and Bloo get layered fur strokes. Bones and the Stalker get a grained, mottled hide with a faint wet gleam.
- **Hair:** clumps with partings and a shine, as Emma's has.
- **Details:** fish and serpent scales for Fishy and Omega, rounded ribs on the Arachno-Lantern's pumpkin, wood grain, and
  brushed metal and gold with a bright band.
- **Spread:** wardrobe colours, gilded looks and the dolls all pick up the new detail. Mr. Capshun stays as he is.

## New in 2.93d: Pearlman's seasons, and Bones's scar across his eye

### Pearlman's seasons
Pearlman's earth gem takes on the season of the land he is in. He has five looks:

- **His own colours:** black and white, with a blue bow tie and hat band. He wears them anywhere neutral, such as plains and meadows.
- **Fall:** the look he was drawn in. An orange-brown coat, a lavender belly, a purple hat band and tan feet, with a bat-wing
  bow tie around a little pumpkin. He wears it in dappled, dark and birch forests and the pale garden.
- **Christmas:** a red coat, a snow-white belly, a red bow tie around a golden bell, and holly on a green hat band. He wears it
  in snowy biomes: snowy plains, taiga and slopes, ice spikes, frozen peaks, the grove, frozen rivers and oceans.
- **Easter:** a mint coat, a cream belly, a lilac top hat with a daisy on its pink band, and a pastel bow tie around a speckled
  egg. He wears it in flower forests, cherry groves and sunflower plains.
- **Summer:** a teal coat, a sandy belly, a straw boater, a hibiscus bow tie and sunglasses. He wears it in deserts, beaches,
  savannas, badlands, jungles and warm seas.

In every season his earth gem sits in a gold octagon, as in the art.

**The salesman** lands in the look of the biome he arrives in.

**The follower** unlocks a season's look the first time you walk him through one of its biomes, and tells you so.
His card's menu (sneak + use) has a new **Seasons** page with these choices:
- **Dynamic** (the default): he changes as the land changes.
- **Off:** always his own colours.
- **A season you've unlocked:** he keeps that look everywhere.

A season you haven't unlocked shows as locked, and its button tells you where to find it. Your choice is kept when he is
sent home and called again. His wardrobe colour shows on his own colours; a season's outfit replaces it while he wears one.

### Bones
His stitched scar now slashes across his eye: over the lid, through the eye and down the cheek. The eye is drawn on top of
the scar, and the white sliver in it is his pupil.

## New in 2.93c: Bones's fin and scar, the Arachno-Lantern's medal

- **Bones:** his dorsal fin rebuilt from the art's side profile. It has a broad root along his back, a leading edge curving back,
  a hollowed trailing edge with a nick out of it, and a point swept well back. His stitched scar now runs under his eye.
- **The Arachno-Lantern (follower):** the black lump under the pumpkin is gone; the legs meet inside it. As a Champion his
  medal is pinned in the middle of his face, its disc over the nose and its ribbon up between the eyes.
- **Regalia head pieces:** Emma's tiara, Bender's crown, Bones's pirate hat and Mr. Capshun's crown stay as they are.

## New in 2.93b: synergy attacks, Bender's Rage and his bonds, regalia on the head again, and breaches on your call

### Synergy attacks
Every pair and trio now charges a combined attack in a fight. There is one per role, not one per combination, and a bond's
role comes from what it already gives:

- **Offense - Combined Strike:** a burst round you. Every monster within 6 takes 10; a trio's hits for 18, then a second wave of 10.
- **Defense - Shield Wall:** Resistance III and Absorption II for you and the bond, and the monsters near thrown back. A trio's is
  Resistance IV.
- **Speed - Blitz:** Speed III, and four lightning-quick hits on the monsters round you (a trio's: eight).
- **Healing - Mending Light:** you and the bond healed, Regeneration II, poison and wither washed off.
- **Control - Binding:** the monsters round you slowed to a crawl, weakened, lit up and lifted off their feet. A trio's reaches
  further and pulls them in.

A pair charges in 20 seconds of fighting and a trio in 35; trios hit harder. Each is coloured with the bond's own colour, and
its name and the attack's show on your action bar.

### Bender
- **Rage!** (charged, every 40 s): a growl, and he launches himself at a monster, lands on it and goes for the head (two savage
  bites). Then he backflips off onto the next monster near, up to five in a chain, biting each one harder (7, 10, 13, 16,
  19 a bite). Off the last he backflips away and lands neatly on his feet.
- **Eleven pairs:** Emma (Princess and Pup), Leo (Guard Dog), Celi (Snow Dog), Apophiss (Hackles and Scales), Democratus
  (Storm Dog), KillerWatt (Fetch!), Cecil (The Wizard's Familiar), the Stalker (Something's Out There), Mr. Capshun (A Dog in
  Pencil), Fishy (Not for Eating), Pearlman (Best Customer).
- **Six trios:**
  - Emma and Leo: The Royal Guard Dog, with a bark every 20 s.
  - Leo and Celi: The Winter Patrol.
  - KillerWatt and Democratus: Storm Hounds, with lightning.
  - Cecil and Pistachio: The Wizard's Household.
  - Apophiss and Omega: The Kings' Hound.
  - Mr. Capshun and Fishy: Imaginary Friends.

### The Champions' regalia
- **Head pieces kept:** Emma's tiara, Bender's crown, Bones's pirate hat and Mr. Capshun's doodled crown.
- **No second crown:** followers who already wear a crown or a hat get an ornament on their own instead.
  - **Crowns:** a crystal in their colour rises out of the crown (Apophiss, Omega, Ashur, Queen Ava, Queen Pearl).
  - **Hats:** a crystal or rose bud pinned to the hat's band (Tullius, Dennis, Pistachio, the Chef, the Neighbor).
  - **Helm and hoods:** a jewel at the brow (Leo, Democratus, Cecil).
- **Medals:** each one now sits on its follower's own chest, fully showing, never inside clothing. Each is clear of capes,
  sashes and collars and below beards (Dennis's hangs on his belt). Tullius's is on his coat, where it belongs.

### Dome breaches
The Tide Raiders no longer come on their own. Right-click the Dome Heart to call them (it asks once more to be sure), and the
dome rests 10 minutes after each breach.

### Bones
Bones's eyes now follow the owner's art: a heavy brow over a half-lidded black eye, a sliver of glint, and the red stitched
scar across it.

## New in 2.93a: Champions of the Tide, each follower's own tribute, and the Dread bosses' armour

### Each follower's own tribute
Every rank of Queen Ava's Honours now also asks for something that is that follower's own, on top of the pearls (and, at
rank V, the honour's Elemental Gem). Rank 1 is common (16 pink petals for Emma, 32 redstone for KillerWatt...); ranks 2-3
are things you'll find along the way; rank 4 is a rare one (a goat horn for Celi, a wither skeleton skull for Apophiss...);
rank 5 is their signature treasure (a Heart of the Sea for Leo, a Gravitic Core for Zib, a Heartstone for many). Each
follower's page shows the next rank's whole price. Vanilla items must be plain ones (the pack's look-alikes don't count).

### Champions of the Tide
Raise a follower's **Vitality, Bulwark and Might all to V** and they become Queen Ava's **Champion**:
- **The advancement** "Champion of the Tide" (the first time), and the **Champion's Ribbon**.
- **A gold medal** on their chest: a sapphire sea-star on a gold medal, hung from a striped ribbon. Bones wears his on his side.
- **Regalia** where it suits them: capes (Emma, Celi, Zib, Cecil, Demo, Omega, Ashur, the Neighbor, the queens), a knight's or
  captain's pauldrons (Leo, Tullius, Dennis), crackling lightning down KillerWatt's back (an electric beast: no clothes), and
  a ridge of bone spines (Stalker, Bloo). No crowns or hats: their own heads are left alone. The pieces ride the follower's
  own bones, so they move with every animation.
- **An aura** of their own particles.
- **Tougher:** +20 health (doubled by Vitality V), +4 toughness, half knockback. A Champion takes several hits from Blood Moon
  monsters and a few from the Dread before falling.
- **A new blow** every 15 s in a fight, scaled by their Might: Emma's Tidal Bloom, Celi's Moonfall Spear, Leo's Knight's Oath
  (you and your followers get Resistance II), Apophiss's Black Flame Coil, the Stalker's Phantom Rend (through armour), Mr.
  Capshun's Doodle Barrier... one for each of the 27.
- **The Champion's Ribbon:** use it with Champions beside you to turn each one's medal, regalia and aura on or off, for good
  (it survives recalls).

### The Dreadborne: the Dread bosses' armour
Each Dread boss now drops a piece of what the Dread monsters wear. Every piece is unbreakable, better than netherite, and
has a passive and a one-in-four attack proc:
- **Dread Visage** (Malevolent Snowbeast): the Dread's own horned, many-eyed 3D helm. Night vision; Darkness and Blindness
  can't touch you. *Frostbite:* freezes what you hit (6 more damage, slowed).
- **Dread Greaves** (Watchful Witch): Poison and Wither can't touch you. *Hex:* 5 more damage through armour, plus weakness
  and wither.
- **Dread Treads** (Chomping Sawshark): no fall damage; Dolphin's Grace while swimming. *Frenzy:* 5 more damage and Strength
  for you.
- **Dread Carapace** (the fourth): beat all three bosses and you're given a **Dread Heart**. Drop it on the ground beside a
  netherite chestplate and an elytra: they forge into the Carapace, plate and wings in one (it glides). +4 health, and
  Resistance II at low health (once a minute). *Leech:* heals you 3.
- **Dread Rending** (the full set): sneak and strike. 24 damage through every armour to what you hit, 8 to every monster
  around it, and it withers. Recharges in 45 s.

### The Seraph's Raiment: the holy Dreadborne
Drop a Dreadborne piece beside a **Golden Cross** (as with the Regalia) and it comes up holy, a biblically accurate seraph:
"with two wings they covered their faces, with two they covered their feet, and with two they flew."
- **Seraph's Gaze:** a pearl-and-gold 3D helm, its face hidden behind two crossed wings full of eyes, under a burning halo.
- **Seraph's Wings:** the Carapace's wings in three tiers of pearl feathers, eyes in them, their edges on fire.
- **Seraph's Treads:** feathers over the feet. The plate is pearl and gold, with eyes open across it.
- The same passives and procs. **Seraphic Judgment** (the full holy set): sneak and strike to call a pillar of holy fire.
  24 damage through every armour (10 more to the undead), 8 to every monster around, sets them alight, and heals you.
  Recharges in 45 s. A mixed set (holy and dread) is neither set.

### Fixes
- Emma's Crescent is given in the same visit to the Font that restores the castle.

## New in 2.92a: the kingdom's endgame, Queen Ava's Honours, and every structure settled into the land

### Queen Ava's Honours (hard mode): follower upgrades now live in the Underwater Kingdom
Bring **Queen Ava** to the **Tide Font** with the followers you want honoured, and right-click it. After the royal family's
own business, Ava opens a page for each follower with you (up to three; Ava can be honoured too).
- **The Royal Blessing:** the first time a follower stands before Ava, they get Vitality I free.
- **Vitality I-V:** +20% health a level (V doubles it). **Bulwark I-V:** +3 armour and +1 toughness a level.
  **Might I-V:** +15% damage a level, for their own blows and every special attack they make.
- **Price:** level 1 is 6 Royal Pearls; then 10 + 1 Dread Token, 16 + 2, 24 + 3, and 32 + 5. Level V also takes the honour's
  own **Elemental Gem**: Water for Vitality, Rock for Bulwark, Fire for Might. Dread Tokens come from your pockets first,
  then the Rat Bank.
- **The Tide's Haste (Swift Return):** on Ava's first page, for every follower you call. A faint rests 80 s at I, then 45 s
  at II. I costs 12 pearls + 3 Dread Tokens; II costs 24 + 5 and the **Air Gem**.
- Honours belong to that follower for good: at home, on a heist, and in every form (Wraithfire and the gem forms stack on top).
- **Moved from Vesper:** his Followers' Wards page is gone. Every Dread Token spent on Ward or Vigor is refunded the next time
  you're online. Swift Return levels you already bought are kept.

### The Ethereal Gem comes home
- **The Heart Comes Home:** carry the Ethereal Gem to the Font with Emma, Queen Ava and Queen Pearl. Once: **+2 hearts for
  good**, the dome is **warded** (a breach never shatters it again), 2 Heartstones and 24 Royal Pearls.
- **The Serpent's Restraint:** carry it to the Font with **Apophiss**, the gem he once killed for. He doesn't take it. Once:
  Apophiss gains a rank of every honour (no gems needed), plus 2 Heartstones and 16 Royal Pearls for you.

### The kingdom's armoury
- **Leo's Aegis** (bring Leo to the Font once you're a Knight of the Tide). A custom-modelled shield, the insignia on its face:
  - a weapon too: 12 damage swung;
  - held: +4 armour, +2 toughness and Resistance, shared with your followers nearby;
  - **Riposte:** a blow you block is paid back, 10 damage and a shove;
  - **Tidal Charge:** sneak + jump to charge 7 blocks, 14 damage to everything in the way.
- **Emma's Crescent** (bring Emma once the castle is restored and you're a Royal Champion). Her ethereal crescent axe,
  20 damage:
  - every third blow sends an ethereal wave 8 blocks ahead;
  - use: **Ethereal Step**, a 6-block blink;
  - sneak + use: **Bloom Slam**, 16 to monsters around you, plus Regeneration II and Absorption for you and your friends.
  - Lost one? The Font calls it back for 32 pearls, with the same friend beside you.
- **The Crown of the Deep** is now a real 3D crown: sea-gold arches, a violet diamond, sea-blue gems.
- **Tidewarden Plate** (heavy; a great helm with a fin crest). The full set gives Resistance and water powers, and
  **Tidewall** below 4 hearts: Absorption III and a wave that throws monsters back.
- **Pearlguard Regalia** (light; a pearl tiara with Emma's flower). The full set gives Strength and Jump Boost, and
  **Pearl's Grace** below 4 hearts: Invisibility, Speed III and Regeneration II.
- Both sets come from the **Royal Steward**, for Royal Pearls, **Tide Scales** and netherite. Tide Scales are the armoury's
  coin: earned holding off dome breaches, from Tide Raiders, in the tribute and in the towers' chests.
- **Leo's Trident** (now 12/10 damage, Impaling V, Strength II and Resistance in water) and **Emma's Bloomheart**
  (Regeneration III, Absorption, a 30 s recharge) moved from Cecil to the Royal Steward.
- The **kingdom insignia** now hangs on the castle: over the gate, in the throne room, and as mosaics in the yard.

### Every structure settles into the land
Structures built on the ground used to sit in square boxes cut out of hills, on stone plinths, or with corners hanging in
the air. Now each one, when it's built (or the first time someone comes near a generated one):
- has any hill over it cut back into a slope, with fresh grass, sand or snow on top to match the biome;
- has a skirt of the local soil banked under its edges, sloping down to the ground;
- has terrain cleared out of courtyards and holes filled under it.
This covers Wilfrey's Keep, the Hexbound Cathedral, the Frostbound Spire, the Sunken Throne, graveyards, sword shrines,
Seawatch Forts, the three Dread ruins, the Underwater Kingdom, and the Nether outposts and Forge. The Frostbound Spire no
longer generates on jagged peaks or snowy slopes. The Underwater Kingdom and the Sunken Throne keep clear of ocean monuments.
Only new chunks get the new placement.

### Fixes
- The Request Stand no longer takes the pack's own items as the plain thing it asked for. The Tidecaller Shell, for one,
  is a nautilus shell.

## New in 2.91a: the Underwater Kingdom, and the Nether and the End overhauled

### The Underwater Kingdom (deep oceans)
Emma's home: a ruined grey castle under a glass bubble dome on the deep sea floor, built from the owner's art. It has
light-blue cone roofs with blue bands and magenta flags, cracked and holed walls, a fallen turret lying on the grass, and
fire and soot in the windows. It stands on a green hill with a grey path and pink flowers.
- **Getting in:** swim into the **Tide Door**, the shimmering pane in the dome's north side. Walk back into it to leave.
  The Dockmaster sells a **Sealed Royal Chart** (6 Tokens) that marks the nearest castle, and (2.94) so does Vesper (2 Dread Tokens).
- **Royal homecomings:** right-click the **Tide Font** between the thrones with a royal beside you. Each one comes home once:
  - Emma: the Tidecaller Shell (three minutes of Water Breathing, Dolphin's Grace and Conduit Power; 2-minute recharge).
  - Queen Ava: the Sea-Glass Locket (carried: Water Breathing, and Regeneration in water).
  - Queen Pearl: the Regent's Seal (carried: Hero of the Village, so traders give their best prices).
  - Bones: the Shark-Tooth Charm (carried, in water: Strength and Speed II).
- **The Full Court:** bring Emma, Queen Ava and Queen Pearl together (a full follower party).
  - The castle is **restored**: the fires go out, and the fallen tower and the broken walls stand again.
  - You get the **Crown of the Deep**: an unbreakable helmet with Respiration III, Aqua Affinity, Protection IV and +4 max
    health, which also lets you swim, dig and breathe under water like a royal.
  - After that, the full court at the Font holds a **Tide Festival** once a day (Royal Pearls, favour, a lucky dip).
- **The hidden reward:** bring **Apophiss** into the throne room. The carved stone behind the thrones knows its old master
  and opens on the Serpent's Alcove. At its plinth, with him beside you, is the penance he sealed there: **Tide-Breaker**, an
  unbreakable trident with Loyalty III, Impaling V, Channeling and +6 damage. If Queen Ava is there too, she forgives him
  (2 Heartstones, 16 pearls, deep favour).
- **Reasons to come back, every day:**
  - The **Royal Treasury** (the steward's barrels) pays a tribute of **Royal Pearls** plus a gift. You get one more pearl
    for each royal with you, and one more once the castle is restored.
  - The **Request Stand** asks for one thing each day (kelp, glass, gold, dye...), paid in pearls and favour.
  - The **Royal Steward** (a rat in royal blue) sells for pearls: Heartstones, Hearts of the Sea, Conduits, tridents, the
    Tidecaller Shell and more. His last trade is a **daily special** that changes every day.
  - Any royal at the Font: a daily **royal audience** (a pearl for each royal).
  - Favour earns ranks, each with a gift: **Courtier** (5), **Knight of the Tide** (12) and **Royal Champion** (25). The
    Champion's Royal Charter adds a pearl to every tribute, for good.
- **Dome breaches:** now and then, while someone's inside, the dome cracks and **Tide Raiders** come through.
  - Right-click each crack before the minute is up (a pearl each; 3 pearls and favour if the dome holds).
  - A crack that bursts lets the sea in. Sneak + right-click the **Dome Heart** over the fountain to mend leaks (2 pearls;
    free with Queen Ava).
  - If three cracks burst, the **dome shatters** and the castle floods. The Dome Heart raises it again with a Heart of the
    Sea in hand, or Queen Ava beside you.

### The Nether
- **The Ember Rat's Outpost:** a Black Market branch in a little nether-brick fort.
  - Its Ember Rat never packs up. He has his field stock plus Hellstars, Heartstones and the Smouldering Idol.
  - It has a chest, a lava font and a charged respawn anchor.
  - In an Eruption it's a shelter: nothing falls inside, and its walls lend Fire Resistance.
- **The Colossus's Forge:** a lava temple with blaze cages in the gate hall, a bridge over the moat and the Great Anvil.
  - Sneak + right-click the anvil with a Smouldering Idol (or 32 Ember Scales) to wake the **Magma Colossus**.
  - Beat him there and the forge burns for good. Everyone who fought gets Hellstars, Ember Scales and a Heartstone.
  - A lit forge **tempers**: right-click it holding anything that wears out, with 2 Hellstars on you, and it's unbreakable.
  - Wake him again for more spoils whenever you like.
- **The Eruption** (the Nether's event; there's no night to call it one): every so often, for four minutes, the Nether boils.
  - Ash and rumbling, magma cubes spilling out, and lava bombs crashing down (watch for the rings of flame).
  - Hellstars fall ten times as often.
  - Ride it out and you're paid in Ember Scales, a Hellstar and maybe a Heartstone.

### The End (past the dragon's island)
- **The Void Rat's Outpost:** a stall on its own floating island.
  - Its Void Rat stays. He has his stock plus Voidstars, Heartstones and the Starless Eye.
  - It has an ender chest and a chest. Its **rift anchor** catches anyone who falls into the void nearby.
- **The Voidwalker's Observatory:** a shattered observatory adrift in the void.
  - Take a Starless Eye from its pedestal (once each).
  - Sneak + right-click the pedestal with 3 Voidstars to call the **Voidwalker** there. Beat him for Voidstars, Void Shards
    and a Heartstone.
  - Its **telescope**, once a day: a Voidstar comes down beside you (two in a Void Storm), and it warns of a coming storm.
- **The Void Storm** (the End's event): gravity heaves, rifts tear open and drag at you, and rift mites crawl out.
  - Step through a rift for a Void Shard and a long, slow fall.
  - Voidstars fall ten times as often.
  - Its end pays Void Shards and a Voidstar.

### Stars and forges
Hellstars (the Nether) and Voidstars (the outer End) fall at any time, glowing where they land.
- **Hellstar**, used: Fire Resistance and Strength. **Voidstar**, used: a Void Blink of 16 blocks where you look.
- Sneak + use with nine:
  - The **Ember Mantle**. Carried: Fire Resistance. When you're hurt, a flame nova burns up to 4 monsters.
  - The **Void Mantle**. Carried: fall out of the End and you're set down where you last stood. When you're hurt, up to 3
    monsters are flung into the air.
- **Ground forges** (drop the pieces together):
  - A Hellstar and a Heartstone, in the Nether: an **Emberheart** (+1 attack damage, for good, up to 3).
  - A Voidstar and a Heartstone, in the End: a **Voidheart** (+1 block reach and +0.5 entity reach, for good, up to 3).
  - The Star Cloak, the Ember Mantle and the Void Mantle: the **Mantle of Three Skies** (all three mantles in one slot).
- **Better chests:** bastions, fortresses and End cities now hide Hellstars or Voidstars, Ember Scales or Void Shards,
  Heartstones (more often than before), Medallions, and now and then a Smouldering Idol or a Starless Eye.

Admin: `/function bm:admin/kingdom`, `bm:admin/ember_outpost`, `bm:admin/colossus_forge`, `bm:admin/void_outpost`,
`bm:admin/observatory`, `bm:admin/eruption` and `bm:admin/voidstorm`.

## New in 2.90d: Emma's old bow is back

Emma wears her old bow again: the flat two-loop bow with its knot, now at the root of her new ponytail on top of her head.
Her ribbon cosmetics recolour it as before. Her hair has no spikes: the bang's flip and the tuft on top are gone (they
didn't read well in blocks).

## New in 2.90c: Emma's hair, from her front view

Emma's hair is rebuilt from the owner's front-on drawing of her:
- **Bangs:** one big swept bang from the part on her left, stepping down across her brow to her right.
- **Side locks:** down to her jaw, each curling outward at the end.
- **Ponytail:** high on her left, hanging beside her head down to her shoulder, ragged at the end.
- **Bow:** at the ponytail's root (her old bow again since 2.90d).

Her outfits (the Flower Top and the Cozy Sweater) keep the new bangs and side locks and add their own tie. Her ethereal form
keeps its own long hair. Her display-case figurine is re-measured, so it still fits inside the case.

## New in 2.90b: the Dread's armour

**Dread monsters wear their own eldritch armour** in place of trimmed netherite:
- **The Dread Visage** (the helmet) is a true 3D model on the monster's head: a hood of black chitin that swallows its face, a ring of red eyes across the brow and more opening on its sides, a slit of a maw lined with teeth, mandibles at the jaw, two great bone horns sweeping out and back, a crown of spines along its crest, and tendrils of dark flesh hanging down its back.
- **The void-plate** (chest, legs, boots) is black and cracked with red light, with bone ribs over the breast, an eye staring out of the breastbone, and bony knee-caps.
- It's theirs alone: a Dread never drops any of it, and its protection is the same as before.

## New in 2.90a: a clearer hard-mode announcement

**The message when hard mode wakes reads plainly now**, and it's up to date:
- "The Hollow King has fallen, and the power behind his throne has turned its gaze on this world," then a short list under **Hard mode is on**.
- **Tougher monsters:** Elites and Champions appear far more often, and most other monsters carry Strength and Resistance.
- **The Blood Moon** line shows your world's real interval (it used to say 15 days whatever the setting).
- **Dread monsters:** how to dodge their attacks (a red ring at its feet, or souls falling from above), and that killing enough of them brings a Dread Night.
- **Vesper:** his shop in Night Alley (the old message still sent you to "an empty stall").
- **Dungeon bosses** fight harder for King-slayers and drop new rewards for them.
- **New followers and three Dread bosses** are waiting to be found.

## New in 2.90: Mr. Capshun, the narrator

**Mr. Capshun** (from the owner's sketch) is a stick figure, and completely flat: a pencil-shaded disc of a head with two empty oval eyes and worried brows, and thin black lines for everything else. Turn him side-on and he all but vanishes (he knows; one of his idles is doing exactly that). He's one of the **Buddies**, the strange folk born of pure imagination, like Fishy, the Count, Eggbert and Batty. Nobody knows quite how the Buddies came to be, only that the Ethereal Gem had something to do with it.

He is also a **fourth-wall-breaking narrator**. He narrates what you do, knows a worrying amount about the Underwater Kingdom's history, and knows he's in a video game.

- **Finding him:** spend time near a painting you've hung, anywhere in the Overworld. Sooner or later a doodle peels itself off the canvas and steps out. Right-click him holding any dye and he joins: he hands you **Mr. Capshun's Pencil** (use: call him; sneak + use: his menu).
- **He fights with a paintbrush and a pencil**, both as flat as he is:
  - **Brush Swipe / Pencil Jab:** a foe within 3, every second (7 / 8).
  - **Paint Splat:** every 4 s, a glob of paint at a foe 4-14 away (8). The colour does something: red burns, blue slows, yellow lights them up and weakens them, green poisons, purple lifts them off their feet.
  - **Sketch:** every 15 s he scribbles an outline round a foe within 10; it can barely move or hit for 3 s.
  - **Wet Paint:** three or more foes within 6, every 25 s: a puddle of paint they're stuck in.
  - **The Rainbow Stroke** (charged, every minute): the brush swept over in a great rainbow arc. Every foe within 8 takes 14, slowed and lit up; Strength and Regeneration for you.
- **Paint support:**
  - **Fresh Coat:** every 30 s beside you he paints you, and anyone with you, in your chosen colour, for 40 s of its buff.
  - **Palette** (his menu): red Strength, orange Fire Resistance, yellow Haste, green Regeneration, blue Speed, purple Resistance, or rainbow (a different one every coat).
- **The story so far** (his menu): he narrates the lore: the war, the broken gem, Democratus, Queen Ava, the serpent, the Buddies. Some of it he shouldn't know.
- **Narration:** when you're badly hurt, he says so. Dramatically. (Followers' chatter off quiets him too.)
- **Bonds:** **Imaginary Friends** with Fishy (Luck, Speed, Night Vision; foes nearby glow) and **The Arts** with the Neighbor (Haste, Jump Boost, Regeneration).
- Everything a follower has: right-click to sit (legs out, or hugging his knees), his inks at the Tailor (Blue Ballpoint, Red Pen, Green Marker, and the gilded, diamond and netherite inks), the rare aura **Rainbow Doodles**, a frame (he climbs out of pictures; it's what he does), a figurine in the display cases, his doll at Cecil's and a golden one from the Ember Rat, the Raid Contract at the Recruiter, and the Partner Wheel.

**The Neighbor's hair** is a neat, tidy cut now: the spikes over his ears and out the back are gone (the fringe over his mask stays).

**Dennis, rebuilt.** The dwarf's model is truer to the blocky style and still true to his art:
- **His horns** are four chunky blocks each, sweeping out from the helmet and curling up to weathered tips, where they used to be thin, twig-like tubes.
- **His beard** is one squared block stepping in to its grey point, and his moustache is a block bar curled up at the ends.
- **His textures are redrawn as pixel art**, every texel placed by hand: a riveted gold band you can now see, a skull with no dark square behind it, glints slashed across his shades, stitched leather, twill denim with an orange side seam, laced boots, ribbed cuffs, and a chunkier wrench.

His doll at Cecil's, his figurine and his frame follow the new model.

## New in 2.89b: Vesper's shop

**Vesper has moved into Night Alley.** The Dread Broker no longer works from a stall on the Fountain Plaza. He has taken the empty nether-brick house in Night Alley, just south of his old stall, and made it his own:
- **the shop floor** by the door, with a red-and-black rug, a brewing stand and candles;
- **his counter** across the room: polished blackstone, a lantern that burns with soul fire while he's in, and **his stock book** (the book you right-click for his services, now titled VESPER'S STOCK BOOK);
- **the backroom** behind him: shelves of stock, barrels to the ceiling, skulls, a cauldron, an old pot, and soul lanterns hanging over it all.

As before, he's only there while the world is in hard mode, and the shop stands dressed and empty otherwise. Existing markets rebuild themselves to the new layout the next time someone walks in, and anything left at his old stall goes.

## New in 2.89a: the Stalker's eyes

**The Stalker's eyes glow.** A tiny red point sits at the centre of each of its black eyes, lit from within, so it shows in the dark: on a Dread Night you may see the two pinpricks before you see the rest of it. The same goes for the hidden follower, its figurines and its doll.

## New in 2.89: the old stories, and the Lantern's new legs

**The old stories.** The world's history comes out where you meet it:
- **The war, a thousand years gone.** The Underwater Kingdom was not always under the sea. It fled to the deep after great loss in the war, when the **Ethereal Gem** at its heart was badly broken and its elemental pieces scattered across the land; whoever found one found a power with it. The nine gems now say they are shards of it, and the Ethereal Gem tells where it came from. (Gems you already have pick up the new lore by themselves.)
- **Democratus**, an ancestor of the Royal Family, went rogue when his family wouldn't use the gem's power to help those in need. Cecil was involved. Walk with Democratus, Cecil and Bloo (**The Old War**) to hear them argue about it.
- **The War of Brothers.** Several hundred years later, Apophiss's land was dying and couldn't feed his people, so he came for his brother Omega's kingdom. King Omega's Chronicle tells it: offer him **a soldier's blade** for chapter VI.
- **Cecil's curse.** As a last resort, Cecil cursed Omega Island dark to drive Apophiss and his army off, and it never lifted. Offer King Omega **something sweet for the tea** for chapter IX. Pistachio and Cecil (the **Palace Household**) still talk about that night.
- **Now:** Apophiss has found out where the Underwater Kingdom keeps what is left of the gem, and is planning a campaign to take it. Queen Ava and Queen Pearl (**The Royal Family**) know what it would mean; Democratus and KillerWatt (**The Dread Court**) have their eye on the serpent.
- The trios' banter draws from each trio's whole pool now, not just its first three exchanges.

**The Arachno-Lantern walks properly.** It now steps through eight frames when walking and six when running, with a shorter stride, so its legs no longer scissor through each other. Its body bobs as each set of four feet plants. Swimming, its legs splay out to the sides instead of folding up over the pumpkin.

**Bloo** doesn't bury his head in his own shoulders when he swims, and his claw swipe no longer goes through his chest.

**The Lantern's Glare hits what you look at.** The beam from the saddle used to fire straight ahead at eye level whatever you were looking at, so it sailed over anything on the ground. It now follows where you look, and so does every other custom item that aims where you're looking.

## New in 2.88: the Dread bosses, Bender and Bones

**Three Dread bosses** *(hard mode only)*. Each waits at its own rare ruin, and its altar only wakes for the right three followers. Right-click the altar: it shows who's there (✔) and who's missing (✘).
- **The Malevolent Snowbeast** at the **Frozen Folly** (snowy lands). Pistachio's living top hat took fright and came down on a snowman, and made a monster of it. Ice-shard volleys that slow and freeze, a frost nova, a freezing glare from the hat's eyes; at half health, a blizzard and strays out of the snow. *Wakes for Pistachio, Celi and Tullius.*
- **The Watchful Witch** at the **Hexen Hollow** (dark forests and swamps). An old acquaintance of Cecil's who studied dark magic a little too hard and was swallowed by it. She drifts out of reach throwing hex bolts that wither, blinks away from anyone who closes in, and rings you with curse circles that burst (step out!). At half health she drains your life and calls up shades. *Wakes for Cecil, Apophiss and King Omega.*
- **The Chomping Sawshark** at the **Drowned Gate** (the deep sea floor). Woken in the great war, it has kept the Underwater Kingdom from surfacing ever since, and they say it swallowed Democratus whole. It chomps, rakes with its saw, charges through the water and drags you into a whirlpool. At half health it calls guardians. *Wakes for Emma, Bones and Queen Pearl.*
- Beat one and everyone near gets its **token**, Dread Tokens and spoils. Carry a token for a strong blessing, or set it down (sneak + use on a block) for a ward round it (sneak + punch takes it back). Vesper scraps one for 12 Dread Tokens.
  - **Frostbitten Token:** carried, Resistance, and cold can't slow or freeze you. Set down, monsters within 16 are slowed and weakened; Resistance for all.
  - **Hexbound Token:** carried, Strength and Night Vision, and monsters near you weakened. Set down, monsters within 16 are seared and lit up; Strength and Regeneration for all.
  - **Sawtooth Token:** carried, Water Breathing, Dolphin's Grace, Conduit Power and Strength in water. Set down, Conduit Power, Dolphin's Grace and Regeneration in the water within 24, and monsters there take a bite.
- **Vesper** sells a sealed map to each ruin (20 Dread Tokens).

**Bender** *(the goodest boy)*. A lean fawn dog with enormous upright ears and a dark little mask. Spend time in a village and sooner or later he trots out from between the houses. Give him a bone (or anything meaty) and he drops **Bender's Ball** at your feet.
- **Dig!** (his menu; every 5 minutes, on dirt, grass, sand, gravel, snow or mud): he digs something up. Tokens, emeralds, a Heartstone, a Medallion, Blood Crystals; now and then a diamond, a Lucky Token, a Trophy, even an Omni Token (and in hard mode, sometimes a Dread Token). Sometimes just a bone. He's very proud of the bone.
- **Sniff out treasure** (his menu; every minute): he finds the scent of the nearest buried treasure or old ruin, points the way with a trail of glints, and tells you which way and how far.
- He bites fast, **tackles** foes from 12 blocks away, **guard-barks** groups of foes into faltering (Resistance for you), and his charged **Good Boy!** is eight bites on foe after foe (Regeneration II for you). Beside him you have Luck.

**Bones** *(Emma's pet shark)*. A grinning grey shark with a stitched scar and a skull on his flank. On land he travels in a ball of water. Rarely, out on the ocean (swimming or in a boat), a fin cuts the water beside you. Give him a raw cod, salmon or tropical fish and he spits **Bones's Whistle** into your hand. If Emma's with you, she has a few words for him.
- **Ride him** (his menu). In water he goes where you look (up and down too) and fast. On land he floats along in his bubble. Water Breathing and Dolphin's Grace while you ride. From his back the whistle is **CHOMP**. Sneak to get off.
- He bites harder in water, **thrashes** foes, **torpedoes** through them, and his charged **Feeding Frenzy** heals you both with every bite. Near him you have Dolphin's Grace in water.

Both have the full set: a menu, sitting (right-click), a frame trick, a display-case figurine, a chibi doll from Cecil (and a golden one from the Ember Rat), three coats plus gilded, diamond and netherite versions, a rare aura (**Goodest Boy**, **Abyssal Tide**), a Raid Contract at the Recruiter, and a place on the Partner Wheel.

**New pairs:**
- **Bones + Emma, "Who's My Big Scary Boy?":** Dolphin's Grace and Water Breathing (Strength II while swimming); monsters round you slowed.
- **Bender + Dennis, "Digging Buddies":** Haste II and Luck II.
- **Bender + Bones, "Land and Sea":** Speed and Dolphin's Grace; monsters round you weakened.

**The Partner Wheel:** each partner's row now has a **⚙ Menu** button. It opens that follower's own menu (buffs and roles, wardrobe and cosmetics, everything the summon item's sneak-use opens) while the item stays on the wheel.

**Chatter on/off, right where you need it:** every follower's own menu (sneak + use their item) now has a **Chatter: on / off** button beside Wardrobe, and so does the Partner Wheel. It's the one switch for all your followers' unprompted quips and banter, and the menu comes straight back after you flip it.

**Dread monsters are more common:** 4% of hard-mode monsters (was 1.2%). On a **Blood Moon** in hard mode, 15% of the Overworld's monsters come up Dread (before, Blood Moons had their own roll and no Dreads at all). As before, they only roll near someone who has felled the Hollow King.

**The Stalkers, remade:**
- **Closer to the drawing.** A big round bald head with ears and a huge maw of jagged teeth, small black eyes red at the centre, a V of a torso with its ribs and chest showing, long arms with olive hooked claws, thighs and shins that bend, three-toed feet. Clean sage skin with soft olive shading, no blotches. The hidden follower wears the same model.
- **It moves like one of them now.** A Dread Night's Stalker is the full jointed model, not two stiff pieces gliding over the ground. Standing still, it draws itself up tall and lanky, swaying, its feet on the ground. Closing in, it drops onto all fours and crawls. Running you down, it goes flat out at a gallop.
- **Walls won't stop it.** If it can't get any closer to you for six seconds (you've walled yourself in, or it can't find the way), it goes rigid and screams for three seconds while the dark gathers round it. Then it comes straight through whatever is between you, a block a tick, and out beside you. Once every 30 seconds at most, and never into a Golden Cross's ground.
- **The night's own monsters are left alone.** A Dread Night no longer clears every monster that spawns (the game only spawned more all night, a strain for nothing). Zombies, skeletons and the rest walk it as on any night, alongside the Stalkers. A Dread Totem still keeps them off you.

**Model fixes:**
- **Bloo** has a cat-like snout, carrying his nose and snarl.
- **Ashur's** eyes are bigger.
- **Bender** no longer looks like he has eyebrows: the tan spots over his eyes are gone, and his mask fades out at the top instead of ending in a hard line.
- **Queen Pearl** sits properly now: down on the ground, legs out, with her dress over her lap. It used to hang stiff below her like a stool, with her legs poking through the front. Her dress rides higher when she sits: the shift to mid-thigh, the gown to just below the knee with white stockings under it.
- **Queen Pearl** no longer winks all the time: both eyes open, and she winks only for her Wink.
- **Queen Ava's** pale shoulder caps no longer cut into her shoulders: their outer half rides on her arms now, lifting with them when she raises a hand.
- **Queen Ava**, sitting, keeps her gown pooled round her; only her slipper toes peek out at the hem now, not up through the front of the skirt.
- **The Malevolent Snowbeast** looks as drawn: its jaws are unhinged, a white snow jaw dropped low with fangs, and the cyan is only the inside of its mouth. The old block of ice sat half inside its chest and face. Its hat sits on its head now instead of sunk into it (the head poked through the brim when it tipped), and its arms no longer vanish into its head in the slam.

**Angelic is now Holy.** The purified Regalia, its tools, the crowns and the wings are **Holy** (the Holy Ribcage, the Holy Sepulchre...), and they look the part:
- Their light is fire and gleaming light: a halo of little flames and glints, flames rising round you by day, embers on a Blood Moon.
- Their weapons and tools match: the Holy Sepulchre's quake, the Wither Nova (now the **Solar Nova**), the Holy Blade's Rend (now **Sun Rend**), the dig and the felling all throw flame and glinting light instead of souls and smoke. **What withered now burns**: foes are set alight and lit up instead.
- The Holy Bow's arrows trail light and set what they hit on fire (**Searing Shot** in place of Withering Shot; corrupt it again and it withers again).

**The Wings of the Damned purify too:** toss them down beside a Golden Cross like the rest of the Regalia and they come up **Holy**, pearl and royal purple feathers with gold, the same wings, trailing flame and light. They count toward the holy set; unpurified wings worn with it spoil it, like any other corrupt piece.

**Every follower stands on the ground:** a QC pass measured each follower's resting, walking and sitting poses against the floor and fixed the ones that weren't flush:
- **Bones's** ball of water rests on the ground (it hung half a block up).
- **Bloo** sits on the ground instead of a quarter-block above it.
- **The Arachno-Lantern** sits with its leg tips on the ground, not sunk into it.
- **Tullius's** blunderbuss hangs at a slant at his side, so its muzzle no longer goes into the floor.
- **Apophiss** lays his mace flat beside him when he sits (it stood down through the floor).

**King Omega at court** holds it three blocks out from his throne now, his tail and its soul flame curled up at his side. Standing at the throne's foot, his coil sat in the seat and his tail went through the purple back. Kings already at court move out by themselves.

**Nothing spawns in the Omega Palace.** No monster (or bat) can spawn anywhere inside its walls. His own ghosts and serpents still answer him, and a monster that follows you in from outside isn't stopped at the door.

**Fixes:**
- **The Stalker** (the hidden follower) no longer leaves his head floating behind when he vanishes. The same fix covers the other new followers' meeting rigs.
- **Golden Crosses** stand on the floor (or hang in front of the wall) where you set them, instead of sinking into the block.
- Vesper no longer talks in the chat. His mutterings show in the action bar now, and much less often.
- **Dennis's Ore Magnet and Pistachio's Spirit Jar work like satchels now.** Carried anywhere in your pack, each gathers its own kind within 8 blocks into itself (ores, metals and gems; mob drops), not into your pockets. Right-click to unfold it into a barrel (27 slots) and take things out; sneak or walk away to pack it up. No more switching on and off. When it's full it says so and leaves the rest on the ground.

## New in 2.87: the Royal Family, Bloo, two hidden hard-mode companions, and King Omega in hard mode

**Queen Ava** *(Emma's mother; hard mode only)*. Apophiss killed her long ago, but she still watches over the sea. Set down a conduit at night while Emma is with you and her ghost rises out of the water. Talk to her with Emma beside you and she gives you **Queen Ava's Locket**.
- **Living:** her Royal Ward (absorption every 15 s), the Tidal Lash, the Undertow (it drags foes in and slows them), and her charged **Tide of Crowns** (it lifts foes; for the crew, Conduit Power, Dolphin's Grace and Resistance).
- **Ghost form** (a button in her menu): the Spectral Touch withers foes and heals you; the Lament weakens and slows them; her **Requiem** burns the undead. Once every 3 minutes, **Mother's Watch** saves you at low health (Resistance IV and an instant heal).
- Her menu has her story in five pages: the war, the gem, the flight under the sea, the serpent, and what she wants for Emma.

**Queen Pearl** *(Emma's fun aunt, queen regent)*. Set down a cake by day on a beach, an ocean or a river, after you've met Emma. She'll come for a slice: hand her a cake and she gives you **Queen Pearl's Pearls**.
- **Casual:** a random Whim every 30 s (one of eight buffs), the Pearl Flick, the Wink (smitten foes slow down and weaken), and her **Royal Proclamation** (Strength, Regeneration II and Speed for everyone; she throws in an emerald or two).
- **Regal form** (she hates it, and says so): steady Resistance and Strength, Absorption every 30 s, harder hits, and **By Royal Decree**.

**Bloo** *(the beast of the deep woods; hard mode only)*. Democratus slaughtered his family in the great war. He fought beside the Underwater Kingdom's ancestors against him, but he hasn't forgiven humans since. Plant a sapling in a forest at night and he comes to see who is planting trees back. Give him raw salmon or cod and he hands you **Bloo's Claw**. He won't come near you if your Democratus is out.
- He never stops attacking: a **Claw Rake** every 0.7 s (it bleeds, and every hit builds **Frenzy**), a **Pounce**, a **Feral Roar** that makes foes cower, and his charged **Wild Hunt**, a four-second rampage from foe to foe.
- In a forest he hits harder and you regenerate. Near Democratus he hits harder still.

**The Stalker** *(hidden; hard mode only)*. One of the things from the Dread Night, the one that stopped hunting you. Survive a Dread Night to dawn wearing the **Stalker's Grin**. When the others come apart, one stays behind, crouching and looking at the face you're wearing. Right-click it holding **Dread Essence** and it follows you; it gives you **the Hollow Hook**.
- **Its claws go through armour, Protection and shields.** **Rend** every 0.8 s, and every third blow on the same foe takes a quarter of its whole health (up to 20 more). **Step from the Dark:** it folds into nothing and unfolds behind a foe. **The Stare:** foes freeze. Its charged **Harrowing**: seven strikes on foe after foe in five seconds.
- At night, or in the dark, it hits harder, and you see in the dark beside it.
- **Kin:** it's the only follower that comes out on a Dread Night, and while it's beside you the hunters never step out behind you for standing still.
- It doesn't speak.

**The Arachno-Lantern** *(a hidden mount; hard mode only)*. When the Scorching Arachno-Lantern falls in hard mode, everyone near who doesn't have one finds a **Kindled Gourd** in the embers. Use it and it cracks: a little Arachno-Lantern, about as big as a horse, unfolds out of it. Right-click it with the gourd and it's yours.
- **Ride it.** Press Ride in its menu (sneak + use the gourd). Walk to stride, jump to **leap**, and walk into a wall to climb it. Fire and falls can't touch you up there. Sneak to get off.
- From the saddle, the gourd is **the Glare**: a beam of fire from its eyes, 18 blocks ahead, every 3 s.
- On foot it fights beside you: Ember Bite, a Tongue Lash that drags foes in, a Stomp that throws them, and its charged **Ember Rain**. You're warded against fire near it.

All five have the full set: a menu, sitting (right-click), a frame trick, a display-case figurine, a chibi doll from Cecil (and a golden one from the Ember Rat), three outfits plus gilded, diamond and netherite versions, a rare aura, a Raid Contract at the Recruiter, and a place on the Partner Wheel.

**New pairs:**
- **Ava + Emma, "Mother and Daughter":** Regeneration II and Resistance; both heal.
- **Ava + Pearl, "Sisters of the Tide":** Water Breathing, Dolphin's Grace and Conduit Power (Strength II underwater).
- **Pearl + Emma, "The Fun Aunt":** Speed, Jump Boost II and Luck.
- **Ava + Apophiss, "Unfinished Business":** Strength II; monsters round you wither.
- **Ava + Tullius, "The Queen's Knight":** Water Breathing and Resistance for you and both of them.
- **Pearl + Pearlman, "Pearls of Great Price":** Luck II and Hero of the Village.
- **Bloo + Democratus, "Old Wounds":** Strength II; monsters round you weakened.
- **Bloo + Leo, "The Old Alliance":** Strength and Resistance; both tougher.
- **Bloo + Ashur, "Wildfire":** Fire Resistance and Strength; monsters round you catch fire.
- **The Stalker + Omega, "The Long Dark":** Night Vision and Resistance; monsters round you slowed.
- **The Arachno-Lantern + Ashur, "Hearth and Ember":** Fire Resistance and Strength; monsters round you burn.
- **The Stalker + the Arachno-Lantern, "Things in the Night":** Night Vision and Speed; monsters round you light up.

**New trios:**
- **Emma, Ava and Pearl, "The Royal Family":** Resistance II, Regeneration II, Strength, two more hearts, Conduit Power and Dolphin's Grace.
  - **Ethereal Echo** every 15 s: the shards of the gem flare, hurting every foe round you and healing the family.
  - **Bloodline Ward:** once every five minutes, when you're about to fall, all three save you. You're healed in full, get Resistance IV and Fire Resistance, and every foe near is blasted away.
- **Leo, Emma and Ava, "The Queen's Oath":** Strength II, Resistance II, Absorption IV every 40 s, and Leo's shield bash every 8 s.
- **Leo, Emma and Pearl, "The Regent's Court":** Strength, Speed II, Haste II, Luck II, and two Whims every 30 s.
- **Democratus, Cecil and Bloo, "The Old War":** Strength II and Resistance; every 12 s a bolt of the old storm strikes a foe; Bloo's Frenzy never fades.

**Hard mode only:** Ashur, Queen Ava, Bloo, the Stalker, the Arachno-Lantern and **King Omega**. Out of hard mode, Omega's tomb waits with its six crowns burning and doesn't stir.

**Fixes.** Bloo and the Stalker no longer freeze when a foe is knocked back to just out of reach (3.5 to 4 blocks): they close in again.

**King Omega: Re-challenge the King.** A new button in his court. In hard mode, once a day, he goes back down to his tomb and fights you again. Win, and he yields with a hoard, favour and **another Monocle** (his summoning item) for everyone in the room.

**The lore.** The kingdom wasn't always under the sea. A thousand years ago Democratus, a prince of its royal house, turned on his family when they wouldn't use the ethereal gem to help those in need. Cecil was there. The war broke the gem, scattered its elemental shards across the land (whoever found one gained its power), and drove the kingdom into the deep. Centuries later, Apophiss marched on his brother Omega because his own land was dying, and Cecil cursed Omega Island with darkness to drive him back. Now Apophiss is looking to the sea for what's left of the gem. Each new follower's story tells part of it.

## New in 2.86a: the Neighbor's face

- **His eyes.** The big white mask round both eyes is now all of his eye-white, one shape like Sonic's, with no separate whites inside the lenses. His irises are solid near-black with a faint blue glint and a white shine. They look straight out, each set just a touch toward his nose, no longer glancing to the side.
- **His mouth.** His lopsided smile sits off-centre, toward his left. His happy, shout and hurt mouths moved with it.
- **His fringe** stops above his glasses.
- **Dolls.** Cecil's Neighbor doll and the Ember Rat's golden Neighbor doll are rebaked with the new face. Ashur, the Chef and the Neighbor all have chibi dolls and golden dolls.

## New in 2.86: three new followers (Ashur, the Chef, the Neighbor) and sixteen new bonds

**Ashur, the fire-mage** *(found in the hot country)*. In a desert, badlands or savanna you may come across Ashur warming her hands. Offer her coal or charcoal and she hands you **Ashur's Cinder**: use it to call her, sneak + use for her menu.
- She fights with fire: a burning punch up close, fireballs at range, a Flamethrower when two or more foes crowd in, and her charged **Eruption**.
- Every blow builds her **Heat** (up to 10) and makes her hotter still. Near her you're warded against fire.
- Pairs with Celi as **Fire and Ice**.

**The Chef** *(hidden)*. Chef Fromage's old master: short, stocky, enormous eyes, a great zigzag moustache. Eat each of the five Prime meats once, then visit Chef Fromage: his master is there tasting the sauce. Hand him a Prime cut and he gives you **the Golden Ladle**.
- **Prime Presence:** farm animals killed near him drop their meat as Prime meat (the same amount, Looting and all).
- **Feed him** Chef Fromage's feasts (right-click him holding one). Each kind he tastes is yours for good as **Well Fed**: a full belly every few minutes, wherever you are (every five minutes with one kind, every minute with all five).
- All five kinds tasted, he becomes **the Master Chef** (80 health): pies at range, scalding soup for crowds, a charged **Meatball Barrage** and a **Crew Feast** every minute.

**The Neighbor** *(hidden)*. The musician from next door: beret, mime's mask and glasses, sailor suit, eighth-note wings and a baton. At night, in a village, put a record in a jukebox: he comes over to listen. Hand him a note block and he gives you **the Neighbor's Baton**. He's a support follower:
- **Tempo:** Speed and Haste while you're near him.
- **Healing Song:** when you're hurt or a fight is on, Regeneration II for everyone near him, followers included.
- **Sharp Note** at range, **Dissonance** for crowds (hurt, slowed, weakened), and his charged **Crescendo**: his crew healed, Strength and Resistance for ten seconds, and every foe near him hurt and thrown into the air.

Each of the three has the full set: a menu, sitting (right-click), a frame trick, a display-case figurine, a chibi doll from Cecil, outfits with gilded, diamond and netherite versions, a rare aura, a Raid Contract at the Recruiter, faces, and a place on the Partner Wheel.

**New pairs** (both followers within 16 blocks of each other, you within 24):
- **Ashur + Leo, "The Sunfire Oath":** Strength and Fire Resistance; both tougher.
- **Ashur + Emma, "Bonfire Friends":** Regeneration and Fire Resistance; both heal.
- **Fishy + Ashur, "Steam":** Fire Resistance and Water Breathing, and Conduit Power underwater.
- **Apophiss + Ashur, "Black Flame":** Strength II; every five seconds the monsters round you catch fire.
- **The Chef + Emma, "The Royal Banquet":** Regeneration and a bite to eat every half minute; both heal.
- **Dennis + Leo, "Hammer and Shield":** Haste II and Resistance; both hit harder.
- **The Neighbor + the Chef, "Dinner and a Show":** Speed and a bite to eat every half minute; both heal.
- **Apophiss + Democratus, "Death and Dominion":** Strength; monsters round you wither; both tougher.
- **Fishy + the Neighbor, "The Bubble Ballad":** Luck and Water Breathing (Dolphin's Grace underwater); the Neighbor's song comes round twice as fast.
- **The Neighbor + Apophiss, "The Serpent's Serenade":** monsters round you are charmed (slowed, weakened); Apophiss's Wrath builds faster.
- **The Neighbor + Omega, "Requiem":** Resistance and Regeneration; the undead round you burn.

**New trios** (all three at your side):
- **Ashur, Emma and Leo, "The Hearth Guard":** Fire Resistance, Resistance and two more hearts; the three tougher.
- **Leo, Celi and Ashur, "Frost, Flame and Steel":** Strength and Resistance; every 20 seconds frost and flame burst round you; the three heal.
- **The Chef, Fishy and the Neighbor, "The Dinner Party":** Speed, Luck and a bite to eat every 20 seconds; the three heal.
- **The Neighbor, Omega and Apophiss, "The Midnight Opera":** Strength II and Night Vision; monsters weakened, the undead burning; the three tougher.
- **Emma, the Neighbor and the Chef, "The Royal Feast":** Regeneration, two more hearts, Haste and a bite to eat every 20 seconds; the three heal.

(Ashur + Celi, Dennis + Pistachio, KillerWatt + Apophiss, Dennis/Leo/Emma and Apophiss/Democratus/KillerWatt were already bonds.) Every pair and trio has its own banter and a hidden achievement.

**Faints:** every follower now rests for 2 minutes after fainting.

## New in 2.85d: seven new heist fights, the rats' calls, the Nether and End rooms' coin, a scarier Stalker, a royal angelic set

**Seven new fights.** Fight turns used to draw from four rooms (the Counting House, the Arcane Study, the Champion's Pit and the Sky Isles); now they draw from eleven:
- **The Strongroom Siege** *(Tiers I-V)*: safecrackers go for the Teller's strongbox while the guards hold you off. Three waves. A bar over the box shows how much more it can take. If they crack it, that costs a try and the siege starts over.
- **The Sinking Vault** *(II-V)*: squares of the floor give way under the fight, one every few seconds. Fall into the hay pit and you're back at the door. Two waves and a captain. The floor mends when it's won.
- **The Hog Pens** *(I-IV)*: vault boars charge out of their pens, then come their keepers, then the Swineherd.
- **The Crossfire Gallery** *(II-V)*: archers stand on the balconies down both long walls, with guards below. The ladders at either end go up.
- **The Hall of Mirrors** *(III-V)*: glass everywhere. First come guards, then the Mirror Thief, an evoker who calls fangs up through the floor. At Tier V he brings two shard wraiths (they fade after 45 seconds, so none can hide in a wall).
- **The Spider Larder** *(I-V)*: webs and bones. Spiders drop from the ceiling, then the cave spiders come, then the Broodmother.
- **The Flooded Vault** *(II-V)*: knee-deep water slows every step. The drowned rise out of it (with tridents from Tier III), then the Drowned Bailiff appears, with a guardian at Tier V.

Every new fight bars its door when it starts; a crewmate left at the bars is let through. If the whole crew is out of the room for ten seconds, the fight starts over, so nobody gets locked out.

**Safer fights everywhere:**
- **No breezes where you can fall.** Rooms with a drop (the Sky Isles, the Void Garden, the Sinking Vault, the Rafters, the Girders, the Climb, the Spire, the Grapple and the tile pit) never keep a breeze: one that turns up there becomes a Vault Hexer, a witch. The Sky Isles' own gales are hexers now too.
- **No illusioners anywhere.** None spawn in the pack; one that turns up is removed.
- **Fire goes out in the heists.** Raiders in adventure mode can't punch fire out, so any fire near a player in the Gilded Gutter (a blaze's, say) goes out within a second.

**The Fire Extinguisher** (Salty Sal, the Dockmaster, 2 Tokens): use it to put out every fire within 15 blocks (a 30 x 30 square, 8 blocks up and down) and any burning mob nearby. It never runs out, works once every 5 seconds, and passes the heist coat check.

**The new rooms checked:** a new tool (`tools/room_audit.py`) builds each new room in every tier's materials and checks its doorways, a walkable way from the entry to the exit, and every foe's spawn (never inside a block, always where a raider can reach it, with room for big foes). It caught two Hall of Mirrors guards spawning inside the free-standing mirrors, boars and spiders spawning against props, Sinking Vault guards over squares already gone, and the Flooded Vault's loot piles floating on the water; all fixed.

**The rats' calls.** A won heist now and then turns up an **Ember Rat's Call** or a **Void Rat's Call** in the haul: 4% each, for every raider, at any tier (Pearlman's Bell is 5%).
- Blow the Ember Rat's call in the Nether, or the Void Rat's call out in the End past the dragon's island, and that rat sets up shop nearby, whatever the odds.
- Nothing is used up if the rat is already out, there's no floor nearby, or you're in the wrong place.

**The Nether and End rooms pay in the rats' own coin.** The heists' Nether room (the Blaze Forge) and End room (the Void Garden) now pay the coin the Ember Rat and the Void Rat trade for:
- Win a heist after your crew beat the Forge, and each of you has a 60% chance of 2-4 **Ember Scales** in the haul.
- After the Garden, the same chance of 2-4 **Void Shards**.

**The Stalker**, made more frightening:
- Its legs and arms are much longer and thinner, with knotted knees and elbows. The arms hang far past where arms should end and rise into longer claws. It stands about 3.4 blocks tall.
- Its face is blank: no brow, no nose, no eyes, just two long, empty hollows with something dark run down from them, in a longer, narrower skull. The Stalker's Grin hat wears the same face.

**The angelic set and crowns, prettier.** The washed-out white-gold is gone:
- The metal is pearl white, shading into royal purple and then royal blue in its shadows.
- Grips, the bow's wood and the crowns' red jewels are rich gold; their gems are sapphire and amethyst.
- The armour on the body matches, still with its gold trim.
- The names read "✦ **Angelic** *(royal blue)* ... ✦", and the halo is purple and blue with gold at its points.

## New in 2.85c: the Rat Race (Goal Day)

The owner's "Goal Day", renamed **the Rat Race**: one day's job for the whole server, raced against the sunset.

**Starting one:** buy a **Starter's Pistol** from Goldtooth, in the heist den or the Lounge, for 2 Gutter Medallions. Fire it (use) in the Overworld between dawn and mid-afternoon:
- Everyone hears the race is on, and a gold bar shows the job, the count and the target.
- There's one race a day, and none while one is running. Fired too late, in the gutter or a second time that day, the pistol is handed back.

**The job** is drawn from 15, never the same twice running:
- **Mine:** iron, gold, copper or diamond ore, or nether quartz.
- **Gather:** chop acacia logs, dig sand or quarry obsidian.
- **Slay:** blazes, endermen, wither skeletons or guardians.
- **Other:** catch fish, breed animals, or trade with villagers.

**Scaling:** the target grows with the players online. It uses the most seen during the race, so it only ever goes up. Alone, it's 30 iron ore; with two players, 45.

**Counting:** everyone's work counts, wherever they are. A mined block that was set back down comes off the count again, so carrying ore in and mining it nets nothing. It has to be the world's own.

**No penalty:** if the sun sets first, the race is simply lost.

**The prize:** win, and everyone online gets 3-6 Tokens and one draw:
- Medallions or a Trophy.
- A **Lucky Map Fragment**, one you don't carry yet.
- A **Lucky Horseshoe** (new).
- A Crimson Effigy.
- Pearlman's Bell.
- A Vorn Fleet Beacon, once the fleet has noticed the world.
- Three Lucky Scratch Cards.

**The Lucky Horseshoe:** hang it up (use) and tonight is a Lucky Night. It won't hang on a Blood Moon day, on a Dread Night, or when tonight is already lucky; you get it back.

**Lucky Map Fragments from heists:** a won heist already turns one up now and then (6% at Tier I, up to 14% at Tier V), always a piece you don't carry yet.

## New in 2.85b: angelic forging

The Hollow King's Regalia and Apophiss's crowns can be **purified**. Toss one down beside a **Golden Cross** (Vesper, 1 Dread Token): light gathers round the cross, and after a few seconds the piece comes up **angelic** and the cross is spent. It keeps every enchantment.

**What gets purified:** all thirteen pieces. The four Regalia armour pieces; the blade, pick, axe, shovel, hoe and bow; the Sepulchre (the mace); the True Crown and the Unbound Crown.

**Angelic pieces** have no new stats:
- They look white and gold, with a gold trim on the armour and gold motes and a halo in place of the black fire.
- They're named "✦ Angelic … ✦".

**The Regalia's power changes hours.** Wear angelic pieces (and no corrupt ones) and the Regalia sleeps by night and wakes by **day**:
- +15% damage from dawn to dusk.
- +30% at high noon (6:00-7:30 in game time) under a clear sky.
- The **Blood Moon** still wakes it fully.

Mixing in one corrupt piece brings back the old night Regalia.

**Angelic crowns** give their night gift (Strength II and regeneration) **by day** and on a Blood Moon. They wear a gold halo, and a placed crown glows gold.

**Corrupting it back:** toss an angelic piece onto **Apophiss's seal** in the Hollow's throne room. Black fire takes it, and it comes back as it was.

## New in 2.85a: Dread Nights

**How one comes.** Every Dread monster killed in hard mode is counted. Once the count passes a threshold (rolled between 30 and 70), the next night that isn't a Blood Moon is a **Dread Night**; it takes the place of a Lucky Night or an invasion. At dusk the world goes quiet and everyone in the Overworld is warned. A **Dread Bell** (Vesper, 3 Dread Essence) makes tonight one on purpose.

**The night** (the Overworld, dusk to dawn):
- No hostile monster spawns, and the ones already out flee. Followers won't come out; any that are out go home.
- Nobody can sleep. A red bar counts down to dawn while the dark breathes: a heartbeat, whispers, red motes, the light failing now and then.
- Everyone who has beaten the Hollow King is **hunted**.

**Stalkers**, after the owner's drawing: tall, thin, sage-olive things with their ribs showing, long hooked claws raised, and a bald head tipped back over a gaping maw. In the dark you see only their red eyes.
- They can't be killed. They rise at least 30 blocks away, whatever the light.
- Their blow goes through armour, Protection, Resistance and shields, and takes a third of your health plus absorption, so **three blows kill anyone**.
- One hunts you at first, two after midnight, three before dawn.
- They're quicker than you walk but slower than you sprint. Get 64 blocks away and they lose you, until a new one rises 15-30 s later.
- **Stand still** for 8 seconds (there's a warning at 5) and one steps out of the dark right behind you.

**The Golden Cross** (Vesper, 1 Dread Token). Sneak + use to set it on a floor or a wall. Stalkers won't come within a 30x30 square of it (15 blocks every way): they're thrown back at its edge and never rise or step out inside it. Punch it to take it back.

**Dawn.** The Stalkers come apart. If you were hunted for most of the night (6 minutes in the Overworld) and didn't die, you get **3 Dread Essence**, plus 1 for every Stalker you outran (up to 3 more).

**Dread Essence** at Vesper: 2 buys 3 Dread Tokens, 3 a Dread Bell, 6 the **Stalker's Grin** (a hat of their face, eyes lit). Toss down **16 Essence with 4 Dread Tokens** to forge a **Dread Totem**: carried, no monster spawns within 32 blocks of you, and monsters near you won't turn on you (nor will a Dread monster's Pulse and Mark). It does nothing against Stalkers; only the cross does.

Operators: `/function bm:admin/dread_night` starts one now; `/function bm:admin/dread_kit` gives crosses, bells, essence, a totem and the Grin.

## New in 2.84d: the Omni Token, golden dolls, the Eldritch Panoply, and hard mode only for King-slayers

**The Omni Token** (a ground forge). Toss a **Dread Token**, **16 Ember Scales** and **16 Void Shards** down together and the three fuse into one Omni Token. It is the only thing the field rats' new stock takes.

**Golden dolls at the Ember Rat** (1 Omni Token each). There's a solid-gold version of every follower's chibi doll. A follower's golden doll only shows on his list once you've met that follower; until then it stays "a golden doll still under wraps". If several players are near him, he goes by whoever is closest. Sneak + use on a block to set the doll down, and punch it to pick it back up. A doll that's been set down works for everyone within 8 blocks:

| Doll | Effect | Doll | Effect |
|---|---|---|---|
| Emma | Regeneration | Tullius | Water Breathing, Dolphin's Grace |
| Cecil | Fire Resistance | Frog | Jump Boost II |
| Celi | Speed | Donado | Luck II |
| Zib | Night Vision | Wilfrey | never hungry (Saturation) |
| KillerWatt | Strength | Fishy | Conduit Power |
| Leo | Resistance | Dennis | Haste |
| Democratus | monsters slowed | Pistachio | monsters glow (16 blocks) |
| Apophiss | monsters weakened | Omega | the undead burn (10 blocks) |
| Pearlman | Hero of the Village | | |

**The Eldritch Panoply at the Void Rat** (paid in Omni Tokens), with its own models: bone, flesh and void, with eyes that blink and glow.
- **Armour**: Crown of Eyes (3), Carapace (4), Greaves (4), Treads (3). The full set gives 24 armour, 20 toughness and +16 health. Wearing all four gives Night Vision, keeps Darkness and Blindness off you, and weakens monsters within 6 blocks. Anything that hits you is **lashed back** for 3 damage and Wither.
- **Maw of the Outer Dark** (4): a toothed greatsword with an eye in its pommel. 13 attack damage. One hit in three it bites again (4 damage through armour, plus Wither), and every kill gives you two hearts of Absorption.
- **Gnawing Pick** (2): Haste I while held, and +2 block reach. **Rending Axe** (2): +4 damage. **Burrowing Spade** (2): digs twice as fast.

**Hard mode is only for those who beat the Hollow King** (current conquest 6):
- **Vesper's trades** are veiled ("Vesper's wares are veiled") while anyone within 6 blocks of him hasn't beaten the King. His Ledger turns them away too.
- **Dread monsters** only roll where the nearest player has beaten the King.
- A Key of New Beginnings resets your conquest, which also takes these away again until you beat the King once more.

Operators: `/function bm:admin/omni` gives 16 Omni Tokens, every golden doll and the full Panoply.

## New in 2.84c: the armour rebalance, alien gear and the Partner Wheel

**The armour rebalance.** Hero of Time keeps the biggest numbers (20 armour, 16 toughness, +16 health across the set), but the other end-game sets now come close, each keeping its own bonus as its trade-off:
- Shadowstep III: +1 toughness and +2 health a piece (20 armour / 12 toughness / +8 health; still the light, quick set).
- Architect III and Tidecaller III: +1 toughness and +3 health a piece (20 / 16 / +12).
- Crimson Revenant: +1 toughness and +2 health a piece (20 / 16 / +16).
- Vampire Lord and the Dawnbringer: +1 toughness and +2 health a piece (20 / 16 / +12).
- Juggernaut III (32 / 16 / +12) and the Gilded Fortune set (20 / 16 / +16) were already level with Hero of Time.
Vesper's reforged versions gain the same. Pieces you already own update themselves (protection past V adds nothing in vanilla, so toughness and health are where the sets differed).
- **A re-sync no longer wipes upgrades.** When an item updates to a new version, it now keeps its Dread tunings and its auction infusion. A gravity infusion can no longer overwrite another infusion on the same boots.

**Alien gear at Zorp's** (aboard every Donadian mothership):
- **Donadian Xenoplate** (four pieces, Xenite): 20 armour, 14 toughness, +8 health. Full set: Jump Boost, Night Vision and a **Deflector**, two hearts of shield that recharge every 40 seconds.
- **Plasma Cutter** (Green Xenite): every hit sets the foe alight and lights them up.
- **Graviton Edge** (Violet Xenite): one hit in four throws the foe into the air.
- **Phase Saber** (Cyan Xenite): quicker to swing; one hit in five cuts straight through armour for 6 damage.
- **In hard mode Zorp's stock grows** (Red Xenite and Power Cells):
  - **Vorn Warplate**: 20 armour, 18 toughness, +12 health. Full set: above half health, Strength and Speed; under a third, a **Shockwave** hurts, slows and throws back every monster within 5 blocks (a minute's rest).
  - **Vorn Annihilator**: a heavy, slow greatsword (+4 damage); one hit in four arcs to three more monsters.
  - **Graviton Pick**: full mining speed underwater, and a quarter faster everywhere.
  - **Donadian Antennae** (a hat) and **Tractor-Beam Treads** (a trail): cosmetics.

**The Partner Wheel** (Cecil, 3 Medallions): every partner on one item.
- Hold a partner's summoning item in your off hand and use the wheel: the item goes on.
- Use the wheel on its own: for each partner on it, **Call** them (or **Send them home**), or **Take the item back** off the wheel.
- Only partners you've put on it are listed; nobody you haven't met shows up.
- While you carry the wheel, its partners count as with you: they don't go home, they come back after a faint, and Emma, Leo or Wilfrey's grave won't hand you a second copy. Put the wheel down and they go home, as with any summoning item.
- The wheel remembers your partners: lose it, and a new one opens to the same ones.
- It stays at the heist coat check, like the summoning items (heist partners come from the Ledger).

Operators: `/function bm:admin/alien_gear` gives every new alien piece.

## New in 2.84b: hard mode's Dark Auctions, hard replays and the community pots

The second part of the hard-mode list. The armour rebalance, the partner wheel, Dread Nights and the Stalkers, the golden cross and Goal Day follow in the next packages.

**Hard mode's Dark Auctions.** In a hard-mode world every Dark Auction opens with two lots of its own (marked ☠) before the usual sale: one infusion and one artifact.
- **Infusions** (opening bids 10-14 Medallions) power up a piece of gear for good. Hold the item in your off hand, then hold right-click with the infusion. One infusion per item; a second is refused and handed back.
  - Weapons: **Lifesteal** (every kill heals two hearts), **Frenzy** (a kill gives Speed II and Strength I for 6 s), **Reaper** (8 more experience a kill).
  - Tools: **Quickhand** (Haste II while held), **Deepsight** (Night Vision while held, below y 50).
  - Armour: **Vitality** (Regeneration I while worn), **Emberward** (Fire Resistance), **Swiftstride** (Speed I), **Tidebound** (Water Breathing, and Dolphin's Grace in water).
- **Artifacts** (opening bids 7-10 Medallions): the Shard of the Hollow Crown, a Vorn Star-Chart, the Drowned Bell, a Petrified Dread Heart, the Rat King's Ledger of Debts and the First Black Market Key. Sneak + use on a block to set one down on display (each has its own faint particles; punch it to pick it back up), or scrap it at the Scrap Bin for 4-6 Medallions.

**Hard replays.** In a hard-mode world, a dungeon boss fought with someone who has beaten the Hollow King is a hard replay: 75% more health, healed to full, Strength and Resistance, and the minions that join later are buffed too. Winning one pays 2 Blood Moon Crystals, and the first win of each dungeon gives that boss's **relic** (1 in 5 after that). Relics work anywhere in your pack:
- **Broodmother's Heartsilk**: poison never takes hold; Jump Boost I.
- **Frost Marksman's Rimeheart**: slowness never takes hold; Speed II on ice and snow.
- **Tyrant's Pearl**: in water, Water Breathing, Dolphin's Grace and Conduit Power.
- **Archmage's Focus**: Weakness and Mining Fatigue never take hold; Luck I.
- **Bobbery's Fuse**: Fire Resistance and Haste I.
- **Hollow Crownshard**: the Wither never takes hold; Strength I.
- **Golden Egg of Plenty**: Luck II and Hero of the Village.

**Community pots** (the Banker's Card: account page, Community Pots). Everyone's Tokens go into shared pots; a full pot unlocks a buff for the whole world, for good. Give 10 or 50 at a time (from your pockets first, then your bank; a pot only takes what it still needs). Once a pot is full, each player can switch its buff off or on for themselves. No buff works inside the gutter.
- **Lamplighters' Fund** (250): Night Lights - Night Vision for everyone at night, in the Overworld.
- **Harvest Guild** (300): Bountiful - Luck I.
- **Miners' Union** (400): Quick Picks - Haste I.
- **Couriers' Guild** (400): Fleet Feet - Speed I.
- **Hearth Fund** (500): Second Wind - under 3 hearts, Regeneration II for 5 s, then a minute's rest.
- **Bounty Office** (600): Hunter's Purse - every monster killed has a 1 in 30 chance of a Token.

Operators: `/function bm:admin/hard_lots` (every infusion, artifact and relic), `admin/pots_fill` (fills and unlocks every pot) and `admin/pots_reset` (empties them).

## New in 2.84a: hard mode, and Vesper the Dread Broker

The first part of the hard-mode list. The rest (hard-mode Dark Auctions, dungeon replays, community pots, the armour rebalance, the partner wheel, Dread Nights and the Stalkers, the golden cross, Goal Day) follows in the next packages.

**Hard mode**
- **It wakes once anyone has beaten the Hollow King**, including worlds where someone already has. The first second such a player is online: a thunderclap, a moment of darkness, a HARD MODE title and word of what has changed. It stays on (operators can switch it off on the settings page).
- **Blood Moons every 15 days** (the settings page can still change it).
- **Night monsters roll again** in the Overworld, the Nether and the End: 1.2% become Dread, 6% Champions, 18% Elites. Of the rest, three in four get Strength and Resistance, and one in five of those at level II. Blood Moons, invasions and lucky nights keep their own rolls.
- **Dread monsters** (zombies, skeletons, spiders, vindicators, husks and the rest; not ghasts, phantoms or shulkers): four to five times the health, netherite with a black-red trim, Strength II and Resistance, and a chill that dims the light near them. Twice a fight they gather themselves:
  - **the Pulse**: the ground around them boils red for a second and a half, then bursts (7 damage, straight through armour);
  - **the Mark**: souls fall on the spot you're standing for a second and a quarter (9 damage, through armour).
  Step out of either and it misses. They drop what a Champion drops plus a 1 in 12 Blood Moon Crystal, never Dread Tokens. Every Dread kill is counted.

**Dread Tokens**
- **5 Black Market Trophies make one**, and one breaks back into 5: at Vesper, or on the Banker's Card's Exchange page (Trophies into Tokens only once the world is in hard mode).
- **The Rat Bank keeps them** like any currency (since 3.2i, savings pay interest in Tokens and Lucky Tokens only).

**Vesper, the Dread Broker** stands in the red-and-white stall on the Fountain Plaza, only while hard mode is on.
- **His trades** (right-click him): Trophies to Dread Tokens and back; a Sealed Palace Map to the nearest Omega Palace (1); the Auctioneer's Writ, which owes a Dark Auction tonight (2, one a day); the Serpent's Summons, so the next time you beat Apophiss you get the True Crown and the Mace (6); the Echo of the Hollow King, so he waits for you again and his first victory pays again (6); the Dread Compass (1); the Halo of Thorns and the Dreadwalker's Boots (2 each); and the long-term goods:
  - **Bottomless Bucket** (6): water that refills itself.
  - **Harvest Scythe** (10): reaps and replants every ripe crop within 3 blocks.
  - **Dawnbreaker Hourglass** (12): the sun rises early for everyone, once every 3 days, never on a special night.
  - **Dread Lantern** (16): set it down; no monster rises within 48 blocks.
  - **Mender's Altar** (18): set it down; within 5 blocks your armour and held tools slowly mend.
  - **Tome of Eternity** (24): makes the item in your off hand unbreakable.
- **His Ledger** (the black book on his counter) opens his services. He takes tokens from your pockets first, then your bank account.
  - **Followers' Wards**, for every follower you call, at home and on heists: Ward I-III (+3 armour and +1 toughness a level), Vigor I-III (+10% health a level), 3/4/5 tokens a level; Swift Return I-II (a faint rests 80 seconds, then 45, instead of 2 minutes), 3/5 tokens.
  - **Tuning**: the weapon, tool or armour piece in your hand takes a tuning of your choice, a token a level. Weapons: attack damage, swing speed, reach, luck. Tools: mining speed, efficiency, block reach, luck. Armour: armour, toughness, health, knockback resistance, speed (boots only). Up to 2 levels of any one kind (3 for damage and swing speed) and 4 in all on any item. **Unbind** takes every tuning off and gives every token back.
  - **Reforging** past the old maximum, with the item in hand:
    - Hero of Time becomes **Fierce Deity** (4 a piece);
    - Juggernaut III becomes **Bastion**, Shadowstep III **Umbral**, Architect III **Master Mason**, Tidecaller III **Leviathan**, Crimson Revenant **Sanguine Lord**, Vampire Lord **Nosferatu** (3 a piece);
    - Biggoron's Sword, Kong Krusher, Giga Koopa's Greataxe, the Bow of Light and the Ultra Hammer become **Oathbreaker** (kills heal), **Abyssal Excavator** (Haste II, Night Vision deep down), **Worldfeller** (every swing cleaves), **Starpiercer** and **Meteor Maul** (6 each);
    - any Shifting weapon, tool or armour becomes its **Dread-forged** version, with higher enchantments under every form (4).
    Each reforged set keeps the old set's bonus and adds its own (for example the Fierce Deity's last stand: under a third of your health, Resistance II for 6 seconds). Unbind tunings before reforging.

## New in 2.83b: what the den sells passes the coat check

- **Everything Goldtooth, the Recruiter and the Tailor sell now passes the coat check.** Until now only the Bond Sigil of Mending was on the Fixer's list. The other seven sigils (Fury, Bulwark, Swiftness, Warding, Fortune, Vigor, Sight), the Fixer's Lamp and Card, and Goldtooth's plain goods (golden apples, pearls, totems, diamonds...) were held at the next heist's door. Now they all go in with you. The list is read from the shopkeepers' real stock, so whatever they sell later passes too.
- **Goldtooth's plain goods are marked as his.** A golden apple bought from him passes; the same apple brought from the overworld still waits with the Fixer.
- **No more getting stuck in the Locker Hall:** on a heist, the hall's plate back to the den used to turn away anyone carrying something the coat check didn't know ("only heist tools go back into the vault"). A sigil bought from Goldtooth did that, and with no locker to leave it in, you were stuck. Anything bought in the den now takes you back.

## New in 2.83a: the Dark Auction keeps its word, and the Sculptor's step-up

- **The Dark Auction's gate sign now follows the real Blood Moon.** It used to count to every 30th night, while the auction actually follows the Blood Moon (its period on the settings page, Blood Moon off, a skipped moon). So the sign could say "tonight" on a night when the auction wasn't going to happen. The sign, the warning and the catch-up now all use the same rule as the moon, so if the sign says tonight, the doors open at dusk and the first lot is called at midnight.
- **Bidding paddles after a stopped auction:** an auction stopped partway now clears who already got a paddle, so the next sale hands one out again.
- **Heist Dig room (Sculptor variant), no more softlock:** the 3x3 calcite cube could leave its top-middle block out of reach. A step-up of the room's own pillar blocks now stands beside the cube: two steps and a ledge level with the cube's top, so you can always chisel from above.

## New in 2.83: the less urgent list, part one

- **The Sunken Throne's crew fight back.** Drowned only hunt someone who's in water or out at night, so on the temple's dry floors they stood about. The Tyrant's crew are now Tidebound Sailors (zombies in turtle shells, with tridents and swords) and Barnacle Bowmen (bogged): in the spawners, the waves, his calls and the fail mob. Dungeons already built pick this up too. The Drowned Tyrant himself stays a drowned in his pool; he answers a blow, and his slam and surge don't need water.
- **Invasion nights are harder, and better paid** (still short of a Blood Moon):
  - The Vorn come down more often: a surge about every 3 seconds under open sky, up to 12 around you (was 1 in 5, up to 8).
  - Troopers have 40 health and hit for 6 (were 30 and 4); saucers have 50 health.
  - Half the night's monsters are bioengineered (was a third), with 80% more health and a third more damage.
  - Every Vorn and bioengineered monster you kill may drop an extra Token on top of its shards: 1 in 2 for troopers, saucers, big slimes and bio phantoms, 1 in 5 for the rest.
- **Blood Moon heists can be won solo with an upgraded kit.** Their guards were the overworld's Blood Moon vindicator (120 health, full netherite, a Sharpness VI axe, Strength II and Resistance). A heist's Blood Moon Guard is now its own: the tier's health plus half again, diamond armour, a Sharpness III diamond axe and Strength I. They still drop Blood Crystals. Your followers get Resistance I and Regeneration I near Blood Moon foes.
- **Medallions and Trophies break back down at no loss**, at Old Barnaby and the Fence: 1 Medallion for 5 Tokens, 1 Trophy for 4 Medallions (the rates they're made at).
- **The Banker's Card has an Exchange page** that changes your account's Tokens, Medallions and Trophies up or down, no fee.
- **The Banker's Card can auto-deposit.** Switch it on in the card's menu, and while you carry the card every currency the bank keeps goes straight from your pockets into your account. You always keep 8 Tokens on hand for heist fees. It rests for 30 seconds after you take something out, and never runs in the gutter.
- **Dennis's Ore Magnet and Pistachio's Spirit Jar** (16 Tokens each, from a button in their shops). Right-click to switch one on. While it's on, anywhere in your pack, ores and raw materials (the Magnet) or mob drops (the Jar) within 8 blocks fly to you.
- **Full bags say so.** The Vacuum Satchel, the Prime Cooler and the two collectors tell you when they can't fit any more, at most every 10 seconds.
- **The Trophy Stand faces you.** An item display shows a model's back toward the way it faces, so the stand stood back to front: the tall panel faced you, the trophies hovered over the low step and the laurels sat inside the panel. The stand and its trophies are turned round, stands already placed turn by themselves, and the steps stop at the back panel, so the back no longer flickers.
- **Floor display cases are solid:** stand on them. An invisible barrier fills the case's block and goes when you pick the case up. Cases already placed get it too.
- **The Emma doll's bald patches are covered:** her side locks now reach the hair behind and up under the cap.
- **The vault's gallery goes all the way round.** The guardian's hall had two ledges down the long walls that stopped three blocks short of each end, with nothing along the short walls. It's now one two-wide ring round all four walls, with the same four ladders.
- **Guards can't hide under a room.** A guard sunk into a room's floor, or stuck just under it (like the Prime Mirror Thief under an Arcane Study), still counted as inside its room, so it was never sent back, and the room couldn't be cleared. Any guard below the floor is now brought back up to the middle of its room. (The Crumbling Rafters' pit is left alone.)
- **A market rebuild finishes even if you walk away.** The rebuild holds the market's chunks loaded while it waits; if the player who came near left first, they stayed loaded for good. It now finishes on its own.
- **Followers come back after a faint only if you're carrying their item.** 2.82t's return called them back regardless, and Wilfrey, who didn't go home when his locket was put away, could pile up and fill your follower slots. The return now waits until you have the item on you, and Wilfrey heads home three seconds after his locket leaves your inventory, like everyone else.
- **Where the vault gems went:** since 2.67 they aren't at Goldtooth. The Recruiter in the den sells all nine ("Vault gems ›", at the bottom of his page).
- **Emma, Leo and Celi turn up for everyone:**
  - Emma: anyone without her ribbon can still hear her humming. She now also turns up in plains and birch woods, at 1 in 15 a minute (was 1 in 20).
  - Celi: 1 in 25 a minute in the snow (was 1 in 40). She no longer stands a block up in the air over a thin snow layer.
  - Leo: a fort that's already been held opens again for anyone without his crest. New forts generate a little closer together.

## New in 2.82t: urgent fixes - the Ledger, the Dark Auction, the Hollow, Wilfrey, followers, satchels

- **Your Ledger can't be dropped in the gutter.** Thrown in the den, the Lounge or a heist, it bounces straight back to you, like the kit's weapons.
- **The Dark Auction survives a night slept through.** Its doors used to open only between 17000 and 18000 ticks, and beds work from about 12540, so a world that always sleeps at nightfall never had an auction. The doors now open at dusk (12000) on a sale night. If everyone sleeps after that, the first lot is called at daybreak.
- **The Hollow stays standing.** Mob griefing stays off while the Hollow King (either form) is alive in the Hollow Throne, not only while a player is inside. Dying or leaving mid-fight used to switch it back on while the Wither carried on.
- **The final boss's Regalia:** Tombstride Treads now have Depth Strider III and the Deathmask has Aqua Affinity. Copies you already own update themselves (item version 40).
- **Wilfrey's locket is a click.** It no longer needs a one-second hold or vanishes for a moment. Sneak + click opens his menu: Call him / Call him over, **Send him home**, and Wardrobe. His fall now costs 2 minutes, not 30.
- **Followers rest 2 minutes after fainting** (was 5; heists keep their 45 seconds). When the rest is over, they **come back by themselves** wherever you are outside the gutter. Switch this off per follower on their wardrobe page ("Back after a faint").
- **Summoning items are earned once.** Dennis's horn and Pistachio's cloche come with the fiftieth trade. Lose one and it takes 50 more trades without it to get another (the action bar counts down). Fishy's bowl is replaced only by asking Fishy himself, with **A spare Pocket Bowl** on his Cabinet page at his desk.
- **Every Vacuum Satchel is its own bag again.** Your old shared satchel contents move into the first satchel you use. **Filter:** right-click with an item in your other hand and the satchel only takes that kind (up to 5 kinds). Do it again with the same item to take it off the filter.
- **A satchel's or Prime Cooler's barrel broken while it's out** puts everything back into the item instead of scattering it.
- **The Prime Cooler switches on and off** like the satchel: right-click toggles its gathering, and sneak + right-click sets it down as a barrel.
- **Apophiss is weak to fire, in both forms.** A Cecil or KillerWatt with the Fire Gem (or Wraithfire) does 8 extra damage per hit to him.
- **Lucky map pieces and Vorn Skiff parts:** each find is a piece you aren't carrying, while one is still missing. The last piece no longer takes a dozen duplicates (only the pieces in your inventory count; on a heist, what you carried in still counts).
- **The Fence sells a Sealed Seawatch Map** for 1 Trophy. Hold right-click to break the seal; it marks the nearest Seawatch Fort, Leo's home on the shore.
- **Goldtooth's trades work again.** The Lounge's Goldtooth, Recruiter and Tailor still held the trades of the version that first summoned them, so no current Gutter Coin, Medallion or Captain's Insignia matched. They now refresh whenever their trade list changes.
- **Salamander Salve** (Goldtooth, 24 coins): use it on a heist and fire and lava can't hurt you, or your followers, until that heist ends.
- **Every kit carries a backup bow:** a plain Infinity bow and its arrow, so nothing out of reach can soft-lock a room. The Ranged kit's Fairy Bow stays the strong one.
- **No friendly fire in the gutter:** in the den, the Lounge and on heists, players can't hurt each other.
- **High ground for the mace:** the fighting rooms (the Counting House, the Arcane Study, the Champion's Pit) have wall ledges five blocks up with ladders, and the vault's guardian hall has a gallery down both long walls.
- **Illusioners retired from heists:** the Arcane Study's Illusionists are now Storm Adepts (breezes); the Champion's Pit has the Glass Executioner (a vindicator) instead of the Illusionist; the Mirror Thief is a vindicator, and the Mirror Mage on the Abyssal Ravager a pillager.
- **Big followers never leave a ghost behind:** if Apophiss's (or Tullius's, Fishy's, Dennis's, Pistachio's, Omega's) model fades while his host lives on, the host is cleared within seconds, so a heist calls him back after his 45 seconds.
- **The Wings of the Damned count toward the Regalia:** wear them in place of the Ribcage and the set still wakes.
- **Heist wins can turn up a Lucky Map Fragment** in your haul: 6% at Tier I, rising 2% a tier to 14% at Tier V.
- **A heist's Spire never opens onto empty air.** Raiding solo, a Spire or Bell Tower drawn in place of a crew-only room left its exit ten blocks above the next passage, so the doorway at the top looked out over the void. The layout now climbs with the room, as it always did for one drawn the usual way.
- **The Lucky Horseshoe's riddle in Fishy's Cabinet** now points at the Gilded Roost's secret room (it wrongly said the Hollow).
- **Diamond and netherite follower looks cost much less:** gold 5, diamond 8 and netherite 12 Gutter Trophies (were 20, 32 and 48). One netherite look used to take about 80 Tier V wins.

## New in 2.82s: the win multiplier, and Gutter Medallions and Trophies from wins

- **Win a heist and the Fixer may pay out several times over.** The chance is 5% at Tiers I and II, 10% at Tier IV, 15% at Tier V, and 5% at Tier III. At Tiers III-V a hit is 2x (45%), 3x (40%) or 4x (15%, the rarest). At Tiers I-II it's nearly always 2x (85%), with 3x (10%) and 4x (5%) now and then. A title announces it.
- **What the multiplier covers:** your entry fee in Tokens (paid on top of the fee the win already returns), and everything of value in your Haul: gutter coins, plus Black Market Medallions and Trophies. It also covers any Gutter Medallion or Trophy below. Every raider rolls their own.
- **Gutter Medallions and Trophies from wins.** Every won heist has a chance at a Gutter Medallion (10% at Tier I up to 30% at Tier V) and a rarer chance at a Gutter Trophy (1% up to 8%), both multiplied on a multiplier win.

## New in 2.82p: a heist's lent items stay in the heist

- **Items a room lends you no longer come home.** The Grappling room's hook, the relay baton, puzzle tools and the like are taken when you leave a heist by any route (the Ledger's Leave, the Fixer's Door, being sent home), and swept off anyone found outside a heist.
- (Hooks the old bug already let out look exactly like a bought Grappling Hook, so they can't be told apart and weren't removed.)

## New in 2.82o: the Grapple room fixed, and heists from anywhere

- **No more endless hooks in the Grapple room.** The room's hook lacked the item stamp every pack item carries, so the item re-sync kept swapping it for a plain Grappling Hook, and the room kept lending another. Now it lends one hook. A dropped hook disappears and a new one comes (at most every 3 seconds), and one held on the cursor counts.
- **The lamps can actually be reached.** The hook only reached 9 blocks in the Chasm and the Swinging Lamps, short of the first lamp from the ledge. It now reaches 16. The swinging lamps can be hooked anywhere on their swing, chain included, and you hang under the lamp over its island.
- **Plan a heist, or head to the Lounge or Locker Hall, from anywhere:** inside dungeons, the Hollow and the Black Market too. Mounts, water and being mid-air or just hurt still stop you.

## New in 2.82n: no way back, the Crew Flare, and adventure mode in the Locker Hall

- **No backtracking.** When a room is solved and its exit bars lift, bars drop across its entrance. A crewmate still behind is let through when they walk up to them.
- **A won heist keeps you in the vault.** Bars go across the vault's entrance, and anyone who gets out into the old rooms is put back in the treasury. The den, the Lounge and the Locker Hall are still fine to be in. Backing out of the Continue / Return dialog no longer lets you wander.
- **The Crew Flare** comes with every kit, and goes when the kit does. Use it to go to a crewmate. Sneak + use it (or use it with no crewmate down there) to go to the hall before the room ahead. It only works while a heist is under way, never before BEGIN or once the heist is over, and it recharges every 20 seconds.
- **The Locker Hall's adventure mode** is checked four times a second now, and again as you arrive. A second player there could be left in survival.

## New in 2.82m: the whole kit for every new raid, and nobody left outside the ambush

- **Start a new raid and the whole kit comes back.** Only the paperweights, food and golden apples used to be topped up for another job, so a spent secondary stayed spent: wind charges, slowness or harming potions, the crossbow's arrows, the Ranged kit's arrows and the Support kit's healing potions. Now every raider walks into the new den with the full kit their role and ranks give, secondary included, and no more than that.
- **The Arcane Study no longer shuts a crewmate out.** Its ambush drops bars across the doorway behind the first raider in. A teammate still behind (or coming back after a knock-out) was stuck at the bars until both waves fell. Now anyone of the crew who walks up to the bars while they're down is let through to the fight.

## New in 2.82l: no free blocks from pop-up containers

- **Breaking the barrel or chest a container sets down gives you nothing extra.** The Prime Cooler's barrel, the Vacuum Satchel's barrel and the Ender Pouch's ender chest each dropped as a free barrel or ender chest (or eight obsidian) when broken by hand. Now no block comes out. Whatever was inside still lands on the ground for you, the cooler comes straight back to you, and the satchel and pouch fold away.

## New in 2.82k: adventure mode aboard the alien ships, and Zorp's hands

- **Motherships and Vorn Dreadnoughts are protected ground.** Step aboard either and you're put in adventure mode, as in the Black Market and the crypts ("Aboard the ship: blocks cannot be broken or placed here."). Leave the ship and you're back in survival. Everything aboard still works in adventure mode: the traders, the crew, the chests, the Dreadnought's power conduits and both invasion-night events.
- **Zorp no longer holds a bucket in front of his face.** A trader's body could be left holding its milk bucket or potion, which shows even though the body itself is invisible. Traders' hands are now kept empty.

## New in 2.82j: the Prime Cooler unfolds into a barrel, and gathers Prime cuts

- **No more boat.** Right-click the Prime Cooler and it unfolds into a barrel named "Prime Cooler" in front of you, the way the Ender Pouch sets down its chest (and the Vacuum Satchel its barrel). Right-click the barrel to open it. Sneak, or walk 6+ blocks away, and it packs itself back into the cooler with everything inside; it also packs up on its own after five minutes. Like the satchel, it won't unfold where blocks can't be placed (the Black Market, the heists, the Hollow's throne). Old hinged shulker boxes open the same way now.
- **It gathers Prime cuts.** Carried anywhere in your inventory, the cooler pulls Prime Beef, Porkchop, Mutton, Chicken and Rabbit lying within 6 blocks straight into itself (stacks merge). Plain meat and everything else stays on the ground.
- Still Prime cuts only: anything else put into the open barrel is handed straight back to you, and once more as it packs up.

## New in 2.82i: the Prime Cooler

- **Chef Fromage sells a Prime Cooler** (8 Tokens): a cold box for Prime cuts, with 27 slots. Right-click it to sit at it, then press your inventory key to open it; sneak to close it, and the cooler is back in your hands.
- **Prime cuts only.** It keeps Prime Beef, Porkchop, Mutton, Chicken and Rabbit - the cuts Prime animals drop - and nothing else. Plain raw meat, cooked food or anything else put in is handed straight back to you ("Only Prime cuts go in the cooler."), and once more as it closes, so nothing else can be slipped in.

## New in 2.82h: fireproof monsters on the Nether floors, and adult piglins

- **Heist monsters keep off the burn.** A guard or boss standing on (or right beside) a magma floor - the Hot Floor modifier's rooms, the Blaze Forge - is given Fire Resistance as soon as it's there, so the floor no longer whittles it down before you arrive.
- **Heist piglins are always adults.** A baby piglin isn't hostile, so any that turns up in a heist grows up at once, and the Golden Jockey's piglin now rides in as an adult.

## New in 2.82g: the Fixer's Lamp, Memory Match as a real puzzle, and a failed heist that stays failed

- **The Fixer's Lamp** (Goldtooth, 24 Gutter Coins): light it in the den before BEGIN and the job's **Lights Out** is lifted - the
  bar loses its LIGHTS OUT and the crew is told. On a job without Lights Out, or once the heist has begun, it refuses and you keep it.
- **Memory Match no longer opens when you fail it.** Out of misses: a try is lost, the cards reshuffle and the misses come back.
  It now offers **Skip this puzzle** (costs a try) like every other puzzle room.
- **The Hollow Reliquary** says what it wants: press the **button under each seal**, in the order they flared (nothing to shoot).
- **A failed heist:** the crew is walked back to the den within a second. Until the choice is made (a new raid or home - from the
  dialog or the Ledger), anyone stepping out of the den or the Locker Hall is walked straight back: the dead heist can't be carried on.

## New in 2.82f: Lights Out, rarer and named; kit golden apples back for another job

- **Lights Out is much rarer:** about 1 Tier III heist in 20 now (it was about 1 in 4). It's the modifier that keeps Darkness on
  you for the whole heist - the "darkness after the dance room" was this, not a bug.
- **A Lights Out heist says so on its bar,** every room of the way: "☾ LIGHTS OUT" sits beside Alarm, Tries and Pot.
- **Kit golden apples come back for another job.** Start a new raid and the apples you ate on the last one are topped back up
  with the paperweights and food - your kit rank's own count, no more.

## New in 2.82e: no Red Xenite farm aboard the Dreadnoughts

- **A Dreadnought's guards** (the Vorn its alarm raises, there whenever you board) **drop Red Xenite only 1 time in 10** now. They
  were dropping it every kill, as the Vorn of an Invasion Night do, so a Dreadnought could be farmed for it. Their other shards and
  Tokens are unchanged, and King Omega's tithe still triples their drops.
- **The Vorn of an Invasion Night** still drop Red Xenite every time.

## New in 2.82d: call the Monstrosity, call the fleet

### The Crimson War Horn
- **The Bloodbroker sells it for 13 Blood Crystals.** Blow it during a **Blood Moon**, under the open sky in the Overworld, and
  the **Monstrosity** (and its Herald) rise about ten blocks ahead of you. The horn is spent.
- It won't sound without a Blood Moon, while a Monstrosity is already out, underground or in the heists - and in all of those
  cases you keep it.
- **A won Blood Moon heist** (any tier) has a **5%** chance to find one for every raider.

### The Vorn Fleet Beacon (the Crimson Effigy's twin)
- **Switch it on and the Vorn come tonight:** an Invasion Night, as the Crimson Effigy brings a Blood Moon.
- **Only once the fleet has noticed your world** - once someone has killed a Vorn aboard a Dreadnought (the same thing that
  starts Invasion Nights coming on their own). Before that it's dead air, and you keep it. It also waits out a night already
  taken: a Blood Moon, an invasion under way, or one already coming tonight.
- **Zorp** (the mothership's trader) **sells it for 24 Green and 4 Red Xenite**, but only once the fleet has noticed the world.
  Until then it isn't on his list at all. (On a Lucky Night his discounted list doesn't carry it; it's back at dawn.)

### More from the heists
- **Every won heist, any tier,** now has a **5%** chance for each raider to find a **Crimson Effigy**, and a **5%** chance for a
  **Vorn Fleet Beacon** once the fleet has noticed the world (never before).
- The **Vorn Signal** is still the Fence's heist tip, as before: it plans an Alien heist, and it doesn't call an invasion.

### Tests
- t32 brought up to date: its stand-in market carries the 2.82 Lucky Den tag (its den was being built twice), the Happy Hour
  check allows for 2.82's price cut, the Vorn it clears go into the void first (a killed slime splits), and it only hits the
  reactor's conduits, not the displays on the same spot.

## New in 2.82c: King Omega's tithe - and the Blood Moon's lost bosses found

### King Omega's tithe
- **While King Omega walks with you** (his follower, out), every custom mob you kill - Blood Moon horrors, elites, champions,
  lucky and jackpot mobs, primes, the aliens, the Monstrosity and its Herald, the Leprechaun - drops **three times** its
  Tokens, Medallions, Trophies, Blood Crystals, Lucky Tokens and Xenite.
- **Every regular mob** you kill with him out (outside the heists) has a **1 in 100** chance to drop a Token, a Blood Crystal, a
  Lucky Token or a Green Xenite shard.
- (The crowns - Apophiss's, the True and the Unbound - stopped making you bigger in 2.82b.)

### The Blood Moon's bosses
- **The Scorching Arachno-Lantern no longer dies the moment it spawns**, and **the Monstrosity can be met at last.** Both rise
  from a monster's spawn, which can be up to 128 blocks from a player - and a clean-up removed anything of theirs more than 100
  blocks from everyone, the second it appeared. They're only cleared now when nobody is within 160 blocks.

### Fixes from the screenshots
- **The Curio Walk is gone again:** it let you round the Dark Auction's door without its key. (Markets rebuild on next load.)
- **The lava by the Forge Pit set Fishy's Cabinet on fire:** the Cabinet's front wall, three blocks from the lava, is brown
  terracotta now (dark oak's colour, and it won't burn). Not the walkway: the Cabinet is built into the market as the game runs,
  so the market's own "nothing that burns near lava" check never saw it. Cabinets in your world rebuild once (their displays
  are kept).
- **The dungeon boss trophies' missing textures** (Broodmother, Frost Marksman, Tidecaller, Hollow King, Bobbery): 26.3 renders
  an item from one texture atlas, and their bows, tridents, axes, swords and bones came from the item atlas while their bodies
  came from the block atlas - the game threw them out. The weapons' sprites go into the block atlas now (and the checker
  catches a model that mixes atlases).
- **The Omega Palace's great door** stood loose in a 4 by 4 arch: the arch is cut to the doors now, two wide and two high
  under a lintel. Palaces already in your world are fixed once they're loaded.
- **Apophiss's fingers and eyelids** take his outfit's colours now (and King Omega's too).
- **The Tailor only lists the followers you've met** out in the world (their names gave them away) - their outfits and auras too.
- **The Fence's Associate shelf** sells 2 Ominous Trial Keys (the Banker's Card is over his counter now).

## New in 2.82b: heists fixed, a town you can find your way round, savings, presses - and the screenshots

### Heists
- **Puzzles and fights take turns** - puzzle, fight, puzzle, fight. An event or themed room (a minigame, the Blaze Forge, the
  UFO...) only ever stands in for a puzzle, never a fight, so every heist has about as many fights as puzzles. A fight can come
  round again later in a heist (never twice in a row): a tier only has a few kinds of fight.
- **The sudoku puzzle (the Mason's Plan Mosaic) is gone.** The Mason's Plan keeps its other variant.
- **The tries you pick are the tries you get:** 3 tries is 3 for the whole crew, however many of you go down (it was adding
  one per crewmate).
- **A lost heist no longer says the vault opened** on the way out.
- **The prize roulette at the end is gone** - the end-of-heist card covered it. The prize is in the Haul as before.

### The new market
- **The Town Directory:** five boards about the town (the Lookout, the Plaza, the Wharf, Furnace Row, Night Alley). Right-click
  one: WHO'S WHERE - every trader and place. Pick one and a trail of dust and the action bar walk you there.
- **Every player is put in adventure mode** on the market's shop floors, docks, stairs and the Lookout (a third player could
  miss out before).
- **Cecil's tent:** the trader showing on top of him is gone (his host's invisibility was being cleared; so were the Chef's,
  the Armory's, Zorp's and the other model-hosts' - all fixed), and the tent is dressed: shelves of books, a rug, a counter
  with candles and a crystal, a soul lantern, a brewing stand and a cauldron.
- ~~Fishy's Cabinet is right off the Dark Auction: a short gallery, the Curio Walk~~ - taken out again in 2.82c (it let you
  round the Dark Auction's key).

### The Rat Bank Teller: savings
- In the Gilded Gutter, the Teller opens a **savings account** (the Banker's Card shows it anywhere, but only the Teller opens
  one). Since 3.2i it pays, for every hour you play, 1 for every 100 you kept all hour: up to 10 Tokens and 3 Lucky Tokens (see 3.2i).

### The presses
- **The Counterfeiter's Press** now prints a Medallion about 1 day in 25, and a Trophy about 1 day in 200 (otherwise a Token).
- **Three mythical presses**, 6% from a won heist of their kind (every raider): **the Blood Press** (Blood Moon heists, two
  Blood Crystals a day), **the Xenite Press** (Invasion heists, two Green Xenite a day, now and then a Violet, Cyan or Red),
  **the Lucky Press** (Lucky heists, a Lucky Token a day). One of each per player.

### Fixes from the screenshots
- **King Omega's head** showed as a missing-texture cube - one face listed twice in its model definition threw the whole head
  out. Fixed; the checker now catches a repeated case.
- **The Broodmother's Emblem** was an unreadable smudge on its pedestal: redrawn as a dark spider with a red mark.
- **The Omega Palace's ambience** is visible now: drifting souls, hanging grave-dust, ash, candle smoke and soul fire in every
  room, four times as often; wisps and ash round the palace outside.
- **The den's Raid Crew page doesn't spoil anyone:** a follower you haven't met in the world isn't listed (one you hold a
  contract for still is), and its Outfits page shows only the wardrobes of followers you've met - Emma's buff once you've met her.
- **KillerWatt's drops** (and the ethereal KillerWatt's) come once per kill.
- **The crowns no longer make you bigger:** Apophiss's Crown, the True Crown and the Unbound Crown keep every other power, but
  wearing one leaves you your own size. Crowns you already have are updated the next time you log in or pick them up.

## New in 2.82: King Omega, the Omega Palace - and a cheaper, fairer market

### The Omega Palace
- **A grey castle in a dark wood**, rare in Dappled Forests, Dark Oak Forests and Pale Gardens. Black spires, yellow windows,
  a dead tree by the path, soul wisps round the towers.
- **It's haunted, and it sounds it:** its own waltz on a music box, whispers, a far-off organ, chains, a clock that strikes
  thirteen, guttering candles, souls drifting through the halls, and two soul serpents circling the tower at night.
- **Admins:** `/function bm:admin/omega_palace` builds one where you stand (the door faces north).

### Waking the King
- **The tomb** stands in the throne room, ringed by six pedestals: one for each Conquest Emblem (the Broodmother's, the Frost
  Marksman's, the Drowned Tyrant's, the Archmage's, Bobbery's and the Hollow King's).
  - Right-click a pedestal with its own Emblem to seat it. Sneak + punch takes it back. A pedestal turns away the wrong Emblem.
  - All six seated **and Apophiss (as your follower) by the tomb**: the King of the Dead wakes. Without Apophiss, the tomb waits.
- **His coming (about 12 seconds):** the lights die, a heartbeat, soul fire spirals out of the floor and the Emblems pour their
  light into it. Then claws break up through the flagstones and he crawls out. He knows exactly who woke him.

### The fight: KING OF THE DEAD
- **Claw**, a raking sweep; **Soul Flame**, the fire off his tail, thrown; **soul serpents**, two at a time and never more than
  three (cute, and they bite); **the Pillars of the Dead**, a ring of soul fire under each of you that erupts a breath later.
- **At three-quarters health**, his Ghost Guard. **At half**, Grief: he wails, the dark comes down, and he vanishes to strike
  from behind three times, then comes back faster, throwing his flame in threes.
- **Beaten low (6%), he kneels and yields.** A blow big enough to kill him outright is stopped by a ward: he's left at a sliver,
  and still yields. The brothers talk, and it ends well.
- **Everyone in the throne room is given Omega's Monocle**, and he takes his throne. From then on the King holds court in every
  Omega Palace. Seat the six again with Apophiss by for a rematch (a hoard, favour, and a Monocle for anyone without one).
- His own theme plays for the fight. Every player within 40 blocks makes him tougher.

### The King at court (right-click him on his throne)
- **The Peerage: favour with the King.** You earn it from the fight (60; a rematch 20), each new gift (40), a tithe of 4 Tokens
  (10, five a day), and your Omega's souls (2 each).
  - **Squire (40):** a title over your head (on or off), and the Garrison opens.
  - **Knight (120):** your blows burn the undead.
  - **Baron (250):** the Royal Ward - your braziers turn away hostile spawns.
  - **Duke (450):** the undead near you falter.
  - **Warden of the Dead (700):** two soul serpents escort you, and once a day at two hearts or less, the Royal Pardon restores you.
- **The Ghost Garrison:** a Soul Brazier (8 Tokens, three each). A soul serpent keeps it, and by night bites anything hostile
  within 16 blocks (and now and then plays a trick on you). With the Royal Ward, nothing hostile spawns within 24 of it.
  Break the fire and it comes back to you.
- **The Chronicle:** ten gifts, ten chapters of his story, a hint for each in the book. Re-read any time.

### King Omega, the follower (Omega's Monocle)
- **Use the Monocle** to call him; **sneak + use** for his menu. Full size like his brother, and a ghost: he hovers.
- **His Soul Court:** every hostile thing that dies near him, his kill or yours, gives him one soul (up to twelve; they circle him).
  He spends them:
  - **Raise the Fallen (3):** two spectral copies of the last kind of foe that died fight for you for 30 seconds.
  - **Soul Serpent Squad (5):** three serpents dart out, each biting a foe (8, withering).
  - **The King's Pardon (all, 6 or more):** once a day, at 3 hearts or less, he pulls you back - healed, shielded, everything
    near you thrown back.
- **Claw and Soul Flame** need no souls. **Soul Flame (charged, every 45 seconds)** hits every foe within 7 for 14 and sets them alight.
- **Royal Subjects:** the undead near him falter.
- **The owner's checklist:** right-click to sit (a seated pose and idle cycle); a frame keeps him; a display case shows his
  figurine; Cecil sells his chibi doll; the Tailor sells his looks (Spectral, Blood Moon, Verdant Wraith; gilded, diamond and
  netherite) and his rare aura, the Court of Souls; the Recruiter has his Raid Contract.
- **The Serpent Kings (Apophiss + Omega):** Strength and Resistance for you; both brothers tougher and healing - and they bicker.
- **The Palace Household (Apophiss, Pistachio and Cecil):** Speed and Regeneration for you, supper from the palace kitchen now
  and then, and the three tougher and healing.

### A cheaper market
- **40% off every Black Market price**, on top of the earlier cuts: offers, fixed prices, the Dark Auction's opening bids and the
  Concierge.
- **New exchange rates:** 1 Medallion = 5 Tokens (was 9), 1 Trophy = 4 Medallions (was 6). Buy-backs follow the new rates, so
  there's no loop.
- **The Fence sells the Banker's Card** (8 Tokens): the Rat Bank in your pocket.

### Fixes
- **The new market's river and clock tower.** The quays stand four blocks over the water: now a ladder climbs out every few
  blocks on both banks. Inside the clock tower: hay to land on, a ladder up the inside, and a door at the foot.
- **Names and labels in the market** show through counters and awnings, and the jackpot sign hangs in front of its machine.
- **The Fence stays visible** at night.
- **KillerWatt pays out on any death, once** - a follower's kill, his own lightning, fire or a fall - and never while he's alive.
- **KillerWatt's Tendrils** (both sets) no longer pull dropped items to you.
- **Wall-mounted custom weapons** are lit properly (half the facings rendered them dark).
- **Sealed maps** outside the Overworld, or with nothing of their kind in reach, stay sealed and come back with a word why
  (they used to be used up).
- **Fishing crates** come only from a real catch. Reeling in a hooked player or mob gives nothing.
- **Blood Moon monsters** always drop 1 to 3 Blood Crystals, and one that drowns into a Drowned keeps its drops.
- **Madame Velour no longer sells follower cosmetics:** they are raid exclusives, at the Tailor in the den.
- **Heists:** the Library puzzle uses three shelves, all in reach without jumping. Under the Leaden curse you can step up a
  full block, so no room traps anyone. The Vault Bat is gone (phantoms stuck to the ceilings). A win's Tokens go straight
  into your pack.
- **Fishy's tank** holds water, keeps his tail inside, and has no stray white edges.

### Testing
- **New bot playtests, each as a regular player:**
  - **t195** - the river ladders, the clock tower and the market's labels (14/14).
  - **t196** - KillerWatt pays once on any death (3/3).
  - **t197** - fishing crates only for a real catch (3/3).
  - **t198** - Blood Moon drops, drowned included (4/4).
  - **t199** - King Omega's follower checklist (41/41).
  - **t200** - the palace, the six Emblems, Apophiss, his coming, the last blow and his ward, the peace, the Monocle and his
    court (17/17). It found the tomb never woke: it was never set asleep.
  - **t136 om** - the Serpent Kings and the Palace Household (10/10).
- **Omega joins the every-follower tests:** t138 figurines, t145, t146 frames, t156 dolls and t158.
- **Rerun clean:** t43, t78, t115a and t155.
- **Fixed along the way:**
  - his claw's kill counted two souls (the game credits a tame follower's kill to its owner);
  - a big enough blow skipped his yield and killed him, so no one got a Monocle.

## New in 2.81a: every back-room book on its trader's counter

- **Every trader's back-room book lies on their own counter.** That's the book that opens the three extra trades at high standing. All ten are counter books now: no more floor lecterns.
  - The Professor has a desk in the Stacks.
  - The Captain has a counter in Rat Gang HQ.
  - Chef Fromage stands behind the Flagon's bar.
  - Lucky stands behind the riverboat's gold cashier counter.
- **No slabs on or in counters.** A slab hid the trader behind it, and the book on it.
  - The shop fronts and plaza stalls have a full block in the middle.
  - The honeycomb moved off the bar to the back bar.
  - A build check now fails if a slab sits on a counter or between a trader and their customers.
- **Towns already rebuilt in 2.81 are rebuilt once more**, the next time a player comes near, so they get the new counters. Everything the 2.81 rebuild kept is kept again: the ladder shaft, standing, bank balances, and followers.

## New in 2.81: the Black Market, rebuilt as a rat town

The market is a town now: streets, districts, houses with roofs and chimneys, and landmarks, all under the same domed cavern. Every trader, gate, back room and secret is still there, in a new place.

### The town
- **The Lookout.** The vault door opens onto a rock terrace above the town. A curling stair (west) and a ladder hoist (east) lead down to the Arrival Square and its gate arch. Under the terrace is an arcade with Dennis's Assay Office and Pistachio's Pantry.
- **Fountain Plaza.** Round, with the falls from the dome feeding Mike's pond, lamp posts, market stalls and the **Bounty Board**.
- **Pawn Alley** curves north to the **Dark Auction**'s gate:
  - Old Barnaby's pawn shop, with **the Stacks** (Prof. Whiskerton) on its top floor;
  - Madame Velour's outfitters;
  - **the Fence**, on a roof terrace reached by an outside stair or a rope bridge from the Stacks;
  - the clock tower.
- **The Gilded Gutter.** Its gate (Gold Key) opens off the Fence's terrace, to the Rat Bank Teller and the Concierge.
- **Furnace Row:**
  - Vinny's gunsmith;
  - Steelwhisker's armory;
  - the Forge Pit (lava behind bars) and its great chimney;
  - Curio Court, with the door to Fishy's Cabinet.
- **The Gnawed Flagon:** Chef Fromage's two-storey tavern.
- **Night Alley:** narrow and red-lit, with Cecil's tent and the Blood Alcove, a crimson keep behind a portcullis.
- **The Wharf:**
  - the river, stilt docks, a crane, the stone bridge and The Drop;
  - Cheddarbeard's dock house, with Salty Sal at the counter and the mouse hole into the hidden **Rat Gang HQ** in its back wall;
  - the boathouse;
  - **the Lucky Den**, now a riverboat casino moored in the harbour, with its three slot machines.
- **Unchanged:** standing, back rooms, ledgers, the special-night ambience in all seven districts, the night trades, Happy Hour and the lectern with the Newcomers' Book.

### Existing markets are rebuilt in place
Every market built before 2.81 becomes the new town the first time a player comes within 200 blocks, unless a Dark Auction is running (then it waits for the night to end).
- **Anyone inside is moved up to the Lookout.** Anything lying on the floor goes with them.
- **Only the market's own things are removed:** traders, crowd, signs, ledgers, slot reels and so on. Followers, pets and dropped items stay.
- **The town is placed with the market's own turn,** and every install runs again on it: gates, back-room ledgers, the Dark Auction's podium, the Gilded Gutter, Fishy's Cabinet, Dennis's and Pistachio's rooms, the slots, the board, the lectern, the Scrap Bin and the lift button. The traders come back from the town's own spawn points.
- **The ladder shaft is kept.** It lies beyond the end of the entrance tunnel, outside the market's box, so it is untouched, and the lift button in the vestibule is rebuilt.
- **Nothing a player owns lives in the market.** Standing, Rat Bank balances, escrow, bounties and daily limits are all kept.
- **Admins:** `/function bm:admin/market_rebuild` rebuilds the nearest market again.

### Fixes
- **KillerWatt.** A KillerWatt without an id (one summoned bare, not through his arrival) re-rigged himself twice a tick, adding thousands of display entities until the server's watchdog stopped it. He now gets an id first.
- **Placing a market.** `admin/place_market` on the same spot twice no longer leaves two market markers (which would run every install twice).
- **New build check.** The town build now checks that every bell, lantern and torch hangs from or stands on something. The clock tower's bell was hanging from air.

### Testing
- **New bot playtest t194.** A 2.80 market is placed as a fixture, turned a quarter, with its traders, a player's dog, a dropped diamond and a ladder shaft. A regular player with the Market Key walks in. Checked: the rebuild (one new marker, the player and the diamond on the Lookout, the dog kept, the shaft untouched, the new blocks turned correctly); every trader once, all 16 ledgers, the Gutter's staff, the Auctioneer, the Cabinet, Dennis's and Pistachio's rooms, the slots, the board, the lectern, the bin, the lift and the seven ambience emitters. Then, as the player: Barnaby's trades and back room, standing, the Bounty Board, the Dark Auction's and the Gilded Gutter's gates, the Rat Bank Teller and Rat Gang HQ. 24/24.
- **Market tests rerun clean on the new town:** t25, t29, t30, t31, t32, t39, t73, t74, t162 and t182.
  - t32 and t39 moved to fresh ground, and their stand-in markets are 2.81 ones.
  - t39's market2-only Barnaby step and t74's retired-book check were dropped.
  - t24m (a diagnostic log, covered by t141/t163/t178/t183) was retired.

## New in 2.80i: tough mobs, not health sponges - and creepers you can outrun

### Lighter gear
Elites, Champions, Blood Moon horrors and the Lucky Night's jackpot mobs wore Protection on every piece of armour. An Elite's diamond had Protection IV, a Champion's netherite Protection V and Thorns II, which reaches the game's 80% damage-reduction cap, and a horror's netherite Protection IV. On top of two to five times the health, that made them health sponges. Now each piece rolls its own enchantment as the mob arrives:

| | Bare | Prot I | Prot II | Prot III | Other |
|---|---|---|---|---|---|
| Elite (diamond) | 40% | 30% | 20% | - | 10% (projectile, fire or blast protection II) |
| Champion (netherite) | 25% | 35% | 30% | 10% | - (no more Thorns II on everything) |
| Blood Moon horror (netherite) | 30% | 40% | 30% | - | - |
| Jackpot mob (gold) | 50% | 35% | 15% | - | - |

A Champion averages about 5 protection points instead of 20. An Elite averages about 2-3 instead of 16. Unarmoured Champions (spiders, creepers and the like) wear Resistance I instead of II.

### Speed
- **Creepers get no speed boost at any tier.** A Blood Moon creeper, which is charged and blasts like a charged creeper, ran at about 1.44 times a creeper's pace, and a Champion creeper at about 1.6. Now they all run at a plain creeper's 2.75 blocks a second, so you can always get clear.
- **Everything else:** horrors, Champions, unarmoured Elites and jackpot mobs move 10% faster than normal, with no Speed effect on top. Before, it was Speed I or II plus 15-20%. Measured: a Blood Moon spider chases at 4.8 blocks a second, a horror zombie at 2.8, against a sprinting player's 5.6.
- **Mounted monsters are unchanged.** A monster on a horse can still outrun you.

### Testing
- New bot playtest t193: real chase speeds against a regular player at the end of a runway. A Blood Moon horror, a Champion and both on their steeds, spiders, and creepers at every tier (all at a plain creeper's pace). A gear survey of twelve each of Elites, Champions and horrors: no full Protection sets, plenty of bare pieces. An unarmoured Champion's effects.
- t126 and t177 rerun clean.

## New in 2.80h: heist rewards - Haul Crates, a prize roll, win streaks, crew bonuses and the Fixer's mercy

### Haul Crates when you carry on
Carrying on used to unpack your haul one slot each: whatever wasn't Tokens, coins or spoils went stack by stack into your locker, then your pack. Now it's **sealed in one Haul Crate per run** (up to 27 stacks a crate), labelled with the heist's tier and how many stacks are inside, and put in your locker (or your pack if you haven't claimed one). Set it down and open it like The Haul, wherever you can place a block. Walk away and what's left folds back up into your pack. Carrying on again never reopens it. Only if there's no room anywhere for a crate do the stacks go in one by one, as before.

### The prize roll
After the payout your rewards come up across the screen one at a time, every second and a half:
1. **The Haul**: the tier, your shares and the coins in the pot.
2. **Your Tokens**, then any **Medallions** or a **BM Trophy**.
3. **Each bonus** you earned (below).
4. **Rare, legendary and mythical finds last**. Their announcements in chat wait until the roll gets to them.

### Win streaks
Every heist you win without going home raises your streak. Each step of it (up to five) is a **40% chance of one more Token** on your next win, so a five-win streak averages two extra Tokens a heist. It shows in the roll ("WIN STREAK x3") and on the card. A failed heist, or going home, ends it.

### Crew bonuses
- **Bring friends:** a crew of two or more gets one more share of the haul for each raider past the first (up to three more).
- **Clean crew:** if nobody in a crew of two or more was knocked out all heist, everyone gets one more Token.

### The Fixer's mercy
On your last try, skipping a puzzle used to be refused, since it would end the heist. Now the Fixer will open the way **once a heist** for part of the prize instead of a try: **half the pot so far, and a share of the haul.** It asks first and shows what it will cost. The crew keeps its last try, and the card notes what the mercy cost.

### Checks
- Two new logic lints. A macro line with no `$(...)` in it, which fails to load, now fails the check; one in the new code was found this way. So does a menu route that tests a click before reading it, which acts one click late. That was found in the mercy button and fixed.

### Testing
- New bot playtests: t191 (a real win stepping onto the strongbox ring, the prize roll's order and timing, a Haul Crate on carrying on, a second win for WIN STREAK x2, home ending the streak, the crate set down and opened) and t192 (the mercy on the last try, once a heist, and a crew of two winning with the crew and clean-crew bonuses).
- t105, t86, t108, t127 and t170 rerun clean. t108's Tier III treasure check was stale since 2.79's rare pool added diamonds, netherite scrap and a template; it now allows them. Its "no old clutter" check rarely misses on a random find (it passed on the rerun).

## New in 2.80g: the heist, reviewed - the coat check, stuck rooms, the kit and the guardian

### The coat check sees your crafting grid and your cursor
The Ledger's Lounge trip makes you hold still for three seconds, and nothing stopped you opening your inventory meanwhile. An item parked in the 2x2 crafting grid, or held on the cursor, wasn't in the inventory the Fixer checked, so it dropped back into your pack inside the vault once you closed the screen. Now the grid and the cursor are emptied into your pack before the check, on the way in and on the way home, so they're checked and handed back with everything else.

### No room the crew can't finish
A fighting room opens when no guard or wave mob is left in it. So one the crew couldn't reach kept the door shut for good: a vex resting inside a wall, a shulker on the ceiling, a blaze or phantom up in the rafters, a guard wedged behind a prop. Now any of them that no raider has come within 7 blocks of for 40 seconds, while the crew is in that room, is **flushed out** to the middle of the room's floor and glows for a few seconds ("A straggler is flushed out into the open"). Bosses keep their own arenas.

### The heist kit is never lost
A loaned weapon dropped with Q used to come back within a quarter second, which was long enough to burn up in lava or fire. Now a dropped kit item is back in your hands the moment it lands, and the whole kit is **fireproof** (like netherite), so not even a slip into lava takes it. Paperweights and food can still be put down, as before. (The armour already has Curse of Binding.)

### The vault's guardian, scaled for every crew
The guardian grows 50% stronger for each raider past the first, but no mob in Minecraft holds more than 1024 health. So from Tier IV up, every crew of two or more met the same capped guardian: a crew of six fought a third of the guardian it was owed, its bar opened part-empty, and its shell came at the wrong times. Now the health past 1024 is a **reserve** that keeps it topped up. The bar and the shell read health and reserve together against the whole. If a raider leaves mid-fight, the whole eases down and what's left keeps its share.

| Guardian | Solo | Crew of 2 | Crew of 4 | Crew of 6 |
|---|---|---|---|---|
| Tier III | 537 | 806 | 1343 (was 1024) | 1880 (was 1024) |
| Tier IV | 728 | 1092 (was 1024) | 1820 (was 1024) | 2548 (was 1024) |
| Tier V | 976 | 1464 (was 1024) | 2440 (was 1024) | 3416 (was 1024) |

### Testing
- New bot playtests: t187 (the crafting grid and cursor at the coat check), t188 (a straggler sealed out of reach is flushed out, and the room moves on), t189 (a kit weapon dropped over lava comes straight back; a kit weapon in lava doesn't burn; a paperweight still drops) and t190 (the guardian in a two-raider Tier V heist: whole health, the reserve topping it up, the bar, a raider leaving, the shell at half).
- t127 (the Tinker's Bench barrels) now loads the area before staging it; it was reading the barrel before the chunk was ready.
- t170, t122, t172, t175, t124 and t80 rerun clean.

## New in 2.80f: Apophiss's Unbound Crown, and no more glowing outlines on custom mobs

### Apophiss's Unbound Crown
A new ground forge: toss **Apophiss's True Crown**, a **Wraithfire Heart** and the **Hollow King's Deathmask** down together (Q). Each of the three says so in its lore, and the Newcomers' Book has a page for it.

The Unbound Crown keeps everything the True Crown does: its stats, the Serpent's Fangs, the Wrath, its night power, and setting it on a block. It adds:
- **The whole Regalia on its own.** Worn alone, it counts as the Hollow King's full Regalia. The set wakes with the night, the moons, a Blood Moon, an Invasion or at home, and its Wither Nova (crouch, look up) is yours. Its colour change touches only the Regalia's own trimmed pieces, so other armour you wear keeps its look.
- **His wings.** Sneak in mid-air: a beat of violet wings lifts you, then you glide down (Slow Falling). Two beats per leap; they come back when you land.
- **Soul fire.** Monsters within 5 blocks of you burn, and your Serpent's Fangs sear whatever stands before you. It's magic fire, so fire immunity doesn't save them.
- **Void Orbs.** When the Wrath wakes, three orbs of darkness ring you for five seconds, withering and gnawing at monsters inside them.
- **Its look:** the True Crown's shape with a soul-blue emerald and violet gems.
- **The "Unbound" advancement** for forging it.

Owned True Crowns pick up the hint line on their own. Placing either crown on a block now says "The crown gleams where you set it".

### No glowing outlines on custom mobs
Followers, bosses, Vorn, Mimics and other custom-modelled mobs are an invisible vanilla mob carrying the model, and a glowing effect outlined that hidden mob: a wolf, husk or rabbit shape around the model. Now nothing in the pack makes them glow: the Xeno Visor, the Whisker charm, the Talisman's Blood Moon and Invasion glows, Pistachio's haunt, Fishy's ray, the raid's shiny and shelled guards, and the rest. A spectral arrow's glow on one is put out within a second. The Cipher Monocle now outlines a Mimic's chest model instead of the rabbit underneath.

### Testing
- New bot playtests: t185 (glows kept off custom mobs) and t186 (the Unbound Crown: the forge, the Regalia alone, the wings, the soul fire, the Fangs, the Void Orbs).
- t180, t30, t134, t139, t174, t23 and t72 rerun clean.

## New in 2.80e: the ground forges, easier to find

The forges arrived in 2.80d, but nothing in the game told you they existed. Now three things do.

### The ingredients say where they lead
- **Every relic that forges carries a hint line.** The Horseman's Head, the Pharaoh's Crook, the Roc's Talon and the Treant's Branch each name the other three. The Colossus's Gauntlet and the Voidwalker's Scepter name each other.
- **So do the Fallen Star, the Heartstone and the Red Xenite Shard,** as the Wraithfire Heart's pieces already did.
- Copies you already own pick up the line on their own; a relic keeps its class. The forged relics don't carry it.

### The Newcomers' Book has a GROUND FORGES spread
Two pages, just before the sign-off, list all five recipes: the Huntmaster's Relic, the Riftbound Relic, the Starheart, the Talisman of the Three Nights and the Wraithfire Heart. Markets already in your world rewrite their book once, the first time you're near.

### Advancements
Four new goals in the Black Market tab, each earned when you pick up what you forged: **The Huntmaster**, **Riftbound**, **Heart of a Star** and **Three Nights**. Each one's description gives its recipe.

### Testing
- t180 now also checks, as a regular player: the hint lines on the relics and on the star and heart, the book's forge pages, and each advancement granted on pickup (32 checks). t30 still reads the whole book.

## New in 2.80d: Dennis and Pistachio, ground forges, and the Trophy Stand

### Dennis the dwarf and Pistachio the ghost
Two new rooms are dug under the vault-door balcony, off the alcove between its twin stairs. Markets already in your world get them too: the market builds them the next time someone is near.
- **Dennis's Assay Office:** Dennis buys the ore you mine, mostly for Tokens. Right-click him for his page. It shows your trades with him, his favour, and a button per lot with how many you've sold today.
  - 1 Token each for 32 coal, 32 raw copper, 24 raw iron, 16 raw gold, 48 redstone, 32 lapis, 32 quartz or 32 amethyst shards.
  - A diamond is worth 2 Tokens (the Fence's rate), and 2 ancient debris 1 Token.
  - Each lot has its own daily limit (5, 4 or 3 a day; diamonds 8).
- **Pistachio's Pantry:** Pistachio, butler of the Omega Palace, buys what comes off a mob's body. He never buys what a mob carries: no arrows, weapons, armour, gold or nuggets.
  - His lots are big and pay little: 1 Token for 32 rotten flesh, bones or string, and similar lots for spider eyes, gunpowder, slimeballs, leather, feathers, ink sacs, pearls, blaze and breeze rods, magma cream, phantom membranes and prismarine shards. Each has a daily limit (5 down to 3), so a mob farm can't print Tokens.
  - His **Rare parts** page pays well: a wither skeleton skull is 5 Tokens (3 a day); a zombie, skeleton or creeper head 3 (2 a day); a shulker shell, 2 rabbit's feet or 2 ghast tears 1.
- **Either one's trades** have a 1 in 25 chance of something rare on top: a Medallion, a Heartstone, a Fallen Star, Lucky Tokens, or (from Pistachio) ectoplasm.
- **Their ultimate prizes:** every trade fills that trader's favour meter (30 trades). When it's full you get his prize, and the meter starts again, so you can earn another the same way, never for free.
  - **Dennis's Prospector's Rune** goes onto any pickaxe. Use it with the pickaxe in your other hand. Every 100 blocks that pickaxe mines has an even chance of a Token.
  - **Pistachio's Tithe Seal** goes onto any sword, the same way. Every mob it kills has a 1% chance of a Token.
  - A tool takes one each. An upgraded tool turns up at most 8 Tokens a day, so a cobblestone generator or a mob farm can't make a mint of it.
- **Trade 50 times with either one, all told, and he joins you:** Dennis gives you **Dennis's Horn**, Pistachio **Pistachio's Little Cloche**. Lose it and he gives you another when you right-click him.

### Dennis and Pistachio as followers
Use the horn or cloche to call him; sneak + use opens his menu (Sit / follow, Send him home, his ways, Wardrobe).
- **Dennis fights with his Dwarven wrench and a dwarf's love of gold:**
  - **Wrench Whack** up close: 7 damage and a shove.
  - **Gold Rush** at range: (2.94) two searing throws - a diamond or an iron, gold, copper or netherite ingot, glowing hot
    from his forge - that home in, 6-9 damage each, and set the monster alight (gold and netherite slow it too).
  - **Midas Slam** when they crowd him: a ring of gold, 9 to everything near, and up they go.
  - **The Mother Lode**, his great blow every 45 seconds: gold pours up around him for 14 to everything near, and you're clad in it (Absorption, Resistance).
  - While he's with you, **every ore you mine drops as if your pickaxe had Fortune V.**
- **Pistachio's attacks are ghastly, and his buffs are for you:**
  - **Spectral Slap** up close: 4 damage and Weakness.
  - **The Next Course** at range: a spirit flies out of his cloche, 6 damage and they glow, and you get Speed.
  - **The Wail** when they crowd him: 4 to everything near, slowed and weakened.
  - **The Last Course**, every 45 seconds: every spirit at once, 12 to everything near and lifted off the ground, and a **Ghostly Ward** on you (Resistance II, Regeneration).
  - **Phantom Escape:** when you're at 3 hearts or less, once a minute, you fade from sight and from harm for a few seconds.
  - While he's with you, **every mob you kill drops as if your weapon had Looting V.**
  - A tool's own Fortune or Looting isn't added on top of either buff.
- **The follower checklist:**
  - Right-click either one to sit or stand; each has a seated idle.
  - Each has six looks at the Tailor (Dennis's leather jackets, Pistachio's tail-coats, including gilded, diamond and netherite), kept across recalls.
  - Each has a rare aura: Dennis's **Gold Rush Glimmer** and Pistachio's **Ectoplasmic Mist**.
  - In an item frame, his item lets him step out. In a display case it shows his figurine.
  - Cecil sells their dolls once you've met them.
  - The Recruiter in the den sells their **Raid Contracts**, so both come on heists.
- **New pairs and a new trio:**
  - **Spade and Spoon** (Dennis + Pistachio): you dig and loot faster (Haste II, Luck), and both are tougher.
  - **The Omega Palace** (Cecil + Pistachio, who keep house together): Cecil mends you (Regeneration) and Pistachio feeds you every half minute (Saturation). Both are tougher.
  - **The Crown's Prospect** (Emma, Leo and Dennis): a princess, her knight and the dwarf who mines her gold. You get Strength, Resistance and Haste II; the three are tougher and heal.

### Ground forges
Toss the pieces together on the ground and they fuse over four seconds. They're locked while they burn; if a piece is lost, the forge cools and frees the rest.
- **The Huntmaster's Relic:** the four Overworld roaming bosses' relics. **The Riftbound Relic:** the Gauntlet and the Scepter.
  - Each is one weapon; F turns it to the next relic. The catalysts still pick its class, and it's always at home strength.
- **The Starheart:** a Fallen Star by a Heartstone, under the night sky. +1 heart past the Heartstone cap, up to five.
- **The Talisman of the Three Nights:** 8 Blood Crystals, 8 Lucky Tokens and a Red Xenite, by night. Each special night's boon while you carry it.

### The Trophy Stand
Madame Velour sells it for 3 Trophies.
- Set it down on a block and right-click it. It shows **your** boss trophies, your best heist-room metals and your laurels as models, with a plaque.
- It folds away on another click, or when nobody is near. Sneak + punch picks it up.

### Art
- **Pistachio is see-through.** His ghostly head, hands and tail are translucent; his tail-coat, hat and cloche stay solid. This shows in his room, as a follower, in a display case and on his doll.
- **Fishy's bowl is now a square glass tank,** on stepped square collars. The round bowl was built from turned slabs and looked jagged. His shoulder plates are square and his fish is a single block, to suit Minecraft's look.
- **Fishy's, Dennis's and Pistachio's dolls are chibi, like the rest of Cecil's dolls:** a big head, a small body and short legs. (Fishy's tank and fish count as his head.)

### Display cases
- **A creature from a Smuggler's Jar turns its head with its body.** It used to spin with its head stuck facing one way, sharply twisted.
- **It fits inside the glass.** It was sized by its hitbox, but most animals' models are longer than that. It's now sized so the circle it sweeps as it turns stays inside the case (a pig is about two-thirds of its old size).
- **In a wall case it stays still and stands side-on.** The case is too shallow for it to turn without poking through the glass, so sneak + right-click doesn't spin it there, as with figurines. A long creature lies along the wall so it fits.

### Fixes
- **A stray heist tag clears itself.** A command, a crash or a lost connection could leave a player still marked as on a heist. Followers' rules and the Bond Sigil then treated them as raiding. Anyone out of the gutter for 30 seconds with the tag is now properly taken off the heist, and their kept gear is handed back.

### Testing
- **New bot playtests:**
  - t180 (the forges) and t181 (the Trophy Stand).
  - t182 (Dennis and Pistachio as traders: their rooms, lots, limits, favour, the rune and the seal at work, the 50th trade).
  - t183 (both followers through the whole checklist, their fighting, Fortune V and Looting V).
  - t184 (a Smuggler's Jar's creature in a floor case and a wall case: its head turns with it, and it fits the glass).
  - t136 now also covers the two new pairs and the trio. t138, t145, t146, t156 and t158 include Dennis and Pistachio.
- **Tests now unload every chunk they force-load,** and only the ones they added; a chunk the pack holds is never released. Obsolete tests were removed and stale steps brought up to date.

## New in 2.80c: diamond and netherite looks for every follower

### Diamond and netherite looks
- **Every follower now has a diamond look and a netherite look beside their gilded one.** They're made the same way as the gilded looks, with burnished metal, light along the edges, a sheen and the odd glint, but in cut diamond (cyan to white) or dark Nether steel (charcoal with a faint purple-brown).
  - Emma's **Diamond Gown** and **Netherite Gown**, Celi's **Diamond** and **Netherite** outfits, Zib's **Diamond Ace** and **Netherite Ace**, Cecil's **Diamond** and **Netherite** robes, KillerWatt's **Diamond Thunder** and **Netherite Thunder**, Leo's **Diamond Champion** and **Netherite Champion**, Democratus' **Diamond Storm** and **Netherite Storm**, Apophiss's **Diamond Coil** and **Netherite Coil**, Tullius's **Diamond Captain** and **Netherite Captain**, the Frog's **Diamond Prince** and **Netherite Prince**, Donado's **Diamond** and **Netherite** coats, Pearlman's **Diamond** and **Netherite** bow ties, Wilfrey's **Diamond Sun** and **Netherite Sun**, and Fishy's **Diamond Topper** and **Netherite Topper**.
- **They're the Tailor's dearest: diamond 4,096 coins (32 Gutter Trophies), netherite 6,144 coins (48).** The gilded looks stay at 2,560. Their lore says what each one is, and they glint.
- **Each metal sparkles in its own way.** Gold gives gold motes and glints, diamond gives cyan glitter and starlight, and netherite gives embers and drifting smoke. (As with gold, Cecil and KillerWatt don't sparkle while a gem's element is showing on them.)
- **Leo's helm and armour turn to match:** gold with the Golden Champion (no longer diamond, as it was since 2.79b), diamond with the Diamond Champion, netherite with the Netherite Champion.
- **Wilfrey's armour turns diamond or netherite** with the Diamond Sun or the Netherite Sun, and he carries a matching shining shield: cyan with a light-blue sun, or black with a grey one. As with the Gilded Sun, only the armour's look changes.
- Like every outfit, each one is yours for good once used or bought: pick it in the follower's wardrobe (sneak + use their item), and they keep it across recalls.

### Testing
- **New bot playtest:** t179. As a regular player it uses Tullius's Diamond Captain (his rig wears it) and opens his wardrobe (the Netherite Captain locked, and where to find it). It buys the Netherite Captain at the Tailor through his dialog (6,144 coins from the bank, then OWNED) and wears it from the wardrobe. It also checks Leo's diamond helm, and Wilfrey's Netherite Sun shield and netherite armour.
- t105 updated for the Tailor's longer outfit list.

## New in 2.80b: the special nights debugged, Happy Hour a real discount, Cecil's dolls kept secret, and bosses fixed

### Cecil's dolls wait until you've met their follower
Cecil sold every follower's doll from the start (KillerWatt's, Apophiss's, Wilfrey's...), spoiling followers you hadn't found yet.
- His trading window now shows a follower's doll only once **you** have met them (held their item). The others are a sealed "doll still under wraps" in the same place, out of stock: the trade won't go, so nothing can be bought by mistake.
- A trader has one list for everyone, so it follows whoever is at his counter: the first player within 6 blocks keeps it while they stay close, then the next nearest. With no one there, every doll is wrapped.
- Pearlman's doll needs his Calling Card, Wilfrey's his locket.

### The special nights, debugged
- **The Vorn's bioengineered beasts now leave at dawn.** The ships took their troopers, saucers and bosses home, but the big slimes (and every slime they split into) and the fire-proof phantoms stayed all day.
- **Dawn takes only the night's own Vorn.** It used to beam up every Vorn in every world: a live alien heist's guards, the Dreadnought's guardians, and an Overseer fight (summoned with a Vorn Beacon) mid-battle, health bar and all.
- **The midnight boss waits for you.** "A Vorn boss will land at midnight", unless no one was out under the sky right then: the night's boss was spent and never came. It now lands when someone steps outside (up to an hour before dawn).
- **A Blood Moon over a special night** (an admin's) said "Dawn..." at midnight. It now says the Blood Moon drowns that night out.
- **Happy Hour is a third off.** The Lucky Night's Happy Hour cleared the market's price scale; since 2.65 that scale made trophy, blood crystal and Lucky Token prices *cheaper*, so Happy Hour raised them, and barely touched token prices. Every Black Market price is now a third off until dawn, as Zorp's already were.

### Bosses and items
- **KillerWatt's jab lands again.** His jab and the Ethereal KillerWatt's Void Lances shared one attack slot, so every jab also ran the lances: the lance charge pose replaced his punch (the jab rarely connected), and even the plain KillerWatt threw void lances. The lances now have their own slot, and only the Ethereal form uses them.
- **Apophiss Unbound spreads his wings.** At "THE SERPENT UNBOUND" ("something vast and winged tears free of his scales") his wings stayed folded away until the cutscene was over; they now unfurl at the title as he lifts off.
- **Democratus won't duel you at five hearts or less.** The duel is lost at three hearts, and he'd accept a challenge from someone already at three and a half: the ten-second countdown ran, then the duel was lost the moment it began. He now tells you to catch your breath first.
- The Black Market Haul's description no longer promises the Fence's curios (no haul has had them since 2.68).

### Testing
- **New bot playtests:** t177 (the Blood Moon, a Lucky Night with a Leprechaun caught and its Pot of Gold tipped out, and an Invasion Night whose Vorn all leave at dawn - every step as a regular player) and t178 (Cecil's dolls, through his own trading window, with a second player at the counter).
- **Older playtests brought up to date** with the pack as it is now: t5lay, t23, t25, t31, t32, t33, t34, t36, t37, t43, t44, t48, t49, t56, t56b, t62, t74, t79b, t24i, t45, t73, t74, t100, t115c, t124, t125, t131, t135 and t163 (the 2.80 boss arrivals, the 2.65 prices, real mob hits for "when hit" effects, 26.3's messages, the tendrils' saved mode, the Shifting kit's slots, area counts instead of world-wide ones, all nine gems in hand now fuse, Emma's remembered role, a duel started at full health, BEGIN pressed through the ready check, the Ledger picked up again after the Lounge's door, stepping up to Cecil's counter before reading his dolls and reading his list past the wrapped ones, a Lucky Night started off a Blood Moon day, the Rat Bank's 2.80 pages, the market lift's new button, and open water - not an iceberg - for Tullius to be thrown into). Tests that predate a later rework are marked stale in the bots' index. t73's data files are now in the repository.

## New in 2.80a: the Gutter Bank a page per currency, an airtight coat check, and a debugged raid

### The Gutter Bank, one currency at a time
The bank used to be all or nothing: **Deposit everything** took every coin and spoil you carried, and taking a spoil out handed back every one you had (all your Copper Cogs at once). It now works like the Rat Bank.
- **Your account** lists every currency on its own button with its balance: loose Gutter Coins, Gutter Medallions, Gutter Trophies, and the six spoils (Copper Cogs, Silver Seals, Gilded Leaves, Deep Pearls, Hoard Embers, Captain's Insignia). Below them: Deposit everything, the ⇄ exchange, Buy Tokens and the Office.
- **A currency's page** shows its icon, how many are in your account and how many you carry, with **Deposit 1 / 10 / all** and **Take 1 / 10 / all**. Each button brings you back to the same page.
- **Taking coins takes loose coins.** A Medallion or Trophy is never broken up to pay for them; change one on the ⇄ page first.
- A button from an old page can't act on a different currency.

### The coat check, airtight
Nothing from the overworld gets into the vault, however you come in.
- **The Locker Hall's door now checks your gear,** as the den's and the Lounge's do. Before, the Ledger took you there with everything you carried, so a sword left in your locker could be taken out later. The hall's plate hands it all back as it takes you home. Coming in from the Lounge, you're already checked.
- **From the Locker Hall to the Lounge,** your way home is still the place you came into the hall from (not the hall itself).
- **The Pearl of Return won't take you into the vault.** After a death on a heist it used to take you straight back in. Now it's refused and refunded ("The vault's doors don't open that way").
- **A catch-all.** Anyone in the vault who is neither on a heist nor through the coat check (a command, a mod, a state left over from a heist) is dealt with within a quarter of a second. In the Lounge or the Locker Hall their gear is checked on the spot. Anywhere else they're seen out: home to their respawn point (or where they came from), with their own gear.
- **A bag the Fixer still holds** (from a hand-back that never happened, such as a crash or a lost connection) used to mean "this time you keep what you carry" at the heist's door, and everything came in. Now what you carry joins the old bag, and it all comes home together.
- **Heist gear goes in as the Fixer sold it.** A Thief's Cowl, Smuggler's Boots or Whisperstep Boots enchanted at an anvil outside waits with the rest of your gear. The unenchanted ones still go in with you.

### The raid, debugged
- **A finished heist was still open to its own crew.** When the whole crew left together ("Go to the Lounge", "Back to the Overworld", or Leave from the Ledger), the heist kept its place for its 20-second tidy-up, still joinable. Planning another heist in that time (straight away from the Lounge, say) put the crew back into the old one: rooms beaten, vault paid out, and no end-of-heist choice ever to come. Now a heist closes the moment its last raider leaves, and the next plan is a new heist. This was the multiplayer bug where the end-of-heist screen never appeared after the first heist.
- **The vault door never takes a paid-out heist back to "open".** The 2.80 door sequence marked the vault open as it finished. If the strongbox had already paid out by then, that made the heist joinable again.

### Fixes
- **Tullius's ghost ship could be built into an iceberg** in a frozen ocean, with packed ice over her deck and ladder and no way aboard. Ice and snow are now cleared from her bounds as she's built (water below the waterline).

### Testing
- **New bot playtests:** t175 (every Gutter Bank currency page, pressed through: take and deposit 1, 10 and all; coins loose only; Medallions whole) and t176 (the coat check: the Locker Hall's door, a death in the hall and the Pearl of Return, a stray seen out of a heist's den, a stray checked in the Lounge, a stale bag at the heist's door, enchanted boots at the Lounge's door).
- **t131mp, the two-player end-of-heist test, now passes in full (17/17)** for the first time since 2.76.
- **Older playtests brought up to date:** t107 and h110 (the renamed `admin/plan_anywhere` and `admin/plan_safe`), t107 (knock-outs keep your pockets since 2.74), t115a (the Pipes' solutions are now in its data file; the retired Rail Shooter is dropped), t125 and t100 (the test field is cleared of stray mobs a follower would fight), t176 (the stale bag's helmet comes back to your pack), and every test that stages a bot in the vault by command (it carries the operator's pass `bm.gvok`, which the catch-all lets be).

## New in 2.80: boss fights with a sense of occasion, music of their own, the heist's climax, item icons redrawn, sharper menus, a harder Apophiss with better drops, Fishy's Cabinet in the Black Market, and the Lounge's coat check

### The roaming bosses make an entrance, wind up, rage and fall
The Headless Horseman, the Sand Pharaoh, the Storm Roc, the Elder Treant, the Magma Colossus and the Voidwalker now get the treatment Apophiss had.
- **Arrivals (about 5 seconds):** the Horseman gallops in out of the dark on a trail of fire; the Pharaoh rises out of a sand vortex; the Roc dives out of a storm and lands on a lightning strike; the Treant tears up out of the ground in three lurches; the Colossus erupts from a lava fissure; the Voidwalker steps out of a rift that snaps shut. It can't be hurt or move until it's done, then its title card shows.
- **Wind-ups:** the instant blows are telegraphed. The Colossus squats before the slam with a ring of fire at its reach; the Pharaoh's sun-ray shows an aiming line; the Horseman's fire ring smoulders before it bursts; the Treant's roots crack where they'll come; the Voidwalker drags the dark in before its grasp.
- **Rage is a moment:** the boss freezes, roars and the ground answers, then the rage takes hold.
- **Deaths (about 5 seconds):** the Horseman's head tumbles while he burns away; the Pharaoh sinks into the sand; the Roc spirals down and crashes; the Treant crumbles and leaves a sapling; the Colossus swells and explodes (its Magma Spawn still come); the Voidwalker is dragged back into a rift. Its loot, bounties and advancements still go to the player who brought it down.
- **More players still means a tougher boss,** as before.

### The dungeon bosses too
- **Each one materialises** out of its own colours instead of popping in, then roars and moves.
- **Each dies its own way:** the Broodmother curls up and bursts into silk; the Frost Marksman freezes and shatters; the Drowned Tyrant sinks into a whirlpool; the Archmage blinks away; Bobbery kneels and burns away in soul fire; the Hollow King falls to one knee (then rises again, as before); the Golden Goose goes off like a jackpot.
- **Their big blows are telegraphed:** the Tyrant's slam, Bobbery's cleave, the Archmage's lances, the Broodmother's spit, the Marksman's hail, the Hollow King's decree.

### Boss themes
- **Twelve new pieces of music, one for each kind of fight:** The Wild Hunt (Horseman, Treant), Sands of the Dead (Pharaoh, Roc), The Abyss (Colossus, Voidwalker), Into the Depths (the dungeon bosses), The Hollow King and Unbound (his second form), Apophiss and The Serpent Risen (his second form), Stormborn (KillerWatt and Democratus's duel), The Drowned Knight (Tullius), Blood Moon (the Arachno-Lantern) and Mothership (the Vorn bosses).
- **You hear the theme of the strongest boss within 64 blocks.** It keeps playing if you step back (up to 96 blocks), loops every minute, and stops the moment the boss starts to die. Apophiss's transformation is silent; his second theme comes in with his second form.
- **They play on the Jukebox/Note Blocks volume slider** and hold off the normal background music while they play. The roaming bosses no longer borrow vanilla music discs.

### The heist's climax
- **The vault's guardian rises:** the hall goes dark, a bell tolls, gold dust whirls in, and the guardian rises out of the floor, growing as it comes, before its title shows.
- **Its fall opens the vault as an event:** the great gold door parts from the middle outward, column by column, light floods out, and a short fanfare plays (the heist music pauses for it).
- **The treasury is dressed:** chandeliers in the tier's own lanterns, candles on the gold, soul-lantern sconces, a glint of gems, and enough light to see the hoard. The way to the strongbox stays clear.

### Heist rooms dressed by kind
- **Every room kind has its own look above the gold trim:** a frieze round the walls, light set into the ceiling in its own pattern, and one overhead feature (copper pipework, iron weights on chains, a great dial, a chandelier; the Gauntlet goes dark so its beams stand out).
- **Nothing changes below the trim,** so puzzles, plates and guards are exactly where they were.

### Item icons redrawn
- **359 custom item icons are drawn again in one style:** bold shapes filling the frame, a dark outline, proper shading and highlights.
- **Icons built on vanilla Minecraft's own art keep their vanilla look:** the music discs, the lanterns, every key (dungeon, vault, boss and the rest), the potions and vials, the boots, the Spark, Gravewell and Crescent staffs, the Quake Maul, the Thirsting Blade, the stews, the hoppers, and the Blood Moon crystal, effigy, almanac, compass and pact.
- **Families share one design and differ where they should.**
  - Each cosmetic charm now hangs its own little emblem from its chain: a bat, a halo, a clover, coins, a crown, a saucer, a snowflake, a flame and so on. They used to be the same teardrop in different colours.
  - Coins, sigils and emblems are struck in relief on a sunken face.
  - The laurels are wreaths, the rosettes are pleated prize rosettes with tails, and the Lucky map's nine pieces are cut from one new map.
- **The rest, one by one:** armour, gauntlets, wings, blades, staffs, ray guns, scrolls, books and cards, food, crates and display cases, bells, trinkets, the skiff's parts and escorts, the Rat Gang, the summoning items, the gems, hearts and essences.
- **Only the pictures change.** The items, their names and their models are the same.

### Dolls and Apophiss's hands
- **The follower dolls face you in Cecil's shop.** Every doll's icon showed its back in the shop and the inventory. They now face you, turned slightly to one side, each sized to fill its slot. In a frame or set down, they look the same as before.
- **His thumbs are on the right side now.** Each hand had its thumb on the outer edge, so his right arm wore a left hand and his left arm a right one. The thumbs now sit on the inner edge, toward his chest. This covers every form (normal, ethereal and Wraithfire), the boss and the follower, and his doll and display-case figurine.

### Apophiss hits harder, lasts longer, and judges you
A player in the Hollow King's Regalia, with potions, could stand still and outlast him. Not now.
- **Tougher:** 1024 health (was 900: the most the game allows, and his Unbound form rises at full health again), armour 18 and toughness 10 (were 14 and 6).
- **Harder hits:** his base attack is 12 (was 7), and every blow is about a third heavier: claw 22, bite 26, swoop 30, poison splash 14, black fire 13, gust 12. His drowned court hit harder too.
- **The Serpent's Judgement (new):** "Kneel." A ring of soul-fire burns under the feet of every player within 40 blocks and closes in, then erupts after 1.8 seconds. In his Unbound form it's "BOW.": a wider ring, 1.5 seconds, twice in one attack. It hits for 16 (20 Unbound) plus Wither, and **armour, enchantments, Resistance and shields don't reduce it.** The title tells you to get out, and a sprint clears the ring in time; stay in it and it lands in full.

### The Serpent King's Mace and the True Crown now top the Regalia
- **The Mace has seven forms:** sword, axe, mace, pickaxe, shovel, hoe and trident. Press F (swap hands) for the next form and sneak + F for the one before. It looks the same in every form; only the spikes change colour to show which one you hold.
- **Each form has its own enchantments:**
  - sword: Sharpness VI, Looting IV, Sweeping Edge IV, Knockback;
  - axe: Sharpness VI, Efficiency VI, Fortune III;
  - mace: Density VI, Breach V, Smite VII, **Wind Burst III**;
  - pickaxe: Efficiency VI, Fortune IV;
  - shovel: Efficiency VI, Fortune III;
  - hoe: Efficiency VI, Fortune IV;
  - trident: Impaling VI, Loyalty III, Channeling.
  All forms are unbreakable.
- **Each form has its own bite,** on top of the Wither every blow leaves:
  - sword: poison;
  - axe: a cleave that hits whatever stands around the target;
  - mace: a smash burst of fangs from a falling blow;
  - shovel: the target is lifted off its feet;
  - hoe: it heals you;
  - trident: a burst of fangs.
  The pickaxe and shovel also give Haste II while held.
- **The Serpent's Wrath (use the mace, sword or axe form):** rings of fangs and a strike on everything close. Like the Regalia, it answers the night: a 12-second cooldown by day, 8 at night or under a moon, and 5 under a Blood Moon, an invasion or at home in the Hollow. The blow grows from 12 to 15 to 18 in the same steps.
- **Sepulchre, the Hollow King's mace, gets Wind Burst III too.**
- **The True Crown counts as the Regalia's helm.** Wear it with the other three Regalia pieces and the set wakes, with every night, moon and Blood Moon buff the helm gives. It now carries the helm's Protection X, Thorns III and Respiration V (plus Aqua Affinity), and it keeps all its own powers.
- **With Apophiss at your side** (called with his Oath), the Crown raises Resistance and Regeneration to II and the Mace raises Strength to II, one step past what the Regalia gives. The Wrath's cooldown is also halved.

### Fishy's Cabinet moves to the Black Market
Showing Fishy your rare things used to mean carrying them past the Lounge's coat check. His Cabinet is now in the overworld: **a hall in every Black Market**, behind a gold-framed door off the alcove in the market's north-east corner.
- The hall has twenty glass cases on plinths, Fishy at his desk on a raised dais with a stained-glass window behind him, a banner, and signs at the door.
- Markets already in your world build the hall themselves the first time someone is near. If you have more than one market, each has its own hall, and all of them show the same Cabinet.
- The old hall off the Lounge is cleared away and its gateway walled up the next time the Lounge loads. Nothing in the Cabinet's record is lost.
- **Fishy can be seen over his desk** now that his dais raises him up.

### The Fixer's Lounge checks your gear
- **The coat check is back at the Lounge's door.** Going in through the Ledger, the Fixer keeps everything except heist tools, Tokens, the Ledger, gutter currencies and the Locker Key, as at the den. You get it all back when the Lounge's door takes you home, and also if you die in the Lounge.
- **Anything you pick up inside stays inside.** If you plan a heist from the Lounge, what isn't heist gear waits with the Fixer and comes home with the rest.
- **Heists planned from the Lounge are safe.** The way home is the spot you entered the Lounge from (no more landing at the world spawn), and your own respawn point is kept. When the heist is over, your gear comes back at home.
- **The Lounge now heals you as the den does:** Regeneration II and Saturation while you're inside.

### Fixes
- **An invisible mob no longer glows.** The detection glow skips anything invisible, and clears from a mob that turns invisible.
- **The Scorching Arachno-Lantern's health bar works.** It now reads the boss's real maximum health.

### Menus
- **The Rat Bank:** the account page lists every currency on one button with its balance, plus **Deposit everything**. A currency's own page shows its icon, how many are in your account and how many you carry, and Deposit all, Take 1, Take 10 and Take all. Each action brings you back to that page.
- **The Armory:** one short card per kit. Each kit opens its own page listing every rank (the ones you have are ticked, the next one is marked), what the next costs, and **Rank up**.
- **The party's members** are now a dialog: names, health, the leader starred. Only the leader gets a Kick button.
- **Server settings** (`/function bm:admin/settings`) are now a dialog: each setting shows its state on its button and a click switches it.
- Party invites, teleport requests and the "Stuck? Skip this puzzle" hint stay in chat on purpose: they arrive unasked, and a dialog would take over your screen mid-fight.

### Testing
- **New bot playtests:** t168 (the six roaming bosses), t169 (the Broodmother), t170 (the heist's climax, the room dressing and the fanfare), t171 (boss themes) and t172 (the Rat Bank, the Armory, the party list and the settings).
- **New bot playtests:** t173 (the Lounge's coat check, its rest, a death inside, and a heist planned from the Lounge and left from the Ledger) and t174 (Apophiss's health and blows, his Judgement stood in and sprinted out of, the Mace's seven forms and their bites, the Wrath, the Crown as the Regalia's helm, and the bond with Apophiss).
- **Older playtests brought up to date:** t30 (now self-contained), t60, t105, t131, t157, t166, t162 (the Cabinet now in a freshly placed Black Market) and t139 (the Crown's Protection X).
- **The bot library can press F:** `A.swap()` (in 26.3, swap-hands is player action 7).

## New in 2.79c: polish and fixes

### Fixes
- **The Hex Cathedral's witch spawner is back.** The second trial spawner in the nave was built under a row of pews, so it never existed and no witches came. It now stands between the pews on the east side. Hex dungeons that already generated get it too, the first time a player comes near (once, into empty space only).
- **The Hallowed Head** (the Horseman's healing form) no longer carries an unused damage type and death message.

### Cleanup
- **Old loot tables and item modifiers that nothing used any more are gone:** the pre-2.68 night hauls, the old Scrap Box table, the supply-crate tables, and the old altar's take-and-socket modifiers. The build now removes a retired data file only when nothing references it.
- **The heist haul's leftover curio pools are gone.** They had been replaced by the coin hauls in 2.68 and never reached the game. The curios themselves stay, for old inventories and the Scrap Box.
- `admin/gutter_money` now gives only Medallions and Trophies (no curios).
- **The build now stops if any dungeon's trial spawner is built over,** so this kind of bug can't come back unnoticed.

### Testing
- **New bot playtest (t167):** places a Hex Cathedral; checks both spawners; walks up as a regular player until witches come; then checks the old-dungeon repair.
- **Older playtests brought up to date:** t96 (Leo, the cosmetics that stay on, the Ethereal Gem), t105 (the Raid Crew page), t134 (Apophiss) and t166 (the boss summons' haul rolls). They had drifted from the current pack, or from leftover bot state, and now pass in full.

## New in 2.79b: calling the bosses, Democratus' heir, and Leo in diamond

### Boss summons from the raids
- **A won heist at Tier III or higher can hold an item that calls a roaming boss out:** 1% a win at Tier III, 3% at Tier IV, 5% at Tier V, for every raider. There's one for each of the six bosses whose relic has four forms:
  - **Horseman's Lantern:** the Headless Horseman (Overworld).
  - **Pharaoh's Scarab:** the Sand Pharaoh (Overworld).
  - **Thunderhead Feather:** the Storm Roc (Overworld).
  - **Elder Acorn:** the Elder Treant (Overworld).
  - **Smouldering Idol:** the Magma Colossus (the Nether).
  - **Starless Eye:** the Voidwalker (the End).
- **Use one and the boss comes now,** whatever the hour, the weather or the biome. In the Overworld you need the open sky over you.
- **A called boss stays to fight.** The dawn, a clear sky or nightfall won't send it off. It still leaves if everyone goes away.
- **Nothing is used up if it can't come:** in the wrong dimension, under a roof, while that boss is already out, or in a heist.
- KillerWatt and Tullius aren't among them: they have their own ways in.

### The Smouldering Gourd
- **A won Blood Moon heist at Tier III or higher has a 5% chance (for every raider) of a Smouldering Gourd.**
- **Use it under the open sky in the Overworld:** the Scorching Arachno-Lantern grows from it, any night, Blood Moon or not. It waits as a pumpkin and wakes when you come near, as it always does.

### A little netherite in the vault's rare stores
- **The Tier III to V vault-treasure roll** (8% to 10% a win, as before) can now give a few diamonds, a little netherite scrap or, rarely, a netherite upgrade template, as well as the tier's own gear.
- **It's sparing:** diamonds come in about 1 win in 60 at Tier III, a template in about 1 in 370 (about 1 in 120 at Tier V).

### KillerWatt's Storm Effigy comes from Democratus
- **Cecil no longer sells the Storm Effigy.** Democratus gives you one every time you beat him in a duel: KillerWatt is his successor.

### Leo in diamond
- **Leo's Golden Champion now pairs the gold tabard with diamond armour:** his helm, pauldrons, mail, gauntlets and greaves turn polished cyan. His face and expressions stay his own.

**Admin command:** `/function bm:admin/summons` gives all seven summoning items.

## New in 2.79a: gilded looks for every follower, boss trophies that look like their bosses, and Fishy at full reach

### Gilded looks
- **Every follower now has a gilded look, in polished gold.** The textures are burnished metal, not yellow cloth: dark gold in the folds, bright gold on the edges, a sheen and the odd glint.
  - Emma's **Gilded Gown** (new), Celi's **Gilded** outfit (new), Zib's Golden Ace, Cecil's Gilded robe, KillerWatt's Golden Thunder, Leo's Golden Champion, Democratus' Gilded Storm, Apophiss's Gilded Coil, Tullius's Gilded Captain, the Frog's Golden Prince (gold skin), Donado's **Gilded** coat (new), Pearlman's Gilded bow tie, Wilfrey's Gilded Sun and Fishy's Gilded Topper.
- **They're dear: 2,560 coins each (20 Gutter Trophies) at the Tailor.** That's twice an aura. They aren't sold by Madame Velour or found in the vault's rare tables. Their lore says so: "Gilded: polished gold - and it sparkles."
- **A follower in their gilded look sparkles wherever they go:** gold motes and glints around them, and now and then a little star of light. You can tell the rare look at a glance. (Cecil and KillerWatt don't sparkle while a gem's element is showing on them.)
- **Wilfrey, the one real mob among them,** carries the Gilded Sun shield with a shine on it, and his armour turns gold. Only its look changes: the pieces keep what they are, and any empty slot gets a golden piece. Pick another look and his own gear comes back.
- **Fix: Donado's outfits show on him again.** Since he got his rig, his outfits had only reached his old one-piece body. Now every part of him but his eyes wears the look.

### Boss trophies
- **Each of the seven dungeon trophies is now that boss in miniature,** the way Cecil's dolls are the followers. Each is built from the boss's real mob, the game's own shape and skin, in its real gear with its real weapon, in the dolls' big-headed proportions:
  - **The Broodmother:** the spider herself, head reared, with webs behind her and a gnawed bone at her feet.
  - **The Frost Marksman:** the stray, ragged, in his diamond helm and chainmail, his longbow upright at his side.
  - **The Drowned Tyrant:** the drowned in his gold helm, his trident raised high.
  - **The Archmage:** the evoker mid-spell, arms flung up, a shard of amethyst crackling above him.
  - **Bobbery:** the wither skeleton in his netherite, his axe swung up, a spill of stolen gold at his feet.
  - **The Hollow King:** crowned with his own crown, in netherite, his sword planted point-down before him, wither roses at his feet.
  - **The Golden Goose:** the warm chicken herself beside her golden egg, with nuggets of raw gold about.
- **Still plainly trophies:** each stands on a plinth in its dungeon's stone, with a gold rim and a gold plaque on the front.
- **Trophies you already have change by themselves,** whether placed or in a chest. Nothing to replace.

### Fishy at full reach
- **Fishy has every power from the start, at 20% strength.** Each wing's power grows with that wing: +4% for every exhibit shown, full strength at all twenty. His hits get harder and his cooldowns shorter as they grow (cooldowns start at double).
- **The Grand Exhibition grows with the whole Cabinet** (20%, plus 2% for every three exhibits of the 120). The **Golden Bowl** still needs every wing. Fishy's powers page shows each one's strength and count.
- **His Raid Contract is free.** It comes with his bowl in the Fixer's Lounge, once. If his Raid Contract is already signed, or one is in your pack, you get nothing more.

## New in 2.79: Fishy's Cabinet of Curiosities - and Fishy, the curator who follows you

### The Cabinet
- **Fishy keeps a museum off the Fixer's Lounge.** He's a goldfish gentleman in a bowl, with a top hat and monocle. Go through the Lounge's east gate (the gilded one, now open) into his hall: twenty glass cases, a banner, and Fishy at his desk at the far end.
- **120 exhibits in six wings of twenty:** The Hollow, The Gutter, The Skies, The Deep, The Wilds and The Court. They are the pack's rarest things: boss relics and trophies, the conquest emblems, heist finds, follower tokens and the like.
- **Right-click Fishy at his desk** for the Cabinet's menu. Each wing's page shows its twenty exhibits as icons, with their names and who first showed each one.
  - Exhibits nobody has shown yet are veiled, with a riddle about where to find them.
  - **Set it out in the hall** puts that wing in the twenty cases: the shown ones as replicas with a plaque, the rest veiled. The hall shows one wing at a time, so it stays small and light on lag.
- **Show him a rare thing and he makes a replica. You keep yours.** Right-click Fishy while holding it, either at his desk or your own Fishy out in the world. Nothing is taken or used up.
- **One record for the whole world.** It's shared by every player on a server and by every Black Market. The first player to show an exhibit is named on it, and everyone is told. Showing one that's already in says so, and names who showed it.

### Rewards for a finished wing
- **Every Fishy learns that wing's power,** and gets tougher (+10 health and +1 armour per wing):
  - **The Hollow - Hollow Grip:** his claws wither what they strike, and hit harder.
  - **The Gutter - Coin Toss:** he flings gold coins at foes up to 10 blocks away.
  - **The Skies - Ray Zap:** a Vorn ray from his bowl, up to 16 blocks.
  - **The Deep - Bowl Splash:** a jet of water shoves foes back and slows them. In water he's quick, and you can breathe.
  - **The Wilds - Thunder Exhibit:** every sixth blow, a thunderclap around him.
  - **The Court - Grand Company:** you and your followers near him get Regeneration and Resistance.
- **Everyone who gave to a wing gets its rosette and an advancement.** A rosette is a decoration: sneak + use to set it on a block, and sneak + punch to take it back.
- **All six wings: the Golden Bowl.**
  - Fishy's bowl and limbs turn to gold, and he gets far tougher (130 health in all).
  - Now and then he puts on a **Grand Exhibition**: spectral replicas wheel around him and burst on every foe nearby.
  - Everyone who gave to the Cabinet gets the grand rosette.

### Fishy, the follower
- **Recruit him early.** Right-click him empty-handed at his desk and he joins you, giving you his **Pocket Bowl**.
  - Use the bowl to call him; use it again to call him over.
  - **Sneak + use** opens his menu: Sit / follow, Send him home (or Call for Fishy), The Cabinet, Fishy's powers, and Wardrobe.
  - Lost the bowl? He hands you a spare.
- **He's a curator, not a brawler, at first:** 30 health and a weak claw, until the Cabinet teaches him.
- **He sits when you right-click him,** and stands when you right-click again. He has his own seated, walking, running, swimming and fighting animations, and faces.
- **He faints like the others,** and the bowl needs 5 minutes before he can come back.
- **His wardrobe:** four top hats (Midnight Silk, Crimson Opera, Emerald Ascot and the Gilded Topper), sold on his own page at the Tailor.
  - Hats stay on when you send him home and call him back.
  - "His old black topper" puts his own hat back.
- **His rare aura, the Bubble Halo:** a rare find in won heists (Tier III and up), or 1280 coins at the Tailor. Switch it on or off in his wardrobe.
- **Everything the other followers have:**
  - Hang the bowl in an item frame and he climbs out and stays there.
  - Set the bowl in a display case for a little Fishy figurine.
  - Cecil sells a Fishy doll.
  - The Recruiter sells his **Raid Contract** (176 coins) once you've met him; sign it and he answers the Fixer's Ledger in the vault.

### Admin
- `/function bm:admin/fishy` gives his bowl.
- `/function bm:admin/cabinet` shows the record.
- `/function bm:admin/cabinet_fill_<wing>` and `/function bm:admin/cabinet_fill` complete a wing, or all of them, for testing.
- `/function bm:admin/cabinet_reset` clears the record.
- `/function bm:admin/cabinet_hall` rebuilds the hall.

### Also in 2.79
- **A new painting: the Portrait of Two.**
  - It's a pixel-art portrait, 5 blocks wide and 4 tall. The Fence sells it for 6 Tokens.
  - Hang it like any painting. Take it down and you get the portrait back, not a random painting.
  - **Restart the world or server after updating**: Minecraft only loads new paintings at startup, and a `/reload` that adds one is refused.
- **Emma's and Leo's insignias now show on their models.**
  - **Emma** wears her pink five-petal flower on her chest, with a yellow gem raised off its centre. Her scarf's tail hangs further out so it no longer covers the flower. Cecil's Emma doll has it too.
  - **Leo** bears the sunken kingdom's insignia, a pale-blue drop opening into two horns with a magenta gem in it. It sits flat on the front of his tabard and on the back of his cape. It used to sit inside his tunic, where it never showed. Leo's Crest has the same design, and his doll picks it up.
- **Fixed:** in older worlds the Fixer's Lounge still held a whole extra den's worth of counters, loaner racks and boards. Heists from before 2.75 had built them there. The Lounge rebuilds once on load and clears them.
- **Fixed:** the Elite, Champion and Lucky rolls renamed and re-statted mobs that already had a name or stood frozen. This hit a player's name-tagged pet, Wilfrey's body, Eggbert of the hidden trio, and statues. It also affected Prime animals, so a named pet sheep could become a "Prime Sheep". Named and frozen mobs are now left alone.
- **Fixed:** the wing announcement read "THE THE HOLLOW WING IS COMPLETE".

## New in 2.78c: Apophiss's wings, whole - and he flies

- **Apophiss's wings have no more gaps.** This covers the follower's Ethereal and Wraithfire forms, and the ethereal king in his boss fight.
  - The membrane used to be a fan of separate strips, with notches between them. It is now filled panel by panel between the bones, with a scalloped edge between the fingertips.
  - The panel between the forearm and the last finger was missing. It's there now.
  - The membrane is solid; it used to be see-through, so his body and the sky showed through.
- **Ride him in his Ethereal or Wraithfire Form and he flies.**
  - Look up and walk to climb, look level to glide at your height, and look down to dive.
  - Jump for a hard wingbeat upward.
  - He cruises faster in the air, and his wings beat as he goes.
  - In his own scales he still slithers and lunges as before. You take no fall damage while riding him, as before.
- **Fixed:** after any long jump, such as teleporting to catch up with you or a long flight, his click box was left behind and another one made, so stray boxes piled up. It now always follows him.

## New in 2.78b: Emma's blessings at level II with the Wraithfire Heart

- **While Emma holds a Wraithfire Heart, her support form blesses at level II.** That covers every form she's in: Speed II and Jump Boost II, Strength II, Resistance II, Regeneration II, and Haste II.
  - Her Wraithfire Form can still be switched off while she keeps the heart, as before. That switch now only decides her soul-fire look, her fighting and the flying; the level II blessings stay either way.
  - Her menu says so.
  - Take the heart back and her blessings return to their usual levels.

## New in 2.78a: true-to-life dolls, Apophiss's two forms, Wilfrey in frames and cases, and a steadier tier curve

### Every follower's doll, remade as a miniature of them
- **Each doll is now built from that follower's own model**, with their real textures, face, armour and weapon. It's pushed into the same chibi proportions as Emma's doll: a big head, a small body and short legs. Leo has his helm, mail and trident; Celi her hair, coat and spear; Democratus his hood, beard and scythe. Tullius has his coat, top hat and harpoon, and Apophiss his scales and crown.
- **Three more dolls: Donado, Wilfrey and the Frog with Mustache.** Cecil sells all twelve beside Emma's, for 3 Trophies each.

### Apophiss's forms
- **Right-click Apophiss holding the Ethereal Gem** and he takes it: the ethereal king's spectral, green-veined scales, with his violet wings out.
  - His blows wither and slow.
  - He mends as he fights (Regeneration and Resistance).
- **Right-click him holding the Wraithfire Heart** for his new **Wraithfire Form**: charred black scales burning soul-blue, with soul-blue wings.
  - His blows set foes alight and weaken them.
  - Fire can't touch him, or you while you're near him.
- **His wings move with him.** They're folded along his back as he goes about, and thrown wide when he leaps, roars or casts.
- **Sneak and right-click him empty-handed** to take the gem or heart back out; his own scales return.
- The form stays with him across summons. A colour picked in his wardrobe waits under it and comes back when the form comes off.
- Like the gems in KillerWatt and Cecil, a form stays on the side of the Fixer's door it was given on.
- **The ethereal king looks right.** His fins were see-through (88% opaque), so the parts behind them showed through his head and back. They're solid now, and his ethereal eyes glow, with a slit you can read.

### Wilfrey in frames and display cases
- **Hang Wilfrey's locket in an item frame** and he climbs out to keep watch by it, as every other follower does. He wears bare bones there, carrying no gear. Take the locket out and he goes with it.
- **In a display case, Wilfrey stands as himself:** a little wither skeleton, sword raised to the guard.
- Donado and the Frog with Mustache already worked in frames and cases (since 2.78).

### Tier II and Tier III raids scale properly
- Guards now get stronger at each tier in steps between Tier I and Tier V:

  | Tier | Guard health | Guard damage | Extra armour |
  | --- | --- | --- | --- |
  | II | +20% | +10% | +1 |
  | III | +35% | +20% | +2 |
  | IV | +50% | +30% | +3 |
  | V | +90% | +45% | +6 |

- Bosses scale the same way: +10% / +25% / +40% / +60% health and +0 / +2 / +4 / +6 damage for Tiers II to V.
- Tier V guards also resist a third of knockback, move 10% faster, and are hardened one time in four.

## New in 2.78: wings that fly, weapons on every wall, a doll of every follower, bosses that make an entrance, and a Tier V that fights back

### The Wings of the Damned fly properly
- **The launch works like the Rocket Boots.** On the ground, crouch for half a second (soul fire gathers at your feet and a chime tells you it's ready), then jump. The wings throw you about 19 blocks up in a short burst, then let go. Jump again to glide.
  - A plain jump does nothing; you have to crouch first.
- **Holding sneak in the air now drives you on.** Before, the boost never fired: while gliding you aren't in the crouching pose, so the game never saw you sneaking. Now it reads the sneak key itself. You get a steady push forward, with extra smoke and soul fire in your trail.

### Weapons on every wall
- **Sneak and drop a weapon (Q) while facing a wall, and it hangs there** on a small wooden plaque, facing out, with its name and enchantments kept.
  - It works for **Cecil's staff, Leo's trident, Apophiss's mace, the Frisbee Shield, the ray guns** (Ray Gun, Plasma Blaster, Shrink Ray, Growth Ray, Tractor Beam), and every weapon with its own art:
    - the Levitation Wand and the Vorn Drill;
    - the three staffs and the Golden Spear;
    - the Treasurer's Scepter, the Blue Marlin, the Enchanted Sword and the Gutter Cutlass;
    - the Heister's Shiv, the Quake Maul, the Sepulchre, the Thirsting Blade and the Vault Breaker.
  - A drop without sneaking, or with no wall in reach, is just a drop. Sneak and punch a hung weapon to take it down.
  - (The 2.77c five, from Tullius's blunderbuss to the tendrils, still hang with sneak + use.)
- **Leo's trident looks like the one he carries**, in both its trident and spear forms, and sits in your hand the way a sword does.

### A doll of every follower
- **Cecil now sells a doll of each follower** beside Emma's: Cecil, Celi, Leo, Democratus, KillerWatt, Apophiss, Tullius, Zib and Pearlman, for 3 Trophies each.
- Each is a little statue of them in their idle pose. You can hold it, and it looks right in your inventory.
- Right-click a block to set the doll down; it shimmers now and then while it stands.
- Right-click the doll and it twirls, in its own colours and sounds.
- Sneak and punch it to pick it up.

### Every boss makes an entrance
- **The Headless Horseman, the Sand Pharaoh, the Storm Roc, the Elder Treant, the Magma Colossus, the Voidwalker and Sir Tullius** now arrive with:
  - a title card (their name and an epithet) for everyone within 64 blocks;
  - a sting in their own sounds;
  - a ring of their own colours sweeping in to where they stand.
- For the Horseman, the Voidwalker and Tullius, the light dips for a moment.

### Tier V fights back
Tiers I to III are unchanged. On top of the crew and Lucky Raid scaling:
- **Tier IV guards:** +35% health, +20% damage, +3 armour.
- **Tier V guards:**
  - +90% health, +45% damage and +6 armour;
  - a third less knockback, and a little faster;
  - one in four is Hardened (Resistance I).
- **The Gutter King:**
  - +60% health (about 976 solo) and +6 damage;
  - when he shells himself in gold at half health, he keeps Resistance I for the rest of the fight.
- A crew in rank-VI kits used to walk through Tier V. Now they'll have to work for it.

### The followers in finer cloth
- **Every follower's textures have more detail:**
  - cloth has a fine twill and soft folds;
  - metal has a sheen and the odd glint;
  - hair falls in strands;
  - leather and skin have grain.
- Faces, eyes, glows, emblems and gems are left exactly as drawn. Every recoloured outfit gets the same treatment, so they still match.

### Wardrobes for everyone, and a rare aura each
- **Six more followers have outfits at the Tailor:** Apophiss, Tullius, the Frog, Donado, Pearlman and Wilfrey.
- **Every follower has a rare, expensive aura.** You buy it at the Tailor, or very rarely find it in Tier III to V heists. Switch it on and off from the follower's menu.

### Tullius
- **His harpoon and blunderbuss sit properly in your hand.** The harpoon is held like a sword, and the blunderbuss like a crossbow (no more sideways gun).
- **The flickering on his face is gone.**
- **He no longer waits, frozen, where you left him:**
  - if the only player fighting him dies, he sinks back into the sea;
  - if his chunk sits unloaded for a minute or more (say you respawned far away), he's gone when you come back.
- Apophiss leaves the same way if the only player in his den dies.

### Apophiss and his den
- **He no longer hops between attacks** in his base form.
- **Phase II always comes, rematches included:**
  - a big hit can't skip him past half health;
  - the transformation starts at once, even mid-attack.
- **The holes in the den's ceiling are patched.** The lantern chains hang from a solid dome, and old chains above the dome are cleared when the den is rebuilt.
- **His mace sits in your hand properly.** It now has a haft and grip, and is held where a sword is.

### Fixes and tidying
- **"Go to the Lounge" after a heist kept your overworld gear out of the coat check:** you got it back early. Now it stays with the Fixer until you walk out through the Lounge's door.
- **Cecil, Emma and Leo can now be called in the Serpent's Den,** with no conquest needed.
- **The Fixer's Office is tidier:**
  - an even grid, with Plan a Heist first in gold;
  - plain names;
  - a neat standing card.
- **The Recruiter only offers contracts for followers you've met.** Apophiss and Tullius join his book once you've met them.
- **Every follower lives in an item frame**, Zib, KillerWatt and Pearlman included.
- **Wilfrey now counts toward the three-follower limit.**
- **Frog and Donado** now have summoning tokens, like every other follower.
- **The Key of New Beginnings** keeps what you'd earned.
- **Fixed: "never used up" items vanishing after one use.** This hit the Tome of Blinking, Jackpot cards and lucky map pieces.
- **Figurines never poke out of their display cases.** Several poses were also fixed so limbs and weapons don't clip.
- **The admin give list no longer hands out the retired Hollow Shard.**
- **Updated item text:** old copies of every Black Market item refresh to the new wording (item version 35).

## New in 2.77d: Apophiss's snout, and the Emma doll Cecil sells

### Apophiss has a serpent's snout (from his original art)
- **His face isn't flat any more.** Under his eyes is a short, broad muzzle, about an eye's width long, as in his art:
  - It's a rounded mound: a narrow bridge, with cheeks swelling down to a wide upper lip.
  - The nose is blunt and rounded, with two small nostrils.
  - A dark frown crease arches under his eyes, with a knot of scales below it.
  - His upper lip dips to a lobe between his two great fangs, which hang in front of his chin. Smaller teeth line each side.
- **His jaw is heavier and rounder**, with a light chin. His lower fangs stand inside his lip.
- **His forked tongue lolls out of the corner of his mouth.**
- The new head is used everywhere: all five expressions, his ethereal phase-2 form, the follower and his figurine.
- **He glares down at you.** In his standing and fighting poses his head tips a little lower, so his eyes show over the muzzle when you're on the ground.

### The Emma doll Cecil sells is detailed now
- 2.77c gave the detail to Emma herself (the follower). Now her doll gets the same treatment:
  - Her hair falls in lit clumps and strands, with a ring of shine.
  - She wears a woven sweater with a ribbed hem and cuffs, and a knit scarf.
  - Her leather belt has stitching and a silver buckle.
  - Her skirt is knife-pleated with a pale hem trim.
  - She has ribbed socks with turned-down cuffs, and glossy shoes.
  - Her brooch is a gem, and her ribbon is satin.
- The doll uses the follower's own colours and cloth, so it looks like the Emma who follows you around.
- **Fixed:** the back of her hair no longer flickers where it meets the top of her head.

## New in 2.77c: Apophiss's fall and his True Crown, weapons on the wall, an ice blunderbuss and a more detailed Emma

### Apophiss's defeat (about 9 seconds)
- **He roars, and the den shakes.** Every player's view jolts (a real screen shake) as he rears up: "NO! Not again - not to HER!"
- **The dark gathers into him.** Black fire climbs round him, closer and faster. His scales go black and he trembles.
- **He bursts into black magic.** It whirls round where he was and sinks toward the floor.
- **He's sealed away.** A seal opens in the floor under the magic and drags it down. It closes in a flash of green: APOPHISS IS SEALED.
- **His crown falls.** It's left in the air where his head was. It shrinks to a mortal's size as it drifts slowly down, turning and sparkling.
  - It lands for each player who earned it: their own copy, which only they can pick up. It glows and never despawns.
  - The first win always earns it. Later wins earn it 15% of the time, as before.
- **Drowned Courtiers** now rise only where there's room for them. None suffocate in the den floor any more.
- **Fixed: his fall could play twice.** If a stray copy of his model was left behind during the fight (say, after a fast dive), his death played twice and the win counted twice. Now it plays once per fight, and strays are cleared.

### Apophiss's True Crown: the strongest thing anyone can wear
- **Worn:**
  - You're a size taller, with +8 damage, +3 reach, +12 health, +8 armour and +6 toughness.
  - You get +10% speed and are hard to knock back.
  - Your blows wither.
- **Passives:**
  - Wither, poison and fire can't touch you.
  - You breathe water and see in the dark.
  - Badly hurt (under half health), you regenerate.
  - Monsters near you are weakened.
  - At night: Strength II and Regeneration.
- **Sneak + jump:** Serpent's Fangs in five lines (2 s). *Fixed:* the shadow-crown's handler used to swallow the jump, so these never came.
- **Near death (30%):** the Serpent King's Wrath, once every 2 minutes.
  - You get Resistance III, Absorption III and Regeneration II.
  - Fangs bite every monster round you.
- **Use it to wear it.** It swaps with whatever's on your head.
- **Sneak + use it on a block** to set it on top. It slowly turns, gleams and smokes with green sparks, white glints and black wisps.
  - Sneak + punch it to take it back. Only whoever set it down can.
  - It's the very crown, its name kept.
  - If its block is broken, it drops; it's never lost.

### Weapons on the wall
Tullius's **blunderbuss** and **harpoon**, Democratus' **scythe** and both of KillerWatt's tendril sets (**Tendrils** and **Ethereal Tendrils**) can hang on a wall.
- **Sneak + use one on a wall** (within 3 blocks). It hangs there on a small wooden plaque, facing out from the wall.
  - It's the very weapon, its name and enchantments kept.
  - Sneak + punch it to take it down; only whoever hung it can.
  - If the wall is broken, it drops.
- **Monsters nearby:** the blunderbuss and harpoon only hang when no monster is within 8 blocks. In a fight, sneak + use is still a shot or a throw.
- **The tendrils' use still puts them on** (it swaps with your chestplate). Sneak + use at a wall hangs them instead.
- **The scythe's use (not sneaking)** says how to hang it.

### Art
- **Tullius's Frostbite Blunderbuss is ice now:** frosted steel, frozen wood with rime, and a bell of clear glowing ice with crystals and icicles. His own rig carries it too.
- **Emma (the follower) is more detailed**, to match her big eyes:
  - Hair in lit clumps, with fine strands and an anime shine.
  - Knife-pleated skirt with a pale hem trim.
  - Knit scarf, ribbed socks and collar, glossy shoes.
  - Woven sweater with a lace band and a lit brooch.
  - Her outfits' colours follow, and her cosmetic outfits got the same treatment.

### Followers
- **Pearlman now counts toward the three-follower limit**, like everyone else.

### Updating
Items re-sync to their new definitions (item version 34), so existing True Crowns, scythes and tendrils get their new uses and stats.

## New in 2.77b: the Wraithfire Heart forged on the ground, Apophiss's coming, his feint, his den sealed - and figurines

### The Wraithfire Heart is forged, not bought
Pearlman no longer fuses it. Set a **Scorching Heart** down (its Hearthfire) within 4 blocks of an **Ethereal Gem** set down (its shrine), either one first.
- Like the nine gems becoming one, nobody says so: the two rise and glide together.
- They circle each other, closer and closer, faster and higher, while the heart's flame turns from orange to soul-blue.
- They merge in a flash of blue fire. The Wraithfire Heart drops; Burning Blue is yours the first time.
- The two items' lore now says how.

### Apophiss
- **He made the Hollow King.** The seal's carving says it ("He who sits this throne sits it by my leave"), the King's last words say it, and so does Apophiss.
- **His coming** (about 7 seconds). The den goes dark and a heartbeat quickens. Black fire climbs out of the floor before his throne: sixteen tongues of it, spiralling into a vortex that tightens and quickens while he grows inside it. Then it bursts, and he roars his name. After that he speaks.
- **His feint** (about 13 seconds, at half health). He falls: the boss bar goes, his drowned court crumbles, he sinks onto his coils and lies still.
  - Emma, Cecil and Leo wonder aloud whether it's over.
  - Then a heartbeat, and his eyes snap open. He laughs.
  - He tears out of his scales as the winged ethereal king (THE SERPENT UNBOUND).
  - He's invulnerable throughout, and nothing is won until he truly falls.
- **His den is sealed.** Only the seal takes anyone down. Anyone else found in the den, or on its dome or just outside it, is thrown back up to the throne room. That covers an ender pearl through the floor, a chorus fruit, a teleport and a dig through the dome.
- **He rises only for the worthy.** It takes someone who has beaten the Hollow King (once, at any time, with or without followers) coming back with Emma, Leo and Cecil as followers. All three must be in the den now. Until then, the den stays silent and says why.
- **As a follower he's full size.** He's just as big as the boss, with reach and a click box to match.

### Follower figurines in display cases
Right-click a follower's summoning item into a display case: a little statue of them stands on the cushion. It's posed, still and has no AI, like a Smuggler's Jar's creature.
- **Punch the case** to show the item itself instead, and again for the figurine. Sneak + punch still picks the case up.
- **Sneak + right-click** turns it.
- **Every follower has one:** Cecil, Emma, Celi, Zib, KillerWatt, Leo, Democratus, Apophiss, Tullius and Pearlman. Each fits floor and wall cases.

### Tullius's drops (unchanged)
Beating Tullius the first time gives his summoning coin and both his weapons, the icy blunderbuss and the harpoon. Later wins have a chance at each.

## New in 2.77: Apophiss and Tullius - two new bosses, two new followers, new pairs and trios

### Apophiss, the Serpent King: the Hollow's hidden boss
After the Hollow King falls, his throne room keeps one more secret.
- **The seal.** A great serpent is carved into the throne room floor, with three hollows round it: a ribbon, a crest and a gem. Once you've conquered the Hollow, stand on it and it shows you.
- **Bring the three back together.** Emma, Leo and Cecil once bound the serpent. Call all three with their own items, on the seal.
  - With one or two of them, the seal only stirs, and they have things to say.
  - With all three, it breaks and swallows you all into the Serpent's Den, deep under the throne.
  - Conquerors of the Hollow can now bring their followers into it, and its gates open for them.
- **The fight.** He sleeps before his throne until you come close. Emma, Leo and Cecil fight beside you.
  - **His attacks:**
    - **Claw:** a raking sweep.
    - **Bite:** it withers and poisons.
    - **Mace:** his tail brings its mace down in a quake. Enraged, fangs burst round where it lands.
    - **Serpent's Fangs:** lines of fangs at up to three of you.
    - **Venom:** a spat glob.
  - **At three quarters:** his drowned court climbs up out of the floor.
  - **At half: THE SERPENT UNBOUND.** His ethereal form tears free of his scales and takes to the air on violet wings. New attacks:
    - **Void orbs:** they home in, and leave biting pools of dark.
    - **The swoop:** he dives through you.
    - **The wingbeat:** it throws you.
    - **Grand fangs:** rings of fangs, out and out.
    - **Spectral serpents:** never more than three.
- **The win** belongs to everyone in the den, whoever lands the last blow.
  - **The first time:** the Serpent's Oath (he serves you), Apophiss's True Crown and the Serpent King's Mace.
  - **Every time:** a hoard of 6-10 medallions, 2-4 trophies, tokens, enchanted golden apples and netherite.
  - **Later wins:** a chance at each item again.
  - **The True Crown** (worn):
    - You grow a size: +5 damage, +2 reach, +8 health, +4 armour.
    - Your blows wither, and wither can't take hold of you.
    - Sneak + jump: Serpent's Fangs.
    - At night: Strength and Night Vision.
  - **The Serpent King's Mace:** a smash from a fall bursts fangs out round where it lands, and every blow withers (Density III, Wind Burst I, Unbreaking III).
- **Getting out:** the pad by the den's door takes you back up to the throne room.

### Apophiss as a follower: the Serpent's Oath
- **Call him** with the Oath, or call him back. He fights with claw, bite and venom; every eighth blow, the Serpent King's Wrath. Monsters near you weaken in his shadow.
- **Ride him:**
  1. Right-click him holding a saddle. He keeps it until you take it off in his menu.
  2. Use the Oath beside him to climb on.
  3. Walk to slither; jump to lunge.
  4. Use the Oath while riding: Serpent's Fangs ahead.
  5. Sneak to get off.
- **Sit or stand:** right-click him.
- **His menu** (sneak + use the Oath): Sit / follow, Ride him, Take off the saddle, Send him home.
- **Like the others:** 5 minutes if he faints, and a frame keeps him. The Recruiter sells his Raid Contract (2 gutter trophies + 6 gutter medallions).

### Tullius, the Drowned Knight: the ghost ship
- **The ghost ship** rides the swell in cold and frozen oceans (rare): frosted planks, torn sails, soul lanterns. Its hold has loot; the captain's cabin has his chest and his log. A ladder hangs down each side.
- **He only rises for Leo.** Set foot on her deck with Leo, his old rival, in your company, and her captain comes up out of the sea. Without Leo the deck only creaks: "Her captain waits for an old rival: bring Leo."
  - Ops can switch this off: `/function bm:admin/settings`, "Tullius needs Leo" (on by default). Off, he rises for anyone who boards.
- **The fight.** He stands at his wheel, greets Leo, then comes down onto the deck in front of you in one bound.
  - **His attacks:**
    - **Harpoon thrust:** up close.
    - **Icy blunderbuss:** a cone of ice shards, murderous up close and weaker at range.
    - **Harpoon throw:** it hooks you and reels you in, to the blunderbuss, point-blank.
  - **At three-fifths:** "All hands!" His frostbitten crew climbs over the rail.
  - **At half: THE FROST TAKES HIM.** His harpoon ices over, and he adds:
    - **The ice nova:** spikes of ice burst up all round him.
    - **The harpoon slam.**
    - **The dive:** over the side, and back at you.
  - **At home in the water:** knocked or diving overboard, he swims fast and leaps back aboard over your head.
- **The win:**
  - **The first time:** Tullius's Frozen Doubloon (he serves you), the Frostbite Blunderbuss and Tullius's Harpoon.
  - **Every time:** a hoard of medallions, a trophy or two, tokens, sea treasure and gold.
  - **Later wins:** a chance at each item again.
  - He's back on his ship a day later.
  - **The Frostbite Blunderbuss** (use): a cone of ice shards, 16 damage up close down to 5 at range, and frost slows what it hits. 1.5 seconds to reload.
  - **Tullius's Harpoon:** a trident (Loyalty III, Impaling III, Unbreaking III). Whatever it hits is reeled in to you.

### Tullius as a follower: the Frozen Doubloon
- **How he fights:**
  - **Up close:** the harpoon thrust.
  - **A little further:** the blunderbuss.
  - **At range:** the harpoon pull. He hooks a monster, drags it in, and blasts it point-blank.
  - **Every seventh blow:** the Frostbite Broadside.
- **A water fighter, like Leo:** he swims fast and hits 40% harder in the water. In the water beside him you swim as he does (Dolphin's Grace, Conduit Power).
- **Sit or stand:** right-click him.
- **His menu** (sneak + use the Doubloon): Sit / follow, Send him home.
- **Like the others:** 5 minutes if he faints, and a frame keeps him. The Recruiter sells his Raid Contract (2 gutter trophies + 5 gutter medallions).

### New pairs and trios
Each one has a hidden achievement the first time, and its own banter.

**Pairs** (both followers within 16 blocks of each other):

| Pair | Name | What it gives |
|---|---|---|
| Tullius + Celi | Frost and Brine | Strength for you; monsters near you are slowed; both resist blows. |
| Tullius + Leo | Old Rivals | Speed and Haste II for you; both hit harder. |
| Apophiss + Emma | Forgiven | You regenerate, and a shield of absorption returns every half minute; she heals him and his Wrath builds faster. |
| Apophiss + KillerWatt | Venom and Volts | Strength and Night Vision for you; both their charged attacks build faster. |

**Trios** (all three within 24 blocks of you):

| Trio | Name | What it gives |
|---|---|---|
| Tullius, Celi and Leo | The Tidewatch | Strength and Resistance; at sea, Water Breathing and Dolphin's Grace; every 20 seconds a frost wave slows every monster round you. |
| Apophiss, Emma and Leo | An Uneasy Truce | Two more hearts, Regeneration and Resistance. |
| Apophiss, KillerWatt and Democratus | The Dread Court | Strength II and Speed; monsters near you cower (Weakness, Slowness); their charged attacks build faster. |
| Emma, Leo and Pearlman (hidden) | The Royal Retinue | Regeneration, Luck and Hero of the Village; Pearlman's appraisal pays out twice as often. |

Pearlman doesn't count toward your three followers, so walking with another trio as well, he never pushes it aside.

## New in 2.76c: a fix

- **"Keep at it" on the "Skip this puzzle?" question now just closes it.** Before, it also opened your Black Market standing screen.

## New in 2.76b: Wraithfire Emma, and the Fence's Ledger first

### Wraithfire Emma
Give Emma the Wraithfire Heart (Pearlman fuses one from a Scorching Heart and an Ethereal Gem; see 2.76 below), then open her menu (sneak + use her ribbon).
- **Wraithfire Form: on / off.**
  - **On:** she stays ethereal in soul-blue armour, wings and blade. She fights hard, she can fly you, and everyone she watches over has Fire Resistance and Regeneration.
  - **Off:** she's her usual self: her buffs, her charge, and her own Ethereal Form now and then. The heart stays with her until you take it back.
- **She hits harder, from further away.** One attack a second:
  - **Soul Crescent:** 14 to her target (18 with a gem), up from 8, plus a burst on everything round it. Her reach is 16-28 blocks, by style (her Ethereal Form: 14).
  - **Wraith Lance:** a bolt that pierces down a line to the farthest foe, 16 to everything on it. Walls stop it.
  - **Soul Ward:** monsters that come at you are seared and thrown back.
  - **Your mark:** whatever you hit, she goes for next.
- **Battle style** (her menu):
  - **Guardian:** monsters near you first; a stronger ward; when you're surrounded, she whirls.
  - **Huntress:** 28 blocks; a lance every second; the biggest threat (a boss) first.
  - **Tempest:** every strike bursts wide, and her charge fills twice as fast.
- **Charged attacks.** Fighting fills her wraithfire (about 12 seconds; Tempest: 6; shown in her menu). Charged, she unleashes it on the next foe:
  - **Soul Cyclone** (you're surrounded): blue fire whirls round you for 3 seconds. Everything within 6 blocks is cut and dragged in.
  - **Requiem Crescent:** she winds up and hurls a crescent wave 24 blocks, 22 to everything in its path.
  - **Falling Star** (a boss about): she climbs, then dives on the strongest foe: 40 to it (50 with a gem), 14 round it, all thrown up.
- **She flies you** (KillerWatt's ethereal flight). She wraps her arms round you from behind and lifts you off your feet.
  - **To start:** press **Fly with me** in her menu, use her ribbon right beside her, or sneak + right-click her empty-handed (you lift off when you let go of sneak).
  - **To fly:** walk forward to fly; look up or jump to rise; look down to sink; let go of everything to hover.
  - **To land:** sneak and she sets you down. If you let go high up, you drift down softly.
  - She keeps throwing lances while she carries you (no Falling Star with you in her arms).
  - If she faints or goes home while carrying you (her ribbon put away or dropped, or her form switched off), she lets go at once and you drift down softly. That fall can't hurt you.

### The Fence sells the current Ledger
- **The Fixer's Ledger is now first on the Fence's list**, and it's the current one, with Plan a Heist in its Office. It was last on his list before.
- **Fences already in your world update by themselves.** Old Heist Plans in anyone's pockets still turn into the Ledger.

Still to come: a polish pass.

## New in 2.76: the Ledger fixed, the Wraithfire Heart, Pearlman's Golden Statue, a vault by every spawner

### Fixed (urgent): the Ledger's Office - Plan a Heist and the lounge
- **"Plan a Heist" is back at the top of the Office.** A later page of the Office (the Codex, in 2.72) rebuilt it from a copy that didn't have the button. The build now refuses to ship an Office without it.
- **"The Fixer's Lounge" button works again.** The Gutter Bank's exchange page (new in 2.75) claimed a block of button codes that included the lounge's, so pressing the lounge did nothing. The same overlap broke **Skip this puzzle** on a heist. Both work again.
- **"Go to the Lounge" now shows when the leader starts a new raid.** The "Another job?" card a crew member gets didn't have the button. It was only on the copy the Ledger reopens.
- **You don't need a new Ledger.** The Office lives on the server, so every Ledger shows the fixed menu. Old Ledgers are still re-issued as the current one the moment they're in someone's pockets, with up-to-date lore. Nothing to do.
- **Found by the same check:**
  - **Rat Bank:** Red Xenite's own buttons (deposit, take 1, take 10) were moving Tokens instead. They work on Red Xenite now.
  - **Armory:** the Tier V signature **Adrenaline** couldn't be picked; pressing it picked "none".
- **No more hidden buttons:** the build now checks every menu, and fails if any button's code is caught by another button's route first.
- Every fix was played through as a regular (non-operator) player, pressing the buttons on screen, solo and in a crew of two:
  - Plan → tier → tries, the fee and the trip down.
  - Skip this puzzle.
  - The end-of-heist screens: the leader's, a member's, and "Another job?".
  - The lounge door home.

### The Wraithfire Heart
- **Pearlman fuses one:** a Scorching Heart and an Ethereal Gem in, a Wraithfire Heart out (3 a visit). The first time earns **Burning Blue**, a hidden challenge.
- **Carried:** fire can't touch you, and monsters within 4 blocks catch soul fire.
- **Set down** (sneak + use on a block): **the Wraithfire Hearth**, a stronger Hearthfire.
  - No monster spawns within 64 blocks (the Hearthfire: 48).
  - Monsters within 16 burn blue; Blood Moon horrors within 32 burn hard.
  - Sneak + punch it to take it back.
- **Hand it to Cecil or KillerWatt** for his **Wraithfire Form**: everything his Ethereal Form is, burning blue.
  - **Cecil:** soul-fire bolts (12 to the undead); his charged spell is **Soul Pyre**.
  - **KillerWatt:** every blow sets them alight; his charged attack is **Soul Inferno**.
  - A gem gives the heart back, or sneak + right-click him empty-handed.
- **Give it to Emma:** her **Wraithfire Form** (2.76b, above). Take the heart back from her menu.

### Pearlman's Golden Statue - and Pearlman, off the clock
- **Collect all nine gems from Pearlman out in the world.** The vault's gems don't count, nor any bought in the heist lobby. Each new one is ticked off in chat with the ones still to find. (Gems bought before 2.76 aren't counted - buy each kind once more.)
- **All nine:** **Gold Standard** (a hidden challenge), **Pearlman's Golden Statue** and his **Business Card**.
- **The statue:** sneak + use to set it up. Within 32 blocks, villagers trade at about half price (Hero of the Village IV). The Black Market's own traders don't play along.
- **Pearlman, the follower** (his card calls him): he can't be hurt and never faints. While he's close:
  - villagers trade cheaper;
  - you have Luck;
  - you swim like a penguin;
  - each villager trade has a 1-in-5 chance of an emerald back.
  - He sits when told and chats now and then (the chatter switch hushes him). Not in the vault.
- **Lost the statue or the card?** Trade with Pearlman once and he replaces it.

### More vaults in the boss dungeons
- **A stash vault beside every trial spawner.** Each spawner's Vault Key opens the stash next to it: once per player, like every vault, and a dungeon reset opens them again. The spoils vault at the end is still the big one.
- **Older dungeons get theirs** the first time someone comes near.

### Also
- **Invisibility hides only Black Market gear now.** Vanilla armour still shows, as it does in vanilla; it's an edge the Black Market's pieces have.
- **Calling Democratus no longer sends Leo home** (and the other way round). They shared a call ticket.


## New in 2.75: five new records, the Lantern wakes, KillerWatt sits, true invisibility, graveyards in the land - and one Ledger

### One Ledger: the Heist Plans are part of it now
- **The Fixer's Ledger plans heists.** Open it: **Plan a Heist** heads the Office (pick a tier - or the Endless Vault or the Pit - and your tries; your party within 24 blocks comes along). The Armory, the Gutter Bank, the lockers, the lounge, the trophies and Bond Sigils are on the same page. One item to carry, and it's kept through the coat check.
- **Plan from the Fixer's Lounge too.** A heist planned there starts there and brings you back to the lounge afterwards (its door still takes you home).
- **Old Heist Plans** turn into a Ledger by themselves (or just vanish, if you already have one). The Fence sells the Ledger now; Goldtooth still does too.

### Fixed: menus going dead after "Go to the Lounge"
In 2.74, after anyone on the server clicked GO TO THE LOUNGE, every menu stopped answering - the bank, the armory, the Office, the heist plans - and the lounge button itself did nothing after a won heist. (The lounge's buttons were checked against the *previous* click.) Every menu button is read first now, and the build checks it stays that way.

### Five new records
Each plays in any jukebox; collect all six (with the Blood Moon's) for **Crate Digger**.
- **The Big Score** - in a won heist's haul, now and then (4%).
- **Invasion** - the Overseer drops it half the time; other Vorn now and then, on invasion nights.
- **Lucky Night** - on Lucky Nights: Jackpot monsters (1 in 10), Lucky Primes (1 in 4), Lucky mobs now and then.
- **The Black Market** - Old Barnaby sells it: 6 Tokens.
- **The Hollow** - always in the Hollow Throne's hidden cache; sometimes in the islet chests.

### The Hollow, for everyone
The first time each player walks up to a dungeon's hidden cache, it's full for them (unless their share is still in it). After that, the old rules (a Blood Moon or a quiet day refills it). Wilfrey's Locket and the victor's vaults were already per player.

### The Arachno-Lantern wakes up
It lies dormant as a plain pumpkin until you come close. Then it shudders, catches fire, bursts its legs out, rises, roars, and throws a ring of fire round itself - and the ground shakes under every step it takes.

### Followers
- **Democratus** is bigger (to stand with Emma and Leo); he sits and kneels without sinking into the ground. **His duel:** beating him no longer says *you* were defeated, the prize is paid, and his body goes. His menu offers Call/Send.
- **KillerWatt sits:** right-click him (the Spark still mounts him). **Ethereal riding:** walk, hop and climb like the other forms; a second jump in mid-air takes off, and touching down lands. **Thunder Leap** no longer leaves his arms stuck up (or his right hand's fingers missing).
- **Emma + KillerWatt: Sparks Fly** - the one missing duo: Speed, Haste and Absorption for you; Resistance and charge for him; regeneration for her.
- **Every follower menu** says **Call for <name>** when they're not out (and the button calls them).
- **Followers appear whole** - no more parts growing together - and **faint** before they go (a collapse, dizzy stars, then their own puff).
- **No see-through mounts:** on servers, Emma's and Leo's invisible mounts showed faintly at their feet to their own party. Not any more.
- **Leo's helmet** has no gaps (his head showed through).
- **Cecil's bolts** come from his staff and stop at the foe (they used to be drawn a fixed 13 blocks back from the target - behind him).
- **Gems stay where they were given:** the gem (or the Ethereal Gem) KillerWatt or Cecil carries in the heist lobby is a separate one from his overworld one; each world keeps its own.
- **The Emma Doll** has her face: big teal eyes, brows, blush and a small smile.

### True invisibility
While you have Invisibility - the Phantom Regalia, the Thief's Cowl, Shadowstep, the Phantom kit, a smoke bomb, or a potion - your armour isn't drawn either: helmet, chestplate, leggings, boots, elytra, a pumpkin or a mob head. It comes back the moment the effect ends, exactly as it was (and a piece taken off or dropped meanwhile is put back too). Held items still show.

### Graveyards sit in the land
New graveyards no longer stand on a cliff of their own dirt and stone. The yard blends into the ground around it like a village does, the crypt keeps just a shell of rock, and the first time someone comes near, the land round it is graded - a stepped grassy bank where the yard stands over a drop, the hill cut back in steps where it's dug in. (Graveyards that already exist are left alone.)

### The raid den
- **The Gutter Bank's exchange page:** coins, Medallions and Trophies change both ways (16 coins a Medallion, 8 Medallions a Trophy).
- **The heist's modifiers are announced at BEGIN** (Glass Cannon included), not only on the sheet.
- **Stone and Timber Crates** at the Crate Desk: nine full stacks each, assorted (bricks, deepslate, tuff, granite, blackstone...; every kind of log, nether stems too). 6 and 8 coins.
- **No more stuck puzzles:** the Tinker's Bench (all three versions) and the Apothecary (all three) keep two spare sets of everything they hand out in their barrels, and if any part runs out everywhere - barrels and crew - the Fixer tops them up.
- **Pearlman's Bell** - a rare raid find (5% a won heist, any tier, every raider): ring it and Pearlman waddles over, wherever you are.
- **The Tier V laurel is the Netherite Laurel** (it looked too like the Copper one); old Ember Laurels are renamed by themselves.
- **The Heist Plans' Lounge button** is gone with the plans - the Ledger's Office has it.
- The Big Score record and the 2.74 Skiff parts now go into the haul before it's packed (the Skiff part used to be left behind in the barrel).

### Invasion nights
More Vorn: a spawn roll every second at 1 in 5 (was 1 in 10), up to 8 nearby (was 5), mostly troopers and saucers. **Every Vorn Trooper and Scout Saucer drops 1-2 Red Xenite.** Bioengineered mobs keep dropping green, violet and cyan.

### More fixes
- **Black Market traders** show one name (no doubled plate).
- **Elite and Champion admin functions** (`/function bm:mobs/elite/<mob>`, `.../champion/<mob>` and the other tier families) spawn the mob in front of you; they used to give *you* its strength and resistance.
- **The chatter toggle** works everywhere (overworld too) and is on every follower's own menu.

### For admins
`admin/pearl_bell`, `admin/disc_haul`, `admin/hidden_forget` (forget the hidden caches you've had), `admin/lantern_wake`, `admin/plan_anywhere` / `admin/plan_safe` (were heist_plans_anywhere/safe).

## New in 2.74: knocked out, not knocked back - the Fixer's Lounge, puzzle skips, and a round of fixes

### Knocked out in a heist
- **You come to at the checkpoint.** Every room your crew clears moves your respawn to its exit door. Knocked out, you wake right there - a safe, cleared spot - and walk straight back in. The void sends you to the same place. (Before: the den, then the emerald plate back.)
- **Your pockets stay as they were.** Same slots, same armour, same XP; nothing spills on the floor and there's no fresh kit, so what you used stays used. A try is still lost and the alarm still rises. (Why not just keepInventory? It's one switch for the whole world, so the Overworld would keep it too. This does the same thing inside a heist only.)
- **The kit:** 32 food (was 16) and 4 paperweights (was 3). **Every kit's armour, at every rank, is unbreakable now** (the Offense kit's wasn't).

### The Fixer's Lounge: the den, without a heist
A den of its own in a quiet corner of the vault: Goldtooth, the Recruiter and the Tailor, the Gutter Bank, the Armory, the Raid Crew board, the Crate Desk, the Scrap Box and the copper door to the Locker Hall. Shop, bank, rank up your kits and sort your lockers - no plans, no fee. No loaner racks and no BEGIN; the Fixer's Door takes you back where you came from.
- **From the Fixer's Ledger:** THE FIXER'S LOUNGE in the Office (from safe ground, hold still for 3 seconds - like the Locker Hall).
- **When a heist ends:** the leader's choice and the crew's offer all have GO TO THE LOUNGE. The heist ends as if you'd headed home, and you step into the lounge; its door then takes you home.
- You can't break anything in there (adventure mode while inside). The Locker Hall's adventure mode now sticks as well - it used to flip back each second.

### Skip a puzzle
Stuck? Every puzzle room offers **[Skip this puzzle - costs a try]** in the chat as you walk in, and the Ledger has the same button on a heist. It asks first, then opens the way on as if you'd solved it, for one try. No coins for the pot, no flawless trophy, and never on your last try.

### The Gutter Bank keeps Medallions and Trophies
Deposit them and they stay Medallions and Trophies: your account shows them, and the new MEDALLIONS & TROPHIES page takes them back out (one or all). They still count as 16 and 128 towards anything the bank pays for; spending breaks them into change only as needed (Medallions first). "Take out coins" takes only loose coins.

### Followers
- **Three followers when you raid alone** (was two), so a trio's bonus works in the vault too. In a party: one each, as before.
- **Outfits & Emma's buff from the Ledger** (Raid Crew → Outfits & Emma's buff): every follower's wardrobe, in the vault too, and what Emma focuses on. **Emma remembers her buff** every time she's called.
- **Follower chatter on/off** (same page): Off hushes what they say unprompted - quips, banter, battle cries, weather talk. What they say when you call, send home or change them still shows.
- **Leo stands taller than Emma now** (drawn bigger: about two blocks to her 1.8). A Leo already out grows to match.

### Fixes
- **Guards with the alarm off:** with the Speed Run modifier, running out of time used to ring a full lockdown - alarm to 100, patrols every 15 seconds, even with the alarm switched off, and they kept coming until the vault paid out. Now, with the alarm off, it's just TIME'S UP (the haul shrinks); with it on, patrols stop once the vault is open.
- **Darkness in the den:** Lights Out darkened you from the moment you planned the heist until you went home. It's only out on the heist now - never in the den or the Locker Hall, and not after the payout.
- **Health halved on some raids:** that's the **Glass Cannon** modifier, not the difficulty. It now starts at BEGIN, says so on screen, and lifts once the vault pays out.
- **The boss bar** showed (left over from your last heist) all the way from the den. It shows only within 30 blocks of the guardian now.
- **Block Party** teleported players into the corner wall, or under the floor at the end, and out into the void. It sets you down in the middle now, and if you drop through you step back to the start pad for the next round.
- **No ALARM switch for the Endless Vault or the Pit** - neither has an alarm; it stays off.
- **The Minecart Run's shooting gallery** (Version A) is gone - the cart's speed and the arrows' drift made it near impossible. The junction run and the bridges stay.
- **A failed puzzle's mobs** - a guard, a trap's silverfish, vexes or slimes - go when the room is solved.
- **Loose carpets:** the den's office pile no longer pops its carpet off, and any carpet or moss carpet knocked loose in a room near the crew is swept up.
- **Double names in the den:** Goldtooth, the Recruiter, the Tailor (and Whiskers in the Rats' Rest) show only the short-range nameplate.
- **The Sanctuary's shrines** glow only while someone's in the room, not through every wall. **The temple's stones** (the push-block puzzle) glow for 10 seconds when it's solved, not forever.
- **The Sky Isles:** steadier footing against the breezes' gusts while the guards are out, and fewer breezes (one from Tier III, two at Tier V).
- **Alien heists:** a win has a 5% chance of a **Vorn Skiff part** in your haul.

### For admins
`admin/lounge_rebuild` rebuilds the Fixer's Lounge; `admin/skiff_haul` puts a Skiff part in the haul barrel (testing).

## New in 2.73: a boss's minions fall with it, and the tier finds are all their own

### When a raid boss falls, its minions fall with it
- **The vault's guardian:** this covers every tier's and every night's guardian, the Lucky Raid's, and the Pit's champions. The moment one goes down, every guard of that heist within 48 blocks of where it fell goes down too, with a puff of smoke. So do the vexes, split slimes and silverfish their magic left behind.
- **No loot from them:** the minions drop nothing. The boss's own hoard is the prize.
- **The crew is told:** *"Their master has fallen - and every minion falls with it."*
- **The Gutter Gentry:** when The Count falls, his Bloblings pop with him.

### Eleven tier finds replaced
2.72 promised that no two rewards would overlap, but eleven of the fifteen tier finds did the same job as, or looked too much like, something already in the pack.

| Replaced | Why | Now |
|---|---|---|
| Lodestone Purse | same as the Rat King's Signet | Merchant's Bell |
| Copper Wake | same as the trail boots | Wind-Up Songbird |
| Cat Burglar's Sash | same as the Whisperstep Boots | Smuggler's Veil |
| Moth Lantern | too close to the Glimmer and Ashen charms | Firefly Jar |
| Drowned Miner's Lamp | same as the Tidecaller set | Duelist's Ribbon |
| Gilded Shadow | same as the Rat King wings' gold dust | Honeycomb Brooch |
| Hearth Flask | same as the Golden Cheese Wheel | Fizzle Stone |
| Anchor Stone | same as the Cobalt Shield | Navigator's Astrolabe |
| Diver's Pearl | same as the Tidecaller set's bubbles | Trial Key Fob |
| Mole's Whisker | same as Haste and the Architect set | Fletcher's Charm |
| Ember Wings | same as the wing charms | Gale Locket |

The full list is in the 2.72 section below.

## New in 2.72: five new rooms, curses, forks, traps, new heist gear, Masterworks, the Codex and every tier's own finds

### Five new rooms, three ways each
The version is drawn when the room is laid; `admin/variant_a`, `_b` and `_c` force it.

| Room | A | B | C |
|---|---|---|---|
| **The Library** (puzzle) — a wall of 36 books; right-click to pull one | **The Catalogue**: the card on the desk names two to four books (more at higher tiers). | **The Acrostic**: a riddle on the desk; each book has a letter. Pull the books that spell the answer, in order. | **The Sum**: twelve numbered books. Pull three, one from each of three shelves, that add up to the desk's number (there is exactly one way). |
| **The Pipes** (puzzle) — a 5×5 grid; water enters in the west and must leave in the east | **Turn**: each click turns a piece a quarter round. | **Swap**: pieces don't turn; click two to swap them. | **Gauges**: turn them, and the water must pass through both gold gauges. |
| **The Apothecary** (puzzle, Tier II+) — brewing stands, bottles, blaze powder and a shelf of ingredients, some of them decoys | **The Order**: the Fixer names the potion. | **The Riddle**: he describes what it does. | **The Tincture**: he names it with modifiers (longer, stronger, splash, or turned). |
| **The Grapple** (puzzle, Tier II+) — the Fixer lends a grappling hook that bites only the lamps; fall into the hay and you're back at the start | **The Chasm**: islands, a lamp over each, and only two or three hooks to get across. | **The Swinging Lamps**: hook each lamp as it swings over its island. | **The Bells**: ring four bells with the hook in the mural's order, and the bridge comes out. |
| **The Minecart Run** (event) — carts over a pit; get in at the station | **The Rail Shooter**: hit 5 + tier targets in one ride (a bow is lent). | **The Switch Yard**: set three sets of points with the station levers so the track reaches the gold station. | **The Drawbridges**: a button beside the rails closes each of three gaps for two seconds. |

A wrong move rings the alarm.

### Room curses
Now and then a room is **cursed**; a purple banner over the door says how. The chance is 9% of rooms at Tier I, up to 21% at Tier V. Beat a cursed room and the pot takes a few extra coins. A curse only lands where it's fair:

| Curse | What it does | Where |
|---|---|---|
| **Fog** | darkness creeps in | any room |
| **Frost** | the cold slows you | not rooms you cross by jumping |
| **Leaden** | nobody can jump | only puzzle rooms with nothing to jump |
| **Fragile** | your armour counts for half | fights |
| **Phantoms** | the guards are invisible (watch for the mould at their feet) | fights |
| **Frenzy** | the guards are quicker and hit harder | fights |
| **Unsteady** | every few seconds the floor lurches and you float up for a moment | fights on solid ground (never the Sky Isles) |

### Forks in the road
About one heist in three, room 2 or 3 is **The Fork**: a wall across the room with two barred doors. The whole crew stands on one pad for two seconds to choose:
- **The skull door (the dark pad)**: the next room becomes **Prime** if it's a fight, and **cursed**. Beat it and the pot gets a big cut.
- **The plain door (the pale pad)**: the next room stays as it is.

If the crew is split across the pads, neither door opens.

### Corridor traps
Some passages between rooms are trapped: 20% at Tier I, up to 40% at Tier V. The passage out of the den is never trapped.
- **Flame jets** roar up on a beat. Watch for the smoke first.
- **Spikes** spring from the floor. Listen for the rumble.
- **Arrow slits** fire across the passage a moment after you step in. Listen for the click.

### New heist gear (from Goldtooth)
- **Smelling Salts** (24 coins): hold them in either hand. When a blow would knock you out, a whiff brings you round instead, so **no try is lost**. One use. They don't keep outside the vault.
  *How it works:* the salts use the game's own death protection, the same thing a Totem of Undying does, so the knock-out never happens and nothing that counts tries had to change. The one fall the game can't catch is the Sky Isles' void, so that fall checks for the salts itself and puts you back at the door.
- **Thief's Hourglass** (16 coins): use it in a timed room while the clock runs (the Shooting Gallery, the Button Dash or the Minecart Run) for 20 seconds more. Once per room.
- **Alarm Jammer** (20 coins): for 30 seconds nothing raises the alarm, and the alarm bar turns blue. Only one can run at a time.

### Masterworks
Win a Tier IV or V heist with a kit, and that kit's own weapon becomes a **Masterwork**. From then on the Armory hands it out with a gold name and something extra:

| Kit | Masterwork | Extra |
|---|---|---|
| Tank | Kokiri Sword | +2 Sharpness, Knockback; +4 armour and +2 toughness while held |
| Offense | Captain's Cutlass | +2 Sharpness, Fire Aspect; faster on your feet and with your blade |
| Ranged | Fairy Bow | +2 Power, Flame, Punch; faster on your feet |
| Support | Staff of Sparks | crewmates within 8 blocks take a fifth less harm while you hold it; +4 health |

### The Codex
The Ledger's Office has a new page, **The Codex**. It records every room you've walked into, every curse you've lifted, every rare find and every Masterwork you've earned. Filling a section pays once:

| Section | Reward for filling it |
|---|---|
| Rooms of the Vault | 4 Black Market Tokens |
| Events and Secrets | 4 Black Market Tokens |
| Curses Lifted | a Black Market Medallion |
| Rare Finds | a Black Market Trophy |
| Masterworks | a Black Market Medallion |

### Every tier's own finds
A won heist's rare, legendary and mythical finds now come half the time from the tier's own three, and half the time from the global Forgeheart, Alibi and Press. None of the fifteen does what another item in the pack already does (the 2.73 changes made sure of it).
- **Rare** finds are handy charms for your off hand.
- **Legendary** finds give you a look nothing else gives.
- **Mythical** finds are something special.

| Tier | Rare (off hand) | Legendary (off hand) | Mythical |
|---|---|---|---|
| I | **Mudlark's Charm**: mud, soul sand, honey and snow don't slow you | **Wind-Up Songbird**: music notes dance about your head | **Merchant's Bell**: ring it and every village trader within 10 blocks restocks (once a day; never the market's own traders) |
| II | **Smuggler's Veil**: you vanish from other players' locator bars | **Firefly Jar**: fireflies drift and blink about you | **Tinker's Thimble** (carried): what you wear and hold slowly mends |
| III | **Duelist's Ribbon**: your sword's sweep strikes as hard as the blow | **Honeycomb Brooch**: honey drips from your shoulders | **Fizzle Stone** (carried): creepers within 12 blocks fizzle out harmlessly |
| IV | **Navigator's Astrolabe**: your coordinates, the direction you face and the time of day, above your hotbar | **Trial Key Fob**: streams of light spiral in towards you | **Wayfarer's Lodestar**: sneak and use it to mark a spot; use it again to return there (same world, every 5 minutes) |
| V | **Fletcher's Charm**: your arrows fly half again as fast, and hit harder | **Gale Locket**: little gusts whirl about your feet | **Phoenix Plume** (in either hand): saves you from death, then smoulders for 10 minutes before it can again |

### For admins
- Curses: `admin/curse_always`, `admin/curse_never`, `admin/curse_chance`, or force one curse with `admin/curse_fog`, `_frost`, `_leaden`, `_fragile`, `_phantoms`, `_frenzy` or `_unsteady`.
- Forks and traps: `admin/fork_always`, `admin/fork_never`, `admin/fork_chance`, `admin/traps_always`, `admin/traps_never` and `admin/traps_chance`.
- `admin/room_minecart` puts the Minecart Run in the next heist.
- `admin/masterworks_all` and `admin/masterworks_reset`; `admin/codex_fill` and `admin/codex_reset`; `admin/tier_finds` gives every new find and the three supplies.

## New in 2.71: three ways through the newer puzzles

The four puzzle rooms added in 2.69 now come in three versions too, each solved a different way. The version is drawn when the room is laid, and `admin/variant_a`, `_b` and `_c` force it.

| Room | B | C |
|---|---|---|
| **The Spire** | **The Ladder Spire**: three posts with ladders up their sides. Jump for each ladder, climb it, and leap across to the next post. The second post is a checkpoint. | **The Switch Spire**: red and blue blocks, and only one colour is solid at a time (the other shows as glass). A button on each gold switch post swaps the colours, so a swap at the wrong moment drops whoever is standing on the other colour. The middle post is a checkpoint. |
| **The Tinker's Bench** | **The Riddle**: the Fixer won't say what he wants, only a riddle ("Two blades, no handle..."). You get the parts for three things; make the one he means. Hand in a wrong one and he keeps it and the alarm rings. | **The Herald's Banner**: copy the banner on the wall at the looms, with the same colours and shapes laid on in the same order. The layers always overlap, so the order can be seen. A wrong banner rings the alarm, and you get a fresh one. |
| **The Mason's Plan** | **The Mosaic**: a 4×4 lodestone grid with a few wool blocks already set. Fill the rest so every row and every column has one of each colour. Each puzzle has exactly one answer. | **The Picture**: a 5×5 grid with a clue beside every row and column giving its runs of blocks, in order. Lay the black blocks to draw the one picture that fits. |
| **The Dig** | **The Minefield**: TNT is hidden in a field of packed mud. Every cell you dig shows how many of the eight around it hide TNT. Dig a way across; setting one off rings the alarm and leaves the charge blocking the way. Every field can be crossed by reasoning alone, without guessing. | **The Sculptor**: carve a 3×3×3 block of calcite until it matches the little model on its plinth (the gold corners line up). RESET puts the block back and rings the alarm. |

## New in 2.70: throne rooms and Prime fights

### Throne rooms
Now and then a heist turns up a king's hoard with nobody guarding it. A throne room is one of rooms 2–4, and at most one appears per heist. Open the **Royal Coffer** in front of the throne to put a king's share in every raider's haul and coins in the pot; the way on then opens.

| Throne | Chance per heist | Each raider's share |
|---|---|---|
| **The Gold Throne** | 1 in 50 | 8–16 gold ingots, 1–3 gold blocks, golden apples, a 1-in-10 enchanted golden apple |
| **The Diamond Throne** | 1 in 100 | 4–10 diamonds, 4–8 emeralds, golden apples, sometimes a diamond block |
| **The Netherite Throne** | 1 in 150 | a netherite ingot, 2–4 netherite scrap, 4–8 diamonds, a 50% chance of an upgrade template |

### Prime fights
About one fight room in eight (Counting House, ambush, pit or Sky Isles) is **PRIME**, marked by a red banner over the door. Every guard inside is stronger:
- +60% health, and spawns at full health
- +50% damage
- faster, with extra armour and knockback resistance
- "Prime" added to its name

Beat a Prime room and the pot gets extra coins, and every raider's haul gets a find from a better table.

### For admins
- `admin/throne_gold`, `admin/throne_diamond` and `admin/throne_netherite` put that throne room in the next heist (once).
- `admin/prime_always`, `admin/prime_never` and `admin/prime_chance` control Prime fights.

## New in 2.69: three ways through every puzzle, a fight over the void, a harder climb, rooms you build, craft and dig, and three new games

### Every puzzle room now comes in three variants
Each puzzle room is drawn as one of three variants when the heist is laid. Each variant is solved a different way; none is just the old puzzle with new paint. Every puzzle is worked out when the pack is built and checked to have exactly one answer.

| Room | A (as before) | B | C |
|---|---|---|---|
| The Combination Room | the ledger's gold and coal, read in the mirror | **The Weighed Ledger**: each lever carries a number (1, 2, 4, 8, 16, shuffled); pull the ones that add up to the ledger's sum | **The Logic Ledger**: three to five clues ("Levers II and IV are set differently") pin down the one setting that fits |
| The Weighing Room | every golden scale at once | **The Order of the Scales**: scales marked crown, key, coin and skull, and a riddle gives the order. Step on them one at a time. Only feet count, and the scales give no answer until all four are down | **The Baton Run**: carry the Relay Baton to the scale that lights up before its light runs out, 5–7 in a row. There's one baton, so camping doesn't help |
| The Gauntlet | the sweeping laser planes | **The Low and the High**: the beams never go out. Jump the red ankle beams; sneak under the violet head-height ones | **The Mirror Gauntlet**: turn the glass mirrors (right-click) until the laser hits the gold target. Exactly one setting works, and it bends the beam four times or more |
| The Tile Floor | the hidden path and the peek button | **The Colour Trail**: follow the colours in the sign's order; only one trail reaches the far side | **The Counted Floor**: numbers along the edges give the safe tiles in each row and column |
| The Dial Lock | the blueprint's arrows | **The Numbered Dials**: three or four sums ("Left + middle = 9", "Right is odd") fix the setting | **The Geared Dials**: the blueprint's arrows, but the dials turn each other. Work out the turns |
| The Three Coffers | the riddle of places | **The Lying Coffers**: each coffer says where the honest one is, and exactly one of them tells the truth | **The Shell Game**: the gold goes into one of four plain chests and they shuffle. Open the right one; a wrong one lets a Mimic out and they shuffle again |
| The Signal Lamps | repeat the sequence | **Backwards**: last flash first | **The Cipher**: the wall says what each colour really means; press what the flashes mean |
| The Lamp Floor | each button flips its lamp and the four beside it | each button flips its lamp and the four at its corners | each button flips its lamp and its whole row and column |
| The Tumbler Lock | catch the light on the gold gate | **The Wandering Gate**: the gate is the lamp marked green, and the mark moves after every hit | **The Blind Tumbler**: you see the light run once, then only hear it tick in the dark. Count your way to the gate |
| The Bell Tower | the broad spiral steps | **The South Stair**: single posts, longer jumps | **The Falling Stair**: the steps give way a moment after you land |
| The Crumbling Rafters | beams that fall once stood on | **The Blinking Beams**: beams wink out and back in a travelling wave | **The Ghost Beams**: an invisible winding path that shimmers only when you're right beside it |

### New rooms
- **The Sky Isles** (a fight room, Tiers II–V): islands joined by one-block bridges over a drop, with two waves of guards.
  - Knock a guard off the edge and it's gone.
  - From Tier III the drop is the void: falling in knocks you out and costs a try, and breezes join the second wave to blow you off.
  - On Tier II there's hay at the bottom, and a fall just sends you back to the start.
- **The Spire** (Tiers III–V): single blocks spiral up a tall pillar, with long jumps, one block up at a time. There's a gold **checkpoint** halfway: touch it, and a fall brings you back there instead of to the bottom.
- **The Tinker's Bench** (crafting): the Fixer wants something made (a compass, clock, lantern, bow, crossbow, spyglass, hopper, piston, observer or dispenser).
  - You get the parts, plus a few you don't need.
  - Craft it at the benches and hand it in at his hatch. Higher tiers need a part made first.
  - Leftovers go back to the Fixer.
- **The Mason's Plan** (building, Tiers I–IV): lay coloured blocks on the lodestone grid to match the plan by the door.
  - The blocks can only be placed on lodestone.
  - From Tier III the plan is drawn rotated: line up its gold corner with the grid's.
  - RESET clears the grid.
- **The Dig** (mining): a deepslate wall threaded with mud-brick veins. The Fixer's pick only breaks the mud. Most veins dead-end; one goes all the way through.

### Three new games (events)
- **Block Party**: a colour is called; get onto it before the rest of the floor drops away. There are 8–10 rounds and each is quicker than the last. Every round someone survives earns a coin, and surviving most of them wins the prize.
- **Red Light, Green Light**: run while the watcher looks away; freeze when it turns. Anyone it sees moving goes back to the line.
- **Memory Match**: sixteen face-down cards. Find the eight pairs before your misses run out.

### No shortcuts
- **Tile floors:** they now judge the tile you're standing over, not just its middle, so creeping along the seams between tiles drops you like any other false step.
- **Rooms crossed on foot:** in the tiles, rafters, gauntlet, bell tower and spire, the Fixer holds your wind charges and ender pearls until you're through. They come back the moment you leave the room. Flying higher than a jump over a tile floor, the rafters or the gauntlet sends you back to the start.

### Your secondary
A Ranged raider already carries a bow, so if they pick the Crossbow secondary they get a battle axe instead.

### For admins
- `admin/variant_a`, `_b`, `_c` and `_random` force the variant of every puzzle room laid from then on.
- `admin/rooms_only_<kind>` lays only that kind of room (no events) until you run `admin/rooms_any`.
- `admin/room_party`, `admin/room_redlight` and `admin/room_memory` force the next event room.

### Fixed
- **The Baton Run:** the last catch could mark the room beaten without opening its door.
- **Long heists:** the rooms are now set up a tick after the heist is laid out, in their own batch of commands. On a busy server a long heist could run out of its command budget part-way, leaving the last rooms unprepared and the vault without its guardian.
- **Cleaning up a vault:** clearing a finished heist now reaches all the way up, so a stack of tall rooms can no longer leave stray room markers above the old height limit.

## New in 2.68: a win pays in money, the Crate Desk and tip-offs, a laurel for every tier, three new finds, and the vault's loose ends

### A win pays in money now
A won heist no longer buries you in ingots, building supplies and heist gear. It pays:
- **Black Market Tokens:** your fee back, with a chance of a few more (as before).
- **Gutter Coins:** every share is coins now (2-3 a share at Tier I, 3-4 at II, 4-6 at III, 5-8 at IV, 7-10 at Tier V), plus the pot and the Fixer's cash.
- **Spoils and Captain's Insignia,** straight into your Gutter Bank (as before).
- **The metal Gutter Trophies** you earn, **BM Medallions** and the rare **BM Trophy** (the Fixer's prize, as before).
- **A Shifting Core:** 1 in 100 now, at every tier.
- **The night's own currency,** more at the higher tiers (3-6 at Tier I up to 7-14 at Tier V):

  | Heist | Pays | ...and an 8% chance of |
  |---|---|---|
  | Blood Moon | Blood Moon Crystals | the Crimson Ledger |
  | Lucky Night, or any Lucky Raid | Lucky Tokens (and a few coins) | the Gambler's Coin |
  | Alien | Green Xenite | the Vorn Cracking Rig |

Gone from the haul: vanilla ingots and gems, the stack of building supplies and food, Netherite Scrap, the Fence's curios, and the heist gear Goldtooth sells anyway. **The haul lectern's three kinds of haul are retired**; every haul pays this way, and the lectern is now the Crate Desk (below).

**The vault's own gear is rarer, and worth more:** one roll per raider per win. That's 6% at Tier I, then 7%, 8%, 9% and 10% at Tier V, for a piece of that tier's raid-only gear:

| Tier | Raid-only gear |
|---|---|
| I | the Heister's Shiv |
| II | the Heister's Shiv or the Vault Breaker |
| III | the Vault Breaker or the Coinslinger |
| IV | the Coinslinger or the Gutter Cutlass |
| V | the Gutter Cutlass or the Treasurer's Scepter |

Hidden vaults, the Gutter Gentry and the rare guards keep their own treasures.

### Three new finds
Every raider rolls for each of these on every win, at any tier:
- **Forgeheart** (rare, 5%): carry it anywhere in your inventory and the raw iron, gold and copper in your pack smelt themselves every few seconds. About one in five comes out as an extra ingot, raw ore blocks become metal blocks, and you get the furnace's experience.
- **The Alibi** (legendary, 3%): use it to snap back to where you stood five seconds ago. Any harm taken in those seconds is mended, any fire goes out, and you're unseen for a moment. It works once a minute and won't cross between worlds.
- **The Counterfeiter's Press** (mythical, 1%): use it on a floor to set it down. It prints one Black Market Token every in-game day for whoever set it there, with up to seven waiting; right-click it to collect. One press per player. Sneak + punch to pick it up (it pays out what's waiting first).

Each does something nothing else in the pack does: smelting on the go, a five-second rewind, and a steady Token income. All three work anywhere in the Overworld, Nether and End, and none can be carried into a heist (the coat check keeps them).

### The Crate Desk
The den's old haul lectern, and **The Crate Desk** button in the Ledger's Office. It's paid from your Gutter Bank first, then your pockets (a Gutter Medallion counts as 16 coins and a Trophy as 128; the change goes into your bank).

| | Price | What's in it |
|---|---|---|
| **Raw Materials Crate** | 16 coins | 4-5 stacks: iron, copper, coal, redstone, lapis, quartz, logs, stone, glass, string, leather, obsidian, gunpowder... |
| **Adventurer's Crate** | 32 coins | 2-3: experience bottles, enchanted books, ender pearls, golden apples, blaze rods, golden carrots, rockets... rarely an enchanted golden apple |
| **Mineral Crate** | 48 coins | 3-4: gold, emeralds, iron, gold, lapis and redstone blocks; sometimes diamonds; rarely netherite scrap or ancient debris |
| **Crimson Tip-off** | 64 coins | your next heist is a Blood Moon heist |
| **Vorn Signal** | 64 coins | your next heist is an Alien heist |

- **Crates:** set one down and open it. What's inside is decided only when it's opened, so there's no telling what you'll get. Walk away and anything left folds into your pack, like The Haul; walk away without opening it and the crate comes back as it was.
- **Tip-offs:** use one to call your next heist. It counts the next time you plan a heist yourself, whatever the night and whatever the admin's chance settings. **A Lucky Raid can never be called**; it's the luck of the draw.

### A laurel and an achievement for every tier
- **The first clear of each tier gives its own laurel:** Copper (I), Silver (II), Gilded (III), Pearl (IV) and Netherite (V) (the Ember Laurel until 2.75). That's on top of the Gilded piece and the Raid Banner.
- **Each tier has its own achievement,** from *Into the Gutter* (Tier I) to *Keeper of the Hoard* (Tier V).
- **Hold a laurel in your off hand** for a crown of its light over your head.
- Tiers you cleared before 2.68 count: their laurels and achievements arrive the next time you're on.

### The vault's loose ends
- **Leave from anywhere:** on a heist, the Fixer's Ledger opens the Office as usual, with **Leave the heist** at the bottom. It asks first, then sends you home with your own gear back; the fee and any share stay behind. You don't have to walk back to the den.
- **The vault counts its guests:** the crew's size is checked every second, not just when it walks in.
  - If someone leaves (by the door, the Ledger or a dropped connection), the guards still standing lose the extra health and damage they had for them.
  - If someone joins, the guards gain it.
  - The crew is told either way ("1 in the crew now - the guards ease off"). The tries you started with stay.
- **A dropped connection:**
  - If the whole crew disconnects at once, the vault waits **three minutes** before clearing, so a quick rejoin finds the heist still there. A crew that walks out still frees its vault within 20 seconds.
  - If the leader drops out while the crew waits on their call, the choice passes to the crew straight away. A leader who comes back finds it has moved on.
  - Rejoining also clears a half-finished Ledger trip or exit question.
- **Knocked out:** what you dropped where you fell is held for you (nobody else can pick it up) and comes back to your pockets once you're back on your feet in the den. Lava still takes what it takes.
- **Safe plans:** a heist brings you back to the exact spot you planned from, so they now start a heist only from safe ground. The rules are the same as the Ledger's Locker Hall trip: on the ground, not mounted or in water or lava, not hurt in the last 10 seconds, not in a boss dungeon.
  - A crewmate who isn't on safe ground isn't pulled in, or charged, and is told why. They can join with their own plans once they're safe.
- **A full city:** when all eight vault crews are busy, whoever was turned away is told the moment one frees up.
- **A full Locker Hall:**
  - While fewer than five bays are free, it's **one bay each**: nobody claims a second or third.
  - If every bay is taken and someone with no bay needs one, the Fixer frees one up: a spare (someone's second or third bay), or the bay of someone not seen for 20 in-game days.
  - The freed bay's contents go into its keeper's other bays if they fit. Whatever doesn't fit becomes **Lost & Found** crates (like The Haul), handed to the keeper the next time they step into the Locker Hall.
- **The tile floor:** the pit now runs wall to wall, so nobody can walk round the tiles along the side walls.
- **The Locker Key lives in the gutter:** you're handed one whenever you're in the gutter (the den, the vault, the Locker Hall), and it's taken back the moment you leave.
  - It can't be dropped: a dropped key is gone and a fresh one is back in your pack.
  - It can't be stored: one put in a locker bay or your ender chest is taken out.
  - It isn't kept through a death.
- **Puzzles and fights take turns:** a heist's rooms alternate between a puzzle (or a climb) and a fight: the Counting House, an Ambush or the Pit. Any room can still be an event room now and then.
- **What a room lends, it takes back:** the Shooting Gallery's bow and arrows, the Rat Ball game's snowballs and the Brawl's wind charges are taken from the whole crew the moment the room is beaten.
- **Another job, fresh supplies:** going again from the vault tops your loaned kit back up to 3 paperweights and 16 cooked beef.
- **Loaned weapons and tools never wear out:** every kit weapon, tool and shield is unbreakable.
- **No shield as a secondary:** the Tank already carries one, so the Armory's second choice is now **Slowness potions** (3 splash potions of Slowness II, to pin a crowd down). If you'd picked the shield, you get the potions.
- **Guards stay in their room:** a guard or guardian that wanders out through a door (into a corridor, the water or the room before) is pulled back to the middle of its own room.
- **The den, tidied:**
  - The shop counter is one block high, so Goldtooth, the Recruiter and the Tailor show over it.
  - The Fixer's Door now fills the den's west doorway, which used to open onto the void.
  - The den makes sure there's only one of each shopkeeper; an extra copy, from a heist that was never swept up, goes.

### For admins
- `/function bm:admin/raid_finds` gives the new items: the crates, the tip-offs, the five laurels, Forgeheart, the Alibi and the Press.
- `/function bm:admin/plan_anywhere` lets heists start from anywhere again (safe ground or not); `/function bm:admin/plan_safe` restores the rule.

### Fixed
- The Ledger's Office (Raid Crew) and Emma's Wardrobe button showed a developer note in their tooltips.
- "You're already in the vault" pointed at the old plates; it points at the Fixer's Door now.
- The knock-out message said your things stayed where you fell.
- **The Blueprint** (the dial lock) listed its arrows in the wrong order: the dials are read left to right as you face them now.
- **A hireling hired before 2.67** (Boomer, say) was on duty for good: their contract had never been filed, so Raid Crew couldn't switch them off. They're filed now, the first time you open the Ledger.
- Display parts stranded deep in the void (left by a follower that fell out of the world) are cleared away; enough of them could stall the server.

## New in 2.67: Democratus, Leo of the shore, after the heist (home or another job), the vault smoothed out (the Fixer's Door, three shopkeepers), follower trios, followers swim, faces that move, the Raid Crew, follower wardrobes, game night in the vault, the Frisbee Shield, the Gutter Gentry, the Arachno-Lantern

### What a heist costs, and what it pays
- **The fee rises with the tier:** 2 Tokens at Tier I, 3 at II, 4 at III, 5 at IV and 6 at Tier V (it still goes into the Lucky Pool). **Every raider pays their own fee,** not just whoever plans the heist: anyone in the party without the Tokens stays behind. The bigger tiers pay more to match: more shares, higher prize caps and the better rooms.
- **Win, and your fee comes back:** every won heist pays each raider at least their fee, with a chance of a few Tokens more that grows with the tier: 1 at Tier I, 1-2 at Tier II, 1-3 at III, 1-4 at IV and 1-5 at Tier V (see the table below).
- **Lucky Raids are rarer and only from Tier III:** one heist in 150 (three in 150 on a Lucky Night), and never at Tiers I or II. **They're harder by default:** the guards and the guardian have half again as much health, the guards hit harder, and the heist rolls one modifier more. **Win one and the pool is split evenly between the crew.** If it doesn't divide evenly, the leader takes the odd Tokens (a pool of 100 between three: 34 for the leader, 33 each for the others). A solo raider takes the lot.
- **The alarm is optional now, and off by default.** Turn it on from the tries page before the heist begins. With it on, mistakes ring it as before (patrols at 50, lockdown at 100), and you earn one more share, or two if you keep it under 50.
- **The Fixer's prize:** Tokens, Medallions and BM Trophies come from one capped roll per player per heist, never from loot tables:

  | Tier | Fee | Tokens back (for sure) | ...and the chance of more | Medallions | BM Trophy |
  |---|---|---|---|---|---|
  | I | 2 | 2 | 15% chance of 1 | none | none |
  | II | 3 | 3 | 20% chance of 1-2 | none | none |
  | III | 4 | 4 | 25% chance of 1-3 | 5% chance of 1 | none |
  | IV | 5 | 5 | 30% chance of 1-4 | 12% chance of 1 | none |
  | V | 6 | 6 | 35% chance of 1-5 | 22% chance of 1-2 | 1.5% chance |

  Fewer tries and a clean run raise the odds of the extra Tokens; a Lucky Raid always pays the most extra for its tier. Every haul (plain, Black Market or gutter) pays your fee back; the extra Tokens, Medallions and Trophies come with the Black Market haul. Daring fewer tries pays by the tier too: a little at Tier I, the full bonus only at Tier V.

### After the heist: home, or another job
- **Win or lose, the leader decides what's next.** A few seconds after the haul is paid out, or once a failed crew is back in the den, the leader (whoever planned the heist; if they've left, whoever's still there) gets a choice:
  - **Back to the Overworld:** the whole crew goes home, just as through the plates.
  - **Start a new raid:** the heist plans open for the leader, right there in the vault. Pick the tier and the tries, and pay your fee. Everyone else is asked to **opt in or out**:
    - **Out:** you go home as usual.
    - **In:** you come along when the leader sets the plan, and pay your own fee. Opt in without even a Tier I fee (2 Tokens) and you go home there and then; if the leader picks a tier you can't pay for, you're left behind and go home.
  - **A leader who can't cover even a Tier I fee** goes home when they press "Start a new raid", and the choice passes to the crew. A leader who picks a tier they can't afford gets the plans back to pick a cheaper one (or go home).
    - **No answer** by the time the plan is set: you go home.
- **Tokens go through the coat check.** You keep your Black Market Tokens on you in the vault, and a new raid's fee comes out of your pocket.
- **Carry on and the Fixer unpacks your haul there and then** (when the leader starts a new raid, or when you opt in). That covers the crate in your pack and any you've set down:
  - **Tokens** stay on you, ready for the next fee.
  - **Gutter Coins**, Gutter Medallions and Gutter Trophies go into your **Gutter Bank** as coins; spoils go in as spoils.
  - **Everything else** goes into your **Locker Hall bays**, then into your pack once they're full (or if you haven't claimed a bay).
  - **Bays and pack both full:** the Fixer scraps what's left for Gutter Coins, into your bank, and warns you. Heist goods fetch their Scrap Box price, Black Market currency its worth in Tokens at 32 coins each, and a few rare vanilla goods a fair price (a diamond 12, netherite scrap 16, a golden apple 6). Anything else fetches a coin a stack. Tokens that don't fit anywhere are banked at 32 coins each, and you can buy them back at the bank.
  - **Go home instead** and the haul comes with you as a crate, as ever.
- **Straight from one heist into the next, you keep your way home and your own spawn** from before the first. Your gear stays at the coat check the whole time (your Tokens stay with you).
- Closed the window by mistake? The same choices are in chat as buttons. If the leader takes the plate home before deciding, the choice passes to whoever's still in the heist.
- **A failed heist no longer rebuilds itself for free.** Another try is a new plan and a new fee, for everyone who comes.
- **Netherite Scrap** is no longer sold for coins. (2.68: it's in the Mineral Crate now.) It was a rare find in a won heist's haul: 3% at Tier I, then 6%, 10%, 15% and 22% at Tier V (+3% if nobody was knocked out).
- **Everything goes into The Haul.** Every reward is packed there. (2.68: no more building supplies in it - they're in the Raw Materials Crate.)
- **Fewer coins, bigger pieces.** The pot pays about a third of what it did and the haul's coins are halved. **Gutter Medallions** (16 coins) and **Gutter Trophies** (128 coins) are new; Goldtooth changes them either way and the bank counts them as coins. **A Token now costs 32 coins** (2 Medallions), at Goldtooth and at the bank. Goldtooth's dearest goods are priced in Medallions.
- **Three kinds of haul** (retired in 2.68 - every haul pays in money now; see above). They were picked at the den's haul lectern or in the Ledger.
  - **Plain:** vanilla goods (iron, gold, diamonds, emeralds, XP bottles, enchanted books, golden apples; ancient debris at the top tiers) and a full load of supplies.
  - **Black Market** (the default): heist gear, the Fence's curios and the Fixer's prize. Only this haul pays Tokens and Medallions.
  - **Gutter:** coins, spoils, Insignia, Medallions from Tier III and heist supplies.
- **The Scrap Box,** in the den and the Locker Hall, buys spare heist gear, curios, vault trophies, sigils and banners for coins.
- **No farming the vault.** Nothing that spawns in the vault drops loot of its own: no shulker shells, blaze rods, skulls or armour.
- Larders in about a third of the rooms (and every Rats' Rest), much more food in Endless Vault kits, and three **paperweights** in every kit to hold a golden scale down.

### New rooms
- **Game night.** Seven rooms after games everyone knows:
  - **The Shooting Gallery** *(timed):* targets pop up on the walls. Hit 6 + the tier (+2 per crewmate) in 30 seconds. Run out of time and it costs a try, then you go again. No bow? The gallery lends one.
  - **The Button Dash** *(timed):* six buttons on six perches. Press them all in time (about 33 seconds at Tier I, 27 at Tier V) or lose a try and go again.
  - **Pipe Plaza:** bonk the ? blocks for coins, stomp the Grumbas (one per jump), grab enough coins and touch the flagpole.
  - **The Block Temple:** push the stone blocks onto the gold switches (hit a block to push it away from you). Easy at Tiers I-II and properly hard at IV-V. Every layout is checked solvable when the pack is built. The button by the door resets it.
  - **The Girder Climb:** a big rat rolls barrels down the girders. Climb the ladders, jump the barrels (a coin each) and reach the gold plate at the top.
  - **The Mead Hall:** raiders, then berserkers, shieldmaidens and axe throwers, then Jarl Ironbeard himself.
  - **The Tall Grass** *(Tiers I-IV):* throw Rat Balls (snowballs) at the critters to catch them. Something wild might jump out of the grass. The Rat Center by the door hands out more balls.
- **Nether, End and Hollow rooms:**
  - **The Blaze Forge** *(Tier II+):* three waves, then the Forge Keeper.
  - **The Void Garden** *(Tier III+):* end islands, floating shulkers and three Eye shrines to wake.
  - **The Hollow Reliquary** *(rare, Tier III+):* a memory puzzle of glowing seals; solve it and each of you gets a Hollow relic.
- **The Sanctuary** *(rare):* a full heal, and a boon from one of three shrines (Strength, Speed or Resistance) once per heist.
- **The Stalker's Ward:** pitch dark, with unkillable creakings hunting you. Pull three levers to get out.
- **Party rooms:** Whack-a-Rat, Rat Says, and two contests for a crew only (Coin Scramble and Bumper Brawl).
- **Double Heists** (1 in 10): twice the rooms, two extra shares and better prize odds. **Alien Heists** (1 in 8): every room in the Vorn's white-and-cyan steel, Vorn troopers on guard, invasion loot.
- **Hidden vaults:** about a third of heists (half at Tier V) hide a secret door to a treasure room with a hoard share each. Only these hoards carry the **Rat King's Signet** (loose items come to you), **Whisperstep Boots** (sneak: unseen and quick) and the **Gilded Grin** (see in the dark).
- **The Gutter Gentry** (behind a hidden door, Tier II+): Batty, Eggbert and the Count, a three-boss fight. They're blocky, with faces taken from the art (Batty's toothy grin, the Count's empty white eyes), and they walk, run, jump and attack with smooth animations. Their hoard holds the Echo Bell, the Yolkshell Helm, Blobsworth's Cane and the Top Hat.
- **The Locker Hall,** off the den or through the Ledger: claim up to three double-chest bays and open them all with one Locker Key. The Ledger's trip brings you back to where you stood, so it only works from safe ground (see below).

### Guards and guardians
- **Twice the guards.** Every tier's roster draws on the whole hostile pool:
  - **Tier I:** Gutter Urchins, Copper Bruisers, Vault Crawlers, Coin Mites, Gutter Goo and Copper Jockeys.
  - **Tier II:** Rimelings, Silver Widows, Ex-Tellers and Iron Brutes.
  - **Tier III:** Gilded Hogs, Gutter Gamblers, Gilt Wisps, Gilded Archers, Molten Coins and Golden Jockeys.
  - **Tier IV:** Abyss Crawlers, Gem Mites, Mirror Thieves, Rime Archers and a little Vault Ravager.
  - **Tier V:** Ash Imps, Reaper Giants, Ravager Riders, Gale Wardens, Hoard Turrets, Void Mites and Twin Embers.
- **Odd ones.** Any guard may turn up **Tiny** (small, quick, frail), **Hulking** (huge, slow, hits hard), **Swift** or, from Tier III, **Ironclad**. Now and then you'll meet a **Blur** (tiny and swift) or a **Juggernaut** (hulking and ironclad).
- **A second guardian for every tier.** Half of all heists meet a different one at the vault:
  - **The Mite Mother** (I) and her brood.
  - **The Widow Queen** (II): she webs you down and calls her spiderlings.
  - **The Golden Jockey** (III): a great hog with the Gambler King riding it.
  - **The Abyssal Ravager** (IV), ridden by the Mirror Mage.
  - **The Ashen Colossus** (V): a wither skeleton three men tall. He stamps the ground and calls Ash Imps.
- **A crew makes it harder:** +35% health and +10% damage per crewmate for guards, captains and champions (+50% health for the guardian), and extra guards for a crew.

### Kits and crew
- **The Ranged kit's Fairy Bow has no Infinity any more,** so the spectral arrows really get shot. You start with 64 arrows and 32 spectral (64 at Fletcher). Every room you enter has a quiver just inside the door for each Ranged raider (theirs alone to pick up), and every room you beat slips them 8 more.
- **Health over heads:** in a heist, every raider's health floats above them, and the heart turns yellow, then red, as they get hurt. It's hidden while they're invisible.

### The Frisbee Shield
A rare find in the vault: shiny guards, loose bricks, champions, the Rat King, or one Shooting Gallery in twenty. It blocks like any shield. **Sneak + use to throw it:** it skips off walls and floors and off monsters, hitting each monster once and then heading for the next one near. After five skips it flies home to the hand it left. If you're gone, it drops where it is and waits. It goes through the coat check with you.

### Democratus, the storm reaper
- **In a thunderstorm, very rarely,** lightning strikes near someone out under the open sky, and where it fell a hooded warrior kneels in vigil: green cloak, mint hair, violet eyes, one fist on the haft of his great electric scythe, stood upright before him, the other forearm across his knee. He keeps his vigil while the storm lasts. **Right-click him** and he gives you his **Storm Seal** and walks with you (achievement *Eye of the Storm*).
- **Taller and broader than Leo,** blocky but less boxy: a stepped hood with a curled peak, a layered beard, ragged cloak strips and a jagged-edged breastplate. **His pupils glow violet in the dark,** like a glow squid.
- **Built like a warrior:** a V-shaped frame of cobbled plates (broad shoulders, a deep plated chest, a narrow waist), heavy pauldrons, thick forearms and gauntlets, and solid armoured legs. He carries the scythe over his left shoulder, the shaft rising past his pauldron and the blade arcing out above his head, clear of his body. Kneeling in his vigil, his left elbow bends forward to grip the planted shaft and his right forearm rests across his knee. His head stays upright on his shoulders whichever way he leans.
- **The storm is his:** out in the rain (under the open sky) he's stronger, with Resistance and harder blows: the sweep 20, his lightning 12, the slam 15. **In a thunderstorm** he's stronger still: Resistance II and Regeneration, the sweep 26, lightning 15, the slam 18, and every blow charges him twice. A line under your hotbar tells you when the weather turns him. The duel goes the same way: challenge him in a thunderstorm at your peril.
- **Slow, devastating blows:** a great sweep of the scythe every 2.5 seconds (16 damage, 8 to anything beside it). He plants his feet for each one. Every blow charges him, and at five comes his **Storm Reap**: he spins the scythe round him, the monsters near are lifted off their feet, lightning comes down on each one, and he slams them into the ground with a thud you feel.
- **Old Rivals, with Cecil:** you hit harder (Strength), Cecil is tougher, and Democratus charges twice as fast, out to outdo him (they glare). **The Storm's Heir, with KillerWatt:** you're quicker (Speed, Jump Boost), KillerWatt is tougher and charges faster, and Democratus regenerates. **With both:** Resistance for you as well. Each pairing has its own banter and hidden achievement.
- **Like the others:** an item frame, right-click him to sit, 5 minutes if he faints, his face moves (smirks, glares, a grimace when he's hurt), Emma's pulses reach him, and a raid contract at the Recruiter.
- **His challenge:** sneak + use the seal for his menu: **Duel him**, his wardrobe, or send him home. Duelling, you get **ten seconds to put some distance between you**, then he fights you for real: 400 health, heavy sweeps, a lunging slash, lightning called down where you stand, and his Storm Reap. **Drop to three hearts** (or fall, or run more than 64 blocks) and you've lost: he simply goes home, to be called again, and **challenged again right away, with no cooldown**. **Bring him to his knee and you win:** the first time, **Democratus' Scythe** is yours (achievement *Reaper's Due*). It's one per player; later wins earn only his respect.
- **His scythe:** heavy and slow (15 damage, a long reach). Every blow arcs lightning to two monsters close by and charges the blade, and at eight charges you unleash a **Storm Reap** of your own.

### Leo, the knight of the shore
- **Seawatch forts:** a small stone fort now and then stands on a beach (sandy, snowy or stony shore), with a watchtower, a signal fire and a blue banner. **Leo** keeps watch inside. The drowned have been coming up the beach at his walls all week.
- **Defend the fort:** talk to him, then right-click him holding a **sword or a trident**. Three waves of drowned in turtle shells come up the beach; the third brings their **Tidecaller**. Leo holds the gate with his trident. If everyone falls back more than 32 blocks the defence is lost and you can try again. Win and he gives you **Leo's Crest** (and the fort's chest is yours; achievement *Hold the Line*).
- **Leo's Crest:** use it to call him or call him back; sneak + use opens his menu (send him home, or his wardrobe). 50 health and good armour; if he faints, the crest rests 5 minutes.
- **He fights with a trident:** a thrust up close (9 damage, with a little sweep), and at range (6-14 blocks) he throws it. It comes back to him (Loyalty), and in a thunderstorm it calls down lightning (Channeling), never within 6 blocks of you.
- **Strong but caring:** drop to 4 hearts with a monster about and he's at your side, on guard. The monsters around you turn on him, and you get Resistance II and some absorption (30 seconds to recover). In a fight with him close by: Resistance I. **While he's with you, you breathe underwater** (no particles, no fuss); in the water with him you swim like he does (Dolphin's Grace).
- **With Celi, Steel and Frost:** you get Strength, he covers her (Resistance), and his thrusts freeze like her spear. **With Emma, the Knight's Vow:** you regenerate, he shields her (Resistance II), and his guard comes back twice as fast. **With both:** Speed as well. Celi bickers, Emma cheers, and he smiles. Each pairing has its own hidden achievement.
- He has his own raid contract at the Recruiter (1 Gutter Trophy and 5 Medallions).
- **Right-click him to sit him down** (or stand him up): he sits on the ground leaning back on one hand, the trident across his knees, breathing, looking out to sea, and now and then standing the trident up beside him like a staff.
- **He can be hung in an item frame** like Cecil, Emma and Celi: put his crest in a frame and he lives by it (right-click the frame: sit / stand; sneak + right-click: in / out).
- He animates: a watchful idle with an eye on the sea, a steady stride, a levelled charge, a salute when he arrives, the thrust, the throw, and on guard.

### Followers swim
- **In deep water every follower swims** instead of standing in it (Wilfrey excepted: he's a plain wither skeleton). They sink to the chest and paddle, and each in their own way:
  - **Emma:** a happy dog-paddle, chin up.
  - **Celi:** her spear held high out of the water (she is *not* getting it wet) and a grudging one-armed paddle.
  - **Leo:** a strong crawl, his trident levelled ahead like a lance.
  - **Democratus:** a heavy one-armed stroke, the scythe held up out of the water in his other fist (he never lets go of it), his cloak floating out behind.
  - **Cecil:** he hates it. His staff is held up out of the water while he paddles furiously, rocking side to side.
  - **KillerWatt:** a four-armed breaststroke, the tendrils stroking a beat behind.
  - **Zib** and **Donado** paddle with their tails as rudders, and the **Frog** does a proper frog kick.
- Wading in the shallows is still walking: the swim starts once their feet leave the bottom.

### Three together: follower trios
With three particular followers at your side at once (within 24 blocks), you get something more than the pairs:

| Trio | Who | For you | For the three |
|---|---|---|---|
| **The Serpent's Bane** | Emma, Leo, Cecil | Regeneration, Resistance, and a shield of Absorption II that comes back every 30 seconds | Strength and Regeneration |
| **The Storm Court** | Cecil, Democratus, KillerWatt | Strength II and Speed | Resistance, and another charge every 4 seconds for their charged attacks |
| **The Princess's Guard** | Emma, Leo, Celi | Health Boost (two more hearts) and Regeneration | Resistance |
| **The Odd Ones** | Emma, Cecil, KillerWatt | Speed II, Jump Boost and Haste | Regeneration, and Emma's charge fills faster |

- A trio's buffs come on top of the pairs' (Old Rivals, the Knight's Vow and the rest still apply).
- Each trio has its own banter every couple of minutes and a hidden achievement the first time it forms.
- No trio in the vault: a heist allows two followers at most.

### Faces that move
- **Emma, Celi, Cecil and Leo blink**, and their expressions change with their mood and with what's going on:
  - **Hurt:** a hit shows on the face for a moment: Emma's and Cecil's > <, Celi's angry squint, Leo's gritted teeth.
  - **Fighting** (a monster within 10 blocks): serious. Emma lowers her lids, Celi bares both fangs, Cecil's slits narrow and Leo sets his jaw.
  - **Low on health** (a third or less): Emma looks sad, with a tear; Celi is furious; Cecil and Leo turn grim.
  - **Calm, each their own way:** Emma blinks often and beams or winks at you now and then. Celi blinks fast, cuts her eyes away (tsk) and huffs. Cecil spends a lot of time half-lidded and deadpan, rolls his eyes and gives you a sly look. Leo blinks slowly, smiles when you're close, and looks worried when *you're* hurt.
  - **Arriving:** Emma beams, Celi tsks, Cecil rolls his eyes, Leo smiles. Emma also beams when her healing lands, and Celi tsks after a kill quip.
  - **Startled:** the moment a monster first comes within 10 blocks, all four look surprised (wide eyes, brows up, a little "o") before their fighting face.
  - **Sleepy:** tell them to sit at night with nothing the matter, and their lids grow heavy.
- **KillerWatt's maw moves too:** it snarls in a fight, clenches when he's hit, gapes open as he strikes or arrives, and now and then, calm, twists into a lopsided smirk. It works in all ten of his forms; the boss snarls at anyone within 20 blocks.
- **Rufus Gnaw, the Mercenary,** no longer glides along like a statue: he bobs and sways as he walks, breathes while he stands, and leans into a fight.
- **Pearlman** follows you with his eyes smoothly instead of turning in a jerk once a second.
- **Emma walks and runs playfully now:** her arms swing out wide from her sides, her hands flare, and each foot steps in front of the other.

### The vault, smoothed out
- **The way out asks first while a heist is on.** Step into the Fixer's Door mid-run and you're asked: leave now (your share stays behind, and the crew carries on) or stay. Before the heist begins, after a win or after a fail, it's instant as ever. Standing in the door asks once; step out and back in to be asked again.
- **The Fixer's Door** replaces the old exit plates. It's an archway in the tier's metal with a swirl you walk into: in the den against the west wall, and in the treasury against the far wall (it starts swirling once the vault opens).
- **Nobody has to wait on the leader.** When a heist ends, the crew get their own card: **Head home now**, or **I'm in if we go again**. Say you're in and you're taken along without being asked again (you pay your own fee then).
- **A leader who hasn't chosen in 75 seconds** passes the choice on to the crew. A solo raider takes as long as they like.
- **Closed the card?** Use the Fixer's Ledger: while the choice is yours it opens again. Its Office button carries on to the Office.
- **One card at the end.** The payout's string of chat lines is one line now ("Heist won! The Haul: 5 Tokens, 23 coins"). The end-of-heist card, the leader's and the crew's, opens with how it went: won (the tier, your shares, Tokens, coins, any Medallions or a BM Trophy) or failed. It comes up three seconds after the payout. The Lucky split, first clears, Shifting Cores and BM Trophies still go to chat.
- **The den, laid out by job:**
  - **The market counter** (south-west): Goldtooth, the Recruiter and the Tailor stand behind it, with nothing behind them.
  - **The office counter** (north wall): the Gutter Bank, the Armory, the haul lectern and a new **Raid Crew board** side by side.
  - **The Lockers** are through a copper door on the north wall (right-click it), well away from the way out.
  - **"Back to the crew"** is a plate you can see, by the far door.
- **Three shopkeepers** instead of one Goldtooth with 101 trades:
  - **Goldtooth** keeps the heist supplies: tools, potions, food, spoils, Bond Sigils, the Ledger and a Token.
  - **The Recruiter** sells the Raid Contracts, the hirelings' contracts and the vault gems.
  - **The Tailor** sells the follower outfits and the display cases from a menu that shows what you own. Pick a follower, then an outfit, and it's in their wardrobe for good. (Holding that outfit already? It tells you to use it instead.) The Tailor takes coins from your Gutter Bank and your pockets (a Gutter Medallion counts as 16, a Trophy as 128), and the change goes into your bank.
  - Goldtooth no longer changes coins; the Gutter Bank does that.
- **The Raid Crew page says where everyone is:** IN THE VAULT, RESTING (with the seconds left), WAITING (crew full), ON THE WAY, ON, OFF or no contract. On a heist it also shows "2/2 with you now".
- **Who comes first** is whoever you switched ON first. Switch one off and on again to send it to the back. The page lists them in that order, then the OFF ones, then the rest. If the crew is over the limit (someone joined your heist), the one last in line goes home.
- **Your Overworld followers wait outside.** A follower you leave behind going into a heist says it "waits outside the vault", and three seconds after you're home again it's called back to you (if it isn't resting and you're under the cap).
- **BEGIN has a ready check.** It starts the heist at once only if everyone has a kit and nobody's at the Lockers. Otherwise it names who isn't ready; press BEGIN again within ten seconds to go anyway (anyone without a kit takes the Offense loaners, as before).
- **The Ledger's Locker Hall trip has rules.** The Office pages still open anywhere, but the trip to the Locker Hall brings you back to the exact spot you left, so it only starts from a safe one:
  - the Overworld, the Nether or the End (not the Hollow, and not the gutter itself);
  - standing on the ground: not falling, flying, climbing, mounted or in water or lava;
  - not hurt in the last 10 seconds (it tells you how long to wait);
  - not inside a boss dungeon.
  - Then **hold still for 3 seconds** (a countdown shows on the action bar). Moving or getting hurt cancels it. Each refusal says why.
  - The den's copper door to the Lockers, before a heist begins, works as before.

### Follower wardrobes
- **An outfit is yours for good:** use a cosmetic once and it's unlocked in that follower's wardrobe (the item is used up).
- **Every follower has a menu:** sneak + use their own item, any time in the Overworld, whether they're out or not. From it you can send them home, or change them into any outfit they own, or back into their own clothes. Locked outfits say where to get them. With Emma out, sneak + use still opens her buff menu, which now has a **Wardrobe** button; Democratus' challenge menu has one too.
- **New at the Tailor** (Goldtooth sold them before 2.67d):
  - **Leo's Tabards:** Crimson Crusader, Royal Purple, Greenwood.
  - **Democratus' Cloaks:** Crimson Reaper, Ashen Shroud, Royal Violet. His hood changes with his cloak, and his face still moves on it.
  - **Cecil's Robes:** Crimson, Midnight, Bone.
  - **KillerWatt's Colours:** Midnight, Bone, Neon.
  - Each set has a rare hidden fourth (Golden Champion, Gilded Storm, Gilded and Golden Thunder) for 128 coins (a Gutter Trophy's worth). The rest cost 64 coins (4 Gutter Medallions).
  - Cecil's robe and KillerWatt's colours are their own look: with a gem in them, the gem's element shows instead, and the outfit comes back when the gem comes out.
- Every follower keeps their cosmetics through a recall, being sent home and called again, a new support role (Emma) and a rebuilt rig.
- **Emma's ethereal form keeps its own armour and wings.** Your outfit choices are for her normal form: when she comes back down she's wearing them again (dress her while she's ethereal and she changes when she lands). The Cozy Sweater now shows her support role's colour too, with a heart pin.

### The Ethereal Gem
- **Goldtooth no longer sells it.** It's a hidden prize again: hold all nine elemental gems and use one, and they rise and circle you and fuse into the **Ethereal Gem** in your hands (or set all nine on display, as before). Achievement: *Nine Made One*.
- **One Ethereal Gem per heist:** the first raider through the door keeps one. Any others (and any brought in later in the same run) are held in your coat-check bag until you leave.

### Followers in the vault: the Raid Crew
- **Raid contracts** at the Recruiter: once signed, Cecil, Emma, Celi, Leo, Democratus, Zib, the Skiff Escorts or KillerWatt can come into the vault. The **Frog** and **Donado** contracts bring a vault hire in his own iron kit; the one you hired at home stays home.
- **The Fixer's Ledger has a Raid Crew page.** Every follower you've signed for, every vault hire and every hireling you've hired is listed, each switched **ON** or **OFF** with a click. On a heist the ones switched on come along by themselves (and come back after a faint once they've recovered); switch one off and they go home. Hirelings are one at a time, as before.
- **Summoning items stay at the coat check:** the ledger is how your crew comes in.
- **Contracts are filed:** a hireling's or vault hire's contract, used once, goes into the ledger and isn't needed after.
- **A party raids light:** one follower each when two or more of you go in, two when you raid alone (a hireling doesn't count). If someone joins mid-heist, the extra follower heads home.
- **Leave the heist, any way at all, and the raid crew goes home there and then.**
- **Raid followers are back sooner:** one who faints in the vault comes back after 45 seconds instead of 5 minutes (a heist can be over quickly). Outside the vault it's still 5 minutes.
- **The followers' wardrobe** at the Tailor: Emma's ribbons and dresses, Celi's and Zib's outfits (the hidden ones for 128 coins). Pearlman's gems are at the Recruiter.
- **Emma's new outfits:** the Flower Top and the Cozy Sweater, each with a high ponytail.

### The vault's own rules
- **The kit is on loan:**
  - Loaned armour is bound to you until the heist is over (Curse of Binding).
  - Loaned weapons and the rest of the kit bounce straight back into your hands if you drop them.
  - Kit gear is pulled back out of lockers, your ender chest, bundles, boxes and The Haul.
  - Only the paperweights and food can be put down.
- **The Locker Hall:** an unclaimed bay is locked; claim it first.
- **Vault gems:** the gems the Recruiter sells belong to the vault and stay in it.
  - They're taken at the door on the way out.
  - They can't be set down as decorations or fused.
  - Hand one to Cecil or KillerWatt and take it back, and you get the vault gem back.
  - When you leave, the element a vault gem gave them fades.
- **The Haul folds up:** set one down, open it, and walk away. Emptied, it simply vanishes; with something still in it, it folds back into your pack. Broken by hand, what's inside spills out, but the barrel itself never ends up in your pockets.

### KillerWatt
- **A better rig:** his head and arms follow his torso, his head no longer tips too far back, and his tendrils are animated. They're shaped like lightning now: hard, angled bends that carry them out around his chest, so they strike in front of him without cutting through it. **The Tendril Lunge:** he coils all four scythes back and drives them at you.
- **He goes out with an explosion of electricity.**
- **He reacts:** the follower roars as he arrives, flinches when he's hurt, swipes his tendrils at a monster in bite reach and spreads his arms when he's in the air. The boss flinches when you land a hit while he's between attacks, and up close he throws a quick right-left jab. The pose of the rider's Thunder Leap now holds all the way to the landing.
- **The follower's charged attacks:** every blow charges him, and at full charge he unleashes his form's attack (riding, the Spark lets it go when you choose). Stormbreaker, Supernova, Maelstrom, Plague Bloom, Tectonic Slam, Avalanche, Tempest, Overgrowth, Absolute Zero and, in his Ethereal Form, Void Requiem.
- **Ethereal KillerWatt:** set down an Ethereal Gem near him mid-fight and he ascends. He heals whole with far more health, hits harder and faster, floats, and throws Void Lances. Beat that form for the **Ethereal Tendrils** (instead of his plain Tendrils; his Spark and hoard as ever), which hit half again as hard and fling you half again as far.

### The Scorching Arachno-Lantern
On a Blood Moon, very rarely, a monster spawning under the open sky becomes the **Arachno-Lantern**: a burning pumpkin the size of a house on eight long legs. It's blocky like the Gutter Gentry: the pumpkin in square tiers with ribs down its sides, its face carved square-cut, square legs and square flames. It glares with red crescent pupils (wide U's, horns up), breathes fire from the corners of its mouth, stomps, lashes you in with its tongue, rains embers and, at half health, shrieks out ember spiderlings and glares fire. It drops the **Scorching Heart**: carry it and fire can't touch you, or set it down as the **Hearthfire** (no monster spawns within 48 blocks, and Blood Moon horrors near it burn).
- **Its legs never pass through each other or the fires.** They come out of the pumpkin's sides now, the front pair highest, so they rise over the fires at the corners of its mouth instead of through them. It walks in a wave, each leg stepping a little after the one behind it, the way a spider does, so neighbouring legs never swing into each other.

### For admins
`/function bm:admin/heist_double`, `heist_alien` and `heist_variants_off` / `heist_variants_never` force the heist variants; `heist_boss_alt` / `heist_boss_std` / `heist_boss_any` pick the guardian; `room_<kind>` (e.g. `room_temple`) lays that event room next; `frisbee` gives the Frisbee Shield. `leo` puts Leo's fort encounter in front of you, `leo_fort` builds a seawatch fort where you stand, `leo_crest` gives his crest, and `faces` runs every follower nearby through each of their expressions. `democratus` puts Democratus' storm vigil in front of you (it needs `/weather thunder`); `demo_seal` and `demo_scythe` give his seal and his scythe. `wardrobe_all` unlocks every follower outfit, `wardrobe_items` gives the new ones, and `contracts_all` signs every raid contract.

### Fixed
- **Emma and Leo keep their heads up while they swim:** their heads tipped back behind their shoulders; now they sit level, chin up, looking ahead.
- **Emma's upper arms no longer sit inside her chest:** her shoulders are a little wider apart, and her hands still meet in front of her.
- **A Rats' Rest is never the first room of a heist** (there's nothing to rest from yet), and **a heist has one rest room at most**: a Rats' Rest or the Sanctuary, never both and never two. (The Endless Vault keeps its own cash-out Rest every fifth room and draws neither.)
- **Celi and Leo count toward the three-follower limit** (they slipped past it); so does Democratus.
- The Gutter Bank and Armory click boxes and signs sat half a block off-centre.
- The Locker Hall no longer sends visitors who aren't in a heist home.
- The Crumbling Rafters' edges are closed.
- **Found by playing every tier through, five times each:**
  - **The Fixer's prize keeps to its caps.** An older, richer table was still in charge: a Token 45% of the time at Tier I, up to 4 Tokens and 2 Medallions at Tier IV. It now pays what the table above says.
  - **The Girder Climb opens its door.** Reaching the gold plate at the top beat the room but left the exit barred. **Pipe Plaza** did the same if you walked into the flagpole instead of hitting it.
  - **The fourth coffer's Mimic** dropped a full Mimic's loot in the vault (Tokens, a Medallion, accessories). Like the other three, it drops nothing now.
  - **A follower can't jam the Block Temple.** A follower or hireling standing where a block was going stopped the push; now it steps back beside you.
  - **Odd guards wear their names.** Tiny, Hulking, Swift, Ironclad, Blur and Juggernaut guards lost the prefix on their name.
  - The server log no longer fills with an error for every item frame in the Combination Room and the Dial Lock.
- **Found by reading the code through:**
  - **Your weapons no longer hit your own followers.** Every weapon and spell that skips "friends" had its own list of who that meant, and the newer followers were missing from most of them. KillerWatt, Zib, raid hirelings and Skiff Escorts were missing from all of them, Celi and Leo from about half, and the Mercenary was listed under the wrong name. Now one list covers everyone, and new followers join it automatically.
  - **The Hex and Keep sequence puzzles:** their two highest buttons played the same note, so the melody to copy was ambiguous. Each button has its own note now.
  - **Zorp sells the Vorn Green paint kit**, so a skiff you repainted can go back to its own colour.
  - About 80 leftover functions from features that were later rewritten are gone, along with a few dead checks.
- A Lucky Raid's pool pays out whichever haul you picked (it's the crew's fees coming back), so a plain or gutter haul can carry those Tokens.

## New in 2.66: the Fixer's Office, metal trophies, Bond Sigils, KillerWatt rides

### The Fixer's Office
Everything the vault owes you, in one set of menus. Open it with **the Fixer's Ledger** (everyone gets one on their first heist; Goldtooth keeps spares for 1 coin), or use the two new stations in the den beside the kit racks: **the Armory** bench and **the Gutter Bank** vault.

- **Spoils.** The vault's guards now carry the materials for your upgrades. About one in three drops its tier's spoil: **Copper Cogs** (Tier I), **Silver Seals** (II), **Gilded Leaves** (III), **Deep Pearls** (IV) or **Hoard Embers** (V). Captains, champions and guardians drop more, for the whole crew, plus **Captain's Insignia**. Like the pot, spoils are only yours if the crew gets out. At the payout they go straight into your bank.
- **The Gutter Bank** keeps your coins and spoils under your name. Deposit everything in one click, take coins (16, 64 or all) or any spoil back out, and **buy Black Market Tokens at 16 coins each**. The Armory and the bank pay from your bank first, then from your pockets.
- **The Armory: permanent kit ranks.** Every loaner kit has six ranks, each leaning further into its job. Clearing a tier unlocks the next rank (Tier I opens rank II, and so on up to Tier V and rank VI). Then pay in coins, that tier's spoil and Insignia:

  | Rank | Coins | Spoil | Insignia |
  |---|---|---|---|
  | II | 32 | 10 Copper Cogs | 0 |
  | III | 64 | 12 Silver Seals | 1 |
  | IV | 112 | 12 Gilded Leaves | 2 |
  | V | 176 | 12 Deep Pearls | 3 |
  | VI | 256 | 12 Hoard Embers | 5 |

  Ranks are yours for good and apply to every kit you take.
  - **Tank:** Reinforced (Juggernaut II, +12 health) · Spiked Guard (attackers take damage back while you sneak; Horn every 24 s) · Bastion (Juggernaut III; the Horn shields the crew) · Last Stand (+16 health; once a heist, at 4 hearts, Resistance IV and Absorption IV) · Colossus (no knockback; the Horn hurls guards back).
  - **Offense:** Keen Edge (Shadowstep II; Bloodrush heals more) · Executioner (+5 damage to foes under a third of their health; Charm every 14 s) · Ambush (Shadowstep III; the blink strikes for 8) · Bloodlust (Strength II; every fourth hit is a sure critical) · Phantom (unseen after the blink, and your next hit deals +10).
  - **Ranged:** Fletcher (64 spectral arrows plus 8 arrows of Harming) · Wide Volley (7 arrows, every 10 s) · Searing Shots (Flame on the Fairy Bow) · Hawkeye (Speed II; bow hits heal you) · Storm of Arrows (volley arrows hit twice as hard and pierce two foes).
  - **Support:** Tidewater (Tidecaller II; a wider, stronger aura) · Spring Tide (Ward every 16 s, and it speeds the crew) · Undertow (Tidecaller III; Lifeline catches crewmates) · High Tide (the Ward gives the crew Resistance and Strength; 5 potions) · Tidal Wave (the Ward hurls guards back and heals twice as much).
- **Your secondary and your signature.** Whatever kit you take, add one weapon and one effect of your own. More options open as you clear tiers, and you can change them freely.
  - **Weapons:** a Crossbow, Slowness potions (a Shield before 2.68b), Wind Charges, a Trident, an Iron Spear, Harming potions, a Diamond Spear or a Mace.
  - **Effects:** Fleet-Footed, Iron Skin, Cat's Eyes, Featherfall, Leech, Spring-Heeled, Fortune's Favour, Second Skin or Adrenaline.
- **More for gutter coins at Goldtooth:** a Token for 16, Ender Pearls, Golden Carrots, Golden Apples, and better goods for coins plus spoils (XP bottles, Diamonds, an Enchanted Golden Apple, Netherite Scrap, a Totem of Undying).

### Trophies in six metals
- There are twelve trophy rooms now (the original seven plus the Signal Lamps, Lamp Floor, Tumbler Lock, Bell Tower and Crumbling Rafters), each in six metals:
  - **Copper** for a flawless clear on Tier I, **Iron** on II, **Gold** on III, **Emerald** on IV and **Diamond** on V.
  - **Netherite** needs Tier V with three tries and nobody knocked out all heist.
- **Harder to earn.** A flawless room only *promises* its trophy. You get it at the payout if the crew gets out, and lose it if you're knocked out along the way. You can own one of each room and metal; a duplicate pays 3 coins into your bank instead.
- **3D statues.** Each trophy is a little cup on a plinth bearing the room's emblem, grander metal by metal: handles, a lid, a gem, a star and finally a netherite crown with an ember. Sneak + use to set one down; sneak + punch to pick it up. The old gold trophies now look like the new gold ones.
- **Full shelves.** Completing all twelve rooms in one metal pays BM Trophies, once: copper 1, iron 2, gold 3, emerald 4, diamond 6, netherite 10. The **Trophy Case** page in the Office shows your whole collection.

### Bond Sigils: eight powers, two per heist
- **The sigils:** **Mending** (regeneration), **Fury** (Strength), **Bulwark** (Resistance), **Swiftness** (Speed), **Warding** (no poison, wither, slowness or burning), **Fortune** (+1 coin a guard, and more spoils), **Vigor** (+2 hearts) and **Sight** (night vision; guards glow).
- **How they attune:** when the heist begins, the sigils your crew carries are attuned, off-hands first and then pockets, **two at most**. Their powers apply to the whole crew for that heist. The Office's **Bond Sigils** page shows which are attuned.
- **Where to get them:** Mending still comes free with your first party heist. Goldtooth sells all eight for coins and Insignia, and champions and hidden stashes sometimes drop one. Outside the vault, Mending still mends your party.

### KillerWatt, the follower, grows up
- **Ride him.** Use the Spark beside him to climb onto his back.
  - He goes where you look; walk to stride and jump to hop. He fights while you ride.
  - A wall ahead is no obstacle: he climbs it on his tendrils.
  - **The Spark while riding: Thunder Leap.** He jumps up and forward and slams where he lands.
  - Sneak to get off.
- **New fighting:**
  - **The Tendril Stab:** the scythes drive down and pin a foe, then he lands a right and a left.
  - **The Leap:** he crouches, then comes down on a foe a little way off.
  - **Chain Lightning:** arcs from his hands strike three foes at once.
  - He still slams and calls lightning, and **he climbs walls to follow you**.
- **His element.** Right-click him with one of Pearlman's gems. His hide takes its colours and every blow gets its touch: fire burns, water slows, poison poisons, earth roots, rock weakens, air throws foes up, grass heals him, ice freezes. Electric is his own element. Sneak + right-click him empty-handed to get the gem back.
- **The Ethereal Gem** gives him his **Ethereal Form**: metallic black, iridescent tendrils, glowing seams and jagged spikes. He hits **half again as hard** and **floats**, and **when ridden he flies**: look up to rise, down to sink.

### Fixed
- The vault dimension's silent background music named a sound the game didn't recognise, so a server starting fresh with the pack could refuse to load the world. It's now defined inline, and the checker catches this mistake.

## New in 2.65: the Vault rebuilt, KillerWatt, follower wardrobes

### The Gilded Gutter Vault, rebuilt
The heist is now a proper dungeon run: non-linear, different in every tier, full of surprises, and playable solo.

- **Tries: 3, 5 or 7.** After picking a tier you choose how many knock-outs your crew can take (each crewmate past the first adds one). **Fewer tries pay more:** +4 shares for 3 tries, +2 for 5, and +2 more for a run with no knock-outs (+1 for just one). Run out and **the heist fails**: everyone goes back to the den, everything gathered is lost, and the Fixer draws up a fresh plan.
- **The fee and the Lucky Pool.** The Fixer charges 3 Tokens a head, once per heist (stepping out and back in is free), and every fee goes into the **Lucky Pool**. One heist in twenty (one in seven on a Lucky Night) is a **Lucky Raid**: win it and the crew splits the pool.
- **The pot.** Guards drop nothing now. They pay into the crew's pot (watch the boss bar), as do secrets, rare foes and trophies you've already earned. Everything goes into The Haul at the end, but only if you win.
- **Respawn in the den.** Your spawn point is moved to the den for the heist and restored the moment you leave (your bed, or world spawn). The emerald plate takes you back to the last door you opened.
- **The way through bends:** passages climb and drop, turn left and right, run up a ladder shaft, plunge into a pool and cross a chasm on stepping stones. **Every tier is built in its own stone** and has its own crew of guards, no longer only vindicators: Copper Thugs and crossbowmen at Tier I; Silver archers, strays, enforcers and alchemists at II; drowned divers, bog archers and breezes at IV; wither-skeleton reavers, blazes and conjurers at V. Each tier also has a captain and a guardian of its own (the Copper Foreman, the Silver Marksman, the Drowned Treasurer, the Gutter King).
- **New rooms:** the Signal Lamps (repeat the sequence), the Lamp Floor (light all nine), the Tumbler Lock (time the gate), the Bell Tower climb, the Crumbling Rafters, the Arcane Study ambush and the Champion's Pit (the Gold Ooze, the Bone Duelist, the Vault Ravager, the Illusionist, the Twin Gales, and very rarely **the Rat King**).
- **Random events:** the **Rat Rave** (stand on the DJ's colour when the beat drops), the **Rats' Rest** (a tavern with a peddler; get knocked out after it and you wake there), the **Storm Vault** (pull three levers while dodging lightning), a **Vorn Landing** (smash the saucer's cores) and the **Enchanted Grove** (catch the wisps).
- **Secrets and rarities:** loose bricks (right-click a cracked block) hide coins, rare finds or a **Phantom Thief** who runs off with your pot. Look out for the **Coin Rat** and **shiny guards** (1 in 150). Hidden gear only drops from these: the **Phantom Regalia** (invisible while sneaking, soft falls), the **Gutter Master Key**, the **Lantern of Lost Things** and the **Lucky Rat's Foot**.
- **Kits that fight like their gear:** the Tank's **Bulwark Horn** (shields you and the crew, slows guards), the Offense's **Shadowstep Charm** (blink forward, unseen, Strength; kills give a burst of speed and healing), the Ranged kit's **Volley Quiver** (five arrows; the Fairy Bow pins what it hits) and Support's **Tidal Ward** (heals, shields, cleanses; Lifeline when you fall low).
- **Hirelings** (contracts from the Recruiter, yours for good, but they never leave the vault): Knuckles the brawler, Doc Whiskers the medic, Fingers the pickpocket, Tick-Tock the turret and Boomer the demolitions rat.
- **Two new modes** (after a Tier I clear): **the Endless Vault**, where rooms never end and get harder and richer every four, with a cash-out plate at every fifth room's Rest; and **the Pit**, an arena of waves with a guardian every fifth and a cash-out plate between waves.
- **Music and ambience:** every tier has its own track, plus themes for the guardian, the Rave, the Rest and the Pit, along with room ambience.
- **Goldtooth's new stock:** Healing Draughts, Second Wind (+1 try), a Treasure Map Scrap, the Golden Compass and the Fixer's Lucky Purse.

### Fixed
- **Respawning in the vault** puts you in the den, not back at world spawn.
- The **dial room** has a button again, and the **clockwork room's signs** no longer overlap.
- The **Gutter Laurel, puzzle trophies and the Bond Sigil** are given once each. After that they pay coins into the pot. **The Bond Sigil** now works with your party: you both regenerate near a party member carrying one.
- **The den** only heals before the heist starts and after it's won, not during the run.

### KillerWatt
- **The Storm Effigy** (since 2.79b, Democratus gives one to whoever beats him in a duel; Cecil no longer sells it): use it outdoors in a **thunderstorm** and KillerWatt crashes down in front of you. It does nothing in clear weather or under a roof.
- **The fight:** a four-and-a-half-block storm brute with smooth animation throughout. He breathes and sways standing, strides as he walks, and winds up before each blow. His attacks:
  - **Thunder Slam:** a shockwave around him.
  - **Tendril Sweep:** a wide scythe circle.
  - **Call Lightning:** sparks gather under you. Move, or the bolt hits.
  - **The Roar** at half health: throws everyone back, summons Static Wisps, and makes him faster from then on, with bolts falling around his slams.
  He gets tougher with each player fighting him, and leaves if nobody's near for a minute.
- **The reward:** his **Tendrils** (no longer sold by Cecil) and **KillerWatt's Spark**, both certain on your first kill and a chance after, plus Medallions, Trophies and Tokens.
- **KillerWatt's Spark** makes him a follower: a three-block KillerWatt who slams monsters that come close and calls lightning onto ones further off. He counts toward your three followers, goes home if you go far or put the Spark away, and rests 5 minutes if he falls.

### Follower wardrobes (Madame Velour)
- **Emma:** five ribbons (Gold, Midnight, Mint, Snow, Crimson) and four dresses (Sundress, Midnight Gown, Sakura, Royal Gown). Her scarf still shows her buff's colour.
- **Celi:** the Aurora, Rosehip and Midnight outfits. **Zib:** the Crimson Guard and Forest Ranger uniforms.
- **Hidden ones** drop only from the vault's rare foes and secrets: Emma's **Phantom Ribbon** and **Starlight Gown**, Celi's **Frostfire** outfit and Zib's **Golden Ace** uniform.
- Use one while they're out to dress them. Items are kept, so you can switch back and forth. Sneak + use returns them to their own clothes. Outfits stay on the next time you call them.

### Prices
2.63's half prices were too cheap. Prices are now **70% of the old list** (Trophies, Blood Crystals, Lucky Tokens), and the Scrap Bin follows. Unchanged: a Diamond is still 2 Tokens at the Fence, Heist Plans 3 Tokens, and Pearlman's gems a Medallion.

## New in 2.64: heist fixes, a tidier haul, fairer kits

### Fixed
- **The guardian no longer vanishes when you're knocked out.** The cleanup for far-away mobs was removing the vault boss while you were briefly away, and the vault then opened as a win. It now ignores everything in the vault; a heist cleans up after itself.
- **Party members come too:** re-planning your party's unfinished heist brings everyone in the party within 24 blocks, not just the leader.
- **No Mimic loot in the vault:** the Three Coffers' Mimics drop nothing, so there's no reward for picking wrong.
- **Buttons you can see:** every heist button is now **pale oak** on the dark stone, with a glowing label above it (BEGIN, TRY THE LEVERS, PEEK). Each room also places its button again as it sets up.
- **The guardian can be knocked back.** Its knockback resistance is gone (the Netherite-armoured guardian keeps a little from its armour).
- **Adventure mode in the vault:** you can't break the vault's blocks. You're back in survival on every way out.
- **Water Walking Boots** no longer launch you into the sky. You float just over the water on Slow Falling, with a gentle lift if you dip in. (They used Levitation 255, which used to mean "no pull" and now means a launch.)
- **Floor display cases** sit on top of the block instead of inside it. Cases placed before this update are lifted out automatically.

### The Haul
Prizes no longer pour into your pockets. At the payout the Fixer hands you **The Haul**: a single barrel holding everything you won. Set it down anywhere and open it. Your Bond Sigil still comes loose so you can keep it on you. A huge tier V haul may fill two crates.

### Loaner kits, rebalanced
| Kit | Armour | Gear | Passive |
|---|---|---|---|
| **Tank** | Juggernaut I, the heaviest (20 armour + toughness) | Hylian Shield, Kokiri Sword, 2 golden apples | +8 health, half knockback |
| **Offense** | Shadowstep I, iron-strong (15), no attack penalty | Captain's Cutlass, 1 golden apple | Strength |
| **Ranged** | Smuggler's set, iron-strong (15) | Fairy Bow, 32 spectral arrows, a backup sword (Sharpness II, Knockback I), 1 golden apple | **Speed**, nearby monsters glow for the crew |
| **Support** | Tidecaller I, iron-strong (15) | Staff of Sparks, Emma's Bloomheart, 3 splash potions of Healing II, 1 golden apple | Crewmates nearby regenerate |

- **Food:** every kit also has 16 steaks.
- **The den heals:** standing in the den gives Regeneration and Saturation.
- **What you can bring in:** your own weapons stay in the coat check (the kits are the heist's gear). Heist tools still come with you: lockpicks, the Clockwork Key, Smoke Bombs, the Cowl, the Monocle, Gutter Coins, the plans and your Bond Sigil (and your Black Market Tokens).

## New in 2.63: half prices, an easier way in and out, ruins underground

### Prices
Everything in the Black Market costs about **half** what it did. That covers prices in Tokens, Medallions, Trophies, Blood Crystals and Lucky Tokens, and the tier upgrades too.

| Example | Before | Now |
|---|---|---|
| Smuggler's Chestplate | 18 Tokens | 9 Tokens |
| Tier II armour upgrade | +10 Medallions | +5 Medallions |
| Tier III upgrade | +5 Trophies | +3 Trophies |
| Pegasus Boots | 4 Medallions | 2 Medallions |
| Cecil's Gem | 4 Trophies | 2 Trophies |
| Shifting Core | 8 Trophies + 16 Blood Crystals | 4 Trophies + 8 Blood Crystals |
| Shifting Armour (a piece) | 6 Trophies + 1 Netherite | a **Shifting Core** + 1 Netherite (like the Shifting arms) |

Other price changes:
- **Diamonds:** the Fence buys a Diamond for **2 Tokens** (it was 4 Diamonds for 1 Token). Old Barnaby sells one back for 4 Tokens.
- **The Fixer's Ledger** (it plans heists - the Heist Plans folded into it in 2.75): 3 Tokens.
- **Pearlman's gems:** 1 Medallion each.
- **What stays the same:** the money-changing rates (9 Tokens = 1 Medallion, 6 Medallions = 1 Trophy) and the Netherite in the Shifting arms.

- **The Scrap Bin** pays half of the **new** prices. For example, a Smuggler's Chestplate (9 Tokens) scraps for 4. Before, some refunds still used the old prices, so you got back more than half. The Fortuna (a Lucky Trophy) now scraps for 1 Trophy instead of a full refund.

The trade audit confirms you still can't buy anything and sell it back for a profit, at a trader or in the Scrap Bin.

### Earning
- **Fishing:** a Token is a rare catch (3%) and a Medallion a very rare one (0.5%), on top of the crates.
- **Heists:** every heist won pays each player **at least 1 Token**, plus a chance at more. Higher tiers pay more, and now and then a Medallion. It's yours to take out of the vault.

### The way in
- **Ladders:** the entrance shaft's ladders now reach the top. The last three were missing.
- **Landing pool:** there's a **pool of water** at the bottom, so you can just jump.
- **The LIFT:** a button **inside the vault door, on the right-hand wall**, with a glowing sign. Press it and you're back on the surface beside the shaft.
- **Existing markets** get all three the next time someone comes near.

### The newcomers' book
Now a short **who sells what**: one line per trader, saying where to find them and what they deal in, plus how to earn. It no longer lists every item. The book in existing markets is replaced automatically.

### Followers
Cecil, Emma, Celi, Zib, Skiff Escorts and framed followers are now welcome **in the market and in the Overworld's dungeons**. They still won't enter the vault (the Gilded Gutter) or the Hollow Throne.

### Emma
- **Mining (new):** her fifth buff gives **Haste II** to everyone near her, or Haste III with harmony or in her Ethereal Form. She wears amber and ochre for it.
- **Menu colours:** each buff's name is now the colour of its outfit, so Defense is pink and Healing is blue.

### Shifting arms (Vinny)
- **Shifting Blade (Smite):** the same five forms, with **Smite V** in place of Sharpness for the undead. The trident form keeps Impaling. Price: Core + 3 Netherite.
- **Shifting Chestplate (No Thorns):** Protection IV, Unbreaking and Mending, without Thorns, for players who don't want the enchantment. It has the same seven looks. The original chestplate is still sold.

### Underground ruins
Small crumbling **rooms, shrines and halls** now turn up in fresh chunks:
- **Overworld:** stone brick or deepslate, deep underground (y −48 to 36).
- **Nether:** blackstone.
- **End:** end stone and purpur, on the outer islands.

Each ruin has a loot chest (halls have a barrel too) with ores, tools, food and enchanted books. There's a good chance of Tokens and a 1-in-5 chance of a **Heartstone**. Rarely there's a Medallion or a Black Market accessory. To find one, use `/locate structure #bm:ruins`.

**Heartstones** are also **three times as common** in vanilla loot chests in every dimension.

### Smaller changes
- **The Minish Cap** moved to **Madame Velour**, next to the Mini and Mega Mushrooms (5 Tokens). It's a size-changer, not a lucky charm, so it didn't belong in the Lucky Den.
- **The Wings of the Golden Rat** now cost 5 Trophies **plus an elytra** to build on.
- **The Grimoire Key** has its own magenta-and-violet look, so it no longer looks like the Black Market key.
- **The Portable Trash Can's** icon fits its inventory slot.

## New in 2.62: creatures on show, the Calling Card, wider crypts

### Display cases: bottled creatures
- **Any item** can go in a display case.
- **A full Smuggler's Jar** shows the creature itself, not the jar. It sits on the cushion, shrunk to fit the case (floor or wall), still as a statue: no AI, can't be hurt, can't be pushed out. Sneak + right-click turns it slowly.
- **Getting it back:** take the jar out empty-handed, or pick the case up, and the creature goes back in its jar unharmed (name, gear and all).

### Cecil
- **Sitting:** right-click anywhere on Cecil to make him sit or follow. Before, only the invisible dog under him could be clicked, so clicking his body did nothing.
- **Gems:** handing him a gem and taking it back (sneak + empty hand) work the same as before, through the same click.
- **Cooking:** with **fire** magic (or his Ethereal Form), right-click him holding raw food and he breathes on it. The whole stack comes out cooked: beef, pork, chicken, mutton, rabbit, cod, salmon, potatoes and kelp.

### Emma
She now wears her **original blue dress** by default (Healing, the buff she's called in with). The rose-and-white dress moved to Defense.

### The Fixer's Calling Card
A raid reward: you get one on your first Tier II clear, and Goldtooth sells more for 40 Gutter Coins. It leaves the vault with you.
- **Using it:** pick a player from the list, then **Go to** them or **Bring** them to you.
- **The other player** gets **[Accept] / [Deny]** in chat, open for 60 seconds.
- **Limits:** any distance, any dimension, but no signal into or out of the vault. Infinite uses, no cooldown.

### The crypt
- **Wider tunnels:** the labyrinth's tunnels are **3 wide** (they were 2), so there's room to sneak past the Warden. It's now a 6×6 maze in the same footprint, with the same altar chamber, entrance and escape shaft.
- **Existing crypts** are rebuilt automatically the first time someone comes near, while nobody is inside and the Warden is asleep. Only the blocks that change are touched.

### Glowing signs
Every sign in the graveyard, the crypt and the market glows now. Signs in existing structures are lit the next time you come by.

### Followers go home cleanly
This applies to Cecil, Emma, Celi, Zib and Skiff Escorts. Each one goes home quietly, with no cooldown, when:
- you get too far away: another dimension, a long teleport, or logging off;
- its summoning item leaves your inventory (into a chest or barrel, dropped) for 3 seconds.

Use the item again to call them back. Each call issues a fresh ticket, so a copy left behind in some far-off chunk dismisses itself when it loads; you never end up with two. (The Frog and Donado are hired companions, not summoned, so like vanilla pets they wait where you left them.)

### Fixes
- **Dockmaster:** only one per market; extras are removed.
- **Pearlman:** his model now disappears with him, however he goes.
- **The Fence:** no longer trades emeralds for Tokens (a raid farm could exploit it).
- **Celi:** her spear no longer clips through her hair and ear while she idles and walks.
- **Crash sites:** the built-in Xenite Altar can be picked up (sneak + punch).

## New in 2.61: display cases, Zib, Skiff Escorts, the vault's coat check

### Glass display cases
The Tailor sells four in the Fixer's Den, for Gutter Coins: **Oak** (3), **Dark Oak** (3), **Quartz** (5) and **Gilded** (8).
- **Placing one:** use it while looking at a floor and it stands there. Use it on a wall and it hangs there, facing out. (Not ceilings or corners.)
- **Using one:** right-click it holding anything and one of the stack goes in. Right-click it empty-handed to take it out. Sneak + right-click and it slowly turns its treasure.
- **Taking it back:** sneak + punch picks the case up. Whatever was inside drops out.

### Zib, the Donadian trooper
The **Donadian Medal** (the reward for defending a mothership) was only a keepsake. Now it calls **Zib**, a teal Donadian in a navy tunic with a ray gun.
- **The medal:** use it to call him, or to call him back. Sneak + use sends him home. Right-click him empty-handed to make him sit or follow.
- **Fighting:** he shoots the nearest monster within 16 blocks for 7 damage. Every fifth shot is overcharged: 12 damage, and the monster is stunned and lit up.
- **Health:** he has 40 health and mends himself out of a fight. If he faints, the medal needs 5 minutes, like the other followers. He counts toward the three-follower limit.
- **Animation:** a jointed rig with idle, walk, run (and both again with the gun raised while a monster is near), aim, recoil, a charging crouch before an overcharged shot, jump and sit.

### Skiff Escorts
Sabotage a Vorn Dreadnought's reactor on an invasion night and everyone nearby gets a **Skiff Escort** beacon.
- **Colours:** there are eight (Crimson, Gilded, Midnight, Abyssal, Rose, Verdant, Pearl, Ember). Each reward is a colour you don't have yet, while any are left. Collect all eight for the **Squadron Leader** advancement.
- **In use:** a little skiff flies at your shoulder and lasers monsters within 16 blocks (5 damage a second). Use the beacon again, or sneak + use, to send it home.
- **It's not the mount:** it can't be ridden, and paint kits don't touch it.
- **Fragile:** it has only 16 health, and archers, blazes, witches and Vorn troopers take shots at it. If it's shot down, it needs 5 minutes of repairs. It isn't a follower, so it doesn't count toward the limit.

### The Gilded Gutter Vault: coat check, loaner kits and contracts
- **Coat check:** going in, the Fixer checks your gear at the door, so nobody can bring in end-game gear. Heist tools stay with you: Smoke Bombs, lockpicks, the Cracking Rig, the Cipher Monocle, the Thief's Cowl, the Smuggler's Boots, Gutter Coins, Clockwork bits, the plans and your Bond Sigil (and, from 2.67, your Black Market Tokens). Followers can't be called inside.
- **Loaner kits:** four racks in the den, each an armour stand wearing its kit. Right-click one to take it:
  - **Tank:** Juggernaut I, Hylian Shield, Kokiri Sword. +8 health, half knockback.
  - **Offense:** Shadowstep I, Captain's Cutlass. Strength.
  - **Ranged:** Smuggler's set, Fairy Bow. Monsters near you glow for the whole crew.
  - **Support:** Tidecaller I, Staff of Sparks, Emma's Bloomheart. Crewmates near you regenerate.

  You can change kits until the heist begins. Anyone without one gets Offense. If you're knocked out, the kit is re-issued.
- **Getting your gear back:** however you come out (the gold plate, after the haul, a cleanup, a crash), the kit stays behind. Your own gear goes back exactly where it was, and anything you picked up inside comes with you.
- **A Fixer's contract** on every heist sheet: **Ghost** (finish with the alarm under 25), **Clean Sweep** (nobody knocked out) or **Against the Clock** (90 seconds a room). Meet it for +2 shares and an extra purse of coins.

### Fixes
- **Display skiff dyes:** the display skiff now takes all sixteen dyes. White, light grey, grey and brown did nothing, and lime/green gave the silver Vorn hull. There are six new skiff colours (Verdant, Pearl, Graphite, Bronze, Ember, Cobalt), and Zorp sells paint kits for them too.

## New in 2.60: the Gilded Gutter Vault, Cecil's elements

### The Gilded Gutter Vault: a party raid
A raid with puzzles, guards, an alarm and five tiers. It works solo too, and it never touches your market standing.

- **Getting in:** buy **the Fixer's Ledger** from the Fence (reusable; before 2.75 this was the Heist Plans). Open it, pick **Plan a Heist** and a tier you've unlocked. You, and every member of your party within 24 blocks, are taken down into the vault, which is a separate world. Party members who arrive later use their own plans to join the heist in progress.
- **A run:**
  - First the **Fixer's Den** (the lobby): Goldtooth's stall, the heist sheet (tier, special night, modifiers), this week's records, and a copper door that only a Clockwork Key opens. Press a button by the far door to begin.
  - Then 3 to 7 rooms (tier + 2), drawn at random from seven. Each room's exit stays barred until you beat it:
    - **The Combination Room:** set five levers to match the ledger on the far wall, then press the button. The ledger faces the levers, not you.
    - **The Weighing Room:** every golden scale must be pressed at once. That's 2 to 4 scales depending on party size, and a dropped item counts.
    - **The Gauntlet:** a corridor of sweeping lasers. Getting touched zaps you back to the start.
    - **The Tile Floor:** only a hidden path holds. A button shows the path for a moment (free the first time).
    - **The Dial Lock:** turn three dials (item frames) to the arrows on the blueprint.
    - **The Counting House:** two waves of guards, the second with a captain.
    - **The Three Coffers:** a riddle names the honest coffer. The others are Mimics.
  - Then **the Vault**. Its guardian, the **Gilded Sentinel**, fights with coin barrages, ground slams and called guards. Twice it shells itself in gold; press the hall's four plates at once to crack the shell.
  - Behind its gold door is the treasury. Everyone stands on the ring of plates round the Grand Strongbox together, and **every player gets their own haul**, so there's nothing to fight over. The emerald plate takes you home.
- **The alarm:** mistakes ring it (wrong combinations, lasers, falling tiles, Mimics, getting knocked out). At 50, guards start patrolling. At 100 the vault goes into **lockdown**: guards keep coming and the haul shrinks. Finishing under 50 is a clean getaway and earns an extra share.
- **Knocked out?** The gang drags you back to the den, and your things are where you fell.
- **Tiers I to V:** clearing a tier unlocks the next one for you. The first clear of each tier pays a Gilded armour piece (tier V: the Treasurer's Scepter) and a finer Raid Banner.
- **Modifiers:** each run rolls some, more at higher tiers, and each one adds extra shares:
  - **Lights Out:** Darkness on you for the whole heist (never in the den). Rare - about 1 heist in 20 - and the heist's bar says LIGHTS OUT.
  - **Hot Floor**
  - **Speed Run**
  - **Iron Guards**
  - **Glass Cannon:** you hit harder but have half your health.
  - **Greedy Vault:** more loot, and the alarm rings twice as loud.
  - **Silent Alarm:** the alarm starts at 40.
- **Special nights** change the vault:
  - **Blood Moon Heist:** crimson guards and the Crimson Treasurer (blood aura). Adds Blood Crystals and the Crimson Ledger.
  - **Lucky Night Heist:** golden guards and the Golden Gambler (it throws gold). Adds more coins, Lucky Tokens and the Gambler's Coin.
  - **Invasion Heist:** the Vorn got there first. Troopers and the Vorn Vault-Breaker (lasers). Adds Xenite, Power Cells and the Vorn Cracking Rig.
- **Records:** the fastest clear of each tier this week is posted in every den. Whoever sets one gets the **Gutter Laurel**.

### The vault's treasures
- **Gutter Coins:** the vault's own money, spent with **Goldtooth** in the den.
  - Goldtooth sells smoke bombs, lockpicks, Clockwork Key fragments, the Thief's Cowl, Smuggler's Boots, the Cipher Monocle and the Vault Hound Whistle. (The follower outfits are the Tailor's now, and the contracts the Recruiter's.)
  - Coins are never used in the market and never counted for standing.
- **Gilded set** (first clears of tiers I to IV): diamond-grade armour, +1 Luck per piece. The full set gives no fall damage, and nearby drops fly to you.
- **Thief's Cowl:** invisible and quick while you sneak.
- **Smuggler's Boots:** faster, step up a whole block, and fall further unhurt.
- **Cipher Monocle** (worn on the head): pressure plates and tripwires glint within 6 blocks. In the vault it also shows the tiles that won't hold and the coffers that bite.
- **Weapons:**
  - **Heister's Shiv:** an ambush second stab on monsters that aren't after you.
  - **Vault Breaker:** each blow sends a shockwave through nearby monsters.
  - **Coinslinger:** a crossbow whose bolts burst into coins.
  - **Gutter King's Cutlass:** bleeding cuts, and coins from the slain.
  - **The Treasurer's Scepter:** COIN STORM.
- **Together:**
  - **Bond Sigils** (every member of a party of 2+): regenerate when near someone carrying a sigil from the same heist.
  - **Raid Banners I to V:** set one down to heal and quicken your party nearby. Tier III and up also strengthens; tier V also resists.
- **Puzzles:**
  - **Clockwork Key Fragments:** four make a **Clockwork Key**, which opens the den's **Clockwork Cache** (three more shares each).
  - **Seven puzzle trophies:** beat a room cleanly to earn its trophy, a little gold statue you can set down.
- **Followers:**
  - **Gilded Staff Topper:** gilds Cecil's staff in every element.
  - **Golden Spearhead:** turns Celi's spear gold.
  - **Frog's Monocle:** for the Frog with Mustache.
  - **Vault Hound Whistle:** a gold-collared hound that sniffs out unopened loot chests within 12 blocks.
- **Shifting Cores:** a very rare drop from tier III to V hauls.

### Cecil
- **His arms**, redone again from his portrait: two sleeves of the same length and thickness, built as smooth curves.
  - The staff arm reaches out from his side to the staff.
  - The free arm is the curved one: forward from the shoulder, curling down in front with its claws dangling.
  - The free arm is now its own part, so it swings as he walks. This applies to the market Cecil and the follower.
- **His whole cloak** takes a gem's colours: robe, both sleeves, hood and staff.
- **Take a gem back:** sneak + right-click your Cecil with an empty hand. He hands it back and is his poison self again.
  - Handing him a new gem gives you back the old one, so gems are never lost.
- **The Ethereal Gem** gives him his **Ethereal Form**:
  - A pale, glowing, half-there Cecil with a prism crystal and white eyes.
  - He casts a bolt every second (8 damage, each carrying a random element).
  - He heals you sooner, and his charge fills faster.
- **Charged spells:** every 7 bolts (5 in Ethereal Form) his staff gathers light and he casts his element's own spell. They only ever touch monsters.

  | Element | Spell |
  |---|---|
  | Poison (his own) | Plague Bloom |
  | Fire | Meteor |
  | Water | Tidal Surge |
  | Earth | Root Prison |
  | Electric | Thunderstorm |
  | Rock | Rockslide |
  | Air | Cyclone |
  | Grass | Overgrowth |
  | Ice | Glacial Nova |
  | Ethereal | Prismatic Cataclysm |

## New in 2.59: framed followers, Cecil's arms and walk

- **Framed followers.** Put Cecil's Summoning Gem, Emma's Ribbon or Celi's Moon Charm in an item frame (or a glow item frame), and that follower steps out and wanders around it. If they stray too far, they walk back.
  - **Right-click the frame:** they sit down or get up. The item in the frame doesn't turn.
  - **Sneak + right-click the frame:** send them back into the frame, so the item hangs as plain decoration, or call them out again.
  - Take the item out or break the frame, and they leave with it.
  - If they faint, they're back by the frame 5 minutes later.
  - A framed follower doesn't belong to anyone: it doesn't follow or buff players, and you can still have your own follower out. Cecil keeps the element of whoever hung his gem.
  - As with summoning, they won't come out of a frame inside the market or a dungeon.
- **Cecil's arms**, redone from his original art: both arms are now the same length and thickness. His staff arm reaches forward with a slight bend, his claw closed round the staff. His free arm is curved at the elbow, with its claw hanging in front of him. This applies to the market Cecil and the follower.
- **Follower Cecil walks with his staff.** It plants ahead of him, he vaults past it, it trails behind and swings through again, while he sways and dips with each step.
  - Running is the same stride, quicker and lower.
  - When he jumps, he leans back and thrusts the staff forward.
  - He has a sitting pose: settled low, leaning on his staff.

## New in 2.58: parties, boss scaling, Cecil v2

- **Parties.** Press the Quick Actions key (or run `/trigger bm.party`) to open the Party menu. From there you can invite players nearby, accept or decline invites, leave, and see who's in. Parties hold up to 6 players, and invites expire after 60 seconds.
  - Party members can't hurt each other, share a name colour, and see each other's health on the sidebar.
  - The leader can kick members. If the leader leaves, leadership passes to another member. A party of one dissolves.
- **Boss scaling.** Each extra player near a boss (party or not) gives it +50% max health and +10% damage. Its current health percentage is kept and the boss bar follows. Covers every dungeon boss, the Headless Horseman, the Voidwalker, the Pharaoh, the Roc, the Treant, the Colossus, the Monstrosity and the alien warlords.
- **Cecil v2**, both in the market and as a follower:
  - His face is now his original art: glowing eyes over a grey, jagged open mouth, with no white teeth.
  - His staff gem is translucent and glows in the dark, in every element colour.
  - New detail: a collar, a button, a ragged hem, curled claw fingers, a rounder hood with its tip curling to one side, and crown stitching.
  - His sleeve no longer bends at an odd angle.
  - In the market he keeps his idle breathing and spell-casting animations, adjusted to the new body.
  - As a follower, Pearlman's gems still recolour his hood and staff.
- **Fix:** bosses and mobs that wandered out of range and got stuck in the void (for example a Voidwalker with Resistance) are now removed properly, instead of piling up out of sight.

## New in 2.57: fixes

- **Cecil's staff** is taller, so the crescent rides above his hood instead of clipping through his head.
- **Celi** lays her spear along her legs when she sits, instead of through her face.

## New in 2.56: Celi, a slimmer Cecil, followers faint

**Celi**, a rare follower from the snow:
- **Finding her:** in snowy biomes (snowy plains and taiga, slopes, groves, frozen and jagged peaks, ice spikes, frozen rivers, snowy beaches) you may hear someone muttering impatiently. Celi is standing about 14 blocks away, hand on her hip, tapping her boot.
  - Right-click her with a **snowball** and she decides you've got guts.
  - She gives you her **Moon Charm**.
  - She waits 10 minutes. Empty-handed, all you get is attitude.
- **The Moon Charm:** use it to call her, or to call her back. Sneak + use sends her home.
- **Her ice spear:**
  - Up close, she **thrusts** for 10 damage.
  - At 5 to 16 blocks, she **throws** it for 8 damage, and it flies back to her.
  - Every hit **freezes** the monster in place for 3 seconds: frosted over, no walking, no jumping.
  - She picks her own fights; she doesn't wait for you.
- **Reckless:** only 30 health and no armour. She hits harder than anyone, but she gets hurt far more easily.
- **Animations:**
  - at rest, hand on her hip, tapping her foot, head tilted, with the odd eye-roll
  - a brisk stride, and a run with her spear levelled like a lance
  - a leap
  - sitting back on one hand (right-click her empty-handed)
  - the thrust and the throw
- Emma's buffs reach her too.

**Cecil (your follower)** is redrawn:
- a little shorter than Emma, with a fuller robe and a hood slightly bigger than before
- his elements still colour his hood and staff
- the market's Cecil keeps his tall look

**Followers faint.** Every follower comes back 5 minutes after fainting:
- **Cecil, Emma and Celi:** their summoning items rest 5 minutes (it was 10 for Cecil and Emma).
- **The Frog with Mustache and Donado** used to be lost for good. Now they limp home. Five minutes later, right-click the Frog's hut or Donado's cell and they rejoin you for free.

**Shifting Core:** now 8 Trophies + 16 Blood Crystals.

## New in 2.55: the rats come alive

Every rat in the market has a much bigger set of poses now. Each one is still a single entity, so the market costs no more lag than before.
- **Walking:** the market walkers step through a real four-frame walk. Their paws stride, their arms swing, their bodies bob and their tails sway. When they stop to look at you, they fidget like everyone else.
- **Idle fidgets (every rat):**
  - they look left and right, and blink
  - they groom their faces with their paws (a rat holding a weapon uses its free paw)
  - they scratch behind an ear, swish their tails, sniff and flick their ears
  - all over their slow breathing
- **A playful routine for every job**, with a little sound:

  | Rat | Routine |
  |---|---|
  | Chef | flips a pancake in his pan |
  | Professor | reads his book, turns a page, pushes up his glasses |
  | Lucky | flicks a coin and catches it |
  | Pirate | takes a swig, then hiccups |
  | Soldier | salutes, then stamps to attention |
  | Ember Rat | juggles embers |
  | Void Rat | motes orbit his head |
  | Auctioneer | bangs his gavel |
  | Concierge | gives a deep bow |
  | Teller | counts out a stack of coins |
  | The Lord | gives a regal wave |
  | Madame | gazes into her crystal ball |
  | The Gentleman in Grey | checks his pocket watch |
  | The Mercenary | sharpens his knife |
  | The Rat Familiar (on your shoulder) | chases its tail |

## New in 2.54: shifting tools and armour, worn Tendrils, elemental Cecil

**Shifting arms** (Vinny):
- **Price:** first buy a **Shifting Core** (8 Trophies + 16 Blood Crystals). Then trade the Core plus **one Netherite Ingot for every netherite form** the item can take, so you can't skip mining netherite.

  | Item | Price |
  |---|---|
  | Shifting Blade | Core + 3 Netherite |
  | Shifting Pick (Fortune) | Core + 4 Netherite |
  | Shifting Pick (Silk Touch) | Core + 4 Netherite |
  | Shifting Bow | Core |

- **Shifting Blade:** its axe form now has Fire Aspect II, and its trident form has Riptide III.
- **Shifting Picks:** the old pick is now the **Fortune** set. A new **Silk Touch** set has the same eight forms, with Silk Touch in place of Fortune.
- **Shifting armour** (6 Trophies + 1 Netherite Ingot a piece):
  - Press F to cycle the look through leather, chainmail, copper, iron, gold, diamond and netherite (and turtle shell for the helmet).
  - It always protects like netherite. The look is only a model swap.
  - Max enchantments; it never breaks.

**KillerWatt's Tendrils** are a true worn layer now:
- They're drawn as part of your character model (re-skinned elytra wings), so they never fall behind, and they flare out wide when you sneak.
- OFFENSE shows them spread. RANGED shows them coiled with charged blue tips. Each strike flashes them white-hot.
- The old teleported display entities are gone.

**Cecil takes an element:**
- Right-click your Cecil with one of Pearlman's elemental gems. He swallows it, and his hood and staff take its colours.
- His bolts take its effect:

  | Gem | His bolts |
  |---|---|
  | Fire | set monsters alight |
  | Water | drench and slow |
  | Poison | poison (his own) |
  | Earth | root in place |
  | Electric | lightning that jumps to a second monster |
  | Rock | heavy hits |
  | Air | toss monsters into the air |
  | Grass | drain life to mend you |
  | Ice | freeze |

- He keeps the element between summons. Each change uses up one gem.

**Emma dresses for her role.** Her dress, sleeves and scarf re-dye for the buff you choose:
- Speed: sea-green
- Offense: crimson and gold
- Defense: rose and white
- Healing (her default): her own blue

**Bosses:**
- **The Voidwalker** no longer kills his own Voidlings. They share a team, and his homing stars only ever hit players.
- **The Elder Treant** can't be stared down any more. While he stands rooted near you, roots erupt under your feet (move!) and he hurls logs at everyone close.

**Other changes:**
- **The dock master's blue axolotl** is a baby, so a Golden Dandelion keeps it small.
- **Wireless redstone:**
  - A Receiver touching a Transmitter powered it and latched on forever, so that spot is now refused.
  - Placing either one tells you its channel.
- **Sorting Chests:** place two side by side, facing the same way, and they join into a **double chest** that sorts both halves together.

## New in 2.51: Donado and the Frog move smoothly

**Donado** and **the Frog with Mustache** have jointed rigs now, like Emma. Each limb, the head and Donado's tail is its own part, riding the companion and turning smoothly about its joint instead of swapping between baked poses.
- **Donado:** at rest he breathes, looks about, blinks and wags his tail. He walks and runs with swinging arms and legs, leaning into a run, jumps with his arms flung forward, and sits back with his legs out. His weapon stays in his paw.
- **The Frog:** at rest he breathes, looks about and blinks. He moves in proper hops: a crouch, a push-off with his legs kicking back, a sail through the air and a landing.
- **Helmets** sit on their heads. Companions you already have are re-rigged automatically.

## New in 2.50: the Ethereal Gem's wider power

- **Emma:** while an Ethereal Gem is set down within 30 blocks of her, or her summoner carries one:
  - she charges 2.5× as fast
  - her Ethereal Form lasts 50 seconds instead of 30
  - her strikes deal 13 instead of 8
- **Blood Moon and invasion foes, and Elite and Champion mobs** (since 2.52), within 30 blocks of a placed gem, or 16 blocks of a carried one:
  - greatly slowed (Slowness III)
  - greatly weakened (Weakness III)
  - slowly burned away by its light
  Ordinary monsters aren't affected.

## New in 2.49: smoother companions, Shifting Arms, Tendril modes

- **Fading:** Emma and Cecil no longer shrink away. They flare bright and vanish in a burst of magic, and when called they appear whole in a burst.
- **When you die:** Emma and Cecil vanish too, since their ribbon and gem drop with your things. There's no cooldown; pick the item up and call them again.
- **Emma's Ethereal Form:**
  - When she isn't travelling, she hovers with a 2.4-second idle loop: she bobs, sways, looks about, her legs dangle and her wings beat.
  - Her crescent axe is now gripped properly in her fist and points forward. It rests low while she hovers, winds up behind her head and chops down in front.
- **Cecil** waddles when he walks: his robe sways and bobs, he leans in, his head bobs and his staff plants like a walking stick. At rest he breathes slowly.
- **KillerWatt's Tendrils:**
  - Double-tap sneak to switch between two modes. **Ranged** lashes the nearest monster ahead of you, up to about 20 blocks, with no aiming needed. **Offense** gives your melee hits the tendril stab, and every 3 seconds the tendrils drag a monster 4–12 blocks ahead in to you.
  - The tendrils are now placed where you'll be next tick, so they keep up when you move fast.
- **Shifting Arms**, sold by Vinny "Two-Blades" for 16 Trophies + 32 Blood Crystals each. Press F for the next form, or sneak + F for the one before. Every form carries its best vanilla enchantments and never breaks.
  - **Shifting Blade:** sword, axe, mace, spear, trident.
  - **Shifting Pick:** pickaxe, axe, shovel, hoe, shears, fishing rod, brush, flint and steel.
  - **Shifting Bow:** bow, crossbow, trident.
- **The Hollow Throne:** wither skeletons and piglin brutes fight each other, so they never share a wave now. Undead waves alternate with beast waves, and the Hollow King's summoned court is all undead.
- **Pearlman's trade menu** no longer closes by itself. Turning to face you used to teleport him, and any teleport ends a trade; now only his model turns.

## New in 2.48: the Hollow Gate

**The way into the Hollow Throne is now a real portal.** The **Hollow Gate** is a worn deepslate archway, 4 blocks tall, with five empty sockets running up one pillar, over the keystone and down the other.
- **Getting one:** it's your reward for conquering Wilfrey's Keep, replacing the old Shard. The Fence also sells it for 10 Tokens, in case you lose yours.
- **Setting it up:** use it on the ground. It squares itself to face you and needs a clear space 4 wide and 5 high. You can set it up anywhere except inside the Hollow Throne itself, and gates must be at least 10 blocks apart.
- **The sockets:** each socket is cut for one Conquest Emblem, in conquest order: Broodmother, Frost, Drowned Tyrant, Archmage, Wilfrey. Right-click a socket holding its Emblem to set it in. The wrong Emblem won't go in, and the gate tells you whose socket it is.
- **Opening:** when the fifth Emblem goes in, the arch fills with the swirling dark of the Hollow. It hums, and ash and soul-light drift out of it.
- **Passing through:** walk into the open gate. Only players whose record shows all five conquests may pass. Anyone else is thrown back out. Your way home is the rift in the Hollow Throne, which drops you just in front of the gate.
- **Taking it down:** sneak + punch a socket to take its Emblem back, which shuts the gate. Once every socket is empty, sneak + punch the gate to pack it back into your inventory.
- **The Shard of the Hollow Throne is retired.** Using an old one turns it into a Hollow Gate.
- **The Warpstone** (in and out of the Hollow Throne from anywhere) still comes only from defeating the Hollow King, so you first have to go through the gate.
- **Admin:** `/function bm:admin/hollow_gate`. `bm:admin/p2/shard` now gives a gate and all five Emblems and sets your conquests to 5.

## New in 2.47: the Ethereal Gem shimmers

**Carrying the Ethereal Gem** anywhere in your inventory (hotbar, backpack slots or off-hand) brings a passive shimmer. Motes in the nine element colours drift about you, cycling from fire to ice, with a soft glint of light. It's purely for looks, and it stops the moment the gem leaves your inventory. Ethereal Gems you already have get the new tooltip line automatically.

## New in 2.46: Pearlman visits like a wandering trader

**Pearlman comes less often now**, on the wandering trader's rules:
- **One roll a day:** each in-game day (20 minutes of play) there is one roll for a visit.
- **Rising odds:** 10% the first day, then 20%, then 30% each day after until he comes. After a visit it starts again at 10%.
- **Overall:** that works out to about one visit every 4 in-game days, roughly 80 minutes of play.
- **Where:** he still only turns up beside a player standing under the open sky in the Overworld.

## New in 2.45: Pearlman, the Traveling Salespenguin

**Pearlman** is a dapper penguin in a top hat and blue bow tie, with a globe gem on his belly and a briefcase in his flipper.
- **Visits:** now and then he waddles up to you when you're out under the open sky in the Overworld (since 2.46, about once every 4 in-game days, like a wandering trader).
- **Stay:** he sets up shop for 8 minutes, calls "Last call!" a minute before he goes, then tips his hat and waddles off.
- **Stock:** he sells three of his nine elemental gems each visit, a different three each time, for Medallions.
- He chatters when you buy, and he knows more than he lets on.

**The nine elemental gems:** fire, water, poison, earth, electric, rock, air, grass and ice. They are polished trophies, each cut a little differently (a flame, a droplet, venom spikes, a tiny globe, a bolt, a chunk of stone, a wisp, a leaf, ice crystals).
- **Use:** the gem glints toward the nearest biome of its element and tells you the direction and distance (for example, "the Ice Gem glints north-west, about 202 blocks"). A sparkling trail points the way.
  - Fire: badlands and deserts, or the Nether.
  - Water: oceans and rivers.
  - Poison: swamps.
  - Earth: the deep old woods.
  - Electric: savannas.
  - Rock: stony peaks and shores.
  - Air: windswept hills.
  - Grass: plains, meadows and flower forests.
  - Ice: the frozen north.
- **Sneak + use:** set the gem on display, where it floats and spins slowly. Punch it to take it back. Gems on display hum when other kinds of gem are near.
- **Admin:** `/function bm:admin/pearlman`, `bm:admin/elemental_gems`, `bm:admin/ethereal_gem`.

<details><summary><b>Spoiler: the secret of the nine</b></summary>

Set all nine gems on display within 4 blocks of each other. They rise, circle together and fuse into the **Ethereal Gem** (hidden achievement: *Nine Made One*).

Use the Ethereal Gem to set it down as a prismatic, singing shrine. It turns slowly, nine element motes circle it, light rises from it, chimes ring out, and a ring of light marks its reach. Everyone within **30 blocks** is **Ethereal**:
- light as air: low gravity, high leaps, no fall damage, faster
- +3 attack, +4 armour, Regeneration and Resistance
- wings of shimmering light on your back
- every melee blow unleashes one of the nine elements on the target half a second later:
  - fire: burns it
  - water: drenches and slows it
  - poison: poisons it (withers the undead)
  - earth: roots it
  - electric: arcs to two more
  - rock: crushes it for 10
  - air: hurls it skyward
  - grass: heals you
  - ice: freezes it

Sneak + punch the shrine to take it back. Only one shrine can sing in any 60-block area.
</details>

## New in 2.44: a free tractor beam

**The Vorn Skiff's tractor beam needs no power any more.** Look up and right-click the key to switch it on, and it runs for as long as you like. It no longer draws Violet Xenite. Skiff Keys you already have update their description automatically.

## New in 2.43: tendrils up close

**KillerWatt's Tendrils** now fight hand to hand, too.
- **Reach:** wearing them gives +2 reach (5 blocks).
- **Tendril stab:** when you hit something in melee, both upper tendrils rise over your shoulders. Half a second later they lunge forward and stab it for 6 lightning damage (8 in rain, 10 in a thunderstorm). The stab pierces one monster just behind for half damage. The delay lets the stab land after your own blow, so it adds its full damage; it fires about once every 0.7 s.
- **Charged jump:** on a sneak+jump fling, the upper tendrils reach up and ahead and the lower ones plant down beside your legs and push off, then they settle.
- The long-range lash is unchanged: an electric bolt out to 24 blocks.

## New in 2.42: sharper tendrils, the true crown

**KillerWatt's Tendrils** are rebuilt as jagged lightning. Each of the four is now two zig-zag blades with a sharp elbow, white-hot barbs on the corners and a hooked point.
- **The strike:** when one lashes, it climbs past your head (or out past your arm), then lunges forward over your shoulder at the target before settling back.
- **No clipping:** every pose, and every frame between poses, keeps clear of your head, body and arms.

**Apophiss's Crown** now matches the serpent king's own:
- A black band on speckled white fur, with ball-tipped spikes of uneven height.
- A great faceted emerald set inside and rising over the band.
- A diamond ruby on the tall front spike, and oval rubies in gold settings round the band.

## New in 2.41: the relics come into their own

**KillerWatt's Tendrils are worn in the chest slot** and give no armour. Four lightning tendrils grow from your back and drift on their own.
- **Lash:** look at a monster and a tendril lashes it, about once a second. It deals 10 lightning damage, arcing to two more for 5 each. Sneak to yank the monster to you instead.
- **Fling:** sneak + jump to launch yourself where you're looking, or up the wall in front of you.
- **Snatch:** they grab dropped items within 8 blocks.
- **Worn:** 15% faster, a taller step, and no fall damage.
- **In the rain:** lashes deal 13, arc to three, come faster, and you get Speed I.
- **In a thunderstorm:** lashes deal 16 and call lightning down on monsters 6+ blocks away. You get Speed II and Strength.

**Apophiss's Crown** gives no armour any more; it's a crown, not a helm.
- **At night:** Strength and Night Vision.
- **Serpent's Fangs at night:** recharge in 3 seconds instead of 6, and there are 16 of them.

**Leo's Trident:** in water, in the rain, or in an ocean, river, beach or swamp, it gives Strength, Dolphin's Grace and Conduit Power.

**Emma's Bloomheart:** the Bloomheart gem was always Emma's.
- **By day, or with Emma following you:** it reaches 12 blocks, lasts 12 seconds, adds Absorption, and recharges faster.
- **Both at once:** it adds Resistance as well.

## New in 2.40: relics of an old adventure (sold by Cecil)

**KillerWatt's Tendrils** (6 Trophies): the storm-alien's lightning arms (worn on the chest since 2.41; see above).
- **Use:** a tendril lashes out up to 24 blocks.
  - A monster is struck for 10 lightning damage, which arcs to two more nearby for 5 each.
  - An item is snatched back to you.
  - A block: the tendril grabs it and flings you toward it. The farther it is, the harder the fling.
- **Sneak + use:** yank a monster to you, or heave yourself up a wall.
- **Held:** 15% faster, a taller step, and no fall damage.

**Apophiss's Crown** (7 Trophies): the serpent king's grey crown with its great emerald.
- **Worn:** you grow a size, deal +3 damage, reach 1.5 blocks further, and gain +4 health and +2 armour.
- **Venom:** your blows wither living foes. The undead are immune to Wither, so they take +3 damage instead.
- **Sneak + jump:** Serpent's Fangs, a line of 12 dark fangs bursting from the ground ahead. It recharges in 6 seconds.

**Leo's Trident** (5 Trophies): Sir Leo's weapon. It uses the vanilla trident and spear, enchanted.
- **Trident form:** Loyalty III and Impaling III. Throw it and it comes back.
- **Spear form:** Lunge III.
- **Switching:** press swap-hands (F).
- **Both forms:** quick to swing, carry you 15% faster, and every hit gives a burst of Speed II.

**Cecil's Staff** (2 Trophies): a lesser copy of his own.
- **Use:** a poisoned bolt for 5 damage, plus Poison on living foes.
- **Sneak + use:** mends you and friends within 5 blocks. It recharges in 20 seconds.

Admin: `/function bm:admin/cecil_relics` gives all four.

## New in 2.39: Emma moves more naturally

- **Her steps match her speed.** She steps as fast as she actually moves, so she no longer slides along the ground.
- **Walking blends into running.** Her pose shifts smoothly with her speed, from a slow amble through a jog to a full skipping run.
- **Her wings ripple.** In Ethereal Form each wing bends in the middle: the outer half beats a moment after the inner half, so the motion travels from root to tip. She also bobs with each beat.
- **Updates on their own.** An Emma who's already with you picks up the new wings by herself, even mid-flight.

## New in 2.38

- **At most 3 followers.** You can have three companions with you at once, from: Cecil, Emma, the Frog with Mustache and the mercenary rat. Calling, hiring or recruiting a fourth is refused with "send one home first", and nothing is charged for the refused call.
- **Emma's story.** Emma is the orphaned princess of the kingdom under the sea. Long ago she fought the serpent king Apophiss beside Cecil and Sir Leo. Her lines, Cecil's hint and three new chats between them now tell her story.
- Emma's chats with Cecil now also happen while she's sitting.

## New in 2.37: Emma, a hidden friend

**Finding her.** On a sunny day in a cherry grove, flower forest, meadow or sunflower plains, you may hear someone humming a little tune nearby. Emma is sitting in the flowers, about 14 blocks away. Hold any flower and right-click her: she joins you and gives you **Emma's Ribbon**. If you leave her be, she wanders off after 10 minutes, or when nobody is near. She never turns up for someone already carrying her ribbon. Cecil drops a hint the first time you summon him.

**Emma's Ribbon.** Use it to call her, or to call her back to you. **Sneak + use** opens her menu: pick her buff, see her charge, or send her home. Right-click her empty-handed to make her sit or stand, like any pet.

**Support, not fighting.** Every 3 seconds she buffs you, other players within 10 blocks, and Cecil. Pick one of four buffs:
- **Speed:** Speed and Jump Boost.
- **Offense:** Strength.
- **Defense:** Resistance.
- **Healing:** Regeneration, plus a quick heal for anyone below 4 hearts (at most once every 6 seconds).

Monsters leave her alone.

**Ethereal Form.** While monsters are near, she charges by 2% a second. At 100%, with a monster within 14 blocks, she takes her Ethereal Form for 30 seconds: steel armour, white wings and a crescent axe. She flies and strikes the nearest monster every second for 8 damage, plus 4 to anything beside it. Her buffs also get one level stronger.

**With Cecil: Harmony.** Summon them together (within 12 blocks) and they help each other:
- **Cecil** casts every second instead of every 2, and his bolts hit for 7 instead of 5.
- **Emma** charges twice as fast, and her buffs get a bonus.

Now and then they stop to chat: she waves, and he answers.

**How she moves.** When she stands still, she folds her arms politely and sways. She has a bouncy walk and a skipping run, cheers when she jumps, and swings her feet when she sits. In her Ethereal Form she hovers with her wings beating.

If she faints, the ribbon needs 5 minutes before she can come back (2.56). New achievements: **A Friend Among the Flowers**, **Ethereal** and **Best of Friends**.

Admin commands:
- `/function bm:admin/emma`: Emma sits in front of you.
- `/function bm:admin/emma_ribbon`: gives you her ribbon.
- `/function bm:admin/emma_charge`: charges your Emma to 100%.

## Fixed in 2.36

- **Trading screens no longer close by themselves.** Every 10 seconds, the market teleported Vinny, the Fence and Old Barnaby back onto the spot they already stood on. In 26.3, teleporting a trader ends its trade, even when it doesn't move.
- **Old Barnaby** no longer stands directly behind the counter post at his stall. He steps one block to the side. Markets you've already found are fixed automatically.
- **Nameplates follow their trader.** Zorp's name stayed behind where he first stood, and three moved traders had the same problem. A nameplate that has drifted away from its trader now jumps back over them.
- **Cecil (the companion)** no longer appears half inside the ground when you summon him facing a slope or a step. He's placed on top of the step, or at your feet if there's no room.
- **Starting a Blood Moon by hand:** the new `/function bm:admin/blood_moon` starts one tonight, and jumps to nightfall if it's day. Calling `bloodmoon/start` directly now works too; before, it ended on the next tick.

## New in 2.35: honest gear — the Xenite Altar rewards vanilla gear

**Only vanilla gear takes sockets and infusions now.** The altar refuses Black Market goods, and it also refuses vanilla gear bought from a trader: you have to earn it. Anything you socketed before keeps its socket.

**How many sockets an item has depends on what it's made of:**

| Material | Sockets |
|---|---|
| Leather, wood, stone, chainmail | none |
| Copper, iron | 1 |
| Gold | 1, and its shard counts **double** |
| Diamond, trident, mace | 2 |
| Netherite | 2, plus a **Masterwork** socket |
| Bow, crossbow, shield, elytra, fishing rod, shears, turtle shell, flint and steel, brush | 1 |

To socket, hold the item, put a shard in your off hand and right-click the altar. Each click fills the next socket.

**What each shard gives:**

| Shard | Bonus |
|---|---|
| Green | +1.5 Attack Damage |
| Violet | +3 Safe Fall, +10% Knockback Resistance |
| Cyan | +1.5 Luck, +0.5 Reach |
| **Red (new)** | **Vitality: +2 Max Health** |

A red socket doesn't change your size any more. To turn size back on, sneak + right-click the altar with a red shard: each click cycles the item between growth, shrink and off.

**Combos.** Two shards in the same item combine:

| Pair | Combo | Bonus |
|---|---|---|
| Green + green | Ferocity | +15% attack speed |
| Violet + violet | Featherweight | −20% gravity, +3 safe fall |
| Cyan + cyan | Farsight | +1 reach |
| Red + red | Lifeblood | +4 max health |
| Green + violet | Juggernaut | +2 armor toughness, +10% knockback resistance |
| Green + cyan | Precision | +1 attack damage, +0.5 reach |
| Green + red | **Bloodlust** | every kill heals you 2 hearts |
| Violet + cyan | Wayfarer | +10% speed |
| Violet + red | **Second Wind** | below 3 hearts: Regeneration II and Speed (1-minute recharge) |
| Cyan + red | Fortune's Favour | +2 luck, +2 mining efficiency |

**Masterworks (netherite only).** Once both shard sockets are full, the third socket takes a Masterwork. It costs **4 shards in your off hand and a Medallion** in your pack. The shard colour picks the Masterwork:

| Item | Green | Violet | Cyan | Red |
|---|---|---|---|---|
| Sword, axe, spear | Cleave (sweeping hits +50%) | Relentless (+0.4 attack speed) | Reaver (+1 reach) | Vampiric (1 hit in 4 heals you) |
| Pickaxe, shovel, hoe | Haste (+30% mining speed) | Aqua Miner (full speed underwater) | Deep Reach (+1.5 block reach) | Prospector (+3 luck) |
| Armor | Bulwark (+2 toughness) | Fleet (+5% speed) | Ember-proof (fire barely takes hold; blasts barely push you) | Stalwart (+4 max health) |

**Relic Essences.** Put a spare relic in the Scrap Bin and you get **10 Tokens, 2 Medallions and that boss's Essence**. To infuse an Essence, sneak + right-click the altar with the Essence in your off hand. It only goes into **netherite** gear, one per item:
- **On a sword, axe or spear:**
  - *Horseman:* hits set the target alight.
  - *Pharaoh:* +3 damage in daylight.
  - *Roc:* 1 hit in 10 calls down a thunderbolt.
- **On a chestplate:**
  - *Treant:* slow, steady regeneration.
  - *Colossus:* whoever hits you burns.
  - *Voidwalker:* 1 hit in 10 blinks you away.

**Resonance.** Put an Essence and a socket of its colour on the same item and it awakens an AoE power, plus a particle aura while you hold or wear it:

| Essence | Socket colour | Resonance | Effect |
|---|---|---|---|
| Horseman | green | Hellfire | hits may burst into flame around the target |
| Pharaoh | cyan | Sunburst | hits may blaze with sunlight around the target |
| Roc | violet | Stormcall | hits may send bolts to two more foes |
| Treant | green | Thornmail | whoever hits you is torn and rooted |
| Colossus | red | Magma Aura | everything close to you burns |
| Voidwalker | cyan | Void Shroud | when hit you blink away and nearby foes float |

**Admin command:** `/function bm:admin/essences` gives every Essence, plus shards and Medallions.

## New in 2.34: relics are guaranteed

Every roaming boss now **always** drops its relic when a player slays it (it was 1 in 10, or 1 in 6 for the Voidwalker). The bosses are rare and each relic has four forms to unlock with catalysts, so one kill is enough.

## New in 2.33: three more roaming bosses

Every roaming boss is now a vanilla mob, scaled up:

| Boss | Body | Health |
|---|---|---|
| Sand Pharaoh | a husk 2.6× normal size, in a golden crown | 320 |
| Storm Roc | a phantom 4.5× normal size | 260 |
| Elder Treant | a creaking 2.6× normal size (about 7 blocks tall) | 340 |
| Magma Colossus | a Size 7 magma cube (over 4 blocks wide) | 420 |
| Voidwalker | an enderman 2.5× normal size (about 7 blocks tall) | 450 |

The Sand Pharaoh's and Storm Roc's custom models are gone; any left in a 2.32 world are cleaned up automatically. The Headless Horseman is unchanged.

**The Elder Treant** roams the forest at night:
- **When it appears:** after day 10, rarely, at night in a forest, about 20 blocks from someone under the open sky. Everyone nearby sees "The trees lean closer... something old is walking." Its song is "Mellohi", and spores and leaves drift around it.
- **The fight:** like every creaking, it freezes while you look at it, but its magic doesn't stop:
  - roots that pin you in place;
  - logs it throws at you;
  - Twigs (little creakings) that join the fight.
- **At half health** it draws life back from the forest (Regeneration) and bursts brambles around itself.
- **When it leaves:** at dawn.
- **Loot:** Tokens, Medallions, a chance of a Trophy, logs, saplings, apples and moss. It always drops **the Heartwood Branch**.

**The Magma Colossus** roams the Nether:
- **When it appears:** after day 10, now and then in the Nether Wastes or Basalt Deltas. Everyone nearby sees "The ground shakes... something molten rises." Its song is "Pigstep", and ash and lava pop around it.
- **The fight:**
  - ground slams that throw you and set you alight;
  - magma boulders it throws;
  - lava geysers under your feet (watch for the dripping lava first).
- **As it's hurt:** it sheds Magma Spawn at two-thirds and one-third health. When it dies it bursts apart into smaller cubes.
- **Loot:** Tokens, Medallions, a chance of a Trophy, magma cream, Blaze Rods and netherite scrap. It always drops **the Molten Gauntlet**.

**The Voidwalker** is the End boss:
- **When it appears:** out on the outer islands (700+ blocks from the centre), now and then. Everyone nearby sees "The stars go out... something is watching you." Its song is "5".
- **The fight:** it is always angry at the nearest player and never carries blocks off. It:
  - blinks behind you and strikes;
  - fires homing shulker bullets;
  - smothers you in darkness;
  - calls Voidlings (endermites).
- **Loot:** extra Tokens and Medallions, shulker shells, ender pearls and dragon's breath. It always drops **the Void Scepter**.

The new relics use the same catalysts as the others (off hand, look straight up, right-click): Blaze Rod for Offense, Armadillo Scute for Defense, Breeze Rod for Ranged, Heartstone for Support.

**The Heartwood Branch** is stronger in a forest. Each form's right-click:
- **Thornlash — Offense:** a thorn whip (8 blocks) that slows its victim and heals you.
- **Barkskin — Defense:** Resistance II and Regeneration for 8 seconds. Anything that hits you is pricked and rooted.
- **Seedcaster — Ranged:** three seeds fan out (24 blocks), hurting and rooting what they hit.
- **Bloomheart — Support:** Regeneration II for you and every ally within 8 blocks, and the crops around you ripen.

**The Molten Gauntlet** is stronger in the Nether. Each form's right-click:
- **Volcanic — Offense:** its punches knock foes flying. An Eruption Punch blasts everything in front of you up into the air and sets it alight.
- **Obsidian — Defense:** Fire Resistance and Resistance II. Anything that hits you burns.
- **Magmashot — Ranged:** a magma shot (30 blocks) that sets its target alight but never the ground.
- **Hearthfire — Support:** Fire Resistance, Regeneration and Absorption for you and every ally within 8 blocks.

**The Void Scepter** is stronger in the End. Each form's right-click:
- **Voidrend — Offense:** blink to the monster you're looking at (16 blocks) and strike it.
- **Phaseguard — Defense:** Resistance II. Anything that hits you floats away.
- **Starseeker — Ranged:** three homing shulker bullets at the nearest monsters.
- **Riftcall — Support:** every player within 32 blocks blinks to your side, and all of you get Resistance, Regeneration and Slow Falling.

**The Bounty Board** now lists all six roaming bosses as WANTED. Each pays 8 Tokens + 2 Medallions to whoever slays it.

**New achievements:**
- *Heart of the Forest:* slay the Elder Treant.
- *Cooled Off:* slay the Magma Colossus.
- *Stare Down:* slay the Voidwalker.
- *Legendary Hunter:* slay all six roaming bosses.
- *Grand Relic Hunter:* hold a relic from every roaming boss.

**Admin commands:** `/function bm:admin/treant`, `/function bm:admin/colossus` and `/function bm:admin/voidwalker`. `/function bm:admin/relics` now gives all six relics.

## New in 2.32: weapon classes, and two new roaming bosses

**The Horseman's Head now comes in four classes.** Each form plays differently:
- **Horseman's Head — Offense:** hits harder (9). Hold right-click for a short, fierce stream of fire (5 seconds, more damage). Sneak + hold charges a Fire Blast. When stoked, its **Hellfire Nova** hits harder than before.
- **Soulfire Head — Defense:** its blows slow and weaken. Hold right-click for a **Frost Ward**: Resistance II, no knockback, and anything that hits you is chilled. Its **Glacial Nova** freezes everything nearby for 3 seconds and gives you Absorption.
- **Venomfire Head — Ranged:** a weak club. Hold right-click for **Venom Bolts** that poison targets up to 40 blocks away. Sneak + hold charges a **Plague Burst**: let go to lob it, and it leaves a poison cloud for 6 seconds.
- **Hallowed Head — Support:** unchanged. It still heals with its beam, sets down a circle of Regeneration, and fills everyone nearby with life.

**Catalysts.** Hold one in your off hand, look straight up and right-click (the catalyst is used up):

| Catalyst | Class |
|---|---|
| Blaze Rod | Offense |
| Armadillo Scute | Defense |
| Breeze Rod | Ranged |
| Heartstone | Support |

The lanterns still work on the Head. These catalysts also work on the two new relics.

**The Sand Pharaoh** is a roaming boss of the desert day:
- **When he appears:** after day 10, rarely, when someone is under open sky in a desert by day. A sandstorm rises and he walks out of it, about 20 blocks away. Everyone nearby sees "The wind turns to sand... something ancient wakes." His song ("Relic") plays, and blowing sand and the hiss of the dunes follow him.
- **The fight:** a towering mummy king in gold and lapis, with 320 health. He sends scarab swarms, throws sand in your eyes (blindness), raises Tomb Guards and burns you with a beam of sunlight. At half health the storm thickens and the sand erupts under you.
- **When he leaves:** he sinks back into the dunes at dusk.
- **Loot:** Tokens, Medallions, a chance of a Trophy, gold, lapis and Armadillo Scutes. He always drops **the Pharaoh's Crook**.

**The Storm Roc** is a roaming boss of thunderstorms:
- **When it appears:** after day 10, now and then during a thunderstorm in any biome. A huge storm-blue bird comes down out of the clouds. Everyone nearby sees "Thunder rolls... something vast circles above.", and its song ("Precipice") plays.
- **The fight:** it has 260 health. It circles and dives at you. It calls down lightning (sparks gather over your head first) and beats gusts of wind that throw you off your feet. At half health, Stormlings join it.
- **When it leaves:** when the storm ends.
- **Loot:** Tokens, Medallions, a chance of a Trophy, feathers, phantom membranes and Breeze Rods. It always drops **the Thunderbird Talon**.

When either boss dies or leaves, its model fades away.

**The Pharaoh's Crook** is stronger by day, under the sun. Each form's right-click:
- **Crook of Scarabs — Offense:** heavy blows. A scarab swarm eats through everything in its path.
- **Crook of the Sands — Defense:** its blows slow. A **Sandstone Shell** lasts 8 seconds: Resistance II, and anything that hits you gets sand in its eyes.
- **Crook of the Sun — Ranged:** a **Sunbeam Lance** pierces everything within 40 blocks and sets it alight.
- **Crook of Ra — Support:** the **Blessing of Ra** gives Strength and Haste II to you and every ally within 8 blocks.

**The Thunderbird Talon** is stronger in a thunderstorm. Each form's right-click:
- **Thunderbird Talon — Offense:** its blows often call down a thunderbolt. A **Thunderclap** strikes every monster within 5 blocks.
- **Static Talon — Defense:** a **Static Field** lasts 8 seconds: Resistance, and it shocks anything near you or anything that hits you.
- **Stormcaller Talon — Ranged:** **Chain Lightning** reaches 32 blocks and leaps on to 4 targets.
- **Tailwind Talon — Support:** a **Tailwind** gives Speed II, Jump Boost II and Slow Falling to you and every ally within 8 blocks.

**The Bounty Board posts WANTED bosses.** The Headless Horseman, the Sand Pharaoh and the Storm Roc are standing bounties: whoever slays one collects **8 Tokens + 2 Medallions** on top of its loot.

**New achievements:**
- *Curse of the Pharaoh:* slay the Sand Pharaoh.
- *Eye of the Storm:* slay the Storm Roc.
- *Monster Slayer:* slay all three roaming bosses.
- *Relic Hunter:* hold a relic of each.

**Admin commands:** `/function bm:admin/pharaoh`, `/function bm:admin/storm_roc` (it stays only while it's thundering) and `/function bm:admin/relics` (every relic form plus the catalysts).

## New in 2.31: the special nights come alive

**Ambience.** Each special night now feels different inside every Black Market:
- **Blood Moon:** a red haze and a slow heartbeat.
- **Lucky Night:** drifting gold and chimes.
- **Invasion Night:** green static and a far-off hum.
- **Aboard the ships, on an Invasion Night:** the Donadian motherships go to red alert, with red light, warning tones and "RED ALERT" on your screen. The Vorn Dreadnought's alarms never stop.

**Lucky Night: Happy Hour.** From dusk to dawn:
- **Black Market traders:** every one sells at its base price, without the market's usual 1.5× markup. A Filter Hopper is 3 Tokens instead of 5.
- **Zorp:** takes a third off his Xenite prices.
- **Night-only trades:**
  - *Lucky Whiskers:* the **Four-Leaf Charm** (8 Lucky Tokens, permanent Luck while carried), a Heartstone for 10 Lucky Tokens, and Jackpot Scratch Cards for 3.
  - *Zorp:* a Red Xenite shard for 6 cyan, and a Power Cell for 20 green + 20 violet.

**The Lucky Den's slot machines work.** Pull a lever:
- **Lucky Slots** (the two outer machines, 1 Token a pull): three of a kind pays ♣ 4, ♦ 6, ♥ 10, ★ 25, ♛ 60, or 7 150 Tokens. Any pair gives your Token back.
- **The Progressive Jackpot** (the middle machine, 5 Tokens a pull): every pull adds 2 Tokens to a jackpot shared by **every market on the server** (4 on a Lucky Night). **Three 7s win the whole pot**, announced to everyone. The pot then starts again at 50. Three crowns pay 30, three stars 15, and two 7s give your 5 Tokens back.
- **The sign:** above the Jackpot machine, it shows the current pot.

**The Leprechaun Rat.** On a Lucky Night, a little rat in a green bowler sometimes turns up near you outdoors and bolts. Catch it (it has 8 health) before it vanishes and it drops a **Pot of Gold**: tip it out for 8–16 Tokens and 3–6 Lucky Tokens.

**Defend the Mothership.** On an Invasion Night, board a Donadian mothership and the Vorn beam onto its deck in three waves (3, 5, then 7 troopers):
- **Win:** everyone aboard gets 6 green, 6 violet and 6 cyan Xenite, plus a **Donadian Medal**.
- **Once a night per ship.** If everyone leaves, the attack is called off and can be tried again that night.

**Sabotage the Reactor.** On an Invasion Night, the Vorn Dreadnought's reactor runs hot behind **four power conduits** round its core:
- **Smash all four** (8 hits each) while reinforcements beam in every 20 seconds.
- **Then:** the reactor goes offline, the alarms stop for a while, and the **Dreadnought Vault** opens next to the core. Inside: 6–10 Red Xenite, the **Warlord's Banner**, Green Xenite and a 1-in-4 chance of a Power Cell.

**Invasion stock at the Fence** (Invasion Nights only):
- **Signal Jammer:** switch it on and no Vorn trooper, saucer or beast drops in within 48 blocks of you until dawn.
- **Flak Rockets** (4 a bundle): right-click to fire at the nearest Vorn Scout Saucer within 48 blocks, for 14 damage.
- **Salvage:** he buys Xenite (3 shards of any colour for a Token) and Power Cells (2 Medallions each).

**New advancements:**
- **Lucky Night:** Happy Hour, One-Armed Bandit, Jackpot!, Top o' the Mornin'.
- **Invasion Night:** Hold the Line, Meltdown, Radio Silence.

## New in 2.30: the Scrap Bin, and a day count you can't scramble

**The Scrap Bin.** Put Black Market goods in a Scrap Bin and, a second later, they're scrapped for **half what they cost**, paid into the bin. If the bin is full, the refund pops out on top.
- **What can be scrapped:** anything bought from a Black Market trader, a back room or Zorp (the pack's own goods, and vanilla goods like the Spectral Arrows, Bottles o' Enchanting or Nether Star).
- **Refunds come in what you paid:** Tokens, Medallions, Trophies, Blood Crystals, Xenite or Lucky Tokens.
- **Rounding:** something that cost **1 Token gives the Token back**. A 1-Medallion buy returns 4 Tokens, and a 1-Trophy buy returns 3 Medallions.
- **Bundles go back as bundles:** 16 Spectral Arrows bought for 3 Tokens return 1 Token per 16.
- **Upgraded gear:** returns half of its whole upgrade chain, as Old Barnaby always paid.
- **Old buy-backs:** gear that's only found in the world, and the **Lucky 7** (3 Trophies), scrap at Barnaby's old buy-back prices.
- **Never scrapped:** money (Tokens, Medallions, Trophies, Crystals, Xenite...), and vanilla items you mined or found yourself. Vanilla goods bought from a trader carry a hidden "bought" mark, so only those count.
- **Where to find one:** every Black Market has a Scrap Bin at the west end of **Old Barnaby's counter**, with a sign. Markets already in your world get theirs automatically. Barnaby also sells them (5 Tokens) to place anywhere: right-click a block face, and break it to pick it back up. Hoppers can feed one and empty it.
- **Old Barnaby** no longer buys things back (the bin does that), so his list is short again: his goofy goods (Lava Lamp, Portable Trash Can, Whoopee Cushion, Boombox, Ocarina), breaking Medallions and Trophies into change, Tokens for Diamonds, and the Scrap Bin.
- Black Market goods no longer say "no refunds".

**Blood Moons can't be knocked off schedule by `/time set`.** The pack used to count days from the world's total time, so typing a raw number such as `/time set 1000` sent the count back to day 0 and pushed the next Blood Moon up to 29 days away. The named commands (`/time set day`, `noon`, `night`, `midnight`) were always fine on 26.3. The pack now counts sunrises itself, and the count only goes up:
- **Counts as a new day:** a sunrise, a night slept through, or `/time set` to an earlier hour.
- **Also on the new count:** Lucky Nights, Invasion Nights, the Dark Auction's week and the mercenary's payday.
- **Existing worlds:** carry on from the day they were on.

**The Grave Charm costs exactly 10 Tokens** (the market's usual 1.5× markup no longer applies to it).

## New in 2.29: finding your way, and keeping your things

**The Newcomers' book is always up to date.** The book on the "Newcomers, Start Here" lectern is now built from the traders' real stock every time the pack is built. It lists where every trader stands (Cecil and Zorp included), the Bounty Board, then **who sells what**, by name only (no prices). Markets already in your world get the new book automatically the next time someone is nearby.

**A Black Market advancement tab.** Your first Black Market Token opens it. Goals include: your first trade, living through a Blood Moon, Lucky Night and Invasion Night, the Blood Moon record, assembling a Vorn Skiff, Cecil's gem, a Heartstone, placing a tinkering block, reclaiming a grave, and challenges for the Monstrosity, the Blood Eclipse, the Headless Horseman, a mothership boss and all six dungeon bosses in order.

**Crafting recipes** for the simpler tinkering goods. They appear in your recipe book once you've earned a token:

| Item | Recipe (shaped) |
|---|---|
| Tinker's Wrench | 3 iron ingots in a diagonal |
| Wireless Transmitter | ender pearl on top, redstone lamp in the middle, 3 redstone around it |
| Wireless Receiver | ender pearl on top, copper block in the middle, 3 redstone around it |
| Redstone Clock | a clock with 4 redstone around it |
| Sorting Chest | a chest with 4 comparators around it |
| Filter Hopper | item frame on top, then comparator, hopper, comparator |
| Vacuum Hopper | ender pearl on top, then ender pearl, hopper, ender pearl |
| Block Breaker | iron pickaxe over a dispenser |
| Block Placer | piston over a dropper |
| Item Compactor | a copper grate with 4 pistons around it |
| Lag Lens | a spyglass with 4 glass around it |

The Filter Hopper's recipe is 2 rows: the frame sits in the top-middle slot.

**Server settings** for ops: `/function bm:admin/settings`. Click to change:
- **Blood Moon interval:** every 10, 20, 30 (default), 45 or 60 days, or never on its own. A Crimson Effigy can still call one.
- **Block Breaker** on/off.
- **Skiff TNT bombs** on/off.
- **Magic hurts players** on/off: Cecil's staffs and bows, the Tidal Tear, the Gravewell, Prism and Starcaller blasts.

**The Grave Charm** (the Fence, 10 Tokens). Keep it anywhere in your inventory. When you die, everything you were carrying is laid in a grave where you fell instead of scattering, and you're told the grave's coordinates. **Only you can open it:** right-click the gravestone and your things come back, the charm included. Without the charm, death works as usual.

**`/function bm:admin/help`** now lists every admin command, including the settings. Click one to fill it into chat.

## New in 2.28: tinkering goods, and a glass cockpit

**Prof. Whiskerton** now sells redstone helpers (prices in Black Market Tokens). Each is a real vanilla block, so hoppers, redstone and pistons treat it normally. Right-click a block face with one to place it; break it to get it back.

| Item | Price | What it does |
|---|---|---|
| Filter Hopper | 5 | A hopper that only takes the items shown in **item frames on its sides**. It watches the item at the front of the line above it (a hopper or chest) or the loose items on top, and waits while that item isn't on its list. Wanted items move at normal hopper speed. With no frames it's an ordinary hopper. |
| Vacuum Hopper | 6 | Pulls loose items within 8 blocks onto itself every second. Lock it with redstone to switch it off. |
| Item Compactor | 6 | Every 5 seconds, gathers loose items and XP within 12 blocks onto itself, where they merge into full stacks. Fewer item entities means less lag. |
| Wireless Transmitter | 3 | A redstone lamp. While it's powered, every Wireless Receiver on the same channel turns on, at any distance (in loaded chunks). |
| Wireless Receiver | 3 | A copper block that becomes a redstone block while a transmitter on its channel is powered. **The channel is the item's name:** rename a transmitter and a receiver to the same name in an anvil. Unnamed ones share one channel. |
| Redstone Clock | 3 | Gives a redstone pulse every 1–60 seconds (it starts at 1). |
| Block Breaker | 6 | A dispenser that, when powered, breaks the block in front of it. The block drops as if mined. It won't break bedrock, portals or spawners. |
| Block Placer | 6 | A dropper that places the blocks it drops (when the space in front is free). Anything that isn't a block is dropped as usual. |
| Sorting Chest | 5 | Tidies itself every time it's opened: stacks are merged (respecting each item's stack size) and sorted A to Z. |
| Lag Lens | 3 | Right-click for the entity and dropped-item counts in the 3×3 chunks around you, plus the dimension's totals. |
| Tinker's Wrench | 2 | Right-click a tinkering block to read it. On a Redstone Clock, right-click adds 1 s and sneak + right-click takes 1 s off. On a Sorting Chest, it sorts it now. |

**Glass canopy.** The Vorn Skiff's dome (every paint, the UFO mount and the Display Skiff) is now clear tinted glass, so you can see the pilot sitting inside. The hull also sits a touch higher around the pilot, so your head clears the top of the dome.

## New in 2.27: the skiff's tractor beam, and a cockpit that fits

**Tractor beam.** Aboard your Vorn Skiff, **look up and right-click the key** to switch on a tractor beam. A column of violet light reaches 20 blocks down from the saucer (about 5 blocks across):
- creatures and other players under you are lifted up to just below the hull and held there until you switch the beam off or fly away. Then they drop, so mind the fall;
- dropped items and XP orbs float up into the saucer and straight into your inventory;
- it won't lift bosses (anything with more than 100 max health), NPCs, or players in creative or spectator.

*(Since 2.44 it needs no power.)* Look up and right-click again to turn it off yourself. The laser (right-click), the TNT bomb (look down and right-click) and sneak-to-land all work as before, even with the beam running.

**The pilot fits the cockpit.** Seated players used to perch on top of the dome with their legs sticking out over the hull. The skiff is now 1.5x bigger (about 4 blocks across), and the hull sits so your legs are inside the upper hull and your body and head are inside the glass dome. Skiffs already in your world pick up the new size the next time you board.

## New in 2.26: Blood Moon goods

Four new wares at the Blood Moon stall, paid in Blood Crystals, and a record to hunt for:

| Item | Price | What it does |
|---|---|---|
| Moon Pact | 6 Crystals | Sign it under a Blood Moon. Until dawn, every horror you slay pays 1-2 extra Crystals straight into your pack, but you take 50% more damage from everything. One pact a night, and it can't be torn up. |
| Thirsting Blade | 24 Crystals | A diamond-grade sword. Under a Blood Moon, every monster you kill with it adds +1 attack damage, up to +6. The bonus only applies while the blade is in your hand, and fades at dawn. |
| Vampire's Mirror | 12 Crystals | Use it to mark where you stand; use it again within 60 seconds to step back to that spot, even from another dimension. 30-second cooldown. It won't work in dungeons or the Market. |
| Crimson Hourglass | 10 Crystals | Turn it under a Blood Moon and the moon stands still for 2 minutes (the night is that much longer). Once per Blood Moon, announced to everyone. |

**Music Disc - Blood Moon** is an original track (about 1.5 minutes). Riders of Blood Moon steeds drop it 1 time in 4. It plays in any jukebox.

The disc's song is a new registry entry, so **restart the server** (not just `/reload`) after updating. The resource pack carries the track.

The Blood Moon item icons were also redrawn on vanilla bases in 2.25.

## New in 2.24: Cecil the Wizard, the chef's new menu, goofy goods and music

**Cecil the Wizard** has moved into the purple fortune teller's tent on the plaza. He's a hooded, grinning sorcerer with a crescent-bladed staff. He breathes, sways, turns to watch you as you walk past, and now and then raises his staff to cast a little spell. Markets already in your world get him automatically. He sells magic:

| Item | Price | What it does |
|---|---|---|
| Staff of Sparks | 24 Tokens | Right-click: a bolt hits the creature you aim at (16 blocks) and jumps to up to 3 more nearby, 6 damage each. 1.5 s recharge. |
| Gravewell Staff | 8 Medallions | Right-click: opens a gravewell where you look. For 3 seconds it drags monsters in, then bursts: 8 damage and they're thrown up. 12 s recharge. |
| Cecil's Crescent Staff | 4 Trophies | Hits like an axe (11 damage). Right-click: three homing crystal shards seek the nearest monsters, 7 damage each. 4 s recharge. |
| Prism Bow | 6 Medallions | Arrows burst into a rainbow nova where they land: 5 damage to monsters nearby. |
| Starcaller Bow | 3 Trophies | A fully drawn arrow calls five falling stars down where it lands, 6 damage each. One volley every 3 seconds. |
| Bloomheart (gem) | 9 Medallions | Right-click: you and everyone within 8 blocks get Regeneration II for 8 s (45 s recharge). While it's in your off hand, poison and wither won't stick to you. |
| Tidal Tear (gem) | 9 Medallions | Right-click: a wave rolls 10 blocks ahead. It shoves monsters back, deals 4 damage, slows them, and puts out fires (including you). 20 s recharge. |

Staffs, bows and the Tidal Tear hit monsters, animals and other players. They never hit you or anyone's companion.

**Chef Fromage's new menu.** Prime meat is now a great food on its own: eat it as it is for as much food as two steaks, plus a moment of Regeneration. The chef also cooks six new dishes from it:

| Dish | Price | Effect |
|---|---|---|
| Fire-Eater's Chili | 2 Prime Porkchop + 6 Tokens | Fire Resistance 8:00 |
| Deep-Sea Chowder | 2 Prime Chicken + 6 Tokens | Water Breathing 8:00, Dolphin's Grace 3:00 |
| Moonlit Kebab | 2 Prime Mutton + 5 Tokens | Night Vision 10:00 |
| Lucky Rabbit Pot Pie | 3 Prime Rabbit + 3 Medallions | Luck II 20:00, Jump Boost 5:00 |
| Hunter's Roast | 3 Prime Beef + 3 Medallions | Absorption III 4:00, fills you up |
| Featherlight Drumsticks | 2 Prime Chicken + 2 Medallions | Slow Falling 5:00 |

He also sells the **Grand Banquet** (6 Medallions + 2 Prime Beef). Set it down on a block and anyone can right-click it for a helping: food, Regeneration and Absorption. It has 8 helpings, and each person can take one every 30 seconds.

**Goofy goods.** Old Barnaby sells these, and they can also turn up in loot chests across the world:
- **Groovy Lava Lamp** (6 Tokens): set it on a block and it glows, with blobs drifting up and down. Right-click it to cycle through six colours.
- **Portable Trash Can** (5 Tokens): right-click and a trash can pops up in front of you. Anything you put in it is destroyed. It folds away when you walk off.
- **Whoopee Cushion** (3 Tokens): hide it on a block. Whoever steps on it (player or mob) finds out.
- **Boombox** (2 Medallions): set it down and right-click it to play the next track; it cycles through every music disc. Sneak + right-click to stop it.
- **Pocket Ocarina** (8 Tokens): right-click to play a note. Look up for high notes and down for low ones, across two octaves. Sneak + right-click to switch between nine instruments.
- **Display Skiff** (from Zorp, see below): a Vorn Skiff ornament that doesn't fly. Right-click it with a dye to repaint it (six colours), or sneak + right-click to change its decal.

Sneak + punch picks up a lamp, cushion, boombox or display skiff.

**Cecil joins the fight.** Cecil sells **Cecil's Summoning Gem** (4 Trophies). Use it and he appears beside you and follows you around:
- He fights from range: every 2 seconds he fires a poisoned bolt at the nearest monster within 14 blocks (5 damage + Poison II).
- He heals you when you're hurt: below 7 hearts, every 5 seconds.
- He has 60 health and 20 armour.
- Use the gem again to call him back to your side. Sneak + use to send him home; he bows and fades away.
- If he faints in battle, he fades away and the gem needs **5 minutes** before it can call him again (2.56).

**Magic hurts players now.** Cecil's staffs, bows and the Tidal Tear hit other players as well as monsters. That includes the Staff of Sparks' chain, the Gravewell's pull and burst, the crescent shards, the Prism and Starcaller blasts, and the wave. The Horseman's Heads, Soulreaver's Soul Rend, the Quake Maul and the Wither Nova already did. None of them ever hit **the player using them**, and none of them hit **companions** (Cecil, Wilfrey, the Frog with Mustache, Rufus the mercenary).

**Every bow in the market is sold by Cecil**, including the Fairy Bow, which used to be Vinny's. (The Flintlock is a gun, so Salty Sal still sells it.)

**Chef Fromage's Portrait** is a 2x2 painting of the man himself, sold by the chef (6 Tokens).

**The Emma Doll** (Cecil, 3 Trophies; only sold in the Black Market, never found in chests) is a chibi Emma, mid-wave. Set her on a block and right-click her to make her twirl. While she stands, anyone within 10 blocks of her is cured of harmful effects: poison, wither, slowness, weakness, mining fatigue, nausea, blindness, hunger, darkness, bad luck, and the infested, oozing, weaving and wind-charged effects. Good effects are left alone. Sneak + punch picks her up.

**Also in 2.24 (fixes and moves)**
- **The Bounty Board** is now the wooden notice board on the plaza, in front of the fountain. Tonight's bounty is pinned flat across its 3 x 2 plank face; right-click it to sign up. Its old joke signs are gone, and so is the balcony board from 2.23.
- **Vorn Skiff:** you now sit inside the cockpit, with the glass dome around you and the saucer at your feet. Before, you were perched on top of the dome.
- **The Fairy Bow, the Hero's Bow and the Bow of Light** have moved from Vinny to Cecil, with the same upgrades (Fairy Bow + 6 Medallions -> Hero's Bow; Hero's Bow + 3 Trophies -> Bow of Light).
- **The Display Skiff** is sold by Zorp now (6 Violet Xenite + 4 Green Xenite), not Salty Sal.
- **Zorp** stands in front of his counter aboard the motherships, so you can reach him. Zorps already aboard step out on their own.
- **Counters:** the Dockmaster's, the Fence's, Old Barnaby's and the Forge Pit's (and every other market counter) lose the floating slab that older markets had on top.

**The Vorn** no longer stand on a hoverboard. They walk on their own feet, with a walking animation. Vorn already in your world update automatically.

## New in 2.23: the Hollow King's tools wake up, and a round of fixes

**The Hollow King's tools** each have their own power now. All of them, plus two new pieces, are in his victor's vault:
- **Soulreaver** (sword). Right-click for **Soul Rend**: a sweep that hits everything within 5 blocks in front of you (12 damage and Wither II) and heals you a little for each one it hits. 8 s cooldown.
- **Gravedigger's Maw** (pickaxe) and **Barrow Spade** (shovel). Right-click to **dig out the 3 × 3 face** you're looking at. Containers are left alone, and it doesn't work inside dungeons or the market. **Sneak + right-click** switches between **Fortune** and **Silk Touch**.
- **Headsman's Grief** (axe). Now a proper weapon: Sharpness X, Smite VIII, **Looting V, Fire Aspect III**. Chop one log of a tree and **the whole tree falls**. This only works on natural trees (logs touching natural leaves), so log houses are safe. Sneak + right-click: Fortune / Silk Touch.
- **NEW: Reaper's Sickle** (hoe). Right-click for **Harvest Moon**: every crop within 6 blocks ripens at once (30 s cooldown). Sneak + right-click: Fortune / Silk Touch. It hits like a sword.
- **Witherstring** (bow). Its arrows leave a trail of souls and inflict Wither II.
- **NEW: Wings of the Damned** (elytra). Unbreakable, +6 armour (as tough as a chestplate), and flying into a wall never hurts you. **Hold sneak while gliding** and the wings push you forward, so you don't need rockets. On the ground, **crouch and look straight up for a second** to launch into the air. Then jump to start gliding. You leave a trail of souls, wither smoke and flames.

All of them show their evil names (☠ … ☠).

**Fixes and changes**
- **Mailboxes work.** When you placed a mailbox, its model ended up at your feet, away from the box you actually click. That's why it couldn't be opened, posted to or picked up. Mailboxes already in your world are repaired automatically.
- **Vacuum Satchel:** **sneak + right-click** now unfolds it into a barrel in front of you, the same way the Ender Pouch works. Walk away and it folds back up, keeping what's inside. A plain right-click still turns the auto pick-up ON and OFF. Items already inside an old satchel move over the first time you open it.
- **Soul Vials (new, very rare):** about 1 in 700 zombies, skeletons and spiders you kill leaves a Zombie, Skeleton or Spider Soul Vial. Use it on any monster spawner, including an empty Caged Spawner you've set down, and that spawner spawns that monster from then on.
- **Glowing mobs** (Blood Moon horrors, bioengineered beasts, Jackpot monsters) now only glow when you're **within 30 blocks** of them.
- **The Dimension Shifter** now comes only after the Ender Dragon: Zorp makes it from **4 Shulker Shells** + 6 Red Xenite. Where it takes you: in the Overworld or Nether, your **spawn point** there (your bed or respawn anchor), or a safe spot near 0, 0 if you don't have one. In the End, the obsidian platform.
- **Zorp** only leaves crash sites. He stays aboard the motherships, and you can trade with him there again.
- **UFO tractor beams** stop at the ground instead of going down to the bottom of the world.
- **Horseman's Head:** its attacks now hit **every mob**, animals included. Animals killed by the fire attack drop cooked meat. The Hallowed Head heals every mob except undead ones, which it still burns.
- **Golden Cheese Wheel:** feeds everyone within **25 blocks**. The Rat King now sells it for **10 Trophies + 64 Golden Carrots**.
- **Kraken:** the rider now sits in the middle of the body, and the body keeps up with you instead of trailing behind.
- **The Bounty Board** is now a real wooden notice board on the wall, with the current bounty pinned to it. **Where to find it:** in every Black Market, on the upper balcony, right beside the Newcomers' lectern (the one with the "Newcomers, Start Here" sign). Right-click the board on a Blood Moon, Lucky Night or Invasion Night to sign up for that night's bounty. On other nights it says there's no bounty.

## New in 2.22: fixes

- **Fixed:** the graveyard ghosts' (and the Banshee's), the Mimics' and Wilfrey's models vanished. Like the Vorn models in 2.20, a cleanup was only counting models that ride wolves.
- **Fixed:** Vorn guards on Dreadnoughts were spawning, but invisible, because the same bug removed their models. They show up again.
- **Bioengineered beasts glow green again**, and keep their sickly particles.
- **Vorn Skiff:** the pilot now sits over the saucer's centre, and the saucer's overlapping faces no longer flicker (z-fighting) when it moves. The bomb bay recharges in **20 s** (was 60).
- **Wind Burst I, II and III** enchanted books are sold by Prof. Whiskerton: 14 Tokens, 3 Medallions and 6 Medallions.
- **The Headless Horseman** no longer drops vanilla jack o'lanterns, so they can't be mistaken for his head. His head still drops 1 time in 10 when a player gets the kill.

## New in 2.21: night cosmetics, wings, the Experience Charm

- **Night cosmetics.** Blood Moon horrors, Lucky monsters and the Vorn (troopers, saucers, bioengineered beasts) sometimes carry a cosmetic charm, and they **wear its particles**, so you can see which ones to hunt. There are three per night, each rarer than the last: 3%, 1% and 0.3% of those monsters carry one. Kill a carrier and it drops its charm half the time.

  | Night | Uncommon | Rare | Very rare |
  | --- | --- | --- | --- |
  | Blood Moon | Crimson Drip Charm | Bloodbat Charm | Blood Moon Halo |
  | Lucky Night | Clover Charm | Gold Rush Charm | Jackpot Crown |
  | Invasion | Xenite Glow Charm | Tractor Beam Charm | Saucer Orbit Charm |

  The Vorn charms also turn up, rarely, in mothership stores and crash wrecks.
- **Angelic Wings and Evil Wings**: particle wings, hidden in the Hollow Throne's secret vault.
- **The Experience Charm** (Capt. Cheddarbeard, Rat Gang HQ, 10 Trophies): anywhere in your inventory, everything you kill drops twice the experience.
- **The Headless Horseman's song**: when he comes near you, music disc 13 starts playing for you and any other music goes quiet. It stops when he falls or rides away.
- **The Hollow Throne's loot chests** refill after every Blood Moon.
- **Fixed:** the Vorn and UFO models vanished in 2.20. They're back.

Charms work like the other cosmetics: keep one anywhere in your inventory, and one shows at a time.

## New in 1.27: the Headless Horseman, and a big round of fixes

Still Java 26.3. **Restart the server (or reopen the world) after updating.** This version adds new enchantments and damage types, and `/reload` can't load those. Items already in your world update to their new names and lore on their own.

### The Headless Horseman

He's a roaming boss of the Overworld night.
- **When he rides:** never in the first **15 days** of a world. After that he comes very rarely on an ordinary night, and much more often under a **full moon** or a **new moon**. He appears about 24 blocks from someone standing under open sky. Everyone within 30 blocks hears the cave stir and sees *"You sense an evil presence nearby..."*.
- **What he is:** a towering headless rider in black, carrying his own jack-o'-lantern head and a netherite spear. He rides a huge, fast **Hellsteed**. He has 360 health, Resistance and Fire Resistance, and hunts from 96 blocks away. Flames burn at his neck and under the steed's hooves, ash falls around him, and the night laughs and moans.
- **How he fights:** he **breathes fire** at the nearest player, **charges with his spear**, and calls up **Pumpkin Thralls** (skeletons with lit pumpkin heads, at most 6). At half health he enrages: Strength, more speed, more thralls and a ring of flame.
- **When he leaves:** at dawn he rides away, taking his thralls and steed. He also leaves if nobody is within 128 blocks for a minute and a half.
- **What he drops:** 10 to 16 Tokens, 2 to 4 Medallions, a Trophy (40%), a Heartstone (15%), netherite scrap, pumpkins and pie. **He always drops his head** (since 2.34; it was 1 time in 10).

### The Horseman's Head

The head is a weapon, and it can't be placed. Hold it in your **main hand**.

| Use | What it does |
| --- | --- |
| Melee | Hits as hard as a netherite sword but swings slower. Hits set the target alight. |
| Hold right-click | Breathes a **stream of fire**. The stream shrinks over 10 seconds, then the head needs 10 seconds to rekindle. Let go early and the fuel recovers on its own. |
| Sneak + hold right-click | Charges a **Fire Blast**. Let go to fire it. It hits up to about 35 blocks away, bursts over 4 blocks, and never breaks blocks. |
| Sneak + look straight down + right-click | Fires the **Nova** once the head is stoked. Kill monsters with the head to stoke it: 20 kills, or 12 under a full moon, a new moon or a Blood Moon. Blood Moon monsters count double. The Nova hits every hostile mob and every other player within 10 blocks, never you. |

Undead killed with the head drop extra experience.

**It grows stronger with the night** (Overworld only, while you hold it):

| When | Power |
| --- | --- |
| Night | Night Vision, ×1.5 damage, a glow of its fire around you |
| Full or new moon | As above, but ×2 damage, a 6 s cooldown, a faster blast charge and a smaller Nova requirement |
| Blood Moon | As above, but ×2.5 damage, +1.5 reach, Strength II, Speed II and Regeneration |

**Changing its fire:** hold the item in your **off hand**, look straight up, and right-click the head. This uses up one of the off-hand item.
- **Soul Lantern:** the head becomes the **Soulfire Head**. Its fire freezes instead of burning, and hits chill and slow the target.
- **Any Copper Lantern:** the head becomes the **Venomfire Head**. Its fire poisons. Undead wither instead, since poison doesn't work on them.
- **Plain Lantern:** the head goes back to the Horseman's Head.
- **A beating heart (a Heartstone):** the head becomes the hidden **Hallowed Head**, a support relic and a poor club.
  - Hold right-click: a **healing beam** that heals whoever it touches (players, villagers, pets and mounts). If nobody is in the beam, it heals you at half the pace. It burns the undead. It runs 10 seconds, then needs 10 to rekindle.
  - Sneak + right-click: sets down a **circle of Regeneration** (radius 5) for 10 seconds, with a 30 s cooldown.
  - Healing and kills stoke it. Then sneak, look down and right-click: everyone near you is healed and gets Regeneration II and Absorption II. Undead nearby are seared.
  - It gets the same night, moon and Blood Moon power-ups as the other heads, as faster healing, stronger circles and shorter cooldowns.

### Fixes and changes

**The Black Market**
- **Every market has a ladder shaft** from the end of its entrance tunnel up to the surface, with a signposted top. A market whose tunnel ends sealed in rock can always be reached now. Markets already in your world get their shaft the first time they load.
- **No more flooding.** Every block in a market that can hold water (iron bars, chains, dripstone, stairs, slabs...) is set dry. Older markets are fixed the first time they load under this version.
- Decor that floated after the counters were lowered sits on the counters again. The Blood Alcove's cages hang lanterns, the dock steps run the right way down to the pier, and the DOCKS sign hangs over the office's open side.
- **Salty Sal the Dockmaster is a rat**, at the same size as the other traders.
- **Rat Gang HQ:** the wall to the docks now reaches the ceiling, so you can't ender-pearl in anymore. The Captain sells two new prizes:
  - the **Hoard Sack**: your private 27-slot stash. Use it and a locked barrel appears in front of you that only your sack opens. It folds away, contents kept, when you walk off.
  - the **Golden Cheese Wheel**: a placeable trophy that keeps everyone within 50 blocks fed, like a full beacon. Sneak + punch to pick it up, right-click to turn it.
- **Who sells what:** all the armour (Smuggler, Kingpin, Hero and the Dawnbringer set) is with Sgt. Steelwhisker. The mail kit is at the Fence. The Newcomers' book now lists every trader and what they sell.
- **Rebalanced:** the Dawnbringer (Solar) set now costs Trophies. So do the Vampire Lord and Crimson sets, on top of their Blood Crystals.
- The market's lecterns were checked at all four turns a market can generate at. Each one faces the same way relative to the market in every turn.

**The Vorn**
- Their models vanish with them, so no bodies are left standing.
- Fewer of them at once on an Invasion Night, and Invasion Nights now hum, beam and crackle.
- Invasion Nights only start once someone has killed a Vorn aboard a Dreadnought.
- Bioengineered monsters lose the green outline and drip sickly particles instead.
- Vorn troopers and saucers drop **Red Xenite** 1 time in 100.
- The **Vorn Skiff** hides its harness (no more "helmet"), and its hull now rides on the skiff instead of trailing a tick behind.
- The **Dimension Shifter** works again. Its buttons had collided with the mercenary's.

**Items**
- The **Experience Flask** works in your main hand. It used to only work in the off hand.
- **Triple-jump boots** grant each jump's boost the moment you leave the ground, and you have 0.8 s to chain the next jump. They used to miss quick hops.
- The **Pocket Ender Chest** and the **Void Hinge** are retired. The new **Ender Pouch** (from the Void Rat) sets a real ender chest down in front of you, which folds away when you leave. Pocket Ender Chests you already have turn into Ender Pouches, and the Void Rat buys your Void Hinges back. Shulker boxes hinged before still open.
- The **Blue Marlin** has a new sprite, drawn from the reference art.

**Admin:** `/function bm:admin/horseman` summons the Horseman 10 blocks ahead. `/function bm:admin/horseman_heads` gives you all four heads.

## New in 1.26: the Bounty Board

Every Black Market now has a **Bounty Board** on the balcony beside the Newcomers' lectern. On special nights it posts a bounty. Right-click the board to sign it. Only kills made after you sign count, you can carry one bounty at a time (the Bloodbroker's Blood Bounty counts as your one), you get one per night, and bounties expire at dawn. Your progress shows on the action bar.

| Night | Bounty | Reward |
| --- | --- | --- |
| Blood Moon | Slay 8 Blood Moon horrors | 10 Blood Crystals + a Medallion |
| Lucky Night | Defeat 6 Lucky monsters | 3 Lucky Tokens + a Jackpot Scratch Card |
| Invasion Night | Down 8 Vorn invaders or bioengineered monsters | 6 Tokens + 4 Green Xenite, with a 10% chance of a Vorn Skiff part |

If two special nights overlap, the board posts the Blood Moon bounty first, then Invasion, then Lucky. The older Blood Bounty paper still works alongside it. Markets already in your world get the board automatically.

Also fixed: the Band of Regeneration now heals right after its 5 seconds (it used to wait about 10).

## New in 1.25: treasure of the wide world

Still Java 26.3. Inspired by Terraria.

**Accessories and tools**: each is a rare find in the vanilla chests that suit it, and also comes from Mimics and fishing crates. "Inventory" means anywhere in your inventory, off hand included.

| Item | Where | What it does |
| --- | --- | --- |
| Climbing Claws | jungle temples | In the air, push into a wall to climb; let go of forward to slide down slowly (inventory) |
| Umbrella | shipwreck supplies, outposts | Held in either hand, you drift down gently |
| Ice Skates | igloos | Boots: Speed II on any ice |
| Water Walking Boots | buried treasure, ocean ruins | Stride across water; fall in and you bob back up. Sneak to sink |
| Rod of Discord | ancient cities | Teleport where you look (24 blocks). Costs 2 hearts, more if used again within a few seconds. It can kill you |
| Bottomless Water / Lava Bucket | shipwreck supplies / ruined portals | Pour forever. Sneak + use soaks the fluid up (5x5x5) |
| Extendo Grip | outposts, mansions | +3 block reach in the off hand |
| Lifeform Analyzer | strongholds | Names the nearest rare monster within 64 blocks and points the way (inventory; held, it always reports) |
| Metal Detector | mineshafts | Held: counts ancient debris, diamond, emerald and gold ore within 8 blocks |
| Enchanted Sundial | desert temples | At night, skip to morning. Recharges in one full day; won't work on Blood Moons, Invasion or Lucky Nights |
| Band of Regeneration | dungeon chests | Regeneration I after 5 seconds without taking damage (inventory) |
| Cobalt Shield | fortresses | Immune to knockback while held |
| Obsidian Skull | bastions | Fire, campfires and magma blocks can't hurt you; lava still can (inventory) |

**Other new things to find**
- **Mimics**: 1 in 100 vanilla loot chests is a Mimic. It snaps shut and hops at you. Kill it and the chest comes back with its loot, plus a guaranteed accessory, 3-6 Tokens and maybe a Medallion. There are no Mimics inside the pack's own structures.
- **Fallen Stars**: on clear Overworld nights, stars streak down near players and land glowing. Ones still on the ground fade at dawn. Right-click with 9 to make a **Star Cloak**: when you're hurt, stars strike up to 3 nearby monsters (3-second cooldown). The Professor buys 3 for a Token and Lucky Whiskers buys 5 for a Lucky Token.
- **Fishing crates**: any catch can also bring up a Wooden (5%), Iron (1.5%) or Golden (0.4%) Crate. Right-click to open: Tokens, ingots, gems and a chance at an accessory (4% / 10% / 30%).
- **Sword shrines**: a very rare mossy shrine in grassy and wooded biomes, with a sword in stone. Pull it out to get the **Enchanted Sword** (Sharpness IV). At full health, right-click fires a sword beam. Ops can build one with `/function bm:admin/shrine`.

## New in 1.24: getting out of trouble, and rare monsters

Still Java 26.3.

- **The Surface Charm** is a rare find in Overworld loot chests (2-4% of dungeon, mineshaft, temple, stronghold, treasure, shipwreck, ruined portal, mansion, outpost, ancient city and igloo chests). Underground, right-click it to rise straight up to the surface. It's reusable with no cooldown. It refuses under open sky, outside the Overworld, inside the pack's own structures, or if only lava waits above.
- **The Lava Charm** is found in Nether chests: 15% of bastion treasure, 8% of other bastion chests and 8% of fortress chests.
  - If you're in lava with one anywhere in your inventory, it pulls you out on its own. Right-clicking it in lava also works.
  - It takes you back to the last safe ground you stood on, if that's within 64 blocks and still safe. Otherwise it searches the columns around you for safe footing.
  - It puts the fire out and gives 10 seconds of Fire Resistance. One use.
- **The Rainbow Charm** (Lucky Whiskers, 6 Lucky Tokens): a little rainbow arcs over your head.
- **Rare monsters**: about 3 in 1000 natural spawns of these mobs are a rare variant with double health and its own particles:

  | Mob | Rare variant | Charm |
  | --- | --- | --- |
  | Zombie | Cinder Revenant | Cinderheart Charm (embers) |
  | Skeleton | Starlit Skeleton | Starfall Charm (starlight) |
  | Spider | Glimmerweave Spider | Glimmer Charm (glowing motes) |
  | Creeper | Bloomcreeper | Bloom Charm (spores) |
  | Enderman | Voidwalker | Void Charm (void sparks) |
  | Blaze | Ashen Blaze | Ashfall Charm (falling ash) |

  Each rare monster has a 35% chance (+10% per Looting level) to drop its charm, plus 2-4 Tokens. A charm gives you the same particles. Like the other cosmetic charms, keep one anywhere in your inventory; one shows at a time, and the rare ones show before the shop ones. Ops can spawn them with `/function bm:admin/rare/<name>`.
- **Specter Sheets**: the Banshee now drops one half the time, +10% per Looting level. Each sheet gives **5 phases**, at least 5 seconds apart. Its first lore line shows the phases left, and the fifth phase tears it apart.

## New in 1.23: the Banshee's shroud

Still Java 26.3.

- **Specter Sheets**: the Banshee (Blood Moon graveyards, once per moon) drops them (rates changed in 1.24, see above). Face a wall and right-click one to **phase through it** (up to 12 blocks of wall, horizontally). The sheet is used up only when it works. Sheets refuse to work in or near the pack's own structures: the dungeons, the Black Market, graveyards, motherships, crash sites and the Hollow Throne. They also refuse if the far side lands in one of those places.
- **The Specter Charm**: sneak + right-click with 9 sheets to stitch one. Wear it in the **chest** slot.
  - Always: 30 blocks of safe fall, but 4 armor is taken away. Every other player within 5 blocks is shrouded in Darkness. The wearer isn't.
  - At night, or anywhere with light 7 or less: Speed III, Jump Boost II, Regeneration I, Night Vision and Fire Resistance.
  - On a Blood Moon, add Strength II and Resistance II.
  - In daylight under open sky you get none of that, and you catch fire (the charm's **Sunbane** curse).

## New in 1.22: the docks get busier, the dead get restless, and the mail goes through

Still Java 26.3. Anything that needs a real player was checked by the checkers, not hand-played.

**New goods**
- **The Blue Marlin** (Salty Sal, 6 Medallions): a sword with a marlin's bill for a blade (Sharpness VI, Looting III, +1 damage, +0.5 reach). Sneak + right-click a wall to **mount it** there as a trophy; it keeps its enchantments. Punch the trophy to take it back down.
- **Storm Balls** (Salty Sal, 4 for 3 Tokens): throw one and lightning strikes where it lands, clear skies or not.
- **The weather vials** now come from Salty Sal instead of Prof. Whiskerton.
- **Black Market Coffee** (Chef Fromage, 3 for a Token): every cup raises Speed and Jump Boost one level for a minute, up to V. When it wears off, the crash is just as big: Slowness and Weakness at the same level.
- **Skiff Paint and Decal Kits** (Zorp): six hull colours (Vorn Green, Crimson, Gilded, Midnight, Abyssal, Rose) and four decals (Clean, Racing Stripes, Rat Crest, Flames). Use a kit and your skiff wears it from then on.
- **Hostile UFOs** (Scout Saucers, the Abductor and the Overseer) have a 1-in-200 chance to drop a Vorn Skiff part.

**The Restless Dead** (Blood Moon nights)
- Every graveyard with a living visitor wakes.
- Restless Spirits rise from the graves every few seconds: ghostly, flying, and they drop **Ectoplasm**. Up to six at a time.
- At midnight **the Banshee** climbs out, once per moon. She's big and tough, and her wail brings darkness, slowness and a chill. She drops a pile of Ectoplasm, Blood Crystals, a Medallion and sometimes the **Ghost Veil** cosmetic.
- The Bloodbroker takes Ectoplasm for Blood Crystals, Tokens or the Ghost Veil.
- The dead lie down again at dawn.

**Mailboxes and couriers**
- **Mailbox** (Old Barnaby, 4 Tokens): set it down and you get its numbered **key**.
  - Anyone can right-click it to post the item in their hand.
  - Only the key (or the owner) opens it.
  - It's a ledger, not a chest, so breaking things around it spills nothing.
  - Sneak + punch your empty mailbox to pick it up.
- **Courier Whistle** (the Fence, 6 Tokens): hold the item to send in your off hand, blow the whistle and type a mailbox number. A courier rat delivers it anywhere, even to a mailbox far away, for 1 Token. The owner hears "You've got mail!" if they're online.

**The market**
- **Trader rats are bigger** (about 1.4×), so it's clear which rats trade. Existing markets catch up automatically.

**Less lag**
- A final build pass (`optimize.py`) makes the pack's commands cheaper without changing what they do:
  - **Typed entity searches.** Searches that tested every loaded entity now test only the kinds that can carry that tag. That's 329 of them, and they're only typed where the build can prove which kinds those are, including mobs that convert.
  - **Quiet dungeons and markets.** Dungeon puzzles, gates, effects and altars, and market effects, neon signs, crowds, traders' chatter and syncs, now run only while someone is nearby.
  - **Split once-a-second work.** The dungeon and market chores run half a second after the rest, so they don't all land on the same tick.
- **Measured on the 26.3 test server** with the stress-test world (about 2,600 loaded entities: several markets, ~20 dungeons, motherships), no players online:
  - The pack's average cost per tick fell from about **7.8 ms to about 3 ms**.
  - Its worst ticks (95th percentile) fell from about **33 ms to about 24 ms** (8 ms without the pack).
  - In the server profiler, the pack's share of tick time fell from about 19% to about 7.5%.
- **Cleanup:** 50 stale preview images, an unused copy of old loot tables, a superseded reference-builder tool, the retired 1.7 market builder and an unused alien model are gone. The built packs are unchanged. Structure files are now written byte-for-byte the same on every build.

**Checked**
- Every trader was spawned on the 26.3 server and its offers read back: 742 recipes (768 on the TEST build), 0 problems.
- Every trade price and exact item check accepts the item exactly as it drops from its loot table: 325 items (409 on the TEST build).
- Every macro function parses, and every entity data write was replayed without errors.

## New in 1.21: the Vorn Skiff, the Dawnbringer set, the Mining Drill and a friendlier market

Still Java 26.3. As with 1.20, anything that needs a real player was checked by the checkers, not hand-played.

**The Vorn Skiff** (rare)
- Six salvaged parts make one flying saucer.
  - **Crash-site wreckage** holds the Hull Plating, Canopy Dome and Gravitic Coil (about 1 crate in 8).
  - **Mothership store barrels** hold the Navigation Core, Plasma Emitter and Micro-Reactor (about 1 barrel in 20).
  - **The Dreadnought's armory** always holds one or two parts of any kind.
- With all six in your inventory, right-click any part to assemble the **Vorn Skiff Key**.
- **Right-click the key** to call your skiff and climb in. It's a harnessed happy ghast in a saucer hull, about **four times faster**. Fly it like a happy ghast; sneak to get out, and it folds itself away a few seconds later.
- **Aboard:**
  - Right-click fires a **plasma laser** (64 blocks, 5 hearts).
  - Right-click while looking steeply down drops a **charged TNT bomb**: twice a normal blast, one TNT from your inventory, 60-second recharge.
- It won't fly in or near dungeons, crypts, the Hollow Throne or a Black Market, and it sets you down if you try.

**The Dawnbringer set** (Madame Velour; Medallions + gold blocks): the Vampire Lord's opposite.
- **Full set in daylight under open sky:** Strength, Haste and Fire Resistance.
- **Sunburst:** look straight up and hold sneak for a second to **arm** it (do it again to disarm, so ordinary sneaking stays ordinary). While armed, hold sneak for 1.5 seconds. A 10-second healing sun gives Regeneration II to every player and tame creature within 8 blocks. It recharges in 5 minutes.

**The Vorn Mining Drill** (Zorp: 2 Power Cells + 8 Red Xenite)
- Hold right-click to drill in any direction, one block every other tick. Drops fly to you.
- It runs on **Red Xenite**: each shard is 64 blocks, it refuels itself from your inventory, and the bar shows its charge.
- The **Vorn Drill Bit** (Zorp, or sometimes the Dreadnought) upgrades it to **Mk II**. Sneak + right-click then switches **3 × 3** drilling on or off.
- It won't bite inside dungeons, crypts or a Black Market, and leaves containers and unbreakable blocks alone.
- Fortune's Favor's 3 × 3 mining now respects the same places.

**Rat portraits**
- The five rat sprites (Chef, Lucky, Captain, Professor, Sergeant) are now framed **2 × 2 paintings**, **banners** and **shields**.
- They're found in crash sites and motherships (and in dungeon chests on the TEST build).

**The market**
- **Vinny, the Fence and Old Barnaby** stood two blocks behind their counters, just out of reach. They now stand at them, in existing markets too.
- **"Newcomers, Start Here":** a lectern just inside the vault door, under a floating sign. Its book lists every trader, where they stand and what they sell.
- **The Rat Gang HQ** (behind the mouse hole) is worth the crawl now:
  - Capt. Cheddarbeard sells the **Whisker Lantern**. In your off hand it gives Night Vision, and every hostile mob within 20 blocks glows.
  - His **Rat King's Crown** makes the rats bow to their king: Hero of the Village prices from every villager trader in a Black Market.

## New in 1.20: the Vorn, new goods and a tidier market

Still Java 26.3. Mechanics that need a player (jumps, flight, rides, the satchel) were checked by the command, NBT and logic checkers but not hand-played: please report anything odd.

**The Visitors, part 3: the Vorn**
- **There are two fleets.** The Donadians (Zorp's people) are friendly traders. The **Vorn** are a hive that bioengineers whatever it finds. Books and NPC chatter tell the story.
- **Crash sites** are carved into the real ground the first time someone comes near. The crater follows the hillside, so no more floating wrecks or square patches of flattened land. Zorp has left them (existing ones pack up). A wrecked supply chest holds a Mothership Chart.
- **Motherships** are about three times rarer. Their stores now hold loot barrels: shards and supplies, never Zorp's goods. Zorp lives only on the mothership.
- **Zorp** no longer sells what the Xenite Altar can make (ray gun, tractor beam, cloaking device, dowser, gravity boots). He sells new tech instead.
- **The Donadians look like Donado** in a teal palette, without the green disc underneath. The disc became the Vorn hoverboard.
- **Invasion nights:** about 1 night in 30 that isn't a Blood Moon or Lucky Night (or `/function bm:admin/invasion_now`).
  - Vorn Troopers ride hoverboards and fire plasma. Scout Saucers (UFOs) swoop and shoot back; shoot them down.
  - Bioengineered monsters glow green: oversized slimes, giant phantoms that dive from the open sky whether or not anyone slept, and a third of ordinary night spawns.
  - Everything drops Xenite shards, every colour.
  - At midnight a boss lands: the **Warlord** or the **Abductor**. Both drop Power Cells.
- **The Overcharged Beacon** (Zorp, for Power Cells) summons the **Supercharged Overseer**, on invasion nights only. Only the Overseer drops the **Gravitic Core**: hover-flight in survival.
- **The Vorn Dreadnought** is an incredibly rare, hostile red mothership. It has Vorn guards, the **Quake Maul** (right-click: a shockwave) and the **Vorn Saucer Crown** cosmetic.
- **Red Xenite** can be socketed at the altar so the item makes you grow while held or worn. A second red shard flips it to shrink. Infuse a crossbow or a bow with 8 red shards for a **Growth Ray** or **Shrink Ray**. The effect is permanent on mobs (never the Ender Dragon) and lasts 30 seconds on players.

**New goods**
- **Vacuum Satchel** (Zorp, the Fence's back room): 27 slots. Right-click switches it on or off; while on, it pulls dropped items within 6 blocks into itself. Sneak + right-click opens it.
- **Tool fusion** at the Xenite Altar: sneak + right-click with a tool in each hand. The main tool also mines like the off-hand one. Costs 8 levels; at most two capabilities.
- **Dimension Shifter** (Zorp): a menu to the Overworld, the Nether or the End, each to a safe spot. Never the Hollow Throne.
- **Triple Jump Boots** jump higher on the second and third hop. **Spring-Loaded Boots** charge while you hold sneak (2 to 5 blocks).
- **Void Totem** (the Void Rat) pulls you out of the void. **Pocket Ender Chest** (the Void Rat). The **Void Hinge** upgrades a shulker box so sneak + right-click opens it from your hand.
- **Experience Flask** (Prof. Whiskerton) stores and returns your XP.
- **Sanguine Fang** (the Bloodbroker): in your off hand, each kill heals half a heart. The **Vampire Lord** set now really heals: two full hearts per kill.
- **Rocket boots** kick about twice as hard (~15 blocks a burst).
- **The Rat Bank** also keeps Blood Crystals, all four Xenite colours, Ember Scales and Void Shards.

**The market, tidied**
- **Counters** are one block high. The old ones had a slab floating on top.
- **The Dark Auction's tiers** now rise away from the podium. **Cushions** (new in 26.3) are the seats there, in the tavern and on the plaza benches.
- **Signs** face the walkway they belong to.
- **Water:** every market sweeps away any water that isn't the fountain, the river or the falls. It runs when the market is first visited and again every minute while someone is inside, and it restores the docks' floor where water took it.
- **Salty Sal, Dockmaster**, now works the dock office (existing markets get him too):
  - **MLG Water Bucket**: carry it and it splashes water under a long fall, then scoops it back. 3 charges, one returns every 20 s. Not in the Nether.
  - **Water Charm**: puts you out when you catch fire, 5 times.
  - **Kraken Conch**: blow it in water to ride a kraken. Very fast swimming, and you breathe while riding.
  - **Gold Doubloon** (5 Trophies + 5 Hearts of the Sea): while you carry it, every hostile mob you kill has a 1-in-200 chance to drop a Token.
  - **Rare Blue Axolotls**, the Fishbowl Helmet, the Coral Crown, Bubble Trail Boots, the Captain's Cutlass, a Flintlock Pistol, Anchor Boots and Messages in a Bottle (treasure maps).
- **Black Market Keys** return to looted crypts every Blood Moon.
- **Graveyards** have 23 new epitaphs, and about half the graves have none.
- **Lucky Prime animals** only glow while someone is within 10 blocks.
- **The Golden Donado** (still a Dark Auction lot here) no longer tends crops. Set it down and no monster spawns within 32 blocks of it, a 64 x 64 area.

## New in 1.19: Minecraft 26.3

1.19 is the same pack as 1.18, rebuilt for **Java 26.3**. It needs 26.3 and won't load on 26.2. Keep using 1.18 on a 26.2 world.

**Fixed while porting.** These were caught by running the pack inside the real 26.3 server:
- **Trade payments.** Tokens, keys and gear that come from loot tables stored their hidden version number as a different number type than the trades ask for, and the game compares that exactly. Every one of the 124 payment items failed to match its trades.
  - Loot tables now write that data exactly the way trades do.
  - Items already in players' inventories are fixed automatically within a second, by the existing item auto-update.
  - This mismatch most likely existed in the 26.2 builds too.
- **Explorer maps.** In 26.3 the map function draws onto whatever item it's given, so a map started from a blank map came out as a blank map with map data attached. The Smuggler's, Gravedigger's, Croaker's and Mothership maps (and the TEST build's dungeon maps) now start from a filled map. Cheddarbeard's Treasure Map is now 26.3's own Buried Treasure Map item, and the Sealed Explorer's Map opens into 26.3's own Trial Chamber or Woodland Mansion map item.
- **Display blocks.** The lectern ledger, the portrait plinths, the dowsing outlines and the bloom flowers used the old block format, which 26.3 rejects. They would have shown as nothing.
- **Falling lanterns.** 23 of the market's hanging lanterns hung from thin air or from a sideways chain, so the first block update near them (and placing a market) dropped them as items. This was a layout bug from the 1.13 market rebuild.
  - The terrace and balcony rows now hang under the floor edge, and the alley festoon's lanterns hang from upright links.
  - The rest got a short chain up to the rock.
  - The build now refuses any lantern without support. The Frog Hut's two firefly bushes and the Keep's eyeblossoms (TEST build) also had no soil and now do.
  - Markets already in your world keep their old layout. New markets, and any placed with the admin command, are fixed.
- **Motherships are rarer:** about one every 120 chunks of spread instead of 56, so roughly a fifth as many. Ones that already generated stay.
- **Rocket Boots kick harder:** each mid-air burst now lifts you about 7 blocks instead of about 3. The Mk II's two bursts stack.
- **Vanilla mob drops** (blaze, enderman, ghast, hoglin, magma cube, piglin brute, shulker, wither skeleton) are rebuilt from 26.3's own tables, with the Black Market currency drops added on top as before.

**Unchanged.** Every trade (630 offers across all traders), every price, every item and every mechanic is identical to 1.18.

## New in 1.18: Standing, the Dark Auction and the Gilded Gutter

**Standing** is your reputation at the market, one score across every market in the world.
- **Earning it:**
  - Buying from a market trader earns the price in Token value: a Token is 1, a Lucky Token 5, a Blood Moon Crystal 3, a Medallion 9 and a Trophy 54.
  - Currency swaps and Old Barnaby's buy-backs earn nothing.
  - Deeds: +20 for a finished Blood Bounty, +10 for a Jackpot monster, +50 for each first boss victory (Phase 2).
- **Tiers:** Stranger 0, **Regular** 150, **Associate** 500, **Partner** 1,500, **Family** 4,000.
- **Checking it:** type `/trigger bm.standing`. It works for every player, operators or not, and shows your title, your points and a bar to the next tier.
- **Regulars and above** are greeted by name by the traders.

**Your key follows your Standing.** At Associate, Partner and Family, any older Black Market key you carry turns into the **Silver Key**, the **Gold Key**, then the **Rat King's Key**, in the same slot. The vault door accepts every key, so nothing that worked before stops working.

**Back rooms.** A ledger on every trader's counter opens a menu of extra stock:
- One item for Regulars, another for Associates, and a signature item for Family.
- You pay from your inventory; no trade is involved.
- The full list is in the table below.

**Members' gates.** The iron bars stay shut. The ledger at each gate waves a good-enough key through.
- **The Auction Hall:** a Silver Key or better.
- **The Gilded Gutter:** a Gold Key or better.
- **The Captain's den front door:** the Rat King's Key. The mouse hole still works too.

**The Dark Auction.**
- **When:** every 7th in-game night, and on every Blood Moon night. Doors open at dusk; the first lot is called at midnight.
  - The sign by the gate counts the days.
  - A sale night you sleep through is held the next night instead.
- **No key?** While the doors are open, the gate ledger sells a **one-night pass** for 2 Medallions.
- **Bidding:** five lots are sold one at a time.
  - Right-click the **Bidding Paddle** handed out at the door, or the ledger on the podium, to bid +1, +2, +5 or +10 Medallions.
  - Each lot sells when a 10-second countdown runs out with no new bid. Every bid restarts it.
- **Paying:** your Medallions are taken when you bid, in this order:
  1. your inventory;
  2. your Rat Bank balance;
  3. Trophies, broken into 6 Medallions each, with the change handed back.
- **Escrow:** your bid is held against your name.
  - **Outbid:** you're refunded at once, or the next time you're online.
  - **Win:** the lot is handed over, on your next login if you'd left.
  - **A crash, restart or `/reload` mid-sale:** everyone is refunded.
- **Rival bidders:** Lord Squeakington, Madame Nibbles and the Gentleman in Grey sit in the stands and push prices toward a hidden reserve. If one of them wins, the lot goes back into the pool.
- **The lot pool:**
  - **Headline lots (★):** one per sale, always called last.
    - Wings of the Rat King, the Golden Donado and the Rat King's Signet are one per world.
    - The Mercenary Contract and the Ring of Three Burrows are one per player.
    - The Pocket Rift has no limit.
  - **Very rare cosmetics (✿):** about one sale in three.
  - **Regular goods** fill the rest.
  - The Lucky 7 and the Ravenous Heart are **not** sold.

**The Gilded Gutter** is the Partners' lounge.
- **The Concierge:**
  - Three goods that change every in-game week.
  - Repairs to the item in your hand for 2 Medallions.
- **The Rat Bank (the Teller):**
  - Deposit Tokens, Lucky Tokens, Medallions and Trophies, kept against your name. They're safe from death and lava.
  - Take back 1, 10 or all of any of them.
  - A **Banker's Card** opens your account from anywhere.
  - Interest is off unless an operator turns it on.

**New goods:**

| Item | What it does | Where |
|---|---|---|
| Ring of Three Burrows | Set three homes in any dimension and travel to them: 3 seconds standing still, 2-minute recharge, not in dungeons or the Hollow | Auction ★ (one per player) |
| Pocket Rift | Raises a lit End portal 3 blocks ahead. 3 charges: sneak + use beside it to fold it back up and get the charge back, or sneak + use with 4 Eyes of Ender to add a charge | Auction ★ |
| Smuggler's Jar | Bottles a creature 3–8 blocks away with all of its data (name, gear, owner, trades, health, age) and lets it out anywhere. Other players' pets are refused | Auction, Fence's back room (Family) |
| Mercenary Contract | Hires **Rufus Gnaw**, rat for hire: crossbow at range and a blade up close. Orders: follow, guard a spot, or scavenge loot. Wages are 1 Token a day; he ranks up with service (Recruit, Veteran, Captain); if he falls, he's patched up for 2 Medallions | Auction ★ (one per player) |
| Golden Donado | Statue. Crops within 8 blocks grow a stage every minute, and baby animals grow up faster | Auction ★ (one per world) |
| Donado Trophy | Decorative statue; right-click to turn it, sneak + punch to pick it up | Auction, Velour's back room |
| Wings of the Rat King | Unbreakable elytra: +6 armor, +3 toughness, Regeneration while gliding | Auction ★ (one per world) |
| Rat King's Signet | +2 Luck in the off hand; Standing earned ×1.25 while you carry it | Auction ★ (one per world) |
| Spawner Crowbar (3 uses) / Caged Spawner | Pries a monster spawner loose and sets it down elsewhere | Auction, Barnaby's back room (Family) |
| Lodestone Locket | Toggle; pulls dropped items and XP within 7 blocks | Auction, Steelwhisker's back room |
| Banker's Card | Opens your Rat Bank account anywhere | Auction, Fence's back room |
| Fair Weather Bell | Clears rain and storms for a day, once a day | Auction, Barnaby's back room |
| Sealed Explorer's Map | A map to a Trial Chamber or Woodland Mansion | Auction, Fence's back room |
| Rat Gang Portrait | A 2×2 painting | Auction, Velour's back room |
| ✿ Auroral Crown | Hat with a slow ribbon of northern lights | Auction, Whiskerton's back room (Family) |
| ✿ Brass Wing Scroll | Turns a plain elytra into clockwork brass wings (Restore undoes it) | Auction, Velour's back room (Family) |
| ✿ Rat Familiar | A tiny rat rides on your shoulder | Auction, Cheddarbeard's back room (Family) |
| ✿ Bloomwalker Boots | Flowers bloom in your footsteps and fade | Auction, Lucky's back room (Family) |
| ✿ Showstopper Charm | Every kill ends in gold confetti | Auction, Vinny's back room (Family) |
| ✿ Market Crest Scroll | Puts the Black Market crest on your shield | Auction, Steelwhisker's back room (Family) |

**Back rooms:**

| Trader | Regular | Associate | Family |
|---|---|---|---|
| The Fence | Sealed Explorer's Map, 3 Tokens | Banker's Card, 3 Medallions | Smuggler's Jar, 6 Medallions |
| Old Barnaby | Fair Weather Bell, 6 Tokens | 2 Totems of Undying, 4 Medallions | Spawner Crowbar, 8 Medallions |
| Madame Velour | Rat Gang Portrait, 4 Tokens | Donado Trophy, 4 Medallions | Brass Wing Scroll, 2 Trophies |
| Vinny 'Two-Blades' | 16 Spectral Arrows, 3 Tokens | Netherite Upgrade Template, 3 Medallions | Showstopper Charm, 2 Trophies |
| Sgt. Steelwhisker | Lodestone Locket, 8 Tokens | 3 Wither Skeleton Skulls, 4 Medallions | Market Crest Scroll, 2 Trophies |
| Chef Fromage | A whole cake, 2 Tokens | Enchanted Golden Apple, 6 Medallions | 3 Enchanted Golden Apples, 2 Trophies |
| Prof. Whiskerton | 16 Bottles o' Enchanting, 3 Tokens | Book of Mending, 4 Medallions | Auroral Crown, 2 Trophies |
| Lucky Whiskers | Jackpot Scratch Card, 4 Lucky Tokens | Heartstone, 15 Lucky Tokens | Bloomwalker Boots, 2 Trophies |
| Capt. Cheddarbeard | Buried Treasure Map, 3 Tokens | Heart of the Sea, 3 Medallions | Rat Familiar, 2 Trophies |
| The Bloodbroker | Ominous Bottle, 6 Crystals | Nether Star, 24 Crystals | 3 Heartstones, 1 Trophy |

**Family** members' portraits (their player heads) also go up on plinths around Fountain Plaza, four at most.

**What stayed the same:**
- **Trades:** `tradediff.py` against 1.17 shows every trader's offers unchanged, on both builds.
- Scratch cards, Lucky Tokens, the graveyard, the crypt and the Warden are untouched.
- Everything new is bought through menus that match currency by its Black Market id only, so it can't hit the NBT mismatch that broke trades before.
- **Markets already in your world** get the new ledgers, rats and counters automatically the first time you visit.

## New in 1.17: Lucky Nights get luckier

**Lucky Nights:**
- **Every Overworld hostile can be Lucky now.**
  - Slimes, silverfish, endermites, evokers, vexes, ravagers and guardians join the Lucky roll. They can only be Lucky, not Elite, Champion or a Blood Moon horror.
  - The 26.x parched skeleton joins every tier.
- **Monsters already out when a Lucky Night begins** get their 10% Lucky chance too.
- **Lucky monsters sparkle four times a second** near players, so they're easier to spot.
- **Jackpot monsters**, on Lucky Nights only, at about 1 in 250 Overworld hostile spawns:
  - 35% bigger, with triple health, Strength II and 15% more speed.
  - A gold glow you can see through walls, and enchanted gold armour on anything that can wear it.
  - They drop 6–10 Tokens, 3–5 Lucky Tokens, a 50% chance of a Medallion, and a **Jackpot Scratch Card**: one card, five plays, using the normal scratch-card prizes.
- **Lucky Prime animals:**
  - About 1 in 250 farm animals, or 1 in 50 on a Lucky Night.
  - They glow gold, are bigger, and drop **5 pieces** of their Prime meat.

**Fixes:**
- **Rocket Boots** only fire on a fresh press of jump once you're properly airborne. The take-off jump no longer triggers a burst.
- **Xenite Altar:**
  - A plain click (right or left) now works the altar: socketing, or the reminder.
  - Picking up a placed altar is now **sneak + punch**, so the altar can't vanish while you're trying to socket.
- **Market:**
  - The Void Rat customer has left the Blood Alcove; Void Rats stay rare finds in the outer End.
  - The VIP room (the Gilded Gutter) had its south side open to the cavern. It's walled up now, including in markets you've already found.

**Not changed:** trades. `tradediff.py` against 1.15 shows the only differences are Zorp's (the rocket boots and the updated descriptions on the Tractor Beam, Dowser and Altar).

## New in 1.16: playtest fixes and rocket boots

**Fixed:**
- **Xenite trades.** Zorp (and the mothership quartermaster) refused real shards. Prices now check only the item's identity, name, model and stack size, never its glint. The Chef's Prime-meat prices and Old Barnaby's buy-backs for six builder items had the same glint check and lost it too. Every other price is unchanged.
- **The Xenite Altar does something now.** Every right-click was being thrown away before the altar could see who clicked. Socketing and infusing work as described below.
- **Donado:**
  - His sword sits in his right paw, blade forward and up, and it follows his paw as he walks, runs and jumps.
  - He sits with his legs out in front of him; before, he knelt.
  - Donados you already have update the next time they move.
- **Market:**
  - **Chef Fromage** and **Lucky Whiskers** stand in front of their counters; behind them, a rat-sized trader was hidden. Markets you've already found are fixed automatically.
  - Crowd rats sitting on stairs now sit on the seat, not inside the step.
- **Grappling Hook:** no more Slow Falling when you let go. Letting go mid-air is a real fall now.
- **Levitation Wand (Void Rat):**
  - It only lifts off from solid ground now.
  - Before, using it again in mid-air every 2 seconds stacked the hops into an endless climb.

**New:**
- **Nameplates.**
  - Every trader shows their name above their head, in their colour: market traders, Zorp, the quartermaster, and the Ember and Void Rats.
  - The plates only render within about 13 blocks and never through walls.
- **Rocket Boots** (Zorp: 12 green + 8 violet):
  - Press jump again in mid-air for a rocket burst of about 7 blocks (1.19; it was about 3). You get 1 extra jump, plus +3 Safe Fall.
  - Landing reloads it.
  - It won't fire while flying, gliding or in water.
- **Rocket Boots Mk II** (Zorp: your Rocket Boots + 12 cyan): 2 extra jumps, more armour and toughness, +5 Safe Fall.
- **The Tractor Beam runs on Violet Xenite**, at 5 pulls per shard taken from your inventory, like the Ray Gun's green ammo.
- **The Xenite Dowser** outlines each diamond, emerald and ancient debris block it finds with a glowing shape that shows **through stone** for 10 seconds. Diamonds glow cyan, emeralds green and debris orange.

**Trades:**
- Every trader's offers were compared with 1.15 using `tradediff.py`. Apart from the glint fix above, the only changes are Zorp's: the two rocket boot offers, plus the new descriptions on the Tractor Beam and Dowser.
- A new check, `check_logic.py`, catches the two mistakes behind this round's bugs:
  - a click handler that clears the click before reading who clicked;
  - a price that tests anything beyond the safe item fields.
  It flags the 1.15 build and passes this one.

## New in 1.15: Donado and the Donadians (the Visitors, part 2)

**The Donadians** are the alien race now. They're modelled on your alien Donado build: teal patterned skin, red eyes, a black forehead stripe and open muzzle, pointed ears, white antennae, and a dark coat with teal trim, standing on a glowing lime hover-disc.
- **Zorp is a Donadian now.** His offers are the same, plus one new item (below).
- They have three idle moves: the antennae wiggle, they blink, and the jaw drops when they talk. They also breathe and turn to look at you. Crew members mutter now and then in speech bubbles.
- They come in three outfits: crew (dark coat), scientist (lab coat) and officer (red coat).

**Motherships** (first version) hover about **200 blocks up** over most Overworld biomes. They avoid the high peaks and caves, and they're rare: roughly one every 900 blocks. They only appear in new chunks.
- **Boarding:**
  - Stand in the **green tractor beam** under the ship and it lifts you aboard. The beam reaches down to the ground or the sea.
  - To leave, step back into the beam hole and **tap sneak once**: you float gently down until you land.
- **Lower deck:**
  - the holding pen, with abducted cows, sheep and pigs, and Donado in a cell
  - a Xenite reactor ringed with six crystal deposits you can mine
  - the stores
- **Main deck:** the bridge with its viewport, a lab, crew quarters and a mess hall where the **quartermaster** trades (Zorp's goods). A glass dome sits in the middle with a spinning Xenite hologram.
- Ten Donadian crew are spread around the ship.
- The whole ship is lit, and monsters can't spawn inside.
- To find one, buy a **Sealed Mothership Chart** from Zorp (4 green + 4 cyan) or use `/locate structure bm:mothership`. To build one over your head, use `/function bm:admin/place_mothership`.

**Donado** is a scrappy cream-coloured dog in a patched grey shirt, locked in a mothership cell.
- **Getting him:**
  - Right-click him to set him free. It's free, and he becomes your companion, just like the Frog with Mustache.
  - The cell stays empty for 5 minutes after he leaves (2.56).
  - If you already have a Donado, right-clicking the cell calls yours back to you.
- **Gear:**
  - Right-click him holding a **weapon** (sword, axe, spear, trident or mace) or **armour** and he equips it. His helmet shows on his head, in all 8 vanilla helmet types.
  - **Sneak + right-click** him empty-handed and he drops your gear back.
- **Behaviour:**
  - Right-click empty-handed to make him wait or follow.
  - He fights what you fight and defends you.
  - He has 40 health and heals slowly. Feed him meat to heal him faster.
  - When you take the beam down, he teleports to you once you land.
- **Animations:**
  - **idle:** he breathes, blinks and wags his tail
  - **walking** and **running** (2 frames each, arms and legs swinging; he leans in when he runs)
  - **jumping**
  - **sitting** while he waits

**Nothing existing changed:**
- Zorp's offer list gained the chart, so only Zorp re-syncs (on his own checksum).
- No other trader's offers and no existing item changed. Every trader function and item was compared against 1.14 and is byte-identical, so no items are re-stamped.
- The Frog with Mustache and Wilfrey share the equipping code with Donado and are unaffected.

**Coming later:** the full mothership dungeon (puzzles, the Overseer) and Visitor Night.

## New in 1.14: the Visitors, part 1

**Crashed saucers** appear on the surface in plains, deserts, savannas, badlands, snowy plains, meadows, taigas, forests, windswept hills, cherry groves and pale gardens. They only generate in new chunks. Each is a smoking crater with a tilted saucer, scattered wreckage, Xenite crystal deposits, a **Xenite Altar**, and **Zorp, Collector of Shinies**, an alien trader who stays put. To find one, use `/locate structure bm:crash_site` or `/function bm:admin/place_crash_site`.

**Xenite crystals:**
- Mine a glowing deposit (pickaxe) for 2–4 shards of its colour: **green** (energy), **violet** (gravity) or **cyan** (resonance).
- Deposits only exist at crash sites, so each site is worth about 15–20 shards.

**Zorp's goods (priced in shards):**

| Price | Goods |
|---|---|
| 16 green | **Ray Gun**: a beam of light dealing 7 damage to the first creature it hits, up to 40 blocks. 4 shots per Green Xenite shard, drawn from your inventory. It never hits players, villagers, traders or your allies. |
| 12 violet | **Tractor Beam**: pulls items and XP along your gaze straight to you, and floats creatures in the beam up into the air |
| 12 cyan | **Cloaking Device**: 45 s of invisibility plus Speed. Reusable, with a 4-minute recharge. |
| 10 cyan | **Xenite Dowser**: lights up any diamond, emerald or ancient debris within 8 blocks. Reusable, with a 10-second recharge. |
| 16 violet | **Gravity Boots**: iron boots with lower gravity, higher jumps and +4 safe fall |
| 6 green + 6 violet | **Xenite Altar**, so you can have your own at home |
| 2 of one colour | 1 of the next (green → violet → cyan → green) |
| 3 of any colour | 1 Token |

**The Xenite Altar:**
- **Right-click** with gear in your hand and a shard in your off hand to **socket** it. Each item gets one socket.
  - Green: +1.5 Attack Damage.
  - Violet: +3 Safe Fall and +10% Knockback Resistance.
  - Cyan: +1.5 Luck and +0.5 Reach.
- **Sneak + right-click** to **infuse**. Keep the shards in your off hand:
  - any boots + 6 violet → gravity-infused (your boots keep their enchantments)
  - compass + 6 cyan → Xenite Dowser
  - crossbow + 8 green → Ray Gun
  - glass bottle + 4 cyan → Cloaking Device
  - ender pearl + 6 violet → Tractor Beam
- Right-click with an empty hand for a reminder.
- Placed altars can be punched to pick them up. The one at a crash site stays put.
- Sockets and infusions survive future item updates.

**Nothing existing changed:**
- Zorp is a brand-new trader with his own offers.
- No other trader's offers, and no existing item, changed in this update. The build compared every one byte-for-byte against 1.13.1, so no trader re-syncs and no items get re-stamped.

## Changed in 1.13.1

- **Pickpocket rats are gone.** Any that were mid-heist in a 1.13 world vanish and hand the stolen Tokens back to their owner, if the owner is online. The little holes in the walls stay, as decoration.

## New in 1.13: the market, rebuilt

**New markets generate in new chunks.** Markets you've already found keep their old layout and keep working, with the same traders, trades and key door. To see the new one straight away, run `/function bm:admin/place_market`. It puts you at the end of the new market's entrance tunnel.

**The way in:** dig into the entrance tunnel, carry your key through the vault door, and step out onto a balcony overlooking a domed cavern. Twin stairs lead down to the plaza.

| District | Who | What's there |
|---|---|---|
| **Fountain Plaza** (centre) | Mike the Spikefish | A waterfall falls from a crack in the dome into Mike's pond, with a rumour board, a busker rat on a barrel, and a potion stall, rug seller, fortune teller and skewer grill |
| **Pawn Alley** (north) | The Fence, Old Barnaby | A grimy street under a timber terrace, with festoon lanterns, banners and stacked crates |
| **Plaza corner** | Madame Velour (Outfitter) | Her purple-and-white stall |
| **The Stacks** (terrace) | Prof. Whiskerton | A library up on the terrace |
| **The Docks** (west bank) | Capt. Cheddarbeard, *secretly* | An underground river with a pier, a crane and moored rowboats. The Captain hides in the Rat Gang HQ behind a mouse hole by the dockmaster's office. Wear a **Minish Cap** to crawl in. |
| **The Lucky Den** (far bank) | Lucky Whiskers | A gold-and-blackstone casino with marquee lights, slot-machine props, card tables and a roulette wheel. Scratch cards and Lucky Tokens are unchanged. |
| **The Forge Pit** (east) | Vinny, Sgt. Steelwhisker | A lava channel behind bars, a hot catwalk, hanging crucibles and **steam vents** |
| **The Gnawed Flagon** (east) | Chef Fromage | A crowded tavern with cheese wheels on the bar and a chimney |
| **The Blood Alcove** (south-east) | The Bloodbroker | Red-lit, behind a raised portcullis, with hanging cages, a debtors' list and gibbets outside |
| **The Dark Auction** and **The Gilded Gutter** (behind the north wall) | *(coming next)* | Built and visible through their gates. They open with the slots, the auction and the upgrading key. |

**It feels alive:**
- **Neon signs** flicker over every district.
- **The crowd:** about 20 rats sit in the tavern, play cards, haul on the docks and guard the balcony and terrace. They turn to watch you as you pass.
- **Walkers:** three rats stroll round the fountain, down Pawn Alley and along the far bank, and stop to look at you up close.
- **Speech bubbles:** traders and the crowd mutter when you come near.
- **Sound:** each district has its own ambience (forge clangs, tavern burps, dripping water, card-table chimes, a slow heartbeat in the Blood Alcove), and the busker plays an original tune.
- **The cavern itself:** dripstone, spore blossoms and glow lichen.

**It's a little dangerous:**
- **Steam vents** in the Forge Pit hiss, then blow. If you're standing on the grate, you're scalded and popped into the air.
- **The Drop** is a rickety plank shortcut over the river with missing boards and no rail. The stone bridge is the safe way across.
- The riverbank railing has gaps, and the Forge's catwalk runs right over the lava.

**No mob spawning, by design:**
- The structure forbids natural monster spawns inside its bounds.
- Every walkable spot is lit.
- Hostile mobs that wander in are removed, as before.
- The cavern walls are made of stone that worldgen springs, lichen and dripstone can't attach to.
- Markets never generate in the Deep Dark.
- On first load, a market clears any monster spawner or sculk shrieker that worldgen squeezed into its walls.
- Nothing flammable is within reach of the lava.

**Trades and items can't silently break again.**
- Every build now runs a trade and item audit (`check_trades.py`). It proves all of the following:
  - every item carries the current version stamp;
  - every price matches the real item exactly;
  - what one trader sells is accepted by every other;
  - mob drops match the item definitions;
  - spawn offers equal refresh offers;
  - every trader marker has a spawner;
  - every price can actually be obtained;
  - no scoreboard is used before it exists.
- In worlds, held items are restamped and traders re-sync whenever their offers change (from 1.12.1).

**Also fixed:** on a brand-new world, rat traders could stretch into tall pillars until the first reload. A score constant was set before its objective existed. The load function now creates every objective first.

## Fixed in 1.12.1

- **Custom-currency trades work again (Lucky Whiskers and everyone else).**
  - Trade costs must match an item exactly, including its hidden version stamp. When 1.12 re-stamped everyone's Tokens, Trophies and Lucky Tokens to the new version, the traders kept asking for the old stamp, so those trades refused.
  - Traders now re-sync automatically whenever their offer list or the item version changes.
- **The Outfitter (Madame Velour) has her full stock back.** An old one-time refresh was overwriting her offers, and every new market's, with a pre-1.10 list. That dropped the **Grappling Hook** and the **Wings of the Elder Dragon**. Her name now reads "Madame Velour, Outfitter", and the stall sign in newly generated markets says OUTFITTER.
- **Grappling Hook rework.**
  - The hook now reels you in on an invisible, weightless carrier, so your camera stays steady (no more jitter).
  - You **stick wherever it bites**, wall or ceiling, and hang there until you let go: right-click again, or sneak.
  - Slow Falling only kicks in when you let go.


- **Lucky Nights.** At dusk on any night that isn't a Blood Moon, there's a **1% chance** of a Lucky Night. Until dawn, Overworld monsters are **Lucky about 10% of the time** (normally 0.6%), with Elites and Champions at their usual rates. A gold title, a yellow boss bar and drifting gold motes mark the night. Lucky Nights and Blood Moons never overlap: a Blood Moon day can't roll one, and raising an Effigy cancels it.
- **Blood Moons are Overworld-only, in presentation as well as mechanics.** Players in the Nether, the End or the Hollow Throne no longer get the titles, sounds, boss bar or chat. Its mobs were already Overworld-only.
- **Bloodforge Sigil, new rules:**
  - It only works **under a Blood Moon, in the Overworld**. Otherwise it refunds itself.
  - Each use costs **one max heart, forever**, with no cap. It refuses (and refunds) once you're down to a single heart.
  - **Heartstones** pay back a Bloodforge heart before they add a bonus heart.
- **Two new field traders**, each with its own currency. Every minute, each player has a **1 in 25** chance of one setting up shop within about 24 blocks. Only one of each can be out at a time; it packs up after 20 minutes. Follow the column of particles to find it.
  - **The Ember Rat** appears in **the Nether**. Pay in **Ember Scales**, a 30% drop from blazes, wither skeletons, magma cubes, ghasts, hoglins and piglin brutes killed in the Nether.

    | Price | Goods |
    |---|---|
    | 6 | **Lava Wader Charm**: for 60 s, lava sources under you crust into magma, then cool back once you've passed. Fire Resistance is included. |
    | 4 | 2 Wither Roses |
    | 20 | **Fire Charge Launcher skin** for Snake Eyes. It's reusable: use it with Snake Eyes in your off hand to switch the look on or off. |
    | 24 | **Blaze-forged Netherite Upgrade** (a netherite upgrade smithing template) |
    | 3 | 1 Token |

  - **The Void Rat** appears in **the outer End** (more than 700 blocks from the centre). It has purple eyes, floats a little off the ground, and its ears blink from place to place. Pay in **Void Shards**, a 25% drop from endermen and shulkers killed in the End.

    | Price | Goods |
    |---|---|
    | 10 | **Pearl of Return**: one teleport to where you last died. It won't work for void deaths, in dungeons or for deaths in the Hollow. |
    | 6 | 2 Shulker Shells |
    | 8 | **Elytra Repair Kit**: fully mends the elytra you're wearing, or the one in your off hand |
    | 16 | **Levitation Wand**: a short, floaty hop with a soft landing (2 s recharge) |
    | 12 | **Chorus Compass**: use it in the End to point it at the nearest End City; use it again to re-tune |
    | 30 | **Void Rat Statue**: placeable like the boss trophies. Punch it to pick it up, right-click to turn it. |
    | 3 | 1 Token |

## New in 1.11

- **The Bloodforge Sigil has a blood price.**
  - It costs **48 Blood Crystals + 1 Trophy**.
  - Every use permanently takes **one heart** of max health, and the sigil can take five at most. After that it refuses and refunds itself. Heartstones still add hearts back on top.
- **Prices, round two:**
  - Utility and cosmetic boots are back to Medallions: Pegasus 4, Bouncy 3, Flame/Heart/Soul 2.
  - The OP tiers cost more: tier II upgrades are +10 Medallions for armour and +12 for weapons and tools; tier III is +5 Trophies (Biggoron's Sword +6). The Blood Moon armour sets now take 8 (Crimson) or 10 (Vampire) Medallions.
  - The two unbreakable elytras stay at 10 and 12 Trophies.
- **Grappling Hook** (Outfitter, 12 Tokens). Right-click a block up to 32 away and you're reeled to it along a rope. Right-click again to let go. It won't bite inside dungeons. (Since 1.16, letting go gives no Slow Falling.)
- **Scratch cards, new prize table** (Medallions and Trophies are now much rarer):
  - Prime meat (a pair).
  - Back-shelf goodies (weather vials, aged cheddar, Sanguine Tonic).
  - A piece of tier I gear.
  - The Grappling Hook.
  - Rare: the **Prospector's Paxel** (pickaxe, shovel and axe in one).
  - Rare: **Snake Eyes** (a quick dagger with Looting IV and +2 Luck).
  - Rare: the **High Roller** (crossbow with Multishot and Piercing IV).
  - Rare: a Heartstone.
  - Jackpot: **Lucky 7**, a netherite sword in a gold-sword skin, unchanged.
- **Prime animals** are four times as common (1 in 25).
- **Animation.**
  - The Frog with Mustache hops when he walks: sit, crouch, leap. He bounds faster when running, kicks out mid-air, and when idle he breathes and blinks.
  - The rats breathe, sniff, flick their ears and swish their tails.
  - It's done with pose models swapped like flip-book frames, plus smooth bobbing.

## New in 1.10

- **Prices rebalanced.**
  - Unbreakable gear is now the most expensive thing in the market, because you never have to replace it:
    - Wings of the Golden Rat: **10 Trophies**.
    - Pegasus Boots: **2 Trophies**.
    - Bouncy Boots: **1 Trophy + 6 Medallions**.
    - Flame, Heart and Soul Boots: **1 Trophy** each.
  - Tier upgrades now cost the same at every armourer: tier II is +8 Medallions, tier III is +3 Trophies. The Bloodforge armory's upgrades were cheaper before.
  - Two exploits are gone. The Captain sold Medallions for 8 Tokens; now it's 9, like the Fence. The Bloodbroker sold a Trophy for 24 Crystals; now it's 48.
  - The pawn shop still pays half, and a one-Trophy item pawns for 3 Medallions.
- **Wings of the Elder Dragon** (Outfitter: 12 Trophies + a dragon head). An unbreakable violet-and-black elytra with +5 Armor, +3 Toughness and Protection IV. It gives Fire Resistance while worn and leaves a trail of violet flame while gliding.
- **The Frog with Mustache** (formerly Sir Croaksworth) has left the market for his own **stilt hut in swamps and mangrove swamps**. The Fence and the Professor sell a **Sealed Croaker's Map** (3 Tokens) to find one.
  - **Hiring:** right-click him and pay one Medallion, and he follows you everywhere. He fights whatever you fight, defends you, keeps up with you and heals slowly. If you already have him, right-clicking him in a hut calls him back to your side.
  - **Equipping:** right-click him holding a sword, axe, spear, trident or mace and he takes it, handing back whatever he held before. Do the same with any helmet, chestplate, leggings or boots. The gear really counts: its damage, armor and enchantments all apply. He wears a little knight's helm matching your helmet, and you can see the weapon in his hand.
  - **Commands:** right-click him empty-handed to make him wait or follow. Sneak and right-click empty-handed to take all your gear back. Feed him any meat to heal him.
  - **If he falls**, everything he was carrying drops, and you can hire him again.
  - Admins: `/function bm:admin/place_frog_hut`, `/locate structure bm:frog_hut`.

## New in 1.9

- **Graveyards are rarer and don't float.** There's now about one per 64×64 chunks, up from one per 26×26. Every column under the yard is solid soil over stone down to the crypt floor, so on a cliff or riverbank the yard sits on a plug of ground instead of hanging over the drop. Graveyards that already generated aren't changed; only new chunks get the new placement.
- **Blood Moons are much nastier.**
  - Of the hostile mobs that spawn in the Overworld during a Blood Moon, about **35% are Elite** (up from 15%), **20% are Champion** (up from 5%) and **8% are horrors** (up from 3%).
  - On top of normal spawning, a **surge** spawns extra mobs 14–30 blocks from any player outdoors. Each player has about a 1-in-3 chance per second, capped at 6 surge mobs within 64 blocks. Most are **Nether mobs**: blazes, wither skeletons, magma cubes, piglin brutes with golden axes, and hoglins. The piglins and hoglins don't zombify. The rest are zombies, skeletons and spiders.
  - Surge mobs get the same Elite/Champion/horror roll as everything else.
  - At dawn the Nether mobs are dragged home in a puff of soul fire.
  - The Moon Ward lantern still only stops horrors, not the surge.
- **Frog with Mustache**, a frog with a handlebar moustache, red bow tie and gold pin, sits on a lily pad in Mike's pond. He's a 3D model only, with no trades yet. He also hops into markets placed with 1.8.
- **The rats (and the frog) turn to watch you.** They swivel to face the nearest player within 10 blocks and glance around when nobody's near. They only turn left and right, never tilt, so their feet stay on the floor.

## New in 1.8

**Upgrade trade-ins fixed.** An upgrade now asks for the *exact* previous-tier item as it was sold: same name, lore, enchantments and attributes. The trade screen shows that full item. To make sure your items qualify, every Black Market item in your inventory, armor slots and off hand is re-synced to its current definition when you pick it up or log in. That includes items bought in older versions, whose names or data may have drifted. Re-syncing resets a gear piece's enchantments to its original set, but keeps its durability, custom name and skin.

**The new Black Market** (newly generated markets only) is a two-storey thieves' den around a flooded cistern:
- **Ground floor:** the Fence, Vinny, Madame Velour, Old Barnaby, Chance Corner, Steelwhisker and the Bloodbroker trade around a pond. A waterfall fountain pours into it, and **Mike the Spikefish** lives there. Mike is persistent and invulnerable; his name shows when you look at him, and he will puff at you.
- **Upper floor:** two timber staircases lead up to Prof. Whiskerton's library, **the Gnawed Flagon** (a tavern with Chef Fromage's kitchen), **the Nest** (a resting room with bunks and a barred hearth), and **the Armory & Treasury**, a vault of gold behind iron bars.
- **Atmosphere:** water drips from the ceiling, fireflies drift over the cistern, and lantern chandeliers hang above it.
- **Unchanged:** Cheddarbeard's den behind the mouse hole and the vault door are still there.

**Flashier names.** Every custom item now has a bold name framed by a themed symbol: ⚔ weapons, ⛏ tools, ⛨ armor, ➶ bows, ❖ ⛃ ✪ ♛ currency, ☽ Blood Moon goods, ✿ cosmetics, and more. Tier III and legendary items also get gold ✦ stars.

**Rat-themed currency art.** Medallions now carry a rat's face on a purple ribbon. Trophies are a golden cup with rat ears, a rat face and a tail.

**New skin scrolls** (Prof. Whiskerton): Bag of Rocks, RPG Launcher, Butter Sock, Pool Noodle and Rubber Duck.

## New in 1.7

**Economy.** Everything bought with Tokens or Medallions costs about **50% more** (rounded up), including trade-in upgrades. Currency exchanges and buy-backs are unchanged.

**3D rats.** The rat traders are now blocky 3D figures: Chef Fromage in a chef's hat and apron, Prof. Whiskerton with spectacles and a book, Lucky Whiskers in a green bowler holding a four-leaf clover, Capt. Cheddarbeard in a tricorn, eyepatch and red coat, and Sgt. Steelwhisker in an iron helmet with a spear. Rats in existing markets switch over automatically.

**Trade fix.** Every trade now shows and charges the right item: Tokens, Medallions, Trophies, and the named previous-tier piece for upgrades. Before, the trade screen showed plain totems and every price collapsed to 1. Upgrades accept your previous-tier piece even if you've enchanted or worn it since. Traders also hide their names until you look at them, so they don't show through walls. Traders in existing markets are fixed automatically.

**The graveyard is now a gothic one.** A 3-high wall of stone-brick piers and iron bars surrounds it, with an arched gatehouse. The mausoleum sits at the back, with a steep slate roof, pinnacles and barred windows. Some graves now carry an epitaph.

**The crypt is now a labyrinth.** The Warden wakes the moment you enter. The altar is at the heart of the maze, and the way out opens in a far corner, so you have to cross the maze twice. Crypt floors are bottom slabs, so nothing else spawns down there. The key on the altar no longer glows through walls. *(Graveyards you've already found keep their old layout. New ones generate in unexplored chunks, or use `/function bm:admin/place_graveyard`.)*

**Heartstones (permanent hearts).** Rare finds in loot chests across the world: 1–2% in most chests, 3–5% in bastion treasure, end cities, mansions and ancient cities. Eat one for **+1 max heart, forever**, up to **+10** (two full rows). They're kept through death. Once you're at the cap, a Heartstone refunds itself.

**Health hard cap: three rows (60 health).** Base health, Heartstones, armor bonuses, feasts and Health Boost add up normally, but max health never goes above three full rows. Anything past that is trimmed off. Golden absorption hearts are temporary shields and aren't counted.

**Weather vials** (Prof. Whiskerton):

| Vial | Price | Effect |
|---|---|---|
| Vial of Clear Skies | 3 Tokens | Clears the weather for 10 minutes |
| Vial of Rainfall | 3 Tokens | Rain for 10 minutes |
| Vial of Thunder | 6 Tokens | A thunderstorm for 10 minutes |

Vials work only in the Overworld. Everyone is told who drank one, and all vials share a **5-minute cooldown**. If you can't use a vial, it's refunded.

**New Blood Moon goods** (the Bloodbroker):

| Item | Crystals | What it does |
|---|---|---|
| **Moon Ward** | 6 | Holds the *next* Blood Moon back one cycle (30 days). It's announced to everyone. It can't stop a moon that's already rising or one an Effigy called. The Almanac shows the delay |
| **Warding Lantern** | 4 | Use during a Blood Moon. Until dawn, no horror (and no Monstrosity) can rise within 48 blocks of you. Ordinary monsters still spawn |
| **Crimson Compass** | 6 | Reusable. Hold it during a Blood Moon to see an arrow and distance to the nearest horror, or to the Monstrosity if it's out |
| **Blood Bounty** | 3 | Sign it during a Blood Moon, then slay 5 horrors before dawn for **8 Crystals and a Medallion**. Unfinished bounties expire at dawn |

**Cosmetic charms** (Lucky Whiskers): Ember, Frost, Petal, Soul, Gilded and Sweetheart cost 5 Lucky Tokens each. The **Storm Cloud Charm** costs 7 and puts a little raincloud over your head, with the occasional spark of lightning. Keep a charm anywhere in your inventory to show it. They're cosmetic only, and one shows at a time. They hide while you sneak, so Shadowstep stays invisible.

**Legendary: Blood Eclipse.** It can't be bought. It's a 10% drop from killing the Blood Moon Monstrosity. A dark red moon hangs over your head, a ring of blood-red light circles you, and red dust drifts down. If you carry it alongside other charms, the Eclipse is the one that shows.

Traders in markets that already exist pick up the new trades automatically.

## How the loop works

1. **Find a haunted graveyard.** It's a fenced field of graves with a mausoleum, in plains, forests, taigas, swamps, meadows, savannas and pale gardens. Use `/locate structure bm:graveyard` to cheat.
2. **Read the gravedigger's book** on the lectern by the gate.
3. **Walk to the mausoleum at the back of the graveyard** and go down. A long catacomb gallery, lined with skull niches, leads to the crypt. The crypt is protected: you're switched to Adventure mode inside it, and digging near it gives you Mining Fatigue.
4. **The moment you step into the antechamber, the Warden wakes.** Darkness falls, a shriek echoes from below, and the Warden digs out of the altar chamber at the heart of the crypt. It stays until every player has left the crypt, then sinks back into the ground.
5. **Find your way through the labyrinth.** It's a maze of narrow, sculk-crusted tunnels, about 150 blocks of walking to the centre, with dead ends full of cobwebs. Every floor is a bottom slab, so no other mobs spawn down there. Sneak, and don't run.
6. **Crouch beside the altar** to take the **Black Market Key** and a Sealed Smuggler's Map. A hidden door grinds open in **a far corner of the maze** and stays open. Get there with the Warden still hunting, and **climb the ladder** up to a well behind the graveyard wall. **Each crypt holds only one key.** Once it's taken, that crypt is spent for good, so other players need to find their own graveyard.
7. **Break the map's seal** (hold right-click) and follow the red X to a buried **Black Market**.
8. Dig down to the vault entrance tunnel. Doors open for anyone carrying a key. Players without a key are tossed out by rat bouncers, even if they dig in.

## Inside the market

*(Stall positions below are for markets generated before 1.13. See "New in 1.13" for the new layout. Every trader sells the same things in both.)*

| Stall | Who | Sells |
|---|---|---|
| North counter | **The Fence** | Diamonds/netherite → Tokens; Token → Medallion → Trophy; maps |
| West stall | **Vinny 'Two-Blades'** | Tier I weapons and tools, plus the Tier II and III upgrades |
| East stall | **Madame Velour** | Armor sets and upgrades, builder gear, hats and trail boots |
| Upstairs library | **Prof. Whiskerton** (rat) | Lore books, maps, skin scrolls |
| Upstairs tavern | **Chef Fromage** (rat) | Permanent-buff feasts from Prime meat; buys Prime meat |
| SE corner | **Lucky Whiskers** (rat) | Scratch cards, Minish Cap, Four-Leaf Charm |
| SW counter | **Old Barnaby** | Buys back any gear at about 50%, and breaks big currency into small |
| South wall, west | **Sgt. Steelwhisker** (rat) | Specialty armor sets (Shadowstep, Juggernaut, Architect, Tidecaller), all three tiers |
| South wall, east | **The Bloodbroker** | Trades Blood Moon Crystals for currency, Crimson Revenant and Vampire Lord sets, Sigils, Effigies, Tonics, Almanacs |
| Behind the west wall | **Capt. Cheddarbeard** (rat) | Secret trades. Wear a **Minish Cap** and crawl through the mouse hole |

All trades are unlimited, have no cooldown, and give no XP. The traders are invulnerable and never move.

**Upgrades work by trade-in.** You hand over the lower-tier item plus higher-tier currency. For example, *Kokiri Sword + 12 Medallions → Master Sword*.

## Earning currency

- **Elite mobs** (about 5% of hostiles) wear maxed armor or carry buffs. They drop 1 Token, with a 35% chance of 1–2 more.
- **Champion mobs** (about 1.2%) are bigger and faster, and bring minions. They drop 3–5 Tokens, with a 30% chance of a Medallion.
- **Lucky mobs** (about 0.6%) sparkle gold and drop Lucky Tokens. The **Lucky Golden Goose** is a rare warm-variant chicken that drops 2–4 Lucky Tokens.
- **Prime animals** (1%: pigs, cows, mooshrooms, sheep, chickens, rabbits) drop glinting Prime meat.
- **Loot chests** in dungeons, temples, strongholds, bastions, end cities, ancient cities and similar places can hide Tokens, Medallions and Lucky Tokens.

## Specialty armor sets

Every specialty set has a trade-off: perks are listed in blue on the item, drawbacks in red. Each set comes in three tiers. Tier I costs Tokens. Tier II costs the Tier I piece plus 10 Medallions. Tier III costs the Tier II piece plus 5 Trophies. Wearing all four pieces of a set, in any mix of tiers, gives a full-set bonus and a particle display unique to that set: two orbiting particle streams plus a signature effect.

| Set | Trade-off | Full-set bonus | Particles |
|---|---|---|---|
| **Shadowstep** | +6–10% speed per piece, -0.5 attack per piece, faster sneaking, higher jumps | Invisible while sneaking | Smoke wisps (hidden while sneaking) |
| **Juggernaut** | +attack, +health, heavy armor, knockback resistance, -3–5% speed per piece | Resistance | Crit sparks and an ember ring |
| **Architect** | +block reach, +mining speed, boots that step up blocks and soften falls. **Drawback:** -0.5 attack and -0.25 melee reach per piece (a builder, not a brawler) | Haste | Blue blueprint dust and end-rod sparks |
| **Tidecaller** | Faster swimming, longer breath, fast underwater mining. **Drawback:** -5% speed per piece **on land only** (it lifts the moment you're in water), and you burn 25% longer per piece | Conduit Power and Dolphin's Grace while in water | Bubbles and nautilus |
| **Crimson Revenant** | Netherite base, +2 max health per piece | When you're hurt, **3 undead Revenants** rise to fight for you (2 zombies and a skeleton). They last 30 seconds, with a 45-second cooldown | Blood dust and souls |
| **Vampire Lord** | Netherite base, +1 max health per piece | Hitting a monster **drains its life** (heals you about 2 hearts, at most once every 2 seconds). Night Vision, but Weakness in direct sunlight | Dark red dust and falling blood drips |

The existing Smuggler, Kingpin and Hero sets now have full-set bonuses and particles too: Smuggler gets Luck with wax sparks, Kingpin gets Fire Resistance with violet dust and enchant runes, and Hero gets Regeneration with a glow ring and golden halo.

**Golden Wings:** a legendary unbreakable elytra with armor, toughness, Protection IV and golden wing art. It leaves a gold trail while you glide. Madame Velour sells it as the Wings of the Golden Rat for 10 Trophies.

## Blood Moons

Every **30th night** (day 29, 59, 89 and so on, from the world's day counter), a Blood Moon rises at dusk:

- An hour beforehand, chat warns that the sky is turning red.
- At dusk, every player in the Overworld sees a **"The Blood Moon Rises"** title with a raid horn, even underground. (Since 1.12, players in other dimensions are left out.) Two seconds later comes a distant wither cry; the heartbeats start a few seconds after that. A red boss bar tracks the night's progress, red ash falls when you can see the sky, and you can hear heartbeats.
- **You can't sleep.** Anyone who lies down gets woken.
- In the Overworld, about 35% of hostile spawns are Elite and 20% are Champion, and a surge of extra mobs (mostly from the Nether) spawns around players who are outdoors. See "New in 1.9".
- **Blood Moon horrors** (8% of hostile spawns) appear. They glow **red**, track you from **96 blocks** away, have 5× health, Strength II and Resistance I, wear netherite with a rib trim, and are bigger and faster. Their hits ignore armor and enchantments with 1.5 hearts of extra **blood damage** plus a short Wither. Their creepers are always **charged**. They're survivable in top gear, but two or three at once is a real fight.
- Horrors **always drop 1–2 Blood Moon Crystals**, plus Tokens and a 15% chance of a Medallion.
- At dawn, the moon sets and a title announces it.

### What Blood Moon Crystals are for (sold by the Bloodbroker)

| Crystals | Get |
|---|---|
| 1 | 3 Tokens |
| 8 | 1 Medallion |
| 48 | 1 Trophy |
| 2 | **Sanguine Tonic**: Instant Health II, Strength II (1:00), Absorption (0:30) |
| 2 | **Blood Moon Almanac**: reusable, tells you how many nights until the next Blood Moon |
| 16 | **Bloodforge Sigil**: hold any tool, weapon or armor piece in your off hand and use the sigil to make it **permanently unbreakable** |
| 24 | **Crimson Effigy**: summons a Blood Moon *tonight*, announced to every player |
| 10–16 + 5–6 Medallions | Crimson Revenant and Vampire Lord set pieces |

## Mounted mobs

Mounts only appear where they make sense: open sky with room overhead for riders, and in water for the nautilus. They never appear in caves, the Nether or the End.

| Rider | Mount | Chance |
|---|---|---|
| Champion zombie, Champion zombie villager | Zombie horse | 35% |
| Champion skeleton, Champion stray | Skeleton horse | 35% |
| Champion husk | Camel husk | 35% |
| Champion drowned (in water) | Zombie nautilus | 35% |
| Champion spider | Carries an **Elite skeleton** (spider jockey) | 40% |
| Blood Moon skeleton or stray | Red-glowing **Blood Moon Steed** (skeleton horse) | 40% |
| Blood Moon zombie | Red-glowing **Blood Moon Steed** (zombie horse) | 30% |

Horses and camels come **tamed and saddled**. Kill the rider and the mount is yours. Once a player has ridden one, it stays for good, and a Blood Moon Steed stops glowing. Unclaimed mounts more than 100 blocks from every player are cleaned up.

## Elite, Champion and Lucky mobs everywhere

Tiering now applies in the **Nether and the End** as well: zombified piglins, piglins, piglin brutes, hoglins, ghasts, blazes, wither skeletons, endermen, shulkers, plus phantoms, breezes and zombie villagers. Tiered mobs that wander more than 100 blocks from every player are removed, so they don't pile up.

## Who hears what

- **Global events** play for every player wherever they are: Blood Moon rise, warning and dawn, and the Crimson Effigy.
- **Local events** only reach the players involved. The Warden emergence plays only for players **inside the crypt**, not for people walking the graveyard above. The Monstrosity's intro, roars and boss bar reach only players within about 48–64 blocks. Champion spawn cues are positional and play at most once per second per player. Scratch-card and item sounds play only for the user.

## Feasts (permanent buffs)

Each feast's effect lasts until you die. Milk only removes it for a second before it comes back. A Tier II feast requires that you've already eaten its Tier I feast; if not, the dish is refunded. Available buffs: Health Boost, Strength, Resistance, Haste and Speed.

## Scratch cards

| Prize | Chance |
|---|---|
| 1–3 Tokens | 28% |
| Prime meat (a pair) | 16% |
| Nothing | 12% |
| 2 Lucky Tokens | 12% |
| A back-shelf goodie (weather vial, Aged Cheddar or Sanguine Tonic) | 11% |
| A piece of tier I gear | 9% |
| Grappling Hook | 5% |
| A Medallion | 3% |
| Prospector's Paxel | 1.6% |
| Snake Eyes | 1.2% |
| High Roller | 0.6% |
| Heartstone | 0.2% |
| A Trophy | 0.2% |
| **Lucky 7** sword | 0.2% |

The Lucky 7 plays the challenge-complete fanfare, then your own fireworks a second later, and chat tells everyone you won.

Scratching makes a brushing sound. There's a half-second pause before the result, so the reveal lands on its own.

## Skin scrolls

Hold the item to reskin in your **off hand**, then use the scroll in your **main hand**. Enchantments are kept. Use the Restore scroll to get the original look back.

## Admin commands (operators)

- `/function bm:admin/help`
- `/function bm:admin/give/<currency|gear|builder|cosmetic|feast|food|meat|skin|book|lucky|key|map|jackpot>`
- `/function bm:admin/give/gear` now includes every armor set and the Golden Wings. `/function bm:admin/give/blood` gives the blood goods, and `currency` includes Blood Moon Crystals
- `/function bm:admin/spawn_monstrosity` spawns the hidden boss at your feet. It needs an active Blood Moon or it retreats
- `/scoreboard players set #forced bm.bm 1` forces a Blood Moon at the next dusk, the same as using an Effigy
- `/function bm:admin/place_market` builds the 1.13 market with you at the end of its entrance tunnel. `/function bm:admin/place_graveyard` builds a graveyard at your feet
- `/function bm:admin/lucky_night` makes tonight a Lucky Night. `/function bm:admin/ember_rat` and `/function bm:admin/void_rat` summon a field trader near you
- `/function bm:admin/place_crash_site` builds a crashed saucer around you. `/function bm:admin/give/alien` gives the Xenite shards and alien tech
- `/function bm:admin/place_mothership` builds a mothership 40 blocks above you, with its tractor beam right where you stand
- `/function bm:admin/invasion_now` makes tonight an invasion night (`invasion_stop` ends it). `/function bm:admin/spawn_warlord`, `spawn_abductor` and `spawn_overseer` summon a Vorn boss. `/function bm:admin/place_dreadnought` builds the Vorn Dreadnought 40 blocks above you
- `/function bm:admin/auction_now` starts a Dark Auction right away; `/function bm:admin/auction_stop` stops it and refunds every bid
- `/scoreboard players set <player> bm.stand 500` sets someone's Standing (their tier, key and portrait catch up within a second)
- `/function bm:admin/bank_interest_on` / `bank_interest_off` turns Rat Bank interest on or off (1 Token per 100 held, at most 10, paid at each auction)
- `/function bm:admin/uninstall` stops all loops before you remove the pack

## How 1.21 was checked

- The real 26.3 server loads both packs with **0 errors**.
- The command, NBT, structure, resource pack, trade and logic checkers report **0 errors**. That's 12,962 command lines (17,171 on the TEST build), 624 NBT blobs (773), and 703 trades (729), at item version 22.
- **Checked live in the server:**
  - A happy ghast with a harness accepts a rider, and primed TNT takes the fuse and blast-power fields the bomb uses.
  - The drill's dig step mines diamond ore into a diamond.
  - On a freshly placed market, the three traders step up to their counters (facing kept) and the newcomers' lectern and sign appear.
- **Not hand-played:** anything that needs a real player (flying the skiff, Sunburst, drilling by hand). Those passed the static checks only.

## How 1.20 was checked

- The real 26.3 server loads both packs with **0 errors**, after a restart for the new worldgen.
- The command, NBT, structure, resource pack, trade and logic checkers all report **0 errors**. That's 12,576 command lines (16,610 on the TEST build), 768 NBT blobs on the TEST build, and 689 trades (715 on the TEST build).
- **Checked live in the server:**
  - A crash site carved on a real hillside.
  - Every Vorn mob and boss spawned.
  - The Dreadnought and a mothership placed, with loot barrels and guards.
  - A fresh market placed: all 44 cushions spawn and stay put.
  - The Dockmaster spawns behind his counter in an existing market.
  - The water sweep removes stray water and leaves the river and fountain alone.
- **Not hand-played:** anything that needs a real player (jumps, flight, rides, the satchel, the rays). Those passed the static checks only.

## How this was verified against 26.3

1.19 was checked against the **official 26.3 server and client jars**. Wherever possible the check is the real game, not a model of it:

- **The real 26.3 server loads both packs with zero errors.** It runs headless in its built-in test mode and reports every function, loot table, advancement, predicate, enchantment, worldgen file and dialog it can't parse.
- **Runtime test inside that server:**
  - **Trades:** every trader (11 market NPCs, their refresh functions and both field rats) is spawned and its offers are read back from the live entity: 630 recipes (646 on the TEST build).
    - All come back identical to what the pack writes. The only differences are 26.3 dropping fields that are already at their default.
  - **Payments:** every trade cost, and every exact item check in the pack's commands, is tested against the item exactly as a player receives it from its loot table. That's 355 checks (440 on the TEST build), all passing.
  - **Entity data:** every summon and every entity data write in the pack is replayed so 26.3 decodes it: 605 (731 on the TEST build). Two deliberately broken samples are included to prove the check catches errors, and nothing else is flagged.
  - **Structures:** every structure template is placed with `/place template`, exactly like the admin commands. Nothing breaks or drops (`tools/droptest.py`).
  - **Command templates:** every command template, the lines filled in at run time, is parsed by the server with sample values.
- **Static checks** run on 26.3 reference data generated from the jars (the server's data generator and the client's assets):
  - About 9,000 command lines (13,000 on the TEST build) are parsed through the 26.3 command grammar with every id checked against the 26.3 registries.
  - The NBT, structure, JSON, resource pack, trade, dialog and logic checks from earlier phases all run too. Every check reports 0 errors.
- **Trade diff:** `tradediff.py` against the 1.18 release shows every trader unchanged.
- **Multiplayer audit:**
  - Per-player data (bank, burrows, mercenary, auction deliveries) is keyed by player id.
  - Every "this player" tag is set and cleared within the same action.
  - Server-wide messages are only the intended announcements (boss kills, jackpots, weather vials, Family portraits).
  - The weather cooldown and the auction timer are deliberately shared.
  - Menu buttons are enabled for every player each tick.
  - Nothing needs more than the default function permission level (2).

The 26.3 format changes the build handles: loot conditions and functions keyed by `type`, `modifier` instead of `functions` on loot entries, pools and tables, single-condition predicates, `#` on map destinations, the renamed explorer-map structure tags and the `mansion` map marker, the new block-state format in entity data, the dedicated explorer-map items, `slot_source` slots, and pack formats 121 (data) and 97.1 (resources). The generators keep their source shapes, and a translation layer (`mig263.py`) writes 26.3. It refuses to build if a removed 26.2 form shows up.

Run `python3 check262.py && python3 check262_nbt.py && python3 check262_assets.py && python3 check_trades.py && python3 check_logic.py` from the source zip to repeat the static checks, and `python3 tradediff.py <old build> <new build>` to list every trade that changed between two builds. The build also proves, for the market structure, that every trader can be walked to from the vault, nothing flammable is within lava's reach, every walkable spot is lit, and the market is sealed from the world outside except for the tunnel's end.

## Fixed in 1.6

- **Mob setup ran at world spawn.** Since Phase 1, Elite/Champion/Lucky setup ran at the world spawn point instead of at the mob. Champion bodyguards spawned at world spawn, Champion sounds played there, and the Blood Moon's Overworld-only check passed for mobs in every dimension. It now runs at the mob itself.
- **Warden entrance re-timed.** Three escalating Warden warnings, heartbeats that speed up and swell, the shriek, then a beat of silence before the Warden digs out. Previously the shriek and the emergence overlapped.
- **Item use sounds** no longer repeat harsh clips while held. The Sigil hammers, the Effigy whispers, and the big sounds play once on completion, staggered.

## What still needs an in-game test

These are about behavior, not syntax:

**1.19 (26.3):**
- **Trades:** trade once with every trader and check each offer goes through, paying with currency picked up from mobs and chests, not just currency bought from a trader. This is the standing rule after every update. The live-server test above covers it, but an in-game trade is the final word.
- **Explorer maps:** open a Smuggler's Map and a Sealed Explorer's Map, and check both show the marker.
- **Display blocks:** the lectern ledger, portrait plinths, dowsing outlines and bloom flowers should all be visible.
- **Lanterns:** place a market with `/function bm:admin/place_market` and check every lantern stays up, including when you place blocks next to them.

**1.18:**
- **Standing:** check that a purchase adds points (on the actionbar) and that `/trigger bm.standing` opens the status menu as a non-operator.
- **Keys:** at 500 points your key should turn Silver in place. Check that the vault door, the Auction Hall gate and the Gilded Gutter gate (at 1,500) all let you through.
- **Back rooms:** buy one item at a Regular stall, and check that a locked line refuses you.
- **Dark Auction:**
  - Run `/function bm:admin/auction_now` and bid.
  - Bid from a second account to check you're refunded when outbid.
  - Win a lot.
  - Log off while you hold the top bid, then rejoin.
  - `/reload` mid-lot and check everyone's Medallions come back.
  - Watch whether the rivals push prices sensibly.
- **Rat Bank:** deposit, die, check the balance, then withdraw everything.
- **Smuggler's Jar:** bottle a named, tamed animal and a villager with trades, release them, and check they come back exactly as they were.
- **Pocket Rift:** check it places, works as a portal, and folds back up.
- **Ring of Three Burrows:** set a burrow in the Nether and travel there from the Overworld.
- **Rufus Gnaw:**
  - Whether he picks fights and shoots sensibly.
  - Guard mode keeping him at his post.
  - His health after switching modes.
- **Positions:** check the ledger, NPC and statue positions and sizes (judgement calls).

- **Warden emerge animation.** The `is_emerging` memory format is verified, but whether it plays the crawl-out animation can only be seen in game.
- **Hat and rat sprite sizes and positions.** The models are valid, but how big they look is a judgment call.
- **Lucky Golden Goose:** a 1-in-30 roll on warm-variant chickens.
- **Revenant loyalty in multiplayer.** A player wearing the full Crimson set joins a hidden team so their Revenants won't target them. If your server already puts players on teams, such as a nametag-color plugin, Revenants may attack that player. They never attack the wearer otherwise.
- **Blood Moon difficulty** is tuned on paper: 5× health, Strength II, armor-piercing blood damage. Tell me if it's too spicy or too mild after a real night.
- **Mounted mobs steering.** Riders are expected to steer their mounts toward you. If one just stands there, tell me and I'll adjust.
- **Monstrosity balance:** 500 health, armor-piercing bites and periodic roars. It's meant to be a real fight in endgame gear.
- **Heartstones after death:** the bonus hearts are re-applied within a second of respawning and topped up with instant health. Check that your hearts come back after you die.
- **Crimson Compass arrow:** it points relative to where you're facing, and updates once a second.
- **Golden Wings texture:** the wing art is a gold recolor of vanilla's, so check how it looks in flight.
- **Donado's size, poses and helmet fit**, and where his weapon sits in his paw. These are judgement calls that need a look in game.
- **Tractor beam feel:** the lift speed (about 10 blocks a second) and the one-tap sneak to float down.

## Updating to the next Minecraft version

Send the new version's **server jar and client jar**. That's everything the port needs: the server jar provides the reference data and a real server to test in, and the client jar provides the vanilla models and textures. Trades get the same live-server check every time.

## Secrets (spoilers!)

<details><summary>Click to reveal</summary>

**The Blood Moon Monstrosity.** About 1 in 1,000 hostile spawns under open sky during a Blood Moon becomes a giant, red-glowing ravager. A pillager called the **Crimson Herald** rides it, firing blood-cursed bolts. Only one can exist at a time.

- **On first sight:** a title and roar for players within 48 blocks, and a boss bar for anyone within 64.
- **Bite:** 5 armor-ignoring damage, Wither II and **Hunger III**.
- **Every 12 seconds:** a roar that slows and knocks back anyone close. Every other roar raises two Blood Moon zombies (they drop no crystals).
- **At half health** it enrages.
- **At dawn** it retreats if it hasn't been killed.
- **Drops:** the **Ravenous Heart**, 10–16 crystals, a Trophy and 2–4 Medallions. The Herald drops 2–3 crystals.

**Ravenous Heart:** while it's anywhere in your inventory, every kill refills your hunger completely.

The Blood Moon Almanac's last page hints at it.
</details>

## Coming in Phase 2

Bosses (with Bobbery as the semi-final), progression locks, boss intros and ambience, the Final Boss set's full-set aura, the Lucky Dungeon with its Golden Goose jockey boss, and the **9 Lucky Map Fragments**. The fragments ship together with the dungeon they lead to.
