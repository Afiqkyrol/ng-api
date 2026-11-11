# 11 — Equipment, Factions, Quests (proposed defaults)

Everything here is a proposed default. Change anything that doesn't fit.

## Equipment

### Slots

| Slot | Holds |
|---|---|
| Weapon | Sword, axe, hammer, spear, dagger, bow, staff… |
| Secondary hand | Shield, off-hand weapon, or magic catalyst (orb, tome) |
| Helmet | Head armor |
| Body armor | Chest armor |
| Arm armor | Gauntlets, bracers |
| Leg armor | Greaves, boots |
| Accessory 1 & 2 | Rings, amulets, artifacts |

Two-handed weapons (greatswords, bows, staves) take both the weapon and secondary-hand slots.

### Durability

| Rule | Default |
|---|---|
| Weapon wear | −1 per fight |
| Armor wear | −1 per hit taken (the piece that was hit) |
| At 0 durability | Stops working (gives no stats) until repaired; never destroyed |
| Repair | At a blacksmith, 10% of item price, takes a few hours |
| Legendary items | Durability loss halved |

### Rarity

| Rarity | Where |
|---|---|
| Common | Shops, loot |
| Uncommon | Shops, loot |
| Rare | Dungeons, strong monsters |
| Epic | Bosses, rare quests |
| Legendary | Anywhere, very rarely — chance = avatar level × 0.1% (max 10%) |

The same level-based chance (max 10%) applies to meeting monsters stronger than an area's level band.

## Factions and reputation

Each faction has a reputation meter with the avatar: **−100 to 100**, start 0 (or set by the story).

| Range | Tier | Effect |
|---|---|---|
| −100 to −61 | Hated | Attacked on sight, bounty |
| −60 to −21 | Hostile | Refused service, guards watch you |
| −20 to −1 | Disliked | Prices +20% |
| 0 to 20 | Neutral | Normal |
| 21 to 50 | Liked | Prices −10%, more quests |
| 51 to 80 | Honored | Prices −20%, special quests, faction help |
| 81 to 100 | Revered | Faction allies, rare items, titles |

Reputation changes follow the same event-size caps as relationships, and are logged.

Fame (how well-known the avatar is, 0–100) is separate: it affects whether strangers recognize them.

## Quests

- AI-generated, registered in the quest log with: giver, objective, location, rank, reward, deadline (optional).
- Rewards capped by rank (see guild table in `09-story-and-world.md`).
- Quests can **fail** (objective lost) or **expire** (deadline passed). Failing guild quests costs a small fee and reputation.
- Quest states: available → active → completed / failed / expired.

## Fleeing (dice)

| Method | Base chance (proposed) | Notes |
|---|---|---|
| Run on foot | 50% + (avatar AGI − strongest enemy AGI) × 2% | Costs 10 Stamina |
| Movement spell (Warp, Flash, Wind dash) | 80% | Costs the spell's MP |
| Distraction item (smoke bomb, bait) | 70% | Uses the item |
| Time Stop | Automatic | Uses the skill |

Clamped 5%–95%. More enemies: −5% per enemy after the first. A failed flee follows the failure tiers: minor = still stuck but unharmed, normal = enemies attack, major = enemies attack and you're cornered or knocked down.

## Companions

- Party size: avatar + up to 4 companions (tamed monsters don't count toward this) **[proposed]**.
- Companions have their own stats, level, equipment and skills. The engine rolls their actions automatically; the player can give orders in their input.
- Companions can die permanently, only through the player's actions or failed rolls. At 0 HP they're downed first (see `03-relationships.md`).

## Saving

- Autosave every turn (1 slot), plus 3 manual save slots.
