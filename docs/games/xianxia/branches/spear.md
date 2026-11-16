# Spear Arts: Draft v0.2

> **Baseline art** (decided 17 November 2026): Thunder, Spear and Corpse are the balance baseline. New arts are tuned against them; tuning a new art never changes this one (`../01-paths-and-branches.md`, Balance baseline).

- **Stat split** in the live game (the pre-v0.5 engine, `branches.json`; the battle5 simulation uses its own builds): **2 Physique, 2 Agility**.

Body side, weapon art. Attack: **physical** (Strength + weapon); its hits deal **physical damage** and meet **physical armour**. Needs a **spear** in the weapon slot, which brings **75% piercing** at ×0.9 attack (`../09-items-and-equipment.md`, Piercing per weapon type): most of every thrust goes straight to HP. Role: **the duelist**: fix on one enemy, build **Momentum** against it, and spend it in a thrust that goes through anything; keep the others off with sweeps and a wall of spear points. All numbers are placeholders for the simulation.

v0.2: rebuilt on the v0.5 stats and the rules every art follows (`lightning.md`, The rules every art follows): eight battle skills at Lv 1, 3, 8, 11, 21, 31, 41, 51 (**4 damage, 2 defense or utility, 2 movement or utility**), every other level an upgrade, a resistance or a passive, and a mechanic of its own: **Momentum**. v0.1 (Qi costs, forks at Lv 20 and 40) is in git history; the grid prototype's version is in `../prototype/spear.md`.

## Momentum

Thunder's Charge sits on enemies; Spear's Momentum sits on **you**, and it's about **one enemy at a time**.

- **Your mark** is the enemy your last spear skill struck (for a skill that hits several, its main target).
- **+1 Momentum each time a spear skill hits your mark.** Striking a different enemy makes it your mark and **drops your Momentum to 1**. You hold **at most 5**.
- **−2 Momentum at the end of a turn in which you didn't hit your mark** (Unbroken Advance makes it −1).
- **You lose it all** if you're **Knocked down** or **Stunned**.
- **Momentum does nothing on its own.** Skills read it ("at 3+ Momentum …") and **spend** it (Dragon Piercer, Heaven-Splitting Spear).
- It shows on you like a status; the mark shows on the enemy.

## Statuses it uses

The game's status effects (`../05-combat.md`, Statuses; to be reworked for the v0.5 stats). They land by their chance and are lowered by the matching resistance.

| Status | What it does (placeholder) |
|---|---|
| **Knockdown** | The target **loses 1 AP** on its next turn and **can't dodge** until then |
| **Bleed** | For **3 turns**, at the start of its turn the target takes **20% of your attack** as physical damage **straight to HP** (armour doesn't stop it) |
| **Interrupt** | A **charged attack** being prepared is cancelled (the enemy's AP for it is lost) |

## Resistances it gives

| | Levels | Total |
|---|---|---|
| **Knockdown resistance** +5% | 4, 7, 14, 19, 24, 29, 34, 39 | **40%** (the art's cap): a planted stance |
| **Bleed resistance** +5% | 12, 17, 22, 27, 32, 37, 42, 44 | **40%** (the art's cap) |
| **Stun resistance** −5% (its weakness) | 10, 20, 30, 40, 50, 60 | **−30%** |

The weakness is a status, not an element: a spearman commits his whole body to the thrust, and a blow that rings his head stops it cold. Stunning him also takes all his Momentum.

## The battle skills (as learned)

| Lv | Skill | Kind | AP | Cooldown | Effect |
|---|---|---|---|---|---|
| **1** | **Thrust** | Damage | 1 | — | **100%** to one enemy. +1 Momentum on your mark |
| **3** | **Sweeping Spear** | Damage | 2 | 1 | **160%** to one enemy *(band Lv 1–5, sim 16 November 2026)* and **70%** to every other; **20%** Knockdown on each |
| **8** | **Spear Wall** | Defense | 2 | 3 | Until your next turn, each enemy that attacks you is **struck first for 80%**, before its attack lands; physical attacks on you deal **−25%** |
| **11** | **Spear Dash** | Movement | 1 | 3 | Rush your mark: **+2 Momentum** at once, and **you act first** in the next round, ahead of initiative |
| **21** | **Dragon Piercer** | Damage | 3 | 3 | **330%** to your mark, **consuming all Momentum: +25% per Momentum** (up to 455% at 5) |
| **31** | **Pole Vault** | Movement | 2 | 4 | Vault out of reach until your next turn: **physical attacks on you miss**. Spells still land |
| **41** | **Heaven-Splitting Spear** | Damage | 4 | 4 | **480%** to one enemy and **50%** to every other. At **3+ Momentum** it **can't be dodged** |
| **51** | **Spear Intent** | Utility | 3 | 6 | **At once, a thrust of intent strikes your mark for 200%** (+2 Momentum) *(sim, 16 November 2026)*. Then for **3 rounds**: every spear hit on your mark gives **+2 Momentum**, your Momentum **doesn't fall**, and **every spear hit interrupts** a charged attack |

## Every level

**N** = new battle skill · **U** = upgrade (named, changing what the skill does) · **R** = resistance · **P** = passive

### Realm 1: Skin Tempering (Lv 1–10)

| Lv | | Reward |
|---|---|---|
| 1 | N | **Thrust** (damage) |
| 2 | U | Thrust · **Driving Thrust**: at **3+ Momentum**, Thrust gives **+2** Momentum instead of 1 (moved from Lv 4 *(sim, 16 November 2026)*: Spear was the weakest art at Lv 5) |
| 3 | N | **Sweeping Spear** (damage) |
| 4 | R | Knockdown resistance +5% (5%) |
| 5 | U | **Momentum's Edge**: your spear hits on **your mark** deal **+5% per Momentum** (up to +25%) *(band Lv 1–5, sim 16 November 2026)*: before it, Momentum did nothing until Lv 13 and Spear won 22% at Lv 5 |
| 6 | U | Sweeping Spear · **Held Line**: the sweep **keeps your mark** (it strikes your mark first) and gives it +1 Momentum, so clearing the others costs you nothing |
| 7 | R | Knockdown resistance +5% (10%) |
| 8 | N | **Spear Wall** (defense) |
| 9 | U | Spear Wall · **Bristling Wall**: each strike the wall makes on **your mark** gives **+1 Momentum** |
| **10** | P | **Long Reach** (title: Spear Cultivator): **every spear hit interrupts** a charged attack. Stun resistance −5% (−5%) |

### Realm 2: Bone Forging (Lv 11–20)

| Lv | | Reward |
|---|---|---|
| 11 | N | **Spear Dash** (movement) |
| 12 | R | Bleed resistance +5% (5%) |
| 13 | U | Thrust · **Twin Thrust**: at **5 Momentum**, the **first Thrust each turn** strikes **twice**, the second strike at **60%** *(sim, 16 November 2026)*: every Thrust striking twice at full was 8 hits a turn |
| 14 | R | Knockdown resistance +5% (15%) |
| 15 | U | Spear Dash · **Running Start**: your first spear skill in the next round **can't be dodged** |
| 16 | U | Sweeping Spear · **Wide Arc**: Knockdown on enemies **other than your mark** 20% → **35%** (keeps them off you while you duel) |
| 17 | R | Bleed resistance +5% (10%) |
| 18 | U | Spear Wall · **Interception**: an attacker the wall strikes deals **−30%** with that attack (on top of −25% for physical) |
| 19 | R | Knockdown resistance +5% (20%) |
| **20** | P | **Unbroken Advance**: a turn without hitting your mark costs **1** Momentum, not 2. Stun resistance −5% (−10%) |

### Realm 3: Marrow Washing (Lv 21–30)

| Lv | | Reward |
|---|---|---|
| 21 | N | **Dragon Piercer** (damage) |
| 22 | R | Bleed resistance +5% (15%) |
| 23 | U | Dragon Piercer · **Dragon's Fang**: at **5 Momentum** it pierces **100%**: all of it goes to HP |
| 24 | R | Knockdown resistance +5% (25%) |
| 25 | U | Thrust · **Bleeding Point**: at **3+ Momentum**, Thrust causes **Bleed** |
| 26 | U | Spear Dash · **Line Breaker**: the dash strikes your mark for **80%**, and it **can't dodge** until its next turn |
| 27 | R | Bleed resistance +5% (20%) |
| 28 | U | Spear Wall · **Spear Forest**: the wall also covers your **allies**: enemies attacking them are struck first too |
| 29 | R | Knockdown resistance +5% (30%) |
| **30** | P | **Weak Point**: each Momentum gives **+2% crit chance** with spear skills (up to +10%) *(band Lv 26–35, sim 16 November 2026)*. Stun resistance −5% (−15%) |

### Realm 4: Dharma Body (Lv 31–40)

| Lv | | Reward |
|---|---|---|
| 31 | N | **Pole Vault** (movement) |
| 32 | R | Bleed resistance +5% (25%) |
| 33 | U | Sweeping Spear · **Whirlwind**: every enemy takes the full **120%**, not 70% |
| 34 | R | Knockdown resistance +5% (35%) |
| 35 | U | Pole Vault · **Falling Spear**: you come down on your mark at the start of your next turn: **150%** and **+2 Momentum** |
| 36 | U | Dragon Piercer · **Pierce Through**: the thrust goes through: **another enemy** takes **50%** of what your mark took |
| 37 | R | Bleed resistance +5% (30%) |
| 38 | U | Thrust · **Keen Point**: at **5 Momentum**, Thrust **can't be dodged** |
| 39 | R | Knockdown resistance +5% (**40%**, cap) |
| **40** | P | **Spear Heart**: while your Momentum is **at its most**, you take **−15% physical damage**. Stun resistance −5% (−20%) |

### Realm 5: Saint Body (Lv 41–50)

| Lv | | Reward |
|---|---|---|
| 41 | N | **Heaven-Splitting Spear** (damage) |
| 42 | R | Bleed resistance +5% (35%) |
| 43 | U | Heaven-Splitting Spear · **Gathered Intent**: consumes all Momentum for **+30% per Momentum** on the main strike (480% → up to 630%) |
| 44 | R | Bleed resistance +5% (**40%**, cap) |
| 45 | U | Spear Wall · **Iron Thicket**: the wall stands for **2 turns** |
| 46 | U | Pole Vault · **Vault Strike**: your first spear skill after landing deals **+40%** |
| 47 | U | Spear Dash · **Unstoppable**: the dash **ends Knockdown and Slow** on you, and you **can't be Knocked down** until your next turn |
| 48 | U | Dragon Piercer · **Relentless**: cooldown 3 → **2** |
| 49 | U | Heaven-Splitting Spear · **Sky Rend**: the shockwave on the others 50% → **100%**, with **30%** Knockdown |
| **50** | P | **Spear Saint's Focus**: Momentum holds **up to 6** (anything that reads "at 5" reads "at your most"). Stun resistance −5% (−25%) |

### Realm 6: Immortal Body (Lv 51–60)

| Lv | | Reward |
|---|---|---|
| 51 | N | **Spear Intent** (utility) |
| 52 | U | Spear Intent · **Overflowing Intent**: while it lasts, Momentum that would go past your most turns into **+30% damage** on that hit instead |
| 53 | U | Thrust · **Phantom Thrusts**: Thrust strikes **3 times at 40%** (120% in all), each hit on your mark adding Momentum |
| 54 | U | Pole Vault · **Skyward**: cooldown 4 → **3**, and **you act first** in the round you land |
| 55 | U | Sweeping Spear · **Dragon Tail**: enemies it Knocks down also **Bleed** |
| 56 | U | Spear Wall · **Immovable**: while it stands, you **can't be Knocked down or Stunned** (a short window, `../02-stats.md`, Damage types and resistances) |
| 57 | U | Dragon Piercer · **Dragon Ascends**: at your most Momentum, it also strikes **every other enemy** for **60%** |
| 58 | U | Heaven-Splitting Spear · **Unblockable**: it ignores **dodge and block** whatever your Momentum |
| 59 | U | Spear Intent · **Endless Intent**: lasts **3 → 4** rounds |
| **60** | P | **Spear Sovereign** (title): all your spear damage **+15%**. Stun resistance −5% (**−30%**) |

## Against the budget (as learned)

| Skill | Kind | AP | One enemy | Several enemies | Notes |
|---|---|---|---|---|---|
| Thrust | Damage | 1 | 100% | — | The builder; the spear's 75% piercing does most of the work |
| Sweeping Spear | Damage | 2 | 160% | 160% + 70% each other | Under budget on one, over it on a group; keeps the others down |
| Dragon Piercer | Damage | 3 | 330–455% | — | 330% cold, up to 455% on 5 Momentum, paid for by the turns building it |
| Heaven-Splitting Spear | Damage | 4 | 480% | + 50% each other | The finisher; 3+ Momentum makes it sure to land |
| Spear Wall | Defense | 2 | 80% per attacker | — | Strikes first, and −25% physical damage |
| Spear Intent | Utility | 3 | 200% | — | Pays at once, then doubles Momentum for 3 rounds, and every hit interrupts |
| Spear Dash | Movement | 1 | — | — | +2 Momentum and the first move |
| Pole Vault | Movement | 2 | — | — | A round where weapons can't touch you; spells still can |

## How a Spear cultivator fights

- **Mark, build, spend.** Pick one enemy and stay on it: Thrust and Spear Dash build Momentum, Dragon Piercer and Heaven-Splitting Spear spend it. Switching targets drops you to 1, so the choice of mark is the art's real decision.
- **Keeping the others off:** Sweeping Spear strikes everyone and Knocks them down without breaking your mark (Held Line); Spear Wall strikes whoever comes at you first.
- **Against casters:** every spear hit interrupts a charged attack (Long Reach), and the spear's 75% piercing goes past their thin physical armour into HP.
- **Out of reach:** Pole Vault makes weapons miss for a round, but spells still land, so it's an answer to other fighters, not to mages; Spear Dash is tempo, not escape.
- **Weakness:** Stun (−30% resistance by Lv 60), and a Stun or a Knockdown takes all your Momentum. Mages are the other problem: Pole Vault and Spear Wall's −25% do nothing against spells.

## Thunder against Spear

The two arts are built to feel different, not just named differently:

| | Thunder | Spear |
|---|---|---|
| Its mechanic | **Charge** on **enemies**, many at once | **Momentum** on **you**, against **one** mark |
| Builds by | hitting anyone | hitting the same enemy again |
| Strong against | groups, robed fighters it can Paralyze | single tough enemies, casters it can interrupt |
| Damage meets | spell armour, Lightning resistance | physical armour, mostly pierced (75%) |
| Weakness | Earth (an element) | Stun (a status) |

## Reactions

Spear **triggers** one reaction and sets up none (Momentum is its mechanic, Knockdown and Bleed aren't element statuses). The rules are in `../05-combat.md` (Element reactions).

| Reaction | When | Effect |
|---|---|---|
| **Shatter** | A physical hit on a **Frozen** enemy (Ice) | **×2** damage; Frozen ends |

A Frozen mark is the best target there is: Dragon Piercer at 5 Momentum on a Frozen enemy is ×2 on top of 455%. Whether Bleed should react too (with Fire, say, searing the wound) waits for the Fire art.

## Open questions

- **Knockdown, Bleed and Interrupt** are defined here as placeholders until the status rework (`../05-combat.md`).
- **Which skills count as "charged attacks"** (the ones Interrupt cancels) needs a list once every art is rebuilt.
- **Spear without a spear:** the art's skills need a spear in the weapon slot; with another weapon they can't be used (as in v0.1).
