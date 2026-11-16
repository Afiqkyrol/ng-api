# Stats: Draft v0.5

All numbers are placeholders, to be tuned in the battle simulation.

v0.5: **a fresh start.** Seven attributes, each with one clear job. HP and two armours are three layers of health: armour soaks its own damage type and regenerates, HP doesn't. The Qi pool and Protective Qi are gone; skills will cost only AP and cooldowns (Qi costs are removed in a later pass). v0.4 and earlier (power-based shares, Protective Qi, Physique as HP and attack) are in git history.

## Design rules

1. **Attack attributes belong to one archetype; defense and crit attributes matter to everyone.** A sword user and a fire mage each have one attack attribute, then compete for the same defensive and crit attributes.
2. **No attribute gives attack and defense together.** One stat never makes a build both strong and safe.
3. **Crit is split over two attributes**: chance and damage. A crit build invests twice.
4. **Accuracy and dodge sit on different attributes**, so an evasive build is countered by investment, not by a hard counter.
5. **Each armour comes from its own attribute.** Being safe against both damage types costs two attributes.

## The attributes

| Attribute | Gives | Who wants it |
|---|---|---|
| **Vitality** | HP | Everyone |
| **Physique** | Physical armour | Anyone facing weapons and bodies |
| **Divine Sense** | Spell armour | Anyone facing mages |
| **Strength** | Physical attack | Weapon and body builds |
| **Essence** | Spell attack | Spell builds |
| **Agility** | Dodge, crit chance | Evasive and crit builds |
| **Comprehension** | Accuracy, crit damage | Crit builds, and anyone facing evasive enemies |

```
HP              = 20 + Vitality × 20
Physical armour = Physique × 12 + gear
Spell armour    = Divine Sense × 12 + gear
Physical attack = Strength × 1 + weapon
Spell attack    = Essence × 1 + focus

"share" = the attribute ÷ the total of your seven attributes
Crit chance     = 5% + Agility share × 50%               max 50%
Crit damage     = 150% + Comprehension share × 100%
Hit chance      = 90% + (attacker's Comprehension share − defender's Agility share) × 60%, between 25% and 95%

Initiative      = the higher root's level (Qi Refining or Body Refining) × (1 + Agility share)
                  only the higher root counts, so a dual cultivator doesn't act first just for having two
                  ties go to the higher Agility, then at random
                  (decided 17 November 2026: it was the level + the Agility value, which grows with every layer,
                  so any build that put points in Agility always went first; the first art that did, Shadow,
                  won 70-97% from realm 4 largely on going first)
```

Shares count only the seven attributes; Dao Heart and Fortune (below) aren't part of the total.

### AP and skill damage

- **Every cultivator has 4 AP per turn**, at every realm. Higher layers win through bigger numbers, not more actions.
- **Guard** is a skill every fighter has, beside its art's: **1 AP**, no cooldown, once a turn. Until your next turn, **hits on you deal ×0.75**. Damage over time (Bleed, Corpse Poison, Burn) isn't lowered. Simulated (16 November 2026, `sim-reports/`): at 2 AP the AI guarded about 0.4 times a fight (2 AP of attack was worth more than a quarter of one round's damage); at **1 AP it guards about once a fight**, more when the next round could kill it, and arts that deal damage over time gain a little from it.
- **A skill's damage is a % of attack**, so a skill stays as useful at Lv 60 as at Lv 1:

```
Damage = attack × skill %
1 AP ≈ 100%     2 AP ≈ 220%     3 AP ≈ 350%     (bigger skills carry cooldowns)
```

With attack at ×1 (not ×3), two equal builds take about **5 turns** to kill each other at every level, without gear or crits (a hand simulation: 3 AP + 1 AP on the first turn, 2 + 2 while the 3 AP skill cools down, armour regenerating). At ×3 it was 2 turns, and whoever acted first won. Weapons, focus and crits should bring it to about 3–4 turns.

### Breakthrough chance

Each root's major breakthroughs draw on two attributes (the rest of the chance is in `06-progression.md`):

```
Qi Refining     + (Divine Sense + Essence) share × 30%      max +15%
Body Refining   + (Physique + Strength) share × 30%         max +15%
```

## Event-only values

**Dao Heart** and **Fortune** can't be raised with points. Only events change them: breakthroughs, heart demons, tribulations, story choices.

| Value | What it does |
|---|---|
| **Dao Heart** | Heart demon checks at major breakthroughs, Qi deviation checks, tribulation resistance, resistance to Fear, Charm and Illusion |
| **Fortune** (hidden) | Loot, encounters, discoveries; rolled at birth |

## Gaining attributes

A new character starts with **10 free points** to place (origins may add more), so Lv 1 already has a shape. The base HP is low (20) so points matter from the first layer: with these values a fight between equal builds lasts about the same number of turns at every level, and Lv 1 → Lv 10 roughly doubles HP plus armour.

Every layer of either root gives two kinds of points: **free points** the player places on any of the seven, and a **root bonus** placed by the root itself.

```
Free points from layer L     = 1.15^(L − 1)                  (1 at Lv 1, 3.5 at Lv 10, 58 at Lv 30, 3,812 at Lv 60)
Root bonus from layer L      = the same amount, split 2 : 1 : 1
  Qi Refining                  Vitality : Divine Sense : Essence
  Body Refining                Vitality : Physique : Strength
Major breakthrough into L    = a root bonus of 4 × that layer's amount, same split (Lv 11, 21, 31, 41, 51)
```

Values are kept with decimals; the sheet shows whole numbers. Branches no longer place points: free points are always the player's choice.

**As built in the live game** (engine switch, stage 3, `30-engine-switch.md`): free points come from every layer of **both** roots plus the starting 10; a major breakthrough layer gives its own root bonus and **4 more times** (5× in all, as the simulation's `Build.profile` has it); an empty focus follows the simulation's split for the stronger root; every attribute costs one free point. **Event checks** read an attribute's share of every attribute **but Vitality**, plus Dao Heart (Vitality holds half of every root bonus, so it would drown every other share); the targets were scaled × 6/7 when Strength joined the six. Dao Heart also grows by a seventh of each major breakthrough layer's points.

**Why the points grow 15% a layer.** Layer costs grow 20% a layer (`06-progression.md`), so the last 4 layers of a root cost about as much as a second root from 1 to 56. If points grew by a step per realm, a dual cultivator at Qi 56 + Body 56 would get over 10× the points of a pure Qi 60 for the same effort. At 15% a layer, the same effort gives the dual cultivator about 22% more points, mostly the second root's Vitality and Physique, while the pure cultivator keeps more attack. In a duel at that effort, each kills the other in about 12 turns: an even match. (20% a layer, matching the cost, gave the pure cultivator the win, 10 turns against 15.)

### Simulated: a spell build on a pure Qi root

10 starting points; free points split 40% Essence, 30% Vitality, 20% Divine Sense, 10% Physique; no gear or crits; 4 AP of skills a turn (450%, then 440% while the 3 AP skill cools down); armour regenerating.

| Level | Free points so far | Root bonus so far | HP | Physical armour | Spell armour | Spell attack |
|---|---|---|---|---|---|---|
| 1 | 1 | 1 | 96 | 13 | 29 | 5 |
| 10 | 20 | 20 | 405 | 36 | 134 | 17 |
| 11 (breakthrough) | 24 | 41 | 631 | 41 | 204 | 24 |
| 30 | 435 | 516 | 7,852 | 534 | 2,617 | 307 |
| 31 (breakthrough) | 501 | 847 | 11,560 | 613 | 3,769 | 416 |
| 60 | 29,220 | 34,973 | 525,126 | 35,076 | 175,070 | 20,435 |

- **A major breakthrough is a jump:** Lv 10 → 11 gives +56% HP and +41% attack; a normal layer gives about 15%.
- **Fights between equal builds** last about **7 turns** hitting the weaker armour and **11–12** hitting the stronger, at every level. The numbers grow large (HP in the hundreds of thousands at Lv 60), but the rhythm of a fight doesn't change.

## Crafted items

Talismans, formations, poison pills and thrown hidden weapons carry their **own damage**, set when they're made: the item's grade and the maker's level in the craft branch (Talisman, Formation, Alchemy, Artifact Refining). Using one adds the user's attack:

- **Talismans, formations, pills:** spell damage, + the user's Essence. They hit spell armour.
- **Hidden weapons and thrown artifacts:** physical damage, + the user's Strength. They hit physical armour.

So any build can use a talisman, and a crafter's edge is making better ones, not a crafting attribute. Crafting quality comes from the craft branch's level, not from an attribute.

## Divine Sense outside combat

Divine Sense keeps the soul's perception. None of it touches combat numbers, so it doesn't upset the balance; it gives a reason to raise Divine Sense beyond spell armour.

| Use | Rule (placeholder) |
|---|---|
| **Spot an ambush** | Your side's best Divine Sense × (1 + random 0–20%) against the ambusher's Agility. Win: no ambush. Win by more than 20%: you ambush them instead |
| **Read an enemy** | Realm: always. HP and armour: your Divine Sense ≥ half of theirs. Attributes and skills: yours ≥ theirs |
| **Search** | Finds herbs, treasures and hidden paths; more Divine Sense finds rarer things |

## HP and armour

HP, physical armour and spell armour are three bars. Armour is a layer of HP that blocks only its own damage type.

1. A hit's **piercing %** goes straight to HP. The rest goes to the matching armour: physical attacks to physical armour, spells to spell armour. The other armour does nothing against it.
2. When that armour reaches 0, the **rest spills into HP**.
3. **Armour regenerates 15% of its maximum at the start of your turn**, every turn, whether or not you were hit. **HP doesn't regenerate**: it comes back only from healing skills, pills or rest.
4. Crits multiply the damage **before** it's split.
5. **Crowd control doesn't depend on armour.** Statuses land by their own chance, resistances and accuracy, whether or not armour is up. (In DOS2, statuses waited for the armour to fall, so parties went all-physical or all-magic. Here a hybrid build is an advantage: it hits whichever armour is lower.)

### Examples

A cultivator with 100 HP, 100 physical armour, 100 spell armour:

- **Fireball, 160 damage:** spell armour soaks 100 → 0, the other 60 spills into HP → **40 HP**. Physical armour stays 100.
- **Spear thrust, 50 damage, 50% piercing:** 25 to physical armour → 75, 25 to HP → **75 HP**.
- **Next turn:** both armours regenerate 15 (15% of 100). Spell armour 0 → 15, physical 75 → 90. HP stays where it was.

### Why armour gives less per point than Vitality

Armour comes back every turn and HP doesn't, so a point of armour must give less than a point of Vitality (12 against 20) or nobody would take Vitality. That makes a trade:

- **HP:** more of it, but every point lost stays lost.
- **Armour:** less of it, but it keeps coming back, so it's strong in long fights.
- **Burst** (one big hit) beats armour, because regeneration never gets a turn to work. Steady damage is what armour handles best.

### Piercing

Piercing is the only way past armour. It sits on **weapons and skills, not on an attribute**, so each weapon type has a role. Piercing below about 50% changes nothing (armour is always stripped before HP runs out), so it's either high or none: spears 75% at ×0.9 attack, throwing needles 100% at ×0.7, the rest 0% (`09-items-and-equipment.md`, Piercing per weapon type).

## Damage types and resistances

Every hit has a **damage type**: **physical**, an **element** (Lightning, Fire, Water …), or **Poison** (corpse poison, `branches/corpse.md`). Element and Poison damage are spell damage: they hit **spell armour**, and each has its own resistance.

- **Every character starts with all resistances at 0%.** Arts, gear and events add them.
- **Element resistance** lowers that element's damage by its %, **before** the damage meets armour: a 400 Lightning hit against 30% Lightning resistance is 280, which then goes to spell armour and HP as usual.
- **Status resistance** (Paralyze, Burn, Stun …) lowers the status's chance by its %: a 30% Paralyze against 40% Paralyze resistance lands 18% of the time.
- **Lowering or ignoring a resistance** (Thunder's Ionised, Piercing Thunder) takes it **down to 0, never below**: it cancels a resistance, it doesn't make a weakness. Only an art's own weakness is negative (sim, 16 November 2026).
- **Caps:** each art caps what it gives (Thunder: Lightning resistance 45%, Paralyze resistance 40%; `branches/`), and **no resistance goes above 75%** in total, so nothing is ever immune.
- **Weaknesses are negative resistance.** An element art also lowers the resistance to the element that counters it (Thunder: Earth, −5% at each realm's peak, −30% at Lv 60). Negative resistance raises the damage: −30% Earth resistance takes Earth hits ×1.3. **It never goes below −50%.** This replaces the fixed ×1.3 / ×0.75 element cycle (`05-combat.md`, Elements): a weakness grows as the art deepens, and gear or other arts can cover it.
- Order of a hit: dodge, then crit, then element resistance, then piercing, armour and HP.

## Tuning knobs

- **×20 HP per Vitality** sets how strong the safe choice is.
- **×12 armour per point** and **15% regeneration** set how strong armour is, against a burst and over a long fight.
- **Piercing %** on weapons and skills sets how much armour matters at all.

## Open questions

- **Removing Qi costs:** every skill moves to AP and cooldowns (`04-skills.md`). Decided; the rework is still to do.
- **Tuning:** the ×20 HP, ×12 armour, ×1 attack, 15% growth and 4× breakthrough values need the battle simulation. Fights at 7 turns (weak armour) may want gear and crits to bring them to 3–4.
- `03-realms-and-levels.md`, `05-combat.md`, `06-progression.md`, `branches/` and the code still describe v0.4 until they're reworked.
