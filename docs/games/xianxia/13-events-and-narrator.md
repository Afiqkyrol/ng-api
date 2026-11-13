# Events and Narrator: Draft v0.1

How story events are written, how the engine runs them, and what the AI narrator does. The core loop is in `00-overview.md`. All numbers are placeholders.

## Player input

- **The player chooses from menus:** actions (`00-overview.md`, The core loop), event choices, fight actions.
- There's **no free-text input**, so there's no intent parser to pay for, results are predictable, and the AI can't be talked into breaking rules. Free text may come later.

## Event templates

Events are JSON files in `src/main/resources/games/xianxia/events/`, one file per region plus shared files per tier.

```json
{
  "id": "riverbend.drowning_child",
  "tags": { "regions": ["riverbend_town"], "tiers": [1] },
  "conditions": { "maxRealm": 2, "notFlags": ["riverbend.drowning_child.done"] },
  "weight": 10,
  "roles": { "mother": { "kind": "mortal", "gender": "female" } },
  "summary": "A child has fallen into the river by the docks. {mother} screams for help; the current is strong.",
  "choices": [
    {
      "id": "dive",
      "label": "Dive in after the child",
      "check": { "stat": "physique", "kind": "share", "target": 0.20 },
      "success": { "karma": 3, "standing": { "green_reed_sect": 2 }, "npcFact": { "mother": "owes_you" }, "flags": ["riverbend.drowning_child.done"] },
      "failure": { "injury": "light", "karma": 1, "flags": ["riverbend.drowning_child.done"] }
    },
    {
      "id": "qi",
      "label": "Pull the child out with Qi",
      "requires": { "rootMin": { "qi": 3 } },
      "success": { "karma": 3, "npcFact": { "mother": "owes_you" }, "flags": ["riverbend.drowning_child.done"] }
    },
    { "id": "walk", "label": "Walk on", "success": { "karma": -1, "flags": ["riverbend.drowning_child.done"] } }
  ]
}
```

| Field | Meaning |
|---|---|
| `tags` | Where the event can happen: regions, tiers, or location kinds (`town`, `ruin`, `cave`) |
| `conditions` | Realm range, root levels, karma range, standing, origin, sect, flags present or absent, age |
| `weight` | How likely it is against the other events that fit |
| `roles` | NPCs the event needs. The engine fills each role with an existing NPC who fits (a rival, your master) or generates a new one (`15-npcs.md`) |
| `summary` | A short hand-written account of the scene. The narrator expands it; the plain-text fallback shows it as is |
| `choices` | What the player can do. `requires` hides a choice the player can't take |
| `check` | Optional. Kinds: a **stat share** against a target, a **Dao Heart check** (`03-realms-and-levels.md`), a **Fortune roll**, or a **crafting roll** (`10-crafting.md`) |
| `success` / `failure` | Outcomes (below). A choice without a check always succeeds |

**Outcomes:**
- cultivation (in days of meditation, `06-progression.md`);
- items, spirit stones, materials, manuals;
- a **fight**: an enemy group or a named NPC; the outcome can branch on win, loss and flee;
- standing and karma changes (`11-sects-and-factions.md`);
- an injury;
- NPC facts (below);
- flags;
- a **follow-up event**, now or after some days (chains).

**Checks:** a stat-share check succeeds with chance 50% + 100% × (your share − the target), limited to 5–95%, so a check is never certain.

## How many events

| Pool | First version |
|---|---|
| Each tier 1 region | About 10 |
| Each tier 2–6 region | About 6 |
| Shared per tier | 5–8 (wandering merchants, rogue cultivators, a beast in trouble) |
| Chains | 3–4 longer stories per continent (a sect's lost disciple, a demonic plot in the mine) |

- **Repeats:** an event sets a flag so it doesn't happen twice, unless it's marked repeatable (a merchant, a bandit ambush).
- Between lives, flags tied to the old life clear; world flags (a ruin emptied, a sect fallen) stay.

## When the AI is called

**Only for scenes that matter:**

| Scene | AI | Plain text |
|---|---|---|
| Event (choice made, outcome known) | Yes | The summary and the outcome |
| Elite, boss or death fight | A short scene after the fight | The fight log |
| Normal fight | No | The fight log |
| Major breakthrough, tribulation, death, reincarnation | Yes | A fixed line per result |
| Meeting a named NPC | Yes | The NPC's card line |
| Meditating, travelling, crafting, trading, resting | No | A short engine line ("You meditate for 12 days. +1,240 cultivation.") |

That keeps the cost per day of play low.

The AI is also called once when exploring discovers a new place; it writes the place's card, not its numbers (`21-ai-discovery.md`).

## What the narrator receives

| Part | Content | Cached |
|---|---|---|
| Rules prompt | The narrator rules below and the world's tone | Yes |
| Character card | Name, age, realms, branches, origin, karma, injuries, notable items | Partly |
| NPC cards | For each NPC in the scene: name, realm, faction, personality, facts about the player | No |
| Region card | The region, its controller, the location | Partly |
| Recent scenes | A short summary of the last 2 scenes | No |
| Engine result | The event summary, the choice, the check result and the outcomes, as structured data | No |

**Target:** about 2–4k input tokens and 150–400 words of output per scene.

## Model

- **The same setup as ng's game mode:** Gemini 3.1 Flash-Lite with the quota fallback, behind the same provider config.
- No better model for big moments for now; changing models is the owner's call.

## Narrator rules (system prompt draft)

- Write in English, second person, in a xianxia tone, with the genre's terms (dantian, meridians, spirit stones, senior brother).
- Narrate exactly the engine result. Never change an outcome.
- Never add items, stones, cultivation, stats, injuries or deaths that aren't in the result.
- Never speak or act for the player beyond the choice they made.
- NPCs act according to their cards and facts: a grudge shows, a debt is remembered.
- Never name a technique the character doesn't have.
- Violence is allowed; nothing sexual.
- End each scene at a point where the player can act.
- If the AI fails or times out, the game shows the plain text instead.

## As built (milestone 7)

- **On request, after the result.** Every action returns its scenes in plain text at once. Scenes the narrator writes are marked `narratable`: an event's outcome (`CHOICE`), a major breakthrough, a death, an elite fight. The UI asks `POST /xianxia/worlds/narrate` for each new one and swaps the prose in when it arrives (it can take 1–10 seconds, sometimes 30+). The narration is kept beside the plain text (`dt_xx_scene.narration`); a failed call leaves the plain text and costs nothing more. Each browser can turn the narrator off.
- **Model:** game mode's provider through ng's `AiService.write` (today Gemini 3.1 Flash-Lite with its quota fallback; the Anthropic fast model if `app.ai.game.provider` is `anthropic`). Each call is saved to `dt_xx_ai_usage`; `GET /xianxia/worlds/usage` sums a world's.
- **The prompt** (`world/narrate/Narrator`): the rules above and the voice of `20-setting-and-tone.md` (which wins on length: 2–4 sentences, up to 6, at most 120 words), then the character card, the region, the event's NPCs with their facts, the two scenes before (as context only), the event's setup and the exact engine line, with UI hints and check numbers taken out.
- **Fights inside events:** a choice that starts a fight is narrated up to the moment it begins, without a winner; the outcome after the fight is narrated as an aftermath, told how the fight ended. Without this the narrator wrote fights it hadn't seen, and once had the player win one they lost.
- **Measured** (`NarratorLiveTest`, 24 scenes on 15 November 2026): about 800 tokens in and 105 out per scene, **$0.00035 a scene**. At 60–100 narrated scenes in an evening's play that's $0.02–0.04.

## NPC facts (no AI)

- The engine writes facts about the player on NPC records from outcomes: `met`, `owes_you`, `you_owe`, `grudge`, `sworn_enemy`, `friend`, `master`, `disciple`, `killed_by_you` (on their family or sect).
- There's no AI state extractor, unlike ng: facts come only from outcomes, so they cost nothing and can't go wrong.
- The narrator reads them from the NPC cards; events read them in `conditions`.

## As built (milestone 5)

- **Files:** `events/index.json` lists the files; each holds `{ "events": [...] }`. Loading checks them: unique ids, every `next` and `followUp` known, every fight's template in the bestiary, every `{role}` in a text defined, a failure for every check.
- **Fields beyond the example:** `repeatable` with `cooldown` days (otherwise once per life), `worldOnce`, `followUp: true` (only as a follow-up or a chain step, never from exploring). Conditions and `requires` take `minRealm`, `maxRealm`, `rootMin`, `branchMin`, `flags`, `notFlags`, `countMin`, `karmaMin`/`Max`, `origins`, `sect` (an id, `any` or `none`), `standingMin`, `items`, `stones` (× D), `rootGradeMin`/`Max`, and `any` (a list, one must hold).
- **Outcomes:** `text`, `cult` (cycles, no calendar time), `stones` (× D(level); negative pays), `items`, `karma`, `standing`, `stats` (Dao Heart +1), `injury`, `days`, `flags` (`world:` in front outlives the life), `clearFlags`, `count`, `facts` (on a role's NPC), `joinSect`, `manuals`, `focus`, `region`, `fight` (template, count, name, elite, `hurt`, then `win`/`lose`/`flee` outcomes), `next` (opens now; skipped when its conditions don't hold), `followUp` (comes back 'min–max' days later, the next time you explore, with the same NPCs).
- **When events happen:** an exploring day that rolls Discovery, Meeting or Story opens an event that fits (weighted), or is a quiet day when none does; a due follow-up comes first. Every life opens with its origin's opening event (`events/openings.json`).
- **Checks:** the stat-share formula above, shown to the player as "Divine Sense check, about 47%".
- **NPC roles** are filled with named NPCs: a fixed one by its `key` (Hunter Bai is always the same man), or a new one with a generated name; a role with a `name` but no key is a title ("Lin Feng, the guild clerk,"). A chain's next step or a follow-up keeps the same people.

## Open questions

- A tool to check event files (ids, flags, roles) when the game loads.
- Whether event summaries need several variants so repeated events read differently.
- Free-text input later, and what it would be allowed to do.
