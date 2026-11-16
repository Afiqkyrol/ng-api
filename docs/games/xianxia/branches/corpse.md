# Corpse Arts: Draft v0.1

> **Baseline art** (decided 17 November 2026): Thunder, Spear and Corpse are the balance baseline. New arts are tuned against them; tuning a new art never changes this one (`../01-paths-and-branches.md`, Balance baseline).

Qi side, a demonic art (no spirit root needed). Attack: **spell** (Essence + focus) for everything it does, but in **two damage types**: your own skills deal **Poison damage** (corpse poison: it hits **spell armour** and is lowered by **Poison resistance**), and your **puppets** strike with **physical damage** (it hits **physical armour**). So a Corpse cultivator presses both armours at once. Role: **raise the dead and spend them**: corpse puppets that guard and fight for you, corpses that explode, and corpses you devour for the one thing nothing else gives back, **HP**. All numbers are placeholders for the simulation.

Designed new, on the v0.5 stats (`../02-stats.md`) and the rules every art follows (`lightning.md`, The rules every art follows): eight battle skills at Lv 1, 3, 8, 11, 21, 31, 41, 51 (**4 damage, 2 defense or utility, 2 movement or utility**), every other level an upgrade, a resistance or a passive, and a mechanic of its own: **Corpses**.

## Corpses

Thunder's Charge sits on enemies, Spear's Momentum on you. Corpse's mechanic sits on **the field**: the dead.

- **A corpse** is left on the field each time a fighter falls: an enemy, an ally, a companion. (A destroyed **puppet** leaves nothing: it was a corpse already.)
- **Your coffin** holds the corpses you carry, filled **from kills in the world** (below), not by itself. In a fight, skills can spend a corpse **from the coffin** as if it lay on the field. A corpse spent is gone for good; the ones you don't spend stay in the coffin.
- **At most 5 corpses** lie on the field at once (Lord of Graves: 8); the coffin's are counted apart. Neither kind decays.
- **Corpses do nothing on their own.** Skills **spend** them: raise one as a puppet, blow one up, devour one, drown the field in all of them.
- Corpses are shared: an enemy Corpse cultivator spends the same ones. The fight screen shows the count.

### Filling the coffin

- **After a fight you win**, each enemy that fell and has a body (people and beasts, not spirits, summons or puppets) leaves a corpse you may put in your coffin, if there's room. It costs nothing but the space. Corpses left on the field at the end of a fight can be taken the same way.
- **The coffin's size is capped by your realm** (the higher of your two roots):

| Realm | Coffin holds |
|---|---|
| 1 | 1 |
| 2 | 1 |
| 3 | 2 |
| 4 | 2 |
| 5 | 3 |
| 6 | 3 |

  Coffin Bearer (Lv 10) adds 1. (Was 2 / 3 / 4 / 5 / 6 / 8, +2: with a full coffin Corpse won 92–97% at Lv 45–60 *(sim, 16 November 2026)*. Realm 6 was 4 and Lord of Graves added 1 more *(band Lv 46–55, sim 16 November 2026)*: each step took Corpse from about 80% to over 90% at Lv 50–55, through more half-HP puppets from Grasping Dead.)
- So a Corpse cultivator who hunts goes into the next fight stocked, and one who has spent everything goes in with little until the dead come to him. A duel against a single strong enemy is where a full coffin matters most.
- **Refined corpses** (Coffin Bearer, Lv 10): the corpse of an **elite or a boss** is kept as a refined corpse; a puppet raised from it has **+50% HP**.

### Puppets

- **Raise Puppet** turns a corpse into a **puppet**: a fighter on your side with **30% of your max HP** *(band Lv 1–5, sim 16 November 2026)*, **no armour**, and your crit chance.
- At the **end of each of your turns**, each puppet strikes **the last enemy you hit** (or a random one) for **60% of your spell attack**, as **physical damage**.
- Enemies can attack puppets. A side loses when everyone on it **who isn't a summon** is down, so puppets can't win a fight alone (`../05-combat.md`).
- You hold **1 puppet** at a time (Twin Puppets: 2, Legion: 3).

## Statuses it uses

| Status | What it does (placeholder) |
|---|---|
| **Corpse Poison** | For **2 turns**, at the start of its turn the target takes **20% of your attack** as **Poison damage** (to spell armour, then HP). Lowered by Poison resistance. Doesn't stack (Ten Thousand Poisons: up to 3) |

## Resistances it gives

| | Levels | Total |
|---|---|---|
| **Poison resistance** +5% | 2, 7, 14, 19, 24, 29, 34, 39, 44 | **45%** (the art's cap): a body steeped in corpse poison |
| **Fear resistance** +5% | 5, 12, 17, 22, 27, 32, 37, 42 | **40%** (the art's cap): one who lives among the dead |
| **Light resistance** −5% (its weakness) | 10, 20, 30, 40, 50, 60 | **−30%** |

Light burns the dead and those who traffic with them: at Lv 60 Light damage lands **×1.3**.

## The battle skills (as learned)

| Lv | Skill | Kind | AP | Cooldown | Effect |
|---|---|---|---|---|---|
| **1** | **Corpse Poison Palm** | Damage | 1 | — | **90%** Poison to one enemy, and **Corpse Poison** *(band Lv 1–5, sim 16 November 2026)* |
| **3** | **Raise Puppet** | Defense | 2 | 2 | **Spends 1 corpse:** it rises as your **puppet** (30% of your max HP; strikes for 60% physical at the end of each of your turns) |
| **8** | **Corpse Explosion** | Damage | 2 | 2 | **Spends 1 corpse:** it bursts for **180%** Poison to **every enemy** |
| **11** | **Puppet Swap** | Movement | 1 | 3 | Needs a puppet. You and your puppet trade places: until your next turn, **every single-target attack aimed at you hits your puppet instead**, and **you act first** in the next round |
| **21** | **Puppet Rend** | Damage | 2 | 1 | **Every puppet** strikes one enemy at once for **130%** physical (one puppet 130%, three 390%). **With no puppet, your own hand rends for 160%** Poison *(sim, 16 November 2026)*, so the art isn't empty when there are no dead |
| **31** | **Devour Corpse** | Defense | 2 | 4 | **Spends 1 corpse:** restore **20% of your max HP** and end **one harmful status** on you |
| **41** | **Corpse Sea** | Damage | 4 | 5 | **Spends every corpse on the field** (up to 5; **not the coffin's** *(sim, 16 November 2026)*: emptying a full coffin into it was ~870% in one hit): **150%** Poison to **every enemy**, **+60% per corpse** spent, and Corpse Poison on each |
| **51** | **Body Transfer** | Movement | 2 | 6 | Needs a puppet. Your soul moves into it: your HP becomes **the higher of yours and the puppet's**, the puppet is gone, and **your old body is left as a corpse** |

## Every level

**N** = new battle skill · **U** = upgrade (named, changing what the skill does) · **R** = resistance · **P** = passive

### Realm 1: Qi Condensation (Lv 1–10)

| Lv | | Reward |
|---|---|---|
| 1 | N | **Corpse Poison Palm** (damage) |
| 2 | R | Poison resistance +5% (5%) |
| 3 | N | **Raise Puppet** (defense) |
| 4 | U | Corpse Poison Palm · **Grave Mark**: an enemy that falls **while carrying Corpse Poison** leaves **2 corpses** |
| 5 | R | Fear resistance +5% (5%) |
| 6 | U | Raise Puppet · **Fresh Corpse**: a puppet raised from a corpse **of this fight** (not from your coffin) has **+50% HP**, so the coffin can be saved for when the field is empty |
| 7 | R | Poison resistance +5% (10%) |
| 8 | N | **Corpse Explosion** (damage) |
| 9 | U | Corpse Explosion · **Plague Burst**: every enemy it hits gets **Corpse Poison** |
| **10** | P | **Coffin Bearer** (title: Corpse Refiner): your coffin holds **1 more** corpse *(band Lv 6–15, sim 16 November 2026)*: what Corpse gains at Lv 6–15 nearly all needs corpses, and with one in the coffin it won 33% at Lv 15. And the corpses of **elites and bosses** go into it as **refined corpses**: puppets raised from them have **+50% HP**. Light resistance −5% (−5%) |

### Realm 2: Foundation Establishment (Lv 11–20)

| Lv | | Reward |
|---|---|---|
| 11 | N | **Puppet Swap** (movement) |
| 12 | R | Fear resistance +5% (10%) |
| 13 | U | Corpse Poison Palm · **Seeping Poison**: Corpse Poison's damage **goes straight to HP**: armour doesn't stop it |
| 14 | R | Poison resistance +5% (15%) |
| 15 | U | Puppet Swap · **Corpse Shield**: an attack your puppet takes in your place deals **half** |
| 16 | U | Raise Puppet · **Twin Puppets**: you hold **2 puppets** |
| 17 | R | Fear resistance +5% (15%) |
| 18 | U | Corpse Explosion · **Chain of Corpses**: if the burst **kills**, the new corpse **bursts at once** for half, once a cast |
| 19 | R | Poison resistance +5% (20%) |
| **20** | P | **Death's Harvest**: each time a fighter falls (not a puppet), you restore **5% of your max HP**. Light resistance −5% (−10%) |

### Realm 3: Core Formation (Lv 21–30)

| Lv | | Reward |
|---|---|---|
| 21 | N | **Puppet Rend** (damage) |
| 22 | R | Fear resistance +5% (20%) |
| 23 | U | Puppet Rend · **Feeding Frenzy**: a puppet that strikes an enemy carrying **Corpse Poison** heals **20%** of its own HP |
| 24 | R | Poison resistance +5% (25%) |
| 25 | U | Corpse Poison Palm · **Grasping Dead**: the Palm can be laid on a **corpse** instead: it rises as a puppet at **half HP**, for 1 AP |
| 26 | U | Raise Puppet · **Hardened Flesh**: puppets get **physical and spell armour equal to 30% of yours** *(band Lv 26–35, sim 16 November 2026: with physical only, Thunder's chains went through the puppets and it won 84%)* |
| 27 | R | Fear resistance +5% (25%) |
| 28 | U | Corpse Explosion · **Bone Shrapnel**: **half** the burst is **physical** damage: it hits both armours |
| 29 | R | Poison resistance +5% (30%) |
| **30** | P | **Undying Host**: a puppet **strikes as it rises**, not only at the end of your turn. Light resistance −5% (−15%) |

### Realm 4: Nascent Soul (Lv 31–40)

| Lv | | Reward |
|---|---|---|
| 31 | N | **Devour Corpse** (defense) |
| 32 | R | Fear resistance +5% (30%) |
| 33 | U | Puppet Rend · **Pack Hunt**: each puppet striking the same enemy deals **+20% for every other puppet** striking it |
| 34 | R | Poison resistance +5% (35%) |
| 35 | U | Devour Corpse · **Borrowed Vigour**: devouring also gives **+20% spell attack for 2 turns** |
| 36 | U | Puppet Swap · **Rotting Embrace**: an enemy whose attack your puppet takes gets **Corpse Poison** |
| 37 | R | Fear resistance +5% (35%) |
| 38 | U | Raise Puppet · **Legion**: you hold **3 puppets** |
| 39 | R | Poison resistance +5% (40%) |
| **40** | P | **Corpse Qi Body**: while you have a puppet, **10% of the damage you take** goes to your puppets instead *(band Lv 36–45, sim 16 November 2026)*. Light resistance −5% (−20%) |

### Realm 5: Soul Transformation (Lv 41–50)

| Lv | | Reward |
|---|---|---|
| 41 | N | **Corpse Sea** (damage) |
| 42 | R | Fear resistance +5% (**40%**, cap) |
| 43 | U | Corpse Sea · **Ebb Tide**: the sea leaves **2 corpses** behind when it drains |
| 44 | R | Poison resistance +5% (**45%**, cap) |
| 45 | U | Corpse Explosion · **Puppet Bomb**: you may burst a **puppet** instead of a corpse: its **remaining HP** is added to the damage, split between the enemies |
| 46 | U | Devour Corpse · **Swallow Whole**: you may devour a **puppet**: you gain its **remaining HP** instead of 20% |
| 47 | U | Corpse Poison Palm · **Corpse Seed**: an enemy that falls **with Corpse Poison** rises **at once** as your puppet, if you have room |
| 48 | U | Puppet Rend · **Rending Claws**: puppet strikes cause **Bleed** |
| 49 | U | Corpse Sea · **Undertow**: every enemy it hits **loses 1 AP** on its next turn for each 2 corpses spent (at most 2) |
| **50** | P | **Lord of Graves**: the field holds **up to 8** corpses *(band Lv 46–55, sim 16 November 2026)*. Light resistance −5% (−25%) |

### Realm 6: Ascension (Lv 51–60)

| Lv | | Reward |
|---|---|---|
| 51 | N | **Body Transfer** (movement) |
| 52 | U | Body Transfer · **Many Bodies**: cooldown 6 → **4** |
| 53 | U | Puppet Swap · **Shed Skin**: your **harmful statuses move onto the puppet** too |
| 54 | U | Raise Puppet · **Refined Corpse**: puppets rise with **40%** of your max HP, not 30% *(band Lv 46–55, sim 16 November 2026)*: at 60%, a Puppet Bomb on one dealt about 60% of a peer's HP |
| 55 | U | Puppet Rend · **Final Command**: a puppet **under 25% HP** bursts after it strikes, as a Corpse Explosion that spends no corpse |
| 56 | U | Devour Corpse · **Endless Hunger**: cooldown 4 → **2** |
| 57 | U | Corpse Sea · **Abyssal Sea**: **+90% per corpse**, not +60% |
| 58 | U | Body Transfer · **Deathless Shell**: after the transfer, you **can't fall below 1 HP** until your next turn |
| 59 | U | Corpse Poison Palm · **Ten Thousand Poisons**: Corpse Poison **stacks up to 3** times |
| **60** | P | **Corpse Emperor** (title): all your Poison damage and your puppets' strikes **+15%**. Light resistance −5% (**−30%**) |

## Against the budget (as learned)

| Skill | Kind | AP | One enemy | Several enemies | Notes |
|---|---|---|---|---|---|
| Corpse Poison Palm | Damage | 1 | 100% + 40% poison over 2 turns | — | The opener; its poison goes on ticking |
| Corpse Explosion | Damage | 2 | 180% | 180% each | Far over budget on a group; it costs a corpse |
| Puppet Rend | Damage | 2 | 130% per puppet | — | Weak with one puppet, strong with three |
| Corpse Sea | Damage | 4 | 150–450% | the same to each | Up to 450% to every enemy with 5 corpses: it empties the field |
| Raise Puppet | Defense | 2 | 60% a turn, ongoing | — | A body that takes hits for 40% of your HP, and keeps striking |
| Devour Corpse | Defense | 2 | — | — | 20% HP back: the only HP it can get mid-fight |
| Puppet Swap | Movement | 1 | — | — | Your puppet takes a round of single-target hits, and you move first |
| Body Transfer | Movement | 2 | — | — | A fresh body when yours is failing; leaves a corpse to spend |

Corpses are what pays for its big numbers: Corpse Explosion and Corpse Sea are over budget only because each one empties something you had to earn.

## How a Corpse cultivator fights

- **Earn the dead, then spend them.** Your coffin brings what you collected from earlier kills (2 to 8 by realm); every enemy that falls in the fight (twice over with Grave Mark) gives you more. Each one is a choice: a puppet to guard you, a burst against the group, or HP back.
- **Against a group:** the best ground. Enemies fall and leave corpses; Corpse Explosion and Corpse Sea grow with every death, and Chain of Corpses turns one kill into the next.
- **Against one strong enemy:** the hard case: only your coffin's corpses are there. Raise them as puppets, Poison the enemy, and let Puppet Rend and the poison wear through both armours.
- **Staying alive:** puppets take the hits meant for you (Puppet Swap, Corpse Qi Body), Devour Corpse is HP back, and Body Transfer is a second body when the first is spent.
- **Weakness:** Light (−30% by Lv 60), and duels: with no deaths, its mechanic starves. And every corpse it spends is one an enemy Corpse cultivator can't, and the other way round.

## How it differs from Thunder and Spear

| | Thunder | Spear | Corpse |
|---|---|---|---|
| Its mechanic sits on | enemies (Charge) | you (Momentum) | the field (Corpses) |
| Builds by | hitting anyone | hitting one mark again | enemies dying |
| Damage meets | spell armour | physical armour, mostly pierced | both: Poison on spell armour, puppets on physical |
| Gets HP back | no | no | yes (Devour, Death's Harvest, Body Transfer) |
| Weakness | Earth | Stun | Light |

## Reactions

Corpse **sets up** one reaction (it triggers none): **Corpse Poison** is a status other arts can react with. The rules are in `../05-combat.md` (Element reactions).

| Reaction | When | Effect |
|---|---|---|
| **Toxic Smoke** (with Fire, planned) | A **Fire** hit on an enemy carrying **Corpse Poison** | The poison burns off into smoke: **60% of the Fire hit** as **Poison damage** to **every enemy**, and the smoke gives every enemy **−15% accuracy** for 1 turn. Corpse Poison ends on the target |

So Corpse Poison on one enemy becomes poison on all of them once a Fire cultivator (an ally, or your own second art) hits it. It's set up by one art and set off by the other, like Shock (Water's Wet, then Lightning). The numbers wait for the Fire art.

## Open questions

- **Puppets in the AI:** enemies have to weigh hitting puppets against hitting you; the old summoner rules (`../05-combat.md`, Encounters) may need redoing for puppets.
- **Raising allies' corpses** (a fallen companion) is grim but allowed; the narrator and NPCs who see it could react.
- **Poison as a damage type** is added to `../02-stats.md` beside the elements.
