# Grid Combat: Draft v0.1

A rework of the whole fight: fighters stand on a board, and where they stand matters. This doc replaces the "no grid or positions" rule of `05-combat.md`. What it doesn't change (stats, the damage order, elements, AP per realm, stakes) stays in `05-combat.md` until this design is built and the two are merged. All numbers are placeholders.

The user's ten points (15 November 2026) are the brief; they're marked **(brief)**. The rest are proposals, marked **(proposed)**, to keep or change. Four were decided the same day (Decided, at the end).

## Why

- Without positions, every fight is "pick the best skill on the best target". A board adds a second question every turn: **where do I stand?**
- Movement costs AP, so every step is a technique not used. That is the trade-off the AP system was built for.
- The board lets skills do new things: push, pull, block a path, fill tiles with fire or water, hide behind a rock (point 9 of the brief).
- The arts are rebuilt from zero for it, starting with **Water** and **Wind** (point 6 of the brief).

## The board

| Rule | Value |
|---|---|
| Size **(decided 16 November 2026)** | **20 columns × 16 rows** (doubled from the first draft's 10 × 8, which a bow's reach covered almost whole). About 20 obstacles |
| Start **(proposed)** | The player's side in the 2 columns on the left, the enemy's in the 2 on the right: about 17 tiles apart on the 20-wide board. An ambush puts the ambushers closer (4 tiles) or on two sides |
| Directions **(proposed)** | **8 directions**: a diagonal step costs the same as a straight one, and range is counted the same way (a square, not a diamond). Easier to read when hovering than counting a diagonal as 1.5 |
| Corners **(proposed)** | A diagonal step can't squeeze between two blocking tiles |
| One per tile | A fighter fills its tile. Allies can be walked through but not stopped on; enemies block. Big bosses later may fill 2 × 2 |
| Edges | The board's edge is a wall: nothing is pushed off it (pushes into it collide, below) |

### Obstacles (brief, point 5)

A board gets 4–8 obstacles, from the region (a forest has trees, a cave has pillars, a town has crates and walls).

| Obstacle | Walk through | Sight through | Notes |
|---|---|---|---|
| **Rock / pillar / wall** | No | No | Hard cover |
| **Tree** | No | No | Can burn later (Fire), then it's ash |
| **Tall grass / reeds** | Yes | No | Hides whoever stands in it until they attack or someone is next to them |
| **Crate / barrel** | No | Yes | Can be broken (some HP), pushed into, or blown up later (oil barrels and Fire) |

### Line of sight and fog (brief, point 5)

- A tile is **in sight** if a straight line from your tile's centre to its centre crosses no sight-blocking obstacle **(proposed)**. Fighters don't block sight (a later "cover" rule could change that).
- **Your side sees what any of its fighters sees** **(proposed)**. An enemy nobody on your side can see isn't shown: its tile shows only where it was **last seen**, faded.
- **Targeting needs sight.** You can't attack or cast at what you can't see. An area spell can still land on a tile you see and catch someone hidden next to it.
- The enemy follows the same rules: its AI only knows what its side sees. Hiding works against it too.

## Moving (brief, points 1 and 8)

- **1 AP = 1 tile** (brief).
- Moving costs AP like any action, so a turn mixes steps and techniques in any order: step, cast, step back.
- **Hover preview** (brief, point 8): on your turn, with no skill selected, hovering a tile shows the shortest path, its AP cost, and whether it crosses a surface or ends next to an enemy.
- **Surfaces in the way** apply when you step on them (below). The path preview avoids them when it can and warns when it can't.
- **First round (proposed):** drop the old "half AP in the first round" rule. It stopped the first side from wiping the other before it acted; the distance between the sides does that now.
- **Opportunity strikes (decided):** stepping out of a tile next to an enemy that has reaction AP left lets it strike you once (its basic attack, 1 of its reaction AP). Without this, melee can't hold anyone: a mage steps away and casts every turn. Wind gets ways around it (Wind Step, below), and so will other arts (a Disengage).

## Ranges (brief, points 2–4)

Every attack and skill has a range, counted in tiles the 8-direction way.

| Attack | Range | Accuracy |
|---|---|---|
| **Melee weapons, bare hands** (sword, saber, staff, shield, fist) | 1 (next to the target, diagonals count) | As now |
| **Long melee** (spear, later glaive and whip) | 1–2 (brief) | As now |
| **Bow** | Best at 2–7 (brief); up to 10 | −10% to hit per tile outside 2–7, near or far (brief, point 3) |
| **Hidden weapons** (needles, darts) | Best at 2–5; up to 7 | −10% per tile past 5 |
| **Projectile spells** (Water Bullet, Wind Blade: anything that flies to its target) | Per skill: a best band and a reach (brief, point 4) | Like a bow: penalties too near and too far (decided) |
| **Other spells** (they appear at the target: Water Prison, an eruption) | Per skill; out of range can't be cast | Don't roll to hit; can still be dodged |
| **Self / aura** | 0, or an area around you | — |

### Hitting and missing (decided 15 November 2026)

Today nothing misses except a **dodge** (a reaction). On the grid, **every projectile** can miss: arrows, needles, thrown weapons, and spells that fly to their target.

- **A projectile rolls to hit:** 100%, minus its range penalties (below), −20% if the target is in tall grass, and −30% if the shot passes through or comes out of **Steam**. Then the target may still dodge.
- **Range penalties, for every projectile:** each has a **best band**. Inside it, no penalty. **Too near** or **too far**: −10% per tile outside the band (a band of 3–5: 2 tiles −10%, 1 tile −20%, 6 tiles −10%, 8 tiles −30%), up to its reach. A bow's band is 2–7 with a reach of 10; each projectile skill lists its own.
- **A projectile that misses or is dodged doesn't vanish.** It lands on a **random tile within 2 of the target** (the 5 × 5 square around it, not the target's own tile). Whoever stands there takes the hit, **friend or foe**, with its effects; it can't be dodged, since nobody aimed at them. On an empty tile it does what the skill does to a tile (Water Bullet leaves a puddle on it). An obstacle tile stops it.
- **An elemental projectile that hits a fighter also marks its tile** (decided 16 November 2026), as if it had landed there: Water Bullet leaves a puddle under the target, a fire projectile (the toad's Fire Spit, a future Fireball) sets it burning or turns its water to steam, Spark electrifies the water or steam the target stands in.
- **Melee, and spells that appear at their target** (not projectiles), don't roll to hit; they can be dodged, blocked or warded off, as now.
- **The hover tooltip shows the final chance** ("Water Bullet · 72% to hit · 140 damage"), and which tiles a miss could land on, so the player can see that a shot next to an ally is a risk.

### Areas

Area skills get a shape instead of "all enemies":

| Shape | Example |
|---|---|
| **Single** | One fighter |
| **Circle** (radius 1 = 3 × 3) | A burst on a tile in range |
| **Line** | Every tile from you in one direction, a set length |
| **Cone** | Spreading from you: 1, then 3, then 3 or 5 tiles wide |
| **Around you** | The 8 tiles next to you |

Areas hit **allies too** unless the skill says "enemies only" **(proposed)**. That's what makes placement matter, and Water's heals and Wind's pushes give area skills safer uses.

## Pushing and pulling (brief, point 9)

- **Push n:** the target slides n tiles straight away from the attacker (or from an area's centre).
- **Pull n:** n tiles towards the attacker.
- **Collision:** a slide stopped by an obstacle, the board's edge or another fighter deals **10% of the target's max HP per tile not travelled** to it, and the same to a fighter it hits **(proposed)**. No collision, no damage: the push is the position.
- A slide **over surfaces** applies each surface it crosses: pushing someone into fire is the point.
- A slide **doesn't provoke** opportunity strikes; only walking does.
- **Heavier is harder (proposed):** bosses ignore pushes of 1; Body Refining's high-Physique fighters may resist (a later stat rule, not in the first build).

## Tile surfaces (brief, point 10)

A tile can hold one **ground surface** and, separately, one **cloud**. A fighter **standing on** a surface at the start of its turn, or **stepping onto** it, gets its effect.

| Surface | Made by | Effect on a fighter | Lasts | Reacts with |
|---|---|---|---|---|
| **Water** | Water skills (Water Bullet: 1 tile; Tidal Wave: 3 × 3), rain, rivers on the map | **Wet** | 3 rounds (a puddle) | Fire on **any one** water tile turns **every water tile connected to it** (touching, diagonals count) into **Steam**. Lightning on any one turns every connected water tile into **Electrified water**. An Ice skill on any one **freezes** every connected water tile into **Ice** |
| **Electrified water** | Lightning meets Water | **Wet**, and **lightning damage** (30% of the attack value of whoever electrified it) with a **30% chance of Paralyze (−2 AP** on the fighter's next turn, as every Paralyze) | 2 rounds, then plain water for what's left of the puddle's time | Fire → Steam, as water does |
| **Fire** | Fire skills, burning trees (later) | **Burn** | 3 rounds (brief) | Water puts it out → **Steam**; Wind spreads it (below); Poison → explodes (later) |
| **Poison** | Alchemy, poison beasts (later) | **Poison** | 3 rounds | Fire → explosion (later) |
| **Blood** | A Bleeding fighter leaves it on its tile when hit; anyone who falls leaves it | Nothing by itself | The fight | Blood arts draw on it (later); Ice → frozen blood (later) |
| **Ice** | An Ice skill on water (every connected water tile freezes); later cold regions | A fighter **standing in** the water as it freezes is **Frozen** 1 turn. Stepping onto ice: **25% chance to slip** (Knocked down) | 3 rounds, then water again for what's left of the puddle's time | Fire → Water |
| **Steam** (a cloud) | Fire meets Water | **Wet**; **blocks sight** like an obstacle; a projectile through or out of it −30% to hit | 2 rounds | Lightning on any one steam tile turns **every connected steam tile** into **Electrified steam**; Wind blows it away |
| **Electrified steam** (a cloud) | Lightning meets Steam | Everything Steam does (**Wet**, **blocks sight**, −30% to hit through it), plus **lightning damage** (30% of the attack value of whoever electrified it) and a **30% chance of Paralyze** | 2 rounds, then plain steam for what's left | Wind blows it away |
| **Poison gas** (a cloud) | Later | Poison; blocks sight | 2 rounds | Wind blows it away; Fire → explosion |

- **Chains:** Steam, Electrified water, Electrified steam and Ice spread through **connected** water at once, so a line of puddles is a fuse. Water Bullet's single-tile puddles only connect when they touch; Tidal Wave's 3 × 3 is one connected block.
- In the first build only **Water**, **Blood** and **Steam** can appear from the arts (Water, Wind and Spear), plus **Fire** and **Lightning** from test enemies, so both chains can be tested from day one.
- **Wind and clouds:** a Wind skill passing over a cloud pushes it the same way it pushes fighters, or scatters it.
- **Wind and fire (later):** a Wind skill over a fire surface spreads the fire one tile further along its direction.

## Turns

- **Initiative, AP, reactions and cooldowns stay as in `05-combat.md`; combat Qi is gone** (Costs, below). One fighter at a time, in initiative order.
- **The player acts one action at a time:** a move or a skill, each sent to the server and resolved at once, so the board updates after every click. (Today the client sends a whole turn's moves at once; the grid needs each step's result before the next is chosen.)
- **End turn** is its own button. AP left over becomes reaction AP, as now.
- **Reactions stay:** Block, Dodge, Counter (melee only, so now only from next to the attacker) and Interrupt, with the reaction plan. **Opportunity strike** joins them (above).
- **Guard** stays.
- **Auto-battle** stays for normal fights: the AI moves for you.

### Costs: AP and cooldown, no Qi (decided 15 November 2026)

- **A skill costs AP and has a cooldown. There is no Qi pool in fights.** AP was already the currency every turn is spent in, and on the grid moving spends it too; a second pool only blurred that choice, and a Qi cost that kept pace with damage at every realm was hard to keep right.
- **The stronger the skill, the more AP or the longer its cooldown.** A 1-AP skill with no cooldown is what you use while the rest cool down, so it stays modest. A capstone can be "once per fight".
- **A cooldown is the same at every level**: an upgrade raises power, range or area, never shortens a cooldown.
- **Cooldowns count your turns** (cooldown 2: usable again on your turn after next), as now.
- What used Qi: the basic attack no longer regains Qi (it's the cooldown-free filler); Guard keeps −50% damage taken and gives back nothing; Qi pills and "max Qi" gear bonuses leave fights (reworked later); skills that drained Qi drain AP, or add 1 turn to the target's cooldowns. Blood skills still cost HP. **Essence** keeps Spell attack and Protective Qi.
- "Qi" stays what cultivation is (Qi Refining, breakthroughs); only the fight pool goes.

### Companions (decided)

Companions stay **AI-led**, with a **stance** the player sets before or during a fight: *Stay close* (keep within 2 tiles of you), *Hold the line* (stand between you and the enemy) or *Go for the casters* (chase the enemy's ranged fighters). Controlling them by hand, as in DOS2, would make every fight about three times as long.

### Fleeing (proposed)

- **Flee** stays at 3 AP with its roll, but you have to stand on **your side's edge** (the starting columns) to try. +20% if no enemy is within 3 tiles.
- A guaranteed escape (Blood Escape, an Escape Talisman) still works from anywhere.

## UI interaction (brief, point 7)

| Input | With no skill selected | With a skill selected |
|---|---|---|
| **Hover** a tile | The path there and its AP cost (brief, point 8) | The skill's range shown on the board, its area under the cursor, and the hit chance and damage on whoever is in it |
| **Left click** | On an enemy: the basic attack, if it's in range. On empty ground: nothing | Cast at that tile or fighter; a blessing or heal on an ally (brief) |
| **Right click** | Move there | Cancel the skill |
| **Esc** | — | Cancel the skill |

- **Touch (proposed):** phones have no right click. One tap selects a tile and shows the path or the cast; a second tap on the same tile confirms. A "Move / Act" toggle chooses what a tap means when it's unclear.
- The board shows: fighters with HP bars and statuses, surfaces and clouds, obstacles, the faded last-seen markers, and whose turn it is. Initiative order sits above the board.
- The **fight log** stays beside the board, with "Show calculation" for each hit.

## Statuses the grid needs

New ones, beside those in `04-skills.md`:

| Status | Effect |
|---|---|
| **Rooted** | Can't move (it can still act and turn) |
| **Slowed** (grid meaning) | Each tile costs 2 AP |
| **Knocked down** | Loses its next 2 AP, and standing up is done; can't react until then |
| **Hidden** | In tall grass or a cloud: can't be targeted until seen |
| **Paralyze** (limit) | Each Paralyze costs −2 AP on the fighter's next turn, but a fighter loses **at most 2 AP to Paralyze per turn**, whatever the sources (decided 15 November 2026: Water Bullet and Spark alternating could otherwise lock an enemy out) |
| **Frozen** | Can't move or act for 1 turn. A Physical, Impact or Sword Qi hit on it deals **×2** and breaks it (Shatter, `05-combat.md`) |

Burn, Wet, Poison and the rest stay as they are; surfaces are new ways of putting them on.

## First arts: Water, Wind and Spear (brief, point 6)

Water and Wind are the brief's; **Spear** was added (decided) so a life that starts on the Body side has an art too, and so melee has a real kit to test against bows and spells. The other 27 arts are rebuilt later, one at a time, each from its old doc as a starting point. Only **realm 1 (Lv 1–10)** is designed here; realm 2 and the forks follow after the first playtest.

The arts are being reworked **level by level**, Water first (15 November 2026). **Every level now gives a reward** (decided): the old pattern rewarded even levels only; odd levels now give small upgrades (a longer status, more range, a stronger effect), so an art has 60 rewards instead of 30. A level marked *reworked* is decided; the rest are the first draft, still with the old Qi costs, and will change.

### Water (Qi, Spell, Essence): control and healing; makes water surfaces

| Lv | Skill | Cost | Range · area | Effect |
|---|---|---|---|---|
| **1** *(reworked)* | **Water Bullet** (projectile) | **1 AP, no cooldown** | Best 3–5, reach 8; −10% per tile outside the band · a fighter or a tile; needs sight | On a fighter: 70% Spell, **Wet** 2 rounds, and a **puddle** under it. On an empty tile, or where a miss lands: a **puddle** on that one tile (water, 3 rounds) |
| **2** *(reworked)* | **Undertow** (control; not a projectile) | **2 AP, cooldown 2** | 1–5 · an enemy that is **Wet or standing in water**; needs sight | 40% Spell; **pulls it 2 tiles** towards you (a slide: crosses surfaces, collides, provokes nothing) |
| **3** *(reworked)* | **Deep Soak** (upgrade: Water Bullet) | — | — | Water Bullet's **Wet** lasts **3** rounds instead of 2, so a target wetted now is still Wet when Undertow's cooldown ends |
| **4** *(reworked)* | **Tidal Wave** (area; not a projectile) | **3 AP, cooldown 2** | Centre tile 1–4 away, needs sight · **3 × 3** around it | 70% Spell to **everyone** in it, allies too; **Wet** 3 rounds; **push 1** outwards from the centre (not the centre tile's fighter). Leaves a **3 × 3 puddle** (one connected block, 3 rounds) |
| **5** *(reworked)* | **Riptide** (upgrade: Undertow) | — | — | An enemy pulled **into or across water** is **Slowed** 1 turn (each tile costs it 2 AP) |
| **6** *(reworked)* | **Spring Water** (heal; not a projectile) | **2 AP, cooldown 2** | 0–5 · you or an ally; needs sight | Heals **15% of max HP**; removes **Burn** and **Bleed**; the target isn't made Wet. Puts out **fire** on the target's tile and the 8 around it, which by the surface rules makes **Steam** there: cover from projectiles |
| **7** *(reworked)* | **Healing Waters** (upgrade: Spring Water) | — | — | Spring Water also heals every **other ally standing in water** within 2 tiles of the target, for **half** |
| **8** *(reworked)* | **Water Prison** (control; not a projectile) | **2 AP, cooldown 3** | 1–5 · single; needs sight | 60% Spell; **Rooted** 1 turn (can't move; can still act) if the target is **Wet or standing in water**, otherwise **Slowed** 1 turn |
| **9** *(reworked)* | **Lasting Tide** (upgrade: all your water) | — | — | Every puddle you make lasts **4** rounds instead of 3 |
| **10** *(reworked)* | **Water Cultivator** (title) · perk **Flowing Steps** | — | — | Stepping onto a **water tile** costs **no AP**, up to 2 tiles a turn. Water, steam and electrified water no longer make you Wet, and electrified water doesn't hurt or Paralyze you |

#### Water, realm 2: Foundation Establishment (Lv 11–20)

| Lv | Skill | Cost | Range · area | Effect |
|---|---|---|---|---|
| **11** *(reworked)* | **Steady Stream** (upgrade: Water Bullet) | — | — | Best band 3–5 → **3–6** |
| **12** *(reworked)* | **Whirlpool** (zone; not a projectile) | **3 AP, cooldown 3** | A **water tile** 1–5 away; needs sight · its **whole connected puddle** | For **2 rounds** the puddle spins: anyone **starting their turn** in it takes **40% Spell** (allies take none) and is **pulled 1 tile** towards the chosen tile |
| **13** *(reworked)* | **Clear Spring** (upgrade: Spring Water) | — | — | Heals **15% → 20%** of max HP |
| **14** *(reworked)* | **Rising Wave** (upgrade: Tidal Wave) | — | — | **70% → 85%** Spell |
| **15** *(reworked)* | **Long Reach** (upgrade: Undertow) | — | — | Range 1–5 → **1–6**; pull 2 → **3** tiles |
| **16** *(reworked)* | **Pressure Bullet** (upgrade: Water Bullet) | — | — | **70% → 85%** Spell |
| **17** *(reworked)* | **Calm Waters** (upgrade: Tidal Wave) | — | — | Allies in the wave take **no damage**; they're still Wet and pushed |
| **18** *(reworked)* | **Flowing Body** (passive) | — | — | While you **stand in water**: **+10% dodge**; a **Burn** on you lasts 1 round less |
| **19** *(reworked)* | **Deep Current** (upgrade: Whirlpool) | — | — | Lasts **2 → 3** rounds |
| **20** *(reworked)* | **Fork 1** | — | — | **A. Frost:** once per turn, a water skill of yours can **freeze** the water it lays or hits instead (every connected tile becomes ice; whoever stands in it is **Frozen** 1 turn); Frozen enemies take **+20%** from you. **B. Spring:** healing you do **+30%**; Spring Water also gives a **shield of 10% of max HP**. (Tide, the old area-damage path, is gone: Tidal Wave and Whirlpool carry it in the base kit) |

#### Water, realm 3: Core Formation (Lv 21–30)

A level with two entries differs by the Lv 20 path; one entry means both paths get it.

| Lv | Skill | Cost | Range · area | Effect |
|---|---|---|---|---|
| **21** | **Crushing Prison** (upgrade: Water Prison) | — | — | **60% → 80%** Spell |
| **22** | **Mist Veil** (defense) | **2 AP, cooldown 3** | Centred on you or an ally within 4 · **3 × 3** | A **steam cloud** for 2 rounds: **blocks sight**; allies inside **+15% dodge**. Steam makes them Wet (Flowing Steps keeps you dry) |
| **23** | A. **Cold Snap** (upgrade: Water Prison) · B. **Restoring Mist** (upgrade: Mist Veil) | — | — | **Frost:** Water Prison on a target **standing in water** freezes it (**Frozen**) instead of Rooting it. **Spring:** allies in your Mist Veil heal **5% of max HP** at the start of their turn |
| **24** | A. **Glacial Wave** (upgrade: Tidal Wave) · B. **Wide Spring** (upgrade: Spring Water) | — | — | **Frost:** Tidal Wave **85% → 100%**. **Spring:** Spring Water also heals allies **next to** the target, for 60% |
| **25** | **Hard Current** (upgrade: Undertow) | — | — | **40% → 60%** Spell |
| **26** | A. **Brittle** (passive upgrade) · B. **Cleansing Flow** (upgrade: Spring Water) | — | — | **Frost:** a Shatter on a Frozen enemy does **×2 → ×2.5**. **Spring:** Spring Water also removes **Poison, Slowed and Rooted** |
| **27** | **Thick Mist** (upgrade: Mist Veil) | — | — | Lasts **2 → 3** rounds |
| **28** | A. **Winter Heart** · B. **Living Spring** (passives) | — | — | **Frost:** you never slip on ice and can't be Frozen. **Spring:** you regenerate **3% of max HP** each turn while you stand in water |
| **29** | **Drowning Depths** (upgrade: Whirlpool) | — | — | **40% → 60%** Spell |
| **30** | **Stage** | — | — | **Frost:** title **Frost Lord**; Frozen enemies take **+20% → +30%** from you. **Spring:** title **Spring Sage**; healing **+30% → +45%**, the shield **10% → 15%** of max HP |

- **To check in the playtest:** Frost freezes are strong (Frozen loses a whole turn). "Once per turn" for the Lv 20 freeze may need to mean once per your turn across all your skills.

#### Water, realm 4: Nascent Soul (Lv 31–40)

| Lv | Skill | Cost | Range · area | Effect |
|---|---|---|---|---|
| **31** | A. **Permafrost** · B. **Far Spring** (upgrades) | — | — | **Frost:** ice you make lasts **3 → 4** rounds. **Spring:** Spring Water range 0–5 → **0–7** |
| **32** | **Great Flood** (area; not a projectile) | **4 AP, cooldown 4** | Centre tile 1–5 away; needs sight · **5 × 5** | **120% Spell** to everyone in it (Calm Waters: allies take none), **Wet**, **push 2** outwards from the centre. Leaves a **5 × 5 puddle** (one connected block) |
| **33** | **Piercing Stream** (upgrade: Water Bullet) | — | — | **85% → 100%** Spell |
| **34** | A. **Freezing Mist** · B. **Veil of Grace** (upgrades: Mist Veil) | — | — | **Frost:** enemies in your Mist Veil are **Slowed**. **Spring:** Mist Veil dodge **+15% → +25%** |
| **35** | **Breaking Surf** (upgrade: Tidal Wave) | — | — | Push **1 → 2** |
| **36** | A. **Ice Shards** (passive upgrade) · B. **Deep Spring** (upgrade: Spring Water) | — | — | **Frost:** when ice you made melts or is shattered, anyone on that tile takes **30% Spell**. **Spring:** Spring Water heals **20% → 25%** |
| **37** | **Long Prison** (upgrade: Water Prison) | — | — | Range 1–5 → **1–6** |
| **38** | **Water Mirror** (passive) | — | — | Spell damage taken **−15%** |
| **39** | **Rising Flood** (upgrade: Great Flood) | — | — | **120% → 140%** Spell |
| **40** | **Fork 2** | — | — | After Frost: **A. Absolute Zero** (the Lv 20 freeze can be used **twice** per turn) or **B. Shatterstorm** (a Shatter on a Frozen enemy also hits every fighter **next to it** for **50%**). After Spring: **A. Fountain of Life** (healing past full HP becomes a **shield**, up to 20% of max HP) or **B. Purifying Spring** (Spring Water also ends **Paralyze's AP loss, Knocked down and Frozen**) |

- **To check:** Absolute Zero (two freezes a turn on a 5 × 5 Great Flood) could lock most of a board.

#### Water, realm 5: Soul Transformation (Lv 41–50)

The Lv 40 paths keep their own perk; the levels below follow the Lv 20 path.

| Lv | Skill | Cost | Range · area | Effect |
|---|---|---|---|---|
| **41** | **Maelstrom Pull** (upgrade: Whirlpool) | — | — | Pulls **1 → 2** tiles |
| **42** | A. **Glacier Spike** (area; not a projectile) · B. **Water of Life** (heal) | **Frost: 3 AP, cooldown 3. Spring: 3 AP, cooldown 4** | **Frost:** a **line of 4 tiles** from you. **Spring:** every ally within 3 tiles of you | **Frost:** **150% Spell** to everyone on the line; leaves **ice** on all 4 tiles; anyone standing in water there is **Frozen**. **Spring:** heals **25% of max HP**; removes Burn, Bleed and Poison |
| **43** | **Swift Current** (upgrade: Flowing Steps) | — | — | Free water tiles **2 → 3** a turn |
| **44** | A. **Deeper Spike** · B. **Living Water** (upgrades) | — | — | **Frost:** Glacier Spike **150% → 180%**. **Spring:** Water of Life **25% → 30%** |
| **45** | **Torrent Bullet** (upgrade: Water Bullet) | — | — | **100% → 115%** Spell |
| **46** | A. **Cold Blood** (passive upgrade) · B. **Rain of Mercy** (upgrade: Water of Life) | — | — | **Frost:** Frozen enemies have **−20% defense**. **Spring:** Water of Life also gives the Spring **shield** (15% of max HP) |
| **47** | **Deluge** (upgrade: Great Flood) | — | — | **140% → 160%** Spell |
| **48** | **Boundless Water** (passive) | — | — | Earth's counter on your water **×0.75 → ×0.9** |
| **49** | **Rolling Mist** (upgrade: Mist Veil) | — | — | **3 × 3 → 5 × 5** |
| **50** | **Stage** | — | — | **Frost:** title **Winter Monarch**; water skills **+15%**; Frozen enemies take **+30% → +40%** from you; slipping on your ice **25% → 50%**. **Spring:** title **Spring Monarch**; water skills **+15%**; healing **+45% → +60%** |

- **To check:** Frost's stack on a Frozen enemy (−20% defense, +40% taken, Shatter ×2.5) against bosses; damage bonuses diminish past +50% (`05-combat.md`).

#### Water, realm 6: Ascension (Lv 51–60)

| Lv | Skill | Cost | Range · area | Effect |
|---|---|---|---|---|
| **51** | **Tidal Pull** (upgrade: Undertow) | — | — | Pulls **3 → 4** tiles |
| **52** | **Heavenly Deluge** (field; not a projectile) | **4 AP, cooldown 5** | Centre tile 1–6 away; needs sight · **7 × 7** | A rain field for **3 rounds**: each round every tile in it becomes **water** (puddles refresh; fire goes out into steam), everyone in it is **Wet**, and enemies take **40% Spell** |
| **53** | A. **Glacier Ridge** · B. **Wide Life** (upgrades) | — | — | **Frost:** Glacier Spike's line **4 → 6** tiles. **Spring:** Water of Life reaches allies within **3 → 4** tiles |
| **54** | **Endless Rain** (upgrade: Heavenly Deluge) | — | — | Lasts **3 → 4** rounds |
| **55** | **Abyss Prison** (upgrade: Water Prison) | — | — | **80% → 100%** Spell |
| **56** | A. **World Flood** · B. **Pure Spring** (upgrades) | — | — | **Frost:** Great Flood **160% → 200%**. **Spring:** Spring Water heals **25% → 30%** |
| **57** | **Abyssal Whirl** (upgrade: Whirlpool) | — | — | **60% → 80%** Spell |
| **58** | **Ocean Heart** (passive) | — | — | Water attacks against you deal **×0.5** |
| **59** | **High Tide** (upgrade: Tidal Wave) | — | — | **+20%** (Frost 100% → 120%; Spring 85% → 105%) |
| **60** | **Stage + capstone** | **5 AP / 4 AP, once per fight** | **The whole board** | **Frost:** title **Sovereign of Winter**; capstone **Eternal Winter**: every water tile on the board freezes, everyone standing in water is **Frozen** 1 turn, and every enemy standing on ice takes **200% Spell**. **Spring:** title **Eternal Spring**; capstone **Spring of Eternity**: heals every ally on the board **60% of max HP**, removes Burn, Bleed and Poison; allies take **−30% damage** for 2 rounds |

- **Water in all:** 11 skills (with the Lv 42 path skill and the capstone), about 38 upgrades, 5 passives and 6 stages.

### Wind (Qi, Spell, Agility): mobility, pushes and clouds

| Lv | Skill | Cost | Range · area | Effect |
|---|---|---|---|---|
| 2 | **Wind Blade** | 1 AP, 4% Qi | 5 · single | 70% Spell |
| 4 | **Gust** | 2 AP, 10% Qi, CD 1 | Cone from you, 2 deep | 50% Spell, **push 2**; blows clouds away; a Gust over water makes everyone it hits Wet |
| 6 | **Wind Step** | 1 AP, 6% Qi, CD 2 | Move up to 3 tiles | Doesn't provoke opportunity strikes and flies over surfaces; +25% dodge until your next turn |
| 8 | **Cyclone** | 3 AP, 15% Qi, CD 2 | 5 · circle radius 1 | 70% Spell to everyone in it; **pulls 1** towards its centre; gathers any cloud there into the centre tile |
| **10** | **Wind Cultivator** (perk) | — | — | **Tailwind:** your first tile of movement each turn costs no AP, and each attack you dodge makes one more tile free next turn (at most 2) |

### Spear (Body, Physical, Physique and Agility): reach, holding ground, pierce

Needs a spear in the weapon slot. Its reach is the point: it hits from 2 tiles, so it strikes first and keeps chargers off.

| Lv | Skill | Cost | Range · area | Effect |
|---|---|---|---|---|
| **1** *(reworked)* | **Thrust** (melee) | **1 AP, no cooldown** | 1–2 · single | **85% Physical**, **ignores 25% of defense** |
| **2** *(reworked)* | **Hold Back** (melee) | **1 AP, cooldown 1** | 1–2 · single | **60% Physical**, **push 1** |
| **3** *(reworked)* | **Off Balance** (upgrade: Hold Back) | — | — | If the push **collides**, the target is also **Slowed** 1 turn |
| **4** *(reworked)* | **Piercing Thrust** (melee) | **2 AP, cooldown 2** | A **line of 2 tiles** from you | **110% Physical** to both tiles' fighters, **ignores 40% of defense** |
| **5** *(reworked)* | **Long Point** (upgrade: Piercing Thrust) | — | — | Line **2 → 3** tiles |
| **6** *(reworked)* | **Spear Wall** (stance) | **2 AP, cooldown 3** | Within 2 of you | Until your next turn, the first time each enemy **steps into a tile within 2 of you** it's struck for **60% Physical** and **stopped there**; needs no reaction AP |
| **7** *(reworked)* | **Bristling Wall** (upgrade: Spear Wall) | — | — | Its strike **60% → 80%** |
| **8** *(reworked)* | **Sweeping Spear** (melee area) | **3 AP, cooldown 2** | The **8 tiles around you** | **80% Physical** to everyone there, allies too; **push 1**; **20% chance of Knocked down** each |
| **9** *(reworked)* | **Steady Thrust** (upgrade: Thrust) | — | — | **85% → 95%** Physical |
| **10** *(reworked)* | **Spear Cultivator** (title) · perk **Long Guard** | — | — | Your **opportunity strikes reach 2 tiles** (stepping out of any tile within 2 of you provokes); **any spear hit interrupts** a charged attack |

#### Spear, realm 2: Foundation Establishment (Lv 11–20)

| Lv | Skill | Cost | Range · area | Effect |
|---|---|---|---|---|
| **11** | **Firm Stance** (upgrade: Hold Back) | — | — | Push **1 → 2** |
| **12** | **Lunge** (melee, with a step) | **2 AP, cooldown 2** | Step **1 tile**, then strike at **1–2** (reach 3) | **100% Physical**, **ignores 25% of defense**; the step **doesn't provoke** opportunity strikes |
| **13** | **Drilling Point** (upgrade: Piercing Thrust) | — | — | **110% → 130%** Physical |
| **14** | **Keen Edge** (upgrade: Thrust) | — | — | Ignores **25% → 35%** of defense |
| **15** | **Deep Lunge** (upgrade: Lunge) | — | — | Step **1 → 2** tiles (reach 4) |
| **16** | **Iron Wall** (upgrade: Spear Wall) | — | — | An enemy it stops is also **Slowed** 1 turn |
| **17** | **Wide Sweep** (upgrade: Sweeping Spear) | — | — | **80% → 100%** Physical |
| **18** | **Measured Distance** (passive) | — | — | Your spear attacks deal **+15%** to an enemy **exactly 2 tiles** away |
| **19** | **Swift Thrust** (upgrade: Thrust) | — | — | **95% → 105%** Physical |
| **20** | **Fork 1** | — | — | **A. Dragon Spear:** spear skills ignore **15% more** defense; single-target spear skills **+10% crit chance**. **B. Halberd:** Sweeping Spear reaches **every tile within 2** of you; all your **pushes go 1 tile further** |

- **To check:** Dragon Spear's armour piercing stacks (Thrust ignores 50% of defense by Lv 20, Piercing Thrust 55%).

#### Spear, realm 3: Core Formation (Lv 21–30)

| Lv | Skill | Cost | Range · area | Effect |
|---|---|---|---|---|
| **21** | **Rooted Stance** (passive upgrade) | — | — | Pushes and pulls on you are **1 tile shorter** |
| **22** | A. **Dragon Fang** · B. **Crescent Cleave** (melee) | **3 AP, cooldown 3** | **Dragon Fang:** 1–2 · single. **Crescent Cleave:** a block **3 wide, 2 deep** in front of you | **Dragon Fang:** **180% Physical**, **ignores 50% of defense**; **×1.5** against a target below **30% HP**. **Crescent Cleave:** **120% Physical** to everyone in it, allies too; **push 1** (2 with the Halberd perk) |
| **23** | A. **Hunting Fang** · B. **Toppling Cleave** (upgrades) | — | — | **Dragon Spear:** Dragon Fang's ×1.5 below **30% → 40%** HP. **Halberd:** Crescent Cleave **25% chance of Knocked down** each |
| **24** | **Deadly Wall** (upgrade: Spear Wall) | — | — | Its strike **80% → 100%** |
| **25** | **Driving Lunge** (upgrade: Lunge) | — | — | **100% → 120%** Physical |
| **26** | A. **Piercing Gaze** · B. **Hammering Haft** (upgrades) | — | — | **Dragon Spear:** Piercing Thrust ignores **40% → 60%** of defense. **Halberd:** collision damage from your pushes **×2** (20% of max HP per tile not travelled) |
| **27** | **Forceful Hold** (upgrade: Hold Back) | — | — | **60% → 80%** Physical |
| **28** | A. **Dragon's Focus** · B. **Unmoving Line** (passives) | — | — | **Dragon Spear:** your spear crits deal **×1.5 → ×1.8**. **Halberd:** allies **next to you** take **−10% damage** |
| **29** | **Crushing Sweep** (upgrade: Sweeping Spear) | — | — | Knocked down chance **20% → 30%** |
| **30** | **Stage** | — | — | **Dragon Spear:** title **Dragon Lancer**; armour piercing **+15% → +25%**, crit chance **+10% → +15%**. **Halberd:** title **Iron Halberdier**; Sweeping Spear push **1 → 2**; an enemy you push into a **collision** is **Knocked down** 25% of the time |

- **To check:** armour piercing may need a cap (at most 75% of defense ignored); Hammering Haft's collisions may need a smaller value against bosses.

#### Spear, realm 4: Nascent Soul (Lv 31–40)

| Lv | Skill | Cost | Range · area | Effect |
|---|---|---|---|---|
| **31** | A. **Dragon's Reach** · B. **Long Haft** (upgrades) | — | — | **Dragon Spear:** Dragon Fang range 1–2 → **1–3**. **Halberd:** Crescent Cleave **2 → 3** deep |
| **32** | **Spear Qi Lance** (line; not a projectile) | **4 AP, cooldown 4** | A **line of 5 tiles** from you | **150% Physical** to everyone on it, allies too; **ignores 30% of defense** |
| **33** | **True Thrust** (upgrade: Thrust) | — | — | **105% → 120%** Physical |
| **34** | A. **Dragon's Bite** · B. **Great Cleave** (upgrades) | — | — | **Dragon Spear:** Dragon Fang **180% → 220%**. **Halberd:** Crescent Cleave **120% → 150%** |
| **35** | **Charging Lunge** (upgrade: Lunge) | — | — | **120% → 140%** Physical |
| **36** | A. **Relentless Fang** · B. **Bulwark** (upgrades) | — | — | **Dragon Spear:** a Dragon Fang that **kills** gives back **1 AP** (once per turn). **Halberd:** Spear Wall works **within 3** of you |
| **37** | **Lance of Heaven** (upgrade: Spear Qi Lance) | — | — | **150% → 180%** Physical |
| **38** | **Iron Grip** (passive) | — | — | **Knocked down** costs you **1 AP** instead of 2 |
| **39** | **Boring Point** (upgrade: Piercing Thrust) | — | — | **130% → 160%** Physical |
| **40** | **Fork 2** | — | — | After Dragon Spear: **A. Heaven Piercer** (Dragon Fang also strikes **the tile behind** its target for **100%**) or **B. Lone Dragon** (**+25% damage** while no ally is within 2 tiles of you). After Halberd: **A. Iron Fortress** (Spear Wall **Roots** the enemies it stops; allies next to you take **−20%** damage) or **B. Whirlwind Halberd** (Sweeping Spear **hits twice**, the second for **50%**) |

#### Spear, realm 5: Soul Transformation (Lv 41–50)

| Lv | Skill | Cost | Range · area | Effect |
|---|---|---|---|---|
| **41** | **Lightfoot** (upgrade: Lunge) | — | — | Step **2 → 3** tiles (reach 5) |
| **42** | A. **Dragon Ascends** (leap and strike) · B. **Halberd Storm** (melee area) | **Dragon Ascends: 3 AP, cooldown 4. Halberd Storm: 4 AP, cooldown 4** | **Dragon Ascends:** leap **up to 3 tiles** to a tile next to an enemy (doesn't provoke; flies over surfaces and fighters). **Halberd Storm:** everyone **within 2** of you | **Dragon Ascends:** **200% Physical**, **ignores 40% of defense**. **Halberd Storm:** **150% Physical**, allies too; **30% chance of Knocked down** each |
| **43** | **Thorned Wall** (upgrade: Spear Wall) | — | — | Its strike **100% → 130%** |
| **44** | A. **Dragon's Fall** · B. **Gathering Storm** (upgrades) | — | — | **Dragon Spear:** Dragon Ascends **200% → 240%**. **Halberd:** Halberd Storm **150% → 180%** |
| **45** | **Mountain Hold** (upgrade: Hold Back) | — | — | **80% → 100%** Physical |
| **46** | A. **Execution** · B. **Iron Tide** (upgrades) | — | — | **Dragon Spear:** Dragon Fang's bonus below 40% HP **×1.5 → ×2**. **Halberd:** your pushes go **1 more tile** |
| **47** | **Long Lance** (upgrade: Spear Qi Lance) | — | — | Line **5 → 7** tiles |
| **48** | **Unbreakable Shaft** (passive) | — | — | **−15% physical damage** taken (a weapon art has no counter element to weaken) |
| **49** | **Cyclone Sweep** (upgrade: Sweeping Spear) | — | — | **100% → 130%** Physical |
| **50** | **Stage** | — | — | **Dragon Spear:** title **Spear Saint**; spear skills **+15%**; your crits **×1.8 → ×2**. **Halberd:** title **Halberd Saint**; spear skills **+15%**; collision Knocked down **25% → 40%** |

- **To check:** Halberd's pushes reach 4 tiles by Lv 46; with Hammering Haft, collision damage may need a cap against bosses.

#### Spear, realm 6: Ascension (Lv 51–60)

| Lv | Skill | Cost | Range · area | Effect |
|---|---|---|---|---|
| **51** | **Heaven's Thrust** (upgrade: Thrust) | — | — | **120% → 140%** Physical |
| **52** | **Thousand Spears** (area; not a projectile) | **4 AP, cooldown 5** | Centre tile 1–5 away; needs sight · **3 × 3** | **200% Physical** to everyone in it, allies too; **ignores 30% of defense**; enemies **Rooted** 1 turn |
| **53** | A. **Soaring Dragon** · B. **Eye of the Storm** (upgrades) | — | — | **Dragon Spear:** Dragon Ascends' leap **3 → 5** tiles. **Halberd:** Halberd Storm reaches **within 3** |
| **54** | **Spear Rain** (upgrade: Thousand Spears) | — | — | **200% → 240%** Physical |
| **55** | **Heart Piercer** (upgrade: Piercing Thrust) | — | — | **160% → 200%** Physical |
| **56** | A. **Dragon King's Fang** · B. **Moon Cleave** (upgrades) | — | — | **Dragon Spear:** Dragon Fang **220% → 270%**. **Halberd:** Crescent Cleave **150% → 190%** |
| **57** | **Comet Lunge** (upgrade: Lunge) | — | — | **140% → 170%** Physical |
| **58** | **Spear Heart** (passive) | — | — | Your **opportunity strikes and Spear Wall strikes** deal **×1.5** and can crit |
| **59** | **Sky Lance** (upgrade: Spear Qi Lance) | — | — | **180% → 220%** Physical |
| **60** | **Stage + capstone** | **5 AP, once per fight** | **Dragon:** a **line of 9 tiles**. **Halberd:** every enemy **within 3** | **Dragon Spear:** title **Dragon Spear Sovereign**; capstone **Heaven-Splitting Dragon**: **400% Physical** to every **enemy** on the line (allies spared), ignoring defense up to the 75% cap. **Halberd:** title **Immovable Sovereign**; capstone **Mountain-Toppling Sweep**: **250% Physical**, **push 3** outwards, **Knocked down**; for 2 rounds you and allies next to you **can't be pushed** and take **−30% damage** |

- **Spear in all:** 10 skills and the capstone, about 38 upgrades, 5 passives and 6 stages.

Together, a Qi life with both Water and Wind can wet a group with Tidal Wave, root the front one with Water Prison, and Gust the rest back into the water or into each other.

### Lightning (Qi, Spell, Essence and Agility): chains, Paralyze, and Water's partner

Added after Spear (15 November 2026) to complement Water: lightning electrifies water and steam, and Shocks Wet fighters.

| Lv | Skill | Cost | Range · area | Effect |
|---|---|---|---|---|
| **1** *(reworked)* | **Spark** (projectile) | **1 AP, no cooldown** | Best 3–5, reach 7; −10% per tile outside the band · a fighter or a tile; needs sight | **70% Spell**; on a **Wet** target, **Shock** (Paralyze, Wet removed). Hitting water or steam, or a miss landing on it, **electrifies the whole connected puddle or cloud**. No Paralyze chance of its own |
| **2** *(reworked)* | **Arc** (chain; not a projectile) | **2 AP, cooldown 1** | 1–4 · single; needs sight | **80% Spell**, then **jumps** to the nearest **enemy within 3** of the target for **50%**; an ally only when no enemy is in reach (decided 16 November 2026, with the board doubled: was the nearest fighter within 2, friend or foe). Every Wet fighter it touches is **Shocked** |
| **3** *(reworked)* | **Conductive** (upgrade: Arc) | — | — | The jump reaches **4 tiles** if the next fighter is **Wet or standing in water** |
| **4** *(reworked)* | **Lightning Bolt** (from the sky; not a projectile) | **3 AP, cooldown 2** | A tile 1–6 away; needs sight | **140% Spell** to the fighter there; electrifies any water or steam there and connected to it |
| **5** *(reworked)* | **High Voltage** (upgrade: your electrified surfaces) | — | — | Electrified water and steam you make deal **30% → 45%** |
| **6** *(reworked)* | **Thunder Step** (blink) | **1 AP, cooldown 2** | A tile up to **3** away, in sight | **Teleport**; doesn't provoke; crosses obstacles and fighters; the water you **leave and land in** is electrified |
| **7** *(reworked)* | **Afterimage** (upgrade: Thunder Step) | — | — | **+25% dodge** until your next turn after it |
| **8** *(reworked)* | **Lightning Barrier** (defense) | **2 AP, cooldown 3** | You | Until your next turn the next **2 hits** on you deal **−40%**; a **melee** attacker takes **40% Spell** (Shocked if Wet) |
| **9** *(reworked)* | **Forked Arc** (upgrade: Arc) | — | — | **Jumps twice**; the second jump is half the first (25%) |
| **10** *(reworked)* | **Thunder Cultivator** (title) · perk **Storm Conduit** | — | — | Electrified water and steam **don't harm or Paralyze you**; your lightning skills deal **+20%** to fighters standing in **water or steam** |

- **To check:** Thunder Step (a blink) with no Qi costs may make Lightning hard to pin down.

#### Lightning, realm 2: Foundation Establishment (Lv 11–20)

| Lv | Skill | Cost | Range · area | Effect |
|---|---|---|---|---|
| **11** | **Long Spark** (upgrade: Spark) | — | — | Best band 3–5 → **3–6** |
| **12** | **Chain Lightning** (chain; not a projectile) | **3 AP, cooldown 3** | 1–5 · single; needs sight | **100% Spell**, then jumps **up to 4 times** between **enemies only**, each within 3 of the last, **−15% per jump**; Wet enemies it touches are Shocked |
| **13** | **Thunderhead** (upgrade: Lightning Bolt) | — | — | **140% → 160%** Spell |
| **14** | **Far Step** (upgrade: Thunder Step) | — | — | Range **3 → 4** |
| **15** | **Searing Arc** (upgrade: Arc) | — | — | **80% → 95%** Spell |
| **16** | **Hot Spark** (upgrade: Spark) | — | — | **70% → 85%** Spell |
| **17** | **Charged Barrier** (upgrade: Lightning Barrier) | — | — | Blocks the next **2 → 3** hits |
| **18** | **Static Field** (passive) | — | — | An enemy that **ends its turn next to you** takes **20% Spell** (Shocked if Wet) |
| **19** | **Long Chain** (upgrade: Chain Lightning) | — | — | **4 → 5** jumps |
| **20** | **Fork 1** | — | — | **A. Chain Thunder:** every chain skill **+1 jump**; jumps between **Wet** fighters or through **water** reach **4 tiles**. **B. Heaven's Wrath:** single-target lightning skills **+25%**; Lightning Bolt also hits **everyone next to its target** for **50%** |

#### Lightning, realm 3: Core Formation (Lv 21–30)

| Lv | Skill | Cost | Range · area | Effect |
|---|---|---|---|---|
| **21** | **Grounded** (upgrade: Arc) | — | — | Allies take **half** from your Arc and its jumps |
| **22** | A. **Thunder Cloud** (field) · B. **Heaven's Judgment** (from the sky) | **Thunder Cloud: 3 AP, cooldown 3. Heaven's Judgment: 4 AP, cooldown 3** | **Thunder Cloud:** centre tile 1–5 away · **3 × 3**. **Heaven's Judgment:** a fighter 1–6 away; needs sight | **Chain Thunder:** a cloud of **electrified steam** for **2 rounds**, no water needed. **Heaven's Wrath:** **220% Spell**; a **guaranteed Paralyze** if the target stands in **water or steam** (the 2-AP limit applies) |
| **23** | A. **Lingering Storm** · B. **Wrath of Heaven** (upgrades) | — | — | **Chain Thunder:** Thunder Cloud lasts **2 → 3** rounds. **Heaven's Wrath:** Heaven's Judgment **220% → 260%** |
| **24** | **Raging Chain** (upgrade: Chain Lightning) | — | — | **100% → 120%** Spell |
| **25** | **Bright Spark** (upgrade: Spark) | — | — | **85% → 100%** Spell |
| **26** | A. **Ground Current** · B. **Focused Bolt** (upgrades) | — | — | **Chain Thunder:** electrified water you make stays charged **2 → 3** rounds. **Heaven's Wrath:** Lightning Bolt ignores **20%** of spell defense |
| **27** | **Retribution** (upgrade: Lightning Barrier) | — | — | Its strike on melee attackers **40% → 60%** |
| **28** | A. **Living Current** · B. **Thunder Heart** (passives) | — | — | **Chain Thunder:** while you stand in **water or steam**, your **first tile of movement** each turn costs no AP. **Heaven's Wrath:** **+15% crit chance** with lightning skills |
| **29** | **Crackling Field** (upgrade: Static Field) | — | — | **20% → 35%** Spell |
| **30** | **Stage** | — | — | **Chain Thunder:** title **Storm Weaver**; chains **+1 → +2** jumps. **Heaven's Wrath:** title **Thunder Judge**; single-target lightning **+25% → +40%** |

#### Lightning, realm 4: Nascent Soul (Lv 31–40)

| Lv | Skill | Cost | Range · area | Effect |
|---|---|---|---|---|
| **31** | A. **Far Cloud** · B. **Far Judgment** (upgrades) | — | — | **Chain Thunder:** Thunder Cloud range 1–5 → **1–7**. **Heaven's Wrath:** Heaven's Judgment range 1–6 → **1–8** |
| **32** | **Thunderstorm** (field; not a projectile) | **4 AP, cooldown 4** | Centre tile 1–6 away; needs sight · **5 × 5** | For **2 rounds**, at the start of each of your turns **3 bolts** strike **random enemies** in it for **80% Spell** each, electrifying water or steam where they land |
| **33** | **Bright Arc** (upgrade: Arc) | — | — | **95% → 110%** Spell |
| **34** | A. **Unbroken Chain** · B. **Sky Fall** (upgrades) | — | — | **Chain Thunder:** chain jumps lose **15% → 10%** per jump. **Heaven's Wrath:** Lightning Bolt **160% → 200%** |
| **35** | **Mirage Step** (upgrade: Afterimage) | — | — | Dodge **+25% → +35%** |
| **36** | A. **Storm Surge** · B. **Judgment Mark** (upgrades) | — | — | **Chain Thunder:** a **Shock** also jolts every **enemy next to** the Shocked fighter for **25%**. **Heaven's Wrath:** an enemy hit by Heaven's Judgment takes **+20%** from lightning until your next turn |
| **37** | **Gathering Storm** (upgrade: Thunderstorm) | — | — | **3 → 4** bolts |
| **38** | **Lightning Body** (passive) | — | — | **+20% initiative**, **+10% dodge** |
| **39** | **Sky Chain** (upgrade: Chain Lightning) | — | — | **120% → 150%** Spell |
| **40** | **Fork 2** | — | — | After Chain Thunder: **A. Endless Chain** (chains can **jump back** to a fighter already hit, once per fighter) or **B. Storm Lord** (your electrified water, steam and clouds deal **×2**; their Paralyze chance **30% → 50%**). After Heaven's Wrath: **A. Nine Heavens** (Lightning Bolt strikes **twice**, the second for **50%**) or **B. Sovereign's Eye** (your lightning **crits Paralyze**; the 2-AP limit applies) |

- **To check:** Storm Lord on Water's 5 × 5 floods may make the whole board deadly; the damage may need trimming.

#### Lightning, realm 5: Soul Transformation (Lv 41–50)

| Lv | Skill | Cost | Range · area | Effect |
|---|---|---|---|---|
| **41** | **Charged Step** (upgrade: Thunder Step) | — | — | The first lightning skill you use after a Thunder Step that turn deals **+20%** |
| **42** | A. **Lightning Web** · B. **Tribulation Bolt** | **4 AP, cooldown 4** | **Lightning Web:** up to **4 enemies** within 5 of you, in sight. **Tribulation Bolt:** a fighter 1–6 away; needs sight | **Chain Thunder:** each takes **120% Spell**; for **2 rounds**, when one takes lightning damage, the others take **30%** of it. **Heaven's Wrath:** **300% Spell**; on a **crit** it also hits everyone **next to** the target for **100%** |
| **43** | **Great Storm** (upgrade: Thunderstorm) | — | — | **5 × 5 → 7 × 7** |
| **44** | A. **Tight Web** · B. **Heavenly Tribulation** (upgrades) | — | — | **Chain Thunder:** Lightning Web **120% → 150%**. **Heaven's Wrath:** Tribulation Bolt **300% → 360%** |
| **45** | **Blazing Spark** (upgrade: Spark) | — | — | **100% → 115%** Spell |
| **46** | A. **Overcharged Web** · B. **Final Judgment** (upgrades) | — | — | **Chain Thunder:** the web passes on **30% → 45%**. **Heaven's Wrath:** Heaven's Judgment **260% → 320%** |
| **47** | **Storm Shell** (upgrade: Lightning Barrier) | — | — | Blocks the next **3 → 4** hits |
| **48** | **Unbound Thunder** (passive) | — | — | Earth's counter on your lightning **×0.75 → ×0.9** |
| **49** | **Sky Step** (upgrade: Thunder Step) | — | — | Range **4 → 5** |
| **50** | **Stage** | — | — | **Chain Thunder:** title **Storm Monarch**; lightning skills **+15%**; your fields' Paralyze chance **+10%**. **Heaven's Wrath:** title **Thunder Monarch**; lightning skills **+15%**; your crits **×1.5 → ×1.8** |

#### Lightning, realm 6: Ascension (Lv 51–60)

| Lv | Skill | Cost | Range · area | Effect |
|---|---|---|---|---|
| **51** | **Searing Arc** (upgrade: Arc) | — | — | **110% → 130%** Spell |
| **52** | **Thunder God's Path** (dash) | **4 AP, cooldown 5** | A straight line up to **6 tiles** | Dash through fighters and obstacles (doesn't provoke): **150% Spell** to every **enemy** on the line; water and steam along it are electrified; you land on the last free tile |
| **53** | A. **Wide Web** · B. **Shattering Tribulation** (upgrades) | — | — | **Chain Thunder:** Lightning Web links **4 → 6** enemies. **Heaven's Wrath:** Tribulation Bolt's crit splash **100% → 150%** |
| **54** | **God's Stride** (upgrade: Thunder God's Path) | — | — | **150% → 190%** Spell |
| **55** | **Star Spark** (upgrade: Spark) | — | — | **115% → 130%** Spell |
| **56** | A. **Endless Storm** · B. **Heaven Fall** (upgrades) | — | — | **Chain Thunder:** Thunderstorm **4 → 6** bolts. **Heaven's Wrath:** Lightning Bolt **200% → 260%** |
| **57** | **Storm Aura** (upgrade: Static Field) | — | — | **35% → 50%** Spell |
| **58** | **Thunder Heart** (passive) | — | — | You **can't be Paralyzed** |
| **59** | **Heaven's Chain** (upgrade: Chain Lightning) | — | — | **150% → 190%** Spell |
| **60** | **Stage + capstone** | **5 AP, once per fight** | **Chain Thunder:** the whole board. **Heaven's Wrath:** one enemy 1–8 away | **Chain Thunder:** title **Sovereign of Storms**; capstone **Heaven-Shattering Storm**: every water and steam tile on the board is electrified (**×2** for 2 rounds), and **every enemy** is struck for **150% Spell**, chaining once to the nearest enemy. **Heaven's Wrath:** title **Thunder Emperor**; capstone **Divine Tribulation**: **600% Spell**, ignores **30% of spell defense**, a **guaranteed Paralyze**; everyone **next to it** takes **200%** |

- **Lightning in all:** 11 skills and the capstone, about 38 upgrades, 5 passives and 6 stages.

### The basic attack on a grid

The weapon's basic attack (`05-combat.md`, Basic attack) keeps its rules and gets the weapon's range: a sword next to the target, a spear 2 tiles away, a bow at 2–7. So a Water mage with a bow can fight at range with a weapon too, and an unarmed one has to get close.

## Enemies on a grid

- Every enemy template gets a **way of moving** **(proposed)**: *Charger* (closes in and hits: boars, wolves, bandit swordsmen), *Skirmisher* (hits and steps back: bandit archers, mages), *Guard* (holds a tile near the boss), *Pack* (wolves spread out to come from two sides).
- **The AI picks a tile, then an action.** It scores tiles by what it can hit from there, how exposed it is, and whether the tile is a surface. Same rules as the player: it sees only what its side sees.
- The first build needs only a few tier 1 templates: a **boar** (charger), a **wolf pack** (pack), a **bandit archer** (skirmisher, bow), a **fire-spitting toad** (puts down Fire, to test Water against it), and a **thunder eel** or storm-crow (a Lightning projectile, to test Electrified water).

## What this changes

| Today | With the grid |
|---|---|
| No positions; Taunt and Untargetable stood in for them | Positions; Taunt stays (a fighter's AI must attack the taunter if it can reach it), Untargetable becomes Hidden for most uses |
| "All enemies" area skills | Shapes on the board; allies can be caught |
| Half AP in the first round | Full AP; distance protects the side that goes second |
| A whole turn sent at once | One action at a time |
| The duel simulation | The simulation needs the board too: a fixed set of maps, and the AI's movement. Its balance targets (power 0.75–1.35, the fight lengths in `05-combat.md`) stay |

## Build order (proposed)

1. **These docs** (this one; then the merge into `05-combat.md` and `04-skills.md` once decided).
2. **The engine:** the board, positions, moving, sight and fog, ranges and to-hit, areas, push and pull, surfaces and clouds, and the opportunity strike, all with tests. Water, Wind, Spear and the weapon basic attacks; the four tier 1 enemies.
3. **The API:** a fight view with the board, and single actions (`MOVE x,y`; `SKILL id at x,y`; `END_TURN`), checked by the server.
4. **The UI board:** hover paths, ranges and areas, right and left click, touch taps.
5. **A playtest** of Water, Wind and Spear against the four enemies, then the simulation on maps.
6. **Then the arts, one at a time**, each with its own grid kit, playtest and balance pass.

## Open questions

1. Do fighters block sight (cover behind an ally)? Proposed no, for now.
2. Map size by encounter: a boss on a bigger board (12 × 10)?
3. Height (cliffs, roofs: range and damage bonuses from high ground)? Proposed: not now.

## Decided (15 November 2026)

- **Companions are AI-led**, with a stance (Turns, Companions).
- **Today's combat stays live** while the grid is built. The grid engine is built beside it, and the game switches once every starting option has an art to play (Water, Wind and Spear cover the three first-life starts).
- **Spear joins the first batch** as its Body art.
- **Opportunity strikes are in** the first build.
