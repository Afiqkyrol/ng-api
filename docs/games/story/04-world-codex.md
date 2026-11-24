# The world codex

The player's direction (2026-11-23): story mode runs on data and AI, not code. The world lives in the database, grows as
the story goes, and stays consistent; new stories are added without code changes. See also `03-archive.md` (what
happened) and `01-npc-registry.md` (the people).

## The table (`dt_story_codex`)

| field | meaning |
|---|---|
| entry | a section title ("THE SYSTEM") or an entry's name ("Mistfoot", "Azure Mist Sect") |
| kind | `section` for the creator's world; place, group, custom, lore, item, creature for added entries |
| tags | names and words a scene would touch it by, joined by " \| " |
| body | the text |
| core | sent to the narrator every turn |
| position | the creator's order; added entries go after (1000) |
| seq | 0 for the creator's sections; the turn's seq for added entries, so rewind takes them back |
| source | world, story (the memory step) or director |

## Seeding

After the first reply, in the same background step as the cast seed, `StoryCodex.split` cuts the creator's world at its
capital headings (or into ~2,500-character pieces at paragraph breaks when it has none). One small call (`story-codex`,
`StoryPrompts.CODEX_LABEL`) tags each section: core when every scene needs it (narration and style, the hero and his
power, the rules of power and their numbers, fights between levels, time, growth, money), otherwise tags. A failed call
leaves every section core, which is the whole world as before. A world of one section is never split.

Echoes of the Turning Wheel: 22 sections, 7–9 core, about 40k of 64k characters sent a turn.

## Each turn

`StoryCodex.select` gives the narrator every core section in the creator's order, always the same, then a line
"MORE OF THE WORLD, FOR THIS SCENE" and the sections and entries the moment touches most, within ~12,000 characters.
The moment is the player's message, the last scene, his role and the last place he knows; a piece's name and tags are
matched with the retriever's word matching.

The unchanging start matters for cost: Gemini 3.1 Flash-Lite caches a repeated prompt start (about 17k tokens a call
before the codex). A first version mixed the scene's sections into the creator's order and lost the cache: 30% fewer
tokens, 38% higher cost. Gemini 3.5 Flash-Lite rarely caches, so there the saving is direct.

## Growing the world

- The memory step's `world` field: 0–2 facts about the world the newest exchange established (a place's layout, a
  group's ranks or rules, a custom, a price, lore), added under an existing entry's name or a new one.
- The director's `world` field: when the story is about to reach a place or group that matters and the codex doesn't
  describe it fully, it sets it down once in full (structure, leaders, ranks, rules, places within, customs, rivals).
- Both see "# World entries so far" (names and a line each), so they add to entries instead of repeating them. Entries
  with the same name read as one.

## Still to do

- Measure the cost on 3.1 with the core-first order once Gemini's high demand passes (2026-11-23 evening: both models
  returned 503 for minutes at a time).
- The inner mind, /askai and the director still read the whole world.

## The labeller sees every paragraph

The labeller used to see only the first 500 characters of a section. In story 48 the System panel, shop and inventory
rules sat under the TRIBULATIONS heading after a paragraph about lightning, so the section was marked "not core" and the
narrator told the player there was no System shop. Now the labeller sees the start of every paragraph (about 180
characters each, up to 1,500 per section). Sections already labelled stay as they were.
