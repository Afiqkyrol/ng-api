# Xianxia API

The contract between the xianxia game and its UI. Every request needs the login token (`Authorization: Bearer ...`), and each user sees only their own worlds. Requests are wrapped as `{"body": {...}}` and responses use the shared format `{"message": ..., "data": ..., "detailMessage": ...}` (`docs/guidelines/controller_guidelines.md`). A refused action answers **400** with the reason in `detailMessage`; another user's world answers **404**.

Built so far: **milestone 2**, a life that cultivates (`19-build-plan.md`). Plain text only; no fights, events or items yet.

## Endpoints

| Method and path | Body or params | Returns |
|---|---|---|
| `GET /xianxia/worlds/list` | — | `WorldSummary[]` |
| `POST /xianxia/worlds/create` | `{ "name": "..." }` | `WorldView` (status `CHOOSING`, with `options`) |
| `GET /xianxia/worlds/get` | `?worldId=` | `WorldView` |
| `POST /xianxia/worlds/delete` | `{ "worldId": 1 }` | `null` |
| `POST /xianxia/worlds/startLife` | `{ "worldId": 1, "optionKey": "sect_way", "name": "Su Qing" }` | `WorldView` (status `ALIVE`) |
| `POST /xianxia/worlds/act` | An action (below) | `ActionResult` |
| `GET /xianxia/worlds/scenes` | `?worldId=&page=0` | `SceneView[]`, newest first, 20 per page |

- At most **3 worlds** per user.
- A world's first life is offered the 3 designed starts (`hard_road`, `sect_way`, `hunters_eye`) and one `random` option (`28-first-hour.md`). After a death, 3 rolled options (`option_1`…`option_3`), and starting one moves the world 16 years on (`07-death-and-reincarnation.md`).

## Actions

`POST /xianxia/worlds/act` with `{ "worldId": 1, "type": "...", ... }`:

| `type` | Fields | Does |
|---|---|---|
| `MEDITATE` | `root`: `QI` or `BODY`; `until`: `LAYER` (default), `BREAKTHROUGH` or `CYCLES`; `cycles` (1–10,000, with `CYCLES`) | Meditates in the wild. Stops after one layer, at a realm's peak with the breakthrough's cultivation gathered, after the cycles, or at death of old age. Calendar time per cycle grows with the realm (`26-pacing.md`) |
| `BREAKTHROUGH` | `root` | A major breakthrough, when `breakthroughReady`. Uses the best breakthrough item carried, or none at −25%. Takes 1 day. Realm 4+ needs a tribulation and is refused for now |
| `REST` | `days` (1–3,600) | Passes time; heals injuries whose time is up |
| `SET_FOCUS` | `focus`: `{ "ESSENCE": 3, "DIVINE_SENSE": 1 }` (weights 1–10; not `DAO_HEART`) | How free stat points are spent (`25-player-choices.md`) |
| `SPEND_BRANCH_POINTS` | `branch` (e.g. `sword`), `points` | Raises a branch. Needs its manual; capped by the root's level, 10 per manual volume, and Lv 30 for an element branch without its spirit root |

## Shapes

```text
WorldSummary { id, name, day, date, lifeNumber, status, realm }

WorldView {
  id, name, day, date ("Year 3,016 of the Decline, day 14"),
  status: CHOOSING | ALIVE, lifeNumber,
  options: StartingOption[]            // while CHOOSING
  character: CharacterView | null,     // while ALIVE
  recentScenes: SceneView[]            // newest first, up to 5
}

StartingOption { key, title, line, origin, spiritRoots: Element[], constitution: ORDINARY | STRONG | RARE, perk }

CharacterView {
  name, origin, age, lifespan, spiritRoots, rootGrade, constitution, perk,
  realm ("Foundation Establishment · Skin Tempering"),
  qi: RootView, body: RootView,
  stats: { PHYSIQUE, ESSENCE, DIVINE_SENSE, AGILITY, COMPREHENSION, DAO_HEART },
  focus, branches: { id: level }, manuals: { id: volumes },
  injury ("Heavy" | null), injuryUntil, impurities, stones, items: { id: count },
  region, sect, karma
}

RootView {
  id, level, realm, realmName, progress, nextLayerCost, perCycle, daysPerCycle, speed,
  breakthroughReady, breakthroughItem ("foundation_pill@MID" | null), breakthroughChance (% | null),
  branchPoints
}

SceneView { id, day, date, kind (BIRTH | MEDITATE | BREAKTHROUGH | REST | FOCUS | BRANCH | DEATH), text }

ActionResult { scenes: SceneView[] (oldest first), world: WorldView }
```
