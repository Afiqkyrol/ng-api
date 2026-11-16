# Ice Arts: Draft v0.3

Qi side, element **Ice**, rare root. Attack: **spell** (Essence + focus), Ice damage. Role: **the freezer**: control by cold. Every Ice spell leaves **Chill** on an enemy; Chill stiffens it and, built up, **Freezes** it. A frozen enemy acts with half a turn and can't dodge, and a physical blow **shatters** it. All numbers are placeholders for the simulation.

- **Stat split** in the live game (the pre-v0.5 engine, `branches.json`; the battle5 simulation uses its own builds): **2 Essence, 2 Divine Sense**.

v0.3 (17 November 2026): built into the battle simulation and tuned for duels band by band against the baseline arts (`../sim-reports/ice-bands.md`); tuned values are marked. The big ones: **Thawed** (new: a fighter just out of a Freeze gains no Chill for a turn) and Frozen at **−1 AP**: at first Ice froze its enemy every single turn and won 74–82%. Parties not yet checked.

v0.2 (17 November 2026) was designed fresh on the v0.5 rules (`../02-stats.md`), not on v0.1 (in git history). Eight battle skills at Lv 1, 3, 8, 11, 21, 31, 41, 51 (**5 damage, 1 movement, 1 defense, 1 utility**), every other level an upgrade, a resistance or a passive, and a mechanic of its own: **Chill → Frozen**. It's tuned against the baseline arts (Thunder, Spear, Corpse) and never changes them (`../01-paths-and-branches.md`, Balance baseline). Checked against every art already made for copied effects (`lightning.md`, The rules every art follows); where an effect has the shape of another element's (a burst that consumes stacks, an area spell), it carries Ice's own status, Chill.

**No weapon of its own** (a design rule for later combination skills, 17 November 2026): Ice is spells only: needles, hail, storms, mirrors of ice. A spear of ice or a frozen fist belongs to a future combination skill (Ice with Spear, Ice with Fist), not to this art.

## Chill and Frozen

Thunder's Charge builds on the enemies and is spent for damage; Ice's Chill builds on the enemies and **turns into a status**: Frozen.

- **Chill** is a count on an enemy, **0–5**. Every Ice skill that lands adds Chill (Frost Needle +1, Hailstorm +1 to each …).
- **Each Chill** slows the cold body: the enemy's **armour regenerates 2% less** of its max a turn per Chill (15% → 5% at 5).
- At the end of each of the enemy's turns its Chill **thaws by 1**.
- **At 5 Chill the enemy Freezes** (lowered by Freeze resistance): its Chill drops to 0 and it is **Frozen**.
- When the Frozen ends the enemy is **Thawed** until the end of its next turn: it **gains no Chill** *(sim, 17 November 2026)*. A Frozen enemy gains none either. So a Freeze can come at most every other turn.

## Statuses it uses

| Status | What it does (placeholder) |
|---|---|
| **Chill** | A count, 0–5: −2% armour regeneration each; at 5, Freeze. First used here |
| **Thawed** | Just out of a Freeze: gains no Chill until the end of its next turn *(sim, 17 November 2026)* |
| **Frozen** | On its next turn the target **loses 1 AP** *(sim, 17 November 2026)* (Deep Freeze: 2), it **can't dodge** until that turn ends, and its armour **doesn't regenerate**. Lowered by Freeze resistance (when it would Freeze). A physical hit **shatters** it (below). First used here |

## Reactions

| Reaction | Trigger | Effect | With |
|---|---|---|---|
| **Shatter** | A **physical** hit on a **Frozen** target | **×2** damage; the Frozen ends (`../05-combat.md`) | any Body art |
| **Melt** | A **Fire** hit on a **Frozen** target | **×1.5** damage; the Frozen ends | Fire |
| **Flash Freeze** | An **Ice** hit on a **Wet** target | The Wet ends and the target gets **+2 Chill** | Water |

## Resistances it gives

| | Levels | Total |
|---|---|---|
| **Ice resistance** +5% | 2, 7, 14, 19, 24, 29, 34, 39, 44 | **45%** (the art's cap) |
| **Freeze resistance** +5% | 5, 12, 17, 22, 27, 32, 37, 42 | **40%** (the art's cap) |
| **Fire resistance** −5% (its weakness) | 10, 20, 30, 40, 50, 60 | **−30%** |

## The battle skills (as learned)

| Lv | Skill | Kind | AP | Cooldown | Effect |
|---|---|---|---|---|---|
| **1** | **Frost Needle** | Damage | 1 | — | **90%** to one enemy, **+1 Chill** |
| **3** | **Hailstorm** | Damage | 2 | 1 | **70%** to **every enemy**, **+1 Chill** each |
| **8** | **Ice Mirror** | Defense | 2 | 3 | Until your next turn, the **first single-target attack** on you **freezes in the mirror**: it deals nothing, and the attacker gets **+2 Chill** |
| **11** | **Glacial Slide** | Movement | 1 | 3 | You skate away: until your next turn **+25% dodge**, and an enemy that **misses** you gets **+2 Chill** |
| **21** | **Frost Shatter** | Damage | 3 | 3 | **160%** *(sim, 17 November 2026)* to one enemy; on a **Frozen** enemy **×2**, and the Frozen ends (Ice breaking its own ice) |
| **31** | **Blizzard** | Damage | 3 | 4 | **220%** *(sim, 17 November 2026)* to **every enemy**, **+1 Chill** each |
| **41** | **Absolute Zero** | Damage | 4 | 4 | **400%** to one enemy, **+50% per Chill** on it (the Chill is spent); usable at any Chill |
| **51** | **Eternal Winter** | Utility | 3 | 6 | For **3 rounds**: every enemy gets **+1 Chill** at the start of its turn, and Chill **doesn't thaw** |

## Every level

**N** = new battle skill · **U** = upgrade (named, changing what the skill does) · **R** = resistance · **P** = passive

### Realm 1: Qi Condensation (Lv 1–10)

| Lv | | Reward |
|---|---|---|
| 1 | N | **Frost Needle** (damage) |
| 2 | R | Ice resistance +5% (5%) |
| 3 | N | **Hailstorm** (damage) |
| 4 | U | Frost Needle · **Biting Cold**: on an enemy at **3+ Chill**, it adds **2** Chill |
| 5 | R | Freeze resistance +5% (5%) |
| 6 | U | Hailstorm · **Heavy Hail**: 70% → **75%** *(sim, 17 November 2026)* |
| 7 | R | Ice resistance +5% (10%) |
| 8 | N | **Ice Mirror** (defense) |
| 9 | U | Ice Mirror · **Lingering Frost**: the attacker it stops gets **3 Chill**, not 2 *(sim, 17 November 2026)* (holding for two attacks won 65–75%) |
| **10** | P | **Frostbite** (title: Ice Cultivator): your Ice hits deal **+3% per Chill** *(sim, 17 November 2026)* on the target. Fire resistance −5% (−5%) |

### Realm 2: Foundation Establishment (Lv 11–20)

| Lv | | Reward |
|---|---|---|
| 11 | N | **Glacial Slide** (movement) |
| 12 | R | Freeze resistance +5% (10%) |
| 13 | U | Frost Needle · **Splinter**: **+50%** on a **Frozen** enemy |
| 14 | R | Ice resistance +5% (15%) |
| 15 | U | Glacial Slide · **Black Ice**: a miss gives **3** Chill, not 2 |
| 16 | U | Hailstorm · **Whiteout**: an enemy it hits at **3+ Chill** has **−10%** hit chance until its turn ends |
| 17 | R | Freeze resistance +5% (15%) |
| 18 | U | Ice Mirror · **Mirror Freeze**: an attacker already at **3+ Chill** is **Frozen** at once |
| 19 | R | Ice resistance +5% (20%) |
| **20** | P | **Deep Freeze**: your Frozen costs **2 AP**, not 1 *(sim, 17 November 2026)*. Fire resistance −5% (−10%) |

### Realm 3: Core Formation (Lv 21–30)

| Lv | | Reward |
|---|---|---|
| 21 | N | **Frost Shatter** (damage) |
| 22 | R | Freeze resistance +5% (20%) |
| 23 | U | Frost Shatter · **Splinter Storm**: shattering a Frozen enemy throws shards at **every other enemy** for **50%** and **+1 Chill** |
| 24 | R | Ice resistance +5% (25%) |
| 25 | U | Frost Needle · **Permafrost**: your Chill thaws **0.75** a turn, not 1 *(sim, 17 November 2026)* |
| 26 | U | Glacial Slide · **Ice Path**: cooldown 3 → **2** |
| 27 | R | Freeze resistance +5% (25%) |
| 28 | U | Frost Shatter · **Refreeze**: an enemy it shatters keeps **3 Chill** |
| 29 | R | Ice resistance +5% (30%) |
| **30** | P | **Frozen Core**: **Frozen** enemies take **+20%** from your Ice. Fire resistance −5% (−15%) |

### Realm 4: Nascent Soul (Lv 31–40)

| Lv | | Reward |
|---|---|---|
| 31 | N | **Blizzard** (damage) |
| 32 | R | Freeze resistance +5% (30%) |
| 33 | U | Blizzard · **Endless Snow**: the storm lingers **2 rounds**: each enemy gets **+1 Chill** at the start of its turn |
| 34 | R | Ice resistance +5% (35%) |
| 35 | U | Hailstorm · **Glaze**: **+2 Chill** on each, not 1 |
| 36 | U | Ice Mirror · **Crystal Ward**: cooldown 3 → **2** |
| 37 | R | Freeze resistance +5% (35%) |
| 38 | U | Frost Shatter · **Brittle**: Shatter on an enemy **you** froze is **×2.5**, not ×2 (for your allies' blows too) |
| 39 | R | Ice resistance +5% (40%) |
| **40** | P | **Glacial Body**: you take **−20%** *(sim, 17 November 2026)* damage from **Chilled** enemies. Fire resistance −5% (−20%) |

### Realm 5: Soul Transformation (Lv 41–50)

| Lv | | Reward |
|---|---|---|
| 41 | N | **Absolute Zero** (damage) |
| 42 | R | Freeze resistance +5% (**40%**, cap) |
| 43 | U | Absolute Zero · **Stillness**: on a **Frozen** enemy, it stays Frozen **one more turn** |
| 44 | R | Ice resistance +5% (**45%**, cap) |
| 45 | U | Blizzard · **Polar Storm**: 220% → **340%** *(sim, 17 November 2026)* |
| 46 | U | Glacial Slide · **Frost Trail**: the slide gives **every enemy +1 Chill** |
| 47 | U | Frost Needle · **Ice Hail**: **+2 Chill**, not 1 |
| 48 | U | Absolute Zero · **Cold Snap**: cooldown 4 → **3** |
| 49 | U | Ice Mirror · **Frozen Tomb**: the attacker it stops is **Frozen** at once |
| **50** | P | **Endless Winter**: enemies Freeze at **4 Chill**, not 5. Fire resistance −5% (−25%) |

### Realm 6: Ascension (Lv 51–60)

| Lv | | Reward |
|---|---|---|
| 51 | N | **Eternal Winter** (utility) |
| 52 | U | Eternal Winter · **Ice Age**: lasts **4** rounds |
| 53 | U | Frost Shatter · **Diamond Dust**: cooldown 3 → **2** |
| 54 | U | Hailstorm · **Hailfall**: 75% → **130%** |
| 55 | U | Absolute Zero · **Zero Point**: **+70%** per Chill, not +50% |
| 56 | U | Blizzard · **White Death**: while Endless Snow lingers, each enemy also takes **30%** Ice at the start of its turn |
| 57 | U | Glacial Slide · **Skate**: cooldown 2 → **1** |
| 58 | U | Ice Mirror · **Hall of Mirrors**: it holds for **two** attacks |
| 59 | U | Eternal Winter · **Frozen Throne**: while it lasts, a Frozen enemy loses its **whole** turn |
| **60** | P | **Winter Sovereign** (title): your Ice damage **+15%**. Fire resistance −5% (**−30%**) |

## Against the budget (as learned)

| Skill | Kind | AP | One enemy | Several enemies | Notes |
|---|---|---|---|---|---|
| Frost Needle | Damage | 1 | 90% + Chill | — | The filler |
| Hailstorm | Damage | 2 | 70% | 70% each | Under budget on one; Chill on all |
| Frost Shatter | Damage | 3 | 160% (320% Frozen) | — | Pays off a Freeze |
| Blizzard | Damage | 3 | 220% | 220% each | The group skill |
| Absolute Zero | Damage | 4 | 400–650% | — | Only as strong as the Chill it spends |
| Ice Mirror | Defense | 2 | — | — | Stops one attack outright |
| Glacial Slide | Movement | 1 | — | — | Dodge, and Chill on the misses |
| Eternal Winter | Utility | 3 | — | — | 3 rounds of Chill that only grows |

Its damage on paper is the lowest of the Qi arts; the Freeze (an AP off an enemy's turn, no dodge, no armour regeneration) is where it catches up.

## How an Ice cultivator fights

- **Chill, Freeze, break.** Frost Needle and Hailstorm build Chill; at 5 the enemy Freezes; Frost Shatter (or an ally's physical blow) breaks it for double.
- **Take the enemy's turn apart.** A Frozen enemy has 3 AP (2 with Deep Freeze); Ice Mirror stops its best blow.
- **In a party:** the setter. Freeze the biggest threat and let a Spear, Fist or Iron Body ally shatter it; Flash Freeze with a Water ally.
- **Weakness:** **Fire** (−30% by Lv 60, and Melt ends its Frozen), and enemies with Freeze resistance.

## How it differs from the other arts

| | Thunder | Fire | Fist | Ice |
|---|---|---|---|---|
| Its mechanic | Charge on the enemies, spent for damage | Heat on you | Combo inside one turn | **Chill** on the enemies, becoming **Frozen** |
| Its status | Paralyze | Burn | Dazed, Sealed | **Chill, Frozen** |
| What it takes from the enemy | AP (Paralyze) | HP over time | hit chance (Daze) | **AP, dodge and armour regeneration** (Frozen) |

## In the simulation (17 November 2026)

Duels, Ice's win rate, 300 fights a pair (`../sim-reports/ice-bands.md`):

| Lv | Thunder | Spear | Corpse | Shadow | Water | Iron Body | Fire | Fist | Power |
|---|---|---|---|---|---|---|---|---|---|
| 5 | 56% | 57% | 53% | 47% | 61% | 57% | 59% | 28% | 53% |
| 15 | 66% | 58% | 66% | 41% | 62% | 31% | 55% | 36% | 56% |
| 25 | **71%** | 46% | 59% | 38% | 75% | 54% | 52% | 31% | 59% |
| 35 | 66% | 41% | 43% | 40% | 61% | 53% | 26% | 26% | 53% |
| 45 | 44% | 56% | 64% | 25% | 53% | 48% | 33% | 24% | 53% |
| 55 | **72%** | 51% | 55% | 21% | 74% | 29% | 16% | 19% | 53% |

- **Against the baseline arts it's in range** (41–72%; Thunder at the edge at Lv 25 and 55, where no Ice lever moved it without sinking Spear and Corpse), and its power sits at 53–59%.
- **Fire beats it from Lv 35** (16–33%): its designed weakness (−30% Fire, and Melt).
- **Fist and Shadow beat it** (19–41%): fast physical attackers that a 1-AP Freeze barely slows. Not baseline arts, left as they are.
- The planner now knows that **Ice Mirror** stops whole attacks; before that it never cast it.

## Open questions

- **Frozen and Paralyze both take AP**: Frozen also takes dodge and armour regeneration and can be shattered; watch that it doesn't read as the same thing.
- **Shatter** only pays off with a physical ally: in duels Frost Shatter is Ice's own way to break it.
