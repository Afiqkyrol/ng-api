# Build Plan: Draft v0.1

> **Engine switch (17 November 2026):** the old engine (`battle/engine`, `battle/sim`) is deleted; fights run on `battle5/` (`30-engine-switch.md`). The rows below that point at `battle/` are history.

The order to build the game in, from the battle engine that exists to a full first continent. Each milestone ends with something that runs and is tested. The design docs are listed in `00-overview.md`.

## Where it stands

| Done | Where |
|---|---|
| Battle engine: AP rounds, damage, statuses, reactions, summons, Protective Qi | `games/xianxia/battle/engine/` |
| Battle content: the first 7 branches (Sword, Fire, Lightning, Ghost, Iron Body, Blood, Fist); all 30 now (below) | `src/main/resources/games/xianxia/` (`skills.json`, `branches.json`, `rewards.json`) |
| Simulation and report: duels, groups, power table | `games/xianxia/battle/sim/` (`05-combat.md`, Battle simulation) |
| Design docs 00–28, both roots, all 30 branch files | `docs/games/xianxia/` |
| **Milestone 2: a life that cultivates.** Worlds and lives (`V35__xx_worlds.sql`), starting options, meditation in cycles, major breakthroughs (to realm 3), injuries, branch points, stat focus, old age; the API (`api.md`) | `games/xianxia/world/life/`, `service/`, `controller/` |
| **Milestone 1, part: the replay controller.** Fights stop for the player's moves and resume by replay | `battle/engine/` (`Move`, `ReplayController`, `Battle.play()`) |
| **Milestone 4: map, exploring, fights.** The 7 tier 1–2 regions and roads, the tier 1–2 roster, exploring, travel, fights through the API, defeat and loot | `world/explore/`, `regions.json`, `bestiary.json` |
| **Milestone 5, most of it: events and NPCs.** The event engine, the tier 1 events, origin openings, First Steps, named NPCs with facts | `world/event/`, `events/`, `names.json` |
| **Milestone 8: death and reincarnation.** Death fights, escapes, merit, insight, legacy sites, NPC ticks | `world/life/Reincarnation`, `world/event/NpcTicks` |
| **Milestone 7: the narrator.** Narrated scenes on request, usage per world | `world/narrate/Narrator`, `V36__xx_narration.sql` |
| **Milestone 3: a progression simulation.** Bots play lives through the service; realm timings, breakthroughs, fights and income per realm | `src/test/.../sim/ProgressionSimulationTest` |
| **Milestone 6: items, shops, sects.** Items and prices, shops, pills, gear in fights; two sects with ranks, missions and treasuries | `world/item/`, `world/sect/`, `items.json`, `shops.json`, `sects.json` |
| **UI (ng-ui `/xianxia`):** Worlds, Starting options, Main, Character, Map, Fight, Event, People, Shop, Inventory, Sect | ng-ui |
| In the battle engine and simulation: Water and Wood (Wet, Slow, Entangled; Shock, Quench, Wildfire) | `skills.json`, `rewards.json`, `sim/builds.json` |
| **All 30 arts in the battle engine (Nov 2026)**: the 6 other elements, 8 Body and 7 Qi branches with their statuses and reactions (Chill, Frozen, Blind, Corrosion, Poison, Fear, Charm, Sleep; Shatter), stealth, clones, forms, talisman uses, arrays, songs, puppets and beasts. Every art's Lv 10 perk, both forks at Lv 20 and Lv 40 (all 120 Lv 40 paths), and the forked Lv 24, 28 and 56 rewards follow its branch file; where the engine can't take a line word for word, the file says how it plays | `skills.json`, `rewards.json`, `forks.json`, `branches/` |
| **Milestones 9 and 10:** crafting and Formation crafting, the Sunken Palace and the other secret realms (Sword Tomb, Generals' Tombs, Rift Fragments), tiers 3–6, the big sects, tribulations and Ascension; companions. (The 30 fixed hybrids were built, then removed on 14 November 2026: arts combine freely, `01-paths-and-branches.md`, Combining arts) | `world/item/`, `world/realm/`, `recipes.json`, `secret_realms.json`, `regions.json` |
| **Balance (Nov 2026):** every art has realm 1, 3 and 6 simulation builds; `--fork1 B` and `--fork2 B` measure the other paths (`05-combat.md`). Milestone 1's 0.75–1.35 power spread is for the fighting arts; the crafting arts (Alchemy, Artifact Refining, Talisman, Formation) are measured but held to it only once crafting gives them their worth. Met for every fighting art's main path but Fire at realm 1 (1.37); Spear's, Staff's and Wind's area and counter paths sit at 0.71–0.74 in duels (`05-combat.md`, Power spread) | `battle/sim/` |

## Milestones

| # | Milestone | Contents | Done when |
|---|---|---|---|
| **1** | **Battle ready for play** (companions in the simulation: done Nov 2026, `05-combat.md`) | Balance backlog items 1–3 (`05-combat.md`); companions in the simulation and the boss tested as a party fight; the replay controller (`16-save-and-data.md`, Fights by replay) | The simulation's power spread is inside 0.75–1.35 at realms 1, 3 and 6; a fight can stop for player input and resume by replay with the same result |
| **2** | **A life that cultivates** | Flyway migration for the `dt_xx_` tables; worlds and lives; starting options (`08-origins-and-roots.md`); time and meditation; layers, stat points and branch points; major breakthroughs and injuries (`06-progression.md`); the first API endpoints; plain text only | A new world can be made, a character picked, and meditated to realm 2 through the API, with tests |
| **3** | **A progression simulation** | A tool like the battle simulation that plays a life with a simple policy (meditate, explore, buy) and reports days per realm, stones, deaths | It reports realm timings and income per realm, used to tune `06-progression.md` and `17-economy.md` |
| **4** | **Map, exploring, fights** | `regions.json` for tiers 1–2 (`12-world-map.md`); travel; encounter rolls; fights through the API; defeat and injuries; loot | A character can travel the south, fight, lose, heal and come back stronger |
| **5** | **Events and NPCs** | The event loader and runner (`13-events-and-narrator.md`); about 40 tier 1 events; NPC generation, cards, facts, monthly ticks and rivals (`15-npcs.md`) | Exploring tier 1 regions shows events with choices and checks; NPCs remember the player |
| **6** | **Items, shops, sects** | Items and gear (`09-items-and-equipment.md`); shops and prices (`17-economy.md`); Green Reed Sect and Jade Spring Sect with ranks, missions, contribution, manuals (`11-sects-and-factions.md`); companions in play | A character can join a sect, take missions, buy gear and learn a branch from a manual |
| **7** | **The narrator** | The narrator on the same provider setup as ng's game mode; scenes narrated after the result; AI usage tracking (`dt_xx_ai_usage`) | Events and big fights are narrated; the cost per day of play is measured |
| **8** | **Death and reincarnation** | Death fights and escapes, old age, merit, past-life insight, the 16-year jump with NPC ticks, legacy sites (`07-death-and-reincarnation.md`) | A life can end and the next one starts in a changed world |
| **9** | **Crafting and the Sunken Palace** | Recipes and quality rolls (`10-crafting.md`); the Sunken Palace (`14-secret-realms.md`) with rival parties | A crafter can make and sell items; the secret realm opens on schedule and can be run |
| **10** | **The whole first continent** | Regions of tiers 3–6, the big sects, Heaven's Rift and the final tribulation; the UI (`18-ui-screens.md`) | A life can go from mortal to Ascension |

**First playable:** milestones 1, 2, 4 and 5 in tier 1: a character who cultivates, explores the south, fights and meets events, in plain text.

**UI along the way:** the UI is built in ng-ui at `/xianxia` (`18-ui-screens.md`), a screen at a time as each milestone's API lands, rather than all at milestone 10: Worlds, Starting options, Main and Character after milestone 2; Map and Fight with milestone 4; Event with milestone 5. Plain and functional first; the look comes later. **Done:** Worlds, Starting options, Main and Character, then Map and Fight, then Event and People, then Shop, Inventory and Sect (ng-ui `/xianxia`).

**Milestone 4 done:** `regions.json` (the 7 tier 1–2 regions and their roads) and `bestiary.json` (`22-bestiary.md`, As built); exploring and travel with encounter rolls; fights through the API by replay; defeat with injuries and lost stones; wins with cultivation and loot (`api.md`). Discoveries, meetings and story events are quiet days until milestone 5; bosses wait for boss scripts.

**Milestone 8 done:** death fights and escapes, old age with its warning, merit, past-life insight, the Dao Heart carried, legacy sites, and NPCs that age, grow and die in yearly ticks through the 16 years between lives (`07-death-and-reincarnation.md`, `15-npcs.md`, As built). Also fixed: `Rng` now scrambles its seed (neighbouring seeds gave nearly the same first roll, so each action's first roll followed the last one's).

**Milestone 7 done:** the narrator (`13-events-and-narrator.md`, As built): event outcomes, breakthroughs, deaths and elite fights narrated on request after the result, on game mode's provider, with usage kept in `dt_xx_ai_usage` (V36). Measured at about $0.00035 a scene. Not yet: narrating meetings and discovered places, the card for an AI-discovered place (`21-ai-discovery.md`).

**Milestone 3 done:** the progression simulation (`26-pacing.md`, The progression simulation): bots play lives through the service and report realm timings, breakthroughs, fights and income per realm. It changed two rules (the heart demon's Dao Heart loss, pills below your realm).

**Milestone 6 done:** items, prices and shops (`09`, `17`, As built), pills outside fights with impurities and tolerance, gear in fights, and the Green Reed and Jade Spring sects with ranks, missions and treasuries (`11`, `27`, As built). Left for later: fight items, gear bonuses and accessories, crafting (milestone 9), companions.

**Milestone 5 progress:** the event engine (`world/event/`), 69 events (45 that exploring finds in tier 1, and 24 openings, chain steps and follow-ups) with the Red Ore chain (`23-tier1-content.md`, As built), origin openings and First Steps steps 1–5 (`28-first-hour.md`, As built), and named NPCs who keep facts about you (`15-npcs.md`, As built). Still to do: NPC generation beyond names, monthly ticks and rivals.

**Milestone 1 progress:** the replay controller is done (`16-save-and-data.md`, Fights by replay). Balance backlog items 1–3 and companions in the simulation are still to do.

## Content still to write

These run alongside the milestones; each branch file follows the pattern in `01-paths-and-branches.md`, and each is added to the simulation as it's written.

| Content | Count | Needed by |
|---|---|---|
| Events | Tier 1 written (`23-tier1-content.md`, 49 templates); about 6 per region for tiers 2–6 | Milestones 5 and 10 |
| First hour | Designed (`28-first-hour.md`); still to write in full: 3 First Steps versions, 9 origin openings, 9 heart demon texts | Milestone 5 |
| Progression simulation | One tool: plays the wild meditator, the hermit and the good player (`26-pacing.md`) and checks their ages | Milestone 5 |
| Enemy templates | Tiers 1–2 written (`22-bestiary.md`); tiers 3–6 with their content packs | Milestones 5 and 10 |
| Recipes, items, names, traits | Tiers 1–2 items and recipes written (`24-item-catalog.md`); names and traits still to write | Milestones 5, 6 and 9 |

## Rules while building

- Every milestone keeps the battle simulation passing and its report in range.
- Content stays in JSON; code reads it, so new content doesn't need code changes.
- The world engine calls the battle engine, never the other way round (`16-save-and-data.md`, Code layout).
- Design changes go into the docs in the same commit as the code that follows them.
