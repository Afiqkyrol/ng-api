# Thunder Arts (Lightning): Draft v0.4

> **Baseline art** (decided 17 November 2026): Thunder, Spear and Corpse are the balance baseline. New arts are tuned against them; tuning a new art never changes this one (`../01-paths-and-branches.md`, Balance baseline).

- **Stat split** in the live game (the pre-v0.5 engine, `branches.json`; the battle5 simulation uses its own builds): **2 Essence, 2 Agility**.

Qi side, element art, element **Lightning**. Attack: **spell** (Essence + focus); every hit deals **Lightning damage**, so it hits **spell armour** and is lowered by **Lightning resistance** (`../02-stats.md`, Damage types and resistances). Role: **build Charge on enemies, then spend it**: chains, Paralyze, and finishers that grow with the Charge they consume. All numbers are placeholders for the simulation.

v0.4: the eight skills follow the mix every art has (below): Chain Lightning folds into Arc's upgrades, Tribulation Storm becomes Tribulation Domain, and Storm Ride is new. v0.3 (eight skills, six of them damage) and earlier are in git history; the grid prototype's version is in `../prototype/lightning.md`.

## The rules every art follows

- **Every level gives something.** Eight levels give a **new battle skill**: three in realm 1 (**Lv 1, 3, 8**) and one in each realm after (**Lv 11, 21, 31, 41, 51**). The others **upgrade** a skill, give a **resistance**, or (at each realm's peak, Lv 10, 20 … 60) a **passive**.
- **The eight skills: at least 3 damage skills, at least 1 movement skill and at least 1 defense skill; the rest are whatever suits the art's build and role** (healing, support, control, more damage …) (decided 17 November 2026; it was 4 damage, 2 defense or utility, 2 movement or utility, which Thunder, Spear, Corpse and Shadow still follow). The main game has no grid, so "movement" means getting out of reach or into place: dodging, acting first, becoming untargetable, stepping in front of an ally.
- **Its own mechanic.** Each art has one mechanic no other art has, and most of its upgrades are about it: building it, reading it, spending it. Two arts may both deal damage or both Paralyze, but never through the same upgrade. Thunder's is **Charge**; Fire would have its own (heat that builds into Burn, say), Spear its own.
- **No copied effects** (decided 17 November 2026). A new skill or upgrade must not do what another art's skill already does under a new name: the same trigger and the same result (a hit that also strikes every other enemy for 60%, a step that takes the next attack meant for an ally, "can't be Stunned while it holds", "restore X% armour"). Shared **statuses** (Paralyze, Knockdown, Bleed, Stun …) can appear in many arts, and every art may have a plain 1 AP strike and its own number changes (a cooldown, a %), but what a skill *does* should come from its own art's mechanic. Before an art is written, check its skills against every art already made. **Element arts may share an effect's shape** when each carries its own element's status (decided 17 November 2026): a Fire bolt that jumps and Burns is not a copy of Thunder's Arc that jumps and Charges; the copy rule is about the same effect with the same result.
- **Statuses** are the game's status effects (`../05-combat.md`, Statuses; to be reworked for the v0.5 stats): they land by their chance, are lowered by the matching status resistance, and last their rounds. Thunder uses **Paralyze**, and **Charge** is a status of its own, stacking.

## Charge

- **Your Lightning hits put 1 Charge on the enemy hit** (some skills more). An enemy holds **at most 5**; it shows on the enemy like any status.
- **An enemy loses 1 Charge at the end of each of its turns**, so it has to be kept up.
- **Charge does nothing on its own.** Skills and upgrades read it (jumps go to the most Charged), and **spend** it: consuming Charge for damage, a certain Paralyze, or a discharge.
- **Stored Charge** (Lightning Barrier, from Lv 23) is Charge on **you**, kept for your next Lightning skill. It doesn't decay; it's spent when used, at most 5.

## Other rules the skills use

- **Damage budget** (`../02-stats.md`, AP and skill damage): a single-target skill is about **100% per 1 AP, 220% per 2 AP, 350% per 3 AP**. A chain or a hit on several enemies spends more in total; it pays for that by being weaker on a lone target. Damage for consuming Charge is paid for by the turns spent building it.
- **Paralyze** (a status): the target **loses 2 AP on its next turn** (of 4). A fighter loses at most 2 AP to Paralyze a turn, however many land. Lowered by Paralyze resistance.
- **A jump** goes to another enemy, **the most Charged first** (ties at random), never back to one already hit by the same cast unless a skill says so, and never to an ally.
- **Armour broken:** a target whose **spell armour is at 0** when a hit lands.

## Resistances it gives

| | Levels | Total |
|---|---|---|
| **Lightning resistance** +5% | 2, 7, 14, 19, 24, 29, 34, 39, 44 | **45%** (the art's cap) |
| **Paralyze resistance** +5% | 5, 12, 17, 22, 27, 32, 37, 42 | **40%** (the art's cap) |
| **Earth resistance** −5% (its weakness) | 10, 20, 30, 40, 50, 60 | **−30%** |

A Thunder cultivator stands up to other Thunder cultivators and to Paralyze, but never becomes immune (no resistance passes 75% from all sources). The deeper the art, the more **Earth** hurts: Earth grounds lightning, and at Lv 60 its damage lands **×1.3**.

## The battle skills (as learned)

| Lv | Skill | Kind | AP | Cooldown | Effect |
|---|---|---|---|---|---|
| **1** | **Spark** | Damage | 1 | — | **100%** to one enemy. **10%** Paralyze. +1 Charge. **Only the first Spark each turn on an enemy can Paralyze it** *(sim, 16 November 2026)*: four Sparks a turn, each rolling a growing chance, Paralyzed the enemy about half its turns |
| **3** | **Arc** | Damage | 2 | 1 | **160%** to one enemy, then **jumps** to a second for **80%**. +1 Charge on each |
| **8** | **Lightning Bolt** | Damage | 3 | 3 | **320%** to one enemy, **consuming all its Charge: +15% per Charge** (up to 395% at 5) *(band Lv 6–15, sim 16 November 2026)*: Sparks keep a duel target at 5 Charge, so it was 450% for 3 AP nearly every time. **30%** Paralyze |
| **11** | **Thunder Step** | Movement | 1 | 3 | Until your next turn: **+30% dodge**, and **you act first** in the next round, ahead of initiative |
| **21** | **Lightning Barrier** | Defense | 2 | 4 | **Restores 25%** of your max spell armour. Until your next turn, an enemy that hits you takes **60%** and has a **15%** Paralyze chance, **once per enemy** *(band Lv 16–25, sim 16 November 2026)*: it struck back at every hit, so an enemy with many small hits (a Corpse cultivator and its puppets) fed it again and again |
| **31** | **Storm Ride** | Movement | 2 | 5 | You become lightning until your next turn: **you can't be targeted or hit**, by single or group attacks. It's no escape: fleeing works as it always does |
| **41** | **Heaven's Judgment** | Damage | 4 | 4 | **500%** to one enemy. If its spell armour was **already broken**, Paralyze is **certain** |
| **51** | **Tribulation Domain** | Utility | 3 | 6 | **At once, a bolt strikes every enemy for 120%** (+1 Charge) *(sim, 16 November 2026)*. Then for **3 rounds** the field is yours: each enemy **gains 1 Charge at the start of its turn**, enemies' Charge **doesn't fade**, and your Paralyze chances are **+15%** |

## Every level

**N** = new battle skill · **U** = upgrade (named, changing what the skill does) · **R** = resistance · **P** = passive

### Realm 1: Qi Condensation (Lv 1–10)

| Lv | | Reward |
|---|---|---|
| 1 | N | **Spark** (damage) |
| 2 | R | Lightning resistance +5% (5%) |
| 3 | N | **Arc** (damage) |
| 4 | U | Spark · **Static Build-up**: its Paralyze chance rises **+5% per Charge** on the target (10% → up to 35%) |
| 5 | R | Paralyze resistance +5% (5%) |
| 6 | U | Arc · **Seeking Arc**: the jump puts **2 Charge** instead of 1 |
| 7 | R | Lightning resistance +5% (10%) |
| 8 | N | **Lightning Bolt** (damage) |
| 9 | U | Lightning Bolt · **Thunderclap**: if it consumes **3+ Charge**, the target's **spell armour doesn't regenerate** on its next turn |
| **10** | P | **Ionised** (title: Thunder Cultivator): each Charge on an enemy lowers its **Lightning resistance by 2%** (up to −10% at 5), **down to 0, never below** *(band Lv 6–15, sim 16 November 2026)*: it took a target with no resistance into a weakness, +10–15% damage on everyone. Earth resistance −5% (−5%) |

### Realm 2: Foundation Establishment (Lv 11–20)

| Lv | | Reward |
|---|---|---|
| 11 | N | **Thunder Step** (movement) |
| 12 | R | Paralyze resistance +5% (10%) |
| 13 | U | Spark · **Grounding Spark**: on an enemy with **3+ Charge**, Spark also **jumps** to another enemy for 50% |
| 14 | R | Lightning resistance +5% (15%) |
| 15 | U | Thunder Step · **Afterimage**: the first attack that **misses** you while it lasts puts **2 Charge** on the attacker |
| 16 | U | Arc · **Forked Arc**: if the first target has **2+ Charge**, Arc jumps to a **third** enemy too |
| 17 | R | Paralyze resistance +5% (15%) |
| 18 | U | Lightning Bolt · **Ground Strike**: each Charge it consumes **splashes 25%** onto another enemy (the most Charged first) |
| 19 | R | Lightning resistance +5% (20%) |
| **20** | P | **Conductive**: an enemy you **Paralyze** gains **1 Charge** *(band Lv 16–25, sim 16 November 2026)*. Earth resistance −5% (−10%) |

### Realm 3: Core Formation (Lv 21–30)

| Lv | | Reward |
|---|---|---|
| 21 | N | **Lightning Barrier** (defense) |
| 22 | R | Paralyze resistance +5% (20%) |
| 23 | U | Lightning Barrier · **Capacitor**: each enemy the barrier strikes back at gives you **1 stored Charge**; your next Lightning skill spends it for **+15% damage per stored Charge** (up to +75%) |
| 24 | R | Lightning resistance +5% (25%) |
| 25 | U | Spark · **Full Discharge**: on an enemy at **5 Charge**, Spark **discharges**: consumes all 5 for **200%** and a **certain Paralyze**, which counts as that turn's one Spark Paralyze on that enemy *(band Lv 16–25, sim 16 November 2026)*: at 250%, with Sparks refilling 5 Charge in about a turn, it landed a certain Paralyze every other turn |
| 26 | U | Arc · **Return Arc**: with no other enemy, the jump **comes back** to the first target for half (no longer wasted on a lone enemy) |
| 27 | R | Paralyze resistance +5% (25%) |
| 28 | U | Lightning Bolt · **Storm Call**: when it **Paralyzes**, its cooldown **resets** |
| 29 | R | Lightning resistance +5% (30%) |
| **30** | P | **Piercing Thunder**: your Lightning damage ignores **15%** of the target's Lightning resistance (stacks with Ionised; down to 0, never below). Earth resistance −5% (−15%) |

### Realm 4: Nascent Soul (Lv 31–40)

| Lv | | Reward |
|---|---|---|
| 31 | N | **Storm Ride** (movement) |
| 32 | R | Paralyze resistance +5% (30%) |
| 33 | U | Arc · **Chain Arc**: Arc keeps jumping, **up to 3 jumps**, **−20%** per jump after the first (the old Chain Lightning, now Arc's) |
| 34 | R | Lightning resistance +5% (35%) |
| 35 | U | Storm Ride · **Static Trail**: when you come back, **every enemy gains 1 Charge** |
| 36 | U | Thunder Step · **Flash Strike**: Thunder Step also casts a **Spark** at an enemy, at no AP cost |
| 37 | R | Paralyze resistance +5% (35%) |
| 38 | U | Lightning Bolt · **Thunderhead**: also strikes **every other Paralyzed enemy** for 50% |
| 39 | R | Lightning resistance +5% (40%) |
| **40** | P | **Storm Heart**: each time you Paralyze an enemy, restore **10%** of your max spell armour. Earth resistance −5% (−20%) |

### Realm 5: Soul Transformation (Lv 41–50)

| Lv | | Reward |
|---|---|---|
| 41 | N | **Heaven's Judgment** (damage) |
| 42 | R | Paralyze resistance +5% (**40%**, cap) |
| 43 | U | Heaven's Judgment · **Verdict**: consumes all the target's Charge for **+30% per Charge** (500% → up to 650%) |
| 44 | R | Lightning resistance +5% (**45%**, cap) |
| 45 | U | Arc · **Path of Least Resistance**: a jump to an enemy **holding Charge** loses only **10%** instead of 20% |
| 46 | U | Lightning Barrier · **Grounding Field**: while it lasts, **Paralyze can't land on you**, and each attacker gains **1 Charge** |
| 47 | U | Spark · **Static Rain**: Spark also puts **1 Charge on every other enemy** |
| 48 | U | Arc · **Arc Discharge**: each jump **strips 20%** of the jump target's max spell armour before it hits (sets up Heaven's Judgment) |
| 49 | U | Heaven's Judgment · **Echoing Heaven**: if it **kills**, the damage left over strikes another enemy |
| **50** | P | **Heaven's Wrath**: **+10% crit chance** against Paralyzed enemies. Earth resistance −5% (−25%) |

### Realm 6: Ascension (Lv 51–60)

| Lv | | Reward |
|---|---|---|
| 51 | N | **Tribulation Domain** (utility) |
| 52 | U | Tribulation Domain · **Eye of the Storm**: while it lasts, at the start of each of your turns a bolt strikes the **most Charged** enemy for **120%**; on an enemy at **5 Charge** it discharges (consumes all for **+100%**) |
| 53 | U | Thunder Step · **Riding the Bolt**: can be used **while Paralyzed**, and **ends** the Paralyze (the AP already lost stays lost) |
| 54 | U | Storm Ride · **Thunder Return**: you come back striking: **150%** to the most Charged enemy |
| 55 | U | Lightning Bolt · **Twin Bolts**: strikes **twice**; the second strike is **50%**, on the same target if it stands, else the most Charged enemy |
| 56 | U | Lightning Barrier · **Overcharge**: when it ends, any stored Charge you haven't spent **bursts** for **40% per Charge** onto the most Charged enemy |
| 57 | U | Arc · **Endless Chain**: when no new enemy is left to jump to, it may jump **back once** to one already hit |
| 58 | U | Heaven's Judgment · **Heavenly Decree**: it **can't be dodged** |
| 59 | U | Tribulation Domain · **Endless Tribulation**: lasts **3 → 4** rounds |
| **60** | P | **Thunder Sovereign** (title): all your Lightning damage **+15%**. Earth resistance −5% (**−30%**) |

## Against the budget (as learned)

| Skill | Kind | AP | One enemy | Several enemies | Notes |
|---|---|---|---|---|---|
| Spark | Damage | 1 | 100% | — | The filler; builds Charge |
| Arc | Damage | 2 | 160% | 240% (two); up to ~450% with Chain Arc | Under budget alone, over it on a group; builds Charge on all |
| Lightning Bolt | Damage | 3 | 320–395% | — | 320% cold; up to 395% on 5 Charge, paid for by the turns building it |
| Heaven's Judgment | Damage | 4 | 500% | — | Under the ~460–500% a 4 AP skill would get, for the certain Paralyze |
| Thunder Step | Movement | 1 | — | — | +30% dodge and the first move |
| Storm Ride | Movement | 2 | — | — | A whole enemy round of not being hit; the 5-turn cooldown pays for it |
| Lightning Barrier | Defense | 2 | 60% per attacker | — | 25% spell armour back, and strikes back once at each attacker |
| Tribulation Domain | Utility | 3 | 120% | 120% each, then 1 Charge an enemy a turn | Pays at once, then feeds every Charge payoff for 3 rounds |

The upgrades add few flat numbers. Their power is in **Charge**: how fast it builds (Seeking Arc, Static Rain, Static Trail, Conductive, the Domain), what it unlocks (Full Discharge, Verdict, Eye of the Storm), and how it lowers resistance (Ionised). The simulation has to measure the build-then-spend rhythm rather than single hits.

## How a Thunder cultivator fights

- **Build, then spend.** Spark and Arc put Charge on enemies; Lightning Bolt, and later Full Discharge and Verdict, spend it for big hits and certain Paralyze. Charge fades a point a turn, so the rhythm is two or three turns of building, then a spend. Tribulation Domain builds it for you.
- **Against a group:** Arc (Forked, then Chain Arc) spreads Charge over everyone, jumps chase the most Charged, and Ground Strike and Thunderhead splash the spend.
- **Against one strong enemy:** Return Arc keeps Arc useful alone; Arc Discharge strips spell armour, then Heaven's Judgment lands with Verdict on a target holding 5 Charge.
- **Out of reach:** Thunder Step dodges and takes the first move (and later breaks a Paralyze); Storm Ride skips a whole enemy round (time for armour to regenerate, or to wait out a big skill).
- **Weakness:** Earth cultivators hit it harder at every realm (−30% Earth resistance by Lv 60). Everything it deals hits spell armour and is cut by Lightning resistance; Ionised and Piercing Thunder take back up to 30% of it.

## Reactions

Thunder **triggers** reactions; it sets up none of its own (Charge is its mechanic, not an element status). The rules are in `../05-combat.md` (Element reactions).

| Reaction | When | Effect |
|---|---|---|
| **Shock** | A Lightning hit on a **Wet** enemy (Water) | **Certain** Paralyze; Wet ends |
| **Overload** | A Lightning hit on a **Burning** enemy (Fire) | **50%** Lightning damage to every enemy; Burn ends |

So Thunder is worth most beside Water or Fire, in a party or as a second art. Arc's jumps go to the most Charged enemy, not the Wet one, so setting up a Shock is the player's choice of target.

## Open questions

- **Charge in the fight screen:** each enemy shows its Charge (0–5) with its statuses; the player shows stored Charge.
- **Paralyze at −2 AP** is half a turn, and several upgrades make it certain; the simulation should check how often a Thunder build keeps an enemy locked.