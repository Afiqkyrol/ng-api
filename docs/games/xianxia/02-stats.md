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
HP              = 100 + Vitality × 20
Physical armour = Physique × 12 + gear
Spell armour    = Divine Sense × 12 + gear
Physical attack = Strength × 3 + weapon
Spell attack    = Essence × 3 + focus

"share" = the attribute ÷ the total of your seven attributes
Crit chance     = 5% + Agility share × 50%               max 50%
Crit damage     = 150% + Comprehension share × 100%
Hit chance      = 90% + (attacker's Comprehension share − defender's Agility share) × 60%, between 25% and 95%
```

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

- **Turn order:** if combat keeps initiative, it needs a source. Agility is the natural home, but that makes Agility the strongest attribute.
- **Cultivation side:** breakthrough chance, heart demons, Qi deviation and crafting no longer have an attribute. They could stay off attributes (items, places, events) or take a light link to Comprehension and Divine Sense.
- **Dao Heart and Fortune** aren't in the seven. Whether they stay as hidden or event-only values is open.
- **Out-of-combat Divine Sense** (detection, reading enemies, searching) isn't decided yet.
- **How attributes are gained** per layer and per branch (`03-realms-and-levels.md`, `branches/`) needs redoing for seven attributes.
- **Removing Qi costs:** every skill moves to AP and cooldowns (`04-skills.md`).
- `05-combat.md`, `branches/` and the code still describe v0.4 until they're reworked.
