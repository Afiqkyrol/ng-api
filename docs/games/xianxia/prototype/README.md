# Prototype: grid combat

A rework of the fight onto a board, kept apart from the live game while it is designed and tried out. The live game's fights follow `../05-combat.md` and `../branches/`; none of these files change them.

| File | What it holds |
|---|---|
| `grid-combat.md` | The rules: the board, moving, sight, ranges and missing, pushes, surfaces and their chains, turns and costs (AP and cooldown, no Qi), the UI, statuses, enemies, the build order and what was decided |
| `water.md` | Water, Lv 1–60 (reworked level by level) |
| `spear.md` | Spear, Lv 1–60 |
| `lightning.md` | Lightning, Lv 1–60 |
| `wind.md` | Wind, realm 1 first draft (not reworked yet) |

**Built so far:** realm 1 (Lv 1–10) of Water, Spear and Lightning, in `src/main/java/com/cerouno/mythrift/games/xianxia/grid/`, with test enemies and a rule-based AI. Play it in the grid simulator at `/xianxia/grid` (ng-ui); fights live in the API's memory. The headless simulator: `./mvnw test -Dtest=GridSimulationTest -Dxianxia.gridsim=true` (report in `target/grid-sim/`).
