# Story mode: the daily spin System

v0.1, 2026-11-22. Decided with the player for their next story; story 26 keeps its missions.

## Why

Story 26's System gave a Choice mission after almost every reply and made missions "the main source of growth". The
hero rose three layers in 25 days and missions steered every scene. The new System gives **no missions**: growth comes
from training, spirit stones and **one lucky spin a day**, rolled by the code, so the story is left to be a story.

This design is walked through every realm, the shop, items, rewind, time skips and the world's gates, because the first
table (a Legendary Foundation Establishment Pill) only worked in Qi Condensation.

## Decisions

| Question | Decision |
|---|---|
| Missions | None. The System offers no missions and the mission notes are off. |
| How the spin is taken | `/spin` (also `/spin 5`, or `/spin all` for saved spins). The panel shows "Daily spin: ready (3 saved)". |
| Spins over time | One per story day. **Saved with no cap**: a time skip, seclusion or a busy week loses none. |
| Extras | Pity (a Rare after 10 spins without one, an Epic after 50); a bonus spin on each breakthrough; the path ahead guaranteed. |
| Reward size | **Scaled up** (the table below). |
| Pace by realm | **The same speed in every realm**: rewards are shares of the next breakthrough's cost. |
| Rewind | **A new roll**: rewinding gives the spin back to roll again. |
| Outgrowing a region | **The director pushes outward** to the next region of the world. |

## The roll

The code rolls, as `/luckyroll` does; the narrator only shows the wheel turning and what came out, in a short System
block, with every number given to it. B is the next breakthrough's cost (story 26's table: 800 at the 3rd layer of Qi
Condensation, 300,000 at early Foundation Establishment).

| Tier | Odds | Qi Points | Plus |
|---|---|---|---|
| Common | 55% | 20% of B | and 1 time in 3, pills or stones worth half that again |
| Uncommon | 30% | 35% of B | and 1 time in 3, pills worth half that again, a piece of gear or a Focus Talisman |
| Rare | 11% | 60% of B | one item from the realm's high rank |
| Epic | 3.5% | 100% of B | one item a rank above the realm |
| Legendary | 0.5% | 200% of B (two breakthroughs' worth) | the realm's bottleneck aid near its end; else a root upgrade or a treasure a rank above |

Common and Uncommon always give their Qi Points; one time in three they also give an item on top (the player chose, 2026-11-22: with the shares scaled up, an item given instead would have cost most of the tier). Rare and up keep one item each. Pity counts spins: the 10th
spin without a Rare or better is a Rare; the 50th without an Epic or better is an Epic.

**Pace.** Scaled up by the player (2026-11-22): a spin averages about 33% of B, so with training one layer or stage takes about 3 days in every realm. Qi Condensation takes about four weeks, Golden Core comes around the second or third month, and training matters little beside the spin. The gates (methods, the Foundation Establishment Pill, tribulations) become the real limits, and the director keeps pulling him outward as he outgrows each region. The first scale (4/10/25/50/100%, about 8 to 9 days a layer) was replaced.

## Items by realm

Every item comes from the pool of the hero's **current realm**, so nothing is useless later. Ranks follow the world's
METHODS AND ARTS (Mortal, Yellow, Profound, Earth, Heaven; low, mid, high grade).

| Realm | Common/Uncommon | Rare | Epic | Legendary aid (near the realm's end) |
|---|---|---|---|---|
| Qi Condensation 1–3 | 1st-grade pills, low-grade stones, Mortal gear | Mortal high arts, a Yellow low method | Yellow arts and treasures | — (root upgrade, treasure) |
| Qi Condensation 4–6 | 1st–2nd-grade pills, low-grade stones | Yellow arts, a Profound low method | Profound arts and treasures | — |
| Qi Condensation 7–9 | 2nd-grade pills, mid-grade stones | Profound arts, an Earth low method | Earth arts and treasures | **Foundation Establishment Pill** |
| Foundation Establishment | 3rd-grade pills, mid-grade stones | Earth arts | Earth high, Heaven low | **Core-Forming Elixir** (middle and late stage) |
| Golden Core | 4th–5th-grade pills, high-grade stones | Earth high arts, Heaven low method | Heaven arts and treasures | **Tribulation ward** (late stage) |
| Nascent Soul and on | from the world's own table | | | the world's own aid for the next realm |

- **The path ahead is guaranteed.** When the hero's method stops at his current layer or the next one (Mortal at the
  3rd, Yellow at the 6th, Profound at the 9th, Earth at late Foundation Establishment), a Rare or better that rolls an
  item gives a method that reaches further, and the shop lists one too.
- **Duplicates and items for a realm passed** turn into Qi Points at their tier's value, so a spin is never wasted.
- **Items land in the System's storage**, unseen. Using them openly (a sudden treasure, a pill no outer disciple could
  buy) draws questions like the hero's speed does.

## Every item has a number

So the narrator never invents an effect, each kind has a fixed one in the world's System section (defaults below):

| Item | Effect |
|---|---|
| Qi-Gathering pill (by grade) | +3% of B of its realm when taken; one a day |
| Healing pill | heals as the world says; no Qi Points |
| Spirit stone | the world's fixed value (low 10, mid 100, high 1,000, top 10,000); a spin's stones are counted so their total matches the tier's share |
| Focus talisman | the next 3 training days ×2 |
| Body-tempering boost | one body stage (Copper Skin, Iron Bone, Jade Marrow) |
| Spiritual root upgrade | one step (triple to double: ×1 to ×1.3 on training and seclusion) |
| System function | Inspect, Appraise or Sell, each once |
| One true answer | one question answered truly by the System |
| Bottleneck aid | removes that step's requirement (a Foundation Establishment Pill for 9th → early Foundation Establishment); the Qi Points cost and any tribulation remain |

## The shop

Spins pour Qi Points in, so fixed shop prices would turn cheap. Shop items come from the same realm pools and their
prices are shares of B by tier (Common 3–6%, Uncommon 10–15%, Rare 30–40%, Epic 70–90%); a breakthrough restocks it, as
now.

## Gates stay

A spin never skips the world's gates: a free breakthrough's worth of Qi Points still needs a method that reaches the
next layer, the step to Golden Core still meets its tribulation, and a bottleneck aid only removes the item the step
needs, not its cost.

## Time, rewinds and state

- One spin is added at each new story day; a time skip of 30 days adds 30. A breakthrough adds one.
- State in the ledger: saved spins, the last day a spin was added, the two pity counters. The ledger rides in each
  turn's snapshot, so a rewind gives back the spin and the player rolls again.
- `/spin all` with many saved spins shows a short summary (counts by tier, the items, the total Qi Points), not one
  block per spin.

## Outgrowing a region

The director gets the hero's level and the strongest levels of the people around him (from their cards). When he is
past them, it plans the next beats from the next region the world names (story 26's world: the north to Foundation
Establishment, Yanjing to Golden Core, the western wastes, the sea, the Central Continent), and pulls him there through
the plot: a summons, a hunt, a debt, a rival who went ahead.

## The new world must give

Written into the new story's System section in the preset interview:

1. Every realm's stages and **breakthrough costs to the end** (story 26's table stops at Golden Core).
2. Each realm's **bottleneck aid** and what it is called.
3. **Item effects** with numbers (the table above as defaults).
4. Method ranks and how far each carries.
5. "The System gives no missions; one lucky spin a day, taken with /spin, saved if unused."

## Build order

1. A story flag for the spin System; missions and their notes off for it.
2. `/spin`: the roll, tiers, pity, saved spins, the breakthrough bonus, the ledger state, the panel line.
3. Realm pools and item effects read from the world, with the defaults above.
4. Shop prices by share of B from the same pools.
5. The director's "outgrown" note.
6. Tests through every realm: a spin at the 1st layer, the 8th, early Foundation Establishment and Golden Core.
