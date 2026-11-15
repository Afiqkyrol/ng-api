# Beast Taming: Draft v0.1

Qi side. Attack value: **Soul** (Divine Sense) for your own skills; your beast fights with its own profile. Role: a **spirit beast** that fights beside you and grows with you. The level pattern is in `../01-paths-and-branches.md` (Branch levels). All numbers are placeholders.

- **Stat split:** how this branch shapes Qi Refining's points (`../02-stats.md`): **2 Physique, 2 Divine Sense**. (as the game has it, Nov 2026: the sweep found this doc and the data apart, and the art is balanced around the data)
- **Forks:** Lv 20 (Beast Bond or Herd Master) and Lv 40 (two options per Lv 20 choice).
- Taught by the Hundred Beast Valley (`../12-world-map.md`).

**Your beast:** a bound spirit beast, found or hatched in the world (an event, `../13-events-and-narrator.md`). It's a summon that is with you from the first round: **60% of your max HP**, attacking for **70% of your Soul value**, with its kind's element (a fire fox burns, a thunder hawk paralyzes). It doesn't count toward the 2 companions (`../11-sects-and-factions.md`). It grows with this branch, and faster when you feed it pills and beast cores.

## Realm 1: Qi Condensation (Lv 1–10)

| Lv | Type | Reward |
|---|---|---|
| 2 | Skill | **Spirit Beast**: your bound beast fights beside you from the first round of every fight (above) |
| 4 | Skill | **Command: Attack**: 1 AP, 3% Qi. Your beast attacks a target now for 100% |
| 6 | Skill | **Beast Guard**: 1 AP, 4% Qi, CD 2. Until your next turn, the next single-target attack on you hits your beast instead |
| 8 | Skill | **Feral Howl**: 2 AP, 8% Qi, CD 3. You and your beasts deal +20% for 2 rounds |
| **10** | **Stage** | **Beast Tamer** (title). Perk: your beasts +20% HP and damage |

## Realm 2: Foundation Establishment (Lv 11–20)

| Lv | Type | Reward |
|---|---|---|
| 12 | Skill | **Mend Beast**: 1 AP, 5% Qi, CD 2. Heals one of your beasts 25% of its max HP |
| 14 | Upgrade | Command: Attack: 100% → 130% |
| 16 | Upgrade | Beast Guard: covers 2 attacks |
| 18 | Passive | **Shared Senses**: you and your beasts get +5% dodge |
| **20** | **Stage** | **Fork 1** (below) |

### Fork 1 (Lv 20)

| Option | Perk upgrade | Plays as |
|---|---|---|
| **A. Beast Bond** | Your buffs also apply to your beast, and its buffs to you; your beast +20% more | One great beast and its master, as one |
| **B. Herd Master** | Instead of one beast, **3 smaller beasts** (30% of your max HP each, attacking for 40%) | A pack that surrounds the enemy |

## Realm 3: Core Formation (Lv 21–30)

| Lv | Type | A. Beast Bond | B. Herd Master |
|---|---|---|---|
| 22 | Skill | **Pack Hunt**: 3 AP, 15% Qi, CD 2. Each of your beasts attacks the target, and you strike it for 80% | same |
| 24 | Upgrade | Command: Attack: 130% → 160% | Herd beasts: 30% → 40% of your max HP |
| 26 | Upgrade | Feral Howl: +20% → +30% | same |
| 28 | Passive | **Soul Bond**: 15% of the damage you take goes to your beast, and 15% of what it takes goes to you | **Swarm**: each beast attack has a 20% chance to add 1 Bleed |
| **30** | **Stage** | **Beast Lord** (title). Perk: your beasts +20% → +40% HP and damage | same |

## Realm 4: Nascent Soul (Lv 31–40)

| Lv | Type | A. Beast Bond | B. Herd Master |
|---|---|---|---|
| 32 | Skill | **Beast Fury**: 3 AP, 20% Qi, CD 3. Your beast attacks 3 times for 80% (Herd: each beast once) | same |
| 34 | Upgrade | Mend Beast: heals all your beasts | same |
| 36 | Upgrade | Beast Fury: cooldown 3 → 2 | same |
| 38 | Passive | **Primal Bond**: once per fight, a fallen beast comes back at 50% HP at the start of your next turn | same |
| **40** | **Stage** | **Fork 2** (below) | |

### Fork 2 (Lv 40)

| After | Option | Perk upgrade |
|---|---|---|
| Beast Bond | **A. Merge** | New skill **Merge** (3 AP, once per fight): merge with your beast for 3 rounds: its HP is added to yours and you deal +30% |
| Beast Bond | **B. Alpha Command** | Your beast always acts first in the round |
| Herd Master | **A. Stampede** | 4 herd beasts instead of 3 |
| Herd Master | **B. Pack Tactics** | Each beast that attacks a target gives the next attack on it +10% (resets each round) |

In the engine (Lv 40): **Merge** needs a beast out; the beast doesn't come back out when the 3 rounds end (call it again). **Stampede** is one more herd beast than Call of the Wild gives now (2 → 3 on the current data).

## Realm 5: Soul Transformation (Lv 41–50)

| Lv | Type | A. Beast Bond | B. Herd Master |
|---|---|---|---|
| 42 | Skill | **Spirit Beast Awakening**: 3 AP, 20% Qi, CD 5. Your beast awakens for 3 rounds: +50% damage, and it heals 30% of its max HP | **Call of the Wild**: 3 AP, 20% Qi, once per fight. 2 wild beasts join for the fight (each 30% of your max HP) |
| 44 | Upgrade | Spirit Beast Awakening: +50% → +70% | Call of the Wild: 2 → 3 beasts |
| 46 | Upgrade | Pack Hunt: your strike 80% → 120% | same |
| 48 | Passive | **Beast Hide**: physical damage taken −10% for you and your beasts | same |
| **50** | **Stage** | **Beast Monarch** (title). Perk: your beasts ignore 15% defense | same |

## Realm 6: Ascension (Lv 51–60)

| Lv | Type | A. Beast Bond | B. Herd Master |
|---|---|---|---|
| 52 | Skill | **Beast King's Roar**: 3 AP, 20% Qi, CD 5. 3 rounds: your beasts deal +30% and Weaken the enemies they hit | same |
| 54 | Upgrade | Beast King's Roar: lasts 4 rounds | same |
| 56 | Upgrade | Beast Fury: 3 → 4 attacks | Pack Hunt: 120% → 150% |
| 58 | Passive | **Beast Heart**: your beasts +20% max HP | same |
| **60** | **Stage** | **Beast Sovereign** (title) + capstone **One With the Beast**: 5 AP, 40% Qi, CD 5. You and your beast each attack 3 times for 120% | **Primal Shepherd** (title) + capstone **Primal Stampede**: 5 AP, 40% Qi, CD 4. Every beast you have deals 250% to all enemies |

## Summary

- **Skills:** 9 + capstone; the beast itself (Lv 2), 4 commands or attacks (Command: Attack, Pack Hunt, Beast Fury, the capstone), 2 support (Mend Beast, Feral Howl), 1 protection (Beast Guard), 1 buff (Beast King's Roar), plus the fork skill.
- **The beast is a character:** it's named, it can die in a death fight (`../07-death-and-reincarnation.md`), and a strong bond may carry into the next life as a past-life connection (`../11-sects-and-factions.md`, Companions).


**Forks in the game (Nov 2026):** the data had given every fork a generic "area +15%" or "single +15%" while the fork screen showed this doc's paths; now each fork does what it says. Fork A (Beast Bond) in the game: your beast +20% HP and damage; buffs on all allies reach it already, but your self-buffs and its buffs aren't shared yet.

**Balance pass (Nov 2026):** The Spirit Beast has 25% of your max HP (was 50%) and attacks for 60% (was 80%); Beast Tamer (Lv 10) gives +10% beast damage (was +20% damage and +20% HP). Herd Master (Fork 1 B): 3 beasts of 15% of your max HP each (was 30%); Call of the Wild 35% (was 40%), ×1.15 with the Lv 24 B upgrade (was ×1.33). Realm-1 power 1.93 → about 1.2: the beast's HP had counted twice, as its own and as a wall in front of yours. See `../05-combat.md` (Power spread).
