# AI-only stories

The player's direction (2026-11-24): story mode runs purely on the AI and the database with retrieval (RAG), not on code
game rules. When something goes wrong it is fixed in play through `/askai`, not by fix-deploy cycles.

The player's decisions:

1. Randomness (the daily spin, luck): fully AI. The AI rolls by the world's own spin rules.
2. Number accuracy: `/askai` only; no auditor.
3. Unheard names and secrets: rules the AI follows, not code that hides them.
4. New games only. Existing games keep the code rules.

## How a story becomes AI-only

A custom preset whose content has `"aiOnly": true` starts AI-only games (`StoryPresetStore.aiOnly`); the game keeps the
flag in `dt_story.ai_only` (V45), and a branch copies it. "Echoes of the Turning Wheel II" is the first: the same world as
the original, AI-only.

## What the code still does (plumbing)

Saving and loading, the archive and its retriever (`03-archive.md`), the world codex (`04-world-codex.md`), the cards
(`01-npc-registry.md`), the director's timing, rewind and branch snapshots, `/stat`, `/askai` and its fixes, `/leads`
(a view of the director's list), and the key and model fallback.

## What the code no longer does in an AI-only story

- Counting: Qi Points, contribution, money, practice days, study days, breakthrough costs and requirements, rates.
- Guards: method reach, one breakthrough a day, training once a day, the breakthrough panel parse, learned arts kept.
- The daily spin: rolled by the code; now by the AI (`/spin` becomes an instruction to roll by the world's rules).
- Time: NPCs growing levels by the calendar.
- Notes beside the message: rank, power, breakthrough, arts, study, date, pace, deals, cause, lost items, purse, growth,
  calendar, shop and missions, who senses whom, concealment. Only the people here and what is recalled remain.
- Deals: the director's fates are taken as given (no cause, spacing or strain checks).
- Plot: the director's plan as given (no locking).
- Names: unheard names are no longer replaced by code; the narrator's rule says never to write them.

## What the AI is told instead

- The narrator: `StoryPrompts.NARRATOR_AI_ONLY`. Check every message against the Status and the world's rules; show every
  count that changes with its sum; keep the calendar; keep people to their cards; never write an unheard name.
- The memory step: `StoryPrompts.KEEPER_AI_ONLY`. Keep the sheet by the world's rules, never below zero, never a change
  the scene didn't show; a record of kind "count" with each sum, and of kind "error" when the reply broke a rule.

## The model comparison

The same 10 messages on four new AI-only games: Gemini 3.5 Flash-Lite, Gemini 3 Flash (`gemini-3-flash-preview`), Gemini
3.5 Flash and Gemini 3.6 Flash, on the server with the paid key. Per turn: cost from `dt_ai_usage`, and errors (wrong
sums, broken world rules, contradictions, leaked unheard names or secrets, failed turns).

Prices per million tokens (input / output): 3.5 Flash-Lite 0.30 / 2.50; 3 Flash 0.50 / 3.00; 3.5 Flash 1.50 / 9.00;
3.6 Flash 0.75 / 3.75. The Flash models are never a fallback for another model; Flash-Lite stories fall back only to the
other Flash-Lite.

## Corrections reach the next turn

`/askai` turns are left out of the narrator's history, so a fix it made (story 48: Saved Spins 0 → 1) was overruled on the
next turn by the narrator's own earlier reply, and the memory step wrote the old number back. Now the next story turn
tells both the narrator and the memory step what the player corrected: the "Fixed:" lines of `/askai` answers since the
last story reply, and the edits made in the v2 panel (kept as `panel-note` entries until a memory step has run). It
applies to code-mode stories as well.
