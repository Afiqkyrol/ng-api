# 01 — Combat Attributes

Six attributes define every character who fights (avatar and combat NPCs). Each attribute affects **only** the combat values listed below.

**Proposed range:** 1–100 per attribute. Average human adult ≈ 10. Starting avatar: every stat starts at 5, plus 30 points to distribute (max 20 per stat at creation). How stats grow is in `08-progression.md`.

## Attribute definitions

### 1. Strength (STR)
**Focus:** Raw physical power and heavy impact.
- **Physical Attack** — major scaling for heavy melee weapons (swords, hammers, axes).
- **Health Points** — direct scaling for Max HP.

### 2. Dexterity (DEX)
**Focus:** Weapon finesse, precision, combat speed.
- **Physical Attack** — main scaling for finesse and ranged weapons (daggers, bows), with a small STR bonus.
- **Crit Rate** — boosts critical strike chance.
- **Crit Damage** — each point adds +2% crit damage to all attacks, weapons and spells (base 200%).

### 3. Vitality (VIT)
**Focus:** Bodily durability and health pool.
- **Health Points** — direct scaling for Max HP.
- **Armor Rating** — moderate passive increase to physical damage mitigation and poise.

### 4. Intelligence (INT)
**Focus:** Mental capacity and arcane offense.
- **Spell Attack** — major scaling for elemental spells, curses and magical damage.
- **MP** — direct scaling for Max MP (MP and Energy are the same resource).

### 5. Agility (AGI)
**Focus:** Reflexes, movement and evasion.
- **Speed / Accuracy** — turn order, movement, hit accuracy and dodge chance.
- **Armor Rating** — moderate passive increase to physical damage mitigation and poise.

### 6. Luck (LUK)
**Focus:** Probability and critical hits.
- **Crit Rate** — direct bonus to critical strike chance.

## What each combat value scales from

| Combat value | Scaled by |
|---|---|
| Max HP | STR, VIT |
| Max MP | INT |
| Max Stamina | Level only (no stat) |
| Physical Attack | STR (heavy melee), DEX + small STR (finesse / ranged) |
| Spell Attack | INT |
| Armor Rating | VIT, AGI — **reduces physical damage only** |
| Elemental Resistance | Defender's element affinity — **reduces spell damage only** (see `07-elements.md`) |
| Speed / Accuracy / Evasion | AGI |
| Crit Rate | DEX, LUK |
| Crit Damage | DEX (weapons and spells) |
| Rest recovery | VIT (HP), INT (MP), AGI (Stamina) — see `12-generation-rules.md` |

## Formulas (proposed)

| Combat value | Formula (proposed) | Cap |
|---|---|---|
| Max HP | 100 + STR × 5 + VIT × 10 | — |
| Max MP | 50 + INT × 5 | — |
| Max Stamina | 100 + Level × 5 | — |
| Physical Attack — heavy melee | weapon base + STR × 2 | — |
| Physical Attack — finesse / ranged | weapon base + DEX × 1.5 + STR × 0.5 | — |
| Spell Attack | (spell base + INT × 2) × caster affinity multiplier | — |
| Armor Rating | armor base + VIT × 1 + AGI × 1 | — |
| Physical mitigation | Armor Rating ÷ (Armor Rating + 100) | 75% |
| Elemental resistance | defender's affinity in the spell's element ÷ 2 (%) | 50% |
| Speed (turn order) | AGI — highest acts first, ties random | — |
| Accuracy | 85% + AGI × 0.3% | 99% |
| Evasion | AGI × 0.3% | 40% |
| Crit Rate | 5% + DEX × 0.2% + LUK × 0.3% | 50% |
| Crit Damage | 200% + DEX × 2% (weapons and spells) | — |
| Weak-point hit | Always counts as a crit (uses Crit Damage) | — |

## Damage

**Physical attack** (armor applies):
```
damage = Physical Attack × (1 − physical mitigation) × crit damage (if crit)
```

**Spell attack** (armor is ignored — a heavily armored knight takes full spell damage):
```
damage = Spell Attack × matchup multiplier × (1 − elemental resistance) × crit damage (if crit)
```
An attack is a crit if the crit roll succeeds **or** it hits a weak point. Crit damage is applied only once — a weak-point hit that also rolls a crit still deals crit damage once.

Hit chance for both = attacker Accuracy − defender Evasion (minimum 5%). Spells can be dodged too.

## Weak points

Hitting a monster's **weak point** (e.g. an orc's neck) is an **automatic critical hit**: it deals Crit Damage (200% + DEX × 2%). There are no instant kills.

Example: DEX 25 → Crit Damage 250%. A 40-damage sword strike to the neck deals 100.

- Aiming at a weak point is harder: **hit chance − 20%** (proposed, min 5%).
- The AI judges whether the attack can actually reach and affect that weak point (a club can't pierce an eye; a dagger can cut a throat). If not, the attack is a normal hit.
- Single-target spells can aim at weak points too.
- Weak point and a crit roll do **not** stack — crit damage is applied once.
- Bosses have weak points but they're hidden until discovered (by observation or Appraisal Eye).
- Enemies' crits use their own Crit Damage (200% + their DEX × 2%); enemies don't aim at weak points **[proposed]**.

Each monster type lists its weak points:
```json
{
  "monster_id": "high_orc",
  "weak_points": [
    {"part": "neck", "requires": "a sharp or heavy weapon"},
    {"part": "eyes", "requires": "piercing weapon, arrow or spell"}
  ]
}
```

All rolls are hidden. The player can press **Show calculation** to see the full breakdown (see `02-resources-and-actions.md`).
