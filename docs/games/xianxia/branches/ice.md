# Ice Cultivation: Draft v0.1

Qi side, element branch, element **Ice**, rare root. Attack value: **Spell** (Essence). Role: building **Chill** into **Frozen**, then shattering frozen enemies.

The level pattern every branch follows is in `../01-paths-and-branches.md` (Branch levels). Skill costs, statuses and the damage order are in `../04-skills.md` and `../05-combat.md`. All numbers are placeholders.

- **Stat split:** how this branch shapes Qi Refining's points (`../02-stats.md`): **2 Essence, 2 Divine Sense**. (as the game has it, Nov 2026: the sweep found this doc and the data apart, and the art is balanced around the data)
- **Even levels:** the reward listed below.
- **Forks:** Lv 20 (Frost or Shatter) and Lv 40 (two options that depend on the Lv 20 choice).

**Statuses:**
- **Chill** (max 3 stacks, loses 1 per round): −5% dodge per stack. At 3 stacks the target becomes **Frozen** and its Chill is removed.
- **Frozen** (control, resisted like Paralyze): loses 2 AP at the start of its next turn and can't react until that turn ends. A Physical, Impact or Sword Qi hit on a Frozen target triggers **Shatter**: ×2 damage, and Frozen ends (`../05-combat.md`, Element reactions).

## Realm 1: Qi Condensation (Lv 1–10)

| Lv | Type | Reward |
|---|---|---|
| 2 | Skill | **Frost Shard**: 1 AP, 4% Qi. 70%, +1 Chill |
| 4 | Skill | **Ice Spear**: 2 AP, 10% Qi. 120%, +1 Chill |
| 6 | Skill | **Ice Armour**: 2 AP, 12% Qi, CD 3. Shield worth 20% of max HP for 2 rounds; melee attackers get +1 Chill |
| 8 | Skill | **Blizzard**: 3 AP, 15% Qi, CD 1. 70% to all enemies, +1 Chill each |
| **10** | **Stage** | **Ice Cultivator** (title). Perk: Chilled or Frozen enemies take +10% from your ice skills |

## Realm 2: Foundation Establishment (Lv 11–20)

| Lv | Type | Reward |
|---|---|---|
| 12 | Skill | **Flash Freeze**: 2 AP, 12% Qi, CD 3. +2 Chill on the target |
| 14 | Upgrade | Frost Shard: 70% → 90% |
| 16 | Upgrade | Ice Spear: 120% → 140% |
| 18 | Passive | **Frost Body**: Frozen resistance 30%; Chill on you lasts 1 round less |
| **20** | **Stage** | **Fork 1** (below) |

### Fork 1 (Lv 20)

| Option | Perk upgrade | Plays as |
|---|---|---|
| **A. Frost** | Each Chill stack also gives −5% damage dealt; Blizzard +20% | Cold that slows a whole battlefield down |
| **B. Shatter** | Your ice skills Shatter Frozen targets too (×2, Frozen ends) | Freeze, then break; the burst version |

## Realm 3: Core Formation (Lv 21–30)

| Lv | Type | A. Frost | B. Shatter |
|---|---|---|---|
| 22 | Skill | **Frozen Mirror**: 2 AP, 12% Qi, CD 4. The next 2 hits on you deal −50% | same |
| 24 | Upgrade | Blizzard: 70% → 90% | Shatter: ×2 → ×2.5 |
| 26 | Upgrade | Flash Freeze: cooldown 3 → 2 | same |
| 28 | Passive | **Permafrost**: when Frozen ends, the target keeps 1 Chill | **Glass Edge**: +10% crit against Chilled or Frozen enemies |
| **30** | **Stage** | **Frost Lord** (title). Perk: +10% → +20% against Chilled or Frozen enemies | same |

## Realm 4: Nascent Soul (Lv 31–40)

| Lv | Type | A. Frost | B. Shatter |
|---|---|---|---|
| 32 | Skill | **Glacier Crash**: 4 AP, 25% Qi, CD 3. 220% to the target, 90% to every other enemy, +1 Chill on all | same |
| 34 | Upgrade | Frozen Mirror: 2 → 3 hits | same |
| 36 | Upgrade | Glacier Crash: cooldown 3 → 2 | same |
| 38 | Passive | **Absolute Cold**: each Chill stack also gives −5% spell defense | same |
| **40** | **Stage** | **Fork 2** (below) | |

### Fork 2 (Lv 40)

| After | Option | Perk upgrade |
|---|---|---|
| Frost | **A. Eternal Winter** | Frozen takes 3 AP instead of 2 |
| Frost | **B. Hailstorm** | Blizzard hits a second time for 50% |
| Shatter | **A. Splinters** | A Shatter also deals 50% to every other enemy |
| Shatter | **B. Cold Snap** | Once per turn, a Shatter refunds 1 AP |

In the engine (Lv 40): **Eternal Winter** makes Frozen take 1 AP more than it does now (3 → 4 on the current data; the table's 2 → 3 is the older number).

## Realm 5: Soul Transformation (Lv 41–50)

| Lv | Type | A. Frost | B. Shatter |
|---|---|---|---|
| 42 | Skill | **Absolute Zero**: 3 AP, 20% Qi, CD 4. +2 Chill on every enemy | **Shattering Lance**: 3 AP, 20% Qi, CD 2. 180%; its Shatter is ×3 |
| 44 | Upgrade | Absolute Zero: also deals 80% | Shattering Lance: 180% → 220% |
| 46 | Upgrade | Ice Spear: 140% → 170% | same |
| 48 | Passive | **Undying Frost**: Fire no longer counters your ice (×0.75 → ×0.9) | same |
| **50** | **Stage** | **Ice Monarch** (title). Perk: Frozen enemies take +20% from you and your allies | same |

## Realm 6: Ascension (Lv 51–60)

| Lv | Type | A. Frost | B. Shatter |
|---|---|---|---|
| 52 | Skill | **Endless Winter**: 4 AP, 30% Qi, CD 5. Zone for 3 rounds: every enemy takes 30% and +1 Chill each round | same |
| 54 | Upgrade | Endless Winter: lasts 4 rounds | same |
| 56 | Upgrade | Blizzard: 90% → 120% | Shattering Lance: cooldown 2 → 1 |
| 58 | Passive | **Heart of Ice**: ice attacks against you deal ×0.5 | same |
| **60** | **Stage** | **Winter Sovereign** (title) + capstone **Ice Age**: 5 AP, 40% Qi, CD 4. 200% to all enemies and Frozen on all (resisted as usual) | **Frost Reaper** (title) + capstone **Thousand Shards**: 5 AP, 40% Qi, CD 4. 300% to one target; on a Frozen target it Shatters for ×3 and deals 100% to every other enemy |

## Summary

| Reward | Count | Levels |
|---|---|---|
| Skills | 9 + capstone | 2, 4, 6, 8, 12, 22, 32, 42 (fork skill), 52; capstone at 60 |
| Upgrades | 10 | 14, 16, 24, 26, 34, 36, 44, 46, 54, 56 |
| Passives | 5 | 18, 28, 38, 48, 58 |
| Stages | 6 | 10, 20 (Fork 1), 30, 40 (Fork 2), 50, 60 |

- **Skill mix:** 5 attack (Frost Shard, Ice Spear, Blizzard, Glacier Crash, Endless Winter), 1 control (Flash Freeze), 2 defense (Ice Armour, Frozen Mirror), plus the fork skill.
- **Synergy:** Frozen sets up Shatter for Body-side allies (Fist, Saber, Iron Body) and Sword.
- Frozen is control: Divine Sense resists it and it gets weaker each time in a fight (`../04-skills.md`).

**Balance pass (Nov 2026):** Frost Shard 65% (was 70%), Lv 14 → 67% (was → 84%): realm-3 power 1.47 → 1.28 (with the weapon-based basic attack). See `../05-combat.md` (Power spread).
