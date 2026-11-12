# Blood Refining: Draft v0.1

Body side, demonic. Role: berserker who **pays HP** for power and gets stronger when hurt. Attack value: **Physical** (Physique). Skill costs marked "HP" are % of max HP; an HP cost can never take you to 0. The level pattern is in `../01-paths-and-branches.md` (Branch levels). All numbers are placeholders.

- **Every level:** 4 stat points: **3 Physique, 1 Agility** (HP is this branch's resource, so it may go above 2 Physique; see `../02-stats.md`).
- **Even levels:** the reward listed below.
- **Forks:** Lv 20 (Blood Demon or Berserker) and Lv 40 (two options per Lv 20 choice).

## Realm 1: Qi Condensation (Lv 1–10)

| Lv | Type | Reward |
|---|---|---|
| 2 | Skill | **Blood Strike**: 1 AP, 5% HP. 110% |
| 4 | Skill | **Blood Rush**: 1 AP, 8% HP, once per turn. +2 AP this turn (net +1) |
| 6 | Skill | **Blood Shield**: 1 AP, 10% HP, CD 3. Shield worth twice the HP paid, for 2 rounds |
| 8 | Skill | **Leech Cut**: 2 AP, 6% HP. 130%, heals 50% of the damage dealt |
| **10** | **Stage** | **Blood Cultivator** (title). Perk: +1% damage per 2% of HP missing |

## Realm 2: Foundation Establishment (Lv 11–20)

| Lv | Type | Reward |
|---|---|---|
| 12 | Skill | **Blood Frenzy**: 2 AP, 10% HP, CD 4. 3 rounds: +30% damage, −15% defense |
| 14 | Upgrade | Blood Strike: 110% → 130% |
| 16 | Upgrade | Blood Shield: twice → 2.5 times the HP paid |
| 18 | Passive | **Blood Scent**: +10% damage against Bleeding enemies |
| **20** | **Stage** | **Fork 1** (below) |

### Fork 1 (Lv 20)

| Option | Perk upgrade | Plays as |
|---|---|---|
| **A. Blood Demon** | All your damage heals you for 10% of the damage dealt | Drains life to pay for the next skill |
| **B. Berserker** | +1% damage per **1%** of HP missing (doubled); below 30% HP, −20% damage taken | Lives at low HP and hits hardest there |

## Realm 3: Core Formation (Lv 21–30)

| Lv | Type | A. Blood Demon | B. Berserker |
|---|---|---|---|
| 22 | Skill | **Blood Escape**: 2 AP, 20% HP, CD 5. Guaranteed escape from the fight; or, if you stay, untargetable for 1 round and you act first next round | same |
| 24 | Upgrade | Leech Cut: heals 50% → 70% of the damage dealt | Blood Strike: cost 5% → 3% HP, +1 Bleed |
| 26 | Upgrade | Blood Frenzy: +30% → +40% damage | same |
| 28 | Passive | **Thick Blood**: Bleed resistance 60% | same |
| **30** | **Stage** | **Blood Lord** (title). Perk: HP costs −20% | same |

## Realm 4: Nascent Soul (Lv 31–40)

| Lv | Type | A. Blood Demon | B. Berserker |
|---|---|---|---|
| 32 | Skill | **Hemorrhage**: 2 AP, 8% HP, CD 1. 90%, +3 Bleed | same |
| 34 | Upgrade | Blood Escape: CD 5 → 4, also removes control effects | same |
| 36 | Upgrade | Hemorrhage: +3 → +4 Bleed | same |
| 38 | Passive | **Blood Debt**: every 20% of max HP you pay in a fight gives +5% damage for the rest of it (max +25%) | same |
| **40** | **Stage** | **Fork 2** (below) | |

### Fork 2 (Lv 40)

| After | Option | Perk upgrade |
|---|---|---|
| Blood Demon | **A. Blood Sea** | Healing beyond your max HP becomes a shield (up to 20% of max HP) |
| Blood Demon | **B. Blood Puppet** | Bleed on enemies heals you for 50% of the damage it deals |
| Berserker | **A. Undying Rage** | Once per fight, the hit that would take you below 10% HP leaves you at 10%, and for 1 round you can't go lower |
| Berserker | **B. Frenzied Tempo** | Below 50% HP, Blood Rush costs no HP |

## Realm 5: Soul Transformation (Lv 41–50)

| Lv | Type | A. Blood Demon | B. Berserker |
|---|---|---|---|
| 42 | Skill | **Crimson Burst**: 3 AP, 15% HP, CD 2. 100% to all enemies, heals 25% of the total dealt | **Rampage Strike**: 3 AP, 12% HP, CD 2. 150% + 1% per 1% of HP missing |
| 44 | Upgrade | Crimson Burst: heals 25% → 40% of the total | Rampage Strike: ignores 30% defense |
| 46 | Upgrade | Blood Rush: also +5% damage for the turn | same |
| 48 | Passive | **Iron Blood**: healing received +20% | same |
| **50** | **Stage** | **Blood Monarch** (title). Perk: Bleed max 5 → 8; your Blood skills get +10% crit | same |

## Realm 6: Ascension (Lv 51–60)

| Lv | Type | A. Blood Demon | B. Berserker |
|---|---|---|---|
| 52 | Skill | **Berserk Heart**: 2 AP, no cost, CD 5. 3 rounds: your HP costs give +10% damage each, and can't take you below 1 HP | same |
| 54 | Upgrade | Berserk Heart: lasts 4 rounds | same |
| 56 | Upgrade | Leech Cut: 130% → 160% | Rampage Strike: no cooldown |
| 58 | Passive | **Blood Never Dries**: below 30% HP, your Blood skills heal ×1.5 | same |
| **60** | **Stage** | **Blood Ancestor** (title) + capstone **Sea of Blood**: 5 AP, 30% HP, CD 4. 200% to all enemies, heals 60% of the total dealt | **Asura** (title) + capstone **Asura Rampage**: 5 AP, 25% HP, once per fight. 3 rounds: Blood skills cost no HP and deal +40%; immune to Stun and fear |

## Summary

- **Skills:** 8 shared + 1 fork skill + capstone. 4 attack (Blood Strike, Leech Cut, Hemorrhage, fork skill), 1 defense (Blood Shield), 2 mobility (Blood Rush, Blood Escape), 2 utility (Blood Frenzy, Berserk Heart).
- **Cut from the v0.2 skill list:** Blood Transfusion (healing allies doesn't fit a solo berserker; a Blood + support hybrid can bring it back). Crimson Burst moved from Lv 20 to the Blood Demon fork skill.
