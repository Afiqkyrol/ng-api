# 07 — Elements and Spell Combinations

## The 9 elements

| Element | Theme | Rarity (proposed) |
|---|---|---|
| Fire | Burning, explosions, heat | Common |
| Water | Waves, pressure, healing flow | Common |
| Earth | Stone, defense, terrain | Common |
| Wind | Speed, cutting gusts, air | Common |
| Thunder | Lightning, paralysis, burst damage | Common |
| Light | Holy power, healing, purification | Uncommon |
| Dark | Curses, fear, life drain | Uncommon |
| Time | Haste, slow, rewind, aging | Rare |
| Space | Teleport, gravity, barriers, distortion | Rare |

## Rules
1. **Every spell has at least one element.** No elementless spells.
2. A spell has **one or two** elements. Two-element spells are combination spells (see table below).
3. A character can only learn and cast a spell if they have affinity with **every** element in it.

## Element affinity

Each character has an affinity value for each of the 9 elements, stored in the database.

**Proposed range:** 0–100. Most characters have affinity in only 1–3 elements.

| Affinity | Tier | Can cast? | Spell power multiplier (proposed) |
|---|---|---|---|
| 0 | None | No | — |
| 1–20 | Low | Basic spells only | ×0.8 |
| 21–50 | Medium | Yes | ×1.0 |
| 51–80 | High | Yes | ×1.2 |
| 81–100 | Supreme | Yes, incl. ultimate spells | ×1.5 |

**Combination spells (proposed):** need at least **Medium (21+)** in both elements. Multiplier = average of the two elements' multipliers.

**Spell damage (proposed):**
```
Spell damage = (spell base + INT × 2) × caster affinity multiplier
               × matchup multiplier × (1 − defender's elemental resistance)
```
Armor Rating does **not** reduce spell damage.

## Elemental resistance

Affinity also protects: a character resists spells of elements they have affinity with.

```
Elemental resistance = defender's affinity in that element ÷ 2   (%, max 50%)
```
- Fire affinity 60 → takes 30% less damage from Fire spells.
- **Combination spells:** use the average of the defender's affinity in both elements (e.g. Lava vs. Fire 60, Earth 0 → average 30 → 15% resistance).

## Affinity growth (proposed)

| Source | Gain |
|---|---|
| Starting | The rift gives the avatar 2 random elements at 21–35 affinity (Medium tier) (plus any from the starting skill) |
| Using spells | +1 per 10 successful casts of that element |
| Training | +1 to +5 at a mage institution, costs money and days |
| Rare potions | +3 to +5 permanently |
| Artifacts | Bonus while equipped |
| Story awakening | Large gains or a brand-new element, decided by the AI at dramatic moments |

## Monster weaknesses
Besides the matchup cycle, monsters can have their own weaknesses and resistances (e.g. undead weak to Light and Fire, golems resist Earth).

## Elemental physical skills
Physical skills can carry an element (e.g. Flame Slash). They scale with STR/DEX, armor applies, and the element adds matchup and resistance on top. They require affinity in that element.

## Three-element spells
Exist as rare ultimate spells. They need **51+ affinity in all three elements** and are learned only from story events or legendary items. The AI names and designs them when they appear.

## Element matchups (proposed)

**Natural cycle** — each element is strong against the next:

```
Water → Fire → Wind → Earth → Thunder → Water
```
- Water puts out Fire
- Fire is fed by and overpowers Wind
- Wind erodes Earth
- Earth grounds Thunder
- Thunder conducts through Water

**Opposites** — Light and Dark are strong against each other.

**Time and Space** — neutral against everything; their strength is utility (control, movement, defense), not matchups.

| Matchup | Multiplier (proposed) |
|---|---|
| Strong against target | ×1.5 |
| Neutral | ×1.0 |
| Weak against target (target is strong vs. you) | ×0.75 |

For combination spells, use the **better** matchup of the two elements.

## The 36 combination elements

| # | Elements | Combination | Effect idea |
|---|---|---|---|
| 1 | Fire + Earth | **Lava** | Molten ground, burns over time, terrain hazard |
| 2 | Water + Wind | **Ice** | Freeze, slow, ice walls and spears |
| 3 | Fire + Water | **Steam** | Scalding mist, blinds and lowers accuracy |
| 4 | Fire + Wind | **Inferno** | Spreading firestorm, wide area damage |
| 5 | Fire + Thunder | **Plasma** | Concentrated beam, pierces armor |
| 6 | Earth + Water | **Wood** | Vines, roots, binding, slow healing |
| 7 | Earth + Wind | **Sand** | Sandstorm, blinding, burial |
| 8 | Earth + Thunder | **Magnetism** | Pull/repel metal, disarm, metal shards |
| 9 | Thunder + Water | **Storm** | Rain of lightning strikes over an area |
| 10 | Thunder + Wind | **Tempest** | Lightning tornado, knockback and paralysis |
| 11 | Light + Fire | **Solar** | Sun flare, burns and blinds, strong vs. undead |
| 12 | Light + Earth | **Crystal** | Crystal armor, prisms that reflect spells |
| 13 | Light + Thunder | **Judgment** | Holy lightning, single-target execution strike |
| 14 | Light + Water | **Purification** | Cleanse curses and poison, healing rain |
| 15 | Light + Wind | **Aurora** | Shimmering veil, buffs allies, confuses enemies |
| 16 | Light + Time | **Dawn** | Restore wounds over time, revive |
| 17 | Light + Space | **Starlight** | Beams from the sky, long-range bombardment |
| 18 | Light + Dark | **Eclipse** | Annihilation, ignores resistances, very rare |
| 19 | Dark + Fire | **Hellfire** | Black flames that can't be put out by water |
| 20 | Dark + Earth | **Grave** | Raise the dead, cursed ground |
| 21 | Dark + Thunder | **Calamity** | Black lightning, damage plus fear |
| 22 | Dark + Water | **Blood** | Control blood, life drain |
| 23 | Dark + Wind | **Miasma** | Poison fog, plague, weakens over time |
| 24 | Dark + Time | **Decay** | Age targets, rot armor and weapons |
| 25 | Dark + Space | **Void** | Black hole, erase matter, devour spells |
| 26 | Fire + Time | **Phoenix** | Burn and be reborn, self-revive once |
| 27 | Fire + Space | **Nova** | Star explosion, massive area burst |
| 28 | Earth + Time | **Petrify** | Turn targets to stone |
| 29 | Earth + Space | **Gravity** | Crush, pin down, float objects |
| 30 | Thunder + Time | **Flash** | Lightning speed, act twice in a turn |
| 31 | Thunder + Space | **Warp** | Teleport strike, blink through enemies |
| 32 | Water + Time | **Tide** | Ebb and flow, rewind an ally's last injury |
| 33 | Water + Space | **Mirror** | Reflect attacks, portals through water |
| 34 | Wind + Time | **Erosion** | Wear down armor and defenses over turns |
| 35 | Wind + Space | **Vacuum** | Remove air, silence casters, suffocate |
| 36 | Time + Space | **Rift** | Tear reality, banish, stop time in an area |

## Quick reference grid

|  | Light | Fire | Earth | Thunder | Water | Wind | Time | Space |
|---|---|---|---|---|---|---|---|---|
| **Dark** | Eclipse | Hellfire | Grave | Calamity | Blood | Miasma | Decay | Void |
| **Light** | — | Solar | Crystal | Judgment | Purification | Aurora | Dawn | Starlight |
| **Fire** | | — | Lava | Plasma | Steam | Inferno | Phoenix | Nova |
| **Earth** | | | — | Magnetism | Wood | Sand | Petrify | Gravity |
| **Thunder** | | | | — | Storm | Tempest | Flash | Warp |
| **Water** | | | | | — | Ice | Tide | Mirror |
| **Wind** | | | | | | — | Erosion | Vacuum |
| **Time** | | | | | | | — | Rift |

## Example spells

```json
{"power_id": "fireball",   "elements": ["fire"],          "base_power": 25, "cost": {"mp": 30}}
{"power_id": "frost_lance", "elements": ["water", "wind"], "base_power": 40, "cost": {"mp": 50}}
{"power_id": "lava_field", "elements": ["fire", "earth"],  "base_power": 35, "cost": {"mp": 60}, "effect": "burn_area_3_turns"}
```
