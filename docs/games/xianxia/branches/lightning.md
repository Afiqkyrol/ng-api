# Thunder Arts (Lightning): Draft v0.2

Qi side, element art, element **Lightning**. Attack: **spell** (Essence + focus), so it hits **spell armour**. Role: **chains between enemies, Paralyze, and a finisher** that rewards breaking a target's spell armour first. All numbers are placeholders for the simulation.

v0.2: rebuilt on the v0.5 stats (`../02-stats.md`): 4 AP a turn, no Qi costs, skill damage a % of attack. **Eight skills**: three in realm 1 (Lv 1, 3, 8) and one in each realm after (Lv 11, 21, 31, 41, 51), the pattern every art follows. v0.1 (Qi costs, a reward every even level, forks at Lv 20 and 40) is in git history; the grid prototype's version is in `../prototype/lightning.md`.

## Rules the skills use

- **Damage budget** (`../02-stats.md`, AP and skill damage): a single-target skill is about **100% per 1 AP, 220% per 2 AP, 350% per 3 AP**. A chain or a hit on several enemies spends more in total than the budget; it pays for that by being weaker on a lone target.
- **Paralyze:** the target **loses 2 AP on its next turn** (of 4). A fighter loses at most 2 AP to Paralyze a turn, however many land. Resisted by control resistance (`../05-combat.md`, to be reworked).
- **A jump** goes to another enemy at random, never back to one already hit by the same cast, and never to an ally.
- **Armour broken:** a target whose **spell armour is at 0** when a hit lands. Heaven's Judgment uses it.

## The skills

| Lv | Skill | AP | Cooldown | Effect |
|---|---|---|---|---|
| **1** | **Spark** | 1 | — | **100%** to one enemy. **10%** Paralyze |
| **3** | **Arc** | 2 | 1 | **160%** to one enemy, then **jumps** to a second for **80%** |
| **8** | **Lightning Bolt** | 3 | 3 | **350%** to one enemy. **30%** Paralyze |
| **11** | **Thunder Step** | 1 | 3 | Until your next turn: **+30% dodge**, and **you act first** in the next round, ahead of initiative |
| **21** | **Chain Lightning** | 3 | 2 | **150%** to one enemy, then **jumps up to 3 times**, **−20% per jump** (150 → 120 → 96 → 77%). Each hit **10%** Paralyze |
| **31** | **Lightning Barrier** | 2 | 4 | **Restores 40%** of your max spell armour. Until your next turn, an enemy that hits you takes **60%** and has a **25%** Paralyze chance |
| **41** | **Heaven's Judgment** | 4 | 4 | **500%** to one enemy. If its spell armour was **already broken**, Paralyze is **certain** |
| **51** | **Tribulation Storm** | 4 | 6 | For your **next 3 turns**, at the start of each, **3 bolts** strike random enemies for **120%** each, **20%** Paralyze each |

### Against the budget

| Skill | AP | One enemy | Several enemies | Notes |
|---|---|---|---|---|
| Spark | 1 | 100% | — | The filler; its Paralyze is the small edge |
| Arc | 2 | 160% | 240% (two) | Under budget alone, over it with two |
| Lightning Bolt | 3 | 350% | — | On budget, plus 30% Paralyze |
| Thunder Step | 1 | — | — | No damage: dodge and the first move |
| Chain Lightning | 3 | 150% | up to 443% (four) | The group answer; weak on a lone boss |
| Lightning Barrier | 2 | 60% per hit taken | — | Defense that strikes back |
| Heaven's Judgment | 4 | 500% | — | Under the ~460% a 4 AP skill would get, for the certain Paralyze |
| Tribulation Storm | 4 | 360% a turn, 3 turns | spread over the group | ~1,080% over 3 turns for 4 AP; the 6-turn cooldown pays for it |

## How a Thunder cultivator fights

- **Against a group:** Arc and Chain Lightning spread damage and Paralyze chances over everyone; Tribulation Storm keeps it going for three turns while your AP goes elsewhere.
- **Against one strong enemy:** Lightning Bolt and Spark strip its spell armour; once it's at 0, Heaven's Judgment lands for 500% and takes half its next turn.
- **Tempo:** Thunder Step dodges a big hit and takes the first move of the next round, so a Bolt or a Judgment can land before the enemy acts.
- **Weakness:** everything hits **spell armour**. A heavily robed enemy soaks it all, and Thunder has no piercing.

## Open questions

- **The levels between skills** (2, 4–7, 9, 10, 12–20 …): what they give, if anything. Raising the art's skill damage a little per level, or nothing (the art's level only opens skills and caps what it can be).
- **Element reactions** (Water's Wet with Lightning, in the grid prototype) aren't in the main game yet.
- **Paralyze at −2 AP** is half a turn; the simulation should check how often a Thunder build keeps an enemy locked.
