# Saber Arts: Draft v0.2

Body side, weapon art. Attack: **physical** (Strength + a **saber**: a heavy blade, **×1.1 attack, no piercing**). Role: **the heavy hitter**: few, committed swings that crack armour open, for itself and for every physical blow after it. All numbers are placeholders for the simulation.

- **Stat split** in the live game (the pre-v0.5 engine, `branches.json`; the battle5 simulation uses its own builds): **3 Physique, 1 Agility**.

v0.2 (17 November 2026) is designed fresh on the v0.5 rules (`../02-stats.md`), not on v0.1 (in git history), and built into the battle simulation and tuned for duels band by band against the baseline arts (`../sim-reports/saber-bands.md`); tuned values are marked *(sim, 17 November 2026)*. Simulated build: Strength 40, Vitality 25, Physique 15, Divine Sense 10, Agility 5, Comprehension 5; heavy armour, a saber. Eight battle skills at Lv 1, 3, 8, 11, 21, 31, 41, 51 (**5 damage, 1 movement, 1 defense, 1 utility**), every other level an upgrade, a resistance or a passive, and a mechanic of its own: **Heft**. It's tuned against the baseline arts (Thunder, Spear, Corpse) and never changes them (`../01-paths-and-branches.md`, Balance baseline). Checked against every art already made for copied effects (`lightning.md`, The rules every art follows).

**No element of its own** (for later combination skills, 17 November 2026): every Saber cut is plain physical. A flaming or frozen saber belongs to a future combination skill (Saber with Fire, Saber with Ice), not to this art.

## Heft

Every other art builds its gauge by **doing** something: hitting (Spear, Fist, Water), being hit (Iron Body), casting (Fire). Saber builds Heft by **holding back**.

- **Heft** is a gauge on you, **0–4** (Heavy Hand: 5; Saber Heart: 6). It starts each fight at **0** and doesn't fade.
- **Every AP you leave unspent** at the end of your turn becomes **1 Heft**: the swing you didn't throw is drawn back further.
- **The next heavy swing spends all of it** (Heavy Cut, Sunder Blow, Whirlwind Slash, Mountain-Splitting Saber): **+25%** damage per Heft (Measured Swing: +27%; Mountain-Splitting Saber: +35%, Heaven's Weight: +50%).
- Retreating Draw, Pommel Strike (from Lv 16), Brace (Loaded Guard) and Unsheathed Heaven also load it.

So a Saber turn is a choice: swing now, or end the turn with AP in hand and swing harder next time. With 4 AP and skills of 2–4, leftover AP comes naturally.

## Statuses it uses

| Status | What it does (placeholder) |
|---|---|
| **Sundered** | For **2 turns** (until the end of the target's second turn), its **armour soaks physical hits worse**: each point of armour that stops a physical hit is lost as **+45%** *(sim, 17 November 2026)* (Broken Armour: +50%). Every physical hit benefits, from anyone: the Saber opens armour for the whole party. First used here |
| **Knockdown** | **−1 AP** next turn and no dodge until then (`spear.md`) |
| **Bleed** | Damage over time (`spear.md`) |

## Resistances it gives

| | Levels | Total |
|---|---|---|
| **Knockdown resistance** +5% | 2, 7, 14, 19, 24, 29, 34, 39, 44 | **45%** (the art's cap): planted feet *(sim, 17 November 2026: was Paralyze resistance, which blunted Thunder's own status: Thunder lost 75% at Lv 35)* |
| **Bleed resistance** +5% | 5, 12, 17, 22, 27, 32, 37, 42 | **40%** (the art's cap) |
| **Ice resistance** −5% (its weakness) | 10, 20, 30, 40, 50, 60 | **−30%**: cold makes steel brittle |

## The battle skills (as learned)

| Lv | Skill | Kind | AP | Cooldown | Effect |
|---|---|---|---|---|---|
| **1** | **Heavy Cut** | Damage | 2 | — | **210%** *(sim, 17 November 2026)* to one enemy; **spends Heft** |
| **3** | **Pommel Strike** | Damage | 1 | 1 | **70%** to one enemy, and it's **Sundered** |
| **8** | **Brace** | Defense | 1 | 2 | Until your next turn you take **−35%** damage |
| **11** | **Retreating Draw** | Movement | 1 | 3 | Step back out of reach, drawing the blade: until your next turn **single-target physical attacks** on you deal **−50%**, and you gain **1 Heft** *(sim, 17 November 2026)* |
| **21** | **Sunder Blow** | Damage | 3 | 2 | **230%** *(sim, 17 November 2026)* to one enemy, **+50%** on a **Sundered** one; **spends Heft**; it **Sunders** |
| **31** | **Whirlwind Slash** | Damage | 3 | 3 | **150%** *(sim, 17 November 2026)* to **every enemy**, Sundering each; **spends Heft** (on every cut) |
| **41** | **Mountain-Splitting Saber** | Damage | 4 | 4 | **450%** to one enemy, **+35% per Heft** spent. On a **Sundered** enemy it **splits its physical armour open first** (to 0) |
| **51** | **Unsheathed Heaven** | Utility | 3 | 6 | For **3 rounds**, you gain **1.5 Heft** *(sim, 17 November 2026)* at once and at the start of each of your turns |

## Every level

**N** = new battle skill · **U** = upgrade (named, changing what the skill does) · **R** = resistance · **P** = passive

### Realm 1: Qi Condensation (Lv 1–10)

| Lv | | Reward |
|---|---|---|
| 1 | N | **Heavy Cut** (damage) |
| 2 | R | Knockdown resistance +5% (5%) |
| 3 | N | **Pommel Strike** (damage) |
| 4 | U | Heavy Cut · **Bone Splitter**: **+30%** on a **Sundered** enemy |
| 5 | R | Bleed resistance +5% (5%) |
| 6 | U | Pommel Strike · **Rattle**: **15%** *(sim, 17 November 2026)* Knockdown |
| 7 | R | Knockdown resistance +5% (10%) |
| 8 | N | **Brace** (defense) |
| 9 | U | Brace · **Loaded Guard**: each hit you take while Braced loads **0.5 Heft** *(sim, 17 November 2026)* |
| **10** | P | **Heavy Hand** (title: Saber Cultivator): Heft holds up to **5**. Ice resistance −5% (−5%) |

### Realm 2: Foundation Establishment (Lv 11–20)

| Lv | | Reward |
|---|---|---|
| 11 | N | **Retreating Draw** (movement) |
| 12 | R | Bleed resistance +5% (10%) |
| 13 | U | Heavy Cut · **Cleaving Edge**: Heavy Cut also **Sunders** |
| 14 | R | Knockdown resistance +5% (15%) |
| 15 | U | Retreating Draw · **Coiled Spring**: you gain **1.5 Heft**, not 1 *(sim, 17 November 2026)* |
| 16 | U | Pommel Strike · **Hilt Rhythm**: Pommel Strike loads **0.25 Heft** *(sim, 17 November 2026)* (was Crack Armour, Sundered for 3 turns: 83% power at Lv 25) |
| 17 | R | Bleed resistance +5% (15%) |
| 18 | U | Brace · **Weathered**: −35% → **−40%** *(sim, 17 November 2026)* |
| 19 | R | Knockdown resistance +5% (20%) |
| **20** | P | **Unbowed**: a **Knockdown or Stun** on you loads **0.5 Heft** *(sim, 17 November 2026)* (was Sundering Weight, +15% on Sundered enemies: it stacked on the Sunder itself). Ice resistance −5% (−10%) |

### Realm 3: Core Formation (Lv 21–30)

| Lv | | Reward |
|---|---|---|
| 21 | N | **Sunder Blow** (damage) |
| 22 | R | Bleed resistance +5% (20%) |
| 23 | U | Sunder Blow · **Deep Wound**: on an enemy **already Sundered**, it causes **Bleed** |
| 24 | R | Knockdown resistance +5% (25%) |
| 25 | U | Heavy Cut · **Measured Swing**: Heft gives **+27%** *(sim, 17 November 2026)* per point, not +25% |
| 26 | U | Retreating Draw · **Bait**: an enemy that attacks you while you're drawn back is **Sundered** |
| 27 | R | Bleed resistance +5% (25%) |
| 28 | U | Sunder Blow · **Split Plate**: it also tears off **25%** of the target's remaining physical armour |
| 29 | R | Knockdown resistance +5% (30%) |
| **30** | P | **Edge of Mastery**: **+2% crit chance per Heft**. Ice resistance −5% (−15%) |

### Realm 4: Nascent Soul (Lv 31–40)

| Lv | | Reward |
|---|---|---|
| 31 | N | **Whirlwind Slash** (damage) |
| 32 | R | Bleed resistance +5% (30%) |
| 33 | U | Whirlwind Slash · **Cyclone**: 150% → **170%** *(sim, 17 November 2026)* |
| 34 | R | Knockdown resistance +5% (35%) |
| 35 | U | Pommel Strike · **Pommel Rhythm**: Pommel Strike loads **1 Heft** |
| 36 | U | Brace · **Stone Stance**: cooldown 2 → **1** |
| 37 | R | Bleed resistance +5% (35%) |
| 38 | U | Whirlwind Slash · **Shredding Wind**: an enemy it hits that was **already Sundered** **Bleeds** |
| 39 | R | Knockdown resistance +5% (40%) |
| **40** | P | **Broken Armour**: Sundered armour loses **+50%**, not +45%. Ice resistance −5% (−20%) |

### Realm 5: Soul Transformation (Lv 41–50)

| Lv | | Reward |
|---|---|---|
| 41 | N | **Mountain-Splitting Saber** (damage) |
| 42 | R | Bleed resistance +5% (**40%**, cap) |
| 43 | U | Mountain-Splitting Saber · **Collapse**: if it **kills**, you load **2 Heft** |
| 44 | R | Knockdown resistance +5% (**45%**, cap) |
| 45 | U | Sunder Blow · **Executioner's Weight**: on a Sundered enemy **+100%**, not +50% |
| 46 | U | Retreating Draw · **Long Draw**: −50% → **−70%** |
| 47 | U | Heavy Cut · **Overhead Chop**: spending **3+ Heft**, it **Knocks down** (certain) |
| 48 | U | Whirlwind Slash · **Storm of Steel**: cooldown 3 → **2** |
| 49 | U | Mountain-Splitting Saber · **Sundering Heaven**: **every enemy** is Sundered |
| **50** | P | **Saber Heart**: Heft holds up to **6**. Ice resistance −5% (−25%) |

### Realm 6: Ascension (Lv 51–60)

| Lv | | Reward |
|---|---|---|
| 51 | N | **Unsheathed Heaven** (utility) |
| 52 | U | Unsheathed Heaven · **Endless Edge**: lasts **4** rounds |
| 53 | U | Pommel Strike · **Disarming Hilt**: the target's hits **on you** deal **−20%** on its next turn |
| 54 | U | Sunder Blow · **Ceaseless Edge**: cooldown 2 → **1** |
| 55 | U | Mountain-Splitting Saber · **Heaven's Weight**: **+50%** per Heft, not +35% |
| 56 | U | Whirlwind Slash · **Blade Typhoon**: 170% → **300%** |
| 57 | U | Retreating Draw · **Light Retreat**: cooldown 3 → **2** |
| 58 | U | Brace · **Unbreakable Stance**: Brace also loads **1 Heft** |
| 59 | U | Unsheathed Heaven · **Sovereign's Will**: while it lasts Heft holds up to **8** |
| **60** | P | **Saber God** (title): your damage **+15%**. Ice resistance −5% (**−30%**) |

## Against the budget (as learned)

| Skill | Kind | AP | One enemy | Several enemies | Notes |
|---|---|---|---|---|---|
| Heavy Cut | Damage | 2 | 210% (+25% per Heft) | — | The core swing; 105% an AP before Heft |
| Pommel Strike | Damage | 1 | 70% + Sunder | — | Under budget, for the Sunder |
| Sunder Blow | Damage | 3 | 230–280% (+Heft) | — | Better on a Sundered enemy |
| Whirlwind Slash | Damage | 3 | 150% | 150% each | The group skill, Sundering all |
| Mountain-Splitting Saber | Damage | 4 | 450% (+35% per Heft) | — | Opens a Sundered enemy's armour first |
| Brace | Defense | 1 | — | — | −35% for a round |
| Retreating Draw | Movement | 1 | — | — | −50% from single physical attacks, +1 Heft |
| Unsheathed Heaven | Utility | 3 | — | — | Heft every round for 3 rounds |

The AP you don't spend is the budget it saves: Heft pays it back on the next swing.

## How a Saber cultivator fights

- **Crack, then cleave.** Pommel Strike Sunders; Heavy Cut and Sunder Blow land on cracked armour; Mountain-Splitting Saber splits it open.
- **Hold back.** End a turn with AP in hand when the next swing matters more; Retreating Draw and Brace hold the line while you wait.
- **In a party:** the armour breaker. Sundered helps every physical hit, from a Spear's thrust to a Fist's jab.
- **Weakness:** **Ice** (−30% by Lv 60), and enemies with no armour to break: a robed caster's spell armour isn't touched by the Sunder (it's physical armour only). Piercing arts (Spear) go through its own heavy armour.

## How it differs from the other arts

| | Spear | Iron Body | Fist | Saber |
|---|---|---|---|---|
| Its mechanic | Momentum, built by hitting one mark | Tempering, filled by damage taken | Combo, built inside one turn | **Heft**, built from AP **not** spent |
| Its role | duelist | tank | combo fighter | **heavy hitter, armour breaker** |
| Its status | Knockdown, Bleed | Taunt, Stun | Dazed, Sealed | **Sundered** |

## In the simulation (17 November 2026)

Duels, Saber's win rate, 300 fights a pair (`../sim-reports/saber-bands.md`):

| Lv | Thunder | Spear | Corpse | Shadow | Water | Iron Body | Fire | Fist | Ice | Power |
|---|---|---|---|---|---|---|---|---|---|---|
| 5 | 58% | 36% | 42% | 29% | 60% | 75% | 64% | 55% | 63% | 56% |
| 15 | 66% | 48% | 56% | 33% | 31% | 80% | 74% | 72% | 58% | 62% |
| 25 | 67% | 46% | 52% | 28% | 81% | 92% | 70% | 70% | 42% | 66% |
| 35 | 62% | **29%** | 68% | 24% | 62% | 83% | 61% | 67% | 46% | 62% |
| 45 | 60% | **22%** | 53% | 17% | 60% | 90% | 57% | 49% | 38% | 58% |
| 55 | 54% | 59% | 41% | **10%** | 85% | 85% | 46% | 35% | 48% | 60% |

- **Against the baseline arts it is in range** (41–68%) except **Spear at Lv 35–45 (22–29%)**: the accepted Spear counter to Body arts from Lv 35. A stronger Broken Armour and Mountain-Splitting Saber didn't move it.
- **Power 56–66%**, a touch above the baseline's 49–58% at Lv 25.
- **Iron Body loses to it** (75–92%): the Sunder takes apart a heavy-armoured tank. **Shadow beats it** (10–33%): a dodging assassin gives a slow swing nothing to cut.
- The AI ends turns with AP in hand to build Heft, and casts Unsheathed Heaven once its planner counts the Heft of the rounds to come.
- Not checked in parties: Sundered helps every physical ally, so a Saber may be stronger there than its duels show.
