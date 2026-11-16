# UI Screens: Draft v0.1

> **Engine switch (17 November 2026):** the Fight screen shows 4 AP, HP with physical and spell armour, statuses and each art's mechanic (StatusView), skills from the 8-skill loadout, Guard, 1-AP items, flee and auto-battle; the Character tab the 7 v0.5 attributes; the Arts tab the 11 arts. Protective Qi, Qi, the basic attack and reaction plans are gone (`30-engine-switch.md`, stage 5).

What each screen shows and does. The UI talks to the API in `16-save-and-data.md`; this doc is the contract for what it needs. Layouts are suggestions.

## Screens

| Screen | When | Shows | Actions |
|---|---|---|---|
| **Worlds** | After sign-in | The user's worlds (up to 3): name, current life number, the character's realms, age, region | New world, continue, delete |
| **Starting options** | A new world, or after reincarnation | 3 options (`07-death-and-reincarnation.md`): origin, spirit roots, constitution, starting region, item; past-life insight to pick | Pick one; pick the insight branch |
| **Main** | Most of the time | The scene text, the region, the day and age, a compact character bar (HP, Qi, realms, injuries) | The actions available here (`00-overview.md`, The core loop) |
| **Event** | An event is open | The narrated scene and the choices; a choice's check shows its chance ("Physique check, about 60%") | Pick a choice |
| **Fight** | A fight is open | Both sides with HP, Protective Qi, Qi, statuses; AP left; the round log; whose turn | Skills, the basic attack (named for the weapon: "Sword attack", "Unarmed attack"), items (3 per fight), Flee, the reaction plan (templates and rules), auto-battle in normal fights, companion stances (`25-player-choices.md`); a Prepare screen before known fights |
| **Map** | Opened from Main | The region graph (`12-world-map.md`): tiers, roads with days, controllers, known locations, teleport arrays. Three zoom levels (region, continent, world); fog on uncharted slots (`21-ai-discovery.md`) | Travel, teleport, sea voyage |
| **Character** | Opened from Main | Stats and shares, derived values, both roots with modifiers, branches with levels and forks, perks, titles, cultivation progress, impurities, karma | Set the stat focus or spend banked points, spend branch points (or an auto rule), choose forks (`25-player-choices.md`) |
| **Skills** | Opened from Character | Every skill with AP, cost, cooldown and upgrades; the skill slots (`03-realms-and-levels.md`) | Set the loadout, 3 presets (`25-player-choices.md`) |
| **Inventory** | Opened from Main | Gear slots, artifacts, consumables, materials, stones, storage ring space | Equip, bind, use, drop |
| **Crafting** | At a place with your tool | Known recipes, materials, the score and its parts, the chance of each grade | Craft, pick a bonus from 3 |
| **Shop / auction** | In a town or city | Goods with prices (`17-economy.md`), your stones and standing | Buy, sell |
| **Sect** | As a sect member | Rank, contribution, missions, the treasury, the library, your master and companions | Take a mission, spend contribution, ask for a protector |
| **People** | Opened from Main | Named NPCs you know: cards with realm, faction, affinity, facts; rivals marked | View a card |
| **Chronicle** | Opened from Main | The scene history of this life, and summaries of past lives | Read, page |
| **Secret realm** | Inside one | The zone's node map, days left, rival parties seen, what you've found | Choose the next node, leave at an exit |

## Rules for the UI

- **Show the numbers.** Chances, costs and damage are shown, not hidden ("Show calculation" opens the breakdown, `05-combat.md`).
- **Big numbers** use short formats: 1.2K, 3.4M (`03-realms-and-levels.md`).
- **One open thing at a time:** while an event or a fight is open, Main is replaced by it (the API refuses other actions).
- **Narration loads after the result:** the engine result shows at once as plain text, and the narrated text replaces it when ready, so the AI never makes the player wait.
- **Death is final:** a death screen shows the cause, the life's summary and its merit, then leads to Starting options.

## Where it lives

In **ng-ui**, the existing Mythrift front end (Next.js and Mantine), under its own route `/xianxia`, with the same sign-in as ng's game and story modes. No new app, server or login: the API is already in ng-api under `/xianxia/...`.

## First playtest (15 November 2026)

A first life played in the browser (a world, the opening, First Steps, a fight, exploring, a breakthrough, the map, sect, market and people). Fixed after it:
- A narrated scene keeps its plain line under the prose, so outcomes and numbers stay visible.
- The fight log hides the seed and each hit's formula behind **Show calculation**.
- The map places regions at fixed positions, so roads no longer cross other regions.
- Meditation sits above exploring and the roads.
- An open event shows its choices under "What do you do?" instead of repeating its text from the log.
- The market shows one row per item with a button per grade.
- Gear adds about 12% to a specialised character, not 2%; fixed NPCs have their own ages and realms.

Open after it: the Dao Heart share of a focused character is small (Essence 93 against Dao Heart 5 after one realm), so heart demon checks fail most of the time; event fights keep their story's count of enemies, so a Lv 1 character who picks a fight with two peers loses.

## Layout (16 November 2026)

The UI follows the "Cultivation Path" prototype the user preferred over the first build:
- **Header:** the 修 seal, the world's name, who is living it, and chips for the date, age against lifespan, spirit stones, an injury and a death fight. The narrator toggle sits there too.
- **Sidebar (left):** both roots with realm, layer, progress and speed, the breakthrough chance at the peak, which root to cultivate into, and the vitals (realm, roots, branch points, stones, karma, impurities, sect, region).
- **Tabs (right):** Journey (the latest scene, its choices or the action cards, roads, the region's shops, the chronicle newest first), Character (stats with their focus share, branches, gear and what you carry, with use, equip and sell), Map (click a neighbouring region to travel), People, and Sect (only for a member).
- **Fight:** replaces the tabs. Enemies are cards you tap to target; then the AP diamonds, your vitals, the skills as cards, End turn, Auto-battle, Flee, and the log.
- Light palette by default, dark when ng-ui is dark. Fonts: Marcellus, Inter, JetBrains Mono and Ma Shan Zheng for the seal.

The Map, People, Sect and Shop modals are gone; only the stat focus editor is still a modal.

## Open questions

- Mobile layout: the fight screen needs the most room.
- Art: portraits for NPCs (the portrait style in use for ng could be reused) or text only.
