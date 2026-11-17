# Blood Arts: Draft v0.2

Body side, demonic. Attack: **physical** (Strength + a blade). Role: **the berserker**: it pays for its power in its own blood, hits harder the more it bleeds, and drinks its enemies' wounds to stay standing. All numbers are placeholders for the simulation.

v0.2 (17 November 2026) is designed fresh on the v0.5 rules (`../02-stats.md`), not on v0.1 (in git history), and built into the battle simulation and tuned for duels band by band against the baseline arts (`../sim-reports/blood-bands.md`); tuned values are marked *(sim, 17 November 2026)*. Simulated build: Strength 35, Vitality 35, Physique 10, Divine Sense 10, Agility 5, Comprehension 5; heavy armour, a blade. Eight battle skills at Lv 1, 3, 8, 11, 21, 31, 41, 51 (**5 damage, 1 movement, 1 defense, 1 utility**), every other level an upgrade, a resistance or a passive, and a mechanic of its own: **the Blood Price**. It's tuned against the baseline arts (Thunder, Spear, Corpse) and never changes them (`../01-paths-and-branches.md`, Balance baseline). Checked against every art already made for copied effects (`lightning.md`, The rules every art follows): its healing comes from drinking Bleeds, not from damage dealt (Water's Dragon Torrent); its defense delays damage rather than lowering it outright; its new status, **Drained**, is the game's first that cuts healing.

**No element of its own** (for later combination skills, 17 November 2026): every Blood cut is plain physical, and Bleed is a shared status. A burning or frozen blood art belongs to a future combination skill.

## The Blood Price

Every other art pays for its skills in AP and cooldowns alone. Blood pays in **HP** as well.

- **Every Blood skill but Coagulate costs a share of your max HP** as you use it, on top of its AP: Blood Strike 1%, Crimson Rend 2.5%, Blood Rush 2%, Sanguine Harvest 2%, Crimson Tide 4%, Heart Rupture 5%, Blood Demon Form 8% *(sim, 17 November 2026: it was 3% to 15%, and Blood bled itself out at Lv 5)*.
- **A price can never take you below 1 HP**: a skill you can't pay for can't be used.
- **In return its skills are above the damage budget**: Blood Strike deals 120% for 1 AP where the budget is 100%.
- **Bloodlust** (from Lv 10): the more of your HP is gone, by any cause, the harder you hit: **+1% damage for every 4% of max HP missing**, up to **+20%** *(sim, 17 November 2026)* (Crimson Frenzy, Lv 30: every 3%, up to +25%; Blood Monarch, Lv 50: +15% more).
- **Blood Debt** (from Lv 20): the HP you've **paid** this fight counts as well: +3% damage for every 10% of max HP paid, up to +10% *(sim, 17 November 2026)*.

So a Blood turn is a wager: pay now and hit harder, and the lower you sink the harder you hit, until you drink the blood back from your enemies' wounds.

## Statuses it uses

| Status | What it does (placeholder) |
|---|---|
| **Bleed** | Damage over time (`spear.md`): 3 turns of 20% of the attacker's physical attack, straight to HP. Blood drinks it (Sanguine Harvest) for healing |
| **Drained** | For **2 turns** (until the end of the target's second turn), **healing it receives is halved**: Water's springs and shields' heal, Corpse's Devour, every pill. First used here |
| **Clot** | On you, from Coagulate: the part of a hit it held back, coming back over your next 2 turns, straight to HP |

## Resistances it gives

| | Levels | Total |
|---|---|---|
| **Bleed resistance** +5% | 2, 7, 14, 19, 24, 29, 34, 39, 44 | **45%** (the art's cap) |
| **Knockdown resistance** +5% | 5, 12, 17, 22, 27, 32, 37, 42 | **40%** (the art's cap): planted in its own blood *(sim, 17 November 2026: was Poison resistance)* |
| **Poison resistance** −5% (its weakness) | 10, 20, 30, 40, 50, 60 | **−30%**: poison in the blood *(sim, 17 November 2026: was Fire; Corpse, a Poison art, won only 1–2% at Lv 25–35)* |

## The battle skills (as learned)

| Lv | Skill | Kind | AP | Price | Cooldown | Effect |
|---|---|---|---|---|---|---|
| **1** | **Blood Strike** | Damage | 1 | 1% | — | **120%** to one enemy |
| **3** | **Crimson Rend** | Damage | 2 | 2.5% | 1 | **250%** to one enemy, and it **Bleeds** |
| **8** | **Coagulate** | Defense | 1 | — | 2 | Until your next turn, hits on you land at **−60%** now (spells −30% *(sim, 17 November 2026)*: a clot stops wounds, not lightning); **a third** of what it held back comes back as a **Clot** over your next 2 turns |
| **11** | **Blood Rush** | Movement | 1 | 2% | 3 | Surge forward: you **act first** in the next round, and your **next Blood skill costs no HP** |
| **21** | **Sanguine Harvest** | Damage | 2 | 2% | 2 | **160%** to one enemy, then **drink its Bleed**: the rest of the Bleed lands at once, and you **heal what it dealt** |
| **31** | **Crimson Tide** | Damage | 3 | 4% | 3 | **160%** to **every enemy**, and each **Bleeds** |
| **41** | **Heart Rupture** | Damage | 4 | 5% | 4 | **550%** *(sim, 17 November 2026)* to one enemy, **+100%** on a **Bleeding** one, and it's **Drained** |
| **51** | **Blood Demon Form** | Utility | 2 | 8% | 6 | For **3 rounds**: your Blood skills cost **no HP**, your **Bloodlust is at its full** however whole you are, and the **Bleeds you caused heal you** for what they deal *(sim, 17 November 2026: it was only the free prices, and the planner never cast it)* |

## Every level

**N** = new battle skill · **U** = upgrade (named, changing what the skill does) · **R** = resistance · **P** = passive

### Realm 1: Qi Condensation (Lv 1–10)

| Lv | | Reward |
|---|---|---|
| 1 | N | **Blood Strike** (damage) |
| 2 | R | Bleed resistance +5% (5%) |
| 3 | N | **Crimson Rend** (damage) |
| 4 | U | Blood Strike · **Opened Vein**: a **30%** chance to Bleed |
| 5 | R | Knockdown resistance +5% (5%) |
| 6 | U | Crimson Rend · **Deep Rend**: **+15%** *(sim, 17 November 2026)* on an enemy already Bleeding |
| 7 | R | Bleed resistance +5% (10%) |
| 8 | N | **Coagulate** (defense) |
| 9 | U | Coagulate · **Scabbed**: only **a quarter** of what it held back comes back, not a third |
| **10** | P | **Bloodlust** (title: Blood Cultivator): +1% damage per 4% of max HP missing, up to +20% *(sim, 17 November 2026: it was per 2%, up to +30%, 78% power at Lv 15)*. Poison resistance −5% (−5%) |

### Realm 2: Foundation Establishment (Lv 11–20)

| Lv | | Reward |
|---|---|---|
| 11 | N | **Blood Rush** (movement) |
| 12 | R | Knockdown resistance +5% (10%) |
| 13 | U | Crimson Rend · **Thinning Cut**: the target is **Drained** |
| 14 | R | Bleed resistance +5% (15%) |
| 15 | U | Blood Strike · **Second Cut**: its Bleed chance **30% → 40%** *(sim, 17 November 2026: it was 120% → 135%, then 125%: Thunder lost 76% at Lv 15)* |
| 16 | U | Blood Rush · **Frenzied Rush**: also **+20% dodge** until your next turn |
| 17 | R | Knockdown resistance +5% (15%) |
| 18 | U | Coagulate · **Hardened Blood**: it also ends any **Bleed** or **Corpse Poison** on you |
| 19 | R | Bleed resistance +5% (20%) |
| **20** | P | **Blood Debt**: +3% damage per 10% of max HP paid this fight, up to **+10%** *(sim, 17 November 2026)*. Poison resistance −5% (−10%) |

### Realm 3: Core Formation (Lv 21–30)

| Lv | | Reward |
|---|---|---|
| 21 | N | **Sanguine Harvest** (damage) |
| 22 | R | Knockdown resistance +5% (20%) |
| 23 | U | Sanguine Harvest · **Gorge**: it heals **×1.2** *(sim, 17 November 2026)* what the Bleed dealt |
| 24 | R | Bleed resistance +5% (25%) |
| 25 | U | Blood Strike · **Blood for Blood**: below half HP it costs **no HP** |
| 26 | U | Blood Rush · **Red Wake**: until your next turn, an enemy that attacks you **Bleeds** |
| 27 | R | Knockdown resistance +5% (25%) |
| 28 | U | Crimson Rend · **Arterial**: its Bleed ticks **×1.5** *(sim, 17 November 2026)* |
| 29 | R | Bleed resistance +5% (30%) |
| **30** | P | **Crimson Frenzy**: Bloodlust +1% per **3%** missing, up to **+25%** *(sim, 17 November 2026)*. Poison resistance −5% (−15%) |

### Realm 4: Nascent Soul (Lv 31–40)

| Lv | | Reward |
|---|---|---|
| 31 | N | **Crimson Tide** (damage) |
| 32 | R | Knockdown resistance +5% (30%) |
| 33 | U | Crimson Tide · **Rising Tide**: 160% → **180%** |
| 34 | R | Bleed resistance +5% (35%) |
| 35 | U | Sanguine Harvest · **Long Draught**: cooldown 2 → **1** |
| 36 | U | Coagulate · **Iron Clot**: −60% → **−80%** now *(sim, 17 November 2026)* (spells −40%) |
| 37 | R | Knockdown resistance +5% (35%) |
| 38 | U | Crimson Tide · **Drowning Red**: every enemy it hits is **Drained** |
| 39 | R | Bleed resistance +5% (40%) |
| **40** | P | **Thick Blood**: a **Bleed** on you ticks at **half** *(sim, 17 November 2026: it halved Poison too, before Poison became the weakness)*. Poison resistance −5% (−20%) |

### Realm 5: Soul Transformation (Lv 41–50)

| Lv | | Reward |
|---|---|---|
| 41 | N | **Heart Rupture** (damage) |
| 42 | R | Knockdown resistance +5% (**40%**, cap) |
| 43 | U | Heart Rupture · **Burst Heart**: if it **kills**, you heal **20%** of max HP |
| 44 | R | Bleed resistance +5% (**45%**, cap) |
| 45 | U | Sanguine Harvest · **Feast**: it drinks **every** Bleeding enemy's Bleed, not only its target's |
| 46 | U | Blood Strike · **Thirsting Edge**: **+50%** *(sim, 17 November 2026)* on a **Drained** enemy |
| 47 | U | Heart Rupture · **Ruptured**: on a Bleeding enemy **+200%** *(sim, 17 November 2026)*, not +100% |
| 48 | U | Crimson Tide · **Red Sea**: cooldown 3 → **2** |
| 49 | U | Blood Rush · **Blood Shadow**: cooldown 3 → **2** |
| **50** | P | **Blood Monarch**: Bloodlust can rise **+15%** *(sim, 17 November 2026)* higher (was every price −30%: worth little once the prices were small). Poison resistance −5% (−25%) |

### Realm 6: Ascension (Lv 51–60)

| Lv | | Reward |
|---|---|---|
| 51 | N | **Blood Demon Form** (utility) |
| 52 | U | Blood Demon Form · **Long Hunger**: lasts **4** rounds |
| 53 | U | Coagulate · **Undying Clot**: while Coagulated you **can't drop below 1 HP** |
| 54 | U | Crimson Rend · **Ceaseless Rending**: cooldown 1 → **0** |
| 55 | U | Heart Rupture · **Heart Burst**: 550% → **650%** *(sim, 17 November 2026)* |
| 56 | U | Crimson Tide · **Red Flood**: 180% → **260%** |
| 57 | U | Sanguine Harvest · **Blood Banquet**: it heals **×2** what the Bleed dealt |
| 58 | U | Blood Strike · **Blood Rain**: it **always** Bleeds |
| 59 | U | Blood Demon Form · **Sea of Blood**: while it lasts, Bloodlust can rise **+20%** higher |
| **60** | P | **Blood Ancestor** (title): your damage **+15%**. Poison resistance −5% (**−30%**) |

## Against the budget (as learned)

| Skill | Kind | AP | Price | One enemy | Several enemies | Notes |
|---|---|---|---|---|---|---|
| Blood Strike | Damage | 1 | 1% | 120% (+Bleed chance) | — | 20% over the budget, paid in HP |
| Crimson Rend | Damage | 2 | 2.5% | 250% + Bleed | — | The Bleed adds about 60% over 3 turns |
| Sanguine Harvest | Damage | 2 | 2% | 160% + the Bleed at once | — | Under the budget, for the heal |
| Crimson Tide | Damage | 3 | 4% | 160% + Bleed | 160% + Bleed each | The group skill |
| Heart Rupture | Damage | 4 | 5% | 550–650% | — | +100% on a Bleeding enemy (+200% from Lv 47) |
| Coagulate | Defense | 1 | — | — | — | −60% now, a third later: −40% in all, half of it put off |
| Blood Rush | Movement | 1 | 2% | — | — | Acts first; the next price is free |
| Blood Demon Form | Utility | 2 | 8% | — | — | Free prices, full Bloodlust, healing Bleeds for 3 rounds |

## How a Blood cultivator fights

- **Open, then drink.** Crimson Rend and Blood Strike open Bleeds; Sanguine Harvest drinks them back as HP; Heart Rupture lands on a Bleeding enemy.
- **Sink to rise.** Every price paid and every wound taken makes it hit harder; Coagulate buys time to strike back.
- **Starve the healers.** Drained halves the healing on a Water cultivator, a Corpse cultivator's Devour, an Iron Body's Rebound heal, and every pill.
- **In a party:** a frontline striker whose Drained cuts an enemy healer's work for everyone; its own healing is only its own.
- **Weakness:** **Poison** (−30% by Lv 60). **Spear** beats it in every band: Spear Wall strikes back at each attack, and Blood attacks in many small cuts. **Saber** beats it too: its Sunder breaks the heavy armour Blood leans on.

## How it differs from the other arts

| | Fire | Iron Body | Water | Blood |
|---|---|---|---|---|
| Its mechanic | Heat, which burns its owner past the line | Tempering, filled by damage taken | The Spring, filled by Water damage dealt | **the Blood Price**: HP paid for every skill; more damage the more HP is gone |
| Its healing | — | Rebound | Spring heals, shields | **drinking Bleeds** |
| Its role | damage over time | tank | healer | **berserker** |
| Its status | Burn | Taunt, Stun | Wet, Slow | **Drained**, Bleed |

## In the simulation (17 November 2026)

Duels, Blood's win rate, 300 fights a pair (`../sim-reports/blood-bands.md`):

| Lv | Thunder | Spear | Corpse | Shadow | Water | Iron Body | Fire | Fist | Ice | Saber | Sword | Power |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 5 | 62% | **23%** | 70% | 36% | 59% | 44% | 78% | 39% | 65% | 32% | 59% | 51% |
| 15 | 71% | **8%** | 53% | 23% | 59% | 48% | 80% | 52% | 67% | 15% | 62% | 55% |
| 25 | 70% | **14%** | 48% | 34% | 65% | 77% | 75% | 44% | 74% | 32% | 74% | 61% |
| 35 | 55% | **6%** | 58% | 27% | 80% | 80% | 73% | 41% | 64% | 31% | 62% | 59% |
| 45 | 42% | **0%** | 66% | 24% | 60% | 70% | 76% | 44% | 63% | 23% | 60% | 56% |
| 55 | 41% | **3%** | 59% | 15% | 85% | 56% | 70% | 39% | 71% | 20% | 62% | 55% |

- **Against Thunder and Corpse it is in range** (41–71%) in every band.
- **Spear beats it in every band (0–23%)**: Spear Wall strikes first at every attack, and Blood attacks in many 1-AP cuts (Fist has the same trouble, 31% at Lv 5). The rules accept Spear as a counter from Lv 35; **below Lv 35 it's outside them**, and the decision is the user's. No Blood number moved it without breaking the rest: Physique, Vitality and Agility builds lifted it to 26–38% at Lv 5 at the cost of Corpse and Fire (83–92%).
- **Power 51–61%**, a touch above the baseline's 49–58%.
- **Saber beats it** (15–34%), as it does Iron Body: its Sunder breaks the heavy armour.
- The planner values Blood Demon Form and Blood Rush by what they save later (`resource`); it never cast the form before.
- Not checked in parties or against groups: Crimson Tide is seldom used in duels (0.1 a fight).
