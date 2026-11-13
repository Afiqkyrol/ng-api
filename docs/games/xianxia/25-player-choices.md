# Player Choices: Draft v0.1

How the player makes the choices the other docs leave to "the player": free stat points, branch points, forks, the skill loadout, the reaction plan, auto-battle, companion orders and long actions. The rules behind each are in `02-stats.md`, `03-realms-and-levels.md`, `04-skills.md` and `05-combat.md`; the screens in `18-ui-screens.md`. All numbers are placeholders.

## Design rule

**Choices that shape the build are always the player's. Choices that repeat every layer can be automated, but never hidden.**

A life is up to 120 layers across two roots, so anything asked every layer must have a sensible automatic default. Anything asked once or twice a life (a fork, a branch, a death fight) is always asked.

| Choice | How often | Default |
|---|---|---|
| Free stat points | Every layer | Automatic by a focus the player sets |
| Branch points | Every layer | Manual, with an optional auto rule |
| Forks | 2 per branch | Always asked |
| Skill loadout | When skills are learned | Kept; new skills fill empty slots |
| Reaction plan | Every fight turn | A saved plan, reused |
| Normal fights | Often | Manual, with auto-battle allowed |

## Free stat points

3 of every 7 points per layer are free (`02-stats.md`, Stat gains).

- **The stat focus:** on the Character screen the player sets weights for the 5 buyable stats (Physique, Essence, Divine Sense, Agility, Comprehension), for example *Essence 3, Divine Sense 1*. Each layer's free points are spent by those weights automatically. Comprehension still costs 2 points each.
- **Default focus:** taken from the main branch's split (`branches/`) when the first branch is learned; before that, from the origin's stats.
- **Manual mode:** the player can switch a root to *bank points*. Points then wait unspent (no limit) and are spent by hand on the Character screen.
- **Every gain is shown:** each breakthrough message lists the points and where they went ("+5 Essence, +2 Divine Sense").
- **No respec.** Points spent stay spent, except through a rare **Meridian Reforging Pill** (tier 3+, found or auctioned, not crafted from basic recipes): it refunds all free points of one root for re-spending. A new life is the normal fresh start.

## Branch points

1 branch point per root layer, for that root's branches only (`03-realms-and-levels.md`).

- **Manual by default.** The Character screen shows each branch with its next reward (`branches/`) and its cap: a branch can't pass its root's level, and each realm of a branch needs that realm's manual volume (`11-sects-and-factions.md`).
- **Points bank** when nothing can take them (no branch yet, or every branch is capped by its manual). The player is told why.
- **Auto rule (optional):** *put points into {branch} until capped, then {branch}.* Useful for pure builds; off until the player turns it on.
- **Learning a new branch** costs nothing extra: the first point in it is Lv 1, provided you have its volume 1 (or an origin, inheritance or teacher that starts it).
- **No respec**, except the rare **Dao Rebirth Elixir** (tier 4+): it moves all points from one branch of a root into the bank. Forks taken in that branch are lost.

## Forks

At branch Lv 20 and Lv 40 (`01-paths-and-branches.md`).

- **Always asked**, on a full screen, when the point that reaches Lv 20 or 40 is spent. If points are being auto-spent, the auto rule stops at the fork and waits.
- The screen shows both options side by side: the perk change, what each option's next 10 levels give, and a one-line "plays as".
- **Permanent for this life.** The Dao Rebirth Elixir is the only undo. Past-life insight (`07-death-and-reincarnation.md`) doesn't keep the fork, so a new life can choose again.

## Skill loadout

4 to 8 slots (`04-skills.md`, Equipped skills).

- **Changed freely outside fights**, on the Skills screen. No cost, no time.
- **Never changed inside a fight.**
- **Presets:** 3 saved loadouts (for example *Groups*, *Boss*, *Escape*). Switching is one tap.
- **New skills** fill an empty slot automatically; when all slots are full they wait in the list with a "new" mark.
- **The prepare step:** a fight known in advance (a boss, a duel, a tribulation, a fight an event warns about) opens a **Prepare** screen first: change the loadout or preset, pick the 3 fight items, set the reaction plan and companion orders, then start. Ambushes and random fights start with what you have, so a sensible everyday preset matters.

## The reaction plan

AP kept at the end of your turn is spent on reactions by a plan (`05-combat.md`, Reaction plan). This is how the player builds it.

### Rules

A plan is an ordered list of up to 5 rules. Each rule is **when** + **do**:

| When (the incoming hit) | Options |
|---|---|
| Any hit | — |
| By kind | Single-target, area, melee, ranged, heavy, unblockable (`05-combat.md`, Attack tags) |
| By attacker | The strongest enemy, a marked enemy (tap an enemy to mark it), the boss |
| By your state | Your HP below 50% / 30%; your Qi below 50% / 30% |
| A charged skill | Any charged skill you could interrupt |

| Do | AP |
|---|---|
| Dodge | 1 |
| Block | 1 |
| Counter | 2 |
| Interrupt | 2 |
| Nothing (let it through) | 0 |

Plus one setting: **reserve N AP for interrupts**, which the other rules can't spend.

- For each hit, the engine uses the first rule that matches and that you still have AP for (an impossible reaction, such as dodging an area attack, is skipped, and the next rule is tried).
- A hit no rule matches gets no reaction.

### Templates

New players don't build rules; they pick a template, which they can edit.

| Template | Rules | For |
|---|---|---|
| **Evasive** | Dodge the first single-target hit each round; block the rest | Agility builds (Wind, Shadow, Fist) |
| **Steadfast** | Block every hit | Tanks (Iron Body, Shield, Earth) |
| **Counterstrike** | Counter melee hits; block ranged hits | Body builds with Counter (Fist, Staff, Spear) |
| **Caster** | Reserve 2 AP for interrupts; block heavy hits; let the rest through | Qi builds that want AP for their own turn |
| **Spend it all** | Nothing: end with 0 AP | Glass cannons; Guard users |

- **Default template** comes from the main branch (its file names a role). It can be changed any time.
- **The plan persists** between turns and fights until changed. Each preset loadout can have its own plan.

### In a fight

- The fight screen's **End turn** button shows what the plan will do with the AP left: *"End turn: 3 AP kept. Plan: Evasive (dodge 1, block 2)."*
- Tapping the plan opens a small editor without leaving the fight.
- **The one pause** stays: when a boss starts a charged skill you could interrupt and the plan has no interrupt rule, the fight asks you (`05-combat.md`).
- After the enemy turn, the log shows each reaction: *"You dodged the Bandit's slash. You blocked the Mage's fireball (−52%)."*

## Auto-battle

Normal fights are frequent; the player can hand them over.

- **Auto** plays your side with the simulation's scoring AI (`05-combat.md`, the simulation), your loadout and your plan. The fight log still shows every turn, and the player can take control back at the start of any turn.
- **Allowed** in normal fights. **Elite** fights ask once ("Auto an elite fight?"). **Boss, death and tribulation fights** can't be automated.
- **Auto never uses fight items** unless the player sets *allow items: healing only* or *any*.
- **Auto flees** when the player's HP falls below a threshold the player sets (default: off).

## Companion orders

Companions (`11-sects-and-factions.md`, up to 2) act on their own AI. The player gives each a **stance**, not turn-by-turn commands:

| Stance | Companion does |
|---|---|
| **Follow my target** | Attacks whatever you last attacked |
| **Protect me** | Taunts, shields and heals you first; attacks what attacks you |
| **Support** | Heals and buffs first; attacks only when nobody needs help |
| **Free** | Its own AI (its template's priorities) |

- Stances are set on the Prepare screen or between turns, and persist.
- A companion's reactions follow its own template plan.

## Long actions

Meditating, travelling, crafting and working take days (`07-death-and-reincarnation.md`, the time system). The player sets **how long** and **what stops it**:

| Action | Length choices | Stops early when |
|---|---|---|
| **Meditate** | 1 day, 10 days, 30 days, *until the next layer*, *until a breakthrough is possible* | A layer is gained (optional), a major breakthrough is ready, an event fires, stones run out (absorbing) |
| **Travel** | The road's days (`12-world-map.md`) | An encounter on the road (rolled per day of travel) |
| **Craft** | 1 attempt, 5 attempts, *until materials run out* | Materials run out, a bad failure (injury) |
| **Work or sect duty** | The job's days | An event |

- A **major breakthrough is never automatic**: it opens the breakthrough screen (item, place, protector, chance; `06-progression.md`) and waits for the player.
- Long meditation shows the **age** ticking up beside the progress (`20-setting-and-tone.md`, Time takes everything). From 90% of lifespan, every long action warns first.

## What's never asked

To keep the game moving, the engine decides these without asking:

- minor breakthroughs (layer to layer);
- which escape is used after a lost death fight (the cheapest one, `07-death-and-reincarnation.md`);
- gathering after a fight (`22-bestiary.md`, Drops);
- impurities purged while meditating.

## Decided

- **Auto-battle has a fast mode:** no animations, the round log collapsed into a one-line summary ("Won in 4 rounds, −18% HP"), expandable.
- **The plan editor gets a Qi condition:** *my Qi below 30% / 50%*, so casters can save AP when they can't afford their own skills.
- **The respec items stay**, rare and late (tier 3+ and 4+). Within a life, a mistake still costs a lot.
