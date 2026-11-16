# Saves, Data and API: Draft v0.1

> **Engine switch (17 November 2026):** worlds carry a format version (`dt_xx_world.content_ver`); 1.0 is the switch. Older worlds are listed as OUTDATED, refused with HTTP 410 and can only be deleted (`30-engine-switch.md`, The reset). Open fights are a battle5 `LiveFight` setup plus the player's moves, replayed per request.

How a world is saved, the tables, the code layout and the API outline. It follows the repo's rules (`../../README.md`, Adding a game): package `games.xianxia`, URLs under `/xianxia/...`, tables `dt_xx_...`, MySQL with Flyway migrations, the usual audit columns (`created_by`, `created_at`, `maintain_by`, `maintain_at`).

## Saves

- **One save is one world.** Its lives are its history: a world holds the current life and every past one.
- **Autosave after every action.** Each action (`00-overview.md`, The core loop) runs in one transaction: it either happens completely or not at all.
- **No undo, no reloading.** Death and reincarnation are the game (`07-death-and-reincarnation.md`), so there are no save slots to go back to.
- **Up to 3 worlds per user.** Deleting a world deletes everything in it.

## What's stored how

| Data | Stored as | Why |
|---|---|---|
| Worlds, lives | Rows | Listed and queried |
| The current character (stats, branches, items, injuries, flags of this life) | One JSON column on the life | Read and written whole on every action; many small tables would cost joins for nothing |
| Named NPCs | Rows, with a JSON column for their build | Queried by region, faction and role when filling event roles |
| NPC facts about the player | Rows | Queried by events (`conditions`) |
| World state (region controllers, schedules, world flags, legacy sites) | One JSON column on the world | Read whole on every action |
| Fights in progress | A row with the seed and the list of actions taken | Restored by replay (below) |
| Event and scene log | Rows | The history the player reads; recent scenes for the narrator |
| AI usage | Rows | Cost tracking, like ng's `dt_ai_usage` (games don't share tables) |

## Tables

```sql
CREATE TABLE dt_xx_world (
    id            BIGINT      NOT NULL AUTO_INCREMENT,
    user_id       BIGINT      NOT NULL,
    name          VARCHAR(100) NOT NULL,
    seed          BIGINT      NOT NULL,
    day           INT         NOT NULL,          -- days since the world began
    state_json    JSON        NOT NULL,          -- region controllers, schedules, world flags, legacy sites
    content_ver   VARCHAR(20) NOT NULL,          -- version of the JSON content (skills, events) it was made with
    -- audit columns
    PRIMARY KEY (id)
);

CREATE TABLE dt_xx_life (
    id            BIGINT      NOT NULL AUTO_INCREMENT,
    world_id      BIGINT      NOT NULL,
    number        INT         NOT NULL,          -- 1st life, 2nd life...
    status        VARCHAR(20) NOT NULL,          -- CHOOSING, ALIVE, DEAD, ASCENDED
    born_day      INT         NOT NULL,
    died_day      INT         NULL,
    cause         VARCHAR(50) NULL,              -- death fight, old age, ascension
    character_json JSON       NOT NULL,          -- the character sheet
    merit         INT         NOT NULL,          -- past-life merit (07)
    -- audit columns
    PRIMARY KEY (id)
);

CREATE TABLE dt_xx_npc (
    id            BIGINT      NOT NULL AUTO_INCREMENT,
    world_id      BIGINT      NOT NULL,
    name          VARCHAR(60) NOT NULL,
    role          VARCHAR(30) NOT NULL,
    faction       VARCHAR(50) NULL,
    region        VARCHAR(50) NOT NULL,
    qi_level      INT         NOT NULL,
    body_level    INT         NOT NULL,
    affinity      INT         NOT NULL,          -- toward the player, -100..100
    is_rival      BOOLEAN     NOT NULL,
    alive         BOOLEAN     NOT NULL,
    build_json    JSON        NOT NULL,          -- roots, branches, focus, gear, traits, goal, age
    last_seen_day INT         NULL,
    -- audit columns
    PRIMARY KEY (id)
);

CREATE TABLE dt_xx_npc_fact (
    id            BIGINT      NOT NULL AUTO_INCREMENT,
    npc_id        BIGINT      NOT NULL,
    life_id       BIGINT      NOT NULL,          -- which life the fact is about
    fact          VARCHAR(30) NOT NULL,          -- met, owes_you, grudge... (13)
    day           INT         NOT NULL,
    -- audit columns
    PRIMARY KEY (id)
);

CREATE TABLE dt_xx_fight (
    id            BIGINT      NOT NULL AUTO_INCREMENT,
    life_id       BIGINT      NOT NULL,
    seed          BIGINT      NOT NULL,
    setup_json    JSON        NOT NULL,          -- both sides' profiles at the start, death fight or not
    actions_json  JSON        NOT NULL,          -- the player's actions so far, in order
    status        VARCHAR(20) NOT NULL,          -- ACTIVE, WON, LOST, FLED
    -- audit columns
    PRIMARY KEY (id)
);

CREATE TABLE dt_xx_scene (
    id            BIGINT      NOT NULL AUTO_INCREMENT,
    life_id       BIGINT      NOT NULL,
    day           INT         NOT NULL,
    kind          VARCHAR(20) NOT NULL,          -- action, event, fight, breakthrough, death...
    result_json   JSON        NOT NULL,          -- the engine result
    text          TEXT        NOT NULL,          -- the narration, or the plain text
    narrated      BOOLEAN     NOT NULL,
    -- audit columns
    PRIMARY KEY (id)
);

CREATE TABLE dt_xx_ai_usage (
    -- the same columns as dt_ai_usage, with world_id and scene_id (both ON DELETE SET NULL, so costs
    -- outlive a deleted world) instead of game_id, and duration_ms
);
-- Built in V36__xx_narration.sql, which also adds dt_xx_scene.narration (the narrator's text, beside the plain text).
```

Foreign keys, indexes (`npc` by world and region, `scene` by life and day) and the audit columns follow the existing migrations (`src/main/resources/db/migration/`).

## Fights by replay

- The battle engine (`games/xianxia/battle5/`, since the engine switch; the old `battle/` is gone) is deterministic for a seed. A fight in progress is stored as **its seed, its setup and the player's actions so far**.
- To continue a fight, the engine rebuilds it from the setup and replays the actions; enemy turns come out the same. This needs no serialising of the engine's internals and keeps rows small.
- A finished fight's log goes to `dt_xx_scene`; the fight row can then be dropped.
- **Why:** the engine plays a fight in one loop (`Battle.run()`), but through the API each click is its own request, and the server keeps nothing in memory between them. The fight only ever stops at the player's own choices (their actions and End turn), never on its own: enemy turns run straight through to the player's next decision.
- **Where it's kept:** the open fight (seed, setup, moves) is a field of the world's `state_json`, since a world has at most one fight open; it's cleared when the fight ends, and the log goes to the `FIGHT` scene's `result_json`. No separate fight table.
- **Built (milestone 1):** `Battle.play()` with a `ReplayController` on the player's fighter. The controller hands out the recorded `Move`s (`SKILL`, `BASIC`, `GUARD`, `FLEE`, `END`, `PLAN` for the reaction plan, `AUTO` for an auto-battled turn); when they run out, `play()` returns `Progress` waiting for the player, with the battle holding the current state (HP, AP, statuses) and `whyNot` judging the next move before it's recorded. Targets are stored as indexes into the fighter list. `ReplayTest` checks that replaying one move at a time gives exactly the fight the moves came from.

## Content files

Game content stays in JSON under `src/main/resources/games/xianxia/`, as the battle content already does (`skills.json`, `branches.json`, `rewards.json`):
- `events/` (`13-events-and-narrator.md`);
- `regions.json`, `factions.json` (`12-world-map.md`);
- `items.json`, `recipes.json` (`09-items-and-equipment.md`, `10-crafting.md`);
- `origins.json`, `constitutions.json` (`08-origins-and-roots.md`);
- `secret-realms.json` (`14-secret-realms.md`);
- `names.json`, `traits.json` (`15-npcs.md`).

A world records the `content_ver` it was made with; content changes must keep old ids working.

## Code layout

```
games/xianxia/
  battle5/       the fight engine (LiveFight, MultiKit, kits, Planner, Sim5)
  common/        Rng, Realms, Element, Json
  grid/          the grid prototype, with grid/legacy/ (the old content and model it reads)
  world/         the world engine
    time/        days, monthly NPC ticks, schedules
    explore/     encounter rolls, gathering, discoveries
    event/       event loading, condition checks, choices, outcomes
    npc/         generation, growth, rivals, facts
    life/        progression, breakthroughs, injuries, death, reincarnation
    craft/       recipes, quality rolls
    narrate/     narrator prompts, plain-text fallback, AI usage
  controller/ entity/ dto/ mapper/ repository/ service/
```

The world engine calls the battle engine; the battle engine never calls the world engine.

## API outline

The built endpoints and their shapes are in `api.md` (milestone 2 uses `/xianxia/worlds/list|create|get|delete|startLife|act|scenes` with the project's `RequestDto` bodies). The outline below is the plan for later milestones.

| Method and path | Does |
|---|---|
| `GET /xianxia/worlds` | The user's worlds |
| `POST /xianxia/worlds` | Make a world; returns the first life's 3 starting options |
| `GET /xianxia/worlds/{id}` | The world and its current life's state |
| `DELETE /xianxia/worlds/{id}` | Delete a world |
| `POST /xianxia/worlds/{id}/lives` | Pick a starting option (first life, or after reincarnation) |
| `POST /xianxia/worlds/{id}/actions` | Take an action (`{ "type": "MEDITATE", "days": 10 }`); returns the scenes and changes |
| `POST /xianxia/worlds/{id}/choices` | Answer the open event (`{ "choiceId": "dive" }`) |
| `GET /xianxia/worlds/{id}/fight` | The fight in progress |
| `POST /xianxia/worlds/{id}/fight/turns` | The player's actions for this turn; returns the round's log |
| `GET /xianxia/worlds/{id}/scenes` | The scene history, paged |
| `GET /xianxia/catalog` | Skills, branches, items and origins for the UI |

- While an event or a fight is open, other actions are refused until it's answered.
- Responses use the shared response format (`core/utility/ResponseBuilder`).

## Open questions

- Content migrations: what happens to a world when an event or item it uses is removed.
- Whether to keep finished fights' full logs, or only a summary.
- Rate limits and cost caps per user for narrated scenes.
