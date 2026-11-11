# 09 — Story and World

## Premise
Isekai fantasy. The protagonist **falls through a rift** into a fantasy world of magic, adventurers' guilds, kingdoms, royalty and cults. They understand the local language, and arrive **empty-handed** — no weapon, no money, no equipment.

The player customizes the avatar's name, sex and appearance at the start. The avatar can't be changed afterward.

## How the story works

Only the **prologue is fixed**. After that, the story is **AI-driven**, like OOC: the narrator creates plots, NPCs, factions, quests and places as the player explores. There is no fixed linear storyline.

The engine still keeps everything consistent:
- Every NPC, place, faction, item and quest the AI creates is **registered in the database** the moment it appears, and reused from there.
- The AI keeps a hidden **story plan**: a few long-running plot threads (a rising cult, a royal succession crisis, a mystery about the rift) that it develops over time, so the story builds toward something instead of wandering. Threads can start, grow, resolve or die based on the player's actions.
- Established facts can't be contradicted, even by the AI that invented them.

## Opening scene (prologue)

The protagonist falls through the rift and lands right in front of an **adventurer party of 4 women** fighting **3 High Orcs**. The party is struggling and losing. The avatar has no weapon.

The AI decides the details:
- The 4 party members: names, roles, personalities, elements, levels
- The location
- What happens if the player runs away (party dies, survives injured, gets captured…)

The engine registers the 4 party members at the start. All of them are adults and romance options (see `03-relationships.md`).

```json
{
  "event_id": "prologue_high_orc_ambush",
  "trigger": {"on_game_start": true},
  "enemies": [{"monster_id": "high_orc", "count": 3}],
  "npcs_present": ["party_member_1", "party_member_2", "party_member_3", "party_member_4"],
  "avatar_equipment": "none",
  "outcome": "decided by dice and the AI narrator"
}
```

After the prologue, the world is open.

## No ending
The game **goes on forever**. The story planner keeps creating new threads as old ones resolve.

## Deaths in the story
Major NPCs, companions and partners can die, but **only as a result of the player's actions or failed rolls**. The AI never kills an important character on its own. (Background deaths that are part of world events — a war, a plague — can happen to unnamed or minor NPCs.)

## Adventurer's Guild (proposed)

| Rank | Typical quests | Reward per quest | Rank-up |
|---|---|---|---|
| F | Herb gathering, pest control | 20–80 cp | Start |
| E | Escort, small monsters | 1–5 sp | 5 quests, level 5 |
| D | Bandits, dungeon floors | 5–20 sp | 10 quests, level 12 |
| C | Dangerous monsters | 20–100 sp | 15 quests, level 22, promotion quest |
| B | Large threats, nobles' requests | 1–5 gp | 20 quests, level 35, promotion quest |
| A | Kingdom-level threats | 5–20 gp | 30 quests, level 50, promotion quest |
| S | Legendary | 20+ gp | Major deed recognized by a kingdom |

AI-generated quest rewards are capped by the quest's rank.

## Factions
Starting archetypes: kingdoms and royalty, the Adventurers' Guild, magic institutions, cults. The AI can create new factions that fit the world; each is registered with a reputation meter (see `11-equipment-factions-quests.md`).

## Map and time
- The AI creates regions, cities and dungeons as the player discovers them; each is registered with a level band (e.g. "Greenwood 1–5") **[proposed]**.
- An in-game day counter advances with travel, rest and training.
- Day/night matters: shops and guilds close at night; some monsters appear only at night **[proposed]**.
- Fast travel: paid teleport circles between visited cities, carriages (cheaper, takes days), and later Space magic **[proposed]**.

## Game over
0 HP = game over. The player reloads a save. Dice stay random after reloading.
