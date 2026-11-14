# Death and Reincarnation: Draft v0.1

How a life ends, what the next life keeps, and the minimal time system that makes lifespan matter. Defeat and injuries are in `06-progression.md`. All numbers are placeholders.

## One life is one run

- A run is one life, from a new origin to death.
- **Most lives end before Lv 60.** A root at Lv 60 is the rare great life, not the expected ending. The 60 levels and 6 realms per root stay.
- Reincarnation starts the next run in the same world, which has moved on.

## How a life ends

| Cause | When | Escape |
|---|---|---|
| **Losing a death fight** | Tribulations, life-or-death duels, demonic ambushes, an enemy who swore to kill you. Marked before the fight starts (`05-combat.md`) | Nascent Soul Escape, Undying Body, an escape talisman, a "guaranteed" flee skill |
| **Old age** | Your age reaches your lifespan (`06-progression.md`) | None. Warning events start at 90% of your lifespan |

Losing a normal fight is never death; it's an injury (`06-progression.md`).

### Escapes

| Escape | From | Rule |
|---|---|---|
| **Nascent Soul Escape** | Qi Refining Lv 31 (`roots/qi-refining.md`) | Once per realm: your Nascent Soul flees the body |
| **Undying Body** | Body Refining Lv 31 (`roots/body-refining.md`) | Once per realm: you survive at 1 HP |
| **Escape talisman** | A rare item, used up | Once |
| **Guaranteed flee** | Skills that say "guaranteed" (Blood Escape) | During the fight, before you lose |

- Every escape after a lost death fight has the same cost: you **survive with a Crippling injury and lose your current layer's progress** instead of the life.
- Only one escape is used per death; the others stay ready. The game uses the one that costs least: a talisman first, then a root escape.
- "Once per realm" refreshes when that root reaches a new realm.

## What carries over

Only a little carries over, so every life starts weak.

| Kept | Rule |
|---|---|
| **Past-life insight** | Pick one branch you had at **Lv 20 or higher**. In the new life, that branch gains **1 extra level for every 2 points** you spend on it, until it reaches half its old level. It still can't pass its root's level. Only one insight at a time: a later death can replace it or keep the old one |
| **Dao Heart** | **25%** of your old Dao Heart |
| **Memories** | Skills and fork options you've seen stay visible in the codex, with their numbers |
| **Past-life merit** | Makes the new life's start better (below) |

**Not kept:** stats, root and branch levels, realms, items, spirit stones, companions.

Example: a past life had Fire Lv 40. The new life's Fire gains 1.5 levels per point until Fire 20, so it reaches Fire 20 with about 14 points instead of 20.

## The world moves on

- The new life is born soon after the death and starts at **age 16**, so **16 years** pass in the world.
- NPCs age 16 years: some break through, some die of old age, rivals become elders. Your old sect, friends and enemies are still there.
- **Legacy sites:** your past life's cave and your grave keep the items you left there. A later life can go back for them, but each site has a chance to be found and looted before you get there: 20% for a hidden cave, more for a known one or valuable items.
- **Past-life enemies:** anyone who killed you or swore to and is still alive keeps that grudge. NPCs with strong Divine Sense or at realm 4 and up may recognise your soul (an event): an old friend may help you, an old enemy may hunt you early.

## The new life's start

- At each reincarnation you see **3 starting options** (origin and roots) and pick one.
- **Past-life merit** improves the options. It comes from the highest root level the past life reached:

| Highest root level | Options |
|---|---|
| Below 11 | 3 ordinary options |
| 11–30 | One option has a good root |
| 31–50 | One option has a rare root or a good origin (a sect family, a hidden bloodline) |
| 51+ | Two such options |

- Great deeds (killing a famous demon, founding a sect) may add merit later; to be decided with the event system.

## Time system (minimal)

Time is counted in **days**. This is enough for lifespan to matter; a calendar and world events can come later.

| Action | Time |
|---|---|
| Meditation | Cultivation cycles, by choice; each cycle takes 20–2,700 calendar days by realm (`26-pacing.md`) |
| Travel | Days per region (placeholder: 1–5 between neighbouring regions) |
| Injury recovery | The injury's length (`06-progression.md`) |
| Breakthrough attempt | 1 day (secluded retreats: 3) |
| Fights, events, shops, talking | No time |

- **Age goes up by 1 every 360 days.** A new life starts at 16.
- **The world ticks once per calendar year** (NPCs, sects, schedules), and long seclusion ends with a summary of what changed (`26-pacing.md`).
- Lifespan per realm is in `06-progression.md`; the higher of your two realms counts.

## As built (milestone 8)

- **Death fights** are marked in event files (`"death": true` on a fight): Overseer Gao's hall, insulting the Blood River recruiter, and the new `t1.demonic_ambush` (Blood River hunters, once you've crossed them; you can pay or try to run). No fleeing and no auto-battle. Losing one uses an escape if there is one (an escape talisman, then Nascent Soul Escape or Undying Body once per realm from Lv 31): a Crippling injury and the current layer's progress lost. Without one, the life ends.
- **A death** records its cause and merit, offers past-life insight for every branch at Lv 20+, keeps 25% of the Dao Heart for the next life, and leaves a **legacy site** where it died: everything carried and worn, and the stones (not the sect token).
- **The next life:** the 3 options are improved by merit as in the table above (a good root is two roots; a rare root is one root, half the time a rare element). The insight chosen replaces the old one, or the old one is kept: its branch gains 1 extra level per 2 points until half its old level, and those levels cost no branch points. Before the new life starts, each legacy site may be looted (20%, 40% with over 500 stones in it).
- **Legacy sites** are found while exploring their region (10% a day): the things come back, or an empty cave if it was looted.
- **Old age** warns once per realm at 90% of the lifespan.
- **The world moves on:** named NPCs tick once per world year (`15-npcs.md`, As built), through the 16 years between lives too; the deaths of people who held something about you come as news.
- **Merit from deeds (built 14 November 2026):** on top of the highest root level: a sect rank (inner +2, core +5, elder +10), each tribulation passed (+3), a secret realm's inheritance claimed (+5), each rival beaten (+1, at most 4); at most 79, since only Ascension gives 80.
- **The codex (built):** every skill seen used in a fight, by you, your companions or your enemies, is kept for the world across lives, with what it does; the Arts tab lists it.
- **Past-life enemies and friends (built):** the people of an event who killed you in a death fight, and a hunter who did, are marked "killed you" and keep it into later lives. On a meeting while exploring (20%), someone from a past life who is at realm 4 or above, and who called you friend, owed you or was sworn to you, or who held a grudge, killed you or swore to, may recognise your soul, once a life: a friend gives you spirit stones and two High cultivation pills of your realm; an enemy hunts you in a killer's fight (you can flee; losing is death; beating them ends them).
- **Not yet:** nothing from this list.

## Open questions

- Whether past-life merit should also come from deeds, not just levels (needs the event system).
- Whether the player can choose to die (end a run early) and still reincarnate.
- Travel days per region, once the world map exists.
- Whether any item can be soul-bound across lives (currently: no).
