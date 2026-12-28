# Design Plan — Town Venues & Follower Economy (Patch Mod)

> [!NOTE]
> Delivered as a **standalone Fabric patch mod** (`bmvenues` / `BlackMarket_Venues`) on its **own GitHub branch** (`venues-economy`) and copied to `C:\Users\micah\Downloads\`. Depends on `BlackMarket_Companion`, keeps **zero new vanilla registry entries**, and merges cleanly into `net.blackmarket.companion.life` once playtested.

---

## Confirmed Decisions
- **Work-station outputs:** **Vanilla items only** (no free pack gear/curios bypass).
- **Unloaded venue chunks:** Queue up to **1–2 shift deposits** safely and drop them into the station chest when the chunk next loads (never overflows).
- **Currency (Anti-Cheese):** Surplus materials sold by followers cost **Black Market Tokens, Medallions, and Trophies** — keeping vanilla grinding meaningful.
- **Hard weekly work-day cap:** Max **3 work days per week per follower** (4 rest/social/hobby days guaranteed — prevents overworking & resource hoarding).
- **Bond Cap → Level 100:** Keeps all existing rewards (Lv 6 Kindred keepsake, Lv 12 Devoted combat synergy, Lv 18 Soulbound framed self-portrait, Lv 24 Legendary daily Second Wind, Lv 30 Eternal Matching cosmetic) and adds:
  - **Lv 60 — Diamond Follower UI Frame**
  - **Lv 85 — Netherite Follower UI Frame**
  - **Lv 100 — Special Per-Follower Ultimate Prize** (to be finalized with the owner; vanilla-safe!)
- **Git & Delivery:** Separate GitHub branch `venues-economy` + zip copied to `C:\Users\micah\Downloads\`.

---

## 1. Standalone Patch Mod Architecture

```text
bm_build/venues_mod/  (branch: venues-economy)
├── src/main/resources/fabric.mod.json        # depends on blackmarket_companion
└── src/main/java/net/blackmarket/venues/
    ├── BMVenues.java                         # Fabric entrypoint, /bmvenues command, tick hook
    ├── VenueData.java                        # Persisted JSON (world/data/bm_venues.json)
    ├── Venues.java                           # Renamed item-frame designation, scan & schedule
    ├── VenueMenu.java                        # Dialog UI (frame click & Room Directory link)
    ├── Economy.java                          # Town Coin wallets, BM token/medallion/trophy exchange
    ├── WorkStations.java                     # Capped shifts (max 3/week), vanilla deposits, catch-up
    ├── Centerpiece.java                      # Player-built Town Centerpiece holiday gatherings
    └── VenueScenes.java                      # Ambient chatter, news hooks, venue routines
```

---

## 2. Official Venue Types (Renamed Item in Item Frame)

| Venue Type | Trigger Names (case-insensitive) | Suggested Item Icon | Peak Hours / Role |
|---|---|---|---|
| **Café / Coffee Shop** | `Café`, `Cafe`, `Coffee Shop`, `Bakery` | Cookie / Bottle / Cake | Morning (`0–6000`) — barista, cozy sips, morning gossip, small tips. |
| **Restaurant / Tavern** | `Tavern`, `Restaurant`, `Inn`, `Bar`, `Pub` | Steak / Barrel / Stew | Evening/Night (`11000–18000`) — cook, toasts, stories, jukebox dances. |
| **Follower Shop** | `Shop`, `Store`, `Market`, `Stall` | Emerald / Gold Ingot | Daytime (`1500–11500`) — trades surplus goods for **BM tokens, medallions, & trophies**. |
| **Mine / Quarry** | `Mine`, `Quarry`, `Forge`, `Smithy` | Pickaxe / Raw Iron / Anvil | Assigned Work Days (max 3/week) — deposits vanilla ores/stone. |
| **Lumber Camp** | `Lumber`, `Sawmill`, `Woodshop` | Axe / Oak Log | Assigned Work Days (max 3/week) — deposits biome logs/sticks/saplings. |
| **Church / Sanctuary** | `Church`, `Chapel`, `Sanctuary`, `Shrine` | Bell / Candle / Book | Morning & Sundays — pews, `pray` gesture, candles, comforting sick followers. |
| **Town Centerpiece** | `Centerpiece`, `Plaza`, `Town Tree`, `Statue`, `Square` | Beacon / Sapling / Armor Stand | **Holiday gatherings, New Year countdowns, festivals, birthday parties, group photos!** |
| **Florist / Greenhouse** | `Florist`, `Greenhouse`, `Garden`, `Flower Shop` | Flower / Moss / Sapling | Daytime — flowers, moss, dyes, seasonal bouquets (Emma & Ava favorites). |
| **Library / Learning Center** | `Library`, `Study`, `School`, `Learning Center`, `Archive` | Book / Lectern / Quill | Standalone **or inside an existing building** — quiet reading, writing notes, studying, town history. |
| **Kitchen** | `Kitchen`, `Pantry`, `Cookhouse`, `Mess Hall` | Smoker / Cauldron / Bread | Standalone **or inside an existing building** — cooking routines, meal prep, snack runs, dishwashing. |
| **Bathroom / Outhouse** | `Bathroom`, `Restroom`, `Washroom`, `Outhouse`, `WC` | Cauldron / Lever / Bucket | Standalone **or inside an existing building** — uses existing `Care` `loo` / `clean` / `teeth` routines cleanly! |
| **Bathhouse / Spa** | `Spa`, `Bathhouse`, `Hot Spring`, `Onsen` | Water Bucket / Candle | Relaxation days, ties into `FootSpa` routines & clears `tired` moods. |
| **Post Office / Notice Board** | `Post Office`, `Mail`, `Notice Board` | Paper / Map / Chest | Collect wrapped gifts from friends, read town news recaps, deliver room-to-room notes. |
| **Amphitheater / Stage** | `Stage`, `Amphitheater`, `Theater`, `Hall` | Jukebox / Note Block / Lantern | Evening performances, music recitals, dances, group cheers. |

> [!TIP]
> **Nested Sub-Rooms:** A `Bathroom`, `Kitchen`, or `Library` frame placed inside another venue (or a large home) registers as its own **sub-zone** linked to the parent building — so followers inside a Tavern can duck into its attached Kitchen or Bathroom naturally without breaking the parent venue scan.

---

## 3. Economy & Anti-Cheese Rules
- **Internal Town Coins** (virtual, per `owner|key`) handle everyday follower-to-follower fun (café tips, church charity, small room gifts, news chatter).
- **Player Shop Purchases** of surplus materials require **BM Tokens, Medallions, or Trophies** (never free emeralds/coins bypass).
- **Work-Day Cap:** Hard limit of **3 scheduled work days/week per follower**. Assigning a 4th day is blocked in the UI with a friendly message (*"Emma already has 3 shifts this week — give her some rest!"*).
- **Unloaded Catch-Up Cap:** Maximum **1–2 queued shift deposits** per venue while chunks are unloaded.
- **No Debt / No Penalty:** Followers never go negative or lose gear if you're away adventuring.

---

## 3b. Dynamic Venue Rules (Bathrooms, Churches & Pop-Up Stalls)

- **Bathroom / Outhouse Occupancy & Multi-Stall Awareness:**
  - Scans doors/trapdoors/cauldrons/levers to count available **stalls** (default `1` for an outhouse or single bathroom).
  - Tracks live occupied slots (`Map<String, Set<UUID>>`).
  - If all stalls are **occupied**, arriving followers wait politely outside or turn back with a quick reaction line (*"Oops, someone's in there!"*) instead of barging in.
  - Multi-stall restrooms support concurrent followers cleanly and always release a slot on finish, interrupt, or chunk unload.
- **Church Donations & Community Storage:**
  - Designated chest/barrel serves as both the **collection box** (generous followers donate Town Coins) and **community storage** (spare bread, soup, torches, wool, or vanilla tools shared for newcomers and unwell residents).
- **Pop-Up Shops & Market Stalls:**
  - Lightweight outdoor stall designation with just a renamed item frame near a barrel/chest/table — **no full enclosed walls/roof required**.
  - Great for seasonal or market-day stalls; packs up neatly when the shift ends or it starts raining.

---

## 4. Bond 100 Progression & UI Frames
- Keep all existing milestones intact:
  - **Lv 6:** Kindred keepsake
  - **Lv 12:** Devoted combat synergy
  - **Lv 18:** Soulbound framed self-portrait (`minecraft:painting` + `ITEM_MODEL`)
  - **Lv 24:** Legendary daily Second Wind
  - **Lv 30:** Eternal Matching cosmetic
- Add new endgame tiers:
  - **Lv 60:** **Diamond** follower HUD/UI frame
  - **Lv 85:** **Netherite** follower HUD/UI frame
  - **Lv 100:** Special per-follower **Ultimate Prize** (e.g., unique heirloom keepsake / pedestal trophy / custom framed masterwork — vanilla-safe!)

---

## 5. Rollout Milestones
1. **Milestone 1 — Scaffold + Registration:** Create `venues-economy` branch, standalone `bm_venues` project building against `BlackMarket_Companion-4.1r.jar`, renamed item-frame designation for all core venues + **Town Centerpiece**, `bm_venues.json` persistence, `/bmvenues` command, and `VenueMenu`.
2. **Milestone 2 — Work Stations & Economy:** Weekly 3-day hard cap, vanilla resource deposits, 1–2 shift unloaded catch-up queue, Town Coin wallets, and **BM Token/Medallion/Trophy** player shop register.
3. **Milestone 3 — Café, Tavern, Church & Centerpiece Gatherings:** Scheduled visits, holiday/festival gatherings at the Town Centerpiece, `News` chatter, and cross-player shared-venue friendliness.
4. **Milestone 4 — Bond 100, Diamond & Netherite Frames + Lv 100 Prizes:** Raise max bond 30 → 100, add Diamond & Netherite follower UI frames, and implement the Lv 100 per-follower reward.
5. **Milestone 5 — Merge into Main Mod:** Fold `net.blackmarket.venues` cleanly into `BlackMarket_Companion` once live-tested.

---

## Voice & Lore Constraints
- **Emma (21), Celi (22), Leo (22):** keep existing personalities.
- **Leo:** short lines (<8 words, no jokes).
- **Animal followers & Gem of Creativity:** parenthetical action text only (never spoken dialogue).
