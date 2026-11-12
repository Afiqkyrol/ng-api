# Realms and Levels: Draft v0.3

All numbers are placeholders, to be tuned in the battle simulation.

v0.3: Qi and Body are **two separate cultivation bases**, each with its own realm. There is no overall character level and no points to spend on the roots: a root rises by cultivating it, and its layers give the points for its branches.

## Two kinds of level

| Level | Range | What it is | How it rises |
|---|---|---|---|
| **Root** (cultivation base) | 0–60 | **Qi Refining** and **Body Refining**. Each one's level is its realm and layer | Cultivation (below) |
| **Branch** (technique) | 0–60 | Sword, Fire, Iron Body… Each belongs to one root | Branch points from that root's layers |

## Cultivation

- Fights, events, meditation, pills and treasures give **cultivation**, a single pool. The player chooses which root it goes into.
- Some resources only help one root: a Foundation Pill only helps Qi Refining, a medicinal bath only Body Refining.
- Each layer costs more cultivation than the last. The curve belongs in the progression doc; the target is that a pure build (Qi 60) and a dual build (for example Qi 45 + Body 30) cost about the same in total.
- A new character starts with one root at Lv 1 (from their origin) and the other at 0.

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
| **Free stat points** | **The realm number**: 1 per layer in realm 1, 2 in realm 2 … 6 in realm 6 |

Every **major breakthrough** (into the next realm) also gives:

| Reward | Amount |
|---|---|
| Branch points | **+5** for that root's branches |
| Unlock | The root's breakthrough reward (`roots/`), and +1 skill slot if this is now your highest realm (below) |
| Dao Heart | +2 (`02-stats.md`) |

### Totals per root at Lv 60

| | Per realm | Total |
|---|---|---|
| Branch points | 10 per realm + 5 per major breakthrough (5 breakthroughs) | **85** |
| Free stat points | 10, 20, 30, 40, 50, 60 | **210** |

### Free stat points

- Spent on **Physique, Essence, Divine Sense or Agility** at 1 point each, or **Comprehension** at 2 points each.
- **Dao Heart can't be bought**: it comes from will branches and events.
- They come from either root's layers, so a dual cultivator gets them from both.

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
| **Pure** | Qi 60 | 85 Qi | Fire 60 + Sword 25 (Fork 1 taken) | 210 |
| **Same-side hybrid** | Qi 60 | 85 Qi | Fire 43 + Sword 42: the Element Sword hybrid reaches its top title (lower branch ≥ 35) | 210 |
| **Dual (cross-side)** | Qi 45 + Body 30 | 65 Qi + 40 Body | Fire 35 + Sword 30, Iron Body 30 + 10 spare: Sword Body reaches its top title (cross-side milestones 15 / 20 / 30) | 125 + 60 = 185 |

- A pure build has the highest realm (more AP, the strongest stat layers) and one capstone.
- A dual build has two realms below the pure build's, but two sets of root modifiers and branches on both sides. Its weaker realm counts for the skills of that side (realm suppression, below).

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
| Realm suppression | ×0.6 per realm below the target, ×1.4 per realm above (max 3). **Attacker:** the realm of the root behind the skill (a Fire skill uses the Qi realm, a Fist skill the Body realm); Basic Strike uses the higher realm; hybrid skills use the **lower** of the two. **Defender:** their highest realm |
| Power at a glance | An NPC's two realms show roughly how dangerous they are and how they fight |

Example: Qi realm 4 and Body realm 1, against a realm 3 enemy. Fire skills hit at ×1.4, Fist skills at ×0.6 × 0.6 = ×0.36.

## Open questions

- **The cultivation curve** (cost per layer) and where cultivation comes from (progression doc).
- **Lifespan per realm** (dying of old age if stuck), tied to a time system not yet designed.
- Whether realm suppression should be smaller now that stat points also grow with the realm.
- Whether 60 levels and 6 realms per root is the right length for one run.
