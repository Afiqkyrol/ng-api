# Stats: Draft v0.1

All numbers are placeholders, to be tuned in the battle simulation.

## The six stats

| Stat | Gives |
|---|---|
| **Body** | HP, physical defense, regeneration, resistance to poison and bleed |
| **Strength** | Physical damage (sword, fist, weapons), block strength |
| **Essence** | Spell damage, Qi pool, Qi regeneration |
| **Agility** | Initiative, dodge chance, AP at breakpoints |
| **Sense** (divine sense) | Accuracy, crit chance, control resistance, spell defense, summon cap |
| **Comprehension** | Skill learning, fork and fusion success, breakthrough chance, crafting quality. In combat, the attack stat for Alchemy, Artifact Refining and Formation skills only |

Plus **Fortune**, hidden: rolled at birth and changed only by events. It affects loot, encounters and discoveries. It's never raised by levels.

Players don't assign stats directly: stats come from the levels they put into root tracks and branches.

## Starting stats

Every character starts with **5 in each stat**. Origin bonuses come on top (to be designed).

## Stat gains per level

- **Root track level: 3 stat points.** Both roots also give **+1 Comprehension every 5 levels**.
- **Branch level: 4 stat points.** Every branch spends the same 4 points, so branches differ in *where* the points go, not in how many.
- **Hybrids give no stats**, only their perk; otherwise a hybrid would count the same levels twice.
- Each branch raises at least two stats. Comprehension is kept rare.

### Root tracks

| Track | Body | Strength | Essence | Agility | Sense | Comprehension |
|---|---|---|---|---|---|---|
| Qi Refining | | | 2 | | 1 | +1 every 5 levels |
| Body Refining | 2 | 1 | | | | +1 every 5 levels |

### Qi side: element branches

| Branch | Body | Strength | Essence | Agility | Sense | Comprehension |
|---|---|---|---|---|---|---|
| Fire | | | 3 | | 1 | |
| Water | | | 2 | | 1 | 1 |
| Wood | 2 | | 2 | | | |
| Metal | | 1 | 2 | | 1 | |
| Earth | 2 | 1 | 1 | | | |
| Lightning | | | 2 | 2 | | |
| Ice | | | 2 | | 2 | |
| Wind | | | 1 | 2 | 1 | |
| Light | 1 | | 2 | | 1 | |
| Dark | | | 1 | | 2 | 1 |

### Qi side: other branches

| Branch | Body | Strength | Essence | Agility | Sense | Comprehension |
|---|---|---|---|---|---|---|
| Sword | | 2 | 1 | 1 | | |
| Ghost | | | 1 | | 2 | 1 |
| Talisman | | | 2 | | 1 | 1 |
| Formation | | | 2 | | | 2 |
| Alchemy | 1 | | 1 | | | 2 |
| Artifact Refining | | 1 | 1 | | | 2 |
| Beast Taming | 1 | 1 | | | 2 | |
| Illusion | | | | | 3 | 1 |
| Sound | | | 1 | 1 | 2 | |

### Body side

| Branch | Body | Strength | Essence | Agility | Sense | Comprehension |
|---|---|---|---|---|---|---|
| Iron Body | 3 | 1 | | | | |
| Fist Arts | | 2 | | 2 | | |
| Blood Refining | 2 | 2 | | | | |
| Saber | 1 | 3 | | | | |
| Spear | 1 | 2 | | 1 | | |
| Archery | | 1 | | 2 | 1 | |
| Shadow | | | | 3 | 1 | |
| Hidden Weapons | | | | 2 | 2 | |
| Shield | 3 | | | | 1 | |
| Bloodline | 2 | 1 | | 1 | | |
| Staff | 1 | 2 | | 1 | | |

### Where each stat comes from

| Stat | Main sources |
|---|---|
| Body | Body Refining, Iron Body, Shield, Blood, Bloodline, Wood, Earth, Saber, Spear, Staff, Light, Alchemy, Beast |
| Strength | Saber, Sword, Fist, Blood, Spear, Staff, Iron Body, Bloodline, Earth, Metal, Artifact, Beast, Archery, Body Refining |
| Essence | Qi Refining, all elements, Sword, Ghost, Talisman, Formation, Alchemy, Artifact, Sound |
| Agility | Shadow, Fist, Lightning, Wind, Archery, Hidden Weapons, Sword, Spear, Bloodline, Staff, Sound |
| Sense | Illusion, Ghost, Ice, Dark, Beast, Sound, Hidden Weapons, Qi Refining, Fire, Water, Metal, Wind, Light, Talisman, Archery, Shadow, Shield |
| Comprehension | Formation, Alchemy, Artifact (2 each); Water, Dark, Ghost, Talisman, Illusion (1 each); roots every 5 levels |

## Combat values from stats

```
HP              = 100 + Body × 12
Physical def    = Body × 2 + armour
Spell def       = Sense × 2 + robe
Physical atk    = Strength × 3 + weapon
Spell atk       = Essence × 3 + focus artifact
Craft atk       = Comprehension × 3 + own creation   (Alchemy, Artifact Refining, Formation skills)
Soul atk        = Sense × 3 + focus                  (Ghost, Illusion, Sound skills; against spell def)
Impact atk      = Body × 3 + armour                  (Iron Body, Shield, Bloodline skills)
Hybrid atk      = average of the two branches' attack values   (hybrid skills)
Skill Qi costs are a % of max Qi; see 04-skills.md.
Qi pool         = 50 + Essence × 5          regen 10% per turn
Block           = 40% + Strength × 0.3%     max 70%
Dodge           = 50% + (Agility − attacker's Agility) × 0.5%    20%–85%, −15% against heavy attacks
Crit chance     = 5% + (Sense − target's Sense) × 0.4%           max 40%, crit ×1.5
Summon cap      = 1 + Sense ÷ 25
AP per turn     = 4 + major realm + 1 at Agility 20 / 50 / 100
Initiative      = Agility + small random roll
```

## Example: a Fire magic swordsman

Qi Refining 30, Body Refining 10, Sword 30, Fire 20:

| | Body | Strength | Essence | Agility | Sense | Comprehension |
|---|---|---|---|---|---|---|
| Start | 5 | 5 | 5 | 5 | 5 | 5 |
| Qi Refining 30 | | | 60 | | 30 | 6 |
| Body Refining 10 | 20 | 10 | | | | 2 |
| Sword 30 | | 60 | 30 | 30 | | |
| Fire 20 | | | 60 | | 20 | |
| **Total** | **25** | **75** | **155** | **35** | **55** | **13** |

→ 400 HP, strong sword hits, a very deep Qi pool and strong spells, an extra AP from Agility, but fragile: low Body means a heavy hitter can take this character down quickly.

## Open questions

- Whether matching roots give more stats or only faster levelling (currently: faster levelling only).
- Origin stat bonuses.

Points per level, total points and realms are settled in `03-realms-and-levels.md`. Per-realm stat caps are dropped: the realm's level cap limits stats instead.
