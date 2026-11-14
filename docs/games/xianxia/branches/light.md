# Light Cultivation: Draft v0.1

Qi side, element branch, element **Light**, heavenly root (rarest). Attack value: **Spell** (Essence). Role: holy damage that is strong against **Dark, ghosts and undead**, **Blind**, healing and purifying.

The level pattern every branch follows is in `../01-paths-and-branches.md` (Branch levels). Skill costs, statuses and the damage order are in `../04-skills.md` and `../05-combat.md`. All numbers are placeholders.

- **Stat split:** how this branch shapes Qi Refining's points (`../02-stats.md`): **2 Essence, 1 Physique, 1 Divine Sense**. (as the game has it, Nov 2026: the sweep found this doc and the data apart, and the art is balanced around the data)
- **Even levels:** the reward listed below.
- **Forks:** Lv 20 (Radiance or Sanctuary) and Lv 40 (two options that depend on the Lv 20 choice).

**Status:**
- **Blind** (2 rounds): the target's attacks have a 25% chance to miss, on top of dodge.

Light already deals ×1.3 to Dark and to any ghost or undead (`../05-combat.md`, Elements).

## Realm 1: Qi Condensation (Lv 1–10)

| Lv | Type | Reward |
|---|---|---|
| 2 | Skill | **Light Ray**: 1 AP, 4% Qi. 70% |
| 4 | Skill | **Flash**: 2 AP, 10% Qi, CD 2. 80%, Blind |
| 6 | Skill | **Holy Light**: 2 AP, 10% Qi, CD 2. Heals an ally (or you) 15% of max HP |
| 8 | Skill | **Radiant Burst**: 3 AP, 15% Qi, CD 1. 70% to all enemies, 20% chance to Blind each |
| **10** | **Stage** | **Light Cultivator** (title). Perk: your light skills deal +20% to ghosts, undead and summons |

## Realm 2: Foundation Establishment (Lv 11–20)

| Lv | Type | Reward |
|---|---|---|
| 12 | Skill | **Purify**: 1 AP, 8% Qi, CD 2. Removes every debuff from an ally (or you): Burn, Bleed, Weaken, Armour Break, Wet, Entangled, Chill, Corrosion, Mark; heals 5% of max HP |
| 14 | Upgrade | Light Ray: 70% → 90% |
| 16 | Upgrade | Flash: Blind lasts 3 rounds |
| 18 | Passive | **Inner Light**: Burn, Bleed and Poison damage taken −15%; healing you do +5% |
| **20** | **Stage** | **Fork 1** (below) |

### Fork 1 (Lv 20)

| Option | Perk upgrade | Plays as |
|---|---|---|
| **A. Radiance** | Area light skills +20%; Blind chances from your skills +15% | A sun that burns whole groups and leaves them blind |
| **B. Sanctuary** | Healing you do +30%; Holy Light also gives the target a shield of 10% of max HP | A protector who purifies and shields the party |

## Realm 3: Core Formation (Lv 21–30)

| Lv | Type | A. Radiance | B. Sanctuary |
|---|---|---|---|
| 22 | Skill | **Halo**: 2 AP, 12% Qi, CD 4. You and your allies take −15% damage for 2 rounds | same |
| 24 | Upgrade | Radiant Burst: 70% → 90% | Holy Light: heals all allies (60% of its value on the others) |
| 26 | Upgrade | Purify: cooldown 2 → 1 | same |
| 28 | Passive | **Searing Light**: Blinded enemies take +15% from you | **Blessed**: an ally you heal deals +10% damage until the end of their next turn |
| **30** | **Stage** | **Light Lord** (title). Perk: +20% → +40% against ghosts, undead and summons; Blind's miss chance 25% → 35% | same |

## Realm 4: Nascent Soul (Lv 31–40)

| Lv | Type | A. Radiance | B. Sanctuary |
|---|---|---|---|
| 32 | Skill | **Sunbeam**: 4 AP, 25% Qi, CD 3. 250% to one target, ignores 30% spell defense | same |
| 34 | Upgrade | Halo: −15% → −20% | same |
| 36 | Upgrade | Sunbeam: cooldown 3 → 2 | same |
| 38 | Passive | **Pure Body**: Fear, Charm and Illusion resistance 30% | same |
| **40** | **Stage** | **Fork 2** (below) | |

### Fork 2 (Lv 40)

| After | Option | Perk upgrade |
|---|---|---|
| Radiance | **A. Blinding Glory** | Blinded enemies also deal −10% damage |
| Radiance | **B. Prism** | Light Ray splits to 2 more enemies at 50% |
| Sanctuary | **A. Sacred Ground** | Halo also removes every debuff from you and your allies |
| Sanctuary | **B. Martyr's Light** | Once per fight, the first ally who would fall survives at 1 HP |

In the engine (Lv 40): **Martyr's Light** saves an ally, not you.

## Realm 5: Soul Transformation (Lv 41–50)

| Lv | Type | A. Radiance | B. Sanctuary |
|---|---|---|---|
| 42 | Skill | **Solar Flare**: 3 AP, 20% Qi, CD 3. 180% to all enemies, 50% chance to Blind each | **Light of Rebirth**: 3 AP, 25% Qi, once per fight. Heals all allies 35% of max HP and removes every debuff |
| 44 | Upgrade | Solar Flare: 180% → 220% | Light of Rebirth: 35% → 40% |
| 46 | Upgrade | Light Ray: hits twice | same |
| 48 | Passive | **Unshadowed**: dark attacks against you deal ×1.3 → ×1.1 | same |
| **50** | **Stage** | **Light Monarch** (title). Perk: your light skills ignore 20% spell defense; your healing and shields +20% | same |

## Realm 6: Ascension (Lv 51–60)

| Lv | Type | A. Radiance | B. Sanctuary |
|---|---|---|---|
| 52 | Skill | **Heaven's Radiance**: 4 AP, 30% Qi, CD 5. Zone for 3 rounds: every enemy takes 30% and is Blinded each round | same |
| 54 | Upgrade | Heaven's Radiance: lasts 4 rounds | same |
| 56 | Upgrade | Radiant Burst: 90% → 120% | Holy Light: heals 15% → 25% |
| 58 | Passive | **Heart of Light**: light attacks against you deal ×0.5 | same |
| **60** | **Stage** | **Radiant Sovereign** (title) + capstone **Ten Suns**: 5 AP, 40% Qi, CD 4. 240% to all enemies, Blind on all; ×2 against ghosts and undead | **Saint of Light** (title) + capstone **Sanctuary of Heaven**: 4 AP, 35% Qi, once per fight. Heals all allies 50% of max HP and removes every debuff; for 2 rounds allies can't fall below 1 HP |

## Summary

| Reward | Count | Levels |
|---|---|---|
| Skills | 9 + capstone | 2, 4, 6, 8, 12, 22, 32, 42 (fork skill), 52; capstone at 60 |
| Upgrades | 10 | 14, 16, 24, 26, 34, 36, 44, 46, 54, 56 |
| Passives | 5 | 18, 28, 38, 48, 58 |
| Stages | 6 | 10, 20 (Fork 1), 30, 40 (Fork 2), 50, 60 |

- **Skill mix:** 5 attack (Light Ray, Flash, Radiant Burst, Sunbeam, Heaven's Radiance), 2 support (Holy Light, Purify), 1 defense (Halo), plus the fork skill.
- **The answer to Ghost:** Light is the hard counter to Ghost builds and the Ancient Battlefield (`../12-world-map.md`). Ghost's own Lv 48 passive softens it (`ghost.md`).
- **Against Water's Spring:** Spring heals and shields; Sanctuary purifies every debuff and prevents deaths.
- Taught by Stillwater Temple (`../12-world-map.md`); a temple asks for good karma (`../11-sects-and-factions.md`).
