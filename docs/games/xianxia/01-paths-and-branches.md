# Paths and Branches: Draft v0.4

Working title: xianxia build game (code name not chosen yet; this folder will be renamed).

## How it works

```
Qi Refining / Body Refining   Lv 1–60   root tracks
└─ Branch cultivation         Lv 1–60   e.g. Sword Cultivation, Fire Cultivation; unlocks at root Lv 10
    └─ One perk per branch, upgraded at milestone levels
```

- Each level-up gives points to spend on a root track or on any unlocked branch.
- A branch can never be higher than its root ("the foundation must hold").
- **Branch levels** give stat gains every level, and unlock new skills at some levels.
- **Each branch has one perk.** It unlocks at Lv 10 and is upgraded at each milestone; every upgrade adds to the previous one, nothing is replaced.
- **Forks:** two milestones offer a choice of two upgrades. The choice is permanent, and can only be changed with a rare item.
- **At least one option of every fork must change how you play**, not just a number; otherwise one option is simply better and everyone picks it.
- **All unlocked perks are always active.**
- **Titles** are the names of a perk's current level (Sword Cultivator, Sword Master, Sword Immortal…). The top title can follow the first fork.
- Combat is in AP rounds: effects that slow an enemy down take AP away from their next round.

### Milestones (every branch)

| Level | Milestone |
|---|---|
| 10 | Perk unlocked, first title |
| 25 | **Fork 1** (choose A or B) |
| 40 | Upgrade, second title |
| 50 | **Fork 2** (choose A or B) |
| 60 | Top title, capstone skill |

Two forks with two options each give 4 versions of every branch.

### Example: Sword Cultivation

```
Lv 10  Sword Cultivator     +10% sword damage, Sword Intent unlocked (max 3)

Lv 25  Fork 1 ─┬─ A. Sword Heart:     +20% damage (30% total), finishers use all Intent for ×1.5
               └─ B. Myriad Swords:   +10% damage (20% total), every sword skill also hits 1 random extra enemy

Lv 40  Sword Master         Intent max 5 (both forks)

Lv 50  Fork 2 ─┬─ A. Unbroken Edge:   +10% crit, crits refund 1 AP
               └─ B. Sword Ward:      unused Intent blocks 10% damage per stack

Lv 60  Sword Immortal (Fork 1 A) / Sword Sovereign (Fork 1 B), capstone skill
```

All numbers in this doc are placeholders.

## Crafting branches

Alchemy, Artifact Refining, Talisman and Formation are both combat branches and crafting skills. Crafting doesn't have its own points: **a crafter's strength comes from what they make**. Their levels unlock recipes and raise the quality of what they make (pills, artifacts, talismans, arrays), and their best combat tools are their own creations. Choosing to be a crafter is a build choice like any other.

Alchemy, Artifact Refining and Formation skills use **Comprehension** as their attack stat (see `02-stats.md`), so those branches aren't weaker in combat for putting points into Comprehension.

## Qi side: element branches (10)

Every element is its own branch, so a character can cultivate several.

| Element | Root rarity | Role | Mechanic | Fork 1 at Lv 25 (choose one) |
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

Lv 60 titles for the element branches are still to be named.

### Roots and elements

- Common roots: Metal, Wood, Water, Fire, Earth. Rare: Lightning, Ice, Wind. Heavenly: Light, Dark.
- A branch matching your root levels faster. Without the root you can still learn it, but more slowly or capped (for example at Lv 40, placeholder).
- Light and Dark oppose each other: each deals extra damage to the other. Light is also strong against ghosts.
- The full element matchup table (the five-element cycle plus the rare and heavenly elements) belongs in the combat doc.

## Qi side: other branches (9)

| Branch | Role | Unique mechanic | Fork 1 at Lv 25 (choose one) | Lv 60 title |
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

| Branch | Role | Unique mechanic | Fork 1 at Lv 25 (choose one) | Lv 60 title |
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
| Bloodline | Transformation | Awakens a beast bloodline, changes form for a few rounds | Beast Blood (brute form: more Body and Strength) / Dragon Blood (scaled form, breath of your root element) | Primordial Beast / True Dragon |
| Staff | Control | Sweeps, knockdowns, ripostes | Dancing Staff (combos, knockdowns) / Still Staff (ripostes, counters) | Staff Sage / Staff Ancestor |

Fork 2 (Lv 50) options for every branch are still to be designed.

## Hybrids

A hybrid perk unlocks when both of its branches reach Lv 15. It follows the same pattern, based on the **lower** of the two branch levels.

**Cross-side hybrids** (one Qi branch + one Body branch) have lower milestones, because they need both roots and so cost more points (see `03-realms-and-levels.md`):

| Milestone | Same-side hybrid | Cross-side hybrid |
|---|---|---|
| Hybrid perk unlocked | 15 | 15 |
| Fork (choose A or B) | 30 | 25 |
| Upgrade, top hybrid title | 45 | 35 |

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

- Total points (150), the realm level caps and root tracks at Lv 1–60 are settled in `03-realms-and-levels.md`.
- Fork 2 options for every branch, and Lv 60 titles for the element branches.
- The cap or slower growth for element branches without a matching root.
- Extra customisation layers proposed but not decided: a few free stat points per level, more skills than slots with skill upgrades, meridians.
- Only the listed hybrids, or any two branches can merge by automatic rules?
- Crafting details (recipes, materials, quality) belong in their own doc.
