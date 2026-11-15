# Hidden Weapons: Draft v0.1

Body side. Attack value: **Physical** (Physique). Role: cheap **ranged** needles and darts at 1 AP that **apply statuses**. The level pattern is in `../01-paths-and-branches.md` (Branch levels). All numbers are placeholders.

- **Stat split:** how this branch shapes Body Refining's points (`../02-stats.md`): **2 Agility, 1 Physique, 1 Divine Sense**.
- **Forks:** Lv 20 (Thousand Needles or Silent Needle) and Lv 40 (two options per Lv 20 choice).
- **Ranged:** hidden weapon attacks aren't melee (melee-only reactions, counters and thorns don't answer them).

**Poison** (shared with Alchemy): max 5 stacks; each stack deals 6% of the applier's attack value at the start of the target's turns; loses 1 stack every 2 rounds; removed by cleansing.

## Realm 1: Qi Condensation (Lv 1–10)

| Lv | Type | Reward |
|---|---|---|
| 2 | Skill | **Flying Needle**: 1 AP, 2% Qi. 50%, +1 Poison |
| 4 | Skill | **Iron Dart**: 1 AP, 3% Qi. 70%, +1 Bleed |
| 6 | Skill | **Numbing Needle**: 1 AP, 5% Qi, CD 2. 40%, 30% chance to Paralyze |
| 8 | Skill | **Needle Fan**: 2 AP, 8% Qi, CD 1. 5 needles of 25% on random enemies, each 30% chance to add 1 Poison |
| **10** | **Stage** | **Needle Cultivator** (title). Perk: status chances from your hidden weapons +10% |

## Realm 2: Foundation Establishment (Lv 11–20)

| Lv | Type | Reward |
|---|---|---|
| 12 | Skill | **Meridian Needle**: 1 AP, 6% Qi, CD 3. 50%, 40% chance to Seal meridians for 1 round |
| 14 | Upgrade | Flying Needle: 50% → 65% |
| 16 | Upgrade | Numbing Needle: Paralyze chance 30% → 40% |
| 18 | Passive | **Quick Hands**: +5% crit; +10% of Agility as initiative |
| **20** | **Stage** | **Fork 1** (below) |

### Fork 1 (Lv 20)

| Option | Perk upgrade | Plays as |
|---|---|---|
| **A. Thousand Needles** | Needle Fan +3 needles; Poison max 5 → 8 on your targets | Clouds of needles that stack every status |
| **B. Silent Needle** | Hidden weapon attacks can't be dodged; +15% crit | One needle, in the right place |

## Realm 3: Core Formation (Lv 21–30)

| Lv | Type | A. Thousand Needles | B. Silent Needle |
|---|---|---|---|
| 22 | Skill | **Smoke Pellet**: 1 AP, 5% Qi, CD 3. +25% dodge until your next turn | same |
| 24 | Upgrade | Needle Fan: 25% → 30% per needle | Iron Dart: 70% → 110% |
| 26 | Upgrade | Meridian Needle: cooldown 3 → 2 | same |
| 28 | Passive | **Venom Coating**: Poison on your targets deals +25% | **Pressure Points**: your crits Weaken the target for 1 round |
| **30** | **Stage** | **Needle Lord** (title). Perk: status chances +10% → +20% | same |

## Realm 4: Nascent Soul (Lv 31–40)

| Lv | Type | A. Thousand Needles | B. Silent Needle |
|---|---|---|---|
| 32 | Skill | **Storm of Needles**: 3 AP, 15% Qi, CD 2. 8 needles of 25% on random enemies, each 20% chance to add Poison, Bleed or Paralyze (random) | same |
| 34 | Upgrade | Smoke Pellet: +25% → +35% dodge | same |
| 36 | Upgrade | Storm of Needles: 8 → 10 needles | same |
| 38 | Passive | **Many Hands**: you can use 4 items per fight instead of 3 (`../09-items-and-equipment.md`) | same |
| **40** | **Stage** | **Fork 2** (below) | |

### Fork 2 (Lv 40)

| After | Option | Perk upgrade |
|---|---|---|
| Thousand Needles | **A. Poison Cloud** | When a Poisoned enemy dies, its Poison spreads to every other enemy |
| Thousand Needles | **B. Toxic Overload** | At max Poison, the target takes ×2 from Poison ticks |
| Silent Needle | **A. Heart Needle** | Your crits on Paralyzed enemies deal ×2 |
| Silent Needle | **B. Ghost Needle** | Your first hidden weapon hit in each fight Seals meridians for 2 rounds (resisted as usual) |

In the engine (Lv 40): **Heart Needle** counts a target as Paralyzed while its AP loss is waiting for its next turn.

## Realm 5: Soul Transformation (Lv 41–50)

| Lv | Type | A. Thousand Needles | B. Silent Needle |
|---|---|---|---|
| 42 | Skill | **Rain of Poison**: 3 AP, 20% Qi, CD 3. +2 Poison on every enemy | **Soul-Piercing Needle**: 2 AP, 12% Qi, CD 2. 200%; can't be dodged, ignores 50% defense |
| 44 | Upgrade | Rain of Poison: +2 → +3 Poison | Soul-Piercing Needle: 200% → 240% |
| 46 | Upgrade | Numbing Needle: 40% → 60% | same |
| 48 | Passive | **Steady Hand**: crit damage +15% | same |
| **50** | **Stage** | **Needle Monarch** (title). Perk: hidden weapon skills ignore 15% defense | same |

## Realm 6: Ascension (Lv 51–60)

| Lv | Type | A. Thousand Needles | B. Silent Needle |
|---|---|---|---|
| 52 | Skill | **Thousand Hands**: 3 AP, 20% Qi, CD 5. 3 rounds: every 1-AP hidden weapon skill fires twice | same |
| 54 | Upgrade | Thousand Hands: lasts 4 rounds | same |
| 56 | Upgrade | Needle Fan: +2 more needles | Soul-Piercing Needle: 240% → 300% |
| 58 | Passive | **Hidden Heart**: +10% crit | same |
| **60** | **Stage** | **Thousand Hands Master** (title) + capstone **Heaven-Covering Needles**: 5 AP, 35% Qi, CD 4. 30 needles of 20% on random enemies, +1 Poison each | **Silent Death** (title) + capstone **Final Needle**: 4 AP, 30% Qi, CD 4. 400% to one target; can't be dodged, always crits; if it kills, refunds 2 AP |

## Summary

- **Skills:** 9 + capstone; 7 attack (Flying Needle, Iron Dart, Numbing Needle, Needle Fan, Meridian Needle, Storm of Needles, the fork skill), 1 mobility (Smoke Pellet), 1 buff (Thousand Hands).
- Most skills cost 1 AP, so hidden weapons use every AP a turn leaves, and reactions get little.
- **Against Alchemy (Poison Master):** both poison; hidden weapons deliver it by hand at 1 AP, Alchemy through pills and clouds.

**Balance pass (Nov 2026):** Needle Thrower (Lv 10) also gives +50% max HP, and Hidden Sovereign (Lv 50) +20% damage (was +10%): the precision arts had about 40% of a typical build's effective HP and fell in 3 turns. See `../05-combat.md` (Power spread).
