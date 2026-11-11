# 03 — Relationships

## Meters

| Meter | Applies to | Range | Start |
|---|---|---|---|
| Friendship | Every NPC | −100 to 100 | By personality (−40 to 0), or set by the story (can be above 0) |
| Affection | Romance-eligible NPCs (see below) | −100 to 100 | 0, or set by the AI when the NPC is created (e.g. a childhood crush) |

### Who can be romanced
An NPC has an Affection meter and is a romance option only if **all** are true:
- **Opposite sex** to the avatar (male avatar → female NPCs; female avatar → male NPCs)
- **Not blood-related** to the avatar
- **An adult** (18+). Minors never get an Affection meter and are never romance options. Every AI-created NPC is registered with an age; romance-eligible NPCs must be adults.

This applies to every NPC, including ones the AI creates. The avatar can't be changed after the game starts, so the sex rule is fixed for the whole save. The engine checks eligibility; the AI can't add Affection to an ineligible NPC.

## Starting Friendship

| Personality | Start |
|---|---|
| Warm / Open | 0 |
| Neutral / Professional | 0 |
| Reserved / Shy | −10 |
| Proud / Arrogant | −20 |
| Suspicious / Distrustful | −25 |
| Hostile / Rival | −40 |

**Story-defined bonds override this** and can start above 0, e.g. a childhood friend at +50, a loyal servant at +30 (set by the AI when it creates the NPC).

## Tiers

### Friendship

| Range | Tier | Behavior |
|---|---|---|
| −100 to −61 | Nemesis | Actively works against you |
| −60 to −21 | Hostile | Refuses help, may betray |
| −20 to −1 | Wary | Cold, guarded |
| 0 to 20 | Acquaintance | Polite, neutral |
| 21 to 50 | Friend | Helpful, shares minor info |
| 51 to 80 | Close Friend | Trusts you, shares secrets |
| 81 to 100 | Sworn Ally | Loyal, takes risks for you |

### Affection

| Range | Tier | Behavior |
|---|---|---|
| −100 to −61 | Loathing | Finds you repulsive, avoids you |
| −60 to −21 | Disgust | Uncomfortable, rejects advances |
| −20 to −1 | Put Off | Mildly turned off |
| 0 to 19 | Neutral | No romantic interest |
| 20 to 39 | Interested | Notices you, blushes, lingers |
| 40 to 59 | Attracted | Flirts back, wants time alone |
| 60 to 79 | Smitten | Dating / courting |
| 80 to 100 | In Love | Devoted; marriage possible |

## What relationships unlock (proposed thresholds)

| Unlock | Requirement |
|---|---|
| **Companion** (joins your party) | Friendship ≥ 50, any sex — or Affection ≥ 60 — plus NPC willing by story (party max: avatar + 4 companions) |
| **Special scenes** | Character-specific events at set thresholds (e.g. Affection 40, 60, 80) |
| **Romance route** (confession) | Affection ≥ 40 and Friendship ≥ 30 → confession event |
| **Dating** | Confession accepted, Affection ≥ 60 |
| **Engagement** | Affection ≥ 80, Friendship ≥ 60, ring item, proposal event |
| **Marriage** | Engagement + wedding event. The avatar can marry more than one partner; each wedding is its own event |

Romance events can be refused by the NPC if their personality or story situation says so (e.g. a princess bound by royal duty).

## Multiple romances, jealousy and support

The avatar can romance more than one NPC. Each eligible NPC has a **romance attitude** set by personality:

| Attitude | When avatar grows close to a rival (who knows) |
|---|---|
| Jealous | Affection toward avatar −1 to −5; Friendship toward the rival −5 to −10; may confront |
| Supportive | No penalty; may encourage the avatar or befriend the rival |
| Indifferent | No change |

Rules:
- Jealousy only triggers if the NPC **knows** (was present, was told, or heard a rumor) — tracked as a fact in the database.
- Only NPCs with Affection ≥ 40 toward the avatar react.
- Betraying a partner (dating/engaged/married) is a major event: large Affection and Friendship loss (proposed: −20 to −30 each).
- Marrying another partner counts as a rival event: jealous spouses react, supportive spouses accept.

## Death of companions and partners
- Companions, partners and spouses **can die permanently**.
- They only die as a **result of the player's actions or failed dice rolls** — never because the AI decided to kill them off.
- Proposed: at 0 HP a companion is **downed**, not dead. They die if left behind, or if they're hit again while downed (on a failed roll). Healing or carrying them out saves them.
- A death is a registered fact. NPCs who cared about them remember it; relationships shift accordingly.

## NPC-to-NPC relationships

NPCs also have relationships with each other (rivals, couples, families, factions).
- Stored separately from avatar relationships.
- Friendship −100 to 100 between any NPCs; Affection −100 to 100 between NPCs under the same rule (opposite sex, not blood-related, both adults).
- Changes come from story events and from the avatar's actions (e.g. the avatar introduces two NPCs, or causes a feud).
- NPCs reference these in dialogue ("I don't trust Garran — not after what he did to my brother").

## How values change

| Event size | Max change per event |
|---|---|
| Minor (kind word, small favor) | ±1 to ±5 |
| Moderate (liked gift, real help) | ±6 to ±10 |
| Major (saving their life, betrayal) | ±11 to ±20 |
| Story event (scripted) | up to ±30 |

- The AI proposes a change with a reason; the engine clamps it and logs it.
- Personality modifies gains (a proud NPC respects strength more than flattery).
- Each NPC has liked and disliked gifts and actions, generated by the AI when the NPC is created and stored in the database.

## Narrator rule
NPC tone and behavior must match their current tiers. No sudden change in attitude without a logged event.
