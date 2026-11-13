# Water Cultivation: Draft v0.1

Qi side, element branch, element **Water**, common root. Attack value: **Spell** (Essence). Role: control and healing through **Wet** and **Slow**.

The level pattern every branch follows is in `../01-paths-and-branches.md` (Branch levels). Skill costs, statuses and the damage order are in `../04-skills.md` and `../05-combat.md`. All numbers are placeholders.

- **Stat split:** how this branch shapes Qi Refining's points (`../02-stats.md`): **2 Essence, 2 Divine Sense**.
- **Even levels:** the reward listed below.
- **Forks:** Lv 20 (Tide or Spring) and Lv 40 (two options that depend on the Lv 20 choice).

**Statuses:**
- **Wet** (2 rounds): −20% control resistance. Lightning on a Wet target triggers **Shock** (a guaranteed Paralyze, removes Wet); a Fire hit removes Wet (`../05-combat.md`, Element reactions).
- **Slow:** the target loses 1 AP at the start of its next turn. It's control, resisted like Paralyze.

## Realm 1: Qi Condensation (Lv 1–10)

| Lv | Type | Reward |
|---|---|---|
| 2 | Skill | **Water Bullet**: 1 AP, 4% Qi. 70%, Wet |
| 4 | Skill | **Tidal Wave**: 3 AP, 15% Qi, CD 1. 80% to all enemies, Wet |
| 6 | Skill | **Spring Water**: 2 AP, 10% Qi, CD 2. Heals an ally (or you) 15% of max HP and removes Burn and Bleed |
| 8 | Skill | **Water Prison**: 2 AP, 12% Qi, CD 3. 60%; Slow (100% on a Wet target, 50% otherwise) |
| **10** | **Stage** | **Water Cultivator** (title). Perk: Wet enemies take +10% from your water skills |

## Realm 2: Foundation Establishment (Lv 11–20)

| Lv | Type | Reward |
|---|---|---|
| 12 | Skill | **Whirlpool**: 2 AP, 12% Qi, CD 2. 100% to the target; every other Wet enemy takes 40% |
| 14 | Upgrade | Water Bullet: 70% → 90% |
| 16 | Upgrade | Spring Water: heals 15% → 20% |
| 18 | Passive | **Flowing Body**: Burn damage taken −30%; +5% dodge |
| **20** | **Stage** | **Fork 1** (below) |

### Fork 1 (Lv 20)

| Option | Perk upgrade | Plays as |
|---|---|---|
| **A. Tide** | Area water skills +20%; they Slow every Wet enemy they hit | Waves that drown a whole group's turns |
| **B. Spring** | Healing you do +30%; Spring Water also gives the target a shield of 10% of max HP | The healer who keeps a party standing |

## Realm 3: Core Formation (Lv 21–30)

| Lv | Type | A. Tide | B. Spring |
|---|---|---|---|
| 22 | Skill | **Mist Veil**: 2 AP, 12% Qi, CD 4. You and your allies: +15% dodge for 2 rounds | same |
| 24 | Upgrade | Tidal Wave: 80% → 100% | Spring Water: heals all allies (60% of its value on the others) |
| 26 | Upgrade | Water Prison: cooldown 3 → 2 | same |
| 28 | Passive | **Undertow**: enemies you Slowed take +15% from you until their turn ends | **Living Spring**: you regenerate 2% of max HP at the start of each of your turns |
| **30** | **Stage** | **Tide Lord** (title). Perk: +10% → +20% against Wet enemies | same |

## Realm 4: Nascent Soul (Lv 31–40)

| Lv | Type | A. Tide | B. Spring |
|---|---|---|---|
| 32 | Skill | **Great Flood**: 4 AP, 25% Qi, CD 3. 170% to all enemies, Wet | same |
| 34 | Upgrade | Mist Veil: +15% → +25% dodge | same |
| 36 | Upgrade | Whirlpool: the splash 40% → 60% | Spring Water: cooldown 2 → 1 |
| 38 | Passive | **Water Mirror**: spell damage taken −15% | same |
| **40** | **Stage** | **Fork 2** (below) | |

### Fork 2 (Lv 40)

| After | Option | Perk upgrade |
|---|---|---|
| Tide | **A. Tsunami** | Great Flood hits a second time for 50% |
| Tide | **B. Riptide** | Your Slow takes 2 AP instead of 1 |
| Spring | **A. Fountain of Life** | Healing past full HP becomes a shield (up to 20% of max HP) |
| Spring | **B. Purifying Spring** | Spring Water also removes the AP loss waiting from Paralyze, Stun, Knockdown and Slow |

## Realm 5: Soul Transformation (Lv 41–50)

| Lv | Type | A. Tide | B. Spring |
|---|---|---|---|
| 42 | Skill | **Maelstrom**: 3 AP, 20% Qi, CD 3. 200% to the target and Slow; 100% to every other Wet enemy | **Water of Life**: 3 AP, 20% Qi, CD 4. Heals all allies 25% of max HP and removes Burn and Bleed |
| 44 | Upgrade | Maelstrom: 200% → 240% | Water of Life: 25% → 30% |
| 46 | Upgrade | Whirlpool: 100% → 140% | same |
| 48 | Passive | **Boundless Water**: Earth no longer counters your water (×0.75 → ×0.9) | same |
| **50** | **Stage** | **Water Monarch** (title). Perk: Wet enemies deal −10% damage; water skills +15% | same |

## Realm 6: Ascension (Lv 51–60)

| Lv | Type | A. Tide | B. Spring |
|---|---|---|---|
| 52 | Skill | **Heavenly Deluge**: 3 AP, 20% Qi, CD 5. Zone for 3 rounds: every enemy becomes Wet each round and takes 40% | same |
| 54 | Upgrade | Heavenly Deluge: lasts 4 rounds | same |
| 56 | Upgrade | Great Flood: 170% → 200% | Spring Water: heals 20% → 30% |
| 58 | Passive | **Ocean Heart**: water attacks against you deal ×0.5 | same |
| **60** | **Stage** | **Sovereign of Tides** (title) + capstone **Ocean Collapse**: 5 AP, 40% Qi, CD 4. 250% to all enemies, Slow on all | **Eternal Spring** (title) + capstone **Spring of Eternity**: 4 AP, 35% Qi, once per fight. Heals all allies 60% of max HP, removes Burn and Bleed; for 2 rounds allies take −30% damage |

## Summary

| Reward | Count | Levels |
|---|---|---|
| Skills | 9 + capstone | 2, 4, 6, 8, 12, 22, 32, 42 (fork skill), 52; capstone at 60 |
| Upgrades | 10 | 14, 16, 24, 26, 34, 36, 44, 46, 54, 56 |
| Passives | 5 | 18, 28, 38, 48, 58 |
| Stages | 6 | 10, 20 (Fork 1), 30, 40 (Fork 2), 50, 60 |

- **Skill mix:** 5 attack (Water Bullet, Tidal Wave, Whirlpool, Great Flood, Heavenly Deluge), 1 control (Water Prison), 1 healing (Spring Water), 1 defense (Mist Veil), plus the fork skill: Tide gets another attack (Maelstrom), Spring a team heal (Water of Life).
- **Synergy:** Wet sets up Lightning's Shock; a Water + Lightning pair is the planned element pair (`../01-paths-and-branches.md`).
- Taught by the Azure Cloud Sect and the Jade Spring Sect (`../12-world-map.md`).

## Open questions

- Whether Spring is strong enough solo, or only shines with companions (it's meant to be the party healer).
- Slow and Paralyze both take AP; watch that Tide + Riptide doesn't lock a single enemy out of its turns.
