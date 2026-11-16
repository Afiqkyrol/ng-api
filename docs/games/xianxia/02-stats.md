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

Initiative      = the higher root's level (Qi Refining or Body Refining) + Agility
                  only the higher root counts, so a dual cultivator doesn't act first just for having two
                  ties go to the higher Agility, then at random
```

Shares count only the seven attributes; Dao Heart and Fortune (below) aren't part of the total.

### AP and skill damage

- **Every cultivator has 4 AP per turn**, at every realm. Higher layers win through bigger numbers, not more actions.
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

Every layer of either root gives **free points** to place on any of the seven. It starts at 1 and grows with the realm:

| Realm | Layers | Points per layer | Points in the realm |
|---|---|---|---|
| 1 | 1–10 | 1 | 10 |
| 2 | 11–20 | 2 | 20 |
| 3 | 21–30 | 3 | 30 |
| 4 | 31–40 | 4 | 40 |
| 5 | 41–50 | 5 | 50 |
| 6 | 51–60 | 6 | 60 |

A root at Lv 60 has given 210 points. Branches no longer place points for you: every point is the player's choice.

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

Piercing is the only way past armour. It sits on **weapons and skills, not on an attribute**, so each weapon type has a role: spears around 50%, daggers and assassin arts higher, blunt weapons 0%.

## Tuning knobs

- **×20 HP per Vitality** sets how strong the safe choice is.
- **×12 armour per point** and **15% regeneration** set how strong armour is, against a burst and over a long fight.
- **Piercing %** on weapons and skills sets how much armour matters at all.

## Open questions

- **Removing Qi costs:** every skill moves to AP and cooldowns (`04-skills.md`). Decided; the rework is still to do.
- **Tuning for the small point counts:** with 1 point per layer early, the ×20 HP, ×12 armour and ×1 attack values need the simulation.
- `03-realms-and-levels.md`, `05-combat.md`, `06-progression.md`, `branches/` and the code still describe v0.4 until they're reworked.
