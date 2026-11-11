# 05 — AI Narrator

## Model roles (proposed)

| Role | Job | Model (proposed) |
|---|---|---|
| Intent parser | Player text → structured actions + difficulty | Haiku 5.5 |
| Story planner | Keeps the hidden story plan (long-running plot threads) and decides when to advance a thread | Sonnet 5.5, run every ~20 turns |
| World builder | Registers anything new the narrator creates (NPCs, places, factions, items, quests, monsters, spells, status effects) by filling the templates in `12-generation-rules.md` | Small/cheap |
| Narrator | Writes the scene from engine results | **Hybrid:** Haiku 5.5 for everyday scenes; Sonnet 5.5 when the engine flags a big moment (prologue, boss fight, romance milestone, companion/partner death, story-thread climax) |
| State extractor | Proposes state changes from the scene | Small/cheap |
| Consistency checker (optional) | Checks scene against state and canon | Small/cheap |

## Turn flow

```
player input
   → intent parser
   → engine validation ──(blocked)──→ show reason, player retypes (no turn spent)
   → pay costs + hidden dice rolls
   → narrator (uses story plan notes)
   → world builder (registers anything new)
   → state extractor
   → engine validation → save to DB + logs
   → [optional] consistency check → regenerate if it fails
```

## What the narrator receives each turn

1. **System rules** (fixed, cached)
2. **World canon** — relevant `lore_entries` and registered NPCs, places and factions (genre frame from `13-setting-and-genre.md`, cached)
3. **Story plan note** — active plot threads and any hint to develop one this scene
4. **Avatar sheet** — appearance, level, attributes, HP/MP/Stamina/Money, known powers, affinities, equipment
5. **NPCs in scene** — personality, Friendship tier, Affection tier (if eligible), romance status, what they know, relationships to each other
6. **Story summary** + relevant `story_facts`
7. **Last 3–5 turns** verbatim
8. **Engine results** — each action's outcome (critical success / success / minor, normal or major failure)
9. **Player input**

Target size: ~4,000–10,000 input tokens per turn. Output: ~600–1,200 tokens.

## Narrator rules (system prompt draft)

- Write in English, second person, isekai fantasy tone.
- Narrate exactly the engine results. Never change an outcome.
- On a **failure**, show a different outcome from the player's intent — a complication, not a dead end.
- Match the failure tier: **minor** = harmless miss, **normal** = miss with a cost or counterattack, **major** = counterattack plus a complication.
- Never give money, items, powers, XP or stats that are not in the engine results.
- Never let the avatar use a power not in their known powers.
- NPC behavior must match their relationship tiers and what they know.
- Never act or speak for the avatar beyond the player's input.
- Never contradict canon or established facts.
- Develop the story plan's threads naturally; let the player's actions change, speed up or end them.
- Any new NPC, place, faction, item or quest must be described clearly enough for the world builder to register it.
- Never kill a named NPC, companion or partner unless it results from the player's actions or a failed roll in the engine results.
- Romance and intimacy only between adults; intimate scenes fade to black. Graphic violence is allowed.
- End each scene at a point where the player can act.

## State extractor output (proposed JSON)

```json
{
  "relationship_changes": [
    {"subject": "avatar", "target": 12, "meter": "friendship", "delta": 5,
     "event_size": "minor", "reason": "Avatar defended her in the tavern"}
  ],
  "npc_relationship_changes": [],
  "npc_learns": [{"npc_id": 7, "fact": "Avatar kissed Lyra at the festival"}],
  "items_gained": [],
  "items_lost": [],
  "money_change_cp": {"delta": 0, "source": null},
  "xp_gain": {"amount": 0, "source": null},
  "new_facts": ["The tavern owner owes the avatar a favor"],
  "location_change": null,
  "time_passed_minutes": 15,
  "flags": {}
}
```

The engine rejects anything not allowed (money with no valid source, affection on ineligible NPCs, XP beyond the source's limit), clamps values, and logs everything.
