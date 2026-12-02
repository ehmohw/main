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
