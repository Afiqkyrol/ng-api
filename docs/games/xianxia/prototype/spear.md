# Spear (prototype)

Body, Physical, Physique and Agility. Role: reach, holding ground, pierce.

> Part of the **grid combat prototype** (`grid-combat.md`). Not the live game: the game's fights still follow `../05-combat.md` and the art docs in `../branches/`. All numbers are placeholders.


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

## Spear, realm 2: Foundation Establishment (Lv 11–20)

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

## Spear, realm 3: Core Formation (Lv 21–30)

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

## Spear, realm 4: Nascent Soul (Lv 31–40)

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

## Spear, realm 5: Soul Transformation (Lv 41–50)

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

## Spear, realm 6: Ascension (Lv 51–60)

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
