# Game Design Docs — Draft v0.4

## Game overview

| | |
|---|---|
| **Genre** | Isekai fantasy — adventure, magic |
| **Setting** | Fantasy world with a magic system, adventurers and guilds, kingdoms and royalty, cults |
| **Story** | Fixed protagonist who falls through a rift; the player customizes name, sex and appearance |
| **World** | Open world. Only the prologue is fixed; after that the AI narrator drives the story, like OOC |
| **Combat** | Narrative, with hidden dice rolls. Numbers visible on demand ("Show calculation" button) |
| **Death** | 0 HP = game over |
| **Platform** | Browser |
| **Language** | English only |
| **Media** | Text only (images maybe later) |

**Core idea:** the game engine — not the AI — owns the truth (stats, money, powers, relationships, story progress). The AI narrates within what the engine allows. This fixes the inconsistency problem in apps like OOC.

> Numbers marked **[TBD]** or "proposed" are placeholders to tune later.

## Files

| File | What it covers |
|---|---|
| `01-core-attributes.md` | The 6 combat stats, Stamina, and all combat formulas |
| `02-resources-and-actions.md` | HP, MP, Stamina, Money; blocked vs. failed actions; dice rolls; economy |
| `03-relationships.md` | Friendship and Affection, romance, marriage, companions, jealousy, NPC-to-NPC relationships |
| `04-database.md` | Database tables for saving all state |
| `05-ai-narrator.md` | How the AI is prompted each turn and how its output is validated |
| `06-open-questions.md` | Answered decisions and remaining questions |
| `07-elements.md` | 9 elements, affinity, matchups, elemental resistance, 36 combinations |
| `08-progression.md` | Levels, XP, stat growth, artifacts, potions, learning powers |
| `09-story-and-world.md` | Premise, AI-driven story, opening scene, guild, map, game over |
| `11-equipment-factions-quests.md` | Equipment slots and durability, reputation, quests, fleeing, companions, saving |
| `13-setting-and-genre.md` | Genre guide: isekai conventions, the world, peoples, guilds, dungeons, monsters, factions, writing style |
| `12-generation-rules.md` | Templates and rules for AI-generated status effects, monsters, NPCs, spells, skills, recovery and time |
| `10-starting-skills.md` | The 8 overpowered starting skills (player picks 1) |

## Core principles

1. **Engine is the source of truth.** All state lives in the database. The AI reads it; it never changes it directly.
2. **Impossible actions are blocked.** If the avatar hasn't learned a spell, lacks MP, Stamina or money, the action is refused before anything happens, with the reason shown.
3. **Possible actions can still fail.** Valid actions are resolved with hidden dice rolls; on a failed roll the AI narrates a different outcome from what the player intended.
4. **The AI proposes, the engine decides.** After each scene, the AI suggests state changes as structured data. The engine checks, clamps, logs and saves them.
5. **AI creates, engine remembers.** The AI invents the story, NPCs, places and quests; the engine registers each one immediately so it can never be forgotten or contradicted.
