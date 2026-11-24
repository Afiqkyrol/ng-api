# AI-only stories have no director

Decided 2026-11-24, after story 51 (Her Only Disciple) chained a new threat onto the end of every reply. The player compared
it with ooc.ai and said the director "is becoming more problem than the story itself".

## How ooc.ai does it (asked through its own AskAI, 2026-11-24)

- **The creator writes a starting framework, not a plot:**
  - the core scenario;
  - the main antagonist or threat;
  - the starting people;
  - the state of the world;
  - a short-term starting goal.

  Everything except the core scenario changes with play. A goal is replaced once it's reached or dropped.
- **No plot is written in advance.** Plot grows from:
  - what the player does and what it causes;
  - what the NPCs want;
  - the state of the world.

  When the player stays passive, the world brings something to them.
- **Pacing:**
  - One main threat at a time.
  - Something new comes in only when the player's action triggers it, or once the current threat is settled.
  - A reply ends on a hook only when the moment needs one; otherwise it ends where the player acts.
- **What it sends each turn:**
  - rules;
  - the avatar;
  - long-term memories;
  - the temporary summary;
  - a one-line relationship for each NPC (who they are and what they want);
  - the goal;
  - the recent chat.

## What this means here

| Before (director) | Now (AI-only) |
|---|---|
| Director plans an arc with dated beats and hands the narrator one beat at a time | No plan. The narrator grows the story from the world, people's wants and the player, by `NARRATOR_AI_ONLY`'s "How the story moves" |
| World secrets go to the director only | The narrator sees them under `StoryPrompts.hiddenTruths`: shown only through small signs until earned, never on a timetable |
| Director fleshes out newcomers (nature, want, purpose) | The memory step gives a newcomer `personality` and `want` (`keeperPeople(true)`, `StoryCastPerson.personality/want`) |
| `/leads` and the panel's Leads come from the director | They are the open threads the player's character knows of |
| Panel shows the plot and the unexplained list | Neither, for AI-only |
| World gen writes plot lists with months | `WORLD_GEN` writes the framework (THE WORLD NOW, THE MAIN THREAT) and hidden truths with their signs; no dates |

**One switch.** `StoryServiceImpl.directorOff` forces `hiddenArc` off for any AI-only story when its extras are read. Every
director path reads `hiddenArc` from there: planning, the beat notes for the narrator, the plot event for the memory step,
and the settings switch. A saved plan such as story 51's is simply never used again. `planArc` also returns at once for an
AI-only story.

**/askai** gets the narrator's AI-only system prompt, which has no plot notes or director in it. It never gets the hidden
truths, so it can't spoil them. Its fixes (money, items, goal, people, records) change the saved state the narrator reads,
so nothing waits on a director that isn't there.

`StoryNoDirectorTest` checks that no AI-only prompt (narrator, memory step, world gen, hidden truths) mentions the
director, plot notes, a plot event or a dated plan.

## Her Only Disciple's framework (the player's interview, 2026-11-24)

- **Core scenario:** fixed in the seed. A reborn orphan, one gift, the elder.
- **Main threat:** one great threat from outside the sect, generated each game. It's far off on day one and known only by
  rumour, and it grows only as the story gives it reason.
- **Starting people:** the elder only. Everyone else is made up as the story needs them.
- **World state:** generated each game (THE WORLD NOW).
- **Starting goal:** none. The player sets their own; the memory step records a goal only once the player's character
  chooses one.
- **Hidden truths:** the narrator keeps them and lets them out slowly.

The source of the preset row is `presets/her-only-disciple.js` (goal `""`, the framework brief in `generate`).
