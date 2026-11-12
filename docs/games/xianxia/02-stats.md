# Stats: Draft v0.3

All numbers are placeholders, to be tuned in the battle simulation.

v0.3: stats now come from free points (root layers), branches and events; roots give modifiers. v0.2 reworked the stat list: Body and Strength merge into **Physique**, Sense becomes **Divine Sense** with uses for every build, crit moves to **Comprehension**, and **Dao Heart** is new. Per-branch stat splits are in `branches/`.

## Design rule

Every stat has **a part every cultivator wants** and **an offensive part for its own builds**, so no stat is a dead stat for a whole group of builds. Example: Physique gives HP to everyone, but only body cultivators attack with it.

## The stats

| Stat | For every cultivator | For its own builds |
|---|---|---|
| **Physique** | HP, physical defense, part of spell defense, regeneration, resistance to poison and bleed | Physical and impact attack, block strength |
| **Essence** (Qi) | Qi pool, Qi regeneration, part of spell defense | Spell attack |
| **Divine Sense** | Accuracy, detection (ambushes, hidden enemies, treasures), reading enemies, control of flying swords and artifacts, spell and soul defense, control resistance | Soul attack (Ghost, Illusion, Sound), summon cap |
| **Agility** | AP at breakpoints, initiative, dodge | Speed builds (Shadow, Fist, Lightning, Wind) |
| **Comprehension** | Crit chance, skill learning, fork and fusion success, breakthrough chance | Craft attack (Alchemy, Artifact Refining, Formation), crafting quality |
| **Dao Heart** | Resisting fear, charm and illusion; heart demon, Qi deviation and tribulation checks | Perks that test the will: Sword Intent, demonic and righteous paths |
| **Fortune** (hidden) | Loot, encounters, discoveries | — |

- **Fortune** is rolled at birth and changed only by events. It's never raised by levels.
- Stats come from three places: **free stat points** from root layers (the player chooses), **branch levels** (fixed per branch), and events (Dao Heart). Root tracks themselves give modifiers, not stats.

## Not stats

| | What it is |
|---|---|
| **Spiritual root** | A trait rolled at birth: one or more elements and a grade. Matching branches level faster, and their skills get the root match bonus (×1.2, `05-combat.md`). |
| **Lifespan** | A resource, set mainly by your highest realm. Running out ends the life. Waits for a time system (progression doc). |
| **Cultivation base** | The two roots, Qi Refining and Body Refining, each with its own realm (`03-realms-and-levels.md`). Realm matters more than stats, as in the genre. |
| **Karma, reputation** | World systems, not combat stats. |

## Starting stats

Every character starts with **5 in each stat**. Origin bonuses come on top (to be designed).

## Stat gains

- **Free stat points, from root layers:** each new layer of Qi Refining or Body Refining gives **as many free points as its realm number** (1 per layer in realm 1 … 6 in realm 6; 210 per root at Lv 60; `03-realms-and-levels.md`). They go into Physique, Essence, Divine Sense or Agility at 1 point each, or Comprehension at 2. **Dao Heart can't be bought.**
- **Root tracks give no stats themselves**, only modifiers (below).
- **Branch level: 4 stat points.** Every branch spends the same 4 points, so branches differ in *where* the points go, not in how many.
- **Hybrids give no stats**, only their perk; otherwise a hybrid would count the same levels twice.
- Each branch raises at least two stats. Comprehension and Dao Heart are kept rare in branches: only branches about will (Ghost, Iron Body, later Illusion) give Dao Heart per level, so for most builds it is earned through events.
- **Dao Heart** also grows from events: each major breakthrough (+2), overcoming a heart demon (+3), surviving a tribulation (+3), and some story choices. Failing a heart demon check can lower it.

Physique covers what Body and Strength did (HP and attack), so it's worth about twice as much per point. **Branches give it at most 2 per level**, tanks included. The first simulation with 3 per level made every Body build and every monster far stronger than any Qi build.

### Root track modifiers

Each layer upgrades its root's modifiers; the values are in `roots/qi-refining.md` and `roots/body-refining.md`. Root damage bonuses are **added** to branch damage bonuses, not multiplied.

| Qi Refining | Body Refining |
|---|---|
| Max Qi +% | Max HP +% |
| Qi regeneration +% | Physical defense +% |
| Spell defense +% | Regeneration per turn |
| Spell, Sword Qi and Soul damage +% | Physical and Impact damage +% |
| Skill Qi costs −% | Resistance to Bleed, Poison and control |
| Qi breakthrough chance +% | Body breakthrough chance +% |

### Branches

Each branch's split of its 4 points is at the top of its file in `branches/`.

### Why Protective Qi

Physique gives a body cultivator both HP and attack, while Essence gave a Qi cultivator only attack and Qi, so the first simulation had mages dying in one round. Protective Qi (a genre classic) makes Essence protect too, at about the same value per point as Physique's HP. Body cultivators stay tougher through physical defense, regeneration and their branches.

## Combat values from stats

```
HP              = 200 + Physique × 40                × Body Refining's bonus
Protective Qi   = Essence × 35                       × Qi Refining's max-Qi bonus; only with Qi Refining 1+
                  a barrier that absorbs damage after shields and before HP; regains 10% of its maximum per turn
Physical def    = Physique × 2 + armour
Spell def       = Divine Sense × 1.5 + Essence × 0.5 + Physique × 0.5 + robe
Soul def        = Divine Sense × 2 + Dao Heart × 1 + robe          (against Soul attacks)

Physical atk    = Physique × 2.5 + weapon          (Saber, Fist, Spear, Staff, Archery, ...)
Sword Qi atk    = (Physique + Essence) × 1.5 + weapon   (Sword skills; against physical def)
Impact atk      = Physique × 2.5 + armour          (Iron Body, Shield, Bloodline)
Spell atk       = Essence × 3 + focus artifact
Soul atk        = Divine Sense × 3 + focus       (Ghost, Illusion, Sound)
Craft atk       = Comprehension × 3 + own creation   (Alchemy, Artifact Refining, Formation)
Hybrid atk      = average of the two branches' attack values   (hybrid skills)

Qi pool         = 50 + Essence × 5          regen 10% per turn
Block           = 40% + Physique × 0.3%     max 70%
Dodge           = 50% + (Agility − attacker's Agility) × 0.5%
                      − (attacker's Divine Sense − your Divine Sense) × 0.25%
                  20%–85%, −15% against heavy attacks
Crit chance     = 5% + Comprehension × 0.4%     max 40%, crit ×1.5
AP per turn     = 4 + highest realm + 1 at Agility 20 / 50 / 100
Initiative      = Agility + small random roll

Control resist  = Divine Sense × 0.3%       (Stun, Paralyze, Knockdown, Sealed meridians)
Mind resist     = Dao Heart × 0.5%          (Fear, Charm, Illusion, Confusion)
Summon cap      = 1 + Divine Sense ÷ 25
Artifact control = 1 + Divine Sense ÷ 30    (flying swords and artifacts active at once)
```

Skill Qi costs are a % of max Qi; see `04-skills.md`.

### Divine Sense outside of attacks

| Use | Rule (placeholder) |
|---|---|
| **Spot an ambush** | Your side's best Divine Sense + roll 0–20 against the ambusher's concealment (Agility + Divine Sense ÷ 2). Win: no ambush. Win by 20+: you ambush them instead |
| **Read an enemy** | Realm: always. HP and Qi: your Divine Sense ≥ half of theirs. Stats, skills and charged-skill timing: yours ≥ theirs. Hidden or disguised enemies need yours to be higher |
| **Search** | Finds herbs, treasures and hidden paths in an area; higher sense finds rarer things |
| **Crafting** | Controlling the alchemy fire and refining flame: part of crafting quality |

### Dao Heart checks

| Check | When | On failure |
|---|---|---|
| Heart demon | Major breakthroughs, some events | Breakthrough fails, Dao Heart −2, or a debuff |
| Qi deviation | Forcing a breakthrough, fork changes, using demonic skills | Injury, lost levels or a corrupted perk |
| Tribulation | Realm 4 and up | Damage during the tribulation fight; Dao Heart adds to its resist |
| Mind statuses | Fear, Charm, Illusion in combat | The status lands |

## Resistances

Resistance to a status (Paralyze, Knockdown, fear, Burn, Bleed, Poison…) comes from branch rewards, root modifiers, root breakthroughs and stats (control resistance from Divine Sense, mind resistance from Dao Heart). The sources are added together.

- **One source gives at most 60%.**
- **The total is capped at 75%**, so no build is ever fully immune: the attacker's power always still works.
- Against a **chance** effect (Paralyze, fear, a Knockdown chance), resistance lowers the chance: 30% Paralyze against 60% resistance → 12%.
- Against **damage over time** (Burn, Bleed, Poison), it lowers the damage by that %.
- Against an effect that **always lands** (for example −2 AP from Dragon Ascending Strike), it is the chance to shrug it off.
- **Exception:** short immunity windows from skills (Golden Bell, Diamond Body, Stone Stance, Shake Off, Asura Rampage) are allowed. They cost AP and have cooldowns, so they are windows to play around, not permanent immunities.

## Open questions

- **Weapon branches and Physique.** Settled for Sword: it attacks with Sword Qi (Physique + Essence), because sword cultivators are Qi cultivators. Fist stays Physical. Saber and Spear are decided when they are written.
- Whether matching roots give more stats or only faster levelling (currently: faster levelling only).
- Origin stat bonuses.
- Crit from Comprehension: Comprehension sources are rare, so the formula may need a bigger multiplier once the branch tables are redone.

Free stat points, branch points and realms are settled in `03-realms-and-levels.md`. There are no per-realm stat caps: root and branch levels limit stats instead.
