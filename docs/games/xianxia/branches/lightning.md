# Thunder Arts (Lightning): Draft v0.3

Qi side, element art, element **Lightning**. Attack: **spell** (Essence + focus); every hit deals **Lightning damage**, so it hits **spell armour** and is lowered by **Lightning resistance** (`../02-stats.md`, Damage types and resistances). Role: **build Charge on enemies, then spend it**: chains, Paralyze, and finishers that grow with the Charge they consume. All numbers are placeholders for the simulation.

v0.3: the upgrades are built around Thunder's own mechanic, **Charge**, so they change what a skill does rather than add a generic +X% another art could share. v0.2 (the same skills, upgrades that were mostly number bumps) and v0.1 are in git history; the grid prototype's version is in `../prototype/lightning.md`.

**Every level gives something.** Eight levels give a **new battle skill**: three in realm 1 (Lv 1, 3, 8) and one in each realm after (Lv 11, 21, 31, 41, 51), the pattern every art follows. The others **upgrade** a skill, give a **resistance**, or (at each realm's peak, Lv 10, 20 … 60) a **passive**.

## The rule every art follows: its own mechanic

Each art has **one mechanic no other art has**, and most of its upgrades are about that mechanic: building it, reading it, spending it. Two arts may both deal damage or both Paralyze, but never through the same upgrade. Thunder's is **Charge**; a later Fire art would have its own (heat that builds into Burn, say), Spear its own (reach, momentum).

## Charge

- **Your Lightning hits put 1 Charge on the enemy hit** (some skills more). An enemy holds **at most 5**.
- **An enemy loses 1 Charge at the end of each of its turns**, so it has to be kept up.
- **Charge does nothing on its own.** Skills and upgrades read it (jumps go to the most Charged), and **spend** it: consuming Charge for damage, a certain Paralyze, or a discharge.
- **Stored Charge** (Lightning Barrier, from Lv 35) is Charge on **you**, kept for your next Lightning skill. It doesn't decay; it's spent when used, at most 5.

## Other rules the skills use

- **Damage budget** (`../02-stats.md`, AP and skill damage): a single-target skill is about **100% per 1 AP, 220% per 2 AP, 350% per 3 AP**. A chain or a hit on several enemies spends more in total; it pays for that by being weaker on a lone target. Damage for consuming Charge is paid for by the turns spent building it.
- **Paralyze:** the target **loses 2 AP on its next turn** (of 4). A fighter loses at most 2 AP to Paralyze a turn, however many land. Lowered by Paralyze resistance.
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

| Lv | Skill | AP | Cooldown | Effect |
|---|---|---|---|---|
| **1** | **Spark** | 1 | — | **100%** to one enemy. **10%** Paralyze. +1 Charge |
| **3** | **Arc** | 2 | 1 | **160%** to one enemy, then **jumps** to a second for **80%**. +1 Charge on each |
| **8** | **Lightning Bolt** | 3 | 3 | **350%** to one enemy, **consuming all its Charge: +20% per Charge** (up to 450% at 5). **30%** Paralyze |
| **11** | **Thunder Step** | 1 | 3 | Until your next turn: **+30% dodge**, and **you act first** in the next round, ahead of initiative |
| **21** | **Chain Lightning** | 3 | 2 | **150%** to one enemy, then **jumps up to 3 times**, **−20% per jump** (150 → 120 → 96 → 77%). Each hit **10%** Paralyze and +1 Charge |
| **31** | **Lightning Barrier** | 2 | 4 | **Restores 40%** of your max spell armour. Until your next turn, an enemy that hits you takes **60%** and has a **25%** Paralyze chance |
| **41** | **Heaven's Judgment** | 4 | 4 | **500%** to one enemy. If its spell armour was **already broken**, Paralyze is **certain** |
| **51** | **Tribulation Storm** | 4 | 6 | For your **next 3 turns**, at the start of each, **3 bolts** strike enemies for **120%** each, **20%** Paralyze and +1 Charge each |

## Every level

**N** = new battle skill · **U** = upgrade (named, changing what the skill does) · **R** = resistance · **P** = passive

### Realm 1: Qi Condensation (Lv 1–10)

| Lv | | Reward |
|---|---|---|
| 1 | N | **Spark** |
| 2 | R | Lightning resistance +5% (5%) |
| 3 | N | **Arc** |
| 4 | U | Spark · **Static Build-up**: its Paralyze chance rises **+5% per Charge** on the target (10% → up to 35%) |
| 5 | R | Paralyze resistance +5% (5%) |
| 6 | U | Arc · **Seeking Arc**: the jump puts **2 Charge** instead of 1 |
| 7 | R | Lightning resistance +5% (10%) |
| 8 | N | **Lightning Bolt** |
| 9 | U | Lightning Bolt · **Thunderclap**: if it consumes **3+ Charge**, the target's **spell armour doesn't regenerate** on its next turn |
| **10** | P | **Ionised** (title: Thunder Cultivator): each Charge on an enemy lowers its **Lightning resistance by 3%** (up to −15% at 5). Earth resistance −5% (−5%) |

### Realm 2: Foundation Establishment (Lv 11–20)

| Lv | | Reward |
|---|---|---|
| 11 | N | **Thunder Step** |
| 12 | R | Paralyze resistance +5% (10%) |
| 13 | U | Spark · **Grounding Spark**: on an enemy with **3+ Charge**, Spark also **jumps** to another enemy for 50% |
| 14 | R | Lightning resistance +5% (15%) |
| 15 | U | Thunder Step · **Afterimage**: the first attack that **misses** you while it lasts puts **2 Charge** on the attacker |
| 16 | U | Arc · **Forked Arc**: if the first target has **2+ Charge**, Arc jumps to a **third** enemy too |
| 17 | R | Paralyze resistance +5% (15%) |
| 18 | U | Lightning Bolt · **Ground Strike**: each Charge it consumes **splashes 25%** onto another enemy (the most Charged first) |
| 19 | R | Lightning resistance +5% (20%) |
| **20** | P | **Conductive**: an enemy you **Paralyze** gains **2 Charge**. Earth resistance −5% (−10%) |

### Realm 3: Core Formation (Lv 21–30)

| Lv | | Reward |
|---|---|---|
| 21 | N | **Chain Lightning** |
| 22 | R | Paralyze resistance +5% (20%) |
| 23 | U | Chain Lightning · **Path of Least Resistance**: a jump to an enemy **holding Charge** loses only **10%** instead of 20% |
| 24 | R | Lightning resistance +5% (25%) |
| 25 | U | Spark · **Overload**: on an enemy at **5 Charge**, Spark **discharges**: consumes all 5 for **250%** and a **certain Paralyze** |
| 26 | U | Arc · **Return Arc**: with no second enemy, the jump **comes back** to the first target for half (no longer wasted on a lone enemy) |
| 27 | R | Paralyze resistance +5% (25%) |
| 28 | U | Lightning Bolt · **Storm Call**: when it **Paralyzes**, its cooldown **resets** |
| 29 | R | Lightning resistance +5% (30%) |
| **30** | P | **Piercing Thunder**: your Lightning damage ignores **15%** of the target's Lightning resistance (stacks with Ionised). Earth resistance −5% (−15%) |

### Realm 4: Nascent Soul (Lv 31–40)

| Lv | | Reward |
|---|---|---|
| 31 | N | **Lightning Barrier** |
| 32 | R | Paralyze resistance +5% (30%) |
| 33 | U | Chain Lightning · **Lingering Current**: enemies it hits **don't lose Charge** at the end of their next turn |
| 34 | R | Lightning resistance +5% (35%) |
| 35 | U | Lightning Barrier · **Capacitor**: each hit the barrier takes gives you **1 stored Charge**; your next Lightning skill spends it for **+15% damage per stored Charge** (up to +75%) |
| 36 | U | Thunder Step · **Flash Strike**: Thunder Step also casts a **Spark** at an enemy, at no AP cost |
| 37 | R | Paralyze resistance +5% (35%) |
| 38 | U | Lightning Bolt · **Thunderhead**: also strikes **every other Paralyzed enemy** for 50% |
| 39 | R | Lightning resistance +5% (40%) |
| **40** | P | **Storm Heart**: each time you Paralyze an enemy, restore **10%** of your max spell armour. Earth resistance −5% (−20%) |

### Realm 5: Soul Transformation (Lv 41–50)

| Lv | | Reward |
|---|---|---|
| 41 | N | **Heaven's Judgment** |
| 42 | R | Paralyze resistance +5% (**40%**, cap) |
| 43 | U | Heaven's Judgment · **Verdict**: consumes all the target's Charge for **+30% per Charge** (500% → up to 650%) |
| 44 | R | Lightning resistance +5% (**45%**, cap) |
| 45 | U | Chain Lightning · **Storm Web**: each enemy it **Paralyzes** gives it **1 extra jump** |
| 46 | U | Lightning Barrier · **Grounding Field**: while it lasts, **Paralyze can't land on you**, and each attacker gains **1 Charge** |
| 47 | U | Spark · **Static Rain**: Spark also puts **1 Charge on every other enemy** |
| 48 | U | Arc · **Arc Discharge**: each jump **strips 20%** of the jump target's max spell armour before it hits (sets up Heaven's Judgment) |
| 49 | U | Heaven's Judgment · **Echoing Heaven**: if it **kills**, the damage left over strikes another enemy |
| **50** | P | **Heaven's Wrath**: **+10% crit chance** against Paralyzed enemies. Earth resistance −5% (−25%) |

### Realm 6: Ascension (Lv 51–60)

| Lv | | Reward |
|---|---|---|
| 51 | N | **Tribulation Storm** |
| 52 | U | Tribulation Storm · **Eye of the Storm**: its bolts strike the **most Charged** enemies first, and a bolt on an enemy at **5 Charge** discharges it (consumes all for **+100%** on that bolt) |
| 53 | U | Thunder Step · **Riding the Bolt**: can be used **while Paralyzed**, and **ends** the Paralyze (the AP already lost stays lost) |
| 54 | U | Chain Lightning · **Endless Chain**: when no new enemy is left to jump to, it may jump **back once** to one already hit |
| 55 | U | Lightning Bolt · **Twin Bolts**: strikes **twice**; the second strike is **50%**, on the same target if it stands, else the most Charged enemy |
| 56 | U | Tribulation Storm · **Gathering Storm**: each enemy the storm **Paralyzes** adds **1 bolt** to its next turn (up to +3) |
| 57 | U | Lightning Barrier · **Overcharge**: when it ends, any stored Charge you haven't spent **bursts** for **40% per Charge** onto the most Charged enemy |
| 58 | U | Heaven's Judgment · **Heavenly Decree**: it **can't be dodged** |
| 59 | U | Tribulation Storm · **Endless Tribulation**: lasts **3 → 4** turns |
| **60** | P | **Thunder Sovereign** (title): all your Lightning damage **+15%**. Earth resistance −5% (**−30%**) |

## Against the budget (as learned)

| Skill | AP | One enemy | Several enemies | Notes |
|---|---|---|---|---|
| Spark | 1 | 100% | — | The filler; builds Charge |
| Arc | 2 | 160% | 240% (two) | Under budget alone, over it with two; builds Charge on both |
| Lightning Bolt | 3 | 350–450% | — | 350% cold; up to 450% on 5 Charge, paid for by the turns building it |
| Thunder Step | 1 | — | — | No damage: dodge and the first move |
| Chain Lightning | 3 | 150% | up to 443% (four) | The group answer; weak on a lone boss |
| Lightning Barrier | 2 | 60% per hit taken | — | Defense that strikes back |
| Heaven's Judgment | 4 | 500% | — | Under the ~460–500% a 4 AP skill would get, for the certain Paralyze |
| Tribulation Storm | 4 | 360% a turn, 3 turns | spread over the group | ~1,080% over 3 turns for 4 AP; the 6-turn cooldown pays for it |

The upgrades add few flat numbers. Their power is in **Charge**: how fast it builds (Seeking Arc, Static Rain, Conductive), what it unlocks (Overload, Verdict, Eye of the Storm), and how it lowers resistance (Ionised). The simulation has to measure the build-then-spend rhythm rather than single hits.

## How a Thunder cultivator fights

- **Build, then spend.** Spark and Arc put Charge on enemies; Lightning Bolt, and later Overload and Verdict, spend it for big hits and certain Paralyze. Charge fades a point a turn, so the rhythm is two or three turns of building, then a spend.
- **Against a group:** Arc and Chain Lightning spread Charge over everyone, jumps chase the most Charged, and Tribulation Storm keeps striking for three turns while your AP goes elsewhere.
- **Against one strong enemy:** Return Arc keeps Arc useful alone; Arc Discharge strips spell armour, then Heaven's Judgment lands with Verdict on a target holding 5 Charge.
- **Tempo:** Thunder Step dodges a big hit, takes the first move, and (later) breaks a Paralyze on you.
- **Weakness:** Earth cultivators hit it harder at every realm (−30% Earth resistance by Lv 60). Everything it deals hits spell armour and is cut by Lightning resistance; Ionised and Piercing Thunder take back up to 30% of it.

## Open questions

- **Charge in the fight screen:** each enemy shows its Charge (0–5); the player shows stored Charge.
- **Element reactions** (Water's Wet with Lightning, in the grid prototype) aren't in the main game yet.
- **Paralyze at −2 AP** is half a turn, and several upgrades make it certain; the simulation should check how often a Thunder build keeps an enemy locked.
