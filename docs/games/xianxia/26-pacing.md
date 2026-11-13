# Pacing: Draft v0.1

How fast a life moves, in game years and in real play time, and what holds progress back. It fixes a problem the prototype showed: meditating in the wild reached Lv 50 in about 3 game years, so lifespans of centuries never mattered. Progression is in `06-progression.md`, the time system in `07-death-and-reincarnation.md`, the economy in `17-economy.md`. All numbers are placeholders until a progression simulation checks them.

## The problem

- A layer costs 100 × 1.2^(L−1) and meditation gives 25 × 1.15^(L−1) per day (`06-progression.md`), so a layer takes 4 days at Lv 1 and 49 days at Lv 60. One root to Lv 60 is about **1,260 days: 3.5 years**.
- Lifespans run from 120 years (realm 1) to 5,000 (realm 6). Nobody would ever die of old age, and "time takes everything" (`20-setting-and-tone.md`) would mean nothing.
- Everything else (pills, stones, fight rewards, prices) is measured in "days of meditation" and is balanced against those layer costs. Changing the costs would break all of it.

## The fix: cultivation cycles

**What used to be "a day of meditation" becomes a cultivation cycle.** The cultivation math doesn't change: a cycle gives 25 × 1.15^(L−1), a layer costs the same number of cycles as before, and pills, stones and fights still give cycles. What changes is how long a cycle takes on the calendar:

| Realm of the root being cultivated | Calendar days per cycle | Wild meditation, whole realm |
|---|---|---|
| 1. Qi Condensation / Skin Tempering | 20 | 2.7 years |
| 2. Foundation Establishment / Bone Forging | 90 | 22 years |
| 3. Core Formation / Marrow Washing | 250 | 92 years |
| 4. Nascent Soul / Dharma Body | 700 | 400 years |
| 5. Soul Transformation / Saint Body | 1,400 | 1,200 years |
| 6. Ascension / Immortal Body | 2,700 | 3,600 years |

- **The breakthrough layer** (11, 21 …) is gathered at the peak of the old realm, at the old realm's calendar rate, so wild realm 1 in the engine is about 73 cycles (4 years) and realm 2 a little shorter than the table. The progression simulation will retune the table.
- **In the world:** the deeper the realm, the more Qi one circulation through the meridians has to move. A Foundation cultivator's single cycle takes a season; a Nascent Soul's takes two years. This is why old monsters go into seclusion for centuries.
- **Wherever a doc says "a day of meditation" or "days of meditation"** (`06`, `09`, `10`, `17`, `22`, `23`, `24`), read **cycles**. Prices, D(L) and rewards are unchanged; D(L) is "what a cycle is worth".

### What speeds up the calendar

The cycle's length is fixed; what changes is how many cycles a day of seclusion gives, or whether time passes at all.

| Source | Effect on calendar time |
|---|---|
| **Place** | A sect cave ×1.5, a spirit vein ×2–3: more cycles per calendar day (`06-progression.md`) |
| **Absorbing stones** | ×2 while they last, as before |
| **Pills** | Their cycles arrive **at once, with no calendar time**. At realm 5 a 12-cycle pill saves 46 years. Tolerance still halves repeats on the same layer |
| **Fights, treasures, inheritances** | Their cycles arrive at once, as pills do |
| **Travel, events, injuries, crafting, work** | Calendar days, as written. At high realms they cost almost nothing next to seclusion; at low realms they matter |

So pills and treasures become what they are in the genre: precious because they buy time, the one thing a cultivator can't make.

## Lifespans (revised)

Tighter than before, so the cycle table puts real pressure on them. They replace the table in `06-progression.md`.

| Realm (the higher of your two) | Lifespan |
|---|---|
| Mortal | 80 years |
| 1 | 100 |
| 2 | 150 |
| 3 | 300 |
| 4 | 600 |
| 5 | 1,500 |
| 6 | 4,000 |

## The progression simulation (milestone 3)

`ProgressionSimulationTest` plays whole lives through the real service on a scratch database and writes `target/xianxia-sim/progression.md`:

```
./mvnw test -Dtest=ProgressionSimulationTest -Dxianxia.sim=true -Dxianxia.sim.lives=5
```

Three bots, each from the 3 first-life starts, play to realm 3 (realm 4 needs tribulations). Every bot answers events with their first choice, auto-battles normal fights (elites by hand), heals, spends branch points on its manuals, sells loot and breaks through when ready:
- **MEDITATE** (the hermit): only meditates; breaks through with whatever it has.
- **EXPLORE**: 10 days out per layer meditated; buys and takes pills, and travels to the market for its breakthrough item.
- **EXPLORE_HEAVY** (the good player): out exploring 30% of its days, as below.

**Run of 15 November 2026** (5 lives each, after the two changes below; medians in years from 16):

| Bot | Start | Realm 2 | Realm 3 | Breakthroughs per success | Chance shown | With an item | Fights / year | Stones / year (realm 1 / 2) |
|---|---|---|---|---|---|---|---|---|
| Hermit | Sect's way (Qi) | 2.6 | 35.4 | 5.3 | 44% | 0% | 0 | 0 / 0 |
| Hermit | Hard road (Body) | 3.4 | 28.6 | 1.7 | 53% | 0% | 0 | 62 / 0 |
| Hermit | Hunter's eye (Body) | 5.6 | 33.4 | 2.1 | 52% | 0% | 0 | 10 / 0 |
| Explorer | Sect's way | 3.5 | 39.2 | 3.3 | 45% | 15% | 0.4 | 11 / 9 |
| Explorer | Hard road | 2.7 | 27.1 | 2.7 | 65% | 33% | 0.4 | 83 / 9 |
| Explorer | Hunter's eye | 3.8 | 42.9 | 2.3 | 56% | 13% | 0.5 | 18 / 5 |
| Good player | Sect's way | 1.7 | 15.0 | 1.9 | 61% | 100% | 10 | 141 / 132 |
| Good player | Hard road | 0.7 | 6.4 | 1.2 | 78% | 100% | 17 | 453 / 208 |
| Good player | Hunter's eye | 1.4 | 10.8 | 1.8 | 55% | 100% | 10 | 164 / 173 |

Against the targets above (realm 2 at 1–4 years, realm 3 at 12 years for the good player and 24 for the hermit):
- **The good player is on target** (Qi 15 years, Body 6–11: Body starts lose fewer fights). Fights (0.5 cycles each, 10–17 a year) and pills carry it; it always has its breakthrough item, at 55–78%.
- **The hermit is 20–50% slow to realm 3** (28–35 years against 24): without an item it breaks through at 44–53%, and a failure costs 30% of the layer, a Heavy injury and sometimes a layer. Left as it is: playing well is meant to be the way up.
- **The explorer that only takes 10 days per layer** is barely better than the hermit: a realm 2 layer is 1.5 years of meditation, so it fights about once every two years, can't afford its realm 2 item and rarely has its realm 1 one.
- **Income:** a good player earns about 140–450 stones a year in realm 1 and 130–210 in realm 2. A Foundation Pill (Mid, 83) is a few months of that; a Golden Core Pill (Mid, 513) about 3 years. Only Riverbend's guild sells the realm 1 items and only Cloudrest the realm 2 ones, so breakthroughs pull the player across the map.
- **Bad luck can end a life in realm 2:** 1 good-player life of 15 failed 7 breakthroughs in a row (each 45% to fail) and died of old age at 134 still in realm 2.

**Re-run after the seed fix of milestone 8** (4 lives each): the good player reaches realm 3 in 8–14 years, the hermit in 29–50, the explorer in 22–47; the same picture.

**Changes the simulation made:**
- **The heart demon's Dao Heart loss** now comes only when the breakthrough fails too (`06-progression.md`). Before, a Qi-focused hermit lost Dao Heart on most attempts, which made each next check harder; Qi hermits needed about 6.5 tries per success.
- **Pills below your realm** give half as much per tier below (`09-items-and-equipment.md`). A tier 1 pill's cycles at realm 2 were worth 6 times their price, and Body starts reached realm 3 in under 5 years on them.

## Three players, one root, starting at 16

The ages each reaches a realm, with the cycle table and the lifespans above:

| Player | Speed | Realm 2 | 3 | 4 | 5 | 6 | Lv 60 | How the life ends |
|---|---|---|---|---|---|---|---|---|
| **Wild meditator** (no resources; 70% of days meditating, the rest travel, injuries and events) | ×0.7 | 20 | 51 | 183 | — | — | — | Dies of old age in realm 4 (needs to reach 750; realm 4's lifespan is 600) |
| **Hermit** (only meditates, never leaves) | ×1 | 19 | 40 | 133 | 530 | — | — | Dies in realm 5, never reaching 6 (needs to reach 1,743; realm 5's lifespan is 1,500) |
| **Good player** (spirit veins, stones, pills, fights; 70% meditating) | ×2.1 | 17 | 28 | 72 | 261 | 838 | 2,542 | Reaches Lv 60 with about 1,450 years to spare, if no death fight ends it first |

- **Playing well is the way up.** Meditating alone stalls in realm 4–5. Reaching the top needs the resources only exploring, fighting, sects and trade give.
- **Dual roots** (both to about 56, `06-progression.md`) take about the same total cycles as one root to 60, so the same targets hold.
- **Most lives still end early**, by death fights (`07-death-and-reincarnation.md`). Old age is the pressure that keeps a careful player from hiding forever.

## Real play time

Meditation, travel and seclusion are one tap each, so calendar years don't cost real time. Real time comes from the actions that need decisions: fights, events, the Prepare and breakthrough screens.

| Action | Real time (target) |
|---|---|
| Normal fight, manual | 1–2 minutes |
| Normal fight, auto (`25-player-choices.md`) | 15–20 seconds |
| Elite fight | 3–4 minutes |
| Boss fight | 6–10 minutes |
| Event (narrated) | 30–60 seconds |
| Meditate, travel, shop | A few seconds |

| Milestone | Real play time (target) | What fills it |
|---|---|---|
| **Realm 1** | 45–60 minutes | The first hour (tutorial, first fight, first breakthrough); about 15 fights, 8–10 events, maybe one tier 1 boss |
| **Realm 2** | +2 hours | Two tier 1–2 regions, a sect or a chain, the first named rival |
| **Realm 3** | +3–4 hours | Tier 2–3 regions, the Sunken Palace's first opening, a sect rank |
| **A typical life** (ends in realm 3–4) | 5–10 hours | — |
| **A great life** (realm 6) | 25–40 hours | — |
| **The whole game** (several lives, Ascension) | 80–150 hours | — |

## What holds progress back

Calendar time is the soft gate. These are the hard ones, each tied to play:

| Gate | Holds back | Opened by |
|---|---|---|
| **Breakthrough item** (`24-item-catalog.md`) | Every major breakthrough | Stones (20 × D(tier)), sect contribution, crafting, loot |
| **Manual volumes** (`11-sects-and-factions.md`) | A branch's next realm, so power stalls even if the root climbs | Sects, shops (volume 1 only), ruins, inheritances, manual pages |
| **Region tier** | Fights below your tier give almost nothing (`06-progression.md`, Fighting); so do their drops | Travelling to harder regions |
| **Breakthrough chance and impurities** (`06-progression.md`) | Rushing with pills | Purifying, better items and places, a protector |
| **Pill tolerance** | Buying a realm | — (it resets each layer) |
| **Tribulations** (realm 4+) | Realms 4–6 | Preparation: gear, formations, companions |

### Outgrowing a region

- A region should hold a player for about **one realm** of its tier. Tier 1 has 4 regions and about 10 events each (`23-tier1-content.md`), so a player sees 2–3 of them in realm 1 and has reasons to come back in a later life.
- **Push outward:** once your layer is 5+ above a region's tier range, its fights give a quarter of the cycles and its drops are worth a quarter. The UI marks the region "beneath you".
- **Pull back:** chains, sects and NPCs you know keep low regions relevant (a debt to repay, a grudge to settle), without fights being worth farming.

## A world that moves while you sit

A life now spans centuries, so the world has to change during it, not only between lives:

- **The world ticks once per calendar year:** NPCs age, break through or die off-screen (`15-npcs.md`); sects roll for growth and wars (`21-ai-discovery.md`, Generated sects over time); beast tides and secret realm schedules advance.
- **Long seclusion ends with a summary:** coming out after 80 years shows what changed: *"Your master died in the Year 3,104. The Green Reed Sect is now ruled by Su Qing, the girl you once saved from the river."* It's one narrated scene built from the year ticks' results.
- **Mortals you knew die** of old age within your first realms. The narrator gets these deaths (`20-setting-and-tone.md`, Time takes everything).
- **Between lives** stays 16 years (`07-death-and-reincarnation.md`), so a new life arrives soon after the old one's death, and the people who knew you may still be alive.

## Fixes this needs elsewhere

- `06-progression.md`: the meditation baseline counts cycles; the lifespan table is replaced by the one above; the "3–4 years to Lv 60" line now reads cycles.
- `07-death-and-reincarnation.md`: the time system adds calendar days per cycle and the yearly world tick.
- `17-economy.md`: D(L) is the worth of a cycle (no change to the numbers).
- The prototype (`cultivation-path.html`): meditation advances the calendar by the realm's days per cycle.

## Decided

- **The world ticks yearly while you're active, and per 10 years during long seclusion** (over 10 years): one batched roll per NPC and sect covers the decade. A 2,500-year life is then at most a few hundred ticks.
- **45–60 minutes for realm 1 stays**, provided the first hour (tutorial, first fight, first breakthrough) is written to hook the player early.
- **A progression simulation** that plays the three sample players is added to the build plan (`19-build-plan.md`), next to the battle simulation.
