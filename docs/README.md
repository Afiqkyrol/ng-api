# Mythrift API

The backend for Mythrift (https://mythrift.cerouno.dev): one Spring Boot app that hosts several games behind a shared sign-in.

## Games

| Code | Game | Package | Docs |
|---|---|---|---|
| `ng` | Novel Game: isekai RPG (game mode) and AI story chat (story mode) | `com.cerouno.mythrift.games.ng` | [`games/ng/`](games/ng/00-overview.md), API: [`games/ng/api.md`](games/ng/api.md) |
| `xianxia` | Xianxia cultivation game (battle engine and simulation; worlds, lives and cultivation through the API) | `com.cerouno.mythrift.games.xianxia` | [`games/xianxia/`](games/xianxia/00-overview.md), API: [`games/xianxia/api.md`](games/xianxia/api.md) |

## Code layout

```
src/main/java/com/cerouno/mythrift/
  MythriftApplication.java
  core/                    shared by every game
    controller/            AuthController (/auth)
    security/              token filter, JWT, owner account
    entity/ dto/ mapper/ repository/ service/
                           users, roles, general status, auth, email
    exception/             BusinessException, GlobalExceptionHandler
    utility/               ResponseBuilder, date and phone helpers
    constant/              AppConstants
  games/
    ng/                    Novel Game
      controller/          /games /turns /state /catalog /chat /story
      entity/ dto/ mapper/ repository/ service/
      engine/              rules, prompts, Gemini and AI usage tracking
    xianxia/               Xianxia cultivation game
      controller/          /xianxia/worlds
      entity/ dto/ mapper/ repository/ service/
      battle/              the battle engine and simulation
      world/               the world engine: life (cultivation, breakthroughs), narrate (plain text)
```

Rules: a game may use `core`; `core` never imports from a game; games never import from each other. See
[`guidelines/file_naming_guidelines.md`](guidelines/file_naming_guidelines.md).

## Adding a game

1. Pick a short code (e.g. `xy`) and create `com.cerouno.mythrift.games.xy` with the layer folders it needs.
2. Give its controllers their own URL prefix (e.g. `@RequestMapping("/xy/...")`) so they can't clash with ng's.
   ng's URLs have no prefix because the UI already uses them.
3. Name its tables with a game prefix (e.g. `dt_xy_...`) and add them as the next `V{n}__xy_....sql` migration.
4. Put its config under `app.xy.*`.
5. Add `docs/games/xy/` with an overview and `api.md`, and a row to the table above.
6. If it needs something ng already has (e.g. the Gemini client), move that into `core` first rather than importing it from ng.

## Guidelines

| File | Covers |
|---|---|
| [`entity_guidelines.md`](guidelines/entity_guidelines.md) | Entities, standard fields |
| [`dto_mapper_guidelines.md`](guidelines/dto_mapper_guidelines.md) | DTO mappers and timezones |
| [`controller_guidelines.md`](guidelines/controller_guidelines.md) | Request and response handling |
| [`repository_guidelines.md`](guidelines/repository_guidelines.md) | Repository queries |
| [`service_guidelines.md`](guidelines/service_guidelines.md) | Service interfaces |
| [`file_naming_guidelines.md`](guidelines/file_naming_guidelines.md) | Names and locations, modules |

Deployment: [`../deploy/README.md`](../deploy/README.md).
