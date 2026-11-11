# 08 — Progression

## Levels and XP

| | Proposed |
|---|---|
| Level range | 1–100 (proposed). After level 100, XP keeps converting into bonus stat points every 10 levels' worth, so endless play still has growth |
| XP to next level | 100 × level^1.5 (rounded) |
| On level up | +3 attribute points to spend, +5 Max Stamina, HP/MP/Stamina fully restored |

### XP sources (proposed)

| Source | XP |
|---|---|
| Defeat enemy | Based on enemy level and rank |
| Guild quest | Based on quest rank (F to S) |
| Story milestone | Large, set by the AI story planner within engine caps |
| Discovery (new location, secret) | Small |
| Training | Small, costs time and money |

XP comes only from engine-approved sources. The AI can propose XP, but the engine caps it per source.

## Other ways to grow

| Source | Effect | Notes |
|---|---|---|
| **Artifacts** | Bonus to attributes or affinity while equipped | Rare; lost if unequipped |
| **Rare potions** | Permanent +1 to +3 to one attribute or affinity | Very rare, expensive |
| **Items** | Weapon/armor bases, temporary buffs | Common |
| **Story events** | Permanent stat, affinity, or power gains | Scripted, e.g. awakening a hidden element |

## Learning powers

A power can only be used if it is in the avatar's `character_powers`. Ways to learn:

| Method | Example | Requirements |
|---|---|---|
| Story event | Awakening Light magic during a cult ambush | Event triggered |
| Training | Mage Guild teaches Fireball | Trainer, money, in-game days, stat + affinity minimums |
| Items | Spellbook or skill scroll | Item consumed, stat + affinity minimums |
| Level | Unlock a skill at level 10 | Level reached |

If the player tries a power they haven't learned, the action is **blocked**:
> ⚠ **You can't cast Fireball** — you've never learned it. You could train at the Mage Guild or find a spellbook.

## Character creation (proposed)
- Player sets name, sex, appearance.
- All 6 attributes start at 5; the player distributes **30 points**, max 20 per stat at creation.
- Player picks 1 of 8 starting OP skills (`10-starting-skills.md`).
- The rift grants 2 random element affinities at 21–35 (Medium tier, so they can cast normal spells from the start).
- Level 1, no equipment, no money.

## Element affinity growth
See `07-elements.md`.
