# Thunder Arts (Lightning): Draft v0.2

Qi side, element art, element **Lightning**. Attack: **spell** (Essence + focus); every hit deals **Lightning damage**, so it hits **spell armour** and is lowered by **Lightning resistance** (`../02-stats.md`, Damage types and resistances). Role: **chains between enemies, Paralyze, and a finisher** that rewards breaking a target's spell armour first. All numbers are placeholders for the simulation.

v0.2: rebuilt on the v0.5 stats: 4 AP a turn, no Qi costs, skill damage a % of attack. **Every level gives something.** Eight of them are **new battle skills**: three in realm 1 (Lv 1, 3, 8) and one in each realm after (Lv 11, 21, 31, 41, 51), the pattern every art follows. The other levels **upgrade** those skills or give **resistances** and **passives**; each realm's peak (Lv 10, 20 … 60) gives a passive. v0.1 is in git history; the grid prototype's version is in `../prototype/lightning.md`.

## Rules the skills use

- **Damage budget** (`../02-stats.md`, AP and skill damage): a single-target skill is about **100% per 1 AP, 220% per 2 AP, 350% per 3 AP**. A chain or a hit on several enemies spends more in total; it pays for that by being weaker on a lone target.
- **Paralyze:** the target **loses 2 AP on its next turn** (of 4). A fighter loses at most 2 AP to Paralyze a turn, however many land. Lowered by Paralyze resistance.
- **A jump** goes to another enemy at random, never back to one already hit by the same cast, and never to an ally.
- **Armour broken:** a target whose **spell armour is at 0** when a hit lands.

## Resistances it gives

| | Levels | Total |
|---|---|---|
| **Lightning resistance** +5% | 2, 7, 14, 19, 24, 29, 34, 39, 44 | **45%** (the art's cap) |
| **Paralyze resistance** +5% | 5, 12, 17, 22, 27, 32, 37, 42 | **40%** (the art's cap) |
| **Earth resistance** −5% (its weakness) | 10, 20, 30, 40, 50, 60 | **−30%** |

A Thunder cultivator stands up to other Thunder cultivators and to Paralyze, but never becomes immune (no resistance passes 75% from all sources). The deeper the art, the more **Earth** hurts: Earth grounds lightning, and at Lv 60 its damage lands **×1.3**, the old counter's weight (`../05-combat.md`, Elements).

## The battle skills

| Lv | Skill | AP | Cooldown | As learned |
|---|---|---|---|---|
| **1** | **Spark** | 1 | — | **100%** to one enemy. **10%** Paralyze |
| **3** | **Arc** | 2 | 1 | **160%** to one enemy, then **jumps** to a second for **80%** |
| **8** | **Lightning Bolt** | 3 | 3 | **350%** to one enemy. **30%** Paralyze |
| **11** | **Thunder Step** | 1 | 3 | Until your next turn: **+30% dodge**, and **you act first** in the next round, ahead of initiative |
| **21** | **Chain Lightning** | 3 | 2 | **150%** to one enemy, then **jumps up to 3 times**, **−20% per jump** (150 → 120 → 96 → 77%). Each hit **10%** Paralyze |
| **31** | **Lightning Barrier** | 2 | 4 | **Restores 40%** of your max spell armour. Until your next turn, an enemy that hits you takes **60%** and has a **25%** Paralyze chance |
| **41** | **Heaven's Judgment** | 4 | 4 | **500%** to one enemy. If its spell armour was **already broken**, Paralyze is **certain** |
| **51** | **Tribulation Storm** | 4 | 6 | For your **next 3 turns**, at the start of each, **3 bolts** strike random enemies for **120%** each, **20%** Paralyze each |

## Every level

**N** = new battle skill · **U** = upgrade · **R** = resistance · **P** = passive

### Realm 1: Qi Condensation (Lv 1–10)

| Lv | | Reward |
|---|---|---|
| 1 | N | **Spark** |
| 2 | R | Lightning resistance +5% (5%) |
| 3 | N | **Arc** |
| 4 | U | Spark: 100% → **115%** |
| 5 | R | Paralyze resistance +5% (5%) |
| 6 | U | Arc: the jump 80% → **100%** |
| 7 | R | Lightning resistance +5% (10%) |
| 8 | N | **Lightning Bolt** |
| 9 | U | Lightning Bolt: Paralyze 30% → **40%** |
| **10** | P | **Static Charge** (title: Thunder Cultivator): your Lightning hits on a **Paralyzed** enemy deal **+15%**. Earth resistance −5% (−5%) |

### Realm 2: Foundation Establishment (Lv 11–20)

| Lv | | Reward |
|---|---|---|
| 11 | N | **Thunder Step** |
| 12 | R | Paralyze resistance +5% (10%) |
| 13 | U | Spark: Paralyze 10% → **15%** |
| 14 | R | Lightning resistance +5% (15%) |
| 15 | U | Thunder Step: dodge +30% → **+40%** |
| 16 | U | Arc: 160% → **180%** |
| 17 | R | Paralyze resistance +5% (15%) |
| 18 | U | Lightning Bolt: 350% → **380%** |
| 19 | R | Lightning resistance +5% (20%) |
| **20** | P | **Conductive**: every Paralyze chance from your skills **+5%**. Earth resistance −5% (−10%) |

### Realm 3: Core Formation (Lv 21–30)

| Lv | | Reward |
|---|---|---|
| 21 | N | **Chain Lightning** |
| 22 | R | Paralyze resistance +5% (20%) |
| 23 | U | Chain Lightning: −20% → **−15%** per jump |
| 24 | R | Lightning resistance +5% (25%) |
| 25 | U | Spark: 115% → **130%** |
| 26 | U | Arc: **jumps twice**, the second at half the first |
| 27 | R | Paralyze resistance +5% (25%) |
| 28 | U | Lightning Bolt: cooldown 3 → **2** |
| 29 | R | Lightning resistance +5% (30%) |
| **30** | P | **Piercing Thunder**: your Lightning damage ignores **15%** of the target's Lightning resistance. Earth resistance −5% (−15%) |

### Realm 4: Nascent Soul (Lv 31–40)

| Lv | | Reward |
|---|---|---|
| 31 | N | **Lightning Barrier** |
| 32 | R | Paralyze resistance +5% (30%) |
| 33 | U | Chain Lightning: up to **4** jumps |
| 34 | R | Lightning resistance +5% (35%) |
| 35 | U | Lightning Barrier: restores 40% → **55%** |
| 36 | U | Thunder Step: cooldown 3 → **2** |
| 37 | R | Paralyze resistance +5% (35%) |
| 38 | U | Lightning Bolt: 380% → **420%** |
| 39 | R | Lightning resistance +5% (40%) |
| **40** | P | **Storm Heart**: each time you Paralyze an enemy, restore **10%** of your max spell armour. Earth resistance −5% (−20%) |

### Realm 5: Soul Transformation (Lv 41–50)

| Lv | | Reward |
|---|---|---|
| 41 | N | **Heaven's Judgment** |
| 42 | R | Paralyze resistance +5% (**40%**, cap) |
| 43 | U | Heaven's Judgment: 500% → **560%** |
| 44 | R | Lightning resistance +5% (**45%**, cap) |
| 45 | U | Chain Lightning: Paralyze per hit 10% → **15%** |
| 46 | U | Lightning Barrier: the strike back 60% → **80%** |
| 47 | U | Spark: 130% → **150%** |
| 48 | U | Arc: 180% → **200%** |
| 49 | U | Heaven's Judgment: cooldown 4 → **3** |
| **50** | P | **Heaven's Wrath**: **+10% crit chance** against Paralyzed enemies. Earth resistance −5% (−25%) |

### Realm 6: Ascension (Lv 51–60)

| Lv | | Reward |
|---|---|---|
| 51 | N | **Tribulation Storm** |
| 52 | U | Tribulation Storm: bolts 120% → **140%** |
| 53 | U | Thunder Step: dodge +40% → **+50%** |
| 54 | U | Chain Lightning: 150% → **180%** on the first hit |
| 55 | U | Lightning Bolt: 420% → **460%** |
| 56 | U | Tribulation Storm: 3 → **4** bolts a turn |
| 57 | U | Lightning Barrier: cooldown 4 → **3** |
| 58 | U | Heaven's Judgment: 560% → **620%** |
| 59 | U | Tribulation Storm: cooldown 6 → **5** |
| **60** | P | **Thunder Sovereign** (title): all your Lightning damage **+15%**. Earth resistance −5% (**−30%**) |

## Against the budget (as learned)

| Skill | AP | One enemy | Several enemies | Notes |
|---|---|---|---|---|
| Spark | 1 | 100% | — | The filler; its Paralyze is the small edge |
| Arc | 2 | 160% | 240% (two) | Under budget alone, over it with two |
| Lightning Bolt | 3 | 350% | — | On budget, plus 30% Paralyze |
| Thunder Step | 1 | — | — | No damage: dodge and the first move |
| Chain Lightning | 3 | 150% | up to 443% (four) | The group answer; weak on a lone boss |
| Lightning Barrier | 2 | 60% per hit taken | — | Defense that strikes back |
| Heaven's Judgment | 4 | 500% | — | Under the ~460–500% a 4 AP skill would get, for the certain Paralyze |
| Tribulation Storm | 4 | 360% a turn, 3 turns | spread over the group | ~1,080% over 3 turns for 4 AP; the 6-turn cooldown pays for it |

Upgrades raise skills about 30–60% over a life, on top of the attack that grows with the layers; the simulation decides whether that's too much.

## How a Thunder cultivator fights

- **Against a group:** Arc and Chain Lightning spread damage and Paralyze chances over everyone; Tribulation Storm keeps it going for three turns while your AP goes elsewhere.
- **Against one strong enemy:** Spark and Lightning Bolt strip its spell armour; once it's at 0, Heaven's Judgment lands for 500% and takes half its next turn.
- **Tempo:** Thunder Step dodges a big hit and takes the first move of the next round.
- **Weakness:** Earth cultivators hit it harder at every realm (−30% Earth resistance by Lv 60). And everything it deals hits spell armour and is cut by Lightning resistance. A robed enemy, or another Thunder cultivator, soaks a lot; Piercing Thunder (Lv 30) takes back some of it.

## Open questions

- **Element reactions** (Water's Wet with Lightning, in the grid prototype) aren't in the main game yet.
- **Paralyze at −2 AP** is half a turn; the simulation should check how often a Thunder build keeps an enemy locked.
