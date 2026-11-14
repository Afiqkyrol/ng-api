# Dark Cultivation: Draft v0.1

Qi side, element branch, element **Dark**, heavenly root (rarest). Attack value: **Spell** (Essence). Role: **Corrosion** that wears defense down, draining HP and Qi, and curses that **Seal** and strip buffs.

The level pattern every branch follows is in `../01-paths-and-branches.md` (Branch levels). Skill costs, statuses and the damage order are in `../04-skills.md` and `../05-combat.md`. All numbers are placeholders.

- **Stat split:** how this branch shapes Qi Refining's points (`../02-stats.md`): **2 Divine Sense, 1 Essence, 1 Comprehension**. (as the game has it, Nov 2026: the sweep found this doc and the data apart, and the art is balanced around the data)
- **Even levels:** the reward listed below.
- **Forks:** Lv 20 (Abyss or Eclipse) and Lv 40 (two options that depend on the Lv 20 choice).

**Status:**
- **Corrosion** (max 6 stacks, loses 1 per round): −5% physical and spell defense per stack.

Dark is an element, not a path: a Dark cultivator isn't demonic by itself. Karma comes from what they do (`../11-sects-and-factions.md`). Dark deals ×1.3 to Light and takes ×1.3 from it (`../05-combat.md`, Elements).

## Realm 1: Qi Condensation (Lv 1–10)

| Lv | Type | Reward |
|---|---|---|
| 2 | Skill | **Shadow Bolt**: 1 AP, 4% Qi. 70%, +1 Corrosion |
| 4 | Skill | **Qi Siphon**: 2 AP, 8% Qi, CD 2. 100%; the target loses 10% of its max Qi and you gain it |
| 6 | Skill | **Shadow Veil**: 2 AP, 10% Qi, CD 3. +30% dodge until your next turn; your next dark skill deals +20% |
| 8 | Skill | **Dark Wave**: 3 AP, 15% Qi, CD 1. 70% to all enemies, +1 Corrosion each |
| **10** | **Stage** | **Dark Cultivator** (title). Perk: your dark skills heal you 10% of the damage dealt |

## Realm 2: Foundation Establishment (Lv 11–20)

| Lv | Type | Reward |
|---|---|---|
| 12 | Skill | **Curse of Weakness**: 2 AP, 10% Qi, CD 3. Weaken for 2 rounds (−25% damage dealt), +1 Corrosion |
| 14 | Upgrade | Shadow Bolt: 70% → 90% |
| 16 | Upgrade | Qi Siphon: 10% → 15% of max Qi |
| 18 | Passive | **Night Body**: +5% dodge; spell defense +10% |
| **20** | **Stage** | **Fork 1** (below) |

### Fork 1 (Lv 20)

| Option | Perk upgrade | Plays as |
|---|---|---|
| **A. Abyss** | Corrosion max 6 → 8, and your Corrosion loses a stack only every 2 rounds | Darkness that eats through any defense over time |
| **B. Eclipse** | Your dark skills have a 20% chance to Seal meridians for 1 round; your hits remove one timed buff from the target | Curses that shut a cultivator's techniques down |

## Realm 3: Core Formation (Lv 21–30)

| Lv | Type | A. Abyss | B. Eclipse |
|---|---|---|---|
| 22 | Skill | **Shadow Bind**: 2 AP, 12% Qi, CD 3. 80%, 40% chance to Seal meridians for 1 round | same |
| 24 | Upgrade | Dark Wave: +2 Corrosion instead of +1 | Shadow Bind: Seal chance 40% → 60% |
| 26 | Upgrade | Shadow Veil: cooldown 3 → 2 | same |
| 28 | Passive | **Rot**: Corroded enemies lose 1% of max HP per stack at the start of their turns | **Void Hunger**: your drain heals 10% → 20% |
| **30** | **Stage** | **Dark Lord** (title). Perk: Corroded enemies take +10% from you | same |

## Realm 4: Nascent Soul (Lv 31–40)

| Lv | Type | A. Abyss | B. Eclipse |
|---|---|---|---|
| 32 | Skill | **Abyssal Spear**: 4 AP, 25% Qi, CD 3. 220%, +2 Corrosion | same |
| 34 | Upgrade | Curse of Weakness: lasts 3 rounds | same |
| 36 | Upgrade | Abyssal Spear: cooldown 3 → 2 | same |
| 38 | Passive | **Devour**: when an enemy dies, regain 10% of your max HP and Qi | same |
| **40** | **Stage** | **Fork 2** (below) | |

### Fork 2 (Lv 40)

| After | Option | Perk upgrade |
|---|---|---|
| Abyss | **A. Erosion** | Corrosion −5% → −7% defense per stack |
| Abyss | **B. Black Hole** | When a Corroded enemy dies, its stacks spread to every other enemy |
| Eclipse | **A. Total Eclipse** | Your Seals last 2 rounds |
| Eclipse | **B. Soul Theft** | Buffs you remove from enemies are given to you |

In the engine (Lv 40): **Erosion** scales Corrosion's defense loss by the same share, −6% → −8.4% a stack on the current data (the table's −5% → −7% is the older number).

## Realm 5: Soul Transformation (Lv 41–50)

| Lv | Type | A. Abyss | B. Eclipse |
|---|---|---|---|
| 42 | Skill | **Abyssal Tide**: 3 AP, 20% Qi, CD 3. Every enemy takes 25% per Corrosion stack it has (the stacks stay) | **Eclipse Strike**: 3 AP, 20% Qi, CD 2. 200%; removes every timed buff from the target; 50% chance to Seal meridians |
| 44 | Upgrade | Abyssal Tide: 25% → 35% per stack | Eclipse Strike: 200% → 240% |
| 46 | Upgrade | Shadow Bolt: hits twice | same |
| 48 | Passive | **Unlit**: light attacks against you deal ×1.3 → ×1.1 | same |
| **50** | **Stage** | **Dark Monarch** (title). Perk: your dark skills heal you 10% → 20% of the damage dealt (Void Hunger: 30%) | same |

## Realm 6: Ascension (Lv 51–60)

| Lv | Type | A. Abyss | B. Eclipse |
|---|---|---|---|
| 52 | Skill | **Endless Night**: 4 AP, 30% Qi, CD 5. Zone for 3 rounds: every enemy takes 30% and +1 Corrosion each round | same |
| 54 | Upgrade | Endless Night: lasts 4 rounds | same |
| 56 | Upgrade | Dark Wave: 70% → 100% | Shadow Bind: 80% → 130% |
| 58 | Passive | **Heart of Darkness**: dark attacks against you deal ×0.5 | same |
| **60** | **Stage** | **Abyss Sovereign** (title) + capstone **Abyssal Gate**: 5 AP, 40% Qi, CD 4. 200% to all enemies; every enemy goes to max Corrosion | **Eclipse Emperor** (title) + capstone **World Eclipse**: 5 AP, 40% Qi, CD 4. 250% to all enemies; Seal on all (resisted as usual); removes all their timed buffs |

## Summary

| Reward | Count | Levels |
|---|---|---|
| Skills | 9 + capstone | 2, 4, 6, 8, 12, 22, 32, 42 (fork skill), 52; capstone at 60 |
| Upgrades | 10 | 14, 16, 24, 26, 34, 36, 44, 46, 54, 56 |
| Passives | 5 | 18, 28, 38, 48, 58 |
| Stages | 6 | 10, 20 (Fork 1), 30, 40 (Fork 2), 50, 60 |

- **Skill mix:** 5 attack (Shadow Bolt, Qi Siphon, Dark Wave, Abyssal Spear, Endless Night), 2 curses (Curse of Weakness, Shadow Bind), 1 mobility (Shadow Veil), plus the fork skill.
- **Against Ghost:** Ghost commands souls and summons; Dark corrodes and curses the enemy itself.
- Qi Siphon is the only Qi drain in the game so far; watch it against Qi builds in long fights.


**Forks in the game (Nov 2026):** the data had given every fork a generic "area +15%" or "single +15%" while the fork screen showed this doc's paths; now each fork does what it says. Fork A (Abyss) in the game: Corrosion max 8, and yours lasts twice as long (a status's stacks run out together, so "a stack every 2 rounds" became twice the rounds).
