# Wind Cultivation: Draft v0.1

Qi side, element branch, element **Wind**, rare root. Attack value: **Spell** (Essence). Role: speed and evasion: **dodging** gives back AP, and storms **Slow** enemies.

The level pattern every branch follows is in `../01-paths-and-branches.md` (Branch levels). Skill costs, statuses and the damage order are in `../04-skills.md` and `../05-combat.md`. All numbers are placeholders.

- **Stat split:** how this branch shapes Qi Refining's points (`../02-stats.md`): **2 Agility, 1 Essence, 1 Divine Sense**. (as the game has it, Nov 2026: the sweep found this doc and the data apart, and the art is balanced around the data)
- **Even levels:** the reward listed below.
- **Forks:** Lv 20 (Gale or Tempest) and Lv 40 (two options that depend on the Lv 20 choice).

Extra AP is the strongest effect in an AP system (`../04-skills.md`, Open questions). Wind's AP comes from **Tailwind** only, at most 1 AP per round, and needs a dodge or (Gale) a crit or kill.

## Realm 1: Qi Condensation (Lv 1–10)

| Lv | Type | Reward |
|---|---|---|
| 2 | Skill | **Wind Blade**: 1 AP, 4% Qi. 70% |
| 4 | Skill | **Crosswind Slash**: 2 AP, 10% Qi. 2 hits of 65% |
| 6 | Skill | **Wind Step**: 1 AP, 6% Qi, CD 2. +25% dodge until your next turn |
| 8 | Skill | **Gust**: 3 AP, 15% Qi, CD 1. 70% to all enemies |
| **10** | **Stage** | **Wind Cultivator** (title). Perk: **Tailwind**: the first time each round you dodge an attack, gain +1 AP at the start of your next turn |

## Realm 2: Foundation Establishment (Lv 11–20)

| Lv | Type | Reward |
|---|---|---|
| 12 | Skill | **Vacuum Blade**: 2 AP, 12% Qi, CD 2. 140%; can't be dodged or blocked |
| 14 | Upgrade | Wind Blade: 70% → 90% |
| 16 | Upgrade | Wind Step: +25% → +35% dodge |
| 18 | Passive | **Feather Body**: +5% dodge; +10% of Agility as initiative |
| **20** | **Stage** | **Fork 1** (below) |

### Fork 1 (Lv 20)

| Option | Perk upgrade | Plays as |
|---|---|---|
| **A. Gale** | Tailwind can also come from a wind skill that crits or kills (still at most +1 AP per round) | A blur that never stops attacking |
| **B. Tempest** | Area wind skills +20%; they have a 30% chance to Slow each enemy hit | A storm that takes the enemies' time away |

## Realm 3: Core Formation (Lv 21–30)

| Lv | Type | A. Gale | B. Tempest |
|---|---|---|---|
| 22 | Skill | **Wind Barrier**: 2 AP, 12% Qi, CD 4. The next 2 hits on you deal −60% | same |
| 24 | Upgrade | Vacuum Blade: cooldown 2 → 1 | Gust: 70% → 90% |
| 26 | Upgrade | Crosswind Slash: 2 → 3 hits | same |
| 28 | Passive | **Swift as Wind**: +1 AP in the first round of every fight | **Eye of the Storm**: Slowed enemies take +15% from you until their turn ends |
| **30** | **Stage** | **Wind Lord** (title). Perk: when Tailwind triggers, your next wind skill deals +10% | same |

## Realm 4: Nascent Soul (Lv 31–40)

| Lv | Type | A. Gale | B. Tempest |
|---|---|---|---|
| 32 | Skill | **Typhoon**: 4 AP, 25% Qi, CD 3. 160% to all enemies | same |
| 34 | Upgrade | Wind Barrier: 2 → 3 hits | same |
| 36 | Upgrade | Typhoon: cooldown 3 → 2 | same |
| 38 | Passive | **Weightless**: flee chance +20%; Knockdown resistance 30% | same |
| **40** | **Stage** | **Fork 2** (below) | |

### Fork 2 (Lv 40)

| After | Option | Perk upgrade |
|---|---|---|
| Gale | **A. Gale Force** | When Tailwind triggers, your next skill also deals +20% |
| Gale | **B. Phantom Wind** | After you dodge, counter for 60% (once per round) |
| Tempest | **A. Storm Wall** | Slow chance 30% → 50% |
| Tempest | **B. Howling Winds** | Slowed enemies also get −10% dodge |

In the engine (Lv 40): **Howling Winds** counts a target as Slowed while its AP loss is waiting for its next turn.

## Realm 5: Soul Transformation (Lv 41–50)

| Lv | Type | A. Gale | B. Tempest |
|---|---|---|---|
| 42 | Skill | **Thousand Wind Blades**: 3 AP, 20% Qi, CD 2. 6 hits of 40% on random enemies | **Hurricane**: 3 AP, 20% Qi, CD 3. 180% to all enemies, Slow on all (resisted as usual) |
| 44 | Upgrade | Thousand Wind Blades: 6 → 8 hits | Hurricane: 180% → 220% |
| 46 | Upgrade | Wind Blade: hits twice | same |
| 48 | Passive | **Unfrozen Wind**: Ice no longer counters your wind (×0.75 → ×0.9) | same |
| **50** | **Stage** | **Wind Monarch** (title). Perk: wind skills +15% | same |

## Realm 6: Ascension (Lv 51–60)

| Lv | Type | A. Gale | B. Tempest |
|---|---|---|---|
| 52 | Skill | **Heaven's Gale**: 4 AP, 30% Qi, CD 5. Zone for 3 rounds: every enemy takes 40% each round | same |
| 54 | Upgrade | Heaven's Gale: lasts 4 rounds | same |
| 56 | Upgrade | Vacuum Blade: 140% → 190% | Typhoon: 160% → 190% |
| 58 | Passive | **Heart of Wind**: wind attacks against you deal ×0.5 | same |
| **60** | **Stage** | **Wind Sovereign** (title) + capstone **Wind of Ten Thousand Miles**: 5 AP, 40% Qi, CD 4. 10 hits of 45% on random enemies; can't be dodged | **Storm Emperor** (title) + capstone **Heavenly Tempest**: 5 AP, 40% Qi, CD 4. 230% to all enemies; Slow on all, taking 2 AP |

## Summary

| Reward | Count | Levels |
|---|---|---|
| Skills | 9 + capstone | 2, 4, 6, 8, 12, 22, 32, 42 (fork skill), 52; capstone at 60 |
| Upgrades | 10 | 14, 16, 24, 26, 34, 36, 44, 46, 54, 56 |
| Passives | 5 | 18, 28, 38, 48, 58 |
| Stages | 6 | 10, 20 (Fork 1), 30, 40 (Fork 2), 50, 60 |

- **Skill mix:** 6 attack (Wind Blade, Crosswind Slash, Gust, Vacuum Blade, Typhoon, Heaven's Gale), 1 mobility (Wind Step), 1 defense (Wind Barrier), plus the fork skill.
- **Watch in the simulation:** Tailwind with high dodge. Dodge is capped at 85% (`../05-combat.md`), and Tailwind gives at most +1 AP per round.


**Forks in the game (Nov 2026):** the data had given every fork a generic "area +15%" or "single +15%" while the fork screen showed this doc's paths; now each fork does what it says. Tailwind (Lv 10) and Gale (Fork A) are in the game now: the first dodge each round, or with Gale a wind skill that crits or kills, gives +1 AP next turn, at most once a round.

**Balance pass (Nov 2026):** Wind Cultivator (Lv 10) +20% wind damage (was +10%); Perfected Way (Lv 58) +30% max HP (was +10%). Its Fork 1 B (Tempest) is an area path and measures a little under the band in duels. See `../05-combat.md` (Power spread).
