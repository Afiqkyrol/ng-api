# Paths and Branches: Draft v0.6

Working title: xianxia build game (code name not chosen yet; this folder will be renamed).

## Balance baseline: Thunder, Spear and Corpse (decided 17 November 2026)

**Thunder** (`branches/lightning.md`), **Spear** (`branches/spear.md`) and **Corpse** (`branches/corpse.md`) are the **baseline arts** of the v0.5 rules. They were balanced against each other band by band (Lv 5, 15, 25, 35, 45, 55, each band changing only its own levels) in the battle5 simulation (`sim-reports/band-05.md` … `band-55.md`).

- **A new art is tuned against the baseline arts**, band by band the same way: in each band, its duels against Thunder, Spear and Corpse should sit inside about **30–70%**, and its power should be near theirs.
- **Tuning a new art never changes the baseline arts.** If a new art can't be brought in line without touching Thunder, Spear or Corpse, the new art is what changes.
- **Changing a baseline art** is its own decision, and needs every band rerun against the other two.
- **Spear is the counter to Shadow and Iron Body** (decided 17 November 2026): from Lv 35 Spear beats Shadow about 73–27 and Iron Body 85–96. That's accepted as a natural counter, not tuned away; a new art may have Spear as its counter too.
- The plain Brute and Mage in the simulation are references on the damage budget, not targets: the baseline arts beat them easily from Lv 15.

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

## Combining arts

There are no fixed dual arts (removed 14 November 2026, the player's call). Players raise whatever arts suit their build, one deep, two even or three, and how the arts combine is theirs to find, as in Divinity: Original Sin 2:

- **Element reactions** work across arts: Water's Wet makes any Lightning hit a guaranteed Paralyze (Shock), Fire on a Wood-Entangled target spreads its Burn (Wildfire), Physical, Sword Qi or Impact shatters Ice's Frozen (`05-combat.md`, Element reactions).
- **Statuses one art sets up and another uses**, such as a Bleed, a Knockdown or a Mark.
- **A second art's passives** count for every skill they name (a Lv 10 perk, a stat share, dodge).

Raising Lightning and Fist is a "thunder fist" in all but name. Nothing rewards particular pairs, so no build is the expected one.

The old hybrid design (the Element Weapon template, 7 element pairs and 16 others, unlocked by two branch levels) is in git history before the removal, and its skills are listed as removed in `04-skills.md`.

## Variety

- 30 branches (19 Qi, 11 Body) with 4 versions each (two forks).
- Any combination of arts: a build is its arts, how deep each goes, and the forks taken in each.
- Builds also differ by how points are split, root, main technique, weapon and artifacts.
- Generated NPCs draw branch levels from weighted lists per sect, region and origin, and their element branches follow their roots.

## Build order

A first set was built and balanced in the battle simulation first: Sword, Fire, Lightning, Ghost, Iron Body, Blood, Fist. All 30 arts are now in the engine (`19-build-plan.md`).

## Open questions

- Roots, realms, branch points (85 per root) and stat points are settled in `03-realms-and-levels.md`.
- The root tracks are written in `roots/` (Qi Refining, Body Refining).
- Every one of the 30 branches has its own file in `branches/`.
- Extra customisation layers proposed but not decided: meridians. (Free stat points and skill slots are now in `03-realms-and-levels.md`.)
- Crafting details (recipes, materials, quality) are in `10-crafting.md`.
