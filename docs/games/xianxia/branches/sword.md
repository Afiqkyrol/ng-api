# Sword Arts: Draft v0.2

Qi side, sword cultivation: the cultivator doesn't swing a sword, it **commands flying swords** with its spirit. Attack: **spell** (Essence + focus), **Sword** damage (a type of its own, met by spell armour and Sword resistance). Role: **the sword commander**: a set of swords that guard you while they're near and wound the enemy while they're in it. All numbers are placeholders for the simulation.

- **Stat split** in the live game (the pre-v0.5 engine, `branches.json`; the battle5 simulation uses its own builds): **2 Essence, 1 Physique, 1 Agility**.

v0.2 (17 November 2026) is designed fresh on the v0.5 rules (`../02-stats.md`), not on v0.1 (in git history), built into the battle simulation and tuned for duels band by band against the baseline arts (`../sim-reports/sword-bands.md`). Eight battle skills at Lv 1, 3, 8, 11, 21, 31, 41, 51 (**5 damage, 1 movement, 1 defense, 1 utility**), every other level an upgrade, a resistance or a passive, and a mechanic of its own: **the flying swords**. It's tuned against the baseline arts (Thunder, Spear, Corpse) and never changes them (`../01-paths-and-branches.md`, Balance baseline). Checked against every art already made for copied effects (`lightning.md`, The rules every art follows).

**Elementless, on purpose:** the swords carry no fire, frost or thunder of their own. A flaming or freezing flying sword is left to a future **combination skill** (Sword with an element art, both at a level), not built into this art.

## The flying swords

Corpse's puppets are fighters that stand and take blows; Spear's Momentum and Fist's Combo are counts that build from hitting. Sword's swords are **a fixed set of objects that move between two places**, and where they are decides what they do.

- You hold **3 swords** (Sword Cultivator, Lv 10: **4**; Sword Sovereign, Lv 60: **5**). They start each fight **aloft**.
- **Aloft** (around you): each sword **guards** you: **−2.5% damage taken** per sword aloft (Aloft Guard, Lv 30: −4%) *(sim, 17 November 2026: designed −5%, which with 3 swords was a 15% edge on every exchange and won 90% at Lv 5)*.
- **Embedded** (in an enemy, its **host**): Flying Sword and Sword Rain send swords into enemies, where they **stay**. Each sword in a host makes your Sword hits on it **+5%** (Deep Bite, Lv 16: +7%) *(sim)*.
- **Sword Recall** tears every embedded sword out of its host, striking it on the way, and they fly back aloft. A host that falls drops your swords, which fly back aloft.
- So every sword is either guarding you or wounding an enemy, never both: send them out to press, call them back to strike and to guard.

## Statuses it uses

| Status | What it does (placeholder) |
|---|---|
| **Bleed** | 3 turns, straight to HP (`spear.md`); Sword's Bleed is 20% of your spell attack a turn |
| **Exposed** | Can't dodge, and crits on it deal +20% (`shadow.md`) |

## Resistances it gives

| | Levels | Total |
|---|---|---|
| **Sword resistance** +5% | 2, 7, 14, 19, 24, 29, 34, 39, 44 | **45%** (the art's cap) |
| **Bleed resistance** +5% | 5, 12, 17 | **15%** |
| **Poison resistance** +5% | 22, 27, 32, 37, 42 (and +10% at Lv 40, Tempered Edge) | **35%** *(sim, 17 November 2026: the art's second resistance is split. Corpse's poison won 86–98% from Lv 35 without Poison resistance, and lost 96% at Lv 15–25 with it from the start)* |
| **Fire resistance** −5% (its weakness) | 10, 20, 30, 40, 50, 60 | **−30%**: fire softens the blade |

## The battle skills (as learned)

| Lv | Skill | Kind | AP | Cooldown | Effect |
|---|---|---|---|---|---|
| **1** | **Sword Qi Slash** | Damage | 1 | — | **87.5%** to one enemy *(sim, 17 November 2026; designed 100%)* |
| **3** | **Flying Sword** | Damage | 1 | — | Needs a sword aloft. **90%** to one enemy, and the sword **embeds** in it |
| **8** | **Sword Recall** | Damage | 2 | 1 | Every embedded sword **tears out** of its host, **50%** each *(sim; designed 60%)*, and flies back aloft |
| **11** | **Sword Flight** | Movement | 1 | 3 | You ride a sword: until your next turn **area attacks can't reach you** |
| **21** | **Sword Rain** | Damage | 3 | 3 | Every sword aloft falls on the enemies, one after another across them (fighters first): **70%** each, and **embeds** where it strikes |
| **31** | **Blade Lotus** | Defense | 2 | 4 | The aloft swords spin into a lotus: until your next turn each sword aloft guards **−8%** more |
| **41** | **Ten Thousand Swords** | Damage | 4 | 4 | Every sword, aloft or embedded, gathers into one great sword: **300% + 60% per sword** to one enemy. It breaks back into its swords, which **embed in that enemy** |
| **51** | **Sword Heart** | Utility | 3 | 6 | For **3 rounds** every sword **counts ×1.3** in everything it does (guard, embed bonus, Recall, Rain, Ten Thousand Swords) *(sim, 17 November 2026; designed ×2, which the AI never cast until it was valued, and then won 76%)* |

## Every level

**N** = new battle skill · **U** = upgrade (named, changing what the skill does) · **R** = resistance · **P** = passive

### Realm 1: Qi Condensation (Lv 1–10)

| Lv | | Reward |
|---|---|---|
| 1 | N | **Sword Qi Slash** (damage) |
| 2 | R | Sword resistance +5% (5%) |
| 3 | N | **Flying Sword** (damage) |
| 4 | U | Sword Qi Slash · **Sword Sense**: on an enemy holding your swords, the Slash **can't be dodged**: the swords guide it |
| 5 | R | Bleed resistance +5% (5%) |
| 6 | U | Flying Sword · **Swift Flight**: 90% → **100%** *(sim; designed 110%)* |
| 7 | R | Sword resistance +5% (10%) |
| 8 | N | **Sword Recall** (damage) |
| 9 | U | Sword Recall · **Tearing Return**: a host that held **2+ swords** **Bleeds** |
| **10** | P | **Sword Cultivator** (title): you hold **4** swords. Fire resistance −5% (−5%) |

### Realm 2: Foundation Establishment (Lv 11–20)

| Lv | | Reward |
|---|---|---|
| 11 | N | **Sword Flight** (movement) |
| 12 | R | Bleed resistance +5% (10%) |
| 13 | U | Sword Qi Slash · **Sword Light**: the Slash also strikes **every other host** of your swords for **30%** |
| 14 | R | Sword resistance +5% (15%) |
| 15 | U | Sword Flight · **Wind Rider**: your next Flying Sword this turn costs **no AP** |
| 16 | U | Flying Sword · **Deep Bite**: each embedded sword's bonus +5% → **+7%** *(sim; designed +15%)* |
| 17 | R | Bleed resistance +5% (**15%**) |
| 18 | U | Sword Recall · **Snaring Return**: a host your swords tear out of is **Exposed** until its next turn *(sim, 17 November 2026; was Returning Guard, the returned swords guarding double, part of a 95% Lv 25)* |
| 19 | R | Sword resistance +5% (20%) |
| **20** | P | **Unbroken Edge**: when a host falls, the swords it held fly back **through another enemy**, **50%** each *(sim, 17 November 2026; was a 5th sword: every sword more raises guard, bonus, Recall and Rain at once, and five won 95% at Lv 25)*. Fire resistance −5% (−10%) |

### Realm 3: Core Formation (Lv 21–30)

| Lv | | Reward |
|---|---|---|
| 21 | N | **Sword Rain** (damage) |
| 22 | R | Poison resistance +5% (5%) |
| 23 | U | Sword Rain · **Storm of Blades**: 70% → **75%** per sword *(sim; designed 90%)* |
| 24 | R | Sword resistance +5% (25%) |
| 25 | U | Flying Sword · **Piercing Flight**: the flying sword **pierces 40%** (straight to HP) |
| 26 | U | Sword Flight · **Cloud Walker**: cooldown 3 → **2** |
| 27 | R | Poison resistance +5% (10%) |
| 28 | U | Sword Recall · **Hundred Returns**: cooldown 1 → **0** |
| 29 | R | Sword resistance +5% (30%) |
| **30** | P | **Aloft Guard**: each sword aloft guards **−4%**, not −2.5% *(sim; designed −7%)*. Fire resistance −5% (−15%) |

### Realm 4: Nascent Soul (Lv 31–40)

| Lv | | Reward |
|---|---|---|
| 31 | N | **Blade Lotus** (defense) |
| 32 | R | Poison resistance +5% (15%) |
| 33 | U | Blade Lotus · **Gathering Petals**: the lotus first **recalls** every embedded sword, as Sword Recall |
| 34 | R | Sword resistance +5% (35%) |
| 35 | U | Sword Rain · **Endless Rain**: each falling sword **cuts through every enemy** on its way to its host (the same % to each) *(sim, 17 November 2026; was cooldown 3 → 2: against a summoner the rain must reach the master)* |
| 36 | U | Sword Qi Slash · **Sword Intent**: **+20%** while **every** sword is aloft |
| 37 | R | Poison resistance +5% (20%) |
| 38 | U | Flying Sword · **Split Flight**: it sends **two** swords, **55%** each *(sim; designed 70%: 140% per AP won 84% at Lv 45)* |
| 39 | R | Sword resistance +5% (40%) |
| **40** | P | **Tempered Edge**: Poison resistance **+10%** *(sim, 17 November 2026; was a 6th sword, which won 84% at Lv 45)*. Fire resistance −5% (−20%) |

### Realm 5: Soul Transformation (Lv 41–50)

| Lv | | Reward |
|---|---|---|
| 41 | N | **Ten Thousand Swords** (damage) |
| 42 | R | Poison resistance +5% (25%, and 35% with Tempered Edge) |
| 43 | U | Ten Thousand Swords · **Return to One**: **+80%** per sword, not +60% |
| 44 | R | Sword resistance +5% (**45%**, cap) |
| 45 | U | Blade Lotus · **Lotus of Ten Petals**: each sword aloft guards **−12%** more, not −8% |
| 46 | U | Sword Recall · **Sword Net**: **55%** per sword, not 50% *(sim; designed 90%)* |
| 47 | U | Sword Flight · **Sky Sword**: while you ride, your Sword hits deal **+20%** |
| 48 | U | Sword Rain · **Heaven Rain**: the **embedded** swords rise and fall again too: every sword joins the rain |
| 49 | U | Ten Thousand Swords · **Unstoppable Edge**: it **can't be dodged** |
| **50** | P | **Sword Body**: your Sword damage **+10%**. Fire resistance −5% (−25%) |

### Realm 6: Ascension (Lv 51–60)

| Lv | | Reward |
|---|---|---|
| 51 | N | **Sword Heart** (utility) |
| 52 | U | Sword Heart · **Boundless Heart**: lasts **4** rounds |
| 53 | U | Sword Qi Slash · **Severing Qi**: **+15%** on a host holding **3+** of your swords *(sim; designed +50%, the largest single cause of a 95% Lv 55)* |
| 54 | U | Flying Sword · **Flash**: a sword that joins **2 others** in its host strikes again for **50%** |
| 55 | U | Sword Recall · **Myriad Return**: Snaring Return's Exposed lasts **2 turns** *(sim, 17 November 2026; was striking the host twice)* |
| 56 | U | Sword Rain · **Rain of Ten Thousand**: **120%** per sword |
| 57 | U | Blade Lotus · **Eternal Lotus**: it spins for **2** turns |
| 58 | U | Ten Thousand Swords · **One Sword, Ten Thousand Forms**: it also strikes every other enemy for **half** |
| 59 | U | Sword Heart · **Sword Immortal's Heart**: Ten Thousand Swords' cooldown **resets** when the heart starts |
| **60** | P | **Sword Sovereign** (title): you hold **5** swords *(sim; designed 7)*. Fire resistance −5% (**−30%**) |

## Against the budget (as learned)

| Skill | Kind | AP | One enemy | Several enemies | Notes |
|---|---|---|---|---|---|
| Sword Qi Slash | Damage | 1 | 87.5% (+5% per sword in it) | — | The filler; the embedded swords make it grow |
| Flying Sword | Damage | 1 | 90–100% | — | Spends a sword's guard to plant it |
| Sword Recall | Damage | 2 | 50% per sword | each host its own | Only as strong as the swords you planted |
| Sword Rain | Damage | 3 | 70% per sword aloft | spread across them | Empties your guard into the enemies |
| Ten Thousand Swords | Damage | 4 | 300% + 60% per sword | — | Then every sword sits in that enemy for a Recall |
| Sword Flight | Movement | 1 | — | — | No area attack reaches you for a round |
| Blade Lotus | Defense | 2 | — | — | −8% more per sword aloft for a round |
| Sword Heart | Utility | 3 | — | — | Every sword ×1.3 for 3 rounds |

## How a Sword cultivator fights

- **Plant, press, recall.** Flying Sword plants a sword in the enemy; Slashes grow stronger with each one in it; Recall tears them all out and brings the guard back.
- **Guard or wound, never both.** Swords aloft cut what you take; swords in the enemy cut what it can take. Sword Rain and Ten Thousand Swords throw the whole guard at once.
- **In a party:** Sword Light and Endless Rain reach every host; Sword Flight keeps you above area attacks.
- **Weakness:** **Fire** (−30% by Lv 60), and summoners early: swords spent on puppets come back only when the puppet falls (Endless Rain answers it from Lv 35).

## How it differs from the other arts

| | Corpse | Spear | Saber | Sword |
|---|---|---|---|---|
| Its mechanic | puppets that fight and take blows | Momentum on one mark | Heft from unspent AP | **a fixed set of swords, aloft (guard) or embedded (wound)** |
| Its role | summoner | duelist | heavy hitter | **commander of blades** |
| What it spends | corpses | Momentum | Heft | **position: a sword in the enemy is a sword not guarding you** |

## In the simulation (17 November 2026)

Duels, Sword's win rate, 300 fights a pair (`../sim-reports/sword-bands.md`):

| Lv | Thunder | Spear | Corpse | Shadow | Water | Iron | Fire | Fist | Ice | Saber | Power |
|---|---|---|---|---|---|---|---|---|---|---|---|
| 5 | 49% | 64% | 50% | 84% | 52% | 58% | 53% | 37% | 41% | 39% | 53% |
| 15 | 60% | 61% | 68% | 71% | 50% | 45% | 42% | 44% | 49% | 40% | 57% |
| 25 | 66% | 67% | 49% | 71% | 63% | 54% | 35% | 35% | 47% | 38% | 58% |
| 35 | 52% | 44% | 42% | 81% | 67% | 75% | **18%** | 32% | 48% | 41% | 58% |
| 45 | 45% | **72%** | 52% | 63% | 50% | 63% | **15%** | **23%** | 64% | 46% | 57% |
| 55 | 61% | 69% | 48% | **97%** | 76% | 44% | **21%** | **21%** | 80% | 57% | 64% |

- **Against the baseline arts it is in range in every band** (42–72%; Spear 72% at Lv 45 the edge), and its power sits with theirs (53–64%).
- **Fire beats it** from Lv 35 (15–21%): its designed weakness.
- **It beats Shadow** (63–97%): Shadow's daggers pierce little against a guard of swords, and Exposed undoes its dodge. Shadow isn't a baseline art; left as it is.
- **Fist beats it** from Lv 35 (21–32%). Not a baseline art.
- Not checked in parties: Endless Rain and Sword Light reach every host.

## Open questions

- **The AI and the swords' position:** it sends swords into puppets that are about to fall; a host's death returns them, so little is lost.
- **Sword Heart** is cast in about half the fights; its ×1.3 is a guess on that rate.
