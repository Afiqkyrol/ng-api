# Combat: Draft v0.1

> **Engine switch (17 November 2026):** the live game's fights run on battle5 (`src/main/java/com/cerouno/mythrift/games/xianxia/battle5/`): 4 AP, Guard, two armours (`02-stats.md` v0.5), each art's own mechanic, element reactions (Shock, Overload, Toxic Smoke, Steam, Shatter, Melt, Flash Freeze), up to 3 companions, boss rule (b). This doc's older rules (reaction AP and plans, Protective Qi, the old simulation) describe the pre-switch engine, now kept only for the grid prototype under `grid/legacy/`. See `30-engine-switch.md`.

The rules the battle simulation implements. Stats and formulas are in `02-stats.md`, realms in `03-realms-and-levels.md`, skills and statuses in `04-skills.md`. All numbers are placeholders.

## Overview

- Turn-based, in **rounds**. In each round every fighter takes one turn, in initiative order.
- On its turn a fighter spends **action points (AP)** on any mix of actions and skills.
- AP left at the end of a turn becomes **reaction points** for the enemies' turns.
- No grid or positions. Taunt, Untargetable and area attacks give the placement-like choices.
- Every roll comes from the fight's **seed**, so a fight can be replayed exactly. A "Show calculation" button can show the maths of any hit.

## Sides

| Side | Fighters |
|---|---|
| Player | The player, **up to 3 companions** (decided 17 November 2026: it's a party game), and summons |
| Enemy | Up to 5 fighters, plus their summons |

Summons don't count towards those limits; the summon cap (`02-stats.md`) limits them.

## A round, step by step

1. **Initiative:** every fighter rolls `Agility × (1 + random 0–20%)`. Highest goes first; ties go to the player's side. "Act first next round" effects put a fighter at the front.
2. **Turns, in initiative order.** At the **start of each fighter's own turn**:
   - Burn and Bleed on it deal damage; zones it owns apply their effect;
   - its timed effects count down by 1 (so "until your next turn" is exact whatever the order), and its cooldowns go down by 1;
   - it regains 10% Qi;
   - it gets its AP (below), plus up to 2 of the reaction AP it kept, minus any AP it lost to control.
   - A charged skill it started last round goes off (see Charged skills).
3. On its turn a fighter spends AP on actions and skills, in any order, as long as AP, Qi/HP and cooldowns allow.
   - Summons take their turn right after their owner, from the round after they were summoned.
4. **End of its turn:** the AP it didn't spend becomes **reaction AP** until its next turn, used by its **reaction plan** (below). Up to 2 of whatever is left then carries over.

Cooldowns count turns: a skill with cooldown *n* can be used again *n* turns later (cooldown 1 = once per turn).

## Action points

```
AP per turn = 4 + highest realm + 1 / 2 / 3 at Agility share 10% / 25% / 40% (02-stats.md)
```

Your **highest realm** is the higher of your Qi and Body realms (`03-realms-and-levels.md`).

| Highest realm | Base AP (before Agility) |
|---|---|
| 1. Qi Condensation / Skin Tempering | 5 |
| 2. Foundation Establishment / Bone Forging | 6 |
| 3. Core Formation / Marrow Washing | 7 |
| 4. Nascent Soul / Dharma Body | 8 |
| 5. Soul Transformation / Saint Body | 9 |
| 6. Ascension | 10 |

- **First round:** every fighter gets **half** their AP, rounded up, so whoever goes first can't wipe the other side before it acts.
- **Ambush:** the ambushing side gets full AP in the first round.
- **Carryover:** at most 2 AP.
- AP loss effects (Paralyze, Knockdown, Tide, Tempest…) apply to the target's next turn and can't take it below 0.

## Actions

| Action | AP | Effect |
|---|---|---|
| Skill | As listed | See `04-skills.md` |
| Basic attack ("Sword attack", "Unarmed attack") | 1 | 100% of your weapon's attack: a sword's Sword Qi (or Physical, the higher), a staff's or shield's Impact, any other weapon's Physical; bare hands Physical (or Impact, the higher). Never Spell or Soul: a cultivator's Qi goes into techniques. Regains 5% Qi |
| Guard | All remaining (min 1) | −50% damage taken until your next turn; regains 10% Qi per AP used. Guarding uses up the AP, so it leaves none for reactions |
| Use item | 1 | Pill or talisman; 3 per fight (`09-items-and-equipment.md`) |
| Flee | 3 | See Ending a fight |

**Strike (17 November 2026).** Every fighter has a plain **Strike**: 1 AP, 100% of its higher attack (physical with a weapon, spell with a focus), no extras, not one of the loadout's 8. It's how a fresh character with no art fights. The player always has it among its options; the AI reaches for it only when a fighter knows no skill aimed at an enemy (an artless NPC or companion), so art fighters fight as they were balanced (the battle5 band reports are unchanged). An artless fighter carries a placeholder kit at level 0, and the planner reads its damage type from its Strike.

**Enemies start whole (user, 17 November 2026).** Every enemy starts a fight at full HP. Realm 1's young enemies (45% HP at layer 1, rising to all of it at layer 16) and the low-level group's missing-layer HP cut are gone: a fresh character is meant to cultivate before it fights, as a new cultivator would ("start full hp, so it more realistic for new player to cultivate first"). A group still only comes where its members can stand below the player (Lv 1–3 meet one enemy, Lv 4–5 at most two; event fights too). In the tier 1 regions a player on a starter art wins about 1% of normal fights at layer 1, 48–53% at layer 5 and 70–88% at layer 10 (sweep: `EnemySweepTest.earlyFights`, which checks at least 35% at Lv 5 and 65% at Lv 10).

**Armour and Guard (user, 18 November 2026).** Armour no longer regrows by itself each turn (it was 15% of both a turn). **Guard** spends all the AP left (at least 1) and ends the turn; at the start of the fighter's next turn both armours come back by **10% of their max per AP spent** (a whole turn's Guard: 40%), and until then hits on it deal ×0.75 as before. A Guard right after a Guard (it guarded on its last turn too) brings back half (`xianxia.guardChained`, 0.5): guarding every turn settles at 20% a turn, and a turn without one resets it. Chill shrinks what comes back as it shrank the regrowth (Ice), Frozen stops it, Thunderclap stops its spell half (Thunder). `xianxia.guardPerAp` (0.10; 0 brings back the old regrowth). Not simulated (the user's call): a whole turn's Guard against a same-level foe restores less armour than the foe's turn takes, so guarding alone loses (Lv 25: about 680-820 back against 950-1,070 taken), and at low levels armour is small next to HP, so Guard is mostly its ×0.75 there.

## Reactions

AP kept at the end of your turn can be spent on reactions during the enemies' turns. A reaction costs its AP whether or not it works.

| Reaction | AP | Success | Result |
|---|---|---|---|
| **Block** | 1 | Always works | Cuts the hit's damage by your block value: 40% + 60% × Physique share, max 70% |
| **Dodge** | 1 | Chance | Avoids all of the hit if it works; full damage if it fails |
| **Counter** | 2 | Always works, melee attacks only | You still take the hit (block or dodge can't be combined with it), then strike back for 100% of your Physical or Impact value |
| **Interrupt** | 2 | Always works, only against a skill being charged | Cancels the skill; its costs are still spent |

```
Dodge chance = 50% + 60% × (your Agility share − attacker's Agility share)
               − 30% × (attacker's Divine Sense share − yours)
               −15% against heavy attacks
               limited to 20%–85%
```

### Reaction plan

Asking the player in the middle of every enemy turn is slow, so at the end of your turn you set a plan, and the engine follows it. A plan is a short ordered list of rules, for example:

- *Dodge the first single-target attack, block the rest.*
- *Counter every melee hit* (a Body build).
- *Save 2 AP to interrupt any charged skill.*

The engine applies the first rule that fits each incoming hit while you still have AP for it. The one exception: when a boss starts charging a big attack you could interrupt, the fight pauses and asks you.

### Attack tags

| Tag | Applies to | Effect on reactions |
|---|---|---|
| Melee | Close-range physical and impact skills | Can be countered |
| Ranged | Spells, soul attacks, Archery, Hidden Weapons, skills that send sword qi or flying swords | Can't be countered |
| Heavy | Any skill costing 4 AP or more | −15% to dodge it |
| Area | Hits several or all enemies | Can't be dodged, only blocked |
| Unblockable | Soul and curse attacks | Can only be dodged |
| Sure-hit | Rare boss moves | Can't be dodged or blocked; only Guard, shields or an interrupt reduce it |

Every skill in `04-skills.md` gets these tags when the skill data is entered.

### Charged skills

Some skills (boss attacks, and later some big spells) are **charged**: the caster pays the cost and the skill goes off at the start of the caster's next turn. While it's charging:

- it's shown to the player ("Heaven-Splitting Palm in 1 round");
- it can be stopped with Interrupt, by Stun, or by defeating the caster;
- the player can prepare: Guard, shields, an interrupt, or burst the caster down.

## Damage

For every hit, in this order:

```
1. Raw        = skill power × attack value            (Physical / Sword Qi / Spell / Soul / Impact / Craft)
2. Defense    × (1 − def ÷ (def + 1.5 × the hit's attack value))
                Physical, Sword Qi and Impact use physical def; Spell and Craft use spell def; Soul uses soul def
                "Ignores X% defense" lowers def before this step
3. Element    × 1.3 countering / 0.75 countered / 0.8 same element / 1.0 otherwise
4. Root match × 1.2 if the skill's element matches the attacker's spiritual root
5. Crit       × 1.5 on a crit:  chance = 5% + 50% × attacker's Comprehension share, max 40%
6. Mitigation Guard (−50%), Block, damage-reduction skills (Iron Skin…), multiplied together
7. Shields absorb what's left first, then Protective Qi (`02-stats.md`), then HP
```

- Damage over time (Burn, Bleed) is worked out from the attack value of whoever applied it and skips every other step except shields.
- Healing is not reduced by defense.
- There is no realm or layer suppression: a higher cultivator wins through bigger stats (`03-realms-and-levels.md`). Defense compares the defense with the hit's attack value, so it works the same at every realm.
- A hit always deals at least 1 damage unless it was dodged, blocked to 0 by a shield, or the target is immune.
- **A dodged hit carries none of its skill's statuses** (no Burn, Wet or Entangle from a dodged Fireball, Water Bullet or Entangling Roots).

## Elements

The defender's element is its main root (monsters and summons have one listed). A skill's element is the branch it comes from; skills with no element are neutral.

### Five-element cycle

Each element **counters** (×1.3) the next one and is **countered** (×0.75) by the one before it:

```
Wood → Earth → Water → Fire → Metal → Wood
(Wood breaks Earth, Earth dams Water, Water quenches Fire, Fire melts Metal, Metal cuts Wood)
```

### Rare and heavenly elements

| Element | Counters (×1.3) | Countered by (×0.75) |
|---|---|---|
| Lightning | Water, Metal | Earth |
| Ice | Wood, Wind | Fire |
| Wind | Earth | Ice |
| Light | Dark, and any ghost or undead regardless of element | Dark |
| Dark | Light | Light |

Light and Dark counter each other both ways: each is ×1.3 against the other.

### Element reactions

Applying one element to a target already carrying another element's status triggers a reaction.

**v0.5 (16 November 2026): reactions stay.** The rules for the v0.5 stats (`02-stats.md`):

- A reaction happens when a hit of one damage type lands on a target carrying a **status** another art put there. It **consumes** that status (the status ends), so setting it up is the cost.
- The **reaction's damage** is a % of the **reacting hit's attack**, of the type the table gives, and meets that type's armour and resistance like any hit.
- A **status a reaction gives** (Shock's Paralyze) still meets the target's status resistance, unless the table says it's certain.
- An art's **own mechanic** (Thunder's Charge, Spear's Momentum) is **not** an element status and doesn't react; reactions are between arts, which is what makes a party or a two-art build worth more than its parts.
- Each art doc lists the reactions it takes part in.

| Reaction | Trigger | Effect | Status |
|---|---|---|---|
| Overload | Lightning hit on a Burning target | 50% Lightning damage to all enemies; the target loses its Burn | Thunder (v0.4) + Fire (v0.2) |
| Wildfire | Fire on an Entangled target (Wood) | The target's Burn spreads to every other enemy; Entangled ends | With Wood |
| Shock | Lightning on a Wet target (Water) | **Certain** Paralyze; Wet ends | Thunder (v0.4) + Water |
| Quench | Fire hit on a Wet target | Wet ends | With Water |
| Shatter | Physical hit on a Frozen target (Ice) | ×2 damage, removes Frozen | Any Body art + Ice (v0.3) |
| Melt | Fire hit on a Frozen target | ×1.5 damage, removes Frozen | Fire (v0.3) + Ice (v0.3) |
| Flash Freeze | Ice hit on a Wet target | The Wet ends; +2 Chill | Water (v0.2) + Ice (v0.3) |
| Toxic Smoke | Fire hit on a target with Corpse Poison | 60% of the Fire hit as Poison damage to every enemy, −15% accuracy for 1 turn; Corpse Poison ends | Corpse (v0.1) + Fire (v0.2) |
| Steam | Fire hit on a Wet target | The Wet ends; the hit deals −50% and puts no Burn | Water (v0.2) + Fire (v0.2) |
| Others | | | To be designed with each element art, so every art has reactions to set up and to trigger |

## Targeting

- Single-target skills choose any enemy that isn't Untargetable.
- **Taunt:** single-target enemy attacks must target the taunter.
- **Untargetable:** can't be chosen; area attacks still hit unless the skill says otherwise.
- If every enemy is Untargetable, single-target skills can't be used.

## Enemies

- **Normal enemies** follow a priority list from their template, for example: *heal below 30% HP; interrupt a charging player; otherwise hit the lowest-HP target.*
- **Bosses** (decided 17 November 2026):
  - **A boss is stronger by cultivation, not by multipliers.** It is a cultivator (or a beast) at a **higher level** than the party: more layers, so more points, a higher realm's gear, and more of its art's levels. **No extra HP or damage multipliers** on top of the same cultivation (the ×2 or ×4 HP of earlier drafts and the simulation's first boss are dropped).
  - **It plays by the player's rules:** the same stats, the same arts with the same mechanics, the same AI. A boss can be a Thunder cultivator, a Spear master, a Corpse refiner, or **any mix of arts it learned**, as a player can learn any branches and combine them freely. **There are no hybrid or "mixed" arts** (`01-paths-and-branches.md`, Combining arts): a mixed build is just a cultivator who knows several arts.
  - **Boss fights are made for a full party:** the player and up to 3 companions. How many levels above the party a boss sits is set by the simulation.
  - **A boss alone inside the party's realm always loses** (4 against 1: 100% for the party at +1 to +5 levels), and **a boss one realm up nearly always wins** (+6 or more from mid-realm: the party wins 0–30%). The breakthrough's bonus and a new gear tier sit between the two. So a boss is placed one of two ways (decided 17 November 2026, `sim-reports/party-v05.md`, `sim-reports/bosses-v05.md`):

    **(a) Across the realm line:** the boss stands at the **next realm's first layer** (Lv 11, 21, 31, 41, 51), and the party is meant to reach its realm's peak before taking it on. The base party's win rate:

    | Party (you; companions 2 below) | peak −4 | −3 | −2 | −1 | at the peak |
    |---|---|---|---|---|---|
    | Realm 1 → boss Lv 11 | 0% | 4% | 17% | 58% | 89% |
    | Realm 2 → boss Lv 21 | 17% | 28% | 50% | 79% | 96% |
    | Realms 3–5 | 19–30% | 33–41% | 71–80% | 88–92% | 98–99% |

    It's the genre's wall: one realm up is out of reach until you stand at your realm's peak.

    **(b) With a retinue:** the boss stands **3 to 5 levels above** the party, still **inside its realm**, with **followers** at the companions' level (2 below the party), so it isn't 4 against 1:

    | Boss and retinue | Party's win rate (every band) |
    |---|---|
    | **Boss +3, 2 followers** (the standard set-piece boss) | **56–64%** |
    | Boss +5, 2 followers (a hard one) | 25–40% |
    | Boss +3, 3 followers | 3–11% |
    | Boss +5, 3 followers | 1–3% |

    A set-piece boss is +3 with 2 followers; +5 with 2 followers is the hard version; a third follower makes it a fight to avoid.
  - show their big attacks as charged skills;
  - change phase at 50% HP (new skills, sometimes a new element);
  - each build has its own answer to them: interrupt, Guard, shields, killing the summons that power the attack, or bursting the boss down first.
- Enemies set reaction plans from their template too.

## Ending a fight

| Ending | Rule |
|---|---|
| Win | Every enemy is defeated, has fled or has surrendered |
| Flee | 3 AP; chance = 50% + 100% × (your Agility share − the fastest enemy's), limited to 10%–90%. Success ends the fight for the whole side. Some skills (Blood Escape) are guaranteed |
| Defeat | Every fighter on your side is at 0 HP |

**Defeat isn't death.** The player is **injured** for some time (a debuff) and loses some loot or an item; companions at 0 HP are injured too. Injury tiers and losses are in `06-progression.md`.

**Death fights** are marked before they start: tribulations, life-or-death duels, demonic ambushes. Fleeing is impossible except with skills that say "guaranteed", and losing ends the life, which leads to reincarnation.

## Stakes

What a fight costs when it goes badly (`Encounters.resolve`, decided 17 November 2026).

| Ending | Cost |
|---|---|
| Fled at full HP | Nothing |
| Fled under full HP | A Light injury |
| Fled under 50% HP | A Heavy injury |
| Fled under 20% HP | A Heavy injury and a layer of cultivation |
| Knocked out (not a death fight) | A Heavy injury, a layer of cultivation, a fifth of the stones carried, and each stack of goods carried has a 1 in 3 chance to be taken (tokens and keys stay) |
| Lost a death fight | The life ends, unless an escape (an Escape Talisman, a Nascent Soul or an Undying Body) saves it: a Crippling injury and the layer's progress |

- **A layer of cultivation:** the further-along root falls one level and its progress on the layer is gone (not below level 1). Its arts can't stay above it, and art points spent beyond what the lower root gives come back off the highest arts.
- **Killers:** from the player's realm 2, some enemies fight to kill: demonic guards (30%), bandit swordsmen and bandit mages (25%), rogue cultivators (10%). The fight is announced as one, has no Auto-battle, and losing it is death as in a death fight, but it can be fled. Story duels and bosses stay unfleeable.

## Encounters

An encounter is built to a **threat budget**. The realm an enemy shows is always its real realm; enemies differ in how deep their cultivation is (layers, techniques), not in hidden multipliers.

| Encounter | Budget | Examples |
|---|---|---|
| **Normal** | About one peer's worth of threat | One peer a few layers below; a group of 3 about a third of a peer each (5 layers below at Lv 10, 8–9 from Lv 20 up, since stats grow ×1.15 a layer); a pack of same-realm beasts with shallow cultivation (a cultivation base but few techniques); a group from the realm below |
| **Elite** | Clearly more than one peer | Several peers at your own layer (lose or flee, unless strong or not alone); a single strong elite beast |
| **Boss** | A boss fight | One boss, with charged attacks and phases |

In the world: a region's normal fight takes its levels from the region, so for a player still too low for that region (below its lowest level plus the group's offset) the group is weakened by the layers it stands above "a group this size, set below the player" (22% HP and protective Qi a layer, to 30% at least), as a fight without a region already was (playtest, Nov 2026: a Lv 4 rogue in the starting town took a Lv 2 player's layer). An elite is an Alpha and up to two of its pack, the Alpha one layer above the region's range (never into the next realm); a secret realm's boss has 2 × a peer's HP and protective Qi (`22-bestiary.md`). Damage bonuses diminish: the "dealt" multiplier's bonus counts in full up to +50% and at half past it (+80% counts as +65%; penalties untouched), so stacked passives and buffs can't run away; the fight log shows both values when it bites. HP and protective Qi grow with realm toughness (`02-stats.md`). Damage reduction diminishes the same way: the "taken" multiplier's reduction counts in full up to 50%, at half past it, and never past 75% (Iron Body's stance, skin and passives stacked to ×0.18; now ×0.34). **The heavens grow impatient:** from round 16, every hit lands 10% harder and every heal 10% weaker per round, so no fight stalls to the 30-round limit (tank against tank drew every time at realm 6). Tank pass, Nov 2026: Iron Body's Copper Skin damage bonus +40% → +20%; Iron Body power (the sim) 1.82 → 1.57 at realm 6, draws 30% → 9%; Ghost 24% → 1%; Fire + Iron 24% → 0%. **Summoners (Nov 2026):** a side loses when everyone on it who isn't a summon is down, so the AI now weighs targets by that: damage to a summon counts half (it can be raised again), felling one is worth two turns of what it does (not half its HP), and damage to a summoner counts +20% per summon it has up (to +60%). Before, the kill bonus pulled every attack onto low-HP skeletons the Ghost kept raising. Summon HP is a share of the caster's max HP only (protective Qi no longer counts). Ghost's power index 3.94 → 2.35 at realm 3 and 2.31 → 1.13 at realm 6; by duel win rate it's with the top group (81% / 84% / 35% in realms 1 / 3 / 6), no longer apart from it. The power index overstates summoners: what their summons soak doesn't count as damage taken. **Data statuses (Nov 2026):** a skill whose only effect was a data status on the target (Terror, Sleep, Charm) didn't count as needing an enemy, so it had no target and did nothing, for the player too; and the AI scored every data status at 0, so Illusion, Dark, Alchemy and others never cast their kits. Both fixed: the AI reads a data status's worth from its parts (lost turns and AP, weaker hits, softer defense, damage or healing each turn). Alchemy's duel win rate went 2% → 36% in realm 1, Shadow 34% → 47% in realm 3; Illusion and Dark barely moved, since their weakness is elsewhere (Dark grows Divine Sense but attacks with Essence). **Weapon arts (Nov 2026):** Saber, Spear, Staff and Shield had 1-AP attacks at 70% (Shield Bash: 2 AP) against Fist's 100% Straight Punch, and +10% at Lv 10 against Fist's +20%; art damage bonuses don't reach basic strikes, so Shield fought with basics. Now Quick Draw, Thrust and Staff Strike 85%, Shield Bash 1 AP; Lv 10 +20%. (Saber first got 95% and +30% to make up for its stat split; the split sweep gave it the 3 Physique : 1 Agility its doc always had, and it's back to the same numbers as the others: realm-3 duel win rate 60%.) Realm-3 duel win rate: Saber 11% → 36%, Spear 32% → 43%, Staff 23% → 35%, Shield 15% → 26%. Raising Body Refining's HP instead (+2.5% a layer) was tried and dropped: it lifted Iron Body to 96%. A skill's buff refreshes rather than stacks when the same skill lands again (a pack's Howls give +20%, not +20% per wolf). **Groups and Iron Body (Nov 2026):** a group was set a fixed number of layers below the player (3 → 5 layers), right at Lv 10 (each member a third of a peer) but past it each member kept about half a peer's stat points, so three bandits were 1.5 peers and a normal fight most builds lost (realm 3 average win 25%, realm 6 20%). A group is now set as far below as keeps the Lv 10 share of a peer's stat points, never less far than the table (`Encounters.groupOffset`): realm 3 / 6 Bandit gang 25% / 20% → 95% / 90%, realm 1 unchanged. Iron Body (realm-6 duel win rate 96%, power 2.71, fights to the 30-round limit) stacked −35% of passives with Stone Stance to the 75% cap, and its 7% Body Refining regeneration counted four times over. Stone Stance now stops the next regeneration tick (a stone doesn't heal; Deep Roots keeps it), its −60% / −70% is −45% / −50%, and Golden Body's always-on part −15% → −5%: 96% → 87%, power 2.71 → 1.53, turns to fall 30 → 18; realms 1 and 3 unchanged. Moving the impatience to round 11 was tried: fights a few rounds shorter, the same winners; it stays at round 16. **The power index's measure (Nov 2026):** hits a summoner's summons take now count as its damage taken, and every summon it raised adds its HP to its effective HP (before, what they soaked vanished: Ghost 1.84 → 1.55 at realm 6, and Beast Taming 1.67 → 1.93 at realm 1, whose beasts carry a lot of HP and are seldom hit). The crafting arts (Alchemy, Artifact Refining, Talisman, Formation) are left out of the mean they're measured against, since their strength is what they make; their low fight power lifted every other index by about 10%. **Lightning, Wood (Nov 2026):** Lightning Fork B Lv 46 Lightning Bolt 180% → 165%, Lv 36 Thunder Mark +50% → +40%, Thunder Monarch ignores 20% → 10% spell defense: realm-6 power 1.83 → 1.42 (same measure: 1.59), duel win rate 91% → 84%. Wood Lv 14 Vine Whip 90% → 80%: 1.74 → 1.54 at realm 6, 1.66 → 1.43 at realm 3. Tried and dropped: Vine Whip's lifesteal 20% → 10% (no change), the Thorn aura 15% → 10% (a few hundredths), Ghost's Lv 46 Soul Harvest 90% → 75% (Ghost won more: the AI turned to its other skills). **Basic attack (Nov 2026):** Basic Strike took 100% of the best attack value, so a mage's free strike at full Spell attack beat the art's own one-AP techniques (Vine Whip 70%) on any neutral target, and mages, rivals and auto-battle fought with little else. Now it is the weapon's attack (or bare hands), named for it, and never Spell or Soul. The player strikes with the weapon equipped; NPCs and the simulation carry their art's (Sword, Saber, Spear, Staff, Shield, Bow, Needles). Side effect, accepted: a new life with no art and no weapon fights with Physical, not the Sword Qi that balanced stats used to get, and is meant to struggle (its first boar: 60% → a few percent). **Party fights in the simulation (Nov 2026):** elites and bosses are also fought beside two companions, the realm's Iron Body and Fire Mage builds 2 layers below the player (`Simulation.companions`); the report gives each a "+ 2 companions" column and its win rate and length. First run, win rate · rounds at realms 1 / 3 / 6: Alpha Wolf 98% · 7.3, 100% · 5.3, 100% · 6.8; Sect trio 0% · 5.7, 64% · 6.7, 99% · 7.7; Bandit Chief 81% · 12.9, 100% · 8.1, 100% · 11.1 (alone, all three stay at 0–9%). Open: the realm-1 Sect trio (3 full peers) is out of a party's reach, and at realm 3 the Alpha and the boss fall short of their lengths. **Power spread (Nov 2026):** two faults in the simulation's field first. The 21 newer arts' realm-3 and realm-6 builds left their spare branch points unspent (85 at Lv 60); they now take a second art as the first nine do (Fist for Body arts, Fire for Qi arts, Lv 10 at realm 3 and Lv 25 at realm 6), which lifted most of the low end. And two-thirds of the field had a Metal or Earth root, which flattered whatever counters them; the element-neutral builds now spread over the elements. Then per art (each branch file has its numbers): Beast Taming's beast 25% HP and 60% attack, Herd Master 15% a beast (realm-1 power 1.93 → 1.15); Mountain Body (Iron Body Fork 1 B) and Deep Roots trimmed (2.54 → 1.35 at realm 6); Frost Shard, Vine Whip and Ember Flick trimmed; Illusion, Staff, Spear and Wind lifted; the precision arts +50% max HP at Lv 10. After the basic attack changed (above): Frost Shard 65% (Lv 14 67%), Vine Whip Lv 14 70%, Golden Body −3%, Mountain Body +10% HP; Talisman Master +30%, Spear Lord +15%, Hidden Sovereign +20%. Result, power index at realms 1 / 3 / 6: every fighting art's main path inside 0.75–1.35 but Fire at realm 1 (1.37, run-to-run noise is about ±0.02). With `--fork1 B`: Iron Body 1.37 at realm 3; Spear's and Staff's B paths at realm 3 and Wind's at realm 6 (area and counter paths) 0.71–0.74, which duels underrate; `--fork2 B`: Wood 1.36 at realm 6. Talisman (a crafting art) fell to 0.56 at realm 1: its talismans run out and it strikes bare-handed.

Divine Sense's "read an enemy" (from Foundation Establishment) shows an enemy's branches, so the player can tell a shallow beast from a full cultivator. Companions (later) are the answer to groups of peers.

## Target fight length

| Fight | Rounds |
|---|---|
| Normal | 3–6 |
| Elite | 6–10 |
| Boss | 10–15 |

The simulation's first job is to check builds land in these ranges.

## What the simulation reports

- Win rate and average rounds for each build against each enemy set and against each other build.
- **Power (from duels):** damage per turn, damage taken per enemy turn (net of healing and Protective Qi regeneration, not counting hits on summons), turns to fall (capped at 30), a power index against the realm's geometric mean, and the draw rate. Duels between near-equal builds are close to all-or-nothing, so this is the better measure for tuning.
- Damage per AP and per Qi for every skill, and how often each skill is chosen.
- HP left, Qi used and reactions spent per fight.
- A full log of any single fight, round by round, with the calculation of every hit.

### Running it

```bash
# removed with the old engine (30-engine-switch.md, stage 6); the v0.5 simulation is battle5.Sim5 / PartySim5
```

- Writes `target/xianxia-sim/report.md` and sample fight logs in `target/xianxia-sim/logs/`. 200 fights per matchup takes about 2 minutes.
- Options: `--runs N`, `--seed N`, `--out DIR`.
- Test content: player builds for realms 1, 3 and 6 in `src/main/resources/games/xianxia/sim/builds.json`; enemy builds and groups (wolf pack, bandits, an elite, a boss with a charged attack) in `sim/enemies.json`.
- Both sides are played by `ScoringAi`, which values each action by expected damage plus a rough worth for statuses, buffs and summons, per AP. It's a baseline: a skill the report shows as unused or weak may only be one the AI misjudges.

## Balance backlog

These are known issues from the last full simulation (2026-11-13, 200 fights per matchup), saved to fix later:

1. **Sword and Spirit Sword are the weakest builds.** They win 22–39% of duels, fall in about 3 turns at realm 6, and do badly against groups (Sword wins 2% against the bandit gang at realm 3). Sword has no defense besides Sword Barrier.
2. **Ghost is weak at realm 6.** It wins 20% of duels there, against 66% at realm 3.
3. **Iron Body and the dual build stall.** At realm 6, 20% of their duels are draws (wall against wall). Fixed dual arts are gone from the game, so the dual build was removed from the simulation (Nov 2026).
4. **The boss beats every solo build** except Fire + Iron (dual). The boss has 4× a peer's HP and a charged attack. **Decided:** bosses are party fights for the player and 2 companions (`11-sects-and-factions.md`); the simulation needs companions to test them.

5. **Lv 46 "hits twice" on 1 AP skills** doubles their damage per AP. In Water it made Water Bullet 98% of the branch's damage at realm 6, so Water's became Whirlpool +40%. The same upgrade is in Light, Dark, Wind, Shadow, Alchemy, Artifact Refining, Illusion and Sound; replace it as each goes into the engine.
6. **Since a dodged hit no longer applies its statuses** (2026-11-14), Ghost at realm 3 has a power index of 1.88 and Iron Body 1.5–1.6 at realms 3 and 6.

## Open questions

- Show exact numbers in fights all the time, or only behind "Show calculation"?
- Auto-resolve for easy fights (manual for elites and bosses)?
- More element reactions (Metal, Earth, Wind, Light and Dark have none yet).
- Whether summons can react (currently: no).


**Fork B check (Nov 2026):** the simulation takes `--fork1 B` to give every build its first fork's other path (`SimData.withFirstFork`). Realm-3 duel win rate, A → B: Iron Body 83 → 96, Beast Taming 81 → 92 (Herd Master), Shield 65 → 81 (Shield Breaker), Blood 40 → 65, Shadow 36 → 53 (Phantom), Ghost 82 → 50, Spear 48 → 36, Staff 49 → 38, Archery 29 → 16, Hidden Weapons 20 → 11; the rest within ~8 points. No B path is broken; Iron Body and Beast Taming are strong either way.

**Fork 2 check (Nov 2026):** every art now has a realm-6 sim build (the 21 that had none were generated from their realm-3 builds, Fork 2 A), and `--fork2 B` gives each its second fork's other path (`SimData.withSecondFork`). Realm-6 power index, A → B, moves less than 0.2 for every art (largest: Sound 1.38 → 1.21, Wood 1.82 → 1.98, Shield 1.28 → 1.41), so neither Lv 40 path is a trap. Realm 6 still has Iron Body on top (2.66), the crafting arts low by design (Formation 0.29, Artifact 0.43, Alchemy 0.48), and the precision arts thin (Hidden Weapons 0.56, Archery 0.62, Shadow 0.74: under 10M effective HP against 16–30M).
