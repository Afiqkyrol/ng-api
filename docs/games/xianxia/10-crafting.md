# Crafting: Draft v0.1

How the four crafting branches make things. Item tiers, grades and bonuses are in `09-items-and-equipment.md`; the branches themselves are in `01-paths-and-branches.md`. All numbers are placeholders.

## Who crafts what

| Branch | Root | Makes | Tool |
|---|---|---|---|
| **Alchemy** | Qi | Pills (cultivation, breakthrough, healing, combat, purifying) | Furnace |
| **Artifact Refining** | Qi | Weapons, foci, armour, accessories, flying swords, combat artifacts, puppets, crafting tools; raises bound items' grades | Forge |
| **Talisman** | Qi | Talismans | Brush |
| **Formation** | Qi | Formation flags, array discs | Array disc |

- Only someone with the branch can craft its items.
- **The branch level sets the highest tier you can make:** Lv 1–10 makes tier 1, Lv 11–20 tier 2, and so on to tier 6 at Lv 51+.
- The branch can't pass its root's level, so a crafter still has to cultivate.

## Recipes

- Each tier unlocks **a few basic recipes** when the branch reaches it (Qi Gathering Pill, a plain sword, a Fireball Talisman).
- **Better recipes are found:** manuals, sect libraries (for contribution), inheritances, ruins. A recipe can make better items than the basic ones (a pill with fewer impurities, a weapon with a fixed bonus) or items the basics don't cover (breakthrough pills, escape talismans).
- A recipe has a tier; you need the branch level for that tier to use it.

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
| Branch level within the item's tier (Lv 1–10 of that tier's range) | +5 per level |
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
- Examples: a beginner (Lv 1 of the tier, Comprehension share 10%, Low tool and materials) fails 34% of the time and makes Mid at best. A master of the tier (Lv 10, share 25%, High tool and materials) never fails and makes Peak 46% of the time.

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

## "Own creation" in combat

Craft attack is **Comprehension × 3 + own creation** (`02-stats.md`). "Own creation" works like a focus: the base value (`09-items-and-equipment.md`) of **your best self-made item of that branch that you carry**:

| Branch | Own creation |
|---|---|
| Alchemy | Your best self-made pill (its tier and grade) |
| Artifact Refining | Your best self-made artifact or puppet |
| Formation | Your best self-made array disc |
| Talisman | None: Talisman attacks with Spell (`04-skills.md`), and each talisman has its own power |

A bought or looted item doesn't count, so a crafter's combat power comes from what they make, as the paths doc says.

## Selling and commissions

- Crafted goods can be sold in shops and at auctions (prices: `17-economy.md`).
- **Commissions:** NPCs and sects ask for items (a Foundation Pill for a sect's disciple, a sword for a rival). They pay in stones, contribution or favours, and raise your standing.
- A rich crafter can buy what they can't make; a poor one sells to fund their own cultivation.

## As built (milestone 9, 14 November 2026)

- **Arts that craft:** Alchemy, Talisman and Artifact Refining. Formation waits for formation flags to have battle effects.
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
- **Manuals:** every art now has a manual on some shelf. A shop sells **the next volume** up to its own cap: tier 1 shops volume 1, Cloudrest volume 2, the tier 3 markets volume 3, the Lake Town Market and the Hundred Beast Trading Post up to volume 6. A volume costs 50 × D(volume).

## Open questions

- Rare recipes with unique items (named pills, legendary artifacts).
- Whether two crafters can work together on one item.
