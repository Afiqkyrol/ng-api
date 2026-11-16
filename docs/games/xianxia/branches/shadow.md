# Shadow Arts (Assassin): Draft v0.2

Body side, weapon art. Attack: **physical** (Strength + weapon); needs a **dagger** in the weapon slot, which brings **100% piercing** at ×0.7 attack (`../09-items-and-equipment.md`, Piercing per weapon type): every hit goes **straight to HP**, past any armour. Role: **the assassin**: slip out of sight, strike from it with a **certain crit**, finish the wounded, and be gone again. It's the first art built on **crits**: it wants **Agility** (crit chance, dodge) and **Comprehension** (crit damage, accuracy) as much as Strength. All numbers are placeholders for the simulation.

- **Stat split** in the live game (the pre-v0.5 engine, `branches.json`; the battle5 simulation uses its own builds): **2 Agility, 1 Physique, 1 Divine Sense**.

v0.2: designed new on the v0.5 rules (`../02-stats.md`) and the rules every art follows (`lightning.md`, The rules every art follows): eight battle skills at Lv 1, 3, 8, 11, 21, 31, 41, 51 (**4 damage, 2 defense or utility, 2 movement or utility**), every other level an upgrade, a resistance or a passive, and a mechanic of its own: **Hidden**. It's tuned against the baseline arts (Thunder, Spear, Corpse) and never changes them (`../01-paths-and-branches.md`, Balance baseline). v0.1 is in git history.

## Hidden

Thunder's Charge sits on enemies, Spear's Momentum on you as a count, Corpse's corpses on the field. Shadow's mechanic is a **state on you**: you're either **Hidden** or in plain sight.

- **Hidden:** attacks on you have **−50% to hit** (never below the usual 25%), and **any attack that lands reveals you** *(sim, 17 November 2026)*: at first a Hidden fighter couldn't be chosen at all, and since most enemies have no area attacks, Shadow won 95–100% while they could only Guard. Smoke Bomb's −25% and Hidden **don't stack**: the bigger counts.
- **Ambush:** your **first attack from Hidden** is an **Ambush**: a **certain crit** (your crit damage from Comprehension applies) and **+50%** on top. Then you're revealed (unless an upgrade says otherwise).
- **How long:** until you attack, or until the **end of your next turn**, whichever comes first. So the rhythm is: hide on one turn, the enemy round passes without single-target attacks on you, strike from hiding on the next.
- **Getting Hidden** costs AP and comes with cooldowns (Vanish, Smoke Bomb, Shadow Step's opening), so you can't stay unseen: each Ambush is paid for by a turn of setting it up.
- Being Hidden shows on you like a status. Different from Thunder's Storm Ride, which makes you untargetable to everything for one round and gives no Ambush.

## Statuses it uses

The game's status effects (`../05-combat.md`, Statuses; to be reworked for the v0.5 stats).

| Status | What it does (placeholder) |
|---|---|
| **Exposed** (Shadow's own) | For **1 turn** the target **can't dodge** and takes **+20% crit damage** |
| **Bleed** | For **3 turns**, at the start of its turn the target takes **20% of your attack** as physical damage straight to HP (`spear.md`) |
| **Knockdown** | **−1 AP** on its next turn and can't dodge until then (`spear.md`) |

## Resistances it gives

| | Levels | Total |
|---|---|---|
| **Blind resistance** +5% | 2, 7, 14, 19, 24, 29, 34, 39, 44 | **45%** (the art's cap): eyes made for the dark |
| **Slow resistance** +5% | 5, 12, 17, 22, 27, 32, 37, 42 | **40%** (the art's cap): never caught flat-footed |
| **Light resistance** −5% (its weakness) | 10, 20, 30, 40, 50, 60 | **−30%** |

Light finds what hides in shadow: at Lv 60 Light damage lands **×1.3**. (Corpse shares the weakness.)

## The battle skills (as learned)

| Lv | Skill | Kind | AP | Cooldown | Effect |
|---|---|---|---|---|---|
| **1** | **Backstab** | Damage | 1 | — | **110%** to one enemy (band Lv 1–5 *(sim, 17 November 2026)*). From Hidden it's an **Ambush** (certain crit, +50%) |
| **3** | **Vanish** | Movement | 2 | 2 | You become **Hidden** |
| **8** | **Twin Fangs** | Damage | 2 | 1 | **Two strikes** at one enemy, **110%** each; each can crit on its own. From Hidden, the first is an Ambush |
| **11** | **Smoke Bomb** | Defense | 2 | 4 | Until your next turn, every enemy's hit chance is **−25%** |
| **21** | **Execution** | Damage | 3 | 3 | **300%** to one enemy, **+100%** if it's **below 50% HP**. **Never an Ambush**, and it doesn't spend one (band Lv 16–25 *(sim, 17 November 2026)*: from hiding it was about 900% for 3 AP) |
| **31** | **Shadow Step** | Movement | 1 | 4 | You slip behind an enemy: your **next attack this turn** is a **certain crit** (an Ambush without its +50%), and you have **+15% dodge** until your next turn (band Lv 26–35 *(sim, 17 November 2026)*; designed: an Ambush, +30% dodge, cooldown 3) |
| **41** | **Death Lotus** | Damage | 4 | 4 | **5 strikes** of **100%**, each at a random enemy (all five on a lone one) |
| **51** | **Moonless Night** | Utility | 3 | 6 | For **3 rounds**, you become **Hidden at the end of each of your turns**: an Ambush every turn |

## Every level

**N** = new battle skill · **U** = upgrade (named, changing what the skill does) · **R** = resistance · **P** = passive

### Realm 1: Skin Tempering (Lv 1–10)

| Lv | | Reward |
|---|---|---|
| 1 | N | **Backstab** (damage) |
| 2 | R | Blind resistance +5% (5%) |
| 3 | N | **Vanish** (movement) |
| 4 | U | Backstab · **Hamstring**: an **Ambush** Backstab causes **Bleed** |
| 5 | R | Slow resistance +5% (5%) |
| 6 | U | Vanish · **Light Feet**: Vanish costs **1 AP** |
| 7 | R | Blind resistance +5% (10%) |
| 8 | N | **Twin Fangs** (damage) |
| 9 | U | Twin Fangs · **Open Vein**: if both fangs hit, the target is **Exposed** |
| **10** | P | **Lingering Shadow** (title: Shadow Walker): an Ambush that **kills** doesn't reveal you. Light resistance −5% (−5%) |

### Realm 2: Bone Forging (Lv 11–20)

| Lv | | Reward |
|---|---|---|
| 11 | N | **Smoke Bomb** (defense) |
| 12 | R | Slow resistance +5% (10%) |
| 13 | U | Backstab · **Finishing Blow**: **+50%** on an enemy below **30% HP** |
| 14 | R | Blind resistance +5% (15%) |
| 15 | U | Smoke Bomb · **Into the Smoke**: you also become **Hidden** |
| 16 | U | Twin Fangs · **Serrated**: each fang that **crits** causes **Bleed** |
| 17 | R | Slow resistance +5% (15%) |
| 18 | U | Vanish · **Patient Blade**: the Ambush after a Vanish deals **+10%** more (band Lv 16–25 *(sim, 17 November 2026)*; designed +30%) |
| 19 | R | Blind resistance +5% (20%) |
| **20** | P | **Predator's Eye**: **+10% crit chance** against enemies below 50% HP. Light resistance −5% (−10%) |

### Realm 3: Marrow Washing (Lv 21–30)

| Lv | | Reward |
|---|---|---|
| 21 | N | **Execution** (damage) |
| 22 | R | Slow resistance +5% (20%) |
| 23 | U | Execution · **Clean Kill**: if it **kills**, its cooldown **resets** and you become **Hidden** |
| 24 | R | Blind resistance +5% (25%) |
| 25 | U | Twin Fangs · **Third Fang**: a third strike at **60%** if the target is **Exposed** |
| 26 | U | Smoke Bomb · **Choking Smoke**: every enemy is **Slowed** while the smoke holds *(no copied effects, 17 November 2026)* (was Clearing Smoke, ending a status: Corpse's Devour Corpse does that) |
| 27 | R | Slow resistance +5% (25%) |
| 28 | U | Backstab · **Shadow Flurry**: an Ambush Backstab leaves the target **Exposed** *(no copied effects, 17 November 2026)* (was a second strike: Spear's Twin Thrust) |
| 29 | R | Blind resistance +5% (30%) |
| **30** | P | **Bloodletter**: your **Bleeds** tick **+25%** (band Lv 26–35 *(sim, 17 November 2026)*; designed +50%). Light resistance −5% (−15%) |

### Realm 4: Dharma Body (Lv 31–40)

| Lv | | Reward |
|---|---|---|
| 31 | N | **Shadow Step** (movement) |
| 32 | R | Slow resistance +5% (30%) |
| 33 | U | Execution · **Low Blood**: its bonus works below **60% HP**, not 50% |
| 34 | R | Blind resistance +5% (35%) |
| 35 | U | Shadow Step · **Blink Strike**: the step itself strikes the enemy for **40%** (not an Ambush; the next attack still is) *(band Lv 26–35, sim 17 November 2026)* |
| 36 | U | Vanish · **Deep Shadow**: while Hidden by Vanish, area attacks deal **−50%** to you and **don't reveal** you |
| 37 | R | Slow resistance +5% (35%) |
| 38 | U | Twin Fangs · **Lasting Wound**: Exposed lasts **2 turns** |
| 39 | R | Blind resistance +5% (40%) |
| **40** | P | **Unseen Hand**: Ambushes deal **+25%** more. Light resistance −5% (−20%) |

### Realm 5: Saint Body (Lv 41–50)

| Lv | | Reward |
|---|---|---|
| 41 | N | **Death Lotus** (damage) |
| 42 | R | Slow resistance +5% (**40%**, cap) |
| 43 | U | Death Lotus · **Petal Storm**: **7 strikes**, not 5 |
| 44 | R | Blind resistance +5% (**45%**, cap) |
| 45 | U | Execution · **Mercy Stroke**: on an **Exposed** enemy, it's a **certain crit** |
| 46 | U | Smoke Bomb · **Shared Shroud**: your **allies** get **+25% dodge** in the smoke too |
| 47 | U | Shadow Step · **Twin Shadows**: cooldown 4 → **3** |
| 48 | U | Death Lotus · **Lotus in the Dark**: used from Hidden, **every strike** is a **certain crit**, and the first an Ambush *(band Lv 46–55, sim 17 November 2026)*: with 7 strikes, all of them Ambushes was about 2,000% for 4 AP |
| 49 | U | Backstab · **Kidney Strike**: an Ambush Backstab **Knocks down** the target |
| **50** | P | **Thousand Faces**: an enemy whose attack **misses** you is **Exposed** *(band Lv 46–55, sim 17 November 2026)*: hiding again on every miss chained, since Hidden makes misses likelier. Light resistance −5% (−25%) |

### Realm 6: Immortal Body (Lv 51–60)

| Lv | | Reward |
|---|---|---|
| 51 | N | **Moonless Night** (utility) |
| 52 | U | Moonless Night · **Long Night**: lasts **3 → 4** rounds |
| 53 | U | Twin Fangs · **Fang Dance**: **three** strikes, not two; the third at **60%** *(band Lv 46–55, sim 17 November 2026)* |
| 54 | U | Execution · **Executioner**: its bonus **+100% → +125%** *(band Lv 46–55, sim 17 November 2026)* (designed +150%) |
| 55 | U | Vanish · **Fade**: the enemies **lose your trail**: any **Charge** on you ends, and a Spear cultivator who marked you **loses its mark** and Momentum *(no copied effects, 17 November 2026)* (was an armour restore, like Ash Veil) |
| 56 | U | Death Lotus · **Withering**: each strike that crits causes **Bleed** |
| 57 | U | Smoke Bomb · **Ash Veil**: while the smoke holds, **no hit can crit you** *(no copied effects, 17 November 2026)* (was an armour restore) |
| 58 | U | Shadow Step · **Behind You**: the step leaves the enemy **Exposed** *(no copied effects, 17 November 2026)* (was acting first: Thunder Step and Spear Dash do that) |
| 59 | U | Moonless Night · **Eternal Night**: your **allies** become Hidden too when it starts |
| **60** | P | **Shadow Sovereign** (title): all your damage **+15%**. Light resistance −5% (**−30%**) |

## Against the budget (as learned)

| Skill | Kind | AP | One enemy | Several enemies | Notes |
|---|---|---|---|---|---|
| Backstab | Damage | 1 | 100%; Ambush 150% × crit | — | The filler, and the cheapest Ambush |
| Twin Fangs | Damage | 2 | 220% in two strikes | — | On budget; two crit rolls |
| Execution | Damage | 3 | 300–400% | — | Under budget on a healthy enemy, over it on a wounded one |
| Death Lotus | Damage | 4 | 500% in five strikes | spread at random | The finisher; five crit rolls |
| Vanish | Movement | 2 (1 from Lv 6) | — | — | A round free of single-target attacks, and the next attack an Ambush |
| Shadow Step | Movement | 1 | — | — | An Ambush without hiding, and +30% dodge |
| Smoke Bomb | Defense | 2 | — | — | −25% to every enemy's hits for a round |
| Moonless Night | Utility | 3 | — | — | An Ambush every turn for 3 rounds |

Its damage before crits is on budget; what lifts it is the certain crit of an Ambush, so its real power depends on **Comprehension** (crit damage) and how often it gets to strike from hiding. The dagger's ×0.7 attack is what it pays for going straight to HP.

## How a Shadow cultivator fights

- **Hide, strike, hide.** Vanish (or Smoke Bomb, from Lv 15), let the enemy round pass with nothing to aim at you, then open from hiding: Backstab or Twin Fangs as an Ambush, and Execution on whatever is wounded. Then hide again when the cooldowns allow.
- **Against one enemy:** a duel of timing. Every Ambush is a certain crit straight to HP, but every hiding turn is a turn not attacking. Shadow Step (Lv 31) gives an Ambush without the hiding turn.
- **Against a group:** dangerous, since area attacks still find you. Smoke Bomb blunts them, Deep Shadow (Lv 36) lets you ride them out, and Death Lotus spreads its strikes.
- **Weakness:** area damage and **Light** (−30% by Lv 60); and low armour: Shadow wears a light coat and the dagger's piercing does nothing for its own defense.

## How it differs from the baseline arts

| | Thunder | Spear | Corpse | Shadow |
|---|---|---|---|---|
| Its mechanic | Charge on enemies | Momentum on you, against one mark | corpses on the field | **Hidden**: a state on you, on and off |
| Builds by | hitting anyone | hitting one mark again | enemies dying | spending a turn to hide |
| Its big hits | spending Charge | spending Momentum | spending corpses | **certain crits** from hiding |
| Attributes it leans on | Essence | Strength | Essence | **Strength, Agility, Comprehension** |
| Weakness | Earth | Stun | Light | Light, and area attacks |

## Reactions

None yet: Shadow sets up no element status, and its hits are physical. **Exposed** is its own status; whether another art reacts with it waits for that art.

## Open questions

- **Hidden in the AI:** enemies must see that a Hidden Shadow can only be reached with area attacks, and decide whether to spend them; the planner's threat estimate must count an Ambush coming.
- **Divine Sense against Hidden:** a high Divine Sense could let an enemy spot a Hidden fighter (`../02-stats.md`, Divine Sense outside combat); left out for now.
- **The build:** Shadow is the first art that wants Agility and Comprehension; the simulation's build for it needs its own split.
