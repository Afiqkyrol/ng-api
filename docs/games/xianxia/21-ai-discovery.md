# AI Discovery: Draft v0.1

Exploring can discover places that weren't hand-written: a hidden cave, a village, a new region, a new sect, a whole continent. The AI creates them, and once saved they're permanent in that world. Each save is its own world (`16-save-and-data.md`), so every player's map grows differently. The tone and lore rules are in `20-setting-and-tone.md`, and the narrator's rules in `13-events-and-narrator.md`. All numbers are placeholders.

## The one rule

**The engine decides the numbers; the AI decides the identity.**

| The engine rolls (the skeleton) | The AI writes (the card) |
|---|---|
| What kind of discovery, its tier, element, alignment, size | Its name, description, short history |
| Which branches a sect teaches (from existing branches only) | The sect's founder, leader, customs and reputation |
| Which enemy templates appear, with their stats (`05-combat.md`) | Their names and look ("Ash-Back Wolves", not new stats) |
| Rewards, materials and prices by tier (`09`, `10`, `17`) | The name of a unique treasure, never its bonuses |
| Which event templates the place uses (`13-events-and-narrator.md`) | The hook: a secret, a rumour, a local problem |
| Where it sits on the map and its roads | Its names for the locations inside it |

So the AI can't break balance: everything it writes is text that the engine's numbers hang from. Like the narrator, it never gets free-text input from the player.

## What can be discovered

| Kind | How often | Where | Skeleton | Made |
|---|---|---|---|---|
| **Hidden site** (cave, ruin, shrine, abandoned cave dwelling, small spirit vein) | Common: a discovery result while exploring (`00-overview.md`) | Inside an existing region | Tier = the region's; one of 6 site types; 1–3 event templates; a reward table | On the spot |
| **Settlement** (a village, a hidden market, a rogue cultivators' camp) | Uncommon | Inside an existing region | Size, who it serves, a shop table, 2–3 NPCs from the NPC generator (`15-npcs.md`) | On the spot |
| **Sect or clan** (small) | Rare: a chain of 2–3 discovery results | A region's edge, or a new region | Alignment, size, 2–3 branches it teaches, entry requirement, ranks (`11-sects-and-factions.md`) | Over the chain: hints first, then the gate |
| **Region** | Rare: found by travelling into an uncharted edge | An **uncharted slot** on the map (below) | Tier from its neighbours ±1, terrain, controller (none, or a generated sect), encounter and material tables | When first entered |
| **Continent** | Very rare: late game, once per world or per few lives | Across the sea, or through an ancient teleport array | A continent template (below) | The outline when found; each region when first entered |

### The infinite frontier

The map has no edge. Regions are only generated when first entered, so a world can grow forever and only what a player explores costs anything.

**Uncharted slots** are fog-covered exits on the map, each with a road and a tier range.
- The hand-made first continent (`12-world-map.md`) starts with **5**, spread around its edges. Draft placement:
  - east of Misty Pine Hills (tier 1–2);
  - west of Stonebrook Valley (tier 1–2);
  - north of Black Wind Forest (tier 2–3);
  - south of the Red Sand Desert (tier 3–4);
  - beyond the Ancient Battlefield (tier 5–6).
- Travelling into a slot generates its region. The fog lifts and the road becomes a normal road.
- **Every generated region opens 1–3 new uncharted slots** on its far side. The frontier never closes.

**Rules that keep an endless map coherent:**

| Rule | Draft |
|---|---|
| **The map is a graph, not a grid** | Regions are nodes and roads are edges, as on the hand-made map. Each region has at most 4 roads |
| **Tier drift** | A new region's tier is its parent's tier −1, 0 or +1. Moving away from the start leans toward +1 (weights 15 / 45 / 40). The result is clamped to 1–6 |
| **Tier 6 is the ceiling** | Levels stop at 60 (`03-realms-and-levels.md`), so tiers stop at 6. Past that the frontier gets wider and stranger, not harder: more tier 6 regions with new terrain, sects and treasures |
| **Distance costs time** | Road length grows with distance from the continent's heart (2–6 days). Far exploration eats lifespan, which matters (`07-death-and-reincarnation.md`) |
| **Regions belong to continents** | Each continent has a size budget (draft: 30 regions). When it's full, its outer slots become **coasts**: the next step is a sea voyage to a new continent (below) |
| **Not every slot is a region** | About 1 in 6 slots generates a dead end: an impassable range, a forbidden zone or a sealed ruin. That keeps the map from feeling like a corridor |
| **Hand-made anchors stay** | Heaven's Rift, the main story and the first continent's fixed regions never change. The frontier grows around them |

### Continents

- A new continent is reached by a sea voyage from a coast, or through an ancient teleport array found in a ruin. There's no limit on how many: each full continent opens coasts to more.
- A **continent template** is hand-made: how many regions per tier, the slot layout, how it's reached, and one fixed feature (its own "Heaven's Rift" equivalent, or a reason it has none).
- The AI names the continent, writes its history (how it lived through the Sky War, `20-setting-and-tone.md`) and its great powers (2–3 big sects as cards).
- Its regions are generated lazily, one at a time as the player enters them, so a continent costs a few calls, not dozens.
- First-pass target: 4 continent templates (a sea continent of islands, a cold northern continent, a desert continent, a continent of floating mountains). Once all four are used in a world, they repeat with different seeds, so no two continents are alike.
- The continent's tier range comes from where it's reached: a voyage from a tier 4 coast leads to a continent whose landing regions are tier 3–5.

## The discovery call

1. **The engine rolls the skeleton** from the world seed (`16-save-and-data.md`), so a world's discoveries are reproducible for debugging.
2. **The prompt** carries:
   - the skeleton (as JSON);
   - the setting and tone rules (the same block the narrator uses);
   - the names already used in this world (regions, sects, NPCs) so it doesn't repeat them;
   - the nearby places' cards, so the new place fits its neighbours (a village near the Blood River Sect fears it);
   - a short list of world facts it must respect (who controls what, recent wars).
3. **The AI returns a card** in a fixed JSON schema (below).
4. **The engine validates it:**
   - the schema and length limits;
   - no numbers, stats or rewards in the text;
   - names: unique in the world, not on the banned list (characters from existing novels, real places, modern words);
   - every reference points at something in the skeleton (an enemy name maps to a skeleton enemy, a taught branch is in the skeleton).
5. **On failure:** retry once with the errors listed; then fall back to a hand-written card from a small generic pool ("A collapsed cave", "A nameless village"). The game never waits on the AI to keep going.
6. **Saved as canon.** The card is stored and never regenerated. The narrator later reads it the way it reads an NPC card.

### Card schema (draft)

```json
{
  "kind": "SECT",
  "name": "Withered Lotus Hall",
  "short": "A sect of women who cultivate poison and healing as one art.",
  "history": "Founded 800 years ago by a healer the Blood River Sect drove out. They still remember.",
  "customs": ["Disciples never accept a gift from a man of the Blood River Sect", "The dead are buried in the lotus pond"],
  "reputation": "Feared by rogue cultivators; respected by Jade Spring",
  "hook": "Their founder's body was never found, and the pond has been dying for ten years.",
  "locations": [
    { "slot": "gate", "name": "The Grey Gate" },
    { "slot": "spirit_vein", "name": "The Withered Pond" }
  ],
  "enemies": [ { "template": "poison_spider_t2", "name": "Lotus Spiders", "look": "pale, the size of a cat" } ],
  "npcs": [ { "slot": "leader", "title": "Hall Mistress", "personality": "cold, honest, tired" } ],
  "treasure": { "slot": "inheritance", "name": "The Founder's Withered Needle" }
}
```

- **Slots** come from the skeleton; the AI only names and describes them.
- **NPC names** are still made by the engine's name lists (`15-npcs.md`); the AI gives title and personality.

## Discoveries and the rest of the game

| System | How a discovery plugs in |
|---|---|
| **Events** | The place's event templates have role and flavour slots; the card fills them. The outcomes and rewards are the template's (`13-events-and-narrator.md`) |
| **Sects** | A generated sect is a normal faction: standing, ranks, missions, manuals (`11-sects-and-factions.md`). It teaches existing branches only |
| **NPCs** | Generated by the NPC system at the place's tier, then given the card's titles and personalities |
| **Map** | A discovered region becomes a normal region record (`12-world-map.md`, What a region holds) |
| **Between lives** | Discoveries stay in the world. In the next life, places your past selves found are marked **"remembered"** on the map (the Unbroken Thread, `20-setting-and-tone.md`): you know where they are, but the world has moved on (16 years of changes apply to them too) |
| **Legacy** | A sect you founded or a site you made famous can be found by a later life as a generated place that remembers you |

## Generated sects over time

AI-made sects are living factions: they rise, fall and go to war like the hand-made ones (`12-world-map.md`, The map changes over time).

| When | What can happen |
|---|---|
| **During a life** | Sect wars with neighbours over a spirit vein or a grudge; a region's controller can change. The engine decides the result from the sects' strength scores, not the AI |
| **Between lives (16 years)** | Each sect rolls on a change table: grows (more disciples, a higher tier of manuals), shrinks, splits into two, is destroyed, or conquers a neighbour. A sect that lost a war is more likely to fall |
| **Your influence** | A sect you joined, helped or wronged changes its odds. Destroying a sect's elders in your life makes "destroyed" likely by the next |

- Each change is one short AI call that updates the card's history ("In the Year 3,040 the Withered Lotus Hall was burned by the Blood River Sect. Its last disciples fled east."). The new facts are the engine's; the AI only writes them down.
- A destroyed sect leaves a **ruin site** that a later life can find, with the sect's last manual or treasure inside.
- Hand-made sects follow the same rules, except the few the main story needs, which can shrink but never fall.

## AI-written events (later phase)

The AI can also write whole events, not just places. The engine still owns the outcomes.

1. **The engine builds the event skeleton:** the event type (an ambush, a plea, a trade, a trap, a moral choice), 2–4 choices, each with its check (stat, chance) and its outcomes picked from the reward and penalty tables by tier.
2. **The AI writes the scene text and the choice labels**, using the place's card, the NPCs present and the setting rules. For example, a choice skeleton of "Insight check, success: a herb, failure: Light injury" becomes "Climb down to the glowing moss".
3. **The validator** checks that every choice from the skeleton has a label, that the labels don't promise anything the outcome doesn't give, and the usual names and tone rules.
4. **Saved as a reusable template** for that world, so the same event can happen again without another call.

- Hand-written events (`13-events-and-narrator.md`) stay as the core of each tier, especially story chains. AI events fill the infinite frontier, where hand-written content can't keep up.
- The narrator then narrates the outcome as usual, so an AI event costs one call to write (once) and one to narrate.

## Guardrails

- **The main story is hand-written.** The AI can't invent anything about the Wheel of Samsara, the Unbroken Thread, the Sky War's truth, Heaven's Rift or Shen Wuya. The prompt lists these as forbidden topics, and the validator checks for their names.
- **No new mechanics.** No new branches, statuses, stats or items with new effects. A "unique treasure" is an existing item base with an engine-rolled grade and an AI name.
- **Hand-made places stay hand-made.** The AI never rewrites a fixed region, sect or NPC; it can only read their cards.
- **Tone check.** The setting rules (`20-setting-and-tone.md`, What the tone is not) are in the prompt; the banned-word list catches the worst misses.

## Cost

| Discovery | Calls | Rough size |
|---|---|---|
| Hidden site | 1 | Small card |
| Settlement | 1 | Small card |
| Sect | 1 (on the last step of the chain) | Medium card |
| Region | 1 when first entered | Medium card |
| Continent | 1 for the outline, then 1 per region entered | Medium cards |

- Same model setup as the narrator (`13-events-and-narrator.md`, Model). A card is one call with a structured JSON response, usually much cheaper than a run of narrated scenes.
- **Limits per world:** at most a few discoveries per in-game year, rare kinds on long cooldowns. Over the limit, the engine uses the hand-written fallback pool.
- Calls are logged in `dt_xx_ai_usage` with the kind `DISCOVERY`.

## Data

```sql
CREATE TABLE dt_xx_place (
    id            BIGINT      NOT NULL AUTO_INCREMENT,
    world_id      BIGINT      NOT NULL,
    kind          VARCHAR(20) NOT NULL,          -- SITE, SETTLEMENT, SECT, REGION, CONTINENT
    parent_id     BIGINT      NULL,              -- the region a site sits in, the continent a region sits in
    slot          VARCHAR(50) NULL,              -- the uncharted slot it filled
    name          VARCHAR(100) NOT NULL,
    skeleton_json JSON        NOT NULL,          -- what the engine rolled (tier, tables, branches...)
    card_json     JSON        NOT NULL,          -- what the AI wrote (or the fallback card)
    generated     BOOLEAN     NOT NULL,          -- false when the fallback pool was used
    found_life_id BIGINT      NOT NULL,          -- which life found it
    found_day     INT         NOT NULL,
    -- audit columns
    PRIMARY KEY (id)
);
```

- Hand-made places stay in the content files; generated ones live here, per world. The engine reads both through the same region and faction records.
- The skeleton is kept beside the card so a content update can re-balance the numbers without touching what the AI wrote.

## Build order

1. **Hidden sites** first (milestone 5 or right after): the smallest card, used often, tests the whole pipeline (skeleton, prompt, validator, fallback, storage).
2. **Settlements**, then **regions** in uncharted slots, then the infinite frontier (new slots from generated regions).
3. **Sects** (need the faction system, milestone 6), then their changes between lives.
4. **AI-written events** for generated places.
5. **Continents** last, after the first continent is complete.

## Decided

- Generated sects rise, fall and go to war between lives (Generated sects over time).
- The AI writes whole events in a later phase, on top of engine-picked outcomes (AI-written events).
- The first continent starts with 5 uncharted slots, and the map is infinite (The infinite frontier).
- **No sign that a place was AI-made.** Generated and hand-made places look the same to the player; the world should feel like one world.
- **The map screen has three zoom levels:** region (locations inside), continent (regions and roads, fog on uncharted slots one step out) and world (continents and known sea routes). Only known places and the slots next to them are drawn (`18-ui-screens.md`).
- **Far regions pay more.** Every 3 roads away from the continent's heart, a region rolls +1 grade on its materials and spirit veins (up to +2), so exploring outward is worth the lifespan it costs.
- **Storage limit:** 2,000 places per world. Past it, new slots become dead ends until something is destroyed (a sect falls, a site is emptied). A normal world won't reach it; it stops runaway growth.

## As built (14 November 2026): the frontier

- **The five anchors** are uncharted exits from Misty Pine Hills (tier 1–2), the Old Iron Mine (1–2), Black Wind Forest (2–3), the Red Sand Desert (3–4) and the Ancient Battlefield (5–6). The Journey's roads and the Map show them as "Uncharted lands"; travelling one is a `TRAVEL` to its id.
- **First travel** rolls a dead end (1 in 6: half the road's days, and the exit closes) or **generates the region**: tier by the drift rule within the exit's range, one of 7 terrains, 3–4 bestiary templates of the tier plus an elite, 2–3 materials of the tier, the enemy levels of the hand-made regions of that tier, the parent's encounter weights (no meetings yet), and 1–3 new exits further out (none once the continent has 30 regions). Roads run 3–6 days.
- **The card:** one AI call (role `xianxia.discovery`) writes the name and one line; the engine checks the length, words, no digits and that the name is new in the world. If the call fails or the card breaks a rule, a generated name ("The Withered Mire") and a terrain line stand. The usage is tracked like the narrator's.
- **Saved as canon** in the world's state (`discovered`, `discoveredRoads`, `frontier`); the map endpoint takes `worldId` and shows the world's own map with its fog.
- **Events in generated regions (built):** `events/wandering.json` holds events by tier, not region (a wounded traveller, an old seclusion cave, a shell game, a storm shelter, ambushes by tier, pilgrims, a beast's den, a lost disciple), so they happen anywhere, the found lands included.
- **Remembered places (built):** a place a past life found says so in the region's places ("Remembered from a past life"); everything found stays in the world.

## As built (14 November 2026): hidden sites and settlements

- A **discovery** result while exploring has a 35% chance of being a new place (at most 3 per region), else an event as before. The kind: ruin 20%, cave 18%, cave dwelling 14%, shrine 14%, spirit vein 10%, village 10%, hidden market 7%, rogue camp 7%. One AI call names it and writes its line (the same rules as regions); a generated name stands in.
- **Ruins, caves and cave dwellings:** "Search it" starts an elite fight with a guardian of the region; winning opens the treasure once: 3 materials of the tier (Mid or High), 3 × D(tier) spirit stones, and half the time a piece of gear with a rolled bonus.
- **Shrines:** pray once a life: a Dao Heart check (24%… target 20%) for Dao Heart +2.
- **Spirit veins:** meditation in that region goes ×1.3 outside a sect, for every life after.
- **Settlements** keep a shop of their tier beside the region's: a village pills and materials, a hidden market fight items, breakthrough items, flags and accessories (Mid+), a rogue camp gear and accessories.
- **Settlement events (built):** events can require a kind of site in your region (`"site": "VILLAGE"`); the village has a festival and a man-eater, the hidden market a rumour broker and a raid, the rogue camp a boss who duels and a robbery. Their people are made by the events' roles, as everywhere.

## As built (14 November 2026): found sects

- A discovered region of tier 2+ has a 30% chance of a sect that rules it (its controller). The engine picks 2–3 arts it teaches, a treasury of their manuals up to volume tier + 1 and the cultivation and breakthrough pills of its tier (Mid), a cave of ×(1.4 + 0.1 × tier), and four missions: a hunt of the region's first enemy, a gathering of its first material, a 30-day guard duty and a delivery to the region it was found from. The AI names it; else "The Ice Hall of …".
- It shows in the region's places with "Ask to join" for anyone in no sect at realm tier − 1 or above (outer disciple). From then on it is a sect like the others: ranks, contribution, the board, the treasury.
- Its line is kept as its card.
- **Its events (built):** `events/found_sects.json` holds events for any region a found sect rules (the `foundSect` condition): a gate test that can make you a disciple, an elder's request, an exile from the old lands, a feud among its disciples. `@here` in an outcome's standing or joinSect is that sect.
- **Its wars (built):** once there are found sects, half the wars that break out are theirs: against each other, the Blood River Sect or a righteous sect, with the same missions, ambushes and outcome as any war.

## As built (14 November 2026): continents

- Every region belongs to a continent (the hand-made ones to the Broken Sky Continent). Once a continent holds 30 regions, a new region on it opens a **coast** instead of exits: travelling it is a 12-day sea voyage (never a dead end).
- The voyage reaches a **new continent** from the four templates in turn (the Sea of Ten Thousand Isles, the Frozen North, the Endless Dunes, the Floating Mountains; then again with II, III…). Its terrains come from its template; the AI names it and writes its line, else the template's. Its landing region is made like any other (tier from the coast ±1), and its exits lead inland; it fills up to its own 30 regions and its own coasts.
- The Map shows one continent at a time, with a switch between those found; coasts are drawn as "~".
- **Teleport arrays (built):** a searched ruin of tier 3+ hides an ancient teleport array 15% of the time: a new way out of its region, a day's step to a new continent instead of a 12-day voyage.
- **Each continent's gate (built):** the first tier 6 land found on a new continent is its gate to the heavens: the Drowned Gate (isles), the Frozen Gate (north), the Sun Gate (dunes), the Sky Gate (floating mountains). Ascension can be attempted there as at Heaven's Rift. A gate is never a sect's.
