# Skills: Draft v0.2 (first battle set)

Covers the first set for the battle simulation: Sword, Fire, Lightning, Ghost, Iron Body, Blood Refining, Fist Arts, the Element Weapon hybrid (Sword and Fist) and Blood Sword. All numbers are placeholders.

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

Each branch has **4–5 attack skills, 1–2 defense, 1 mobility and 1 utility**, plus its two Lv 60 capstones. A branch can leave a category out **on purpose**; that gap is what makes hybrids worth it (Iron Body never evades).

There's no grid, so **mobility** means: evasion (dodge, untargetable), tempo (gaining AP, acting first next round), escape (guaranteed flee) and shaking off control.

### Attack value per branch

Every stat is the attack stat for some branches, so no branch is weak in combat because of where its stat points go.

| Attack value | Formula | Used by |
|---|---|---|
| Physical | Strength × 3 + weapon | Sword, Fist, Blood, Saber, Spear, Staff, Archery, Hidden Weapons, Shadow |
| Spell | Essence × 3 + focus | Elements, Talisman |
| Soul | Sense × 3 + focus | Ghost, Illusion, Sound. Uses spell defense; Soul Weaver skills ignore part of it |
| Impact | Body × 3 + armour | Iron Body, Shield, Bloodline |
| Craft | Comprehension × 3 + own creation | Alchemy, Artifact Refining, Formation |
| Hybrid | Average of the two branches' attack values | Hybrid skills |

Damage then goes through defense, element, root match, realm gap and crit as in `02-stats.md`.

### Qi

- Max Qi = 50 + Essence × 5; regen 10% of max per round. Basic Strike regains 5%, Guard 10% per AP it uses.
- Costs are a % of max, so Essence raises *power*, not the number of casts. A bigger pool still resists flat Qi drain better.
- A skill can't be used without enough Qi (or HP for Blood: an HP cost can never kill you; you can't pay it if it would take you to 0).

### Equipped skills

**8 skill slots**, filled from any of your branches and hybrids; basic actions and reactions are always available and don't use a slot. With 9–10 skills per branch plus hybrids, choosing what to bring is part of the build. Perks are always active and don't use slots.

## Basic actions (everyone)

| Action | AP | Cost | Effect |
|---|---|---|---|
| Basic Strike | 1 | – | 100% of your highest attack value. Regains 5% Qi |
| Guard | All remaining (min 1) | – | −50% damage taken until your next round. Regains 10% Qi per AP used |
| Use item | 1 | – | Pill or talisman. Limited per fight |
| Flee | 3 | – | Agility check against the fastest enemy |

Reactions (Block 1 AP, Dodge 1 AP, Counter 2 AP, Interrupt 2 AP) and the end-of-turn reaction plan are as agreed earlier; they belong in the combat doc.

## Status effects used here

| Status | Effect |
|---|---|
| Burn | Per stack: 10% of the caster's Spell value at the start of each round. Max 5 stacks; loses 1 stack per round |
| Bleed | Per stack: 5% of the attacker's Physical value per round, doubled on any round the target spends 3+ AP. Max 5; loses 1 per round |
| Paralyze | −2 AP next round |
| Stun | No AP next round. Afterwards immune to Stun for 2 rounds. Bosses lose 3 AP instead |
| Knockdown | −1 AP next round |
| Sealed meridians | Can't use skills that cost Qi (basic actions and HP-cost skills still work) |
| Taunt | Single-target enemy attacks must target the taunter |
| Weaken | −25% damage dealt |
| Armour break | −30% physical defense |
| Shield | Absorbs damage up to its value before HP is lost; disappears when used up or when it expires |
| Untargetable | Can't be chosen as a target (area attacks still hit unless the skill says otherwise) |

Control effects (Paralyze, Stun, Knockdown, Sealed meridians) are resisted with Sense, and each one is weaker every time it is reapplied in the same fight.

## Sword: Physical, Sword Intent (max 3; 5 from Lv 40)

| Lv | Type | Skill | AP | Cost | CD | Effect |
|---|---|---|---|---|---|---|
| 1 | A | Quick Slash | 1 | – | – | 90%. +1 Intent |
| 3 | A | Piercing Thrust | 2 | 5% | – | 150%, ignores 20% defense. +1 Intent |
| 5 | D | Sword Barrier | 2 | 10% | 3 | Flying swords circle you: blocks 1 hit per Intent you hold, without spending Intent. Lasts until your next round |
| 8 | A | Sword Qi Wave | 2 | 10% | – | 80% to all enemies. +1 Intent |
| 12 | D | Riposte Stance | 1 | 5% | 2 | The next melee hit on you this round is blocked and countered for 80%. +1 Intent |
| 15 | M | Sword Riding | 2 | 10% | 4 | Untargetable by melee for 1 round; you act first next round |
| 20 | A | Intent Release | 2 | 10% | – | Spends all Intent: 100% + 60% per Intent |
| 25 | U | Clear Sword Heart | 1 | 5% | 4 | Removes 1 control effect from yourself. +1 Intent |
| 30 | A | Flying Swords | 3 | 15% | 1 | 3 hits of 70% on random enemies. +1 Intent |
| 45 | U | Sword Domain | 3 | 25% | 5 | 3 rounds: sword skills give +1 extra Intent; enemies who hit you in melee take 30% |
| 60 | A | Heaven-Severing Sword (Sword Heart) | 5 | 40% | 4 | Spends all Intent: 400% + 100% per Intent, ignores realm suppression |
| 60 | A | Ten Thousand Swords Return (Myriad) | 5 | 40% | 4 | 8 hits of 80%, spread over all enemies |

## Fire: Spell, Burn

| Lv | Type | Skill | AP | Cost | CD | Effect |
|---|---|---|---|---|---|---|
| 1 | A | Fireball | 2 | 8% | – | 120%, +1 Burn |
| 3 | A | Ember Flick | 1 | 4% | – | 60%, +1 Burn |
| 5 | D | Flame Shield | 2 | 12% | 3 | Shield worth 20% of your max HP for 2 rounds; when it breaks, the attacker gets 2 Burn |
| 8 | A | Blazing Wave | 3 | 15% | 1 | 80% to all enemies, +1 Burn each |
| 12 | A | Ignite | 1 | 6% | 1 | Detonates Burn: 40% per stack, removes the stacks |
| 15 | M | Smoke Veil | 1 | 8% | 3 | +30% dodge until your next round |
| 20 | D | Fire Cloak | 2 | 12% | 4 | 3 rounds: +20% fire damage; melee attackers get 2 Burn |
| 25 | U | Cauterize | 1 | 6% | 3 | Removes Bleed and Poison from you or an ally, heals 10% of their max HP |
| 30 | A | Meteor | 4 | 25% | 3 | 250% to one target and 100% to the others, +3 Burn on the target |
| 45 | A | Sea of Flames | 4 | 30% | 5 | Zone for 3 rounds: every enemy gains 1 Burn each round |
| 60 | A | Sun Descends (Inferno) | 5 | 40% | 4 | 200% to all enemies, sets every enemy to max Burn |
| 60 | D | Phoenix Rebirth (Phoenix) | 3 | 30% | once per fight | Heals 50% HP; the next time you would be defeated this fight, you revive at 30% |

## Lightning: Spell, chains, cheap AP

| Lv | Type | Skill | AP | Cost | CD | Effect |
|---|---|---|---|---|---|---|
| 1 | A | Spark | 1 | 5% | – | 70%, 20% chance to Paralyze |
| 3 | A | Lightning Bolt | 2 | 10% | – | 130%, chains to 1 more enemy at 50% |
| 5 | D | Lightning Barrier | 2 | 12% | 3 | The next 2 hits on you deal −40%; attackers have a 20% chance to be Paralyzed |
| 8 | M | Thunder Step | 1 | 6% | 2 | +25% dodge until your next round; your next Lightning skill costs 1 AP less |
| 12 | A | Chain Lightning | 3 | 15% | 1 | 100%, jumps up to 4 times, −15% per jump |
| 15 | M | Flash | 1 | 10% | 4 | You act first next round, with +1 AP |
| 20 | U | Thunder Mark | 1 | 6% | – | Marks a target for 3 rounds: Lightning hits on it deal +30% and always chain from it |
| 25 | U | Static Field | 2 | 12% | 3 | All enemies' reactions cost 1 AP more next round |
| 30 | A | Thunderclap | 3 | 20% | 3 | 120% to all enemies, 35% chance to Stun one random target |
| 45 | U | Storm Body | 2 | 20% | 5 | 3 rounds: Lightning skills cost 1 AP less (min 1); attackers have a 20% chance to be Paralyzed |
| 60 | A | Nine Heavens Thunder Net (Chain Thunder) | 5 | 40% | 4 | 100%, jumps 10 times with no falloff |
| 60 | A | Judgement Bolt (Heaven's Wrath) | 5 | 40% | 4 | 500% to one target, guaranteed Stun |

**Reaction in this set:** a Lightning hit on a Burning target causes **Overload**: 50% Spell to all enemies, and the target loses its Burn stacks.

## Ghost: Soul, Souls (max 5) and summons

- **Souls:** +1 whenever any non-summon fighter dies, and from some skills.
- **Corpses:** a defeated enemy leaves a corpse that Ghost skills can use.
- **Summon cap:** 1 + Sense ÷ 25. Summons take their own turns with their own AP and attack with a share of your Soul value.

| Lv | Type | Skill | AP | Cost | CD | Effect |
|---|---|---|---|---|---|---|
| 1 | A | Soul Bolt | 2 | 8% | – | 110%, ignores 50% spell defense |
| 3 | U | Raise Skeleton | 2 | 1 Soul, 10% | – | Summons a Skeleton: 30% of your HP, 2 AP, attacks for 60% |
| 5 | D | Spirit Body | 1 | 1 Soul | 3 | You become incorporeal: physical damage to you −50% until your next round |
| 8 | A | Soul Harvest | 1 | 5% | – | 60%; if the target is below 30% HP, +1 Soul |
| 12 | U | Curse of Weakness | 2 | 10% | 2 | Weaken on one target for 3 rounds |
| 15 | M | Ghost Walk | 2 | 1 Soul | 4 | Untargetable for 1 round, but you can't attack during it |
| 20 | A | Corpse Explosion | 2 | 10% | 1 | Destroys one of your summons or a corpse: 150% to all enemies |
| 25 | D | Soul Link | 1 | 5% | 2 | One of your summons takes the next single-target hit meant for you |
| 30 | U | Ghost Swarm | 3 | 2 Souls, 20% | 3 | 3 Wraiths for 2 rounds: fragile, 1 AP each, attack for 80% |
| 45 | U | Netherworld Gate | 4 | 3 Souls, 30% | 5 | Summons a Ghost General for the rest of the fight: 60% of your HP, 3 AP, attacks for 120% |
| 60 | U | Army of the Dead (Corpse Refiner) | 5 | all Souls, 40% | once per fight | Raises every corpse in the fight as a Skeleton, ignoring the summon cap |
| 60 | A | Soul Devour (Soul Weaver) | 5 | 40% | 4 | 300% to one target; if it dies, +3 Souls and heal 30% |

Ghost leans on summons (utility) instead of direct attacks; its summons do most of its damage.

## Iron Body: Impact, tank

| Lv | Type | Skill | AP | Cost | CD | Effect |
|---|---|---|---|---|---|---|
| 1 | A | Shoulder Charge | 1 | – | – | 80%, Taunt for 1 round |
| 3 | D | Iron Skin | 1 | 5% | 2 | −30% damage taken for 2 rounds |
| 8 | D | Provoke | 1 | 5% | 2 | Taunts all enemies for 1 round; +20% block |
| 12 | D | Iron Counter | 1 | 5% | 2 | This round, Counter reactions cost 1 AP instead of 2 and deal 120% |
| 15 | U | Shake Off | 1 | – | 3 | Removes all control effects from yourself |
| 20 | D | Stone Stance | All remaining (min 2) | – | – | −60% damage taken, immune to AP loss until your next round; heals 5% HP per AP used |
| 25 | U | Iron Will Shout | 2 | 10% | 4 | Allies get +20% defense for 2 rounds |
| 30 | D | Unyielding | 2 | 10% | 5 | The next hit within 3 rounds that would defeat you leaves you at 1 HP |
| 45 | D | Retaliation Aura | 3 | 20% | 5 | 3 rounds: reflects 25% of damage taken |
| 60 | D | Diamond Body (Vajra) | 4 | 30% | 5 | Immune to damage for 1 round, immune to control for 3 rounds |
| 60 | D | Mountain Heart (Mountain) | 4 | 30% | once per fight | Heals 40% HP; +30% max HP for the rest of the fight |

Deliberate gap: **no mobility**. Tanks don't evade; a hybrid can add it.

## Blood Refining: Physical, pays HP

**Perk link:** stronger when hurt (+1% damage per 2% HP missing at Lv 10, upgraded by the forks).

| Lv | Type | Skill | AP | Cost | CD | Effect |
|---|---|---|---|---|---|---|
| 1 | A | Blood Strike | 1 | 5% HP | – | 110% |
| 3 | M | Blood Rush | 1 | 8% HP | once per round | +2 AP this round (net +1). The Blood identity: HP turns into actions |
| 5 | D | Blood Shield | 1 | 10% HP | 3 | Shield worth twice the HP paid, for 2 rounds |
| 8 | A | Leech Cut | 2 | 6% HP | – | 130%, heals 50% of the damage dealt |
| 12 | U | Blood Frenzy | 2 | 10% HP | 4 | 3 rounds: +30% damage, −15% defense |
| 15 | M | Blood Escape | 2 | 20% HP | 5 | Guaranteed escape from the fight; or, if you stay, untargetable for 1 round and you act first next round |
| 20 | A | Crimson Burst | 3 | 15% HP | 2 | 100% to all enemies, heals 25% of the total dealt |
| 25 | U | Blood Transfusion | 1 | 10% HP | 3 | Heals an ally for 20% of their max HP |
| 30 | A | Hemorrhage | 2 | 8% HP | 1 | 90%, +3 Bleed |
| 45 | U | Berserk Heart | 2 | – | 5 | 3 rounds: your HP costs give +10% damage each, and can't take you below 1 HP |
| 60 | A | Sea of Blood (Blood Demon) | 5 | 30% HP | 4 | 200% to all enemies, heals 60% of the total dealt |
| 60 | M | Asura Rampage (Berserker) | 5 | 25% HP | once per fight | 3 rounds: +2 AP each round, immune to Stun and fear |

## Fist Arts: Physical, combos

**Combo:** each Fist skill used in the same round adds 1 Combo; each Combo gives +10% damage to later Fist skills that round. Resets at the end of your round.

| Lv | Type | Skill | AP | Cost | CD | Effect |
|---|---|---|---|---|---|---|
| 1 | A | Jab | 1 | – | – | 60% |
| 3 | A | Straight Punch | 1 | 3% | – | 100% |
| 5 | D | Deflecting Palm | 1 | 5% | 2 | This round, your Block reactions also counter for 50% |
| 8 | A | Sweeping Kick | 2 | 5% | 1 | 70% to all enemies, 20% chance of Knockdown |
| 12 | A | Inner Palm | 2 | 8% | – | 120%, ignores 30% defense |
| 15 | M | Swift Steps | 1 | 5% | 2 | +25% dodge until your next round; your next Fist skill gives +1 extra Combo |
| 20 | A | Flurry | 3 | 12% | 1 | 5 hits of 40%; each hit counts as a Combo |
| 25 | U | Pressure Point Strike | 2 | 8% | 3 | 60%, Sealed meridians for 1 round |
| 30 | U | Breathing Rhythm | 1 | 5% | 3 | Your next 3 Fist skills this round cost 1 AP less (min 1) |
| 45 | A | Dragon Ascending Strike | 3 | 20% | 2 | 150% + 20% per Combo this round; target loses 2 AP next round |
| 60 | A | Hundred Fists of Heaven (Fist Saint) | 5 | 35% | 4 | 10 hits of 50%; each hit counts as a Combo |
| 60 | A | Heaven-Splitting Palm (Palm Master) | 5 | 35% | 4 | 400%, ignores all defense |

## Mix check

| Branch | A | D | M | U | Total (without capstones) |
|---|---|---|---|---|---|
| Sword | 5 | 2 | 1 | 2 | 10 |
| Fire | 5 | 2 | 1 | 1 | 9 (+1 D capstone) |
| Lightning | 4 | 1 | 2 | 3 | 10 |
| Ghost | 3 | 2 | 1 | 4 | 10 |
| Iron Body | 1 | 7 | 0 (deliberate) | 2 | 10 |
| Blood | 4 | 1 | 2 | 3 | 10 |
| Fist | 6 | 1 | 1 | 2 | 10 |

## Hybrids

Hybrid skills use the **Hybrid** attack value (the average of both branches' values), so they reward investing in both.

### Element Weapon: Sword (Spirit Sword, same-side)

| Hybrid level | Type | Skill | AP | Cost | CD | Effect |
|---|---|---|---|---|---|---|
| 15 | – | (perk) Infused Edge | – | – | – | Sword skills apply your element's status: Fire +1 Burn, Lightning 15% Paralyze |
| 15 | U | Spell Blade | 0 | 2 Intent | – | Cast one of your element skills that costs 2 AP or less, for 0 AP |
| 45 | A | Elemental Sword Storm | 4 | 30% | 4 | 300% to all enemies, applies your element 3 times |

### Element Weapon: Fist (cross-side)

| Hybrid level | Type | Skill | AP | Cost | CD | Effect |
|---|---|---|---|---|---|---|
| 15 | – | (perk) Infused Fists | – | – | – | Every 3rd Combo hit applies your element's status |
| 15 | A | Elemental Burst | 3 | 15% | 2 | Finisher: 120% + 20% per Combo, applies your element once per Combo |
| 35 | A | Thousand Element Fists | 4 | 25% | 4 | 8 hits of 50%, each applies your element |

### Blood Sword (cross-side)

| Hybrid level | Type | Skill | AP | Cost | CD | Effect |
|---|---|---|---|---|---|---|
| 15 | – | (perk) Blood Edge | – | – | – | Sword skills can be paid with HP instead of Qi (same %); Intent Release heals 10% of damage per Intent spent |
| 15 | A | Crimson Edge | 2 | 8% HP | – | 140%, +1 Intent, +1 Bleed |
| 35 | A | Blood Moon Slash | 4 | 20% HP | 4 | Spends all Intent: 120% + 60% per Intent to all enemies, heals 50% of the total dealt |

## Not written yet

Written after the first set is balanced in the simulation. Each branch follows the same pattern: 9–10 skills (4–5 attack, 1–2 defense, 1 mobility, 1 utility, deliberate gaps allowed) plus two Lv 60 capstones.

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
- Fork 2 (Lv 50) effects on skills, for every branch including the first set.
- Element-specific effects for the Element Weapon template with the 8 elements not in the first set.

Rough size: ~270 branch skills and ~80 hybrid skills.

## Open questions

- Skill upgrades (2–3 upgrade choices per skill) proposed earlier and not decided.
- Fork 2 for each branch can change or upgrade some of these skills.
- Lightning and Blood each have two tempo skills (Flash, Thunder Step; Blood Rush, Blood Escape). Watch them in the simulation: extra AP is the strongest effect in an AP system.
- Balance: the simulation should check damage per AP, Qi per fight, and how fast each build wins and loses.
