# Water Arts: Draft v0.2

Qi side, element art, element **Water**. Attack: **spell** (Essence + focus); its hits deal **Water damage** (spell armour, Water resistance). Role: **the healer and the tide**: wear enemies down with Wet and Slow, and turn the damage you deal into healing for the party. The first art made for the **party** (you and up to 3 companions, `../05-combat.md`), and it can still keep itself alive alone. All numbers are placeholders for the simulation.

- **Stat split** in the live game (the pre-v0.5 engine, `branches.json`; the battle5 simulation uses its own builds): **2 Essence, 2 Divine Sense**.

v0.2: designed new on the v0.5 rules (`../02-stats.md`) and the rules every art follows (`lightning.md`, The rules every art follows): eight battle skills at Lv 1, 3, 8, 11, 21, 31, 41, 51 (**at least 3 damage, 1 movement, 1 defense**, the rest for its role: here **2 healing** skills and **1 control**), every other level an upgrade, a resistance or a passive, and a mechanic of its own: the **Spring**. It's tuned against the baseline arts (Thunder, Spear, Corpse) and never changes them (`../01-paths-and-branches.md`, Balance baseline). v0.1 is in git history.

## The Spring

Thunder's Charge sits on enemies, Spear's Momentum on you as a count, Corpse's corpses on the field, Shadow's Hidden on you as a state. Water's mechanic is a **pool of healing on you**, filled by the damage you deal: **what the water takes, the water gives back**.

- **The Spring** is a pool of HP-to-give. It starts each fight at **15% of your max HP** *(band Lv 1–5, sim 17 November 2026)*, and holds at most **60%** of it (Living Spring: 80%; Ocean Heart: 100%).
- **Your Water damage fills it** by **30%** of the damage dealt (Living Spring: 45%), **damage to fighters only, not to summons** *(band Lv 16–25, sim 17 November 2026)*: Corpse's puppets were filling it.
- **Healing skills pour from it:** Healing Stream and Water Shield give what they say **up to what the Spring holds**, and take it out. An empty Spring heals nothing (Spring of Life heals from nowhere).
- So a Water cultivator alone heals itself by fighting, and in a party it turns its damage into the party's HP: HP that nothing else gives back (`../02-stats.md`, HP and armour).
- The Spring shows on you like a gauge.

## Statuses it uses

| Status | What it does (placeholder) |
|---|---|
| **Wet** (Water's own, a reaction status) | For **2 turns**: **−10% dodge**. A **Lightning** hit on it is **Shock** (a certain Paralyze); a **Fire** hit on it is **Quench** (`../05-combat.md`, Element reactions). Wet ends when it reacts |
| **Slow** | The target **acts last** in the next round, and has **−15% dodge** until then |

## Resistances it gives

| | Levels | Total |
|---|---|---|
| **Water resistance** +5% | 2, 7, 14, 19, 24, 29, 34, 39, 44 | **45%** (the art's cap) |
| **Burn resistance** +5% | 5, 12, 17, 22, 27, 32, 37, 42 | **40%** (the art's cap): water puts out fire |
| **Lightning resistance** −3% (its weakness) | 10, 20, 30, 40, 50, 60 | **−18%** *(sim, 17 November 2026)*: at −5% a peak Thunder won 75–83% from Lv 25 |

Water carries lightning: at Lv 60 Lightning damage lands **×1.18**, and a Thunder cultivator facing a Wet Water cultivator Shocks it.

## The battle skills (as learned)

| Lv | Skill | Kind | AP | Cooldown | Effect |
|---|---|---|---|---|---|
| **1** | **Water Bullet** | Damage | 1 | — | **92%** to one enemy, and **Wet** *(band Lv 1–5, sim 17 November 2026)* |
| **3** | **Healing Stream** | Healing | 2 | 1 | An ally or you: heal up to **15%** of its max HP **from the Spring**, and **wash off its damage over time** (Bleed, Corpse Poison): it ends, and what it had left to deal fills your Spring by 30% *(no copied effects, 17 November 2026)*: "end one harmful status" is Corpse's Devour Corpse |
| **8** | **Tidal Wave** | Damage | 3 | 3 | **180%** to **every enemy**, **Wet**, and **30%** Slow on each |
| **11** | **Undertow Step** | Movement | 1 | 3 | Flow to an ally: until your next turn, the **next single-target attack on it hits you instead**, at **−30%**. On yourself: the **next single-target attack on you** this round **flows into the Spring**: you take none of it, and it fills the Spring by 30% of the attacker's attack *(no copied effects, 17 November 2026)* (was +30% dodge: Thunder Step) |
| **21** | **Water Shield** | Defense | 2 | 3 | An ally or you: a **shield** that absorbs damage (before armour), up to **25%** of its max HP **from the Spring** *(band Lv 16–25, sim 17 November 2026)*, until its next turn |
| **31** | **Whirlpool** | Control | 3 | 4 | **200%** to one enemy; it **loses 1 AP** on its next turn, and **Wet** |
| **41** | **Dragon Torrent** | Damage | 4 | 4 | **480%** to one enemy. On a **Wet** enemy, **25%** of the damage **heals** your most hurt ally (or you) |
| **51** | **Spring of Life** | Healing | 3 | 6 | For **3 rounds**, at the start of each of your turns, **every ally and you** heal **10%** of max HP (not from the Spring), and their damage over time is **washed off** |

## Every level

**N** = new battle skill · **U** = upgrade (named, changing what the skill does) · **R** = resistance · **P** = passive

### Realm 1: Qi Condensation (Lv 1–10)

| Lv | | Reward |
|---|---|---|
| 1 | N | **Water Bullet** (damage) |
| 2 | R | Water resistance +5% (5%) |
| 3 | N | **Healing Stream** (healing) |
| 4 | U | Water Bullet · **Soaking Shot**: **+25%** on a **Wet** enemy, and it **spends** the Wet (the next Bullet Wets again) *(band Lv 1–5, sim 17 November 2026)*: every Bullet Wets, so it was +25% on all of them |
| 5 | R | Burn resistance +5% (5%) |
| 6 | U | Healing Stream · **Cleansing Water**: it also ends any **Paralyze, Knockdown or Slow** waiting on the target |
| 7 | R | Water resistance +5% (10%) |
| 8 | N | **Tidal Wave** (damage) |
| 9 | U | Tidal Wave · **Undertow**: on a **Wet** enemy, the Slow is **certain** |
| **10** | P | **Living Spring** (title: Water Cultivator): the Spring holds up to **80%** of your max HP and fills by **45%** of your Water damage *(band Lv 6–15, sim 17 November 2026)*. Lightning resistance −3% (−3%) |

### Realm 2: Foundation Establishment (Lv 11–20)

| Lv | | Reward |
|---|---|---|
| 11 | N | **Undertow Step** (movement) |
| 12 | R | Burn resistance +5% (10%) |
| 13 | U | Water Bullet · **Twin Bullets**: also strikes a **second enemy** for **50%** (and Wets it): another **fighter**, not a summon; with none, the second bullet strikes the same enemy for **10%** *(band Lv 6–15, sim 17 November 2026)* |
| 14 | R | Water resistance +5% (15%) |
| 15 | U | Healing Stream · **Overflow**: healing past full HP becomes **spell armour** (up to its max) |
| 16 | U | Tidal Wave · **Drag Under**: an enemy **already Slowed** it hits **loses 1 AP** on its next turn instead |
| 17 | R | Burn resistance +5% (15%) |
| 18 | U | Undertow Step · **Riptide**: the enemy whose attack you take is **Slowed** and **Wet** |
| 19 | R | Water resistance +5% (20%) |
| **20** | P | **Still Water**: while your Spring is **above half**, you take **−5% damage** *(band Lv 16–25, sim 17 November 2026)*. Lightning resistance −3% (−6%) |

### Realm 3: Core Formation (Lv 21–30)

| Lv | | Reward |
|---|---|---|
| 21 | N | **Water Shield** (defense) |
| 22 | R | Burn resistance +5% (20%) |
| 23 | U | Water Shield · **Mirror Surface**: when a shield breaks, the attacker takes Water damage equal to **50%** of what it absorbed |
| 24 | R | Water resistance +5% (25%) |
| 25 | U | Healing Stream · **Spring Rain**: also heals **every other ally** for half as much (from the Spring) |
| 26 | U | Water Bullet · **Pressure Jet**: on a **Wet** enemy, it **pierces 75%** (straight to HP) |
| 27 | R | Burn resistance +5% (25%) |
| 28 | U | Tidal Wave · **Rising Tide**: cooldown 3 → **2** |
| 29 | R | Water resistance +5% (30%) |
| **30** | P | **Endless Flow**: each time you heal, your next Water attack deals **+20%**. Lightning resistance −3% (−9%) |

### Realm 4: Nascent Soul (Lv 31–40)

| Lv | | Reward |
|---|---|---|
| 31 | N | **Whirlpool** (control) |
| 32 | R | Burn resistance +5% (30%) |
| 33 | U | Whirlpool · **Maelstrom**: drags in a **second enemy** too (200%, −1 AP, Wet) |
| 34 | R | Water resistance +5% (35%) |
| 35 | U | Water Shield · **Bubble Ward**: shields last until the end of the ally's **second** turn |
| 36 | U | Undertow Step · **Flowing Guard**: cooldown 3 → **2** |
| 37 | R | Burn resistance +5% (35%) |
| 38 | U | Healing Stream · **Deep Well**: it takes only **half** of what it heals from the Spring |
| 39 | R | Water resistance +5% (40%) |
| **40** | P | **Deep Current**: **Wet** enemies take **+10%** damage from every source, your allies' too. Lightning resistance −3% (−12%) |

### Realm 5: Soul Transformation (Lv 41–50)

| Lv | | Reward |
|---|---|---|
| 41 | N | **Dragon Torrent** (damage) |
| 42 | R | Burn resistance +5% (**40%**, cap) |
| 43 | U | Dragon Torrent · **Returning Tide**: **30%** of its damage goes into your Spring at once (on top of the usual) |
| 44 | R | Water resistance +5% (**45%**, cap) |
| 45 | U | Whirlpool · **Drown**: a **Wet** enemy loses **2 AP**, not 1 |
| 46 | U | Tidal Wave · **Cleansing Tide**: it also **washes the damage over time** off every ally |
| 47 | U | Water Shield · **Twin Bubbles**: shields **two** allies (or one and you) |
| 48 | U | Water Bullet · **Rain of Bullets**: also strikes **every other Wet enemy** for **50%** |
| 49 | U | Dragon Torrent · **Coiling Dragon**: **Wets** and **Slows** every enemy |
| **50** | P | **Ocean Heart**: the Spring holds up to **100%** of your max HP, and at the start of your turn it pours **5%** of your max HP into your most hurt ally. Lightning resistance −3% (−15%) |

### Realm 6: Ascension (Lv 51–60)

| Lv | | Reward |
|---|---|---|
| 51 | N | **Spring of Life** (healing) |
| 52 | U | Spring of Life · **Evergreen**: lasts **4** rounds |
| 53 | U | Undertow Step · **Tidal Body**: the hit you take for an ally is **−60%**, not −30% |
| 54 | U | Healing Stream · **Rebirth Water**: it can **raise a fallen ally** at **20%** HP, once a fight |
| 55 | U | Tidal Wave · **Undertow Current**: the wave's damage fills the Spring **in full**, not by 30–45% *(no copied effects, 17 November 2026)* (was a second wave at 50%: Thunder's Twin Bolts) |
| 56 | U | Whirlpool · **Abyssal Eye**: cooldown 4 → **3** |
| 57 | U | Dragon Torrent · **Dragon's Gift**: its healing (25% of the damage, on a Wet enemy) goes to **every ally**, not just the most hurt *(no copied effects, 17 November 2026)* (was a second torrent on another enemy: Spear's Pierce Through) |
| 58 | U | Water Shield · **Ocean Wall**: shields up to **45%** of max HP, not 25% |
| 59 | U | Spring of Life · **Source**: while it lasts, **healing doesn't drain the Spring** |
| **60** | P | **Water Sovereign** (title): all your Water damage and healing **+15%**. Lightning resistance −3% (**−18%**) |

## Against the budget (as learned)

| Skill | Kind | AP | One enemy | Several enemies | Notes |
|---|---|---|---|---|---|
| Water Bullet | Damage | 1 | 100% | — | The filler; Wets, and fills the Spring |
| Tidal Wave | Damage | 3 | 180% | 180% each | Under budget alone, over it on a group; Wets and Slows |
| Whirlpool | Control | 3 | 200% | — | Under budget, for −1 AP on the target |
| Dragon Torrent | Damage | 4 | 480% | — | On budget; heals on a Wet target |
| Healing Stream | Healing | 2 | — | — | Up to 25% HP, paid from the Spring |
| Water Shield | Defense | 2 | — | — | Up to 30% HP of shield, paid from the Spring |
| Undertow Step | Movement | 1 | — | — | Takes a hit for an ally, or +30% dodge |
| Spring of Life | Healing | 3 | — | 10% HP to everyone, 3 rounds | The one heal not from the Spring |

Its damage is a little under budget: the difference is the healing. Alone, the Spring makes it hard to wear down; in a party it's the only HP that comes back.

## How a Water cultivator fights

- **Fill, then pour.** Water Bullet and Tidal Wave Wet the enemies and fill the Spring; Healing Stream and Water Shield pour it back where it's needed.
- **In a party:** Undertow Step takes the hit meant for a hurt companion; Water Shield and Healing Stream keep the front line standing; Deep Current (Lv 40) makes every Wet enemy take more from everyone.
- **Alone:** a slow, patient fighter: it heals itself from its own damage, Slows the enemy to act last, and Whirlpool takes its AP.
- **With Thunder:** Wet sets up **Shock**: a Thunder ally's Lightning on a Wet enemy is a certain Paralyze.
- **Weakness:** **Lightning** (−30% by Lv 60), and a Thunder enemy Shocks it whenever it's Wet. Its damage is the lowest of the arts.

## How it differs from the other arts

| | Thunder | Spear | Corpse | Shadow | Water |
|---|---|---|---|---|---|
| Its mechanic | Charge on enemies | Momentum on you | corpses on the field | Hidden on you | **the Spring**: a pool of healing on you |
| Builds by | hitting anyone | hitting one mark | enemies dying | hiding | **dealing Water damage** |
| Spends it on | big hits | big thrusts | puppets, bursts, HP | Ambushes | **healing and shields for anyone** |
| Weakness | Earth | Stun | Light | Light | Lightning |

## Reactions

Water **sets up** reactions; it triggers none.

| Reaction | When | Effect |
|---|---|---|
| **Shock** | A **Lightning** hit on a **Wet** enemy | **Certain** Paralyze; Wet ends |
| **Quench** | A **Fire** hit on a **Wet** enemy | Wet ends (`../05-combat.md`) |

## Open questions

- **Duels can't show a healer's worth:** the simulation needs **party fights** (a party of 4 against a higher-level boss, `../05-combat.md`, Enemies) to tune Water; in duels it can only show it isn't too weak alone.
- **Healing and fight length:** HP that comes back makes fights longer; the impatience (from round 16, `../05-combat.md`) keeps a healer from stalling a fight forever.
- **Rebirth Water** (raising a fallen ally) is strong in a party of 4; once a fight may still be too much.
