# Sect Missions and Wars: Draft v0.1

What a sect asks of its members and pays for it: the mission board, mission types, duties per rank, seclusion leave, the treasury, sect wars, and the first two sects in detail (Green Reed and Jade Spring). Ranks, standing and contribution are in `11-sects-and-factions.md`, calendar time in `26-pacing.md`. All numbers are placeholders.

## The mission board

- Every sect has a **mission board** at its gate. It holds **3–6 missions**, refreshed each **duty period** (below) and after a sect event (a war, a beast tide).
- Missions are made from **mission templates** (below) filled with the sect's region, its enemies (`22-bestiary.md`) and its NPCs (`15-npcs.md`), like events (`13-events-and-narrator.md`).
- **Tier:** the sect's region tier, or one higher for inner disciples and above.
- The board shows each mission's reward, deadline and danger (normal, elite, boss). Taking a mission is free; you can hold 2 at a time.
- **Generated sects** (`21-ai-discovery.md`) use the same templates; the AI card names their missions' places and people.

## Mission types

| Type | What you do | Deadline (calendar days) | Danger | Reward (contribution) |
|---|---|---|---|---|
| **Hunt** | Defeat N of a template in a region (a beast that's been taking sect livestock, a bandit gang) | 60 | Normal–elite | 10–30 × tier |
| **Gather** | Bring N materials of a tier and grade (`24-item-catalog.md`) | 90 | Normal | 10–20 × tier; extra for better grades |
| **Deliver** | Carry a sealed item to a place; don't open it | Road days + 10 | Normal; a 30% chance of a road ambush | 15 × tier, plus D×2 stones |
| **Escort** | Travel with an NPC (a merchant, an alchemist, a young disciple); they must survive | Road days + 5 | Elite: a guaranteed ambush on the way | 30–40 × tier, plus D×5 |
| **Guard duty** | Stay at a post (the gate, a spirit garden, a vein) for N days; 1–2 events may happen | 30 | Low | 10 × tier; you can meditate at ×1 meanwhile |
| **Defend** | A raid or a beast tide hits sect land: a fight of 2–3 waves (`05-combat.md`) | Now (an alert) | Elite–boss | 40–50 × tier |
| **Investigate** | A 2–3 step event chain: a missing disciple, a poisoned well, a spy | 120 | Varies | 30–50 × tier |
| **Craft** | Make N items of a grade or better (crafting sects; `10-crafting.md`) | 90 | None | 10–30 × tier; the sect keeps the items |
| **Apprehend / Eliminate** | A named NPC: righteous sects want a criminal brought back alive (or dead); demonic sects want a target dead | 120 | Elite | 40–50 × tier; karma by choice (below) |
| **Secret realm** | Enter a secret realm for the sect (the Sunken Palace, `14-secret-realms.md`) and bring back what you can | The realm's opening | Boss | 100 × tier, plus a share of finds |

- **Failure** (deadline missed, the escort died, the seal broken): lose contribution equal to half the reward, standing −2.
- **Overdoing it:** finishing early or with better grades gives up to +50%.
- **Karma by choice:** an Apprehend mission can end with *bring him back*, *let him go* (if his story earns it, standing −5) or *kill him* (karma −1 in a righteous sect, which frowns on it). An Eliminate mission in a demonic sect costs karma −3; refusing costs standing.

## Duties per rank

A sect expects a few missions per **duty period**. The period grows with rank, because higher cultivators spend decades in seclusion (`26-pacing.md`).

| Rank | Duty period | Missions required | Seclusion leave |
|---|---|---|---|
| **Servant disciple** (`23-tier1-content.md`) | 1 year | 3, and chores (guard duty counts) | None |
| **Outer disciple** | 1 year | 2 | Up to 2 years, once per realm |
| **Inner disciple** | 5 years | 2 | Up to 20 years |
| **Core disciple** | 20 years | 2 | Up to 100 years |
| **Elder** | 50 years | Teaching or 1 mission; sect wars always | Unlimited |

- **Missing the quota** costs contribution (the period's missing rewards) and standing −5. Missing it twice in a row drops you one rank.
- **Seclusion leave** is asked for at the gate before a long meditation: the quota pauses for that time. A sect war or a Defend alert can **call you out of seclusion**: the meditation stops, and refusing is desertion (`11-sects-and-factions.md`, Betraying).

## The treasury

Contribution buys from the sect's treasury: only things the sect has (its branches' manuals, its region's materials, its crafters' goods).

**Price in contribution = (the item's stone price ÷ D(tier)) × 2 × tier** (`17-economy.md`)

| Item | Tier 1 | Tier 2 | Tier 3 |
|---|---|---|---|
| Breakthrough item (Mid) | 40 | 80 | 120 |
| Manual volume (the sect's branches; volume 1 free on joining) | 100 | 200 | 300 |
| Weapon or armour (High) | 120 | 240 | 360 |
| Healing or combat pill (Mid) | 4 | 8 | 12 |
| Cultivation pill (Mid, 5 cycles) | 15 | 30 | 45 |
| A month on the sect's spirit vein (×2.5) | 30 | 60 | 90 |
| A found recipe (`10-crafting.md`) | 60 | 120 | 180 |

- **Rank locks:** volumes and items of a tier above your rank's realm need the next rank (an outer disciple can't buy volume 3).
- **Stones can't buy treasury goods.** Contribution is the sect's own currency; donating items converts at half their stone value (`11-sects-and-factions.md`).

## Sect wars

### How a war starts

| Cause | When |
|---|---|
| **A grudge** | A sect's grudge against another reaches a threshold (killed disciples, insults, stolen techniques) |
| **A resource** | Two sects want the same spirit vein, ruin or region; the world tick rolls it (`26-pacing.md`) |
| **The player** | Your acts start one: killing a sect's elder, stealing its treasure, leading a rebellion (the Red Ore chain, `23-tier1-content.md`) |
| **A story** | Hand-made events: Blood River's rise is the first continent's big war |

- The tick decides war only between neighbouring sects, and only when the attacker's strength score is at least 80% of the defender's.

### How a war runs

A war lasts **1–5 years** (small sects) to **20–50 years** (big sects). It's a series of **war events**, one every few months:

| War event | What happens | You |
|---|---|---|
| **Skirmish** | Disciples clash on the border | A fight with peers (normal–elite) |
| **Raid** | Strike the enemy's vein, garden or mine | A Hunt or Investigate mission with a boss-level guard |
| **Defend the gate** | The enemy attacks the sect | A Defend mission (waves) |
| **Duel of champions** | Each side sends its best of a rank | A duel against a named rival (`15-npcs.md`); not a death fight unless agreed |
| **Betrayal** | A spy or a defector | An Investigate chain |

- Each war event the sect wins adds **war score**; the engine also rolls the events the player isn't in, from the sects' strength.
- **The end:** when one side's war score leads by enough, or the time runs out:

| Result | Effect |
|---|---|
| **Victory** | The winner takes the disputed vein, ruin or region (its controller changes, `12-world-map.md`); its members get **100 × tier contribution per war event won** and a title (*War Hero of the Green Reed*) |
| **Defeat** | The loser loses the resource; its strength drops; it may fall at the next tick (`21-ai-discovery.md`, Generated sects over time) |
| **Stalemate** | Both weaker; a truce for 20 years |

- **Deserting** a war is betrayal. **Switching sides** mid-war makes both sides remember you.
- A rogue cultivator can be **hired** by either side (stones, not contribution) for single war events.

## Green Reed Sect (Riverbend Town)

A small sect of fist fighters and wood cultivators. Takes anyone; poor, honest, proud of both. It barely keeps Riverbend safe and knows it.

| | |
|---|---|
| **Teaches** | Fist Arts, Wood (`12-world-map.md`) |
| **Strength** | Weak: 1 Core Formation elder, a handful of Foundation disciples |
| **People** | **Sect Master Lin Qingshan** (Core Formation, old, tired, fair); **Elder Mo Tie** (Foundation, stern, runs the mission board); **Senior Brother Zhao Wen** (an inner disciple, a likely first rival or friend) |
| **Cave** | A shared hall for outer disciples (×1.5); inner disciples get a small cave above the river |
| **Vein** | None of its own; it rents time on the Misty Pine vein from Stillwater Temple |
| **Enemies** | The Blood River outpost in the Old Iron Mine; looked down on by the Azure Cloud Sect |

**Mission board (tier 1):**

| Mission | Type | Notes |
|---|---|---|
| *Wolves on the Stonebrook road* | Hunt | Grey Wolves ×6 |
| *Reed roots for the sect kitchen* | Gather | River Reed Root ×5 |
| *The grain barge* | Escort | A merchant barge downriver; River Crabs and thugs |
| *Night watch on the docks* | Guard duty | 30 days; `rb.pickpocket` or `rb.dock_crabs` can fire |
| *A letter to Stillwater Temple* | Deliver | To Misty Pine Hills |
| *The miners who don't come back* | Investigate | Starts or joins the Red Ore chain (`23-tier1-content.md`) |
| *Bandits at the fort* | Hunt (boss) | Bandit Chief Hu; open only to inner disciples, or after `sb.fort_found` |

**Treasury:** Fist Arts and Wood volumes 1–2, Foundation Pill, Bone Forging Elixir, Wolf-Hide and Pine gear, Blood Recovery Pills, Wood talismans.

**Story:** the Green Reed is what Blood River crushes first if the Red Ore chain fails. A world flag `green_reed.fallen` turns Riverbend into a Blood River town for later lives.

## Jade Spring Sect (Jade Spring Valley)

A middling righteous sect built around a spring on a spirit vein. Famous for its pills and its gardens; quietly arrogant; takes Human roots and better.

| | |
|---|---|
| **Teaches** | Water, Alchemy, Formation |
| **Strength** | Middling: 2 Nascent Soul elders (rarely seen), a dozen Core Formation |
| **People** | **Sect Mistress Su Wanqing** (Nascent Soul, distant, calculating); **Elder Gu Lan** (Core Formation, the head alchemist, kind to talent, cruel to waste); **Junior Sister Ye Lian** (an outer disciple with a Heaven root, the sect's pride; every rival's target) |
| **Cave** | Caves along the spring (×1.5); the spring itself (×3) for core disciples, a month at a time |
| **Vein** | The Jade Spring vein (×3) |
| **Enemies** | Herb thieves and rogue cultivators; a cold rivalry with the Oasis Furnace Hall over alchemy |

**Mission board (tier 2):**

| Mission | Type | Notes |
|---|---|---|
| *Herb thieves in the lower garden* | Hunt / Apprehend | Herb Thieves ×2; bring one back alive for +50% |
| *Jade spring water for the furnace hall* | Gather | Jade Spring Water ×4, Mid+ |
| *Twenty Qi Restoring Pills* | Craft | Alchemy only; Mid or better |
| *The spring's water spirits have gone wild* | Hunt | Water Spirits ×3 (elite); an Investigate follow-up asks why |
| *Escort Elder Gu to Cloudrest* | Escort | She doesn't need protecting; it's a test of manners (a Dao Heart check event on the road) |
| *Guard the spirit garden* | Guard duty | 30 days; herb thief events |
| *Repair the outer formation* | Craft | Formation only; a Formation Lv 11+ roll |
| *The Sunken Palace opens* | Secret realm | Every 7 years; core and inner disciples |

**Treasury:** Water, Alchemy and Formation volumes 1–3, Golden Core Pill, found alchemy recipes, Mist Jade gear, Spirit Spring Baths, Cleansing Pills, time at the spring.

**Story:** Ye Lian, the Heaven-root genius, is the sect's future and a pillar 2 test (`20-setting-and-tone.md`, Talent isn't destiny): a poor-root player can surpass her, help her, or be crushed under her.

## Companions from the sect

- Fellow disciples (`11-sects-and-factions.md`, Companions) can be asked along on a mission: one companion for an outer disciple, two from inner. They take a share of the reward (a third each).
- **Companion stances** are in `25-player-choices.md` (they replace the Attack / Defend / Protect orders in `11-sects-and-factions.md`).

## As built (milestone 6)

- **Mission types built:** Hunt (kills of the template in its region count from any won fight), Gather (hand in at the sect, any grade at or above the one asked), Deliver (done on arriving in the region; no road ambush roll yet), Guard duty (its days pass at the sect; its events don't fire yet). Escort, Defend, Investigate, Craft, Apprehend and Secret realm come later.
- **The board** is the sect's whole mission list; a finished mission comes back after 30 days. 2 can be held. A mission past its deadline fails: half its reward lost from contribution, standing −2. A finished one gives standing +1.
- **The treasury** uses the formula above: a manual's next volume (100 × volume; volume 1 free), items at (stone price ÷ D(tier)) × 2 × tier. An item or volume more than one tier above your rank's realm is locked.
- Green Reed's board: the Stonebrook wolves, reed roots, night watch, the letter to Stillwater, crabs under the pier, the mine's corpses. Jade Spring's: herb thieves (Rogue Cultivators), spring water (Mid+), the wild water spirits, the garden guard, a box for Cloudrest.

## Decided

- **A player Elder runs a mission board for their own disciples** (a later milestone, with the master–disciple rules in `11-sects-and-factions.md`): you post missions, NPC disciples take them, and their results are rolled at the tick.
- **War events you weren't in are listed** in the seclusion summary; only the war's start and end get a narrated line.
- **Clans, the guild and temples use the same templates** with their own names and rewards: guild commissions pay stones, temple tasks pay karma and standing, clan duties pay clan standing.

## The hall's missions: the board follows your realm (Nov 2026)

The written board is a sect's local work (Green Reed's wolves, crabs and letters), all tier 1. A Core Formation disciple was still sent after Grey Wolves. Now every sect also keeps **hall missions** for each of the six tiers:

- **Hall commission (hunt):** 4 of an enemy that a region of that tier holds, in that region; 30 × tier contribution, 90 days.
- **Hall stores (gathering):** 3 of something such a region yields, Mid grade or better; 20 × tier contribution, 120 days.

The region, enemy and material are chosen per sect and tier (the same every time, so a mission taken keeps its id after you rise). The board shows a disciple the hall's work of **their realm and the one below**, and the written missions **no more than a tier beneath them**; the rest are left for the juniors. Sects found past the map's edge get the same halls. (`Sects.withHalls`; tests `SectsTest`, `theMissionBoardFollowsYourRealm`.)
