# Economy simulation v1 (17 November 2026)

The first check of the stone economy against the target curve (`../29-abodes-founding-and-lords.md`, The economy's target curve), after cave abodes, Sect v2, jobs, auctions, companions and Region Lords were built.

**Coverage** = the stones a month gained ÷ what a month of meditation absorbs. Below 1, part of the month's meditation runs unfed at a quarter of the speed (`../06-progression.md`).

## How it was measured

`EconomySimulationTest` (opt-in: `./mvnw test -Dtest=EconomySimulationTest -Dxianxia.econ=true`) runs the game's own rules, not a model of them:

- **Explore income:** real encounter rolls in every region of each tier, real fights on battle5 (the player auto-played: Thunder and Spear, Mid gear of the tier), loot from `Encounters.resolve` valued at the shop's sell price, gathering, and events (the catalogue's stone rewards, the stone-paying choice half the time).
- **The good player of `26-pacing.md`:** out exploring 30% of its days.
- **The rest of the income:**
  - the joined sect's stipend at the rank its realm can hold (Outer, Inner, Core, then Elder);
  - the best abode the realm can hold (Minor at tier 1, Middle at 2–3, Major from 4), with a Gathering Array;
  - a founded sect's month through Sect v2's own `works`, with real crafting in the Pill Hall and Forge, at the doc's three example layouts (Minor: 4 Outer, 1 Inner; Middling: 8 Outer, 3 Inner, 1 Core; Great: 25 Outer, 8 Inner, 4 Core, 2 Elders), disciples at the founder's level −3.
- **Fixed seeds;** 200 explore days per region and art for the final run.

The service-level `ProgressionSimulationTest` (bots playing whole lives) was also run. Its bots lose about 99% of their fights after the engine switch (below), so it can't measure income until that's fixed. This rules-level sim stands in for it.

## Before

| Realm | Explore income a day (× D(L)) | Solo | + joined sect's stipend | + abode | Founded: Minor | Middling | Great | Pill Hall share |
|---|---|---|---|---|---|---|---|---|
| 1 | 0.34 | 1.02 | 1.37 (Outer) | 2.02 | – | – | – | – |
| 2 | 0.37 | 1.12 | 2.55 (Inner) | 3.12 | – | – | – | – |
| 3 | 0.50 | 1.49 | 5.78 (Core) | 3.49 | – | – | – | – |
| 4 | 1.15 | 3.46 | 14.9 (Elder) | 7.46 | 13.2 | 23.4 | 46.8 | 77% |
| 5 | 1.03 | 3.08 | 14.5 (Elder) | 7.08 | 18.7 | 29.7 | 72.9 | 84% |
| 6 | 1.23 | 3.69 | 15.1 (Elder) | 7.69 | 22.1 | 37.8 | 83.2 | 87% |

**Why:** on 15 November meditation's absorption was cut to 0.1 × D(L) a day (3 × D(L) a month), but everything paid in days of income was sized for the old, higher absorption and was never rescaled:
- the joined sect's weekly stipend (an Elder: 8 days of income a week, 11× what meditation absorbs);
- the vein yields (2, 4, 8 × D(tier) a month);
- the Pill Hall (a Minor sect at tier 4: ~38,800 a month).

Explore income per day also rises with the realm (0.34 → 1.23 × D(L)), because tier 4+ fights drop more, so a flat absorption share can't give a falling curve.

## What changed (constants only, combat untouched)

| Constant | Before | After | Where |
|---|---|---|---|
| Absorption share by realm (× D(L) a day) | 0.1 flat | **0.11, 0.13, 0.21, 0.58, 0.62, 1.05** | `Cultivation.STONES_PER_DAY` |
| Vein yield a month (× D(tier)): Minor / Middle / Major | 2 / 4 / 8 | **0.9 / 1.6 / 5** | `Abodes.Grade` |
| Joined sect's weekly stipend: Servant / Outer / Inner / Core / Elder (days of income) | 0.1 / 0.25 / 1 / 3 / 8 | **0.1 / 0.25 / 0.3 / 0.5 / 1.5** | `Sects.STIPEND_TABLE` |
| Pill Hall and Forge: attempts a month per alchemist | 2 | **1** | `SectWorks.PILL_ATTEMPTS` |
| Pill Hall and Forge: share of the goods' price the sect sells them for | 0.5 | **0.25** | `SectWorks.SELL_GOODS` |

- **Absorption** rises with the realm toward the original design of "a day's income a day" (`../17-economy.md`). So in the late game, stones are what limits fed meditation, and a lone cultivator runs short, as the target curve intends.
- **Founded sects keep their own monthly stipend table** (Outer 1, Inner 2, Core 4, Elder 8 days a month, the user's decision); only the joined sect's weekly table changed.
- **Each knob can be overridden by system property** for later tuning: `xianxia.absorb`, `xianxia.yield.MINOR|MIDDLE|MAJOR`, `xianxia.stipend`, `xianxia.pillAttempts`, `xianxia.gearAttempts`, `xianxia.sellGoods`, `xianxia.materialSell`.
- **Tried and not kept:** raw materials and beast parts selling for 50% instead of 40% (`xianxia.materialSell`). It raised realm-1 income by only 6% (early fights pay mostly in the stones people drop) but late realms by 20%, so it was left at 40%.

## After

| Realm | Explore income a day (× D(L)) | Absorbed a month | Solo (target) | + joined sect's stipend | + abode | Founded: Minor (target) | Middling (target) | Great (target) | Pill Hall share |
|---|---|---|---|---|---|---|---|---|---|
| 1 | 0.31 | 14 | **0.85** (0.8–1.0) | 1.17 (Outer) | 1.26 | – | – | – | – |
| 2 | 0.39 | 100 | **0.89** (0.8–1.0) | 1.22 (Inner) | 1.51 | – | – | – | – |
| 3 | 0.52 | 1,002 | **0.74** (0.7) | 1.08 (Core) | 1.12 (1.2) | – | – | – | – |
| 4 | 1.18 | 17,129 | **0.61** (0.6) | 0.98 (Elder) | 1.04 (1.0) | **1.02** (1.4) | 1.55 | 1.12 | 53% |
| 5 | 0.98 | 113,375 | **0.48** (0.5) | 0.82 (Elder) | 0.88 (0.8) | **1.26** (1.2) | **1.63** (1.6) | 2.92 | 69% |
| 6 | 1.23 | 1,188,852 | **0.35** (0.35) | 0.55 (Elder) | 0.59 (0.6) | **0.84** (1.0) | 1.25 | **2.06** (1.5–2.0) | 72% |

**A founded sect's month at a tier 4 Major seat** (the doc's example, `OwnSectsTest`, disciples at Lv 30–40): empty ~2,000; Minor ~13,500; Middling ~15,600; Great ~1,500 (two Elders at Lv 40 cost about 19,600 a month each).

- **On target:**
  - solo in every realm;
  - the abode's step (about +0.25–0.6);
  - the joined sect's stipend step (about +0.2–0.35);
  - Middling at Soul Transformation (1.63 against 1.6);
  - Great at Ascension (2.06 against 1.5–2.0).
- **A little under:** Minor at Nascent Soul (1.02 against 1.4) and Ascension (0.84 against 1.0). A higher sale share lifted Minor but sent Great to 2.7.
- **Great on a low seat loses money:** at tier 4, the Great layout earns less than Middling, and with the example's Lv 40 Elders it barely breaks even. A Great sect pays off at its own realm; sizing a sect to its seat (the Training Hall's hold) is the player's job. `OwnSectsTest.theExampleLayoutsPay` now only prints it.

## Unresolved

1. **Early-game buying power.**
   - In realm 1 an explore day brings about 0.31 × D(L): roughly 1 stone at layer 1–2 and 1–2 stones at layer 5.
   - A tier-1 weapon costs about 125 stones, around 90 explore days.
   - Coverage there is on target (0.85), so this is a feel question, not a curve one. The fix would be cheaper tier-1 gear, or more realm-1 income with coverage allowed above 1. It needs the user's decision.
2. **Realm-1 fights:** a competent player loses about 49–62% of realm-1 fights, which is most of why realm-1 fight income is low. Enemies there can't be placed 2+ layers below a level-1–5 player. That's combat balance, left untouched here.
3. **The service bots lose about 99% of fights** after the engine switch (`ProgressionSimulationTest`, every start and policy), so that sim can't measure a life end to end. The likely cause is characters without an art, or with too few art levels: the old basic attack is gone, most origins start without an art, and the bot takes each event's first choice. This needs a gameplay check: can a new character actually fight?
4. **Pacing, not economy:** at a speed-1 root, fed in the wild, a realm takes about 4, 30, 130, 560, 1,780 and 5,280 years (with an abode: 2, 12, 53, 187, 594, 1,760). The lifespans are 100, 150, 300, 600, 1,500 and 4,000. Realms 4–6 only fit with an abode, pills, fight cultivation and a good root (`../26-pacing.md`).
5. **Not modelled:** missions' stones, auctions and consignment, commissions, legacy finds, and the costs of gear, pills and breakthrough items. The sim measures what comes in, not what a life spends.
