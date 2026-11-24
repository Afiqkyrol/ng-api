# Generated worlds (Her Only Disciple)

The player dropped Turning Wheel on 2026-11-24: every Echoes II game had the same sect, people and plot, because its world
text was a fully written script. They asked for a new story whose starting point can stay the same while the world, its
people and its plots are new every game, listed in a new "OOC-style v2" section of the homepage.

## Data, not code

A story opts in through its preset content (all read by `StoryPresetStore.Extras`):

- `aiOnly`: run by the AI and the database only (`05-ai-only.md`). These stories are listed under OOC-style v2.
- `model`: the model its games start on.
- `narration: "third"`: the narrator writes in the third person and the past tense, like a novel
  (`StoryPrompts.narrator`).
- `choices`: cards on the new game screen (title, description, and the text it adds to the world, which the page never
  shows). One must be picked when there are any; its title becomes the hero's power.
- `generate`: the brief for the world builder. When present, the creator's prompt is only the fixed seed.

The story writer's Save keeps these keys (`StoryWriterServiceImpl.keepExtras`).

## New Play

1. One call (`StoryPrompts.WORLD_GEN`) gets the seed, the player's choice, the brief and six random inspiration words (so
   two games from one seed don't land on the same ideas), and returns `world` (sections under CAPITAL headings, only what
   someone living there could know) and `secrets` (director only).
2. `premise` holds the chosen gift's text and the generated world; `premiseOf` reads the seed as it is now, then that.
   `world_secrets` (V46) holds the secrets; the director reads them after the creator's, and the v2 panel's Secrets tab
   shows and edits them. They never reach the narrator, and panel notes skip director-only parts and fields.
3. The narrator writes the opening from the preset's prologue, read as a brief, not shown as text.
4. From there it is an ordinary AI-only game: the codex splits the whole world, the cast is read from it, the director
   plans from it.

Local tests (2026-11-24): New Play took 24 to 72 seconds on Gemini 3 Flash; nginx and the UI proxy allow 300.

## The story

`presets/her-only-disciple.js` builds the content: an orphan scavenger with a modern soul, five skills (Time Stop,
Devourer, Comprehension, Pocket World, Eyes of Truth), each with its own unique root and a woman elder of a different hall
who comes for him; a minor sect topping out at Golden Core with small plots only; bigger stories from the wider world;
light numbers; player-led pacing; no System.
