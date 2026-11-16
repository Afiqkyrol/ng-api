# Cave Abodes, Founding a Sect, Bonds, Auctions and Region Lords: Draft v0.2

Five features the user approved on 17 November 2026: a **cave abode** on a spirit vein, **founding a sect** that grows from it, **companion bonds** that do things at set affinity, **live auctions** with **artifact spirits**, and a **Region Lord** in every region but the first. All numbers are placeholders, priced with the economy's anchor **D(L) = 2 × 1.2^(L − 1)** (`17-economy.md`); D(tier) uses the realm's middle layer (tier 1 → 4, 2 → 26, 3 → 160, 4 → 985, 5 → 6,100, 6 → 37,700).

## Decided with the user (17 November 2026)

v0.2 follows an interview with the user; where it differs from v0.1 (git history), these win:

- **Region Lords are per life:** each new life must beat them again. Free regions: **Stonebrook Valley**, and the life's **origin region** for that life. While contested, services, veins and caves are closed, and **onward roads to higher tiers stay closed**.
- **Companions: up to 3** for everyone (the boss rules were measured with a party of 4, so lords keep their rule (b) odds).
- **Holdings are damaged, never lost:** raids and lost wars take stones, damage buildings or lower a vein grade, but you keep the abode and the sect.
- **Light sect management:** recruit and promote disciples, post missions, pick buildings, set the stipend; disciples act on their own and a **yearly report** says what happened.
- **Founding as drafted** (Nascent Soul, a Middle or Major vein, an art at Lv 30+, 200 × D(tier)).
- **Betrayal** rare, with warnings first. **Dao companion** at 100: opposite sex and willing; otherwise a sworn sibling.
- **Auctions** by bidding rounds against named NPC rivals with hidden budgets.
- **The AI life chronicle** (one novel-style chapter per realm or per life, written from the event log) comes later, after these five.

## What exists already

These are built, and the new features hang from them:

- **Sects** (`11-sects-and-factions.md`): joined by an entrance trial event (a root check and a test), a recommendation, a past-life connection or the Outer-disciple origin. Ranks Outer → Inner → Core → Elder by realm and contribution; a weekly stipend; the sect cave (meditation ×1.5, breakthrough +5%); leaving, betraying, donating, the healer, duty and seclusion.
- **Missions and wars** (`27-sect-missions.md`): the mission board (3–6 missions from templates, hold 2), mission types and rewards, duty per rank, the treasury, sect wars (`WorldState.wars`, a yearly strength roll the player tilts by hunting enemy disciples).
- **Places** (`06-progression.md`): meditation is multiplied by the place (wild ×1, sect cave ×1.5, spirit vein ×2–3; breakthrough +0% / +5% / +10%). Spirit veins can only be rented today (2 × D(L) a day, `17-economy.md`).
- **Companions** (`11-sects-and-factions.md`, `15-npcs.md`): up to 2 (rising to **3**, above); invited friends, hired guards, sect companions; a **bond** from fights won together, sworn at 10 wins. Every named NPC has 2 traits, a goal and an **affinity** toward the player (−100 to +100).
- **Auctions** (`09-items-and-equipment.md`): Cloudrest City and Lake Town (Sunken Palace Lake) offer 6 fixed-price lots each 90-day season.
- **Named items** (`24-item-catalog.md`): fixed grade and bonuses, sometimes one small special effect. **Legacy sites** (`07-death-and-reincarnation.md`): a past life's things where it died.
- **Secret realms** (`14-secret-realms.md`): built: timed openings, tokens, zones of nodes, rival parties, the inheritance at the heart (`ENTER_REALM`, `REALM_NODE`).
- **Bosses** (`05-combat.md`, Enemies): stronger by cultivation, never by multipliers; rule (b): a boss **3 levels above the party with 2 followers** at the companions' level is the standard set piece (the party wins 56–64%).

## 1. Cave abodes

A cultivator who reaches Foundation Establishment can make a spirit vein their own: a cave cut into the rock over the vein, a home to meditate, store and grow in.

### Vein sites

| Grade | Meditation | Breakthrough | Stone yield (every 30 days) | Building slots | Where |
|---|---|---|---|---|---|
| **Minor vein** | ×2 | +10% | 2 × D(tier) | 2 | Misty Pine Hills (the weak vein), small veins found while exploring (`21-ai-discovery.md`, Hidden site) |
| **Middle vein** | ×2.5 | +10% | 4 × D(tier) | 3 | Jade Spring Valley's spring, one in each tier 3 region |
| **Major vein** | ×3 | +15% | 8 × D(tier) | 4 | One in each tier 4–6 region; rare discovered veins |

- **Tier** is the region's tier. A region's vein sites are listed on its card (`regions.json` gets a `veins` list: grade and whether a sect or an NPC holds it).
- A discovered region gets 0–2 vein sites by its tier (the engine rolls them; the AI names them).

### Claiming one

- **Needs:** Foundation Establishment (Lv 11+) in either root; the region's Region Lord defeated or the region free (section 5); **one abode per life** (a founded sect's seat counts as it).
- **An empty vein:** `CLAIM_ABODE` pays the cave's cutting: **Minor 30 × D(tier), Middle 60 × D(tier), Major 120 × D(tier)** (a tier 3 Middle vein: 9,600 Low stones).
- **A held vein:** an NPC cultivator or a sect outpost sits on it. `SEIZE_ABODE` is a fight against the holder: an NPC at the region's top level with 1 follower (a rule (b) set piece one notch easier), or a sect outpost (3 disciples at the region's top level −2). Winning takes the vein **and pays half the cutting**; seizing a sect's vein costs **−30 standing** with that sect and may start a war (section 2, Wars).
- **Giving it up:** `ABANDON_ABODE`; the buildings stay for the next owner.

### Living there

- **Meditating at your abode** uses its vein's multiplier and breakthrough bonus, with no rent. The stone yield **accrues while you're away**, up to **12 months** of it (36 with a Stone Vault); `COLLECT` at the abode takes it.
- **The yield and the stone sink:** meditation absorbs 0.1 × D(L) a day, about **3 × D(L) a month** (`06-progression.md`). A Minor vein at a player of its tier's middle layer covers about two thirds of that; a Middle vein all of it and more.

### Buildings

Built with `BUILD` at the abode, in its slots; each has a cost in D(tier) of the vein and takes 30 days.

| Building | Cost | Effect |
|---|---|---|
| **Gathering Array** | 40 × D | Stone yield **+50%** |
| **Defensive Formation** (levels 1–3) | 30 / 60 / 120 × D | Each level: raid chance −5%, and in a raid fight the formation strikes each raider for **40% of your attack** at the start of every round (levels 2–3: 60% / 80%) |
| **Herb Garden** | 20 × D | Grows **2 materials** of the vein's tier each 30 days (rolled from the region's gather table) |
| **Alchemy Room** | 30 × D | Pill crafting here: **+10%** success, **−20%** time (`10-crafting.md`) |
| **Refining Room** | 30 × D | The same for artifacts and gear |
| **Stone Vault** | 15 × D | Raids can't take the banked stones; the yield banks up to 36 months. Cut into the rock under the vein, it can't be damaged |

### Raids

- On the **yearly tick**, each abode rolls a raid: **Minor 10%, Middle 15%, Major 25%**; −5% per Defensive Formation level; +5% if a demonic sect controls the region.
- **You're there:** you and the cave drive them off (built 17 November 2026: no fight yet; a raid fight against **3 raiders** at the region's top level, with their drops, can come later).
- **Never lost:** a raid only takes stones and stock and damages a building; the abode stays yours.
- **You're away:** the formation fights alone. It holds if **its level ≥ the raid's strength roll (1–3)**; if not, the raiders take **25% of the unvaulted stones** and the Herb Garden's stock, and damage one building (30 days to repair at a third of its cost). The news reaches you.

### Death

- The abode becomes a **legacy site** (`07-death-and-reincarnation.md`): what was in it (stored stones, the vault, the garden's stock) is left there, under the usual looting chance (20% for a hidden cave, more for a known one).
- The vein stands empty for **10–30 years**, then an NPC claims it. A later life that reaches it first can **reclaim it for half the cutting** if the cave wasn't looted, buildings and all.

## 2. Founding a sect

A sect grows out of an abode: the cave becomes the seat, the vein feeds it, and the cultivator who sat on it becomes its founder.

### Founding

- **Needs:** Nascent Soul (Lv 31+); an abode on a **Middle or Major vein** (the seat); **not a member of another sect** (leave first, `LEAVE_SECT`); a **branch at Lv 30+** to teach (the founding art); and no hostile sect controlling the region (founding in a sect's region makes it **Wary**, −10 standing).
- **Cost:** **200 × D(tier)** of the seat's region (a tier 4 seat: about 197,000 Low stones), and a name. The AI writes the sect's card (`21-ai-discovery.md`: its customs and reputation line); the engine sets everything else.
- `FOUND_SECT` makes it: a **Minor sect** with the founder as its Sect Master.

### Grades

| Grade | Disciples | Building slots | Missions at once | To rise |
|---|---|---|---|---|
| **Minor sect** | up to **6** | 3 (plus the abode's) | 2 | — |
| **Middling sect** | up to **15** | 5 | 4 | Reputation **500**, 10 disciples, a Core disciple, the founder at Soul Transformation (Lv 41+) |
| **Great sect** | up to **40** | 8 | 6 | Reputation **2,000**, 30 disciples, an Elder, a war won, the founder at Ascension (Lv 51+) |

### Disciples

- **Recruiting:** `RECRUIT` at the seat, once each 30 days: a rite costing **5 × D(tier)** brings **2–4 candidates** from the region (named NPCs with a root grade, 2 traits and a goal, `15-npcs.md`). Take any of them while you're under the cap. Reputation 200+ adds one candidate; a Middling sect draws from neighbouring regions too.
- **Ranks** are the same as any sect's (Outer → Inner → Core → Elder, `11-sects-and-factions.md`), raised by the founder (`PROMOTE_DISCIPLE`) when a disciple meets the realm; a disciple's level is **capped at the founder's −3**.
- **Growth:** disciples grow on the monthly tick like any NPC (`15-npcs.md`), **×1.5** in a sect on a Middle vein, **×2** on a Major one, more with a Scripture Pavilion. They learn the founding art and any art in the sect's library.
- **They're companions too:** any disciple can be taken as a sect companion (the existing `SECT_COMPANION`), and Core disciples and Elders count toward its bond as fellow sect members.
- **Loyalty:** each disciple has the usual affinity toward you. Below 0 a disciple may leave on the yearly tick (10%); below −25, and Ambitious or Greedy, it may **defect** to a rival sect with a manual (a betrayal event).

### Missions

- The founder **posts** missions from the existing templates (`27-sect-missions.md`) on the seat's board: `POST_MISSION` (type, region, tier), and assigns a disciple (`ASSIGN_MISSION`).
- **The outcome is simulated** at its deadline: success chance **60% + 8% per layer the disciple is above the mission's level** (−8% per layer below), clamped 10–95%; elite danger −15%, boss danger −30%.
- **Success:** the mission's reward goes to the **sect treasury** (contribution becomes the disciple's, the stones the sect's), and the disciple gains a month of growth. **Failure:** an injury (30–90 days out). A failure at boss danger kills the disciple **20%** of the time.
- The founder can still take missions personally.

### Buildings (sect)

Built in the sect's slots, priced in D(tier) of the seat:

| Building | Cost | Effect |
|---|---|---|
| **Scripture Pavilion** | 80 × D | Disciples grow **+25%**; the library can hold a **second art** to teach (the founder must know it at Lv 30+) |
| **Gathering Hall** | 100 × D | The seat's vein yield **+50%** (stacks with the abode's Gathering Array) |
| **Pill Hall** | 60 × D | Disciples craft: **+1 × D(tier)** income per Inner+ disciple each 30 days |
| **Training Grounds** | 50 × D | Disciples' level cap: founder **−2** instead of −3; sect contests at your seat (`15-npcs.md`) |
| **Mission Hall** | 40 × D | **+1** mission at once; mission success **+5%** |
| **Grand Protective Array** | 150 × D | Raid chance **−10%**; in wars and sieges, the sect's strength **+25%** |

### Income and upkeep

Every 30 days, on the monthly tick, into the **sect treasury** (stones the founder can take):

| In | Amount |
|---|---|
| The seat's vein | Its abode yield (section 1), +50% with a Gathering Hall |
| **Disciples' work** (errands, guarding, selling herbs) | **0.5 × D(the disciple's layer)** each |
| Missions | Their stone rewards, when they succeed |
| Pill Hall | As above |

| Out | Amount |
|---|---|
| **Stipends** | The existing table, paid by you: Outer 0.25, Inner 1, Core 3, Elder 8 days of income at the disciple's layer, every 7 days (about ×4.3 a month) |
| **Defenders** (one per 5 disciples, hired guards at the seat's tier) | 1 × D(tier) each |

- Disciples **cost more than their errands bring** (an Outer disciple works for 0.5 × D a month against a stipend of about 1.1 × D a month), and Elders cost far more: the vein, the missions and the Pill Hall carry a sect, and disciples are what make missions and wars possible. A sect grows by what its disciples do, not by their number alone.
- An unpaid month: every disciple's affinity −10, and the treasury goes into debt (paid first next month).

### Reputation and alignment

- **Reputation** (0 and up): +5 a successful mission, +50 a war won, +20 a contest held, +10 a Region Lord defeated by the founder; −10 a failed mission, −100 a war lost, −30 a disciple's defection. It gates the grades and the candidates.
- **Alignment** follows the founder's karma (`07-death-and-reincarnation.md`): a righteous sect is welcome among righteous sects and hunted by demonic ones, and the reverse; a neutral one is left alone by both until it's strong (Middling).

### Wars and raids

- The sect is a side in the existing **War** system (`WorldState.wars`): wars are declared by a hostile sect (yearly roll: 5% per hostile sect, 15% if you hold a vein it wants) or by the founder (`DECLARE_WAR` on a hostile sect, costing 50 × D(tier)).
- **The yearly roll** uses the sect's strength: the sum of its disciples' levels, ×1.25 with a Grand Protective Array, against the enemy's; the founder's hunts tilt it as now.
- **Losing a war:** 25% of the treasury, one building damaged, reputation −100; the sect is **never taken** (holdings are damaged, not lost). A Great sect that loses is **besieged**: a defence fight at the seat (the founder and 2 disciples against a boss +3 with 2 followers, rule (b)). Winning: the enemy pays 25% of its treasury's worth (an engine figure by its grade), reputation +50, sometimes a vein.
- Raids on the seat use the abode's raid rules, with the sect's defenders fighting beside you.

### When the founder dies

- The sect **lives on** as an NPC sect under its highest-ranked disciple, with its seat, arts and card.
- A later life can come back through a **past-life connection** (`07-death-and-reincarnation.md`): the reincarnated founder is recognised and may join at **Core rank**, with the founder's old quarters as a free Middle-vein cave.

### The economy's target curve

Late-game layer costs outpace a lone cultivator's income, so a sect is the efficient path without being forced. The measure is **stone coverage**: stones a month gained, against the **3 × D(L)** a month meditation absorbs (below 1, the rest of the month runs at a quarter speed, `06-progression.md`).

| Realm | Solo (fights, missions, selling, stipend) | + an abode (Middle vein, Gathering Array) | + a Minor sect | + a Middling / Great sect |
|---|---|---|---|---|
| 1–2 | 0.8–1.0 | — | — | — |
| 3 Core Formation | 0.7 | 1.2 | — | — |
| 4 Nascent Soul | 0.6 | 1.0 | 1.4 | — |
| 5 Soul Transformation | **0.5** | 0.8 | 1.2 | **1.6** (Middling) |
| 6 Ascension | 0.35 | 0.6 | 1.0 | **1.5–2.0** (Great) |

- By Soul Transformation a founder has **+50% or more** cultivation stones over a lone cultivator, and a lone cultivator there meditates fed only half the time. The yield values above are tuned to hit this table; a progression simulation should check it (`17-economy.md`, Open questions).

## 3. Companion bonds

The NPC card's **affinity** (−100 to +100, `15-npcs.md`) starts doing things for companions (and sect disciples) at set marks.

### What moves it

| Raises | | Lowers | |
|---|---|---|---|
| A fight won together | +1 (the existing bond; sworn at 10 wins now also gives **+15**) | It falls in a fight beside you | −10 |
| A gift: a pill, a manual of its art, gear it can use | +2 to +10 by the gift's price against D(its layer) | An order against its traits (a Kind companion told to kill the defeated, a Loyal one told to rob its sect) | −5 |
| Its **personal quest** done | +20 | Killing members of its sect or clan | −5 to −20 |
| Saving its life (an event, a revive) | +10 | Dismissing it | −10 |
| Choices its traits like (a Proud one when you accept a challenge, a Greedy one when you take the loot) | +3 | A hired guard left unpaid | −5 a week |
| Travelling together | +1 each 30 days | Romancing another while it's your Dao companion | −30 |

### What it unlocks

| Affinity | Title | Unlocks |
|---|---|---|
| **25** | Trusted | It **shares its art**: once, you gain the first volume of its main art (or a free branch level in it, if you already know it); it tells you rumours of its home region |
| **50** | Close | Its **personal quest** (an event chain from its goal: a family's revenge, a herb for a breakthrough, a lost master); it **warns you** before an ambush or a betrayal event (the event gets an extra option) |
| **75** | Bonded | **Guardian instinct:** +10% damage while you're below 50% HP; it follows you into **secret realms** as a party member; it **argues** instead of leaving when an order goes against its traits |
| **100** | Sworn | A **Dao companion** if it's of the opposite sex and willing (not Proud and Ambitious together; the existing romance rule), or a **sworn sibling** otherwise. Meditating together: **+20%** cultivation for both (Dao companion) or **+10%** (sworn). When you die, it's a **past-life connection**: if it lives, your next life meets it with affinity **50** |

- **Refusal:** at any affinity, a companion with a clashing trait refuses an order (Kind refuses to kill the defeated, Loyal refuses to act against its sect, Cautious refuses a death fight it can't win); below 75 it leaves over it (−10).
- **Low affinity:** below **0** a companion may leave on the monthly tick (10%); below **−25** it may **betray** on the yearly tick (**5%**, ×2 if Greedy, Ruthless or Ambitious): it steals 20% of your stones and sells your road to a rival (an ambush event on your next journey).

## 4. Auctions and artifact spirits

### Live bidding

- The seasonal lots stay (6 a season, `09-items-and-equipment.md`), now **sold by bidding** on set days: the first 10 days of each 90-day season, `BID` at the auction house.
- **Rivals:** each lot draws **2–4 named NPC bidders** of the lot's tier (the region's cultivators; one of your rivals if one is near). Each has a **budget**: the lot's price × **0.8–1.6** (Greedy and Ambitious ×1.2, Cautious ×0.8).
- **Rounds:** bidding opens at **70%** of the price. Each round you **raise** (+10% of the price), **raise hard** (+25%) or **pass**. A rival raises while the bid is under its budget (Cautious ones drop out once it passes 100% of the price, 50% each round). The last bid standing wins; nobody bids → the lot stays at its fixed price.
- **Grudges:** a rival you outbid loses **5 affinity** (**10** if it's one of your rivals). A Vengeful or Ruthless rival who lost a lot worth 20 × D(tier) or more may **wait outside** (10%): a fight on leaving the city.
- **Consigning:** `CONSIGN` an item you own at an auction house for a **fee of 10% of its price**, paid up front. It sells in the next season's bidding to the highest NPC bid: **90–150%** of its price (a crafted item: its crafted price). Unsold, it comes back.

### Artifact spirits

- **Where they come from:** a named treasure may carry a **dormant spirit**: every Region Lord's signature drop (section 5), the heart of a secret realm (`14-secret-realms.md`), a legacy site's oldest item, and **5%** of auction lots of tier 4+.
- **Awakening:** a spirit wakes after **30 fights won** with its treasure equipped (**15** if the treasure is soul-bound, `09-items-and-equipment.md`). Only **one awakened spirit** at a time; a second stays dormant.
- **Stages** (engine numbers, all small):

| Stage | Needs | Gives |
|---|---|---|
| **Dormant** | — | The named item's fixed bonuses |
| **Awakened** | 30 fights | **+1 grade** of its bonuses (High → Peak values) |
| **Aware** | 100 fights | One **small special effect** from existing rules (like the named items': a status chance, a cost cut, a resistance) chosen by the engine from the item's kind |
| **Kindred** | 250 fights and the treasure carried through a breakthrough | A second small effect; the spirit can **warn you** like a Close companion |

- **The AI's part** (the card rule, `21-ai-discovery.md`): it names the spirit, writes its personality and voices it in the narration (a line when it wakes, at each stage, and in events). It never sets or changes a number.
- **On death** the treasure goes to the legacy site with its stage; a later life that finds it keeps the stage if the treasure was soul-bound (the spirit remembers), else it's Dormant again.

## 5. Region Lords

Every region except the first has a **lord**: the strongest power that holds it. Until the lord falls, the region is **contested** for you. Beat the lord and the region is yours to use freely **for the rest of this life**; each new life must beat the lords again.

### Contested and free

- **Nothing is locked** (`00-overview.md`): you can always travel into a contested region, explore it, fight there and gather.
- **While it's contested:**
  - its **town services** are closed to you: shops, the auction house, healers, teleport arrays, cave and vein rent (the townsfolk won't deal with someone the lord hasn't accepted);
  - you **can't claim or seize** an abode there (section 1);
  - **onward roads** to a region of a **higher tier** are closed (the lord's men hold the passes);
  - each day there, a **10%** chance the lord's men stop you: pay a **toll** of 2 × D(tier) or fight a patrol (2 of the lord's followers).
- **Being a member of the region's controlling sect** makes it free for you (you're one of theirs), whatever its lord.
- **Free:** the lord defeated **by this life**: a flag on the life (`lord.<region>.down`), cleared at death; the next life finds the region contested again. The lord's signature item drops (a named treasure with a dormant spirit) and the region's people treat you as its new power: shops **−10%**, and its vein sites open to you.

### The fight

- **Rule (b)** (`05-combat.md`, Enemies): the lord stands at the **region's top level**, with **2 followers** at **top − 5**. A party arriving at **top − 3** (the region's natural level) fights the standard set piece: **56–64%** for a full party of 4 (you and **3 companions**, the new cap).
- The lord is a **cultivator or beast with arts**, by the boss rules: the same arts and mechanics as players, no multipliers. It has a charged attack and a phase at 50% HP (`22-bestiary.md`, Bosses).
- **Finding it:** the lord's seat is a location in the region (`12-world-map.md`, locations); `CHALLENGE_LORD` there. Losing is a normal defeat (an injury), not a death fight, unless the lord is demonic and Ruthless.
- **Sect-held regions:** the lord is the controlling sect's **appointed warden**, and the challenge is a **sanctioned duel** (no standing lost; +10 standing if you win). A demonic sect's warden is a real fight: winning costs **−20 standing** with that sect.

### The lords

The first region (**Stonebrook Valley**) has no lord: no sect cares about it, and its bandit chief is an ordinary boss. A life's **origin region** is also free for that life (you were born there).

| Region | Tier | Levels | Lord (Lv) | Kind | Followers (Lv) |
|---|---|---|---|---|---|
| Riverbend Town | 1 | 2–6 | **Warden Lu of the Green Reed** (6) | Green Reed's appointed warden (Fist, Wood); a sanctioned duel | 2 sect guards (1) |
| Misty Pine Hills | 1 | 3–8 | **The White-Browed Monkey King** (8) | Great beast | 2 spirit monkeys (3) |
| Old Iron Mine | 1 | 5–10 | **Overseer Gao** (10) | Blood River's warden (Blood Refining); a real fight | 2 demonic guards (5) |
| Cloudrest City | 2 | 8–14 | **Gate Warden Bai of Azure Cloud** (14) | Azure Cloud's warden (Sword); a sanctioned duel | 2 sect disciples (9) |
| Black Wind Forest | 2 | 11–15 | **The Mother of Shadows** (15) | Great beast (spider) | 2 shadow spiders (10) |
| Jade Spring Valley | 2 | 13–18 | **Garden Warden Qing of Jade Spring** (18) | Jade Spring's warden (Water); a sanctioned duel | 2 sect disciples (13) |
| Thousand Sword Peak | 3 | 19–25 | **The Sword Tomb Keeper** (25) | Thousand Sword's trial master (Sword); a sanctioned duel | 2 sword servants (20) |
| Blood River Marsh | 3 | 20–27 | **Elder Xue of the Stilt Halls** (27) | Blood River elder (Blood Refining, Corpse); a real fight | 2 blood disciples (22) |
| Red Sand Desert | 3 | 22–28 | **The Red Sand Wyrm** (28) | Great beast (Earth, Fire) | 2 sand scorpions (23) |
| Sunken Palace Lake | 4 | 28–34 | **The Drowned Admiral** (34) | Undead cultivator (Water, Ice) | 2 drowned soldiers (29) |
| Deep Beast Mountains | 4 | 30–36 | **The Thunder-Horn Beast King** (36) | Great beast that speaks (Thunder, Iron Body) | 2 horned beasts (31) |
| Ancient Battlefield | 5 | 40–47 | **The General Who Did Not Fall** (47) | Undead immortal (Spear, Saber) | 2 rusted captains (42) |
| Heaven's Rift | 6 | 50–58 | **The Rift Warden** (58) | A remnant of the sky-breakers (Thunder, Sword) | 2 tribulation shades (53) |

- **Discovered regions** (`21-ai-discovery.md`) get a lord from the engine's skeleton (a template at the region's top level, its arts by the region's element and controller); the AI names it and writes its line.
- Overseer Gao, the Mother of Shadows and others are already bosses in `22-bestiary.md`; as lords they keep their drops and gain the signature treasure.

## Built (17 November 2026)

- **Cave abodes:** `CLAIM_ABODE` / `SEIZE_ABODE` (a fight: 3 outpost disciples for a sect's vein, a cultivator and a follower otherwise) / `BUILD_ABODE` / `COLLECT_ABODE` / `ABANDON_ABODE`; veins on regions (Misty Pine Minor, Jade Spring Middle, tier 3 Middle, tier 4–6 Major) and found spirit veins (Minor); the abode as a meditation and breakthrough place; the Alchemy and Refining Rooms in crafting; the yearly raid; the legacy site and the empty years on death. Engine: `world/abode/Abodes.java`; the UI's Journey tab shows the abode panel. A seized sect vein costs −30 standing with that sect (wars over it come with section 2). The Region Lord check is a hook (`regionOpen`) until section 5.
- **Founding a sect:** `FOUND_SECT` at the seat (choice = name, branch = the founding art) / `RECRUIT` / `TAKE_DISCIPLE` / `PROMOTE_DISCIPLE` / `POST_MISSION` (choice = type, item = danger, mission = disciple, count = tier) / `SECT_BUILD` / `SECT_STIPEND` (HALF, FULL, GENEROUS) / `SECT_TREASURY` (TAKE, GIVE) / `DECLARE_WAR` / `RETURN_TO_SECT`. Engine: `world/sect/OwnSects.java` (rules) and `OwnSect.java` (kept in `WorldState.ownSects`, so it outlives its founder); the game knows each founded sect as an ordinary sect (`OwnSects.asSect`: names, wars, the region's places). The UI's Sect tab shows it, and the founding offer. How the build settled what the draft left open:
  - **The seat's yield goes to the treasury**, not the abode's bank. The abode's **Gathering Array and the sect's Gathering Hall add**: +50% each, **+100% together**.
  - **Posting and assigning are one action:** a mission is posted with the disciple who takes it. Its level is its tier's middle layer (10 × tier − 5); it pays the treasury **2 / 4 / 8 × D(tier)** stones at normal / elite / boss danger and lasts 30 / 45 / 60 days. The disciple's own contribution isn't tracked.
  - **The grade rises by itself** on the monthly tick once the sect meets the next one (the yearly report says so).
  - **Recruiting** is paid from the treasury first, then from your own stones; candidates come at the region's levels under the disciples' cap. A new rite sends the last one's candidates home.
  - **Disciples' mood:** an NPC's `mood` adds to its affinity: an unpaid month −10, a half stipend −5 a year, a generous one +5, a promotion +5. Being your disciple is +20.
  - **Wars:** a hostile sect declares on the yearly roll (5% each: the Blood River for a righteous sect, the righteous sects for a demonic one, both for a neutral sect once it's Middling; 15% for a sect this life took a vein from). Strength is the disciples' levels plus a living founder's (×1.25 with the Grand Protective Array) against an NPC sect's 12 × its tier's middle layer; your hunts tilt it as before. A win pays **25 × D(the enemy's tier)**.
  - **The founder's death:** the highest-ranked disciple leads, the sect keeps its seat (the vein is held by the sect), and a later life can come home (`RETURN_TO_SECT`) at Core rank with the old quarters as its abode.
  - **Not built yet:** the Great sect's siege fight and a vein won in a war (with section 5), reputation from contests and lords, a disciple as your sect companion, the Scripture Pavilion's second art (it gives growth only), the AI-written card for a founded sect, and defenders fighting beside you in a raid (the abode's raid rules apply).

## Build order

1. **Cave abodes:** vein sites on regions, `CLAIM_ABODE` / `SEIZE_ABODE` / `COLLECT` / `BUILD`, the abode as a meditation place, the yearly raid, the legacy on death.
2. **Founding a sect:** `FOUND_SECT`, disciples (`RECRUIT`, `PROMOTE_DISCIPLE`), posted missions with simulated outcomes, sect buildings, the monthly treasury, reputation, the War system with the player's sect as a side.
3. **Companion bonds:** affinity sources, the 25/50/75/100 unlocks, refusals, betrayal; personal quests as event chains.
4. **Auctions and artifact spirits:** bidding rounds with NPC rivals, consigning, dormant spirits and their stages.
5. **Region Lords:** the contested state and its closed services and roads, the toll and patrols, `CHALLENGE_LORD`, the lord table, the per-life flag.
6. **Later: the AI life chronicle.**

## Open questions

- **Founding cost** (200 × D(tier), about 197,000 Low stones at tier 4) and the coverage table: to be checked with a progression simulation.
- Whether sect disciples can be **lost to a lord** or a raid when they fight beside you.
