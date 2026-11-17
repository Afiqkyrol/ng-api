# The Engine Switch: Plan v0.1

The live game moves from the old battle engine (`battle/`) and the old stats to the **battle5** engine and the **v0.5 rules** (`02-stats.md`, `05-combat.md`, `09-items-and-equipment.md` v0.2), with the **11 new arts**: Thunder, Spear, Corpse, Shadow, Water, Iron Body, Fire, Fist, Ice, Saber, Sword (`branches/`). This doc is the survey and the staged plan; nothing in it is built yet.

## Decided (the user, 17 November 2026)

- Move the live game to battle5 and the v0.5 stats: characters, gear, enemies, bosses, companions, secret realms, every fight.
- **Switch now with the 11 arts.** Every other combat art is removed; the rest (Archery, Wind, Blood Refining, Earth, Staff, Wood, Shield, Metal, Hidden Weapons and later ones) come back as they're made, straight into the live game. Alchemy and Craft are already jobs (`10-crafting.md` v0.2, commit af29ff4).
- **Existing worlds are reset**, not converted.
- After the switch: Sect v2, companions, auctions, Region Lords (`29-abodes-founding-and-lords.md`).

## What battle5 has, and what the live game needs that it lacks

battle5 (`src/main/java/com/cerouno/mythrift/games/xianxia/battle5/`, ~5,600 lines) is a simulation engine: `Fight` runs a whole fight with the `Planner` choosing every action (`Fight.run`, Fight.java:715; `turn`, :734), on builds made from a level and stat weights with gear fixed by tier (`Build.profile`, Build.java:41).

| # | Gap | What's needed |
|---|---|---|
| G1 | **No interactive turns.** `run` plays to the end | A step API: play until it's the player's turn with N AP, apply one chosen action, continue; enemies and companions keep using the `Planner` |
| G2 | **No saving an open fight** | The live game saves a fight as a seed plus the moves so far and replays it each request (`OpenFight.moves`, OpenFight.java:37; `Encounters.battle`, Encounters.java:370). battle5 must replay deterministically: the same seed and moves give the same fight, the Planner included |
| G3 | **One art per fighter.** `Fighter.kit` is a single `Kit` | A player (or NPC) knows several arts: a fighter carrying several kits, its skill list their union, each hook fanned out to every kit (`Kit` hooks: setup, turnStart, beforeAttacked, damageTakenMult …) |
| G4 | **Art level = character level.** Kits test `self.learned(lv)` against `Fighter.level` | Separate the cultivation layer (stats, initiative) from each art's own level (branch points, capped by the root) |
| G5 | **Builds from weights.** `Build.profile` spreads points by weights and gives every tier the Mid-grade weapon and armour | A profile from the sheet: placed free points, the root bonus by layer, the real weapon (type, tier, grade, piercing) and armour (type, tier, grade) |
| G6 | **No items in fights** | Pills and talismans (`FIGHT_ITEM`, 10 in items.json) as actions with an AP cost |
| G7 | **No escape** | Flee (the old `Move.Type.FLEE`), and death fights / killer's fights that forbid it (`OpenFight.deathFight`, `lethal`, :49–51) |
| G8 | **Enemies are brute/mage only** (`BasicKit`) | Beasts and undead (31 of 41 bestiary templates are `monster`) need monster kits; people need one of the 11 arts |
| G9 | **Bosses** | Boss rules (a)/(b) are measured in `PartySim5` with a party of 4 vs a boss + followers; the live game's bosses (drowned_king, sword_tomb_master, ghost_general, rift_guardian, heavenly_beast …) need builds by those rules |
| G10 | **Fight output** | The live game reads a log, the outcome, rounds, HP left, items used and skills used (`advance`, service :821–857) and shows per-fighter views (`fightView`, :2593) |
| G11 | **Statuses the live game shows** | The fight screen lists statuses with explanations (`FighterView`/`StatusInfo`, XianxiaDtos.java:262). battle5 keeps them as Fighter fields (charge, wetTurns, burn dots, chill, momentum, tempering, heat, swords …); a status view must be built from them |
| G12 | **Performance** | The Planner's beam search runs per enemy action. A live request replays the whole fight; it must stay fast (target: a 10-round fight replays in well under a second) |

## Where the live game touches combat (the survey)

Paths are under `src/main/java/com/cerouno/mythrift/games/xianxia/`; the service is `service/implementation/XianxiaWorldServiceImpl.java` (3,700 lines).

### The character sheet (`world/life/CharacterSheet.java`)

| Field | Line | Old meaning | New |
|---|---|---|---|
| `levels` | :30 | `qi_refining`, `body_refining` and branch levels | Same keys: the two roots and the 11 arts' levels |
| `progress` | :32 | Cultivation progress per root | Kept |
| `focus` / `placed` | :34 / :36 | How free stat points are split (weights or by hand) over the old 6 stats | The 7 v0.5 attributes; free points placed by hand or by a focus |
| `bonusStats` | :38 | Event and pill bonuses to old stats | v0.5 attributes, plus Dao Heart and Fortune (event-only) |
| `manuals` | :40 | Manual volumes per art (gate art levels) | Kept per new art |
| `forks` | :66 | Fork choices at art Lv 20/40 | **Removed**: v0.5 arts have no forks; every level gives its reward |
| `loadout` | :82 | Skills chosen for fights | See open question 2 |
| `equipped` | :64 | weapon, armour, accessory1/2 | weapon, armour; accessories see open question 1 |

Stat logic: `battle/model/Stat.java` (PHYSIQUE, ESSENCE, DIVINE_SENSE, AGILITY, COMPREHENSION, DAO_HEART), `Stats`, `battle/content/ProfileCalculator`. Branch points and caps: `Cultivation.branchPoints` :426, `branchCap` :443, `spendBranchPoints` :450; new lives `Cultivation.newLife` :43; breakthrough chance uses stats `Cultivation.chance` :295; tribulations `tribulationBolts` :371, `tribulationDaoHeart` :376.

Actions: `SET_FOCUS` :445, `STAT_MODE_MANUAL` :454, `STAT_MODE_FOCUS` :460, `PLACE_STATS` :465, `SPEND_BRANCH_POINTS` :537, `CHOOSE_FORK` :520, `SET_LOADOUT` :521.

### Gear (`world/item/Items.java`, `ItemCatalog.java`, `items.json`)

- items.json: 54 weapons and 18 foci with `adds` attack types (`"adds":["SWORD_QI","PHYSICAL"]`), 18 armours with `physical`/`spell`/`impact` multipliers, 24 accessories, 10 fight items, 26 manuals (one per old art).
- `Items.weapon` :293, `gear` :316 (`GearBonus` attack per AttackType, physDef, spellDef), `bonuses` :360, `bonusPool` :379, `rollBonus` :438, `ownCreation` :447, `gearPassives` :460, `equip` :233/:253, `equipStartingWeapon` :241.
- Binding and raising: `BIND` :517, `REFINE_BOUND` :519 (Craft job now).
- New: a weapon is a **type** (BLADE, SABER, SPEAR, DAGGER, FIST, FOCUS …) with attack by tier × grade and the type's piercing (`09-items-and-equipment.md`, Piercing per weapon type); an armour is HEAVY / LIGHT / ROBE with its total by tier × grade. Rolled bonuses become v0.5 effects (attributes, resistances, crit, piercing).

### Fights

- The open fight: `world/explore/OpenFight.java` (95 lines): seed, enemies (template, kind, level, drop, old `Build`), companions, the player's frozen build, pack, placed/bonus stats, moves, travel, event link, hurt, deathFight, lethal, tribulation, realm/contest flags, gear numbers.
- Building and replaying: `Encounters.open` :141, `openGroup` :159/:165, `openDuel` :223, `npcBuild` :295, `playerBuild` :311, `forksHeld` :328, `availableSkills` :342, `battle` :370, `statAdjust` :400, `resolve` :437/:449 (loot, cultivation from fights, items), `stonesPerDay` :525.
- The service: `FIGHT` :361, `AUTO_FIGHT` :365, `startFight` :783, `fightMove` :805, `advance` :821, `afterEventFight` :1018, `gearLoot` :1076, `fightView` :2593, `levelOf` :2646, `addCompanions` :3638, `companionsAfter` :3648.
- **Every fight source** (where an `OpenFight` is made): explore :725, travel/road :767, events (`then`) :1003, sites :1173, secret realm nodes (`realmFight`) :1562, tribulation lightning :1723 (and breakthrough :409, ascension :423), abode seizure :1896/:1901, war ambushes :3181, recognised by a past-life foe :3221, rival duels :3297, sect contests :3359.
- Old moves: `battle/engine/Move.java` (SKILL, BASIC, GUARD, FLEE, ITEM, PLAN for reaction plans, AUTO, END). Reaction plans, Qi, barriers and charging are old-engine mechanics with no v0.5 counterpart.
- Old statuses (statuses.json, 14): chill, frozen, poison, corrosion, blind, fear, charm, sleep, iron_defense, regeneration, blessing, stealth, diamond_stillness, berserk. Old reactions (reactions.json, 14). Both are replaced by battle5's (Paralyze, Knockdown, Stun, Taunt, Bleed, Corpse Poison, Burn, Wet, Slow, Chill/Frozen/Thawed, Exposed, Hidden, Dazed, Sealed, Sundered …; Shock, Overload, Toxic Smoke, Steam, Shatter, Melt, Flash Freeze).

### Enemies (`world/explore/Bestiary.java`, `bestiary.json`)

41 templates: 18 beasts and 13 undead on the NPC-only `monster` art, 10 people on old arts (fist, sword, fire, water, wood, lightning, ghost, blood, iron_body, spear). Fields: kind, root, element, tier, levels, branches, depth, focus (old stats), skills, group, drop. Bosses among them: water_spirit, sword_spirit, drowned_king, sword_tomb_master, ghost_general, rift_guardian, heavenly_beast, thunder_spirit, tribulation_lightning. Elites ×3 loot (Encounters :474). `BOSS_HP` ×2 (Encounters :94) is a stat multiplier, against the boss rule (bosses are higher cultivators); it goes.

### People and the world

- **Companions and hired guards:** `CompanionState`; `INVITE_COMPANION` :512, `HIRE_GUARD` :513, `SECT_COMPANION` :514; their builds come from their NPC's art and level.
- **NPCs** (`world/event/Npc.java`): `level` :30, `art` :32 (one old art), `jobs` :39. Rivals and named NPCs fight with `npcBuild`.
- **Secret realms** (`world/realm/SecretRealms.java`): zone fights by template and level; the rival parties; the guardian.
- **Sects** (`sects.json`): teach old arts (green_reed fist/wood, jade_spring water, blood_river blood/fist, azure_cloud lightning/sword, thousand_sword sword, oasis_furnace fire, hundred_beast iron_body/fist/blood). Contests and wars fight NPC builds; `OwnSects` (founded sects) settles missions without fights.
- **Origins** (`origins.json`, 9): start root, region, **old stats** (`"stats":{"PHYSIQUE":2,"AGILITY":1,"DAO_HEART":1}`), items, stones. `world/life/OriginCatalog.java`, `StartingOptions`.
- **Events** (89 checks in `events/*.json`): checks on DIVINE_SENSE 24, DAO_HEART 24, AGILITY 24, COMPREHENSION 10, PHYSIQUE 4, ESSENCE 3 (`EventDef.Check(Stat, target)` :92). Dao Heart stays an event-only value; the others map to v0.5 attributes, but a check's target must be rescaled (v0.5 values grow 1.15× a layer).
- **Shops and manuals** (`shops.json`, 26 `manual_*`), **forks** (`forks.json`, `ForkCatalog`), the **codex** (`WorldState.codex`: skill ids seen in fights).
- **Reincarnation** (`world/life/Reincarnation.java`): the kept insight is an art and its level.

### Code that only the old engine uses

`battle/` (content, engine, model, sim: ~7,200 lines), `grid/` (the grid-fight prototype at `/xianxia/grid`, on the old engine), `resources/games/xianxia/skills.json` (325 skills), `statuses.json`, `reactions.json`, `forks.json`, `sim/builds.json`, `sim/enemies.json`.

### Tests that depend on the old engine (35 xianxia test files in all)

`battle/content/ForkRewardsTest`, `StatSplitDocsTest`, `battle/engine/BattleEngineTest`, `FightItemsTest`, `ReplayTest`, `battle/sim/SimulationTest`, `grid/GridFightTest`, `GridSimulationTest`, `sim/NarratorLiveTest`, `sim/ProgressionSimulationTest`, and in `world/`: `AbodesTest`, `EventsTest`, `FoundSectEventsTest`, `NpcCardTest`, `SeclusionTest`, `EliteProbeTest`, `EncountersTest`, `FrontierTest`, `OpeningFightTest`, `SitesTest`, `StakesTest`, `CraftingTest`, `ItemsTest`, `JobsTest`, `CultivationTest`, `PlacingStatsTest`, `ReincarnationTest`, `NarratorTest`, `SecretRealmsTest`, `GeneratedSectTest`, `OwnSectsTest`, `SectsTest`, plus `XianxiaWorldApiIntegrationTest`.

### The UI (ng-ui `src/component/xianxia/`)

`FightView.tsx` (498 lines: fighters, HP/Qi/barrier bars, reaction AP, plans, options), `CharacterTab.tsx` (333: old stats, focus, placing), `ArtsTab.tsx` (265: arts, branch points, forks, loadout), `GearPanel.tsx` (115), `JobsPanel.tsx`, `SecretRealmPanel.tsx`, and the model types in `XianxiaModel.ts` and `client.tsx`.

## The mapping

| Old | New |
|---|---|
| 6 stats (Physique, Essence, Divine Sense, Agility, Comprehension, Dao Heart) | 7 attributes (Vitality, Physique, Divine Sense, Strength, Essence, Agility, Comprehension) + Dao Heart and Fortune as event-only values |
| Qi pool, Qi costs, barrier, reaction AP, reaction plans | Gone: 4 AP a turn, cooldowns, Guard (1 AP), two armour layers |
| HP from Physique; old defences | HP = 20 + Vitality × 20; physical/spell armour = attribute × 12 + gear, 15% regeneration a turn, piercing |
| Branch points place stats (stat splits) | Free points are always the player's; each layer gives free points 1.15^(L−1) and a root bonus 2:1:1 (Qi: Vitality/Divine Sense/Essence; Body: Vitality/Physique/Strength); ×4 at a major breakthrough |
| 27 combat arts, 325 skills, forks, loadout | The 11 arts, 8 battle skills each, every level a reward (`branches/*.md`); no forks |
| `monster` art for beasts and undead | Monster kits (new): a few families (pack beasts, brutes, venomous, flyers, undead) on v0.5 numbers |
| Weapons with attack types; armour multipliers | Weapon types with attack and piercing; HEAVY/LIGHT/ROBE armour totals; values per tier and grade |
| Old statuses and reactions | battle5's statuses and reactions |
| `BOSS_HP` ×2 | Bosses are higher cultivators (rules (a)/(b), `05-combat.md`) |
| Event checks on old stats | The same attributes, targets rescaled to v0.5 values |

**Old arts in the data** (origins' kept insight, NPC `art`, sect teachings, enemy branches, shops' manuals): mapped to the nearest new art where one fits (lightning → Thunder, ghost → Corpse, sword → Sword, fire → Fire, water → Water, fist → Fist, iron_body → Iron Body, spear → Spear, shadow → Shadow, saber → Saber, ice → Ice), otherwise to one of the 11 by role (blood → Saber until Blood Arts v0.2 came back as its own art, 17 November 2026; wood → Water, earth/metal → Iron Body or Sword, wind/hidden_weapons/archery → Shadow, light/sound/illusion/dark → Thunder or Water), until those arts are remade.

## The new sheet and level-up rules (`02-stats.md`)

- A new character: 10 free points (origins add their own, rewritten on the 7 attributes).
- Every layer of either root: free points 1.15^(L−1), and the root bonus of the same amount split 2:1:1; a major breakthrough into L (11, 21, 31, 41, 51) gives 4× that layer's root bonus.
- Free points are placed by hand or by a focus (the old two modes, on the new attributes).
- Initiative = the higher root's level × (1 + Agility share).
- Art levels: branch points as now, capped by the root's level; the art's skills unlock at Lv 1, 3, 8, 11, 21, 31, 41, 51 and every level gives its reward.
- Breakthrough chance and Qi deviation use the v0.5 attributes (Divine Sense + Essence for Qi, Physique + Strength for Body, as the earlier decision) and Dao Heart.

## Enemies on v0.5 builds

- **People:** an art from the 11 (mapping above), a level from the template's range, points by a role weight like `Sim5.build` (Qi split, Body split, the assassin split), gear of the region's tier at Low–Mid grade.
- **Beasts and undead:** monster kits; points by family (pack beasts Strength/Agility, brutes Vitality/Physique, venomous Essence/Agility, undead Vitality/Divine Sense); attacks physical or poison.
- **Elites:** +3 levels and better gear, not a stat multiplier.
- **Bosses:** by rule (b): the region's top level (+3 for named bosses) with 2 followers; the edge rule (a) for realm-gate bosses. Region Lords (`29-…`, section 5) use the same.
- **Tuning:** a sweep like `PartySim5`, the player at a region's levels with a fresh build against its fight table, aiming at the old win rates (normal fights ~85–95%, elites ~60%, bosses per the rules).

## The reset

Existing worlds are reset when the switch ships: old saves can't be read by the new sheet. Nothing is converted.

**As built (stage 6):** a world's format is its `content_ver` (`XianxiaWorldServiceImpl.CONTENT_VER`, now **1.0**). A world below major version 1 is **outdated**: the worlds list shows it with status `OUTDATED` (its sheet isn't read), every other call on it answers **HTTP 410 Gone** with "This world was made before the new combat system … Delete it and start a new world.", and `delete` still works. No data is deleted by the code.

**For the user (optional, on a database you choose):** outdated worlds are harmless and players can delete them themselves. To clear them in one go, run against that database:

```sql
DELETE s FROM dt_xx_scene s JOIN dt_xx_life l ON s.life_id = l.id JOIN dt_xx_world w ON l.world_id = w.id WHERE w.content_ver NOT LIKE '1.%';
DELETE l FROM dt_xx_life l JOIN dt_xx_world w ON l.world_id = w.id WHERE w.content_ver NOT LIKE '1.%';
DELETE FROM dt_xx_world WHERE content_ver NOT LIKE '1.%';
```

(check the table and column names against the migrations first; back up before running.)

## The staged build plan

The switch can't be half-done on `main` without breaking the game between stages, so **stages 3–6 run on a local git branch** (`engine-switch`) and merge to `main` at the end; stage 2 is self-contained and goes on `main`.

| Stage | Scope | Done when |
|---|---|---|
| **2. battle5 for live play** (engine only, `battle5/`, on `main`) | G1 interactive step API (play until the player acts; apply one action; continue) and G2 deterministic replay from seed + moves; G3 several kits per fighter; G4 art levels apart from the layer; G5 a profile from placed points + real gear (`Build` from a sheet-like input); G6 fight items as AP actions; G7 flee and no-flee fights; G8 monster kits; G11 a status view; G12 a timing test. Sim5/PartySim5 keep working on the old `Build.profile` path | battle5 tests cover each; a replay test (same seed + moves = same fight) passes; a timing test passes; band reports unchanged |
| **3. Stats, arts, gear, data** (branch `engine-switch`) | The sheet on v0.5 attributes and the new level-up rules; the 11 arts as the game's branches (branches.json, manuals, shops, sects' teachings, origins, NPC arts, kept insight, codex ids); forks, loadout and stat splits gone; weapons/armour/accessories rewritten (types, tiers, grades, bonuses); fight items; events' stat checks rescaled; the old content files and `battle/content` users switched | The world code compiles against the new sheet; unit tests for points, profile, gear and data pass |
| **4. Fights through battle5** (branch) | `OpenFight` v2 (seed, moves, fighters' builds); `startFight` / `fightMove` / `advance` / `fightView` / `AUTO_FIGHT` on battle5; every fight source (explore, roads, events, sites, secret realms, tribulation and ascension, abode seizure, war ambushes, recognitions, rival duels, contests); companions (up to 3, planner-driven, stances); enemies and bosses on v0.5 builds; loot, aftermath, death and killer's fights, injuries, codex | An API test plays each fight source to the end; the enemy sweep lands near the target win rates |
| **5. The UI** (ng-ui, branch) | `FightView` (4 AP, the two armour bars, statuses with explanations, each art's mechanic shown: Charge, Momentum, Heat, Tempering, Combo, swords, Heft, Chill, Hidden, the Spring), skill buttons with AP/cooldown, items, Guard, flee; `CharacterTab` (7 attributes, placing, derived numbers); `ArtsTab` (11 arts, the level list, no forks or loadout); `GearPanel`; model types | Type check and lint clean; a played fight in the browser |
| **6. Reset, delete, test** (branch → merge) | World reset; delete `battle/` and the old content files (keeping what `grid/` needs, isolated: decided 5); rebuild the progression simulation on battle5; fix or replace every old-engine test; docs (`04-skills.md`, `05-combat.md` "As built", `16-save-and-data.md`); merge to `main` | The full xianxia suite passes; a new world plays from the first fight to a realm-2 breakthrough |

Stages 3 and 4 are the heaviest (the service is 3,700 lines); either may need to split in two at run time.

## Stage 2: built (17 November 2026)

battle5 can now be played by a person; the world code doesn't use it yet. Everything below is in `battle5/` on `main`; the simulation's results are unchanged (the Lv 15 band report is identical, byte for byte, before and after).

- **`LiveFight`** (G1, G2): a fight is a `Setup` (the fighters as they stood, which one is the player, a seed, the planner's beam, whether fleeing is allowed, the fight items there are) plus the player's moves so far. `play(setup, moves)` replays from the start and stops at the player's next choice (`Phase.PLAYER_TURN`, its AP left and every legal `Option`: skills on targets, Guard, items on targets, Flee with its chance, End turn) or plays to the end (WON, LOST, DRAW, FLED); `play(setup, moves, true)` hands the rest to the planner (AUTO_FIGHT). An illegal move throws `IllegalArgumentException` saying why. The setup's fighters are never changed (each replay works on `Fighter.fresh()` copies).
- **Determinism:** the only random source is the fight's seeded `SplittableRandom`; the planner's look-ahead has none, and its two maps keyed by fighter are now `LinkedHashMap`s (they iterated in identity-hash order, which differs between JVM runs). Same setup and moves give the same fight (tested).
- **Speed** (G12, no caching needed): replaying a 30-round fight (60 moves, 3 fighters, beam 6) takes about **5 ms**; a whole 6-fighter fight at Lv 55 with every fighter on a full art and the planner **about 60 ms**.
- **Several arts per fighter** (G3, G4): `MultiKit` holds a fighter's kits and its loadout (at most 8 skills; empty = every known skill, for enemies and NPCs). `Fighter.arts` holds each art's own level; every hook runs in each art with `Fighter.artCtx` set, so a kit's `learned(n)` reads its own art's level. Events run in every art, multipliers multiply, bonuses add, a skill's own hooks go to its art, and each art's resistances add up. `Fight`'s cross-art rules ask `learned("iron", 46)` / `hasArt("fire")`. A simulated fighter (no `arts`) works as before: its single art at its layer.
- **Profile from a sheet** (G5): `Gear` (weapon types SWORD, BLADE, SABER, SPEAR, DAGGER, FIST, STAFF, FOCUS with their attack and piercing; armour HEAVY / LIGHT / ROBE; grades Low 75% / Mid 100% / High 125% / Peak 150% of the tier's Mid value) and `Gear.profile(attributes, layer, weapon, armour)`, the same formulas as `Build.profile` (tested equal for the same attributes and Mid gear). The attributes passed in are final (placed points plus the root bonus); stage 3 computes them.
- **Fight items** (G6): `FightItem` (a pill heals a share of max HP and/or restores a share of both armours on you or an ally; a talisman does flat damage of a type to one enemy or all, and may put a status: paralyze, knockdown, stun, bleed, burn, chill, wet, slow, poison). 1 AP; carried in `Fighter.pack`; the world fills the numbers by tier and grade.
- **Flee** (G7): 2 AP; chance 50% + (your Agility share − the enemies' best) + 5% a layer over their highest, between 10% and 90%; the whole side gets away and the fight ends with no winner. `Setup.fleeAllowed` false (death and killer's fights) removes it.
- **Monsters** (G8): `MonsterKit`, five families with three skills each: **Pack** (Bite, Rend with Bleed, Howl: +25% for the pack; +10% damage per other pack beast standing), **Brute** (Gore, Charge with Knockdown, Stomp on all with Stun; physical hits on it −10%), **Venomous** (Venom Fang with Corpse Poison, Web Spit that Slows, Coil that leaves the prey Exposed; Poison resistance 40%), **Flyer** (Peck, Screech that Dazes, Dive; +15% dodge), **Undead** (Grave Claw, Crushing Palm, Grave Cold that Chills; Poison 50% and Bleed immune, Fire −25%). Their stats come from the world's enemy builds (stage 4).
- **Status view** (G11): `StatusView.of(fight, fighter)`: harmful statuses (Paralyzed, Knocked down, Stunned, Taunted, Burning, Bleeding, Corpse Poison, Wet, Slowed, Chilled, Frozen, Thawed, Exposed, Dazed, Sealed, Sundered, Disarmed, embedded swords, Charge), helpful ones (Guarding, Water Shield, Hidden, Smoke, Out of reach, Vaulting, Iron Skin, Diamond Body, Indestructible Mountain, Spear Wall, Lightning Barrier, Ember Shroud, Phoenix Body, Howling) and each art's mechanic (Momentum, Heat, Tempering, the Spring, Combo, Heft, flying swords, corpses, the coffin), each with its value, turns and a line saying what it does.
- **Tests:** `LiveFightTest` (13): replay determinism, the turn API (pause, one move, AP, illegal moves), ending a turn, several arts at their own levels and their resistances, the loadout and its limit of 8, pills and talismans, fleeing (and no fleeing), auto play and moves past the end, every monster family, gear numbers, the status view, and the two timing tests.

**For stage 3:**
- The kits' art ids are `thunder`, `spear`, `corpse`, `shadow`, `water`, `iron`, `fire`, `fist`, `ice`, `saber`, `sword`; the live game's branch ids differ in places (`lightning`, `iron_body`), so the switch needs one map between them (or renames the branches).
- A live fighter needs: `level` (the layer), `arts` (art → level, capped by the root rule), `kit = new MultiKit(kits, loadout)`, `p = Gear.profile(...)`, its bars set from `p`, `pack`, `side`, `name`. Companions are fighters on the player's side with the planner (an empty loadout gives them every skill they know).
- Root-rule caps (Lv 30 without the matching root), placing points and the root bonus belong to the sheet, not the engine.

## Stage 3, part 1: built (17 November 2026, branch `engine-switch`)

The arts side of stage 3. The character's attributes, gear and event checks are part 2.

- **`arts.json`** (new, `src/main/resources/games/xianxia/`): the 11 arts, generated from the battle5 kits (skill ids, AP, cooldowns, levels) and the art docs (skill effects, every level's reward) by `docs/games/xianxia/tools/gen-arts.js`: rerun it when an art doc or kit changes. **One id everywhere:** the kits' ids (`thunder`, `spear`, `corpse`, `shadow`, `water`, `iron`, `fire`, `fist`, `ice`, `saber`, `sword`); the live game's `lightning` and `iron_body` are gone.
- **`world/art/ArtCatalog`** (new): the arts, their skills and level rewards, the root and element (the root rule), and `nearest(old)`, the mapping from a removed art to the nearest new one (The mapping, above).
- **The world on the catalog:** art points, caps and the root rule (`Cultivation.branchPoints`, `branchCap`, `spendBranchPoints`, `loseLayer`: no `Content` argument any more), the kept insight (`Reincarnation`), the Arts tab's data (skillbook, art preview: every level's reward as `levels`; fork fields stay in the DTOs, always empty), the starting kit's arts, generated sects' arts, NPCs' arts (an NPC holding a removed art gets the nearest new one when it next needs it), the arts a sect can be founded on.
- **No forks:** `CHOOSE_FORK` answers that the arts have no forks; `forks.json` and `ForkCatalog` stay only for the old engine (the grid).
- **The loadout:** up to **8** learned battle skills, stored as `art:skill` keys; without a choice, the 8 highest-level ones. Corpse's Grasping Dead (an upgrade action, kind "upgrade") takes no slot.
- **Skill ids are shared between arts** (`palm`: Corpse, Fire, Fist; `sea`: Corpse, Fire; `step`: Thunder, Fire, Shadow; `lotus`, `heaven`, `mountain`): battle5's `MultiKit` now keys skills by the skill itself and takes loadouts as `art:skill` (a bare id still means the first art that has it); `LiveFight`'s options and moves name a multi-art fighter's skills `art:skill`.
- **Data:** `items.json` has 11 manuals (`manual_<art>`) in place of 26; shops, sects' teachings and treasuries and events' manual grants are mapped to the nearest new art (Green Reed: Fist, Water; Blood River: Saber, Fist; Azure Cloud: Thunder, Sword; Hundred Beast: Iron Body, Fist, Saber); the first-life manual choices say the new arts (Green Reed's Water; Hunter Bai's knife for Shadow and the spear).
- **Left for the old engine (the grid prototype):** `branches.json`, `skills.json`, `rewards.json`, `forks.json`, `statuses.json`, `reactions.json`, `sim/`.
- **Stage 4 must know:** the old fight code (`Encounters`: player and NPC builds, the codex) still reads the old content, so fights on this branch fail at runtime for the new art ids until stage 4 moves them to battle5; `bestiary.json`'s people keep their old arts until stage 4 gives enemies v0.5 builds; Grasping Dead has no loadout slot, so the fight must let it through whatever the loadout says; the codex should record `art:skill` keys.

### Stage 3, part 2: built (17 November 2026, branch `engine-switch`)

The character's attributes, gear and event checks.

- **`world/life/Attribute`** (new): the seven fight attributes (each maps to `battle5.Attr`) plus **Dao Heart** and **Fortune**, the event-only values free points can't buy. `CharacterSheet.focus`, `placed` and `bonusStats`, origins, events and the DTOs use it; the old `battle.model.Stat` stays only for the old fight code and the grid (`Attribute.old()` / `toOld()` feed it until stage 4).
- **`world/life/Stats`** (new): the attributes now, rounded. **`checkTotal()`**, what event checks and the heart demon divide by, is every attribute **but Vitality**, plus Dao Heart: half of every root's bonus goes to Vitality, so with it in no other share would reach a target.
- **Gaining attributes** (`Cultivation`): free points 10 + 1.15^(L−1) for every layer of **both** roots; each root's bonus (every layer's points, and 4 more times at Lv 11, 21 …, as the simulation's `Build.profile` has it) split **2:1:1** (Qi: Vitality, Divine Sense, Essence; Body: Vitality, Physique, Strength); **Dao Heart** a seventh of each major breakthrough layer's points, plus events and tribulations (a tenth of the breakthrough's 5× points, at least 2). An **empty focus** follows the simulation's split for the stronger root (Qi: Essence 40, Vitality 25, Divine Sense 15, Physique 10, Agility 5, Comprehension 5; Body: Strength 40 in Essence's place, Physique and Divine Sense swapped). **Every attribute costs one free point** (Comprehension no longer costs 2). `Cultivation.profile` / `Items.profile` give HP, both armours, attacks, crit, initiative through `Gear.profile`.
- **Breakthrough chance:** the stat part is the share of **Divine Sense + Essence** (Qi) or **Physique + Strength** (Body) in the seven, × 25, at most +15%; the heart demon reads Dao Heart's share of `checkTotal()`.
- **Origins** (`origins.json`) on the seven: the old Physique became Vitality and Strength (orphan, fisher, hunter's Strength), or stayed Physique (slave, monk).
- **Events:** the **89 checks** keep their share formula on `checkTotal()`; there's one value more in it (Strength), so every target is **× 6/7** (0.20 → 0.17); the 4 Physique checks (feats of strength) check **Strength**. The shrine's Dao Heart check (0.2 → 0.17) and the secret realm trials (0.24 → 0.21; the body trial checks Strength) likewise. The **focus grants** (training scenes, Hunter Bai's Shadow and Spear) give the simulation's builds on the seven.
- **Gear:** every weapon and focus in `items.json` has a `weapon` type and every armour an `armour` type: sword SWORD, saber SABER, spear SPEAR, wraps FIST, staff STAFF, ring-blade BLADE, **needles DAGGER** (Shadow's), bow **BOW** and shield **SHIELD** (new plain types in `battle5.Gear`, a shield ×0.8, until Archery and Shield are made), foci FOCUS; robe ROBE, vest LIGHT, plate HEAVY. `Items.weaponOf` / `armourOf` turn the gear worn into `Gear.Weapon` / `Gear.Armour` (tier and grade). The old `physical` / `spell` / `impact` values stay for the old fight code until stage 4.
- **Accessories removed:** the 24 items, their 24 recipes, the `ACCESSORY` kind, the two slots, their shop lines (6) and the Hidden Market's and rogue camps' stock; the secret realm treasure that was a ring is a Heaven-Fall Sword. Storage rings stay (they aren't a slot).
- **Gear bonuses on v0.5** (`Items.bonusPool`): no Qi cost and no block (gone in v0.5); **physical / spell armour** bonuses (+% of that armour) on robes, vests, plates, orbs and shields; resistances to v0.5 statuses (Knockdown on plates). Each `Items.Bonus` now carries its **id, size and art** for battle5 (stage 4); the old fight code reads the armour bonuses as max HP meanwhile.
- **The starting weapon choice:** the tier 1 weapons the 11 arts fight with (saber, spear, fist wraps, needles, ring-blade) and the three foci. Swords, staves, bows and shields wait for their arts (the hunter still starts with a bow).
- **The Character tab** gets `fight` (`FightNumbers`: max HP, both armours, both attacks, piercing, crit, crit damage, Agility and Comprehension shares, initiative), from the attributes and the gear worn.
- **Part 1 left a `lightning` id** in `secret_realms.json` (the Rift Fragments' insight art): now `thunder`.
- **Tests:** `AttributesTest` (new: free points, the root bonus split and its breakthrough ×4, Dao Heart, the default focus, HP and armour from attributes); `PlacingStatsTest`, `EventsTest` (the share on `checkTotal`), `CultivationTest`, `ItemsTest` (no accessories; every gear piece typed; `weaponOf` / `armourOf` / `profile`), `ReincarnationTest` and the old-engine tests' sheets moved onto `Attribute`. Every xianxia test passes except two in `XianxiaWorldApiIntegrationTest` that **already failed on part 1's commit** (`forksAreChosenOnceAndTheLoadoutIsTheFightersSkills`: the forks are gone; `anArtsManualShowsWhatItTeaches`: 422 on the new manual ids): stage 4 rewrites them with the fight API.
- **Stage 4 must know:** fights still run on the old engine, fed the new attributes through `Attribute.toOld()` (Vitality and Strength fold into Physique); the new numbers (`Items.profile`, bonus ids) are ready for battle5. The UI (stage 5) gets new attribute keys (VITALITY, STRENGTH, FORTUNE) and `fight` in the character view, and loses the accessory slots.

## Stage 4, part 1: built (17 November 2026, branch `engine-switch`)

The fight core and wild fights on battle5.

- **`world/explore/LiveFights`** (new): a fighter as it came into a fight is a **`Spec`**, stored in the `OpenFight` so every replay is the same. The player: placed attributes with any injury, every art within its root cap, the 8-skill loadout, weapon and armour. A person: its art, the simulation's build at its level, its art level. A beast or undead: its `MonsterKit` family. `setup(fight, items)` builds battle5's `LiveFight.Setup`: the player (fighter 0), companions, enemies; no fleeing in death fights. Also `player(sheet, …)`, `person`, `monster`, `enemy(template, …)` (people on the nearest new art; `monster` templates on a family by what they are: wolves and monkeys Pack; snakes, spiders, scorpions and serpents Venomous; bats and cranes Flyer; undead Undead; the rest Brute), `item(…)` (fight items on v0.5: pills heal or restore armour; the Fireball and Water talismans and the Minor Killing Array hit with a status; the Berserk Pill, Antidote and Divine Wind Talisman have no v0.5 counterpart yet and aren't offered) and `autoPlay` (tests and sweeps).
- **`OpenFight`** stores the specs and battle5's moves (`LiveFight.Move`, targets by fighter index); the old builds, stat maps and gear fields are gone.
- **The service:** `startFight` sets the player's spec and pack (only items that do something in a fight) and companions. `FIGHT` takes the request's move (SKILL as `art:skill`, GUARD, ITEM, FLEE, END; BASIC and reaction plans are gone), checks it by replaying, stores it. `AUTO_FIGHT` hands the rest to the planner (`LiveFight.play(…, true)`). The end applies items used, the codex (battle5's skill-use keys), companions (fallen ones injured, or dead in death fights), then the existing aftermath (loot, injuries, death and killer's fights, tribulations, realms, events, rivals, contests, wars, sites, abode seizures, roads). The Character tab's resistances come from the arts (battle5's setup).
- **The fight view** (`FightView`): round, AP left, every fighter with HP and both armours, level, and statuses and art mechanics from `StatusView` (kind: harmful, helpful or mechanic); options grouped by move with their targets and the skill's effect line. The UI (stage 5) moves to these shapes.
- **Companions:** up to **3** (`MAX_COMPANIONS`); each on its art (the nearest new one) at its level, driven by the planner (stances are kept but not yet read).
- **Grasping Dead** (an upgrade's action) needs no loadout slot (`MultiKit.knows`).
- **Bosses:** the HP multiplier (`BOSS_HP`) is gone; a boss is a higher cultivator by its level.
- **Enemy placement on v0.5** (tuned by the sweep below): in a region with a level range, a normal fight brings **at most 3** enemies, each at **the rolled level but at least 2 layers below the player**, and **2 more below for each other member**. An **elite is its alpha alone**, **level with the player** (a beast or undead **one above**), never above the region's top + 1 nor into the next realm. All are system-property knobs: `Encounters` (`xianxia.groupMax`, `normalBelow`, `groupStep`, `eliteSize`, `alphaAbove`, `beastAlphaAbove`) and `LiveFights` (`xianxia.monsterEdge`, 0). `threat()` (cultivation from a fight) counts the new placement.
- **The enemy sweep** (`EnemySweepTest`): a player at each region's low, middle and top level on Thunder, Fire, Spear or Saber with Mid gear of the region's tier, against every fight of the region's table, the planner on both sides:

| Region | Levels | Normal | Elite |
|---|---|---|---|
| Stonebrook Valley | 1–5 | 86% | 24% |
| Riverbend Town | 2–6 | 97% | – |
| Misty Pine Hills | 3–8 | 87% | – |
| Old Iron Mine | 5–10 | 94% | 60% |
| Cloudrest City | 8–14 | 100% | – |
| Black Wind Forest | 11–15 | 100% | 60% |
| Jade Spring Valley | 13–18 | 94% | – |
| Thousand Sword Peak | 19–25 | 98% | 43% |
| Blood River Marsh | 20–27 | 99% | 53% |
| Red Sand Desert | 22–28 | 98% | 67% |
| Deep Beast Mountains | 30–36 | 98% | 65% |
| Sunken Palace Lake | 28–34 | 100% | 72% |
| Ancient Battlefield | 40–47 | 91% | 100% |
| Heaven's Rift | 50–58 | 99% | 69% |

  Normal fights land in 86–100% (target 85–95%; several regions sit a little easy). Elites land in 43–72% (target about 60%), except Stonebrook's alpha wolf (24%: at Lv 1–3 one layer is a large share of everything) and the Ancient Battlefield's War Puppet (100%: **the Undead family is weak**, losing nearly every one-on-one at its level; a `MonsterKit` tune for part 2). Layer for layer, beasts lose to cultivators (a player wins 80–100% one-on-one against a family at its level), which is why a beast alpha stands one above.
- **Tests:** `LiveFightsTest` (new: replay determinism through the stored setup and moves, root caps and the loadout, people and beasts, fight items, Grasping Dead), `EnemySweepTest` (new), `EncountersTest` (placement on v0.5, v0.5 enemy builds, no boss multiplier), the API test's fights (a move by hand, then AUTO_FIGHT), and the two API tests stage 3 left failing rewritten (the loadout as `art:skill` with no forks; an art's manual: 8 skills and 60 levels). `EliteProbeTest` and `OpeningFightTest` (old-engine balance probes) are gone; `FightItemsTest` keeps only the old engine's names, for the grid.

## Stage 4, part 2: built (17 November 2026, branch `engine-switch`)

Every other fight source on v0.5, companions' stances, the Undead family, the three fight items, and a sweep of bosses and tribulations.

- **Bosses with followers** (`Encounters.openBoss`, boss rule (b), `05-combat.md`): a higher cultivator, never a multiplier.
  - **Set piece** (a Region Lord): the boss **3 above** the party's level with **2 followers 2 below** it, as measured for a party of 4.
  - **Scaled to the party** (a secret realm's boss): with 0 / 1 / 2 / 3 companions the boss stands 0 / 1 / 2 / 3 above and brings 0 / 0 / 1 / 2 followers, so a lone cultivator meets a peer and a full party the set piece. The companions counted are those who'd fight today (`fitCompanions`).
  - **Inside the party's realm:** the boss never stands in a higher realm than the party's lowest member (the companions, 2 below). Across the realm line a breakthrough's points make it a wall: the first sweep had a party at Lv 11 with companions at 9 winning **9%** against a Lv 14 lord.
- **Region Lords' hook** (`Encounters.openLord`, `lordPartyLevel`): the lord at the region's top, the party at its natural level **top − 3**, but never with its companions below the top's realm (Cloudrest, top 14: the party at 13, the lord at 16). The Region Lords step builds on it.
- **Secret realm fights:** their bosses go through `openBoss` (scaled, followers from the zone's fights); the zone's other fights keep the range placement of part 1.
- **Tribulations and the Ascension** (`Encounters.openTribulation`): the bolts are **Heavenly Lightning**, a new `MonsterKit` family (`LIGHTNING`): Lightning Strike, Gathering Storm (+25% a stack, up to 3), Heaven's Judgment (240% + 40% a stack). **No Paralyze**: as Thunder cultivators, two or more bolts chained Paralyze on a lone cultivator and won 100%. A glass-cannon build (Essence, little Vitality: a bolt strikes and fades). Every bolt stands **3 below** the level the breakthrough reaches and **3 more for each other bolt**, never below the caller's realm. Still death fights, alone.
- **Fights without a region range** (event fights, sect war parties, outposts, any `openGroup` with no range): part 1's placement around the player instead of the old `groupOffset`. A normal group's members stand **2 below**, **2 more per other member**; an elite's alpha **level with the player** (a beast one above from Lv 6), its pack 4 below.
- **Abode seizures:** a sect's outpost is now an **elite** (its leader level with you and two disciples 4 below), not three disciples far below. The rogue cultivator and a follower were already one.
- **Duels** (contests, rivals, past-life foes): unchanged on the new core (`openDuel`, the NPC on the nearest new art at its level).
- **Beast alphas below Lv 6** stand level with the player, not one above (`xianxia.beastAlphaFrom`): one layer is too large a share at Lv 1–3, and Stonebrook's alpha wolf went **24% → 68%**.
- **The Undead family:** Grave Claw and Crushing Palm strike as **Spell** (grave qi). Their build is Essence on a focus, so a physical claw had hit with almost nothing. The War Puppet went **100% → 58%**.
- **Companions' stances** (`Planner.Valuer.stanceLean`): FOLLOW weighs the enemy its leader last struck ×1.6; PROTECT values its leader's health ×2 (and the enemy that hit the leader hardest ×1.6); SUPPORT values every ally ×1.4 and the enemies ×0.9; FREE leaves the weights alone. `LiveFights.setup` gives each companion its stance and the player as its leader.
- **The three fight items** now have v0.5 effects:
  - **Berserk Pill:** 3 rounds of +15 / 20 / 25 / 35% damage dealt by grade, and 15% more taken (`24-item-catalog.md`).
  - **Antidote Pill:** washes Corpse Poison and Poison out.
  - **Divine Wind Talisman:** +50% (+10% a grade) to the next flee this fight.
  - `FightItem` gained `rounds`, `dealtUp`, `takenUp`, `cleanse` and `fleeUp`; `Fighter` gained the Berserk rounds and the flee bonus.

### The sweep (`EnemySweepTest`)

Normal fights are unchanged at **86–100%**. Elites are **43–78%**: Stonebrook 68%, Old Iron Mine 78%, Black Wind 60%, Thousand Sword Peak 43%, Blood River 53%, Red Sand 67%, Deep Beast 65%, Sunken Palace 72%, Ancient Battlefield 58%, Heaven's Rift 69%.

**Region Lords** (a party of 4 at the natural level, a Sect Elite lord with 2 followers): **27–69%, about 50% on average.** That's a little under rule (b)'s 56–64% from the party simulation, where the companions were the base party on the sim's own builds.

| Region | Party Lv | Win | Region | Party Lv | Win |
|---|---|---|---|---|---|
| Stonebrook Valley | 3 | 60% | Thousand Sword Peak | 23 | 46% |
| Riverbend Town | 3 | 69% | Blood River Marsh | 24 | 58% |
| Misty Pine Hills | 5 | 46% | Red Sand Desert | 25 | 33% |
| Old Iron Mine | 7 | 48% | Deep Beast Mountains | 33 | 52% |
| Cloudrest City | 13 | 38% | Sunken Palace Lake | 33 | 52% |
| Black Wind Forest | 13 | 46% | Ancient Battlefield | 44 | 54% |
| Jade Spring Valley | 15 | 27% | Heaven's Rift | 55 | 67% |

**Realm bosses** (scaled), alone / with 3 companions: the Drowned King 54% / 67%, the Founder's Sword Spirit 63% / 90%, the Undying General 50% / 88%, the Guardian of the Gate Above 52% / 75%.

**Tribulations** (alone, a death fight): Lv 30 → 31 with 2 bolts **100%**, 40 → 41 with 3 bolts **81%**, 50 → 51 with 4 bolts **73%**; the Ascension (5 bolts at Lv 60) **67%**. Heaven grows harsher with each realm.

### Tests

- `FightSourcesTest` (new): a lord's set piece and its realm, a realm boss scaled and kept in its realm, a tribulation's bolts, fights without a range, a duel on the nearest new art. Each fight is played to its end.
- `FightItemsAndStancesTest` (new): the three items, the four stances' weights, and no Paralyze from heaven's lightning.
- `EnemySweepTest`: the boss and tribulation sweeps.
- `EncountersTest` and `LiveFightsTest` updated: the beast alpha below Lv 6, and the three items.
- The full xianxia suite: 291 tests, 0 failures, 3 skipped.

### Left after stage 4

- **No API test per fight source.** Sources are covered at the `Encounters` level (opened, then played through battle5), and the API test plays a wild fight. A tribulation, a realm boss and a lord can't yet be reached through the API without long setup.
- **Region Lords** themselves (the step after Sect v2): the regions' lords, the contested lock and their fights, built on `openLord`.
- **Sect duels** (Sect v2's champion duels) don't exist yet; war parties and outposts are covered.
- **Balance to watch:**
  - Lords run a little hard (about 50%, Jade Spring 27%).
  - Realm bosses run easy with a full party (67–90%).
  - The sweep's companions are sim builds 2 below; live companions are NPCs at their own levels.
- The UI (stage 5) on the new `FightView`.

### What part 1 left (now done)


Every fight source already opens through the new core (`startFight` builds them all; they compile and run), but these still use group rules made for the old engine and haven't been checked by a sweep or an API test:

- **Bosses with followers and Region-Lord-style fights** (boss rule (b): the region's top level +3 with 2 followers; `fight.boss` is set but nothing builds the followers).
- **Secret realm fights** (`realmFight`, the realm bosses) and their win rates.
- **Contests, rivals' duels and past-life foes** (`openDuel` with an NPC spec: they run, untuned).
- **Sect missions, war ambushes and sect duels**, **abode seizures** (the outpost's 3 disciples; the cultivator and a follower), **site guardians**, **event fights** (`openGroup` without a range still uses the old `groupOffset` placement).
- **Tribulations and the Ascension** (Heavenly Lightning: `tribulation_lightning` fights as a Thunder person).
- **Companions' stances** (planner-driven for now) and the **Undead family** tune.
- **Fight items** with no v0.5 counterpart: Berserk Pill, Antidote Pill, Divine Wind Talisman.
- The UI (stage 5) on the new `FightView`.

## Risks

- **Balance outside the sim.** The 11 arts were tuned as duels on the sim's builds (fixed point weights, Mid gear, one art each). Live characters place points freely, wear any grade and mix arts; mixed builds and gear grades are untested. Plan a check after stage 4: duels with a few live-style builds per band.
- **Enemy tuning starts over.** The bestiary was tuned on the old engine; every region's fights need the stage-4 sweep, or the early game will be too hard or too easy.
- **Speed.** Replaying a long fight with the Planner on every request may be slow; stage 2's timing test decides whether the fight needs a cached state instead of a pure replay.
- **Determinism.** Replays need the Planner and every kit to use only the fight's seeded random source.
- **Several kits on one fighter.** Kits keep their state on shared `Fighter` fields; two arts must not clash (they don't today: each art has its own fields), and hooks that return a multiplier must combine (multiply) rather than overwrite.
- **Events and progression.** 89 event checks and the breakthrough chance change scale; a pass over their targets is needed or checks become trivial or impossible.
- **The reset** loses every current world, as decided.

## Decided: the open questions (the user, 17 November 2026)

1. **Accessories are removed.** Gear is one weapon and one armour, as `09-items-and-equipment.md` v0.2 already says; the 24 accessories go.
2. **A loadout of 8 battle skills**, chosen from every art the character knows (mixed builds still work; the fight screen stays readable).
3. **Fight items cost 1 AP** (a pill or a talisman).
4. **Flee costs 2 AP and works by chance** (Agility share and level difference); never in a death fight or a killer's fight.
5. **The grid prototype is kept on its own.** Stage 6 keeps what it needs of the old engine, isolated from the game, instead of deleting it.
6. **Element arts keep the root rule:** Thunder, Fire, Water and Ice reach Lv 60 only with the matching root, and stop at 30 otherwise.
7. **Removed arts map to the nearest new art** (the mapping above) for NPCs, enemies and sects, until each is remade.

## Stage 5: built (17 November 2026, ng-ui branch `engine-switch`, ng-ui 398619c)

The UI on battle5 and the v0.5 stats.

- **Fight view:** 4 AP, HP and both armour bars for every fighter, statuses and art mechanics as chips with their explanation, skills with their effect line and target, Guard, items, flee (with its chance), End turn, Auto-battle, companions with their stance, support aimed at an ally or yourself. The turn plays back hit by hit from each hit line's bracket (`[hp pa sa]`, hidden on screen).
- **Character tab:** the 7 attributes plus Dao Heart and Fortune, the "In a fight" numbers, resistances from the arts. **Arts tab and manual:** the 11 arts, the root rule, all 60 levels. **Inventory:** the 8-skill loadout across arts; no forks, no accessory slots.
- **API fixes for it (ng-api d14070a):** the hit line's bars; weapons, foci and armour described on the v0.5 numbers; fight items described by what they do in battle5; the fight view's item and flee options carry their line and chance.
- **Not checked in a browser:** the browser tools weren't connected and the API needs a signed-in user; type check, lint and the DTOs field by field instead. Stage 6 should play a fight end to end.

## Stage 6: built (17 November 2026, branch `engine-switch`, merged to `main`)

- **Reset:** the world format guard above (`CONTENT_VER` 1.0, OUTDATED in the list, HTTP 410, delete allowed); an API test covers it. A fixed world seed for tests (`xianxia.world-seed`, unset in normal use) made the API tests deterministic.
- **Deleted:** the old engine (`battle/engine`, `battle/sim`, ~5,000 lines) and its content `sim/builds.json`, `sim/enemies.json`; the old engine's tests (`battle/**`: BattleEngineTest, ReplayTest, FightItemsTest, SimulationTest, ForkRewardsTest, StatSplitDocsTest); `Items`' old gear numbers (reference attack/defense, `gear()`, `weapon()`, `gearPassives()`, own creation) and its old-passive bonuses; `Attribute.toOld`; every `Content` parameter in the world code.
- **Moved to `common/`** (the world and the grid both use them): `Rng`, `Realms`, `Element`, and `Json` (the content-file reader).
- **Kept for the grid prototype, isolated:** `grid/legacy/content` and `grid/legacy/model` (the old content loader and builds) with `branches.json`, `skills.json`, `statuses.json`, `reactions.json`, `rewards.json`. Nothing outside `grid/` imports `grid.legacy`.
- **The world's own fight types:** `world/explore/Move` (SKILL, GUARD, FLEE, ITEM, END, AUTO) and `Outcome`.
- **Progression simulation:** `ProgressionSimulationTest` drives lives through the service, so it runs on battle5 already (opt-in, `-Dxianxia.sim=true`).
- **End to end:** `aLifeCultivatesToRealmTwo` now explores, plays its first fight move by move, rests off what it costs, and breaks through to realm 2, all through the API.
- **Docs:** `04-skills.md`, `05-combat.md`, `16-save-and-data.md`, `18-ui-screens.md`, `19-build-plan.md` carry an engine-switch note.
- **Tests:** the full ng-api suite passes (617 run, 3 opt-in skipped); ng-ui type check and lint clean.

## Fix: fighting without an art (17 November 2026)

The economy sim (`sim-reports/economy-v1.md`) found service bots losing about 99% of fights: 8 of 9 origins start with no art, and the old basic attack had gone. Fixed with a universal **Strike** (`05-combat.md`, Actions), an artless fighter carrying a level-0 placeholder kit (no Fist techniques), the planner reading an artless fighter's damage type and output from its Strike (it had read the placeholder's physical type and stopped attacking enemies with thick spell armour), realm 1's young enemies, small groups for low-level players (event fights too: the first-life fight's two Lv 1 wolves beat a Lv 1 player nearly every time), and **a plain starting weapon** for a life that chose none and whose origin gave none (a tier-1 Low focus for Qi, a blade for Body: a fresh life had fought unarmed, attack 6). A bug on the way: the player's "always has Strike" mark was set before the fight gave out ids, so every fighter got it; now set after. Band reports unchanged.
