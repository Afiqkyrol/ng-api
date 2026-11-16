# Xianxia Game: Overview, Draft v0.1

A single-player cultivation game: one life at a time, from a weak mortal toward Ascension, in a world that remembers your past lives. This doc covers what the game is and what the player does; the systems are in the numbered docs below. All numbers are placeholders.

## Format

- A web game inside Mythrift, like ng's game mode (`../ng/00-overview.md`).
- **Game code `xianxia`:** the package is `com.cerouno.mythrift.games.xianxia` (the battle engine is already there), URLs are under `/xianxia/...`, and tables are named `dt_xx_...` (`../../README.md`, Adding a game).
- The screen shows text with UI panels: map, character, inventory, and the fight screen.

## Engine and AI

- **The rules engine decides everything:** fights (`05-combat.md`), rolls, rewards, events, time.
- **The AI only narrates:** it turns results into prose and dialogue, as ng's game mode does. It can't change the rules or invent loot.
- If the AI fails, the game still runs with plain text.
- **Events come from written templates** (`13-events-and-narrator.md`), filled in with generated NPCs and places (`08-origins-and-roots.md`: NPCs use the same generator as the player).

## The core loop

You're always somewhere on the map. Each step you choose an action:

| Action | Time | What it does |
|---|---|---|
| **Meditate** | Days, by choice | Cultivation (`06-progression.md`) |
| **Explore** | 1 day | An encounter in the current region (below) |
| **Travel** | Days per region | Move on the map |
| **Sect mission** | By mission | Contribution, standing (`11-sects-and-factions.md`) |
| **Craft** | By item | Pills, gear, talismans, flags (`10-crafting.md`) |
| **Trade** | None | Shops, auctions (`09-items-and-equipment.md`) |
| **Rest** | Days | Heal injuries (`06-progression.md`) |
| **Break through** | 1 day (retreats: 3) | A major breakthrough attempt (`06-progression.md`) |

Most actions take days, and your age keeps going up (`07-death-and-reincarnation.md`, Time system). Every choice weighs getting stronger now against the time left in this life.

## The world

- The world is a **map of regions**, each with a **danger tier from 1 to 6** (the item tiers, `09-items-and-equipment.md`).
- Regions hold towns, sects, beast lands, ruins and spirit veins.
- **Nothing is locked:** a realm 1 cultivator can walk into a tier 5 region and die there.
- The first life starts on one continent (`12-world-map.md`); more open up in later lives or through events (a teleport array, a sea voyage).

## Exploring

Exploring rolls one encounter from the region's tier, adjusted by your Fortune (`02-stats.md`):

| Encounter | What happens |
|---|---|
| **Fight** | Enemies sized by the threat budget (`05-combat.md`, Encounters) |
| **Gathering** | Materials of the region's tier (`10-crafting.md`) |
| **Discovery** | Herbs, a hidden cave, a ruin entrance, a legacy site from a past life (`07-death-and-reincarnation.md`) |
| **Meeting** | An NPC: a rival, a merchant, a sect recruiter, someone in trouble |
| **Story event** | A written event: a choice with consequences for standing, karma or loot |

Higher Fortune makes discoveries and good meetings more likely.

## Secret realms

- **Timed dungeons** that open every few years (placeholder: every 5–10 years, each for a set time).
- A run is a **chain of fights and choices** with big treasures: inheritances, rare manuals (`11-sects-and-factions.md`), breakthrough materials.
- Every sect sends disciples, so **rivals** are inside too: some help, most compete, some kill.
- They're the big moments of a life, and a reason to plan: be strong enough when the realm opens.

## Goals

- There's **no fixed ending**. Each life sets its own goals: ascend, take revenge, found a sect, find a lost master, protect a clan.
- **Ascension** is a life's victory: a root at Lv 60 and the final tribulation passed. It gives the most past-life merit (`07-death-and-reincarnation.md`), and the next life may meet the legend you left behind.

## Docs

| Doc | Covers |
|---|---|
| `01-paths-and-branches.md` | Roots, branches, the branch level pattern, combining arts |
| `02-stats.md` | Stats, derived values, shares, resistances |
| `03-realms-and-levels.md` | Realms, layers, what a layer gives, breakthroughs |
| `04-skills.md` | Skill rules, attack values, actions |
| `05-combat.md` | AP rounds, damage, statuses, encounters, the simulation, the balance backlog |
| `06-progression.md` | Cultivation sources, cost per layer, breakthrough chance, injuries |
| `07-death-and-reincarnation.md` | Death, escapes, what carries over, the time system |
| `08-origins-and-roots.md` | Spirit roots, body constitutions, origins |
| `09-items-and-equipment.md` | Tiers, grades, slots, consumables, money |
| `10-crafting.md` | The crafting branches, recipes, materials, the quality roll |
| `11-sects-and-factions.md` | Factions, sect ranks, manuals, standing, karma, companions |
| `12-world-map.md` | The first continent: regions, roads, factions, the Sunken Palace |
| `13-events-and-narrator.md` | Event templates, checks and outcomes, when the AI narrates and what it gets |
| `14-secret-realms.md` | Entering, zones and nodes, trials, rival parties, the Sunken Palace |
| `15-npcs.md` | Named and unnamed NPCs, generation, cards, off-screen growth, rivals, companions |
| `16-save-and-data.md` | Saves, tables, fights by replay, content files, code layout, API outline |
| `17-economy.md` | Prices, services, income, the stones-versus-cultivation trade-off |
| `18-ui-screens.md` | Every screen, what it shows and does, UI rules |
| `19-build-plan.md` | Milestones from the battle engine to the full first continent; content still to write |
| `20-setting-and-tone.md` | Lore, history, the Wheel of Samsara, tone pillars, narrator voice, names, glossary |
| `21-ai-discovery.md` | AI-made places and events; the infinite frontier; living generated sects; engine skeleton, AI card |
| `22-bestiary.md` | Enemy kinds, beast orders, the template format, beast skills, the tier 1–2 roster, elites, the first bosses, drops |
| `23-tier1-content.md` | Tier 1 locations, encounter tables, 49 events, the Red Ore chain, the lore drip |
| `24-item-catalog.md` | Tier 1–2 gear, accessories, pills, every realm's breakthrough items, materials, origin items, shop stock, basic recipes, named items |
| `25-player-choices.md` | Stat focus, branch points, forks, loadout presets, the Prepare step, the reaction plan builder and templates, auto-battle, companion stances, long actions |
| `26-pacing.md` | Cultivation cycles and calendar time per realm, revised lifespans, three sample players, real play time targets, progress gates, the yearly world tick |
| `27-sect-missions.md` | Mission board and 10 mission types, duties and seclusion leave by rank, treasury prices, sect wars, the Green Reed and Jade Spring sects |
| `28-first-hour.md` | The prologue, 3 first-life starts, the First Steps chain, origin openings, hints, Paths ahead, the first breakthrough |
| `29-abodes-founding-and-lords.md` | Cave abodes on spirit veins, founding a sect, companion bonds by affinity, live auctions and artifact spirits, Region Lords |
| `branches/`, `roots/` | Every branch and both roots, level by level |

## Open questions

