# Legendary & Mythical Followers & The Road to 100 — Design Document

> **Status:** Foundation shipped in `v8.3a` (`9175dfc`), expanded in `v8.3b` (`b477e0d`), upgraded to **Tier IV (Legendary) / Tier V (Mythical)** with dramatic ultimates & anti-cheese Duel Apex Countermeasures in `v8.3c`, completed the Undercrown Boss Token Mythical trio in `v8.3e`, and added `#84 Sir Sizzle, the Gentleman Creeper` + Cerulean Maw Full-Size Galleon sailing + bespoke spawn/leave animations in `v8.3g`! Roster currently stands at **84 / 100 followers** (`61 Regular`, `8 ★ Legendary`, `15 ✦ Mythical`)!
> **Audience:** Shared design + engineering handoff between Claude and Gemini for building out followers `#81`–`#100` cleanly without regressions or drift.
> **Rule:** Always read `CLAUDE.md` and `GEMINI_NOTES.md` first. Every art generator (`*_art.py`), portrait PNG (`heads/*.png`), and Java source file MUST be committed to GitHub so both agents stay in sync.

---

## 1. The Road to 100 — Big Picture

The Black Market Companion roster has grown to **80 followers** (`#01`–`#80`). Reaching **100 followers** is the pack's flagship roster milestone, and we want the final 20 slots (`#81`–`#100`) to feel like a true late-game expedition rather than filler:

- **Current count:** `81 / 100` (`61 Regular`, `8 ★ Legendary`, `12 ✦ Mythical`)
- **Remaining slots:** `19` (`#82`–`#100`)
- **Target composition for the final 20:**
  - **~7–8 Quirky / Story Regular & Rare Followers** (personality-rich encounters, cross-follower friendships, funny gimmicks — e.g., *Good Hooded Mage*, *Chubby the Snowman*, *Señor Weevil*).
  - **~7–8 ★ Legendary Followers** (forces of biomes, weather, oceans, structures, and iconic pack lore — e.g., *Schooling Ocean Leviathan*, *Vivienne Vault's Golden Steampunk Robot*, *The Bloop*, plus future elemental/biome legends).
  - **~4–5 ✦ Mythical Followers** (one-of-a-kind world mysteries, rituals, secret luck/event triggers — e.g., *4-Tailed Seasonal Kitsune*, *Friendly Super-Creeper*, and a grand **`#100` Capstone Mythical** celebrating the entire Black Market journey!).

---

## 2. Legendary vs. Mythical Tier Architecture (Implemented in `v8.3a`)

Taking inspiration from Pokémon's Legendary vs. Mythical split, elevated followers bypass Queen Ava's Honours grind and arrive **Tier III battle-ready out of the box** — balanced by being **genuinely rare, memorable, and earned through world mastery, cross-follower synergies, or secret rituals**.

### Core Distinction

| Tier | Badge & Border | Identity | How You Obtain Them |
|---|---|---|---|
| **★ Legendary** | **Celestial Solar-Amber** shimmering border + glowing corner star pips + `★IV` | **Forces of the World** — tied to major biomes, high seas, structures, weather, or veteran follower lore. You *can* purposefully hunt them once you learn their clue. | Rare biome/weather encounters, structure trials, or mandatory veteran-follower teamups (e.g., bringing **Tullius** to cold seas for **The Cerulean Maw**). |
| **✦ Mythical** | **Animated Iridescent / Prismatic Opal** rainbow-shifting border + opal corners + `✦V` | **Living Legends & Anomalies** — one-of-a-kind cosmic, chaotic, or secret mysteries whispered about on an SMP. | Multi-item ground-forge rituals (like **World's End**), post-game boss-token encounters (like **Lyra**), ultra-rare world/lightning events, or defeating apex endgame threats. |

### Mandatory System Rules (Single Source of Truth: `Rarity.java`)

All rarity rules live centrally in [`net.blackmarket.companion.Rarity`](../bm_build/mod/src/main/java/net/blackmarket/companion/Rarity.java) (shared by BOTH server and client):

1. **Innate Tier IV (Legendary) & Tier V (Mythical) Everywhere (`v8.3c`):**
   - `Rarity.innateTier(key)` / `Shadows.tier(p, key)` returns **`4` for ★ Legendary** and **`5` for ✦ Mythical**.
   - Grants automatic **Duel bravery** (never cowers or flees from Dread Shadows or Elite Vorn), immediate access to **Tier III/IV/V choreographed arts + dramatic `MythicArts.java` ultimates**, **Duel winning-streak bond XP**, and `★IV` / `✦V` HUD & Dex badges.
   - `Honours.keep(s)` automatically applies modest, balanced elevated attributes (`applyElevatedHonour`: Tier IV = `+115% HP / +17 Armor / +7 Toughness / +85% AD`, Tier V = `+130% HP / +19 Armor / +8 Toughness / +95% AD`) without clashing regalia crowns.
   - **Anti-Cheese Duel Apex Countermeasures (`Duel.java`):** Dread Shadows & Elite Vorn dynamically scale damage resistance (`0.90x / 0.72x / 0.56x` for 1/2/3 elevated followers), raise anti-follower pressure (`+16% / +30%`), and trigger a 1.2s **Adaptive Void/EMP Aegis + Counter-Pulse** against rapid follower burst stacks so even 3 Mythicals at once is a real fight!
2. **Excluded from Queen Ava's Honours:**
   - Legendary & Mythical followers NEVER appear in **Queen Ava's Honours** (neither the **Tide Conch** nor the **Tide Font**).
   - `FormButtons.tidy()` strips matching buttons by both display name (`Rarity.HONOUR_SKIP_NAMES`) and Tide Conch action code (`Rarity.HONOUR_SKIP_CODES`, catching unmet `"???"` entries).
   - `ExtraHonours.buttons()` returns empty since `chaos`, `shadow`, and `vornsuit` are Mythical.
3. **Distinct UI & Dex Borders (Zero Collision with High-Bond / Kindred Gold):**
   - High-bond / Kindred already uses static gold EXP bars (`0xFFFFCA38`) and pink `♥` hearts in the Dex.
   - **Left-Side Party HUD (`CrewHud.java`):**
     - **★ Legendary:** Shimmering solar-amber perimeter border (`Rarity.legendaryAmber`) + 2×2 blazing gold corner pips + warm amber row tint + `★III`.
     - **✦ Mythical:** Smooth 10-segment live-animated **Iridescent Rainbow-Opal** perimeter border (`Rarity.iridescent`) + bright opal corner pips + faint cosmic-violet tint + animated `✦III`.
   - **Follower Dex (`DexScreen.java`):**
     - Matching animated borders around both the 22×22 grid cell and the 3D preview well, `★` / `✦` badges, `Tier: ★ Legendary` / `✦ Mythical` stat readout, and Kindred `♥` preserved cleanly alongside them.
     - Filter button cycles: **`Everyone` → `Met only` → `★ Legend` → `✦ Mythic`**.
4. **Power Balance:**
   - Elevated followers should feel **epic, distinct, and immediately viable in hard-mode Dread Shadow / Elite Vorn duels**, roughly matching a well-bonded Tier III Ethereal/Wraithfire follower — **never** an instant-win button that trivializes boss duels.

---

## 3. Current Elevated Roster (20 Followers as of `v8.3b`)

### ★ Legendary (8)

| Key | Name | Origin / Theme | Notes |
|---|---|---|---|
| `rex` | **Rex** | Apex Kaiju | Promoted to Legendary in `8.3a`; stripped from Ava's Honours (`4180`). |
| `talus` | **Talus** | Earth/Stone Kaiju | Promoted to Legendary in `8.3a`; stripped from Ava's Honours (`4181`). Tank/Defense Tier III Bastion. |
| `trivyrn` | **Trivyrn** | Sky/Wyvern Kaiju | Promoted to Legendary in `8.3a`; stripped from Ava's Honours (`4182`). |
| `fract` | **Fractured Light** | Crystalline Light Anomaly | Promoted to Legendary in `8.3a`; stripped from Ava's Honours (`4193`). |
| `galax` | **Galax-Wee** | Miniature Cosmic Nebula | Promoted to Legendary in `8.3a`; stripped from Ava's Honours (`4194`). Defense/Control Gravity Well. |
| `gem` | **The Gem of Creativity** | Prismatic Creator Shard | Promoted to Legendary in `8.3b`; stripped from Ava's Honours (`4156`). Healer/Support *Inspiring Muse Chorus*. |
| `lightbringer` | **The Lightbringer** | Radiant Paladin | Promoted to Legendary in `8.3b`; stripped from Ava's Honours (`4165`). Healer *Solar Benediction Dome*. |
| `maw` | **The Cerulean Maw** (`#80`) | Tullius's Living Frozen Ghost Ship | **First new Legendary (`8.3a`).** Mandatory Tullius sea encounter, 5-part 60 FPS rig (`CeruleanMaw.java`, `CeruleanMawAnim.java`, `cerulean_maw_art.py`). |

### ✦ Mythical (12)

| Key | Name | Origin / Theme | Notes |
|---|---|---|---|
| `chaos` | **The Gem of Chaos** | Dread Antithesis of Creativity | Promoted to Mythical in `8.3a`; removed from `ExtraHonours`. |
| `vornsuit` | **Elite Vorn (The Vorn Suit)** | Captured Vorn Mech Chassis | Promoted to Mythical in `8.3a`; removed from `ExtraHonours`. |
| `shadow` | **The Shadow** | Tamed Dread Shadow | Promoted to Mythical in `8.3a`; removed from `ExtraHonours`. |
| `gdoodle` | **Golden Doodle** | Golden Chaos Goose | Promoted to Mythical in `8.3a`; stripped from Ava's Honours (`4183`). |
| `worldsend` | **World's End** (`#78`) | Alignment-Shifting Chrono Deity | 4-item Ground Forge Mythical (`WorldEnd.java`, 1-time forge per player). Regal redesign shipped in `8.2u`. |
| `keeper` | **Keeper of Bonds** | Guardian of All Bonds | Promoted to Mythical in `8.3a`; stripped from Ava's Honours (`4170`). Support/Defense *Covenant Ward*. |
| `ratking` | **The Rat King** | Sovereign of the Black Market | Promoted to Mythical in `8.3a`; stripped from Ava's Honours (`4171`). |
| `apo` | **Apophiss** | Ancient Serpent Deity | Promoted to Mythical in `8.3b` (story/hard-mode boss); stripped from Ava's Honours (`4128`). |
| `omega` | **Omega** | Spectral End-Bringer | Promoted to Mythical in `8.3b` (story/hard-mode boss); stripped from Ava's Honours (`4136`). |
| `sovereign` | **The Dread Sovereign** | Undercrown Monarch | Promoted to Mythical in `8.3b` (hard-mode Undercrown boss); stripped from Ava's Honours (`4167`). |
| `vexis` | **Vexis** | Vorn Sovereign | Promoted to Mythical in `8.3b` (hard-mode Armada boss); stripped from Ava's Honours (`4168`). Tank/Defender *Kinetic Aegis Matrix*. |
| `starmage` | **Lyra, the Starlight Mage** (`#81`) | Good Counterpart to Watchful Witch | **Shipped in `8.3b`!** Hard-mode post-game Mythical — requires carrying **Hexbound Token** (`tok_hex`, inventory OR Rat Pack, **NOT consumed!**). Healer/Barrier + Starfall (`StarMage.java`, `StarMageAnim.java`, `starmage_art.py`). |
| `pipshark` | **Chomping Pipshark** (`#82`) | Good Schooling Counterpart to Chomping Sawshark | **Shipped in `8.3e`!** Hard-mode post-game Mythical — requires carrying **Sawtooth Token** (`tok_saw`, inventory OR Rat Pack, **NOT consumed!**). Wishiwashi-style Solo ↔ Abyssal School Leviathan dual-form rig (`Pipshark.java`, `PipsharkAnim.java`, `pipshark_art.py`). |
| `chubby` | **Chubby, the Snowman** (`#83`) | Jolly Muscular Counterpart to Malevolent Snowbeast | **Shipped in `8.3e`!** Hard-mode post-game Mythical — requires carrying **Frostbitten Token** (`tok_frost`, inventory OR Rat Pack, **NOT consumed!**). Loves to dance, hates Snowbeasts, packs massive snow-muscles onto his arms & fights aggressively with his glowing Star-Mace (`Chubby.java`, `ChubbyAnim.java`, `chubby_art.py`). |
| `creeper` | **Sir Sizzle, the Gentleman Creeper** (`#84`) | Dapper Supercharged Friendly Creeper | **Shipped in `8.3g`!** Wearing a gleaming golden monocle, tall black silk tophat & crisp red bowtie. Recruited from ANY Charged Creeper (including one created via Channeling Trident!). Zero block damage & zero friendly fire (`GentleCreeper.java`, `GentleCreeperAnim.java`, `creeper_art.py`). |

> **Hard-Mode Boss Token Post-Game Unlock Pattern (COMPLETE in `v8.3e`!):**
> All three Mythical "good counterparts" to the three Undercrown Dread Bosses require holding (inventory OR Rat Pack — **NEVER consumed!**) their respective boss token:
> 1. **Hexbound Token (`tok_hex`, Watchful Witch)** → **#81 Lyra, the Starlight Mage** *(shipped in `8.3b`!)*
> 2. **Sawtooth Token (`tok_saw`, Chomping Sawshark)** → **#82 Chomping Pipshark** *(shipped in `8.3e`!)*
> 3. **Frostbitten Token (`tok_frost`, Malevolent Snowbeast)** → **#83 Chubby, the Snowman** *(shipped in `8.3e`!)*

---

## 4. Role-Diversified Tier III Choreographed Arts (`SupportArts.java`)

Not every Tier III follower should just be another nuke. **Axiom** is intentionally the well-rounded powerhouse (attack + defense + healing), while other followers shine through **distinct RPG party roles** so players are rewarded for building balanced 3-follower teams:

- **Healers / Restoration (`SupportArts.HEALERS`):** Trigger smartly when the player or an active ally drops below ~78% HP (cleanse + party heal + Regen/Absorption/Saturation).
  - `allie` (*Rainbow Prism Mend*), `lightbringer` (*Solar Benediction Dome*), `chef` (*Five-Star Banquet Toss*), `ava` & `pearlq` (*Royal Tide Blessing*), `dryad` & `sapling` (*Verdant Sanctuary Bloom*), `gem` (*Inspiring Muse Chorus*).
- **Defenders / Tanks / Guardians (`SupportArts.DEFENDERS`):** Trigger under combat pressure to grant party Resistance/Absorption, taunt regular hostiles, or repulse foes & projectiles.
  - `vexis` (*Kinetic Aegis Matrix* — hex shield dome + arrow/foe repulse), `leo` (*Royal Bulwark Phalanx* — party shield + mob taunt), `keeper` (*Covenant Ward* — glowing bond tethers), `talus` / `bender` / `ferro` (*Tectonic / Steel Bastion*), `celi` (*Soothing Reef Current* hybrid), `galax` (*Starlight Gravity Well*), and `maw` (*Maelstrom Wake* built into `CeruleanMaw.java`).
- **Strikers / Attack Specialists (`HeroArts`, `HeroArtsRoster`, `HeroArtsRoster2`):**
  - `apo`, `cecil`, `sovereign`, `ashur`, `omega`, `emma`, `shadow`, `vornsuit`, `rex`, `trivyrn`, `kw`, `chaos`, `worldsend`, `fract`, etc.

**Design guideline for `#81`–`#100`:** Every new follower should declare its primary combat role up front (**Healer**, **Tank/Guard**, **Striker**, **Controller**, or **Hybrid**) and ship with at least one signature choreographed Tier III art matching that role!

---

## 5. Workshopped Pipeline (`#81`–`#88` Approved Concepts + `#89`–`#100` Open Slots)

All 8 remaining concepts from the owner's brainstorm (after `#80 The Cerulean Maw`) are recorded below with suggested tiers, roles, encounter designs, and lore links. Confirm tier/order with the owner before implementing each batch.

### `#81`–`#88` Concept Specs

1. **The Schooling Sea Creature** *(Wishiwashi-inspired)*
   - **Suggested Tier:** ★ Legendary *(Ocean)* | **Role:** Hybrid (Tanky Leviathan in School Form / Nimble Evader in Solo Form)
   - **Visual & Mechanic:** Idles as a tiny adorable luminous minnow/lanternfish in a floating water orb. When combat starts (or in rain/water), dozens of spectral fish spiral in and assemble into a towering **Abyssal School Leviathan**! If HP drops below 25%, the school scatters back into the tiny brave fish until healed above 50%.
   - **Encounter:** Rare spawn in Deep/Warm Oceans during storms or near Ocean Monuments — rescue the lone glowing fish encircled by Guardians.

2. **Mythological 4-Tailed Seasonal Fox** *(Kitsune)*
   - **Suggested Tier:** ✦ Mythical | **Role:** Hybrid (Shifts role & visuals by biome/season!)
   - **Visual & Mechanic:** Graceful 4-tailed spirit fox where each tail tip carries a seasonal motif. Dynamically adapts its coat, aura, and Tier III choreography to the current biome:
     - *Spring/Forest/Cherry:* Blossom-healing dash & petal mend (Healer).
     - *Summer/Desert/Nether:* Solar foxfire pillars (Striker).
     - *Autumn/Taiga/Swamp:* Gale leaf-blade cyclone + speed buff (Controller/Hybrid).
     - *Winter/Snowy:* Aurora frost-clone decoys & party shield (Defense).
   - **Encounter:** Appears rarely at dawn/dusk in Cherry Groves, Flower Forests, or Snowy Taigas only when the player approaches calmly (no sprinting, empty hand / seasonal food offering).

3. **Vivienne Vault's Golden Steampunk Robot** *(Model 00 / Brass Prototype)*
   - **Suggested Tier:** ★ Legendary *(Construct)* | **Role:** Tank / Defense + Team Buff
   - **Visual & Mechanic:** Polished gilded brass & copper Victorian automaton built by Vivienne Vault — spinning back gear-pack, amber boiler chest core, glowing monocle optic, steam-whistle shoulders. Fights with pressurized **Steam-Piston Uppercuts**, **Coin-Cannon Scattershot**, and **Golden Overdrive** (vents golden steam granting nearby allies Resistance + Haste).
   - **Cross-Follower Requirement / Lore:** Special synergy/quest tied to **Vivienne Vault** (and great mechanical banter with **Dennis** and **Axiom**).

4. **Crazy Powerful Friendly Creeper** *(Apex Chill Creeper)*
   - **Suggested Tier:** ✦ Mythical | **Role:** Striker / Crowd-Control
   - **Visual & Mechanic:** Deceptively chill, polite Creeper wearing tiny sunglasses or a crackling blue-gold lightning halo (*"ssss... excuse me, clearing my throat"*). **Zero block damage and zero friendly fire!** Unleashes **Supernova Implosions** (pulls hostiles inward, then detonates a huge colorful plasma shockwave chaining lightning across nearby mobs) and **Rocket-Jumps** into airborne enemies.
   - **Encounter:** Ultra-rare thunderstorm / Charged Creeper event — feed a naturally spawned Charged Creeper a special treat or survive beside it for 30s without letting it detonate or die, earning its friendship.

5. **Cutesy Non-Evil Hooded Female Mage** *(Cecil's Foil)*
   - **Suggested Tier:** Regular / Rare *(or ★ Legendary Starlight Mage — confirm with owner)* | **Role:** Healer / Barrier Support
   - **Visual & Mechanic:** Oversized starry scholar's hood (echoing Cecil's silhouette in warm lavender/indigo/gold), expressive sparkling eyes, orbiting spellbook & star wand. Genuinely cheerful, earnest, and kind (total opposite of the Dread Mage). Tier III **Starlight Bubble-Shield + Constellation Mend**; hilarious banter with **Cecil** (she treats him like a revered senior archmage while he panics trying to look dignified).
   - **Encounter:** Found near Amethyst Geodes or starlit plains on clear nights via a trail of dropped glowing star-pages.

6. **Chubby, the Snowman**
   - **Suggested Tier:** Regular / Rare | **Role:** Brawler / Anti-Snowbeast Specialist
   - **Visual & Mechanic:** Plump, bouncy snowman with oversized scarf, lopsided carrot nose, and joyful twig arms. **Loves to dance** (breaks into goofy jig animations near jukeboxes, after victories, or when the player crouch-dances) and harbors a **fierce comedic blood-feud against Snowbeasts** (bonus damage + trash talk on sight!). Attacks by rolling into a runaway **Katamari Snowball** that bowls mobs over.
   - **Encounter:** Found dancing in Snowy Plains / Ice Spikes trying to square up with a Snowbeast, or built via a special winter ritual during snowstorms.

7. **Señor Weevil** *(Boots & Snoots!)*
   - **Suggested Tier:** Regular / Rare | **Role:** Support / Utility Hybrid
   - **Visual & Mechanic:** Adorable glossy long-snooted weevil bug wearing a tiny festive hat/bandana. **Obsessed with fruit** (apples, melons, sweet berries, glow berries, chorus fruit — feeding different fruits changes his temporary combat buff!). Shares a **special duo synergy with the Pale Dryad** (blooms healing pale-moss flowers when both are out!). Attacks with **Snoot-Drill Charge** & **Fruit-Seed Barrage**.
   - **Encounter:** Rare critter foraging in Pale Gardens / Lush Jungles; drop 3 different fruits nearby to trigger his happy tippy-tap dance and recruit him.

8. **The Bloop** *(1997 Deep-Sea Acoustic Cryptid)*
   - **Suggested Tier:** ★ Legendary *(Deep Sea)* | **Role:** Controller / Crowd-Control Tank
   - **Visual & Mechanic:** Plump, endearing bioluminescent deep-sea octopus that emits **comical bass-drop *BLOOOOP!* sonar rings** (stunning & knocking back hostiles with expanding visual waves) and whips out **stretchy spectral tentacles** to tangle/root multiple mobs together.
   - **Encounter:** Deep Ocean / Underwater Ravines — follow echoing low-frequency bass sonar pulses and rising bubble-rings down to the seafloor.

### `#89`–`#100` Milestone Slots (Open for Future Brainstorming)
- **`#89`–`#99`:** Mix of biome/dimension gaps (Nether Legend, End Legend, Deep Dark/Sculk Legend, Sky/Cloud Legend, plus beloved quirky regulars & Black Market shopkeeper ties).
- **`#100` (Grand Capstone Mythical):** Reserved for a truly iconic **100th Follower** milestone celebrating the player's entire journey through the Black Market (possibly unlocked only once the player reaches a major Dex milestone, e.g., 75+ or 90+ followers met, or a grand culmination event!).

---

## 6. Technical Integration Checklist for New Followers (For Claude & Gemini)

Every new Companion-native follower (following the `CeruleanMaw.java` / `WorldEnd.java` blueprint) MUST satisfy ALL items below:

1. **Art & Models (`bm_build/<name>_art.py`):**
   - Use `rigkit.py` point-to-point `seg()` / `chain()` math — zero detached floating pieces.
   - Use rich **64×64 pixel-art procedural textures** (grain, cloth folds, tarnished metal, dark-bevelled crystal — never flat pastel plastic gradients).
   - Keep `light_emission: 0` on armor, cloth, wood, and metal rims (let Minecraft directional shading sculpt volume); reserve `light_emission: 13..15` strictly for glowing eyes, runes, lanterns, and energy edges.
   - Validate **100% of element coordinates strictly inside `[-16.0, 32.0]`**.
   - Generate crisp **32×32 close-up head portrait** (`heads/<key>.png`) committed to BOTH `src/main/resources` and `src/client/resources`, crisp **16×16 2D summon item sprite**, **Chibi & Golden Dolls**, **Shiny palette**, and **4 Heist Cosmetics**.
2. **Rarity & Honours (`Rarity.java`):**
   - If Legendary or Mythical, add `<key>` to `Rarity.LEGENDARIES` or `Rarity.MYTHICALS` and display name to `Rarity.HONOUR_SKIP_NAMES` -> automatically gets innate Tier III, Ava's Honours exclusion, Duel bravery, and HUD/Dex animated borders!
3. **Follower Cap & Full House (`functions.bin` + `crew.json`):**
   - Register in `data/bmcompanion/crew.json` (APPEND ONLY — never reorder existing slots!).
   - Patch `p58/count`, `p98/count`, `p282/rows`, `p282/ask/<key>`, and `p282/call` (remember: `p282/call/*` clears `bm.menu` to `0` and does NOT pop open the summoned follower's menu!).
   - Check `isCrewFull` across `Crew.mine`, `OwnShadow`, `OwnElite`, `WorldEnd`, `CeruleanMaw`, and any newer native followers.
4. **Menus, Rat Pack, Wheel, Rooms, Dex, & Safety Hooks:**
   - **Button codes:** Pick an unused range in `bm_build/BUTTON_CODES.md` (`CeruleanMaw` uses `100940..100962`; next free block starts at `100970+`) and wire in `Ui.java` (`trigger` & `wheel`).
   - **Lifecycle & Sync:** `BMCompanion.java` (`init` + admin test command), `Glue.beforeSend` (`syncParts`), `DisplayLifeMixin` (60 FPS client animator), `FollowerPreview.java` (part tag pickup).
   - **Partner Wheel / Rat Pack / Send All Home:** `Tethers.java`, `ChaosGem.appendPartnerRow`, `Crew.java` (`home_all`), `CallFunctionMixin.java` (`p179/w/sendall`).
   - **Interactions:** Right-click = Sit/Follow (MUST call `Duel.blockSit(w)`!), Shift+Right-click = Pet, Middle-click = `Front.java` Menu, Feed = themed treats; bypass `Touch.java` if handled natively.
   - **Persistence & World Integration:** `Bonds.noteMet` + `minutesTogether++` (for accurate "Together" days), `Dex.java` (`owns`, `isOut`, `hasShiny`), `dex.json` entry with computed 3D `"fit": [cx, lift, cz, tall]`, `Rooms.java` (named + `spawnRoomHost` + `discardRoomHost`), `Essences.java` (revive + display name), and `Duel.java` (`with`, `honors`, `hit`).
5. **Mandatory Claude Parity (Bond Rewards, Advancements, Duos/Trios, Room Life & Shiny Charm):**
   - **Advancements:** Add `data/bm/advancement/story/<key>_friend.json`, `data/bm/advancement/story/shiny_<key>.json`, and duo/trio `pair_lg_*` / `trio_lg_*` advancements.
   - **Duo & Trio Bonds (`Ensemble.java` + `legend_bonds.txt`):** Register at least one Canon-accurate duo (and trio where fitting) with buffs, combo attacks, meet banter, and idle chatter.
   - **Full Bond Milestone Ladder (`Hearts.java` + `hearts_4.txt` + `Match.java` + `Bond100.java` + `Heirlooms.java`):**
     - **Bond 6 (Kindred):** Keepsake item + passive effect + heartfelt letter (`hearts_4.txt` `k:` line, automatically Rat Pack Passives-compatible & recoverable via `/bmcompanion keepsake <key>`).
     - **Bond 12 (Devoted):** Combat Synergy aura (`Hearts.giftsExtra`).
     - **Bond 18 (Soulbound Framed Portrait):** `bm:portrait_<key>` 3D wood+gold framed Painting item (`Place in an Item Frame to display.`).
     - **Bond 24 (Second Wind):** Once-per-day emergency heal + absorption.
     - **Bond 30 (Eternal Matching Cosmetic):** `bm:match_<key>` 3D wearable player cosmetic registered in `match.json` & `MatchLayer.java`.
     - **Bond 100 (Heirloom):** `bm:hl_<key>` indestructible usable heirloom registered in `Bond100.java` + `Heirlooms.java`.
   - **Room Life & Item Frame Wall:** Add entries to `hobbies.txt`, `furnish.txt`, `furnish_own2.txt`, `treats.txt`, plus Chibi & Golden Dolls sold by Cecil in `Offerings.java`.
   - **Shiny Costume Unlock (`ShinyCharm.java`):** **NEVER** add random on-summon shiny rolls or shop/gem buy buttons for shinies. All shinies unlock exclusively via right-clicking the follower with a **Shiny Charm** (`bm:shiny_charm`, dropped by 1-in-500 Shiny Overworld Mobs, rare Heist completions, and Dread Shadow / Elite Vorn / Apex Shadow victories). Implement `unlockShiny(ServerPlayer p)`, add `sp` shiny preview parts to `dex.json`, and add Canon shiny chatter lines to `ShinyCharm.java`.
6. **Verification:**
   - Compile BOTH `compileJava` AND `compileClientJava`.
   - Run static model/texture/advancement audit (`0` errors).
   - Boot-test the packaged JAR on the headless Fabric 26.4 server (`exit_code=0, errors=0`).
   - Commit & push ALL code, `*_art.py` generators, portraits, and doc updates to GitHub.
