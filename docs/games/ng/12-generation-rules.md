# 12 — Generation Templates and Rules

The AI can create status effects, monsters, NPCs, spells, skills, recovery situations and time passage. It must **fill a template**, and the engine **checks it against the rules** below before saving it. Anything outside the rules is clamped or rejected.

```
AI fills template → engine validates (budgets, caps, required fields) → clamp/reject → register in DB → usable
```

All numbers are proposed defaults.

---

## 1. Status effects

### Template
```json
{
  "status_id": "burn",
  "name": "Burn",
  "category": "damage_over_time | control | debuff | buff",
  "element": "fire",
  "duration_turns": 3,
  "effect": {
    "damage_per_turn_pct_max_hp": 4,
    "stat_modifiers": {"AGI": -10},
    "blocks": ["cast_spells"]
  },
  "stacking": "refresh | stack_up_to_3 | none",
  "cures": ["water_spell", "item:burn_salve", "rest"],
  "resisted_by": "fire affinity"
}
```

### Rules
| Rule | Limit |
|---|---|
| Duration | 1–5 turns (time-based effects like a curse: max 3 in-game days) |
| Damage over time | Max 5% Max HP per turn (10% if from a boss or ultimate spell) |
| Stat penalties | Max −30% of a stat |
| Hard control (can't act: freeze, paralysis, petrify, sleep) | Max 2 turns on the avatar; bosses take half duration |
| Cure | Every effect must have at least one cure |
| Element | If caused by an element, the effect must fit it (Fire → burn, not freeze) |
| Resistance | Defender's affinity in that element reduces the chance to be affected (same as elemental resistance) |

### Anchor effects (examples the AI should match in strength)
| Effect | Category | Element | Effect | Duration |
|---|---|---|---|---|
| Burn | DoT | Fire | 4% HP/turn | 3 |
| Poison | DoT | Dark/Wind | 3% HP/turn | 5 |
| Bleed | DoT | Physical | 3% HP/turn, worse if moving | 3 |
| Freeze | Control | Ice | Can't act | 1 |
| Paralysis | Control | Thunder | 50% chance to lose each action | 2 |
| Blind | Debuff | Light/Sand/Steam | Accuracy −30% | 2 |
| Silence | Debuff | Space/Wind | Can't cast spells | 2 |
| Slow | Debuff | Time/Ice | AGI −30% | 3 |
| Fear | Debuff | Dark | Attack −20%, may flee | 2 |
| Petrify | Control | Earth+Time | Can't act, armor ×2 | 2 |

---

## 2. Entities (monsters, NPCs)

### Stat budget
Every combat entity gets attribute points from its level and rank, the same scale as the avatar (avatar: 60 points at level 1, +3 per level).

```
attribute points = 60 + (level − 1) × 3
```

| Rank | Point multiplier | HP multiplier | XP |
|---|---|---|---|
| Weak (slime, rat) | ×0.7 | ×0.7 | 5 × level |
| Normal | ×1.0 | ×1.0 | 10 × level |
| Elite | ×1.3 | ×1.5 | 30 × level |
| Boss | ×1.6 | ×3.0 | 100 × level |

No single attribute may exceed 40% of the total points.

Example: level 10 elite → (60 + 9 × 3) × 1.3 = **113 points**.

### Monster template
```json
{
  "monster_id": "high_orc",
  "name": "High Orc",
  "level": 10,
  "rank": "elite",
  "attributes": {"STR": 42, "DEX": 14, "VIT": 34, "INT": 5, "AGI": 11, "LUK": 7},
  "elements": {"earth": 20},
  "weaknesses": ["fire"],
  "resistances": [],
  "weak_points": [
    {"part": "neck", "requires": "a sharp or heavy weapon"},
    {"part": "eyes", "requires": "piercing weapon, arrow or spell"}
  ],
  "skills": ["heavy_cleave", "war_cry"],
  "weapon": {"name": "Crude greataxe", "base": 25},
  "armor_base": 15,
  "behavior": "aggressive, fights in groups",
  "habitat_level_band": [8, 14],
  "loot": [{"item": "orc_tusk", "chance": 60}, {"item": "copper", "amount": "50-200"}],
  "xp": 300
}
```

### Rules
- Level must fit the area's level band, except the rare stronger spawn (chance = avatar level × 0.1%, max 10%).
- Required: level, rank, attributes within budget, at least one weak point (bosses may hide it), loot, xp.
- XP is computed by the engine from the table, not chosen by the AI.
- A monster type, once created, keeps the same stats everywhere (e.g. every High Orc matches this template ± 2 levels).

### Prologue anchor: High Orc
The template above is the High Orc used in the prologue: level 10 elite, much stronger than a level-1 avatar. The fight is meant to be won with the starting OP skill, weak-point crits, and the party's help — or survived by fleeing.

### NPC template (extra fields)
```json
{
  "name": "...",
  "sex": "female",
  "age": 24,
  "blood_related_to_avatar": false,
  "personality": "proud",
  "romance_attitude": "jealous",
  "likes": ["swords", "honesty"],
  "dislikes": ["cowardice"],
  "faction": "Adventurers' Guild",
  "occupation": "swordswoman, C-rank adventurer",
  "level": 15
}
```
Rules: age is required (romance only if 18+); combat NPCs use the same stat budget as monsters (rank Normal, or Elite for veterans and nobles' guards).

---

## 3. Spells and skills

### Spell tiers
| Tier | Base power | MP cost | INT required | Affinity required |
|---|---|---|---|---|
| Basic | 15–30 | 10–30 | 5 | 1+ (Low) |
| Intermediate | 31–60 | 31–70 | 20 | 21+ (Medium) |
| Advanced | 61–120 | 71–150 | 40 | 51+ (High) |
| Ultimate | 121–250 | 151–300 | 70 | 81+ (Supreme) |

### Spell rules
- 1 or 2 elements (3 only for rare ultimates); two-element spells need 21+ in both.
- Area spells: base power ×0.7, MP cost ×1.5.
- Status effect chance: max 30% (single-element), 50% (combination), and the status must follow section 1.
- Cooldown: Basic 0–1, Intermediate 1–2, Advanced 2–3, Ultimate 4+ turns.
- Healing spells: heal amount = base power × 1.2, use the Light/Water/Wood elements.

### Physical skill tiers
| Tier | Base power | Stamina cost | STR or DEX required |
|---|---|---|---|
| Basic | 15–30 | 10–20 | 5 |
| Intermediate | 31–60 | 21–35 | 20 |
| Advanced | 61–120 | 36–55 | 40 |
| Ultimate | 121–250 | 56–80 | 70 |

Elemental physical skills also need affinity in that element (same tiers as spells).

### Spell/skill template
```json
{
  "power_id": "ember_shot",
  "name": "Ember Shot",
  "type": "spell",
  "tier": "basic",
  "elements": ["fire"],
  "target": "single | area",
  "base_power": 20,
  "cost": {"mp": 15},
  "cooldown_turns": 0,
  "requirements": {"INT": 5, "affinity": {"fire": 1}},
  "status_effect": {"status_id": "burn", "chance": 15},
  "description": "A small bolt of flame."
}
```

The engine checks the numbers fit the tier; if not, it clamps them to the tier's range.

---

## 4. Recovery

Recovery depends on **stats, items and environment**.

### Rest
```
recovery = base % × environment multiplier
```

| Rest type | HP | MP | Stamina |
|---|---|---|---|
| Short rest (~1 hour) | 10% + VIT × 0.5% | 10% + INT × 0.5% | 50% + AGI × 1% |
| Full sleep (6–8 hours) | 100% | 100% | 100% |

| Environment | Multiplier | Examples |
|---|---|---|
| Safe | ×1.0 | Inn, own home, guild hall |
| Camp | ×0.7 | Outdoors with a fire, watch kept |
| Dangerous | ×0.4 | Dungeon, enemy territory — may be interrupted by an encounter |
| Hostile magic | ×0 | Cursed ground, anti-magic zone |
| Blessed | ×1.2 | Temple, holy spring, mana-rich places (MP only or all — AI decides, max ×1.5) |

Out of combat with no rest: Stamina +20% per scene; HP and MP don't recover on their own.

### Items
| Potion | Restores |
|---|---|
| Minor | 50 HP or 30 MP |
| Standard | 150 HP or 80 MP |
| Greater | 400 HP or 200 MP |
| Elixir (rare) | 100% HP and MP |

AI-generated recovery items must fit one of these tiers.

---

## 5. Time

The AI decides how much in-game time passes each turn and returns it in the state extractor (`time_passed_minutes`). The engine advances the clock.

Guidelines the AI must stay within:
| Activity | Time |
|---|---|
| Combat (whole fight) | 1–10 minutes |
| Conversation | 5–60 minutes |
| Short rest | ~60 minutes |
| Full sleep | 6–8 hours |
| Shopping, exploring a town | 1–3 hours |
| Travel | Set once per route and registered; the same route always takes the same time |
| Training | Days (set per training) |

Day/night: day 06:00–18:00, night 18:00–06:00.
