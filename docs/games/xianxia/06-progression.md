# Progression: Draft v0.1

How a cultivator rises: where cultivation comes from, what each layer costs, breakthroughs, and what defeat costs. Realms, layers and what a layer gives are in `03-realms-and-levels.md`. All numbers are placeholders.

## Cultivation sources

Every source gives **cultivation**, a single pool the player puts into either root (`03-realms-and-levels.md`). Some sources only help one root.

| Source | Speed | Cost or risk | Root |
|---|---|---|---|
| **Meditation** | Slow, steady (the baseline below) | Takes days; safe | Either |
| **Spirit stones** | Meditation needs them: full speed while they last, a quarter without (below) | Uses up stones, which are also money | Either |
| **Pills** | A chunk at once (days of meditation) | Impurities (below); tolerance | Qi pills for Qi Refining, baths and elixirs for Body Refining |
| **Fighting** | Small amounts per fight | Injury on defeat | Either |
| **Treasures and inheritances** | Rare, big: a whole layer or more | Found through events, often guarded | Depends on the treasure |

### Meditation (the baseline)

- **Meditation gives 25 × 1.15^(layer − 1) cultivation per cycle**, using the layer of the root being cultivated. A **cycle** is what earlier drafts called "a day of meditation"; its calendar length grows by realm (`26-pacing.md`). Every "day of meditation" in these docs means a cycle.
- **Place** multiplies it: wild ×1, a sect cave ×1.5, a spirit vein ×2–3. Good places are owned, rented or fought over.
- Every other source is measured in **days of meditation** at the player's current layer, so their worth keeps up with the player.

### Spirit stones (decided 15 November 2026)

- **Meditation absorbs spirit stones**: a share of D(L) a day that rises by the root's realm: **0.11, 0.13, 0.21, 0.58, 0.62, 1.05** *(economy sim, 17 November 2026: `sim-reports/economy-v1.md`)* (it was a flat 0.1, which left late realms with 3–4× the stones meditation needs). Below, "0.1 × D(L) a day" is the old figure: where D(L) = 2 × 1.2^(L − 1) is a day's stone income at the root's level (`17-economy.md`). Fed, it goes at the speed above.
- **Without stones it goes at ×0.25.** A meditation that runs out of stones carries on at a quarter for the rest, and its report says how many were absorbed and how long it went slowly.
- **The choice is the player's**: a toggle in the Cultivate panel (`SET_STONES`, on by default). Off keeps the stones for gear and pills at a quarter of the speed.
- **A set number of stones** (built 16 November 2026): `MEDITATE` with `until: STONES` and `count` meditates until that many stones are absorbed, whatever the toggle, then stops.
- An outer disciple's stipend (`11-sects-and-factions.md`) covers about a third of the stones; the rest comes from exploring, selling and missions. Pills, fights and treasures (above) don't use stones.

### Pills and impurities

- A pill gives a set number of days of meditation at once. Grades: Low, Mid, High and Peak. A higher grade gives more and leaves fewer impurities.
- **Impurities:** each pill adds impurity points. Each point gives −1% breakthrough chance and −1% meditation speed. Meditating purges 1 point per day, and purifying pills or baths purge more.
- **Tolerance:** the same pill gives half as much each time it's used again on the same layer. This stops a rich player from buying a whole realm.

### Fighting

- **Winning gives cultivation equal to some days of meditation:** a normal fight 0.5, an elite 2, a boss 5.
- Scaled by the enemies' **threat** (their power against yours, the same budget as `05-combat.md`, Encounters): enemies far below you give almost nothing, so you can't farm weaklings.
- Fleeing gives nothing; defeat gives nothing and an injury (below).

### Treasures and inheritances

Rare finds from events, ruins and bosses: spirit fruit (a whole layer), a dead master's inheritance (branch points, a skill or a technique), a heavenly material (a breakthrough item of high quality). They're the big jumps a story gives, not something to plan around.

## Cost per layer

**Layer L costs 100 × 1.2^(L − 1) cultivation.** A breakthrough layer (11, 21, 31, 41, 51) costs ×3 and also needs a successful breakthrough (below).

The cost grows 20% per layer, faster than power (15%) and meditation (15%), so each layer takes a bit longer than the last.

| Layer | Cost | Cycles of meditation (wild) |
|---|---|---|
| 1 | 100 | 4 |
| 10 | 516 | 5.9 |
| 11 (Foundation) | 1,858 | 18 |
| 20 | 3,195 | 9 |
| 30 | 19,780 | 13.7 |
| 40 | 122,400 | 21 |
| 50 | 758,000 | 32 |
| 60 | 4.7M | 49 |

Meditating alone in the wild, one root takes about **1,260 cultivation cycles** to reach Lv 60. A cycle takes 20 to 2,700 calendar days by realm (`26-pacing.md`), so that is about 5,300 years. Good places, pills, stones and fights shorten that a lot. Time matters because of lifespan (below).

**Two roots:** at a 20% cost growth, splitting cultivation in half costs about 4 layers on each root. For the effort of Qi 60, a dual cultivator reaches about **Qi 56 + Body 56** (the simulation's dual builds at 55 + 55 are close enough).

## Breakthroughs

- **Minor (layer to layer):** happens automatically once the cultivation is gained.
- **Major (realm to realm):** the rules in `03-realms-and-levels.md` (Breakthroughs): a breakthrough item, a success roll, a Dao Heart check, and a tribulation from realm 4.

**Success chance:**

| Part | Value |
|---|---|
| Base | 60% |
| Root and stat | Body Refining: +2% per realm reached. Qi: a bonus from Comprehension |
| Breakthrough item | Low +0%, Mid +5%, High +10%, Peak +20% |
| Place | Wild +0%, sect cave +5%, a spirit vein or a secluded retreat +10% |
| Protector | +5% if someone guards you (a companion or the sect) |
| Impurities | −1% per point |
| Limits | 5% to 95% |

**As built (milestone 2):**
- **Stat bonus:** Qi Refining +50 × Comprehension share, Body Refining +30 × Physique share, each at most +15%.
- **No item:** a bare breakthrough is allowed at **−25%**.
- **Heart demon:** a Dao Heart check first, 50% + 100% × (Dao Heart share − target), target 10% for realm 1 → 2 and +3% per realm after. Failing it costs −20% on the success roll (it doesn't fail the breakthrough on its own), and 1 Dao Heart if the breakthrough then fails too: doubts you overcome leave no scar (`26-pacing.md`, the progression simulation).
- **The roll** is 1–100 against the chance; a bad failure is a miss by more than 30.

**Failure (Qi deviation):**

| Result | Chance | Cost |
|---|---|---|
| Ordinary failure | Most failures | The item is used up, 30% of the layer's progress is lost, a Heavy injury (below) |
| Bad failure | When the roll misses by 30 points or more | Same, and you also drop one layer. Never a whole realm |
| Failed tribulation | When you lose the tribulation fight | It's a death fight: death, unless something saves you (Nascent Soul Escape, an escape talisman) |

After a failure you can't try again until the injury heals.

## Defeat and injuries

Losing a normal fight is **not death**; it costs time and some loot.

| Injury | From | Effect | Length |
|---|---|---|---|
| **Light** | Defeat in a normal fight | −10% to all stats | 3 days |
| **Heavy** | Defeat by an elite or a boss; a failed breakthrough | −25% to all stats; no breakthrough attempts | 10 days |
| **Crippling** | Surviving a death fight you lost (Nascent Soul Escape, an escape talisman) | −40% to all stats; no breakthrough attempts; no meditation for the first 10 days | 30 days |

- **A new injury while injured** goes up one tier (Light → Heavy → Crippling) and starts over.
- Healing pills and rest at a sect or a healer shorten the time.
- Companions at 0 HP get the same injuries.

**What defeat takes:**
- 20% of the spirit stones you carry, and maybe one item you carry. Soul-bound items are never lost (`09-items-and-equipment.md`).
- Robbers and demonic cultivators take more; a sect elder or a rival who only wanted to win may take nothing.

### Death

- Death only happens in **death fights**, which are marked before they start (`05-combat.md`): tribulations, life-or-death duels, demonic ambushes, an enemy who swore to kill you.
- **Ways out:**
  - Nascent Soul Escape (Qi Refining Lv 31; `roots/qi-refining.md`);
  - escape talismans (rare, used up);
  - skills that say "guaranteed" flee.
  Each leaves a Crippling injury.
- Losing a death fight without a way out ends the life and leads to reincarnation (`07-death-and-reincarnation.md`).

## Lifespan

Each realm raises the maximum age. The **higher** of your two realms counts.

| Realm | Lifespan |
|---|---|
| Mortal | 80 years |
| 1 | 100 |
| 2 | 150 |
| 3 | 300 |
| 4 | 600 |
| 5 | 1,500 |
| 6 | 4,000 |

A cultivator who stays in one realm too long dies of old age. The revised values and why are in `26-pacing.md`.

### Making time felt (built 16 November 2026)

Playing the old version, a meditation of 3 months and one of 102 years felt the same: the lifespan was a number, and nothing you cared about changed while you sat. So the cost is shown before and after:

- **Before (the preview):** each meditation button says what it would cost, worked out by meditating a copy of the character: the days, the share of the years you have left, the age you'd come out at, and what the world does meanwhile (secret realm openings you could enter that close, people who hold something about you who reach the end of their years, missions that fail, sect contests you miss).
- **After (the seclusion report):** a meditation of 180 days or more ends with one report: your age and the years left, the news of those years in one place (deaths, wars, rivals), the openings and contests that passed without you, and where your rivals stand.
- Still to come: peers who cultivate on the same clock and can pass you (rivals are kept within 2 layers of you now), and bottlenecks that send you out into the world.

## Open questions

- Travel days and world events, once the map and the event system exist (the minimal time system is in `07-death-and-reincarnation.md`).
- The exact numbers (cost growth 20%, meditation 25 per day, injury lengths) are starting values to tune once a progression simulation exists.
