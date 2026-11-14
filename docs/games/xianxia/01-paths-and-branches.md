# Paths and Branches: Draft v0.6

Working title: xianxia build game (code name not chosen yet; this folder will be renamed).

## How it works

```
Qi Refining / Body Refining   Lv 0–60   cultivation bases (roots), raised by cultivating; each has its own realm
└─ Branch cultivation         Lv 0–60   e.g. Sword Cultivation, Fire Cultivation; raised with that root's branch points
    └─ A reward every 2 levels; one perk per branch, upgraded every 10 levels
```

- **Roots are the cultivation base.** They rise by cultivation, not by points, and each has its own realm (Qi: Qi Condensation…; Body: Skin Tempering…). See `03-realms-and-levels.md`.
- **Every root layer** upgrades that root's modifiers, gives **1 branch point** for that root's branches and stat points (about 15% more each layer); every major breakthrough gives **+5 branch points**. Qi points only go to Qi branches, Body points only to Body branches.
- A branch can never be higher than its own root ("the foundation must hold"). The only other requirement is a **manual**: one to start the branch, and the next volume for each new realm of it (`11-sects-and-factions.md`). A new character with a manual can put the first point into a branch at root Lv 1.
- **Branches shape their root's stat points** with their split of 4 (weighted by branch level), and **every even branch level** gives a reward (pattern below).
- **Each branch has one perk.** It unlocks at Lv 10 and is upgraded at every stage; every upgrade adds to the previous one, nothing is replaced.
- **Forks:** two stages offer a choice of two upgrades. The choice is permanent, and can only be changed with a rare item. Fork 2's options depend on the Fork 1 choice.
- **At least one option of every fork must change how you play**, not just a number; otherwise one option is simply better and everyone picks it.
- **No permanent immunities.** A branch reward gives at most 60% resistance to a status, and all sources together at most 75% (`02-stats.md`, Resistances), so no branch makes another branch's power useless. Root breakthrough rewards give no immunities at all.
- **All unlocked perks are always active.**
- **Titles** are the names of a perk's current level (Sword Cultivator, Sword Master, Sword Immortal…). The top title follows the first fork.
- Combat is in AP rounds: effects that slow an enemy down take AP away from their next round.

### Branch levels (every branch)

The same pattern in every branch, so players know what's coming and every branch is written to the same slots:

| Level in the realm | Reward |
|---|---|
| x2 | **Skill** (a new skill) |
| x4 | **Upgrade** (an existing skill gets stronger or gains an effect) |
| x6 | **Upgrade** (often different per fork) |
| x8 | **Passive** (always on, one signature passive per realm) |
| x0 | **Stage** (perk, title or fork) |

**Exception: realm 1 (Lv 2, 4, 6, 8) gives four skills**, so a new character has a full kit.

**Element branches:** the Lv 48 passive always weakens the element that counters yours (Fire: Water ×0.75 → ×0.9; Lightning: Earth). Ghost does the same against Light.

| Stage | Level | Reward |
|---|---|---|
| 1 | 10 | Perk unlocked, first title |
| 2 | 20 | **Fork 1** (choose A or B) |
| 3 | 30 | Perk upgrade, second title |
| 4 | 40 | **Fork 2** (two options for each Fork 1 choice) |
| 5 | 50 | Perk upgrade, third title |
| 6 | 60 | Top title, capstone skill |

Every branch therefore has **30 rewards**: 9 skills + a capstone, 10 upgrades, 5 passives and 6 stages. Two forks with two options each give 4 versions of every branch. After Fork 1, rewards marked per fork differ (for example a different Lv 42 skill).

The first branch written in full is Fire: `branches/fire.md`. Each branch gets its own file in `branches/`.

### Example: Sword Cultivation stages

```
Lv 10  Sword Cultivator     +10% sword damage, Sword Intent unlocked (max 3)

Lv 20  Fork 1 ─┬─ A. Sword Heart:     +20% damage (30% total), finishers use all Intent for ×1.5
               └─ B. Myriad Swords:   +10% damage (20% total), every sword skill also hits 1 random extra enemy

Lv 30  Sword Master         Intent max 5 (both forks)

Lv 40  Fork 2 ─┬─ A. Unbroken Edge:   +10% crit, crits refund 1 AP
               └─ B. Sword Ward:      unused Intent blocks 10% damage per stack
               (first pass; to be split per Fork 1 choice like Fire)

Lv 50  Third title (to be named)

Lv 60  Sword Immortal (Fork 1 A) / Sword Sovereign (Fork 1 B), capstone skill
```

All numbers in this doc are placeholders.

## Crafting branches

Alchemy, Artifact Refining, Talisman and Formation are both combat branches and crafting skills. Crafting doesn't have its own points: **a crafter's strength comes from what they make**. Their levels unlock recipes and raise the quality of what they make (pills, artifacts, talismans, arrays), and their best combat tools are their own creations. Choosing to be a crafter is a build choice like any other. Rules in `10-crafting.md`.

Alchemy, Artifact Refining and Formation skills use **Comprehension** as their attack stat (see `02-stats.md`), so those branches aren't weaker in combat for putting points into Comprehension.

## Qi side: element branches (10)

Every element is its own branch, so a character can cultivate several.

| Element | Root rarity | Role | Mechanic | Fork 1 at Lv 20 (choose one) |
|---|---|---|---|---|
| Fire | Common | Damage | Burn that stacks | Inferno (area burn) / Phoenix (burn heals you, revive once) |
| Water | Common | Control and healing | Slow, cleanse | Tide (big waves, targets get −1 AP next round) / Spring (heals, purifies) |
| Wood | Common | Regeneration | Entangle, life drain | Verdant (regen, healing the team) / Thorn (entangle, reflects damage) |
| Metal | Common | Piercing | Ignores defense, bleed | Blade Rain (many cuts, bleed) / Steel Will (crits, armour break) |
| Earth | Common | Defense | Shields, stun | Bedrock (big shields) / Quake (area stuns) |
| Lightning | Rare | Speed and stuns | Chains between enemies, cheap AP | Chain Thunder (jumps to many) / Heaven's Wrath (one huge strike) |
| Ice | Rare | Freezing | Freeze, shatter bonus | Frost (slow everything) / Shatter (frozen enemies take ×2) |
| Wind | Rare | AP and dodge | AP regained | Gale (extra AP) / Tempest (area, enemies get −1 AP next round) |
| Light | Heavenly (rarest) | Holy, healing | Blind, purify, strong against Dark and ghosts | Radiance (area holy damage, blind) / Sanctuary (heals, shields, removes curses) |
| Dark | Heavenly (rarest) | Corrosion, curses | Drains Qi and HP, strong against Light | Abyss (corrosion that lowers defense over time) / Eclipse (silences, steals buffs) |

Lv 60 titles for the element branches are still to be named (Fire: Inferno Sovereign / Immortal Phoenix).

### Roots and elements

- Common roots: Metal, Wood, Water, Fire, Earth. Rare: Lightning, Ice, Wind. Heavenly: Light, Dark.
- With the matching root, an element branch can reach Lv 60 and gets the root match bonus. Without it, the branch stops at Lv 30 (`08-origins-and-roots.md`).
- Light and Dark oppose each other: each deals extra damage to the other. Light is also strong against ghosts.
- The full element matchup table (the five-element cycle plus the rare and heavenly elements) belongs in the combat doc.

## Qi side: other branches (9)

| Branch | Role | Unique mechanic | Fork 1 at Lv 20 (choose one) | Lv 60 title |
|---|---|---|---|---|
| Sword | Burst | Sword Intent stacks | Sword Heart (one sword, huge finishers) / Myriad Swords (flying sword swarm, hits many) | Sword Immortal / Sword Sovereign |
| Ghost | Summoner | Souls → summons | Corpse Refiner (tough corpse soldiers) / Soul Weaver (ghosts, soul damage ignores armour) | Corpse Emperor / Netherworld King |
| Talisman | Utility burst (crafting) | Prepared talismans, 1 AP each | Battle Talisman (damage) / Seal Master (seals meridians, binds) | Talisman Sage / Heaven Sealer |
| Formation | Battlefield control (crafting) | Zones lasting several rounds | Killing Array (damaging zones) / Guardian Array (shields, buffs) | Array Grandmaster / Heavenly Bastion |
| Alchemy | Support / poison (crafting) | Pills in combat, poison stacks | Pill Sage (heals, buffs) / Poison Master (stacking poison, debuffs) | Pill Immortal / Myriad Poison Ancestor |
| Artifact Refining | Puppets / gear (crafting) | Puppets that use AP; refines gear | Puppeteer (war puppets) / Treasure Master (stronger artifacts) | Puppet Lord / Artifact Sage |
| Beast Taming | Companion | One spirit beast that grows with you | Beast Bond (fight side by side, you and the beast share buffs) / Herd Master (several smaller beasts) | Beast Sovereign / Primal Shepherd |
| Illusion | Mind control | Fear, charm, confusion | Dream Weaver (sleep, illusions) / Heart Demon (fear, madness damage) | Dream Lord / Heart Demon Sovereign |
| Sound | Buffs / debuffs | Songs that stay active while you keep paying AP | War Song (party buffs) / Soul-Rending Melody (area debuff and damage) | Celestial Musician / Requiem Master |

"Heart Demon" is used by Illusion; other features (such as breakthrough trials) should use a different name.

## Body side (11 branches)

| Branch | Role | Unique mechanic | Fork 1 at Lv 20 (choose one) | Lv 60 title |
|---|---|---|---|---|
| Iron Body | Tank | Damage reduction, taunt | Vajra Body (unbreakable: damage reduction, immune to control) / Mountain Body (huge HP, regenerates) | Indestructible Body / Mountain God |
| Fist Arts | Combo fighter | Hit chains with cheap AP | Fist Saint (combo strikes) / Palm Master (qi-infused palms, inner damage) | Fist Saint Ancestor / Heaven-Splitting Palm |
| Blood Refining | Demonic berserker | Pay HP, stronger when hurt | Blood Demon (life drain) / Berserker (rage, ignores pain) | Blood Ancestor / Asura |
| Saber | Heavy hitter | Heavy blows that break armour | Saber Saint (single huge cuts) / Whirlwind (wide sweeps) | Saber God / Cyclone Saber |
| Spear | Pierce | Ignores part of defense, interrupts | Dragon Spear (piercing thrusts) / Halberd (sweeps, control) | Spear God / War God |
| Archery | Ranged | Aimed shots, mark targets | Divine Archer (big single shots) / Rain of Arrows (area) | Sun-Shooting Archer / Arrow Storm |
| Shadow | Assassin | Stealth, crits, high dodge | Shadow Blade (backstab burst) / Phantom (dodge, clones) | Shadow Sovereign / Phantom Lord |
| Hidden Weapons | Ranged and status | Needles and darts at 1 AP that apply status effects | Thousand Needles (many small hits, stacks statuses) / Silent Needle (crits, can't be dodged) | Thousand Hands Master / Silent Death |
| Shield | Protector | Blocks for allies, shield bash | Bulwark (guards allies, taunt) / Shield Breaker (bashes that stun) | Unbreakable Wall / Shield Tyrant |
| Bloodline | Transformation | Awakens a beast bloodline, changes form for a few rounds | Beast Blood (brute form: more Physique) / Dragon Blood (scaled form, breath of your root element) | Primordial Beast / True Dragon |
| Staff | Control | Sweeps, knockdowns, ripostes | Dancing Staff (combos, knockdowns) / Still Staff (ripostes, counters) | Staff Sage / Staff Ancestor |

Every Body branch has its own file in `branches/`, with Fork 2.

## Hybrids

> **Removed (14 November 2026, the player's call):** there are no fixed dual arts. Players raise whatever arts they think suit their build (one deep, two even, three…), and how the arts combine is theirs to find, as in Divinity: Original Sin 2: through the element reactions (Wet + Lightning, Fire + Entangled…) and how one art's skills set up another's. Raising Lightning and Fist is a "thunder fist" in all but name. The design below is kept for reference only; none of it is in the game.

A hybrid perk unlocks when both of its branches reach Lv 15. It follows the same pattern, based on the **lower** of the two branch levels.

**Cross-side hybrids** (one Qi branch + one Body branch) have lower milestones, because they need both roots and so cost more points. Both columns are set so the builds in `03-realms-and-levels.md` (What builds look like) can reach the top hybrid title:

| Milestone | Same-side hybrid | Cross-side hybrid |
|---|---|---|
| Hybrid perk unlocked | 15 | 15 |
| Fork (choose A or B) | 25 | 20 |
| Upgrade, top hybrid title | 35 | 30 |

A requirement in brackets, such as "Ghost (Corpse)", means that Fork 1 option must have been chosen.

### Element Weapon template

One hybrid design for every weapon branch, flavoured by whichever element it is paired with, so the list doesn't grow with every element or weapon:

| Weapon branch | Side | Examples |
|---|---|---|
| Sword (Spirit Sword, the magic swordsman) | Same-side | Flame Sword, Frost Sword, Thunder Sword, Radiant Sword, Abyss Sword |
| Saber | Cross-side | Flame Saber, Thunder Saber |
| Spear | Cross-side | Frost Spear, Wind Spear |
| Fist Arts | Cross-side | Thunder Fist, Flame Fist, Earth-Shaking Fist |
| Staff | Cross-side | Earth Staff, Water Staff |
| Archery | Cross-side | Wind Arrow, Ice Arrow, Light Arrow |
| Hidden Weapons | Cross-side | Thunder Needle, Ice Needle |

Element-infused weapon skills; each element adds its own effect to the shared perk: a Flame weapon burns, a Frost weapon freezes, a Radiant weapon blinds.

### Element pairs (same-side)

| Hybrid | Needs | Plays as |
|---|---|---|
| Firestorm | Fire + Wind | Spreading area burn |
| Storm | Water + Lightning | Chain stuns on wet enemies |
| Blade Rampart | Earth + Metal | Shields that cut attackers |
| Black Ice | Ice + Dark | Freeze that drains Qi |
| Dawn Flame | Light + Fire | Holy burn, heals allies |
| Yin-Yang Balance | Light + Dark | Switches between the two each round; very rare |
| Five Elements Harmony | All five common elements at Lv 15+ | Rare top title; all five-element reactions stronger |

### Other hybrids

| Hybrid | Needs | Side | Plays as |
|---|---|---|---|
| Blood Sword | Sword + Blood | Cross | Life-drain swordsman |
| Sword Body | Sword + Iron Body | Cross | The body itself is a sword |
| Ghost Sword | Sword + Ghost | Same | A sword that devours souls |
| Formation Sword | Formation + Sword (Myriad) | Same | Flying swords placed as a killing array |
| Corpse Lord | Ghost (Corpse) + Iron Body | Cross | You and your corpses all tank |
| Undying Body | Ghost + Blood | Cross | Can't die while souls remain |
| Yin Sorcerer | Ghost (Soul) + Illusion | Same | Curses and madness |
| Rune Warrior | Talisman + Fist | Cross | Talismans placed with each punch |
| Array Breaker | Formation + Spear | Cross | Pierces through zones, plants spear arrays |
| Poison Fist | Alchemy (Poison) + Fist | Cross | Poison in every strike |
| Puppet General | Artifact (Puppeteer) + Saber | Cross | Fights alongside heavy puppets |
| Beast Warrior | Beast Taming + Bloodline | Cross | You and your beast transform together |
| Shadow Illusionist | Shadow + Illusion | Cross | Clones and fear, almost impossible to hit |
| Battle Monk | Iron Body (Vajra) + Sound | Cross | Chants and an unbreakable body |
| War Bard | Sound + Spear | Cross | Leads companions, buffs while fighting |
| Alchemist Warrior | Alchemy (Pill) + Iron Body | Cross | Feeds himself pills, outlasts anything |

## Variety

- 30 branches (19 Qi, 11 Body) with 4 versions each (two forks).
- Hybrids: the Element Weapon template (7 weapons × 10 elements), 7 element pairs and 16 others, each with 2 versions.
- Builds also differ by how points are split, root, main technique, weapon and artifacts.
- Generated NPCs draw branch levels from weighted lists per sect, region and origin, and their element branches follow their roots.

## Build order

Design everything; build and balance a first set in the battle simulation: Sword, Fire, Lightning, Ghost, Iron Body, Blood, Fist, plus the Element Weapon template (Sword and Fist) and Blood Sword.

## Open questions

- Roots, realms, branch points (85 per root) and stat points are settled in `03-realms-and-levels.md`.
- The root tracks are written in `roots/` (Qi Refining, Body Refining).
- Every one of the 30 branches has its own file in `branches/`. Hybrids (below) are still described only here.
- Extra customisation layers proposed but not decided: meridians. (Free stat points and skill slots are now in `03-realms-and-levels.md`.)
- Only the listed hybrids, or any two branches can merge by automatic rules?
- Crafting details (recipes, materials, quality) are in `10-crafting.md`.
