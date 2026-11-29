# Chapters the player chooses (OOC v2)

Decided 2026-11-29. The player said every OOC v2 story got boring after a short while. They want to stay excited "arc by
arc", but without the plot rushing in, which is what the director (08-no-director.md) did. They also rewound the 27 Nov
clocks, because time alone moved the plot forward.

## The player's choices

- **The world offers, it never pushes.** There are up to 3 openings: contests, chances, requests, mysteries, matters of the
  heart or of standing. Each is told once, lightly, and listed in the panel's Leads tab. An opening with a date that passes
  without the player leaves as one-time news ("who won").
- **Taking one** (committing in the story, never just asking) starts a chapter. A writer call sets it down once as 5 acts:
  build-up, complication, turn, climax and aftermath, plus a hidden truth.
- **It moves only on exchanges spent on it.** The memory step reports `chapter.worked` and `actDone`. An act takes 2 to 6
  such exchanges (the aftermath takes 1 or more), so a chapter runs about 15–25.
- **Dated chapters keep their date.** On the day, the chapter jumps to the climax. If the player spends no exchange on it
  within 2 days after, it's missed and becomes news.
- **The narrator sees only the act in play,** and only when the last exchange worked on it, the message speaks of it, or its
  day is here. The truth is shown from the climax on. The aftermath ends with "— End of Chapter N: title —".
- **Stakes rise by chapter number.** The world's great threat never appears before chapter 3.

## Code

- `StoryChapters`: all the rules. Tested in `StoryChaptersTest`.
- State: `Ledger.chapters`, so rewinds and branches keep it in step.
- Prompts: `StoryPrompts.KEEPER_CHAPTERS`, `OPENINGS_WRITER` and `CHAPTER_WRITER`.
- Wiring in `StoryServiceImpl`:
  - `aiOnlyNotes` adds the narrator's note;
  - `keepMemory` adds the memory step's input and applies its report;
  - `writeChapters` runs the writer calls after the memory step, on the story's own model.
