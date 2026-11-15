# Lightning Cultivation: Draft v0.1

Qi side, element branch, element **Lightning**, rare root. Attack value: **Spell** (Essence). Role: speed, chains between enemies, **Paralyze** (−2 AP next turn). The level pattern is in `../01-paths-and-branches.md` (Branch levels). All numbers are placeholders.

- **Stat split:** how this branch shapes Qi Refining's points (`../02-stats.md`): **2 Essence, 2 Agility**.
- **Even levels:** the reward listed below.
- **Forks:** Lv 20 (Chain Thunder or Heaven's Wrath) and Lv 40 (two options per Lv 20 choice).

Lightning won 73–90% of duels in the first simulation, mostly through AP tricks. This version keeps one AP source (Thunder Step: the next Lightning skill costs 1 AP less), cuts Flash ("act first with +1 AP") and gives Storm Body damage instead of cheaper skills.

## Realm 1: Qi Condensation (Lv 1–10)

| Lv | Type | Reward |
|---|---|---|
| 2 | Skill | **Spark**: 1 AP, 5% Qi. 70%, 20% chance to Paralyze |
| 4 | Skill | **Lightning Bolt**: 2 AP, 10% Qi. 130%, chains to 1 more enemy at 50% |
| 6 | Skill | **Lightning Barrier**: 2 AP, 12% Qi, CD 3. The next 2 hits on you deal −40%; attackers have a 20% chance to be Paralyzed |
| 8 | Skill | **Thunder Step**: 1 AP, 6% Qi, CD 2. +25% dodge until your next turn; your next Lightning skill costs 1 AP less |
| **10** | **Stage** | **Thunder Cultivator** (title). Perk: Paralyze chances from your skills +10% |

## Realm 2: Foundation Establishment (Lv 11–20)

| Lv | Type | Reward |
|---|---|---|
| 12 | Skill | **Chain Lightning**: 3 AP, 15% Qi, CD 1. 100%, jumps up to 4 times, −15% per jump |
| 14 | Upgrade | Spark: Paralyze chance 20% → 30% |
| 16 | Upgrade | Lightning Bolt: the chain hit 50% → 70% |
| 18 | Passive | **Swift Current**: +10 initiative |
| **20** | **Stage** | **Fork 1** (below) |

### Fork 1 (Lv 20)

| Option | Perk upgrade | Plays as |
|---|---|---|
| **A. Chain Thunder** | Chains jump 1 more time and lose half as much per jump | Lightning that spreads through a whole group |
| **B. Heaven's Wrath** | Single-target lightning skills +20%; Stun chances from your skills +10% | One huge strike that ends a fight |

## Realm 3: Core Formation (Lv 21–30)

| Lv | Type | A. Chain Thunder | B. Heaven's Wrath |
|---|---|---|---|
| 22 | Skill | **Thunder Mark**: 1 AP, 6% Qi. Marks a target for 3 rounds: Lightning hits on it deal +30% and always chain from it | same |
| 24 | Upgrade | Chain Lightning: +1 jump | Lightning Bolt: 130% → 160%, no chain |
| 26 | Upgrade | Thunder Step: dodge 25% → 35% | same |
| 28 | Passive | **Lightning Body**: Paralyze resistance 60% | same |
| **30** | **Stage** | **Thunder Lord** (title). Perk: Paralyzed enemies take +15% from your lightning | same |

## Realm 4: Nascent Soul (Lv 31–40)

| Lv | Type | A. Chain Thunder | B. Heaven's Wrath |
|---|---|---|---|
| 32 | Skill | **Thunderclap**: 3 AP, 20% Qi, CD 3. 120% to all enemies, 35% chance to Stun one random target | same |
| 34 | Upgrade | Thunderclap: Stun chance 35% → 50% | same |
| 36 | Upgrade | Thunder Mark: when the marked enemy dies, the mark jumps to another enemy | Thunder Mark: +30% → +40% |
| 38 | Passive | **Overcharge**: your Overload (Lightning on a Burning target) deals 50% → 80% | same |
| **40** | **Stage** | **Fork 2** (below) | |

### Fork 2 (Lv 40)

| After | Option | Perk upgrade |
|---|---|---|
| Chain Thunder | **A. Static Field** | Enemies hit by your chains pay 1 AP more for reactions on their next turn |
| Chain Thunder | **B. Conductor** | Chains can jump back to an enemy already hit (not twice in a row) |
| Heaven's Wrath | **A. Thunder Tribulation** | Every 3rd lightning skill you use strikes twice (second hit 50%) |
| Heaven's Wrath | **B. Gathering Storm** | You can charge any single-target lightning skill: it goes off at the start of your next turn for ×2 |

In the engine (Lv 40): there's no charge action for **Gathering Storm**: ending a turn with 2 or more AP unspent is the charge, and the next single-target lightning skill deals ×2. Chains don't jump back to an enemy they already hit unless you took **Conductor**.

## Realm 5: Soul Transformation (Lv 41–50)

| Lv | Type | A. Chain Thunder | B. Heaven's Wrath |
|---|---|---|---|
| 42 | Skill | **Thunder Cage**: 3 AP, 20% Qi, CD 3. 80% to all enemies; Paralyzed enemies take ×2 from it | **Heaven's Spear**: 4 AP, 25% Qi, CD 3. 300% to one target, 35% chance to Stun |
| 44 | Upgrade | Thunder Cage: also 30% chance to Paralyze each enemy | Heaven's Spear: Stun chance 35% → 50% |
| 46 | Upgrade | Chain Lightning: falloff 15% → 10% per jump | Lightning Bolt: 160% → 165% |
| 48 | Passive | **Thunder Unbound**: Earth no longer counters your lightning (×0.75 → ×0.9) | same |
| **50** | **Stage** | **Thunder Monarch** (title). Perk: your lightning ignores 10% spell defense | same |

## Realm 6: Ascension (Lv 51–60)

| Lv | Type | A. Chain Thunder | B. Heaven's Wrath |
|---|---|---|---|
| 52 | Skill | **Storm Body**: 2 AP, 20% Qi, CD 5. 3 rounds: lightning skills deal +30% and chain to 1 more enemy; attackers have a 20% chance to be Paralyzed | same |
| 54 | Upgrade | Storm Body: lasts 4 rounds | same |
| 56 | Upgrade | Chain Lightning: jumps up to 6 times | Lightning Bolt: crits Stun |
| 58 | Passive | **Thunder Body**: enemies who hit you in melee have a 15% chance to be Paralyzed | same |
| **60** | **Stage** | **Nine Heavens Thunder Lord** (title) + capstone **Nine Heavens Thunder Net**: 5 AP, 40% Qi, CD 4. 100%, jumps 10 times with no falloff | **Heavenly Judge** (title) + capstone **Judgement Bolt**: 5 AP, 40% Qi, CD 4. 500% to one target, guaranteed Stun |

## Summary

- **Skills:** 8 shared + 1 fork skill + capstone. 5 attack (Spark, Lightning Bolt, Chain Lightning, Thunderclap, fork skill), 1 defense (Lightning Barrier), 1 mobility (Thunder Step), 2 utility (Thunder Mark, Storm Body).
- **Cut from the v0.2 skill list:** Flash (too much AP) and Static Field (now a Fork 2 option).
