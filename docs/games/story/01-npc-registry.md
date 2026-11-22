# Story mode: the NPC registry

v0.1, 2026-11-22. Decisions by the player in conversation; built after this doc.

## Why

Story 26 (Day 25–26) showed the people of a story have no foundation:

- **People mixed up.** A stranger matching the cast's Lu Qingyin (silver pin, embroidered blue robe, cold and aloof) was
  played anonymously, because the director had put her in `notYetMet` and the narrator may not use those names. The
  memory step, which never sees the world's cast, recorded her as "Woman with the silver hairpin (Unknown)". The narrator
  then filled her in from whoever was near: Bai Wanqing's herb scent and Pill Hall token.
- **Knowledge leaked.** Su Qing told the hairpin woman he crossed three layers in 25 days. It went into her relationship
  line, the narrator sees every line every turn, and in the next scene Bai Wanqing said it.
- **Levels invented.** The narrator made the woman "at least at the 5th layer" (the world: a mortal applicant on Day 3,
  a layer every four to six months), and the memory copied it. The memory also had Bai Wanqing at the 3rd layer (world:
  8th) and Lu Zhan at the 4th (world: peak of the 9th).

The cause underneath: a person in story mode is one free-text relationship line (plus picture tags the narrator never
sees). There is no record of who someone is, what they know, or how strong they are.

Game mode already solved this (`dt_character`, `dt_npc_knowledge`, `GameContextBuilder`'s "People in this scene"), so
story mode takes its design, minus the game mechanics.

## Decisions

| Question | Decision |
|---|---|
| Who decides who a stranger is | **The director**, from the plot, with its reason: bind them to a cast card, or make a new card. Never for nothing: every person it brings in has a purpose. |
| Unmet true names | **Hidden from the narrator.** It plays them under their label with the full card minus the name, until the name is said. |
| NPC levels over time | **Grow by the calendar** at the pace the world gives them. |
| "Knows about you" | **Shown in the Relationships panel, and editable.** |
| Attitude | **The feeling sentence only**, no friendship/affection scores. |
| When the director runs | **When something happens**, after the reply, in the background. No separate "overdue beat" trigger: the 6-turn fallback covers it. |
| What the Relationships panel shows | **Only what the player's character knows**: a player-side view, never the true card. |
| Bonds between NPCs | **Yes, short bonds with a reason** ("Lu Zhan: cousin, resents her: she was given the pills he wanted"); the reason is left empty when the bond is natural ("sisters"). |
| Reviewing seeded cards | **No**: seeded silently; a wrong card is fixed later from a hidden "edit card" view. |

## The card

One card per person, owned by the code, in the unused `dt_story_character` table (V27; empty on the server), widened by
a migration.

| Field | What it holds | Written by |
|---|---|---|
| `id` | the card's key; the memory step and the director refer to people by it | code |
| `name` | the true name | world cast or director |
| `label` | what the player's character calls them until the name is said ("Woman with the silver hairpin") | memory step |
| `name_known` | whether the player's character has heard the name | memory step |
| `source` | `cast` (the world), `director`, or `incidental` (the memory step) | code |
| `tier` | `background`, `recurring`, `major`; only grows; 4 scenes make a background card recurring (as game mode) | code, director |
| `role` | occupation and faction ("Pill Hall inner disciple") | world cast or director |
| `level` | in full with its realm ("8th layer of Qi Condensation") | world cast, director, code |
| `level_as_of` | the story date the level was last true | code |
| `pace` | how fast they grow, as the world says it ("a layer every four to six months"; "stuck there for two years") | world cast or director |
| `looks` | one fixed visible line: face, build, hair, dress, scent | world cast or director; memory step for incidental |
| `personality`, `voice` | manner and how they talk | world cast or director |
| `want`, `fear`, `wont_do`, `under_pressure` | as game mode's card | director (major and recurring) |
| `secret` | never reaches the narrator | director |
| `purpose` | why they are in the story now, from the plot | director |
| `mood` | right now | memory step |
| `calls_player` | what they call the player's character | memory step |
| `theory` | what they think the player's character is | memory step |
| `knows` | facts about the player's character, each with how and when they learned it | memory step; director for offscreen |
| `feeling` | the one-sentence relationship, as today | memory step |
| `whereabouts`, `status` | where they are when known; alive or dead | memory step |
| `offscreen` | what they did since the player last saw them | director |
| `bonds` | to other cards: who, the bond, and why when it isn't natural (`{card, bond: "cousin, resents her", why: "she was given the pills he wanted"}`; `why` empty for "sisters") | world cast, director; memory step when the story shows one |
| `seen` | the player-side view: what the player's character has seen of them (looks, role as far as shown, a guessed level) | memory step |

The picture tags (`look` entries) stay as they are; a card links to its look entry by name, and the link follows when a
label becomes a name, so they are drawn the same.

### Two views of a card

- **The true card** is for the director, the memory step and, minus `name` (until known) and `secret`, the narrator.
- **The player-side view** is what the Relationships panel and the inner-mind call (`/askai` as the character) read:
  label or name as known, `seen`, `feeling`, `knows`, `calls_player`, and bonds the player's character has learned of.
  The true role, level, purpose and secret never show there.

## Who does what

### At story creation: seed from the world

One extra call reads the world's text and returns a card for each cast member: name, role, level, pace, looks,
personality. It must find people inside lists too (story 26's Lu Zhan is in a list of elders, not a paragraph of his
own). Ready-made presets seed from their cast cards. Existing stories are seeded once on their next turn.

### The director: strangers, purpose, offscreen

The director runs **after a reply, in the background**, when something happens:

1. someone appeared who has no card yet;
2. the scene moved to a new place or a new day;
3. the current beat happened, or the player went off the plan;
4. otherwise every 6 turns (today: every 6 turns only).

Its output gains:

```json
"strangers": [
  { "label": "Woman with the silver hairpin",
    "is": "card:12",
    "why": "The Lu clan wants a fast-rising novice as a hidden tool before the Outer Sect Trial; she was sent to test him through the stolen parchment.",
    "purpose": "test him, then offer protection for service" },
  { "label": "Scarred Enforcer", "is": "new",
    "why": "Hall Master Yan's man, watching the Pill Hall's runners",
    "card": { "name": "Liu Feng", "role": "Enforcement Hall inner disciple",
              "level": "7th layer of Qi Condensation", "looks": "tall, jagged scar across the cheek, dark leather bracers" } }
],
"spread": [
  { "from": "card:12", "to": "card:7", "fact": "Su Qing crossed three layers in 25 days", "how": "she reported to the Pill Hall that night" }
]
```

- `strangers`: every unbound person from the memory step, and anyone the plot brings in next. `is` binds to a card or
  makes a new one; `why` is required and must come from the plot.
- `spread`: knowledge moving offscreen. It is the only way a fact reaches someone who wasn't there.
- A planned stranger reaches the narrator as a card under their label, with their purpose, before they appear.

### The memory step: binding and knowledge

It gets the list of cards (id, label or name, looks line), true names included (its output is never shown raw). For
each person in the newest exchange it returns:

```json
"people": [
  { "card": 12, "label": "Woman with the silver hairpin", "nameHeard": false,
    "mood": "cold, amused", "callsPlayer": "little novice",
    "feeling": "She sees Su Qing as a useful dog with fast-growing teeth.",
    "learned": [ { "fact": "Su Qing crossed three layers in 25 days", "how": "he told her at the cistern, Day 25" } ] },
  { "card": "new", "label": "Pill Hall gate disciple", "looks": "narrow sharp face, green-trimmed robe",
    "role": "Pill Hall outer disciple" }
]
```

- An existing person must be bound to their card. A new card is made only for someone with none, as `incidental`, with
  a level that fits their role, and the director decides on its next run whether they are a cast member or a new person.
- `learned` only for what the story showed them learning.
- `nameHeard: true` once the name is said aloud; from then the narrator sees the name.

### The code

- **Calendar growth.** Seeding returns pace as data, not prose: months per layer, or stuck since a date. At each new
  story day, a card with a pace moves on when its time comes ("a layer every four to six months": a layer after five
  months), and `level_as_of` moves with it. Someone stuck stays. Growth stops at a realm's bottleneck (story 26's world:
  the 9th layer to Foundation Establishment needs a rare pill); only the director takes someone past it, with a reason.
  Only cultivation levels grow by the calendar; a free-text level in another genre ("Iron rank adventurer") changes when
  the story shows it.
- **Snapshots.** Each turn's `state_before` holds the cards, so a rewind undoes what a turn taught or changed, and a
  branch copies them.
- **Hidden names everywhere.** Every call that writes for the player (suggestions, picture prompts, `/summary`, the
  inner mind) uses the label until the name is known, not only the narrator.
- **The card wins.** If a reply gives someone a level, name or looks that contradicts their card, the code logs it and
  keeps the card; the next turn's card corrects the narrator.
- **Tiers.** Scene counts promote cards as in game mode.
- **Levels in full**, read and compared with the realm ladder already built (`levelIn`, layers 1–9 of Qi Condensation,
  then early/middle/late stages).

### The narrator: who is here

The full relationship list is replaced by two sections beside the memory, as `GameContextBuilder` does:

```
People here:
- Woman with the silver hairpin (her name isn't known to Su Qing; never write it): Lu clan; 1st layer of
  Qi Condensation; tall, slender, cold finely cut face, long black hair with a silver pin, embroidered blue robe;
  aloof, speaks to commoners as servants; here to test him and bind him with protection; calls him "little novice";
  feels: sees him as a useful dog with fast-growing teeth; knows: he crossed three layers in 25 days (he told her,
  Day 25).
- Bai Wanqing (Pill Hall inner disciple): 8th layer of Qi Condensation; soft smiling face, warm hazel eyes, jade-green
  robe, herb scent; gentle and polite, recruits talent; knows about Su Qing: nothing yet.

Not here (not in this scene unless it shows them arriving for a believable reason):
- Han Ba (Gate Disciple): 4th layer of Qi Condensation; terrified of Su Qing since the blackmail.
- ...
```

Who is "here": the people the memory step listed for the last exchange, plus anyone named or labelled in the player's
message, plus anyone the director placed in the scene (a name search alone misses "she" and "the woman"). A card's
bonds show for the people here. Rules beside it: a person knows only what their card's "knows" says and what anyone could see; two cards are
always two people and never share looks, hall or knowledge; only the director brings in a cast member.

## UI

The Relationships panel shows the player-side view: label or name as known, what he has seen of them, feeling, the
bonds he knows of, and the "knows" list, which the player can edit like the relationship lines today. True role, true
level, purpose, secrets and unmet true names never show. A hidden "edit card" view lets the player fix a wrong true
card (a seeded level, a looks line) when they choose to look.

## Existing stories

On its next turn a story without cards is converted: cast cards are seeded from its world (for story 26 this also
corrects Bai Wanqing to the 8th layer and Lu Zhan to the peak of the 9th), and each relationship line becomes an
incidental card keeping its feeling sentence; the director's next run binds those that are cast members.

## Cost

- One extra call at story creation (seeding).
- The memory step's output grows a little (people instead of relationships).
- The director runs on events: about every 2–4 turns instead of every 6. At story 26's ~$0.007 a run, roughly
  RM0.025–0.03 a turn in all, against today's ~RM0.016 and the ooc goal of under RM0.20.
- The narrator's input gets smaller: full cards only for those present.

## Build order

1. Migration and card model (with bonds and the player-side view); seed from the world (and presets); convert existing
   stories on their next turn; cards in the turn snapshot and in branches.
2. Memory step: bind people to cards, `learned`, `nameHeard`, incidental cards.
3. Narrator: "People here" and "Not here" in place of the relationship list.
4. Director: event triggers, `strangers` and `spread`.
5. Code: calendar growth, card-wins check, tiers.
6. UI: cards in the Relationships panel, editable "knows".
7. Replay story 26's cistern (seq 183–193) and pavilion (seq 199–201) turns and check that the woman stays Lu Qingyin's
   card and Bai Wanqing knows nothing.
