# Secret Realms: Draft v0.1

Timed dungeons: a race through a sealed world against rival disciples, for the biggest treasures of a life. Where they are and when they open is in `12-world-map.md`. All numbers are placeholders.

## Entering

- A secret realm opens **on a schedule** and stays open for a set number of days (the Sunken Palace: every 7 years, 30 days).
- **Seal:** each realm has a **realm cap**. Anyone above it can't enter (the Sunken Palace: realm 3 or below in both roots).
- **Entry token:** sects hand them to chosen disciples (inner rank or a sect contest), the guild auctions a few, and some are found in ruins. No token, no entry.
- **Companions:** up to 2 (`11-sects-and-factions.md`), if they're under the realm cap too. Fellow disciples from your sect are the usual party.

## Structure

A secret realm is **5 zones** in a row. Each zone is a small map of **nodes**; you pick a path through them.

```
Zone 1 ── Zone 2 ── Zone 3 ── Zone 4 ── Zone 5 (the heart)
  each zone: 4–6 nodes, 2–3 paths to the next zone, one exit
```

| Node | What happens | Days |
|---|---|---|
| **Fight** | Guardians or beasts of the zone's tier | 1 |
| **Treasure** | Loot of the zone's tier; some guarded (a fight first) | 1 |
| **Trial** | A test with a big reward (below) | 2 |
| **Rival** | A rival party (below) | 1 |
| **Rest** | Heal and recover Qi; no injuries heal here | 2 |
| **Exit** | Leave the realm with everything you hold | 0 |

- **Time:** each node costs days. When the realm's time runs out, everyone inside is thrown out with what they hold.
- **Zone tiers** rise toward the heart (the Sunken Palace: tier 2, 2, 3, 3, 3 plus a boss).
- Leaving is only possible at an exit node or when time runs out.

## Trials

| Trial | Check | Reward |
|---|---|---|
| **Heart trial** (an illusion of your past) | Dao Heart check (`03-realms-and-levels.md`) | +Dao Heart, a cleared heart demon |
| **Insight stele** | Comprehension share | Cultivation (days of meditation), or a manual volume |
| **Body trial** (pressure, fire, water) | Physique share; or endure: lose HP each round, stop when you choose | Body cultivation, a body-tempering bath |
| **Sword or element trial** | A duel against a projection of an old master | A branch manual volume, a fork-change item |

A failed trial gives nothing and sometimes a Light injury; a failed heart trial can add a heart demon (−5% to the next breakthrough).

## Rivals

- Each opening generates **3–6 rival parties** from the sects with tokens (`15-npcs.md`): a party is 1–3 disciples under the realm cap.
- **Each rival party also moves through the zones**, one node per day, and takes the treasure nodes it reaches. **The race is real:** a rival that reaches the heart first takes the inheritance.
- **Meeting a rival party**, by its leader's karma, standing with you and NPC facts:

| Rival | Likely choice |
|---|---|
| Friendly (your sect, a friend, good standing) | Team up for a zone or trade information |
| Neutral | Part ways, or compete for one treasure (a duel, not a death fight) |
| Hostile (a grudge, a rival sect, demonic karma) | Ambush: a **death fight** (`07-death-and-reincarnation.md`) |

- Rivals you beat or kill drop what they've taken. Killing disciples has consequences outside: their sect's standing, grudges (`11-sects-and-factions.md`).

## Losing inside

- Losing a normal fight inside: you're thrown out with a Heavy injury (`06-progression.md`) and **lose half of what you found inside** (rounded down, chosen at random; soul-bound items are never lost).
- Losing a death fight inside follows the death rules: escapes work as usual.

## The heart

- Zone 5 holds the realm's **boss** (a party fight, `11-sects-and-factions.md`) and its **inheritance**: a whole branch's manuals, a heavenly material, a rare constitution's inheritance (`08-origins-and-roots.md`), or a named artifact.
- **One inheritance per opening.** If a rival takes it first, it's gone until the next opening (and the rival is now much stronger).

## The Sunken Palace

| Zone | Name | Tier | Notes |
|---|---|---|---|
| 1 | Outer Courtyard | 2 | Stone guardians, scattered treasure |
| 2 | Flooded Halls | 2 | Water beasts; a Body trial (the crushing current) |
| 3 | Library of Tides | 3 | An insight stele: a Water manual volume or cultivation |
| 4 | Serpent Garden | 3 | Lake serpents, a heart trial |
| 5 | Throne of the Drowned King | 3 + boss | The Drowned King (a boss with a charged tidal attack); inheritance: the Drowned King's Water and Sword manuals |

## Other secret realms (built 14 November 2026)

All three are in, on the Sunken Palace's rules, each with its own words, insight art and inheritance:

- **The Sword Tomb** (Thousand Sword Peak): from year 18, every 5 years for 20 days; realm 3 or below; **Thousand Sword disciples only**; the token is in that sect's treasury. Zones Lv 16–30, sword spirits; Sword trials, insight steles that teach Sword to volume 4. The Founder's Sword Spirit guards Sword volume 4, a Peak Red Gold Sword and a Soul Infant Fruit.
- **The Generals' Tombs** (Ancient Battlefield): from year 30, every 9 years for 40 days; realm 5 or below; a war-seal from the Hundred Beast Trading Post. Zones Lv 36–48, ghost soldiers and puppets; steles teach Spear to volume 5. The Undying General guards Spear and Saber volume 5 and the tier 5 breakthrough pills.
- **The Rift Fragments** (Heaven's Rift): from year 40, every 4 years for 30 days; no cap below realm 6; a Rift Key from the same trading post. Zones Lv 50–60; steles teach Lightning to volume 6. The Guardian of the Gate Above guards Lightning volume 6, a High Heaven Crossing Pill and a Peak Heaven-Fall Sword.

### The design (from before)

| Realm | Where | Cap | Notes |
|---|---|---|---|
| Sword Tomb | Thousand Sword Peak | Realm 3 | Thousand Sword disciples only; sword trials |
| Generals' Tombs | Ancient Battlefield | Realm 5 | Ghost armies, old war treasures |
| Rift Fragments | Heaven's Rift | None | Heavenly materials; tier 6 |

## Decided (2026-11-14, built)

- **Node maps** are generated: each zone is 3 steps, and each step offers 2–3 nodes rolled from the zone's pool (fight 32%, treasure 28%, a trial 16% when the zone has one, a rival 14% when a party is within 2 nodes, rest 10%). The last step of each zone also offers its exit. The last step of the realm is the boss, or the rival who got there first.
- **Rivals** don't pick paths: each party moves on by its speed (0.55–0.94 of a node a day) from the day the realm opened, so a late entrant starts behind. Each party ahead of you makes an unguarded treasure 12% likelier to be empty (at most 50%). A party that reaches the heart takes the inheritance and waits at the throne; beat it there to take it back.
- **Entry:** once per opening for the world; the token is used up. Each opening is a new chance while both roots are under the seal.
- **HP inside** carries over: a fight leaves you with up to 50% of your HP lost for the next one, until a rest node.
- **Meeting a rival:** friendly parties trade information and share one find (+2 standing); neutral ones duel one-on-one for a treasure (−2 standing); hostile ones ambush in a death fight with the whole party (−10 standing with their sect if you win).
- **Trials** check a stat share against 24%: Heart (Dao Heart +3 and 5 impurities cleared, or a heart demon of +5 impurities), Insight (the next Water volume up to 3, or 40 cycles of Qi), Body (40 cycles of Body, or a Light injury), Sword (a duel with a projection, for the next Sword volume up to 3).
- **The Sunken Palace** opens first in year 21 (5 years into a first life), then every 7 years. Its zone levels are 14–20, 16–22, 22–28, 24–30 and 26–30; the Drowned King is a Water boss. The inheritance: Water and Sword to volume 3, a High Soul Infant Fruit and Dharma Body Essence (the realm 3→4 breakthrough items), and 2 Peak lake pearls.

## Open questions

- The node maps of each zone (handmade or generated from a node pool).
- How rival parties pick their paths.
- Whether a secret realm can be entered twice in one life (each opening is a new chance, but the seal rises out of reach).
