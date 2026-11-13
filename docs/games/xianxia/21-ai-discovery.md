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

### Uncharted slots

- The hand-made map (`12-world-map.md`) keeps fixed **uncharted slots**: edges marked with fog, each with a planned road and a tier range. For example, east of Misty Pine Hills (tier 1–2) and south of the Red Sand Desert (tier 3–4).
- Travelling into a slot generates its region. The fog lifts, the road becomes a normal road.
- That keeps the map's shape and tier gradient under the engine's control while the content inside is new.

### Continents

- A **continent template** is hand-made: how many regions per tier, the slot layout, how it's reached, and one fixed feature (its own "Heaven's Rift" equivalent, or a reason it has none).
- The AI names the continent, writes its history (how it lived through the Sky War, `20-setting-and-tone.md`) and its great powers (2–3 big sects as cards).
- Its regions are generated lazily, one at a time as the player enters them, so a continent costs a few calls, not dozens.
- First-pass target: 2 continent templates (a sea continent of islands, a cold northern continent), each used once per world.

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
2. **Settlements**, then **regions** in uncharted slots.
3. **Sects** (need the faction system, milestone 6).
4. **Continents** last, after the first continent is complete.

## Open questions

- Whether the player sees any sign that a place was AI-made (no, by default; it should feel like the same world).
- Whether generated sects can grow, fall or go to war with hand-made ones between lives (good for a living world; needs rules).
- Whether a later phase lets the AI write whole events (scene and choice labels) on top of engine-picked outcomes, or events stay hand-written templates.
- How many uncharted slots the first continent gets (draft: 4, one per side, tiers 1–2, 2–3, 3–4, 4–5).
