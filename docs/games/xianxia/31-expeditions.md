# Expeditions: exploring as a trip out and back (v0.1, 17 November 2026)

**Why.** Exploring was a slot machine: press "explore N days", each day rolls the region's encounter table, and you get one line ("explored 10 days, gathered 3 herbs") or an interrupt. Nothing to decide before setting out, nothing to weigh while out, no sense of a place, no goal; quiet days were invisible (user, 17 November 2026: "right now its too boring").

**What.** Three changes that reuse the encounter roller, the event system and the fight flow:

1. **A focus**: before setting out, choose what to look for. It tilts what the days bring.
2. **An expedition you can push**: you go out two days at a time. The deeper, the better the finds and the worse what finds you. You choose when to turn back; what you gather is only yours once you're home.
3. **Small choices on the way**: one-choice wayside moments (a storm, a blood trail, a campfire, a trap) that only happen while out.

Later (not built): **charting** a region (0–100%, milestones unlock rare spots, a hidden site, a regional secret) and **hunts and clues** (town bounties whose clues, found with the right focus, lead to a special fight or place).

## The focus

| Focus | Tilts the days (× the region's weight) | Also |
|---|---|---|
| **Hunt** 猎 | Fights ×1.5 *(sim, 17 November 2026: ×2 lost most Hunts before day 8)*, gathering ×0.6 | — |
| **Forage** 采 | Gathering ×2, fights ×0.6 | +1 of each find; grades a step better |
| **Delve** 掘 | Discoveries ×2.5, fights ×0.8 | A new site and a past life's legacy ×2 as likely |
| **Seek people** 访 | Meetings ×2.5, stories ×1.5, fights ×0.7 | — |

## Going deeper

- **A leg is 2 days.** Set out goes the first; each **Press on** goes 2 days deeper. A day out is a day of the old explore loop (events, sites, meetings, rivals, a past life's cache, a find or a fight), with the focus's tilt.
- **Depth** is the days out so far, shown as a danger: Calm (1–3), Rising (4–7), Dangerous (8–11), Deadly (12+).
- **Fights grow likelier**: +3% of their weight a day out *(sim, 17 November 2026: was 6%)*.
- **Enemies lean to the top of the region's range**: its bottom rises one level per 4 days out *(sim: was 3)*, and from **day 14** (the deep wilds, *sim: was 12*) the range holds one level more, never into the next realm. The region still sets the enemies, not the player (the rule of 17 November 2026).
- **The region's elites** come from **day 8** *(sim: was 6)*: +3% a day past it *(sim: was 4%)* that a fight is the region's elite.
- **Finds get better**: grades shift 2 points a day from Low toward Mid and High (Forage +5), and past the deep wilds a High can be Peak; +1 of a find now and then, likelier the deeper (5% a day, at most 60%).

## Coming home

- **Turn back** walks home: **half the days it took to come out** (at least 1; you know the way now). Each day of it has a **10%** chance of a fight, set at the depth you're walking through (shallower the nearer home). Win or flee and the way home goes on.
- **Home**: the haul goes into the pack.
- **Beaten out there** (any fight lost while out, a wayside one too): someone finds you and gets you out. **Half of every stack in the haul is gone** (rounded up, so a single find is lost), and the expedition ends with the rest banked. The usual knockout rules (injury, the chance to lose carried goods) apply as well. A death fight is still a death fight.
- **While out**, only the wilds' own actions: fighting, choosing in events, visiting a site, the pack (use, equip, bind), stats, the loadout, art points, companions' stances and gifts. Meditating, travelling, shops, the sect and the rest wait until you're home.

## Small choices on the way

`events/wayside.json`: ten events, any region and tier, only while the life flag `on.expedition` is set (set when you set out, cleared at home). They come from the discovery, meeting and story days like any event, weighted 8–12 so they're common. Each is one choice, some with a stat check, some with a fight sized to the player:

Storm (shelter a day, or push through on Vitality), Blood trail (follow it to a wounded beast), Campfire (walk up on Divine Sense, or go around), Spirit spring (two days of cultivation), Old bones (take the pouch, or bury them for Dao Heart), Lost trail (Divine Sense, or lose a day), Cliff herb (Agility for stones, or a Light injury), Trap (spring it on the trappers, or back away on Agility), Den (take the hoard, karma), Howl (stand against the pack, or climb on Agility).

## Tuning (`ExpeditionSweepTest`, 17 November 2026)

A player at the middle of each region's levels, Thunder or Spear with Mid gear of the region's tier, fights what an expedition meets at depths 1, 4, 8, 12 and 16; from the region's own fight odds, the chance a **Hunt** gets that deep **without a loss**. Every fight starts whole (HP carries over in play), so it's the hopeful side.

| | Day 4 | Day 8 | Day 12 | Day 16 |
|---|---|---|---|---|
| Hunt, averaged over the 14 regions | **63%** | **36%** | **16%** | **6%** |
| First pass (fights ×2, +6% a day, elites from day 6, range step 3, deep wilds 12) | 59% | 28% | 7% | 1% |

Easiest: Sunken Palace Lake (97 / 73 / 37 / 19%); hardest: Old Iron Mine and Jade Spring Valley (35–38% to day 4), where the region's own fights are hard for a mid-range player. A player at the top of a region's range does far better, and Forage, Delve and Seek bring fewer fights.

## Built (17 November 2026)

- `world/explore/Expeditions`: the focus, the depth rules, the way home, losing half. `Encounters.roll` with a tilt and `Encounters.open` with a given range (the originals unchanged).
- The service: `EXPEDITION_START` (choice: the focus), `EXPEDITION_PRESS`, `EXPEDITION_RETURN`; the explore loop runs in expedition mode; a lost fight costs half the haul; a fight on the way home goes on home after; the character view's `expedition`.
- The plain `EXPLORE` (1–30 days) stays in the API (tests, sweeps); the Journey uses expeditions.
- Tests: `ExpeditionsTest`, `ExpeditionSweepTest`, an API test that goes out, deeper and home.
