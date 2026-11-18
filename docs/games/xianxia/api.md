# Xianxia API

The contract between the xianxia game and its UI. Every request needs the login token (`Authorization: Bearer ...`), and each user sees only their own worlds. Requests are wrapped as `{"body": {...}}` and responses use the shared format `{"message": ..., "data": ..., "detailMessage": ...}` (`docs/guidelines/controller_guidelines.md`). A refused action answers **400** with the reason in `detailMessage`; another user's world answers **404**.

Built so far: **milestones 2–4 and 6–8, and most of 5**: a life that cultivates; the tier 1–2 map with exploring, travel and fights; events with choices, checks and named NPCs; items, shops, gear and sects; the narrator; death and reincarnation (`19-build-plan.md`).

## Endpoints

| Method and path | Body or params | Returns |
|---|---|---|
| `GET /xianxia/worlds/list` | — | `WorldSummary[]` |
| `POST /xianxia/worlds/create` | `{ "name": "..." }` | `WorldView` (status `CHOOSING`, with `options`) |
| `GET /xianxia/worlds/get` | `?worldId=` | `WorldView` |
| `POST /xianxia/worlds/delete` | `{ "worldId": 1 }` | `null` |
| `POST /xianxia/worlds/startLife` | `{ "worldId": 1, "optionKey": "sect_way", "name": "Su Qing", "insight": null }` | `WorldView` (status `ALIVE`). After a death, `insight` may name a branch from `pastLife.insightOffer` to carry instead of the one kept |
| `POST /xianxia/worlds/act` | An action (below) | `ActionResult` |
| `GET /xianxia/worlds/scenes` | `?worldId=&page=0` | `SceneView[]`, newest first, 20 per page |
| `GET /xianxia/worlds/map` | — | `MapView`: every known region and road |
| `POST /xianxia/worlds/narrate` | `{ "worldId": 1, "sceneId": 42 }` | `SceneView`: the narrator writes a scene whose `narratable` is true, once, and keeps it. If the model fails, the scene comes back with its plain text and can be asked for again |
| `GET /xianxia/worlds/usage` | `?worldId=` | `UsageView`: what the narrator has cost this world |
| `GET /xianxia/worlds/people` | `?worldId=` | `NpcView[]`: the named NPCs met in this world, newest first |

- At most **3 worlds** per user.
- A world's first life is offered the 3 designed starts (`hard_road`, `sect_way`, `hunters_eye`) and one `random` option (`28-first-hour.md`). After a death, 3 rolled options (`option_1`…`option_3`), and starting one moves the world 16 years on (`07-death-and-reincarnation.md`).

## Actions

`POST /xianxia/worlds/act` with `{ "worldId": 1, "type": "...", ... }`:

| `type` | Fields | Does |
|---|---|---|
| `MEDITATE` | `root`: `QI` or `BODY`; `until`: `LAYER` (default), `BREAKTHROUGH`, `CYCLES` or `STONES`; `cycles` (1–10,000, with `CYCLES`); `count` (spirit stones, 1 to what you carry, with `STONES`) | Meditates in the wild. Stops after one layer, at a realm's peak with the breakthrough's cultivation gathered, after the cycles, when the set stones are absorbed (`STONES` uses them whatever `SET_STONES` says), or at death of old age. Calendar time per cycle grows with the realm (`26-pacing.md`). Each root's `previews` in the character view say what `LAYER`, `BREAKTHROUGH` and about a year of `CYCLES` would cost; 180 days or more ends with a seclusion report (a `NEWS` scene) |
| `BREAKTHROUGH` | `root` | A major breakthrough, when `breakthroughReady`. Uses the best breakthrough item carried, or none at −25%. Takes 1 day. From realm 3, a successful roll calls Heaven's Tribulation instead: a death fight against 2/3/4 bolts of heavenly lightning (into realm 4/5/6) at the new level. Win and the root steps up, with Dao Heart (that layer's stat points ÷ 3 × 1.5); lose and the life ends unless an escape saves it; a draw keeps the old level. The root view shows `tribulationBolts` |
| `FULFIL_COMMISSION` | `choice` (an order id) | Delivers a town's order (`region.commissions`) for its stones |
| `ENTER_CONTEST` | — | At your sect while its contest is on (`sectView.contest`): three duels |
| `SECLUSION` | `points` (1–5 years) | At your sect: leave from the yearly duty |
| `LEAVE_SECT` | — | Leaves your sect |
| `DONATE` | `item`, `count` | At your sect: items for contribution (2 × sell price) |
| `SECT_HEAL` | — | At your sect, injured: the healer, for contribution (`sectView.healCost`) |
| `INVITE_COMPANION` | `choice` (an NPC id) | A friend who travels with you (`people[].canInvite`); up to 3 companions (the code still allows 2) |
| `HIRE_GUARD` | — | In a town with a market: a guard for 60 days (`character.party.hireCost`) |
| `SECT_COMPANION` | — | At your sect, inner disciple or above: a fellow disciple (`party.canAskSect`) |
| `SET_STANCE` | `choice` (NPC id), `slot` (FOLLOW, PROTECT, SUPPORT, FREE) | How a companion fights |
| `DISMISS_COMPANION` | `choice` (NPC id) | Parts ways |
| `BIND`, `UNBIND` | `item` | Soul-binds a piece of gear you carry or wear (1 day, 10 × D(tier) stones), or frees it (1 day). Bound items can't be lost on defeat or sold |
| `REFINE_BOUND` | `item` | Raises a bound piece one grade with its recipe's materials (Artifact Refining at its tier) |
| `CHOOSE_FORK` | `branch`, `choice` (A or B), `slot` ("2" for the Lv 40 fork) | An art's path, once a life: Lv 20 (the fork), then Lv 40 (its second fork, by the first). The fork skills (Lv 42, 60) and fork rewards follow it. `character.skillbook.arts[].fork1/fork2` show the options and whether they're open |
| `SET_LOADOUT` | `skills` (ids, by slot) | The skills taken into fights, one entry per slot: at most `skillbook.slots`, all unlocked; `""` or null leaves a slot empty (a skill can sit in slot 6 with 4 and 5 open). An empty list, or every slot empty, hands the choice back to the game (the highest-level skills that fit) |
| `ENTER_REALM` | — | At a secret realm's region while it's open, under its realm cap, carrying its token (`secretRealm.enterBlocked` says why not). Uses the token; once per opening |
| `REALM_NODE` | `choice` (a node's index) | Inside a secret realm: takes one of `secretRealm.nodes`. Fights open as usual; an EXIT leaves with what you found. Only realm, fight and pack actions work while inside |
| `ASCEND` | — | At Heaven's Rift with a root at Lv 60 and no injury (`ascendBlocked` on the character says why not): the last tribulation, 5 bolts at Lv 60, a death fight. Winning ends the life with cause `ASCENDED` and merit 80 |
| `REST` | `days` (1–3,600) | Passes time; heals injuries whose time is up |
| `SET_FOCUS` | `focus`: `{ "ESSENCE": 3, "DIVINE_SENSE": 1 }` (weights 1–10; not `DAO_HEART`) | How free stat points are spent (`25-player-choices.md`) |
| `SPEND_BRANCH_POINTS` | `branch` (e.g. `sword`), `points` | Raises a branch. Needs its manual; capped by the root's level, 10 per manual volume, and Lv 30 for an element branch without its spirit root |
| `EXPLORE` | `days` (1–30, default 1) | Explores the current region day by day. Each day rolls its encounter table: a fight, gathering (materials into `items`), or a quiet day (discoveries, meetings and story events come with milestone 5). A fight stops the outing and opens |
| `TRAVEL` | `to` (a region id on one of `region.roads`) | Takes the road. Each day on it has a 15% chance of a fight (the first half from the region left, the rest from the one ahead); after the fight the road goes on |
| `FIGHT` | `move`: `{ "type": "SKILL" | "BASIC" | "GUARD" | "FLEE" | "END", "skill": "quick_slash", "target": 2 }` | One move in the open fight. `target` is a fighter's `index`; leave it out when the option's `targets` is empty. `END` ends the turn (AP left is kept for reactions). Refused with the reason when it can't be done |
| `AUTO_FIGHT` | — | Plays the rest of a normal fight as the auto-battle AI would. Refused for elites |
| `BUY` | `shop` (an id from `region.shops`), `item` (an offer's `key`), `count` (1–99) | Buys from a shop in this region. A manual is its first volume, and starts that branch |
| `SELL` | `item` (a carried key), `count` | Sells to any shop in this region for the item's `sell` price (40% of its shop price) |
| `USE` | `item` | Uses a carried pill: a cultivation pill's cycles go straight to its root (with impurities, and half as much each time on the same layer); a healing pill shortens an injury; a cleansing pill purges impurities |
| `EQUIP` / `UNEQUIP` | `item` / `slot` (`weapon`, `armour`) | Wears a weapon, focus or armour of your realm's tier or below; its attack and defense count in fights |
| `TAKE_MISSION` | `mission` (an id from `sectView.board`) | Takes a mission at your sect's gate; 2 at a time |
| `HAND_IN` | `mission` | Hands in a gathering mission's materials at the sect (the lowest grades that qualify go first) |
| `GUARD_DUTY` | `mission` | Stands a guard mission's days at the sect |
| `TREASURY_BUY` | `item` (a `key` from `sectView.treasury`, e.g. `manual:fist:2` or `foundation_pill@MID`) | Buys from the sect's treasury with contribution |
| `PROMOTE` | — | Takes the next rank at the sect, when its realm and contribution earned are met |
| `CHOOSE` | `choice` (a choice `id` from `world.event.choices`) | Answers the open event. A choice with a check rolls it (the chance shown). Its outcome may start a fight (then `world.fight`) or open the next step of a chain (then a new `world.event`) |

While a fight is open (`world.fight` isn't null), every other action is refused; the same while an event waits for a choice (`world.event`). Exploring's discovery, meeting and story days open an event that fits (`13-events-and-narrator.md`); so does a follow-up that's due. Starting a life opens its origin's opening event. When it ends, a `FIGHT` scene says how, and what it gave or cost: a win gives cultivation without calendar time (0.5 cycles, 2 for an elite, less when the enemies were far below) and loot (beasts' materials and cores, cultivators' stones); a defeat leaves a Light injury (Heavy against an elite) and takes 20% of your stones; fleeing or a draw gives nothing.

## Shapes

```text
WorldSummary { id, name, day, date, lifeNumber, status, realm }

WorldView {
  id, name, day, date ("Year 3,016 of the Decline, day 14"),
  status: CHOOSING | ALIVE, lifeNumber,
  options: StartingOption[]            // while CHOOSING
  character: CharacterView | null,     // while ALIVE
  recentScenes: SceneView[],           // newest first, up to 5
  region: RegionView | null,           // while ALIVE
  fight: FightView | null,             // while a fight is open
  event: EventView | null,             // while an event waits for a choice
  pastLife: PastLifeView | null        // while choosing after a death
}

PastLifeView { number, name, cause (OLD_AGE | DEATH_FIGHT), age, realm, merit,
               insightOffer: { branch, name, level }[], insightKept: { branch, name, level } | null, daoHeartCarried }

EventView { id, text, choices: { id, label, check ("Divine Sense" | null), chance (% | null) }[] }

NpcView { id, name, kind, region, life, metDay, facts: string[], alive, age, realm }

UsageView { calls, scenesNarrated, inputTokens, outputTokens, costUsd, costPerScene, yearsPlayed, costPerYear }   // facts: met, owes_you, you_owe, friend, grudge, killed_by_you…

RegionView { id, name, tier, controller, line, roads: { to, name, tier, days }[],
             shops: { id, name, offers: { key, name, kind, price, about }[] }[] }

ItemView { key ("wolf_pelt@MID"), name, kind, count, sell (0: can't be sold), usable, slot (weapon | armour | null), about }

MapView { regions: { id, name, tier, controller, line }[], roads: { from, to, days }[] }

FightView {
  label ("Three Grey Wolves"), elite, death (a death fight: no fleeing, no auto-battle), round, canAuto,
  fighters: { index, name, side: PLAYER | ENEMY, active, hp, maxHp, qi, maxQi, barrier, barrierMax,
              ap, reactionAp, charging, statuses: { BLEED: 2, ... } }[],   // the player is index 0
  options: { type: SKILL | BASIC | GUARD | FLEE, skill, name, ap, cooldown,
             targets: index[] (empty: needs none), whyNot (null: can be done) }[],
  log: string[]                         // the round-by-round log so far
}

StartingOption { key, title, line, origin, spiritRoots: Element[], constitution: ORDINARY | STRONG | RARE, perk }

CharacterView {
  name, origin, age, lifespan, spiritRoots, rootGrade, constitution, perk,
  realm ("Foundation Establishment · Skin Tempering"),
  qi: RootView, body: RootView,
  stats: { PHYSIQUE, ESSENCE, DIVINE_SENSE, AGILITY, COMPREHENSION, DAO_HEART },
  focus, branches: { id: level }, manuals: { id: volumes },
  injury ("Heavy" | null), injuryUntil, impurities, stones, items: { id: count },
  region, sect, karma,
  inventory: ItemView[], equipped: { weapon?: ItemView, armour?: ItemView },
  sectView: SectView | null
}

SectView {
  id, name, rank, contribution, earned, nextRank, promotion (why not yet | null), here, cave,
  board: MissionView[], active: MissionView[], treasury: { key, name, price, about, locked }[]
}

MissionView { id, title, type: HUNT | GATHER | DELIVER | GUARD, about, reward, deadline (days), progress, whyNot }

RootView {
  id, level, realm, realmName, progress, nextLayerCost, perCycle, daysPerCycle, speed,
  breakthroughReady, breakthroughItem ("foundation_pill@MID" | null), breakthroughChance (% | null),
  branchPoints
}

SceneView { id, day, date, text (the narration once written, else the plain text), narratable, narrated, kind (BIRTH | MEDITATE | BREAKTHROUGH | REST | FOCUS | BRANCH | EXPLORE | TRAVEL | FIGHT | EVENT | CHOICE | SECT | ITEM | NEWS | LEGACY | DEATH), text }

ActionResult { scenes: SceneView[] (oldest first), world: WorldView }
```
