# NPCs: Draft v0.1

How NPCs are made, remembered and grown, so the world feels alive between visits and between lives. All numbers are placeholders.

## Two kinds of NPC

| Kind | What | Kept |
|---|---|---|
| **Unnamed** | Enemies in a normal fight (bandits, beasts, guards) | No: made for the fight, then gone |
| **Named** | Anyone an event role, a meeting, a sect or a rivalry needs | Yes: a record in the world, with a card and facts |

- An unnamed enemy **becomes named** if it flees from you, swears revenge or is spared in an event.
- **Cap:** about 300 named NPCs per world. When it's full, the engine forgets the least important (no facts about the player, not in a sect rank above outer disciple, not seen for a long time).

## Generation

NPCs are made with the **player's rules** (`08-origins-and-roots.md`): spirit roots, a body constitution, stats from root layers (`02-stats.md`), branches with manuals.

| Part | How |
|---|---|
| **Role** | From the event or place: mortal, rogue cultivator, sect disciple (by rank), elder, sect master, demonic cultivator, merchant, crafter, monk |
| **Realms** | By role and the region's tier: a tier 1 bandit is realm 1, an outer disciple realm 1–2, an elder realm 4+ |
| **Branches** | From the faction's teaching list (`12-world-map.md`), weighted; element branches follow the NPC's roots. Rogues draw from all common branches |
| **Stat focus** | From the main branch, like the simulation builds (`src/main/resources/games/xianxia/sim/builds.json`) |
| **Gear** | Tier = their realm; grade by role (a core disciple has High, a bandit Low) |
| **Name** | Pinyin given and family names from syllable lists (Lin Feng, Su Yue), with titles for elders ("Elder Mo") |
| **Age** | By realm and role, within the lifespan (`06-progression.md`) |
| **Personality** | 2 traits (below) |
| **Goal** | One short goal by role: rise in the sect, avenge a brother, find a herb for a sick mother |

### Personality traits

| Trait | Shows as |
|---|---|
| Proud | Challenges, takes insults badly |
| Kind | Helps, forgives |
| Greedy | Bargains, robs when safe |
| Cautious | Flees early, avoids strong enemies |
| Ruthless | Kills the defeated, ambushes |
| Loyal | Sides with sect and friends |
| Ambitious | Seeks treasure, competes |
| Vengeful | Never forgets a grudge |
| Curious | Explores, trades information |
| Lazy | Rarely grows, easy to bribe |

Traits weight what an NPC does in events and secret realms (`14-secret-realms.md`, Rivals), and go on the NPC's card for the narrator (`13-events-and-narrator.md`).

## The NPC card

What the narrator and events see:
- name, gender, age, faction and rank;
- realms (Qi and Body), top 2 branches;
- 2 traits and the goal;
- **affinity** toward the player (−100 to +100; like faction standing, `11-sects-and-factions.md`);
- **facts** about the player (`13-events-and-narrator.md`, NPC facts).

## Growth off-screen

- **Monthly tick (every 30 days):** each named NPC gains cultivation at a rate set by their root grade, faction (a big sect's disciple grows faster) and traits (Lazy slower, Ambitious faster). Breakthroughs roll as for the player (`06-progression.md`).
- **Life:** NPCs age, and die of old age at their lifespan. Each year an NPC has a small chance of dying by their role's danger (a rogue more than an elder); a death in your sect or of a friend is shown as news.
- **Between lives (16 years):** the same rules, in yearly ticks.
- Fights between NPCs are never simulated; sect wars use a simple strength roll (`11-sects-and-factions.md`).

## Rivals

- The engine keeps **2–4 rivals** for the player: NPCs of about the same age and starting realm, from a rival sect, the same village, or a slight in an early event.
- **Rivals grow toward the player:** each monthly tick, a rival below the player's level gets extra cultivation, so they stay within about 2 layers of you, a little ahead or a little behind. They're the measure of how you're doing.
- Rivals come back in events, secret realms and sect contests. A rival can become a friend, a sworn enemy or a corpse.

## Companions

- **Strength:** a companion is usually **1–3 layers below the player** (a sect sends peers and juniors); a hired guard's realm is set by the price (`17-economy.md`, Services).
- Companions grow with the monthly tick, faster when you give them pills or manuals.
- **Combat profile:** the same as any fighter, built by `ProfileCalculator` from their realms, branches and focus.

## As built (milestone 5)

- Named NPCs are kept in the world's state: id, an optional fixed `key`, name, gender, kind, the region and life they were met in, and their facts about the player. They're made only by event roles so far.
- **Names:** `names.json` holds 55 family names and 30 given syllables per gender; a given name is one syllable, or two (35%): "Lin Feng", "Su Xueling".
- **Growth off-screen (milestone 8):** a new NPC gets an age (mortals 18–58, cultivators 18–48) and a root level by kind (mortals none; most cultivators Lv 2–11, disciples and monks 3–12, demonic 6–14). **Once per world year** (not monthly: `26-pacing.md` ticks yearly): cultivators gain a layer 80% of the time in realm 1, half that each realm after; everyone ages; they die of old age at their realm's lifespan (mortals 80) or by their kind's yearly danger (1–4%). The death of an NPC with a fact like `owes_you`, `friend` or `grudge` reaches the player as news. The People screen shows age and realm, or the age they died at.
- **Rivals (built 14 November 2026):** once a life reaches Lv 3, two rivals of the same age appear (news names them and their art): one kept 1–2 layers ahead (never past the top of your realm: at Lv 10 the one ahead was a realm-2 wall), one 1–2 behind, adjusted whenever you act. On a meeting while exploring, a rival may come for a duel to first blood (30%, at most every 90 days); losing it is a Light injury and nothing taken (playtest, Nov 2026: it had cost a Heavy injury, a layer and the pack, as a knockout does); the result goes on their card (beaten by you / beat you).
- **Companions' arts:** an NPC that fights beside you, or a rival, gets an art (its sect's, or one suited to its kind).
- **The card (built):** every named NPC has 2 traits (from the table) and a goal by kind; ambitious ones grow faster, lazy ones slower. **Affinity** (−100 to +100) is read from what they hold about you and their traits (a vengeful one hates harder). The narrator sees traits and goals; the People tab shows all three.
- **The cap (built):** past 300 named NPCs, the least important are forgotten: the dead first, then the oldest met, never anyone who holds something about you (friend, grudge, rival…), a fixed NPC or a companion.
- **Rivals in secret realms (built):** a rival under the seal enters with you as a party of one; hostile if they hold a grudge (or are vengeful and you beat them).
- **Sect contests (built):** the first 10 days of every third world year, `ENTER_CONTEST` at your sect: three duels in a row against fellow disciples of the sect's arts (a layer below you, then level, then a layer above). Win all three for 150 contribution and your name in the hall; out earlier, 25 for each round won. Once a contest.

## Open questions

- The syllable lists and name rules.
- How many rivals are active at once in later lives.
- Whether named NPCs can marry, have children and found clans across generations.
