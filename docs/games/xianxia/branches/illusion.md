# Illusion: Draft v0.1

Qi side. Attack value: **Soul** (Divine Sense). Role: mind control: **Fear**, **Charm**, **Confusion** and **Sleep**. The level pattern is in `../01-paths-and-branches.md` (Branch levels). All numbers are placeholders.

- **Stat split:** how this branch shapes Qi Refining's points (`../02-stats.md`): **2 Divine Sense, 1 Dao Heart, 1 Comprehension**. (as the game has it, Nov 2026: the sweep found this doc and the data apart, and the art is balanced around the data)
- **Forks:** Lv 20 (Dream Weaver or Heart Demon) and Lv 40 (two options per Lv 20 choice).

**Mind statuses** are control resisted with **Dao Heart** instead of Divine Sense (`../04-skills.md`), and get weaker each time in a fight:
- **Fear** (1 round): −1 AP and −20% damage dealt.
- **Charm** (1 round): the target's next single-target attack goes at one of its own allies.
- **Confusion** (1 round): each of the target's attacks has a 50% chance to hit a random fighter instead.
- **Sleep**: the target loses all its AP next turn, unless it's hit first; the hit wakes it.

## Realm 1: Qi Condensation (Lv 1–10)

| Lv | Type | Reward |
|---|---|---|
| 2 | Skill | **Mind Spike**: 1 AP, 4% Qi. 70% |
| 4 | Skill | **Phantom Image**: 2 AP, 8% Qi, CD 3. 2 illusory copies of you; each takes one hit meant for you |
| 6 | Skill | **Terror**: 2 AP, 10% Qi, CD 3. 60% chance to Fear |
| 8 | Skill | **Bewilder**: 3 AP, 15% Qi, CD 2. Each enemy has a 30% chance to be Confused |
| **10** | **Stage** | **Illusionist** (title). Perk: Fear, Charm, Confusion and Sleep chances +10%; your soul damage +10% against Feared, Charmed, Confused or sleeping enemies |

## Realm 2: Foundation Establishment (Lv 11–20)

| Lv | Type | Reward |
|---|---|---|
| 12 | Skill | **Sleep**: 2 AP, 12% Qi, CD 4. 50% chance to put the target to Sleep |
| 14 | Upgrade | Mind Spike: 70% → 90% |
| 16 | Upgrade | Terror: 60% → 70% |
| 18 | Passive | **Clear Mind**: Fear, Charm and Illusion resistance 30% |
| **20** | **Stage** | **Fork 1** (below) |

### Fork 1 (Lv 20)

| Option | Perk upgrade | Plays as |
|---|---|---|
| **A. Dream Weaver** | Sleep and Confusion chances +20%; the hit that wakes a sleeping enemy deals ×1.5 | Puts a whole fight to sleep, then wakes it painfully |
| **B. Heart Demon** | Terror chance +20%; Feared enemies lose 3% of max HP at the start of their turns | Fear that drives enemies mad |

## Realm 3: Core Formation (Lv 21–30)

| Lv | Type | A. Dream Weaver | B. Heart Demon |
|---|---|---|---|
| 22 | Skill | **Charm**: 2 AP, 12% Qi, CD 4. 40% chance to Charm | same |
| 24 | Upgrade | Bewilder: 30% → 45% | Terror: hits every enemy (each rolls) |
| 26 | Upgrade | Phantom Image: 2 → 3 copies | same |
| 28 | Passive | **Dreamwalk**: Confused enemies' attacks never land on you | **Madness**: Feared enemies take +20% soul damage |
| **30** | **Stage** | **Illusion Lord** (title). Perk: mind status chances +10% → +20% | same |

## Realm 4: Nascent Soul (Lv 31–40)

| Lv | Type | A. Dream Weaver | B. Heart Demon |
|---|---|---|---|
| 32 | Skill | **Nightmare**: 3 AP, 20% Qi, CD 3. 200%; 300% against a Feared, Charmed, Confused or sleeping target | same |
| 34 | Upgrade | Charm: 40% → 50% | same |
| 36 | Upgrade | Nightmare: cooldown 3 → 2 | same |
| 38 | Passive | **Veiled Mind**: soul damage taken −15% | same |
| **40** | **Stage** | **Fork 2** (below) | |

### Fork 2 (Lv 40)

| After | Option | Perk upgrade |
|---|---|---|
| Dream Weaver | **A. Endless Dream** | Sleep lasts until the target is hit, up to 2 turns |
| Dream Weaver | **B. Shared Dream** | Sleep also falls on one more enemy |
| Heart Demon | **A. Heart Devourer** | When a Feared enemy dies, every enemy has to resist Fear |
| Heart Demon | **B. Inner Demon** | Charmed enemies' attacks on their allies deal +50% |

In the engine (Lv 40): **Endless Dream** gives Sleep one more turn, still broken by a hit. Charmed enemies don't attack on their own in the engine, so **Inner Demon** makes a charmed enemy strike one of its allies at once, at +50%.

## Realm 5: Soul Transformation (Lv 41–50)

| Lv | Type | A. Dream Weaver | B. Heart Demon |
|---|---|---|---|
| 42 | Skill | **Mass Sleep**: 3 AP, 25% Qi, CD 4. Each enemy has a 40% chance to fall asleep | **Demon Visage**: 3 AP, 20% Qi, CD 3. 150% to all enemies; Fear on all (resisted as usual) |
| 44 | Upgrade | Mass Sleep: 40% → 50% | Demon Visage: 150% → 190% |
| 46 | Upgrade | Mind Spike: hits twice | same |
| 48 | Passive | **Iron Will**: Fear, Charm and Illusion resistance 30% → 60% | same |
| **50** | **Stage** | **Illusion Monarch** (title). Perk: illusion skills ignore 20% soul defense | same |

## Realm 6: Ascension (Lv 51–60)

| Lv | Type | A. Dream Weaver | B. Heart Demon |
|---|---|---|---|
| 52 | Skill | **Mirror World**: 4 AP, 30% Qi, CD 5. Zone for 3 rounds: every enemy has to resist Confusion each round | same |
| 54 | Upgrade | Mirror World: lasts 4 rounds | same |
| 56 | Upgrade | Nightmare: 200% → 250% (300% → 380%) | Demon Visage: cooldown 3 → 2 |
| 58 | Passive | **Unreal**: +10% dodge | same |
| **60** | **Stage** | **Dream Lord** (title) + capstone **Eternal Dream**: 5 AP, 40% Qi, CD 5. Every enemy has to resist Sleep; sleeping enemies take ×2 from the hit that wakes them | **Heart Demon Sovereign** (title) + capstone **Thousand Demons Heart**: 5 AP, 40% Qi, CD 4. 250% to all enemies; Fear and Charm on all (resisted as usual) |

## Summary

- **Skills:** 9 + capstone; 3 attack (Mind Spike, Nightmare, Demon Visage or the capstone), 5 control (Terror, Bewilder, Sleep, Charm, Mass Sleep, Mirror World), 1 defense (Phantom Image).
- **Dao Heart is the defense:** high Dao Heart (events, the monk origin, `../08-origins-and-roots.md`) is the answer to Illusion, the way Divine Sense answers Stun.
- **Naming:** "Heart Demon" here is the fork; the breakthrough check is the Dao Heart check (`../03-realms-and-levels.md`).


## Broken Minds (Nov 2026)

Lv 1: illusion skills deal **+30%** to a target that is feared, charmed, asleep or stunned; **Nightmare +60%**. Control is the setup, these hits the payoff (Sleep breaks on any hit, so wake them with the big one). Also Mind Spike 70% → 90% (upgrade 108%) and the Lv 10 bonus +10% → +25%. The AI values a control status by the payoff it opens. Realm-3 duel win rate in the sim: 19% → 38%.

**Balance pass (Nov 2026):** Mind Spike Lv 14: 90% → 125% (was → 108%); Illusionist (Lv 10) +45% illusion damage (was +35%); Perfected Way (Lv 58) +30% max HP (was +10%). See `../05-combat.md` (Power spread).
