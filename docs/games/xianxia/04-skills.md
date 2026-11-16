# Skills: Draft v0.3 (first battle set)

> **Engine switch (17 November 2026):** the live game no longer uses this doc's skills. Its arts are the 11 v0.5 arts in `branches/` (Thunder, Spear, Corpse, Shadow, Water, Iron Body, Fire, Fist, Ice, Saber, Sword), played on the battle5 engine (`30-engine-switch.md`). Reactions-as-AP, reaction plans and Qi costs are gone. Kept for the history and for the grid prototype, which still reads the old skills (`grid/legacy/`).

Covers the first set for the battle simulation: Sword, Fire, Lightning, Ghost, Iron Body, Blood Refining, Fist Arts. (The Element Weapon hybrid and Blood Sword were in it too; hybrids were removed on 14 November 2026.) All numbers are placeholders.

**Plan:** build and balance the battle simulation with this set first, then write everything in [Not written yet](#not-written-yet) using the tuned numbers, so ~350 skills aren't written twice.

## Reading the tables

| Column | Meaning |
|---|---|
| **Lv** | Branch level that unlocks the skill |
| **Type** | A = attack, D = defense, M = mobility / tempo, U = utility / support |
| **AP** | Action points it costs this round |
| **Cost** | Qi as a **% of max Qi** (so the number of casts per fight doesn't depend on stats), or HP as % of max HP for Blood skills |
| **CD** | Cooldown in rounds (– means none) |
| **Power** | % of the attacker's attack value for that skill's stat (below) |

### Skill mix per branch

Each branch has **4–5 attack skills, 1–2 defense, 1 mobility and 1 utility**, plus its two Lv 60 capstones. A branch can leave a category out **on purpose**; that gap is what a second art can fill (Iron Body never evades).

There's no grid, so **mobility** means: evasion (dodge, untargetable), tempo (gaining AP, acting first next round), escape (guaranteed flee) and shaking off control.

### Attack value per branch

Every stat is the attack stat for some branches, so no branch is weak in combat because of where its stat points go.

| Attack value | Formula | Used by |
|---|---|---|
| Physical | Physique × 3 + weapon | Fist, Blood, Saber, Spear, Staff, Archery, Hidden Weapons, Shadow |
| Sword Qi | (Physique + Essence) × 1.5 + weapon | Sword. Against physical defense |
| Spell | Essence × 3 + focus | Elements, Talisman |
| Soul | Divine Sense × 3 + focus | Ghost, Illusion, Sound. Uses soul defense; Soul Weaver skills ignore part of it |
| Impact | Physique × 3 + armour | Iron Body, Shield, Bloodline |
| Craft | Comprehension × 3 + own creation | Alchemy, Artifact Refining, Formation |

Damage then goes through defense, element, root match and crit as in `05-combat.md`.

### Qi

- Max Qi = 50 + Essence × 5; regen 10% of max per round. The basic attack regains 5%, Guard 10% per AP it uses.
- Costs are a % of max, so Essence raises *power*, not the number of casts. A bigger pool still resists flat Qi drain better.
- A skill can't be used without enough Qi (or HP for Blood: an HP cost can never kill you; you can't pay it if it would take you to 0).

### Equipped skills

**4 to 8 skill slots** (4 in your first realm, +1 per highest realm up to 8; `03-realms-and-levels.md`), filled from any of your branches; basic actions and reactions are always available and don't use a slot. With 9–10 skills per branch, choosing what to bring is part of the build. Perks are always active and don't use slots.

## Basic actions (everyone)

| Action | AP | Cost | Effect |
|---|---|---|---|
| Basic attack | 1 | – | 100% of your weapon's attack (bare hands: Physical); `05-combat.md`. Regains 5% Qi |
| Guard | All remaining (min 1) | – | −50% damage taken until your next round. Regains 10% Qi per AP used |
| Use item | 1 | – | Pill or talisman. 3 per fight (`09-items-and-equipment.md`) |
| Flee | 3 | – | Agility check against the fastest enemy |

Reactions (Block 1 AP, Dodge 1 AP, Counter 2 AP, Interrupt 2 AP) and the end-of-turn reaction plan are as agreed earlier; they belong in the combat doc.

## Status effects used here

What the game does now (Nov 2026): engine statuses are in `StatusType`, data statuses in `statuses.json` (a new one is a line of data), reactions in `reactions.json` (Shock and Wildfire are in the engine). "Data" marks a data status.

**Damage over time**

| Status | Effect |
|---|---|
| Burn | At the start of the carrier's turn: 10% of the caster's spell attack per stack. Max 5 stacks |
| Bleed | At the start of the carrier's turn: 5% of the attacker's physical attack per stack, doubled if the carrier spent 3+ AP last turn. Max 5 |
| Poison (data) | 3% of max HP per stack each turn, through any armour. Max 8, 3 rounds |

**Control**: resisted with control resistance (Divine Sense); each is weaker every time it's reapplied in a fight.

| Status | Effect |
|---|---|
| Paralyze | −2 AP next turn |
| Stun | No AP next turn (bosses lose 3 instead), then immune to Stun for 2 rounds |
| Knockdown | −1 AP next turn |
| Slow (Water) | −1 AP next turn (−2 with Riptide) |
| Sealed meridians | Can't use skills that cost Qi |
| Frozen (data) | −3 AP next turn, +20% physical damage taken. 1 round |
| Fear (data) | −1 AP next turn, −15% damage dealt. 2 rounds |
| Charm (data) | −2 AP next turn, can't attack. 1 round |
| Sleep (data) | Loses its turns for 2 rounds; any damage wakes it |

**Debuffs**

| Status | Effect |
|---|---|
| Weaken | −25% damage dealt |
| Armour break | −30% physical defense |
| Mark | Lightning hits on it jump to a second enemy at 50% |
| Static | The carrier's reactions and interrupts cost +1 AP |
| Wet (Water) | −20% control resistance, 2 rounds. Lightning on it: **Shock** (Paralyze, Wet removed); Fire dries it |
| Entangled (Wood) | Can't dodge or flee, 2 rounds. Fire on it: **Wildfire** (its Burn spreads to every other enemy) |
| Chill (data) | −4% dodge per stack. Max 5, 3 rounds; at 5 it becomes Frozen |
| Corrosion (data) | −6% defense per stack. Max 5, 3 rounds |
| Blind (data) | −20% damage dealt, −10% dodge. 2 rounds |

**Buffs (data)**

| Status | Effect |
|---|---|
| Iron Defense | +30% defense, 2 rounds |
| Regeneration | Heals 5% of max HP each turn, 3 rounds |
| Blessing | +10% damage dealt, −10% taken, heals 3% each turn. 3 rounds |
| Stealth | Can't be targeted, +30% damage. 1 round |
| Berserk | +30% damage dealt, +20% taken. 3 rounds |
| Diamond Stillness | Immune to damage and control for 2 rounds, but HP drops to 1 |

**Self statuses** (skills and perks put these on their own fighter)

| Status | Effect |
|---|---|
| Taunt | Single-target enemy attacks must target the taunter |
| Untargetable | Can't be chosen as a target (area attacks still hit); Untargetable (melee): melee can't target it |
| No Attack | Can't use damage skills |
| Act First | Acts first next round |
| Survive | The next killing blow leaves it at a set share of HP (once) |
| Revive | When defeated, rises with a set share of HP (once) |
| Damage / Control / Stun / AP-loss Immune | That kind of harm doesn't land |
| Soul Link | The next single-target hit goes to its summon instead |
| Iron Counter | Counters are cheaper and hit at 120% |
| Deflect | A successful block hits back (50% power by default) |
| Berserk Heart | Paying HP gives +10% damage dealt |
| HP Free | Blood skills cost no HP |
| Sword Domain | +1 extra Intent whenever Intent is gained |
| Shield | Absorbs damage up to its value before HP is lost; gone when used up or expired |

**Reactions**

| Reaction | When | Effect |
|---|---|---|
| Shock | Lightning hits Wet | Paralyze; Wet removed |
| Wildfire | Fire hits Entangled | Its Burn spreads to every other enemy |
| Deep Freeze | Chill reaches 5 | Becomes Frozen |
| Shatter | Impact hit on Frozen (Physical: +40%) | +60% damage; the ice breaks |
| Steam | Fire hits Chill | +30% damage; Chill removed |
| Venom Fire | Fire hits Poison | 8% of max HP at once; the poison burns away |
| Bloodboil | Fire hits Bleed | +25% damage |
| Rend | Metal hits Corrosion | +30% damage |
| Nightmare | Soul hit on a sleeper | Double damage; it wakes |
| Searing Light | Light hits Fear | +30% damage and Blind |
| Conduction | Metal hits Wet | +2 Corrosion |
| Frost Mire | Chill lands on Wet | +1 more Chill |
| Panic | Fear lands on a bleeding target | +1 Bleed |

## Branch skills

Each branch's skills, with their AP, cost, cooldown and level, are in its own file in `branches/`, together with its upgrades, passives, stages and forks (the pattern is in `01-paths-and-branches.md`, Branch levels).

| Branch | File | Attack value | Mechanic |
|---|---|---|---|
| Sword | `branches/sword.md` | Sword Qi | Sword Intent (max 3; 5 from Lv 30) |
| Fire | `branches/fire.md` | Spell | Burn |
| Lightning | `branches/lightning.md` | Spell | Chains, Paralyze |
| Ghost | `branches/ghost.md` | Soul | Souls (max 5; 8 from Lv 50), summons, corpses |
| Iron Body | `branches/iron-body.md` | Impact | Damage reduction, taunts, counters |
| Blood Refining | `branches/blood-refining.md` | Physical | Pays HP, stronger when hurt |
| Fist Arts | `branches/fist-arts.md` | Physical | Combo |
| Water | `branches/water.md` | Spell | Wet, Slow, healing |
| Wood | `branches/wood.md` | Spell | Entangle, life drain, regeneration |
| Metal | `branches/metal.md` | Spell | Ignores defense, Bleed, crits |
| Earth | `branches/earth.md` | Spell | Shields, Stun, Knockdown |
| Ice | `branches/ice.md` | Spell | Chill, Frozen, Shatter |
| Wind | `branches/wind.md` | Spell | Dodge, Tailwind AP, Slow |
| Light | `branches/light.md` | Spell | Blind, healing, purifying; strong against ghosts |
| Dark | `branches/dark.md` | Spell | Corrosion, drain, Seals |
| Saber | `branches/saber.md` | Physical | Armour Break, heavy blows |
| Spear | `branches/spear.md` | Physical | Ignores defense, interrupts |
| Archery | `branches/archery.md` | Physical | Ranged, Marks |
| Shadow | `branches/shadow.md` | Physical | Stealth, crits, clones |
| Hidden Weapons | `branches/hidden-weapons.md` | Physical | 1 AP needles, Poison, statuses |
| Shield | `branches/shield.md` | Impact | Cover, Taunt, bashes |
| Bloodline | `branches/bloodline.md` | Impact | Forms; Dragon Breath in the root element |
| Staff | `branches/staff.md` | Physical | Knockdowns, ripostes |
| Talisman | `branches/talisman.md` | Spell | Talismans with uses per fight, Seals |
| Formation | `branches/formation.md` | Craft | Killing and guarding arrays |
| Alchemy | `branches/alchemy.md` | Craft | Pills in combat, Poison |
| Artifact Refining | `branches/artifact-refining.md` | Craft | Puppets, flying artifacts |
| Beast Taming | `branches/beast-taming.md` | Soul | A spirit beast, or a herd |
| Illusion | `branches/illusion.md` | Soul | Fear, Charm, Confusion, Sleep |
| Sound | `branches/sound.md` | Soul | Songs kept up with AP |

**Reaction in this set:** a Lightning hit on a Burning target causes **Overload**: 50% Spell to all enemies, and the target loses its Burn stacks.

## Mix check

Shared skills + the fork skill, without capstones (A attack, D defense, M mobility, U utility):

| Branch | A | D | M | U | Total |
|---|---|---|---|---|---|
| Sword | 6 | 1 | 1 | 1 | 9 |
| Fire | 6 (+1 Inferno) | 2 | 0 (+1 Phoenix) | 0 | 9 |
| Lightning | 5 | 1 | 1 | 2 | 9 |
| Ghost | 3 (+1 Soul Weaver) | 1 | 0 | 4 (+1 Corpse Refiner) | 9 |
| Iron Body | 1 (+1 Mountain) | 6 (+1 Vajra) | 0 (deliberate) | 1 | 9 |
| Blood | 4 | 1 | 2 | 2 | 9 |
| Fist | 6 + fork skill | 1 | 1 | 0 | 9 |

## Hybrids (removed)

Removed from the game on 2026-11-14 (see `01-paths-and-branches.md`). Hybrid skills used the **Hybrid** attack value (the average of both branches' values), so they reward investing in both.

### Element Weapon: Sword (Spirit Sword, same-side)

| Hybrid level | Type | Skill | AP | Cost | CD | Effect |
|---|---|---|---|---|---|---|
| 15 | – | (perk) Infused Edge | – | – | – | Sword skills apply your element's status: Fire +1 Burn, Lightning 15% Paralyze |
| 15 | U | Spell Blade | 0 | 2 Intent | – | Cast one of your element skills that costs 2 AP or less, for 0 AP |
| 35 | A | Elemental Sword Storm | 4 | 30% | 4 | 300% to all enemies, applies your element 3 times |

### Element Weapon: Fist (cross-side)

| Hybrid level | Type | Skill | AP | Cost | CD | Effect |
|---|---|---|---|---|---|---|
| 15 | – | (perk) Infused Fists | – | – | – | Every 3rd Combo hit applies your element's status |
| 15 | A | Elemental Burst | 3 | 15% | 2 | Finisher: 120% + 20% per Combo, applies your element once per Combo |
| 30 | A | Thousand Element Fists | 4 | 25% | 4 | 8 hits of 50%, each applies your element |

### Blood Sword (cross-side)

| Hybrid level | Type | Skill | AP | Cost | CD | Effect |
|---|---|---|---|---|---|---|
| 15 | – | (perk) Blood Edge | – | – | – | Sword skills can be paid with HP instead of Qi (same %); Intent Release heals 10% of damage per Intent spent |
| 15 | A | Crimson Edge | 2 | 8% HP | – | 140%, +1 Intent, +1 Bleed |
| 30 | A | Blood Moon Slash | 4 | 20% HP | 4 | Spends all Intent: 120% + 60% per Intent to all enemies, heals 50% of the total dealt |

## Statuses as data (built 2026-11-14)

New statuses and reactions are data, so a new art needs no engine code as long as it is built from these parts.

**A status** is a line in `statuses.json`:

| Field | What it does |
|---|---|
| `kind` | BUFF, DEBUFF, DOT (also hurts each turn; cleansed like Burn), CONTROL (resisted with control resistance, weaker each time it lands, blocked by control immunity, cleansed like Stun) |
| `maxStacks`, `rounds` | How far it stacks; how many of the carrier's turns it lasts (a new application refreshes the rounds and adds stacks) |
| `mods` | Per stack, while it lasts: DAMAGE_DEALT, ELEMENT_DAMAGE, DAMAGE_TAKEN, PHYSICAL_TAKEN, DODGE, BLOCK, DEFENSE, AP_BONUS (as fractions: 0.3 is +30%) |
| `tick` | Per stack, at the start of the carrier's turn: `damage` and `heal` as fractions of max HP |
| `apLoss`, `skipTurn`, `breakOnHit` | AP lost next turn when it lands; the carrier loses its turns while it lasts; any damage ends it |
| `flags` | Engine states it switches on while it lasts: DAMAGE_IMMUNE, CONTROL_IMMUNE, STUN_IMMUNE, AP_LOSS_IMMUNE, UNTARGETABLE, UNTARGETABLE_MELEE, TAUNT, NO_ATTACK, ACT_FIRST |
| `hpOnApply`, `hpOnEnd` | HP drops to this share of max HP when it lands or ends (0: to 1 HP) |

A skill puts one on with `{ "type": "condition", "id": "iron_defense", "target": "SELF" }` (optional `stacks`, `rounds`, `chance`); a zone with `"condition": "chill"`. Example: a skill that makes you immune to damage for 2 turns but leaves you at 1 HP is the status `diamond_stillness` (flags DAMAGE_IMMUNE and CONTROL_IMMUNE, rounds 2, hpOnApply 0) and one condition effect.

The statuses now: Chill (−4% dodge a stack; 5 stacks freeze), Frozen (−3 AP, +20% physical damage taken), Poison (3% of max HP a stack a turn), Corrosion (−6% defense a stack), Blind, Fear, Charm, Sleep, Iron Defense, Regeneration, Blessing, Stealth, Diamond Stillness, Berserk. The arts' stand-ins are gone: Ice uses Chill and Frozen, Dark Corrosion, Light Blind, Alchemy and Hidden Weapons Poison, Illusion Fear, Charm and Sleep, Shadow Stealth.

**A reaction** is a line in `reactions.json`, set off by any art: `on` HIT (a hit of an element or attack type lands on a target carrying a status), APPLY (a status lands on a target carrying another) or STACKS (a status reaches N stacks); it can use the status up, deal extra damage (a share of the hit, or of the target's max HP) and put on another status (on the target, or spread to every enemy). Statuses are named either way: the engine's own (WET, BURN, BLEED…) or the data ones (chill…). The reactions now: Deep Freeze (5 Chill → Frozen), Shatter (Impact or Physical on Frozen), Steam (Fire on Chill), Venom Fire (Fire on Poison), Bloodboil (Fire on Bleed), Rend (Metal on Corrosion), Nightmare (Soul on Sleep), Searing Light (Light on Fear → Blind), Conduction (Metal on Wet → Corrosion), Frost Mire (Chill on Wet → more Chill), Panic (Fear on Bleed → more Bleed). The first ones (Overload, Shock, Wildfire) are still in the engine's code and work as before.

**What still needs code:** a behaviour that isn't one of these parts (copying an enemy's skill, swapping places), and the engine's own statuses (Burn, Bleed, Wet, Paralyze…), which stay as they are.

## The other 21 branches (built 2026-11-14)

Every branch now has its 12 skills in `skills.json` (Lv 2, 4, 6, 8, 12, 22, 32, two at 42, 52, two at 60), taken from its `branches/*.md` page, and a reward ladder in `rewards.json`: +10% damage perks at Lv 10, 30 and 50, two flavour passives per branch (e.g. Metal: crit and crit damage; Shield: block and physical defense), fork bonuses at Lv 20 (+15% to area or to single-target skills), Max HP at 38 and 58, and +20% power upgrades of the branch's own skills at 14, 16, 24, 26, 34, 36, 44, 46 and 54.

**Stand-ins (replaced 2026-11-14 by the data statuses above, except where noted).** Mechanics the engine didn't have used the nearest one it had: Chill → Slow; Frozen → Stun; Corrosion → Armour Break; Blind → Weaken; Poison → Bleed; Fear, Charm, Sleep and Confusion → Stun (Charm also Weaken); stealth → Untargetable; songs and guarding arrays → timed modifiers on all allies; killing arrays → zones; talisman uses → a cooldown (2 uses) or once per fight (1 use); illusory copies and clones → hit guards; crit chance on a skill → more power. Shadow and Hidden Weapons now take a point of Physique in their stat split (they had none and fell in a couple of hits).

**Balance (battle simulation, power index at realm 3, 1.00 = typical):** Ghost 4.6, Iron Body 2.3, Beast Taming 1.8, Lightning 1.8, Blood Sword 1.8, Wood 1.7, Fire 1.6, Water 1.6, Ice 1.5, Fist 1.4, Sword 1.4, Bloodline 1.3, Light 1.3, Metal 1.2, Sound 1.2, Earth 1.2, Blood 1.2, Illusion 0.9, Talisman 0.8, Spear 0.8, Staff 0.7, Saber 0.7, Dark 0.7, Shield 0.7, Wind 0.6, Artifact 0.6, Formation 0.5, Alchemy 0.4, Shadow 0.4, Archery 0.3, Hidden Weapons 0.3. The weakest (the agile Body branches and the crafting branches) are already +30–60% on their damage; they need their own mechanics (stealth, crits, poison) more than bigger numbers. A balance pass after the game is complete.

## The other hybrids (built, then removed 2026-11-14)

**Removed:** no fixed dual arts in the game (see `01-paths-and-branches.md`, Combining arts). The three first hybrids went too. What follows is the record of what was built.

Every hybrid then in `01-paths-and-branches.md` was built: the Element Weapon template for Saber, Spear, Staff, Archery and Hidden Weapons; the element pairs (Firestorm, Storm, Blade Rampart, Black Ice, Dawn Flame, Yin-Yang Balance, and Five Elements Harmony, which needs all five common elements); and the others (Sword Body, Ghost Sword, Formation Sword, Corpse Lord, Undying Body, Yin Sorcerer, Rune Warrior, Array Breaker, Poison Fist, Puppet General, Beast Warrior, Shadow Illusionist, Battle Monk, War Bard, Alchemist Warrior). Each has two skills, at Lv 15 and at its top level (30 cross-side, 35 same-side), and a ladder: +10% to its skills at 15, a fork at 20/25 (+10% to its area or its single-target skills), and the title at 30/35 (+10% and +5% max HP). Their skills use the same stand-ins as the branches. Fork requirements such as "Ghost (Corpse)" aren't checked yet: any Ghost and Iron Body make a Corpse Lord.

## Not written yet

The hybrids below. (The branch list that was here is done; see above.) Written after the first set is balanced in the simulation. Each branch follows the same pattern: 9–10 skills (4–5 attack, 1–2 defense, 1 mobility, 1 utility, deliberate gaps allowed) plus two Lv 60 capstones.

### Branches (23)

| Group | Branches |
|---|---|
| Qi elements (8) | Water, Wood, Metal, Earth, Ice, Wind, Light, Dark |
| Other Qi branches (7) | Talisman, Formation, Alchemy, Artifact Refining, Beast Taming, Illusion, Sound |
| Body branches (8) | Saber, Spear, Archery, Shadow, Hidden Weapons, Shield, Bloodline, Staff |

### Hybrids

| Group | Hybrids |
|---|---|
| Element Weapon template (5 weapons left) | Saber, Spear, Staff, Archery, Hidden Weapons |
| Element pairs (7) | Firestorm, Storm, Blade Rampart, Black Ice, Dawn Flame, Yin-Yang Balance, Five Elements Harmony |
| Other hybrids (15) | Sword Body, Ghost Sword, Formation Sword, Corpse Lord, Undying Body, Yin Sorcerer, Rune Warrior, Array Breaker, Poison Fist, Puppet General, Beast Warrior, Shadow Illusionist, Battle Monk, War Bard, Alchemist Warrior |

### Also still to write

- Element reactions beyond Overload (the full matchup table belongs in the combat doc).
- Fork 2 (Lv 40) effects on skills, and the per-level rewards (`01-paths-and-branches.md`, Branch levels), for every branch except Fire.
- Element-specific effects for the Element Weapon template with the 8 elements not in the first set.

Rough size: ~270 branch skills (the ~80 hybrid skills were removed).

## Open questions

- Skill upgrades (2–3 upgrade choices per skill) proposed earlier and not decided.
- Fork 2 for each branch can change or upgrade some of these skills.
- Lightning and Blood each have two tempo skills (Flash, Thunder Step; Blood Rush, Blood Escape). Watch them in the simulation: extra AP is the strongest effect in an AP system.
- Balance: the simulation should check damage per AP, Qi per fight, and how fast each build wins and loses.
