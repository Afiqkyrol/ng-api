# Stats: Draft v0.4

All numbers are placeholders, to be tuned in the battle simulation.

v0.4: **power-based.** Every root layer gives about 15% more points than the last, so a higher cultivator wins by having more power; there is no realm or layer suppression. Percentages come from a stat's share of your stats or from comparing stats, not from raw stat values. v0.3: stats come from root layers, branches and events; roots give modifiers. v0.2 reworked the stat list: Body and Strength merge into **Physique**, Sense becomes **Divine Sense** with uses for every build, crit moves to **Comprehension**, and **Dao Heart** is new. Per-branch stat splits are in `branches/`.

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
- Stats come from **root layers**: each layer's points are split between **free points** (the player chooses) and points that follow the **branches** of that root. Events add Dao Heart. Root tracks also give modifiers.

## Not stats

| | What it is |
|---|---|
| **Spiritual root** | A trait rolled at birth: 0–5 elements and a grade that sets Qi cultivation speed. Element branches without the matching root stop at Lv 30; with it, their skills get the root match bonus (×1.2, `05-combat.md`). Rules in `08-origins-and-roots.md`, with the Body constitution. |
| **Lifespan** | A resource, set mainly by your highest realm. Running out ends the life. Placeholder values in `06-progression.md`; time and reincarnation in `07-death-and-reincarnation.md`. |
| **Cultivation base** | The two roots, Qi Refining and Body Refining, each with its own realm (`03-realms-and-levels.md`). Realm matters more than stats, as in the genre. |
| **Karma, reputation** | World systems, not combat stats. |

## Starting stats

Every character starts with **5 in each stat**. Origins add 4 more points on top (`08-origins-and-roots.md`).

## Stat gains

All stat growth comes from the two roots' layers, and it grows **about 15% per layer** (`03-realms-and-levels.md`). That keeps a gap of a few layers worth the same in every realm: 5 layers is about twice the stats, whether it's Qi Condensation 4 against 9 or Ascension 4 against 9.

- **Points per layer** = 7 × 1.15^(layer − 1), doubled on the first layer of each new realm (the breakthrough jump).
- **3 of every 7 are free points**: the player spends them on Physique, Essence, Divine Sense or Agility (Comprehension costs 2 points each). **Dao Heart can't be bought.**
- **4 of every 7 follow that root's branches**, using each branch's stat split (at the top of its file in `branches/`), weighted by the branches' levels. Fire 60 and Sword 25 send 70% of these points down Fire's split and 30% down Sword's. A root with no branch yet makes them free points too.
- So branches decide **where** a root's power goes, and the root's level decides **how much** there is. That keeps same-side hybrids (Fire 43 + Sword 42) as strong as a pure build.
- **Hybrids** give no stats, only their perk.
- Each branch split raises at least two stats. Comprehension and Dao Heart are kept rare in branches: only branches about will (Ghost, Iron Body, later Illusion) include Dao Heart.
- **Dao Heart from events** is sized to your cultivation, so it still matters at high realms: a major breakthrough gives as much Dao Heart as that layer's free points ÷ 3; overcoming a heart demon or surviving a tribulation gives that much ×1.5. Failing a heart demon check can lower it.

Physique covers what Body and Strength did (HP and attack), so it's worth about twice as much per point. **Branch splits give it at most 2 of their 4**, tanks included. The first simulation with 3 made every Body build and every monster far stronger than any Qi build.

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

Each branch's split of 4 (how it shapes its root's points) is at the top of its file in `branches/`.

### Why Protective Qi

Physique gives a body cultivator both HP and attack, while Essence gave a Qi cultivator only attack and Qi, so the first simulation had mages dying in one round. Protective Qi (a genre classic) makes Essence and Divine Sense protect too, at about the same value per point as Physique's HP. Divine Sense counts because a soul cultivator (Ghost) invests in it instead of Essence and would otherwise have a third of a mage's barrier. Body cultivators stay tougher through physical defense, regeneration and their branches.

## Combat values from stats

```
HP              = 200 + Physique × 40                × Body Refining's bonus
Protective Qi   = (Essence + Divine Sense) × 35      × Qi Refining's max-Qi bonus; only with Qi Refining 1+
                  Both × realm toughness: 1 + 0.25 × (highest realm − 1), ×1 in realm 1 to ×2.25 in realm 6

Realm toughness (Nov 2026 balance pass): damage grows faster than HP across the realms (AP 5 → 10, late skills at
200–400%, stacked damage bonuses), so without it a realm-6 fighter fell in ~2.8 enemy turns against ~10 in realm 1. With
it, turns to fall stay about 9 across realms 1, 3 and 6 (the sim). Effects that are a share of HP (heals, regeneration,
shields, damage over time, HP-scaled attacks) count from the HP unit, max HP ÷ toughness, so they keep their weight
against ordinary damage; thresholds ("below 30% HP"), HP costs and revives use max HP. Tuned by `xianxia.realmToughness`;
0.4 overshot (realm-6 group fights 13–23 rounds, sustain builds drawing).
                  a barrier that absorbs damage after shields and before HP; regains 5% of its maximum per turn
Physical def    = Physique × 2 + armour
Spell def       = Divine Sense × 1.5 + Essence × 0.5 + Physique × 0.5 + robe
Soul def        = Divine Sense × 2 + Dao Heart × 1 + robe          (against Soul attacks)

Physical atk    = Physique × 2.5 + weapon          (Saber, Fist, Spear, Staff, Archery, ...)
                  + Agility × 1.5 for the precision arts (Archery, Shadow, Hidden Weapons: a Lv 1 passive). Without it
                  they put points in Agility that their hits never saw, and sat at half the power of other builds
                  The same fix for the two other arts whose gains miss their attack (25% of their gains fed it):
                  Wind's spells + Agility × 1.0, Dark's spells + Divine Sense × 1.5 (Lv 1 passives AGILE_ATTACK with
                  attack SPELL, and SENSE_ATTACK). Duel win rate (sim): Wind 27% → 73% (realm 1), Dark 23% → 33% (realm 3)
Sword Qi atk    = (Physique + Essence) × 1.5 + weapon   (Sword skills; against physical def)
Impact atk      = Physique × 2.5 + armour          (Iron Body, Shield, Bloodline)
Spell atk       = Essence × 3 + focus
Soul atk        = Divine Sense × 3 + focus       (Ghost, Illusion, Sound)
Craft atk       = Comprehension × 3 + own creation   (Alchemy, Artifact Refining, Formation; `10-crafting.md`)
Hybrid atk      = average of the two branches' attack values   (hybrid skills)

(weapon, focus, armour and robe values: `09-items-and-equipment.md`)

Qi pool         = 50 + Essence × 5          regen 10% per turn

"share" = the stat ÷ the total of your six stats. Shares stay between 0 and 1 at any realm, so a stat a build never raised (still 5 while others are in the thousands) doesn't decide every roll.

Block           = 40% + 60% × Physique share                         max 70%
Dodge           = 50% + 60% × (your Agility share − attacker's Agility share)
                      − 30% × (attacker's Divine Sense share − yours)   20%–85%, −15% against heavy attacks
Crit chance     = 5% + 50% × Comprehension share                     max 40%, crit ×1.5
AP per turn     = 4 + highest realm, +1 / +2 / +3 at Agility share 10% / 25% / 40%
Initiative      = Agility × (1 + random 0–20%)

Control resist  = 50% × Divine Sense share  (Stun, Paralyze, Knockdown, Sealed meridians)
Mind resist     = 50% × Dao Heart share     (Fear, Charm, Illusion, Confusion)
Summon cap      = 1 + Divine Sense share × 5, rounded down
Artifact control = 1 + Divine Sense share × 4, rounded down   (flying swords and artifacts active at once)
```

Skill Qi costs are a % of max Qi; see `04-skills.md`.

### Divine Sense outside of attacks

| Use | Rule (placeholder) |
|---|---|
| **Spot an ambush** | Your side's best Divine Sense × (1 + random 0–20%) against the ambusher's concealment (Agility + Divine Sense ÷ 2). Win: no ambush. Win by more than 20%: you ambush them instead |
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

- **Weapon branches and Physique.** Settled for Sword: it attacks with Sword Qi (Physique + Essence), because sword cultivators are Qi cultivators. Fist, Saber, Spear, Archery and Shadow attack with Physical (`branches/`).
- Crit from Comprehension: Comprehension sources are rare, so the share-based formula may need a bigger multiplier.
- The 15% growth per layer, and the share and log2 factors above, are starting values for the simulation to tune.

Points per layer, branch points and realms are settled in `03-realms-and-levels.md`. There are no per-realm stat caps: root levels limit stats instead.
