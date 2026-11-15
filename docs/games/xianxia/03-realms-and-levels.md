# Realms and Levels: Draft v0.4

All numbers are placeholders, to be tuned in the battle simulation.

v0.4: **power-based.** Each layer gives about 15% more stat points and costs about 20% more cultivation than the last (`06-progression.md`), so a higher realm or layer wins by having more power. There is no realm or layer suppression.

v0.3: Qi and Body are **two separate cultivation bases**, each with its own realm. There is no overall character level and no points to spend on the roots: a root rises by cultivating it, and its layers give the points for its branches.

## Two kinds of level

| Level | Range | What it is | How it rises |
|---|---|---|---|
| **Root** (cultivation base) | 0–60 | **Qi Refining** and **Body Refining**. Each one's level is its realm and layer | Cultivation (below) |
| **Branch** (technique) | 0–60 | Sword, Fire, Iron Body… Each belongs to one root | Branch points from that root's layers |

## Cultivation

- Fights, events, meditation, pills and treasures give **cultivation**, a single pool. The player chooses which root it goes into.
- Some resources only help one root: a Foundation Pill only helps Qi Refining, a medicinal bath only Body Refining.
- **Each layer costs about 20% more cultivation than the last**, a bit faster than its points grow (15%), so each layer takes a little longer. Splitting your cultivation between the two roots costs about 4 layers on each: for the effort of Qi 60, a dual cultivator reaches about **Qi 56 + Body 56**. Sources, costs and breakthrough chances are in `06-progression.md`.
- A new character starts with one root at Lv 1 (from their origin) and the other at 0. Spirit roots and the Body constitution multiply cultivation into Qi and Body (`08-origins-and-roots.md`).

## Realms (per root)

Every 10 levels of a root form a realm; inside a realm, levels are **layers** (Qi Refining Lv 24 = Core Formation, layer 4).

| Realm | Root levels | Qi path | Body path |
|---|---|---|---|
| 0 | 0 | Mortal | Mortal Body |
| 1 | 1–10 | Qi Condensation | Skin Tempering |
| 2 | 11–20 | Foundation Establishment | Bone Forging |
| 3 | 21–30 | Core Formation | Marrow Washing |
| 4 | 31–40 | Nascent Soul | Dharma Body |
| 5 | 41–50 | Soul Transformation | Saint Body |
| 6 | 51–60 | Ascension | Ascension (both paths meet at the top) |

- **Your highest realm** is the higher of the two. It sets AP, skill slots and how others see your power.
- **Display:** both realms, the higher first: "Core Formation · Skin Tempering". A Mortal side isn't shown.
- More realms can be added later above Ascension.

### Caps

- A root stops at **layer 10 of its realm** (Lv 10, 20, 30…) until its **major breakthrough**.
- **A branch can't be higher than its own root** (Fire ≤ Qi Refining, Fist ≤ Body Refining). There is no other unlock requirement.

## What a layer gives

Every new root layer (a **minor breakthrough**, automatic once there's enough cultivation):

| Reward | Amount |
|---|---|
| Root modifier upgrade | See `roots/qi-refining.md` and `roots/body-refining.md` |
| **Branch points** | **1**, for that root's branches only (Qi layers → Qi branches, Body layers → Body branches) |
| **Stat points** | **7 × 1.15^(layer − 1)**: 3/7 free, 4/7 following that root's branches (`02-stats.md`) |

Every **major breakthrough** (into the next realm) also gives:

| Reward | Amount |
|---|---|
| Branch points | **+5** for that root's branches |
| Unlock | The root's breakthrough reward (`roots/`), and +1 skill slot if this is now your highest realm (below) |
| Breakthrough jump | The first layer of the new realm gives **double** stat points |
| Dao Heart | That layer's free points ÷ 3 (`02-stats.md`) |

### Totals per root at Lv 60

| | Per realm | Total |
|---|---|---|
| Branch points | 10 per realm + 5 per major breakthrough (5 breakthroughs) | **85** |
| Stat points | Grow about 15% per layer | **about 215,000** |

### Stat points by level

| Root level | Points that layer | Total so far |
|---|---|---|
| 1 | 7 | 7 |
| 10 (peak of realm 1) | 25 | 142 |
| 11 (Foundation, breakthrough jump) | 57 | 199 |
| 30 (peak of realm 3) | 403 | 3,186 |
| 31 (Nascent Soul, breakthrough jump) | 927 | 4,113 |
| 50 | 6,596 | 53,005 |
| 60 (Ascension peak) | 26,685 | 214,607 |

- **5 layers apart is about twice the stat points** in every realm (Lv 30 against 25: ×1.95; Lv 59 against 54: ×1.91). Twice the stats means about twice the damage and twice the HP, so a layer-9 cultivator can take on several layer-4s.
- **The free share** (3/7) goes to **Physique, Essence, Divine Sense or Agility** at 1 point each, or **Comprehension** at 2. **Dao Heart can't be bought**.
- Both roots' points add up, so a dual cultivator gets points from both.

### Skill slots

| Highest realm | Slots |
|---|---|
| 1 | 4 |
| 2 | 5 |
| 3 | 6 |
| 4 | 7 |
| 5–6 | 8 |

### Branch stages by realm

Branch stages are at Lv 10, 20 … 60 (`01-paths-and-branches.md`), and a branch can't pass its root, so each stage opens with its root's realm:

| Branch stage | Root realm needed |
|---|---|
| Lv 10: perk unlocked, first title | 1 (at its peak) |
| Lv 20: Fork 1 | 2 |
| Lv 30: second title | 3 |
| Lv 40: Fork 2 | 4 |
| Lv 50: third title | 5 |
| Lv 60: top title, capstone | 6 |

## What builds look like

| Build | Roots | Branch points | Spend | Free stats |
|---|---|---|---|---|
| **Pure** | Qi 60 | 85 Qi | Fire 60 + Sword 25 (Fork 1 taken) | ~215,000 |
| **Two arts, one root** | Qi 60 | 85 Qi | Fire 43 + Sword 42: both past their Lv 40 fork (`01-paths-and-branches.md`, Combining arts) | ~215,000 |
| **Dual (cross-side)** | Qi 55 + Body 55 (the same total cultivation) | 75 Qi + 75 Body | Fire 55 + Sword 20, Iron Body 55 + Fist 20: two capstone-level branches minus 5 layers each | ~223,000 |

- A pure build has one root at the top: the highest realm (more AP) and one capstone.
- A dual build is 5 layers lower on each root but has about as many stat points, two sets of root modifiers and branches on both sides.
- Two arts on the same root have the same points as a pure build: branches only decide where they go.

## Breakthroughs

- **Minor (layer to layer):** automatic once enough cultivation is gained.
- **Major (realm to realm, at layer 10):** each root breaks through on its own.

| | Qi path | Body path |
|---|---|---|
| Needs | A full Qi pool and a breakthrough item (Foundation Pill, Core Pill…) | Full HP and a breakthrough item (Bone Forging Elixir, Marrow Washing Bath…) |
| Success chance | Base 60%, plus a bonus from Comprehension and item quality, minus item toxicity | Base 60%, plus a bonus from Physique and item quality, minus item toxicity |
| Heart demon | A Dao Heart check (`02-stats.md`) | Same |
| Tribulation | From realm 4 (Nascent Soul and up): a death fight | From realm 4 (Dharma Body and up): a body tribulation, heavenly lightning tempering the flesh |
| Failure | Qi deviation: injury for some days, lost cultivation progress, sometimes a lost layer. Never a lost realm | Same, as a body injury |

## What a realm gives in combat

| Effect | Rule |
|---|---|
| AP | **4 + your highest realm** + Agility breakpoints (`05-combat.md`) |
| Power | No suppression rule: a higher realm or layer wins through its stats (about ×2 per 5 layers) and its breakthrough rewards (+1 AP, skill slots, branch points) |
| Power at a glance | An NPC's two realms show roughly how dangerous they are and how they fight |

A dual cultivator's weaker side is weaker because its skills scale on stats it has less of (a Qi 55 + Body 55 Fire mage's Fist skills still use its Physique), not because of a rule.

## Open questions

- **Lifespan per realm**: placeholder values in `06-progression.md`; the time system is in `07-death-and-reincarnation.md`.
- The growth rate (15% per layer) and the breakthrough jump (double points) are starting values for the simulation to tune.
- Big numbers: an Ascension cultivator has millions of HP. The UI needs short number formats (1.2M).
- Run length: settled in `07-death-and-reincarnation.md` (one life is one run; most lives end before Lv 60).
