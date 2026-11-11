# 06 — Decisions and Open Questions

## Decided by the designer

| # | Topic | Decision |
|---|---|---|
| 1 | Genre / setting | Isekai fantasy; adventurers, guilds, kingdoms, royalty, cults, magic |
| 2 | Protagonist | Fixed protagonist; name, sex, appearance customized by player |
| 3 | Structure | Open world |
| 4 | Story | ~~Major events must happen~~ → **Only the prologue is fixed; the AI narrator drives the story after that, like OOC** |
| 5 | Avatar change | Not allowed once the game starts |
| 6 | Levels | Level + XP |
| 7 | Stat growth | Level-up, artifacts, rare potions, items, story events |
| 8 | Energy | Same as MP |
| 9 | 0 HP | Game over |
| 10 | Learning powers | Story events, training, items, level. Unlearned powers are blocked with a reason |
| 11 | Not enough MP | Blocked — spell can't be cast, no cost |
| 12 | Economy | Copper, silver, gold: 100 cp = 1 sp, 100 sp = 1 gp |
| 12a | Stamina | Added |
| 12b | Defense | Armor reduces physical only; spells reduced by element affinity |
| 12c | Daggers / bows | DEX main, small STR bonus |
| 13 | Combat | Narrative with hidden dice; failure gives a different outcome |
| 14 | Numbers | Visible via "Show calculation" button |
| 15 | NPC start above 0 | Yes |
| 16 | Affection range | −100 to 100 |
| 17 | Affection unlocks | Romance route, marriage, companion, special scenes |
| 18 | Multiple romances | Yes; NPCs can be jealous or supportive |
| 19 | NPC-to-NPC | Yes |
| 20 | Platform | Browser |
| 21 | Language | English only |
| 22 | Images | Text only for now |
| 23 | Content creation | AI invents NPCs, shops, monsters, items, quests, factions on the fly; engine registers them |
| 24 | Key character dies | ~~Event still happens~~ → no fixed events after the prologue; the story adapts |
| 25 | Enemies | Fixed per area; fixed XP per monster type, stronger = more XP |
| 26–27 | Combat dice | Whole fight in one message; dice only for the avatar's moves; more/stronger enemies need more successes |
| 28 | Fleeing | Dice; rate depends on method |
| 29 | Status effects | Duration, effect, cure each |
| 30 | Equipment | Weapon, secondary hand, helmet, body, arms, legs; durability |
| 31 | Character creation | Name, sex, appearance; limited stat points; 1 of 8 OP skills |
| 32 | Factions | Reputation per faction; AI can create new factions |
| 33 | Quests | AI-generated, quest log |
| 34 | Map | Regions, cities, dungeons, travel time, fast travel |
| 35 | Reload | Dice stay random |
| 36 | Tone | Graphic violence allowed; romance fades to black |
| 37 | UI | Status, inventory, skills, relationships, quest log, map, calculation panel |
| 38–39 | Legendary items / strong monsters | Chance rises with level, max 10% |
| 40 | Enemy damage | Normal and major failures let enemies hit (minor failures don't) |
| 41 | OP skills | 8 options (`10-starting-skills.md`); Time Stop level-1 cost 60 MP |
| 42 | Opening | Avatar falls through a rift, understands the language, arrives empty-handed, in front of 4 women fighting 3 High Orcs. AI decides the party, location and flee outcome |
| 43 | Weak points | ~~Instant kill~~ → **double damage**. Crit damage also fixed at ×2 |
| 44 | Romance options | Every opposite-sex NPC who isn't blood-related (and is an adult) |
| 45 | Ending | None — the game goes on forever |
| 46 | Companion death | Companions and partners can die permanently |
| 47 | Marriage | Can marry more than one partner |
| 48 | Story deaths | Important characters die only from the player's actions or failed rolls |
| 51 | AI generation | AI generates status effects, entity stats and spells, always from templates and rules (`12-generation-rules.md`) |
| 52 | Recovery | Depends on stats, items and environment |
| 53 | Time per turn | AI decides, within guidelines |
| 54 | Fight resolution | Each roll is one attack; enemies die at 0 HP, so more/stronger enemies need more successes. Whole-fight messages roll until the fight ends, the avatar falls, or 10 rolls |
| 55 | Failure tiers | Failed roll → second roll: minor / normal / major. Base 50/35/15; each LUK point moves 0.5% toward minor; major min 5%, normal min 10%. Applies to all actions, replacing "partial success" |
| 56 | Fate Rewrite | Can reroll roll 1 (failure) or roll 2 (failure tier); one daily reroll either way |
| 57 | Persuasion | No Charisma stat. Based on Friendship/Affection, reputation, fame and argument quality |
| 50 | Build | Designer builds it later in another AI session; runs on own PC; handles the API key |
| 49 | Crit damage | Base 200% + 2% per DEX point, for weapons and spells. A weak-point hit is always a crit; crit damage is applied once, never stacked |

## Proposed defaults (filled by Claude — change any you disagree with)

| Topic | Default | File |
|---|---|---|
| Weak-point aim penalty | −20% hit chance | 01 |
| Boss weak points | Exist but hidden until discovered | 01 |
| Spells vs weak points / dodging | Single-target spells can aim at weak points; spells can be dodged | 01 |
| Max Stamina | Level only | 01 |
| Level cap | 100 | 08 |
| Character creation | All stats 5 + 30 points, max 20 per stat | 08 |
| Starting affinity | Rift gives 2 random elements at 21–35 (Medium) | 07, 08 |
| Affinity growth | Casting, training, potions, artifacts, story awakening | 07 |
| Monster weaknesses | Own weaknesses beyond the cycle (undead → Light) | 07 |
| Elemental physical skills | Allowed (e.g. Flame Slash) | 07 |
| Three-element spells | Rare ultimates, 51+ in all three | 07 |
| Affection start | 0, or AI-set when the NPC is created | 03 |
| Gifts | Each NPC has AI-generated likes/dislikes | 03 |
| Equipment | + 2 accessory slots; two-handers use both hands; 0 durability = stops working until repaired | 11 |
| Reputation | −100 to 100 with price/quest/guard effects; separate Fame 0–100 | 11 |
| Quests | Rewards capped by rank; can fail or expire | 11 |
| Fleeing | On foot 50% ± AGI difference; spell 80%; item 70% | 11 |
| Party | Avatar + 4 companions; engine rolls their actions | 11 |
| Guild rank-up | Quest count + level + promotion quest | 09 |
| Fast travel | Teleport circles, carriages, Space magic | 09 |
| Day/night | Shops close at night; some night-only monsters | 09 |
| Saves | Autosave every turn + 3 manual slots | 11 |
| Second OP skill | Never; some villains/rift travelers may have one | 10 |
| Story consistency | AI keeps a hidden story plan of long-running threads | 05, 09 |

| Downed companions | 0 HP = downed; die if left behind or hit again while downed | 03 |
| Post-level-100 growth | XP keeps giving bonus stat points | 08 |

## Still open (designer's call)

1. **DEX balance (watch during testing):** DEX raises finesse/ranged damage, crit chance, and crit damage for weapons *and* spells. It may become the best stat for every build. Options if it does: lower DEX's crit-damage bonus to +1% per point, or remove DEX from crit chance.

### Building the game (decided)
- Coding: the designer builds it later in a separate AI session, using these docs.
- Runs on the designer's own PC.
- API key handling: designer handles it.
- Model budget: **Hybrid** — Haiku 5.5 narrates everyday scenes; Sonnet 5.5 narrates big moments. Haiku handles all helper calls.
  - Use Sonnet when the engine flags: boss fight, romance threshold or confession, companion/partner death, story-thread climax, the prologue.
  - Estimated ≈ RM0.024 per turn. Compare both models on the same scene early.
