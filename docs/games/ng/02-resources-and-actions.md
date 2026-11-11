# 02 — Resources, Actions and Dice

## Resources

| Resource | Max from | At 0 | Recovery |
|---|---|---|---|
| HP | STR + VIT | **Game over** | Rest, potions, healing spells — see `12-generation-rules.md` |
| MP (= Energy) | INT | Spells can't be cast | Rest, potions — see `12-generation-rules.md` |
| Stamina | Level | Stamina actions can't be used | Rest, +20% per scene — see `12-generation-rules.md` |
| Money | — | Can't buy | Loot, quests, sales, wages |

No resource can go below 0 or above its max. Money can only change through engine-approved events — the AI cannot create it.

### Stamina costs (proposed)

| Action | Stamina |
|---|---|
| Sprint / flee | 10 |
| Dodge roll | 15 |
| Heavy attack | 20 |
| Physical skill (sword technique, etc.) | Set per skill |

## Two kinds of "no"

### 1. Blocked — the action is impossible
The engine refuses the action **before** anything happens. No dice, no cost, no turn spent. The player sees a message and can type something else.

Blocked when:
- The power has never been learned or unlocked
- Not enough MP, Stamina or Money
- Not enough affinity in the spell's element(s)
- Required item not in inventory
- A blocking status (silenced, bound, exhausted)
- Target not present, or the action breaks a story lock

Example message:
> ⚠ **You can't cast Fireball** — your character has never learned it. Fireball can be learned at the Mage Guild or from a spellbook.

> ⚠ **You can't cast Lava Field** — it costs 60 MP and you have 22 MP.

### 2. Failed — the action was possible but the roll went badly
Costs are paid, the dice are rolled, and on a failure a **second roll** decides how bad it is (minor, normal or major — see below). The AI narrates a **different outcome** from what the player intended.

> Player: *I leap across the chasm and land behind the bandit leader.*
> (Roll failed.) *Your boots hit the far edge — and the rock crumbles. You catch a root with one hand, dangling, as the bandit leader turns and smiles.*

## Action pipeline (each turn)

1. **Player input** — free text.
2. **Intent parsing** — a cheap AI call converts it into structured actions with a difficulty:
   ```json
   [{"type": "use_power", "power_id": "fireball", "target": "npc_guard_02"},
    {"type": "move", "mode": "sprint", "difficulty": "normal"}]
   ```
3. **Validation** — any blocked action stops the turn and shows the reason.
4. **Pay costs** — MP, Stamina, Money, items.
5. **Roll** — hidden dice decide each action's result.
6. **Narrate** — the narrator writes the scene from the results. It cannot change them.
7. **State extraction** — another AI call proposes other changes; the engine validates and saves.

## Hidden dice (proposed)

Every uncertain action rolls **d100** (1–100). Lower is better.

**Combat attacks** use the combat formulas in `01-core-attributes.md` (hit chance, crit chance).

**Non-combat actions** (climbing, sneaking, lockpicking — persuasion has its own rule below):

| Difficulty | Base chance |
|---|---|
| Easy | 90% |
| Normal | 70% |
| Hard | 50% |
| Very hard | 30% |
| Near impossible | 10% |

```
chance = base chance + (relevant stat − 10) × 1%      (clamped 5%–95%)
```
Relevant stat examples: climbing/jumping → AGI, forcing a door → STR, spotting a trap → LUK, recalling magic lore → INT.

### Roll 1 — success or failure
| Roll | Outcome |
|---|---|
| ≤ chance ÷ 10 | Critical success — better than intended |
| ≤ chance | Success |
| higher | Failure → go to roll 2 |

### Roll 2 — how bad the failure is
Applies to **every** action, in and out of combat. (This replaces the old "partial success" result.)

| Tier | In combat | Outside combat |
|---|---|---|
| **Minor** | Attack misses; nothing else happens | Fails, no harm done; can usually try again |
| **Normal** | Attack misses and enemies hit back | Fails with a cost: lost time, Stamina, a small Friendship drop, a noise that alerts someone |
| **Major** | Enemies hit back **plus** a complication: stumble, dropped weapon, extra durability loss, or a status effect | Fails badly with a complication: injury, guards alerted, NPC offended, item broken |

**Odds (LUK shifts them toward minor):**

| | Minor | Normal | Major |
|---|---|---|---|
| Base (LUK 0) | 50% | 35% | 15% |
| Minimum | — | 10% | 5% |

- Each LUK point moves **0.5%** from Major to Minor, until Major reaches its 5% minimum.
- After that, each LUK point moves 0.5% from Normal to Minor, until Normal reaches its 10% minimum.

| LUK | Minor | Normal | Major |
|---|---|---|---|
| 0 | 50% | 35% | 15% |
| 10 | 55% | 35% | 10% |
| 20 | 60% | 35% | 5% |
| 30 | 65% | 30% | 5% |
| 50 | 75% | 20% | 5% |
| 70+ | 85% | 10% | 5% |

Even a very lucky character always has a 5% chance of a major failure.

Fate Rewrite (starting skill) can reroll either roll — see `10-starting-skills.md`.

## Persuasion (no Charisma stat)

Persuading, bargaining, lying and intimidating don't use a stat. They depend on the relationship and how good the argument is.

```
chance = difficulty base + relationship + reputation + fame + argument   (clamped 5%–95%)
```

| Factor | Modifier (proposed) |
|---|---|
| Difficulty | Easy 90%, Normal 70%, Hard 50%, Very hard 30%, Near impossible 10% (set by how big the request is) |
| Friendship tier | Nemesis −40, Hostile −25, Wary −10, Acquaintance 0, Friend +10, Close Friend +20, Sworn Ally +30 |
| Affection tier (romance-eligible NPCs, personal requests only) | Loathing −20 … In Love +20 |
| Reputation with the NPC's faction | Hated −20 … Revered +20 |
| Fame (only if the NPC has heard of the avatar) | +0 to +10 |
| Argument quality (AI judges the player's words) | Weak −10, Decent 0, Strong +10, Excellent +20 |

A failed persuasion uses the same three failure tiers (e.g. major failure = NPC offended, Friendship drops).

## "Show calculation" button

Each turn stores its full roll breakdown. The player sees only the story, but a button reveals:

```
Fireball → Bandit Leader
  Spell base 25 + INT 18 × 2        = 61
  × Fire affinity (High)  ×1.2      = 73.2
  × Matchup (Fire vs Wind) ×1.5     = 109.8
  × Bandit's Fire resist (30 → 15%) = 93.3
  Hit: 91% − 6% evasion = 85% | Roll 42 → HIT
  Crit: 14% | Roll 63 → no crit
  Damage: 93  |  Bandit HP 140 → 47
  MP 120 → 90
```

## Economy

Three coins: copper, silver and gold.

| Coin | Value |
|---|---|
| 1 Copper (cp) | base unit |
| 1 Silver (sp) | 100 cp |
| 1 Gold (gp) | 100 sp = 10,000 cp |

Money is stored in the database as **copper** (integer) to avoid rounding errors. The UI shows it as gold / silver / copper (e.g. 1 gp 25 sp 40 cp).

**Rough value:** a laborer earns about 50–80 cp a day, or 15–25 sp a month. Most commoners rarely see a gold coin; gold is used by merchants, nobles and high-rank adventurers.

### Sample prices (proposed)

| Item / service | Price |
|---|---|
| Bread | 3 cp |
| Tavern meal | 20 cp |
| Mug of ale | 5 cp |
| Inn room, one night (cheap / decent / fine) | 40 cp / 1 sp / 5 sp |
| Dagger | 5 sp |
| Longsword | 30 sp |
| Leather armor | 20 sp |
| Steel plate armor | 3 gp |
| Minor healing potion | 50 sp |
| Basic spellbook | 1–3 gp |
| Teleport circle, one trip | 2–5 gp |
| Horse | 1 gp 50 sp |
| Small house | 20+ gp |
| Noble's mansion | 500+ gp |

## Power definition format

```json
{
  "power_id": "fireball",
  "name": "Fireball",
  "type": "spell",
  "elements": ["fire"],
  "scaling": "INT",
  "base_power": 25,
  "cost": {"mp": 30, "stamina": 0, "money": 0},
  "cooldown_turns": 2,
  "requirements": {"INT": 15, "affinity": {"fire": 21}},
  "learned_from": ["mage_guild_training", "spellbook_fireball", "level_10"],
  "description": "A ball of fire hurled at one target."
}
```
