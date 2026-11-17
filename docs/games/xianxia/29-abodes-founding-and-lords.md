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
| **Minor vein** | ×2 | +10% | 0.9 × D(tier) (was 2) | 2 | Misty Pine Hills (the weak vein), small veins found while exploring (`21-ai-discovery.md`, Hidden site) |
| **Middle vein** | ×2.5 | +10% | 1.6 × D(tier) (was 4) | 3 | Jade Spring Valley's spring, one in each tier 3 region |
| **Major vein** | ×3 | +15% | 5 × D(tier) (was 8) | 4 | One in each tier 4–6 region; rare discovered veins |

- **Tier** is the region's tier. A region's vein sites are listed on its card (`regions.json` gets a `veins` list: grade and whether a sect or an NPC holds it).
- A discovered region gets 0–2 vein sites by its tier (the engine rolls them; the AI names them).

### Claiming one

- **Needs:** Foundation Establishment (Lv 11+) in either root; the region's Region Lord defeated or the region free (section 5); **one abode per life** (a founded sect's seat counts as it).
- **An empty vein:** `CLAIM_ABODE` pays the cave's cutting: **Minor 30 × D(tier), Middle 60 × D(tier), Major 120 × D(tier)** (a tier 3 Middle vein: 9,600 Low stones).
- **A held vein:** an NPC cultivator or a sect outpost sits on it. `SEIZE_ABODE` is a fight against the holder: an NPC at the region's top level with 1 follower (a rule (b) set piece one notch easier), or a sect outpost (3 disciples at the region's top level −2). Winning takes the vein **and pays half the cutting**; seizing a sect's vein costs **−30 standing** with that sect and may start a war (section 2, Wars).
- **Giving it up:** `ABANDON_ABODE`; the buildings stay for the next owner.

### Living there

- **Meditating at your abode** uses its vein's multiplier and breakthrough bonus, with no rent. The stone yield **accrues while you're away**, up to **12 months** of it (36 with a Stone Vault); `COLLECT` at the abode takes it.
- **The yield and the stone sink** (the yields above were cut *(economy sim, 17 November 2026: `sim-reports/economy-v1.md`)*; meditation's absorption now rises by realm, `06-progression.md`): meditation absorbs 0.1 × D(L) a day, about **3 × D(L) a month** (`06-progression.md`). A Minor vein at a player of its tier's middle layer covers about two thirds of that; a Middle vein all of it and more.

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

## 2. Founding a sect: Sect v2

A sect grows out of an abode: the cave becomes the seat, the vein feeds it, and the cultivator who sat on it becomes its founder. **Sect v2** (17 November 2026, with the user) gives every rank a job of its own and makes buildings need people: a sect runs on **stones** (the vein and the buildings), **manpower** (disciples staffing them) and **prestige** (reputation, which raises the grade). Light management: the founder sets policy and counts; the game places people and the monthly and yearly ticks play it out.

### Founding

- **Needs:** Nascent Soul (Lv 31+); an abode on a **Middle or Major vein** (the seat); **not a member of another sect**; an **art at Lv 30+** to teach (the founding art). Founding in another sect's region makes it **Wary** (−10 standing).
- **Cost:** **200 × D(tier)** of the seat's region (a tier 4 seat: about 197,000 Low stones), and a name.
- `FOUND_SECT` makes a **Minor sect**, the founder its Sect Master.
- **The abode's buildings merge into the sect's** at level 1 (user, 17 November 2026): Gathering Array → **Vein Array**, Defensive Formation → **Protective Array**, Stone Vault → **Sect Vault**, Herb Garden → **Spirit Fields**, Alchemy Room → **Pill Hall**, Refining Room → **Forge**. One set, no double bonuses: from then on the seat's works are the sect's (`BUILD_ABODE` is refused at a seat; crafting there uses the Pill Hall and the Forge as its rooms). Merged buildings may go past the grade's slots; new ones wait for room.

### Grades

| Grade | Disciples | Building slots | Missions at once | The vein | To rise |
|---|---|---|---|---|---|
| **Minor sect** | up to **6** | **3** | 2 | ×1 | — |
| **Middling sect** | up to **15** | **5** | 4 | ×1.5 | Reputation **500**, 10 disciples, a Core disciple, the founder at Lv 41+ |
| **Great sect** | up to **40** | **8** | 6 | ×2 | Reputation **2,000**, 30 disciples, an Elder, a war won, the founder at Lv 51+ |

The **Vein Array needs no slot** (it's the seat's heart). A sect without disciples never rises past Minor, so the vein's ×1.5 and ×2 are only reached through people.

### Ranks and their jobs

| Rank | Its job | Stipend a month (days of income at its own layer) |
|---|---|---|
| **Outer** | **Labour:** the Vein Array, the Spirit Fields, the Mine | **1** |
| **Inner** | **Specialists:** alchemists in the Pill Hall, smiths in the Forge, array masters on the Protective Array; normal and elite missions | **2** |
| **Core** | **The elite:** boss missions, the Arena's contest, champions in war duels, the Martial Hall; can travel with you as a companion; the heirs | **4** |
| **Elder** | **Masters:** heads one hall (**+50%** to its output and **+50%** to its staff's growth), guards the seat; a champion | **8** |
| **You (Sect Leader)** | Policy: the vein split, the stipend dial, the counts at each post, buildings, the Training Hall; your tithe; your realm caps the grade | — |

- **The stipend table is a founded sect's own** (sim, 17 November 2026): a joined sect pays its members by the weekly table (an Elder 8 days of income **a week**), which no seat's production can carry; a founded sect pays **a month**. It still follows each disciple's **own layer**, so letting disciples grow past the seat's tier costs more (the Training Hall's hold).
- **The stipend dial** (`SECT_STIPEND`): **Low** (×0.5: moods −5 a year, more leave), **Normal**, **Generous** (×1.5: moods +5 a year, +1 candidate at +2 levels, growth ×1.2).
- **Posts are placed by the game** (`SECT_POSTS`: a building and how many you want there; default every slot): Elders first at the halls they head (`SECT_HEAD`), then the Vein Array, the halls (the best alchemist to the Pill Hall, the best smith to the Forge), the Protective Array, the fields, the Mine, the Arena and the Martial Hall, by rank and fitness. The rest are **idle and still draw their stipend**: recruit for the posts you've built.
- **A Core disciple or an Elder can travel with you** (`SECT_COMPANION` with its id): it takes **one of your 3 companion slots** and leaves its post until dismissed.

### Buildings (sect)

Levels 1–3 (the Training Hall 1–6); a level costs **base × 2^(level − 1) × D(seat tier)**; each takes a month (the old level keeps working meanwhile). A building's output scales with how many of its slots are filled.

| Building | Base cost | Staff (Lv 1 / 2 / 3) | What it does |
|---|---|---|---|
| **Vein Array** | 60 D | 2 / 4 / 6 Outer | The vein's yield: **half** untended or unbuilt, **full** when staffed, **+25%** a level above 1; × the grade |
| **Spirit Fields** | 30 D | 3 / 5 / 8 Outer | Grows the seat region's **herbs**: **1.5 × D(10 × tier)** of them a worker a month, **×1 / ×1.25 / ×1.5** by level *(maxed-sect rework, 17 November 2026)* |
| **Mine** | 30 D | 3 / 5 / 8 Outer | Only where the region has **ore**: the same in ore, **×1 / ×1.25 / ×1.5** by level *(maxed-sect rework, 17 November 2026)* |
| **Pill Hall** | 60 D | 1 / 2 / 3 Inner | **Real crafting:** each alchemist makes **2 attempts** a month (3 with an Elder) at the best Alchemy recipe its job level reaches (up to the seat's tier), with the store's herbs (missing ones bought from the treasury), on the real quality roll (its job level, the hall's furnace +10, an Elder +10, the herbs' grade, and **+10 / +20 at a hall of level 2 / 3**: better furnaces *(maxed-sect rework, 17 November 2026)*). **Pills are sold** or **fed to the disciples** (growth) |
| **Forge** | 60 D | 1 / 2 / 3 Inner | The same with Craft (and **+10 / +20** to the roll at level 2 / 3): **1 attempt** a month (2 with an Elder); **gear is sold** or **given out** (the armoury: war strength) |
| **Meditation Chambers** | 50 D | — | The disciples' share of the vein turns into growth: up to **×2** at level 3 (×1.25 at most without them) |
| **Scripture Pavilion** | 80 D | an Elder heads it | Disciples grow **+25%**; a **2nd** art at level 2, a **3rd** at level 3 (`SECT_ART`: an art you have at Lv 30+) |
| **Training Hall** | 20 D | — | **Level n lets disciples grow to realm n** (layer 10n), still capped at your level −3; **no hall, no growth**. `SECT_TRAINING_HOLD` holds it lower (growth and stipends wait until you move to a richer seat) |
| **Mission Hall** | 40 D | — | **+1 mission** at once and **+5%** success a level |
| **Arena** | 100 D | 1 / 2 / 3 Core | Middling and up: a **yearly contest**, **+20 reputation** per Core disciple in it, a talented recruit at the next rite, and **entry fees and spectators: 5 × D(10 × tier) per Core entrant × the grade's weight (Middling 1.5, Great 2)**, paid into the treasury on the contest *(maxed-sect rework, 17 November 2026)* |
| **Protective Array** | 150 D | 1 / 2 / 2 Inner | War defence **×1.25 / ×1.4 / ×1.5** when staffed |
| **Martial Hall** | 80 D | 2 / 3 / 4 Inner or Core | War strength **+10% a level** (staffed); champions fight a level up per level; **tuition from outside cultivators: 0.25 × D(10 × tier) a level a month**, by how well it's staffed *(maxed-sect rework, 17 November 2026)* |
| **Sect Vault** | 30 D | — | A lost war takes **15% / 10% / 5%** of the treasury, not 25% |

**The chain:** Outer disciples work the vein and the fields → herbs (and ore) fill the store → Inner alchemists and smiths craft them into pills and gear by their **own job levels**, and **gain job XP** as they do (the sect's crafting improves over time) → goods are sold, or fed to disciples / given out → stronger disciples win missions and wars → reputation raises the grade → more slots and the vein's ×1.5 / ×2. Raw materials left at the month's end sell at **60%** of their price; goods the halls made at **18%** (was 25%, and 50% before the economy sim; lowered to offset the halls' quality bonus *(maxed-sect rework, 17 November 2026)*).

**Only buildings that would plausibly earn money earn it** (the user's rule): the Vein Array, Spirit Fields, Mine, Pill Hall and Forge (production), the Arena (contest fees) and the Martial Hall (tuition), plus missions through the Mission Hall. The Protective Array, Training Hall, Scripture Pavilion, Meditation Chambers and Sect Vault earn nothing. **Target: a fully maxed Great sect at a seat of its own realm profits about 20–40% over its stipends at any tier** (measured +28–33% at tiers 4–6, `sim-reports/economy-v2.md`).

### The vein split and the month

- **The split** (`SECT_SPLIT`, tithe / treasury / disciples, default **40 / 40 / 20**): the founder's **tithe is paid straight into your stones each month, wherever you are**; the treasury's share pays stipends and buildings; the disciples' share feeds their growth.
- **Every 30 days:** missions due are settled; the game places the disciples; the vein yields and is split; the fields grow and the halls craft; what's left is sold; stipends are paid. An unpaid month sours every disciple (mood −10) and puts the treasury in debt.
- **Each building shows last month's output, its staff's stipends and the difference** in the Sect tab.

**What the code computes** (`OwnSectsTest.theExampleLayoutsPay`, a tier 4 Major seat in Deep Beast Mountains, the tithe plus the treasury's change, averaged over 12 months):

| Layout | Staff | A month |
|---|---|---|
| Empty (no buildings, no disciples) | — | **~3,150** (the vein untended) |
| **Minor:** Vein Array, Spirit Fields, Pill Hall (level 1) | 4 Outer (Lv 30), 1 Inner alchemist (Lv 32, Alchemy 7) | **~38,800** |
| **Middling:** the three at level 2, a Mission Hall, a Sect Vault | 8 Outer, 3 Inner, 1 Core (Lv 38) | **~48,700** |
| **Great:** the three at level 3, a Forge 3, a Protective Array, a Martial Hall; Elders heading the Pill Hall and the Vein Array | 25 Outer, 8 Inner, 4 Core, 2 Elders (Lv 40) | **~124,600** |

The Pill Hall carried most of it: a single good batch of tier 4 pills was worth tens of thousands. **After the economy sim** *(economy sim, 17 November 2026: `sim-reports/economy-v1.md`)*: the halls make 1 attempt a month per alchemist (was 2) and sell their goods for 25% of the price (was 50%), and veins yield less. The same layouts now make about **~2,000** (empty), **~13,500** (Minor), **~15,600** (Middling) and **~1,500** (Great: its two Lv 40 Elders cost ~19,600 a month each, so a Great sect pays off at its own realm, not on a tier 4 seat).

### Missions

- `POST_MISSION` (type, danger, tier; the disciple may be left to the game: the strongest free Inner disciple or above, Core and above for a boss). Success **60% + 8% per layer above the mission** (−8% below), elite −15%, boss −30%, **+5% a Mission Hall level**, clamped 10–95%.
- **Success** pays the treasury **2 / 4 / 8 × D(tier)** (normal / elite / boss) and reputation +5; the disciple may grow a layer (under the Training Hall's cap). **Failure:** reputation −10 and an injury (30–90 days); at boss danger it dies one time in five.

### Reputation and alignment

- **Reputation:** +5 a successful mission, +20 a Core disciple in the Arena's contest, +50 a war won; −10 a failed mission, −100 a war lost, −30 a defection.
- **Alignment** follows the founder's karma: righteous, neutral or demonic; it decides which sects may declare war.

### Wars

- Wars as before (`WorldState.wars`: declared by a hostile sect on the yearly roll, or by you with `DECLARE_WAR` for 50 × D(tier)).
- **Strength:** **Outer 1, Inner 3, Core 8, Elder 20** each, weighted by level (×1 at layer 30, between ×0.5 and ×2), a living founder as 30; × the staffed Protective Array; × the staffed Martial Hall; + half a point for each piece in the armoury (up to one a disciple). An NPC sect is **45** at its region's middle layer.
- **Champion duels** when the war is decided (`SECT_POSTS` with `DUELS`: 1–3, default 3): you (if alive), then your Core disciples and Elders, strongest first, each against an enemy champion at the enemy's middle layer +3, **played out on the battle engine** (both sides by the planner). **Each duel won shifts the odds 15%** toward you, each lost 15% away.
- **Losing:** 25% of the treasury (less with a Sect Vault), a building down for a month, reputation −100, and each Inner-or-higher disciple may be **wounded** (25%, 60 days) or **killed** (3%). The sect is never taken. **Winning:** 25 × D(the enemy's tier), reputation +50.

### Relocation

No outposts: a sect that outgrows its seat **moves** (user, 17 November 2026).

- Go to a Middle or Major vein elsewhere: its card offers **Move the sect here** (`RELOCATE_SECT`). This is the **one exception to one abode per life**: the new vein becomes the seat.
- An **empty** vein is taken at once; a **held** one is taken in the **seizure fight** (as for an abode). Either way the treasury (then you) pays its cutting (half for a seized one) **plus half of every building's cost** at the new tier: they're rebuilt at **their levels**.
- The sect is **in transit for 90 days, +60 for each tier** between the old seat and the new: no yield, no work, no missions, stipends still paid. Disciples, the treasury, reputation and grade come along; the old vein empties (its cave stays for whoever comes).
- **Region Lords** (section 5): a region holding your sect's seat counts as free (a hook, `seatRegion`, for that step).

### When the founder dies

- The sect **lives on** as an NPC sect under its highest-ranked disciple, with its seat, arts and card; the tithe stops.
- A later life can come back through a **past-life connection** (`RETURN_TO_SECT`): it joins at **Core rank**, with the founder's old quarters as a free cave.

### The economy's target curve

**Measured** (economy sim, 17 November 2026, `sim-reports/economy-v1.md`; coverage against what meditation absorbs at the new rates): solo 0.85 / 0.89 / 0.74 / 0.61 / 0.48 / 0.35 by realm; + abode 1.26 / 1.51 / 1.12 / 1.04 / 0.88 / 0.59; Minor sect 1.02 / 1.26 / 0.84 (realms 4–6); Middling 1.55 / 1.63 / 1.25; Great 1.12 / 2.92 / 2.06. On target except Minor a little low at realms 4 and 6.

Late-game layer costs outpace a lone cultivator's income, so a sect is the efficient path without being forced. The measure is **stone coverage**: stones a month gained, against the **3 × D(L)** a month meditation absorbs.

| Realm | Solo | + an abode (Middle vein, Gathering Array) | + a Minor sect | + a Middling / Great sect |
|---|---|---|---|---|
| 1–2 | 0.8–1.0 | — | — | — |
| 3 Core Formation | 0.7 | 1.2 | — | — |
| 4 Nascent Soul | 0.6 | 1.0 | 1.4 | — |
| 5 Soul Transformation | **0.5** | 0.8 | 1.2 | **1.6** (Middling) |
| 6 Ascension | 0.35 | 0.6 | 1.0 | **1.5–2.0** (Great) |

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
- **Sect v2 (built 17 November 2026, ng-api 9b88b61):** section 2 above is the built design. Engine: `OwnSects` (rules), `OwnSect` (state, v1 sects migrated), `SectWorks` (the chain: fields, mine, real crafting in the halls); actions `SECT_POSTS`, `SECT_HEAD`, `SECT_SPLIT`, `SECT_TRAINING_HOLD`, `SECT_HALL_USE`, `SECT_ART`, `RELOCATE_SECT`, `SECT_COMPANION` with a disciple id, and `SECT_STIPEND` LOW / NORMAL / GENEROUS. Where the build differs from the brief: a founded sect's **own monthly stipend table** (1 / 2 / 4 / 8 days a month); the Vein Array takes no slot; **no Training Hall, no growth**; defenders are gone (the Protective Array's masters replace them); champion duels are played by the planner on both sides (your own duel isn't interactive yet); a war won pays stones only (a vein won waits for section 5); raids on the seat still use the abode's raid rules (now with no buildings of its own, they take only the herb stock).
- **Auctions and artifact spirits (built 17 November 2026):** section 4 above, with these choices:
  - **Bidding** is `BID` at an auction house on a season's first 10 days: `choice` OPEN with `shop` and `item` (the lot) opens it at 70% of the price; then RAISE (+10% of the price), RAISE_HARD (+25%) or PASS. The open lot is saved on the world (`WorldState.auction`) and holds the player like an event: nothing but `BID` until it's won, lost or unsold. Rules in `world/item/Auctions.java`.
  - **Rivals:** 2–4: one of your two rivals if alive, the region's named cultivators, then new faces at the lot's tier. Budgets 0.8–1.6 × the price (Greedy/Ambitious ×1.2, Cautious ×0.8), hidden; traits are shown. After each raise **the rival with the deepest pocket that can top it answers** (one raise a round); Cautious ones drop out half the time once the bid passes the price. **Pass** lets the rivals finish it among themselves; if nobody will pay the opening bid the lot is unsold and stays at its fixed price after the bidding days.
  - **Sold lots** (to you or a rival) leave the list for the season (`WorldState.auctionSold`); on the bidding days the lots can't be bought at their price.
  - **Grudges:** each rival who bid and lost to you takes −5 mood (−10 if it's one of your rivals). **The robbery:** a lot worth 20 × D(tier) or more, 10% for each Vengeful or Ruthless rival you outbid: it waits in the lane outside (a duel on battle5); lose and it takes the lot (and its spirit).
  - **Consigning:** `CONSIGN` (shop, item) at an auction house: not soul-bound, not worn; the fee is 10% of the price; it sells after the next season's bidding days for 90–150% of the price, paid wherever you are (`CharacterSheet.consigned`).
  - **Artifact spirits** (`world/item/Spirits.java`, `CharacterSheet.spirits` by item key, kept in step when the item is refined): sources built so far are **auction lots of tier 4+ gear (5%)**; Region Lords' signature drops, secret realm hearts and legacy items come with their steps (`Spirits.create` is the hook). **Awakened** (30 wins worn, 15 soul-bound; one awake at a time) = the treasure fights **a grade higher** (Peak stays Peak); **Aware** (100) = **+5%** to the attributes it leans on (a weapon: Strength and Essence; armour: Vitality, Physique, Divine Sense); **Kindred** (250, and a breakthrough taken with it worn) = **another +5%** (a weapon: Agility and Comprehension; armour: Vitality). The Kindred warning (like a Close companion) waits for the companions step. **On death** a soul-bound treasure's spirit keeps its stage in the legacy (`WorldState.spiritMemory`), any other falls dormant; it comes back with the treasure when the legacy is found.
  - **Names and voices** come from a table (15 × 15 names, five tempers with a line per stage); `Spirits.create` / `Spirits.voice` are where the AI card writer (`21-ai-discovery.md`) can take over. Numbers stay the engine's.
  - **UI:** the Market tab bids on the bidding days and consigns at an auction house; the bidding panel shows the rivals (traits, out, leading), the last rounds and the three moves; spirits show on the Inventory tab with stage, wins, fights to the next stage and the voice line.
- **Companion bonds (built 17 November 2026):** section 3 above, in `world/life/Bonds.java` (rules) and the service, with these choices:
  - **Affinity** is the NPC card's (facts + `mood`); bonds move `mood`. A fight won together **+1**, falling beside you **−10**, a month on the road together **+1**, the personal quest **+20**, a gift **+2 to +10** (`GIFT` choice = companion, item = a stack in your pack; by its price against a day of the companion's income), dismissing **−10**, a refusal −10 (it leaves) or −5 (it argues), a choice it likes **+3** (Kind: good karma; Ruthless: cruel karma; Greedy: stones gained). **Sworn after ten wins** is now **+15** on the card (it was +70, which jumped every sworn companion to the top).
  - **Marks** fire once a life (facts `bond25:<life>` …) with a scene. **Trusted (25):** it shares its art: the **next volume of its manual**, up to what its own realm knows (not a free branch level: the art-point ledger has no free levels outside a kept insight); with no art of its own it tells the rumours of its home region. **Close (50):** its **personal quest**, and **warnings**. **Bonded (75):** **+10% damage while you're below half HP** (`Fighter.guardian`, battle5), it **follows you into secret realms** (only Bonded companions go inside; the realm boss counts only them), and it **argues instead of leaving** when it refuses. **Sworn (100):** a **Dao companion** (opposite sex and willing: not Proud and Ambitious together; one a life) or a **sworn sibling**; meditating while it travels with you **+20% / +10%** (the companion's own growth bonus isn't built).
  - **The character's sex** is chosen at the start (`StartLifeRequest.gender`, the start screen's Male / Female / Either), else rolled from the world seed (apart from the world's own sequence, so fixed-seed runs play the same).
  - **Personal quests** come from three templates by the companion's goal: **GATHER** (revenge-free goals about herbs, manuals, relics, realms: bring 3 materials of its tier), **JOURNEY** (go together to a region of its tier or lower, 3 days there), **HUNT** (avenge, beat, feed on, steal: face a named foe one level above it, a duel on battle5 in the quest's region). `COMPANION_QUEST` (choice = companion) does it when it's ready; done: **+20** and **5 × D(its tier)** stones. The text is the engine's template with its goal; the narrator could rewrite it later.
  - **Warnings:** a Close companion (or a **Kindred artifact spirit** you wear) sees an **ambush** coming (a night attack, an auction robber, a past-life hunter): no surprise wound, and your side acts first in the first round (`OpenFight.warned`). Before a betrayal, always **a cold year, then a confrontation**, and only then the yearly roll (**5%**, ×2 Greedy/Ruthless/Ambitious); at the confrontation a Close companion or a Kindred spirit names the one to watch.
  - **Betrayal:** a Greedy one steals **20%** of your stones and flees; a Ruthless one **turns on you** (a rival from then on, with a grudge); the rest flee. Below 0 a companion may also simply leave (10% a month).
  - **Refusals:** a Kind companion refuses an **evil choice** (an event outcome with negative karma); a Loyal one an act **against its sect** (an event choice that lowers your standing with it, seizing its sect's vein, declaring war on it); a Cautious one a **death or killer's fight against a stronger enemy** (it sits that fight out). Bonded ones argue and stay but don't take part; the rest leave.
  - **The past life:** a Dao companion or sworn sibling alive when you die keeps a **past bond**: affinity **50** for the next life, and it **finds you first** (it's recognised before anyone else, at any realm), then is an ordinary friend you can ask to travel with you.
  - **Not built:** "romancing another" (the game has no other romance), killing its sect's members as such (only through standing), the unpaid hired guard (guards leave when their hire ends).
  - **UI:** the Inventory tab's companion card shows the mark and an affinity meter, the vow, what its marks give, its quest with Do it / Face them, any cold warning, and a gift from the pack; the start screen asks the character's sex.
- **Region Lords (built 17 November 2026):** section 5 above, in `world/explore/Lords.java` (rules) with the table in `lords.json`, and the service. How the build settled it:
  - **The table** is section 5's, on the new arts: Warden Lu (Fist), the Monkey King (a Pack beast), Overseer Gao (Saber), Gate Warden Bai (Sword), the Mother of Shadows (Venomous), Garden Warden Qing (Water, with Fist guards: three Water healers never finished a fight), the Sword Tomb Keeper (Sword), Elder Xue (Corpse; **the one fight to the death**), the Red Sand Wyrm (a Brute beast), the Drowned Admiral (Water), the Thunder-Horn Beast King (Thunder), the General Who Did Not Fall (Spear), the Rift Warden (Thunder with tribulation shades). A **discovered region** gets a warden of its controlling sect (on the sect's first art) or an old beast.
  - **Free for this life** (`freeBecause`): no lord (Stonebrook), its lord beaten by this life (`CharacterSheet.lordsDown`, a new life starts empty), the life's **origin region**, a region where **a sect of this soul** (this life's or a past life's, `WorldState.ownSects`) has its seat, or membership of the region's controlling sect.
  - **Contested:** shops, auctions (opening a lot), consigning, commissions and hired guards refuse with the lord's name; abode claims, seizures and sect relocation there are refused (`regionOpen`); a found spirit vein there gives no meditation bonus; **roads (and uncharted exits) to a higher tier** are closed from it. Travel, exploring, fighting and gathering go on.
  - **The lord's men:** after exploring, meditating, resting or crafting there (and on arriving), **10% a day** (one stop per stretch) they stop you: you pay the toll (**2 × D(tier)**) if you choose to and can (`SET_TOLLS` PAY / FIGHT), else you fight a patrol of 2 of the lord's followers.
  - **`CHALLENGE_LORD`** in the region: rule (b)'s set piece (the lord above a party at the region's top − 3, 2 followers at top − 5, companions up to 3), the lord **kept inside the party's realm** (across the realm line it's a wall: the sweep's Misty Pine and Old Iron Mine lords at Lv 12 won 0%). Losing is a normal defeat (an injury), except Elder Xue's death fight.
  - **Tuning:** a cultivator of a level is stronger than a great beast or an undead on a monster family of the same level, so each lord carries an `edge` (levels above rule (b), inside the realm) and, for a lord already at its realm's top, a `followerEdge`. The sweep (`EnemySweepTest.bossesAndLords`, a party of 4 at the natural level, 24 fights × 4 arts): Riverbend 55%, Misty Pine 84% (one step harder gave 43%), Old Iron Mine 72%, Cloudrest 51%, Black Wind 51%, Jade Spring 61%, Thousand Sword 54%, Blood River 70%, Red Sand 69%, Deep Beast 59%, Sunken Palace 51%, Ancient Battlefield 53%, Heaven's Rift 64%: about **61%** on average, rule (b)'s 56–64%.
  - **Won:** the region is free for the life; its shops are **−10%** for you; the lord's **signature treasure** (a High, sometimes Peak, piece of the region's tier and the lord's slot) with a **dormant artifact spirit** (`Spirits.create`); a sanctioned duel **+10 standing** with the warden's sect, a demonic warden **−20**; a founder's sect **+10 reputation**.
  - **Wars:** a war won now takes a vein **40%** of the time: one Middle or Major vein the beaten sect holds becomes the winner's, to move its seat to with `RELOCATE_SECT` and no seizure (no outposts: it yields nothing until the sect moves there).
  - **UI:** the Map tab lists every lord (status, why it's free, its level and followers, sanctioned or a death fight), and in a contested region **Challenge** and the toll choice; shops and roads say why they're closed.
  - **Not built:** the lord's charged attack and 50% phase (`22-bestiary.md`), the AI-written card for a discovered region's lord, and the lords' own existing boss drops beside the treasure.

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
