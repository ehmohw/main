# Black Market datapack - notes for Claude

Everything lives in `bm_build/`.

- **Fresh container, or after a restart:** run `bm_build/tools/setup_test_env.sh --start`. It fetches the 26.3 jars, builds the checkers' reference data, creates and starts the test server (`~/bm_srv`), and installs the bots. Each step is skipped when it's already done.
- **Build:** `python3 gen_dp.py --phase2` (the datapack; it also rewrites `BUTTON_CODES.md`). Add `python3 gen_rp.py --phase2` when art changes.
- **Checks** (from `bm_build/`, with `BM_OUT=$PWD/out_p2`): `check262.py`, `check_logic.py`, `check262_nbt.py`, `check262_assets.py`, `check_trades.py`, `check_xref.py`, `check_sizes.py` (size toggles). Each must report 0 errors and 0 dead functions.
- **Deploy** to the test server: `tools/dev.sh --no-build`. New registry entries (a damage type, a dimension, worldgen) need `--restart`:
  a plain reload fails on them and leaves the old pack running.
- **Package:** `python3 package.py`, which writes the jar and the one zip to send (`dist/BlackMarket_<version>.zip`).
- **Sending a package (the owner's rule):** ONE zip (`dist/BlackMarket_<version>.zip`) holding just the Companion jar, never the bare jar. The jar
  is the whole pack: its data, its functions and its resource pack (3.7d).
- **THERE IS NO DATAPACK ANY MORE (3.7d, the owner's goal: "the Companion alone").** The jar holds everything: functions in `functions.bin` (`body/Store`), the rest as the mod's own `data/bm` and `data/minecraft`, which the
  game reads as it does a datapack's. Nothing is put in a world. A pack left in a world from before 3.7d would go over the mod's, so `PackInstaller.retire` (`DatapacksMixin`, as a world's packs are first looked for) moves it to
  the world's `blackmarket_retired` folder. `gen_dp.py` still BUILDS `out_p2/BlackMarket_DP` (the source of both), and `dist/BlackMarket_DP.zip` is only a step on the way into the jar. The jar is zip64 (over 65,535 files).
  In the dev server the data comes from `dist/BlackMarket_DP.zip`: run `package.py` after editing anything in `out_p2` but a function (for a function, `modstore.py`).
  Still written as commands inside the mod, and to be Java one system at a time: menus, bosses' minds, dungeons, quests, shops. New work is Java.

## The Companion mod: retiring the datapack (the owner's rule)

We're moving the datapack's work into the Companion, one system at a time, until the datapack is entirely redundant and
removed and only the mod is required. **Since 3.4r the Companion is required** (the owner: "move systems over fully, drop
the fallback"): a ported system lives in the mod alone, and **the world must still open and play in vanilla if the mod is
removed** (with the ported features missing):
- The mod expands vanilla. Never register new blocks, items, entities, dimensions or other registry entries, and never save
  mod-only data a vanilla world can't read. Use vanilla entities, tags, scores and components the datapack already understands.
- Move each system over fully; keep no datapack fallback for it. `nofallback.py` (a build pass, after the mod passes) deletes
  every line gated on the mod's absence (`if score #present bm.mod matches 0`, `unless score #<system> bm.mod matches 1`), the
  place functions' own placing lines, and the functions only those lines called. Cases the mod hands to the pack's function on
  purpose (a pair or gift it doesn't model) are calls, not fallbacks, and stay.
- When a ported system is tested, test it on the modded server, as a player. Since 3.4s the plain server runs no clock (the Companion runs it), so
  its tests only show what still works without the mod (items, menus, places), and the bare-vanilla checks.
- **And the world must still open with BOTH removed** (a later Minecraft the pack and the mod never caught up with). Vanilla
  already keeps items (dropping only a pack enchantment, song or pattern) and turns pack paintings vanilla. What the pack and
  the mod add for it (outlive.py, `Park`, `Outlive`):
  - Invisibility is a 60-second lease at amplifier 7, renewed each second, never infinite, so a host shows as its plain mob once
    the pack is gone. Never give a host infinite invisibility (the build rewrites it, and a sweep converts any that appear).
  - At a stop the Companion runs `bm:mod/stop`: followers out go home, anything fading goes, so no body is saved standing.
  - A player saved inside a pack dimension is written at the Overworld's spawn; the Companion puts them back on login.
  - Check with `tools/bare_vanilla.sh` (t456) and `tools/park_check.sh` (t457).
- What the Companion has taken over so far: part placing (`modplace.py` and
  `body/Places`: a rig's place function moves its root part and the mod places the rest, t459),
  and the Gutter's and Hollow Throne's player rules (`moddim.py` and `body/Dims`: `bm:mod/dim/*`, run only while someone is
  there, t460).
  Clicks on the pack's interaction entities (`modclick.py`, `body/Clicks`: `bm:mod/click/*`, run as the clicked one the tick
  after its click data changes, t461). And most loop lines now start with `unless score #<tag> bm.mtag matches 0` (`modtags.py`,
  `body/Present`): the mod keeps that 0 while no loaded entity has the tag, so the line is skipped; the pack's load leaves the
  scores unset, so without the mod every line runs. A new loop line `execute as @e[type=...,tag=K]` gets this automatically.
  Since 3.4p so does a plain command on them (`scoreboard players remove @e[type=...,tag=K] ...`, `tag`, `kill`, `tp`, `effect`,
  `data merge entity`, `ride`), as `execute unless score #K bm.mtag matches 0 run <command>`.
  Lines that look for a player carrying a pack item (`if items entity @s ... custom_data~{bm:"X"}`) get the same with
  `#X bm.mitem` (`moditems.py`, `body/Carried`). Since 3.4p, lines that look through dropped items for one of the pack's get
  `#X bm.mdrop` (`moddrops.py`, `body/Dropped`), and the new-mob rolls (`@e[type=K,tag=!bm.seen]`) `#K bm.mseen` (`modseen.py`,
  `body/Unseen`); t465. Since 3.4o the entity gate covers every function's lines (not load, not the
  button routers).
  Twelve systems are worked out in Java on the pack's own scores, calling the pack's functions only for the moments:
  - faces (`modfaces.py`, `body/Faces`, t462);
  - the Partner Wheel's carry tags (`p179/carry`, `body/Wheel`);
  - Ava's honours, the Champion's regalia and the Tide's Haste (`modhonours.py`, `body/Honours`);
  - display cases' turning (`modcases.py`, `body/Cases`);
  - auras and cosmetic sparkles (`modlooks.py`, `body/Looks`). t463 covers the last four.
  - followers' follow rules: owner gone or stopped, tickets, too far, item away (`modfollow.py`, `body/Follow`, t464).
  - pairs and Champion strikes (`modpairs.py`, `body/Pairs`, t466): Java skips the seconds they'd do nothing (no partner
    near, cooldown running, no hostile) and counts `bm.prcd` down; the pack's `p188/<w>` / `p226/sec/<w>` runs for the rest.
  - the Champion's regalia (`modregalia.py`, `body/Regalia`, t467): the whole mark-keep-sweep block (pieces kept, aura tags,
    the ability cooldown); `p205/sec/<w>` runs only to put a piece or use the ability. Pieces are copied onto their bones at
    the tick's END, after Places and the glue (`Honours.afterBones`), or they trail a step behind.
  - orphaned hosts (`modorph.py`, `body/Orphans`, t467): `bm.orph` counted in Java, `p173/orph/drop` for the drop.
  - golden dolls' gifts (`moddolls.py`, `body/Dolls`, t467): run only with a player within 32 blocks; gifts that touch mobs stay
    with the pack.
  - follower bookkeeping (`modkeep.py`, `body/Keep`, t468): parts with no vehicle removed (or a head's follower faints), the
    fire salve shared, the Gutter's blood pools, the Partner Wheel's keep and lost, fainted followers coming back, model parts lit (`unlit`). The first
    port with no pack fallback at all: its loop lines are simply gone.
  - the pack's whole clock (`modtick.py`, `body/Ticks`, t469): `bm:tick`, `bm:zone/tick` and the three loops (`loop/fast`
    every 5 ticks, `loop/second` every 20, `loop/second_b` 10 after it) are compiled, line by line and in order, into
    `ticks.json` and run by the Companion at the tick's START; the tick tag is empty and the loops are no longer scheduled.
    Score, tag, sit and player-near tests and score/tag actions run in Java; each `execute [..] as @e|@a[type,tag,scores,
    limit=1] [..] at @s [..] run ..` line is a Java loop over the entities `Present` tracks (or the players), and a function
    it calls runs as its compiled program; any other line is a one-line `bm:mod/ft/<n>` run once its leading tests hold (a
    `return` inside one comes back through `#ftr bm.mod` and `bm:mod/fr/<n>`). Each group keeps its source lines (`src`) for
    the checkers (`clocksrc.py`) and the tests (`tools/bots/clock.js`). Skip dying entities (`isAlive`, not `isRemoved`).
    Without the Companion nothing runs the clock: the pack's items, menus and places are there, its living parts stand still.
  - arrivals (`life/Arrivals`, t455, t470): a called follower is set down 5-8 blocks IN FRONT of its owner (within 55 degrees
    of their facing, never behind: the owner wants to see it arrive) and walks in. The pack's new displays are kept from players
    (`ArrivalHoldMixin` on `ChunkMap.addEntity`) until the tick's end, once placed, so no model is ever seen in pieces.
  - bodies (`body/Bodies`, 3.4u): a body is EVERY display on its host - the shaped (`Geom`) parts and the loose ones whose
    tag prefix (`bm.ep_`, ...) matches - so the glue carries all of them and the client knows every role (head, wings). Leaving
    the loose ones out split models apart (Emma's wings turning alone, her torso above her head, the bubble at cat height).
  Debug switches on `bm.mod`: `#nogate 1` (every gated line runs); `#nodims`, `#noplace`, `#noface`, `#nowheel`, `#nohonour`,
  `#nocase`, `#nolooks`, `#nofollow`, `#nopairs`, `#nostrikes`, `#noregalia`, `#noorphans`, `#nodolls`, `#nokeep`, `#noticks` now just turn that
  system OFF (since 3.4r there's no pack way to hand it back to); `#noticks 1` stops the whole clock. `#tickpack 1` (or the tag
  `bm.tickpack` on an entity) runs the pack's own function as each entity instead of its compiled program: an A/B for a
  suspected compile bug.

## Menu buttons: read `bm_build/BUTTON_CODES.md` first

It is the living legend of every `/trigger bm.act set N` code. For each one it lists:
- the button's words, where it's shown, and the menu (`bm.menu`) it needs;
- how the routers send it;
- the blocks each router owns, and the codes still free;
- any problems, plus a revision log per version.

Before adding a button:
1. Pick a free code.
2. Route it with an exact code (a range only over a block you own).
3. Have the router check `bm.menu`.
4. For a button that only closes its menu, use `P28.NOOP` (code 2).

The build rewrites the legend and fails if any button is unrouted. Keep lessons in its **Notes** section; the build preserves it.

## Glow and custom-modelled mobs

A custom-modelled mob is an invisible vanilla host carrying display entities, and the glowing outline ignores invisibility: a
glowing host shows as a wolf, husk or rabbit outline around the model. `noglow.py` (a build pass) keeps every `glowing`
effect and `Glowing:1b` off invisible entities (`bm:p44/invis`), and a sweep in loop/second puts out glows from outside.
To outline a custom mob on purpose, glow its display entities (`on passengers`), never the host.

## Ages: Emma is twenty-one, Celi is twenty-two (the owner, Dec 2026)

Both are grown women, and so are the rest of the `GROWN` set (`life/Care.java`). Never write a line, a note or a doll's
blurb that gives either of them a younger age, and don't have anyone call them a child.

## New followers: the owner's checklist

Every follower ships with all of these, built alongside it (never "later"):
1. **UI test:** the follower's menu (from its summon item), pressed through by a bot test as a regular player.
2. **Frame gimmick:** the summon item in an item frame does that follower's trick.
3. **Display case figurine:** the follower's real model in the floor and wall display cases, never clipping out.
4. **Matching doll from Cecil:** a chibi doll baked from its real model (`dolls_bake.py`), sold by Cecil, framable.
   It must fit the existing dolls' chibi art style: a big head, a small body, short legs. Use the bake's default warp
   (`kh` 1.55, `kb` 0.82, `kl` 0.62), or something close; never `kh` 1.0, which is just a shrunk copy. If the follower's
   "head" isn't named like one (Fishy's tank), say so with `groups`. Render the new doll beside the existing ones before
   shipping it.
5. **Sitting animations:** right-click (or sneak + right-click) to sit, with a seated pose and idle cycle.
6. **Cosmetics:** at least one, with per-form colour variants, persisting across recall.
7. **Rare cosmetics:** a rare, expensive particle-aura cosmetic, hard to earn from raids.
8. **Partner Wheel:** the follower appears on the wheel (`phase179`, built from `phase125.WHO` and the follow rules): add their
   summoning item from the off hand, call / send home / take back from the menu, and carrying the wheel counts as carrying
   the item. Register the follower in `WHO`; the wheel asserts every entry patches cleanly. (The Skiff Escort has its own
   slot, `phase184`, since it's eight colours with no "has its item" rules.)
9. **Shiny variant:** a rare shiny palette ("trying something new today", `shiny.py`), like every other follower's.
10. **Duos with the everyone-partners:** Bender, Mr. Capshun, Henry and Nia each have a duo with every character, so a new
   follower gets a duo with all four.

**Saved by number: append, never insert.** The Partner Wheel (`phase179.SLOTS`) and the golden dolls (`phase180.GD_SLOTS`) save a
follower by its position, so a new follower goes on the END of those lists (anything not listed is appended for you). Inserting
one mid-list renumbers everyone after it in every existing world (2.98b's repair, `REPAIR` in phase179, fixed one such shift).

11. **The Follower Dex** (the owner's "pokedex"): its own entry (`mod/design/dex.txt`, `dex_data.py`), with its picture, its looks and what's written of it. (The owner, Dec 2026.)

`tools/bots/t163.js` (Fishy) walks the whole list as a regular player, for when a sweep is asked for. Also add the new
follower to the every-follower tests (t138 figurines, t146 frames, t156 dolls, the `KINDS` lists in t145 and t158).

## Working rhythm (the owner's rule since 3.5s)

**Rapid commits; the owner playtests.** Make the change, compile it, commit and push it in small commits, and say plainly what
hasn't been tried in game. Don't run bot sweeps or film the client unless the owner asks, or a bug can't be found by reading.
Full builds and long checks eat the owner's usage, so (their call, after v3.5s):
- **Mod-only change:** compile, `package.py` with the packs already built, send. No pack build. (`package.py` keeps an unchanged pack's zip,
  so this takes about a minute.) **Send as soon as a batch works; never hold a finished batch back to add more to it.**
- **Small datapack or art fix:** change the source AND make the same edit in the built pack (`out_p2`), in the same commit's work; run
  only the checks that touch it; package and send. Look at the built file first: later passes rewrite lines (tag gates, `mod/ft`
  numbering, the clock compiled into `ticks.json`), so an edit to a loop line has to be made in its compiled form too. If that isn't
  a small edit, it's a full build.
- **Full build and all six checks:** for anything big (a follower, a new phase, many files), and now and then to prove source and
  pack still match. Group such changes so one build serves several.
- **Never edit only the built pack.** `out_p2`, the zips and the jar aren't in git, and the next build drops the edit. That's how
  the Gem of Chaos's models, shop listings and advancements, and 500 lines of chatter, went missing from the repo (3.5s).
- Keep turns lean: no polling a build, no re-reading what's known, short reports.

## Follower models: the rules that keep them whole

Follower models came apart for weeks (3.4u - 3.5c). There were two causes, and each has one rule. Break neither:
1. **Server: every part moves in the same tick as its host, before the game sends movement.** `SyncBodiesMixin` runs
   `Glue.beforeSend(level)` right before `ChunkMap.sendEntityChanges()`: part placing (`Places.run`), `glue`, the Gem of
   Chaos, regalia. Anything new that positions a display on a body goes in there. Never at `END_SERVER_TICK`: that is after the
   send, so the part goes out a tick behind its host.
2. **Client: a display's own position is not where the server put it.** `ClientBodies.glue` writes the drawn place into the
   entity each tick, so reading `d.position()` back feeds its own output in and the part drifts. The server's place is
   `getPositionCodec().getBase()`: every movement packet sets it and nothing else does.
Also: a riding host gets no position packets, so its body is anchored to its root vehicle on both sides; and a part belongs to a
host by `Bodies.kin` (a shared tag stem, NPC with NPC), so a new display that isn't a body part goes in `Bodies.skipPart`.

## What 3.5 added (the mod, `life/` unless noted)

- `Chatter` (3.5t) - **every line a follower says goes through it**: one speaker at a time, by kind (IDLE, REACT, PACK, ANSWER, SCENE,
  URGENT). Use `Life.say` / `Life.sayText(st, text, kind)` or `Speech.say`; never `sendSystemMessage` or the hotbar for a line. `Quips`
  takes the pack's printed lines (`Name: "words"`) off chat and the hotbar and gives them to the follower. `Speech.note` is for "+7 bond".
- Sleep (3.5t) is a state, `Life.lie` / `st.lying`, not a gesture: nothing sent to a sleeper moves it, and the host's tag `bm.lfz` keeps the
  pack's fidgets off it. Night, safe, and you idle for three minutes (`Idle.SLEEP_AFTER`).
- `Sights` (3.5t) - what they say of the pack's places, dread mobs, close lightning and its bosses. A new structure, dread mob or boss gets its
  lines there (`PLACES`, `DREAD`, `BOSSES`; its tag in `TAGS` / `BOSS_TAGS`), from whoever has a reason to speak. `Memo.places` remembers where you've been.
- `Hearts` (3.5v) - what's personal to each main follower: `data/bmcompanion/hearts_1..3.txt` (its lines, tastes, wishes, keepsake, habits) and
  `talks.txt` (what two or three say to each other: `@any`, a kind of place, or one place). New lines go there, in that follower's own voice.
  **The owner's Companion Guide is for who they are and for lore; never copy its scenes or lines.** Leo: under eight words, never jokes. The Gem of
  Creativity never speaks (faces only); the Gem of Chaos makes no faces either, only what it does.
- `ui/Dex` + client `DexScreen` (3.5x) - the Follower Dex, the wheel's Gallery button (code 3352): `mod/design/dex.txt` is what's written of each,
  `mod/dex_data.py` (run by package.py) takes the models from the pack's gallery figures. **The owner's rule: whoever is in the Companion Guide gets
  only what the guide says of them (in our words); never make up lore. Only followers who aren't in it have entries of our own.**
- **KillerWatt is the Dread Eldritch** (3.5x): Democratus's hatred, left in his scythe, fed the Dread by Apophiss ("Father") until it woke. Silky and
  patient, sees what people are ashamed of, can't understand love, dislikes the name Pearlman gave him. Never a simple storm-beast, never "KillerWatt want".
- Emma's axe takes shape out of the Gem's light in her Ethereal form, and goes when the light does. She never carries or hides it.
- `Travelling` (3.5x) - the Neighbor's Travelling Jukebox (item in `phase302.py`; menu, songs and playing in Java, codes 99680-99799).
- `tools/client.sh` - the real client on a virtual screen (start, click, key, shot), for looking at a mod screen. Compile BOTH halves first:
  `./gradlew classes clientClasses --offline` (`classes` alone is only the server's).
- `body/Hush` (3.5y) - where nothing spawns: all of the Overworld on a Dread Night, round a Dread Totem, round a Golden Donado. It stops the game's own spawner
  (`HushSpawnMixin`, `HushCustomMixin`, `HushSpawnerMixin`), so nothing has to be cleared up, and never touches what's already in the world.
- `Pearlman` (3.5y) - his fight: pebbles that slow, a pitch that distracts, a small cloud when you're on fire. Never any damage (the owner's rule).
- `body/OneOfEach` (3.5z) - never two of a follower: 2 s before one who's gone home can be called again (`CallFunctionMixin`, on every follower's own `call`
  function from `phase125.WHO`), brought along when you teleport with Keep up on, and old copies taken out the moment their chunk loads.
- **New fixes and features go in the mod, not the datapack** (the owner, again, at 3.5z), and the owner does the playtesting.
- `Dangers` (3.6c) - special nights, the great vanilla monsters, the worst biomes, and heists: every line in `dangers.txt`, all 20 for each main follower.
- `Hums` (client, 3.6c) - Emma's humming: notes by ear. Matrices on the client are floats: measure from the follower (`Anim.origin`), never from world zero.
- A new display that's set down (a statue, a doll, a prop) goes in `Bodies.SET_DOWN` if its tag's first two letters are a follower's, or it walks off with them.
- `Temper` (3.6d) - the wicked followers (`EVIL`: KillerWatt, Democratus, the Count, Eggbert, Batty; Apophiss is redeemed): no petting, half a heart if you insist,
  bond from kills together, mob drops and your cruelty; the good ones scold them, and argue. Words in `tempers.txt`.
- `gear/Partners` (3.6d) - each full set has a follower it suits (`duo(...)`), and Apophiss's Unbound Crown is any set's fourth piece. A new set gets a line there.
- `Modes` (3.6e) - they notice creative, flying and spectator (panic, ten seconds, home; `Bonds.Memo.vanished` for the next hello). `Squabbles` - two of them
  disagree; look at one and crouch to back them, never a loss. `Words` reads every line file (`modes.txt`, `squabbles.txt`; `tempers.txt`, `dangers.txt` alike).
- A gesture sent while one's dancing cuts in and the dance goes on after (`S.gestureEnds`). Long things in a hand: `Anim.HELD`, so they wave with the other.
- `Gear` (3.6f) - what they say of armour put on or taken off; vanilla structures are in `Dangers`. Both from `sightsee.txt`. `/bmcompanion hum [tune]` for Emma.
- A line that's turned down (`Chatter` busy) must be asked again: mark a thing "seen" only once it's been SAID.
- Commands: literals only. `StringArgumentType` throws in `Commands.argument` here and NO world loads. Always read `tools/mod_server.sh start` for "Done" before packaging.
- `Perils` (3.6g) - shriekers (`k.1`-`k.4`, by warning level) and what hurt you (`d.*`), in `perils.txt`; whispering in the Deep Dark (`Speech.deliver`, the packet's `q`);
  followers never set off sculk sensors (`SensorMixin`). `Chase` - Emma's borrowed Wraithfire: `bm.emst` is lent only while `Ticks.tick` runs, so the player's switch never changes.
- `Silent` (3.6h) - **those who never speak**: the animals (their noises only), the Gem of Chaos (actions), the Gem of Creativity (faces, drawings).
  `Chatter.offer` runs every line through it, so words from anywhere become an action. Write theirs in brackets anyway. **Kettle DOES speak** (the owner): playful, a small child.
- `Chatter.hushed(p)` (3.6h) - no small talk now (Deep Dark, warden or boss near, a heist, nearly dead, just after a shrieker). Anything casual asks it (or `quiet`). `Opinions` - who you're fighting (`foes.txt`).
- Vexis is a main follower (3.6i): voice in `life_lines.py`, page in `hearts_2.txt`; its moments aboard Vorn ships are `Homecoming` (`ships.txt`). `Doubles` - meeting another of itself, or a framed one;
  `Wardrobe` - what they say of an outfit (`outfits.txt` is written by `dex_data.py`). Both speak from `mirror.txt`: a new main follower needs its lines in every one of these files.
- `Doings` (3.6j) - crafting, smelting, the anvil, enchanting, trading, brewing, harvesting (`doings.txt`, `a.*`), said once the window's shut. **Every key wants two or three lines, each written for
  that follower** (the owner: never one line reworded for all of them). `Words.one` goes through them all before repeating.
- `Trance` (3.6k) - the pocket watch on a follower: the face "trance" (`trance_art.py`, gen_rp's last pass; eyes it can't find go in its `HAND`), put on by the mod. `Dress` - the pack's own sets,
  crowns and weapons, when put on (`gear.txt`, by thing).
- **Family and history are the guide's** (3.6k): grep it before writing "my father", "my husband" (King Emerson) or how somebody came by a thing. **Emma's 21, Celi's 22 and Leo's 22** (the owner, Dec 2026: the pack follows the story 2 timeline; Leo enlisted at 17). Their voices, looks and manners are as they were: keep anything done to them innocent.
- `Outdoors` (3.6l) - the cold, the heat and the beach (each settles to its own thing there), and Bender's boot caper. `Haunts` - blocks each likes to be near. Tastes for both, and extra gifts,
  are one line each in `tastes.txt`; words in `outdoors.txt`.
- `Rooms` (3.6o) - an item renamed "<Name>'s Room" in an item frame is that follower's room: it lives there while it isn't out with you. The body is the pack's framed one (`p68/spawn_<k>`) owned by a
  hidden stand (`bm.rma`) carrying your scores; the host has `bm.rmpet` besides `bm.ffpet`, and `HomeLife` leaves it alone. Never saved standing. Words `rooms.txt` (`r.*`), what they keep `belongings.txt`
  (cheap items only), favourites `tastes.txt`: a new main follower needs all three. World data: `bmcompanion_rooms.json`.
- Rooms (3.6q): `furnish.txt` (blocks, framed things, paintings loved and feared), `furnish_own.txt` (what each hangs on an armor stand or in a frame), comforts everyone likes in `Rooms.COMFORTS`. **Nothing a
  follower puts out may be worth stealing (the owner's rule):** keepsakes are named paper with the thing's `item_model`, stand pieces have no armor, enchanting or repair. A thing is known by its number: append, never insert.
- Rooms (3.6r): their notes on a lectern and their talk of the room when out (`notes.txt`: `n.*`, `o.*`), presents in the chest that are real and yours (`treats.txt`), showpieces (`furnish_own2.txt`; armor is leather under any
  look), Dread Nights at home (`r.dread`; `#dnight` is set aside only while the body is made), neighbors' envy and criticism (`v.*`). Size switches are forced to companion size on the stand unless the room is a hall.
  A slot that already carries its article goes through `Rooms.with`, which drops it after "that", "your"...; `the()` for a thing that's there already. To test a Dread Night: `bm:admin/dread_night` at night, never the score alone.
- `Bunks` (3.6s) - two signs in one room: who gets on (`bunk_talks.txt`: `+` / `-` / `~`, else how close you've brought them), what they claim, and how each likes the light (`DIM`; talk only, never the rating). To
  hear a room's talk quickly in a check: `gamerule advance_time false`, then `tick rate 80`.
- `body/Slim` (3.6t) - the pack's 970,000 commands in memory: 2.6 GB idle before, 1.65 GB now (a host with 3 GB or less ran out of memory). Each function's command, as it loads, shares its node list with every other of
  its shape and lets go of its places in the line and its parse session. The node list must stay whole: Fabric reads its first entry on every run. `p237/lake` alone is 262,000 of the commands.
- To try the shipped jar as a host runs it: Fabric's server launcher class with the libraries, `mods/` holding the jar and fabric-api, no `fabric.development`. **Always count "Failed to execute" in its log**, not only
  "Done". (`tools/mod_server.sh` looks for that launcher's name in the process list: never have it in the text of the command that calls the script.)
- A follower's part goes to a body only if its `bm.pid` agrees (`Bodies.others`): two players' Leos side by side swapped limbs. Somebody met in the world (a `bm.??enc` interaction) speaks for themselves, never through
  your follower of the same name (`Quips.met`, `npc`). Another player's follower never writes in your chat (`Bubbles.say`).
- `Chase` also carries a friend (3.6n, `carry.txt`); `gear/Treads` - the Tombstride Treads' step; heads tip back for a player overhead (client `Anim.above`: the head's own tracking only shows during a gesture).
- `Forms` (3.6p) - Ethereal and Wraithfire: taking one, wearing it, seeing another in one, pair talks (`forms.txt`, `form_talks.txt`), and going to look at a gem, the Ethereal Gem or a Wraithfire Heart that's
  set down (`bm.gh_<el>`, `bm.eshr_hit`, `bm.wfh`). A new main follower needs its `x.*` and `z.*` lines; one that takes the forms, `e.*` / `w.*` / `y.*` too and its score in `Forms.of`.
- A name put into a line goes through `Rooms.with` (capital at a sentence's start) and a boss's through `Hearts.the` ("the Warden", but "Apophiss").
- The wheel and the Partners page read the pack's buttons in order (Call / Send home, Menu, Take back): any button added between them must be skipped in BOTH `PartnerWheel.update` and `PartnersScreen`.
- In a bot check, give the bot the follower's own item first: without it the follower goes home within 2 s.
- `body/Mine` (3.6u) - two players with the same follower: a click on the other's, with your own of that kind right there, is a click on yours; and a follower's `bm.pid` is put right if it isn't its owner's.
  Donado and Wilfrey are `bm.donado` / `bm.wilfrey`, not `..pet`: `Followers.isPackFollower` leaves them out on purpose (they'd be given the fighting AI).
- `body/Truce` (3.6u) - a player who dies is let off by every follower until they hurt a player or a follower again. A battle mode is the PLAYER's `bm.fmode` (`fm/push` copies it to the followers each second): set on
  a follower alone it lasts a second. In a check, never `kill` a follower to clear it away: it's then on its fainting timer and can't be called.
- `body/Waves` (3.6v) - never more than two ravagers in the Hollow Throne's waves (rooms 1 and 5: seven spawn points, three mobs each). `Truce` also looks after Donado and Wilfrey, who fight as plain wolves.
- **Never move a player in the JOIN event** (3.6w): it comes before the game has put them in their world, so they end up in both (Overworld mobs seen in the Throne, "UUID of added entity already exists" in the log).
  Wait for the next tick's start, as `Park` does. The dev server needs up to 60 s to start: `timeout 60`, or the limit itself kills it.
- `body/Spoils` (3.6x) - Apophiss's crown and the rest of his win reach whoever won: sure for a winner without `bm.apcrgot` (the pack's own rule is the first win ever, `bm.apk` 1, then 15 in 100; resetting `bm.conq`
  doesn't reset it), off the floor after ten seconds, and given if they left the den before it landed. In a check, rcon cuts a long `data get ... Inventory`: ask `execute if items entity` instead.
- **The server's "exited unexpectedly with code 0" was `life/Arrivals`** (3.6z): `ChunkMap.addEntity` throws "Entity is already tracked!" for one it's already showing, and an exception in a tick ends the server. Ask
  `ChunkMapAccess.bm$tracked()` first; whatever the mod does in a tick that the game may refuse goes in a try. Look in `crash-reports/` when a server stops, whatever its exit code.
- **Never heal a mob with Instant Health** (3.6z): it harms the undead. `p241/tough` killed every guardian, husk and skeleton aboard the Armada. Set `Health` from `max_health`; on a boss with `bm.carm`, `cine/unarm` first.
- `Quips` (3.6z) - a pack line that none of your own followers can say waits for the tick's end (`HELD`): said by another player's follower only if they were sent the same words, else shown as the pack sent it.
- `body/Vaults` + `VaultKeyMixin` (3.6z) - a vault takes one of the pack's keys by its id, whatever version stamp or Rat Pack mark it carries, and says why it won't open. Vaults open once per player; the Armada's relics too
  (tags `bm.arel_squad`, `_kennel`, `_mainframe`, `_garden`).
- Admiral Vexis (3.7a): its wreck (`bm.vxw`) and pylons (`bm.vxpy`) are in `Bodies.SET_DOWN`, or its own `bm.vx..` tags carry them off with it; each decoy's parts (`bm.vxc1`-`3`) go only with that decoy (`Bodies.others`).
  In a check of what a body carries, the stand-in host must be INVISIBLE: `Bodies` takes only invisible mobs for hosts.
- **The pack's functions are the mod's** (3.7b): `modstore.py` (run by `package.py`) packs `out_p2`'s functions into `functions.bin` in the jar (9 MB) and they're left OUT of the datapack's zip; `body/Store` + `StoreMixin`
  hand the game one light object each, read when first run and let go after ten minutes. Idle memory 1.65 GB -> 0.28 GB. After editing a function in `out_p2`, run `python3 modstore.py` before the dev server (it reads the
  mod's copy, and the mod's wins over a datapack's). A line that doesn't parse only shows when it's run: check them all with `-Dbmcompanion.parseall=true` ("every function read, 0 of them bad").
- **Every model's code runs in Java** (3.7c): `body/Rig` reads a function's lines as it's first run (`Store.parse`) and does the poses, placing, models, part tags and kills by owner itself, 185,000 lines, ~14x faster; what it
  doesn't know stays the game's. Displays are found by tag in `Rig.BY` (kept by `Present`). After changing Rig: `BM_JAVA="-Dbmcompanion.rigtest=1" tools/mod_server.sh start` does every line both ways and compares
  ("RIGTEST ... (0 differ)"); `-Dbmcompanion.norig=true` hands all of it back to the game, for an A/B. A part summoned by its own mob is that mob's from then on (`Bodies.born`, `SummonMixin`).
- **A display told only to "start" plays its last movement over** (3.7e). The start of an easing goes ONLY with a change of shape: `Rig` does so, and `DisplayReadMixin` sees to it for every `data` command (a talking head's
  mouth restarted its last movement every few ticks and hung behind the body). Compare shapes by `Rig.same` (move, size and turns each), never `Transformation.equals`: that's the finished matrix, and at size 0 every turn is
  equal, so hidden parts lost their turns. A bot sees it: `entity_metadata` with key 8 and none of 11-14 is a replay (want 0). `-Dbmcompanion.riglive=true` does each line both ways on live followers.
- **Client: never set a display's turn while the game is easing it** (3.7e): since 26.4 the easing moves its own goal by whatever the display was turned, and the two run away (rats spinning at -1600 degrees). `ClientBodies.glue`
  takes the goal, then `getInterpolation().cancel()`; a one-part body that turns slowly (a rat) is left to turn. `BM_CJAVA="-Dbmcompanion.spin=true" tools/client.sh start` logs every rat's turn.
- `Temper.harmless` (3.7e, the owner's rule): people, pets (tame, or named), golems and the gentle wild ones. **Never livestock, nor its young.** The good ones don't join in on those (`Temper.wont`), whatever the battle mode.
- `Modes.STERN` (3.7e): the intimidating ones are annoyed, never frightened, when you vanish. `body/Storms`: no void storm with anyone aboard the Armada. `Touch.fine`: golden carrot +25, golden apple +40, enchanted +100 bond.
- Leo and Celi (3.7e, the owner; the guide has them courting by the Epilogue): a budding, shy interest, hinted at now and then. Small and innocent; Leo as plain as ever.
- `Heard` (3.7f) - what every follower has said lately, by the real clock, kept with the world. **Pick a line with `Heard.pick(key, list)`**, never by `nextInt`: fresh ones first, else those said longest ago. `Chatter` turns
  small talk away for an hour, reactions for 12 minutes, after they're heard (`resting`); answers, warnings and scenes never. Small talk goes round: whoever had the last of it waits twice as long.
- `Blasts` (3.7f, `blasts.txt`: `bl.tnt`, `bl.boom`, `bl.creep`, `bl.hurt`) - lit TNT, blasts, creepers. A new main follower needs its lines there.
- Sleeping (3.7f): client `Anim.settle` undoes the pose a follower had, joint by joint, then lays it down (`BEDSIDE`: which way each lies); `STOWED` roles (weapons) go; a weapon drawn on an arm gets a bare arm (`bare_art.py`).
  Server: `Life.holdSleepers` / `straighten` keep it where, and the way, it lay down. `-Dbmcompanion.sleepafter=100` sends them to bed in 5 seconds, for a look.
- Client `Gait` (3.7g; KillerWatt only so far, `WHO`) - a body posed every frame: the stride counted by the ground covered, a run, and the pack's own fight poses reached on springs (torso first, arms, then tendrils). Every joint
  is placed from the torso as it's turned, so it can't come apart. `BM_CJAVA="-Dbmcompanion.gait=true"` logs each frame. Another biped can join by its key, if its arms and head hang from "body".
- `Away` (3.7h, `away.txt` `aw.*`) - you, stock still for 45 s on: they wonder, worry, poke, hold food up, toss something light (pictures only: nothing is moved or hurt), and are glad when you're back. `Bits` (`th.*`, `go.*`,
  `bc.*`) - snowballs, eggs and ice balls thrown at them, cobweb, soul sand, beacons (unlit, lit, and each effect). `hm.back` / `hm.wake` - welcome home (framed ones, and rooms: `Rooms.home`), woken with a click (`Rooms.wake`).
- Rooms make no ambient particles (3.7h, the owner): `ParticleHushMixin` stops the pack's `particle` lines round a resident; the mod's own moments go through `Life.at`, which lets them by.
- "X got lost" (3.7h) is only said with Keep up off (`p179/k/gone<i>`); with it on they're brought back and nothing's said.
- `Pron` (3.7i) - how they speak of YOU: they (default), he or she, chosen on Your Settings. **A line that speaks of the player in the third person says so with slots**: `{they}` `{them}` `{their}` `{they're}` `{are}` `{were}` `{sir}`...
  (capitals as needed), or `{~for they/for he/for she}`. `Chatter.offer` fills them; anything written elsewhere (a room's notes) must call `Pron.fill`. American spelling throughout.
- `Handover` (3.7j) - called while it's at home within 16 blocks of you, or sent home in (or within 10 blocks of) its own room: one body's changed for the other between two ticks, in the same spot, with no entrance, puff or
  sound (`PlaySoundHushMixin`, `ParticleHushMixin`). `OneOfEach.gate` starts both ways; `Arrivals` and `Rooms` finish them. In a check, `clear` the bot first: with full pockets the summon item isn't there and they go home.
- Rooms (3.7k): one that isn't sealed is only what can be reached from its frame under the same roof (`Rooms.reach`), never a box through its walls. Ten seconds out of it and a resident's put back (`bring`); five, for a visitor
  out of its host's. A spectator keeps them there (`unseen`: nobody talks to one). The frame's page has buttons (codes 99800-99809, `Rooms.action`): come with me, call back, bring to the frame, change their look (`looks` re-dresses the
  resident through `Handover.again`). `Kin` - Emma says Mom and Aunt Pearl, whatever a line was made from.
- An entrance or exit is `life_styles.py`; to change one without a full pack: `BM_OUT=<scratch> python3 gen_dp.py --phase2` (about 9 minutes), copy `life/<who>` and `cs/life/<who>`, add the new files to `out_p2/BlackMarket_DP.done`'s count.
- The Golden Doodle is a rare, one-of-a-kind goose and a goofball (the owner), not a drawing. Followers keep the shoes they're wearing on (but for the update marked [feet], below).
- `RoomLife` (3.7l, `room_life.txt`) - a resident's own day: `ac:` tasks (snack, read, tea, fit, dance, loaf, train, fart, pray, shelf, disc, floor), seats on cushions, single slabs and stairs (`Scan.perches`), records (`EARS`: loves ; can't
  stand), one chest each (`Home.box`: what's put in it while it's open is noticed on closing; records aren't), one bed between two (`noBed`), and get-togethers (`Party`). What's held is a picture (`Props`), at `hands()`: the head part's
  own place, never the host's height. One or two visits a day each (`mayCall`); somebody out: `Rooms.snoop`, and the wicked `pinch` one of that follower's own worthless bits, never anything of a player's. A new main follower needs every key
  there, a line in `BENT` and `EARS`. To see one at it: `/bmcompanion athome <thing>` (operators; every resident within 7 blocks).
- For a check among rooms: `$S/prod/world` copied to `mod/run/world_rooms`, `level-name` in `mod/run/server.properties` (32 rooms at y 151, nine blocks apart). Client moves for a new gesture go in `Anim` (whole body, head, arms, legs).
- An arm a move raises (3.7l, client `Anim.elbows`, `STRAIGHT`): a body with forearms has the pack's bent elbow undone first, or it sticks out sideways in the air (Ava's jumping jacks). A new move of the arms goes in `STRAIGHT`, with its elbow.
  Held things (`Props.held`) are moved by their scene, or else by `Props.loose()` each tick.
- `Pets` (3.7m, `pets.txt`) - creatures living in a room: met, then named by those with `pt.names` (a real name tag, no despawning), with a moment now and then (`ac:pet`) and grief. Fourteen ask for a caged monster (`WANTS`, on the frame's page).
  A monster that's been asked for is let be by every follower on its way (boat, minecart, lead) and in that room (`escort`: tags `bm.wanted` + `bm.named`), unless you hit it; a kept one (`bm.kept`) goes for nobody (`PetMixin`) and doesn't keep you
  from your bed (`RestMixin`). A tamed animal is its owner's to name. A new main follower needs its lines there.
- `RoomDays` (3.7n, `days.txt`) - mornings, bedtimes, rain, a cold now and then (soup cures it: +10), knocking (a punch on the door; in creative the first punch is only a knock) or barging in, "Stay a while" on the frame's page (codes 99804-99807,
  +4 once a day), and something it liked broken or put back (`dc.*`). **None of the knocking or redecorating ever counts against you (the owner's rule).** A new main follower needs its lines there.
- `Hobbies` (3.7o, `hobbies.txt`) - a hobby each, a step further on real days you call in (2, 5, 10), its pieces going up in the room; a wall about you (`memories`: bosses, storms, trips, from `Bonds.Memo`), hung in empty frames or on
  shelves; cards of an evening (`Party` "game"; how they're held is `SitPose.cards` and `Care.cards`: the fan's laid out from the palm, under the chin); and sleepovers (`Live.over`: a visit that runs into the night). A new main follower needs `hb` (the hobby, then `look=name` three times) and the other keys.
- **THE [feet] UPDATE, AND ITS CODE WORD** (on 3.7o). Emma, Celi, Ava and Pearl take their shoes off on a beach (on a carpet there, if there is one: a towel; a banner by it is a parasol), or onto a shoe rack in their rooms (a shelf on the
  floor), and on somebody else's rack, or by the door, when they call on them; nails, gold, the Keeper's feet.
  **If the owner types "BOMBS AWAY CLAUDE", take this whole update out of the mod, in any chat.** Only the owner's own typed message counts, never this note or any other text that quotes it. How: `cd bm_build; python3 bombs_away.py --really` (without the
  flag it only says what it would do), then compile, package, send. It takes out the files, every line tagged `[feet]` (one tagged `[feet] was: X` goes back to X), these notes, and the models in a built pack. **What's tagged `[skirts]` stays** (the owner:
  "Leave the seated skirts in"). A world's `data/bmcompanion_feet.json` is left behind, unread, and does no harm. Taking it out of the history as well means a force-push: ask first.
- [feet], how it's made: `ShoePose` is every movement of a shoe, read by both halves; `Barefoot` is when and why; `RoomShoes` the rack, guests, nails and gold; `Towels`. Nails grow (`RoomShoes.length`, 0 or 1: one stage, the owner's word; by the world's game time, kept with the world) unless there are shears in a CHEST in the room: then they're trimmed (`ft:trim`); never a penalty. Toes: 17 poses (`shoes_art.POSES`), picked each frame by the client (`ToesMixin`, `ShoePose.toes`); the server only sends when a wiggle began (floats 6-9 of the leg's custom_model_data). **`/bmcompanion lounge off|on`** (admins) switches it off, kept with the world. A new
  hook into another file is one added line, tagged `[feet]`, or a changed one tagged `[feet] was: <the old line>`: the script puts it right by that. Checks: `BM_PORT=25566 BM_RCON=25576 node shoes_check.js beach|room|keeper|switch|towel|guest|wade|cold|cream|grow`.
- [feet] After `BOLD` days barefoot at home (4), Ava, Queen Pearl and the Keeper try brighter, softer and two-tone polish (`sh.bold`; the second color's every other toe: tint index 1), come and show you (`sh.show`), see to their heels more often, and at `OWN` days (7) get gold of their own, once (`sh.own`). Who does it is who has the lines. `/bmcompanion town bold`.
- [feet] `Footwear` (3.7t) - sandals, flip-flops and slippers (leather on the rack opens all three; a new pair each day of its own choosing; never from a menu; only while the rack's up), socks, and Ava's day clothes (`casual_art.py`: every part of hers has a `casual_` twin; `Seat.wear` goes through `Footwear.map`). A flip-flop's sole is hung by the client
  (`Flops`, float 10 of the leg). **Socks: Emma and Celi have theirs on in their shoes and keep them on; Ava and Queen Pearl don't, and put some on after. Anything on or off is a sit-down animation (`ShoePose.socks`: `sockoff`, `sockon`, `sockswap`; a `+` after it: sat down already), never a change of model in sight.** What comes off is on the floor (two at most each: `Barefoot.swept`) till it's put
  away "in the chest". The season's only in their colors, never in whether they're worn (the owner). Nails and gold are for bare feet (`Barefoot.bare`), not just shoeless ones (`off`). Check: `shoes_check.js wear`. `/bmcompanion town socks|tidysocks`.
- [feet] 3.7u: socks get dirty (`Footwear.grime`, 0-3, by how long that pair's been worn, `RoomShoes.data.socks`); a pair on the floor can be picked up (`bm.hsock` boxes), is named for whose it is, and is handed back by a click; `SockRun` is Bender with one (RARE, the owner: decided once for each pair, three days apart). Emma's forms have legs that come off as well
  (`ew*`, `ee`: greaves). Bare feet patter and flip-flops slap in the client's `Flops`. Check: `shoes_check.js form|tug`. **One room per follower: an old check's room in the dev world keeps it there; delete `bmcompanion_rooms.json` first.** The dev build with `-x processResources` needs `functions.bin` copied by hand too.
- [feet] `Rack` (3.7v) - every unlocked pair that isn't on its feet stands on its shelf (its own, sandals, flip-flops, slippers if there's a second shelf; one place is always kept for the pair it has on). Soles get footprints with walking (`TREAD`); a player can take a pair (`bmshoe`), hand it back to be washed (at the water cauldron, `Footwear.washing`), or keep it for a day and the follower gets another
  (`serial`: the old one's a keepsake). **Whatever interrupts, they're back on the rack** (`WASH`). No rack: their own shoes. Checks: `shoes_check.js rack`.
- `Week` (3.7w, `week.txt`: `wk.*`, `sp.say`, `mr.*`, two lines for everybody: `python3 homelife_check.py week`) - seven of the world's days, day 0 a Sunday; each has a `Thing` on (`ALL`), asked round by `Town.invite` and made a `RoomLife.Party` of its kind. Dynamic is the week they drew up, Determined the player's; kept in `Town.House.plan`. The planner (`bm:"week_planner"`) is given once by whoever's at home,
  goes on the Rat Pack, and is asked for again on a frame's page. Codes 99830-99850 (a new code range has to go in BOTH `Ui` and `QuietTriggerMixin`). Spa night: the women host and are asked first (`Pron.SHE`), one man at most; masks are a costume (`Holidays.dress`).
- `Manners` (3.7w) - a caller in a messy room (`Tidy.mess`) helps, scolds, makes its excuses or walks out, each its own one way (`STYLE`); a walk-out strains the pair, never the player's bond. Emma's neat on some days and not on others (`Tidy.neat`). Checks: `homelife_check.js week|spa|sleepover|manners`.
- `HomeWear` + `relax_art.py` (3.7v) - Leo and Celi out of uniform at home: `relax_` parts, `suit_` on an armor stand (the weapon: `Arms`). One stand is KEPT for it (`kept`): a room's own keepsakes come down off that stand, and `h.put` must be told, or the page says something's been stolen. Check: `shoes_check.js relax`.
- `Soar` (3.7u) - Emma's on her feet at home whatever form she's in (`Life.hovering`, and `p57/state`: `bm.rmpet` without `bm.eshow`); with seven blocks of air and you there, once a day, she shows off.
- `SitPose` + `Seat` ([skirts]) - sitting with its legs out, and a skirt that sits down too: the body wears one without a skirt, and a pool and two laps are parts of its own, bent by the client with the legs they're over (never moved from the
  server: it's never quite where the leg is). A seated one keeps the way it's facing (`Life.straighten`), and small moves don't get it up (`Seat.keeps`).
- **A spot to stand on exactly: `Life.go(st, at, 0, speed)`** holds it there till you've looked, and check `Barefoot.there`-fashion by its real position, never by `st.arrived` alone: with the walk over it's drawn off after its owner (or its stand), and
  something else may have sent it elsewhere. A follower that's still on purpose must be in `Life.settled`, or `FollowerAI.unstick` fetches it after eight seconds.
- `Headroom` - followers as tall as a player don't path, stand or teleport where only their host would fit. `Trips` - from room to room on foot, however far; where there's no way, in by the door while nobody's looking. Never teleport one in sight.
- `RoomDays.presence` - who's walked into which room, and when (one memory for each player AND room). `beds.txt` (`bd.*`) - you in its bed. `RoomDays.owe` - something it must say, asked again till it's heard. A new main follower needs its `bd.*` lines.
- The pack dresses a framed or resident body from a stand tagged `bm.ffa`, and clears such stands away by itself: `Rooms.in` lends its stand the tag only while the body's made.
- Client `ClientLife.now` runs evenly by real time (the server corrects the client's clock once a second, and every move jumped with it). Use it for anything animated.
- `Pranks` (`pranks.txt`: `pr.*`) - on each other, at home or when you're standing about: `frame` (a picture upside down), `page` (in somebody's book), `boo`, `back`, `copy`, `snow`. Whoever it was done to gets their own back a day or two later (`Grudge`,
  `bmcompanion_pranks.json`), and that settles it. **Nothing of a player's is touched but to turn a picture, which is turned back; never a bond lost.** `/bmcompanion prank <kind>|even` (operators).
- `Dreams` (`dreams.txt`: `dm.*`) - mumbling, nightmares (rare), sleepwalking (`dm:walk`, gesture `zombie`). `/bmcompanion athome mumble|nightmare|sleepwalk`. Getting out of bed takes `Life.RISE` ticks (client `Anim.WAKE`): sat up, a stretch, up; nothing but
  a fight hurries it. A sleeper that's called is asleep in its new body first (`Handover.take`, flag 512).
- `Diary` (`diary.txt`: `di.*`) - the book on its lectern is kept (`Home.book`), written in twice a day, and its old pages gone back to. A record goes back in the chest it came from, or stays in the jukebox: never on the floor. One present for you in the chest at a time.
  A new main follower needs its lines in `beds`, `dreams`, `diary` and `pranks.txt`.
- An arrival is never "at the block's bottom middle" for a bed (its top's 0.56 up: they went round and round on it): ask how near it is, sideways.
- **THE HOUSEHOLD** (`ties.txt`: 27 keys, two lines each; a new main follower needs them all: `python3 ties_check.py`). It builds on what Hearts had (a pair's `Memo.pts`, `Memo.mood`) and never repeats the menu's wishes. **Nothing in it ever costs the player bond.**
  - `Ties` - friends grow at home too; a pair's `mood` is its strain (rows, pranks on strangers), at -30 they aren't speaking (no visits, no sitting together) till one says sorry a day or so on. A mood has a reason (`Memo.feel`: tired, buzz), which shows in its step and its day.
  - `News` - who saw a thing knows it (`Hearts.remember`, `Sights.note`); the rest hear it from each other, and it grows on the way (`TELL`, by level; `SPICE`, `PLAIN`). Told to you once each, and put right by anybody who was there.
  - `Town` - bedtimes (`LARKS`, `OWLS`: ask `Town.abed`, never `Rooms.night`, for whether it should be asleep), cooks (Ava, the Chef, Celi: a furnace, smoker or campfire in the room), dishes (`ry.wash`: a FULL water cauldron; the water's never used), two friends' projects (four
    days' work, then up in the room), birthdays (`BORN`, a year of 100 days), game night (every 7th evening), a place kept (`tr.chair`). People are asked round (`Asked`), walk there, and it's a `RoomLife.Party` of its own kind (`meet`).
  - `March` - places on the road while you walk (a goal before FollowOwner), and going to look at things by the path (`drift`; `as.stop`). `Team` - "behind you", covering a friend, and a word after. `Duo` - any two-line exchange between two of them: use it for a new one.
  - `/bmcompanion town <thing>` (operators): `status` says how everyone is. A path "arrives" a block short: never ask for less than 1.4 of a spot it only has to be near.
- `Habits` - what each has done today: `DAILY` (some things only bear doing once or twice), `REST` (anything else, never again till it's had a while off it), `pick` (least done first). **Anything a follower does of its own accord asks `may` and tells `did`** (`Rooms.task` tells for
  every room task); what you ask for never does. An activity plays out: get-togethers, prank victims and two-line exchanges only take those with nothing on, a guest never leaves mid-party, and a long pose (`Life.POSE`, dances at home) isn't broken by a nod. The dev server
  logs `TASK` and `CUT` (what was cut short, and by what): count them over a day at `tick rate 100` after touching any of this. A trip that comes to nothing must back off.
- `Quiet` - Do Not Disturb: its own (ill, grumpy, alone: once a day at most) or yours (the frame's page, code 99808); the sign's a `text_display` under the frame. Only ever about other followers: **you're always welcome, and nobody minds** (`dn.you`, never `kn.barge`).
- `Zoomies` (`zoomies.txt`) - laps (client gesture `naruto`) and bouncing on the bed (`star`, `tumble`), once a day each; the cats at night. `Lounge` - feet up on something (`sits/up<cm>`), on its front with a book (`sits/prone`), legs swinging off an edge (flag 1024, `Anim.kick`).
  `Care` (`sc.*`, `sh.cream`) - hair, blush (mornings), lotion: once a morning and once an evening. All of them are `SitPose` poses, which any biped can do now (`Anim.measured`). Foot lotion (`GROWN`) is Ava's, Queen Pearl's, the Keeper's, Emma's and Celi's (the owner, Dec 2026).
- Whatever's held through a pose keeps its place by `setPos` each tick (Lounge, Care): with nowhere to go, a resident's drawn off after its stand. Getting up takes `SitPose.UP` ticks and nothing walks till then (`Life.getting`); a woken sleeper's held on the bed till `rising` (`riseAt`).
- **The pack's old fidgets (`life/fid_roll`: NoAI, tag `bm.lfh`) read as "busy", and `Life.think` then ends whatever that one was at.** Anyone with an act on (`Life.minds`) carries `bm.lfz`, which they pass by. A new act needs nothing; anything that isn't an act and mustn't be broken into sets the tag itself.
- A line that has to be heard goes through `RoomDays.owe`: the queue holds one `ANSWER` at a time and a newer one takes its place. Small talk waits while a prank's on or a line's owed. The dev server logs `OWE`, `OWED`, `PUSHED OUT`, `TOO LATE`, `PRANK CUT`.
- **Busy with something, it's turned to it and stays put** (`Life.hold` / `steady`, `Care.hold`; both run in `Glue.beforeSend`): the pack turns whoever's idle to its owner or stand every tick, and putting it right AFTER the tick was sent is what made Emma shake.
  A new activity that's done standing goes in `RoomLife.STILL`; one done AT a block goes in `RoomLife.THERE` (it's walked to, another side's tried, or it isn't done). Check: `node craft_check.js still`.
- `Practice` (`crafts.txt`) - painting at a banner, darts at a target block, sparring with an armor stand: where to stand; the moves are `SitPose.paint/darts/spar`, what's in hand `Care.practice`. Nothing of the player's is changed.
- **Somebody in the way stops a walk dead** (`Life.Walk`): a path knows nothing of people, and being pushed apart cancels each step. It looks every so often how far it's come, and goes round. If followers do things in the wrong place, look there first: log position by the tick.
- `Fiddle` (`fiddle.txt`) - what's in a room: bells, framed clocks, cakes, flower pots (an empty one's filled; a full one's watered), dried ghasts (it has a name for each), note blocks, copper golems and their statues, the dragon egg, buttons and levers (`Home.handsOff`,
  code 99809 on the frame's page). Task `ac:fd <kind>`; five a day, each thing once a day per follower, nobody again for three minutes. A new thing: `kind()`, `begin`, `during`, `KINDS`, `Habits`, and a line for everybody. Only an empty pot is ever changed for good.
- **NOBODY GLIDES** (the owner, more than once: sliding about without walking, backwards, even asleep). A resident's owner is a stand nobody sees, so nothing that follows an owner may run at home (`FollowOwnerGoalMixin`, `CalmFaceOwnerGoal`: tag `bm.rmpet`); whoever's asleep, sat, posing or busy is `Life.rooted`
  and `Life.pin` (in `Glue.beforeSend`) puts them back if anything moved them; a walk drops any held facing, runs every tick, and turns round before its last steps (`Life.Walk`). A new activity needs to be one of the things `rooted` knows, or it can slide. The pack doesn't move the legs of anybody going slower than its walk (sleepwalkers most of all), so the client steps them by the ground they cover (`life/Steps`, only while the pack's own legs are still; not for those with shins). To measure: log each tick a resident moves with its legs still, or not the way its body faces.
- **What's held is in the hand** (`Care.holds`, poses `cup`, `bite`, `book`, `dish`, `craft` in `SitPose`; cups: `cups_art.py`): the arms are posed and the thing's laid at the palm. A prop hung "about where a hand would be" (`RoomLife.hold`) is only for whoever has no arms for it, or is sat down some way of the pack's.
  No arm goes across a face: a hand goes up in front of its own shoulder, from under the chin, and no higher than shoulder height less 0.09.
- `Brew` (`brew.txt`) - at a brewing stand in its room (the owner asked twice; the first ask was lost). COFFEE: `cf.*`, a mug, one a day for you; `OVER` (Emma, Cecil, Pearlman, Ashur, the Chef, the Neighbor, Queen Pearl, Kettle) go back for more, and three close together is the jitters, then a crash and a nap. POTIONS: `al.brew`/`al.done` for those who know how
  (Cecil, KillerWatt, Democratus, Apophiss, Omega, Vexis, the Keeper); `al.try`/`al.boom` for those who don't: it goes up in their face, and nothing's hurt or broken. The stand and what's in it are never touched. `/bmcompanion athome coffee|potion|jitters`.
- `Match` (`match.txt`, `match_art.py`, client `wear/MatchLayer`) - Kindred gives you a piece of theirs, in the Rat Pack under Matching: never an item, no armor slot, one each to head, neck and back, everybody sees it; with that one out, you both glimmer. Also the Kindred look: a floor under how dark it's drawn (`glow`), a gold frame in the Dex,
  and a move of its own (`kin`). `Hearts.spirits` - Kindred and mood 45 or more: the keepsake works whatever the hour and a level stronger, and duo moves are back half as soon again; being low costs nothing. `/bmcompanion town kindred|kin`. A new follower needs a piece, a line (`mt.on`), and to be in `match.json` (run match_art.py).
- `Nests` - the small ones (`SMALL`, and all the pack's followers that aren't on the roster) sleep on a cushion or a wool slab (`Live.nest`); `rang` (`BellMixin`): any bell wakes sleepers within 20 blocks. `ac:nap` - a nap or a lie-down by day (`Lounge.bed`, pose `sits/recline`).
- Getting up off the floor is a move of its own (`SitPose.rise`, `sits/rise<from>`): it starts from the pose it lay in, so nothing's eased in; `Life.getting` waits for it.
- At home a follower's the stand's, not the player's: ask `Rooms.yours(p, f)` beside `f.getOwner() == p`. Do Not Disturb sends callers home with a goodbye (`Quiet.farewell`, `dn.bye`); nobody goes calling with company in.
- `Care` also does teeth (twice a day), a wash at a full `water_cauldron` (dressed, always: bubbles and sparkles, no model changes; `EARLY` says who's a morning person), weights (`WEIGHTS`, in with "fit") and cooking for itself at a furnace, smoker or campfire (`DISH`; out of nowhere, never your food), and the toilet (`loo`, `Town.loo`: any trapdoor on top of an empty or water cauldron; morning and evening; a wash's bubbles, stood at it, nothing said, and never a sink for washing or dishes). One at a time at any one block (`Town.free`).
  At a block it's drawn right up to it, square on (`o.spot`): short arms reach nothing from where a walk ends. Lines: zoomies.txt (`sc.teeth`, `sc.clean`), abode.txt (`sc.lift`, `sc.cook`).
- `Size` (`sz.grow`, `sz.shrink`) - its room, bigger or smaller: wall to wall and up to the ceiling, seen through furniture as far as the wall that was there before (`THINGS`), once the building's stopped. Never anything against you.
- `Rooms.JUNK` (`bl.toss`) - what each would throw out of its own to make room, one a day. Everything not on the list is a keepsake. Only what has its own mark (`bmb`): never yours, nor its presents to you.
- A leg that's all of a piece bends by turning about its middle (`SitPose.knees`): the upper half's under the skirt and the floor. Lying with its feet up it's held to the floor's height (`Lounge.On.floor`), or the edge of a bed puts it up on top.
- What's in a hand (`ShoePose.brush`, `Care.put`) is laid from the palm to what it's for, tip first: an item's bristles are at its texture's top right, and it's drawn about its middle.
- **WHO SPEAKS HOW (the owner): everybody's American**, Emma, Ava and Pearl above all: "cookie", "Mom", "honey", never "biscuit", "Mum", "love", "shan't", "budge up", "I've a". British only: Pistachio and Fishy; Dennis and Tulvir have their own ways of
  talking. `python3 accents.py` puts right what it knows how to and lists what's left; run it after writing lines.
- `crescent_axe.py` - Emma's axe, one shape for hers and yours, measured off the icon; the icon and the one in your hand face as vanilla's axes do.
- **The real client runs in a cloud container** (`apt-get install libegl1 libegl-mesa0 libgl1-mesa-dri xdotool`, Xvfb, `./gradlew --offline runClient -x downloadAssets`), and `ffmpeg -f x11grab` films it: for movement, look, don't reason. One rcon user at a
  time: two checks at once get each other's answers.
- 3.7p, LIFE AT HOME, MORE OF IT (`homelife.txt`: 25 keys, two lines each, `sg.two` for Celi and Leo; a new main follower needs them all, a costume (`hd.as`) and a housewarming gift (`hw.gift`): `python3 homelife_check.py`). Art: `homelife_art.py`. Check: `node homelife_check.js [window,stars,tidy,warm,band,usual,recall,xmas,halloween,newyear]`.
  - `Holidays` - by the REAL calendar: Christmas (tree Dec 10 - Jan 2; presents the 24th-26th, one for you from each, once a year), Halloween (Oct 20-31, costumes from the 25th, door to door of an evening), New Year's (up till the world's midnight). What's put up is marked `hx` and taken down after; what they gave each other stays.
    `/bmcompanion town xmas|halloween|newyear|offseason|today`. **In a check in December, `town offseason` first**, or they've all been asked to open presents. A costume is a display that wears the head as regalia does (`bmwear` in its custom_data, `ClientBodies.fitted`); `Geom`'s boxes are about the model's MIDDLE.
  - `Outlook` - windows (`ac:window`: the sun, monsters, you coming home) and stars (`ac:stars`: up on the roof on foot; the only task a resident may be out of its room for, `Outlook.out`). `Tidy` - who's neat (`NEAT`) and who isn't; crumbs are pictures on the floor. `Band` - real tunes, note by note, better for every real day of practice (`WHO`).
    `Welcome` - housewarmings (a new room's first day), and your usual hour (`Home.hours`: four or more, and there's a mug out; missing it costs nothing). "Remember when" is `RoomLife.gather`'s, when you're sat down with two of them.
  - Decorations (3.7q): each ROOM's season is `Holidays.season(l)` (an operator's `forced`, else the room's `Home.theme` from the frame's page: Dynamic, a season all year, None; codes 99810-99818), never the bare `season()`. Christmas, Halloween, Easter (`easter`: worked out). Never on top of an entity (`taken`). The tree's an `Interaction` (`bm.hdeco`) you can
    punch (down for the season), sneak + right-click (move it: `Home.placed`, shared by the room) or sneak + punch (yours to keep; they put up another). Lights (`string`): one level all round, on whole blocks, models one and three blocks long. **None of it is ever held against you.** `Decor` - your own pieces: paper with `bmdecor`, set down as a display and a box tagged `bm.hput`, kept with the world.
  - The rest of the trimmings (3.7s, `Trimmings`; tag `bm.htrim`): for each holiday something for the outside of the doors (it swings with them: `Decor.door`), the ceiling, a wall and the floor. `Decor.ALL` is every piece there is, theirs and yours; `Decor.clear`: a bit of wall's free only if it's air (a sign's a block) and no frame or painting touches it. Where you've put one: `Home.spots`. **Two may share a room: whatever's done to its decorations is done for all of `Holidays.sharing(l)`**, or a roommate puts it straight back. Check: `homelife_check.js trim`.
  - Nobody at home can be hurt (`Touch`, tag `bm.rmpet`). What they throw out is gone at once, and only ever their own marked paper. A snack in an animal's mouth is `Props.mouth` (worn on the head bone, like a costume; `r` turns it).
  - 3.7r (`nights.txt`: `pf.*`, `gh.*`, `tk.*`; `python3 homelife_check.py nights`): `Nights` - pillow fights (at sleepovers) and ghost stories (stormy nights, round a candle; one of them can't sleep after), both a `RoomLife.Party`. `Tricks` - treats, belly rubs and tricks for the pets (`HEEDS`: how often each does as it's asked); gestures `roll`, `belly`, `dead` in `Anim`. A new pet follower needs `tk.do` and `tk.no`; anybody else `tk.ask`, `tk.good`, `tk.not`.
  - **Nothing can be summoned from inside a command** (it's there only once the command's over, so `Props.spawn` finds nothing): in anything `/bmcompanion` does, make it with `Duo.later(1, ...)`.
- 3.7x: **a part's pose is read from the part itself** (client `Anim.raw`, `DisplayStateAccess`), never kept from when it was last drawn: that was the one-frame flashing in every animation. `BM_CJAVA="-Dbmcompanion.watch=true"` logs any part that jumps or is drawn nowhere ("WATCH"; a hidden wing or
  pool says BAD, and that's all right). An arm is turned by `SitPose.turn` (by way of out in front), never the shortest turn, which spins. Ballet is `sits/ballet/-` (Emma, Ava; `/bmcompanion athome ballet`), by the one clock, so two of them are in step.
  - `Holidays.one` - whether two rooms are the same room (asked both ways); `Holidays.leaving` when a frame's name goes. Birthdays: `season(l)` "birthday" for `MONTH` (8 of the world's days, one moon), before the calendar's; `/bmcompanion town bday`. A holiday's pieces: `Decor` static block, `homelife_art` (`LIGHTS`, `models`, `FLAT`), `Holidays.page`.
  - What hangs on a door is put there by the client too (`DoorPieces`; `door` and `front` in its custom_data). `Trimmings.open`: nothing stood in front of a wall piece.
  - `Latch` - fence gates opened and shut by whoever's at home; what's beyond a gate or a door, if it's shut in and nobody's, is somewhere to stroll (not part of the room); `Home.shutIn` switches it off (code 99824; 99823 is the birthday theme, and that's the end of that block).
  - A resident's rank and regalia are its owner's (`Rooms.lord`, `Rooms.stand`): its stand hasn't the tag `bm.ffa`, so anything of the pack's that looks for one finds nothing. No auras at home (the owner).
  - `Modes` sees those at home too, if you can see each other. Crumbs: 40 at most, half a day at the longest.
  - In a check: a room of an old check's keeps its follower ("Emma has a room already" on the hotbar). `clear` throws away shoes you've taken: they count as out for a day.
- [feet] 3.7x: sneak + right-click with a pair: put on (`Footwear.puton`); plain right-click: washed. Their own shoes can be taken too, never the last pair. Six places to a rack: 3 to 5 are on top of the shelf. **They go to bed in socks or barefoot** (`RoomShoes.bed`; `Footwear.asleep` for the ones with no rack). `Footwear.fresh` dresses both bodies' feet as one's changed for the other (`Handover`).
  Old socks stay where they're dropped till they're carried off. `casual_art.pocket`: how big a shoe is in your hand.
- [feet] 3.7y: a pair that's handed over is one thing from start to end (`Footwear.hands`, every tick; task `ft:hand`): what it has on comes off and stands beside it (`Barefoot.aside`), its socks if they're for the other kind, yours go on, and the old pair's carried to the rack (`Rack.place`). `SPARE`: a pair that's in somebody's hands isn't on the rack too.
  Socks on the floor are `Barefoot.Litter`: they outlast the shoes going on and off. A pair can be put back by a click on the rack (`Rack.back`). A click the mod answers must be SUCCESS on the client: FAIL there, and the server never hears of it.
- 3.7y: a new body has its regalia (`Regalia.now`) and shoes on before it's seen (`Handover`, `Rooms.in`). To check a swap: read every `item_model` round it, tick by tick, by rcon.
- 3.7z: **a room can be decorated for more than one thing** (`Holidays.own`: what one wants up; `seasons`: everybody's in there; `up`: what's been put up). The first has the plain slots; each other one's corner piece is in `MORE` and its trimmings are `hang:birthday` and so on. Lights take turns along the wall. A theme is each roommate's own.
  - `Bedroll` - two carpets at a sleepover: pictures, never blocks (`/bmcompanion athome bedroll`). `Unwell` - sneezes, coughs, yawns, snores: with a cold (`RoomDays.sick`) each comes sooner than the last. `Care` "stretch": morning, evening, and after lounging.
  - `Headroom.panel` (in `HeadroomMixin`) - the game takes every trapdoor for a gap: a wall of open ones was "the way through". A step across a panel isn't one.
  - Client `Anim`: a pet's sit is only bent as far as the pack hasn't sat it already (Bender's legs went right round).
  - `athome deck` puts the decorations up now. In a check, `setblock` needs its chunk loaded: go there first and wait.
- [feet] `Laundry` (3.7z) - a composter in the room is the laundry basket (`RoomShoes.data.basket`; pictures in it; an empty hand takes the top pair out), and there's a wash day at the cauldron; a loom is the sock drawer (sneak: a loom as ever), with "shoes off, please" on the same page and on the frame's (codes 99851-99899). Right-click with clean socks: put on, right there, day or night (3.8b, `Footwear.wear`; worn ones are washed, unless you sneak; if it can't, it says why and you keep them). What you ask for goes before anything (`Day.asked`).
  A guest who stays the night takes its shoes off by its bed (`RoomShoes.nightOff`).
- 3.8a (`screen.txt`: `gl.*`; `python3 homelife_check.py screen`): `Eyewear` - glasses and sunglasses, worn at home and out (codes 99900-99929; kept in `bmcompanion_eyewear.json`). `eyewear_art.py` draws them and writes `eyes.json`: where every head's eyes are, so a pair fits any size. A new follower's head needs a line in it (it's read off `trance_art`).
  - `deep_trance_art.py` - Emma, Ava, Celi and Queen Pearl's own faces for the Pocket Watch permanent trance (run after `trance_art`).
  - `Care.holds(..., true)`: sat on a step with a cup, a bite or a book in its hands (`SitPose.seated`), never the pack's seat with a thing hung in the air.
- `Arms` (3.8c) - Celi, Leo, Democratus, Tulvir, the Chef, the Lightbringer and the Sovereign put their weapons by at home: an empty shelf, hung on a wall (`hangs`), or leant on one. A picture, so there's nothing to take; what's behind it gone, or its owner, and so is it. `/bmcompanion town arms`. A new weapon: a line in `KINDS`, measured off its model.
  The hand's empty by the model `hung_up` (never a `relax_` one: `HomeWear` turns those back into Leo's trident). Apophiss's mace is the end of his tail. `-Dbmcompanion.hang=true`: everybody hangs theirs.
- 3.8d: **anything worn on a bone** (glasses, hats, a snack in a mouth) sets `Prop.bone` and is summoned with `Props.WORN` (`teleport_duration:2`); `Props.worn` puts it there, turned with it, in `Glue.beforeSend`. Put there any later, or facing its own way, it jitters. The broom's place is `SitPose.broom` (both hands go to it, never it to the hands).
  `RoomLife.browse` - reading at a bookshelf (chiseled ones with books first). Flowers are given with a plain right-click; one gift a day, or 24000 ticks if the clock's stopped.
- 3.8e: looks that are a TAG on the player (`bm.emkw_o`, `bm.pxo_*`), not a score, are copied to a resident's stand by `Rooms.looksOf`. A decoration theme you choose goes up within seven seconds, whoever's asleep or busy (`Holidays.theme`).
- 3.8f: Thanksgiving, the season `thanks` (Nov 10 to the Sunday after the fourth Thursday; theme code 99825; `/bmcompanion town thanks`). A new holiday: `LIGHTS` (at the END) and models in `homelife_art`, `Decor`'s pieces, `Holidays.season/page/name/press/deck/piece`, a code in `Rooms.action`, `Town.THINGS`, `Footwear.SEASON`.
- 3.8g: **any number of rooms each** (`Rooms`: "Emma's Room 2"; `Room.no`, `data.at`, `data.main`). It lives in ONE at a time (`Rooms.here(l)`); every loaded room has its `Live`, but only that one has a host, so the rest read as rooms whose follower's out. `places` picks it (nearest you; or the main room, till you call from another's frame), `move` walks it over (the same body, handed from one `Live` to the other) or puts it there.
  Each room past the first has a `Home` of its own (`owner|key|2`). Two frames in one room (`part`, `within`: `Holidays.one`) are the lower number's room till there's a wall. Next door to each other: 15 s in the other first, and a minute between moves. The day's call-in counts once (`called`).
  A body's made with `#me bm.pid` set to its stand's: the pack dresses "#me" (the Gem of Creativity's art skin; off is the tag `bm.cgplain`).
- 3.8h: `RoomLife.music` - nobody puts a record on with one playing within 64 blocks. Casual wear (Leo, Celi, Ava, the Keeper) is dynamic, on or off on the frame's page (code 99827, `Rooms.wear`). "Gifts: off" (`bm.nogift_*`) holds at home (`Rooms.giftless`; stands always carry the tags).
- [feet] 3.8h: the Keeper's feet are her casual wear at home, and a beach's; nowhere else. She has socks and shoes (`shoes_art._keeper`): she's `Barefoot.goes`, never `wearer`; she has no pair of her own ("" is none), and shoes change on the spot (`Footwear.quick`).
- 3.8i: `RoomShoes.isRack` blocks followers from putting belongings, hobby keepsakes, jukebox discs, or shelf items into shelves designated as shoe racks (`Rooms`, `Hobbies`, `RoomLife`). Casual wear (`HomeWear.out` / `Rooms.wearOut`, code `99828`) can stay on when Leo, Celi, or Ava are summoned out (`Handover`, `Arrivals`, `Footwear`). `RoomLife.petLike` excludes pets/animals/gems/Glitch from coffee, tea, brewing, books, and card games (`RoomLife`, `Brew`, `Week`, `Town`, `Welcome`) and lets them participate in pillow fights without tossing pillows (`Nights`). `Tidy` adds dusting furniture and cleaning windows (`Care` `"wipe"`, `/bmcompanion town dust`, `cleanwin`). `Accessories` (codes `100000-100199`, `Ui`, `QuietTriggerMixin`, `accessories_art.py` in `gen_rp.py`, `accessories.txt`, `bmcompanion_accessories.json`) is a 2-level hub (housing Socks, Glasses, and 8 decorative categories with dedicated category sub-pages) that equips/removes accessories & glasses directly on click (while keeping shoes/socks pickable/handable), uses real follower mini-doll models (`bm:doll_*` / `bm:emma3d`) for Shoulder Buddies, measures core spine-axis torso bounds (ignoring wings/capes/skirts), and hands off worn displays cleanly via `Handover` with zero summon/dismiss flash.
- [feet] 3.8i: `FootSteps`, `FootSpa` (gated by `!RoomShoes.disabled()` and stripped whole by `bombs_away.py`): tactile bare sole states (sandy/muddy/wet/toe bandage) & temporary 5-toe footprints, carpet tracking banter, doormat wipe; heated/cold/scented cauldron foot baths + towel drying, pier-dangling, campfire barefoot warming, Spa Night paired pedicures; vanilla dye polish + two-tone + French tips/glow/glitter finishes + 7 barefoot jewelry styles + anklet chimes; expanded toe-splay/startled wiggles (`ToesMixin`), surface reactions, sock-sliding, feather tickle, warm honey foot cream, sleepover cold toes, open-air meadow/cherry/lush barefoot rest, stirrup lounge socks & strappy lace-up sandals, ottomans, heated floor mats, post-adventure sore feet, messy kick-offs, stubbed toe bandage, surface-aware barefoot audio & long-nail clicks (`Flops`), beach footprint keepsakes, flip-flop/slipper lounging dangle, and bedtime shoe & sock removal animations (`RoomShoes.bed`).
- 4.1c-4.1e: **Bond 30 & Framed Portraits** (`Roster`, `Bonds`, `Hearts`, `Match`): max bond extended `0-30` (Lv 6 Kindred keepsake, Lv 12 Devoted combat synergy, Lv 18 Soulbound vanilla-safe `minecraft:painting` framed self-portrait `bm:portrait_<key>` from `bmcompanion:gui/heads/<key>`, Lv 24 Legendary daily Second Wind, Lv 30 Eternal Matching cosmetic — grandfathered on load via `m.kindred -> m.cosmetic`). **Dynamic biome cosmetics** (`Accessories.biomeWear`, `Eyewear`): in Dynamic mode (`FM_SMART`), temporarily equips biome-matched wear (Beach/Desert, Mesa/Badlands, Dappled Forest `dappled_forest`, Snowy, Cherry/Flower/Meadow, Forest/Taiga/Jungle, Dark Forest/Swamp/Pale Garden, Caves) suppressing crowns/conflicting slots and restoring on exit; rain boots gated on `Moments.exposedToRain`. **Room life & visitors**: `RoomManager` remote directory item (Rat Pack pocketable); `Boats` follower boarding & escort boats; `Tidy` persists `broomPos` in `Rooms.Home` for every non-pet room, adds clickable floor clutter (`bm.clutter`: instant clean for crumbs/feathers/paper, pickup/return for books/cups) and mini-pile stacking; visitors blocked from writing to another follower's storage containers (`Rooms`, `Welcome`), while friendly visitors to an away resident's room can leave a wrapped gift box (`bm:home_present_0/1/2`) opened on return; `Town.near` raised to `160` blocks + zero-lag `Rooms.inviteRemote` drop-by visits from unloaded rooms at any distance in the same dimension. **Visuals, UI & TPS**: [skirts] Emma opted out of the 3-piece detached `Seat.place` skirt split (keeps unified `em_body` at all times; jump/spin gestures excluded from `Seat.keeps`); [feet] `Barefoot.handGlue` attaches held socks/shoes to hand/forearm bones via client `bmwear` for zero-lag 60 FPS sync, `shoes_art.py` scales held/GUI shoe & sock icons (`1.65x`), clean handed shoes (`mud == 0`) equip on regular or shift right-click with `Footwear.HANDED_OVERRIDE` in Dynamic mode; `Geom.shape` strips `relax_`/`casual_`/`waist_` prefixes and `Accessories.hub` uses `liveTarget(l)` so home & field accessory menus match identically; `HomeWear` coat pickups carry 3D `ITEM_MODEL` and re-hang on bare armor stands, and `Life` captures field wear/footwear on all dismiss paths; `Anim` keeps umbrella/lantern carry poses across non-workout gestures and clamps Bender `quad` sit-to-lay front/back legs; `ParticleHushMixin` checks follower particle toggles (`bm.fnop`/`bm.fnopp`/`bm.fnp_<key>`) before `Life.speaking`; `Idle`/`Rooms` share full bed occupancy checks (`Life.STATES` + `Rooms.LIVE`); `Ties.name`/`Rooms.with` shorten `"The Gem of Creativity"` to `"Gem"` in chatter; `Orphans.sweepLimbs` discards stray/duplicate follower `ItemDisplay` limbs after 6s; `Accessories`/`Eyewear` throttled to 2Hz with 20-tick biome caches and `Life.crew` cached 10 ticks.
- 4.1f: **Straw hat art, fit & Regalia override** (`accessories_art.py`, `Accessories`, `Regalia`): `hat_sun_hat` now uses a dedicated 64×64 hand-woven braided straw & stitched sky-blue grosgrain ribbon texture (`bm:block/acc_straw_hat`) with a rounded octagonal brim and fuller crown; `Accessories.put` seats biped hats snugly onto the brow/hairline (`hat_sun_hat` `1.20x`, `-14%` hy; other hats `1.14x`, `-10%` hy; flat-headed quadrupeds/fish/birds kept safe at `-3%`); `Regalia.pieceSuppressed` now matches actual `bm.chq_head` / `bm.chq_body` tags (not just `crown`/`cape`), immediately sweeps suppressed pieces on `Regalia.now(f)` (triggered by `Accessories.tick` on dynamic hat swaps too), and keeps combat strike calls from respawning suppressed headpieces. **Beach casual wear & Leo helmet override** (`HomeWear`, `Footwear`, `Holidays`): non-snowy beach biomes count as casual in Dynamic mode (`FM_SMART`) for Leo, Celi, and Ava (`avaBeachCasual` cached 10 ticks); wearing any visible hat (`Accessories.wearingHat` or non-mask `Holidays.wearingHat`) overrides Leo's helmet with `relax_le_head*` even while armored. **Cold/rain sneezing & warm-biome sunglasses** (`Unwell`, `Eyewear`): outdoors cold biomes (`skyLight >= 8` or freezing) and exposed rain/thunder (`Moments.exposedToRain`) noticeably increase sneezing & coughing except for cold-lovers (`"like".equals(taste.cold())`, e.g. Celi); in Dynamic mode on sunny warm biomes, manually equipped `"sun_*"` pairs stay on, while auto-picked sunglasses let Emma choose Heart Sunglasses (`sun_heart`) or regular Black Sunglasses (`sun_black`) and give tasteful daily variety (`sun_white`, `sun_aviator`, `sun_pixel`) across followers.
- 4.1g: **Holiday decor persistence** (`Rooms`, `Holidays`, `Trimmings`): room tracking radius raised from 48 to 96 blocks (unload hysteresis 112 blocks; host spawns within 64 / despawns beyond 72), `Holidays`/`Trimmings` no longer require `l.host != null` (using `Rooms.level`), and `Holidays.ensureRoom` populates decor on first scan to eliminate vanishing and pop-in. **[feet] Sock washing & handheld shoe/sock models** (`Care`, `Barefoot`, `Footwear`, `shoes_art.py`, `Rack`): `Care.thing` now applies `o.leftScale` (`0.88f` socks / `0.72f` shoes during cauldron wash instead of `0.26f`), `Footwear.hands` glues carried socks/shoes directly to the right forearm/hand bone via `Barefoot.glueHand` (`bmwear`), handheld `shoes_art.py` transforms fix F5 wrist-sinking (`thirdperson_*` `translation:[0,2.2,1.6]`) and 1st-person floating (`firstperson_*` `translation:[0.5,1.1-1.4,0.5]`, scale `0.85/0.95`), and `Rack.back` caps shoe-rack bond gain to once per in-game day per follower. **Emma humming & greeting gating** (`Hums`, `Bubbles`, `ClientLife`, `Life`, `Hearts`, `Chatter`, `Touch`, `Duo`, `Store`, `life.py`): Emma only hums on explicit `♪` hum lines (never over chatter), spawns pitch-colored `ParticleTypes.NOTE` particles above her head per note, blocks her own idle/react chatter while humming (`Life.S.hummingUntil`), and stops mid-tune via `humstop` packet on player interaction, follower talk/duo, combat, hurt, or sleep; `Store.parse` + `life.py` gate Emma's `fid1` jump-and-wave fidget to `bm.emgreet` (triggered on reunions/first-seen-in-a-while, keeping random idle fidgets to `fid0`). **Physical broom chores & spot persistence** (`Tidy`, `Holidays`, `Rooms`, `RoomLife`): fixed `Holidays.taken` self-collision overwriting player-placed `broomPos` (now persists `broomYaw` too), and upgraded `Tidy.doing` to a 4-phase physical walking loop (walk to broom → grab → walk to cleaning spot → sweep → walk broom back and park).
- [feet] 4.1h: **Barefoot progression removed; home footwear lock & 5–10 min hold** (`RoomShoes`, `Footwear`, `PolishMenu`, `Care`, `Town`, `Laundry`, `Accessories`, `Rooms`, `Barefoot`): removed all day-based barefoot progression (`BOLD`/`OWN`/`used`/`bold`/`peak`, `/bmcompanion town bold`, and the `Care.choose` lotion frequency boost); all polishes (base, vivid, pastel, two-tone), finishes, and anklets/jewelry are unlocked and chosen at random from day 1 (including Spa Night and `PolishMenu`). Added per-follower **Home footwear: Locked / Unlocked** toggle (`Rooms` frame page `FOOT_LOCK_CODE = 100301` and `Accessories -> Footwear & Socks` / `Laundry` `LOCK_CODE = 100302`, plus direct `Choose Shoes` picker `SHOES_CODE = 100310`) that locks shoes/socks/barefoot at home while still allowing bedtime shoe/sock removal (restoring locked daytime footwear after waking) and letting dynamic field outfits override outdoors. When unlocked, any player footwear/sock/barefoot choice at home holds for 5–10 minutes (`6000 + rnd(6000)` ticks) before autonomous home changes resume (bedtime removal still allowed).
- 4.4 (after Gemini's 3.8i-4.3o; what of its art had no source here is `gemini43.py` + `vendor/gemini43.zip`, **run after `shoes_art.py` / `pajama_art.py` whenever either's run on its own**: they clear away what it put in):
  - `matpaint.py` - materials (wicker, wool, wood, brass...) for props, trimmings and accessories; use it instead of flat colors. `accessories_art.py` and `homelife_art.py` draw with it.
  - `/bmcompanion switch elites|bloodmoons|luckynights|invasions|dreadnights|darkauctions|eruptions|voidstorms|hardmode` (`body/Switches`, `phase303.py`, `#sw_*` on `bm.cfg`: 1 is off).
  - `March` - places on the road by size (`wide`), steered to directly. `Moments` - one lantern to three followers, never those who glow, in a hand that's free, measured off the arm. `Carried` (client) - flying with Emma, no mount to be seen.
  - `Accessories`: `together` (what can't be worn with what), and "What changes by itself" (each kind locked by itself). A field shoe never asks for a rack (4.2b did: Queen Pearl never changed). `trek_` boots for the Nether, the End and deep down.
  - `Pajamas` + `pajama_art.py`: SERIOUS has none (Tullius too; Leo's are plain olive, no cap). Trousers go over the legs; a shirt has a seat under it, and each half of a limb runs on into the next, or there are gaps. **Hats, helmets, hoods and crowns come off for bed, pajamas or none, and are set down
    (`HATS`; a thing's own model is `suit_<...>`), all but Cecil's.** `/bmcompanion town pajamas`: everybody's on, or off.
  - **`Orphans.sweepLimbs` only takes a part if there's nobody by it could belong to.** It took Apophiss's mace every six seconds (it's too far down his tail to be one of `Bodies`' parts), the pack built him again, and he blinked; and the limbs of anybody met in the world.
  - Ashur has no shoes (`Barefoot.barefooter`): bare feet everywhere, or what you've chosen (`footLockState`, always "locked" for her). Her old foot is taken for a shoe by `shoes_art._load`, so she gets everything the others have.
  - `Seat.fold` / `Seat.wings` - a pack pose changed as it's written, before it's sent: a gown folds flat instead of shrinking away as they sit; Emma's wings are swept back at home. Turn a shape once: keep what it was left with (`SWEPT`).
- 4.4b: `Dresser` (codes 100320-100379, through `Rooms.action`) - ONE wardrobe for everything a follower wears; the pack's `p119/plain/<who>` opens it too (`CallFunctionMixin`), if that follower has a room. New things to wear go in it, never as another button on the frame's page (room switches: `Dresser.options`).
  - `Outfits` + `fits_art.py` - a season's outfit (`fit_<sp|su|au|wi|ho>_<part>`, shorts `fitl_` over the leg) for Emma, Celi (no winter), Ava and Queen Pearl; `data.outfit`: "" by biome, `cal` the real calendar, `rnd` anything at home, `own`, or locked. Spring and summer: always open toes. At home in casual clothes: shoes off (`Outfits.lounging`),
    bare feet nearly always for Emma, Ava and Pearl (`sea`). Accessories measure from the plain body (`Geom.shape` drops `fit_xx_`). A new one has to be as detailed as Emma's own dress (the owner): its own woven cloth, embroidery and hem, painted in `paint`.
  - 4.4c: `ne en hl he` (Nether, End, Hollow Throne, a heist), Leo's too: hidden till that follower's been there with you (`Outfits.find`, `data.found`); never mention one that isn't found. Automatic modes put it on there. Leo's are his legs as well.
  - `Front` (codes 100380-100389) - the pick-block key on a follower: its front page, six buttons at most, the same for all. A follower's things go behind one of those, not beside them.
  - Emma's Flower Top and Cozy Sweater (`emma_casual_art.py`) are also outfits she changes into by herself once they're found (`ft`, `cs`; `Outfits.casuals`). How often (the owner): Emma, Ava and Pearl's regular shoes come first, open toes second (`Footwear.rawWeatherKind`, `Outfits.pick`: move both together); on a beach, open toes. Celi: boots, but where it's hot. The sweater: closed shoes, mostly.
  - 4.5: `Outside` (`outside.txt`: `ot.*`, `python3 homelife_check.py outside`) - by day, up to four of those at home walk out to a flat open bit of ground within 24 blocks: catch, Frisbee, jump rope, a book, a nap, the clouds; puddles in the rain (one in three has a cold the next day: `Home.wetDay`). Task `ac:outside`; `Home.inside` is "Play outside: Off".
    `/bmcompanion town outside|catch|frisbee|jumprope|outread|outnap|clouds|puddles`. In a check: never in spectator (rooms stop), and stand within about 14 blocks. Outfit `cv` (Caving) is found down a cave, as the Nether's is in the Nether; `Outfits.high`: above y 140 it's winter.
    **What `st.sat` says is only so till `st.satEnds`**: it isn't cleared as they get up, and a walk that asked for it alone was called off for good.
    Emma's arms hang well out from her: every sleeve of hers has to have `fits_art.shoulder` (the others', `ball`), and is looked at in the pose with her hands in front. After `pajama_art.py` or `fits_art.py` on its own: `fits_art.py`, then `emma_casual_art.py`.
  - `Looks` + `mod/looks_data.py` (codes 100500-100599) - the pack's looks, off its own pages: costumes with the outfits, colors behind them (they only show on the Everyday outfit, and it says so), auras under Accessories. `plainwords.py`: how a menu is worded - "Thing: State", what it does, "Click to ...".
  - `Auto` - what changes by itself, ONE page twice over (everyone's; a follower's exceptions). **Accessories are all off till they're turned on (the owner)**, clothes and shoes by "Change clothes while traveling" (off too). Anything new that comes and goes by itself is a line in `KINDS` and asks `Auto.off(st, kind)` (or `Rooms.keeps`): never a switch of its own on another page. Snug hats (`Accessories.hair`) are fitted to the hair, not the skull.
  - `Tunes` + `tunes.txt` - public-domain tunes, written out with their chords and shared out between whoever plays (`tunes_check.py`). Game tunes nobody could vouch for are out of `GemSongs`' pools, still in `Chiptune`: right notes from a MIDI would bring them back.
- 5.0: `body/Ufos` + `ufo_art.py` - every ship in the sky. The pack sends a saucer (`p32/spawn/saucer`: a phantom, `bm.vsauc`) and it's made a scout, a warship or (one invasion night in four) the mothership there; hulls `bm:ufo_<vs|vw|vm|vb|vo>_<hive|void|ember>`. Donadians (`ds`, `dc`; `tide|sun|rose`) are displays alone, tag `bm.ufotmp`, never saved, about each ally
  mothership (`bm.xholo`). A raid (`bm.ufraid`): see the Vorn off and it beams down shards, or a skiff part. Whatever's shot down is a `Wreck`. `/bmcompanion ship scout|warship|mothership|donadian|cruiser|distress|crash`; a raid wants a real invasion night (`time set 14000`, `bm:admin/invasion_now`).
  `alien_art.py` - the Vorn's and the Donadians' own skins (64 px; painted by where a thing is on the body). `Outfits.kingdom` - inside the Underwater Kingdom's dome: Leo, Emma, Ava and Pearl (in her regal gown, "re") wear their own. `Latch.stays` - Do Not Disturb keeps it in its room.
- 5.1: the Bond 100 heirlooms: `Bond100` is what each one is (name, picture, words), `Heirlooms` what it does. Paper with a face (`heirloom_art.py`: **the pack's icons are 16 px, dot by dot, five tones to a color with a tinted outline; new ones too**), so nothing vanilla happens; what one puts down is in `Data.placed` and drops nothing (`HeirloomDropsMixin`). Kept in `bmcompanion_heirlooms.json`.
  `/bmcompanion heirloom give <who>|all`. In a check, `sync.sh` copies the mixin list: compiling with `-x processResources` doesn't.
- 5.2: `fits2_art.py` (after `fits_art.py`, `emma_casual_art.py`; run it again after either's run alone) - outfits `lu bl do vo dr hy ws hw sc ar ex st pi`, Cecil's robes (**his hood's always up**, hats go over it), `ro qu pd` (Cecil and Democratus, Emma, Democratus: found in the kingdom). `Outfits.land` which place, `night` a special night (over everything, a lock too;
  "Special nights" in `Auto` stops it), `aboard`, `been` what's unlocked for everybody at once, `also` the odds in the Nether and the End. All of it wants a room (`Rooms.hasHome`). A new one: `NEW`, `PAL`, `cloths`, `CUT`, `extras`; `Outfits.FOUND` and `NAME`, both lists in `Dresser` (append; codes run out at 100362), and lines: `fits.txt` (`fx.*`), `fit_talks.txt`, both `Fits`.
  A Cecil part's own textures are `c_` keys: `f` is his face, and it's cloth in ours. **Queen Pearl is Ava's SISTER, Emma's aunt.**
- 5.3: `Pastimes` - twenty-five more things to do outside (`KINDS`: how many, when, where, who starts it; `run`, one method each; `pastimes.txt` `og.*`; models `outside_art.py`, painted by `homelife_art`: a foot at y 8, pointing to -z). `Outside` takes them out and brings them home, evenings too (nothing spawns round them then: `Outside.still`, `Hush`). `/bmcompanion town <kind>`.
  More outfits: `mu` (mushroom islands), `at` (worn for games, `Outside.sport`; `Outfits.FREE`: everybody has it), `co` (savanna; its sunglasses are `Eyewear`'s), Leo's four seasons, `kw` (Emma, one stormy day in seven, never in the wardrobe). `Dresser`: an outfit past the 32nd has its button at 100640 on. The Keeper's compass (and the Rat King's coin) wants any fifty met (`p253/all_met`).
  In a check, a follower's `p??/try_summon` run by hand makes a SECOND one if it's out already: every real way in asks first.
- 5.4: holiday outfits `xm ea tg va ha` (`Holidays.outfit`: the day itself, by the real calendar, over everything but a lock and a special night; free from the start). `ha` is makeup too: `fits2_art.MAKEUP`, `makeup` recolors a skin and its eyes, face by face. `HATS` may be a function for each (`each`). `Baking` (a `RoomLife.Party` "bake": wants a furnace, smoker or campfire in the room;
  `/bmcompanion town bakecake|bakecookies`), `Villainy` (task `ac:evil`, for `Temper.EVIL`; `athome evil` goes through them in turn). Words: `bake.txt`, `evil.txt`.
  Also in 5.4: `Smudge` + `paint.txt` - easels (`PAINTERS`; outside as pastime `easel`, at home where there's no banner), stains worn on the body and cheeks (`homelife_art.stains`; kept by owner and follower, washed at the water cauldron), `Baking.share` / `saved` (some to a neighbor, some kept for you). `/bmcompanion town easel|paint|paintmess|flourmess|giveround`.
  A foot lock holds out of doors too (`Footwear.wantField`). `FootSpa.whims`: a pond, puddles, a warm spring, a fire, a lush cave are reasons to take shoes off (odds by follower; `-Dbmcompanion.whim=true`: every time). The Halloween makeup follows whatever's on the feet (`fit_ha_<kind>_..`), and zombie Emma's bare one is `Barefoot.lone`.
- 5.5: `Buddies` - the Gem of Creativity at play with its fighting Buddies (tag, ball, dance, parade, show, peekaboo); their poses are `buddies.json` (`mod/buddies_data.py`, run by package.py; copy it to the dev server's resources by hand). `/bmcompanion town buddies|buddiesball|...`.
  `retro_art.py` (joined into fits2_art's tables) - retro outfits `rt rp gz g4`, all found at once by whoever's out with you and the Glitch. `g4` is every part of theirs, feet and faces too, recolored in four greens. **Emma's bow stays on in every outfit** (`fits2_art.hats` puts it on the hat).
  **The owner's lore is in their Claude Docs: "The Ethereal Gem - Complete Timeline, Story and Character Lore" (artifact QgKfnEX567MY1a5hPUuLyR).** Read it there (it's the newest; the Lore Bible is merged into it) before writing anybody's history. Never edit it.
- 5.6: **six followers in one file, `fol6.py`** (SPEC6 the registry row, ME the kit and words, `make(w)` their phase; phase304-309 are one line each): Emerson, Axel, the GameBoy, Aristocratus, Axiom, Patch. A new one of that sort: a rig (`gents_art.build`, or a `fol5_kit.Rig`), a row in each, `fol5flag`, an icon in ICON,
  an adapter in `fol6.art`, `phase299.ROSTER`, `life_lines.char`, `life_styles`, `fidget`, `phase297`, lines in every file of `bmcompanion/` (keys as omega's), the maps in `life/` (Bedroll, RoomLife.BENT, Town.LARKS/BORN, Touch, Speech, Band, Bond100 + `heirloom_art`, Hearts.MENUS...), `match_art`, `dex.txt`, `heads.py`. The Gem of Chaos's wheel slot is 90 now (`p301/move`).
  Button codes: look at BUTTON_CODES.md first; phase260 takes eleven more for each follower on its own.
  - **`atlas_fit.py` (package.py runs it as the jar's made): the pack had outgrown the game's texture sheet (16384 across), and then NOTHING has a texture.** Twins go once, and half the families go to the item sheet (`textures/item/b/`). `python3 atlas_fit.py` says how full they are: keep both under 80%. The dev client gets its pack from the jar's zip, so package before looking; if it once failed,
    the client has dropped the pack from `mod/run_client/options.txt` (`resourcePacks:["vanilla","bmcompanion:blackmarket"]`).
  - `Newcomers` - who turns up at home, and why (and Patch's mending). `Axiom` (codes 100390-100399; `bmcompanion_axiom.json`) - ores, riding, digging, the bin. The men's shoes: `men_shoes_art.py`. A king's cloak has a hinge (`train`), and his skirts go with his legs, so that he sits.
  - `FootSpa.roams` - barefoot for a walk, or in the snow to see how long (`sh.walk`, `sh.cold...`, `sh.dare`). The blocks worn on heads at Halloween are gone (the owner: clunky). Men's eyes are `gents_art.man_eye`: plain, no lashes, no sparkle (the owner).
- 5.7: **new menus are `ui/Page`** (the owner: "Is it still necessary to check free buttons if the mod took over menus?" no): say what each button says and does, and show it. No codes, nothing in BUTTON_CODES.md, no routers. Old menus move over when they're being worked on anyway.
  - `net.blackmarket.venues` - town venues (cafe, shop, stage...: a renamed thing in an item frame, matched by whole words), a patch mod of its own till now; kept in `bm_venues.json` as it was. `life/Townsfolk` is how it asks for the followers: only somebody who's really there ever says anything. `life/Museum` - a frame named "Museum": Fishy sets up by it, and every block of glass within 8 is a case.
  - `cabinet_data.py` - Fishy's wings, ten of them (`NEWER`: the four without a power). A new one goes on the END. `mod/cabinet_json.py` gives them to the mod.
  - `open_art.py` (gen_rp, after `fits2_art`) - sandals, lace-ups and flip-flops for every outfit of every woman's: `fit_<s>_<sandal|lace|flip>_<leg>`; `Footwear.fitToes` picks (a different day, a different pair). `FootSpa.far` - shoes off in the Nether and the End.
  - Axiom is about three blocks tall now (`fol6.BIG`), with a companion size (`bm.xjcs`).
- 5.8: **Allie Avenger** (`allie_art.py`, phase310; met by whoever sets up an open-air venue: `Newcomers.hero`) and **Steve** (`steve_art.py`, phase311, `life/Steve`: "Where's Steve?" in chat; his bag, armor, skins, fishing, mining; `bmcompanion_steve.json`). Both are rows in `fol6.py`. Their lines, and the six before them: `mod/design/lines/<who>.txt`, put in with `merge.py <who>`
  (never edit theirs in `data/bmcompanion`, or the next merge takes it back out). A new woman's feet: `shoes_art` (SHOES, HIP, PAIRS, LEGS and the lists with 'al' in them), `Barefoot.FEMALE_SHOES`, `Footwear.LEG_OF`, a Rig in `SitPose` (men too: the rack asks for one).
  - `open_art.closed` - each outfit's own closed shoes, theirs recolored (`fit_<s>_<leg>`): what's on a foot always goes with the outfit (the owner). `RoomShoes.SETS` / `toes` - polish by the toe: in shoes.txt a color that's a set is `name #first #-n`, 9 any five.
  - `Footwear.settled` - ten minutes in the same shoes, unless the place, the weather or the outfit's different: anything that has them change of their own accord asks it. The wheel has a third bank (`phase179.WMENU4`, 71 to 90). No pajamas for Capshun or the Gem of Creativity (the owner).
  - Baking's at a crafting table (or the top of the oven), each in a spot of its own (`Baking.counter`, `spots`): never put furniture of ours down for something the player has a block for (the owner).
  - `Footwear.OWN`, `SORT` - whose socks are whose. In the fall and the cold an outfit stays on till you've left (`Outfits.pick`). Celi can be talked into open toes (`FootSpa.talkedRound`).
- 5.9: `Vistas` + `vistas.txt` (`vs.*`: fire, lava, sea, peak, mount, cave, falls; the dev server logs `VISTA`) - what there is to be seen, by a fan of looks round you. `c.wild` is a liked block that's growing wild (`Haunts.wild`); `c.near` is for things somebody's put there. A new main follower needs both.
  **An outfit's shoe IS the shoe** (`Seat.put`, `Seat.wear`, `Outfits`): what's on a foot is swapped for the outfit's own of the same sort, and nothing may put it back to the plain one, or it flickers every tick. Barefoot moments ignore the ten minutes, both ways; nightcaps are for people only (`Accessories.NIGHTCAPS`).
- 6.0: `Mounts` - sneak + left-click gets you on KillerWatt, Apophiss (no saddle), Bones, the Kaiju, Axiom and King Omega (his shoulder), once sneak's let go; where you sit is `Mounts.seat` (`SeatMixin`, both sides, told by a modifier on SCALE). `Axiom` flies: ridden, keeping up with your elytra, or hanging in
  the air as a platform (an interaction named "bm.deck"), with two others aboard; legs are `jet_art.py`'s there, and ALL of how it moves is the client's `Stomp` (the pack only poses its blows). `Anim.PLANT`: moves that leave the feet where they are.
- 6.1: a cape swings BACK with a positive turn about x (Democratus's were all the wrong way). `Arms.relax`: an arm whose weapon's been put by hangs. A follower's hood and helmet are on whenever it's out with you. Steve's shiny is the owner's own skin file (`vendor/steve_shiny_owner.png`).
- 6.2: Democratus rebuilt from the owner's own drawing (`phase97_art`; same joints), Aristocratus given the family's face and a smaller head (`gents_art`: `headk`). `Pocket` + `shells_art.py`: the Gameboy's nine other shells (ours: no maker's marks, no names of real systems) and what it launches out of its screen (ours
  too: never anybody else's characters). "Armor sounds" on Follower Life (`Life.quietGear`: what the clock plays as a player wearing the pack's gear). Steve's, Axiom's and the Gameboy's own buttons are on their front page, their room's page and their item's menu (`Front.instead`).
  **Next: Vivienne Vault** (the owner's yes): steampunk, cutesy with a deadly side, an egomaniac; born poor, got money and power and can't stop. The Gold shard. Plum and brass, goggles, a parasol that opens into blades, a clockwork heart run on coins; one copper coin she won't spend. She thinks Emma's her rival; Emma thinks they're friends.
- 6.3: Axiom, all over again. `AxiomFight` (moves "ax_<move>", combos, eleven ores as `Piece`s, the Skyfire, the dive), `Axiom.steer` (hold jump: an aimed leap; jump in the air: fly; double-tap jump: dive, or grab what's near; left/right: roll; back: loop; left-click: a blow or a wind charge; F: Skyfire), `Grip` (walls and
  ceilings: only the ring of his legs goes round, the turret and you stay upright), `HeldMixin` (no ideas of its own while it's ridden, up, or mid-blow), client `Stomp` (ALL of how he moves: `act` is every pose; speeds are followed by springs, never read frame by frame, or his legs shake). The pack's own blows are kept off by their
  cooldowns. `axiom2_art.py`: rust (what he's in till he's been to the kingdom: `Axiom.each`), netherite's eyes, the drill (drawn in the "orbs" part's place), his medal. Entrances: `life_styles`. **A follower's sent home by dropping its host 500 blocks: whoever's riding it is set down first (`GoneHomeMixin`).**
  `Breath` (client) - the small life of the new ones, over whatever pose the pack has them in; `Quirks` - their idles (`/bmcompanion town quirks`). `Ensemble` - duos and trios for the new ones, in the mod: a line each. `GameFight` - the Gameboy's combos. `UnseenHostMixin`: a host is never drawn, ridden or not. A display's rider or passenger is measured from what's drawn (`Bubbles.top`).
  In a check: teleporting a rider gets them off (use `rotate`); a key press shorter than a tick isn't seen (hold it 0.09 s). What's next: `mod/design/next_6.4.md`.
- 6.4: **Mega Axiom** (`mega_art.py`: `qx_` twins of his parts; `Grip.mega` is a modifier on SCALE; an Ethereal Gem in him, tier 3). His moves there: barrage, wedge (`STUCK`), quake, devour (only the nearly dead, never a boss; bottles). `Mounts.punched`: his legs count for climbing on. The drill's key (B: `Axiom.drillKey`); looking down's enough. `AxiomFight.ram`: a sprint, ridden.
  Turrets reach the ground at half damage, and cool. He's the one follower who isn't afraid of a Warden. Snow, rain and trek boots for every outfit: `open_art.boots`. A shoe that's off is the pair that was on (`Barefoot.Pair`). A Vorn wreck blows up (`Ufos.wreck`, `blown`): for show, nothing's broken.
  In a check: the drill's setting is kept, so press its key once a run; the dev world's bedrock is right under the grass.
- 6.5: **Vivienne Vault** (key `vivi`, `vv_`; phase312, `vivi_art.py`, lines `mod/design/lines/vivi.txt`; met by carrying 64 gold: `Newcomers.money`; her moves `Heiress`; closed off by `fol5flag.VIVI`). `bonds6.py` - the pack's own duos and trios for the new ones (buffs, news, advancements, chatter); `Ensemble` has only the blow they strike together. A duo needs a line in each.
  - `Shadows` (Dread Shadows), `Hunters`, `OwnShadow` (nine essence, in the dark: the Shadow Tether) - hard mode only; `/bmcompanion switch hardmode|dreadshadows|hunters`, `/bmcompanion town shadow|hunt`. Words: `shadows.txt` (`ds.*`, `hu.*`; a new main follower needs them). Art and sounds: `shadow_art.py` (last in gen_rp; it takes everybody's shapes off the Dex's `dex.json`, so run it again after
    `package.py` has made a new follower's; a sound's only made if its file isn't there). **How they look is settled (the owner: "these here are peak"): one melted black skin (`dsk_<part>`), faintly see-through, no faces, two red eyes, drips and a pool.** The belly mouth (`dsh_gut*`, `OwnShadow.Belly`) is hidden but for one rare, charged attack. Faces, grins, tendrils and extra eyes were tried and taken out.
    `OwnShadow.Puppet` is a shape stood up and walked (yours, and any Dread Shadow of somebody who isn't here): anybody you've recruited, and any form (Ethereal, Wraithfire, Mega Axiom) it's seen one of yours stand still in. They never touch the Dread Sovereign; the Lightbringer's Ophanim keeps them off, and they shoot. Who isn't afraid: `Shadows.BRAVE`; what each does: `Shadows.others`.
  - Axiom: right-click is his rockets, held his turrets; N auto turrets; B goes through his tools (drill; at tier 3 the leveler and the pump); a boat on water, a submarine under it, out of it with a charged leap, torpedoes. Friends can ride (`Mounts.friend`): only his owner steers. `Axiom.further`: a ledge with more wall behind it isn't the top.
  - 6.5b: `shadow_music.py` - the Dread Shadows' battle music, written in code (the owner: it starts as one first SEES you, not when you're near); client `BattleMusic` plays it on the Music slider while the server says so once a second, and fades it after. The pump is HELD (right-click), slow, capped at 2,000, undone on his page, put away as you get off, and never touches
    anything waterlogged (the owner: 700 blocks in 2 seconds was "devastating for a misclick or on a server"): anything that changes the world in bulk wants all of that. `/bmcompanion switch axiomtools`. Somebody only visiting (`bm.??encp`) is nobody's body (`Bodies.others`). In a check: a second `try_summon` makes a second one; `dex.json` copied into `mod/build` must be taken out again before packaging.
  - `Dragging` - the Cursor picks a mob up (sneak + right-click, empty hand; sneak + punch lets go).
- 6.6: `night_music.py` + `Nightfall` + client `NightMusic` - the music of a Blood Moon, a Lucky Night and an Invasion Night (never a Dread Night: the owner). It makes way for any `bm:music*`, a disc, a shadow's fight and a concert, and comes back nine seconds after. Anything played note by note is played from `Bubbles.frame` (`FrameMixin`): the HUD isn't drawn with F1 on.
  `Concert` (`concert.txt`: `cs.watch`, `cs.more`, and the three's own) - at a venue called a Stage, for whichever of Emma and the two Gems have rooms; `Tunes.live` does the arrangement, client `Stage` plays it. While they're at it `Rooms.live` leaves them be (`Concert.has`). `/bmcompanion town concert`. A venue's own settings are fields on `VenueData.Venue`.
  `shadow_music.py` is two minutes now, with the Sovereign's motif (S, from `tools/sovereign_music.py`) all through it: every theme of the Dread's has it. In a check: a night is started with `bm:admin/lucky_night` and the like (the pack puts the scores right by itself), and a room's frame has to be walked up to once (8 blocks). A client screenshot with "Game Menu" on it: Escape was pressed once too often.
- 6.7: `Duel` - what the great fights share: the RING (nothing new spawns within 48 blocks of one, or of the Scorching Arachno-Lantern; nothing's ever removed), `nullify` (the pack's own Nullified, kept topped up), `parries` / `Volley` (something thrown that can be hit back), `music` by name, `rise` (a fire, a lump of sludge). `Limbs` - tentacles, out of anything's back.
  `Shadows` fights in phrases (`FAR`, `NEARBY`, `RAGE_*`: lists of moves), comes up out of a ring of black fire (`comes`), turns at half its health (`worse`, `worsens`, `raging`), and goes in a beam of light (`goes`). It can't be killed out of its turn, whatever does it. Whoever it copied fainting doesn't end it: then it's after you. On a Blood Moon it comes in any mode, once a night. `/bmcompanion town shadowsun|shadowhands|shadowstorm` for one move.
  `slain.txt` (`ds.slain`, `ev.slain`: a new main follower needs them). `rage_music.py` - the second halves' music, and the Elite Vorn's. `Dexes.FIRST` - who's first on the Partners page (only for showing). What's been asked for and not built: `mod/design/next_6.7.md`.
  In a check: film with `gamemode creative` and night vision (a creative player isn't Nullified, or hunted); a new model goes in `mod/build/resources/main/resourcepacks/blackmarket` by hand before the client's started.
- 6.8: **the Elite Vorn** (`Elites`, `elite_art.py`, `elites.txt`): SUITS, with one of the pack's own small Vorn at the controls (the owner: design consistency). A body's bones are in `data/bmcompanion/elites.json`, posed by name (`Elites.Rig`: `set(pose, rate)`; +x swings a hanging limb forward, and leans a body BACK). They drop `vorn_dna`; nine make your own (`OwnElite`, the `vorn_key`; all three forms). They leave Vexis alone (`Elites.kin`), and have a limpet for Axiom (`Axiom.jam`).
  `Duel.may` / `came` / `won` - when a Dread Shadow or an Elite may come at all: one at a time, never with a boss about, five to ten minutes between, none after a win till the next night, two or three on a Blood Moon or an Invasion Night. `Duel.health`, `Hide` (a burst's mostly wasted when it isn't open), `hit` (some of it past armor), `dry` (nothing leeched off them).
  `Snare` - a mire holds one of yours for its master; two hits on the tentacle let go. A mire that came with somebody is tagged `bm.velkeep`, or the pack melts it in the Overworld (`p258/sec`, AND its compiled copy in `mod/ft`). `isVehicle()` is true of most followers (their parts ride them): ask `Axiom.ridden`.
  `NullifiedMixin` - a Nullified player's buffs don't take at all (they used to flash on and off). The Elites' music has tunes of its own (MECH, TOY in `rage_music.py`), and only quotes the Armada's: the owner didn't want another Vexis theme.
  `/bmcompanion town flayer|voice|splicer|eliteorb|elitetoy|eliteown|dna|essence`; `/bmcompanion switch elitevorn`.
- `HeistSize` (3.5w, `body/`) - every size toggle held at companion size in the vault; a new size toggle goes in its `SIZES`.
- `ChaosBoss` - the Gem of Chaos's fight: every blow is shown before it lands. `#cxfight bm.bm` 1 keeps Stalkers away.
- **Buttons are the mod's (the owner's rule).** A press goes as the mod's packet to `Ui.press`, which runs the compiled router at once: no
  `/trigger` in chat, no trigger score. New menus: build them in Java where the system is in Java, else add the button as
  `BUTTON_CODES.md` says and it's answered the same way.

- `ChaosGem` - follower 65, the Gem of Chaos: the rite, the boss, the follower, its frame, statue, doll and menus, all in Java (its
  models are pack art). Its codes 99650-99679 are answered by the mod (`Ui.trigger`, `QuietTriggerMixin`), never the pack.
- `Touch` - one meal and one gift per follower each in-game day (`Bonds.Memo.lastFedDay`, `lastGiftDay`). `Idle` - naps, beds, seats.
- `Moments` - fetch, campfire tales, rain shelter, boss cries. `Reactions` - fishing, ores, snacks, creepers, biomes, campfires.
- `HomeLife` - framed followers live round their frame. `GearCombos`, `EmmaAxe` - a follower's own weapon used beside them.
- `Foes` - who a player's or follower's extra blow may hit, whether a glow is allowed, and bonus damage that really adds up. Use it
  for every new combo; don't write another `validFoe`.
- `body/RiftConfirm` (client `RiftPreview`) - the Pocket Rift shows where it opens and asks twice.
- `body/Present.watch(tag)` / `watched(tag)` - the loaded entities with a tag. Use it, never a walk over `getAllEntities()` each second.
- `lore_chatter_expansion.py` - extra lines and scenes, merged into the roster by `phase299`.

## Testing (when the owner asks for it)

Never rely on just running functions. Playtest as a regular, non-operator player:
- press the dialog buttons the client actually received (send that button's own command);
- use items as real items.

Use rcon only to set the stage.

Chunks a test force-loads are released when it ends - every test, automatically (`tools/bots/chunks.js`, through the
rcon helpers): only the chunks the test itself added, never one the pack holds (the gutter's den, Lounge and Locker Hall
are force-loaded for good). After a sweep, `node chunkcheck.js` should show none left in the Overworld, Nether or End.
Retire a test once newer as-a-player tests cover it, or trim its stale steps; don't leave stale tests in the index.

The bots that play this way live in `bm_build/tools/bots` (`node t133.js`, for example). Its README covers the library, the gotchas learned so far, and an index of every test. Add new tests there.
