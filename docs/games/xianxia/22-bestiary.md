# Bestiary: Draft v0.1

Every enemy the engine can spawn: how enemies are built, the beast families, the human and undead templates, elites, the tier 1–2 roster, the first bosses and what each one drops. Encounter budgets are in `05-combat.md` (Encounters), statuses in `04-skills.md`, drops' value in `17-economy.md`. All numbers are placeholders until the simulation checks them.

## Design rules

- **Enemies are built like players.** An enemy is a root level, one or more branch levels, a stat focus and a skill list, run through the same stat formulas (`02-stats.md`). No hidden multipliers: an enemy's realm is its real realm (`05-combat.md`, Encounters).
- **Depth, not stats, makes the difference.** A shallow beast has a high root level and a low branch level (a strong body, few techniques). A full cultivator has both.
- **Templates, not individuals.** The bestiary lists templates. The engine spawns them at a level inside the template's range, and the AI discovery system can rename and re-describe them for a new place (`21-ai-discovery.md`), never change their numbers.
- **Only existing statuses.** Beast skills use the statuses already in `04-skills.md` (Bleed, Poison, Knockdown, Slow, Entangled, Weaken and so on).

## Kinds

| Kind | Thinks? | Talks? | Flees? | Root | Examples |
|---|---|---|---|---|---|
| **Beast** | On instinct | No (order 4+: yes, below) | At 25% HP, unless cornered or a pack leader is alive | Body Refining | Wolves, boars, snakes |
| **Spirit beast** | Cunning | Order 4+ | Like beasts | Body or Qi Refining, by family | Spirit monkeys, water spirits |
| **Person** | Yes | Yes | At 30% HP if the fight is lost; demonic cultivators rarely | Qi or Body Refining, by template | Bandits, rogue cultivators, sect disciples |
| **Mindless** | No | No | Never | Body Refining (corpses, puppets) or Qi Refining (ghosts) | Corpses, ancient puppets, ghosts |

### Beast orders

Beasts are ranked in **orders**, the beast word for realms. Order = realm = tier.

| Order | Realm (levels) | Region tier | What changes |
|---|---|---|---|
| **1st** | 1 (Lv 1–10) | 1 | Animals touched by Qi; a beast core the size of a pea |
| **2nd** | 2 (Lv 11–20) | 2 | Elements show (a fire-maned wolf); they hunt cultivators on purpose |
| **3rd** | 3 (Lv 21–30) | 3 | Rival a Core Formation cultivator; packs have leaders |
| **4th** | 4 (Lv 31–40) | 4 | **Can speak.** Some keep territory and make deals; beast kings |
| **5th** | 5 (Lv 41–50) | 5 | **Can take human form** for a time. Rare, mostly hidden |
| **6th** | 6 (Lv 51–60) | 6 | Heavenly beasts near the Rift. Legends |

Order 4+ beasts are also NPCs: they can be named, remember you and hold facts (`15-npcs.md`).

## The template format

```json
{
  "id": "grey_wolf",
  "name": "Grey Wolf",
  "kind": "BEAST",
  "family": "wolf",
  "root": "BODY_REFINING",
  "element": "WOOD",
  "tiers": [1],
  "levels": { "root": [3, 10], "branch": "half" },
  "focus": { "PHYSIQUE": 3, "AGILITY": 1 },
  "skills": ["bite", "rend", "howl"],
  "ai": ["howl if 2+ allies and not used", "rend a target without Bleed", "bite the lowest-HP target"],
  "reactions": { "dodge": "first hit each round" },
  "group": [2, 4],
  "flee": 0.25,
  "drops": "beast_t1",
  "regions": ["stonebrook_valley", "black_wind_forest"],
  "reskin": true
}
```

| Field | Meaning |
|---|---|
| `levels.root` | The root level range at spawn. The encounter's threat budget picks inside it |
| `levels.branch` | The branch level: `"half"` (shallow), `"full"` (equal to root) or a fixed range |
| `skills` | Taken in level order; a spawn gets the ones its branch level reaches |
| `ai` | The priority list the enemy AI follows (`05-combat.md`, Enemies) |
| `group` | How many spawn together in a normal encounter |
| `drops` | A drop table id (Drops, below) |
| `reskin` | Whether AI discovery may rename it for a new place |

## Beast skill families

Beasts use the **monster** branch (`skills.json`): the shared skills plus one family set. Bite, Stomp, Rend, Howl and Crushing Palm already exist; the rest are new content with existing effect types.

| Skill | Family | Lv | AP | Effect |
|---|---|---|---|---|
| Bite | all | 1 | 1 | 100% |
| Stomp | heavy beasts | 3 | 2, CD 2 | 80% to all, 30% Knockdown |
| Rend | clawed beasts | 5 | 2 | 120%, Bleed |
| Howl | pack beasts | 5 | 2, CD 4 | Allies +20% damage for 2 rounds |
| Crushing Palm | apes, bears | 8 | 4, CD 3, charged | 400% |
| **Charge** | boar, ox | 3 | 2, CD 2 | 130%, 40% Knockdown |
| **Thick Hide** | boar, bear, ox | 6 | passive | Physical damage taken −15% |
| **Venom Fang** | snake, spider, scorpion | 2 | 1 | 80%, Poison 1 stack |
| **Coil** | snake, serpent | 6 | 2, CD 3 | 60%, Slow (control) |
| **Web Spit** | spider | 4 | 2, CD 3 | Entangled for 2 rounds |
| **Screech** | monkey, bird | 4 | 1, CD 3 | All enemies: 25% chance to lose 1 AP (control) |
| **Steal** | monkey | 6 | 2, CD 5 | Takes one of your 3 fight items; you get it back if you win |
| **Dive** | bird | 3 | 2 | 140%; untargetable by single-target attacks until its next turn |
| **Pack Hunt** | wolf | 8 | passive | +10% damage per other living wolf (up to +30%) |
| **Element Breath** | 2nd order+ elemental beasts | 10 | 3, CD 3 | 150% of the beast's element to all; that element's status |
| **Burrow** | scorpion, mole | 6 | 2, CD 4 | Untargetable for 1 round, then 160% to one target |

## Tier 1 and 2 roster

### Beasts and spirit beasts

| Template | Kind | Tier | Element | Root Lv | Branch | Skills | Group | Plays as | Regions |
|---|---|---|---|---|---|---|---|---|---|
| **Grey Wolf** | Beast | 1 | Wood | 3–10 | half | Bite, Rend, Howl | 2–4 | A pack; kill the howler first | Stonebrook Valley, Black Wind Forest |
| **Wild Boar** | Beast | 1 | Earth | 2–9 | half | Bite, Charge, Thick Hide | 1–2 | One heavy hitter that knocks you down | Stonebrook Valley |
| **Green Bamboo Snake** | Beast | 1 | Wood | 2–8 | half | Venom Fang, Coil | 1–3 | Poison and Slow; low HP | Misty Pine Hills, Stonebrook Valley |
| **Spirit Monkey** | Spirit beast | 1 | Wood | 3–10 | full | Bite, Screech, Steal | 2–3 | Annoying, quick, steals an item | Misty Pine Hills |
| **Cave Bat Swarm** | Beast | 1 | Dark | 2–7 | half | Bite, Screech | 3–5 | Many weak bodies; area attacks shine | Old Iron Mine |
| **River Crab** | Beast | 1 | Water | 3–9 | half | Bite, Thick Hide, Stomp | 1–2 | Hard shell; spell builds do better | Riverbend Town (docks) |
| **Black Wind Wolf** | Beast | 2 | Wind | 11–18 | half | Bite, Rend, Howl, Pack Hunt | 3–5 | Faster packs that punish slow builds | Black Wind Forest |
| **Iron-Back Boar** | Beast | 2 | Metal | 12–20 | half | Charge, Thick Hide, Stomp | 1–2 | A wall; armour break helps | Black Wind Forest |
| **Shadow Spider** | Beast | 2 | Dark | 11–19 | half | Venom Fang, Web Spit, Rend | 2–4 | Entangle then poison; Fire burns the webs (Wildfire) | Black Wind Forest |
| **Mist Crane** | Spirit beast | 2 | Water | 12–20 | full | Dive, Screech, Element Breath | 1–2 | Dodges single targets; area attacks answer it | Jade Spring Valley, Misty Pine Hills |
| **Water Spirit** | Spirit beast | 2 | Water | 12–20 | full | Water Bullet, Water Prison, Spring Water | 1–3 | Slows and heals each other; Lightning shocks them | Jade Spring Valley |
| **Rock Ape** | Beast | 2 | Earth | 14–20 | half | Stomp, Crushing Palm, Thick Hide | 1 | A charged smash you must interrupt or Guard | Old Iron Mine (deep tunnels) |

The Water Spirit uses the Water branch's own skills (`branches/water.md`): spirit beasts of an element can use that element's branch.

### People

People templates use real branches, so they grow automatically as branches are built. Their **profile** picks the branch and focus; the spawn level picks the skills.

| Template | Tier | Root / branch | Profile | Group | Plays as | Regions |
|---|---|---|---|---|---|---|
| **Petty Bandit** | 1 | Body Refining / Fist (Saber once built) | Physique 2, Agility 2; shallow | 2–4 | Weak alone, a mob together | Stonebrook Valley, roads |
| **Bandit Swordsman** | 1–2 | Qi Refining / Sword | Essence 2, Physique 2 | 1–2 | The bandits' real fighter | Roads, Black Wind Forest |
| **Bandit Mage** | 1–2 | Qi Refining / Fire | Essence 3, Physique 1 | 1 | Burns from the back row | Black Wind Forest |
| **Rogue Cultivator** | 1–2 | Either root / any element or weapon branch | Random focus | 1 | A peer with a random build; may talk first, may rob you | Anywhere |
| **Sect Disciple** | 1–2 | The sect's manual branches (`12-world-map.md`, Factions) | The sect's focus | 1–3 | Proud, uses the sect's style; killing one angers the sect | The sect's region |
| **Demonic Guard** | 1–2 | Qi Refining / Blood Refining or Ghost | Essence 2, Physique 2 | 2–3 | Drains and curses; fights to the death | Old Iron Mine, Blood River Marsh |
| **Herb Thief** | 2 | Body Refining / Hidden Weapons | Agility 3, Physique 1 | 1–2 | Poisons and runs at 50% HP | Jade Spring Valley |
| **Sect Patrol** | 2 | The sect's branches | The sect's focus | 3 | Peers at your level; only hostile if you trespass or have low standing | Sect regions |

- **Talking first:** people (and order 4+ beasts) can open with an event instead of a fight: a demand, a bribe, a warning (`13-events-and-narrator.md`). The fight starts only if the talk fails.
- **Sect disciples carry their sect.** Killing one gives the sect a grudge fact (`15-npcs.md`) unless there were no witnesses (`20-setting-and-tone.md`, Killing to silence).

### Mindless

| Template | Tier | Root / branch | Skills | Group | Plays as | Regions |
|---|---|---|---|---|---|---|
| **Mine Corpse** | 1 | Body Refining / monster, shallow | Bite, Rend | 2–4 | Slow, tough, never flees; Fire and Light do extra (below) | Old Iron Mine |
| **Bone Soldier** | 2 | Body Refining / Saber | Saber skills | 2–3 | An old soldier's skeleton that still remembers its drills | Blood River Marsh edges |
| **Wandering Ghost** | 2 | Qi Refining / Ghost | Ghost skills | 1–2 | Physical attacks deal −30%; spells and Light do full | Old Iron Mine, Ancient Battlefield (as tier 5) |

- **Undead** (corpses, bones, ghosts) take +20% from Fire and Light and are immune to Fear, Charm, Confusion and Sleep.
- **Ghosts** take −30% physical damage; Divine Sense attacks hit them fully.

## Elites

An elite is a template with deeper cultivation, not bigger numbers.

| Elite tag | Change | Example |
|---|---|---|
| **Alpha** (pack beasts) | Root level at the top of the range +2; branch level full; leads the pack (others flee when it dies) | Alpha Grey Wolf |
| **Old** (lone beasts) | Branch level full; one extra family skill | Old Iron-Back Boar |
| **Veteran** (people) | Branch full; a second branch at half; better gear (one tier grade up) | Veteran Bandit Swordsman |
| **Elementborn** (beasts, tier 2+) | Gains Element Breath and the element's status on Bite | Flame-Maned Wolf |

Elites drop ×3 (`17-economy.md`). An elite encounter is either one elite with its normal group, or one elite alone at the top of its range.

## Bosses (tiers 1–2)

Every boss has charged attacks, a phase at 50% HP and an answer for each kind of build (`05-combat.md`, Enemies).

### Bandit Chief Hu "Iron Jaw" (tier 1, Stonebrook Valley's bandit fort)

- **Build:** Body Refining Lv 10, Saber Lv 10, Fist Lv 5. Two Petty Bandits with him.
- **Phase 1:** saber combos; calls a new Petty Bandit every 3 rounds while any bandit is alive.
- **Charged:** *Mountain Splitter* (4 AP, 300% to one target, telegraphed a round ahead): Guard, dodge or interrupt.
- **Phase 2 (50%):** drinks a blood pill: +20% damage, but takes +10% damage; stops calling bandits.
- **Answers:** area attacks for the adds; interrupts for the charge; Slow and Paralyze delay it.
- **Drops:** his saber (tier 1 High grade), 3 × D(10) Low stones, the fort's stash (`17-economy.md`, bosses ×10).

### Overseer Gao of the Blood River outpost (tier 1, Old Iron Mine)

- **Build:** Qi Refining Lv 10, Blood Refining Lv 10. Two Demonic Guards.
- **Phase 1:** blood drains that heal him; spends HP on his strongest skills.
- **Charged:** *Blood Sacrifice*: kills one of his own guards (or a Mine Corpse) to heal 30% and gain +30% damage. Kill the guards first or interrupt.
- **Phase 2 (50%):** Bleed on every hit; tries Blood Escape at 20% HP (a guaranteed flee) unless you have a way to stop it (Entangled, Frozen, Sealed meridians).
- **Story:** the end of the mine's demonic plot chain (tier 1 content pack). If he escapes, he becomes a rival (`15-npcs.md`).
- **Drops:** a Blood River manual page (Blood Refining, volume 1), slave camp keys, stones.

### Mother of Shadows (tier 2, Black Wind Forest's beast den)

- **Build:** a 2nd order Shadow Spider queen: Body Refining Lv 20, monster Lv 20. Spiderlings (Shadow Spiders Lv 11–12) hatch from egg sacs.
- **Phase 1:** stays back; 3 egg sacs hatch one spiderling each every 2 rounds. Destroying the sacs (they have HP) stops it.
- **Charged:** *Web Tomb*: Entangles every enemy and poisons them 2 stacks. Fire turns it into Wildfire on her own brood.
- **Phase 2 (50%):** comes down; Rend and Venom Fang every turn, +20% dodge.
- **Answers:** area damage, Fire, burst before the brood grows.
- **Drops:** a 2nd order beast core (Peak), shadow silk, venom sacs.

### Elder Ape of the Deep Tunnels (tier 2, Old Iron Mine's lowest level)

- **Build:** a 2nd order Rock Ape king: Body Refining Lv 20, monster Lv 20. Alone.
- **Phase 1:** Stomp, Crushing Palm (charged), Thick Hide.
- **Charged:** *Cave-In*: 2 rounds of warning, then 250% to all and Knockdown. A Guard halves it; hiding behind a Shield ally takes none.
- **Phase 2 (50%):** throws boulders (area 120%) every turn and loses Thick Hide (cracked hide).
- **Answers:** a slow fight for tanks; Water's Slow and Paralyze delay Cave-In; Armour break shortens phase 1.
- **Drops:** a 2nd order beast core, earth spirit stone ore, the ape's iron-hard bones (a tier 2 forging material).

## Drops

| Table | Contents | Value (`17-economy.md`) |
|---|---|---|
| `beast_t1`, `beast_t2`… | A beast core of the beast's order (grade by its level inside the realm: Low, Mid, High, Peak), one family material (wolf pelt, boar tusk, snake venom, spider silk, monkey fur, crane feather) | Cores and materials instead of stones |
| `person_t1`… | 0.5 × D(level) stones, a chance of a consumable (a pill, a talisman), a small chance of a gear piece of their tier | As in `17-economy.md` |
| `sect_disciple_t1`… | As `person`, plus a chance of a sect token (used in sect events) | — |
| `undead_t1`… | Bone dust, corpse Qi crystals (Ghost and Blood Refining materials), rarely an old item from their life | — |
| `boss_*` | Hand-made per boss (above) | ×10 |

- **Gathering from a beast** (skinning, cutting out the core) is automatic after the fight; Beast Taming and Alchemy branches can get one extra material.
- **Family materials** are the inputs for the crafting branches (`10-crafting.md`): they're why players hunt a family on purpose.

## Encounter tables use the roster

Each region's encounter table (`12-world-map.md`, What a region holds) lists templates with weights, for example Stonebrook Valley:

| Encounter | Weight | Group |
|---|---|---|
| Grey Wolves | 30 | 2–4 |
| Wild Boar | 25 | 1–2 |
| Green Bamboo Snakes | 15 | 1–3 |
| Petty Bandits | 20 | 2–4 |
| Alpha Grey Wolf with its pack (elite) | 7 | 3 |
| Rogue Cultivator (talks first) | 3 | 1 |

The full tables for each tier 1 region are part of the tier 1 content pack.

## Engine work this needs

- New monster skills (Charge, Thick Hide, Venom Fang, Coil, Web Spit, Screech, Steal, Dive, Pack Hunt, Element Breath, Burrow) in `skills.json`.
- The **Poison**, **Weaken** and **Shield-as-status** handling the new skills use: the engine has Burn, Bleed, Paralyze, Stun, Knockdown, Sealed, Slow, Wet and Entangled so far; Poison is missing. **Untargetable** (Dive, Burrow) is also missing.
- **Kind rules:** undead weaknesses and mind-control immunity, ghost physical reduction.
- **Boss scripts:** adds on a timer, destructible objects (egg sacs), self-sacrifice, telegraphed charges two rounds ahead, phase changes.
- **Enemy flee** at the template's HP threshold, and packs breaking when the alpha dies.
- `sim/enemies.json` replaced by templates spawned at levels, so the simulation fights the real roster.

## As built (milestone 4)

- `bestiary.json` holds the tier 1–2 templates above except Herb Thief, Sect Disciple, Sect Patrol, Bone Soldier and Wandering Ghost (their branches have no skills in the engine yet, or they need standing). Regions use Rogue Cultivator renamed for those slots ("Herb Thief", "Duelist").
- New monster skills in `skills.json`: **Charge**, **Venom Fang**, **Web Spit**, **Screech** and **Coil**, made of existing effects. Until Poison exists, Venom Fang applies Bleed; Screech's AP loss is a 25% Knockdown on every enemy. Thick Hide, Steal, Dive, Pack Hunt, Element Breath and Burrow wait for their engine work.
- Enemies play with the simulation's scoring AI, not the per-template priority lists; templates' `ai`, `reactions` and `flee` fields aren't read yet. No bosses yet (they need boss scripts).
- **Spawning:** a normal group is set below the player by its size (1: 2 layers, 2: 3, 3: 5, 4: 6, 5: 7, minus 0–2 more), at most the template's top level. A player below the template's range meets a smaller group, and the enemies may sit below the template's lowest level: the threat budget wins over the roster's numbers (a Lv 4 player meets one Grey Wolf, not a pack of Lv 3s). An elite group is an Alpha with its branch at full depth and at most two of its pack: in a region with a level range, the Alpha stands one layer above the range's top (never into the next realm) and the pack rolls from the range; elsewhere, the Alpha stands 2 above the player. A boss (a secret realm's last hall) is its template at the top of the zone with 2 × the HP and protective Qi of a peer (on top of realm toughness) and the boss trait (stuns only take 3 AP). Tuning (playtest, Nov 2026, `EliteProbeTest`): the full pack of five at Alpha +2 was 0% at every level, often in 2–3 rounds; now an elite at the top of its range beats a lone player without gear, falls to a player with one companion most of the time, and to a lone player three layers above. A boss beats a lone player and falls to a player with one companion in 7–10 rounds; the Guardian of the Gate Above, the last, is about even with one companion (it wants two, or gear). 2.5 × was 0% with a companion once realm toughness lengthened fights; 1.75 × was 100% in 6 rounds.
- **Drops:** beasts leave their family material, graded by their layer inside the realm (Low 1–3, Mid 4–6, High 7–9, Peak 10), and half the time a beast core of their realm's order (always for elites); undead leave their material; cultivators carry 0.5 × D(level) stones, ×3 for elites.

## Decided

- **Order 4+ beasts:** only Beast Taming makes one a permanent companion. Talking (an event) can make one an ally for a single fight, a trade partner or a guide through its territory.
- **Petty Bandits use Fist** until the Saber branch is in the engine; then their profile switches to Fist or Saber.
- **A fled boss returns stronger in the same life:** a follow-up event 60–180 days later, with the boss 2–4 layers higher and one new skill. If the life ends first, the boss can appear in a later life as an older named NPC (`15-npcs.md`).
- **Tier 3–6 rosters** are written with their content packs (`19-build-plan.md`).
