# Economy simulation v2: a maxed sect profits (17 November 2026)

Follows `economy-v1.md`. The user's rule: maxing a sect must pay at any tier, and only buildings that would plausibly earn money earn it. Opt-in sim: `./mvnw test -Dtest=EconomySimulationTest -Dxianxia.econ=true` (120 explore days per region here).

## What changed

| Building | Change |
|---|---|
| Spirit Fields, Mine | ×1 / ×1.25 / ×1.5 output a worker at Lv 1 / 2 / 3 |
| Pill Hall, Forge | +10 / +20 to the quality roll at Lv 2 / 3 (`xianxia.hallQ`, 10 a level) |
| Arena | Yearly contest fees and spectators: 5 × D(10 × tier) a Core entrant × grade weight (Middling 1.5, Great 2) (`xianxia.arenaD`) |
| Martial Hall | Monthly tuition: 0.25 × D(10 × tier) a level, by staffing (`xianxia.tuitionD`) |
| Hall goods' sale share | 25% → **18%** (`xianxia.sellGoods`): offsets the quality bonus, which alone took a maxed sect to +50–55% |

Unchanged: the Vein Array, missions, stipends; the Protective Array, Training Hall, Scripture Pavilion, Meditation Chambers and Sect Vault earn nothing.

## Tuning runs (maxed Great sect, profit over stipends, tiers 4 / 5 / 6)

| Setting | Maxed | Minor r5 | Middling r5 |
|---|---|---|---|
| Fields/Mine levels only (no quality, no fees) | +21% / +21% / +25% | 1.22 | 1.82 |
| + quality +10/level | +50% / +51% / +55% | 1.22 | 2.02 |
| + fees (Arena 20, tuition 1) instead | +52% / +52% / +55% | 1.22 | 1.82 |
| quality 10, goods 18%, Arena 5, tuition 0.25 (**chosen**) | +33% / +28% / +28% | 1.05 | 1.68 |
| quality 10, goods 21%, Arena 5, tuition 0.25 | +43% / +41% / +43% | 1.13 | 1.82 |

## Final run

## Coverage by realm

| Realm | Layer | D(L) | Absorbed a month | Solo (explore only) | + joined sect's stipend (rank) | + abode (best vein, Gathering Array) | Founded: Minor | Middling | Great | Pill Hall share (Minor) | Years in realm: wild / abode |
|---|---|---|---|---|---|---|---|---|---|---|---|
| 1 | 5 | 4 | 14 | 1.02 | 1.35 (OUTER) | 1.43 | – | – | – | – | 4.4 / 2.2 |
| 2 | 15 | 26 | 100 | 0.86 | 1.19 (INNER) | 1.47 | – | – | – | – | 29.8 / 11.9 |
| 3 | 25 | 159 | 1,002 | 0.70 | 1.04 (CORE) | 1.08 | – | – | – | – | 131.3 / 52.5 |
| 4 | 35 | 984 | 17,129 | 0.60 | 0.97 (ELDER) | 1.03 | 0.92 (5,568) | 1.55 (16,280) | 2.35 (30,021) | 44% | 562.2 / 187.4 |
| 5 | 45 | 6,095 | 113,375 | 0.50 | 0.84 (ELDER) | 0.90 | 1.12 (70,244) | 1.74 (141,097) | 3.37 (325,249) | 62% | 1781.1 / 593.7 |
| 6 | 55 | 37,741 | 1,188,852 | 0.35 | 0.55 (ELDER) | 0.59 | 0.72 (442,140) | 1.18 (986,370) | 2.22 (2,230,594) | 65% | 5280.1 / 1760.0 |

## A fully maxed Great sect at a seat of its own realm

| Tier | Seat | Income a month | Stipends a month | Profit a month | Profit over stipends |
|---|---|---|---|---|---|
| 4 | sunken_palace_lake | 140,066 | 105,439 | 34,628 | +33% |
| 5 | ancient_battlefield | 834,492 | 652,849 | 181,643 | +28% |
| 6 | heavens_rift | 5,183,946 | 4,042,271 | 1,141,675 | +28% |

Targets (29-abodes-founding-and-lords.md): solo 0.8–1.0 early, 0.7 Core Formation, 0.6 Nascent Soul, 0.5 Soul Transformation, 0.35 Ascension; with an abode about +0.4; Minor sect 1.0–1.4; Middling 1.6; Great 1.5–2.0.

## Unresolved

- **Minor sect** coverage at realm 5 is 1.12 in this run (1.05 in the 40-day runs), a little under its 1.2–1.4 target: the lower goods share hits the Minor sect's Lv 1 Pill Hall, which gets no quality bonus. Raising the share to 21% fixes Minor but puts the maxed sect over 40%.
- The economy sim's own Great layout (25 Outer, 8 Inner, 4 Core, 2 Elders) runs 2.2–3.4 coverage, above its 1.5–2.0 target (it was 1.1–2.9 before).
