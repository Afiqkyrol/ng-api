# Iron Body Arts: Draft v0.4

Body side, the body itself as the art. Attack: **physical** (Strength + weapon; fist wraps or any weapon, no piercing of its own). Role: **the tank**: draw the enemies' attacks onto yourself, take them, and **turn what you took into a blow of your own**. The art that completes the party (a tank, Water's healer, the damage arts). All numbers are placeholders for the simulation.

- **Stat split** in the live game (the pre-v0.5 engine, `branches.json`; the battle5 simulation uses its own builds): **2 Physique, 1 Divine Sense, 1 Dao Heart**.

v0.4 (17 November 2026): built into the battle simulation and tuned band by band against the baseline arts (`../sim-reports/iron-bands.md`). The changes: an **iron hide** that piercing gets through less, **Earth** resistance in place of Poison (Poison resistance hard-countered Corpse, the art named as Iron Body's weakness), and lower numbers on Tempered Fist, Challenge, Rebound, Full Return, Heaven-Shaking Fist and Thousandfold Return. Unyielding now deepens the iron hide.

v0.3: checked against every art already made under the rule of **no copied effects** (`lightning.md`, The rules every art follows); v0.2 had several (Iron Skin was Guard by another name, Rampart was Water's Undertow Step, Avalanche was Spear's Dragon Ascends, a strike back like Spear Wall's and Lightning Barrier's, status immunities like Grounding Field's and Immovable's, armour restores like Shadow's). Every effect now comes from Tempering or Taunt. v0.2 and v0.1 are in git history.

Designed on the v0.5 rules (`../02-stats.md`): eight battle skills at Lv 1, 3, 8, 11, 21, 31, 41, 51 (**3 damage, 1 movement, 2 defense, 2 tank** skills that draw attacks), every other level an upgrade, a resistance or a passive, and a mechanic of its own: **Tempering**. It's tuned against the baseline arts (Thunder, Spear, Corpse) and never changes them (`../01-paths-and-branches.md`, Balance baseline).

## Tempering

Water's Spring fills from the damage you **deal**; Iron Body's Tempering fills from the damage you **take**. Body Refining is tempering the body with blows, and every blow makes it harder.

- **Tempering** is a gauge on you. It starts each fight **empty** and holds at most **40% of your max HP** (Iron Bones: 60%).
- **Every hit you take fills it** by **30%** of the damage (Tempered Body: 40%), to armour and HP alike. Damage over time doesn't count.
- **Rebound spends it** as damage of your own; other skills read it or feed it. It doesn't fade.
- **Iron hide** (from Lv 1): **piercing on you counts ×0.85**: part of what a spear or dagger would put straight into HP lands on your armour instead (Unyielding, Lv 20: **×0.62**). No other art touches piercing; it's why a heavy body isn't helpless against the Spear *(sim, 17 November 2026)*.
- So the more the enemies hit you, which **Provoke** makes them do, the harder your answer. It shows on you like a gauge.

## Statuses it uses

| Status | What it does (placeholder) |
|---|---|
| **Taunt** | Until the taunter's next turn, the target's **single-target attacks must aim at the taunter** (`../05-combat.md`, Targeting). Area attacks are free. First used here |
| **Stun** | The target **loses its whole next turn**. Lowered by Stun resistance. Spear's weakness (a Stun takes all its Momentum). First inflicted here |
| **Knockdown** | **−1 AP** next turn and no dodge until then (`spear.md`) |

## Resistances it gives

| | Levels | Total |
|---|---|---|
| **Stun resistance** +5% | 2, 7, 14, 19, 24, 29, 34, 39, 44 | **45%** (the art's cap): a head of iron |
| **Earth resistance** +5% | 5, 12, 17, 22, 27, 32, 37, 42 | **40%** (the art's cap): the mountain doesn't fear the earth. Was Poison resistance, which turned Corpse, the art meant to wear Iron Body down, into its prey (Corpse 13% at Lv 15) *(sim, 17 November 2026)* |
| **Fire resistance** −5% (its weakness) | 10, 20, 30, 40, 50, 60 | **−30%** |

Fire softens iron: at Lv 60 Fire damage lands **×1.3**.

## The battle skills (as learned)

| Lv | Skill | Kind | AP | Cooldown | Effect |
|---|---|---|---|---|---|
| **1** | **Iron Fist** | Damage | 1 | — | **100%** to one enemy; **+20%** if you were hit since your last turn (the counter-punch) |
| **3** | **Provoke** | Tank | 1 | 2 | **Taunt** every enemy until your next turn |
| **8** | **Iron Skin** | Defense | 2 | 3 | Until your next turn, **no single hit** can take more than **15% of your max HP** from you (armour and HP together); the rest of that hit is lost |
| **11** | **Mountain Charge** | Movement | 1 | 3 | Rush an enemy: **80%**, and **that enemy** is **Taunted** until your next turn |
| **21** | **Rebound** | Damage | 2 | 2 | **Spend all your Tempering**: **100%** to one enemy **plus 40% of the Tempering spent**, as physical damage *(sim, 17 November 2026)*: the whole of it won Lv 25 duels 73–88% |
| **31** | **Quake Stomp** | Damage | 3 | 3 | **150%** to **every enemy**, **20%** Stun each |
| **41** | **Diamond Body** | Defense | 3 | 5 | For **2 rounds**: you take **−40%** damage, and a hit that **would kill you** is soaked by your **Tempering** instead (it empties as much as it takes; if it can't cover the hit, you fall) |
| **51** | **Indestructible Mountain** | Tank | 4 | 6 | For **3 rounds**: every enemy is **Taunted** at the start of each of your turns, you take **−50%** damage, and at the end of each of your turns you **Rebound for free** at the enemy that hit you hardest (spending Tempering) |

## Every level

**N** = new battle skill · **U** = upgrade (named, changing what the skill does) · **R** = resistance · **P** = passive

### Realm 1: Skin Tempering (Lv 1–10)

| Lv | | Reward |
|---|---|---|
| 1 | N | **Iron Fist** (damage) |
| 2 | R | Stun resistance +5% (5%) |
| 3 | N | **Provoke** (tank) |
| 4 | U | Iron Fist · **Heavy Knuckles**: **+25%** on an enemy you've **Taunted** |
| 5 | R | Earth resistance +5% (5%) |
| 6 | U | Provoke · **Call the Blows**: each enemy Provoke Taunts adds **5% of your max HP** to your Tempering |
| 7 | R | Stun resistance +5% (10%) |
| 8 | N | **Iron Skin** (defense) |
| 9 | U | Iron Skin · **Absorb**: the part of a hit Iron Skin **cuts off** fills Tempering too |
| **10** | P | **Tempered Body** (title: Iron Body Cultivator): Tempering fills by **40%** of the damage you take. Fire resistance −5% (−5%) |

### Realm 2: Bone Forging (Lv 11–20)

| Lv | | Reward |
|---|---|---|
| 11 | N | **Mountain Charge** (movement) |
| 12 | R | Earth resistance +5% (10%) |
| 13 | U | Iron Fist · **Tempered Fist**: **+6%** *(sim, 17 November 2026)* for every **10% of your max HP** in Tempering (it isn't spent) |
| 14 | R | Stun resistance +5% (15%) |
| 15 | U | Mountain Charge · **Shoulder Bash**: **50%** Knockdown on the charged enemy |
| 16 | U | Provoke · **Challenge**: a **Taunted** enemy deals **−5%** damage *(sim, 17 November 2026)* |
| 17 | R | Earth resistance +5% (15%) |
| 18 | U | Iron Skin · **Returned Blow**: the part of a hit Iron Skin cuts off **strikes the attacker** instead |
| 19 | R | Stun resistance +5% (20%) |
| **20** | P | **Unyielding**: your iron hide thickens: piercing on you counts **×0.62** (was −15% damage below 30% HP, close to Spear's Lv 40 passive) *(sim, 17 November 2026)*. Fire resistance −5% (−10%) |

### Realm 3: Marrow Washing (Lv 21–30)

| Lv | | Reward |
|---|---|---|
| 21 | N | **Rebound** (damage) |
| 22 | R | Earth resistance +5% (20%) |
| 23 | U | Rebound · **Full Return**: **30%** Knockdown on the target *(sim, 17 November 2026)* |
| 24 | R | Stun resistance +5% (25%) |
| 25 | U | Iron Skin · **Thicker Skin**: the cap per hit 15% → **10%** of your max HP |
| 26 | U | Mountain Charge · **Rallying Charge**: the charge **Taunts every enemy**, not just the one |
| 27 | R | Earth resistance +5% (25%) |
| 28 | U | Provoke · **Grudge**: a Taunted enemy's hits on you fill Tempering **twice** as much |
| 29 | R | Stun resistance +5% (30%) |
| **30** | P | **Iron Bones**: Tempering holds up to **60%** of your max HP. Fire resistance −5% (−15%) |

### Realm 4: Dharma Body (Lv 31–40)

| Lv | | Reward |
|---|---|---|
| 31 | N | **Quake Stomp** (damage) |
| 32 | R | Earth resistance +5% (30%) |
| 33 | U | Quake Stomp · **Aftershock**: an enemy it **Stuns** also loses **1 AP** on the turn after |
| 34 | R | Stun resistance +5% (35%) |
| 35 | U | Rebound · **Echo**: Rebound keeps **30%** of the Tempering it spends |
| 36 | U | Iron Fist · **Crushing Fist**: on a **Knocked-down** enemy, Iron Fist **Stuns** it (certain) |
| 37 | R | Earth resistance +5% (35%) |
| 38 | U | Mountain Charge · **Collision**: you drive the charged enemy into another: **both** take the 80% |
| 39 | R | Stun resistance +5% (40%) |
| **40** | P | **Bedrock**: a Knockdown on you costs no AP; it adds **10% of your max HP** to your Tempering instead. Fire resistance −5% (−20%) |

### Realm 5: Saint Body (Lv 41–50)

| Lv | | Reward |
|---|---|---|
| 41 | N | **Diamond Body** (defense) |
| 42 | R | Earth resistance +5% (**40%**, cap) |
| 43 | U | Diamond Body · **Vajra**: while it lasts, a **Stun or Paralyze** on you is turned into **10% of your max HP** of Tempering instead |
| 44 | R | Stun resistance +5% (**45%**, cap) |
| 45 | U | Quake Stomp · **Fault Line**: Stun 20% → **35%** |
| 46 | U | Provoke · **Banner of Iron**: while it holds, your **allies** take **−10%** damage |
| 47 | U | Rebound · **Mountain's Answer**: it strikes **every enemy** (the Tempering split between them) |
| 48 | U | Iron Skin · **Iron Wall**: cooldown 3 → **2** |
| 49 | U | Diamond Body · **Golden Body**: when it ends, every enemy that **hit you** during it is **Knocked down** |
| **50** | P | **Immovable Mountain**: Tempering also fills from damage your **allies** take, at half. Fire resistance −5% (−25%) |

### Realm 6: Immortal Body (Lv 51–60)

| Lv | | Reward |
|---|---|---|
| 51 | N | **Indestructible Mountain** (tank) |
| 52 | U | Indestructible Mountain · **Boundless**: while it lasts, Tempering has **no cap** |
| 53 | U | Iron Fist · **Heaven-Shaking Fist**: **5%** Stun *(sim, 17 November 2026)* (15% on a 1-AP skill used four times a turn Stunned nearly every other turn: Water 39% → 82%) |
| 54 | U | Mountain Charge · **Earth-Splitting**: cooldown 3 → **2** |
| 55 | U | Rebound · **Thousandfold Return**: the Tempering it spends deals **×1.25** *(sim, 17 November 2026)* |
| 56 | U | Quake Stomp · **World-Shaker**: 150% → **200%** |
| 57 | U | Iron Skin · **Adamant**: it also covers **one ally** of your choice |
| 58 | U | Diamond Body · **Undying**: when it ends, **half your Tempering becomes HP** (spent) |
| 59 | U | Indestructible Mountain · **Peak**: its free Rebound strikes **every enemy** |
| **60** | P | **Indestructible Body** (title): you take **−15%** damage from everything. Fire resistance −5% (**−30%**) |

## Against the budget (as learned)

| Skill | Kind | AP | One enemy | Several enemies | Notes |
|---|---|---|---|---|---|
| Iron Fist | Damage | 1 | 100–120% | — | The filler; +20% after being hit |
| Mountain Charge | Movement | 1 | 80% | — | Under budget, for a Taunt on that enemy |
| Rebound | Damage | 2 | 100% + 40% of the Tempering | — | Only as strong as what you took |
| Quake Stomp | Damage | 3 | 150% | 150% each | Under budget alone, over it on a group; Stun chances |
| Provoke | Tank | 1 | — | — | Pulls every single-target attack onto you for a round |
| Iron Skin | Defense | 2 | — | — | No hit over 15% of your HP for a round: a wall against burst, nothing against many small hits |
| Diamond Body | Defense | 3 | — | — | −40% for 2 rounds; Tempering soaks the killing blow |
| Indestructible Mountain | Tank | 4 | — | — | 3 rounds of taunting, −50%, a free Rebound each turn |

Its own damage is the lowest of the arts on paper: Rebound is where it catches up, and only after it has been hit.

## How an Iron Body cultivator fights

- **Draw, take, return.** Provoke and Mountain Charge pull the enemies' attacks onto you; Iron Skin caps the big ones and Diamond Body soaks the killing blow; every hit fills Tempering; Rebound sends it back.
- **Against burst:** Iron Skin is the answer to a Heaven's Judgment, a Dragon Piercer or an Ambush: no single hit gets through for more than 15% of your HP.
- **In a party:** the wall. Provoke protects the Water healer and the damage arts; Banner of Iron and Adamant cover allies; Quake Stomp Stuns the group.
- **Weakness:** **Fire** (−30% by Lv 60), the **Spear** (see the simulation below), and enemies who don't hit hard: many small hits and damage over time (Corpse's poison, Bleeds) slip under Iron Skin's cap, and over-time damage doesn't fill Tempering.

## How it differs from the other arts

| | Spear | Shadow | Water | Iron Body |
|---|---|---|---|---|
| Its mechanic | Momentum, built by hitting one mark | Hidden, a state you enter | the Spring, filled by damage **dealt** | **Tempering**, filled by damage **taken** |
| Its role | duelist | assassin | healer | **tank** |
| It wants enemies to | stand still | not see it | get Wet | **hit it, hard** |

## Reactions

None: Iron Body sets up no element status, and its hits are physical. **Stun** and **Knockdown** are statuses other arts can use (a Stunned enemy is an easy target for Shadow's Execution, a Spear's Dragon Piercer).

## In the simulation (17 November 2026)

Duels, Iron Body's win rate, 300 fights a pair (`../sim-reports/iron-bands.md`):

| Lv | Thunder | Spear | Corpse | Shadow | Water | Power |
|---|---|---|---|---|---|---|
| 5 | 44% | 36% | 43% | 65% | 43% | 48% |
| 15 | 64% | 30% | 62% | 49% | 69% | 63% |
| 25 | 54% | 35% | 71% | 72% | 62% | 64% |
| 35 | 37% | **9%** | 66% | 51% | 51% | 53% |
| 45 | 67% | **4%** | 59% | 41% | 39% | 55% |
| 55 | **76%** | **15%** | **78%** | 56% | 67% | 70% |

- **Lv 5–25 are in range** (30–70%, two cells at 71–72%).
- **The Spear beats it from Lv 35** (4–15%). Nothing in Iron Body's levels 26–45 moved it: not more Stun, not Bedrock earlier, not a deeper iron hide (which sent Shadow to 90%). Spear peaks in those bands (power 72–74%, it beats Shadow 73–27 there too). Left for a decision on Spear, which is baseline.
- **Lv 55: Thunder and Corpse ~77%.** Shadow also beats Thunder 74% at Lv 55: Thunder is weak to physical damage at the top, not something Iron Body adds.
- **The AI hardly uses Iron Skin**: it can't foresee a Dragon Piercer, so it Guards instead.
- **Parties** (`../sim-reports/party-iron.md`): Iron Body in a seat adds little at Lv 5–25 (25–53% against the base party), more from Lv 35 (in Thunder's seat 95–98%), and lifts boss fights at Lv 45 (a boss 6 up: 15% → 62%).

## Open questions

- **Taunt in the AI:** a Taunted enemy must aim its single-target attacks at the taunter; the planner must only offer it those targets.
- **Duels can't show a tank's worth**, like Water's: the party simulation should measure it (a party with Iron Body against the same party without it).
- **Stun at a whole turn** is strong; Quake Stomp's 20% on a group needs watching.
