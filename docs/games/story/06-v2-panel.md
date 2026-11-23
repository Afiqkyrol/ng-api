# The v2 panel (AI-only games)

The player asked (2026-11-24) for an ooc-style "version 2" story page for the AI-only games (`05-ai-only.md`): a side
panel that shows everything the story keeps and lets the player correct any of it by hand, as an alternative to
`/askai`. Decisions from the interview:

- AI-only games open in the v2 page automatically (`StoryView.aiOnly`); other games keep today's page.
- Everything is shown and editable, and the panel is up to date with the current turn: it is read after the memory step
  has finished (the endpoint waits for it, as `/story/status` does) and refreshed after every reply.
- The player may edit fixed facts (a person's name, sex, age, origin): they are locked against the AI, not the player.
- A Secrets tab shows what the character doesn't know: the director's plot, deal fates, people's wants and secrets.

## API

- `GET /story/panel?storyId=` returns `StoryPanel`: the sheet (date, level, counts, money, items, arts, injuries,
  places, role, goal), people (whole cards as JSON), world (codex rows), memories (scene summaries, relationships,
  threads, goal), archive records, deals (with fates), leads, what the player knows, unexplained things, and the plot.
- `POST /story/panel/edit` with `PanelEditRequest(storyId, section, id, index, action, data)`:
  - sections: `sheet`, `person`, `world`, `record`, `deal`, `leads`, `known`, `unexplained`, `plot`;
  - actions: `save` (a new row when `id` and `index` are null), `delete`, and for records `wrong` and `right` (a wrong
    record is never recalled);
  - `data` uses the field names the panel shows. People, deals and the plot are edited by laying the changed fields over
    the stored JSON, so every field can be changed without code for each one.
  - New rows the player adds carry seq 0, so rewinding a turn never takes them back.

## UI (`ng-ui/src/component/story/StoryPanelV2.tsx`)

Tabs: Sheet, People, World, Memory (archive records, plus the existing drawer for scenes, threads and goal), Deals,
Leads, Secrets, Settings (the old side panel's menu). One edit form serves every part, driven by a list of fields per
part; lists are one entry per line, a person's knowledge "fact | how", bonds "who | bond | why", and the plot's beats JSON.
