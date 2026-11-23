# The archive and the retriever

Every story turn is a fresh AI call: the narrator only knows what is in its prompt. Long-term memories used to be rolled up
into a few summaries once there were more than 40, so detail was lost for good (story 30 forgot Bai Wanqing's promise). The
player asked (2026-11-23) for detailed memories kept in the database and fetched when they matter, with no more than three
AI calls a turn.

## The archive (`dt_story_archive`)

The memory step already runs after every reply. In the same call it writes 0 to 3 records about the newest exchange:

| field | example |
|---|---|
| summary | "Su Qing grabbed Bai Wanqing's throat and made her his secretary; she handed him the Pill Hall seal." |
| people | Bai Wanqing |
| places | herb garden |
| things | Pill Hall seal, Pill Hall |
| words | secretary, threat |
| kind | threat |
| importance | 5 (1 small talk, 2 useful, 3 matters to someone, 4 changes a relationship or the plot, 5 life-changing) |

Each record keeps the story date and the message seq. Records are never merged. A rewind or rewrite deletes the records from
the turns it takes back; a branch copies those up to its cut.

## The retriever (`StoryRecall`, plain code, no AI call)

Before the narrator writes, every record is scored against the moment:

1. Keys from the moment: the player's message, the last reply (the scene he is in), the people present (`StoryCast.present`),
   and the people with an open deal.
2. Points:

   | match | points |
   |---|---|
   | a person named in the message | +10 |
   | a person present | +8 |
   | a person in the last scene | +5 |
   | a person with an open deal | +5 |
   | a thing named | +6 |
   | a place named | +4 |
   | a plain word used ("betrayed" finds "betrayal") | +4 |
   | a thing only in the last scene | +2 |
   | importance | +2 per point, only when something of the moment matched |
   | age | −1 per 10 story days, never below half |

3. Records under 8 points are dropped; the best are kept up to 12 records or about 800 tokens. Records from the last 20
   messages are left out, since the narrator reads those in full.
4. The narrator gets them oldest first as "What Su Qing remembers that matters now", with unheard names hidden.

The log shows each pick and why: `recalled 4 of 300: #66 (35: Bai Wanqing, Pill Hall seal, deal with Bai Wanqing); ...`.

Words match by their first five letters, so "betrayed" finds "betrayal" and "seals" finds "seal". Meaning without a shared
word ("the woman who wronged me") is missed; if the logs show such misses, an embedding search can be added later (one small
extra call).

## Calls per turn

Narrator, memory step (memory, suggestions and records in one call), and the director only when due: at most three.

## Next steps

- Send only the world text's sections the scene needs (the narrator reads all ~30k tokens of it every turn today).
- Once the archive holds enough, stop rolling long-term memories up (one call fewer).
