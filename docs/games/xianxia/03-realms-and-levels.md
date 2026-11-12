# Realms and Levels: Draft v0.1

All numbers are placeholders, to be tuned in the battle simulation.

## Three kinds of level

| Level | Range | What it is |
|---|---|---|
| **Cultivation level** | 1–60 | The character's overall level. Raised by gaining cultivation (from fights, meditation, pills…; the sources belong in the progression doc) |
| **Root track level** | 1–60 | Qi Refining / Body Refining. Raised by spending points |
| **Branch level** | 1–60 | Sword, Fire, Iron Body… Raised by spending points |

Cultivation levels give points; points buy root and branch levels; root and branch levels give stats and perks.

## Realms

Every 10 cultivation levels form a realm. Inside a realm, levels are called **layers** (Foundation Establishment, layer 4).

| Realm | Cultivation levels | Root and branch level cap |
|---|---|---|
| 1. Qi Condensation | 1–10 | 10 |
| 2. Foundation Establishment | 11–20 | 20 |
| 3. Core Formation | 21–30 | 30 |
| 4. Nascent Soul | 31–40 | 40 |
| 5. Soul Transformation | 41–50 | 50 |
| 6. Ascension | 51–60 | 60 |

- **Level cap:** in realm *N*, no root or branch can go above *N* × 10. This replaces the per-realm stat caps from the earlier draft: stats are limited because levels are.
- A branch still can't be higher than its root.
- More realms can be added later above Ascension.

### Milestones by realm

The cap means branch milestones arrive in step with the realms:

| Branch milestone | Earliest realm |
|---|---|
| Lv 10: perk unlocked | 1. Qi Condensation (at its peak) |
| Lv 25: Fork 1 | 3. Core Formation |
| Lv 40: second title | 4. Nascent Soul |
| Lv 50: Fork 2 | 5. Soul Transformation |
| Lv 60: top title, capstone | 6. Ascension |

## Points

| Source | Points |
|---|---|
| Character creation | 5 |
| Each cultivation level | 2 |
| Each major breakthrough (5 in total) | 5 |
| **Total at Ascension layer 10** | **150** |

That is exactly **25 points per realm**:

| End of realm | Total points |
|---|---|
| 1. Qi Condensation | 25 |
| 2. Foundation | 50 |
| 3. Core Formation | 75 |
| 4. Nascent Soul | 100 |
| 5. Soul Transformation | 125 |
| 6. Ascension | 150 |

## What 150 points buys

| Build | Spend | Result |
|---|---|---|
| **Pure** | Qi 60 + Sword 60 + 30 spare | One capstone (Sword Immortal), plus a second branch at 30 (e.g. Fire 30, Fork 1 taken) |
| **Same-side hybrid** | Qi 50 + Sword 50 + Fire 50 | No capstone, but both branches have both forks, and the Element Sword hybrid reaches its top title (lower branch ≥ 45) |
| **Cross-side hybrid** | Qi 37 + Body 37 + Sword 37 + Iron Body 37 | Needs two roots, so each branch only reaches ~37. Cross-side milestones are lower (15 / 25 / 35), so Sword Body still reaches its top title |
| **Spread** | Qi 40 + Sword 40 + Fire 30 + Lightning 30 + 10 spare | Many perks at mid levels, no fork 2 anywhere |

Cross-side hybrids are the most expensive, because they need both roots. To keep them worth building, their milestones are lower: fork at 25 and top title at 35, instead of 30 and 45 (see `01-paths-and-branches.md`).

## Breakthroughs

- **Minor (layer to layer):** happens as soon as enough cultivation is gained.
- **Major (realm to realm, at layer 10):** needs a full Qi pool, a breakthrough item (for example a Foundation Pill) and a success roll.
  - Success chance: base 60%, plus Comprehension and pill quality, minus pill toxicity.
  - **Failure (qi deviation):** an injury for some days and lost cultivation progress, and sometimes a drop of one layer. Never a lost realm.
- Breakthroughs into the later realms (Nascent Soul and up) can come with a **tribulation**: a death fight, tied to the death and reincarnation rules.

## What a realm gives in combat

| Effect | Rule |
|---|---|
| AP | +1 per major realm (AP = 4 + realm number + Agility breakpoints) |
| Realm suppression | Per realm below the enemy: you deal 60% damage and take 140%. Some skills and builds reduce this |
| Power at a glance | An NPC's realm tells the player roughly how dangerous they are |

## Open questions

- **Lifespan per realm** (dying of old age if stuck in a realm), tied to the time system.
- Where cultivation comes from and how fast (progression doc).
- Whether 60 levels and 6 realms is the right length for one run.
