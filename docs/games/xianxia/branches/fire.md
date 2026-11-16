# Fire Arts: Draft v0.3

Qi side, element **Fire**, common root. Attack: **spell** (Essence + focus), Fire damage. Role: **the burner**: damage that keeps going after the hit, spread over every enemy, and a furnace inside you that makes your fire hotter the longer you push it, until it burns you too. All numbers are placeholders for the simulation.

- **Stat split** in the live game (the pre-v0.5 engine, `branches.json`; the battle5 simulation uses its own builds): **3 Essence, 1 Divine Sense**.

v0.3 (17 November 2026): built into the battle simulation and tuned for duels band by band against the baseline arts (`../sim-reports/fire-bands.md`). The changes, all Fire's own: Burn 20% → **12%** a stack, Heat cools **3** a turn (not 1), and new numbers on Inner Furnace, Searing Palm, Burning Heart, Ignite, Searing Heat, Supernova, Firestorm and Detonation, marked below. Parties not yet checked.

v0.2 (17 November 2026) was designed fresh on the v0.5 rules (`../02-stats.md`), not on v0.1 (in git history). Eight battle skills at Lv 1, 3, 8, 11, 21, 31, 41, 51 (**5 damage, 1 movement, 1 defense, 1 utility**), every other level an upgrade, a resistance or a passive, and a mechanic of its own: **Heat**. It's tuned against the baseline arts (Thunder, Spear, Corpse) and never changes them (`../01-paths-and-branches.md`, Balance baseline). Checked against every art already made for copied effects (`lightning.md`, The rules every art follows): where an effect has the shape of another element's (a burst that consumes stacks, a hit that splashes), it carries Fire's own status, Burn, and is fed by Heat.

## Heat

Thunder's Charge builds on the **enemies**; Spear's Momentum and Iron Body's Tempering build on **you** from hitting and being hit. Fire's Heat is a furnace on you that you **stoke on purpose**, and that **hurts you if you let it run too hot**.

- **Heat** is a gauge on you, **0–10**, starting each fight at **0**.
- **Every Fire skill stokes it** by **1 per AP** it costs (Fire Palm +1, Fireball +2 …). Ember Shroud, Blazing Step, Supernova and Phoenix Body add none.
- **Each Heat** makes your Fire damage **+4%** (+40% at 10), Burn included.
- **Overheat:** at the end of your turn, each Heat **above 6** burns **you** for **3% of your max HP** (Fire damage, your Fire resistance lowers it). At 10 Heat that's 12% a turn.
- At the start of your turn Heat **cools by 3** *(sim, 17 November 2026)*: cooling 1 against four Fire Palms a turn overheated every fight by round 3, long before there is any way to vent.
- Some skills **vent** Heat (spend it for an effect): Blazing Step, Supernova.

So Fire plays a gauge: stoke it for damage, ride near 6, vent before it burns you, or go past it when the kill is close.

## Statuses it uses

| Status | What it does (placeholder) |
|---|---|
| **Burn** | Damage over time: at the start of the target's turn, **12% of the burner's spell attack per stack** *(sim, 17 November 2026)* (with the burner's Heat bonus when it was applied), Fire damage. Stacks up to **3**; lasts **3 turns**, renewed by a new stack. Lowered by Fire resistance; washed off by Water's Healing Stream. First used here |

## Reactions

| Reaction | Trigger | Effect | With |
|---|---|---|---|
| **Overload** | A **Lightning** hit on a **Burning** target | **50%** Lightning damage to every enemy; the target loses its Burn (`../05-combat.md`) | Thunder |
| **Toxic Smoke** | A **Fire** hit on a target with **Corpse Poison** | **60%** of the Fire hit as Poison damage to every enemy, **−15%** accuracy for 1 turn; Corpse Poison ends (`../05-combat.md`) | Corpse |
| **Steam** | A **Fire** hit on a **Wet** target | The Wet **boils off**: it ends, the hit deals **−50%**, and it **Burns nothing**. Water puts fire out | Water |

## Resistances it gives

| | Levels | Total |
|---|---|---|
| **Fire resistance** +5% | 2, 7, 14, 19, 24, 29, 34, 39, 44 | **45%** (the art's cap) |
| **Slow resistance** +5% | 5, 12, 17, 22, 27, 32, 37, 42 | **40%** (the art's cap): fire doesn't sit still |
| **Water resistance** −5% (its weakness) | 10, 20, 30, 40, 50, 60 | **−30%** |

## The battle skills (as learned)

| Lv | Skill | Kind | AP | Cooldown | Effect |
|---|---|---|---|---|---|
| **1** | **Fire Palm** | Damage | 1 | — | **90%** to one enemy, **1 Burn**. +1 Heat |
| **3** | **Fireball** | Damage | 2 | 1 | **150%** to one enemy, **1 Burn**, and **50%** to every other enemy. +2 Heat |
| **8** | **Ember Shroud** | Defense | 2 | 3 | Until your next turn you take **−30%** damage, each hit on you **stokes 1 Heat**, and an enemy that hits you with a **physical** attack gets **1 Burn** |
| **11** | **Blazing Step** | Movement | 1 | 3 | **Vent up to 3 Heat** and **act first** in the next round; the trail you leave gives **every enemy 1 Burn**. (Venting adds no Heat) |
| **21** | **Ignite** | Damage | 2 | 2 | **100%** to one enemy, then **all its Burn goes off at once**: everything its stacks had left to deal, **×0.8** *(sim, 17 November 2026)*, now. Its Burn ends. +2 Heat |
| **31** | **Sea of Flames** | Damage | 3 | 4 | **140%** to **every enemy**, **1 Burn** each, and the field burns for **2 rounds**: each enemy gets **1 Burn** at the start of its turn. +3 Heat |
| **41** | **Supernova** | Damage | 4 | 4 | **Vent all your Heat**: **450%** to one enemy, **+60% per Heat** vented (1050% at 10) *(sim, 17 November 2026)*: with Heat cooling 3 a turn it rarely starts above 5. Adds no Heat |
| **51** | **Phoenix Body** | Utility | 3 | 6 | For **3 rounds**: Overheat **doesn't hurt you**, Heat can rise to **15**, and once, if a hit would make you fall, you're **reborn** from the ashes at **30% HP** and every enemy takes **150%** Fire. Adds no Heat |

## Every level

**N** = new battle skill · **U** = upgrade (named, changing what the skill does) · **R** = resistance · **P** = passive

### Realm 1: Qi Condensation (Lv 1–10)

| Lv | | Reward |
|---|---|---|
| 1 | N | **Fire Palm** (damage) |
| 2 | R | Fire resistance +5% (5%) |
| 3 | N | **Fireball** (damage) |
| 4 | U | Fire Palm · **Kindling**: on an enemy **already Burning**, it puts **2 Burn**, not 1 |
| 5 | R | Slow resistance +5% (5%) |
| 6 | U | Fireball · **Spreading Flames**: the 50% splash also puts **1 Burn** |
| 7 | R | Fire resistance +5% (10%) |
| 8 | N | **Ember Shroud** (defense) |
| 9 | U | Ember Shroud · **Banked Coals**: your Heat **doesn't cool** at the start of your next turn |
| **10** | P | **Inner Furnace** (title: Fire Cultivator): Overheat burns **2%** of your max HP per Heat, not 3% *(sim, 17 November 2026)* (was: the line at 7, which made Fire beat Corpse 88%). Water resistance −5% (−5%) |

### Realm 2: Foundation Establishment (Lv 11–20)

| Lv | | Reward |
|---|---|---|
| 11 | N | **Blazing Step** (movement) |
| 12 | R | Slow resistance +5% (10%) |
| 13 | U | Fire Palm · **Searing Palm**: **+3.5%** *(sim, 17 November 2026)* for each Burn on the target |
| 14 | R | Fire resistance +5% (15%) |
| 15 | U | Blazing Step · **Afterburn**: your next Fire skill this turn costs **1 AP less** (at least 1) |
| 16 | U | Fireball · **Greater Fireball**: 150% → **180%** on the main target |
| 17 | R | Slow resistance +5% (15%) |
| 18 | U | Ember Shroud · **Scorching Aura**: **any** attacker gets Burn, not only physical ones, and **2 Burn**, not 1 |
| 19 | R | Fire resistance +5% (20%) |
| **20** | P | **Burning Heart**: Overheat **can't take you below 1 HP** *(sim, 17 November 2026)* (was a 4th Burn stack: Fire won 76% at Lv 25). Water resistance −5% (−10%) |

### Realm 3: Core Formation (Lv 21–30)

| Lv | | Reward |
|---|---|---|
| 21 | N | **Ignite** (damage) |
| 22 | R | Slow resistance +5% (20%) |
| 23 | U | Ignite · **Flashover**: when it goes off with **3+ Burn**, every other enemy gets **1 Burn** |
| 24 | R | Fire resistance +5% (25%) |
| 25 | U | Fire Palm · **Smouldering**: Burn you put lasts **4** turns, not 3 |
| 26 | U | Blazing Step · **Cauterize**: you heal **3% of your max HP per Heat** vented |
| 27 | R | Slow resistance +5% (25%) |
| 28 | U | Ignite · **Rekindle**: the target keeps **1 Burn** after it goes off |
| 29 | R | Fire resistance +5% (30%) |
| **30** | P | **Searing Heat**: your Burn deals **double** *(sim, 17 November 2026)* (was +25%: Burn had faded to nothing by Lv 35, power 40%). Water resistance −5% (−15%) |

### Realm 4: Nascent Soul (Lv 31–40)

| Lv | | Reward |
|---|---|---|
| 31 | N | **Sea of Flames** (damage) |
| 32 | R | Slow resistance +5% (30%) |
| 33 | U | Sea of Flames · **Fire Rain**: the field burns **3** rounds, not 2 |
| 34 | R | Fire resistance +5% (35%) |
| 35 | U | Fireball · **Meteor**: at **7+ Heat**, the splash is the full main-target damage, not 50% |
| 36 | U | Ember Shroud · **Fire Body**: −30% → **−40%** |
| 37 | R | Slow resistance +5% (35%) |
| 38 | U | Ignite · **Funeral Pyre**: if it **kills**, every other enemy gets **2 Burn** |
| 39 | R | Fire resistance +5% (40%) |
| **40** | P | **Furnace Body**: Overheat burns you for **half**. Water resistance −5% (−20%) |

### Realm 5: Soul Transformation (Lv 41–50)

| Lv | | Reward |
|---|---|---|
| 41 | N | **Supernova** (damage) |
| 42 | R | Slow resistance +5% (**40%**, cap) |
| 43 | U | Supernova · **Collapsing Star**: it also sets off the target's Burn, **+20% per stack** (the stacks end) |
| 44 | R | Fire resistance +5% (**45%**, cap) |
| 45 | U | Sea of Flames · **Firestorm**: its hit 140% → **320%** *(sim, 17 November 2026)* (180% left Fire at 44% power; over the group budget, to watch in parties) |
| 46 | U | Blazing Step · **Wildfire Trail**: the trail puts **2 Burn** |
| 47 | U | Fire Palm · **Melting Palm**: on an enemy with **3+ Burn**, it strips **10% of its max spell armour** before it hits |
| 48 | U | Supernova · **Solar Flare**: cooldown 4 → **3** |
| 49 | U | Sea of Flames · **Ashfall**: while the field burns, enemies have **−10%** hit chance |
| **50** | P | **Undying Flame**: Heat gives **+5%** per Heat, not +4%. Water resistance −5% (−25%) |

### Realm 6: Ascension (Lv 51–60)

| Lv | | Reward |
|---|---|---|
| 51 | N | **Phoenix Body** (utility) |
| 52 | U | Phoenix Body · **Eternal Flame**: lasts **4** rounds |
| 53 | U | Ember Shroud · **Purifying Fire**: it **burns away** the damage over time on you (Bleed, Corpse Poison, Burn) |
| 54 | U | Ignite · **Detonation**: the Burn goes off at **×1.3**, not ×0.8 *(sim, 17 November 2026)* (×2 gave 81% power) |
| 55 | U | Fireball · **Twin Suns**: cooldown 1 → **0** |
| 56 | U | Supernova · **Hypernova**: **50%** of it also strikes every other enemy |
| 57 | U | Blazing Step · **Flash Fire**: cooldown 3 → **2** |
| 58 | U | Sea of Flames · **Eternal Pyre**: the field's Burn **ignores Fire resistance** |
| 59 | U | Phoenix Body · **Nirvana**: you're reborn at **60%** HP, not 30% |
| **60** | P | **Sun Sovereign** (title): your Fire damage **+15%**. Water resistance −5% (**−30%**) |

## Against the budget (as learned)

| Skill | Kind | AP | One enemy | Several enemies | Notes |
|---|---|---|---|---|---|
| Fire Palm | Damage | 1 | 90% + Burn | — | The filler; Burn makes up the rest over 3 turns |
| Fireball | Damage | 2 | 150% + Burn | +50% each | Under budget on one, over it on a group |
| Ignite | Damage | 2 | 100% + the Burn ×0.8 | — | Only as strong as the Burn you laid |
| Sea of Flames | Damage | 3 | 140% + Burn | 140% each + 2 rounds of Burn | The group skill |
| Supernova | Damage | 4 | 450–1050% | — | Only as strong as the Heat you vent |
| Ember Shroud | Defense | 2 | — | — | −30% for a round, and it feeds Heat |
| Blazing Step | Movement | 1 | — | — | Vent Heat, act first, Burn everyone |
| Phoenix Body | Utility | 3 | — | — | 3 rounds without Overheat, and one rebirth |

On paper the hit is under the baseline arts' (Fire Palm 90% against Spark's 100%); Burn and Heat are where it catches up.

## How a Fire cultivator fights

- **Lay Burn, build Heat, cash in.** Fire Palm and Fireball stack Burn and stoke Heat; Ignite sets the Burn off at once; Supernova vents the Heat into one blow.
- **Ride the line.** Heat above 6 burns you; Blazing Step and Supernova vent it, Phoenix Body lets you ignore it for 3 rounds.
- **In a party:** the group burner. Fireball and Sea of Flames Burn every enemy; Overload with a Thunder cultivator, Toxic Smoke with a Corpse cultivator.
- **Weakness:** **Water** (−30% by Lv 60, and Steam: a Wet target takes half from your fire and doesn't Burn), and anything that washes damage over time off (Water's Healing Stream). Its own Heat, if it's careless.

## How it differs from the other arts

| | Thunder | Water | Corpse | Fire |
|---|---|---|---|---|
| Its mechanic | Charge, on the enemies | the Spring, filled by damage dealt | corpses and puppets | **Heat**, stoked on you, and burns you past 6 |
| Its role | burst and Paralyze | healer | summoner | **damage over time on every enemy** |
| Its status | Paralyze | Wet, Slow | Corpse Poison | **Burn** |

## In the simulation (17 November 2026)

Duels, Fire's win rate, 300 fights a pair (`../sim-reports/fire-bands.md`):

| Lv | Thunder | Spear | Corpse | Shadow | Water | Iron Body | Power |
|---|---|---|---|---|---|---|---|
| 5 | 50% | 59% | 59% | 57% | 46% | 47% | 53% |
| 15 | 43% | 51% | 70% | 42% | 30% | 47% | 52% |
| 25 | 51% | 53% | 58% | 34% | 24% | 68% | 55% |
| 35 | 55% | 46% | 37% | 37% | 41% | 85% | 61% |
| 45 | 36% | 55% | 46% | 31% | 29% | 73% | 57% |
| 55 | 58% | 59% | 56% | **17%** | 44% | 75% | 63% |

- **Against the baseline arts it is in range in every band** (36–70%), and its power sits with theirs (baseline 49–64%).
- **Water beats it** (24–30% at Lv 15–25): Steam and the Water weakness, as designed.
- **Iron Body loses to it** (68–85% from Lv 25): Fire is Iron Body's weakness, as designed.
- **Shadow beats it at Lv 55 (17%)**; Shadow isn't a baseline art, left as it is.
- Not yet checked in parties: Firestorm (320% to every enemy) and Burn on every enemy may be strong there.

## Open questions

- **Overheat in the AI:** the planner must value the Heat bonus against the self-burn, and vent before it hurts.
- **Burn on a group** may be strong in parties and weak in duels, like Water's healing; the party simulation should check it.
- **Steam** makes Water a hard counter; watch the Water duel.
