# Crafting: Draft v0.2

How things are made: two **jobs**, Alchemy and Craft. Item tiers, grades and bonuses are in `09-items-and-equipment.md`. All numbers are placeholders.

v0.2 (17 November 2026, the user's decision): the four crafting **arts** (Alchemy, Artifact Refining, Talisman, Formation) are **removed**. Crafting is a **job** now, its own mechanic: it isn't learned or raised with art points, it has no combat skills, and it grows only by **crafting** and by reading **job books**. v0.1 is in git history.

## The jobs

| Job | Makes | Tools |
|---|---|---|
| **Alchemy** | Pills (cultivation, breakthrough, healing, combat, purifying) | Alchemy Furnace |
| **Craft** | Weapons, foci, armour, accessories, flying swords, combat artifacts, puppets, talismans, formation flags and array discs; raises soul-bound gear's grade | Artifact Forge (gear), Talisman Brush (talismans), Array Disc (flags) |

- **Every character has both jobs, at Lv 1**, and can craft tier 1 from the start. NPCs and sect disciples have them too (rolled once from their kind, traits and realm: each leans to one job, kept near its realm, the other low).
- A job is **Lv 1–10**. Its level sets the **highest tier you can make**:

| Job level | 1–2 | 3–4 | 5–6 | 7–8 | 9 | 10 |
|---|---|---|---|---|---|---|
| Highest tier | 1 | 2 | 3 | 4 | 5 | 6 |

- The job level also adds to the quality roll (below).
- A recipe is shown once your job reaches its tier, and one tier ahead (greyed, "Needs Alchemy Lv 3").

### Job XP

| Level | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 | 9 | 10 |
|---|---|---|---|---|---|---|---|---|---|---|
| XP it starts at | 0 | 400 | 800 | 1,600 | 2,400 | 4,000 | 5,600 | 8,800 | 12,000 | 18,400 |

- **Each attempt** gives **10 × 2^(tier − 1)** XP (10 at tier 1, 320 at tier 6), **×1 / 1.25 / 1.5 / 2** for a Low / Mid / High / Peak result; a **failure** gives a fifth. A recipe **below the highest tier you can make** gives half for each tier below, so the job grows at the edge of what you can make.
- **The curve:** each level is about **40 crafts** of the tier it makes (two levels a tier for tiers 1–4, one for tiers 5 and 6). A cultivator who crafts steadily, a few batches a month while they cultivate, reaches about **the job level of their realm**: Lv 2 by the end of Qi Condensation, 4 by Foundation Establishment, 6 by Core Formation, 8 by Nascent Soul, 9 in Soul Transformation and 10 in Ascension.
- **Books:** a job book (Alchemy or Craft, tiers 1–6) gives **300 × 2^(tier − 1)** XP when read (2 days), but **never past its tier's top level** (tier 1 → Lv 2, 2 → 4, 3 → 6, 4 → 8, 5 → 9, 6 → 10). A book with nothing left to teach you can't be read. Price **20 × D(tier)**; shops that sold the old crafting manuals sell the books up to their tier (Riverbend tier 1, Cloudrest 1–2, the Oasis Bazaar 1–3, Lake Town and the Hundred Beast Trading Post 1–4); higher ones come from **auctions** (one or two tiers above the city) and **ruins** (20%: a book one tier above the ruin), and sect treasuries hold them where they held the crafting manuals.
- **Old saves:** a character who had a crafting art gets its job at the matching level (art Lv 1–5 of a tier → that tier's lower job level, 6–10 → the higher; tier 5 → 9, tier 6 → 10), the best of the arts feeding a job; the art, its manuals and fork are gone, and its art points come back (free points are counted from the arts held). NPCs and founded sects that used a crafting art lose it.

## Recipes

- Each tier unlocks **a few basic recipes** when the branch reaches it (Qi Gathering Pill, a plain sword, a Fireball Talisman).
- **Better recipes are found:** manuals, sect libraries (for contribution), inheritances, ruins. A recipe can make better items than the basic ones (a pill with fewer impurities, a weapon with a fixed bonus) or items the basics don't cover (breakthrough pills, escape talismans).
- A recipe has a tier; you need the job level for that tier to use it.

## Materials

| Material | From |
|---|---|
| Herbs | Gathered in the wild, grown in sect gardens, bought |
| Ores and metals | Mines, ruins, bought |
| Beast cores | Killed beasts: a beast drops a core of its own tier |
| Spirit stones | A fuel for every craft |

- Every material has a **tier** and a **grade**. Higher tiers come from more dangerous regions and stronger beasts, so crafting is tied to fighting and exploring.
- A recipe needs materials of its tier. Better-grade materials raise the quality roll.

## The quality roll

Each attempt rolls **1–100 + your crafting score**:

| Part of the score | Value |
|---|---|
| Job level, on the old art-level scale the roll was tuned on (Lv 1 → 3, 2 → 8, 3 → 13 … 8 → 38, 9 → 45, 10 → 55), within the item's tier | +5 per level of that scale within the tier's 10 |
| Crafting a lower tier than your highest | +20 per tier below |
| Comprehension share | +100 × share |
| Tool grade | Low +0, Mid +5, High +10, Peak +20 |
| Material grade (the lowest one used) | Low +0, Mid +5, High +10, Peak +15 |

| Total | Result |
|---|---|
| Below 50 | **Failure**: the materials are lost |
| 50–89 | Low |
| 90–119 | Mid |
| 120–149 | High |
| 150+ | Peak |

- **Bad failure:** a failure on a roll of 1–5 is a furnace explosion, a cracked forge or a backlash: a Light injury (`06-progression.md`).
- Examples: a beginner at the bottom of a tier (Comprehension share 10%, Low tool and materials) fails often and makes Mid at best; a job one level past a tier, with good tools and materials, rarely fails there and makes High and Peak.

## Crafted against loot

- **Bonuses:** loot bonuses are random. A crafter rolls 3 bonuses for each bonus slot and picks 1.
- **Pills:** a pill you made yourself leaves 1 impurity point less (minimum 0).
- So crafted items beat loot of the same grade, but they cost time and materials.

## Time

| Craft | Days |
|---|---|
| Pills (a batch of 3) | 1 |
| Talismans (a batch of 5) | 1 |
| Formation flags (a set) | 2 |
| Weapon, focus, armour, accessory, artifact | 2 + tier (3 at tier 1, 8 at tier 6) |
| Raising a bound item one grade | Same as making it |

Days spent crafting are days not spent meditating (`07-death-and-reincarnation.md`, Time system).

## "Own creation" in combat (removed)

The Craft attack and "own creation" belonged to the crafting arts' combat skills, which went with them (v0.2). Crafted gear and pills still fight for you the ordinary way.

## Selling and commissions

- Crafted goods can be sold in shops and at auctions (prices: `17-economy.md`).
- **Commissions:** NPCs and sects ask for items (a Foundation Pill for a sect's disciple, a sword for a rival). They pay in stones, contribution or favours, and raise your standing.
- A rich crafter can buy what they can't make; a poor one sells to fund their own cultivation.

## As built (milestone 9, 14 November 2026)

- **Arts that craft (v0.1):** Alchemy, Talisman and Artifact Refining; since v0.2 the jobs (above).
- **Recipes** (`recipes.json`, 50): every tier 1–2 pill, fight item and piece of gear has a basic recipe. The breakthrough pills (Foundation Pill, Bone Forging Elixir, Golden Core Pill, Marrow Washing Bath) and the Escape Talisman are **rare**: they need their recipe scroll carried (`recipe_<item>`, a key item). Scrolls: the Myriad Treasure Guild in Riverbend (tier 1), the Jade Spring treasury (tier 2), Cloudrest's markets (the Escape Talisman).
- **Tools** are items of their own kind (Alchemy Furnace, Artifact Forge, Talisman Brush). One must be carried, and the best grade carried counts.
- **Materials** are named without a grade: an attempt uses the best grade you carry of each, and the lowest of those sets the material bonus.
- **Fuel:** half a day's income at the recipe's tier in spirit stones, at least 1.
- **Batches:** pills 3, talismans 5; breakthrough pills, the Escape Talisman and gear 1. **Days:** pills and talismans 1, gear 2 + tier.
- **The roll and score** are as above; a failure on 1–5 is a Light injury.
- **Built later (14 November 2026):** a self-made pill leaves 1 impurity less; crafted gear is made with the bonus you pick; "own creation": Craft attack adds the base value of the best self-made item you carry or wear (as a weapon of its tier and grade would add), so a crafter's skills grow with what they make; Formation (below).
- **Commissions (built):** every town with a market posts 3 orders a 60-day period, from the basic recipes of its tier: a batch of one item at Mid or High grade or better, for 1.3 × its shop price (low enough that buying the goods in the same town barely pays; making them pays well). `FULFIL_COMMISSION` hands over the goods (bought or made: what you carry counts, soul-bound items don't). A filled order isn't replaced until the next period.

## Formation (built 14 November 2026)

- **Formation crafts** with an **Array Disc** (a tool). Its recipes: **Concealment Flags** (tier 1: 2 pine resin, 1 river jade): used, no fight finds you while exploring for 10/12/15/20 days by grade. **Spirit Gathering Flags** (tier 1: 2 pine resin, 2 spirit grass): meditation away from a sect ×1.2 for 30/35/40/50 days. **Minor Killing Array** (tier 2: 2 cold iron ore, 1 mist jade): a fight item; every enemy loses 6% of its HP (×1.5/2/3 by grade) and is Entangled. A set of flags takes 2 days.
- **Manuals (v0.1; the crafting arts' manuals are job books since v0.2):** every art now has a manual on some shelf. A shop sells **the next volume** up to its own cap: tier 1 shops volume 1, Cloudrest volume 2, the tier 3 markets volume 3, the Lake Town Market and the Hundred Beast Trading Post up to volume 6. A volume costs 50 × D(volume).

## As built (v0.2, 17 November 2026)

- `Jobs` holds the rules (levels, XP, tiers, books, migration, NPC jobs); `CharacterSheet.jobs` and `Npc.jobs` hold the XP. Recipes keep their family (`recipes.json` `art`: alchemy → Alchemy; artifact, talisman and formation → Craft) for their tool.
- `CRAFT` gives job XP and says so; a book is used with `USE` (kind `BOOK`); `REFINE_BOUND` needs the Craft level for the piece's tier. The abode's Alchemy Room helps Alchemy and its Refining Room helps Craft.
- Events that asked for a crafting art read the job: treating a poisoned man needs Alchemy Lv 2 (or an antidote), the hermit's flag needs Craft Lv 2, sealing the mine's pit needs Craft Lv 3; the poisoned herbalist gives a tier 2 Alchemy book.
- The character view carries both jobs (level, XP, the next level's XP, highest tier); each recipe carries its job.

## Open questions

- Rare recipes with unique items (named pills, legendary artifacts).
- Whether two crafters can work together on one item.
