# World Map: Draft v0.1

The first continent: its regions, roads, factions and how it changes. The core loop and exploring are in `00-overview.md`. All names and numbers are drafts.

## Map shape

- The world is a **graph of regions** joined by roads. Each road takes **1–5 days** (the time system, `07-death-and-reincarnation.md`).
- **Each region has one danger tier** (1–6, the item tiers in `09-items-and-equipment.md`). Danger rises from the south coast toward the centre and the north.
- **Nothing is locked:** any road can be taken at any realm.
- **Teleport arrays** in a few cities link to each other: no travel time, for spirit stones (`17-economy.md`, Services).

Layout by tier (the road table below is the exact map):

| Tier (north at the top) | Regions |
|---|---|
| 6 | Heaven's Rift |
| 5 | Ancient Battlefield |
| 4 | Sunken Palace Lake, Deep Beast Mountains |
| 3 | Red Sand Desert, Thousand Sword Peak, Blood River Marsh |
| 2 | Jade Spring Valley, Cloudrest City, Black Wind Forest |
| 1 | Stonebrook Valley, Misty Pine Hills, Riverbend Town, Old Iron Mine |

## Roads

| From | To | Days |
|---|---|---|
| Stonebrook Valley | Misty Pine Hills | 1 |
| Stonebrook Valley | Riverbend Town | 2 |
| Riverbend Town | Old Iron Mine | 2 |
| Riverbend Town | Cloudrest City | 3 |
| Misty Pine Hills | Black Wind Forest | 2 |
| Old Iron Mine | Blood River Marsh | 4 |
| Cloudrest City | Jade Spring Valley | 2 |
| Cloudrest City | Black Wind Forest | 2 |
| Cloudrest City | Thousand Sword Peak | 3 |
| Jade Spring Valley | Red Sand Desert | 4 |
| Black Wind Forest | Deep Beast Mountains | 4 |
| Thousand Sword Peak | Sunken Palace Lake | 3 |
| Blood River Marsh | Sunken Palace Lake | 3 |
| Red Sand Desert | Ancient Battlefield | 5 |
| Sunken Palace Lake | Ancient Battlefield | 4 |
| Deep Beast Mountains | Ancient Battlefield | 4 |
| Ancient Battlefield | Heaven's Rift | 5 |

**Teleport arrays:** Cloudrest City, Thousand Sword Peak, Blood River Marsh (the demonic one only for those its sect allows).

## Regions

| Tier | Region | Locations | Controlled by | Encounters | Materials |
|---|---|---|---|---|---|
| 1 | **Stonebrook Valley** | Villages, a hunter's lodge, the Old Shrine, a bandit fort | Nobody (mortal villages) | Wolves, boars, petty bandits | Common herbs |
| 1 | **Riverbend Town** | Market, guild branch, Green Reed Sect gate, docks | Green Reed Sect | Bandits on the roads, rogue cultivators | Fish, river herbs |
| 1 | **Misty Pine Hills** | Stillwater Temple, caves, a weak spirit vein | Stillwater Temple | Spirit monkeys, snakes, lost travellers | Pine resin, mist herbs |
| 1 | **Old Iron Mine** | The mine, a slave camp, collapsed tunnels, the Overseer's Hall, the Deep Tunnels (tier 2) | Blood River Sect (an outpost) | Demonic guards, corpses, cave beasts | Iron ore, low-grade spirit stones |
| 2 | **Cloudrest City** | City, auction house, guild hall, Iron Gate Clan estate, teleport array; Azure Cloud Sect in the mountains above | Azure Cloud Sect, Iron Gate Clan | Duels, thieves, sect recruiters, rival disciples | Bought, not gathered |
| 2 | **Black Wind Forest** | Bandit forts, a beast den, an old hermit's cave | Bandits | Bandit gangs, alpha wolves, poison spiders | Spider silk, beast cores |
| 2 | **Jade Spring Valley** | Jade Spring Sect, spirit gardens, a spring with a spirit vein | Jade Spring Sect | Sect patrols, herb thieves, water spirits | Jade spring water, garden herbs |
| 3 | **Thousand Sword Peak** | The Thousand Sword Sect, the Sword Tomb (a ruin of broken swords), teleport array | Thousand Sword Sect | Sword disciples, duels, sword spirits in the tomb | Sword iron, sword intent shards |
| 3 | **Blood River Marsh** | Blood River Sect, a blood pool, bone fields, teleport array | Blood River Sect | Demonic cultivators, blood beasts, corpses | Blood lotus, bones, poison herbs |
| 3 | **Red Sand Desert** | Oasis Furnace Hall, sand-buried ruins | Oasis Furnace Hall | Sand scorpions, ruin guardians, tomb raiders | Fire ores, sun herbs |
| 4 | **Deep Beast Mountains** | Hundred Beast Valley, beast kings' lairs | Hundred Beast Valley, beast kings | Beast packs, a beast king (boss) | High beast cores, rare herbs |
| 4 | **Sunken Palace Lake** | A lake town, the Sunken Palace (secret realm) | Contested by the big sects | Lake serpents, sect rivals | Lake pearls, water ores |
| 5 | **Ancient Battlefield** | Ruins of an old war, generals' tombs | Nobody | Ghosts, ancient puppets, treasure hunters | Ancient weapons, ghost crystals |
| 6 | **Heaven's Rift** | A crack in the sky where the final tribulation is taken | Nobody | Heavenly beasts, tribulation lightning | Heavenly materials |

### Starting regions by origin

| Origin (`08-origins-and-roots.md`) | Starts in |
|---|---|
| Village orphan, hunter | Stonebrook Valley |
| Merchant's child, fisher | Riverbend Town |
| Outer sect disciple | Riverbend Town (Green Reed Sect) or Jade Spring Valley |
| Fallen noble clan, scholar's child | Cloudrest City |
| Demonic sect slave | Old Iron Mine |
| Wandering monk's apprentice | Misty Pine Hills |

## Factions on the first continent

| Faction | Type | Region | Takes (`08-origins-and-roots.md`) | Teaches (manuals, `11-sects-and-factions.md`) |
|---|---|---|---|---|
| **Thousand Sword Sect** | Big righteous sect | Thousand Sword Peak | Earth roots and better (or a sword trial passed) | Sword, Iron Body |
| **Azure Cloud Sect** | Big righteous sect | Cloudrest City | Earth roots and better | Fire, Water, Wood, Lightning, Talisman |
| **Blood River Sect** | Big demonic sect | Blood River Marsh | Anyone strong or useful | Blood, Ghost, Alchemy (Poison Master) |
| **Jade Spring Sect** | Middling righteous sect | Jade Spring Valley | Human roots and better | Water, Alchemy, Formation |
| **Green Reed Sect** | Small sect | Riverbend Town | Anyone | Fist, Wood |
| **Oasis Furnace Hall** | Neutral crafting hall | Red Sand Desert | Anyone with talent (a crafting trial) | Alchemy, Artifact Refining, Fire |
| **Hundred Beast Valley** | Neutral sect | Deep Beast Mountains | Anyone a beast accepts | Beast Taming, Archery |
| **Stillwater Temple** | Temple | Misty Pine Hills | Good karma | Iron Body, Fist, Light |
| **Iron Gate Clan** | Clan | Cloudrest City | Birth, marriage or adoption | Bloodline, Saber, Spear |
| **Myriad Treasure Guild** | Guild | Riverbend Town, Cloudrest City | Anyone | Nothing: trade, auctions, commissions |

## What a region holds (engine data)

Each region is a record with:
- its **tier**;
- its **locations** (town, sect gate, cave, spirit vein, ruin), each with the actions it allows (shop, rest, meditate at a multiplier, enter a ruin);
- an **encounter table**: weighted fights (enemy groups by threat budget, `05-combat.md`), gathering, discoveries, meetings and story events (`00-overview.md`, Exploring);
- a **materials list** by tier and grade (`10-crafting.md`);
- **who controls it**, which sets prices, patrols and how welcome you are (standing, `11-sects-and-factions.md`).

## Enemy levels

Each region sets the levels its enemies come at (`levels` in regions.json), so a place has a fixed danger instead of following the player:

| Region | Levels |
|---|---|
| Stonebrook Valley | Qi Condensation 1–5 |
| Riverbend Town | Qi Condensation 2–6 |
| Misty Pine Hills | Qi Condensation 3–8 |
| Old Iron Mine | Qi Condensation 5–10 |
| Cloudrest City | Qi Condensation 8 – Foundation Establishment 4 |
| Black Wind Forest | Foundation Establishment 1–5 |
| Jade Spring Valley | Foundation Establishment 3–8 |

- **Lower is likelier:** a level's weight is hi − level + 1 (in 1–5: 33%, 27%, 20%, 13%, 7%).
- **A few come from above:** each enemy has a 5% chance to be 1–3 levels over the top (weights 3, 2, 1).
- **Elite packs:** the alpha stands two levels above the top; the rest roll from the range.
- **Group size** still follows the player: below the range, a group shrinks so it stays about one peer's worth.
- **Event fights** keep sizing to the player, so story fights stay fair.
- The UI shows the range on the Journey and the Map, and each fighter's level in fights.

## The Sunken Palace (secret realm)

- Opens **every 7 years for 30 days** (placeholder).
- **Only cultivators at realm 3 or below can enter** (its seal breaks anyone stronger), so it's an event for young cultivators. The big sects send their best disciples.
- Inside: a chain of fights and choices, rival disciples, an inheritance at the end. The structure is in `14-secret-realms.md`.

## The map changes over time

| Change | Effect |
|---|---|
| **Sect wars** | A region's controller can change: new prices, new patrols, new manuals |
| **Beast tides** | A region's danger rises one tier for some months |
| **Secret realms** | Open on their schedules |
| **Between lives (16 years)** | Bigger changes: a sect falls or rises, a city grows, a ruin is emptied or a new one found |

## Open questions

- The other continents, and how they open (a sea voyage, a teleport array found in a ruin). Decided: generated from continent templates, no limit (`21-ai-discovery.md`).
- Decided: the map is infinite. The first continent starts with 5 uncharted slots; every generated region opens more (`21-ai-discovery.md`, The infinite frontier).
- Locations inside each region in detail, and their encounter tables: tier 1 done (`23-tier1-content.md`).
- Region names: English drafts; they could use pinyin instead.
- Whether the map is shown as a drawn picture or a node graph.
