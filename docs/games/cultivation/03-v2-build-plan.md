# Cultivation Life v2: build plan

Dec 1, 2026 · @Afiqkyrol

Cultivation Life v2 is built as a new mode on the eight building blocks, in nine phases, with nothing in today's mode changed. The first playable turn arrives at phase 4; the switch-over comes only after v2 beats today's mode on the captured-turn test set and in your own play. Approve or change this plan before any code is written.

## A turn in v2

The code settles what the player does before the narrator writes. The narrator declares what the world does, and two reads must agree before anything changes.

1. **Read the intent** (new, small call): what the player tries to do, such as pay 15 copper to Bao Hu, attack Brother Chen, go to the Black Lotus Cave, or cultivate 4 hours.
2. **The code settles it** against the blocks: is the money there, is the item his, is the place his to use? It rolls fights with today's fight code, then moves money, items and wounds as transfers.
3. **Build the narrator's brief:** the settled outcomes, each person's knowledge list from events they were present for, their names and fixed traits, and his holdings and memberships.
4. **The narrator writes** the reply, then hidden change lines for what the world did: gifts, names, who learned what, joins, moves. The lines never reach the reader.
5. **The memory step reads the reply** with a smaller form in the blocks' words: transfers, holdings, memberships, events and their kind, presence.
6. **Compare the two reads.** What both say is applied. A change only one read names gets a small yes-or-no question ("Did Elder Han give Lin Feng the Black Lotus Cave to live in, as the sect's?").
7. **Apply to the blocks** under the eleven rules. A report of an event already recorded matches it and isn't applied twice.
8. **The check:** where the story's own words (his role, the status panel) disagree with the blocks, one direct question settles it.
9. **Save** in the story's state, so rewind and undo work as now.

## Build order

Each phase ships only when its test passes. Phases 1–3 run offline on captured turns, so nothing you play changes until phase 4.

| Phase | Builds | Reuses | Must pass before the next |
| --- | --- | --- | --- |
| 1. Foundations | The eight blocks in the story's state; the event log with ids, kinds and who was present; the eleven rules as code | Story state and rewind snapshots | All 40 paper-test cases as automated tests |
| 2. The two readers | Narrator change lines; the memory step's smaller form; the compare; the yes-or-no question | The capture and replay tools | On captured turns, every fact at least as accurate as today's reader, aiming for 95% |
| 3. Things that move | Money, items, places and memberships as transfers and holdings, including the space screen's actions, the market, crafting and chat hand-overs | Money rules, market, crafting, spirit-stone boost | Copper, cave, sect-join and manual cases replay correctly |
| 4. First playable | The new mode, end to end; new stories from the existing presets; the space screen reading holdings | Space screen, presets, System drawer | A 30-turn test play on a new story with no drift between story and state |
| 5. Knowledge | Presence per scene; each person's knowledge list; the check for a line naming an event the speaker missed | Cast cards | The Mu Rong turn: no leak in 10 replays |
| 6. Names and traits | Labels, aliases, alive or dead, fixed looks; faces picked by traits | Cards, pictures, face pool | The Lady, Yan Yue and purple-hair cases |
| 7. Decide first | The intent read; fights, payments, travel and cultivation settled before the narrator writes | Fight rolls, cultivation numbers | No reply contradicts a settled outcome in replays |
| 8. Check and chat | The per-turn check; space chat on the blocks | Chat screen and its rules | The sect-join case caught by the check; a chat payment then leaving counts once |
| 9. Your playtest | You play new stories on v2 | — | Your OK; then v2 becomes the default for new stories |

## Reused or replaced

The game's own numbers and screens are kept. What's replaced is how the story's changes reach the code.

| Today's part | In v2 |
| --- | --- |
| Fight rolls and the fight line | Reused, moved before the narrator (phase 7) |
| Cultivation numbers: Qi rates, realms, breakthroughs, injuries, physiques | Reused as they are |
| Money rules, market, crafting, recipes, spirit-stone boost | Reused; every change goes through one transfer |
| Space screen, Away list, residents' routines | Reused; they read holdings and presence instead of today's place fields |
| Chat screen | Reused; hand-overs, fights and leaving become ordinary transfers and events |
| Pictures, faces, clips | Reused; the face is picked by the person's traits |
| Chapters, hidden rewards, the System | Reused; their rewards arrive as transfers |
| Rewind and undo | Reused: the blocks live in the story's state, which rewind already restores |
| The memory step's big form (today's report types: home, claimed, sect, item and the rest) | Replaced by change lines plus a smaller form in the blocks' words |
| Place fields (owner, tenant, dweller, claimed, aliases) | Replaced by holdings |
| Cards' knowledge lines | Replaced by knowledge built from events and presence |
| One-off fixes (chat payment matching, title names, sect caves, dead guests) | Retired: covered by the general rules |

Today's Cultivation Life keeps running unchanged on its own code until the switch.

## Testing

Every phase is judged on numbers from the same saved turns, so a fix can't quietly break something fixed before.

- **Paper cases as tests:** the 40 situations from the paper test become automated tests of the rules, run on every build.
- **The captured-turn set:** every story call on the server is already saved. Each bug you report becomes a case: the turn's exact input plus what should have happened ("her name is Mu Rong", "the cave is lent by the sect", "two died").
- **Scoring:** each case is replayed 3 times, because the same model answers differently each run. The score is the share of facts read right.
- **The gate:** a change ships only if no case's score drops. v2 replaces today's mode only when it scores higher on the whole set.
- **Live tests stay few:** replays use the paid key and cost cents. Test plays use new stories, never yours, and I'll say beforehand when one spends your free quota.

## AI calls and cost per turn

v2 adds one small call per turn and a few yes-or-no questions only when the two reads disagree. The memory step's form shrinks, which should offset most of that.

| Call | Today | v2 |
| --- | --- | --- |
| Intent read | — | New, small: the message and his state |
| Narrator | Yes | Yes, plus a few hidden change lines |
| Memory step | Yes, a 26,000-character instruction | Yes, a smaller form in the blocks' words |
| Yes-or-no questions | — | Only where the reads disagree; one short call each |
| Per-turn check | — | Only where the story and the blocks disagree |
| Suggestions, picture tags | Yes | Unchanged |

I haven't measured today's cost per turn on Gemini 3 Flash, which your current stories use. Phase 2 measures both modes from the usage records on the same captured turns, before anything is played. If v2 costs more than about 25% above today's, I'll come back to you before phase 4.

## Risks and open questions

| Risk or question | What I'd do |
| --- | --- |
| The two reads disagree often, so the yes-or-no questions add cost and time | Measured in phase 2; if they're frequent, the memory step's form is fixed before going further |
| Change lines make the narrator's writing worse | The replay showed no shorter prose; you judge the writing in phase 4's play |
| The turn takes longer (one more call before the narrator) | The intent read is small and starts at once; the time is measured in phase 4 |
| Your existing stories stay on today's mode | Moving a story over is a separate decision after the switch; nothing moves on its own |
| A situation the blocks can't hold turns up in play | It's kept as a note the narrator sees, logged, and becomes a test case before any design change |
