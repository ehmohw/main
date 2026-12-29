# Bond 100 Follower Rewards — Design Document

> **Status:** All of them are in since `v5.1` (`life/Bond100.java`, `life/Heirlooms.java`). Of the open ones: Tullius A, the Keeper A, Chaos C, KillerWatt A, Apophiss A, Bender A, Bones B (a bone hound), Kettle A, Pistachio A.
> **Scope:** Main life-system roster only (32 followers from `RoomLife.java` / `Roster.java`).

---

## 1. Core Design Philosophy

Bond 100 gifts should feel **truly earned and transformative** through **infinite/reusable utility, convenience, or signature active relics** — **not** by slapping permanent passive Resistance/Strength/Saturation potions onto the player.

### Mandatory Global Guarantees (Every Bond 100 Item)

1. **Indestructible as a Dropped Item (Fire, Lava, Cactus, Explosions)**
   - Apply `DataComponents.DAMAGE_RESISTANT` with `DamageTypeTags.IS_FIRE` AND cancel `ItemEntity.hurtServer(...)` for any item carrying `bm_bond100`.
   - Guarantees dropped copies can never be destroyed by **fire, lava, cactus, explosions, or lightning**.
2. **Uncraftable / Unsmeltable / No Fuel Abuse / No Anvil Renaming**
   - Tag every Bond 100 item with `DataComponents.CUSTOM_DATA`: `{ bm_bond100: "<follower_key>" }`.
   - Reject crafting-grid (`Bond100CraftMixin`), smithing, brewing, and furnace/fuel use for any item carrying `bm_bond100`.
   - Block **anvil renaming/combining** (`Bond100AnvilMixin`) so custom names/metadata can never be broken or overwritten.
3. **Cannot Be Given Away or Fed to Followers**
   - Guard follower gifting, feeding, mineral feeding, and themed daily gift handlers (`Touch.java`, etc.) against `Bond100.is(held)` so a player can never accidentally lose a Bond 100 item by feeding or gifting it to a follower.
3. **Rat Pack Compatibility**
   - All Bond 100 items must be registered in the Rat Pack (`phase277.py` -> `mod_data/ratpack.json` -> `ui/Pack.java` / `RatPackScreen.java`) so players can store, retrieve, and use them from their Rat Pack without losing their `bm_bond100` tag or special behavior.
   - Add a dedicated **Bond 100 / Heirloom** category or include them under the existing Relic/Keepsake category in Rat Pack.
4. **Reclaimable if Lost or Destroyed**
   - Persist `boolean bond100` per player+follower in `Bonds.Memo` (`bmcompanion_life.json`).
   - Optionally track a `bond100Serial` counter so reclaiming invalidates old stray copies (similar to `RoomShoes.data.serial`).
   - If the player reaches Bond 100 and loses/destroys the item (void death, despawn, server glitch), talking to the follower / selecting **"Reclaim Bond 100 Gift"** in their menu checks inventory + Ender Chest + Rat Pack; if missing, grants a fresh copy (with a soft cooldown to prevent spam).
5. **Zero Place-and-Break Duping (Physical Placement Items)**
   - For any Bond 100 item that places a physical block in the world (e.g., **Neighbor's Endless Scaffolding**, **Lightbringer's Endless Torch**, **Fishy's Endless Redstone Dust**):
     - Maintain a persistent world-saved set of placed coordinates per dimension (`data/bmcompanion_bond100_blocks.json`).
     - Whenever the block is broken by a player, washed away by water, pushed by a piston, exploded, or loses support, **cancel/suppress its item drop** and remove the coordinate from the set.
     - Optional visual polish: subtle shimmer/particle cue or distinct tag so players recognize temporary/bound placements.
     - For **Endless Redstone Dust**, verify comparator/piston-break/water-flush paths cannot drop a normal `minecraft:redstone` item.
6. **Vanilla-Safe Representation**
   - Follow Black Market's zero-new-registry-entry rule: use vanilla base items (`minecraft:golden_carrot`, `minecraft:compass`, `minecraft:redstone`, etc.) with `DataComponents.ITEM_MODEL` pointing to custom RP models and `DataComponents.CUSTOM_DATA` for mod logic.

---

## 2. Approved Bond 100 Roster

### Locked-In Rewards

| Key | Follower | Item Name | Base Item | Behavior | Special Guards |
|---|---|---|---|---|---|
| `chef` | **Chef** | **Endless Golden Carrot** *(Implemented in `v4.3f`)* | `golden_carrot` | Normal golden carrot food/saturation, **no extra buffs**. Immediately replenishes itself in **whichever hand** it was eaten from. | Fire-immune, uncraftable, `max_stack_size=1`, reclaimable. |
| `emma` | **Emma** | **Sovereign's Keepsake Compass** | `compass` | Right-click cycles target: **last death**, **bed/spawn**, **Emma's room**. Sneak + right-click: **1/day warp home**. | Fire-immune, uncraftable. |
| `celi` | **Celi** | **Wind-Bound Spear Charm** | `wind_charge` | Reusable wind charge on a short cooldown (no breeze farming needed). | Fire-immune, uncraftable. |
| `leo` | **Leo** | **Portable Forge / Anvil Kit** | `anvil` (or custom) | Right-click opens a **portable Anvil or Smithing Table UI** (sneak-toggle mode) anywhere. | Fire-immune, uncraftable. |
| `ava` | **Ava** | **Bottomless Royal Tea** | `honey_bottle` / custom | Drinkable, refills in hand. **Clears only negative status effects** while keeping all positive buffs intact. | Fire-immune, uncraftable. |
| `pearlq` | **Queen Pearl** | **Pearl's Tide Bottle** | `water_bucket` | Bottomless water bucket; sneak + right-click toggles **sponge mode** to clear water/lava sources. | Fire-immune, uncraftable. |
| `cecil` | **Cecil** | **Void Bookmark** | `ender_pearl` | Reusable ender pearl on a short cooldown with **no self-damage** on landing. | Fire-immune, uncraftable. |
| `demo` | **Democratus** | **Harvester's Coin** | `bone_meal` | Infinite bone meal on right-click for crops, saplings, grass, and flowers. | Fire-immune, uncraftable, block direct crafting into bone blocks. |
| `dennis` | **Dennis** | **Pocket Repair Oil** | `experience_bottle` / custom | **Once per in-game day**, fully repairs whatever repairable item is in your offhand. | Fire-immune, uncraftable. |
| `neighbor` | **Neighbor** | **Endless Scaffolding** | `scaffolding` | Places real scaffolding and immediately refills in hand. | **Tracked placement — drops nothing when broken**; uncraftable; no furnace fuel. |
| `capshun` | **Capshun** | **Endless Name Tag** | `name_tag` | Right-click to rename mobs/items infinitely without consuming the tag. | Fire-immune, uncraftable. |
| `ashur` | **Ashur** | **Smelter's Brand** | `blaze_rod` / custom | Right-click dropped raw ores/food in small batches (or furnace charge) to instant-smelt without coal. | Fire-immune, uncraftable. |
| `omega` | **Omega** | **Clockwork Chrono-Watch** | `clock` | Right-click to ping nearby structures, ore veins, or loaded chests briefly. | Fire-immune, uncraftable. |
| `lightbringer` | **Lightbringer** | **Endless Spectral Torch** | `torch` | Places warm torches infinitely on solid surfaces without inventory clutter. | **Tracked placement — drops nothing when broken**; uncraftable. |
| `gem` | **Gem of Creativity** | **Artist's Bottomless Palette** | `brush` / custom | Right-click wool, terracotta, concrete, glass, etc. to **re-dye in place**, cycling colors infinitely. | Fire-immune, uncraftable. |
| `sovereign` | **Dread Sovereign** | **Sovereign's Signet** | `netherite_ingot` / custom | Right-click to calm rain/thunder locally for a few minutes with an ominous chime. | Fire-immune, uncraftable. |
| `vexis` | **Vexis** | **Vexis's Silver Key** | `ender_chest` / custom | Right-click anywhere to open your **Ender Chest** on the go. | Fire-immune, uncraftable. |
| `fishy` | **Fishy** | **Endless Redstone Dust** | `redstone` | Places redstone dust infinitely without running out. | **Tracked placement — drops nothing when broken / water-washed / piston-broken**; uncraftable into redstone blocks/repeaters/etc. |
| `bloo` | **Bloo** | **Endless Bounce Cushion** | `slime_ball` | Right-click to do a small safe bounce hop boost (short cooldown). | Fire-immune, uncraftable. |
| `henry` | **Henry** | **Treats Pouch** | `bone` / custom | Right-click any tamed wolf, cat, or horse to fully heal them. | Fire-immune, uncraftable. |
| `nia` | **Nia** | **Sparkle Feather** | `feather` | Right-click mid-air for a brief slow-fall save (short cooldown). | Fire-immune, uncraftable. |
| `glitch` | **Glitch** | **Debug Compass** | `recovery_compass` | Right-click to blink back ~5 blocks to where you stood 3 seconds ago. | Fire-immune, uncraftable. |
| `gdoodle` | **Gdoodle** | **Golden Feather** | `feather` | Right-click to clear aggro from nearby neutral mobs (bees, piglins, wolves, endermen). | Fire-immune, uncraftable. |
| `pearl` | **Pearl** | **Lucky Shell** | `nautilus_shell` | Right-click near water or while fishing to reset bite timer with a ripple burst. | Fire-immune, uncraftable. |

---

### Needs Rethink / Replacement (Open Decisions)

The items below were flagged for redesign — pick one or tweak:

| Key | Follower | Notes | Proposed Options |
|---|---|---|---|
| `tul` | **Tullius** | Grappling hook already exists in-game. | **A)** *Endless Elytra Rocket* (harmless Flight 3 boost, no explosion) · **B)** *Tidecaller's Anchor* (toggleable slow-sink / walk-on-ocean-floor charm + dry-air bubble) · **C)** *Wayfarer's Spyglass* (zoom + marks a temporary waypoint beacon) |
| `keeper` | **The Keeper** | Call button already exists. | **A)** *Hearthstone Signet* (1/day teleport directly to any follower's room from anywhere) · **B)** *Bondkeeper's Lantern* (1/day full mood refresh + gentle heal for all nearby followers) |
| `chaos` | **Gem of Chaos** | Needs a stronger/more useful Bond 100 identity. | **A)** *Wildcard Coin* (short CD: forces a nearby hostile mob to switch targets to another hostile mob — instant chaos!) · **B)** *Chaos Transmuter* (right-click a common block to cycle it through a themed random palette, e.g. stone variants/woods) · **C)** *Rift Marble* (throw to swap places with the hit entity) |
| `kw` | **KillerWatt** | Rethink capacitor buff. | **A)** *Stormcaller's Rod* (calls a single non-griefing lightning bolt on target mob/creeper/trident target, short CD) · **B)** *Arc Lamp* (toggleable redstone signal emitter in your hand / activates redstone devices from afar) |
| `apo` | **Apophiss** | Rethink honey bottle. | **A)** *Ouroboros Scale* (1/day revives you from void fall by snapping you to the last safe solid block you stood on) · **B)** *Wither Seal* (consumes no charges; short-CD pulse that briefly withers/staggers pursuing mobs behind you) |
| `bender` | **Bender** | Rethink item magnet. | **A)** *Rat's Vault Key* (portable Shulker/Barrel slot — a personal 27-slot stash bound to your UUID) · **B)** *Thief's Loupe* (right-click a chest/mob to peek contents or force-drop 1 bonus loot roll once per day) |
| `bones` | **Bones** | Rethink undead pacify. | **A)** *Endless Bone Block / Bonemason's Chisel* (cycles bone/quartz/sandstone/stone variants in place) · **B)** *Ossuary Whistle* (summons 2 temporary skeleton guards for 30s on a long cooldown) |
| `kettle` | **Kettle** | Rethink cozy cocoa. | **A)** *Endless Campfire Pot* (plops a cozy temporary campfire + seating puff, 1/day heal pulse; tracked so breaking drops nothing) · **B)** *Steam Whistle* (short-CD AoE pushback cloud of harmless steam + instant extinguish if on fire) |
| `pistachio` | **Pistachio** | Rethink pocket campfire. | **A)** *Bottomless Berry Basket* (endless sweet berries that don't require eating animation delay — instant tiny nibble heal) · **B)** *Burrow Stone* (sneak + right-click tunnels/places a temporary cozy light pod underground, or recalls you to the surface above you 1/day) |

---

## 3. Implementation Plan (When Implementing the Rest)

1. **Shared Helper Class:** `net.blackmarket.companion.life.Bond100`
   - `static boolean is(ItemStack stack)` / `static String keyOf(ItemStack stack)`
   - `static ItemStack make(String key, Roster.F r, ServerPlayer p)`
   - Common fire/lava resistance (`DataComponents.DAMAGE_RESISTANT`), `MAX_STACK_SIZE = 1`, `CUSTOM_DATA { bm_bond100: key }`, `ENCHANTMENT_GLINT_OVERRIDE = true`.
   - `static void reclaim(ServerPlayer p, String key)` checking player inventory + Ender Chest + Rat Pack storage.
2. **Crafting / Furnace Guard:** Mixin or slot check blocking any `ItemStack` where `Bond100.is(stack)` is true from crafting grids, smithing, brewing, and furnace fuel/input.
3. **Placed-Block Anti-Dupe Registry:** `data/bmcompanion_bond100_blocks.json` storing `dim -> Set<BlockPos>` for Neighbor, Lightbringer, and Fishy. Suppress drops on `PlayerBlockBreakEvents`, explosions, piston pushes, and water flow.
4. **Rat Pack Registration:** Add all Bond 100 items to `phase277.py` (`ratpack.json`) and verify `bm_bond100` custom data survives store/retrieve round-trips.
5. **Progression Hook:** In `Hearts.java` tick loop, grant the follower's Bond 100 gift when `lv >= 100 && !me.bond100` (with particles, toast sound, and line).
