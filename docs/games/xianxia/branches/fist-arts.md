# Fist Arts: Draft v0.3

Body side, the bare hands as the art. Attack: **physical** (Strength + fist wraps, no piercing of their own). Role: **the combo fighter**: many cheap strikes in one turn, each one feeding the next, closed by a finisher that spends the chain. All numbers are placeholders for the simulation.

- **Stat split** in the live game (the pre-v0.5 engine, `branches.json`; the battle5 simulation uses its own builds): **2 Physique, 2 Agility**.

v0.3 (17 November 2026): built into the battle simulation and tuned for duels band by band against the baseline arts (`../sim-reports/fist-bands.md`); tuned values are marked. Simulated build: Strength 35, Agility 15, Vitality 25, Physique 10, Divine Sense 10, Comprehension 5, heavy armour, fist wraps (a blade's numbers): the agile build was what let it stand against the Spear at Lv 5.

v0.2 (17 November 2026) was designed fresh on the v0.5 rules (`../02-stats.md`), not on v0.1 (in git history). Eight battle skills at Lv 1, 3, 8, 11, 21, 31, 41, 51 (**4 damage, 1 movement, 1 defense, 1 control, 1 utility**), every other level an upgrade, a resistance or a passive, and a mechanic of its own: **Combo**. It's tuned against the baseline arts (Thunder, Spear, Corpse) and never changes them (`../01-paths-and-branches.md`, Balance baseline). Checked against every art already made for copied effects (`lightning.md`, The rules every art follows).

**No element of its own** (a design rule for later combination skills, 17 November 2026): every Fist hit is plain physical, and nothing in the art carries an element or an element's status. A fist with fire or a palm with thunder belongs to the **combination skills** that unlock when Fist and an element art both reach a level (as Spear 10 + Fire 10 → Fire Thrust), not to Fist Arts.

## Combo

Spear's Momentum builds on **one mark across turns** and fades when you strike elsewhere; Fire's Heat builds across turns and burns you. Fist's Combo lives **inside one turn**: it's the rhythm of the strikes you throw right now, and it's gone when the turn ends.

- **Combo** is a count on you, **0–6** (Flow State: 8; Grandmaster's Flow: 10). It starts every turn at **0**.
- **Every Fist skill that lands adds 1 Combo**, or **2** if it's a **different skill** from the one you used just before (Jab → Palm → Jab chains faster than Jab → Jab → Jab).
- **Each Combo** makes your Fist hits **+10%** *(sim, 17 November 2026)* (Unbroken Rhythm: +11%).
- **Dragon Rising spends it**; at the **end of your turn it's gone** (Body of Flow keeps half; Endless Combo keeps it all for a while).
- Flowing Block and Weaving Step **bank** Combo for the start of your next turn: the only way to begin a turn mid-chain.

So Fist wants 1-AP skills, varied, four a turn, then a finisher: the turn is the combo.

## Statuses it uses

| Status | What it does (placeholder) |
|---|---|
| **Dazed** | Until the end of its next turn: **−20% hit chance** and its hits **can't crit**. Lowered by Daze resistance. First used here |
| **Sealed** | Its meridians are struck shut: on its next turn it can use **only 1-AP skills** (and Guard). First used here |
| **Knockdown** | **−1 AP** next turn and no dodge until then (`spear.md`) |

## Resistances it gives

| | Levels | Total |
|---|---|---|
| **Knockdown resistance** +5% | 2, 7, 14, 19, 24, 29, 34, 39, 44 | **45%** (the art's cap): light on the feet |
| **Daze resistance** +5% | 5, 12, 17, 22, 27, 32, 37, 42 | **40%** (the art's cap) |
| **Poison resistance** −5% (its weakness) | 10, 20, 30, 40, 50, 60 | **−30%**: open meridians draw poison in |

## The battle skills (as learned)

| Lv | Skill | Kind | AP | Cooldown | Effect |
|---|---|---|---|---|---|
| **1** | **Jab** | Damage | 1 | — | **85%** *(sim, 17 November 2026)* to one enemy |
| **3** | **Palm Strike** | Damage | 1 | 1 | **100%** to one enemy, **25%** Daze |
| **8** | **Flowing Block** | Defense | 1 | 2 | Until your next turn, the **first attack** on you is **parried**: **−60%** damage. Your next turn starts with **+2 Combo** if it parried |
| **11** | **Weaving Step** | Movement | 1 | 3 | Until your next turn: **+20% dodge**, and **each attack that misses you banks 1 Combo** for your next turn |
| **21** | **Hundred Fists** | Damage | 2 | 2 | **4 strikes** of **35%** at one enemy; **each strike that lands adds 1 Combo** (and gets the Combo bonus so far) |
| **31** | **Dragon Rising** | Damage | 3 | 3 | **Spend all Combo**: **200%** to one enemy **+40% per Combo** spent; at **5+ Combo** it **Knocks down** (certain) |
| **41** | **Meridian Seal** | Control | 2 | 4 | **150%** to one enemy, and it's **Sealed** on its next turn |
| **51** | **Endless Combo** | Utility | 3 | 6 | For **3 rounds**, your Combo **doesn't end** with your turn (it carries over, up to its most) |

## Every level

**N** = new battle skill · **U** = upgrade (named, changing what the skill does) · **R** = resistance · **P** = passive

### Realm 1: Qi Condensation (Lv 1–10)

| Lv | | Reward |
|---|---|---|
| 1 | N | **Jab** (damage) |
| 2 | R | Knockdown resistance +5% (5%) |
| 3 | N | **Palm Strike** (damage) |
| 4 | U | Jab · **Opening Jab**: the **first Jab** of your turn adds **+2 Combo** |
| 5 | R | Daze resistance +5% (5%) |
| 6 | U | Palm Strike · **Rattling Palm**: **+30%** on a **Dazed** enemy |
| 7 | R | Knockdown resistance +5% (10%) |
| 8 | N | **Flowing Block** (defense) |
| 9 | U | Flowing Block · **Redirect**: the attacker you parry is **Dazed** |
| **10** | P | **Flow State** (title: Fist Cultivator): Combo holds up to **8**. Poison resistance −5% (−5%) |

### Realm 2: Foundation Establishment (Lv 11–20)

| Lv | | Reward |
|---|---|---|
| 11 | N | **Weaving Step** (movement) |
| 12 | R | Daze resistance +5% (10%) |
| 13 | U | Jab · **Snap Jab**: 85% → **95%** *(sim, 17 November 2026)* |
| 14 | R | Knockdown resistance +5% (15%) |
| 15 | U | Weaving Step · **Counter Stance**: an attack that **misses** you is answered: you strike the attacker for **50%** |
| 16 | U | Palm Strike · **Inner Force**: **half** of Palm Strike's damage goes **straight to HP** |
| 17 | R | Daze resistance +5% (15%) |
| 18 | U | Flowing Block · **Iron Wrist**: it parries the first **two** attacks |
| 19 | R | Knockdown resistance +5% (20%) |
| **20** | P | **Unbroken Rhythm**: each Combo **+11%**, not +10% *(sim, 17 November 2026)*. Poison resistance −5% (−10%) |

### Realm 3: Core Formation (Lv 21–30)

| Lv | | Reward |
|---|---|---|
| 21 | N | **Hundred Fists** (damage) |
| 22 | R | Daze resistance +5% (20%) |
| 23 | U | Hundred Fists · **Thousand Hands**: **6** strikes, not 4 |
| 24 | R | Knockdown resistance +5% (25%) |
| 25 | U | Palm Strike · **Shock Palm**: a Palm Strike that **crits** Knocks down |
| 26 | U | Weaving Step · **Ghost Steps**: cooldown 3 → **2** |
| 27 | R | Daze resistance +5% (25%) |
| 28 | U | Jab · **Setup Jab**: a Jab on a **Dazed** enemy adds **+2 Combo** more |
| 29 | R | Knockdown resistance +5% (30%) |
| **30** | P | **Seamless Flow**: every turn starts with **+1 Combo** *(sim, 17 November 2026)* (+2 gave 76% power at Lv 35). Poison resistance −5% (−15%) |

### Realm 4: Nascent Soul (Lv 31–40)

| Lv | | Reward |
|---|---|---|
| 31 | N | **Dragon Rising** (damage) |
| 32 | R | Daze resistance +5% (30%) |
| 33 | U | Dragon Rising · **Soaring Dragon**: spending **6+ Combo**, it's a **certain crit** |
| 34 | R | Knockdown resistance +5% (35%) |
| 35 | U | Hundred Fists · **Pummel**: each strike on a **Knocked-down** enemy **+25%** |
| 36 | U | Flowing Block · **Yielding Flow**: a parried attack deals **−80%**, not −60% |
| 37 | R | Daze resistance +5% (35%) |
| 38 | U | Palm Strike · **Echo Palm**: the inner force strikes **again** at the start of the target's next turn, for half, straight to HP |
| 39 | R | Knockdown resistance +5% (40%) |
| **40** | P | **Body of Flow**: at the end of your turn **a quarter** of your Combo stays *(sim, 17 November 2026)* (half gave 79% power at Lv 45). Poison resistance −5% (−20%) |

### Realm 5: Soul Transformation (Lv 41–50)

| Lv | | Reward |
|---|---|---|
| 41 | N | **Meridian Seal** (control) |
| 42 | R | Daze resistance +5% (**40%**, cap) |
| 43 | U | Meridian Seal · **Deep Seal**: Sealed for **2** turns |
| 44 | R | Knockdown resistance +5% (**45%**, cap) |
| 45 | U | Dragon Rising · **Rising Tide**: **+45%** *(sim, 17 November 2026)* per Combo, not +40% |
| 46 | U | Weaving Step · **Flowing Counter**: Counter Stance strikes for **100%** |
| 47 | U | Jab · **Blur**: every Jab adds **1 more Combo** *(sim, 17 November 2026)* (was: the first Jab each turn free, an extra action every turn: 86% power at Lv 55) |
| 48 | U | Meridian Seal · **Severed Flow**: a **Sealed** enemy takes **+20%** from your Fist hits |
| 49 | U | Hundred Fists · **Rhythm Break**: if it brings you to your **most Combo**, the target is **Dazed** |
| **50** | P | **Grandmaster's Flow**: Combo holds up to **10**. Poison resistance −5% (−25%) |

### Realm 6: Ascension (Lv 51–60)

| Lv | | Reward |
|---|---|---|
| 51 | N | **Endless Combo** (utility) |
| 52 | U | Endless Combo · **Eternal Rhythm**: lasts **4** rounds |
| 53 | U | Palm Strike · **Heart-Shaking Palm**: **all** of Palm Strike goes straight to HP |
| 54 | U | Flowing Block · **Perfect Parry**: a parried attack deals **nothing** |
| 55 | U | Dragon Rising · **Dragon's Return**: after it, you **keep 2 Combo** |
| 56 | U | Hundred Fists · **Ten Thousand Fists**: **8** strikes |
| 57 | U | Meridian Seal · **Total Seal**: cooldown 4 → **3** |
| 58 | U | Weaving Step · **Untouchable**: +20% → **+35%** dodge |
| 59 | U | Endless Combo · **Limitless**: while it lasts, Combo has **no cap** |
| **60** | P | **Fist Saint** (title): your Fist hits **+15%**. Poison resistance −5% (**−30%**) |

## Against the budget (as learned)

| Skill | Kind | AP | One enemy | Notes |
|---|---|---|---|---|
| Jab | Damage | 1 | 85% | Under budget alone; it's the chain's link |
| Palm Strike | Damage | 1 | 100% | Daze; cooldown 1, so it alternates with Jab |
| Hundred Fists | Damage | 2 | 4 × 35% = 140% | +4 Combo in one skill |
| Dragon Rising | Damage | 3 | 200% + 40% a Combo | Only as strong as the chain before it |
| Meridian Seal | Control | 2 | 150% | Shuts the enemy's big skills for a turn |
| Flowing Block | Defense | 1 | — | Parries one attack, banks 2 Combo |
| Weaving Step | Movement | 1 | — | Dodge, and misses bank Combo |
| Endless Combo | Utility | 3 | — | Combo carries over for 3 rounds |

## How a Fist cultivator fights

- **Chain, then finish.** Jab, Palm, Jab, Hundred Fists: vary the skills, stack Combo, and close with Dragon Rising before the turn ends and the chain is lost.
- **Bank for the next turn.** Flowing Block and Weaving Step end a turn cheaply and start the next one mid-chain.
- **Shut the big hitters.** Meridian Seal keeps an enemy to 1-AP skills for a turn: no Lightning Bolt, no Dragon Piercer.
- **Weakness:** **Poison** (−30% by Lv 60), and anything that ends a turn early: Paralyze and Knockdown cost the AP its chain is built from.

## How it differs from the other arts

| | Spear | Fire | Shadow | Fist |
|---|---|---|---|---|
| Its mechanic | Momentum, on one mark, across turns | Heat, across turns, burns you | Hidden, a state you enter | **Combo**, built inside one turn, gone at its end |
| Its role | duelist | burner | assassin | **combo fighter** |
| It wants | to keep hitting one enemy | to ride the Heat line | not to be seen | **many cheap, varied strikes a turn** |

## In the simulation (17 November 2026)

Duels, Fist's win rate, 300 fights a pair (`../sim-reports/fist-bands.md`):

| Lv | Thunder | Spear | Corpse | Shadow | Water | Iron Body | Fire | Power |
|---|---|---|---|---|---|---|---|---|
| 5 | 69% | 31% | 70% | 41% | 70% | 52% | 70% | 60% |
| 15 | 70% | 27% | 68% | 26% | 64% | 35% | 73% | 58% |
| 25 | **75%** | 35% | 55% | 35% | 81% | 65% | 85% | 67% |
| 35 | **84%** | 26% | 52% | 28% | 89% | 82% | 82% | 70% |
| 45 | 63% | 51% | **21%** | 44% | 84% | 80% | 87% | 70% |
| 55 | **73%** | 58% | 36% | 33% | 89% | 73% | 78% | 71% |

- **Spear and Corpse are in range** except Corpse at Lv 45 (21%: its puppets and Puppet Swap soak a single-target chain; nothing in Fist's levels 36–45 moved it) and Spear at Lv 15 and 35 (26–27%, the accepted Spear counter to Body arts).
- **Thunder runs high from Lv 25 (73–84%)**: Thunder misses often against Fist's Agility and Daze and is weak to physical damage at the top (Shadow beats it 74% at Lv 55). No Fist lever in those bands moved it without sinking Spear and Corpse.
- **Power 58–71%**, at or a little above the baseline arts (45–72%).
- **Hardly used by the AI:** Endless Combo, Limitless and Ten Thousand Fists made no difference when turned off; the planner finishes its chain inside the turn.
