# Water (prototype)

Qi, Spell, Essence. Role: control and healing; makes water surfaces.

> Part of the **grid combat prototype** (`grid-combat.md`). Not the live game: the game's fights still follow `../05-combat.md` and the art docs in `../branches/`. All numbers are placeholders.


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

## Water, realm 2: Foundation Establishment (Lv 11–20)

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

## Water, realm 3: Core Formation (Lv 21–30)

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

## Water, realm 4: Nascent Soul (Lv 31–40)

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

## Water, realm 5: Soul Transformation (Lv 41–50)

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

## Water, realm 6: Ascension (Lv 51–60)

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
