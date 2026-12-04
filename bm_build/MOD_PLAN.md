# Companion mod plan (agreed 2026-12-02)

Decisions from the owner:
- **Platform: Fabric.** The server moves from Paper to Fabric. The owner's Paper server runs no plugins.
- **Order:** finish the lore-accurate dialogue pass (3.2g) first, then start the mod.
- **One file:** the mod jar ships the datapack and the resource pack inside it.

## Rules (world preservation comes first)
1. **The datapack stays the source of truth.** It keeps working on its own; the mod only makes it better.
2. **The mod saves nothing under its own IDs:** no mod blocks, items, entities, biomes or dimensions.
   It reads and acts on what the datapack already saves (vanilla items with components, vanilla hosts
   carrying displays, scoreboards, storage, datapack dimensions).
3. **The world keeps its own copy of the datapack.** On server start, the mod writes its bundled
   datapack into `<world>/datapacks/` when that copy is missing or older. Removing the jar then leaves
   the Black Market running exactly as a plain datapack.
4. **The client mod is optional.** Players on plain Minecraft can still join; players with the mod
   get the visual extras.
5. **Anything mod-owned that is ever added needs a "disarm" command** that converts it to vanilla
   before uninstall.
6. **Keep the separate zips.** `package.py` still writes the DP and RP zips beside the jar.

## Candidate features
- Steady, larger click targets for followers and guides (the fast-moving guide problem).
- Client-side animation for custom models (wings, sitting, idles) instead of per-tick display moves.
- Pathfinding for followers in place of teleport catch-ups.
- Heavy tick work (chunk sweeps, glow sweeps, follower ticks) moved to Java.
- Real screens for menus, reading the same datapack state.

## Paper -> Fabric world move
Paper stores the Nether and the End in `world_nether/DIM-1` and `world_the_end/DIM1`. Vanilla and Fabric
expect `world/DIM-1` and `world/DIM1`. Write a migration script that copies them (never moves), and test it
on a copy of the world first.

## Blocker to clear first
This cloud environment's network blocks `meta.fabricmc.net` and `maven.fabricmc.net` (403 from the proxy).
Ask the owner to approve those hosts (plus whatever Gradle/Loom needs) before starting.

## Phase 2 (agreed 2026-12-02): menus, smoother animation, click targets
All three live on the player's own client. The server and the datapack are untouched, so the pack works the same without the mod
and players without the mod on the same server are unaffected.

1. **Menus.** The datapack keeps sending its dialogs. A client with the mod opens its own screen for Black Market dialogs instead of
   the vanilla one, built from the same dialog data (title, body, buttons, tooltips). Every button runs the action the dialog already
   carries (`/trigger bm.act set N`), so routing, `bm.menu` checks and BUTTON_CODES.md are unchanged. Later: the follower's model drawn
   beside its menu. Test: the bot tests still press dialogs as vanilla clients; a client test checks the screen sends the same command.
2. **Smoother animation.** Client-side rendering only: ease the follower rigs' display entities between the poses the datapack sends
   (no change to what the datapack sends).
3. **Click targets.** Client-side only: a right-click that just misses a pack follower's or guide's interaction box is given to that
   box (the same entity the datapack made, so the same function runs). Without the mod, the boxes behave as now.

## Phase 3 (3.2l, agreed 2026-12-04): the hard fights, harder
The owner asked how the mod could make hard mode, the Dread bosses, the Dread Sovereign and Vexis harder, then: "do all of this".
Server side (`boss/Fights.java` and four mixins), so it applies to everyone on a modded server; the datapack's side is phase287,
and every line of it asks `#present bm.mod` or reads a tag only the mod sets. Without the mod each fight is as it was.

| Idea | What was built |
|---|---|
| Precise shapes | The Sovereign's Sweep hits its true arc (`bm.marc`); its cover ray is a real block raycast (`bm.mcov`). (The Slam ring already hit only grounded players, and Vexis's Plasma Sweep and pylons were already exact.) |
| Weak points | Where a blow or arrow lands on the model (Bodies): Sovereign plate x0.6 / helm x1.5 (Armored), heart x1.5 (Broken), eye x1.6 (True); Vexis cockpit x1.6 / frame x0.7, head x1.5 later; Snowbeast hat x1.6; Witch head x1.4; Sawshark head x1.3. `/bmcompanion aim` reports the part under your crosshair. |
| Anti-cheese | Blocks placed in a fight crumble after 1.5 s; boats and other vanilla rides are left; gliding stops; ender pearls and chorus fruit are refused. The boss answers (at most every 8 s): the Sovereign's chains, a Vexis drop-pod, a Dread sigil. |
| Warnings | Modded clients are sent the hazards near them; circles fill as their moment comes, shockwave bands and the Sweep's arc are marked (client particles: only that player sees them). Wind-ups were not shortened: players without the client mod would lose the time. |
| Health cap | Max health up to 1,000,000 (`MaxHealthMixin`); the Sovereign's pools now grow to 1600 and Vexis's to 1400 a phase with the party (900 / 760 without the mod). |
| Sustain | Healing at 60% in a fight; one totem per fight; golden apple cooldown 20 s (45 s enchanted). |
| Precision | Parry: a shield raised at most 8 ticks before the boss's blow cancels it and turns 150% back on the boss. Combos: a different blow within 10 ticks of another ignores the invulnerability frames. Adapt: x1.0-1.3 by the party's gear, up to x1.2 more for a fast kill (x1.5 at most). Targeting: whoever shot it for 15+ in the last 10 s (from over 6 away) becomes its target. |

Test: `tools/bots/t425.js` on the Fabric server.

## Phase 4 (3.2l, asked 2026-12-04): the kit - armour sets, pairs, trios, signature moves

"Use the companion mod to add more functionality to appropriate armor sets without making them incredibly overpowered. You may also
do this with duo/trio buffs, signature attacks, etc." One trick per set (a reforged set does its old set's trick a little better),
each on a cooldown or a condition; all in `gear/Kit.java`; the pieces' tooltips name it (client). Without the mod nothing changes.

| Set(s) | Trick |
|---|---|
| Shadowstep / Umbral | AMBUSH: a blow from behind while unseen +40% / +60% (once per foe in 3 s); unseen, monsters over 4 off lose you |
| Juggernaut / Bastion | SHOULDER CHECK: sprint into a monster - 3 / 5 and thrown back (each foe once in 2 s) |
| Architect / Master Mason | VEIN: crouched, an ore's vein comes too - 6 / 12 more (the tool wears, stops short of breaking) |
| Tidecaller, Tidewarden / Leviathan | UNDERTOW: blows from the water drag and slow; Leviathan's (rain too) arc 30% to a second foe (1.5 s) |
| Crimson Revenant / Sanguine Lord | BLOOD PRICE: under half health, blows heal 10% / 15% of their damage (2 hearts a second at most) |
| Vampire Lord / Nosferatu | MIST STEP: at night, jump again in mid-air - a 6 / 8 block blink (10 s / 7 s rest) |
| Hero of Time / Fierce Deity | SPIN ATTACK: crouch 1.5 s with a sword, let go - 80% / 100% of your attack round you, 3.5 / 4.5 (8 s rest) |
| Lucky | LUCKY BREAK: a blow of 2 hearts or more, 1 in 10, misses (15 s rest) |
| Dawnbringer | SUNSTRIKE: open daylight, blows on the undead +2 and set alight |
| Xenoplate / Bounty Hunter | LOW GRAVITY: a second jump (2 s rest); the Hunter's SCREW ATTACK strikes what's near (4) |
| Plumber | GROUND POUND: crouch in mid-air (2 up or more) - slam, 6 round you (6 s rest) |
| Eldritch | VOID SKIN: 1 projectile in 4 passes through |
| Starforged | STAR-SHIELD: a projectile turned back at its shooter (8 s rest) |

Followers: OPENING (a signature move landing - atk.sig's bm.ksg - leaves the foe open 3 s: your next blow +35%); TAG TEAM (a pair,
phase288's bm.mduo: you and either on one foe within 1.5 s, the second blow +20%, each foe once in 3 s); FORMATION (a trio, bm.mtrio:
you and all three on one foe within 8 s - 8 to it, 4 round it, every 20 s). Blows in a foe's i-frames count as joining in. Test: t426.

## Phase 5 (3.2l, asked 2026-12-04): protected ground, kept (guard/Guard.java, phase289)

The owner: "use the mod to ensure structures get protected like they're supposed to? adventure mode enforcement has been broken
for a long time", and "mobs must be unable to damage protected zones as well".

- **Players.** On protected ground a Survival player is held to Adventure's rules (`Player.blockActionRestricted`, asked directly:
  a Survival player's `mayBuild` would end the vanilla check first; `mayUseItemAt` defers to `can_place_on`). Protected ground is:
  within a market's (30), crypt's (32) or dungeon's (36) marker, the Kingdom's (33), a ship's beam box; the Undercrown, Armada,
  Loom Sanctuary, Locker Hall and Lounge by box; all of the Hollow Throne. A player carrying any place tag (`guard.IN`) is held
  everywhere, so a switch to Adventure that didn't stick no longer matters. Creative and Spectator are left alone.
- **Mobs and the world.** Explosions skip protected blocks (`ServerExplosion.calculateExplodedPositions`); mobs can't
  `destroyBlock` there (ravagers, withers, silverfish...); zombies don't break doors; endermen neither take nor set blocks; fire
  doesn't burn blocks away; item frames and paintings survive blasts, mob blows and the blast's shove (`push`/`move`).
- **Kept in step.** phase289 checks the radii, boxes and tags against the datapack at build time.
- Not covered: liquid flowing in from outside, farmland trampling.
- Test: t427 (14/14).
