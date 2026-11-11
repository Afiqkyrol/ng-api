# 10 — Starting OP Skills

At character creation the player chooses **1 of these 8** overpowered skills. It's the protagonist's isekai gift.

Each skill has clear limits (cost, uses per day, requirements or caps) so the engine can enforce it and it stays fun without breaking the story.

## Skill levels (proposed)

Starting skills have 5 levels and grow with the avatar's level:

| Skill level | Avatar level |
|---|---|
| 1 | Start |
| 2 | 10 |
| 3 | 25 |
| 4 | 45 |
| 5 | 70 |

Uses per day reset when the avatar rests overnight (in-game day).

---

## 1. Time Stop
**Element:** Time · **Type:** Active

Freezes time for everyone except the avatar for a number of actions. Actions taken during the stop need **no dice** and always succeed. Damage dealt during the stop lands all at once when time resumes.

| Level | Duration | Uses/day | MP cost |
|---|---|---|---|
| 1 | 1 action | 1 | 60 |
| 2 | 2 actions | 1 | 80 |
| 3 | 3 actions | 1 | 100 |
| 4 | 4 actions | 2 | 120 |
| 5 | 5 actions | 2 | 150 |

**Limits:**
- Targets with Time affinity ≥ 80 and bosses are only partly frozen (half duration, rounded down).
- Cannot rewrite things already established as facts (e.g. undo a death that already happened).

**Bonus:** Grants Time affinity 30 at the start.

---

## 2. Appraisal Eye
**Type:** Passive + Active

Reveals information about people, monsters and objects. Basic info is passive; a deep appraisal costs 5 MP.

| Level | Reveals |
|---|---|
| 1 | Name, level, HP |
| 2 | Stats, equipment, item value and rarity |
| 3 | Element affinities, weaknesses, resistances; hidden traps and items |
| 4 | Your success chance before you act; detects lies |
| 5 | NPC Friendship and Affection values; hidden stats and secrets |

**Limits:** Targets 20+ levels above the avatar show "???" for most fields.

---

## 3. Skill Copy
**Type:** Passive

Learn any spell or skill after seeing it used once in a scene.

| Level | Copied skill slots |
|---|---|
| 1 | 3 |
| 2 | 5 |
| 3 | 7 |
| 4 | 10 |
| 5 | 15 |

**Limits:**
- The avatar must still meet the skill's stat and element affinity requirements to **use** it. Skills copied without meeting them are stored but locked.
- Cannot copy other starting OP skills or unique story powers.
- Slots are full → the player must forget a copied skill to copy a new one.

---

## 4. Fate Rewrite
**Type:** Active

Reroll a dice roll. Uses no MP. Each use spends one daily reroll and can target either roll:
- **Roll 1** — reroll a failure to try for a success.
- **Roll 2** — reroll the failure tier, e.g. to turn a major failure into a normal or minor one.

| Level | Rerolls/day | Extra |
|---|---|---|
| 1 | 1 | — |
| 2 | 1 | — |
| 3 | 2 | — |
| 4 | 2 | Can reroll an enemy's hit on the avatar |
| 5 | 3 | Reroll takes the better of two new rolls |

**Limits:** A rerolled result can't be rerolled again.

---

## 5. Elemental Sovereign
**Type:** Passive

Starts with affinity **10 (Low)** in all 9 elements. All element affinity grows **twice as fast**.

| Level | Extra |
|---|---|
| 1 | Low affinity in all 9 elements |
| 2 | Combination spells require 15 affinity instead of 21 |
| 3 | +10% spell power for combination spells |
| 4 | Elemental resistance cap raised from 50% to 60% |
| 5 | Can cast three-element spells (need 51+ in all three) |

**Why:** The only route to all 36 combination spells. Weak at first, strongest mage path in the long run.

---

## 6. Devour
**Type:** Passive

Defeated monsters can give permanent stat gains and, rarely, one of their skills.

| Level | Stat gain chance | Skill gain chance |
|---|---|---|
| 1 | 10% | 1% |
| 2 | 12% | 2% |
| 3 | 15% | 3% |
| 4 | 18% | 4% |
| 5 | 20% | 5% |

**Limits:**
- Stat gained matches the monster (e.g. ogre → STR, wolf → AGI).
- Max +5 total stat gain per monster species, to stop endless farming.
- Skill requirements still apply to use a devoured skill.

---

## 7. Undying
**Type:** Passive

Once per day, a fatal hit leaves the avatar at **1 HP** instead of game over. Heals quickly outside combat.

| Level | Survives fatal hits/day | Out-of-combat regen | Extra |
|---|---|---|---|
| 1 | 1 | +10% Max HP per scene | — |
| 2 | 1 | +15% | — |
| 3 | 1 | +20% | Also cures status effects when triggered |
| 4 | 2 | +25% | — |
| 5 | 2 | +30% | Restores 30% HP when triggered instead of 1 HP |

**Limits:** Only triggers on HP damage; doesn't help against being captured, cursed, or other non-damage defeats.

---

## 8. Monster Sovereign
**Type:** Active

Defeated monsters can be tamed as summons or companions. Taming is a dice roll — harder for stronger monsters.

| Level | Max tamed monsters | Taming bonus |
|---|---|---|
| 1 | 1 | +0% |
| 2 | 2 | +5% |
| 3 | 3 | +10% |
| 4 | 5 | +15% |
| 5 | 8 | +20% |

**Limits:**
- Cannot tame bosses, unique beings or intelligent races (humans, elves, etc.).
- Tamed monsters keep their own stats and level, and use the Friendship meter for loyalty.
- Monsters stronger than the avatar may disobey on a failed roll.

---

## Definition format (example)

```json
{
  "power_id": "time_stop",
  "name": "Time Stop",
  "type": "starting_unique",
  "elements": ["time"],
  "activation": "active",
  "levels": [
    {"level": 1, "duration_actions": 1, "uses_per_day": 1, "cost": {"mp": 60}},
    {"level": 2, "duration_actions": 2, "uses_per_day": 1, "cost": {"mp": 80}},
    {"level": 3, "duration_actions": 3, "uses_per_day": 1, "cost": {"mp": 100}},
    {"level": 4, "duration_actions": 4, "uses_per_day": 2, "cost": {"mp": 120}},
    {"level": 5, "duration_actions": 5, "uses_per_day": 2, "cost": {"mp": 150}}
  ],
  "grants_affinity": {"time": 30},
  "rules": ["no_dice_during_stop", "damage_on_resume", "partial_vs_time80_and_bosses",
            "cannot_rewrite_established_facts"]
}
```

## Rules (proposed)
- The avatar never gets a second starting skill.
- Other rift travelers can exist, and some villains may have OP skills of their own (AI decides, rare).
- Time Stop level-1 cost lowered to 60 MP so a starting avatar can use it.
